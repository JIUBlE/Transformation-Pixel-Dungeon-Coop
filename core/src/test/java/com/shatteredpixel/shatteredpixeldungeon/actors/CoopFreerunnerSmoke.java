package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.badlogic.gdx.utils.JsonReader;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.watabou.utils.Bundle;
import java.nio.file.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.check;

/** Real native mask unlock, scheduled moves, momentum, talent and save. No changes to production economy. */
public final class CoopFreerunnerSmoke {
    public static void unlock(CoopGeneratedRun r,int seat){
        CoopTenguSmoke.MasterySmoke.prepareUnlocked(r);
        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
        CoopEquipmentSmoke.act(r,peer,Kind.CHOOSE_SUBCLASS,HeroSubClass.FREERUNNER.ordinal()+1,0,false);
        CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.FREERUNNER.ordinal()+1,0,true);
        check(h.subClass==HeroSubClass.FREERUNNER&&peer.subClass==HeroSubClass.NONE,"native individual mastery");
    }
    public static void startMomentum(CoopGeneratedRun r,int seat){
        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
        // Controlled cleared arena; the actual native movement obtains momentum.
        for(int i=0;i<4;i++){
            int cell=CoopTransitionSmoke.adjacent(r.floor,h.pos);
            CoopEquipmentSmoke.act(r,h,Kind.CELL,cell,0,true);
            check(h.pos==cell,"native step actually moved");
        }
        Momentum m=h.buff(Momentum.class);
        check(m!=null&&m.stacks()>0&&peer.buff(Momentum.class)==null,"personal real movement momentum");
    }
    private static void frame(CoopGeneratedRun r,int seat){
        for(int i=0;i<2;i++){
            CoopWorldJournal.Frame f=r.driver.journal().snapshot(i);
            CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(f,true,-1)),i);
            if(i!=seat)check(f.momentumStacks==0&&f.freerunCooldown==0&&!f.freerunAllowed,"no peer private momentum");
        }
    }
    private static void ranks(Hero h){
        // Deliberately max ranks in a controlled test fixture to cover the alternate native talent pool.
        for(Talent t:new Talent[]{Talent.EVASIVE_ARMOR,Talent.PROJECTILE_MOMENTUM,Talent.SPEEDY_STEALTH,
                Talent.FREERUNNER_AFTERIMAGE,Talent.MOMENTUM_RESERVE,Talent.WARMUP_PREPARATION})
            h.talents.get(2).put(t,t.maxPoints());
    }
    private static void activate(CoopGeneratedRun r,int seat){
        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
        Momentum m=h.buff(Momentum.class);
        CoopEquipmentSmoke.act(r,peer,Kind.ACTIVATE_FREERUN,-1,0,false);
        // Rebuild a minimum if peer waited through a stack decay.
        if(!m.usable())startMomentum(r,seat);
        CoopConsumableSmoke.waitDue(r,h);
        int n=m.stacks();float before=Actor.absoluteTime()+h.cooldown();
        check(n>0&&r.party.canActivateFreerun(h),"personal native ready");
        CoopEquipmentSmoke.act(r,h,Kind.ACTIVATE_FREERUN,-1,0,true);
        check(m.runningTurns()==2*n&&m.recoveryTurns()==10+4*n&&m.stacks()==0
                &&Math.abs(Actor.absoluteTime()+h.cooldown()-before)<.001f
                &&m.speedMultiplier()==2&&peer.buff(Momentum.class)==null,"original zero-time run and speed, not a global effect");
        check(m.evasionBonus(h.lvl,2)==h.lvl/2+6,"owner evasive armor");
        CoopEquipmentSmoke.act(r,h,Kind.ACTIVATE_FREERUN,-1,0,false);
        frame(r,seat);
    }
    private static void finish(CoopGeneratedRun r,int seat){
        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
        Momentum m=h.buff(Momentum.class);
        check(m!=null&&m.freerunning(),"restored real running");
        // Owner's original invisibility holds the running timer; partner is unaffected.
        CloakOfShadows c=CoopRogueSmoke.cloak(h);
        CoopRogueSmoke.toggle(r,h,c,true);
        int t=m.runningTurns();
        for(int i=0;i<2;i++)CoopEquipmentSmoke.act(r,h,Kind.WAIT,-1,0,true);
        check(m.runningTurns()==t&&h.invisible>0&&peer.invisible==0,"own speedy stealth holds native timer");
        CoopRogueSmoke.toggle(r,h,c,true);
        boolean afterimage=false;
        for(int i=0;i<120&&!afterimage;i++){
            CoopEquipmentSmoke.act(r,h,Kind.WAIT,-1,0,true);
            afterimage=h.buff(GreaterHaste.class)!=null;
        }
        check(afterimage&&m.recovering()&&m.wandChargeMultiplier()==2.5f&&peer.buff(GreaterHaste.class)==null,"afterimage and reserve belong to owner: after="+afterimage+" cd="+m.recoveryTurns()+" multiplier="+m.wandChargeMultiplier());
        for(int i=0;i<120&&m.recoveryTurns()>0;i++)CoopEquipmentSmoke.act(r,h,Kind.WAIT,-1,0,true);
        check(m.recoveryTurns()==0&&m.stacks()>0&&h.buff(Stamina.class)!=null&&peer.buff(Stamina.class)==null,"warmup stacks, cloak recharge and stamina");
        frame(r,seat);
    }
    public static void main(String[] args)throws Exception {
        int seat=Integer.parseInt(args[1]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-freerun-"),"0.3.2fix1",1006);
        if(args[0].equals("read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                Hero restored=r.party.heroes()[seat];
                check(restored.rawTalentPoints(Talent.SPEEDY_STEALTH)==3
                        &&restored.rawTalentPoints(Talent.EVASIVE_ARMOR)==3,"native base ranks persisted");
                // Alternate-pool access is a separate prism mechanic. Inject the
                // isolated alternate talent fixture again; only base ranks and
                // actual momentum actor state are being tested for persistence here.
                ranks(restored);
                finish(r,seat);
            }
        }else{
            try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopTenguSmoke.MasterySmoke.tenguSeed(),
                    seat==0?HeroClass.ROGUE:HeroClass.WARRIOR,seat==1?HeroClass.ROGUE:HeroClass.WARRIOR)){
                unlock(r,seat);
                Hero h=r.party.heroes()[seat];
                while(h.lvl<13)h.earnExp(h.maxExp(),null);
                CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,Talent.SPEEDY_STEALTH.ordinal()+1,0,true);
                check(h.rawTalentPoints(Talent.SPEEDY_STEALTH)==1,"native talent admission");
                ranks(h);
                startMomentum(r,seat);activate(r,seat);
                if(args[0].equals("write")){
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                }else finish(r,seat);
            }
        }
        System.out.println("PASS native Freerunner "+args[0]+" seat "+seat);
    }
}
