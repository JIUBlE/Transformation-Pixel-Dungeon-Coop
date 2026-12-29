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

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.BronzeWatch;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Bundle;
import java.util.ArrayList;
import java.util.List;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

public class SoulMark extends FlavourBuff {

	public static final float DURATION	= 10f;
	private static final float[] CHANCE_BONUS = {0f, 0.08f, 0.17f, 0.25f};
	private static final float[] DURATION_BONUS = {0f, 5f, 8f, 10f};
	private static final float[] DAMAGE_MULTIPLIER = {1f, 0.9f, 0.85f, 0.8f};

	public static float markChance(int wandLevel, int chargesUsed, int points) {
		float baseChance = 1.07f - (float) Math.pow(0.92f, wandLevel * chargesUsed + 1);
		return Math.min(1f, baseChance + CHANCE_BONUS[Math.max(0, Math.min(3, points))]);
	}

	public static float markDuration(int wandLevel, int points) {
		return DURATION + wandLevel + DURATION_BONUS[Math.max(0, Math.min(3, points))];
	}

	public static int healingAmount(int restoration, boolean heroAttack, int points) {
		int healing = (int) Math.ceil(restoration * 0.4f);
		return healing + (heroAttack ? Math.max(0, Math.min(3, points)) : 0);
	}

	public static boolean blocksRangedAttack(boolean marked, boolean boss,
			boolean targetsHero, int points) {
		return marked && !boss && targetsHero && points > 0;
	}

	public static int reducePhysicalDamage(int damage, boolean marked, boolean boss, int points) {
		if (!marked || boss || points <= 0) return damage;
		return Math.round(damage * DAMAGE_MULTIPLIER[Math.min(3, points)]);
	}

	// Native actor time already persists each FlavourBuff's independent expiry.
	// Store only the stable caster actor identity, never a temporary active seat.
	private int casterId;
	private static final String CASTER_ID = "coop_caster_id";

	public static SoulMark forHero(Char target, Hero hero) {
		if (target == null || hero == null) return null;
		CoopParty party = CoopParty.active();
		if (party == null) return target.buff(SoulMark.class);
		if (!party.contains(hero)) return null;
		for (SoulMark mark : target.buffs(SoulMark.class)) {
			if (mark.casterId != 0 && mark.casterId == hero.id()) return mark;
		}
		return null;
	}

	/** Only the same caster refreshes a mark; the other native buff keeps its deadline. */
	public static boolean markForCoop(Char target, Hero owner, float duration) {
		CoopParty party = CoopParty.active();
		if (party == null || !party.contains(owner) || party.incapacitated(owner)
				|| target == null || !target.isAlive() || target.alignment != Char.Alignment.ENEMY
				|| party.contains(target) || target.isImmune(SoulMark.class)
				|| !Float.isFinite(duration) || duration <= 0) return false;
		SoulMark mark = forHero(target, owner);
		if (mark == null) {
			mark = new SoulMark();
			mark.casterId = owner.id();
			if (!mark.attachTo(target)) return false;
		}
		mark.postpone(BronzeWatch.adjustDuration(target, duration) * target.resist(SoulMark.class));
		return true;
	}

	/** Stable seat order, with no benefit for unowned, downed, or LOST casters. */
	public static List<Hero> activeOwners(Char target) {
		ArrayList<Hero> owners = new ArrayList<>(2);
		CoopParty party = CoopParty.active();
		if (party != null) for (Hero member : party.heroes()) {
			if (member.isAlive() && !party.incapacitated(member) && forHero(target, member) != null)
				owners.add(member);
		}
		return owners;
	}

	/** Native restoration is evaluated once for each actual living caster.
	 * A partner's physical hit benefits a caster only via their own Soul Siphon. */
	public static void restoreFromHit(Char target, Char attacker, int damage) {
		int available = Math.min(damage, target.HP + target.shielding());
		if (available <= 0) return;
		for (Hero owner : activeOwners(target)) {
			boolean ownHit = attacker == owner;
			int restoration = ownHit ? available : Math.round(available * 0.4f * owner.pointsInTalent(Talent.SOUL_SIPHON) / 3f);
			if (restoration <= 0) continue;
			Buff.affect(owner,Hunger.class).affectHunger(restoration * owner.pointsInTalent(Talent.SOUL_EATER) / 3f);
			if (owner.HP < owner.HT) owner.heal(healingAmount(restoration, ownHit, owner.pointsInTalent(Talent.FINE_TASTING)));
		}
	}

	@Override public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (casterId != 0) bundle.put(CASTER_ID, casterId);
	}
	@Override public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		casterId = bundle.contains(CASTER_ID) ? bundle.getInt(CASTER_ID) : 0;
	}

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	@Override
	public int icon() {
		return BuffIndicator.INVERT_MARK;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.5f, 0.2f, 1f);
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, (DURATION - visualcooldown()) / DURATION);
	}

	@Override
	public void fx(boolean on) {
		if (on) target.sprite.add(CharSprite.State.MARKED);
		else if (target.buffs(SoulMark.class).isEmpty()) target.sprite.remove(CharSprite.State.MARKED);
	}
}
