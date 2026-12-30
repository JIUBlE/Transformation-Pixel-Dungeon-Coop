package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopYogBossSmoke;
import java.nio.file.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Two independent TCP seats over a fresh-JVM real pending shared-Pulse room.
 * The room is loaded from the actor smoke's authentic downed checkpoint. */
public final class CoopUnblessedAscentNetworkSmoke {
    static boolean settled(Remote a,Remote b){
        return a.f()!=null&&b.f()!=null&&a.client.ready()&&b.client.ready()&&!a.f().getBoolean("paused")&&!b.f().getBoolean("paused")
                &&a.f().getLong("revision")==b.f().getLong("revision")&&a.f().getLong("inputEpoch")==b.f().getLong("inputEpoch");
    }
    static JsonValue artifact(JsonValue f){
        for(JsonValue item:f.get("inventory"))if("Amulet".equals(item.getString("knownType","")))return item;return null;
    }
    static JsonValue receipt(Remote r,long seq){
        for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.get("event").getLong("inputSequence")==seq)return f;
        return null;
    }
    static int keeper(Remote r,boolean wantAmulet){
        JsonValue item=artifact(r.f());int id=item==null?-1:item.getInt("handle");
        if(wantAmulet){check(id>0,"native Amulet owner has physical private keeper capability");
            for(JsonValue k:r.f().get("ankhKeepHandles"))if(k.asInt()==id)return id;}
        else for(JsonValue k:r.f().get("ankhKeepHandles"))if(k.asInt()!=id)return k.asInt();
        throw new AssertionError("actual keeper");
    }
    static void shared(JsonValue f,int holder,float pressure,int depth){
        check(f.getInt("amuletHolder")==holder&&f.getBoolean("ascending")&&f.getFloat("ascentPressure")==pressure
                &&f.getInt("ascentDepth")==depth&&f.getInt("depth")==depth&&!f.getBoolean("partyFailed")&&!f.getBoolean("partyWon"),
                "both wire seats share native pressure and artifact owner");
    }
    static JsonValue rawAwait(CoopWireClient wire,Remote other,java.util.function.Predicate<JsonValue> filter)throws Exception{
        long deadline=System.nanoTime()+12_000_000_000L;
        do{
            other.pump();String raw;
            while((raw=wire.poll())!=null){
                JsonValue p=new JsonReader().parse(raw);check(!"transport_error".equals(p.getString("type")),"wire transport");
                if(filter.test(p))return p;
            }
            Thread.sleep(10);
        }while(System.nanoTime()<deadline);
        throw new AssertionError("actual raw socket reply");
    }
    static void stale(CoopNativeServer server,int seat,String token,Remote other,long epoch,int first)throws Exception {
        try(CoopWireClient wire=new CoopWireClient("127.0.0.1",server.port(),"",CoopNativeProtocol.MAX_FRAME)){
            check(wire.send(encode(object("type","hello","protocol",VERSION,"slot",seat,"token",token))),"actual reconnect hello");
            JsonValue f=rawAwait(wire,other,p->("frame".equals(p.getString("type"))||"snapshot".equals(p.getString("type")))&&!p.getBoolean("paused"));
            check(f.getLong("inputEpoch")>epoch,"native reconnect changes epoch");
            long seq=f.getLong("lastSequence")+1;
            check(wire.send(encode(object("type","input","stream",f.getString("stream"),"epoch",epoch,
                    "sequence",seq,"kind",Kind.ANKH_CONFIRM.name(),"cell",first,"quantity",0))),"send genuine stale epoch");
            JsonValue ack=rawAwait(wire,other,p->"input_ack".equals(p.getString("type"))&&p.getLong("sequence")==seq);
            check(!ack.getBoolean("queued"),"native stale epoch cannot consume retained item or Ankh");
        }
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]),holder=Integer.parseInt(args[1]);boolean keep=Boolean.parseBoolean(args[2]);
        String[] tokens={CoopNativeServer.newToken(),CoopNativeServer.newToken()};
        CoopNativeServer server=new CoopNativeServer(0,tokens[0],tokens[1]);AtomicReference<Throwable> failure=new AtomicReference<>();
        CountDownLatch ready=new CountDownLatch(1);
        Thread auth=new Thread(()->{try{
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ascent-ankh-wire-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun run=CoopYogBossSmoke.restore(Paths.get(args[3]))){
                ready.countDown();server.serve(run);
            }
        }catch(Throwable t){failure.set(t);ready.countDown();server.close();}},"native-shared-pulse-ankh-authority");auth.start();
        try{
            check(ready.await(60,TimeUnit.SECONDS),"bounded actual save restore");
            if(failure.get()!=null)throw new AssertionError(failure.get());
            try(Remote a=new Remote(server.port(),0,tokens[0]);Remote b=new Remote(server.port(),1,tokens[1])){
                Remote owner=seat==0?a:b,peer=seat==0?b:a;
                await(()->settled(a,b),a,b);
                JsonValue firstFrame=owner.f();int offer=firstFrame.getInt("ankhOfferToken"),peerOffer=peer.f().getInt("ankhOfferToken");
                int depth=firstFrame.getInt("depth");float pressure=firstFrame.getFloat("ascentPressure"),time=firstFrame.getFloat("time");
                shared(firstFrame,holder,pressure,depth);shared(peer.f(),holder,pressure,depth);
                check(pressure>=8&&offer>0&&peerOffer>0&&offer!=peerOffer&&firstFrame.getInt("dueSlot")==-1,
                        "authentic simultaneous Pulse downed, two owner-private offers");
                int own=keeper(owner,keep&&seat==holder),foreign=keeper(peer,keep&&1-seat==holder);
                long wrong=owner.client.submit(Kind.ANKH_CONFIRM,foreign,0);check(wrong>=0,"send foreign physical capability");
                await(()->receipt(owner,wrong)!=null,a,b);
                JsonValue denied=receipt(owner,wrong);
                check("REJECTED_BOUNDARY".equals(denied.get("event").getString("type"))&&denied.getFloat("time")==time,
                        "foreign keeper rejected without native time or physical item use");
                long oldEpoch=owner.f().getLong("inputEpoch");owner.close();await(()->peer.f().getBoolean("paused"),peer);
                stale(server,seat,tokens[seat],peer,oldEpoch,own);
                await(()->peer.f().getBoolean("paused"),peer);
                try(Remote resumed=new Remote(server.port(),seat,tokens[seat])){
                    await(()->settled(resumed,peer),resumed,peer);
                    check(resumed.f().getInt("ankhOfferToken")==offer&&peer.f().getInt("ankhOfferToken")==peerOffer
                            &&!resumed.f().getBoolean("ankhConfirmed")&&resumed.f().getFloat("time")==time,
                            "authenticated reconnect retained exact owner offer and shared clock");
                    int chose=keeper(resumed,keep&&seat==holder);
                    long seq=resumed.client.submit(Kind.ANKH_CONFIRM,chose,0);
                    await(()->receipt(resumed,seq)!=null,resumed,peer);
                    JsonValue confirm=receipt(resumed,seq);
                    check("HERO".equals(confirm.get("event").getString("type"))&&confirm.getFloat("time")==time
                            &&"ACTIVE".equals(player(confirm,seat).getString("life"))&&"DOWNED".equals(player(confirm,1-seat).getString("life"))
                            &&confirm.getInt("ankhOfferToken")==0,"first owner's actual immediate revival, peer still down");
                    shared(confirm,holder,pressure,depth);
                    if(seat==holder)check((artifact(confirm)!=null)==keep,"native held Amulet retained versus locked in owner inventory only");
                    await(()->settled(resumed,peer),resumed,peer);
                    long second=peer.client.submit(Kind.ANKH_CONFIRM,keeper(peer,keep&&1-seat==holder),0);
                    check(second>=0,"other owner chooses actual keeper");
                    await(()->receipt(peer,second)!=null,resumed,peer);
                    for(int i=0;i<24;i++){
                        await(()->settled(resumed,peer)&&("ACTIVE".equals(player(peer.f(),1-seat).getString("life"))
                                ||resumed.f().getInt("dueSlot")==seat),resumed,peer);
                        if("ACTIVE".equals(player(peer.f(),1-seat).getString("life")))break;
                        int actor=player(resumed.f(),seat).getInt("id");long rev=resumed.f().getLong("revision");
                        long wait=resumed.client.submit(Kind.WAIT,-1,0);check(wait>=0,"actual active member advances world");
                        await(()->resumed.event(actor,"WAIT",rev)!=null||"ACTIVE".equals(player(peer.f(),1-seat).getString("life"))
                                ||resumed.ack(wait,false)||resumed.rejected(wait),resumed,peer);
                    }
                    await(()->settled(resumed,peer)&&"ACTIVE".equals(player(peer.f(),1-seat).getString("life")),resumed,peer);
                    shared(resumed.f(),holder,pressure,depth);shared(peer.f(),holder,pressure,depth);
                    Remote artifactOwner=holder==seat?resumed:peer,nonOwner=holder==seat?peer:resumed;
                    check((artifact(artifactOwner.f())!=null)==keep&&artifact(nonOwner.f())==null
                            &&resumed.f().getInt("ankhOfferToken")==0&&peer.f().getInt("ankhOfferToken")==0,
                            "two genuine native revivals do not duplicate Amulet into peer inventory");
                    // Native resurrection intentionally relocates far from a marker,
                    // so it need not be in either current fog-filtered projection.
                    // The independent pickup fixture verifies the actual visible
                    // marker capabilities; here assert the exact retained inventory.
                    check(resumed.f().get("inventory").size==1&&peer.f().get("inventory").size==1,
                            "each real socket sees only its own selected retained object");
                }
            }
        }finally{server.close();auth.join(10000);}
        if(failure.get()!=null)throw new AssertionError(failure.get());
        System.out.println("PASS actual dual TCP post-Amulet/shared-pulse owner="+seat+" holder="+holder+" keep="+keep);
    }
}
