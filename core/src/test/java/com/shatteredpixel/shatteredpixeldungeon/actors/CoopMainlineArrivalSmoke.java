package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WarriorBoss;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import java.nio.file.Files;
import java.nio.file.Paths;

public final class CoopMainlineArrivalSmoke {
    public static void main(String[] args)throws Exception {
        long seed=Long.parseLong(args[0]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-coop-mainline-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun run=CoopGeneratedRun.start(seed,HeroClass.WARRIOR,HeroClass.MAGE)){
            for(int d=1;d<5;d++){
                CoopTransitionSmoke.check(Dungeon.depth==d,"actual depth "+d);
                CoopTransitionSmoke.clearThreats(run);
                LevelTransition exit=CoopTransitionSmoke.stair(run.floor,LevelTransition.Type.REGULAR_EXIT);
                CoopTransitionSmoke.place(run,exit);CoopTransitionSmoke.untilHero(run);CoopTransitionSmoke.vote(run,exit);
                CoopTransitionSmoke.check(run.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED,"actual descent "+d);
            }
            CoopTransitionSmoke.check(Dungeon.depth==5,"native boss depth");
            Mob boss=null;
            for(Mob m:run.floor.mobs)if(m instanceof Goo||m instanceof WarriorBoss)boss=m;
            CoopTransitionSmoke.check(boss!=null&&boss.isAlive()&&Actor.findById(boss.id())==boss,"actual generated boss intact");
            LevelTransition exit=CoopTransitionSmoke.stair(run.floor,LevelTransition.Type.REGULAR_EXIT);
            CoopTransitionSmoke.check(!run.floor.passable[exit.cell()]||run.floor.locked||CoopParty.isRewardBoss(boss),"native gate intact");
            System.out.println("PASS mainline seed="+seed+" 1->2->3->4->5: "+boss.getClass().getSimpleName()+" generated intact, generation="+run.party.floorGeneration());
        }
    }
}
