package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.MetalShard;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Personal native body-planting and slime materials; no selector or global hero substitution. */
final class CoopSlime {
    private CoopSlime(){}
    private static boolean owned(Hero h,Item item){
        CoopParty party=CoopParty.active();
        return party!=null&&h!=null&&party.canTrade(h)&&item!=null&&item.quantity()>0
                &&item.whaleOwner()==0&&!item.isExtractionRaidLoot()&&!h.belongings.lostInventory()
                &&h.belongings.backpack.contains(item)&&party.ownerOf(item)==h;
    }
    static boolean bodyAllowed(Hero h,Item item){
        return owned(h,item)&&h.heroClass==HeroClass.SLIMEGIRL&&item instanceof Plant.Seed
                &&((Plant.Seed)item).personalBodyPlantSupported();
    }
    static boolean eatSeedAllowed(Hero h,Item item){
        return owned(h,item)&&h.heroClass!=HeroClass.SLIMEGIRL&&h.hasTalent(Talent.SLIME_GREENHOUSE)
                &&item instanceof Plant.Seed&&((Plant.Seed)item).ordinaryCoopSeed()
                &&(h.pointsInTalent(Talent.SLIME_GREENHOUSE)<2||((Plant.Seed)item).personalBodyPlantSupported());
    }
    static boolean plantAllowed(Hero h,Item item){
        return owned(h,item)&&item instanceof Plant.Seed&&((Plant.Seed)item).ordinaryCoopSeed()
                &&((Plant.Seed)item).canPlantOnGroundForCoop(h);
    }
    static boolean materialAllowed(Hero h,Item item){
        return owned(h,item)&&h.heroClass==HeroClass.SLIMEGIRL
                &&(item.getClass()==GooBlob.class||item.getClass()==MetalShard.class);
    }
    static boolean canUse(Hero h,Kind kind,Item item,int arg){
        if(arg!=0)return false;
        switch(kind){
            case SEED_BODY:return bodyAllowed(h,item);
            case SEED_EAT:return eatSeedAllowed(h,item);
            case SEED_PLANT:return plantAllowed(h,item);
            case SLIME_MATERIAL:return materialAllowed(h,item);
            default:return false;
        }
    }
    static boolean execute(CoopParty party,Hero h,Kind kind,Item item,int arg){
        if(!Actor.isCurrentActor(h)||!canUse(h,kind,item,arg))return false;
        boolean ok;
        if(kind==Kind.SLIME_MATERIAL)ok=item instanceof GooBlob?((GooBlob)item).eatForCoop(h):((MetalShard)item).eatForCoop(h);
        else ok=((Plant.Seed)item).plantForCoop(h,kind);
        if(ok)party.itemAccess().invalidate(item);
        return ok;
    }
}
