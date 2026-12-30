package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Reason;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.friar.HolyPrayer;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.friar.ReasonDose;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.friar.ConcentratedPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.TengusMask;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SprayGun;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DarkHook;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChaosMagicFury;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TimeStasis;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.Torch;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.*;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.SoulEmberSeal;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.TowerPotionRules;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.EtherealChains;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import java.util.IdentityHashMap;
import java.util.ArrayList;
import com.watabou.utils.Bundle;
import java.util.Map;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Berserk;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.TengusMask;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.Endure;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.Shockwave;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.HeroicLeap;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.DeathMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpectralBlades;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpiritHawk;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.mage.ElementalBlast;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonNewBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RogueBoss;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogFist;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuntressBoss;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pylon;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.LastLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.HuntressBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.returnboss.BlacksmithArena;
import com.shatteredpixel.shatteredpixeldungeon.levels.returnboss.BlacksmithEncounter;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs;

/**
 * Two real Heroes on one original-engine floor. One authority process owns one
 * floor/party; no swapping of Dungeon.hero. The floor registry owns lifetime.
 * Creation, visibility, and actor operations are confined to the authority's
 * simulation thread. This room persists across local mainline floor transfers and verified native checkpoint restores.
 */
public final class CoopParty implements AutoCloseable {
    /** Native summoned actors resolve their persisted caster identity, never the current input slot. */
    public static Char summonOwner(Char actor){
        if(actor==null)return null;
        if(actor instanceof OwnedSummon){
            Char owner=((OwnedSummon)actor).summonOwner();
            if(owner!=null)return owner;
        }
        Char corrupted=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption.ownerFor(actor);
        if(corrupted!=null)return corrupted;
        return com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.freeman.SalesContract.contractOwner(actor);
    }
    public interface OwnedSummon {
        Char summonOwner();
    }
    private static CoopParty installed;
    private static final float COMBAT_LINGER = 2f;

    private final Hero primary, companion;
    private final boolean privateVision;
    public boolean privateVision(){return privateVision;}
    int disclosureViewer(int slot){
        return life[slot]==Life.LOST&&!failed()&&(!privateVision||life[1-slot]==Life.ACTIVE)?1-slot:slot;
    }
    boolean[] disclosureFov(int slot){return privateVision?heroes()[disclosureViewer(slot)].fieldOfView:floor.heroFOV;}
    /** Exact native actor projection at a given view. Party status HUDs are
     * always present, but spatial targeting still needs the actor's disclosed cell. */
    public boolean nativeActorDisclosed(Char ch,boolean[] disclosure){
        if(ch==null||disclosure==null||ch.pos<0||ch.pos>=floor.length()||ch.pos>=disclosure.length||!disclosure[ch.pos])return false;
        if(contains(ch))return true;
        boolean friendlyMirror=ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage
                &&ch.alignment==Char.Alignment.ALLY
                &&contains(((OwnedSummon)ch).summonOwner());
        boolean prism=ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage;
        boolean afterimage=ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint.AfterImage;
        if((prism||afterimage)&&!contains(((OwnedSummon)ch).summonOwner()))return false;
        boolean fadingPrism=prism&&ch.isActive();
        return (ch.isAlive()||fadingPrism)&&(ch.invisible==0||friendlyMirror)
                &&(!(ch instanceof Mob)||((Mob)ch).isVisibleEnemyForHero());
    }
    // Private type knowledge is independent of the physical item's curse and
    // level examination flags. The run's label/color/gem permutation remains native.
    private final java.util.List<java.util.LinkedHashSet<Class<? extends Item>>> personalTypes=
            java.util.Arrays.asList(new java.util.LinkedHashSet<Class<? extends Item>>(),new java.util.LinkedHashSet<Class<? extends Item>>());
    private Hero knowledgeViewer;
    private boolean neutralMarketKnowledge;
    private Hero nativeKnowledgeReader;
    public Hero knowledgeActor(){
        if(nativeKnowledgeReader!=null)return nativeKnowledgeReader;
        for(Hero h:heroes())if(Actor.isCurrentActor(h))return h;
        return null;
    }
    public Hero knowledgeRecipient(Item item){
        if(neutralMarketKnowledge)return null;
        if(knowledgeViewer!=null)return knowledgeViewer;
        if(nativeKnowledgeReader!=null)return nativeKnowledgeReader;
        Hero owner=ownerOf(item);
        return owner!=null?owner:knowledgeActor();
    }
    /** Explicit read-only projection of an unowned physical shop item. */
    public <T> T withKnowledgeView(Hero viewer,java.util.function.Supplier<T> action){
        if(!privateVision)return action.get();
        if(slotOf(viewer)<0||knowledgeViewer!=null&&knowledgeViewer!=viewer)throw new IllegalStateException("Invalid knowledge projection");
        Hero old=knowledgeViewer;knowledgeViewer=viewer;
        try{return action.get();}finally{knowledgeViewer=old;}
    }
    /** Shared hard-room market uses native unidentified-type value, not either
     * hero's private discoveries. Physical level/curse examination remains
     * native item state. Keep the scope local to merchant value/settlement. */
    <T> T withNeutralMarketKnowledge(java.util.function.Supplier<T> action){
        if(!privateVision)return action.get();
        boolean old=neutralMarketKnowledge;neutralMarketKnowledge=true;
        try{return action.get();}finally{neutralMarketKnowledge=old;}
    }
    /** Exact native owner attribution for an already validated detached/identified item. */
    public void withKnowledgeReader(Hero reader,Runnable action){
        if(!privateVision){action.run();return;}
        if(slotOf(reader)<0||knowledgeViewer!=null||neutralMarketKnowledge)
            throw new IllegalStateException("Invalid knowledge reader");
        Hero old=nativeKnowledgeReader;nativeKnowledgeReader=reader;
        try{action.run();}finally{nativeKnowledgeReader=old;}
    }
    @SuppressWarnings("unchecked")
    private static Class<? extends Item> canonicalKnowledge(Class<?> type){
        if(type==null)return null;
        if(com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.ExoticPotion.class.isAssignableFrom(type))
            type=com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.ExoticPotion.exoToReg.get(type);
        else if(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ExoticScroll.class.isAssignableFrom(type))
            type=com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ExoticScroll.exoToReg.get(type);
        if(type==null)return null;
        for(com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category cat:new com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category[]{
                com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.POTION,
                com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.SCROLL,
                com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.RING,
                com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.WAND}){
            for(Class<?> c:cat.classes)if(c==type)return (Class<? extends Item>)type;
        }
        return null;
    }
    public boolean hasPrivateTypeKnowledge(Class<?> type){return canonicalKnowledge(type)!=null;}
    public boolean knowsType(Hero owner,Class<?> type){
        int slot=slotOf(owner);Class<? extends Item> canonical=canonicalKnowledge(type);
        return privateVision&&slot>=0&&canonical!=null&&personalTypes.get(slot).contains(canonical);
    }
    public boolean learnType(Hero owner,Class<?> type){
        if(!privateVision)return false;
        if(knowledgeViewer!=null||neutralMarketKnowledge)throw new IllegalStateException("Knowledge projection cannot identify an item");
        int slot=slotOf(owner);Class<? extends Item> canonical=canonicalKnowledge(type);
        return slot>=0&&canonical!=null&&personalTypes.get(slot).add(canonical);
    }
    private void seedPersonalTypes(){
        if(!privateVision)return;
        for(Hero h:heroes()){
            h.heroClass.startingKnownItems(type->learnType(h,type));
            // Only the real native examined starter object, not the global
            // union of both class initialization calls, can seed gear knowledge.
            for(Item item:h.belongings)if(item.levelKnown&&item.cursedKnown){
                if(item instanceof Ring||item instanceof Wand)learnType(h,item.getClass());
                if(item instanceof MagesStaff){
                    Wand wand=((MagesStaff)item).wand();
                    if(wand!=null)learnType(h,wand.getClass());
                }
            }
        }
    }
    private Bundle personalTypeCheckpoint(){
        Bundle b=new Bundle();
        for(int i=0;i<2;i++)b.put("seat"+i,personalTypes.get(i).stream().map(Class::getName).toArray(String[]::new));
        return b;
    }
    private void restorePersonalTypes(Bundle b){
        if(b==null)throw new IllegalArgumentException("Missing private type knowledge");
        java.util.HashMap<String,Class<? extends Item>> allowed=new java.util.HashMap<>();
        for(com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category cat:new com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category[]{
                com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.POTION,
                com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.SCROLL,
                com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.RING,
                com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.WAND})
            for(Class<?> c:cat.classes){Class<? extends Item> k=canonicalKnowledge(c);if(k!=null)allowed.put(k.getName(),k);}
        for(int i=0;i<2;i++){
            if(!b.contains("seat"+i))throw new IllegalArgumentException("Missing private knowledge seat");
            String[] types=b.getStringArray("seat"+i);
            if(types==null||types.length>allowed.size())throw new IllegalArgumentException("Invalid private knowledge list");
            for(String name:types){
                Class<? extends Item> c=allowed.get(name);
                if(c==null||!personalTypes.get(i).add(c))throw new IllegalArgumentException("Invalid or duplicate private known type");
            }
        }
    }
    private Level floor;
    private transient boolean mappingRevealed;
    private final java.util.BitSet mappingCells=new java.util.BitSet();
    // Private terrain-memory foundation. This is not a public room mode:
    // the normal shared journal and gameplay vision remain unchanged.
    // Key by native retained Level identity, never by floor-generation epoch.
    private final Map<Level, PersonalMapMemory[]> personalMaps=new IdentityHashMap<>();
    private static final class PersonalMapMemory {
        final int[] terrain;
        final boolean[] visited,mapped;
        PersonalMapMemory(int length){
            terrain=new int[length];java.util.Arrays.fill(terrain,-1);
            visited=new boolean[length];mapped=new boolean[length];
        }
        void remember(Level level,int cell,boolean mapping){
            int tile=level.map[cell];
            terrain[cell]=tile==Terrain.SECRET_DOOR?Terrain.WALL:tile==Terrain.SECRET_TRAP?Terrain.EMPTY:tile;
            if(mapping)mapped[cell]=true;else visited[cell]=true;
        }
        Bundle checkpoint(){
            Bundle b=new Bundle();b.put("terrain",terrain);b.put("visited",visited);b.put("mapped",mapped);return b;
        }
        static PersonalMapMemory restore(Bundle b,int length){
            int[] values=b.getIntArray("terrain");
            boolean[] v=b.getBooleanArray("visited"),m=b.getBooleanArray("mapped");
            if(values==null||v==null||m==null||values.length!=length||v.length!=length||m.length!=length)
                throw new IllegalArgumentException("Invalid personal floor memory shape");
            PersonalMapMemory memory=new PersonalMapMemory(length);
            for(int cell=0;cell<length;cell++){
                int tile=values[cell];
                if(tile< -1||tile>=Terrain.flags.length||tile==Terrain.SECRET_DOOR||tile==Terrain.SECRET_TRAP
                        ||(tile>=0)!=(v[cell]||m[cell]))
                    throw new IllegalArgumentException("Invalid personal floor memory cell");
                memory.terrain[cell]=tile;memory.visited[cell]=v[cell];memory.mapped[cell]=m[cell];
            }
            return memory;
        }
    }
    private PersonalMapMemory[] memories(Level level){
        PersonalMapMemory[] pair=personalMaps.get(level);
        if(pair==null){
            pair=new PersonalMapMemory[]{new PersonalMapMemory(level.length()),new PersonalMapMemory(level.length())};
            personalMaps.put(level,pair);
        }
        return pair;
    }
    private PersonalMapMemory personalMap(int slot){
        if(slot<0||slot>1||active()!=this)throw new IllegalArgumentException("Invalid personal map recipient");
        return memories(floor)[slot];
    }
    // Private immutable copies, consumed by actual authority tests and future
    // recipient-specific projection; no client access or mode switch.
    int[] personalTerrain(int slot){return personalMap(slot).terrain.clone();}
    boolean[] personalVisited(int slot){return personalMap(slot).visited.clone();}
    boolean[] personalMapped(int slot){return personalMap(slot).mapped.clone();}
    /** Native passive-enemy immunity uses the actual caster's discovered map in
     * private rooms. A partner having seen terrain is not that caster's discovery. */
    public boolean ownerDiscoveredCell(Hero owner,int cell){
        if(active()!=this||floor!=Dungeon.level||!contains(owner)||cell<0||cell>=floor.length())return false;
        if(!privateVision)return floor.mapped[cell]||floor.visited[cell];
        PersonalMapMemory own=personalMap(slotOf(owner));
        return own.mapped[cell]||own.visited[cell];
    }
    public void notePersonalMappedCell(Hero reader,int cell){
        int slot=slotOf(reader);
        if(active()==this&&slot>=0&&life[slot]==Life.ACTIVE&&cell>=0&&cell<floor.length())
            memories(floor)[slot].remember(floor,cell,true);
    }
    /** Original warping forgets old terrain even if relocation cannot find
     * a safe destination. Retain an unaffected partner's personal discoveries
     * and reconstruct shared flags; only current post-warp vision is relearned.
     * Called after the original teleport callbacks (which can observe). */
    public void forgetWarpedTerrain(boolean first,boolean second){
        if(active()!=this||(!first&&!second))return;
        PersonalMapMemory[] pair=memories(floor);
        if(first)pair[0]=new PersonalMapMemory(floor.length());
        if(second)pair[1]=new PersonalMapMemory(floor.length());
        for(int cell=0;cell<floor.length();cell++){
            floor.visited[cell]=pair[0].visited[cell]||pair[1].visited[cell];
            floor.mapped[cell]=pair[0].mapped[cell]||pair[1].mapped[cell];
            if(!floor.visited[cell]&&!floor.mapped[cell])mappingCells.clear(cell);
        }
    }
    private Bundle personalMapsCheckpoint(Map<Integer,Level> visited){
        Bundle result=new Bundle();result.put("version",1);
        for(Map.Entry<Integer,Level> entry:visited.entrySet()){
            PersonalMapMemory[] pair=memories(entry.getValue());
            Bundle b=new Bundle();b.put("seat0",pair[0].checkpoint());b.put("seat1",pair[1].checkpoint());
            result.put(Integer.toString(entry.getKey()),b);
        }
        return result;
    }
    private void restorePersonalMaps(Bundle result,Map<Integer,Level> visited){
        if(result.getInt("version")!=1||result.getKeys().size()!=visited.size()+1)
            throw new IllegalArgumentException("Invalid personal floor memory version or retained floors");
        for(Map.Entry<Integer,Level> entry:visited.entrySet()){
            String key=Integer.toString(entry.getKey());
            if(!result.contains(key))throw new IllegalArgumentException("Missing personal floor memory");
            Bundle b=result.getBundle(key);Level level=entry.getValue();
            personMemoryPut(level,b);
        }
    }
    private void personMemoryPut(Level level,Bundle b){
        if(!b.contains("seat0")||!b.contains("seat1")||b.getKeys().size()!=2)
            throw new IllegalArgumentException("Invalid personal floor memory recipients");
        personalMaps.put(level,new PersonalMapMemory[]{PersonalMapMemory.restore(b.getBundle("seat0"),level.length()),
                PersonalMapMemory.restore(b.getBundle("seat1"),level.length())});
    }
    /** A native Foresight scan reveals exactly its scanned cells to the team,
     * not unrelated terrain previously discovered elsewhere. */
    public void noteCoopMappedCell(Hero reader,int cell){
        if(contains(reader)&&floor==Dungeon.level&&cell>=0&&cell<floor.length()){
            mappingCells.set(cell);
            notePersonalMappedCell(reader,cell);
        }
    }
    /** Preserve the original disarming relocation map discovery; ordinary
     * team terrain remains shared while only the actually affected owner
     * receives their private memory and separate weapon clue. */
    public void noteDisarmCell(Hero owner,int cell,boolean mapped){
        if(active()!=this||cell<0||cell>=floor.length())return;
        if(mapped)floor.mapped[cell]=true;else floor.visited[cell]=true;
        mappingCells.set(cell);
        int slot=slotOf(owner);if(slot>=0&&life[slot]==Life.ACTIVE)memories(floor)[slot].remember(floor,cell,mapped);
    }
    java.util.BitSet takeCoopMappedCells(){
        java.util.BitSet result=(java.util.BitSet)mappingCells.clone();
        mappingCells.clear();return result;
    }
    void noteCoopMapping(){mappingRevealed=true;}
    boolean takeCoopMapping(){boolean value=mappingRevealed;mappingRevealed=false;return value;}
    private long floorGeneration;
    public long floorGeneration() { return floorGeneration; }
    // A floor-arrival signal is owner-private. Learning a talent mid-floor
    // does not disclose secret generation, and no count or cell is exposed.
    private final boolean[] floorForesight = new boolean[2];
    public boolean floorForesight(int slot){
        return slot>=0&&slot<2&&life[slot]==Life.ACTIVE&&floorForesight[slot];
    }
    private void refreshFloorForesight(){
        java.util.Arrays.fill(floorForesight,false);
        if(Dungeon.branch!=0||!(floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel))return;
        if(!primary.hasTalent(Talent.ROGUES_FORESIGHT)&&!companion.hasTalent(Talent.ROGUES_FORESIGHT))return;
        int reqSecrets=floor.feeling==Level.Feeling.SECRETS?2:1;
        for(com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room room:((com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel)floor).rooms())
            if(room instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretRoom)reqSecrets--;
        if(reqSecrets>0)return;
        for(int i=0;i<2;i++){
            if(life[i]!=Life.ACTIVE)continue;
            int rank=heroes()[i].pointsInTalent(Talent.ROGUES_FORESIGHT);
            if(rank<=0)continue;
            com.watabou.utils.Random.pushGenerator(Dungeon.seedCurDepth()+1);
            try{floorForesight[i]=com.watabou.utils.Random.Int(4)<2+rank;}
            finally{com.watabou.utils.Random.popGenerator();}
        }
    }

    private final CoopActorInputs inputs;
    private final Item[] pendingReads=new Item[2];
    private final com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.Selection[] pendingStones=
            new com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.Selection[2];
    private final int[] pendingReadTokens=new int[2];
    private final CoopMetamorph.Selection[] pendingMetamorphs=new CoopMetamorph.Selection[2];
    private int nextPendingReadToken=1;
    /** Detached real War equipment that could not be returned to a full original backpack.
     * It has no heap, combat carrier, or client-visible peer inventory. The party owns it across floors. */
    public static final class WarReturn implements com.watabou.utils.Bundlable {
        private long id,loanId;
        private int seat,heroId,sourceOwner;
        private String token;
        private com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.WarEquipmentLoans.Slot slot;
        private Item item;
        public WarReturn() {}
        @Override public void storeInBundle(Bundle b){
            b.put("id",id);b.put("loan",loanId);b.put("seat",seat);b.put("hero",heroId);b.put("source",sourceOwner);
            b.put("token",token);b.put("slot",slot);b.put("item",item);
        }
        @Override public void restoreFromBundle(Bundle b){
            id=b.getLong("id");loanId=b.getLong("loan");seat=b.getInt("seat");heroId=b.getInt("hero");
            sourceOwner=b.getInt("source");token=b.getString("token");
            slot=b.getEnum("slot",com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.WarEquipmentLoans.Slot.class);
            item=(Item)b.get("item");
        }
    }
    private final java.util.LinkedHashMap<Long,WarReturn> warReturns=new java.util.LinkedHashMap<>();
    private long nextWarReturnId=1L;
    private transient boolean claimingWarReturn;

