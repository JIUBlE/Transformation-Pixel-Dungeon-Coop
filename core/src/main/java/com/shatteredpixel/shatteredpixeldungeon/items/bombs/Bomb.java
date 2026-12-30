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

package com.shatteredpixel.shatteredpixeldungeon.items.bombs;

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.BlacksmithWebAnchor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Honeypot;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.MetalShard;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.AlchemyScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;

public class Bomb extends Item {
	
	{
		image = ItemSpriteSheet.BOMB;

		defaultAction = AC_LIGHTTHROW;
		usesTargeting = true;

		stackable = true;
	}

	public Fuse fuse;

	//FIXME using a static variable for this is kinda gross, should be a better way
	private static boolean lightingFuse = false;

	private static final String AC_LIGHTTHROW = "LIGHTTHROW";

	@Override
	public boolean isSimilar(Item item) {
		return super.isSimilar(item) && this.fuse == ((Bomb) item).fuse;
	}
	
	public boolean explodesDestructively(){
		return true;
	}

	protected int explosionRange(){
		return 1;
	}

	/** Called after this bomb has finished resolving its direct character hits. */
	protected void onExplosionComplete(ArrayList<Char> affectedChars) {
	}

	/**
	 * Returns whether the bomb participates in the bomb-related talent rules.
	 * Regrowth Bomb is intentionally excluded because it does not deal damage.
	 */
	public static boolean supportsBombTalents(Bomb bomb) {
		return !(bomb instanceof RegrowthBomb);
	}

	/** Applies Bomb Maniac's damage multiplier to a bomb or bomb-like effect. */
	public static int damageWithBombTalents(Hero hero, int damage) {
		if (hero != null && hero.hasTalent(Talent.BOMB_MANIAC)) {
			damage *= 1 + hero.pointsInTalent(Talent.BOMB_MANIAC) * 0.25f;
		}
		return damage;
	}

	/** Applies Bomb Maniac's damage multiplier when the source is a Bomb. */
	public static int damageWithBombTalents(Bomb bomb, Hero hero, int damage) {
		return supportsBombTalents(bomb) ? damageWithBombTalents(hero, damage) : damage;
	}

	/** Applies Shock Bomb once to a non-hero target. */
	public static void applyShockBomb(Hero hero, Char target) {
		if (hero != null && target != hero && hero.hasTalent(Talent.SHOCK_BOMB)) {
			Buff.affect(target, Paralysis.class, hero.pointsInTalent(Talent.SHOCK_BOMB));
		}
	}

