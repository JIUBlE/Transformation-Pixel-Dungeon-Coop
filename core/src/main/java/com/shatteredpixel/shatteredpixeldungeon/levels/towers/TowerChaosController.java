package com.shatteredpixel.shatteredpixeldungeon.levels.towers;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Revelation;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.PrecognitiveEye;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.LinkedHashSet;

/** Floor-owned clock. Its scheduled half-turn is saved along with the countdown. */
public class TowerChaosController extends Actor {
    public enum Event { TALENT, SPAWNING, FURY, FORESIGHT }
    private Event event;
    private boolean resolving, optimized, spawnBoost, coopClock;
    private float remaining = 50, energy, scheduledStep;
    private int lastBroadcast = 50;

    { actPriority = BUFF_PRIO - 1; }

    public static TowerChaosController active() {
        CoopParty party = CoopParty.active();
        if (Dungeon.hero == null || (party == null ? !Dungeon.hero.isAlive() : party.failed())
                || !(Dungeon.level instanceof TowerLevel)
                || Dungeon.level instanceof TowerBossLevel
                || Dungeon.level.feeling != Level.Feeling.CHAOS) return null;
        return ((TowerLevel) Dungeon.level).chaosController();
    }

    public boolean acceleratedSpawning() { return spawnBoost; }
    public Event event() { return event; }
    public float energy() { return energy; }
    public boolean optimized() { return optimized; }
    public boolean resolving() { return resolving; }
    public float remaining() {
        return Math.max(0, remaining - (Actor.all().contains(this)
                ? Math.max(0, scheduledStep - cooldown()) : 0));
    }

    /** Before the common retained-floor scheduler normalizes Actor times. */
    void pauseForCoopDeparture() {
        if (!Actor.all().contains(this)) return;
        float left = remaining();
        scheduledStep = Math.min(scheduledStep, Math.max(0, cooldown()));
        remaining = left;
        coopClock = true;
    }

    void validateCoopRestore() {
        if (event == null || !Float.isFinite(remaining) || remaining < 0 || remaining > 50
                || !Float.isFinite(energy) || energy < 0
                || !Float.isFinite(scheduledStep) || scheduledStep < 0
                || scheduledStep > (resolving ? 1f : .5f)
                || resolving && (remaining != 0f || energy != 0f)
                || !resolving && optimized != (energy >= 25f)) {
            throw new IllegalArgumentException("Invalid retained native chaos clock");
        }
    }

    void start() {
        if (event == null) {
            beginCycle();
            schedule();
        }
    }

    private void beginCycle() {
        event = Random.element(Event.values());
        remaining = 50;
        energy = 0;
        optimized = resolving = false;
        lastBroadcast = 50;
        scheduledStep = 0;
        ChaosMagicEnergy.syncForCurrentFloor();
        announce("warning");
    }

    @Override
    protected boolean act() {
        if (active() != this) {
            Actor.remove(this);
            return true;
        }
        if (CoopParty.active() != null) coopClock = true;
        if (event == null || resolving) {
            beginCycle();
        } else {
            remaining = Math.max(0, remaining - scheduledStep);
            if (remaining <= 0) {
                // Mark resolved before applying effects: saving cannot replay this reward.
                resolving = true;
                energy = 0;
                ChaosMagicEnergy.syncForCurrentFloor();
                applyEvent();
                scheduledStep = 1;
                spend(1);
                return true;
            }
            broadcast();
        }
        schedule();
        return true;
    }

    private void schedule() {
        scheduledStep = Math.min(0.5f, remaining);
        spend(scheduledStep);
    }

    /** Explicit authenticated physical cast; the floor has one energy pool. */
    public void onCoopWandCast(Hero owner, int effectiveLevel, float chargesSpent) {
        CoopParty party = CoopParty.active();
        if (party == null || owner == null || !party.contains(owner) || party.incapacitated(owner)
                || !owner.isAlive() || !Actor.isCurrentActor(owner) || active() != this) return;
        onWandCast(effectiveLevel, chargesSpent);
    }

    public void onWandCast(int effectiveLevel, float chargesSpent) {
        if (active() != this || resolving || event == null || effectiveLevel < 0
                || !(chargesSpent > 0) || Float.isInfinite(chargesSpent)) return;
        float oldExtra = Math.max(0, energy - 25);
        energy = Math.min(Float.MAX_VALUE,
                energy + effectiveLevel + 1f + chargesSpent);
        ChaosMagicEnergy.syncForCurrentFloor();
        float advance = 0.5f * (Math.max(0, energy - 25) - oldExtra);
        boolean replaced = !optimized && energy >= 25;
        optimized |= replaced;
        if (advance > 0) {
            remaining = Math.max(0, remaining() - advance);
            timeToNow();
            scheduledStep = 0;
            schedule();
        }
        if (replaced) {
            announce("replaced");
            lastBroadcast = Math.min(lastBroadcast, (int) Math.ceil(remaining()));
        } else if (advance > 0) broadcast();
    }

    private String eventText() {
        return Messages.get(this, (optimized ? "reward_" : "event_")
                + event.name().toLowerCase(java.util.Locale.ROOT));
    }

    /** Original globally announced forecast, exposed read-only in the
     * recipient's native status details instead of a server-only GLog. */
    public String coopForecastText() {
        if (event == null) return "";
        return resolving ? Messages.get(this, "resolved", eventText())
                : Messages.get(this, "countdown", eventText(), Messages.decimalFormat("#.##", remaining()));
    }

