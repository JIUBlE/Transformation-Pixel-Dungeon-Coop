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

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.Transmuting;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.Brew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.Elixir;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.ExoticPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfKing;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ExoticScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.Runestone;
import com.shatteredpixel.shatteredpixeldungeon.items.treasures.Treasures;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.TippedDart;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Reflection;

public class ScrollOfTransmutation extends InventoryScroll {
	
	{
		icon = ItemSpriteSheet.Icons.SCROLL_TRANSMUTE;
		
		bones = true;

		talentFactor = 2f;
	}

	@Override
	protected boolean usableOnItem(Item item) {
		if (item instanceof Treasures) {
			return false;
		}

		//all melee weapons, except pickaxe when in a mining level
		if (item instanceof MeleeWeapon){
			return !(item instanceof Pickaxe && Dungeon.level instanceof MiningLevel) && !(item instanceof RitualDagger);

		//all missile weapons except untipped darts
		} else if (item instanceof MissileWeapon){
			return item.getClass() != Dart.class;

		//all regular or exotic potions. No brews or elixirs
		} else if (item instanceof Potion){
			return !(item instanceof Elixir || item instanceof Brew);

		//all regular or exotic scrolls, except itself (unless un-ided, in which case it was already consumed)
		} else if (item instanceof Scroll) {
			return (item != this || item.quantity() > 1 || identifiedByUse) && item.getClass() != ScrollOfMetamorphosis.class;

		//all non-unique artifacts (no holy tome or cloak of shadows, basically)
		} else if (item instanceof Artifact) {
			return !item.unique;

		//all rings, wands, trinkets, seeds, and runestones
		} else {
			return (item instanceof Ring && !(item instanceof RingOfKing)) || item instanceof Wand || item instanceof Trinket
					|| item instanceof Plant.Seed || item instanceof Runestone;
		}
	}
	
	@Override
	protected void onItemSelected(Item item) {
		
		Item result = changeItem(item);
		if (result != null) {
			result.upgradeScrollUses = item.upgradeScrollUses;
		}
		
		if (result == null){
			//This shouldn't ever trigger
			GLog.n( Messages.get(this, "nothing") );
			curItem.collect( curUser.belongings.backpack );
		} else {
			if (result != item) {
				int slot = Dungeon.quickslot.getSlot(item);
				if (item.isEquipped(hero)) {
					item.cursed = false; //to allow it to be unequipped
					if (item instanceof Artifact && result instanceof Ring){
						//if we turned an equipped artifact into a ring, ring goes into inventory
						((EquipableItem) item).doUnequip(hero, false);
						if (!result.collect()){
							Dungeon.level.drop(result, curUser.pos).sprite.drop();
						}
					} else if (item instanceof KindOfWeapon && hero.belongings.secondWep() == item){
						((EquipableItem) item).doUnequip(hero, false);
						((KindOfWeapon) result).equipSecondary(hero);
					} else {
                        boolean unequipped = true;
                        if(hero.pointsInTalent(Talent.MORE_CHANCE)<2 && hero.belongings.artifact()==item && result instanceof Ring){
                            unequipped = false;
                        }
						((EquipableItem) item).doUnequip(hero, false);

                        if(unequipped){
                            ((EquipableItem) result).doEquip(hero);
                        }else{
                            if (!result.collect()){
                                Dungeon.level.drop(result, curUser.pos).sprite.drop();
                            }
                        }

					}
					hero.spend(-hero.cooldown()); //cancel equip/unequip time
				} else {
					if (TransmutationStackPolicy.removesEntireStack(item)) {
						item.detachAll(hero.belongings.backpack);
					} else {
						item.detach(hero.belongings.backpack);
					}
					if (!result.collect()) {
						Dungeon.level.drop(result, curUser.pos).sprite.drop();
					} else if (result.stackable && hero.belongings.getSimilar(result) != null){
						result = hero.belongings.getSimilar(result);
					}
				}
				if (slot != -1
						&& result.defaultAction() != null
						&& !Dungeon.quickslot.isNonePlaceholder(slot)
						&& hero.belongings.contains(result)){
					Dungeon.quickslot.setSlot(slot, result);
				}
			}
			if (result.isIdentified()){
				Catalog.setSeen(result.getClass());
				Statistics.itemTypesDiscovered.add(result.getClass());
			}
			Transmuting.show(curUser, item, result);
			curUser.sprite.emitter().start(Speck.factory(Speck.CHANGE), 0.2f, 10);
			GLog.p( Messages.get(this, "morph") );
		}
		
	}

