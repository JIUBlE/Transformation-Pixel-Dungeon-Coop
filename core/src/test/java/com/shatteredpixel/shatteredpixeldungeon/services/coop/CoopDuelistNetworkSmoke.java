package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

public final class CoopDuelistNetworkSmoke {
    static JsonValue rapier(Remote r){
        for(JsonValue i:r.f().get("inventory"))if("Rapier".equals(i.getString("knownType","")))return i;
        throw new AssertionError("missing personal rapier");
    }
    static int hit(Remote a,Remote b,int slot,int target,int start,int landing)throws Exception{
        CoopMissileNetworkSmoke.due(a,b,slot);
        Remote owner=slot==0?a:b,other=slot==0?b:a;
        int id=player(owner.f(),slot).getInt("id");long rev=owner.f().getLong("revision");
        long seq=owner.client.submit(Kind.WEAPON_ABILITY,rapier(owner).getInt("handle"),target);
        await(()->owner.event(id,"WEAPON_ABILITY",rev)!=null&&other.event(id,"WEAPON_ABILITY",rev)!=null,a,b);
        JsonValue e=owner.event(id,"WEAPON_ABILITY",rev),f=other.event(id,"WEAPON_ABILITY",rev);
        check(e.getLong("actionId")==f.getLong("actionId")&&e.getLong("inputSequence")==seq
                &&f.getLong("inputSequence")==-1&&e.getInt("from")==start&&e.getInt("to")==landing
                &&f.getInt("from")==start&&f.getInt("to")==landing&&e.getInt("targetCell")==target,
                "both received same original lunge and private input sequence");
        await(()->stable(a,b),a,b);
        int hp=CoopMissileNetworkSmoke.enemy(owner,target).getInt("hp");
        check(CoopMissileNetworkSmoke.enemy(other,target).getInt("hp")==hp
                &&player(owner.f(),slot).getInt("cell")==landing&&player(other.f(),slot).getInt("cell")==landing,
                "same actual enemy HP and landing");
        return hp;
    }
    public static void main(String[] args)throws Exception{
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-duelist-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.DUELIST,HeroClass.DUELIST)){
                    for(Mob m:r.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    Hero a=r.party.heroes()[0],b=r.party.heroes()[1];
                    int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
                    a.pos=c-2*w;b.pos=c-2;a.HT=a.HP=b.HT=b.HP=100;
                    Rat rat=new Rat();rat.pos=c;rat.HT=rat.HP=500;rat.state=rat.PASSIVE;r.floor.mobs.add(rat);Actor.add(rat);
                    r.party.refreshVision();server.serve(r);
                }
            }catch(Throwable e){failure.set(e);server.close();}
        },"duelist-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            CoopMissileNetworkSmoke.due(a,b,1);
            int start=player(b.f(),1).getInt("cell"),w=b.f().getInt("width"),c=start+2,other=player(b.f(),0).getInt("cell");
            int ha=rapier(a).getInt("handle"),hb=rapier(b).getInt("handle");
            check(ha!=hb&&rapier(a).getInt("abilityCharges")==2&&rapier(b).getInt("abilityCharges")==2,"private physical abilities/charge");
            long forged=b.client.submit(Kind.WEAPON_ABILITY,ha,c);await(()->b.rejected(forged),a,b);
            long friendly=b.client.submit(Kind.WEAPON_ABILITY,hb,other);await(()->b.rejected(friendly),a,b);
            check(rapier(b).getInt("abilityCharges")==2&&CoopMissileNetworkSmoke.enemy(b,c).getInt("hp")==500,"rejected action no charge/damage");
            int hp=hit(a,b,1,c,start,c-1);
            check(hp<500&&rapier(a).getInt("abilityCharges")==2&&rapier(b).getInt("abilityCharges")==1,"only acting Duelist pays");
            int hp2=hit(a,b,0,c,other,c-w);
            check(hp2<hp&&rapier(a).getInt("abilityCharges")==1&&rapier(b).getInt("abilityCharges")==1,"both independently attack");
            b.close();await(()->a.f().getBoolean("paused"),a);
            try(Remote rejoin=new Remote(server.port(),1,t1)){
                await(()->stable(a,rejoin),a,rejoin);
                check(rapier(rejoin).getInt("abilityCharges")==1&&CoopMissileNetworkSmoke.enemy(rejoin,c).getInt("hp")==hp2
                        &&player(rejoin.f(),1).getInt("cell")==c-1&&player(rejoin.f(),0).getInt("cell")==c-w,"rejoin exact shared state without replay");
                // A snapshot may retain the last committed receipt as metadata; render
                // only incremental frames, never replay that receipt on snapshot.
                check(rejoin.event(player(rejoin.f(),0).getInt("id"),"WEAPON_ABILITY",-1)==null
                        &&rejoin.event(player(rejoin.f(),1).getInt("id"),"WEAPON_ABILITY",-1)==null,
                        "rejoin has no replayed weapon-ability frame");
            }
            System.out.println("PASS real dual TCP Duelist: two personal rapiers, rejected foreign/friendly, synchronized native lunges, no replay");
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
}
