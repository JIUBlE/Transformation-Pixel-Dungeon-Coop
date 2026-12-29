package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

public final class CoopMissileNetworkSmoke {
    static String family="ThrowingKnife";
    static JsonValue missile(Remote remote){
        for(JsonValue i:remote.f().get("inventory"))if(family.equals(i.getString("knownType","")))return i;
        throw new AssertionError("missing private physical "+family);
    }
    static MissileWeapon special(){
        switch(family){
            case "LuckyCoin":return new LuckyCoin();
            case "SlimeBall":return new SlimeBall();
            case "DamageGear":return new DamageGear();
            default:throw new IllegalArgumentException(family);
        }
    }
    static boolean hasBuff(JsonValue entity,String name){
        for(JsonValue b:entity.get("buffs"))if(name.equals(b.asString()))return true;
        return false;
    }
    static void checkEffect(Remote a,Remote b,int target){
        if("LuckyCoin".equals(family)){
            check(hasBuff(player(a.f(),1),"LuckyStrikeTracker")&&hasBuff(player(b.f(),1),"LuckyStrikeTracker")
                    &&!hasBuff(player(a.f(),0),"LuckyStrikeTracker"),"both views show only shooter native lucky status");
        }else if("SlimeBall".equals(family)){
            check(hasBuff(enemy(a,target),"SlimeOoze")&&hasBuff(enemy(b,target),"SlimeOoze"),"both views show native enemy ooze");
        }else if("DamageGear".equals(family)){
            check(enemy(a,target).getInt("hp")<500,"actual native gear damage");
        }
    }
    static JsonValue enemy(Remote r,int cell){
        for(JsonValue e:r.f().get("entities"))if(e.getInt("cell")==cell&&e.getBoolean("hostile"))return e;
        throw new AssertionError("missing enemy");
    }
    static JsonValue heap(Remote r,int cell){
        for(JsonValue h:r.f().get("heaps"))if(h.getInt("cell")==cell)return h;
        throw new AssertionError("missing landed item");
    }
    static void due(Remote a,Remote b,int slot)throws Exception{
        await(()->stable(a,b),a,b);
        for(int i=0;a.f().getInt("dueSlot")!=slot&&i<16;i++){
            Remote d=a.f().getInt("dueSlot")==0?a:b;
            int id=player(d.f(),d.client.slot()).getInt("id");long rev=d.f().getLong("revision");
            d.client.submit(Kind.WAIT,-1,0);await(()->d.event(id,"WAIT",rev)!=null,a,b);await(()->stable(a,b),a,b);
        }
        check(a.f().getInt("dueSlot")==slot,"requested shooter due");
    }
    static void fire(Remote a,Remote b,int cell)throws Exception{
        due(a,b,1);long rev=b.f().getLong("revision");
        int id=player(b.f(),1).getInt("id");long seq=b.client.submit(Kind.THROW_MISSILE,missile(b).getInt("handle"),cell);
        await(()->b.event(id,"THROW_MISSILE",rev)!=null&&a.event(id,"THROW_MISSILE",rev)!=null,a,b);
        JsonValue e=b.event(id,"THROW_MISSILE",rev),other=a.event(id,"THROW_MISSILE",rev);
        check(e.getLong("actionId")==other.getLong("actionId")&&e.getLong("inputSequence")==seq&&other.getLong("inputSequence")==-1
                &&e.getInt("targetCell")==cell&&e.get("castTrace").size>=2,"shared receipt and private sequence");
        await(()->stable(a,b),a,b);
    }
    public static void main(String[] args)throws Exception{
        if(args.length>0)family=args[0];
        if(!family.equals("ThrowingKnife"))special(); // validate requested controlled fixture family
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-missile-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                    for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    Hero owner=run.party.heroes()[1],partner=run.party.heroes()[0];
                    int c=CoopWandAreaSmoke.blastCenter(run),w=run.floor.width();
                    owner.pos=c-2;partner.pos=c-w;owner.HT=owner.HP=100;partner.HT=partner.HP=100;
                    Rat rat=new Rat();rat.pos=c+1;rat.HT=rat.HP=500;rat.state=rat.PASSIVE;
                    if(!family.equals("ThrowingKnife")){
                        rat.defenseSkill=0;
                        for(Hero h:run.party.heroes()){
                            MissileWeapon m=special();m.identify();m.quantity(3);
                            check(m.collect(h.belongings.backpack),"native physical "+family+" fixture");
                        }
                    }
                    run.floor.mobs.add(rat);Actor.add(rat);run.party.refreshVision();server.serve(run);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"missile-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            due(a,b,1);
            int at=player(b.f(),1).getInt("cell"),c=at+2,empty=c+b.f().getInt("width"),ally=player(b.f(),0).getInt("cell");
            int hb=missile(b).getInt("handle"),ha=missile(a).getInt("handle");
            check(ha!=hb&&missile(a).getBoolean("missileAllowed")&&missile(b).getBoolean("missileAllowed"),"independent physical handles");
            long forged=b.client.submit(Kind.THROW_MISSILE,ha,c+1);await(()->b.rejected(forged),a,b);
            long friendly=b.client.submit(Kind.THROW_MISSILE,hb,ally);await(()->b.rejected(friendly),a,b);
            check(missile(b).getInt("quantity")==3,"rejection spends no ammo");
            fire(a,b,empty);
            check(missile(b).getInt("quantity")==2&&missile(a).getInt("quantity")==3
                    &&heap(a,empty).getInt("itemQuantity")==1&&heap(b,empty).getInt("itemQuantity")==1,"same actual landed unit on both clients");
            fire(a,b,c+1);
            int hp=enemy(b,c+1).getInt("hp");
            checkEffect(a,b,c+1);
            check(missile(b).getInt("quantity")==1&&enemy(a,c+1).getInt("hp")==hp,"same world impact and one physical unit");
            b.close();await(()->a.f().getBoolean("paused"),a);
            try(Remote rejoin=new Remote(server.port(),1,t1)){
                await(()->stable(a,rejoin),a,rejoin);
                check(rejoin.f().get("event").get("castTrace").size==0&&missile(rejoin).getInt("quantity")==1
                        &&heap(rejoin,empty).getInt("itemQuantity")==1&&enemy(rejoin,c+1).getInt("hp")==hp,"reconnect never repeats throw or ammo");
                checkEffect(a,rejoin,c+1);
            }
            System.out.println("PASS dual TCP physical missile "+family+": forged/friendly rejection, actual ammo and landing, synchronized impact and reconnect");
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
}
