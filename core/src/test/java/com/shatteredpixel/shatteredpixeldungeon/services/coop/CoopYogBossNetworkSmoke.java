package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopYogBossSmoke;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Real loopback server/reconnect from a native floor warning, fixture-assisted. */
public final class CoopYogBossNetworkSmoke {
    static boolean warning(JsonValue f){
        if(f==null)return false;
        JsonValue data=f.get("hazards");String vis=f.getString("renderFov");
        boolean any=false;
        for(int i=0;i<data.size;i+=2)if((data.getInt(i+1)&131072)!=0){
            check(vis.charAt(data.getInt(i))=='1',"no hidden ray geometry");any=true;
        }
        return any;
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=1)throw new IllegalArgumentException("real D24 room checkpoint directory");
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-yog-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopYogBossSmoke.restore(Paths.get(args[0]))){
                    CoopYogBossSmoke.prepareWarningForNetwork(r);server.serve(r);
                }
            }catch(Throwable e){failure.set(e);server.close();}
        },"yog-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            await(()->stable(a,b),a,b);
            check(a.f().getInt("depth")==25&&warning(b.f()),"actual native warning in threatened player's view");
            check(a.f().get("boss").getInt("yogPhase")==b.f().get("boss").getInt("yogPhase")
                    &&a.f().get("boss").get("coopAimTargetId")==null,"shared phase and private targeting");
            boolean firstSaw=warning(a.f());
            int health=b.f().get("boss").getInt("hp");
            b.close();await(()->a.f().getBoolean("paused"),a);
            try(Remote rejoin=new Remote(server.port(),1,t1)){
                await(()->stable(a,rejoin),a,rejoin);
                check(warning(rejoin.f())&&warning(a.f())==firstSaw
                        &&rejoin.f().get("boss").getInt("hp")==health,"same warning after reconnect");
                for(int i=0;warning(a.f())||warning(rejoin.f());i++){
                    check(i<80,"resolve actual beam by remote input");
                    await(()->stable(a,rejoin),a,rejoin);
                    long rev=a.f().getLong("revision");
                    Remote owner=a.f().getInt("dueSlot")==0?a:rejoin;
                    owner.client.submit(Kind.WAIT,-1,0);
                    await(()->stable(a,rejoin)&&a.f().getLong("revision")>rev,a,rejoin);
                }
                check(a.f().get("boss").getInt("hp")==rejoin.f().get("boss").getInt("hp"),"matching native health after beam");
            }
            System.out.println("PASS dual TCP Yog warning, personal FOV and reconnect (fixture-assisted)");
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
}
