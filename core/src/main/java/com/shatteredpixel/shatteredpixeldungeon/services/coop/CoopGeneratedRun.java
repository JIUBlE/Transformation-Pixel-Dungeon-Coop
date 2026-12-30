package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.CoopResourceBudget;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.TreeMap;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopFloorDriver;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWondrousReturn;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroRandomizer;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel;
import java.util.HashMap;
import java.util.Map;
import com.watabou.utils.PathFinder;

/** Local mainline run, with real seeded floors and independent character creation.
 * Restricted class selection until every class's global effects are ported. */
public final class CoopGeneratedRun implements AutoCloseable {
    public Level floor;
    public final CoopParty party;
    public CoopFloorDriver driver;
    // Branch 0 preserves the exact v1 numeric keys. Tower addresses use
    // negative keys; the same positive depth in each branch is distinct.
    // All other native branches remain unsupported.
    private final Map<Integer, Level> visitedFloors = new HashMap<>();
    private final boolean ordinaryTowerDiagnostic,chaosTowerDiagnostic;
    private boolean failed;

    static int floorKey(int depth, int branch) {
        if (branch==0 && depth>=1 && depth<=26) return depth;
        if (branch==TowerLevel.BRANCH && TowerLevel.ordinaryCoopDiagnosticDepth(depth)) return -depth;
        throw new IllegalArgumentException("Unsupported cooperative floor address");
    }

    private static void requireAddress(Level level, int key, boolean diagnostic,boolean chaos,boolean requireClock) {
        if (level==null || key==0 || key==Integer.MIN_VALUE) throw new IllegalArgumentException("Missing cooperative floor");
        if (key<0) {
            if (!diagnostic || !(chaos?TowerLevel.chaosCoopDiagnosticFloor(level,-key,requireClock):TowerLevel.ordinaryCoopDiagnosticFloor(level,-key))
                    || !Dungeon.levelHasBeenGenerated(-key,TowerLevel.BRANCH)
                    || level.getClass()!=Dungeon.towerStyleLevelClassForLocation(-key,TowerLevel.BRANCH))
                throw new IllegalArgumentException("Unadmitted tower diagnostic floor");
        } else if (key>26 || level instanceof TowerLevel)
            throw new IllegalArgumentException("Invalid mainline cooperative floor");
    }

    // Compatibility for the existing isolated native actor/socket fixtures:
    // they may wrap a controlled tower boss but never get migration or room
    // checkpoint authority. Normal creation uses the address-aware constructor.
    private CoopGeneratedRun(Level floor, CoopParty party) {
        this.floor=floor;this.party=party;this.ordinaryTowerDiagnostic=false;this.chaosTowerDiagnostic=false;
        visitedFloors.put(Dungeon.depth,floor);
        this.driver=new CoopFloorDriver(party,this::transitionTo,this::fallTo,null);
    }

    private CoopGeneratedRun(Level floor, CoopParty party, boolean diagnostic,boolean chaos) {
        this.floor = floor;
        this.party = party;
        this.ordinaryTowerDiagnostic=diagnostic;this.chaosTowerDiagnostic=chaos;
        int key=floorKey(Dungeon.depth,Dungeon.branch);
        requireAddress(floor,key,diagnostic,chaos,true);
        visitedFloors.put(key, floor);
        if(!diagnostic)party.bindWondrousReturnDestinations(this::canWondrousReturnTo);
        this.driver = new CoopFloorDriver(party, this::transitionTo,this::fallTo,this::wondrousReturnTo,null);
    }

    private CoopGeneratedRun(Level floor, CoopParty party,Map<Integer,Level> visited,Bundle saved,boolean diagnostic,boolean chaos){
        this.floor=floor;this.party=party;ordinaryTowerDiagnostic=diagnostic;chaosTowerDiagnostic=chaos;visitedFloors.putAll(visited);
        if(!diagnostic)party.bindWondrousReturnDestinations(this::canWondrousReturnTo);
        this.driver=new CoopFloorDriver(party,this::transitionTo,this::fallTo,this::wondrousReturnTo,saved);
        party.validateWondrousReturnJournal(this.driver.journal().nextRevision()-1);
    }

