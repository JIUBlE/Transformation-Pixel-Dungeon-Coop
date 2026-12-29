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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;

public class Corrupting extends Weapon.Enchantment {
	
	private static ItemSprite.Glowing BLACK = new ItemSprite.Glowing( 0x440066 );
	
	@Override
	public int proc(Weapon weapon, Char attacker, Char defender, int damage) {
		int level = Math.max( 0, weapon.buffedLvl() );

		// lvl 0 - 25%
		// lvl 1 ~ 29%
		// lvl 2 ~ 32%
		float procChance = baseProcChance(level) * procChanceMultiplier(attacker);
		if (procChance(procChance)
				&& attacker.alignment == Char.Alignment.ALLY
				&& !defender.isImmune(Corruption.class)
				&& defender.buff(Corruption.class) == null
				&& defender instanceof Mob
				&& defender.isAlive()){
            CoopParty party=CoopParty.active();
            Char owner=party==null?(attacker instanceof Hero?attacker:Dungeon.hero):
                    party.contains(attacker)?attacker:CoopParty.summonOwner(attacker);
            if(party!=null&&(!(owner instanceof Hero)||!party.contains(owner)||party.incapacitated(owner)
                    ||!(CoopParty.attackTarget(attacker,defender)
                    ||defender instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic&&defender.alignment==Char.Alignment.NEUTRAL)))return damage;
			CorruptingTracker tracker = Buff.affect(defender, CorruptingTracker.class);
            if(tracker==null||tracker.target!=defender)return damage;
			tracker.hero = owner instanceof Hero?(Hero)owner:null;
            tracker.ownerId=party!=null&&owner!=null?owner.id():0;
            tracker.attackSourceId=party!=null?attacker.id():0;
			tracker.powerMulti = Math.max(1f, procChance);
		}

		return damage;
	}

	public static float baseProcChance(int level) {
		level = Math.max(0, level);
		return (level + 5f) / (level + 20f);
	}

	public static class CorruptingTracker extends Buff {

		{
			actPriority = com.shatteredpixel.shatteredpixeldungeon.actors.Actor.VFX_PRIO;
		}

		private Hero hero;
		private float powerMulti = 1f;
        private int ownerId,attackSourceId;

        @Override public void storeInBundle(Bundle bundle){
            super.storeInBundle(bundle);
            bundle.put("owner_id",ownerId);bundle.put("attack_source_id",attackSourceId);bundle.put("power_multi",powerMulti);
        }
        @Override public void restoreFromBundle(Bundle bundle){
            super.restoreFromBundle(bundle);
            ownerId=bundle.getInt("owner_id");attackSourceId=bundle.getInt("attack_source_id");
            powerMulti=bundle.contains("power_multi")?bundle.getFloat("power_multi"):1f;
        }

        public boolean resolveLethalHit(){return resolveLethalHit(null);}

		public boolean resolveLethalHit(Object source) {
			if (!target.isAlive() || !(target instanceof Mob)) {
				detach();
				return false;
			}
			Mob enemy = (Mob) target;
            CoopParty party=CoopParty.active();
			Hero owner = hero != null ? hero : Dungeon.hero;
            if(party!=null){
                Actor resolved=ownerId>0?Actor.findById(ownerId):null;
                // Only the actual attack source can settle this short-lived
                // lethal conversion. Another seat's damage cannot steal it.
                if(!(resolved instanceof Hero)||!party.contains((Hero)resolved)
                        ||!(source instanceof Char)||attackSourceId<=0||Actor.findById(attackSourceId)!=source
                        ||party.incapacitated((Hero)resolved)){
                    detach();return false;
                }
                owner=(Hero)resolved;
            }
			if (!AllyBuff.affectAndLoot(enemy, owner, Corruption.class)) {
				detach();
				return false;
			}
			Corruption.corruptionHeal(enemy);
			if (powerMulti > 1.1f) {
				Buff.affect(enemy, Adrenaline.class, Math.round(5 * (powerMulti - 1f)));
			}
			detach();
			return true;
		}

		@Override
		public boolean act() {
			detach();
			return true;
		}
	}
	
	@Override
	public ItemSprite.Glowing glowing() {
		return BLACK;
	}
}
