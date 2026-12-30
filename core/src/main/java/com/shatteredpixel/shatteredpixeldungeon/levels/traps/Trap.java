/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2025 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.BlacksmithWebAnchor;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Reason;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;

public abstract class Trap implements Bundlable {
    // ReclaimTrap creates an ephemeral native Trap, not a map trap.
    private transient com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero coopReclaimOwner;

    public static boolean coopReclaimTypeSupported(Class<? extends Trap> type){
        return type==GrippingTrap.class||type==OozeTrap.class
                ||type==BurningTrap.class||type==FrostTrap.class
                ||type==ShockingTrap.class||type==StormTrap.class||type==ToxicTrap.class
                ||type==ConfusionTrap.class||type==CorrosionTrap.class||type==ChillingTrap.class
                ||type==WornDartTrap.class||type==PoisonDartTrap.class
                ||type==BlazingTrap.class||type==WeakeningTrap.class
                ||type==FlashingTrap.class||type==RockfallTrap.class||type==RimeTrap.class
                ||type==CursedFlameTrap.class||type==SoulScorchTrap.class||type==GrimTrap.class||type==DisintegrationTrap.class
                ||type==InfernalTrap.class||type==GeyserTrap.class||type==CursingTrap.class||type==MaliceTrap.class
                ||type==AlarmTrap.class||type==FlockTrap.class||type==ExplosiveTrap.class
                ||type==TeleportationTrap.class||type==WarpingTrap.class||type==TransformationTrap.class||type==GatewayTrap.class||type==GnollRockfallTrap.class||type==GuardianTrap.class||type==TenguDartTrap.class||type==PitfallTrap.class||type==DisarmingTrap.class;
    }

    /** Refuse an unaudited native heap explosion before the spell spends
     * its stored trap. Ordinary noninteractive heap contents still follow
     * the original disintegration callback. */
    public static boolean coopReclaimLandingAllowed(Class<? extends Trap> type,Hero owner,int cell){
        if(type==DisintegrationTrap.class)return DisintegrationTrap.coopHeapAllowed(cell);
        if(type==GeyserTrap.class)return GeyserTrap.coopReclaimAllowed(owner,cell);
        if(type==FlockTrap.class)return FlockTrap.coopReclaimAllowed(cell);
        if(type==GuardianTrap.class)return GuardianTrap.coopPlacementSupported();
        if(type==ExplosiveTrap.class)return com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.coopBlastAllowed(cell);
        return true;
    }

    /** Shared original projectile search used by the native dart, grim and
     * disintegration traps. Only genuinely actionable actors are eligible;
     * an allied target still physically obstructs the ray even with FF off.
     * A stable ID resolves otherwise unordered same-category ties. */
    static Char coopProjectileTarget(CoopParty party,int cell){
        return coopProjectileTarget(party,cell,ch->true);
    }
    static Char coopProjectileTarget(CoopParty party,int cell,java.util.function.Predicate<Char> nativeCanTarget){
        Char target=Actor.findChar(cell);
        if(projectileEligible(party,target)&&nativeCanTarget.test(target))return target;
        target=null;
        float range=Math.max(6,Dungeon.level.viewDistance)+0.5f,closest=Float.MAX_VALUE;
        for(Char ch:Actor.chars()){
            if(!projectileEligible(party,ch)||!nativeCanTarget.test(ch))continue;
            float dist=Dungeon.level.trueDistance(cell,ch.pos);
            if(ch.invisible>0)dist=Math.max(dist,range);
            if(dist>range||new Ballistica(cell,ch.pos,Ballistica.PROJECTILE).collisionPos!=ch.pos)continue;
            if(target==null||dist<closest||dist==closest&&
                    (target instanceof Hero&&!(ch instanceof Hero)
                    ||(target instanceof Hero)==(ch instanceof Hero)&&ch.id()<target.id())){
                target=ch;closest=dist;
            }
        }
        return target;
    }
    static boolean projectileEligible(CoopParty party,Char ch){
        return ch!=null&&ch.isAlive()&&!party.incapacitated(ch);
    }

    public final boolean activateReclaimedForCoop(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero owner){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        if(party==null||owner==null||!party.contains(owner)||party.incapacitated(owner)
                ||!Actor.isCurrentActor(owner)||!reclaimed||!coopReclaimTypeSupported(getClass())
                ||Dungeon.level==null||!Dungeon.level.insideMap(pos)||Dungeon.level.traps.get(pos)==this
                ||!coopReclaimLandingAllowed(getClass(),owner,pos)
                ||coopReclaimOwner!=null)return false;
        coopReclaimOwner=owner;
        try{activate();return true;}finally{coopReclaimOwner=null;}
    }

