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
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.PathFinder;

import java.util.ArrayList;

public class FlockTrap extends Trap {

	{
		color = WHITE;
		shape = WAVES;
	}


    /** Native cursed flock shares exactly the trap's geometry. Skip the
     * entire random candidate when a would-be sheep could trigger an
     * unaudited pressure/cross-encounter callback, rather than spawning a
     * smaller or selectively placed flock. */
    public static boolean coopCastAllowed(int center){
        Level floor=Dungeon.level;
        if(!coopOrdinarySummonFloor()||center<0||center>=floor.length()||!floor.insideMap(center))return false;
        for(int i:spawnPoints(center)){
            // The preceding native proc can kill the collision target
            // (e.g. illuminated Priest target), leaving center free.
            if(!floor.insideMap(i)||i!=center&&Actor.findChar(i)!=null||floor.pit[i])continue;
            if(!coopOrdinarySummonPressure(i))return false;
        }
        return true;
    }

    /** Reclaim has no preceding attack that could vacate the center.
     * Preserve every original eligible sheep cell. The real, non-damaging
     * Alarm trap is safe for its original hard pressure event even hidden;
     * leave the cursed-wand predicate unchanged. Do not spawn a truncated
     * flock or silently suppress any other unaudited pressure callback. */
    static boolean coopReclaimAllowed(int center){
        Level floor=Dungeon.level;
        if(!coopOrdinarySummonFloor()||!floor.insideMap(center))return false;
        for(int cell:spawnPoints(center)){
            if(!floor.insideMap(cell)||Actor.findChar(cell)!=null||floor.pit[cell])continue;
            if(coopOrdinarySummonPressure(cell))continue;
            Trap trap=floor.traps.get(cell);
            if(trap==null||trap.getClass()!=AlarmTrap.class||floor.plants.get(cell)!=null||floor.getTransition(cell)!=null
                    ||com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(cell,com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web.class)>0
                    ||com.shatteredpixel.shatteredpixeldungeon.actors.blobs.BlacksmithWebAnchor.existsAt(cell)
                    ||com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(cell,com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire.class)>0)return false;
            int terrain=floor.map[cell];
            if(terrain!=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.TRAP
                    &&terrain!=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.SECRET_TRAP
                    &&terrain!=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.INACTIVE_TRAP)return false;
        }
        return true;
    }

    private static ArrayList<Integer> spawnPoints(int center){
		PathFinder.buildDistanceMap( center, BArray.not( Dungeon.level.solid, null ), 2 );
		ArrayList<Integer> spawnPoints = new ArrayList<>();
		for (int i = 0; i < PathFinder.distance.length; i++) {
			if (PathFinder.distance[i] < Integer.MAX_VALUE) {
				spawnPoints.add(i);
			}
		}

        return spawnPoints;
    }

	@Override
	public void activate() {
		for (int i : spawnPoints(pos)){
			Trap t;
			if (Dungeon.level.insideMap(i)
					&& Actor.findChar(i) == null
					&& !(Dungeon.level.pit[i])) {
				Sheep sheep = new Sheep();
				sheep.initialize(6);
				sheep.pos = i;
				if (com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active() != null) {
					Dungeon.level.mobs.add(sheep);
					Actor.add(sheep);
					// One native pressure event, with the sheep already registered.
					Dungeon.level.occupyCell(sheep);
					continue;
				}
				GameScene.add(sheep);
				CellEmitter.get(i).burst(Speck.factory(Speck.WOOL), 4);
				//before the tile is pressed, directly trigger traps to avoid sfx spam
				if ((t = Dungeon.level.traps.get(i)) != null && t.active){
					if (t.disarmedByActivation) t.disarm();
					t.reveal();
					Bestiary.setSeen(t.getClass());
					Bestiary.countEncounter(t.getClass());
					t.activate();
				}
				Dungeon.level.occupyCell(sheep);
			} else if (Actor.findChar(i) instanceof Mob){
				Buff.prolong(Actor.findChar(i), Trap.HazardAssistTracker.class, HazardAssistTracker.DURATION);
			}
		}
		Sample.INSTANCE.play(Assets.Sounds.PUFF);
		Sample.INSTANCE.play(Assets.Sounds.SHEEP);
	}

}
