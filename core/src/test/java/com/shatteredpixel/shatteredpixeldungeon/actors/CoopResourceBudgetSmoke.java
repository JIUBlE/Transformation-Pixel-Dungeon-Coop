package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.*;
import com.shatteredpixel.shatteredpixeldungeon.items.food.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.watabou.utils.Random;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopFirstShopSmoke.check;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopFirstShopSmoke.descend;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Exact schedule plus a real generated source, actual ingestion and restart.
 * The travel and item collection are fixtures; no claim of balanced clear rates. */
public final class CoopResourceBudgetSmoke {
    static void schedule(){
        for(long seed=1;seed<=1000;seed++)for(int ch:new int[]{0,Challenges.NO_SCROLLS}){
            int base=0,extra=0;
            for(int d=1;d<=25;d++){
                boolean emitted=GenerationPlan.supplies(seed,d,0,ch).emits(GenerationPlan.Supply.UPGRADE);
                base+=emitted?1:0;
                int supplement=CoopResourceBudget.extraUpgrade(seed,d,ch);
                check(supplement>=0&&supplement<=1&&(emitted||supplement==0),"no reward on suppressed or boss floor");
                extra+=supplement;
                check(base+extra==base*3/2,"cumulative 1.5x budget");
            }
            check(base+extra==(ch==0?22:12),"whole run upgrade cap");
            check(Integer.bitCount(CoopResourceBudget.strengthSources(seed,ch))==10,"ten real strength source opportunities");
        }
        System.out.println("PASS 1000 seeds: exact native upgrade budget 22/12 and ten unique strength sources; no suppressed-floor additions");
    }
    static void foodSchedule(){
        int profiles=0;
        for(long seed=1;seed<=40;seed++)for(int ch:new int[]{0,Challenges.NO_FOOD,Challenges.NO_FOOD|Challenges.HARSH_ENVIRONMENT}){
            ContentPlan.Profile p=new ContentPlan.Profile(seed,ch,HeroClass.WARRIOR,false);
            java.util.Map<String,Integer> supplement=CoopResourceBudget.foodSupplement(p,25);
            int base=0,shops=0,extra=0;
            java.util.Set<String> ids=new java.util.HashSet<>();
            for(int depth=1;depth<=25;depth++){
                ContentPlan.Floor floor=p.floor(depth);
                if((ch&Challenges.NO_FOOD)==0&&floor.sources.stream().anyMatch(x->x.kind==ContentPlan.Kind.SHOP))shops++;
                String prefix=floor.context.generationVersion+"/"+seed+"/0/"+depth+"/food/";
                for(ContentPlan.Source source:floor.sources)for(GenerationPlan.Drop drop:source.inventory)
                    if((prefix+"0").equals(drop.sourceId)||(prefix+"1").equals(drop.sourceId)){
                        check(ids.add(drop.sourceId)&&drop.quantity==1,"unique native food unit");
                        int unit=CoopResourceBudget.foodUnits(drop.type);base+=unit;
                        if(supplement.containsKey(drop.sourceId)){
                            check(supplement.get(drop.sourceId)==unit,"same-type nominal supplementary food");
                            extra+=unit;
                        }
                    }
                check(extra+shops<=base*3/4+1,"cumulative nominal food budget incl optional shop units");
            }
            check(base>=20&&ids.containsAll(supplement.keySet()),"food only on real native sources");
            check(extra+shops<=base*3/4&&extra+shops>=base*3/4-3,"whole-run food budget within one large ration of target");
            profiles++;
        }
        System.out.println("PASS "+profiles+" native food profiles, optional shop rations included, challenge and food source cap");
    }
    static void foodActions(CoopGeneratedRun r){
        Hero a=r.party.heroes()[0],b=r.party.heroes()[1];
        CoopTransitionSmoke.clearThreats(r);
        Item portion=new SmallRation().quantity(2);
        check(portion.collect(a.belongings.backpack),"food selection fixture");
        portion=a.belongings.getItem(SmallRation.class);
        int id=CoopItemTransferSmoke.handle(r,a,portion);
        boolean allowed=false;
        for(CoopWorldJournal.InventoryItem v:r.driver.journal().snapshot(0).inventory)if(v.handle==id)allowed=v.eatAllowed;
        check(allowed,"food action published to owner");
        CoopEquipmentSmoke.act(r,b,Kind.EAT_RATION,id,0,false);
        check(portion.quantity()==2,"foreign handle cannot eat partner food");
        CoopConsumableSmoke.waitDue(r,a);
        Hunger ha=Buff.affect(a,Hunger.class),hb=Buff.affect(b,Hunger.class);ha.level=400;hb.level=400;
        CoopEquipmentSmoke.act(r,a,Kind.EAT_RATION,id,0,true);
        check(portion.quantity()==1&&ha.level<350&&hb.level==400,"actual single personal food unit and hunger isolation");
        check(r.driver.recovery(0)!=null&&r.driver.recovery(1)==null,"only eater has recovery");
        settle(r);
        CoopEquipmentSmoke.act(r,a,Kind.EAT_RATION,id,0,false);
        check(portion.quantity()==1,"stale food handle cannot consume another portion");
        Item pasty=new Pasty();check(pasty.collect(b.belongings.backpack),"pasty fixture");
        CoopConsumableSmoke.waitDue(r,b);hb.level=400;float before=ha.level;
        CoopEquipmentSmoke.act(r,b,Kind.EAT_RATION,CoopItemTransferSmoke.handle(r,b,b.belongings.getItem(Pasty.class)),0,true);
        check(b.belongings.getItem(Pasty.class)==null&&hb.level<350&&ha.level==before,"native seasonal food on secondary seat");
        settle(r);
        System.out.println("PASS selected actual SmallRation and Pasty, own hunger and personal recovery, foreign/stale handles rejected");
    }
    static int healingOnGround(Level floor){
        int n=0;
        for(Heap heap:floor.heaps.valueList())for(Item item:heap.items)if(item.getClass()==PotionOfHealing.class)n+=item.quantity();
        return n;
    }
    static void healingActions(CoopGeneratedRun r){
        CoopTransitionSmoke.clearThreats(r);
        Hero a=r.party.heroes()[0];
        Mob[] mobs={new Swarm(),new Necromancer(),new Bat(),new Warlock()};
        Dungeon.LimitedDrops[] drops={Dungeon.LimitedDrops.SWARM_HP,Dungeon.LimitedDrops.NECRO_HP,Dungeon.LimitedDrops.BAT_HP,Dungeon.LimitedDrops.WARLOCK_HP};
        int[] base={5,6,7,7},cap={6,7,8,8};
        Random.pushGenerator(Random.seeded(0x434f4f504845414cL));
        try{
            for(int i=0;i<mobs.length;i++){
                check(CoopResourceBudget.healingCap(base[i])==cap[i],"modest per-enemy source cap");
                check(CoopResourceBudget.healingFactor(base[i],0)==1f,"original initial chance preserved");
                drops[i].count=base[i];
                Mob mob=mobs[i];mob.pos=CoopTransitionSmoke.adjacent(r.floor,a.pos);
                int before=healingOnGround(r.floor);
                // Test fixture repeatedly supplies native loot rolls at the old
                // limit. The original drop and count code determines the reward.
                for(int n=0;n<5000&&drops[i].count<cap[i];n++)mob.rollToDropLoot();
                check(drops[i].count==cap[i],"native extra healing source consumed");
                check(healingOnGround(r.floor)>before,"actual native healing potion in the world");
                for(int n=0;n<200;n++)mob.rollToDropLoot();
                check(drops[i].count==cap[i],"source cap cannot be exceeded");
                int old=Dungeon.challenges;Dungeon.challenges|=Challenges.NO_HEALING;
                check(CoopResourceBudget.healingCap(base[i])==base[i],"forbidden healing not supplemented");
                Dungeon.challenges=old;
            }
        }finally{Random.popGenerator();}
        System.out.println("PASS real native Swarm/Necromancer/Bat/Warlock loot rolls: one finite supplemental healing opportunity each, cap and NO_HEALING");
    }
    static int[] sourceFloors(ContentPlan.Profile profile){
        int strength=-1,upgrade=-1;
        for(int d=1;d<=4;d++)for(ContentPlan.Source source:profile.floor(d).sources)
            if(source.kind==ContentPlan.Kind.SUPPLY)for(GenerationPlan.Drop drop:source.rewards){
                if(drop.type==PotionOfStrength.class&&CoopResourceBudget.sourceId(profile.floor(d).context.generationVersion,profile.seed,d,"strength").equals(drop.sourceId))strength=d;
                if(drop.type==ScrollOfUpgrade.class&&CoopResourceBudget.extraUpgrade(profile.seed,d,profile.challenges)>0
                        &&CoopResourceBudget.sourceId(profile.floor(d).context.generationVersion,profile.seed,d,"upgrade").equals(drop.sourceId))upgrade=d;
            }
        return new int[]{strength,upgrade};
    }
    static long seed(){
        for(long seed=1;seed<=100;seed++){
            int[] d=sourceFloors(new ContentPlan.Profile(seed,0,HeroClass.WARRIOR,false));
            if(d[0]>0&&d[1]>0)return seed;
        }
        throw new AssertionError("no ordinary source fixture seed");
    }
    static int units(Level floor,String id){
        int count=0;
        for(Heap heap:floor.heaps.valueList())for(Item item:heap.items)
            for(Item.GenerationSource unit:item.generationSources())if(id.equals(unit.id))count+=unit.quantity;
        return count;
    }
    static Item takeStrength(CoopGeneratedRun r,int depth,Hero owner){
        String source=CoopResourceBudget.sourceId(Dungeon.generationVersion,Dungeon.seed,depth,"strength");
        for(Heap heap:r.floor.heaps.valueList())for(Item item:new java.util.ArrayList<>(heap.items))
            if(item.getClass()==PotionOfStrength.class&&item.quantity()==1
                    &&item.generationSources().stream().anyMatch(x->source.equals(x.id))){
                check(heap.items.remove(item),"move actual unique generated bottle into test inventory");
                if(heap.items.isEmpty())heap.destroy();
                check(item.collect(owner.belongings.backpack),"actual source collected");
                return owner.belongings.getItem(PotionOfStrength.class);
            }
        throw new AssertionError("missing actual ordinary strength source");
    }
    static void drink(CoopGeneratedRun r,Hero h,Item item){
        CoopConsumableSmoke.waitDue(r,h);
        CoopEquipmentSmoke.act(r,h,Kind.DRINK_POTION,CoopItemTransferSmoke.handle(r,h,item),0,true);
    }
    static void settle(CoopGeneratedRun r){
        for(int i=0;r.driver.recovery(0)!=null||r.driver.recovery(1)!=null;i++){
            check(i<300,"native personal consumption recovery");CoopTenguSmoke.next(r);
        }
    }
    static void ascend(CoopGeneratedRun r){
        settle(r);
        LevelTransition up=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_ENTRANCE);
        CoopTransitionSmoke.place(r,up);CoopTransitionSmoke.untilHero(r);CoopTransitionSmoke.vote(r,up);
        check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED,"native revisit");
    }
    static void actual(CoopGeneratedRun r){
        int[] d=sourceFloors(Dungeon.contentProfile);
        check(r.party.resourceBudgetVersion()==CoopResourceBudget.VERSION,"new room economy");
        Hero a=r.party.heroes()[0],b=r.party.heroes()[1];Level upgradeFloor=null;
        String upgrade=CoopResourceBudget.sourceId(Dungeon.generationVersion,Dungeon.seed,d[1],"upgrade");
        int actualFoodExtras=0;
        for(int depth=1;depth<=Math.max(d[0],d[1]);depth++){
            check(Dungeon.depth==depth,"actual generated floor");
            CoopTransitionSmoke.clearThreats(r);
            java.util.Map<String,Integer> food=CoopResourceBudget.foodSupplement(Dungeon.contentProfile,depth);
            String foodPrefix=Dungeon.generationVersion+"/"+Dungeon.seed+"/0/"+depth+"/food/";
            for(int slot=0;slot<2;slot++){
                String foodId=foodPrefix+slot;
                if(units(r.floor,foodId)>0){
                    check(units(r.floor,foodId)==1&&units(r.floor,foodId+"/coop-extra/0")==(food.containsKey(foodId)?1:0),"actual physical food ledger in carrier");
                    actualFoodExtras+=units(r.floor,foodId+"/coop-extra/0");
                }
            }
            if(depth==d[0]){
                int sa=a.STR,sb=b.STR,ha=a.HP,hb=b.HP;
                Item potion=takeStrength(r,depth,a);
                drink(r,a,potion);
                check(a.STR==sa+1&&b.STR==sb+1&&a.HP==ha&&b.HP==hb,"one real source grants both independent base strength");
                check(r.party.sharedStrengthSources()==(1<<depth),"one durable source receipt");
                check(a.belongings.getItem(PotionOfStrength.class)==null&&b.belongings.getItem(PotionOfStrength.class)==null,"no physical duplicate");
                System.out.println("PASS actual generated strength ingestion: both seats +1, one physical bottle");
                settle(r);
            }
            if(depth==d[1]){
                upgradeFloor=r.floor;
                check(units(r.floor,upgrade)==1&&units(r.floor,upgrade+"/coop-extra/0")==1,"one real extra upgrade in original carrier");
            }
            if(depth<Math.max(d[0],d[1]))descend(r);
        }
        while(Dungeon.depth>d[1]){CoopTransitionSmoke.clearThreats(r);ascend(r);}
        check(upgradeFloor!=null&&r.floor==upgradeFloor,"original upgrade floor object");
        CoopTransitionSmoke.clearThreats(r);ascend(r);CoopTransitionSmoke.clearThreats(r);descend(r);
        check(r.floor==upgradeFloor&&units(r.floor,upgrade)==1&&units(r.floor,upgrade+"/coop-extra/0")==1,"revisit not regenerated");
        check(actualFoodExtras>0,"observed actual supplemental food heap");
        System.out.println("PASS actual extra upgrade source and floor revisit: exact original + one supplemental unit; actual food sources checked");
    }
    static void verifyRestore(CoopGeneratedRun r){
        int mask=r.party.sharedStrengthSources();
        check(r.party.resourceBudgetVersion()==CoopResourceBudget.VERSION&&Integer.bitCount(mask)==1,"restored economy policy and receipt");
        int d=Integer.numberOfTrailingZeros(mask);
        String source=CoopResourceBudget.sourceId(Dungeon.generationVersion,Dungeon.seed,d,"strength");
        Hero a=r.party.heroes()[0],b=r.party.heroes()[1];
        // Deliberately inject the already consumed provenance in the fixture
        // to prove its companion bonus cannot be awarded twice after restart.
        Item duplicate=null;
        for(ContentPlan.Source s:Dungeon.contentProfile.floor(d).sources)
            for(GenerationPlan.Drop drop:s.inventory)if(source.equals(drop.sourceId))duplicate=drop.create();
        check(duplicate!=null&&duplicate.collect(b.belongings.backpack),"replay fixture");
        CoopTransitionSmoke.clearThreats(r);
        int sa=a.STR,sb=b.STR;
        drink(r,b,b.belongings.getItem(PotionOfStrength.class));
        check(a.STR==sa&&b.STR==sb+1&&r.party.sharedStrengthSources()==mask,"receipt blocks duplicate companion bonus");
        System.out.println("PASS economy restart preserves supplemental policy and prevents duplicate shared-strength credit");
    }
    public static void main(String[] args)throws Exception{
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-budget-"),"0.3.2fix1",1006);
        if("read".equals(args[0])){try(CoopGeneratedRun r=CoopYogBossSmoke.restore(Paths.get(args[1]))){verifyRestore(r);}return;}
        schedule();foodSchedule();
        try(CoopGeneratedRun food=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){foodActions(food);healingActions(food);}
        check(CoopResourceBudget.healingCap(5)==5&&CoopResourceBudget.healingCap(7)==7,"no party preserves native cap");
        try(CoopGeneratedRun r=CoopGeneratedRun.start(seed(),HeroClass.WARRIOR,HeroClass.MAGE)){
            actual(r);try(CoopRoomStore room=new CoopRoomStore(Paths.get(args[1]))){room.write(r.checkpoint());}
        }
    }
}