    protected final com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero coopReclaimOwner(){return coopReclaimOwner;}

    /** Natural traps still affect both active characters. Reclaimed ones
     * respect their genuine owner's current consent/protection. */
    protected final boolean teleportTargetAllowed(Char ch){
        return ch!=null&&!coopNaturalTargetBlocked(ch)&&!coopReclaimBlocks(ch);
    }

    protected final boolean teleportHeapAllowed(com.shatteredpixel.shatteredpixeldungeon.items.Heap heap){
        com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero owner=coopReclaimOwner();
        com.shatteredpixel.shatteredpixeldungeon.items.Item item=heap.peek();
        return owner==null||!com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack.isCoopMarker(item)
                ||((com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack)item).belongsToCoop(owner);
    }

    protected final boolean teleportTarget(Char ch,int gatewayCell){
        if(!teleportTargetAllowed(ch))return false;
        if(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost)return ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost)ch).teleportWithinQuestArea();
        if(coopReclaimOwner()!=null)return com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation.teleportReclaimedTrapForCoop(coopReclaimOwner(),ch,gatewayCell);
        return gatewayCell>=0?com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation.teleportForGateway(ch,gatewayCell):com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation.teleportChar(ch);
    }

    /** An ownerless natural trap is still a live native world effect, not
     * permission to apply status to a downed or protected party body. */
    static boolean coopNaturalTargetBlocked(Char target){
        CoopParty party=CoopParty.active();
        return party!=null&&target!=null&&(!target.isAlive()||party.incapacitated(target)
                ||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(target));
    }

    protected final boolean coopReclaimBlocks(Char target){return coopReclaimBlocks(coopReclaimOwner,target);}
    protected static final boolean coopReclaimBlocks(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero owner,Char target){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        return party!=null&&owner!=null&&target!=null
                &&(party.incapacitated(target)
                ||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(target)
                ||target.rejectsAttackDelivery(owner)
                ||party.blocksFriendlyEffect(owner,target));
    }


	public static final boolean GENERATION_CAN_BE_HIDDEN = true;
	public static final boolean GENERATION_AVOIDS_CLOSED_SPACES = false;

	public static boolean generationCanBeHidden(Class<? extends Trap> type) {
		return generationFlag(type, "GENERATION_CAN_BE_HIDDEN");
	}

	public static boolean generationAvoidsClosedSpaces(Class<? extends Trap> type) {
		return generationFlag(type, "GENERATION_AVOIDS_CLOSED_SPACES");
	}

	// Public static fields inherit with the trap type, including overrides such as Tengu's dart.
	private static boolean generationFlag(Class<? extends Trap> type, String name) {
		try {
			return type.getField(name).getBoolean(null);
		} catch (ReflectiveOperationException error) {
			throw new IllegalStateException("Cannot read trap generation flag " + name, error);
		}
	}

    /** Preflight for player-caused native summoning, not natural traps.
     * Spawn and replacement still perform their real pressure event. */
    public static boolean coopOrdinarySummonFloor(){
        return Dungeon.level!=null&&Dungeon.branch==0&&!Dungeon.bossLevel()&&!Dungeon.level.locked;
    }
    public static boolean coopOrdinarySummonPressure(int cell){
        Level floor=Dungeon.level;
        if(floor==null||cell<0||cell>=floor.length()||!floor.insideMap(cell)||floor.pit[cell]
                ||floor.traps.get(cell)!=null||floor.plants.get(cell)!=null||floor.getTransition(cell)!=null
                ||Blob.volumeAt(cell,Web.class)>0||BlacksmithWebAnchor.existsAt(cell)
                ||Blob.volumeAt(cell,SacrificialFire.class)>0)return false;
        int terrain=floor.map[cell];
        return terrain==Terrain.EMPTY||terrain==Terrain.EMPTY_DECO||terrain==Terrain.EMBERS
                ||terrain==Terrain.GRASS||terrain==Terrain.WATER;
    }

	//trap colors
	public static final int RED     = 0;
	public static final int ORANGE  = 1;
	public static final int YELLOW  = 2;
	public static final int GREEN   = 3;
	public static final int TEAL    = 4;
	public static final int VIOLET  = 5;
	public static final int WHITE   = 6;
	public static final int GREY    = 7;
	public static final int BLACK   = 8;

	//trap shapes
	public static final int DOTS        = 0;
	public static final int WAVES       = 1;
	public static final int GRILL       = 2;
	public static final int STARS       = 3;
	public static final int DIAMOND     = 4;
	public static final int CROSSHAIR   = 5;
	public static final int LARGE_DOT   = 6;

	public int color;
	public int shape;

	public int pos;
	public boolean reclaimed = false; //if this trap was spawned by reclaim trap

	public boolean visible;
	public boolean active = true;
	public boolean disarmedByActivation = true;
	
	public boolean canBeHidden = GENERATION_CAN_BE_HIDDEN;
	public boolean canBeSearched = true;

	//Whether this trap should avoid enclosed areas such as hallways.
	public boolean avoidsClosedSpaces = GENERATION_AVOIDS_CLOSED_SPACES;

	public Trap set(int pos){
		this.pos = pos;
		return this;
	}

	public boolean preservesTerrain() {
		return false;
	}

	/** Returns whether this trap may be placed on the supplied terrain. */
	public boolean canPlaceOnTerrain(int terrain) {
		return terrain == Terrain.EMPTY
				|| terrain == Terrain.GRASS
				|| terrain == Terrain.DOOR
				|| terrain == Terrain.OPEN_DOOR
				|| terrain == Terrain.EMBERS
				|| terrain == Terrain.PEDESTAL
				|| terrain == Terrain.EMPTY_SP
				|| terrain == Terrain.HIGH_GRASS
				|| terrain == Terrain.FURROWED_GRASS
				|| terrain == Terrain.TRAP
				|| terrain == Terrain.INACTIVE_TRAP
				|| terrain == Terrain.EMPTY_DECO
				|| terrain == Terrain.WATER;
	}

	public boolean triggersOnEntry() {
		return false;
	}

	public boolean avoids(Char ch) {
		return false;
	}

	public Trap reveal() {
		visible = true;
		GameScene.updateMap(pos);
		return this;
	}

	public Trap hide() {
		if (canBeHidden) {
			visible = false;
			GameScene.updateMap(pos);
			return this;
		} else {
			return reveal();
		}
	}

	public void trigger() {
		if (active) {
			if (Dungeon.level.heroFOV[pos]) {
				Sample.INSTANCE.play(Assets.Sounds.TRAP);
			}
			if (disarmedByActivation) disarm();
			Dungeon.level.discover(pos, Actor.findChar(pos));
			Bestiary.setSeen(getClass());
			Bestiary.countEncounter(getClass());
            Char c= Actor.findChar(pos);
            CoopParty party=CoopParty.active();
            // The ordinary natural trap's own Reason cost remains separate
            // from the native equipment curse cost. Its authority must not
            // drain a downed or protected commander through indirect triggers.
            boolean reasonTarget=c!=null&&(party==null?c==hero:
                    party.contains(c)&&c.isAlive()&&!party.incapacitated(c)
                            &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(c));
            if(reasonTarget&&c.buff(Reason.class)!=null){
                Reason.loseReason(c,10);
            }
			activate();
		}
	}

	public abstract void activate();

	public void disarm(){
		active = false;
		Dungeon.level.disarmTrap(pos);
	}

	//returns the depth value the trap should use for determining its power
	//Level traps normally use true depth; tower and reclaimed traps use scaling depth.
	protected int scalingDepth(){
		return (Dungeon.branch == TowerLevel.BRANCH
				|| reclaimed
				|| Dungeon.level.traps.get(pos) != this) ? Dungeon.scalingDepth() : Dungeon.depth;
	}

	public String name(){
		return Messages.get(this, "name");
	}

	public String desc() {
		return Messages.get(this, "desc");
	}

	private static final String POS	= "pos";
	private static final String VISIBLE	= "visible";
	private static final String ACTIVE = "active";

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		pos = bundle.getInt( POS );
		visible = bundle.getBoolean( VISIBLE );
		if (bundle.contains(ACTIVE)){
			active = bundle.getBoolean(ACTIVE);
		}
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		bundle.put( POS, pos );
		bundle.put( VISIBLE, visible );
		bundle.put( ACTIVE, active );
	}

	//this buff is used to keep track of hazards recently affecting a character
	public static class HazardAssistTracker extends FlavourBuff{
		public static final float DURATION = 50f;
	}
}
