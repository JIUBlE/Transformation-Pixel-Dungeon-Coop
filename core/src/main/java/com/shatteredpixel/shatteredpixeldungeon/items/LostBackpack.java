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
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Shuriken_Box;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.audio.Sample;

public class LostBackpack extends Item {

	{
		image = ItemSpriteSheet.BACKPACK;

		unique = true;
	}

    // A cooperative marker records both physical Hero actor identity and stable seat.
    // Zero id is the native solo backpack; it is never a co-op recovery capability.
    private int coopOwnerId;
    private int coopOwnerSeat=-1;

    public static LostBackpack forCoop(Hero owner){
        CoopParty party=CoopParty.active();
        if(party==null||owner==null||!party.contains(owner)||party.incapacitated(owner)
                ||owner.buff(LostInventory.class)==null||owner.id()<=0)
            throw new IllegalArgumentException("No cooperative inventory to recover");
        for(Heap heap:Dungeon.level.heaps.valueList())for(Item item:heap.items)
            if(item instanceof LostBackpack&&((LostBackpack)item).coopOwnerId==owner.id())
                throw new IllegalStateException("Duplicate cooperative inventory marker");
        LostBackpack pack=new LostBackpack();
        pack.coopOwnerId=owner.id();pack.coopOwnerSeat=party.slotOf(owner);
        return pack;
    }

    public boolean canRecoverForCoop(Hero owner,int cell){
        CoopParty party=CoopParty.active();
        if(party==null||owner==null||!party.contains(owner)||party.incapacitated(owner)||!owner.isAlive()
                ||coopOwnerId<=0||owner.id()!=coopOwnerId||party.slotOf(owner)!=coopOwnerSeat
                ||owner.buff(LostInventory.class)==null||cell<0||cell>=Dungeon.level.length())return false;
        Heap heap=Dungeon.level.heaps.get(cell);
        return heap!=null&&heap.type==Heap.Type.HEAP&&heap.items.contains(this);
    }

    @Override public void storeInBundle(Bundle bundle){
        super.storeInBundle(bundle);
        if(coopOwnerId>0){bundle.put("coop_lost_owner_id",coopOwnerId);bundle.put("coop_lost_owner_seat",coopOwnerSeat);}
    }

    @Override public void restoreFromBundle(Bundle bundle){
        super.restoreFromBundle(bundle);
        coopOwnerId=bundle.getInt("coop_lost_owner_id");
        coopOwnerSeat=bundle.contains("coop_lost_owner_seat")?bundle.getInt("coop_lost_owner_seat"):-1;
        if(coopOwnerId<0||coopOwnerId==0&&coopOwnerSeat!=-1
                ||coopOwnerId>0&&(coopOwnerSeat<0||coopOwnerSeat>1))
            throw new IllegalArgumentException("Invalid cooperative inventory marker owner");
    }

	@Override
	public boolean doPickUp(Hero hero, int pos) {
        CoopParty party=CoopParty.active();
        if(party!=null){
            if(!canRecoverForCoop(hero,pos)||hero.pos!=pos||!Actor.isCurrentActor(hero))return false;
        }else if(coopOwnerId>0)return false;
		if (hero.buff(LostInventory.class) != null){
			hero.buff(LostInventory.class).detach();
		}

		MagicalHolster holster = hero.belongings.getItem(MagicalHolster.class);
		for (Item i : hero.belongings){
            boolean wasKept=party==null?i.keptThroughLostInventory():i.keptThroughLostInventory(hero);
            if(party!=null)i.clearKeptForCoop();
			if (wasKept){
				i.keptThoughLostInvent = false; //don't reactivate, was previously activated
			} else {
				if (i instanceof EquipableItem && i.isEquipped(hero)){
					((EquipableItem) i).activate(hero);
				} else if ( i instanceof CloakOfShadows && hero.hasTalent(Talent.LIGHT_CLOAK)){
					((CloakOfShadows) i).activate(hero);
				}else if (i instanceof Shuriken_Box && hero.hasTalent(Talent.LIGHT_BOX)) {
					((Shuriken_Box) i).activate(hero);
				}  else if ( i instanceof HolyTome && hero.hasTalent(Talent.LIGHT_READING)){
					((HolyTome) i).activate(hero);
				}else if ( i instanceof InstructionTool && hero.hasTalent(Talent.QUICK_TOOL)){
					((InstructionTool) i).activate(hero);
				} else if (i instanceof Wand){
					if (holster != null && holster.contains(i)){
						((Wand) i).charge(hero, MagicalHolster.HOLSTER_SCALE_FACTOR);
					} else {
						((Wand) i).charge(hero);
					}
				} else if (i instanceof MagesStaff){
					((MagesStaff) i).applyWandChargeBuff(hero);
				}
			}
		}

		hero.updateHT(false);

        if(party==null){
            Item.updateQuickslot();
            Sample.INSTANCE.play( Assets.Sounds.DEWDROP );
            hero.spendAndNext(pickupDelay());
            GameScene.pickUp( this, pos );
            ((HeroSprite)hero.sprite).updateArmor();
            Notes.remove(Notes.Landmark.LOST_PACK);
        }else{
            // The authority emits the normal committed inventory/heap frame.
            // Solo Notes, scene, sound and global quickslot are not addressed.
            hero.spendAndNext(pickupDelay(hero));
        }
		return true;
	}
}
