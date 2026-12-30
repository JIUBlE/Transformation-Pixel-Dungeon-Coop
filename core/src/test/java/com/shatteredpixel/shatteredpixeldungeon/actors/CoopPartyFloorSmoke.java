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
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.watabou.utils.Bundle;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;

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


    /** Native actor movement into and out of previously unobserved terrain,
     * shared default vs opt-in hardcore, no borrowed authority or FOV aliases. */
    public static final class VisionModeSmoke {
        public static CoopGeneratedRun start(boolean hardcore){
            return hardcore?CoopGeneratedRun.startProduction(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR,true)
                    :CoopGeneratedRun.startProduction(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR);
        }
        public static int[] markers(Bundle b){return new int[]{b.getInt("enemy"),b.getInt("heap"),b.getInt("trap"),b.getInt("plant"),b.getInt("web")};}
        public static int[] terrain(){return new int[]{Terrain.EMPTY,Terrain.EMPTY,Terrain.TRAP,Terrain.GRASS,Terrain.EMPTY};}
        static int room(CoopGeneratedRun r){
            int w=r.floor.width(),height=r.floor.height();
            int[] first=r.driver.journal().snapshot(0).terrain(),second=r.driver.journal().snapshot(1).terrain();
            for(int y=4;y<height-4;y++)for(int x=4;x<w-5;x++){
                int c=x+y*w;boolean safe=true;
                for(int dy=-3;dy<=3;dy++)for(int dx=-3;dx<=4;dx++){
                    int cell=c+dx+dy*w;
                    if(r.floor.getTransition(cell)!=null||r.floor.heaps.get(cell)!=null||r.floor.plants.get(cell)!=null
                            ||r.floor.traps.get(cell)!=null||Actor.findChar(cell)!=null)safe=false;
                }
                for(int cell:new int[]{c+3,c+3-w,c+2+w,c+2-w,c+3+w})
                    if(first[cell]>=0||second[cell]>=0||r.floor.visited[cell]||r.floor.mapped[cell])safe=false;
                if(!safe)continue;
                for(int dy=-3;dy<=3;dy++)for(int dx=-3;dx<=4;dx++)Level.set(c+dx+dy*w,Terrain.EMPTY,r.floor);
                r.floor.cleanWalls();return c;
            }
            throw new AssertionError("generated level has no unrevealed fixture room");
        }
        static WandOfMagicMissile wand(Hero h){
            WandOfMagicMissile w=new WandOfMagicMissile();w.level(4);w.identify(false);w.curChargeKnown=true;
            check(w.collect(h.belongings.backpack)&&CoopParty.active().ownerOf(w)==h,"actual personal wand");
            return w;
        }
        public static Bundle fixture(CoopGeneratedRun r,int viewer,boolean hardcore){
            check(r.party.hardcore()==hardcore,"actual immutable room mode");
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[viewer],p=r.party.heroes()[1-viewer];
            int c=room(r),w=r.floor.width();
            // Native long blindness gives actual one-cell sense independent of
            // restored floor.viewDistance. These buffs remain real actors and
            // persist through the save; the test never writes visibility masks.
            Buff.affect(h,Blindness.class,1000f);Buff.affect(p,Blindness.class,1000f);
            CoopFirstShopSmoke.moveFixture(r,h,c-3);CoopFirstShopSmoke.moveFixture(r,p,c-1);
            WandOfMagicMissile hw=wand(h),pw=wand(p);
            Bundle b=new Bundle();b.put("c",c);b.put("w",w);b.put("viewer",viewer);b.put("hardcore",hardcore);
            b.put("enemy",c+3);b.put("heap",c+3-w);b.put("trap",c+2+w);b.put("plant",c+2-w);b.put("web",c+3+w);
            Gnoll g=new Gnoll();g.pos=b.getInt("enemy");g.HP=g.HT=500;g.state=g.PASSIVE;
            r.floor.mobs.add(g);Actor.add(g);Actor.rebaseCoopActor(g,1000f);b.put("mob",g.id());
            r.floor.drop(new PotionOfHealing(),b.getInt("heap"));
            int trap=b.getInt("trap");r.floor.setTrap(new AlarmTrap().set(trap).reveal(),trap);Level.set(trap,Terrain.TRAP,r.floor);
            check(r.floor.plant(new Sungrass.Seed(),b.getInt("plant"))!=null,"actual native plant");
            Web web=Blob.seed(b.getInt("web"),100,Web.class);GameScene.add(web);Actor.rebaseCoopActor(web,1000f);
            b.put("ownWand",handle(r,h,hw));b.put("peerWand",handle(r,p,pw));b.put("ownCharges",hw.curCharges);b.put("peerCharges",pw.curCharges);
            r.party.refreshVision();
            projection(r.driver.journal().snapshot(viewer),b,hardcore,false,0);
            projection(r.driver.journal().snapshot(1-viewer),b,hardcore,true,0);
            return b;
        }
        static boolean pair(int[] pairs,int cell){
            for(int i=0;i<pairs.length;i+=2)if(pairs[i]==cell)return true;
            return false;
        }
        public static boolean[] expected(boolean hardcore,boolean observer,int stage){
            boolean personal=stage==1&&!observer;
            boolean render=stage==1&&(!hardcore||!observer);
            boolean known=stage>=1&&(!hardcore||!observer);
            return new boolean[]{personal,render,known};
        }
        public static void projection(CoopWorldJournal.Frame f,Bundle b,boolean hardcore,boolean peer,int stage){
            boolean[] expect=expected(hardcore,!peer,stage);
            check(f.hardcore==hardcore,"actual authority frame room mode");
            int[] cells=markers(b),tiles=terrain();
            for(int i=0;i<cells.length;i++){
                int cell=cells[i];
                check(f.personalFov()[cell]==expect[0]&&f.renderFov()[cell]==expect[1]&&f.teamFov()[cell]==expect[1],
                        "actual native separate personal and effective team/render FOV, marker "+i+" stage "+stage);
                check(f.terrain()[cell]==(expect[2]?tiles[i]:-1),"actual remembered terrain, marker "+i+" stage "+stage);
            }
            boolean heap=false;for(CoopWorldJournal.HeapView v:f.visibleHeaps)if(v.cell==b.getInt("heap"))heap=true;
            check((f.entity(b.getInt("mob"))!=null)==expect[1]&&heap==expect[1]
                    &&pair(f.traps(),b.getInt("trap"))==expect[1]&&pair(f.plants(),b.getInt("plant"))==expect[1]
                    &&CoopWandAreaSmoke.hasHazard(f,b.getInt("web"),32)==expect[1],
                    "real enemy/heap/trap/plant/web only in effective current visibility");
        }
        public static void walk(CoopGeneratedRun r,int viewer,Bundle b,boolean reveal){
            Hero p=r.party.heroes()[1-viewer];int c=b.getInt("c");
            for(int next:reveal?new int[]{c,c+1,c+2}:new int[]{c+1,c,c-1}){
                CoopEquipmentSmoke.act(r,p,Kind.CELL,next,0,true);
                check(p.pos==next,"actual native one-cell movement, not map manipulation");
            }
        }
        static void actions(CoopGeneratedRun r,int viewer,Bundle b,boolean hardcore){
            Hero h=r.party.heroes()[viewer],p=r.party.heroes()[1-viewer];
            Char enemy=Actor.findCharById(b.getInt("mob"));
            WandOfMagicMissile hw=h.belongings.getItem(WandOfMagicMissile.class),pw=p.belongings.getItem(WandOfMagicMissile.class);
            check(enemy!=null&&enemy.HP==500&&!h.fieldOfView[enemy.pos]&&p.fieldOfView[enemy.pos],"actual peer-only target");
            long spend=h.actionSpendCount();int hc=hw.curCharges,pc=pw.curCharges;
            CoopEquipmentSmoke.act(r,h,Kind.ATTACK,enemy.id(),0,false);
            CoopEquipmentSmoke.act(r,h,Kind.ZAP_WAND,b.getInt("ownWand"),enemy.pos,false);
            CoopEquipmentSmoke.act(r,h,Kind.ZAP_WAND,b.getInt("peerWand"),enemy.pos,false);
            int ground=-1;
            for(CoopWorldJournal.HeapView v:r.driver.journal().snapshot(1-viewer).visibleHeaps)
                if(v.cell==b.getInt("heap"))ground=v.itemHandle;
            check(ground>0,"actual peer visible real ground handle");
            CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,ground,0,false);
            check(h.actionSpendCount()==spend&&hw.curCharges==hc&&pw.curCharges==pc&&enemy.HP==500
                    &&r.floor.heaps.get(b.getInt("heap"))!=null,"shared viewing never authorizes remote attack/custody");
            CoopEquipmentSmoke.act(r,p,Kind.ZAP_WAND,b.getInt("peerWand"),enemy.pos,true);
            check(enemy.HP<500&&enemy.HP>0&&pw.curCharges==pc-1&&hw.curCharges==hc,"actual rightful visible target native cast");
            CoopWorldJournal.Event e=r.driver.journal().snapshot(viewer).event;
            check(e.kind==(hardcore?null:Kind.ZAP_WAND)&&e.targetCell==(hardcore?-1:enemy.pos)
                    &&(hardcore?e.actorId==0&&e.castTrace().length==0:e.actorId==p.id()&&e.castTrace().length>0),
                    "event target, hidden action identity and trace match actual room disclosure policy");
        }
        public static Bundle mappingFixture(CoopGeneratedRun r,int viewer,boolean hardcore){
            check(r.party.hardcore()==hardcore,"actual mode for native mapping");
            CoopTransitionSmoke.clearThreats(r);
            Hero p=r.party.heroes()[1-viewer];Bundle b=new Bundle();
            CoopWorldJournal.Frame own=r.driver.journal().snapshot(viewer),peer=r.driver.journal().snapshot(1-viewer);
            int candidate=-1;
            for(int c=0;c<r.floor.length();c++)if(r.floor.discoverable[c]&&r.floor.map[c]==Terrain.EMPTY
                    &&own.terrain()[c]==-1&&peer.terrain()[c]==-1&&!r.floor.visited[c]&&!r.floor.mapped[c]
                    &&!own.personalFov()[c]&&!peer.personalFov()[c]){candidate=c;break;}
            check(candidate>=0,"actual naturally undiscovered mapping candidate");
            b.put("mapOnly",candidate);b.put("mapTile",r.floor.map[candidate]);b.put("hardcore",hardcore);
            ScrollOfMagicMapping map=new ScrollOfMagicMapping();
            check(map.collect(p.belongings.backpack),"actual personal mapping scroll fixture");map.identify();
            b.put("mapHandle",handle(r,p,map));
            return b;
        }
        public static void mappingProjection(CoopWorldJournal.Frame f,Bundle b,boolean hardcore,boolean peer,boolean used){
            int cell=b.getInt("mapOnly");
            check(!f.personalFov()[cell]&&!f.renderFov()[cell]&&!f.teamFov()[cell]
                    &&f.terrain()[cell]==(used&&(!hardcore||peer)?b.getInt("mapTile"):-1),
                    "actual purely mapped terrain sharing without granting current sight");
        }
        static void readMap(CoopGeneratedRun r,int viewer,boolean hardcore,Bundle b){
            Hero p=r.party.heroes()[1-viewer];
            ScrollOfMagicMapping map=p.belongings.getItem(ScrollOfMagicMapping.class);
            mappingProjection(r.driver.journal().snapshot(viewer),b,hardcore,false,false);
            mappingProjection(r.driver.journal().snapshot(1-viewer),b,hardcore,true,false);
            CoopEquipmentSmoke.act(r,r.party.heroes()[viewer],Kind.READ_SCROLL,b.getInt("mapHandle"),0,false);
            CoopEquipmentSmoke.act(r,p,Kind.READ_SCROLL,b.getInt("mapHandle"),0,true);
            check(r.party.ownerOf(map)==null&&r.floor.mapped[b.getInt("mapOnly")],"actual native one physical mapping scroll consumed");
            mappingProjection(r.driver.journal().snapshot(viewer),b,hardcore,false,true);
            mappingProjection(r.driver.journal().snapshot(1-viewer),b,hardcore,true,true);
        }
        public static void exercise(CoopGeneratedRun r,int viewer,boolean hardcore,Bundle b){
            walk(r,viewer,b,true);
            projection(r.driver.journal().snapshot(viewer),b,hardcore,false,1);
            projection(r.driver.journal().snapshot(1-viewer),b,hardcore,true,1);
            actions(r,viewer,b,hardcore);
            walk(r,viewer,b,false);
            projection(r.driver.journal().snapshot(viewer),b,hardcore,false,2);
            projection(r.driver.journal().snapshot(1-viewer),b,hardcore,true,2);
        }
        static void descendReturn(CoopGeneratedRun r,int viewer,boolean hardcore,Bundle b){
            int original=Dungeon.depth;
            LevelTransition exit=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_EXIT);
            CoopTransitionSmoke.place(r,exit);
            // The previously seen passive target remains on the floor. Wait
            // out the actual combat linger rather than destroying that actor.
            for(int i=0;r.party.inputs().mode()!=CoopActorInputs.Mode.EXPLORATION;i++){
                check(i<200,"native transition combat linger");
                if(r.driver.due() instanceof Hero)CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)r.driver.due()),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
            CoopTransitionSmoke.untilHero(r);CoopTransitionSmoke.vote(r,exit);
            check(r.party.votedTransition()==exit&&r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED
                    &&Dungeon.depth==original+1&&r.party.hardcore()==hardcore,"real joint native descent preserves room mode");
            CoopTransitionSmoke.clearThreats(r);
            LevelTransition entrance=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_ENTRANCE);
            CoopTransitionSmoke.place(r,entrance);CoopTransitionSmoke.untilHero(r);CoopTransitionSmoke.vote(r,entrance);
            check(r.party.votedTransition()==entrance&&r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED
                    &&Dungeon.depth==original&&r.party.hardcore()==hardcore,"real joint native ascent restores prior floor mode");
            check(Actor.findCharById(b.getInt("mob")) instanceof Gnoll,"original peer-observed native enemy survives retained-floor round trip");
            projection(r.driver.journal().snapshot(viewer),b,hardcore,false,2);
            projection(r.driver.journal().snapshot(1-viewer),b,hardcore,true,2);
            CoopFirstShopSmoke.moveFixture(r,r.party.heroes()[viewer],b.getInt("c")-3);
            CoopFirstShopSmoke.moveFixture(r,r.party.heroes()[1-viewer],b.getInt("c")-1);
        }

        public static void main(String[]args)throws Exception{
            int viewer=Integer.parseInt(args[0]);boolean hardcore=Boolean.parseBoolean(args[1]);String phase=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("vision-mode-"),"0.3.2fix1",1006);
            if(phase.equals("map-write")){
                try(CoopGeneratedRun r=start(hardcore)){
                    Bundle b=mappingFixture(r,viewer,hardcore);readMap(r,viewer,hardcore,b);
                    Bundle root=r.checkpoint();root.put("visionProof",b);
                    try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(root);}
                }
                System.out.println("PASS native mode mapping "+viewer+" "+hardcore+" write");return;
            }
            if(phase.equals("map-read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path));CoopGeneratedRun r=CoopGeneratedRun.restoreProduction(store.read())){
                    Bundle b=store.read().getBundle("visionProof");
                    check(r.party.hardcore()==hardcore&&b.getBoolean("hardcore")==hardcore,"actual native mapping mode restored");
                    mappingProjection(r.driver.journal().snapshot(viewer),b,hardcore,false,true);
                    mappingProjection(r.driver.journal().snapshot(1-viewer),b,hardcore,true,true);
                }
                System.out.println("PASS native mode mapping "+viewer+" "+hardcore+" read");return;
            }
            if(phase.equals("write")){
                try(CoopGeneratedRun r=start(hardcore)){
                    Bundle b=fixture(r,viewer,hardcore);exercise(r,viewer,hardcore,b);
                    Bundle root=r.checkpoint();root.put("visionProof",b);
                    try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(root);}
                }
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(path));CoopGeneratedRun r=CoopGeneratedRun.restoreProduction(store.read())){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                Bundle b=store.read().getBundle("visionProof");
                check(r.party.hardcore()==hardcore&&b.getBoolean("hardcore")==hardcore,"actual mode persisted across fresh JVM");
                projection(r.driver.journal().snapshot(viewer),b,hardcore,false,2);
                projection(r.driver.journal().snapshot(1-viewer),b,hardcore,true,2);
                descendReturn(r,viewer,hardcore,b);
                Hero h=r.party.heroes()[viewer];int c=b.getInt("c"),w=b.getInt("w");
                for(int next:new int[]{c-2,c-2+w,c-1+w,c+w,c+1,c+2}){
                    CoopEquipmentSmoke.act(r,h,Kind.CELL,next,0,true);
                    check(h.pos==next,"actual other hero independently visits prior teammate-only area");
                }
                CoopWorldJournal.Frame own=r.driver.journal().snapshot(viewer);
                for(int i=0;i<markers(b).length;i++)
                    check(own.personalFov()[markers(b)[i]]&&own.terrain()[markers(b)[i]]==terrain()[i],
                            "native personal exploration works after restore in either mode");
            }
            System.out.println("PASS native vision mode viewer="+viewer+" hardcore="+hardcore+" "+phase);
        }
    }
}
