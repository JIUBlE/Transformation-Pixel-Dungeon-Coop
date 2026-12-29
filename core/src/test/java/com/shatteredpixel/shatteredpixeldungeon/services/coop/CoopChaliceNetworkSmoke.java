package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Actual native server and two authenticated TCP clients; only fixture is the initial artifact. */
public final class CoopChaliceNetworkSmoke {
    private static JsonValue chalice(Remote r){
        for(JsonValue i:r.f().get("inventory"))if("ChaliceOfBlood".equals(i.getString("knownType","")))return i;
        throw new AssertionError("missing private Chalice");
    }
    private static void due(Remote a,Remote b,int slot)throws Exception{
        await(()->stable(a,b),a,b);
        for(int i=0;a.f().getInt("dueSlot")!=slot&&i<12;i++){
            Remote d=a.f().getInt("dueSlot")==0?a:b;
            int id=player(d.f(),d.client.slot()).getInt("id");long rev=d.f().getLong("revision");
            d.client.submit(Kind.WAIT,-1,0);
            await(()->d.event(id,"WAIT",rev)!=null,a,b);await(()->stable(a,b),a,b);
        }
        check(a.f().getInt("dueSlot")==slot,"requested owner due");
    }
    private static void submit(Remote a,Remote b,int slot,Kind kind,int handle,int amount)throws Exception{
        due(a,b,slot);Remote d=slot==0?a:b,o=slot==0?b:a;
        int id=player(d.f(),slot).getInt("id");long rev=d.f().getLong("revision"),seq=d.client.submit(kind,handle,amount);
        await(()->d.event(id,kind.name(),rev)!=null&&o.event(id,kind.name(),rev)!=null,a,b);
        JsonValue own=d.event(id,kind.name(),rev),other=o.event(id,kind.name(),rev);
        check(own.getLong("actionId")==other.getLong("actionId")&&own.getLong("inputSequence")==seq
                &&other.getLong("inputSequence")==-1&&own.getInt("targetId")==-1&&other.getInt("targetCell")==-1,
                "common action identity, private handle and sequence");
        await(()->stable(a,b),a,b);
    }
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-chalice-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    ChaliceOfBlood c=new ChaliceOfBlood();c.identify(false);
                    check(c.collect(run.party.heroes()[slot].belongings.backpack),"native artifact fixture");
                    run.party.refreshVision();server.serve(run);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"chalice-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            Remote d=slot==0?a:b,o=slot==0?b:a;
            due(a,b,1-slot);
            int handle=chalice(d).getInt("handle");
            check(chalice(d).getInt("chalicePrickMin")==-1,"unequipped not actionable");
            for(JsonValue item:o.f().get("inventory"))check(item.getInt("chalicePrickMin")==-1
                    &&!"ChaliceOfBlood".equals(item.getString("knownType","")),"private artifact and risk never leak");
            long rejected=o.client.submit(Kind.PRICK_CHALICE,handle,0);await(()->o.rejected(rejected),a,b);
            submit(a,b,slot,Kind.EQUIP_ITEM,handle,6);
            check(chalice(d).getInt("chalicePrickMin")==3&&chalice(d).getInt("chalicePrickMax")==7,"exact native +0 owner risk");
            due(a,b,slot);
            int hp=player(d.f(),slot).getInt("hp"),mate=player(d.f(),1-slot).getInt("hp");
            handle=chalice(d).getInt("handle");
            submit(a,b,slot,Kind.PRICK_CHALICE,handle,0);
            check(chalice(d).getInt("displayedLevel")==1&&player(d.f(),slot).getInt("hp")<hp
                    &&player(o.f(),1-slot).getInt("hp")==mate,"only owner pays native price and upgrades");
            due(a,b,slot);
            long stale=d.client.submit(Kind.PRICK_CHALICE,handle,0);await(()->d.rejected(stale),a,b);
            d.close();await(()->o.f().getBoolean("paused"),o);
            try(Remote rejoin=new Remote(server.port(),slot,slot==0?t0:t1)){
                await(()->stable(o,rejoin),o,rejoin);
                check(chalice(rejoin).getInt("displayedLevel")==1&&chalice(rejoin).getInt("chalicePrickMin")==6
                        &&chalice(rejoin).getInt("chalicePrickMax")==10,"private exact level and risk survive reconnect");
            }
            System.out.println("PASS dual TCP Chalice: owner-only risk, equip, native time/damage, stale and foreign rejection, reconnect seat="+slot);
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
}
