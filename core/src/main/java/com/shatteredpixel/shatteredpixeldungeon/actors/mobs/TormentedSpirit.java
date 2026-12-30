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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShaftParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.TormentedSpiritSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

public class TormentedSpirit extends Wraith {

	{
		spriteClass = TormentedSpiritSprite.class;
	}

	//50% more damage scaling than regular wraiths
	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 1 + Math.round(1.5f*level)/2, 2 + Math.round(1.5f*level) );
	}

	//50% more accuracy (and by extension evasion) scaling than regular wraiths
	@Override
	public int attackSkill( Char target ) {
		return 10 + Math.round(1.5f*level);
	}

	public void cleanse(){
		cleanse(Dungeon.hero,false);
	}

	/** The hard-mode selector and authority must resolve the same disclosed actor.
	 * An invisible spirit may not change the scroll action family for free. */
	public boolean canCleanseForCoop(Hero reader){
		CoopParty party=CoopParty.active();
		if(party==null||reader==null||!party.contains(reader)||!isAlive()
				||Actor.findChar(pos)!=this||!Dungeon.level.adjacent(reader.pos,pos)
				||!reader.fieldOfView[pos])return false;
		return !party.privateVision()||(invisible==0&&isVisibleEnemyForHero());
	}

	/** Same native release reward and destruction, on the authority thread. */
	public boolean cleanseForCoop(Hero reader){
		if(!canCleanseForCoop(reader))return false;
		cleanse(reader,true);
		return true;
	}

	private void cleanse(Hero reader,boolean authority){
		if(!authority) Sample.INSTANCE.play( Assets.Sounds.GHOST );
		yell(Messages.get(this, "thank_you"));

		//50/50 between weapon or armor, always uncursed & enchanted, 50% chance to be +1 if level 0
		Item prize;
		if (Random.Int(2) == 0){
			prize = Generator.randomWeapon(true);
			Weapon w=(Weapon)prize;
			if(!authority)w.enchant();
			else {
				Class<? extends Weapon.Enchantment> old=w.enchantment==null?null:w.enchantment.getClass();
				Weapon.Enchantment ench=Weapon.Enchantment.random(old);
				if(reader.pointsInTalent(Talent.KEBI)>1&&Random.Int(5)==1)ench=Weapon.Enchantment.randomRare(ench.getClass());
				w.enchant(ench);
			}
		} else {
			prize = Generator.randomArmor();
			Armor a=(Armor)prize;
			if(!authority)a.inscribe();
			else {
				Class<? extends Armor.Glyph> old=a.glyph==null?null:a.glyph.getClass();
				Armor.Glyph glyph=Armor.Glyph.random(old);
				if(reader.pointsInTalent(Talent.KEBI)>1&&Random.Int(5)==1)glyph=Armor.Glyph.randomRare(glyph.getClass());
				a.inscribe(glyph);
			}
		}
		prize.cursed = false;
		prize.cursedKnown = true;

		if (prize.level() == 0 && Random.Int(2) == 0){
			prize.upgrade();
		}

		Heap heap=Dungeon.level.drop(prize, pos);
		if(heap.sprite!=null)heap.sprite.drop();

		destroy();
		if(sprite!=null){
			sprite.die();
			sprite.tint(1, 1, 1, 1);
			sprite.emitter().start( ShaftParticle.FACTORY, 0.3f, 4 );
			sprite.emitter().start( Speck.factory( Speck.LIGHT ), 0.2f, 3 );
		}

	}

}