    /** No candidate probing constructs objects or consumes the native RNG.
     * An unaudited equipped/unique/artifact/staff lifecycle is intentionally
     * not exposed as a valid target, instead of running its solo modal.
     */
    public static boolean canTransmuteForCoop(Hero reader,Item item){
        if(reader==null||item==null||item.quantity()<=0||item.isEquipped(reader)
                ||!reader.belongings.backpack.contains(item)||item.whaleOwner()!=0||item.isExtractionRaidLoot()
                ||item instanceof Treasures||Challenges.isItemBlocked(item))return false;
        if(item instanceof MagesStaff||item instanceof Artifact||item instanceof Trinket||item instanceof TippedDart)return false;
        if(item instanceof MeleeWeapon){
            int tier=((MeleeWeapon)item).tier;
            return tier>0&&!(item instanceof Pickaxe&&Dungeon.level instanceof MiningLevel)
                    &&!(item instanceof RitualDagger)&&hasAlternative(weaponCategoryForTransmutation((Weapon)item),item);
        }
        if(item instanceof MissileWeapon)
            return item.getClass()!=Dart.class&&((MissileWeapon)item).tier>0
                    &&hasAlternative(weaponCategoryForTransmutation((Weapon)item),item);
        if(item instanceof Scroll){
            if(item instanceof ExoticScroll)return ((Scroll)item).isKnown()&&item.getClass()!=ScrollOfMetamorphosis.class
                    &&ExoticScroll.exoToReg.containsKey(item.getClass());
            return ExoticScroll.regToExo.containsKey(item.getClass());
        }
        if(item instanceof Potion){
            if(item instanceof ExoticPotion)return ((Potion)item).isKnown()&&ExoticPotion.exoToReg.containsKey(item.getClass());
            return !(item instanceof Elixir||item instanceof Brew)&&ExoticPotion.regToExo.containsKey(item.getClass());
        }
        if(item instanceof Ring)return !(item instanceof RingOfKing)&&hasAlternative(Generator.Category.RING,item);
        if(item instanceof Wand)return hasAlternative(Generator.Category.WAND,item);
        if(item instanceof Plant.Seed)return hasAlternative(Generator.Category.SEED,item);
        if(item instanceof Runestone)return hasAlternative(Generator.Category.STONE,item);
        return false;
    }

    private static boolean hasAlternative(Generator.Category category,Item item){
        float[] probs=category.defaultProbsTotal!=null?category.defaultProbsTotal:category.defaultProbs;
        if(probs==null||category.classes==null||probs.length!=category.classes.length)return false;
        for(int i=0;i<probs.length;i++){
            Class<?> candidate=category.classes[i];
            if(probs[i]>0&&candidate!=item.getClass()&&Item.class.isAssignableFrom(candidate)
                    &&!Challenges.isItemBlocked(candidate.asSubclass(Item.class),Dungeon.challenges))return true;
        }
        return false;
    }

    /** Execute the original transformation for the actual reader's physical
     * inventory. No global quickslot, static selector, sprite callback, or
     * extra equip turn. The native whole-set missile rule is preserved.
     * False is the original no-result path; caller may return the read unit.
     */
    public static boolean transmuteForCoop(Hero reader,Item item){
        CoopParty party=CoopParty.active();
        if(party==null||!party.contains(reader)||party.incapacitated(reader)||!Actor.isCurrentActor(reader)
                ||!canTransmuteForCoop(reader,item))return false;
        Item result=changeItem(item);
        if(result==null)return false;
        result.upgradeScrollUses=item.upgradeScrollUses;
        if(result!=item){
            int slot=reader.quickSlots().getSlot(item);
            if(TransmutationStackPolicy.removesEntireStack(item))item.detachAll(reader.belongings.backpack);
            else if(item.detach(reader.belongings.backpack)==null)throw new IllegalStateException("Missing verified transmutation target");
            if(!result.collect(reader.belongings.backpack))Dungeon.level.drop(result,reader.pos);
            else if(result.stackable&&reader.belongings.getSimilar(result)!=null)result=reader.belongings.getSimilar(result);
            if(slot!=-1&&result.defaultAction()!=null&&!reader.quickSlots().isNonePlaceholder(slot)
                    &&reader.belongings.contains(result))
                reader.quickSlots().setSlot(slot,result);
        }
        if(result.isIdentified()){
            Catalog.setSeen(result.getClass());
            Statistics.itemTypesDiscovered.add(result.getClass());
        }
        return true;
    }

