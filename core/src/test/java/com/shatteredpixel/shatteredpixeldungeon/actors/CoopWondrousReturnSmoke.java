package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.WondrousResin;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Paths;

/** Real generated shards and real native weighted null-origin Crown selection.
 * Only enemy/geometry/seed setup is controlled; decisions and transitions use
 * the actual cooperative input, driver, authority and native actor lifecycle. */
public final class CoopWondrousReturnSmoke {
    public static final class Fixture implements AutoCloseable {
        public final CoopGeneratedRun run;
        public final int castCell,targetDepth,ownerSeat,entrance;
        public final Level destination,source;
        Fixture(CoopGeneratedRun run,int castCell,int targetDepth,int ownerSeat,Level destination){
            this.run=run;this.castCell=castCell;this.targetDepth=targetDepth;this.ownerSeat=ownerSeat;
            this.destination=destination;this.source=run.floor;
            entrance=destination.getTransition((LevelTransition.Type)null).cell();
        }
        public void close(){run.close();}
    }
    static void check(boolean yes,String reason){if(!yes)throw new AssertionError(reason);}
    static float deadline(Actor actor){return Actor.absoluteTime()+Math.max(0f,actor.cooldown());}
    static void equal(float a,float b,String msg){check(Math.abs(a-b)<.004f,msg+" "+a+" != "+b);}
    static long choose(Hero owner,Char target,int depth)throws Exception{
        Method select=CursedWand.class.getDeclaredMethod("randomValidEffect",Item.class,Char.class,Ballistica.class,boolean.class,boolean.class);
        select.setAccessible(true);
        check(WondrousResin.positiveCurseEffectChance(owner)==0,"actual peer-only Resin");
        float power=1f+.3f*owner.pointsInTalent(Talent.STRIKING_FORCE);
        for(int i=0;i<65536;i++){
            long rng=(314159265L*(i+1))&((1L<<48)-1);Random.restoreCoopBase(rng);
            Random.Float();if(Random.Float()>=power/2f)continue;
            Object effect=select.invoke(null,null,owner,new Ballistica(owner.pos,target.pos,Ballistica.STOP_TARGET),false,owner.randomMode);
            if(!effect.getClass().getSimpleName().equals("InterFloorTeleport"))continue;
            float[] weights=new float[Dungeon.depth-1];int start=Math.max(1,Dungeon.depth-10);
            for(int d=start;d<Dungeon.depth;d++)if(Dungeon.returnTeleportLocationAllowed(d,Dungeon.branch))weights[d-1]=d-start+1;
            if(Random.chances(weights)+1!=depth)continue;
            Random.restoreCoopBase(rng);return rng;
        }
        throw new AssertionError("original weighted earlier target not found");
    }
    /** Called after headless runtime initialization. Intentionally BEFORE
     * cast, so socket/graphical regression can submit the genuine command. */
    public static Fixture fixture(int seat,int targetDepth)throws Exception{
        check(targetDepth==1||targetDepth==2,"actual D3 earlier-floor target");
        CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR);
        try{
            Level dest=null;
            while(Dungeon.depth<3){
                CoopTransitionSmoke.clearThreats(r);
                if(Dungeon.depth==targetDepth){
                    dest=r.floor;
                    check(CoopGeneratedRun.wondrousReturnArrival(dest)!=null,"actual retained native entrance initially safe");
                }
                CoopFirstShopSmoke.descend(r);
            }
            check(dest!=null&&Dungeon.depth==3&&r.floor!=dest,"actual generated D3 and retained earlier floor");
            int c=CoopDuelistSmoke.ElementalWondrousAreaSmoke.fixture(r,seat,"Bubbles");
            Hero h=r.party.heroes()[seat];
            choose(h,Actor.findChar(c),targetDepth);
            check(r.party.canOpenWondrousReturn(h,targetDepth)&&ElementalStrike.canAimForCoop(h,c-1),"exact native earlier selection admissible");
            return new Fixture(r,c-1,targetDepth,seat,dest);
        }catch(Throwable t){r.close();throw t;}
    }
    public static void cast(Fixture f){
        CoopGeneratedRun r=f.run;Hero h=r.party.heroes()[f.ownerSeat],p=r.party.heroes()[1-f.ownerSeat];
        long rng=Random.coopBaseState(),a=h.actionSpendCount(),b=p.actionSpendCount(),generation=r.party.floorGeneration();
        float own=deadline(h),peer=deadline(p),delay=h.attackDelay(),charge=((ClassArmor)h.belongings.armor()).charge;
        check(ElementalStrike.canAimForCoop(h,f.castCell)&&Random.coopBaseState()==rng,"pure exact original draw preview");
        CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,f.castCell,0,true);
        check(r.party.wondrousReturnToken()>0&&r.party.wondrousReturnOwnerSlot()==f.ownerSeat
                &&r.party.wondrousReturnTargetDepth()==f.targetDepth&&r.party.wondrousReturnResolution()==CoopWondrousReturn.Resolution.NONE
                &&r.party.floorGeneration()==generation&&r.floor==f.source&&Dungeon.depth==3,"paid native curse proposes exact fixed earlier floor, no forced movement");
        equal(((ClassArmor)h.belongings.armor()).charge,charge-25f,"one native Crown debit");
        equal(deadline(h),own+delay,"one native fractional action");equal(deadline(p),peer,"no peer time");
        check(h.actionSpendCount()==a+1&&p.actionSpendCount()==b,"one cast, no peer spend");
    }
    static boolean decision(CoopGeneratedRun r,int seat,Kind kind,int token,long epoch){
        return r.party.inputs().submit(seat,r.party.inputs().lastSequence(seat)+1,epoch,kind,token,0);
    }
    static void settle(CoopGeneratedRun r,int seat,int target,int entrance,String mode){
        int token=r.party.wondrousReturnToken();long epoch=r.party.inputs().epoch(),gen=r.party.floorGeneration();
        Hero owner=r.party.heroes()[seat],other=r.party.heroes()[1-seat];
        float own=deadline(owner),peer=deadline(other);
        check(!decision(r,seat,Kind.WONDROUS_RETURN_AGREE,token,epoch),"owner cannot fake peer consent");
        check(!decision(r,1-seat,Kind.WONDROUS_RETURN_AGREE,token+1,epoch),"foreign token rejected");
        check(!decision(r,1-seat,Kind.WONDROUS_RETURN_AGREE,token,epoch-1),"stale epoch rejected");
        int decisionSeat=mode.equals("owner-decline")?seat:1-seat;
        Kind kind=mode.equals("accept")?Kind.WONDROUS_RETURN_AGREE:Kind.WONDROUS_RETURN_DECLINE;
        check(decision(r,decisionSeat,kind,token,epoch),"actual authenticated boundary decision");
        CoopFloorDriver.Result result=r.driver.advanceOne();
        check(r.party.wondrousReturnToken()==0&&r.party.wondrousReturnResolvedToken()==token
                &&r.party.wondrousReturnResolvedTargetDepth()==target&&r.party.wondrousReturnResolvedOwnerSlot()==seat
                &&r.party.wondrousReturnResolvedDecisionSlot()==decisionSeat
                &&r.party.wondrousReturnResolvedDecisionSequence(1-decisionSeat)==-1,"exact once receipt and peer sequence privacy");
        if(mode.equals("accept")){
            check(result==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==target&&Dungeon.branch==0
                    &&r.party.floorGeneration()==gen+1&&r.party.wondrousReturnResolution()==CoopWondrousReturn.Resolution.RETURNED
                    &&owner.pos==entrance&&r.floor.adjacent(owner.pos,other.pos)&&owner.pos!=other.pos
                    &&Actor.findById(owner.id())==owner&&Actor.findById(other.id())==other,"actual retained floor, true caster entrance and registered companion");
        }else check(result==CoopFloorDriver.Result.ADVANCED&&Dungeon.depth==3&&r.party.floorGeneration()==gen
                &&r.party.wondrousReturnResolution()==CoopWondrousReturn.Resolution.DECLINED,"explicit dissipation without relocation");
        equal(deadline(owner),own,"zero extra owner action");equal(deadline(other),peer,"zero peer decision time");
        check(!decision(r,decisionSeat,kind,token,epoch),"retired offer cannot be repeated");
    }
    static void noOffer(CoopGeneratedRun r,int seat,int target,int token,CoopWondrousReturn.Resolution result){
        check(r.party.wondrousReturnToken()==0&&r.party.wondrousReturnResolvedToken()==token
                &&r.party.wondrousReturnResolvedOwnerSlot()==seat&&r.party.wondrousReturnResolvedTargetDepth()==target
                &&r.party.wondrousReturnResolution()==result&&Dungeon.depth==3,"explicit no-relocation outcome "+result);
    }
    static void special(Fixture f,String mode){
        CoopGeneratedRun r=f.run;int seat=f.ownerSeat,target=f.targetDepth;
        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int token=r.party.wondrousReturnToken();long epoch=r.party.inputs().epoch();
        if(mode.equals("expiry")){
            long spent=h.actionSpendCount()+p.actionSpendCount();float now=Actor.absoluteTime();
            for(int i=0;i<500&&r.party.wondrousReturnToken()>0;i++){
                Actor due=r.driver.due();
                if(due instanceof Hero){
                    int slot=r.party.slotOf((Hero)due);
                    if(r.driver.recovery(slot)==null)check(decision(r,slot,Kind.WAIT,-1,r.party.inputs().epoch()),"normal WAIT while return offer pending");
                }
                check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"ordinary native scheduler remains live");
            }
            noOffer(r,seat,target,token,CoopWondrousReturn.Resolution.EXPIRED);
            check(Actor.absoluteTime()>=now+5.9f&&h.actionSpendCount()+p.actionSpendCount()>spent,"offer expires by actual game time without freeze");
        }else if(mode.equals("death-owner")||mode.equals("death-peer")){
            Hero victim=mode.equals("death-owner")?h:p;
            victim.damage(99999,new Object(),DamageTag.MAGICAL);
            check(r.party.incapacitated(victim),"actual cooperative lethal native damage");
            noOffer(r,seat,target,token,CoopWondrousReturn.Resolution.INVALIDATED);
        }else if(mode.equals("reconnect")){
            r.party.inputs().setConnected(1-seat,false);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.PAUSED&&r.party.wondrousReturnToken()==token,"offer survives authenticated pause");
            r.party.inputs().setConnected(1-seat,true);
            check(r.party.inputs().epoch()!=epoch&&!decision(r,1-seat,Kind.WONDROUS_RETURN_AGREE,token,epoch),"stale epoch after reconnect rejected");
            settle(r,seat,target,f.entrance,"accept");
        }else if(mode.equals("conflict")){
            check(decision(r,1-seat,Kind.WONDROUS_RETURN_AGREE,token,epoch)
                    &&decision(r,seat,Kind.WONDROUS_RETURN_DECLINE,token,epoch),"two queued opposing controls");
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"explicit decline takes precedence");
            noOffer(r,seat,target,token,CoopWondrousReturn.Resolution.DECLINED);
            check(r.party.wondrousReturnResolvedDecisionSlot()==seat,"owner may revoke before same-boundary accept independent of seat order");
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&Dungeon.depth==3,"stale competing agreement rejected without relocation");
        }else if(mode.equals("roundtrip")){
            int hId=h.id(),pId=p.id();Level source=f.source;
            settle(r,seat,target,f.entrance,"accept");
            check(r.floor==f.destination,"same original retained destination");
            CoopTransitionSmoke.seq=Math.max(CoopTransitionSmoke.seq,Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1)));
            while(Dungeon.depth<3){CoopTransitionSmoke.clearThreats(r);CoopFirstShopSmoke.descend(r);}
            check(r.floor==source&&Actor.findById(hId)==h&&Actor.findById(pId)==p,"actual ordinary descents return original native source shard and heroes");
        }else throw new AssertionError("unknown return scenario "+mode);
    }
    static void unsafe(Fixture f){
        CoopGeneratedRun r=f.run;Hero owner=r.party.heroes()[f.ownerSeat],peer=r.party.heroes()[1-f.ownerSeat];
        long rng=Random.coopBaseState(),own=owner.actionSpendCount(),other=peer.actionSpendCount();
        float charge=((ClassArmor)owner.belongings.armor()).charge,deadline=deadline(owner),peerTime=deadline(peer);
        boolean orig=f.destination.passable[f.entrance];f.destination.passable[f.entrance]=false;
        try{
            check(!ElementalStrike.canAimForCoop(owner,f.castCell)&&Random.coopBaseState()==rng,"exact unsafe originally drawn retained destination refused, no reroll");
            CoopEquipmentSmoke.act(r,owner,Kind.TARGET_ARMOR_ABILITY,f.castCell,0,false);
            check(r.party.wondrousReturnToken()==0&&owner.actionSpendCount()==own&&peer.actionSpendCount()==other&&Random.coopBaseState()==rng,"no partial native curse or offer");
            equal(((ClassArmor)owner.belongings.armor()).charge,charge,"no charge debit");equal(deadline(owner),deadline,"no owner delay");equal(deadline(peer),peerTime,"no peer delay");
        }finally{f.destination.passable[f.entrance]=orig;}
    }
    static Bundle proof(Fixture f){
        Bundle b=new Bundle();b.put("seat",f.ownerSeat);b.put("target",f.targetDepth);b.put("entrance",f.entrance);
        b.put("token",f.run.party.wondrousReturnToken());b.put("generation",f.run.party.floorGeneration());
        b.put("remaining",f.run.party.wondrousReturnRemaining());return b;
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]),target=Integer.parseInt(args[1]);String mode=args[2],phase=args[3],path=args[4];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("wondrous-return-"),"0.3.2fix1",1006);
        if(phase.equals("write")){
            try(Fixture f=fixture(seat,target)){
                cast(f);Bundle b=proof(f),root=f.run.checkpoint();root.put("returnProof",b);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
            }
        }else if(phase.equals("read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                Bundle b=store.read().getBundle("returnProof");
                check(r.party.wondrousReturnToken()>b.getInt("token")&&r.party.floorGeneration()==b.getLong("generation")+1
                        &&r.party.wondrousReturnOwnerSlot()==seat&&r.party.wondrousReturnTargetDepth()==target,"same exact native offer new token and generation");
                equal(r.party.wondrousReturnRemaining(),b.getFloat("remaining"),"absolute lease survives fresh JVM");
                r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                check(!decision(r,1-seat,Kind.WONDROUS_RETURN_AGREE,b.getInt("token"),r.party.inputs().epoch()),"old offer token invalid after restore");
                settle(r,seat,target,b.getInt("entrance"),mode);
                Bundle resolved=r.checkpoint();resolved.put("returnProof",b);
                try(CoopRoomStore after=new CoopRoomStore(Paths.get(path+"-after"))){after.write(resolved);}
            }
        }else if(phase.equals("after")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+"-after"));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                check(r.party.wondrousReturnToken()==0&&r.party.wondrousReturnResolvedTargetDepth()==target
                        &&r.party.wondrousReturnResolvedOwnerSlot()==seat
                        &&r.party.wondrousReturnResolution()==(mode.equals("accept")?CoopWondrousReturn.Resolution.RETURNED:CoopWondrousReturn.Resolution.DECLINED),"actual outcome receipt persisted");
                check(Dungeon.depth==(mode.equals("accept")?target:3),"no invented or regenerated floor after independent JVM");
            }
        }else{
            try(Fixture f=fixture(seat,target)){
                if(mode.equals("unsafe"))unsafe(f);
                else{
                    cast(f);
                    if(mode.equals("accept")||mode.equals("owner-decline")||mode.equals("peer-decline")){
                        settle(f.run,seat,target,f.entrance,mode);
                        if(mode.equals("accept"))check(f.run.floor==f.destination,"same original retained level object, no regeneration");
                    }else special(f,mode);
                }
            }
        }
        System.out.println("PASS actual native Wondrous return "+seat+" target="+target+" "+mode+" "+phase);
    }
}
