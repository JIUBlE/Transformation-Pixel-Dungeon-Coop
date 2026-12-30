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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

import java.util.ArrayList;
import java.util.Collections;

public class CursingTrap extends Trap {

	{
		color = VIOLET;
		shape = WAVES;
	}

	@Override
	public void activate() {
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        if(party!=null){
            if(Dungeon.level==null||!Dungeon.level.insideMap(pos))return;
            Hero target=coopHeroAt(party,pos);
            Hero caster=coopReclaimOwner();
            Heap shared=Dungeon.level.heaps.get(pos);
            if(shared!=null)for(Item item:shared.items)curseForCoop(item,caster!=null?caster:target);
            if(target!=null&&!target.flying&&!coopReclaimBlocks(caster,target)){
                party.noteFriendlyAction(caster,target);
                curse(target);
            }
            return;
        }

		if (Dungeon.level.heroFOV[ pos ]) {
			CellEmitter.get(pos).burst(ShadowParticle.UP, 5);
			Sample.INSTANCE.play(Assets.Sounds.CURSED);
		}

		Heap heap = Dungeon.level.heaps.get( pos );
		if (heap != null){
			for (Item item : heap.items){
				curse(item);
			}
		}

		if (Dungeon.hero.pos == pos && !Dungeon.hero.flying){
			curse(Dungeon.hero);
		}
	}

	public static void curse(Hero hero){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        // Also called directly by native cursed wand effects. Do not bypass
        // the target restrictions just because no trap cell is involved.
        if(party!=null&&(hero==null||!party.contains(hero)||!hero.isAlive()||party.incapacitated(hero)
                ||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(hero)))return;
		//items the trap wants to curse because it will create a more negative effect
		ArrayList<Item> priorityCurse = new ArrayList<>();
		//items the trap can curse if nothing else is available.
		ArrayList<Item> canCurse = new ArrayList<>();

		KindOfWeapon weapon = hero.belongings.weapon();
		if (weapon instanceof Weapon && !(weapon instanceof MagesStaff)){
			if (((Weapon) weapon).enchantment == null)
				priorityCurse.add(weapon);
			else
				canCurse.add(weapon);
		}

		Armor armor = hero.belongings.armor();
		if (armor != null){
			if (armor.glyph == null)
				priorityCurse.add(armor);
			else
				canCurse.add(armor);
		}

        if(party!=null){
            // Original priority and uniform selection. Use the authority RNG
            // instead of java.util.Collections' unseeded global shuffle.
            ArrayList<Item> choices=priorityCurse.isEmpty()?canCurse:priorityCurse;
            Item target=choices.isEmpty()?null:choices.size()==1?choices.get(0):com.watabou.utils.Random.element(choices);
            if(target!=null)curseForCoop(target,hero);
            EquipableItem.equipCursed(hero);
            GLog.n(Messages.get(CursingTrap.class,"curse"));
            return;
        }

		Collections.shuffle(priorityCurse);
		Collections.shuffle(canCurse);

		if (!priorityCurse.isEmpty()){
			curse(priorityCurse.remove(0));
		} else if (!canCurse.isEmpty()){
			curse(canCurse.remove(0));
		}

		EquipableItem.equipCursed(hero);
		GLog.n( Messages.get(CursingTrap.class, "curse") );
	}

    static Hero coopHeroAt(com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party,int pos){
        com.shatteredpixel.shatteredpixeldungeon.actors.Char target=
                com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(pos);
        if(!(target instanceof Hero)||!party.contains(target)||!target.isAlive()
                ||party.incapacitated(target)
                ||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(target))return null;
        return (Hero)target;
    }

    /** Same original curse quality/pool; actual owner selects the personal
     * random-mode pool. Neutral shared ground without a hero uses ordinary pool. */
    static boolean curseForCoop(Item item,Hero owner){
        if(!canCurse(item))return false;
        boolean changed=!item.cursed||!item.cursedKnown;
        item.cursed=item.cursedKnown=true;
        boolean randomMode=owner!=null&&owner.randomMode;
        if(item instanceof Weapon&&((Weapon)item).enchantment==null){
            ((Weapon)item).enchant(com.watabou.utils.Reflection.newInstance(
                    Weapon.Enchantment.randomClass(randomMode,Dungeon.seed,null,3)));
            changed=true;
        }
        if(item instanceof Armor&&((Armor)item).glyph==null){
            ((Armor)item).inscribe(com.watabou.utils.Reflection.newInstance(
                    Armor.Glyph.randomClass(randomMode,Dungeon.seed,null,3)));
            changed=true;
        }
        return changed;
    }

	static boolean canCurse(Item item){
		return item != null && item.isUpgradable() && !(item instanceof MissileWeapon);
	}

	static boolean curse(Item item){
		if (!canCurse(item)) return false;

		boolean changed = !item.cursed || !item.cursedKnown;
		item.cursed = item.cursedKnown = true;

		if (item instanceof Weapon){
			Weapon w = (Weapon) item;
			if (w.enchantment == null){
				w.enchant(Weapon.Enchantment.randomCurse());
				changed = true;
			}
		}
		if (item instanceof Armor){
			Armor a = (Armor) item;
			if (a.glyph == null){
				a.inscribe(Armor.Glyph.randomCurse());
				changed = true;
			}
		}
		return changed;
	}
}
