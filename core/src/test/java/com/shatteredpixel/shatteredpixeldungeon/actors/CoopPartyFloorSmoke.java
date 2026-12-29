package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Mode;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste;

/** Headless original-level fixture: not a generated full run. */
public final class CoopPartyFloorSmoke {
    private static final int W = 19, H = 9;

    private static int cell(int x, int y) { return x + y * W; }
    private static void require(boolean condition, String what) {
        if (!condition) throw new AssertionError(what);
    }

    /** Synthetic actors deliberately exercise the fail-closed boundary;
     * neither is a claim about the as-yet unidentified natural stall. */
    private static final class ImmediateChain extends Actor {
        int left;
        ImmediateChain(int count){left=count;actPriority=VFX_PRIO;}
        @Override protected boolean act(){if(--left==0)Actor.remove(this);return true;}
    }
    private static void checkWorldStall(CoopFloorDriver driver){
        float time=Actor.absoluteTime();
        ImmediateChain finite=new ImmediateChain(4);Actor.add(finite);
        for(int i=0;i<4;i++)require(driver.due()==finite&&driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"finite native zero-time world chain");
        require(Actor.absoluteTime()==time&&!Actor.all().contains(finite),"legitimate chain completes without synthetic time");
        ImmediateChain stuck=new ImmediateChain(Integer.MAX_VALUE);Actor.add(stuck);
        for(int i=0;i<CoopFloorDriver.MAX_WORLD_ZERO_CHAIN-1;i++)
            require(driver.due()==stuck&&driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"bounded zero-time actor continuation");
        try{
            driver.advanceOne();throw new AssertionError("infinite actor not rejected");
        }catch(IllegalStateException expected){
            require(expected.getMessage().contains("Native world actor failed to advance")&&expected.getMessage().contains("ImmediateChain"),"precise actor diagnosis");
        }
        require(Actor.absoluteTime()==time&&driver.due()==null&&driver.advanceOne()==CoopFloorDriver.Result.STOPPED
                &&Actor.all().contains(stuck),"authority freezes, never silently skips or retries failed actor");
        try{driver.checkpoint();throw new AssertionError("unsafe failed boundary saved");}
        catch(IllegalStateException expected){}
        System.out.println("PASS finite zero-time continuation and bounded fail-closed world-actor stall");
    }

    private static final class TargetRat extends Rat {
        Char choose() { return chooseEnemy(); }
    }

    private static SewerLevel floor() {
        SewerLevel level = new SewerLevel();
        level.mobs = java.util.Collections.synchronizedSet(new java.util.HashSet<>());
        level.heaps = new com.watabou.utils.SparseArray<>();
        level.blobs = new java.util.HashMap<>();
        level.plants = new com.watabou.utils.SparseArray<>();
        level.traps = new com.watabou.utils.SparseArray<>();
        level.transitions = new java.util.ArrayList<>();
        level.setSize(W, H);
        for (int y = 1; y < H - 1; y++)
            for (int x = 1; x < W - 1; x++)
                if (x != 9 || y == 1) level.map[cell(x,y)] = Terrain.EMPTY;
        level.buildFlagMaps();
        level.cleanWalls();
        return level;
    }

