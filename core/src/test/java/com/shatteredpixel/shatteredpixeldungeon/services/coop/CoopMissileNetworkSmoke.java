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
    /** Two live TCP clients, no synthetic wire frame, owner-only hidden state and native ID receipts. */
    public static final class NinjaIntuitionNetworkSmoke {
        private static final int IMAGE=com.shatteredpixel.shatteredpixeldungeon.actors.CoopMissileSmoke.NinjaIntuitionSmoke.IMAGE;
        private static JsonValue item(Remote r,int id){
            for(JsonValue x:r.f().get("inventory"))if(x.getInt("handle")==id)return x;
            return null;
        }
        private static JsonValue selected(Remote r,int quantity,boolean allowed){
            for(JsonValue x:r.f().get("inventory"))if(x.getInt("image")==IMAGE&&x.getInt("quantity")==quantity&&x.getBoolean("missileAllowed")==allowed)return x;
            throw new AssertionError("missing physical private missile");
        }
        private static void hidden(JsonValue x){
            check(x!=null&&!x.getBoolean("levelKnown")&&x.getInt("displayedLevel")==0&&x.getFloat("missileDurability")==-1
                    &&x.getFloat("missileUseCost")==-1&&!x.getString("knownType","").equals("Kunai"),"actual hidden level/durability/wear on TCP "+x);
        }
        private static void action(Remote a,Remote b,int seat,Kind kind,int handle,int value)throws Exception{
            due(a,b,seat);Remote own=seat==0?a:b,peer=seat==0?b:a;
            long rev=own.f().getLong("revision");int id=player(own.f(),seat).getInt("id");
            long seq=own.client.submit(kind,handle,value);
            await(()->own.event(id,kind.name(),rev)!=null&&peer.event(id,kind.name(),rev)!=null,a,b);
            JsonValue e=own.event(id,kind.name(),rev),p=peer.event(id,kind.name(),rev);
            check(e.getLong("actionId")==p.getLong("actionId")&&e.getLong("inputSequence")==seq
                    &&p.getLong("inputSequence")==-1,"one shared action, private receipt");
            await(()->stable(a,b),a,b);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-intuition-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopMissileSmoke.NinjaIntuitionSmoke.setupTcp(r,seat);
                        server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"intuition-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote own=seat==0?a:b,peer=seat==0?b:a;
                due(a,b,seat);
                int target=player(own.f(),seat).getInt("cell")+3;
                JsonValue allowed=selected(own,4,true),peerAllowed=selected(peer,4,true);
                int handle=allowed.getInt("handle"),foreign=peerAllowed.getInt("handle");
                check(handle!=foreign&&item(peer,handle)==null&&item(own,foreign)==null,"owned handles never appear in peer projection");
                hidden(allowed);hidden(peerAllowed);
                int rejected=0;String publicName=null;
                for(JsonValue x:own.f().get("inventory"))if(x.getInt("image")==IMAGE&&x.getInt("quantity")==3){
                    hidden(x);check(!x.getBoolean("missileAllowed")&&!x.getBoolean("curseKnown")&&!x.getBoolean("cursed"),"all unresolved curse states rejected uniformly");
                    if(publicName==null)publicName=x.getString("displayName");else check(publicName.equals(x.getString("displayName")),"unresolved public same name");
                    long seq=own.client.submit(Kind.THROW_MISSILE,x.getInt("handle"),target);
                    await(()->own.rejected(seq),a,b);check(item(own,x.getInt("handle")).getInt("quantity")==3,"rejected no ammo spent");
                    rejected++;
                }
                check(rejected==2,"two real unresolved stacks including one safe and one cursed");
                long forged=own.client.submit(Kind.THROW_MISSILE,foreign,target);await(()->own.rejected(forged),a,b);
                int tid=com.shatteredpixel.shatteredpixeldungeon.actors.CoopMissileSmoke.NinjaIntuitionSmoke.TALENT_ID;
                action(a,b,seat,Kind.UPGRADE_TALENT,tid,0);action(a,b,seat,Kind.THROW_MISSILE,handle,target);
                JsonValue after=selected(own,3,true);hidden(after);hidden(item(peer,foreign));
                handle=after.getInt("handle");
                check(after.getInt("quantity")==3&&item(peer,foreign).getInt("quantity")==4
                        &&enemy(own,target).getInt("hp")<1000,"native rank1 hit, exact ammo");
                int pre=enemy(own,target).getInt("hp");
                action(a,b,seat,Kind.UPGRADE_TALENT,tid,1);action(a,b,seat,Kind.THROW_MISSILE,handle,target);
                JsonValue identified=selected(own,2,true);handle=identified.getInt("handle");
                check(identified.getBoolean("levelKnown")&&identified.getInt("displayedLevel")==2&&"Kunai".equals(identified.getString("knownType"))
                        &&identified.getFloat("missileDurability")>=0&&identified.getInt("quantity")==2,"rank2 hit reveals actual private level");
                hidden(item(peer,foreign));int hp=enemy(own,target).getInt("hp");float wear=identified.getFloat("missileDurability");
                check(hp<pre&&enemy(peer,target).getInt("hp")==hp,"same native enemy world impact");
                own.close();await(()->peer.f().getBoolean("paused"),peer);
                try(Remote rejoin=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->seat==0?stable(rejoin,peer):stable(peer,rejoin),peer,rejoin);
                    JsonValue x=selected(rejoin,2,true);
                    check(x!=null&&x.getBoolean("levelKnown")&&x.getInt("displayedLevel")==2&&x.getInt("quantity")==2
                            &&x.getFloat("missileDurability")==wear&&enemy(rejoin,target).getInt("hp")==hp
                            &&rejoin.f().get("event").get("castTrace").size==0,"reconnect private ID/durability and no repeated damage");
                    hidden(item(peer,foreign));
                }
                System.out.println("PASS Ninja HUNTING_INTUITION actual dual TCP seat="+seat+" rank1/2, unknown curse secrecy, private level, reconnect");
            }finally{server.close();authority.join(5000);if(failure.get()!=null)throw new AssertionError("intuition authority",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }
    /** Native dual TCP evidence for a visible enchanted ordinary missile's private ID and actual effects. */
    public static final class NinjaVisibleMissileNetworkSmoke {
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String name=args[1];
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-visible-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopMissileSmoke.NinjaVisibleMissileSmoke.prepareTcp(r,seat,name);
                        server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"visible-missile-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote own=seat==0?a:b,peer=seat==0?b:a;due(a,b,seat);
                int at=player(own.f(),seat).getInt("cell"),target=at+3;
                JsonValue x=NinjaIntuitionNetworkSmoke.selected(own,4,true),y=NinjaIntuitionNetworkSmoke.selected(peer,4,true);
                NinjaIntuitionNetworkSmoke.hidden(x);NinjaIntuitionNetworkSmoke.hidden(y);
                int id=x.getInt("handle"),foreign=y.getInt("handle");
                check(id!=foreign&&NinjaIntuitionNetworkSmoke.item(peer,id)==null&&NinjaIntuitionNetworkSmoke.item(own,foreign)==null,"private independent physical handles");
                int rejected=0;String title=null;
                for(JsonValue row:own.f().get("inventory"))if(row.getInt("image")==NinjaIntuitionNetworkSmoke.IMAGE&&row.getInt("quantity")==3){
                    NinjaIntuitionNetworkSmoke.hidden(row);
                    check(!row.getBoolean("missileAllowed")&&!row.getBoolean("curseKnown")&&!row.getBoolean("cursed"),"uniform unresolved visible enchant permission");
                    if(title==null)title=row.getString("displayName");else check(title.equals(row.getString("displayName")),"same visible name no hidden curse leakage");
                    long seq=own.client.submit(Kind.THROW_MISSILE,row.getInt("handle"),target);await(()->own.rejected(seq),a,b);rejected++;
                }
                check(rejected==2,"two unresolved curse states");
                long forged=own.client.submit(Kind.THROW_MISSILE,foreign,target);await(()->own.rejected(forged),a,b);
                int ownHp=player(own.f(),seat).getInt("hp"),peerHp=player(peer.f(),1-seat).getInt("hp");
                NinjaIntuitionNetworkSmoke.action(a,b,seat,Kind.THROW_MISSILE,id,target);
                JsonValue identified=NinjaIntuitionNetworkSmoke.selected(own,3,true),other=NinjaIntuitionNetworkSmoke.selected(peer,4,true);
                check(identified.getBoolean("levelKnown")&&identified.getInt("displayedLevel")==2&&identified.getFloat("missileDurability")>=0,"native private ID after actual projectile");
                NinjaIntuitionNetworkSmoke.hidden(other);
                Class<?> effect=com.shatteredpixel.shatteredpixeldungeon.actors.CoopMissileSmoke.NinjaVisibleMissileSmoke.status(name);
                if(effect==null){
                    check(player(own.f(),seat).getInt("hp")>ownHp&&player(peer.f(),1-seat).getInt("hp")==peerHp,"both client owner-only heal");
                }else{
                    String buff=effect.getSimpleName();JsonValue va="Blocking".equals(name)?player(own.f(),seat):enemy(own,target),vb="Blocking".equals(name)?player(peer.f(),seat):enemy(peer,target);
                    check(hasBuff(va,buff)&&hasBuff(vb,buff),"both views actual native "+buff);
                }
                int hp=enemy(own,target).getInt("hp");float wear=identified.getFloat("missileDurability");
                check(enemy(peer,target).getInt("hp")==hp,"both world damage views");
                own.close();await(()->peer.f().getBoolean("paused"),peer);
                try(Remote rejoin=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->seat==0?stable(rejoin,peer):stable(peer,rejoin),rejoin,peer);
                    JsonValue again=NinjaIntuitionNetworkSmoke.selected(rejoin,3,true);
                    check(again.getBoolean("levelKnown")&&again.getInt("displayedLevel")==2&&again.getFloat("missileDurability")==wear
                            &&enemy(rejoin,target).getInt("hp")==hp&&rejoin.f().get("event").get("castTrace").size==0,"reconnect retains native item ID/wear and no repeated impact");
                    NinjaIntuitionNetworkSmoke.hidden(NinjaIntuitionNetworkSmoke.selected(peer,4,true));
                }
                System.out.println("PASS visible native missile dual TCP "+name+" seat="+seat);
            }finally{server.close();authority.join(5000);if(failure.get()!=null)throw new AssertionError("visible missile authority",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }
}
