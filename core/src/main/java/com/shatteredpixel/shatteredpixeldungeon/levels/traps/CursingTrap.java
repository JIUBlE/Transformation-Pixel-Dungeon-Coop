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

    // Negative null-origin Wondrous is personal. Match CursingTrap's
    // priority and original glyph pool, but use the authority RNG for the
    // original equal-probability two-item shuffle so preview and restart agree.
    private static final class CoopCurseChoice {
        final Item item;
        final Class<? extends Armor.Glyph> glyph;
        final boolean admitted;
        CoopCurseChoice(Item item,Class<? extends Armor.Glyph> glyph,boolean admitted){
            this.item=item;this.glyph=glyph;this.admitted=admitted;
        }
    }

    private static CoopCurseChoice coopWondrousChoice(Hero owner){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        if(party==null||!party.contains(owner)||party.incapacitated(owner))return new CoopCurseChoice(null,null,false);
        ArrayList<Item> priority=new ArrayList<>(),fallback=new ArrayList<>();
        KindOfWeapon weapon=owner.belongings.weapon();
        if(weapon instanceof Weapon&&!(weapon instanceof MagesStaff)){
            if(((Weapon)weapon).enchantment==null)priority.add(weapon);else fallback.add(weapon);
        }
        Armor armor=owner.belongings.armor();
        if(armor!=null){if(armor.glyph==null)priority.add(armor);else fallback.add(armor);}
        ArrayList<Item> pool=priority.isEmpty()?fallback:priority;
        if(pool.isEmpty())return new CoopCurseChoice(null,null,true);
        Item chosen=pool.get(pool.size()==1?0:com.watabou.utils.Random.Int(pool.size()));
        if(party.ownerOf(chosen)!=owner)return new CoopCurseChoice(chosen,null,false);
        if(!canCurse(chosen))return new CoopCurseChoice(null,null,true);
        if(chosen instanceof Weapon&&((Weapon)chosen).enchantment==null)
            return new CoopCurseChoice(chosen,null,false);
        if(chosen instanceof Armor&&((Armor)chosen).glyph==null){
            Class<? extends Armor.Glyph> glyph=Armor.Glyph.randomClass(owner.randomMode,Dungeon.seed,null,3);
            // Random-mode curse quality is a seed partition of all actual
            // glyph classes (including beneficial glyphs). Admit only native
            // reviewed implementations; do not replace or reroll a selection.
            boolean reviewed=java.util.Arrays.asList(
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.AntiEntropy.class,
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Corrosion.class,
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Displacement.class,
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Metabolism.class,
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Stench.class,
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Overgrowth.class,
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Bulk.class,
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Leaden.class,
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Multiplicity.class,
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Obfuscation.class,
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Swiftness.class,
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity.class,
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Potential.class,
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Brimstone.class,
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Stone.class,
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Entanglement.class,
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Repulsion.class,
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Camouflage.class,
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Flow.class,
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Affection.class,
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.class,
                    com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Thorns.class).contains(glyph);
            return new CoopCurseChoice(chosen,glyph,reviewed);
        }
        return new CoopCurseChoice(chosen,null,true);
    }

    public static boolean coopWondrousCurseAllowed(Hero owner){
        return com.watabou.utils.Random.previewCoopBase(()->coopWondrousChoice(owner).admitted);
    }

    public static void coopWondrousCurse(Hero owner){
        CoopCurseChoice choice=coopWondrousChoice(owner);
        if(!choice.admitted)throw new IllegalStateException("Unadmitted native Wondrous personal curse");
        if(choice.item!=null){
            choice.item.cursed=choice.item.cursedKnown=true;
            if(choice.glyph!=null)((Armor)choice.item).inscribe(com.watabou.utils.Reflection.newInstance(choice.glyph));
        }
        EquipableItem.equipCursed(owner);
        GLog.n(Messages.get(CursingTrap.class,"curse"));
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
