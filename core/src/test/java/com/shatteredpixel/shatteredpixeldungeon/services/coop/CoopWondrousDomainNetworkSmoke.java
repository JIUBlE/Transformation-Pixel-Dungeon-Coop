package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWondrousDomainSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.watabou.utils.Bundle;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopWondrousWeaponNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWondrousDomainSmoke.TransferSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWondrousDomainSmoke.PlacementSmoke;
import com.watabou.utils.Random;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopWondrousDomainSmoke.TransferSmoke.*;

/** Real two-socket ordinary Wondrous against mixed native monster actors. */
public final class CoopWondrousDomainNetworkSmoke {
    static void projected(JsonValue frame,int seat,Bundle proof,String k){
        boolean unsafe=CoopWondrousDomainSmoke.unsafe(k),positive=CoopWondrousDomainSmoke.positive(k);
        JsonValue h=player(frame,seat),p=player(frame,1-seat);
        check(h.getInt("hp")==60&&p.getInt("hp")==100,"real shared HP outside physical target unchanged");
        if(k.contains("InterFloor")){
            check(frame.getInt("depth")== (k.endsWith("Earlier")?2:1)
                    &&(h.getInt("cell")!=proof.getInt("hPos"))==!unsafe,
                    "real local relocation or precise earlier-floor cancellation");
        }else if(k.contains("Levitate")){
            check(buff(h,"Levitation")==!unsafe&&!buff(p,"Levitation")
                    &&buff(entity(frame,proof.getInt("a")),"Levitation")==k.contains("Flying"),
                    "original owner levitation on both frames, no new unsafe recipient");
        }else{
            check(buff(entity(frame,proof.getInt("a")),"Ooze")==!unsafe
                    &&buff(entity(frame,proof.getInt("near")),"Ooze")==!unsafe
                    &&buff(h,"Ooze")==(!positive&&!unsafe)&&buff(p,"Ooze")==k.contains("Peer"),
                    "real original radius dose including both ordinary monster classes and FF policy");
            for(JsonValue row:frame.get("entities"))
                if(row.getInt("id")==proof.getInt("special"))
                    check(!buff(row,"Ooze"),"unreviewed recipient never receives partial dose");
        }
    }
    public static void main(String[]args)throws Exception{
        int seat=Integer.parseInt(args[0]);String k=args[1];
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        CountDownLatch ready=new CountDownLatch(1);AtomicReference<Throwable> failure=new AtomicReference<>();
        AtomicReference<Bundle> recorded=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("wondrous-domain-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                    Bundle proof=CoopWondrousDomainSmoke.fixture(r,seat,k,false);
                    r.party.heroes()[seat].randomMode=seat==1;r.party.heroes()[1-seat].randomMode=seat==0;
                    CoopWondrousDomainSmoke.seed(r,seat,k,proof,16);
                    recorded.set(proof);ready.countDown();server.serve(r);
                }
            }catch(Throwable t){failure.set(t);server.close();}finally{ready.countDown();}
        },"native-wondrous-domain-authority");
        authority.start();
        try{
            check(ready.await(60,TimeUnit.SECONDS)&&failure.get()==null,"real mixed-mob authority ready "+failure.get());
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;
                CoopMissileNetworkSmoke.due(a,b,seat);
                Bundle proof=recorded.get();int target=proof.getInt("a");
                int old=primary(h.f()).getInt("handle"),peerGear=primary(p.f()).getInt("handle");
                long id=action(a,b,seat,Kind.ATTACK,target,0);
                JsonValue hf=actionFrame(h,id),pf=actionFrame(p,id);
                check(hf.getLong("wondrousWeaponFizzleSerial")== (CoopWondrousDomainSmoke.unsafe(k)?1L:0L)
                        &&pf.getLong("wondrousWeaponFizzleSerial")==0L,
                        "only controlling socket receives actual selected cancellation");
                check(hf.getInt("wondrousReturnToken")==0&&pf.getInt("wondrousReturnToken")==0,
                        "ordinary physical proc cannot open Crown paid return");
                int hp=entity(pf,target).getInt("hp");
                boolean local=k.contains("InterFloor")&&!CoopWondrousDomainSmoke.unsafe(k);
                check(hp>0&&hp<500&&(local||entity(hf,target).getInt("hp")==hp),
                        "actual native physical hit on same public commit");
                check(primary(hf).getInt("handle")==old&&primary(hf).getBoolean("cursed")
                        &&primary(pf).getInt("handle")==peerGear,"physical curse and both inventory custody conserved");
                projected(hf,seat,proof,k);projected(pf,seat,proof,k);
            }
        }finally{server.close();authority.join(15000);check(!authority.isAlive()&&failure.get()==null,"authority stopped "+failure.get());}
        System.out.println("PASS real TCP actual non-Rat Wondrous seat="+seat+" "+k);
    }

    /** The actual native mixed monster curse through two real authority sockets. */
    public static final class TransferNetworkSmoke {
        static JsonValue maybeEntity(JsonValue f,int id){
            for(JsonValue e:f.get("entities"))if(e.getInt("id")==id)return e;
            return null;
        }
        static void projected(JsonValue frame,int seat,Bundle b,String k){
            JsonValue h=player(frame,seat),p=player(frame,1-seat);
            boolean no=blocked(k)||unsafe(k);
            int hp=b.getInt("hHP");
            if(health(k)&&!no)hp=ownerBranch(k)?Math.max(0,hp-2):hp+1;
            check(h.getInt("hp")==hp&&h.getString("life").equals(k.contains("Down")?"DOWNED":"ACTIVE"),
                    "shared actual owner heal/harm/down or unchanged actual="+h.getInt("hp")+" expected="+hp+" life="+h.getString("life"));
            check(h.getInt("cell")==b.getInt("hPos")||(!no&&!health(k)&&ownerBranch(k)),"ordinary curse no unrelated owner movement");
            if(!peer(k))check(p.getInt("hp")==b.getInt("pHP")&&p.getInt("cell")==b.getInt("peerPos"),"stationary unselected peer");
            JsonValue a=maybeEntity(frame,b.getInt("a"));
            if(blocked(k)){
                check(p.getInt("hp")==b.getInt("pHP")&&p.getInt("cell")==b.getInt("peerPos"),"nonconsenting peer no damage/move");
            }else if(lethal(k)){
                check(a==null&&h.get("runCombat").getLong("dealt")==1,"one actual public lethal outcome, conserved real damage credit");
            }else if(health(k)){
                int before=b.getInt("targetHP")+(!no&&ownerBranch(k)?1:0);
                check(a!=null&&a.getInt("hp")<before&&a.getInt("cell")==b.getInt("targetPos"),"real native health transfer plus original physical hit");
            }else{
                if(ownerBranch(k)){
                    check(h.getInt("cell")!=b.getInt("hPos")&&!buff(h,"Roots"),"native actual owner relocated and root cleared");
                    // Owner can no longer see the struck mob after self move.
                    if(a!=null)check(a.getInt("cell")==b.getInt("targetPos"),"unselected target remains");
                }else if(unsafe(k)){
                    check(a!=null&&a.getInt("cell")==b.getInt("targetPos")&&buff(a,"Roots"),"selected unsupported target remains rooted");
                }else{
                    // Actual receiver is out of old cell; visibility may end.
                    if(a!=null)check(a.getInt("cell")!=b.getInt("targetPos")&&!buff(a,"Roots"),"native real receiver displaced and unrooted");
                    else for(JsonValue row:frame.get("entities"))check(row.getInt("id")!=b.getInt("a"),"no stale target after its native move");
                }
            }
            check(p.get("runCombat").getLong("dealt")==0,"no wrong-seat combat contribution");
        }
        public static void main(String[]args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1];
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            CountDownLatch ready=new CountDownLatch(1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<Bundle> recorded=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("wondrous-transfer-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                        Bundle proof=fixture(r,seat,k,false);
                        r.party.heroes()[seat].randomMode=seat==1;r.party.heroes()[1-seat].randomMode=seat==0;
                        seed(r,seat,k,proof,peer(k)?18:16);
                        recorded.set(proof);ready.countDown();server.serve(r);
                        // Moved mobs can legitimately leave both FOVs. Verify
                        // their actual authority objects, health/credit and safe
                        // connected landing before closing the real run as well.
                        proof.put("endSeed",Random.coopBaseState());
                        verify(r,seat,k,proof);
                    }
                }catch(Throwable t){failure.set(t);server.close();}finally{ready.countDown();}
            },"native-wondrous-transfer-authority");
            authority.start();
            try{
                check(ready.await(60,TimeUnit.SECONDS)&&failure.get()==null,"real mixed authority ready "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    CoopMissileNetworkSmoke.due(a,b,seat);
                    Bundle proof=recorded.get();int target=proof.getInt("a");
                    int old=primary(h.f()).getInt("handle"),peerGear=primary(p.f()).getInt("handle");
                    JsonValue hf,pf;
                    if(blocked(k)){
                        int actor=player(h.f(),seat).getInt("id");long rev=h.f().getLong("revision");
                        long seq=h.client.submit(Kind.ATTACK,target,0);
                        await(()->h.ack(seq,false)||h.rejected(seq),a,b);
                        check(h.event(actor,"ATTACK",rev)==null&&p.event(actor,"ATTACK",rev)==null,"no-consent physical command never committed");
                        hf=h.f();pf=p.f();
                    }else{
                        long id=action(a,b,seat,Kind.ATTACK,target,0);
                        hf=actionFrame(h,id);pf=actionFrame(p,id);
                    }
                    check(hf.getLong("wondrousWeaponFizzleSerial")== (unsafe(k)?1L:0L)
                            &&pf.getLong("wondrousWeaponFizzleSerial")==0L,"private selected cancellation only to true controller");
                    check(hf.getInt("wondrousReturnToken")==0&&pf.getInt("wondrousReturnToken")==0,"ordinary physical attack never opens paid Crown return");
                    check(primary(hf).getInt("handle")==old&&primary(hf).getBoolean("cursed")
                            &&primary(pf).getInt("handle")==peerGear,"correct curse and both original inventory custody");
                    projected(hf,seat,proof,k);projected(pf,seat,proof,k);
                }
            }finally{server.close();authority.join(15000);check(!authority.isAlive()&&failure.get()==null,"authority stopped "+failure.get());}
            System.out.println("PASS real TCP actual mixed Wondrous transfer seat="+seat+" "+k);
        }
    }

    /** Two real authenticated sockets and actual native Wondrous hit. */
    public static final class PlacementNetworkSmoke {
        static JsonValue maybe(JsonValue f,int id){
            for(JsonValue e:f.get("entities"))if(e.getInt("id")==id)return e;
            return null;
        }
        static void projected(JsonValue f,int seat,Bundle b,String k){
            int c=b.getInt("cell");boolean refused=PlacementSmoke.denied(k),replaced=PlacementSmoke.poly(k)&&!refused;
            JsonValue h=player(f,seat),p=player(f,1-seat),a=maybe(f,b.getInt("a"));
            check(h.getInt("hp")==60&&p.getInt("hp")==100&&h.getInt("cell")==b.getInt("hPos")
                            &&(replaced?a==null:a!=null&&a.getInt("hp")>0&&a.getInt("hp")<500),
                    "actual physical hit or native removed target on wire; teammate remains unharmed");
            java.util.TreeMap<Integer,Integer> trueSheep=new java.util.TreeMap<>();
            for(JsonValue row:f.get("entities"))if("Sheep".equals(row.getString("type"))){
                check(!row.getBoolean("hostile")&&row.getInt("summonOwnerSlot",-1)<0,"native unowned neutral sheep projection");
                trueSheep.put(row.getInt("cell"),row.getInt("id"));
            }
            check(java.util.Arrays.equals(b.getIntArray("sheepCells"),trueSheep.keySet().stream().mapToInt(Integer::intValue).toArray()),
                    "actual complete native flock visible on recipient frame");
            int image=-1;
            JsonValue plants=f.get("plants");
            for(int i=0;i<plants.size;i+=2)if(plants.getInt(i)==c)image=plants.getInt(i+1);
            int tile=PlacementSmoke.plant(k)&&!refused?com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.GRASS:b.getIntArray("mapBefore")[c];
            // A genuinely hidden native trap retains its real terrain on
            // the authority, but neither recipient may see its secret tile.
            if(tile==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.SECRET_TRAP){
                tile=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY;
                JsonValue traps=f.get("traps");for(int i=0;i<traps.size;i+=2)
                    check(traps.getInt(i)!=c,"actual hidden pressure trap stays private");
            }
            check(image==(PlacementSmoke.plant(k)&&(!refused||b.contains("priorImage"))?b.getInt(refused?"priorImage":"expectedImage"):-1)
                    &&f.get("terrain").getInt(c)==tile,"exact actual native plant and correctly redacted terrain on wire");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1];
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            CountDownLatch ready=new CountDownLatch(1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<Bundle> proof=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("wondrous-placement-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                        Bundle b=PlacementSmoke.prepare(r,seat,k);
                        r.party.heroes()[seat].randomMode=seat==1;r.party.heroes()[1-seat].randomMode=seat==0;
                        PlacementSmoke.select(r,seat,k,b);
                        proof.set(b);ready.countDown();server.serve(r);
                        PlacementSmoke.verify(r,seat,k,b,false);
                    }
                }catch(Throwable t){failure.set(t);server.close();}finally{ready.countDown();}
            },"native-wondrous-placement-authority");
            authority.start();
            try{
                check(ready.await(60,TimeUnit.SECONDS)&&failure.get()==null,"actual placement authority ready "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    CoopMissileNetworkSmoke.due(a,b,seat);Bundle fixture=proof.get();
                    int old=primary(h.f()).getInt("handle"),peer=primary(p.f()).getInt("handle");
                    long id=action(a,b,seat,Kind.ATTACK,fixture.getInt("a"),0);
                    JsonValue hf=actionFrame(h,id),pf=actionFrame(p,id);
                    projected(hf,seat,fixture,k);projected(pf,seat,fixture,k);
                    check(hf.getLong("wondrousWeaponFizzleSerial")== (PlacementSmoke.denied(k)?1L:0L)
                            &&pf.getLong("wondrousWeaponFizzleSerial")==0L,
                            "only actual controlling socket receives native selected cancellation");
                    check(primary(hf).getInt("handle")==old&&primary(hf).getBoolean("cursed")&&primary(pf).getInt("handle")==peer,
                            "real unchanged cursed origin and other seat inventory custody");
                    for(JsonValue row:hf.get("entities"))if("Sheep".equals(row.getString("type"))){
                        JsonValue other=maybe(pf,row.getInt("id"));
                        check(other!=null&&other.getInt("cell")==row.getInt("cell"),"same actual spawned native identity on both sockets");
                    }
                }
            }finally{server.close();authority.join(15000);check(!authority.isAlive()&&failure.get()==null,"real authority stopped "+failure.get());}
            System.out.println("PASS actual native physical Wondrous placement TCP seat="+seat+" "+k);
        }
    }
}
