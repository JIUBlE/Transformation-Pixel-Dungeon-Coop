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
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesLevel;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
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
        visitedFloors.put(floorKey(Dungeon.depth,Dungeon.branch), floor);
        this.driver = new CoopFloorDriver(party, this::transitionTo,this::fallTo,null);
    }

    private CoopGeneratedRun(Level floor, CoopParty party,Map<Integer,Level> visited,Bundle saved){
        this.floor=floor;this.party=party;visitedFloors.putAll(visited);
        this.driver=new CoopFloorDriver(party,this::transitionTo,this::fallTo,saved);
    }

    // Mainline keys are unchanged for legacy saves. Native mine and original
    // Caves map at the same depth are different game-world addresses.
    private static boolean miningAddress(int depth,int branch){
        return branch==1&&depth>=12&&depth<=14;
    }
    private static int floorKey(int depth,int branch){
        if(depth>=1&&depth<=26&&branch==0)return depth;
        if(miningAddress(depth,branch))return 1000+depth;
        throw new IllegalArgumentException("Unsupported cooperative floor address");
    }
    private static int keyDepth(int key){return key%1000;}
    private static int keyBranch(int key){return key/1000;}
    private static boolean supportedFloor(Level level,int key){
        return level!=null&&(keyBranch(key)==0?!(level instanceof MiningLevel):level.getClass()==MiningLevel.class);
    }
    private static LevelTransition reciprocal(Level destination,LevelTransition source,int fromDepth,int fromBranch){
        LevelTransition result=null;
        for(LevelTransition t:destination.transitions){
            if(t.type!=source.destType)continue;
            if(source.destBranch!=fromBranch&&(t.destDepth!=fromDepth||t.destBranch!=fromBranch||t.destType!=source.type))
                continue;
            if(result!=null&&source.destBranch!=fromBranch)
                throw new IllegalStateException("Ambiguous reciprocal mine stair");
            result=t;
            if(source.destBranch==fromBranch)break;
        }
        if(result==null)throw new IllegalStateException("Missing reciprocal destination stair");
        return result;
    }
    private static void validateMiningFloors(Map<Integer,Level> visited,int activeKey,boolean miningDiagnostic){
        int miningFloors=0;
        for(Map.Entry<Integer,Level> e:visited.entrySet()){
            int key=e.getKey();
            if(key!=floorKey(keyDepth(key),keyBranch(key))||!supportedFloor(e.getValue(),key))
                throw new IllegalArgumentException("Invalid saved floor identity");
            if(keyBranch(key)==0)continue;
            if(!miningDiagnostic||++miningFloors!=1||!Blacksmith.Quest.given()||!Blacksmith.Quest.started())
                throw new IllegalArgumentException("Unexpected retained mining floor");
            int depth=keyDepth(key);
            Level main=visited.get(depth),mine=e.getValue();
            if(main==null||main.getClass()!=CavesLevel.class)
                throw new IllegalArgumentException("Missing original caves floor");
            LevelTransition entry=null;
            for(LevelTransition t:main.transitions)if(t.type==LevelTransition.Type.BRANCH_EXIT&&t.destDepth==depth
                    &&t.destBranch==1&&t.destType==LevelTransition.Type.BRANCH_ENTRANCE){
                if(entry!=null)throw new IllegalArgumentException("Ambiguous mine entrance");
                entry=t;
            }
            if(entry==null)throw new IllegalArgumentException("Missing mine entrance");
            reciprocal(mine,entry,depth,0);
            if((key==activeKey)==Blacksmith.Quest.completed())
                throw new IllegalArgumentException("Invalid mining quest phase");
        }
        if(keyBranch(activeKey)!=0&&miningFloors!=1)
            throw new IllegalArgumentException("Missing active mining floor");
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
                ||Dungeon.branch!=0&&(!party.miningDiagnostic()||!miningAddress(Dungeon.depth,Dungeon.branch)))
            throw new IllegalStateException("Unsafe checkpoint boundary");
        // Never replace the last valid room with a checkpoint containing
        // unscheduled runtime mobs (a native scene/actor boundary violation).
        for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:floor.mobs)
            if(Actor.findById(mob.id())!=mob)
                throw new IllegalStateException("Unregistered floor mob at checkpoint: "+mob.getClass().getSimpleName()+"#"+mob.id());
        validateMiningFloors(visitedFloors,floorKey(Dungeon.depth,Dungeon.branch),party.miningDiagnostic());
        long random=Random.coopBaseState();
        try {
        Bundle root=new Bundle();root.put("format",1);root.put("rng",random);root.put("game",Dungeon.coopGameBundle());
        if(party.miningDiagnostic())root.put("diagnostic_mining",true);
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
        return restore(root,false,false);
    }
    static CoopGeneratedRun restoreVisionDiagnostic(Bundle root)throws IOException{return restore(root,true,false);}
    /** Deliberate authority test path, never used by normal room restore. */
    public static CoopGeneratedRun restoreMiningDiagnostic(Bundle root)throws IOException{return restore(root,false,true);}
    private static CoopGeneratedRun restore(Bundle root,boolean visionDiagnostic,boolean miningDiagnostic)throws IOException{
        // No ordinary server restores an unreleased private policy.
        if(root==null||Gdx.app!=null||Gdx.files==null||Dungeon.hero!=null||Dungeon.level!=null||root.getInt("format")!=1||restoringCheckpoint)
            throw new IOException("Invalid cooperative checkpoint format or JVM");
        if(!root.contains("party"))throw new IOException("Missing cooperative party");
        if(root.getBoolean("diagnostic_mining")!=miningDiagnostic)
            throw new IOException("Mining diagnostic not admitted");
        if(root.getBundle("party").getBoolean("private_vision")&&!visionDiagnostic)
            throw new IOException("Private vision not admitted");
        restoringCheckpoint=true;
        try{
            Dungeon.restoreCoopGameBundle(root.getBundle("game"));
            Hero companion=(Hero)root.get("companion");
            if(Dungeon.hero==null||companion==null||!supported(Dungeon.hero.heroClass)||!supported(companion.heroClass)
                    ||!supportedRestoredSpecialization(Dungeon.hero)||!supportedRestoredSpecialization(companion)
                    ||Dungeon.branch!=0&&(!miningDiagnostic||!miningAddress(Dungeon.depth,Dungeon.branch)))
                throw new IllegalArgumentException("Invalid restored heroes or branch");
            companion.enableIndependentQuickSlots();
            int[] hp=root.getIntArray("hp");
            if(hp==null||hp.length!=2||hp[0]<0||hp[0]>Dungeon.hero.HT||hp[1]<0||hp[1]>companion.HT)
                throw new IllegalArgumentException("Invalid restored HP");
            // The single-player load penalty must not reapply on reconnect/restart.
            Dungeon.hero.HP=hp[0];companion.HP=hp[1];
            restoreSlots(Dungeon.hero,root.getBundle("quick0"));restoreSlots(companion,root.getBundle("quick1"));
            int current=floorKey(Dungeon.depth,Dungeon.branch);
            Bundle levels=root.getBundle("levels");Map<Integer,Level> visited=new HashMap<>();
            for(String key:levels.getKeys()){
                int address=Integer.parseInt(key),depth=keyDepth(address),branch=keyBranch(address);
                if(!key.equals(Integer.toString(address))||address!=floorKey(depth,branch)||branch!=0&&!miningDiagnostic)
                    throw new IllegalArgumentException("Unexpected saved floor");
                if(address!=current){
                    Dungeon.depth=depth;Dungeon.branch=branch;Level retained=(Level)levels.get(key);
                    if(!supportedFloor(retained,address))throw new IllegalArgumentException("Invalid retained floor");
                    visited.put(address,retained);
                }
            }
            // Decoding a Level restores global targeted-cell warnings. Current floor last.
            Dungeon.depth=keyDepth(current);Dungeon.branch=keyBranch(current);
            Level level=(Level)levels.get(Integer.toString(current));
            if(!supportedFloor(level,current))throw new IllegalArgumentException("Missing current floor");
            visited.put(current,level);
            validateMiningFloors(visited,current,miningDiagnostic);
            Dungeon.installCoopRestoredLevel(level,companion);
            CoopParty party=CoopParty.restoreCheckpoint(level,Dungeon.hero,companion,root.getBundle("party"),root.getBundle("schedule"),visited);
            if(miningDiagnostic)party.enableMiningDiagnostic();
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
        return start(seed,first,second,false,1,false);
    }
    static CoopGeneratedRun startVisionDiagnostic(long seed,HeroClass first,HeroClass second){
        return start(seed,first,second,true,1,false);
    }
    public static CoopGeneratedRun startMiningDiagnostic(long seed,HeroClass first,HeroClass second,int depth){
        return startMiningDiagnostic(seed,first,second,depth,false);
    }
    public static CoopGeneratedRun startMiningDiagnostic(long seed,HeroClass first,HeroClass second,int depth,boolean privateVision){
        if(!miningAddress(depth,1))throw new IllegalArgumentException("Invalid mining diagnostic seed depth");
        return start(seed,first,second,privateVision,depth,true);
    }
    private static CoopGeneratedRun start(long seed, HeroClass first, HeroClass second,boolean privateVision,int initialDepth,boolean miningDiagnostic) {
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
            if(miningDiagnostic)Dungeon.depth=initialDepth;
            Random.initCoopBase();
            // The content generation profile remains the primary's. Initial
            // companion items do not consume a second global limited bag drop.
            Hero companion = new Hero();
            companion.enableIndependentQuickSlots();
            companion.live();
            HeroRandomizer.setupNewRun(companion, second);
            second.initHero(companion);
            // Direct-depth diagnostic fixtures never pretend to have obtained the
            // D1 team-resource ledger. Normal actual runs retain their original budget.
            Level floor = CoopResourceBudget.generate(miningDiagnostic?0:CoopResourceBudget.VERSION,Dungeon::newLevel);
            Dungeon.installCoopInitialLevel(floor);
            companion.viewDistance = floor.viewDistance;
            int spawn = spawnBeside(floor, Dungeon.hero.pos);
            if (spawn < 0) throw new IllegalStateException("Generated entrance has no safe companion cell");
            CoopParty party = CoopParty.attach(floor, Dungeon.hero, companion, spawn,privateVision);
            if(miningDiagnostic)party.enableMiningDiagnostic();
            else party.enableNewResourceBudget();
            return new CoopGeneratedRun(floor, party);
        } catch (RuntimeException | Error error) {
            Actor.clear();
            Dungeon.hero = null;
            Dungeon.level = null;
            throw error;
        }
    }

    private void transitionTo(LevelTransition transition) {
        if (failed || party != CoopParty.active() || Dungeon.branch != 0&&!party.miningDiagnostic()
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
        final int fromDepth=Dungeon.depth,fromBranch=Dungeon.branch;
        final int nextBranch=falling?0:transition.destBranch;
        final int nextKey=floorKey(nextDepth,nextBranch);
        if(nextBranch!=fromBranch&&!party.miningDiagnostic())
            throw new IllegalStateException("Mining diagnostic not admitted");
        Level destination = visitedFloors.get(nextKey);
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
            Dungeon.branch = nextBranch;
            if (destination == null){
                destination=nextBranch==1?Dungeon.newLevel():CoopResourceBudget.generate(party.resourceBudgetVersion(),shopGlass,party,Dungeon::newLevel);
                if(!supportedFloor(destination,nextKey))
                    throw new IllegalStateException("Incorrect native destination floor");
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
                LevelTransition arrival=reciprocal(destination,transition,fromDepth,fromBranch);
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
            visitedFloors.put(nextKey, destination);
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