    private void announce(String key) {
        String text = Messages.get(this, key, eventText(),
                Messages.decimalFormat("#.##", remaining()));
        if (optimized) GLog.p(text); else GLog.w(text);
    }

    private void broadcast() {
        int threshold = -1;
        for (int value : new int[]{40, 30, 20, 10, 5, 4, 3, 2, 1}) {
            if (remaining <= value && lastBroadcast > value) threshold = value;
        }
        if (threshold == -1) return;
        lastBroadcast = threshold;
        String text = Messages.get(this, "countdown", eventText(),
                Messages.decimalFormat("#.##", remaining));
        if (optimized) GLog.p(text);
        else if (remaining <= 5) GLog.n(text);
        else GLog.w(text);
    }

    private void applyEvent() {
        Hero hero = Dungeon.hero;
        CoopParty party = CoopParty.active();
        ArrayList<Hero> members = new ArrayList<>();
        if (party == null) members.add(hero);
        else for (Hero member : party.heroes())
            if (member.isAlive() && !party.incapacitated(member)) members.add(member);
        TowerLevel level = (TowerLevel) Dungeon.level;
        ArrayList<Mob> mobs = new ArrayList<>(level.mobs);
        boolean oldBoost = spawnBoost;
        if (optimized && event == Event.SPAWNING) spawnBoost = false;
        if (optimized) {
            switch (event) {
                case TALENT:
                    for (Hero member : members) Buff.prolong(member, Revelation.RevelationBuff.class, 100f)
                            .setDisplayDuration(100f);
                    break;
                case SPAWNING:
                    for (Mob mob : mobs) if (mob.isAlive())
                        Buff.prolong(mob, Drowsy.class, Drowsy.DURATION);
                    break;
                case FURY:
                    for (Hero member : members) {
                        Buff.prolong(member, Invulnerability.class, 10f);
                        Buff.prolong(member, Recharging.class, 30f);
                    }
                    break;
                case FORESIGHT:
                    for (Hero member : members) {
                        Buff.affect(member, GreaterHaste.class).set(10);
                        Buff.affect(member, ChaosShield.class).setShield(50);
                    }
                    break;
            }
        } else {
            switch (event) {
                case TALENT:
                    for (Hero member : members) Buff.prolong(member, ChaosNegativeTalent.class, 200f).choose();
                    break;
                case SPAWNING:
                    spawnBoost = true;
                    break;
                case FURY:
                    LinkedHashSet<Char> creatures = new LinkedHashSet<>(Actor.chars());
                    creatures.addAll(mobs);
                    creatures.add(hero);
                    for (Char creature : creatures) if (creature.isAlive())
                        Buff.prolong(creature, ChaosMagicFury.class, 50f);
                    for (Mob mob : mobs) if (mob.isAlive()) Buff.prolong(mob, Amok.class, 5f);
                    break;
                case FORESIGHT:
                    for (Mob mob : mobs) if (mob.isAlive()) {
                        Buff.affect(mob, PrecognitiveEye.MomentaryForesight.class).set(5);
                        Buff.prolong(mob, Haste.class, 20f);
                        if (mob.alignment != Char.Alignment.ALLY
                                && mob.alignment != Char.Alignment.NEUTRAL) {
                            // The event intentionally alerts every hostile,
                            // even beyond ordinary FOV. In a party, retain
                            // that original forced alert with the nearest
                            // living eligible seat, not a dead primary.
                            Hero target = null;
                            for (Hero member : members) if (target == null
                                    || level.distance(mob.pos, member.pos) < level.distance(mob.pos, target.pos)) target = member;
                            if (target != null) {
                                mob.aggro(target);
                                mob.beckon(target.pos);
                            }
                        }
                    }
                    break;
            }
        }
        if (oldBoost != spawnBoost) level.resetChaosRespawner();
        announce("resolved");
    }

    @Override public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        boolean activeClock = Actor.all().contains(this);
        // Other floors load at local time zero. Save the remaining wait, not
        // the current floor's absolute actor time or an already elapsed fraction.
        boolean cooperative = coopClock || CoopParty.active() != null;
        if (activeClock && !cooperative) bundle.put("time", Math.max(0, cooldown()));
        bundle.put("coop_clock", cooperative);
        bundle.put("version", 1);
        if (event != null) bundle.put("event", event.name());
        bundle.put("resolving", resolving);
        bundle.put("remaining", remaining());
        bundle.put("energy", energy);
        bundle.put("optimized", optimized);
        bundle.put("spawn_boost", spawnBoost);
        bundle.put("scheduled_step", activeClock
                ? Math.min(scheduledStep, Math.max(0, cooldown())) : scheduledStep);
        bundle.put("last_broadcast", lastBroadcast);
    }

    @Override public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        try { event = Event.valueOf(bundle.getString("event")); }
        catch (IllegalArgumentException e) { event = null; }
        resolving = bundle.getBoolean("resolving");
        coopClock = bundle.getBoolean("coop_clock");
        remaining = bundle.contains("remaining") ? bundle.getFloat("remaining") : 50;
        energy = Math.max(0, bundle.getFloat("energy"));
        optimized = bundle.getBoolean("optimized");
        spawnBoost = bundle.getBoolean("spawn_boost");
        scheduledStep = bundle.getFloat("scheduled_step");
        lastBroadcast = bundle.contains("last_broadcast") ? bundle.getInt("last_broadcast") : 50;
    }
}
