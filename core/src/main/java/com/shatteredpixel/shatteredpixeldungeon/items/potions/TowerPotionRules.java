package com.shatteredpixel.shatteredpixeldungeon.items.potions;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

import java.util.ArrayList;

public final class TowerPotionRules {

	public static final int HEALING_LIMIT = 13;

	private TowerPotionRules() {
	}

	public static int countHealing(Bag bag) {
		int count = 0;
		for (Item item : bag) {
			if (item.getClass() == PotionOfHealing.class) {
				count += item.quantity();
			}
		}
		return count;
	}

	public static int remainingCapacity(Bag bag) {
		return Math.max(0, HEALING_LIMIT - countHealing(bag));
	}

	private static boolean active() {
		return Dungeon.branch == TowerLevel.BRANCH && Dungeon.depth >= 1;
	}

	private static boolean isHeroStorage(Bag container, Bag backpack) {
		return backpack != null && (container == backpack || backpack.contains(container));
	}

	public static int bagPickupExcess(Hero hero, Bag incoming) {
		if (!active() || hero == null || hero.belongings == null) return 0;
		Bag backpack = hero.belongings.backpack;
		if (backpack == null || isHeroStorage(incoming, backpack)) return 0;
		int incomingCount = countHealing(incoming);
		return incomingCount > 0 ? Math.max(0, countHealing(backpack) + incomingCount - HEALING_LIMIT) : 0;
	}

	/** Resolve the actual containing backpack, not the process-global main hero.
	 * Both the root bag and any physically nested storage are covered. */
	private static Hero storageHero(Bag container) {
		if (container == null) return null;
		CoopParty party = CoopParty.active();
		if (party != null) {
			for (Hero hero : party.heroes()) {
				if (hero.belongings != null && isHeroStorage(container, hero.belongings.backpack)) return hero;
			}
			return null;
		}
		// Keep the single-player collection/loading path unchanged.
		Hero hero = Dungeon.hero;
		return hero != null && hero.belongings != null && isHeroStorage(container, hero.belongings.backpack) ? hero : null;
	}

	public static boolean canCollectBag(Bag incoming, Bag container) {
		if (!active() || container == null || container.isLoading()) return true;
		Hero hero = storageHero(container);
		return hero == null || bagPickupExcess(hero, incoming) == 0;
	}

	public static boolean canCollect(Item item, Bag container) {
		if (item == null || container == null || item.getClass() != PotionOfHealing.class
				|| !active() || container.isLoading()) return true;
		Hero hero = storageHero(container);
		if (hero == null) return true;
		Bag backpack = hero.belongings.backpack;
		if (backpack.contains(item)) return true;
		return item.quantity() <= remainingCapacity(backpack);
	}

	public static int pickupAmount(Item item, Bag container) {
		if (item == null) return 0;
		if (canCollect(item, container)) return item.quantity();
		Hero hero = storageHero(container);
		return hero == null ? 0 : Math.min(item.quantity(), remainingCapacity(hero.belongings.backpack));
	}

	/** Enforce the original limit on each active seat after physical floor arrival.
	 * Excess remains real shared ground stock, not a silently deleted counter. */
	public static void onCoopArrival(CoopParty party) {
		if (!active() || CoopParty.active() != party || !(Dungeon.level instanceof TowerLevel)) return;
		for (Hero hero : party.heroes()) {
			if (!party.incapacitated(hero)) moveExcessToGround(hero);
		}
		validateCoopCustody(party);
	}

	/** A current Tower checkpoint may not silently truncate or recreate excess. */
	public static void validateCoopCustody(CoopParty party) {
		if (!active() || !(Dungeon.level instanceof TowerLevel)) return;
		for (Hero hero : party.heroes()) {
			if (!party.incapacitated(hero) && countHealing(hero.belongings.backpack) > HEALING_LIMIT)
				throw new IllegalStateException("Tower healing custody exceeds native per-hero limit");
		}
	}

	public static int moveExcessToGround(Hero hero) {
		return moveExcessToGround(hero, null);
	}

	public static int moveExcessToGround(Hero hero, Bag preferred) {
		if (hero == null || hero.belongings == null || hero.belongings.backpack == null
				|| Dungeon.level == null || !active()) {
			return 0;
		}
		Bag backpack = hero.belongings.backpack;
		int extra = Math.max(0, countHealing(backpack) - HEALING_LIMIT);
		ArrayList<Item> excess = new ArrayList<>();
		QuickSlot slots = CoopParty.active() == null ? Dungeon.quickslot : hero.quickSlots();
		int moved = preferred != null && backpack.contains(preferred) ? takeExcess(preferred, extra, excess, slots) : 0;
		moved += takeExcess(backpack, extra - moved, excess, slots);
		for (Item item : excess) Dungeon.level.drop(item, hero.pos);
		if (moved > 0) GLog.w(Messages.get(TowerPotionRules.class, "excess", moved));
		return moved;
	}

	static int takeExcess(Bag bag, int extra, ArrayList<Item> dropped, QuickSlot slots) {
		int moved = 0;
		for (Item item : new ArrayList<>(bag.items)) {
			if (moved >= extra) break;
			if (item instanceof Bag) {
				moved += takeExcess((Bag) item, extra - moved, dropped, slots);
			} else if (item.getClass() == PotionOfHealing.class) {
				int quantity = Math.min(item.quantity(), extra - moved);
				Item excess;
				if (quantity == item.quantity()) {
					bag.items.remove(item);
					if (slots != null) slots.clearItem(item);
					excess = item;
				} else {
					excess = item.split(quantity);
					if (excess == null) continue;
				}
				dropped.add(excess);
				moved += quantity;
			}
		}
		if (moved > 0) Item.updateQuickslot();
		return moved;
	}
}
