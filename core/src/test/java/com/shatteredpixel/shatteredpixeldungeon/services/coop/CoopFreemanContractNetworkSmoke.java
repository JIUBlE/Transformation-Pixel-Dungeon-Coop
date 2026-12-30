package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopFreemanContractSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;

/** Actual native original crown on either seat, actual TCP authority and reconnect. */
public final class CoopFreemanContractNetworkSmoke {
    static JsonValue entity(JsonValue f,int id){
        for(JsonValue e:f.get("entities"))if(e.getInt("id")==id)return e;
        return null;
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        AtomicInteger target=new AtomicInteger();
        CountDownLatch fixtureReady=new CountDownLatch(1);
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-contract-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopFreemanContractSmoke.crownSeed(),seat==0?HeroClass.FREEMAN:HeroClass.WARRIOR,seat==1?HeroClass.FREEMAN:HeroClass.MAGE)){
                    CoopFreemanContractSmoke.crown(r,seat);
                    Rat m=CoopFreemanContractSmoke.target(r,r.party.heroes()[seat]);
                    target.set(m.id());
                    com.shatteredpixel.shatteredpixeldungeon.Dungeon.gold=1000;
                    r.party.refreshVision();fixtureReady.countDown();server.serve(r);
                }
            }catch(Throwable t){failure.set(t);server.close();fixtureReady.countDown();}
        },"contract-authority");
        authority.start();
        // The native D20 route is generated before opening the test clients.
        // Do not burn the wire handshake deadline while CPU-heavy fixtures are still constructing the room.
        if(!fixtureReady.await(60,TimeUnit.SECONDS)||failure.get()!=null){
            server.close();authority.join(5000);throw new AssertionError("native D20 fixture did not initialize",failure.get());
        }
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            await(()->stable(a,b),a,b);
            Remote h=seat==0?a:b,p=seat==0?b:a;
            check(h.f().getInt("armorAbility")==1&&h.f().getBoolean("armorActionAllowed")
                &&p.f().getInt("armorAbility")==0,"only Freeman has the actual contract");
            reachTurn(a,b,1-seat);
            JsonValue m=entity(h.f(),target.get());
            check(m!=null&&m.getBoolean("hostile"),"real native hostile target visible");
            int cell=m.getInt("cell");
            long forged=p.client.submit(Kind.TARGET_ARMOR_ABILITY,cell,0);await(()->p.rejected(forged),a,b);
            reachTurn(a,b,seat);
            long rev=h.f().getLong("revision");
            int id=player(h.f(),seat).getInt("id");
            float charge=h.f().getFloat("armorCharge"),cost=h.f().getFloat("armorChargeUse");
            long seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,cell,0);
            await(()->h.event(id,"TARGET_ARMOR_ABILITY",rev)!=null&&p.event(id,"TARGET_ARMOR_ABILITY",rev)!=null,a,b);
            JsonValue e=h.event(id,"TARGET_ARMOR_ABILITY",rev),other=p.event(id,"TARGET_ARMOR_ABILITY",rev);
            check(e.getLong("actionId")==other.getLong("actionId")&&e.getLong("inputSequence")==seq&&other.getLong("inputSequence")==-1,"one real action, private sequence");
            await(()->stable(a,b),a,b);
            m=entity(h.f(),target.get());
            check(m!=null&&!m.getBoolean("hostile")&&m.getInt("summonOwnerSlot")==seat,"owner retained in actual replicated state");
            check(h.f().getFloat("armorCharge")>=charge-cost-.01f&&h.f().getFloat("armorCharge")<=charge-cost+.41f,"native armor charge");
            check(h.f().getInt("gold")==800&&p.f().getInt("gold")==800,"shared native elite fee");
            h.close();await(()->p.f().getBoolean("paused"),p);
            try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                JsonValue restored=entity(back.f(),target.get());
                check(restored!=null&&!restored.getBoolean("hostile")&&restored.getInt("summonOwnerSlot")==seat,"same owner after actual reconnect");
            }
            System.out.println("PASS native Freeman contract two TCP participants "+seat);
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }

    /** Actual original Rat King initial class through candidate native admission. */
    public static final class RatkingStarterNetworkSmoke {
        private static JsonValue item(Remote r,String type){
            for(JsonValue row:r.f().get("inventory"))if(type.equals(row.getString("knownType","")))return row;
            return null;
        }
        private static JsonValue talent(Remote r,int id){
            for(JsonValue row:r.f().get("talents"))if(row.getInt("id")==id)return row;
            return null;
        }
        private static boolean buff(Remote r,int slot,String type){
            return CoopMissileNetworkSmoke.hasBuff(player(r.f(),slot),type);
        }
        private static void commit(Remote a,Remote b,int slot,Kind kind,int source,int value)throws Exception{
            CoopMissileNetworkSmoke.due(a,b,slot);Remote h=slot==0?a:b,p=slot==0?b:a;
            int id=player(h.f(),slot).getInt("id");long rev=h.f().getLong("revision"),seq=h.client.submit(kind,source,value);
            await(()->h.event(id,kind.name(),rev)!=null&&p.event(id,kind.name(),rev)!=null,a,b);
            JsonValue own=h.event(id,kind.name(),rev),other=p.event(id,kind.name(),rev);
            check(own.getLong("actionId")==other.getLong("actionId")&&own.getLong("inputSequence")==seq
                    &&other.getLong("inputSequence")==-1,"one actual shared native action and private input sequence "+kind);
            await(()->stable(a,b),a,b);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean dual=Boolean.parseBoolean(args[1]);
            int group=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.ROYAL_PRIVILEGE.ordinal()+1;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();CountDownLatch ready=new CountDownLatch(1);
            AtomicInteger enemyId=new AtomicInteger();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.RatkingStarterSmoke.selected(0,seat,dual),
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.RatkingStarterSmoke.selected(1,seat,dual))){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.RatkingStarterSmoke.prepare(r,seat,dual);
                        Rat m=CoopFreemanContractSmoke.target(r,r.party.heroes()[seat]);m.HP=m.HT=120;m.defenseSkill=0;
                        enemyId.set(m.id());r.party.refreshVision();ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"ratking-starter-authority");
            authority.start();
            if(!ready.await(60,TimeUnit.SECONDS)||failure.get()!=null){
                server.close();authority.join(5000);throw new AssertionError("real native Rat King fixture did not initialize",failure.get());
            }
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                JsonValue staff=item(h,"MagesStaff"),bow=item(h,"SpiritBow"),cloak=item(h,"CloakOfShadows"),mateCloak=item(p,"CloakOfShadows");
                check(staff!=null&&bow!=null&&cloak!=null&&mateCloak!=null&&staff.getBoolean("zapAllowed")&&bow.getBoolean("bowAllowed")
                        &&cloak.getBoolean("cloakAllowed")&&staff.getInt("quickSlot")==2&&bow.getInt("quickSlot")==0&&cloak.getInt("quickSlot")==1
                        &&cloak.getInt("handle")!=mateCloak.getInt("handle"),"private native starter handles and quick slots");
                check(dual?item(p,"MagesStaff")!=null&&item(p,"SpiritBow")!=null&&item(p,"MagesStaff").getInt("handle")!=staff.getInt("handle")
                        &&item(p,"SpiritBow").getInt("handle")!=bow.getInt("handle"):item(p,"MagesStaff")==null&&item(p,"SpiritBow")==null,
                        "two truly independent starter kits or no peer kit disclosure");
                check(talent(h,group)!=null&&talent(h,group).getInt("rank")==0
                        &&(dual?talent(p,group).getInt("rank")==0:talent(p,group)==null),"private native group at initial rank");
                for(int n=0;n<2;n++){
                    check(talent(h,group).getBoolean("upgradeAllowed")&&talent(h,group).getInt("rank")==n,"native lawful earned rank");
                    commit(a,b,seat,Kind.UPGRADE_TALENT,group,n);
                }
                check(talent(h,group).getInt("rank")==2&&!talent(h,group).getBoolean("upgradeAllowed")
                        &&(dual?talent(p,group).getInt("rank")==0:talent(p,group)==null),"only own group actually upgrades");
                CoopMissileNetworkSmoke.due(a,b,seat);
                final long rejectedCloak=h.client.submit(Kind.TOGGLE_CLOAK,mateCloak.getInt("handle"),0);
                await(()->h.rejected(rejectedCloak),a,b);
                int hp=player(h.f(),seat).getInt("hp"),peerHP=player(p.f(),1-seat).getInt("hp");
                JsonValue ration=item(h,"Food"),otherFood=item(p,"Food");
                check(ration!=null&&otherFood!=null&&ration.getBoolean("eatAllowed"),"two original physical starting rations");
                final long rejectedFood=h.client.submit(Kind.EAT_RATION,otherFood.getInt("handle"),0);await(()->h.rejected(rejectedFood),a,b);
                commit(a,b,seat,Kind.EAT_RATION,ration.getInt("handle"),0);
                check(player(h.f(),seat).getInt("hp")==hp+6&&player(p.f(),seat).getInt("hp")==hp+6
                        &&player(p.f(),1-seat).getInt("hp")==peerHP
                        &&buff(h,seat,"WandEmpower")&&buff(p,seat,"WandEmpower")&&buff(h,seat,"PhysicalEmpower")&&buff(p,seat,"PhysicalEmpower")
                        &&!buff(h,1-seat,"WandEmpower")&&!buff(p,1-seat,"PhysicalEmpower"),"two native views, only caster gets three original meal effects");
                check(item(h,"Food")==null&&item(p,"Food")!=null,"one exact personal food spent");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(back,p),back,p);
                    check(talent(back,group).getInt("rank")==2&&item(back,"MagesStaff").getInt("quickSlot")==2
                            &&item(back,"SpiritBow").getInt("quickSlot")==0&&item(back,"CloakOfShadows").getInt("quickSlot")==1
                            &&item(back,"Food")==null&&buff(back,seat,"WandEmpower")&&buff(back,seat,"PhysicalEmpower")
                            &&player(back.f(),seat).getInt("hp")==hp+6,"actual reconnect retains private native starter/rank/meal");
                    Remote left=seat==0?back:p,right=seat==1?back:p;
                    JsonValue m=entity(back.f(),enemyId.get());check(m!=null&&m.getBoolean("hostile"),"actual native target visible");
                    int cell=m.getInt("cell"),before=m.getInt("hp"),charge=item(back,"MagesStaff").getInt("wandCharges");
                    commit(left,right,seat,Kind.ZAP_WAND,item(back,"MagesStaff").getInt("handle"),cell);
                    int damaged=entity(back.f(),enemyId.get()).getInt("hp");
                    check(damaged<before&&entity(p.f(),enemyId.get()).getInt("hp")==damaged
                            &&item(back,"MagesStaff").getInt("wandCharges")==charge-1,"one physical original staff zap and shared native damage");
                    commit(left,right,seat,Kind.SHOOT_BOW,item(back,"SpiritBow").getInt("handle"),cell);
                    check(entity(back.f(),enemyId.get()).getInt("hp")<damaged
                            &&entity(back.f(),enemyId.get()).getInt("hp")==entity(p.f(),enemyId.get()).getInt("hp"),"actual original Rat King bow");
                }
                System.out.println("PASS real dual TCP native Rat King starter and Royal Privilege seat="+seat+" dual="+dual);
            }finally{
                server.close();authority.join(5000);
                if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    /** The wire exposes neither a hidden item level nor the other seat's
     * personal identification; only native committed use reveals its own. */
    public static final class RatkingIntuitionNetworkSmoke {
        static JsonValue image(Remote r,int image){
            for(JsonValue row:r.f().get("inventory"))if(row.getInt("image")==image)return row;
            throw new AssertionError("missing actual private image "+image);
        }
        static JsonValue ring(Remote r){
            for(JsonValue row:r.f().get("inventory"))if(row.getInt("equippedSlot")==4||(row.getInt("equipSlotMask")&8)!=0)return row;
            throw new AssertionError("missing actual physical ring row");
        }
        static boolean hidden(JsonValue item){
            return item!=null&&item.get("knownType").isNull()&&!item.getBoolean("levelKnown")&&item.getInt("displayedLevel")==0;
        }
        static boolean known(JsonValue item,String type,int level){
            return type.equals(item.getString("knownType",""))&&item.getBoolean("levelKnown")&&item.getInt("displayedLevel")==level;
        }
        static void commit(Remote a,Remote b,int slot,Kind kind,int source,int value)throws Exception{
            RatkingStarterNetworkSmoke.commit(a,b,slot,kind,source,value);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),group=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.ROYAL_INTUITION.ordinal()+1;
            int sword=com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.SHORTSWORD,
                armor=com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.ARMOR_LEATHER,
                wand=com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.WAND_MAGIC_MISSILE;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            CountDownLatch ready=new CountDownLatch(1);AtomicInteger enemyId=new AtomicInteger();
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-intuition-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.RATKING,HeroClass.RATKING)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.RatkingIntuitionSmoke.prepare(r,seat);
                        for(int i=0;i<2;i++){
                            com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero h=r.party.heroes()[i];
                            com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword blade=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword();
                            com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor mail=new com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor();
                            com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfAccuracy ring=new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfAccuracy();
                            com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile rod=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile();
                            blade.level(2);mail.level(2);ring.level(2);rod.level(2);rod.cursed=true;
                            check(blade.collect(h.belongings.backpack)&&mail.collect(h.belongings.backpack)
                                    &&ring.collect(h.belongings.backpack)&&rod.collect(h.belongings.backpack),"actual independent unknown physical fixtures");
                            com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse scroll=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse();
                            check(scroll.identify(false).collect(h.belongings.backpack),"actual personal remove curse scroll");
                        }
                        Rat rat=CoopFreemanContractSmoke.target(r,r.party.heroes()[seat]);rat.HP=rat.HT=200;rat.defenseSkill=0;
                        enemyId.set(rat.id());r.party.refreshVision();ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"ratking-intuition-authority");auth.start();
            if(!ready.await(60,TimeUnit.SECONDS)||failure.get()!=null){
                server.close();auth.join(5000);throw new AssertionError("actual Rat King intuition fixture",failure.get());
            }
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                for(int type:new int[]{sword,armor,wand})check(hidden(image(h,type))&&hidden(image(p,type))
                        &&image(h,type).getInt("handle")!=image(p,type).getInt("handle"),"private unknown physical gear without hidden level leak");
                check(hidden(ring(h))&&hidden(ring(p))&&!image(h,wand).getBoolean("zapAllowed"),"unknown ring/wand and original safe aim gate");
                for(int n=0;n<2;n++)commit(a,b,seat,Kind.UPGRADE_TALENT,group,n);
                check(RatkingStarterNetworkSmoke.talent(h,group).getInt("rank")==2&&RatkingStarterNetworkSmoke.talent(p,group).getInt("rank")==0,
                        "native private grouped rank lawfully obtained");
                for(int type:new int[]{sword,armor,wand})check(hidden(image(h,type))&&hidden(image(p,type)),"group rank alone must not fabricate retroactive identification");
                CoopMissileNetworkSmoke.due(a,b,seat);
                long forged=h.client.submit(Kind.EQUIP_ITEM,image(p,sword).getInt("handle"),1);await(()->h.rejected(forged),a,b);
                commit(a,b,seat,Kind.EQUIP_ITEM,image(h,sword).getInt("handle"),1);
                commit(a,b,seat,Kind.EQUIP_ITEM,image(h,armor).getInt("handle"),3);
                commit(a,b,seat,Kind.EQUIP_ITEM,ring(h).getInt("handle"),4);
                check(known(image(h,sword),"Shortsword",2)&&known(image(h,armor),"LeatherArmor",2)&&known(ring(h),"RingOfAccuracy",2),
                        "owner actual equip identifies exact native physical equipment");
                check(hidden(image(p,sword))&&hidden(image(p,armor))&&hidden(ring(p)),"other seat unknown even though same actual item types");
                JsonValue scroll=RatkingStarterNetworkSmoke.item(h,"ScrollOfRemoveCurse");
                commit(a,b,seat,Kind.READ_TARGET_SCROLL,scroll.getInt("handle"),image(h,wand).getInt("handle"));
                check(hidden(image(h,wand))&&image(h,wand).getBoolean("curseKnown")&&image(h,wand).getBoolean("zapAllowed")
                        &&!image(h,wand).getBoolean("wandChargesKnown")&&!image(p,wand).getBoolean("curseKnown")&&!image(p,wand).getBoolean("zapAllowed"),
                        "actual remove curse reveals only own known curse, level and charge remain private");
                JsonValue rat=entity(h.f(),enemyId.get());int before=rat.getInt("hp"),cell=rat.getInt("cell");
                commit(a,b,seat,Kind.ZAP_WAND,image(h,wand).getInt("handle"),cell);
                int hp=entity(h.f(),enemyId.get()).getInt("hp");
                check(hp<before&&entity(p.f(),enemyId.get()).getInt("hp")==hp&&known(image(h,wand),"WandOfMagicMissile",2)
                        &&image(h,wand).getBoolean("wandChargesKnown")&&hidden(image(p,wand)),
                        "one actual native original zap identifies only owner, both see actual damage");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(back,p),back,p);
                    check(RatkingStarterNetworkSmoke.talent(back,group).getInt("rank")==2&&known(image(back,sword),"Shortsword",2)
                            &&known(image(back,armor),"LeatherArmor",2)&&known(ring(back),"RingOfAccuracy",2)&&known(image(back,wand),"WandOfMagicMissile",2)
                            &&hidden(image(p,sword))&&hidden(image(p,armor))&&hidden(ring(p))&&hidden(image(p,wand)),
                            "actual reconnect preserves native rank and exact owner knowledge");
                }
                System.out.println("PASS real TCP original Royal Intuition private knowledge seat="+seat);
            }finally{
                server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");
            }
        }
    }
    /** Actual personal King Wisdom input, native effects, same physical enemy
     * both clients and reconnection (full five-route clock/damage in JVM smoke). */
    public static final class RatkingWisdomNetworkSmoke {
        static boolean buff(Remote r,int slot,String type){return CoopMissileNetworkSmoke.hasBuff(player(r.f(),slot),type);}
        static void commit(Remote a,Remote b,int slot,Kind k,int source,int value)throws Exception{
            RatkingStarterNetworkSmoke.commit(a,b,slot,k,source,value);
        }
        static JsonValue item(Remote r,String type){return RatkingStarterNetworkSmoke.item(r,type);}
        static int hp(Remote r,int id){return entity(r.f(),id).getInt("hp");}
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),group=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.KINGS_WISDOM.ordinal()+1;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();CountDownLatch ready=new CountDownLatch(1);
            AtomicInteger enemyId=new AtomicInteger();
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-wisdom-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.RATKING,HeroClass.RATKING)){
                        Rat rat=com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.RatkingWisdomSmoke.geometry(r,seat);
                        enemyId.set(rat.id());ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"ratking-wisdom-authority");auth.start();
            if(!ready.await(60,TimeUnit.SECONDS)||failure.get()!=null){
                server.close();auth.join(5000);throw new AssertionError("actual Rat King wisdom fixture",failure.get());
            }
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                int enemy=enemyId.get(),cell=entity(h.f(),enemy).getInt("cell");
                for(int n=0;n<2;n++)commit(a,b,seat,Kind.UPGRADE_TALENT,group,n);
                check(RatkingStarterNetworkSmoke.talent(h,group).getInt("rank")==2&&RatkingStarterNetworkSmoke.talent(p,group).getInt("rank")==0,
                        "private actual legal grouped rank");
                for(int n=0;n<2;n++)commit(a,b,1-seat,Kind.UPGRADE_TALENT,group,n);
                int old=hp(h,enemy);
                commit(a,b,seat,Kind.TOGGLE_CLOAK,item(h,"CloakOfShadows").getInt("handle"),0);
                check(item(h,"CloakOfShadows").getBoolean("cloakActive")&&!item(p,"CloakOfShadows").getBoolean("cloakActive"),
                        "actual native personal cloak before surprise");
                commit(a,b,seat,Kind.ATTACK,enemy,0);
                int first=hp(h,enemy);check(first<old&&hp(p,enemy)==first,"first native surprise and same actual enemy damage");
                commit(a,b,1-seat,Kind.TOGGLE_CLOAK,item(p,"CloakOfShadows").getInt("handle"),0);
                commit(a,b,1-seat,Kind.ATTACK,enemy,0);
                check(hp(h,enemy)<first&&hp(h,enemy)==hp(p,enemy),"other original owner attacks same enemy");
                commit(a,b,seat,Kind.SHOOT_BOW,item(h,"SpiritBow").getInt("handle"),cell);
                check(buff(h,seat,"FollowupStrikeTracker")&&buff(p,seat,"FollowupStrikeTracker")
                        &&!buff(h,1-seat,"FollowupStrikeTracker")&&!buff(p,1-seat,"FollowupStrikeTracker"),"both real clients see own bow followup only");
                commit(a,b,seat,Kind.ZAP_WAND,item(h,"MagesStaff").getInt("handle"),cell);
                commit(a,b,seat,Kind.WAIT,-1,0);
                check(buff(h,seat,"LingeringMagicTracker")&&buff(p,seat,"LingeringMagicTracker")
                        &&buff(h,seat,"FollowupStrikeTracker")&&buff(p,seat,"FollowupStrikeTracker")
                        &&buff(h,seat,"PatientStrikeTracker")&&buff(p,seat,"PatientStrikeTracker")
                        &&!buff(h,1-seat,"LingeringMagicTracker")&&!buff(p,1-seat,"LingeringMagicTracker"),
                        "actual original wand/bow/WAIT trackers on correct owner only");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(back,p),back,p);
                    check(RatkingStarterNetworkSmoke.talent(back,group).getInt("rank")==2
                            &&buff(back,seat,"LingeringMagicTracker")&&buff(back,seat,"FollowupStrikeTracker")&&buff(back,seat,"PatientStrikeTracker"),
                            "real reconnect retains each current original timed attack tracker");
                    Remote left=seat==0?back:p,right=seat==1?back:p;
                    int prior=hp(back,enemy);commit(left,right,seat,Kind.ATTACK,enemy,0);
                    check(hp(back,enemy)<prior&&hp(back,enemy)==hp(p,enemy)
                            &&!buff(back,seat,"LingeringMagicTracker")&&!buff(p,seat,"LingeringMagicTracker")
                            &&!buff(back,seat,"FollowupStrikeTracker")&&!buff(p,seat,"FollowupStrikeTracker")
                            &&!buff(back,seat,"PatientStrikeTracker")&&!buff(p,seat,"PatientStrikeTracker"),
                            "actual next native attack consumes own three trackers, shared enemy damage");
                }
                System.out.println("PASS real TCP native Rat King Kings Wisdom seat="+seat);
            }finally{
                server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");
            }
        }
    }
    /** Actual ranked Rat King defense on either real seat of the server. */
    public static final class RatkingNobleNetworkSmoke {
        static boolean buff(Remote r,int slot,String type){return CoopMissileNetworkSmoke.hasBuff(player(r.f(),slot),type);}
        static JsonValue item(Remote r,String type){return RatkingStarterNetworkSmoke.item(r,type);}
        static void commit(Remote a,Remote b,int s,Kind k,int source,int v)throws Exception{RatkingStarterNetworkSmoke.commit(a,b,s,k,source,v);}
        static int shield(Remote r,int s){return player(r.f(),s).getInt("shield");}
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),group=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.NOBLE_CAUSE.ordinal()+1;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();CountDownLatch ready=new CountDownLatch(1);
            AtomicInteger enemy=new AtomicInteger(),planted=new AtomicInteger(),step=new AtomicInteger();
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-noble-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.RATKING,HeroClass.RATKING)){
                        Rat rat=com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.RatkingWisdomSmoke.geometry(r,seat);
                        com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                        h.HP=5;
                        com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile rod=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile(),
                                mateRod=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile();
                        rod.level(2);mateRod.level(10);rod.identify(false);mateRod.identify(false);
                        check(rod.collect(h.belongings.backpack)&&mateRod.collect(p.belongings.backpack),"physical independent high wands");
                        rod.curCharges=1;
                        com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot.Seed seed=new com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot.Seed();
                        seed.identify(false);check(seed.collect(p.belongings.backpack),"actual physical Earthroot seed");
                        planted.set(p.pos);
                        int neighbor=-1;
                        for(int dy=-1;dy<=1&&neighbor<0;dy++)for(int dx=-1;dx<=1&&neighbor<0;dx++){
                            int c=p.pos+dy*r.floor.width()+dx;
                            if(c!=p.pos&&r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.pit[c]&&r.floor.traps.get(c)==null
                                    &&com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(c)==null)neighbor=c;
                        }
                        check(neighbor>=0,"native safe peer step fixture");step.set(neighbor);
                        enemy.set(rat.id());r.party.refreshVision();ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"ratking-noble-authority");auth.start();
            if(!ready.await(60,TimeUnit.SECONDS)||failure.get()!=null){server.close();auth.join(5000);throw new AssertionError("native Rat King Noble Cause fixture",failure.get());}
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                for(int n=0;n<2;n++)commit(a,b,seat,Kind.UPGRADE_TALENT,group,n);
                check(RatkingStarterNetworkSmoke.talent(h,group).getInt("rank")==2&&RatkingStarterNetworkSmoke.talent(p,group).getInt("rank")==0,
                        "actual private grouped rank");
                JsonValue rod=item(h,"WandOfMagicMissile"),mateRod=item(p,"WandOfMagicMissile");
                check(rod!=null&&mateRod!=null&&rod.getInt("displayedLevel")==2&&mateRod.getInt("displayedLevel")==10&&rod.getInt("wandCharges")==1,
                        "original exact last-charge fixtures");
                int peerCharge=mateRod.getInt("wandCharges"),ownBefore=shield(h,seat),peerBefore=shield(h,1-seat);
                commit(a,b,seat,Kind.ZAP_WAND,rod.getInt("handle"),entity(h.f(),enemy.get()).getInt("cell"));
                check(item(h,"WandOfMagicMissile").getInt("wandCharges")==0&&item(p,"WandOfMagicMissile").getInt("wandCharges")==peerCharge
                        &&shield(h,seat)==ownBefore+5&&shield(p,seat)==shield(h,seat)
                        &&shield(h,1-seat)==peerBefore&&shield(p,1-seat)==peerBefore,
                        "native highest own wand last charge generates full shielding on both views");
                check(player(h.f(),seat).getInt("hp")*2<player(h.f(),seat).getInt("maxHp"),"actual native low HP before attack");
                commit(a,b,seat,Kind.ATTACK,enemy.get(),0);
                check(buff(h,seat,"AggressiveBarrierCooldown")&&buff(p,seat,"AggressiveBarrierCooldown")
                        &&!buff(h,1-seat,"AggressiveBarrierCooldown")&&!buff(p,1-seat,"AggressiveBarrierCooldown"),
                        "native own low HP attack and actual cooldown both views");
                commit(a,b,seat,Kind.TOGGLE_CLOAK,item(h,"CloakOfShadows").getInt("handle"),0);
                check(buff(h,seat,"ProtectiveShadowsTracker")&&buff(p,seat,"ProtectiveShadowsTracker")
                        &&!buff(h,1-seat,"ProtectiveShadowsTracker")&&!buff(p,1-seat,"ProtectiveShadowsTracker"),
                        "native defensive cloak ownership");
                JsonValue seed=item(p,"Seed");check(seed!=null&&seed.getBoolean("seedPlantAllowed"),"native personal plant action");
                commit(a,b,1-seat,Kind.SEED_PLANT,seed.getInt("handle"),0);
                commit(a,b,1-seat,Kind.CELL,step.get(),0);
                check(player(p.f(),1-seat).getInt("cell")==step.get(),"actual off seed movement");
                commit(a,b,1-seat,Kind.CELL,planted.get(),0);
                check(player(p.f(),1-seat).getInt("cell")==planted.get()&&item(p,"Seed")==null
                        &&buff(h,seat,"Barkskin")&&buff(p,seat,"Barkskin")&&!buff(h,1-seat,"Barkskin")&&!buff(p,1-seat,"Barkskin")
                        &&buff(h,1-seat,"Armor")&&buff(p,1-seat,"Armor"),"real peer plant only ranked observer gains native Barkskin");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(back,p),back,p);
                    check(RatkingStarterNetworkSmoke.talent(back,group).getInt("rank")==2
                            &&buff(back,seat,"AggressiveBarrierCooldown")&&buff(back,seat,"Barkskin")&&!buff(back,1-seat,"Barkskin")
                            &&buff(back,1-seat,"Armor")&&shield(back,seat)==shield(p,seat),
                            "actual reconnect retains native defensive group and exact current owners");
                }
                System.out.println("PASS original Rat King Noble Cause real TCP seat="+seat);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }
    /** Both real TCP clients observe the same exact native food action clock. */
    public static final class RatkingRoyalMealNetworkSmoke {
        static JsonValue item(Remote r,String type){return RatkingStarterNetworkSmoke.item(r,type);}
        static boolean buff(JsonValue f,int seat,String name){return CoopMissileNetworkSmoke.hasBuff(player(f,seat),name);}
        static JsonValue[] eat(Remote a,Remote b,int seat,float cost)throws Exception{
            CoopMissileNetworkSmoke.due(a,b,seat);
            Remote own=seat==0?a:b,peer=seat==0?b:a;
            JsonValue before=own.f();int hero=player(before,seat).getInt("id");
            float ownTime=player(before,seat).getFloat("nextTime"),peerTime=player(before,1-seat).getFloat("nextTime");
            long rev=before.getLong("revision"),seq=own.client.submit(Kind.EAT_RATION,item(own,"Food").getInt("handle"),0);
            await(()->FractionalClockNetworkSmoke.receipt(own,hero,Kind.EAT_RATION,rev)!=null&&FractionalClockNetworkSmoke.receipt(peer,hero,Kind.EAT_RATION,rev)!=null,a,b);
            JsonValue x=FractionalClockNetworkSmoke.receipt(own,hero,Kind.EAT_RATION,rev),
                    y=FractionalClockNetworkSmoke.receipt(peer,hero,Kind.EAT_RATION,rev);
            FractionalClockNetworkSmoke.checkViews(x,y);
            check(x.get("event").getLong("inputSequence")==seq&&y.get("event").getLong("inputSequence")==-1&&
                    x.get("event").getLong("actionId")==y.get("event").getLong("actionId"),"actual single food action");
            check(Math.abs(player(x,seat).getFloat("nextTime")-ownTime-cost)<.001f
                    &&player(x,1-seat).getFloat("nextTime")==peerTime,"exact native food clock "+cost+" does not move other seat's time");
            await(()->stable(a,b),a,b);
            check(item(own,"Food")==null,"physical owner food consumed");
            return new JsonValue[]{x,y};
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]),group=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.RK_ROYAL_MEAL.ordinal()+1;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();CountDownLatch ready=new CountDownLatch(1);
            AtomicInteger enemy=new AtomicInteger();
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-royalmeal-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.RATKING,HeroClass.RATKING)){
                        Rat rat=com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.RatkingRoyalMealSmoke.prepare(r,seat);
                        enemy.set(rat.id());ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"ratking-royalmeal-authority");auth.start();
            if(!ready.await(60,TimeUnit.SECONDS)||failure.get()!=null){server.close();auth.join(5000);throw new AssertionError("native Rat King Royal Meal fixture",failure.get());}
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                for(int n=0;n<rank;n++)RatkingStarterNetworkSmoke.commit(a,b,seat,Kind.UPGRADE_TALENT,group,n);
                check(RatkingStarterNetworkSmoke.talent(h,group).getInt("rank")==rank&&RatkingStarterNetworkSmoke.talent(p,group).getInt("rank")==0,"actual independent grouped second-tier investment");
                JsonValue[] plain=eat(a,b,1-seat,3f);
                check(!buff(plain[0],1-seat,"Recharging")&&!buff(plain[1],1-seat,"Recharging")&&item(h,"Food")!=null,"unranked peer actual food no native recharging; own ration remains");
                JsonValue[] boosted=eat(a,b,seat,1f);
                for(String name:new String[]{"WarriorFoodImmunity","Recharging","ArtifactRecharge","Haste","PhysicalEmpower"})
                    check(buff(boosted[0],seat,name)&&buff(boosted[1],seat,name)
                            &&!buff(boosted[0],1-seat,name)&&!buff(boosted[1],1-seat,name),"both actual committed frames show owner native "+name);
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(back,p),back,p);
                    check(RatkingStarterNetworkSmoke.talent(back,group).getInt("rank")==rank
                            &&item(back,"Food")==null&&item(p,"Food")==null
                            &&buff(back.f(),seat,"PhysicalEmpower")&&buff(p.f(),seat,"PhysicalEmpower")
                            &&!buff(back.f(),1-seat,"PhysicalEmpower"),"actual reconnect preserves native remaining boost and exact ration custody");
                    Remote left=seat==0?back:p,right=seat==1?back:p;
                    int old=entity(back.f(),enemy.get()).getInt("hp");
                    RatkingStarterNetworkSmoke.commit(left,right,seat,Kind.ATTACK,enemy.get(),0);
                    check(entity(back.f(),enemy.get()).getInt("hp")<old&&entity(p.f(),enemy.get()).getInt("hp")==entity(back.f(),enemy.get()).getInt("hp")
                            &&!buff(back.f(),seat,"PhysicalEmpower")&&!buff(p.f(),seat,"PhysicalEmpower"),"native actual first attack uses focused meal after reconnect");
                }
                System.out.println("PASS original Rat King second-tier Royal Meal real TCP seat="+seat+" rank="+rank);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }
    /** Native Restoration item custody, owner and terrain, over real TCP. */
    public static final class RatkingRestorationNetworkSmoke {
        static JsonValue item(Remote r,String type){return RatkingStarterNetworkSmoke.item(r,type);}
        static boolean buff(JsonValue f,int seat,String name){return CoopMissileNetworkSmoke.hasBuff(player(f,seat),name);}
        static JsonValue[] cast(Remote a,Remote b,int seat,Kind kind,int source,int value)throws Exception{
            CoopMissileNetworkSmoke.due(a,b,seat);
            Remote own=seat==0?a:b,peer=seat==0?b:a;
            JsonValue before=own.f();int hero=player(before,seat).getInt("id");
            long rev=before.getLong("revision"),seq=own.client.submit(kind,source,value);
            await(()->FractionalClockNetworkSmoke.receipt(own,hero,kind,rev)!=null&&FractionalClockNetworkSmoke.receipt(peer,hero,kind,rev)!=null,a,b);
            JsonValue x=FractionalClockNetworkSmoke.receipt(own,hero,kind,rev),y=FractionalClockNetworkSmoke.receipt(peer,hero,kind,rev);
            FractionalClockNetworkSmoke.checkViews(x,y);
            check(x.get("event").getLong("inputSequence")==seq&&y.get("event").getLong("inputSequence")==-1
                    &&x.get("event").getLong("actionId")==y.get("event").getLong("actionId"),"one exact shared native "+kind);
            await(()->stable(a,b),a,b);return new JsonValue[]{x,y};
        }
        static int terrain(JsonValue f,int c){return f.get("terrain").getInt(c);}
        static int grass(JsonValue f,int center){
            int n=0,w=f.getInt("width");
            for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++)
                if(terrain(f,center+dx+dy*w)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.HIGH_GRASS)n++;
            return n;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]),group=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.RESTORATION.ordinal()+1;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();CountDownLatch ready=new CountDownLatch(1);
            AtomicInteger enemy=new AtomicInteger();
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-restoration-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.RATKING,HeroClass.RATKING)){
                        Rat rat=com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.RatkingRestorationSmoke.prepare(r,seat);
                        enemy.set(rat.id());ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"ratking-restoration-authority");auth.start();
            if(!ready.await(60,TimeUnit.SECONDS)||failure.get()!=null){server.close();auth.join(5000);throw new AssertionError("native Rat King Restoration fixture",failure.get());}
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                for(int n=0;n<rank;n++)RatkingStarterNetworkSmoke.commit(a,b,seat,Kind.UPGRADE_TALENT,group,n);
                check(RatkingStarterNetworkSmoke.talent(h,group).getInt("rank")==rank&&RatkingStarterNetworkSmoke.talent(p,group).getInt("rank")==0,"actual independent grouped rank");
                JsonValue potion=item(h,"PotionOfPurity");int ownCell=player(h.f(),seat).getInt("cell");
                JsonValue[] drink=cast(a,b,seat,Kind.DRINK_POTION,potion.getInt("handle"),0);
                int expected=Math.round(player(drink[0],seat).getInt("maxHp")*(.035f*rank+.03f));
                check(item(h,"PotionOfPurity").getInt("quantity")==1&&item(p,"PotionOfPurity").getInt("quantity")==2,
                        "one exact consumed physical bottle in own inventory");
                for(JsonValue frame:drink){
                    check(grass(frame,ownCell)==2+2*rank&&player(frame,seat).getInt("shield")==expected
                            &&CoopMissileNetworkSmoke.hasBuff(entity(frame,enemy.get()),"Roots")&&!buff(frame,1-seat,"Roots")
                            &&buff(frame,seat,"LiquidAgilACCTracker")&&buff(frame,seat,"LiquidAgilEVATracker")&&!buff(frame,1-seat,"LiquidAgilACCTracker"),
                            "actual native drink: synchronized terrain+root, owner barrier and accuracy/evasion");
                }
                RatkingStarterNetworkSmoke.commit(a,b,seat,Kind.ATTACK,enemy.get(),0);
                check(!buff(h.f(),seat,"LiquidAgilACCTracker")&&!buff(p.f(),seat,"LiquidAgilACCTracker"),"one actual original melee accuracy");
                int cell=entity(h.f(),enemy.get()).getInt("cell");
                JsonValue[] thrown=cast(a,b,seat,Kind.THROW_POTION,item(h,"PotionOfPurity").getInt("handle"),cell);
                check(item(h,"PotionOfPurity")==null&&item(p,"PotionOfPurity").getInt("quantity")==2,"final exact thrown bottle only");
                for(JsonValue frame:thrown)
                    check(frame.get("event").getInt("targetCell")==cell&&CoopMissileNetworkSmoke.hasBuff(entity(frame,enemy.get()),"Roots")
                            &&!buff(frame,1-seat,"Roots")&&buff(frame,seat,"LiquidAgilACCTracker")&&!buff(frame,1-seat,"LiquidAgilACCTracker"),
                            "actual native throw impact and original owner accuracy, not peer");
                JsonValue[] scroll=cast(a,b,seat,Kind.READ_SCROLL,item(h,"ScrollOfRecharging").getInt("handle"),0);
                check(item(h,"ScrollOfRecharging")==null&&item(p,"ScrollOfRecharging")!=null,"actual exact one personal original scroll");
                for(JsonValue frame:scroll)check(buff(frame,seat,"ScrollEmpower")&&buff(frame,seat,"Invisibility")&&!buff(frame,1-seat,"ScrollEmpower")&&!buff(frame,1-seat,"Invisibility"),
                        "native original personal scroll empower and stealth visible to both");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(back,p),back,p);
                    check(RatkingStarterNetworkSmoke.talent(back,group).getInt("rank")==rank&&item(back,"PotionOfPurity")==null
                            &&item(back,"ScrollOfRecharging")==null&&buff(back.f(),seat,"ScrollEmpower")&&!buff(back.f(),1-seat,"ScrollEmpower"),
                            "actual reconnect retains exact native ability owner and consumed sources");
                    Remote left=seat==0?back:p,right=seat==1?back:p;
                    for(int n=rank+1;n>0;n--){
                        int old=entity(back.f(),enemy.get()).getInt("hp");
                        JsonValue[] zap=cast(left,right,seat,Kind.ZAP_WAND,item(back,"MagesStaff").getInt("handle"),cell);
                        for(JsonValue frame:zap)check(entity(frame,enemy.get()).getInt("hp")<old&&buff(frame,seat,"ScrollEmpower")== (n>1)
                                &&!buff(frame,1-seat,"ScrollEmpower"),"each actual boosted native zap consumes one original empowerment");
                    }
                }
                System.out.println("PASS original Rat King Restoration real TCP seat="+seat+" rank="+rank);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }
    /** Actual masked TCP vision, native item delivery and search. */
    public static final class RatkingVisionNetworkSmoke {
        static JsonValue item(Remote r,String type){return RatkingStarterNetworkSmoke.item(r,type);}
        static boolean buff(JsonValue f,int seat,String name){return CoopMissileNetworkSmoke.hasBuff(player(f,seat),name);}
        static boolean sees(Remote r,int c){return r.f().getString("personalFov").charAt(c)=='1';}
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]),group=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.KINGS_VISION.ordinal()+1;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();CountDownLatch ready=new CountDownLatch(1);
            AtomicInteger enemy=new AtomicInteger(),hiddenCell=new AtomicInteger(),cardinal=new AtomicInteger(),diagonal=new AtomicInteger();
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-vision-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.RATKING,HeroClass.RATKING)){
                        Rat rat=com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.RatkingVisionSmoke.prepare(r,seat);
                        int pos=r.party.heroes()[seat].pos,w=r.floor.width();
                        for(int dx=-2;dx<=3;dx++)com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(pos-w+dx,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WALL);
                        Rat hidden=new Rat();hidden.pos=pos-2*w;hidden.HP=hidden.HT=500;hidden.state=hidden.PASSIVE;
                        r.floor.mobs.add(hidden);com.shatteredpixel.shatteredpixeldungeon.actors.Actor.addDelayed(hidden,100);
                        hiddenCell.set(hidden.pos);
                        cardinal.set(pos-2);diagonal.set(pos-2+2*w);
                        com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(cardinal.get(),com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.SECRET_DOOR);
                        com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(diagonal.get(),com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.SECRET_DOOR);
                        enemy.set(rat.id());r.party.refreshVision();ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"ratking-vision-authority");auth.start();
            if(!ready.await(60,TimeUnit.SECONDS)||failure.get()!=null){server.close();auth.join(5000);throw new AssertionError("native Rat King Vision fixture",failure.get());}
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                check(!sees(h,hiddenCell.get())&&!sees(p,hiddenCell.get()),"actual wall hides original target before rank");
                for(int n=0;n<rank;n++)RatkingStarterNetworkSmoke.commit(a,b,seat,Kind.UPGRADE_TALENT,group,n);
                check(RatkingStarterNetworkSmoke.talent(h,group).getInt("rank")==rank&&RatkingStarterNetworkSmoke.talent(p,group).getInt("rank")==0
                        &&sees(h,hiddenCell.get())&&!sees(p,hiddenCell.get())&&h.f().getString("teamFov").charAt(hiddenCell.get())=='1'
                        &&p.f().getString("teamFov").charAt(hiddenCell.get())=='1',"native height senses personal sight changes; team rendering shares union only");
                CoopMissileNetworkSmoke.due(a,b,1-seat);
                int charge=item(p,"MagesStaff").getInt("wandCharges");long bad=p.client.submit(Kind.ZAP_WAND,item(p,"MagesStaff").getInt("handle"),hiddenCell.get());
                await(()->p.rejected(bad),a,b);check(item(p,"MagesStaff").getInt("wandCharges")==charge,"peer shared rendering cannot target through private vision");
                int cell=entity(h.f(),enemy.get()).getInt("cell"),hp=entity(h.f(),enemy.get()).getInt("hp");
                long badFood=p.client.submit(Kind.THROW_ITEM,item(p,"Food").getInt("handle"),cell);
                await(()->p.rejected(badFood),a,b);check(item(p,"Food").getInt("quantity")==1,"unranked native peer hostile target denied");
                JsonValue[] first=RatkingRestorationNetworkSmoke.cast(a,b,seat,Kind.THROW_ITEM,item(h,"Food").getInt("handle"),cell);
                check(item(h,"Food").getInt("quantity")==1&&item(p,"Food").getInt("quantity")==1,"physical owner ration only");
                for(JsonValue f:first)check(entity(f,enemy.get()).getInt("hp")==hp&&CoopMissileNetworkSmoke.hasBuff(entity(f,enemy.get()),"Blindness")
                        &&buff(f,seat,"ImprovisedProjectileCooldown")&&!buff(f,1-seat,"ImprovisedProjectileCooldown"),
                        "real original harmless physical impact and owner cooldown in each exact committed frame");
                RatkingRestorationNetworkSmoke.cast(a,b,seat,Kind.THROW_ITEM,item(h,"Food").getInt("handle"),cell);
                check(item(h,"Food")==null&&item(p,"Food").getInt("quantity")==1,"second exact thrown ration while cooldown active");
                RatkingStarterNetworkSmoke.commit(a,b,1-seat,Kind.SEARCH,-1,0);
                int door=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.DOOR;
                check(h.f().get("terrain").getInt(cardinal.get())!=door&&h.f().get("terrain").getInt(diagonal.get())!=door,"unranked search leaves hidden surfaces");
                RatkingStarterNetworkSmoke.commit(a,b,seat,Kind.SEARCH,-1,0);
                check(h.f().get("terrain").getInt(cardinal.get())==door&&p.f().get("terrain").getInt(cardinal.get())==door
                        &&(h.f().get("terrain").getInt(diagonal.get())==door)==(rank==2)
                        &&h.f().get("terrain").getInt(diagonal.get())==p.f().get("terrain").getInt(diagonal.get()),"actual native radius circle/square and shared map discovery");
                JsonValue[] zap=RatkingRestorationNetworkSmoke.cast(a,b,seat,Kind.ZAP_WAND,item(h,"MagesStaff").getInt("handle"),cell);
                for(JsonValue f:zap)check(entity(f,enemy.get()).getInt("hp")<hp&&buff(f,seat,"CharAwareness")&&!buff(f,1-seat,"CharAwareness"),
                        "real wand strike grants only actual original owner awareness");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(back,p),back,p);
                    check(RatkingStarterNetworkSmoke.talent(back,group).getInt("rank")==rank&&item(back,"Food")==null
                            &&buff(back.f(),seat,"CharAwareness")&&!buff(back.f(),1-seat,"CharAwareness")
                            &&buff(back.f(),seat,"ImprovisedProjectileCooldown")&&sees(back,hiddenCell.get())&&!sees(p,hiddenCell.get()),
                            "real reconnect exact remaining native effects and personal vision");
                }
                System.out.println("PASS original Rat King Kings Vision real TCP seat="+seat+" rank="+rank);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }
    /** Native kill refund and physical missile durability over real sockets. */
    public static final class RatkingPursuitNetworkSmoke {
        static JsonValue item(Remote r,String type){return RatkingStarterNetworkSmoke.item(r,type);}
        static void kill(Remote a,Remote b,int seat,int id,int rank)throws Exception{
            CoopMissileNetworkSmoke.due(a,b,seat);Remote own=seat==0?a:b;
            float before=player(own.f(),seat).getFloat("nextTime"),other=player(own.f(),1-seat).getFloat("nextTime");
            JsonValue[] frames=RatkingRestorationNetworkSmoke.cast(a,b,seat,Kind.ATTACK,id,0);
            for(JsonValue f:frames){
                JsonValue target=entity(f,id);
                float cost=player(f,seat).getFloat("nextTime")-before;
                check((target==null||target.getInt("hp")==0)&&player(f,1-seat).getFloat("nextTime")==other
                        &&(rank==2?Math.abs(cost)<.001f:rank==1?Math.abs(cost)<.001f||Math.abs(cost-1)<.001f:Math.abs(cost-1)<.001f),
                        "actual native kill refund clock seat="+seat+" rank="+rank+" cost="+cost);
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]),group=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.PURSUIT.ordinal()+1;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();CountDownLatch ready=new CountDownLatch(1);
            AtomicInteger enemy=new AtomicInteger(),peerEnemy=new AtomicInteger(),projectile=new AtomicInteger();
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-pursuit-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.RATKING,HeroClass.RATKING)){
                        Rat rat=com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.RatkingPursuitSmoke.prepare(r,seat);
                        int w=r.floor.width(),left=r.party.heroes()[seat].pos,right=r.party.heroes()[1-seat].pos;
                        rat.HP=1;enemy.set(rat.id());
                        Rat other=new Rat();other.pos=right+w;other.HP=1;other.HT=500;other.state=other.PASSIVE;other.defenseSkill=0;
                        Rat ranged=new Rat();ranged.pos=left+w;ranged.HP=ranged.HT=500;ranged.state=ranged.PASSIVE;ranged.defenseSkill=0;
                        for(Rat m:new Rat[]{other,ranged}){r.floor.mobs.add(m);com.shatteredpixel.shatteredpixeldungeon.actors.Actor.addDelayed(m,100);}
                        peerEnemy.set(other.id());projectile.set(ranged.id());r.party.refreshVision();ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"ratking-pursuit-authority");auth.start();
            if(!ready.await(60,TimeUnit.SECONDS)||failure.get()!=null){server.close();auth.join(5000);throw new AssertionError("native Rat King Pursuit fixture",failure.get());}
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                for(int n=0;n<rank;n++)RatkingStarterNetworkSmoke.commit(a,b,seat,Kind.UPGRADE_TALENT,group,n);
                check(RatkingStarterNetworkSmoke.talent(h,group).getInt("rank")==rank&&RatkingStarterNetworkSmoke.talent(p,group).getInt("rank")==0,"actual grouped independent rank");
                kill(a,b,seat,enemy.get(),rank);kill(a,b,1-seat,peerEnemy.get(),0);
                JsonValue own=item(h,"ThrowingStone"),peer=item(p,"ThrowingStone");
                float cost=100f/Math.round(5f*(1+(1+rank)/4f))+.001f,normal=100f/5f+.001f;
                check(Math.abs(own.getFloat("missileUseCost")-cost)<.001f&&Math.abs(peer.getFloat("missileUseCost")-normal)<.001f
                        &&own.getInt("quantity")==2&&peer.getInt("quantity")==2,"actual client private owner exact durability cost");
                float before=own.getFloat("missileDurability"),peerBefore=peer.getFloat("missileDurability");
                int cell=entity(h.f(),projectile.get()).getInt("cell"),hp=entity(h.f(),projectile.get()).getInt("hp");
                JsonValue[] hit=RatkingRestorationNetworkSmoke.cast(a,b,seat,Kind.THROW_MISSILE,own.getInt("handle"),cell);
                for(JsonValue f:hit)check(entity(f,projectile.get()).getInt("hp")<hp,"both actual physical native missile damage");
                check(item(h,"ThrowingStone").getInt("quantity")==1&&Math.abs(item(h,"ThrowingStone").getFloat("missileDurability")-(before-cost))<.001f
                        &&item(p,"ThrowingStone").getInt("quantity")==2&&item(p,"ThrowingStone").getFloat("missileDurability")==peerBefore,
                        "real native physical projectile remaining owner wear, peer unchanged");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(back,p),back,p);
                    check(RatkingStarterNetworkSmoke.talent(back,group).getInt("rank")==rank&&item(back,"ThrowingStone").getInt("quantity")==1
                            &&Math.abs(item(back,"ThrowingStone").getFloat("missileDurability")-(before-cost))<.001f
                            &&item(p,"ThrowingStone").getFloat("missileDurability")==peerBefore,"real reconnect exact owner rank and native physical wear");
                }
                System.out.println("PASS original Rat King Pursuit real TCP seat="+seat+" rank="+rank);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }
    public static final class RatkingForesightNetworkSmoke {
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();CountDownLatch ready=new CountDownLatch(1);
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-foresight-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.RATKING,HeroClass.RATKING)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.RatkingForesightSmoke.prepare(r,seat,rank);
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"ratking-foresight-authority");auth.start();
            if(!ready.await(60,TimeUnit.SECONDS)||failure.get()!=null){server.close();auth.join(5000);throw new AssertionError("native Foresight fixture",failure.get());}
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;
                await(()->stable(a,b),a,b);
                check(h.f().getBoolean("selfSecretHint")&&!p.f().getBoolean("selfSecretHint"),"private native arrival signal, not shared");
                int group=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.POWER_WITHIN.ordinal()+1;
                JsonValue row=RatkingStarterNetworkSmoke.talent(h,group);
                check(row.getInt("rank")==rank&&row.getBoolean("upgradeAllowed")== (rank<2),"actual legal group rank and own remaining point");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(back,p),back,p);
                    check(back.f().getBoolean("selfSecretHint")&&!p.f().getBoolean("selfSecretHint"),"reconnect preserves only original owner's private signal");
                }
                System.out.println("PASS original Rat King Foresight owner-private TCP diagnostic seat="+seat+" rank="+rank);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }
    /** Exact native physical wand/resin ownership through private TCP plans and application. */
    public static final class RatkingResinNetworkSmoke {
        static JsonValue item(Remote r,String type){return RatkingStarterNetworkSmoke.item(r,type);}
        static JsonValue plan(Remote r,int ingredient){
            for(JsonValue plan:r.f().get("alchemyPlans"))
                if(plan.get("materials").size==1&&plan.get("materials").getInt(0)==ingredient)return plan;
            throw new AssertionError("actual private resin plan");
        }
        static void reject(Remote a,Remote b,int seat,Kind kind,int source,int value)throws Exception{
            CoopMissileNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b;
            long seq=h.client.submit(kind,source,value);await(()->h.rejected(seq),a,b);await(()->stable(a,b),a,b);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();CountDownLatch ready=new CountDownLatch(1);
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-resin-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.RATKING,HeroClass.RATKING)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.RatkingResinSmoke.prepare(r,seat,rank);
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"ratking-resin-authority");auth.start();
            if(!ready.await(60,TimeUnit.SECONDS)||failure.get()!=null){server.close();auth.join(5000);throw new AssertionError("native resin fixture",failure.get());}
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;
                await(()->stable(a,b),a,b);
                int ownWand=-1;
                if(rank==2){
                    for(JsonValue row:h.f().get("inventory"))if(row.getString("knownType","").isEmpty()&&row.getBoolean("curseKnown")&&!row.getBoolean("levelKnown")&&row.getInt("equipmentTier",-1)==-1){
                        check(ownWand==-1,"one actual curse-known unidentified ingredient");
                        ownWand=row.getInt("handle");
                    }
                    check(ownWand>0&&item(h,"WandOfFrost")==null,"do not leak ingredient's actual identity/level before native conversion");
                }else ownWand=item(h,"WandOfFrost").getInt("handle");
                final int physical=ownWand;
                int peerWand=item(p,"WandOfFrost").getInt("handle");
                JsonValue own=plan(h,ownWand),peer=plan(p,peerWand);
                check(own.getInt("cost")==5&&peer.getInt("cost")==5&&own.getInt("id")!=peer.getInt("id"),"two exact owner-private native recipes");
                reject(a,b,seat,Kind.ALCHEMY_PLAN,peer.getInt("id"),6);
                check(h.f().getInt("energy")==20&&plan(h,physical)!=null&&item(p,"WandOfFrost")!=null,"no foreign debit or custody leak");
                RatkingRestorationNetworkSmoke.cast(a,b,seat,Kind.ALCHEMY_PLAN,own.getInt("id"),6);
                check(item(h,"WandOfFrost")==null&&item(h,"ArcaneResin").getInt("quantity")==4+rank
                        &&item(p,"WandOfFrost")!=null&&h.f().getInt("energy")==15&&p.f().getInt("energy")==15,"native personal recipe output and one shared energy debit");
                RatkingRestorationNetworkSmoke.cast(a,b,1-seat,Kind.ALCHEMY_PLAN,peer.getInt("id"),6);
                check(item(p,"ArcaneResin").getInt("quantity")==4&&item(h,"ArcaneResin").getInt("quantity")==4+rank,"unranked actual peer native yield");
                int source=item(h,"ArcaneResin").getInt("handle"),target=item(h,"WandOfLightning").getInt("handle"),foreign=item(p,"WandOfLightning").getInt("handle");
                JsonValue offers=item(h,"ArcaneResin").get("resinApplyOffers");
                check(offers.size==2&&offers.getInt(0)==target&&offers.getInt(1)==1&&item(p,"ArcaneResin").get("resinApplyOffers").getInt(0)==foreign,
                        "only exact own identified eligible wand and original cost");
                reject(a,b,seat,Kind.RESIN_APPLY,source,foreign);
                check(item(h,"ArcaneResin").getInt("quantity")==4+rank&&item(p,"WandOfLightning").getInt("displayedLevel")==0,"foreign target rejected");
                CoopMissileNetworkSmoke.due(a,b,seat);
                float before=player(h.f(),seat).getFloat("nextTime"),other=player(h.f(),1-seat).getFloat("nextTime");
                JsonValue[] frames=RatkingRestorationNetworkSmoke.cast(a,b,seat,Kind.RESIN_APPLY,source,target);
                for(JsonValue f:frames)check(Math.abs(player(f,seat).getFloat("nextTime")-before-1f)<.001f
                        &&player(f,1-seat).getFloat("nextTime")==other&&f.get("event").getInt("targetCell")==-1
                        &&f.get("event").getInt("targetId")==-1,"one native turn, private handles never in public target "+
                        (player(f,seat).getFloat("nextTime")-before)+"/"+(player(f,1-seat).getFloat("nextTime")-other)+"/"+f.get("event").getInt("targetCell")+"/"+f.get("event").getInt("targetId"));
                check(item(h,"ArcaneResin").getInt("quantity")==3+rank&&item(h,"WandOfLightning").getInt("displayedLevel")==1
                        &&item(p,"ArcaneResin").getInt("quantity")==4&&item(p,"WandOfLightning").getInt("displayedLevel")==0,"both real client private inventories");
                reject(a,b,seat,Kind.RESIN_APPLY,source,target);
                check(item(h,"ArcaneResin").getInt("quantity")==3+rank,"stale handles cannot replay consumption");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(back,p),back,p);
                    JsonValue result=item(back,"ArcaneResin");int refreshed=item(back,"WandOfLightning").getInt("handle");
                    check(result.getInt("quantity")==3+rank&&result.get("resinApplyOffers").getInt(0)==refreshed&&result.get("resinApplyOffers").getInt(1)==2
                            &&item(p,"WandOfLightning").getInt("displayedLevel")==0,"reconnect exact physical custody and recalculated native next cost");
                }
                System.out.println("PASS original Rat King resin native private TCP diagnostic seat="+seat+" rank="+rank);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }
    public static final class RatkingSealNetworkSmoke {
        static JsonValue item(Remote r,String type){return RatkingStarterNetworkSmoke.item(r,type);}
        static int mask(JsonValue seal,int target){
            JsonValue offers=seal.get("sealAffixOffers");
            for(int i=0;i<offers.size;i+=2)if(offers.getInt(i)==target)return offers.getInt(i+1);
            return 0;
        }
        static void reject(Remote a,Remote b,int seat,Kind kind,int source,int value)throws Exception{
            CoopMissileNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b;
            long seq=h.client.submit(kind,source,value);await(()->h.rejected(seq),a,b);await(()->stable(a,b),a,b);
        }
        static void castZero(Remote a,Remote b,int seat,Kind kind,int source,int value)throws Exception{
            CoopMissileNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b;
            float before=player(h.f(),seat).getFloat("nextTime"),other=player(h.f(),1-seat).getFloat("nextTime");
            JsonValue[] frames=RatkingRestorationNetworkSmoke.cast(a,b,seat,kind,source,value);
            for(JsonValue f:frames)check(Math.abs(player(f,seat).getFloat("nextTime")-before)<.001f&&player(f,1-seat).getFloat("nextTime")==other
                    &&f.get("event").getInt("targetId")==-1&&f.get("event").getInt("targetCell")==-1,
                    "native zero-turn seal action and private target redaction "+kind);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();CountDownLatch ready=new CountDownLatch(1);
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-seal-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.RATKING,HeroClass.RATKING)){
                        Rat rat=com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.RatkingRoyalMealSmoke.prepare(r,seat);
                        rat.destroyWithoutRewards();r.party.refreshVision();
                        com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero h=r.party.heroes()[seat];
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.RatkingAdmissionSmoke.invest(r,h,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.POWER_WITHIN,rank);
                        for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero owner:r.party.heroes()){
                            com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor old=owner.belongings.armor;
                            old.upgrade();old.inscribe(owner==h&&rank==2?new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Affection():new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Obfuscation());
                            com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor replacement=new com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor();
                            replacement.identify(false);replacement.inscribe(new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Potential());
                            check(replacement.collect(owner.belongings.backpack),"actual physical replacement armor");
                        }
                        r.party.refreshVision();ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"ratking-seal-authority");auth.start();
            if(!ready.await(60,TimeUnit.SECONDS)||failure.get()!=null){server.close();auth.join(5000);throw new AssertionError("native seal fixture",failure.get());}
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;await(()->stable(a,b),a,b);
                JsonValue own=item(h,"ClothArmor"),peer=item(p,"ClothArmor");
                check(own.getBoolean("sealDetachAllowed")&&peer.getBoolean("sealDetachAllowed")&&own.getInt("displayedLevel")==1&&peer.getInt("displayedLevel")==1,
                        "native two exact physical upgraded attached seals");
                reject(a,b,seat,Kind.DETACH_SEAL,peer.getInt("handle"),0);
                check(item(h,"BrokenSeal")==null&&item(p,"BrokenSeal")==null,"foreign standalone detach denied");
                int armorHandle=own.getInt("handle");
                castZero(a,b,seat,Kind.DETACH_SEAL,armorHandle,0);
                JsonValue seal=item(h,"BrokenSeal"),dest=item(h,"LeatherArmor");
                check(seal!=null&&seal.getInt("quantity")==1&&seal.getInt("displayedLevel")==1&&item(p,"BrokenSeal")==null
                        &&item(h,"ClothArmor").getInt("displayedLevel")==0&&item(p,"ClothArmor").getInt("displayedLevel")==1
                        &&mask(seal,dest.getInt("handle"))==3,"actual owner detached physical seal and native glyph conflict choices");
                reject(a,b,seat,Kind.AFFIX_SEAL_KEEP_GLYPH,seal.getInt("handle"),item(p,"LeatherArmor").getInt("handle"));
                castZero(a,b,seat,Kind.AFFIX_SEAL_KEEP_GLYPH,seal.getInt("handle"),dest.getInt("handle"));
                check(item(h,"BrokenSeal")==null&&item(h,"LeatherArmor").getBoolean("sealDetachAllowed")&&item(h,"LeatherArmor").getInt("displayedLevel")==1
                        &&!item(p,"LeatherArmor").getBoolean("sealDetachAllowed"),"actual personal upgraded native seal transferred to unequipped armor");
                castZero(a,b,seat,Kind.DETACH_SEAL,item(h,"LeatherArmor").getInt("handle"),0);
                seal=item(h,"BrokenSeal");own=item(h,"ClothArmor");
                check(mask(seal,own.getInt("handle"))==1&&item(h,"LeatherArmor").getInt("displayedLevel")==0,"actual second detached seal no glyph conflict on original");
                castZero(a,b,seat,Kind.AFFIX_SEAL,seal.getInt("handle"),own.getInt("handle"));
                check(item(h,"BrokenSeal")==null&&item(h,"ClothArmor").getBoolean("sealDetachAllowed")&&item(h,"ClothArmor").getInt("displayedLevel")==1
                        &&item(p,"ClothArmor").getInt("displayedLevel")==1,"exact actual physical seal recovered, peer unaffected");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(back,p),back,p);
                    check(item(back,"ClothArmor").getBoolean("sealDetachAllowed")&&item(back,"ClothArmor").getInt("displayedLevel")==1
                            &&item(back,"BrokenSeal")==null&&item(p,"ClothArmor").getBoolean("sealDetachAllowed"),"reconnect correct exact custody and private options");
                }
                System.out.println("PASS original Rat King standalone seal native private TCP diagnostic seat="+seat+" rank="+rank);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }
    /** True candidate Rat King class entry and actual private TCP point
     * allocation after the original D10 boss/mask and D11 transition. */
    public static final class RatkingAdmissionNetworkSmoke {
        private static final com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent[] GROUPS=
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.RatkingAdmissionSmoke.GROUPS;
        private static final int KING=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.KING.ordinal()+1;
        private static int expected(int pattern,int index){
            return com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.RatkingAdmissionSmoke.rank(pattern,index);
        }
        static void deny(Remote a,Remote b,int slot,Kind kind,int source,int value)throws Exception{
            CoopMissileNetworkSmoke.due(a,b,slot);Remote h=slot==0?a:b;
            long sequence=h.client.submit(kind,source,value);await(()->h.rejected(sequence),a,b);
        }
        static void verify(Remote h,int pattern){
            check("RATKING".equals(player(h.f(),h.client.slot()).getString("type"))&&h.f().getBoolean("masteryUnlocked")
                    &&"NONE".equals(h.f().getString("subclass"))&&h.f().get("availableSubclasses").size==0
                    &&h.f().get("subclassChoices").size==1&&h.f().get("subclassChoices").getInt(0)==KING,
                    "real native base class, actual mastery entitlement but KING unavailable");
            for(int i=0;i<GROUPS.length;i++){
                JsonValue row=RatkingStarterNetworkSmoke.talent(h,GROUPS[i].ordinal()+1);
                check(row!=null&&row.getInt("rank")==expected(pattern,i)&&row.getBoolean("ported")&&!row.getBoolean("upgradeAllowed"),
                        "actual own legal rank and exhausted tier budget "+GROUPS[i]);
            }
            check(RatkingStarterNetworkSmoke.talent(h,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.RK_BATTLEMAGE.ordinal()+1)==null,
                    "no unselected native KING talent layout");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();CountDownLatch ready=new CountDownLatch(1);
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ratking-admission-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.MasterySmoke.tenguSeed(),
                            HeroClass.RATKING,HeroClass.RATKING)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.RatkingAdmissionSmoke.prepare(r);
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"ratking-admission-authority");auth.start();
            if(!ready.await(60,TimeUnit.SECONDS)||failure.get()!=null){server.close();auth.join(5000);throw new AssertionError("native D1-D11 fixture",failure.get());}
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                await(()->stable(a,b),a,b);
                for(int slot=0;slot<2;slot++){
                    Remote h=slot==0?a:b,p=slot==0?b:a;
                    int pattern=slot==seat?0:1;
                    check(h.f().getBoolean("masteryUnlocked")&&"NONE".equals(h.f().getString("subclass"))
                            &&h.f().get("availableSubclasses").size==0,"wire actual crown-independent class gate");
                    for(int i=0;i<GROUPS.length;i++){
                        int id=GROUPS[i].ordinal()+1,want=expected(pattern,i),peer=RatkingStarterNetworkSmoke.talent(p,id).getInt("rank");
                        JsonValue row=RatkingStarterNetworkSmoke.talent(h,id);
                        check(row.getInt("rank")==0&&row.getBoolean("ported"),"actual original private grouped slot "+GROUPS[i]);
                        for(int n=0;n<want;n++){
                            check(RatkingStarterNetworkSmoke.talent(h,id).getBoolean("upgradeAllowed"),"actual lawful native point available");
                            RatkingStarterNetworkSmoke.commit(a,b,slot,Kind.UPGRADE_TALENT,id,n);
                            check(RatkingStarterNetworkSmoke.talent(h,id).getInt("rank")==n+1
                                    &&RatkingStarterNetworkSmoke.talent(p,id).getInt("rank")==peer,"committed native personal rank, unchanged peer");
                        }
                    }
                    verify(h,pattern);
                    deny(a,b,slot,Kind.CHOOSE_SUBCLASS,KING,0);
                    deny(a,b,slot,Kind.CHOOSE_SUBCLASS,com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.BATTLEMAGE.ordinal()+1,0);
                    deny(a,b,slot,Kind.UPGRADE_TALENT,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.RK_BATTLEMAGE.ordinal()+1,0);
                    deny(a,b,slot,Kind.UPGRADE_TALENT,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.HEARTY_MEAL.ordinal()+1,0);
                    deny(a,b,slot,Kind.UPGRADE_TALENT,GROUPS[0].ordinal()+1,expected(pattern,0));
                }
                Remote h=seat==0?a:b,p=seat==0?b:a;
                verify(h,0);verify(p,1);
                JsonValue own=RatkingStarterNetworkSmoke.item(h,"MagesStaff"),mate=RatkingStarterNetworkSmoke.item(p,"MagesStaff");
                check(own!=null&&mate!=null&&own.getInt("handle")!=mate.getInt("handle"),"private independent native class equipment");
                deny(a,b,seat,Kind.ZAP_WAND,mate.getInt("handle"),player(h.f(),seat).getInt("cell"));
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(back,p),back,p);verify(back,0);verify(p,1);
                    check(RatkingStarterNetworkSmoke.item(back,"MagesStaff")!=null
                            &&RatkingStarterNetworkSmoke.item(back,"SpiritBow")!=null
                            &&RatkingStarterNetworkSmoke.item(back,"CloakOfShadows")!=null,"fresh remote owns original physical class equipment");
                }
                System.out.println("PASS actual two TCP Rat King base class allocations all original groups, closed KING and reconnect seat="+seat);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }
    /** Test-only KING entry over two actual TCP clients. Production still
     * denies the specialization and all unaudited active abilities. */
    public static final class RatkingKingInitNetworkSmoke {
        private static final int KING=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.KING.ordinal()+1;
        private static final String[] NATIVE_BUFFS={"DarkHook","Ninja_Energy","MonkEnergy","FightStance","Reason","RitualTracker"};
        static JsonValue item(Remote r,String type){return RatkingStarterNetworkSmoke.item(r,type);}
        static void deny(Remote a,Remote b,int seat,Kind kind,int source,int value)throws Exception{
            RatkingAdmissionNetworkSmoke.deny(a,b,seat,kind,source,value);await(()->stable(a,b),a,b);
        }
        static int chargers(Remote r,int slot){
            int n=0;for(JsonValue b:player(r.f(),slot).get("buffs"))if("Charger".equals(b.asString()))n++;return n;
        }
        static void verify(Remote h,Remote peer,boolean selected){
            check(chargers(h,h.client.slot())==chargers(peer,h.client.slot()),"both clients see same native charger count");
            check((selected?"KING":"NONE").equals(h.f().getString("subclass")),"personal native KING wire choice");
            check((selected==(item(h,"Tatteki")!=null))&&(selected==(item(h,"RitualDagger")!=null)),
                    "exact private physical mastery kit once");
            for(String buff:NATIVE_BUFFS){
                check(RatkingStarterNetworkSmoke.buff(h,h.client.slot(),buff)==selected&&
                        RatkingStarterNetworkSmoke.buff(peer,h.client.slot(),buff)==selected,
                        "both clients same native entity buff state "+buff);
            }
            if(selected){
                check(h.f().get("availableSubclasses").size==0,"no repeat grant option");
                JsonValue rank=RatkingStarterNetworkSmoke.talent(h,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.RK_BERSERKER.ordinal()+1);
                check(rank!=null&&rank.getInt("rank")==0&&!rank.getBoolean("upgradeAllowed"),"original T3 is(NONE) zero point rule unchanged");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();CountDownLatch ready=new CountDownLatch(1);
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-king-init-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.MasterySmoke.tenguSeed(),
                            HeroClass.RATKING,HeroClass.RATKING)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.RatkingKingInitSmoke.prepare(r,seat);
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.RatkingKingInitSmoke.fill(r.party.heroes()[seat],1);
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"king-init-test-authority");auth.start();
            if(!ready.await(60,TimeUnit.SECONDS)||failure.get()!=null){server.close();auth.join(5000);throw new AssertionError("native D1-D11 KING fixture",failure.get());}
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;await(()->stable(a,b),a,b);
                verify(h,p,false);verify(p,h,false);
                int hCharge=chargers(h,seat),pCharge=chargers(p,1-seat);
                check(h.f().getBoolean("masteryUnlocked")&&p.f().getBoolean("masteryUnlocked")
                        &&h.f().get("availableSubclasses").size==0&&p.f().get("availableSubclasses").size==1
                        &&p.f().get("availableSubclasses").getInt(0)==KING,"actual combined physical slots private permission");
                int filler=item(h,"Dagger").getInt("handle");
                deny(a,b,1-seat,Kind.DROP_ITEM,filler,1);
                deny(a,b,seat,Kind.CHOOSE_SUBCLASS,KING,0);
                verify(h,p,false);verify(p,h,false);
                RatkingStarterNetworkSmoke.commit(a,b,seat,Kind.DROP_ITEM,filler,1);
                check(h.f().get("availableSubclasses").size==1&&h.f().get("availableSubclasses").getInt(0)==KING,
                        "physical native drop frees combined slots");
                RatkingStarterNetworkSmoke.commit(a,b,seat,Kind.CHOOSE_SUBCLASS,KING,0);
                verify(h,p,true);verify(p,h,false);
                check(chargers(h,seat)==hCharge+1&&chargers(p,1-seat)==pCharge,"new native weapon charger in addition to preexisting wand charger");
                deny(a,b,seat,Kind.CHOOSE_SUBCLASS,KING,0);
                deny(a,b,seat,Kind.UPGRADE_TALENT,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.RK_BERSERKER.ordinal()+1,0);
                deny(a,b,seat,Kind.CHOOSE_FIGHT_STANCE,1,0);
                deny(a,b,seat,Kind.NINJA_THROW_PREPARE,-1,0);
                deny(a,b,seat,Kind.ACTIVATE_BERSERK,-1,0);
                deny(a,b,seat,Kind.DARK_HOOK,player(p.f(),1-seat).getInt("cell"),0);
                RatkingStarterNetworkSmoke.commit(a,b,1-seat,Kind.CHOOSE_SUBCLASS,KING,0);
                verify(h,p,true);verify(p,h,true);
                check(chargers(h,seat)==hCharge+1&&chargers(p,1-seat)==pCharge+1,"both native weapon chargers independently installed");
                check(item(h,"Tatteki").getInt("handle")!=item(p,"Tatteki").getInt("handle")&&
                        item(h,"RitualDagger").getInt("handle")!=item(p,"RitualDagger").getInt("handle"),"independent physical kit ownership");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(back,p),back,p);verify(back,p,true);verify(p,back,true);
                    check(item(back,"Tatteki").getInt("handle")!=item(p,"Tatteki").getInt("handle"),"private kit reconnect");
                }
                System.out.println("PASS test-only native KING initialization actual two TCP clients seat="+seat);
            }finally{server.close();auth.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }
}
