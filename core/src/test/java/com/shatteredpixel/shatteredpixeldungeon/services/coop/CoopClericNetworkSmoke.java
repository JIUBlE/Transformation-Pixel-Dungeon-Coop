package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

public final class CoopClericNetworkSmoke {
    static JsonValue tome(Remote r){
        for(JsonValue i:r.f().get("inventory"))if("HolyTome".equals(i.getString("knownType","")))return i;
        throw new AssertionError("missing personal tome");
    }
    static void cast(Remote a,Remote b,int slot,Kind kind,int target,int traceSize)throws Exception{
        CoopMissileNetworkSmoke.due(a,b,slot);
        Remote owner=slot==0?a:b,other=slot==0?b:a;
        int id=player(owner.f(),slot).getInt("id");long rev=owner.f().getLong("revision");
        long seq=owner.client.submit(kind,tome(owner).getInt("handle"),target);
        await(()->owner.event(id,kind.name(),rev)!=null&&other.event(id,kind.name(),rev)!=null,a,b);
        JsonValue e=owner.event(id,kind.name(),rev),f=other.event(id,kind.name(),rev);
        check(e.getLong("actionId")==f.getLong("actionId")&&e.getLong("inputSequence")==seq&&f.getLong("inputSequence")==-1
                &&e.getInt("targetCell")==target&&f.getInt("targetCell")==target&&e.get("castTrace").size==traceSize
                &&f.get("castTrace").size==traceSize,"both received authentic spell receipt");
        await(()->stable(a,b),a,b);
    }
    public static void main(String[] args)throws Exception{
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-cleric-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.CLERIC,HeroClass.CLERIC)){
                    for(Mob m:r.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    Hero a=r.party.heroes()[0],b=r.party.heroes()[1];
                    int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
                    a.pos=c;b.pos=c-w;a.HT=100;a.HP=90;b.HT=b.HP=100;
                    for(java.util.Map<Talent,Integer> tier:b.talents)if(tier.containsKey(Talent.BLESS))tier.put(Talent.BLESS,2);
                    Rat rat=new Rat();rat.pos=c+1;rat.HT=rat.HP=500;rat.state=rat.PASSIVE;r.floor.mobs.add(rat);Actor.add(rat);
                    r.party.refreshVision();server.serve(r);
                }
            }catch(Throwable e){failure.set(e);server.close();}
        },"cleric-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            CoopMissileNetworkSmoke.due(a,b,1);
            int ally=player(b.f(),0).getInt("cell"),self=player(b.f(),1).getInt("cell"),enemy=ally+1;
            int ha=tome(a).getInt("handle"),hb=tome(b).getInt("handle");
            check(ha!=hb&&tome(a).getInt("tomeCharge")==3&&tome(b).getInt("tomeCharge")==3
                    &&tome(a).getInt("tomeSpellMask")==7&&tome(b).getInt("tomeSpellMask")==15,"private spell access, actual talent");
            long forged=b.client.submit(Kind.GUIDING_LIGHT,ha,enemy);await(()->b.rejected(forged),a,b);
            long friendly=b.client.submit(Kind.GUIDING_LIGHT,hb,ally);await(()->b.rejected(friendly),a,b);
            long hostile=b.client.submit(Kind.BLESS_SPELL,hb,enemy);await(()->b.rejected(hostile),a,b);
            cast(a,b,1,Kind.BLESS_SPELL,ally,2);
            check(player(a.f(),0).getInt("hp")==100&&player(b.f(),0).getInt("hp")==100&&tome(b).getInt("tomeCharge")==2
                    &&tome(a).getInt("tomeCharge")==3,"both see original allied heal and only caster cost");
            cast(a,b,0,Kind.GUIDING_LIGHT,enemy,2);
            int hp=CoopMissileNetworkSmoke.enemy(a,enemy).getInt("hp");
            check(hp<500&&CoopMissileNetworkSmoke.enemy(b,enemy).getInt("hp")==hp&&tome(a).getInt("tomeCharge")==2,"both observe actual impact");
            cast(a,b,1,Kind.HOLY_WEAPON,self,0);
            check(tome(b).getInt("tomeCharge")==0&&tome(a).getInt("tomeCharge")==2,"instant two-charge buff");
            b.close();await(()->a.f().getBoolean("paused"),a);
            try(Remote rejoin=new Remote(server.port(),1,t1)){
                await(()->stable(a,rejoin),a,rejoin);
                check(tome(rejoin).getInt("tomeCharge")==0&&player(rejoin.f(),0).getInt("hp")==100
                        &&CoopMissileNetworkSmoke.enemy(rejoin,enemy).getInt("hp")==hp,"persistent live projection");
                check(rejoin.event(player(rejoin.f(),1).getInt("id"),"HOLY_WEAPON",-1)==null,"no replay of old spell");
            }
            System.out.println("PASS dual TCP Cleric: owner spell mask/cost, allied healing, actual enemy damage, shared casts and reconnect");
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
}
