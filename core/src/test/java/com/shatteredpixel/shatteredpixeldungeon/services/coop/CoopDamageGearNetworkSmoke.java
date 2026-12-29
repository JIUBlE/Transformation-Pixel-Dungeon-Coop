package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopDamageGearSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Two independent real wire clients; DM400 fixture does not open the class. */
public final class CoopDamageGearNetworkSmoke {
    private static JsonValue gear(Remote r){
        for(JsonValue v:r.f().get("inventory"))if("DamageGear".equals(v.getString("knownType","")))return v;
        return null;
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-gear-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    CoopDamageGearSmoke.fixture(r,seat);server.serve(r);
                }
            }catch(Throwable ex){failure.set(ex);server.close();}
        },"repair-gear-authority");authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            Remote owner=seat==0?a:b,peer=seat==0?b:a;
            reachTurn(a,b,seat);
            JsonValue own=gear(owner),foreign=gear(peer);
            check(own!=null&&foreign!=null&&own.getBoolean("damageGearFixAllowed")
                    &&foreign.getBoolean("damageGearFixAllowed")&&own.getInt("handle")!=foreign.getInt("handle"),"private inventory permission and handles");
            long wrong=owner.client.submit(Kind.FIX_DAMAGE_GEAR,foreign.getInt("handle"),0);
            await(()->owner.rejected(wrong)||owner.ack(wrong,false),a,b);
            reachTurn(a,b,seat);
            JsonValue start=owner.f();int actor=player(start,seat).getInt("id");
            int h=player(start,seat).getInt("hp"),p=player(start,1-seat).getInt("hp");
            float due=player(start,seat).getFloat("nextTime"),other=player(start,1-seat).getFloat("nextTime");
            long rev=start.getLong("revision");
            int oldHandle=gear(owner).getInt("handle");
            long seq=owner.client.submit(Kind.FIX_DAMAGE_GEAR,oldHandle,0);
            await(()->FractionalClockNetworkSmoke.receipt(owner,actor,Kind.FIX_DAMAGE_GEAR,rev)!=null
                    &&FractionalClockNetworkSmoke.receipt(peer,actor,Kind.FIX_DAMAGE_GEAR,rev)!=null,a,b);
            JsonValue committed=FractionalClockNetworkSmoke.receipt(owner,actor,Kind.FIX_DAMAGE_GEAR,rev);
            JsonValue seen=FractionalClockNetworkSmoke.receipt(peer,actor,Kind.FIX_DAMAGE_GEAR,rev);
            FractionalClockNetworkSmoke.checkViews(committed,seen);
            JsonValue ownEvent=committed.get("event"),peerEvent=seen.get("event");
            check(ownEvent.getLong("actionId")==peerEvent.getLong("actionId")&&ownEvent.getLong("inputSequence")==seq
                    &&peerEvent.getLong("inputSequence")==-1&&ownEvent.getInt("targetId")==-1&&peerEvent.getInt("targetId")==-1
                    &&ownEvent.getInt("targetCell")==-1&&peerEvent.getInt("targetCell")==-1,"same native action; handle and peer sequence private");
            check(Math.abs(player(committed,seat).getFloat("nextTime")-due-1f)<.001f
                    &&player(committed,1-seat).getFloat("nextTime")==other
                    &&player(committed,seat).getInt("hp")==h+3&&player(committed,1-seat).getInt("hp")==p,
                    "native repair healing and actor-specific time");
            await(()->stable(a,b),a,b);
            check(gear(owner).getInt("quantity")==1&&gear(owner).getFloat("missileDurability")==100f
                    &&gear(peer).getInt("quantity")==2&&gear(peer).getFloat("missileDurability")==41f,"physical owner reset; peer untouched");
            owner.close();await(()->peer.f().getBoolean("paused"),peer);
            try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                await(()->stable(peer,back),peer,back);
                check(gear(back).getInt("quantity")==1&&gear(back).getFloat("missileDurability")==100f
                        &&gear(back).getBoolean("damageGearFixAllowed")&&gear(peer).getInt("quantity")==2,
                        "reconnect retains actual consumed stack and personal permission");
            }
            System.out.println("PASS dual TCP native DamageGear repair and reconnect seat="+seat);
        }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
    }
}
