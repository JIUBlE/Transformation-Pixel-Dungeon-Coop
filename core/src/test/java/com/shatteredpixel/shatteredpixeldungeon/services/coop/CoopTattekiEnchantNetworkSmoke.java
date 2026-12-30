package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.CoopNinjaSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopTattekiEnchantSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import java.nio.file.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;

/** Both actual authenticated client seats inspect, inscribe and fire the
 * original Tatteki; the class admission gate remains closed. */
public final class CoopTattekiEnchantNetworkSmoke {
    static JsonValue item(Remote r,String name){
        for(JsonValue row:r.f().get("inventory"))if(name.equals(row.getString("knownType","")))return row;
        return null;
    }
    static JsonValue gun(Remote r){
        JsonValue item=item(r,"Tatteki");check(item!=null,"native private physical Tatteki");return item;
    }
    static final String[] TYPES={"Blazing","Chilling","Venomous","Blocking","CorrosionEnchanted","Vampiric","Vorpal"};
    static String type(String detail){
        for(String type:TYPES)if(StoneOfEnchantment.effectName(true,type).equals(detail))return type;
        throw new AssertionError("not a reviewed native enchantment "+detail);
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        CountDownLatch ready=new CountDownLatch(1);int[] cell={-1};
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-tatteki-enchant-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopNinjaSmoke.seed(),HeroClass.ROGUE,HeroClass.ROGUE)){
                    cell[0]=CoopTattekiEnchantSmoke.fixture(r,seat);ready.countDown();server.serve(r);
                }
            }catch(Throwable t){failure.set(t);server.close();ready.countDown();}
        },"tatteki-enchant-authority");
        authority.start();
        if(!ready.await(60,TimeUnit.SECONDS)||failure.get()!=null){server.close();authority.join(5000);throw new AssertionError("tatteki fixture",failure.get());}
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            await(()->stable(a,b),a,b);
            Remote h=seat==0?a:b,p=seat==0?b:a;
            check(gun(h).getBoolean("stoneEnchantTarget")&&gun(p).getBoolean("stoneEnchantTarget")
                    &&gun(h).getString("stoneEnchantDetails").isEmpty()&&gun(p).getString("stoneEnchantDetails").isEmpty()
                    &&item(h,"StoneOfEnchantment").getInt("quantity")==2&&item(p,"StoneOfEnchantment").getInt("quantity")==2,
                    "own native rune and gun candidate, both physical sources");
            CoopMissileNetworkSmoke.due(a,b,seat);
            int source=item(h,"StoneOfEnchantment").getInt("handle"),gun=gun(h).getInt("handle");
            long forged=h.client.submit(Kind.STONE_ENCHANT,source,gun(p).getInt("handle"));
            await(()->h.rejected(forged),a,b);
            long stolen=h.client.submit(Kind.STONE_ENCHANT,item(p,"StoneOfEnchantment").getInt("handle"),gun);
            await(()->h.rejected(stolen),a,b);
            check(item(h,"StoneOfEnchantment").getInt("quantity")==2&&item(p,"StoneOfEnchantment").getInt("quantity")==2,
                    "forged source and target cost nothing");
            CoopClericNetworkSmoke.FriarSpray.perform(a,b,seat,Kind.STONE_ENCHANT,source,gun);
            String first=type(gun(h).getString("stoneEnchantDetails"));
            check(gun(h).getBoolean("tattekiAllowed")&&item(h,"StoneOfEnchantment").getInt("quantity")==1
                    &&gun(p).getString("stoneEnchantDetails").isEmpty()&&item(p,"StoneOfEnchantment").getInt("quantity")==2,
                    "real native inscription and private new effect");
            CoopClericNetworkSmoke.FriarSpray.perform(a,b,seat,Kind.STONE_ENCHANT,item(h,"StoneOfEnchantment").getInt("handle"),gun(h).getInt("handle"));
            String second=type(gun(h).getString("stoneEnchantDetails"));
            check(!second.equals(first)&&item(h,"StoneOfEnchantment")==null&&gun(h).getBoolean("tattekiAllowed"),
                    "replacement excludes old native effect, exact second stone consumed");
            h.close();await(()->p.f().getBoolean("paused"),p);
            try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                Remote x=seat==0?back:p,y=seat==0?p:back;
                await(()->stable(x,y),x,y);
                check(type(gun(back).getString("stoneEnchantDetails")).equals(second)
                        &&gun(back).getBoolean("tattekiAllowed")&&gun(p).getString("stoneEnchantDetails").isEmpty(),
                        "authenticated reconnect retains only owned inscription");
                CoopMissileNetworkSmoke.due(x,y,seat);
                int hp=CoopMissileNetworkSmoke.enemy(back,cell[0]).getInt("hp");
                int peerHP=player(p.f(),1-seat).getInt("hp"),before=player(back.f(),seat).getInt("hp");
                CoopClericNetworkSmoke.FriarSpray.perform(x,y,seat,Kind.SHOOT_TATTEKI,gun(back).getInt("handle"),cell[0]);
                JsonValue enemy=CoopMissileNetworkSmoke.enemy(back,cell[0]),other=CoopMissileNetworkSmoke.enemy(p,cell[0]);
                if(second.equals("Blazing"))check(CoopMissileNetworkSmoke.hasBuff(enemy,"Burning"),"native fire");
                if(second.equals("Chilling"))check(CoopMissileNetworkSmoke.hasBuff(enemy,"Chill"),"native chill");
                if(second.equals("Venomous"))check(CoopMissileNetworkSmoke.hasBuff(enemy,"Poison"),"native poison");
                if(second.equals("CorrosionEnchanted"))check(CoopMissileNetworkSmoke.hasBuff(enemy,"Corrosion"),"native corrosion");
                if(second.equals("Blocking"))check(CoopMissileNetworkSmoke.hasBuff(player(back.f(),seat),"BlockBuff"),"native shield");
                if(second.equals("Vampiric"))check(player(back.f(),seat).getInt("hp")>before,"native heal");
                if(second.equals("Vorpal"))check(CoopMissileNetworkSmoke.hasBuff(enemy,"Bleeding"),"native bleed");
                else check(enemy.getInt("hp")<hp,"actual native projectile damage");
                check(enemy.getInt("hp")==other.getInt("hp")&&!gun(back).getBoolean("tattekiAllowed")
                        &&gun(p).getBoolean("tattekiAllowed")&&player(p.f(),1-seat).getInt("hp")==peerHP,
                        "shared real result, only actual shooter cooldown, peer protected");
            }
            System.out.println("PASS dual TCP Tatteki stone and native proc seat "+seat+" "+first+" -> "+second);
        }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!authority.isAlive(),"authority stopped");}
    }
}
