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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone;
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

            CoopParty party=CoopParty.active();
            Hero owner=null;
            if(party!=null){
                if(party.contains(defender)&&defender instanceof Hero)owner=(Hero)defender;
                else if(defender instanceof ShadowClone.ShadowAlly){
                    ShadowClone.ShadowAlly clone=(ShadowClone.ShadowAlly)defender;
                    Char candidate=clone.summonOwner();
                    // Resolve only the physically equipped armor of the
                    // registered actual copy owner. The copied-armor audit
                    // remains the authority gate; this does not admit it.
                    if(candidate instanceof Hero&&party.contains(candidate)
                            &&ShadowClone.coopClone((Hero)candidate)==clone
                            &&((Hero)candidate).belongings.armor()==armor
                            &&((Hero)candidate).pointsInTalent(Talent.CLONED_ARMOR)>0)
                        owner=ShadowClone.coopCopiedArmorOwner(clone,armor);
                }
            }
            Plant.Seed seed=owner==null?(Plant.Seed)Generator.randomUsingDefaults(Generator.Category.SEED)
                    :Generator.randomCoopDefaultSeed(owner.randomMode);
            // The cursed armor actually awakens this plant on its real
            // defender. Do not turn it into an owned offensive plant, a
            // Warden benefit, a planted tile, or a filtered seed deck.
            Plant p=seed.couch(defender.pos,null);
			
			//momentarily revoke warden benefits, otherwise this curse would be incredibly powerful
			if (defender instanceof Hero && ((Hero) defender).subClass.is(HeroSubClass.WARDEN)){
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