	public static Item changeItem( Item item ){
		if (item instanceof MagesStaff) {
			return changeStaff((MagesStaff) item);
		}else if (item instanceof TippedDart){
			return changeTippedDart( (TippedDart)item );
		} else if (item instanceof MeleeWeapon || item instanceof MissileWeapon) {
			return changeWeapon( (Weapon)item );
		} else if (item instanceof Scroll) {
			return changeScroll( (Scroll)item );
		} else if (item instanceof Potion) {
			return changePotion( (Potion)item );
		} else if (item instanceof Ring) {
			return changeRing( (Ring)item );
		} else if (item instanceof Wand) {
			return changeWand( (Wand)item );
		} else if (item instanceof Plant.Seed) {
			return changeSeed((Plant.Seed) item);
		} else if (item instanceof Runestone) {
			return changeStone((Runestone) item);
		} else if (item instanceof Artifact) {
			Artifact a = changeArtifact( (Artifact)item );
			if (a == null){
				//if no artifacts are left, generate a random ring with shared ID/curse state
				//artifact and ring levels are not exactly equivalent, give the ring up to +2
				Item result = Generator.randomUsingDefaults(Generator.Category.RING);
				result.levelKnown = item.levelKnown;
				result.cursed = item.cursed;
				result.cursedKnown = item.cursedKnown;
				if (item.visiblyUpgraded() == 10){
					result.level(2);
				} else if (item.visiblyUpgraded() >= 5){
					result.level(1);
				} else {
					result.level(0);
				}
				return result;
			} else {
				return a;
			}
		} else if (item instanceof Trinket) {
			return changeTrinket( (Trinket)item );
		} else {
			return null;
		}
	}
	
	private static MagesStaff changeStaff( MagesStaff staff ){
		Class<?extends Wand> wandClass = staff.wandClass();
		
		if (wandClass == null){
			return null;
		} else {
			Wand n;
			do {
				n = (Wand) Generator.randomUsingDefaults(Generator.Category.WAND);
			} while (Challenges.isItemBlocked(n) || n.getClass() == wandClass);
			n.cursed = false;
			n.level(0);
			n.identify();
			staff.imbueWand(n, null);
		}
		
		return staff;
	}

	private static TippedDart changeTippedDart( TippedDart dart ){
		TippedDart n;
		do {
			n = TippedDart.randomTipped(1);
		} while (n.getClass() == dart.getClass());

		return n;
	}
	
	private static Weapon changeWeapon( Weapon w ) {
		Weapon n;
		Generator.Category c = weaponCategoryForTransmutation(w);
		
		do {
			n = (Weapon)Generator.randomUsingDefaults(c);
		} while (Challenges.isItemBlocked(n) || n.getClass() == w.getClass());

		n.level(0);
		n.quantity(w.quantity());
		if (w instanceof MissileWeapon && n instanceof MissileWeapon){
			((MissileWeapon) n).setID = ((MissileWeapon) w).setID;
		}
		int level = w.trueLevel();
		if (level > 0) {
			n.upgrade( level );
		} else if (level < 0) {
			n.degrade( -level );
		}
		
		// Applying the old upgrade level may refill a thrown set. A transformation cannot add items.
		n.quantity(Math.min(n.quantity(), w.quantity()));
		n.enchantment = w.enchantment;
		n.curseInfusionBonus = w.curseInfusionBonus;
		n.masteryPotionBonus = w.masteryPotionBonus;
		n.levelKnown = w.levelKnown;
		n.cursedKnown = w.cursedKnown;
		n.cursed = w.cursed;
		n.augment = w.augment;
		n.enchantHardened = w.enchantHardened;

		if (w instanceof MissileWeapon && w.isUpgradable() && !w.hasCrystalEnchantment()){
			//also extra missile weapon properties
			((MissileWeapon) n).damage(100 - ((MissileWeapon)w).durabilityLeft());
		}
		n.copyCrystalStateFrom(w);

		return n;
		
	}

