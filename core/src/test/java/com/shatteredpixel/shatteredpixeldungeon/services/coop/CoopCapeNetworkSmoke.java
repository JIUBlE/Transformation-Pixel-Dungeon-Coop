package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CapeOfThorns;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Actual authority and two authenticated TCP clients. Full charge is a fixture;
 * equip and release are real native actions. Unique world generation is unchanged. */
public final class CoopCapeNetworkSmoke {
    private static JsonValue cape(Remote r){
        for(JsonValue i:r.f().get("inventory"))if("CapeOfThorns".equals(i.getString("knownType","")))return i;
        throw new AssertionError("missing private Cape");
    }
    private static boolean active(Remote r,int slot){
        for(JsonValue b:player(r.f(),slot).get("buffs"))if("ThornsEffect".equals(b.asString()))return true;
        return false;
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
                "shared receipt without private handle/sequence");
        await(()->stable(a,b),a,b);
    }
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-cape-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    for(int i=0;i<2;i++){
                        CapeOfThorns c=new CapeOfThorns();c.level(i+2);c.identify(false);c.fillBattleCharge();
                        check(c.collect(run.party.heroes()[i].belongings.backpack),"native artifact fixture");
                    }
                    run.party.refreshVision();server.serve(run);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"cape-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            Remote d=slot==0?a:b,o=slot==0?b:a;
            due(a,b,slot);
            check(cape(d).getInt("capeCharge")==100&&cape(o).getInt("capeCharge")==100
                    &&!cape(d).getBoolean("capeReleaseAllowed")&&!cape(o).getBoolean("capeReleaseAllowed")
                    &&cape(d).getInt("handle")!=cape(o).getInt("handle"),"private full charge, unequipped blocked");
            submit(a,b,slot,Kind.EQUIP_ITEM,cape(d).getInt("handle"),6);
            submit(a,b,1-slot,Kind.EQUIP_ITEM,cape(o).getInt("handle"),5);
            check(cape(d).getBoolean("capeReleaseAllowed")&&cape(o).getBoolean("capeReleaseAllowed"),"both original equipped actions");
            due(a,b,slot);
            long foreign=d.client.submit(Kind.RELEASE_CAPE,cape(o).getInt("handle"),0);await(()->d.rejected(foreign),a,b);
            int handle=cape(d).getInt("handle");
            submit(a,b,slot,Kind.RELEASE_CAPE,handle,0);
            check(cape(d).getInt("capeCharge")==0&&cape(o).getInt("capeCharge")==100
                    &&active(a,slot)&&active(b,slot)&&!active(a,1-slot),"only releasing owner consumes charge, both see effect");
            due(a,b,slot);
            long stale=d.client.submit(Kind.RELEASE_CAPE,handle,0);await(()->d.rejected(stale),a,b);
            long empty=d.client.submit(Kind.RELEASE_CAPE,cape(d).getInt("handle"),0);await(()->d.rejected(empty),a,b);
            submit(a,b,1-slot,Kind.RELEASE_CAPE,cape(o).getInt("handle"),0);
            check(active(a,0)&&active(a,1)&&active(b,0)&&active(b,1)&&cape(o).getInt("capeCharge")==0,"independent simultaneous effects");
            d.close();await(()->o.f().getBoolean("paused"),o);
            try(Remote rejoin=new Remote(server.port(),slot,slot==0?t0:t1)){
                await(()->stable(o,rejoin),o,rejoin);
                check(cape(rejoin).getInt("capeCharge")==0&&!cape(rejoin).getBoolean("capeReleaseAllowed")
                        &&active(rejoin,0)&&active(rejoin,1),"owner charge and both public effects after reconnect");
            }
            System.out.println("PASS dual TCP native Cape: private charge, native equip/release, shared effects, foreign/stale/empty rejection and reconnect seat="+slot);
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
}
