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
    public static boolean generatingCoop(){return generation.get()!=null;}
    public static com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass shopHourglass(){return shopGlass.get();}
    private CoopResourceBudget(){}
    public static boolean supported(int version){return version>=0&&version<=VERSION;}
    public static <T> T generate(int version,Supplier<T> action){return generate(version,null,action);}
    /** Carry the selected physical artifact through the detached generation
     * boundary, without replacing Dungeon.hero or multiplying shop stock. */
    public static <T> T generate(int version,com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass glass,Supplier<T> action){
        if(!supported(version)||generation.get()!=null)throw new IllegalStateException("Invalid native economy generation scope");
        generation.set(version);shopGlass.set(glass);
        try{return action.get();}finally{generation.remove();shopGlass.remove();}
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
