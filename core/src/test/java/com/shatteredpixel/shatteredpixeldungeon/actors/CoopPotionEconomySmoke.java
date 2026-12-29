package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.*;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.*;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfMight;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import java.nio.file.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Native generated strength source, real alchemy and inventory inputs, with new-process save proofs.
 * Position and consumable supply fixtures isolate the actions from route/loot luck. */
public final class CoopPotionEconomySmoke {
    public static long seed(){return CoopResourceBudgetSmoke.seed();}
    public static int fixture(CoopGeneratedRun r,int slot){
        int depth=CoopResourceBudgetSmoke.sourceFloors(Dungeon.contentProfile)[0];
        while(Dungeon.depth<depth){
            CoopTransitionSmoke.clearThreats(r);CoopFirstShopSmoke.descend(r);
        }
        CoopTransitionSmoke.clearThreats(r);
        Item source=CoopResourceBudgetSmoke.takeStrength(r,depth,r.party.heroes()[slot]);
        source.identify(false);
        int c=CoopChainsSmoke.AlchemySmoke.fixture(r,slot);
        Dungeon.energy=64;return c;
    }
    private static Item craft(CoopGeneratedRun r,Hero owner){
        r.driver.journal().snapshot(r.party.slotOf(owner));
        for(CoopAlchemy.Plan p:CoopAlchemy.plans(r.party,owner))if(p.recipe.getClass()==ElixirOfMight.Recipe.class){
            int balance=Dungeon.energy;
            CoopEquipmentSmoke.act(r,owner,Kind.ALCHEMY_PLAN,p.id,p.cost+1,true);
            check(Dungeon.energy==balance-16,"exact native Might price");
            return owner.belongings.getItem(ElixirOfMight.class);
        }
        throw new AssertionError("missing Might plan");
    }
    private static void connect(CoopGeneratedRun r){
        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
    }
    private static void save(CoopGeneratedRun r,Path p)throws Exception{
        Files.createDirectories(p);try(CoopRoomStore store=new CoopRoomStore(p)){store.write(r.checkpoint());}
    }
    private static void drink(CoopGeneratedRun r,Hero h,Item item){
        CoopResourceBudgetSmoke.drink(r,h,item);CoopResourceBudgetSmoke.settle(r);
    }
    public static void exoticMaterials(Hero h){
        for(Item p:new Item[]{new PotionOfPurity().quantity(2),new PotionOfHaste(),
                new PotionOfMindVision(),new PotionOfParalyticGas(),new PotionOfHealing()}){
            p.identify(false);check(p.collect(h.belongings.backpack),"identified material");
        }
    }
    private static Item convert(CoopGeneratedRun r,Hero h,Class<? extends Item> base,Class<? extends Item> result){
        Item in=h.belongings.getItem(base);int balance=Dungeon.energy;
        CoopEquipmentSmoke.act(r,h,Kind.ALCHEMY_CRAFT,handle(r,h,in),1,true);
        Item out=h.belongings.getItem(result);
        check(out!=null&&Dungeon.energy==balance-4,"native exotic crafting");
        return out;
    }
    private static void exotics(CoopGeneratedRun r,int slot){
        Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
        int c=CoopChainsSmoke.AlchemySmoke.fixture(r,slot);r.floor.cleanWalls();r.party.refreshVision();Dungeon.energy=40;
        exoticMaterials(a);
        Item stamina=convert(r,a,PotionOfHaste.class,PotionOfStamina.class);
        Item sight=convert(r,a,PotionOfMindVision.class,PotionOfMagicalSight.class);
        Item armor=convert(r,a,PotionOfParalyticGas.class,PotionOfEarthenArmor.class);
        Item shield=convert(r,a,PotionOfHealing.class,PotionOfShielding.class);
        convert(r,a,PotionOfPurity.class,PotionOfCleansing.class);
        Item cleanse=convert(r,a,PotionOfPurity.class,PotionOfCleansing.class);
        check(cleanse.quantity()==2,"two exact crafted cleansing doses");
        drink(r,a,stamina);check(a.buff(Stamina.class)!=null&&b.buff(Stamina.class)==null,"personal stamina");
        drink(r,a,sight);check(a.buff(MagicalSight.class)!=null&&b.buff(MagicalSight.class)==null,"personal magical sight");
        drink(r,a,armor);check(a.buff(Barkskin.class)!=null&&b.buff(Barkskin.class)==null,"personal armor");
        drink(r,a,shield);check(a.shielding()>0&&b.shielding()==0,"personal barrier");
        Buff.affect(a,Cripple.class,20f);Buff.affect(b,Cripple.class,20f);
        drink(r,a,cleanse);check(a.buff(Cripple.class)==null&&b.buff(Cripple.class)!=null,"personal cleanse");
        Buff.detach(a,PotionOfCleansing.Cleanse.class);
        Buff.affect(a,Cripple.class,20f);Buff.affect(b,Cripple.class,20f);
        Level.set(c,Terrain.EMPTY);r.floor.cleanWalls();CoopFirstShopSmoke.moveFixture(r,b,c);
        check(!r.party.friendlyFire(),"default teammate damage off");
        CoopEquipmentSmoke.act(r,a,Kind.THROW_POTION,handle(r,a,a.belongings.getItem(PotionOfCleansing.class)),b.pos,true);
        check(a.belongings.getItem(PotionOfCleansing.class)==null&&b.buff(Cripple.class)==null
                &&b.buff(PotionOfCleansing.Cleanse.class)!=null&&a.buff(Cripple.class)!=null,"supportive native teammate cleanse");
        System.out.println("PASS five real crafted exotic drinks, individual native buffs and supportive ally throw seat="+slot);
    }
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);String mode=args[1];Path dir=Paths.get(args[2]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-might-"),"0.3.2fix1",1006);
        if(mode.equals("write")||mode.equals("exotic")){
            try(CoopGeneratedRun r=CoopGeneratedRun.start(seed(),HeroClass.WARRIOR,HeroClass.MAGE)){
                if(mode.equals("exotic")){exotics(r,slot);return;}
                int c=fixture(r,slot);Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                Item input=a.belongings.getItem(PotionOfStrength.class);
                String source=input.generationSources().get(0).id;
                int sa=a.STR,sb=b.STR;
                Item might=craft(r,a);
                check(might!=null&&might.generationSources().size()==1&&source.equals(might.generationSources().get(0).id)
                    &&a.belongings.getItem(PotionOfStrength.class)==null&&r.party.sharedStrengthSources()==0&&a.STR==sa&&b.STR==sb,"craft transfers source, no premature growth");
                int cell=a.pos;
                CoopEquipmentSmoke.act(r,a,Kind.DROP_ITEM,handle(r,a,might),1,true);
                int drop=ground(r,cell);check(drop>0,"actual Might heap");
                Level.set(c,Terrain.EMPTY);CoopFirstShopSmoke.moveFixture(r,a,c);
                CoopFirstShopSmoke.moveFixture(r,b,cell);
                CoopEquipmentSmoke.act(r,b,Kind.PICKUP_ITEM,drop,0,true);
                check(b.belongings.getItem(ElixirOfMight.class)!=null&&a.belongings.getItem(ElixirOfMight.class)==null,"native handoff");
                save(r,dir);
                System.out.println("PASS actual generated strength crafted, source conserved and native transfer seat="+slot);
            }return;
        }
        try(CoopRoomStore store=new CoopRoomStore(dir);CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
            connect(r);Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            if(mode.equals("read")){
                Item might=b.belongings.getItem(ElixirOfMight.class);
                String id=CoopResourceBudget.sourceId(Dungeon.generationVersion,Dungeon.seed,Dungeon.depth,"strength");
                check(might!=null&&might.generationSources().size()==1&&id.equals(might.generationSources().get(0).id),"origin survives save");
                int sa=a.STR,sb=b.STR,ha=a.HT,hb=b.HT;
                drink(r,b,might);
                check(a.STR==sa+1&&b.STR==sb+1&&a.HT==ha&&b.HT>hb&&b.buff(ElixirOfMight.HTBoost.class)!=null&&a.buff(ElixirOfMight.HTBoost.class)==null
                    &&r.party.sharedStrengthSources()==(1<<Dungeon.depth),"one shared growth, personal max health");
                save(r,dir.resolve("used"));
                System.out.println("PASS restored Might source and native shared strength/personal HP seat="+slot);
            }else{
                check(mode.equals("used")&&r.party.sharedStrengthSources()==(1<<Dungeon.depth)&&b.buff(ElixirOfMight.HTBoost.class)!=null,"durable receipt and max health buff");
                int depth=Dungeon.depth,sa=a.STR,sb=b.STR;
                CoopChainsSmoke.AlchemySmoke.fixture(r,slot);Dungeon.energy=32;
                String id=CoopResourceBudget.sourceId(Dungeon.generationVersion,Dungeon.seed,depth,"strength");
                Item replay=null;
                for(ContentPlan.Source s:Dungeon.contentProfile.floor(depth).sources)for(GenerationPlan.Drop d:s.rewards)
                    if(id.equals(d.sourceId))replay=d.create();
                check(replay!=null&&replay.collect(a.belongings.backpack),"deliberate source replay fixture");
                drink(r,a,craft(r,a));
                check(a.STR==sa+1&&b.STR==sb&&r.party.sharedStrengthSources()==(1<<depth),"no duplicate team reward on transformed replay");
                Item ordinary=new ElixirOfMight();check(ordinary.collect(a.belongings.backpack),"ordinary Might fixture");
                drink(r,a,ordinary);check(a.STR==sa+2&&b.STR==sb,"non-generated Might provides only ordinary personal growth");
                System.out.println("PASS persisted ledger blocks transformed replay and ordinary dose cannot mint shared growth seat="+slot);
            }
        }
    }
}
