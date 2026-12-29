package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopFreemanContractSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;

/** Actual native original crown on either seat, actual TCP authority and reconnect. */
public final class CoopFreemanContractNetworkSmoke {
    static JsonValue entity(JsonValue f,int id){
        for(JsonValue e:f.get("entities"))if(e.getInt("id")==id)return e;
        return null;
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        AtomicInteger target=new AtomicInteger();
        CountDownLatch fixtureReady=new CountDownLatch(1);
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-contract-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopFreemanContractSmoke.crownSeed(),seat==0?HeroClass.FREEMAN:HeroClass.WARRIOR,seat==1?HeroClass.FREEMAN:HeroClass.MAGE)){
                    CoopFreemanContractSmoke.crown(r,seat);
                    Rat m=CoopFreemanContractSmoke.target(r,r.party.heroes()[seat]);
                    target.set(m.id());
                    com.shatteredpixel.shatteredpixeldungeon.Dungeon.gold=1000;
                    r.party.refreshVision();fixtureReady.countDown();server.serve(r);
                }
            }catch(Throwable t){failure.set(t);server.close();fixtureReady.countDown();}
        },"contract-authority");
        authority.start();
        // The native D20 route is generated before opening the test clients.
        // Do not burn the wire handshake deadline while CPU-heavy fixtures are still constructing the room.
        if(!fixtureReady.await(60,TimeUnit.SECONDS)||failure.get()!=null){
            server.close();authority.join(5000);throw new AssertionError("native D20 fixture did not initialize",failure.get());
        }
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            await(()->stable(a,b),a,b);
            Remote h=seat==0?a:b,p=seat==0?b:a;
            check(h.f().getInt("armorAbility")==1&&h.f().getBoolean("armorActionAllowed")
                &&p.f().getInt("armorAbility")==0,"only Freeman has the actual contract");
            reachTurn(a,b,1-seat);
            JsonValue m=entity(h.f(),target.get());
            check(m!=null&&m.getBoolean("hostile"),"real native hostile target visible");
            int cell=m.getInt("cell");
            long forged=p.client.submit(Kind.TARGET_ARMOR_ABILITY,cell,0);await(()->p.rejected(forged),a,b);
            reachTurn(a,b,seat);
            long rev=h.f().getLong("revision");
            int id=player(h.f(),seat).getInt("id");
            float charge=h.f().getFloat("armorCharge"),cost=h.f().getFloat("armorChargeUse");
            long seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,cell,0);
            await(()->h.event(id,"TARGET_ARMOR_ABILITY",rev)!=null&&p.event(id,"TARGET_ARMOR_ABILITY",rev)!=null,a,b);
            JsonValue e=h.event(id,"TARGET_ARMOR_ABILITY",rev),other=p.event(id,"TARGET_ARMOR_ABILITY",rev);
            check(e.getLong("actionId")==other.getLong("actionId")&&e.getLong("inputSequence")==seq&&other.getLong("inputSequence")==-1,"one real action, private sequence");
            await(()->stable(a,b),a,b);
            m=entity(h.f(),target.get());
            check(m!=null&&!m.getBoolean("hostile")&&m.getInt("summonOwnerSlot")==seat,"owner retained in actual replicated state");
            check(h.f().getFloat("armorCharge")>=charge-cost-.01f&&h.f().getFloat("armorCharge")<=charge-cost+.41f,"native armor charge");
            check(h.f().getInt("gold")==800&&p.f().getInt("gold")==800,"shared native elite fee");
            h.close();await(()->p.f().getBoolean("paused"),p);
            try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                JsonValue restored=entity(back.f(),target.get());
                check(restored!=null&&!restored.getBoolean("hostile")&&restored.getInt("summonOwnerSlot")==seat,"same owner after actual reconnect");
            }
            System.out.println("PASS native Freeman contract two TCP participants "+seat);
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
}
