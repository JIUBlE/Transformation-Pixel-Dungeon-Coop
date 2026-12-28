package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste;
import com.watabou.utils.PathFinder;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Mode;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopViewReplica;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWorldJournal.Frame;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWorldJournal.EventType;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

public final class CoopRecoverySyncSmoke {
    private static void require(boolean condition, String what) {
        if (!condition) throw new AssertionError(what);
    }
    private static boolean hasFood(Frame frame) {
        for (CoopWorldJournal.InventoryItem item : frame.inventory)
            if ("Food".equals(item.knownType)) return true;
        return false;
    }
    private static void sameWorld(Frame a, Frame b) {
        require(a.revision == b.revision && a.time == b.time && a.mode == b.mode, "same event time and revision");
        for (int slot = 0; slot < 2; slot++) {
            CoopWorldJournal.Entity x = a.player(slot), y = b.player(slot);
            require(x.id == y.id && x.hp == y.hp && x.cell == y.cell && x.nextTime == y.nextTime
                    && x.recoveryActionId == y.recoveryActionId && x.recoveryEnd == y.recoveryEnd, "same shared character state");
        }
        require(java.util.Arrays.equals(a.terrain(), b.terrain()), "same explored map");
        require(java.util.Arrays.equals(a.teamFov(), b.teamFov()), "same team visibility");
    }
    public static void main(String[] args) throws Exception {
        int eaterSlot = args.length == 0 ? 0 : Integer.parseInt(args[0]);
        int otherSlot = 1 - eaterSlot;
        boolean haste = args.length > 1 && "haste".equals(args[1]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),
                Files.createTempDirectory("tpd-coop-sync-"), "0.3.2fix1", 1006);
        try (CoopGeneratedRun run = CoopGeneratedRun.start(123456789L, HeroClass.WARRIOR, HeroClass.MAGE)) {
            Hero eater = run.party.heroes()[eaterSlot], other = run.party.heroes()[otherSlot];
            int firstCell = other.pos, secondCell = -1;
            if (haste) {
                RingOfHaste ring = new RingOfHaste();
                ring.level(12);
                other.belongings.ring = ring;
                ring.activate(other);
                for (int delta : PathFinder.NEIGHBOURS8) {
                    int c = firstCell + delta;
                    if (run.floor.insideMap(c) && run.floor.passable[c] && !run.floor.pit[c]
                            && run.floor.traps.get(c) == null && Actor.findChar(c) == null
                            && run.floor.getTransition(c) == null) {
                        secondCell = c;
                        break;
                    }
                }
                require(secondCell >= 0, "two safe walkable cells for haste test");
            }
            CoopFloorDriver driver = run.driver;
            CoopWorldJournal journal = driver.journal();
            require(run.party.inputs().mode() == Mode.EXPLORATION, "safe generated entrance");
            eater.buff(Hunger.class).affectHunger(-120f);
            other.buff(Hunger.class).affectHunger(-120f);
            int priorFoodEaten = Statistics.foodEaten;
            CoopViewReplica[] clients = {new CoopViewReplica(0), new CoopViewReplica(1)};
            for (int i = 0; i < 2; i++) clients[i].reset(journal.snapshot(i));
            sameWorld(clients[0].frame(), clients[1].frame());

            long[] sequences = {0,0};
            // If the companion is eating, resolve the primary's earlier equal-time opportunity first.
            int otherEvents = 0;
            while (driver.due() != eater) {
                require(++otherEvents < 12, "bounded prelude");
                if (driver.due() == other) require(run.party.inputs().submit(otherSlot, ++sequences[otherSlot],
                        run.party.inputs().epoch(), Kind.WAIT, -1), "other prelude wait");
                require(driver.advanceOne() == CoopFloorDriver.Result.ADVANCED, "prelude");
            }
            float start = Actor.absoluteTime() + eater.cooldown();
            long before = journal.snapshot(eaterSlot).revision;
            long epoch = run.party.inputs().epoch();
            require(run.party.inputs().submit(eaterSlot, ++sequences[eaterSlot], epoch, Kind.EAT_RATION, -1), "submit ration");
            require(!run.party.inputs().submit(eaterSlot, sequences[eaterSlot], epoch, Kind.EAT_RATION, -1), "duplicate input ignored");
            require(driver.advanceOne() == CoopFloorDriver.Result.ADVANCED, "native eating");
            Frame eating = journal.snapshot(eaterSlot), partner = journal.snapshot(otherSlot);
            sameWorld(eating, partner);
            require(eating.revision == before + 1 && eating.event.kind == Kind.EAT_RATION, "native ration event exactly once");
            long actionId = eating.event.actionId;
            require(eating.player(eaterSlot).recoveryActionId == actionId
                    && Math.abs(eating.player(eaterSlot).recoveryEnd - start - Food.TIME_TO_EAT) < .001, "real three-unit recovery");
            require(eater.belongings.getItem(Food.class) == null && other.belongings.getItem(Food.class) != null
                    && !hasFood(eating) && hasFood(partner), "only eater inventory consumed and projected");
            require(eater.buff(Hunger.class).hunger() < 120 && other.buff(Hunger.class).hunger() >= 120,
                    "only eating player's hunger satisfied");
            require(Statistics.foodEaten == priorFoodEaten + 1, "one native consumption effect");
            // Freeze transport while recovery is active. No game time or food changes.
            run.party.inputs().setConnected(otherSlot, false);
            require(driver.advanceOne() == CoopFloorDriver.Result.PAUSED && journal.snapshot(eaterSlot).paused
                    && Actor.absoluteTime() == start, "network pause does not advance virtual time");
            run.party.inputs().setConnected(otherSlot, true);
            clients[otherSlot].reset(journal.snapshot(otherSlot));
            require(clients[otherSlot].frame().player(eaterSlot).recoveryActionId == actionId, "reconnect retains unfinished recovery");
            require(!run.party.inputs().submit(otherSlot, ++sequences[otherSlot], epoch, Kind.WAIT, -1), "stale epoch rejected");

            int intervening = 0, nativeWorld = 0;
            boolean complete = false;
            for (int i = 0; i < 200 && !complete; i++) {
                Actor due = driver.due();
                require(due != null, "active scheduler");
                if (due == other) {
                    require(driver.advanceOne() == CoopFloorDriver.Result.NEED_INPUT, "other player's manual consent required");
                    require(run.party.inputs().submit(otherSlot, ++sequences[otherSlot],
                            run.party.inputs().epoch(), haste ? Kind.CELL : Kind.WAIT,
                            haste ? (other.pos == firstCell ? secondCell : firstCell) : -1), "partner independent action");
                    intervening++;
                } else if (due != eater) nativeWorld++;
                require(driver.advanceOne() == CoopFloorDriver.Result.ADVANCED, "native event during recovery");
                Frame last = journal.snapshot(eaterSlot);
                if (due == eater) {
                    require(last.event.type == EventType.RECOVERY_COMPLETE && last.event.actionId == actionId,
                            "finish reports same action without spending/consuming again");
                    complete = true;
                } else require(last.player(eaterSlot).recoveryActionId == actionId, "recovery stays live");
            }
            require(complete && intervening >= (haste ? 15 : eaterSlot == 0 ? 3 : 2) && nativeWorld > 0,
                    "partner and original NPC/buff actors progress during recovery");
            require(Statistics.foodEaten == priorFoodEaten + 1 && eater.belongings.getItem(Food.class) == null,
                    "no repeated eating when recovery completes");
            if (!haste) require(Math.abs(eater.cooldown()) < .001f,
                    "same-time teammate tie order does not add an extra post-meal wait");
            List<Frame> delayed = journal.after(eaterSlot, clients[eaterSlot].frame().revision);
            if (delayed == null) {
                require(haste, "only long haste burst exceeds retained window");
                clients[eaterSlot].reset(journal.snapshot(eaterSlot));
            } else {
                require(delayed.size() > 2, "retained ordered history");
                require(clients[eaterSlot].accept(delayed.get(1)) == CoopViewReplica.Apply.GAP, "out of order detected");
                for (Frame f : delayed) require(clients[eaterSlot].accept(f) == CoopViewReplica.Apply.ACCEPTED, "ordered catchup");
                require(clients[eaterSlot].accept(delayed.get(0)) == CoopViewReplica.Apply.DUPLICATE, "stale duplicate ignored");
            }
            List<Frame> partnerFrames = journal.after(otherSlot, clients[otherSlot].frame().revision);
            if (partnerFrames == null) clients[otherSlot].reset(journal.snapshot(otherSlot));
            else for (Frame f : partnerFrames)
                require(clients[otherSlot].accept(f) == CoopViewReplica.Apply.ACCEPTED, "partner catchup");
            if (haste) require(journal.after(eaterSlot, 0) == null, "bounded history requires full resync");
            sameWorld(clients[0].frame(), clients[1].frame());
            require(clients[eaterSlot].frame().player(eaterSlot).recoveryActionId == 0, "finished recovery in both replicas");
            int[] terrain = clients[eaterSlot].frame().terrain();
            terrain[0] = 999999;
            require(clients[eaterSlot].frame().terrain()[0] != 999999, "immutable published map");
            System.out.printf("PASS native eater=%d virtual=%.2f->%.2f independent partner actions=%d native world events=%d revision=%d%n",
                    eaterSlot, start, Actor.absoluteTime(), intervening, nativeWorld, clients[eaterSlot].frame().revision);
        }
    }
}
