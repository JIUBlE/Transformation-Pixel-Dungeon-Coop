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

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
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
	
    // Source is relevant only while the initial native attach freezes
    // one real inventory unit. The periodic Frost buff has no source effect.
    private transient Hero initialFreezeOwner;
    private transient boolean initialFreezeRestricted;
    private transient Char initialFuryActor;
    private transient com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing initialFuryCold;

    private static Frost forCast(Char target,Hero caster){return forCast(target,caster,false);}
    private static Frost forCast(Char target,Hero caster,boolean restricted){return forCast(target,caster,restricted,null);}
    private static Frost forCast(Char target,Hero caster,boolean restricted,Char furyActor){
        return forCast(target,caster,restricted,furyActor,null);
    }
    private static Frost forCast(Char target,Hero caster,boolean restricted,Char furyActor,
                                 com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing furyCold){
        Frost frost=target.buff(Frost.class);
        if(frost!=null)return frost;
        CoopParty party=CoopParty.active();
        Frost created=new Frost();
        created.initialFreezeOwner=party!=null&&party.contains(caster)?caster:null;
        created.initialFreezeRestricted=restricted;
        created.initialFuryActor=furyActor;created.initialFuryCold=furyCold;
        try{
            created.attachTo(target);
            return created;
        }finally{created.initialFreezeOwner=null;created.initialFreezeRestricted=false;created.initialFuryActor=null;created.initialFuryCold=null;}
    }

    public static Frost affectFromCast(Char target,Hero caster,float duration){
        if(CoopParty.active()==null)return Buff.affect(target,Frost.class,duration);
        duration=BronzeWatch.adjustDuration(target,duration);
        Frost frost=forCast(target,caster);
        frost.spend(duration*target.resist(Frost.class));
        return frost;
    }

    public static Frost prolongFromCast(Char target,Hero caster,float duration){
        if(CoopParty.active()==null)return Buff.prolong(target,Frost.class,duration);
        duration=BronzeWatch.adjustDuration(target,duration);
        Frost frost=forCast(target,caster);
        frost.postpone(duration*target.resist(Frost.class));
        return frost;
    }

    /** Restricted elemental cold and its incidental bottle callback only.
     * Existing ordinary Frost, including tested gas/Purity and SnapFreeze
     * shatters, retains the already verified original effect path. */
    public static Frost applyFromCoop(Char target,Hero source,float duration,boolean prolong){
        if(CoopParty.active()==null)return prolong?Buff.prolong(target,Frost.class,duration):Buff.affect(target,Frost.class,duration);
        float adjusted=BronzeWatch.adjustDuration(target,duration);
        Frost frost=forCast(target,source,true);
        if(frost.target!=target)return frost;
        float effective=adjusted*target.resist(Frost.class);
        if(prolong)frost.postpone(effective);else frost.spend(effective);
        return frost;
    }
    /** Do not choose from a filtered candidate pool. If a currently eligible
     * native bottle is not verified, keep this future branch gated and fail
     * explicitly before changing either selected recipient. */
    public static boolean coopFuryFreezeAllowed(Char target,Char caster){
        if(!ChaosMagicFury.resolvingFor(caster)||target==null)return false;
        if(target.buff(Frost.class)!=null||target.isImmune(Frost.class))return true;
        return furyInventoryAllowed(target,caster);
    }
    private static boolean furyInventoryAllowed(Char target,Char caster){
        if(target instanceof Hero&&!VaultLevel.isActive()&&!((Hero)target).belongings.lostInventory()){
            for(Item item:((Hero)target).belongings.backpack.items)
                if(!item.unique&&item instanceof Potion&&!((Potion)item).canFreezeShatterForFury(caster,target.pos))return false;
        }
        if(target instanceof Thief){
            Item item=((Thief)target).item;
            if(item instanceof Potion&&!item.unique&&!((Potion)item).canFreezeShatterForFury(caster,target.pos))return false;
        }
        return true;
    }

    public static Frost applyFromFury(Char target,Char caster,float duration){
        if(!coopFuryFreezeAllowed(target,caster))throw new IllegalStateException("Unverified Tower Fury Frost inventory");
        CoopParty party=CoopParty.active();
        Char accountable=party.combatStats().originFor(target,caster);
        Hero source=party.contains(accountable)?(Hero)accountable:null;
        float effective=BronzeWatch.adjustDuration(target,duration);
        Frost frost=forCast(target,source,true,caster);
        if(frost.target==target)frost.spend(effective*target.resist(Frost.class));
        return frost;
    }

    public static boolean coopFuryColdInventoryAllowed(Char target,Char caster,boolean nested){
        if(target instanceof Hero&&!VaultLevel.isActive()&&!((Hero)target).belongings.lostInventory()){
            for(Item item:((Hero)target).belongings.backpack.items)
                if(!item.unique&&item instanceof Potion&&!((Potion)item).canFreezeShatterForTowerCold(target.pos,caster,nested))return false;
        }
        if(target instanceof Thief){
            Item item=((Thief)target).item;
            if(item instanceof Potion&&!item.unique&&!((Potion)item).canFreezeShatterForTowerCold(target.pos,caster,nested))return false;
        }
        return true;
    }

    public static Frost applyFromFuryCold(Char target,com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing cold,float duration){
        if(cold==null||target==null||!cold.deliveringFuryColdAt(target.pos)||Actor.findChar(target.pos)!=target)
            throw new IllegalStateException("Invalid persistent native Fury Frost target");
        Char caster=cold.furyColdDeliverySource(target);
        if(target.buff(Frost.class)==null&&!coopFuryColdInventoryAllowed(target,caster,true))
            throw new IllegalStateException("Unverified native Fury cold inventory");
        Frost frost=forCast(target,caster instanceof Hero?(Hero)caster:null,true,null,cold);
        if(frost.target==target)frost.spend(BronzeWatch.adjustDuration(target,duration)*target.resist(Frost.class));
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
        CoopParty party=CoopParty.active();
        // Match the live cooperative damage/movement/control boundary. A
        // downed unit is still on its map cell, but may not acquire a new
        // control timer or suffer a private inventory mutation. The native
        // War commander's protection similarly precedes delivery.
        if(party!=null&&(!target.isAlive()||party.incapacitated(target)
                ||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(target)))return false;
        if(initialFuryCold!=null&&(!initialFuryCold.deliveringFuryColdAt(target.pos)
                ||!coopFuryColdInventoryAllowed(target,initialFuryCold.furyColdDeliverySource(target),true)))
            throw new IllegalStateException("Unverified native Fury cold inventory at Frost attachment");
        if(initialFuryActor!=null&&!furyInventoryAllowed(target,initialFuryActor))
            throw new IllegalStateException("Unverified native Fury inventory at actual Frost delivery");
		Buff.detach( target, Burning.class );

		if (super.attachTo( target )) {
			
			target.paralysed++;
			target.onActionBlockStateChanged();
			Buff.detach( target, Chill.class );
            if(initialFuryActor==null&&initialFuryCold==null&&initialFreezeRestricted&&party!=null
                    &&!coopInventoryFreezeAllowed(target,initialFreezeOwner,true))return true;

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
                        if(initialFuryActor!=null)((Potion)toFreeze).freezeShatterForFury(initialFuryActor,hero.pos);
                        else if(initialFuryCold!=null)((Potion)toFreeze).freezeShatterForFuryCold(initialFuryCold,hero.pos);
                        else if(initialFreezeRestricted)((Potion)toFreeze).freezeShatterForCoop(hero.pos,initialFreezeOwner,true);
                        else ((Potion)toFreeze).shatterFromEnvironment(initialFreezeOwner,hero.pos);
					} else if (toFreeze instanceof MysteryMeat){
						FrozenCarpaccio carpaccio = new FrozenCarpaccio();
						if (!carpaccio.collect( hero.belongings.backpack )) {
							if(party==null)Dungeon.level.dropAndAnimate(carpaccio,target.pos);
                            else Dungeon.level.drop(carpaccio,target.pos);
						}
					}
				}
				
			} else if (target instanceof Thief) {

				Item item = ((Thief) target).item;

				if (item instanceof Potion && !item.unique) {
                    if(CoopParty.active()!=null){
                        // A recursive cold/status callback must not freeze the
                        // same carried item a second time or erase a new item.
                        ((Thief)target).item=null;
                        if(initialFuryActor!=null)((Potion)item).freezeShatterForFury(initialFuryActor,target.pos);
                        else if(initialFuryCold!=null)((Potion)item).freezeShatterForFuryCold(initialFuryCold,target.pos);
                        else if(initialFreezeRestricted)((Potion)item).freezeShatterForCoop(target.pos,initialFreezeOwner,true);
                        else ((Potion)item).shatterFromEnvironment(initialFreezeOwner,target.pos);
                    }else{
                        ((Potion)item).shatter(target.pos);
                        ((Thief)target).item=null;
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
