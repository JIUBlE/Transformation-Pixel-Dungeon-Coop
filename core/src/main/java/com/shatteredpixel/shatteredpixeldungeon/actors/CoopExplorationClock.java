package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;

/**
 * Time equalization for a completed, authority-validated safe exploration pair.
 * The caller must establish an actual ordinary action from each active player
 * in the same safe epoch before invoking this method at an actor boundary,
 * and must stop on a new threat or time freeze. Combat must never call this method.
 * Existing unequal native phases may allow extra due actions before this barrier.
 */
public final class CoopExplorationClock {
    private CoopExplorationClock() {}

    public static boolean alignCompletedPair(Hero first, Hero second) {
        return alignWithoutRefund(first, second);
    }

    /** At the safe transition from combat to exploration, preserve both existing debts. */
    public static boolean alignOnDisengage(Hero first, Hero second) {
        return alignWithoutRefund(first, second);
    }

    private static boolean alignWithoutRefund(Hero first, Hero second) {
        if (first == null || second == null || first == second ||
                !first.isAlive() || !second.isAlive() || frozen(first) || frozen(second)) {
            return false;
        }
        float firstDebt = first.cooldown(), secondDebt = second.cooldown();
        if (!Float.isFinite(firstDebt) || !Float.isFinite(secondDebt)
                || firstDebt < 0 || secondDebt < 0
                || firstDebt == Float.MAX_VALUE || secondDebt == Float.MAX_VALUE) {
            return false;
        }
        // Only postpone the faster actor's next opportunity. Never refund debt,
        // synthesize a wait action, consume a haste/attack proc or move a buff clock.
        Actor.alignCoopDeadlines(first,second);
        return true;
    }

    private static boolean frozen(Hero hero) {
        return hero.buff(TimekeepersHourglass.timeFreeze.class) != null
                || hero.buff(Swiftthistle.TimeBubble.class) != null;
    }
}
