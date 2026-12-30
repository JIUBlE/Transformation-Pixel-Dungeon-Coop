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

package com.shatteredpixel.shatteredpixeldungeon.items.potions;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;

public class PotionOfFrost extends Potion {

	{
		icon = ItemSpriteSheet.Icons.POTION_FROST;
	}
	
	@Override
	public void shatter( int cell ) {

		splash( cell );
		if (Dungeon.level.heroFOV[cell]) {
			identifyVisibleShatter(cell);

			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
		}
		
		for (int offset : PathFinder.NEIGHBOURS9){
			if ((com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active()==null||Dungeon.level.insideMap(cell+offset))&&!Dungeon.level.solid[cell+offset]) {
				
                if(furyColdShatterSource()!=null)GameScene.add(Freezing.seedFromFuryCold(cell+offset,10,furyColdShatterSource()));
                else if(furyShatterActor()!=null)GameScene.add(Freezing.seedFromFury(cell+offset,10,furyShatterActor()));
                else GameScene.add(com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active()==null?Blob.seed(cell+offset,10,Freezing.class)
                        :restrictedFreezeShatter?Freezing.seedFromElementalCast(cell+offset,10,coopEffectOwner)
                        :Freezing.seedFromCast(cell+offset,10,coopEffectOwner));
				
			}
		}
		
	}
	
	@Override
    public int value() {
        return Potion.value(PotionOfFrost.class, quantity, isKnown());
    }
}