	private static Generator.Category weaponCategoryForTransmutation(Weapon weapon) {
		if (weapon instanceof MeleeWeapon) {
			return Generator.weaponTransmutationCategory(false, ((MeleeWeapon) weapon).tier);
		}

		return Generator.weaponTransmutationCategory(true, ((MissileWeapon) weapon).tier);
	}
	
	private static Ring changeRing( Ring r ) {
		Ring n;
		do {
			n = (Ring)Generator.randomUsingDefaults( Generator.Category.RING );
		} while (Challenges.isItemBlocked(n) || n.getClass() == r.getClass());
		
		n.level(0);
		
		int level = r.level();
		if (level > 0) {
			n.upgrade( level );
		} else if (level < 0) {
			n.degrade( -level );
		}
		
		n.levelKnown = r.levelKnown;
		n.cursedKnown = r.cursedKnown;
		n.cursed = r.cursed;
		
		return n;
	}
	
	private static Artifact changeArtifact( Artifact a ) {
		Artifact n;
		do {
			n = Generator.randomArtifact();
		} while ( n != null && (Challenges.isItemBlocked(n) || n.getClass() == a.getClass()));
		
		if (n != null){

			if (a instanceof DriedRose){
				if (((DriedRose) a).ghostWeapon() != null){
					Dungeon.level.drop(((DriedRose) a).ghostWeapon(), hero.pos);
				}
				if (((DriedRose) a).ghostArmor() != null){
					Dungeon.level.drop(((DriedRose) a).ghostArmor(), hero.pos);
				}
			}

			n.cursedKnown = a.cursedKnown;
			n.cursed = a.cursed;
			n.levelKnown = a.levelKnown;
			n.transferUpgrade(a.visiblyUpgraded());
			return n;
		}
		
		return null;
	}

	private static Trinket changeTrinket( Trinket t ){
		Trinket n;
		do {
			n = (Trinket)Generator.random(Generator.Category.TRINKET);
		} while ( Challenges.isItemBlocked(n) || n.getClass() == t.getClass());

		n.level(t.trueLevel());
		n.levelKnown = t.levelKnown;
		n.cursedKnown = t.cursedKnown;
		n.cursed = t.cursed;

		return n;
	}
	
	private static Wand changeWand( Wand w ) {
		Wand n;
		do {
			n = (Wand)Generator.randomUsingDefaults( Generator.Category.WAND );
		} while ( Challenges.isItemBlocked(n) || n.getClass() == w.getClass());
		
		n.level( 0 );
		int level = w.trueLevel();
		n.upgrade( level );

		n.levelKnown = w.levelKnown;
		n.curChargeKnown = w.curChargeKnown;
		n.cursedKnown = w.cursedKnown;
		n.cursed = w.cursed;
		n.curseInfusionBonus = w.curseInfusionBonus;
		n.resinBonus = w.resinBonus;

		n.curCharges =  w.curCharges;
		n.updateLevel();
		
		return n;
	}
	
	private static Plant.Seed changeSeed( Plant.Seed s ) {
		Plant.Seed n;
		
		do {
			n = (Plant.Seed)Generator.randomUsingDefaults( Generator.Category.SEED );
		} while (n.getClass() == s.getClass());
		
		return n;
	}
	
	private static Runestone changeStone( Runestone r ) {
		Runestone n;
		
		do {
			n = (Runestone) Generator.randomUsingDefaults( Generator.Category.STONE );
		} while (n.getClass() == r.getClass());
		
		return n;
	}

	private static Scroll changeScroll( Scroll s ) {
		if (s instanceof ExoticScroll) {
			return Reflection.newInstance(ExoticScroll.exoToReg.get(s.getClass()));
		} else {
			return Reflection.newInstance(ExoticScroll.regToExo.get(s.getClass()));
		}
	}

	private static Potion changePotion( Potion p ) {
		if	(p instanceof ExoticPotion) {
			return Reflection.newInstance(ExoticPotion.exoToReg.get(p.getClass()));
		} else {
			return Reflection.newInstance(ExoticPotion.regToExo.get(p.getClass()));
		}
	}
	
	@Override
    public int value() {
        return Scroll.value(ScrollOfTransmutation.class, quantity, isKnown());
    }

	@Override
	public int energyVal() {
		return isKnown() ? 10 * quantity : super.energyVal();
	}
}
