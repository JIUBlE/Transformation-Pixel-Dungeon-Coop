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

package com.shatteredpixel.shatteredpixeldungeon.items.stones;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.Enchanting;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfKing;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfEnchantment;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.*;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.*;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;
import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndEnchantmentChoice;

public class StoneOfEnchantment extends InventoryStone {
	
	{
		preferredBag = Belongings.Backpack.class;
		image = ItemSpriteSheet.STONE_ENCHANT;

		unique = true;
	}

	@Override
	protected boolean usableOnItem(Item item) {
		return ScrollOfEnchantment.enchantable(item);
	}
	
	@Override
	protected void onItemSelected(Item item) {
		if (!anonymous) {
			curItem.detach(curUser.belongings.backpack);
			Catalog.countUse(getClass());
			Talent.onRunestoneUsed(curUser, curUser.pos, getClass());
		}

		if (item instanceof Weapon) {
			if(hero.hasTalent(Talent.STR_RUNE)){
                final Weapon.Enchantment enchants[] = new Weapon.Enchantment[3];
                Class<? extends Weapon.Enchantment> existing = ((Weapon) item).enchantment != null ? ((Weapon) item).enchantment.getClass() : null;
                enchants[1] = Weapon.Enchantment.randomCommon( existing );
                enchants[2] = Weapon.Enchantment.randomUncommon( existing );
                enchants[0] = Weapon.Enchantment.random( existing, enchants[1].getClass(), enchants[2].getClass());

				GameScene.show(WndEnchantmentChoice.weapon(curUser, item, null, enchants, ((Weapon) item)::enchant));
			} else {
				((Weapon)item).enchant();
                curUser.sprite.emitter().start( Speck.factory( Speck.LIGHT ), 0.1f, 5 );
                GLog.p(Messages.get(this, "weapon"));
                Enchanting.show( curUser, item );
			}
		}else if(item instanceof RingOfKing){
            ((RingOfKing) item).enchant(this);
        } else {
            if(hero.hasTalent(Talent.STR_RUNE)){
                final Armor.Glyph glyphs[] = new Armor.Glyph[3];
                Class<? extends Armor.Glyph> existing = ((Armor) item).glyph != null ? ((Armor) item).glyph.getClass() : null;
                glyphs[1] = Armor.Glyph.randomCommon( existing );
                glyphs[2] = Armor.Glyph.randomUncommon( existing );
                glyphs[0] = Armor.Glyph.random( existing, glyphs[1].getClass(), glyphs[2].getClass());
                GameScene.show(WndEnchantmentChoice.glyph(curUser, item, null, glyphs, ((Armor) item)::inscribe));
            } else {
                ((Armor)item).inscribe();
                curUser.sprite.emitter().start( Speck.factory( Speck.LIGHT ), 0.1f, 5 );
                Enchanting.show( curUser, item );
                GLog.p(Messages.get(this, "armor"));
            }
			
		}


		if(hero.pointsNegative(Talent.CURSEDMAN)>0){
			if (item instanceof Weapon) {
				Weapon w = (Weapon) item;
				w.enchant(Weapon.Enchantment.randomCurse());
			} else if (item instanceof Armor){
				Armor a = (Armor) item;
				a.inscribe(Armor.Glyph.randomCurse());
			}
			item.cursed=true;

		}
		
		useAnimation();
		
	}
	
    /** Ordinary native inscription. Keep the original 50/40/10 quality
     * roll, but only offer effects whose owner and cooperative damage paths
     * are already supported. This is deliberately not a full random-mode,
     * strong-rune choice, curse or all-enchantments implementation. */
    private static final Class<?>[][] COOP_ENCHANTS={
        {Chilling.class,Kinetic.class},
        {Blocking.class,Blooming.class,Projecting.class},
        {Grim.class,Vampiric.class,Crystal.class,Sweeping.class}
    };
    private static final Class<?>[][] COOP_GLYPHS={
        {Obfuscation.class,Swiftness.class,Potential.class},
        {Brimstone.class,Entanglement.class,Camouflage.class},
        {Affection.class,AntiMagic.class}
    };

