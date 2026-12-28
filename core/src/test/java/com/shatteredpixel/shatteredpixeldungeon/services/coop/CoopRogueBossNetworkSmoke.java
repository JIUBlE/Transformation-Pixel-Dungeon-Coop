package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueBossSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Two remote clients trigger the actual D10 corpse and receive public boss status. */
public final class CoopRogueBossNetworkSmoke {
    static JsonValue corpse(JsonValue f){
        for(JsonValue e:f.get("entities"))if("DiedTengu".equals(e.getString("type")))return e;
        throw new AssertionError("missing visible original corpse");
    }
    static boolean hidden(JsonValue f){
        JsonValue b=f.get("boss");
        return b!=null&&!b.isNull()&&b.getInt("executionCharge")>=0;
    }
    public static void main(String[] args)throws Exception{
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-rogueboss-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopRogueBossSmoke.seed(),HeroClass.WARRIOR,HeroClass.MAGE)){
                    CoopRogueBossSmoke.prepare(r);
                    server.serve(r);
                }
            }catch(Throwable e){failure.set(e);server.close();}
        },"rogueboss-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            CoopMissileNetworkSmoke.due(a,b,0);
            int id=corpse(a.f()).getInt("id"),actor=player(a.f(),0).getInt("id");
            check(a.f().get("boss").isNull()&&b.f().get("boss").isNull(),"not public before trigger");
            long forged=a.client.submit(Kind.INTERACT_BOSS,player(a.f(),1).getInt("id"),0);
            await(()->a.rejected(forged),a,b);
            long rev=a.f().getLong("revision");
            long seq=a.client.submit(Kind.INTERACT_BOSS,id,0);
            await(()->a.event(actor,"INTERACT_BOSS",rev)!=null&&b.event(actor,"INTERACT_BOSS",rev)!=null,a,b);
            JsonValue e=a.event(actor,"INTERACT_BOSS",rev),f=b.event(actor,"INTERACT_BOSS",rev);
            check(e.getLong("inputSequence")==seq&&f.getLong("inputSequence")==-1
                    &&e.getLong("actionId")==f.getLong("actionId"),"shared native encounter receipt");
            await(()->stable(a,b),a,b);
            check(!a.f().get("boss").isNull()&&!b.f().get("boss").isNull(),"public native boss");
            for(int i=0;!hidden(a.f());i++){
                check(i<150,"native AI invisibility through real TCP waits");
                int slot=a.f().getInt("dueSlot");
                Remote owner=slot==0?a:b;
                long r=a.f().getLong("revision");
                owner.client.submit(Kind.WAIT,-1,0);
                await(()->stable(a,b)&&a.f().getLong("revision")>r,a,b);
            }
            for(Remote r:new Remote[]{a,b}){
                JsonValue hud=r.f().get("boss");
                check(hidden(r.f())&&hud.get("cell")==null&&hud.get("id")==null,"public charge without coordinates");
                for(JsonValue entity:r.f().get("entities"))check(!"RogueBoss".equals(entity.getString("type")),"invisible position private");
            }
            int charge=a.f().get("boss").getInt("executionCharge");
            b.close();await(()->a.f().getBoolean("paused"),a);
            try(Remote rejoin=new Remote(server.port(),1,t1)){
                await(()->stable(a,rejoin),a,rejoin);
                check(hidden(rejoin.f())&&rejoin.f().get("boss").getInt("executionCharge")==charge,"reconnected native public charge");
            }
            System.out.println("PASS dual TCP alternate D10 authenticated corpse interaction, hidden position, public execution charge and reconnect");
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
}