    private static Bundle slots(Hero h){
        Bundle b=new Bundle();int[] indexes=new int[QuickSlot.SIZE];Arrays.fill(indexes,-1);
        ArrayList<Item> items=new ArrayList<>();for(Item item:h.belongings)items.add(item);
        for(int i=0;i<indexes.length;i++){
            Item item=h.quickSlots().getItem(i);
            if(item!=null&&!h.quickSlots().isPlaceholder(i)){
                for(int j=0;j<items.size();j++)if(items.get(j)==item){indexes[i]=j;break;}
                if(indexes[i]<0)throw new IllegalStateException("Unowned quickslot");
                b.put("type_"+i,item.getClass().getName());
            }
        }
        h.quickSlots().storePlaceholders(b);b.put("positions",indexes);return b;
    }
    private static void restoreSlots(Hero h,Bundle b){
        QuickSlot quick=h.quickSlots();quick.reset();quick.restorePlaceholders(b);
        int[] indexes=b.getIntArray("positions");ArrayList<Item> items=new ArrayList<>();for(Item item:h.belongings)items.add(item);
        if(indexes==null||indexes.length!=QuickSlot.SIZE)throw new IllegalArgumentException("Invalid quickslot positions");
        for(int i=0;i<indexes.length;i++)if(indexes[i]>=0){
            if(indexes[i]>=items.size()||!items.get(indexes[i]).getClass().getName().equals(b.getString("type_"+i)))
                throw new IllegalArgumentException("Quickslot item changed");
            quick.setSlot(i,items.get(indexes[i]));
        }
    }
    public Bundle checkpoint(){
        if(failed||party!=CoopParty.active()||floor!=Dungeon.level||Actor.processing()
                || Dungeon.branch != (ordinaryTowerDiagnostic?TowerLevel.BRANCH:0))
            throw new IllegalStateException("Unsafe checkpoint boundary");
        party.validateWondrousReturnJournal(driver.journal().nextRevision()-1);
        int current=floorKey(Dungeon.depth,Dungeon.branch);
        requireAddress(floor,current,ordinaryTowerDiagnostic,chaosTowerDiagnostic,true);
        if(visitedFloors.get(current)!=floor)throw new IllegalStateException("Current floor address changed");
        for(Map.Entry<Integer,Level> entry:visitedFloors.entrySet())
            requireAddress(entry.getValue(),entry.getKey(),ordinaryTowerDiagnostic,chaosTowerDiagnostic,true);
        // Never replace the last valid room with a checkpoint containing
        // unscheduled runtime mobs (a native scene/actor boundary violation).
        for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:floor.mobs)
            if(Actor.findById(mob.id())!=mob)
                throw new IllegalStateException("Unregistered floor mob at checkpoint: "+mob.getClass().getSimpleName()+"#"+mob.id());
        long random=Random.coopBaseState();
        try {
        Bundle root=new Bundle();root.put("format",chaosTowerDiagnostic?3:ordinaryTowerDiagnostic?2:1);root.put("rng",random);root.put("game",Dungeon.coopGameBundle());
        Hero[] heroes=party.heroes();root.put("companion",heroes[1]);root.put("hp",new int[]{heroes[0].HP,heroes[1].HP});
        root.put("quick0",slots(heroes[0]));root.put("quick1",slots(heroes[1]));
        Bundle levels=new Bundle();
        for(Map.Entry<Integer,Level> e:new TreeMap<>(visitedFloors).entrySet())levels.put(Integer.toString(e.getKey()),e.getValue());
        root.put("levels",levels);root.put("party",party.checkpoint(visitedFloors));
        root.put("driver",driver.checkpoint());root.put("schedule",Actor.coopSchedule());
        return root;
        }finally{
            // Snapshot encoding must not consume live gameplay randomness.
            Random.restoreCoopBase(random);
        }
    }
    public static CoopGeneratedRun restore(Bundle root)throws IOException{
        return restoreInternal(root,false,false);
    }

    // Package-private: no production room loader or wire action enables this.
    static CoopGeneratedRun restoreOrdinaryTowerDiagnostic(Bundle root)throws IOException{
        return restoreInternal(root,true,false);
    }

    // Explicit separate local format. The ordinary migration diagnostic must
    // not accidentally admit the partially reviewed native Fury event pool.
    static CoopGeneratedRun restoreChaosTowerDiagnostic(Bundle root)throws IOException{
        return restoreInternal(root,true,true);
    }

    private static CoopGeneratedRun restoreInternal(Bundle root,boolean diagnostic,boolean chaos)throws IOException{
        if(Gdx.app!=null||Gdx.files==null||Dungeon.hero!=null||Dungeon.level!=null
                ||root.getInt("format")!=(chaos?3:diagnostic?2:1))
            throw new IOException("Invalid cooperative checkpoint format or JVM");
        try{
            Dungeon.restoreCoopGameBundle(root.getBundle("game"));
            Hero companion=(Hero)root.get("companion");
            if(Dungeon.hero==null||companion==null||!supported(Dungeon.hero.heroClass)||!supported(companion.heroClass)
                    ||Dungeon.branch!=(diagnostic?TowerLevel.BRANCH:0))
                throw new IllegalArgumentException("Invalid restored heroes or branch");
            companion.enableIndependentQuickSlots();
            int[] hp=root.getIntArray("hp");
            if(hp==null||hp.length!=2||hp[0]<0||hp[0]>Dungeon.hero.HT||hp[1]<0||hp[1]>companion.HT)
                throw new IllegalArgumentException("Invalid restored HP");
            // The single-player load penalty must not reapply on reconnect/restart.
            Dungeon.hero.HP=hp[0];companion.HP=hp[1];
            restoreSlots(Dungeon.hero,root.getBundle("quick0"));restoreSlots(companion,root.getBundle("quick1"));
            int currentDepth=Dungeon.depth,currentBranch=Dungeon.branch;
            int current=floorKey(currentDepth,currentBranch);
            Bundle levels=root.getBundle("levels");Map<Integer,Level> visited=new HashMap<>();
            for(String label:levels.getKeys()){
                int key=Integer.parseInt(label);
                if(!label.equals(Integer.toString(key))||key==0||key==Integer.MIN_VALUE
                        ||key<0&&!diagnostic)throw new IllegalArgumentException("Unexpected saved floor");
                int branch=key<0?TowerLevel.BRANCH:0,depth=Math.abs(key);
                if(floorKey(depth,branch)!=key)throw new IllegalArgumentException("Invalid saved floor address");
                if(key!=current){
                    Dungeon.depth=depth;Dungeon.branch=branch;
                    Level retained=(Level)levels.get(label);
                    requireAddress(retained,key,diagnostic,chaos,true);
                    if(visited.put(key,retained)!=null)throw new IllegalArgumentException("Duplicate retained floor");
                }
            }
            // Decoding a Level restores global targeted-cell warnings. Current floor must be decoded last,
            // with both depth and branch set to that floor's address.
            Dungeon.depth=currentDepth;Dungeon.branch=currentBranch;
            Level level=(Level)levels.get(Integer.toString(current));
            requireAddress(level,current,diagnostic,chaos,true);
            visited.put(current,level);
            Dungeon.installCoopRestoredLevel(level,companion);
            CoopParty party=CoopParty.restoreCheckpoint(level,Dungeon.hero,companion,root.getBundle("party"),root.getBundle("schedule"),visited);
            com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand.rebindCoopPresentation(party);
            if(chaos)party.enableChaosTowerDiagnostic();else if(diagnostic)party.enableOrdinaryTowerDiagnostic();
            CoopGeneratedRun run=new CoopGeneratedRun(level,party,visited,root.getBundle("driver"),diagnostic,chaos);
            if(!root.contains("rng"))throw new IllegalArgumentException("Missing saved RNG");
            Random.restoreCoopBase(root.getLong("rng"));
            return run;
        }catch(RuntimeException|Error failure){
            CoopParty p=CoopParty.active();if(p!=null)p.close();
            Actor.clear();Dungeon.hero=null;Dungeon.level=null;
            throw new IOException("Native cooperative checkpoint cannot be safely restored",failure);
        }
    }

    /** Disabled-capability factory retained for isolated actor regressions. */
    public static CoopGeneratedRun start(long seed, HeroClass first, HeroClass second) {
        return start(seed,first,second,false);
    }
    public static CoopGeneratedRun start(long seed,HeroClass first,HeroClass second,boolean hardcore){
        return startInternal(seed,first,second,false,false,hardcore);
    }
    /** Normal dedicated authority uses the fixed admitted mainline policy. */
    public static CoopGeneratedRun startProduction(long seed,HeroClass first,HeroClass second){
        return startProduction(seed,first,second,false);
    }
    public static CoopGeneratedRun startProduction(long seed,HeroClass first,HeroClass second,boolean hardcore){
        CoopGeneratedRun run=start(seed,first,second,hardcore);
        try{run.party.admitProductionUnblessed();return run;}
        catch(RuntimeException|Error e){run.close();throw e;}
    }
    /** Reject diagnostic/unknown origin before restoring or opening a listener.
     * Genuine old normal rooms pass ordinary restore validation first, then
     * acquire the same production policy without changing existing life states. */
    public static CoopGeneratedRun restoreProduction(Bundle root)throws IOException{
        CoopParty.requireProductionUnblessedOrigin(root.getBundle("party"));
        CoopGeneratedRun run=restore(root);
        try{run.party.requireProductionProgression();run.party.admitProductionUnblessed();return run;}
        catch(RuntimeException|Error e){run.close();throw e;}
    }

    // Package-private, explicit isolated test profile. Normal production start
    // and restore never grant the still-closed tower branch entry.
    static CoopGeneratedRun startOrdinaryTowerDiagnostic(long seed,HeroClass first,HeroClass second) {
        return startInternal(seed,first,second,true,false,false);
    }

    static CoopGeneratedRun startChaosTowerDiagnostic(long seed,HeroClass first,HeroClass second) {
        return startInternal(seed,first,second,true,true,false);
    }

    private static CoopGeneratedRun startInternal(long seed, HeroClass first, HeroClass second,boolean diagnostic,boolean chaos,boolean hardcore) {
        if (Gdx.app != null || Gdx.files == null || Dungeon.hero != null || Dungeon.level != null)
            throw new IllegalStateException("A fresh headless room is required");
        if (!supported(first) || !supported(second))
            throw new IllegalArgumentException("Unsupported native cooperative class");
        GamesInProgress.selectedClass = first;
        Dungeon.seed = seed;
        Dungeon.daily = Dungeon.dailyReplay = false;
        Dungeon.customSeedText = "";
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopKnowledge knowledge=
                new com.shatteredpixel.shatteredpixeldungeon.actors.CoopKnowledge(hardcore);
        try {
            try(com.shatteredpixel.shatteredpixeldungeon.actors.CoopKnowledge.Scope ignored=knowledge.seat(0)){
                Dungeon.init();
            }
            Random.initCoopBase();
            if(diagnostic){Dungeon.depth=1;Dungeon.branch=TowerLevel.BRANCH;}
            // The content generation profile remains the primary's. Initial
            // companion items do not consume a second global limited bag drop.
            Hero companion = new Hero();
            companion.enableIndependentQuickSlots();
            try(com.shatteredpixel.shatteredpixeldungeon.actors.CoopKnowledge.Scope ignored=knowledge.seat(1)){
                companion.live();
                HeroRandomizer.setupNewRun(companion, second);
                second.initHero(companion);
            }
            Level floor;
            try(com.shatteredpixel.shatteredpixeldungeon.actors.CoopKnowledge.Scope ignored=knowledge.seat(-1)){
                floor=CoopResourceBudget.generate(diagnostic?0:CoopResourceBudget.VERSION,Dungeon::newLevel);
            }
            requireAddress(floor,floorKey(Dungeon.depth,Dungeon.branch),diagnostic,chaos,false);
            Dungeon.installCoopInitialLevel(floor);
            companion.viewDistance = floor.viewDistance;
            int spawn = spawnBeside(floor, Dungeon.hero.pos);
            if (spawn < 0) throw new IllegalStateException("Generated entrance has no safe companion cell");
            CoopParty party = CoopParty.attach(floor, Dungeon.hero, companion, spawn,hardcore,knowledge);
            if(chaos)party.enableChaosTowerDiagnostic();else if(diagnostic)party.enableOrdinaryTowerDiagnostic();else party.enableNewResourceBudget();
            return new CoopGeneratedRun(floor, party, diagnostic,chaos);
        } catch (RuntimeException | Error error) {
            Actor.clear();
            Dungeon.hero = null;
            Dungeon.level = null;
            throw error;
        }
    }

    private void transitionTo(LevelTransition transition) {
        if (failed || party != CoopParty.active()
                || Dungeon.branch != (ordinaryTowerDiagnostic?TowerLevel.BRANCH:0)
                || floor != Dungeon.level || transition != party.votedTransition())
            throw new IllegalStateException("Invalid cooperative run transition");
        migrate(transition,-1);
    }

    private void fallTo(int cell){
        if(failed||ordinaryTowerDiagnostic||party!=CoopParty.active()||floor!=Dungeon.level||cell<0||cell!=party.votedFallCell())
            throw new IllegalStateException("Invalid cooperative fall");
        migrate(null,cell);
    }

    private boolean canWondrousReturnTo(int target){
        return !failed&&!ordinaryTowerDiagnostic&&Dungeon.branch==0&&target>=Math.max(1,Dungeon.depth-10)&&target<Dungeon.depth
                &&Dungeon.levelHasBeenGenerated(target,0)&&wondrousReturnArrival(visitedFloors.get(target))!=null;
    }
    /** Pure retained shard inspection, never the active source global map.
     * Return native entrance plus the first safe adjacent peer tile, or null.
     * Unreviewed active telegraphs fail the exact selected destination without
     * rerolling. No item, actor, geometry or RNG is modified. */
    public static int[] wondrousReturnArrival(Level destination){
        if(destination==null||destination.locked||destination instanceof TowerLevel
                ||destination instanceof com.shatteredpixel.shatteredpixeldungeon.levels.SurfaceTownLevel
                ||destination instanceof com.shatteredpixel.shatteredpixeldungeon.levels.LastLevel)return null;
        if(!(destination instanceof com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel)
                &&!(destination instanceof com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel)
                &&!(destination instanceof com.shatteredpixel.shatteredpixeldungeon.levels.PrisonNewBossLevel)
                &&!(destination instanceof com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel)
                &&!(destination instanceof com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel)
                &&!(destination instanceof com.shatteredpixel.shatteredpixeldungeon.levels.HuntressBossLevel))return null;
        LevelTransition entrance=destination.getTransition((LevelTransition.Type)null);
        if(entrance==null||!safeWondrousReturnCell(destination,entrance.cell(),true))return null;
        for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:destination.mobs)
            if(mob.isAlive()&&(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Eye
                    &&((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Eye)mob).beamCharged
                    ||mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RipperDemon
                    &&((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RipperDemon)mob).coopHasPendingLeap()
                    ||mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer
                    &&((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer)mob).coopSummoningCell()>=0))return null;
        // No live fuse is legal on a retained shard. Fail closed, not an
        // exception from a pure Crown aim preview.
        for(com.shatteredpixel.shatteredpixeldungeon.items.Heap heap:destination.heaps.valueList())
            for(Item item:heap.items)if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb
                    &&((com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)item).fuse!=null)return null;
        int pos=entrance.cell(),w=destination.width();
        for(int delta:new int[]{-w-1,-w,-w+1,-1,1,w-1,w,w+1}){
            int n=pos+delta;if(destination.insideMap(n)&&destination.adjacent(n,pos)&&safeWondrousReturnCell(destination,n,false))
                return new int[]{pos,n};
        }
        return null;
    }
    private static boolean safeWondrousReturnCell(Level floor,int c,boolean entrance){
        if(c<0||c>=floor.length()||!floor.insideMap(c)||floor.invalidHeroPos(c)||!floor.passable[c]||floor.pit[c]
                ||floor.solid[c]||floor.traps.get(c)!=null||floor.plants.get(c)!=null||floor.findMob(c)!=null
                ||!entrance&&floor.getTransition(c)!=null)return false;
        for(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob blob:floor.blobs.values())
            if(blob.cur!=null&&(c>=blob.cur.length||blob.cur[c]>0))return false;
        return true;
    }
    private void wondrousReturnTo(CoopWondrousReturn.Offer offer,CoopActorInputs.Intent choice){
        if(offer==null||offer!=party.wondrousReturnOffer()||floor!=Dungeon.level||party!=CoopParty.active()
                ||!canWondrousReturnTo(offer.targetDepth))throw new IllegalStateException("Invalid cooperative curse return");
        migrate(null,-1,offer,choice);
    }
    private void migrate(LevelTransition transition,int fallCell){migrate(transition,fallCell,null,null);}
    private void migrate(LevelTransition transition,int fallCell,CoopWondrousReturn.Offer returnOffer,CoopActorInputs.Intent returnChoice){
        boolean returning=returnOffer!=null;
        boolean falling=fallCell>=0;
        boolean weakFloor=falling&&floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel
                &&((com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel)floor).room(fallCell)
                    instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.WeakFloorRoom;
        final int sourceDepth=Dungeon.depth,sourceBranch=Dungeon.branch;
        final int nextDepth=returning?returnOffer.targetDepth:falling?Dungeon.fallDepthForLocation(sourceDepth,sourceBranch):transition.destDepth;
        final int nextBranch=returning?sourceBranch:falling?0:transition.destBranch;
        final int nextKey=floorKey(nextDepth,nextBranch);
        Level destination = visitedFloors.get(nextKey);
        int[] returnArrival=returning?wondrousReturnArrival(destination):null;
        if(returning&&returnArrival==null)throw new IllegalStateException("Missing retained native return entrance");
        com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass shopGlass=
                destination==null?party.shopHourglass():null;
        try {
            // Preserve floor-owned native objects and their local deadlines in
            // this JVM. No legacy single-hero disk save is called.
            if(falling){
                if(weakFloor)com.shatteredpixel.shatteredpixeldungeon.journal.Notes.remove(com.shatteredpixel.shatteredpixeldungeon.journal.Notes.Landmark.DISTANT_WELL);
                party.leaveForFall(fallCell);
            }else if(returning)party.leaveForWondrousReturn(returnOffer,returnChoice);
            else party.leaveForTransition(transition);
            Dungeon.depth = nextDepth;
            Dungeon.branch = nextBranch;
            if (destination == null){
                if(returning)throw new IllegalStateException("Curse return cannot generate a new floor");
                destination=CoopResourceBudget.generate(party.resourceBudgetVersion(),shopGlass,Dungeon::newLevel);
                requireAddress(destination,nextKey,ordinaryTowerDiagnostic,chaosTowerDiagnostic,false);
                // Count only stock actually present on the accepted generated
                // floor. Failed layout attempts never alter the real quota.
                int bags=0;
                for(com.shatteredpixel.shatteredpixeldungeon.items.Heap heap:destination.heaps.valueList())
                    if(heap.type==com.shatteredpixel.shatteredpixeldungeon.items.Heap.Type.FOR_SALE)
                        for(Item item:heap.items)if(item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass.sandBag.class)bags+=item.quantity();
                if(bags>0){
                    if(shopGlass==null||shopGlass.sandBags+bags>5)throw new IllegalStateException("Invalid actual sandbag stock");
                    shopGlass.sandBags+=bags;
                }
            }
            requireAddress(destination,nextKey,ordinaryTowerDiagnostic,chaosTowerDiagnostic,false);
            int pos=-1,companionCell=-1;
            if(returning){
                int[] confirmed=wondrousReturnArrival(destination);
                if(!Arrays.equals(returnArrival,confirmed))throw new IllegalStateException("Retained native return arrival changed");
                // Native returnPos=-1 places the true caster at the entrance,
                // even when authority's legacy Dungeon.hero is the other seat.
                pos=returnOffer.ownerSlot==0?returnArrival[0]:returnArrival[1];
                companionCell=returnOffer.ownerSlot==0?returnArrival[1]:returnArrival[0];
                Dungeon.installCoopLevel(destination,pos);
                if(Actor.findChar(companionCell)!=null||destination.invalidHeroPos(companionCell))
                    throw new IllegalStateException("Native return peer arrival changed");
            }else if(falling){
                // Use the original random landing, including PitRoom for a
                // WeakFloor jump. Resample until both have safe adjacent ground.
                for(int tries=0;tries<256;tries++){
                    int candidate=destination.fallCell(weakFloor);
                    if(!safeFallCell(destination,candidate))continue;
                    int other=party.bothActive()?fallBeside(destination,candidate):candidate;
                    if(other<0)continue;
                    pos=candidate;companionCell=other;break;
                }
                if(pos<0)throw new IllegalStateException("No safe cooperative native fall arrival");
                Dungeon.installCoopLevel(destination,pos);
            }else{
                LevelTransition arrival=null;
                for(LevelTransition t:destination.transitions)if(t.type==transition.destType
                        &&(!ordinaryTowerDiagnostic||t.destDepth==sourceDepth&&t.destBranch==sourceBranch
                           &&t.destType==transition.type)){arrival=t;break;}
                if(arrival==null)throw new IllegalStateException("No reciprocal destination stair at "+nextDepth);
                pos=arrival.cell();
                Dungeon.installCoopLevel(destination,pos);
                companionCell=party.bothActive()?spawnBeside(destination,pos):pos;
                if(companionCell<0)throw new IllegalStateException("No safe adjacent arrival");
            }
            party.arriveOnFloor(destination, companionCell);
            if(falling)for(int slot=0;slot<2;slot++)if(party.life(slot)==CoopParty.Life.ACTIVE)
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(party.heroes()[slot],
                        com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm.Falling.class);
            floor = destination;
            visitedFloors.put(nextKey, destination);
            if(returning)party.finishWondrousReturn(returnOffer,returnChoice);
            driver = new CoopFloorDriver(party, this::transitionTo,this::fallTo,this::wondrousReturnTo,null);
        } catch (RuntimeException | Error failure) {
            failed = true;
            throw failure; // no retry of a partially completed native transition
        }
    }

    private static boolean safeFallCell(Level floor,int cell){
        return cell>=0&&cell<floor.length()&&floor.insideMap(cell)&&floor.passable[cell]&&!floor.solid[cell]&&!floor.pit[cell]
                &&floor.traps.get(cell)==null&&floor.findMob(cell)==null&&floor.getTransition(cell)==null;
    }
    private static int fallBeside(Level floor,int primary){
        for(int offset:PathFinder.NEIGHBOURS8){
            int cell=primary+offset;
            if(!safeFallCell(floor,cell))continue;
            if(floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel){
                com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel regular=(com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel)floor;
                if(regular.room(primary) instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.PitRoom
                        &&regular.room(cell)!=regular.room(primary))continue;
            }
            return cell;
        }
        return -1;
    }

    private static boolean supported(HeroClass type) {
        return type == HeroClass.WARRIOR || type == HeroClass.MAGE || type==HeroClass.HUNTRESS || type==HeroClass.ROGUE || type==HeroClass.DUELIST || type==HeroClass.CLERIC || type==HeroClass.FREEMAN || type==HeroClass.FRIAR || type==HeroClass.PRINCESS || type==HeroClass.DM400 || type==HeroClass.NINJA;
    }

    private static int spawnBeside(Level floor, int primary) {
        for (int offset : PathFinder.NEIGHBOURS8) {
            int cell = primary + offset;
            if (floor.insideMap(cell) && floor.passable[cell] && !floor.pit[cell]
                    && floor.traps.get(cell) == null && floor.getTransition(cell) == null
                    && Actor.findChar(cell) == null) return cell;
        }
        return -1; // don't silently place a hero in a remote room or on unsafe terrain
    }

    @Override public void close() {
        if (CoopParty.active() != party && !failed) return;
        if (CoopParty.active() == party) party.close();
        Actor.clear();
        Dungeon.hero = null;
        Dungeon.level = null;
    }
}
