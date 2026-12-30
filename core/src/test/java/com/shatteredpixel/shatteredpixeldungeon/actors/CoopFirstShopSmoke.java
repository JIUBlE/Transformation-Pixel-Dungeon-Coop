package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WarriorBoss;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.WornKey;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.SoulEmberSeal;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.LinkedHashMap;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ShopRoom;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHaste;
import com.watabou.utils.PathFinder;

/** Real generated 1..6 floors, real Boss damage/death and original merchant.
 * Test fixtures position heroes and clear ordinary enemies, and inject controlled boss
 * damage; this is not a full combat/pathfinding playthrough. */
public final class CoopFirstShopSmoke {
    static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);}
    static void untilDue(CoopGeneratedRun r,Hero h) {
        for(int i=0;i<1000;i++){
            if(r.driver.due()==h)return;
            if(r.driver.due() instanceof Hero)CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)r.driver.due()),Kind.WAIT,-1);
            CoopTransitionSmoke.advance(r);
        }
        throw new AssertionError("due");
    }
    static void act(CoopGeneratedRun r,Hero h,Kind kind,int target){
        untilDue(r,h);
        CoopTransitionSmoke.submit(r,r.party.slotOf(h),kind,target);
        CoopTransitionSmoke.advance(r);
    }
    static void moveFixture(CoopGeneratedRun r,Hero h,int cell){
        check(r.floor.insideMap(cell)&&r.floor.passable[cell]&&!r.floor.pit[cell],"position fixture safe");
        Char occupying=Actor.findChar(cell);
        if(occupying instanceof Hero && occupying!=h){
            ((Hero)occupying).pos=CoopTransitionSmoke.adjacent(r.floor,cell);
        }else check(occupying==null||occupying==h,"not occupied by mob");
        h.pos=cell;
        r.party.refreshVision();
    }
    static void collectGold(CoopGeneratedRun run,Hero h){
        for(Heap heap:new ArrayList<>(run.floor.heaps.valueList())){
            if(heap.type!=Heap.Type.HEAP || !run.floor.passable[heap.pos] || run.floor.pit[heap.pos] || run.floor.traps.get(heap.pos)!=null)continue;
            int amount=0;
            for(Item item:heap.items)if(item.getClass()==Gold.class)amount+=item.quantity();
            if(amount<=0)continue;
            moveFixture(run,h,heap.pos);
            int before=Dungeon.gold;
            act(run,h,Kind.PICKUP_GOLD,-1);
            check(Dungeon.gold==before+amount,"native gold moved to team wallet");
            if(Dungeon.gold>=500)return;
        }
    }
    static void damageBoss(CoopGeneratedRun run,Mob boss,Hero source,int damage){
        Actor.addDelayed(new Actor(){
            {actPriority=VFX_PRIO;}
            @Override protected boolean act(){
                boss.damage(damage,source,DamageTag.PHYSICAL);
                Actor.remove(this);return true;
            }
        },0);
        CoopTransitionSmoke.advance(run);
    }
    static int findDrop(CoopGeneratedRun run,Class<? extends Item> type){
        for(Heap heap:run.floor.heaps.valueList())
            if(heap.type==Heap.Type.HEAP)for(Item item:heap.items)if(type.isInstance(item))return heap.pos;
        throw new AssertionError("missing native drop "+type.getSimpleName());
    }
    static void descend(CoopGeneratedRun r){
        LevelTransition exit=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_EXIT);
        CoopTransitionSmoke.place(r,exit);
        CoopTransitionSmoke.untilHero(r);
        CoopTransitionSmoke.vote(r,exit);
        check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED,"native stair from "+(Dungeon.depth-1));
    }
    static List<CoopShopBook.OfferView> offers(CoopGeneratedRun r,int slot,CoopShopBook.Category category){
        List<CoopShopBook.OfferView> out=new ArrayList<>();
        for(CoopShopBook.OfferView o:r.driver.journal().snapshot(slot).shopOffers)if(o.category==category)out.add(o);
        return out;
    }
    static Set<Integer> ids(List<CoopShopBook.OfferView> offers){
        Set<Integer> ids=new HashSet<>();for(CoopShopBook.OfferView o:offers)check(ids.add(o.id),"duplicate id");return ids;
    }
    static void rejected(CoopGeneratedRun r,Hero h,int id){rejected(r,h,Kind.BUY_OFFER,id);}
    static void rejected(CoopGeneratedRun r,Hero h,Kind kind,int id){
        untilDue(r,h);int gold=Dungeon.gold;long spent=h.actionSpendCount(),stat=Statistics.goldCollected;
        CoopTransitionSmoke.submit(r,r.party.slotOf(h),kind,id);
        check(r.driver.advanceOne()==CoopFloorDriver.Result.INVALID_ACTION,"invalid trade rejected");
        check(Dungeon.gold==gold&&h.actionSpendCount()==spent&&Statistics.goldCollected==stat,"invalid trade no wallet charge, action or statistic");
    }

    static CoopShopBook.SaleView sale(CoopGeneratedRun r,int slot,Item item,int amount){
        for(CoopShopBook.SaleView q:r.driver.journal().snapshot(slot).shopSales)
            if(q.image==item.image&&q.displayName.equals(item.title())&&q.stackQuantity==item.quantity()&&q.quantity==amount)return q;
        throw new AssertionError("missing native sale quote "+item.title());
    }
    static CoopShopBook.OfferView buyback(CoopGeneratedRun r,int slot,Item item){
        for(CoopShopBook.OfferView o:offers(r,slot,CoopShopBook.Category.SHARED_BUYBACK))
            if(o.image==item.image&&o.displayName.equals(item.title())&&o.quantity==item.quantity())return o;
        throw new AssertionError("missing native buyback "+item.title());
    }
    static Set<Integer> exerciseSales(CoopGeneratedRun r,Shopkeeper shop){
        Hero[] h=r.party.heroes();
        // Explicit inventory fixtures use native items; the real sales/rebuy
        // happen only through the native scheduler/merchant inputs.
        Shortsword sword=new Shortsword(); sword.level(2);sword.identify();
        check(sword.collect(h[0].belongings.backpack),"fixture weapon collected");
        CoopShopBook.SaleView q=sale(r,0,sword,1);
        check(q.price==sword.value()&&q.canSellHere,"native price, owner-private quote");
        for(CoopShopBook.SaleView other:r.driver.journal().snapshot(1).shopSales)check(other.id!=q.id,"foreign sale quote not disclosed");
        rejected(r,h[1],Kind.SELL_OFFER,q.id);
        rejected(r,h[0],q.id); // separate buy and sell quote kinds
        // A stale price must never receive a previous quote's revenue.
        sword.level(3);rejected(r,h[0],Kind.SELL_OFFER,q.id);
        sword.level(2);q=sale(r,0,sword,1);
        int wallet=Dungeon.gold;Dungeon.gold=Integer.MAX_VALUE;
        rejected(r,h[0],Kind.SELL_OFFER,q.id);Dungeon.gold=wallet;
        int remote=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_ENTRANCE).cell();
        if(!r.floor.adjacent(remote,shop.pos)){
            moveFixture(r,h[0],remote);rejected(r,h[0],Kind.SELL_OFFER,q.id);
            moveFixture(r,h[0],CoopTransitionSmoke.adjacent(r.floor,shop.pos));
        }
        q=sale(r,0,sword,1);
        h[0].quickSlots().setSlot(0,sword);
        // Fixture establishes talents that a sale-as-pickup exploit would trigger.
        LinkedHashMap<Talent,Integer> fixture=new LinkedHashMap<>();
        fixture.put(Talent.COLLECTION_GOLD,1);fixture.put(Talent.GOLD_FORMATION,1);
        fixture.put(Talent.AUTO_PICK,2);h[0].talents.add(fixture);
        untilDue(r,h[0]);
        check(h[0].pointsInTalent(Talent.COLLECTION_GOLD)>0&&h[0].pointsInTalent(Talent.GOLD_FORMATION)>0
                &&h[0].pointsInTalent(Talent.AUTO_PICK)==2,"fixture talents active");
        int gold=Dungeon.gold, shield=h[0].shielding();long stat=Statistics.goldCollected, action=h[0].actionSpendCount();
        act(r,h[0],Kind.SELL_OFFER,q.id);
        check(Dungeon.gold==gold+q.price&&Statistics.goldCollected==stat+q.price
                &&h[0].shielding()==shield,"sale credits native value but no pickup talent");
        check(Math.abs(h[0].cooldown())<.0001f&&h[0].actionSpendCount()==action+1,"AUTO_PICK zero-time sale commits once");
        h[0].talents.remove(fixture);
        check(!h[0].belongings.backpack.contains(sword)&&h[0].quickSlots().getSlot(sword)<0
                &&shop.buybackItems.contains(sword),"native weapon transferred to merchant, quickslot cleared");
        rejected(r,h[0],Kind.SELL_OFFER,q.id);
        CoopShopBook.OfferView repurchase=buyback(r,1,sword);
        check(repurchase.price==q.price&&buyback(r,0,sword).id==repurchase.id,"one shared fixed-price receipt");
        // Full bag must not spend shared gold nor delete a buyback item.
        List<Shortsword> fill=new ArrayList<>();
        for(int i=0;i<150;i++){
            Shortsword extra=new Shortsword();if(!extra.collect(h[1].belongings.backpack))break;fill.add(extra);
        }
        check(fill.size()<150,"full bag fixture");
        rejected(r,h[1],repurchase.id);
        check(shop.buybackItems.contains(sword),"failed buyback retains physical weapon");
        for(Shortsword extra:fill)extra.detachAll(h[1].belongings.backpack);
        act(r,h[1],Kind.BUY_OFFER,repurchase.id);
        check(h[1].belongings.backpack.contains(sword)&&sword.level()==2&&Dungeon.gold==gold&&Statistics.goldCollected==stat
                &&!shop.buybackItems.contains(sword),"other player rebuys same weapon and reverses net gold");
        rejected(r,h[0],repurchase.id);
        // A second resale and repurchase also have net zero funds/statistics.
        CoopShopBook.SaleView q2=sale(r,1,sword,1);act(r,h[1],Kind.SELL_OFFER,q2.id);
        CoopShopBook.OfferView second=buyback(r,0,sword);act(r,h[0],Kind.BUY_OFFER,second.id);
        check(Dungeon.gold==gold&&Statistics.goldCollected==stat&&h[0].belongings.backpack.contains(sword),"resale/rebuy cycle no money/stat inflation");

        check(new SmallRation().quantity(3).collect(h[0].belongings.backpack),"stack fixture");
        SmallRation ration=h[0].belongings.getItem(SmallRation.class);
        int count=ration.quantity(),price=ration.value();check(count>=3,"stack fixture merged");
        CoopShopBook.SaleView one=sale(r,0,ration,1),all=sale(r,0,ration,count);
        check(one.price==price/count&&all.price==price,"native single/all stack prices");
        gold=Dungeon.gold;act(r,h[0],Kind.SELL_OFFER,one.id);
        check(ration.quantity()==count-1&&Dungeon.gold==gold+one.price,"one-unit native split");
        rejected(r,h[0],Kind.SELL_OFFER,all.id);
        Item soldUnit=shop.buybackItems.get(shop.buybackItems.size()-1);
        check(soldUnit!=ration&&soldUnit.quantity()==1,"merchant holds only one physical unit");
        CoopShopBook.SaleView remainder=sale(r,0,ration,count-1);act(r,h[0],Kind.SELL_OFFER,remainder.id);
        check(!h[0].belongings.backpack.contains(ration)&&Dungeon.gold==gold+price,"sell whole remainder exact revenue");

        // Bags and equipped equipment never produce sell quotes.
        for(int slot=0;slot<2;slot++){
            List<CoopShopBook.SaleView> privateQuotes=r.driver.journal().snapshot(slot).shopSales;
            for(Item item:h[slot].belongings)if(item instanceof Bag||item.isEquipped(h[slot]))
                for(CoopShopBook.SaleView sq:privateQuotes)
                    check(!sq.displayName.equals(item.title())||sq.image!=item.image,"no bag/equipped item sell quote");
        }
        int evicted=buyback(r,0,soldUnit).id;
        for(int i=0;i<Shopkeeper.MAX_BUYBACK_HISTORY;i++){
            Shortsword extra=new Shortsword();extra.level(5+i);extra.identify();
            check(extra.collect(h[0].belongings.backpack),"merchant history fixture");
            act(r,h[0],Kind.SELL_OFFER,sale(r,0,extra,1).id);
        }
        check(shop.buybackItems.size()==Shopkeeper.MAX_BUYBACK_HISTORY&&!shop.buybackItems.contains(soldUnit),"native recent buyback history capped");
        rejected(r,h[1],evicted);
        Set<Integer> result=ids(offers(r,0,CoopShopBook.Category.SHARED_BUYBACK));
        check(result.size()==Shopkeeper.MAX_BUYBACK_HISTORY&&result.equals(ids(offers(r,1,CoopShopBook.Category.SHARED_BUYBACK))),"shared recent buybacks sync");
        System.out.println("PASS private sales, exact native prices, stack split, anti-replay, zero-time, no gold talent, cross-player buyback, no cycle inflation, full-pack rejection, history cap");
        return result;
    }
    static void shopCommerce(CoopGeneratedRun r,Shopkeeper shop){
        Hero[] h=r.party.heroes();
        for(int slot=0;slot<2;slot++) {
            check(h[slot].belongings.getItem(VelvetPouch.class)!=null,"each hero already has initial pouch");
            if(!r.floor.adjacent(h[slot].pos,shop.pos))moveFixture(r,h[slot],CoopTransitionSmoke.adjacent(r.floor,shop.pos));
        }
        List<CoopShopBook.OfferView> bags0=offers(r,0,CoopShopBook.Category.PERSONAL_BAG);
        List<CoopShopBook.OfferView> bags1=offers(r,1,CoopShopBook.Category.PERSONAL_BAG);
        check(bags0.size()==1&&bags1.size()==1,"one personal bag each at first real merchant");
        check(bags0.get(0).id!=bags1.get(0).id,"separate personal IDs");
        Set<Integer> shared0=ids(offers(r,0,CoopShopBook.Category.SHARED_ORIGINAL));
        Set<Integer> extras0=ids(offers(r,0,CoopShopBook.Category.SHARED_ESSENTIAL));
        check(!shared0.isEmpty()&&shared0.equals(ids(offers(r,1,CoopShopBook.Category.SHARED_ORIGINAL))),"same existing stock both players");
        check(extras0.size()==4&&extras0.equals(ids(offers(r,1,CoopShopBook.Category.SHARED_ESSENTIAL))),"four shared essentials once not per player");
        check(offers(r,0,CoopShopBook.Category.PERSONAL_TINCTURE).isEmpty()&&offers(r,1,CoopShopBook.Category.PERSONAL_TINCTURE).isEmpty(),"no class talent means no personal tincture stock");
        for(Heap heap:r.floor.heaps.valueList())if(heap.type==Heap.Type.FOR_SALE)
            check(!ShopRoom.isOrdinaryShopBag(heap.peek().getClass()),"no third physical bag offer");
        // Explicit test-only funding. No claim about actual playthrough income.
        int testTopUp=Math.max(0,3000-Dungeon.gold);
        if(testTopUp>0){r.floor.drop(new Gold(testTopUp),h[0].pos);act(r,h[0],Kind.PICKUP_GOLD,-1);}
        CoopShopBook.OfferView a=bags0.get(0),b=bags1.get(0);
        rejected(r,h[0],b.id);rejected(r,h[1],a.id);
        int remote=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_ENTRANCE).cell();
        if(!r.floor.adjacent(remote,shop.pos)){
            moveFixture(r,h[0],remote);rejected(r,h[0],a.id);
            moveFixture(r,h[0],CoopTransitionSmoke.adjacent(r.floor,shop.pos));
        }
        for(int slot=0;slot<2;slot++){
            CoopShopBook.OfferView o=slot==0?a:b;
            check(o.price==240||o.price==360,"depth six discount respects chosen bag value");
            int before=Dungeon.gold, bagCount=0;
            for(Item item:h[slot].belongings.backpack)if(item instanceof Bag)bagCount++;
            act(r,h[slot],Kind.BUY_OFFER,o.id);
            check(Dungeon.gold==before-o.price,"personal price debited");
            int afterCount=0; boolean owner=false;
            for(Item item:h[slot].belongings.backpack)if(item instanceof Bag){
                afterCount++;if(item.getClass().getSimpleName().equals(o.knownType))owner=((Bag)item).owner==h[slot];
            }
            check(afterCount==bagCount+1&&owner,"real bag belongs to buying hero");
            check(offers(r,slot,CoopShopBook.Category.PERSONAL_BAG).isEmpty(),"own bag offer sold");
            rejected(r,h[slot],o.id);
        }
        List<CoopShopBook.OfferView> extras=offers(r,0,CoopShopBook.Category.SHARED_ESSENTIAL);
        CoopShopBook.OfferView e=extras.get(0);
        int before=Dungeon.gold; act(r,h[0],Kind.BUY_OFFER,e.id);
        check(Dungeon.gold==before-e.price,"extra consumable actual purchase");
        rejected(r,h[1],e.id);
        extras0.remove(e.id);
        check(extras0.equals(ids(offers(r,0,CoopShopBook.Category.SHARED_ESSENTIAL)))
                &&extras0.equals(ids(offers(r,1,CoopShopBook.Category.SHARED_ESSENTIAL))),"public purchase reflected to both");
        // Real purchase with the native probabilistic THRID_HAND talent.
        // Fix the actual authority RNG draws rather than hope for a random branch.
        LinkedHashMap<Talent,Integer> thirdHand=new LinkedHashMap<>();thirdHand.put(Talent.THRID_HAND,1);
        h[1].talents.add(thirdHand);
        check(h[1].pointsInTalent(Talent.THRID_HAND)==1,"third-hand fixture talent");
        for(int roll:new int[]{0,9}){
            CoopShopBook.OfferView talentOffer=offers(r,1,CoopShopBook.Category.SHARED_ESSENTIAL).get(0);
            untilDue(r,h[1]);before=Dungeon.gold;
            com.watabou.utils.Random.pushGenerator(new java.util.Random(317L){
                @Override public int nextInt(int bound){return bound==10?roll:super.nextInt(bound);}
            });
            try{act(r,h[1],Kind.BUY_OFFER,talentOffer.id);}
            finally{com.watabou.utils.Random.popGenerator();}
            check(Dungeon.gold==before-(roll==0?0:talentOffer.price),"third-hand paid/free branch after successful pickup");
            extras0.remove(talentOffer.id);rejected(r,h[0],talentOffer.id);
        }
        h[1].talents.remove(thirdHand);
        // Buy a real physical native sale item; successful purchase removes exactly one heap.
        CoopShopBook.OfferView original=null;
        for(Heap heap:r.floor.heaps.valueList())if(heap.type==Heap.Type.FOR_SALE&&heap.peek() instanceof SmallRation){
            for(CoopShopBook.OfferView o:offers(r,1,CoopShopBook.Category.SHARED_ORIGINAL))
                if(o.image==heap.peek().image&&o.price==heap.salePrice()&&o.canBuyHere){original=o;break;}
            if(original!=null)break;
        }
        check(original!=null,"native stock supports purchase");
        before=Dungeon.gold; act(r,h[1],Kind.BUY_OFFER,original.id);
        check(Dungeon.gold==before-original.price,"native price charged");
        shared0.remove(original.id);rejected(r,h[0],original.id);
        check(shared0.equals(ids(offers(r,0,CoopShopBook.Category.SHARED_ORIGINAL))),"native shared stock sold once");
        // Full inventory must not consume an ordinary physical offer or money.
        CoopShopBook.OfferView blocked=null;
        for(Heap heap:r.floor.heaps.valueList())if(heap.type==Heap.Type.FOR_SALE&&heap.peek() instanceof MeleeWeapon){
            for(CoopShopBook.OfferView o:offers(r,0,CoopShopBook.Category.SHARED_ORIGINAL))
                if(o.image==heap.peek().image&&o.price==heap.salePrice()&&o.canBuyHere){blocked=o;break;}
            if(blocked!=null)break;
        }
        check(blocked!=null,"native weapon for capacity rejection");
        {
            List<Shortsword> fixtures=new ArrayList<>();
            for(int i=0;i<150;i++){
                Shortsword f=new Shortsword();
                if(!f.collect(h[0].belongings.backpack))break;
                fixtures.add(f);
            }
            check(fixtures.size()<150,"full inventory fixture");
            rejected(r,h[0],blocked.id);
            check(shared0.equals(ids(offers(r,0,CoopShopBook.Category.SHARED_ORIGINAL))),"full bag preserved public stock");
            for(Shortsword f:fixtures)f.detachAll(h[0].belongings.backpack);
        }
        Set<Integer> retainedBuyback=exerciseSales(r,shop);
        // Explicit poor-wallet fixture, then return the real wallet.
        int retainedGold=Dungeon.gold;Dungeon.gold=0;
        rejected(r,h[0],extras0.iterator().next());Dungeon.gold=retainedGold;
        // Leave the merchant floor and return through actual stairs; catalogue persists.
        Level shopFloor=r.floor;
        CoopTransitionSmoke.clearThreats(r);
        LevelTransition entrance=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_ENTRANCE);
        CoopTransitionSmoke.place(r,entrance);CoopTransitionSmoke.untilHero(r);CoopTransitionSmoke.vote(r,entrance);
        check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==5,"actual return to boss floor");
        CoopTransitionSmoke.clearThreats(r);descend(r);
        check(r.floor==shopFloor&&Dungeon.depth==6,"retained original shop floor");
        CoopTransitionSmoke.clearThreats(r);
        moveFixture(r,h[0],CoopTransitionSmoke.adjacent(r.floor,shop.pos));
        moveFixture(r,h[1],CoopTransitionSmoke.adjacent(r.floor,shop.pos));
        check(offers(r,0,CoopShopBook.Category.PERSONAL_BAG).isEmpty()
              &&offers(r,1,CoopShopBook.Category.PERSONAL_BAG).isEmpty(),"personal purchases persist on revisit");
        check(extras0.equals(ids(offers(r,1,CoopShopBook.Category.SHARED_ESSENTIAL)))
              &&shared0.equals(ids(offers(r,0,CoopShopBook.Category.SHARED_ORIGINAL))),"stock no refresh on revisit");
        check(Dungeon.gold==retainedGold,"wallet retained");
        check(retainedBuyback.equals(ids(offers(r,0,CoopShopBook.Category.SHARED_BUYBACK))),"buyback receipts persist on floor revisit");
        System.out.printf("PASS native shop: personal prices %d/%d, private and public purchase, no repeat/revisit refill, fixture funding %d%n",a.price,b.price,testTopUp);
    }
    private static List<CoopShopBook.OfferView> sandOffers(CoopGeneratedRun r,int slot){
        List<CoopShopBook.OfferView> out=new ArrayList<>();
        for(CoopShopBook.OfferView o:offers(r,slot,CoopShopBook.Category.SHARED_ORIGINAL))
            if("sandBag".equals(o.knownType))out.add(o);
        return out;
    }
    private static void sandCommerce(CoopGeneratedRun r,Shopkeeper shop,int slot,
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass glass){
        Hero[] h=r.party.heroes();
        moveFixture(r,h[0],CoopTransitionSmoke.adjacent(r.floor,shop.pos));
        moveFixture(r,h[1],CoopTransitionSmoke.adjacent(r.floor,shop.pos));
        List<CoopShopBook.OfferView> own=sandOffers(r,slot),mate=sandOffers(r,1-slot);
        check(own.size()==1&&mate.size()==1&&own.get(0).id==mate.get(0).id&&own.get(0).canBuyHere
                &&!mate.get(0).canBuyHere&&glass.sandBags==1&&glass.level()==0,
                "one physical native D6 sandbag for actual holder, not primary-only or doubled; quota="+glass.sandBags+" offers="+own.size());
        int id=own.get(0).id,price=own.get(0).price,gold=Dungeon.gold,old=CoopItemTransferSmoke.handle(r,h[slot],glass);
        rejected(r,h[1-slot],id);
        act(r,h[slot],Kind.BUY_OFFER,id);
        check(Dungeon.gold==gold-price&&glass.level()==1&&glass.coopChargeCap()==6&&glass.sandBags==1
                &&CoopItemTransferSmoke.handle(r,h[slot],glass)!=old&&sandOffers(r,0).isEmpty()&&sandOffers(r,1).isEmpty(),
                "native shop charge and consumed stock, actual owner's upgrade exactly once");
        rejected(r,h[slot],id);
        Level shopFloor=r.floor;
        CoopTransitionSmoke.clearThreats(r);
        LevelTransition entrance=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_ENTRANCE);
        CoopTransitionSmoke.place(r,entrance);CoopTransitionSmoke.untilHero(r);CoopTransitionSmoke.vote(r,entrance);
        check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==5,"return to boss floor");
        CoopTransitionSmoke.clearThreats(r);descend(r);
        check(r.floor==shopFloor&&Dungeon.depth==6,"retained physical merchant floor");
        CoopTransitionSmoke.clearThreats(r);
        moveFixture(r,h[0],CoopTransitionSmoke.adjacent(r.floor,shop.pos));
        moveFixture(r,h[1],CoopTransitionSmoke.adjacent(r.floor,shop.pos));
        check(sandOffers(r,0).isEmpty()&&sandOffers(r,1).isEmpty()&&glass.sandBags==1
                &&glass.level()==1&&Dungeon.gold==gold-price,"revisit cannot refill native upgrade quota or wallet");
        System.out.println("PASS actual generated D6 sandbag offer and purchase/revisit actor seat="+slot+" price="+price);
    }
    private static void recallProjection(CoopGeneratedRun r,Hero buyer,Shopkeeper shop,CoopParty.RecallEligibility expected){
        r.party.refreshVision();
        int slot=r.party.slotOf(buyer);
        CoopWorldJournal.Frame f=r.driver.journal().snapshot(slot);
        check(f.recallEligibility==expected&&f.recallMerchantId==(expected==CoopParty.RecallEligibility.READY?shop.id():-1),
                "exact authority recall reason "+expected+" found "+f.recallEligibility);
        com.badlogic.gdx.utils.JsonValue frame=new com.badlogic.gdx.utils.JsonReader().parse(
                com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(f,true,r.party.inputs().lastSequence(slot)));
        com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient.validateFrame(frame,slot);
        if(expected==CoopParty.RecallEligibility.READY){
            check(com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene.sameRecall(frame,f.stream,f.floorGeneration,f.inputEpoch,shop.id(),f.recallPrice),"current legal quote");
            frame.get("gold").set((long)f.recallPrice-1,null);
            try{
                com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient.validateFrame(frame,slot);
                throw new AssertionError("forged ready quote with insufficient wallet accepted");
            }catch(IllegalArgumentException valid){}
            frame.get("gold").set((long)f.gold,null);
            frame.get("recallMerchantId").set((long)shop.id()+999999,null);
            check(!com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene.sameRecall(frame,f.stream,f.floorGeneration,f.inputEpoch,shop.id(),f.recallPrice),"changed merchant invalidates confirmation");
            try{
                com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient.validateFrame(frame,slot);
                throw new AssertionError("undisclosed forged merchant accepted");
            }catch(IllegalArgumentException valid){}
        }
    }
    public static void main(String[] args)throws Exception {
        long seed=Long.parseLong(args[0]);int lostSlot=Integer.parseInt(args[1]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-coop-firstshop-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=CoopGeneratedRun.start(seed,HeroClass.WARRIOR,HeroClass.MAGE)){
            Hero[] heroes=r.party.heroes();Hero buyer=heroes[lostSlot==0?1:0];
            Item retained=lostSlot<0?null:heroes[lostSlot].belongings.weapon();
            int sandSlot=args.length>3&&args[2].equals("sandbag")?Integer.parseInt(args[3]):-1;
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass glass=null;
            if(sandSlot>=0){
                check(lostSlot<0,"two alive sandbag fixture");
                glass=new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass();glass.identify(false);
                check(glass.collect(heroes[sandSlot].belongings.backpack),"physical hourglass fixture before generation");
            }
            for(int d=1;d<5;d++){
                check(Dungeon.depth==d,"actual depth "+d);
                CoopTransitionSmoke.clearThreats(r);
                if(Dungeon.gold<500)collectGold(r,buyer);
                if(d==4&&lostSlot>=0){
                    CoopTransitionSmoke.kill(r,lostSlot);
                    for(int i=0;r.party.life(lostSlot)!=CoopParty.Life.LOST;i++){
                        check(i<500,"expiry");
                        if(r.driver.due() instanceof Hero)CoopTransitionSmoke.submit(r,1-lostSlot,Kind.WAIT,-1);
                        CoopTransitionSmoke.advance(r);
                    }
                    CoopTransitionSmoke.clearThreats(r);
                    r.party.inputs().setConnected(lostSlot,false);
                }
                descend(r);
            }
            int naturalGold=Dungeon.gold;
            // Ordinary fights, treasure containers, and selling are not being
            // exercised by this isolated route. Explicit fixture gold is still
            // a physical native heap, consumed by actual pickup.
            int gold=Math.max(500,naturalGold);
            check(Dungeon.depth==5,"actual native boss floor");
            Mob boss=null;
            for(Mob m:r.floor.mobs)if(m instanceof Goo||m instanceof WarriorBoss)boss=m;
            check(boss!=null&&boss.isAlive(),"generated native boss");
            String bossType=boss.getClass().getSimpleName(); int bossId=boss.id();
            moveFixture(r,buyer,CoopTransitionSmoke.adjacent(r.floor,boss.pos));
            int slain=Statistics.enemiesSlain;
            int[] lvl={heroes[0].lvl,heroes[1].lvl},xp={heroes[0].exp,heroes[1].exp};
            damageBoss(r,boss,buyer,1);
            check(boss.isAlive()&&r.floor.locked&&r.party.ledger().seals()==0,"nonterminal damage seals native arena; no seal");
            for(int slot=0;slot<2;slot++) check((heroes[slot].buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor.class)!=null)==(slot!=lostSlot),"lock allowance belongs to living heroes");
            damageBoss(r,boss,buyer,10000);
            check(!boss.isAlive()&&Actor.findById(bossId)==null&&!r.floor.locked,"native terminal death unseals floor");
            check(Statistics.enemiesSlain==slain+1,"single kill statistic even if primary lost");
            for(int slot=0;slot<2;slot++) {
                if(slot==lostSlot)check(heroes[slot].lvl==lvl[slot]&&heroes[slot].exp==xp[slot],"lost earns no XP");
                else check(heroes[slot].lvl>lvl[slot]||heroes[slot].exp>xp[slot],"living hero earns native XP");
            }
            int ashCell=findDrop(r,SoulEmberSeal.class), keyCell=findDrop(r,WornKey.class);
            boss.die(buyer); // duplicate callback cannot repeat original rewards or seal
            int seals=0;
            for(Heap heap:r.floor.heaps.valueList())for(Item i:heap.items)if(i instanceof SoulEmberSeal)seals+=i.quantity();
            check(seals==1&&Statistics.enemiesSlain==slain+1,"idempotent boss death");
            moveFixture(r,buyer,ashCell);act(r,buyer,Kind.PICKUP_ASH,-1);
            check(r.party.ledger().seals()==1,"actual seal picked up");
            moveFixture(r,buyer,keyCell);act(r,buyer,Kind.PICKUP_KEY,-1);
            check(Notes.keyCount(new WornKey(5))==1,"native floor-bound boss key claimed");
            LevelTransition exit=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_EXIT);
            int lock=-1;
            for(int cell=0;cell<r.floor.length();cell++)if(r.floor.map[cell]==Terrain.LOCKED_EXIT){lock=cell;break;}
            check(lock>=0,"native locked exit exists");
            moveFixture(r,buyer,CoopTransitionSmoke.adjacent(r.floor,lock));
            act(r,buyer,Kind.UNLOCK,lock);
            check(r.floor.map[lock]==Terrain.UNLOCKED_EXIT&&Notes.keyCount(new WornKey(5))==0,"native key debited on actual lock");
            check(r.driver.journal().snapshot(0).wornKeys==0,"shared key balance synchronized");
            untilDue(r,buyer);
            CoopTransitionSmoke.submit(r,r.party.slotOf(buyer),Kind.UNLOCK,lock);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.INVALID_ACTION,"unlocked door cannot spend a key twice");
            CoopTransitionSmoke.clearThreats(r);
            descend(r);
            check(Dungeon.depth==6&&r.party.ledger().seals()==1&&Dungeon.gold==naturalGold,"actual depth six, shared seal and earned gold");
            Shopkeeper shop=null;
            for(Mob m:r.floor.mobs)if(m instanceof Shopkeeper){shop=(Shopkeeper)m;break;}
            check(shop!=null&&Actor.findById(shop.id())==shop,"naturally generated original shopkeeper");
            CoopTransitionSmoke.clearThreats(r);
            moveFixture(r,buyer,CoopTransitionSmoke.adjacent(r.floor,shop.pos));
            if(Dungeon.gold<500) {
                r.floor.drop(new Gold(500-Dungeon.gold), buyer.pos);
                act(r,buyer,Kind.PICKUP_GOLD,-1);
            }
            if(lostSlot>=0){
                int before=Dungeon.gold;
                recallProjection(r,buyer,shop,CoopParty.RecallEligibility.READY);
                recallProjection(r,heroes[lostSlot],shop,CoopParty.RecallEligibility.NOT_ACTIVE);
                Dungeon.gold=499;
                recallProjection(r,buyer,shop,CoopParty.RecallEligibility.NO_GOLD);
                rejected(r,buyer,Kind.RECALL,shop.id());
                Dungeon.gold=before;
                r.party.ledger().redeem();
                recallProjection(r,buyer,shop,CoopParty.RecallEligibility.NO_ASH);
                rejected(r,buyer,Kind.RECALL,shop.id());
                r.party.ledger().collect(1);
                int near=buyer.pos,far=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_ENTRANCE).cell();
                if(!r.floor.adjacent(far,shop.pos)){
                    moveFixture(r,buyer,far);recallProjection(r,buyer,shop,CoopParty.RecallEligibility.TOO_FAR);
                    rejected(r,buyer,Kind.RECALL,shop.id());moveFixture(r,buyer,near);
                }
                // Explicit no-space fixture; restore passability before any actor action.
                boolean[] passable=r.floor.passable.clone();
                for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++)r.floor.passable[near+dy*r.floor.width()+dx]=false;
                try{
                    check(r.party.recallOffer(buyer).eligibility==CoopParty.RecallEligibility.NO_SPACE&&!r.party.canRecall(buyer,shop),"no safe landing blocks recall");
                }finally{System.arraycopy(passable,0,r.floor.passable,0,passable.length);}
                check(r.party.canRecall(buyer,shop),"eligible actual shop");
                rejected(r,buyer,Kind.RECALL,shop.id()+999999);
                if(args.length>3&&"recall-checkpoint".equals(args[2])){
                    // Real generated D6, actual boss/ash and lost actor above;
                    // isolate wallet at 499 so the GUI must pick up one physical
                    // coin before native recall. No invented production drops.
                    Dungeon.gold=499;
                    r.floor.drop(new Gold(1),buyer.pos);
                    r.party.inputs().setConnected(lostSlot,true);
                    r.party.refreshVision();
                    try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=
                            new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(args[3]))){
                        store.write(r.checkpoint());
                    }
                    System.out.println("PASS controlled generated D6 recall GUI checkpoint, lost seat="+lostSlot);
                    return;
                }
                act(r,buyer,Kind.RECALL,shop.id());
                check(Dungeon.gold==before-500&&r.party.ledger().seals()==0,"actual 500 gold and one seal charged");
                check(heroes[lostSlot].isAlive()&&heroes[lostSlot].HP==(int)Math.ceil(heroes[lostSlot].HT*.5)
                        &&heroes[lostSlot].belongings.weapon()==retained,"original teammate restored");
                check(r.party.inputs().paused(),"revived offline player pauses");
                recallProjection(r,buyer,shop,CoopParty.RecallEligibility.NOT_LOST);
                r.party.inputs().setConnected(lostSlot,true);
            }else check(!r.party.canRecall(buyer,shop),"two live players cannot waste seal");
            if(args.length>2&&args[2].equals("commerce")){check(lostSlot<0,"both live commerce fixture");shopCommerce(r,shop);}
            if(sandSlot>=0)sandCommerce(r,shop,sandSlot,glass);
            System.out.printf("PASS seed=%d boss=%s lostSlot=%d actual floors 1..6, natural gold=%d, test top-up=%d, remaining gold=%d%n",
                    seed,bossType,lostSlot,naturalGold,gold-naturalGold,Dungeon.gold);
        }
    }

    /** Real generated D6 store; hidden offer capability and exact per-owner prices. */
    public static final class KnowledgeShopSmoke {
        private static int near(CoopGeneratedRun r,Shopkeeper shop,Hero owner){
            for(int d:PathFinder.NEIGHBOURS8){
                int c=shop.pos+d;
                if(r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.pit[c]&&r.floor.traps.get(c)==null
                        &&(Actor.findChar(c)==null||Actor.findChar(c)==owner))return c;
            }
            throw new AssertionError("actual free merchant-adjacent cell");
        }
        private static CoopShopBook.SaleView quote(CoopGeneratedRun r,int slot,Item item){
            for(CoopShopBook.SaleView q:r.driver.journal().snapshot(slot).shopSales)
                if(q.image==item.image&&q.quantity==item.quantity()&&q.stackQuantity==item.quantity())return q;
            throw new AssertionError("missing owner quote");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean hardcore=Boolean.parseBoolean(args[1]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-knowledge-shop-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopGeneratedRun.startProduction(123456789L,HeroClass.WARRIOR,HeroClass.MAGE,hardcore)){
                Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
                CoopConsumableSmoke.KnowledgeSmoke.stock(r);
                Item p=CoopConsumableSmoke.KnowledgeSmoke.exact(owner,PotionOfHaste.class),q=CoopConsumableSmoke.KnowledgeSmoke.exact(peer,PotionOfHaste.class);
                CoopEquipmentSmoke.act(r,owner,Kind.DRINK_POTION,CoopItemTransferSmoke.handle(r,owner,p),0,true);
                CoopConsumableSmoke.waitDue(r,owner);
                for(int d=1;d<5;d++){
                    CoopTransitionSmoke.clearThreats(r);
                    descend(r);
                }
                Mob boss=null;
                for(Mob m:r.floor.mobs)if(m instanceof Goo||m.getClass().getSimpleName().equals("WarriorBoss"))boss=m;
                check(boss!=null&&boss.isAlive(),"actual D5 native boss");
                moveFixture(r,owner,CoopTransitionSmoke.adjacent(r.floor,boss.pos));
                damageBoss(r,boss,owner,1);damageBoss(r,boss,owner,10000);
                check(!boss.isAlive()&&!r.floor.locked,"native terminal boss defeat");
                moveFixture(r,owner,findDrop(r,SoulEmberSeal.class));CoopFirstShopSmoke.act(r,owner,Kind.PICKUP_ASH,-1);
                moveFixture(r,owner,findDrop(r,WornKey.class));CoopFirstShopSmoke.act(r,owner,Kind.PICKUP_KEY,-1);
                int lock=-1;
                for(int c=0;c<r.floor.length();c++)if(r.floor.map[c]==Terrain.LOCKED_EXIT){lock=c;break;}
                check(lock>=0,"native lock");
                moveFixture(r,owner,CoopTransitionSmoke.adjacent(r.floor,lock));
                CoopFirstShopSmoke.act(r,owner,Kind.UNLOCK,lock);
                CoopTransitionSmoke.clearThreats(r);descend(r);
                check(Dungeon.depth==6,"actual original D6");
                Shopkeeper shop=null;
                for(Mob m:r.floor.mobs)if(m instanceof Shopkeeper){shop=(Shopkeeper)m;break;}
                check(shop!=null,"actual merchant");
                CoopTransitionSmoke.clearThreats(r);
                moveFixture(r,owner,near(r,shop,owner));
                boolean hidden=false;
                for(int c=0;c<r.floor.length();c++){
                    if(!r.floor.insideMap(c)||!r.floor.passable[c]||r.floor.pit[c]||r.floor.traps.get(c)!=null
                            ||Actor.findChar(c)!=null||r.floor.distance(c,shop.pos)<8)continue;
                    moveFixture(r,peer,c);
                    if(!peer.fieldOfView[shop.pos]){hidden=true;break;}
                }
                check(hidden&&owner.fieldOfView[shop.pos],"only owner currently sees actual shop");
                java.util.List<CoopShopBook.OfferView> ownOffers=r.driver.journal().snapshot(seat).shopOffers;
                java.util.List<CoopShopBook.OfferView> peerOffers=r.driver.journal().snapshot(1-seat).shopOffers;
                check(!ownOffers.isEmpty(),"actual visible merchant stock");
                check(peerOffers.isEmpty()==hardcore,"mode-specific offer capability projection");
                for(CoopShopBook.OfferView offer:peerOffers)check(!offer.canBuyHere,"shared visibility never grants remote purchase");
                moveFixture(r,peer,near(r,shop,peer));
                // Recompute real owner-private quotes while the other player is a contextual reader.
                CoopShopBook.SaleView[] sales=new CoopShopBook.SaleView[2];
                r.party.knowledge().runAs(1-seat,()->sales[0]=quote(r,seat,p));
                r.party.knowledge().runAs(seat,()->sales[1]=quote(r,1-seat,q));
                check(sales[0].price==40*p.quantity()&&sales[1].price==(hardcore?30:40)*q.quantity(),
                        "exact native known/unknown per-owner sale price");
                check(sales[0].id!=sales[1].id&&sales[0].canSellHere&&sales[1].canSellHere,"private valid quote handles");
                int gold=Dungeon.gold;
                CoopEquipmentSmoke.act(r,peer,Kind.SELL_OFFER,sales[0].id,0,false);
                check(Dungeon.gold==gold,"foreign quote cannot change shared wallet");
                CoopEquipmentSmoke.act(r,owner,Kind.SELL_OFFER,sales[0].id,0,true);
                check(Dungeon.gold==gold+sales[0].price&&owner.belongings.getItem(PotionOfHaste.class)==null
                        &&peer.belongings.getItem(PotionOfHaste.class)==q,"real owner sale and exact native credit");
                System.out.println("PASS native D6 merchant visibility, quote pricing and custody seat="+seat+" hardcore="+hardcore);
            }
        }
    }
}
