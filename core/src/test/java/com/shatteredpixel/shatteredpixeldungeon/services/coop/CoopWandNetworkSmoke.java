package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Genuine two TCP clients; enemy placement is a fixture, the wand is the native mage starting staff. */
public final class CoopWandNetworkSmoke {
    static JsonValue staff(JsonValue f) {
        for(JsonValue i:f.get("inventory"))if(i.getBoolean("zapAllowed",false))return i;
        throw new AssertionError("mage staff not offered on wire");
    }
    static JsonValue enemy(JsonValue f) {
        for(JsonValue e:f.get("entities"))if(e.getBoolean("hostile"))return e;
        throw new AssertionError("no visible native hostile");
    }
    public static void main(String[] args)throws Exception{
        String token0=CoopNativeServer.newToken(),token1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,token0,token1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-wand-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob mob:run.floor.mobs.toArray(new Mob[0]))if(mob.alignment==Char.Alignment.ENEMY)mob.destroyWithoutRewards();
                    Hero mage=run.party.heroes()[1],other=run.party.heroes()[0];
                    Wand wand=((MagesStaff)mage.belongings.weapon).wand();
                    run.party.refreshVision();
                    int target=-1;
                    for(int i=0;i<run.floor.length();i++){
                        if(!run.floor.insideMap(i)||!run.floor.passable[i]||run.floor.pit[i]
                                ||Actor.findChar(i)!=null||run.floor.heaps.get(i)!=null||run.floor.traps.get(i)!=null
                                ||!mage.fieldOfView[i]||!other.fieldOfView[i]||run.floor.distance(mage.pos,i)<2)continue;
                        Ballistica path=new Ballistica(mage.pos,i,wand.collisionProperties(i));
                        if(path.path.contains(i)&&path.path.indexOf(i)<=path.dist){target=i;break;}
                    }
                    check(target>=0,"fixture visible from both perspectives");
                    Rat rat=new Rat();rat.pos=target;rat.HT=rat.HP=500;rat.state=rat.PASSIVE;
                    run.floor.mobs.add(rat);Actor.add(rat);run.party.refreshVision();
                    server.serve(run);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"wand-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,token0);Remote b=new Remote(server.port(),1,token1)){
            await(()->stable(a,b),a,b);
            for(int tries=0;a.f().getInt("dueSlot")!=1&&tries<12;tries++){
                long rev=a.f().getLong("revision");
                int id=player(a.f(),0).getInt("id");
                check(a.client.submit(Kind.WAIT,-1,0)>=0,"warrior waits for mage turn");
                await(()->a.event(id,"WAIT",rev)!=null,a,b);
                await(()->stable(a,b),a,b);
            }
            await(()->stable(a,b)&&b.f().getInt("dueSlot")==1,a,b);
            JsonValue w=staff(b.f()), enemy=enemy(b.f());
            int handle=w.getInt("handle"),charge=w.getInt("wandCharges"),cell=enemy.getInt("cell"),hp=enemy.getInt("hp");
            check(charge>0,"native initial staff charged");
            int foreign=a.f().get("inventory").child.getInt("handle");
            long invalid=b.client.submit(Kind.ZAP_WAND,foreign,cell);
            await(()->b.rejected(invalid),a,b);
            check(staff(b.f()).getInt("wandCharges")==charge,"foreign handle cannot spend own charge");
            long rev=b.f().getLong("revision");
            int actor=player(b.f(),1).getInt("id");
            long seq=b.client.submit(Kind.ZAP_WAND,handle,cell);
            await(()->a.event(actor,"ZAP_WAND",rev)!=null&&b.event(actor,"ZAP_WAND",rev)!=null,a,b);
            JsonValue e0=a.event(actor,"ZAP_WAND",rev),e1=b.event(actor,"ZAP_WAND",rev);
            check(e0.getInt("targetCell")==cell&&e1.getInt("targetCell")==cell&&e0.getInt("targetId")==-1&&e1.getInt("targetId")==-1,"shared cast cell not private handle");
            check(e0.getLong("actionId")==e1.getLong("actionId")&&e0.getLong("inputSequence")==-1&&e1.getLong("inputSequence")==seq,"same committed action, private sequence");
            check(staff(b.f()).getInt("wandCharges")==charge-1&&enemy(b.f()).getInt("hp")<hp&&enemy(a.f()).getInt("hp")==enemy(b.f()).getInt("hp"),"same real hp, caster charge debited");
            for(JsonValue i:a.f().get("inventory"))check(i.getInt("handle")!=handle,"partner never receives staff handle");
            System.out.println("PASS native two TCP clients: remote mage's real staff, forged handle rejection, synchronized cast event and enemy HP, private charge");
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
    /** Closed-gate native specialization fixture; only the actual wire actions advance the engine. */
    public static final class StaffTalentNetworkSmoke {
        static JsonValue buff(Remote r,int icon){
            for(JsonValue row:r.f().get("selfBuffDetails"))if(row.getInt("icon")==icon)return row;
            return null;
        }
        static void commit(Remote a,Remote b,int slot,Kind kind,int source,int arg)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,slot);
            Remote h=slot==0?a:b,p=slot==0?b:a;
            int id=player(h.f(),slot).getInt("id");
            long rev=h.f().getLong("revision"),seq=h.client.submit(kind,source,arg);
            await(()->h.event(id,kind.name(),rev)!=null&&p.event(id,kind.name(),rev)!=null,a,b);
            JsonValue own=h.event(id,kind.name(),rev),other=p.event(id,kind.name(),rev);
            check(own.getLong("actionId")==other.getLong("actionId")&&own.getLong("inputSequence")==seq
                    &&other.getLong("inputSequence")==-1,"native authoritative action and private sequence");
            if(kind==Kind.ZAP_WAND)check(own.getInt("targetCell")==arg&&other.getInt("targetCell")==arg
                    &&own.getInt("targetId")==-1&&other.getInt("targetId")==-1,"one native cast, no private staff handle");
            await(()->stable(a,b),a,b);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            String token0=CoopNativeServer.newToken(),token1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,token0,token1);AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-battlemage-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.StaffTalentSmoke.fixture(run,slot,true);
                        server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"staff-talent-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,token0);Remote b=new Remote(server.port(),1,token1)){
                CoopFreerunnerNetworkSmoke.due(a,b,slot);
                Remote h=slot==0?a:b,p=slot==0?b:a;
                int focus=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.FOCUSED_CASTING,
                        arcane=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.ARCANE_CONFLUENCE;
                int handle=staff(h.f()).getInt("handle"),other=staff(p.f()).getInt("handle"),cell=enemy(h.f()).getInt("cell");
                int hp=enemy(h.f()).getInt("hp"),peerCharge=staff(p.f()).getInt("wandCharges");
                long denied=h.client.submit(Kind.ZAP_WAND,other,cell);await(()->h.rejected(denied),a,b);
                commit(a,b,slot,Kind.ZAP_WAND,handle,cell);
                check("+1".equals(buff(h,focus).getString("metric"))&&buff(p,focus)==null
                        &&staff(p.f()).getInt("wandCharges")==peerCharge&&enemy(h.f()).getInt("hp")<hp,"native personal focus, real HP and no foreign debit");
                commit(a,b,slot,Kind.ZAP_WAND,staff(h.f()).getInt("handle"),cell);
                check("+2".equals(buff(h,focus).getString("metric"))&&buff(p,focus)==null,"native half-price repeat cast increments owner focus");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),slot,slot==0?token0:token1)){
                    Remote x=slot==0?back:p,y=slot==0?p:back;
                    await(()->stable(x,y),x,y);
                    check("+2".equals(buff(back,focus).getString("metric"))&&buff(p,focus)==null,"native focus state retained on reconnect");
                    commit(x,y,slot,Kind.ATTACK,enemy(back.f()).getInt("id"),0);
                    check(buff(back,focus)==null&&buff(back,arcane)!=null&&buff(p,arcane)==null,"real staff melee changes only owner's state to gathering");
                    commit(x,y,slot,Kind.ZAP_WAND,staff(back.f()).getInt("handle"),cell);
                    check(buff(back,arcane)==null&&"+1".equals(buff(back,focus).getString("metric"))&&buff(p,focus)==null,"authentic cast cancels gathering and starts focus again");
                }
            }finally {
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
            System.out.println("PASS closed-gate actual TCP staff focus/confluence, ownership and reconnect seat "+slot);
        }
    }

}
