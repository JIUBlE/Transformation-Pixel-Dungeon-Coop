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

package com.shatteredpixel.shatteredpixeldungeon.items.scrolls;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class ScrollOfMirrorImage extends Scroll {

	{
		icon = ItemSpriteSheet.Icons.SCROLL_MIRRORIMG;
	}

	private static final int NIMAGES	= 2;
	
	@Override
	public void doRead() {
		detach(curUser.belongings.backpack);
		if ( spawnImages(curUser, NIMAGES) > 0){
			GLog.i(Messages.get(this, "copies"));
		} else {
			GLog.i(Messages.get(this, "no_copies"));
		}
		identify();
		
		Sample.INSTANCE.play( Assets.Sounds.READ );
		
		readAnimation();
	}

	public static int spawnImages( Hero hero, int nImages ){
		return spawnImages( hero, hero.pos, nImages);
	}

	//returns the number of images spawned
	public static int spawnImages( Hero hero, int pos, int nImages ){
		
		ArrayList<Integer> respawnPoints = new ArrayList<>();
		
		for (int i = 0; i < PathFinder.NEIGHBOURS9.length; i++) {
			int p = pos + PathFinder.NEIGHBOURS9[i];
			if (Actor.findChar( p ) == null && Dungeon.level.passable[p]) {
				respawnPoints.add( p );
			}
		}
		
		int spawned = 0;
		while (nImages > 0 && respawnPoints.size() > 0) {
			int index = Random.index( respawnPoints );
			
			MirrorImage mob = new MirrorImage();
			mob.duplicate( hero );
			GameScene.add( mob );
			ScrollOfTeleportation.appear( mob, respawnPoints.get( index ) );
			
			respawnPoints.remove( index );
			nImages--;
			spawned++;
		}
		
		return spawned;
	}

    /** Headless native spawn, with no rendering callback or player-global owner. */
    public static int spawnCoopImages(Hero reader){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        if(party==null||!party.contains(reader)||party.incapacitated(reader)||!Actor.isCurrentActor(reader))return 0;
        return spawnCoopImagesAt(reader,reader.pos,NIMAGES);
    }

    /** A genuine owned native MirrorDrone's timed spawn, not another scroll read. */
    public static int spawnCoopDroneImage(Hero reader,com.shatteredpixel.shatteredpixeldungeon.actors.hero.ally.AuxiliaryDrone.MirrorDrone drone){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        if(party==null||!party.contains(reader)||party.incapacitated(reader)||drone==null||!drone.isAlive()
                ||!Actor.isCurrentActor(drone)||drone.summonOwner()!=reader||!Dungeon.level.mobs.contains(drone))return 0;
        return spawnCoopImagesAt(reader,drone.pos,1);
    }

    /** Admission includes every possible cell in the original occupied
     * target mirror selection. Never silently prune an unaudited candidate. */
    public static boolean coopCurseImagesAllowed(int origin){
        com.shatteredpixel.shatteredpixeldungeon.levels.Level level=Dungeon.level;
        if(!com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap.coopOrdinarySummonFloor()
                ||!level.insideMap(origin)||Actor.findChar(origin)==null)return false;
        for(int delta:PathFinder.NEIGHBOURS9){
            int cell=origin+delta;
            if(cell<0||cell>=level.length())return false;
            if(Actor.findChar(cell)==null&&level.passable[cell]
                    &&(!coopImageCell(origin,cell)
                    ||!com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap.coopOrdinarySummonPressure(cell)))return false;
        }
        return true;
    }

    public static int spawnCoopCurseImages(Hero reader,int origin){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        if(party==null||!party.contains(reader)||party.incapacitated(reader)||!Actor.isCurrentActor(reader)
                ||!coopCurseImagesAllowed(origin))throw new IllegalStateException("Unsettled native mirror spawn");
        return spawnCoopImagesAt(reader,origin,NIMAGES);
    }

    private static boolean coopImageCell(int origin,int cell){
        com.shatteredpixel.shatteredpixeldungeon.levels.Level level=Dungeon.level;
        if(!level.insideMap(cell)||!level.adjacent(origin,cell)||!level.passable[cell]||level.pit[cell]
                ||Actor.findChar(cell)!=null||level.traps.get(cell)!=null||level.plants.get(cell)!=null)return false;
        int terrain=level.map[cell];
        if(terrain!=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY
                &&terrain!=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY_DECO
                &&terrain!=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.GRASS
                &&terrain!=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMBERS)return false;
        return com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(cell,
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire.class)<=0;
    }

    private static int spawnCoopImagesAt(Hero reader,int origin,int limit){
        com.shatteredpixel.shatteredpixeldungeon.levels.Level level=Dungeon.level;
        ArrayList<Integer> cells=new ArrayList<>();
        for(int delta:PathFinder.NEIGHBOURS9){
            int cell=origin+delta;
            if(!coopImageCell(origin,cell))continue;
            cells.add(cell);
        }
        int count=0;
        while(count<limit&&!cells.isEmpty()){
            MirrorImage mob=new MirrorImage();
            mob.duplicate(reader);
            mob.pos=cells.remove(Random.index(cells));
            level.mobs.add(mob);
            Actor.add(mob);
            level.occupyCell(mob);
            count++;
        }
        return count;
    }

	@Override
    public int value() {
        return Scroll.value(ScrollOfMirrorImage.class, quantity, isKnown());
    }
}
