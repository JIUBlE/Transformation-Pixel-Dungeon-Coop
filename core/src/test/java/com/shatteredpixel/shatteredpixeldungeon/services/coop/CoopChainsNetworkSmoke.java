package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopChainsSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.EtherealChains;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Actual original-game authority and two authenticated TCP clients, controlled equipment/position fixture. */
public final class CoopChainsNetworkSmoke {
    private static JsonValue chains(Remote r){
        for(JsonValue i:r.f().get("inventory"))if("EtherealChains".equals(i.getString("knownType","")))return i;
        throw new AssertionError("missing chains");
    }
    private static JsonValue rat(Remote r){
        for(JsonValue e:r.f().get("entities"))if(e.getBoolean("hostile"))return e;
        throw new AssertionError("missing hostile fixture");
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
        d.client.submit(Kind.EQUIP_ITEM,chains(d).getInt("handle"),nativeSlot);
        await(()->d.event(id,"EQUIP_ITEM",rev)!=null,a,b);await(()->stable(a,b),a,b);
    }
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-chains-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    for(int i=0;i<2;i++){
                        EtherealChains c=new EtherealChains();c.level(i==slot?2:0);c.identify(false);
                        check(c.collect(run.party.heroes()[i].belongings.backpack),"private chain fixture");
                    }
                    CoopChainsSmoke.fixture(run,slot);server.serve(run);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"chains-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            Remote d=slot==0?a:b,o=slot==0?b:a;
            due(a,b,slot);
            check(chains(d).getInt("chainsCharge")==5&&chains(d).getInt("chainsSoftCap")==9
                    &&chains(o).getInt("chainsSoftCap")==5&&!chains(d).getBoolean("chainsCastAllowed"),"private initial charges");
            equip(a,b,slot,6);equip(a,b,1-slot,5);due(a,b,slot);
            int src=player(d.f(),slot).getInt("cell"),mate=player(d.f(),1-slot).getInt("cell"),enemy=rat(d).getInt("cell");
            int handle=chains(d).getInt("handle"),actor=player(d.f(),slot).getInt("id");
            check(chains(d).getBoolean("chainsCastAllowed")&&chains(o).getBoolean("chainsCastAllowed"),"native equipped casts");
            long bad=d.client.submit(Kind.CAST_CHAINS,chains(o).getInt("handle"),enemy);await(()->d.rejected(bad),a,b);
            long ally=d.client.submit(Kind.CAST_CHAINS,handle,mate);await(()->d.rejected(ally),a,b);
            check(chains(d).getInt("chainsCharge")==5,"invalid casts no charge");
            long rev=d.f().getLong("revision"),seq=d.client.submit(Kind.CAST_CHAINS,handle,enemy);
            await(()->d.event(actor,"CAST_CHAINS",rev)!=null&&o.event(actor,"CAST_CHAINS",rev)!=null,a,b);
            JsonValue own=d.event(actor,"CAST_CHAINS",rev),other=o.event(actor,"CAST_CHAINS",rev);
            check(own.getLong("actionId")==other.getLong("actionId")&&own.getLong("inputSequence")==seq
                    &&other.getLong("inputSequence")==-1&&own.getInt("targetId")==-1&&other.getInt("targetId")==-1,"shared receipt private input");
            for(Remote r:new Remote[]{d,o}){
                JsonValue evt=r==d?own:other,disp=evt.get("displacements");
                check(rat(r).getInt("cell")==src+1&&player(r.f(),slot).getInt("cell")==src
                        &&player(r.f(),1-slot).getInt("cell")==mate,"shared actual native pull");
                check(disp.size==3&&disp.getInt(1)==enemy&&disp.getInt(2)==src+1
                        &&evt.get("castTrace").size>=2,"clipped native motion receipt");
            }
            check(chains(d).getInt("chainsCharge")==4&&chains(o).getInt("chainsCharge")==5,"only actual owner's charge");
            due(a,b,slot);
            long stale=d.client.submit(Kind.CAST_CHAINS,handle,enemy);await(()->d.rejected(stale),a,b);
            d.close();await(()->o.f().getBoolean("paused"),o);
            try(Remote rejoin=new Remote(server.port(),slot,slot==0?t0:t1)){
                await(()->stable(o,rejoin),o,rejoin);
                check(chains(rejoin).getInt("chainsCharge")==4&&rat(rejoin).getInt("cell")==src+1
                        &&rejoin.f().get("event").get("displacements").size==0,"reconnect state without animation replay");
            }
            System.out.println("PASS dual TCP chains native pull, private charge, two-seat motion receipt, forged/stale rejection, reconnect seat="+slot);
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
}
