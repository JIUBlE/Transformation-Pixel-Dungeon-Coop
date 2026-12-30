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

public final class CoopDuelistNetworkSmoke {
    static JsonValue rapier(Remote r){
        for(JsonValue i:r.f().get("inventory"))if("Rapier".equals(i.getString("knownType","")))return i;
        throw new AssertionError("missing personal rapier");
    }
    static int hit(Remote a,Remote b,int slot,int target,int start,int landing)throws Exception{
        CoopMissileNetworkSmoke.due(a,b,slot);
        Remote owner=slot==0?a:b,other=slot==0?b:a;
        int id=player(owner.f(),slot).getInt("id");long rev=owner.f().getLong("revision");
        long seq=owner.client.submit(Kind.WEAPON_ABILITY,rapier(owner).getInt("handle"),target);
        await(()->owner.event(id,"WEAPON_ABILITY",rev)!=null&&other.event(id,"WEAPON_ABILITY",rev)!=null,a,b);
        JsonValue e=owner.event(id,"WEAPON_ABILITY",rev),f=other.event(id,"WEAPON_ABILITY",rev);
        check(e.getLong("actionId")==f.getLong("actionId")&&e.getLong("inputSequence")==seq
                &&f.getLong("inputSequence")==-1&&e.getInt("from")==start&&e.getInt("to")==landing
                &&f.getInt("from")==start&&f.getInt("to")==landing&&e.getInt("targetCell")==target,
                "both received same original lunge and private input sequence");
        await(()->stable(a,b),a,b);
        int hp=CoopMissileNetworkSmoke.enemy(owner,target).getInt("hp");
        check(CoopMissileNetworkSmoke.enemy(other,target).getInt("hp")==hp
                &&player(owner.f(),slot).getInt("cell")==landing&&player(other.f(),slot).getInt("cell")==landing,
                "same actual enemy HP and landing");
        return hp;
    }
    static JsonValue force(Remote r){
        for(JsonValue i:r.f().get("inventory"))if("RingOfForce".equals(i.getString("knownType","")))return i;
        throw new AssertionError("missing personal force ring");
    }
    static void equipForce(Remote a,Remote b,int slot)throws Exception{
        CoopMissileNetworkSmoke.due(a,b,slot);
        Remote owner=slot==0?a:b,other=slot==0?b:a;
        int id=player(owner.f(),slot).getInt("id");long rev=owner.f().getLong("revision");
        check(!force(owner).getBoolean("brawlerAllowed"),"backpack stance unavailable");
        owner.client.submit(Kind.EQUIP_ITEM,force(owner).getInt("handle"),4);
        await(()->owner.event(id,"EQUIP_ITEM",rev)!=null&&other.event(id,"EQUIP_ITEM",rev)!=null,a,b);
        await(()->stable(a,b),a,b);
        check(force(owner).getBoolean("brawlerAllowed")&&!force(owner).getBoolean("brawlerActive"),"equipped native self action projection");
    }
    static void toggleForce(Remote a,Remote b,int slot,boolean active)throws Exception{
        CoopMissileNetworkSmoke.due(a,b,slot);
        Remote owner=slot==0?a:b,other=slot==0?b:a;
        int id=player(owner.f(),slot).getInt("id"),pos=player(owner.f(),slot).getInt("cell");
        long rev=owner.f().getLong("revision");
        float time=owner.f().getFloat("decisionTime"),mateTime=player(owner.f(),1-slot).getFloat("nextTime");
        boolean otherStance=force(other).getBoolean("brawlerActive");
        long seq=owner.client.submit(Kind.WEAPON_ABILITY,force(owner).getInt("handle"),pos);
        await(()->owner.event(id,"WEAPON_ABILITY",rev)!=null&&other.event(id,"WEAPON_ABILITY",rev)!=null,a,b);
        JsonValue e=owner.event(id,"WEAPON_ABILITY",rev),p=other.event(id,"WEAPON_ABILITY",rev);
        check(e.getLong("actionId")==p.getLong("actionId")&&e.getLong("inputSequence")==seq&&p.getLong("inputSequence")==-1
                &&e.getInt("from")==pos&&e.getInt("to")==pos&&e.getInt("targetCell")==pos,"shared stationary stance receipt");
        await(()->stable(a,b),a,b);
        check(force(owner).getBoolean("brawlerActive")==active&&force(other).getBoolean("brawlerActive")==otherStance
                &&owner.f().getFloat("decisionTime")==time&&player(owner.f(),1-slot).getFloat("nextTime")==mateTime,
                "zero-time personal stance, same decision and mate clock");
    }
    public static void main(String[] args)throws Exception{
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-duelist-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.DUELIST,HeroClass.DUELIST)){
                    for(Mob m:r.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    Hero a=r.party.heroes()[0],b=r.party.heroes()[1];
                    int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
                    a.pos=c-2*w;b.pos=c-2;a.HT=a.HP=b.HT=b.HP=100;
                    for(Hero owner:new Hero[]{a,b}){
                        com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce ring=
                                new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce();
                        ring.identify();check(ring.collect(owner.belongings.backpack),"real ring fixture");
                    }
                    Rat rat=new Rat();rat.pos=c;rat.HT=rat.HP=500;rat.state=rat.PASSIVE;r.floor.mobs.add(rat);Actor.add(rat);
                    r.party.refreshVision();server.serve(r);
                }
            }catch(Throwable e){failure.set(e);server.close();}
        },"duelist-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            CoopMissileNetworkSmoke.due(a,b,1);
            int start=player(b.f(),1).getInt("cell"),w=b.f().getInt("width"),c=start+2,other=player(b.f(),0).getInt("cell");
            int ha=rapier(a).getInt("handle"),hb=rapier(b).getInt("handle");
            check(ha!=hb&&rapier(a).getInt("abilityCharges")==2&&rapier(b).getInt("abilityCharges")==2,"private physical abilities/charge");
            long forged=b.client.submit(Kind.WEAPON_ABILITY,ha,c);await(()->b.rejected(forged),a,b);
            long friendly=b.client.submit(Kind.WEAPON_ABILITY,hb,other);await(()->b.rejected(friendly),a,b);
            check(rapier(b).getInt("abilityCharges")==2&&CoopMissileNetworkSmoke.enemy(b,c).getInt("hp")==500,"rejected action no charge/damage");
            int hp=hit(a,b,1,c,start,c-1);
            check(hp<500&&rapier(a).getInt("abilityCharges")==2&&rapier(b).getInt("abilityCharges")==1,"only acting Duelist pays");
            int hp2=hit(a,b,0,c,other,c-w);
            check(hp2<hp&&rapier(a).getInt("abilityCharges")==1&&rapier(b).getInt("abilityCharges")==1,"both independently attack");
            equipForce(a,b,0);equipForce(a,b,1);
            CoopMissileNetworkSmoke.due(a,b,1);
            final long wrong=b.client.submit(Kind.WEAPON_ABILITY,force(a).getInt("handle"),player(b.f(),1).getInt("cell"));
            await(()->b.rejected(wrong),a,b);
            final long nonself=b.client.submit(Kind.WEAPON_ABILITY,force(b).getInt("handle"),player(a.f(),0).getInt("cell"));
            await(()->b.rejected(nonself),a,b);
            toggleForce(a,b,1,true);toggleForce(a,b,1,false);toggleForce(a,b,1,true);
            toggleForce(a,b,0,true);toggleForce(a,b,0,false);
            b.close();await(()->a.f().getBoolean("paused"),a);
            try(Remote rejoin=new Remote(server.port(),1,t1)){
                await(()->stable(a,rejoin),a,rejoin);
                check(rapier(rejoin).getInt("abilityCharges")==1&&CoopMissileNetworkSmoke.enemy(rejoin,c).getInt("hp")==hp2
                        &&player(rejoin.f(),1).getInt("cell")==c-1&&player(rejoin.f(),0).getInt("cell")==c-w,"rejoin exact shared state without replay");
                check(force(rejoin).getBoolean("brawlerActive")&&!force(a).getBoolean("brawlerActive"),
                        "reconnect retains independent native brawler state");
                // A snapshot may retain the last committed receipt as metadata; render
                // only incremental frames, never replay that receipt on snapshot.
                check(rejoin.event(player(rejoin.f(),0).getInt("id"),"WEAPON_ABILITY",-1)==null
                        &&rejoin.event(player(rejoin.f(),1).getInt("id"),"WEAPON_ABILITY",-1)==null,
                        "rejoin has no replayed weapon-ability frame");
            }
            System.out.println("PASS real dual TCP Duelist: two personal rapiers, rejected foreign/friendly, synchronized native lunges, personal zero-time brawler toggles, no replay");
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }

    public static final class CoopMartialStanceNetworkSmoke {
        static JsonValue item(Remote r){
            for(JsonValue i:r.f().get("inventory"))if("WalkStick".equals(i.getString("knownType",""))||"Quarterstaff".equals(i.getString("knownType","")))return i;
            throw new AssertionError("missing native staff");
        }
        static boolean stance(Remote r,int slot){
            for(JsonValue b:player(r.f(),slot).get("buffs"))if("DefensiveStance".equals(b.asString()))return true;
            return false;
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);boolean staff=Boolean.parseBoolean(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-martial-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        for(Mob m:r.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                        for(int j=0;j<2;j++){
                            Hero h=r.party.heroes()[j];h.STR=15;
                            com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon w=j==slot&&staff?new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Quarterstaff():new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WalkStick();
                            w.identify(false);h.belongings.weapon=w;w.activate(h);
                        }
                        r.party.heroes()[slot].grantMartialMastery();
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopChainsSmoke.fixture(r,slot);
                        server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"martial-authority");
            authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote d=slot==0?a:b,o=slot==0?b:a;
                CoopMissileNetworkSmoke.due(a,b,slot);
                int own=player(d.f(),slot).getInt("cell"),other=player(d.f(),1-slot).getInt("cell"),actor=player(d.f(),slot).getInt("id");
                check(item(d).getBoolean("abilityAllowed")&&item(d).getInt("abilityCharges")==2
                    &&!item(o).getBoolean("abilityAllowed")&&item(o).getInt("abilityCharges")==-1,"private original mastery meter");
                long wrong=d.client.submit(Kind.WEAPON_ABILITY,item(o).getInt("handle"),own);await(()->d.rejected(wrong),a,b);
                long ally=d.client.submit(Kind.WEAPON_ABILITY,item(d).getInt("handle"),other);await(()->d.rejected(ally),a,b);
                float before=d.f().getFloat("decisionTime"),peer=player(d.f(),1-slot).getFloat("nextTime");
                long rev=d.f().getLong("revision"),seq=d.client.submit(Kind.WEAPON_ABILITY,item(d).getInt("handle"),own);
                await(()->d.event(actor,"WEAPON_ABILITY",rev)!=null&&o.event(actor,"WEAPON_ABILITY",rev)!=null,a,b);
                JsonValue x=d.event(actor,"WEAPON_ABILITY",rev),y=o.event(actor,"WEAPON_ABILITY",rev);
                check(x.getLong("actionId")==y.getLong("actionId")&&x.getLong("inputSequence")==seq&&y.getLong("inputSequence")==-1,"same native stationary cast, private sequence");
                await(()->stable(a,b),a,b);
                check(stance(d,slot)&&stance(o,slot)&&!stance(d,1-slot)&&!stance(o,1-slot)
                    &&item(d).getInt("abilityCharges")==1&&d.f().getFloat("decisionTime")==before&&player(d.f(),1-slot).getFloat("nextTime")==peer,
                    "actual zero-time personal stance, native buff and private charge");
                d.close();await(()->o.f().getBoolean("paused"),o);
                try(Remote again=new Remote(server.port(),slot,slot==0?t0:t1)){
                    await(()->stable(o,again),o,again);
                    check(stance(again,slot)&&item(again).getInt("abilityCharges")==1,"native stance exact reconnect");
                }
                System.out.println("PASS actual dual TCP martial stance, seat="+slot+" staff="+staff);
            }finally{server.close();authority.join(5000);if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    /** Native actor/crown fixture, real wire cast, active-image reconnect and actual weapon refund. */
    public static final class FeintNetworkSmoke {
        static JsonValue image(JsonValue f,int seat){
            for(JsonValue row:f.get("entities"))if("AfterImage".equals(row.getString("type",""))&&row.getInt("summonOwnerSlot",-1)==seat)return row;
            return null;
        }
        static boolean buff(JsonValue e,String name){
            for(JsonValue b:e.get("buffs"))if(name.equals(b.asString()))return true;
            return false;
        }
        static JsonValue actionFrame(Remote r,long id){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.get("event").getLong("actionId")==id)return f;
            throw new AssertionError("missing exact committed Wire action frame "+id);
        }
        static float charge(JsonValue f){
            for(JsonValue i:f.get("inventory"))if("Rapier".equals(i.getString("knownType","")))return i.getInt("abilityCharges")+i.getFloat("abilityPartialCharge");
            throw new AssertionError("owner physical rapier");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            boolean champion=args.length>1&&"champion".equals(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-feint-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(champion?
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.MasterySmoke.tenguSeed():123456789L,
                            HeroClass.DUELIST,HeroClass.DUELIST)){
                        if(champion)com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ChampionSmoke.prepare(r,seat);
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.FeintSmoke.prepare(r,seat);
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.FeintSmoke.geometry(r,seat,false);
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"feint-native-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual crown/actor fixture ready "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    CoopMissileNetworkSmoke.due(a,b,seat);
                    int actor=player(h.f(),seat).getInt("id"),old=player(h.f(),seat).getInt("cell"),dest=old+1;
                    if(champion){
                        long swapRev=h.f().getLong("revision");
                        h.client.submit(Kind.CHAMPION_SWAP,ChampionNetworkSmoke.gear(h.f(),1).getInt("handle"),ChampionNetworkSmoke.gear(h.f(),2).getInt("handle"));
                        await(()->h.event(actor,"CHAMPION_SWAP",swapRev)!=null&&p.event(actor,"CHAMPION_SWAP",swapRev)!=null,a,b);
                        await(()->stable(a,b),a,b);
                        check(rapier(h).getInt("equippedSlot")==2&&ChampionNetworkSmoke.charge(h.f(),1)==charge(h.f()),
                                "native Champion counter will use actual secondary Rapier and shared meter");
                    }
                    check(h.f().getBoolean("crownUnlocked")&&h.f().getInt("armorAbility")==3&&h.f().getBoolean("armorTargeting")
                            &&h.f().getBoolean("armorActionAllowed")&&p.f().getInt("armorAbility")==0,"actual owned native Feint choice exposed");
                    float initial=h.f().getFloat("armorCharge");
                    long bad=h.client.submit(Kind.TARGET_ARMOR_ABILITY,old,0);await(()->h.rejected(bad)||h.ack(bad,false),a,b);
                    check(image(h.f(),seat)==null&&h.f().getFloat("armorCharge")==initial,"forged no landing or charge");
                    long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,dest,0);
                    await(()->h.event(actor,"TARGET_ARMOR_ABILITY",rev)!=null&&p.event(actor,"TARGET_ARMOR_ABILITY",rev)!=null,a,b);
                    JsonValue e=h.event(actor,"TARGET_ARMOR_ABILITY",rev),other=p.event(actor,"TARGET_ARMOR_ABILITY",rev);
                    check(e.getLong("actionId")==other.getLong("actionId")&&e.getLong("inputSequence")==seq&&other.getLong("inputSequence")==-1
                            &&e.getInt("from")==old&&e.getInt("to")==dest&&other.getInt("to")==dest,"real common jump receipt and owner-only input sequence");
                    JsonValue hf=actionFrame(h,e.getLong("actionId")),pf=actionFrame(p,e.getLong("actionId"));
                    JsonValue im=image(hf,seat),peerImage=image(pf,seat);
                    check(im!=null&&peerImage!=null&&im.getInt("id")==peerImage.getInt("id")&&im.getInt("cell")==old
                            &&"AfterImageSprite".equals(im.getString("spriteType"))&&im.getInt("hp")==1&&!im.getBoolean("hostile")
                            &&Math.abs(hf.getFloat("armorCharge")-initial+35f)<.001f,
                            "real owner-linked native residual image and exact armor debit in both committed frames");
                    int imageId=im.getInt("id");
                    await(()->stable(a,b),a,b);
                    check(image(h.f(),seat)!=null&&image(h.f(),seat).getInt("id")==imageId,"real transient image still active at peer decision");
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        Remote x=seat==0?back:p,y=seat==0?p:back;
                        await(()->stable(x,y),x,y);
                        check(image(back.f(),seat)!=null&&image(back.f(),seat).getInt("id")==imageId
                                &&image(p.f(),seat)!=null,"same pending native residual actor after reconnect");
                        CoopMissileNetworkSmoke.due(x,y,seat);
                        JsonValue owner=player(back.f(),seat),partner=player(p.f(),1-seat),target=CoopMissileNetworkSmoke.enemy(back,dest-2);
                        check(buff(owner,"CounterAbilityTacker")&&buff(owner,"Haste")&&!buff(partner,"CounterAbilityTacker")&&!buff(partner,"Haste")
                                &&buff(target,"Weakness")&&buff(target,"Vulnerable"),"real scheduled hostile hit, three owner effects");
                        int victim=dest+2,hp=CoopMissileNetworkSmoke.enemy(back,victim).getInt("hp");
                        float before=charge(back.f()),peerBefore=charge(p.f());
                        long r=back.f().getLong("revision"),s=back.client.submit(Kind.WEAPON_ABILITY,rapier(back).getInt("handle"),victim);
                        await(()->back.event(actor,"WEAPON_ABILITY",r)!=null&&p.event(actor,"WEAPON_ABILITY",r)!=null,x,y);
                        JsonValue hit=back.event(actor,"WEAPON_ABILITY",r);
                        check(hit.getLong("inputSequence")==s,"real owner weapon receipt");
                        JsonValue ownFrame=actionFrame(back,hit.getLong("actionId")),peerFrame=actionFrame(p,hit.getLong("actionId"));
                        check(Math.abs(charge(ownFrame)-before-.125f)<.001f&&Math.abs(charge(peerFrame)-peerBefore)<.001f
                                &&!buff(player(ownFrame,seat),"CounterAbilityTacker"),"exact native weapon cost and refund only owner");
                        if(champion)check(ChampionNetworkSmoke.charge(ownFrame,1)==ChampionNetworkSmoke.charge(ownFrame,2)
                                &&"Rapier".equals(ChampionNetworkSmoke.gear(ownFrame,2).getString("knownType")),
                                "real Feint refund shared by same owner's physical Champion pair");
                        await(()->stable(x,y),x,y);
                        check(CoopMissileNetworkSmoke.enemy(back,victim).getInt("hp")<hp,"actual physical rapier hit");
                        for(int i=0;image(back.f(),seat)!=null;i++){
                            check(i<12,"native residual lifetime bound");
                            await(()->stable(x,y),x,y);
                            Remote due=x.f().getInt("dueSlot")==0?x:y;
                            int who=player(due.f(),due.client.slot()).getInt("id");long since=due.f().getLong("revision");
                            due.client.submit(Kind.WAIT,-1,0);
                            await(()->due.event(who,"WAIT",since)!=null,x,y);
                            await(()->stable(x,y),x,y);
                        }
                        check(image(p.f(),seat)==null,"both views observe natural actor removal");
                    }
                }
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
            System.out.println("PASS real TCP Feint native crown, owner image reconnect, enemy effects and exact weapon refund/fade seat "+seat+" Champion secondary="+champion);
        }
    }

    /** Real authority TCP action, exact per-seat handles, zero-time exchange and native offhand cast. */
    public static final class ChampionNetworkSmoke {
        static JsonValue gear(JsonValue f,int slot){
            for(JsonValue row:f.get("inventory"))if(row.getInt("equippedSlot")==slot)return row;
            throw new AssertionError("missing equipped slot "+slot);
        }
        static float charge(JsonValue f,int slot){
            JsonValue row=gear(f,slot);return row.getInt("abilityCharges")+row.getFloat("abilityPartialCharge");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-champion-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.MasterySmoke.tenguSeed(),HeroClass.DUELIST,HeroClass.DUELIST)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ChampionSmoke.prepare(r,seat);
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"champion-native-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual D10 native Champion fixture ready "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote owner=seat==0?a:b,peer=seat==0?b:a;
                    CoopMissileNetworkSmoke.due(a,b,seat);
                    int actor=player(owner.f(),seat).getInt("id"),target=player(owner.f(),seat).getInt("cell")+1;
                    int primary=gear(owner.f(),1).getInt("handle"),off=gear(owner.f(),2).getInt("handle");
                    int peerPrimary=gear(peer.f(),1).getInt("handle");
                    check(gear(owner.f(),1).getBoolean("championSwapAllowed")&&gear(owner.f(),2).getBoolean("championSwapAllowed")
                            &&gear(owner.f(),1).getBoolean("abilityAllowed")&&gear(owner.f(),2).getBoolean("abilityAllowed")
                            &&charge(owner.f(),1)==charge(owner.f(),2),"owned two actual eligible physical slots share native meter");
                    long reject=owner.client.submit(Kind.CHAMPION_SWAP,peerPrimary,off);
                    await(()->owner.rejected(reject)||owner.ack(reject,false),a,b);
                    long seq=owner.client.submit(Kind.WEAPON_ABILITY,peerPrimary,target);
                    await(()->owner.rejected(seq)||owner.ack(seq,false),a,b);
                    float before=charge(owner.f(),1),peerBefore=charge(peer.f(),1);
                    float due=owner.f().getFloat("decisionTime"),peerDue=player(owner.f(),1-seat).getFloat("nextTime");
                    long rev=owner.f().getLong("revision"),swap=owner.client.submit(Kind.CHAMPION_SWAP,primary,off);
                    await(()->owner.event(actor,"CHAMPION_SWAP",rev)!=null&&peer.event(actor,"CHAMPION_SWAP",rev)!=null,a,b);
                    JsonValue event=owner.event(actor,"CHAMPION_SWAP",rev),mateEvent=peer.event(actor,"CHAMPION_SWAP",rev);
                    JsonValue frame=FeintNetworkSmoke.actionFrame(owner,event.getLong("actionId"));
                    check(event.getLong("inputSequence")==swap&&mateEvent.getLong("inputSequence")==-1
                            &&event.getInt("targetCell")==-1&&mateEvent.getInt("targetCell")==-1
                            &&"Sword".equals(gear(frame,1).getString("knownType"))&&"Rapier".equals(gear(frame,2).getString("knownType")),
                            "single private swap receipt, no leaked handles, actual physical slot change");
                    await(()->stable(a,b),a,b);
                    check(owner.f().getFloat("decisionTime")==due&&player(owner.f(),1-seat).getFloat("nextTime")==peerDue
                            &&charge(owner.f(),1)==before&&charge(peer.f(),1)==peerBefore,"zero-time native swap preserves both clocks and charge");
                    long stale=owner.client.submit(Kind.CHAMPION_SWAP,primary,off);
                    await(()->owner.rejected(stale)||owner.ack(stale,false),a,b);
                    // Swap back via the new exact handles, then cast physical Sword from secondary.
                    long secondRev=owner.f().getLong("revision");
                    owner.client.submit(Kind.CHAMPION_SWAP,gear(owner.f(),1).getInt("handle"),gear(owner.f(),2).getInt("handle"));
                    await(()->owner.event(actor,"CHAMPION_SWAP",secondRev)!=null&&peer.event(actor,"CHAMPION_SWAP",secondRev)!=null,a,b);
                    await(()->stable(a,b),a,b);
                    int hp=CoopMissileNetworkSmoke.enemy(owner,target).getInt("hp");
                    long strikeRev=owner.f().getLong("revision"),cast=owner.client.submit(Kind.WEAPON_ABILITY,gear(owner.f(),2).getInt("handle"),target);
                    await(()->owner.event(actor,"WEAPON_ABILITY",strikeRev)!=null&&peer.event(actor,"WEAPON_ABILITY",strikeRev)!=null,a,b);
                    JsonValue hit=owner.event(actor,"WEAPON_ABILITY",strikeRev);
                    check(hit.getLong("inputSequence")==cast&&hit.getInt("targetCell")==target,"actual secondary weapon cast receipt");
                    JsonValue ownFrame=FeintNetworkSmoke.actionFrame(owner,hit.getLong("actionId")),peerFrame=FeintNetworkSmoke.actionFrame(peer,hit.getLong("actionId"));
                    check(charge(ownFrame,1)==before-1&&charge(ownFrame,2)==before-1&&charge(peerFrame,1)==peerBefore
                            &&"Rapier".equals(gear(ownFrame,1).getString("knownType"))&&"Sword".equals(gear(ownFrame,2).getString("knownType")),
                            "actual offhand charge paid once to shared owner meter without swap");
                    await(()->stable(a,b),a,b);
                    int damaged=CoopMissileNetworkSmoke.enemy(owner,target).getInt("hp");
                    check(damaged<hp&&CoopMissileNetworkSmoke.enemy(peer,target).getInt("hp")==damaged,"real original secondary cleave damage both views");
                    owner.close();await(()->peer.f().getBoolean("paused"),peer);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        Remote x=seat==0?back:peer,y=seat==0?peer:back;await(()->stable(x,y),x,y);
                        check("Rapier".equals(gear(back.f(),1).getString("knownType"))&&"Sword".equals(gear(back.f(),2).getString("knownType"))
                                &&charge(back.f(),1)==charge(back.f(),2)&&CoopMissileNetworkSmoke.enemy(back,target).getInt("hp")==damaged
                                &&back.event(actor,"WEAPON_ABILITY",-1)==null,"reconnect physical slots, charge and no replay");
                    }
                }
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
            System.out.println("PASS real dual TCP Champion exact owner swap, zero-time, secondary native cast, shared charge and reconnect seat "+seat);
        }
    }

    /** Actual same TCP entry used by the private action tag: conscious freeze
     * accepts exact zero-time swap, involuntary stasis still rejects input. */
    public static final class ChampionFreezeNetworkSmoke {
        static JsonValue glass(Remote r){
            for(JsonValue row:r.f().get("inventory"))if("TimekeepersHourglass".equals(row.getString("knownType","")))return row;
            throw new AssertionError("physical owner Hourglass missing");
        }
        static boolean buff(Remote r,int seat,String name){return FeintNetworkSmoke.buff(player(r.f(),seat),name);}
        static float remaining(Remote r){return remaining(r.f());}
        static float remaining(JsonValue f){
            for(JsonValue row:f.get("selfBuffDetails"))if(row.getInt("icon")==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.TIME)
                return row.getFloat("turns");
            return -1;
        }
        static JsonValue commit(Remote a,Remote b,Remote owner,Kind kind,int first,int second)throws Exception{
            Remote peer=owner==a?b:a;int seat=owner.client.slot(),actor=player(owner.f(),seat).getInt("id");
            long rev=owner.f().getLong("revision"),seq=owner.client.submit(kind,first,second);
            await(()->owner.event(actor,kind.name(),rev)!=null&&peer.event(actor,kind.name(),rev)!=null,a,b);
            JsonValue own=owner.event(actor,kind.name(),rev),other=peer.event(actor,kind.name(),rev);
            check(own.getLong("inputSequence")==seq&&other.getLong("inputSequence")==-1
                    &&own.getLong("actionId")==other.getLong("actionId")&&own.getInt("targetCell")==-1&&other.getInt("targetCell")==-1,
                    "native same public receipt and private handle/sequence not leaked");
            JsonValue frame=FeintNetworkSmoke.actionFrame(owner,own.getLong("actionId"));
            await(()->stable(a,b),a,b);return frame;
        }
        static com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene.ChampionSwapPlan plan(Remote r){
            return com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene.ChampionSwapPlan.select(r.f(),r.client.slot());
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-champion-freeze-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.MasterySmoke.tenguSeed(),HeroClass.DUELIST,HeroClass.DUELIST)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ChampionSmoke.prepare(r,seat);
                        for(Mob m:r.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                        com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass g=
                                new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass();
                        g.upgrade(2);g.identify(false);g.fillBattleCharge();
                        check(g.collect(r.party.heroes()[seat].belongings.backpack),"native physical artifact fixture");
                        r.party.refreshVision();ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"champion-freeze-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native Champion fixture ready "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote owner=seat==0?a:b,peer=seat==0?b:a;
                    CoopMissileNetworkSmoke.due(a,b,seat);
                    commit(a,b,owner,Kind.EQUIP_ITEM,glass(owner).getInt("handle"),6);
                    CoopMissileNetworkSmoke.due(a,b,seat);
                    int initialSand=glass(owner).getInt("hourglassCharge");
                    commit(a,b,owner,Kind.HOURGLASS_FREEZE,glass(owner).getInt("handle"),0);
                    check(buff(owner,seat,"timeFreeze")&&buff(peer,seat,"timeFreeze")&&!buff(peer,1-seat,"timeFreeze")
                            &&glass(owner).getInt("hourglassCharge")==initialSand-1&&glass(owner).getBoolean("hourglassStopAllowed"),
                            "actual conscious owner freeze with exact native sand debit");
                    com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene.ChampionSwapPlan swap=plan(owner);
                    check(swap!=null&&swap.canSubmit(owner.f(),seat)&&swap.primary>0&&swap.secondary>0,"actual in-freeze one-touch tag available");
                    float time=owner.f().getFloat("decisionTime"),mateTime=player(owner.f(),1-seat).getFloat("nextTime"),remain=remaining(owner);
                    float charge=ChampionNetworkSmoke.charge(owner.f(),1);
                    int sand=glass(owner).getInt("hourglassCharge"),pair=plan(peer).primary;
                    long forged=owner.client.submit(Kind.CHAMPION_SWAP,pair,swap.secondary);
                    await(()->owner.rejected(forged)||owner.ack(forged,false),a,b);
                    JsonValue swapped=commit(a,b,owner,Kind.CHAMPION_SWAP,swap.primary,swap.secondary);
                    check("Sword".equals(ChampionNetworkSmoke.gear(swapped,1).getString("knownType"))&&"Rapier".equals(ChampionNetworkSmoke.gear(swapped,2).getString("knownType"))
                            &&owner.f().getFloat("decisionTime")==time&&player(owner.f(),1-seat).getFloat("nextTime")==mateTime
                            &&remaining(owner)==remain&&glass(owner).getInt("hourglassCharge")==sand
                            &&ChampionNetworkSmoke.charge(owner.f(),1)==charge&&ChampionNetworkSmoke.charge(owner.f(),2)==charge,
                            "native owner swap during freeze spends neither world/mate time, sand nor weapon charge");
                    check(!swap.matches(owner.f(),seat),"old action-tag displayed pair invalidated");
                    long stale=owner.client.submit(Kind.CHAMPION_SWAP,swap.primary,swap.secondary);
                    await(()->owner.rejected(stale)||owner.ack(stale,false),a,b);
                    commit(a,b,owner,Kind.HOURGLASS_STOP,glass(owner).getInt("handle"),0);
                    check(!buff(owner,seat,"timeFreeze")&&!glass(owner).getBoolean("hourglassStopAllowed"),"native conscious freeze exits");
                    CoopMissileNetworkSmoke.due(a,b,seat);
                    com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene.ChampionSwapPlan preStasis=plan(owner);
                    check(glass(owner).getBoolean("hourglassStasisAllowed")&&preStasis!=null,"eligible real stasis");
                    commit(a,b,owner,Kind.HOURGLASS_STASIS,glass(owner).getInt("handle"),0);
                    check(buff(owner,seat,"timeStasis")&&buff(peer,seat,"timeStasis")&&!buff(peer,1-seat,"timeStasis")
                            &&plan(owner)==null&&!preStasis.canSubmit(owner.f(),seat),"involuntary stasis has no actionable tag");
                    long blocked=owner.client.submit(Kind.CHAMPION_SWAP,preStasis.primary,preStasis.secondary);
                    check(blocked>=0,"real client attempted forged stasis action");
                    await(()->owner.ack(blocked,false)||owner.rejected(blocked),a,b);
                    CoopMissileNetworkSmoke.due(a,b,1-seat);
                    com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene.ChampionSwapPlan peerSwap=plan(peer);
                    check(peerSwap!=null&&peerSwap.primary>0&&peerSwap.secondary==0&&peerSwap.canSubmit(peer.f(),1-seat),"awake peer original one-slot swap available");
                    float stasisTime=remaining(owner),beforeWorld=owner.f().getFloat("time"),
                            peerClock=peer.f().getFloat("decisionTime"),ownerClock=player(peer.f(),seat).getFloat("nextTime");
                    float stasisExpiry=beforeWorld+stasisTime;
                    int stasisSand=glass(owner).getInt("hourglassCharge");
                    JsonValue peerCommit=commit(a,b,peer,Kind.CHAMPION_SWAP,peerSwap.primary,0);
                    JsonValue frozenCommit=FeintNetworkSmoke.actionFrame(owner,peerCommit.get("event").getLong("actionId"));
                    com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene.ChampionSwapPlan peerBack=plan(peer);
                    // A wire decision may be in the future relative to the
                    // last committed world frame. Entering that scheduled
                    // opportunity advances the world to peerClock before the
                    // zero-time swap; do not confuse this pre-existing gap
                    // with a swap consuming time. Stasis expiration is absolute.
                    check(peerBack!=null&&peerBack.primary==0&&peerBack.secondary>0&&peerBack.canSubmit(peer.f(),1-seat)
                            &&glass(owner).getInt("hourglassCharge")==stasisSand
                            &&Math.abs(peerCommit.getFloat("time")-peerClock)<.001f
                            &&Math.abs(peerCommit.getFloat("decisionTime")-peerClock)<.001f
                            &&Math.abs(peer.f().getFloat("decisionTime")-peerClock)<.001f
                            &&Math.abs(frozenCommit.getFloat("time")+remaining(frozenCommit)-stasisExpiry)<.001f
                            &&Math.abs(owner.f().getFloat("time")+remaining(owner)-stasisExpiry)<.001f
                            &&Math.abs(player(frozenCommit,seat).getFloat("nextTime")-Math.max(ownerClock,peerClock))<.001f,
                            "awake peer swap preserves exact decision clock and absolute stasis expiration:"
                            +" beforeWorld="+beforeWorld+" peerDecision="+peerClock+" committedWorld="+peerCommit.getFloat("time")
                            +" absoluteExpiry="+stasisExpiry+"/"+(frozenCommit.getFloat("time")+remaining(frozenCommit))
                            +" duration="+stasisTime+"/"+remaining(owner)+" sand="+stasisSand+"/"+glass(owner).getInt("hourglassCharge")
                            +" revision="+peerCommit.getLong("revision")+"/"+peer.f().getLong("revision")
                            +" committedAwakeClock="+peerCommit.getFloat("decisionTime")+" committedFrozenClock="+player(frozenCommit,seat).getFloat("nextTime"));
                    JsonValue reverse=commit(a,b,peer,Kind.CHAMPION_SWAP,0,peerBack.secondary);
                    check(plan(peer)!=null&&plan(peer).primary>0&&plan(peer).secondary==0&&buff(owner,seat,"timeStasis")
                            &&Math.abs(reverse.getFloat("time")-peerClock)<.001f
                            &&Math.abs(reverse.getFloat("decisionTime")-peerClock)<.001f
                            &&Math.abs(owner.f().getFloat("time")+remaining(owner)-stasisExpiry)<.001f,
                            "one-slot exact reverse and frozen native expiry unchanged");
                    System.out.println("PASS zero-time swap consumed no part of stasis absolute expiry; pre-existing scheduler gap="+(peerClock-beforeWorld)+" seat "+seat);
                }
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
            System.out.println("PASS real dual TCP Champion native action-tag conscious-freeze swap, stasis rejection and awake peer empty-primary reversal seat "+seat);
        }
    }
    /** Real wire, both seats and an ordinary Warrior still attacking/moving
     * through the shared native Challenge clock. */
    public static final class ChallengeNetworkSmoke {
        static boolean buff(JsonValue e,String name){return FeintNetworkSmoke.buff(e,name);}
        static JsonValue enemy(JsonValue f,int cell){
            for(JsonValue e:f.get("entities"))if(e.getInt("slot",-1)<0&&e.getInt("cell")==cell)return e;
            throw new AssertionError("missing visible real enemy "+cell);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-challenge-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,
                            seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ChallengeSmoke.prepare(r,seat);
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ChallengeSmoke.geometry(r,seat,false);
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"challenge-native-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native Challenge fixture ready "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    CoopMissileNetworkSmoke.due(a,b,seat);
                    JsonValue own=player(h.f(),seat),peer=player(p.f(),1-seat);
                    int actor=own.getInt("id"),old=own.getInt("cell"),dest=old+3,target=dest+1,peerCell=peer.getInt("cell"),spectator=peerCell+1;
                    check(h.f().getBoolean("crownUnlocked")&&h.f().getInt("armorAbility")==1&&h.f().getBoolean("armorTargeting")
                            &&h.f().getBoolean("armorActionAllowed")&&p.f().getInt("armorAbility")==0,"real personal Challenge option");
                    float initial=h.f().getFloat("armorCharge"),ownerTime=own.getFloat("nextTime"),peerTime=peer.getFloat("nextTime"),
                            rivalTime=enemy(h.f(),target).getFloat("nextTime"),freezeTime=enemy(p.f(),spectator).getFloat("nextTime");
                    long bad=h.client.submit(Kind.TARGET_ARMOR_ABILITY,peerCell,0);await(()->h.rejected(bad)||h.ack(bad,false),a,b);
                    check(h.f().getFloat("armorCharge")==initial&&!buff(player(h.f(),seat),"DuelParticipant"),"forged ally target no action");
                    long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
                    await(()->h.event(actor,"TARGET_ARMOR_ABILITY",rev)!=null&&p.event(actor,"TARGET_ARMOR_ABILITY",rev)!=null,a,b);
                    JsonValue e=h.event(actor,"TARGET_ARMOR_ABILITY",rev),other=p.event(actor,"TARGET_ARMOR_ABILITY",rev);
                    long id=e.getLong("actionId");
                    check(id==other.getLong("actionId")&&e.getLong("inputSequence")==seq&&other.getLong("inputSequence")==-1
                            &&e.getInt("from")==old&&e.getInt("to")==dest,"same zero-time native blink receipt");
                    JsonValue hf=FeintNetworkSmoke.actionFrame(h,id),pf=FeintNetworkSmoke.actionFrame(p,id);
                    for(JsonValue f:new JsonValue[]{hf,pf}){
                        check(buff(player(f,seat),"DuelParticipant")&&buff(enemy(f,target),"DuelParticipant")&&!buff(player(f,1-seat),"DuelParticipant")
                                &&!buff(player(f,1-seat),"SpectatorFreeze")&&buff(enemy(f,spectator),"SpectatorFreeze"),
                                "same actual paired native buff and frozen spectator, no hostile freeze on teammate");
                        check(Math.abs(player(f,seat).getFloat("nextTime")-ownerTime)<.001f
                                &&Math.abs(player(f,1-seat).getFloat("nextTime")-peerTime)<.001f
                                &&Math.abs(enemy(f,target).getFloat("nextTime")-rivalTime)<.001f
                                &&Math.abs(enemy(f,spectator).getFloat("nextTime")-freezeTime-10f)<.001f,
                                "same actual native clocks, only spectator debt changed");
                    }
                    check(Math.abs(hf.getFloat("armorCharge")-initial+35f)<.001f&&!hf.getBoolean("armorActionAllowed"),"single exact owner charge and overlap prevention");
                    await(()->stable(a,b),a,b);
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        Remote x=seat==0?back:p,y=seat==0?p:back;
                        await(()->stable(x,y),x,y);
                        check(buff(player(back.f(),seat),"DuelParticipant")&&buff(enemy(p.f(),spectator),"SpectatorFreeze"),
                                "same active native challenge across reconnect");
                        CoopMissileNetworkSmoke.due(x,y,1-seat);
                        JsonValue victim=enemy(p.f(),target);int hp=victim.getInt("hp"),peerId=player(p.f(),1-seat).getInt("id");
                        long start=p.f().getLong("revision");
                        p.client.submit(Kind.ATTACK,victim.getInt("id"),0);
                        await(()->p.event(peerId,"ATTACK",start)!=null&&back.event(peerId,"ATTACK",start)!=null,x,y);
                        long attackId=p.event(peerId,"ATTACK",start).getLong("actionId");
                        JsonValue hit=FeintNetworkSmoke.actionFrame(p,attackId),visible=FeintNetworkSmoke.actionFrame(back,attackId);
                        check(enemy(hit,target).getInt("hp")<hp&&enemy(visible,target).getInt("hp")==enemy(hit,target).getInt("hp")
                                &&!buff(player(hit,1-seat),"DuelParticipant"),"ordinary Warrior actual physical attack remains legal and synchronized");
                        for(int i=0;i<80;i++){
                            await(()->stable(x,y),x,y);
                            if(!buff(player(back.f(),seat),"DuelParticipant"))break;
                            Remote due=x.f().getInt("dueSlot")==0?x:y;
                            int who=player(due.f(),due.client.slot()).getInt("id");long since=due.f().getLong("revision");
                            due.client.submit(Kind.WAIT,-1,0);
                            await(()->due.event(who,"WAIT",since)!=null,x,y);
                        }
                        await(()->stable(x,y),x,y);
                        check(!buff(player(back.f(),seat),"DuelParticipant")&&!buff(enemy(p.f(),spectator),"SpectatorFreeze")
                                &&buff(player(back.f(),seat),"EliminationMatchTracker")&&!buff(player(p.f(),1-seat),"EliminationMatchTracker"),
                                "both clients see real ten-turn native expiry and owner-only elimination tracker");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"authority stopped "+failure.get());
            System.out.println("PASS real TCP Challenge owner/ordinary Warrior clocks, physical attack, reconnect, expiry seat "+seat);
        }
    }
    /** Diagnostic native armor/setup, no production choice entry. Real TCP
     * commits the original cone and exact owner-only pre-attack effects. */
    public static final class ElementalStrikeNetworkSmoke {
        static JsonValue enemy(JsonValue f,int cell){
            for(JsonValue e:f.get("entities"))if(e.getInt("slot",-1)<0&&e.getInt("cell")==cell)return e;
            throw new AssertionError("missing visible actual cone actor "+cell);
        }
        static boolean hits(String kind){return "none".equals(kind)||"Projecting".equals(kind);}
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[1];
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,
                            seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalStrikeSmoke.prepare(r,seat,kind);
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalStrikeSmoke.geometry(r,seat,kind,false);
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"elemental-strike-native-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native diagnostic fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    CoopMissileNetworkSmoke.due(a,b,seat);
                    JsonValue own=player(h.f(),seat),peer=player(p.f(),1-seat);
                    int actor=own.getInt("id"),old=own.getInt("cell"),dest=old+1,first=hits(kind)?dest:dest+1,second=dest+2;
                    float initial=h.f().getFloat("armorCharge"),ownerTime=own.getFloat("nextTime"),peerTime=peer.getFloat("nextTime");
                    check(h.f().getInt("armorAbility")==2&&h.f().getBoolean("armorTargeting")&&h.f().getBoolean("armorActionAllowed")
                            &&p.f().getInt("armorAbility")==0,"native diagnostic state only owner");
                    long invalid=h.client.submit(Kind.TARGET_ARMOR_ABILITY,old,0);await(()->h.rejected(invalid)||h.ack(invalid,false),a,b);
                    check(h.f().getFloat("armorCharge")==initial,"forged self aim no charge");
                    long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,dest,0);
                    await(()->h.event(actor,"TARGET_ARMOR_ABILITY",rev)!=null&&p.event(actor,"TARGET_ARMOR_ABILITY",rev)!=null,a,b);
                    JsonValue e=h.event(actor,"TARGET_ARMOR_ABILITY",rev),other=p.event(actor,"TARGET_ARMOR_ABILITY",rev);
                    long id=e.getLong("actionId");
                    check(id==other.getLong("actionId")&&e.getLong("inputSequence")==seq&&other.getLong("inputSequence")==-1
                            &&e.getInt("from")==old&&e.getInt("to")==old,"same native stationary melee/cone action receipt");
                    JsonValue hf=FeintNetworkSmoke.actionFrame(h,id),pf=FeintNetworkSmoke.actionFrame(p,id);
                    check(Math.abs(hf.getFloat("armorCharge")-initial+25f)<.001f,"exact original owner-only armor debit");
                    for(JsonValue f:new JsonValue[]{hf,pf}){
                        JsonValue caster=player(f,seat),partner=player(f,1-seat);
                        check(caster.getFloat("nextTime")>ownerTime&&Math.abs(partner.getFloat("nextTime")-peerTime)<.001f
                                &&partner.getInt("hp")==100,"native owner attack delay, peer unmodified default FF");
                        int hp1=enemy(f,first).getInt("hp"),hp2=enemy(f,second).getInt("hp");
                        check(hits(kind)?hp1<500&&hp2<500:hp1==500&&hp2==500,
                                "actual original damaging or non-damaging cone branch in both network frames");
                        if("Blocking".equals(kind))check(caster.getInt("shield")==23&&partner.getInt("shield")==0
                                &&FeintNetworkSmoke.buff(caster,"DirectedPowerTracker"),"original personal barrier and directed tracker");
                        if("Vampiric".equals(kind))check(caster.getInt("hp")==70&&FeintNetworkSmoke.buff(caster,"DirectedPowerTracker"),
                                "original personal heal and directed tracker");
                    }
                    check(enemy(hf,first).getInt("hp")==enemy(pf,first).getInt("hp")&&enemy(hf,second).getInt("hp")==enemy(pf,second).getInt("hp"),
                            "same physical cone damage both recipients");
                    await(()->stable(a,b),a,b);
                    int after1=enemy(p.f(),first).getInt("hp"),after2=enemy(p.f(),second).getInt("hp");
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        Remote x=seat==0?back:p,y=seat==0?p:back;
                        await(()->stable(x,y),x,y);
                        check(back.f().getInt("armorAbility")==2&&enemy(back.f(),first).getInt("hp")==after1
                                &&enemy(back.f(),second).getInt("hp")==after2&&player(back.f(),seat).getInt("id")==actor,
                                "native diagnostic owner and both actual targets across reconnect");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"authority stopped "+failure.get());
            System.out.println("PASS real TCP native ElementalStrike diagnostic "+kind+" seat "+seat+" original cone, personal timing, reconnect");
        }
    }

    public static final class ElementalFlameNetworkSmoke {
        static int bit(String kind){return "Blazing".equals(kind)?2:"Chilling".equals(kind)?16:1048576;}
        static boolean harmful(JsonValue actor,String kind){
            if("Blazing".equals(kind))return FeintNetworkSmoke.buff(actor,"Burning");
            if("Shocking".equals(kind))return FeintNetworkSmoke.buff(actor,"Paralysis");
            return FeintNetworkSmoke.buff(actor,"Chill")||FeintNetworkSmoke.buff(actor,"Frost");
        }
        static boolean hazard(JsonValue frame,int cell,String kind){
            JsonValue cells=frame.get("hazards");
            for(int i=0;i<cells.size;i+=2)if(cells.getInt(i)==cell&&(cells.getInt(i+1)&bit(kind))!=0)return true;
            return false;
        }
        static void waitTurn(Remote a,Remote b)throws Exception{
            await(()->stable(a,b),a,b);
            int slot=a.f().getInt("dueSlot");Remote d=slot==0?a:b;
            int id=player(d.f(),slot).getInt("id");long rev=d.f().getLong("revision");
            d.client.submit(Kind.WAIT,-1,0);await(()->d.event(id,"WAIT",rev)!=null,a,b);await(()->stable(a,b),a,b);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[1];
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-flames-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,
                            seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalFlameSmoke.fixture(run,seat,kind,false);
                        ready.countDown();server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"elemental-flames-native-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native flame fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    CoopMissileNetworkSmoke.due(a,b,seat);
                    int owner=player(h.f(),seat).getInt("id"),old=player(h.f(),seat).getInt("cell"),dst=old+1,cell=dst+1;
                    float charge=h.f().getFloat("armorCharge"),peerTime=player(p.f(),1-seat).getFloat("nextTime");
                    long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,dst,0);
                    await(()->h.event(owner,"TARGET_ARMOR_ABILITY",rev)!=null&&p.event(owner,"TARGET_ARMOR_ABILITY",rev)!=null,a,b);
                    JsonValue event=h.event(owner,"TARGET_ARMOR_ABILITY",rev),peerEvent=p.event(owner,"TARGET_ARMOR_ABILITY",rev);
                    long action=event.getLong("actionId");
                    check(action==peerEvent.getLong("actionId")&&event.getLong("inputSequence")==seq&&peerEvent.getLong("inputSequence")==-1,
                            "shared physical elemental cast and private sequence");
                    JsonValue hf=FeintNetworkSmoke.actionFrame(h,action),pf=FeintNetworkSmoke.actionFrame(p,action);
                    check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.001f,"actual owner armor consumed once");
                    for(JsonValue f:new JsonValue[]{hf,pf})check(hazard(f,cell,kind)
                            &&Math.abs(player(f,1-seat).getFloat("nextTime")-peerTime)<.001f
                            &&!harmful(player(f,1-seat),kind),"actual native cloud and unspent peer in both exact action frames");
                    await(()->stable(a,b),a,b);
                    for(int i=0;!harmful(ElementalStrikeNetworkSmoke.enemy(h.f(),cell),kind);i++){
                        check(i<12,"native blob pulse before second cast");waitTurn(a,b);
                    }
                    await(()->stable(a,b),a,b);
                    JsonValue preH=h.f(),preP=p.f();
                    check(preH.getLong("revision")==preP.getLong("revision")&&harmful(ElementalStrikeNetworkSmoke.enemy(preH,cell),kind)
                            &&harmful(ElementalStrikeNetworkSmoke.enemy(preP,cell),kind)
                            &&!harmful(player(preH,1-seat),kind)&&!harmful(player(preP,1-seat),kind),
                            "same committed enemy native status and default peer safe revision "+preH.getLong("revision")+"/"+preP.getLong("revision")
                                    +" enemy "+ElementalStrikeNetworkSmoke.enemy(preH,cell).get("buffs")+"/"+ElementalStrikeNetworkSmoke.enemy(preP,cell).get("buffs")
                                    +" peer "+player(preH,1-seat).get("buffs")+"/"+player(preP,1-seat).get("buffs"));
                    long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                    check(!h.f().getBoolean("friendlyFire"),"single vote insufficient");
                    long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                    await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                    await(()->stable(a,b),a,b);
                    for(int i=0;!harmful(player(h.f(),1-seat),kind);i++){
                        check(i<12,"native authorised peer pulse");waitTurn(a,b);
                    }
                    await(()->stable(a,b),a,b);
                    check(harmful(player(h.f(),1-seat),kind)&&harmful(player(p.f(),1-seat),kind)&&hazard(h.f(),cell,kind)&&hazard(p.f(),cell,kind),
                            "both clients receive native subsequent friendly-fire status and hazard");
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        Remote x=seat==0?back:p,y=seat==0?p:back;await(()->stable(x,y),x,y);
                        check(hazard(back.f(),cell,kind)&&player(back.f(),seat).getInt("id")==owner&&back.f().getInt("armorAbility")==2,
                                "remaining original hazard and owner native armor on reconnect");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"authority stopped "+failure.get());
            System.out.println("PASS two live TCP clients native "+kind+" cloud, consent, deferred status, reconnect seat "+seat);
        }
    }

    public static final class ElementalIceNetworkSmoke {
        static int qty(Remote r,int image){
            int sum=0;
            for(JsonValue item:r.f().get("inventory"))if(item.getInt("image")==image)sum+=item.getInt("quantity");
            return sum;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            java.util.concurrent.atomic.AtomicInteger bottleImage=new java.util.concurrent.atomic.AtomicInteger(-1);
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-ice-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,
                            seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalIceSmoke.fixture(run,seat,"frost");
                        for(com.shatteredpixel.shatteredpixeldungeon.items.Item item:run.party.heroes()[seat].belongings.backpack.items)
                            if(item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost.class)bottleImage.set(item.image());
                        ready.countDown();server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"elemental-ice-native-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null&&bottleImage.get()>=0,"native physical frost fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;int image=bottleImage.get();
                    CoopMissileNetworkSmoke.due(a,b,seat);
                    check(qty(h,image)==2&&qty(p,image)==2,"each TCP client has private physical stack of two");
                    int actor=player(h.f(),seat).getInt("id"),target=player(h.f(),seat).getInt("cell")+1;
                    long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
                    await(()->h.event(actor,"TARGET_ARMOR_ABILITY",rev)!=null&&p.event(actor,"TARGET_ARMOR_ABILITY",rev)!=null,a,b);
                    long action=h.event(actor,"TARGET_ARMOR_ABILITY",rev).getLong("actionId");
                    check(action==p.event(actor,"TARGET_ARMOR_ABILITY",rev).getLong("actionId")&&h.event(actor,"TARGET_ARMOR_ABILITY",rev).getLong("inputSequence")==seq
                            &&p.event(actor,"TARGET_ARMOR_ABILITY",rev).getLong("inputSequence")==-1,"actual shared cast, owner-only sequence");
                    await(()->stable(a,b),a,b);
                    for(int i=0;!ElementalFlameNetworkSmoke.harmful(ElementalStrikeNetworkSmoke.enemy(h.f(),target+1),"Chilling");i++){
                        check(i<12,"ordinary native cold pulse");ElementalFlameNetworkSmoke.waitTurn(a,b);
                    }
                    await(()->stable(a,b),a,b);
                    check(qty(h,image)==2&&qty(p,image)==2&&!ElementalFlameNetworkSmoke.harmful(player(p.f(),1-seat),"Chilling"),
                            "both physical stacks unchanged with default teammate protection");
                    long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                    check(!h.f().getBoolean("friendlyFire"),"one vote insufficient");
                    long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                    await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                    await(()->stable(a,b),a,b);
                    for(int i=0;!FeintNetworkSmoke.buff(player(p.f(),1-seat),"Frost");i++){
                        check(i<20,"actual accumulated consented frost");ElementalFlameNetworkSmoke.waitTurn(a,b);
                    }
                    await(()->stable(a,b),a,b);
                    check(FeintNetworkSmoke.buff(player(h.f(),1-seat),"Frost")&&FeintNetworkSmoke.buff(player(p.f(),1-seat),"Frost")
                            &&qty(h,image)==2&&qty(p,image)==1,"same actual victim Frost and exact private one-bottle debit; caster stack untouched");
                    for(int i=0;i<2;i++)ElementalFlameNetworkSmoke.waitTurn(a,b);
                    check(qty(p,image)==1&&qty(h,image)==2,"native frost extension does not destroy another bottle");
                    p.close();await(()->h.f().getBoolean("paused"),h);
                    try(Remote back=new Remote(server.port(),1-seat,seat==0?t1:t0)){
                        Remote x=seat==0?h:back,y=seat==0?back:h;await(()->stable(x,y),x,y);
                        check(qty(back,image)==1&&qty(h,image)==2,"same private physical quantities reconnect");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"authority stopped "+failure.get());
            System.out.println("PASS real TCP ice shatter exact physical inventory, original Frost, bilateral consent, reconnect seat "+seat);
        }
    }

    public static final class ElementalDotNetworkSmoke {
        static String name(String kind){return "Venomous".equals(kind)?"Poison":"Vorpal".equals(kind)?"Bleeding":"Corrosion";}
        static long cast(Remote a,Remote b,int seat,int target)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;
            CoopMissileNetworkSmoke.due(a,b,seat);
            int actor=player(h.f(),seat).getInt("id"),old=player(h.f(),seat).getInt("cell");
            long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
            await(()->h.event(actor,"TARGET_ARMOR_ABILITY",rev)!=null&&p.event(actor,"TARGET_ARMOR_ABILITY",rev)!=null,a,b);
            JsonValue e=h.event(actor,"TARGET_ARMOR_ABILITY",rev),other=p.event(actor,"TARGET_ARMOR_ABILITY",rev);
            check(e.getLong("actionId")==other.getLong("actionId")&&e.getLong("inputSequence")==seq&&other.getLong("inputSequence")==-1
                    &&e.getInt("from")==old&&e.getInt("to")==old,"actual shared native armor cast");
            return e.getLong("actionId");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[1],status=name(kind);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-dot-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,
                            seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalDotSmoke.fixture(run,seat,kind,false);
                        ready.countDown();server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"elemental-dot-native-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native status fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    CoopMissileNetworkSmoke.due(a,b,seat);
                    int target=player(h.f(),seat).getInt("cell")+1,center=target+1;
                    float charge=h.f().getFloat("armorCharge"),peerTime=player(p.f(),1-seat).getFloat("nextTime");
                    long id=cast(a,b,seat,target);
                    JsonValue hf=FeintNetworkSmoke.actionFrame(h,id),pf=FeintNetworkSmoke.actionFrame(p,id);
                    check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.001f,"first native charge exact");
                    for(JsonValue f:new JsonValue[]{hf,pf})check(FeintNetworkSmoke.buff(ElementalStrikeNetworkSmoke.enemy(f,center),status)
                            &&FeintNetworkSmoke.buff(ElementalStrikeNetworkSmoke.enemy(f,center+1),status)
                            &&!FeintNetworkSmoke.buff(player(f,1-seat),status)&&Math.abs(player(f,1-seat).getFloat("nextTime")-peerTime)<.001f,
                            "both exact native status cells and default teammate safety");
                    await(()->stable(a,b),a,b);
                    long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                    check(!h.f().getBoolean("friendlyFire"),"one vote insufficient");
                    long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                    await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                    CoopMissileNetworkSmoke.due(a,b,seat);
                    float nextCharge=h.f().getFloat("armorCharge");
                    id=cast(a,b,seat,target);
                    hf=FeintNetworkSmoke.actionFrame(h,id);pf=FeintNetworkSmoke.actionFrame(p,id);
                    check(Math.abs(hf.getFloat("armorCharge")-nextCharge+25f)<.001f
                            &&FeintNetworkSmoke.buff(player(hf,1-seat),status)&&FeintNetworkSmoke.buff(player(pf,1-seat),status),
                            "both actual consented status frames and second exact native debit");
                    long off=p.client.submit(Kind.FRIENDLY_FIRE_OFF,-1,0);
                    await(()->p.ack(off,true)&&!p.f().getBoolean("friendlyFire")&&!h.f().getBoolean("friendlyFire"),a,b);
                    await(()->stable(a,b),a,b);
                    int hp=player(p.f(),1-seat).getInt("hp");
                    long dealt=player(h.f(),seat).get("runCombat").getLong("dealt");
                    long other=player(p.f(),1-seat).get("runCombat").getLong("dealt");
                    for(int i=0;player(h.f(),seat).get("runCombat").getLong("dealt")<=dealt;i++){
                        check(i<20,"actual enemy deferred damage observable");ElementalFlameNetworkSmoke.waitTurn(a,b);
                    }
                    check(player(p.f(),1-seat).getInt("hp")==hp&&player(h.f(),1-seat).getInt("hp")==hp
                            &&player(p.f(),1-seat).get("runCombat").getLong("dealt")==other,"revocation safe and actual enemy damage only credited to caster");
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        Remote x=seat==0?back:p,y=seat==0?p:back;await(()->stable(x,y),x,y);
                        check(back.f().getInt("armorAbility")==2&&player(back.f(),seat).get("runCombat").getLong("dealt")>dealt
                                &&player(back.f(),1-seat).getInt("hp")==hp,"same native deferred attribution and peer state after reconnect");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"authority stopped "+failure.get());
            System.out.println("PASS actual TCP ElementalStrike "+kind+" secondary status, consent/deferred attribution/reconnect seat "+seat);
        }
    }

    public static final class ElementalPhysicalNetworkSmoke {
        static void detail(JsonValue own,JsonValue teammate,String stage){
            Class<?> type=com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal.class;
            String text=com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(type,stage);
            boolean identified=false,unknown=false;
            for(JsonValue row:own.get("inventory")){
                if("Rapier".equals(row.getString("knownType",""))&&row.getInt("equippedSlot")==1){
                    check(row.getString("stoneEnchantDetails").contains(text),"actual own native condition text");
                    identified=true;
                }else if(row.getInt("image")==com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.RAPIER
                        &&row.getString("knownType","").isEmpty()){
                    check(row.getString("stoneEnchantDetails").isEmpty(),"unknown physical blade cannot leak condition");
                    unknown=true;
                }
            }
            check(identified&&unknown,"actual own two distinct native crystal weapons in socket inventory");
            for(JsonValue row:teammate.get("inventory"))
                check(!row.getString("stoneEnchantDetails").contains(text),"other socket never receives private crystal condition");
        }
        static int enemyHP(JsonValue f,int cell){return ElementalStrikeNetworkSmoke.enemy(f,cell).getInt("hp");}
        static void hit(Remote a,Remote b,int seat,int target,boolean kinetic,boolean primary,boolean depleted,boolean friendly,String stageAfter)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;
            CoopMissileNetworkSmoke.due(a,b,seat);
            int center=target+1,first=enemyHP(h.f(),center),second=enemyHP(h.f(),center+1);
            int main=primary?enemyHP(h.f(),target):0,peerHP=player(p.f(),1-seat).getInt("hp");
            float charge=h.f().getFloat("armorCharge"),before=player(h.f(),seat).getFloat("nextTime"),
                    peer=player(p.f(),1-seat).getFloat("nextTime");
            long dealt=player(h.f(),seat).get("runCombat").getLong("dealt");
            long other=player(p.f(),1-seat).get("runCombat").getLong("dealt");
            if(kinetic)check(FeintNetworkSmoke.buff(player(h.f(),seat),"ConservedDamage"),"actual native conserved state before TCP crown cast");
            else detail(h.f(),p.f(),depleted?"desc_exhausted":"desc_flawed");
            long id=ElementalDotNetworkSmoke.cast(a,b,seat,target);
            JsonValue hf=FeintNetworkSmoke.actionFrame(h,id),pf=FeintNetworkSmoke.actionFrame(p,id);
            check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.001f,"exact native physical strike armor charge");
            if(!kinetic)detail(hf,pf,stageAfter);
            int loss=first-enemyHP(hf,center);
            for(JsonValue f:new JsonValue[]{hf,pf}){
                float used=player(f,seat).getFloat("nextTime")-before;
                check(used>0&&used<1&&Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.001f,
                        "native actual Furor fractional cost, teammate clock unchanged");
                check(first-enemyHP(f,center)==loss&&second-enemyHP(f,center+1)>=0,
                        "same real enemy HP on both sockets");
                if(kinetic)check(loss>0&&second-enemyHP(f,center+1)==loss
                        &&!FeintNetworkSmoke.buff(player(f,seat),"ConservedDamage"),"native saved overkill spill consumed on actual authority");
                else if(depleted)check(loss==0&&enemyHP(f,center+1)==second,"original exhausted crystal excludes damage before repair");
                else check(loss>=19&&loss<=38&&second-enemyHP(f,center+1)>=19&&second-enemyHP(f,center+1)<=38,
                        "native crystal secondary magical bounds");
                if(primary)check(enemyHP(f,target)<main,"actual primary native physical attack");
                if(friendly)check(peerHP-player(f,1-seat).getInt("hp")>0,"bilateral consent true primary effect on peer");
                else check(player(f,1-seat).getInt("hp")==peerHP,"default friendly effect off");
                check(player(f,1-seat).get("runCombat").getLong("dealt")==other,"no false other-seat damage");
                if(!depleted)check(player(f,seat).get("runCombat").getLong("dealt")>dealt,"actual source attribution");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[1];
            boolean kinetic=kind.startsWith("Kinetic"),primary=kind.endsWith("Primary"),depleted="CrystalExhausted".equals(kind);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-physical-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,
                            seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalPhysicalSmoke.fixture(run,seat,kind);
                        ready.countDown();server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"elemental-physical-native-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native physical strike fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    CoopMissileNetworkSmoke.due(a,b,seat);
                    int old=player(h.f(),seat).getInt("cell"),target=old+1;
                    hit(a,b,seat,target,kinetic,primary,depleted,false,"desc_flawed");
                    if(!primary){
                        if(kinetic){
                            CoopMissileNetworkSmoke.due(a,b,seat);
                            int spawn=old-h.f().getInt("width"),victim=ElementalStrikeNetworkSmoke.enemy(h.f(),spawn).getInt("id");
                            int actor=player(h.f(),seat).getInt("id");long rev=h.f().getLong("revision");
                            long seq=h.client.submit(Kind.ATTACK,victim,0);
                            await(()->h.event(actor,"ATTACK",rev)!=null&&p.event(actor,"ATTACK",rev)!=null,a,b);
                            JsonValue e=h.event(actor,"ATTACK",rev);
                            check(e.getLong("inputSequence")==seq&&FeintNetworkSmoke.buff(player(FeintNetworkSmoke.actionFrame(h,e.getLong("actionId")),seat),"ConservedDamage"),
                                    "actual second TCP normal overkill creates original actor buff");
                        }
                        await(()->stable(a,b),a,b);
                        long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"one player cannot enable consent");
                        long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                        hit(a,b,seat,target,kinetic,false,false,true,depleted?"desc_flawed":"desc_fine");
                        long off=p.client.submit(Kind.FRIENDLY_FIRE_OFF,-1,0);
                        await(()->p.ack(off,true)&&!p.f().getBoolean("friendlyFire")&&!h.f().getBoolean("friendlyFire"),a,b);
                    }
                    await(()->stable(a,b),a,b);
                    int hp=player(p.f(),1-seat).getInt("hp"),first=enemyHP(h.f(),target+1);
                    long dealt=player(h.f(),seat).get("runCombat").getLong("dealt");
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        Remote x=seat==0?back:p,y=seat==0?p:back;await(()->stable(x,y),x,y);
                        check(back.f().getInt("armorAbility")==2&&player(back.f(),seat).get("runCombat").getLong("dealt")==dealt
                                &&player(back.f(),1-seat).getInt("hp")==hp&&enemyHP(back.f(),target+1)==first,
                                "same exact native physical result after reconnect");
                        if(!kinetic)detail(back.f(),p.f(),!primary&&!depleted?"desc_fine":"desc_flawed");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"authority stopped "+failure.get());
            System.out.println("PASS real TCP ElementalStrike "+kind+" original overkill/crystal, fractional action, peer consent and reconnect seat "+seat);
        }
    }


    public static final class ElementalBloomNetworkSmoke {
        static int changed(JsonValue previous,JsonValue current,int type){
            JsonValue before=previous.get("terrain"),after=current.get("terrain");int count=0;
            check(before.size==after.size,"same real floor map");
            for(int i=0;i<before.size;i++)if(before.getInt(i)!=type&&after.getInt(i)==type)count++;
            return count;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[1];
            boolean cap="cap".equals(kind),primary="primary".equals(kind)||"locked".equals(kind),locked="locked".equals(kind);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-bloom-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,
                            seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalBloomSmoke.fixture(run,seat,kind);
                        ready.countDown();server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"elemental-bloom-native-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native growing fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    CoopMissileNetworkSmoke.due(a,b,seat);
                    int target=player(h.f(),seat).getInt("cell")+1;
                    float charge=h.f().getFloat("armorCharge"),peerTime=player(p.f(),1-seat).getFloat("nextTime");
                    JsonValue oldH=h.f(),oldP=p.f();
                    long id=ElementalDotNetworkSmoke.cast(a,b,seat,target);
                    JsonValue hf=FeintNetworkSmoke.actionFrame(h,id),pf=FeintNetworkSmoke.actionFrame(p,id);
                    check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.001f,"exact native grass action debit");
                    int high=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.HIGH_GRASS,
                            furrow=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.FURROWED_GRASS;
                    int wanted=cap?furrow:high;
                    check(changed(oldH,hf,wanted)>0&&changed(oldP,pf,wanted)>0,
                            "both actual clients observe genuine native growing map changes");
                    if(cap)check(changed(oldH,hf,high)==0&&changed(oldP,pf,high)==0,"native anti-farming cap forbids high-grass regrowth");
                    if(primary){
                        int expected=locked?furrow:high;
                        check(hf.get("terrain").getInt(target)==expected&&pf.get("terrain").getInt(target)==expected,
                                "actual primary proc uses original personal regeneration allowance on both clients");
                        check(ElementalStrikeNetworkSmoke.enemy(hf,target).getInt("hp")<500
                                &&FeintNetworkSmoke.buff(ElementalStrikeNetworkSmoke.enemy(hf,target),"Roots"),"actual native physical primary and roots");
                    }
                    for(JsonValue f:new JsonValue[]{hf,pf})check(player(f,1-seat).getInt("hp")==100
                            &&!FeintNetworkSmoke.buff(player(f,1-seat),"Roots")
                            &&Math.abs(player(f,1-seat).getFloat("nextTime")-peerTime)<.001f,"default peer protection and unchanged deadline");
                    if("combat".equals(kind)){
                        await(()->stable(a,b),a,b);
                        long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"single vote cannot enable root");
                        long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                        CoopMissileNetworkSmoke.due(a,b,seat);
                        id=ElementalDotNetworkSmoke.cast(a,b,seat,target);
                        hf=FeintNetworkSmoke.actionFrame(h,id);pf=FeintNetworkSmoke.actionFrame(p,id);
                        check(FeintNetworkSmoke.buff(player(hf,1-seat),"Roots")&&FeintNetworkSmoke.buff(player(pf,1-seat),"Roots")
                                &&player(pf,1-seat).getInt("hp")==100,"both sockets see true consented native roots without invented damage");
                    }
                    await(()->stable(a,b),a,b);
                    int known=h.f().get("terrain").getInt(target);
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        Remote x=seat==0?back:p,y=seat==0?p:back;await(()->stable(x,y),x,y);
                        check(back.f().getInt("armorAbility")==2&&back.f().get("terrain").getInt(target)==known
                                &&player(back.f(),1-seat).getInt("hp")==100,"native personal map and safe health persist after reconnect");
                        if("combat".equals(kind))check(FeintNetworkSmoke.buff(player(back.f(),1-seat),"Roots"),
                                "native ongoing consented status retained across reconnect");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"authority stopped "+failure.get());
            System.out.println("PASS real TCP native ElementalStrike Blooming "+kind+" map, roots/consent, ownership and reconnect seat "+seat);
        }
    }


    public static final class ElementalBasicCurseNetworkSmoke {
        static String status(String kind){return kind.startsWith("Heavy")?"Weakness":kind.startsWith("Wayward")?"Hex":"";}
        static boolean effect(JsonValue entity,String kind,int before){
            return kind.startsWith("Polarized")?entity.getInt("hp")<before:FeintNetworkSmoke.buff(entity,status(kind));
        }
        static void validate(JsonValue entity,String kind,int before,boolean affected){
            if(kind.startsWith("Polarized")){
                int loss=before-entity.getInt("hp");
                check(affected?loss==24||loss==36:loss==0,"actual owner Clover native secondary extreme / no proc: "+loss);
            }else check(FeintNetworkSmoke.buff(entity,status(kind))==affected&&entity.getInt("hp")==before,
                    "actual native curse status and no fictitious damage");
        }
        static boolean cast(Remote a,Remote b,int seat,int target,String kind,float expected,boolean consent,boolean first)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;boolean primary=kind.endsWith("Primary"),miss=kind.endsWith("Miss");
            CoopMissileNetworkSmoke.due(a,b,seat);
            int center=target+1,firstHP=ElementalStrikeNetworkSmoke.enemy(h.f(),center).getInt("hp"),
                    secondHP=ElementalStrikeNetworkSmoke.enemy(h.f(),center+1).getInt("hp"),
                    mainHP=primary?ElementalStrikeNetworkSmoke.enemy(h.f(),target).getInt("hp"):0,
                    peerHP=player(p.f(),1-seat).getInt("hp");
            float charge=h.f().getFloat("armorCharge"),own=player(h.f(),seat).getFloat("nextTime"),
                    peer=player(p.f(),1-seat).getFloat("nextTime");
            long ownDealt=player(h.f(),seat).get("runCombat").getLong("dealt"),
                    otherDealt=player(p.f(),1-seat).get("runCombat").getLong("dealt");
            long id=ElementalDotNetworkSmoke.cast(a,b,seat,target);
            JsonValue hf=FeintNetworkSmoke.actionFrame(h,id),pf=FeintNetworkSmoke.actionFrame(p,id);
            check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.002f,"exact native original charge");
            boolean hitA=effect(ElementalStrikeNetworkSmoke.enemy(hf,center),kind,firstHP),
                    hitB=effect(ElementalStrikeNetworkSmoke.enemy(hf,center+1),kind,secondHP),
                    hitPeer=effect(player(hf,1-seat),kind,peerHP);
            if(first&&!primary)check(hitA==!miss&&hitB==!miss,"actual original deterministic native probability branches");
            if(primary)check(hitA||hitB,"actual secondary after primary native proc");
            for(JsonValue f:new JsonValue[]{hf,pf}){
                check(Math.abs(player(f,seat).getFloat("nextTime")-own-expected)<.004f
                        &&Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f,
                        "actual fractional/native Heavy delay and untouched other-seat deadline");
                validate(ElementalStrikeNetworkSmoke.enemy(f,center),kind,firstHP,hitA);
                validate(ElementalStrikeNetworkSmoke.enemy(f,center+1),kind,secondHP,hitB);
                validate(player(f,1-seat),kind,peerHP,hitPeer);
                if(!consent)check(!hitPeer,"default teammate protected");
                if(primary){
                    int mainLoss=mainHP-ElementalStrikeNetworkSmoke.enemy(f,target).getInt("hp");
                    check(mainLoss>(kind.startsWith("Polarized")?36:0),"actual primary physical attack and original proc");
                    if(kind.startsWith("Wayward"))check(FeintNetworkSmoke.buff(player(f,seat),"WaywardBuff")
                            &&!FeintNetworkSmoke.buff(player(f,1-seat),"WaywardBuff"),"self curse only true owner");
                }
                if(kind.startsWith("Polarized")&&(hitA||hitB||hitPeer))
                    check(player(f,seat).get("runCombat").getLong("dealt")>ownDealt,"actual owner attribution");
                check(player(f,1-seat).get("runCombat").getLong("dealt")==otherDealt,"no false other owner damage");
            }
            return hitPeer;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[1];
            boolean primary=kind.endsWith("Primary"),miss=kind.endsWith("Miss");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<Float> expected=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-basic-curse-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,
                            seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalBasicCurseSmoke.fixture(run,seat,kind);
                        expected.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalBasicCurseSmoke.nativeDelay(
                                run.party.heroes()[seat],kind,primary,primary?4:2));
                        com.watabou.utils.Random.restoreCoopBase(miss?
                                com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalBasicCurseSmoke.MISS_STATE:0L);
                        ready.countDown();server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"elemental-basic-curse-native-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native curse fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    CoopMissileNetworkSmoke.due(a,b,seat);
                    int target=player(h.f(),seat).getInt("cell")+1;
                    cast(a,b,seat,target,kind,expected.get(),false,true);
                    if(!primary&&!miss){
                        await(()->stable(a,b),a,b);
                        long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"single vote cannot permit harmful curse");
                        long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                        boolean hit=false;
                        // This is the native 95% random secondary effect.
                        // A real failed roll is allowed and costs charge,
                        // so permit another actual cast with remaining charge.
                        for(int attempts=0;!hit&&attempts<3;attempts++)
                            hit=cast(a,b,seat,target,kind,expected.get(),true,false);
                        check(hit,"actual explicitly consented native peer effect within available charge");
                    }
                    await(()->stable(a,b),a,b);
                    int hp=player(p.f(),1-seat).getInt("hp"),enemy=ElementalStrikeNetworkSmoke.enemy(h.f(),target+1).getInt("hp");
                    boolean peerBuff=!kind.startsWith("Polarized")&&FeintNetworkSmoke.buff(player(p.f(),1-seat),status(kind));
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        Remote x=seat==0?back:p,y=seat==0?p:back;await(()->stable(x,y),x,y);
                        check(back.f().getInt("armorAbility")==2&&player(back.f(),1-seat).getInt("hp")==hp
                                &&ElementalStrikeNetworkSmoke.enemy(back.f(),target+1).getInt("hp")==enemy
                                &&(kind.startsWith("Polarized")||FeintNetworkSmoke.buff(player(back.f(),1-seat),status(kind))==peerBuff),
                                "actual curse result, HP and status reconnect");
                        if(kind.startsWith("Wayward")&&primary){
                            check(FeintNetworkSmoke.buff(player(back.f(),seat),"WaywardBuff"),"restored actual native self curse");
                            CoopMissileNetworkSmoke.due(x,y,seat);
                            int actor=player(back.f(),seat).getInt("id"),victim=ElementalStrikeNetworkSmoke.enemy(back.f(),target).getInt("id");
                            long rev=back.f().getLong("revision");long seq=back.client.submit(Kind.ATTACK,victim,0);
                            await(()->back.event(actor,"ATTACK",rev)!=null&&p.event(actor,"ATTACK",rev)!=null,x,y);
                            JsonValue event=back.event(actor,"ATTACK",rev),f=FeintNetworkSmoke.actionFrame(back,event.getLong("actionId"));
                            check(event.getLong("inputSequence")==seq&&!FeintNetworkSmoke.buff(player(f,seat),"WaywardBuff"),
                                    "actual next ordinary attack cancels the original owner self curse");
                        }
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"authority stopped "+failure.get());
            System.out.println("PASS real TCP ElementalStrike "+kind+" actual native chance/owner/peer consent/clock/reconnect seat "+seat);
        }
    }


    public static final class ElementalFatalNetworkSmoke {
        static boolean grim(String k){return k.startsWith("Grim");}
        static boolean sacrifice(String k){return k.startsWith("Sacrificial");}
        static String status(String k){return sacrifice(k)?"Bleeding":"Charm";}
        static JsonValue enemy(JsonValue f,int cell){
            for(JsonValue e:f.get("entities"))if(e.getInt("slot",-1)<0&&e.getInt("cell")==cell)return e;
            return null;
        }
        static int hp(JsonValue e){return e==null?0:e.getInt("hp");}
        static boolean affected(JsonValue e,String k){return e!=null&&FeintNetworkSmoke.buff(e,status(k));}
        static boolean down(JsonValue f,int seat){return !"ACTIVE".equals(player(f,seat).getString("life"));}
        static boolean cast(Remote a,Remote b,int seat,int target,String kind,float delay,boolean consent,boolean first)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;boolean primary=kind.endsWith("Primary"),miss=kind.endsWith("Miss");
            CoopMissileNetworkSmoke.due(a,b,seat);
            int center=target+1,firstHp=hp(enemy(h.f(),center)),secondHp=hp(enemy(h.f(),center+1)),
                    mainHp=hp(enemy(h.f(),target)),peerHp=hp(player(p.f(),1-seat)),ownHp=hp(player(h.f(),seat));
            float charge=h.f().getFloat("armorCharge"),own=player(h.f(),seat).getFloat("nextTime"),peer=player(p.f(),1-seat).getFloat("nextTime");
            long credit=player(h.f(),seat).get("runCombat").getLong("dealt"),other=player(p.f(),1-seat).get("runCombat").getLong("dealt");
            long id=ElementalDotNetworkSmoke.cast(a,b,seat,target);
            JsonValue hf=FeintNetworkSmoke.actionFrame(h,id),pf=FeintNetworkSmoke.actionFrame(p,id);
            check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.002f,"actual native charge");
            boolean hitPeer=grim(kind)?down(hf,1-seat):affected(player(hf,1-seat),kind);
            for(JsonValue f:new JsonValue[]{hf,pf}){
                boolean peerDown=down(f,1-seat);
                check(Math.abs(player(f,seat).getFloat("nextTime")-own-delay)<.004f
                        &&(peerDown?grim(kind)&&consent&&player(f,1-seat).getFloat("nextTime")==-1f
                            &&player(f,1-seat).getFloat("bleedoutDeadline")>f.getFloat("time")
                            :Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f),
                        "real independent fractional attack time or legitimate downed peer without active deadline");
                check(player(f,1-seat).get("runCombat").getLong("dealt")==other,"no false peer damage attribution");
                check(hp(enemy(f,center))==hp(enemy(hf,center))&&hp(enemy(f,center+1))==hp(enemy(hf,center+1)),
                        "same original target HP / actual death");
                check((grim(kind)?down(f,1-seat):affected(player(f,1-seat),kind))==hitPeer,"same actual peer status/life");
                if(!consent)check(!hitPeer&&hp(player(f,1-seat))==peerHp,"default peer safe");
                if(grim(kind)){
                    if(miss)check(hp(enemy(f,center))==firstHp&&hp(enemy(f,center+1))==secondHp,"actual failed Grim probability");
                    else if(first)check(hp(enemy(f,center))<firstHp||hp(enemy(f,center+1))<secondHp||primary,"actual Grim secondary kill");
                    if(!miss&&first)check(player(f,seat).get("runCombat").getLong("dealt")>credit,"actual Grim owner kill credit");
                    if(primary)check(mainHp>0&&enemy(f,target)==null,"original primary lethal proc");
                }else{
                    check(affected(enemy(f,center),kind)==affected(enemy(hf,center),kind)
                            &&affected(enemy(f,center+1),kind)==affected(enemy(hf,center+1),kind),"same actual native status");
                    if(sacrifice(kind)){
                        check(affected(player(f,seat),kind)&&hp(player(f,seat))==ownHp
                                &&affected(enemy(f,center),kind)&&affected(enemy(f,center+1),kind),"actual owner self bleed and native hostile delayed bleed");
                        if(primary)check(hp(enemy(f,target))<mainHp&&affected(enemy(f,target),kind),"original weapon hit and actual cone bleed");
                    }else{
                        if(miss)check(!affected(enemy(f,center),kind)&&!affected(enemy(f,center+1),kind),"no effect from real failed random rolls");
                        else if(first&&!primary)check(affected(enemy(f,center),kind)&&affected(enemy(f,center+1),kind),"original secondary Charm");
                        if(primary)check(hp(enemy(f,target))<mainHp&&affected(player(f,seat),kind)&&affected(enemy(f,target),kind),
                                "actual original reciprocal Charm");
                    }
                }
            }
            return hitPeer;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[1];boolean primary=kind.endsWith("Primary"),miss=kind.endsWith("Miss");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<Float> delay=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-fatal-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,
                            seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalFatalSmoke.fixture(run,seat,kind);
                        delay.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalFatalSmoke.delay(run,seat));
                        com.watabou.utils.Random.restoreCoopBase(miss?
                                com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalBasicCurseSmoke.MISS_STATE:0L);
                        ready.countDown();server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"elemental-fatal-native-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                    int target=player(h.f(),seat).getInt("cell")+1;
                    cast(a,b,seat,target,kind,delay.get(),false,true);
                    if(!primary&&!miss){
                        await(()->stable(a,b),a,b);
                        long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"single consent vote insufficient");
                        long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                        await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                        boolean hit=false;
                        for(int i=0;!hit&&i<3;i++)hit=cast(a,b,seat,target,kind,delay.get(),true,false);
                        check(hit,"actual consented native status or Grim life through real TCP");
                        if(sacrifice(kind)){
                            // The native action can advance a real status tick
                            // and change the combat epoch after the commit.
                            // Send the next control at the shared decision frame.
                            await(()->stable(a,b),a,b);
                            long off=p.client.submit(Kind.FRIENDLY_FIRE_OFF,-1,0);
                            await(()->p.ack(off,true)&&!h.f().getBoolean("friendlyFire")&&!p.f().getBoolean("friendlyFire"),a,b);
                            await(()->stable(a,b),a,b);
                            int hHp=hp(player(h.f(),seat)),pHp=hp(player(p.f(),1-seat));
                            long own=player(h.f(),seat).get("runCombat").getLong("dealt"),other=player(p.f(),1-seat).get("runCombat").getLong("dealt");
                            for(int i=0;hp(player(h.f(),seat))==hHp||affected(player(p.f(),1-seat),kind)||player(h.f(),seat).get("runCombat").getLong("dealt")<=own;i++){
                                check(i<30,"real delayed self and hostile bleed ticks");ElementalFlameNetworkSmoke.waitTurn(a,b);
                            }
                            check(hp(player(h.f(),seat))<hHp&&hp(player(p.f(),1-seat))==pHp
                                    &&player(p.f(),1-seat).get("runCombat").getLong("dealt")==other,"real self bleed, revoked peer safety and owner attribution");
                        }
                    }
                    await(()->stable(a,b),a,b);
                    int pHp=hp(player(p.f(),1-seat)),enemyHp=hp(enemy(h.f(),target+1));boolean peerDown=down(p.f(),1-seat),peerBuff=affected(player(p.f(),1-seat),kind);
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        Remote x=seat==0?back:p,y=seat==0?p:back;await(()->stable(x,y),x,y);
                        check(back.f().getInt("armorAbility")==2&&hp(player(back.f(),1-seat))==pHp
                                &&hp(enemy(back.f(),target+1))==enemyHp&&down(back.f(),1-seat)==peerDown
                                &&affected(player(back.f(),1-seat),kind)==peerBuff,"actual native result and party life reconnect");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"authority stopped "+failure.get());
            System.out.println("PASS real TCP ElementalStrike "+kind+" actual native curse/Grim consent/clock/reconnect seat "+seat);
        }
    }


    public static final class ElementalLootNetworkSmoke {
        static boolean lucky(String k){return k.startsWith("Lucky");}
        static boolean primary(String k){return k.endsWith("Primary")||k.endsWith("Kill");}
        static int loot(JsonValue f,int cell){
            int total=0;
            for(JsonValue e:f.get("heaps"))if(e.getInt("cell")==cell)
                total+=e.getInt("goldQuantity")+e.getInt("itemQuantity")+e.getInt("energyQuantity")+e.getInt("ashQuantity")+e.getInt("keyQuantity");
            return total;
        }
        static boolean track(JsonValue e){return e!=null&&FeintNetworkSmoke.buff(e,"ElementalStrikeLuckyTracker");}
        static boolean converted(JsonValue e,int seat){
            return e!=null&&e.getInt("summonOwnerSlot",-1)==seat&&"ALLY".equals(e.getString("alignment"))&&FeintNetworkSmoke.buff(e,"Corruption");
        }
        static JsonValue enemy(JsonValue f,int c){return ElementalFatalNetworkSmoke.enemy(f,c);}
        static int hp(JsonValue e){return ElementalFatalNetworkSmoke.hp(e);}
        static void cast(Remote a,Remote b,int seat,int target,String k,float delay,boolean repeat)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
            int c=target+1,oldLoot=loot(h.f(),c),pHP=hp(player(p.f(),1-seat)),hHP=hp(player(h.f(),seat));
            float charge=h.f().getFloat("armorCharge"),own=player(h.f(),seat).getFloat("nextTime"),peer=player(p.f(),1-seat).getFloat("nextTime");
            long id=ElementalDotNetworkSmoke.cast(a,b,seat,target);
            JsonValue hf=FeintNetworkSmoke.actionFrame(h,id),pf=FeintNetworkSmoke.actionFrame(p,id);
            check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.002f,"actual original loot armor debit");
            for(JsonValue f:new JsonValue[]{hf,pf}){
                JsonValue mob=enemy(f,c),main=enemy(f,target);
                check(Math.abs(player(f,seat).getFloat("nextTime")-own-delay)<.004f&&Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f,
                        "actual native independent fractional deadlines");
                check(hp(player(f,1-seat))==pHP&&hp(player(f,seat))==hHP&&player(f,1-seat).getInt("summonOwnerSlot",-1)==-1,
                        "neither player falsely converted or looted/harmed");
                if(lucky(k)){
                    if(!primary(k)){
                        if(k.endsWith("Miss"))check(loot(f,c)==0&&!track(mob),"actual failed native Lucky roll");
                        else if(repeat)check(loot(f,c)==oldLoot&&track(mob),"same real physical heap, no repeated native drop");
                        else check(loot(f,c)>0&&track(mob)&&hp(mob)==1,"native single loot and actual tracker both frames");
                    }else if(k.endsWith("Kill"))check(main==null&&loot(f,target)>0,"actual primary native kill and real loot");
                    else check(main!=null&&hp(main)<500&&FeintNetworkSmoke.buff(main,"LuckProc"),"actual primary weapon native LuckProc");
                    check(loot(f,c)==loot(hf,c)&&loot(f,target)==loot(hf,target),"same shared physical heap quantity both projections");
                }else{
                    if(k.endsWith("Miss"))check(hp(mob)==10&&!converted(mob,seat),"native failed corruption roll");
                    else if(primary(k))check(converted(main,seat)&&hp(main)==500,"actual lethal conversion and owner");
                    else check(converted(mob,seat)&&hp(mob)>0,"native heal and conversion owner in both real frames");
                    check(!converted(player(f,1-seat),seat),"native Corruption never converts the peer");
                }
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1];
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<Float> delay=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-loot-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalLootSmoke.fixture(r,seat,k);
                        delay.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalLootSmoke.delay(r,seat));
                        com.watabou.utils.Random.restoreCoopBase(k.endsWith("Miss")?
                                com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalBasicCurseSmoke.MISS_STATE:0L);
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"elemental-native-loot-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native loot fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                    int target=player(h.f(),seat).getInt("cell")+1,c=target+1;
                    cast(a,b,seat,target,k,delay.get(),false);
                    if(!primary(k)&&!k.endsWith("Miss")){
                        await(()->stable(a,b),a,b);
                        long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"one vote insufficient");
                        long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                        await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                        cast(a,b,seat,target,k,delay.get(),true);
                    }
                    await(()->stable(a,b),a,b);
                    int amount=loot(h.f(),c),mainAmount=loot(h.f(),target),victimHp=hp(enemy(h.f(),c)),mainHp=hp(enemy(h.f(),target));
                    boolean ally=converted(enemy(h.f(),c),seat),mainAlly=converted(enemy(h.f(),target),seat),tracked=track(enemy(h.f(),c));
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                        check(back.f().getInt("armorAbility")==2&&loot(back.f(),c)==amount&&loot(back.f(),target)==mainAmount
                                &&hp(enemy(back.f(),c))==victimHp&&hp(enemy(back.f(),target))==mainHp
                                &&converted(enemy(back.f(),c),seat)==ally&&converted(enemy(back.f(),target),seat)==mainAlly
                                &&track(enemy(back.f(),c))==tracked,"real shared loot and exact converted owner/HP after reconnect");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"authority stopped "+failure.get());
            System.out.println("PASS real TCP ElementalStrike "+k+" actual shared loot or converted ally and reconnect seat "+seat);
        }
    }

    public static final class ElementalWitnessNetworkSmoke {
        static boolean primary(String k){return k.endsWith("Primary");}
        static boolean miss(String k){return k.endsWith("Miss");}
        static String status(String k){return k.startsWith("Eldritch")?"Terror":k.startsWith("Dazzling")?"Blindness":"Amok";}
        static boolean affected(JsonValue e,String k){return e!=null&&FeintNetworkSmoke.buff(e,status(k));}
        static JsonValue enemy(JsonValue f,int cell){return ElementalFatalNetworkSmoke.enemy(f,cell);}
        static boolean cast(Remote a,Remote b,int seat,int target,String k,float delay,boolean consent,boolean first)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
            int c=target+1,hHP=player(h.f(),seat).getInt("hp"),pHP=player(p.f(),1-seat).getInt("hp");
            float charge=h.f().getFloat("armorCharge"),own=player(h.f(),seat).getFloat("nextTime"),peer=player(p.f(),1-seat).getFloat("nextTime");
            long id=ElementalDotNetworkSmoke.cast(a,b,seat,target);
            JsonValue hf=FeintNetworkSmoke.actionFrame(h,id),pf=FeintNetworkSmoke.actionFrame(p,id);
            boolean hit=affected(player(hf,1-seat),k);
            check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.002f,"actual native charge");
            for(JsonValue f:new JsonValue[]{hf,pf}){
                check(Math.abs(player(f,seat).getFloat("nextTime")-own-delay)<.004f&&Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f,"actual independent fractional clocks");
                check(player(f,seat).getInt("hp")==hHP&&player(f,1-seat).getInt("hp")==pHP&&affected(player(f,1-seat),k)==hit,"same real native player effect");
                if(!consent)check(!hit,"actual default peer protection");
                check(affected(enemy(f,c),k)==affected(enemy(hf,c),k)&&affected(enemy(f,c+1),k)==affected(enemy(hf,c+1),k),
                        "same actual secondary status in both committed frames");
                if(miss(k))check(!affected(enemy(f,c),k)&&!affected(enemy(f,c+1),k),"actual failed native random status");
                else if(first&&!primary(k))check(affected(enemy(f,c),k),"actual secondary native status");
                if(primary(k)){
                    check(enemy(f,target)!=null&&enemy(f,target).getInt("hp")<500,"real primary physical hit");
                    if(k.startsWith("Eldritch")||k.startsWith("Dazzling"))check(affected(enemy(f,c-3),k),"actual primary native outside-cone witness effect");
                    if(k.startsWith("Dazzling"))check(affected(player(f,seat),k),"actual primary native self blindness");
                    // Annoying changes native Mob AI state, not a public
                    // status. Actor fixture additionally proves beacon AI.
                }
            }
            return hit;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1];String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<Float> delay=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-witness-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWitnessSmoke.fixture(r,seat,k);
                        delay.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWitnessSmoke.delay(r,seat));
                        com.watabou.utils.Random.restoreCoopBase(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWitnessSmoke.state(k));
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"elemental-witness-native-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                    int target=player(h.f(),seat).getInt("cell")+1;
                    cast(a,b,seat,target,k,delay.get(),false,true);
                    if(!primary(k)&&!miss(k)){
                        await(()->stable(a,b),a,b);
                        long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"single vote cannot activate FF");
                        long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                        await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                        boolean hit=false;for(int i=0;!hit&&i<3;i++)hit=cast(a,b,seat,target,k,delay.get(),true,false);
                        check(hit,"native actual consented status");
                    }
                    await(()->stable(a,b),a,b);
                    boolean pState=affected(player(p.f(),1-seat),k),victimState=affected(enemy(h.f(),target+1),k),
                            witnessState=affected(enemy(h.f(),target-2),k);
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                        check(back.f().getInt("armorAbility")==2&&affected(player(back.f(),1-seat),k)==pState
                                &&affected(enemy(back.f(),target+1),k)==victimState
                                &&affected(enemy(back.f(),target-2),k)==witnessState,"native status/witness reconnect");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"authority stopped "+failure.get());
            System.out.println("PASS real TCP ElementalStrike "+k+" actual witness/native consent and clock seat "+seat);
        }
    }

    public static final class ElementalExplosiveNetworkSmoke {
        static boolean primary(String k){return k.endsWith("Primary");}
        static boolean miss(String k){return k.endsWith("Miss");}
        static boolean consent(String k){return k.endsWith("Peer");}
        static boolean unsafe(String k){return k.endsWith("Unsafe");}
        static int hp(JsonValue f,int cell){
            JsonValue mob=ElementalFatalNetworkSmoke.enemy(f,cell);return mob==null?0:mob.getInt("hp");
        }
        static void cast(Remote a,Remote b,int seat,int target,String k,float delay)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
            int c=target+1,hHp=player(h.f(),seat).getInt("hp"),pHp=player(p.f(),1-seat).getInt("hp");
            int ownLoot=ElementalLootNetworkSmoke.loot(h.f(),c+1);
            float charge=h.f().getFloat("armorCharge"),own=player(h.f(),seat).getFloat("nextTime"),peer=player(p.f(),1-seat).getFloat("nextTime");
            if(unsafe(k)){
                long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
                check(seq>=0,"actual unsafe cast request sent");
                await(()->h.ack(seq,false)||h.rejected(seq),a,b);
                await(()->stable(a,b),a,b);
                for(JsonValue f:new JsonValue[]{h.f(),p.f()}){
                    check(Math.abs(player(f,seat).getFloat("nextTime")-own)<.004f
                            &&Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f
                            &&player(f,seat).getInt("hp")==hHp&&player(f,1-seat).getInt("hp")==pHp
                            &&hp(f,c)==500&&hp(f,c+1)==500&&ElementalLootNetworkSmoke.loot(f,c+1)==ownLoot
                            &&f.get("terrain").getInt(c+1)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.HIGH_GRASS,
                            "real unsafe blast rejection preserves both committed frames");
                }
                check(Math.abs(h.f().getFloat("armorCharge")-charge)<.002f
                        &&h.event(player(h.f(),seat).getInt("id"),"TARGET_ARMOR_ABILITY",rev)==null
                        &&p.event(player(p.f(),seat).getInt("id"),"TARGET_ARMOR_ABILITY",rev)==null,
                        "rejected native blast emits no physical action or charge");
                return;
            }
            long id=ElementalDotNetworkSmoke.cast(a,b,seat,target);
            JsonValue hf=FeintNetworkSmoke.actionFrame(h,id),pf=FeintNetworkSmoke.actionFrame(p,id);
            check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.002f,"actual one native charge");
            for(JsonValue f:new JsonValue[]{hf,pf}){
                check(Math.abs(player(f,seat).getFloat("nextTime")-own-delay)<.004f&&
                        Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f,"actual separate fractional clocks");
                int aHp=hp(f,c),bHp=hp(f,c+1),loot=ElementalLootNetworkSmoke.loot(f,c+1);
                check(aHp==hp(hf,c)&&bHp==hp(hf,c+1)&&loot==ElementalLootNetworkSmoke.loot(hf,c+1)
                        &&player(f,seat).getInt("hp")==player(hf,seat).getInt("hp")&&player(f,1-seat).getInt("hp")==player(hf,1-seat).getInt("hp"),
                        "same actual native damage and physical heap in both committed views");
                check(consent(k)?player(f,1-seat).getInt("hp")<pHp:player(f,1-seat).getInt("hp")==pHp,
                        "bilateral consent alone enables real friendly injury");
                if(miss(k))check(aHp==500&&bHp==500&&loot==ownLoot
                        &&f.get("terrain").getInt(c+1)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.HIGH_GRASS,
                        "native random miss leaves actual heap and terrain unchanged");
                else if(primary(k))check(player(f,seat).getInt("hp")<hHp&&hp(f,target)>0&&hp(f,target)<500,
                        "original primary curse fuse blast damages actual self and target");
                else check(aHp>0&&aHp<500&&bHp>0&&bHp<500&&loot<ownLoot&&loot>0
                        &&f.get("terrain").getInt(c+1)!=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.HIGH_GRASS,
                        "one actual shared native area blast destroys grass and non-upgradable heap only");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1];String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<Float> delay=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-explosive-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalExplosiveSmoke.fixture(r,seat,k);
                        delay.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalExplosiveSmoke.delay(r,seat));
                        com.watabou.utils.Random.restoreCoopBase(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalExplosiveSmoke.state(k));
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"elemental-explosive-native-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                    int target=player(h.f(),seat).getInt("cell")+1;
                    if(consent(k)){
                        await(()->stable(a,b),a,b);
                        long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"single vote cannot activate FF");
                        long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                        await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                    }
                    cast(a,b,seat,target,k,delay.get());
                    await(()->stable(a,b),a,b);
                    int finalPeerHp=player(h.f(),1-seat).getInt("hp"),finalSelfHp=player(h.f(),seat).getInt("hp"),
                            loot=ElementalLootNetworkSmoke.loot(h.f(),target+2);
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                        check(back.f().getInt("armorAbility")==2&&player(back.f(),1-seat).getInt("hp")==finalPeerHp
                                &&player(back.f(),seat).getInt("hp")==finalSelfHp&&ElementalLootNetworkSmoke.loot(back.f(),target+2)==loot,
                                "actual self/peer native injuries and physical heap after reconnect");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"authority stopped "+failure.get());
            System.out.println("PASS real TCP ElementalStrike "+k+" actual native bomb/fuse effects seat "+seat);
        }
    }
    public static final class ElementalDisplacementNetworkSmoke {
        static boolean primary(String k){return k.endsWith("Primary");}
        static boolean miss(String k){return k.endsWith("Miss")||k.endsWith("Blocked");}
        static JsonValue byId(JsonValue f,int id){
            for(JsonValue e:f.get("entities"))if(e.getInt("id")==id)return e;
            return null;
        }
        static boolean consent(String k){return k.endsWith("Peer");}
        static void cast(Remote a,Remote b,int seat,int target,String k,float delay)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
            JsonValue prior=h.f();int oldCaster=player(prior,seat).getInt("cell");
            int c=target+1,w=h.f().getInt("width"),pCell=player(h.f(),1-seat).getInt("cell");
            int rat=ElementalStrikeNetworkSmoke.enemy(h.f(),c+1).getInt("id");
            int main=primary(k)?ElementalStrikeNetworkSmoke.enemy(h.f(),target).getInt("id"):0;
            float charge=h.f().getFloat("armorCharge"),own=player(h.f(),seat).getFloat("nextTime"),
                    peer=player(p.f(),1-seat).getFloat("nextTime");
            long id=ElementalDotNetworkSmoke.cast(a,b,seat,target);int receiptTo=oldCaster;
            JsonValue hf=FeintNetworkSmoke.actionFrame(h,id),pf=FeintNetworkSmoke.actionFrame(p,id);
            check(player(hf,seat).getInt("cell")==receiptTo&&player(pf,seat).getInt("cell")==receiptTo,
                    "native action receipt exactly equals both committed caster positions");
            int nextPeer=player(hf,1-seat).getInt("cell"),peerHp=player(hf,1-seat).getInt("hp");
            check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.002f,"native charge debited once");
            check(consent(k)?nextPeer!=pCell&&peerHp==100:nextPeer==pCell&&peerHp==100,"actual bilateral/default peer movement");
            JsonValue ownerRat=byId(hf,rat);
            for(JsonValue f:new JsonValue[]{hf,pf}){
                check(Math.abs(player(f,seat).getFloat("nextTime")-own-delay)<.004f
                        &&Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f,"same committed independent fractional clocks");
                check(player(f,1-seat).getInt("cell")==nextPeer&&player(f,1-seat).getInt("hp")==peerHp,
                        "actual peer position and injury identical");
                JsonValue victim=byId(f,rat);
                if(miss(k))check(victim!=null&&victim.getInt("cell")==c+1&&victim.getInt("hp")==500,"actual native random miss or unsafe landing unchanged");
                else {
                    check(victim==null||victim.getInt("cell")!=c+1,"actual original cell vacated (new landing may be outside this FOV)");
                    if(victim!=null&&ownerRat!=null)check(victim.getInt("cell")==ownerRat.getInt("cell")&&victim.getInt("hp")==ownerRat.getInt("hp"),
                            "same visible moved actor in the identical committed action");
                }
                if(primary(k)){
                    JsonValue moved=byId(f,main);
                    check(moved==null||moved.getInt("cell")!=target&&moved.getInt("hp")<500,"native primary physical proc moved");
                }
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1];String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<Float> delay=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-displacement-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalDisplacementSmoke.fixture(r,seat,k);
                        delay.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalDisplacementSmoke.delay(r,seat));
                        com.watabou.utils.Random.restoreCoopBase(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalDisplacementSmoke.state(k));
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"elemental-displacement-native-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                    int target=player(h.f(),seat).getInt("cell")+1;
                    if(consent(k)){
                        await(()->stable(a,b),a,b);
                        long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"single vote cannot activate FF");
                        long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                        await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                    }
                    cast(a,b,seat,target,k,delay.get());
                    await(()->stable(a,b),a,b);
                    int finalPeer=player(h.f(),1-seat).getInt("cell"),finalHp=player(p.f(),1-seat).getInt("hp");
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                        check(back.f().getInt("armorAbility")==2&&player(back.f(),1-seat).getInt("cell")==finalPeer
                                &&player(back.f(),1-seat).getInt("hp")==finalHp,
                                "actual displacement visible across authenticated reconnect");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"authority stopped "+failure.get());
            System.out.println("PASS real TCP ElementalStrike "+k+" native displacement and independent clocks seat "+seat);
        }
    }

    public static final class ElementalSweepingNetworkSmoke {
        static boolean primary(String k){return !"Sweeping".equals(k);}
        static boolean kill(String k){return k.contains("Kill");}
        static boolean unsafe(String k){return k.endsWith("Unsafe");}
        static boolean consent(String k){return k.endsWith("Peer");}
        static int hp(JsonValue f,int cell){
            JsonValue mob=ElementalFatalNetworkSmoke.enemy(f,cell);return mob==null?0:mob.getInt("hp");
        }
        static void cast(Remote a,Remote b,int seat,int target,String k,float delay)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
            int c=target+1,pHP=player(p.f(),1-seat).getInt("hp");
            float charge=h.f().getFloat("armorCharge"),own=player(h.f(),seat).getFloat("nextTime"),peer=player(p.f(),1-seat).getFloat("nextTime");
            if(kill(k))check(Math.abs(charge-25f)<.002f,"exact only one native cost before original kill replay");
            if(unsafe(k)){
                long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
                await(()->h.ack(seq,false)||h.rejected(seq),a,b);
                await(()->stable(a,b),a,b);
                for(JsonValue f:new JsonValue[]{h.f(),p.f()}){
                    check(Math.abs(player(f,seat).getFloat("nextTime")-own)<.004f
                            &&Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f
                            &&hp(f,c)==500&&hp(f,c+3)==500&&hp(f,c-3)==500&&hp(f,target)==500
                            &&player(f,1-seat).getInt("hp")==pHP,"actual unsupported outside-cone witness atomically rejects real TCP cast");
                }
                check(Math.abs(h.f().getFloat("armorCharge")-charge)<.002f
                        &&h.event(player(h.f(),seat).getInt("id"),"TARGET_ARMOR_ABILITY",rev)==null
                        &&p.event(player(p.f(),seat).getInt("id"),"TARGET_ARMOR_ABILITY",rev)==null,
                        "actual rejected cast has no charge or physical action receipt");
                return;
            }
            long id=ElementalDotNetworkSmoke.cast(a,b,seat,target);
            JsonValue hf=FeintNetworkSmoke.actionFrame(h,id),pf=FeintNetworkSmoke.actionFrame(p,id);
            check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.002f,"one native charge for actual repeat");
            for(JsonValue f:new JsonValue[]{hf,pf}){
                check(Math.abs(player(f,seat).getFloat("nextTime")-own-delay)<.004f&&
                        Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f,"actual one owner attack delay and independent peer deadline");
                check(hp(f,c)==hp(hf,c)&&hp(f,c+3)==hp(hf,c+3)&&hp(f,c-3)==hp(hf,c-3)&&hp(f,target)==hp(hf,target),
                        "same actual primary sweep and cone damage in both committed views");
                check(hp(f,c)>0&&hp(f,c)<500&&hp(f,c+3)>0&&hp(f,c+3)<500,"native actual cone hits");
                check(consent(k)?player(f,1-seat).getInt("hp")<pHP:player(f,1-seat).getInt("hp")==pHP,
                        "actual native cone consent/default protection");
                if(kill(k))check(hp(f,target)==0&&hp(f,c+3)<477&&hp(f,c-3)<500,
                        "real physical primary kill, actual outside sweep, and second native cone");
                else if(primary(k))check(hp(f,target)>0&&hp(f,target)<500&&hp(f,c+3)>=477&&hp(f,c-3)<500,
                        "actual native primary survives, one cone only");
                else check(hp(f,c+3)>=477&&hp(f,c-3)==500,"actual single area cone, no outside weapon attack");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1];String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<Float> delay=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-sweeping-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalSweepingSmoke.fixture(r,seat,k);
                        delay.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalDisplacementSmoke.delay(r,seat));
                        com.watabou.utils.Random.restoreCoopBase(0L);
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"elemental-sweeping-native-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                    int target=player(h.f(),seat).getInt("cell")+1;
                    if(consent(k)){
                        await(()->stable(a,b),a,b);
                        long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"single vote cannot activate FF");
                        long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                        await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                    }
                    cast(a,b,seat,target,k,delay.get());
                    await(()->stable(a,b),a,b);
                    int finalPeer=player(h.f(),1-seat).getInt("hp"),bHp=hp(h.f(),target+4),main=hp(h.f(),target);
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                        check(back.f().getInt("armorAbility")==2&&player(back.f(),1-seat).getInt("hp")==finalPeer
                                &&hp(back.f(),target+4)==bHp&&hp(back.f(),target)==main,"true primary death/actual cone damage after authenticated reconnect");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"authority stopped "+failure.get());
            System.out.println("PASS real TCP ElementalStrike "+k+" actual native sweeping replay and independent clocks seat "+seat);
        }
    }

    public static final class ElementalElasticNetworkSmoke {
        static boolean elastic(String k){return k.startsWith("Elastic");}
        static boolean primary(String k){return k.contains("Primary");}
        static boolean pressure(String k){return k.startsWith("Pressurized");}
        static boolean unsafe(String k){return k.contains("Unsafe");}
        static JsonValue byId(JsonValue f,int id){
            for(JsonValue e:f.get("entities"))if(e.getInt("id")==id)return e;
            return null;
        }
        static boolean consent(String k){return k.endsWith("Peer");}
        static void cast(Remote a,Remote b,int seat,int target,String k,float delay)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
            JsonValue prior=h.f();int oldCaster=player(prior,seat).getInt("cell");
            int c=target+1,w=h.f().getInt("width"),pCell=player(h.f(),1-seat).getInt("cell");
            int rat=ElementalStrikeNetworkSmoke.enemy(h.f(),c+1).getInt("id");
            int main=primary(k)?ElementalStrikeNetworkSmoke.enemy(h.f(),target).getInt("id"):0;
            int fieryCell=c-1-w,fiery=k.contains("Fiery")?ElementalStrikeNetworkSmoke.enemy(h.f(),fieryCell).getInt("id"):0;
            float charge=h.f().getFloat("armorCharge"),own=player(h.f(),seat).getFloat("nextTime"),
                    peer=player(p.f(),1-seat).getFloat("nextTime");
            long id;int receiptTo=oldCaster;
            if(unsafe(k)){
                int hazard=pressure(k)&&primary(k)?c-3:c+2;
                long rev=prior.getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
                await(()->h.ack(seq,false)||h.rejected(seq),a,b);
                await(()->stable(a,b),a,b);
                for(JsonValue f:new JsonValue[]{h.f(),p.f()}){
                    JsonValue victim=byId(f,rat);
                    check(Math.abs(player(f,seat).getFloat("nextTime")-own)<.004f
                            &&Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f
                            &&player(f,seat).getInt("cell")==oldCaster&&player(f,1-seat).getInt("cell")==pCell
                            &&victim!=null&&victim.getInt("cell")==c+1&&victim.getInt("hp")==500,
                            "actual unsafe landing rejected in both committed TCP perspectives");
                    if(primary(k)){JsonValue m=byId(f,main);check(m!=null&&m.getInt("cell")==target&&m.getInt("hp")==500,"actual primary unchanged");}
                }
                check(Math.abs(h.f().getFloat("armorCharge")-charge)<.002f
                        &&h.f().get("terrain").getInt(hazard)==prior.get("terrain").getInt(hazard)
                        &&h.event(player(h.f(),seat).getInt("id"),"TARGET_ARMOR_ABILITY",rev)==null
                        &&p.event(player(p.f(),seat).getInt("id"),"TARGET_ARMOR_ABILITY",rev)==null,
                        "no charge, hidden terrain mutation or physical action receipt after rejection");
                return;
            }
            if(pressure(k)&&primary(k)){
                int actor=player(h.f(),seat).getInt("id");long rev=h.f().getLong("revision");
                long seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
                await(()->h.event(actor,"TARGET_ARMOR_ABILITY",rev)!=null&&p.event(actor,"TARGET_ARMOR_ABILITY",rev)!=null,a,b);
                JsonValue ownEvent=h.event(actor,"TARGET_ARMOR_ABILITY",rev),peerEvent=p.event(actor,"TARGET_ARMOR_ABILITY",rev);
                id=ownEvent.getLong("actionId");receiptTo=ownEvent.getInt("to");
                check(id==peerEvent.getLong("actionId")&&ownEvent.getLong("inputSequence")==seq&&peerEvent.getLong("inputSequence")==-1
                        &&ownEvent.getInt("from")==oldCaster&&peerEvent.getInt("from")==oldCaster
                        &&receiptTo==peerEvent.getInt("to")&&receiptTo!=oldCaster,
                        "actual shared moving native armor cast with private receipt");
            }else id=ElementalDotNetworkSmoke.cast(a,b,seat,target);
            JsonValue hf=FeintNetworkSmoke.actionFrame(h,id),pf=FeintNetworkSmoke.actionFrame(p,id);
            check(player(hf,seat).getInt("cell")==receiptTo&&player(pf,seat).getInt("cell")==receiptTo,
                    "native action receipt exactly equals both committed caster positions");
            int nextPeer=player(hf,1-seat).getInt("cell"),peerHp=player(hf,1-seat).getInt("hp");
            check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.002f,"native charge debited once");
            check(consent(k)?nextPeer!=pCell:nextPeer==pCell&&peerHp==100,"actual bilateral/default peer movement");
            JsonValue ownerRat=byId(hf,rat);
            if(pressure(k)){
                int watery=0;
                int water=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER;
                for(int cell=0;cell<hf.get("terrain").size;cell++)
                    if(prior.get("terrain").getInt(cell)!=water&&hf.get("terrain").getInt(cell)==water)watery++;
                check(watery>0,"actual native water conversion in committed map");
                check(primary(k)?player(hf,seat).getInt("cell")!=oldCaster:player(hf,seat).getInt("cell")==oldCaster,
                        "actual caster movement only for original primary geyser");
                check(player(hf,seat).getInt("cell")==player(pf,seat).getInt("cell"),"same actual caster landing");
                if(primary(k))check(hf.get("terrain").getInt(target)==water&&pf.get("terrain").getInt(target)==water,
                        "native primary water agreed between both visible clients");
            }
            if("ElasticDoor".equals(k))
                check(hf.get("terrain").getInt(c+1)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.DOOR,
                        "actual closed door projected after native departure");
            if(elastic(k)&&!"ElasticDoor".equals(k))
                check(ownerRat!=null&&ownerRat.getInt("cell")==c+3&&ownerRat.getInt("hp")<500
                        &&FeintNetworkSmoke.buff(ownerRat,"Paralysis"),"actual visible native wall collision and paralysis");
            for(JsonValue f:new JsonValue[]{hf,pf}){
                check(Math.abs(player(f,seat).getFloat("nextTime")-own-delay)<.004f
                        &&Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f,"same committed independent fractional clocks");
                check(player(f,1-seat).getInt("cell")==nextPeer&&player(f,1-seat).getInt("hp")==peerHp,
                        "actual peer position and injury identical");
                JsonValue victim=byId(f,rat);
                {
                    check(victim==null||victim.getInt("cell")!=c+1,"actual original cell vacated (new landing may be outside this FOV)");
                    if(victim!=null&&ownerRat!=null)check(victim.getInt("cell")==ownerRat.getInt("cell")&&victim.getInt("hp")==ownerRat.getInt("hp"),
                            "same visible moved actor in the identical committed action");
                }
                if(fiery>0){
                    JsonValue burned=byId(f,fiery);
                    check(burned!=null&&burned.getInt("cell")==fieryCell&&burned.getInt("hp")>0&&burned.getInt("hp")<500
                            &&f.get("terrain").getInt(fieryCell)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER,
                            "actual water damage to unmoved fiery actor and real converted terrain in both TCP views");
                }
                if(primary(k)){
                    JsonValue moved=byId(f,main);
                    check(moved==null||moved.getInt("cell")!=target&&moved.getInt("hp")<500,"native primary physical proc moved");
                    if(elastic(k))check(moved!=null&&moved.getInt("cell")==c,"actual primary not pushed twice");
                }
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1];String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<Float> delay=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-impact-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        if(pressure(k))com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalPressureSmoke.fixture(r,seat,k);
                        else com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalElasticSmoke.fixture(r,seat,k);
                        delay.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalElasticSmoke.delay(r,seat));
                        com.watabou.utils.Random.restoreCoopBase(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalElasticSmoke.state(k));
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"elemental-impact-native-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                    int target=player(h.f(),seat).getInt("cell")+1;
                    if(consent(k)){
                        await(()->stable(a,b),a,b);
                        long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"single vote cannot activate FF");
                        long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                        await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                    }
                    cast(a,b,seat,target,k,delay.get());
                    await(()->stable(a,b),a,b);
                    int finalPeer=player(h.f(),1-seat).getInt("cell"),finalHp=player(p.f(),1-seat).getInt("hp");
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                        check(back.f().getInt("armorAbility")==2&&player(back.f(),1-seat).getInt("cell")==finalPeer
                                &&player(back.f(),1-seat).getInt("hp")==finalHp,
                                "actual displacement visible across authenticated reconnect");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"authority stopped "+failure.get());
            System.out.println("PASS real TCP ElementalStrike "+k+" native displacement/water and independent clocks seat "+seat);
        }
    }

    public static final class ElementalPressureNetworkSmoke {
        public static void main(String[] args)throws Exception{
            ElementalElasticNetworkSmoke.main(args);
        }
    }

    public static final class ElementalUnstablePoolNetworkSmoke {
        static JsonValue byId(JsonValue f,int id){return ElementalDisplacementNetworkSmoke.byId(f,id);}
        static boolean primary(String k){return "Primary".equals(k);}
        static void cast(Remote a,Remote b,int seat,int target,String k,float delay)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
            int c=target+1,w=h.f().getInt("width");
            boolean consent="PeerCrystal".equals(k);
            int defender=consent?player(h.f(),1-seat).getInt("id"):ElementalStrikeNetworkSmoke.enemy(h.f(),primary(k)?target:c).getInt("id");
            int witness=ElementalStrikeNetworkSmoke.enemy(h.f(),c-2-w).getInt("id");
            float charge=h.f().getFloat("armorCharge"),own=player(h.f(),seat).getFloat("nextTime"),peer=player(p.f(),1-seat).getFloat("nextTime");
            long id=ElementalDotNetworkSmoke.cast(a,b,seat,target);
            JsonValue hf=FeintNetworkSmoke.actionFrame(h,id),pf=FeintNetworkSmoke.actionFrame(p,id);
            check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.002f,"single native charge, no reroll via another action");
            JsonValue actual=consent?player(hf,1-seat):byId(hf,defender),outside=byId(hf,witness);
            for(JsonValue f:new JsonValue[]{hf,pf}){
                check(Math.abs(player(f,seat).getFloat("nextTime")-own-delay)<.004f&&Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f,
                        "actual independent fractional clocks");
                check(player(f,1-seat).getInt("shield")==0, "random proc preserves peer shield");
                if(consent)check(player(f,1-seat).getInt("hp")<100&&player(f,1-seat).getInt("hp")>0,"actual consented native PvP Crystal damage");
                else check(player(f,1-seat).getInt("hp")==100,"default peer protected from every original random effect");
                JsonValue victim=consent?player(f,1-seat):byId(f,defender),seenWitness=byId(f,witness);
                if(victim!=null&&actual!=null)check(victim.getInt("hp")==actual.getInt("hp")&&victim.getInt("cell")==actual.getInt("cell"),
                        "same visible native selected victim state");
                if(seenWitness!=null&&outside!=null)check(seenWitness.getInt("hp")==outside.getInt("hp")&&seenWitness.getInt("cell")==outside.getInt("cell"),
                        "same visible native outside witness state");
                check(player(f,seat).getInt("hp")==player(hf,seat).getInt("hp")&&player(f,seat).getInt("shield")==player(hf,seat).getInt("shield"),
                        "actual private owner shield/heal projected identically");
            }
            if(!"Blooming".equals(k))check(actual!=null,"actual native target remains visible");
            switch(k){
                case "Blazing":check(FeintNetworkSmoke.buff(actual,"Burning")&&actual.getInt("hp")<10000,"actual native Burning projection");break;
                case "Blocking":check(player(hf,seat).getInt("shield")>0,"actual native owner shield");break;
                case "Blooming":int terr=hf.get("terrain").getInt(c);check(terr==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.HIGH_GRASS||
                        terr==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.FURROWED_GRASS,"actual native grass projection");break;
                case "Chilling":check(FeintNetworkSmoke.buff(actual,"Chill"),"actual native chill projection");break;
                case "Elastic":check(actual.getInt("cell")!=c&&actual.getInt("hp")<10000,"actual native displacement");break;
                case "Shocking":case "Sweeping":check(outside!=null&&outside.getInt("hp")<10000&&actual.getInt("hp")==10000,"actual native outside-only attack");break;
                case "Vampiric":check(player(hf,seat).getInt("hp")>60,"actual native owner heal");break;
                case "Venomous":check(FeintNetworkSmoke.buff(actual,"Poison"),"actual native poison projection");break;
                case "Eldritch":check(outside!=null&&FeintNetworkSmoke.buff(outside,"Terror"),"actual native outside fear");break;
                case "PeerCrystal":check(actual.getInt("hp")<100&&actual.getInt("hp")>0&&outside!=null&&outside.getInt("hp")==10000,"actual native PvP target");break;
                case "Crystal":case "Primary":check(actual.getInt("hp")<10000,"actual native physical/magic damage");break;
                default:check(actual.getInt("hp")==10000,"native unused tracker does not fabricate direct hit");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1];String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<Float> delay=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-unstable-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalUnstablePoolSmoke.fixture(r,seat,k);
                        delay.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalDisplacementSmoke.delay(r,seat));
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalUnstablePoolSmoke.selectionState(r.party.heroes()[seat],k);
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"elemental-unstable-native-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                    int target=player(h.f(),seat).getInt("cell")+1;
                    if("PeerCrystal".equals(k)){
                        await(()->stable(a,b),a,b);
                        long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"single vote cannot activate FF");
                        long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                        await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                    }
                    cast(a,b,seat,target,k,delay.get());
                    await(()->stable(a,b),a,b);
                    int hp=player(h.f(),seat).getInt("hp"),shield=player(h.f(),seat).getInt("shield"),peerHP=player(h.f(),1-seat).getInt("hp");
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                        check(back.f().getInt("armorAbility")==2&&player(back.f(),seat).getInt("hp")==hp
                                &&player(back.f(),seat).getInt("shield")==shield&&player(back.f(),1-seat).getInt("hp")==peerHP,"native actual owner and peer state after authenticated reconnect");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"authority stopped "+failure.get());
            System.out.println("PASS real TCP ElementalStrike original Unstable "+k+" actual pool selection seat "+seat);
        }
    }

    public static final class ElementalWondrousAreaNetworkSmoke {
        static JsonValue byId(JsonValue f,int id){return ElementalDisplacementNetworkSmoke.byId(f,id);}
        static boolean hazard(JsonValue f,int cell,String k){
            int bit=k.equals("GasConfusion")?2097152:k.equals("GasToxic")?4:8;JsonValue cells=f.get("hazards");
            for(int i=0;i<cells.size;i+=2)if(cells.getInt(i)==cell&&(cells.getInt(i+1)&bit)!=0)return true;
            return false;
        }
        static void cast(Remote a,Remote b,int seat,int target,String k,float delay)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
            int cell=target+1,ownerId=player(h.f(),seat).getInt("id"),original=player(h.f(),seat).getInt("cell");
            boolean consent=k.equals("PositivePeerHex");
            int victimId=consent?player(h.f(),1-seat).getInt("id"):ElementalStrikeNetworkSmoke.enemy(h.f(),cell).getInt("id");
            int witnessId=ElementalStrikeNetworkSmoke.enemy(h.f(),cell-3).getInt("id");
            float charge=h.f().getFloat("armorCharge"),own=player(h.f(),seat).getFloat("nextTime"),peer=player(p.f(),1-seat).getFloat("nextTime");
            if(k.endsWith("Unsupported")){
                long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
                await(()->h.rejected(seq)||h.ack(seq,false),a,b);await(()->stable(a,b),a,b);
                check(Math.abs(h.f().getFloat("armorCharge")-charge)<.002f&&Math.abs(player(h.f(),seat).getFloat("nextTime")-own)<.002f
                        &&h.event(ownerId,"TARGET_ARMOR_ABILITY",rev)==null&&p.event(ownerId,"TARGET_ARMOR_ABILITY",rev)==null,
                        "unadapted original native selection refused without charging/time/action event");return;
            }
            long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
            await(()->h.event(ownerId,"TARGET_ARMOR_ABILITY",rev)!=null&&p.event(ownerId,"TARGET_ARMOR_ABILITY",rev)!=null,a,b);
            JsonValue e=h.event(ownerId,"TARGET_ARMOR_ABILITY",rev),otherEvent=p.event(ownerId,"TARGET_ARMOR_ABILITY",rev);
            long id=e.getLong("actionId");
            check(id==otherEvent.getLong("actionId")&&e.getLong("inputSequence")==seq&&otherEvent.getLong("inputSequence")==-1
                    &&e.getInt("from")==original&&otherEvent.getInt("from")==original&&e.getInt("to")==otherEvent.getInt("to"),
                    "native shared event exact origin, landing and personal sequence");
            JsonValue hf=FeintNetworkSmoke.actionFrame(h,id),pf=FeintNetworkSmoke.actionFrame(p,id);
            check(e.getInt("to")==player(hf,seat).getInt("cell")
                    &&(k.equals("TeleportOwner")?e.getInt("to")!=original:e.getInt("to")==original),
                    "native caster teleport preserves actual visible landing in shared event");
            check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.002f,"one original native charge");
            JsonValue observed=consent?player(hf,1-seat):byId(hf,victimId),outside=byId(hf,witnessId);
            for(JsonValue f:new JsonValue[]{hf,pf}){
                JsonValue hero=player(f,seat),other=player(f,1-seat),victim=consent?other:byId(f,victimId),witness=byId(f,witnessId);
                check(Math.abs(hero.getFloat("nextTime")-own-delay)<.004f&&Math.abs(other.getFloat("nextTime")-peer)<.002f
                        &&other.getInt("hp")==100,"exact native owner time, independently protected peer");
                check(hero.getInt("hp")==player(hf,seat).getInt("hp")&&hero.getInt("cell")==player(hf,seat).getInt("cell"),
                        "same actual owner state both clients");
                if(observed!=null&&victim!=null)check(observed.getInt("hp")==victim.getInt("hp")&&observed.getInt("cell")==victim.getInt("cell"),
                        "same native currently visible recipient state");
                if(outside!=null&&witness!=null)check(outside.getInt("hp")==witness.getInt("hp"),"same actual outside witness state");
                switch(k){
                    case "GasConfusion":case "GasToxic":case "GasParalytic":check(hazard(f,cell,k),"native gas hazard projected on both clients");break;
                    case "TeleportTarget":check(victim==null||victim.getInt("cell")!=cell,"native moved target outside original cell, no hidden destination leak");break;
                    case "TeleportOwner":check(hero.getInt("cell")!=original,"actual native caster teleport");break;
                    case "SelfOoze":case "PositiveSelfOoze":
                        check(FeintNetworkSmoke.buff(hero,"Ooze")==k.equals("SelfOoze")&&!FeintNetworkSmoke.buff(other,"Ooze")
                                &&witness!=null&&FeintNetworkSmoke.buff(witness,"Ooze"),"original caster-neighbour Ooze, peer default safe");break;
                    case "HealthTarget":check(hero.getInt("hp")>60&&victim!=null&&victim.getInt("hp")<480,"native actual owner heal and target damage");break;
                    case "HealthOwner":check(hero.getInt("hp")<60&&victim!=null&&victim.getInt("hp")>480,"original reciprocal self damage and target heal");break;
                    case "Levitate":check(victim!=null&&FeintNetworkSmoke.buff(victim,"Levitation")&&!FeintNetworkSmoke.buff(hero,"Levitation"),"native target flight");break;
                    case "PositiveLevitate":check(FeintNetworkSmoke.buff(hero,"Levitation")&&victim!=null&&!FeintNetworkSmoke.buff(victim,"Levitation"),"native personal positive flight");break;
                    case "MassInvuln":check(FeintNetworkSmoke.buff(hero,"Invulnerability")&&FeintNetworkSmoke.buff(other,"Invulnerability")
                            &&FeintNetworkSmoke.buff(hero,"Bless")&&FeintNetworkSmoke.buff(other,"Bless"),"native mass beneficial effects for both");break;
                    case "PositiveAlarm":
                        check(FeintNetworkSmoke.buff(hero,"ChallengeArena")&&!FeintNetworkSmoke.buff(other,"ChallengeArena"),
                                "original positive arena is personal");
                        JsonValue arenaCells=f.get("challengeArenas");boolean visibleArena=false;
                        for(int i=0;i<arenaCells.size;i+=2){check(arenaCells.getInt(i+1)==1<<seat,"actual owner arena mask");if(arenaCells.getInt(i)==original)visibleArena=true;}
                        check(visibleArena,"actual native arena position visible to both");break;
                    case "PositivePeerHex":check(FeintNetworkSmoke.buff(other,"Hex")&&!FeintNetworkSmoke.buff(hero,"Hex"),"actual native Hex on expressly consented peer");break;
                    case "PositiveHex":check(victim!=null&&FeintNetworkSmoke.buff(victim,"Hex")&&!FeintNetworkSmoke.buff(hero,"Hex")
                            &&!FeintNetworkSmoke.buff(other,"Hex"),"native positive-only Hex");break;
                    default:check(victim!=null&&victim.getInt("hp")==480&&hero.getInt("hp")==60,"no fictitious native damage");
                }
            }
            if(k.equals("SpawnRegrowth")){
                // Original cloud becomes native rooting/terrain; no
                // fabricated hazard bit is needed for this existing visual domain.
                await(()->stable(a,b),a,b);
                for(int i=0;;i++){
                    JsonValue v=byId(h.f(),victimId);
                    if(v!=null&&FeintNetworkSmoke.buff(v,"Roots"))break;
                    check(i<12,"native regrowth blob pulse");ElementalFlameNetworkSmoke.waitTurn(a,b);
                }
                await(()->stable(a,b),a,b);
                check(FeintNetworkSmoke.buff(byId(h.f(),victimId),"Roots")&&FeintNetworkSmoke.buff(byId(p.f(),victimId),"Roots")
                        &&!FeintNetworkSmoke.buff(player(h.f(),1-seat),"Roots"),"actual deferred native roots replicated, peer protected");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1];String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<Float> delay=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-wondrous-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousAreaSmoke.fixture(r,seat,k);
                        delay.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalDisplacementSmoke.delay(r,seat));
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"elemental-wondrous-native-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native curse fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                    int target=player(h.f(),seat).getInt("cell")+1;
                    if(k.equals("PositivePeerHex")){
                        await(()->stable(a,b),a,b);long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"one vote cannot enable PvP");
                        long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                    }
                    cast(a,b,seat,target,k,delay.get());await(()->stable(a,b),a,b);
                    int hp=player(h.f(),seat).getInt("hp"),pos=player(h.f(),seat).getInt("cell");float charge=h.f().getFloat("armorCharge");
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                        check(back.f().getInt("armorAbility")==2&&player(back.f(),seat).getInt("hp")==hp
                                &&player(back.f(),seat).getInt("cell")==pos&&Math.abs(back.f().getFloat("armorCharge")-charge)<.002f,
                                "actual owner state after authenticated reconnect");
                        if(k.equals("PositiveAlarm"))check(FeintNetworkSmoke.buff(player(back.f(),seat),"ChallengeArena")
                                &&!FeintNetworkSmoke.buff(player(back.f(),1-seat),"ChallengeArena"),"personal arena after reconnect");
                        if(k.equals("PositivePeerHex"))check(FeintNetworkSmoke.buff(player(back.f(),1-seat),"Hex"),
                                "consented native peer status after authenticated reconnect");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"authority stopped "+failure.get());
            System.out.println("PASS real TCP ElementalStrike original Wondrous "+k+" native selected area effect seat "+seat);
        }
    }

    public static final class ElementalWondrousImpactNetworkSmoke {
        static JsonValue byId(JsonValue f,int id){return ElementalDisplacementNetworkSmoke.byId(f,id);}
        static boolean explosion(String k){return k.contains("Explosion");}
        static boolean lightning(String k){return k.contains("Lightning");}
        static boolean flock(String k){return k.contains("SummonSheep");}
        static boolean unsafe(String k){return k.endsWith("Unsafe");}
        static boolean consent(String k){return k.endsWith("Peer");}
        static boolean positive(String k){return k.startsWith("Positive");}
        static boolean buff(JsonValue c,String name){return FeintNetworkSmoke.buff(c,name);}
        static void cast(Remote a,Remote b,int seat,int target,String k,float delay,int victimCell,int expectedSheep)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
            JsonValue prior=h.f();int c=target+1,loot=victimCell+1;
            int victim=ElementalStrikeNetworkSmoke.enemy(prior,victimCell).getInt("id"),witness=ElementalStrikeNetworkSmoke.enemy(prior,c-3).getInt("id");
            int owner=player(prior,seat).getInt("id");float charge=prior.getFloat("armorCharge"),own=player(prior,seat).getFloat("nextTime"),
                    peer=player(p.f(),1-seat).getFloat("nextTime");
            int ownLoot=ElementalLootNetworkSmoke.loot(prior,loot);
            if(unsafe(k)){
                long rev=prior.getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
                await(()->h.ack(seq,false)||h.rejected(seq),a,b);await(()->stable(a,b),a,b);
                for(JsonValue f:new JsonValue[]{h.f(),p.f()}){
                    check(Math.abs(player(f,seat).getFloat("nextTime")-own)<.004f&&Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f
                            &&player(f,seat).getInt("hp")==60&&player(f,1-seat).getInt("hp")==100
                            &&byId(f,victim).getInt("hp")==480&&byId(f,witness).getInt("hp")==500
                            &&CoopWandNetworkSmoke.CursedGrowthNetworkSmoke.sheep(f).isEmpty(),
                            "actual unsafe native selected impact rejects before any shared mutation");
                }
                check(Math.abs(h.f().getFloat("armorCharge")-charge)<.002f&&
                        h.f().get("terrain").getInt(loot)==prior.get("terrain").getInt(loot)
                        &&ElementalLootNetworkSmoke.loot(h.f(),loot)==ownLoot
                        &&h.event(owner,"TARGET_ARMOR_ABILITY",rev)==null&&p.event(owner,"TARGET_ARMOR_ABILITY",rev)==null,
                        "no actual charge/terrain/heap or action receipt after rejection");
                return;
            }
            long id=ElementalDotNetworkSmoke.cast(a,b,seat,target);
            JsonValue hf=FeintNetworkSmoke.actionFrame(h,id),pf=FeintNetworkSmoke.actionFrame(p,id);
            check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.002f,"actual native one charge");
            for(JsonValue f:new JsonValue[]{hf,pf}){
                JsonValue hero=player(f,seat),partner=player(f,1-seat),victimRow=byId(f,victim),outside=byId(f,witness);
                check(Math.abs(hero.getFloat("nextTime")-own-delay)<.004f&&Math.abs(partner.getFloat("nextTime")-peer)<.002f,
                        "real owner one attack delay and independent peer clock");
                check(victimRow!=null&&outside!=null&&victimRow.getInt("hp")==byId(hf,victim).getInt("hp")
                        &&outside.getInt("hp")==byId(hf,witness).getInt("hp")
                        &&hero.getInt("hp")==player(hf,seat).getInt("hp")&&partner.getInt("hp")==player(hf,1-seat).getInt("hp"),
                        "same actual native committed damage in both visibility-filtered views");
                if(explosion(k)){
                    check(victimRow.getInt("hp")<480&&outside.getInt("hp")==500&&hero.getInt("hp")==60
                            &&f.get("terrain").getInt(loot)!=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.HIGH_GRASS
                            &&ElementalLootNetworkSmoke.loot(f,loot)<ownLoot&&ElementalLootNetworkSmoke.loot(f,loot)>0,
                            "actual original blast and destructible terrain/heap in both views");
                    check(consent(k)?partner.getInt("hp")<100:partner.getInt("hp")==100,"real consented collateral peer or default protection");
                }else if(lightning(k)){
                    check(victimRow.getInt("hp")<480&&outside.getInt("hp")<500&&buff(victimRow,"Paralysis")&&buff(outside,"Paralysis"),
                            "native both neighborhoods cause actual electrical damage and paralysis");
                    check(buff(hero,"Recharging")&&buff(partner,"Recharging"),"real beneficial recharge on both players");
                    check(positive(k)?hero.getInt("hp")==60&&!buff(hero,"Paralysis"):hero.getInt("hp")<60&&buff(hero,"Paralysis"),
                            "native positive-only ally exclusion versus negative self harm");
                    check(consent(k)?partner.getInt("hp")<100&&buff(partner,"Paralysis"):partner.getInt("hp")==100&&!buff(partner,"Paralysis"),
                            "actual bilateral collateral lightning consent");
                }else{
                    java.util.Map<Integer,Integer> sheep=CoopWandNetworkSmoke.CursedGrowthNetworkSmoke.sheep(f);
                    check(expectedSheep>10&&sheep.size()==expectedSheep&&sheep.equals(CoopWandNetworkSmoke.CursedGrowthNetworkSmoke.sheep(hf))
                            &&victimRow.getInt("hp")==480&&outside.getInt("hp")==500&&hero.getInt("hp")==60&&partner.getInt("hp")==100,
                            "entire actual neutral native flock visible to both, no fictitious damage");
                }
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1];String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<Float> delay=new AtomicReference<>();
            AtomicReference<Integer> cell=new AtomicReference<>(),expected=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-wondrous-impact-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        int c=com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousImpactSmoke.fixture(r,seat,k);
                        delay.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousImpactSmoke.delay(r,seat));
                        cell.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousImpactSmoke.victimCell(k,c,r.floor.width()));
                        if(flock(k)&&!unsafe(k)){
                            com.watabou.utils.PathFinder.buildDistanceMap(cell.get(),com.watabou.utils.BArray.not(r.floor.solid,null),2);
                            int n=0;for(int i=0;i<r.floor.length();i++)if(com.watabou.utils.PathFinder.distance[i]<Integer.MAX_VALUE
                                    &&r.floor.insideMap(i)&&com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(i)==null&&!r.floor.pit[i])n++;
                            expected.set(n);
                        }else expected.set(0);
                        ready.countDown();server.serve(r);
                        if(flock(k)&&!unsafe(k))for(com.shatteredpixel.shatteredpixeldungeon.actors.Char ch:com.shatteredpixel.shatteredpixeldungeon.actors.Actor.chars())
                            check(!(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep),"actual native flock expired at authority");
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"native-wondrous-impact-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native impact fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                    int target=player(h.f(),seat).getInt("cell")+1;
                    if(consent(k)){
                        await(()->stable(a,b),a,b);long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"single vote cannot enable collateral damage");
                        long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                        await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                    }
                    cast(a,b,seat,target,k,delay.get(),cell.get(),expected.get());
                    await(()->stable(a,b),a,b);
                    int hp=player(h.f(),seat).getInt("hp"),partner=player(h.f(),1-seat).getInt("hp");
                    float charge=h.f().getFloat("armorCharge");
                    if(flock(k)&&!unsafe(k)){
                        for(int i=0;!CoopWandNetworkSmoke.CursedGrowthNetworkSmoke.sheep(a.f()).isEmpty()
                                ||!CoopWandNetworkSmoke.CursedGrowthNetworkSmoke.sheep(b.f()).isEmpty();i++){
                            check(i<40,"actual native flock eventually expires");ElementalFlameNetworkSmoke.waitTurn(a,b);
                        }
                        await(()->stable(a,b),a,b);
                        hp=player(h.f(),seat).getInt("hp");partner=player(h.f(),1-seat).getInt("hp");charge=h.f().getFloat("armorCharge");
                    }
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                        check(back.f().getInt("armorAbility")==2&&player(back.f(),seat).getInt("hp")==hp
                                &&player(back.f(),1-seat).getInt("hp")==partner&&Math.abs(back.f().getFloat("armorCharge")-charge)<.002f,
                                "actual native impact/owner state across authenticated reconnect");
                        if(flock(k))check(CoopWandNetworkSmoke.CursedGrowthNetworkSmoke.sheep(back.f()).isEmpty(),"no phantom sheep after actual expiry/rejection");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"native impact authority stopped "+failure.get());
            System.out.println("PASS real TCP Wondrous "+k+" original null-origin effect seat "+seat);
        }
    }

    public static final class ElementalWondrousTemperatureNetworkSmoke {
        static JsonValue byId(JsonValue f,int id){return ElementalDisplacementNetworkSmoke.byId(f,id);}
        static boolean water(String k){return k.contains("Geyser");}
        static boolean fire(String k){return k.contains("FireBall");}
        static boolean burnTarget(String k){return !k.contains("FreezeTarget");}
        static boolean positive(String k){return k.startsWith("Positive");}
        static boolean unsafe(String k){return k.endsWith("Unsafe");}
        static boolean consent(String k){return k.endsWith("Peer");}
        static boolean buff(JsonValue c,String name){return FeintNetworkSmoke.buff(c,name);}
        static void cast(Remote a,Remote b,int seat,int target,String k,float delay,int victimCell,int grass,int image)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
            JsonValue prior=h.f();int c=target+1;
            int victim=ElementalStrikeNetworkSmoke.enemy(prior,victimCell).getInt("id"),witness=ElementalStrikeNetworkSmoke.enemy(prior,c-3).getInt("id");
            int owner=player(prior,seat).getInt("id"),peerPos=player(prior,1-seat).getInt("cell");
            int oldHero=player(prior,seat).getInt("cell");
            float charge=prior.getFloat("armorCharge"),own=player(prior,seat).getFloat("nextTime"),peer=player(p.f(),1-seat).getFloat("nextTime");
            int ownQty=image>=0?ElementalIceNetworkSmoke.qty(h,image):0;
            int peerQty=image>=0?ElementalIceNetworkSmoke.qty(p,image):0;
            if(unsafe(k)){
                long rev=prior.getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
                await(()->h.ack(seq,false)||h.rejected(seq),a,b);await(()->stable(a,b),a,b);
                for(JsonValue f:new JsonValue[]{h.f(),p.f()}){
                    check(Math.abs(player(f,seat).getFloat("nextTime")-own)<.004f&&Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f
                            &&player(f,seat).getInt("hp")==60&&player(f,1-seat).getInt("hp")==100
                            &&byId(f,victim).getInt("hp")==480&&byId(f,victim).getInt("cell")==victimCell
                            &&byId(f,witness).getInt("hp")==500,"actual unsafe selected effect rejected before shared mutation");
                }
                check(Math.abs(h.f().getFloat("armorCharge")-charge)<.002f
                        &&h.f().get("terrain").getInt(grass)==prior.get("terrain").getInt(grass)
                        &&(image<0||ElementalIceNetworkSmoke.qty(h,image)==ownQty&&ElementalIceNetworkSmoke.qty(p,image)==peerQty)
                        &&h.event(owner,"TARGET_ARMOR_ABILITY",rev)==null&&p.event(owner,"TARGET_ARMOR_ABILITY",rev)==null,
                        "no actual charge, terrain, inventory or action receipt on refusal");
                return;
            }
            long action=ElementalDotNetworkSmoke.cast(a,b,seat,target);
            JsonValue hf=FeintNetworkSmoke.actionFrame(h,action),pf=FeintNetworkSmoke.actionFrame(p,action);
            check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.002f,"actual one original charge");
            for(JsonValue f:new JsonValue[]{hf,pf}){
                JsonValue hero=player(f,seat),partner=player(f,1-seat),row=byId(f,victim),outside=byId(f,witness);
                check(Math.abs(hero.getFloat("nextTime")-own-delay)<.004f&&Math.abs(partner.getFloat("nextTime")-peer)<.002f,
                        "actual owner one native attack delay and independent peer");
                check(row!=null&&outside!=null&&row.getInt("hp")==byId(hf,victim).getInt("hp")
                        &&row.getInt("cell")==byId(hf,victim).getInt("cell")&&outside.getInt("hp")==byId(hf,witness).getInt("hp"),
                        "same native actor damage/movement exact committed frames");
                if(water(k)){
                    check(row.getInt("cell")==victimCell+2&&f.get("terrain").getInt(victimCell)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER
                            &&f.get("terrain").getInt(grass)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER&&
                            !ElementalFlameNetworkSmoke.hazard(f,grass,"Blazing")&&!buff(row,"Burning")&&!buff(partner,"Burning"),
                            "actual center's two-cell east push, water conversion, fire and burning cleared in both frames");
                    check(consent(k)?partner.getInt("cell")!=peerPos:partner.getInt("cell")==peerPos,"real peer knockback policy");
                    check(hero.getInt("hp")==60&&row.getInt("hp")==480
                            &&(consent(k)?partner.getInt("hp")>=96&&partner.getInt("hp")<=98&&buff(partner,"Paralysis"):partner.getInt("hp")==100),
                            "native only consented peer wall collision causes actual injury and paralysis");
                }else if(fire(k)){
                    check(row.getInt("hp")<480&&buff(row,"Burning")&&ElementalFlameNetworkSmoke.hazard(f,grass,"Blazing")
                            &&!ElementalFlameNetworkSmoke.hazard(f,grass+1,"Blazing"),
                            "actual native radial burn/damage and initial Fire terrain");
                    check(positive(k)?hero.getInt("hp")==60&&!buff(hero,"Burning")&&!ElementalFlameNetworkSmoke.hazard(f,oldHero,"Blazing"):
                            hero.getInt("hp")<60&&buff(hero,"Burning")&&ElementalFlameNetworkSmoke.hazard(f,oldHero,"Blazing"),
                            "actual positive initial allied-cell exclusion versus negative self fire");
                    check(consent(k)&&!positive(k)?partner.getInt("hp")<100&&buff(partner,"Burning"):partner.getInt("hp")==100&&!buff(partner,"Burning"),
                            "actual peer collateral consent and native positive exclusion");
                }else{
                    check(row.getInt("hp")==480&&hero.getInt("hp")==60&&partner.getInt("hp")==100,"reciprocal status not synthetic damage");
                    check(burnTarget(k)?buff(row,"Burning")&&!buff(row,"Frost"):buff(row,"Frost")&&!buff(row,"Burning"),
                            "actual native target temperature coin");
                    check(positive(k)?!buff(hero,"Frost")&&!buff(hero,"Burning"):
                            burnTarget(k)?buff(hero,"Frost")&&!buff(hero,"Burning"):buff(hero,"Burning")&&!buff(hero,"Frost"),
                            "exact native positive exclusion and negative reciprocal caster status");
                }
            }
            if(!fire(k)&&!water(k)){
                await(()->stable(a,b),a,b);
                check(ElementalIceNetworkSmoke.qty(h,image)==ownQty-(!positive(k)&&burnTarget(k)?1:0)
                        &&ElementalIceNetworkSmoke.qty(p,image)==peerQty,"actual private native freeze inventory mutation only owner");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<Float> delay=new AtomicReference<>();
            AtomicReference<Integer> cell=new AtomicReference<>(),grass=new AtomicReference<>(),image=new AtomicReference<>(-1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-wondrous-temperature-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        int c=com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousTemperatureSmoke.fixture(r,seat,k),w=r.floor.width();
                        cell.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousTemperatureSmoke.victimCell(k,c,w));
                        grass.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousTemperatureSmoke.grass(k,c,w));
                        com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero h=r.party.heroes()[seat];delay.set(h.attackDelay());
                        if(!fire(k)&&!water(k))for(com.shatteredpixel.shatteredpixeldungeon.items.Item it:h.belongings.backpack.items)
                            if(it.getClass()==(unsafe(k)?com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfParalyticGas.class:
                                    com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing.class))image.set(it.image());
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"native-wondrous-temperature-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native temperature fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                    int target=player(h.f(),seat).getInt("cell")+1;
                    if(consent(k)){
                        await(()->stable(a,b),a,b);long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"one vote cannot enable collateral damage");
                        long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                        await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                    }
                    cast(a,b,seat,target,k,delay.get(),cell.get(),grass.get(),image.get());
                    await(()->stable(a,b),a,b);
                    int hp=player(h.f(),seat).getInt("hp"),partner=player(h.f(),1-seat).getInt("hp"),terrain=h.f().get("terrain").getInt(grass.get());
                    float charge=h.f().getFloat("armorCharge");
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                        check(back.f().getInt("armorAbility")==2&&player(back.f(),seat).getInt("hp")==hp
                                &&player(back.f(),1-seat).getInt("hp")==partner&&Math.abs(back.f().getFloat("armorCharge")-charge)<.002f
                                &&back.f().get("terrain").getInt(grass.get())==terrain,"actual native status and terrain across authenticated reconnect");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"native temperature authority stopped "+failure.get());
            System.out.println("PASS real TCP Wondrous "+k+" original null-origin temperature seat "+seat);
        }
    }

    public static final class ElementalWondrousIdentityNetworkSmoke {
        static boolean sheep(String k){return k.contains("SheepPolymorph");}
        static boolean colors(String k){return k.contains("ConeOfColors");}
        static boolean disguise(String k){return k.contains("HeroShapeShift");}
        static boolean unsafe(String k){return k.contains("Unsafe");}
        static boolean peer(String k){return k.endsWith("Peer");}
        static boolean positive(String k){return k.startsWith("Positive");}
        static boolean buff(JsonValue c,String name){return FeintNetworkSmoke.buff(c,name);}
        static JsonValue byId(JsonValue f,int id){return ElementalDisplacementNetworkSmoke.byId(f,id);}
        static String status(String k){return com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousIdentitySmoke.status(k);}
        static void cast(Remote a,Remote b,int seat,int target,String k,float delay,int bottleImage)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
            JsonValue prior=h.f();int c=target+1,owner=player(prior,seat).getInt("id");
            int victim=peer(k)?player(prior,1-seat).getInt("id"):ElementalStrikeNetworkSmoke.enemy(prior,c).getInt("id");
            int witness=ElementalStrikeNetworkSmoke.enemy(prior,c-3).getInt("id");
            float charge=prior.getFloat("armorCharge"),ownTime=player(prior,seat).getFloat("nextTime"),peerTime=player(p.f(),1-seat).getFloat("nextTime");
            int hp=peer(k)?100:480,qty=bottleImage<0?0:ElementalIceNetworkSmoke.qty(p,bottleImage);
            if(unsafe(k)){
                long rev=prior.getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
                await(()->h.ack(seq,false)||h.rejected(seq),a,b);await(()->stable(a,b),a,b);
                for(JsonValue f:new JsonValue[]{h.f(),p.f()}){
                    check(Math.abs(player(f,seat).getFloat("nextTime")-ownTime)<.004f&&Math.abs(player(f,1-seat).getFloat("nextTime")-peerTime)<.002f
                            &&player(f,seat).getInt("hp")==60&&byId(f,victim).getInt("hp")==hp&&byId(f,witness).getInt("hp")==500
                            &&CoopWandNetworkSmoke.CursedGrowthNetworkSmoke.sheep(f).isEmpty(),"actual unsafe selected effect rejects without world mutation");
                }
                check(Math.abs(h.f().getFloat("armorCharge")-charge)<.002f&&(bottleImage<0||ElementalIceNetworkSmoke.qty(p,bottleImage)==qty)
                        &&h.event(owner,"TARGET_ARMOR_ABILITY",rev)==null&&p.event(owner,"TARGET_ARMOR_ABILITY",rev)==null,
                        "actual unsafe no debit, inventory loss or action receipt");
                return;
            }
            long action=ElementalDotNetworkSmoke.cast(a,b,seat,target);
            JsonValue hf=FeintNetworkSmoke.actionFrame(h,action),pf=FeintNetworkSmoke.actionFrame(p,action);
            check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.002f,"single actual native charge");
            for(JsonValue f:new JsonValue[]{hf,pf}){
                JsonValue hero=player(f,seat),partner=player(f,1-seat),row=byId(f,victim),outside=byId(f,witness);
                check(Math.abs(hero.getFloat("nextTime")-ownTime-delay)<.004f&&Math.abs(partner.getFloat("nextTime")-peerTime)<.002f
                        &&hero.getInt("hp")==60&&outside.getInt("hp")==500,"one actual native time, no extra physical cone damage");
                if(sheep(k)){
                    java.util.Map<Integer,Integer> replacements=CoopWandNetworkSmoke.CursedGrowthNetworkSmoke.sheep(f);
                    check(row==null&&replacements.size()==1&&replacements.containsValue(c)
                            &&replacements.equals(CoopWandNetworkSmoke.CursedGrowthNetworkSmoke.sheep(hf))&&partner.getInt("hp")==100,
                            "actual native replacement identity/cell in both exact committed frames");
                }else if(colors(k)){
                    boolean affect=!peer(k)||!positive(k);
                    check(row!=null&&row.getInt("hp")==byId(hf,victim).getInt("hp")
                            &&(affect?row.getInt("hp")<hp&&buff(row,status(k)):row.getInt("hp")==hp&&!buff(row,status(k))),
                            "actual same native selected color/damage/status or original positive ally exclusion");
                    for(String other:new String[]{"Burning","Frost","Poison","Ooze","Paralysis"})if(!other.equals(status(k)))check(!buff(row,other),"no other color substituted");
                }else if(disguise(k)){
                    String face=hero.getString("appearanceClass");
                    HeroClass cls=HeroClass.valueOf(face);
                    check("DUELIST".equals(hero.getString("type"))&&cls!=HeroClass.DUELIST&&cls!=HeroClass.RATKING
                            &&hero.getInt("appearanceSkin")>=0&&hero.getInt("appearanceSkin")<cls.getSkinNums()
                            &&!hero.getBoolean("appearanceMagicGirl")&&buff(hero,"HeroDisguise")&&
                            face.equals(player(hf,seat).getString("appearanceClass"))&&hero.getInt("appearanceSkin")==player(hf,seat).getInt("appearanceSkin")
                            &&partner.getString("appearanceClass",null)==null&&"WARRIOR".equals(partner.getString("type"))
                            &&row.getInt("hp")==480&&partner.getInt("hp")==100,
                            "same actual cosmetic appearance only, real two-seat classes and owner abilities intact");
                }else{
                    check(row.getInt("hp")==480&&partner.getInt("hp")==100&&!buff(hero,"HeroDisguise")
                            &&CoopWandNetworkSmoke.CursedGrowthNetworkSmoke.sheep(f).isEmpty(),
                            "actual multiplayer faux crash cosmetic no-op leaves shared world unchanged");
                }
            }
            if(bottleImage>=0){
                await(()->stable(a,b),a,b);
                check(ElementalIceNetworkSmoke.qty(p,bottleImage)==qty-(peer(k)&&!positive(k)&&"Frost".equals(status(k))?1:0),
                        "actual private consented native Frost loss exactly one bottle");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<Float> delay=new AtomicReference<>();
            AtomicReference<Integer> image=new AtomicReference<>(-1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-wondrous-identity-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousIdentitySmoke.fixture(r,seat,k);
                        delay.set(r.party.heroes()[seat].attackDelay());
                        if(peer(k))for(com.shatteredpixel.shatteredpixeldungeon.items.Item it:r.party.heroes()[1-seat].belongings.backpack.items)
                            if(it.getClass()==(unsafe(k)?com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfParalyticGas.class:
                                    com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing.class))image.set(it.image());
                        ready.countDown();server.serve(r);
                        if(sheep(k)&&!unsafe(k))for(Char ch:Actor.chars())check(!(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep),"actual native replacement expired on authority");
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"native-wondrous-identity-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native identity fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                    int target=player(h.f(),seat).getInt("cell")+1;
                    if(peer(k)){
                        await(()->stable(a,b),a,b);long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"one vote cannot authorize harm");
                        long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                        await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                    }
                    cast(a,b,seat,target,k,delay.get(),image.get());
                    if(sheep(k)&&!unsafe(k))for(int i=0;!CoopWandNetworkSmoke.CursedGrowthNetworkSmoke.sheep(a.f()).isEmpty()
                            ||!CoopWandNetworkSmoke.CursedGrowthNetworkSmoke.sheep(b.f()).isEmpty();i++){
                        check(i<60,"actual native replacement expiry");ElementalFlameNetworkSmoke.waitTurn(a,b);
                    }
                    await(()->stable(a,b),a,b);
                    int hp=player(h.f(),seat).getInt("hp"),partner=player(h.f(),1-seat).getInt("hp");
                    String face=player(h.f(),seat).getString("appearanceClass",null);int skin=player(h.f(),seat).getInt("appearanceSkin",0);
                    float charge=h.f().getFloat("armorCharge");
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                        check(back.f().getInt("armorAbility")==2&&player(back.f(),seat).getInt("hp")==hp
                                &&player(back.f(),1-seat).getInt("hp")==partner&&Math.abs(back.f().getFloat("armorCharge")-charge)<.002f
                                &&java.util.Objects.equals(face,player(back.f(),seat).getString("appearanceClass",null))
                                &&player(back.f(),seat).getInt("appearanceSkin",0)==skin
                                &&"DUELIST".equals(player(back.f(),seat).getString("type")),"actual authenticated reconnect preserves appearance and true class");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"native identity authority stopped "+failure.get());
            System.out.println("PASS real TCP Wondrous "+k+" original null-origin identity seat "+seat);
        }
    }


    public static final class ElementalWondrousSpawnNetworkSmoke {
        static boolean area(String k){return com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousSpawnSmoke.areaKind(k);}
        static boolean plant(String k){return com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousSpawnSmoke.plant(k);}
        static boolean positive(String k){return k.startsWith("Positive");}
        static boolean unsafe(String k){return k.endsWith("Unsafe");}
        static boolean consent(String k){return k.endsWith("Peer")||k.contains("BottleUnsafe");}
        static String hazard(String k){return com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousSpawnSmoke.hazard(k);}
        static int count(String k){return com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousSpawnSmoke.count(k);}
        static JsonValue byId(JsonValue f,int id){return ElementalDisplacementNetworkSmoke.byId(f,id);}
        static int plantImage(JsonValue f,int c){
            JsonValue cells=f.get("plants");for(int i=0;i<cells.size;i+=2)if(cells.getInt(i)==c)return cells.getInt(i+1);
            return -1;
        }
        static java.util.Map<Integer,Integer> spawns(JsonValue f,int[] initial,String k,int seat,int c,int w){
            java.util.TreeMap<Integer,Integer> out=new java.util.TreeMap<>();
            for(JsonValue e:f.get("entities")){
                int id=e.getInt("id"),cell=e.getInt("cell");
                if(e.getInt("slot",-1)>=0||java.util.Arrays.binarySearch(initial,id)>=0)continue;
                check(cell!=c&&Math.abs(cell%w-c%w)<=1&&Math.abs(cell/w-c/w)<=1,"actual native adjacent spawn");
                check(positive(k)?e.getString("type").equals("MirrorImage")&&e.getInt("summonOwnerSlot")==seat:
                        e.getString("alignment").equals("ENEMY")&&e.getInt("summonOwnerSlot")==-1,"actual native summon identity/owner");
                out.put(id,cell);
            }
            return out;
        }
        static void cast(Remote a,Remote b,int seat,int target,String k,int c,int w,int[] initial,float delay)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
            JsonValue prior=h.f();int owner=player(prior,seat).getInt("id"),victim=ElementalStrikeNetworkSmoke.enemy(prior,c).getInt("id");
            float charge=prior.getFloat("armorCharge"),own=player(prior,seat).getFloat("nextTime"),peer=player(p.f(),1-seat).getFloat("nextTime");
            if(unsafe(k)){
                long rev=prior.getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
                await(()->h.ack(seq,false)||h.rejected(seq),a,b);await(()->stable(a,b),a,b);
                for(JsonValue f:new JsonValue[]{h.f(),p.f()})check(Math.abs(player(f,seat).getFloat("nextTime")-own)<.004f
                        &&Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f&&byId(f,victim).getInt("hp")==480
                        &&spawns(f,initial,k,seat,c,w).isEmpty()&&plantImage(f,c)==plantImage(prior,c)
                        &&f.get("terrain").getInt(c)==prior.get("terrain").getInt(c)
                        &&!ElementalFlameNetworkSmoke.hazard(f,c,hazard(k)),"unsafe native full domain unchanged in both recipients");
                check(Math.abs(h.f().getFloat("armorCharge")-charge)<.002f&&h.event(owner,"TARGET_ARMOR_ABILITY",rev)==null
                        &&p.event(owner,"TARGET_ARMOR_ABILITY",rev)==null,"unsafe native no action receipt or charge");
                return;
            }
            long action=ElementalDotNetworkSmoke.cast(a,b,seat,target);JsonValue hf=FeintNetworkSmoke.actionFrame(h,action),pf=FeintNetworkSmoke.actionFrame(p,action);
            check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.002f,"single native debit");
            for(JsonValue f:new JsonValue[]{hf,pf}){
                check(Math.abs(player(f,seat).getFloat("nextTime")-own-delay)<.004f&&Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f
                        &&player(f,seat).getInt("hp")==60&&player(f,1-seat).getInt("hp")==100&&byId(f,victim).getInt("hp")==480,
                        "no instant native damage or secondary actor action");
                if(area(k)){
                    check(ElementalFlameNetworkSmoke.hazard(f,c,hazard(k))&&ElementalFlameNetworkSmoke.hazard(f,player(f,1-seat).getInt("cell"),hazard(k)),
                            "actual native selected trap hazard in both exact committed frames");
                }else if(plant(k)){
                    check(plantImage(f,c)==com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousSpawnSmoke.expectedPlantImage(k)
                            &&f.get("terrain").getInt(c)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.GRASS,"actual native selected plant sprite and grass both frames");
                }else{
                    java.util.Map<Integer,Integer> rows=spawns(f,initial,k,seat,c,w);
                    check(rows.size()==count(k)&&rows.equals(spawns(hf,initial,k,seat,c,w)),"same exact native spawn ids/cells/owner both committed frames");
                }
            }
            if(area(k)){
                await(()->stable(a,b),a,b);
                for(int i=0;!ElementalFlameNetworkSmoke.harmful(byId(h.f(),victim),hazard(k));i++){
                    check(i<30,"actual native delayed hazard");ElementalFlameNetworkSmoke.waitTurn(a,b);
                }
                for(JsonValue f:new JsonValue[]{h.f(),p.f()})
                    check(ElementalFlameNetworkSmoke.harmful(byId(f,victim),hazard(k))&&
                            (consent(k)?ElementalFlameNetworkSmoke.harmful(player(f,1-seat),hazard(k)):
                            !ElementalFlameNetworkSmoke.harmful(player(f,1-seat),hazard(k))&&player(f,1-seat).getInt("hp")==100),
                            "native hazard pulse obeys both-seat collateral consent");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<Float> delay=new AtomicReference<>();
            AtomicReference<Integer> width=new AtomicReference<>(), center=new AtomicReference<>();AtomicReference<int[]> initial=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-wondrous-spawn-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        center.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousSpawnSmoke.fixture(r,seat,k));
                        width.set(r.floor.width());initial.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousSpawnSmoke.ids(r));
                        delay.set(r.party.heroes()[seat].attackDelay());ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"native-wondrous-spawn-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native spawn fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);int target=player(h.f(),seat).getInt("cell")+1;
                    if(consent(k)){
                        await(()->stable(a,b),a,b);long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"one vote cannot enable collateral damage");
                        long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                    }
                    cast(a,b,seat,target,k,center.get(),width.get(),initial.get(),delay.get());
                    await(()->stable(a,b),a,b);
                    int ownHp=player(h.f(),seat).getInt("hp"),peerHp=player(h.f(),1-seat).getInt("hp");float charge=h.f().getFloat("armorCharge");
                    int pl=plantImage(h.f(),center.get());
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                        check(back.f().getInt("armorAbility")==2&&player(back.f(),seat).getInt("hp")==ownHp
                                &&player(back.f(),1-seat).getInt("hp")==peerHp&&Math.abs(back.f().getFloat("armorCharge")-charge)<.002f
                                &&plantImage(back.f(),center.get())==pl,"actual native area/plant/summon authenticated reconnect");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"native spawn authority stopped "+failure.get());
            System.out.println("PASS real TCP Wondrous "+k+" original null-origin spawn seat "+seat);
        }
    }

    public static final class ElementalWondrousEquipmentNetworkSmoke {
        static JsonValue equipped(JsonValue f,int slot){
            for(JsonValue row:f.get("inventory"))if(row.getInt("equippedSlot")==slot)return row;
            throw new AssertionError("actual equipped row "+slot);
        }
        static String gear(JsonValue f){
            String result="";
            for(int slot:new int[]{1,3}){JsonValue row=equipped(f,slot);result+=row.getInt("handle")+":"+row.getBoolean("cursed")+":"+row.getBoolean("curseKnown")+":"+row.getBoolean("unequipAllowed")+";";}
            return result;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            boolean unsafe=k.endsWith("Unsafe"),weapon=k.equals("ExistingWeapon");
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<Integer> center=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-wondrous-equipment-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        center.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousEquipmentSmoke.fixture(r,seat,k));
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}finally{ready.countDown();}
            },"wondrous-equipment-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                    JsonValue before=h.f();String own=gear(before),other=gear(p.f());
                    float charge=before.getFloat("armorCharge");int actor=player(before,seat).getInt("id");
                    long rev=before.getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,center.get()-1,0);
                    if(unsafe){
                        await(()->h.ack(seq,false)||h.rejected(seq),a,b);await(()->stable(a,b),a,b);
                        check(own.equals(gear(h.f()))&&other.equals(gear(p.f()))&&Math.abs(h.f().getFloat("armorCharge")-charge)<.002f
                                &&h.event(actor,"TARGET_ARMOR_ABILITY",rev)==null&&p.event(actor,"TARGET_ARMOR_ABILITY",rev)==null,"atomic refusal actual unsafe curse");
                    }else{
                        await(()->h.event(actor,"TARGET_ARMOR_ABILITY",rev)!=null&&p.event(actor,"TARGET_ARMOR_ABILITY",rev)!=null,a,b);
                        JsonValue ownEvent=h.event(actor,"TARGET_ARMOR_ABILITY",rev),peerEvent=p.event(actor,"TARGET_ARMOR_ABILITY",rev);
                        check(ownEvent.getLong("actionId")==peerEvent.getLong("actionId")&&ownEvent.getLong("inputSequence")==seq&&peerEvent.getLong("inputSequence")==-1,"same original action/owner sequence");
                        JsonValue f=FeintNetworkSmoke.actionFrame(h,ownEvent.getLong("actionId"));
                        JsonValue chosen=equipped(f,weapon?1:3),unchosen=equipped(f,weapon?3:1);
                        check(chosen.getBoolean("cursed")&&chosen.getBoolean("curseKnown")&&!chosen.getBoolean("unequipAllowed")&&!unchosen.getBoolean("cursed")
                                &&Math.abs(f.getFloat("armorCharge")-charge+25f)<.002f,"actual private native equipment curse");
                        await(()->stable(a,b),a,b);check(other.equals(gear(p.f())),"peer's physical gear unchanged");
                    }
                    String settled=gear(h.f());h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                        check(settled.equals(gear(back.f()))&&other.equals(gear(p.f())),"authenticated reconnect preserves both private gear states");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"native authority clean stop "+failure.get());
            System.out.println("PASS real TCP personal Wondrous equipment "+k+" seat "+seat);
        }
    }

    public static final class ElementalWondrousSelfNetworkSmoke {
        static boolean petrify(String k){return k.contains("Petrify");}
        static boolean unsafe(String k){return k.endsWith("Unsafe");}
        static boolean buff(JsonValue f,int seat){return FeintNetworkSmoke.buff(player(f,seat),"TimeStasis");}
        static JsonValue countdown(JsonValue f){
            JsonValue result=null;
            for(JsonValue status:f.get("selfBuffDetails"))if(status.getInt("icon")==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.TIME){
                check(result==null&&status.getString("mode").equals("NATIVE")&&!status.getString("description").contains("%s")
                        &&!status.getString("name").equals("状态")&&!status.getString("description").isEmpty()
                        &&Integer.parseInt(status.getString("metric"))==(int)Math.ceil(status.getFloat("turns")),"actual localized native countdown metric");
                result=status;
            }
            return result;
        }
        static void cast(Remote a,Remote b,int seat,int target,String k,float delay)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
            JsonValue prior=h.f();int owner=player(prior,seat).getInt("id"),old=player(prior,seat).getInt("cell");
            int partner=player(prior,1-seat).getInt("cell"),victim=ElementalStrikeNetworkSmoke.enemy(prior,target+1).getInt("id");
            int depth=prior.getInt("depth"),hunger=player(prior,seat).getInt("hunger"),peerHunger=player(prior,1-seat).getInt("hunger");
            float charge=prior.getFloat("armorCharge"),own=player(prior,seat).getFloat("nextTime"),peer=player(p.f(),1-seat).getFloat("nextTime");
            long rev=prior.getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
            if(unsafe(k)){
                await(()->h.ack(seq,false)||h.rejected(seq),a,b);await(()->stable(a,b),a,b);
                for(JsonValue f:new JsonValue[]{h.f(),p.f()})
                    check(f.getInt("depth")==depth&&player(f,seat).getInt("cell")==old&&player(f,1-seat).getInt("cell")==partner
                            &&Math.abs(player(f,seat).getFloat("nextTime")-own)<.004f&&Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f,
                            "actual unsupported native cross-floor never moves either seat or clocks");
                check(Math.abs(h.f().getFloat("armorCharge")-charge)<.002f&&h.event(owner,"TARGET_ARMOR_ABILITY",rev)==null
                        &&p.event(owner,"TARGET_ARMOR_ABILITY",rev)==null,"actual unsupported native cross-floor no debit/receipt");
                return;
            }
            await(()->h.event(owner,"TARGET_ARMOR_ABILITY",rev)!=null&&p.event(owner,"TARGET_ARMOR_ABILITY",rev)!=null,a,b);
            JsonValue e=h.event(owner,"TARGET_ARMOR_ABILITY",rev),other=p.event(owner,"TARGET_ARMOR_ABILITY",rev);
            long id=e.getLong("actionId");
            check(id==other.getLong("actionId")&&e.getLong("inputSequence")==seq&&other.getLong("inputSequence")==-1
                    &&e.getInt("from")==old&&other.getInt("from")==old&&e.getInt("to")==other.getInt("to"),
                    "actual shared native self action exact private sequence and landing");
            JsonValue hf=FeintNetworkSmoke.actionFrame(h,id),pf=FeintNetworkSmoke.actionFrame(p,id);
            check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.002f,"one actual native debit");
            for(JsonValue f:new JsonValue[]{hf,pf}){
                JsonValue ownRow=player(f,seat),peerRow=player(f,1-seat),row=ElementalDisplacementNetworkSmoke.byId(f,victim);
                check(f.getInt("depth")==depth&&ownRow.getInt("cell")==e.getInt("to")&&peerRow.getInt("cell")==partner
                        &&Math.abs(ownRow.getFloat("nextTime")-own-delay)<.004f&&Math.abs(peerRow.getFloat("nextTime")-peer)<.002f
                        &&ownRow.getInt("hp")==60&&peerRow.getInt("hp")==100&&(row==null||row.getInt("hp")==480),
                        "actual self-only native effect in same floor, peer and recipient not harmed");
                if(petrify(k)){
                    check(ownRow.getInt("cell")==old&&buff(f,seat)&&!buff(f,1-seat)&&ownRow.getInt("hunger")<=hunger-99
                            &&peerRow.getInt("hunger")==peerHunger,"actual native Petrify self status and Hunger compensation on both clients");
                }else check(ownRow.getInt("cell")!=old&&!buff(f,seat),"actual native same-floor caster return, never movement of peer");
            }
            if(petrify(k)){
                JsonValue committed=countdown(hf);
                check(committed!=null&&Math.abs(committed.getFloat("turns")-100f)<.002f&&countdown(pf)==null,"exact original 100 turns owner-only projection");
                await(()->stable(a,b),a,b);check(!h.f().getBoolean("armorActionAllowed"),"native self stasis disables input");
                float firstTurns=countdown(h.f()).getFloat("turns");
                long attemptRevision=h.f().getLong("revision");h.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
                int peerId=player(p.f(),1-seat).getInt("id");float peerTime=player(p.f(),1-seat).getFloat("nextTime");
                for(int i=0;i<4;i++){
                    check(h.f().getInt("dueSlot")==1-seat&&p.f().getInt("dueSlot")==1-seat,"actual peer alone can submit while caster is petrified");
                    long pr=p.f().getLong("revision");p.client.submit(Kind.WAIT,-1,0);
                    await(()->p.event(peerId,"WAIT",pr)!=null&&h.event(peerId,"WAIT",pr)!=null,a,b);await(()->stable(a,b),a,b);
                }
                check(buff(h.f(),seat)&&buff(p.f(),seat)&&!h.f().getBoolean("armorActionAllowed")
                        &&h.event(owner,"TARGET_ARMOR_ABILITY",attemptRevision)==null&&p.event(owner,"TARGET_ARMOR_ABILITY",attemptRevision)==null
                        &&h.f().getFloat("armorCharge")>=charge-25f&&player(p.f(),1-seat).getFloat("nextTime")>peerTime+2f
                        &&countdown(h.f()).getFloat("turns")<firstTurns-2f&&countdown(p.f())==null,
                        "actual forged/queued action cannot fire while petrified; peer native input continues independently");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<Float> delay=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-wondrous-self-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousSelfSmoke.fixture(r,seat,k);
                        delay.set(r.party.heroes()[seat].attackDelay());ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"native-wondrous-self-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native self-effect fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                    int target=player(h.f(),seat).getInt("cell")+1;
                    cast(a,b,seat,target,k,delay.get());await(()->stable(a,b),a,b);
                    int pos=player(h.f(),seat).getInt("cell"),hp=player(h.f(),seat).getInt("hp"),dept=h.f().getInt("depth");
                    float charge=h.f().getFloat("armorCharge");boolean stasis=buff(h.f(),seat);
                    float turns=stasis?countdown(h.f()).getFloat("turns"):0f;
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                        check(back.f().getInt("armorAbility")==2&&back.f().getInt("depth")==dept&&player(back.f(),seat).getInt("hp")==hp
                                &&player(back.f(),seat).getInt("cell")==pos&&Math.abs(back.f().getFloat("armorCharge")-charge)<.002f
                                &&buff(back.f(),seat)==stasis&&buff(p.f(),seat)==stasis
                                &&(stasis?Math.abs(countdown(back.f()).getFloat("turns")-turns)<.002f:countdown(back.f())==null)
                                &&countdown(p.f())==null,"authenticated reconnect preserves actual native self status, floor and private countdown");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"native self-effect authority stopped "+failure.get());
            System.out.println("PASS real TCP Wondrous "+k+" original null-origin self seat "+seat);
        }
    }


    public static final class ElementalWondrousForestNetworkSmoke {
        static boolean positive(String k){return k.startsWith("Positive");}
        static boolean unsafe(String k){return k.endsWith("Unsafe");}
        static boolean consent(String k){return k.endsWith("Peer");}
        static boolean roots(JsonValue row){return row!=null&&FeintNetworkSmoke.buff(row,"Roots");}
        static void checkVisibleFire(JsonValue f,int[] expected){
            String fov=f.getString("renderFov");
            for(int i=0;i<expected.length;i++){
                boolean present=ElementalFlameNetworkSmoke.hazard(f,i,"Blazing");
                check(present==(fov.charAt(i)=='1'&&expected[i]>0),"actual original visible random forest fire or privacy at "+i);
            }
        }
        static void cast(Remote a,Remote b,int seat,int target,String k,float delay,int[] expected)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
            JsonValue prior=h.f();int c=target+1,owner=player(prior,seat).getInt("id"),victim=ElementalStrikeNetworkSmoke.enemy(prior,c).getInt("id");
            float charge=prior.getFloat("armorCharge"),own=player(prior,seat).getFloat("nextTime"),peer=player(p.f(),1-seat).getFloat("nextTime");
            if(unsafe(k)){
                long rev=prior.getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
                await(()->h.ack(seq,false)||h.rejected(seq),a,b);await(()->stable(a,b),a,b);
                for(JsonValue f:new JsonValue[]{h.f(),p.f()})check(Math.abs(player(f,seat).getFloat("nextTime")-own)<.004f
                        &&Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f&&f.get("terrain").getInt(c+1)==prior.get("terrain").getInt(c+1)
                        &&ElementalFlameNetworkSmoke.hazard(f,c+1,"Blazing"),"unsafe original forest no grass/seeds/debit, existing fire persists");
                check(Math.abs(h.f().getFloat("armorCharge")-charge)<.002f&&h.event(owner,"TARGET_ARMOR_ABILITY",rev)==null
                        &&p.event(owner,"TARGET_ARMOR_ABILITY",rev)==null,"unsafe native mixed forest no action receipt");
                return;
            }
            long action=ElementalDotNetworkSmoke.cast(a,b,seat,target);
            JsonValue hf=FeintNetworkSmoke.actionFrame(h,action),pf=FeintNetworkSmoke.actionFrame(p,action);
            check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.002f,"one native charge");
            for(JsonValue f:new JsonValue[]{hf,pf}){
                check(Math.abs(player(f,seat).getFloat("nextTime")-own-delay)<.004f&&Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f
                        &&player(f,seat).getInt("hp")==60&&player(f,1-seat).getInt("hp")==100
                        &&ElementalDisplacementNetworkSmoke.byId(f,victim).getInt("hp")==480
                        &&f.get("terrain").getInt(c+1)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY,
                        "actual original no instant growth or damage");
                checkVisibleFire(f,expected);
            }
            await(()->stable(a,b),a,b);
            for(int i=0;!roots(ElementalDisplacementNetworkSmoke.byId(h.f(),victim));i++){
                check(i<30,"native whole-floor regrowth pulse occurs");ElementalFlameNetworkSmoke.waitTurn(a,b);
            }
            for(JsonValue f:new JsonValue[]{h.f(),p.f()})
                check(roots(ElementalDisplacementNetworkSmoke.byId(f,victim))
                        &&f.get("terrain").getInt(c+1)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.HIGH_GRASS
                        &&f.get("terrain").getInt(c)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.GRASS
                        &&(consent(k)?roots(player(f,1-seat)):!roots(player(f,1-seat))&&player(f,1-seat).getInt("hp")==100),
                        "actual native terrain, roots and consent synchronized by TCP, not visual fabrication");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<Float> delay=new AtomicReference<>();
            AtomicReference<int[]> fire=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-wondrous-forest-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        int c=com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousForestSmoke.fixture(r,seat,k);
                        fire.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousForestSmoke.expectedFire(r.party.heroes()[seat],Actor.findChar(c),k));
                        delay.set(r.party.heroes()[seat].attackDelay());ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"native-wondrous-forest-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native forest fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                    int target=player(h.f(),seat).getInt("cell")+1;
                    if(consent(k)){
                        await(()->stable(a,b),a,b);long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"one vote cannot permit area harm");
                        long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                    }
                    cast(a,b,seat,target,k,delay.get(),fire.get());await(()->stable(a,b),a,b);
                    int hp=player(h.f(),seat).getInt("hp"),peerHp=player(h.f(),1-seat).getInt("hp");
                    int terrain=h.f().get("terrain").getInt(target+2);float charge=h.f().getFloat("armorCharge");
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                        check(back.f().getInt("armorAbility")==2&&player(back.f(),seat).getInt("hp")==hp
                                &&player(back.f(),1-seat).getInt("hp")==peerHp&&Math.abs(back.f().getFloat("armorCharge")-charge)<.002f
                                &&back.f().get("terrain").getInt(target+2)==terrain,"authenticated reconnect preserves real native grown terrain/status");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"native forest authority stopped "+failure.get());
            System.out.println("PASS real TCP Wondrous "+k+" original null-origin forest seat "+seat);
        }
    }

    public static final class ElementalWondrousSinkNetworkSmoke {
        static boolean warning(JsonValue f,int cell){
            JsonValue data=f.get("hazards");
            for(int i=0;i<data.size;i+=2)if(data.getInt(i)==cell&&(data.getInt(i+1)&CoopNativeProtocol.TERRAIN_COLLAPSE_WARNING)!=0)return true;
            return false;
        }
        static void cast(Remote a,Remote b,int seat,String k,int[] cells,float delay)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
            JsonValue prior=h.f();int pos=player(prior,seat).getInt("cell"),peerPos=player(prior,1-seat).getInt("cell"),target=pos+1;
            int victim=ElementalStrikeNetworkSmoke.enemy(prior,target+1).getInt("id");
            float own=player(prior,seat).getFloat("nextTime"),peer=player(prior,1-seat).getFloat("nextTime"),charge=prior.getFloat("armorCharge");
            long action=ElementalDotNetworkSmoke.cast(a,b,seat,target);
            JsonValue hf=FeintNetworkSmoke.actionFrame(h,action),pf=FeintNetworkSmoke.actionFrame(p,action);
            check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.002f,"one native charge");
            for(JsonValue f:new JsonValue[]{hf,pf}){
                check(Math.abs(player(f,seat).getFloat("nextTime")-own-delay)<.004f&&Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f
                    &&player(f,seat).getInt("hp")==60&&player(f,1-seat).getInt("hp")==100,"native delay not immediate harm");
                String fov=f.getString("renderFov");
                for(int i=0;i<fov.length();i++)check(warning(f,i)==(fov.charAt(i)=='1'&&java.util.Arrays.binarySearch(cells,i)>=0),"exact visible native warning region "+i);
            }
            await(()->stable(a,b),a,b);
            for(int i=0;warning(h.f(),pos);i++){check(i<40,"actual scheduled collapse");ElementalFlameNetworkSmoke.waitTurn(a,b);}
            boolean positive=k.startsWith("Positive"),consent=k.endsWith("Peer"),feather=k.endsWith("Feather");
            for(JsonValue f:new JsonValue[]{h.f(),p.f()}){
                check(player(f,seat).getInt("cell")==pos&&player(f,1-seat).getInt("cell")==peerPos&&!warning(f,pos)
                    &&ElementalDisplacementNetworkSmoke.byId(f,victim)==null,"shared-floor collapse and native target fall");
                check((positive||feather?player(f,seat).getInt("hp")==60:player(f,seat).getInt("hp")<60)
                    &&(!positive&&consent?player(f,1-seat).getInt("hp")<100:player(f,1-seat).getInt("hp")==100),"actual protection and consent");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<int[]> cells=new AtomicReference<>();AtomicReference<Float> delay=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-wondrous-sink-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousSinkSmoke.fixture(r,seat,k);
                        cells.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousSinkSmoke.nativeCells(r.party.heroes()[seat]));
                        delay.set(r.party.heroes()[seat].attackDelay());ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"native-wondrous-sink-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native sinkhole fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    if(k.endsWith("Peer")){
                        await(()->stable(a,b),a,b);long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"one vote cannot permit area harm");
                        long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                    }
                    cast(a,b,seat,k,cells.get(),delay.get());await(()->stable(a,b),a,b);
                    int hp=player(h.f(),seat).getInt("hp"),peerHp=player(h.f(),1-seat).getInt("hp");
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                        check(player(back.f(),seat).getInt("hp")==hp&&player(back.f(),1-seat).getInt("hp")==peerHp,"authenticated reconnect preserves fall");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"native sink authority stopped "+failure.get());
            System.out.println("PASS real TCP Wondrous "+k+" original delayed sinkhole seat "+seat);
        }
    }

    public static final class ElementalWondrousGoldenNetworkSmoke {
        static JsonValue golden(JsonValue f){
            JsonValue out=null;
            for(JsonValue row:f.get("entities"))if(row.getString("type").equals("GoldenMimic")){
                check(out==null,"one native Golden Mimic in view");out=row;
            }
            return out;
        }
        static void row(JsonValue f,int seat,String k,int cell,int id){
            JsonValue m=golden(f);
            boolean positive=k.startsWith("Positive");
            check(m!=null&&m.getInt("id")==id&&m.getInt("cell")==cell
                    &&m.getInt("summonOwnerSlot")== (positive?seat:-1)
                    &&m.getString("alignment").equals(positive?"ALLY":"ENEMY")
                    &&FeintNetworkSmoke.buff(m,"Enthralled")==positive,"actual native golden identity, cell, owner and conversion on both wire views");
            check(!m.has("items")&&!m.has("reward")&&!m.has("loot"),"hidden native reward not sent as an entity field");
            for(JsonValue heap:f.get("heaps"))check(heap.getInt("cell")!=cell,"hidden carried prize never exposed as ground item");
        }
        static void cast(Remote a,Remote b,int seat,int target,String k,float delay,int expectedCell)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
            JsonValue prior=h.f();float charge=prior.getFloat("armorCharge"),own=player(prior,seat).getFloat("nextTime"),peer=player(p.f(),1-seat).getFloat("nextTime");
            if(k.endsWith("Unsafe")){
                long rev=prior.getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
                int owner=player(prior,seat).getInt("id");
                await(()->h.ack(seq,false)||h.rejected(seq),a,b);await(()->stable(a,b),a,b);
                for(JsonValue f:new JsonValue[]{h.f(),p.f()})check(golden(f)==null&&Math.abs(player(f,seat).getFloat("nextTime")-own)<.004f
                        &&Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f,"actual unsafe spawn refused with no entity or time");
                check(Math.abs(h.f().getFloat("armorCharge")-charge)<.002f&&h.event(owner,"TARGET_ARMOR_ABILITY",rev)==null&&p.event(owner,"TARGET_ARMOR_ABILITY",rev)==null,
                        "unsafe native domain no charge or committed receipt");
                return;
            }
            long action=ElementalDotNetworkSmoke.cast(a,b,seat,target);JsonValue hf=FeintNetworkSmoke.actionFrame(h,action),pf=FeintNetworkSmoke.actionFrame(p,action);
            check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.002f,"actual native one charge debit");
            JsonValue m=golden(hf);check(m!=null,"actual native new Golden Mimic in authoritative committed frame");
            for(JsonValue f:new JsonValue[]{hf,pf}){
                row(f,seat,k,expectedCell,m.getInt("id"));
                check(Math.abs(player(f,seat).getFloat("nextTime")-own-delay)<.004f
                        &&Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f
                        &&player(f,seat).getInt("hp")==60&&player(f,1-seat).getInt("hp")==100,"native independent deadlines and no instant player harm");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<Float> delay=new AtomicReference<>();AtomicReference<Integer> cell=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-wondrous-golden-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        int c=com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousGoldenSmoke.fixture(r,seat,k);
                        cell.set(k.endsWith("Unsafe")?-1:com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousGoldenSmoke.expected(
                                r.party.heroes()[seat],com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(c),k).getInt("cell"));
                        delay.set(r.party.heroes()[seat].attackDelay());ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"native-wondrous-golden-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native golden fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);int target=player(h.f(),seat).getInt("cell")+1;
                    if(k.endsWith("Peer")){
                        await(()->stable(a,b),a,b);long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"one vote cannot permit allied effects");
                        long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                    }
                    cast(a,b,seat,target,k,delay.get(),cell.get());await(()->stable(a,b),a,b);
                    JsonValue m=golden(h.f());
                    int id=m==null?-1:m.getInt("id"),pos=m==null?-1:m.getInt("cell");float charge=h.f().getFloat("armorCharge");
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                        check(Math.abs(back.f().getFloat("armorCharge")-charge)<.002f,"authenticated reconnect exact charge");
                        if(k.endsWith("Unsafe"))check(golden(back.f())==null,"reconnect unsafe still no actor");
                        else{check(id>0,"actual native summon remains visible in settled frame");row(back.f(),seat,k,pos,id);}
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"native golden authority stopped "+failure.get());
            System.out.println("PASS real TCP Wondrous "+k+" original null-origin Golden Mimic seat "+seat);
        }
    }

    public static final class ElementalWondrousGravityNetworkSmoke {
        static boolean positive(String k){return k.startsWith("Positive");}
        static boolean consent(String k){return k.endsWith("Peer");}
        static boolean unsafe(String k){return k.endsWith("Unsafe")&&!k.contains("Dynamic");}
        static boolean buff(JsonValue f,int seat){return FeintNetworkSmoke.buff(player(f,seat),"GravityChaosTracker");}
        static JsonValue detail(JsonValue f,String k){
            JsonValue result=null;
            for(JsonValue status:f.get("selfBuffDetails"))if(status.getInt("icon")==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.VERTIGO){
                check(result==null&&status.getString("mode").equals("NATIVE")&&!status.getString("name").equals("状态")
                        &&!status.getString("description").isEmpty()&&status.getFloat("turns")<0&&status.getString("metric").isEmpty()
                        &&status.getFloat("red")== (positive(k)?0:1)&&status.getFloat("green")== (positive(k)?1:0),
                        "actual localized owner-only tinted native unknown duration");
                result=status;
            }
            return result;
        }
        static JsonValue byId(JsonValue f,int id){return ElementalDisplacementNetworkSmoke.byId(f,id);}
        static void cast(Remote a,Remote b,int seat,int target,String k,float delay,int c,int[] ids)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
            JsonValue prior=h.f();float charge=prior.getFloat("armorCharge"),own=player(prior,seat).getFloat("nextTime"),peer=player(p.f(),1-seat).getFloat("nextTime");
            int hPos=player(prior,seat).getInt("cell"),pPos=player(prior,1-seat).getInt("cell"),owner=player(prior,seat).getInt("id");
            long rev=prior.getLong("revision");
            if(unsafe(k)){
                long seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
                await(()->h.ack(seq,false)||h.rejected(seq),a,b);await(()->stable(a,b),a,b);
                for(JsonValue f:new JsonValue[]{h.f(),p.f()})check(!buff(f,seat)&&!buff(f,1-seat)&&byId(f,ids[0]).getInt("cell")==c
                        &&player(f,seat).getInt("cell")==hPos&&player(f,1-seat).getInt("cell")==pPos
                        &&Math.abs(player(f,seat).getFloat("nextTime")-own)<.004f&&Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f,
                        "unsafe entire native gravity refused on both seats");
                check(Math.abs(h.f().getFloat("armorCharge")-charge)<.002f&&h.event(owner,"TARGET_ARMOR_ABILITY",rev)==null&&p.event(owner,"TARGET_ARMOR_ABILITY",rev)==null,
                        "unsafe native full domain no charge or receipt");return;
            }
            long action=ElementalDotNetworkSmoke.cast(a,b,seat,target);JsonValue hf=FeintNetworkSmoke.actionFrame(h,action),pf=FeintNetworkSmoke.actionFrame(p,action);
            check(Math.abs(hf.getFloat("armorCharge")-charge+25f)<.002f&&detail(hf,k)!=null&&detail(pf,k)==null,"actual original debit and private gravity detail");
            for(JsonValue f:new JsonValue[]{hf,pf}){
                check(buff(f,seat)&&!buff(f,1-seat)&&byId(f,ids[0]).getInt("cell")==c
                        &&player(f,seat).getInt("cell")==hPos&&player(f,1-seat).getInt("cell")==pPos
                        &&Math.abs(player(f,seat).getFloat("nextTime")-own-delay)<.004f&&Math.abs(player(f,1-seat).getFloat("nextTime")-peer)<.002f,
                        "actual deferred native owner-only tracker and independent timers");
            }
            await(()->stable(a,b),a,b);
            for(int i=0;byId(h.f(),ids[0]).getInt("cell")==c;i++){
                check(i<8,"actual scheduled gravity pulse moves real target");
                ElementalFlameNetworkSmoke.waitTurn(a,b);
            }
            JsonValue settledH=h.f(),settledP=p.f();
            for(int id:ids){
                JsonValue mh=byId(settledH,id),mp=byId(settledP,id);
                check(mh!=null&&mp!=null&&mh.getInt("cell")==mp.getInt("cell")&&mh.getInt("hp")==mp.getInt("hp"),
                        "actual same pulse world positions on both TCP recipients");
            }
            for(JsonValue f:new JsonValue[]{settledH,settledP}){
                check(buff(f,seat)&&!buff(f,1-seat)&&player(f,seat).getInt("hp")==60&&player(f,1-seat).getInt("hp")==100
                        &&(positive(k)?player(f,seat).getInt("cell")==hPos:true)
                        &&(positive(k)||!consent(k)?player(f,1-seat).getInt("cell")==pPos:true)
                        &&f.get("terrain").getInt(c)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.OPEN_DOOR,
                        "actual native no collision damage, positive/opted-out allies unaffected and open door unchanged");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<Float> delay=new AtomicReference<>();
            AtomicReference<Integer> center=new AtomicReference<>();AtomicReference<int[]> ids=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-wondrous-gravity-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        int c=com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousGravitySmoke.fixture(r,seat,k),w=r.floor.width();
                        center.set(c);ids.set(new int[]{com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(c).id(),
                                com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(c-2-2*w).id(),com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(c-1-2*w).id()});
                        delay.set(r.party.heroes()[seat].attackDelay());ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"native-wondrous-gravity-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native gravity fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);int target=player(h.f(),seat).getInt("cell")+1;
                    if(consent(k)){
                        await(()->stable(a,b),a,b);long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"one vote cannot enable peer pull");
                        long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                    }
                    cast(a,b,seat,target,k,delay.get(),center.get(),ids.get());await(()->stable(a,b),a,b);
                    int hPos=player(h.f(),seat).getInt("cell"),pPos=player(h.f(),1-seat).getInt("cell"),mobCell=byId(h.f(),ids.get()[0]).getInt("cell");
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                        check(player(back.f(),seat).getInt("cell")==hPos&&player(back.f(),1-seat).getInt("cell")==pPos
                                &&byId(back.f(),ids.get()[0]).getInt("cell")==mobCell
                                &&buff(back.f(),seat)==!unsafe(k)&&(detail(back.f(),k)!=null)==!unsafe(k)&&detail(p.f(),k)==null,
                                "authenticated reconnect preserves actual gravity effects and private description");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"native gravity authority stopped "+failure.get());
            System.out.println("PASS real TCP Wondrous "+k+" original null-origin Gravity Chaos seat "+seat);
        }
    }


    public static final class ElementalWondrousNovaNetworkSmoke {
        static boolean positive(String k){return k.startsWith("Positive");}
        static boolean unsafe(String k){return k.endsWith("Unsafe")&&!k.contains("Dynamic");}
        static boolean consent(String k){return k.contains("Peer");}
        static JsonValue byId(JsonValue f,int id){return ElementalDisplacementNetworkSmoke.byId(f,id);}
        static boolean warning(JsonValue f,int c){
            JsonValue cells=f.get("hazards");
            for(int i=0;i<cells.size;i+=2)if(cells.getInt(i)==c&&(cells.getInt(i+1)&1024)!=0)return true;
            return false;
        }
        static JsonValue detail(JsonValue f){
            for(JsonValue row:f.get("selfBuffDetails"))if(row.getInt("icon")==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.TARGETED)return row;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<Integer> center=new AtomicReference<>(),width=new AtomicReference<>(),victim=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-supernova-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                        int c=com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousNovaSmoke.fixture(r,seat,k),w=r.floor.width();
                        center.set(c);width.set(w);victim.set(com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(c).id());
                        if(k.contains("EarlyDown"))com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ElementalWondrousNovaSmoke.earlyPoison(r,seat);
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}finally{ready.countDown();}
            },"native-supernova-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native Nova fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;CoopMissileNetworkSmoke.due(a,b,seat);
                    int c=center.get(),w=width.get(),target=c-1,id=victim.get();
                    if(consent(k)){
                        await(()->stable(a,b),a,b);long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"one vote cannot enable negative damage");
                        long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                    }
                    float charge=h.f().getFloat("armorCharge");int initialH=player(h.f(),seat).getInt("hp"),initialP=player(p.f(),1-seat).getInt("hp");
                    if(unsafe(k)){
                        long seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);await(()->h.ack(seq,false)||h.rejected(seq),a,b);
                        await(()->stable(a,b),a,b);
                        check(detail(h.f())==null&&detail(p.f())==null&&!warning(h.f(),c)&&!warning(p.f(),c)
                                &&Math.abs(h.f().getFloat("armorCharge")-charge)<.002f&&byId(h.f(),id).getInt("hp")==480,"unsafe no native Nova or partial action on actual TCP");
                    }else{
                        long action=ElementalDotNetworkSmoke.cast(a,b,seat,target);
                        JsonValue hf=FeintNetworkSmoke.actionFrame(h,action),pf=FeintNetworkSmoke.actionFrame(p,action);
                        check(detail(hf)!=null&&detail(pf)==null&&Math.abs(detail(hf).getFloat("turns")-10f)<.002f
                                &&detail(hf).getFloat("red")== (positive(k)?0:1)&&detail(hf).getFloat("green")== (positive(k)?1:0)
                                &&Math.abs(hf.getFloat("armorCharge")-charge+25f)<.002f,"actual independent private original 10-turn countdown and debit");
                        check(warning(hf,c)&&warning(pf,c)&&!warning(hf,c-2*w)&&!warning(pf,c-2*w),"actual clipped initial radius one warning");
                        await(()->stable(a,b),a,b);
                        if(k.contains("Dynamic")){
                            CoopMissileNetworkSmoke.due(a,b,1-seat);
                            JsonValue potion=null;for(JsonValue row:p.f().get("inventory"))if("PotionOfFrost".equals(row.getString("knownType",null)))potion=row;
                            check(potion!=null,"actual peer-owned volatile native potion");
                            int actor=player(p.f(),1-seat).getInt("id");long rev=p.f().getLong("revision");
                            long seq=p.client.submit(Kind.DROP_ITEM,potion.getInt("handle"),1);
                            await(()->p.ack(seq,true)&&p.event(actor,"DROP_ITEM",rev)!=null&&h.event(actor,"DROP_ITEM",rev)!=null,a,b);
                            await(()->stable(a,b),a,b);
                        }
                        boolean grown=false,earlyDown=false;
                        for(int i=0;detail(h.f())!=null;i++){
                            check(i<100,"original full native countdown resolves on connected TCP");
                            if(warning(h.f(),c-2*w)||warning(p.f(),c-2*w))grown=true;
                            if(!"ACTIVE".equals(player(h.f(),seat).getString("life")))earlyDown=true;
                            check(detail(p.f())==null&&byId(p.f(),id).getInt("hp")==480,"other seat has no private countdown or early damage");
                            ElementalFlameNetworkSmoke.waitTurn(a,b);
                        }
                        await(()->stable(a,b),a,b);JsonValue doneH=h.f(),doneP=p.f();
                        check(grown&&!warning(doneH,c)&&!warning(doneP,c)&&detail(doneP)==null,"actual expanding warning vanishes at native due time");
                        if(k.contains("Dynamic")){
                            for(JsonValue f:new JsonValue[]{doneH,doneP})
                                check(byId(f,id).getInt("hp")==480&&f.get("terrain").getInt(c+1)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.BARRICADE
                                        &&player(f,seat).getInt("hp")==initialH&&player(f,1-seat).getInt("hp")==initialP,
                                        "actual late native peer drop causes atomic cancellation on both TCP seats");
                        }else
                        for(JsonValue f:new JsonValue[]{doneH,doneP}){
                            check(byId(f,id).getInt("hp")<465&&f.get("terrain").getInt(c)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMBERS
                                    &&f.get("terrain").getInt(c+1)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMBERS,
                                    "both TCP recipients see actual repeated damage and cumulative native destruction");
                            if(k.contains("Talent"))check(FeintNetworkSmoke.buff(byId(f,id),"Paralysis")||FeintNetworkSmoke.buff(byId(f,id),"ParalysisResist"),"native real owner Shock Bomb or original break resistance visible to both");
                            int hh=player(f,seat).getInt("hp"),ph=player(f,1-seat).getInt("hp");
                            check(k.contains("Down")?!"ACTIVE".equals(player(f,seat).getString("life")):positive(k)?hh==initialH:hh<initialH,
                                    "actual caster native positive immunity or negative harm/down");
                            check(!positive(k)&&consent(k)?ph<initialP:ph==initialP,"actual peer negative consent or immunity");
                        }
                        if(k.contains("EarlyDown"))check(earlyDown,"actual poison downs caster before delayed resolution while both seats connected");
                    }
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive()&&failure.get()==null,"native Nova authority stopped "+failure.get());
            System.out.println("PASS real TCP Wondrous "+k+" native Supernova seat "+seat);
        }
    }

}
