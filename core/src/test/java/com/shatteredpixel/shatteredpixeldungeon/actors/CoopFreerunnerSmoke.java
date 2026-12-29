package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.badlogic.gdx.utils.JsonReader;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.MetamorphosisPrism;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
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

    /** Legitimate rank layout, three physical recipes and native persisted replacement mapping. */
    public static final class PrismSmoke {
        public static final Talent[] OLD={Talent.EVASIVE_ARMOR,Talent.PROJECTILE_MOMENTUM,Talent.SPEEDY_STEALTH};
        public static final Talent[] NEW={Talent.FREERUNNER_AFTERIMAGE,Talent.MOMENTUM_RESERVE,Talent.WARMUP_PREPARATION};
        public static final int[] RANK={2,3,3};

        public static MetamorphosisPrism fixture(CoopGeneratedRun r,int seat){
            unlock(r,seat);
            Hero h=r.party.heroes()[seat];
            while(h.lvl<21)h.earnExp(h.maxExp(),null);
            check(MetamorphosisPrism.coopPool(h.subClass).size()==6,"audited native six-choice pool");
            for(int i=0;i<3;i++)for(int j=0;j<RANK[i];j++)
                CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,OLD[i].ordinal()+1,j,true);
            int c=CoopTransitionSmoke.adjacent(r.floor,h.pos),terrain=r.floor.map[c];
            MetamorphosisPrism p=CoopRogueSmoke.AssassinSmoke.craft(r,h,c,3);
            Level.set(c,terrain);
            r.party.refreshVision();
            check(h.talents.get(2).size()>=3,"native talent layout");
            return p;
        }
        static void mapping(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            for(int i=0;i<3;i++)
                check(h.pointsInTalent(OLD[i])==0&&!h.talents.get(2).containsKey(OLD[i])
                        &&h.pointsInTalent(NEW[i])==RANK[i]&&h.metamorphedTalents.get(OLD[i])==NEW[i]
                        &&peer.pointsInTalent(NEW[i])==0,"preserved exact owner rank, no stale or peer talent");
            check(h.belongings.getItem(MetamorphosisPrism.class)==null,"three and only three physical prism uses");
        }
        private static Momentum run(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat];
            startMomentum(r,seat);
            CoopEquipmentSmoke.act(r,h,Kind.ACTIVATE_FREERUN,-1,0,true);
            Momentum m=h.buff(Momentum.class);
            check(m!=null&&m.freerunning()&&m.evasionBonus(h.lvl,2)==h.lvl/2,"replaced base evasion bonus absent");
            return m;
        }
        private static void effects(CoopGeneratedRun r,int seat,Momentum m){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            for(int n=0;n<1200&&m.freerunning();n++)CoopWandAreaSmoke.next(r);
            GreaterHaste haste=h.buff(GreaterHaste.class);
            check(haste!=null&&m.recovering()&&m.wandChargeMultiplier()==2.5f
                    &&peer.buff(GreaterHaste.class)==null,"actual Afterimage and Momentum Reserve after native expiry");
            for(int n=0;n<1200&&m.recoveryTurns()>0;n++)CoopWandAreaSmoke.next(r);
            check(m.recoveryTurns()==0&&m.stacks()==4&&h.buff(Stamina.class)!=null
                    &&peer.buff(Stamina.class)==null&&m.wandChargeMultiplier()==1f,"actual native rank3 warmup belongs to owner");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[1]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-freerun-prism-"),"0.3.2fix1",1006);
            if("read".equals(args[0])){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                    Bundle root=store.read(),proof=root.getBundle("freerunPrismProof");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        mapping(r,seat);
                        Momentum m=r.party.heroes()[seat].buff(Momentum.class);
                        check(m!=null&&m.id()==proof.getInt("id")&&m.runningTurns()==proof.getInt("run")
                                &&m.recoveryTurns()==proof.getInt("recovery"),"fresh JVM exact native active momentum actor");
                        effects(r,seat,m);frame(r,seat);
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopTenguSmoke.MasterySmoke.tenguSeed(),
                    seat==0?HeroClass.ROGUE:HeroClass.WARRIOR,seat==1?HeroClass.ROGUE:HeroClass.WARRIOR)){
                Hero h=r.party.heroes()[seat];
                MetamorphosisPrism p=fixture(r,seat);
                for(int i=0;i<3;i++)CoopRogueSmoke.AssassinSmoke.replace(r,h,p,OLD[i],NEW[i],RANK[i]);
                mapping(r,seat);
                Momentum m=run(r,seat);
                Bundle root=r.checkpoint(),proof=new Bundle();
                proof.put("id",m.id());proof.put("run",m.runningTurns());proof.put("recovery",m.recoveryTurns());
                root.put("freerunPrismProof",proof);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(root);}
            }
            System.out.println("PASS native Freerunner legitimate three replacements "+args[0]+" seat "+seat);
        }
    }
}
