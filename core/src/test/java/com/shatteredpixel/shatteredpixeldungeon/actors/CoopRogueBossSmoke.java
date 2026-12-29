package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.items.*;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.*;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.levels.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.watabou.utils.Random;
import java.nio.file.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopFirstShopSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.*;

 /** Natural generated alternate D10. Travel/health/damage fixtures isolate original arena and boss behavior. */
public final class CoopRogueBossSmoke {
    public static long seed(){
        for(long i=123456789L;i<123457000L;i++){
            Random.pushGenerator(i+1000000L);
            int value=Random.Int(2);Random.popGenerator();
            if(value==1)return i;
        }
        throw new AssertionError("Rogue seed");
    }
    static PrisonNewBossLevel arena(CoopGeneratedRun r){return (PrisonNewBossLevel)r.floor;}
    static RogueBoss boss(CoopGeneratedRun r){
        for(Mob m:r.floor.mobs)if(m instanceof RogueBoss)return (RogueBoss)m;
        throw new AssertionError("actual RogueBoss registered");
    }
    static PrisonNewBossLevel.DiedTengu corpse(CoopGeneratedRun r){
        for(Mob m:r.floor.mobs)if(m instanceof PrisonNewBossLevel.DiedTengu)return (PrisonNewBossLevel.DiedTengu)m;
        throw new AssertionError("actual corpse");
    }
    static void reject(CoopGeneratedRun r,Hero h,int id){
        untilDue(r,h);long spent=h.actionSpendCount();int old=h.pos;
        CoopTransitionSmoke.submit(r,r.party.slotOf(h),Kind.INTERACT_BOSS,id);
        check(r.driver.advanceOne()==CoopFloorDriver.Result.INVALID_ACTION&&spent==h.actionSpendCount()&&old==h.pos,
                "invalid corpse contact costs no time");
    }
    public static void prepare(CoopGeneratedRun r){prepare(r,false);}
    static void prepare(CoopGeneratedRun r,boolean challenge){
        travelToPrison(r,challenge);
        check(Dungeon.depth==10&&r.floor instanceof PrisonNewBossLevel,"natural alternate D10");
        Hero[] h=r.party.heroes();
        h[0].HT=h[1].HT=h[0].HP=h[1].HP=500;
        moveFixture(r,h[0],findDrop(r,IronKey.class));act(r,h[0],Kind.PICKUP_KEY,-1);
        position(r,h[0],10,8);position(r,h[1],10,9);
        act(r,h[0],Kind.UNLOCK,cell(r,10,7));
        step(r,h[0],10,7);step(r,h[0],10,6);step(r,h[0],10,5);
    }
    static void enter(CoopGeneratedRun r,boolean challenge){
        prepare(r,challenge);
        Hero[] h=r.party.heroes();
        int id=corpse(r).id();
        position(r,h[1],10,13);
        reject(r,h[0],id);
        check(arena(r).state==PrisonNewBossLevel.State.START&&!r.floor.locked,"not seal without teammate");
        position(r,h[1],10,6);
        reject(r,h[0],h[1].id());
        untilDue(r,h[0]);
        float at=Actor.absoluteTime()+h[0].cooldown();
        CoopTransitionSmoke.submit(r,0,Kind.INTERACT_BOSS,id);
        CoopTransitionSmoke.advance(r);
        check(Math.abs(Actor.absoluteTime()-at)<.001f&&Math.abs(h[0].cooldown())<.001f,"original event has zero action cost");
        check(arena(r).state==PrisonNewBossLevel.State.FIGHT&&r.floor.locked&&Actor.findById(id)==null&&countAsh(r)==0,
                "native corpse removed without fake kill, active arena");
        for(Hero x:h)check(x.buff(RogueBoss.BLiness.class)!=null&&x.buff(LockedFloor.class)!=null&&r.floor.passable[x.pos],"own reduced sight and sealed floor");
        check(Actor.findById(boss(r).id())==boss(r),"native boss actor scheduled");
        reject(r,h[0],id);
        check(r.driver.journal().snapshot(0).entities.stream().noneMatch(e->e.id==id),"corpse no longer projected");
        System.out.println("PASS alternate D10 original corpse interaction, team gate and zero native time");
    }
    static void hit(CoopGeneratedRun r,RogueBoss b,Hero h){
        int hp=b.HP;long dealt=r.party.combatStats().run(r.party.slotOf(h)).dealt;
        damageBoss(r,b,h,10000);
        int delta=hp-b.HP;
        check(delta>=0&&delta<=25&&r.party.combatStats().run(r.party.slotOf(h)).dealt-dealt==delta,"effective native capped damage");
    }
    static void awaitInvisibility(CoopGeneratedRun r){
        Hero[] h=r.party.heroes();RogueBoss b=boss(r);
        position(r,h[0],10,12);position(r,h[1],10,5);
        // On real mob actor turns, native AI tracks the nearby second player and charges invisibility.
        for(int i=0;b.buff(RogueBoss.AbsoluteInvisibility.class)==null;i++){
            check(i<800,"actual native invisibility activated");
            h[0].HP=h[0].HT;h[1].HP=h[1].HT;
            next(r);
        }
        check(b.invisible>0,"native invisibility");
        check(b.enemy()==h[1],"native targeting companion");
        assertHud(r,b,true);
    }
    static void assertHud(CoopGeneratedRun r,RogueBoss b,boolean hidden){
        for(int slot=0;slot<2;slot++){
            CoopWorldJournal.Frame f=r.driver.journal().snapshot(slot);
            check(f.boss!=null&&f.boss.hp==b.HP&&f.boss.maxHp==b.HT,"same native boss HUD");
            if(hidden)check(f.entity(b.id())==null&&f.boss.executionCharge>=0,"hidden boss position not projected");
            JsonValue hud=new JsonReader().parse(CoopNativeProtocol.frame(f,true,r.party.inputs().lastSequence(slot))).get("boss");
            check(hud.isObject()&&hud.get("id")==null&&hud.get("cell")==null&&hud.getInt("hp")==b.HP
                    &&hud.getInt("executionCharge")==f.boss.executionCharge,"wire public HUD without coordinates");
        }
    }
    static void abilities(CoopGeneratedRun r){
        Hero[] h=r.party.heroes();RogueBoss b=boss(r);
        // Drive actual execution by arranging the armed native phase and target health.
        RogueBoss.AbsoluteInvisibility invisible=b.buff(RogueBoss.AbsoluteInvisibility.class);
        invisible.InvisibilityAttack=10;
        h[1].HP=h[1].HT;
        long before=r.party.combatStats().run(1).taken;
        for(int i=0;b.buff(RogueBoss.AbsoluteInvisibility.class)!=null;i++){
            check(i<250,"native charged execution");
            next(r);
        }
        check(h[1].HP<h[1].HT&&r.party.combatStats().run(1).taken>before,"actual execute damage on companion");
        check(r.party.life(0)==CoopParty.Life.ACTIVE,"execution cannot fail entire room");
        while(b.HP>b.HT/2)hit(r,b,h[0]);
        check(b.buff(RogueBoss.MomentumTime.class)!=null,"native enrage momentum");
        assertHud(r,b,false);
        check(r.driver.journal().snapshot(0).boss.momentum>=0,"native momentum HUD");
        System.out.println("PASS original RogueBoss actual invisibility, secondary target execution, effective damage, momentum");
    }
    static void challenge(CoopGeneratedRun r){
        RogueBoss b=boss(r);Hero h=r.party.heroes()[0];
        check(b.HT==250,"actual stronger boss health");
        for(int i=0;b.HP>=100 && r.floor.mobs.stream().noneMatch(m->m instanceof RogueBoss.ShadowRogue);i++){check(i<12,"native shadow phase");hit(r,b,h);}
        Mob clone=null;for(Mob m:r.floor.mobs)if(m instanceof RogueBoss.ShadowRogue)clone=m;
        check(clone!=null&&Actor.findById(clone.id())==clone&&!CoopParty.isRewardBoss(clone),"actual native summoned shadow registered, no boss reward eligibility");
        damageBoss(r,clone,h,10000);
        for(int i=0;clone.isAlive();i++){check(i<100,"scheduled shadow hit");next(r);}
        check(!clone.isAlive()&&countAsh(r)==0&&r.floor.locked,"actual shadow death cannot grant ash or unlock arena: HP="+clone.HP+" ash="+countAsh(r)+" locked="+r.floor.locked);
        System.out.println("PASS stronger alternate D10 native shadow spawn and death without ash");
    }
    static void finish(CoopGeneratedRun r,boolean downed){finish(r,downed,null);}
    static void finish(CoopGeneratedRun r,boolean downed,boolean mastery){finish(r,downed,mastery?run->CoopTenguSmoke.MasterySmoke.claimAndChoose(run,0):null);}
    static void finish(CoopGeneratedRun r,boolean downed,java.util.function.Consumer<CoopGeneratedRun> afterVictory){
        RogueBoss b=boss(r);Hero[] h=r.party.heroes();
        for(int i=0;b.HP>0;i++){
            check(i<40,"capped boss damage progress");
            if(downed&&b.HP<=25&&r.party.life(1)==CoopParty.Life.ACTIVE){r.party.defeat(h[1]);r.party.refreshVision();}
            hit(r,b,h[0]);
        }
        check(b.buff(RogueBoss.CoopVictory.class)!=null&&arena(r).state==PrisonNewBossLevel.State.FIGHT
                &&Actor.findById(b.id())==b&&countAsh(r)==0,"real terminal event pending");
        settle(r,downed,afterVictory);
    }
    static void settle(CoopGeneratedRun r,boolean downed){settle(r,downed,null);}
    static void settle(CoopGeneratedRun r,boolean downed,java.util.function.Consumer<CoopGeneratedRun> afterVictory){
        RogueBoss b=boss(r);Hero[] h=r.party.heroes();
        for(int i=0;arena(r).state!=PrisonNewBossLevel.State.WON;i++){check(i<100,"victory pending");next(r);}
        check(!r.floor.locked&&Actor.findById(b.id())==null&&countAsh(r)==1,"native victory one ash");
        check(h[0].pos!=h[1].pos&&r.floor.passable[h[0].pos]&&r.floor.passable[h[1].pos],"two legal exit positions");
        for(Hero member:h)check(member.buff(RogueBoss.BLiness.class)==null&&member.buff(LockedFloor.class)==null,"native status removed from both");
        b.die(h[0]);check(countAsh(r)==1,"duplicate defeat rejected");
        check(r.driver.journal().snapshot(0).boss==null&&r.driver.journal().snapshot(1).boss==null,"boss HUD removed");
        if(downed){
            check(r.party.life(1)==CoopParty.Life.DOWNED&&r.floor.adjacent(h[0].pos,h[1].pos),"downed survives arena relocation");
            PotionOfHealing potion=new PotionOfHealing();potion.identify();check(potion.collect(h[0].belongings.backpack),"rescue fixture potion");
            act(r,h[0],Kind.RESCUE,h[1].id());
            for(int i=0;r.party.life(1)!=CoopParty.Life.ACTIVE;i++){check(i<200,"rescue after arena");next(r);}
        }
        int ash=findDrop(r,com.shatteredpixel.shatteredpixeldungeon.items.quest.SoulEmberSeal.class);
        moveFixture(r,h[1],ash);act(r,h[1],Kind.PICKUP_ASH,-1);
        if(afterVictory!=null)afterVictory.accept(r);
        CoopTransitionSmoke.clearThreats(r);descend(r);
        check(Dungeon.depth==11,"native next floor");
        System.out.println("PASS original alternate D10 death, both lock/vision statuses removed, ash and D11");
    }
    public static void main(String[] args)throws Exception{
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-rogueboss-"),"0.3.2fix1",1006);
        if(args.length>0&&args[0].startsWith("read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[1]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                if(args[0].equals("read-active")){
                    RogueBoss b=boss(r);
                    check(b.invisible>0&&b.buff(RogueBoss.AbsoluteInvisibility.class)!=null
                            &&b.buff(RogueBoss.AbsoluteInvisibility.class).InvisibilityAttack==7,"native invisibility and charge restored");
                    assertHud(r,b,true);
                    for(Hero h:r.party.heroes())check(h.buff(RogueBoss.BLiness.class)!=null,"both restored vision statuses");
                    abilities(r);finish(r,false);
                    System.out.println("PASS restarted active invisible alternate D10 and continued execution");
                }else{
                    check(boss(r).HP==0&&boss(r).buff(RogueBoss.CoopVictory.class)!=null,"actual pending victory restored");
                    settle(r,false);
                }
            }return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(seed(),HeroClass.WARRIOR,HeroClass.MAGE)){
            boolean challenge=args.length>0&&args[0].equals("challenge");
            enter(r,challenge);awaitInvisibility(r);
            if(args.length>0&&args[0].equals("write-active")){
                boss(r).buff(RogueBoss.AbsoluteInvisibility.class).InvisibilityAttack=7;
                assertHud(r,boss(r),true);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[1]))){store.write(r.checkpoint());}
                System.out.println("PASS active invisible alternate D10 persisted");
                return;
            }
            abilities(r);
            if(challenge)challenge(r);
            if(args.length>0&&args[0].equals("write")){
                RogueBoss b=boss(r);
                while(b.HP>0)hit(r,b,r.party.heroes()[0]);
                check(b.buff(RogueBoss.CoopVictory.class)!=null,"pending victory");
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[1]))){store.write(r.checkpoint());}
                System.out.println("PASS pending native alternate D10 victory persisted");
            }else finish(r,args.length>0&&args[0].equals("downed"),args.length>0&&args[0].equals("mastery"));
        }
    }
}
