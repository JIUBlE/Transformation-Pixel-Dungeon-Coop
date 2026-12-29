package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWorldJournal.Frame;
import java.nio.file.Files;
import java.nio.file.Paths;

public final class CoopRescueSmoke {
    private static void require(boolean condition, String what) {
        if (!condition) throw new AssertionError(what);
    }

    /** Deterministic test injection through native damage, never direct HP/down-state writes. */
    private static void damageEvent(float delay, Hero victim, Mob source, int damage) {
        Actor.addDelayed(new Actor() {
            { actPriority = VFX_PRIO; }
            @Override protected boolean act() {
                victim.damage(damage, source, DamageTag.PHYSICAL);
                Actor.remove(this);
                return true;
            }
        }, delay);
    }

    private static void grantPotion(Hero h) {
        PotionOfHealing p = new PotionOfHealing();
        p.identify();
        require(p.collect(h.belongings.backpack), "real owned identified healing potion");
    }

    private static void advance(CoopGeneratedRun run) {
        require(run.driver.advanceOne() == CoopFloorDriver.Result.ADVANCED, "native scheduled event");
    }

    private static void untilDue(CoopGeneratedRun run, Hero h) {
        for (int i = 0; i < 1000; i++) {
            if (run.driver.due() == h) return;
            require(run.driver.due() != null, "active world");
            advance(run);
        }
        throw new AssertionError("scheduler stuck");
    }

    private static void submit(CoopGeneratedRun run, int slot, long sequence, Kind kind, int target) {
        require(run.party.inputs().submit(slot, sequence, run.party.inputs().epoch(), kind, target), "authorized " + kind);
    }

