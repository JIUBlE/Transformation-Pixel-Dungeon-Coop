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

public final class CoopHuntressNetworkSmoke {
    private static JsonValue bow(JsonValue f){
        for(JsonValue i:f.get("inventory"))if(i.getBoolean("bowAllowed"))return i;
        throw new AssertionError("missing owned bow");
    }
    private static JsonValue enemy(JsonValue f,int cell){
        for(JsonValue e:f.get("entities"))if(e.getInt("cell")==cell&&e.getBoolean("hostile"))return e;
        throw new AssertionError("missing target");
    }
    private static void due(Remote a,Remote b,int slot)throws Exception{
        await(()->stable(a,b),a,b);
        for(int i=0;a.f().getInt("dueSlot")!=slot&&i<12;i++){
            Remote d=a.f().getInt("dueSlot")==0?a:b;
            int actor=player(d.f(),d.client.slot()).getInt("id");long rev=d.f().getLong("revision");
            d.client.submit(Kind.WAIT,-1,0);
            await(()->d.event(actor,"WAIT",rev)!=null,a,b);await(()->stable(a,b),a,b);
        }
        check(a.f().getInt("dueSlot")==slot,"requested hero due");
    }
    public static void main(String[] args)throws Exception{
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-bow-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                    for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    Hero owner=run.party.heroes()[1],partner=run.party.heroes()[0];
                    int c=CoopWandAreaSmoke.blastCenter(run),w=run.floor.width();
                    owner.pos=c-2;partner.pos=c-w;owner.lvl=15;owner.HT=owner.HP=100;partner.HT=partner.HP=100;
                    Rat rat=new Rat();rat.pos=c+1;rat.HT=rat.HP=500;rat.state=rat.PASSIVE;
                    run.floor.mobs.add(rat);Actor.add(rat);run.party.refreshVision();server.serve(run);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"bow-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            due(a,b,1);
            int cell=player(b.f(),1).getInt("cell")+3,ally=player(b.f(),0).getInt("cell");
            int ha=bow(a.f()).getInt("handle"),hb=bow(b.f()).getInt("handle"),actor=player(b.f(),1).getInt("id");
            check(ha!=hb&&bow(a.f()).getInt("quantity")==1&&bow(b.f()).getInt("quantity")==1,"two independent bow handles");
            for(int handle:new int[]{ha,hb}){
                long rejection=b.client.submit(Kind.SHOOT_BOW,handle,handle==ha?cell:ally);
                await(()->b.rejected(rejection),a,b);
            }
            int hp=enemy(b.f(),cell).getInt("hp");long dealt=player(b.f(),1).get("runCombat").getLong("dealt");
            for(int i=0;i<10&&enemy(b.f(),cell).getInt("hp")==hp;i++){
                due(a,b,1);
                long rev=b.f().getLong("revision"),seq=b.client.submit(Kind.SHOOT_BOW,hb,cell);
                await(()->a.event(actor,"SHOOT_BOW",rev)!=null&&b.event(actor,"SHOOT_BOW",rev)!=null,a,b);
                JsonValue first=a.event(actor,"SHOOT_BOW",rev),second=b.event(actor,"SHOOT_BOW",rev);
                check(first.getLong("actionId")==second.getLong("actionId")&&first.getLong("inputSequence")==-1
                        &&second.getLong("inputSequence")==seq,"shared action, private sequence");
                check(second.getInt("targetCell")==cell&&second.get("castTrace").size>=2,"visible arrow trajectory");
                await(()->stable(a,b),a,b);
            }
            int hit=hp-enemy(b.f(),cell).getInt("hp");
            check(hit>0&&enemy(a.f(),cell).getInt("hp")==hp-hit
                    &&player(b.f(),1).get("runCombat").getLong("dealt")-dealt==hit,"one actual impact and credited output");
            check(player(a.f(),0).getInt("hp")==100&&bow(a.f()).getInt("handle")==ha&&bow(b.f()).getInt("handle")==hb
                    &&bow(a.f()).getInt("quantity")==1&&bow(b.f()).getInt("quantity")==1,"ally and both bows intact");
            b.close();await(()->a.f().getBoolean("paused"),a);
            try(Remote rejoin=new Remote(server.port(),1,t1)){
                await(()->stable(a,rejoin),a,rejoin);
                check(rejoin.f().get("event").get("castTrace").size==0&&enemy(rejoin.f(),cell).getInt("hp")==hp-hit
                        &&bow(rejoin.f()).getInt("quantity")==1,"rejoin cannot repeat arrow impact");
            }
            System.out.println("PASS dual TCP native spirit bow: private handles, rejected ally/forgery, shared hit and reconnect");
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
}
