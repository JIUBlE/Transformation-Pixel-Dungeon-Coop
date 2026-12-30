package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWaterWellSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;

/** Real authenticated dual TCP clients and native physical well interaction. */
public final class CoopWaterWellNetworkSmoke {
    private static JsonValue skin(Remote r){
        for(JsonValue row:r.f().get("inventory"))if("Waterskin".equals(row.getString("knownType","")))return row;
        return null;
    }
    private static JsonValue heap(Remote r,int cell){
        for(JsonValue row:r.f().get("heaps"))if(row.getInt("cell")==cell)return row;
        return null;
    }
    private static void deny(Remote a,Remote b,int seat,Kind kind,int cell,int q)throws Exception{
        CoopMissileNetworkSmoke.due(a,b,seat);
        Remote r=seat==0?a:b;long revision=r.f().getLong("revision");
        int actor=player(r.f(),seat).getInt("id");
        long seq=r.client.submit(kind,cell,q);check(seq>=0,"actual rejected action submitted");
        await(()->r.rejected(seq)||r.ack(seq,false),a,b);
        check(r.event(actor,kind.name(),revision)==null,"rejected action did not commit");
    }
    private static void act(Remote a,Remote b,int seat,Kind kind,int cell,int q)throws Exception{
        CoopMissileNetworkSmoke.due(a,b,seat);Remote r=seat==0?a:b;
        long revision=r.f().getLong("revision");int actor=player(r.f(),seat).getInt("id");
        long seq=r.client.submit(kind,cell,q);check(seq>=0,"actual action submitted");
        await(()->a.event(actor,kind.name(),revision)!=null&&b.event(actor,kind.name(),revision)!=null
                ||r.rejected(seq)||r.ack(seq,false),a,b);
        check(a.event(actor,kind.name(),revision)!=null&&b.event(actor,kind.name(),revision)!=null,"both actual native receipts: "+kind);
        await(()->stable(a,b),a,b);
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> fail=new AtomicReference<>();CountDownLatch ready=new CountDownLatch(1);int[] c={-1};
        Thread worker=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-water-well-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                    c[0]=CoopWaterWellSmoke.fixture(r,seat);ready.countDown();server.serve(r);
                }
            }catch(Throwable t){fail.set(t);ready.countDown();server.close();}
        },"native-water-well-authority");worker.start();
        try{
            check(ready.await(45,TimeUnit.SECONDS)&&fail.get()==null,"native well fixture formed");
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote own=seat==0?a:b,peer=seat==0?b:a;
                await(()->stable(a,b),a,b);
                int id=skin(own).getInt("handle"),peerStart=player(peer.f(),1-seat).getInt("cell");
                check(skin(own).getString("displayName").contains("3/35")&&skin(own).getBoolean("throwItemAllowed")
                        &&skin(peer).getString("displayName").contains("7/20")&&id!=skin(peer).getInt("handle"),"owner-only refill capability and capacity");
                deny(a,b,1-seat,Kind.THROW_ITEM,id,c[0]);
                deny(a,b,seat,Kind.THROW_ITEM,id,c[0]+1);
                act(a,b,seat,Kind.THROW_ITEM,id,c[0]);
                JsonValue ground=heap(own,c[0]);
                check(skin(own)==null&&ground!=null&&ground.getInt("pickupSlotMask")==1<<seat
                        &&heap(peer,c[0]).getInt("pickupSlotMask")==1<<seat
                        &&skin(peer).getString("displayName").contains("7/20"),"actual public ground object, only owner can recover, peer inventory unchanged");
                int groundId=ground.getInt("itemHandle");
                act(a,b,1-seat,Kind.CELL,c[0],0);
                check(player(peer.f(),1-seat).getInt("cell")==c[0],"peer genuinely stands on filled physical skin");
                deny(a,b,1-seat,Kind.PICKUP_ITEM,groundId,0);
                check(heap(peer,c[0])!=null&&skin(peer).getString("displayName").contains("7/20"),"wrong seat cannot consume physical skin");
                act(a,b,1-seat,Kind.CELL,peerStart,0);
                act(a,b,seat,Kind.CELL,c[0],0);
                check(player(own.f(),seat).getInt("cell")==c[0]&&heap(own,c[0])!=null,"owner actually approaches ground skin");
                act(a,b,seat,Kind.PICKUP_ITEM,groundId,0);
                check(heap(own,c[0])==null&&skin(own).getString("displayName").contains("35/35")
                        &&!skin(own).getBoolean("throwItemAllowed")&&skin(peer).getString("displayName").contains("7/20"),"original owner recovered filled item through actual native input");
                own.close();await(()->peer.f()!=null&&peer.f().getBoolean("paused"),peer);
                try(Remote resumed=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(resumed,peer)&&resumed.client.ready(),resumed,peer);
                    check(skin(resumed).getString("displayName").contains("35/35")&&skin(peer).getString("displayName").contains("7/20"),"personal water exact on reconnect");
                }
            }
        }finally{server.close();worker.join(10000);}
        if(fail.get()!=null)throw new AssertionError(fail.get());
        System.out.println("PASS two actual TCP native health well throw, physical custody, peer denial, recovery and reconnect seat="+seat);
    }

    public static final class GearWellNetworkSmoke {
        private static JsonValue unknownSword(Remote r){
            for(JsonValue row:r.f().get("inventory"))if(row.getInt("equipmentTier",-1)==2
                    &&!row.getBoolean("equipped")&&row.getBoolean("throwItemAllowed")
                    &&!row.getBoolean("levelKnown"))return row;
            return null;
        }
        private static boolean identifiedSword(Remote r){
            for(JsonValue row:r.f().get("inventory"))if("Shortsword".equals(row.getString("knownType",""))
                    &&row.getInt("displayedLevel",-1)==2)return true;
            return false;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> fail=new AtomicReference<>();CountDownLatch ready=new CountDownLatch(1);int[] c={-1};
            Thread worker=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-gearwell-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                        c[0]=CoopWaterWellSmoke.GearWellSmoke.fixture(r,seat,"sword");ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){fail.set(t);ready.countDown();server.close();}
            },"native-gear-well-authority");worker.start();
            try{
                check(ready.await(45,TimeUnit.SECONDS)&&fail.get()==null,"actual native fixture formed");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote own=seat==0?a:b,peer=seat==0?b:a;
                    await(()->stable(a,b),a,b);
                    JsonValue first=unknownSword(own);
                    check(first!=null&&(first.get("knownType")==null||first.get("knownType").isNull())&&!identifiedSword(peer),"unknown gear private metadata");
                    int id=first.getInt("handle"),peerStart=player(peer.f(),1-seat).getInt("cell");
                    deny(a,b,1-seat,Kind.THROW_ITEM,id,c[0]);
                    deny(a,b,seat,Kind.THROW_ITEM,id,c[0]-own.f().getInt("width"));
                    act(a,b,seat,Kind.THROW_ITEM,id,c[0]);
                    JsonValue ground=heap(own,c[0]);
                    check(ground!=null&&ground.getInt("pickupSlotMask")==3&&heap(peer,c[0]).getInt("pickupSlotMask")==3,"native aware object shared ground");
                    act(a,b,1-seat,Kind.CELL,c[0],0);
                    act(a,b,1-seat,Kind.PICKUP_ITEM,ground.getInt("itemHandle"),0);
                    check(identifiedSword(peer)&&!identifiedSword(own),"actual identified level only holder sees");
                    act(a,b,1-seat,Kind.CELL,peerStart,0);
                    int second=unknownSword(own).getInt("handle");
                    act(a,b,seat,Kind.THROW_ITEM,second,c[0]+1);
                    JsonValue next=heap(own,c[0]+1);
                    check(next!=null&&next.getInt("pickupSlotMask")==3,"actual health-well item grounded");
                    act(a,b,seat,Kind.CELL,c[0],0);
                    act(a,b,seat,Kind.CELL,c[0]+1,0);
                    act(a,b,seat,Kind.PICKUP_ITEM,next.getInt("itemHandle"),0);
                    JsonValue cleansed=unknownSword(own);
                    check(cleansed!=null&&cleansed.getBoolean("curseKnown")&&!cleansed.getBoolean("cursed"),"real physical return cleansed");
                    own.close();await(()->peer.f().getBoolean("paused"),peer);
                    try(Remote resumed=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(resumed,peer)&&resumed.client.ready(),resumed,peer);
                        check(unknownSword(resumed).getBoolean("curseKnown")&&identifiedSword(peer),"actual native independent gear reconnect");
                    }
                }
            }finally{server.close();worker.join(10000);}
            if(fail.get()!=null)throw new AssertionError(fail.get());
            System.out.println("PASS two TCP native original gear awareness and health wells physical transfer seat="+seat);
        }
    }
}
