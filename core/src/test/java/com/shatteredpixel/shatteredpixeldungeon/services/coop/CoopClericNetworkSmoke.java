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

    public static final class FriarSpray {
        static JsonValue item(Remote r,String type){
            for(JsonValue row:r.f().get("inventory"))if(type.equals(row.getString("knownType","")))return row;
            throw new AssertionError("missing own "+type);
        }
        static String reason(Remote r){
            for(JsonValue row:r.f().get("selfBuffDetails"))if(row.getInt("icon")==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.REASON)return row.getString("metric");
            throw new AssertionError("missing owner Reason");
        }
        static JsonValue perform(Remote a,Remote b,int slot,Kind kind,int handle,int q)throws Exception{
            CoopMissileNetworkSmoke.due(a,b,slot);
            Remote owner=slot==0?a:b,other=slot==0?b:a;int id=player(owner.f(),slot).getInt("id");
            long rev=owner.f().getLong("revision"),seq=owner.client.submit(kind,handle,q);
            await(()->owner.event(id,kind.name(),rev)!=null&&other.event(id,kind.name(),rev)!=null,a,b);
            JsonValue e=owner.event(id,kind.name(),rev),peer=other.event(id,kind.name(),rev);
            check(e.getLong("inputSequence")==seq&&peer.getLong("inputSequence")==-1&&e.getLong("actionId")==peer.getLong("actionId"),"owner sequence and identical real effect");
            if(kind==Kind.SPRAY_GUN||kind==Kind.SHOOT_TATTEKI)check(e.getInt("targetCell")==q&&peer.getInt("targetCell")==q&&e.get("castTrace").size>0,"shared visible ranged trace");
            else check(e.getInt("targetCell")==-1&&e.getInt("targetId")==-1,"no inventory handles in action");
            await(()->stable(a,b),a,b);return e;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>1&&args[1].equals("actual");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-friar-tcp-"),"0.3.2fix1",1006);
                    HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.FriarSpray.fixture(r,actual);
                        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                        int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();h.pos=c;p.pos=c-w;h.HT=h.HP=100;p.HT=100;p.HP=40;h.lvl=10;
                        h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Reason.class).reason=80;
                        p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Reason.class).reason=65;
                        for(Hero hero:new Hero[]{h,p}){
                            com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing potion=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing();potion.identify();check(potion.collect(hero.belongings.backpack),"known potion");
                        }
                        com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHaste haste=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHaste();haste.identify();check(haste.collect(h.belongings.backpack),"known haste");
                        com.shatteredpixel.shatteredpixeldungeon.Dungeon.energy=1;r.party.refreshVision();server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);server.close();}
            });auth.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                int gun=item(h,"SprayGun").getInt("handle"),peerGun=item(p,"SprayGun").getInt("handle"),ally=player(h.f(),1-seat).getInt("cell"),cell=player(h.f(),seat).getInt("cell");
                check(gun!=peerGun&&item(h,"SprayGun").getInt("sprayCap")==8&&item(p,"SprayGun").getInt("sprayCap")==6&&reason(h).equals("80/100")&&reason(p).equals("65/100"),"private cap and Reason");
                long forged=h.client.submit(Kind.SPRAY_LOAD_POTION,gun,item(p,"PotionOfHealing").getInt("handle"));
                await(()->h.rejected(forged),a,b);
                perform(a,b,seat,Kind.SPRAY_LOAD_POTION,gun,item(h,"PotionOfHealing").getInt("handle"));
                check(item(h,"SprayGun").getString("sprayLoaded").equals("HEALING")&&item(h,"SprayGun").getInt("sprayCharge")==8,"native potion load");
                perform(a,b,seat,Kind.SPRAY_GUN,gun,ally);
                check(player(a.f(),1-seat).getInt("hp")==80&&player(b.f(),1-seat).getInt("hp")==80&&item(h,"SprayGun").getInt("sprayCharge")==7&&item(p,"SprayGun").getInt("sprayCharge")==6,"same allied heal and owner charge");
                perform(a,b,seat,Kind.SPRAY_LOAD_POTION,gun,item(h,"PotionOfHaste").getInt("handle"));
                perform(a,b,seat,Kind.SPRAY_GUN,gun,cell+1);
                perform(a,b,seat,Kind.SPRAY_GUN,gun,cell+1);
                perform(a,b,seat,Kind.SPRAY_LOAD_ENERGY,gun,0);
                check(reason(h).equals("75/100")&&reason(p).equals("65/100")&&item(h,"SprayGun").getInt("sprayCharge")==8&&h.f().getInt("energy")==0,"shared energy then owner sanity");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote restored=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(p,restored),p,restored);
                    check(reason(restored).equals("75/100")&&item(restored,"SprayGun").getInt("sprayCharge")==8&&item(restored,"SprayGun").getString("sprayLoaded").equals("HASTE"),"exact reconnect state");
                    check(restored.event(player(restored.f(),seat).getInt("id"),Kind.SPRAY_GUN.name(),-1)==null,"no replay");
                }
                System.out.println("PASS actual dual TCP Friar seat="+seat+" actual="+actual);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }

    public static final class AlchemistCone {
        static JsonValue entity(Remote r,int id){
            for(JsonValue e:r.f().get("entities"))if(e.getInt("id")==id)return e;
            throw new AssertionError("missing visible enemy");
        }
        static String shield(Remote r){
            for(JsonValue row:r.f().get("selfBuffDetails"))
                if(row.getInt("icon")==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.ENERGY_SHIELD)return row.getString("metric");
            return "";
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>1&&args[1].equals("actual");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-alchemist-tcp-"),"0.3.2fix1",1006);
                    HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.AlchemistCone.fixture(r,seat,actual);
                        server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);server.close();}
            });auth.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                int gun=FriarSpray.item(h,"SprayGun").getInt("handle"),peerGun=FriarSpray.item(p,"SprayGun").getInt("handle");
                int cell=player(h.f(),seat).getInt("cell"),ally=player(h.f(),1-seat).getInt("cell"),w=h.f().getInt("width");
                int x=CoopMissileNetworkSmoke.enemy(h,cell+1).getInt("id"),y=CoopMissileNetworkSmoke.enemy(h,cell+2-w).getInt("id");
                check(gun!=peerGun&&FriarSpray.item(h,"SprayGun").getBoolean("sprayAllowed")&&FriarSpray.item(p,"SprayGun").getBoolean("sprayAllowed"),"both private cone handles");
                long forged=h.client.submit(Kind.SPRAY_LOAD_POTION,gun,FriarSpray.item(p,"PotionOfHealing").getInt("handle"));
                await(()->h.rejected(forged),a,b);
                FriarSpray.perform(a,b,seat,Kind.SPRAY_LOAD_POTION,gun,FriarSpray.item(h,"PotionOfHealing").getInt("handle"));
                JsonValue cast=FriarSpray.perform(a,b,seat,Kind.SPRAY_GUN,gun,cell+3);
                check(cast.get("castTrace").size>6&&player(a.f(),1-seat).getInt("hp")==100&&player(b.f(),1-seat).getInt("hp")==100
                        &&player(a.f(),1-seat).getInt("shield")>0&&player(a.f(),1-seat).getInt("shield")==player(b.f(),1-seat).getInt("shield")
                        &&player(a.f(),1-seat).getInt("cell")==ally&&entity(a,x).getInt("hp")<1000&&entity(a,y).getInt("hp")<1000
                        &&entity(a,x).getInt("hp")==entity(b,x).getInt("hp")&&entity(a,y).getInt("hp")==entity(b,y).getInt("hp"),"shared cone healing and two real impacts");
                FriarSpray.perform(a,b,seat,Kind.SPRAY_LOAD_POTION,gun,FriarSpray.item(h,"PotionOfStrength").getInt("handle"));
                FriarSpray.perform(a,b,seat,Kind.SPRAY_GUN,gun,cell+3);
                FriarSpray.perform(a,b,seat,Kind.SPRAY_LOAD_ENERGY,gun,0);
                check(FriarSpray.item(h,"SprayGun").getInt("sprayCharge")==8&&FriarSpray.item(p,"SprayGun").getInt("sprayCharge")==6
                        &&shield(h).equals("2")&&shield(p).isEmpty()&&FriarSpray.reason(h).equals("75/100")&&FriarSpray.reason(p).equals("65/100"),"private shield, cap and cost");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote restored=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(p,restored),p,restored);
                    check(shield(restored).equals("2")&&FriarSpray.reason(restored).equals("75/100")
                            &&FriarSpray.item(restored,"SprayGun").getString("sprayLoaded").equals("STRENGTH"),"exact reconnect cone resources");
                    check(restored.event(player(restored.f(),seat).getInt("id"),Kind.SPRAY_GUN.name(),-1)==null,"no repeated cast");
                }
                System.out.println("PASS dual TCP native Alchemist seat="+seat+" actual="+actual);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }

    public static final class PiousRitual {
        static JsonValue dagger(Remote r){return FriarSpray.item(r,"RitualDagger");}
        static JsonValue action(Remote a,Remote b,int seat,Kind kind,int cell)throws Exception{
            CoopMissileNetworkSmoke.due(a,b,seat);
            Remote h=seat==0?a:b,p=seat==0?b:a;
            int id=player(h.f(),seat).getInt("id");long rev=h.f().getLong("revision"),seq=h.client.submit(kind,dagger(h).getInt("handle"),cell);
            await(()->h.event(id,kind.name(),rev)!=null&&p.event(id,kind.name(),rev)!=null,a,b);
            JsonValue e=h.event(id,kind.name(),rev),f=p.event(id,kind.name(),rev);
            check(e.getLong("actionId")==f.getLong("actionId")&&e.getLong("inputSequence")==seq&&f.getLong("inputSequence")==-1
                    &&e.getInt("targetCell")==cell&&f.getInt("targetCell")==cell&&e.getInt("targetId")==-1
                    &&e.get("castTrace").size>=2&&f.get("castTrace").size>=2,"dual audience actual melee receipt, no private handle");
            await(()->stable(a,b),a,b);return e;
        }
        static int remaining(Remote r){return dagger(r).getInt("ritualRemaining");}
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>1&&args[1].equals("actual");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-pious-tcp-"),"0.3.2fix1",1006);
                    HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.PiousRitual.networkFixture(r,seat,actual);
                        server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);server.close();}
            });auth.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                int cell=player(h.f(),seat).getInt("cell"),ally=player(h.f(),1-seat).getInt("cell");
                int gun=dagger(h).getInt("handle"),peer=dagger(p).getInt("handle");
                check(gun!=peer&&remaining(h)==1&&remaining(p)==13&&dagger(h).getBoolean("ritualAttackAllowed")&&!dagger(h).getBoolean("ritualStabAllowed")
                        &&!dagger(p).getBoolean("ritualStabAllowed"),"private genuine pre-earned progress");
                long forged=h.client.submit(Kind.RITUAL_ATTACK,peer,cell+1);await(()->h.rejected(forged),a,b);
                long notReady=h.client.submit(Kind.RITUAL_STAB,gun,cell-1);await(()->h.rejected(notReady),a,b);
                long friendly=h.client.submit(Kind.RITUAL_ATTACK,gun,ally);await(()->h.rejected(friendly),a,b);
                for(int i=0;i<20&&remaining(h)>0;i++)action(a,b,seat,Kind.RITUAL_ATTACK,cell+1);
                check(remaining(h)==0&&remaining(p)==13&&dagger(h).getBoolean("ritualStabAllowed")&&!dagger(p).getBoolean("ritualStabAllowed"),"real TCP kill unlocks owner ritual");
                int hp=CoopMissileNetworkSmoke.enemy(h,cell-1).getInt("hp");
                action(a,b,seat,Kind.RITUAL_STAB,cell-1);
                int lost=hp-CoopMissileNetworkSmoke.enemy(h,cell-1).getInt("hp");
                check(lost>0&&CoopMissileNetworkSmoke.enemy(p,cell-1).getInt("hp")==hp-lost
                        &&remaining(h)==13&&remaining(p)==13&&!dagger(h).getBoolean("ritualStabAllowed")
                        &&Integer.parseInt(FriarSpray.reason(h).split("/")[0])>=70&&FriarSpray.reason(p).equals("65/100"),"real special impact and personal Reason/charge");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote restored=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(p,restored),p,restored);
                    check(remaining(restored)==13&&!dagger(restored).getBoolean("ritualStabAllowed")
                            &&CoopMissileNetworkSmoke.enemy(restored,cell-1).getInt("hp")==hp-lost,"reconnect preserves authoritative result");
                    check(restored.event(player(restored.f(),seat).getInt("id"),Kind.RITUAL_STAB.name(),-1)==null,"no replay after reconnect");
                }
                System.out.println("PASS dual TCP native Pious ritual seat="+seat+" actual="+actual);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }
    public static final class PiousPromotion {
        private static boolean hasSubclass(JsonValue choices,int id){for(JsonValue value:choices)if(value.asInt()==id)return true;return false;}
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=true; // Production admission regression.
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-pious-promotion-tcp-"),"0.3.2fix1",1006);
                    HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.PiousPromotion.networkFixture(r,seat,actual);
                        server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);server.close();}
            });auth.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                int gun=FriarSpray.item(h,"SprayGun").getInt("handle"),peer=FriarSpray.item(p,"SprayGun").getInt("handle");
                int ally=player(h.f(),1-seat).getInt("cell");
                int choice=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.PIOUS.ordinal()+1;
                if(actual)check(h.f().getString("subclass").equals("NONE")&&h.f().get("availableSubclasses").size==2
                        &&hasSubclass(h.f().get("availableSubclasses"),choice)
                        &&hasSubclass(h.f().get("availableSubclasses"),com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.ALCHEMIST.ordinal()+1),"real selected owner eligible");
                FriarSpray.perform(a,b,seat,Kind.SPRAY_LOAD_POTION,gun,FriarSpray.item(h,"PotionOfHealing").getInt("handle"));
                if(actual)FriarSpray.perform(a,b,seat,Kind.CHOOSE_SUBCLASS,choice,0);
                check(h.f().getString("subclass").equals("PIOUS")&&p.f().getString("subclass").equals("NONE")
                        &&FriarSpray.item(h,"SprayGun").getInt("handle")==gun&&FriarSpray.item(h,"SprayGun").getString("sprayLoaded").equals("HEALING")
                        &&FriarSpray.item(h,"RitualDagger").getInt("ritualRemaining")==13,"personal native promotion keeps exact gun handle and kit");
                check(h.f().get("availableSubclasses").size==0&&gun!=peer,"no repeated mastery");
                CoopMissileNetworkSmoke.due(a,b,seat);
                long repeat=h.client.submit(Kind.CHOOSE_SUBCLASS,choice,0);await(()->h.rejected(repeat),a,b);
                long forged=h.client.submit(Kind.SPRAY_GUN,peer,ally);await(()->h.rejected(forged),a,b);
                FriarSpray.perform(a,b,seat,Kind.SPRAY_GUN,gun,ally);
                check(player(a.f(),1-seat).getInt("hp")==80&&player(b.f(),1-seat).getInt("hp")==80
                        &&FriarSpray.item(h,"SprayGun").getInt("sprayCharge")==7&&FriarSpray.item(p,"SprayGun").getInt("sprayCharge")==6,"both see Pious native heal and personal ammunition");
                FriarSpray.perform(a,b,seat,Kind.UPGRADE_TALENT,Talent.FAST_RELOAD.ordinal()+1,0);
                FriarSpray.perform(a,b,seat,Kind.UPGRADE_TALENT,Talent.FAST_RELOAD.ordinal()+1,1);
                FriarSpray.perform(a,b,seat,Kind.SPRAY_LOAD_ENERGY,gun,0);
                check(FriarSpray.reason(h).equals("75/100")&&FriarSpray.reason(p).equals("65/100")
                        &&FriarSpray.item(h,"SprayGun").getInt("sprayCharge")==8,"actual talent and reload pay only caster");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote restored=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(p,restored),p,restored);
                    check(restored.f().getString("subclass").equals("PIOUS")&&FriarSpray.reason(restored).equals("75/100")
                            &&FriarSpray.item(restored,"RitualDagger").getInt("ritualRemaining")==13
                            &&FriarSpray.item(restored,"SprayGun").getInt("sprayCharge")==8,"TCP reconnect keeps physical native kit and subclass");
                }
                System.out.println("PASS dual TCP Pious promotion seat="+seat+" actual="+actual);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }
    public static final class FriarPrayer {
        static boolean blessing(Remote r){
            for(JsonValue row:r.f().get("selfBuffDetails"))
                if(row.getInt("icon")==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HOLYPRAER)
                    return row.getFloat("turns")>0;
            return false;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>1&&args[1].equals("actual");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-prayer-tcp-"),"0.3.2fix1",1006);
                    HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.FriarPrayer.fixture(r,seat,actual);
                        server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);server.close();}
            });auth.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;
                CoopMissileNetworkSmoke.due(a,b,seat);
                check(h.f().get("availableArmorChoices").size==3&&h.f().get("availableArmorChoices").getInt(0)==1&&h.f().get("availableArmorChoices").getInt(2)==3,"all verified native armor choices");
                long forged=h.client.submit(Kind.ACTIVATE_ARMOR_ABILITY,-1,0);await(()->h.rejected(forged),a,b);
                FriarSpray.perform(a,b,seat,Kind.CHOOSE_ARMOR_ABILITY,3,0);
                check(h.f().getInt("armorAbility")==3&&p.f().getInt("armorAbility")==0&&!h.f().getBoolean("armorTargeting"),"personal native armor choice");
                FriarSpray.perform(a,b,seat,Kind.UPGRADE_TALENT,Talent.PIOUS_FAITH.ordinal()+1,0);
                FriarSpray.perform(a,b,seat,Kind.UPGRADE_TALENT,Talent.PIOUS_FAITH.ordinal()+1,1);
                FriarSpray.perform(a,b,seat,Kind.UPGRADE_TALENT,Talent.SUPREME_BLESSING.ordinal()+1,0);
                FriarSpray.perform(a,b,seat,Kind.UPGRADE_TALENT,Talent.HATRED_OF_EVIL.ordinal()+1,0);
                FriarSpray.perform(a,b,seat,Kind.UPGRADE_TALENT,Talent.HATRED_OF_EVIL.ordinal()+1,1);
                float charge=h.f().getFloat("armorCharge");
                int expectedHP=Math.min(player(h.f(),seat).getInt("maxHp"),player(h.f(),seat).getInt("hp")+45);
                FriarSpray.perform(a,b,seat,Kind.ACTIVATE_ARMOR_ABILITY,-1,0);
                check(player(h.f(),seat).getInt("hp")==expectedHP&&player(p.f(),seat).getInt("hp")==expectedHP
                        &&player(h.f(),1-seat).getInt("hp")==70&&player(p.f(),1-seat).getInt("hp")==70
                        &&Math.abs(h.f().getFloat("armorCharge")-(charge-50))<.001f&&p.f().getFloat("armorCharge")==0
                        &&FriarSpray.reason(h).equals("100/100")&&FriarSpray.reason(p).equals("65/100")
                        &&blessing(h)&&blessing(p),"actual private costs, benefits and dual-client native prayer projection");
                CoopMissileNetworkSmoke.due(a,b,seat);
                long empty=h.client.submit(Kind.ACTIVATE_ARMOR_ABILITY,-1,0);await(()->h.rejected(empty),a,b);
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote restored=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(p,restored),p,restored);
                    check(blessing(restored)&&blessing(p)&&restored.f().getInt("armorAbility")==3&&restored.f().getFloat("armorCharge")<50
                            &&FriarSpray.reason(restored).equals("100/100"),"reconnect actual blessing and native armor charge");
                }
                System.out.println("PASS dual TCP native Holy Prayer seat="+seat+" actual="+actual);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }
    public static final class FriarDose {
        static boolean icon(Remote r,int icon){
            for(JsonValue row:r.f().get("selfBuffDetails"))if(row.getInt("icon")==icon)return true;
            return false;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>1&&args[1].equals("actual");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-dose-tcp-"),"0.3.2fix1",1006);
                    HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.FriarDose.fixture(r,seat,actual);
                        server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);server.close();}
            });auth.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                check(h.f().get("availableArmorChoices").size==3&&h.f().get("availableArmorChoices").getInt(0)==1,"verified own armor choice");
                FriarSpray.perform(a,b,seat,Kind.CHOOSE_ARMOR_ABILITY,1,0);
                check(h.f().getInt("armorAbility")==1&&p.f().getInt("armorAbility")==0&&!h.f().getBoolean("armorTargeting"),"personal dose choice");
                for(int i=0;i<2;i++)FriarSpray.perform(a,b,seat,Kind.UPGRADE_TALENT,Talent.HEART_DOSE.ordinal()+1,i);
                for(int i=0;i<3;i++)FriarSpray.perform(a,b,seat,Kind.UPGRADE_TALENT,Talent.SHIELD_DOSE.ordinal()+1,i);
                for(int i=0;i<3;i++)FriarSpray.perform(a,b,seat,Kind.UPGRADE_TALENT,Talent.CALM_DOSE.ordinal()+1,i);
                FriarSpray.perform(a,b,seat,Kind.UPGRADE_TALENT,Talent.HEROIC_ENERGY.ordinal()+1,0);
                CoopMissileNetworkSmoke.due(a,b,seat);
                int maxHP=player(h.f(),seat).getInt("maxHp"),hp=player(h.f(),seat).getInt("hp"),peerHP=player(h.f(),1-seat).getInt("hp");
                int shield=player(h.f(),seat).getInt("shield"),peerShield=player(h.f(),1-seat).getInt("shield");
                float charge=h.f().getFloat("armorCharge"),cost=h.f().getFloat("armorChargeUse");
                int expectedHP=Math.min(maxHP,hp+Math.round(maxHP*.15f));
                String expectedReason=Math.min(100,Integer.parseInt(FriarSpray.reason(h).split("/")[0])+50)+"/100",peerReason=FriarSpray.reason(p);
                FriarSpray.perform(a,b,seat,Kind.ACTIVATE_ARMOR_ABILITY,-1,0);
                check(FriarSpray.reason(h).equals(expectedReason)&&FriarSpray.reason(p).equals(peerReason)
                        &&player(h.f(),seat).getInt("hp")==expectedHP&&player(p.f(),seat).getInt("hp")==expectedHP
                        &&player(h.f(),seat).getInt("shield")==shield+40&&player(p.f(),seat).getInt("shield")==shield+40
                        &&player(h.f(),1-seat).getInt("hp")==peerHP&&player(h.f(),1-seat).getInt("shield")==peerShield
                        &&Math.abs(h.f().getFloat("armorCharge")-charge+cost)<.001f&&p.f().getFloat("armorCharge")==0,"original caster-only cost and effect observed on both clients");
                int immunity=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.IMMUNITY,panic=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.TERROR;
                check(icon(h,immunity)&&!icon(p,immunity)&&!icon(h,panic)&&icon(p,panic),"private actor immunity and peer panic unaffected");
                long empty=h.client.submit(Kind.ACTIVATE_ARMOR_ABILITY,-1,0);await(()->h.rejected(empty),a,b);
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote restored=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(p,restored),p,restored);
                    check(icon(restored,immunity)&&FriarSpray.reason(restored).equals(expectedReason)&&restored.f().getInt("armorAbility")==1
                            &&player(restored.f(),seat).getInt("shield")==shield+40,"reconnect keeps exact native dose state");
                }
                System.out.println("PASS dual TCP native Reason Dose seat="+seat+" actual="+actual);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }
    public static final class FriarConcentrated {
        static JsonValue gun(Remote r){return FriarSpray.item(r,"SprayGun");}
        static void rejectProjection(Remote owner,int seat,int variant){
            JsonValue frame=new com.badlogic.gdx.utils.JsonReader().parse(owner.f().toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json));
            for(JsonValue row:frame.get("inventory")){
                boolean gun="SprayGun".equals(row.getString("knownType",""));
                if(variant==2?gun:!gun)continue;
                row.remove("sprayConcentrated");
                if(variant==1)row.addChild("sprayConcentrated",new JsonValue("true"));
                if(variant==2)row.addChild("sprayConcentrated",new JsonValue(true));
                break;
            }
            try{
                CoopNativeClient.validateFrame(frame,seat);
                throw new AssertionError("invalid concentrated projection accepted: "+variant);
            }catch(IllegalArgumentException expected){
                check(expected.getMessage().contains("native spray projection"),"exact concentrate schema rejection");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>1&&args[1].equals("actual"),cone=args.length>2&&args[2].equals("cone");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-concentrated-tcp-"),"0.3.2fix1",1006);
                    HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){
                        if(cone)com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.FriarConcentrated.coneFixture(r,seat,actual);
                        else com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.FriarConcentrated.fixture(r,seat,actual);
                        server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);server.close();}
            });auth.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                check(h.f().get("availableArmorChoices").size==3&&h.f().get("availableArmorChoices").getInt(1)==2,"actual native armor eligibility");
                FriarSpray.perform(a,b,seat,Kind.CHOOSE_ARMOR_ABILITY,2,0);
                check(h.f().getInt("armorAbility")==2&&p.f().getInt("armorAbility")==0,"personal native choice");
                for(int i=0;i<2;i++){
                    FriarSpray.perform(a,b,seat,Kind.UPGRADE_TALENT,Talent.CONCENTRATED_ESSENCE.ordinal()+1,i);
                    FriarSpray.perform(a,b,seat,Kind.UPGRADE_TALENT,Talent.REAGENT_ENHANCEMENT.ordinal()+1,i);
                    FriarSpray.perform(a,b,seat,Kind.UPGRADE_TALENT,Talent.REUSE_REAGENT.ordinal()+1,i);
                }
                int id=gun(h).getInt("handle"),peer=gun(p).getInt("handle");
                check(id!=peer&&!gun(h).getBoolean("sprayConcentrated")&&gun(h).getInt("sprayCharge")==6
                        &&h.f().getFloat("armorChargeUse")==35f,"private original normal ammo and charge cost");
                long forged=h.client.submit(Kind.SPRAY_GUN,peer,player(h.f(),1-seat).getInt("cell"));await(()->h.rejected(forged),a,b);
                FriarSpray.perform(a,b,seat,Kind.ACTIVATE_ARMOR_ABILITY,-1,0);
                for(int variant=0;variant<3;variant++)rejectProjection(h,seat,variant);
                check(gun(h).getBoolean("sprayConcentrated")&&gun(h).getInt("sprayCharge")==12
                        &&!gun(p).getBoolean("sprayConcentrated")&&gun(p).getInt("sprayCharge")==6
                        &&Math.abs(h.f().getFloat("armorChargeUse")-24.5f)<.001f&&p.f().getFloat("armorCharge")==0,"actual prep pending marker and private capped ammo");
                FriarSpray.perform(a,b,seat,Kind.SPRAY_LOAD_POTION,id,FriarSpray.item(h,"PotionOfHealing").getInt("handle"));
                check(gun(h).getBoolean("sprayConcentrated")&&gun(h).getString("sprayLoaded").equals("HEALING"),"physical potion load preserves pending shot");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote restored=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(p,restored),p,restored);
                    check(gun(restored).getBoolean("sprayConcentrated")&&gun(restored).getInt("sprayCharge")==12
                            &&gun(restored).getString("sprayLoaded").equals("HEALING")
                            &&!gun(p).getBoolean("sprayConcentrated"),"reconnect preserves pending shot identity");
                    Remote x=seat==0?restored:p,y=seat==0?p:restored;
                    // A random native Purity cone may additionally satisfy hunger, granting the peer four Reason.
                    int cell=cone?player(restored.f(),seat).getInt("cell")+3:player(restored.f(),1-seat).getInt("cell");
                    FriarSpray.perform(x,y,seat,Kind.SPRAY_GUN,gun(restored).getInt("handle"),cell);
                    check(player(restored.f(),1-seat).getInt("hp")== (cone?100:85)&&player(p.f(),1-seat).getInt("hp")== (cone?100:85)
                            &&(!cone||player(restored.f(),1-seat).getInt("shield")==5)
                            &&!gun(restored).getBoolean("sprayConcentrated")&&gun(restored).getInt("sprayCharge")==11
                            &&gun(p).getInt("sprayCharge")==6&&FriarSpray.reason(restored).equals("80/100")
                            &&(FriarSpray.reason(p).equals("65/100")||cone&&FriarSpray.reason(p).equals("69/100")),"real next-shot empowered effect and private resource conservation: HP="+player(restored.f(),1-seat).getInt("hp")+"/"+player(p.f(),1-seat).getInt("hp")+" shield="+player(restored.f(),1-seat).getInt("shield")+" flag="+gun(restored).getBoolean("sprayConcentrated")+" charges="+gun(restored).getInt("sprayCharge")+"/"+gun(p).getInt("sprayCharge")+" reasons="+FriarSpray.reason(restored)+"/"+FriarSpray.reason(p));
                }
                System.out.println("PASS dual TCP native Concentrated Potion seat="+seat+" actual="+actual+" cone="+cone);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }
    public static final class FriarTalents {
        static JsonValue talent(Remote r,Talent t){
            for(JsonValue row:r.f().get("talents"))if(row.getInt("id")==t.ordinal()+1)return row;
            throw new AssertionError("missing personal native talent "+t);
        }
        static boolean has(Remote r,int slot,String name){
            return CoopMissileNetworkSmoke.hasBuff(player(r.f(),slot),name);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=true; // Production admission regression.
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-friar-talents-tcp-"),"0.3.2fix1",1006);
                    HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.FriarTalents.fixture(r,seat,actual);
                        server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);server.close();}
            });auth.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                if(actual)FriarSpray.perform(a,b,seat,Kind.CHOOSE_SUBCLASS,com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.ALCHEMIST.ordinal()+1,0);
                Talent[] base={Talent.WHISPERING_MEAL,Talent.LIQUID_BARRIER,Talent.HUMAN_GLORY};
                Talent[] alchemist={Talent.ALCHEMY_SHIELD,Talent.CLOSE_BLAST,Talent.CONSERVATION};
                for(Talent t:base){
                    check(talent(h,t).getBoolean("ported")&&talent(h,t).getBoolean("upgradeAllowed")
                            &&talent(p,t).getInt("rank")==0&&!talent(p,t).getBoolean("upgradeAllowed"),"private native base options "+t);
                    for(int i=0;i<2;i++)FriarSpray.perform(a,b,seat,Kind.UPGRADE_TALENT,t.ordinal()+1,i);
                }
                for(Talent t:alchemist){
                    check(talent(h,t).getBoolean("upgradeAllowed"),"personal subclass native option "+t);
                    FriarSpray.perform(a,b,seat,Kind.UPGRADE_TALENT,t.ordinal()+1,0);
                }
                int cell=player(h.f(),seat).getInt("cell"),near=CoopMissileNetworkSmoke.enemy(p,cell+1).getInt("id"),
                        far=CoopMissileNetworkSmoke.enemy(p,cell+3).getInt("id");
                check(h.f().getString("personalFov").charAt(cell+3)=='0'&&p.f().getString("personalFov").charAt(cell+3)=='1',"actual split field of view");
                JsonValue food=FriarSpray.item(h,"Food");check(food.getBoolean("eatAllowed"),"regular food UI");
                FriarSpray.perform(a,b,seat,Kind.EAT_RATION,food.getInt("handle"),0);
                check(CoopMissileNetworkSmoke.hasBuff(AlchemistCone.entity(p,near),"Terror")&&!CoopMissileNetworkSmoke.hasBuff(AlchemistCone.entity(p,far),"Terror"),
                        "shared native effect, no terror through teammate vision");
                JsonValue tincture=FriarSpray.item(h,"Tincture");check(tincture.getBoolean("eatAllowed"),"native Tincture use projected");
                FriarSpray.perform(a,b,seat,Kind.EAT_RATION,tincture.getInt("handle"),0);
                check(FriarSpray.reason(h).equals("74/100")&&FriarSpray.reason(p).equals("65/100"),"native physical food and Tincture restore actual personal Reason: "+FriarSpray.reason(h)+"/"+FriarSpray.reason(p));
                long forged=h.client.submit(Kind.DRINK_POTION,FriarSpray.item(p,"PotionOfHaste").getInt("handle"),0);
                await(()->h.rejected(forged),a,b);
                FriarSpray.perform(a,b,seat,Kind.DRINK_POTION,FriarSpray.item(h,"PotionOfHaste").getInt("handle"),0);
                check(has(h,seat,"BlobImmunity")&&has(p,seat,"BlobImmunity")&&!has(h,1-seat,"BlobImmunity"),"actual visible native owner barrier");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote restored=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(p,restored),p,restored);
                    for(Talent t:base)check(talent(restored,t).getInt("rank")==2&&talent(p,t).getInt("rank")==0,"reconnected personal ranks");
                    for(Talent t:alchemist)check(talent(restored,t).getInt("rank")==1,"reconnected subclass ranks");
                    check(has(restored,seat,"BlobImmunity")&&FriarSpray.reason(restored).equals("74/100"),"reconnect owner buff and reason");
                }
                System.out.println("PASS dual TCP Friar owner talent ranks and effects seat="+seat+" actual="+actual);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }

    public static final class RavensEye {
        static JsonValue gear(Remote r,int image){
            for(JsonValue row:r.f().get("inventory"))if(row.getInt("image")==image)return row;
            throw new AssertionError("missing personal gear image "+image);
        }
        static void unknown(JsonValue gear,int cost){
            check(!gear.getBoolean("curseKnown")&&!gear.getBoolean("cursed")&&!gear.getBoolean("levelKnown")
                    &&gear.getInt("displayedLevel")==0&&gear.get("knownType").isNull()&&gear.getInt("ravenInspectCost")==cost,"private uninspected item flags and cost");
        }
        static void revealed(JsonValue gear,boolean cursed){
            check(gear.getBoolean("curseKnown")&&gear.getBoolean("cursed")==cursed&&!gear.getBoolean("levelKnown")
                    &&gear.getInt("displayedLevel")==0&&gear.get("knownType").isNull()&&gear.getInt("ravenInspectCost")==0,"only native curse information revealed");
        }
        static void invalidFrame(Remote owner,int seat,int swordImage,int variant){
            JsonValue frame=new com.badlogic.gdx.utils.JsonReader().parse(owner.f().toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json));
            for(JsonValue row:frame.get("inventory"))if(row.getInt("image")==swordImage){
                row.remove("ravenInspectCost");
                if(variant==1)row.addChild("ravenInspectCost",new JsonValue("30"));
                if(variant==2)row.addChild("ravenInspectCost",new JsonValue(29));
                if(variant==3)row.addChild("ravenInspectCost",new JsonValue(20));
                break;
            }
            try{CoopNativeClient.validateFrame(frame,seat);throw new AssertionError("invalid raven projection accepted "+variant);}
            catch(IllegalArgumentException expected){check(expected.getMessage().contains("Raven inspection permission"),"exact raven schema rejection");}
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>1&&args[1].equals("actual");
            int sword=com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.SWORD,
                dagger=com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.DAGGER,
                axe=com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.HAND_AXE;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-raven-tcp-"),"0.3.2fix1",1006);
                    HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.RavensEye.fixture(r,seat,actual);
                        server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);server.close();}
            });auth.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                unknown(gear(h,sword),0);unknown(gear(p,sword),0);
                FriarSpray.perform(a,b,seat,Kind.UPGRADE_TALENT,Talent.RAVENS_EYE.ordinal()+1,0);
                FriarSpray.perform(a,b,1-seat,Kind.UPGRADE_TALENT,Talent.RAVENS_EYE.ordinal()+1,0);
                unknown(gear(h,sword),30);unknown(gear(p,sword),30);
                for(int v=0;v<3;v++)invalidFrame(h,seat,sword,v);
                CoopMissileNetworkSmoke.due(a,b,seat);
                int first=gear(h,sword).getInt("handle"),peer=gear(p,sword).getInt("handle");
                check(first!=peer,"distinct physical handles");
                long bad=h.client.submit(Kind.RAVENS_INSPECT,peer,0);await(()->h.rejected(bad),a,b);
                FriarSpray.perform(a,b,seat,Kind.RAVENS_INSPECT,first,0);
                revealed(gear(h,sword),true);unknown(gear(p,sword),30);
                invalidFrame(h,seat,sword,3);
                check(FriarSpray.reason(h).equals("35/100")&&FriarSpray.reason(p).equals("80/100"),"native rank one cost");
                FriarSpray.perform(a,b,seat,Kind.UPGRADE_TALENT,Talent.RAVENS_EYE.ordinal()+1,1);
                unknown(gear(h,dagger),20);
                FriarSpray.perform(a,b,seat,Kind.RAVENS_INSPECT,gear(h,dagger).getInt("handle"),0);
                revealed(gear(h,dagger),false);unknown(gear(h,axe),0);
                check(FriarSpray.reason(h).equals("15/100")&&FriarSpray.reason(p).equals("80/100"),"rank two exact native cost");
                CoopMissileNetworkSmoke.due(a,b,seat);
                long poor=h.client.submit(Kind.RAVENS_INSPECT,gear(h,axe).getInt("handle"),0);
                await(()->h.rejected(poor),a,b);
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote restored=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(p,restored),p,restored);
                    revealed(gear(restored,sword),true);revealed(gear(restored,dagger),false);
                    unknown(gear(restored,axe),0);unknown(gear(p,sword),30);
                    check(FriarSpray.reason(restored).equals("15/100"),"reconnect preserves only real inspected flags and Reason");
                }
                System.out.println("PASS dual TCP native Raven Eye privacy/cost seat="+seat+" actual="+actual);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }

    public static final class TinctureShop {
        static java.util.List<JsonValue> offers(Remote r){
            java.util.List<JsonValue> list=new java.util.ArrayList<>();
            for(JsonValue row:r.f().get("shopOffers"))if("PERSONAL_TINCTURE".equals(row.getString("category","")))list.add(row);
            return list;
        }
        static java.util.Set<Integer> ids(Remote r){
            java.util.Set<Integer> result=new java.util.HashSet<>();
            for(JsonValue row:offers(r)){
                check(row.getString("knownType").equals("Tincture")&&row.getInt("quantity")==1&&row.getInt("price")==50,"native private stock price");
                result.add(row.getInt("id"));
            }
            return result;
        }
        static int count(Remote r){
            int total=0;for(JsonValue row:r.f().get("inventory"))if("Tincture".equals(row.getString("knownType","")))total+=row.getInt("quantity");
            return total;
        }
        static void checkRecoveryProjection(Remote remote){
            boolean sawRecovery=false;
            for(JsonValue frame:remote.packets){
                String type=frame.getString("type");
                if(!"frame".equals(type)&&!"snapshot".equals(type))continue;
                int due=frame.getInt("dueSlot");
                for(int slot=0;slot<2;slot++)if(!player(frame,slot).get("recoveryKind").isNull()){
                    sawRecovery=true;
                    check(due!=slot,"automatic native recovery must never be advertised as an input turn");
                }
            }
            check(sawRecovery,"actual physical equipment/food recovery frames exercised");
        }
        static void badProjection(Remote owner,int seat){
            JsonValue copy=new com.badlogic.gdx.utils.JsonReader().parse(owner.f().toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json));
            for(JsonValue row:copy.get("shopOffers"))if("PERSONAL_TINCTURE".equals(row.getString("category",""))){
                row.remove("quantity");row.addChild("quantity",new JsonValue(2));break;
            }
            try{CoopNativeClient.validateFrame(copy,seat);throw new AssertionError("invalid tincture quantity accepted");}
            catch(IllegalArgumentException expected){check(expected.getMessage().contains("private shop category"),"exact shop schema rejection");}
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>1&&args[1].equals("actual");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-tincture-shop-tcp-"),"0.3.2fix1",1006);
                    HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.TinctureShop.fixture(r,seat,actual);
                        server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);server.close();}
            });auth.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                java.util.Set<Integer> mine=ids(h),peer=ids(p);
                check(mine.size()==3&&peer.size()==2&&java.util.Collections.disjoint(mine,peer)
                        &&h.f().getInt("depth")==6&&p.f().getInt("depth")==6,"actual D6 native private paid finite quotas");
                badProjection(h,seat);
                int myId=mine.iterator().next(),peerId=peer.iterator().next();
                long forged=h.client.submit(Kind.BUY_OFFER,peerId,0);await(()->h.rejected(forged),a,b);
                FriarSpray.perform(a,b,seat,Kind.BUY_OFFER,myId,0);mine.remove(myId);
                check(mine.equals(ids(h))&&peer.equals(ids(p))&&h.f().getInt("gold")==450&&p.f().getInt("gold")==450
                        &&count(h)==1&&count(p)==0,"one paid actual purchase, no peer quota consumption");
                FriarSpray.perform(a,b,1-seat,Kind.BUY_OFFER,peerId,0);peer.remove(peerId);
                check(peer.equals(ids(p))&&mine.equals(ids(h))&&h.f().getInt("gold")==400&&p.f().getInt("gold")==400,"shared wallet both receipts");
                FriarSpray.perform(a,b,seat,Kind.EAT_RATION,FriarSpray.item(h,"Tincture").getInt("handle"),0);
                check(count(h)==0&&count(p)==1&&FriarSpray.reason(h).equals("71/100")&&FriarSpray.reason(p).equals("65/100"),"real native bought food consumed by its owner");
                checkRecoveryProjection(h);checkRecoveryProjection(p);
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote restored=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(p,restored),p,restored);
                    check(mine.equals(ids(restored))&&peer.equals(ids(p))&&restored.f().getInt("gold")==400&&count(restored)==0&&count(p)==1,"reconnect preserves both finite personal catalogues");
                }
                System.out.println("PASS dual TCP native tincture merchants seat="+seat+" actual="+actual);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }

    public static final class ReasonTorch {
        static JsonValue torch(Remote r){return FriarSpray.item(r,"Torch");}
        static void malformed(Remote owner,int seat,int variant){
            JsonValue frame=new com.badlogic.gdx.utils.JsonReader().parse(owner.f().toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json));
            if(variant<2){
                frame.remove("alchemyReasonAllowed");
                if(variant==1)frame.addChild("alchemyReasonAllowed",new JsonValue("true"));
            }else for(JsonValue row:frame.get("inventory"))if(!"Torch".equals(row.getString("knownType",""))){
                row.remove("torchAllowed");row.addChild("torchAllowed",new JsonValue(true));break;
            }
            try{CoopNativeClient.validateFrame(frame,seat);throw new AssertionError("invalid owner conversion/torch frame accepted");}
            catch(IllegalArgumentException expected){check(expected.getMessage().contains(variant<2?"reason alchemy permission":"torch permission"),"exact native schema rejection");}
        }
        static void reach(Remote a,Remote b,int seat)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
            int cell=player(h.f(),seat).getInt("cell");
            int near=CoopMissileNetworkSmoke.enemy(h,cell+3).getInt("id"),far=CoopMissileNetworkSmoke.enemy(h,cell+4).getInt("id");
            long invalid=h.client.submit(Kind.ATTACK,far,0);await(()->h.rejected(invalid),a,b);
            int actor=player(h.f(),seat).getInt("id");long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.ATTACK,near,0);
            await(()->h.event(actor,Kind.ATTACK.name(),rev)!=null&&p.event(actor,Kind.ATTACK.name(),rev)!=null,a,b);
            JsonValue e=h.event(actor,Kind.ATTACK.name(),rev),f=p.event(actor,Kind.ATTACK.name(),rev);
            check(e.getInt("targetId")==near&&f.getInt("targetId")==near&&e.getLong("inputSequence")==seq
                    &&f.getLong("inputSequence")==-1&&e.getLong("actionId")==f.getLong("actionId"),"actual reach-three attack receipt in both views");
            await(()->stable(a,b),a,b);
            check(AlchemistCone.entity(h,near).getInt("hp")<500
                    &&AlchemistCone.entity(h,near).getInt("hp")==AlchemistCone.entity(p,near).getInt("hp")
                    &&AlchemistCone.entity(h,far).getInt("hp")==500,"real original whip damage at three and no reach four");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>1&&args[1].equals("actual"),dark=args.length>2&&args[2].equals("dark"),reach=args.length>2&&args[2].equals("reach");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reason-torch-tcp-"),"0.3.2fix1",1006);
                    HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){
                        if(reach)com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.ReasonTorch.reachFixture(r,seat,actual);
                        else com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.ReasonTorch.fixture(r,seat,actual,dark);
                        server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);server.close();}
            });auth.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                if(reach){reach(a,b,seat);System.out.println("PASS dual TCP native LatherWhip seat="+seat+" actual="+actual);return;}
                Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                for(int v=0;v<3;v++)malformed(h,seat,v);
                check(h.f().getBoolean("alchemyReasonAllowed")&&!p.f().getBoolean("alchemyReasonAllowed")
                        &&h.f().getBoolean("alchemyAvailable")&&p.f().getBoolean("alchemyAvailable")
                        &&torch(h).getBoolean("torchAllowed")&&torch(p).getBoolean("torchAllowed"),"owner-private legal station and torch options");
                long forged=h.client.submit(Kind.LIGHT_TORCH,torch(p).getInt("handle"),0);await(()->h.rejected(forged),a,b);
                long bad=h.client.submit(Kind.ALCHEMY_REASON,-1,1);await(()->h.ack(bad,false),a,b);
                FriarSpray.perform(a,b,seat,Kind.ALCHEMY_REASON,-1,0);
                check(h.f().getInt("energy")==1&&p.f().getInt("energy")==1&&!h.f().getBoolean("alchemyReasonAllowed")
                        &&FriarSpray.reason(h).equals("5/100")&&FriarSpray.reason(p).equals("5/100"),"one public energy and one exact private cost");
                int visible=player(h.f(),seat).getInt("cell")+3;
                check(h.f().getString("personalFov").charAt(visible)=='0'&&p.f().getString("personalFov").charAt(visible)=='1',"actual split darkness view");
                FriarSpray.perform(a,b,seat,Kind.LIGHT_TORCH,torch(h).getInt("handle"),0);
                String expected=(dark?10:15)+"/100";
                check(torch(h).getInt("quantity")==1&&torch(p).getInt("quantity")==1&&h.f().getBoolean("alchemyReasonAllowed")
                        &&FriarSpray.reason(h).equals(expected)&&FriarSpray.reason(p).equals("5/100")
                        &&CoopMissileNetworkSmoke.hasBuff(player(h.f(),seat),"Light")&&CoopMissileNetworkSmoke.hasBuff(player(p.f(),seat),"Light")
                        &&!CoopMissileNetworkSmoke.hasBuff(player(h.f(),1-seat),"Light")
                        &&h.f().getString("personalFov").charAt(visible)=='1',"native owner illumination, real duration and Reason");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote restored=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(p,restored),p,restored);
                    check(restored.f().getInt("energy")==1&&torch(restored).getInt("quantity")==1&&torch(p).getInt("quantity")==1
                            &&restored.f().getBoolean("alchemyReasonAllowed")&&FriarSpray.reason(restored).equals(expected)
                            &&CoopMissileNetworkSmoke.hasBuff(player(restored.f(),seat),"Light"),"reconnect native owner consumable effects persisted");
                }
                System.out.println("PASS dual TCP native reason conversion/torch seat="+seat+" actual="+actual+" dark="+dark);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }

    public static final class FriarWell {
        static int reason(Remote r){return Integer.parseInt(FriarSpray.reason(r).split("/")[0]);}
        static boolean has(Remote r,int slot,String name){return CoopMissileNetworkSmoke.hasBuff(player(r.f(),slot),name);}
        static String life(Remote r,int seat){return player(r.f(),seat).getString("life");}
        static void perform(Remote a,Remote b,int seat,Kind kind,int target)throws Exception{
            CoopMissileNetworkSmoke.due(a,b,seat);
            Remote h=seat==0?a:b,p=seat==0?b:a;
            int actor=player(h.f(),seat).getInt("id");long rev=h.f().getLong("revision"),seq=h.client.submit(kind,target,0);
            await(()->h.event(actor,kind.name(),rev)!=null&&p.event(actor,kind.name(),rev)!=null,a,b);
            JsonValue e=h.event(actor,kind.name(),rev),f=p.event(actor,kind.name(),rev);
            check(e.getLong("inputSequence")==seq&&f.getLong("inputSequence")==-1&&e.getLong("actionId")==f.getLong("actionId"),
                    "actual owner sequence and authoritative shared action "+kind);
            await(()->stable(a,b),a,b);
        }
        static void well(Remote a,Remote b,int seat,boolean vial)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
            int c=player(h.f(),seat).getInt("cell")+1;
            check(h.f().get("terrain").getInt(c)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WELL
                    &&p.f().get("terrain").getInt(c)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WELL
                    &&reason(h)==25&&reason(p)==30,"actual physical well and independent owner sanity");
            perform(a,b,seat,Kind.CELL,c);
            check(h.f().get("terrain").getInt(c)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY_WELL
                    &&p.f().get("terrain").getInt(c)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY_WELL
                    &&reason(h)==100&&reason(p)<40&&!has(h,seat,"Panic")&&!has(p,seat,"Panic")&&has(p,1-seat,"Panic")
                    &&has(h,seat,"Healing")==vial&&!has(p,1-seat,"Healing"),"authentic healer, owner-only reason/ailment/vial and shared depleted well");
            CoopMissileNetworkSmoke.due(a,b,1-seat);
            long invalid=p.client.submit(Kind.CELL,c,0);await(()->p.rejected(invalid),a,b);
            perform(a,b,seat,Kind.CELL,c-1);
            CoopMissileNetworkSmoke.due(a,b,1-seat);
            int peerBefore=reason(p);
            perform(a,b,1-seat,Kind.CELL,c);
            check(player(p.f(),1-seat).getInt("cell")==c&&reason(p)<=peerBefore&&has(p,1-seat,"Panic"),"actual competing seat cannot re-use empty well");
            CoopMissileNetworkSmoke.due(a,b,1-seat);peerBefore=reason(p);int ownerBefore=reason(h);
            FriarSpray.perform(a,b,1-seat,Kind.DRINK_POTION,FriarSpray.item(p,"PotionOfCleansing").getInt("handle"),0);
            check(reason(p)==peerBefore+24&&reason(h)==ownerBefore&&!has(p,1-seat,"Panic")&&!has(h,1-seat,"Panic")
                    &&has(h,1-seat,"Cleanse")&&FriarSpray.item(h,"PotionOfCleansing").getInt("quantity")==1,
                    "authentic personal potion and hunger reason delta, private balance");
        }
        static void resurrection(Remote a,Remote b,int seat,boolean ankh,boolean positive)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;
            await(()->stable(a,b),a,b);
            if(ankh){
                check(life(h,seat).equals("ACTIVE")&&reason(h)==50&&reason(p)==72
                        &&!has(h,seat,"Despair")&&has(p,1-seat,"Fear"),"actual blessed ankh native result");
                for(JsonValue item:h.f().get("inventory"))check(!"Ankh".equals(item.getString("knownType","")),"spent exact blessed ankh");
            }else{
                check(life(h,seat).equals("DOWNED")&&life(p,seat).equals("DOWNED"),"real terminal state mirrored");
                int expected=Math.max(1,reason(h));check(positive?expected>1:expected==1,"actual positive or zero reason at down");
                int target=player(h.f(),seat).getInt("id");perform(a,b,1-seat,Kind.RESCUE,target);
                await(()->life(h,seat).equals("ACTIVE")&&life(p,seat).equals("ACTIVE"),a,b);
                check(reason(h)==expected&&reason(p)==72&&has(h,seat,"Despair")&&has(p,seat,"Despair")&&has(p,1-seat,"Fear"),
                        "actual rescue minimal reason floor, personal suffering unchanged");
                int cell=player(h.f(),seat).getInt("cell")-h.f().getInt("width");
                perform(a,b,seat,Kind.CELL,cell);
                check(life(h,seat).equals("ACTIVE")&&reason(h)==expected&&player(p.f(),seat).getInt("cell")==cell,
                        "successfully acts in actual native scheduler and peer sees move");
            }
        }
        static void recall(Remote a,Remote b,int seat)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;await(()->stable(a,b),a,b);
            check(life(h,seat).equals("LOST")&&p.f().getString("recallEligibility").equals("READY")&&p.f().getInt("ashCredits")==1
                    &&p.f().getInt("depth")==6&&h.f().getBoolean("spectator"),"actual lost owner, original D6 shop and physical boss seal");
            int wallet=p.f().getInt("gold"),shop=p.f().getInt("recallMerchantId");
            perform(a,b,1-seat,Kind.RECALL,shop);
            check(life(h,seat).equals("ACTIVE")&&!h.f().getBoolean("spectator")&&reason(h)==100&&!has(h,seat,"Fear")
                    &&reason(p)==72&&has(p,1-seat,"Paranoia")&&p.f().getInt("gold")==wallet-500&&h.f().getInt("ashCredits")==0,
                    "actual priced full owner resurrection, shared currency and peer state");
        }
        static JsonValue primary(Remote r){
            for(JsonValue i:r.f().get("inventory"))if(i.getInt("equippedSlot")==1)return i;
            throw new AssertionError("missing personal weapon");
        }
        static void awareness(Remote a,Remote b,int seat)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
            int c=player(h.f(),seat).getInt("cell")+1;
            check(!primary(h).getBoolean("levelKnown")&&!primary(p).getBoolean("levelKnown"),"actual unknown weapons before entry");
            perform(a,b,seat,Kind.CELL,c);
            check(primary(h).getBoolean("levelKnown")&&!primary(p).getBoolean("levelKnown")
                    &&h.f().get("terrain").getInt(c)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY_WELL
                    &&p.f().get("terrain").getInt(c)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY_WELL
                    &&has(h,seat,"Awareness")&&!has(p,1-seat,"Awareness"),"actual physical awareness effect on one owner");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>1&&args[1].equals("actual");
            String mode=args[2];boolean well=mode.equals("well")||mode.equals("vial");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-friar-well-tcp-"),"0.3.2fix1",1006);
                    HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){
                        if(well)com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.FriarWell.fixture(r,seat,actual,mode.equals("vial"));
                        else if(mode.equals("awareness"))com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.FriarWell.awarenessFixture(r,seat,actual);
                        else if(mode.equals("recall"))com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.FriarWell.recallFixture(r,seat,actual);
                        else com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.FriarWell.resurrectionFixture(r,seat,actual,mode.equals("ankh"),mode.equals("positive"));
                        server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);server.close();}
            });auth.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                if(well)well(a,b,seat,mode.equals("vial"));else if(mode.equals("awareness"))awareness(a,b,seat);else if(mode.equals("recall"))recall(a,b,seat);else resurrection(a,b,seat,mode.equals("ankh"),mode.equals("positive"));
                Remote h=seat==0?a:b,p=seat==0?b:a;int mine=reason(h),peer=reason(p);
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote restored=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(p,restored),p,restored);
                    check(reason(restored)==mine&&reason(p)==peer&&life(restored,seat).equals("ACTIVE"),"actual owner reason survives reconnect");
                }
                System.out.println("PASS dual TCP native Friar "+mode+" seat="+seat+" actual="+actual);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }

    public static final class FriarGlory {
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>1&&args[1].equals("actual");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-glory-tcp-"),"0.3.2fix1",1006);
                    HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.FriarGlory.fixture(r,seat,actual);
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            });auth.start();
            check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"authority fixture ready");
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                for(int i=0;i<3;i++){
                    check(FriarTalents.talent(h,Talent.HUMAN_GLORY).getBoolean("upgradeAllowed")&&FriarTalents.talent(h,Talent.HUMAN_GLORY).getInt("rank")==i
                            &&FriarTalents.talent(p,Talent.HUMAN_GLORY).getInt("rank")==0,"private native rank before upgrade");
                    FriarSpray.perform(a,b,seat,Kind.UPGRADE_TALENT,Talent.HUMAN_GLORY.ordinal()+1,i);
                }
                CoopMissileNetworkSmoke.due(a,b,seat);
                JsonValue meat=FriarSpray.item(h,"PhantomMeat"),peerMeat=FriarSpray.item(p,"PhantomMeat");
                check(meat.getBoolean("eatAllowed")&&peerMeat.getBoolean("eatAllowed")&&meat.getInt("quantity")==2
                        &&peerMeat.getInt("quantity")==1,"owner native food action projected");
                long invalid=h.client.submit(Kind.EAT_RATION,peerMeat.getInt("handle"),0);await(()->h.rejected(invalid),a,b);
                int ownReason=FriarWell.reason(h),peerReason=FriarWell.reason(p),hp=player(h.f(),seat).getInt("hp"),peerHp=player(p.f(),1-seat).getInt("hp");
                FriarSpray.perform(a,b,seat,Kind.EAT_RATION,meat.getInt("handle"),0);
                check(FriarWell.reason(h)==ownReason+9&&FriarWell.reason(p)==peerReason
                        &&FriarSpray.item(h,"PhantomMeat").getInt("quantity")==1&&FriarSpray.item(p,"PhantomMeat").getInt("quantity")==1
                        &&player(h.f(),seat).getInt("hp")>hp&&player(p.f(),1-seat).getInt("hp")==peerHp
                        &&FriarWell.has(h,seat,"Barkskin")&&FriarWell.has(p,seat,"Barkskin")
                        &&FriarWell.has(h,seat,"Invisibility")&&!FriarWell.has(p,1-seat,"Invisibility")
                        &&!FriarWell.has(h,seat,"Poison")&&FriarWell.has(p,1-seat,"Poison"),"shared actual native food effects and private balances");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote restored=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(restored,p),restored,p);
                    check(FriarTalents.talent(restored,Talent.HUMAN_GLORY).getInt("rank")==3&&FriarTalents.talent(p,Talent.HUMAN_GLORY).getInt("rank")==0
                            &&FriarWell.reason(restored)==ownReason+9&&FriarWell.has(restored,seat,"Barkskin")
                            &&FriarSpray.item(restored,"PhantomMeat").getInt("quantity")==1,"personal reconnect rank, physical inventory and buffs");
                }
                System.out.println("PASS dual TCP native Phantom Meat and Human Glory seat="+seat+" actual="+actual);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }
    /** Fresh authority JVM restored from a natural boss drop before entitlement.
     * The two real TCP seats claim one physical reward and choose independently.
     * Run against the actual admitted FRIAR profession. */
    public static final class FriarAdmission {
        static String subclass(int slot,int reverse){return slot==reverse?"ALCHEMIST":"PIOUS";}
        static int choice(int slot,int reverse){return reverse==0?(slot==0?1:2):(slot==0?3:2);}
        static boolean hasItem(Remote r,String name){
            for(JsonValue i:r.f().get("inventory"))if(name.equals(i.getString("knownType","")))return true;return false;
        }
        public static void main(String[] args)throws Exception{
            int reverse=Integer.parseInt(args[0]);boolean crown=args[1].equals("crown");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-actual-friar-admission-tcp-"),"0.3.2fix1",1006);
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]+(crown?"-before-crown":"-before-mask")));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            });authority.start();
            try{
                check(ready.await(90,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"fresh native boss checkpoint ready");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote picker=reverse==0?a:b,other=reverse==0?b:a;
                    CoopMissileNetworkSmoke.due(a,b,reverse);
                    String flag=crown?"crownUnlocked":"masteryUnlocked",options=crown?"availableArmorChoices":"availableSubclasses";
                    Kind kind=crown?Kind.CHOOSE_ARMOR_ABILITY:Kind.CHOOSE_SUBCLASS;
                    check(picker.f().getInt("depth")== (crown?20:10)&&!picker.f().getBoolean(flag)&&!other.f().getBoolean(flag)
                            &&picker.f().get(options).size==0&&other.f().get(options).size==0,"actual native drop not yet entitled");
                    int cell=player(picker.f(),reverse).getInt("cell");
                    int image=crown?new com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown().image():new com.shatteredpixel.shatteredpixeldungeon.items.TengusMask().image();
                    int handle=-1;
                    for(JsonValue i:picker.f().get("heaps"))if(i.getInt("cell")==cell&&i.getInt("image")==image){
                        check(i.getInt("itemQuantity")==1&&i.getInt("pickupSlotMask")==3,"one actual eligible shared reward");handle=i.getInt("itemHandle");
                    }
                    check(handle>0,"authentic physical reward projected");
                    FriarWell.perform(a,b,reverse,Kind.PICKUP_ITEM,handle);
                    check(picker.f().getBoolean(flag)&&other.f().getBoolean(flag)&&picker.f().get(options).size==(crown?3:2)
                            &&other.f().get(options).size==(crown?3:2),"both unlock native selection after real claim");
                    CoopMissileNetworkSmoke.due(a,b,reverse);long repeat=picker.client.submit(Kind.PICKUP_ITEM,handle,0);
                    await(()->picker.rejected(repeat),a,b);
                    for(int s=0;s<2;s++){
                        Remote owner=s==0?a:b,mate=s==0?b:a;
                        int option=crown?choice(s,reverse):com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.valueOf(subclass(s,reverse)).ordinal()+1;
                        CoopMissileNetworkSmoke.due(a,b,s);
                        long bogus=owner.client.submit(kind,crown?99:com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.WARLOCK.ordinal()+1,0);
                        await(()->owner.rejected(bogus),a,b);
                        String before=mate.f().getString("subclass");int armorBefore=mate.f().getInt("armorAbility");
                        FriarSpray.perform(a,b,s,kind,option,0);
                        check(owner.f().get(options).size==0&&mate.f().getString("subclass").equals(before)
                                &&mate.f().getInt("armorAbility")==armorBefore&&hasItem(owner,"SprayGun"),"actual native independent choice and private starter tool");
                        if(crown)check(owner.f().getInt("armorAbility")==option&&hasItem(owner,"FriarArmor"),"actual personal class armor");
                        else check(owner.f().getString("subclass").equals(subclass(s,reverse))
                                &&hasItem(owner,"RitualDagger")==subclass(s,reverse).equals("PIOUS"),"actual one physical subclass kit");
                        CoopMissileNetworkSmoke.due(a,b,s);long again=owner.client.submit(kind,option,0);await(()->owner.rejected(again),a,b);
                    }
                    picker.close();await(()->other.f().getBoolean("paused"),other);
                    try(Remote back=new Remote(server.port(),reverse,reverse==0?t0:t1)){
                        await(()->stable(back,other),back,other);
                        check(back.f().getBoolean(flag)&&back.f().get(options).size==0&&other.f().get(options).size==0
                                &&back.f().getString("subclass").equals(subclass(reverse,reverse))&&other.f().getString("subclass").equals(subclass(1-reverse,reverse))
                                &&(!crown||back.f().getInt("armorAbility")==choice(reverse,reverse)&&other.f().getInt("armorAbility")==choice(1-reverse,reverse)),
                                "reconnect retains both genuine owner choices");
                    }
                    System.out.println("PASS true dual TCP native "+(crown?"D20 crown":"D10 mask")+" actual Friar both seats reverse="+reverse);
                }
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }
    public static final class PrincessAdmission {
        static String subclass(int slot,int reverse){return slot!=reverse?"BERSERKER":reverse==0?"RUNEMAGE":"COMBATMASTER";}
        static int choice(int slot,int reverse){return slot!=reverse?3:reverse==0?2:3;}
        static boolean hasItem(Remote r,String name){
            for(JsonValue i:r.f().get("inventory"))if(name.equals(i.getString("knownType","")))return true;return false;
        }
        public static void main(String[] args)throws Exception{
            int reverse=Integer.parseInt(args[0]);boolean crown=args[1].equals("crown");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-actual-princess-admission-tcp-"),"0.3.2fix1",1006);
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]+(crown?"-before-crown":"-before-mask")));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            });authority.start();
            try{
                check(ready.await(90,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"fresh native boss checkpoint ready");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote picker=reverse==0?a:b,other=reverse==0?b:a;
                    CoopMissileNetworkSmoke.due(a,b,reverse);
                    String flag=crown?"crownUnlocked":"masteryUnlocked",options=crown?"availableArmorChoices":"availableSubclasses";
                    Kind kind=crown?Kind.CHOOSE_ARMOR_ABILITY:Kind.CHOOSE_SUBCLASS;
                    check(picker.f().getInt("depth")== (crown?20:10)&&!picker.f().getBoolean(flag)&&!other.f().getBoolean(flag)
                            &&picker.f().get(options).size==0&&other.f().get(options).size==0,"actual native drop not yet entitled");
                    int cell=player(picker.f(),reverse).getInt("cell");
                    int image=crown?new com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown().image():new com.shatteredpixel.shatteredpixeldungeon.items.TengusMask().image();
                    int handle=-1;
                    for(JsonValue i:picker.f().get("heaps"))if(i.getInt("cell")==cell&&i.getInt("image")==image){
                        check(i.getInt("itemQuantity")==1&&i.getInt("pickupSlotMask")==3,"one actual eligible shared reward");handle=i.getInt("itemHandle");
                    }
                    check(handle>0,"authentic physical reward projected");
                    FriarWell.perform(a,b,reverse,Kind.PICKUP_ITEM,handle);
                    check(picker.f().getBoolean(flag)&&other.f().getBoolean(flag)&&picker.f().get(options).size==(crown?3:2)
                            &&other.f().get(options).size==(crown?3:1),"both unlock native selection after real claim");
                    CoopMissileNetworkSmoke.due(a,b,reverse);long repeat=picker.client.submit(Kind.PICKUP_ITEM,handle,0);
                    await(()->picker.rejected(repeat),a,b);
                    for(int s=0;s<2;s++){
                        Remote owner=s==0?a:b,mate=s==0?b:a;
                        int option=crown?choice(s,reverse):com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.valueOf(subclass(s,reverse)).ordinal()+1;
                        CoopMissileNetworkSmoke.due(a,b,s);
                        long bogus=owner.client.submit(kind,crown?99:com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.WARLOCK.ordinal()+1,0);
                        await(()->owner.rejected(bogus),a,b);
                        String before=mate.f().getString("subclass");int armorBefore=mate.f().getInt("armorAbility");
                        FriarSpray.perform(a,b,s,kind,option,0);
                        check(owner.f().get(options).size==0&&mate.f().getString("subclass").equals(before)
                                &&mate.f().getInt("armorAbility")==armorBefore&&hasItem(owner,"RingOfKing")== (s==reverse)&&hasItem(owner,"RuneString")== (s==reverse),"actual native independent choice and private starter tool");
                        if(crown)check(owner.f().getInt("armorAbility")==option&&hasItem(owner,s==reverse?"PrincessArmor":"WarriorArmor"),"actual personal class armor");
                        else check(owner.f().getString("subclass").equals(subclass(s,reverse))
                                &&(owner.f().getInt("fightStance")>=0)==subclass(s,reverse).equals("COMBATMASTER"),"actual native class HUD and private subclass stance");
                        CoopMissileNetworkSmoke.due(a,b,s);long again=owner.client.submit(kind,option,0);await(()->owner.rejected(again),a,b);
                    }
                    picker.close();await(()->other.f().getBoolean("paused"),other);
                    try(Remote back=new Remote(server.port(),reverse,reverse==0?t0:t1)){
                        await(()->stable(back,other),back,other);
                        check(back.f().getBoolean(flag)&&back.f().get(options).size==0&&other.f().get(options).size==0
                                &&back.f().getString("subclass").equals(subclass(reverse,reverse))&&other.f().getString("subclass").equals(subclass(1-reverse,reverse))
                                &&(!crown||back.f().getInt("armorAbility")==choice(reverse,reverse)&&other.f().getInt("armorAbility")==choice(1-reverse,reverse)),
                                "reconnect retains both genuine owner choices");
                    }
                    System.out.println("PASS true dual TCP native "+(crown?"D20 crown":"D10 mask")+" actual Princess/Warrior both seats reverse="+reverse);
                }
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }
    public static final class FriarEnvironment {
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>1&&args[1].equals("actual");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            int[] cells=new int[3],extra={0};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-friar-env-tcp-"),"0.3.2fix1",1006);
                    HeroClass f=actual?HeroClass.FRIAR:HeroClass.MAGE;
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?f:HeroClass.WARRIOR,seat==1?f:HeroClass.WARRIOR)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.FriarEnvironment.fixture(r,seat,actual);
                        Hero h=r.party.heroes()[seat];int c=h.pos,w=r.floor.width();
                        cells[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.FriarEnvironment.concealed(r,c+1,true);
                        cells[1]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.FriarEnvironment.concealed(r,c+w,false);
                        cells[2]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.FriarEnvironment.concealed(r,c+3,true);
                        extra[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.FriarEnvironment.remaining(r)-7;
                        check(extra[0]>=5,"mapping has further actual hidden geometry");
                        h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Reason.class).reason=30;
                        com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping map=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping();map.identify();check(map.collect(h.belongings.backpack),"actual physical mapping scroll");
                        r.party.refreshVision();ready.countDown();server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            });authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual mixed environment fixture ready");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                    check(FriarWell.reason(h)==30,"actual owner private Reason");
                    for(JsonValue row:p.f().get("selfBuffDetails"))check(row.getInt("icon")!=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.REASON,"other class has no Reason HUD");
                    FriarWell.perform(a,b,seat,Kind.SEARCH,-1);
                    check(FriarWell.reason(h)==37&&h.f().get("terrain").getInt(cells[0])==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.DOOR
                            &&p.f().get("terrain").getInt(cells[1])==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.TRAP,"actual shared terrain but owner-only search Reason");
                    FriarWell.perform(a,b,seat,Kind.SEARCH,-1);check(FriarWell.reason(h)==37,"same native secret cannot reward twice");
                    CoopMissileNetworkSmoke.due(a,b,1-seat);
                    long forged=p.client.submit(Kind.READ_SCROLL,FriarSpray.item(h,"ScrollOfMagicMapping").getInt("handle"),0);
                    await(()->p.rejected(forged),a,b);check(FriarWell.reason(h)==37,"foreign handle no reward");
                    FriarSpray.perform(a,b,seat,Kind.READ_SCROLL,FriarSpray.item(h,"ScrollOfMagicMapping").getInt("handle"),0);
                    int expected=Math.min(100,37+extra[0]);
                    check(FriarWell.reason(h)==expected&&p.f().get("terrain").getInt(cells[2])==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.DOOR,"actual physical mapping credit to reader and shared map");
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote restored=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(restored,p),restored,p);
                        check(FriarWell.reason(restored)==expected&&restored.f().get("terrain").getInt(cells[2])==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.DOOR,"owner Reason and shared discovery reconnect");
                    }
                    System.out.println("PASS actual dual TCP mixed Friar personal discovery and Reason seat="+seat+" actual="+actual);
                }
            }finally{server.close();authority.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }
}
