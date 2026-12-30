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

import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Wound;

public class GrippingTrap extends Trap {
	public static final boolean GENERATION_AVOIDS_CLOSED_SPACES = true;

	{
		color = GREY;
		shape = DOTS;

		disarmedByActivation = false;
		avoidsClosedSpaces = GENERATION_AVOIDS_CLOSED_SPACES;
	}

	@Override
	public void activate() {

		Char c = Actor.findChar( pos );

		if (c != null && !c.flying && !coopReclaimBlocks(c)) {
			if (c instanceof Mob) {
				Buff.prolong(c, Trap.HazardAssistTracker.class, HazardAssistTracker.DURATION);
			}
			int damage = Math.max( 0,  (2 + scalingDepth()/2) - c.drRoll()/2 );
			if(coopReclaimOwner()==null)Buff.affect(c,Bleeding.class).set(damage);
			else Buff.affect(c,Bleeding.class).setFromCast(damage,null,coopReclaimOwner());
			Buff.prolong( c, Cripple.class, Cripple.DURATION);
			if (CoopParty.active()==null) Wound.hit( c );
		} else {
			if (CoopParty.active()==null) Wound.hit( pos );
		}

	}
}
