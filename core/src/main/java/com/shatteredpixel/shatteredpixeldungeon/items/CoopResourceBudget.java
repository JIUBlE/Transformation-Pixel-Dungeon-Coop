package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import java.util.function.Supplier;

/** New-room-only, deterministic supplemental progression. The baseline
 * content plan and its RNG remain untouched, as do all single-player runs.
 * Version 0 is the legacy cooperative economy. */
public final class CoopResourceBudget {
    public static final int VERSION=1;
    private static final ThreadLocal<Integer> generation=new ThreadLocal<>();
    private CoopResourceBudget(){}
    public static boolean supported(int version){return version==0||version==VERSION;}
    public static <T> T generate(int version,Supplier<T> action){
        if(!supported(version)||generation.get()!=null)throw new IllegalStateException("Invalid native economy generation scope");
        generation.set(version);
        try{return action.get();}finally{generation.remove();}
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
    /** Materialize a supplementary unit in the existing carrier, not a new
     * room, container, RNG draw, or separate ground item. The extra unit has
     * its own persisted source identity and normal scroll semantics. */
    static void augment(ContentPlan.Floor floor,GenerationPlan.Drop drop,Item item){
        if(!Integer.valueOf(VERSION).equals(generation.get())||floor.context.branch!=0)return;
        int depth=floor.context.depth;
        if(!sourceId(floor.context.generationVersion,floor.context.seed,depth,"upgrade").equals(drop.sourceId)
                ||extraUpgrade(floor.context.seed,depth,floor.profile.challenges)==0)return;
        if(item.getClass()!=ScrollOfUpgrade.class||item.quantity()!=1)
            throw new IllegalStateException("Native scheduled upgrade changed type or quantity");
        ScrollOfUpgrade extra=new ScrollOfUpgrade();
        extra.setGenerationSource(drop.sourceId+"/coop-extra/0");
        item.merge(extra);
        if(item.quantity()!=2||extra.quantity()!=0||item.generationSources().size()!=2)
            throw new IllegalStateException("Native upgrade source ledger mismatch");
    }
}
