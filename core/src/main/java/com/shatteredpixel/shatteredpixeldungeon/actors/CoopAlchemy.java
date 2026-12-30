package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Reason;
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
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.*;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.*;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

/** Authority-only station recipes. All prices and quantities are recomputed from actual owned items. */
final class CoopAlchemy {
    private CoopAlchemy(){}
    private static boolean safe(CoopParty party,Hero owner){
        return party.canTrade(owner)&&!party.hasPendingRead(owner)&&!owner.belongings.lostInventory()&&Dungeon.branch==0
                &&party.inputs().mode()==Mode.EXPLORATION&&owner.paralysed<=0&&Dungeon.level!=null;
    }
    private static AlchemistsToolkit equippedToolkit(Hero owner){
        for(Item item:new Item[]{owner.belongings.artifact,owner.belongings.misc})
            if(item!=null&&item.getClass()==AlchemistsToolkit.class&&item.whaleOwner()==0&&!item.isExtractionRaidLoot()
                    &&!Challenges.isItemBlocked(item))return (AlchemistsToolkit)item;
        return null;
    }
    private static AlchemistsToolkit readyToolkit(Hero owner){
        AlchemistsToolkit kit=equippedToolkit(owner);
        return kit!=null&&kit.readyForCoop(owner)?kit:null;
    }
    static int toolkitEnergy(CoopParty party,Hero owner){
        if(!safe(party,owner)||owner.pointsNegative(Talent.ALCHEMY_ACCIDENT)>0)return -1;
        AlchemistsToolkit kit=readyToolkit(owner);return kit==null?-1:kit.availableEnergy();
    }
    static int toolkitUpgradeLimit(CoopParty party,Hero owner,Item item){
        if(!safe(party,owner)||item==null||item!=equippedToolkit(owner)||item.cursed||owner.buff(MagicImmune.class)!=null)return 0;
        return Math.max(0,Math.min(((AlchemistsToolkit)item).levelCap()-item.level(),Dungeon.energy/6));
    }
    private static long availableEnergy(CoopParty party,Hero owner){
        return (long)Dungeon.energy+Math.max(0,toolkitEnergy(party,owner));
    }
    static boolean available(CoopParty party,Hero owner){
        if(!safe(party,owner)||owner.pointsNegative(Talent.ALCHEMY_ACCIDENT)>0)return false;
        AlchemistsToolkit.kitEnergy kit=owner.buff(AlchemistsToolkit.kitEnergy.class);
        if(kit!=null&&kit.isCursed())return false;
        if(readyToolkit(owner)!=null)return true;
        for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
            int x=owner.pos%Dungeon.level.width()+dx,y=owner.pos/Dungeon.level.width()+dy;
            if(x<0||y<0||x>=Dungeon.level.width()||y>=Dungeon.level.height())continue;
            int cell=y*Dungeon.level.width()+x;
            if(Dungeon.level.map[cell]==Terrain.ALCHEMY&&owner.fieldOfView!=null&&owner.fieldOfView[cell])return true;
        }
        return false;
    }
    static boolean reasonAllowed(CoopParty party,Hero owner){
        if(!available(party,owner)||owner.heroClass!=HeroClass.FRIAR
                ||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(owner)
                ||Dungeon.energy==Integer.MAX_VALUE)return false;
        Reason reason=owner.buff(Reason.class);
        // Native AlchemyScene deliberately requires strictly more than five.
        return reason!=null&&reason.reason>5;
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
    // Private catalogue: each offer identifies exact currently owned material
    // units. No intermediate staging slots, reservation, RNG or preview brew.
    static final class Plan {
        final int id,cost;
        final String name;
        final int[] materialHandles;
        final Recipe recipe;
        final ArrayList<Item> parts;
        Plan(int id,int cost,String name,int[] handles,Recipe recipe,ArrayList<Item> parts){
            this.id=id;this.cost=cost;this.name=name;materialHandles=handles.clone();this.recipe=recipe;this.parts=parts;
        }
    }
    private static boolean resinMaterial(Hero owner,Item item){
        // Original ingredient rule needs curse knowledge, not identification.
        // No preview yield or hidden level is exposed. Reject impossible
        // negative or overflowing output before detaching a physical wand.
        if(!ArcaneResin.coopPhysicalWand(owner,item)||!item.cursedKnown||item.cursed)return false;
        long level=(long)item.level()-((com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand)item).resinBonus;
        return level>=0&&2*(level+1)+3<=Integer.MAX_VALUE/32;
    }
    private static boolean planMaterial(Hero owner,Item item){
        if(resinMaterial(owner,item))return true;
        return material(owner,item)||item!=null&&item.quantity()>0&&owner.belongings.backpack.contains(item)
                &&!item.isEquipped(owner)&&item.whaleOwner()==0&&!item.isExtractionRaidLoot()&&!Challenges.isItemBlocked(item)
                &&item.isIdentified()&&!item.cursed&&(item.getClass()==GooBlob.class||item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.quest.MetalShard.class||item.getClass()==Honeypot.ShatteredPot.class||item.getClass()==Food.class
                ||item.getClass()==Pasty.class||item.getClass()==StewedMeat.class||item.getClass()==ChargrilledMeat.class
                ||item.getClass()==FrozenCarpaccio.class||item.getClass()==Blandfruit.class&&((Blandfruit)item).potionAttrib==null);
    }
    private static final Recipe.SimpleRecipe[] ADVANCED={
            new BlizzardBrew.Recipe(),new InfernalBrew.Recipe(),new AquaBrew.Recipe(),new ShockingBrew.Recipe(),
            new ElixirOfDragonsBlood.Recipe(),new ElixirOfIcyTouch.Recipe(),new ElixirOfToxicEssence.Recipe(),
            new ElixirOfMight.Recipe(),new ElixirOfFeatherFall.Recipe(),new CausticBrew.Recipe(),
            new com.shatteredpixel.shatteredpixeldungeon.items.spells.MetamorphosisPrism.Recipe(),
            new com.shatteredpixel.shatteredpixeldungeon.items.spells.ReclaimTrap.Recipe(),new ElixirOfArcaneArmor.Recipe(),new ElixirOfAquaticRejuvenation.Recipe(),new ElixirOfHoneyedHealing.Recipe()
    };
    private static ArrayList<Item> units(Map<Class<?>,ArrayList<Item>> owned,Class<?> type,int qty){
        ArrayList<Item> out=new ArrayList<>();List<Item> list=owned.get(type);
        if(list!=null)for(Item item:list)for(int i=0;i<item.quantity()&&out.size()<qty;i++)out.add(item);
        return out.size()==qty?out:null;
    }
    private static boolean addPlan(CoopParty party,Hero owner,ArrayList<Plan> out,HashSet<String> keys,
                                   Recipe recipe,String name,ArrayList<Item> parts){
        if(parts==null||parts.size()<1||parts.size()>3||!recipe.testIngredients(new ArrayList<>(parts)))return false;
        int slot=party.slotOf(owner);int[] handles=new int[parts.size()];
        for(int i=0;i<parts.size();i++){
            Item item=parts.get(i);int used=0;
            for(Item part:parts)if(part==item)used++;
            if(!planMaterial(owner,item)||used>item.quantity())return false;
            handles[i]=party.itemAccess().inventoryHandle(item,owner,slot);if(handles[i]<=0)return false;
        }
        int cost=Talent.alchemyEnergyCost(owner,recipe.cost(new ArrayList<>(parts)));
        if(Dungeon.level instanceof TowerLevel)cost=TowerGenerationRules.alchemyCost(cost,Dungeon.level.feeling);
        if(cost<0||cost>=Integer.MAX_VALUE)return false;
        AlchemistsToolkit kit=readyToolkit(owner);
        int privateCost=kit==null?0:Math.min(cost,kit.availableEnergy());
        String key=recipe.getClass().getName()+":"+cost+":"+Arrays.toString(handles)+":"
                +(kit==null?0:party.itemAccess().inventoryHandle(kit,owner,slot))+":"+privateCost;
        if(!keys.add(key))return false;
        out.add(new Plan(party.itemAccess().alchemyId(slot,key),cost,name,handles,recipe,parts));return true;
    }
    private static String name(Class<? extends Item> type){return Messages.get(type,"name");}
    static List<Plan> plans(CoopParty party,Hero owner){
        ArrayList<Plan> out=new ArrayList<>();HashSet<String> keys=new HashSet<>();
        int slot=party.slotOf(owner);
        if(!available(party,owner)){party.itemAccess().retainAlchemy(slot,keys);return out;}
        Map<Class<?>,ArrayList<Item>> owned=new LinkedHashMap<>();
        for(Item item:owner.belongings.backpack)if(planMaterial(owner,item))
            owned.computeIfAbsent(item.getClass(),k->new ArrayList<>()).add(item);
        for(Recipe.SimpleRecipe recipe:ADVANCED){
            ArrayList<Item> parts=new ArrayList<>();Class<? extends Item>[] types=recipe.coopInputTypes();int[] qty=recipe.coopInputQuantities();
            for(int i=0;i<types.length;i++){
                ArrayList<Item> found=units(owned,types[i],qty[i]);if(found==null){parts=null;break;}parts.addAll(found);
            }
            addPlan(party,owner,out,keys,recipe,name(recipe.coopOutputType()),parts);
        }
        for(ArrayList<Item> list:owned.values())for(Item item:list)
            if(resinMaterial(owner,item)){
                ArrayList<Item> parts=new ArrayList<>();parts.add(item);
                addPlan(party,owner,out,keys,new ArcaneResin.Recipe(),name(ArcaneResin.class),parts);
            }
        // The original fruit recipe accepts just one uncooked fruit and one
        // supported seed; mixed potion recipes retain all original probability.
        ArrayList<Class<?>> seeds=new ArrayList<>();
        for(Class<?> type:owned.keySet())if(Potion.SeedToPotion.types.containsKey(type))seeds.add(type);
        seeds.sort(java.util.Comparator.comparing(Class::getName));
        for(int i=0;i<seeds.size();i++){
            Class<?> type=seeds.get(i);
            ArrayList<Item> fruit=units(owned,Blandfruit.class,1),seed=units(owned,type,1);
            if(fruit!=null&&seed!=null){fruit.addAll(seed);addPlan(party,owner,out,keys,new Blandfruit.CookFruit(),name(Blandfruit.class),fruit);}
            for(int j=i;j<seeds.size();j++)for(int k=j;k<seeds.size();k++){
                // Same-type recipe already available in the per-stack basic menu.
                if(i==j&&j==k)continue;
                int[] indices={i,j,k};ArrayList<Item> parts=new ArrayList<>();
                for(int n=0;n<indices.length;){
                    int end=n+1;while(end<indices.length&&indices[end]==indices[n])end++;
                    ArrayList<Item> found=units(owned,seeds.get(indices[n]),end-n);
                    if(found==null){parts=null;break;}parts.addAll(found);n=end;
                }
                addPlan(party,owner,out,keys,new Potion.SeedToPotion(),"混合种子炼药",parts);
            }
        }
        for(Class<?> meat:new Class<?>[]{MysteryMeat.class,StewedMeat.class,ChargrilledMeat.class,FrozenCarpaccio.class}){
            ArrayList<Item> ration=units(owned,Food.class,1),pasty=units(owned,Pasty.class,1),m=units(owned,meat,1);
            if(ration!=null&&pasty!=null&&m!=null){ration.addAll(pasty);ration.addAll(m);addPlan(party,owner,out,keys,new MeatPie.Recipe(),name(MeatPie.class),ration);}
        }
        party.itemAccess().retainAlchemy(slot,keys);
        return Collections.unmodifiableList(out);
    }
    private static Plan findPlan(CoopParty party,Hero owner,int handle,int quote){
        if(quote<=0)return null;
        for(Plan p:plans(party,owner))if(p.id==handle&&p.cost==quote-1&&p.cost<=availableEnergy(party,owner))return p;
        return null;
    }
    private static void finishCraft(Hero owner,Recipe recipe,ArrayList<Item> inputs,int cost){
        Item result;
        if(recipe instanceof ExoticPotion.PotionToExotic)result=((ExoticPotion.PotionToExotic)recipe).brewFor(owner,inputs);
        else if(recipe instanceof ExoticScroll.ScrollToExotic)result=((ExoticScroll.ScrollToExotic)recipe).brewFor(owner,inputs);
        else if(recipe instanceof Scroll.ScrollToStone)result=((Scroll.ScrollToStone)recipe).brewFor(owner,inputs);
        else if(recipe instanceof Potion.SeedToPotion)result=((Potion.SeedToPotion)recipe).brewFor(owner,inputs);
        else if(recipe instanceof MeatPie.Recipe)result=((MeatPie.Recipe)recipe).brewFor(owner,inputs);
        else if(recipe.getClass()==ElixirOfMight.Recipe.class)result=CoopResourceBudget.brewMight(owner,(ElixirOfMight.Recipe)recipe,inputs);
        else if(recipe instanceof ArcaneResin.Recipe)result=((ArcaneResin.Recipe)recipe).brewForCoop(owner,inputs);
        else if(recipe instanceof com.shatteredpixel.shatteredpixeldungeon.items.spells.ReclaimTrap.Recipe)result=((com.shatteredpixel.shatteredpixeldungeon.items.spells.ReclaimTrap.Recipe)recipe).brewForCoop(owner,inputs);
        else if(recipe instanceof Blandfruit.CookFruit)result=recipe.brew(inputs);
        else result=((Recipe.SimpleRecipe)recipe).brewFor(owner,inputs);
        if(result==null||result.quantity()<=0)throw new IllegalStateException("native recipe did not produce output");
        AlchemistsToolkit kit=readyToolkit(owner);
        int sharedCost=kit==null?cost:kit.consumeEnergyFor(owner,cost);
        Dungeon.energy-=sharedCost;
        com.shatteredpixel.shatteredpixeldungeon.journal.Catalog.countUses(EnergyCrystal.class,sharedCost);
        if(cost>0)Talent.onAlchemyEnergyConsumed(owner);
        Statistics.itemsCrafted++;Badges.validateItemsCrafted();
        if(!result.collect(owner.belongings.backpack))Dungeon.level.drop(result,owner.pos);
    }
    static boolean canUse(CoopParty party,Hero owner,Kind kind,int handle,int code){
        if(kind==Kind.ALCHEMY_REASON)return handle==-1&&code==0&&reasonAllowed(party,owner);
        if(code<=0)return false;
        if(kind==Kind.ALCHEMY_TOOLKIT_UPGRADE){
            AlchemistsToolkit kit=equippedToolkit(owner);
            return kit!=null&&code<=toolkitUpgradeLimit(party,owner,kit)
                    &&party.itemAccess().inventoryHandle(kit,owner,party.slotOf(owner))==handle;
        }
        if(!available(party,owner))return false;
        if(kind==Kind.ALCHEMY_PLAN)return findPlan(party,owner,handle,code)!=null;
        Item item=candidate(party,owner,handle);
        if(item==null)return false;
        if(kind==Kind.ALCHEMY_CRAFT){int cost=price(owner,item,code);return cost>=0&&cost<=availableEnergy(party,owner);}
        if(kind!=Kind.ALCHEMY_ENERGIZE)return false;
        int unit=energyPerUnit(party,owner,item);
        return unit>0&&code<=item.quantity()&&(long)Dungeon.energy+(long)unit*code<=Integer.MAX_VALUE;
    }
    static boolean execute(CoopParty party,Hero owner,Kind kind,int handle,int code){
        if(!Actor.isCurrentActor(owner)||!canUse(party,owner,kind,handle,code))return false;
        if(kind==Kind.ALCHEMY_REASON){
            Dungeon.energy++;
            Reason.loseReason(owner,5);
            owner.spendFixedActionTime(0);
            return true;
        }
        if(kind==Kind.ALCHEMY_TOOLKIT_UPGRADE){
            AlchemistsToolkit kit=equippedToolkit(owner);
            if(!kit.energizeForCoop(owner,code))return false;
            party.itemAccess().invalidate(kit);
            owner.spendFixedActionTime(0);return true;
        }
        if(kind==Kind.ALCHEMY_PLAN){
            Plan plan=findPlan(party,owner,handle,code);if(plan==null)return false;
            ArrayList<Item> inputs=new ArrayList<>();
            for(Item part:plan.parts){
                Item unit=part.detach(owner.belongings.backpack);
                if(unit==null||unit.quantity()!=1)throw new IllegalStateException("missing planned material");
                inputs.add(unit);party.itemAccess().invalidate(part);
            }
            finishCraft(owner,plan.recipe,inputs,plan.cost);
            owner.spendFixedActionTime(0);return true;
        }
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
            finishCraft(owner,r,inputs,cost);
        }
        owner.spendFixedActionTime(0);
        return true;
    }
}
