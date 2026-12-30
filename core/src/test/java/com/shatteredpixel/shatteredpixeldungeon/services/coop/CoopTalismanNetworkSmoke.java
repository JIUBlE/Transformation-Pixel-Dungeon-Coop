package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopTalismanSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.PrecognitiveEye;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Real authority, controlled scan fixture and authenticated TCP clients in both seat orientations. */
public final class CoopTalismanNetworkSmoke {
    private static JsonValue talisman(Remote r){
        for(JsonValue i:r.f().get("inventory"))if("TalismanOfForesight".equals(i.getString("knownType","")))return i;
        throw new AssertionError("missing talisman");
    }
    private static JsonValue hostile(Remote r,int pos){
        for(JsonValue e:r.f().get("entities"))if(e.getBoolean("hostile")&&e.getInt("cell")==pos)return e;
        return null;
    }
    private static void due(Remote a,Remote b,int slot)throws Exception{
        await(()->stable(a,b),a,b);
        for(int i=0;a.f().getInt("dueSlot")!=slot&&i<20;i++){
            Remote d=a.f().getInt("dueSlot")==0?a:b;
            int id=player(d.f(),d.client.slot()).getInt("id");long rev=d.f().getLong("revision");
            d.client.submit(Kind.WAIT,-1,0);
            await(()->d.event(id,"WAIT",rev)!=null,a,b);await(()->stable(a,b),a,b);
        }
        check(a.f().getInt("dueSlot")==slot,"requested owner due");
    }
    private static void equip(Remote a,Remote b,int slot,int nativeSlot)throws Exception{
        due(a,b,slot);Remote d=slot==0?a:b;
        int id=player(d.f(),slot).getInt("id");long rev=d.f().getLong("revision");
        d.client.submit(Kind.EQUIP_ITEM,talisman(d).getInt("handle"),nativeSlot);
        await(()->d.event(id,"EQUIP_ITEM",rev)!=null,a,b);await(()->stable(a,b),a,b);
    }
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-talisman-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    for(int i=0;i<2;i++){
                        TalismanOfForesight t=new TalismanOfForesight();t.identify(false);t.fillBattleCharge();
                        check(t.collect(run.party.heroes()[i].belongings.backpack),"native talisman fixture");
                    }
                    CoopTalismanSmoke.Fixture fixture=CoopTalismanSmoke.fixture(run,slot);
                    server.serve(run);
                    // Access private memory here on the actual authority thread,
                    // after the two real TCP clients have completed paid scry.
                    CoopTalismanSmoke.verifyPersonalScanMemory(run,slot,fixture);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"talisman-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            Remote d=slot==0?a:b,o=slot==0?b:a;
            due(a,b,slot);
            int src=player(d.f(),slot).getInt("cell"),w=d.f().getInt("width"),dir=src+5,door=src+1,trap=src+3-w,rat=src+3;
            check(talisman(d).getInt("talismanCharge")==100&&talisman(d).getInt("talismanRange")==5
                    &&!talisman(d).getBoolean("talismanScryAllowed")&&hostile(d,rat)==null&&hostile(o,rat)==null,"no unpaid scan or hidden enemy projection");
            equip(a,b,slot,6);equip(a,b,1-slot,5);due(a,b,slot);
            int handle=talisman(d).getInt("handle"),actor=player(d.f(),slot).getInt("id");
            check(talisman(d).getBoolean("talismanScryAllowed")&&talisman(o).getBoolean("talismanScryAllowed"),"actual equipped scans");
            long bad=d.client.submit(Kind.SCRY_TALISMAN,talisman(o).getInt("handle"),dir);await(()->d.rejected(bad),a,b);
            long self=d.client.submit(Kind.SCRY_TALISMAN,handle,src);await(()->d.rejected(self),a,b);
            check(talisman(d).getInt("talismanCharge")==100&&hostile(d,rat)==null,"invalid scans are side-effect free");
            long rev=d.f().getLong("revision"),seq=d.client.submit(Kind.SCRY_TALISMAN,handle,dir);
            await(()->d.event(actor,"SCRY_TALISMAN",rev)!=null&&o.event(actor,"SCRY_TALISMAN",rev)!=null,a,b);
            JsonValue own=d.event(actor,"SCRY_TALISMAN",rev),other=o.event(actor,"SCRY_TALISMAN",rev);
            check(own.getLong("actionId")==other.getLong("actionId")&&own.getLong("inputSequence")==seq
                    &&other.getLong("inputSequence")==-1&&own.getInt("targetId")==-1&&other.getInt("targetId")==-1,"shared receipt, owner input sequence only");
            for(Remote r:new Remote[]{d,o}){
                JsonValue evt=r==d?own:other,trace=evt.get("castTrace");
                String render=r.f().getString("renderFov");
                check(r.f().get("terrain").getInt(door)==Terrain.DOOR&&r.f().get("terrain").getInt(trap)==Terrain.TRAP,
                        "native team map disclosed door and trap");
                check(hostile(r,rat)!=null&&r.f().getString("teamFov").charAt(rat)=='1'
                        &&render.charAt(rat)=='1'&&r.f().getString("personalFov").charAt(rat)==(r==d?'1':'0'),
                        "normal shared render, actual awareness stays owner-only");
                check(trace.size>0&&trace.size%2==0,"actual clipped native ray");
                for(int i=0;i<trace.size;i++)check(render.charAt(trace.getInt(i))=='1',"never leak non-rendered cone path");
                int target=evt.getInt("targetCell");
                check(target==-1||render.charAt(target)=='1',"unseen aiming direction not disclosed");
            }
            check(talisman(d).getInt("talismanCharge")==95&&talisman(d).getInt("displayedLevel")==1
                    &&talisman(d).getInt("talismanRange")==7&&talisman(o).getInt("talismanCharge")==100
                    &&talisman(o).getInt("displayedLevel")==0,"only actual owner charge and experience");
            due(a,b,1-slot);
            JsonValue remoteFoe=hostile(o,rat);int hp=remoteFoe.getInt("hp");
            long remoteAttack=o.client.submit(Kind.ATTACK,remoteFoe.getInt("id"),0);
            await(()->o.rejected(remoteAttack),a,b);
            check(hostile(o,rat).getInt("hp")==hp&&o.f().getString("personalFov").charAt(rat)=='0'
                    &&o.f().getString("renderFov").charAt(rat)=='1',"normal display does not grant actual remote attack authority");
            due(a,b,slot);
            long stale=d.client.submit(Kind.SCRY_TALISMAN,handle,dir);await(()->d.rejected(stale),a,b);
            d.close();await(()->o.f().getBoolean("paused"),o);
            try(Remote rejoin=new Remote(server.port(),slot,slot==0?t0:t1)){
                await(()->stable(o,rejoin),o,rejoin);
                check(talisman(rejoin).getInt("talismanCharge")==95&&rejoin.f().getString("renderFov").charAt(rat)=='1'
                        &&o.f().getString("renderFov").charAt(rat)=='1'
                        &&rejoin.f().getString("personalFov").charAt(rat)=='1'&&o.f().getString("personalFov").charAt(rat)=='0'
                        &&rejoin.f().get("event").get("castTrace").size==0,"native shared renderer and private awareness on reconnect without effect replay");
            }
            System.out.println("PASS dual TCP Talisman exact map, private vision/charge, clipped trace, forged/stale rejection, reconnect seat="+slot);
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }

    /** Real two-client private eye action and zero-time receipt/reconnect. */
    public static final class EyeNetworkSmoke {
        private static JsonValue eye(Remote r){
            for(JsonValue i:r.f().get("inventory"))if("PrecognitiveEye".equals(i.getString("knownType","")))return i;
            throw new AssertionError("missing private eye");
        }
        private static void equipEye(Remote a,Remote b,int slot,int nativeSlot)throws Exception{
            due(a,b,slot);Remote d=slot==0?a:b;
            int id=player(d.f(),slot).getInt("id");long rev=d.f().getLong("revision");
            d.client.submit(Kind.EQUIP_ITEM,eye(d).getInt("handle"),nativeSlot);
            await(()->d.event(id,"EQUIP_ITEM",rev)!=null,a,b);await(()->stable(a,b),a,b);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-eye-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                        for(int i=0;i<2;i++){
                            PrecognitiveEye eye=CoopTalismanSmoke.EyeSmoke.eye(i==slot?1:0);
                            check(eye.collect(run.party.heroes()[i].belongings.backpack),"real eye fixture");
                        }
                        server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"eye-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote d=slot==0?a:b,o=slot==0?b:a;
                due(a,b,slot);
                int actor=player(d.f(),slot).getInt("id");
                check(eye(d).getInt("eyeCharge")==100&&eye(d).getInt("eyeDodges")==-1&&!eye(d).getBoolean("eyeActivateAllowed"),
                        "unequipped private quote");
                equipEye(a,b,slot,6);equipEye(a,b,1-slot,5);due(a,b,slot);
                check(eye(d).getInt("eyeCapacity")==2&&eye(o).getInt("eyeCapacity")==1
                        &&eye(d).getBoolean("eyeActivateAllowed")&&eye(o).getBoolean("eyeActivateAllowed"),"independent capacity");
                int id=eye(d).getInt("handle");
                long bad=d.client.submit(Kind.ACTIVATE_EYE,eye(o).getInt("handle"),0);await(()->d.rejected(bad),a,b);
                long rev=d.f().getLong("revision");float time=d.f().getFloat("time");
                long seq=d.client.submit(Kind.ACTIVATE_EYE,id,0);
                await(()->d.event(actor,"ACTIVATE_EYE",rev)!=null&&o.event(actor,"ACTIVATE_EYE",rev)!=null,a,b);
                JsonValue own=d.event(actor,"ACTIVATE_EYE",rev),other=o.event(actor,"ACTIVATE_EYE",rev);
                check(own.getLong("actionId")==other.getLong("actionId")&&own.getLong("inputSequence")==seq
                        &&other.getLong("inputSequence")==-1&&own.getInt("targetId")==-1&&other.getInt("targetId")==-1
                        &&own.getInt("targetCell")==-1&&other.getInt("targetCell")==-1,"shared redacted receipt");
                check(d.f().getFloat("time")==time&&o.f().getFloat("time")==time&&eye(d).getInt("eyeCharge")==80
                        &&eye(d).getInt("eyeDodges")==1&&eye(o).getInt("eyeCharge")==100&&eye(o).getInt("eyeDodges")==0,"zero-time independent charges");
                due(a,b,slot);
                long stale=d.client.submit(Kind.ACTIVATE_EYE,id,0);await(()->d.rejected(stale),a,b);
                long rev2=d.f().getLong("revision");d.client.submit(Kind.ACTIVATE_EYE,eye(d).getInt("handle"),0);
                await(()->d.event(actor,"ACTIVATE_EYE",rev2)!=null&&o.event(actor,"ACTIVATE_EYE",rev2)!=null,a,b);
                check(eye(d).getInt("eyeCharge")==60&&eye(d).getInt("eyeDodges")==2&&!eye(d).getBoolean("eyeActivateAllowed"),"capacity saturates");
                due(a,b,slot);long full=d.client.submit(Kind.ACTIVATE_EYE,eye(d).getInt("handle"),0);await(()->d.rejected(full),a,b);
                d.close();await(()->o.f().getBoolean("paused"),o);
                try(Remote rejoin=new Remote(server.port(),slot,slot==0?t0:t1)){
                    await(()->stable(o,rejoin),o,rejoin);
                    check(eye(rejoin).getInt("eyeCharge")==60&&eye(rejoin).getInt("eyeDodges")==2
                            &&eye(o).getInt("eyeCharge")==100&&eye(o).getInt("eyeDodges")==0
                            &&rejoin.event(actor,"ACTIVATE_EYE",-1)==null,"private stored dodge reconnect without incremental action replay");
                }
                System.out.println("PASS dual TCP eye private charge/capacity, shared zero-time receipt, forged/stale rejection, reconnect seat="+slot);
            }finally{
                server.close();authority.join(5000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }
}
