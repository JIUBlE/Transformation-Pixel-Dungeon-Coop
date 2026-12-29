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
            if(kind==Kind.SPRAY_GUN)check(e.getInt("targetCell")==q&&peer.getInt("targetCell")==q&&e.get("castTrace").size>0,"shared visible spray trace");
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
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>1&&args[1].equals("actual");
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
                if(actual)check(h.f().getString("subclass").equals("NONE")&&h.f().get("availableSubclasses").size==1
                        &&h.f().get("availableSubclasses").getInt(0)==choice,"real selected owner eligible");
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
}
