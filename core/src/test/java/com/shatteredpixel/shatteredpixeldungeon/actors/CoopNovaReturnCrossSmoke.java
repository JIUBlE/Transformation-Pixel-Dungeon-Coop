package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SuperNovaTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import com.watabou.utils.Bundle;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

/** Native prior-floor warning pauses across stairs and consensual return. */
public final class CoopNovaReturnCrossSmoke {
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    static int left(SuperNovaTracker n){Bundle b=new Bundle();n.storeInBundle(b);return b.getInt(SuperNovaTracker.LEFT);}
    static void seq(CoopGeneratedRun r){CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));}
    static void stair(CoopGeneratedRun r){
        LevelTransition exit=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_EXIT);
        CoopTransitionSmoke.place(r,exit);
        CoopTransitionSmoke.untilHero(r);
        CoopTransitionSmoke.vote(r,exit);
        check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED,"actual dual native stairs");
    }
    static void projection(CoopGeneratedRun r,boolean[] cells){
        for(int s=0;s<2;s++){
            CoopWorldJournal.Frame frame=r.driver.journal().snapshot(s);
            boolean[] seen=new boolean[r.floor.length()];int[] hazards=frame.hazards();
            for(int i=0;i<hazards.length;i+=2)if((hazards[i+1]&1024)!=0)seen[hazards[i]]=true;
            for(int i=0;i<seen.length;i++)check(seen[i]==(cells!=null&&cells[i]&&frame.renderFov()[i]),"warning only projected onto original visible floor");
        }
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String path=args[1];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-nova-return-"),"0.3.2fix1",1006);
        try(CoopRoomStore archive=new CoopRoomStore(Paths.get(path))){
            Bundle raw=archive.read();
            if(args.length==2)check(!raw.getBundle("party").contains("wondrous_return"),"actual prior archive lacks new return field");
            else check(args.length==3&&"current".equals(args[2]),"optional generated current archive mode");
            try(CoopGeneratedRun r=CoopGeneratedRun.restore(raw)){
                r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);seq(r);
                Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                SuperNovaTracker nova=h.buff(SuperNovaTracker.class);
                check(nova!=null&&nova.cooperativeTimedNova()&&Actor.findById(nova.id())==nova&&Dungeon.depth==1&&r.party.wondrousReturnToken()==0,"actual native timer and no new offer");
                Level original=r.floor;
                CoopDuelistSmoke.ElementalWondrousNovaSmoke.restoreCheck(r,seat,"SuperNova",raw.getBundle("nova"),0);
                CoopTransitionSmoke.clearThreats(r);
                LevelTransition exit=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_EXIT);
                CoopTransitionSmoke.place(r,exit); CoopTransitionSmoke.untilHero(r);
                CoopTransitionSmoke.vote(r,exit);
                int before=left(nova),radius=nova.coopWarningRadius(),id=nova.id();
                boolean[] cells=nova.coopWarningCells();
                check(before>1&&cells!=null,"observable armed native timer before departure");
                projection(r,cells);
                check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==2,"first native dual stair");
                check(left(nova)==before&&nova.coopWarningCells()==null&&Actor.findById(id)==nova,"timer pauses and former floor warning hidden");
                projection(r,null);
                CoopTransitionSmoke.clearThreats(r);
                stair(r);
                check(Dungeon.depth==3&&left(nova)==before&&nova.coopWarningCells()==null&&Actor.findById(id)==nova,"timer paused through second native stair");
                CoopTransitionSmoke.clearThreats(r);
                int c=CoopDuelistSmoke.ElementalStrikeSmoke.geometry(r,seat,"Wondrous",false);
                Mob extra=(Mob)Actor.findChar(c+1);r.floor.mobs.remove(extra);Actor.remove(extra);
                r.party.refreshVision();
                check(left(nova)==before&&nova.coopWarningCells()==null,"timer unchanged during actual off-floor actor time");projection(r,null);
                CoopWondrousReturnSmoke.choose(h,Actor.findChar(c),1);
                CoopWondrousReturnSmoke.Fixture f=new CoopWondrousReturnSmoke.Fixture(r,c-1,1,seat,original);
                CoopWondrousReturnSmoke.cast(f);
                int hHP=h.HP,pHP=p.HP;
                CoopWondrousReturnSmoke.settle(r,seat,1,f.entrance,"accept");
                check(r.floor==original&&h.buff(SuperNovaTracker.class)==nova&&Actor.findById(id)==nova&&nova.target==h,"same actual retained floor and bound native actor");
                check(left(nova)==before&&nova.coopWarningRadius()==radius&&Arrays.equals(cells,nova.coopWarningCells())&&hHP==h.HP&&pHP==p.HP,"return preserves paused timer and exact warning, no instant blast");
                projection(r,cells);
                System.out.println("Original warning covers return arrival: "+(cells[h.pos]||cells[p.pos]));
                seq(r);
                for(int j=0;r.driver.due()!=nova;j++){check(j<500,"native resumed timer due");CoopWandAreaSmoke.next(r);}
                CoopTransitionSmoke.advance(r);
                check(left(nova)==before-1&&nova.coopWarningCells()!=null&&Actor.findById(id)==nova,"next real native tick resumes count only on original floor");
                projection(r,nova.coopWarningCells());
                System.out.println("PASS raw native Nova + ordinary stairs + consensual Wondrous return seat "+seat+" paused ticks "+before);
            }
        }
    }
}
