package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWondrousGlyphSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;

/** Real dual-seat socket receipt for exact native blank armor glyph selection. */
public final class CoopWondrousGlyphNetworkSmoke {
    private static JsonValue equipped(JsonValue f,int slot){
        for(JsonValue row:f.get("inventory"))if(row.getInt("equippedSlot")==slot)return row;
        throw new AssertionError("actual equipped row "+slot);
    }
    private static String gear(JsonValue f){
        String result="";
        for(int slot:new int[]{1,3}){
            JsonValue row=equipped(f,slot);
            result+=row.getInt("handle")+":"+row.getBoolean("cursed")+":"+row.getBoolean("curseKnown")+":"+row.getBoolean("unequipAllowed")+";";
        }
        return result;
    }
    private static void curse(JsonValue f,float charge){
        JsonValue a=equipped(f,3),w=equipped(f,1);
        check(a.getBoolean("cursed")&&a.getBoolean("curseKnown")&&!a.getBoolean("unequipAllowed")&&!w.getBoolean("cursed")
            &&Math.abs(f.getFloat("armorCharge")-charge+25f)<.002f,"actual private native armor curse only");
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String glyph=args[1];boolean random=Boolean.parseBoolean(args[2]);
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);CountDownLatch ready=new CountDownLatch(1);
        AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<Integer> target=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("wondrous-glyph-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopWondrousGlyphSmoke.seed(glyph,random),
                        seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    target.set(CoopWondrousGlyphSmoke.fixture(r,seat,glyph,random));
                    ready.countDown();server.serve(r);
                    CoopWondrousGlyphSmoke.verify(r,seat,glyph);
                }
            }catch(Throwable t){failure.set(t);server.close();}finally{ready.countDown();}
        },"native-wondrous-glyph-authority");
        authority.start();
        try{
            check(ready.await(60,TimeUnit.SECONDS)&&failure.get()==null,"actual fixture "+failure.get());
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;
                CoopMissileNetworkSmoke.due(a,b,seat);JsonValue before=h.f();
                String other=gear(p.f());float charge=before.getFloat("armorCharge");int actor=player(before,seat).getInt("id");
                long rev=before.getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target.get(),0);
                await(()->h.event(actor,"TARGET_ARMOR_ABILITY",rev)!=null&&p.event(actor,"TARGET_ARMOR_ABILITY",rev)!=null,a,b);
                JsonValue e=h.event(actor,"TARGET_ARMOR_ABILITY",rev),pe=p.event(actor,"TARGET_ARMOR_ABILITY",rev);
                check(e.getLong("actionId")==pe.getLong("actionId")&&e.getLong("inputSequence")==seq&&pe.getLong("inputSequence")==-1,
                    "same committed action with owner-only input receipt");
                curse(CoopDuelistNetworkSmoke.FeintNetworkSmoke.actionFrame(h,e.getLong("actionId")),charge);
                await(()->stable(a,b),a,b);check(other.equals(gear(p.f())),"peer personal gear unchanged");
                String settled=gear(h.f());h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                    check(settled.equals(gear(back.f()))&&other.equals(gear(p.f())),"authenticated reconnect exact private gear state");
                }
            }
        }finally{server.close();authority.join(15000);}
        check(!authority.isAlive()&&failure.get()==null,"native authority clean stop "+failure.get());
        System.out.println("PASS real TCP Wondrous glyph seat="+seat+" "+glyph+" random="+random);
    }
}
