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

package com.shatteredpixel.shatteredpixeldungeon.plants;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FrostImbue;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.BArray;
import com.watabou.utils.PathFinder;

public class Icecap extends Plant {
	
	{
		image = 4;
		seedClass = Seed.class;
	}
	
	@Override
	public void activate( Char ch ) {activate(ch,null);}

    @Override protected void activateBodyForCoop(Hero owner){activate(owner,owner);}
    @Override protected void activateCombatForCoop(Char target,Hero owner){activate(target,owner);}

    private void activate(Char ch,Hero caster){
		
		if (ch instanceof Hero && ((Hero) ch).subClass.is(HeroSubClass.WARDEN)){
			Buff.affect(ch, FrostImbue.class, FrostImbue.DURATION*0.3f);
		}
		
		PathFinder.buildDistanceMap( pos, BArray.not( Dungeon.level.losBlocking, null ), 1 );
        // A frozen ground or carried potion can synchronously invoke its own
        // PathFinder. Preserve this committed plant's original radius.
        int[] distance=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active()!=null
                ?PathFinder.distance.clone():PathFinder.distance;
		for (int i=0; i < distance.length; i++) {
			if (distance[i] < Integer.MAX_VALUE) {
				Freezing.affect(i,caster);
				int affected = com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active()==null?pos+i:i;
                Char occupant=Actor.findChar(affected);
                if(occupant instanceof Mob&&(com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active()==null
                        ||occupant.isAlive()&&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(occupant))){
					Buff.prolong(occupant, Trap.HazardAssistTracker.class, Trap.HazardAssistTracker.DURATION);
				}
			}
		}
	}
	
	public static class Seed extends Plant.Seed {
		{
			image = ItemSpriteSheet.SEED_ICECAP;

			plantClass = Icecap.class;
		}
	}
}