    public static void main(String[] args) throws Exception {
        com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime.initialize(
                java.nio.file.Paths.get("core/src/main/assets"),java.nio.file.Files.createTempDirectory("tpd-party-floor-"),"0.3.2fix1",1006);
        // This hand-built floor does not call Dungeon.init(), which resets the shared key journal.
        com.shatteredpixel.shatteredpixeldungeon.journal.Notes.reset();
        com.shatteredpixel.shatteredpixeldungeon.Statistics.reset();
        com.watabou.utils.Random.pushGenerator(12345L);
        Actor.clear();
        Actor.resetNextID();
        SewerLevel level = floor();
        Hero primary = new Hero(), companion = new Hero();
        primary.pos = cell(3,4);
        primary.viewDistance = 4;
        companion.viewDistance = 4;
        Dungeon.level = level;
        Dungeon.hero = primary;
        Actor.init();

        TargetRat rat = new TargetRat();
        rat.pos = cell(15,4);
        level.mobs.add(rat);
        Actor.add(rat);

        try (CoopParty party = CoopParty.attach(level, primary, companion, cell(14,4))) {
            require(Actor.findChar(companion.pos) == companion, "real actor registration");
            require(primary.fieldOfView != companion.fieldOfView && primary.fieldOfView != level.heroFOV,
                    "personal sight never aliases shared sight");
            require(!primary.fieldOfView[rat.pos] && companion.fieldOfView[rat.pos], "wall separates personal views");
            require(level.heroFOV[rat.pos] && level.visited[rat.pos], "shared exploration");
            require(party.inputs().mode() == Mode.COMBAT, "either player's threat enters combat");
            level.updateFieldOfView(rat, rat.fieldOfView = new boolean[level.length()]);
            require(rat.choose() == companion, "original mob chooses visible companion");
            companion.invisible = 1;
            require(rat.choose() == null, "invisible companion not chosen through wall");
            companion.invisible = 0;

            // Native Hero.act -> actMove -> getCloser -> Char.move -> Level.occupyCell
            int oldPrimary = primary.pos, oldCompanion = companion.pos;
            companion.curAction = new HeroAction.Move(cell(13,4));
            float before = companion.cooldown();
            require(companion.act(), "native movement action completed");
            require(companion.pos == cell(13,4) && primary.pos == oldPrimary,
                    "only acting player's position changes");
            require(Actor.findChar(oldCompanion) == null && Actor.findChar(companion.pos) == companion,
                    "shared level occupancy follows the moved hero");
            require(companion.cooldown() > before, "original movement spends actor time");
            float after = companion.cooldown();
            companion.curAction = new HeroAction.Move(primary.pos);
            // A distant path might choose a valid intermediate step. Instead test
            // a directly adjacent occupied cell after positioning the two heroes.
            companion.pos = cell(4,4);
            party.refreshVision();
            companion.curAction = new HeroAction.Move(primary.pos);
            require(!companion.act(), "native path rejects occupied teammate cell");
            require(companion.pos == cell(4,4) && companion.cooldown() == after, "rejected move spends no time");
            require(Dungeon.hero == primary, "primary never swapped");

            party.close();
            require(CoopParty.active() == null && !Actor.chars().contains(companion), "deactivation removes companion");
            require(primary.fieldOfView == level.heroFOV, "legacy field restored");
        } finally {
            Actor.clear();
            Dungeon.hero = null;
            Dungeon.level = null;
        }
        System.out.println("PASS: original SewerLevel, two actual Heroes and Rat; independent FOV, shared exploration, secondary target, native movement and collision");
        runFollowFixture();
        runScheduledFixture();
        runCombatFixture();
    }

    private static void runFollowFixture() {
        // A single U-shaped known detour. The old greedy method could not
        // make any step closer to the hero across the central wall.
        int[] terrain=new int[W*H];java.util.Arrays.fill(terrain,Terrain.WALL);
        for(int y=1;y<=5;y++){terrain[cell(8,y)]=Terrain.EMPTY;terrain[cell(10,y)]=Terrain.EMPTY;}
        terrain[cell(9,1)]=Terrain.EMPTY;
        boolean[] blocked=new boolean[terrain.length];
        int start=cell(8,5),target=cell(10,5);
        require(CoopFloorDriver.disclosedFollowStep(W,H,terrain,blocked,start,target)==cell(8,4),
                "follow takes a detour that does not decrease direct distance");
        for(int t:new int[]{-1,Terrain.TRAP,Terrain.CHASM,Terrain.SECRET_DOOR,Terrain.LOCKED_DOOR}){
            terrain[cell(9,1)]=t;
            require(CoopFloorDriver.disclosedFollowStep(W,H,terrain,blocked,start,target)<0,
                    "follow never assumes an unknown, trap, pit or locked route");
        }
        terrain[cell(9,1)]=Terrain.EMPTY;blocked[cell(9,1)]=true;
        require(CoopFloorDriver.disclosedFollowStep(W,H,terrain,blocked,start,target)<0,
                "disclosed actor, trap warning or container blocks unattended route");
        blocked[cell(9,1)]=false;
        require(CoopFloorDriver.disclosedFollowStep(W,H,terrain,blocked,cell(10,4),target)<0,
                "adjacent follow never enters teammate tile");
        System.out.println("PASS follow pure disclosed detour, fog, pit, trap, blocker and adjacent boundary");

        Actor.clear();Actor.resetNextID();
        SewerLevel level=floor();
        Hero first=new Hero(),second=new Hero();
        first.pos=start;first.viewDistance=second.viewDistance=2;
        Dungeon.level=level;Dungeon.hero=first;Actor.init();
        try(CoopParty party=CoopParty.attach(level,first,second,target)){
            CoopFloorDriver driver=new CoopFloorDriver(party);
            long[] seq={1,1};
            require(party.inputs().mode()==Mode.EXPLORATION,"follow fixture safe");
            require(party.inputs().submit(0,seq[0]++,party.inputs().epoch(),Kind.FOLLOW,-1),"follow request before path discovered");
            float time=Actor.absoluteTime(),cooldown=first.cooldown();
            require(driver.due()==first&&driver.advanceOne()==CoopFloorDriver.Result.INVALID_ACTION
                    &&!party.inputs().follow(0)&&first.pos==start&&first.cooldown()==cooldown&&Actor.absoluteTime()==time,
                    "no known route releases follow without spending native time");
            require(driver.journal().snapshot(0).event.kind==Kind.FOLLOW
                    &&driver.journal().snapshot(0).event.type==CoopWorldJournal.EventType.REJECTED_BOUNDARY,
                    "explicit read-only follow failure receipt");
            // Controlled fixture only: remember the actual passage from a
            // previous exploration, as a real player's shared map would.
            java.util.Arrays.fill(level.mapped,true);
            driver.journal().snapshot(0);
            require(party.inputs().submit(0,seq[0]++,party.inputs().epoch(),Kind.FOLLOW,-1),"one explicit follow request");
            require(!party.inputs().submit(1,seq[1]++,party.inputs().epoch(),Kind.FOLLOW,-1)
                    &&party.inputs().follow(0)&&!party.inputs().follow(1),"mutual follow cannot create an automatic two-seat wait loop");
            int previous=first.pos,steps=0;
            for(int i=0;i<100&&!level.adjacent(first.pos,second.pos);i++){
                Actor due=driver.due();
                if(due==second)require(party.inputs().submit(1,seq[1]++,party.inputs().epoch(),Kind.WAIT,-1),"other player chooses each own wait");
                require(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"real scheduled native follow event");
                if(first.pos!=previous){
                    require(level.adjacent(first.pos,previous)&&first.pos!=target,"one real step, no teleport/occupancy violation");
                    require(second.pos==target,"follow never moves the teammate");
                    previous=first.pos;steps++;
                }
            }
            require(level.adjacent(first.pos,second.pos)&&steps>=5,"follow reaches around the actual wall through its known opening");
            require(Dungeon.hero==first,"no global Hero replacement");
            party.inputs().changeMode(Mode.COMBAT);
            require(!party.inputs().follow(0),"combat immediately cancels sustained follow");
            party.inputs().changeMode(Mode.EXPLORATION);
            party.inputs().setDowned(1,true);
            require(!party.inputs().submit(0,seq[0]++,party.inputs().epoch(),Kind.FOLLOW,-1),
                    "downed companion is not an eligible follow leader");
            System.out.println("PASS real native scheduled follow around wall; "+steps+" moves, other seat individually waits, combat cancels");
        }finally{
            Actor.clear();Dungeon.hero=null;Dungeon.level=null;
        }
    }

