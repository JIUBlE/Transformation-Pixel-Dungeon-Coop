package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopArmbandSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopArmbandSmoke.CoopArmbandShopSmoke;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.watabou.utils.Random;

/** Real authority, real enemy loot fixture and authenticated TCP clients in both seat orientations. */
public final class CoopArmbandNetworkSmoke {
    private static JsonValue armband(Remote r){
        for(JsonValue i:r.f().get("inventory"))if("MasterThievesArmband".equals(i.getString("knownType","")))return i;
        throw new AssertionError("missing armband");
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
        d.client.submit(Kind.EQUIP_ITEM,armband(d).getInt("handle"),nativeSlot);
        await(()->d.event(id,"EQUIP_ITEM",rev)!=null,a,b);await(()->stable(a,b),a,b);
    }

    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-armband-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    for(int i=0;i<2;i++){
                        MasterThievesArmband item=CoopArmbandSmoke.band(i==slot?10:0);
                        check(item.collect(run.party.heroes()[i].belongings.backpack),"native armband fixture");
                    }
                    CoopArmbandSmoke.fixture(run,slot);server.serve(run);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"armband-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            Remote d=slot==0?a:b,o=slot==0?b:a;
            due(a,b,slot);
            int src=player(d.f(),slot).getInt("cell"),target=src+1;
            check(armband(d).getInt("armbandCharge")==10&&armband(d).getInt("armbandMaxCharge")==10
                    &&armband(o).getInt("armbandCharge")==5&&!armband(d).getBoolean("armbandStealAllowed"),"private identified meters and no unequipped action");
            equip(a,b,slot,6);equip(a,b,1-slot,5);due(a,b,slot);
            int handle=armband(d).getInt("handle"),actor=player(d.f(),slot).getInt("id");
            check(armband(d).getBoolean("armbandStealAllowed")&&armband(o).getBoolean("armbandStealAllowed")
                    &&hostile(d,target)!=null&&hostile(o,target)!=null,"equipped owners and disclosed target");
            long forged=d.client.submit(Kind.STEAL_ENEMY,armband(o).getInt("handle"),target);await(()->d.rejected(forged),a,b);
            long self=d.client.submit(Kind.STEAL_ENEMY,handle,src);await(()->d.rejected(self),a,b);
            int gold=d.f().getInt("gold");
            long rev=d.f().getLong("revision"),seq=d.client.submit(Kind.STEAL_ENEMY,handle,target);
            await(()->d.event(actor,"STEAL_ENEMY",rev)!=null&&o.event(actor,"STEAL_ENEMY",rev)!=null,a,b);
            JsonValue own=d.event(actor,"STEAL_ENEMY",rev),other=o.event(actor,"STEAL_ENEMY",rev);
            check(own.getLong("actionId")==other.getLong("actionId")&&own.getLong("inputSequence")==seq
                    &&other.getLong("inputSequence")==-1&&own.getInt("targetId")==-1&&other.getInt("targetId")==-1
                    &&own.getInt("targetCell")==target&&other.getInt("targetCell")==target,"shared action receipt, no private handle/sequence disclosure");
            await(()->stable(a,b),a,b);
            check(d.f().getInt("gold")>gold&&d.f().getInt("gold")==o.f().getInt("gold")
                    &&armband(d).getInt("armbandCharge")==9&&armband(o).getInt("armbandCharge")==5,"one shared gold gain, distinct personal charge");
            gold=d.f().getInt("gold");
            due(a,b,slot);
            long stale=d.client.submit(Kind.STEAL_ENEMY,handle,target);await(()->d.rejected(stale),a,b);
            due(a,b,1-slot);
            int mateActor=player(o.f(),1-slot).getInt("id");long nextRev=o.f().getLong("revision");
            o.client.submit(Kind.STEAL_ENEMY,armband(o).getInt("handle"),target);
            await(()->o.event(mateActor,"STEAL_ENEMY",nextRev)!=null,a,b);
            await(()->stable(a,b),a,b);
            check(d.f().getInt("gold")==gold&&o.f().getInt("gold")==gold&&armband(o).getInt("armbandCharge")==4
                    &&armband(d).getInt("armbandCharge")==9,"second seat cannot reroll shared enemy");
            d.close();await(()->o.f().getBoolean("paused"),o);
            try(Remote rejoin=new Remote(server.port(),slot,slot==0?t0:t1)){
                await(()->stable(o,rejoin),o,rejoin);
                check(armband(rejoin).getInt("armbandCharge")==9&&armband(o).getInt("armbandCharge")==4,"reconnect preserves owner meter");
            }
            System.out.println("PASS dual TCP armband owner action, shared reward, stale/forged rejection, reconnect seat="+slot);
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }

    /** Actual D6 authority and two authenticated clients. Separate success/failure
     * processes avoid any dependence on test ordering or static runtime state. */
    public static final class CoopArmbandShopNetworkSmoke {
        private static JsonValue band(Remote r){
            for(JsonValue i:r.f().get("inventory"))if("MasterThievesArmband".equals(i.getString("knownType","")))return i;
            throw new AssertionError("missing armband");
        }
        private static JsonValue offer(Remote r,int id){
            for(JsonValue i:r.f().get("shopOffers"))if(i.getInt("id")==id)return i;
            return null;
        }
        private static JsonValue ration(Remote r){
            for(JsonValue i:r.f().get("shopOffers"))if("SHARED_ESSENTIAL".equals(i.getString("category"))
                    &&i.getInt("image")==new SmallRation().image)return i;
            throw new AssertionError("missing shared native ration");
        }
        private static JsonValue risk(Remote r){
            JsonValue best=null;
            for(JsonValue i:r.f().get("shopOffers"))if(i.getInt("stealQuote")>0&&i.getInt("stealChancePermille")>0
                    &&i.getInt("stealChancePermille")<450&&(best==null||i.getInt("stealChancePermille")<best.getInt("stealChancePermille")))best=i;
            check(best!=null,"native risky quote");return best;
        }
        private static boolean decisionStable(Remote a,Remote b){
            if(!stable(a,b)||!a.client.ready()||!b.client.ready())return false;
            int due=a.f().getInt("dueSlot");
            return due==b.f().getInt("dueSlot")
                    &&player(a.f(),due).get("recoveryKind").isNull()
                    &&player(b.f(),due).get("recoveryKind").isNull();
        }
        private static void due(Remote a,Remote b,int slot)throws Exception{
            await(()->decisionStable(a,b),a,b);
            for(int i=0;a.f().getInt("dueSlot")!=slot&&i<20;i++){
                Remote d=a.f().getInt("dueSlot")==0?a:b;
                int id=player(d.f(),d.client.slot()).getInt("id");long rev=d.f().getLong("revision");
                long seq=d.client.submit(Kind.WAIT,-1,0);
                check(seq>=0,"ready decision accepts WAIT");
                await(()->d.event(id,"WAIT",rev)!=null||d.rejected(seq)||d.ack(seq,false),a,b);
                check(d.event(id,"WAIT",rev)!=null,"WAIT executed, not rejected");
                await(()->decisionStable(a,b),a,b);
            }
            check(a.f().getInt("dueSlot")==slot,"requested owner due");
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);boolean fail="failure".equals(args[1]);
            // fixture gives rank-10 to slot and rank-0 to the other seat.
            int actor=fail?1-slot:slot;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shop-theft-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        CoopArmbandShopSmoke.fixture(run,slot);
                        Dungeon.gold=0;
                        if(fail)CoopArmbandShopSmoke.prepareNetworkFailure(run,actor);
                        // Deterministic native random seed for isolated failure fixture.
                        if(fail)Random.pushGenerator(42L);
                        try{server.serve(run);}finally{if(fail)Random.popGenerator();}
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"armband-shop-authority");
            authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote d=actor==0?a:b,o=actor==0?b:a;
                due(a,b,actor);
                check(d.f().getInt("depth")==6&&o.f().getInt("depth")==6,"actual D6 native shop");
                JsonValue row=fail?risk(d):ration(d),mate=offer(o,row.getInt("id"));
                int id=row.getInt("id"),quote=row.getInt("stealQuote"),cost=row.getInt("stealChargeCost"),myCharge=band(d).getInt("armbandCharge"),
                        mateCharge=band(o).getInt("armbandCharge"),myId=player(d.f(),actor).getInt("id");
                check(quote>0&&!row.getBoolean("canBuyHere")&&mate!=null&&mate.getInt("stealQuote")!=quote,"owner-private quote independent of wallet");
                if(!fail){
                    long bad=d.client.submit(Kind.STEAL_OFFER,id,mate.getInt("stealQuote"));await(()->d.rejected(bad),a,b);
                    check(band(d).getInt("armbandCharge")==myCharge,"foreign quote does not debit");
                    // Reconnect invalidates shop quotes via pause and fresh projection.
                    d.close();await(()->o.f().getBoolean("paused"),o);
                    try(Remote rejoin=new Remote(server.port(),actor,actor==0?t0:t1)){
                        await(()->decisionStable(o,rejoin),o,rejoin);
                        JsonValue next=offer(rejoin,id);
                        check(next.getInt("stealQuote")>0&&next.getInt("stealQuote")!=quote,"fresh quote after authenticated reconnect");
                        long stale=rejoin.client.submit(Kind.STEAL_OFFER,id,quote);await(()->rejoin.rejected(stale),o,rejoin);
                        long rev=rejoin.f().getLong("revision"),seq=rejoin.client.submit(Kind.STEAL_OFFER,id,next.getInt("stealQuote"));
                        await(()->rejoin.event(myId,"STEAL_OFFER",rev)!=null&&o.event(myId,"STEAL_OFFER",rev)!=null,o,rejoin);
                        JsonValue e=rejoin.event(myId,"STEAL_OFFER",rev),other=o.event(myId,"STEAL_OFFER",rev);
                        check(e.getInt("shopTheftResult")==1&&other.getInt("shopTheftResult")==1&&e.getLong("actionId")==other.getLong("actionId")
                                &&e.getLong("inputSequence")==seq&&other.getLong("inputSequence")==-1&&e.getInt("targetId")==-1&&other.getInt("targetId")==-1,"shared success receipt no private quote leaked");
                        await(()->stable(o,rejoin),o,rejoin);
                        check(rejoin.f().getInt("gold")==0&&o.f().getInt("gold")==0&&band(rejoin).getInt("armbandCharge")==myCharge-cost
                                &&band(o).getInt("armbandCharge")==mateCharge&&offer(rejoin,id)==null&&offer(o,id)==null,"one physical stock consumed, no wallet debit");
                        Remote seat0=actor==0?rejoin:o,seat1=actor==0?o:rejoin;
                        due(seat0,seat1,1-actor);
                        long old=o.client.submit(Kind.STEAL_OFFER,id,mate.getInt("stealQuote"));await(()->o.rejected(old),o,rejoin);
                    }
                }else{
                    long rev=d.f().getLong("revision"),seq=d.client.submit(Kind.STEAL_OFFER,id,quote);
                    check(seq>=0,"ready decision accepts theft");
                    await(()->(d.event(myId,"STEAL_OFFER",rev)!=null&&o.event(myId,"STEAL_OFFER",rev)!=null)
                            ||d.rejected(seq)||d.ack(seq,false),a,b);
                    check(d.event(myId,"STEAL_OFFER",rev)!=null&&o.event(myId,"STEAL_OFFER",rev)!=null,
                            "failure attempt executed, not rejected");
                    JsonValue e=d.event(myId,"STEAL_OFFER",rev),other=o.event(myId,"STEAL_OFFER",rev);
                    check(e.getInt("shopTheftResult")==2&&other.getInt("shopTheftResult")==2&&e.getLong("actionId")==other.getLong("actionId")
                            &&e.getLong("inputSequence")==seq&&other.getLong("inputSequence")==-1,"shared failure receipt");
                    await(()->stable(a,b),a,b);
                    check(d.f().get("shopOffers").size==0&&o.f().get("shopOffers").size==0
                            &&d.f().get("shopSales").size==0&&o.f().get("shopSales").size==0&&band(d).getInt("armbandCharge")==myCharge
                            &&d.f().getInt("gold")==0&&o.f().getInt("gold")==0,"closed shop, no charge or gold on failure");
                    d.close();await(()->o.f().getBoolean("paused"),o);
                    try(Remote rejoin=new Remote(server.port(),actor,actor==0?t0:t1)){
                        await(()->stable(o,rejoin),o,rejoin);
                        check(rejoin.f().get("shopOffers").size==0&&rejoin.f().get("event").getInt("shopTheftResult")==0,
                                "reconnect keeps shop closed without replaying receipt");
                    }
                }
                System.out.println("PASS real two-client shop theft "+(fail?"failure":"success")+" seat="+actor);
            }finally{
                server.close();authority.join(5000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }
}
