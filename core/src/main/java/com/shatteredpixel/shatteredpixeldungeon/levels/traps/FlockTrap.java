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
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.BlacksmithWebAnchor;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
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
        if(floor==null||center<0||center>=floor.length()||!floor.insideMap(center)
                ||Dungeon.branch!=0||Dungeon.bossLevel()||floor.locked)return false;
        for(int i:spawnPoints(center)){
            // The preceding native proc can kill the collision target
            // (e.g. illuminated Priest target), leaving center free.
            if(!floor.insideMap(i)||i!=center&&Actor.findChar(i)!=null||floor.pit[i])continue;
            int terrain=floor.map[i];
            if(floor.traps.get(i)!=null||floor.plants.get(i)!=null||floor.getTransition(i)!=null
                    ||Blob.volumeAt(i,Web.class)>0||BlacksmithWebAnchor.existsAt(i)
                    ||Blob.volumeAt(i,SacrificialFire.class)>0)return false;
            // No grass trample, wells, doors or specialized floor tiles.
            if(terrain!=Terrain.EMPTY&&terrain!=Terrain.EMPTY_DECO&&terrain!=Terrain.EMBERS
                    &&terrain!=Terrain.GRASS&&terrain!=Terrain.WATER)return false;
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
