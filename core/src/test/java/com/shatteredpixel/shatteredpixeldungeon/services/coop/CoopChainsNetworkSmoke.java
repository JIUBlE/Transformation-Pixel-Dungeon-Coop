package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.shatteredpixel.shatteredpixeldungeon.actors.CoopChainsSmoke.CoopSelectorPotionsSmoke;
import java.nio.file.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopChainsSmoke.CoopDragonBreathSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopTransitionSmoke.CoopPitSmoke;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopChainsSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.EtherealChains;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LloydsBeacon;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SkeletonKey;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Actual original-game authority and two authenticated TCP clients, controlled equipment/position fixture. */
public final class CoopChainsNetworkSmoke {
    private static JsonValue chains(Remote r){
        for(JsonValue i:r.f().get("inventory"))if("EtherealChains".equals(i.getString("knownType","")))return i;
        throw new AssertionError("missing chains");
    }
    private static JsonValue rat(Remote r){
        for(JsonValue e:r.f().get("entities"))if(e.getBoolean("hostile"))return e;
        throw new AssertionError("missing hostile fixture");
    }
    private static void due(Remote a,Remote b,int slot)throws Exception{
        await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
        for(int i=0;a.f().getInt("dueSlot")!=slot&&i<20;i++){
            Remote d=a.f().getInt("dueSlot")==0?a:b;
            int id=player(d.f(),d.client.slot()).getInt("id");
            long rev=d.f().getLong("revision"),epoch=d.f().getLong("inputEpoch");
            float next=player(d.f(),d.client.slot()).getFloat("nextTime");
            long seq=d.client.submit(Kind.WAIT,-1,0);
            if(seq>=0)await(()->d.event(id,"WAIT",rev)!=null||d.rejected(seq)||d.ack(seq,false)
                    ||d.f().getLong("inputEpoch")!=epoch
                    ||d.f().getLong("revision")>rev&&d.f().getLong("lastSequence")==seq
                        &&player(d.f(),d.client.slot()).getFloat("nextTime")>next,a,b);
            // A recovery completion may lead to a snapshot rather than a
            // replayed WAIT animation. Only proceed at a current ready boundary.
            await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
        }
        check(a.f().getInt("dueSlot")==slot,"requested owner due");
    }
    private static void equip(Remote a,Remote b,int slot,int nativeSlot)throws Exception{
        due(a,b,slot);Remote d=slot==0?a:b;
        int id=player(d.f(),slot).getInt("id");long rev=d.f().getLong("revision");
        d.client.submit(Kind.EQUIP_ITEM,chains(d).getInt("handle"),nativeSlot);
        await(()->d.event(id,"EQUIP_ITEM",rev)!=null,a,b);await(()->stable(a,b),a,b);
    }
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-chains-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    for(int i=0;i<2;i++){
                        EtherealChains c=new EtherealChains();c.level(i==slot?2:0);c.identify(false);
                        check(c.collect(run.party.heroes()[i].belongings.backpack),"private chain fixture");
                    }
                    CoopChainsSmoke.fixture(run,slot);server.serve(run);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"chains-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            Remote d=slot==0?a:b,o=slot==0?b:a;
            due(a,b,slot);
            check(chains(d).getInt("chainsCharge")==5&&chains(d).getInt("chainsSoftCap")==9
                    &&chains(o).getInt("chainsSoftCap")==5&&!chains(d).getBoolean("chainsCastAllowed"),"private initial charges");
            equip(a,b,slot,6);equip(a,b,1-slot,5);due(a,b,slot);
            int src=player(d.f(),slot).getInt("cell"),mate=player(d.f(),1-slot).getInt("cell"),enemy=rat(d).getInt("cell");
            int handle=chains(d).getInt("handle"),actor=player(d.f(),slot).getInt("id");
            check(chains(d).getBoolean("chainsCastAllowed")&&chains(o).getBoolean("chainsCastAllowed"),"native equipped casts");
            long bad=d.client.submit(Kind.CAST_CHAINS,chains(o).getInt("handle"),enemy);await(()->d.rejected(bad),a,b);
            long ally=d.client.submit(Kind.CAST_CHAINS,handle,mate);await(()->d.rejected(ally),a,b);
            check(chains(d).getInt("chainsCharge")==5,"invalid casts no charge");
            long rev=d.f().getLong("revision"),seq=d.client.submit(Kind.CAST_CHAINS,handle,enemy);
            await(()->d.event(actor,"CAST_CHAINS",rev)!=null&&o.event(actor,"CAST_CHAINS",rev)!=null,a,b);
            JsonValue own=d.event(actor,"CAST_CHAINS",rev),other=o.event(actor,"CAST_CHAINS",rev);
            check(own.getLong("actionId")==other.getLong("actionId")&&own.getLong("inputSequence")==seq
                    &&other.getLong("inputSequence")==-1&&own.getInt("targetId")==-1&&other.getInt("targetId")==-1,"shared receipt private input");
            for(Remote r:new Remote[]{d,o}){
                JsonValue evt=r==d?own:other,disp=evt.get("displacements");
                check(rat(r).getInt("cell")==src+1&&player(r.f(),slot).getInt("cell")==src
                        &&player(r.f(),1-slot).getInt("cell")==mate,"shared actual native pull");
                check(disp.size==3&&disp.getInt(1)==enemy&&disp.getInt(2)==src+1
                        &&evt.get("castTrace").size>=2,"clipped native motion receipt");
            }
            check(chains(d).getInt("chainsCharge")==4&&chains(o).getInt("chainsCharge")==5,"only actual owner's charge");
            due(a,b,slot);
            long stale=d.client.submit(Kind.CAST_CHAINS,handle,enemy);await(()->d.rejected(stale),a,b);
            d.close();await(()->o.f().getBoolean("paused"),o);
            try(Remote rejoin=new Remote(server.port(),slot,slot==0?t0:t1)){
                await(()->stable(o,rejoin),o,rejoin);
                check(chains(rejoin).getInt("chainsCharge")==4&&rat(rejoin).getInt("cell")==src+1
                        &&rejoin.f().get("event").get("displacements").size==0,"reconnect state without animation replay");
            }
            System.out.println("PASS dual TCP chains native pull, private charge, two-seat motion receipt, forged/stale rejection, reconnect seat="+slot);
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }

    public static final class BeaconNetworkSmoke {
        private static JsonValue beacon(Remote r){
            for(JsonValue i:r.f().get("inventory"))if("LloydsBeacon".equals(i.getString("knownType","")))return i;
            throw new AssertionError("missing beacon");
        }
        private static JsonValue action(Remote a,Remote b,int slot,Kind kind,int handle,int arg)throws Exception{
            due(a,b,slot);Remote d=slot==0?a:b,o=slot==0?b:a;
            int actor=player(d.f(),slot).getInt("id");long before=d.f().getLong("revision");
            long seq=d.client.submit(kind,handle,arg);
            await(()->d.event(actor,kind.name(),before)!=null&&o.event(actor,kind.name(),before)!=null,a,b);
            JsonValue own=d.event(actor,kind.name(),before),other=o.event(actor,kind.name(),before);
            check(own.getLong("actionId")==other.getLong("actionId")&&own.getLong("inputSequence")==seq
                    &&other.getLong("inputSequence")==-1,"same action id, private sequence");
            await(()->stable(a,b),a,b);
            return own;
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-beacon-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                        for(int i=0;i<2;i++){
                            LloydsBeacon item=new LloydsBeacon();item.identify(false);item.fillBattleCharge();
                            check(item.collect(run.party.heroes()[i].belongings.backpack),"beacon fixture");
                        }
                        CoopChainsSmoke.fixture(run,slot);server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"beacon-authority");
            authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote d=slot==0?a:b,o=slot==0?b:a;
                due(a,b,slot);
                action(a,b,slot,Kind.EQUIP_ITEM,beacon(d).getInt("handle"),6);
                action(a,b,1-slot,Kind.EQUIP_ITEM,beacon(o).getInt("handle"),5);
                int src=player(d.f(),slot).getInt("cell"),mate=player(d.f(),1-slot).getInt("cell"),enemy=rat(d).getInt("cell");
                due(a,b,slot);
                int handle=beacon(d).getInt("handle");
                long bad=d.client.submit(Kind.CAST_BEACON,beacon(o).getInt("handle"),enemy);final long foreign=bad;await(()->d.rejected(foreign),a,b);
                bad=d.client.submit(Kind.CAST_BEACON,handle,mate);final long ally=bad;await(()->d.rejected(ally),a,b);
                action(a,b,slot,Kind.BEACON_SET,handle,0);
                check(beacon(d).getInt("beaconMarkerCell")==src&&beacon(o).getInt("beaconMarkerCell")==-1,"private marker");
                due(a,b,slot);
                bad=d.client.submit(Kind.BEACON_SET,handle,0);final long stale=bad;await(()->d.rejected(stale),a,b);
                int step=src+d.f().getInt("width");
                action(a,b,slot,Kind.CELL,step,0);
                check(player(d.f(),slot).getInt("cell")==step&&beacon(d).getBoolean("beaconReturnAllowed"),"real movement from marker");
                JsonValue event=action(a,b,slot,Kind.BEACON_RETURN,beacon(d).getInt("handle"),0);
                check(event.getInt("targetId")==-1&&event.getInt("targetCell")==-1&&event.get("displacements").size==3
                        &&event.get("displacements").getInt(1)==step&&event.get("displacements").getInt(2)==src,"return displacement receipt");
                check(player(d.f(),slot).getInt("cell")==src&&player(o.f(),slot).getInt("cell")==src
                        &&player(o.f(),1-slot).getInt("cell")==mate&&beacon(d).getInt("beaconCharge")==0
                        &&beacon(o).getInt("beaconCharge")==3,"return on both replicas, owner-only charge");
                due(a,b,1-slot);
                int peer=beacon(o).getInt("handle");
                event=action(a,b,1-slot,Kind.CAST_BEACON,peer,enemy);
                check(event.getInt("targetId")==-1&&event.get("castTrace").size>=2
                        &&beacon(o).getInt("beaconCharge")==2&&beacon(d).getInt("beaconCharge")==0,"private hostile cast and trace");
                due(a,b,1-slot);
                action(a,b,1-slot,Kind.CAST_BEACON,beacon(o).getInt("handle"),mate);
                check(player(o.f(),1-slot).getInt("cell")!=mate&&beacon(o).getInt("beaconCharge")==1
                        &&player(d.f(),slot).getInt("cell")==src,"self zap moves only owner");
                System.out.println("PASS native beacon two TCP clients, private markers/charges, real move/return, stale/foreign handles, hostile/self zap seat="+slot);
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    public static final class KeyNetworkSmoke {
        private static JsonValue key(Remote r){
            for(JsonValue i:r.f().get("inventory"))if("SkeletonKey".equals(i.getString("knownType","")))return i;
            throw new AssertionError("missing key");
        }
        private static int hazard(Remote r,int cell){
            JsonValue a=r.f().get("hazards");
            for(int i=0;i<a.size;i+=2)if(a.getInt(i)==cell)return a.getInt(i+1);
            return 0;
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-key-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                        for(int i=0;i<2;i++){
                            SkeletonKey k=new SkeletonKey();k.identify(false);
                            check(k.collect(run.party.heroes()[i].belongings.backpack),"key fixture");
                        }
                        CoopChainsSmoke.KeySmoke.fixture(run,slot);
                        server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"key-authority");
            authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote d=slot==0?a:b,o=slot==0?b:a;
                due(a,b,slot);
                check(key(d).getInt("keyCharge")==3&&!key(d).getBoolean("keyInsertAllowed"),"private unequipped charge");
                BeaconNetworkSmoke.action(a,b,slot,Kind.EQUIP_ITEM,key(d).getInt("handle"),6);
                BeaconNetworkSmoke.action(a,b,1-slot,Kind.EQUIP_ITEM,key(o).getInt("handle"),5);
                int src=player(d.f(),slot).getInt("cell"),door=src+1;
                due(a,b,slot);
                int h=key(d).getInt("handle");
                long foreign=d.client.submit(Kind.KEY_INSERT,key(o).getInt("handle"),door);
                await(()->d.rejected(foreign),a,b);
                JsonValue opened=BeaconNetworkSmoke.action(a,b,slot,Kind.KEY_INSERT,h,door);
                check(opened.getInt("targetId")==-1&&opened.getInt("targetCell")==door,"public target cell, never private handle");
                for(Remote r:new Remote[]{a,b})check(r.f().get("terrain").getInt(door)==Terrain.DOOR,"shared unlocked terrain");
                check(key(d).getInt("keyCharge")==2&&key(o).getInt("keyCharge")==3,"owner-only charge");
                due(a,b,slot);
                long stale=d.client.submit(Kind.KEY_INSERT,h,door);
                await(()->d.rejected(stale),a,b);
                BeaconNetworkSmoke.action(a,b,slot,Kind.KEY_INSERT,key(d).getInt("handle"),door);
                for(Remote r:new Remote[]{a,b})check(r.f().get("terrain").getInt(door)==Terrain.HERO_LKD_DR,"shared relock");
                check(key(d).getInt("keyCharge")==0&&key(d).getBoolean("keyInsertAllowed"),"zero charge supports free reopen");
                // Peer begins diagonal to door, no physical key or artifact needed.
                BeaconNetworkSmoke.action(a,b,1-slot,Kind.UNLOCK,door,Terrain.HERO_LKD_DR);
                for(Remote r:new Remote[]{a,b})check(r.f().get("terrain").getInt(door)==Terrain.DOOR,"peer unlocks shared door");
                check(key(d).getInt("keyCharge")==0&&key(o).getInt("keyCharge")==3,"no charge from peer unlock");
                // Partner creates wall eastwards, safely away from the owner's position.
                int mate=player(o.f(),1-slot).getInt("cell");
                int target=mate+2;
                BeaconNetworkSmoke.action(a,b,1-slot,Kind.KEY_INSERT,key(o).getInt("handle"),target);
                int wall=mate+1;
                check((hazard(o,wall)&CoopNativeProtocol.KEY_WALL)!=0&&key(o).getInt("keyCharge")==1,"wall hazard on real TCP client");
                d.close();await(()->o.f().getBoolean("paused"),o);
                try(Remote rejoin=new Remote(server.port(),slot,slot==0?t0:t1)){
                    await(()->stable(o,rejoin),o,rejoin);
                    check(key(rejoin).getInt("keyCharge")==0&&rejoin.f().get("terrain").getInt(door)==Terrain.DOOR
                            &&(hazard(o,wall)&CoopNativeProtocol.KEY_WALL)!=0,"reconnect retains actual world and owner state");
                }
                System.out.println("PASS native key real two TCP clients, owner-only meter, relock/reopen, wall projection and reconnect seat="+slot);
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }
    public static final class FriendlyFireNetworkSmoke {
        private static boolean setting(Remote r,boolean enabled,int vote){
            return r.f()!=null&&r.f().getBoolean("friendlyFire")==enabled
                    &&r.f().getBoolean("firstFriendlyVote")==(vote==0)
                    &&r.f().getBoolean("secondFriendlyVote")==(vote==1);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-friendly-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                        for(int i=0;i<2;i++){
                            EtherealChains c=new EtherealChains();c.identify(false);
                            check(c.collect(run.party.heroes()[i].belongings.backpack),"chain fixture");
                        }
                        CoopChainsSmoke.FriendlyFireSmoke.fixture(run,slot);server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"friendly-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote d=slot==0?a:b,o=slot==0?b:a;
                due(a,b,slot);check(setting(a,false,-1)&&setting(b,false,-1),"safe default both replicas");
                equip(a,b,slot,6);due(a,b,slot);
                int mate=player(d.f(),1-slot).getInt("cell"),src=player(d.f(),slot).getInt("cell");
                long bad=d.client.submit(Kind.CAST_CHAINS,chains(d).getInt("handle"),mate);
                await(()->d.rejected(bad),a,b);await(()->stable(a,b),a,b);
                long rev=d.f().getLong("revision");float ta=player(d.f(),slot).getFloat("nextTime"),tb=player(o.f(),1-slot).getFloat("nextTime");
                long first=d.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                await(()->d.ack(first,true)&&setting(d,false,slot)&&setting(o,false,slot),a,b);
                check(d.f().getLong("revision")==rev&&player(d.f(),slot).getFloat("nextTime")==ta
                        &&player(o.f(),1-slot).getFloat("nextTime")==tb,"first vote no world time");
                long second=o.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                await(()->o.ack(second,true)&&setting(a,true,-1)&&setting(b,true,-1)&&stable(a,b),a,b);
                check(d.f().getLong("revision")==rev,"enabling no world event");
                JsonValue event=BeaconNetworkSmoke.action(a,b,slot,Kind.CAST_CHAINS,chains(d).getInt("handle"),mate);
                check(event.get("displacements").size==3&&event.get("displacements").getInt(1)==mate
                        &&event.get("displacements").getInt(2)==src+1,"actual teammate displacement receipt");
                for(Remote r:new Remote[]{a,b})check(player(r.f(),1-slot).getInt("cell")==src+1,"both clients see actual displaced hero");
                int target=player(d.f(),1-slot).getInt("id"),hp=player(d.f(),1-slot).getInt("hp");
                for(int i=0;i<12&&player(d.f(),1-slot).getInt("hp")==hp;i++)
                    BeaconNetworkSmoke.action(a,b,slot,Kind.ATTACK,target,0);
                check(player(d.f(),1-slot).getInt("hp")<hp&&player(d.f(),1-slot).getInt("hp")==player(o.f(),1-slot).getInt("hp"),"native PvP HP sync");
                d.close();await(()->o.f().getBoolean("paused"),o);
                try(Remote rejoin=new Remote(server.port(),slot,slot==0?t0:t1)){
                    await(()->stable(o,rejoin)&&setting(o,true,-1)&&setting(rejoin,true,-1),o,rejoin);
                    long off=o.client.submit(Kind.FRIENDLY_FIRE_OFF,-1,0);
                    await(()->o.ack(off,true)&&setting(o,false,-1)&&setting(rejoin,false,-1)&&stable(o,rejoin),o,rejoin);
                    Remote aa=slot==0?rejoin:o,bb=slot==0?o:rejoin;
                    due(aa,bb,slot);
                    long rejected=rejoin.client.submit(Kind.ATTACK,target,0);
                    await(()->rejoin.rejected(rejected),o,rejoin);
                }
                System.out.println("PASS dual TCP friendly default, mutual consent, no time, real pull and melee HP, reconnect and peer opt-out seat="+slot);
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    public static final class AlchemyNetworkSmoke {
        private static JsonValue find(Remote r,String type){
            for(JsonValue i:r.f().get("inventory"))if(type.equals(i.getString("knownType","")))return i;
            return null;
        }
        private static int crystal(Remote r,int slot){
            int cell=player(r.f(),slot).getInt("cell");
            for(JsonValue h:r.f().get("heaps"))if(h.getInt("cell")==cell)return h.getInt("energyHandle");
            return -1;
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-alchemy-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        CoopChainsSmoke.AlchemySmoke.fixture(run,slot);
                        for(int n=0;n<2;n++){
                            com.shatteredpixel.shatteredpixeldungeon.items.Item pot=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost();
                            pot.identify(false);pot.quantity(2);
                            check(pot.collect(run.party.heroes()[n].belongings.backpack),"private potion fixture");
                        }
                        run.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal(4),run.party.heroes()[slot].pos);
                        server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"alchemy-authority");
            authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote d=slot==0?a:b,o=slot==0?b:a;
                due(a,b,slot);
                check(d.f().getBoolean("alchemyAvailable")&&o.f().getBoolean("alchemyAvailable")&&d.f().getInt("energy")==0,"both station projections");
                int dHandle=find(d,"PotionOfFrost").getInt("handle"),oHandle=find(o,"PotionOfFrost").getInt("handle");
                check(dHandle!=oHandle&&find(d,"PotionOfFrost").get("alchemyCosts").getInt(0)==4,"private actual quotes");
                long bad=d.client.submit(Kind.ALCHEMY_CRAFT,dHandle,1);await(()->d.rejected(bad),a,b);
                int ground=crystal(d,slot);check(ground>0&&crystal(o,slot)==ground,"shared ground identity");
                BeaconNetworkSmoke.action(a,b,slot,Kind.PICKUP_ENERGY,ground,0);
                check(d.f().getInt("energy")==4&&o.f().getInt("energy")==4&&crystal(d,slot)==-1,"shared native pickup");
                due(a,b,slot);
                long foreign=d.client.submit(Kind.ALCHEMY_CRAFT,oHandle,1);await(()->d.rejected(foreign),a,b);
                JsonValue evt=BeaconNetworkSmoke.action(a,b,slot,Kind.ALCHEMY_CRAFT,dHandle,1);
                check(evt.getInt("targetId")==-1&&d.f().getInt("energy")==0&&o.f().getInt("energy")==0
                    &&find(d,"PotionOfFrost").getInt("quantity")==1&&find(o,"PotionOfFrost").getInt("quantity")==2
                    &&find(d,"PotionOfSnapFreeze")!=null&&find(o,"PotionOfSnapFreeze")==null,"only owner receives result; shared exact cost");
                due(a,b,slot);
                long stale=d.client.submit(Kind.ALCHEMY_CRAFT,dHandle,1);await(()->d.rejected(stale),a,b);
                due(a,b,1-slot);
                long empty=o.client.submit(Kind.ALCHEMY_CRAFT,oHandle,1);await(()->o.rejected(empty),a,b);
                BeaconNetworkSmoke.action(a,b,1-slot,Kind.ALCHEMY_ENERGIZE,oHandle,1);
                check(d.f().getInt("energy")==6&&o.f().getInt("energy")==6&&find(o,"PotionOfFrost").getInt("quantity")==1,"peer contributes exact energy");
                o.close();await(()->d.f().getBoolean("paused"),d);
                try(Remote back=new Remote(server.port(),1-slot,slot==0?t1:t0)){
                    await(()->stable(d,back),d,back);
                    check(back.f().getInt("energy")==6&&find(back,"PotionOfFrost").getInt("quantity")==1&&find(back,"PotionOfSnapFreeze")==null,"authenticated reconnect");
                    BeaconNetworkSmoke.action(slot==0?d:back,slot==0?back:d,1-slot,Kind.ALCHEMY_CRAFT,find(back,"PotionOfFrost").getInt("handle"),1);
                    check(back.f().getInt("energy")==2&&d.f().getInt("energy")==2&&find(back,"PotionOfSnapFreeze")!=null,"peer craft after reconnect");
                }
                System.out.println("PASS native alchemy TCP shared balances, private craft/quote, stale and foreign, insufficient energy, reconnect and both owners seat="+slot);
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    public static final class AdvancedAlchemyNetworkSmoke {
        private static JsonValue plan(Remote r,int cost,int count){
            for(JsonValue p:r.f().get("alchemyPlans"))if(p.getInt("cost")==cost&&p.get("materials").size==count)return p;
            throw new AssertionError("missing native plan");
        }
        private static JsonValue item(Remote r,String type){return AlchemyNetworkSmoke.find(r,type);}
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-advanced-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        CoopChainsSmoke.AlchemySmoke.fixture(run,slot);
                        com.shatteredpixel.shatteredpixeldungeon.Dungeon.energy=6;
                        for(int n=0;n<2;n++){
                            com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero h=run.party.heroes()[n];
                            for(com.shatteredpixel.shatteredpixeldungeon.items.Item material:new com.shatteredpixel.shatteredpixeldungeon.items.Item[]{
                                    new com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob(),
                                    new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing(),
                                    new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost(),
                                    new com.shatteredpixel.shatteredpixeldungeon.plants.Firebloom.Seed(),
                                    new com.shatteredpixel.shatteredpixeldungeon.plants.Icecap.Seed(),
                                    new com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle.Seed()}){
                                material.identify(false);check(material.collect(h.belongings.backpack),"real material");
                            }
                        }
                        server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"advanced-alchemy-authority");
            authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote d=slot==0?a:b,o=slot==0?b:a;due(a,b,slot);
                JsonValue mixPlan=plan(d,0,3);
                int[] seedHandles=mixPlan.get("materials").asIntArray();
                int dMix=mixPlan.getInt("id"),oMix=plan(o,0,3).getInt("id"),dPlan=plan(d,6,2).getInt("id"),oPlan=plan(o,6,2).getInt("id");
                check(dMix!=oMix&&dPlan!=oPlan,"private handles");
                long foreign=d.client.submit(Kind.ALCHEMY_PLAN,oPlan,7);await(()->d.rejected(foreign),a,b);
                long badPrice=d.client.submit(Kind.ALCHEMY_PLAN,dPlan,1);await(()->d.rejected(badPrice),a,b);
                BeaconNetworkSmoke.action(a,b,slot,Kind.ALCHEMY_PLAN,dMix,1);
                for(int seedHandle:seedHandles)for(JsonValue i:d.f().get("inventory"))
                    check(i.getInt("handle")!=seedHandle,"mixed material handle retired");
                check(item(o,"PotionOfHealing")!=null&&d.f().getInt("energy")==6,"mixed native action free");
                dPlan=plan(d,6,2).getInt("id"); // a native random brew may merge into an ingredient stack.
                BeaconNetworkSmoke.action(a,b,slot,Kind.ALCHEMY_PLAN,dPlan,7);
                check(d.f().getInt("energy")==0&&o.f().getInt("energy")==0&&item(d,"ElixirOfAquaticRejuvenation")!=null
                        &&item(o,"ElixirOfAquaticRejuvenation")==null&&item(o,"GooBlob")!=null,"private result, actual shared payment");
                due(a,b,slot);long replay=d.client.submit(Kind.ALCHEMY_PLAN,dPlan,7);await(()->d.rejected(replay),a,b);
                due(a,b,1-slot);long insufficient=o.client.submit(Kind.ALCHEMY_PLAN,oPlan,7);await(()->o.rejected(insufficient),a,b);
                BeaconNetworkSmoke.action(a,b,1-slot,Kind.ALCHEMY_ENERGIZE,item(o,"PotionOfFrost").getInt("handle"),1);
                check(d.f().getInt("energy")==6&&o.f().getInt("energy")==6&&item(o,"GooBlob")!=null,"peer wallet contribution");
                o.close();await(()->d.f().getBoolean("paused"),d);
                try(Remote back=new Remote(server.port(),1-slot,slot==0?t1:t0)){
                    await(()->stable(d,back),d,back);
                    check(item(back,"ElixirOfAquaticRejuvenation")==null&&item(back,"GooBlob")!=null,"no reserved material after reconnect");
                    int id=plan(back,6,2).getInt("id");
                    BeaconNetworkSmoke.action(slot==0?d:back,slot==0?back:d,1-slot,Kind.ALCHEMY_PLAN,id,7);
                    check(back.f().getInt("energy")==0&&d.f().getInt("energy")==0&&item(back,"ElixirOfAquaticRejuvenation")!=null
                            &&item(back,"ElixirOfAquaticRejuvenation").getBoolean("drinkAllowed")
                            &&!item(back,"ElixirOfAquaticRejuvenation").getBoolean("throwPotionAllowed"),"peer crafted; owner-only safe elixir permission");
                    BeaconNetworkSmoke.action(slot==0?d:back,slot==0?back:d,1-slot,Kind.DRINK_POTION,item(back,"ElixirOfAquaticRejuvenation").getInt("handle"),0);
                    check(item(back,"ElixirOfAquaticRejuvenation")==null&&item(d,"ElixirOfAquaticRejuvenation")!=null,"actual owner drains exactly one elixir");
                }
                System.out.println("PASS advanced TCP exact private offers, mixed recipe, price/foreign/replay rejection, shared balance, reconnect, personal drinking seat="+slot);
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    public static final class PotionEconomyNetworkSmoke {
        private static JsonValue item(Remote r,String type){return AlchemyNetworkSmoke.find(r,type);}
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-might-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopPotionEconomySmoke.seed(),HeroClass.WARRIOR,HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopPotionEconomySmoke.fixture(run,slot);
                        run.floor.cleanWalls();run.party.refreshVision();
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopPotionEconomySmoke.exoticMaterials(run.party.heroes()[1-slot]);
                        server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"might-authority");
            authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote d=slot==0?a:b,o=slot==0?b:a;due(a,b,slot);
                int strength=player(d.f(),slot).getInt("heroStrength"),mateStrength=player(o.f(),1-slot).getInt("heroStrength"),
                    hp=player(d.f(),slot).getInt("maxHp"),mateHP=player(o.f(),1-slot).getInt("maxHp");
                int plan=AdvancedAlchemyNetworkSmoke.plan(d,16,1).getInt("id");
                BeaconNetworkSmoke.action(a,b,slot,Kind.ALCHEMY_PLAN,plan,17);
                JsonValue might=item(d,"ElixirOfMight");
                check(might!=null&&might.getBoolean("drinkAllowed")&&!might.getBoolean("throwPotionAllowed")
                    &&item(o,"ElixirOfMight")==null&&item(d,"PotionOfStrength")==null&&d.f().getInt("energy")==48&&o.f().getInt("energy")==48,"private Might exact shared cost");
                int id=might.getInt("handle");
                due(a,b,1-slot);
                long foreign=o.client.submit(Kind.DRINK_POTION,id,0);await(()->o.rejected(foreign),a,b);
                BeaconNetworkSmoke.action(a,b,slot,Kind.DRINK_POTION,id,0);
                check(item(d,"ElixirOfMight")==null&&player(d.f(),slot).getInt("heroStrength")==strength+1
                    &&player(o.f(),1-slot).getInt("heroStrength")==mateStrength+1
                    &&player(d.f(),slot).getInt("maxHp")>hp&&player(o.f(),1-slot).getInt("maxHp")==mateHP,"native shared strength, personal max HP");
                BeaconNetworkSmoke.action(a,b,1-slot,Kind.ALCHEMY_CRAFT,item(o,"PotionOfHealing").getInt("handle"),1);
                JsonValue shield=item(o,"PotionOfShielding");
                check(shield!=null&&shield.getBoolean("drinkAllowed")&&!shield.getBoolean("throwPotionAllowed"),"known exotic owner flags");
                BeaconNetworkSmoke.action(a,b,1-slot,Kind.DRINK_POTION,shield.getInt("handle"),0);
                check(player(o.f(),1-slot).getInt("shield")>0&&player(d.f(),slot).getInt("shield")==0,"individual native shield");
                o.close();await(()->d.f().getBoolean("paused"),d);
                try(Remote back=new Remote(server.port(),1-slot,slot==0?t1:t0)){
                    await(()->stable(d,back),d,back);
                    check(item(back,"PotionOfShielding")==null&&player(back.f(),1-slot).getInt("heroStrength")==mateStrength+1
                        &&player(d.f(),slot).getInt("heroStrength")==strength+1,"rejoin actual personal growth");
                }
                System.out.println("PASS dual TCP actual generated Might craft and shared strength, personal max HP and shielding, foreign item denial and reconnect seat="+slot);
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    public static final class ExoticThrowNetworkSmoke {
        private static JsonValue item(Remote r,String type){return AlchemyNetworkSmoke.find(r,type);}
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-exotic-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        CoopChainsSmoke.ExoticThrowSmoke.fixture(run,slot,false);server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"exotic-throw-authority");
            authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote d=slot==0?a:b,o=slot==0?b:a;
                due(a,b,slot);
                int mate=player(o.f(),1-slot).getInt("cell"),center=mate-d.f().getInt("width");
                String[] types={"PotionOfSnapFreeze","PotionOfCorrosiveGas","PotionOfShroudingFog","PotionOfStormClouds"};
                for(String type:types)check(item(d,type)!=null&&item(d,type).getBoolean("throwPotionAllowed")&&!item(d,type).getBoolean("drinkAllowed")&&item(o,type)==null,"known owner throw-only flags "+type);
                int id=item(d,types[0]).getInt("handle");
                long invalid=d.client.submit(Kind.THROW_POTION,id,mate);await(()->d.rejected(invalid),a,b);
                long drink=d.client.submit(Kind.DRINK_POTION,id,0);await(()->d.rejected(drink),a,b);
                BeaconNetworkSmoke.action(a,b,slot,Kind.THROW_POTION,id,center);
                check(item(d,types[0]).getInt("quantity")==1,"one snap unit consumed");
                BeaconNetworkSmoke.action(a,b,slot,Kind.THROW_POTION,item(d,types[1]).getInt("handle"),center);
                check(BrewNetworkSmoke.hazard(d,center,1)&&BrewNetworkSmoke.hazard(o,center,1),"native acid visible to both");
                BeaconNetworkSmoke.action(a,b,slot,Kind.THROW_POTION,item(d,types[2]).getInt("handle"),mate);
                check(BrewNetworkSmoke.hazard(d,mate,CoopNativeProtocol.SMOKE_SCREEN)&&BrewNetworkSmoke.hazard(o,mate,CoopNativeProtocol.SMOKE_SCREEN),"friendly fog and both projections");
                BeaconNetworkSmoke.action(a,b,slot,Kind.THROW_POTION,item(d,types[3]).getInt("handle"),mate);
                check(BrewNetworkSmoke.hazard(d,mate,CoopNativeProtocol.STORM_CLOUD)&&BrewNetworkSmoke.hazard(o,mate,CoopNativeProtocol.STORM_CLOUD),"friendly owned storm both projections");
                o.close();await(()->d.f().getBoolean("paused"),d);
                try(Remote back=new Remote(server.port(),1-slot,slot==0?t1:t0)){
                    await(()->stable(d,back),d,back);
                    check(BrewNetworkSmoke.hazard(back,mate,CoopNativeProtocol.SMOKE_SCREEN)&&BrewNetworkSmoke.hazard(back,mate,CoopNativeProtocol.STORM_CLOUD),"rejoin full cloud extent");
                }
                System.out.println("PASS actual dual TCP known exotic throw-only flags, friendly denial/support, acid, fog/storm extent and reconnect seat="+slot);
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    public static final class HoneyNetworkSmoke {
        private static JsonValue item(Remote r,String type){return AlchemyNetworkSmoke.find(r,type);}
        private static JsonValue bee(Remote r){
            for(JsonValue e:r.f().get("entities"))if("Bee".equals(e.getString("type","")))return e;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-honey-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopChainsSmoke.CoopHoneySmoke.fixture(run,slot,2);
                        check(new com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfHoneyedHealing()
                                .collect(run.party.heroes()[1-slot].belongings.backpack),"peer honey fixture");
                        server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"honey-authority");
            authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote d=slot==0?a:b,o=slot==0?b:a;
                due(a,b,slot);
                int mate=player(o.f(),1-slot).getInt("cell"),center=mate-d.f().getInt("width");
                JsonValue pot=item(d,"Honeypot");
                check(pot!=null&&pot.getBoolean("honeyShatterAllowed")&&pot.getBoolean("honeyThrowAllowed")
                        &&!pot.getBoolean("honeyEatAllowed")&&item(o,"Honeypot")==null,"owner pot affordances");
                long bad=d.client.submit(Kind.HONEY_THROW,pot.getInt("handle"),mate);
                await(()->d.rejected(bad),a,b);
                due(a,b,1-slot);
                long foreign=o.client.submit(Kind.HONEY_SHATTER,pot.getInt("handle"),0);
                await(()->o.rejected(foreign),a,b);
                BeaconNetworkSmoke.action(a,b,slot,Kind.HONEY_THROW,pot.getInt("handle"),center);
                check(item(d,"Honeypot").getInt("quantity")==1&&bee(d)!=null&&bee(o)!=null
                        &&bee(d).getBoolean("hostile")&&bee(o).getBoolean("hostile"),"native wild bee on both clients");
                int target=bee(o).getInt("cell");
                BeaconNetworkSmoke.action(a,b,1-slot,Kind.THROW_POTION,item(o,"ElixirOfHoneyedHealing").getInt("handle"),target);
                check(item(o,"ElixirOfHoneyedHealing")==null&&bee(d)!=null&&bee(o)!=null
                        &&!bee(d).getBoolean("hostile")&&!bee(o).getBoolean("hostile"),"actual native tame on both clients");
                BeaconNetworkSmoke.action(a,b,slot,Kind.HONEY_SHATTER,item(d,"Honeypot").getInt("handle"),0);
                check(item(d,"Honeypot")==null&&item(d,"ShatteredPot")!=null&&item(d,"ShatteredPot").getBoolean("honeyThrowAllowed")
                        &&item(o,"ShatteredPot")==null,"private actual shattered pot");
                o.close();await(()->d.f().getBoolean("paused"),d);
                try(Remote back=new Remote(server.port(),1-slot,slot==0?t1:t0)){
                    await(()->stable(d,back),d,back);
                    boolean tamed=false;for(JsonValue e:back.f().get("entities"))
                        if("Bee".equals(e.getString("type",""))&&!e.getBoolean("hostile"))tamed=true;
                    check(tamed&&item(back,"ElixirOfHoneyedHealing")==null,"rejoin real tamed bee and consumed dose");
                }
                System.out.println("PASS actual dual TCP native pot throw/shatter, wild/tame, personal inventory and reconnect seat="+slot);
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    public static final class BrewNetworkSmoke {
        private static JsonValue item(Remote r,String type){return AlchemyNetworkSmoke.find(r,type);}
        private static boolean hazard(Remote r,int cell,int bit){
            JsonValue h=r.f().get("hazards");
            for(int i=0;i+1<h.size;i+=2)if(h.getInt(i)==cell&&(h.getInt(i+1)&bit)!=0)return true;
            return false;
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-brew-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        CoopChainsSmoke.BrewSmoke.fixture(run,slot);server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"brew-authority");
            authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote d=slot==0?a:b,o=slot==0?b:a;
                due(a,b,slot);
                int c=player(d.f(),slot).getInt("cell")+2,mate=player(d.f(),1-slot).getInt("cell");
                JsonValue ice=item(d,"BlizzardBrew"),fire=item(d,"InfernalBrew");
                check(ice.getBoolean("throwPotionAllowed")&&!ice.getBoolean("drinkAllowed")
                        &&fire.getBoolean("throwPotionAllowed")&&!fire.getBoolean("drinkAllowed"),"known throw-only inventory");
                int handle=ice.getInt("handle");
                long drink=d.client.submit(Kind.DRINK_POTION,handle,0);await(()->d.rejected(drink),a,b);
                long alien=d.client.submit(Kind.THROW_POTION,item(o,"BlizzardBrew").getInt("handle"),c);await(()->d.rejected(alien),a,b);
                long friendly=d.client.submit(Kind.THROW_POTION,handle,mate);await(()->d.rejected(friendly),a,b);
                BeaconNetworkSmoke.action(a,b,slot,Kind.THROW_POTION,handle,c);
                check(item(d,"BlizzardBrew")==null&&item(o,"BlizzardBrew")!=null
                        &&hazard(d,c,16)&&hazard(o,c,16),"shared native hazard and separate inventory");
                o.close();await(()->d.f().getBoolean("paused"),d);
                try(Remote back=new Remote(server.port(),1-slot,slot==0?t1:t0)){
                    await(()->stable(d,back),d,back);
                    check(item(back,"BlizzardBrew")!=null&&item(d,"BlizzardBrew")==null
                            &&hazard(back,c,16),"reconnect preserves cloud and private inventory");
                }
                System.out.println("PASS native TCP throw-only permissions, actual impact, foreign/drink/ally rejection, hazard and reconnect seat="+slot);
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    public static final class MoreBrewNetworkSmoke {
        private static JsonValue item(Remote r,String type){return AlchemyNetworkSmoke.find(r,type);}
        private static boolean buff(Remote r,int slot,String name){
            for(JsonValue b:player(r.f(),slot).get("buffs"))if(name.equalsIgnoreCase(b.asString()))return true;
            return false;
        }
        private static void reject(Remote a,Remote b,Remote d,Kind kind,int handle,int cell)throws Exception{
            long seq=d.client.submit(kind,handle,cell);check(seq>=0,"submitted invalid attempt");
            await(()->d.rejected(seq),a,b);
        }
        private static void setting(Remote a,Remote b,Remote d,Remote o,int slot,boolean on)throws Exception{
            long seq=d.client.submit(on?Kind.FRIENDLY_FIRE_ON:Kind.FRIENDLY_FIRE_OFF,-1,0);
            if(on){
                await(()->d.ack(seq,true)&&FriendlyFireNetworkSmoke.setting(d,false,slot)&&FriendlyFireNetworkSmoke.setting(o,false,slot),a,b);
                long second=o.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                await(()->o.ack(second,true)&&FriendlyFireNetworkSmoke.setting(a,true,-1)&&FriendlyFireNetworkSmoke.setting(b,true,-1)&&stable(a,b),a,b);
            }else await(()->d.ack(seq,true)&&FriendlyFireNetworkSmoke.setting(a,false,-1)&&FriendlyFireNetworkSmoke.setting(b,false,-1)&&stable(a,b),a,b);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-more-brew-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        CoopChainsSmoke.MoreBrewSmoke.fixture(run,slot);server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"more-brew-authority");
            authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote d=slot==0?a:b,o=slot==0?b:a;
                due(a,b,slot);
                int c=player(d.f(),slot).getInt("cell")+4,mate=player(d.f(),1-slot).getInt("cell");
                for(String type:new String[]{"ShockingBrew","CausticBrew","AquaBrew"}){
                    JsonValue i=item(d,type);check(i!=null&&i.getBoolean("throwPotionAllowed")&&!i.getBoolean("drinkAllowed"),"native throw-only "+type);
                }
                int caustic=item(d,"CausticBrew").getInt("handle"),aqua=item(d,"AquaBrew").getInt("handle");
                reject(a,b,d,Kind.DRINK_POTION,caustic,0);
                reject(a,b,d,Kind.THROW_POTION,item(o,"AquaBrew").getInt("handle"),c);
                reject(a,b,d,Kind.THROW_POTION,caustic,mate);
                BeaconNetworkSmoke.action(a,b,slot,Kind.THROW_POTION,caustic,c);
                check(!buff(d,1-slot,"Ooze")&&!buff(o,1-slot,"Ooze")&&item(d,"CausticBrew").getInt("quantity")==1
                        &&item(o,"CausticBrew").getInt("quantity")==2,"default protected and exact split");
                BeaconNetworkSmoke.action(a,b,slot,Kind.THROW_POTION,aqua,c);
                check(d.f().get("terrain").getInt(c)==Terrain.WATER&&o.f().get("terrain").getInt(c)==Terrain.WATER
                        &&player(o.f(),1-slot).getInt("cell")==mate&&item(d,"AquaBrew").getInt("quantity")==2,"shared flooded map, no forced mate movement");
                setting(a,b,d,o,slot,true);
                JsonValue event=BeaconNetworkSmoke.action(a,b,slot,Kind.THROW_POTION,item(d,"AquaBrew").getInt("handle"),mate);
                int moved=player(o.f(),1-slot).getInt("cell");
                check(moved!=mate&&player(d.f(),1-slot).getInt("cell")==moved&&event.get("displacements").size==3
                        &&event.get("displacements").getInt(1)==mate&&event.get("displacements").getInt(2)==moved,"authoritative ally displacement receipt");
                setting(a,b,d,o,slot,false);
                BeaconNetworkSmoke.action(a,b,slot,Kind.THROW_POTION,item(d,"ShockingBrew").getInt("handle"),c);
                check(item(d,"ShockingBrew")==null&&item(o,"ShockingBrew")!=null
                        &&BrewNetworkSmoke.hazard(d,c,1048576)&&BrewNetworkSmoke.hazard(o,c,1048576),"native electric hazard projection");
                o.close();await(()->d.f().getBoolean("paused"),d);
                try(Remote back=new Remote(server.port(),1-slot,slot==0?t1:t0)){
                    await(()->stable(d,back),d,back);
                    check(player(back.f(),1-slot).getInt("cell")==moved&&item(back,"ShockingBrew")!=null
                            &&BrewNetworkSmoke.hazard(back,c,1048576)&&!back.f().getBoolean("friendlyFire"),"reconnect preserves actual positions, item and hazard");
                }
                System.out.println("PASS actual dual-client shock/caustic/aqua permissions, shared terrain, displacement receipt and reconnect seat="+slot);
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    public static final class ToolkitNetworkSmoke {
        private static JsonValue item(Remote r,String type){return AlchemyNetworkSmoke.find(r,type);}
        private static JsonValue kit(Remote r){return item(r,"AlchemistsToolkit");}
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-toolkit-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        CoopChainsSmoke.ToolkitSmoke.fixture(run,slot);server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"toolkit-authority");
            authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote d=slot==0?a:b,o=slot==0?b:a;
                await(()->stable(a,b),a,b);
                check(d.f().getInt("alchemyToolkitEnergy")==-1&&o.f().getInt("alchemyToolkitEnergy")==-1
                        &&!d.f().getBoolean("alchemyAvailable")&&!o.f().getBoolean("alchemyAvailable"),"initial no station or portable mode");
                BeaconNetworkSmoke.action(a,b,slot,Kind.EQUIP_ITEM,kit(d).getInt("handle"),6);
                BeaconNetworkSmoke.action(a,b,1-slot,Kind.EQUIP_ITEM,kit(o).getInt("handle"),5);
                for(int i=0;i<6&&d.f().getInt("alchemyToolkitEnergy")==-1;i++)
                    BeaconNetworkSmoke.action(a,b,slot,Kind.WAIT,-1,0);
                check(d.f().getBoolean("alchemyAvailable")&&!o.f().getBoolean("alchemyAvailable")
                        &&d.f().getInt("alchemyToolkitEnergy")==4&&o.f().getInt("alchemyToolkitEnergy")==-1
                        &&kit(d).getInt("toolkitWarmup")==100&&kit(o).getInt("toolkitCharge")==8,"native private warmup projection");
                int plan=AdvancedAlchemyNetworkSmoke.plan(d,8,1).getInt("id");
                due(a,b,1-slot);
                long foreign=o.client.submit(Kind.ALCHEMY_PLAN,plan,9);await(()->o.rejected(foreign),a,b);
                due(a,b,slot);
                long bad=d.client.submit(Kind.ALCHEMY_TOOLKIT_UPGRADE,kit(o).getInt("handle"),1);await(()->d.rejected(bad),a,b);
                BeaconNetworkSmoke.action(a,b,slot,Kind.ALCHEMY_PLAN,plan,9);
                check(d.f().getInt("energy")==8&&o.f().getInt("energy")==8&&d.f().getInt("alchemyToolkitEnergy")==0
                        &&kit(o).getInt("toolkitCharge")==8&&item(d,"BlizzardBrew")!=null&&item(o,"BlizzardBrew")==null,"exact wallet split and private product");
                BeaconNetworkSmoke.action(a,b,slot,Kind.ALCHEMY_TOOLKIT_UPGRADE,kit(d).getInt("handle"),1);
                check(d.f().getInt("energy")==2&&o.f().getInt("energy")==2&&kit(d).getInt("displayedLevel")==10
                        &&kit(d).getInt("toolkitUpgradeLimit")==0&&kit(o).getInt("displayedLevel")==1,"shared upgrade exact");
                int potion=item(d,"ElixirOfIcyTouch").getInt("handle");
                check(item(d,"ElixirOfIcyTouch").getBoolean("drinkAllowed")&&!item(d,"ElixirOfIcyTouch").getBoolean("throwPotionAllowed"),"separate drink and throw permission");
                BeaconNetworkSmoke.action(a,b,slot,Kind.DRINK_POTION,potion,0);
                check(item(d,"ElixirOfIcyTouch")==null&&item(o,"ElixirOfIcyTouch")!=null,"private native elixir consumption");
                d.close();await(()->o.f().getBoolean("paused"),o);
                try(Remote back=new Remote(server.port(),slot,slot==0?t0:t1)){
                    await(()->stable(o,back),o,back);
                    check(back.f().getInt("energy")==2&&back.f().getInt("alchemyToolkitEnergy")==0&&kit(back).getInt("displayedLevel")==10
                            &&item(back,"BlizzardBrew")!=null&&item(back,"ElixirOfIcyTouch")==null,"reconnect exact owner toolkit state");
                }
                System.out.println("PASS real dual TCP toolkit warmup, private wallet, native upgrades, effects and reconnect seat="+slot);
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    /** Two physical TCP connection workers; test assertions limited to received JSON. */
    public static final class CoopSelectorPotionsNetworkSmoke {
        private static JsonValue item(Remote r,String type){
            for(JsonValue row:r.f().get("inventory"))if(type.equals(row.getString("knownType","")))return row;
            return null;
        }
        private static void action(Remote a,Remote b,int slot,Kind kind,int handle,int target)throws Exception{
            reachTurn(a,b,slot);
            Remote d=slot==0?a:b,o=slot==0?b:a;
            int actor=player(d.f(),slot).getInt("id");
            long rev=d.f().getLong("revision"),seq=d.client.submit(kind,handle,target);
            await(()->d.event(actor,kind.name(),rev)!=null&&o.event(actor,kind.name(),rev)!=null,a,b);
            JsonValue own=d.event(actor,kind.name(),rev),other=o.event(actor,kind.name(),rev);
            check(own.getLong("actionId")==other.getLong("actionId")&&own.getLong("inputSequence")==seq
                    &&other.getLong("inputSequence")==-1&&own.getInt("targetId")==-1&&other.getInt("targetId")==-1
                    &&own.getInt("targetCell")==-1&&other.getInt("targetCell")==-1,"private selector event, shared action receipt");
            await(()->stable(a,b),a,b);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-selector-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        CoopSelectorPotionsSmoke.fixture(r,slot);server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"selector-potion-authority");
            auth.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote d=slot==0?a:b,o=slot==0?b:a;
                reachTurn(a,b,slot);
                JsonValue mastery=item(d,"PotionOfMastery"),insp=item(d,"PotionOfDivineInspiration");
                check(mastery.getBoolean("masteryPotionAllowed")&&!mastery.getBoolean("drinkAllowed")&&insp.getInt("inspirationTierMask")==15
                        &&item(o,"PotionOfMastery")==null&&item(o,"PotionOfDivineInspiration")==null,"known source owner only");
                int id=mastery.getInt("handle"),peer=item(o,"Longsword").getInt("handle");
                int req=item(d,"Longsword").getInt("strengthRequirement"),peerReq=item(o,"Longsword").getInt("strengthRequirement");
                long bad=d.client.submit(Kind.USE_MASTERY,id,peer);await(()->d.rejected(bad),a,b);
                reachTurn(a,b,1-slot);
                long foreign=o.client.submit(Kind.USE_MASTERY,id,peer);await(()->o.rejected(foreign),a,b);
                action(a,b,slot,Kind.USE_MASTERY,id,item(d,"Longsword").getInt("handle"));
                check(!item(d,"Longsword").getBoolean("masteryTargetAllowed")&&item(d,"Longsword").getInt("strengthRequirement")==req-2
                        &&item(o,"Longsword").getBoolean("masteryTargetAllowed")&&item(o,"Longsword").getInt("strengthRequirement")==peerReq
                        &&item(d,"PotionOfMastery").getInt("quantity")==1,"native strength requirement private outcome");
                int before=d.f().get("talentPoints").getInt(0),otherBefore=o.f().get("talentPoints").getInt(0);
                action(a,b,slot,Kind.USE_INSPIRATION,item(d,"PotionOfDivineInspiration").getInt("handle"),1);
                check(item(d,"PotionOfDivineInspiration").getInt("inspirationTierMask")==14
                        &&d.f().get("talentPoints").getInt(0)==before+2&&o.f().get("talentPoints").getInt(0)==otherBefore,"personal native tier bonus");
                reachTurn(a,b,slot);
                long dup=d.client.submit(Kind.USE_INSPIRATION,item(d,"PotionOfDivineInspiration").getInt("handle"),1);await(()->d.rejected(dup),a,b);
                check(item(d,"PotionOfDivineInspiration").getInt("quantity")==4,"duplicate leaves source unchanged");
                d.close();await(()->o.f().getBoolean("paused"),o);
                try(Remote back=new Remote(server.port(),slot,slot==0?t0:t1)){
                    await(()->stable(o,back),o,back);
                    check(item(back,"PotionOfDivineInspiration").getInt("inspirationTierMask")==14
                            &&item(back,"Longsword").getInt("strengthRequirement")==req-2,"private state reconnect");
                }
                System.out.println("PASS dual TCP native mastery and inspiration private source/target, personal points and reconnect seat="+slot);
            }finally{
                server.close();auth.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!auth.isAlive(),"authority stopped");
            }
        }
    }

    /** Two independent sockets, actual single native authority and cone actions. */
    public static final class CoopDragonBreathNetworkSmoke {
        private static JsonValue bottle(Remote r){
            for(JsonValue i:r.f().get("inventory"))if("PotionOfDragonsBreath".equals(i.getString("knownType","")))return i;
            throw new AssertionError("native bottle missing");
        }
        private static boolean hasBuff(JsonValue hero,String buff){
            for(JsonValue i:hero.get("buffs"))if(buff.equals(i.asString()))return true;
            return false;
        }
        private static void due(Remote a,Remote b,int slot)throws Exception{
            await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
            for(int i=0;a.f().getInt("dueSlot")!=slot&&i<20;i++){
                Remote d=a.f().getInt("dueSlot")==0?a:b;
                int id=player(d.f(),d.client.slot()).getInt("id");
                long rev=d.f().getLong("revision"),epoch=d.f().getLong("inputEpoch");
                float next=player(d.f(),d.client.slot()).getFloat("nextTime");
                long seq=d.client.submit(Kind.WAIT,-1,0);
                if(seq>=0)await(()->d.event(id,"WAIT",rev)!=null||d.rejected(seq)||d.ack(seq,false)
                        ||d.f().getLong("inputEpoch")!=epoch
                        ||d.f().getLong("revision")>rev&&d.f().getLong("lastSequence")==seq
                            &&player(d.f(),d.client.slot()).getFloat("nextTime")>next,a,b);
                await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
            }
            check(a.f().getInt("dueSlot")==slot,"requested owner due");
        }
        private static void cast(Remote a,Remote b,int slot,int center)throws Exception{
            due(a,b,slot);Remote d=slot==0?a:b,o=slot==0?b:a;
            int actor=player(d.f(),slot).getInt("id");
            long before=d.f().getLong("revision"),seq=d.client.submit(Kind.DRAGON_BREATH,bottle(d).getInt("handle"),center);
            await(()->d.event(actor,"DRAGON_BREATH",before)!=null&&o.event(actor,"DRAGON_BREATH",before)!=null,a,b);
            JsonValue own=d.event(actor,"DRAGON_BREATH",before),peer=o.event(actor,"DRAGON_BREATH",before);
            check(own.getLong("actionId")==peer.getLong("actionId")&&own.getLong("inputSequence")==seq&&peer.getLong("inputSequence")==-1,
                    "same actual action, private input sequence");
            check(own.getInt("targetId")==-1&&peer.getInt("targetId")==-1
                    &&own.getInt("targetCell")==center&&peer.getInt("targetCell")==center
                    &&own.get("castTrace").size>0&&peer.get("castTrace").size>0
                    &&own.getInt("castColor")==peer.getInt("castColor"),"both visible native cone receipts, no inventory id");
            await(()->stable(a,b),a,b);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-breath-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        CoopDragonBreathSmoke.fixture(r,slot,false);server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"dragon-breath-authority");
            authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote d=slot==0?a:b,o=slot==0?b:a;due(a,b,slot);
                int mate=player(o.f(),1-slot).getInt("cell"),center=mate-1;
                int own=bottle(d).getInt("handle"),other=bottle(o).getInt("handle");
                check(own!=other&&bottle(d).getBoolean("dragonBreathAllowed")&&!bottle(d).getBoolean("throwPotionAllowed")
                        &&!bottle(d).getBoolean("drinkAllowed"),"private native aim permission");
                long wrong=d.client.submit(Kind.DRAGON_BREATH,other,center);
                await(()->d.rejected(wrong),a,b);check(bottle(d).getInt("quantity")==3,"foreign handle rejection");
                cast(a,b,slot,center);
                check(bottle(d).getInt("quantity")==2&&bottle(o).getInt("quantity")==1,"exact owner consumption");
                check(!hasBuff(player(d.f(),1-slot),"Burning")&&!hasBuff(player(o.f(),1-slot),"Burning"),
                        "default hidden from damage in native cone");
                due(a,b,slot);long stale=d.client.submit(Kind.DRAGON_BREATH,own,center);
                await(()->d.rejected(stale),a,b);
                long first=d.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->d.ack(first,true),a,b);
                long second=o.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                await(()->o.ack(second,true)&&a.f().getBoolean("friendlyFire")&&b.f().getBoolean("friendlyFire"),a,b);
                cast(a,b,slot,center);
                check(hasBuff(player(d.f(),1-slot),"Burning")&&hasBuff(player(o.f(),1-slot),"Burning")
                        &&bottle(d).getInt("quantity")==1,"actual peer burning with consent");
                o.close();await(()->d.f().getBoolean("paused"),d);
                try(Remote back=new Remote(server.port(),1-slot,slot==0?t1:t0)){
                    await(()->stable(d,back),d,back);
                    check(back.f().getBoolean("friendlyFire")&&hasBuff(player(back.f(),1-slot),"Burning")
                            &&bottle(back).getInt("quantity")==1,"reconnect effect and exact private stack");
                }
                System.out.println("PASS dual TCP native dragon breath cone receipt, caster inventory, consent, rejection and reconnect seat="+slot);
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    /** Actual two independent TCP clients, native seed and real room authority. */
    public static final class CoopPitNetworkSmoke {
        private static JsonValue inventory(Remote r,String type){
            for(JsonValue i:r.f().get("inventory"))if(type.equals(i.getString("knownType","")))return i;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();int[] pit={-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-pit-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(CoopPitSmoke.SEED,HeroClass.WARRIOR,HeroClass.MAGE)){
                        pit[0]=CoopPitSmoke.fixture(run,slot);server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"pit-authority");
            authority.start();
            try(Remote x=new Remote(server.port(),0,t0);Remote y=new Remote(server.port(),1,t1)){
                Remote a=slot==0?x:y,b=slot==0?y:x;
                await(()->stable(x,y),x,y);
                // Schedule the actual drink without giving away the other hero's turn.
                for(int i=0;a.f().getInt("dueSlot")!=slot;i++){
                    check(i<20,"protected owner due");int due=a.f().getInt("dueSlot");
                    Remote next=due==0?x:y;long rev=next.f().getLong("revision");
                    long seq=next.client.submit(Kind.WAIT,-1,0);
                    await(()->next.ack(seq,true)&&stable(x,y)&&next.f().getLong("revision")>rev,x,y);
                }
                JsonValue elixir=inventory(a,"ElixirOfFeatherFall");
                check(elixir!=null&&elixir.getBoolean("drinkAllowed")&&inventory(b,"ElixirOfFeatherFall")==null,"owner-only native feather inventory");
                int cell=pit[0];check(a.f().get("terrain").getInt(cell)==Terrain.CHASM&&b.f().get("terrain").getInt(cell)==Terrain.CHASM,"actual revealed pit");
                long bad=a.client.submit(Kind.PIT_DESCENT,player(a.f(),slot).getInt("cell"),0);
                await(()->a.ack(bad,false),x,y);
                int actorId=player(a.f(),slot).getInt("id");long rev=a.f().getLong("revision");
                long drank=a.client.submit(Kind.DRINK_POTION,elixir.getInt("handle"),0);
                await(()->a.ack(drank,true)&&a.event(actorId,"DRINK_POTION",rev)!=null&&stable(x,y),x,y);
                for(int i=0;player(a.f(),slot).getLong("recoveryActionId")!=0;i++){
                    check(i<20,"native personal drink recovery");
                    int due=a.f().getInt("dueSlot");Remote next=due==0?x:y;
                    long before=next.f().getLong("revision"),q=next.client.submit(Kind.WAIT,-1,0);
                    await(()->next.ack(q,true)&&stable(x,y)&&next.f().getLong("revision")>before,x,y);
                }
                int hp=player(a.f(),slot).getInt("hp"),other=player(b.f(),1-slot).getInt("hp");
                String stream=a.f().getString("stream");
                long va=a.client.submit(Kind.PIT_DESCENT,cell,0);
                await(()->a.ack(va,true)&&a.f().getInt(slot==0?"firstTransitionVote":"secondTransitionVote")==cell,x,y);
                check(a.f().getInt("depth")==1&&stream.equals(b.f().getString("stream")),"one vote did not leave floor");
                long vb=b.client.submit(Kind.PIT_DESCENT,cell,0);
                await(()->b.ack(vb,true)&&stable(x,y)&&a.f().getInt("depth")==2&&b.f().getInt("depth")==2,x,y);
                // World actors may settle between network frames; require final HP.
                await(()->stable(x,y)&&player(b.f(),1-slot).getInt("hp")<other,x,y);
                check(!stream.equals(a.f().getString("stream"))&&a.f().getString("stream").equals(b.f().getString("stream"))
                        &&player(a.f(),slot).getInt("hp")==hp&&player(b.f(),1-slot).getInt("hp")<other,"two real clients got same new floor, own original fall penalty");
                System.out.println("PASS real TCP dual native chasm votes, map change, personal feather and fall damage seat="+slot);
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    public static final class CoopDroneNetworkSmoke {
        static JsonValue tool(Remote r){
            for(JsonValue i:r.f().get("inventory"))if("InstructionTool".equals(i.getString("knownType","")))return i;
            throw new AssertionError("missing native tool");
        }
        static JsonValue drone(Remote r,int owner){
            for(JsonValue e:r.f().get("entities"))if("DroneSprite".equals(e.getString("spriteType",""))&&e.getInt("summonOwnerSlot",-1)==owner)return e;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-drone-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                        for(int i=0;i<2;i++){
                            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool item=new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool();
                            item.identify(false);
                            check(item.collect(run.party.heroes()[i].belongings.backpack),"native tool fixture");
                        }
                        CoopChainsSmoke.fixture(run,slot);server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"native-drone-authority");
            authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote d=slot==0?a:b,o=slot==0?b:a;
                due(a,b,slot);
                check(tool(d).getInt("droneCap")==3&&tool(o).getInt("droneCap")==3&&!tool(d).getBoolean("droneMakeAllowed"),"private unequipped meter");
                BeaconNetworkSmoke.action(a,b,slot,Kind.EQUIP_ITEM,tool(d).getInt("handle"),6);
                BeaconNetworkSmoke.action(a,b,1-slot,Kind.EQUIP_ITEM,tool(o).getInt("handle"),5);
                due(a,b,slot);
                check(tool(d).getBoolean("droneMakeAllowed")&&tool(o).getBoolean("droneMakeAllowed"),"both actual tools ready");
                long wrong=d.client.submit(Kind.DRONE_MAKE,tool(o).getInt("handle"),0);await(()->d.rejected(wrong),a,b);
                BeaconNetworkSmoke.action(a,b,slot,Kind.DRONE_MAKE,tool(d).getInt("handle"),0);
                await(()->drone(d,slot)!=null&&drone(o,slot)!=null,a,b);
                int own=drone(d,slot).getInt("id");
                check(drone(o,slot).getInt("id")==own&&tool(d).getInt("droneCharge")==2&&tool(o).getInt("droneCharge")==3,"same original summoned actor, only actual owner charged");
                BeaconNetworkSmoke.action(a,b,1-slot,Kind.DRONE_MAKE,tool(o).getInt("handle"),0);
                await(()->drone(d,1-slot)!=null&&drone(o,1-slot)!=null,a,b);
                int other=drone(d,1-slot).getInt("id");
                due(a,b,slot);
                long bad=d.client.submit(Kind.DRONE_RECYCLE,tool(d).getInt("handle"),other);
                await(()->d.rejected(bad),a,b);
                int self=player(d.f(),slot).getInt("cell");
                BeaconNetworkSmoke.action(a,b,slot,Kind.DRONE_GUIDE,tool(d).getInt("handle"),self);
                JsonValue recycled=BeaconNetworkSmoke.action(a,b,slot,Kind.DRONE_RECYCLE,tool(d).getInt("handle"),own);
                await(()->drone(d,slot)==null&&drone(o,slot)==null,a,b);
                check(recycled.getInt("targetId")==-1&&drone(d,1-slot)!=null&&tool(d).getInt("droneCharge")==3&&tool(o).getInt("droneCharge")==2,"native recycle, no private actor id leaked");
                d.close();await(()->o.f().getBoolean("paused"),o);
                try(Remote again=new Remote(server.port(),slot,slot==0?t0:t1)){
                    await(()->stable(o,again),o,again);
                    check(drone(again,slot)==null&&drone(again,1-slot)!=null&&drone(again,1-slot).getInt("id")==other
                        &&tool(again).getInt("droneCharge")==3,"reconnect native drone state");
                }
                System.out.println("PASS dual TCP real native drone manufacture/orders/recycle/private meters/reconnect seat="+slot);
            }finally{
                server.close();authority.join(5000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    /** Wire regression for actual Spider Jar armor input, native two-stage heap,
     * disclosed warnings, private command permissions and reconnect. */
    public static final class SpiderJarSmoke {
        static final int BIG=com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.SPIDER;
        static final int SMALL=com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.SMALLSPIDER;
        static JsonValue spider(Remote a,int cell,int image){
            for(JsonValue h:a.f().get("heaps"))if(h.getInt("cell")==cell&&h.getInt("image")==image)return h;
            return null;
        }
        static JsonValue mob(Remote a,int cell){
            for(JsonValue e:a.f().get("entities"))if(e.getInt("cell")==cell&&e.getBoolean("hostile"))return e;
            throw new AssertionError("lost hostile test target");
        }
        static boolean danger(Remote r,int cell){
            JsonValue hazards=r.f().get("hazards");
            for(int i=0;i<hazards.size;i+=2)if(hazards.getInt(i)==cell)return (hazards.getInt(i+1)&1024)!=0;
            return false;
        }
        static void phase(Remote a,Remote b,int cell,int image,boolean wide){
            check(spider(a,cell,image)!=null&&spider(b,cell,image)!=null,"same physical native spider");
            for(Remote r:new Remote[]{a,b}){
                JsonValue h=spider(r,cell,image);
                check(!h.getBoolean("bombLit")&&h.getInt("pickupSlotMask")==0,"lit native conjuration not pickup");
                check(danger(r,cell),"actual visible danger");
                check(danger(r,cell+2)==wide,"native phase danger radius");
            }
        }
        static void waitStep(Remote a,Remote b)throws Exception{
            await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
            Remote next=a.f().getInt("dueSlot")==0?a:b;long rev=next.f().getLong("revision");
            long q=next.client.submit(Kind.WAIT,-1,0);
            await(()->next.ack(q,true)&&stable(a,b)&&next.f().getLong("revision")>rev,a,b);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);boolean actual=args.length>1&&"actual".equals(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();int[] location={-1};
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-spider-wire-"),"0.3.2fix1",1006);
                    HeroClass ninja=actual?HeroClass.NINJA:HeroClass.ROGUE;
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.CoopNinjaSmoke.seed(),slot==0?ninja:HeroClass.WARRIOR,slot==1?ninja:HeroClass.WARRIOR)){
                        location[0]=CoopChainsSmoke.SpiderJarSmoke.fixture(run,slot,actual);server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"spider-jar-authority");
            authority.start();
            try(Remote x=new Remote(server.port(),0,t0);Remote y=new Remote(server.port(),1,t1)){
                Remote d=slot==0?x:y,o=slot==0?y:x;
                due(x,y,1-slot);int c=location[0];
                check(d.f().getInt("armorAbility")==2&&d.f().getBoolean("armorActionAllowed")&&d.f().getBoolean("armorTargeting")
                        &&o.f().getInt("armorAbility")==0&&!o.f().getBoolean("armorActionAllowed"),"private original crown selection/target mode");
                long bad=o.client.submit(Kind.TARGET_ARMOR_ABILITY,c,0);await(()->o.rejected(bad),x,y);
                due(x,y,slot);
                float expected=d.f().getFloat("armorCharge")-d.f().getFloat("armorChargeUse");int peer=player(o.f(),1-slot).getInt("hp");
                JsonValue cast=BeaconNetworkSmoke.action(x,y,slot,Kind.TARGET_ARMOR_ABILITY,c,0);
                phase(d,o,c,BIG,true);
                boolean paid=false;for(JsonValue frame:d.packets)if("frame".equals(frame.getString("type"))
                        &&frame.get("event").getLong("actionId")==cast.getLong("actionId")
                        &&"TARGET_ARMOR_ABILITY".equals(frame.get("event").getString("kind","")))
                    paid|=Math.abs(frame.getFloat("armorCharge")-expected)<.01f;
                check(paid&&mob(d,c).getInt("hp")==1200,"native exact committed charge, actual delayed damage");
                float pausedCharge=d.f().getFloat("armorCharge");
                d.close();await(()->o.f().getBoolean("paused"),o);
                try(Remote again=new Remote(server.port(),slot,slot==0?t0:t1)){
                    await(()->stable(o,again),o,again);
                    phase(again,o,c,BIG,true);
                    check(Math.abs(again.f().getFloat("armorCharge")-pausedCharge)<.01f,"reconnected owner charge unchanged");
                    Remote a=slot==0?again:o,b=slot==0?o:again;
                    for(int n=0;spider(again,c,SMALL)==null;n++){check(n<80,"main fuse actual detonation");waitStep(a,b);}
                    phase(again,o,c,SMALL,false);
                    int hp=mob(again,c).getInt("hp");
                    check(hp<1200&&mob(o,c).getInt("hp")==hp&&mob(again,c+2).getInt("hp")<1200
                            &&player(o.f(),1-slot).getInt("hp")==peer,"same native blast and default friendly protection");
                    for(int n=0;spider(again,c,SMALL)!=null;n++){check(n<100,"actual small fuse detonation");waitStep(a,b);}
                    check(spider(o,c,SMALL)==null&&mob(again,c).getInt("hp")<hp
                            &&mob(o,c).getInt("hp")==mob(again,c).getInt("hp")
                            &&player(o.f(),1-slot).getInt("hp")==peer,"same delayed firework blast and no peer damage");
                }
                System.out.println("PASS actual dual TCP Spider Jar input, private charge, two physical fuse phases, same damage/warnings, reconnect seat="+slot+" actual="+actual);
            } finally {
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    /** Real clients choose dynamic Decoy summon/command, owner entity
     * identities and restart-free reconnect, including rejection of the
     * other's control target or a duplicate free summon. */
    public static final class DecoySmoke {
        static java.util.Set<Integer> ids(Remote r,int seat,int hp){
            java.util.Set<Integer> ids=new java.util.HashSet<>();
            for(JsonValue e:r.f().get("entities"))if("DecoymanSprite".equals(e.getString("spriteType",""))
                    &&e.getInt("summonOwnerSlot",-1)==seat){
                check(e.getInt("maxHp")==hp&&!e.getBoolean("hostile")&&e.getInt("slot")==-1,"original native clone sprite and actual stats");
                ids.add(e.getInt("id"));
            }
            return ids;
        }
        static void mode(Remote r,boolean targeted){
            check(r.f().getInt("armorAbility")==1&&r.f().getBoolean("armorActionAllowed")
                    &&r.f().getBoolean("armorTargeting")==targeted
                    &&r.f().getFloat("armorChargeUse")== (targeted?0f:50f),"actual private dynamic Decoy mode");
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);boolean actual=args.length>1&&"actual".equals(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();int[] cell={-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-decoy-wire-"),"0.3.2fix1",1006);
                    HeroClass type=actual?HeroClass.NINJA:HeroClass.ROGUE;
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.CoopNinjaSmoke.seed(),type,type)){
                        cell[0]=CoopChainsSmoke.DecoySmoke.fixture(run,slot,actual,4);server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"decoy-authority");
            authority.start();
            try(Remote x=new Remote(server.port(),0,t0);Remote y=new Remote(server.port(),1,t1)){
                Remote d=slot==0?x:y,o=slot==0?y:x;
                due(x,y,slot);mode(d,false);mode(o,false);
                long invalid=d.client.submit(Kind.TARGET_ARMOR_ABILITY,cell[0],0);final long premature=invalid;await(()->d.rejected(premature),x,y);
                float expected=d.f().getFloat("armorCharge")-50;
                JsonValue spawned=BeaconNetworkSmoke.action(x,y,slot,Kind.ACTIVATE_ARMOR_ABILITY,-1,0);
                boolean paid=false;
                for(JsonValue f:d.packets)if("frame".equals(f.getString("type"))&&f.get("event").getLong("actionId")==spawned.getLong("actionId")
                        &&"ACTIVATE_ARMOR_ABILITY".equals(f.get("event").getString("kind","")))
                    paid|=Math.abs(f.getFloat("armorCharge")-expected)<.01f;
                check(paid,"native single committed 50 percent charge");
                mode(d,true);mode(o,false);
                java.util.Set<Integer> own=ids(d,slot,60);check(own.size()==3&&ids(o,slot,60).equals(own)&&ids(o,1-slot,40).isEmpty(),"actual three same native clone actor identities");
                BeaconNetworkSmoke.action(x,y,1-slot,Kind.ACTIVATE_ARMOR_ABILITY,-1,0);
                mode(d,true);mode(o,true);
                java.util.Set<Integer> other=ids(o,1-slot,40);
                check(other.size()==1&&ids(d,1-slot,40).equals(other),"other owner has independent native clone");
                due(x,y,slot);
                invalid=d.client.submit(Kind.ACTIVATE_ARMOR_ABILITY,-1,0);final long duplicate=invalid;await(()->d.rejected(duplicate),x,y);
                long wrong=d.client.submit(Kind.TARGET_ARMOR_ABILITY,player(o.f(),1-slot).getInt("cell"),0);
                await(()->d.rejected(wrong),x,y);
                float time=player(d.f(),slot).getFloat("nextTime"),peerTime=player(o.f(),1-slot).getFloat("nextTime"),charge=d.f().getFloat("armorCharge");
                BeaconNetworkSmoke.action(x,y,slot,Kind.TARGET_ARMOR_ABILITY,player(d.f(),slot).getInt("cell"),0);
                check(Math.abs(player(d.f(),slot).getFloat("nextTime")-time)<.001f&&Math.abs(player(o.f(),1-slot).getFloat("nextTime")-peerTime)<.001f
                        &&d.f().getFloat("armorCharge")==charge,"zero-time zero-charge actual command in both frames");
                d.close();await(()->o.f().getBoolean("paused"),o);
                try(Remote again=new Remote(server.port(),slot,slot==0?t0:t1)){
                    await(()->stable(o,again),o,again);
                    mode(again,true);
                    check(ids(again,slot,60).equals(own)&&ids(again,1-slot,40).equals(other)
                            &&again.f().getFloat("armorCharge")==charge,"same actual owned clones and meter after reconnect");
                }
                System.out.println("PASS native two independent Decoy forms, charge, zero-time command, forged control denied and reconnect both clients seat="+slot+" actual="+actual);
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }


    /** No forced state change: actual native displacement invalidates the old
     * input epoch while a previously sent, authenticated opt-out is in flight. */
    public static final class FriendlyFireRevocationNetworkSmoke {
        private static void send(Remote r,String stream,long epoch,long seq,Kind kind)throws Exception{
            java.lang.reflect.Field f=CoopNativeClient.class.getDeclaredField("wire");f.setAccessible(true);
            CoopWireClient wire=(CoopWireClient)f.get(r.client);
            check(wire.send(CoopNativeProtocol.encode(CoopNativeProtocol.object(
                    "type","input","stream",stream,"epoch",epoch,"sequence",seq,
                    "kind",kind.name(),"cell",-1,"quantity",0))),"authenticated test packet sent");
        }
        private static boolean ackAfter(Remote r,long seq,int begin,boolean ok){
            for(int i=begin;i<r.packets.size();i++){
                JsonValue p=r.packets.get(i);
                if("input_ack".equals(p.getString("type"))&&p.getLong("sequence")==seq)
                    return p.getBoolean("queued")==ok;
            }
            return false;
        }
        private static void result(Remote r,Remote a,Remote b,long seq,int begin,boolean expected)throws Exception{
            await(()->ackAfter(r,seq,begin,true)||ackAfter(r,seq,begin,false),a,b);
            check(ackAfter(r,seq,begin,expected),"exact epoch revocation ack expected="+expected+" seq="+seq);
        }
        public static void main(String[] args)throws Exception{
            int caster=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-friendly-revoke-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                        for(int i=0;i<2;i++){
                            EtherealChains c=new EtherealChains();c.identify(false);
                            check(c.collect(run.party.heroes()[i].belongings.backpack),"native chains fixture");
                        }
                        CoopChainsSmoke.FriendlyFireSmoke.fixture(run,caster);server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"friendly-revocation-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=caster==0?a:b,p=caster==0?b:a;
                due(a,b,caster);equip(a,b,caster,6);due(a,b,caster);
                check(!h.f().getBoolean("friendlyFire"),"safe default");
                long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                await(()->h.ack(first,true),a,b);
                long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                await(()->p.ack(second,true)&&stable(a,b)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                long before=p.f().getLong("inputEpoch");
                int target=player(p.f(),1-caster).getInt("cell");
                JsonValue e=BeaconNetworkSmoke.action(a,b,caster,Kind.CAST_CHAINS,chains(h).getInt("handle"),target);
                check(e.get("displacements").size==3,"actual original pull displaces teammate");
                await(()->stable(a,b)&&p.f().getLong("inputEpoch")>before,a,b);
                long epoch=p.f().getLong("inputEpoch"),rev=p.f().getLong("revision");
                float time=p.f().getFloat("time");
                String stream=p.f().getString("stream");
                long seq=p.f().getLong("lastSequence")+1;
                int begin=p.packets.size();
                send(p,stream,before,seq,Kind.FRIENDLY_FIRE_ON);result(p,a,b,seq,begin,false);
                check(p.f().getBoolean("friendlyFire"),"stale proposal does not change setting");
                begin=p.packets.size();send(p,stream,epoch+1,++seq,Kind.FRIENDLY_FIRE_OFF);result(p,a,b,seq,begin,false);
                begin=p.packets.size();send(p,"foreign-room",before,++seq,Kind.FRIENDLY_FIRE_OFF);result(p,a,b,seq,begin,false);
                check(p.f().getBoolean("friendlyFire"),"future epoch and foreign room cannot change setting");
                begin=p.packets.size();send(p,stream,before,++seq,Kind.FRIENDLY_FIRE_OFF);result(p,a,b,seq,begin,true);
                await(()->stable(a,b)&&!h.f().getBoolean("friendlyFire")&&!p.f().getBoolean("friendlyFire"),a,b);
                check(p.f().getFloat("time")==time&&p.f().getLong("revision")==rev&&p.f().getLong("inputEpoch")>epoch,
                        "safe opt-out is no-time and invalidates old queued input");
                begin=p.packets.size();send(p,stream,before,seq,Kind.FRIENDLY_FIRE_OFF);result(p,a,b,seq,begin,false);
                check(!p.f().getBoolean("friendlyFire"),"replay of consumed request denied");
                System.out.println("PASS real TCP actual epoch displacement, stale consent/future/foreign/replay rejected, stale opt-out accepted seat="+(1-caster));
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError(failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }
}
