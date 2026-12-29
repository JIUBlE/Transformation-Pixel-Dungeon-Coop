package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Actual authority and two authenticated TCP clients. Full charge is a fixture;
 * equip, snack, meal and feed are real native actions. Unique world generation is unchanged. */
public final class CoopHornNetworkSmoke {
    private static JsonValue horn(Remote r){
        for(JsonValue i:r.f().get("inventory"))if("HornOfPlenty".equals(i.getString("knownType","")))return i;
        throw new AssertionError("missing private Horn");
    }
    private static JsonValue food(Remote r){
        for(JsonValue i:r.f().get("inventory"))if("SmallRation".equals(i.getString("knownType","")))return i;
        throw new AssertionError("missing ration fixture");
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
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-horn-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    for(int i=0;i<2;i++){
                        HornOfPlenty h=new HornOfPlenty();h.level(4);h.identify(false);h.fillBattleCharge();
                        SmallRation food=new SmallRation();food.quantity(2);
                        check(h.collect(run.party.heroes()[i].belongings.backpack)&&food.collect(run.party.heroes()[i].belongings.backpack),"native horn and food fixtures");
                    }
                    run.party.refreshVision();server.serve(run);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"horn-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            Remote d=slot==0?a:b,o=slot==0?b:a;
            due(a,b,slot);
            check(horn(d).getInt("hornCharge")==7&&horn(o).getInt("hornCharge")==7
                    &&horn(d).getInt("hornMealCharges")==0&&!horn(d).getBoolean("hornFeedAllowed")
                    &&horn(d).getInt("handle")!=horn(o).getInt("handle"),"private meter, unequipped actions blocked");
            submit(a,b,slot,Kind.EQUIP_ITEM,horn(d).getInt("handle"),6);
            submit(a,b,1-slot,Kind.EQUIP_ITEM,horn(o).getInt("handle"),5);
            check(horn(d).getInt("hornMealCharges")>0&&horn(o).getBoolean("hornFeedAllowed"),"both equipped actions");
            due(a,b,slot);
            long foreign=d.client.submit(Kind.HORN_SNACK,horn(o).getInt("handle"),0);await(()->d.rejected(foreign),a,b);
            long badFood=d.client.submit(Kind.HORN_FEED,horn(d).getInt("handle"),food(o).getInt("handle"));await(()->d.rejected(badFood),a,b);
            int handle=horn(d).getInt("handle");
            submit(a,b,slot,Kind.HORN_SNACK,handle,0);
            check(horn(d).getInt("hornCharge")==6&&horn(o).getInt("hornCharge")==7,"only one owner's charge consumed");
            due(a,b,slot);
            long stale=d.client.submit(Kind.HORN_SNACK,handle,0);await(()->d.rejected(stale),a,b);
            due(a,b,1-slot);
            int cost=horn(o).getInt("hornMealCharges");
            submit(a,b,1-slot,Kind.HORN_EAT,horn(o).getInt("handle"),0);
            check(horn(o).getInt("hornCharge")==7-cost&&horn(d).getInt("hornCharge")==6,"native other owner's meal charge");
            due(a,b,slot);
            int foodHandle=food(d).getInt("handle");
            submit(a,b,slot,Kind.HORN_FEED,horn(d).getInt("handle"),foodHandle);
            check(horn(d).getInt("hornStoredEnergy")==150&&horn(o).getInt("hornStoredEnergy")==0
                    &&food(d).getInt("quantity")==1&&food(o).getInt("quantity")==2,"one native ration removed, private upgrade progress");
            due(a,b,slot);
            long oldFood=d.client.submit(Kind.HORN_FEED,horn(d).getInt("handle"),foodHandle);await(()->d.rejected(oldFood),a,b);
            d.close();await(()->o.f().getBoolean("paused"),o);
            try(Remote rejoin=new Remote(server.port(),slot,slot==0?t0:t1)){
                await(()->stable(o,rejoin),o,rejoin);
                check(horn(rejoin).getInt("hornCharge")==6&&horn(rejoin).getInt("hornStoredEnergy")==150
                        &&food(rejoin).getInt("quantity")==1&&horn(o).getInt("hornStoredEnergy")==0,"exact private meter and food after reconnect");
                Remote r0=slot==0?rejoin:o,r1=slot==0?o:rejoin;
                submit(r0,r1,slot,Kind.HORN_FEED,horn(rejoin).getInt("handle"),food(rejoin).getInt("handle"));
                check(horn(rejoin).getInt("displayedLevel")==5&&horn(rejoin).getInt("hornStoredEnergy")==0
                        &&horn(o).getInt("displayedLevel")==4,"post-reconnect real native upgrade");
            }
            System.out.println("PASS dual TCP native Horn: private meters, native equip/snack/meal/feed, shared receipts, forged/stale rejection and reconnect seat="+slot);
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
}
