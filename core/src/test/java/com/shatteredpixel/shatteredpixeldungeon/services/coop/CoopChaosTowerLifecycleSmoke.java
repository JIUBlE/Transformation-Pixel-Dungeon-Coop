package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopFloorDriver;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChaosMagicEnergy;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfDisintegration;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController;
import com.watabou.utils.Bundle;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

/** Generated native tower lifecycle, no enemy deletion or skipped actors.
 * Separate local diagnostic room profile, never the production tower gate. */
public final class CoopChaosTowerLifecycleSmoke {
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);}
    private static long next(CoopGeneratedRun run,int seat){return run.party.inputs().lastSequence(seat)+1;}

    private static void assertCurrent(CoopGeneratedRun run,int depth,int branch) {
        Hero[] heroes=run.party.heroes();
        check(run.floor==Dungeon.level && Dungeon.depth==depth && Dungeon.branch==branch
                        && Actor.findById(heroes[0].id())==heroes[0] && Actor.findById(heroes[1].id())==heroes[1]
                        && heroes[0]!=heroes[1] && heroes[0].pos!=heroes[1].pos
                        && Actor.findChar(heroes[0].pos)==heroes[0] && Actor.findChar(heroes[1].pos)==heroes[1]
                        && run.floor.adjacent(heroes[0].pos,heroes[1].pos),
                "both original heroes registered and occupy separate adjacent cells on requested branch");
        for(Mob mob:run.floor.mobs) check(Actor.findById(mob.id())==mob,"actual generated actor registered");
    }

    private static void approach(CoopGeneratedRun run,int lead,LevelTransition stair) {
        // Controlled placement on the real original generated stair geometry.
        // No mob is removed, made friendly, stunned or skipped in the scheduler.
        Hero front=run.party.heroes()[lead], peer=run.party.heroes()[1-lead];
        int cell=stair.cell(), width=run.floor.width(), at=-1;
        check(run.floor.passable[cell] && !run.floor.pit[cell] && run.floor.traps.get(cell)==null,
                "original stair is physically passable and safe");
        Char occupied=Actor.findChar(cell);
        check(occupied==null||occupied==front||occupied==peer,"stair not occupied by hostile");
        for(int dy=-1;dy<=1&&at<0;dy++)for(int dx=-1;dx<=1&&at<0;dx++){
            if(dx==0&&dy==0)continue;
            int candidate=cell+dy*width+dx;
            if(!run.floor.insideMap(candidate)||!run.floor.adjacent(candidate,cell)
                    ||!run.floor.passable[candidate]||run.floor.pit[candidate]
                    ||run.floor.traps.get(candidate)!=null||run.floor.getTransition(candidate)!=null)continue;
            Char ch=Actor.findChar(candidate);
            if(ch==null||ch==front||ch==peer)at=candidate;
        }
        check(at>=0,"real stair has separate adjacent peer position");
        front.pos=cell;peer.pos=at;
        run.floor.occupyCell(front);run.floor.occupyCell(peer);
        run.party.refreshVision();
        check(!run.party.hasThreat()&&run.party.inputs().mode()==CoopActorInputs.Mode.EXPLORATION,
                "chosen generated stair is actually clear of active threat");
    }

    private static void vote(CoopGeneratedRun run,int seat,LevelTransition stair) {
        check(run.party.inputs().submit(seat,next(run,seat),run.party.inputs().epoch(),
                CoopActorInputs.Kind.TRANSITION,stair.cell()),"authenticated independent stair vote");
    }

    private static void blockedSurface(CoopGeneratedRun run,int lead) {
        LevelTransition up=run.floor.getTransition(LevelTransition.Type.REGULAR_ENTRANCE);
        check(up.destBranch==0&&up.destDepth==0&&!Dungeon.towerTransitionAllowed(1,TowerLevel.BRANCH,0,0),
                "original T1 surface return prohibited");
        approach(run,lead,up);vote(run,lead,up);vote(run,1-lead,up);
        check(run.party.votedTransition()==null,"two votes cannot bypass original surface gate");
        run.party.inputs().invalidateWorldInput();
    }

    private static void transfer(CoopGeneratedRun run,int lead,LevelTransition.Type type,int target) {
        LevelTransition stair=run.floor.getTransition(type);
        check(stair!=null&&stair.destDepth==target&&stair.destBranch==TowerLevel.BRANCH,
                "actual original reciprocal tower stair");
        approach(run,lead,stair);
        long generation=run.party.floorGeneration(), epoch=run.party.inputs().epoch();
        int firstId=run.party.heroes()[0].id(), secondId=run.party.heroes()[1].id();
        CoopFloorDriver departing=run.driver;
        vote(run,lead,stair);
        check(run.party.votedTransition()==null,"one independent vote is insufficient");
        vote(run,1-lead,stair);
        check(run.party.votedTransition()==stair,"two matching votes approve exactly one original stair");
        CoopFloorDriver.Result result=null;
        for(int i=0;i<500;i++){
            result=departing.advanceOne();
            if(result==CoopFloorDriver.Result.TRANSITIONED)break;
            check(result==CoopFloorDriver.Result.ADVANCED,"native scheduler advances to decision boundary: "+result);
        }
        check(result==CoopFloorDriver.Result.TRANSITIONED && run.driver!=departing
                        && departing.due()==null && run.party.floorGeneration()==generation+1
                        && run.party.inputs().epoch()!=epoch && run.party.heroes()[0].id()==firstId
                        && run.party.heroes()[1].id()==secondId,
                "real native transition retired old driver and preserved both player identities");
        check(!run.party.inputs().submit(lead,next(run,lead),epoch,CoopActorInputs.Kind.TRANSITION,stair.cell()),
                "previous floor epoch cannot mutate destination");
        assertCurrent(run,target,TowerLevel.BRANCH);
    }


    private static TowerChaosController assertChaos(CoopGeneratedRun run) {
        assertCurrent(run,2,TowerLevel.BRANCH);
        check(run.floor.feeling==Level.Feeling.CHAOS,"actual generated T2 CHAOS");
        TowerChaosController c=((TowerLevel)run.floor).chaosController();
        check(c!=null&&TowerChaosController.active()==c&&Actor.findById(c.id())==c,
                "current native clock registered");
        for(Hero h:run.party.heroes()){
            ChaosMagicEnergy b=h.buff(ChaosMagicEnergy.class);
            check(b!=null&&b.target==h&&b.energy()==c.energy(),"separate owned energy readout");
        }
        return c;
    }

    private static void assertOrdinary(CoopGeneratedRun run) {
        assertCurrent(run,1,TowerLevel.BRANCH);
        check(run.floor.feeling==Level.Feeling.NONE&&TowerChaosController.active()==null,
                "actual ordinary T1 has no active special clock");
        for(Hero h:run.party.heroes())check(h.buff(ChaosMagicEnergy.class)==null,
                "no retained chaos readout on ordinary floor");
    }

    private static Bundle checkpoint(CoopGeneratedRun run) {
        Bundle b=run.checkpoint(),levels=b.getBundle("levels");
        check(b.getInt("format")==3&&levels.contains("-1")&&levels.contains("-2")
                &&!levels.contains("1")&&!levels.contains("2"),"distinct format3 retains actual branch addresses");
        return b;
    }

    private static void step(CoopGeneratedRun run) {
        Actor due=run.driver.due();check(due!=null,"real world scheduler");
        if(due instanceof Hero&&run.driver.recovery(run.party.slotOf((Hero)due))==null
                &&!run.party.incapacitated((Hero)due)){
            int seat=run.party.slotOf((Hero)due);
            check(run.party.inputs().submit(seat,next(run,seat),run.party.inputs().epoch(),
                    CoopActorInputs.Kind.WAIT,-1),"actual authenticated WAIT");
        }
        long epoch=run.party.inputs().epoch();
        CoopFloorDriver.Result result=run.driver.advanceOne();
        check(result==CoopFloorDriver.Result.ADVANCED||result==CoopFloorDriver.Result.NEED_INPUT
                &&run.party.inputs().epoch()!=epoch,"native advance "+result);
    }

    private static void charge(CoopGeneratedRun run,TowerChaosController c,int seat) {
        Hero h=run.party.heroes()[seat];
        for(int i=0;i<100&&(run.driver.due()!=h||run.driver.recovery(seat)!=null);i++)step(run);
        check(run.driver.due()==h&&run.driver.recovery(seat)==null,"actual due physical caster");
        Wand wand=new WandOfDisintegration();wand.level(11);wand.identify(false);
        wand.cursed=false;wand.cursedKnown=true;
        check(wand.collect(h.belongings.backpack),"fixture physical identified wand");
        wand.curCharges=wand.maxCharges;wand.partialCharge=.25f;
        int target=-1;
        for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
            int p=h.pos+off;
            if(run.floor.insideMap(p)&&run.floor.passable[p]&&!run.floor.pit[p]
                    &&run.floor.traps.get(p)==null&&Actor.findChar(p)==null&&wand.coopCanZap(h,p)){
                target=p;break;
            }
        }
        check(target>=0,"native legal ground target near actual entrance");
        int handle=-1;
        for(com.shatteredpixel.shatteredpixeldungeon.actors.CoopWorldJournal.InventoryItem row:
                run.driver.journal().snapshot(seat).inventory)
            if("WandOfDisintegration".equals(row.knownType)){check(handle<0,"unique fixture physical wand");handle=row.handle;}
        check(handle>0,"actual owner-only projected handle");
        float before=wand.curCharges+wand.partialCharge;
        check(run.party.inputs().submit(seat,next(run,seat),run.party.inputs().epoch(),
                CoopActorInputs.Kind.ZAP_WAND,handle,target),"authenticated physical wand cast");
        check(run.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&h.coopCommerceSucceeded()
                &&Math.abs(before-wand.curCharges-wand.partialCharge-1)<.001f&&c.energy()==13f,
                "actual charge spent contributes native wand energy");
        assertChaos(run);
    }

    private static void advanceClock(CoopGeneratedRun run,TowerChaosController c) {
        float remaining=c.remaining();
        for(int i=0;i<100&&c.remaining()>=remaining;i++)step(run);
        check(c.remaining()<remaining&&c.remaining()>0,"real unmodified native schedule advances actual countdown");
    }

    private static void same(TowerChaosController c,Bundle expected) {
        check(c.id()==expected.getInt("id")&&c.remaining()==expected.getFloat("remaining")
                &&c.energy()==expected.getFloat("energy")&&c.event().name().equals(expected.getString("event")),
                "same native clock ID, event, energy and remaining half-turn");
    }

    private static Bundle identity(TowerChaosController c) {
        Bundle b=new Bundle();b.put("id",c.id());b.put("remaining",c.remaining());
        b.put("energy",c.energy());b.put("event",c.event().name());return b;
    }

    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String mode=args[1];
        check(seat==0||seat==1,"seat");
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),
                Files.createTempDirectory("tpd-chaos-tower-lifecycle-"),"0.3.2fix1",1006);
        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
            if(mode.equals("current-write")||mode.equals("retained-write")){
                long seed=args.length>3?Long.parseLong(args[3]):5218L;
                try(CoopGeneratedRun run=CoopGeneratedRun.startChaosTowerDiagnostic(seed,HeroClass.WARRIOR,HeroClass.MAGE)){
                    com.watabou.utils.Random.restoreCoopBase(953L);
                    assertOrdinary(run);blockedSurface(run,seat);
                    transfer(run,seat,LevelTransition.Type.REGULAR_EXIT,2);
                    TowerChaosController c=assertChaos(run);
                    charge(run,c,seat);advanceClock(run,c);
                    for(int i=0;i<500&&(run.driver.recovery(0)!=null||run.driver.recovery(1)!=null);i++)step(run);
                    check(run.driver.recovery(0)==null&&run.driver.recovery(1)==null,"physical wand recovery completed before voting");
                    if(mode.equals("retained-write")){
                        transfer(run,1-seat,LevelTransition.Type.REGULAR_ENTRANCE,1);
                        assertOrdinary(run);
                        check(!Actor.all().contains(c)&&Actor.findById(c.id())==null,"retained clock not scheduled elsewhere");
                    }
                    Bundle root=checkpoint(run),expected=identity(c);
                    root.put("test_clock_identity",expected);store.write(root);
                    if(mode.equals("retained-write")){
                        transfer(run,seat,LevelTransition.Type.REGULAR_EXIT,2);
                        check(assertChaos(run)==c,"same actual retained controller object");
                        same(c,expected);
                    }
                }
            }else{
                Bundle saved=store.read(),expected=saved.getBundle("test_clock_identity");
                int rejected=0;
                try(CoopGeneratedRun ignored=CoopGeneratedRun.restore(saved)){throw new AssertionError("production loader accepted diagnostic");}
                catch(IOException denial){rejected++;}
                try(CoopGeneratedRun ignored=CoopGeneratedRun.restoreOrdinaryTowerDiagnostic(saved)){throw new AssertionError("ordinary loader accepted chaos profile");}
                catch(IOException denial){rejected++;}
                check(rejected==2&&Dungeon.hero==null&&Dungeon.level==null,"production and ordinary loader gates reject before mutation");
                try(CoopGeneratedRun run=CoopGeneratedRun.restoreChaosTowerDiagnostic(saved)){
                    checkpoint(run);
                    run.party.inputs().setConnected(0,true);run.party.inputs().setConnected(1,true);
                    if(mode.equals("retained-read")){
                        assertOrdinary(run);
                        check(Actor.findById(expected.getInt("id"))==null,"retained clock is not scheduled after JVM restore");
                        transfer(run,seat,LevelTransition.Type.REGULAR_EXIT,2);
                    }else check(mode.equals("current-read"),"mode");
                    TowerChaosController c=assertChaos(run);same(c,expected);
                    advanceClock(run,c);
                    transfer(run,1-seat,LevelTransition.Type.REGULAR_ENTRANCE,1);assertOrdinary(run);blockedSurface(run,seat);
                    check(!Actor.all().contains(c)&&Actor.findById(c.id())==null,"real original departure retires clock and readouts");
                }
            }
        }
        System.out.println("PASS local CHAOS tower lifecycle, production gate closed, seat="+seat+" mode="+mode);
    }
}
