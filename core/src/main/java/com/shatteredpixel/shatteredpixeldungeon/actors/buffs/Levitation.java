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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

public class Levitation extends FlavourBuff {
	
	{
		type = buffType.POSITIVE;
	}

	public static final float DURATION	= 20f;
	
	@Override
	public boolean attachTo( Char target ) {
		if (super.attachTo( target )) {
			target.flying = true;
			Buff.detach(target, SwampEntanglement.class);
			Roots.detach( target, Roots.class );
            Hero owner=CoopParty.active()!=null&&target instanceof Hero?(Hero)target:hero;
			if(owner!=null && target instanceof Hero && owner.pointsNegative(Talent.UPDRAFT)>1 && target.buffs(Burning.class).isEmpty()){
				Buff.affect(owner, Burning.class).reignite(owner,DURATION);
			}

			return true;
		} else {
			return false;
		}
	}

	@Override
	public void detach() {
		target.flying = false;
		super.detach();
        CoopParty party=CoopParty.active();
        Hero owner=party!=null&&target instanceof Hero?(Hero)target:hero;
        if(owner!=null && target instanceof Hero && owner.pointsNegative(Talent.HANDON_GROUND)>1 && target.buffs(Burning.class).isEmpty()){
            Buff.affect(owner, Bleeding.class).set(0.1f*target.HP*owner.pointsNegative(Talent.HANDON_GROUND));
        }
        // In a headless room the natural expiry must still resolve a real
        // unsupported-ground fall, using the actual levitating owner.
        if(party!=null&&party.contains(target)){
            if(!party.incapacitated(target)&&Dungeon.level.insideMap(target.pos)&&Dungeon.level.pit[target.pos])Dungeon.level.occupyCell(target);
        }else if (ShatteredPixelDungeon.scene() instanceof GameScene) {
            Dungeon.level.occupyCell(target);
        }
	}

	//used to determine if levitation is about to end
	public boolean detachesWithinDelay(float delay){
		if (target.buff(Swiftthistle.TimeBubble.class) != null){
			return false;
		}

		if (target.buff(TimekeepersHourglass.timeFreeze.class) != null){
			return false;
		}

		return cooldown() < delay;
	}
	
	@Override
	public int icon() {
		return BuffIndicator.LEVITATION;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(1f, 2.1f, 2.5f);
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, (DURATION - visualcooldown()) / DURATION);
	}
	
	@Override
	public void fx(boolean on) {
		if (on) target.sprite.add(CharSprite.State.LEVITATING);
		else target.sprite.remove(CharSprite.State.LEVITATING);
	}
}
