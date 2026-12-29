package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Mode;

/** Original-engine primitives only: not an end-to-end dungeon simulation. */
public final class CoopOriginalActorSmoke {
    private static void require(boolean condition, String what) {
        if (!condition) throw new AssertionError(what);
    }

    private static final class EnemyClock extends Actor {
        EnemyClock() { actPriority = MOB_PRIO; spendConstant(1f); }
        @Override protected boolean act() { spendConstant(1f); return true; }
    }

    public static void main(String[] args) {
        Actor.clear();
        Actor.resetNextID();
        Hero fast = new Hero();
        Hero slow = new Hero();
        require(fast != slow && fast.belongings != slow.belongings
                && fast.belongings.backpack != slow.belongings.backpack, "independent inventory");
        require(fast.belongings.backpack.owner == fast && slow.belongings.backpack.owner == slow, "inventory owners");
        Dungeon.hero = slow; // legacy pointer remains fixed throughout this fixture
        RingOfHaste haste = new RingOfHaste();
        haste.level(12);
        fast.belongings.ring = haste;
        haste.activate(fast);

        float fastSpeed = fast.speed(), slowSpeed = slow.speed();
        require(fastSpeed > 8f && slowSpeed == 1f, "real haste formula, isolated target");
        require(fast.peekAttackDelay() == slow.peekAttackDelay(), "move haste is not attack haste");
        require(Dungeon.hero == slow, "no hero pointer swapping");
        require(fast.id() != slow.id(), "independent actor IDs");

        CoopActorInputs inputs = new CoopActorInputs(fast, slow);
        inputs.changeMode(Mode.COMBAT);
        long epoch = inputs.epoch();
        require(inputs.submit(1, 1, epoch, Kind.WAIT, -1), "pre-queued short wait");
        require(inputs.takeForScheduledHero(fast) == null, "wait does not transfer to fast hero");
        require(inputs.takeForScheduledHero(slow).kind == Kind.WAIT, "one personal wait");
        require(inputs.takeForScheduledHero(slow) == null, "single wait consumed");
        require(!inputs.submit(1, 1, epoch, Kind.WAIT, -1), "replayed wait rejected");
        require(inputs.submit(1, 2, epoch, Kind.STANDBY_ON, -1), "slow player's sustained standby");
        require(inputs.takeForScheduledHero(fast) == null, "other player remains manual");
        require(inputs.takeForScheduledHero(slow).automatic && inputs.takeForScheduledHero(slow).automatic,
                "standby supplies waits independently");
        require(inputs.submit(0, 1, epoch, Kind.STANDBY_ON, -1), "independent second consent");
        require(inputs.takeForScheduledHero(fast).automatic, "no simultaneous press required");
        inputs.interruptPlayer(1);
        require(inputs.takeForScheduledHero(fast) == null && inputs.takeForScheduledHero(slow) == null,
                "hazard cancels both automatic plans");
        require(!inputs.submit(1, 3, epoch, Kind.STANDBY_ON, -1), "in-flight stale input rejected");

        // Drive original actor time directly, without act()'s UI/level callbacks.
        // This validates the scheduler and original equipment-derived costs, not map movement.
        fast.spend(1f / fastSpeed);
        slow.spend(1f / slowSpeed);
        EnemyClock enemy = new EnemyClock();
        Actor.add(fast);
        Actor.add(slow);
        Actor.add(enemy);
        int moves = 1;
        int events = 0;
        while (Actor.earliestScheduledActor() != slow && Actor.earliestScheduledActor() != enemy) {
            Actor next = Actor.earliestScheduledActor();
            require(next != null && ++events < 30, "finite scheduled events");
            if (next == fast) {
                fast.spend(1f / fast.speed());
                moves++;
            } else {
                // Ring buffs are real actors too and must not be bypassed.
                require(next instanceof RingOfHaste.Haste, "unexpected actor");
                next.act();
            }
        }
        require(moves >= 8, "high haste gives multiple original-timed moves: " + moves);
        require(Actor.earliestScheduledActor() == slow, "slow hero's scheduled opportunity not skipped");
        slow.spendConstant(1f);
        require(Actor.earliestScheduledActor() == enemy, "enemy event not skipped");
        enemy.act();

        // An equipment-derived movement cost is never spent by a short wait.
        float before = fast.cooldown();
        fast.spendConstant(1f);
        require(Math.abs((fast.cooldown() - before) - 1f) < 0.001f, "wait uses a standard time unit");
        require(Dungeon.hero == slow, "original pointer never swapped");

        inputs.changeMode(Mode.EXPLORATION);
        // Isolated completed safe pair: both spend their actual movement cost,
        // then only the faster hero's next opportunity is postponed.
        fast.timeToNow();
        slow.timeToNow();
        fast.spend(1f / fast.speed());
        slow.spend(1f / slow.speed());
        long fastActions = fast.actionSpendCount(), slowActions = slow.actionSpendCount();
        require(CoopExplorationClock.alignCompletedPair(fast, slow), "safe exploration pair");
        require(fast.cooldown() == slow.cooldown() && slow.cooldown() == 1f,
                "exploration aligns to the slower original action clock");
        require(fast.actionSpendCount() == fastActions && slow.actionSpendCount() == slowActions,
                "alignment invents no extra wait or action");

        // Native refunds can leave an already scheduled fractional deadline
        // in the narrow near-integer window. The cooperative barrier must copy
        // this exact deadline, not round it down via Actor.postpone.
        fast.timeToNow();
        slow.timeToNow();
        fast.spendConstant(.25f);
        slow.spendConstant(1.1255f);
        slow.refundScheduledTime(.125f);
        float later = slow.cooldown();
        require(later > 1f && later < 1.001f, "fractional refund fixture");
        fastActions = fast.actionSpendCount();
        slowActions = slow.actionSpendCount();
        require(CoopExplorationClock.alignCompletedPair(fast, slow), "safe fractional pair");
        require(Float.floatToIntBits(fast.cooldown()) == Float.floatToIntBits(later)
                        && Float.floatToIntBits(slow.cooldown()) == Float.floatToIntBits(later),
                "safe pair must copy exact later native deadline without integer rounding");
        require(fast.actionSpendCount() == fastActions && slow.actionSpendCount() == slowActions,
                "exact fractional alignment invents no action");
        require(inputs.submit(0, 2, inputs.epoch(), Kind.FOLLOW, -1), "explicit exploration follow");
        require(inputs.takeForScheduledHero(fast).kind == Kind.FOLLOW, "follow belongs to consenting player");
        inputs.setConnected(1, false);
        require(inputs.paused() && inputs.takeForScheduledHero(fast) == null, "disconnect stops authority inputs");
        inputs.setConnected(1, true);
        require(!inputs.paused() && inputs.takeForScheduledHero(fast) == null, "reconnect does not restore old automation");
        inputs.setDowned(1, true);
        require(!inputs.submit(1, 4, inputs.epoch(), Kind.WAIT, -1), "downed hero cannot give action");
        inputs.setDowned(1, false);
        require(inputs.submit(1, 4, inputs.epoch(), Kind.WAIT, -1), "revived hero can submit new action");

        System.out.println("PASS: two real Heroes, independent inventory, +12 haste speed "
                + fastSpeed + ", " + moves + " moves before slow hero/enemy, independent wait consent, safe exploration clock alignment");
        Actor.clear();
        Dungeon.hero = null;
    }
}
