package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopDamageGearSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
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

    /** Two genuine authenticated sockets exercising the native non-targeted gas crown. */
    public static final class GasCrownNetworkSmoke {
        private static JsonValue entityAt(JsonValue frame,int cell){
            for(JsonValue e:frame.get("entities"))if(e.getInt("cell")==cell)return e;
            throw new AssertionError("missing visible native actor at "+cell);
        }
        private static boolean hasBuff(JsonValue e,String type){
            for(JsonValue name:e.get("buffs"))if(type.equals(name.asString()))return true;
            return false;
        }
        private static boolean hazard(JsonValue frame,int cell){
            JsonValue hz=frame.get("hazards");
            for(int i=0;i<hz.size;i+=2)if(hz.getInt(i)==cell&&(hz.getInt(i+1)&4)!=0)return true;
            return false;
        }
        private static JsonValue receipt(Remote a,Remote b,int seat,Kind kind,int cell,int quantity)throws Exception{
            reachTurn(a,b,seat);Remote h=seat==0?a:b,p=seat==0?b:a;
            JsonValue frame=h.f();int id=player(frame,seat).getInt("id");long rev=frame.getLong("revision");
            long seq=h.client.submit(kind,cell,quantity);
            await(()->FractionalClockNetworkSmoke.receipt(h,id,kind,rev)!=null
                    &&FractionalClockNetworkSmoke.receipt(p,id,kind,rev)!=null,a,b);
            JsonValue actual=FractionalClockNetworkSmoke.receipt(h,id,kind,rev);
            JsonValue seen=FractionalClockNetworkSmoke.receipt(p,id,kind,rev);
            FractionalClockNetworkSmoke.checkViews(actual,seen);
            check(actual.get("event").getLong("inputSequence")==seq&&seen.get("event").getLong("inputSequence")==-1,
                    "actual native action and private input receipt "+kind);
            await(()->stable(a,b),a,b);return actual;
        }
        private static JsonValue delayed(Remote r,int first,int second,int expected,long after){
            for(JsonValue frame:r.packets)if("frame".equals(frame.getString("type"))&&frame.getLong("revision")>after){
                boolean a=false,b=false;
                for(JsonValue e:frame.get("entities")){
                    if(e.getInt("cell")==first&&e.getInt("hp")==expected)a=true;
                    if(e.getInt("cell")==second&&e.getInt("hp")==expected)b=true;
                }
                if(a&&b)return frame;
            }
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>1&&"actual".equals(args[1]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<CoopDamageGearSmoke.GasCrownSmoke.Fixture> fixture=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-gas-crown-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual?HeroClass.DM400:HeroClass.WARRIOR,actual?HeroClass.DM400:HeroClass.MAGE)){
                        fixture.set(CoopDamageGearSmoke.GasCrownSmoke.fixture(r,seat,actual));
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable ex){failure.set(ex);server.close();ready.countDown();}
            },"native-gas-crown-authority");authority.start();
            if(!ready.await(60,java.util.concurrent.TimeUnit.SECONDS)||failure.get()!=null){
                server.close();authority.join(10000);throw new AssertionError("native gas fixture failed before TCP",failure.get());
            }
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote own=seat==0?a:b,peer=seat==0?b:a;
                CoopDamageGearSmoke.GasCrownSmoke.Fixture f=fixture.get();
                receipt(a,b,seat,Kind.CHOOSE_ARMOR_ABILITY,2,0);
                check(own.f().getInt("armorAbility")==2&&peer.f().getInt("armorAbility")==0
                        &&!own.f().getBoolean("armorTargeting"),"actual original owner's untargeted crown");
                for(int n=0;n<2;n++)receipt(a,b,seat,Kind.UPGRADE_TALENT,Talent.OVER_TIME.ordinal()+1,n);
                for(int n=0;n<3;n++)receipt(a,b,seat,Kind.UPGRADE_TALENT,Talent.DEADLY_GAS.ordinal()+1,n);
                for(int n=0;n<2;n++)receipt(a,b,seat,Kind.UPGRADE_TALENT,Talent.DISCHARGE_HAPPY.ordinal()+1,n);
                receipt(a,b,seat,Kind.UPGRADE_TALENT,Talent.HEROIC_ENERGY.ordinal()+1,0);
                reachTurn(a,b,1-seat);
                long denied=peer.client.submit(Kind.ACTIVATE_ARMOR_ABILITY,-1,0);
                await(()->peer.rejected(denied)||peer.ack(denied,false),a,b);
                reachTurn(a,b,seat);
                JsonValue start=own.f();int actor=player(start,seat).getInt("id");
                check(start.getBoolean("armorActionAllowed")&&!peer.f().getBoolean("armorActionAllowed")
                        &&hasBuff(player(start,seat),"Weakness")&&hasBuff(player(start,1-seat),"Weakness"),
                        "individual crown action permission and personal negative effects");
                float charge=start.getFloat("armorCharge"),cost=start.getFloat("armorChargeUse"),
                        clock=player(start,seat).getFloat("nextTime"),other=player(start,1-seat).getFloat("nextTime");
                int hp=player(start,seat).getInt("hp"),peerHP=player(start,1-seat).getInt("hp"),droneHP=entityAt(start,f.drone).getInt("hp");
                long output=player(start,seat).get("runCombat").getLong("dealt"),
                        peerOutput=player(start,1-seat).get("runCombat").getLong("dealt");
                long before=start.getLong("revision"),seq=own.client.submit(Kind.ACTIVATE_ARMOR_ABILITY,-1,0);
                await(()->FractionalClockNetworkSmoke.receipt(own,actor,Kind.ACTIVATE_ARMOR_ABILITY,before)!=null
                        &&FractionalClockNetworkSmoke.receipt(peer,actor,Kind.ACTIVATE_ARMOR_ABILITY,before)!=null,a,b);
                JsonValue cast=FractionalClockNetworkSmoke.receipt(own,actor,Kind.ACTIVATE_ARMOR_ABILITY,before),
                        seen=FractionalClockNetworkSmoke.receipt(peer,actor,Kind.ACTIVATE_ARMOR_ABILITY,before);
                FractionalClockNetworkSmoke.checkViews(cast,seen);
                check(Math.abs(cost-35f*.88f)<.001f&&Math.abs(cast.getFloat("armorCharge")-(charge-cost))<.001f
                        &&Math.abs(player(cast,seat).getFloat("nextTime")-clock-1)<.001f
                        &&player(cast,1-seat).getFloat("nextTime")==other
                        &&!hasBuff(player(cast,seat),"Weakness")&&hasBuff(player(cast,seat),"Haste")
                        &&hasBuff(player(seen,1-seat),"Weakness")&&!hasBuff(player(seen,1-seat),"Haste"),
                        "exact native charge, private purge, haste and one owner turn");
                check(cast.get("event").getLong("inputSequence")==seq&&seen.get("event").getLong("inputSequence")==-1
                        &&cast.get("event").getInt("targetId")==-1&&seen.get("event").getInt("targetId")==-1
                        &&hazard(cast,f.first)&&hazard(cast,f.second)&&hazard(seen,f.first)&&!hazard(seen,f.hidden),
                        "shared true visible gas, no unseen peer-only target and private receipt");
                for(JsonValue frame:new JsonValue[]{cast,seen}){
                    JsonValue trace=frame.get("event").get("castTrace");
                    check(trace.size>0,"native gas cast animation trace");
                    for(JsonValue q:trace)check(q.asInt()!=f.hidden&&q.asInt()!=f.invisible,"no ineligible target information");
                }
                long castRev=cast.getLong("revision");int expected=100-f.baseDamage-3;
                for(int i=0;i<24&&(delayed(own,f.first,f.second,expected,castRev)==null
                        ||delayed(peer,f.first,f.second,expected,castRev)==null);i++){
                    await(()->stable(a,b),a,b);
                    int due=own.f().getInt("dueSlot");receipt(a,b,due,Kind.WAIT,-1,0);
                }
                await(()->delayed(own,f.first,f.second,expected,castRev)!=null
                        &&delayed(peer,f.first,f.second,expected,castRev)!=null,a,b);
                JsonValue hit=delayed(own,f.first,f.second,expected,castRev),peerHit=delayed(peer,f.first,f.second,expected,castRev);
                FractionalClockNetworkSmoke.checkViews(hit,peerHit);
                check(player(hit,seat).get("runCombat").getLong("dealt")-output==2*(f.baseDamage+3)
                        &&player(hit,1-seat).get("runCombat").getLong("dealt")==peerOutput
                        &&player(hit,seat).getInt("hp")==hp&&player(hit,1-seat).getInt("hp")==peerHP
                        &&entityAt(hit,f.drone).getInt("hp")==droneHP,
                        "real delayed gas physical damage, exact owner output and native hero/drone immunity");
                own.close();await(()->peer.f().getBoolean("paused"),peer);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(peer,back),peer,back);
                    check(back.f().getInt("armorAbility")==2&&player(back.f(),seat).get("runCombat").getLong("dealt")>=output+2*(f.baseDamage+3),
                            "real reconnect retains owner's ability and delayed combat state");
                }
                System.out.println("PASS actual dual TCP DM400 Discharge_Gas seat="+seat);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    public static final class DM400ArmorNetworkSmoke {
        static JsonValue cast(Remote a,Remote b,int slot,float duration,float cost,String buff)throws Exception{
            reachTurn(a,b,slot);Remote owner=slot==0?a:b;JsonValue before=owner.f();
            float t=player(before,slot).getFloat("nextTime"),peer=player(before,1-slot).getFloat("nextTime"),charge=before.getFloat("armorCharge");
            check(before.getBoolean("armorActionAllowed")&&!before.getBoolean("armorTargeting")&&before.getFloat("armorChargeUse")==cost,"native ability available at correct cost");
            JsonValue after=GasCrownNetworkSmoke.receipt(a,b,slot,Kind.ACTIVATE_ARMOR_ABILITY,-1,0);
            check(Math.abs(player(after,slot).getFloat("nextTime")-t-duration)<.001f&&player(after,1-slot).getFloat("nextTime")==peer
                    &&Math.abs(after.getFloat("armorCharge")-charge+cost)<.001f&&GasCrownNetworkSmoke.hasBuff(player(after,slot),buff)
                    &&!GasCrownNetworkSmoke.hasBuff(player(after,1-slot),buff),"exact authority clock, charge and private buff "+buff);
            return after;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-dm-native-armor-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.DM400,HeroClass.DM400)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDamageGearSmoke.DM400ArmorSmoke.fixture(r,seat);
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDamageGearSmoke.DM400ArmorSmoke.choices(r,seat);
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"native-dm400-armor-authority");authority.start();
            check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual authority ready");
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                await(()->stable(a,b),a,b);Remote own=seat==0?a:b,peer=seat==0?b:a;
                check(own.f().getInt("armorAbility")==1&&peer.f().getInt("armorAbility")==3,"actual native crown choices reached separate clients");
                JsonValue routine=cast(a,b,seat,4,50,"OverLoad");float until=player(routine,seat).getFloat("nextTime");
                JsonValue honey=cast(a,b,1-seat,1,90,"HoneyCombBuff");
                check(player(honey,seat).getFloat("nextTime")==until,"long-action next decision fixed despite teammate cast");
                reachTurn(a,b,1-seat);
                JsonValue wait=GasCrownNetworkSmoke.receipt(a,b,1-seat,Kind.WAIT,-1,0);
                check(player(wait,seat).getFloat("nextTime")==until,"teammate independently commits another real action during Routine");
                own.close();await(()->peer.f().getBoolean("paused",false),peer);
                try(Remote reconnect=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(peer,reconnect),peer,reconnect);
                    check(reconnect.f().getInt("armorAbility")==1&&peer.f().getInt("armorAbility")==3
                            &&GasCrownNetworkSmoke.hasBuff(player(reconnect.f(),seat),"OverLoad")
                            &&GasCrownNetworkSmoke.hasBuff(player(peer.f(),1-seat),"HoneyCombBuff"),"reconnected private and shared original status");
                }
                System.out.println("PASS actual dual TCP Routine long-action and independent HoneyComb cast/reconnect seat="+seat);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("native authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }
}
