package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopFloorDriver;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel;
import com.watabou.utils.Bundle;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;

/** Local diagnostic only: original generated ordinary tower stairs, never a production entry. */
public final class CoopOrdinaryTowerMigrationSmoke {
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);}
    private static long next(CoopGeneratedRun run,int seat){return run.party.inputs().lastSequence(seat)+1;}

    private static void assertCurrent(CoopGeneratedRun run,int depth,int branch) {
        Hero[] heroes=run.party.heroes();
        check(run.floor==Dungeon.level && Dungeon.depth==depth && Dungeon.branch==branch
                        && Actor.findById(heroes[0].id())==heroes[0] && Actor.findById(heroes[1].id())==heroes[1]
                        && heroes[0]!=heroes[1] && heroes[0].pos!=heroes[1].pos
                        && Actor.findChar(heroes[0].pos)==heroes[0] && Actor.findChar(heroes[1].pos)==heroes[1]
                        && run.floor.adjacent(heroes[0].pos,heroes[1].pos),
                "both original heroes registered and occupy separate adjacent cells on requested branch");
        for(Mob mob:run.floor.mobs) check(Actor.findById(mob.id())==mob,"actual generated actor registered");
    }

    private static void approach(CoopGeneratedRun run,int lead,LevelTransition stair) {
        // Controlled placement on the real original generated stair geometry.
        // No mob is removed, made friendly, stunned or skipped in the scheduler.
        Hero front=run.party.heroes()[lead], peer=run.party.heroes()[1-lead];
        int cell=stair.cell(), width=run.floor.width(), at=-1;
        check(run.floor.passable[cell] && !run.floor.pit[cell] && run.floor.traps.get(cell)==null,
                "original stair is physically passable and safe");
        Char occupied=Actor.findChar(cell);
        check(occupied==null||occupied==front||occupied==peer,"stair not occupied by hostile");
        for(int dy=-1;dy<=1&&at<0;dy++)for(int dx=-1;dx<=1&&at<0;dx++){
            if(dx==0&&dy==0)continue;
            int candidate=cell+dy*width+dx;
            if(!run.floor.insideMap(candidate)||!run.floor.adjacent(candidate,cell)
                    ||!run.floor.passable[candidate]||run.floor.pit[candidate]
                    ||run.floor.traps.get(candidate)!=null||run.floor.getTransition(candidate)!=null)continue;
            Char ch=Actor.findChar(candidate);
            if(ch==null||ch==front||ch==peer)at=candidate;
        }
        check(at>=0,"real stair has separate adjacent peer position");
        front.pos=cell;peer.pos=at;
        run.floor.occupyCell(front);run.floor.occupyCell(peer);
        run.party.refreshVision();
        check(!run.party.hasThreat()&&run.party.inputs().mode()==CoopActorInputs.Mode.EXPLORATION,
                "chosen generated stair is actually clear of active threat");
    }

    private static void vote(CoopGeneratedRun run,int seat,LevelTransition stair) {
        check(run.party.inputs().submit(seat,next(run,seat),run.party.inputs().epoch(),
                CoopActorInputs.Kind.TRANSITION,stair.cell()),"authenticated independent stair vote");
    }

    private static void blockedSurface(CoopGeneratedRun run,int lead) {
        LevelTransition up=run.floor.getTransition(LevelTransition.Type.REGULAR_ENTRANCE);
        check(up.destBranch==0&&up.destDepth==0&&!Dungeon.towerTransitionAllowed(1,TowerLevel.BRANCH,0,0),
                "original T1 surface return prohibited");
        approach(run,lead,up);vote(run,lead,up);vote(run,1-lead,up);
        check(run.party.votedTransition()==null,"two votes cannot bypass original surface gate");
        run.party.inputs().invalidateWorldInput();
    }

    private static void transfer(CoopGeneratedRun run,int lead,LevelTransition.Type type,int target) {
        LevelTransition stair=run.floor.getTransition(type);
        check(stair!=null&&stair.destDepth==target&&stair.destBranch==TowerLevel.BRANCH,
                "actual original reciprocal tower stair");
        approach(run,lead,stair);
        long generation=run.party.floorGeneration(), epoch=run.party.inputs().epoch();
        int firstId=run.party.heroes()[0].id(), secondId=run.party.heroes()[1].id();
        CoopFloorDriver departing=run.driver;
        vote(run,lead,stair);
        check(run.party.votedTransition()==null,"one independent vote is insufficient");
        vote(run,1-lead,stair);
        check(run.party.votedTransition()==stair,"two matching votes approve exactly one original stair");
        CoopFloorDriver.Result result=null;
        for(int i=0;i<500;i++){
            result=departing.advanceOne();
            if(result==CoopFloorDriver.Result.TRANSITIONED)break;
            check(result==CoopFloorDriver.Result.ADVANCED,"native scheduler advances to decision boundary: "+result);
        }
        check(result==CoopFloorDriver.Result.TRANSITIONED && run.driver!=departing
                        && departing.due()==null && run.party.floorGeneration()==generation+1
                        && run.party.inputs().epoch()!=epoch && run.party.heroes()[0].id()==firstId
                        && run.party.heroes()[1].id()==secondId,
                "real native transition retired old driver and preserved both player identities");
        check(!run.party.inputs().submit(lead,next(run,lead),epoch,CoopActorInputs.Kind.TRANSITION,stair.cell()),
                "previous floor epoch cannot mutate destination");
        assertCurrent(run,target,TowerLevel.BRANCH);
    }

    private static void assertAddresses(Bundle root,boolean tower,boolean both) {
        Bundle levels=root.getBundle("levels");
        check(root.getInt("format")== (tower?2:1),"versioned room format");
        check(levels.contains(tower?"-1":"1"),"branch-addressed original floor");
        if(both)check(levels.contains("-2")&&!levels.contains("2")&&!levels.contains("1"),"retained ordinary tower keys do not alias mainline");
    }

    private static void marker(Level floor) {
        LevelTransition t=floor.getTransition(LevelTransition.Type.REGULAR_EXIT);
        check(t!=null,"original level exit");
        floor.mapped[t.cell()]=true;
    }

    private static void verifyMarker(Level floor) {
        check(floor.mapped[floor.getTransition(LevelTransition.Type.REGULAR_EXIT).cell()],
                "same retained original floor mapping state");
    }

    private static boolean frame(CoopNativeNetworkSmoke.Remote r,int depth,long generation){
        JsonValue f=r.f();
        return f!=null&&f.getInt("branch")==TowerLevel.BRANCH&&f.getInt("depth")==depth
                &&f.getLong("floorGeneration")==generation;
    }

    private static void rawOldVote(CoopNativeNetworkSmoke.Remote r, CoopNativeNetworkSmoke.Remote peer,
                                   String stream,long epoch,int cell,long sequence)throws Exception{
        // Send stale wire bytes on the real authenticated connection. The
        // ordinary client correctly stamps current stream+epoch, so a test-only
        // access to its transport is needed to exercise server replay denial.
        java.lang.reflect.Field field=CoopNativeClient.class.getDeclaredField("wire");
        field.setAccessible(true);CoopWireClient wire=(CoopWireClient)field.get(r.client);
        check(wire.send(CoopNativeProtocol.encode(CoopNativeProtocol.object("type","input",
                        "stream",stream,"epoch",epoch,"sequence",sequence,"kind",CoopActorInputs.Kind.TRANSITION.name(),
                        "cell",cell,"quantity",0))),"actual stale TCP request sent");
        CoopNativeNetworkSmoke.await(()->r.ack(sequence,false),r,peer);
    }

    private static int projectedVote(JsonValue f,int seat){
        return f.getInt(seat==0?"firstTransitionVote":"secondTransitionVote");
    }

    private static void network(int seat,String room)throws Exception {
        String token0=CoopNativeServer.newToken(),token1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,token0,token1);
        AtomicReference<Throwable> error=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try(CoopGeneratedRun run=CoopGeneratedRun.startOrdinaryTowerDiagnostic(190511L,HeroClass.WARRIOR,HeroClass.MAGE);
                CoopRoomStore store=new CoopRoomStore(Paths.get(room))){
                approach(run,seat,run.floor.getTransition(LevelTransition.Type.REGULAR_EXIT));
                marker(run.floor);
                server.serve(run,store);
            }catch(Throwable failure){error.set(failure);server.close();}
        },"ordinary-tower-local-diagnostic-authority");
        authority.start();
        try(CoopNativeNetworkSmoke.Remote a=new CoopNativeNetworkSmoke.Remote(server.port(),0,token0);
            CoopNativeNetworkSmoke.Remote b=new CoopNativeNetworkSmoke.Remote(server.port(),1,token1)){
            CoopNativeNetworkSmoke.await(()->CoopNativeNetworkSmoke.stable(a,b),a,b);
            CoopNativeNetworkSmoke.Remote lead=seat==0?a:b,peer=seat==0?b:a;
            long originalGeneration=lead.f().getLong("floorGeneration"),oldEpoch=lead.f().getLong("inputEpoch");
            String originalStream=lead.f().getString("stream");
            int firstId=CoopNativeNetworkSmoke.player(lead.f(),0).getInt("id"),
                    secondId=CoopNativeNetworkSmoke.player(lead.f(),1).getInt("id");
            check(frame(lead,1,originalGeneration)&&frame(peer,1,originalGeneration),"both clients see same actual T1 branch");
            int exit=CoopNativeNetworkSmoke.player(lead.f(),seat).getInt("cell");
            long one=lead.client.submit(CoopActorInputs.Kind.TRANSITION,exit,0);
            check(one>=0,"first TCP vote sent");
            CoopNativeNetworkSmoke.await(()->lead.ack(one,true)&&projectedVote(lead.f(),seat)==exit
                    &&projectedVote(peer.f(),seat)==exit,a,b);
            check(frame(lead,1,originalGeneration)&&frame(peer,1,originalGeneration)
                            &&projectedVote(peer.f(),1-seat)==-1,
                    "one actual remote vote never moves either player");
            long two=peer.client.submit(CoopActorInputs.Kind.TRANSITION,exit,0);
            check(two>=0,"second TCP vote sent");
            CoopNativeNetworkSmoke.await(()->peer.ack(two,true)&&frame(lead,2,originalGeneration+1)
                    &&frame(peer,2,originalGeneration+1)&&CoopNativeNetworkSmoke.stable(a,b),a,b);
            String currentStream=lead.f().getString("stream");
            long newEpoch=lead.f().getLong("inputEpoch");
            check(!currentStream.equals(originalStream)&&newEpoch!=oldEpoch
                    &&projectedVote(lead.f(),0)==-1&&projectedVote(peer.f(),1)==-1
                    &&CoopNativeNetworkSmoke.player(lead.f(),0).getInt("id")==firstId
                    &&CoopNativeNetworkSmoke.player(peer.f(),1).getInt("id")==secondId,
                    "new branch-addressed stream and generation, same two native heroes, no retained votes");
            int returnCell=CoopNativeNetworkSmoke.player(lead.f(),0).getInt("cell");
            rawOldVote(lead,peer,originalStream,oldEpoch,exit,1000001L);
            rawOldVote(lead,peer,currentStream,oldEpoch,returnCell,1000002L);
            check(projectedVote(lead.f(),seat)==-1&&frame(lead,2,originalGeneration+1),"old floor stream and stale epoch rejected");
            long pending=lead.client.submit(CoopActorInputs.Kind.TRANSITION,returnCell,0);
            check(pending>=0,"return vote");
            CoopNativeNetworkSmoke.await(()->lead.ack(pending,true)&&projectedVote(peer.f(),seat)==returnCell,a,b);
            lead.close();CoopNativeNetworkSmoke.await(()->peer.f().getBoolean("paused"),peer);
            try(CoopNativeNetworkSmoke.Remote resumed=new CoopNativeNetworkSmoke.Remote(server.port(),seat,seat==0?token0:token1)){
                CoopNativeNetworkSmoke.await(()->CoopNativeNetworkSmoke.stable(peer,resumed),peer,resumed);
                check(frame(peer,2,originalGeneration+1)&&frame(resumed,2,originalGeneration+1)
                        &&resumed.f().getLong("inputEpoch")!=newEpoch
                        &&projectedVote(resumed.f(),0)==-1&&projectedVote(peer.f(),1)==-1,
                        "authenticated reconnect preserves tower floor and invalidates outstanding vote");
                rawOldVote(resumed,peer,currentStream,newEpoch,returnCell,1000003L);
                long p=peer.client.submit(CoopActorInputs.Kind.TRANSITION,returnCell,0);
                check(p>=0,"return peer vote");
                CoopNativeNetworkSmoke.await(()->peer.ack(p,true)&&projectedVote(resumed.f(),1-seat)==returnCell,peer,resumed);
                check(frame(resumed,2,originalGeneration+1)&&projectedVote(resumed.f(),seat)==-1,
                        "disconnected old vote cannot contribute to reciprocal return");
                long r=resumed.client.submit(CoopActorInputs.Kind.TRANSITION,returnCell,0);
                check(r>=0,"reconnected seat independently votes");
                CoopNativeNetworkSmoke.await(()->resumed.ack(r,true)&&frame(peer,1,originalGeneration+2)
                        &&frame(resumed,1,originalGeneration+2)&&CoopNativeNetworkSmoke.stable(peer,resumed),peer,resumed);
                check(!resumed.f().getString("stream").equals(currentStream)
                        &&CoopNativeNetworkSmoke.player(resumed.f(),0).getInt("id")==firstId
                        &&CoopNativeNetworkSmoke.player(peer.f(),1).getInt("id")==secondId,
                        "actual T2-to-T1 return on both validated client streams preserves original actor ids");
            }
        }finally{
            server.close();authority.join(10000);
            check(!authority.isAlive(),"actual ordinary tower authority stopped");
            if(error.get()!=null)throw new AssertionError("ordinary tower diagnostic authority error",error.get());
        }
        // A real RoomStore was attached to the native server: its published
        // transition snapshot must already have been committed.
        try(CoopRoomStore store=new CoopRoomStore(Paths.get(room))){
            Bundle last=store.read();assertAddresses(last,true,true);
            Bundle game=last.getBundle("game");
            check(game.getInt("branch")==TowerLevel.BRANCH&&game.getInt("depth")==1,
                    "real TCP returned checkpoint committed before publication");
        }
    }

    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String mode=args[1];
        check(seat==0||seat==1,"seat");
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),
                Files.createTempDirectory("tpd-tower-migration-"),"0.3.2fix1",1006);
        // Legacy write can run against the frozen pre-change production classpath.
        if(mode.equals("tcp")){
            network(seat,args.length>2?args[2]:Files.createTempDirectory("tpd-tower-wire-room-").toString());
        }else if(mode.equals("legacy-write")){
            try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE);
                CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                assertCurrent(run,1,0);marker(run.floor);Bundle save=run.checkpoint();assertAddresses(save,false,false);store.write(save);
            }
        }else if(mode.equals("legacy-read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun run=CoopGeneratedRun.restore(store.read())){
                assertCurrent(run,1,0);verifyMarker(run.floor);assertAddresses(run.checkpoint(),false,false);
            }
        }else{
            check(CoopGeneratedRun.floorKey(1,0)!=CoopGeneratedRun.floorKey(1,TowerLevel.BRANCH)
                            &&CoopGeneratedRun.floorKey(2,0)!=CoopGeneratedRun.floorKey(2,TowerLevel.BRANCH),
                    "same numerical depth distinct branch identities");
            long seed=190511L;
            if(mode.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))) {
                    Bundle saved=store.read();boolean rejected=false;
                    try(CoopGeneratedRun ignored=CoopGeneratedRun.restore(saved)){
                        throw new AssertionError("normal production loader admitted local tower diagnostic");
                    }catch(IOException expected){rejected=true;}
                    check(rejected&&Dungeon.hero==null&&Dungeon.level==null,"normal loader rejects diagnostic room before mutation");
                    try(CoopGeneratedRun run=CoopGeneratedRun.restoreOrdinaryTowerDiagnostic(saved)){
                        assertAddresses(saved,true,true);assertCurrent(run,2,TowerLevel.BRANCH);
                        run.party.inputs().setConnected(0,true);run.party.inputs().setConnected(1,true);
                        transfer(run,seat,LevelTransition.Type.REGULAR_ENTRANCE,1);verifyMarker(run.floor);
                        blockedSurface(run,seat);assertAddresses(run.checkpoint(),true,true);
                    }
                }
            }else{
                try(CoopGeneratedRun run=CoopGeneratedRun.startOrdinaryTowerDiagnostic(seed,HeroClass.WARRIOR,HeroClass.MAGE)){
                    assertCurrent(run,1,TowerLevel.BRANCH);assertAddresses(run.checkpoint(),true,false);
                    check(run.floor.getClass()==Dungeon.towerStyleLevelClassForLocation(1,TowerLevel.BRANCH),
                            "actual native generated tower style");
                    blockedSurface(run,seat);marker(run.floor);Level source=run.floor;
                    int[] terrain=source.map.clone();int[] mobs=source.mobs.stream().mapToInt(Mob::id).sorted().toArray();
                    transfer(run,seat,LevelTransition.Type.REGULAR_EXIT,2);
                    check(run.floor!=source&&source.mobs.stream().mapToInt(Mob::id).sorted().toArray().length==mobs.length,
                            "source physical floor and original mob collection retained");
                    for(int id:mobs)check(Actor.findById(id)==null,"old floor actor not left scheduled on destination");
                    Bundle saved=run.checkpoint();assertAddresses(saved,true,true);
                    if(mode.equals("write")){
                        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(saved);}
                    }else check(mode.equals("live"),"mode");
                    transfer(run,1-seat,LevelTransition.Type.REGULAR_ENTRANCE,1);
                    check(run.floor==source&&Arrays.equals(terrain,source.map)
                                    &&Arrays.equals(mobs,source.mobs.stream().mapToInt(Mob::id).sorted().toArray()),
                            "revisit same actual generated floor, terrain and native mob identities");
                    verifyMarker(source);blockedSurface(run,1-seat);assertAddresses(run.checkpoint(),true,true);
                }
            }
        }
        System.out.println("PASS ordinary tower diagnostic (gate closed) seat="+seat+" mode="+mode);
    }
}
