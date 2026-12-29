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
}
