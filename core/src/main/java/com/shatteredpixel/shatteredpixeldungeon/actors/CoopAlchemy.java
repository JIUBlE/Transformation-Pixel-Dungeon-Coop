package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.items.*;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.AlchemistsToolkit;
import com.shatteredpixel.shatteredpixeldungeon.items.food.*;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.ExoticPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ExoticScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.Runestone;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.*;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.*;
import java.util.ArrayList;
import java.util.Arrays;

/** Authority-only station recipes. All prices and quantities are recomputed from actual owned items. */
final class CoopAlchemy {
    private CoopAlchemy(){}
    static boolean available(CoopParty party,Hero owner){
        if(!party.canTrade(owner)||party.pendingRead(owner)!=null||Dungeon.branch!=0
                ||party.inputs().mode()!=Mode.EXPLORATION||owner.paralysed>0
                ||owner.pointsNegative(Talent.ALCHEMY_ACCIDENT)>0||Dungeon.level==null)return false;
        AlchemistsToolkit.kitEnergy kit=owner.buff(AlchemistsToolkit.kitEnergy.class);
        if(kit!=null&&kit.isCursed())return false;
        for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
            int x=owner.pos%Dungeon.level.width()+dx,y=owner.pos/Dungeon.level.width()+dy;
            if(x<0||y<0||x>=Dungeon.level.width()||y>=Dungeon.level.height())continue;
            int cell=y*Dungeon.level.width()+x;
            if(Dungeon.level.map[cell]==Terrain.ALCHEMY&&owner.fieldOfView!=null&&owner.fieldOfView[cell])return true;
        }
        return false;
    }
    private static boolean material(Hero owner,Item item){
        return item!=null&&item.quantity()>0&&owner.belongings.backpack.contains(item)&&!item.isEquipped(owner)
                &&item.whaleOwner()==0&&!item.isExtractionRaidLoot()&&!Challenges.isItemBlocked(item)
                &&item.isIdentified()&&!item.cursed&&(item instanceof Potion||item instanceof Scroll
                ||item instanceof Plant.Seed||item instanceof Runestone||item.getClass()==MysteryMeat.class);
    }
    private static int count(int code){return code==4?3:code>=5&&code<=7?code-4:1;}
    private static ArrayList<Item> preview(Item item,int code){
        ArrayList<Item> parts=new ArrayList<>();
        for(int n=0;n<(code==4?3:1);n++)parts.add(item);
        return parts;
    }
    private static Recipe recipe(Hero owner,Item item,int code){
        if(!material(owner,item)||item.quantity()<count(code))return null;
        Recipe r;
        switch(code){
            case 1:r=new ExoticPotion.PotionToExotic();break;
            case 2:r=new ExoticScroll.ScrollToExotic();break;
            case 3:r=new Scroll.ScrollToStone();break;
            case 4:r=new Potion.SeedToPotion();break;
            case 5:r=new StewedMeat.oneMeat();break;
            case 6:r=new StewedMeat.twoMeat();break;
            case 7:r=new StewedMeat.threeMeat();break;
            default:return null;
        }
        return r.testIngredients(preview(item,code))?r:null;
    }
    private static int price(Hero owner,Item item,int code){
        Recipe r=recipe(owner,item,code);
        if(r==null)return -1;
        int cost=Talent.alchemyEnergyCost(owner,r.cost(preview(item,code)));
        return Dungeon.level instanceof TowerLevel?TowerGenerationRules.alchemyCost(cost,Dungeon.level.feeling):cost;
    }
    static int[] quotes(CoopParty party,Hero owner,Item item){
        int[] result=new int[7];Arrays.fill(result,-1);
        if(available(party,owner)&&material(owner,item))for(int i=0;i<result.length;i++)result[i]=price(owner,item,i+1);
        return result;
    }
    static int energyPerUnit(CoopParty party,Hero owner,Item item){
        if(!available(party,owner)||!material(owner,item))return 0;
        // Restrict energy conversion to audited native families. Exotic previews
        // must never instantiate a potentially unmapped ingredient type.
        if(item instanceof Potion&&!ExoticPotion.regToExo.containsKey(item.getClass())
                &&!ExoticPotion.exoToReg.containsKey(item.getClass()))return 0;
        if(item instanceof Scroll&&!ExoticScroll.regToExo.containsKey(item.getClass())
                &&!ExoticScroll.exoToReg.containsKey(item.getClass()))return 0;
        if(item instanceof Plant.Seed&&!Potion.SeedToPotion.types.containsKey(item.getClass()))return 0;
        if(item.quantity()>Integer.MAX_VALUE/32)return 0;
        int value=item.energyVal();
        return value>0&&value%item.quantity()==0?value/item.quantity():0;
    }
    private static Item candidate(CoopParty party,Hero owner,int handle){
        if(handle<=0)return null;
        for(Item item:owner.belongings.backpack)
            if(party.itemAccess().inventoryHandle(item,owner,party.slotOf(owner))==handle&&material(owner,item))return item;
        return null;
    }
    static boolean canUse(CoopParty party,Hero owner,Kind kind,int handle,int code){
        if(!available(party,owner)||code<=0)return false;
        Item item=candidate(party,owner,handle);
        if(item==null)return false;
        if(kind==Kind.ALCHEMY_CRAFT){int cost=price(owner,item,code);return cost>=0&&cost<=Dungeon.energy;}
        if(kind!=Kind.ALCHEMY_ENERGIZE)return false;
        int unit=energyPerUnit(party,owner,item);
        return unit>0&&code<=item.quantity()&&(long)Dungeon.energy+(long)unit*code<=Integer.MAX_VALUE;
    }
    static boolean execute(CoopParty party,Hero owner,Kind kind,int handle,int code){
        if(!Actor.isCurrentActor(owner)||!canUse(party,owner,kind,handle,code))return false;
        Item item=candidate(party,owner,handle);
        if(kind==Kind.ALCHEMY_ENERGIZE){
            int gain=energyPerUnit(party,owner,item)*code;
            // The protocol offers one or all. Partial stack requests are bounded
            // by the actual stack and use a single native split.
            Item consumed=code==item.quantity()?item.detachAll(owner.belongings.backpack):item.split(code);
            if(consumed==null||consumed.quantity()!=code)throw new IllegalStateException("missing energy material");
            party.itemAccess().invalidate(item);
            Dungeon.energy+=gain;
        }else{
            Recipe r=recipe(owner,item,code);int cost=price(owner,item,code);
            ArrayList<Item> inputs=new ArrayList<>();
            for(int i=0;i<count(code);i++){
                Item unit=item.detach(owner.belongings.backpack);
                if(unit==null||unit.quantity()!=1)throw new IllegalStateException("missing recipe material");
                inputs.add(unit);
            }
            party.itemAccess().invalidate(item);
            Item result;
            if(r instanceof ExoticPotion.PotionToExotic)result=((ExoticPotion.PotionToExotic)r).brewFor(owner,inputs);
            else if(r instanceof ExoticScroll.ScrollToExotic)result=((ExoticScroll.ScrollToExotic)r).brewFor(owner,inputs);
            else if(r instanceof Scroll.ScrollToStone)result=((Scroll.ScrollToStone)r).brewFor(owner,inputs);
            else if(r instanceof Potion.SeedToPotion)result=((Potion.SeedToPotion)r).brewFor(owner,inputs);
            else result=((Recipe.SimpleRecipe)r).brewFor(owner,inputs);
            if(result==null||result.quantity()<=0)throw new IllegalStateException("native recipe did not produce output");
            Dungeon.energy-=cost;
            com.shatteredpixel.shatteredpixeldungeon.journal.Catalog.countUses(EnergyCrystal.class,cost);
            if(cost>0)Talent.onAlchemyEnergyConsumed(owner);
            Statistics.itemsCrafted++;Badges.validateItemsCrafted();
            if(!result.collect(owner.belongings.backpack))Dungeon.level.drop(result,owner.pos);
        }
        owner.spendFixedActionTime(0);
        return true;
    }
}