	/** Applies Shock Bomb when the source is a Bomb. */
	public static void applyShockBomb(Bomb bomb, Hero hero, Char target) {
		if (supportsBombTalents(bomb)) {
			applyShockBomb(hero, target);
		}
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions( hero );
		actions.add ( AC_LIGHTTHROW );
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {

		if (action.equals(AC_LIGHTTHROW)) {
			lightingFuse = true;
			action = AC_THROW;
		} else
			lightingFuse = false;

		super.execute(hero, action);
	}

	protected Fuse createFuse(){
		return new Fuse();
	}

	@Override
	public void onThrow( int cell ) {
		if (!Dungeon.level.pit[ cell ] && lightingFuse) {
			Actor.addDelayed(fuse = createFuse().ignite(this), 2);
		}
		super.onThrow( cell );
	}

	@Override
	public boolean doPickUp(Hero hero, int pos) {
        if(CoopParty.active()!=null&&fuse instanceof CoopFuse){
            // A successful native pickup defuses the exact ground unit.
            // With a full bag an invalid input may not mutate the fuse.
            Fuse prior=fuse;fuse=null;
            if(!super.doPickUp(hero,pos)){fuse=prior;return false;}
            prior.snuff();GLog.w(Messages.get(this,"snuff_fuse"));
            return true;
        }
		if (fuse != null) {
			GLog.w( Messages.get(this, "snuff_fuse") );
			fuse = null;
		}
		return super.doPickUp(hero, pos);
	}

    /** Audited synchronous range-one blasts share the original geometry.
     * Enhanced/armed bombs have distinct callbacks or actor ownership and
     * must not enter through this boundary. A stack can be inspected for
     * loading; the effect itself requires an already detached unit. */
    private transient boolean coopBlastResolved;
    // A falling native conjuration carries its actual casting seat through
    // the physical Dungeon item-event queue, not an active floor actor.
    private int coopChasmSpiderOwnerId;

    public final boolean coopExplosionTypeAllowed() {
        Class<?> type=getClass();
        return !coopBlastResolved&&fuse==null&&(type==Bomb.class||type==ConjuredBomb.class
                ||type==Explosive.ExplosiveCurseBomb.class);
    }

    private static ArrayList<Integer> auditedBlastCells(int center){return auditedBlastCells(center,null);}
    private static ArrayList<Integer> auditedBlastCells(int center,Bomb ignore){return auditedBlastCells(center,ignore,1);}
    private static ArrayList<Integer> auditedBlastCells(int center,Bomb ignore,int range){
        Level l=Dungeon.level;
        if(l==null||!l.insideMap(center))return null;
        boolean[] explodable=BArray.not(l.solid,null);
        BArray.or(l.flamable,explodable,explodable);
        PathFinder.buildDistanceMap(center,explodable,range);
        ArrayList<Integer> cells=new ArrayList<>();
        for(int c=0;c<l.length();c++)if(PathFinder.distance[c]!=Integer.MAX_VALUE){
            if(!l.insideMap(c)||BlacksmithWebAnchor.existsAt(c))return null;
            if(l.flamable[c]){
                int t=l.map[c];
                if(l.traps.get(c)!=null||l.plants.get(c)!=null
                        ||(t!=Terrain.GRASS&&t!=Terrain.HIGH_GRASS&&t!=Terrain.DOOR
                        &&t!=Terrain.OPEN_DOOR&&t!=Terrain.BARRICADE))return null;
            }
            Heap heap=l.heaps.get(c);
            if(heap!=null&&heap.type==Heap.Type.HEAP)for(Item i:heap.items){
                if(i==ignore||i.unique||i.isUpgradable()||i instanceof EquipableItem)continue;
                // Native heap callbacks could shatter a potion, transform
                // a honeypot or chain into a different explosive. Do not
                // silently remove those items or lose their provenance.
                if(i instanceof Potion||i instanceof Bomb||i instanceof Honeypot.ShatteredPot)return null;
            }
            cells.add(c);
        }
        return cells;
    }

    /** Pure geometry/item safety preflight (apart from PathFinder scratch).
     * Callers validate the relevant exact physical input before spending. */
    public static boolean coopBlastAllowed(int center){
        return CoopParty.active()!=null&&auditedBlastCells(center)!=null;
    }

    private boolean coopSpider(){return getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar.Spider.class
            ||getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar.SmallSpider.class;}
    private boolean coopSmallSpider(){return getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar.SmallSpider.class;}
    private int coopRange(Hero h){return coopSpider()&&!coopSmallSpider()?1+h.pointsInTalent(Talent.POWER_GUNPOWDER)/2:1;}
    public static boolean coopSpiderLandingAllowed(Hero owner,int cell){
        Level l=Dungeon.level;
        CoopParty party=CoopParty.active();
        if(party==null||!party.contains(owner)||l==null||!l.insideMap(cell))return false;
        // A visible actual chasm is the original unlit throw route. It
        // cannot inspect the next floor, reserve a blast or borrow any owner.
        if(l.pit[cell])return l.map[cell]==Terrain.CHASM&&l.heaps.get(cell)==null;
        if(l.solid[cell]||!l.passable[cell]||l.map[cell]==Terrain.WELL||l.getTransition(cell)!=null
                ||l.traps.get(cell)!=null||l.plants.get(cell)!=null)return false;
        Heap heap=l.heaps.get(cell);
        return (heap==null||heap.type==Heap.Type.HEAP)&&auditedBlastCells(cell,null,1+owner.pointsInTalent(Talent.POWER_GUNPOWDER)/2)!=null;
    }
    /** Conjured original Spider Jar item, never a portable/loot source.
     * Main and small spiders use their original tick counters and owner. */
    public static boolean armSpiderForCoop(Hero owner,int cell){
        CoopParty party=CoopParty.active();
        if(party==null||!party.contains(owner)||!Actor.isCurrentActor(owner)||!coopSpiderLandingAllowed(owner,cell))return false;
        Bomb spider=new com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar.Spider();
        if(Dungeon.level.pit[cell]){
            spider.coopChasmSpiderOwnerId=owner.id();
            Dungeon.level.drop(spider,cell);
            ArrayList<Item> pending=Dungeon.droppedItems.get(Dungeon.chasmDropKeyForLocation(Dungeon.depth,Dungeon.branch));
            if(pending==null||!pending.contains(spider)||spider.fuse!=null)
                throw new IllegalStateException("Native Spider Jar failed to enter its chasm queue");
            return true;
        }
        return armOwnedSpider(owner,spider,cell);
    }

    /** Native Pitfall and the ordinary chasm drop can remove an already lit
     * exact Spider/SmallSpider. The old floor loses its active actor; the
     * next native arrival creates a fresh original fuse for the same owner. */
    public final void preserveCoopSpiderFall(){
        CoopParty party=CoopParty.active();
        if(party==null||!coopSpider()||quantity()!=1||!(fuse instanceof CoopFuse))return;
        CoopFuse live=(CoopFuse)fuse;
        Actor owner=Actor.findById(live.ownerId);
        if(live.bomb!=this||Actor.findById(live.id())!=live||!(owner instanceof Hero)||!party.contains((Hero)owner)
                ||party.ownerOf(this)!=null)return;
        coopChasmSpiderOwnerId=owner.id();
        fuse=null;live.snuff();
    }

    public final boolean coopPendingChasmSpider(){
        return coopSpider()&&quantity()==1&&fuse==null&&coopChasmSpiderOwnerId>0;
    }

    /** Only the exact authoritative queued item's native arrival resolver
     * enters here. A hidden unsafe destination never causes a reroll and
     * cannot be probed by an unspent client input. Leave it physically queued. */
    public final boolean deliverCoopChasmSpider(int cell){
        CoopParty party=CoopParty.active();Level level=Dungeon.level;
        if(party==null||!coopPendingChasmSpider()||level==null||!level.insideMap(cell)||level.pit[cell]
                ||party.ownerOf(this)!=null)return false;
        Actor actor=Actor.findById(coopChasmSpiderOwnerId);
        if(!(actor instanceof Hero)||!party.contains((Hero)actor))return false;
        Hero owner=(Hero)actor;
        if(level.solid[cell]||!level.passable[cell]||level.map[cell]==Terrain.WELL||level.getTransition(cell)!=null
                ||level.traps.get(cell)!=null||level.plants.get(cell)!=null)return false;
        Heap heap=level.heaps.get(cell);
        if(heap!=null&&heap.type!=Heap.Type.HEAP||auditedBlastCells(cell,null,coopRange(owner))==null)return false;
        if(!armOwnedSpider(owner,this,cell))return false;
        coopChasmSpiderOwnerId=0;
        // Publish the original timed threat in the new floor's first frame,
        // not a misleading exploration/transition input window.
        party.refreshVision();
        return true;
    }

    private static boolean armOwnedSpider(Hero owner,Bomb spider,int cell){
        if(spider==null||!spider.coopSpider()||spider.fuse!=null
                ||auditedBlastCells(cell,null,spider.coopRange(owner))==null)return false;
        spider.fuse=new CoopFuse(owner.id()).ignite(spider);
        Actor.add(spider.fuse); // native Spider.armAt immediately registers
        Heap heap=Dungeon.level.drop(spider,cell);
        if(heap==null||!heap.items.contains(spider))throw new IllegalStateException("native Spider Jar did not land");
        return true;
    }

    /** Resolve one real native blast synchronously. No implicit item,
     * charge, ammunition or time consumption: the due owner's native
     * physical action validates and commits those exactly once itself.
     * This source may be a detached normal bomb or a transient conjuration,
     * never an inventory/heap bomb or an unexamined bomb subclass. */
    public final boolean explodeForCoop(Hero owner,int center){
        CoopParty party=CoopParty.active();
        if(party==null||owner==null||!party.contains(owner)||!owner.isAlive()
                ||party.incapacitated(owner)||!Actor.isCurrentActor(owner)||!coopExplosionTypeAllowed())return false;
        return resolveCoopBlast(party,owner,center);
    }

    /** Only the original physical clone's copied Explosive curse enters this
     * overloaded authority path. Its blast center and damage source stay
     * physical; the actual owner's talent and FF policy remain personal. */
    public final boolean explodeForShadowCopy(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly clone,
                                              Hero owner,int center){
        CoopParty party=CoopParty.active();
        if(party==null||owner==null||!party.contains(owner)||clone==null||!clone.isAlive()
                ||!Actor.isCurrentActor(clone)||getClass()!=Explosive.ExplosiveCurseBomb.class
                ||com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.coopClone(owner)!=clone
                ||!coopExplosionTypeAllowed())return false;
        return resolveCoopBlast(party,owner,clone,center);
    }

    /** Native hostile copied curse. The observed hero is not the caster
     * and must never lend talent effects or friendly-fire immunity. */
    public final boolean explodeForHostileReplica(
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.HeroReplicaMob replica,
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon weapon,int center){
        CoopParty party=CoopParty.active();
        if(party==null||replica==null||!replica.coopVirtualWeapon(weapon)
                ||!(weapon.enchantment instanceof Explosive)
                ||getClass()!=Explosive.ExplosiveCurseBomb.class||!coopExplosionTypeAllowed()
                ||!Dungeon.level.mobs.contains(replica))return false;
        Char actualOwner=CoopParty.summonOwner(replica);
        return resolveCoopBlast(party,party.contains(actualOwner)?(Hero)actualOwner:null,replica,center);
    }

    /** Internal only: dispatched by the due, already verified detached fuse
     * as well as a due active owner. The original fuse persists even when
     * its thrower is subsequently downed or lost. */
    private boolean resolveCoopBlast(CoopParty party,Hero owner,int center){
        return resolveCoopBlast(party,owner,owner,center);
    }
    private boolean resolveCoopBlast(CoopParty party,Hero owner,Char physicalCaster,int center){
        boolean unownedReplica=owner==null&&physicalCaster instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.HeroReplicaMob
                &&getClass()==Explosive.ExplosiveCurseBomb.class&&Actor.isCurrentActor(physicalCaster);
        if(CoopParty.active()!=party||!party.contains(owner)&&!unownedReplica||(!coopExplosionTypeAllowed()&&!coopSpider())||coopBlastResolved||fuse!=null
                ||quantity()!=1||party.ownerOf(this)!=null)return false;
        Level l=Dungeon.level;
        for(Heap heap:l.heaps.valueList())if(heap.items.contains(this))return false;
        ArrayList<Integer> cells=auditedBlastCells(center,null,coopRange(owner));
        if(cells==null)return false;
        coopBlastResolved=true;
        ArrayList<Char> victims=new ArrayList<>();
        for(int c:cells){Char ch=Actor.findChar(c);if(ch!=null)victims.add(ch);}
        for(int c:cells){
            if(l.flamable[c])l.destroy(c);
            Heap heap=l.heaps.get(c);if(heap!=null)heap.explode();
        }
        // The original damage ordering is map-cell order and DR is
        // applied after the actual caster's native talent multiplier.
        for(Char ch:victims){
            if(!ch.isAlive()||party.incapacitated(ch)||party.blocksFriendlyEffect(owner,ch)||WarCommander.protects(ch))continue;
            int dmg;
            if(coopSpider()){
                int min=20,max=40;
                if(coopSmallSpider()){
                    int rank=owner.pointsInTalent(Talent.FIREWORK);
                    min=rank>0?5+rank/2*5:0;max=(rank>1?10:0)+rank/2*10;
                }else{
                    int rank=owner.pointsInTalent(Talent.POWER_GUNPOWDER);
                    min+=((1+rank)/2)*5;max+=((1+rank)/2)*15;
                }
                dmg=damageWithBombTalents(owner,Random.NormalIntRange(min,max));
                if(ch instanceof Hero)dmg*=1.5f;
                dmg-=ch.drRoll();
            }else dmg=damageWithBombTalents(this,owner,Random.NormalIntRange(4+Dungeon.scalingDepth(),12+3*Dungeon.scalingDepth()))-ch.drRoll();
            final int hit=dmg;
            if(hit>0)party.combatStats().withActorEffect(physicalCaster,ch,this,()->ch.damage(hit,this,DamageTag.PHYSICAL));
            if(ch.isAlive()&&!party.incapacitated(ch)){
                if(coopSpider()&&!coopSmallSpider()&&owner.hasTalent(Talent.TEA_STAINS)){
                    int rank=owner.pointsInTalent(Talent.TEA_STAINS),duration=rank>3?8:5;
                    if(Random.Int(Math.min(rank,2))==0)Buff.affect(ch,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning.class).extendFromCast(duration,owner);
                    else Buff.affect(ch,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill.class,duration);
                    if(rank>2)Buff.affect(ch,Paralysis.class,5);
                }
                applyShockBomb(this,owner,ch);
            }
        }
        // All three exact admitted classes have an empty completion hook.
        onExplosionComplete(victims);
        for(int k:PathFinder.NEIGHBOURS9)l.destroyRegionDeco(center+k);
        party.refreshVision();
        if(coopSpider()&&!coopSmallSpider()&&owner.hasTalent(Talent.FIREWORK)){
            if(!armOwnedSpider(owner,new com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar.SmallSpider(),center))
                throw new IllegalStateException("verified native small spider landing changed");
        }
        return true;
    }

    /** Private inventory offer for LIGHT & THROW. No enhanced bomb/armed
     * stack, unidentified subclass, raid item or borrowed handle is admitted. */
    public final boolean coopThrowAllowed(Hero owner){
        CoopParty party=CoopParty.active();
        return party!=null&&owner!=null&&party.contains(owner)&&owner.isAlive()&&!party.incapacitated(owner)
                &&getClass()==Bomb.class&&coopExplosionTypeAllowed()&&quantity()>0
                &&whaleOwner()==0&&!isExtractionRaidLoot()&&!Challenges.isItemBlocked(this)
                &&!owner.belongings.lostInventory()&&owner.belongings.backpack.contains(this)
                &&party.ownerOf(this)==owner&&Dungeon.branch==0&&!WarCommander.protects(owner);
    }

    public final boolean coopCanThrow(Hero owner,int cell){
        if(!coopThrowAllowed(owner))return false;
        Level l=Dungeon.level;
        if(!l.insideMap(cell)||owner.fieldOfView==null||!owner.fieldOfView[cell]
                ||l.pit[cell]||l.solid[cell]||!l.passable[cell]||l.map[cell]==Terrain.WELL
                ||l.getTransition(cell)!=null||l.plants.get(cell)!=null||l.traps.get(cell)!=null
                ||(cell!=owner.pos&&throwPos(owner,cell)!=cell))return false;
        Heap heap=l.heaps.get(cell);
        // No redirected drop into a locked chest, hidden container or sale.
        return (heap==null||heap.type==Heap.Type.HEAP)&&coopBlastAllowed(cell);
    }

    public final boolean throwForCoop(Hero owner,int cell){
        if(!Actor.isCurrentActor(owner)||owner.sprite!=null||!coopCanThrow(owner,cell))return false;
        CoopParty party=CoopParty.active();
        Hero previous=curUser;Item previousItem=curItem;
        try{
            curUser=owner;curItem=this;
            Char victim=Actor.findChar(cell);
            owner.beginRangedAction();
            float delay=castDelay(owner,cell);
            Ballistica shot=new Ballistica(owner.pos,cell,Ballistica.WONT_STOP);
            int dist=Math.min(256,shot.path.indexOf(cell));int[] edges=new int[Math.max(0,dist)*2];
            for(int i=0;i<dist;i++){edges[2*i]=shot.path.get(i);edges[2*i+1]=shot.path.get(i+1);}
            Item detached=detach(owner.belongings.backpack);
            if(detached==null||detached.getClass()!=Bomb.class||detached.quantity()!=1)
                throw new IllegalStateException("Verified bomb could not detach");
            Bomb physical=(Bomb)detached;curItem=physical;
            if(victim==null)owner.spend(delay);
            physical.fuse=new CoopFuse(owner.id()).ignite(physical);
            Actor.addDelayed(physical.fuse,2f);
            // Native Item landing (including the scoped owner's FEINT)
            // without the solo Bomb.lightingFuse global or sprite selector.
            physical.onThrow(physical,cell);
            Heap landing=Dungeon.level.heaps.get(cell);
            if(landing==null||!landing.items.contains(physical))throw new IllegalStateException("Physical lit bomb did not land");
            if(victim!=null){
                if(victim.isAlive()&&!WarCommander.protects(victim)&&Actor.isHostile(owner,victim)
                        &&owner.hasTalent(Talent.IMPROVISED_PROJECTILES)&&owner.buff(Talent.ImprovisedProjectileCooldown.class)==null){
                    Buff.affect(victim,Blindness.class,1f+owner.pointsInTalent(Talent.IMPROVISED_PROJECTILES));
                    Buff.affect(owner,Talent.ImprovisedProjectileCooldown.class,20f);
                }
                if(owner.buff(Talent.LethalMomentumTracker.class)!=null){
                    owner.buff(Talent.LethalMomentumTracker.class).detach();delay=0;
                }
                owner.spend(delay);
            }
            party.recordWandTrace(owner,edges,0xFFE0A05A,new int[0]);owner.next();
            return true;
        }finally{curUser=previous;curItem=previousItem;}
    }

    /** Only an actual registered, exact normal ground fuse may be defused
     * through the normal pickup interaction. It is not portable/market stock. */
    public final boolean coopLitPickupAllowed(){
        return getClass()==Bomb.class&&quantity()==1&&whaleOwner()==0&&!isExtractionRaidLoot()
                &&!Challenges.isItemBlocked(this)&&fuse instanceof CoopFuse&&Actor.findById(fuse.id())==fuse;
    }

    private static Heap coopHeap(Fuse fuse,Level level){
        if(level==null||fuse==null||fuse.bomb==null||fuse.bomb.fuse!=fuse)return null;
        for(Heap heap:level.heaps.valueList())if(heap.type==Heap.Type.HEAP&&heap.items.contains(fuse.bomb))return heap;
        return null;
    }

    /** Stop missing heap actors before any checkpoint/next floor can retain
     * an orphan timer (e.g. an unrelated native heap destruction). */
    public static void reconcileCoopFuses(Level level){
        for(Actor a:Actor.all())if(a instanceof CoopFuse&&!Actor.isCurrentActor(a)){
            CoopFuse fuse=(CoopFuse)a;
            if(coopHeap(fuse,level)==null)fuse.cancel();
        }
    }

    public static boolean hasCoopFuse(Level level){
        for(Actor a:Actor.all())if(a instanceof CoopFuse&&coopHeap((CoopFuse)a,level)!=null)return true;
        return false;
    }

    /** The normal fuse appears as the same visible bomb-area warning used by
     * native bomb hazards. Neither identity nor fogged cells are published. */
    public static int[] coopWarningCells(Level level){
        java.util.BitSet warning=new java.util.BitSet(level.length());
        for(Actor a:Actor.all())if(a instanceof CoopFuse){
            Heap heap=coopHeap((CoopFuse)a,level);
            if(heap==null)continue;
            boolean[] explodable=BArray.not(level.solid,null);
            BArray.or(level.flamable,explodable,explodable);
            Actor origin=Actor.findById(((CoopFuse)a).ownerId);
            int range=origin instanceof Hero?((CoopFuse)a).bomb.coopRange((Hero)origin):1;
            PathFinder.buildDistanceMap(heap.pos,explodable,range);
            for(int c=0;c<level.length();c++)if(level.insideMap(c)&&PathFinder.distance[c]!=Integer.MAX_VALUE)warning.set(c);
        }
        return warning.stream().toArray();
    }

    /** A live fuse disallows shared transitions, so only the active floor
     * can legitimately contain one. Reject corrupted retained floor data. */
    public static void validateCoopRetainedFloor(Level level){
        for(Heap heap:level.heaps.valueList())for(Item item:heap.items)
            if(item instanceof Bomb&&((Bomb)item).fuse!=null)
                throw new IllegalStateException("A cooperative retained floor cannot have an active bomb fuse");
    }

    /** Decode the heap without registering its fuse until both heroes and
     * the other actors have their original IDs at local time zero. */
    public static void registerCoopRestoredFuses(Level level,Hero first,Hero second){
        for(Heap heap:level.heaps.valueList())for(Item item:heap.items)if(item instanceof Bomb&&((Bomb)item).fuse!=null){
            Bomb physical=(Bomb)item;
            if(physical.getClass()!=Bomb.class&&!physical.coopSpider()||physical.quantity()!=1||heap.type!=Heap.Type.HEAP
                    ||!(physical.fuse instanceof CoopFuse))throw new IllegalStateException("Invalid native cooperative fuse item");
            CoopFuse fuse=(CoopFuse)physical.fuse;
            if(fuse.bomb!=physical||fuse.ownerId!=first.id()&&fuse.ownerId!=second.id()
                    ||Actor.findById(fuse.id())!=null||!Float.isFinite(fuse.cooldown())||fuse.cooldown()<0
                    ||fuse.ticks<0||fuse.ticks>14||!physical.coopSpider()&&fuse.ticks!=0
                    ||physical.coopSpider()&&!physical.coopSmallSpider()&&fuse.ticks>2)
                throw new IllegalStateException("Invalid native cooperative fuse actor");
            Actor.add(fuse);
        }
    }

    /** Exact ordinary natural trap retains its original anonymous Bomb
     * callback, damage, terrain and heap behavior but has no hero caster.
     * In particular a trap triggered by another actor cannot borrow the
     * primary hero's BOMB_MANIAC or SHOCK_BOMB ranks. */
    public final void explodeForNaturalTrap(com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap trap){
        CoopParty party=CoopParty.active();
        if(party==null||trap==null||trap.getClass()!=com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap.class
                ||trap.reclaimed||getClass().getEnclosingClass()!=trap.getClass()||fuse!=null
                ||Dungeon.level==null||!Dungeon.level.insideMap(trap.pos))
            throw new IllegalStateException("Invalid native unowned explosive trap");
        explodeNative(trap.pos,null,party);
    }

    /** Native delayed ground flame ignites an exact, physically present,
     * ordinary unlit bomb stack once. A stack is consumed as one blast in
     * the original Heap.burn path; no synthetic split or fuse is created.
     * Other variants, active fuses and currently unsafe volatile callbacks
     * retain their actual physical state for their own audited route. */
    public final boolean igniteFromCoopFlame(Heap heap,Char source){
        CoopParty party=CoopParty.active();Level floor=Dungeon.level;
        if(party==null||floor==null||heap==null||!floor.insideMap(heap.pos)
                ||floor.heaps.get(heap.pos)!=heap||heap.type!=Heap.Type.HEAP
                ||!heap.items.contains(this)||party.ownerOf(this)!=null
                ||getClass()!=Bomb.class||fuse!=null||quantity()<=0||coopBlastResolved
                ||whaleOwner()!=0||isExtractionRaidLoot()||Challenges.isItemBlocked(this)
                ||source!=null&&(!(source instanceof Hero)||!party.contains(source)
                    ||Actor.findById(source.id())!=source))return false;
        // No raw direct heap burn, client input or other scripted source
        // may use this narrow callback. Inferno invokes the original Fire
        // cell routine while its own registered native blob actor is current.
        Actor fire=floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class);
        Actor inferno=floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno.class);
        Actor cursed=floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CursedFlame.class);
        if(!(Actor.isCurrentActor(fire)&&fire.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class)
                &&!(Actor.isCurrentActor(inferno)&&inferno.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno.class)
                &&!(Actor.isCurrentActor(cursed)&&cursed.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CursedFlame.class))return false;
        if(auditedBlastCells(heap.pos,this)==null)return false;
        int center=heap.pos;
        coopBlastResolved=true;
        heap.remove(this);
        explodeNative(center,(Hero)source,party);
        return true;
    }

	public void explode(int cell){
        explodeNative(cell,Dungeon.hero,null);
    }

    private void explodeNative(int cell,Hero hero,CoopParty environment){
		//We're blowing up, so no need for a fuse anymore.
		this.fuse = null;

		Sample.INSTANCE.play( Assets.Sounds.BLAST );

		if (explodesDestructively()) {

			ArrayList<Integer> affectedCells = new ArrayList<>();
			ArrayList<Char> affectedChars = new ArrayList<>();
			
			if (ShatteredPixelDungeon.scene() instanceof GameScene && Dungeon.level.heroFOV[cell] ) {
				CellEmitter.center(cell).burst(BlastParticle.FACTORY, 30);
			}
			
			boolean terrainAffected = false;
			boolean[] explodable = new boolean[Dungeon.level.length()];
			BArray.not( Dungeon.level.solid, explodable);
			BArray.or( Dungeon.level.flamable, explodable, explodable);
			PathFinder.buildDistanceMap( cell, explodable, explosionRange() );
			for (int i = 0; i < PathFinder.distance.length; i++) {
				if (PathFinder.distance[i] != Integer.MAX_VALUE) {
					affectedCells.add(i);
					Char ch = Actor.findChar(i);
					if (ch != null) {
						affectedChars.add(ch);
					}
				}
			}

			for (int i : affectedCells){
				if (ShatteredPixelDungeon.scene() instanceof GameScene && Dungeon.level.heroFOV[i]) {
					CellEmitter.get(i).burst(SmokeParticle.FACTORY, 4);
				}

				if (Dungeon.level.flamable[i]) {
					Dungeon.level.destroy(i);
					GameScene.updateMap(i);
					terrainAffected = true;
				}

				//destroys items / triggers bombs caught in the blast.
				Heap heap = Dungeon.level.heaps.get(i);
				if (heap != null) {
                    if(environment==null)heap.explode();
                    else heap.explodeFromNaturalBlast();
				}
			}
			
			for (Char ch : affectedChars){

				//if they have already been killed by another bomb
				if(!ch.isAlive()||environment!=null&&(environment.incapacitated(ch)
                        ||WarCommander.protects(ch)||environment.blocksFriendlyEffect(hero,ch))){
					continue;
				}

				int dmg = Random.NormalIntRange(4 + Dungeon.scalingDepth(), 12 + 3*Dungeon.scalingDepth());
				dmg = damageWithBombTalents(this, hero, dmg);
				dmg -= ch.drRoll();


				if (dmg > 0) {
                    final int hit=dmg;
                    if(environment!=null&&hero!=null)
                        environment.combatStats().withActorEffect(hero,ch,this,()->ch.damage(hit,this,DamageTag.PHYSICAL));
                    else ch.damage(dmg, this, DamageTag.PHYSICAL);
				}
                if(environment==null||ch.isAlive()&&!environment.incapacitated(ch))applyShockBomb(this, hero, ch);

				
				if (environment==null && hero != null && ch == hero && !ch.isAlive()) {
					if (this instanceof ConjuredBomb){
						Badges.validateDeathFromFriendlyMagic();
					}
					GLog.n(Messages.get(this, "ondeath"));
					Dungeon.fail(this);
				}
			}
			

			onExplosionComplete(affectedChars);

			for (int p = 0; p < PathFinder.NEIGHBOURS9.length; p++) {
				int i = cell + PathFinder.NEIGHBOURS9[p];
				if (Dungeon.level.destroyRegionDeco(i)){
                    if(environment==null||ShatteredPixelDungeon.scene() instanceof GameScene)Splash.at(i, 0x555555, 10);
					Sample.INSTANCE.play( Assets.Sounds.MINE, 0.6f );
					GameScene.updateMap(i);
					terrainAffected = true;
				}
			}
            if(environment!=null)environment.refreshVision();
			else if (terrainAffected) {
				Dungeon.observe();
			}
		}
	}
	
	@Override
	public boolean isUpgradable() {
		return false;
	}
	
	@Override
	public boolean isIdentified() {
		return true;
	}
	
	@Override
	public Item random() {
		return randomType(null) == DoubleBomb.class ? new DoubleBomb() : this;
	}

	public static Class<? extends Bomb> randomType(java.util.Random generator) {
		int roll = generator == null ? Random.Int(4) : generator.nextInt(4);
		return roll == 0 ? DoubleBomb.class : Bomb.class;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return fuse != null ? new ItemSprite.Glowing( 0xFF0000, 0.6f) : null;
	}

	@Override
    public int value() {
        return value(quantity);
    }

    public static int value(int quantity) {
		return 15 * quantity;
	}
	
	@Override
	public String desc() {
		int depth = hero == null ? 1 : Dungeon.scalingDepth();
		String desc = Messages.get(this, "desc", 4+depth, 12+3*depth);
		if (fuse == null) {
			return desc + "\n\n" + Messages.get(this, "desc_fuse");
		} else {
			return desc + "\n\n" + Messages.get(this, "desc_burning");
		}
	}

	private static final String FUSE = "fuse";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put( FUSE, fuse );
        if(coopPendingChasmSpider())bundle.put("coop_chasm_spider_owner",coopChasmSpiderOwnerId);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
        coopChasmSpiderOwnerId=coopSpider()?bundle.getInt("coop_chasm_spider_owner"):0;
		if (bundle.contains( FUSE )){
            fuse=((Fuse)bundle.get(FUSE)).ignite(this);
            coopChasmSpiderOwnerId=0;
            if(!(fuse instanceof CoopFuse))Actor.add(fuse);
        }
	}

	//used to track the death from friendly magic badge, if an explosion was conjured by magic
	public static class ConjuredBomb extends Bomb{};

	public static class Fuse extends Actor{

		{
			actPriority = BLOB_PRIO+1; //after hero, before other actors
		}

		protected Bomb bomb;

		public Fuse ignite(Bomb bomb){
			this.bomb = bomb;
			return this;
		}

		@Override
		protected boolean act() {

			//something caused our bomb to explode early, or be defused. Do nothing.
			if (bomb.fuse != this){
				snuff();
				return true;
			}

			//look for our bomb, remove it from its heap, and blow it up.
			for (Heap heap : Dungeon.level.heaps.valueList()) {
				if (heap.items.contains(bomb)) {

					trigger(heap);
					return true;
				}
			}

			//can't find our bomb, something must have removed it, do nothing.
			bomb.fuse = null;
			snuff();
			return true;
		}

		protected void trigger(Heap heap){
			heap.remove(bomb);
			Catalog.countUse(bomb.getClass());
			bomb.explode(heap.pos);
			snuff();
		}

		public boolean freeze(){
			bomb.fuse = null;
			snuff();
			return true;
		}

		public void snuff(){
			Actor.remove( this );
		}
	}


    /** Same native 2-turn Fuse priority, exact ground-unit identity and
     * explicit persisted owner; never runs the global Dungeon.hero blast. */
    public static final class CoopFuse extends Fuse{
        private int ownerId,ticks;
        public int ticks(){return ticks;}
        public CoopFuse(){}
        private CoopFuse(int ownerId){this.ownerId=ownerId;}
        public int ownerId(){return ownerId;}
        private void cancel(){
            if(bomb!=null&&bomb.fuse==this){
                Heap heap=coopHeap(this,Dungeon.level);bomb.fuse=null;
                if(bomb.coopSpider()&&heap!=null)heap.remove(bomb);
            }
            snuff();
        }
        @Override protected boolean act(){
            CoopParty party=CoopParty.active();
            Heap heap=coopHeap(this,Dungeon.level);
            Actor actor=Actor.findById(ownerId);
            // Terrain/heaps may have changed during the two actual turns.
            // Unsafe late chain or lost source: extinguish, preserve the
            // physical normal bomb if it is still an actual ground item.
            if(party==null||!(actor instanceof Hero)||!party.contains((Hero)actor)||heap==null
                    ||bomb.getClass()!=Bomb.class&&!bomb.coopSpider()||bomb.quantity()!=1
                    ||auditedBlastCells(heap.pos,bomb,bomb.coopRange((Hero)actor))==null ){cancel();return true;}
            if(!Actor.isCurrentActor(this))throw new IllegalStateException("Out-of-turn cooperative fuse");
            Hero owner=(Hero)actor;
            if(bomb.coopSpider()){
                if(ticks%2==1)for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:Dungeon.level.mobs.toArray(new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob[0]))
                    if(mob.state!=mob.SLEEPING&&mob.alignment==Char.Alignment.ENEMY)mob.beckon(heap.pos);
                int max=bomb.coopSmallSpider()?(owner.pointsInTalent(Talent.FIREWORK)>2?15:10):3;
                if(++ticks<max){spend(TICK);return true;}
            }
            int center=heap.pos;
            bomb.fuse=null;heap.remove(bomb);
            Catalog.countUse(bomb.getClass());
            if(!bomb.resolveCoopBlast(party,(Hero)actor,center))throw new IllegalStateException("Verified bomb blast could not resolve");
            snuff();return true;
        }
        @Override public boolean freeze(){if(bomb!=null&&bomb.coopSpider())return false;cancel();return true;}
        @Override public void storeInBundle(Bundle b){super.storeInBundle(b);b.put("coop_owner",ownerId);b.put("coop_ticks",ticks);}
        @Override public void restoreFromBundle(Bundle b){super.restoreFromBundle(b);ownerId=b.getInt("coop_owner");ticks=b.getInt("coop_ticks");}
    }

	public static class DoubleBomb extends Bomb{

		{
			image = ItemSpriteSheet.DBL_BOMB;
			stackable = false;
		}

		@Override
		public boolean doPickUp(Hero hero, int pos) {
			Bomb bomb = new Bomb();
			bomb.quantity(2);
			if (bomb.doPickUp(hero, pos)) {
				//isaaaaac.... (don't bother doing this when not in english)
				if (hero.sprite != null && SPDSettings.language() == Languages.ENGLISH)
					hero.sprite.showStatus(CharSprite.NEUTRAL, "1+1 free!");
				return true;
			}
			return false;
		}
	}
	
	public static class EnhanceBomb extends Recipe {
		
		public static final LinkedHashMap<Class<?extends Item>, Class<?extends Bomb>> validIngredients = new LinkedHashMap<>();
		static {
			validIngredients.put(PotionOfFrost.class,           FrostBomb.class);
			validIngredients.put(ScrollOfMirrorImage.class,     WoollyBomb.class);
			
			validIngredients.put(PotionOfLiquidFlame.class,     Firebomb.class);
			validIngredients.put(ScrollOfRage.class,            Noisemaker.class);
			
			validIngredients.put(PotionOfInvisibility.class,    SmokeBomb.class);
			validIngredients.put(ScrollOfRecharging.class,      FlashBangBomb.class);
			
			validIngredients.put(PotionOfHealing.class,         RegrowthBomb.class);
			validIngredients.put(ScrollOfRemoveCurse.class,     HolyBomb.class);
			
			validIngredients.put(GooBlob.class,                 ArcaneBomb.class);
			validIngredients.put(MetalShard.class,              ShrapnelBomb.class);
		}
		
		private static final HashMap<Class<?extends Bomb>, Integer> bombCosts = new HashMap<>();
		static {
			bombCosts.put(FrostBomb.class,      0);
			bombCosts.put(WoollyBomb.class,     0);
			
			bombCosts.put(Firebomb.class,       1);
			bombCosts.put(Noisemaker.class,     1);
			
			bombCosts.put(SmokeBomb.class,      2);
			bombCosts.put(FlashBangBomb.class,      2);

			bombCosts.put(RegrowthBomb.class,   3);
			bombCosts.put(HolyBomb.class,       3);
			
			bombCosts.put(ArcaneBomb.class,     6);
			bombCosts.put(ShrapnelBomb.class,   6);
		}
		
		@Override
		public boolean testIngredients(ArrayList<Item> ingredients) {
			boolean bomb = false;
			boolean ingredient = false;
			
			for (Item i : ingredients){
				if (!i.isIdentified()) return false;
				if (i.getClass().equals(Bomb.class)){
					bomb = true;
				} else if (validIngredients.containsKey(i.getClass())){
					ingredient = true;
				}
			}
			
			return bomb && ingredient;
		}
		
		@Override
		public int cost(ArrayList<Item> ingredients) {
			for (Item i : ingredients){
				if (validIngredients.containsKey(i.getClass())){
					return (bombCosts.get(validIngredients.get(i.getClass())));
				}
			}
			return 0;
		}
		
		@Override
		public Item brew(ArrayList<Item> ingredients) {
			Item result = null;
			
			for (Item i : ingredients){
				i.quantity(i.quantity()-1);
				if (validIngredients.containsKey(i.getClass())){
					result = Reflection.newInstance(validIngredients.get(i.getClass()));
				}
			}

			if (result instanceof ArcaneBomb){
				Catalog.countUse(GooBlob.class);
			} else if (result instanceof ShrapnelBomb){
				Catalog.countUse(MetalShard.class);
			}

			return result;
		}
		
		@Override
		public Item sampleOutput(ArrayList<Item> ingredients) {
			for (Item i : ingredients){
				if (validIngredients.containsKey(i.getClass())){
					return Reflection.newInstance(validIngredients.get(i.getClass()));
				}
			}
			return null;
		}
	}
}
