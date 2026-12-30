package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopTalismanSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.PrecognitiveEye;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import java.nio.file.Files;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import java.util.concurrent.TimeUnit;
import java.util.Arrays;
import java.util.ArrayList;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Real authority, controlled scan fixture and authenticated TCP clients in both seat orientations. */
public final class CoopTalismanNetworkSmoke {
    private static JsonValue talisman(Remote r){
        for(JsonValue i:r.f().get("inventory"))if("TalismanOfForesight".equals(i.getString("knownType","")))return i;
        throw new AssertionError("missing talisman");
    }
    private static JsonValue hostile(Remote r,int pos){
        for(JsonValue e:r.f().get("entities"))if(e.getBoolean("hostile")&&e.getInt("cell")==pos)return e;
        return null;
    }
    private static void due(Remote a,Remote b,int slot)throws Exception{
        await(()->stable(a,b),a,b);
        for(int i=0;a.f().getInt("dueSlot")!=slot&&i<20;i++){
            Remote d=a.f().getInt("dueSlot")==0?a:b;
            int id=player(d.f(),d.client.slot()).getInt("id");long rev=d.f().getLong("revision");
            d.client.submit(Kind.WAIT,-1,0);
            await(()->d.event(id,"WAIT",rev)!=null,a,b);await(()->stable(a,b),a,b);
        }
        check(a.f().getInt("dueSlot")==slot,"requested owner due");
    }
    private static void equip(Remote a,Remote b,int slot,int nativeSlot)throws Exception{
        due(a,b,slot);Remote d=slot==0?a:b;
        int id=player(d.f(),slot).getInt("id");long rev=d.f().getLong("revision");
        d.client.submit(Kind.EQUIP_ITEM,talisman(d).getInt("handle"),nativeSlot);
        await(()->d.event(id,"EQUIP_ITEM",rev)!=null,a,b);await(()->stable(a,b),a,b);
    }
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-talisman-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    for(int i=0;i<2;i++){
                        TalismanOfForesight t=new TalismanOfForesight();t.identify(false);t.fillBattleCharge();
                        check(t.collect(run.party.heroes()[i].belongings.backpack),"native talisman fixture");
                    }
                    CoopTalismanSmoke.Fixture fixture=CoopTalismanSmoke.fixture(run,slot);
                    server.serve(run);
                    // Access private memory here on the actual authority thread,
                    // after the two real TCP clients have completed paid scry.
                    CoopTalismanSmoke.verifyPersonalScanMemory(run,slot,fixture);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"talisman-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            Remote d=slot==0?a:b,o=slot==0?b:a;
            due(a,b,slot);
            int src=player(d.f(),slot).getInt("cell"),w=d.f().getInt("width"),dir=src+5,door=src+1,trap=src+3-w,rat=src+3;
            check(talisman(d).getInt("talismanCharge")==100&&talisman(d).getInt("talismanRange")==5
                    &&!talisman(d).getBoolean("talismanScryAllowed")&&hostile(d,rat)==null&&hostile(o,rat)==null,"no unpaid scan or hidden enemy projection");
            equip(a,b,slot,6);equip(a,b,1-slot,5);due(a,b,slot);
            int handle=talisman(d).getInt("handle"),actor=player(d.f(),slot).getInt("id");
            check(talisman(d).getBoolean("talismanScryAllowed")&&talisman(o).getBoolean("talismanScryAllowed"),"actual equipped scans");
            long bad=d.client.submit(Kind.SCRY_TALISMAN,talisman(o).getInt("handle"),dir);await(()->d.rejected(bad),a,b);
            long self=d.client.submit(Kind.SCRY_TALISMAN,handle,src);await(()->d.rejected(self),a,b);
            check(talisman(d).getInt("talismanCharge")==100&&hostile(d,rat)==null,"invalid scans are side-effect free");
            long rev=d.f().getLong("revision"),seq=d.client.submit(Kind.SCRY_TALISMAN,handle,dir);
            await(()->d.event(actor,"SCRY_TALISMAN",rev)!=null&&o.event(actor,"SCRY_TALISMAN",rev)!=null,a,b);
            JsonValue own=d.event(actor,"SCRY_TALISMAN",rev),other=o.event(actor,"SCRY_TALISMAN",rev);
            check(own.getLong("actionId")==other.getLong("actionId")&&own.getLong("inputSequence")==seq
                    &&other.getLong("inputSequence")==-1&&own.getInt("targetId")==-1&&other.getInt("targetId")==-1,"shared receipt, owner input sequence only");
            for(Remote r:new Remote[]{d,o}){
                JsonValue evt=r==d?own:other,trace=evt.get("castTrace");
                String render=r.f().getString("renderFov");
                check(r.f().get("terrain").getInt(door)==Terrain.DOOR&&r.f().get("terrain").getInt(trap)==Terrain.TRAP,
                        "native team map disclosed door and trap");
                check(hostile(r,rat)!=null&&r.f().getString("teamFov").charAt(rat)=='1'
                        &&render.charAt(rat)=='1'&&r.f().getString("personalFov").charAt(rat)==(r==d?'1':'0'),
                        "normal shared render, actual awareness stays owner-only");
                check(trace.size>0&&trace.size%2==0,"actual clipped native ray");
                for(int i=0;i<trace.size;i++)check(render.charAt(trace.getInt(i))=='1',"never leak non-rendered cone path");
                int target=evt.getInt("targetCell");
                check(target==-1||render.charAt(target)=='1',"unseen aiming direction not disclosed");
            }
            check(talisman(d).getInt("talismanCharge")==95&&talisman(d).getInt("displayedLevel")==1
                    &&talisman(d).getInt("talismanRange")==7&&talisman(o).getInt("talismanCharge")==100
                    &&talisman(o).getInt("displayedLevel")==0,"only actual owner charge and experience");
            due(a,b,1-slot);
            JsonValue remoteFoe=hostile(o,rat);int hp=remoteFoe.getInt("hp");
            long remoteAttack=o.client.submit(Kind.ATTACK,remoteFoe.getInt("id"),0);
            await(()->o.rejected(remoteAttack),a,b);
            check(hostile(o,rat).getInt("hp")==hp&&o.f().getString("personalFov").charAt(rat)=='0'
                    &&o.f().getString("renderFov").charAt(rat)=='1',"normal display does not grant actual remote attack authority");
            due(a,b,slot);
            long stale=d.client.submit(Kind.SCRY_TALISMAN,handle,dir);await(()->d.rejected(stale),a,b);
            d.close();await(()->o.f().getBoolean("paused"),o);
            try(Remote rejoin=new Remote(server.port(),slot,slot==0?t0:t1)){
                await(()->stable(o,rejoin),o,rejoin);
                check(talisman(rejoin).getInt("talismanCharge")==95&&rejoin.f().getString("renderFov").charAt(rat)=='1'
                        &&o.f().getString("renderFov").charAt(rat)=='1'
                        &&rejoin.f().getString("personalFov").charAt(rat)=='1'&&o.f().getString("personalFov").charAt(rat)=='0'
                        &&rejoin.f().get("event").get("castTrace").size==0,"native shared renderer and private awareness on reconnect without effect replay");
            }
            System.out.println("PASS dual TCP Talisman exact map, private vision/charge, clipped trace, forged/stale rejection, reconnect seat="+slot);
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }

    /** Real two-client private eye action and zero-time receipt/reconnect. */
    public static final class EyeNetworkSmoke {
        private static JsonValue eye(Remote r){
            for(JsonValue i:r.f().get("inventory"))if("PrecognitiveEye".equals(i.getString("knownType","")))return i;
            throw new AssertionError("missing private eye");
        }
        private static void equipEye(Remote a,Remote b,int slot,int nativeSlot)throws Exception{
            due(a,b,slot);Remote d=slot==0?a:b;
            int id=player(d.f(),slot).getInt("id");long rev=d.f().getLong("revision");
            d.client.submit(Kind.EQUIP_ITEM,eye(d).getInt("handle"),nativeSlot);
            await(()->d.event(id,"EQUIP_ITEM",rev)!=null,a,b);await(()->stable(a,b),a,b);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-eye-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                        for(int i=0;i<2;i++){
                            PrecognitiveEye eye=CoopTalismanSmoke.EyeSmoke.eye(i==slot?1:0);
                            check(eye.collect(run.party.heroes()[i].belongings.backpack),"real eye fixture");
                        }
                        server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"eye-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote d=slot==0?a:b,o=slot==0?b:a;
                due(a,b,slot);
                int actor=player(d.f(),slot).getInt("id");
                check(eye(d).getInt("eyeCharge")==100&&eye(d).getInt("eyeDodges")==-1&&!eye(d).getBoolean("eyeActivateAllowed"),
                        "unequipped private quote");
                equipEye(a,b,slot,6);equipEye(a,b,1-slot,5);due(a,b,slot);
                check(eye(d).getInt("eyeCapacity")==2&&eye(o).getInt("eyeCapacity")==1
                        &&eye(d).getBoolean("eyeActivateAllowed")&&eye(o).getBoolean("eyeActivateAllowed"),"independent capacity");
                int id=eye(d).getInt("handle");
                long bad=d.client.submit(Kind.ACTIVATE_EYE,eye(o).getInt("handle"),0);await(()->d.rejected(bad),a,b);
                long rev=d.f().getLong("revision");float time=d.f().getFloat("time");
                long seq=d.client.submit(Kind.ACTIVATE_EYE,id,0);
                await(()->d.event(actor,"ACTIVATE_EYE",rev)!=null&&o.event(actor,"ACTIVATE_EYE",rev)!=null,a,b);
                JsonValue own=d.event(actor,"ACTIVATE_EYE",rev),other=o.event(actor,"ACTIVATE_EYE",rev);
                check(own.getLong("actionId")==other.getLong("actionId")&&own.getLong("inputSequence")==seq
                        &&other.getLong("inputSequence")==-1&&own.getInt("targetId")==-1&&other.getInt("targetId")==-1
                        &&own.getInt("targetCell")==-1&&other.getInt("targetCell")==-1,"shared redacted receipt");
                check(d.f().getFloat("time")==time&&o.f().getFloat("time")==time&&eye(d).getInt("eyeCharge")==80
                        &&eye(d).getInt("eyeDodges")==1&&eye(o).getInt("eyeCharge")==100&&eye(o).getInt("eyeDodges")==0,"zero-time independent charges");
                due(a,b,slot);
                long stale=d.client.submit(Kind.ACTIVATE_EYE,id,0);await(()->d.rejected(stale),a,b);
                long rev2=d.f().getLong("revision");d.client.submit(Kind.ACTIVATE_EYE,eye(d).getInt("handle"),0);
                await(()->d.event(actor,"ACTIVATE_EYE",rev2)!=null&&o.event(actor,"ACTIVATE_EYE",rev2)!=null,a,b);
                check(eye(d).getInt("eyeCharge")==60&&eye(d).getInt("eyeDodges")==2&&!eye(d).getBoolean("eyeActivateAllowed"),"capacity saturates");
                due(a,b,slot);long full=d.client.submit(Kind.ACTIVATE_EYE,eye(d).getInt("handle"),0);await(()->d.rejected(full),a,b);
                d.close();await(()->o.f().getBoolean("paused"),o);
                try(Remote rejoin=new Remote(server.port(),slot,slot==0?t0:t1)){
                    await(()->stable(o,rejoin),o,rejoin);
                    check(eye(rejoin).getInt("eyeCharge")==60&&eye(rejoin).getInt("eyeDodges")==2
                            &&eye(o).getInt("eyeCharge")==100&&eye(o).getInt("eyeDodges")==0
                            &&rejoin.event(actor,"ACTIVATE_EYE",-1)==null,"private stored dodge reconnect without incremental action replay");
                }
                System.out.println("PASS dual TCP eye private charge/capacity, shared zero-time receipt, forged/stale rejection, reconnect seat="+slot);
            }finally{
                server.close();authority.join(5000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    /** Unreleased vision diagnostic only: native authority and actual two TCP streams. */
    public static final class PrivateVisionNetworkSmoke {
        private static JsonValue entity(JsonValue f,int id){
            for(JsonValue e:f.get("entities"))if(e.getInt("id")==id)return e;
            return null;
        }
        private static boolean heap(JsonValue f,int cell){
            for(JsonValue h:f.get("heaps"))if(h.getInt("cell")==cell)return true;
            return false;
        }
        private static JsonValue receipt(Remote r,long actionId){
            for(JsonValue p:r.packets)if("frame".equals(p.getString("type"))){
                JsonValue e=p.get("event");
                if(e.getLong("actionId")==actionId)return e;
            }
            return null;
        }
        private static void verify(Remote d,Remote o,int seat,int[] proof,boolean hard){
            JsonValue own=d.f(),peer=o.f();
            int target=proof[2],id=proof[3],remote=proof[0],other=proof[1];
            check(own.getBoolean("privateVision")==hard&&peer.getBoolean("privateVision")==hard,"pinned actual room mode");
            check(player(own,seat).getInt("cell")==remote&&player(peer,1-seat).getInt("cell")==other,
                    "actual own location preserved");
            check(player(own,1-seat).getInt("cell")== (hard?-1:other)
                    &&player(peer,seat).getInt("cell")== (hard?-1:remote),"hidden partner exact coordinate policy");
            check(player(own,seat).getInt("hp")==player(peer,seat).getInt("hp")
                    &&player(own,1-seat).getInt("hp")==player(peer,1-seat).getInt("hp"),"global permitted team HUD HP");
            check(own.getString("personalFov").charAt(target)=='1'&&peer.getString("personalFov").charAt(target)=='0',
                    "actual independent personal FOV");
            check(own.getString("renderFov").charAt(target)=='1'&&peer.getString("renderFov").charAt(target)==(hard?'0':'1')
                    &&peer.getString("teamFov").charAt(target)==(hard?'0':'1'),"private disclosure versus normal union");
            check(own.get("terrain").getInt(target)>=0&&((peer.get("terrain").getInt(target)<0)==hard),
                    "actual unknown remote terrain not sent");
            check(heap(own,target)&&heap(peer,target)!=hard,"exact live heap disclosure");
            if(id>=0){
                check(entity(own,id)!=null&&(entity(peer,id)!=null)!=hard,"exact live enemy IDs and health are not sent to hidden peer");
                check("COMBAT".equals(own.getString("mode"))&&"COMBAT".equals(peer.getString("mode")),
                        "real union threat scheduling unchanged");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            boolean hard=!"normal".equals(mode),read="read".equals(mode),follow="follow".equals(mode),spectator="spectator".equals(mode),vote="vote".equals(mode);
            java.nio.file.Path path=Paths.get(args[2]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<int[]> data=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-vision-tcp-"),"0.3.2fix1",1006);
                    try(CoopRoomStore store=new CoopRoomStore(path)){
                        CoopGeneratedRun run;
                        int[] proof;
                        if(read){
                            com.watabou.utils.Bundle saved=store.read();
                            proof=saved.getIntArray("private_fixture");
                            try(CoopGeneratedRun rejected=CoopGeneratedRun.restore(saved)){
                                throw new AssertionError("ordinary authority must reject an unadmitted private checkpoint");
                            }catch(java.io.IOException expected){check("Private vision not admitted".equals(expected.getMessage()),"explicit production gate");}
                            run=CoopGeneratedRun.restoreVisionDiagnostic(saved);
                        }else{
                            run=hard?CoopGeneratedRun.startVisionDiagnostic(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)
                                    :CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE);
                            proof=vote?com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.PersonalMapMemorySmoke.voteFixture(run,seat)
                                    :com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.PersonalMapMemorySmoke.disjointFixture(run,seat,!follow);
                            if(spectator)com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.PersonalMapMemorySmoke.spectatorFixture(run,seat,proof);
                        }
                        try(CoopGeneratedRun close=run){
                            data.set(proof);ready.countDown();
                            server.serve(run);
                            check(run.party.heroes()[seat].pos==proof[0]&&run.party.heroes()[1-seat].pos==proof[1],"no forbidden remote walk");
                            if(spectator)check(com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.PersonalMapMemorySmoke.spectatorMemoryUntouched(run,1-seat,proof[2]),
                                    "legal spectating does not copy survivor memory to lost actor");
                            if("write".equals(mode)){
                                com.watabou.utils.Bundle b=run.checkpoint();b.put("private_fixture",proof);store.write(b);
                            }
                        }
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"private-vision-authority");
            authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"real fixture ready");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote d=seat==0?a:b,o=seat==0?b:a;
                    int[] proof=data.get();
                    await(()->stable(a,b),a,b);
                    if(vote){
                        String field=seat==0?"firstTransitionVote":"secondTransitionVote";
                        check(d.f().getString("personalFov").charAt(proof[2])=='1'
                                &&o.f().getString("renderFov").charAt(proof[2])=='0',"actual native exit only owner sees");
                        long seq=d.client.submit(Kind.TRANSITION,proof[2],0);
                        await(()->d.ack(seq,true)&&d.f().getInt(field)==proof[2]&&o.f().getInt(field)==-1,a,b);
                        check("EXPLORATION".equals(d.f().getString("mode"))&&d.f().getInt("depth")==1
                                &&o.f().getInt("depth")==1,"single native vote cannot transition or reveal exit coordinate");
                        // Ensure the peer actually received a publication, not merely stale initial state.
                        o.client.requestResync();await(()->o.f().getInt(field)==-1&&o.client.ready(),a,b);
                        long cancel=d.client.submit(Kind.CANCEL,-1,0);
                        await(()->d.ack(cancel,true)&&d.f().getInt(field)==-1,a,b);
                        System.out.println("PASS independent native vision disclosure seat="+seat+" "+mode);
                        return;
                    }
                    if(spectator){
                        JsonValue own=d.f(),peer=o.f();
                        check(peer.getBoolean("spectator")&&!own.getBoolean("spectator")
                                &&peer.getInt("cameraTargetId")==player(own,seat).getInt("id")
                                &&peer.getString("personalFov").indexOf('1')<0
                                &&peer.getString("renderFov").equals(own.getString("renderFov"))
                                &&peer.get("terrain").getInt(proof[2])>=0&&entity(peer,proof[3])!=null,
                                "actual lost spectator sees survivor's authorized current map only");
                        check(o.client.submit(Kind.WAIT,-1,0)==-1,"native client spectator input gate");
                        java.lang.reflect.Field transport=CoopNativeClient.class.getDeclaredField("wire");transport.setAccessible(true);
                        CoopWireClient wire=(CoopWireClient)transport.get(o.client);
                        long rejected=peer.getLong("lastSequence")+1;
                        check(wire.send(CoopNativeProtocol.encode(CoopNativeProtocol.object("type","input",
                                "stream",peer.getString("stream"),"epoch",peer.getLong("inputEpoch"),"sequence",rejected,
                                "kind","WAIT","cell",-1,"quantity",0))),"malicious raw spectator input sent over actual transport");
                        await(()->o.ack(rejected,false)||o.rejected(rejected),a,b);
                        o.close();await(()->!d.f().getBoolean("paused"),d);
                        try(Remote rejoin=new Remote(server.port(),1-seat,seat==0?t1:t0)){
                            await(()->stable(d,rejoin),d,rejoin);
                            check(rejoin.f().getBoolean("spectator")&&rejoin.f().getString("personalFov").indexOf('1')<0
                                    &&rejoin.f().getString("renderFov").equals(d.f().getString("renderFov")),"real spectator reconnect remains read-only");
                        }
                        System.out.println("PASS independent native vision disclosure seat="+seat+" "+mode);
                        return;
                    }
                    verify(d,o,seat,proof,hard);
                    due(a,b,seat);
                    int actor=player(d.f(),seat).getInt("id");long rev=d.f().getLong("revision");
                    d.client.submit(Kind.WAIT,-1,0);
                    await(()->d.event(actor,"WAIT",rev)!=null,a,b);
                    JsonValue own=d.event(actor,"WAIT",rev);
                    await(()->receipt(o,own.getLong("actionId"))!=null,a,b);
                    JsonValue other=receipt(o,own.getLong("actionId"));
                    if(hard){
                        check("WORLD".equals(other.getString("type"))&&other.getInt("actorId")==0
                                &&other.getInt("from")==-1&&other.getInt("to")==-1&&other.getInt("targetId")==-1
                                &&other.getInt("targetCell")==-1&&other.get("castTrace").size==0&&other.get("kind").isNull()
                                &&other.getLong("inputSequence")==-1,"hidden owner action receipt cannot expose geometry/type");
                    }else check("HERO".equals(other.getString("type"))&&other.getInt("actorId")==actor
                            &&"WAIT".equals(other.getString("kind")),"normal action remains shared");
                    due(a,b,1-seat);verify(d,o,seat,proof,hard);
                    if(proof[3]>=0){
                        int hp=entity(d.f(),proof[3]).getInt("hp");
                        long attack=o.client.submit(Kind.ATTACK,proof[3],0);
                        await(()->o.rejected(attack)||o.ack(attack,false),a,b);
                        check(entity(d.f(),proof[3]).getInt("hp")==hp,"guessing remote native enemy ID never grants authority");
                    }else{
                        long request=o.client.submit(Kind.FOLLOW,-1,0);
                        await(()->o.ack(request,true)&&o.rejected(request),a,b);
                        check(player(o.f(),1-seat).getInt("cell")==proof[1],"private FOLLOW no hidden coordinate oracle");
                    }
                    o.close();await(()->d.f().getBoolean("paused"),d);
                    try(Remote rejoin=new Remote(server.port(),1-seat,seat==0?t1:t0)){
                        await(()->stable(d,rejoin),d,rejoin);verify(d,rejoin,seat,proof,hard);
                        if(hard){JsonValue snapshot=rejoin.f().get("event");
                            check(snapshot.getInt("actorId")==0&&snapshot.getInt("from")==-1&&snapshot.getInt("to")==-1
                                    &&snapshot.getInt("targetId")==-1&&snapshot.get("castTrace").size==0,"private snapshot does not replay hidden receipt");}
                    }
                }
                System.out.println("PASS independent native vision disclosure seat="+seat+" "+mode);
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    /** Hard, unreleased native discovery, transfer, witness and room restore. */
    public static final class PrivateKnowledgeNetworkSmoke {
        static JsonValue item(Remote r,int image){
            for(JsonValue i:r.f().get("inventory"))if(i.getInt("image")==image)return i;
            throw new AssertionError("missing native item image "+image);
        }
        static JsonValue examined(Remote r,int image){
            for(JsonValue i:r.f().get("inventory"))if(i.getInt("image")==image&&i.getBoolean("levelKnown")&&i.getBoolean("curseKnown"))return i;
            throw new AssertionError("missing physically examined transferred gear");
        }
        static boolean typed(JsonValue i,String type){return type.equals(i.getString("knownType",""));}
        static void act(Remote a,Remote b,int slot,Kind kind,int target,int amount)throws Exception{
            due(a,b,slot);Remote d=slot==0?a:b;
            long rev=d.f().getLong("revision");int actor=player(d.f(),slot).getInt("id");
            long seq=d.client.submit(kind,target,amount);
            await(()->d.event(actor,kind.name(),rev)!=null||d.rejected(seq)||d.ack(seq,false),a,b);
            check(d.event(actor,kind.name(),rev)!=null,"actual native accepted "+kind);
            await(()->stable(a,b),a,b);
        }
        static void transfer(Remote a,Remote b,int slot,int image,int amount)throws Exception{
            Remote d=slot==0?a:b,o=slot==0?b:a;
            int cell=player(d.f(),slot).getInt("cell"),handle=item(d,image).getInt("handle");
            act(a,b,slot,Kind.DROP_ITEM,handle,amount);
            JsonValue heap=groundAt(d.f(),slot);
            check(heap!=null&&heap.getInt("image")==image&&heap.getInt("itemHandle")>0,"actual physical randomized label on the ground");
            int ground=heap.getInt("itemHandle"),next=safeAdjacent(d.f(),slot);
            check(next>=0,"actual safe movement cell for exchange");
            act(a,b,slot,Kind.CELL,next,0);
            act(a,b,1-slot,Kind.CELL,cell,0);
            act(a,b,1-slot,Kind.PICKUP_ITEM,ground,0);
            check(groundAt(o.f(),1-slot)==null,"physical item removed from native heap");
        }
        static void checkAfter(Remote d,Remote o,int[] im,boolean hard,boolean transferred){
            check(typed(item(d,im[3]),"ScrollOfTerror")&&typed(item(o,im[3]),"ScrollOfTerror")!=hard,
                    "actual unknown regular scroll knowledge independent in hard, shared in normal");
            JsonValue pot=item(o,im[2]);
            check(typed(pot,"PotionOfHaste")!=hard,"receiver native potion type knowledge not copied by transfer");
            if(transferred){
                JsonValue ring=examined(o,im[4]),wand=examined(o,im[5]);
                check(ring.getInt("displayedLevel")==2&&wand.getInt("displayedLevel")==1,
                        "same physically examined native gear retains level");
                check(typed(ring,"RingOfHaste")!=hard&&typed(wand,"WandOfFrost")!=hard,
                        "physical examination is retained but hard type identity does not transfer");
                if(hard)check(!wand.getBoolean("zapAllowed")&&wand.get("zapAim").isNull(),"unidentified hard wand action does not leak type");
                check(wand.getBoolean("wandChargesKnown")!=hard&&wand.getInt("wandMaxCharges")== (hard?-1:3)
                        &&(hard?wand.getInt("wandCharges")==-1:wand.getInt("wandCharges")>=0),"private transferred Frost capacity does not leak");
            }
        }
        static JsonValue originalStock(Remote r,int image){
            for(JsonValue q:r.f().get("shopOffers"))if("SHARED_ORIGINAL".equals(q.getString("category"))&&q.getInt("image")==image)return q;
            throw new AssertionError("missing actual generated physical original stock");
        }
        static int thiefCharge(Remote r){
            for(JsonValue i:r.f().get("inventory"))if(typed(i,"MasterThievesArmband"))return i.getInt("armbandCharge");
            throw new AssertionError("missing actual thief artifact");
        }
        static void verifyMarketStock(Remote d,Remote o,int[] im){
            JsonValue a=originalStock(d,im[9]),b=originalStock(o,im[9]);
            check(a.getInt("id")==b.getInt("id")&&a.getInt("price")==im[10]&&b.getInt("price")==im[10]
                    &&!a.get("knownType").isNull()&&b.get("knownType").isNull()
                    &&!a.getString("displayName").equals(b.getString("displayName")),
                    "same generated physical stock, neutral price, private native names");
            check(a.getInt("stealChargeCost")==im[11]&&b.getInt("stealChargeCost")==im[11]
                    &&a.getInt("stealChancePermille")==1000&&b.getInt("stealChancePermille")==1000
                    &&a.getInt("stealQuote")>0&&b.getInt("stealQuote")>0&&a.getInt("stealQuote")!=b.getInt("stealQuote"),
                    "equal native neutral theft price/chance, recipient-bound quote");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            boolean divination=mode.startsWith("divination-");
            boolean hard=!"normal".equals(mode),read="read".equals(mode)||"divination-read".equals(mode)||"shop-read".equals(mode),separate="witness".equals(mode),shop=mode.startsWith("shop"),lost="lost".equals(mode);
            java.nio.file.Path path=Paths.get(args[2]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<int[]> proof=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-knowledge-tcp-"),"0.3.2fix1",1006);
                    try(CoopRoomStore store=new CoopRoomStore(path)){
                        CoopGeneratedRun run;int[] im;
                        if(read){com.watabou.utils.Bundle saved=store.read();im=saved.getIntArray("knowledge_fixture");run=CoopGeneratedRun.restoreVisionDiagnostic(saved);}
                        else{
                            run=hard?CoopGeneratedRun.startVisionDiagnostic(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)
                                    :CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE);
                            im=divination?com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.PersonalMapMemorySmoke.knowledgeDivinationFixture(run,seat)
                                    :shop?com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.PersonalMapMemorySmoke.knowledgeShopFixture(run,seat)
                                    :lost?com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.PersonalMapMemorySmoke.knowledgeLostFixture(run,seat)
                                    :com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.PersonalMapMemorySmoke.knowledgeFixture(run,seat,separate);
                        }
                        try(CoopGeneratedRun close=run){
                            proof.set(im);ready.countDown();server.serve(run);
                            if(divination)com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.PersonalMapMemorySmoke.verifyKnowledgeDivination(run,seat,im);
                            else if(!separate&&!shop)com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.PersonalMapMemorySmoke.verifyKnowledgeDescriptions(run,seat,hard);
                            if("write".equals(mode)||"divination-write".equals(mode)||"shop-write".equals(mode)){com.watabou.utils.Bundle saved=run.checkpoint();saved.put("knowledge_fixture",im);store.write(saved);}
                        }
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"private-knowledge-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native knowledge fixture ready");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote d=seat==0?a:b,o=seat==0?b:a;int[] im=proof.get();
                    await(()->stable(a,b),a,b);
                    if(divination){
                        check(typed(item(d,im[0]),"ScrollOfDivination")&&typed(item(o,im[0]),"ScrollOfDivination"),
                                "same native exotic known appearance");
                        if(!read){
                            act(a,b,seat,Kind.READ_SCROLL,item(d,im[0]).getInt("handle"),0);
                        }
                        check(d.f().getInt("divinationSerial")==1&&d.f().get("divinationNames").size==4
                                &&d.f().get("divinationImages").size==4&&o.f().getInt("divinationSerial")==0
                                &&o.f().get("divinationNames").size==0&&item(d,im[0]).getInt("quantity")==1
                                &&item(o,im[0]).getInt("quantity")==2,"native effect receipt belongs only to actual reader, one unit paid");
                        System.out.println("PASS native private knowledge seat="+seat+" "+mode);return;
                    }
                    if(lost){
                        for(JsonValue i:d.f().get("inventory"))check(i.getInt("image")!=im[2]&&i.getInt("image")!=im[3],
                                "native lost inventory hides physical known stacks");
                        check(!typed(item(o,im[2]),"PotionOfHaste")&&!typed(item(o,im[3]),"ScrollOfTerror"),
                                "peer type memory unaffected by other owner's loss");
                        JsonValue pack=groundAt(o.f(),1-seat);
                        check(pack!=null&&pack.getInt("pickupSlotMask")==1<<seat,"native lost backpack owner-only ground capability");
                        int marker=pack.getInt("itemHandle");
                        due(a,b,1-seat);
                        long bad=o.client.submit(Kind.PICKUP_ITEM,marker,0);
                        await(()->o.rejected(bad)||o.ack(bad,false),a,b);
                        check(groundAt(o.f(),1-seat).getInt("itemHandle")==marker,"foreign recovery rejected");
                        // Reconnect while still locked: no knowledge or lost inventory bypass.
                        d.close();await(()->o.f().getBoolean("paused"),o);
                        try(Remote rejoin=new Remote(server.port(),seat,seat==0?t0:t1)){
                            await(()->stable(o,rejoin),o,rejoin);
                            for(JsonValue i:rejoin.f().get("inventory"))check(i.getInt("image")!=im[2]&&i.getInt("image")!=im[3],
                                    "reconnect cannot expose locked physical known items");
                            Remote x=seat==0?rejoin:o,y=seat==0?o:rejoin;
                            int away=im[8]+rejoin.f().getInt("width");
                            act(x,y,1-seat,Kind.CELL,away,0);
                            act(x,y,seat,Kind.CELL,im[8],0);
                            act(x,y,seat,Kind.PICKUP_ITEM,groundAt(rejoin.f(),seat).getInt("itemHandle"),0);
                            check(typed(item(rejoin,im[2]),"PotionOfHaste")&&typed(item(rejoin,im[3]),"ScrollOfTerror")
                                    &&item(rejoin,im[2]).getInt("quantity")==1&&item(rejoin,im[3]).getInt("quantity")==1
                                    &&!typed(item(o,im[2]),"PotionOfHaste")&&!typed(item(o,im[3]),"ScrollOfTerror"),
                                    "native marker recovery retains exact owner's type knowledge only");
                        }
                        System.out.println("PASS native private knowledge seat="+seat+" "+mode);return;
                    }
                    if(shop){
                        check(d.f().getInt("depth")==6&&o.f().getInt("depth")==6,"actual generated D6 merchant");
                        verifyMarketStock(d,o,im);
                        if(read){
                            JsonValue stock=originalStock(o,im[9]);int id=stock.getInt("id"),quote=stock.getInt("stealQuote");
                            int me=thiefCharge(o),mate=thiefCharge(d),gold=o.f().getInt("gold");
                            o.close();await(()->d.f().getBoolean("paused"),d);
                            try(Remote rejoin=new Remote(server.port(),1-seat,seat==0?t1:t0)){
                                await(()->stable(d,rejoin),d,rejoin);
                                verifyMarketStock(d,rejoin,im);
                                JsonValue fresh=originalStock(rejoin,im[9]);
                                check(fresh.getInt("stealQuote")!=quote&&fresh.getInt("id")==id,"fresh authenticated quote retains neutral original stock");
                                Remote x=seat==0?d:rejoin,y=seat==0?rejoin:d;
                                act(x,y,1-seat,Kind.STEAL_OFFER,id,fresh.getInt("stealQuote"));
                                check(thiefCharge(rejoin)==me-im[11]&&thiefCharge(d)==mate&&rejoin.f().getInt("gold")==gold
                                        &&item(rejoin,im[9]).get("knownType").isNull(),"actual theft transfers physical unknown item, charges neutral exact amount");
                                for(JsonValue q:d.f().get("shopOffers"))check(q.getInt("id")!=id,"actual physical stock consumed only once");
                            }
                            System.out.println("PASS native private knowledge seat="+seat+" "+mode);return;
                        }
                        JsonValue quote=null;
                        for(JsonValue s:d.f().get("shopSales"))if(s.getInt("image")==im[2]&&s.getInt("quantity")==1&&s.getBoolean("canSellHere"))quote=s;
                        check(quote!=null&&typed(item(d,im[2]),"PotionOfHaste")&&!typed(item(o,im[2]),"PotionOfHaste"),"actual private sale quote, known owner only");
                        int gold=d.f().getInt("gold"),price=quote.getInt("price");
                        check(price==30,"known haste sale uses neutral native unidentified value, not a discovery oracle");
                        boolean peerQuote=false;
                        for(JsonValue s:o.f().get("shopSales"))if(s.getInt("image")==im[2]&&s.getInt("quantity")==1)
                            peerQuote=s.getInt("price")==price;
                        check(peerQuote,"unknown peer's same native single-unit sale value");
                        act(a,b,seat,Kind.SELL_OFFER,quote.getInt("id"),0);
                        check(d.f().getInt("gold")==gold+price,"real native sale proceeds");
                        JsonValue ownerOffer=null,peerOffer=null;
                        for(JsonValue q:d.f().get("shopOffers"))if("SHARED_BUYBACK".equals(q.getString("category"))&&q.getInt("image")==im[2])ownerOffer=q;
                        for(JsonValue q:o.f().get("shopOffers"))if("SHARED_BUYBACK".equals(q.getString("category"))&&q.getInt("image")==im[2])peerOffer=q;
                        check(ownerOffer!=null&&peerOffer!=null&&ownerOffer.getInt("id")==peerOffer.getInt("id")
                                &&typed(ownerOffer,"PotionOfHaste")&&!typed(peerOffer,"PotionOfHaste")
                                &&!ownerOffer.getString("displayName").equals(peerOffer.getString("displayName"))
                                &&ownerOffer.getInt("price")==peerOffer.getInt("price"),"same physical stock/random color, recipient-private native preview");
                        act(a,b,1-seat,Kind.BUY_OFFER,peerOffer.getInt("id"),0);
                        check(item(o,im[2]).getInt("quantity")==3&&!typed(item(o,im[2]),"PotionOfHaste")
                                &&o.f().getInt("gold")==gold,"actual unknown-type physical buyback merge without identification");
                        verifyMarketStock(d,o,im);
                        System.out.println("PASS native private knowledge seat="+seat+" "+mode);return;
                    }
                    if(read){checkAfter(d,o,im,true,true);System.out.println("PASS native private knowledge seat="+seat+" "+mode);return;}
                    check(typed(item(a,im[0]),"PotionOfHealing")&&typed(item(b,im[0]),"PotionOfHealing")!=hard
                            &&typed(item(b,im[1]),"PotionOfLiquidFlame")&&typed(item(a,im[1]),"PotionOfLiquidFlame")!=hard,
                            "original class starting types independent only in hard");
                    check(!typed(item(d,im[2]),"PotionOfHaste")&&!typed(item(o,im[2]),"PotionOfHaste"),"unexamined shared random color");
                    if(separate){
                        act(a,b,seat,Kind.THROW_POTION,item(d,im[7]).getInt("handle"),im[8]);
                        check(typed(item(d,im[7]),"PotionOfPurity")&&!typed(item(o,im[7]),"PotionOfPurity"),
                                "actual visible native shatter identifies only visible seat");
                        System.out.println("PASS native private knowledge seat="+seat+" "+mode);return;
                    }
                    act(a,b,seat,Kind.DRINK_POTION,item(d,im[2]).getInt("handle"),0);
                    check(typed(item(d,im[2]),"PotionOfHaste")&&item(d,im[2]).getInt("quantity")==1
                            &&typed(item(o,im[2]),"PotionOfHaste")!=hard,"actual drink spends and discovers only authorized reader");
                    JsonValue before=item(d,im[3]);
                    check(before.getBoolean("unknownScrollAllowed")&&!before.getBoolean("directScrollAllowed")
                            &&!before.getBoolean("targetScrollAllowed"),"unknown rune cannot disclose direct/target family");
                    act(a,b,seat,Kind.READ_SCROLL,before.getInt("handle"),0);
                    check(typed(item(d,im[3]),"ScrollOfTerror")&&item(d,im[3]).getInt("quantity")==1
                            &&typed(item(o,im[3]),"ScrollOfTerror")!=hard,"actual private native reading");
                    act(a,b,seat,Kind.READ_TARGET_SCROLL,item(d,im[6]).getInt("handle"),item(d,im[4]).getInt("handle"));
                    check(typed(item(d,im[4]),"RingOfHaste")&&item(d,im[4]).getInt("displayedLevel")==2
                            &&!typed(item(o,im[4]),"RingOfHaste"),"physical ring identification pays real scroll, peer ring never physically examined");
                    act(a,b,seat,Kind.READ_TARGET_SCROLL,item(d,im[6]).getInt("handle"),item(d,im[5]).getInt("handle"));
                    check(typed(item(d,im[5]),"WandOfFrost")&&item(d,im[5]).getInt("displayedLevel")==1
                            &&!typed(item(o,im[5]),"WandOfFrost"),"actual native wand identified by scroll only");
                    act(a,b,seat,Kind.THROW_POTION,item(d,im[7]).getInt("handle"),im[8]);
                    check(typed(item(d,im[7]),"PotionOfPurity")&&typed(item(o,im[7]),"PotionOfPurity"),"both real visible witnesses learn native recognizable shatter");
                    transfer(a,b,seat,im[2],1);check(item(o,im[2]).getInt("quantity")==3,"exact native transferred potion stack merge");
                    transfer(a,b,seat,im[4],1);transfer(a,b,seat,im[5],1);
                    checkAfter(d,o,im,hard,true);
                    o.close();await(()->d.f().getBoolean("paused"),d);
                    try(Remote rejoin=new Remote(server.port(),1-seat,seat==0?t1:t0)){
                        await(()->stable(d,rejoin),d,rejoin);checkAfter(d,rejoin,im,hard,true);
                    }
                }
                System.out.println("PASS native private knowledge seat="+seat+" "+mode);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    /** Actual authority fixture shared with two independent GL clients; not a
     * production mode entry or a mocked network frame. */
    public static final class PrivateKnowledgeGraphicalFixture {
        public static CoopGeneratedRun start(boolean hard){
            return hard?CoopGeneratedRun.startVisionDiagnostic(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)
                    :CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE);
        }
        public static int[] prepare(CoopGeneratedRun r,int learner){
            return com.shatteredpixel.shatteredpixeldungeon.actors.CoopGeneratedRunSmoke.PersonalMapMemorySmoke
                    .knowledgeGraphicalFixture(r,learner);
        }
        public static JsonValue verify(JsonValue f,int slot,int learner,boolean hard,int[] proof){
            boolean own=slot==learner,visible=own||!hard;
            check(f.getBoolean("privateVision")==hard,"exact diagnostic visibility policy");
            check(player(f,slot).getInt("cell")==proof[own?0:1]
                    &&player(f,1-slot).getInt("cell")==(!hard?proof[own?1:0]:-1),"actual own and filtered peer cells");
            check(f.getString("renderFov").charAt(proof[2])==(visible?'1':'0')
                    &&f.getString("personalFov").charAt(proof[2])==(own?'1':'0')
                    &&(f.get("terrain").getInt(proof[2])>=0)==visible,"actual owner map/personal sight/shared normal projection");
            boolean actor=false;
            for(JsonValue e:f.get("entities"))if(e.getInt("id")==proof[3])actor=true;
            check(actor==visible,"actual Rat actor filtered on the wire");
            JsonValue pot=null;
            for(JsonValue i:f.get("inventory"))if(i.getInt("image")==proof[4])pot=i;
            check(pot!=null&&pot.getInt("quantity")== (own?1:2)&&pot.getBoolean("drinkAllowed"),"exact physical drinkable vial");
            check(PrivateKnowledgeNetworkSmoke.typed(pot,"PotionOfHaste")==visible,
                    "native type knowledge independent of projection mode until learned");
            return pot;
        }
        public static void main(String[] args)throws Exception{
            int learner=Integer.parseInt(args[0]);boolean hard=Boolean.parseBoolean(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<int[]> proof=new AtomicReference<>();AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-gl-fixture-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=start(hard)){proof.set(prepare(r,learner));ready.countDown();server.serve(r);}
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            },"private-graphical-fixture-authority");
            authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"native GL fixture ready");
                if(failure.get()!=null)throw new AssertionError("native GL fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b),a,b);
                    JsonValue p0=verify(a.f(),0,learner,hard,proof.get()),p1=verify(b.f(),1,learner,hard,proof.get());
                    check(p0.getString("displayName").equals(p1.getString("displayName"))!=hard,
                            "actual two authenticated physical vial names");
                    Remote learnerRemote=learner==0?a:b,peer=learner==0?b:a;
                    JsonValue initial=learner==0?p1:p0;String before=initial.getString("displayName");
                    PrivateKnowledgeNetworkSmoke.act(a,b,1-learner,Kind.DRINK_POTION,initial.getInt("handle"),0);
                    JsonValue ownNow=PrivateKnowledgeNetworkSmoke.item(learnerRemote,proof.get()[4]),
                            peerNow=PrivateKnowledgeNetworkSmoke.item(peer,proof.get()[4]);
                    check(ownNow.getInt("quantity")==1&&peerNow.getInt("quantity")==1
                            &&PrivateKnowledgeNetworkSmoke.typed(ownNow,"PotionOfHaste")&&PrivateKnowledgeNetworkSmoke.typed(peerNow,"PotionOfHaste")
                            &&before.equals(peerNow.getString("displayName"))!=hard
                            &&peerNow.getString("displayName").equals(ownNow.getString("displayName")),
                            "actual native peer drink learns for itself, not shared physical consumption");
                    check(peer.f().getString("personalFov").charAt(proof.get()[2])=='0'
                            &&peer.f().getString("renderFov").charAt(proof.get()[2])==(hard?'0':'1'),
                            "actual learning leaves native separated FOV intact");
                    System.out.println("PASS exact GL fixture native TCP player/memory/Rat/knowledge learner="+learner+" hard="+hard
                            +" truth="+java.util.Arrays.toString(proof.get())+" width="+a.f().getInt("width"));
                }
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("native GL fixture authority failed",failure.get());}
        }
    }


    /** Physical native staff and selected actual wand, both authenticated seats.
     * Fresh JVM reads test whether discovery and exact custody stay separate. */
    public static final class PrivateStaffKnowledgeSmoke {
        static JsonValue staff(Remote r,int level){
            for(JsonValue i:r.f().get("inventory"))if("MagesStaff".equals(i.getString("knownType",""))
                    &&i.getInt("displayedLevel")==level)return i;
            throw new AssertionError("missing actual original staff tier "+level);
        }
        static JsonValue knownScroll(Remote r){
            for(JsonValue i:r.f().get("inventory"))if("ScrollOfIdentify".equals(i.getString("knownType","")))return i;
            throw new AssertionError("missing native identify scroll");
        }
        static int prepare(CoopGeneratedRun r,int owner){
            for(Mob m:r.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
            com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost frost=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost();
            frost.level(3);frost.levelKnown=frost.cursedKnown=frost.curChargeKnown=true;frost.cursed=false;
            check(frost.collect(r.party.heroes()[owner].belongings.backpack),"physical examined native candidate");
            for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero h:r.party.heroes()){
                com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify scroll=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify();
                scroll.quantity(2);check(scroll.collect(h.belongings.backpack),"physical identify scroll");
            }
            r.party.refreshVision();return frost.image();
        }
        static void actual(CoopGeneratedRun r,int owner,boolean hard,boolean afterIdentify){
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero recipient=r.party.heroes()[1-owner],
                    creator=r.party.heroes()[owner];
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff held=null;
            for(com.shatteredpixel.shatteredpixeldungeon.items.Item i:recipient.belongings)
                if(i instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff&&i.trueLevel()==3)
                    held=(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff)i;
            check(held!=null&&r.party.ownerOf(held)==recipient&&r.party.ownerOf(held.wand())==recipient
                    &&held.wand() instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost
                    &&held.levelKnown&&held.cursedKnown,"same real embedded item and physical examination reached exact recipient");
            final com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff physical=held;
            String ownerName=r.party.withKnowledgeView(creator,physical::name),peerName=r.party.withKnowledgeView(recipient,physical::name),
                    ownerInfo=r.party.withKnowledgeView(creator,physical::info),peerInfo=r.party.withKnowledgeView(recipient,physical::info);
            check(ownerName.equals(peerName)==(!hard||afterIdentify),"native wrapper name scoped to reader");
            String ownerStatus=r.party.withKnowledgeView(creator,physical::status),peerStatus=r.party.withKnowledgeView(recipient,physical::status);
            check(physical.wand().curChargeKnown&&physical.wand().maxCharges==6&&ownerStatus!=null&&ownerStatus.endsWith("/6")
                    &&(hard&&!afterIdentify?peerStatus==null:peerStatus!=null&&peerStatus.endsWith("/6")),
                    "physical staff charge examination stays intact, unknown native status hides actual capacity");
            if(hard){
                check(r.party.knowsType(creator,physical.wand().getClass())
                        &&r.party.knowsType(recipient,physical.wand().getClass())==afterIdentify,"actual private owner discovery");
                String nativeName=com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(physical.wand(),"name");
                check(ownerInfo.contains(nativeName)&&(peerInfo.contains(nativeName)==afterIdentify),
                        "native info never leaks unlearned embedded species or native stats");
            }
        }
        static void verifyReceipt(Remote peer,boolean hard,String learned){
            JsonValue target=staff(peer,3);
            check(target.getBoolean("levelKnown")&&target.getBoolean("curseKnown")
                    &&target.getBoolean("zapAllowed")!=hard&&target.getBoolean("identifyTargetAllowed")==hard
                    &&target.getString("displayName").equals(learned)!=hard,
                    "physical +3 staff retains real examination but private embedded identity only after genuine identification");
            if(hard)check(target.get("zapAim").isNull(),"no unknown embedded aim/class-specific oracle");
            check(target.getBoolean("wandChargesKnown")!=hard&&target.getInt("wandMaxCharges")== (hard?-1:6)
                    &&(hard?target.getInt("wandCharges")==-1:target.getInt("wandCharges")>=0),"embedded private capacity stays hidden before own discovery");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];boolean hard=!"normal".equals(mode),read="read".equals(mode);
            java.nio.file.Path path=Paths.get(args[2]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<String> name=new AtomicReference<>();AtomicReference<Integer> image=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-staff-"),"0.3.2fix1",1006);
                try(CoopRoomStore store=new CoopRoomStore(path)){
                    CoopGeneratedRun run;
                    if(read){
                        com.watabou.utils.Bundle saved=store.read();name.set(saved.getString("staff_name_fixture"));
                        run=CoopGeneratedRun.restoreVisionDiagnostic(saved);actual(run,seat,true,false);
                    }else{
                        run=hard?CoopGeneratedRun.startVisionDiagnostic(123456789L,HeroClass.MAGE,HeroClass.MAGE):
                                CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE);
                        image.set(prepare(run,seat));
                    }
                    try(CoopGeneratedRun r=run){
                        ready.countDown();server.serve(r);actual(r,seat,hard,read);
                        if("write".equals(mode)){
                            com.watabou.utils.Bundle saved=r.checkpoint();saved.put("staff_name_fixture",name.get());store.write(saved);
                        }
                    }
                }
            }catch(Throwable t){failure.set(t);ready.countDown();server.close();}},"private-staff-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"native staff fixture ready");
                if(failure.get()!=null)throw new AssertionError("native staff fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote owner=seat==0?a:b,peer=seat==0?b:a;
                    await(()->stable(a,b),a,b);
                    if(!read){
                        JsonValue original=staff(owner,0),wand=PrivateKnowledgeNetworkSmoke.item(owner,image.get());
                        check(original.getBoolean("zapAllowed")&&wand.getBoolean("levelKnown")&&wand.getBoolean("curseKnown"),
                                "actual native starter staff known for its owner, candidate physically examined");
                        if(hard)check(wand.get("knownType").isNull()&&!wand.getBoolean("zapAllowed"),
                                "unknown canonical physical candidate remains unknown");
                        int quote=-1;JsonValue offers=original.get("staffImbueOffers");
                        for(int i=0;i<offers.size;i+=3)if(offers.getInt(i)==wand.getInt("handle")){
                            quote=offers.getInt(i+1);check(offers.getInt(i+2)==(hard?Integer.MIN_VALUE:3),"native candidate quote scope");
                        }
                        check(quote>0,"actual physical private imbue quote");
                        PrivateKnowledgeNetworkSmoke.act(a,b,seat,Kind.STAFF_IMBUE,original.getInt("handle"),quote);
                        JsonValue imbued=staff(owner,3);name.set(imbued.getString("displayName"));
                        check(imbued.getBoolean("zapAllowed")&&"ENEMY".equals(imbued.getString("zapAim")),
                                "genuine completed native imbue learns for performing owner and grants native aim");
                        PrivateKnowledgeNetworkSmoke.act(a,b,seat,Kind.UNEQUIP_ITEM,imbued.getInt("handle"),0);
                        PrivateKnowledgeNetworkSmoke.transfer(a,b,seat,imbued.getInt("image"),1);
                        verifyReceipt(peer,hard,name.get());
                    }else{
                        verifyReceipt(peer,true,name.get());
                        JsonValue target=staff(peer,3),scroll=knownScroll(peer);int count=scroll.getInt("quantity");
                        PrivateKnowledgeNetworkSmoke.act(a,b,1-seat,Kind.READ_TARGET_SCROLL,scroll.getInt("handle"),target.getInt("handle"));
                        JsonValue identified=staff(peer,3);
                        check(identified.getString("displayName").equals(name.get())&&identified.getBoolean("zapAllowed")
                                &&"ENEMY".equals(identified.getString("zapAim"))&&!identified.getBoolean("identifyTargetAllowed")
                                &&knownScroll(peer).getInt("quantity")==count-1
                                &&identified.getBoolean("wandChargesKnown")&&identified.getInt("wandMaxCharges")==6,
                                "actual receiver scroll consumes once and learns embedded class after fresh JVM");
                        peer.close();await(()->owner.f().getBoolean("paused"),owner);
                        try(Remote back=new Remote(server.port(),1-seat,seat==0?t1:t0)){
                            await(()->back.f()!=null&&!back.f().getBoolean("paused"),owner,back);
                            check(staff(back,3).getString("displayName").equals(name.get())&&staff(back,3).getBoolean("zapAllowed"),
                                    "actual recipient reconnect retains newly learned type and exact staff");
                        }
                    }
                    System.out.println("PASS actual private embedded native staff "+mode+" owner="+seat);
                }
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("native staff authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    /** Actual native scroll on a generated map, with empty/invisible/visible adjacent variants.
     * The two real sockets must see the same hard-mode action family for an empty
     * cell and a hidden spirit; direct visible cleansing must still use the native reward. */
    public static final class PrivateSpiritDisclosureSmoke {
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            boolean hard=mode.startsWith("hard-");
            boolean empty=mode.equals("hard-empty"), invis=mode.endsWith("-invisible");
            boolean direct=(!empty&&!invis)||!hard;
            check(seat==0||seat==1,"seat");
            check(mode.equals("hard-empty")||mode.equals("hard-invisible")||mode.equals("hard-visible")||mode.equals("normal-invisible"),"fixture mode");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> proof=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-spirit-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=hard?CoopGeneratedRun.startVisionDiagnostic(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)
                            :CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                        com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero h=run.party.heroes()[seat];
                        run.party.refreshVision();
                        int target=-1;
                        for(int delta:com.watabou.utils.PathFinder.NEIGHBOURS8){
                            int p=h.pos+delta;
                            if(run.floor.insideMap(p)&&run.floor.adjacent(h.pos,p)&&run.floor.passable[p]&&!run.floor.pit[p]
                                    &&run.floor.traps.get(p)==null&&run.floor.plants.get(p)==null&&run.floor.heaps.get(p)==null
                                    &&run.floor.getTransition(p)==null&&h.fieldOfView[p]
                                    &&com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(p)==null){target=p;break;}
                        }
                        check(target>=0,"safe actual adjacent floor cell");
                        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TormentedSpirit spirit=null;
                        if(!empty){
                            spirit=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TormentedSpirit();
                            spirit.pos=target;spirit.HT=spirit.HP=20;spirit.state=spirit.PASSIVE;
                            run.floor.mobs.add(spirit);com.shatteredpixel.shatteredpixeldungeon.actors.Actor.addDelayed(spirit,180f);
                            if(invis)com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(spirit,
                                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility.class,100f);
                            check((spirit.invisible>0)==invis,"actual native invisibility state");
                        }
                        com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse scroll=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse();
                        scroll.quantity(2);if(hard)run.party.learnType(h,scroll.getClass());else scroll.identify(false);
                        check(scroll.collect(h.belongings.backpack),"physical known curse scroll");
                        scroll=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse.class);
                        com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste gear=new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste();
                        gear.cursed=true;gear.cursedKnown=true;
                        check(gear.collect(h.belongings.backpack),"physical cursed target");
                        run.party.refreshVision();
                        check(spirit==null||spirit.canCleanseForCoop(h)==direct,"same selector and native execution visibility guard");
                        int q=scroll.quantity();proof.set(new int[]{scroll.image(),gear.image(),target,spirit==null?-1:spirit.id(),q});
                        ready.countDown();server.serve(run);
                        com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse left=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse.class);
                        check(left!=null&&left.quantity()==q-1,"one actual scroll consumed");
                        if(direct)check(spirit!=null&&com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(target)!=spirit
                                &&run.floor.heaps.get(target)!=null&&gear.cursed,"actual native spirit reward, no unrelated curse effect");
                        else check(!gear.cursed&&(empty||com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(target)==spirit)
                                &&run.floor.heaps.get(target)==null,"ordinary target effect, no hidden spirit touched or reward");
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"private-spirit-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"native spirit fixture ready");
                if(failure.get()!=null)throw new AssertionError("native spirit fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote d=seat==0?a:b,peer=seat==0?b:a;int[] im=proof.get();due(a,b,seat);
                    JsonValue s=PrivateKnowledgeNetworkSmoke.item(d,im[0]),gear=PrivateKnowledgeNetworkSmoke.item(d,im[1]);
                    check(PrivateKnowledgeNetworkSmoke.typed(s,"ScrollOfRemoveCurse")
                            &&s.getBoolean("directScrollAllowed")==direct
                            &&s.getBoolean("targetScrollAllowed")!=direct,
                            "known scroll action family only reveals actually disclosed spirit in hard");
                    if(hard&&!direct){
                        for(JsonValue entity:d.f().get("entities"))check(entity.getInt("id")!=im[3],"no hidden native actor disclosure");
                        float time=d.f().getFloat("time");long bad=d.client.submit(Kind.READ_SCROLL,s.getInt("handle"),0);
                        await(()->d.rejected(bad)||d.ack(bad,false),a,b);
                        check(d.f().getFloat("time")==time&&peer.f().getFloat("time")==time
                                &&PrivateKnowledgeNetworkSmoke.item(d,im[0]).getInt("quantity")==im[4],
                                "forged direct action rejected without time or scroll loss");
                        PrivateKnowledgeNetworkSmoke.act(a,b,seat,Kind.READ_TARGET_SCROLL,s.getInt("handle"),gear.getInt("handle"));
                    }else PrivateKnowledgeNetworkSmoke.act(a,b,seat,Kind.READ_SCROLL,s.getInt("handle"),0);
                    check(PrivateKnowledgeNetworkSmoke.item(d,im[0]).getInt("quantity")==im[4]-1,"native actual accepted read");
                    System.out.println("PASS native private spirit "+mode+" seat="+seat);
                }
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("native spirit authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }


    /** Two different original capacities, identical unknown projection.
     * Both heroes are Warriors, so neither has the Mage's native starter type.
     * Every examination/transfer after fixture creation uses a real TCP input. */
    public static final class PrivateWandCapacitySmoke {
        private static final String[] TYPES={"WandOfMagicMissile","WandOfFrost"};
        private static final int[] CAPS={3,2};
        private static int[] prepare(CoopGeneratedRun r,int seat){
            for(Mob m:r.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero giver=r.party.heroes()[seat];
            com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand[] wands={
                    new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost()};
            int[] images=new int[2];
            for(int i=0;i<wands.length;i++){
                com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand w=wands[i];
                w.level(0);w.cursed=false;
                check(w.maxCharges==CAPS[i]&&w.collect(giver.belongings.backpack),"actual native distinct unexamined wand");
                check(!w.isIdentified(),"physical fixture never grants examination");
                images[i]=w.image();
            }
            for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero h:r.party.heroes()){
                com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify scroll=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify();
                scroll.quantity(3);check(scroll.collect(h.belongings.backpack),"actual paid identify material");
            }
            r.party.refreshVision();return images;
        }
        private static void actual(CoopGeneratedRun r,int seat,boolean hard,boolean learned){
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero giver=r.party.heroes()[seat],receiver=r.party.heroes()[1-seat];
            for(int i=0;i<TYPES.length;i++){
                com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand w=null;
                for(com.shatteredpixel.shatteredpixeldungeon.items.Item item:receiver.belongings)
                    if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand&&TYPES[i].equals(item.getClass().getSimpleName()))
                        w=(com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand)item;
                check(w!=null&&r.party.ownerOf(w)==receiver&&w.trueLevel()==0&&w.maxCharges==CAPS[i]
                        &&w.levelKnown&&w.cursedKnown&&w.curChargeKnown&&!w.cursed,
                        "actual physical transferred capacity and examination unchanged");
                final com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand own=w;
                String before=r.party.withKnowledgeView(giver,own::status),after=r.party.withKnowledgeView(receiver,own::status);
                check(before!=null&&before.endsWith("/"+CAPS[i])
                        &&(hard&&!learned?after==null:after!=null&&after.endsWith("/"+CAPS[i])),
                        "native status hides only unlearned recipient capacity");
                if(hard)check(r.party.knowsType(giver,w.getClass())&&r.party.knowsType(receiver,w.getClass())==learned,
                        "independent actual type memories, not a fabricated charge mask");
            }
        }
        private static void view(Remote d,int[] images,boolean learned){
            for(int i=0;i<TYPES.length;i++){
                JsonValue item=PrivateKnowledgeNetworkSmoke.examined(d,images[i]);
                check(item.getInt("displayedLevel")==0&&item.getBoolean("curseKnown")&&!item.getBoolean("cursed"),
                        "wire actual physical known level/curse retained");
                check(PrivateKnowledgeNetworkSmoke.typed(item,TYPES[i])==learned
                        &&item.getBoolean("zapAllowed")==learned&&item.getBoolean("wandChargesKnown")==learned,
                        "native private learned/unknown charge and aim capability");
                if(learned)check("ENEMY".equals(item.getString("zapAim"))&&item.getInt("wandMaxCharges")==CAPS[i]
                        &&item.getInt("wandCharges")>=0&&item.getInt("wandCharges")<=CAPS[i],"exact original learned 3/2 capacities");
                else check(item.get("knownType").isNull()&&item.get("zapAim").isNull()&&item.getInt("wandMaxCharges")==-1
                        &&item.getInt("wandCharges")==-1,"identical unknown projection cannot distinguish native capacity");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];boolean hard=!"normal".equals(mode),read="read".equals(mode);
            java.nio.file.Path path=Paths.get(args[2]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> proof=new AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-wand-capacity-"),"0.3.2fix1",1006);
                try(CoopRoomStore store=new CoopRoomStore(path)){
                    CoopGeneratedRun run;
                    if(read){
                        com.watabou.utils.Bundle saved=store.read();proof.set(saved.getIntArray("wand_capacity_fixture"));
                        run=CoopGeneratedRun.restoreVisionDiagnostic(saved);actual(run,seat,true,false);
                    }else{
                        run=hard?CoopGeneratedRun.startVisionDiagnostic(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR):
                                CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR);
                        proof.set(prepare(run,seat));
                    }
                    try(CoopGeneratedRun r=run){
                        ready.countDown();server.serve(r);actual(r,seat,hard,read);
                        if("write".equals(mode)){com.watabou.utils.Bundle save=r.checkpoint();save.put("wand_capacity_fixture",proof.get());store.write(save);}
                    }
                }
            }catch(Throwable t){failure.set(t);ready.countDown();server.close();}},"private-capacity-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"native capacity fixture ready");
                if(failure.get()!=null)throw new AssertionError("native capacity setup failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote giver=seat==0?a:b,receiver=seat==0?b:a;int[] images=proof.get();
                    await(()->stable(a,b),a,b);
                    if(read){
                        view(receiver,images,false);
                        for(int image:images){
                            JsonValue scroll=PrivateStaffKnowledgeSmoke.knownScroll(receiver),target=PrivateKnowledgeNetworkSmoke.examined(receiver,image);
                            int count=scroll.getInt("quantity");
                            PrivateKnowledgeNetworkSmoke.act(a,b,1-seat,Kind.READ_TARGET_SCROLL,scroll.getInt("handle"),target.getInt("handle"));
                            check(PrivateStaffKnowledgeSmoke.knownScroll(receiver).getInt("quantity")==count-1,"real own scroll consumed once");
                        }
                        view(receiver,images,true);
                        receiver.close();await(()->giver.f().getBoolean("paused"),giver);
                        try(Remote back=new Remote(server.port(),1-seat,seat==0?t1:t0)){
                            await(()->stable(giver,back),giver,back);view(back,images,true);
                        }
                    }else{
                        for(int image:images){
                            JsonValue scroll=PrivateStaffKnowledgeSmoke.knownScroll(giver),target=PrivateKnowledgeNetworkSmoke.item(giver,image);
                            int count=scroll.getInt("quantity");
                            PrivateKnowledgeNetworkSmoke.act(a,b,seat,Kind.READ_TARGET_SCROLL,scroll.getInt("handle"),target.getInt("handle"));
                            check(PrivateStaffKnowledgeSmoke.knownScroll(giver).getInt("quantity")==count-1,"giver genuine examination paid");
                        }
                        view(giver,images,true);
                        for(int image:images)PrivateKnowledgeNetworkSmoke.transfer(a,b,seat,image,1);
                        view(receiver,images,!hard);
                        receiver.close();await(()->giver.f().getBoolean("paused"),giver);
                        try(Remote back=new Remote(server.port(),1-seat,seat==0?t1:t0)){
                            await(()->stable(giver,back),giver,back);view(back,images,!hard);
                        }
                    }
                }
                System.out.println("PASS native private wand capacity both original types, physical transfer, paid learning and reconnect owner="+seat+" "+mode);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("capacity native authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }
    /** Actual local subprocess CLI and policy diagnostics. */
    public static final class HostVisionPolicySmoke {
        static final long SEED=123456789L;
        static final Pattern READY=Pattern.compile("native authority listening on [^:]+:(\\d+) ");
        static Process launch(Path room,Path log,String t0,String t1,long seed,String mode)throws Exception{
            ArrayList<String> cmd=new ArrayList<>(Arrays.asList(
                    Paths.get(System.getProperty("java.home"),"bin","java").toString(),"-Xmx512m","-cp",System.getProperty("java.class.path"),
                    CoopNativeServer.class.getName(),"core/src/main/assets",room.toString(),"0",Long.toString(seed),"WARRIOR","MAGE"));
            if(mode!=null)cmd.add(mode);
            ProcessBuilder p=new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(log.toFile());
            p.environment().put("TPD_NATIVE_SLOT0_TOKEN",t0);p.environment().put("TPD_NATIVE_SLOT1_TOKEN",t1);
            p.environment().put("TPD_NATIVE_BIND","127.0.0.1");
            p.environment().remove("TPD_NATIVE_TLS_KEYSTORE");p.environment().remove("TPD_NATIVE_TLS_PASSWORD");
            return p.start();
        }
        static int port(Process p,Path log)throws Exception{
            long deadline=System.nanoTime()+30_000_000_000L;
            while(System.nanoTime()<deadline){
                String s=Files.exists(log)?new String(Files.readAllBytes(log),java.nio.charset.StandardCharsets.UTF_8):"";
                Matcher m=READY.matcher(s);if(m.find())return Integer.parseInt(m.group(1));
                check(p.isAlive(),"authority unexpectedly stopped: "+s);
                Thread.sleep(20);
            }
            throw new AssertionError("authority not listening");
        }
        static float accepted(Path room,Path log,String t0,String t1,String mode,boolean resumed)throws Exception{
            Process p=launch(room,log,t0,t1,SEED,mode);
            try{
                int port=port(p,log);
                check(new String(Files.readAllBytes(log),java.nio.charset.StandardCharsets.UTF_8).contains(resumed?"Resumed native authority":"Created native authority"),"actual expected resume/create");
                try(Remote a=new Remote(port,0,t0);Remote b=new Remote(port,1,t1)){
                    await(()->stable(a,b),a,b);
                    float time=a.f().getFloat("time");
                    int slot=a.f().getInt("dueSlot");Remote act=slot==0?a:b;
                    int id=player(act.f(),slot).getInt("id");long rev=act.f().getLong("revision");
                    long seq=act.client.submit(Kind.WAIT,-1,0);check(seq>=0,"actual authenticated wait");
                    await(()->act.event(id,"WAIT",rev)!=null,a,b);
                    await(()->stable(a,b),a,b);
                    return time;
                }
            }finally{
                p.destroy();if(!p.waitFor(15,TimeUnit.SECONDS)){p.destroyForcibly();check(p.waitFor(10,TimeUnit.SECONDS),"subprocess terminated");}
            }
        }
        static void denied(Path room,Path log,String t0,String t1,long seed,String policy,String expected)throws Exception{
            Process p=launch(room,log,t0,t1,seed,policy);
            try{
                check(p.waitFor(30,TimeUnit.SECONDS),"rejected authority exits");
                String output=new String(Files.readAllBytes(log),java.nio.charset.StandardCharsets.UTF_8);
                check(p.exitValue()!=0&&output.contains(expected)&&!READY.matcher(output).find(),"rejected before listener: "+output);
            }finally{if(p.isAlive()){p.destroyForcibly();p.waitFor(10,TimeUnit.SECONDS);}}
        }
        public static void main(String[] args)throws Exception{
            Path base=Files.createTempDirectory("tpd-host-policy-test-");
            Path normal=base.resolve("normal"),hard=base.resolve("private"),invalid=base.resolve("invalid"),deniedHard=base.resolve("hard-new");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            float first=accepted(normal,base.resolve("default.log"),t0,t1,null,false);
            float second=accepted(normal,base.resolve("normal.log"),t0,t1,"normal",true);
            check(second>=first,"restored native clock does not rewind");
            Path save=normal.resolve("coop-room-v1.dat");byte[] exact=Files.readAllBytes(save);
            denied(normal,base.resolve("seed.log"),t0,t1,SEED+1,"normal","Room seed/class/vision arguments");
            check(Arrays.equals(exact,Files.readAllBytes(save)),"wrong seed does not rewrite checkpoint");
            denied(invalid,base.resolve("invalid.log"),t0,t1,SEED,"other","Unknown room vision policy");
            denied(deniedHard,base.resolve("hard-new.log"),t0,t1,SEED,"hard","not admitted yet");
            check(!Files.exists(invalid)&&!Files.exists(deniedHard),"invalid or unreleased mode creates no room");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),base.resolve("fixture"),"0.3.2fix1",1006);
            try(CoopGeneratedRun run=CoopGeneratedRun.startVisionDiagnostic(SEED,HeroClass.WARRIOR,HeroClass.MAGE);
                CoopRoomStore store=new CoopRoomStore(hard)){
                store.write(run.checkpoint());
            }
            Path privateSave=hard.resolve("coop-room-v1.dat");byte[] privateExact=Files.readAllBytes(privateSave);
            denied(hard,base.resolve("private-default.log"),t0,t1,SEED,null,"Private vision not admitted");
            denied(hard,base.resolve("private-normal.log"),t0,t1,SEED,"normal","Private vision not admitted");
            check(Arrays.equals(privateExact,Files.readAllBytes(privateSave)),"both normal CLI variants preserve unreleased hard checkpoint");
            System.out.println("PASS seven actual separate host JVM policy, listener, authentication, action and persistence scenarios");
        }
    }
    
    /** Original generated return encounter. The NPC rejects normal Buffs;
     * a controlled visibility-field fixture exercises the defensive gate. */
    public static final class PrivateReturnNpcDisclosureSmoke {
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            boolean hard=mode.startsWith("hard-"),hidden=mode.endsWith("-invisible"),allowed=!hidden;
            check(seat==0||seat==1,"seat");
            check(mode.equals("hard-invisible")||mode.equals("hard-visible")||mode.equals("normal-invisible")||mode.equals("normal-visible"),"fixture mode");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            int[] id={-1};
            java.util.concurrent.atomic.AtomicBoolean exercised=new java.util.concurrent.atomic.AtomicBoolean();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-return-npc-"),"0.3.2fix1",1006);
                    long seed=com.shatteredpixel.shatteredpixeldungeon.actors.CoopDwarfKingRecoverySmoke.seed();
                    // Execute the original shared-mode route fixture and
                    // set only an isolated checkpoint's diagnostic policy.
                    com.watabou.utils.Bundle fixture;
                    try(CoopGeneratedRun route=CoopGeneratedRun.start(seed,HeroClass.WARRIOR,HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopDwarfKingRecoverySmoke.privateReturnD24(route);
                        id[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.GreatShoperConsentSmoke.prepare(route,seat);
                        fixture=route.checkpoint();
                    }
                    if(hard){
                        com.watabou.utils.Bundle state=fixture.getBundle("party");
                        com.watabou.utils.Bundle seen=new com.watabou.utils.Bundle();
                        seen.put("seat0",new String[0]);seen.put("seat1",new String[0]);
                        state.put("private_vision",true);state.put("personal_type_knowledge",seen);
                        fixture.put("party",state);
                    }
                    try(CoopGeneratedRun run=hard?CoopGeneratedRun.restoreVisionDiagnostic(fixture):CoopGeneratedRun.restore(fixture)){
                        // Restore intentionally starts disconnected. Prepare both
                        // seats as in the established native restore fixture.
                        run.party.inputs().setConnected(0,true);run.party.inputs().setConnected(1,true);
                        run.party.refreshVision();
                        check(run.party.privateVision()==hard&&run.party.eligibleReturnBoss(0)==id[0]
                                &&run.party.eligibleReturnBoss(1)==id[0],"native restored visible return merchant under selected policy: "
                                +"hard="+run.party.privateVision()+" paused="+run.party.inputs().paused()
                                +" eligible="+run.party.eligibleReturnBoss(0)+","+run.party.eligibleReturnBoss(1)+" expected="+id[0]);
                        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ShopBoss npc=
                                (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ShopBoss)
                                        com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findById(id[0]);
                        check(npc!=null&&npc.invisible==0,"real generated post-victory merchant");
                        if(hidden)npc.invisible=1; // controlled diagnostic only; normal NPC refuses Buffs
                        run.party.refreshVision();
                        check((npc.invisible>0)==hidden&&run.party.canVoteReturnBoss(0,id[0])==allowed
                                &&run.party.canVoteReturnBoss(1,id[0])==allowed
                                &&run.party.eligibleReturnBoss(0)==(allowed?id[0]:-1)
                                &&run.party.eligibleReturnBoss(1)==(allowed?id[0]:-1),"same private capability and native vote gate");
                        ready.countDown();server.serve(run);
                        if(!exercised.get())return;
                        if(!allowed)check(!run.floor.locked&&run.party.inputs().returnBossVote(0)==-1
                                &&run.party.inputs().returnBossVote(1)==-1
                                &&com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findById(id[0])==npc,"native NPC and arena unchanged");
                        else{
                            boolean found=false;
                            for(Mob m:run.floor.mobs)if(m.getClass().getSimpleName().equals("GreatShoper"))found=true;
                            check(found&&run.floor.locked
                                    &&com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findById(id[0])==null,
                                    "actual native retirement and reseal");
                        }
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"private-return-npc-authority");authority.start();
            try{
                check(ready.await(120,java.util.concurrent.TimeUnit.SECONDS),"native D20 return fixture ready");
                if(failure.get()!=null)throw new AssertionError("native D20 return fixture failed",failure.get());
                try(Remote one=new Remote(server.port(),seat,seat==0?t0:t1);Remote other=new Remote(server.port(),1-seat,seat==0?t1:t0)){
                    await(()->stable(one,other),one,other);
                    check(one.f().getInt("returnBossId")== (allowed?id[0]:-1)
                            &&other.f().getInt("returnBossId")== (allowed?id[0]:-1),"both actual frame capabilities agree");
                    if(!allowed){
                        for(Remote r:new Remote[]{one,other})for(JsonValue e:r.f().get("entities"))
                            check(e.getInt("id")!=id[0],"no hidden NPC actor projection");
                        float time=one.f().getFloat("time");
                        for(Remote r:new Remote[]{one,other}){
                            long bad=r.client.submit(Kind.START_RETURN_BOSS,id[0],0);
                            check(bad>=0,"authenticated hidden merchant challenge sent");
                            await(()->r.rejected(bad)||r.ack(bad,false),one,other);
                            check(!GreatShoperConsentNetworkSmoke.vote(one,0)&&!GreatShoperConsentNetworkSmoke.vote(other,1)
                                    &&!GreatShoperConsentNetworkSmoke.has(one,"GreatShoper")&&!GreatShoperConsentNetworkSmoke.has(other,"GreatShoper")
                                    &&one.f().getInt("returnBossId")==-1&&other.f().getInt("returnBossId")==-1
                                    &&one.f().getFloat("time")==time&&other.f().getFloat("time")==time,"hidden action rejected without vote, spawn or time");
                        }
                    }else{
                        long first=one.client.submit(Kind.START_RETURN_BOSS,id[0],0);
                        check(first>=0,"first actual authenticated consent");
                        await(()->one.ack(first,true)&&GreatShoperConsentNetworkSmoke.vote(one,seat)
                                &&GreatShoperConsentNetworkSmoke.vote(other,seat),one,other);
                        check(!GreatShoperConsentNetworkSmoke.vote(one,1-seat)&&!GreatShoperConsentNetworkSmoke.vote(other,1-seat)
                                &&!GreatShoperConsentNetworkSmoke.has(one,"GreatShoper")&&!GreatShoperConsentNetworkSmoke.has(other,"GreatShoper"),"one vote never summons native boss");
                        long second=other.client.submit(Kind.START_RETURN_BOSS,id[0],0);
                        check(second>=0,"second actual authenticated consent");
                        await(()->other.ack(second,true)&&GreatShoperConsentNetworkSmoke.has(one,"GreatShoper")
                                &&GreatShoperConsentNetworkSmoke.has(other,"GreatShoper"),one,other);
                        check(one.f().getInt("returnBossId")==-1&&other.f().getInt("returnBossId")==-1
                                &&!GreatShoperConsentNetworkSmoke.vote(one,seat)&&!GreatShoperConsentNetworkSmoke.vote(other,1-seat)
                                &&GreatShoperConsentNetworkSmoke.curse(one,seat)&&GreatShoperConsentNetworkSmoke.curse(other,1-seat),
                                "both sockets see committed native encounter and own curse");
                    }
                    exercised.set(true);
                    System.out.println("PASS native private return merchant "+mode+" seat="+seat);
                }
            }finally{server.close();authority.join(15000);
                if(failure.get()!=null)throw new AssertionError("native return authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

}
