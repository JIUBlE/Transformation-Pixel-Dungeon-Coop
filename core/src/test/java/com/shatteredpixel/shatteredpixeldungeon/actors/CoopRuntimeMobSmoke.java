package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Swarm;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Native runtime mob creation, actual successful Swarm melee split, and fresh JVM exact schedule. */
public final class CoopRuntimeMobSmoke {
    private static Swarm child(CoopGeneratedRun r){
        for(Mob m:r.floor.mobs)if(m instanceof Swarm&&m.EXP==0)return (Swarm)m;
        return null;
    }
    private static void registered(CoopGeneratedRun r){
        for(Mob m:r.floor.mobs)check(Actor.findById(m.id())==m&&Actor.all().contains(m),"runtime mob registered exactly once");
        for(Actor a:Actor.all())check(!(a instanceof Pushing),"headless split does not persist visual actor");
    }
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-runtime-mob-"),"0.3.2fix1",1006);
        if("read".equals(args[1])){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                registered(r);Swarm clone=child(r);
                check(clone!=null&&clone.isAlive(),"real split child survived fresh JVM schedule validation");
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                boolean acted=false;
                for(int i=0;i<300;i++){
                    Actor due=r.driver.due();
                    if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                        CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                    CoopTransitionSmoke.advance(r);
                    if(due==clone){acted=true;break;}
                }
                check(acted&&Actor.findById(clone.id())==clone,"restored native child takes an actual world turn");
                System.out.println("PASS fresh JVM exact split mob schedule and actual world turn seat="+slot);
            }return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            CoopTransitionSmoke.clearThreats(r);
            Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            int center=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            a.pos=center-1;b.pos=center-w;a.HT=a.HP=1000;b.HT=b.HP=1000;
            Swarm original=new Swarm();original.pos=center;original.HP=original.HT=200;original.state=original.PASSIVE;
            GameScene.add(original,100f);
            Rat immediate=new Rat();immediate.pos=center+w;immediate.state=immediate.PASSIVE;
            GameScene.add(immediate);
            registered(r);
            check(original.cooldown()>=99&&immediate.cooldown()<=1,"native immediate and delayed spawn clocks");
            r.party.refreshVision();
            Swarm clone=null;
            for(int i=0;i<12&&clone==null;i++){
                CoopEquipmentSmoke.act(r,a,Kind.ATTACK,original.id(),0,true);
                clone=child(r);
            }
            check(clone!=null&&clone.isAlive()&&clone.HP>0&&clone.HP<original.HT&&clone.pos!=original.pos,
                    "actual native melee split creates a physical living child");
            registered(r);
            check(r.driver.journal().snapshot(slot).entity(clone.id())!=null,"real child disclosed by authority");
            // The old bug must never silently overwrite a good room again.
            Rat unregistered=new Rat();unregistered.pos=center+2;
            r.floor.mobs.add(unregistered);
            boolean refused=false;
            try{r.checkpoint();}catch(IllegalStateException expected){refused=expected.getMessage().contains("Unregistered floor mob");}
            finally{r.floor.mobs.remove(unregistered);}
            check(refused,"unsafe unscheduled mob checkpoint fails before write");
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
            System.out.println("PASS native Swarm split, immediate/delayed GameScene.add, no ghost mob or visual actor seat="+slot);
        }
    }
}
