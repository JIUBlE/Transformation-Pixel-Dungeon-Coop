package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Actual authority and two authenticated TCP clients. Full charge is a fixture;
 * equip and freeze are real native actions. Unique world generation is unchanged. */
public final class CoopHourglassNetworkSmoke {
    private static JsonValue glass(Remote r){
        for(JsonValue i:r.f().get("inventory"))if("TimekeepersHourglass".equals(i.getString("knownType","")))return i;
        throw new AssertionError("missing private Hourglass");
    }
    private static boolean active(Remote r,int slot){
        for(JsonValue b:player(r.f(),slot).get("buffs"))if("timeFreeze".equals(b.asString()))return true;
        return false;
    }
    private static float remaining(Remote r){
        for(JsonValue b:r.f().get("selfBuffDetails"))
            if(b.getInt("icon")==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.TIME)return b.getFloat("turns");
        return -1;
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
    private static boolean stasis(Remote r,int slot){
        for(JsonValue b:player(r.f(),slot).get("buffs"))if("timeStasis".equals(b.asString()))return true;
        return false;
    }
    private static void testStasis(CoopNativeServer server,Remote a,Remote b,int slot,String token)throws Exception{
        Remote d=slot==0?a:b,o=slot==0?b:a;
        due(a,b,slot);
        check(glass(d).getBoolean("hourglassStasisAllowed")&&glass(o).getBoolean("hourglassStasisAllowed"),"both privately eligible");
        long foreign=d.client.submit(Kind.HOURGLASS_STASIS,glass(o).getInt("handle"),0);
        await(()->d.rejected(foreign),a,b);
        int pos=player(d.f(),slot).getInt("cell"),handle=glass(d).getInt("handle");
        submit(a,b,slot,Kind.HOURGLASS_STASIS,handle,0);
        check(glass(d).getInt("hourglassCharge")==slot+4&&glass(o).getInt("hourglassCharge")==7-slot
                &&stasis(d,slot)&&stasis(o,slot)&&!stasis(o,1-slot)&&!glass(d).getBoolean("hourglassStasisAllowed")
                &&!glass(d).getBoolean("hourglassStopAllowed")&&o.f().getInt("dueSlot")==1-slot
                &&remaining(d)>0&&remaining(o)==-1,"shared stasis, only awake mate due, private duration and cost");
        long forbidden=d.client.submit(Kind.CELL,safeAdjacent(d.f(),slot),0);
        check(forbidden>=0,"wire input attempted while stasis");
        await(()->d.ack(forbidden,false),a,b);
        int cell=safeAdjacent(o.f(),1-slot);check(cell>=0,"awake mate can move");
        int id=player(o.f(),1-slot).getInt("id");long rev=o.f().getLong("revision");float start=o.f().getFloat("time");
        o.client.submit(Kind.CELL,cell,0);
        await(()->d.event(id,"CELL",rev)!=null&&o.event(id,"CELL",rev)!=null,a,b);
        await(()->stable(a,b),a,b);
        check(player(o.f(),slot).getInt("cell")==pos&&player(d.f(),1-slot).getInt("cell")==cell
                &&o.f().getFloat("time")>=start&&stasis(o,slot),"awake mate actual move, frozen character stays still");
        float remain=remaining(d),time=d.f().getFloat("time");int charge=glass(d).getInt("hourglassCharge");
        d.close();await(()->o.f().getBoolean("paused"),o);
        try(Remote rejoin=new Remote(server.port(),slot,token)){
            await(()->stable(rejoin,o),rejoin,o);
            check(stasis(rejoin,slot)&&stasis(o,slot)&&remaining(rejoin)==remain&&glass(rejoin).getInt("hourglassCharge")==charge
                    &&rejoin.f().getFloat("time")==time,"disconnect/reconnect preserves exact active stasis");
            Remote r0=slot==0?rejoin:o,r1=slot==0?o:rejoin;
            for(int i=0;stasis(o,slot);i++){
                check(i<20,"stasis expires through awake mate native action time");
                submit(r0,r1,1-slot,Kind.WAIT,-1,0);
            }
            check(!stasis(rejoin,slot)&&remaining(rejoin)==-1&&o.f().getFloat("time")>time,"both see native expiration");
            due(r0,r1,slot);
            submit(r0,r1,slot,Kind.WAIT,-1,0);
        }
        System.out.println("PASS dual TCP native stasis: private charge/time, forged/controlled rejection, awake moves, same-state reconnect and native expires seat="+slot);
    }
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-hourglass-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    for(int i=0;i<2;i++){
                        TimekeepersHourglass c=new TimekeepersHourglass();c.upgrade(i+1);c.identify(false);c.fillBattleCharge();
                        check(c.collect(run.party.heroes()[i].belongings.backpack),"native artifact fixture");
                    }
                    run.party.refreshVision();server.serve(run);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"hourglass-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            Remote d=slot==0?a:b,o=slot==0?b:a;
            due(a,b,slot);
            check(glass(d).getInt("hourglassCharge")==slot+6&&glass(o).getInt("hourglassCharge")==7-slot
                    &&!glass(d).getBoolean("hourglassFreezeAllowed")&&!glass(o).getBoolean("hourglassFreezeAllowed")
                    &&glass(d).getInt("handle")!=glass(o).getInt("handle"),"private native charge, unequipped blocked");
            submit(a,b,slot,Kind.EQUIP_ITEM,glass(d).getInt("handle"),6);
            submit(a,b,1-slot,Kind.EQUIP_ITEM,glass(o).getInt("handle"),5);
            check(glass(d).getBoolean("hourglassFreezeAllowed")&&glass(o).getBoolean("hourglassFreezeAllowed"),"both equipped");
            if(args.length>1&&args[1].equals("stasis")){testStasis(server,a,b,slot,slot==0?t0:t1);return;}
            due(a,b,slot);
            long foreign=d.client.submit(Kind.HOURGLASS_FREEZE,glass(o).getInt("handle"),0);
            await(()->d.rejected(foreign),a,b);
            int handle=glass(d).getInt("handle");
            float time=d.f().getFloat("decisionTime"),mateTime=player(d.f(),1-slot).getFloat("nextTime");
            int mateCell=player(d.f(),1-slot).getInt("cell"),mateHP=player(d.f(),1-slot).getInt("hp");
            submit(a,b,slot,Kind.HOURGLASS_FREEZE,handle,0);
            check(glass(d).getInt("hourglassCharge")==slot+5&&glass(o).getInt("hourglassCharge")==7-slot
                    &&active(a,slot)&&active(b,slot)&&!active(a,1-slot)
                    &&glass(d).getBoolean("hourglassStopAllowed")&&!glass(d).getBoolean("hourglassFreezeAllowed")
                    &&d.f().getFloat("time")==time&&"COMBAT".equals(a.f().getString("mode")),"zero-time owner freeze and shared public status");
            long stale=d.client.submit(Kind.HOURGLASS_STOP,handle,0);await(()->d.rejected(stale),a,b);
            int cell=safeAdjacent(d.f(),slot);check(cell>=0,"safe native adjacent tile");
            int actor=player(d.f(),slot).getInt("id");long rev=d.f().getLong("revision");
            d.client.submit(Kind.CELL,cell,0);
            await(()->d.event(actor,"CELL",rev)!=null&&o.event(actor,"CELL",rev)!=null,a,b);
            await(()->stable(a,b),a,b);
            check(player(a.f(),slot).getInt("cell")==cell&&player(b.f(),slot).getInt("cell")==cell
                    &&d.f().getFloat("time")==time&&player(d.f(),1-slot).getFloat("nextTime")==mateTime
                    &&player(d.f(),1-slot).getInt("cell")==mateCell&&player(d.f(),1-slot).getInt("hp")==mateHP,
                    "real move frozen, teammate and world clock unchanged on both clients");
            int charge=glass(d).getInt("hourglassCharge");float remaining=remaining(d);
            check(remaining>0&&remaining(o)==-1,"only owner receives exact timed HUD detail");
            d.close();await(()->o.f().getBoolean("paused"),o);
            try(Remote rejoin=new Remote(server.port(),slot,slot==0?t0:t1)){
                await(()->stable(o,rejoin),o,rejoin);
                check(glass(rejoin).getInt("hourglassCharge")==charge&&remaining(rejoin)==remaining
                        &&active(rejoin,slot)&&active(o,slot)&&rejoin.f().getFloat("time")==time,"exact freeze reconnect");
                Remote r0=slot==0?rejoin:o,r1=slot==0?o:rejoin;
                submit(r0,r1,slot,Kind.HOURGLASS_STOP,glass(rejoin).getInt("handle"),0);
                check(!active(rejoin,slot)&&!active(o,slot)&&remaining(rejoin)==-1,"both see actual stop with private details cleared");
            }
            System.out.println("PASS dual TCP native Hourglass: private charge, zero-time movement, shared status, foreign/stale rejection, exact reconnect and stop seat="+slot);
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
}
