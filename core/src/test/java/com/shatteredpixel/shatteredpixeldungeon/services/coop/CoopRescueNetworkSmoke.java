package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Real loopback clients after a lethal native damage event in a generated room.
 * The deterministic damage/position fixture is deliberately isolated from natural journey smoke. */
public final class CoopRescueNetworkSmoke {
    static String life(Remote r,int slot){return player(r.f(),slot).getString("life");}
    static int potionCount(Remote r){
        int count=0;
        for(JsonValue i:r.f().get("inventory"))if("PotionOfHealing".equals(i.getString("knownType","")))count+=i.getInt("quantity");
        return count;
    }
    public static void main(String[] args)throws Exception {
        int downSlot=Integer.parseInt(args[0]),survivor=1-downSlot;
        boolean rescue=args[1].equals("rescue"),noPotion=args[1].equals("no-potion");
        String token0=CoopNativeServer.newToken(),token1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,token0,token1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-rescue-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    Hero down=run.party.heroes()[downSlot],alive=run.party.heroes()[survivor];
                    Mob enemy=run.floor.mobs.iterator().next();
                    for(Mob mob:run.floor.mobs.toArray(new Mob[0]))if(mob.alignment==Char.Alignment.ENEMY)mob.destroyWithoutRewards();
                    if(!run.floor.adjacent(down.pos,alive.pos)){
                        int c=-1;
                        for(int i=0;i<run.floor.length();i++)if(run.floor.insideMap(i)&&run.floor.adjacent(down.pos,i)
                                &&run.floor.passable[i]&&!run.floor.pit[i]&&run.floor.traps.get(i)==null&&Actor.findChar(i)==null){c=i;break;}
                        check(c>=0,"adjacent generated rescue cell");alive.pos=c;
                    }
                    if(!noPotion){
                        PotionOfHealing potion=new PotionOfHealing();potion.identify(false);
                        check(potion.collect(alive.belongings.backpack),"owned real healing potion");
                    }
                    run.party.refreshVision();
                    Actor.addDelayed(new Actor(){
                        {actPriority=VFX_PRIO;}
                        @Override protected boolean act(){
                            down.damage(200,enemy,DamageTag.PHYSICAL);
                            Actor.remove(this);return true;
                        }
                    },0);
                    server.serve(run);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"native-rescue-wire-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,token0);Remote b=new Remote(server.port(),1,token1)){
            Remote down=downSlot==0?a:b,alive=survivor==0?a:b;
            await(()->stable(a,b)&&life(a,downSlot).equals("DOWNED")&&life(b,downSlot).equals("DOWNED")&&a.f().getInt("dueSlot")==survivor,a,b);
            int downId=player(alive.f(),downSlot).getInt("id"),aliveId=player(alive.f(),survivor).getInt("id");
            int count=potionCount(alive);check(noPotion?count==0:count>0,"survivor sees actual own potion state");
            check((noPotion?"NO_KNOWN_HEALING":"READY").equals(alive.f().getString("rescueEligibility"))
                    &&"NOT_ACTIVE".equals(down.f().getString("rescueEligibility")),"recipient-private native rescue eligibility");
            if(noPotion){
                float before=alive.f().getFloat("time");
                long rejected=alive.client.submit(Kind.RESCUE,downId,0);
                check(rejected>=0,"forged rescue request sent");
                // Input admission succeeds; native action validation is a separate rejection packet.
                await(()->alive.ack(rejected,true)&&alive.rejected(rejected),a,b);
                check("NO_KNOWN_HEALING".equals(alive.f().getString("rescueEligibility"))&&alive.f().getFloat("time")==before,"invalid rescue does not start or consume time");
            }
            long bad=down.client.submit(Kind.WAIT,-1,0);
            check(bad>=0,"downed packet sent for authority rejection");await(()->down.ack(bad,false),a,b);
            long revision=alive.f().getLong("revision");
            if(rescue){
                long seq=alive.client.submit(Kind.RESCUE,downId,0);
                check(seq>=0,"survivor sends rescue");
                await(()->alive.ack(seq,true)&&life(a,downSlot).equals("ACTIVE")&&life(b,downSlot).equals("ACTIVE"),a,b);
                check(alive.event(aliveId,"RESCUE",revision)!=null&&down.event(aliveId,"RESCUE",revision)!=null,"both receive native rescue event");
                check(potionCount(alive)==count-1&&player(down.f(),downSlot).getInt("hp")>0,"real owned potion consumed and target revived");
            }else{
                for(int i=0;i<8&&!life(alive,downSlot).equals("LOST");i++){
                    await(()->stable(a,b)&&a.f().getInt("dueSlot")==survivor,a,b);
                    long rev=alive.f().getLong("revision");
                    long seq=alive.client.submit(Kind.WAIT,-1,0);
                    check(seq>=0,"survivor sends personal wait");
                    await(()->alive.event(aliveId,"WAIT",rev)!=null,a,b);
                }
                await(()->stable(a,b)&&life(a,downSlot).equals("LOST")&&life(b,downSlot).equals("LOST"),a,b);
                check(down.f().getBoolean("spectator")&&!alive.f().getBoolean("spectator"),"lost hero spectates independently");
                check(potionCount(alive)==count,"bleedout does not consume potion");
                down.close();
                long rev=alive.f().getLong("revision");
                long seq=alive.client.submit(Kind.WAIT,-1,0);
                check(seq>=0,"survivor may continue without spectator connection");
                await(()->alive.event(aliveId,"WAIT",rev)!=null,alive);
                check(!alive.f().getBoolean("paused"),"spectator disconnect does not pause");
            }
            System.out.println("PASS native rescue network slot="+downSlot+" "+args[1]+" actual lethal damage, private input and survivor clock");
        }finally{
            server.close();authority.join(10000);
        }
        check(!authority.isAlive()&&failure.get()==null,"authority closed cleanly: "+failure.get());
    }
}
