package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.SoulEmberSeal;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

public final class CoopRecallSmoke {
    static void check(boolean ok, String label) { if (!ok) throw new AssertionError(label); }
    static long seq;
    static void submit(CoopGeneratedRun run, int slot, Kind kind, int target) {
        check(run.party.inputs().submit(slot, ++seq, run.party.inputs().epoch(), kind, target), "submit " + kind);
    }
    static void advance(CoopGeneratedRun run) { check(run.driver.advanceOne() == CoopFloorDriver.Result.ADVANCED, "advance"); }
    static void untilDue(CoopGeneratedRun run, Hero hero) {
        for (int i = 0; i < 500; i++) {
            if (run.driver.due() == hero) return;
            advance(run);
        }
        throw new AssertionError("due");
    }
    static int adjacent(CoopGeneratedRun run, int origin) {
        for (int dy=-1;dy<=1;dy++) for (int dx=-1;dx<=1;dx++) {
            int c=origin+dx+dy*run.floor.width();
            if (run.floor.insideMap(c) && run.floor.passable[c] && !run.floor.pit[c]
                    && run.floor.traps.get(c)==null && run.floor.getTransition(c)==null && Actor.findChar(c)==null) return c;
        }
        throw new AssertionError("test adjacent");
    }
    static void kill(CoopGeneratedRun run, Hero down, Mob enemy) {
        Actor.addDelayed(new Actor() {
            { actPriority = VFX_PRIO; }
            @Override protected boolean act() {
                down.damage(200, enemy, DamageTag.PHYSICAL);
                Actor.remove(this);
                return true;
            }
        }, 0);
        advance(run);
    }
    public static void main(String[] args) throws Exception {
        int lostSlot = Integer.parseInt(args[0]), aliveSlot = 1-lostSlot;
        check(CoopResurrectionLedger.priceAt(6)==500, "first shop");
        for (int d=7; d<=26;d++) check(CoopResurrectionLedger.priceAt(d)>CoopResurrectionLedger.priceAt(d-1), "growing floor price");
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"), Files.createTempDirectory("tpd-coop-recall-"), "0.3.2fix1", 1006);
        try (CoopGeneratedRun run = CoopGeneratedRun.start(123456789L, HeroClass.WARRIOR, HeroClass.MAGE)) {
            Hero lost=run.party.heroes()[lostSlot], alive=run.party.heroes()[aliveSlot];
            Item retained = lost.belongings.weapon();
            Mob enemy = run.floor.mobs.iterator().next();
            kill(run,lost,enemy);
            for (int i=0; run.party.life(lostSlot)!=CoopParty.Life.LOST;i++) {
                check(i<250,"bleedout bounded");
                if (run.driver.due()==alive) submit(run,aliveSlot,Kind.WAIT,-1);
                advance(run);
            }
            CoopWorldJournal.Frame spectate = run.driver.journal().snapshot(lostSlot);
            check(spectate.spectator && spectate.cameraTargetId==alive.id()
                    && Arrays.equals(spectate.renderFov(),alive.fieldOfView),"spectator follows live partner");
            for (boolean bit : spectate.personalFov()) check(!bit,"no ghost sight");
            check(!run.party.inputs().submit(lostSlot, 100,run.party.inputs().epoch(),Kind.WAIT,-1),"spectator no inputs");
            run.party.inputs().setConnected(lostSlot,false);
            check(!run.party.inputs().paused(),"spectator offline does not freeze");
            untilDue(run,alive);
            // Native Mob terminal lifecycle, with deterministic BOSS-property fixture.
            // Real boss subclasses require separate phase/visual integration testing.
            Rat boss = new Rat();
            boss.addProperties(Char.Property.BOSS);
            boss.EXP = 0;
            boss.pos = adjacent(run,alive.pos);
            run.floor.mobs.add(boss);
            Actor.addDelayed(boss, 50);
            int id=boss.id(), cell=boss.pos;
            boss.die(alive);
            check(Actor.findById(id)==null,"native final death");
            Heap dropped=run.floor.heaps.get(cell);
            check(dropped!=null && dropped.items.stream().anyMatch(i->i instanceof SoulEmberSeal),"physical ash dropped");
            run.party.bossDefeated(id,cell);
            check(dropped.items.stream().filter(i->i instanceof SoulEmberSeal).mapToInt(Item::quantity).sum()==1,"duplicate death no duplicate drop");
            // The fixture has no actual floor transition yet; advance a real scheduled pickup and
            // a native merchant action at the depth-six price.
            submit(run,aliveSlot,Kind.CELL,cell);
            advance(run);
            untilDue(run,alive);
            submit(run,aliveSlot,Kind.PICKUP_ASH,-1);
            advance(run);
            check(run.party.ledger().seals()==1,"one shared seal");
            untilDue(run,alive);
            submit(run,aliveSlot,Kind.PICKUP_ASH,-1);
            check(run.driver.advanceOne()==CoopFloorDriver.Result.INVALID_ACTION && run.party.ledger().seals()==1,"no repeated pickup");
            Shopkeeper shop=new Shopkeeper();
            shop.pos=adjacent(run,alive.pos);
            run.floor.mobs.add(shop);
            Actor.addDelayed(shop,50);
            Dungeon.depth=6;
            Dungeon.gold=499;
            submit(run,aliveSlot,Kind.RECALL,shop.id());
            check(run.driver.advanceOne()==CoopFloorDriver.Result.INVALID_ACTION && Dungeon.gold==499 && run.party.ledger().seals()==1,"insufficient funds unchanged");
            Dungeon.gold=1000;
            submit(run,aliveSlot,Kind.RECALL,shop.id());
            advance(run);
            check(Dungeon.gold==500 && run.party.ledger().seals()==0 && run.party.life(lostSlot)==CoopParty.Life.ACTIVE
                    && lost.HP==(int)Math.ceil(lost.HT*.5) && lost.belongings.weapon()==retained,"paid recall preserves hero and belongings");
            check(run.party.inputs().paused(),"revived offline party member pauses until reconnection");
            run.party.inputs().setConnected(lostSlot,true);
            CoopWorldJournal.Frame view=run.driver.journal().snapshot(lostSlot);
            check(!view.spectator && view.cameraTargetId==lost.id() && !view.paused && view.ashCredits==0 && view.gold==500 && view.recallPrice==500,"view returns to own hero");
            check(!run.party.canRecall(alive,shop),"cannot double redeem");
            System.out.println("PASS ash, spectator, recall slot="+lostSlot);
        }
    }
}
