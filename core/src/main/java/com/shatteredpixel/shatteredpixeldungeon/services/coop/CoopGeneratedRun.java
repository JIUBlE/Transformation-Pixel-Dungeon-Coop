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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroRandomizer;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import java.util.HashMap;
import java.util.Map;
import com.watabou.utils.PathFinder;

/** Local mainline run, with real seeded floors and independent character creation.
 * Restricted class selection until every class's global effects are ported. */
public final class CoopGeneratedRun implements AutoCloseable {
    public Level floor;
    public final CoopParty party;
    public CoopFloorDriver driver;
    private final Map<Integer, Level> visitedFloors = new HashMap<>();
    private boolean failed;

    private CoopGeneratedRun(Level floor, CoopParty party) {
        this.floor = floor;
        this.party = party;
        visitedFloors.put(Dungeon.depth, floor);
        this.driver = new CoopFloorDriver(party, this::transitionTo,this::fallTo,null);
    }

    private CoopGeneratedRun(Level floor, CoopParty party,Map<Integer,Level> visited,Bundle saved){
        this.floor=floor;this.party=party;visitedFloors.putAll(visited);
        this.driver=new CoopFloorDriver(party,this::transitionTo,this::fallTo,saved);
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
        if(failed||party!=CoopParty.active()||floor!=Dungeon.level||Dungeon.branch!=0||Actor.processing())
            throw new IllegalStateException("Unsafe checkpoint boundary");
        // Never replace the last valid room with a checkpoint containing
        // unscheduled runtime mobs (a native scene/actor boundary violation).
        for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:floor.mobs)
            if(Actor.findById(mob.id())!=mob)
                throw new IllegalStateException("Unregistered floor mob at checkpoint: "+mob.getClass().getSimpleName()+"#"+mob.id());
        long random=Random.coopBaseState();
        try {
        Bundle root=new Bundle();root.put("format",1);root.put("rng",random);root.put("game",Dungeon.coopGameBundle());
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
    // Item bundle decoding precedes installing CoopParty. Expose only this
    // synchronous authority boundary, never a solo restore or mutable owner.
    private static boolean restoringCheckpoint;
    public static boolean restoringCheckpoint(){return restoringCheckpoint;}
    public static CoopGeneratedRun restore(Bundle root)throws IOException{
        return restore(root,false);
    }
    static CoopGeneratedRun restoreVisionDiagnostic(Bundle root)throws IOException{return restore(root,true);}
    private static CoopGeneratedRun restore(Bundle root,boolean visionDiagnostic)throws IOException{
        // No ordinary server restores an unreleased private policy.
        if(root==null||Gdx.app!=null||Gdx.files==null||Dungeon.hero!=null||Dungeon.level!=null||root.getInt("format")!=1||restoringCheckpoint)
            throw new IOException("Invalid cooperative checkpoint format or JVM");
        if(!root.contains("party"))throw new IOException("Missing cooperative party");
        if(root.getBundle("party").getBoolean("private_vision")&&!visionDiagnostic)
            throw new IOException("Private vision not admitted");
        restoringCheckpoint=true;
        try{
            Dungeon.restoreCoopGameBundle(root.getBundle("game"));
            Hero companion=(Hero)root.get("companion");
            if(Dungeon.hero==null||companion==null||!supported(Dungeon.hero.heroClass)||!supported(companion.heroClass)
                    ||!supportedRestoredSpecialization(Dungeon.hero)||!supportedRestoredSpecialization(companion)||Dungeon.branch!=0)
                throw new IllegalArgumentException("Invalid restored heroes or branch");
            companion.enableIndependentQuickSlots();
            int[] hp=root.getIntArray("hp");
            if(hp==null||hp.length!=2||hp[0]<0||hp[0]>Dungeon.hero.HT||hp[1]<0||hp[1]>companion.HT)
                throw new IllegalArgumentException("Invalid restored HP");
            // The single-player load penalty must not reapply on reconnect/restart.
            Dungeon.hero.HP=hp[0];companion.HP=hp[1];
            restoreSlots(Dungeon.hero,root.getBundle("quick0"));restoreSlots(companion,root.getBundle("quick1"));
            int current=Dungeon.depth;
            Bundle levels=root.getBundle("levels");Map<Integer,Level> visited=new HashMap<>();
            for(String key:levels.getKeys()){
                int depth=Integer.parseInt(key);
                if(depth<1||depth>26)throw new IllegalArgumentException("Unexpected saved floor");
                if(depth!=current){
                    Dungeon.depth=depth;Level level=(Level)levels.get(key);
                    if(level==null)throw new IllegalArgumentException("Missing retained floor");
                    visited.put(depth,level);
                }
            }
            // Decoding a Level restores global targeted-cell warnings. Current floor must be decoded last.
            Dungeon.depth=current;Level level=(Level)levels.get(Integer.toString(current));
            if(level==null)throw new IllegalArgumentException("Missing current floor");
            visited.put(current,level);
            Dungeon.installCoopRestoredLevel(level,companion);
            CoopParty party=CoopParty.restoreCheckpoint(level,Dungeon.hero,companion,root.getBundle("party"),root.getBundle("schedule"),visited);
            CoopGeneratedRun run=new CoopGeneratedRun(level,party,visited,root.getBundle("driver"));
            if(!root.contains("rng"))throw new IllegalArgumentException("Missing saved RNG");
            Random.restoreCoopBase(root.getLong("rng"));
            return run;
        }catch(RuntimeException|Error failure){
            CoopParty p=CoopParty.active();if(p!=null)p.close();
            Actor.clear();Dungeon.hero=null;Dungeon.level=null;
            throw new IOException("Native cooperative checkpoint cannot be safely restored",failure);
        }finally{restoringCheckpoint=false;}
    }

    public static CoopGeneratedRun start(long seed, HeroClass first, HeroClass second) {
        return start(seed,first,second,false);
    }
    static CoopGeneratedRun startVisionDiagnostic(long seed,HeroClass first,HeroClass second){
        return start(seed,first,second,true);
    }
    private static CoopGeneratedRun start(long seed, HeroClass first, HeroClass second,boolean privateVision) {
        if (Gdx.app != null || Gdx.files == null || Dungeon.hero != null || Dungeon.level != null)
            throw new IllegalStateException("A fresh headless room is required");
        if (!supported(first) || !supported(second))
            throw new IllegalArgumentException("Unsupported native cooperative class");
        GamesInProgress.selectedClass = first;
        Dungeon.seed = seed;
        Dungeon.daily = Dungeon.dailyReplay = false;
        Dungeon.customSeedText = "";
        try {
            Dungeon.init();
            Random.initCoopBase();
            // The content generation profile remains the primary's. Initial
            // companion items do not consume a second global limited bag drop.
            Hero companion = new Hero();
            companion.enableIndependentQuickSlots();
            companion.live();
            HeroRandomizer.setupNewRun(companion, second);
            second.initHero(companion);
            Level floor = CoopResourceBudget.generate(CoopResourceBudget.VERSION,Dungeon::newLevel);
            Dungeon.installCoopInitialLevel(floor);
            companion.viewDistance = floor.viewDistance;
            int spawn = spawnBeside(floor, Dungeon.hero.pos);
            if (spawn < 0) throw new IllegalStateException("Generated entrance has no safe companion cell");
            CoopParty party = CoopParty.attach(floor, Dungeon.hero, companion, spawn,privateVision);
            party.enableNewResourceBudget();
            return new CoopGeneratedRun(floor, party);
        } catch (RuntimeException | Error error) {
            Actor.clear();
            Dungeon.hero = null;
            Dungeon.level = null;
            throw error;
        }
    }

    private void transitionTo(LevelTransition transition) {
        if (failed || party != CoopParty.active() || Dungeon.branch != 0
                || floor != Dungeon.level || transition != party.votedTransition())
            throw new IllegalStateException("Invalid cooperative run transition");
        migrate(transition,-1);
    }

    private void fallTo(int cell){
        if(failed||party!=CoopParty.active()||floor!=Dungeon.level||cell<0||cell!=party.votedFallCell())
            throw new IllegalStateException("Invalid cooperative fall");
        migrate(null,cell);
    }

    /** The native GameScene processes the physical pending level events
     * after arrival. The cooperative authority has no local GameScene.
     * Preserve that original ordinary-drop and reviewed passive shatter
     * behavior; unaudited special arrivals remain in the real queue. */
    private static void deliverChasmItems(Level destination){
        final int key=Dungeon.droppedItemsKeyForLocation(Dungeon.depth,Dungeon.branch);
        ArrayList<Item> pending=Dungeon.droppedItems.get(key);
        if(pending==null||pending.isEmpty())return;
        Dungeon.droppedItems.remove(key);
        ArrayList<Item> deferred=new ArrayList<>();
        for(Item item:pending){
            com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion bottle=
                    item instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion
                    &&!(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength)
                    ?(com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion)item:null;
            com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed seed=
                    item instanceof com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed
                    &&!Dungeon.isChallenged(com.shatteredpixel.shatteredpixeldungeon.Challenges.NO_HERBALISM)
                    ?(com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed)item:null;
            com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb spider=
                    item instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar.Spider
                    ?(com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)item:null;
            boolean special=bottle!=null&&!bottle.coopChasmShatterAllowed()
                    ||seed!=null&&!seed.coopChasmPlantAllowed()
                    ||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.Honeypot
                        &&item.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.Honeypot.class
                    ||spider!=null&&!spider.coopPendingChasmSpider()
                    ||com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack.isCoopMarker(item);
            if(special){deferred.add(item);continue;}
            // Native original random destination, Huntress arena exception,
            // and entrance fallback; no reroll or hidden-content probing.
            int pos=destination instanceof com.shatteredpixel.shatteredpixeldungeon.levels.HuntressBossLevel
                    ?destination.safeArrivalCell(null):destination.randomRespawnCell(null);
            if(pos==-1)pos=destination.entrance();
            if(bottle!=null){
                if(bottle.coopChasmShatterAllowed(pos))bottle.shatterForCoopChasmArrival(pos);
                else deferred.add(item);
            }
            else if(seed!=null)destination.plant(seed,pos);
            else if(spider!=null){if(!spider.deliverCoopChasmSpider(pos))deferred.add(item);}
            else if(item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.Honeypot.class)
                ((com.shatteredpixel.shatteredpixeldungeon.items.Honeypot)item).shatterForCoopChasmArrival(pos);
            else destination.drop(item,pos);
        }
        if(!deferred.isEmpty()){
            // A native drop may itself have queued another fall. Preserve
            // previously retained identities in order before that new work.
            ArrayList<Item> newFalls=Dungeon.droppedItems.get(key);
            if(newFalls!=null)deferred.addAll(newFalls);
            Dungeon.droppedItems.put(key,deferred);
        }
    }

    private void migrate(LevelTransition transition,int fallCell){
        boolean falling=fallCell>=0;
        boolean weakFloor=falling&&floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel
                &&((com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel)floor).room(fallCell)
                    instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.WeakFloorRoom;
        final int nextDepth=falling?Dungeon.fallDepthForLocation(Dungeon.depth,Dungeon.branch):transition.destDepth;
        Level destination = visitedFloors.get(nextDepth);
        com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass shopGlass=
                destination==null?party.shopHourglass():null;
        try {
            // Preserve floor-owned native objects and their local deadlines in
            // this JVM. No legacy single-hero disk save is called.
            if(falling){
                if(weakFloor)com.shatteredpixel.shatteredpixeldungeon.journal.Notes.remove(com.shatteredpixel.shatteredpixeldungeon.journal.Notes.Landmark.DISTANT_WELL);
                party.leaveForFall(fallCell);
            }else party.leaveForTransition(transition);
            Dungeon.depth = nextDepth;
            Dungeon.branch = falling?0:transition.destBranch;
            if (destination == null){
                destination=CoopResourceBudget.generate(party.resourceBudgetVersion(),shopGlass,party,Dungeon::newLevel);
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
            int pos=-1,companionCell=-1;
            if(falling){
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
                for(LevelTransition t:destination.transitions)if(t.type==transition.destType){arrival=t;break;}
                if(arrival==null)throw new IllegalStateException("No reciprocal destination stair at "+nextDepth);
                pos=arrival.cell();
                Dungeon.installCoopLevel(destination,pos);
                companionCell=party.bothActive()?spawnBeside(destination,pos):pos;
                if(companionCell<0)throw new IllegalStateException("No safe adjacent arrival");
            }
            party.arriveOnFloor(destination, companionCell);
            deliverChasmItems(destination);
            if(falling)for(int slot=0;slot<2;slot++)if(party.life(slot)==CoopParty.Life.ACTIVE)
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(party.heroes()[slot],
                        com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm.Falling.class);
            floor = destination;
            visitedFloors.put(nextDepth, destination);
            driver = new CoopFloorDriver(party, this::transitionTo,this::fallTo,null);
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

    private static boolean supportedRestoredSpecialization(Hero hero){
        // Base Rat King is separate from KING, whose native is() matches
        // every prior specialization. Never load that unported mixed runtime.
        if(hero.heroClass==HeroClass.RATKING)return hero.subClass==HeroSubClass.NONE;
        if(hero.heroClass==HeroClass.NINJA)
            return (hero.subClass==HeroSubClass.NONE||hero.subClass==HeroSubClass.TATTEKI_NINJA)
                    &&(hero.armorAbility==null||(CoopParty.portedArmorAbility(hero.armorAbility)
                    &&(hero.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.OneSword
                    ||hero.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy
                    ||hero.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar)));
        // Admit only the actual verified native Slime mastery and crown paths.
        // Imported unaudited ReclaimTrap talent ranks must not enter a live room.
        if(hero.heroClass==HeroClass.SLIMEGIRL)
            return (hero.subClass==HeroSubClass.NONE||hero.subClass==HeroSubClass.WATERSLIME||hero.subClass==HeroSubClass.DARKSLIME)
                    &&hero.rawTalentPoints(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.NEW_TRAP)==0
                    &&(hero.armorAbility==null||hero.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.SpringSpell
                    ||hero.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.MadSlime
                    ||hero.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.RapidWaterfall);
        return hero.subClass!=HeroSubClass.KING&&hero.subClass!=HeroSubClass.NINJA_MASTER;
    }

    private static boolean supported(HeroClass type) {
        return type == HeroClass.WARRIOR || type == HeroClass.MAGE || type==HeroClass.HUNTRESS || type==HeroClass.ROGUE || type==HeroClass.DUELIST || type==HeroClass.CLERIC || type==HeroClass.FREEMAN || type==HeroClass.FRIAR || type==HeroClass.PRINCESS || type==HeroClass.DM400 || type==HeroClass.RATKING || type==HeroClass.NINJA || type==HeroClass.SLIMEGIRL;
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
