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

package com.shatteredpixel.shatteredpixeldungeon.items.scrolls;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.MeditationEncounter;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChaosMagicFury;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.returnboss.BlacksmithBossMob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SpecialRoom;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.Camera;
import com.watabou.utils.BArray;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.tweeners.AlphaTweener;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class ScrollOfTeleportation extends Scroll {

	{
		icon = ItemSpriteSheet.Icons.SCROLL_TELEPORT;
	}

	@Override
	public void doRead() {

		detach(curUser.belongings.backpack);
		Sample.INSTANCE.play( Assets.Sounds.READ );
		
		if (teleportPreferringUnseen( curUser )){
			readAnimation();
		}
		identify();

	}
	
	public static boolean teleportToLocation(Char ch, int pos){
		if (WarCommander.protects(ch) || blocksBlacksmithTeleport(ch)) return false;
		if (!Dungeon.level.insideMap(pos) || (Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel
				&& !((com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel) Dungeon.level).allowsTeleportCell(ch, pos))) {
			return false;
		}
		PathFinder.buildDistanceMap(pos, BArray.or(Dungeon.level.passable, Dungeon.level.avoid, null));
		if (PathFinder.distance[ch.pos] == Integer.MAX_VALUE
				|| (!Dungeon.level.passable[pos] && !Dungeon.level.avoid[pos])
				|| (Actor.findChar(pos) != null && Actor.findChar(pos) != ch)){
			if (ch == Dungeon.hero){
				GLog.w( Messages.get(ScrollOfTeleportation.class, "cant_reach") );
			}
			return false;
		}
		
		if (com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active() != null) {
			if (!ch.isAlive() || (com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active().contains(ch) && com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active().incapacitated(ch))
					|| Dungeon.level.pit[pos]
					|| (Char.hasProp(ch,Char.Property.LARGE) && !Dungeon.level.openSpace[pos])) return false;
			ch.move(pos,false);
			if (ch.pos != pos) return false;
			Buff.detach(ch, Roots.class);
			if (ch instanceof Hero) ((Hero)ch).interrupt();
			com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active().refreshVision();
			return true;
		}
		appear( ch, pos );
		Dungeon.level.occupyCell( ch );
		Buff.detach(ch, Roots.class);
		if (ch == Dungeon.hero) {
			Dungeon.observe();
			GameScene.updateFog();
		}
		return true;
		
	}

	public static boolean teleportChar( Char ch ) {
		return teleportChar( ch, ScrollOfTeleportation.class );
	}

	public static boolean teleportChar( Char ch, Class source ) {
		if (WarCommander.protects(ch)) return false;
        if (com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active()!=null)
            return teleportForCoop(ch,source,-1);

		if (!(Dungeon.level instanceof RegularLevel)){
			return teleportInNonRegularLevel( ch, false );
		}

		if (Char.hasProp(ch, Char.Property.IMMOVABLE) || ch.isImmune(source)){
			GLog.w( Messages.get(ScrollOfTeleportation.class, "no_tele") );
			return false;
		}
		
		int count = 20;
		int pos;
		do {
			pos = Dungeon.level.randomRespawnCell( ch );
			if (count-- <= 0) {
				break;
			}
		} while (pos == -1 || Dungeon.level.secret[pos]);
		
		if (pos == -1) {
			
			GLog.w( Messages.get(ScrollOfTeleportation.class, "no_tele") );
			return false;
			
		} else {
			
			appear( ch, pos );
			Dungeon.level.occupyCell( ch );
			Buff.detach(ch, Roots.class);
			
			if (ch == Dungeon.hero) {
				GLog.i( Messages.get(ScrollOfTeleportation.class, "tele") );
				
				Dungeon.observe();
				GameScene.updateFog();
				Dungeon.hero.interrupt();
			}
			return true;
			
		}
	}
	
	public static boolean teleportPreferringUnseen( Hero hero ){
		if (WarCommander.protects(hero)) return false;
		if (Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel) {
			return teleportChar(hero);
		}
		
		if (!(Dungeon.level instanceof RegularLevel)){
			return teleportInNonRegularLevel( hero, true );
		}
		
		RegularLevel level = (RegularLevel) Dungeon.level;
		ArrayList<Integer> candidates = new ArrayList<>();
		
		for (Room r : level.rooms()){
			if (r instanceof SpecialRoom){
				Room.Door entrance = ((SpecialRoom) r).entrance();
				if (entrance == null) continue;
				int entranceCell = level.pointToCell(entrance);
				if (!level.insideMap(entranceCell)) continue;
				int terrain = level.map[entranceCell];
				if (terrain == Terrain.LOCKED_DOOR || terrain == Terrain.CRYSTAL_DOOR || terrain == Terrain.BARRICADE
						|| (terrain != Terrain.SECRET_DOOR && level.heroFOV[entranceCell])) {
					continue;
				}
			}
			
			int cell;
			for (Point p : r.charPlaceablePoints(level)){
				cell = level.pointToCell(p);
				if (level.passable[cell] && !level.visited[cell] && !level.secret[cell] && Actor.findChar(cell) == null){
					candidates.add(cell);
				}
			}
		}
		
		if (candidates.isEmpty()){
			return teleportChar( hero );
		} else {
			int pos = Random.element(candidates);
			boolean secretDoor = false;
			int doorPos = -1;
			if (level.room(pos) instanceof SpecialRoom){
				SpecialRoom room = (SpecialRoom) level.room(pos);
				if (room.entrance() != null){
					doorPos = level.pointToCell(room.entrance());
					for (int i : PathFinder.NEIGHBOURS8){
						int cell = doorPos + i;
						if (level.insideMap(cell) && !room.inside(level.cellToPoint(cell))
								&& level.passable[cell] && Actor.findChar(cell) == null){
							secretDoor = room instanceof SecretRoom;
							pos = cell;
							break;
						}
					}
				}
			}
			GLog.i( Messages.get(ScrollOfTeleportation.class, "tele") );
			appear( hero, pos );
			Dungeon.level.occupyCell( hero );
			Buff.detach(hero, Roots.class);
			if (secretDoor && level.map[doorPos] == Terrain.SECRET_DOOR){
				Sample.INSTANCE.play( Assets.Sounds.SECRET );
				int oldValue = Dungeon.level.map[doorPos];
				GameScene.discoverTile( doorPos, oldValue );
				Dungeon.level.discover( doorPos );
				ScrollOfMagicMapping.discover( doorPos );
			}
			Dungeon.observe();
			GameScene.updateFog();
			return true;
		}
		
	}

	//teleports to a random pathable location on the floor
	//prefers not seen(optional) > not visible > visible
    /** Permanent gateways need a path-connected, nonrecursive anchor, unlike a
     * normal one-way scroll which may land in an isolated regular room. */
    public static boolean teleportForGateway(Char ch,int gatewayCell){
        if(com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active()==null)
            return teleportChar(ch);
        return teleportForCoop(ch,ScrollOfTeleportation.class,gatewayCell);
    }
    /** Original trap-target teleport under the real reclaiming actor.
     * The native connected-household landing rule protects either Hero,
     * without substituting a different identity or bypassing pressure. */
    public static boolean teleportReclaimedTrapForCoop(Hero owner,Char target,int gatewayCell){
        CoopParty party=CoopParty.active();
        if(party==null||owner==null||!party.contains(owner)||party.incapacitated(owner)
                ||!Actor.isCurrentActor(owner)||WarCommander.protects(owner)||target==null||!target.isAlive()
                ||party.incapacitated(target)||WarCommander.protects(target)||target.rejectsAttackDelivery(owner)
                ||party.blocksFriendlyEffect(owner,target))return false;
        boolean moved=teleportForCoop(target,ScrollOfTeleportation.class,gatewayCell,false,party.contains(target));
        if(moved)party.noteFriendlyAction(owner,target);
        return moved;
    }
    /** Player scrolls must not strand either hero behind a locked/secret door.
     * Preserve native preference for unexplored landings, using personal FOV. */
    public static boolean teleportScrollForCoop(Hero reader){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        return party!=null&&party.contains(reader)&&!party.incapacitated(reader)
                &&Actor.isCurrentActor(reader)&&!WarCommander.protects(reader)
                &&teleportForCoop(reader,ScrollOfTeleportation.class,-1,true);
    }
    /** Beacon self-zap uses a connected landing, without the scroll's unexplored preference. */
    public static boolean teleportBeaconForCoop(Hero owner,Hero target){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        return party!=null&&party.contains(owner)&&!party.incapacitated(owner)
                &&Actor.isCurrentActor(owner)&&(owner==target||party.friendlyTarget(owner,target))
                &&!WarCommander.protects(target)&&teleportForCoop(target,ScrollOfTeleportation.class,-1,false,true);
    }
    /** Displacing melee curse uses exactly the actual victim. A party
     * member can be displaced only with current friendly-fire consent and
     * never outside their path-connected landing region. */
    public static boolean teleportDisplacedForCoop(Hero owner,Char target){
        return teleportDisplacedForCoop(owner,owner,target);
    }
    /** A copied Displacing curse is delivered by its scheduled physical
     * clone, never by swapping the process hero. Owner is used only for
     * attribution and bilateral friendly-fire. */
    public static boolean teleportDisplacedForCoop(Char physicalCaster,Hero owner,Char target){
        CoopParty party=CoopParty.active();
        if(party==null||owner==null||!party.contains(owner)||physicalCaster==null||!physicalCaster.isAlive()
                ||!Actor.isCurrentActor(physicalCaster)
                ||(physicalCaster==owner?party.incapacitated(owner):
                    com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.coopClone(owner)!=physicalCaster)
                ||target==null||!target.isAlive()||party.incapacitated(target)
                ||!CoopParty.attackTarget(owner,target)||WarCommander.protects(target))return false;
        boolean moved=teleportForCoop(target,ScrollOfTeleportation.class,-1,false,party.contains(target));
        if(moved)party.noteFriendlyAction(owner,target);
        return moved;
    }
    /** Null-origin native Fury displacement. Authentication is the genuine
     * deferred actor currently executing, not a fake current hero. The
     * original native room draw and retry count are kept on regular maps,
     * with shared FOV and cooperative-safe connected hero landings. */
    public static boolean teleportFuryForCoop(Char caster,Char target) {
        CoopParty party=CoopParty.active();
        if(party==null||!ChaosMagicFury.resolvingFor(caster)||target==null||!target.isAlive()
                ||Actor.findById(target.id())!=target||party.incapacitated(target)
                ||WarCommander.protects(target)||MeditationEncounter.preventMovement(target)
                ||Char.hasProp(target,Char.Property.IMMOVABLE)||blocksBlacksmithTeleport(target))return false;
        Char accountable=party.combatStats().originFor(target,caster);
        if(party.blocksFriendlyEffect(accountable,target))return false;
        Level level=Dungeon.level;
        if(level instanceof RegularLevel&&target.isImmune(ScrollOfTeleportation.class))return false;
        boolean[] passable=Char.hasProp(target,Char.Property.LARGE)?BArray.and(level.passable,level.openSpace,null):level.passable;
        boolean connected=party.contains(target)||!(level instanceof RegularLevel);
        if(connected)PathFinder.buildDistanceMap(target.pos,passable);
        int[] reachable=connected?PathFinder.distance.clone():null;
        int destination=-1;
        if(level instanceof RegularLevel){
            int count=20;
            do {
                destination=level.randomRespawnCell(target);
                if(count--<=0)break;
            }while(destination==-1||level.secret[destination]||!safeFuryLanding(level,destination,passable,reachable));
            // The exhausted native draw can fail. Do not fall back to a
            // different caster or force a landing through a locked region.
            if(destination<0||!safeFuryLanding(level,destination,passable,reachable))return false;
        }else{
            ArrayList<Integer> visible=new ArrayList<>(),unseen=new ArrayList<>();
            for(int i=0;i<level.length();i++)if(safeFuryLanding(level,i,passable,reachable)){
                if(level.heroFOV[i])visible.add(i);else unseen.add(i);
            }
            if(unseen.isEmpty()&&visible.isEmpty())return false;
            destination=Random.element(unseen.isEmpty()?visible:unseen);
        }
        target.move(destination,false);
        if(target.pos!=destination)return false;
        Buff.detach(target,Roots.class);
        if(target instanceof Hero)((Hero)target).interrupt();
        party.noteFriendlyAction(accountable,target);
        party.refreshVision();
        return true;
    }

    private static boolean safeFuryLanding(Level level,int cell,boolean[] passable,int[] reachable){
        return level.insideMap(cell)&&passable[cell]&&!level.pit[cell]&&!level.secret[cell]&&Actor.findChar(cell)==null
                &&(reachable==null||reachable[cell]!=Integer.MAX_VALUE)
                &&level.getTransition(cell)==null&&level.traps.get(cell)==null&&level.plants.get(cell)==null
                &&level.map[cell]!=Terrain.WELL&&com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(cell,
                        com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire.class)==0;
    }
    private static boolean teleportForCoop(Char ch, Class source,int gatewayCell) {
        return teleportForCoop(ch,source,gatewayCell,false);
    }
    private static boolean teleportForCoop(Char ch, Class source,int gatewayCell,boolean playerScroll) {
        return teleportForCoop(ch,source,gatewayCell,playerScroll,playerScroll);
    }
    private static boolean teleportForCoop(Char ch, Class source,int gatewayCell,boolean playerScroll,boolean connectedPlayer) {
        if(Char.hasProp(ch,Char.Property.IMMOVABLE)||ch.isImmune(source)||blocksBlacksmithTeleport(ch))return false;
        Level level=Dungeon.level;
        boolean[] passable=Char.hasProp(ch,Char.Property.LARGE)?BArray.and(level.passable,level.openSpace,null):level.passable;
        boolean regular=level instanceof RegularLevel;
        if(gatewayCell>=0)PathFinder.buildDistanceMap(ch.pos,BArray.or(level.passable,level.avoid,null));
        else if(!regular||connectedPlayer)PathFinder.buildDistanceMap(ch.pos,passable);
        ArrayList<Integer> candidates=new ArrayList<>(), unseen=new ArrayList<>(), unexplored=new ArrayList<>();
        for(int i=0;i<level.length();i++){
            if(!level.insideMap(i)||!passable[i]||level.pit[i]||level.secret[i]||Actor.findChar(i)!=null
                    ||level.traps.get(i)!=null||level.plants.get(i)!=null||i==level.entrance()||i==level.exit()
                    ||((!regular||gatewayCell>=0||connectedPlayer)&&PathFinder.distance[i]==Integer.MAX_VALUE)
                    ||(gatewayCell>=0&&level.distance(gatewayCell,i)<=1))continue;
            int terrain=level.map[i];
            if(terrain!=Terrain.EMPTY&&terrain!=Terrain.EMPTY_DECO&&terrain!=Terrain.GRASS&&terrain!=Terrain.EMBERS)continue;
            if(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(i,
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire.class)>0)continue;
            candidates.add(i);
            if(playerScroll&&!level.visited[i])unexplored.add(i);
            if(ch.fieldOfView==null||!ch.fieldOfView[i])unseen.add(i);
        }
        if(candidates.isEmpty())return false;
        int destination=Random.element(!unexplored.isEmpty()?unexplored:unseen.isEmpty()?candidates:unseen);
        ch.move(destination,false);
        if(ch.pos!=destination)return false;
        Buff.detach(ch,Roots.class);
        if(ch instanceof Hero)((Hero)ch).interrupt();
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active().refreshVision();
        return true;
    }

	private static boolean teleportInNonRegularLevel(Char ch, boolean preferNotSeen ){

		if (Char.hasProp(ch, Char.Property.IMMOVABLE)){
			GLog.w( Messages.get(ScrollOfTeleportation.class, "no_tele") );
			return false;
		}

		ArrayList<Integer> visibleValid = new ArrayList<>();
		ArrayList<Integer> notVisibleValid = new ArrayList<>();
		ArrayList<Integer> notSeenValid = new ArrayList<>();

		boolean[] passable = Dungeon.level.passable;

		if (Char.hasProp(ch, Char.Property.LARGE)){
			passable = BArray.and(passable, Dungeon.level.openSpace, null);
		}

		PathFinder.buildDistanceMap(ch.pos, passable);

		for (int i = 0; i < Dungeon.level.length(); i++){
			if (PathFinder.distance[i] < Integer.MAX_VALUE
					&& !Dungeon.level.secret[i]
					&& Actor.findChar(i) == null){
				if (preferNotSeen && !Dungeon.level.visited[i]){
					notSeenValid.add(i);
				} else if (Dungeon.level.heroFOV[i]){
					visibleValid.add(i);
				} else {
					notVisibleValid.add(i);
				}
			}
		}

		int pos;

		if (!notSeenValid.isEmpty()){
			pos = Random.element(notSeenValid);
		} else if (!notVisibleValid.isEmpty()){
			pos = Random.element(notVisibleValid);
		} else if (!visibleValid.isEmpty()){
			pos = Random.element(visibleValid);
		} else {
			GLog.w( Messages.get(ScrollOfTeleportation.class, "no_tele") );
			return false;
		}

		appear( ch, pos );
		Dungeon.level.occupyCell( ch );

		Buff.detach(ch, Roots.class);

		if (ch == Dungeon.hero) {
			GLog.i( Messages.get(ScrollOfTeleportation.class, "tele") );

			Dungeon.observe();
			GameScene.updateFog();
			Dungeon.hero.interrupt();
		}

		return true;

	}

	/** Original monster-selected destination, settled synchronously on the
	 * headless cooperative world (no sprite callbacks or client authority). */
	public static boolean appearMobForCoop(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob ch, int pos) {
		com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party =
				com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
		Level level = Dungeon.level;
		if (party == null || ch == null || !ch.isAlive() || !level.mobs.contains(ch)
				|| !level.insideMap(pos) || !level.passable[pos] || level.pit[pos] || Actor.findChar(pos)!=null
				|| WarCommander.protects(ch) || blocksBlacksmithTeleport(ch)
				|| MeditationEncounter.preventMovement(ch)) return false;
		ch.move(pos, false);
		party.refreshVision();
		return ch.pos == pos;
	}

	public static void appear( Char ch, int pos ) {
		if (WarCommander.protects(ch) || blocksBlacksmithTeleport(ch)
				|| MeditationEncounter.preventMovement(ch)) return;
		if (ch.sprite == null && Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.minigame.whale.WhaleArenaLevel
				&& ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob
				&& !Dungeon.level.mobs.contains(ch)) return;
		ch.sprite.interruptMotion();


		if (Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[ch.pos]){
			Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
		}

		if (Dungeon.level.heroFOV[ch.pos] && ch != Dungeon.hero ) {
			CellEmitter.get(ch.pos).start(Speck.factory(Speck.LIGHT), 0.2f, 3);
		}

		ch.move( pos, false );
		if (ch.pos == pos) {
			ch.sprite.interruptMotion();
			ch.sprite.place(pos);
		}

		if (ch.invisible == 0) {
			ch.sprite.alpha( 0 );
			ch.sprite.parent.add( new AlphaTweener( ch.sprite, 1, 0.4f ) );
		}

		if (Dungeon.level.heroFOV[pos] || ch == Dungeon.hero ) {
			ch.sprite.emitter().start(Speck.factory(Speck.LIGHT), 0.2f, 3);
		} else {
			if (Camera.main.followTarget() == ch.sprite){
				//clear the follow in this case as the teleport target is going out of vision
				Camera.main.panFollow(null, 5f);
			}
		}
	}

	private static boolean blocksBlacksmithTeleport(Char ch) {
		// Keep scripted self-movement in the encounter independent of external teleportation.
		return ch instanceof BlacksmithBossMob && Char.hasProp(ch, Char.Property.IMMOVABLE);
	}

	//just plays the VFX for teleporting, without any position changes, does re-press cells though
	public static void appearVFX( Char ch ){
		if (Dungeon.level.heroFOV[ch.pos]){
			Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
		}

		Dungeon.level.occupyCell(ch);

		if (ch.invisible == 0) {
			ch.sprite.alpha( 0 );
			ch.sprite.parent.add( new AlphaTweener( ch.sprite, 1, 0.4f ) );
		}

		if (Dungeon.level.heroFOV[ch.pos]) {
			ch.sprite.emitter().start(Speck.factory(Speck.LIGHT), 0.2f, 3);
		}
	}
	
	@Override
    public int value() {
        return Scroll.value(ScrollOfTeleportation.class, quantity, isKnown());
    }
}
