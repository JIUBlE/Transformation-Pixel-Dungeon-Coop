package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopDM300Smoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Actual TCP movement starts the native boss; fixture hit isolates the first tower phase. */
public final class CoopDM300NetworkSmoke {
    static boolean charged(JsonValue f){return f!=null&&!f.get("boss").isNull()&&f.get("boss").getBoolean("supercharged",false);}
    static void assertHazards(JsonValue f){
        String mask=f.getString("renderFov");JsonValue data=f.get("hazards");
        for(int i=0;i+1<data.size;i+=2)if((data.getInt(i+1)&(2048|4096|8192))!=0)
            check(mask.charAt(data.getInt(i))=='1',"no hidden cave hazard geometry");
    }
    public static void main(String[] args)throws Exception{
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();AtomicInteger trigger=new AtomicInteger(-1);
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-dm300-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopDM300Smoke.seed(),HeroClass.WARRIOR,HeroClass.MAGE)){
                    trigger.set(CoopDM300Smoke.prepareNetwork(r));server.serve(r);
                }
            }catch(Throwable e){failure.set(e);server.close();}
        },"dm300-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            CoopMissileNetworkSmoke.due(a,b,1);
            check(a.f().getInt("depth")==15&&b.f().get("boss").isNull()&&trigger.get()>=0,"original native D15 before seal");
            int id=player(b.f(),1).getInt("id");
            long rev=b.f().getLong("revision");
            long seq=b.client.submit(Kind.CELL,trigger.get(),0);
            await(()->a.event(id,"CELL",rev)!=null&&b.event(id,"CELL",rev)!=null,a,b);
            check(b.event(id,"CELL",rev).getLong("inputSequence")==seq,"shared authenticated move");
            for(int i=0;!charged(a.f())||!charged(b.f());i++){
                check(i<20,"actual phase during original scheduler");
                await(()->stable(a,b),a,b);
                if(charged(a.f())&&charged(b.f()))break;
                long current=a.f().getLong("revision");Remote owner=a.f().getInt("dueSlot")==0?a:b;
                owner.client.submit(Kind.WAIT,-1,0);
                await(()->stable(a,b)&&a.f().getLong("revision")>current,a,b);
            }
            await(()->stable(a,b),a,b);
            check(a.f().get("boss").getInt("hp")==200&&b.f().get("boss").getInt("pylonsActivated")==1
                    &&b.f().get("boss").get("cell")==null,"both see same true native phase");
            assertHazards(a.f());assertHazards(b.f());
            b.close();await(()->a.f().getBoolean("paused"),a);
            try(Remote rejoin=new Remote(server.port(),1,t1)){
                await(()->stable(a,rejoin),a,rejoin);
                check(charged(rejoin.f())&&rejoin.f().get("boss").getInt("hp")==200,"phase persists through reconnect");
                assertHazards(rejoin.f());
            }
            System.out.println("PASS dual TCP native DM300 secondary movement, true charged phase and reconnect");
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
}
