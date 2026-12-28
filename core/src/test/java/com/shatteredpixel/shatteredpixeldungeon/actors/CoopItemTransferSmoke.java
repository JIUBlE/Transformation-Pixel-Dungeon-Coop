package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.ContentPlan;
import com.shatteredpixel.shatteredpixeldungeon.items.GenerationPlan;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;

/** Real native generated floor; test fixtures position heroes and introduce
 * known test stacks. Every transfer is an actual scheduled native action. */
public final class CoopItemTransferSmoke {
    static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);}
    static int handle(CoopGeneratedRun r,Hero h,Item item){
        r.driver.journal().snapshot(r.party.slotOf(h));
        int id=r.party.itemAccess().inventoryHandle(item,h,r.party.slotOf(h));check(id>0,"published inventory handle");
        return id;
    }
    static int ground(CoopGeneratedRun r,int cell){
        r.party.refreshVision();
        for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(0).visibleHeaps)
            if(heap.cell==cell)return heap.itemHandle;
        return -1;
    }
    static void act(CoopGeneratedRun r,Hero h,Kind kind,int handle,int amount,boolean valid){
        CoopFirstShopSmoke.untilDue(r,h);
        long before=h.actionSpendCount();
        float dueTime=Actor.absoluteTime()+h.cooldown();
        check(r.party.inputs().submit(r.party.slotOf(h),++CoopTransitionSmoke.seq,r.party.inputs().epoch(),kind,handle,amount),"submit");
        CoopFloorDriver.Result result=r.driver.advanceOne();
        check(result==(valid?CoopFloorDriver.Result.ADVANCED:CoopFloorDriver.Result.INVALID_ACTION),"result "+kind+" "+result);
        if(!valid)check(h.actionSpendCount()==before&&Math.abs(Actor.absoluteTime()+h.cooldown()-dueTime)<.0001f,"invalid does not spend time");
        else check(h.actionSpendCount()>before,"actual native turn spent");
    }
    static boolean charges(Hero h,Wand wand){
        for(Wand.Charger c:h.buffs(Wand.Charger.class))if(c.wand()==wand)return true;
        return false;
    }
    static int count(Hero h,Class<? extends Item> type){
        int n=0;for(Item item:h.belongings.backpack)if(item.getClass()==type)n+=item.quantity();return n;
    }
    static Set<String> origins(Item item){
        Set<String> ids=new HashSet<>();
        for(Item.GenerationSource src:item.generationSources())for(int i=0;i<src.quantity;i++)check(ids.add(src.id+":"+(src.first+i)),"no duplicated generation unit");
        return ids;
    }
    static int freshCell(CoopGeneratedRun r,Hero near){
        // Choose a visible safe empty floor cell adjacent to avoid fixture overlap.
        for(int i=0;i<r.floor.length();i++)if(r.floor.insideMap(i)&&r.floor.passable[i]&&!r.floor.pit[i]
                &&r.floor.traps.get(i)==null&&r.floor.heaps.get(i)==null&&r.floor.getTransition(i)==null
                &&Actor.findChar(i)==null&&near.fieldOfView[i])return i;
        throw new AssertionError("no fixture cell");
    }
    public static void main(String[] args)throws Exception {
        int donorSlot=Integer.parseInt(args[0]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-coop-item-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            Hero donor=r.party.heroes()[donorSlot],receiver=r.party.heroes()[1-donorSlot];
            CoopTransitionSmoke.clearThreats(r);
            int cell=freshCell(r,donor);
            CoopFirstShopSmoke.moveFixture(r,donor,cell);
            // Collect fixture paper from the real seeded chapter's content descriptors.
            // This isolates transfer and source identity from acquisition/clearing mechanics.
            int n=0;
            for(int d=1;d<=4;d++)for(ContentPlan.Source source:Dungeon.contentProfile.floor(d).sources)
                for(GenerationPlan.Drop drop:source.guaranteed)if(drop.type==ScrollOfUpgrade.class){check(drop.create().collect(donor.belongings.backpack),"fixture scroll");n++;}
            check(n==3,"three native planned scrolls");
            ScrollOfUpgrade scroll=donor.belongings.getItem(ScrollOfUpgrade.class);
            check(scroll!=null&&scroll.quantity()==3,"donor 3 scrolls");
            Set<String> originals=origins(scroll);check(originals.size()==3,"three source IDs");
            donor.quickSlots().setSlot(0,scroll);
            int id=handle(r,donor,scroll);
            int before=count(receiver,ScrollOfUpgrade.class);
            // Other player cannot drop this player's item, even knowing the handle.
            act(r,receiver,Kind.DROP_ITEM,id,1,false);
            act(r,donor,Kind.DROP_ITEM,id,4,false);
            act(r,donor,Kind.DROP_ITEM,id,1,true);
            check(scroll.quantity()==2&&donor.quickSlots().getSlot(scroll)==0,"native split preserves donor quickslot");
            Heap heap=r.floor.heaps.get(cell);Item unit=heap.peek();
            check(unit.getClass()==ScrollOfUpgrade.class&&unit.quantity()==1,"one real ground scroll");
            int dropId=ground(r,cell);check(dropId>0&&dropId!=id,"physical item gets new location handle");
            check(handle(r,donor,scroll)!=id,"quantity changed: old handle invalidated");
            act(r,donor,Kind.DROP_ITEM,id,1,false);
            CoopFirstShopSmoke.moveFixture(r,donor,CoopTransitionSmoke.adjacent(r.floor,cell));
            CoopFirstShopSmoke.moveFixture(r,receiver,cell);
            act(r,receiver,Kind.PICKUP_ITEM,dropId,0,true);
            check(count(receiver,ScrollOfUpgrade.class)==before+1&&r.floor.heaps.get(cell)==null,"receiver has single exact scroll");
            check(!donor.belongings.backpack.contains(unit)&&receiver.belongings.backpack.contains(unit),"same physical item ownership");
            Set<String> all=origins(scroll);for(String origin:origins(unit))check(all.add(origin),"source ranges don't overlap");
            check(all.equals(originals),"total generation source ranges conserved");
            act(r,receiver,Kind.PICKUP_ITEM,dropId,0,false);
            int receivedId=handle(r,receiver,unit);
            act(r,receiver,Kind.DROP_ITEM,receivedId,1,true);
            int secondGround=ground(r,cell);check(secondGround!=dropId,"redropped same item has fresh handle");
            act(r,receiver,Kind.PICKUP_ITEM,dropId,0,false);

            // Native stack merge: receiver starts with 2 and accepts a physical stack of 3 without cloning.
            CoopFirstShopSmoke.moveFixture(r,receiver,CoopTransitionSmoke.adjacent(r.floor,cell));
            int nextCell=freshCell(r,donor);
            CoopFirstShopSmoke.moveFixture(r,donor,nextCell);
            check(new PotionOfHealing().quantity(3).collect(donor.belongings.backpack),"donor healing fixture");
            check(new PotionOfHealing().quantity(2).collect(receiver.belongings.backpack),"receiver healing fixture");
            PotionOfHealing pot=donor.belongings.getItem(PotionOfHealing.class);
            int total=count(donor,PotionOfHealing.class)+count(receiver,PotionOfHealing.class);
            act(r,donor,Kind.DROP_ITEM,handle(r,donor,pot),3,true);
            int potHandle=ground(r,nextCell);check(potHandle>0,"potion handle");
            CoopFirstShopSmoke.moveFixture(r,donor,CoopTransitionSmoke.adjacent(r.floor,nextCell));
            CoopFirstShopSmoke.moveFixture(r,receiver,nextCell);
            act(r,receiver,Kind.PICKUP_ITEM,potHandle,0,true);
            check(count(donor,PotionOfHealing.class)+count(receiver,PotionOfHealing.class)==total,"potions conserved across native merge");

            // Normal non-equipped upgraded weapon keeps actual object and level.
            int weaponCell=freshCell(r,donor);
            CoopFirstShopSmoke.moveFixture(r,donor,weaponCell);
            Shortsword sword=new Shortsword();sword.level(2);
            check(sword.collect(donor.belongings.backpack),"fixture weapon");
            act(r,donor,Kind.DROP_ITEM,handle(r,donor,donor.belongings.weapon()),1,false);
            act(r,donor,Kind.DROP_ITEM,handle(r,donor,sword),1,true);
            int weaponHandle=ground(r,weaponCell);
            CoopFirstShopSmoke.moveFixture(r,donor,CoopTransitionSmoke.adjacent(r.floor,weaponCell));
            CoopFirstShopSmoke.moveFixture(r,receiver,weaponCell);
            act(r,receiver,Kind.PICKUP_ITEM,weaponHandle,0,true);
            check(receiver.belongings.backpack.contains(sword)&&sword.trueLevel()==2&&!donor.belongings.backpack.contains(sword),"same upgraded weapon");

            // Charge actor migrates with a dropped wand instead of continuing on the original hero.
            int wandCell=freshCell(r,donor);
            CoopFirstShopSmoke.moveFixture(r,donor,wandCell);
            Wand wand=new WandOfMagicMissile();
            wand.curCharges=1;
            check(wand.collect(donor.belongings.backpack)&&charges(donor,wand),"initial charger owner");
            act(r,donor,Kind.DROP_ITEM,handle(r,donor,wand),1,true);
            check(!charges(donor,wand)&&!charges(receiver,wand),"ground wand not charging");
            int wandHandle=ground(r,wandCell);
            CoopFirstShopSmoke.moveFixture(r,donor,CoopTransitionSmoke.adjacent(r.floor,wandCell));
            CoopFirstShopSmoke.moveFixture(r,receiver,wandCell);
            act(r,receiver,Kind.PICKUP_ITEM,wandHandle,0,true);
            check(charges(receiver,wand)&&!charges(donor,wand)&&receiver.belongings.backpack.contains(wand),"charger follows actual item");
            // Closed/sale stock is not an ordinary pickup and never exposes the item handle.
            int sale=freshCell(r,receiver);
            Heap stock=r.floor.drop(new Shortsword(),sale);stock.type=Heap.Type.FOR_SALE;
            CoopFirstShopSmoke.moveFixture(r,receiver,sale);
            check(ground(r,sale)==-1,"sale stock hidden from pickup handle");
            act(r,receiver,Kind.PICKUP_ITEM,weaponHandle,0,false);

            // Fill all eligible storage with legitimate nonstackable items.
            int fill=0;
            while(new Shortsword().collect(receiver.belongings.backpack)){if(++fill>150)throw new AssertionError("inventory capacity");}
            int full=freshCell(r,receiver);
            CoopFirstShopSmoke.moveFixture(r,receiver,full);
            Heap fullHeap=r.floor.drop(new Shortsword(),full);
            int fullHandle=ground(r,full);check(fullHandle>0,"actual ground handle");
            act(r,receiver,Kind.PICKUP_ITEM,fullHandle,0,false);
            check(r.floor.heaps.get(full)==fullHeap&&fullHeap.size()==1,"full inventory retains item");
            System.out.printf("PASS donor=%d physical scroll split and source conservation, potion merge, +2 weapon, wand charging owner, stale/foreign/oversize/equipped/sale/full rejection%n",donorSlot);
        }
    }
}
