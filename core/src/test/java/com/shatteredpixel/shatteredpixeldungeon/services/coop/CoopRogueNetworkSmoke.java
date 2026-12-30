package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.CoopNinjaSmoke;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import java.nio.file.*;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.CoopShurikenBoxSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

public final class CoopRogueNetworkSmoke {
    private static JsonValue cloak(Remote r){
        for(JsonValue i:r.f().get("inventory"))if("CloakOfShadows".equals(i.getString("knownType","")))return i;
        throw new AssertionError("missing owned cloak");
    }
    private static boolean stealth(Remote r,int slot){
        for(JsonValue b:player(r.f(),slot).get("buffs"))if("cloakStealth".equals(b.asString()))return true;
        return false;
    }
    private static void due(Remote a,Remote b,int slot)throws Exception{
        await(()->stable(a,b),a,b);
        for(int i=0;a.f().getInt("dueSlot")!=slot&&i<12;i++){
            Remote d=a.f().getInt("dueSlot")==0?a:b;
            int id=player(d.f(),d.client.slot()).getInt("id");long rev=d.f().getLong("revision");
            d.client.submit(Kind.WAIT,-1,0);
            await(()->d.event(id,"WAIT",rev)!=null,a,b);await(()->stable(a,b),a,b);
        }
        check(a.f().getInt("dueSlot")==slot,"requested hero due");
    }
    private static void toggle(Remote a,Remote b,int slot)throws Exception{
        due(a,b,slot);Remote d=slot==0?a:b,o=slot==0?b:a;
        int id=player(d.f(),slot).getInt("id");long rev=d.f().getLong("revision"),seq=d.client.submit(Kind.TOGGLE_CLOAK,cloak(d).getInt("handle"),0);
        await(()->d.event(id,"TOGGLE_CLOAK",rev)!=null&&o.event(id,"TOGGLE_CLOAK",rev)!=null,a,b);
        JsonValue own=d.event(id,"TOGGLE_CLOAK",rev),other=o.event(id,"TOGGLE_CLOAK",rev);
        check(own.getLong("actionId")==other.getLong("actionId")&&own.getLong("inputSequence")==seq&&other.getLong("inputSequence")==-1
                &&own.getInt("targetId")==-1&&other.getInt("targetCell")==-1,"shared action, private inventory handle and sequence");
        await(()->stable(a,b),a,b);
    }
    public static void main(String[] args)throws Exception{
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-cloak-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                    for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    run.party.refreshVision();server.serve(run);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"cloak-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            due(a,b,1);
            int ha=cloak(a).getInt("handle"),hb=cloak(b).getInt("handle");
            check(ha!=hb&&cloak(a).getInt("cloakCharge")==3&&cloak(b).getInt("cloakCharge")==3,"independent cloaks and charges");
            long rejected=b.client.submit(Kind.TOGGLE_CLOAK,ha,0);await(()->b.rejected(rejected),a,b);
            toggle(a,b,1);check(stealth(a,1)&&stealth(b,1)&&!stealth(a,0)&&!cloak(a).getBoolean("cloakActive"),"only owner stealth");
            toggle(a,b,0);check(stealth(a,0)&&stealth(b,1),"both active");
            toggle(a,b,1);check(stealth(a,0)&&!stealth(b,1)&&!cloak(b).getBoolean("cloakActive"),"only owner's cancellation");
            b.close();await(()->a.f().getBoolean("paused"),a);
            try(Remote rejoin=new Remote(server.port(),1,t1)){
                await(()->stable(a,rejoin),a,rejoin);
                check(stealth(rejoin,0)&&!stealth(rejoin,1)&&!cloak(rejoin).getBoolean("cloakActive"),"rejoin persists independent cloak state");
            }
            System.out.println("PASS dual TCP rogue cloak: private handle/charge, two stealth states, manual cancel and reconnect");
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
    public static final class CoopShurikenBoxNetworkSmoke {
        private static JsonValue box(Remote r){
            for(JsonValue i:r.f().get("inventory"))if("Shuriken_Box".equals(i.getString("knownType","")))return i;
            throw new AssertionError("missing private equipped box");
        }
        private static JsonValue row(Remote r){
            for(JsonValue i:r.f().get("inventory"))if(i.getInt("image")==com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.ARTIFACT_SHURIKEN)return i;
            throw new AssertionError("missing physical box");
        }
        private static void equip(Remote a,Remote b,int slot)throws Exception{
            reachTurn(a,b,slot);Remote d=slot==0?a:b;
            int actor=player(d.f(),slot).getInt("id");long old=d.f().getLong("revision");
            long seq=d.client.submit(Kind.EQUIP_ITEM,row(d).getInt("handle"),6);
            await(()->d.event(actor,"EQUIP_ITEM",old)!=null,a,b);
            await(()->stable(a,b),a,b);
            check(box(d).getBoolean("shurikenThrowAllowed")&&box(d).getBoolean("equipped"),"native personal equip");
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);boolean pack=args.length>1&&"pack".equals(args[1]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shuriken-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,pack?HeroClass.WARRIOR:HeroClass.MAGE)){
                        if(pack)com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.CoopLightBoxSmoke.networkFixture(r,slot);
                        else CoopShurikenBoxSmoke.fixture(r,slot,true);server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"shuriken-authority");
            authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote d=slot==0?a:b,o=slot==0?b:a;
                await(()->stable(a,b),a,b);
                if(pack){
                    check(box(d).getBoolean("shurikenThrowAllowed")&&!box(d).getBoolean("equipped")
                            &&box(o).getBoolean("shurikenThrowAllowed")&&!box(o).getBoolean("equipped"),"private native backpack permission");
                }else{
                    check(row(d).getInt("shurikenCharge")==-1&&!row(d).getBoolean("shurikenThrowAllowed"),
                            "unknown source hides charge and active permission");
                    equip(a,b,slot);equip(a,b,1-slot);
                }
                reachTurn(a,b,slot);
                int own=box(d).getInt("handle"),other=box(o).getInt("handle");
                int charge=box(d).getInt("shurikenCharge"),peerCharge=box(o).getInt("shurikenCharge");
                JsonValue enemy=null;for(JsonValue e:d.f().get("entities"))if(e.getBoolean("hostile")){enemy=e;break;}
                check(enemy!=null&&own!=other&&charge!=peerCharge,"private native boxes and visible target");
                int cell=enemy.getInt("cell");
                long wrong=d.client.submit(Kind.THROW_SHURIKEN,other,cell);
                await(()->d.rejected(wrong),a,b);
                check(box(d).getInt("shurikenCharge")==charge&&box(o).getInt("shurikenCharge")==peerCharge,"foreign source denied");
                reachTurn(a,b,slot);
                int actor=player(d.f(),slot).getInt("id");long rev=d.f().getLong("revision");
                long seq=d.client.submit(Kind.THROW_SHURIKEN,own,cell);
                await(()->d.event(actor,"THROW_SHURIKEN",rev)!=null&&o.event(actor,"THROW_SHURIKEN",rev)!=null,a,b);
                JsonValue ownEvent=d.event(actor,"THROW_SHURIKEN",rev),peerEvent=o.event(actor,"THROW_SHURIKEN",rev);
                check(ownEvent.getLong("actionId")==peerEvent.getLong("actionId")&&ownEvent.getLong("inputSequence")==seq
                        &&peerEvent.getLong("inputSequence")==-1&&ownEvent.getInt("targetId")==-1&&peerEvent.getInt("targetId")==-1
                        &&ownEvent.getInt("targetCell")==cell&&ownEvent.get("castTrace").size>0&&peerEvent.get("castTrace").size>0,
                        "native visible shared projectile receipt, no owner inventory/sequence leak");
                await(()->stable(a,b),a,b);
                check(box(d).getInt("shurikenCharge")==charge-1&&box(o).getInt("shurikenCharge")==peerCharge,"owner charge only");
                reachTurn(a,b,slot);long stale=d.client.submit(Kind.THROW_SHURIKEN,own,cell);
                await(()->d.rejected(stale),a,b);
                d.close();await(()->o.f().getBoolean("paused"),o);
                try(Remote back=new Remote(server.port(),slot,slot==0?t0:t1)){
                    await(()->stable(o,back),o,back);
                    check(box(back).getInt("shurikenCharge")==charge-1&&box(back).getBoolean("shurikenThrowAllowed")
                            &&box(o).getInt("shurikenCharge")==peerCharge,"authenticated reconnect preserves private box state");
                }
                System.out.println("PASS dual TCP actual Ninja Shuriken Box target action, private equipment/charge, stale/foreign rejection, trace and reconnect seat="+slot);
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }
    /** Two TCP seats using actual Rogue initial cloaks after a native tier-three rank. */
    public static final class LightCloakNetworkSmoke {
        private static void commit(Remote a,Remote b,int seat,Kind kind,int source,int value)throws Exception{
            due(a,b,seat);Remote own=seat==0?a:b,peer=seat==0?b:a;
            int actor=player(own.f(),seat).getInt("id");long rev=own.f().getLong("revision");
            long seq=own.client.submit(kind,source,value);
            await(()->own.event(actor,kind.name(),rev)!=null&&peer.event(actor,kind.name(),rev)!=null,a,b);
            JsonValue x=own.event(actor,kind.name(),rev),y=peer.event(actor,kind.name(),rev);
            check(x.getLong("actionId")==y.getLong("actionId")&&x.getLong("inputSequence")==seq&&y.getLong("inputSequence")==-1
                    &&x.getInt("targetId")==-1&&y.getInt("targetId")==-1,"same native action receipt, private handles/sequence");
            await(()->stable(a,b),a,b);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-light-cloak-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.LightCloakSmoke.fixture(run,seat);
                        server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"light-cloak-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote own=seat==0?a:b,peer=seat==0?b:a;int talent=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.LIGHT_CLOAK.ordinal()+1;
                due(a,b,seat);
                check(!cloak(own).getBoolean("equipped")&&!cloak(own).getBoolean("cloakAllowed")
                        &&!cloak(peer).getBoolean("cloakAllowed"),"rank-zero original backpack cloaks");
                long invalid=own.client.submit(Kind.TOGGLE_CLOAK,cloak(own).getInt("handle"),0);await(()->own.rejected(invalid),a,b);
                commit(a,b,seat,Kind.UPGRADE_TALENT,talent,0);
                check(cloak(own).getBoolean("cloakAllowed")&&!cloak(peer).getBoolean("cloakAllowed")&&!cloak(own).getBoolean("equipped"),
                        "only owning rank enables native backpack action");
                commit(a,b,1-seat,Kind.UPGRADE_TALENT,talent,0);
                due(a,b,seat);int stock=cloak(own).getInt("cloakCharge"),other=cloak(peer).getInt("cloakCharge");
                long foreign=own.client.submit(Kind.TOGGLE_CLOAK,cloak(peer).getInt("handle"),0);await(()->own.rejected(foreign),a,b);
                check(cloak(own).getInt("cloakCharge")==stock&&cloak(peer).getInt("cloakCharge")==other,"foreign handle spends neither charge");
                toggle(a,b,seat);
                check(cloak(own).getBoolean("cloakActive")&&stealth(own,seat)&&stealth(peer,seat)&&!cloak(peer).getBoolean("cloakActive"),
                        "both wire views see only owner hidden");
                commit(a,b,seat,Kind.EQUIP_ITEM,cloak(own).getInt("handle"),6);
                check(cloak(own).getBoolean("equipped")&&cloak(own).getBoolean("cloakActive")&&stealth(own,seat)&&stealth(peer,seat),
                        "same physical active cloak remains hidden on equip");
                commit(a,b,seat,Kind.UNEQUIP_ITEM,cloak(own).getInt("handle"),0);
                check(!cloak(own).getBoolean("equipped")&&cloak(own).getBoolean("cloakAllowed")&&cloak(own).getBoolean("cloakActive")&&stealth(own,seat),
                        "same physical active cloak remains hidden in pack");
                toggle(a,b,1-seat);
                check(stealth(own,seat)&&stealth(peer,1-seat),"both independent active native cloaks");
                int charge=cloak(own).getInt("cloakCharge");
                own.close();await(()->peer.f().getBoolean("paused"),peer);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(peer,back),peer,back);
                    check(cloak(back).getInt("cloakCharge")==charge&&!cloak(back).getBoolean("equipped")&&cloak(back).getBoolean("cloakActive")
                            &&stealth(back,seat)&&stealth(back,1-seat),"resume exact personal backpack cloak and shared stealth states");
                    Remote x=seat==0?back:peer,y=seat==0?peer:back;
                    due(x,y,seat);float next=player(back.f(),seat).getFloat("nextTime");
                    toggle(x,y,seat);
                    check(player(back.f(),seat).getFloat("nextTime")==next&&!cloak(back).getBoolean("cloakActive")&&!stealth(back,seat)
                            &&stealth(peer,1-seat)&&cloak(peer).getBoolean("cloakActive"),"zero-time owner cancellation after reconnect only");
                }
                System.out.println("PASS real TCP actual Rogue Light Cloak rank, private handles, active same-owner equipment handoff, reconnect and instant cancel seat="+seat);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority error",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    public static final class AssassinNetworkSmoke {
        private static JsonValue item(Remote r,String type){
            for(JsonValue row:r.f().get("inventory"))if(type.equals(row.getString("knownType","")))return row;
            return null;
        }
        private static JsonValue talent(Remote r,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent t){
            for(JsonValue row:r.f().get("talents"))if(row.getInt("id")==t.ordinal()+1)return row;return null;
        }
        private static int prep(Remote r){
            for(JsonValue row:r.f().get("selfBuffDetails"))if(row.getInt("icon")==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.PREPARATION){
                check("NATIVE".equals(row.getString("mode")),"owner-safe native preparation tooltip");
                return Integer.parseInt(row.getString("metric"));
            }
            return -1;
        }
        private static void commit(Remote a,Remote b,int slot,Kind kind,int target,int qty,boolean privateTarget)throws Exception{
            due(a,b,slot);Remote d=slot==0?a:b,o=slot==0?b:a;int id=player(d.f(),slot).getInt("id");
            long rev=d.f().getLong("revision"),seq=d.client.submit(kind,target,qty);
            await(()->d.event(id,kind.name(),rev)!=null&&o.event(id,kind.name(),rev)!=null,a,b);
            JsonValue own=d.event(id,kind.name(),rev),other=o.event(id,kind.name(),rev);
            check(own.getLong("actionId")==other.getLong("actionId")&&own.getLong("inputSequence")==seq&&other.getLong("inputSequence")==-1,"shared action/private sequence");
            if(privateTarget)check(own.getInt("targetId")==-1&&other.getInt("targetId")==-1,"private selection never published");
            if(kind==Kind.PREPARED_ATTACK)check(own.getInt("from")!=own.getInt("to")&&own.getInt("to")==other.getInt("to"),"shared exact native blink landing");
            await(()->stable(a,b),a,b);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent lethal=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.ENHANCED_LETHALITY,
                    surprise=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.UNEXPECTED_STRIKE;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-assassin-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.AssassinSmoke.networkFixture(r,slot);server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"assassin-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote d=slot==0?a:b,o=slot==0?b:a;
                await(()->stable(a,b),a,b);
                check("ASSASSIN".equals(d.f().getString("subclass"))&&"ASSASSIN".equals(o.f().getString("subclass"))
                        &&talent(d,lethal).getInt("rank")==3&&talent(o,lethal).getInt("rank")==0,"both native selected subclasses, only owner talent");
                int handle=item(d,"MetamorphosisPrism").getInt("handle"),code=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.AssassinSmoke.code(lethal,surprise,3);
                due(a,b,1-slot);long forged=o.client.submit(Kind.SUBCLASS_PRISM,handle,code);await(()->o.rejected(forged),a,b);
                commit(a,b,slot,Kind.SUBCLASS_PRISM,handle,code,true);
                check(item(d,"MetamorphosisPrism")==null&&talent(d,lethal)==null&&talent(d,surprise).getInt("rank")==3
                        &&talent(o,lethal).getInt("rank")==0&&talent(o,surprise)==null,"physical prism and owner-only advanced semantic layout");
                toggle(a,b,slot);
                for(int n=0;n<30&&prep(d)<3;n++){
                    int current=d.f().getInt("dueSlot");check(current==0||current==1,"real native decision");
                    Remote who=current==slot?d:o;int id=player(who.f(),current).getInt("id");long rev=who.f().getLong("revision");
                    who.client.submit(Kind.WAIT,-1,0);
                    await(()->who.event(id,"WAIT",rev)!=null,a,b);await(()->stable(a,b),a,b);
                }
                check(prep(d)>=3&&prep(o)==-1,"personal native elapsed preparation, no peer private metric");
                due(a,b,slot);
                int target=-1,health=-1;
                for(JsonValue e:d.f().get("entities"))if(e.getBoolean("hostile")){target=e.getInt("id");health=e.getInt("hp");break;}
                check(target>0,"actual visible rat");
                int peerId=player(d.f(),1-slot).getInt("id");
                long denied=d.client.submit(Kind.PREPARED_ATTACK,peerId,0);await(()->d.rejected(denied),a,b);
                int saved=prep(d);
                d.close();await(()->o.f().getBoolean("paused"),o);
                try(Remote again=new Remote(server.port(),slot,slot==0?t0:t1)){
                    Remote x=slot==0?again:o,y=slot==0?o:again;
                    await(()->stable(x,y),x,y);
                    check(prep(again)==saved&&talent(again,surprise).getInt("rank")==3,"authenticated rejoin exact private preparation and replaced talent");
                    commit(x,y,slot,Kind.PREPARED_ATTACK,target,0,false);
                    check(prep(again)==-1&&prep(o)==-1&&!stealth(again,slot),"native strike consumes only actual stealth");
                    int hp=-1;for(JsonValue e:again.f().get("entities"))if(e.getInt("id")==target)hp=e.getInt("hp");
                    check(hp<health,"actual native melee damage to committed enemy");
                }
                System.out.println("PASS actual TCP assassin prism source/ownership, preparation visibility, FF default, rejoin and authoritative blink strike seat="+slot);
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }


