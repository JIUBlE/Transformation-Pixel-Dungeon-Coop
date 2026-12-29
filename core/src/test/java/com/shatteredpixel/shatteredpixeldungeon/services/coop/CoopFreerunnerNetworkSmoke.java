package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopFreerunnerSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;

/** Two real TCP clients against a native unlocked Rogue, not a simulated turn engine. */
public final class CoopFreerunnerNetworkSmoke {
    static void due(Remote a,Remote b,int slot)throws Exception{
        await(()->stable(a,b),a,b);
        for(int i=0;a.f().getInt("dueSlot")!=slot&&i<12;i++){
            Remote d=a.f().getInt("dueSlot")==0?a:b;
            int id=player(d.f(),d.client.slot()).getInt("id");long rev=d.f().getLong("revision");
            d.client.submit(Kind.WAIT,-1,0);
            await(()->d.event(id,"WAIT",rev)!=null,a,b);await(()->stable(a,b),a,b);
        }
        check(a.f().getInt("dueSlot")==slot,"requested seat due");
    }
    private static JsonValue talent(Remote r,Talent t){
        for(JsonValue row:r.f().get("talents"))if(row.getInt("id")==t.ordinal()+1)return row;
        return null;
    }
    private static JsonValue prism(Remote r){
        for(JsonValue row:r.f().get("inventory"))if("MetamorphosisPrism".equals(row.getString("knownType","")))return row;
        return null;
    }
    private static void prismLayout(Remote h,Remote p){
        for(int i=0;i<3;i++){
            Talent old=CoopFreerunnerSmoke.PrismSmoke.OLD[i],next=CoopFreerunnerSmoke.PrismSmoke.NEW[i];
            check(talent(h,old)==null&&talent(h,next).getInt("rank")==CoopFreerunnerSmoke.PrismSmoke.RANK[i]
                    &&talent(p,next)==null,"one seat's private six-choice layout and exact preserved rank");
        }
        check(prism(h)==null&&prism(p)==null,"each physical prism consumed exactly once");
    }
    private static void replacePrisms(Remote a,Remote b,int seat)throws Exception{
        Remote h=seat==0?a:b,p=seat==0?b:a;
        for(int i=0;i<3;i++){
            Talent old=CoopFreerunnerSmoke.PrismSmoke.OLD[i],next=CoopFreerunnerSmoke.PrismSmoke.NEW[i];
            int rank=CoopFreerunnerSmoke.PrismSmoke.RANK[i];
            int handle=prism(h).getInt("handle"),code=CoopRogueSmoke.AssassinSmoke.code(old,next,rank);
            check(prism(h).getInt("quantity")==3-i&&talent(h,old).getInt("rank")==rank,"exact owned physical source and native rank");
            if(i==0){
                due(a,b,1-seat);long forged=p.client.submit(Kind.SUBCLASS_PRISM,handle,code);
                await(()->p.rejected(forged),a,b);
            }
            due(a,b,seat);
            int id=player(h.f(),seat).getInt("id");long rev=h.f().getLong("revision");
            long seq=h.client.submit(Kind.SUBCLASS_PRISM,handle,code);
            await(()->h.event(id,"SUBCLASS_PRISM",rev)!=null&&p.event(id,"SUBCLASS_PRISM",rev)!=null,a,b);
            JsonValue own=h.event(id,"SUBCLASS_PRISM",rev),other=p.event(id,"SUBCLASS_PRISM",rev);
            check(own.getLong("actionId")==other.getLong("actionId")&&own.getLong("inputSequence")==seq
                    &&other.getLong("inputSequence")==-1&&own.getInt("targetId")==-1&&other.getInt("targetId")==-1,"private physical source and replacement never published");
            await(()->stable(a,b),a,b);
            check(talent(h,old)==null&&talent(h,next).getInt("rank")==rank&&talent(p,next)==null,"actual TCP replacement");
        }
        prismLayout(h,p);
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);
        boolean replacements=args.length>1&&"prism".equals(args[1]);
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-freerun-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(CoopTenguSmoke.MasterySmoke.tenguSeed(),
                        seat==0?HeroClass.ROGUE:HeroClass.WARRIOR,seat==1?HeroClass.ROGUE:HeroClass.WARRIOR)){
                    if(replacements)CoopFreerunnerSmoke.PrismSmoke.fixture(run,seat);
                    else CoopFreerunnerSmoke.unlock(run,seat);
                    CoopFreerunnerSmoke.startMomentum(run,seat);
                    run.party.refreshVision();server.serve(run);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"freerun-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            due(a,b,seat);Remote h=seat==0?a:b,p=seat==0?b:a;
            if(replacements){
                replacePrisms(a,b,seat);
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote rejoin=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(seat==0?rejoin:p,seat==0?p:rejoin),p,rejoin);
                    prismLayout(rejoin,p);
                }
                System.out.println("PASS native Freerunner three authenticated TCP prism replacements, private layout and reconnect: "+seat);
                return;
            }
            check(h.f().getBoolean("freerunAllowed")&&h.f().getInt("momentumStacks")>0
                    &&p.f().getInt("momentumStacks")==0&&!p.f().getBoolean("freerunAllowed"),"private ready and momentum");
            int id=player(h.f(),seat).getInt("id");int stacks=h.f().getInt("momentumStacks");
            long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.ACTIVATE_FREERUN,-1,0);
            await(()->h.event(id,"ACTIVATE_FREERUN",rev)!=null&&p.event(id,"ACTIVATE_FREERUN",rev)!=null,a,b);
            JsonValue own=h.event(id,"ACTIVATE_FREERUN",rev),peer=p.event(id,"ACTIVATE_FREERUN",rev);
            check(own.getLong("actionId")==peer.getLong("actionId")&&own.getLong("inputSequence")==seq
                    &&peer.getLong("inputSequence")==-1,"single replicated native activation and private seq");
            await(()->stable(a,b),a,b);
            check(h.f().getInt("freerunTurns")==2*stacks&&h.f().getInt("freerunCooldown")==10+4*stacks
                    &&p.f().getInt("freerunTurns")==0&&!h.f().getBoolean("freerunAllowed"),"running state only belongs to owner");
            long replay=h.client.submit(Kind.ACTIVATE_FREERUN,-1,0);await(()->h.rejected(replay),a,b);
            due(a,b,1-seat);
            long forged=p.client.submit(Kind.ACTIVATE_FREERUN,-1,0);await(()->p.rejected(forged),a,b);
            int running=h.f().getInt("freerunTurns");
            h.close();await(()->p.f().getBoolean("paused"),p);
            try(Remote rejoin=new Remote(server.port(),seat,seat==0?t0:t1)){
                await(()->stable(seat==0?rejoin:p,seat==0?p:rejoin),p,rejoin);
                check(rejoin.f().getInt("freerunTurns")==running&&p.f().getInt("freerunTurns")==0,"native running state persists after reconnect");
            }
            System.out.println("PASS native Freerunner two TCP seats, private state and reconnect: "+seat);
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
}
