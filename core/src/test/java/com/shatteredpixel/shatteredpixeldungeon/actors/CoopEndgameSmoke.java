package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Amulet;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.LastLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import java.nio.file.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopFirstShopSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.next;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Real D25 clear -> original D26 -> actual pickup and terminal authority.
 * Uses fixture placement, not a full playthrough. */
public final class CoopEndgameSmoke {
    static int amuletCount(CoopGeneratedRun r){
        int n=0;for(Hero h:r.party.heroes())for(Item item:h.belongings)if(item instanceof Amulet)n+=item.quantity();
        return n;
    }
    public static void prepare(CoopGeneratedRun r){
        check(Dungeon.depth==25&&r.floor instanceof HallsBossLevel&&!r.floor.locked
                &&r.floor.map[r.floor.exit()]==Terrain.EXIT&&r.party.bothActive(),"native cleared D25 checkpoint");
        CoopTransitionSmoke.clearThreats(r);
        for(Hero h:r.party.heroes()){
            h.HP=h.HT=2000;
        }
        for(int i=0;r.driver.recovery(0)!=null||r.driver.recovery(1)!=null
                ||r.party.heroes()[0].paralysed>0||r.party.heroes()[1].paralysed>0;i++){
            check(i<200,"settle native recovery");next(r);
        }
        descend(r);
        check(Dungeon.depth==26&&r.floor instanceof LastLevel&&!Statistics.amuletObtained
                &&r.party.amuletHolder()==-1&&!r.party.won(),"real original final floor");
        int at=-1;
        for(Heap heap:r.floor.heaps.valueList())if(heap.peek() instanceof Amulet){
            check(at==-1,"only one generated native amulet");at=heap.pos;
        }
        check(at>=0,"original amulet");
        Hero h=r.party.heroes()[1];moveFixture(r,h,at);
        int handle=-1;
        for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(1).visibleHeaps)
            if(heap.cell==at&&(heap.pickupSlotMask&2)!=0)handle=heap.itemHandle;
        check(handle>0,"real authority item handle");
        act(r,h,Kind.PICKUP_ITEM,handle);
        check(r.party.amuletHolder()==1&&Statistics.amuletObtained&&!Statistics.gameWon
                &&h.belongings.getItem(Amulet.class)!=null&&amuletCount(r)==1,"one actual amulet; no unilateral game win");
        check(r.floor.heaps.get(at)==null||!(r.floor.heaps.get(at).peek() instanceof Amulet),"native heap consumed");
        check(!r.party.canUtility(h,Kind.PICKUP_ITEM,handle),"stale handle cannot replay");
    }
    static void victory(CoopGeneratedRun r){
        int first=r.party.life(0)==CoopParty.Life.LOST?1:0;
        CoopTransitionSmoke.submit(r,first,Kind.FINISH_RUN,-1);
        if(r.party.bothActive()){
            check(!r.party.votedFinish()&&!r.party.won(),"one player cannot end the run");
            // Disconnect revokes live votes.
            r.party.inputs().setConnected(1,false);
            check(!r.party.inputs().finishVote(first)&&!r.party.votedFinish(),"disconnect cancels voting");
            r.party.inputs().setConnected(1,true);
            CoopTransitionSmoke.submit(r,0,Kind.FINISH_RUN,-1);
            CoopTransitionSmoke.submit(r,1,Kind.FINISH_RUN,-1);
        }
        CoopFloorDriver.Result result=CoopFloorDriver.Result.ADVANCED;
        for(int i=0;result!=CoopFloorDriver.Result.VICTORY;i++){
            check(i<100,"finish authority boundary");
            result=r.driver.advanceOne();
            check(result==CoopFloorDriver.Result.ADVANCED||result==CoopFloorDriver.Result.VICTORY,"finish should not require a new gameplay action");
        }
        verifyWon(r);
    }
    static void verifyWon(CoopGeneratedRun r){
        check(r.party.won()&&Statistics.gameWon&&r.party.amuletHolder()==1&&amuletCount(r)==1&&r.party.victoryDepth()==26,"durable native team victory");
        float time=Actor.absoluteTime();
        check(r.driver.due()==null&&r.driver.advanceOne()==CoopFloorDriver.Result.STOPPED&&Actor.absoluteTime()==time,"terminal clock frozen");
        for(int slot=0;slot<2;slot++){
            CoopWorldJournal.Frame f=r.driver.journal().snapshot(slot);
            JsonValue p=new JsonReader().parse(CoopNativeProtocol.frame(f,true,r.party.inputs().lastSequence(slot)));
            check(p.getBoolean("partyWon")&&!p.getBoolean("partyFailed")&&p.getInt("amuletHolder")==1
                    &&p.getInt("victoryDepth")==26&&p.getInt("dueSlot")==-1,"same terminal state both clients");
        }
    }
    public static void main(String[] args)throws Exception{
        if(args.length<2)throw new IllegalArgumentException("mode and real room required");
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-end-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=CoopYogBossSmoke.restore(Paths.get(args[1]))){
            if("read-victory".equals(args[0]))verifyWon(r);
            else{
                prepare(r);
                if("lost-owner".equals(args[0])){
                    r.party.defeat(r.party.heroes()[1]);
                    for(int i=0;r.party.life(1)!=CoopParty.Life.LOST;i++){check(i<200,"native bleedout");next(r);}
                    check(r.party.amuletHolder()==1&&amuletCount(r)==1,"lost owner retains unique artifact receipt");
                }
                victory(r);
                if("write-victory".equals(args[0])){
                    check(args.length==3,"output checkpoint");
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                }
            }
            System.out.println("PASS native team Amulet and settlement: "+args[0]+" (fixture-assisted)");
        }
    }
}
