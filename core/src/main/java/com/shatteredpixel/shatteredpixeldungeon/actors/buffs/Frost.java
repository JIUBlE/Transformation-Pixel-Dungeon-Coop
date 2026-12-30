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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.BronzeWatch;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class Frost extends FlavourBuff {

	public static final float DURATION	= 10f;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}
	
    // A fresh native attachment may synchronously break exactly one
    // physical inventory item; the context is never retained on the Actor.
    private transient Hero shatterSource;
    private transient boolean shatterContext;
    public static Frost applyFromCoop(Char target,Hero source,float duration,boolean prolong){
        if(CoopParty.active()==null)return prolong?Buff.prolong(target,Frost.class,duration):Buff.affect(target,Frost.class,duration);
        float adjusted=BronzeWatch.adjustDuration(target,duration);
        Frost frost=target.buff(Frost.class);
        if(frost==null){
            frost=new Frost();
            frost.shatterSource=source;frost.shatterContext=true;
            try{frost.attachTo(target);}
            finally{frost.shatterSource=null;frost.shatterContext=false;}
        }
        float effective=adjusted*target.resist(Frost.class);
        if(prolong)frost.postpone(effective);else frost.spend(effective);
        return frost;
    }

    public static boolean coopInventoryFreezeAllowed(Char target,Hero source,boolean provenContext){
        if(target instanceof Hero&&!VaultLevel.isActive()&&!((Hero)target).belongings.lostInventory()){
            for(Item item:((Hero)target).belongings.backpack.items)
                if(!item.unique&&item instanceof Potion&&!((Potion)item).canFreezeShatterForCoop(target.pos,source,provenContext))return false;
        }
        if(target instanceof Thief){
            Item item=((Thief)target).item;
            if(item instanceof Potion&&!item.unique&&!((Potion)item).canFreezeShatterForCoop(target.pos,source,provenContext))return false;
        }
        return true;
    }

	@Override
	public boolean attachTo( Char target ) {
		Buff.detach( target, Burning.class );

		if (super.attachTo( target )) {
			
			target.paralysed++;
			target.onActionBlockStateChanged();
			Buff.detach( target, Chill.class );

			// Never let an unreviewed bottle enter a native solo-only callback
            // merely because another Frost source used generic Buff.affect.
            // A real direct Frost remains meaningful; only this incidental
            // item effect is deferred if its complete random pool is unsafe.
            if(CoopParty.active()!=null&&!coopInventoryFreezeAllowed(target,shatterSource,shatterContext))return true;

			if (target instanceof Hero && !VaultLevel.isActive()) {

				Hero hero = (Hero)target;
				ArrayList<Item> freezable = new ArrayList<>();
				//does not reach inside of containers
				if (!hero.belongings.lostInventory()) {
					for (Item i : hero.belongings.backpack.items) {
						if (!i.unique && (i instanceof Potion || i instanceof MysteryMeat)) {
							freezable.add(i);
						}
					}
				}
				
				if (!freezable.isEmpty()){
					Item toFreeze = Random.element(freezable).detach( hero.belongings.backpack );
					GLog.w( Messages.capitalize(Messages.get(this, "freezes", toFreeze.title())) );
					if (toFreeze instanceof Potion){
						if(CoopParty.active()==null)((Potion) toFreeze).shatter(hero.pos);
                        else ((Potion)toFreeze).freezeShatterForCoop(hero.pos,shatterSource,shatterContext);
					} else if (toFreeze instanceof MysteryMeat){
						FrozenCarpaccio carpaccio = new FrozenCarpaccio();
						if (!carpaccio.collect( hero.belongings.backpack )) {
							if(CoopParty.active()==null)Dungeon.level.dropAndAnimate( carpaccio, target.pos );
                            else Dungeon.level.drop(carpaccio,target.pos);
						}
					}
				}
				
			} else if (target instanceof Thief) {

				Item item = ((Thief) target).item;

				if (item instanceof Potion && !item.unique) {
					if(CoopParty.active()==null){
                        ((Potion) ((Thief) target).item).shatter(target.pos);
                        ((Thief) target).item = null;
                    }else{
                        ((Thief)target).item=null;
                        ((Potion)item).freezeShatterForCoop(target.pos,shatterSource,shatterContext);
                    }
				} else if (item instanceof MysteryMeat){
					((Thief) target).item = new FrozenCarpaccio();
				}

			}

			return true;
		} else {
			return false;
		}
	}
	
	@Override
	public void detach() {
		super.detach();
		if (target.paralysed > 0)
			target.paralysed--;
		target.onActionBlockStateChanged();
		if (Dungeon.level.water[target.pos])
			Buff.prolong(target, Chill.class, Chill.DURATION/2f);
	}
	
	@Override
	public int icon() {
		return BuffIndicator.FROST;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0f, 0.75f, 1f);
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, (DURATION - visualcooldown()) / DURATION);
	}

	@Override
	public void fx(boolean on) {
		if (on) {
			target.sprite.add(CharSprite.State.FROZEN);
			target.sprite.add(CharSprite.State.PARALYSED);
		} else {
			target.sprite.remove(CharSprite.State.FROZEN);
			if (target.paralysed <= 1) target.sprite.remove(CharSprite.State.PARALYSED);
		}
	}

	{
		//can't chill what's frozen!
		immunities.add( Chill.class );
	}

}
