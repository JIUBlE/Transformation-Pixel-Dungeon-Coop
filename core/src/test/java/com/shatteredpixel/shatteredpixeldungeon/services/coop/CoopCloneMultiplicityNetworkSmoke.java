package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopCloneMultiplicitySmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.watabou.utils.Random;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Actual owner WAIT on its authenticated socket; native hostile scheduled
 * world action strikes the clone and both independent clients see one
 * genuinely new native enemy, never a forged owner MirrorImage. */
public final class CoopCloneMultiplicityNetworkSmoke {
    static JsonValue entity(JsonValue f,int id){
        for(JsonValue e:f.get("entities"))if(e.getInt("id")==id)return e;
        return null;
    }
    static JsonValue armor(JsonValue f){
        for(JsonValue e:f.get("inventory"))if(e.getInt("equippedSlot")==3)return e;
        return null;
    }
    static JsonValue duplicate(JsonValue frame,String type,int source,int clone){
        JsonValue found=null;HashSet<Integer> ids=new HashSet<>();
        for(JsonValue e:frame.get("entities")){
            check(ids.add(e.getInt("id")),"unique actual public wire actor ID");
            check(!"MirrorImage".equals(e.getString("type")),"no fabricated owner MirrorImage in either projection");
            if(e.getString("type").equals(type)&&e.getInt("id")!=source&&e.getInt("id")!=clone&&e.getBoolean("hostile")){
                check(found==null,"one exact hostile copy, no second manufactured spawn");
                found=e;
            }
        }
        return found;
    }
    static JsonValue sourceResult(Remote remote,long after,String type,int source,int clone){
        for(JsonValue frame:remote.packets)if("frame".equals(frame.getString("type"))&&frame.getLong("revision")>after){
            JsonValue event=frame.get("event");
            if("WORLD".equals(event.getString("type"))&&event.getInt("actorId")==source&&duplicate(frame,type,source,clone)!=null)return frame;
        }
        return null;
    }
    static JsonValue revision(Remote remote,long revision){
        for(JsonValue frame:remote.packets)if("frame".equals(frame.getString("type"))&&frame.getLong("revision")==revision)return frame;
        return null;
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String kind=args[1];
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        CountDownLatch ready=new CountDownLatch(1);AtomicReference<Throwable> failure=new AtomicReference<>();
        final int[] ids={-1,-1};final String[] type={null};
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("clone-multiplicity-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                    CoopCloneMultiplicitySmoke.Fixture fixture=CoopCloneMultiplicitySmoke.fixture(r,seat,kind,true,true);
                    ids[0]=fixture.attacker.id();ids[1]=fixture.clone.id();type[0]=fixture.attacker.getClass().getSimpleName();
                    Random.restoreCoopBase(628318530L);
                    ready.countDown();server.serve(r);
                }
            }catch(Throwable t){failure.set(t);server.close();}finally{ready.countDown();}
        },"native-clone-multiplicity-authority");
        authority.start();
        try{
            check(ready.await(60,TimeUnit.SECONDS)&&failure.get()==null,"actual native fixture formed "+failure.get());
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote owner=seat==0?a:b,peer=seat==0?b:a;
                await(()->stable(a,b)&&a.f().getInt("dueSlot")==seat,a,b);
                JsonValue start=owner.f(),other=peer.f();int source=ids[0],clone=ids[1];
                JsonValue sourceBefore=entity(start,source),cloneBefore=entity(start,clone);
                check(sourceBefore!=null&&cloneBefore!=null&&entity(other,source)!=null&&entity(other,clone)!=null
                        &&"ShadowAlly".equals(cloneBefore.getString("type"))&&cloneBefore.getInt("summonOwnerSlot")==seat
                        &&sourceBefore.getBoolean("hostile")&&duplicate(start,type[0],source,clone)==null&&duplicate(other,type[0],source,clone)==null,
                        "actual bound native clone and only single original hostile actor visible to both clients");
                int ownerHP=player(start,seat).getInt("hp"),peerHP=player(start,1-seat).getInt("hp");
                int armorHandle=armor(start).getInt("handle");
                long revision=start.getLong("revision"),seq=owner.client.submit(Kind.WAIT,-1,0);
                check(seq>=0,"actual authenticated owner WAIT");
                await(()->owner.ack(seq,true)&&sourceResult(owner,revision,type[0],source,clone)!=null
                        &&sourceResult(peer,revision,type[0],source,clone)!=null,a,b);
                JsonValue ownHit=sourceResult(owner,revision,type[0],source,clone),peerHit=sourceResult(peer,revision,type[0],source,clone);
                JsonValue made=duplicate(ownHit,type[0],source,clone),seen=duplicate(peerHit,type[0],source,clone);
                check(ownHit.getLong("revision")==peerHit.getLong("revision")&&made.getInt("id")==seen.getInt("id")
                        &&made.getInt("cell")==seen.getInt("cell")&&made.getInt("hp")==made.getInt("maxHp")
                        &&seen.getInt("hp")==made.getInt("hp")&&made.getInt("summonOwnerSlot")==-1&&seen.getInt("summonOwnerSlot")==-1,
                        "both sockets agree on exact single independent native full-HP hostile clone");
                for(JsonValue hit:new JsonValue[]{ownHit,peerHit}){
                    check(entity(hit,source).getInt("hp")==sourceBefore.getInt("hp")
                            &&entity(hit,clone).getInt("hp")<=cloneBefore.getInt("hp")&&entity(hit,clone).getInt("summonOwnerSlot")==seat
                            &&player(hit,seat).getInt("hp")==ownerHP&&player(hit,1-seat).getInt("hp")==peerHP
                            &&Math.abs(entity(hit,clone).getFloat("nextTime")-cloneBefore.getFloat("nextTime"))<.004f
                            &&Math.abs(player(hit,1-seat).getFloat("nextTime")-player(start,1-seat).getFloat("nextTime"))<.004f,
                            "world attack affects only actual defender; original source, clone and passive peer clock/identity preserved");
                }
                // The actual hero WAIT may run the ordinary ClassArmor
                // Charger (0.2). Compare immediately before/after the actual
                // hostile world event, not the pre-WAIT charge counter.
                JsonValue beforeHit=revision(owner,ownHit.getLong("revision")-1);
                check(beforeHit!=null&&armor(beforeHit).getInt("handle")==armorHandle&&armor(ownHit).getInt("handle")==armorHandle
                        &&Math.abs(ownHit.getFloat("armorCharge")-beforeHit.getFloat("armorCharge"))<.004f,
                        "same actual physical owner armor and charge at hostile native boundary");
                check(ownHit.getLong("lastSequence")==seq&&peerHit.getLong("lastSequence")==other.getLong("lastSequence"),
                        "only actual owner WAIT input; no invented peer or clone action");
            }
        }finally{server.close();authority.join(15000);check(!authority.isAlive()&&failure.get()==null,"authority stopped "+failure.get());}
        System.out.println("PASS real TCP scheduled hostile Multiplicity against ShadowAlly seat="+seat+" "+kind);
    }
}
