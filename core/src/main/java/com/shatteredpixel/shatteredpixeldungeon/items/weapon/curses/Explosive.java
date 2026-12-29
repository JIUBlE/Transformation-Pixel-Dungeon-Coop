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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.BlacksmithWebAnchor;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Honeypot;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.BArray;
import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class Explosive extends Weapon.Enchantment {

	private static ItemSprite.Glowing BLACK = new ItemSprite.Glowing( 0x000000 );
	private static ItemSprite.Glowing WARM = new ItemSprite.Glowing( 0x000000, 0.5f );
	private static ItemSprite.Glowing HOT = new ItemSprite.Glowing( 0x000000, 0.25f );
	private int durability = 100;
	private transient Weapon.EffectState effectState;

	@Override
	public void exportEffectState(Weapon.EffectState state) {
		state.explosiveFuse(currentDurability());
	}

	@Override
	public void bindEffectState(Weapon.EffectState state) {
		if (!state.hasExplosiveFuse()) exportEffectState(state);
		effectState = state;
	}

	private int currentDurability() {
		return effectState == null ? durability : effectState.explosiveFuse();
	}

	private void currentDurability(int value) {
		if (effectState == null) durability = value;
		else effectState.explosiveFuse(value);
	}

    /** Same original closest-adjacent blast geometry. Preflight every
     * possible strike because enchantment multipliers can vary on hit. */
    private static int explosionCenter(Char attacker,Char defender){
        int center=-1;
        for(int k:PathFinder.NEIGHBOURS8){
            int c=defender.pos+k;
            if(Dungeon.level.insideMap(c)&&!Dungeon.level.solid[c]
                    &&(center==-1||Dungeon.level.trueDistance(attacker.pos,c)<Dungeon.level.trueDistance(attacker.pos,center)))center=c;
        }
        return center==-1?defender.pos:center;
    }

    /** Null means unported terrain/item callbacks could run. Ordinary
     * nonunique supplies are destroyed and normal chest opening stays native. */
    private static ArrayList<Integer> auditedBlastCells(int center){
        Level l=Dungeon.level;
        if(!l.insideMap(center))return null;
        boolean[] explodable=BArray.not(l.solid,null);
        BArray.or(l.flamable,explodable,explodable);
        PathFinder.buildDistanceMap(center,explodable,1);
        ArrayList<Integer> cells=new ArrayList<>();
        for(int c=0;c<l.length();c++)if(PathFinder.distance[c]!=Integer.MAX_VALUE){
            if(!l.insideMap(c)||BlacksmithWebAnchor.existsAt(c))return null;
            if(l.flamable[c]){
                int t=l.map[c];
                if(l.traps.get(c)!=null||l.plants.get(c)!=null
                        ||(t!=Terrain.GRASS&&t!=Terrain.HIGH_GRASS&&t!=Terrain.DOOR&&t!=Terrain.OPEN_DOOR&&t!=Terrain.BARRICADE))return null;
            }
            Heap heap=l.heaps.get(c);
            if(heap!=null&&heap.type==Heap.Type.HEAP)for(Item i:heap.items){
                if(i.unique||i.isUpgradable()||i instanceof EquipableItem)continue;
                // Native callbacks on shattering/chain detonations are not
                // all owner-safe; never silently delete these objects.
                if(i instanceof Potion||i instanceof Bomb||i instanceof Honeypot.ShatteredPot)return null;
            }
            cells.add(c);
        }
        return cells;
    }

    /** Same qualitative warning thresholds as native sprite glow; never
     * project the exact hidden fuse to either client. */
    public String coopHeatLabel(){
        return currentDurability()>50?"":Messages.get(this,currentDurability()>10?"warm":"hot");
    }

    public static boolean coopBlastAllowed(Char attacker,Char defender){
        return attacker!=null&&defender!=null&&auditedBlastCells(explosionCenter(attacker,defender))!=null;
    }

    private static void explodeForCoop(Hero owner,int center,ArrayList<Integer> cells){
        CoopParty party=CoopParty.active();Level l=Dungeon.level;
        ExplosiveCurseBomb source=new ExplosiveCurseBomb();
        ArrayList<Char> victims=new ArrayList<>();
        for(int c:cells){Char ch=Actor.findChar(c);if(ch!=null)victims.add(ch);}
        for(int c:cells){
            if(l.flamable[c])l.destroy(c);
            Heap heap=l.heaps.get(c);if(heap!=null)heap.explode();
        }
        for(Char ch:victims){
            if(!ch.isAlive()||party.incapacitated(ch)||party.blocksFriendlyEffect(owner,ch)||WarCommander.protects(ch))continue;
            int dmg=Random.NormalIntRange(4+Dungeon.scalingDepth(),12+3*Dungeon.scalingDepth());
            dmg=Bomb.damageWithBombTalents(source,owner,dmg)-ch.drRoll();
            final int hit=dmg;
            if(hit>0)party.combatStats().withActorEffect(owner,ch,source,()->ch.damage(hit,source,DamageTag.PHYSICAL));
            if(ch.isAlive()&&!party.incapacitated(ch))Bomb.applyShockBomb(source,owner,ch);
        }
        for(int k:PathFinder.NEIGHBOURS9)l.destroyRegionDeco(center+k);
        party.refreshVision();
    }

	@Override
	public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {

        CoopParty party=CoopParty.active();
        boolean cooperative=party!=null&&party.contains(attacker)&&attacker instanceof Hero;
        int coopCenter=cooperative?explosionCenter(attacker,defender):-1;
        ArrayList<Integer> cells=cooperative?auditedBlastCells(coopCenter):null;
        // If an earlier native on-hit changed the terrain after input
        // validation, retain this fuse without entering an unsafe callback.
        if(cooperative&&cells==null)return damage;

		//average value of 5, or 20 hits to an explosion
		int durToReduce = Math.round(Random.IntRange(0, 10) * procChanceMultiplier(attacker));
		int currentDurability = currentDurability();
		// Publish before native callbacks; nested fresh views share this same scalar.
		currentDurability(currentDurability - durToReduce);

		if (currentDurability > 50 && currentDurability() <= 50){
            if(attacker.sprite!=null)attacker.sprite.showStatus(CharSprite.WARNING,Messages.get(this,"warm"));
			GLog.w(Messages.get(this, "desc_warm"));
            if(attacker.sprite!=null)attacker.sprite.emitter().burst(SmokeParticle.FACTORY,4);
			Item.updateQuickslot();
		} else if (currentDurability > 10 && currentDurability() <= 10){
            if(attacker.sprite!=null)attacker.sprite.showStatus(CharSprite.WARNING,Messages.get(this,"hot"));
			GLog.n(Messages.get(this, "desc_hot"));
            if(attacker.sprite!=null)attacker.sprite.emitter().burst(BlastParticle.FACTORY,5);
			Item.updateQuickslot();
		} else if (currentDurability() <= 0) {
			//explosion position is the closest adjacent cell to the defender
			// this will be the attacker's position if they are adjacent
			int explosionPos = -1;
			for (int i : PathFinder.NEIGHBOURS8){
				if (!Dungeon.level.solid[defender.pos+i] &&
						(explosionPos == -1 ||
						Dungeon.level.trueDistance(attacker.pos, defender.pos+i) < Dungeon.level.trueDistance(attacker.pos, explosionPos))){
					explosionPos = defender.pos+i;
				}
			}
			if (explosionPos == -1) {
				explosionPos = defender.pos;
			}

            if(cooperative)explodeForCoop((Hero)attacker,coopCenter,cells);
            else new ExplosiveCurseBomb().explode(explosionPos);

			currentDurability(100);
			Item.updateQuickslot();
		}
		if (weapon instanceof MissileWeapon
				&& ((MissileWeapon)weapon).parent != null && ((MissileWeapon) weapon).parent.enchantment instanceof Explosive){
			((Explosive) ((MissileWeapon) weapon).parent.enchantment).currentDurability(currentDurability());
		}

		return damage;
	}

	public void merge(Explosive other){
		if (other.currentDurability() < currentDurability()){
			currentDurability(other.currentDurability());
		}
	}

	@Override
	public boolean curse() {
		return true;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		if (currentDurability() > 50){
			return BLACK;
		} else if (currentDurability() > 10){
			return WARM;
		} else {
			return HOT;
		}
	}

	@Override
	public String desc() {
		String desc = super.desc();
		if (currentDurability() > 50){
			desc += " " + Messages.get(this, "desc_cool");
		} else if (currentDurability() > 10){
			desc += " " + Messages.get(this, "desc_warm");
		} else {
			desc += " _" + Messages.get(this, "desc_hot") + "_";
		}
		return desc;
	}

	private static final String DURABILITY = "durability";

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		effectState = null;
		durability = bundle.getInt(DURABILITY);
		//pre-1.3 saves
		if (durability <= 0&&!bundle.getBoolean("coopExactFuse")){
			durability = 100;
		}
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		bundle.put(DURABILITY,currentDurability());
        if(CoopParty.active()!=null)bundle.put("coopExactFuse",true);
	}
	public static class ExplosiveCurseBomb extends Bomb.ConjuredBomb {}

}