    /** Native armor from the genuine D20 crown; role-gated fixture vs actual-class
     * diagnostic. No fake sockets or simulated damage/time engines. */

    public static final class CoopNinjaTransportNetworkSmoke {
        private static JsonValue ownLasher(Remote owner,int seat){
            for(JsonValue e:owner.f().get("entities"))if("RotLasher".equals(e.getString("type"))&&e.getInt("summonOwnerSlot")==seat)return e;
            return null;
        }
        private static JsonValue perform(Remote a,Remote b,int seat,Kind kind,int cell,int q)throws Exception{
            CoopMissileNetworkSmoke.due(a,b,seat);
            Remote owner=seat==0?a:b,peer=seat==0?b:a;
            int id=player(owner.f(),seat).getInt("id");long rev=owner.f().getLong("revision");
            long seq=owner.client.submit(kind,cell,q);
            await(()->owner.event(id,kind.name(),rev)!=null&&peer.event(id,kind.name(),rev)!=null,a,b);
            JsonValue e=owner.event(id,kind.name(),rev),p=peer.event(id,kind.name(),rev);
            check(e.getLong("inputSequence")==seq&&p.getLong("inputSequence")==-1&&e.getLong("actionId")==p.getLong("actionId")
                    &&e.getInt("targetId")==-1&&p.getInt("targetId")==-1,"real shared action with private authenticated sequence; no target handle leakage");
            await(()->stable(a,b),a,b);
            return e;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),mode=Integer.parseInt(args[1]);boolean actual=args.length>2&&args[2].equals("actual");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            int[][] line={null};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ninja-transport-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopNinjaSmoke.seed(),actual&&seat==0?HeroClass.NINJA:HeroClass.ROGUE,
                            actual&&seat==1?HeroClass.NINJA:HeroClass.ROGUE)){
                        line[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.CoopNinjaTransportSmoke.fixture(r,seat,mode,actual,true);
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();ready.countDown();}
            },"ninja-transport-authority");authority.start();
            if(!ready.await(60,java.util.concurrent.TimeUnit.SECONDS)||failure.get()!=null){server.close();authority.join(5000);throw new AssertionError("native transport fixture",failure.get());}
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                await(()->stable(a,b),a,b);Remote h=seat==0?a:b,p=seat==0?b:a;
                check(h.f().getInt("ninjaTransportMode")==mode&&h.f().getFloat("ninjaEnergy")==5f&&h.f().getInt("ninjaTransportCost")==1
                        &&h.f().getBoolean("ninjaTransportAllowed")&&p.f().getInt("ninjaTransportMode")==-1
                        &&p.f().getFloat("ninjaEnergy")==0&&!p.f().getBoolean("ninjaTransportAllowed"),"private original Ninja energy/cost/mode");
                CoopMissileNetworkSmoke.due(a,b,1-seat);
                long forgery=p.client.submit(Kind.NINJA_TRANSPORT,mode==0?line[0][2]:-1,mode);
                await(()->p.rejected(forgery),a,b);
                int peerHP=player(p.f(),1-seat).getInt("hp"),start=player(h.f(),seat).getInt("cell");
                JsonValue receipt=perform(a,b,seat,Kind.NINJA_TRANSPORT,mode==0?line[0][2]:-1,mode);
                check(h.f().getFloat("ninjaEnergy")==4f&&p.f().getFloat("ninjaEnergy")==0&&player(p.f(),1-seat).getInt("hp")==peerHP,
                        "exact native transport resource, peer untouched");
                int end=player(h.f(),seat).getInt("cell");
                check(end==(mode==0?line[0][2]:start)&&player(p.f(),seat).getInt("cell")==end,"both native clients agree actual actor location");
                if(mode==0)check(receipt.getInt("targetCell")==line[0][2],"native normal movement receipt target");
                if(mode==2)check(player(h.f(),seat).get("buffs").toString().contains("WaterSmooth"),"native water buff appears on owner's actual actor");
                if(mode==1){
                    JsonValue lasher=ownLasher(h,seat);
                    check(lasher!=null,"real native owned Lasher appears");
                    int id=lasher.getInt("id");
                    CoopMissileNetworkSmoke.due(a,b,1-seat);
                    long wrong=p.client.submit(Kind.NINJA_DISMISS,id,0);await(()->p.rejected(wrong),a,b);
                    perform(a,b,seat,Kind.NINJA_DISMISS,id,0);
                    for(JsonValue entity:h.f().get("entities"))check(entity.getInt("id")!=id,"actual owner dismisses exact native summon");
                    check(h.f().getFloat("ninjaEnergy")==4f,"native dismiss costs no energy");
                }
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                    check(back.f().getFloat("ninjaEnergy")==4f&&p.f().getFloat("ninjaEnergy")==0,"actual private energy after reconnect");
                }
                System.out.println("PASS native Ninja Transported dual TCP mode="+mode+" seat="+seat+" actual="+actual);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    public static final class CoopNinjaTaijutsuNetworkSmoke {
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),mode=Integer.parseInt(args[1]);boolean actual=args.length>2&&args[2].equals("actual");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            int[] target={-1,-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-taijutsu-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopNinjaSmoke.seed(),actual&&seat==0?HeroClass.NINJA:HeroClass.ROGUE,
                            actual&&seat==1?HeroClass.NINJA:HeroClass.ROGUE)){
                        Mob enemy=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.CoopNinjaTaijutsuSmoke.fixture(r,seat,mode,actual,true);
                        target[0]=enemy.id();target[1]=enemy.pos;
                        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(r.party.heroes()[seat],
                                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility.class,20);
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();ready.countDown();}
            },"taijutsu-native-authority");authority.start();
            if(!ready.await(60,java.util.concurrent.TimeUnit.SECONDS)||failure.get()!=null){server.close();authority.join(5000);throw new AssertionError("taijutsu fixture",failure.get());}
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                await(()->stable(a,b),a,b);Remote h=seat==0?a:b,p=seat==0?b:a;
                check(h.f().getInt("ninjaTransportMode")==mode&&h.f().getFloat("ninjaEnergy")==5f&&h.f().getInt("ninjaTaijutsuCost")==1
                        &&h.f().getBoolean("ninjaTaijutsuAllowed")&&p.f().getInt("ninjaTransportMode")==-1
                        &&p.f().getFloat("ninjaEnergy")==0&&p.f().getInt("ninjaTaijutsuCost")==0&&!p.f().getBoolean("ninjaTaijutsuAllowed"),
                        "only legitimate native Ninja receives own Taijutsu resource authorization");
                CoopMissileNetworkSmoke.due(a,b,1-seat);
                long forged=p.client.submit(Kind.NINJA_TAIJUTSU,target[0],mode);
                await(()->p.rejected(forged),a,b);
                CoopMissileNetworkSmoke.due(a,b,seat);
                long stale=h.client.submit(Kind.NINJA_TAIJUTSU,target[0],(mode+1)%3);
                await(()->h.rejected(stale),a,b);
                int hp=CoopMissileNetworkSmoke.enemy(h,target[1]).getInt("hp"),peerHp=player(p.f(),1-seat).getInt("hp");
                JsonValue receipt=CoopNinjaTransportNetworkSmoke.perform(a,b,seat,Kind.NINJA_TAIJUTSU,target[0],mode);
                check(receipt.get("castTrace").size==(mode==0?4:2)&&receipt.getInt("castColor")!=0&&receipt.getInt("targetCell")==-1,
                        "real committed attack geometry only, not raw target ID/position leakage");
                JsonValue own=CoopMissileNetworkSmoke.enemy(h,target[1]),other=CoopMissileNetworkSmoke.enemy(p,target[1]);
                String status=mode==0?"Vertigo":mode==1?"Roots":"Chill";
                check(own.getInt("hp")<hp&&other.getInt("hp")==own.getInt("hp")&&own.get("buffs").toString().contains(status)
                        &&other.get("buffs").toString().contains(status),"real native shared target health and status");
                check(h.f().getFloat("ninjaEnergy")==4f&&p.f().getFloat("ninjaEnergy")==0&&player(p.f(),1-seat).getInt("hp")==peerHp,
                        "real native hit cost and teammate safely unaffected");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                    check(back.f().getFloat("ninjaEnergy")==4f&&p.f().getFloat("ninjaEnergy")==0
                            &&CoopMissileNetworkSmoke.enemy(back,target[1]).getInt("hp")==own.getInt("hp"),"actual energy and native target HP after reconnect");
                }
                System.out.println("PASS native Ninja Taijutsu dual TCP mode="+mode+" seat="+seat+" actual="+actual);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    public static final class CoopNinjaThrowNetworkSmoke {
        private static JsonValue projectile(Remote owner,String source){
            String type=source.equals("box")?"Shuriken_Box":source.equals("bow")?"SpiritBow":"ThrowingKnife";
            for(JsonValue item:owner.f().get("inventory"))if(type.equals(item.getString("knownType","")))return item;
            throw new AssertionError("missing own physical projectile "+type);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),mode=Integer.parseInt(args[1]);String source=args[2];
            boolean actual=args.length>3&&args[3].equals("actual");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            int[] cell={-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ninja-throw-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopNinjaSmoke.seed(),actual&&seat==0?HeroClass.NINJA:HeroClass.ROGUE,
                            actual&&seat==1?HeroClass.NINJA:HeroClass.ROGUE)){
                        cell[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.CoopNinjaThrowSmoke.fixture(r,seat,mode,actual,3,source);
                        Mob enemy=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.CoopNinjaTaijutsuSmoke.rat(r,cell[0],1000);
                        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(r.party.heroes()[seat],
                                com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.LuckyCoin.LuckyStrikeTracker.class,100);
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();ready.countDown();}
            },"ninja-throw-native-authority");authority.start();
            if(!ready.await(60,java.util.concurrent.TimeUnit.SECONDS)||failure.get()!=null){server.close();authority.join(5000);throw new AssertionError("throw fixture",failure.get());}
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                await(()->stable(a,b),a,b);Remote h=seat==0?a:b,p=seat==0?b:a;
                check(h.f().getInt("ninjaTransportMode")==mode&&h.f().getFloat("ninjaEnergy")==5f&&h.f().getInt("ninjaThrowCost")==1
                        &&h.f().getBoolean("ninjaThrowAllowed")&&!h.f().getBoolean("ninjaThrowPending")&&h.f().getBoolean("ninjaThrowGasSafe")
                        &&p.f().getInt("ninjaThrowCost")==0&&!p.f().getBoolean("ninjaThrowAllowed")&&!p.f().getBoolean("ninjaThrowPending")
                        &&!p.f().getBoolean("ninjaThrowGasSafe"),"private authorization and exact original cost");
                CoopMissileNetworkSmoke.due(a,b,1-seat);
                long forged=p.client.submit(Kind.NINJA_THROW_PREPARE,-1,mode);await(()->p.rejected(forged),a,b);
                CoopMissileNetworkSmoke.due(a,b,seat);
                long stale=h.client.submit(Kind.NINJA_THROW_PREPARE,-1,(mode+1)%3);await(()->h.rejected(stale),a,b);
                int peerHp=player(p.f(),1-seat).getInt("hp"),hp=CoopMissileNetworkSmoke.enemy(h,cell[0]).getInt("hp");
                CoopNinjaTransportNetworkSmoke.perform(a,b,seat,Kind.NINJA_THROW_PREPARE,-1,mode);
                check(h.f().getFloat("ninjaEnergy")==4f&&h.f().getBoolean("ninjaThrowPending")&&!h.f().getBoolean("ninjaThrowAllowed")
                        &&p.f().getFloat("ninjaEnergy")==0&&!p.f().getBoolean("ninjaThrowPending"),"only owner charge and pending state");
                long duplicate=h.client.submit(Kind.NINJA_THROW_PREPARE,-1,mode);await(()->h.rejected(duplicate),a,b);
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    Remote x=seat==0?back:p,y=seat==0?p:back;
                    await(()->stable(x,y),x,y);
                    check(back.f().getFloat("ninjaEnergy")==4f&&back.f().getBoolean("ninjaThrowPending")
                            &&!p.f().getBoolean("ninjaThrowPending"),"authenticated rejoin retains exact personal native state");
                    CoopMissileNetworkSmoke.due(x,y,seat);
                    JsonValue item=projectile(back,source);
                    Kind kind=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.CoopNinjaThrowSmoke.kind(source);
                    long ff=back.client.submit(kind,item.getInt("handle"),player(p.f(),1-seat).getInt("cell"));await(()->back.rejected(ff),x,y);
                    check(back.f().getBoolean("ninjaThrowPending"),"denied peer target does not consume pending");
                    int quantity=item.getInt("quantity");
                    JsonValue receipt=CoopNinjaTransportNetworkSmoke.perform(x,y,seat,kind,item.getInt("handle"),cell[0]);
                    check(receipt.getInt("targetCell")==cell[0]&&receipt.get("castTrace").size>=2,"real native missile trajectory");
                    JsonValue own=CoopMissileNetworkSmoke.enemy(back,cell[0]),other=CoopMissileNetworkSmoke.enemy(p,cell[0]);
                    check(own.getInt("hp")<hp&&other.getInt("hp")==own.getInt("hp")
                            &&!back.f().getBoolean("ninjaThrowPending")&&!p.f().getBoolean("ninjaThrowPending")
                            &&back.f().getFloat("ninjaEnergy")==4f&&player(p.f(),1-seat).getInt("hp")==peerHp,
                            "both views agree true attack, personal marker once, peer unharmed");
                    if(mode==0)check(CoopMissileNetworkSmoke.hasBuff(own,"Bleeding")&&CoopMissileNetworkSmoke.hasBuff(other,"Cripple"),
                            "both views show real original normal terrain status");
                    if(source.equals("knife"))check(projectile(back,source).getInt("quantity")==quantity-1,"physical original missile removed exactly once");
                }
                System.out.println("PASS native Ninja Throw dual TCP mode="+mode+" seat="+seat+" source="+source+" actual="+actual);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    public static final class CoopNinjaCloudNetworkSmoke {
        private static final int BOTH=(1<<29)|8;
        private static JsonValue enemyAt(JsonValue frame,int cell){
            for(JsonValue e:frame.get("entities"))if(e.getInt("cell")==cell&&e.getInt("slot",-1)<0)return e;
            throw new AssertionError("missing real target at "+cell);
        }
        private static int hazards(JsonValue frame,int cell){
            JsonValue a=frame.get("hazards");
            for(int i=0;i<a.size;i+=2)if(a.getInt(i)==cell)return a.getInt(i+1);
            return 0;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            int[] cells={-1,-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),
                            Files.createTempDirectory("tpd-ninja-cloud-native-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopNinjaSmoke.seed(),HeroClass.ROGUE,HeroClass.ROGUE)){
                        cells[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.CoopNinjaThrowSmoke.fixture(r,seat,2,false,3,"knife");
                        cells[1]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.CoopNinjaThrowSmoke.seedNewClouds(r,seat);
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.CoopNinjaTaijutsuSmoke.rat(r,cells[0],1000);
                        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(r.party.heroes()[seat],
                                com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.LuckyCoin.LuckyStrikeTracker.class,100);
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();ready.countDown();}
            },"ninja-cloud-native-authority");authority.start();
            if(!ready.await(60,java.util.concurrent.TimeUnit.SECONDS)||failure.get()!=null){
                server.close();authority.join(5000);throw new AssertionError("cloud fixture",failure.get());
            }
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                await(()->stable(a,b),a,b);
                Remote h=seat==0?a:b,p=seat==0?b:a;
                check((hazards(h.f(),cells[1])&BOTH)==BOTH&&(hazards(p.f(),cells[1])&BOTH)==BOTH
                        &&h.f().getBoolean("ninjaGasCaptureAllowed")&&!p.f().getBoolean("ninjaGasCaptureAllowed"),
                        "actual source clouds visible, private capture permission only");
                CoopNinjaTransportNetworkSmoke.perform(a,b,seat,Kind.NINJA_TRANSPORT,-1,2);
                check((hazards(h.f(),cells[1])&BOTH)==0&&(hazards(p.f(),cells[1])&BOTH)==0
                        &&h.f().getFloat("ninjaEnergy")==4f&&p.f().getFloat("ninjaEnergy")==0f,
                        "both views agree actual captured cloud cells and exact energy");
                CoopNinjaTransportNetworkSmoke.perform(a,b,seat,Kind.NINJA_THROW_PREPARE,-1,2);
                check(h.f().getBoolean("ninjaThrowPending")&&h.f().getFloat("ninjaEnergy")==3f
                        &&!p.f().getBoolean("ninjaThrowPending"),"actual private prepared one-use gas");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    Remote x=seat==0?back:p,y=seat==0?p:back;
                    await(()->stable(x,y),x,y);
                    check(back.f().getBoolean("ninjaThrowPending")&&back.f().getFloat("ninjaEnergy")==3f
                            &&back.f().getBoolean("ninjaThrowGasSafe"),"authenticated rejoin preserves held clouds and marker");
                    CoopMissileNetworkSmoke.due(x,y,seat);
                    JsonValue item=CoopNinjaThrowNetworkSmoke.projectile(back,"knife");
                    int quantity=item.getInt("quantity"),actor=player(back.f(),seat).getInt("id");
                    int hp=CoopMissileNetworkSmoke.enemy(back,cells[0]).getInt("hp"),peerHp=player(p.f(),1-seat).getInt("hp");
                    long rev=back.f().getLong("revision");
                    CoopNinjaTransportNetworkSmoke.perform(x,y,seat,Kind.THROW_MISSILE,item.getInt("handle"),cells[0]);
                    JsonValue receipt=FractionalClockNetworkSmoke.receipt(back,actor,Kind.THROW_MISSILE,rev);
                    JsonValue peerReceipt=FractionalClockNetworkSmoke.receipt(p,actor,Kind.THROW_MISSILE,rev);
                    check(receipt!=null&&peerReceipt!=null,"both actual committed cloud frames");
                    FractionalClockNetworkSmoke.checkViews(receipt,peerReceipt);
                    check((hazards(receipt,cells[0])&BOTH)==BOTH&&(hazards(peerReceipt,cells[0])&BOTH)==BOTH
                            &&enemyAt(receipt,cells[0]).getInt("hp")<hp
                            &&player(receipt,1-seat).getInt("hp")==peerHp
                            &&!receipt.getBoolean("ninjaThrowPending")&&!peerReceipt.getBoolean("ninjaThrowPending")
                            &&receipt.getFloat("ninjaEnergy")==3f
                            &&CoopNinjaThrowNetworkSmoke.projectile(back,"knife").getInt("quantity")==quantity-1,
                            "same native release both clients, both actual cloud hazards and one physical projectile");
                }
                System.out.println("PASS native Ninja SmokeScreen/StenchGas dual TCP and reconnect seat="+seat);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    public static final class CoopNinjaNetworkSmoke {
        static JsonValue gun(Remote r){
            for(JsonValue item:r.f().get("inventory"))if("Tatteki".equals(item.getString("knownType","")))return item;
            throw new AssertionError("actual Tatteki inventory");
        }
        static boolean validGun(Remote r){return gun(r).getBoolean("tattekiAllowed");}
        static JsonValue bomb(Remote r){
            for(JsonValue item:r.f().get("inventory"))if(item.getBoolean("tattekiBombCandidate",false))return item;
            throw new AssertionError("missing own bomb");
        }
        static void payload(int seat)throws Exception{
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.atomic.AtomicInteger cell=new java.util.concurrent.atomic.AtomicInteger();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-tatteki-load-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopNinjaSmoke.seed(),HeroClass.ROGUE,HeroClass.ROGUE)){
                        cell.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopTattekiLoadSmoke.fixture(r,seat));
                        for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero h:r.party.heroes())h.HP=h.HT=1000;
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();ready.countDown();}
            },"tatteki-payload-authority");
            authority.start();
            if(!ready.await(60,java.util.concurrent.TimeUnit.SECONDS)||failure.get()!=null){server.close();authority.join(5000);throw new AssertionError("payload setup",failure.get());}
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                await(()->stable(a,b),a,b);
                Remote h=seat==0?a:b,p=seat==0?b:a;
                check(gun(h).getBoolean("tattekiLoadAllowed")&&gun(p).getBoolean("tattekiLoadAllowed")
                        &&bomb(h).getInt("quantity")==2&&bomb(p).getInt("quantity")==1,"private original load choices");
                reachTurn(a,b,seat);
                long forged=h.client.submit(Kind.LOAD_TATTEKI,gun(h).getInt("handle"),bomb(p).getInt("handle"));
                await(()->h.rejected(forged),a,b);
                CoopClericNetworkSmoke.FriarSpray.perform(a,b,seat,Kind.LOAD_TATTEKI,gun(h).getInt("handle"),bomb(h).getInt("handle"));
                check(gun(h).getInt("tattekiBombs")==3&&gun(p).getInt("tattekiBombs")==0&&bomb(h).getInt("quantity")==1,"private physical load and rank count");
                CoopClericNetworkSmoke.FriarSpray.perform(a,b,1-seat,Kind.LOAD_TATTEKI,gun(p).getInt("handle"),bomb(p).getInt("handle"));
                check(gun(p).getInt("tattekiBombs")==1&&gun(h).getInt("tattekiBombs")==3,"both independent native payloads");
                int peerHp=player(h.f(),1-seat).getInt("hp"),before=CoopMissileNetworkSmoke.enemy(h,cell.get()).getInt("hp");
                CoopClericNetworkSmoke.FriarSpray.perform(a,b,seat,Kind.SHOOT_TATTEKI,gun(h).getInt("handle"),cell.get());
                check(gun(h).getInt("tattekiBombs")==2&&gun(p).getInt("tattekiBombs")==1
                        &&CoopMissileNetworkSmoke.enemy(h,cell.get()).getInt("hp")<before
                        &&player(h.f(),1-seat).getInt("hp")==peerHp&&player(p.f(),1-seat).getInt("hp")==peerHp,"real blast and private count, default peer protection");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                    check(gun(back).getInt("tattekiBombs")==2&&gun(p).getInt("tattekiBombs")==1,"native remaining payload reconnect");
                }
                System.out.println("PASS dual TCP Tatteki original bomb load, shot, reconnect seat "+seat);
            }finally{server.close();authority.join(5000);if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
        static void tatteki(int seat)throws Exception{
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.atomic.AtomicInteger cell=new java.util.concurrent.atomic.AtomicInteger();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-tatteki-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopNinjaSmoke.seed(),HeroClass.ROGUE,HeroClass.ROGUE)){
                        cell.set(CoopNinjaSmoke.prepareTatteki(r,seat,false));ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();ready.countDown();}
            },"tatteki-authority");
            authority.start();
            if(!ready.await(60,java.util.concurrent.TimeUnit.SECONDS)||failure.get()!=null){server.close();authority.join(5000);throw new AssertionError("tatteki fixture setup",failure.get());}
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                await(()->stable(a,b),a,b);
                Remote h=seat==0?a:b,p=seat==0?b:a;
                check(validGun(h)&&validGun(p)&&gun(h).getInt("equippedSlot")==2&&gun(p).getInt("equippedSlot")==2,"both native physical secondary permissions");
                check(CoopMissileNetworkSmoke.enemy(h,cell.get()).getInt("fixMarkOwners")==3&&CoopMissileNetworkSmoke.enemy(p,cell.get()).getInt("fixMarkOwners")==3,"one replicated dual-owner mark");
                reachTurn(a,b,1-seat);
                long forged=p.client.submit(Kind.SHOOT_TATTEKI,gun(h).getInt("handle"),cell.get());await(()->p.rejected(forged),a,b);
                reachTurn(a,b,seat);
                long rev=h.f().getLong("revision");int actor=player(h.f(),seat).getInt("id");
                long seq=h.client.submit(Kind.SHOOT_TATTEKI,gun(h).getInt("handle"),cell.get());
                await(()->h.event(actor,"SHOOT_TATTEKI",rev)!=null&&p.event(actor,"SHOOT_TATTEKI",rev)!=null,a,b);
                JsonValue e=h.event(actor,"SHOOT_TATTEKI",rev),q=p.event(actor,"SHOOT_TATTEKI",rev);
                check(e.getLong("inputSequence")==seq&&q.getLong("inputSequence")==-1&&e.getLong("actionId")==q.getLong("actionId")
                        &&q.getInt("targetId")==-1&&q.getInt("targetCell")==cell.get(),"private gun handle, exact shared fire event");
                await(()->stable(a,b),a,b);
                check(!validGun(h)&&validGun(p)&&CoopMissileNetworkSmoke.enemy(h,cell.get()).getInt("fixMarkOwners")==1<<(1-seat)
                        &&CoopMissileNetworkSmoke.enemy(p,cell.get()).getInt("fixMarkOwners")==1<<(1-seat),"only shooter cooldown and only own mark spent");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(seat==0?back:p,seat==0?p:back),back,p);
                    check(!validGun(back)&&validGun(p)&&CoopMissileNetworkSmoke.enemy(back,cell.get()).getInt("fixMarkOwners")==1<<(1-seat),"exact cooldown and mark reconnect");
                }
                System.out.println("PASS native dual TCP Tatteki actor and reconnect seat "+seat);
            }finally{server.close();authority.join(5000);if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
        }

        static JsonValue food(Remote r){
            for(JsonValue i:r.f().get("inventory"))if("Food".equals(i.getString("knownType",""))&&i.getBoolean("throwItemAllowed"))return i;
            throw new AssertionError("missing private physical throw");
        }
        static boolean feintBuff(Remote r,int seat){
            for(JsonValue b:player(r.f(),seat).get("buffs"))if("FeintCooldown".equals(b.asString()))return true;
            return false;
        }
        static void feint(int seat)throws Exception{
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.atomic.AtomicInteger target=new java.util.concurrent.atomic.AtomicInteger(-1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-feint-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopNinjaSmoke.seed(),seat==0?HeroClass.ROGUE:HeroClass.WARRIOR,seat==1?HeroClass.ROGUE:HeroClass.MAGE)){
                        target.set(CoopNinjaSmoke.prepareFeintTcp(r,seat));server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"feint-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                await(()->stable(a,b),a,b);Remote h=seat==0?a:b,p=seat==0?b:a;
                int cell=target.get(),id=food(h).getInt("handle"),qty=food(h).getInt("quantity");
                reachTurn(a,b,1-seat);long rejected=p.client.submit(Kind.THROW_ITEM,id,cell);await(()->p.rejected(rejected),a,b);
                reachTurn(a,b,seat);int actor=player(h.f(),seat).getInt("id");long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.THROW_ITEM,id,cell);
                await(()->h.event(actor,"THROW_ITEM",rev)!=null&&p.event(actor,"THROW_ITEM",rev)!=null,a,b);
                JsonValue own=h.event(actor,"THROW_ITEM",rev),peer=p.event(actor,"THROW_ITEM",rev);
                check(own.getLong("actionId")==peer.getLong("actionId")&&own.getLong("inputSequence")==seq&&peer.getLong("inputSequence")==-1&&peer.getInt("targetId")==-1,"physical private handle is not relayed");
                await(()->stable(a,b),a,b);
                check(food(h).getInt("quantity")==qty-1&&heapAt(h.f(),cell).getInt("itemQuantity")==1&&heapAt(p.f(),cell).getInt("itemQuantity")==1,"one original item, both see one grounded copy");
                check(feintBuff(h,seat)&&!feintBuff(p,1-seat),"personal original cooldown");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote rejoin=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(seat==0?rejoin:p,seat==0?p:rejoin),p,rejoin);
                    check(food(rejoin).getInt("quantity")==qty-1&&heapAt(rejoin.f(),cell).getInt("itemQuantity")==1&&feintBuff(rejoin,seat),"exact item and personal cooldown reconnect");
                }
                System.out.println("PASS native mundane throw + FEINT two TCP seat "+seat);
            }finally{
                server.close();authority.join(5000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
        static JsonValue sword(JsonValue f){
            for(JsonValue row:f.get("selfBuffDetails"))if(row.getInt("icon")==BuffIndicator.ONESWORD)return row;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);if(args.length>1&&args[1].equals("payload")){payload(seat);return;}if(args.length>1&&args[1].equals("tatteki")){tatteki(seat);return;}if(args.length>1&&args[1].equals("feint")){feint(seat);return;}boolean actual=args.length>1&&args[1].equals("actual");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ninja-tcp-"),"0.3.2fix1",1006);
                    HeroClass type=actual?HeroClass.NINJA:HeroClass.ROGUE;
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopNinjaSmoke.seed(),seat==0?type:HeroClass.WARRIOR,seat==1?type:HeroClass.MAGE)){
                        CoopNinjaSmoke.prepareArmor(r,seat,actual);
                        r.party.refreshVision();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"ninja-authority");
            authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                await(()->stable(a,b),a,b);Remote h=seat==0?a:b,p=seat==0?b:a;
                check(h.f().getInt("armorAbility")==3&&h.f().getBoolean("armorActionAllowed")
                        &&p.f().getInt("armorAbility")==0,"personal native OneSword permission");
                reachTurn(a,b,1-seat);
                long forged=p.client.submit(Kind.ACTIVATE_ARMOR_ABILITY,-1,0);await(()->p.rejected(forged),a,b);
                reachTurn(a,b,seat);
                long rev=h.f().getLong("revision");
                int actor=player(h.f(),seat).getInt("id");
                long seq=h.client.submit(Kind.ACTIVATE_ARMOR_ABILITY,-1,0);
                await(()->h.event(actor,"ACTIVATE_ARMOR_ABILITY",rev)!=null&&p.event(actor,"ACTIVATE_ARMOR_ABILITY",rev)!=null,a,b);
                JsonValue oe=h.event(actor,"ACTIVATE_ARMOR_ABILITY",rev),pe=p.event(actor,"ACTIVATE_ARMOR_ABILITY",rev);
                check(oe.getLong("actionId")==pe.getLong("actionId")&&oe.getLong("inputSequence")==seq&&pe.getLong("inputSequence")==-1,"one native replicated action and owner sequence only");
                await(()->stable(a,b),a,b);
                JsonValue own=sword(h.f());
                check(own!=null&&sword(p.f())==null&&own.getString("mode").equals("NATIVE")&&own.getFloat("turns")>8f,"precise original owner duration, no peer self buff");
                float turns=own.getFloat("turns");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote rejoin=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(seat==0?rejoin:p,seat==0?p:rejoin),p,rejoin);
                    check(sword(rejoin.f())!=null&&sword(p.f())==null
                            &&Math.abs(sword(rejoin.f()).getFloat("turns")-turns)<.01f,"native owner duration unchanged across reconnect");
                }
                System.out.println("PASS Ninja native OneSword two TCP seats "+seat+" actual="+actual);
            }finally{
                server.close();authority.join(5000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }
    public static final class DeathMarkNetworkSmoke {
        static void choose(Remote a,Remote b,int seat)throws Exception{
            reachTurn(a,b,seat);Remote h=seat==0?a:b,p=seat==0?b:a;
            int id=player(h.f(),seat).getInt("id");long rev=h.f().getLong("revision");
            long seq=h.client.submit(Kind.CHOOSE_ARMOR_ABILITY,2,0);
            await(()->h.event(id,"CHOOSE_ARMOR_ABILITY",rev)!=null&&p.event(id,"CHOOSE_ARMOR_ABILITY",rev)!=null,a,b);
            check(h.event(id,"CHOOSE_ARMOR_ABILITY",rev).getLong("inputSequence")==seq
                    &&p.event(id,"CHOOSE_ARMOR_ABILITY",rev).getLong("inputSequence")==-1,"actual private crown selection");
            await(()->stable(a,b),a,b);
        }
        static JsonValue marked(JsonValue f,int cell){
            for(JsonValue entity:f.get("entities"))if(entity.getInt("cell")==cell){
                for(JsonValue b:entity.get("buffs"))if("DeathMarkTracker".equals(b.asString()))return entity;
            }
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch formed=new java.util.concurrent.CountDownLatch(1);int[] cell={-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-death-mark-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                        cell[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.DeathMarkSmoke.fixture(r,seat);
                        formed.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);formed.countDown();server.close();}
            },"death-mark-authority");authority.start();
            try{
                check(formed.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual two native rogues formed");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    choose(a,b,seat);
                    choose(a,b,1-seat);
                    reachTurn(a,b,seat);
                    JsonValue initial=h.f();
                    float charge=initial.getFloat("armorCharge"),cost=initial.getFloat("armorChargeUse");
                    int actor=player(initial,seat).getInt("id");long rev=initial.getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,cell[0],0);
                    await(()->FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null
                            &&FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null,a,b);
                    JsonValue own=FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev),
                              peer=FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev);
                    FractionalClockNetworkSmoke.checkViews(own,peer);
                    check(own.get("event").getLong("inputSequence")==seq&&peer.get("event").getLong("inputSequence")==-1
                            &&own.get("event").getLong("actionId")==peer.get("event").getLong("actionId"),"one authoritative native cast");
                    check(Math.abs(player(own,seat).getFloat("nextTime")-player(initial,seat).getFloat("nextTime"))<.001f
                            &&Math.abs(player(own,1-seat).getFloat("nextTime")-player(initial,1-seat).getFloat("nextTime"))<.001f
                            &&Math.abs(own.getFloat("armorCharge")-charge+cost)<.001f,"zero native time and exact personal charge");
                    check(marked(own,cell[0])!=null&&marked(peer,cell[0])!=null,"both authentic views contain same original mark");
                    reachTurn(a,b,1-seat);
                    float otherCharge=p.f().getFloat("armorCharge");long reject=p.client.submit(Kind.TARGET_ARMOR_ABILITY,cell[0],0);
                    await(()->p.rejected(reject)||p.ack(reject,false),a,b);
                    await(()->stable(a,b),a,b);
                    check(Math.abs(p.f().getFloat("armorCharge")-otherCharge)<.001f&&marked(p.f(),cell[0])!=null,"competing mark rejected, unchanged charge and actor");
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote restored=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(seat==0?restored:p,seat==0?p:restored),restored,p);
                        check(marked(restored.f(),cell[0])!=null&&marked(p.f(),cell[0])!=null
                                &&marked(restored.f(),cell[0]).getInt("id")==marked(p.f(),cell[0]).getInt("id"),"native mark exact entity on reconnect");
                    }
                    System.out.println("PASS actual native Death Mark TCP zero-time, private cost, conflict and reconnect seat="+seat);
                }
            }finally{
                server.close();authority.join(5000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }


    public static final class ShadowCloneNetworkSmoke {
        static JsonValue clone(JsonValue frame,int seat){
            for(JsonValue e:frame.get("entities"))if("ShadowAlly".equals(e.getString("type"))&&e.getInt("summonOwnerSlot",-1)==seat)return e;
            return null;
        }
        static void spawn(Remote a,Remote b,int seat)throws Exception{
            reachTurn(a,b,seat);Remote h=seat==0?a:b,p=seat==0?b:a;
            JsonValue pre=h.f();int actor=player(pre,seat).getInt("id");long rev=pre.getLong("revision");
            long seq=h.client.submit(Kind.ACTIVATE_ARMOR_ABILITY,-1,0);
            await(()->FractionalClockNetworkSmoke.receipt(h,actor,Kind.ACTIVATE_ARMOR_ABILITY,rev)!=null
                    &&FractionalClockNetworkSmoke.receipt(p,actor,Kind.ACTIVATE_ARMOR_ABILITY,rev)!=null,a,b);
            JsonValue own=FractionalClockNetworkSmoke.receipt(h,actor,Kind.ACTIVATE_ARMOR_ABILITY,rev),
                      peer=FractionalClockNetworkSmoke.receipt(p,actor,Kind.ACTIVATE_ARMOR_ABILITY,rev);
            FractionalClockNetworkSmoke.checkViews(own,peer);
            check(own.get("event").getLong("inputSequence")==seq&&peer.get("event").getLong("inputSequence")==-1,
                    "actual private summon receipt");
            check(Math.abs(own.getFloat("armorCharge")-pre.getFloat("armorCharge")+pre.getFloat("armorChargeUse"))<.001f
                    &&Math.abs(player(own,seat).getFloat("nextTime")-player(pre,seat).getFloat("nextTime")-1)<.001f,
                  "one exact native charge and summon tick");
            check(clone(own,seat)!=null&&"ShadowSprite".equals(clone(own,seat).getString("spriteType"))
                    &&own.getBoolean("armorTargeting"),"actual owner native clone token");
            await(()->stable(a,b),a,b);
        }

        static void swap(Remote a,Remote b,int seat)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;
            for(int i=0;i<16;i++){
                reachTurn(a,b,seat);
                JsonValue pre=h.f(),ally=clone(pre,seat);int w=pre.getInt("width"),cell=player(pre,seat).getInt("cell");
                if(ally!=null){
                    int dest=ally.getInt("cell");
                    int distance=Math.max(Math.abs(cell%w-dest%w),Math.abs(cell/w-dest/w));
                    if(distance==1){
                        int actor=player(pre,seat).getInt("id"),id=ally.getInt("id");
                        long rev=pre.getLong("revision"),seq=h.client.submit(Kind.SHADOW_CLONE_SWAP,id,0);
                        await(()->FractionalClockNetworkSmoke.receipt(h,actor,Kind.SHADOW_CLONE_SWAP,rev)!=null
                                &&FractionalClockNetworkSmoke.receipt(p,actor,Kind.SHADOW_CLONE_SWAP,rev)!=null,a,b);
                        JsonValue own=FractionalClockNetworkSmoke.receipt(h,actor,Kind.SHADOW_CLONE_SWAP,rev),
                                  peer=FractionalClockNetworkSmoke.receipt(p,actor,Kind.SHADOW_CLONE_SWAP,rev);
                        FractionalClockNetworkSmoke.checkViews(own,peer);
                        check(own.get("event").getLong("inputSequence")==seq&&peer.get("event").getLong("inputSequence")==-1
                                &&player(own,seat).getInt("cell")==dest&&clone(own,seat)!=null&&clone(own,seat).getInt("cell")==cell,
                                "two sockets actual native owner-clone swap");
                        check(Math.abs(player(own,seat).getFloat("nextTime")-player(pre,seat).getFloat("nextTime")-1)<.001f
                                &&Math.abs(own.getFloat("armorCharge")-pre.getFloat("armorCharge"))<.001f,
                                "native socket adjacent swap one tick and zero charge");
                        return;
                    }
                }
                long rev=pre.getLong("revision");int actor=player(pre,seat).getInt("id");
                check(h.client.submit(Kind.WAIT,-1,0)>=0,"owner waits for actual following clone");
                await(()->h.event(actor,"WAIT",rev)!=null,a,b);
            }
            throw new AssertionError("native following clone did not arrive for socket swap");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch formed=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-clone-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.ShadowCloneSmoke.fixture(r,seat);
                        formed.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);formed.countDown();server.close();}
            },"shadow-clone-authority");authority.start();
            try{
                check(formed.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual two native rogues formed");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    spawn(a,b,seat);spawn(a,b,1-seat);
                    reachTurn(a,b,seat);
                    JsonValue pre=h.f();int actor=player(pre,seat).getInt("id"),cell=player(pre,seat).getInt("cell");
                    check(clone(pre,seat)!=null,"native owner visible");
                    int id=clone(pre,seat).getInt("id");long rev=pre.getLong("revision");
                    long seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,cell,0);
                    await(()->FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null
                            &&FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null,a,b);
                    JsonValue own=FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev),
                              peer=FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev);
                    FractionalClockNetworkSmoke.checkViews(own,peer);
                    check(own.get("event").getLong("inputSequence")==seq&&peer.get("event").getLong("inputSequence")==-1
                            &&own.get("event").getLong("actionId")==peer.get("event").getLong("actionId"),"one authentic owner native follow command");
                    check(Math.abs(player(own,seat).getFloat("nextTime")-player(pre,seat).getFloat("nextTime"))<.001f
                            &&Math.abs(own.getFloat("armorCharge")-pre.getFloat("armorCharge"))<.001f,
                            "zero native command time and charge");
                    swap(a,b,seat);
                    reachTurn(a,b,1-seat);
                    check(clone(p.f(),1-seat)!=null,"peer has independent actor");
                    int peerId=clone(p.f(),1-seat).getInt("id");
                    long reject=p.client.submit(Kind.SHADOW_CLONE_SWAP,id,0);
                    await(()->p.rejected(reject)||p.ack(reject,false),a,b);
                    await(()->stable(a,b),a,b);
                    check(clone(p.f(),1-seat)!=null&&clone(p.f(),1-seat).getInt("id")==peerId,"forged other-owner swap rejected");
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote restored=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(seat==0?restored:p,seat==0?p:restored),restored,p);
                        check(clone(restored.f(),seat)!=null&&clone(restored.f(),seat).getInt("id")==id,
                              "actual native clone retained on owner reconnect");
                    }
                    System.out.println("PASS native Shadow Clone TCP original charge/time, private follow, native swap and cross-seat rejection seat="+seat);
                }
            }finally{
                server.close();authority.join(5000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    public static final class ShadowCloneGearNetworkSmoke {
        static JsonValue burning(JsonValue frame,int cell){
            for(JsonValue e:frame.get("entities"))if(e.getInt("cell")==cell&&"Rat".equals(e.getString("type")))
                for(JsonValue effect:e.get("buffs"))if("Burning".equals(effect.asString()))return e;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch formed=new java.util.concurrent.CountDownLatch(1);int[] target={-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-copy-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                        target[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.ShadowCloneGearSmoke.networkFixture(r,seat);
                        formed.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);formed.countDown();server.close();}
            },"shadow-copy-authority");authority.start();
            try{
                check(formed.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native copied-gear fixture formed");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    reachTurn(a,b,seat);
                    int actor=player(h.f(),seat).getInt("id");long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target[0],0);
                    await(()->FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null
                            &&FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null,a,b);
                    JsonValue own=FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev),
                              peer=FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev);
                    check(own.get("event").getLong("inputSequence")==seq&&peer.get("event").getLong("inputSequence")==-1,
                            "actual native copied-gear attack command");
                    for(int i=0;i<24;i++){
                        await(()->stable(a,b),a,b);
                        if(burning(h.f(),target[0])!=null&&burning(p.f(),target[0])!=null)break;
                        Remote due=a.f().getInt("dueSlot")==0?a:b;
                        int id=player(due.f(),due.client.slot()).getInt("id");long before=due.f().getLong("revision");
                        check(due.client.submit(Kind.WAIT,-1,0)>=0,"actual actor wait for native copied proc");
                        await(()->due.event(id,"WAIT",before)!=null,a,b);
                    }
                    check(burning(h.f(),target[0])!=null&&burning(p.f(),target[0])!=null
                            &&burning(h.f(),target[0]).getInt("id")==burning(p.f(),target[0]).getInt("id")
                            &&burning(h.f(),target[0]).getInt("hp")<5000,"both sockets see actual copied native fire and damage");
                    System.out.println("PASS native copied Blazing from actual owner command and actor TCP seat="+seat);
                }
            }finally{
                server.close();authority.join(5000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }
    public static final class ShadowCloneMoreGearNetworkSmoke {
        static JsonValue poisoned(JsonValue frame,int cell){
            for(JsonValue e:frame.get("entities"))if(e.getInt("cell")==cell&&"Rat".equals(e.getString("type")))
                for(JsonValue effect:e.get("buffs"))if("Poison".equals(effect.asString()))return e;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch formed=new java.util.concurrent.CountDownLatch(1);int[] target={-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-more-gear-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                        target[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.ShadowCloneMoreGearSmoke.networkFixture(r,seat);
                        formed.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);formed.countDown();server.close();}
            },"shadow-more-gear-authority");authority.start();
            try{
                check(formed.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native copied-gear fixture formed");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    reachTurn(a,b,seat);
                    int actor=player(h.f(),seat).getInt("id");long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target[0],0);
                    await(()->FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null
                            &&FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null,a,b);
                    JsonValue own=FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev),
                              peer=FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev);
                    check(own.get("event").getLong("inputSequence")==seq&&peer.get("event").getLong("inputSequence")==-1,
                            "actual native copied-gear attack command");
                    for(int i=0;i<48;i++){
                        await(()->stable(a,b),a,b);
                        if(poisoned(h.f(),target[0])!=null&&poisoned(p.f(),target[0])!=null)break;
                        Remote due=a.f().getInt("dueSlot")==0?a:b;
                        int id=player(due.f(),due.client.slot()).getInt("id");long before=due.f().getLong("revision");
                        check(due.client.submit(Kind.WAIT,-1,0)>=0,"actual actor wait for native copied proc");
                        await(()->due.event(id,"WAIT",before)!=null,a,b);
                    }
                    check(poisoned(h.f(),target[0])!=null&&poisoned(p.f(),target[0])!=null
                            &&poisoned(h.f(),target[0]).getInt("id")==poisoned(p.f(),target[0]).getInt("id")
                            &&poisoned(h.f(),target[0]).getInt("hp")<5000,"both sockets see actual copied native poison and damage");
                    System.out.println("PASS native copied Venomous from actual owner command and actor TCP seat="+seat);
                }
            }finally{
                server.close();authority.join(5000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }
    public static final class ShadowCloneThirdGearNetworkSmoke {
        static JsonValue corroded(JsonValue frame,int cell){
            for(JsonValue e:frame.get("entities"))if(e.getInt("cell")==cell&&"Rat".equals(e.getString("type")))
                for(JsonValue effect:e.get("buffs"))if("Corrosion".equals(effect.asString()))return e;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch formed=new java.util.concurrent.CountDownLatch(1);int[] target={-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-third-gear-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                        target[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.ShadowCloneThirdGearSmoke.networkFixture(r,seat);
                        formed.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);formed.countDown();server.close();}
            },"shadow-third-gear-authority");authority.start();
            try{
                check(formed.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native copied-gear fixture formed");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    reachTurn(a,b,seat);
                    int actor=player(h.f(),seat).getInt("id");long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target[0],0);
                    await(()->FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null
                            &&FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null,a,b);
                    JsonValue own=FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev),
                              peer=FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev);
                    check(own.get("event").getLong("inputSequence")==seq&&peer.get("event").getLong("inputSequence")==-1,
                            "actual native copied-gear attack command");
                    for(int i=0;i<48;i++){
                        await(()->stable(a,b),a,b);
                        if(corroded(h.f(),target[0])!=null&&corroded(p.f(),target[0])!=null)break;
                        Remote due=a.f().getInt("dueSlot")==0?a:b;
                        int id=player(due.f(),due.client.slot()).getInt("id");long before=due.f().getLong("revision");
                        check(due.client.submit(Kind.WAIT,-1,0)>=0,"actual actor wait for native copied proc");
                        await(()->due.event(id,"WAIT",before)!=null,a,b);
                    }
                    check(corroded(h.f(),target[0])!=null&&corroded(p.f(),target[0])!=null
                            &&corroded(h.f(),target[0]).getInt("id")==corroded(p.f(),target[0]).getInt("id")
                            &&corroded(h.f(),target[0]).getInt("hp")<5000,"both sockets see actual copied native corrosion and damage");
                    System.out.println("PASS native copied Corrosion from actual owner command and actor TCP seat="+seat);
                }
            }finally{
                server.close();authority.join(5000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }
    public static final class ShadowCloneOrdinaryGearNetworkSmoke {
        static JsonValue rat(JsonValue frame,int cell){
            for(JsonValue e:frame.get("entities"))if(e.getInt("cell")==cell&&"Rat".equals(e.getString("type")))return e;
            return null;
        }
        static boolean damaged(Remote remote,int cell){
            JsonValue e=rat(remote.f(),cell);return e!=null&&e.getInt("hp")<5000;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch formed=new java.util.concurrent.CountDownLatch(1);int[] target={-1,-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-ordinary-gear-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                        int[] cells=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.ShadowCloneOrdinaryGearSmoke.networkFixture(r,seat);target[0]=cells[0];target[1]=cells[1];
                        formed.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);formed.countDown();server.close();}
            },"shadow-ordinary-gear-authority");authority.start();
            try{
                check(formed.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native copied-gear fixture formed");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    reachTurn(a,b,seat);
                    int actor=player(h.f(),seat).getInt("id");long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target[0],0);
                    await(()->FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null
                            &&FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null,a,b);
                    JsonValue own=FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev),
                              peer=FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev);
                    check(own.get("event").getLong("inputSequence")==seq&&peer.get("event").getLong("inputSequence")==-1,
                            "actual native copied-gear attack command");
                    for(int i=0;i<48;i++){
                        await(()->stable(a,b),a,b);
                        if(damaged(h,target[0])&&damaged(p,target[0])&&damaged(h,target[1])&&damaged(p,target[1]))break;
                        Remote due=a.f().getInt("dueSlot")==0?a:b;
                        int id=player(due.f(),due.client.slot()).getInt("id");long before=due.f().getLong("revision");
                        check(due.client.submit(Kind.WAIT,-1,0)>=0,"actual actor wait for native copied proc");
                        await(()->due.event(id,"WAIT",before)!=null,a,b);
                    }
                    for(int cell:target){
                        check(damaged(h,cell)&&damaged(p,cell)&&rat(h.f(),cell).getInt("id")==rat(p.f(),cell).getInt("id")
                                &&rat(h.f(),cell).getInt("hp")==rat(p.f(),cell).getInt("hp"),"both sockets see actual native copied primary and secondary Shocking damage");
                    }
                    System.out.println("PASS native copied Shocking from actual owner command plus secondary actor TCP seat="+seat);
                }
            }finally{
                server.close();authority.join(5000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }
    public static final class ShadowClonePositiveFinishNetworkSmoke {
        static JsonValue targetEntity(JsonValue frame,int id){
            for(JsonValue e:frame.get("entities"))if(e.getInt("id")==id&&"Rat".equals(e.getString("type")))return e;
            return null;
        }
        static JsonValue status(JsonValue frame,int id){
            for(JsonValue e:frame.get("entities"))if(e.getInt("id")==id&&"Rat".equals(e.getString("type")))
                for(JsonValue effect:e.get("buffs"))if("Poison".equals(effect.asString())||"Burning".equals(effect.asString())
                            ||"Chill".equals(effect.asString())||"Bleeding".equals(effect.asString()))return e;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            boolean hidden=args.length>1&&"hidden".equals(args[1]),seededStress=args.length>1&&"stress-seed".equals(args[1]);
            boolean stress=seededStress||args.length>1&&"stress".equals(args[1]);
            long rng=hidden||seededStress?Long.parseLong(args[2]):12345L;
            java.util.concurrent.atomic.AtomicReference<int[]> nativeOutcome=new java.util.concurrent.atomic.AtomicReference<>();
            int[] observed={0,-1,-1};
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch formed=new java.util.concurrent.CountDownLatch(1);int[] target={-1,-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-positive-finish-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                        if(!stress||seededStress)com.watabou.utils.Random.restoreCoopBase(123456789L);
                        int[] cells=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.ShadowClonePositiveFinishSmoke.networkFixture(r,seat);target[0]=cells[0];target[1]=cells[1];
                        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat rat=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat)com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findById(target[1]);
                        if(!stress||seededStress)com.watabou.utils.Random.restoreCoopBase(rng);
                        formed.countDown();server.serve(r);
                        nativeOutcome.set(new int[]{rat.HP,rat.pos,rat.isAlive()?1:0,r.floor.heroFOV[rat.pos]?1:0,
                                r.party.bothActive()?1:0,rat.invisible,rat.isVisibleEnemyForHero()?1:0});
                    }
                }catch(Throwable t){failure.set(t);formed.countDown();server.close();}
            },"shadow-positive-finish-authority");authority.start();
            try{
                check(formed.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native copied-gear fixture formed");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    reachTurn(a,b,seat);
                    int actor=player(h.f(),seat).getInt("id");long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target[0],0);
                    await(()->FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null
                            &&FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null,a,b);
                    JsonValue own=FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev),
                              peer=FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev);
                    check(own.get("event").getLong("inputSequence")==seq&&peer.get("event").getLong("inputSequence")==-1,
                            "actual native copied-gear attack command");
                    for(int i=0;i<180;i++){
                        await(()->stable(a,b),a,b);
                        if(!hidden&&status(h.f(),target[1])!=null&&status(p.f(),target[1])!=null)break;
                        // Older event receipts have already been asserted. The long
                        // native random run must not retain every full map packet.
                        a.packets.clear();b.packets.clear();
                        Remote due=a.f().getInt("dueSlot")==0?a:b;
                        int id=player(due.f(),due.client.slot()).getInt("id");long before=due.f().getLong("revision");
                        check(due.client.submit(Kind.WAIT,-1,0)>=0,"actual actor wait for native copied proc");
                        await(()->due.event(id,"WAIT",before)!=null,a,b);
                    }
                    await(()->stable(a,b),a,b);
                    if(hidden){
                        check(targetEntity(h.f(),target[1])==null&&targetEntity(p.f(),target[1])==null,
                                "native target left shared vision, neither socket retains its entity");
                        observed[0]=1;
                    }else{
                        JsonValue aStatus=status(h.f(),target[1]),bStatus=status(p.f(),target[1]);
                        if(stress&&aStatus==null&&bStatus==null){
                            // An unseeded original fight need not end with a living
                            // visible DoT. Compare final state to the native actor.
                            JsonValue ae=targetEntity(h.f(),target[1]),be=targetEntity(p.f(),target[1]);
                            check((ae==null)==(be==null),"both sockets agree whether actual target is exposed");
                            observed[0]=2;
                            observed[1]=ae==null?-1:ae.getInt("hp");
                            observed[2]=be==null?-1:be.getInt("hp");
                            check(observed[1]==observed[2],"both sockets agree on any disclosed native HP");
                        }else{
                            check(aStatus!=null&&bStatus!=null&&aStatus.getInt("hp")==bStatus.getInt("hp")
                                    &&aStatus.getInt("hp")<50000,"actual unchanged random proc and damage seen by both socket clients");
                            System.out.println("PASS native copied Unstable actual random status TCP seat="+seat);
                        }
                    }
                }
            }finally{
                server.close();authority.join(5000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
            if(hidden){
                int[] world=nativeOutcome.get();
                check(observed[0]==1&&world!=null&&world[0]>0&&world[0]<50000&&world[2]==1&&world[3]==0&&world[4]==1,
                        "original live damaged target is actually outside the shared native FOV; both heroes active");
                System.out.println("PASS original random target remains hidden on both sockets seat="+seat+" seed="+rng);
            }else if(stress&&observed[0]==2){
                int[] world=nativeOutcome.get();
                check(world!=null&&world[0]<50000&&world[4]==1,"actual original random stress damages the target with both heroes still active");
                boolean exposed=world[2]==1&&world[3]==1&&world[5]==0&&world[6]==1;
                check(observed[1]==(exposed?world[0]:-1)&&observed[1]==observed[2],
                        "actual original final actor visibility/HP agrees with both independent clients");
                System.out.println("PASS unfiltered original native random outcome TCP seat="+seat+" exposed="+exposed);
            }
        }
    }
