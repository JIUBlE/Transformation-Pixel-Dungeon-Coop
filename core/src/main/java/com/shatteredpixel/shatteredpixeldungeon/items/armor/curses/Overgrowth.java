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

package com.shatteredpixel.shatteredpixeldungeon.items.armor.curses;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.utils.Random;

public class Overgrowth extends Armor.Glyph {
	
	private static ItemSprite.Glowing BLACK = new ItemSprite.Glowing( 0x000000 );
	
	@Override
	public int proc(Armor armor, Char attacker, Char defender, int damage) {

		float procChance = 1/20f * procChanceMultiplier(defender);
		if ( Random.Float() < procChance ) {

            CoopParty party = CoopParty.active();
            Hero wearer = party != null && defender instanceof Hero && party.contains(defender)
                    ? (Hero) defender : null;
            Hero cloneOwner = party != null && defender instanceof ShadowClone.ShadowAlly
                    ? ShadowClone.coopCopiedArmorOwner((ShadowClone.ShadowAlly) defender, armor) : null;
            Hero source = wearer != null ? wearer : cloneOwner;
            Plant p = (source == null ? (Plant.Seed) Generator.randomUsingDefaults(Generator.Category.SEED)
                    : Generator.randomDefaultSeedForCoop(source)).couch(defender.pos, null);
			
			//momentarily revoke warden benefits, otherwise this curse would be incredibly powerful
            if(CoopParty.active()!=null&&defender instanceof ShadowClone.ShadowAlly){
                ShadowClone.ShadowAlly clone=(ShadowClone.ShadowAlly)defender;
                p.activateFromShadowOvergrowth(clone,cloneOwner);
            } else if (wearer != null) {
                HeroSubClass subclass = wearer.subClass;
                if (subclass.is(HeroSubClass.WARDEN)) wearer.subClass = HeroSubClass.NONE;
                try { p.activateFromWearerOvergrowth(wearer); }
                finally { wearer.subClass = subclass; }
            }else if (defender instanceof Hero && ((Hero) defender).subClass.is(HeroSubClass.WARDEN)){
				HeroSubClass subclass = ((Hero)defender).subClass;
				((Hero) defender).subClass = HeroSubClass.NONE;
				try { p.activate(defender); }
                finally { ((Hero)defender).subClass=subclass; }
			} else {
				p.activate( defender );
			}
			
			
			if (defender.sprite != null) CellEmitter.get(defender.pos).burst(LeafParticle.LEVEL_SPECIFIC,10);
			
		}
		
		return damage;
	}
	
	@Override
	public ItemSprite.Glowing glowing() {
		return BLACK;
	}
	
	@Override
	public boolean curse() {
		return true;
	}
}
