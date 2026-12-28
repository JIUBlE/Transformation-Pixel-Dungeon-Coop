package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

public final class CoopRogueNetworkSmoke {
    private static JsonValue cloak(Remote r){
        for(JsonValue i:r.f().get("inventory"))if("CloakOfShadows".equals(i.getString("knownType","")))return i;
        throw new AssertionError("missing owned cloak");
    }
    private static boolean stealth(Remote r,int slot){
        for(JsonValue b:player(r.f(),slot).get("buffs"))if("cloakStealth".equals(b.asString()))return true;
        return false;
    }
    private static void due(Remote a,Remote b,int slot)throws Exception{
        await(()->stable(a,b),a,b);
        for(int i=0;a.f().getInt("dueSlot")!=slot&&i<12;i++){
            Remote d=a.f().getInt("dueSlot")==0?a:b;
            int id=player(d.f(),d.client.slot()).getInt("id");long rev=d.f().getLong("revision");
            d.client.submit(Kind.WAIT,-1,0);
            await(()->d.event(id,"WAIT",rev)!=null,a,b);await(()->stable(a,b),a,b);
        }
        check(a.f().getInt("dueSlot")==slot,"requested hero due");
    }
    private static void toggle(Remote a,Remote b,int slot)throws Exception{
        due(a,b,slot);Remote d=slot==0?a:b,o=slot==0?b:a;
        int id=player(d.f(),slot).getInt("id");long rev=d.f().getLong("revision"),seq=d.client.submit(Kind.TOGGLE_CLOAK,cloak(d).getInt("handle"),0);
        await(()->d.event(id,"TOGGLE_CLOAK",rev)!=null&&o.event(id,"TOGGLE_CLOAK",rev)!=null,a,b);
        JsonValue own=d.event(id,"TOGGLE_CLOAK",rev),other=o.event(id,"TOGGLE_CLOAK",rev);
        check(own.getLong("actionId")==other.getLong("actionId")&&own.getLong("inputSequence")==seq&&other.getLong("inputSequence")==-1
                &&own.getInt("targetId")==-1&&other.getInt("targetCell")==-1,"shared action, private inventory handle and sequence");
        await(()->stable(a,b),a,b);
    }
    public static void main(String[] args)throws Exception{
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-cloak-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                    for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    run.party.refreshVision();server.serve(run);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"cloak-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            due(a,b,1);
            int ha=cloak(a).getInt("handle"),hb=cloak(b).getInt("handle");
            check(ha!=hb&&cloak(a).getInt("cloakCharge")==3&&cloak(b).getInt("cloakCharge")==3,"independent cloaks and charges");
            long rejected=b.client.submit(Kind.TOGGLE_CLOAK,ha,0);await(()->b.rejected(rejected),a,b);
            toggle(a,b,1);check(stealth(a,1)&&stealth(b,1)&&!stealth(a,0)&&!cloak(a).getBoolean("cloakActive"),"only owner stealth");
            toggle(a,b,0);check(stealth(a,0)&&stealth(b,1),"both active");
            toggle(a,b,1);check(stealth(a,0)&&!stealth(b,1)&&!cloak(b).getBoolean("cloakActive"),"only owner's cancellation");
            b.close();await(()->a.f().getBoolean("paused"),a);
            try(Remote rejoin=new Remote(server.port(),1,t1)){
                await(()->stable(a,rejoin),a,rejoin);
                check(stealth(rejoin,0)&&!stealth(rejoin,1)&&!cloak(rejoin).getBoolean("cloakActive"),"rejoin persists independent cloak state");
            }
            System.out.println("PASS dual TCP rogue cloak: private handle/charge, two stealth states, manual cancel and reconnect");
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
}