    public static void main(String[] args) throws Exception {
        String scenario = args.length > 0 ? args[0] : "success";
        int downSlot = args.length > 1 ? Integer.parseInt(args[1]) : 0;
        int aliveSlot = 1 - downSlot;
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),
                Files.createTempDirectory("tpd-coop-rescue-"), "0.3.2fix1", 1006);
        try (CoopGeneratedRun run = CoopGeneratedRun.start(123456789L, HeroClass.WARRIOR, HeroClass.MAGE)) {
            Hero down = run.party.heroes()[downSlot], alive = run.party.heroes()[aliveSlot];
            Mob enemy = run.floor.mobs.iterator().next();
            boolean gift="gift".equals(scenario);
            if(gift){
                // Controlled setup only: the transfer itself and the rescue
                // are actual owner-scoped native scheduled actions.
                CoopTransitionSmoke.clearThreats(run);
                require(CoopItemTransferSmoke.count(alive,PotionOfHealing.class)==0,"receiver starts without healing");
                grantPotion(down);grantPotion(down);
                int cell=CoopItemTransferSmoke.freshCell(run,down);
                CoopFirstShopSmoke.moveFixture(run,down,cell);
                PotionOfHealing p=down.belongings.getItem(PotionOfHealing.class);
                CoopItemTransferSmoke.act(run,down,Kind.DROP_ITEM,CoopItemTransferSmoke.handle(run,down,p),1,true);
                int handle=CoopItemTransferSmoke.ground(run,cell);
                require(handle>0&&CoopItemTransferSmoke.count(down,PotionOfHealing.class)==1,"exact one shared physical potion");
                int aside=CoopTransitionSmoke.adjacent(run.floor,cell);
                CoopFirstShopSmoke.moveFixture(run,down,aside);
                CoopFirstShopSmoke.moveFixture(run,alive,cell);
                CoopItemTransferSmoke.act(run,alive,Kind.PICKUP_ITEM,handle,0,true);
                require(CoopItemTransferSmoke.count(alive,PotionOfHealing.class)==1
                        &&alive.belongings.getItem(PotionOfHealing.class).isIdentified()
                        &&run.floor.heaps.get(cell)==null,"receiver owns the actual identified bottle");
            }else grantPotion(alive);
            if ("ankh".equals(scenario)) {
                Ankh ankh = new Ankh();
                ankh.bless();
                require(ankh.collect(down.belongings.backpack), "blessed ankh owned by victim");
                int used = Statistics.ankhsUsed;
                damageEvent(0, down, enemy, 200);
                advance(run);
                require(down.isAlive() && run.party.life(downSlot) == CoopParty.Life.ACTIVE
                        && down.belongings.getItem(Ankh.class) == null && Statistics.ankhsUsed == used + 1
                        && run.party.deadline(downSlot) < 0, "native blessed resurrection precedes team rescue");
                System.out.println("PASS blessed ankh slot=" + downSlot);
                return;
            }
            float start = Actor.absoluteTime();
            int downCell = down.pos;
            damageEvent(0, down, enemy, 200);
            advance(run);
            require(!down.isAlive() && down.HP == 0 && run.party.life(downSlot) == CoopParty.Life.DOWNED, "native lethal damage downed, not removed");
            require(Actor.findById(down.id()) == down && Actor.findChar(downCell) == down
                    && Dungeon.hero == run.party.heroes()[0], "same registry and primary");
            require(down.heal(100) == 0 && down.HP == 0, "ordinary healing cannot bypass rescue");
            require(run.party.deadline(downSlot) == start + CoopParty.BLEEDOUT_TIME, "five native virtual time units");
            require(!run.party.inputs().submit(downSlot, 1, run.party.inputs().epoch(), Kind.WAIT, -1), "downed slot cannot act");
            Frame view = run.driver.journal().snapshot(aliveSlot);
            require(view.player(downSlot).life == CoopParty.Life.DOWNED
                    && view.player(downSlot).nextTime == -1
                    && view.player(downSlot).bleedoutDeadline == start + 5
                    && !view.partyFailed, "both clients get legitimate downed status");
            require(!Dungeon.fail(enemy), "single-player ranking/deletion path suppressed");
            if ("wipe".equals(scenario)) {
                damageEvent(0, alive, enemy, 200);
                advance(run);
                require(run.party.failed() && run.driver.due() == null
                        && run.driver.advanceOne() == CoopFloorDriver.Result.STOPPED
                        && run.driver.journal().snapshot(aliveSlot).partyFailed, "both down ends room, no old singleplayer death path");
                System.out.println("PASS party wipe");
                return;
            }
            long seq = gift?CoopTransitionSmoke.seq:0;
            if ("expire".equals(scenario)) {
                int events = 0;
                while (run.party.life(downSlot) == CoopParty.Life.DOWNED) {
                    require(++events <= 200, "bounded bleedout");
                    if (run.driver.due() == alive) submit(run, aliveSlot, ++seq, Kind.WAIT, -1);
                    require(run.driver.due() != down, "downed actor never selected");
                    advance(run);
                }
                require(run.party.life(downSlot) == CoopParty.Life.LOST
                        && Actor.absoluteTime() == start + 5
                        && Actor.findChar(downCell) == null && !run.party.failed()
                        && alive.belongings.getItem(PotionOfHealing.class) != null, "expiry at five, surviving actor and potion retained");
                untilDue(run, alive);
                submit(run, aliveSlot, ++seq, Kind.WAIT, -1);
                advance(run);
                System.out.println("PASS five-unit bleedout and surviving player continues");
                return;
            }

            untilDue(run, alive);
            submit(run, aliveSlot, ++seq, Kind.RESCUE, down.id());
            advance(run);
            require(run.party.rescue() != null && down.HP == 0
                    && alive.belongings.getItem(PotionOfHealing.class) != null, "channel starts without premature item debit");
            long firstId = run.party.rescue().actionId;
            float firstFinish = run.party.rescue().finish;
            Frame source = run.driver.journal().snapshot(aliveSlot), target = run.driver.journal().snapshot(downSlot);
            require(source.player(aliveSlot).rescueActionId == firstId
                    && target.player(aliveSlot).rescueActionId == firstId
                    && source.player(aliveSlot).rescueFinish == firstFinish, "both recipients see same channel");
            if ("cancel".equals(scenario)) {
                submit(run, aliveSlot, ++seq, Kind.CANCEL, -1);
                advance(run);
                require(run.party.rescue() == null && alive.belongings.getItem(PotionOfHealing.class) != null
                        && Actor.absoluteTime() < firstFinish && alive.cooldown() > 0, "manual interrupt preserves potion but not debt refund");
            } else if ("damage".equals(scenario)) {
                damageEvent(.5f, alive, enemy, 2);
                int count = 0;
                while (run.party.rescue() != null) {
                    require(++count < 100, "bounded interrupted channel");
                    advance(run);
                }
                require(alive.belongings.getItem(PotionOfHealing.class) != null
                        && Actor.absoluteTime() < firstFinish && alive.cooldown() > 0, "damage interrupts channel and preserves potion");
            } else {
                // Disconnect during channel; no time passes or effect occurs.
                run.party.inputs().setConnected(aliveSlot, false);
                require(run.driver.advanceOne() == CoopFloorDriver.Result.PAUSED && run.party.rescue().actionId == firstId,
                        "channel pauses intact on disconnect");
                run.party.inputs().setConnected(aliveSlot, true);
            }

            if (run.party.rescue() == null) {
                untilDue(run, alive);
                submit(run, aliveSlot, ++seq, Kind.RESCUE, down.id());
                advance(run);
                require(run.party.rescue().actionId != firstId, "fresh channel action identity");
            }
            long completedId = run.party.rescue().actionId;
            int count = 0;
            while (run.party.rescue() != null) {
                require(++count < 200, "bounded rescue completion");
                advance(run);
            }
            require(run.party.life(downSlot) == CoopParty.Life.ACTIVE && down.isAlive()
                    && down.HP == (int)Math.ceil(down.HT * .35)
                    && alive.belongings.getItem(PotionOfHealing.class) == null, "35 percent revival and one potion debit at completion");
            Frame rescued = run.driver.journal().snapshot(aliveSlot);
            require(rescued.event.type == CoopWorldJournal.EventType.RESCUE_COMPLETE
                    && rescued.event.actionId == completedId && rescued.player(downSlot).bleedoutDeadline < 0
                    && rescued.player(downSlot).guardUntil == Actor.absoluteTime() + 1f, "authoritative completion and guard");
            int hp = down.HP;
            damageEvent(0, down, enemy, 4);
            advance(run);
            require(down.HP == hp - 2, "one standard virtual unit of half enemy damage");
            if(gift)require(CoopItemTransferSmoke.count(down,PotionOfHealing.class)==1,
                    "rescue consumes the transferred bottle only, donor reserve untouched");
            System.out.printf("PASS %s downSlot=%d rescued at %.2f HP=%d%n", scenario, downSlot, Actor.absoluteTime(), down.HP);
        }
    }
}
