package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import java.util.function.Supplier;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.items.food.*;
import com.watabou.utils.Random;
import java.util.HashMap;
import java.util.Map;

/** New-room-only, deterministic supplemental progression. The baseline
 * content plan and its RNG remain untouched, as do all single-player runs.
 * Version 0 is the legacy cooperative economy. */
public final class CoopResourceBudget {
    public static final int VERSION=3;
    private static final ThreadLocal<Integer> generation=new ThreadLocal<>();
    private static final ThreadLocal<com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass> shopGlass=new ThreadLocal<>();
    private static final ThreadLocal<java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero>> cacheOwners=new ThreadLocal<>();
    public static java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero> cachedRationOwners(){
        java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero> result=cacheOwners.get();
        return result==null?java.util.Collections.emptyList():result;
    }
    public static boolean generatingCoop(){return generation.get()!=null;}
    public static com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass shopHourglass(){return shopGlass.get();}
    private CoopResourceBudget(){}
    public static boolean supported(int version){return version>=0&&version<=VERSION;}
    public static <T> T generate(int version,Supplier<T> action){return generate(version,null,action);}
    /** Carry the selected physical artifact through the detached generation
     * boundary, without replacing Dungeon.hero or multiplying shop stock. */
    public static <T> T generate(int version,com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass glass,Supplier<T> action){
        return generate(version,glass,null,action);
    }
    /** Carry actual talent holders through the detached new-floor creation.
     * The initial run has no invested ranks; later accepted floors receive
     * exactly the standing party members, and retained floors never generate. */
    public static <T> T generate(int version,com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass glass,
            com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party,Supplier<T> action){
        if(!supported(version)||generation.get()!=null)throw new IllegalStateException("Invalid native economy generation scope");
        if(party!=null&&(com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active()!=null
                ||com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero!=party.heroes()[0]))
            throw new IllegalStateException("Expected detached authoritative party generation");
        java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero> owners=new java.util.ArrayList<>();
        if(party!=null)for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero owner:party.heroes())
            if(!party.incapacitated(owner))owners.add(owner);
        generation.set(version);shopGlass.set(glass);cacheOwners.set(java.util.Collections.unmodifiableList(owners));
        try{return action.get();}finally{generation.remove();shopGlass.remove();cacheOwners.remove();}
    }
    public static String sourceId(int generationVersion,long seed,int depth,String type){
        return generationVersion+"/"+seed+"/0/"+depth+"/supply/"+type+"/0";
    }
    public static int extraUpgrade(long seed,int depth,int challenges){
        if(depth<1||depth>25||!GenerationPlan.supplies(seed,depth,0,challenges).emits(GenerationPlan.Supply.UPGRADE))return 0;
        int ordinal=0;
        for(int d=1;d<=depth;d++)if(GenerationPlan.supplies(seed,d,0,challenges).emits(GenerationPlan.Supply.UPGRADE))ordinal++;
        return 3*ordinal/2-3*(ordinal-1)/2-1;
    }
    public static int strengthSources(long seed,int challenges){
        int mask=0;
        for(int d=1;d<=25;d++)if(GenerationPlan.supplies(seed,d,0,challenges).emits(GenerationPlan.Supply.STRENGTH))mask|=1<<d;
        return mask;
    }
    /** A native one-to-one strength upgrade retains the consumed unit's
     * immutable origin, never copies it to an additional product. Only the
     * authority calls this after detaching the exact physical material. */
    public static Item brewMight(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero owner,
            com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfMight.Recipe recipe,
            java.util.ArrayList<Item> materials){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        if(party==null||!party.contains(owner)||!com.shatteredpixel.shatteredpixeldungeon.actors.Actor.isCurrentActor(owner)
                ||materials.size()!=1||materials.get(0).getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength.class
                ||materials.get(0).quantity()!=1||party.ownerOf(materials.get(0))!=null)
            throw new IllegalStateException("Expected detached native strength unit");
        Item input=materials.get(0);
        java.util.List<Item.GenerationSource> sources=input.generationSources();
        Item result=recipe.brewFor(owner,materials);
        if(input.quantity()!=0||!input.generationSources().isEmpty()
                ||result==null||result.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfMight.class
                ||result.quantity()!=1||sources.size()>1)
            throw new IllegalStateException("Invalid native strength upgrade");
        if(sources.size()==1)result.inheritSingleGenerationSource(sources.get(0));
        return result;
    }
    /** Conservative finite supplement to four native monster healing sources.
     * Preserve original chance at zero and the same linear decay family; no
     * extra source opportunity for NO_HEALING, old cooperative saves or solo. */
    public static int healingCap(int original){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty p=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        return p!=null&&p.resourceBudgetVersion()>=3&&!com.shatteredpixel.shatteredpixeldungeon.Dungeon.isChallenged(Challenges.NO_HEALING)?original*5/4:original;
    }
    public static float healingFactor(int original,int spent){
        int cap=healingCap(original);
        return (cap-(float)spent)/cap;
    }
    /** Nominal half-ration units. Native seasonal, class, curse and challenge
     * effects still apply when the physical food is eaten. */
    public static int foodUnits(Class<?> type){
        if(type==Food.class)return 2;
        if(type==Pasty.class)return 3;
        if(type==SmallRation.class||type==MysteryMeat.class)return 1;
        throw new IllegalArgumentException("Unexpected scheduled food type "+type);
    }
    private static String foodSource(ContentPlan.Floor floor,int slot){
        return floor.context.generationVersion+"/"+floor.context.seed+"/0/"+floor.context.depth+"/food/"+slot;
    }
    /** Deterministic allocation from actual planned food IDs, not inventory
     * snapshots. Existing optional shop ration opportunities count toward the
     * target; special room food and seasonal bonuses are outside this budget. */
    public static Map<String,Integer> foodSupplement(ContentPlan.Profile profile,int depth){
        if(depth<1||depth>25)throw new IllegalArgumentException("Food allocation depth");
        int base=0,extra=0,shop=0;
        Map<String,Integer> result=new HashMap<>();
        for(int d=1;d<=depth;d++){
            ContentPlan.Floor floor=profile.floor(d);
            if((profile.challenges&Challenges.NO_FOOD)==0 &&
                    floor.sources.stream().anyMatch(x->x.kind==ContentPlan.Kind.SHOP))shop++;
            for(int slot=0;slot<2;slot++){
                String id=foodSource(floor,slot);
                GenerationPlan.Drop planned=null;
                for(ContentPlan.Source source:floor.sources)for(GenerationPlan.Drop candidate:source.inventory)
                    if(id.equals(candidate.sourceId)){
                        if(planned!=null)throw new IllegalStateException("Duplicate scheduled food source "+id);
                        planned=candidate;
                    }
                if(planned==null)continue;
                if(planned.quantity!=1)throw new IllegalStateException("Unexpected scheduled food quantity");
                int unit=foodUnits(planned.type);base+=unit;
                if(extra+shop+unit<=base*3/4){extra+=unit;result.put(id,unit);}
            }
        }
        return java.util.Collections.unmodifiableMap(result);
    }
    /** Supplemental units stay in the original physical carrier and retain
     * their own persistent source. No new layout or original RNG draw. */
    static void augment(ContentPlan.Floor floor,GenerationPlan.Drop drop,Item item){
        Integer version=generation.get();
        if(version==null||version==0||floor.context.branch!=0)return;
        int depth=floor.context.depth;
        if(depth<1||depth>25)return;
        boolean upgrade=sourceId(floor.context.generationVersion,floor.context.seed,depth,"upgrade").equals(drop.sourceId)
                &&extraUpgrade(floor.context.seed,depth,floor.profile.challenges)>0;
        boolean food=version>=2&&(foodSource(floor,0).equals(drop.sourceId)||foodSource(floor,1).equals(drop.sourceId))
                &&foodSupplement(floor.profile,depth).containsKey(drop.sourceId);
        if(!upgrade&&!food)return;
        if(item.getClass()!=drop.type||item.quantity()!=1||upgrade&&item.getClass()!=ScrollOfUpgrade.class
                ||food&&!Food.supportedCoopFood(item))
            throw new IllegalStateException("Native scheduled resource changed type or quantity");
        Item extra;
        // Preserve original generation RNG even if a food subtype constructor is later extended.
        Random.pushGenerator(Random.seeded(0x434f4f50464f4f44L^floor.context.seed^drop.sourceId.hashCode()));
        try{extra=upgrade?new ScrollOfUpgrade():drop.create();}finally{Random.popGenerator();}
        extra.setGenerationSource(drop.sourceId+"/coop-extra/0");
        item.merge(extra);
        if(item.quantity()!=2||extra.quantity()!=0||item.generationSources().size()!=2)
            throw new IllegalStateException("Native resource source ledger mismatch");
    }
}
