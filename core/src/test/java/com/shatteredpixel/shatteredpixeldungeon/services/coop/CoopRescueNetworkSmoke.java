package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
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
    static boolean giftTile(CoopGeneratedRun r,int cell){
        if(!r.floor.insideMap(cell)||r.floor.heaps.get(cell)!=null||r.floor.traps.get(cell)!=null)return false;
        int t=r.floor.map[cell];
        return t==Terrain.EMPTY||t==Terrain.EMPTY_DECO||t==Terrain.GRASS||t==Terrain.HIGH_GRASS;
    }
    static void positionGiftFixture(CoopGeneratedRun r,Hero donor,Hero receiver){
        int w=r.floor.width();
        for(int cell=0;cell<r.floor.length();cell++)if(giftTile(r,cell)){
            int b=cell+1,aside=cell+w;
            if(r.floor.adjacent(cell,b)&&r.floor.adjacent(cell,aside)&&r.floor.adjacent(b,aside)
                    &&giftTile(r,b)&&giftTile(r,aside)){
                donor.pos=cell;receiver.pos=b;return;
            }
        }
        throw new AssertionError("no safe generated three-square gift fixture");
    }
    static int giftAside(JsonValue f,int donor,int receiver){
        int d=player(f,donor).getInt("cell"),r=player(f,receiver).getInt("cell"),w=f.getInt("width");
        for(int c=0;c<f.get("terrain").size;c++){
            if(c==d||c==r||Math.max(Math.abs(c%w-d%w),Math.abs(c/w-d/w))!=1
                    ||Math.max(Math.abs(c%w-r%w),Math.abs(c/w-r/w))!=1)continue;
            int t=f.get("terrain").getInt(c);
            if(t==Terrain.EMPTY||t==Terrain.EMPTY_DECO||t==Terrain.GRASS||t==Terrain.HIGH_GRASS)return c;
        }
        return -1;
    }
    static void exchangeGift(Remote a,Remote b,Remote donor,Remote receiver,int donorSlot)throws Exception{
        await(()->stable(a,b),a,b);
        check(potionCount(donor)==2&&potionCount(receiver)==0,"two real donated-stock fixture bottles, no receiver stock");
        int cell=player(donor.f(),donorSlot).getInt("cell"),handle=-1;
        for(JsonValue i:donor.f().get("inventory"))if("PotionOfHealing".equals(i.getString("knownType","")))handle=i.getInt("handle");
        check(handle>0,"private stock handle");
        reachTurn(a,b,donorSlot);
        long drop=donor.client.submit(Kind.DROP_ITEM,handle,1);
        check(drop>=0,"one actual native drop sent");
        await(()->donor.ack(drop,true)&&potionCount(donor)==1&&groundAt(donor.f(),donorSlot)!=null,a,b);
        JsonValue heap=groundAt(donor.f(),donorSlot);
        int ground=heap.getInt("itemHandle");
        check(ground>0&&heap.getInt("itemQuantity")==1,"one exact exposed physical potion");
        reachTurn(a,b,donorSlot);
        int aside=giftAside(donor.f(),donorSlot,1-donorSlot);
        check(aside>=0&&donor.client.submit(Kind.CELL,aside,0)>=0,"donor steps aside");
        await(()->stable(a,b)&&player(donor.f(),donorSlot).getInt("cell")==aside,a,b);
        reachTurn(a,b,1-donorSlot);
        check(receiver.client.submit(Kind.CELL,cell,0)>=0,"receiver approaches exact shared bottle");
        await(()->player(receiver.f(),1-donorSlot).getInt("cell")==cell,a,b);
        if(potionCount(receiver)==0){
            reachTurn(a,b,1-donorSlot);
            check(receiver.client.submit(Kind.PICKUP_ITEM,ground,0)>=0,"recipient uses actual shared ground handle");
            await(()->potionCount(receiver)==1,a,b);
        }
        check(potionCount(donor)==1&&potionCount(receiver)==1,"exact one bottle transferred across TCP; no duplication");
    }
    public static void main(String[] args)throws Exception {
        int downSlot=Integer.parseInt(args[0]),survivor=1-downSlot;
        boolean gift=args[1].equals("gift"),rescue=args[1].equals("rescue")||gift,noPotion=args[1].equals("no-potion");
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
                    if(gift)positionGiftFixture(run,down,alive);
                    if(!noPotion){
                        PotionOfHealing potion=new PotionOfHealing();potion.identify(false);
                        if(gift)potion.quantity(2);
                        check(potion.collect((gift?down:alive).belongings.backpack),"owned real healing potion");
                    }
                    run.party.refreshVision();
                    Actor.addDelayed(new Actor(){
                        {actPriority=VFX_PRIO;}
                        @Override protected boolean act(){
                            if(gift&&alive.belongings.getItem(PotionOfHealing.class)==null){spend(1f);return true;}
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
            if(gift)exchangeGift(a,b,down,alive,downSlot);
            // If the next hero boundary precedes the scheduled fixture event,
            // advance only ordinary real waits until native lethal damage.
            if(gift)for(int i=0;i<4;i++){
                await(()->stable(a,b),a,b);
                if(life(a,downSlot).equals("DOWNED"))break;
                Remote due=a.f().getInt("dueSlot")==0?a:b;
                long rev=due.f().getLong("revision");
                int id=player(due.f(),due.client.slot()).getInt("id");
                check(due.client.submit(Kind.WAIT,-1,0)>=0,"wait for native fixture event");
                await(()->due.event(id,"WAIT",rev)!=null,a,b);
            }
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
                if(gift)check(potionCount(down)==1,"gift donor's private reserve remains after rescue");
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
