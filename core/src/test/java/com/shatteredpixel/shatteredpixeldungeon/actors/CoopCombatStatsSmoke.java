package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopViewReplica;

import java.nio.file.Files;
import java.nio.file.Paths;

/** Deterministic native damage events, actual generated floors, both recipient projections. */
public final class CoopCombatStatsSmoke {
    static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);}
    static void event(CoopGeneratedRun run,Runnable effect) {
        Actor.addDelayed(new Actor() {
            {actPriority=VFX_PRIO;}
            @Override protected boolean act(){effect.run();Actor.remove(this);return true;}
        },0);
        CoopTransitionSmoke.advance(run);
    }
    static Rat rat(CoopGeneratedRun run,Hero h){
        Rat rat=new Rat();
        rat.pos=CoopTransitionSmoke.adjacent(run.floor,h.pos);
        run.floor.mobs.add(rat);Actor.add(rat);run.party.refreshVision();
        return rat;
    }
    static void equal(CoopCombatStats.Totals a,CoopCombatStats.Totals b,String label){
        check(a.dealt==b.dealt && a.taken==b.taken && a.shieldAbsorbed==b.shieldAbsorbed && a.otherLoss==b.otherLoss,label);
    }
    public static void main(String[] args)throws Exception {
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-coop-stats-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            CoopTransitionSmoke.clearThreats(run);
            Hero[] h=run.party.heroes();Level first=run.floor;
            Rat rat=rat(run,h[0]);
            Buff.affect(rat,Barrier.class).setShield(3);
            int hp0=rat.HP;
            event(run,()->rat.damage(2,h[0],DamageTag.PHYSICAL));
            int firstOutput=hp0+3-rat.HP-rat.shielding();
            check(firstOutput==2&&run.party.combatStats().run(0).dealt==firstOutput,"shield-only damage attributed once");
            int remaining=rat.HP+rat.shielding();
            event(run,()->rat.damage(999,h[1],DamageTag.PHYSICAL));
            check(!rat.isAlive()&&run.party.combatStats().run(1).dealt==remaining,"lethal overkill bounded to remaining HP and shields");
            Rat castRat=rat(run,h[0]);
            int castBefore=castRat.HP;Object actualSpellSource=new Object();
            event(run,()->castRat.damageFromHeroCast(h[1],1,actualSpellSource,DamageTag.MAGICAL));
            check(run.party.combatStats().run(1).dealt==remaining+castBefore-castRat.HP,"explicit caster handles secondary player");
            long beforeUnknown=run.party.combatStats().run(0).dealt+run.party.combatStats().run(1).dealt;
            event(run,()->castRat.loseHealth(1,new Object()));
            check(run.party.combatStats().run(0).dealt+run.party.combatStats().run(1).dealt==beforeUnknown,
                    "unattributed/environment damage is not guessed as output");
            // True enemy damage hits both shield and HP. Native shield decay/healing is not combat.
            Buff.affect(h[0],Barrier.class).setShield(2);
            int startHp=h[0].HP,startShield=h[0].shielding();
            event(run,()->h[0].damage(4,castRat,DamageTag.PHYSICAL));
            int shieldLost=startShield-h[0].shielding(),hpLost=startHp-h[0].HP;
            CoopCombatStats.Totals afterHit=run.party.combatStats().run(0);
            check(afterHit.taken==shieldLost+hpLost&&afterHit.shieldAbsorbed==shieldLost&&shieldLost>0,
                    "effective hostile incoming loss, shield subset");
            int beforeOther=h[1].HP;
            event(run,()->h[1].loseHealth(1,new Object()));
            check(run.party.combatStats().run(1).otherLoss==beforeOther-h[1].HP&&run.party.combatStats().run(1).taken==0,
                    "environment/self/unattributed damage not combat tanking");
            CoopWorldJournal.Frame a=run.driver.journal().snapshot(0),b=run.driver.journal().snapshot(1);
            for(int i=0;i<2;i++){
                equal(a.player(i).runCombat,b.player(i).runCombat,"both recipients see same run totals");
                equal(a.player(i).floorCombat,b.player(i).floorCombat,"both recipients see same floor totals");
            }
            CoopViewReplica replica=new CoopViewReplica(0);replica.reset(a);
            check(replica.accept(a)==CoopViewReplica.Apply.DUPLICATE,"duplicate cannot increment stats");
            CoopTransitionSmoke.clearThreats(run);
            CoopCombatStats.Totals[] prior={run.party.combatStats().run(0),run.party.combatStats().run(1)};
            CoopFirstShopSmoke.descend(run);
            check(Dungeon.depth==2,"actual second floor");
            for(int i=0;i<2;i++){
                equal(prior[i],run.driver.journal().snapshot(i).player(i).runCombat,"run carries across floors");
                equal(new CoopCombatStats.Totals(0,0,0,0),run.driver.journal().snapshot(i).player(i).floorCombat,"fresh floor has separate totals");
            }
            CoopTransitionSmoke.clearThreats(run);
            LevelTransition entry=CoopTransitionSmoke.stair(run.floor,LevelTransition.Type.REGULAR_ENTRANCE);
            CoopTransitionSmoke.place(run,entry);CoopTransitionSmoke.untilHero(run);CoopTransitionSmoke.vote(run,entry);
            check(run.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&run.floor==first,"return to original level");
            for(int i=0;i<2;i++)equal(a.player(i).floorCombat,run.driver.journal().snapshot(i).player(i).floorCombat,"revisit retains original floor statistics");
            System.out.printf("PASS native contribution: P1 dealt=%d taken=%d shield=%d; P2 dealt=%d other=%d, floor 1->2->1, identical views%n",
                    a.player(0).runCombat.dealt,a.player(0).runCombat.taken,a.player(0).runCombat.shieldAbsorbed,
                    a.player(1).runCombat.dealt,a.player(1).runCombat.otherLoss);
        }
    }
}
