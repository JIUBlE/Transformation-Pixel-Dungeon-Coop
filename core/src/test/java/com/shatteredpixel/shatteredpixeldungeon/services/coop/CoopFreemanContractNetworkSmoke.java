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

    /** Actual original Rat King initial class through a test-only admission
     * compilation layer. Shipping class availability remains closed. */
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
}
