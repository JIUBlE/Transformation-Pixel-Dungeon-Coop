package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Random;

public class ChaosMagicFury extends FlavourBuff {
    { type = buffType.NEGATIVE; }
    private boolean pending;
    // Native solo animation scheduling is unchanged. Cooperative events are
    // concrete owner-bound actors rather than anonymous closures which cannot
    // survive a checkpoint taken between the hit and the deferred effect.
    private Deferred deferred;
    private static Deferred resolvingDeferred;
    public static final class Deferred extends Actor {
        private int ownerId, furyId, depth, branch, targetCell;
        private transient ChaosMagicFury fury;
        private transient Level level;
        { actPriority = VFX_PRIO; }

        public Deferred() { }
        private Deferred(ChaosMagicFury fury, int targetCell) {
            this.fury = fury;
            this.level = Dungeon.level;
            this.ownerId = fury.target.id();
            this.furyId = fury.id();
            this.depth = Dungeon.depth;
            this.branch = Dungeon.branch;
            this.targetCell = targetCell;
        }

        private void bind(ChaosMagicFury parent) {
            if (parent.target == null || parent.target.id() != ownerId || parent.id() != furyId
                    || Dungeon.level == null || depth != Dungeon.depth || branch != Dungeon.branch
                    || targetCell < 0 || targetCell >= Dungeon.level.length()
                    || level != null && level != Dungeon.level)
                throw new IllegalArgumentException("Invalid retained chaos fury event");
            fury = parent;
            level = Dungeon.level;
        }

        @Override protected boolean act() {
            // Keep the *real* VFX actor current through synchronous delivery,
            // never impersonate the earlier physical caster.
            Actor.removeButKeepCurrent(this);
            ChaosMagicFury parent = fury;
            if (parent == null || parent.deferred != this) return true;
            parent.deferred = null;
            Char caster = parent.target;
            CoopParty party = CoopParty.active();
            if (party == null || party.failed() || Dungeon.level != level
                    || caster == null || !caster.isAlive() || party.incapacitated(caster)
                    || Actor.findById(ownerId) != caster || caster.buff(ChaosMagicFury.class) != parent)
                return true;
            if (resolvingDeferred != null) throw new IllegalStateException("Nested native Fury event");
            resolvingDeferred = this;
            try { resolve(caster, targetCell); }
            finally { resolvingDeferred = null; }
            return true;
        }

        @Override public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put("owner", ownerId); bundle.put("fury", furyId);
            bundle.put("depth", depth); bundle.put("branch", branch); bundle.put("target", targetCell);
        }

        @Override public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            ownerId = bundle.getInt("owner"); furyId = bundle.getInt("fury");
            depth = bundle.getInt("depth"); branch = bundle.getInt("branch"); targetCell = bundle.getInt("target");
            if (ownerId <= 0 || furyId <= 0 || depth < 0 || targetCell < 0)
                throw new IllegalArgumentException("Invalid saved chaos fury event");
        }
    }

    @Override protected void onAdd() {
        super.onAdd();
        if (deferred != null) {
            deferred.bind(this);
            Actor.add(deferred);
        }
    }

    private void cancelDeferred() {
        if (deferred != null) {
            Actor.remove(deferred);
            deferred = null;
        }
    }

    @Override protected void onRemove() {
        cancelDeferred();
        super.onRemove();
    }

    @Override public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        if (deferred != null) bundle.put("deferred", deferred);
    }

    @Override public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        if (bundle.contains("deferred")) {
            deferred = (Deferred) bundle.get("deferred");
            if (deferred == null) throw new IllegalArgumentException("Missing saved chaos fury event");
        }
    }

    /** Native anonymous events were discarded with the old floor. Do not
     * carry a target cell into a newly generated map or replay it on return. */
    public static void cancelForCoopFloorDeparture() {
        if (CoopParty.active() == null) return;
        for (Char caster : Actor.chars()) {
            ChaosMagicFury parent = caster.buff(ChaosMagicFury.class);
            if (parent != null) parent.cancelDeferred();
        }
    }

    /** Native deferred effect authority: the scheduled event is current, the
     * actual recorded caster is still registered, and the original 50% roll
     * has reached delivery. Not a player command or a transferable lease. */
    public static boolean resolvingFor(Char caster) {
        Deferred d = resolvingDeferred;
        CoopParty party = CoopParty.active();
        return applyingCurse && d != null && Actor.isCurrentActor(d) && party != null
                && caster != null && caster.isAlive() && !party.incapacitated(caster)
                && d.fury != null && d.fury.target == caster
                && d.ownerId == caster.id() && Actor.findById(d.ownerId) == caster
                && Dungeon.level == d.level;
    }

    private static void resolve(Char caster, int targetCell) {
        if (Random.Int(2) == 0) {
            applyingCurse = true;
            try { CursedWand.additionalChaosEffect(caster, targetCell); }
            finally { applyingCurse = false; }
        }
    }
    private static boolean applyingCurse;

    public static void onCompletedAttack(Char attacker, Char defender) {
        if (defender != null) onCompletedCast(attacker, defender.pos);
    }

    public static void onCompletedCast(Char caster, int targetCell) {
        if (applyingCurse || caster == null || !caster.isAlive()
                || Dungeon.hero == null || Dungeon.level == null) return;
        ChaosMagicFury fury = caster.buff(ChaosMagicFury.class);
        if (fury == null || fury.pending || fury.deferred != null || targetCell < 0
                || targetCell >= Dungeon.level.length()) return;
        CoopParty party = CoopParty.active();
        if (party != null) {
            if (party.failed() || party.incapacitated(caster) || Actor.findById(caster.id()) != caster)
                return;
            fury.deferred = new Deferred(fury, targetCell);
            Actor.add(fury.deferred);
            return;
        }
        fury.pending = true;
        Level level = Dungeon.level;
        // Coalesce all hits in this action, then resolve before the next actor.
        // No animation callback and no additional next()/spend() are involved.
        Actor.add(new Actor() {
            { actPriority = VFX_PRIO; }
            @Override protected boolean act() {
                Actor.remove(this);
                fury.pending = false;
                if (Dungeon.level != level || Dungeon.hero == null
                        || !Dungeon.hero.isAlive() || !caster.isAlive()
                        || caster.buff(ChaosMagicFury.class) != fury) return true;
                resolve(caster, targetCell);
                return true;
            }
        });
    }

    @Override public int icon() { return BuffIndicator.VERTIGO; }
    @Override public void tintIcon(Image icon) { icon.hardlight(0.706f, 0.498f, 0.996f); }
    @Override public float iconFadePercent() {
        return Math.max(0, (50 - visualcooldown()) / 50);
    }
}
