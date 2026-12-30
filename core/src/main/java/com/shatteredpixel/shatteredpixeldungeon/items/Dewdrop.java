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

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VialOfBlood;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

public class Dewdrop extends Item {
	
	{
		image = ItemSpriteSheet.DEWDROP;
		
		stackable = true;
		dropsDownHeap = true;
	}
	
	@Override
	public boolean doPickUp(Hero hero, int pos) {
		
		Waterskin flask = hero.belongings.getItem( Waterskin.class );
		Catalog.setSeen(getClass());
		Statistics.itemTypesDiscovered.add(getClass());
		
		if (flask != null && !flask.isFull()){

			flask.collectDew(this, hero);
			GameScene.pickUp( this, pos );
			if(hero.pointsNegative(Talent.WASH_HAND)> Random.Int(10)){
				Buff.affect(hero, Poison.class).set(3);
			}

		} else if(flask != null && hero.hasTalent(Talent.MILITARY_WATERSKIN) && flask.volume<20+hero.pointsInTalent(Talent.MILITARY_WATERSKIN)*15){
			flask.collectDew(this, hero);
			GameScene.pickUp( this, pos );
		}else {

			int terr = Dungeon.level.map[pos];
			if (!consumeDew(1, hero, terr == Terrain.ENTRANCE || terr == Terrain.ENTRANCE_SP
					|| terr == Terrain.EXIT || terr == Terrain.UNLOCKED_EXIT)){
				return false;
			} else {
				Catalog.countUse(getClass());
			}
			
		}
		
		Sample.INSTANCE.play( Assets.Sounds.DEWDROP );
		hero.spendAndNext(CoopParty.active()==null ? pickupDelay() : pickupDelay(hero));
		
		return true;
	}

    /** Side-effect-free pickup preflight for the actual physical drop. */
    public boolean canPickupForCoop(Hero owner,int cell){
        CoopParty party=CoopParty.active();
        if(party==null||owner==null||!party.contains(owner)||party.incapacitated(owner)
                ||!owner.isAlive()||quantity()!=1||whaleOwner()!=0||isExtractionRaidLoot()
                ||party.ownerOf(this)!=null||!Dungeon.level.insideMap(cell))return false;
        Waterskin skin=owner.belongings.getItem(Waterskin.class);
        if(skin!=null&&skin.volume<skin.capacityFor(owner))return true;
        int terrain=Dungeon.level.map[cell];
        return terrain==Terrain.ENTRANCE||terrain==Terrain.ENTRANCE_SP||terrain==Terrain.EXIT
                ||terrain==Terrain.UNLOCKED_EXIT||owner.HP<owner.HT
                ||shieldGain(owner,healAmount(1,owner),0)>0;
    }

    private static int healAmount(int quantity,Hero owner){
        int heal=Math.round(owner.HT*.05f*quantity);
        if(owner.hasTalent(Talent.QUALITY_ABSORPTION))heal+=owner.pointsInTalent(Talent.QUALITY_ABSORPTION)+1;
        return heal;
    }
    private static int shieldGain(Hero owner,int heal,int effect){
        if(!owner.hasTalent(Talent.SHIELDING_DEW))return 0;
        int max=Math.round(owner.HT*.2f*owner.pointsInTalent(Talent.SHIELDING_DEW));
        Barrier barrier=owner.buff(Barrier.class);
        return Math.min(heal-effect,max-(barrier==null?0:barrier.shielding()));
    }

	public static boolean consumeDew(int quantity, Hero hero, boolean force){
		//20 drops for a full heal
        int heal=healAmount(quantity,hero);
        int effect=Math.min(hero.HT-hero.HP,heal);
        int shield=shieldGain(hero,heal,effect);

		if (effect > 0 || shield > 0) {

			int vial=CoopParty.active()==null?VialOfBlood.bloodVialLevel():VialOfBlood.bloodVialLevel(hero);
			if (effect > 0 && quantity > 1 && vial!=-1){
				Healing healing = Buff.affect(hero, Healing.class);
				healing.setHeal(effect,0,CoopParty.active()==null?VialOfBlood.maxHealPerTurn():VialOfBlood.maxHealPerTurn(vial,hero.HT));
				healing.applyVialEffect();
			} else {
				hero.heal(effect);
			}

			if (shield > 0) {
				Buff.affect(hero, Barrier.class).incShield(shield);
				if(hero.sprite!=null)hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString(shield), FloatingText.SHIELDING );
			}

		} else if (!force) {
			GLog.i( Messages.get(Dewdrop.class, "already_full") );
			return false;
		}

		return true;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	//max of one dew in a stack

	@Override
	public Item merge( Item other ){
		if (isSimilar( other )){
			quantity = 1;
			other.quantity = 0;
		}
		return this;
	}

	@Override
	public Item quantity(int value) {
		quantity = Math.min( value, 1);
		return this;
	}

}