public static final class ShadowCloneCurseNetworkSmoke {
        static JsonValue status(JsonValue frame,int id){
            for(JsonValue e:frame.get("entities"))if(e.getInt("id")==id&&"Rat".equals(e.getString("type")))
                for(JsonValue effect:e.get("buffs"))if("Charm".equals(effect.asString()))return e;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch formed=new java.util.concurrent.CountDownLatch(1);int[] target={-1,-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-curse-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                        int[] cells=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.ShadowCloneCurseSmoke.networkFixture(r,seat);target[0]=cells[0];target[1]=cells[1];
                        formed.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);formed.countDown();server.close();}
            },"shadow-curse-authority");authority.start();
            try{
                check(formed.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native copied-gear fixture formed");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    reachTurn(a,b,seat);
                    int actor=player(h.f(),seat).getInt("id");long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target[0],0);
                    await(()->FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null
                            &&FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null,a,b);
                    JsonValue own=FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev),
                              peer=FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev);
                    check(own.get("event").getLong("inputSequence")==seq&&peer.get("event").getLong("inputSequence")==-1,
                            "actual native copied-gear attack command");
                    for(int i=0;i<180;i++){
                        await(()->stable(a,b),a,b);
                        if(status(h.f(),target[1])!=null&&status(p.f(),target[1])!=null)break;
                        Remote due=a.f().getInt("dueSlot")==0?a:b;
                        int id=player(due.f(),due.client.slot()).getInt("id");long before=due.f().getLong("revision");
                        check(due.client.submit(Kind.WAIT,-1,0)>=0,"actual actor wait for native copied proc");
                        await(()->due.event(id,"WAIT",before)!=null,a,b);
                    }
                    JsonValue aStatus=status(h.f(),target[1]),bStatus=status(p.f(),target[1]);
                    check(aStatus!=null&&bStatus!=null&&aStatus.getInt("hp")==bStatus.getInt("hp")
                            &&aStatus.getInt("hp")<5000,"actual reciprocal native Friendly status and damage seen by both socket clients");
                    System.out.println("PASS native copied Friendly actual target status TCP seat="+seat);
                }
            }finally{
                server.close();authority.join(5000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }
public static final class ShadowCloneAreaCurseNetworkSmoke {
        static boolean blind(Remote r,int seat){
            for(JsonValue effect:player(r.f(),seat).get("buffs"))if("Blindness".equals(effect.asString()))return true;
            return false;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch formed=new java.util.concurrent.CountDownLatch(1);int[] target={-1,-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-area-curse-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                        int[] cells=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.ShadowCloneAreaCurseSmoke.networkFixture(r,seat);target[0]=cells[0];target[1]=cells[1];
                        formed.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);formed.countDown();server.close();}
            },"shadow-area-curse-authority");authority.start();
            try{
                check(formed.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native copied-gear fixture formed");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    reachTurn(a,b,seat);
                    int actor=player(h.f(),seat).getInt("id");long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target[0],0);
                    await(()->FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null
                            &&FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null,a,b);
                    JsonValue own=FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev),
                              peer=FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev);
                    check(own.get("event").getLong("inputSequence")==seq&&peer.get("event").getLong("inputSequence")==-1,
                            "actual native copied-gear attack command");
                    for(int i=0;i<180;i++){
                        await(()->stable(a,b),a,b);
                        if(blind(h,seat))break;
                        Remote due=a.f().getInt("dueSlot")==0?a:b;
                        int id=player(due.f(),due.client.slot()).getInt("id");long before=due.f().getLong("revision");
                        check(due.client.submit(Kind.WAIT,-1,0)>=0,"actual actor wait for native copied proc");
                        await(()->due.event(id,"WAIT",before)!=null,a,b);
                    }
                    check(blind(h,seat)&&!blind(p,1-seat),"real copied area Blindness reflected on actual owner but opt-out peer remains unaffected");
                    System.out.println("PASS native copied Dazzling original private Blindness TCP seat="+seat);
                }
            }finally{
                server.close();authority.join(5000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    public static final class ShadowCloneDisplacementNetworkSmoke {
        static JsonValue entity(JsonValue frame,int id){
            for(JsonValue e:frame.get("entities"))if(e.getInt("id")==id)return e;
            return null;
        }
        static boolean displaced(Remote remote,int[] target){
            JsonValue e=entity(remote.f(),target[1]);
            return e==null||e.getInt("cell")!=target[0];
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch formed=new java.util.concurrent.CountDownLatch(1);int[] target={-1,-1,-1,-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-displacement-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                        int[] nativeFixture=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.ShadowCloneDisplacementSmoke.networkFixture(r,seat);
                        System.arraycopy(nativeFixture,0,target,0,target.length);formed.countDown();server.serve(r);
                        // Do not infer a teleport from a missing FOV entity: the
                        // stopped actual server must retain the original living actor.
                        com.shatteredpixel.shatteredpixeldungeon.actors.Actor actual=
                                com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findById(target[1]);
                        check(actual instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat,"original authority target persists");
                        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat rat=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat)actual;
                        check(rat.isAlive()&&rat.pos!=target[0]&&rat.HP<50000&&rat.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class)==null,
                                "original actual authority target displaced alive with real hit, not projection disappearance");
                    }
                }catch(Throwable t){failure.set(t);formed.countDown();server.close();}
            },"shadow-displacement-authority");authority.start();
            try{
                check(formed.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native copied-gear fixture formed");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;reachTurn(a,b,seat);
                    check(entity(h.f(),target[1])!=null&&entity(p.f(),target[1])!=null
                            &&entity(h.f(),target[1]).getInt("cell")==target[0]&&entity(p.f(),target[1]).getInt("cell")==target[0],"actual initial target visible to both");
                    int actor=player(h.f(),seat).getInt("id");long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target[0],0);
                    await(()->FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null
                            &&FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null,a,b);
                    JsonValue own=FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev),
                              peer=FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev);
                    check(own.get("event").getLong("inputSequence")==seq&&peer.get("event").getLong("inputSequence")==-1,
                            "actual native copied-gear attack command");
                    for(int i=0;i<180;i++){
                        await(()->stable(a,b),a,b);
                        if(displaced(h,target)&&displaced(p,target))break;
                        Remote due=a.f().getInt("dueSlot")==0?a:b;
                        int id=player(due.f(),due.client.slot()).getInt("id");long before=due.f().getLong("revision");
                        check(due.client.submit(Kind.WAIT,-1,0)>=0,"actual actor wait for native copied proc");
                        await(()->due.event(id,"WAIT",before)!=null,a,b);
                    }
                    check(displaced(h,target)&&displaced(p,target)&&player(h.f(),seat).getInt("cell")==target[2]
                            &&player(p.f(),1-seat).getInt("cell")==target[3],"original living target departed actual original cell, preserved both players");
                    JsonValue ownTarget=entity(h.f(),target[1]),peerTarget=entity(p.f(),target[1]);
                    if(ownTarget!=null&&peerTarget!=null)
                        check(ownTarget.getInt("cell")==peerTarget.getInt("cell")&&ownTarget.getInt("hp")==peerTarget.getInt("hp"),
                                "both socket projections agree when destination visible");
                    System.out.println("PASS actual native copied Displacing from owner command and actor TCP seat="+seat);
                }
            }finally{
                server.close();authority.join(5000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped after verifying actual living displaced target");
            }
        }
    }

    public static final class ShadowCloneCommandNetworkSmoke {
        static void privateUnknown(JsonValue f,int cell){
            check(f.getString("personalFov").charAt(cell)=='0'&&f.getString("teamFov").charAt(cell)=='0'
                    &&f.getString("renderFov").charAt(cell)=='0'&&f.get("terrain").getInt(cell)<0,
                    "native clone command must not disclose unexplored terrain");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch formed=new java.util.concurrent.CountDownLatch(1);int[] target={-1,-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-command-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                        target[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.ShadowCloneCommandSmoke.socketFixture(r,seat);
                        target[1]=com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.coopClone(r.party.heroes()[seat]).id();
                        formed.countDown();server.serve(r);
                        com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly ally=
                                com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.coopClone(r.party.heroes()[seat]);
                        check(ally!=null&&ally.id()==target[1]&&ally.pos==target[0]&&ally.coopDefendingCell()==target[0],
                                "actual authority clone walks to unexplored square, no false projection inference: actual="
                                        +(ally==null?-1:ally.pos)+" expected="+target[0]);
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.ShadowCloneCommandSmoke.unrevealed(r,target[0]);
                    }
                }catch(Throwable t){failure.set(t);formed.countDown();server.close();}
            },"shadow-command-authority");authority.start();
            try{
                check(formed.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native actual private clone command fixture");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;reachTurn(a,b,seat);
                    JsonValue pre=h.f();int actor=player(pre,seat).getInt("id"),my=player(pre,seat).getInt("cell"),mate=player(pre,1-seat).getInt("cell");
                    check(ShadowCloneNetworkSmoke.clone(pre,seat)!=null&&ShadowCloneNetworkSmoke.clone(pre,seat).getInt("id")==target[1],"actual visible native owner clone");
                    privateUnknown(pre,target[0]);privateUnknown(p.f(),target[0]);
                    long rev=pre.getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target[0],0);
                    await(()->FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null
                            &&FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null,a,b);
                    JsonValue own=FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev),
                              peer=FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev);
                    FractionalClockNetworkSmoke.checkViews(own,peer);
                    check(own.get("event").getLong("inputSequence")==seq&&peer.get("event").getLong("inputSequence")==-1
                            &&Math.abs(player(own,seat).getFloat("nextTime")-player(pre,seat).getFloat("nextTime"))<.001f
                            &&Math.abs(player(own,1-seat).getFloat("nextTime")-player(pre,1-seat).getFloat("nextTime"))<.001f
                            &&Math.abs(own.getFloat("armorCharge")-pre.getFloat("armorCharge"))<.001f,
                            "real unknown cell command costs zero original time, charge and peer clock");
                    for(int i=0;i<120;i++){
                        await(()->stable(a,b),a,b);privateUnknown(h.f(),target[0]);privateUnknown(p.f(),target[0]);
                        Remote due=a.f().getInt("dueSlot")==0?a:b;
                        int id=player(due.f(),due.client.slot()).getInt("id");long before=due.f().getLong("revision");
                        check(due.client.submit(Kind.WAIT,-1,0)>=0,"actual actor wait for original clone route");
                        await(()->due.event(id,"WAIT",before)!=null,a,b);
                    }
                    await(()->stable(a,b),a,b);
                    privateUnknown(h.f(),target[0]);privateUnknown(p.f(),target[0]);
                    check(ShadowCloneNetworkSmoke.clone(h.f(),seat)==null&&ShadowCloneNetworkSmoke.clone(p.f(),seat)==null
                            &&player(h.f(),seat).getInt("cell")==my&&player(p.f(),1-seat).getInt("cell")==mate,
                            "actual shadow clone leaves shared visible area without disclosing hidden sprite; no player moved");
                    System.out.println("PASS two real socket projections original Shadow Clone unknown command and privacy seat="+seat);
                }
            }finally{
                server.close();authority.join(5000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped after actual unknown target arrival check");
            }
        }
    }

    public static final class ShadowCloneBurstCurseNetworkSmoke {
        static boolean effect(Remote r,int[] target,boolean explosive){
            int cell=explosive?target[2]:target[0],terrain=r.f().get("terrain").getInt(cell);
            return explosive?terrain>=0&&terrain!=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.GRASS
                    :terrain==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[1];boolean explosive="explosive".equals(kind);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch formed=new java.util.concurrent.CountDownLatch(1);int[] target={-1,-1,-1,-1,-1,-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-burst-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                        int[] nativeFixture=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.ShadowCloneBurstCurseSmoke.networkFixture(r,seat,kind);
                        System.arraycopy(nativeFixture,0,target,0,target.length);formed.countDown();server.serve(r);
                        com.shatteredpixel.shatteredpixeldungeon.actors.Actor actual=
                                com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findById(target[1]);
                        check(actual instanceof Mob&&((Mob)actual).isAlive()&&((Mob)actual).HP<50000,
                                "actual authority original living enemy took copied native damage");
                        check(explosive?r.floor.map[target[2]]!=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.GRASS
                                :r.floor.water[target[0]]&&((Mob)actual).pos!=target[0],
                                "actual original authority terrain effect and native geyser movement");
                        check(r.party.heroes()[1-seat].pos==target[3]&&r.party.heroes()[1-seat].HP>=target[4]
                                &&r.party.combatStats().run(1-seat).taken==target[5],
                                "actual FF opt-out peer position and health unchanged");
                        check(r.party.combatStats().run(seat).dealt>0&&r.party.combatStats().run(1-seat).dealt==0,
                                "original copied native damage credited only to physical clone director");
                    }
                }catch(Throwable t){failure.set(t);formed.countDown();server.close();}
            },"shadow-burst-authority");authority.start();
            try{
                check(formed.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native copied burst fixture formed");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;reachTurn(a,b,seat);
                    check(ShadowCloneDisplacementNetworkSmoke.entity(h.f(),target[1])!=null
                            &&ShadowCloneDisplacementNetworkSmoke.entity(p.f(),target[1])!=null
                            &&!effect(h,target,explosive)&&!effect(p,target,explosive),"actual initial enemy and native terrain before proc");
                    int actor=player(h.f(),seat).getInt("id");long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target[0],0);
                    await(()->FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null
                            &&FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null,a,b);
                    JsonValue own=FractionalClockNetworkSmoke.receipt(h,actor,Kind.TARGET_ARMOR_ABILITY,rev),
                              peer=FractionalClockNetworkSmoke.receipt(p,actor,Kind.TARGET_ARMOR_ABILITY,rev);
                    FractionalClockNetworkSmoke.checkViews(own,peer);
                    check(own.get("event").getLong("inputSequence")==seq&&peer.get("event").getLong("inputSequence")==-1,
                            "actual native owner attack command and private sequence");
                    for(int i=0;i<240;i++){
                        await(()->stable(a,b),a,b);
                        if(effect(h,target,explosive)&&effect(p,target,explosive))break;
                        Remote due=a.f().getInt("dueSlot")==0?a:b;
                        int id=player(due.f(),due.client.slot()).getInt("id");long before=due.f().getLong("revision");
                        check(due.client.submit(Kind.WAIT,-1,0)>=0,"actual actor wait for original copied burst");
                        await(()->due.event(id,"WAIT",before)!=null,a,b);
                    }
                    await(()->stable(a,b),a,b);
                    check(effect(h,target,explosive)&&effect(p,target,explosive)
                            &&player(h.f(),1-seat).getInt("cell")==target[3]&&player(p.f(),1-seat).getInt("cell")==target[3]
                            &&player(h.f(),1-seat).getInt("hp")>=target[4]&&player(p.f(),1-seat).getInt("hp")>=target[4],
                            "both actual socket projections show real native terrain and FF-protected peer");
                    System.out.println("PASS actual native copied "+kind+" from owner command and actor TCP seat="+seat);
                }
            }finally{
                server.close();authority.join(5000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped after verifying actual original burst");
            }
        }
    }

    public static final class ShadowCloneOvergrowthNetworkSmoke {
        static boolean hasForced(JsonValue frame,int id){
            JsonValue e=ShadowCloneDisplacementNetworkSmoke.entity(frame,id);
            if(e!=null)for(JsonValue buff:e.get("buffs"))if("ForcedCurseProc".equals(buff.asString()))return true;
            return false;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch formed=new java.util.concurrent.CountDownLatch(1);int[] target={-1,-1,-1,-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-overgrowth-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                        int[] nativeFixture=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.ShadowCloneOvergrowthSmoke.networkFixture(r,seat);
                        System.arraycopy(nativeFixture,0,target,0,target.length);
                        float started=com.shatteredpixel.shatteredpixeldungeon.actors.Actor.absoluteTime();
                        formed.countDown();server.serve(r);
                        com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly actual=
                                com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.coopClone(r.party.heroes()[seat]);
                        check(actual!=null&&actual.id()==target[0]&&!com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph.forcedCurseProcPending(actual)
                                &&com.shatteredpixel.shatteredpixeldungeon.actors.Actor.absoluteTime()-started<990f,
                                "original actual scheduled enemy hit consumed native copied Overgrowth tracker, same living clone");
                        check(r.party.heroes()[1-seat].pos==target[3]&&!r.party.friendlyFire(),
                                "actual peer remains independently positioned and FF opt-out");
                    }
                }catch(Throwable t){failure.set(t);formed.countDown();server.close();}
            },"shadow-overgrowth-authority");authority.start();
            try{
                check(formed.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native copied Overgrowth fixture formed");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    await(()->stable(a,b),a,b);
                    check(ShadowCloneDisplacementNetworkSmoke.entity(h.f(),target[0])!=null
                            &&ShadowCloneDisplacementNetworkSmoke.entity(p.f(),target[0])!=null
                            &&hasForced(h.f(),target[0])&&hasForced(p.f(),target[0]),
                            "both actual socket frames see original physical clone's armed native curse tracker: own="
                                    +hasForced(h.f(),target[0])+" peer="+hasForced(p.f(),target[0]));
                    for(int i=0;i<240;i++){
                        await(()->stable(a,b),a,b);
                        if(!hasForced(h.f(),target[0])&&!hasForced(p.f(),target[0]))break;
                        Remote due=a.f().getInt("dueSlot")==0?a:b;
                        int id=player(due.f(),due.client.slot()).getInt("id");long before=due.f().getLong("revision");
                        check(due.client.submit(Kind.WAIT,-1,0)>=0,"actual socket actor wait for native armor reactive proc");
                        await(()->due.event(id,"WAIT",before)!=null,a,b);
                    }
                    await(()->stable(a,b),a,b);
                    check(!hasForced(h.f(),target[0])&&!hasForced(p.f(),target[0])
                            &&player(h.f(),1-seat).getInt("cell")==target[3]&&player(p.f(),1-seat).getInt("cell")==target[3],
                            "both actual clients observe original reactive tracker consumption or native unseen Fadeleaf; server asserts actual proc");
                    JsonValue own=ShadowCloneDisplacementNetworkSmoke.entity(h.f(),target[0]),
                            peer=ShadowCloneDisplacementNetworkSmoke.entity(p.f(),target[0]);
                    if(own!=null&&peer!=null)check(own.getInt("cell")==peer.getInt("cell")&&own.getInt("hp")==peer.getInt("hp"),
                            "both visible original clone projections agree");
                    System.out.println("PASS actual scheduled copied Overgrowth reactive proc two sockets seat="+seat);
                }
            }finally{
                server.close();authority.join(5000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped after actual copied curse verification");
            }
        }
    }
    /** Both real native NINJA starters, actual D11 mastery and base/T3 points over TCP. */
    public static final class NinjaAdmissionNetworkSmoke {
        static JsonValue item(Remote r,String type){
            for(JsonValue i:r.f().get("inventory"))if(type.equals(i.getString("knownType","")))return i;
            return null;
        }
        static JsonValue box(Remote r){return CoopShurikenBoxNetworkSmoke.box(r);}
        static JsonValue talent(Remote r,int id){
            for(JsonValue t:r.f().get("talents"))if(t.getInt("id")==id)return t;
            return null;
        }
        static void deny(Remote a,Remote b,int seat,Kind kind,int source,int value)throws Exception{
            CoopMissileNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b;
            long seq=h.client.submit(kind,source,value);await(()->h.rejected(seq),a,b);await(()->stable(a,b),a,b);
        }
        static void commit(Remote a,Remote b,int seat,Kind kind,int source,int value)throws Exception{
            CoopMissileNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b,p=seat==0?b:a;
            int actor=player(h.f(),seat).getInt("id");long revision=h.f().getLong("revision");
            long seq=h.client.submit(kind,source,value);
            await(()->h.event(actor,kind.name(),revision)!=null&&p.event(actor,kind.name(),revision)!=null,a,b);
            JsonValue e=h.event(actor,kind.name(),revision),other=p.event(actor,kind.name(),revision);
            check(e.getLong("actionId")==other.getLong("actionId")&&e.getLong("inputSequence")==seq&&other.getLong("inputSequence")==-1,
                    "actual native shared committed action, private input "+kind);
            await(()->stable(a,b),a,b);
        }
        static void verify(Remote h){
            check("NINJA".equals(player(h.f(),h.client.slot()).getString("type"))&&"TATTEKI_NINJA".equals(h.f().getString("subclass"))
                    &&item(h,"Wakizashi")!=null&&item(h,"Tatteki")!=null
                    &&!box(h).getBoolean("equipped")&&box(h).getBoolean("shurikenThrowAllowed")&&box(h).getInt("quickSlot")==0,
                    "actual native owner and legal backpack quickslot");
            for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent t:com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.NinjaAdmissionSmoke.LOW)
                check(talent(h,t.ordinal()+1).getInt("rank")==2&&!talent(h,t.ordinal()+1).getBoolean("upgradeAllowed"),"real native owner lower rank "+t);
            int id=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.NinjaAdmissionSmoke.LIGHT;
            check(talent(h,id).getInt("rank")==3&&!talent(h,id).getBoolean("upgradeAllowed")&&h.f().get("availableSubclasses").size==0,
                    "actual original tier-three rank and no duplicate mastery");
        }
        static void lostNetwork(int seat,boolean kept)throws Exception{
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.atomic.AtomicInteger oldHandle=new java.util.concurrent.atomic.AtomicInteger(),target=new java.util.concurrent.atomic.AtomicInteger();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ninja-retained-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.MasterySmoke.tenguSeed(),HeroClass.NINJA,HeroClass.NINJA)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.NinjaAdmissionSmoke.prepare(r,seat);
                        for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero h:r.party.heroes())
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.NinjaAdmissionSmoke.choose(r,h);
                        com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero h=r.party.heroes()[seat];
                        for(com.shatteredpixel.shatteredpixeldungeon.actors.CoopWorldJournal.InventoryItem row:r.driver.journal().snapshot(seat).inventory)
                            if("Shuriken_Box".equals(row.knownType))oldHandle.set(row.handle);
                        check(oldHandle.get()>0,"actual former private physical box handle");
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.NinjaAdmissionSmoke.lose(r,seat,kept);
                        target.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.NinjaAdmissionSmoke.empty(r,r.party.heroes()[kept?seat:1-seat]));
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"ninja-retained-authority");authority.start();
            if(!ready.await(60,java.util.concurrent.TimeUnit.SECONDS)||failure.get()!=null){server.close();authority.join(5000);throw new AssertionError("real native retained fixture",failure.get());}
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                await(()->stable(a,b),a,b);Remote h=seat==0?a:b,p=seat==0?b:a;
                check(CoopMissileNetworkSmoke.hasBuff(player(h.f(),seat),"LostInventory")&&
                        !CoopMissileNetworkSmoke.hasBuff(player(p.f(),1-seat),"LostInventory")&&(item(h,"Shuriken_Box")!=null)==kept
                        &&box(p).getBoolean("shurikenThrowAllowed"),"actual private kept versus locked box projection after native Ankh");
                int peerHandle=box(p).getInt("handle"),peerCharge=box(p).getInt("shurikenCharge"),cell=target.get();
                deny(a,b,seat,Kind.THROW_SHURIKEN,peerHandle,cell);
                if(kept){
                    int own=box(h).getInt("handle"),charge=box(h).getInt("shurikenCharge");
                    check(box(h).getBoolean("shurikenThrowAllowed")&&!box(h).getBoolean("equipped"),"retained exact personal backpack permission");
                    deny(a,b,1-seat,Kind.THROW_SHURIKEN,own,cell);
                    commit(a,b,seat,Kind.THROW_SHURIKEN,box(h).getInt("handle"),cell);
                    check(box(h).getInt("shurikenCharge")==charge-1&&box(p).getInt("shurikenCharge")==peerCharge,
                            "actual retained native owner fire spends one charge");
                }else{
                    deny(a,b,seat,Kind.THROW_SHURIKEN,oldHandle.get(),cell);
                    check(item(h,"Shuriken_Box")==null&&box(p).getInt("shurikenCharge")==peerCharge,"locked stale handle and foreign source refused");
                    commit(a,b,1-seat,Kind.THROW_SHURIKEN,box(p).getInt("handle"),cell);
                    check(box(p).getInt("shurikenCharge")==peerCharge-1&&item(h,"Shuriken_Box")==null,"native peer may still fire while owner locked");
                }
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(back,p),back,p);
                    check((item(back,"Shuriken_Box")!=null)==kept&&(!kept||box(back).getBoolean("shurikenThrowAllowed")),
                            "retained private permission on actual reconnect");
                }
                System.out.println("PASS real native Ninja retained/locked TCP seat="+seat+" kept="+kept);
            }finally{server.close();authority.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            if(args.length>1){lostNetwork(seat,"kept".equals(args[1]));return;}
            int tatteki=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.NinjaAdmissionSmoke.TATTEKI;
            int master=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.NinjaAdmissionSmoke.MASTER;
            int light=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.NinjaAdmissionSmoke.LIGHT;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.atomic.AtomicInteger target=new java.util.concurrent.atomic.AtomicInteger();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ninja-admission-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.MasterySmoke.tenguSeed(),HeroClass.NINJA,HeroClass.NINJA)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.NinjaAdmissionSmoke.prepare(r,seat);
                        for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero h:r.party.heroes())
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.NinjaAdmissionSmoke.rawBox(h).fillBattleCharge();
                        target.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.NinjaAdmissionSmoke.empty(r,r.party.heroes()[seat]));
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"ninja-admission-authority");authority.start();
            if(!ready.await(60,java.util.concurrent.TimeUnit.SECONDS)||failure.get()!=null){server.close();authority.join(5000);throw new AssertionError("D1-D11 native fixture",failure.get());}
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                await(()->stable(a,b),a,b);Remote h=seat==0?a:b,p=seat==0?b:a;
                check(box(h).getInt("handle")!=box(p).getInt("handle")&&box(h).getBoolean("equipped")&&box(p).getBoolean("equipped")
                        &&box(h).getInt("quickSlot")==0&&box(p).getInt("quickSlot")==0,"two actual original unique native initial quickslots");
                for(int slot:new int[]{seat,1-seat}){
                    Remote d=slot==0?a:b,other=slot==0?b:a;
                    check("NONE".equals(d.f().getString("subclass"))&&d.f().getBoolean("masteryUnlocked")
                            &&d.f().get("availableSubclasses").size==1&&d.f().get("availableSubclasses").getInt(0)==tatteki,
                            "only existing audited native Tatteki subclass available");
                    deny(a,b,slot,Kind.CHOOSE_SUBCLASS,master,0);deny(a,b,slot,Kind.UPGRADE_TALENT,light,0);
                    for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent t:com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.NinjaAdmissionSmoke.LOW){
                        int id=t.ordinal()+1,peerRank=talent(other,id).getInt("rank");
                        for(int n=0;n<2;n++){
                            check(talent(d,id).getBoolean("upgradeAllowed"),"actual native lawful point available "+t);
                            commit(a,b,slot,Kind.UPGRADE_TALENT,id,n);
                            check(talent(d,id).getInt("rank")==n+1&&talent(other,id).getInt("rank")==peerRank,"one private native rank; peer unchanged");
                        }
                    }
                    commit(a,b,slot,Kind.CHOOSE_SUBCLASS,tatteki,0);
                    deny(a,b,slot,Kind.CHOOSE_SUBCLASS,tatteki,0);
                    int handle=box(d).getInt("handle");
                    commit(a,b,slot,Kind.UNEQUIP_ITEM,handle,0);
                    check(!box(d).getBoolean("shurikenThrowAllowed")&&!box(d).getBoolean("equipped"),"native no unranked backpack use");
                    for(int n=0;n<3;n++)commit(a,b,slot,Kind.UPGRADE_TALENT,light,n);
                    commit(a,b,slot,Kind.SET_QUICK_SLOT,box(d).getInt("handle"),0);
                    verify(d);
                }
                verify(h);verify(p);
                int charge=box(h).getInt("shurikenCharge"),peer=box(p).getInt("shurikenCharge"),cell=target.get();
                deny(a,b,seat,Kind.THROW_SHURIKEN,box(p).getInt("handle"),cell);
                check(box(h).getInt("shurikenCharge")==charge&&box(p).getInt("shurikenCharge")==peer,"foreign box charge unchanged");
                commit(a,b,seat,Kind.THROW_SHURIKEN,box(h).getInt("handle"),cell);
                check(box(h).getInt("shurikenCharge")==charge-1&&box(p).getInt("shurikenCharge")==peer,"one actual own native charge");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(back,p),back,p);verify(back);verify(p);
                    check(box(back).getInt("shurikenCharge")==charge-1&&box(back).getInt("handle")!=box(p).getInt("handle"),"exact native private custody and quickslot reconnect");
                }
                System.out.println("PASS real native Ninja admission dual TCP seat="+seat);
            }finally{server.close();authority.join(5000);if(failure.get()!=null)throw new AssertionError("authority",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }
}