    public boolean coopOrdinaryRuneAllowed(Hero owner){
        CoopParty party=CoopParty.active();
        return coopSourceAllowed(party,owner)&&!owner.randomMode&&owner.pointsInTalent(Talent.KEBI)<2;
    }

    private boolean coopSourceAllowed(CoopParty party,Hero owner){
        return party!=null&&owner!=null&&party.contains(owner)&&owner.isAlive()&&!party.incapacitated(owner)&&!party.won()
                &&owner.paralysed==0&&com.shatteredpixel.shatteredpixeldungeon.Dungeon.branch==0
                &&owner.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune.class)==null
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(owner)
                &&!owner.hasTalent(Talent.STR_RUNE)&&owner.pointsNegative(Talent.CURSEDMAN)==0
                &&party.ownerOf(this)==owner&&owner.belongings.backpack.contains(this)&&!owner.belongings.lostInventory()
                &&!anonymous&&quantity()>0&&isIdentified()&&whaleOwner()==0&&!isExtractionRaidLoot();
    }

    private static Object rollCoopEffect(Class<?>[][] pool,float[] chances,Class<?> old){
        // Every reviewed tier contains at least two native alternatives, so
        // excluding the old effect never changes the quality probabilities.
        ArrayList<Class<?>> choices=new ArrayList<>();
        for(Class<?> c:pool[Random.chances(chances)])if(c!=old)choices.add(c);
        return Reflection.newInstance(Random.element(choices));
    }

    public boolean inscribeEquipmentForCoop(Hero owner,Item target){
        CoopParty party=CoopParty.active();
        if(!Actor.isCurrentActor(owner)||!coopOrdinaryRuneAllowed(owner)||!party.stoneEnchantTarget(owner,target))return false;
        Object effect;
        if(target instanceof Weapon){
            Weapon.Enchantment old=((Weapon)target).enchantment;
            effect=rollCoopEffect(COOP_ENCHANTS,Weapon.Enchantment.typeChances,old==null?null:old.getClass());
        }else{
            Armor.Glyph old=((Armor)target).glyph;
            effect=rollCoopEffect(COOP_GLYPHS,Armor.Glyph.typeChances,old==null?null:old.getClass());
        }
        if(effect==null||detach(owner.belongings.backpack)==null)return false;
        Catalog.countUse(getClass());
        Talent.onRunestoneUsed(owner,owner.pos,getClass());
        if(target instanceof Weapon)((Weapon)target).enchant((Weapon.Enchantment)effect);
        else ((Armor)target).inscribe((Armor.Glyph)effect);
        owner.spend(1f);owner.busy();
        Invisibility.dispel(owner);
        updateQuickslot();
        return true;
    }

    /** The physical transformed output can be used on the same native royal
     * ring branch. Strong-rune choice and other equipment selectors remain separate. */
    public boolean coopRingRuneAllowed(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero owner){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        return coopSourceAllowed(party,owner)
                &&owner.heroClass==com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.PRINCESS;
    }

    public boolean inscribeRingForCoop(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero owner,RingOfKing target,boolean glyph){
        if(!com.shatteredpixel.shatteredpixeldungeon.actors.Actor.isCurrentActor(owner)
                ||!coopRingRuneAllowed(owner)||target==null||!target.coopRuneTarget(owner))return false;
        if(detach(owner.belongings.backpack)==null)return false;
        Catalog.countUse(getClass());
        Talent.onRunestoneUsed(owner,owner.pos,getClass());
        target.inscribeForCoop(owner,glyph);
        owner.spend(1f);owner.busy();
        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility.dispel(owner);
        updateQuickslot();
        return true;
    }

	@Override
	public int value() {
		return 30 * quantity;
	}

	@Override
	public int energyVal() {
		return 5 * quantity;
	}

}
