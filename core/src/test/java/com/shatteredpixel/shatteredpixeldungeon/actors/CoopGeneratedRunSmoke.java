package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.HighGrass;
import com.watabou.utils.Random;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.watabou.utils.PathFinder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class CoopGeneratedRunSmoke {
    private static void require(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }

    public static void main(String[] args) throws Exception {
        Path assets = Paths.get(args.length > 0 ? args[0] : "core/src/main/assets");
        Path room = Files.createTempDirectory("tpd-coop-room-");
        CoopHeadlessRuntime.initialize(assets, room, "0.3.2fix1", 1006);
        long seed = args.length > 1 ? Long.parseLong(args[1]) : 123456789L;
        HeroClass first = args.length > 2 ? HeroClass.valueOf(args[2]) : HeroClass.WARRIOR;
        HeroClass second = args.length > 3 ? HeroClass.valueOf(args[3]) : HeroClass.MAGE;
        try (CoopGeneratedRun run = CoopGeneratedRun.start(seed, first, second)) {
            Hero a = run.party.heroes()[0], b = run.party.heroes()[1];
            require(a.heroClass == first && b.heroClass == second, "selected original classes");
            require(a.belongings.weapon != null && b.belongings.weapon != null
                    && a.belongings.weapon != b.belongings.weapon, "independent weapons");
            require(a.belongings.getItem(VelvetPouch.class) != null && b.belongings.getItem(VelvetPouch.class) != null
                    && a.belongings.getItem(VelvetPouch.class) != b.belongings.getItem(VelvetPouch.class), "independent starting bags");
            require(Dungeon.LimitedDrops.VELVET_POUCH.count == 1, "one shared world drop quota");
            require(a.belongings.getItem(Food.class) != null && b.belongings.getItem(Food.class) != null
                    && a.belongings.getItem(Food.class) != b.belongings.getItem(Food.class), "independent food");
            require(a.quickSlots() != b.quickSlots() && a.quickSlots().getItem(0) != null
                    && b.quickSlots().getItem(0) != null && a.quickSlots().getItem(0) != b.quickSlots().getItem(0), "independent class quickslots");
            Item original = a.quickSlots().getItem(0);
            Item supply = b.belongings.getItem(Food.class);
            b.quickSlots().setSlot(0, supply);
            supply.detachAll(b.belongings.backpack);
            require(b.quickSlots().getItem(0) == null && a.quickSlots().getItem(0) == original, "detach clears only owning quickslot");
            require(a.belongings.getItem(Food.class) != null && b.belongings.getItem(Food.class) == null, "detach only owning backpack");
            require(run.floor.mobs.size() > 0 && run.floor.heaps.valueList().size() > 0, "generated original entities");
            require(Actor.findChar(a.pos) == a && Actor.findChar(b.pos) == b
                    && run.floor.adjacent(a.pos, b.pos), "one map, two real registered heroes");
            require(a.fieldOfView != b.fieldOfView && a.fieldOfView != run.floor.heroFOV, "personal visibility");

            int originalB = b.pos, dest = -1;
            for (int delta : PathFinder.NEIGHBOURS8) {
                int cell = b.pos + delta;
                if (run.floor.insideMap(cell) && run.floor.passable[cell] && !run.floor.pit[cell]
                        && run.floor.traps.get(cell) == null && run.floor.getTransition(cell) == null
                        && Actor.findChar(cell) == null && run.floor.heaps.get(cell) == null) { dest = cell; break; }
            }
            require(dest >= 0, "walkable companion destination");
            long[] seq = {0, 0};
            int events = 0, npcEvents = 0;
            boolean moved = false, primaryWait = false;
            for (int i = 0; i < 150; i++) {
                Actor due = run.driver.due();
                if (due == a || due == b) {
                    int slot = due == a ? 0 : 1;
                    Kind kind = due == b && !moved ? Kind.CELL : Kind.WAIT;
                    require(run.party.inputs().submit(slot, ++seq[slot], run.party.inputs().epoch(), kind,
                            kind == Kind.CELL ? dest : -1), "submit actual actor intent");
                    CoopFloorDriver.Result result = run.driver.advanceOne();
                    require(result == CoopFloorDriver.Result.ADVANCED, "native hero event: " + result);
                    if (due == a) primaryWait = true;
                    if (due == b) moved |= b.pos == dest;
                } else {
                    CoopFloorDriver.Result result = run.driver.advanceOne();
                    require(result == CoopFloorDriver.Result.ADVANCED, "native npc/buff event: " + result);
                    npcEvents++;
                }
                events++;
                if (primaryWait && moved && npcEvents > 2) break;
            }
            require(moved && primaryWait && npcEvents > 2 && originalB != b.pos, "native scheduled player and world events");
            require(Dungeon.hero == a, "no global hero swapping");
            // Exercise the exact headless grass-loot bug even for seeds without
            // high grass by the entrance. The loop is seeded, not probabilistic.
            Random.pushGenerator(90210L);
            try {
                for (int i = 0; i < 100 && run.floor.heaps.get(b.pos) == null; i++) {
                    Level.set(b.pos, Terrain.HIGH_GRASS);
                    HighGrass.trample(run.floor, b.pos);
                    require(run.floor.map[b.pos] == Terrain.GRASS, "real grass terrain mutation");
                }
                require(run.floor.heaps.get(b.pos) != null && run.floor.heaps.get(b.pos).autoExplored,
                        "native runtime grass loot without sprite, original exploration accounting");
            } finally {
                Random.popGenerator();
            }
            System.out.printf("PASS generated seed=%d %s/%s map=%dx%d mobs=%d heaps=%d events=%d npc/buff=%d%n",
                    seed, first, second, run.floor.width(), run.floor.height(),
                    run.floor.mobs.size(), run.floor.heaps.valueList().size(), events, npcEvents);
        }
        require(Dungeon.hero == null && CoopParty.active() == null, "room teardown");
    }
}
