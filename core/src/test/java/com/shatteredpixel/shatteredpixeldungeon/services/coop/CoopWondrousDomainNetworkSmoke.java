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
}