    private static void runScheduledFixture() {
        Actor.clear();
        Actor.resetNextID();
        SewerLevel level = floor();
        Hero first = new Hero(), second = new Hero();
        first.pos = cell(3,3);
        second.viewDistance = first.viewDistance = 3;
        Dungeon.level = level;
        Dungeon.hero = first;
        Actor.init();
        RingOfHaste haste = new RingOfHaste();
        haste.level(12);
        first.belongings.ring = haste;
        haste.activate(first);

        TargetRat rat = new TargetRat();
        rat.pos = cell(15,4);
        rat.state = rat.PASSIVE;
        level.mobs.add(rat);
        Actor.add(rat);
        try (CoopParty party = CoopParty.attach(level, first, second, cell(3,4))) {
            CoopFloorDriver driver = new CoopFloorDriver(party);
            long epoch = party.inputs().epoch();
            require(party.inputs().mode() == Mode.EXPLORATION, "safe room starts exploration");
            require(driver.journal().snapshot(0).entity(rat.id()) == null
                    && driver.journal().snapshot(1).entity(rat.id()) == null, "unobserved rat omitted from both views");
            require(driver.advanceOne() == CoopFloorDriver.Result.NEED_INPUT, "due owner must consent");
            require(party.inputs().submit(1, 1, epoch, Kind.CELL, cell(4,4)), "prequeue companion");
            require(driver.advanceOne() == CoopFloorDriver.Result.NEED_INPUT, "companion cannot steal first turn");
            require(party.inputs().submit(0, 1, epoch, Kind.CELL, cell(4,3)), "primary step input");
            require(driver.advanceOne() == CoopFloorDriver.Result.ADVANCED, "real first hero event");
            require(driver.advanceOne() == CoopFloorDriver.Result.ADVANCED, "real second hero event");
            require(first.pos == cell(4,3) && second.pos == cell(4,4), "both native movement events");
            require(Math.abs(first.cooldown() - second.cooldown()) < 0.001f, "paced exploration clocks");
            require(driver.due() == rat && driver.advanceOne() == CoopFloorDriver.Result.ADVANCED,
                    "native monster event runs at its own time");
            // Real ring Buff event follows the monster event.
            require(driver.advanceOne() == CoopFloorDriver.Result.ADVANCED, "native ring buff event");
            require(driver.due() == first, "both players next due at same time");
            require(party.inputs().submit(0, 2, epoch, Kind.STANDBY_ON, -1), "primary opts into standby");
            require(driver.advanceOne() == CoopFloorDriver.Result.ADVANCED, "native wait consumes primary time");
            require(driver.due() == second && driver.advanceOne() == CoopFloorDriver.Result.NEED_INPUT,
                    "standby doesn't advance manual companion");
            require(party.inputs().submit(1, 2, epoch, Kind.WAIT, -1), "one personal wait");
            require(driver.advanceOne() == CoopFloorDriver.Result.ADVANCED, "companion native wait");
            party.inputs().setConnected(1, false);
            require(driver.advanceOne() == CoopFloorDriver.Result.PAUSED, "disconnect pauses even nonplayer events");
        } finally {
            Actor.clear();
            Dungeon.hero = null;
            Dungeon.level = null;
        }
        System.out.println("PASS: authenticated-slot inputs drive original Actor events, paced movement, native enemy/buff events, personal waits and disconnect pause");
    }
    private static void runCombatFixture() {
        Actor.clear();
        Actor.resetNextID();
        SewerLevel level = floor();
        Hero first = new Hero(), second = new Hero();
        first.pos = cell(3,3);
        second.viewDistance = first.viewDistance = 4;
        Dungeon.level = level;
        Dungeon.hero = first;
        Actor.init();
        RingOfHaste haste = new RingOfHaste();
        haste.level(12);
        second.belongings.ring = haste;
        haste.activate(second);
        TargetRat rat = new TargetRat();
        rat.pos = cell(14,4);
        rat.HP = rat.HT = 100; // keep the test nonlethal until death/rescue is ported
        rat.defenseSkill = 0;
        rat.state = rat.HUNTING;
        level.mobs.add(rat);
        Actor.add(rat);
        try (CoopParty party = CoopParty.attach(level, first, second, cell(13,4))) {
            CoopFloorDriver driver = new CoopFloorDriver(party);
            long epoch = party.inputs().epoch();
            require(party.inputs().mode() == Mode.COMBAT, "companion-only enemy visibility enters combat");
            CoopWorldJournal.Frame p0 = driver.journal().snapshot(0), p1 = driver.journal().snapshot(1);
            require(!p0.personalFov()[rat.pos] && p1.personalFov()[rat.pos]
                    && p0.teamFov()[rat.pos] && p0.entity(rat.id()) != null,
                    "team enemy hint is separate from primary personal targeting");
            require(party.inputs().submit(0, 1, epoch, Kind.WAIT, -1), "primary wait");
            require(driver.advanceOne() == CoopFloorDriver.Result.ADVANCED, "primary native wait");
            require(party.inputs().submit(1, 1, epoch, Kind.ATTACK, first.id()), "untrusted friendly attack submitted");
            require(driver.advanceOne() == CoopFloorDriver.Result.INVALID_ACTION, "authority rejects friendly attack");
            require(party.inputs().submit(1, 2, epoch, Kind.ATTACK, rat.id()), "companion attacks native mob");
            int hp = rat.HP;
            require(driver.advanceOne() == CoopFloorDriver.Result.ADVANCED, "native melee event");
            require(rat.HP < hp && first.HP == first.HT, "actual damage applied only to native mob");
            require(Math.abs(second.cooldown() - 1f) < 0.001f, "haste ring does not speed up unarmed attack");
            require(driver.due() == rat && driver.advanceOne() == CoopFloorDriver.Result.ADVANCED,
                    "native hunting rat acts");
            require(rat.enemy() == second, "native rat actually targets companion");
            require(first.HP == first.HT, "remote primary receives no damage");
            require(driver.advanceOne() == CoopFloorDriver.Result.ADVANCED, "native haste buff event");
            long seq = 3;
            epoch = party.inputs().epoch();
            require(party.inputs().submit(0, 2, epoch, Kind.WAIT, -1), "next primary wait");
            require(driver.advanceOne() == CoopFloorDriver.Result.ADVANCED, "next primary event");
            int steps = 0;
            int otherEvents = 0;
            while (driver.due() != first && steps < 4) {
                require(++otherEvents < 12, "bounded fixture events");
                if (driver.due() == second) {
                    int next = new int[]{cell(12,4),cell(11,4),cell(11,3),cell(12,3)}[steps];
                    require(party.inputs().submit(1, seq++, party.inputs().epoch(), Kind.CELL, next), "haste move");
                    require(driver.advanceOne() == CoopFloorDriver.Result.ADVANCED, "native haste movement event");
                    steps++;
                } else {
                    require(driver.advanceOne() == CoopFloorDriver.Result.ADVANCED, "due non-player event not skipped");
                }
            }
            require(steps == 4, "multiple real movement events before slow teammate's next opportunity");
            checkWorldStall(driver);
        } finally {
            Actor.clear();
            Dungeon.hero = null;
            Dungeon.level = null;
        }
        System.out.println("PASS: native nonlethal melee, no friendly attack, rat targets companion, haste combat movement remains faster");
    }

}
