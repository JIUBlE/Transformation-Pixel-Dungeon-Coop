package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopDwarfKingRecoverySmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Two actual TCP clients, real native arena and phase fields, fixture-assisted. */
public final class CoopDwarfKingNetworkSmoke {
    static boolean warning(JsonValue f){
        if(f==null)return false;
        JsonValue data=f.get("hazards");String vis=f.getString("renderFov");boolean any=false;
        for(int i=0;i<data.size;i+=2)if((data.getInt(i+1)&65536)!=0){
            check(vis.charAt(data.getInt(i))=='1',"no hidden summon geometry");any=true;
        }
        return any;
    }
    static JsonValue boss(JsonValue f){JsonValue b=f.get("boss");return b==null||b.isNull()?null:b;}
    static void same(Remote a,Remote b){
        JsonValue x=boss(a.f()),y=boss(b.f());check(x!=null&&y!=null,"shared native boss HUD");
        for(String key:new String[]{"hp","kingPhase","kingShield","kingShieldMax","kingSummons","kingDeferred"})
            check(x.getInt(key)==y.getInt(key),"matching native king "+key);
        warning(a.f());warning(b.f());
    }
    static void step(Remote a,Remote b,Kind kind,int cell)throws Exception{
        await(()->stable(a,b),a,b);
        Remote owner=a.f().getInt("dueSlot")==0?a:b;
        long rev=a.f().getLong("revision");
        int id=player(owner.f(),owner.client.slot()).getInt("id");
        check(owner.client.submit(kind,cell,0)>=0,"input queued");
        await(()->stable(a,b)&&a.f().getLong("revision")>rev&&owner.event(id,kind.name(),rev)!=null,a,b);
    }
    public static void main(String[] args)throws Exception{
        boolean inWave=args.length==1&&"wave".equals(args[0]);
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicInteger trigger=new AtomicInteger(-1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-d20-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopDwarfKingRecoverySmoke.seed(),HeroClass.WARRIOR,HeroClass.MAGE)){
                    if(inWave)CoopDwarfKingRecoverySmoke.prepareWarningForNetwork(r);
                    else trigger.set(CoopDwarfKingRecoverySmoke.prepareNetwork(r));
                    server.serve(r);
                }
            }catch(Throwable e){failure.set(e);server.close();}
        },"king-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            await(()->stable(a,b),a,b);
            check(a.f().getInt("depth")==20&&b.f().getInt("depth")==20,"actual native D20");
            if(!inWave){
                check(boss(a.f())==null&&boss(b.f())==null,"boss not active before both enter");
                for(int i=0;a.f().getInt("dueSlot")!=1;i++){check(i<20,"second seat turn");step(a,b,Kind.WAIT,-1);}
                step(a,b,Kind.CELL,trigger.get());
                same(a,b);check(boss(a.f()).getInt("kingPhase")==1,"real remote second seat seals native arena");
                for(int i=0;boss(a.f()).getInt("kingSummons")==0;i++){check(i<100,"native summon triggered by waits");step(a,b,Kind.WAIT,-1);}
            }else{
                same(a,b);check(boss(a.f()).getInt("kingPhase")==2&&warning(b.f()),"existing actual wave and personal warning");
            }
            same(a,b);boolean firstSaw=warning(a.f()),secondSaw=warning(b.f());
            String state=boss(a.f()).toString();
            b.close();await(()->a.f().getBoolean("paused"),a);
            try(Remote rejoin=new Remote(server.port(),1,t1)){
                await(()->stable(a,rejoin),a,rejoin);
                same(a,rejoin);
                check(state.equals(boss(a.f()).toString())&&firstSaw==warning(a.f())
                        &&secondSaw==warning(rejoin.f()),"native phase and warnings unchanged by reconnect");
                if(inWave){
                    for(int i=0;warning(rejoin.f());i++){check(i<100,"actual summon warning resolves");step(a,rejoin,Kind.WAIT,-1);}
                    same(a,rejoin);
                }
            }
            System.out.println("PASS dual TCP native Dwarf King "+(inWave?"wave":"arena entry")+" and reconnect (fixture-assisted)");
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
}
