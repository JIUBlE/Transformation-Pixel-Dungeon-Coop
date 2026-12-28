package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import java.nio.file.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopTransitionSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.next;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopDM300Smoke.event;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Fixture-assisted regression of actual original floor transitions and a shared
 * curse actor. Clearing threats and relocating heroes are test scaffolding only. */
public final class CoopAscentSmoke {
    static LevelTransition ready(CoopGeneratedRun r,LevelTransition.Type type){
        clearThreats(r);
        LevelTransition t=stair(r.floor,type);
        place(r,t);untilHero(r);
        return t;
    }
    static void move(CoopGeneratedRun r,LevelTransition.Type type){
        int previous=Dungeon.depth;
        LevelTransition t=ready(r,type);vote(r,t);
        check(r.party.votedTransition()==t,"both consent to actual stairs");
        check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED
                &&Dungeon.depth==t.destDepth&&Math.abs(previous-Dungeon.depth)==1,"actual native transition");
    }
    static void enter(CoopGeneratedRun r){
        CoopEndgameSmoke.prepare(r);
        move(r,LevelTransition.Type.REGULAR_ENTRANCE);
        check(Dungeon.depth==25&&!r.party.ascending()&&r.party.canVoteFinish(0),"ordinary finish still available");
        LevelTransition t=ready(r,LevelTransition.Type.REGULAR_ENTRANCE);vote(r,t);
        check(r.party.votedTransition()==null,"ordinary stair votes cannot force ascent");
        r.party.inputs().invalidateWorldInput();
        check(r.party.canVoteAscent(0,t.cell())&&r.party.canVoteAscent(1,t.cell()),"both eligible for explicit ascent");
        submit(r,0,Kind.START_ASCENT,t.cell());
        check(r.party.votedTransition()==null&&!r.party.ascending(),"one ascent vote insufficient");
        submit(r,1,Kind.START_ASCENT,t.cell());
        check(r.party.votedTransition()==t,"unanimous ascent");
        check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED,"begin ascent on native schedule");
        check(Dungeon.depth==24&&Statistics.highestAscent==24&&r.party.ascentPressure()==2
                &&!r.party.canVoteFinish(0)&&!r.party.canVoteFinish(1)&&Dungeon.scalingDepth()==26,"first shared pressure increase");
        // Any actually spawned native enemy must be a registered world actor.
        for(Mob m:r.floor.mobs)check(Actor.findById(m.id())==m,"native mob actor registered");
    }
    static void killReceipt(CoopGeneratedRun r){
        clearThreats(r);
        // A deterministic native Rat fixture exercises the real Mob.destroy reward
        // path; no combat or spawn distribution claim is made by this fixture.
        Rat rat=new Rat();
        rat.pos=adjacent(r.floor,r.party.heroes()[0].pos);
        event(r,()->{
            r.floor.mobs.add(rat);Actor.add(rat);
            check(AscensionChallenge.statModifier(rat)>1,"native ascent scaling");
            rat.destroy();
            check(r.party.ascentPressure()==1,"one actual enemy destroy lowers shared pressure once");
            AscensionChallenge.processEnemyKill(rat);
            check(r.party.ascentPressure()==1,"duplicate callback cannot lower twice");
        });
        check(r.party.ascentLowered()&&!AscensionChallenge.qualifiedForPacifist(),"shared kill receipt");
    }
    static void frame(CoopGeneratedRun r){
        for(int slot=0;slot<2;slot++){
            CoopWorldJournal.Frame f=r.driver.journal().snapshot(slot);
            JsonValue p=new JsonReader().parse(CoopNativeProtocol.frame(f,true,r.party.inputs().lastSequence(slot)));
            check(p.getBoolean("ascending")&&p.getInt("ascentDepth")==Statistics.highestAscent
                    &&p.getFloat("ascentPressure")==r.party.ascentPressure(),"shared pressure in each filtered frame");
        }
    }
    static void savedStage(CoopGeneratedRun r){
        check(Dungeon.depth==24&&Statistics.highestAscent==24&&r.party.ascending()
                &&r.party.ascentPressure()==1&&r.party.ascentLowered()&&Dungeon.scalingDepth()==26,"durable ascent state");
        int pulses=0;
        for(Actor a:Actor.all())if(CoopAscent.isPulse(a))pulses++;
        check(pulses==1,"exactly one scheduled shared curse");
        frame(r);
    }
    static void testPulse(CoopGeneratedRun r){
        clearThreats(r);
        for(Hero h:r.party.heroes()){
            Healing heal=h.buff(Healing.class);if(heal!=null)heal.detach();
        }
        // Observe the actual pulse actor, not HP differences caused by combat or hunger.
        boolean[] harmed={false,false};
        for(int i=0;!(harmed[0]&&harmed[1]);i++){
            check(i<500,"both seats individually receive curse damage");
            Actor due=r.driver.due();int hp0=r.party.heroes()[0].HP,hp1=r.party.heroes()[1].HP;
            next(r);
            if(CoopAscent.isPulse(due)){
                harmed[0]|=r.party.heroes()[0].HP<hp0;harmed[1]|=r.party.heroes()[1].HP<hp1;
            }
        }
        check(AscensionChallenge.modifyHeroSpeed(8f)==1f,"original curse speed cap");
    }
    static void returnSurface(CoopGeneratedRun r){
        boolean pulseTested=false;
        while(Dungeon.depth>1){
            float before=r.party.ascentPressure();
            move(r,LevelTransition.Type.REGULAR_ENTRANCE);
            check(Statistics.highestAscent==Dungeon.depth,"shared lowest floor");
            check(r.party.ascentPressure()==before+(Dungeon.bossLevel()?0:2),"only new ordinary floors add pressure");
            frame(r);
            if(!pulseTested&&!Dungeon.bossLevel()&&r.party.ascentPressure()>=8){
                testPulse(r);pulseTested=true;
            }
        }
        check(pulseTested,"high pressure was exercised");
        LevelTransition surface=ready(r,LevelTransition.Type.SURFACE);submit(r,0,Kind.TRANSITION,surface.cell());
        check(r.party.votedTransition()==null,"surface requires both active members");
        submit(r,1,Kind.TRANSITION,surface.cell());
        check(r.party.votedTransition()==surface,"team surface vote");
        check(r.driver.advanceOne()==CoopFloorDriver.Result.VICTORY,"surface victory on native boundary");
        verifyWon(r);
    }
    static void verifyWon(CoopGeneratedRun r){
        check(Dungeon.depth==1&&r.party.won()&&Statistics.gameWon&&r.party.victoryDepth()==1
                &&CoopEndgameSmoke.amuletCount(r)==1&&r.party.ascending(),"one original Amulet, successful return");
        float t=Actor.absoluteTime();
        check(r.driver.due()==null&&r.driver.advanceOne()==CoopFloorDriver.Result.STOPPED&&Actor.absoluteTime()==t,"terminal clock frozen");
        frame(r);
    }
    public static void main(String[] args)throws Exception{
        if(args.length<2)throw new IllegalArgumentException("mode and native room required");
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ascent-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=CoopYogBossSmoke.restore(Paths.get(args[1]))){
            String mode=args[0];
            if("read-victory".equals(mode))verifyWon(r);
            else if("read".equals(mode)){
                savedStage(r);returnSurface(r);
                if(args.length==3)try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
            }else{
                enter(r);killReceipt(r);
                move(r,LevelTransition.Type.REGULAR_EXIT);
                move(r,LevelTransition.Type.REGULAR_ENTRANCE);
                savedStage(r); // revisiting D24 does not add pressure a second time
                if("write".equals(mode)){
                    check(args.length==3,"save directory");
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                }else returnSurface(r);
            }
            System.out.println("PASS native cooperative ascent fixture: "+mode);
        }
    }
}