    private static boolean validWarReturnItem(WarReturn r){
        if(r.item==null||r.item.quantity()<=0||r.item.whaleOwner()!=0||r.item.isExtractionRaidLoot()
                ||r.slot==null)return false;
        switch(r.slot){
            case WEAPON:return com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.WarEquipmentLoans.accepts(HeroClass.WARRIOR,r.slot,r.item);
            case ARMOR:return com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.WarEquipmentLoans.accepts(HeroClass.WARRIOR,r.slot,r.item);
            case WAND:return com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.WarEquipmentLoans.accepts(HeroClass.MAGE,r.slot,r.item);
            case MISSILE:return com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.WarEquipmentLoans.accepts(HeroClass.HUNTRESS,r.slot,r.item);
            default:return false;
        }
    }
    private void validateWarReturns(){
        if(nextWarReturnId<=0)throw new IllegalStateException("Invalid War return sequence");
        java.util.Set<Item> objects=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Item,Boolean>());
        java.util.Set<String> sources=new java.util.HashSet<>();
        for(WarReturn r:warReturns.values()){
            if(r.id<=0||r.id>=nextWarReturnId||r.loanId<=0||r.seat<0||r.seat>1
                    ||r.heroId!=heroes()[r.seat].id()||r.sourceOwner<=0||r.token==null||r.token.isEmpty()
                    ||!validWarReturnItem(r)||ownerOf(r.item)!=null||!objects.add(r.item)
                    ||r.item==pendingReads[0]||r.item==pendingReads[1]
                    ||!sources.add(r.sourceOwner+":"+r.token+":"+r.loanId))
                throw new IllegalStateException("Invalid private War return custody");
        }
    }
    /** Only an actual, in-progress native loan return can transfer custody into this room. */
    public void retainWarReturn(com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController battle,
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.WarEquipmentLoans.Loan loan,Hero lender){
        if(active()!=this||battle==null||loan==null||lender==null||!contains(lender)
                ||!(floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel)
                ||!battle.loans().returnInProgress()||battle.loans().loan(loan.id())!=loan
                ||loan.state()!=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.WarEquipmentLoans.State.HELD
                ||loan.lenderSeat()!=slotOf(lender)||loan.lenderId()!=lender.id()
                ||nextWarReturnId==Long.MAX_VALUE)throw new IllegalStateException("Invalid native War return transfer");
        WarReturn r=new WarReturn();r.id=nextWarReturnId;r.loanId=loan.id();r.seat=slotOf(lender);r.heroId=lender.id();
        r.sourceOwner=battle.ownerId();r.token=battle.encounterToken();r.slot=loan.slot();r.item=loan.item();
        if(r.sourceOwner<=0||r.token==null||r.token.isEmpty()||!validWarReturnItem(r)||ownerOf(r.item)!=null
                ||r.item==pendingReads[0]||r.item==pendingReads[1])throw new IllegalStateException("Invalid detached War return item");
        for(WarReturn held:warReturns.values())
            if(held.item==r.item||held.sourceOwner==r.sourceOwner&&held.token.equals(r.token)&&held.loanId==r.loanId)
                throw new IllegalStateException("Duplicate War return custody");
        warReturns.put(r.id,r);nextWarReturnId++;
    }
    private WarReturn ownWarReturn(Hero owner,long id){
        WarReturn r=warReturns.get(id);
        return active()==this&&r!=null&&owner!=null&&slotOf(owner)==r.seat&&owner.id()==r.heroId?r:null;
    }
    public java.util.List<Long> warReturnIds(Hero owner){
        java.util.List<Long> ids=new java.util.ArrayList<>();
        for(WarReturn r:warReturns.values())if(ownWarReturn(owner,r.id)!=null)ids.add(r.id);
        return java.util.Collections.unmodifiableList(ids);
    }
    /** Authority-side owner-only projection; this is not a carried or tradable inventory item. */
    public Item warReturnItem(Hero owner,long id){
        WarReturn r=ownWarReturn(owner,id);return r==null?null:r.item;
    }
    /** Native zero-time recovery of the exact physical equipment; if still full retain the same object. */
    public boolean claimWarReturn(Hero owner,long id){
        WarReturn r=ownWarReturn(owner,id);
        if(claimingWarReturn||r==null||incapacitated(owner)||!owner.isAlive()||WarCommander.protects(owner)
                ||hasPendingRead(owner)||owner.belongings.lostInventory()||ownerOf(r.item)!=null)return false;
        if(r.item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon
                &&!com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon.UpgradedSetTracker.custodyReturnValid(
                owner,(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon)r.item))return false;
        claimingWarReturn=true;
        try {
            if(!r.item.collect(owner.belongings.backpack))return false;
            warReturns.remove(id);return true;
        }finally{claimingWarReturn=false;}
    }
    /** A returning wand is still the original owner's asset for this specific native reward. */
    public java.util.List<Item> warReturnsForBattle(Hero owner,
            com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController battle){
        java.util.List<Item> items=new java.util.ArrayList<>();
        if(battle!=null)for(WarReturn r:warReturns.values())if(ownWarReturn(owner,r.id)!=null
                &&r.sourceOwner==battle.ownerId()&&r.token.equals(battle.encounterToken()))items.add(r.item);
        return java.util.Collections.unmodifiableList(items);
    }


    com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll pendingRead(Hero h){
        Item item=pendingReadSource(h);return item instanceof com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll
                ?(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll)item:null;
    }
    Item pendingReadSource(Hero h){int slot=slotOf(h);return slot<0?null:pendingReads[slot];}
    boolean hasPendingRead(Hero h){return pendingReadSource(h)!=null;}
    com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.Selection pendingStone(Hero h){
        int slot=slotOf(h);return slot<0?null:pendingStones[slot];
    }
    public boolean activeStoneTargetToken(int token){
        return token>0&&(pendingStones[0]!=null&&pendingReadTokens[0]==token||pendingStones[1]!=null&&pendingReadTokens[1]==token);
    }
    private static boolean stoneSelectionSource(Item unit){
        return unit!=null&&(unit.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.class
                ||unit.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString.class);
    }
    public void beginPendingStone(Hero h,Item unit,
                                  com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.Selection selection){
        int slot=slotOf(h);
        if(slot<0||active()!=this||!Actor.isCurrentActor(h)||incapacitated(h)||hasPendingRead(h)
                ||!stoneSelectionSource(unit)||unit.quantity()!=1||h.belongings.contains(unit)||selection==null
                ||nextPendingReadToken<=0||nextPendingReadToken==Integer.MAX_VALUE)
            throw new IllegalStateException("Invalid committed stone selection");
        int token=nextPendingReadToken++;
        selection.reserve(token);pendingReads[slot]=unit;pendingReadTokens[slot]=token;pendingStones[slot]=selection;
        inputs.setPendingRead(slot,true);
    }
    int pendingReadToken(Hero h){int slot=slotOf(h);return slot<0?0:pendingReadTokens[slot];}
    CoopMetamorph.Selection pendingMetamorph(Hero h){int slot=slotOf(h);return slot<0?null:pendingMetamorphs[slot];}
    void setPendingMetamorph(Hero h,CoopMetamorph.Selection selection){
        int slot=slotOf(h);
        if(slot<0||pendingMetamorphs[slot]!=null||!(pendingReads[slot] instanceof com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis)||!selection.valid(h))throw new IllegalStateException("Invalid metamorph selection");
        pendingMetamorphs[slot]=selection;
    }
    void beginPendingRead(Hero h,com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll unit){
        int slot=slotOf(h);
        if(slot<0||active()!=this||!Actor.isCurrentActor(h)||incapacitated(h)||pendingReads[slot]!=null
                ||unit==null||unit.quantity()!=1||(!unit.knownTargetScrollForCoop()&&unit.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis.class)||h.belongings.contains(unit)
                ||nextPendingReadToken<=0||nextPendingReadToken==Integer.MAX_VALUE)
            throw new IllegalStateException("Invalid committed scroll selection");
        pendingReads[slot]=unit;pendingReadTokens[slot]=nextPendingReadToken++;
        inputs.setPendingRead(slot,true);
    }
    void clearPendingRead(int slot){
        if(pendingMetamorphs[slot]!=null&&pendingMetamorphs[slot].preserve){
            // MORE_CHANCE preserves exactly the reserved physical unit, even
            // when the owner's selector is interrupted by incapacitation.
            Hero h=heroes()[slot];Item unit=pendingReads[slot];
            if(!unit.collect(h.belongings.backpack))floor.drop(unit,h.pos);
        }
        pendingMetamorphs[slot]=null;
        if(pendingStones[slot]!=null)pendingStones[slot].clear();
        pendingStones[slot]=null;
        pendingReads[slot]=null;pendingReadTokens[slot]=0;inputs.setPendingRead(slot,false);
    }
    /** The old native metamorph choice cannot survive a forced tree change.
     * Preserve the normal reserved-scroll policy and owner action clock. */
    public void onForcedTalentChanged(Hero h){
        int slot=slotOf(h);
        if(active()!=this||slot<0||incapacitated(h))return;
        if(pendingMetamorphs[slot]!=null)clearPendingRead(slot);
        inputs.invalidateWorldInput();
    }
    /** Last personal, read-only discovery receipt. Type knowledge follows the
     * room's shared or personal native handler policy. No objects or handles
     * are retained in this report. Persist it so reconnect cannot lose it. */
    static final class DivinationReport {
        final int serial;
        final java.util.List<String> names;
        private final int[] images;
        DivinationReport(int serial,String[] names,int[] images){
            if(serial<0||serial==Integer.MAX_VALUE||names==null||images==null
                    ||names.length!=images.length||names.length>6||serial==0&&names.length!=0)
                throw new IllegalArgumentException("Invalid divination report");
            for(int i=0;i<names.length;i++)if(names[i]==null||names[i].isEmpty()||names[i].length()>128||images[i]<0||images[i]>=4096)
                throw new IllegalArgumentException("Invalid divination entry");
            this.serial=serial;
            this.names=java.util.Collections.unmodifiableList(java.util.Arrays.asList(names.clone()));
            this.images=images.clone();
        }
        int[] images(){return images.clone();}
    }
    private final DivinationReport[] divination={
            new DivinationReport(0,new String[0],new int[0]),new DivinationReport(0,new String[0],new int[0])};
    DivinationReport divinationReport(int slot){return divination[slot];}
    void recordDivination(Hero reader,java.util.List<Item> results){
        int slot=slotOf(reader);
        if(slot<0||active()!=this||!Actor.isCurrentActor(reader)||incapacitated(reader)
                ||results.size()>4+reader.pointsInTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.PREDICTIVE_LOVER))
            throw new IllegalStateException("Invalid divination receipt owner");
        String[] names=new String[results.size()];int[] images=new int[results.size()];
        for(int i=0;i<results.size();i++){
            Item item=results.get(i);
            names[i]=item.name();images[i]=item.image();
        }
        divination[slot]=new DivinationReport(divination[slot].serial+1,names,images);
    }

    private final CoopResurrectionLedger ledger = new CoopResurrectionLedger();
    private boolean masteryUnlocked;
    public boolean masteryUnlocked(){return masteryUnlocked;}
    // One material reward from the actual D10 boss unlocks independent
    // specialization for both seats, including a member recalled later.
    boolean canClaimMasteryMask(Hero h,Item mask){
        return canTrade(h)&&Dungeon.depth==10&&Dungeon.branch==0&&!floor.locked&&!masteryUnlocked
                &&ledger.defeatedAt(10,0)&&mask!=null&&mask.getClass()==TengusMask.class&&mask.quantity()==1;
    }
    boolean claimMasteryMask(Hero h,Item mask){
        if(!Actor.isCurrentActor(h)||!canClaimMasteryMask(h,mask))return false;
        Heap heap=floor.heaps.get(h.pos);
        if(heap==null||heap.type!=Heap.Type.HEAP||!heap.items.contains(mask)||CoopItemAccess.selectedGroundItem(heap)!=mask)return false;
        heap.remove(mask);itemAccess.invalidate(mask);
        masteryUnlocked=true;
        com.shatteredpixel.shatteredpixeldungeon.journal.Catalog.setSeen(TengusMask.class);
        com.shatteredpixel.shatteredpixeldungeon.journal.Catalog.countUse(TengusMask.class);
        com.shatteredpixel.shatteredpixeldungeon.Badges.validateMastery();
        h.spendAndNext(mask.pickupDelay(h));
        return true;
    }
    // A single physical D20 crown unlocks one native armor evolution per seat.
    private boolean crownUnlocked;
    public boolean crownUnlocked(){return crownUnlocked;}
    boolean canClaimCrown(Hero h,Item crown){
        return canTrade(h)&&Dungeon.depth==20&&Dungeon.branch==0&&!floor.locked&&!crownUnlocked
                &&ledger.defeatedAt(20,0)&&crown!=null&&crown.getClass()==KingsCrown.class&&crown.quantity()==1;
    }
    boolean claimCrown(Hero h,Item crown){
        if(!Actor.isCurrentActor(h)||!canClaimCrown(h,crown))return false;
        Heap heap=floor.heaps.get(h.pos);
        if(heap==null||heap.type!=Heap.Type.HEAP||!heap.items.contains(crown)||CoopItemAccess.selectedGroundItem(heap)!=crown)return false;
        heap.remove(crown);itemAccess.invalidate(crown);
        crownUnlocked=true;
        com.shatteredpixel.shatteredpixeldungeon.journal.Catalog.setSeen(KingsCrown.class);
        com.shatteredpixel.shatteredpixeldungeon.journal.Catalog.countUse(KingsCrown.class);
        h.spendAndNext(crown.pickupDelay(h));
        return true;
    }
    public static boolean portedArmorAbility(ArmorAbility ability){
        return ability instanceof Endure||ability instanceof Shockwave||ability instanceof HeroicLeap||ability instanceof SmokeBomb||ability instanceof DeathMark||ability instanceof ShadowClone||ability instanceof ElementalBlast||ability instanceof SpectralBlades||ability instanceof Feint||ability instanceof Challenge||ability instanceof ElementalStrike
                ||ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.NaturesPower||ability instanceof SpiritHawk
                ||ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify||ability instanceof HolyPrayer||ability instanceof ReasonDose||ability instanceof ConcentratedPotion
                ||ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.freeman.SalesContract
                ||ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.OneSword
                ||ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy
                ||ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar
                ||ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.MarchForward
                ||ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.TabooMagic
                ||ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.KingBlade
                ||ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.SpringSpell
                ||ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.MadSlime
                ||ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.RapidWaterfall
                ||ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.dm400.Discharge_Gas
                ||ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.dm400.Routine
                ||ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.dm400.HoneyComb;
    }
    public int armorAbilityIndex(Hero h){
        if(h.armorAbility==null)return 0;
        ArmorAbility[] choices=h.heroClass.armorAbilities();
        for(int i=0;i<choices.length;i++)if(choices[i].getClass()==h.armorAbility.getClass())return i+1;
        return 0;
    }
    public boolean canChooseArmorAbility(Hero h,int index){
        if(!crownUnlocked||!canTrade(h)||hasPendingRead(h)||Dungeon.branch!=0||h.paralysed>0
                ||WarCommander.protects(h)||h.armorAbility!=null||h.belongings.lostInventory()
                ||!(h.heroClass==HeroClass.SLIMEGIRL
                    ?h.belongings.armor!=null
                     &&h.belongings.armor.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.SlimeArmor.class
                     &&h.belongings.armor.isPermanentlyBound()&&ownerOf(h.belongings.armor)==h
                    :CoopEquipment.armor(h.belongings.armor)))return false;
        ArmorAbility[] choices=h.heroClass.armorAbilities();
        return index>0&&index<=choices.length&&portedArmorAbility(choices[index-1])
                &&!(choices[index-1] instanceof ShadowClone)&&!(choices[index-1] instanceof ElementalStrike);
    }
    public boolean canTransferClassArmor(Hero h,Item source){
        return crownUnlocked&&canTrade(h)&&!hasPendingRead(h)&&Dungeon.branch==0&&h.paralysed<=0
                &&!WarCommander.protects(h)&&portedArmorAbility(h.armorAbility)&&armorAbilityIndex(h)>0
                &&CoopEquipment.classArmorTransferTarget(h,source);
    }
    public boolean canActivateArmorAbility(Hero h){
        if(!crownUnlocked||!canTrade(h)||hasPendingRead(h)||Dungeon.branch!=0||h.paralysed>0
                ||WarCommander.protects(h)||h.belongings.lostInventory()
                ||!(h.belongings.armor instanceof ClassArmor)||!portedArmorAbility(h.armorAbility)
                ||armorAbilityIndex(h)==0)return false;
        ClassArmor armor=(ClassArmor)h.belongings.armor;
        return armor.charge>=h.armorAbility.chargeUse(h)
                &&(!(h.armorAbility instanceof ElementalBlast)||ElementalBlast.hasCoopStaff(h))
                &&(!(h.armorAbility instanceof Challenge)||Challenge.canStartForCoop(h))
                &&(!(h.armorAbility instanceof ElementalStrike)||ElementalStrike.hasCoopWeapon(h))
                &&(!(h.armorAbility instanceof ShadowClone)||ShadowClone.canUseForCoop(h))
                &&(!(h.armorAbility instanceof SpiritHawk)||SpiritHawk.canUseForCoop(h))
                &&(!(h.armorAbility instanceof HeroicLeap)&&!(h.armorAbility instanceof Feint)||!h.rooted)
                &&(!(h.armorAbility instanceof ReasonDose)||h.buff(Reason.class)!=null)
                &&(!(h.armorAbility instanceof ConcentratedPotion)||ConcentratedPotion.hasCoopGun(h))
                 &&(!(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy)
                     ||com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.canUseForCoop(h))
                 &&(!(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.RapidWaterfall)
                     ||h.rawTalentPoints(Talent.NEW_TRAP)==0)
                 &&(!(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.SpringSpell)
                    &&!(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.MadSlime)
                    &&!(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.RapidWaterfall)
                    ||armor.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.SlimeGirlArmor.class
                    &&armor.isPermanentlyBound()&&ownerOf(armor)==h);
     }
     public boolean armorTargeting(Hero h){
         if(h.armorAbility instanceof SmokeBomb)return true;
         if(h.armorAbility instanceof ShadowClone)return ShadowClone.hasCoopClone(h);
         if(h.armorAbility instanceof SpiritHawk)return SpiritHawk.hasCoopHawk(h);
         if(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy)
             return com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.hasCoopDecoys(h);
         return h.armorAbility!=null&&h.armorAbility.useTargeting();
    }
    private boolean chooseArmorAbility(Hero h,int index){
        if(!canChooseArmorAbility(h,index))return false;
        Armor old=h.belongings.armor;
        ClassArmor upgraded=ClassArmor.upgrade(h,old);
        int quick=h.quickSlots().getSlot(old);
        old.suspendForVault(h);
        h.belongings.armor=upgraded;
        upgraded.activate(h);
        if(quick>=0)h.quickSlots().setSlot(quick,upgraded);
        itemAccess.invalidate(old);
        h.armorAbility=h.heroClass.armorAbilities()[index-1];
        Talent.initArmorTalents(h);
        h.spend(Actor.TICK);
        return true;
    }
    public static boolean portedSubclass(HeroSubClass subclass){
        return subclass==HeroSubClass.BATTLEMAGE||subclass==HeroSubClass.WARLOCK||subclass==HeroSubClass.CHAMPION||subclass==HeroSubClass.BERSERKER||subclass==HeroSubClass.FREERUNNER||subclass==HeroSubClass.ASSASSIN||subclass==HeroSubClass.FREEMAN||subclass==HeroSubClass.COMBATMASTER||subclass==HeroSubClass.RUNEMAGE||subclass==HeroSubClass.TATTEKI_NINJA||subclass==HeroSubClass.PIOUS||subclass==HeroSubClass.ALCHEMIST||subclass==HeroSubClass.AT400||subclass==HeroSubClass.AU400||subclass==HeroSubClass.WATERSLIME||subclass==HeroSubClass.DARKSLIME;
    }
    public boolean canChooseSubclass(Hero h,HeroSubClass subclass){
        if(!masteryUnlocked||!canTrade(h)||hasPendingRead(h)||Dungeon.branch!=0
                ||h.paralysed>0||WarCommander.protects(h)||h.subClass!=HeroSubClass.NONE||!portedSubclass(subclass))return false;
        if(!subclassKitAvailable(h,subclass))return false;
        for(HeroSubClass own:h.heroClass.subClasses())if(own==subclass)return true;
        return false;
    }
    private boolean subclassKitAvailable(Hero h,HeroSubClass subclass){
        if(subclass==HeroSubClass.TATTEKI_NINJA)return h.heroClass==HeroClass.NINJA&&!h.belongings.lostInventory()
                &&h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki.class)==null
                &&h.belongings.backpack.canHold(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki());
        if(subclass==HeroSubClass.AT400||subclass==HeroSubClass.AU400)
            return h.heroClass==HeroClass.DM400&&!h.belongings.lostInventory();
        if(subclass!=HeroSubClass.PIOUS)return true;
        // Coop mastery rewards must not become anonymously dropped items.
        // Reserve room for the personal dagger and retain both existing native tools.
        return h.heroClass==HeroClass.FRIAR&&!h.belongings.lostInventory()
                &&h.belongings.getItem(SprayGun.class)!=null&&h.buff(Reason.class)!=null
                &&(h.belongings.getItem(RitualDagger.class)!=null||h.belongings.backpack.canHold(new RitualDagger()));
    }
    private boolean completeSubclassChoice(Hero h,HeroSubClass subclass){
        if(!subclassKitAvailable(h,subclass))return false;
        RitualDagger granted=null;
        if(subclass==HeroSubClass.PIOUS&&h.belongings.getItem(RitualDagger.class)==null){
            granted=TengusMask.createPiousDagger();
            if(!granted.collect(h.belongings.backpack))return false;
        }
        if(subclass==HeroSubClass.TATTEKI_NINJA){
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki gun=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki();
            gun.identify();
            if(!gun.collect(h.belongings.backpack))return false;
        }
        // The original Mask only issues a missing tool if the artifact pool still
        // permits it. Both real DM400 starters already claim the artifact, so
        // intentionally dropping a class tool must never mint another copy.
        if((subclass==HeroSubClass.AT400||subclass==HeroSubClass.AU400)
                &&h.belongings.getItem(InstructionTool.class)==null){
            InstructionTool tool=new InstructionTool();
            if(h.belongings.backpack.canHold(tool)
                    &&com.shatteredpixel.shatteredpixeldungeon.items.Generator.claimArtifact(InstructionTool.class)){
                tool.identify();
                if(!tool.collect(h.belongings.backpack))throw new IllegalStateException("reserved mastery tool cannot collect");
            }
        }
        h.subClass=subclass;
        if(subclass==HeroSubClass.FREEMAN){
            // Original mask grants one real metamorphosis scroll on the floor.
            Dungeon.level.drop(new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis(),h.pos);
        }
        Talent.initSubclassTalents(h);
        h.ensureSubclassBuffs();
        if(granted!=null)granted.resetRitual(h);
        h.updateHT(true);
        h.spend(Actor.TICK);
        return true;
    }
    private static final HeroSubClass[] NATIVE_SUBCLASSES=HeroSubClass.values();
    public boolean canChangeFightStance(Hero h,int desired,int expected){
        if(!canTrade(h)||hasPendingRead(h)||h.paralysed>0||Dungeon.branch!=0||WarCommander.protects(h)
                ||h.heroClass!=HeroClass.PRINCESS||h.subClass!=HeroSubClass.COMBATMASTER)return false;
        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FightStance stance=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FightStance.class);
        return stance!=null&&stance.canChoose(h,desired,expected);
    }
    public boolean canActivateBerserk(Hero h){
        if(!canTrade(h)||hasPendingRead(h)||h.paralysed>0||Dungeon.branch!=0||WarCommander.protects(h)
                ||h.subClass!=HeroSubClass.BERSERKER)return false;
        Berserk rage=h.buff(Berserk.class);
        BrokenSeal.WarriorShield shield=h.buff(BrokenSeal.WarriorShield.class);
        return rage!=null&&rage.usable()&&shield!=null&&shield.maxShield()>0;
    }

    public boolean canActivateFreerun(Hero h){
        if(!canTrade(h)||hasPendingRead(h)||h.paralysed>0||Dungeon.branch!=0||WarCommander.protects(h)
                ||h.subClass!=HeroSubClass.FREERUNNER)return false;
        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Momentum m=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Momentum.class);
        return m!=null&&m.usable();
    }

    public CoopResurrectionLedger ledger() { return ledger; }
    private final CoopCombatStats combatStats = new CoopCombatStats(this);
    private final CoopItemAccess itemAccess = new CoopItemAccess();
    private final CoopWarActions warActions=new CoopWarActions(this);
    CoopWarActions.View warMenu(Hero owner){return warActions.view(owner);}
    CoopItemAccess itemAccess(){return itemAccess;}
    private final CoopShopBook shopBook = new CoopShopBook(this);
    CoopShopBook shopBook(){return shopBook;}
    public CoopCombatStats combatStats() { return combatStats; }

    // New-room economy only; old saved rooms retain their original budgets.
    private final com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfWealth.TeamLedger wealthLedger=
            new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfWealth.TeamLedger();
    public com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfWealth.TeamLedger wealthLedger(){return wealthLedger;}
    private int resourceBudgetVersion;
    private int sharedStrengthSources;
    public int resourceBudgetVersion(){return resourceBudgetVersion;}
    public int sharedStrengthSources(){return sharedStrengthSources;}
    public void enableNewResourceBudget(){
        if(active()!=this||Actor.processing()||Dungeon.depth!=1||resourceBudgetVersion!=0||sharedStrengthSources!=0)
            throw new IllegalStateException("Resource budget can be enabled only for a fresh native room");
        resourceBudgetVersion=com.shatteredpixel.shatteredpixeldungeon.items.CoopResourceBudget.VERSION;
    }
    /** Only actual ingestion of a placed base-game strength source grants the
     * other seat its personal strength. No second tradable potion is created. */
    public void recordStrengthDose(Hero drinker,Item consumed){
        if(resourceBudgetVersion==0||active()!=this||!contains(drinker)||!Actor.isCurrentActor(drinker)
                ||consumed==null||(consumed.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength.class
                    &&consumed.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfMight.class)
                ||consumed.quantity()!=1||Dungeon.contentProfile==null)return;
        java.util.List<Item.GenerationSource> sources=consumed.generationSources();
        if(sources.size()!=1||sources.get(0).first!=0||sources.get(0).quantity!=1)return;
        String id=sources.get(0).id;
        int valid=com.shatteredpixel.shatteredpixeldungeon.items.CoopResourceBudget.strengthSources(Dungeon.seed,Dungeon.contentProfile.challenges);
        for(int depth=1;depth<=25;depth++){
            int bit=1<<depth;
            if((valid&bit)==0||!com.shatteredpixel.shatteredpixeldungeon.items.CoopResourceBudget.sourceId(
                    Dungeon.generationVersion,Dungeon.seed,depth,"strength").equals(id))continue;
            if((sharedStrengthSources&bit)!=0)return;
            sharedStrengthSources|=bit;
            Hero partner=drinker==primary?companion:primary;
            partner.STR++;
            com.shatteredpixel.shatteredpixeldungeon.Badges.validateStrengthAttained(partner);
            com.shatteredpixel.shatteredpixeldungeon.Badges.validateDuelistUnlock(partner);
            com.shatteredpixel.shatteredpixeldungeon.utils.GLog.p("队伍共享本次力量成长，队友基础力量 +1。");
            return;
        }
    }

    // One transient visual receipt on an authority event. Never part of persisted input.
    static final class WandTrace {
        final Char actor;
        final int[] edges,displacements;
        final int color;
        WandTrace(Char actor,int[] edges,int color,int[] displacements){this.actor=actor;this.edges=edges.clone();this.color=color;this.displacements=displacements.clone();}
    }
    private WandTrace pendingWandTrace;
    /** Cosmetic native cone ray receipt. No client input controls its geometry.
     * Adjacent edges are de-duplicated, bounded and clipped per recipient by the journal. */
    public void recordCoopConeTrace(Hero actor,com.shatteredpixel.shatteredpixeldungeon.mechanics.ConeAOE cone,int color){
        java.util.LinkedHashSet<Long> unique=new java.util.LinkedHashSet<>();
        for(com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica ray:cone.rays){
            for(int i=1;i<=ray.dist && i<ray.path.size();i++){
                int a=ray.path.get(i-1),b=ray.path.get(i);
                if(a==b||!floor.adjacent(a,b))continue;
                unique.add(((long)a<<32)|(b&0xffffffffL));
                if(unique.size()>=256)break;
            }
            if(unique.size()>=256)break;
        }
        int[] edges=new int[unique.size()*2];int n=0;
        for(long e:unique){edges[n++]=(int)(e>>>32);edges[n++]=(int)e;}
        recordWandTrace(actor,edges,color);
    }
    public void recordWandTrace(Char actor,int[] edges,int color){recordWandTrace(actor,edges,color,new int[0]);}
    public void recordWandTrace(Char actor,int[] edges,int color,int[] displacements){
        Char owner=actor instanceof OwnedSummon?((OwnedSummon)actor).summonOwner():actor;
        if(active()!=this||(!contains(owner)&&!(actor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SentryRoom.Sentry))||!Actor.isCurrentActor(actor)||pendingWandTrace!=null
                ||edges==null||edges.length>512||edges.length%2!=0)throw new IllegalStateException("Invalid wand trace receipt");
        for(int cell:edges)if(cell<0||cell>=floor.length())throw new IllegalStateException("Invalid wand trace cell");
        if(displacements==null||displacements.length>27||displacements.length%3!=0)throw new IllegalStateException("Invalid displacement receipt");
        for(int i=0;i<displacements.length;i+=3){
            if(displacements[i]<=0||displacements[i+1]<0||displacements[i+1]>=floor.length()
                    ||displacements[i+2]<0||displacements[i+2]>=floor.length())throw new IllegalStateException("Invalid displacement fields");
        }
        pendingWandTrace=new WandTrace(actor,edges,color,displacements);
    }
    WandTrace takeWandTrace(Char actor,boolean committed){
        WandTrace trace=pendingWandTrace;pendingWandTrace=null;
        if(trace==null)return null;
        if(!committed||actor!=trace.actor)throw new IllegalStateException("Uncommitted wand trace");
        return trace;
    }
    // The unique native Amulet stays in its actual owner's backpack (including a retained LOST seat).
    // Acquisition is a room receipt, not a duplicated item or a unilateral victory.
    private final CoopAscent ascent=new CoopAscent(this);
    public boolean ascending(){return ascent.active();}
    public float ascentPressure(){return ascent.pressure();}
    public boolean ascentLowered(){return ascent.lowered();}
    public void ascentEnemyKilled(Char enemy){ascent.enemyKilled(enemy);}
    private int amuletHolder=-1;
    private boolean won;
    private int victoryDepth=-1;
    private float victoryTime=-1;
    public int amuletHolder(){return amuletHolder;}
    public boolean won(){return won;}
    public int victoryDepth(){return victoryDepth;}
    public float victoryTime(){return victoryTime;}

    public boolean availableAmulet(Hero owner,Item item){
        // The Amulet commits future D25 exit to optional ascent; never strand
        // a living owner behind that one-way decision with their pack on D24-.
        // A LOST spectator's retained marker must not veto surviving player's endgame.
        return active()==this&&!won&&amuletHolder==-1&&!activeAnkhRecoveryOutstanding()
                &&!com.shatteredpixel.shatteredpixeldungeon.Statistics.amuletObtained
                &&Dungeon.branch==0&&Dungeon.depth==26&&floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.LastLevel
                &&canTrade(owner)&&item!=null&&item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.Amulet.class
                &&item.quantity()==1&&ownerOf(item)==null;
    }

    public boolean canPickUpAmulet(Hero owner,Item item,int cell){
        if(!availableAmulet(owner,item)||!Actor.isCurrentActor(owner)||owner.pos!=cell) return false;
        Heap heap=floor.heaps.get(cell);
        return heap!=null&&heap.type==Heap.Type.HEAP&&heap.peek()==item;
    }

    public void recordAmulet(Hero owner,Item item){
        if(active()!=this||won||amuletHolder!=-1||Dungeon.depth!=26||Dungeon.branch!=0||activeAnkhRecoveryOutstanding()
                ||ownerOf(item)!=owner
                ||floor.heaps.get(owner.pos)==null||floor.heaps.get(owner.pos).peek()!=item
                ||item.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.Amulet.class||item.quantity()!=1)
            throw new IllegalStateException("Invalid native Amulet receipt");
        amuletHolder=slotOf(owner);
        com.shatteredpixel.shatteredpixeldungeon.Statistics.amuletObtained=true;
        inputs.invalidateWorldInput();
    }

    private void validateEndgame(){
        int count=0,holder=-1;
        for(int slot=0;slot<2;slot++)for(Item item:heroes()[slot].belongings){
            if(item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.Amulet.class){
                if(item.quantity()!=1)throw new IllegalArgumentException("Invalid Amulet stack");
                holder=slot;count++;
            }
        }
        if(count>1||holder!=amuletHolder||amuletHolder<-1||amuletHolder>1
                ||com.shatteredpixel.shatteredpixeldungeon.Statistics.amuletObtained!=(amuletHolder>=0)
                ||com.shatteredpixel.shatteredpixeldungeon.Statistics.gameWon!=won
                ||ascending()&&(amuletHolder<0||won&&victoryDepth!=1)
                ||won&&(amuletHolder<0||failed()||victoryDepth!=Dungeon.depth||victoryTime<0||!Float.isFinite(victoryTime))
                ||!won&&(victoryDepth!=-1||victoryTime!=-1))
            throw new IllegalArgumentException("Invalid cooperative endgame receipt");
    }

    public boolean canVoteFinish(int slot){
        if(slot<0||slot>1||active()!=this||won||ascending()||failed()||amuletHolder<0||floor.locked||rescue!=null||activeAnkhRecoveryOutstanding()
                ||Dungeon.branch!=0||inputs.paused()||inputs.mode()!=CoopActorInputs.Mode.EXPLORATION||hasThreat()
                ||life[slot]!=Life.ACTIVE)return false;
        Hero h=heroes()[slot];
        return h.isAlive()&&!frozen(h)&&!h.rooted
                &&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Stasis.StasisBuff.class)==null;
    }

    public boolean votedFinish(){
        if(amuletHolder<0||won||failed())return false;
        for(int slot=0;slot<2;slot++){
            if(life[slot]==Life.LOST)continue;
            if(!canVoteFinish(slot)||!inputs.finishVote(slot))return false;
        }
        return true;
    }

    void finishVictory(){
        if(Actor.processing()||!votedFinish())throw new IllegalStateException("Invalid endgame boundary");
        settleVictory();
    }

    void finishSurfaceVictory(com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition transition){
        if(Actor.processing()||!ascending()||Dungeon.depth!=1||transition==null||transition!=votedTransition()
                ||transition.type!=com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.SURFACE)
            throw new IllegalStateException("Invalid surface victory");
        settleVictory();
    }

    private void settleVictory(){
        validateEndgame();
        Dungeon.updateLevelExplored();
        won=true;victoryDepth=Dungeon.depth;victoryTime=Actor.absoluteTime();
        com.shatteredpixel.shatteredpixeldungeon.Statistics.gameWon=true;
        // No single-player scene, global Rankings submit, slot deletion or saving outside the room.
        inputs.invalidateWorldInput();
        validateEndgame();
    }

    public enum Life { ACTIVE, DOWNED, LOST }
    public static final float BLEEDOUT_TIME = 5f;
    public static final float RESCUE_TIME = 1f;
    public static final float RESCUE_GUARD_TIME = 1f;
    private final Life[] life = {Life.ACTIVE, Life.ACTIVE};
    private final Bleedout[] expiries = new Bleedout[2];
    // Authority-only diagnostic capability; no network input or normal room creation enables this.
    private boolean diagnosticUnblessed;
    private int nextAnkhToken=1;
    private static final class AnkhOffer {
        final int token;
        int death; // rebased only by a native prison phase relocation of the downed body
        final Ankh ankh;
        Item first,second;
        boolean confirmed,expired;
        AnkhOffer(int token,int death,Ankh ankh){this.token=token;this.death=death;this.ankh=ankh;}
    }
    private final AnkhOffer[] ankhOffers=new AnkhOffer[2];
    void enableDiagnosticUnblessed(){
        if(Actor.processing()||active()!=this||!bothActive())throw new IllegalStateException("Not a stable diagnostic boundary");
        diagnosticUnblessed=true;
    }
    public int ankhOfferToken(int slot){return ankhOffers[slot]==null?0:ankhOffers[slot].token;}
    public boolean ankhConfirmed(int slot){return ankhOffers[slot]!=null&&ankhOffers[slot].confirmed;}
    public boolean ankhExpired(int slot){return ankhOffers[slot]!=null&&ankhOffers[slot].expired;}
    public boolean awaitingAnkhDecision(){
        return life[0]!=Life.ACTIVE&&life[1]!=Life.ACTIVE&&(ankhOffers[0]!=null||ankhOffers[1]!=null);
    }
    private boolean activeAnkhRecoveryOutstanding(){
        return diagnosticUnblessed&&(life[0]==Life.ACTIVE&&primary.belongings.lostInventory()
                ||life[1]==Life.ACTIVE&&companion.belongings.lostInventory()
                // A pre-Amulet native reserved decision is also a pending
                // recovery obligation; claiming the Amulet would invalidate it.
                ||life[0]==Life.DOWNED&&ankhOffers[0]!=null||life[1]==Life.DOWNED&&ankhOffers[1]!=null);
    }
    /** A native mutation may invalidate a reserved physical capability.
     * Do not leave a both-downed room waiting on an impossible choice. */
    int invalidAnkhOfferSlot(){
        for(int i=0;i<2;i++)if(ankhOffers[i]!=null&&!validAnkhOffer(i,ankhOffers[i]))return i;
        return -1;
    }
    void invalidateAnkhOffer(int slot){
        AnkhOffer o=ankhOffers[slot];
        if(o==null)return;
        if(life[slot]!=Life.DOWNED){clearAnkhOffer(slot);return;}
        if(o.expired||life[1-slot]!=Life.ACTIVE)loseUnrescued(slot);else clearAnkhOffer(slot);
    }
    /** First native sewer arena only. Its seal changes only the entrance,
     * and both actual bosses retain the existing floor through their death.
     * Other scripted arenas/return encounters require individual custody audits. */
    private boolean firstSewerArena(){
        if(Dungeon.depth!=5||Dungeon.branch!=0
                ||floor.getClass()!=com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel.class)return false;
        int bossCount=0;
        for(Mob mob:floor.mobs)if(mob.isAlive()&&isRewardBoss(mob)){
            if(mob.getClass()!=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo.class
                    &&mob.getClass()!=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WarriorBoss.class)return false;
            bossCount++;
        }
        if(com.shatteredpixel.shatteredpixeldungeon.Statistics.subLimation[0])return !floor.locked&&bossCount==0;
        return floor.locked&&bossCount==1;
    }
    private boolean prisonArena(){
        return Dungeon.depth==10&&Dungeon.branch==0
                &&(floor.getClass()==PrisonBossLevel.class||floor.getClass()==PrisonNewBossLevel.class);
    }
    private boolean firstPrisonArena(){
        if(!prisonArena())return false;
        if(floor instanceof PrisonBossLevel){
            PrisonBossLevel.State state=((PrisonBossLevel)floor).state();
            if(state==PrisonBossLevel.State.WON)return !floor.locked;
            if(state==PrisonBossLevel.State.FIGHT_PAUSE)return floor.locked&&!com.shatteredpixel.shatteredpixeldungeon.Statistics.subLimation[1];
            if(state!=PrisonBossLevel.State.FIGHT_START&&state!=PrisonBossLevel.State.FIGHT_ARENA)return false;
        }else{
            PrisonNewBossLevel.State state=((PrisonNewBossLevel)floor).state;
            if(state==PrisonNewBossLevel.State.WON)return !floor.locked;
            if(state!=PrisonNewBossLevel.State.FIGHT)return false;
        }
        if(!floor.locked||com.shatteredpixel.shatteredpixeldungeon.Statistics.subLimation[1])return false;
        for(Mob mob:floor.mobs)if((floor instanceof PrisonBossLevel?mob.getClass()==Tengu.class:mob.getClass()==RogueBoss.class)
                &&Actor.findById(mob.id())==mob)return true;
        return false;
    }
    /** Ordinary native first D15 arena, never an Amulet return encounter.
     * The two original variants have distinct sealed combat bounds. */
    private boolean cavesArena(){
        return Dungeon.depth==15&&Dungeon.branch==0
                &&(floor.getClass()==CavesBossLevel.class||floor.getClass()==HuntressBossLevel.class);
    }
    private boolean firstCavesArena(){
        if(!cavesArena())return false;
        BlacksmithArena arena=(BlacksmithArena)floor;
        if(arena.blacksmithEncounter().phase()!=BlacksmithEncounter.AVAILABLE)return false;
        if(!floor.locked)return arena.ordinaryBossDefeated();
        if(arena.ordinaryBossDefeated())return false;
        for(Mob mob:floor.mobs)if((floor instanceof CavesBossLevel?mob.getClass()==DM300.class:mob.getClass()==HuntressBoss.class)
                &&Actor.findById(mob.id())==mob&&mob.isAlive())return true;
        return false;
    }
    private boolean cityArena(){
        return Dungeon.depth==20&&Dungeon.branch==0&&floor.getClass()==CityBossLevel.class;
    }
    private boolean firstCityArena(){
        return cityArena()&&((CityBossLevel)floor).coopOrdinaryKingArena();
    }
    private boolean firstHallsArena(){
        return Dungeon.depth==25&&Dungeon.branch==0&&floor.getClass()==HallsBossLevel.class
                &&((HallsBossLevel)floor).coopOrdinaryYogArena();
    }
    private boolean firstLastFloor(){
        return Dungeon.depth==26&&Dungeon.branch==0&&floor.getClass()==LastLevel.class
                &&!floor.locked&&com.shatteredpixel.shatteredpixeldungeon.Statistics.subLimation[4];
    }
    private boolean sealedCombatCell(int c){
        if(!floor.locked)return true;
        // The native King clears throne loot on death. The canonical
        // throne is solid, but never reserve a marker on that coordinate
        // even if a supported older map used walkable decoration there.
        if(cityArena())return c!=CityBossLevel.throne&&((CityBossLevel)floor).coopArenaCell(c);
        if(!cavesArena())return true;
        return floor instanceof CavesBossLevel?((CavesBossLevel)floor).containsCombatCell(c)
                :((HuntressBossLevel)floor).coopSealedCombatCell(c);
    }
    private boolean ankhRoomAllowed(Hero h){
        return diagnosticUnblessed&&Dungeon.branch==0&&!ascending()
                &&(!Dungeon.bossLevel()&&!floor.locked
                    &&floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel
                    ||(firstSewerArena()||firstPrisonArena()||firstCavesArena()||firstCityArena()||firstHallsArena())&&(!floor.locked
                    ||h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor.class)!=null)||firstLastFloor())
                &&amuletHolder<0&&!h.belongings.lostInventory()&&nextAnkhToken<Integer.MAX_VALUE;
    }

    /** The native prison phase changes its existing map and may relocate
     * downed bodies. The exact reserved Ankh/choice belongs to that same body,
     * not the coordinate from an old, now walled-off arena. */
    public void rebasePrisonAnkhOffer(Level level,Hero member,int oldCell){
        if(!diagnosticUnblessed||floor!=level||!prisonArena())return;
        int slot=slotOf(member);
        if(slot<0||life[slot]!=Life.DOWNED)return;
        AnkhOffer offer=ankhOffers[slot];
        if(offer!=null&&offer.death==oldCell&&legalCell(member.pos))offer.death=member.pos;
    }

    private int markerOwner(LostBackpack pack){
        for(int i=0;i<2;i++)if(pack.belongsToCoop(heroes()[i]))return i;
        throw new IllegalStateException("Unknown prison inventory marker owner");
    }
    private int rehomeMarker(int owner,int previous){
        Hero h=heroes()[owner],peer=heroes()[1-owner];
        int anchor=life[owner]!=Life.LOST?h.pos:peer.pos;
        if(!floor.insideMap(anchor)||!floor.passable[anchor]||floor.pit[anchor])
            throw new IllegalStateException("No native prison arrival for inventory owner");
        java.util.ArrayDeque<Integer> queue=new java.util.ArrayDeque<>();
        boolean[] seen=new boolean[floor.length()];seen[anchor]=true;queue.add(anchor);
        int best=-1,fallback=-1;
        while(!queue.isEmpty()){
            int c=queue.removeFirst();
            if(markerCell(c)){
                if(c==previous)return c; // same valid tile and connected component
                if(fallback<0)fallback=c;
                if(best<0&&Actor.findChar(c)==null&&floor.heaps.get(c)==null)best=c;
            }
            for(int step:new int[]{-1,1,-floor.width(),floor.width()}){
                int n=c+step;
                if(n>=0&&n<floor.length()&&floor.insideMap(n)&&floor.adjacent(c,n)&&!seen[n]
                        &&floor.passable[n]&&!floor.pit[n]&&(!floor.solid[n]||floor.map[n]==Terrain.DOOR)){
                    seen[n]=true;queue.add(n);
                }
            }
        }
        return best>=0?best:fallback;
    }
    /** Only called within the native D10 arena phase after flag maps and
     * party relocation, before that actor boundary publishes/checkpoints.
     * Ordinary native stored loot still follows the original delayed drop.
     * Rehome only unique physical packs, never create a new pack. */
    public void rehomePrisonAnkhMarkers(Level level,java.util.List<Item> nativeStored){
        if(!diagnosticUnblessed||floor!=level||!prisonArena())return;
        LostBackpack[] packs=new LostBackpack[2];int[] previous={-1,-1};
        for(Heap heap:floor.heaps.valueList())for(Item item:heap.items.toArray(new Item[0]))
            if(LostBackpack.isCoopMarker(item)){
                LostBackpack pack=(LostBackpack)item;int i=markerOwner(pack);
                if(packs[i]!=null)throw new IllegalStateException("Duplicate prison inventory marker");
                packs[i]=pack;previous[i]=heap.pos;heap.remove(pack);
            }
        java.util.Iterator<Item> it=nativeStored.iterator();
        while(it.hasNext()){
            Item item=it.next();
            if(LostBackpack.isCoopMarker(item)){
                LostBackpack pack=(LostBackpack)item;int i=markerOwner(pack);
                if(packs[i]!=null)throw new IllegalStateException("Duplicate stored prison inventory marker");
                packs[i]=pack;it.remove();
            }
        }
        for(int i=0;i<2;i++)if(packs[i]!=null){
            int cell=rehomeMarker(i,previous[i]);
            if(cell<0||!heroes()[i].belongings.lostInventory())
                throw new IllegalStateException("No safe native prison inventory marker placement");
            Heap heap=floor.drop(packs[i],cell);
            if(heap==null||heap.pos!=cell||!heap.items.contains(packs[i]))
                throw new IllegalStateException("Native prison inventory marker placement failed");
        }
    }
    private boolean keeper(Hero h,Item item){
        return item!=null&&!(item instanceof Ankh)&&!(item instanceof Bag)&&item.quantity()>0
                &&item.whaleOwner()==0&&!item.isExtractionRaidLoot()&&ownerOf(item)==h&&h.belongings.contains(item);
    }
    int[] ankhKeepHandles(int slot){
        if(ankhOffers[slot]==null)return new int[0];
        Hero owner=heroes()[slot];ArrayList<Integer> out=new ArrayList<>();
        for(Item item:owner.belongings)if(keeper(owner,item)){
            int handle=itemAccess().inventoryHandle(item,owner,slot);if(handle>0)out.add(handle);
        }
        return out.stream().mapToInt(Integer::intValue).toArray();
    }
    private Item ankhKeepItem(int slot,int handle){
        if(handle<=0)return null;
        Hero h=heroes()[slot];
        for(Item item:h.belongings)if(keeper(h,item)&&itemAccess().inventoryHandle(item,h,slot)==handle)return item;
        return null;
    }
    private boolean ownedAnkh(Hero h,Ankh a){
        return a!=null&&a.getClass()==Ankh.class&&a.quantity()==1&&!a.isBlessed()
                &&a.whaleOwner()==0&&!a.isExtractionRaidLoot()&&ownerOf(a)==h&&h.belongings.backpack.contains(a);
    }
    private boolean markerCell(int c){
        if(!legalCell(c)||floor.solid[c]||floor.plants.get(c)!=null||floor.getTransition(c)!=null||!sealedCombatCell(c))return false;
        // The final native unique item requires top-of-heap pickup.
        // Never bury it beneath a marker, even for a later LOST spectator.
        if(firstLastFloor()&&c==LastLevel.AMULET_POS)return false;
        Heap heap=floor.heaps.get(c);
        if(heap==null)return true;
        if(heap.type!=Heap.Type.HEAP)return false;
        for(Item item:heap.items)if(LostBackpack.isCoopMarker(item)
                ||firstLastFloor()&&item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.Amulet.class)return false;
        return true;
    }
    /** Native death location is preferred; if a second owner died on an existing
     * unique marker or another unsafe pickup tile, keep both recoverable using
     * the nearest connected safe heap rather than burying a marker under it. */
    private int packLanding(int death){
        if(!floor.insideMap(death)||floor.pit[death])return -1;
        java.util.ArrayDeque<Integer> queue=new java.util.ArrayDeque<>();
        boolean[] seen=new boolean[floor.length()];seen[death]=true;queue.add(death);
        while(!queue.isEmpty()){
            int c=queue.removeFirst();
            if(markerCell(c)&&(c==death||Actor.findChar(c)==null))return c;
            for(int delta:new int[]{-1,1,-floor.width(),floor.width()}){
                int n=c+delta;
                if(n>=0&&n<floor.length()&&floor.insideMap(n)&&floor.adjacent(n,c)&&!seen[n]
                        &&floor.passable[n]&&(!floor.solid[n]||floor.map[n]==Terrain.DOOR)&&!floor.pit[n]){
                    seen[n]=true;queue.add(n);
                }
            }
        }
        return -1;
    }
    private java.util.BitSet respawnWarnings(){
        java.util.BitSet warnings=new java.util.BitSet(floor.length());
        if(floor.locked&&firstSewerArena()){
            for(Mob mob:floor.mobs)if(mob.isAlive()){
                int[] cells;
                if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo)
                    cells=((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo)mob).coopWarningCells();
                else if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WarriorBoss)
                    cells=((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WarriorBoss)mob).coopWarningCells();
                else continue;
                for(int cell:cells)warnings.set(cell);
                for(int c=0;c<floor.length();c++)if(floor.distance(c,mob.pos)<=2)warnings.set(c);
            }
        }
        if(floor.locked&&firstPrisonArena()){
            for(Mob mob:floor.mobs)if(mob.isAlive()&&mob.alignment==Char.Alignment.ENEMY){
                if(mob instanceof Tengu||mob instanceof RogueBoss)
                    for(int c=0;c<floor.length();c++)if(floor.distance(c,mob.pos)<=2)warnings.set(c);
                if(mob instanceof Tengu)for(Tengu.ShockerAbility shocker:mob.buffs(Tengu.ShockerAbility.class))
                    for(int c=0;c<floor.length();c++)if(floor.distance(c,shocker.shockerPos)<=1)warnings.set(c);
                if(mob instanceof Tengu)for(Tengu.BombAbility bomb:mob.buffs(Tengu.BombAbility.class)){
                    int origin=bomb.bombPos;if(origin<0||origin>=floor.length())continue;
                    java.util.ArrayDeque<Integer> queue=new java.util.ArrayDeque<>();
                    int[] distance=new int[floor.length()];java.util.Arrays.fill(distance,-1);
                    distance[origin]=0;queue.add(origin);
                    while(!queue.isEmpty()){
                        int c=queue.removeFirst();warnings.set(c);
                        if(distance[c]>=2)continue;
                        for(int step:com.watabou.utils.PathFinder.NEIGHBOURS8){
                            int n=c+step;
                            if(n>=0&&n<floor.length()&&floor.insideMap(n)&&floor.adjacent(c,n)&&!floor.solid[n]&&distance[n]<0){
                                distance[n]=distance[c]+1;queue.add(n);
                            }
                        }
                    }
                }
            }
            // Native fire advances at most one octagonal step on its next
            // scheduled spread. Avoid all neighbours of current flames as a
            // conservative immediate landing margin, without advancing the wave.
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob fire=floor.blobs.get(Tengu.FireAbility.FireBlob.class);
            if(fire!=null&&fire.cur!=null)for(int c=0;c<fire.cur.length;c++)if(fire.cur[c]>0)
                for(int step:com.watabou.utils.PathFinder.NEIGHBOURS8){
                    int n=c+step;
                    if(n>=0&&n<floor.length()&&floor.insideMap(n)&&floor.adjacent(c,n))warnings.set(n);
                }
        }
        if(floor.locked&&firstCavesArena()){
            for(Mob mob:floor.mobs)if(mob.isAlive()){
                if(mob instanceof DM300||mob instanceof HuntressBoss)
                    for(int c=0;c<floor.length();c++)if(floor.distance(c,mob.pos)<=2)warnings.set(c);
                if(mob instanceof DM300){
                    for(DM300.FallingRockBuff rock:mob.buffs(DM300.FallingRockBuff.class))
                        for(int c:rock.warningCells())if(c>=0&&c<floor.length())warnings.set(c);
                    for(DM300.PendingCoopGas gas:mob.buffs(DM300.PendingCoopGas.class))
                        for(int c:gas.warningCells())if(c>=0&&c<floor.length()){
                            warnings.set(c);
                            // Native gas may diffuse on its next actor tick.
                            for(int step:com.watabou.utils.PathFinder.NEIGHBOURS8){
                                int n=c+step;
                                if(n>=0&&n<floor.length()&&floor.insideMap(n)&&floor.adjacent(c,n))warnings.set(n);
                            }
                        }
                }else if(mob instanceof Pylon&&mob.alignment==Char.Alignment.ENEMY){
                    for(int c:((Pylon)mob).nextShockCells())if(c>=0&&c<floor.length())warnings.set(c);
                    for(int c=0;c<floor.length();c++)if(floor.distance(c,mob.pos)<=1)warnings.set(c);
                }else if(mob instanceof HuntressBoss){
                    HuntressBoss hunt=(HuntressBoss)mob;
                    for(int c:hunt.coopGaleWarningCells())if(c>=0&&c<floor.length())warnings.set(c);
                    if(hunt.plantHuntState()==HuntressBoss.PlantHuntState.SELECTED){
                        int at=hunt.markedPlantCell();
                        if(at>=0&&at<floor.length())for(int c=0;c<floor.length();c++)if(floor.distance(c,at)<=1)warnings.set(c);
                    }
                }
            }
        }
        if(floor.locked&&firstCityArena()){
            for(Mob mob:floor.mobs)if(mob instanceof DwarfKing&&mob.isAlive()){
                for(int c=0;c<floor.length();c++)if(floor.distance(c,mob.pos)<=2)warnings.set(c);
                // Native Summoning may spawn on an occupied pedestal's
                // neighbouring square; preserve the live Buff and its clock.
                for(int origin:((DwarfKing)mob).coopSummoningCells())
                    if(origin>=0&&origin<floor.length())
                        for(int c=0;c<floor.length();c++)if(floor.distance(c,origin)<=1)warnings.set(c);
            }
        }
        if(floor.locked&&firstHallsArena()){
            for(Mob mob:floor.mobs)if(mob.isAlive()){
                if(mob instanceof YogDzewa||mob instanceof YogFist)
                    for(int c=0;c<floor.length();c++)if(floor.distance(c,mob.pos)<=2)warnings.set(c);
                int[] cells;
                if(mob instanceof YogDzewa)cells=((YogDzewa)mob).coopBeamWarningCells();
                else if(mob instanceof YogDzewa.YogEye)cells=((YogDzewa.YogEye)mob).coopWarningCells();
                else if(mob instanceof YogDzewa.YogRipper)cells=new int[]{((YogDzewa.YogRipper)mob).coopWarningCell()};
                else continue;
                for(int c:cells)if(c>=0&&c<floor.length())warnings.set(c);
            }
        }
        return warnings;
    }
    private boolean safeRespawn(int c,int death,java.util.BitSet warnings){
        if(c==death||warnings.get(c)||!markerCell(c)||floor.heaps.get(c)!=null||Actor.findChar(c)!=null
                ||c==primary.pos||c==companion.pos)return false;
        // Native plain landing only: no environmental reset, trample, hazard or stair.
        int terrain=floor.map[c];
        if(terrain!=Terrain.EMPTY&&terrain!=Terrain.EMPTY_DECO&&terrain!=Terrain.GRASS)return false;
        for(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob b:floor.blobs.values())
            if(b.cur!=null&&c<b.cur.length&&b.cur[c]>0)return false;
        for(Mob m:floor.mobs)if(m.isAlive()&&m.alignment==Char.Alignment.ENEMY&&floor.distance(c,m.pos)<=1)return false;
        return true;
    }
    /** Shared floor is never rebuilt. A reachable safe tile is selected deterministically,
     * remote from the original physical pack; no occupancy or hidden view mutation. */
    private int respawnCell(int death){
        if(!markerCell(death))return -1;
        java.util.BitSet warnings=respawnWarnings();
        int[] distance=new int[floor.length()];java.util.Arrays.fill(distance,-1);
        java.util.ArrayDeque<Integer> queue=new java.util.ArrayDeque<>();queue.add(death);distance[death]=0;
        int best=-1;
        while(!queue.isEmpty()){
            int c=queue.removeFirst();
            if(safeRespawn(c,death,warnings)&&(best<0||distance[c]>distance[best]))best=c;
            for(int step:new int[]{-1,1,-floor.width(),floor.width()}){
                int n=c+step;
                if(n>=0&&n<floor.length()&&floor.insideMap(n)&&floor.adjacent(n,c)&&distance[n]<0
                        &&floor.passable[n]&&!floor.pit[n]&&(!floor.solid[n]||floor.map[n]==Terrain.DOOR)){
                    distance[n]=distance[c]+1;queue.add(n);
                }
            }
        }
        return best;
    }
    private void openAnkhOffer(int slot){
        Hero h=heroes()[slot];
        if(!ankhRoomAllowed(h))return;
        int landing=packLanding(h.pos);if(landing<0||respawnCell(landing)<0)return;
        for(Item item:h.belongings)if(item instanceof Ankh&&ownedAnkh(h,(Ankh)item)){
            ankhOffers[slot]=new AnkhOffer(nextAnkhToken++,h.pos,(Ankh)item);
            inputs.setAnkhDecisionAllowed(slot,true);return;
        }
    }
    private void clearAnkhOffer(int slot){ankhOffers[slot]=null;inputs.setAnkhDecisionAllowed(slot,false);}
    private boolean validAnkhOffer(int slot,AnkhOffer o){
        Hero h=heroes()[slot];
        return diagnosticUnblessed&&o!=null&&o.token>0&&o.token<nextAnkhToken
                &&life[slot]==Life.DOWNED&&h.pos==o.death&&ownedAnkh(h,o.ankh)&&!h.belongings.lostInventory()
                &&(o.first==null||keeper(h,o.first))&&(o.second==null||keeper(h,o.second))
                &&(o.first==null||o.first!=o.second)&&(o.confirmed||o.first==null&&o.second==null);
    }
    private void loseUnrescued(int slot){
        clearAnkhOffer(slot);
        if(expiries[slot]!=null){Actor.remove(expiries[slot]);expiries[slot]=null;}
        cancelRescue(slot);life[slot]=Life.LOST;inputs.setSpectator(slot,true);
    }
    /** Applies only at a stable authority boundary, not as a native Hero action.
     * Confirmation reserves exact objects. Until the team rescue deadline it uses no item or time. */
    boolean decideAnkh(int slot,CoopActorInputs.Intent intent){
        AnkhOffer o=ankhOffers[slot];
        if(Actor.processing()||!validAnkhOffer(slot,o)||intent.epoch!=inputs.epoch())return false;
        if(intent.kind==Kind.ANKH_DECLINE){
            if(o.expired||life[1-slot]!=Life.ACTIVE)loseUnrescued(slot);
            else clearAnkhOffer(slot);
            return true;
        }
        if(intent.kind!=Kind.ANKH_CONFIRM)return false;
        Item first=ankhKeepItem(slot,intent.cell),second=ankhKeepItem(slot,intent.quantity);
        if(intent.cell>0&&first==null||intent.quantity>0&&second==null||first!=null&&first==second)return false;
        o.first=first;o.second=second;o.confirmed=true;
        if(o.expired||life[1-slot]!=Life.ACTIVE)return commitUnblessed(slot);
        return true;
    }
    int confirmedNoRescuer(){
        if(!awaitingAnkhDecision())return -1;
        for(int i=0;i<2;i++)if(ankhConfirmed(i))return i;
        return -1;
    }
    boolean commitUnblessed(int slot){
        AnkhOffer o=ankhOffers[slot];Hero h=heroes()[slot];
        int landing=o==null?-1:packLanding(o.death);
        int destination=landing<0?-1:respawnCell(landing);
        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor lock=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor.class);
        if(!validAnkhOffer(slot,o)||!o.confirmed||destination<0||!ankhRoomAllowed(h)
                ||floor.locked&&lock==null
                ||!h.belongings.selectKeptForCoop(o.first,o.second)){
            loseUnrescued(slot);return false;
        }
        // All failure-prone eligibility checks precede consuming this exact physical Ankh.
        o.ankh.detach(h.belongings.backpack);
        com.shatteredpixel.shatteredpixeldungeon.Statistics.ankhsUsed++;
        com.shatteredpixel.shatteredpixeldungeon.journal.Catalog.countUse(Ankh.class);
        if(expiries[slot]!=null){Actor.remove(expiries[slot]);expiries[slot]=null;}
        cancelRescue(slot);clearAnkhOffer(slot);life[slot]=Life.ACTIVE;
        float debt=Math.max(0,h.cooldown());
        boolean rogueArena=floor.locked&&floor instanceof PrisonNewBossLevel
                &&((PrisonNewBossLevel)floor).state==PrisonNewBossLevel.State.FIGHT;
        RogueBoss.BLiness oldSight=h.buff(RogueBoss.BLiness.class);
        Float sightDebt=oldSight==null?null:pausedBuffs.get(oldSight);
        h.pos=destination;h.resurrect();Reason.restoreAfterFullResurrection(h);((Char)h).onRescuedFromZeroHP();
        if(rogueArena){
            RogueBoss.BLiness sight=Buff.affect(h,RogueBoss.BLiness.class);
            if(sightDebt!=null)Actor.rebaseCoopActor(sight,sightDebt);
        }
        if(floor.locked){
            // Native revivePersists retains the exact seal buff; an owner who
            // spent time downed may not regain more than the surviving peer.
            if(h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor.class)!=lock)
                throw new IllegalStateException("Native seal buff did not persist");
            lock.constrainAllowance(heroes()[1-slot].buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor.class));
        }
        Actor.rebaseCoopActor(h,debt);
        for(Buff buff:h.buffs()){
            Float old=pausedBuffs.remove(buff);
            if(old!=null)Actor.rebaseCoopActor(buff,old);
        }
        pausedBuffs.entrySet().removeIf(e->e.getKey().target==h);
        LostBackpack pack=LostBackpack.forCoop(h);
        Heap heap=floor.drop(pack,landing);
        if(heap==null||heap.pos!=landing||!heap.items.contains(pack))throw new IllegalStateException("Native pack placement failed");
        inputs.setDowned(slot,false);refreshVision();return true;
    }
    private static int itemOrdinal(Hero h,Item item){
        if(item==null)return -1;
        int i=0;for(Item owned:h.belongings){if(owned==item)return i;i++;}
        throw new IllegalStateException("Missing unblessed offer item");
    }
    private static Item itemAtOrdinal(Hero h,int index){
        if(index==-1)return null;
        for(Item owned:h.belongings)if(index--==0)return owned;
        throw new IllegalArgumentException("Invalid unblessed offer item");
    }
    private final float[] guardUntil = {-1, -1};
    private final Map<Buff, Float> pausedBuffs = new IdentityHashMap<>();
    private Rescue rescue;
    private float lastThreat = Float.NEGATIVE_INFINITY;
    private java.util.HashSet<Integer> visibleThreats = new java.util.HashSet<>();
    private java.util.HashSet<Integer> closeThreats = new java.util.HashSet<>();

    private CoopParty(Level floor, Hero primary, Hero companion,boolean privateVision) {
        this.privateVision=privateVision;
        this.floor = floor;
        this.primary = primary;
        this.companion = companion;
        inputs = new CoopActorInputs(primary, companion);
    }

    public static CoopParty attach(Level floor, Hero primary, Hero companion, int companionCell) {
        return attach(floor,primary,companion,companionCell,false);
    }
    /** Internal room creation contract. Existing public server entry never
     * selects private vision until its full policy is audited. */
    public static CoopParty attach(Level floor, Hero primary, Hero companion, int companionCell,boolean privateVision) {
        if (installed != null || floor == null || floor != Dungeon.level || primary == null
                || primary != Dungeon.hero || companion == null || companion == primary
                || !primary.isAlive() || !companion.isAlive()
                || !Actor.chars().contains(primary) || Actor.chars().contains(companion)
                || companionCell < 0 || companionCell >= floor.length()
                || !floor.insideMap(companionCell) || !floor.passable[companionCell]
                || floor.pit[companionCell] || floor.traps.get(companionCell) != null
                || Actor.findChar(companionCell) != null) {
            throw new IllegalArgumentException("Invalid cooperative floor or companion spawn");
        }
        CoopParty party = new CoopParty(floor, primary, companion,privateVision);
        companion.pos = companionCell;
        Actor.add(companion);
        installed = party;
        try {
            party.seedPersonalTypes();
            TowerPotionRules.onCoopArrival(party);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChaosMagicEnergy.syncForCurrentFloor();
            party.refreshFloorForesight();
            party.refreshVision();
        } catch (RuntimeException | Error failure) {
            party.close();
            throw failure;
        }
        return party;
    }

    /** Snapshot of room-owned state, not network connections or queued user inputs. */
    public Bundle checkpoint(Map<Integer,Level> visited){
        if(active()!=this||Actor.processing())throw new IllegalStateException("Busy cooperative room");
        TowerPotionRules.validateCoopCustody(this);
        LostBackpack.validateCoopMarkers(visited.values(),primary,companion);
        ShadowClone.validateRestored(visited.values(),primary,companion);
        for(Level other:visited.values()){
            if(other!=floor)com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.validateCoopRetainedFloor(other);
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.validateRestored(other,primary,companion);
            SmokeBomb.validateRestored(other,primary,companion);
            Feint.validateRestored(other,primary,companion,other==floor);
            Challenge.validateRestored(other,primary,companion,other==floor);
            DeathMark.validateRestored(other,primary,companion);
        }
        SpiritHawk.validateRestored(visited.values(),primary,companion);
        validateEndgame();
        Bundle b=new Bundle();b.put("generation",floorGeneration);b.put("inputs",inputs.checkpoint());
        b.put("personal_maps",personalMapsCheckpoint(visited));
        b.put("private_vision",privateVision);
        if(privateVision)b.put("personal_type_knowledge",personalTypeCheckpoint());
        b.put("mastery_unlocked",masteryUnlocked);
        b.put("crown_unlocked",crownUnlocked);
        b.put("resource_budget",resourceBudgetVersion);b.put("strength_sources",sharedStrengthSources);
        b.put("wealth_ledger",wealthLedger.checkpoint());
        b.put("amulet_holder",amuletHolder);b.put("won",won);b.put("victory_depth",victoryDepth);b.put("victory_time",victoryTime);
        if(ascending())b.put("ascent",ascent.checkpoint());
        b.put("life",new String[]{life[0].name(),life[1].name()});b.put("guard",guardUntil);
        b.put("view",new int[]{primary.viewDistance,companion.viewDistance});
        b.put("has_threat",Float.isFinite(lastThreat));if(Float.isFinite(lastThreat))b.put("last_threat",lastThreat);
        b.put("visible",visibleThreats.stream().mapToInt(Integer::intValue).toArray());
        b.put("close",closeThreats.stream().mapToInt(Integer::intValue).toArray());
        Bundle debts=new Bundle();
        for(Map.Entry<Buff,Float> e:pausedBuffs.entrySet()){
            if(e.getKey().target!=null&&e.getKey().target.buffs().contains(e.getKey()))
                debts.put(Integer.toString(e.getKey().id()),e.getValue());
        }
        b.put("buff_debts",debts);
        for(int i=0;i<2;i++)if(expiries[i]!=null){
            Bundle timer=new Bundle();expiries[i].storeInBundle(timer);timer.put("deadline",expiries[i].deadline);
            b.put("bleedout_"+i,timer);
        }
        if(diagnosticUnblessed){
            b.put("diagnostic_unblessed",true);b.put("next_ankh_token",nextAnkhToken);
            for(int i=0;i<2;i++)if(ankhOffers[i]!=null){
                AnkhOffer o=ankhOffers[i];Hero h=heroes()[i];
                if(!validAnkhOffer(i,o)||o.expired!=(expiries[i]==null))
                    throw new IllegalStateException("Invalid unblessed offer checkpoint");
                Bundle row=new Bundle();row.put("token",o.token);row.put("death",o.death);
                row.put("ankh",itemOrdinal(h,o.ankh));row.put("first",itemOrdinal(h,o.first));row.put("second",itemOrdinal(h,o.second));
                row.put("confirmed",o.confirmed);row.put("expired",o.expired);b.put("ankh_offer_"+i,row);
            }
        }
        if(rescue!=null){
            Bundle timer=new Bundle();rescue.storeInBundle(timer);timer.put("source",rescue.source);timer.put("target",rescue.target);
            timer.put("action",rescue.actionId);timer.put("started",rescue.started);timer.put("finish",rescue.finish);
            timer.put("source_cell",rescue.sourceCell);timer.put("target_cell",rescue.targetCell);
            int index=0,found=-1;
            for(Item item:heroes()[rescue.source].belongings){if(item==rescue.potion)found=index;index++;}
            if(found<0)throw new IllegalStateException("Rescue potion no longer owned");
            timer.put("potion",found);b.put("rescue",timer);
        }
        validateWarReturns();
        b.put("next_war_return",nextWarReturnId);b.put("war_returns",warReturns.values());
        b.put("next_pending_read",nextPendingReadToken);
        for(int i=0;i<2;i++)if(pendingReads[i]!=null){
            if(life[i]!=Life.ACTIVE||pendingReadTokens[i]<=0||heroes()[i].belongings.contains(pendingReads[i]))
                throw new IllegalStateException("Invalid pending scroll checkpoint");
            b.put("pending_read_"+i,pendingReads[i]);b.put("pending_read_token_"+i,pendingReadTokens[i]);
            if(pendingStones[i]!=null)b.put("pending_stone_"+i,pendingStones[i].bundle());
            if(pendingMetamorphs[i]!=null){
                if(!pendingMetamorphs[i].valid(heroes()[i]))throw new IllegalStateException("Invalid pending talent selection");
                b.put("pending_metamorph_"+i,pendingMetamorphs[i].bundle());
            }
        }
        for(int i=0;i<2;i++)if(divination[i].serial>0){
            Bundle report=new Bundle();report.put("serial",divination[i].serial);
            report.put("names",divination[i].names.toArray(new String[0]));report.put("images",divination[i].images());
            b.put("divination_"+i,report);
        }
        b.put("ledger",ledger.checkpoint());b.put("combat",combatStats.checkpoint(visited));b.put("shops",shopBook.checkpoint(visited));
        return b;
    }

    /** Install two already decoded heroes, then reconstruct exact suspended deadlines. */
    public static CoopParty restoreCheckpoint(Level floor,Hero primary,Hero companion,Bundle b,
                                               Bundle schedule,Map<Integer,Level> visited){
        LostBackpack.validateCoopMarkers(visited.values(),primary,companion);
        if(installed!=null||floor!=Dungeon.level||primary!=Dungeon.hero||primary==companion
                ||!Actor.chars().contains(primary)||!Actor.chars().contains(companion)||Actor.processing())
            throw new IllegalArgumentException("Invalid restored party");
        ShadowClone.validateRestored(visited.values(),primary,companion);
        for(Level other:visited.values()){
            if(other!=floor)com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.validateCoopRetainedFloor(other);
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.validateRestored(other,primary,companion);
            SmokeBomb.validateRestored(other,primary,companion);
            Feint.validateRestored(other,primary,companion,other==floor);
            Challenge.validateRestored(other,primary,companion,other==floor);
            DeathMark.validateRestored(other,primary,companion);
        }
        SpiritHawk.validateRestored(visited.values(),primary,companion);
        boolean privateVision=b.contains("private_vision")&&b.getBoolean("private_vision");
        if(privateVision&&!b.contains("personal_maps"))throw new IllegalArgumentException("Private vision lacks authoritative memory");
        CoopParty p=new CoopParty(floor,primary,companion,privateVision);
        if(privateVision){
            if(!b.contains("personal_type_knowledge"))throw new IllegalArgumentException("Missing private type knowledge");
            p.restorePersonalTypes(b.getBundle("personal_type_knowledge"));
        }
        String[] states=b.getStringArray("life");float[] guard=b.getFloatArray("guard");int[] view=b.getIntArray("view");
        long generation=b.getLong("generation");
        if(states==null||states.length!=2||guard==null||guard.length!=2||view==null||view.length!=2
                ||generation<0||generation>=Long.MAX_VALUE-1)throw new IllegalArgumentException("Invalid saved party fields");
        p.floorGeneration=generation+1; // restart is a new stream; stale packets cannot cross it
        // Legacy normal rooms never acquire retroactive private memory from
        // team visited/mapped. Only actual observations after restore are known.
        if(b.contains("personal_maps"))p.restorePersonalMaps(b.getBundle("personal_maps"),visited);
        boolean[] down=new boolean[2],lost=new boolean[2];
        for(int i=0;i<2;i++){
            p.life[i]=Life.valueOf(states[i]);
            if((p.life[i]==Life.ACTIVE)!=(p.heroes()[i].HP>0)||!Float.isFinite(guard[i])||view[i]<=0)
                throw new IllegalArgumentException("Invalid saved player life");
            p.guardUntil[i]=guard[i];p.heroes()[i].viewDistance=view[i];
            p.heroes()[i].fieldOfView=new boolean[floor.length()];
            down[i]=p.life[i]!=Life.ACTIVE;lost[i]=p.life[i]==Life.LOST;
        }
        if(b.contains("wealth_ledger"))p.wealthLedger.restore(b.getBundle("wealth_ledger"));
        p.resourceBudgetVersion=b.contains("resource_budget")?b.getInt("resource_budget"):0;
        p.sharedStrengthSources=b.contains("strength_sources")?b.getInt("strength_sources"):0;
        if(!com.shatteredpixel.shatteredpixeldungeon.items.CoopResourceBudget.supported(p.resourceBudgetVersion)
                ||p.resourceBudgetVersion==0&&p.sharedStrengthSources!=0
                ||p.resourceBudgetVersion!=0&&(Dungeon.contentProfile==null||(p.sharedStrengthSources&~com.shatteredpixel.shatteredpixeldungeon.items.CoopResourceBudget.strengthSources(Dungeon.seed,Dungeon.contentProfile.challenges))!=0))
            throw new IllegalArgumentException("Invalid saved resource budget");
        p.amuletHolder=b.contains("amulet_holder")?b.getInt("amulet_holder"):-1;
        p.won=b.getBoolean("won");
        p.victoryDepth=b.contains("victory_depth")?b.getInt("victory_depth"):-1;
        p.victoryTime=b.contains("victory_time")?b.getFloat("victory_time"):-1;
        p.validateEndgame();
        p.inputs.restoreCheckpoint(b.getBundle("inputs"),down,lost);
        installed=p;
        try{
            TowerPotionRules.validateCoopCustody(p);
            p.nextPendingReadToken=b.contains("next_pending_read")?b.getInt("next_pending_read"):1;
            if(p.nextPendingReadToken<=0)throw new IllegalArgumentException("Invalid read sequence");
            for(int i=0;i<2;i++){
                boolean stone=b.contains("pending_stone_"+i),metamorph=b.contains("pending_metamorph_"+i);
                if((stone||metamorph)&&!b.contains("pending_read_"+i)||stone&&metamorph)
                    throw new IllegalArgumentException("Unowned saved selection");
                if(!b.contains("pending_read_"+i))continue;
                com.watabou.utils.Bundlable item=b.get("pending_read_"+i);
                int token=b.getInt("pending_read_token_"+i);
                if(!(item instanceof Item)||p.life[i]!=Life.ACTIVE||token<=0||token>=p.nextPendingReadToken||token==p.pendingReadTokens[1-i])
                    throw new IllegalArgumentException("Invalid saved pending selection");
                Item unit=(Item)item;
                if(unit.quantity()!=1||p.heroes()[i].belongings.contains(unit)||unit.whaleOwner()!=0||unit.isExtractionRaidLoot())
                    throw new IllegalArgumentException("Invalid detached selection unit");
                if(stone){
                    if(!stoneSelectionSource(unit))
                        throw new IllegalArgumentException("Invalid detached rune");
                    p.pendingStones[i]=com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.Selection.load(
                            b.getBundle("pending_stone_"+i),p,p.heroes()[i],token);
                }else{
                    if(!(unit instanceof com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll)
                            ||metamorph!=(unit.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis.class)
                            ||!metamorph&&!((com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll)unit).knownTargetScrollForCoop())
                        throw new IllegalArgumentException("Invalid detached scroll");
                    if(metamorph)p.pendingMetamorphs[i]=CoopMetamorph.Selection.load(b.getBundle("pending_metamorph_"+i),p.heroes()[i]);
                }
                p.pendingReads[i]=unit;p.pendingReadTokens[i]=token;p.inputs.setPendingRead(i,true);
            }
            p.nextWarReturnId=b.contains("next_war_return")?b.getLong("next_war_return"):1L;
            if(b.contains("war_returns"))for(com.watabou.utils.Bundlable entry:b.getCollection("war_returns")){
                if(!(entry instanceof WarReturn))throw new IllegalArgumentException("Invalid War return record");
                WarReturn r=(WarReturn)entry;
                if(p.warReturns.put(r.id,r)!=null)throw new IllegalArgumentException("Duplicate War return identity");
            }
            p.validateWarReturns();
            for(int i=0;i<2;i++)if(b.contains("divination_"+i)){
                Bundle report=b.getBundle("divination_"+i);
                int serial=report.getInt("serial");
                if(serial<=0)throw new IllegalArgumentException("Invalid saved divination serial");
                p.divination[i]=new DivinationReport(serial,report.getStringArray("names"),report.getIntArray("images"));
            }
            if(b.contains("ascent"))p.ascent.restore(b.getBundle("ascent"));
            else if(com.shatteredpixel.shatteredpixeldungeon.Statistics.highestAscent!=0)
                throw new IllegalArgumentException("Missing native ascent state");
            p.validateEndgame();
            Bundle debts=b.getBundle("buff_debts");
            for(String key:debts.getKeys()){
                Actor a=Actor.findById(Integer.parseInt(key));float value=debts.getFloat(key);
                if(!(a instanceof Buff)||!p.incapacitated(((Buff)a).target)||!Float.isFinite(value)||value<0)
                    throw new IllegalArgumentException("Invalid suspended buff");
                p.pausedBuffs.put((Buff)a,value);
            }
            p.diagnosticUnblessed=b.getBoolean("diagnostic_unblessed");
            p.nextAnkhToken=p.diagnosticUnblessed?b.getInt("next_ankh_token"):1;
            if(p.nextAnkhToken<=0)throw new IllegalArgumentException("Invalid unblessed token sequence");
            for(int i=0;i<2;i++)if(b.contains("ankh_offer_"+i)){
                Bundle row=b.getBundle("ankh_offer_"+i);Hero h=p.heroes()[i];
                Item item=itemAtOrdinal(h,row.getInt("ankh"));
                if(!(item instanceof Ankh))throw new IllegalArgumentException("Missing physical unblessed Ankh");
                AnkhOffer o=new AnkhOffer(row.getInt("token"),row.getInt("death"),(Ankh)item);
                o.first=itemAtOrdinal(h,row.getInt("first"));o.second=itemAtOrdinal(h,row.getInt("second"));
                o.expired=row.getBoolean("expired");o.confirmed=row.getBoolean("confirmed");
                if(!p.validAnkhOffer(i,o)||o.expired==b.contains("bleedout_"+i)
                        ||o.token==p.ankhOfferToken(1-i))throw new IllegalArgumentException("Invalid unblessed offer");
                p.ankhOffers[i]=o;p.inputs.setAnkhDecisionAllowed(i,true);
            }
            for(int i=0;i<2;i++){
                String key="bleedout_"+i;
                if(b.contains(key)){
                    Bundle timer=b.getBundle(key);
                    if(p.life[i]!=Life.DOWNED||!Float.isFinite(timer.getFloat("deadline")))throw new IllegalArgumentException("Invalid bleedout");
                    Bleedout expiry=new Bleedout(p,i,timer.getFloat("deadline"));expiry.restoreFromBundle(timer);
                    p.expiries[i]=expiry;Actor.add(expiry);
                }else if(p.life[i]==Life.DOWNED&&!p.ankhExpired(i))throw new IllegalArgumentException("Missing bleedout");
            }
            if(b.contains("rescue")){
                Bundle r=b.getBundle("rescue");int source=r.getInt("source"),target=r.getInt("target");
                if(source<0||source>1||target!=1-source||p.life[source]!=Life.ACTIVE||p.life[target]!=Life.DOWNED)
                    throw new IllegalArgumentException("Invalid rescue roles");
                int at=r.getInt("potion"),index=0;PotionOfHealing potion=null;
                for(Item item:p.heroes()[source].belongings)if(index++==at&&item instanceof PotionOfHealing)potion=(PotionOfHealing)item;
                if(potion==null||!Float.isFinite(r.getFloat("started"))||!Float.isFinite(r.getFloat("finish")))
                    throw new IllegalArgumentException("Missing rescue potion");
                p.rescue=new Rescue(p,source,target,r.getLong("action"),r.getInt("source_cell"),r.getInt("target_cell"),
                        potion,r.getFloat("started"),r.getFloat("finish"));
                p.rescue.restoreFromBundle(r);Actor.add(p.rescue);
            }
            p.lastThreat=b.getBoolean("has_threat")?b.getFloat("last_threat"):Float.NEGATIVE_INFINITY;
            for(int id:b.getIntArray("visible"))p.visibleThreats.add(id);
            for(int id:b.getIntArray("close"))p.closeThreats.add(id);
            p.ledger.restoreCheckpoint(b.getBundle("ledger"));
            p.masteryUnlocked=b.getBoolean("mastery_unlocked");
            p.crownUnlocked=b.getBoolean("crown_unlocked");
            if(p.crownUnlocked&&!p.ledger.defeatedAt(20,0))throw new IllegalArgumentException("Crown without native boss receipt");
            if(p.masteryUnlocked&&!p.ledger.defeatedAt(10,0))throw new IllegalArgumentException("Mastery without native boss receipt");
            p.combatStats.restoreCheckpoint(b.getBundle("combat"),visited);
            p.shopBook.restoreCheckpoint(b.getBundle("shops"),visited);
            // Tower has a native controller stored by the level rather
            // than by its mobs/buffs. Bind it on the restored actor graph
            // at local time zero; then validate exact saved actor deadlines.
            // The generated-run branch gate remains unchanged.
            if(floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel)
                floor.onBeforeActorInit();
            Actor.restoreCoopClock(schedule);
            Actor.validateCoopSchedule(schedule);
            if(p.won&&Math.abs(p.victoryTime-Actor.absoluteTime())>.0001f)throw new IllegalArgumentException("Victory clock changed");
            p.refreshFloorForesight();
            p.refreshVision();
            return p;
        }catch(RuntimeException|Error failure){installed=null;throw failure;}
    }

    public static CoopParty active() {
        CoopParty party = installed;
        if (party == null || Dungeon.level != party.floor || Dungeon.hero != party.primary
                || Actor.findById(party.primary.id()) != party.primary
                || Actor.findById(party.companion.id()) != party.companion) return null;
        return party;
    }

    /** Identity-based ownership; never infer ownership from the main player. */
    public Hero ownerOf(Item item) {
        if (item == null) return null;
        for (Hero h : heroes()) {
            for (Item owned : h.belongings) {
                if (owned == item) return h;
                if (owned instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff
                        && ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff) owned).wand() == item) return h;
            }
        }
        return null;
    }

    /** Called by Actor.clear; a floor replacement must explicitly install a new party. */
    static void floorRegistryCleared() {
        if (installed != null) installed.inputs.invalidateWorldInput();
        installed = null;
    }

    /** Optional native City return boss. No single seat, spectator, rescue
     * obligation, unowned Amulet or unsafe arena can start the encounter. */
    public boolean canVoteReturnBoss(int slot,int id){
        if(slot<0||slot>1||active()!=this||won||failed()||!ascending()||amuletHolder<0
                ||Dungeon.depth!=20||Dungeon.branch!=0||!(floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel)
                ||floor.locked||rescue!=null||activeAnkhRecoveryOutstanding()||!bothActive()
                ||inputs.paused()||inputs.mode()!=CoopActorInputs.Mode.EXPLORATION||hasThreat()
                ||heroes()[amuletHolder].belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.Amulet.class)==null)return false;
        com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel city=
                (com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel)floor;
        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ShopBoss npc=city.coopReturnNpc();
        if(npc==null||npc.id()!=id||!city.coopCanStartReturn(npc))return false;
        if(npc.invisible!=0||!npc.isVisibleEnemyForHero())return false;
        for(Hero h:heroes()){
            if(!h.isAlive()||frozen(h)||h.rooted||h.belongings.lostInventory()||hasPendingRead(h)
                    ||h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Stasis.StasisBuff.class)!=null
                    ||Actor.findChar(h.pos)!=h||!city.coopArenaCell(h.pos)||!floor.passable[h.pos]||floor.pit[h.pos]
                    ||!floor.adjacent(h.pos,npc.pos)||h.fieldOfView==null||!h.fieldOfView[npc.pos])return false;
        }
        return true;
    }

    public int eligibleReturnBoss(int slot){
        if(!(floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel))return -1;
        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ShopBoss npc=
                ((com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel)floor).coopReturnNpc();
        return npc!=null&&canVoteReturnBoss(slot,npc.id())?npc.id():-1;
    }

    public int votedReturnBoss(){
        int id=inputs.returnBossVote(0);
        return id>0&&id==inputs.returnBossVote(1)&&canVoteReturnBoss(0,id)&&canVoteReturnBoss(1,id)?id:-1;
    }

    public boolean startReturnBoss(int id){
        if(Actor.processing()||id<=0||id!=votedReturnBoss())return false;
        return ((com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel)floor).coopStartReturn(id);
    }

    public boolean canVoteAscent(int slot,int cell){
        if(slot<0||slot>1||active()!=this||won||ascending()||amuletHolder<0||Dungeon.depth!=25||Dungeon.branch!=0||activeAnkhRecoveryOutstanding()
                ||!(floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel)||floor.locked||rescue!=null
                ||failed()||inputs.paused()||inputs.mode()!=CoopActorInputs.Mode.EXPLORATION||hasThreat()
                ||life[slot]!=Life.ACTIVE||cell<0||cell>=floor.length())return false;
        Hero h=heroes()[slot];
        com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition stair=floor.getTransition(cell);
        return h.isAlive()&&!frozen(h)&&!h.rooted&&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Stasis.StasisBuff.class)==null
                &&stair!=null&&stair.type==com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_ENTRANCE
                &&stair.destDepth==24&&stair.destBranch==0&&legalCell(stair.cell())
                &&(stair.inside(floor,h.pos)||floor.adjacent(h.pos,stair.cell()));
    }

    // Authority-only diagnostic capability. No network input or normal room
    // creation enables this until native mining actors/NPC UI are fully ported.
    private boolean miningDiagnostic;
    public boolean miningDiagnostic(){return miningDiagnostic;}
    public void enableMiningDiagnostic(){
        if(Actor.processing()||active()!=this||com.badlogic.gdx.Gdx.app!=null)
            throw new IllegalStateException("Not a stable mining diagnostic boundary");
        miningDiagnostic=true;
    }
    private boolean validMiningTransition(com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition t){
        if(!miningDiagnostic||!bothActive()||primary.belongings.lostInventory()||companion.belongings.lostInventory()
                ||activeAnkhRecoveryOutstanding()||ascending()
                ||Dungeon.depth<12||Dungeon.depth>14||t.destDepth!=Dungeon.depth
                ||!com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.coopMiningReady(this))return false;
        com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type entry=
                com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.BRANCH_EXIT;
        com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type exit=
                com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.BRANCH_ENTRANCE;
        if(Dungeon.branch==0){
            if(floor.getClass()!=com.shatteredpixel.shatteredpixeldungeon.levels.CavesLevel.class
                    ||t.type!=entry||t.destType!=exit||t.destBranch!=1
                    ||com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.started())return false;
            // Native entry also requires the actual live quest giver.
            for(Mob mob:floor.mobs)if(mob.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.class
                    &&mob.isAlive()&&Actor.findById(mob.id())==mob)return true;
            return false;
        }
        return Dungeon.branch==1&&floor.getClass()==com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel.class
                &&t.type==exit&&t.destType==entry&&t.destBranch==0
                &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.started();
    }
    /** Both active members must independently consent to the same actual stair.
     * LOST spectators cannot vote and never obstruct the surviving member.
     * Mainline ordinary transitions only: special branch/scene paths remain closed. */
    public com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition votedTransition() {
        if (active() != this || won || failed() || floor.locked || rescue != null || inputs.paused()
                || inputs.mode() != CoopActorInputs.Mode.EXPLORATION || hasThreat() || Dungeon.branch != 0&&!miningDiagnostic)
            return null;
        com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition chosen = null;
        boolean onStair = false;
        for (int slot = 0; slot < 2; slot++) {
            if (life[slot] == Life.LOST) continue;
            Hero h = heroes()[slot];
            if (life[slot] != Life.ACTIVE || !h.isAlive() || frozen(h) || h.rooted
                    || h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Stasis.StasisBuff.class) != null)
                return null;
            int vote = inputs.transitionVote(slot);
            if (inputs.fallVote(slot) || vote < 0 || vote >= floor.length()) return null;
            com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition transition = floor.getTransition(vote);
            if (transition == null || chosen != null && transition != chosen
                    || !(transition.inside(floor, h.pos) || floor.adjacent(h.pos, transition.cell()))) return null;
            chosen = transition;
            onStair |= transition.inside(floor, h.pos);
        }
        if(!onStair||chosen==null||!legalCell(chosen.cell()))return null;
        if(Dungeon.branch!=0||chosen.destBranch!=0)
            return validMiningTransition(chosen)?chosen:null;
        if(chosen.type==com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.SURFACE){
            return !activeAnkhRecoveryOutstanding()&&ascending()&&amuletHolder>=0&&Dungeon.depth==1&&chosen.destDepth==0&&com.shatteredpixel.shatteredpixeldungeon.Statistics.highestAscent==1?chosen:null;
        }
        if (chosen.destDepth < 1 || chosen.destDepth > 26
                || Math.abs(chosen.destDepth - Dungeon.depth) != 1
                || chosen.type != com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT
                && chosen.type != com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_ENTRANCE)
            return null;
        // An adjacent vote may not bypass a physically locked exit.
        if (!legalCell(chosen.cell())) return null;
        if (chosen.type == com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT
                && Dungeon.bossLevel()) {
            for (Mob mob : floor.mobs) if (mob.isAlive() && isRewardBoss(mob)) return null;
        }
        // Starting the optional ascent is separate from an ordinary stair vote.
        if (!ascending()&&amuletHolder>=0&&floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel
                &&chosen.type==com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_ENTRANCE){
            for(int slot=0;slot<2;slot++)if(life[slot]!=Life.LOST
                    &&(!inputs.ascentVote(slot)||!canVoteAscent(slot,inputs.transitionVote(slot))))return null;
        }else for(int slot=0;slot<2;slot++)if(inputs.ascentVote(slot))return null;
        return chosen;
    }

    /** A deliberate pit descent is a separate vote, never an ordinary move
     * or a single-player scene switch. All active seats stand adjacent to
     * the same visible chasm and independently agree to fall together. */
    public boolean canVoteFall(int slot,int cell){
        if(slot<0||slot>1||active()!=this||won||failed()||ascending()||floor.locked||rescue!=null
                ||inputs.paused()||inputs.mode()!=CoopActorInputs.Mode.EXPLORATION||hasThreat()||Dungeon.branch!=0
                ||Dungeon.depth<1||Dungeon.depth>=25||Dungeon.bossLevel()
                ||!(floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel)
                ||life[slot]!=Life.ACTIVE||!floor.insideMap(cell)||!floor.pit[cell]||floor.solid[cell]
                ||floor.getTransition(cell)!=null||Actor.findChar(cell)!=null)return false;
        Hero h=heroes()[slot];
        return h.isAlive()&&!frozen(h)&&!h.rooted&&!h.flying
                &&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Stasis.StasisBuff.class)==null
                &&h.fieldOfView!=null&&h.fieldOfView[cell]&&legalCell(h.pos)&&floor.adjacent(h.pos,cell);
    }

    public int votedFallCell(){
        int cell=-1;
        for(int slot=0;slot<2;slot++){
            if(life[slot]==Life.LOST)continue;
            int vote=inputs.transitionVote(slot);
            if(!inputs.fallVote(slot)||!canVoteFall(slot,vote)||cell>=0&&vote!=cell)return -1;
            cell=vote;
        }
        return cell;
    }

    public void leaveForFall(int cell){
        if(cell<0||cell!=votedFallCell()||Actor.processing())
            throw new IllegalStateException("Invalid cooperative fall");
        leaveFloor();
    }

    public void leaveForTransition(com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition transition) {
        if (transition == null || transition != votedTransition() || Actor.processing())
            throw new IllegalStateException("Invalid cooperative transition");
        if(Dungeon.branch!=transition.destBranch){
            if(!validMiningTransition(transition))
                throw new IllegalStateException("Invalid cooperative mine transition");
            if(Dungeon.branch==0)
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.start();
            else com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.completeForCoop(this);
        }
        if(!ascending()&&amuletHolder>=0&&Dungeon.depth==25&&transition.destDepth==24)ascent.begin();
        leaveFloor();
    }

    private final ArrayList<com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.Drone> migratingDrones=new ArrayList<>();
    private final ArrayList<com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.Decoyman> migratingDecoys=new ArrayList<>();
    private final ArrayList<ShadowClone.ShadowAlly> migratingShadows=new ArrayList<>();
    private final ArrayList<SpiritHawk.HawkAlly> migratingHawks=new ArrayList<>();
    private Level droneDepartureFloor;
    private void takeDronesForTransition(){
        if(!migratingDrones.isEmpty()||!migratingDecoys.isEmpty()||!migratingShadows.isEmpty()||!migratingHawks.isEmpty())throw new IllegalStateException("Incomplete owned ally transition");
        droneDepartureFloor=floor;
        for(Hero owner:heroes())if(life[slotOf(owner)]!=Life.LOST)
            for(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.Drone drone:
                    com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.coopDrones(owner)){
                drone.followHero();
                floor.mobs.remove(drone);
                migratingDrones.add(drone);
            }
        for(Hero owner:heroes())if(life[slotOf(owner)]!=Life.LOST)
            for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.Decoyman decoy:
                    com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.coopDecoys(owner)){
                decoy.clearDefensingPos();
                floor.mobs.remove(decoy);migratingDecoys.add(decoy);
            }
        for(Hero owner:heroes())if(life[slotOf(owner)]!=Life.LOST){
            ShadowClone.ShadowAlly shadow=ShadowClone.coopClone(owner);
            if(shadow!=null){
                shadow.clearDefensingPos();
                floor.mobs.remove(shadow);migratingShadows.add(shadow);
            }
        }
        for(Hero owner:heroes())if(life[slotOf(owner)]!=Life.LOST){
            SpiritHawk.HawkAlly hawk=SpiritHawk.coopHawk(owner);
            if(hawk!=null){hawk.clearDefensingPos();floor.mobs.remove(hawk);migratingHawks.add(hawk);}
        }
    }
    private void restoreDronesAfterTransition(){
        for(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.Drone drone:migratingDrones){
            Hero owner=(Hero)drone.summonOwner();
            if(owner==null)throw new IllegalStateException("Missing native drone owner");
            int cell=droneArrivalCell(owner.pos);
            if(cell<0){
                // Never overlap a hero or trigger an occupied trap. If not even
                // one reachable safe tile exists, preserve the drone on its source floor.
                droneDepartureFloor.mobs.add(drone);
                continue;
            }
            drone.pos=cell;
            drone.fieldOfView=new boolean[floor.length()];
            floor.mobs.add(drone);
            Actor.add(drone);
        }
        for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.Decoyman decoy:migratingDecoys){
            Hero owner=(Hero)decoy.summonOwner();
            if(owner==null)throw new IllegalStateException("Missing native decoy owner");
            int cell=droneArrivalCell(owner.pos);
            if(cell<0){droneDepartureFloor.mobs.add(decoy);continue;}
            decoy.pos=cell;decoy.clearEnemy();decoy.state=decoy.WANDERING;decoy.fieldOfView=new boolean[floor.length()];
            floor.mobs.add(decoy);Actor.add(decoy);
        }
        for(ShadowClone.ShadowAlly shadow:migratingShadows){
            Hero owner=(Hero)shadow.summonOwner();
            if(owner==null)throw new IllegalStateException("Missing native shadow clone owner");
            int cell=droneArrivalCell(owner.pos);
            if(cell<0){droneDepartureFloor.mobs.add(shadow);continue;}
            shadow.pos=cell;shadow.clearEnemy();shadow.state=shadow.WANDERING;shadow.fieldOfView=new boolean[floor.length()];
            floor.mobs.add(shadow);Actor.add(shadow);
        }
        for(SpiritHawk.HawkAlly hawk:migratingHawks){
            Hero owner=(Hero)hawk.summonOwner();
            if(owner==null)throw new IllegalStateException("Missing native hawk owner");
            int cell=droneArrivalCell(owner.pos);
            if(cell<0){droneDepartureFloor.mobs.add(hawk);continue;}
            hawk.pos=cell;hawk.clearEnemy();hawk.state=hawk.WANDERING;hawk.fieldOfView=new boolean[floor.length()];
            floor.mobs.add(hawk);Actor.add(hawk);
        }
        migratingShadows.clear();migratingHawks.clear();migratingDecoys.clear();migratingDrones.clear();droneDepartureFloor=null;
    }
    private int droneArrivalCell(int origin){
        java.util.ArrayDeque<Integer> queue=new java.util.ArrayDeque<>();
        java.util.BitSet visited=new java.util.BitSet(floor.length());
        queue.add(origin);visited.set(origin);
        while(!queue.isEmpty()){
            int cell=queue.removeFirst();
            if(cell!=origin&&com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.safeDroneCell(floor,cell))return cell;
            for(int offset:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int next=cell+offset;
                if(!floor.insideMap(next)||!floor.adjacent(cell,next)||visited.get(next)
                        ||floor.pit[next]||floor.solid[next]||!floor.passable[next])continue;
                visited.set(next);queue.addLast(next);
            }
        }
        return -1;
    }

    private void leaveFloor(){
        ChaosMagicFury.cancelForCoopFloorDeparture();
        for(Hero h:heroes())Challenge.finishForCoop(h,true);
        for (Hero h : heroes()) {
            Level.beforeCoopTransition(h);
            h.interrupt();
            h.curAction = h.lastAction = null;
        }
        pausedBuffs.keySet().removeIf(b -> b.target == null || !b.target.buffs().contains(b));
        Dungeon.updateLevelExplored();
        floor.onBeforeLevelLeave();
        for(Mob mob:floor.mobs.toArray(new Mob[0]))
            if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage)
                ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage)mob).foldForCoopTransition(this);
            else if(mob instanceof Feint.AfterImage)mob.destroyWithoutRewards();
        takeDronesForTransition();
        Actor.normalizeCoopFloorTimes();
        Dungeon.detachCoopFloor();
    }

    /** Re-register the existing party, never resurrecting a LOST actor. */
    public void arriveOnFloor(Level destination, int companionCell) {
        if (installed != null || destination != Dungeon.level || Dungeon.hero != primary
                || Actor.findById(primary.id()) != primary || Actor.chars().contains(companion))
            throw new IllegalStateException("Invalid cooperative arrival");
        mappingCells.clear();mappingRevealed=false;
        floor = destination;
        if (life[1] == Life.ACTIVE && (!legalCell(companionCell)
                || Actor.findChar(companionCell) != null && !(life[0] == Life.LOST && Actor.findChar(companionCell) == primary)))
            throw new IllegalStateException("No safe companion arrival");
        companion.pos = life[1] == Life.LOST ? primary.pos : companionCell;
        Actor.add(companion);
        installed = this;
        TowerPotionRules.onCoopArrival(this);
        refreshFloorForesight();
        floorGeneration++;
        restoreDronesAfterTransition();
        for (Hero h : heroes()) {
            h.curAction = h.lastAction = null;
            h.fieldOfView = new boolean[floor.length()];
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light light = h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light.class);
            h.viewDistance = light == null ? floor.viewDistance : Math.max(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light.DISTANCE, floor.viewDistance);
            if (light != null && h.viewDistance == com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light.DISTANCE
                    && Dungeon.isChallenged(Challenges.HARSH_ENVIRONMENT) && Dungeon.isChallenged(Challenges.DARKNESS)) h.viewDistance = 4;
        }
        visibleThreats.clear(); closeThreats.clear();
        lastThreat = Float.NEGATIVE_INFINITY;
        inputs.changeMode(CoopActorInputs.Mode.EXPLORATION);
        inputs.invalidateWorldInput();
        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChaosMagicEnergy.syncForCurrentFloor();
        refreshVision();
        if(ascending())ascent.onArrive();
    }

    public Hero[] heroes() { return new Hero[]{primary, companion}; }
    public CoopActorInputs inputs() { return inputs; }
    public boolean contains(Char ch) { return ch == primary || ch == companion; }

    /** A room option, not a faction change. Enemy AI, ally targeting and
     * PvE combat accounting retain the original shared team alignment. */
    public boolean friendlyFire(){return inputs.friendlyFire();}
    public boolean friendlyPair(Char source,Char target){
        return source!=null&&target!=null&&source!=target&&contains(source)&&contains(target);
    }
    public boolean friendlyTarget(Char source,Char target){
        return friendlyFire()&&friendlyPair(source,target)&&!incapacitated(source)&&!incapacitated(target)
                &&source.isAlive()&&target.isAlive();
    }
    public static boolean attackTarget(Char source,Char target){
        CoopParty party=active();
        return Actor.isHostile(source,target)||party!=null&&party.friendlyTarget(source,target);
    }
    public boolean blocksFriendlyEffect(Char source,Char target){
        return friendlyPair(source,target)&&!friendlyFire();
    }
    public void noteFriendlyAction(Char source,Char target){
        if(friendlyTarget(source,target))lastThreat=Actor.absoluteTime();
    }
    /** For known player-attributed damage only; do not make traps or unknown
     * mixed environmental hazards harmless or suppress self-inflicted damage. */
    public boolean blocksFriendlyDamage(Hero victim,Object source){
        return blocksFriendlyEffect(combatStats.originFor(victim,source),victim);
    }
    public void friendlyDamage(Hero victim,Object source){
        noteFriendlyAction(combatStats.originFor(victim,source),victim);
    }

    public Life life(int slot) { return life[slot]; }

    /** The room is sealed once, but each living actor owns its own passive-effect timer. */
    public void lockMembers(boolean locked) {
        for (int slot=0; slot<2; slot++) {
            Hero member = heroes()[slot];
            if (locked && life[slot] != Life.LOST) Buff.affect(member, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor.class);
            if (!locked) {
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor lock = member.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor.class);
                if (lock != null) {
                    pausedBuffs.remove(lock);
                    lock.detach();
                }
            }
        }
    }
    private void synchronizeRevivedLock(int slot) {
        if (!floor.locked) return;
        Hero member = heroes()[slot], survivor = heroes()[1-slot];
        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor lock = Buff.affect(member,
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor.class);
        if (lock != null) lock.synchronizeAllowance(survivor.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor.class));
    }

    public void extendBossLock(float time) {
        for (int slot=0; slot<2; slot++) {
            if (life[slot] != Life.ACTIVE) continue;
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor lock = heroes()[slot].buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor.class);
            if (lock != null) lock.addTime(time);
        }
    }
    public int slotOf(Char ch) { return ch == primary ? 0 : ch == companion ? 1 : -1; }
    public boolean incapacitated(Char ch) {
        int slot = slotOf(ch);
        return slot >= 0 && life[slot] != Life.ACTIVE;
    }
    public boolean lost(Char ch) {
        int slot = slotOf(ch);
        return slot >= 0 && life[slot] == Life.LOST;
    }
    public boolean bothActive() { return life[0] == Life.ACTIVE && life[1] == Life.ACTIVE; }
    public boolean failed() { return life[0] != Life.ACTIVE && life[1] != Life.ACTIVE&&!awaitingAnkhDecision(); }
    public float deadline(int slot) { return expiries[slot] == null ? -1 : expiries[slot].deadline; }
    public float guardUntil(int slot) { return guardUntil[slot]; }
    public Rescue rescue() { return rescue; }
    boolean suspended(Actor actor) {
        // Delayed environmental pitfall is associated with a hero for native
        // persistence, but it must still resolve if that anchor is downed.
        if(actor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap.DelayedPit)return false;
        if (actor instanceof Char) return incapacitated((Char) actor);
        return actor instanceof Buff && incapacitated(((Buff) actor).target);
    }

    /** Native terminal HP reached, after ordinary automatic resurrection opportunities. */
    public void defeat(Hero hero) {
        int slot = slotOf(hero);
        if (slot < 0 || active() != this || hero.sprite != null) throw new IllegalStateException("Not a cooperative hero");
        if (life[slot] != Life.ACTIVE) return;
        hero.HP = 0;
        hero.interrupt();
        life[slot] = Life.DOWNED;
        Challenge.finishForCoop(hero,false);
        if(pendingReads[slot]!=null)clearPendingRead(slot); // already consumed, never recreated
        guardUntil[slot] = -1;
        inputs.setDowned(slot, true);
        cancelRescue(slot);
        for (Buff b : hero.buffs()) if(!(b instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap.DelayedPit))pausedBuffs.put(b, Math.max(0f, b.cooldown()));
        // No rescue from an invalid/pit cell. Never call the single-player
        // death routine, which would delete the entire game.
        if (!floor.insideMap(hero.pos) || floor.pit[hero.pos] || floor.invalidHeroPos(hero.pos)) {
            life[slot] = Life.LOST;
            inputs.setSpectator(slot, true);
            return;
        }
        Bleedout expiry = new Bleedout(this, slot, Actor.absoluteTime() + BLEEDOUT_TIME);
        expiries[slot] = expiry;
        Actor.addDelayed(expiry, BLEEDOUT_TIME);
        openAnkhOffer(slot);
    }

    /** A buff that itself caused defeat still settles its native tick before suspension. */
    void settlePausedBuff(Actor current){
        if(!(current instanceof Buff))return;
        Buff buff=(Buff)current;
        if(pausedBuffs.containsKey(buff)){
            if(buff.target==null||!buff.target.buffs().contains(buff))pausedBuffs.remove(buff);
            else pausedBuffs.put(buff,Math.max(0f,buff.cooldown()));
        }
    }

    private boolean frozen(Hero h) {
        return h.paralysed > 0 || h.buff(TimekeepersHourglass.timeFreeze.class) != null
                || h.buff(TimekeepersHourglass.timeStasis.class) != null
                || h.buff(Swiftthistle.TimeBubble.class) != null || h.buff(TimeStasis.class) != null;
    }
    private PotionOfHealing potion(Hero h) {
        for (Item item : h.belongings.backpack)
            if (CoopItemAccess.inventoryAvailable(h,item) && item.getClass() == PotionOfHealing.class && item.quantity() > 0
                    && ((PotionOfHealing) item).isKnown()) return (PotionOfHealing) item;
        return null;
    }
    /** Recipient-private eligibility, based on the same native validation as the action.
     * Only known healing potion availability is disclosed, never an unknown item's class. */
    public enum RescueEligibility {
        NOT_DOWNED, NOT_ACTIVE, BUSY, TOO_FAR, TIME_FROZEN, NO_HEALING_CHALLENGE, NO_KNOWN_HEALING, TOO_LATE, READY
    }
    public RescueEligibility rescueEligibility(Hero h,Hero target){
        int source=slotOf(h),dest=slotOf(target);
        if(source<0||dest<0||source==dest||active()!=this||life[source]!=Life.ACTIVE||!h.isAlive())return RescueEligibility.NOT_ACTIVE;
        if(life[dest]!=Life.DOWNED)return RescueEligibility.NOT_DOWNED;
        if(rescue!=null||hasPendingRead(h))return RescueEligibility.BUSY;
        if(!floor.adjacent(h.pos,target.pos)||privateVision&&
                (h.fieldOfView==null||target.pos<0||target.pos>=h.fieldOfView.length||!h.fieldOfView[target.pos]))
            return RescueEligibility.TOO_FAR;
        if(frozen(h))return RescueEligibility.TIME_FROZEN;
        if(Dungeon.isChallenged(Challenges.NO_HEALING))return RescueEligibility.NO_HEALING_CHALLENGE;
        if(potion(h)==null)return RescueEligibility.NO_KNOWN_HEALING;
        if(expiries[dest]==null||Actor.absoluteTime()+Math.max(0,h.cooldown())+RESCUE_TIME>deadline(dest)+.0001f)
            return RescueEligibility.TOO_LATE;
        return RescueEligibility.READY;
    }
    public boolean canRescue(Hero h, Hero target) {
        return rescueEligibility(h,target)==RescueEligibility.READY;
    }
    public boolean startRescue(Hero h, Hero target, long actionId) {
        if (!Actor.isCurrentActor(h) || !canRescue(h, target)) return false;
        int source = slotOf(h), dest = slotOf(target);
        Rescue action = new Rescue(this, source, dest, actionId, h.pos, target.pos, potion(h),
                Actor.absoluteTime(), Actor.absoluteTime() + RESCUE_TIME);
        rescue = action;
        h.spendFixedActionTime(RESCUE_TIME);
        Actor.addDelayed(action, RESCUE_TIME);
        return true;
    }

    /** Cancel the channel, not the already committed native action time. */
    public Rescue cancelRescue(int involvedSlot) {
        Rescue action = rescue;
        if (action == null || (involvedSlot != action.source && involvedSlot != action.target)) return null;
        rescue = null;
        action.cancelled = true;
        Actor.remove(action);
        return action;
    }

    public void onDamage(Hero h) {
        int slot = slotOf(h);
        if (rescue != null && rescue.source == slot) cancelRescue(slot);
    }
    public void onMove(Hero h, int oldCell) {
        int slot = slotOf(h);
        if (rescue != null && oldCell != h.pos && (rescue.source == slot || rescue.target == slot))
            cancelRescue(slot);
        if (slot >= 0 && oldCell != h.pos && (inputs.transitionVote(slot) >= 0 || inputs.finishVote(slot)
                ||inputs.returnBossVote(0)>0||inputs.returnBossVote(1)>0))
            inputs.invalidateWorldInput();
    }
    public int guardDamage(Hero h, int damage, Object source, boolean unavoidable) {
        int slot = slotOf(h);
        if (slot >= 0 && !unavoidable && damage > 0 && guardUntil[slot] > Actor.absoluteTime()
                && source instanceof Mob && Actor.isHostile((Char)source, h))
            return damage / 2 + damage % 2;
        return damage;
    }

    public static abstract class TimedEvent extends Actor {
        final CoopParty party;
        public final int source, target;
        public final long actionId;
        public boolean succeeded, cancelled;
        TimedEvent(CoopParty party, int source, int target, long actionId, int priority) {
            this.party = party; this.source = source; this.target = target; this.actionId = actionId;
            actPriority = priority;
        }
    }
    public static final class Rescue extends TimedEvent {
        public final float started, finish;
        private final int sourceCell, targetCell;
        private final PotionOfHealing potion;
        Rescue(CoopParty party, int source, int target, long actionId, int sourceCell, int targetCell,
               PotionOfHealing potion, float started, float finish) {
            super(party, source, target, actionId, HERO_PRIO + 2);
            this.sourceCell = sourceCell; this.targetCell = targetCell; this.potion = potion;
            this.started = started; this.finish = finish;
        }
        @Override protected boolean act() {
            try {
                Hero h = party.heroes()[source], ally = party.heroes()[target];
                if (active() != party || party.rescue != this || party.life[source] != Life.ACTIVE
                        || party.life[target] != Life.DOWNED || h.pos != sourceCell || ally.pos != targetCell
                        || party.frozen(h) || !h.belongings.contains(potion) || !h.belongings.backpack.contains(potion)
                        || potion.quantity() <= 0 || !potion.isKnown()) {
                    cancelled = true;
                    return true;
                }
                potion.detach(h.belongings.backpack);
                party.revive(target);
                succeeded = true;
                return true;
            } finally {
                if (party.rescue == this) party.rescue = null;
                Actor.remove(this);
            }
        }
    }
    public static final class Bleedout extends TimedEvent {
        public final float deadline;
        Bleedout(CoopParty party, int slot, float deadline) {
            super(party, slot, slot, 0, HERO_PRIO + 1);
            this.deadline = deadline;
        }
        @Override protected boolean act() {
            if (active() == party && party.life[target] == Life.DOWNED && party.expiries[target] == this) {
                party.expiries[target] = null;
                party.cancelRescue(target);
                AnkhOffer o=party.ankhOffers[target];
                if(o==null)party.loseUnrescued(target);
                else if(!party.validAnkhOffer(target,o))party.loseUnrescued(target);
                else if(o.confirmed)party.commitUnblessed(target);
                else o.expired=true; // only the owner's private decision remains
                succeeded = true;
            }
            Actor.remove(this);
            return true;
        }
    }

    private void revive(int slot) {
        Hero hero = heroes()[slot];
        Bleedout expiry = expiries[slot];
        if (expiry == null || life[slot] != Life.DOWNED) throw new IllegalStateException("Invalid rescue completion");
        Actor.remove(expiry);
        expiries[slot] = null;
        clearAnkhOffer(slot);
        life[slot] = Life.ACTIVE;
        hero.HP = Math.max(1, (int)Math.ceil(hero.HT * .35));
        TowerPotionRules.moveExcessToGround(hero);
        ((Char) hero).onRescuedFromZeroHP();
        Reason.afterTeamRescue(hero);
        synchronizeRevivedLock(slot);
        // Resume native actor clocks without rewinding time. The incapacitated
        // hero cannot act, heal, or tick personal effects during the window.
        Actor.rebaseCoopActor(hero, Math.max(0, hero.cooldown()));
        for (Buff buff : hero.buffs()) {
            Float debt = pausedBuffs.remove(buff);
            Actor.rebaseCoopActor(buff, debt == null ? Math.max(0, buff.cooldown()) : debt);
        }
        guardUntil[slot] = Actor.absoluteTime() + RESCUE_GUARD_TIME;
        inputs.setDowned(slot, false);
    }

    private boolean legalCell(int cell) {
        return cell >= 0 && cell < floor.length() && floor.insideMap(cell)
                && floor.passable[cell] && !floor.pit[cell] && floor.traps.get(cell) == null;
    }

    /** BOSS is also used for control resistance on summons and phase props. */
    static boolean isRewardBoss(Char ch) {
        return ch instanceof Mob && Char.hasProp(ch, Char.Property.BOSS)
                && !Char.hasProp(ch, Char.Property.BOSS_MINION)
                && !(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RogueBoss.ShadowRogue)
                && !(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogFist)
                // GreatShoper's four phase subjects have native EXP zero;
                // the full encounter grants its one ash only on final victory.
                && !(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss)
                && !(ch instanceof com.shatteredpixel.shatteredpixeldungeon.custom.ch.boss.YogRealFist)
                && !(ch instanceof com.shatteredpixel.shatteredpixeldungeon.custom.ch.boss.SpellCaster)
                && !(ch instanceof com.shatteredpixel.shatteredpixeldungeon.custom.ch.boss.HDKSummon.HDKStatue)
                && !(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarEye)
                && !(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.PlagueGuard)
                && !(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.ElfWineCup)
                && !(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.GentlemanElfIllusion)
                && !(ch instanceof com.shatteredpixel.shatteredpixeldungeon.levels.minigame.whale.LittleWhale)
                && !(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TestStatue);
    }

    /** Only called after a registered native Boss actually leaves the actor registry. */
    void bossDefeated(int id, int cell) {
        if (active() != this || !ledger.registerBoss(Dungeon.depth, Dungeon.branch, id)) return;
        int chosen = -1;
        if (cell >= 0 && cell < floor.length()) {
            // Breadth-first over connected passable cells, including a possibly
            // impassable death cell as the search origin.
            java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
            boolean[] seen = new boolean[floor.length()];
            queue.add(cell); seen[cell] = true;
            while (!queue.isEmpty()) {
                int c = queue.removeFirst();
                Heap heap = floor.heaps.get(c);
                if (legalCell(c) && (heap == null || heap.type == Heap.Type.HEAP)) {
                    chosen = c; break;
                }
                for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
                    int x = c % floor.width() + dx, y = c / floor.width() + dy;
                    if (x < 0 || y < 0 || x >= floor.width() || y >= floor.height()) continue;
                    int n = x + y * floor.width();
                    if (!seen[n] && floor.insideMap(n) && floor.passable[n] && !floor.pit[n]) {
                        seen[n] = true; queue.add(n);
                    }
                }
            }
        }
        if (chosen < 0) ledger.collect(1); // no safe floor: retain the earned reward
        else floor.drop(new SoulEmberSeal(), chosen);
    }

    public void invalidateCoopItem(Item item){
        if(active()!=this||ownerOf(item)==null||!Actor.isCurrentActor(ownerOf(item)))
            throw new IllegalStateException("Not a native owner action");
        itemAccess.invalidate(item);
    }

    /** One native unique artifact's normal shop quota, not two per player. */
    public TimekeepersHourglass shopHourglass(){
        TimekeepersHourglass selected=null;
        for(Hero h:heroes()){
            TimekeepersHourglass glass=TimekeepersHourglass.coopSandTarget(h);
            if(glass!=null&&glass.sandBags<5&&(selected==null||glass.sandBags<selected.sandBags))selected=glass;
        }
        return selected;
    }
    public boolean supportsGearWellThrow(Item item,Hero owner){
        return active()==this&&contains(owner)&&CoopItemAccess.supportsGearWellThrow(item,owner);
    }
    public boolean mayGroundThrow(Hero owner){return canTrade(owner)&&!hasPendingRead(owner);}
    /** The original Champion swap is zero-time even during the conscious
     * owner's native Hourglass freeze. Stasis and all other immobilizing
     * controls retain the common strict trade/action gate. */
    private boolean championPersonalFreeze(Hero h){
        int slot=slotOf(h);
        if(slot<0||active()!=this||won||life[slot]!=Life.ACTIVE||!h.isAlive()||h.paralysed>0
                ||h.buff(TimekeepersHourglass.timeFreeze.class)==null
                ||h.buff(TimekeepersHourglass.timeStasis.class)!=null||h.buff(Swiftthistle.TimeBubble.class)!=null
                ||h.buff(TimeStasis.class)!=null)return false;
        for(int equipment=CoopEquipment.RING;equipment<=CoopEquipment.ARTIFACT;equipment++){
            Item item=CoopEquipment.at(h,equipment);
            if(item!=null&&item.getClass()==TimekeepersHourglass.class
                    &&((TimekeepersHourglass)item).coopStopAllowed(h))return true;
        }
        return false;
    }
    public boolean championSwapAllowed(Hero h){
        if(!(canTrade(h)||championPersonalFreeze(h))||hasPendingRead(h)||Dungeon.branch!=0||h.paralysed>0||WarCommander.protects(h)
                ||h.heroClass!=HeroClass.DUELIST||h.subClass!=HeroSubClass.CHAMPION||h.belongings.lostInventory()
                ||h.belongings.abilityWeapon!=null||h.belongings.thrownWeapon!=null
                ||h.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon.Charger.class)==null)return false;
        Item main=h.belongings.weapon,off=h.belongings.secondWep;
        return main!=off&&(main==null||ownerOf(main)==h&&CoopEquipment.weapon(main)&&CoopItemAccess.ordinary(main))
                &&(off==null||ownerOf(off)==h&&CoopEquipment.weapon(off)&&CoopItemAccess.ordinary(off))
                &&(off!=null||h.belongings.backpack.canReserveSecondaryWeaponSlot(main));
    }
    private boolean championSwapMatches(Hero h,int primary,int secondary){
        if(!championSwapAllowed(h))return false;
        Item main=h.belongings.weapon,off=h.belongings.secondWep;
        return (main==null?primary==0:primary>0&&itemAccess.inventoryHandle(main,h,slotOf(h))==primary)
                &&(off==null?secondary==0:secondary>0&&itemAccess.inventoryHandle(off,h,slotOf(h))==secondary);
    }
    private boolean championSwap(Hero h,int primary,int secondary){
        if(!Actor.isCurrentActor(h)||!championSwapMatches(h,primary,secondary))return false;
        com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon main=h.belongings.weapon,off=h.belongings.secondWep;
        boolean alternating=main!=null&&off!=null&&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AlternatingWeapons.consumePrimaryAttack(h);
        h.belongings.weapon=off;
        h.belongings.secondWep=main;
        h.belongings.onSecondaryWeaponChanged();
        if(alternating)com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AlternatingWeapons.trigger(h);
        if(main!=null)itemAccess.invalidate(main);
        if(off!=null)itemAccess.invalidate(off);
        Item.updateQuickslot();
        h.spendFixedActionTime(0);
        return true;
    }
    public boolean canHandleSeal(Hero owner){
        return canTrade(owner)&&!hasPendingRead(owner)&&Dungeon.branch==0&&!owner.belongings.lostInventory()
                &&owner.paralysed<=0&&!WarCommander.protects(owner);
    }
    public boolean canApplyResin(Hero owner){
        return canTrade(owner)&&!hasPendingRead(owner)&&Dungeon.branch==0;
    }
    boolean canTrade(Hero buyer) {
        int slot = slotOf(buyer);
        return slot >= 0 && active() == this && !won && life[slot] == Life.ACTIVE && buyer.isAlive() && !frozen(buyer);
    }
    static boolean supportedKey(Item item) {
        return item.getClass() == WornKey.class || item.getClass() == IronKey.class
                || item.getClass() == CrystalKey.class || item.getClass() == GoldenKey.class;
    }

    private Item pickupCandidate(Hero h, Kind kind,int handle) {
        if (!canTrade(h)) return null;
        Heap heap = floor.heaps.get(h.pos);
        Item item=CoopItemAccess.sharedGroundItem(heap,kind);
        if(item==null||kind==Kind.PICKUP_GOLD&&(long)Dungeon.gold+item.quantity()>Integer.MAX_VALUE
                ||kind==Kind.PICKUP_ENERGY&&(long)Dungeon.energy+item.quantity()>Integer.MAX_VALUE)return null;
        // Legacy direct authority fixtures may use -1; real socket clients
        // must supply a positive current handle (server validates that).
        return handle==-1||handle>0&&itemAccess.groundHandle(item,h.pos)==handle?item:null;
    }

    private Key keyForLock(int cell) {
        if (cell < 0 || cell >= floor.length()) return null;
        switch (floor.map[cell]) {
            case Terrain.LOCKED_DOOR: return new IronKey(Dungeon.depth);
            case Terrain.CRYSTAL_DOOR: return new CrystalKey(Dungeon.depth);
            case Terrain.LOCKED_EXIT:
                if (floor.locked) return null;
                if (Dungeon.bossLevel()) for (Mob mob : floor.mobs)
                    if (mob.isAlive() && isRewardBoss(mob)) return null;
                return new WornKey(Dungeon.depth);
            default: return null;
        }
    }

    // Enable only native talents whose effects have a personal-owner path.
    // Generation rewards, unported spells, subclass selection and armor powers
    // cannot be obtained through this endpoint.
    public static boolean freemanPotential(Talent talent){
        switch(talent){
            case POTENTIAL_1:case POTENTIAL_2:case POTENTIAL_3:case POTENTIAL_4:case POTENTIAL_5:
            case POTENTIAL_6:case POTENTIAL_7:case POTENTIAL_8:case POTENTIAL_9:return true;
            default:return false;
        }
    }
    private static void rewardFreemanPotential(Hero owner,Talent talent){
        // Same native shared resource limit and rank thresholds as Talent.onTalentUpgradedItem,
        // no GUI/sprite callback and no duplicate physical scroll generated by that path.
        if(owner.heroClass!=HeroClass.FREEMAN||!freemanPotential(talent))return;
        if(Dungeon.talent_item==39){Dungeon.talent_item++;return;}
        if(Dungeon.talent_item>39)return;
        int rank=owner.pointsInTalent(talent);
        boolean two=talent==Talent.POTENTIAL_6||talent==Talent.POTENTIAL_7||talent==Talent.POTENTIAL_8||talent==Talent.POTENTIAL_9;
        if(rank==1||two&&rank==2){
            Dungeon.talent_item++;
            Dungeon.level.drop(new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis(),owner.pos);
        }
    }
    public static boolean portedTalent(Talent talent){
        if(freemanPotential(talent))return true;
        switch(talent){
            case OFFENSIVE: case GLIMPSE: case KILL_CONTINUE:
            case DEVERSION: case SHINKAGE: case ALLHUNTING:
            case POWER_GUNPOWDER: case TEA_STAINS: case FIREWORK:
            case NINJA_MEAL: case HUNTING_INTUITION: case YUNYING_MEAL: case XIA: case FEINT:
            case CONCENTRATED_ESSENCE: case REAGENT_ENHANCEMENT: case REUSE_REAGENT:
            case HEART_DOSE: case SHIELD_DOSE: case CALM_DOSE:
            case ELITE_RECRUIT: case PRIM_ACCU: case SOUL_CONTRACT:
            case PIOUS_FAITH: case SUPREME_BLESSING: case HATRED_OF_EVIL:
            case TRANQUIL_TINCTURE: case RAVENS_EYE: case WHISPERING_MEAL: case LIQUID_BARRIER: case FAST_RELOAD: case HUMAN_GLORY:
            case ALCHEMY_SHIELD: case CLOSE_BLAST: case CONSERVATION:
            case REWIND_TIME: case BRIGHT_WARRIOR: case NEVER_COMPROMISE:
            case MARK_MEAL: case TARGET_TARGETING: case OVER_MEAL: case RECOVER_CHARGE: case BODY_REINFORCE:
            case SUSTAIN_MARK: case BATTLE_UPGRADE: case FLY_DRONE: case SPECIAL_MARK: case ASSIST_UPGRADE: case FAST_CRUISE:
            case ROYAL_MEAL: case MORE_RING: case LIGHT_BOX: case QUICK_TOOL: case RUNE_EXPERT: case LIGHT_CLOAK: case STR_RUNE:
            case VARIED_CHARGE: case TWIN_UPGRADES: case COMBINED_LETHALITY:
            case RING_BOND:
            case ELEMENT_CURSE: case AFFLICTED_ILLNESS: case SPREAD_PAIN: case KING_GAZE: case KING_POWER: case KING_MIGHT:
            case SOKO: case KONO_FUKUSA: case KUNIKUCHI: case SOUL_HUNTING:
            case MIND_WATER: case USE_ENVIRONMENT:
            case DARKMARK: case RUNE_BLAST: case RUNE_SURGE:
            case FLUENT: case STANCE_MASTERY: case INELEMENT:
            case ENCHANT_MEAL: case RUNE_BLADE: case SPEEDUP: case RUN_ATTACK: case DELAY_TACTIC:
            case SLIME_GREENHOUSE: case LIQUID_ARMOR: case ENERGY_ABSORPTION:
            case RESILIENT_MEAL: case TOUGH_MEAL: case ORIGINAL_MONSTER:
            case WATER_BODY: case WATER_REVIVAL: case WATER_REGENERATION:
            case POTENT_OOZE: case DARK_GAS: case DARK_LIQUID:
            case POTENT_HEALING: case EFFICIENT_HEALING: case MASS_HEALING:
            case NO_PICK: case FOOD_BONUS: case DELICIOUS_DIGESTION:
            case VIOLENT_STORM: case HOLY_BATH:
            case OVER_TIME: case DEADLY_GAS: case DISCHARGE_HAPPY:
            case OVER_EXTEND: case TERROR_MACH: case STRONG_PERSERVE:
            case PROCESS_EXTEND: case GLORIOUS_DEAD: case UPON_WAVE:
            case ROYAL_PRIVILEGE: case ROYAL_INTUITION: case KINGS_WISDOM: case NOBLE_CAUSE: case RK_ROYAL_MEAL: case RESTORATION: case KINGS_VISION: case PURSUIT: case POWER_WITHIN:
            case HEARTY_MEAL: case VETERANS_INTUITION: case IRON_STOMACH: case LIQUID_WILLPOWER:
            case IRON_WILL: case RUNIC_TRANSFERENCE:
            case EMPOWERING_MEAL: case BACKUP_BARRIER: case ENERGIZING_MEAL: case INSCRIBED_POWER: case WAND_PRESERVATION:
            case PROTECTIVE_SHADOWS: case MYSTICAL_MEAL: case INSCRIBED_STEALTH: case WIDE_SEARCH:
            case FOLLOWUP_STRIKE: case INVIGORATING_MEAL: case HEIGHTENED_SENSES:
            case STRENGTHENING_MEAL: case AGGRESSIVE_BARRIER: case FOCUSED_MEAL: case LIQUID_AGILITY:
            case WEAPON_RECHARGING: case SATIATED_SPELLS: case ENLIGHTENING_MEAL:
            case EMPOWERED_STRIKE: case MYSTICAL_CHARGE: case EXCESS_CHARGE:
            case SOUL_EATER: case SOUL_SIPHON: case NECROMANCERS_MINIONS:
            case ENHANCED_LETHALITY: case ASSASSINS_REACH: case BOUNTY_HUNTER:
            case UNEXPECTED_STRIKE: case CLOSING_STAGE: case PERFECT_FINALE:
            case ENDLESS_RAGE: case ENRAGED_CATALYST:
            case EVASIVE_ARMOR: case PROJECTILE_MOMENTUM: case SPEEDY_STEALTH:
            case FREERUNNER_AFTERIMAGE: case MOMENTUM_RESERVE: case WARMUP_PREPARATION:
            case GROWING_POWER: case WILD_MOMENTUM: case NATURES_WRATH:
            case EAGLE_EYE: case GO_FOR_THE_EYES: case SWIFT_SPIRIT:
            case FAN_OF_BLADES: case PROJECTING_BLADES: case SPIRIT_BLADES:
            case SUSTAINED_RETRIBUTION: case SHRUG_IT_OFF: case EVEN_THE_ODDS: case HEROIC_ENERGY:
            case BLAST_RADIUS: case ELEMENTAL_POWER: case REACTIVE_BARRIER:
            case HASTY_RETREAT: case BODY_REPLACEMENT: case SHADOW_STEP:
            case FEAR_THE_REAPER: case DEATHLY_DURABILITY: case DOUBLE_MARK: case PERFECT_COPY:
            case EXPANDING_WAVE: case SHOCK_FORCE: case BODY_SLAM: case IMPACT_WAVE: case DOUBLE_JUMP:
            case ELEMENTAL_REACH: case STRIKING_FORCE: case DIRECTED_POWER:
            case CLOSE_THE_GAP: case INVIGORATING_VICTORY: case ELIMINATION_MATCH:
            case FEIGNED_RETREAT: case EXPOSE_WEAKNESS: case COUNTER_ABILITY:
            case RATSISTANCE: case RATLOMACY: case RATFORCEMENTS:
                return true;
            default: return false;
        }
    }
    private static final Talent[] NATIVE_TALENTS=Talent.values();
    public boolean canUpgradeCoopTalent(Hero h,int id,int expectedRank){
        if(!canTrade(h)||hasPendingRead(h)||Dungeon.branch!=0||WarCommander.protects(h)
                ||h.paralysed>0||id<=0||id>NATIVE_TALENTS.length)return false;
        Talent talent=NATIVE_TALENTS[id-1];
        if(!portedTalent(talent)||(talent==Talent.ROYAL_PRIVILEGE||talent==Talent.ROYAL_INTUITION||talent==Talent.KINGS_WISDOM||talent==Talent.NOBLE_CAUSE||talent==Talent.RK_ROYAL_MEAL||talent==Talent.RESTORATION||talent==Talent.KINGS_VISION||talent==Talent.PURSUIT||talent==Talent.POWER_WITHIN)&&h.heroClass!=HeroClass.RATKING||talent==Talent.PERFECT_COPY&&(h.heroClass!=HeroClass.ROGUE||!(h.armorAbility instanceof ShadowClone))||freemanPotential(talent)&&h.heroClass!=HeroClass.FREEMAN
                ||(talent==Talent.VARIED_CHARGE||talent==Talent.TWIN_UPGRADES||talent==Talent.COMBINED_LETHALITY)
                    &&(h.heroClass!=HeroClass.DUELIST||h.subClass!=HeroSubClass.CHAMPION)
                ||(talent==Talent.ELEMENTAL_REACH||talent==Talent.STRIKING_FORCE||talent==Talent.DIRECTED_POWER)
                    &&(h.heroClass!=HeroClass.DUELIST||!(h.armorAbility instanceof ElementalStrike))
                ||(talent==Talent.CLOSE_THE_GAP||talent==Talent.INVIGORATING_VICTORY||talent==Talent.ELIMINATION_MATCH)
                    &&(h.heroClass!=HeroClass.DUELIST||!(h.armorAbility instanceof Challenge))
                ||(talent==Talent.FEIGNED_RETREAT||talent==Talent.EXPOSE_WEAKNESS||talent==Talent.COUNTER_ABILITY)
                    &&(h.heroClass!=HeroClass.DUELIST||!(h.armorAbility instanceof Feint))
                ||(talent==Talent.EMPOWERED_STRIKE||talent==Talent.MYSTICAL_CHARGE||talent==Talent.EXCESS_CHARGE)
                    &&(h.heroClass!=HeroClass.MAGE||h.subClass!=HeroSubClass.BATTLEMAGE)
                ||(talent==Talent.FAN_OF_BLADES||talent==Talent.PROJECTING_BLADES||talent==Talent.SPIRIT_BLADES)
                    &&(h.heroClass!=HeroClass.HUNTRESS||!(h.armorAbility instanceof SpectralBlades))
                ||(talent==Talent.EAGLE_EYE||talent==Talent.GO_FOR_THE_EYES||talent==Talent.SWIFT_SPIRIT)
                    &&!(h.armorAbility instanceof SpiritHawk)
                ||(talent==Talent.GROWING_POWER||talent==Talent.WILD_MOMENTUM||talent==Talent.NATURES_WRATH)
                    &&!(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.NaturesPower)
                ||(talent==Talent.ELEMENT_CURSE||talent==Talent.AFFLICTED_ILLNESS||talent==Talent.SPREAD_PAIN)
                    &&!(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.TabooMagic)
                ||(talent==Talent.KING_GAZE||talent==Talent.KING_POWER||talent==Talent.KING_MIGHT)
                    &&!(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.KingBlade)
                ||(talent==Talent.POTENT_HEALING||talent==Talent.EFFICIENT_HEALING||talent==Talent.MASS_HEALING)
                    &&!(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.SpringSpell)
                ||(talent==Talent.NO_PICK||talent==Talent.FOOD_BONUS||talent==Talent.DELICIOUS_DIGESTION)
                    &&!(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.MadSlime)
                ||(talent==Talent.VIOLENT_STORM||talent==Talent.HOLY_BATH)
                    &&!(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.RapidWaterfall)
                ||(talent==Talent.OVER_EXTEND||talent==Talent.TERROR_MACH||talent==Talent.STRONG_PERSERVE)
                    &&(h.heroClass!=HeroClass.DM400||!(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.dm400.Routine))
                ||(talent==Talent.PROCESS_EXTEND||talent==Talent.GLORIOUS_DEAD||talent==Talent.UPON_WAVE)
                    &&(h.heroClass!=HeroClass.DM400||!(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.dm400.HoneyComb))
                ||(talent==Talent.OVER_TIME||talent==Talent.DEADLY_GAS||talent==Talent.DISCHARGE_HAPPY)
                    &&(h.heroClass!=HeroClass.DM400||!(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.dm400.Discharge_Gas))
                ||(talent==Talent.WATER_BODY||talent==Talent.WATER_REVIVAL||talent==Talent.WATER_REGENERATION)
                    &&(h.heroClass!=HeroClass.SLIMEGIRL||h.subClass!=HeroSubClass.WATERSLIME)
                ||(talent==Talent.POTENT_OOZE||talent==Talent.DARK_GAS||talent==Talent.DARK_LIQUID)
                    &&(h.heroClass!=HeroClass.SLIMEGIRL||h.subClass!=HeroSubClass.DARKSLIME)
                ||(talent==Talent.FEAR_THE_REAPER||talent==Talent.DEATHLY_DURABILITY||talent==Talent.DOUBLE_MARK)
                    &&(h.heroClass!=HeroClass.ROGUE||!(h.armorAbility instanceof DeathMark))
                ||(talent==Talent.HASTY_RETREAT||talent==Talent.BODY_REPLACEMENT||talent==Talent.SHADOW_STEP)
                    &&(h.heroClass!=HeroClass.ROGUE||!(h.armorAbility instanceof SmokeBomb))
                ||talent==Talent.RING_BOND&&h.heroClass!=HeroClass.PRINCESS
                ||talent==Talent.HUNTING_INTUITION&&h.heroClass!=HeroClass.NINJA
                ||(talent==Talent.MIND_WATER||talent==Talent.USE_ENVIRONMENT)&&(h.heroClass!=HeroClass.NINJA||h.subClass!=HeroSubClass.NINJA_MASTER)
                ||(talent==Talent.SOKO||talent==Talent.KONO_FUKUSA||talent==Talent.KUNIKUCHI)&&(h.heroClass!=HeroClass.NINJA||h.subClass!=HeroSubClass.TATTEKI_NINJA)
                ||talent==Talent.SOUL_HUNTING&&(h.heroClass!=HeroClass.NINJA||h.subClass!=HeroSubClass.NINJA_MASTER)
                ||(talent==Talent.DARKMARK||talent==Talent.RUNE_BLAST||talent==Talent.RUNE_SURGE)&&(h.heroClass!=HeroClass.PRINCESS||h.subClass!=HeroSubClass.RUNEMAGE)
                ||(talent==Talent.FLUENT||talent==Talent.STANCE_MASTERY||talent==Talent.INELEMENT)&&(h.heroClass!=HeroClass.PRINCESS||h.subClass!=HeroSubClass.COMBATMASTER)
                ||(talent==Talent.TRANQUIL_TINCTURE||talent==Talent.RAVENS_EYE||talent==Talent.WHISPERING_MEAL||talent==Talent.LIQUID_BARRIER||talent==Talent.FAST_RELOAD||talent==Talent.HUMAN_GLORY||talent==Talent.REWIND_TIME||talent==Talent.BRIGHT_WARRIOR||talent==Talent.NEVER_COMPROMISE)&&h.heroClass!=HeroClass.FRIAR
                ||(talent==Talent.ALCHEMY_SHIELD||talent==Talent.CLOSE_BLAST||talent==Talent.CONSERVATION)&&(h.heroClass!=HeroClass.FRIAR||h.subClass!=HeroSubClass.ALCHEMIST)
                ||(talent==Talent.ROYAL_MEAL||talent==Talent.MORE_RING)&&h.heroClass!=HeroClass.PRINCESS
                ||(talent==Talent.PIOUS_FAITH||talent==Talent.SUPREME_BLESSING||talent==Talent.HATRED_OF_EVIL)&&!(h.armorAbility instanceof HolyPrayer)
                ||(talent==Talent.HEART_DOSE||talent==Talent.SHIELD_DOSE||talent==Talent.CALM_DOSE)&&!(h.armorAbility instanceof ReasonDose)
                ||(talent==Talent.CONCENTRATED_ESSENCE||talent==Talent.REAGENT_ENHANCEMENT||talent==Talent.REUSE_REAGENT)&&!(h.armorAbility instanceof ConcentratedPotion)
                ||(talent==Talent.DEVERSION||talent==Talent.SHINKAGE||talent==Talent.ALLHUNTING)&&!(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy)
                ||(talent==Talent.POWER_GUNPOWDER||talent==Talent.TEA_STAINS||talent==Talent.FIREWORK)&&!(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar)
                ||(talent==Talent.OFFENSIVE||talent==Talent.GLIMPSE||talent==Talent.KILL_CONTINUE)&&!(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.OneSword)
                ||(talent==Talent.SPEEDUP||talent==Talent.RUN_ATTACK||talent==Talent.DELAY_TACTIC)&&!(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.MarchForward)
                ||(talent==Talent.QUICK_TOOL||talent==Talent.MARK_MEAL||talent==Talent.TARGET_TARGETING
                    ||talent==Talent.OVER_MEAL||talent==Talent.RECOVER_CHARGE||talent==Talent.BODY_REINFORCE)&&h.heroClass!=HeroClass.DM400
                ||(talent==Talent.SUSTAIN_MARK||talent==Talent.BATTLE_UPGRADE||talent==Talent.FLY_DRONE)&&(h.heroClass!=HeroClass.DM400||h.subClass!=HeroSubClass.AT400)
                ||(talent==Talent.SPECIAL_MARK||talent==Talent.ASSIST_UPGRADE||talent==Talent.FAST_CRUISE)&&(h.heroClass!=HeroClass.DM400||h.subClass!=HeroSubClass.AU400)
                ||expectedRank<0||expectedRank>=talent.maxPoints())return false;
        for(int tier=1;tier<=Math.min(4,h.talents.size());tier++){
            Integer rank=h.talents.get(tier-1).get(talent);
            if(rank!=null)return rank==expectedRank&&h.talentPointsAvailable(tier)>0;
        }
        return false;
    }

    public boolean stoneEnchantTarget(Hero h,Item item){
        return contains(h)&&!incapacitated(h)&&!won()&&Dungeon.branch==0&&CoopEquipment.stoneEnchantTarget(this,h,item);
    }
    public boolean damageGearFixAllowed(Hero h,Item item){
        return canTrade(h)&&!hasPendingRead(h)
                &&com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.DamageGear.canFixForCoop(h,item);
    }
    public boolean ankhBlessAllowed(Hero h,Item item){
        return canTrade(h)&&!hasPendingRead(h)&&com.shatteredpixel.shatteredpixeldungeon.items.Ankh.canBlessForCoop(h,item);
    }
    public boolean torchAllowed(Hero h,Item item){
        return canTrade(h)&&!hasPendingRead(h)&&Torch.canLightForCoop(h,item);
    }
    /** Only the acting owner's physical inventory, never another seat or a shop/ground item. */
    public int ravenInspectCost(Hero h,Item item){
        if(!canTrade(h)||hasPendingRead(h)||Dungeon.branch!=0||h.paralysed>0
                ||h.heroClass!=HeroClass.FRIAR||h.belongings.lostInventory()||item==null
                ||item.quantity()<=0||item.whaleOwner()!=0||item.isExtractionRaidLoot()||ownerOf(item)!=h
                ||!Talent.canRavensEyeInspect(h,item))return 0;
        Reason reason=h.buff(Reason.class);
        int cost=h.pointsInTalent(Talent.RAVENS_EYE)==1?30:20;
        return reason!=null&&reason.reason>=cost?cost:0;
    }
    private Item quickSlotItem(Hero h,int handle){
        if(handle<=0)return null;
        for(Item item:h.belongings)if(itemAccess.inventoryHandle(item,h,slotOf(h))==handle)return item;
        return null;
    }

    /** Only an entered, still-active, original Crystal or Gnoll mine.
     * The diagnostic entry/restore gate stays independent and closed. */
    boolean miningUtilityOwner(Hero owner) {
        int quest=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.Type();
        return miningDiagnostic&&Dungeon.branch==1&&Dungeon.depth>=12&&Dungeon.depth<=14
                &&floor==Dungeon.level&&floor.getClass()==com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel.class
                &&(quest==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.CRYSTAL
                    ||quest==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.GNOLL)
                &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.given()
                &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.started()
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.completed()
                &&canTrade(owner)&&!hasPendingRead(owner)&&!owner.belongings.lostInventory()
                &&!WarCommander.protects(owner);
    }
    public boolean canUtility(Hero h, Kind kind, int cell) {
        return canUtility(h,kind,cell,0);
    }

    public boolean canUtility(Hero h, Kind kind, int cell, int quantity) {
        if(kind==Kind.CHAMPION_SWAP)return championSwapMatches(h,cell,quantity);
        if(kind.warAction())return warActions.can(h,kind,cell,quantity);
        if(kind==Kind.HOURGLASS_STOP)return Dungeon.branch==0&&quantity==0&&contains(h)&&!incapacitated(h)
                &&!hasPendingRead(h)&&CoopEquipment.hourglassCandidate(this,h,cell,true)!=null;
        if(kind.pendingScrollAction())return Dungeon.branch==0&&contains(h)&&!incapacitated(h)
                &&CoopConsumables.canUse(this,h,kind,cell,quantity);
        if (!canTrade(h)||hasPendingRead(h)) return false;
        if(kind==Kind.MINE_TERRAIN)return mineTerrainAllowed(h,cell,quantity);
        if(kind==Kind.NINJA_TRANSPORT)return com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Transported.coopCanUse(h,cell,quantity);
        if(kind==Kind.NINJA_TAIJUTSU)return com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Taijutsu.coopCanUse(h,cell,quantity);
        if(kind==Kind.NINJA_THROW_PREPARE)return com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Throw.coopCanPrepare(h,cell,quantity);
        if(kind==Kind.DARK_HOOK)return quantity==0&&DarkHook.canUseForCoop(h,cell);
        if(kind==Kind.SHADOW_CLONE_SWAP)return quantity==0&&ShadowClone.canSwapForCoop(h,cell);
        if(kind==Kind.SLIME_ABSORB){
            Char target=Actor.findCharById(cell);
            return quantity==0&&target!=null&&target.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlimeMucus.class
                    &&((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlimeMucus)target).canAbsorbForCoop(h);
        }
        if(kind==Kind.NINJA_DISMISS){
            Char target=Actor.findCharById(cell);
            return Dungeon.branch==0&&quantity==0&&h.paralysed==0
                    &&target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RotLasher
                    &&((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RotLasher)target).canDismissForCoop(h);
        }
        if(kind.alchemyAction())return CoopAlchemy.canUse(this,h,kind,cell,quantity);
        if(kind==Kind.RAVENS_INSPECT)return quantity==0&&ravenInspectCost(h,quickSlotItem(h,cell))>0;
        if(kind==Kind.FIX_DAMAGE_GEAR)return quantity==0&&damageGearFixAllowed(h,quickSlotItem(h,cell));
        if(kind==Kind.BLESS_ANKH)return quantity==0&&ankhBlessAllowed(h,quickSlotItem(h,cell));
        if(kind==Kind.LIGHT_TORCH)return quantity==0&&torchAllowed(h,quickSlotItem(h,cell));
        if(kind==Kind.LOAD_TATTEKI){
            Item gun=quickSlotItem(h,cell);
            return Dungeon.branch==0&&gun instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki
                    &&((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki)gun).coopLoadAllowed(h)
                    &&com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki.coopBombCandidate(h,quickSlotItem(h,quantity));
        }
        if(kind.ritualAction()){
            Item item=quickSlotItem(h,cell);
            return Dungeon.branch==0&&item!=null&&item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger.class
                    &&((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger)item).coopCanTarget(h,quantity,kind==Kind.RITUAL_STAB);
        }
        if(kind.sprayAction()){
            Item item=quickSlotItem(h,cell);
            if(Dungeon.branch!=0||item==null||item.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.SprayGun.class)return false;
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.SprayGun gun=(com.shatteredpixel.shatteredpixeldungeon.items.weapon.SprayGun)item;
            switch(kind){
                case SPRAY_GUN:return gun.coopCanSpray(h,quantity);
                case SPRAY_LOAD_ENERGY:return quantity==0&&gun.coopEnergyAllowed(h);
                case SPRAY_LOAD_POTION:return gun.coopPotionAllowed(h)&&com.shatteredpixel.shatteredpixeldungeon.items.weapon.SprayGun.coopPotionCandidate(h,quickSlotItem(h,quantity));
                default:return false;
            }
        }
        if(kind==Kind.DETACH_SEAL){
            Item item=quickSlotItem(h,cell);
            return quantity==0&&item instanceof Armor&&((Armor)item).coopDetachSealAllowed(h);
        }
        if(kind.freemanAction()){
            Item item=quickSlotItem(h,cell);
            if(kind==Kind.PACKAGE_CHOOSE)return item instanceof com.shatteredpixel.shatteredpixeldungeon.items.SpecialPackage
                    &&quantity>=1&&quantity<=6&&((com.shatteredpixel.shatteredpixeldungeon.items.SpecialPackage)item).coopChoiceAllowed(h);
            return item instanceof BrokenSeal&&(((BrokenSeal)item).coopAffixMask(h,quickSlotItem(h,quantity))&(kind==Kind.AFFIX_SEAL_KEEP_GLYPH?2:1))!=0;
        }
        if(kind.princessAction()){
            Item item=quickSlotItem(h,cell);
            if(kind==Kind.STONE_ENCHANT)
                return item instanceof com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment
                    &&((com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment)item).coopCanInscribe(h,quickSlotItem(h,quantity))
                    ||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString
                    &&((com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString)item).coopCanInscribe(h,quickSlotItem(h,quantity));
            if(kind==Kind.ROYAL_RUNE_TRANSFORM)
                return item instanceof com.shatteredpixel.shatteredpixeldungeon.items.stones.Runestone
                        &&quantity>0&&((com.shatteredpixel.shatteredpixeldungeon.items.stones.Runestone)item).coopTransformCost(h)==quantity;
            Item target=quickSlotItem(h,quantity);
            return Dungeon.branch==0
                    &&(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString
                            &&((com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString)item).coopRingRuneAllowed(h)
                       ||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment
                            &&((com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment)item).coopRingRuneAllowed(h))
                    &&target instanceof com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfKing
                    &&com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.coopCanRuneTarget(h,target,true,kind==Kind.ROYAL_RUNE_ENCHANT);
        }
        if(kind.honeyAction())return Dungeon.branch==0&&CoopHoney.canUse(this,h,kind,quickSlotItem(h,cell),quantity);
        if(kind.droneAction()){
            Item item=quickSlotItem(h,cell);
            if(item==null||item.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.class)return false;
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool tool=(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool)item;
            switch(kind){
                case DRONE_MAKE:return tool.canMakeForCoop(h,quantity);
                case DRONE_GUIDE:return tool.canGuideForCoop(h,quantity);
                case DRONE_RECYCLE:return tool.canRecycleForCoop(h,quantity);
                case DRONE_UPGRADE:return tool.canUpgradeForCoop(h,quickSlotItem(h,quantity));
                default:return false;
            }
        }

        if(kind.slimeAction())return Dungeon.branch==0&&CoopSlime.canUse(h,kind,quickSlotItem(h,cell),quantity);
        if(kind==Kind.SET_QUICK_SLOT)return quantity>=0&&quantity<com.shatteredpixel.shatteredpixeldungeon.QuickSlot.SIZE
                &&(cell==-1||quickSlotItem(h,cell)!=null);
        if(kind==Kind.RESIN_APPLY){
            Item item=quickSlotItem(h,cell);
            return item!=null&&item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin.class
                    &&((com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin)item).coopApplyCost(h,quickSlotItem(h,quantity))>0;
        }
        if(kind==Kind.STAFF_IMBUE)return itemAccess.staffQuote(h,slotOf(h),cell,quantity)!=null;
        if(kind==Kind.SUBCLASS_PRISM){
            Item item=quickSlotItem(h,cell);
            return item!=null&&item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.spells.MetamorphosisPrism.class
                    && ((com.shatteredpixel.shatteredpixeldungeon.items.spells.MetamorphosisPrism)item).coopCanReplace(h,quantity);
        }
        if(kind==Kind.UPGRADE_TALENT)return canUpgradeCoopTalent(h,cell,quantity);
        if(kind==Kind.CHOOSE_SUBCLASS)return quantity==0&&cell>0&&cell<=NATIVE_SUBCLASSES.length&&canChooseSubclass(h,NATIVE_SUBCLASSES[cell-1]);
        if(kind==Kind.CHOOSE_ARMOR_ABILITY)return quantity==0&&canChooseArmorAbility(h,cell);
        if(kind==Kind.ACTIVATE_ARMOR_ABILITY)return cell==-1&&quantity==0&&canActivateArmorAbility(h)&&!armorTargeting(h);
        if(kind==Kind.TARGET_ARMOR_ABILITY)return quantity==0&&canActivateArmorAbility(h)&&(h.armorAbility instanceof Shockwave&&Shockwave.canAimForCoop(h,cell)
                ||h.armorAbility instanceof HeroicLeap&&HeroicLeap.canAimForCoop(h,cell)
                ||h.armorAbility instanceof SmokeBomb&&SmokeBomb.canAimForCoop(h,cell)
                ||h.armorAbility instanceof ShadowClone&&ShadowClone.canAimForCoop(h,cell)
                ||h.armorAbility instanceof DeathMark&&DeathMark.canAimForCoop(h,cell)
                ||h.armorAbility instanceof SpectralBlades&&SpectralBlades.canAimForCoop(h,cell)
                ||h.armorAbility instanceof SpiritHawk&&SpiritHawk.canAimForCoop(h,cell)
                ||h.armorAbility instanceof Feint&&Feint.canAimForCoop(h,cell)
                ||h.armorAbility instanceof Challenge&&Challenge.canAimForCoop(h,cell)
                ||h.armorAbility instanceof ElementalStrike&&ElementalStrike.canAimForCoop(h,cell)
                ||h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify
                &&com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify.canAimForCoop(h,cell)
                ||h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.freeman.SalesContract
                &&com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.freeman.SalesContract.canAimForCoop(h,cell)
                ||h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy
                &&com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.canAimForCoop(h,cell)
                ||h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar
                &&com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar.canAimForCoop(h,cell)
                ||h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.TabooMagic
                &&com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.TabooMagic.canAimForCoop(h,cell)
                ||h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.KingBlade
                &&com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.KingBlade.canAimForCoop(h,cell)
                ||h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.MadSlime
                &&com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.MadSlime.canAimForCoop(h,cell));
        if(kind==Kind.ACTIVATE_FREERUN)return cell==-1&&quantity==0&&canActivateFreerun(h);
        if(kind==Kind.CHOOSE_FIGHT_STANCE)return canChangeFightStance(h,cell,quantity);
        if(kind==Kind.ACTIVATE_BERSERK)return cell==-1&&quantity==0&&canActivateBerserk(h);
        if(kind==Kind.SEARCH)return cell==-1&&quantity==0;
        if(kind==Kind.OPEN_CHEST){
            if(Dungeon.branch!=0||quantity<0||cell<0||cell>=floor.length()||h.fieldOfView==null||!h.fieldOfView[cell]
                    ||(cell!=h.pos&&!floor.adjacent(h.pos,cell)))return false;
            Heap heap=floor.heaps.get(cell);
            if(!CoopItemAccess.closedContainer(heap)||quantity>0&&itemAccess.containerHandle(heap,floorGeneration)!=quantity)return false;
            if(heap.type==Heap.Type.LOCKED_CHEST)return Notes.keyCount(new GoldenKey(Dungeon.depth))>0;
            if(heap.type==Heap.Type.CRYSTAL_CHEST)return Notes.keyCount(new CrystalKey(Dungeon.depth))>0;
            return true;
        }
        if(kind==Kind.INTERACT_BOSS){
            if(miningDiagnostic&&quantity==0&&Actor.findById(cell) instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer)
                return canStrikeGeomancer(h,(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer)Actor.findById(cell));
            if(miningDiagnostic&&quantity==0&&Actor.findById(cell) instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire)
                return canStrikeSpire(h,(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire)Actor.findById(cell));
            if(miningDiagnostic&&quantity==0&&Actor.findById(cell) instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith)Actor.findById(cell)).canAcceptForCoop(h);
            return Dungeon.branch==0&&quantity==0
                    &&floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.PrisonNewBossLevel
                    &&((com.shatteredpixel.shatteredpixeldungeon.levels.PrisonNewBossLevel)floor).canCoopTrigger(h,cell);
        }
        if(kind==Kind.STEAL_ENEMY){
            Item item=quickSlotItem(h,cell);
            return item!=null&&item.getClass()==MasterThievesArmband.class&&((MasterThievesArmband)item).canStealForCoop(h,quantity);
        }
        if(kind==Kind.SCRY_TALISMAN){
            Item item=quickSlotItem(h,cell);
            return item!=null&&item.getClass()==TalismanOfForesight.class&&((TalismanOfForesight)item).canScryForCoop(h,quantity);
        }
        if(kind==Kind.KEY_INSERT){
            Item item=quickSlotItem(h,cell);
            return item!=null&&item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SkeletonKey.class&&((com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SkeletonKey)item).canInsertForCoop(h,quantity);
        }
        if(kind.beaconAction()){
            Item item=quickSlotItem(h,cell);
            if(item==null||item.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LloydsBeacon.class)return false;
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LloydsBeacon b=(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LloydsBeacon)item;
            return kind==Kind.CAST_BEACON?b.canZapForCoop(h,quantity):quantity==0&&(kind==Kind.BEACON_SET?b.coopSetAllowed(h):b.coopReturnAllowed(h));
        }
        if(kind==Kind.CAST_CHAINS){
            Item item=quickSlotItem(h,cell);
            return item!=null&&item.getClass()==EtherealChains.class&&((EtherealChains)item).canCastForCoop(h,quantity);
        }
        if(kind==Kind.ZAP_WAND)return (Dungeon.branch==0
                || Dungeon.branch==com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel.BRANCH
                && com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.active()!=null)
                && CoopWands.canZap(this,h,cell,quantity);
        if(kind==Kind.THROW_SHURIKEN)return Dungeon.branch==0&&CoopBows.canThrowShuriken(this,h,cell,quantity);
        if(kind==Kind.SHOOT_BOW)return Dungeon.branch==0 && CoopBows.canShoot(this,h,cell,quantity);
        if(kind==Kind.SHOOT_TATTEKI)return Dungeon.branch==0&&CoopBows.canShootTatteki(this,h,cell,quantity);
        if(kind==Kind.TOGGLE_CLOAK)return Dungeon.branch==0 && CoopCloaks.canToggle(this,h,cell);
        if(kind.hornAction()){
            boolean feed=kind==Kind.HORN_FEED;
            return Dungeon.branch==0&&CoopEquipment.hornCandidate(this,h,cell,feed)!=null
                    &&(feed?quantity>0&&com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty.coopFoodEligible(h,quickSlotItem(h,quantity)):quantity==0);
        }
        if(kind==Kind.HOURGLASS_STASIS)return Dungeon.branch==0&&quantity==0&&CoopEquipment.stasisCandidate(this,h,cell)!=null;
        if(kind==Kind.HOURGLASS_FREEZE)return Dungeon.branch==0&&quantity==0&&CoopEquipment.hourglassCandidate(this,h,cell,false)!=null;
        if(kind==Kind.ACTIVATE_EYE){
            Item item=quickSlotItem(h,cell);
            return Dungeon.branch==0&&quantity==0&&item!=null&&item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.artifacts.PrecognitiveEye.class
                    &&((com.shatteredpixel.shatteredpixeldungeon.items.artifacts.PrecognitiveEye)item).coopActivateAllowed(h);
        }
        if(kind==Kind.RELEASE_CAPE)return Dungeon.branch==0&&quantity==0&&CoopEquipment.capeCandidate(this,h,cell)!=null;
        if(kind==Kind.PRICK_CHALICE)return Dungeon.branch==0&&quantity==0&&CoopEquipment.prickCandidate(this,h,cell)!=null;
        if(kind==Kind.THROW_MISSILE)return Dungeon.branch==0&&CoopMissiles.canThrow(this,h,cell,quantity);
        if(kind==Kind.THROW_ITEM){Item item=quickSlotItem(h,cell);return item!=null&&item.coopCanGroundThrow(h,quantity);}
        if(kind==Kind.THROW_BOMB)return Dungeon.branch==0&&CoopMissiles.canThrowBomb(this,h,cell,quantity);
        if(kind==Kind.RECLAIM_TRAP){Item item=quickSlotItem(h,cell);
            return item!=null&&item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.spells.ReclaimTrap.class
                    &&((com.shatteredpixel.shatteredpixeldungeon.items.spells.ReclaimTrap)item).coopCanCast(h,quantity);
        }
        if(kind.clericSpell())return Dungeon.branch==0&&CoopClericSpells.canCast(this,h,kind,cell,quantity);
        if(kind==Kind.WEAPON_ABILITY)return Dungeon.branch==0&&CoopMeleeAbilities.canUse(this,h,cell,quantity);
        if(kind==Kind.DRINK_POTION||kind.selectorPotionAction()||kind==Kind.THROW_POTION||kind==Kind.DRAGON_BREATH||kind==Kind.READ_SCROLL||kind==Kind.READ_TARGET_SCROLL)
            return (Dungeon.branch==0 || kind==Kind.DRINK_POTION&&CoopConsumables.miningDrinkAllowed(this,h,quickSlotItem(h,cell)))
                    &&CoopConsumables.canUse(this,h,kind,cell,quantity);
        if(kind==Kind.EQUIP_ITEM||kind==Kind.UNEQUIP_ITEM||kind==Kind.TRANSFER_CLASS_ARMOR){
            if(Dungeon.branch==0)return CoopEquipment.candidate(this,h,kind,cell,quantity)!=null;
            if(!miningUtilityOwner(h)||kind==Kind.TRANSFER_CLASS_ARMOR)return false;
            Item gear=CoopEquipment.candidate(this,h,kind,cell,quantity);
            return gear!=null&&(kind==Kind.EQUIP_ITEM
                    &&(CoopEquipment.miningMask(this,h,gear)&(1<<(quantity-1)))!=0
                    ||kind==Kind.UNEQUIP_ITEM&&CoopEquipment.miningUnequipAllowed(this,h,gear));
        }
        if(kind==Kind.SELL_OFFER)return Dungeon.branch==0 && quantity==0 && shopBook.canSell(floor,h,cell);
        if(kind==Kind.STEAL_OFFER)return Dungeon.branch==0&&shopBook.canSteal(floor,h,cell,quantity);
        if(kind==Kind.BUY_OFFER)return Dungeon.branch==0 && quantity==0 && shopBook.canBuy(floor,h,cell);
        if(kind==Kind.PICKUP_ITEM){
            Item item=itemAccess.pickupCandidate(h,floor,cell);
            return item!=null && (Dungeon.branch==0
                    || CoopItemAccess.miningOreCustody(item,h)
                    || normalTowerPotionCustody(item)
                    || floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel
                    && ((com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel)floor).bossEncounterDefeated()
                    && com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossGenerator.WAR_KNIGHT_ID.equals(
                        ((com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel)floor).selectedBossId()));
        }
        if(kind==Kind.DROP_ITEM){
            Heap at=floor.heaps.get(h.pos);
            Item item=itemAccess.dropCandidate(h,slotOf(h),cell,quantity);
            return item!=null && (Dungeon.branch==0 || CoopItemAccess.miningOreCustody(item,h) || normalTowerPotionCustody(item))
                    &&floor.insideMap(h.pos)&&floor.passable[h.pos]&&!floor.pit[h.pos]
                    &&floor.traps.get(h.pos)==null&&(at==null||at.type==Heap.Type.HEAP);
        }
        if(kind.sharedPickup())return quantity==0&&pickupCandidate(h,kind,cell)!=null;
        if (kind != Kind.UNLOCK || cell < 0 || cell >= floor.length()
                || h.fieldOfView == null || !h.fieldOfView[cell] || !floor.adjacent(h.pos, cell)
                || quantity<0 || quantity>0&&floor.map[cell]!=quantity) return false;
        if(floor.map[cell]==Terrain.HERO_LKD_DR)return true;
        Key key = keyForLock(cell);
        return key != null && Notes.keyCount(key) > 0;
    }

    /** Private capability projection, not an authority grant. The actual
     * authenticated action revalidates the same terrain and physical pick. */
    public int[] miningTargets(Hero owner){
        if(!miningDiagnostic||Dungeon.branch!=1||!canTrade(owner)||hasPendingRead(owner))return new int[0];
        java.util.ArrayList<Integer> result=new java.util.ArrayList<>();
        for(int offset:com.watabou.utils.PathFinder.NEIGHBOURS8){
            int cell=owner.pos+offset;
            if(floor.insideMap(cell)&&mineTerrainAllowed(owner,cell,floor.map[cell])){
                result.add(cell);result.add(floor.map[cell]);
            }
        }
        int[] out=new int[result.size()];for(int i=0;i<out.length;i++)out[i]=result.get(i);
        return out;
    }
    public int miningNpcId(Hero owner){
        if(!miningDiagnostic||Dungeon.branch!=0||!canTrade(owner)||hasPendingRead(owner))return -1;
        for(Mob mob:floor.mobs)if(mob.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.class
                &&((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith)mob).canAcceptForCoop(owner))return mob.id();
        return -1;
    }
    /** Visible native ladder geometry is separate from consent eligibility. */
    public int miningStairCell(Hero owner){
        if(!miningDiagnostic||!contains(owner)||incapacitated(owner)||!owner.isAlive()||owner.fieldOfView==null||Dungeon.depth<12||Dungeon.depth>14)return -1;
        for(com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition t:floor.transitions){
            if(t.destDepth==Dungeon.depth&&floor.insideMap(t.cell())&&owner.fieldOfView[t.cell()]
                    &&((Dungeon.branch==0&&t.destBranch==1&&t.type==com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.BRANCH_EXIT)
                    ||(Dungeon.branch==1&&t.destBranch==0&&t.type==com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.BRANCH_ENTRANCE)))return t.cell();
        }
        return -1;
    }
    public int miningStairGraphic(int cell){
        if(!miningDiagnostic||cell<0||!floor.insideMap(cell))return 0;
        for(com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap map:floor.customTiles){
            if(Dungeon.branch==0&&map.getClass()==com.shatteredpixel.shatteredpixeldungeon.levels.rooms.quest.BlacksmithRoom.ModernQuestEntrance.class
                    &&map.tileX==cell%floor.width()&&map.tileY==cell/floor.width()&&!map.isTileErased(0,0))return 2;
            if(Dungeon.branch==0&&map.getClass()==com.shatteredpixel.shatteredpixeldungeon.levels.rooms.quest.BlacksmithRoom.QuestEntrance.class
                    &&map.tileX==cell%floor.width()&&map.tileY==cell/floor.width()&&!map.isTileErased(0,0))return 1;
            if(Dungeon.branch==1&&map.getClass()==com.shatteredpixel.shatteredpixeldungeon.levels.rooms.quest.MineEntrance.QuestExit.class
                    &&map.tileX+1==cell%floor.width()&&map.tileY+1==cell/floor.width()&&!map.isTileErased(1,1))return 3;
        }
        return 0;
    }
    public int miningTransitionCell(Hero owner,int cell){
        if(cell<0||!canTrade(owner)||hasPendingRead(owner)||floor.locked||owner.rooted
                ||owner.buff(com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Stasis.StasisBuff.class)!=null
                ||inputs.mode()!=CoopActorInputs.Mode.EXPLORATION||hasThreat())return -1;
        com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition transition=floor.getTransition(cell);
        return transition!=null&&transition.cell()==cell&&legalCell(cell)&&validMiningTransition(transition)?cell:-1;
    }
    public int miningTeamOre(){
        if(!miningDiagnostic||Dungeon.branch!=1)return -1;
        long amount=0;
        for(Hero member:heroes())for(com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold ore:
                member.belongings.getAllItems(com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold.class))amount+=ore.quantity();
        return (int)Math.min(Integer.MAX_VALUE,amount);
    }

    private boolean hasNativeMinePick(Hero owner){
            int picks=0;
        for(Hero member:heroes())for(Item item:member.belongings){
            if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe){
                if(member!=owner||item.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe.class
                        ||item.quantity()!=1||!member.belongings.contains(item))return false;
                picks++;
            }
        }
        return picks==1&&owner.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe.class)!=null;
    }

    /** Private native armored Geomancer pick interaction, not ordinary ATTACK. */
    public int miningGeomancerId(Hero owner){
        if(!miningDiagnostic||Dungeon.branch!=1)return -1;
        for(Mob mob:floor.mobs)if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer
                &&canStrikeGeomancer(owner,(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer)mob))return mob.id();
        return -1;
    }
    public boolean canStrikeGeomancer(Hero owner,com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer boss){
        return miningDiagnostic&&Dungeon.branch==1&&floor.getClass()==com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel.class
                &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.given()
                &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.started()
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.completed()
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.bossBeaten()
                &&canTrade(owner)&&!hasPendingRead(owner)&&owner.paralysed<=0&&!WarCommander.protects(owner)
                &&!owner.belongings.lostInventory()&&boss!=null&&boss.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.class
                &&boss.isAlive()&&boss.coopRockArmored()&&!boss.isInvulnerable(com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe.class)
                &&floor.mobs.contains(boss)&&Actor.findById(boss.id())==boss&&floor.insideMap(boss.pos)&&floor.adjacent(owner.pos,boss.pos)
                &&owner.fieldOfView!=null&&owner.fieldOfView[boss.pos]&&hasNativeMinePick(owner);
    }

    /** Exact viewer-private native special interaction capability. */
    public int miningSpireId(Hero owner){
        if(!miningDiagnostic||Dungeon.branch!=1)return -1;
        for(Mob mob:floor.mobs)if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire
                &&canStrikeSpire(owner,(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire)mob))return mob.id();
        return -1;
    }

    /** Native special interaction, not a weapon attack or generic CELL bypass. */
    public boolean canStrikeSpire(Hero owner,com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire spire){
        return miningDiagnostic&&Dungeon.branch==1&&floor.getClass()==com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel.class
                &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.given()
                &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.started()
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.completed()
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.bossBeaten()
                &&canTrade(owner)&&!hasPendingRead(owner)&&owner.paralysed<=0&&!WarCommander.protects(owner)
                &&!owner.belongings.lostInventory()&&spire!=null&&spire.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire.class
                &&spire.isAlive()&&floor.mobs.contains(spire)&&Actor.findById(spire.id())==spire
                &&floor.insideMap(spire.pos)&&floor.adjacent(owner.pos,spire.pos)
                &&owner.fieldOfView!=null&&owner.fieldOfView[spire.pos]&&hasNativeMinePick(owner);
    }

    private boolean mineTerrainAllowed(Hero owner,int cell,int terrain){
        if(!miningDiagnostic||Dungeon.branch!=1||floor.getClass()!=com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel.class
                ||!com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.given()
                ||!com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.started()
                ||com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.completed()
                ||owner.paralysed>0||WarCommander.protects(owner)||owner.belongings.lostInventory()
                ||!CoopActorInputs.miningTerrain(terrain)||!floor.insideMap(cell)||!floor.adjacent(owner.pos,cell)
                ||floor.map[cell]!=terrain||owner.fieldOfView==null||!owner.fieldOfView[cell]
                ||Actor.findChar(cell)!=null||floor.traps.get(cell)!=null||floor.getTransition(cell)!=null
                ||floor.heaps.get(cell)!=null)return false;
        if(!hasNativeMinePick(owner))return false;
        if(terrain==Terrain.WALL&&owner.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger.class)==null)return false;
        if(terrain==Terrain.WALL_DECO){
            // Ordinary full-backpack fallback may create a physical heap,
            // never silently trigger an unreviewed trap or cross-floor drop.
            Heap heap=floor.heaps.get(owner.pos);
            if(owner.pointsNegative(Talent.ENDLESS_MALICE)>0
                    ||Challenges.isItemBlocked(new com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold())
                    ||!floor.insideMap(owner.pos)||!floor.passable[owner.pos]||floor.pit[owner.pos]
                    ||floor.traps.get(owner.pos)!=null||heap!=null&&heap.type!=Heap.Type.HEAP)return false;
        }
        return true;
    }

    private boolean normalTowerPotionCustody(Item item) {
        return item instanceof Potion
                && Dungeon.branch==com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel.BRANCH
                && floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel
                && !(floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel);
    }

    public boolean executeUtility(Hero h, Kind kind, int cell, int quantity) {
        if (!Actor.isCurrentActor(h) || !canUtility(h, kind, cell, quantity)) return false;
        if(kind.warAction()){if(!warActions.execute(h,kind,cell,quantity))return false;h.spendFixedActionTime(0);return true;}
        if(kind==Kind.MINE_TERRAIN)return h.finishCoopMine(cell,quantity);
        if(kind==Kind.NINJA_TRANSPORT)return com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Transported.coopUse(h,cell,quantity);
        if(kind==Kind.NINJA_TAIJUTSU)return com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Taijutsu.coopUse(h,cell,quantity);
        if(kind==Kind.NINJA_THROW_PREPARE)return com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Throw.coopPrepare(h,cell,quantity);
        if(kind==Kind.DARK_HOOK)return DarkHook.useForCoop(h,cell);
        if(kind==Kind.SHADOW_CLONE_SWAP)return ShadowClone.swapForCoop(h,cell);
        if(kind==Kind.SLIME_ABSORB)return ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlimeMucus)Actor.findCharById(cell)).absorbForCoop(h);
        if(kind==Kind.NINJA_DISMISS)return ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RotLasher)Actor.findCharById(cell)).dismissForCoop(h);

        if(kind.alchemyAction())return CoopAlchemy.execute(this,h,kind,cell,quantity);
        if(kind==Kind.FIX_DAMAGE_GEAR){
            Item item=quickSlotItem(h,cell);
            if(!(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.DamageGear)
                    ||!((com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.DamageGear)item).fixForCoop(h))return false;
            itemAccess.invalidate(item);
            return true;
        }
        if(kind==Kind.BLESS_ANKH){
            Item item=quickSlotItem(h,cell);
            if(!(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.Ankh)
                    ||!((com.shatteredpixel.shatteredpixeldungeon.items.Ankh)item).blessForCoop(h))return false;
            itemAccess.invalidate(item);
            return true;
        }
        if(kind==Kind.LIGHT_TORCH){
            Item item=quickSlotItem(h,cell);
            if(item==null||!((Torch)item).lightForCoop(h))return false;
            itemAccess.invalidate(item);
            return true;
        }
        if(kind==Kind.LOAD_TATTEKI){
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki gun=(com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki)quickSlotItem(h,cell);
            Item payload=quickSlotItem(h,quantity);
            if(!gun.loadBombForCoop(h,payload))return false;
            itemAccess.invalidate(payload);
            return true;
        }
        if(kind==Kind.RAVENS_INSPECT){
            Item item=quickSlotItem(h,cell);
            if(!Talent.inspectWithRavensEyeForCoop(h,item))return false;
            itemAccess.invalidate(item);
            return true;
        }
        if(kind.ritualAction()){
            return ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger)quickSlotItem(h,cell))
                    .attackForCoop(h,quantity,kind==Kind.RITUAL_STAB);
        }
        if(kind.sprayAction()){
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.SprayGun gun=(com.shatteredpixel.shatteredpixeldungeon.items.weapon.SprayGun)quickSlotItem(h,cell);
            switch(kind){
                case SPRAY_GUN:return gun.sprayForCoop(h,quantity);
                case SPRAY_LOAD_ENERGY:return gun.loadEnergyForCoop(h);
                case SPRAY_LOAD_POTION:
                    Item potion=quickSlotItem(h,quantity);boolean ok=gun.loadPotionForCoop(h,potion);
                    if(ok)itemAccess.invalidate(potion);return ok;
                default:return false;
            }
        }
        if(kind.honeyAction())return CoopHoney.execute(this,h,kind,quickSlotItem(h,cell),quantity);
        if(kind.droneAction()){
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool tool=
                    (com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool)quickSlotItem(h,cell);
            boolean ok; Item scroll=null;
            switch(kind){
                case DRONE_MAKE:ok=tool.makeForCoop(h,quantity);break;
                case DRONE_GUIDE:ok=tool.guideForCoop(h,quantity);break;
                case DRONE_RECYCLE:ok=tool.recycleForCoop(h,quantity);break;
                case DRONE_UPGRADE:scroll=quickSlotItem(h,quantity);ok=tool.upgradeForCoop(h,scroll);break;
                default:return false;
            }
            if(ok){itemAccess.invalidate(tool);if(scroll!=null)itemAccess.invalidate(scroll);}
            return ok;
        }

        if(kind.slimeAction())return CoopSlime.execute(this,h,kind,quickSlotItem(h,cell),quantity);
        if(kind==Kind.CHOOSE_ARMOR_ABILITY)return chooseArmorAbility(h,cell);
        if(kind==Kind.TARGET_ARMOR_ABILITY){
            ClassArmor armor=(ClassArmor)h.belongings.armor;
            if(h.armorAbility instanceof HeroicLeap)return ((HeroicLeap)h.armorAbility).useForCoop(armor,h,cell);
            if(h.armorAbility instanceof SmokeBomb)return ((SmokeBomb)h.armorAbility).useForCoop(armor,h,cell);
            if(h.armorAbility instanceof ShadowClone)return ((ShadowClone)h.armorAbility).useForCoop(armor,h,cell);
            if(h.armorAbility instanceof DeathMark)return ((DeathMark)h.armorAbility).useForCoop(armor,h,cell);
            if(h.armorAbility instanceof SpectralBlades)return ((SpectralBlades)h.armorAbility).useForCoop(armor,h,cell);
            if(h.armorAbility instanceof SpiritHawk)return ((SpiritHawk)h.armorAbility).useForCoop(armor,h,cell);
            if(h.armorAbility instanceof Feint)return ((Feint)h.armorAbility).useForCoop(armor,h,cell);
            if(h.armorAbility instanceof Challenge)return ((Challenge)h.armorAbility).useForCoop(armor,h,cell);
            if(h.armorAbility instanceof ElementalStrike)return ((ElementalStrike)h.armorAbility).useForCoop(armor,h,cell);
            if(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.freeman.SalesContract)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.freeman.SalesContract)h.armorAbility).useForCoop(armor,h,cell);
            if(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify)h.armorAbility).useForCoop(armor,h,cell);
            if(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy)h.armorAbility).useForCoop(armor,h,cell);
            if(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar)h.armorAbility).useForCoop(armor,h,cell);
            if(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.TabooMagic)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.TabooMagic)h.armorAbility).useForCoop(armor,h,cell);
            if(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.KingBlade)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.KingBlade)h.armorAbility).useForCoop(armor,h,cell);
            if(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.MadSlime)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.MadSlime)h.armorAbility).useForCoop(armor,h,cell);
            return ((Shockwave)h.armorAbility).useForCoop(armor,h,cell);
        }
        if(kind==Kind.ACTIVATE_ARMOR_ABILITY){
            ClassArmor armor=(ClassArmor)h.belongings.armor;
            if(h.armorAbility instanceof ShadowClone)return ((ShadowClone)h.armorAbility).useForCoop(armor,h,-1);
            if(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.NaturesPower)return ((com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.NaturesPower)h.armorAbility).useForCoop(armor,h);
            if(h.armorAbility instanceof Endure)return ((Endure)h.armorAbility).useForCoop(armor,h);
            if(h.armorAbility instanceof SpiritHawk)return ((SpiritHawk)h.armorAbility).useForCoop(armor,h,-1);
            if(h.armorAbility instanceof ElementalBlast)return ((ElementalBlast)h.armorAbility).useForCoop(armor,h);
            if(h.armorAbility instanceof HolyPrayer)return ((HolyPrayer)h.armorAbility).useForCoop(armor,h);
            if(h.armorAbility instanceof ReasonDose)return ((ReasonDose)h.armorAbility).useForCoop(armor,h);
            if(h.armorAbility instanceof ConcentratedPotion)return ((ConcentratedPotion)h.armorAbility).useForCoop(armor,h);
            if(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy)h.armorAbility).useForCoop(armor,h,-1);
            if(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.SpringSpell)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.SpringSpell)h.armorAbility).useForCoop(armor,h);
            if(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.RapidWaterfall)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.RapidWaterfall)h.armorAbility).useForCoop(armor,h);
            if(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.dm400.Routine)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.dm400.Routine)h.armorAbility).useForCoop(armor,h);
            if(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.dm400.HoneyComb)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.dm400.HoneyComb)h.armorAbility).useForCoop(armor,h);
            if(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.dm400.Discharge_Gas)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.dm400.Discharge_Gas)h.armorAbility).useForCoop(armor,h);
            if(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.OneSword)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.OneSword)h.armorAbility).useForCoop(armor,h);
            if(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.MarchForward)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.MarchForward)h.armorAbility).useForCoop(armor,h);
            return false;
        }
        if(kind==Kind.RESIN_APPLY){
            Item source=quickSlotItem(h,cell),target=quickSlotItem(h,quantity);
            if(source==null||source.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin.class
                    ||!((com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin)source).applyForCoop(h,target))return false;
            itemAccess.invalidate(source);itemAccess.invalidate(target);return true;
        }
        if(kind==Kind.STAFF_IMBUE){
            CoopItemAccess.StaffImbueQuote q=itemAccess.staffQuote(h,slotOf(h),cell,quantity);
            if(q==null)return false;
            boolean used=q.staff.imbueForCoop(h,q.selected);
            if(used){
                itemAccess.invalidate(q.staff);itemAccess.invalidate(q.selected);
                if(q.previous!=null)itemAccess.invalidate(q.previous);
            }
            return used;
        }
        if(kind==Kind.SUBCLASS_PRISM){
            Item item=quickSlotItem(h,cell);
            boolean used=((com.shatteredpixel.shatteredpixeldungeon.items.spells.MetamorphosisPrism)item).replaceForCoop(h,quantity);
            if(used)itemAccess.invalidate(item);
            return used;
        }
        if(kind==Kind.CHOOSE_SUBCLASS)return completeSubclassChoice(h,NATIVE_SUBCLASSES[cell-1]);
        if(kind==Kind.ACTIVATE_FREERUN){
            h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Momentum.class).doAction();
            h.spendFixedActionTime(0);
            return true;
        }
        if(kind==Kind.CHOOSE_FIGHT_STANCE){
            if(!h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FightStance.class).chooseForCoop(h,cell,quantity))return false;
            h.spendFixedActionTime(0);
            return true;
        }
        if(kind==Kind.ACTIVATE_BERSERK){
            h.buff(Berserk.class).doAction();
            h.spendFixedActionTime(0);
            return true;
        }
        if(kind==Kind.SET_QUICK_SLOT){
            if(cell==-1)h.quickSlots().clearSlot(quantity);
            else{
                Item item=quickSlotItem(h,cell);
                if(item==null)return false;
                h.quickSlots().setSlot(quantity,item);
            }
            h.spendFixedActionTime(0);
            return true;
        }
        if(kind==Kind.DETACH_SEAL){
            Item item=quickSlotItem(h,cell);
            if(!(item instanceof Armor)||!((Armor)item).detachSealForCoop(h))return false;
            itemAccess.invalidate(item);return true;
        }
        if(kind.freemanAction()){
            Item item=quickSlotItem(h,cell);
            Item target=kind==Kind.PACKAGE_CHOOSE?null:quickSlotItem(h,quantity);
            boolean used=kind==Kind.PACKAGE_CHOOSE?((com.shatteredpixel.shatteredpixeldungeon.items.SpecialPackage)item).chooseForCoop(h,quantity)
                    :((BrokenSeal)item).affixForCoop(h,target,kind==Kind.AFFIX_SEAL_KEEP_GLYPH);
            if(used){itemAccess.invalidate(item);if(target!=null)itemAccess.invalidate(target);}
            return used;
        }
        if(kind.princessAction()){
            Item source=quickSlotItem(h,cell);
            if(kind==Kind.STONE_ENCHANT){
                Item target=quickSlotItem(h,quantity);
                boolean used=source instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString
                        ?((com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString)source).inscribeEquipmentForCoop(h,target)
                        :((com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment)source).inscribeEquipmentForCoop(h,target);
                if(used){itemAccess.invalidate(source);itemAccess.invalidate(target);}
                return used;
            }
            if(kind==Kind.ROYAL_RUNE_TRANSFORM){
                boolean used=((com.shatteredpixel.shatteredpixeldungeon.items.stones.Runestone)source).transformForCoop(h,quantity);
                if(used)itemAccess.invalidate(source);
                return used;
            }
            Item target=quickSlotItem(h,quantity);
            com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfKing ring=(com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfKing)target;
            boolean glyph=kind==Kind.ROYAL_RUNE_GLYPH;
            boolean used=source instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString
                    ?((com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString)source).inscribeRingForCoop(h,ring,glyph)
                    :((com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment)source).inscribeRingForCoop(h,ring,glyph);
            if(used){itemAccess.invalidate(source);itemAccess.invalidate(target);}
            return used;
        }
        if(kind==Kind.UPGRADE_TALENT){
            Talent talent=NATIVE_TALENTS[cell-1];
            h.upgradeTalent(talent);
            rewardFreemanPotential(h,talent);
            h.spendFixedActionTime(0);
            return true;
        }
        if (kind==Kind.OPEN_CHEST)return h.finishCoopOpenChest(cell);
        if (kind==Kind.SEARCH){
            long before=h.actionSpendCount();
            h.search(true); // false means no secret found, not an unspent action
            return h.actionSpendCount()!=before;
        }
        if(kind==Kind.INTERACT_BOSS){
            if(miningDiagnostic&&Actor.findById(cell) instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer)Actor.findById(cell)).strikeArmorForCoop(h);
            if(miningDiagnostic&&Actor.findById(cell) instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire)Actor.findById(cell)).strikeForCoop(h);
            if(miningDiagnostic&&Actor.findById(cell) instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith)Actor.findById(cell)).acceptForCoop(h);
            if(!((com.shatteredpixel.shatteredpixeldungeon.levels.PrisonNewBossLevel)floor).coopTrigger(h,cell))return false;
            h.spendFixedActionTime(0);
            return true;
        }
        if(kind==Kind.STEAL_ENEMY){
            Item item=quickSlotItem(h,cell);
            if(item==null||item.getClass()!=MasterThievesArmband.class||!((MasterThievesArmband)item).stealForCoop(h,quantity))return false;
            itemAccess.invalidate(item);return true;
        }
        if(kind==Kind.SCRY_TALISMAN){
            Item item=quickSlotItem(h,cell);
            if(item==null||item.getClass()!=TalismanOfForesight.class||!((TalismanOfForesight)item).scryForCoop(h,quantity))return false;
            itemAccess.invalidate(item);return true;
        }
        if(kind==Kind.KEY_INSERT){
            Item item=quickSlotItem(h,cell);
            if(item==null||item.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SkeletonKey.class||!((com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SkeletonKey)item).insertForCoop(h,quantity))return false;
            itemAccess.invalidate(item);return true;
        }
        if(kind.beaconAction()){
            Item item=quickSlotItem(h,cell);
            if(item==null||item.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LloydsBeacon.class)return false;
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LloydsBeacon b=(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LloydsBeacon)item;
            if(!(kind==Kind.CAST_BEACON?b.zapForCoop(h,quantity):quantity==0&&(kind==Kind.BEACON_SET?b.setForCoop(h):b.returnForCoop(h))))return false;
            itemAccess.invalidate(item);return true;
        }
        if(kind==Kind.CAST_CHAINS){
            Item item=quickSlotItem(h,cell);
            if(item==null||item.getClass()!=EtherealChains.class||!((EtherealChains)item).castForCoop(h,quantity))return false;
            itemAccess.invalidate(item);
            return true;
        }
        if (kind==Kind.ZAP_WAND)return CoopWands.zap(this,h,cell,quantity);
        if (kind==Kind.THROW_SHURIKEN)return CoopBows.throwShuriken(this,h,cell,quantity);
        if (kind==Kind.SHOOT_BOW)return CoopBows.shoot(this,h,cell,quantity);
        if(kind==Kind.SHOOT_TATTEKI)return CoopBows.shootTatteki(this,h,cell,quantity);
        if (kind==Kind.TOGGLE_CLOAK)return CoopCloaks.toggle(this,h,cell);
        if(kind.hornAction()){
            boolean feed=kind==Kind.HORN_FEED;
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty horn=CoopEquipment.hornCandidate(this,h,cell,feed);
            Item food=feed?quickSlotItem(h,quantity):null;
            if(horn==null||!(feed?horn.feedForCoop(h,food):horn.eatForCoop(h,kind==Kind.HORN_SNACK)))return false;
            itemAccess.invalidate(horn);
            if(food!=null)itemAccess.invalidate(food);
            return true;
        }
        if(kind==Kind.HOURGLASS_STASIS){
            TimekeepersHourglass glass=CoopEquipment.stasisCandidate(this,h,cell);
            if(glass==null||!glass.stasisForCoop(h))return false;
            itemAccess.invalidate(glass);
            return true;
        }
        if(kind==Kind.HOURGLASS_STOP||kind==Kind.HOURGLASS_FREEZE){
            boolean stop=kind==Kind.HOURGLASS_STOP;
            TimekeepersHourglass glass=CoopEquipment.hourglassCandidate(this,h,cell,stop);
            if(glass==null||!(stop?glass.stopForCoop(h):glass.freezeForCoop(h)))return false;
            itemAccess.invalidate(glass);
            return true;
        }
        if(kind==Kind.ACTIVATE_EYE){
            Item item=quickSlotItem(h,cell);
            if(item==null||item.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.artifacts.PrecognitiveEye.class
                    ||!((com.shatteredpixel.shatteredpixeldungeon.items.artifacts.PrecognitiveEye)item).activateForCoop(h))return false;
            itemAccess.invalidate(item);
            return true;
        }
        if(kind==Kind.RELEASE_CAPE){
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CapeOfThorns c=CoopEquipment.capeCandidate(this,h,cell);
            if(c==null||!c.releaseForCoop(h))return false;
            itemAccess.invalidate(c);
            return true;
        }
        if(kind==Kind.PRICK_CHALICE){
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood c=CoopEquipment.prickCandidate(this,h,cell);
            if(c==null||!c.prickForCoop(h))return false;
            itemAccess.invalidate(c);
            return true;
        }
        if (kind==Kind.THROW_MISSILE)return CoopMissiles.throwItem(this,h,cell,quantity);
        if (kind==Kind.THROW_ITEM){Item item=quickSlotItem(h,cell);return item!=null&&item.coopGroundThrow(h,quantity);}
        if (kind==Kind.THROW_BOMB)return CoopMissiles.throwBomb(this,h,cell,quantity);
        if(kind==Kind.RECLAIM_TRAP){Item item=quickSlotItem(h,cell);
            return item!=null&&item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.spells.ReclaimTrap.class
                    &&((com.shatteredpixel.shatteredpixeldungeon.items.spells.ReclaimTrap)item).coopCast(h,quantity);
        }
        if (kind.clericSpell())return CoopClericSpells.cast(this,h,kind,cell,quantity);
        if(kind==Kind.CHAMPION_SWAP)return championSwap(h,cell,quantity);
        if (kind==Kind.WEAPON_ABILITY)return CoopMeleeAbilities.use(this,h,cell,quantity);
        if (kind==Kind.DRINK_POTION||kind.selectorPotionAction()||kind==Kind.THROW_POTION||kind==Kind.DRAGON_BREATH||kind==Kind.READ_SCROLL||kind==Kind.READ_TARGET_SCROLL||kind.pendingScrollAction())
            return CoopConsumables.execute(this,h,kind,cell,quantity);
        if (kind==Kind.EQUIP_ITEM||kind==Kind.UNEQUIP_ITEM||kind==Kind.TRANSFER_CLASS_ARMOR)
            return CoopEquipment.execute(this,h,kind,cell,quantity);
        if (kind==Kind.SELL_OFFER) return shopBook.sell(floor,h,cell);
        if (kind==Kind.STEAL_OFFER) return shopBook.steal(floor,h,cell,quantity);
        if (kind==Kind.BUY_OFFER) return shopBook.buy(floor,h,cell);
        if (kind==Kind.PICKUP_ITEM) return itemAccess.pickup(h,floor,itemAccess.pickupCandidate(h,floor,cell));
        if (kind==Kind.DROP_ITEM) return itemAccess.drop(h,itemAccess.dropCandidate(h,slotOf(h),cell,quantity),quantity);
        if (kind == Kind.UNLOCK) return h.finishCoopUnlock(cell);
        Heap heap = floor.heaps.get(h.pos);
        if(kind==Kind.PICKUP_ASH)return pickupAsh(h,cell);
        Item item = pickupCandidate(h, kind,cell);
        if (item == null || !item.doPickUp(h, h.pos)) return false;
        heap.remove(item);itemAccess.invalidate(item);
        return true;
    }

    /** Keep the actual native loot instance; no secondary roll and no cloned
     * generation resource. Unsupported pickups remain a physical heap. */
    public void collectArmbandLoot(Hero owner,Item item){
        if(!canTrade(owner)||!Actor.isCurrentActor(owner)||item==null)throw new IllegalStateException("Invalid armband loot");
        boolean safeGold=item.getClass()==Gold.class&&item.quantity()>0&&(long)Dungeon.gold+item.quantity()<=Integer.MAX_VALUE;
        boolean safeOrdinary=CoopItemAccess.ordinary(item)&&CoopItemAccess.supportsPickup(item,owner);
        if((safeGold||safeOrdinary)&&owner.pickupInstantForCoop(item))itemAccess.invalidate(item);
        else floor.drop(item,owner.pos);
    }

    public boolean autoPickupOrdinary(Hero h) {
        if (!Actor.isCurrentActor(h)||!canTrade(h)||Dungeon.branch!=0)return false;
        Heap heap=floor.heaps.get(h.pos);
        if(heap==null||heap.type!=Heap.Type.HEAP||heap.peek()==null)return false;
        Item item=CoopItemAccess.selectedGroundItem(heap);
        if(supportedKey(item)||item.getClass()==Gold.class||item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal.class){
            if(item.quantity()<=0||item.getClass()==Gold.class&&(long)Dungeon.gold+item.quantity()>Integer.MAX_VALUE
                    ||item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal.class&&(long)Dungeon.energy+item.quantity()>Integer.MAX_VALUE)return false;
            if(!item.doPickUp(h,h.pos))return false;
            heap.remove(item);itemAccess.invalidate(item);return true;
        }
        return itemAccess.pickup(h,floor,item);
    }

    public boolean canPickupAsh(Hero buyer) {return pickupCandidate(buyer,Kind.PICKUP_ASH,-1)!=null;}
    public boolean pickupAsh(Hero buyer) {return pickupAsh(buyer,-1);}
    private boolean pickupAsh(Hero buyer,int handle){
        if(!Actor.isCurrentActor(buyer))return false;
        Item item=pickupCandidate(buyer,Kind.PICKUP_ASH,handle);
        if(item==null)return false;
        Heap heap=floor.heaps.get(buyer.pos);
        ledger.collect(item.quantity());
        heap.remove(item);itemAccess.invalidate(item);
        buyer.spendFixedActionTime(1);
        return true;
    }

    public enum RecallEligibility {
        NOT_ACTIVE, NOT_LOST, TOO_EARLY, BUSY, TIME_FROZEN, NO_ASH, NO_GOLD, TOO_FAR, NO_SPACE, READY
    }
    public static final class RecallOffer {
        public final RecallEligibility eligibility;
        public final int merchantId;
        private RecallOffer(RecallEligibility eligibility,int merchantId){
            this.eligibility=eligibility;this.merchantId=merchantId;
        }
    }
    private RecallEligibility recallPrerequisite(Hero buyer){
        int slot=slotOf(buyer);
        if(slot<0||active()!=this||won||life[slot]!=Life.ACTIVE||!buyer.isAlive())return RecallEligibility.NOT_ACTIVE;
        if(life[1-slot]!=Life.LOST)return RecallEligibility.NOT_LOST;
        if(Dungeon.depth<6)return RecallEligibility.TOO_EARLY;
        if(hasPendingRead(buyer)||rescue!=null)return RecallEligibility.BUSY;
        if(frozen(buyer))return RecallEligibility.TIME_FROZEN;
        if(ledger.seals()<=0)return RecallEligibility.NO_ASH;
        if(Dungeon.gold<CoopResurrectionLedger.priceAt(Dungeon.depth))return RecallEligibility.NO_GOLD;
        return RecallEligibility.READY;
    }
    private boolean validRecallShop(Hero buyer,Shopkeeper shop){
        return shop!=null&&shop.isAlive()&&floor.mobs.contains(shop)&&Actor.findById(shop.id())==shop
                &&floor.adjacent(buyer.pos,shop.pos)&&buyer.fieldOfView!=null&&shop.pos>=0
                &&shop.pos<buyer.fieldOfView.length&&buyer.fieldOfView[shop.pos];
    }
    private int recallLanding(Hero buyer){
        // Native legal empty tile, not a wall, pit, trap, stair or actor.
        for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
            int cell=buyer.pos+dy*floor.width()+dx;
            if(legalCell(cell)&&Actor.findChar(cell)==null&&floor.getTransition(cell)==null)return cell;
        }
        return -1;
    }
    public RecallOffer recallOffer(Hero buyer){
        RecallEligibility stage=recallPrerequisite(buyer);
        if(stage!=RecallEligibility.READY)return new RecallOffer(stage,-1);
        int merchant=-1;
        for(Mob m:floor.mobs)if(m instanceof Shopkeeper&&validRecallShop(buyer,(Shopkeeper)m)
                &&(merchant<0||m.id()<merchant))merchant=m.id();
        if(merchant<0)return new RecallOffer(RecallEligibility.TOO_FAR,-1);
        if(recallLanding(buyer)<0)return new RecallOffer(RecallEligibility.NO_SPACE,-1);
        return new RecallOffer(RecallEligibility.READY,merchant);
    }
    private int recallCell(Hero buyer, Shopkeeper shop) {
        if(recallPrerequisite(buyer)!=RecallEligibility.READY||!validRecallShop(buyer,shop))return -1;
        return recallLanding(buyer);
    }
    public boolean canRecall(Hero buyer, Shopkeeper shop) { return recallCell(buyer, shop) >= 0; }
    public boolean recall(Hero buyer, Shopkeeper shop) {
        if (!Actor.isCurrentActor(buyer)) return false;
        int cell = recallCell(buyer, shop);
        if (cell < 0) return false;
        int slot = 1 - slotOf(buyer);
        Hero target = heroes()[slot];
        buyer.spendFixedActionTime(1);
        ledger.redeem();
        Dungeon.gold -= CoopResurrectionLedger.priceAt(Dungeon.depth);
        life[slot] = Life.ACTIVE;
        target.pos = cell;
        target.HP = Math.max(1, (int)Math.ceil(target.HT * .5));
        TowerPotionRules.moveExcessToGround(target);
        ((Char)target).onRescuedFromZeroHP();
        // The merchant returns a lost hero (full native resurrection), not
        // a temporary battlefield rescue. Remove old suffering after owner
        // state has been restored and never leave detached buffs suspended.
        java.util.Set<Buff> priorBuffs=new java.util.HashSet<>(target.buffs());
        Reason.restoreAfterFullResurrection(target);
        for(Buff old:priorBuffs)if(!target.buffs().contains(old))pausedBuffs.remove(old);
        synchronizeRevivedLock(slot);
        Actor.rebaseCoopActor(target, 0);
        for (Buff buff : target.buffs()) {
            Float debt = pausedBuffs.remove(buff);
            Actor.rebaseCoopActor(buff, debt == null ? Math.max(0, buff.cooldown()) : debt);
        }
        guardUntil[slot] = -1;
        inputs.setSpectator(slot, false);
        inputs.setDowned(slot, false);
        return true;
    }

    public void refreshVision() {
        if (active() != this) throw new IllegalStateException("Party no longer occupies this floor");
        com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.reconcileCoopFuses(floor);
        // Never let a character's personal visibility alias the shared rendering mask.
        for (Hero h : heroes()) {
            if (h.fieldOfView == null || h.fieldOfView.length != floor.length()
                    || h.fieldOfView == floor.heroFOV || primary.fieldOfView == companion.fieldOfView) {
                h.fieldOfView = new boolean[floor.length()];
            }
            if (h.isAlive()) floor.updateFieldOfView(h, h.fieldOfView);
            else {
                if (incapacitated(h)) h.HP = 0;
                java.util.Arrays.fill(h.fieldOfView, false);
            }
        }
        PersonalMapMemory[] memory=memories(floor);
        for (int cell = 0; cell < floor.length(); cell++) {
            if(primary.fieldOfView[cell])memory[0].remember(floor,cell,false);
            if(companion.fieldOfView[cell])memory[1].remember(floor,cell,false);
            floor.heroFOV[cell] = primary.fieldOfView[cell] || companion.fieldOfView[cell];
            floor.visited[cell] |= floor.heroFOV[cell];
        }
        java.util.HashSet<Integer> nowVisible = new java.util.HashSet<>();
        java.util.HashSet<Integer> nowClose = new java.util.HashSet<>();
        for (Mob mob : floor.mobs.toArray(new Mob[0])) {
            if (!visibleThreat(mob)) continue;
            nowVisible.add(mob.id());
            if (life[0] != Life.LOST && floor.adjacent(mob.pos, primary.pos)
                    || life[1] != Life.LOST && floor.adjacent(mob.pos, companion.pos))
                nowClose.add(mob.id());
        }
        boolean newThreat = !visibleThreats.containsAll(nowVisible) || !closeThreats.containsAll(nowClose);
        visibleThreats = nowVisible;
        closeThreats = nowClose;
        if (hasThreat()) lastThreat = Actor.absoluteTime();
        boolean combat = life[0] == Life.DOWNED || life[1] == Life.DOWNED || Actor.absoluteTime() - lastThreat < COMBAT_LINGER
                || primary.isAlive()&&primary.buff(TimekeepersHourglass.timeFreeze.class)!=null
                || companion.isAlive()&&companion.buff(TimekeepersHourglass.timeFreeze.class)!=null
                || primary.isAlive()&&primary.buff(TimekeepersHourglass.timeStasis.class)!=null
                || companion.isAlive()&&companion.buff(TimekeepersHourglass.timeStasis.class)!=null;
        CoopActorInputs.Mode next = combat ? CoopActorInputs.Mode.COMBAT : CoopActorInputs.Mode.EXPLORATION;
        if (next != inputs.mode()) inputs.changeMode(next);
        else if (newThreat) inputs.invalidateWorldInput();
        GameScene.updateFog();
    }

    private boolean visibleThreat(Mob mob) {
        if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire)
            return mob.isAlive()&&((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire)mob).coopActivated()
                    &&floor.heroFOV[mob.pos];
        if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SentryRoom.Sentry)
            return mob.isAlive() && (floor.heroFOV[mob.pos] ||
                    ((com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SentryRoom.Sentry)mob).coopCharging());
        return mob.isAlive() && mob.alignment == Char.Alignment.ENEMY
                && mob.pos >= 0 && mob.pos < floor.length() && floor.heroFOV[mob.pos]
                && mob.isVisibleEnemyForHero();
    }

    public boolean hasThreat() {
        // A live physical bomb is a timed hazard, not a free transition or
        // exploration alignment opportunity before its native detonation.
        if(com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.hasCoopFuse(floor))return true;
        for (Mob mob : floor.mobs.toArray(new Mob[0])) {
            if (visibleThreat(mob)) return true;
            if(miningDiagnostic&&Dungeon.branch==1&&mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer
                    &&mob.isAlive()&&(((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer)mob).coopThrowWarningCells().length>0
                    ||!mob.buffs(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.GnollRockFall.class).isEmpty()))return true;
            if(miningDiagnostic&&Dungeon.branch==1&&mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper
                    &&mob.isAlive()&&(((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper)mob).coopThrowWarningCells().length>0
                    ||!mob.buffs(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.GnollRockFall.class).isEmpty()))return true;
            if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire&&mob.isAlive()
                    &&((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire)mob).coopWarningCells().length>0)return true;
            if (!mob.isAlive() || mob.alignment != Char.Alignment.ENEMY) continue;
            if (mob.state == mob.HUNTING && contains(mob.enemy()) && !incapacitated(mob.enemy())) return true;
        }
        return false;
    }

    @Override public void close() {
        if (installed != this) return;
        inputs.invalidateWorldInput();
        cancelRescue(0);
        if (rescue != null) cancelRescue(1);
        for (Bleedout timer : expiries) if (timer != null) Actor.remove(timer);
        ascent.close();
        for(Hero h:heroes())Challenge.finishForCoop(h,false);
        for(Hero h:heroes()){
            TimekeepersHourglass.timeFreeze freeze=h.buff(TimekeepersHourglass.timeFreeze.class);
            if(freeze!=null)freeze.discardForCoopClose();
            TimekeepersHourglass.timeStasis stasis=h.buff(TimekeepersHourglass.timeStasis.class);
            if(stasis!=null)stasis.detach();
        }
        installed = null;
        if (Actor.findById(companion.id()) == companion) Actor.remove(companion);
        if (Dungeon.level == floor && Dungeon.hero == primary) {
            primary.fieldOfView = floor.heroFOV;
            floor.updateFieldOfView(primary, floor.heroFOV);
        }
    }
}
