package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import java.nio.file.Files;
import java.nio.file.Paths;

import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopFirstShopSmoke.check;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopFirstShopSmoke.descend;

/**
 * Isolated late-game fixture. Uses original generated levels and original
 * authority transitions, but deliberately skips the D20 encounter by relocating
 * actors to its exit BEFORE sealing and opening its fixture gates for revisits.
 * Never counted as D20 coverage or a full
 * run. Exists only to exercise D25, D26 and ascent while the D20 workspace is
 * unavailable. Do not ship this test harness as a gameplay option.
 */
public final class CoopD24IsolatedFixture {
    public static void main(String[] args)throws Exception {
        if(args.length!=1)throw new IllegalArgumentException("Output fixture directory required");
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),
                Files.createTempDirectory("tpd-isolated-d24-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=CoopGeneratedRun.start(
                CoopHuntressBossSmoke.seed(),HeroClass.WARRIOR,HeroClass.MAGE)){
            CoopHuntressBossSmoke.prepare(r,0);
            CoopHuntressBossSmoke.enter(r);
            CoopHuntressBossSmoke.aim(r);
            CoopHuntressBossSmoke.fire(r);
            CoopHuntressBossSmoke.warden(r);
            CoopHuntressBossSmoke.mark(r);
            CoopHuntressBossSmoke.claim(r);
            CoopHuntressBossSmoke.teleport(r);
            CoopHuntressBossSmoke.finish(r,false);
            check(Dungeon.depth==16,"native previous boss exit");
            for(int depth=16;depth<24;depth++){
                check(Dungeon.depth==depth,"actual generated floor "+depth);
                if(depth==20){
                    check(r.floor instanceof CityBossLevel&&!r.floor.locked,
                            "isolated fixture only uses an unsealed D20, no production bypass");
                    // The reverse route must use the actual reciprocal stair. The real
                    // D20 boss integration is absent, so open gates ONLY in this fixture.
                    for(int cell=0;cell<r.floor.length();cell++)
                        if(r.floor.map[cell]==Terrain.LOCKED_DOOR)Level.set(cell,Terrain.DOOR,r.floor);
                    check(!r.floor.invalidHeroPos(r.floor.exit()),"isolated D20 reciprocal stair");
                    System.out.println("FIXTURE LIMITATION: D20 encounter skipped; gates opened in fixture for return route; no D20 acceptance");
                }
                CoopTransitionSmoke.clearThreats(r);
                for(Hero member:r.party.heroes())member.HP=member.HT=2000;
                descend(r); // actual authority stair; test-only placement avoids activation
            }
            check(Dungeon.depth==24&&r.party.bothActive()&&!r.floor.locked,"native generated D24 fixture");
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[0]))){store.write(r.checkpoint());}
            System.out.println("FIXTURE READY: actual generated D24, D20 encounter explicitly skipped");
        }
    }
}
