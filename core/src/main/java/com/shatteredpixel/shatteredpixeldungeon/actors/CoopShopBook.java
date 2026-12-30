package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ImpShopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.TowerPotionRules;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Stylus;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.*;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Tincture;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ShopRoom;
import com.watabou.utils.Reflection;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.*;

/** One authority catalogue per native merchant per retained floor. Public
 * physical stock is never multiplied. Personal bags and extra essentials
 * are virtual offers, so room size and seeded generation are unchanged.
 * Lives for the current run; committed checkpoints retain purchases and rebind original physical stock. */
public final class CoopShopBook {
    public enum Category {
        SHARED_ORIGINAL, SHARED_ESSENTIAL, PERSONAL_BAG, SHARED_BUYBACK, PERSONAL_TINCTURE;
        public boolean personal(){return this==PERSONAL_BAG||this==PERSONAL_TINCTURE;}
    }

    public static final class OfferView {
        public final int id, shopId, price, image, quantity;
        public final String knownType, displayName;
        public final Category category;
        public final boolean affordable, canBuyHere;
        public final int stealQuote,stealChargeCost,stealChancePermille;
        private OfferView(Offer o, boolean affordable, boolean canBuyHere,Theft theft,boolean privateVision) {
            id=o.id; shopId=o.shop.id(); price=o.price; image=privateVision?o.item.image():o.item.image; quantity=o.quantity;
            knownType=o.item.isIdentified() ? o.item.getClass().getSimpleName() : null;
            displayName=o.item.title();
            category=o.category; this.affordable=affordable; this.canBuyHere=canBuyHere;
            stealQuote=theft==null?0:theft.id;
            stealChargeCost=theft==null?0:theft.cost;
            stealChancePermille=theft==null?0:(int)Math.floor(theft.chance*1000f);
        }
    }

    public static final class SaleView {
        public final int id, shopId, price, image, quantity, stackQuantity;
        public final String displayName;
        public final boolean canSellHere;
        private SaleView(Sale sale,boolean canSellHere,boolean privateVision) {
            id=sale.id; shopId=sale.shop.id(); price=sale.price; image=privateVision?sale.item.image():sale.item.image;
            quantity=sale.amount; stackQuantity=sale.stackQuantity;
            displayName=sale.item.title(); this.canSellHere=canSellHere;
        }
    }

    /** Owner-private quote bound to a specific merchant, observed item handle,
     * stack size, quantity and native value. No client-supplied gold amount. */
    private static final class Sale {
        final int id,slot,handle,amount,stackQuantity,stackValue,price;
        final Shopkeeper shop;
        final Item item;
        Sale(int id,int slot,int handle,int amount,int stackQuantity,int stackValue,Shopkeeper shop,Item item){
            this.id=id;this.slot=slot;this.handle=handle;this.amount=amount;this.stackQuantity=stackQuantity;
            this.stackValue=stackValue;this.shop=shop;this.item=item;
            price=amount==stackQuantity?stackValue:stackValue/stackQuantity;
        }
    }

    /** Single-use private theft quote, pinned to the observed stock and equipped
     * armband, not the shared offer identifier or client-supplied chance. */
    private static final class Theft {
        final int id,slot,handle,value,charge,level,cost;
        final float chance;
        final Offer offer;
        final MasterThievesArmband band;
        Theft(int id,int slot,int handle,Offer offer,MasterThievesArmband band,int value,int cost,float chance){
            this.id=id;this.slot=slot;this.handle=handle;this.offer=offer;this.band=band;
            this.value=value;charge=band.coopCharge();level=band.level();this.cost=cost;this.chance=chance;
        }
    }

    private static final class Offer {
        final int id, price, quantity, owner;
        final Item item;
        final Heap heap;
        final Shopkeeper shop;
        final Category category;
        boolean sold;
        Offer(int id,Shopkeeper shop,Item item,Heap heap,int owner,int price,Category category) {
            this.id=id; this.shop=shop; this.item=item; this.heap=heap; this.owner=owner;
            this.price=price; this.quantity=item.quantity(); this.category=category;
        }
    }

    private final IdentityHashMap<Level,IdentityHashMap<Shopkeeper,List<Offer>>> books=new IdentityHashMap<>();
    private final List<Set<Class<? extends Bag>>> purchased=Arrays.asList(new HashSet<>(),new HashSet<>());
    private Map<String,Sale> saleQuotes=new HashMap<>();
    private Map<String,Theft> theftQuotes=new HashMap<>();
    private int theftReceipt;
    int takeTheftReceipt(){int result=theftReceipt;theftReceipt=0;return result;}
    private int next=1;
    private int nextId(){
        if(next==Integer.MAX_VALUE)throw new IllegalStateException("Shop offer ID space exhausted");
        return next++;
    }
    private final CoopParty party;
    CoopShopBook(CoopParty party){this.party=party;}
    private int marketValue(Item item){return party.withNeutralMarketKnowledge(item::value);}
    private int marketPrice(Heap heap){return party.withNeutralMarketKnowledge(heap::salePrice);}
    private int marketPrice(Item item,int depth){return party.withNeutralMarketKnowledge(()->Shopkeeper.sellPrice(item,depth));}
    private int theftCost(Hero buyer,Offer offer,MasterThievesArmband band){
        return party.withNeutralMarketKnowledge(()->band.coopShopChargeCost(buyer,offer.item));
    }
    private float theftChance(Hero buyer,Offer offer,MasterThievesArmband band){
        return party.withNeutralMarketKnowledge(()->band.coopShopChance(buyer,offer.item));
    }

    /** Never regenerate already-observed merchants after a restart. Physical stock is
     * rebound by heap position or buyback index; only virtual unsold stock is encoded. */
    Bundle checkpoint(Map<Integer,Level> visited){
        Bundle b=new Bundle();b.put("next",next);
        for(int slot=0;slot<2;slot++)b.put("purchased_"+slot,purchased.get(slot).toArray(new Class[0]));
        for(Map.Entry<Integer,Level> f:visited.entrySet()){
            Map<Shopkeeper,List<Offer>> book=books.get(f.getValue());
            if(book==null)continue;
            Bundle savedFloor=new Bundle();
            for(Map.Entry<Shopkeeper,List<Offer>> entry:book.entrySet()){
                Shopkeeper shop=entry.getKey();
                if(!f.getValue().mobs.contains(shop))continue;
                Bundle stock=new Bundle();
                for(Offer o:entry.getValue()){
                    if(o.sold||o.item.quantity()!=o.quantity)continue;
                    Bundle row=new Bundle();row.put("price",o.price);row.put("owner",o.owner);row.put("quantity",o.quantity);row.put("category",o.category);
                    if(o.heap!=null){
                        if(f.getValue().heaps.get(o.heap.pos)!=o.heap||o.heap.type!=Heap.Type.FOR_SALE||o.heap.peek()!=o.item||marketPrice(o.heap)!=o.price)continue;
                        row.put("heap",o.heap.pos);
                    }else if(o.category==Category.SHARED_BUYBACK){
                        int index=shop.buybackItems.indexOf(o.item);
                        if(index<0)continue;
                        row.put("buyback",index);
                    }else row.put("virtual",o.item);
                    stock.put(Integer.toString(o.id),row);
                }
                savedFloor.put(Integer.toString(shop.id()),stock);
            }
            b.put("floor_"+f.getKey(),savedFloor);
        }
        return b;
    }
    void restoreCheckpoint(Bundle b,Map<Integer,Level> visited){
        next=b.getInt("next");
        if(next<=0)throw new IllegalArgumentException("Invalid saved shop counter");
        books.clear();saleQuotes.clear();theftQuotes.clear();Set<Integer> ids=new HashSet<>();
        for(int slot=0;slot<2;slot++){
            purchased.get(slot).clear();
            Class[] types=b.getClassArray("purchased_"+slot);
            if(types==null)throw new IllegalArgumentException("Missing personal purchase ledger");
            for(Class type:types){
                if(type==null||!Bag.class.isAssignableFrom(type)
                        ||!(ShopRoom.isOrdinaryShopBag(type)||type==HikingBackpack.class))
                    throw new IllegalArgumentException("Invalid personal purchase");
                purchased.get(slot).add(type.asSubclass(Bag.class));
            }
        }
        for(Map.Entry<Integer,Level> entry:visited.entrySet()){
            String key="floor_"+entry.getKey();
            if(!b.contains(key))continue;
            Level level=entry.getValue();Bundle f=b.getBundle(key);
            IdentityHashMap<Shopkeeper,List<Offer>> book=new IdentityHashMap<>();
            for(String shopId:f.getKeys()){
                Shopkeeper shop=null;
                for(Mob m:level.mobs)if(m instanceof Shopkeeper&&m.id()==Integer.parseInt(shopId)){shop=(Shopkeeper)m;break;}
                if(shop==null)throw new IllegalArgumentException("Missing restored merchant");
                List<Offer> stock=new ArrayList<>();Bundle rows=f.getBundle(shopId);
                for(String offerId:rows.getKeys()){
                    int id=Integer.parseInt(offerId);Bundle row=rows.getBundle(offerId);
                    int price=row.getInt("price"),owner=row.getInt("owner"),quantity=row.getInt("quantity");
                    Category category=row.getEnum("category",Category.class);
                    if(id<=0||id>=next||!ids.add(id)||price<=0||quantity<=0||owner< -1||owner>1
                            ||category==null||category.personal()!=(owner>=0))throw new IllegalArgumentException("Invalid saved offer");
                    Heap heap=null;Item item;
                    if(category==Category.SHARED_ORIGINAL){
                        heap=level.heaps.get(row.getInt("heap"));
                        if(heap==null||heap.type!=Heap.Type.FOR_SALE||marketPrice(heap)!=price)throw new IllegalArgumentException("Missing physical stock");
                        item=heap.peek();
                    }else if(category==Category.SHARED_BUYBACK){
                        int idx=row.getInt("buyback");
                        if(idx<0||idx>=shop.buybackItems.size())throw new IllegalArgumentException("Missing buyback");
                        item=shop.buybackItems.get(idx);
                    }else item=(Item)row.get("virtual");
                    if(item==null||item.quantity()!=quantity||category==Category.PERSONAL_BAG&&!personalBag(item)
                            ||category==Category.PERSONAL_TINCTURE&&(item.getClass()!=Tincture.class||quantity!=1))
                        throw new IllegalArgumentException("Saved stock changed");
                    stock.add(new Offer(id,shop,item,heap,owner,price,category));
                }
                book.put(shop,stock);
            }
            books.put(level,book);
        }
    }

    public static int personalBagPrice(int original) {
        if(original<=0)throw new IllegalArgumentException("Positive price required");
        return (int)((3L*original+4L)/5L);
    }

    private static ShopRoom room(Level level,Shopkeeper shop) {
        Room r=level instanceof RegularLevel ? ((RegularLevel)level).room(shop.pos)
                : level instanceof CityBossLevel ? ((CityBossLevel)level).coopImpShopRoom(shop.pos) : null;
        return r instanceof ShopRoom ? (ShopRoom)r : null;
    }
    private static boolean live(Level level,Shopkeeper shop) {
        return shop.isAlive()&&shop.pos>=0&&shop.pos<level.length()
                &&level.mobs.contains(shop)&&Actor.findById(shop.id())==shop;
    }
    private static boolean visible(Level level,Shopkeeper shop) {
        return live(level,shop)&&level.heroFOV[shop.pos]&&shop.invisible==0;
    }
    private static boolean personalBag(Item item) {
        return ShopRoom.isOrdinaryShopBag(item.getClass()) || item.getClass()==HikingBackpack.class;
    }
    private Set<Class<? extends Bag>> owned(int slot) {
        Set<Class<? extends Bag>> types=new HashSet<>(purchased.get(slot));
        for(Item item:party.heroes()[slot].belongings.backpack)
            if(item instanceof Bag)types.add(((Bag)item).getClass().asSubclass(Bag.class));
        return types;
    }
    private void add(List<Offer> list,Shopkeeper shop,Item item,Heap heap,int owner,Category category,int price) {
        if(item==null||item.quantity()<=0||price<=0)return;
        list.add(new Offer(nextId(),shop,item,heap,owner,price,category));
    }
    private void personal(List<Offer> list,Shopkeeper shop,Class<? extends Bag> type,int slot,int depth) {
        Bag bag=Reflection.newInstance(type);
        if(bag==null)throw new IllegalStateException("Missing native bag "+type);
        add(list,shop,bag,null,slot,Category.PERSONAL_BAG,personalBagPrice(Shopkeeper.sellPrice(bag,depth)));
    }
    private void essential(List<Offer> list,Shopkeeper shop,Item item,int depth) {
        add(list,shop,item,null,-1,Category.SHARED_ESSENTIAL,marketPrice(item,depth));
    }

    void refresh(Level level) {
        if(Dungeon.branch!=0||level!=Dungeon.level)return;
        IdentityHashMap<Shopkeeper,List<Offer>> book=books.computeIfAbsent(level,k->new IdentityHashMap<>());
        for(Mob mob:level.mobs) {
            if(!(mob instanceof Shopkeeper))continue;
            Shopkeeper shop=(Shopkeeper)mob;
            ShopRoom r=room(level,shop);
            if(r==null||!live(level,shop)||book.containsKey(shop))continue;
            List<Offer> list=new ArrayList<>();
            // Defer until the first actual observation so bag selection reflects
            // the inventories on arrival, not on earlier floor generation.
            if(!visible(level,shop))continue;
            for(Heap heap:level.heaps.valueList()) {
                if(heap.type!=Heap.Type.FOR_SALE||!r.inside(level.cellToPoint(heap.pos)))continue;
                Item item=heap.peek();
                if(item==null)continue;
                if(personalBag(item)) {
                    // Remove just the original global-quota bag, now represented
                    // by the two personal offers. Do not rerun native generation.
                    heap.remove(item);
                }else if(item.getClass()==Tincture.class){
                    // Defensive migration for older unobserved physical stock.
                    // Never grant a second quota merely because slot zero
                    // contributed a native generated tincture.
                    heap.remove(item);
                }else add(list,shop,item,heap,-1,Category.SHARED_ORIGINAL,marketPrice(heap));
            }
            for(int slot=0;slot<2;slot++) {
                Set<Class<? extends Bag>> unavailable=owned(slot);
                List<Class<?>> inventory=new ArrayList<>();
                for(Item item:party.heroes()[slot].belongings.backpack.items)inventory.add(item.getClass());
                Class<? extends Bag> bag=ShopRoom.ChooseBag(inventory,Collections.emptySet(),unavailable);
                if(bag!=null)personal(list,shop,bag,slot,Dungeon.depth);
                if(shop instanceof ImpShopkeeper&&!unavailable.contains(HikingBackpack.class))
                    personal(list,shop,HikingBackpack.class,slot,Dungeon.depth);
                Hero hero=party.heroes()[slot];
                if(hero.heroClass==com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.FRIAR){
                    // A finite paid entitlement per eligible hero, sampled
                    // once at observation, not replenished on a revisit.
                    for(int n=0;n<ShopRoom.tincturesToSpawn(hero);n++){
                        Tincture item=new Tincture();
                        add(list,shop,item,null,slot,Category.PERSONAL_TINCTURE,Shopkeeper.sellPrice(item,Dungeon.scalingDepth()));
                    }
                }
            }
            if(!Dungeon.isChallenged(Challenges.NO_HEALING))essential(list,shop,new PotionOfHealing(),Dungeon.depth);
            if(!Dungeon.isChallenged(Challenges.NO_FOOD))essential(list,shop,new SmallRation(),Dungeon.depth);
            if(!Dungeon.isChallenged(Challenges.NO_SCROLLS)){
                essential(list,shop,new ScrollOfIdentify(),Dungeon.depth);
                essential(list,shop,new ScrollOfRemoveCurse(),Dungeon.depth);
            }
            book.put(shop,list);
        }
    }

    private boolean present(Level level,Offer o,int slot) {
        if(o.sold||!visible(level,o.shop)||o.owner>=0&&o.owner!=slot
                ||o.item.quantity()!=o.quantity)return false;
        if(o.heap!=null&&(level.heaps.get(o.heap.pos)!=o.heap||o.heap.type!=Heap.Type.FOR_SALE
                ||o.heap.peek()!=o.item||marketPrice(o.heap)!=o.price))return false;
        if(o.category==Category.SHARED_BUYBACK&&!o.shop.buybackItems.contains(o.item))return false;
        return o.category!=Category.PERSONAL_BAG||!owned(slot).contains(o.item.getClass());
    }
    private boolean supported(Hero hero,Offer o) {
        // COWBOY replaces a purchased item with a missile, whose native pickup
        // is not scoped yet. Native buyback does not invoke either trade talent.
        if(o.category!=Category.SHARED_BUYBACK&&hero.pointsNegative(Talent.COWBOY)>0)return false;
        if(o.category==Category.PERSONAL_BAG)return hero.belongings.backpack.canHold(o.item);
        return CoopItemAccess.supportsPickup(o.item,hero)
                ||o.item.getClass()==Ankh.class||o.item.getClass()==Stylus.class;
    }
    private boolean eligible(Level level,Hero hero,Offer o,int slot) {
        return party.canTrade(hero)&&!party.inputs().paused()&&present(level,o,slot)
                &&hero.fieldOfView!=null&&hero.fieldOfView[o.shop.pos]
                &&level.adjacent(hero.pos,o.shop.pos)&&Dungeon.gold>=o.price&&supported(hero,o);
    }
    List<OfferView> views(Level level,int slot) {
        List<OfferView> out=new ArrayList<>();
        Map<Shopkeeper,List<Offer>> book=books.get(level);
        if(book!=null)for(List<Offer> stock:book.values())for(Offer o:stock)if(present(level,o,slot))
            out.add(party.withKnowledgeView(party.heroes()[slot],()->new OfferView(o,Dungeon.gold>=o.price,
                    eligible(level,party.heroes()[slot],o,slot),theftQuotes.get(theftKey(o,slot)),party.privateVision())));
        out.sort(Comparator.comparingInt(o->o.id));
        return Collections.unmodifiableList(out);
    }
    private Offer candidate(Level level,Hero hero,int id) {
        int slot=party.slotOf(hero);
        Map<Shopkeeper,List<Offer>> book=books.get(level);
        if(slot<0||book==null||id<=0)return null;
        for(List<Offer> stock:book.values())for(Offer o:stock)
            if(o.id==id&&eligible(level,hero,o,slot))return o;
        return null;
    }
    boolean canBuy(Level level,Hero hero,int id){return candidate(level,hero,id)!=null;}
    boolean buy(Level level,Hero hero,int id) {
        Offer o=candidate(level,hero,id);
        if(o==null)return false;
        // Item pickup is the native time-consuming action. No gold/stock is
        // lost when the inventory cannot accept it. Only full stack purchases.
        if(!o.item.doPickUp(hero,hero.pos))return false;
        if(o.category==Category.SHARED_BUYBACK){
            // Keep the original sale receipt price even if knowledge/market value
            // changed since sale. Native buyback reverses collected-gold statistics.
            Dungeon.gold-=o.price;
            Statistics.goldCollected=Math.max(0L,Statistics.goldCollected-o.price);
            o.shop.buybackItems.remove(o.item);
        }else{
            // Roll THRID_HAND once, only after a successful native pickup;
            // a full backpack cannot be exploited to reroll the talent.
            if(!hero.hasTalent(Talent.THRID_HAND)||Random.Int(10)>=hero.pointsInTalent(Talent.THRID_HAND)){
                Dungeon.gold-=o.price;
                Catalog.countUses(Gold.class,o.price);
            }
        }
        o.sold=true;
        if(o.category==Category.PERSONAL_BAG)purchased.get(o.owner).add(o.item.getClass().asSubclass(Bag.class));
        if(o.heap!=null)o.heap.remove(o.item);
        if(o.category==Category.SHARED_BUYBACK)books.get(level).get(o.shop).remove(o);
        return true;
    }

    private static String theftKey(Offer o,int slot){return o.id+":"+slot;}

    private MasterThievesArmband theftBand(Hero hero){
        Item[] slots={hero.belongings.artifact,hero.belongings.misc};
        for(Item item:slots)if(item!=null&&item.getClass()==MasterThievesArmband.class
                &&((MasterThievesArmband)item).coopStealAllowed(hero))return (MasterThievesArmband)item;
        return null;
    }

    private boolean theftEligible(Level level,Hero hero,Offer o,int slot){
        if(o.category==Category.SHARED_BUYBACK||!present(level,o,slot)||!near(level,hero,o.shop)
                ||party.hasPendingRead(hero)||hero.belongings.lostInventory()||marketValue(o.item)<=0
                ||Challenges.isItemBlocked(o.item))return false;
        // The physical item must have a supported native owner pickup. Bag
        // quota is still per player; a failed or full inventory cannot reroll.
        if(o.category==Category.PERSONAL_BAG)
            return hero.belongings.backpack.canHold(o.item)&&TowerPotionRules.canCollectBag((Bag)o.item,hero.belongings.backpack);
        return (CoopItemAccess.supportsPickup(o.item,hero)||o.item.getClass()==Ankh.class||o.item.getClass()==Stylus.class)
                &&TowerPotionRules.pickupAmount(o.item,hero.belongings.backpack)==o.quantity
                &&canHoldForTheft(hero.belongings.backpack,o.item);
    }

    private static boolean canHoldForTheft(Bag bag,Item item){
        if(bag.canHold(item))return true;
        for(Item child:bag.items)if(child instanceof Bag&&((Bag)child).canHold(item))return true;
        return false;
    }

    private boolean theftCurrent(Level level,Hero hero,Theft q){
        int slot=party.slotOf(hero);
        return slot==q.slot&&theftEligible(level,hero,q.offer,slot)&&theftBand(hero)==q.band
                &&party.itemAccess().inventoryHandle(q.band,hero,slot)==q.handle
                &&marketValue(q.offer.item)==q.value&&q.band.coopCharge()==q.charge&&q.band.level()==q.level
                &&theftCost(hero,q.offer,q.band)==q.cost
                &&Float.compare(theftChance(hero,q.offer,q.band),q.chance)==0;
    }

    void refreshThefts(Level level){
        Map<String,Theft> now=new HashMap<>();
        Map<Shopkeeper,List<Offer>> book=books.get(level);
        if(Dungeon.branch==0&&book!=null)for(int slot=0;slot<2;slot++){
            Hero hero=party.heroes()[slot];
            MasterThievesArmband band=theftBand(hero);
            if(band==null)continue;
            int handle=party.itemAccess().inventoryHandle(band,hero,slot);
            if(handle<=0)continue;
            for(List<Offer> stock:book.values())for(Offer o:stock){
                if(!theftEligible(level,hero,o,slot))continue;
                int cost=theftCost(hero,o,band);float chance=theftChance(hero,o,band);
                if(cost<=0||!(chance>0&&chance<=1))continue;
                String key=theftKey(o,slot);
                Theft prior=theftQuotes.get(key);
                if(prior==null||!theftCurrent(level,hero,prior))
                    prior=new Theft(nextId(),slot,handle,o,band,marketValue(o.item),cost,chance);
                now.put(key,prior);
            }
        }
        theftQuotes=now;
    }

    private Theft theftCandidate(Level level,Hero hero,int offer,int quote){
        if(offer<=0||quote<=0)return null;
        int slot=party.slotOf(hero);
        Theft q=theftQuotes.get(offer+":"+slot);
        return q!=null&&q.id==quote&&q.offer.id==offer&&theftCurrent(level,hero,q)?q:null;
    }
    boolean canSteal(Level level,Hero hero,int offer,int quote){return theftCandidate(level,hero,offer,quote)!=null;}

    boolean steal(Level level,Hero hero,int offer,int quote){
        if(!Actor.isCurrentActor(hero))return false;
        Theft q=theftCandidate(level,hero,offer,quote);
        if(q==null)return false;
        Offer o=q.offer;
        MasterThievesArmband.ShopTheftResult result=party.withNeutralMarketKnowledge(
                ()->q.band.stealShopForCoop(hero,o.item,q.cost,q.chance));
        if(result==MasterThievesArmband.ShopTheftResult.INVALID)return false;
        theftReceipt=result==MasterThievesArmband.ShopTheftResult.SUCCESS?1:2;
        // A confirmed attempt, including failure, cannot be replayed. Other
        // quotes are reissued only after the committed journal refresh.
        theftQuotes.values().removeIf(t->t.band==q.band||t.offer==o);
        party.itemAccess().invalidate(q.band);
        if(result==MasterThievesArmband.ShopTheftResult.FAILED){
            o.shop.yell(Messages.get(o.shop,"thief"));
            o.shop.flee(); // native physical inventory and landmark removal
            theftQuotes.values().removeIf(t->t.offer.shop==o.shop);
            saleQuotes.values().removeIf(t->t.shop==o.shop);
            books.get(level).remove(o.shop); // also remove all virtual stock/buyback
            hero.spendFixedActionTime(0); // native failure has no pickup turn
            return true;
        }
        o.sold=true;
        if(o.heap!=null)o.heap.remove(o.item);
        // Only one actual physical item is transferred. If unexpected native
        // collection fails, the committed stolen stock goes to ground.
        if(o.item.doPickUp(hero,hero.pos)){
            if(o.category==Category.PERSONAL_BAG)purchased.get(o.owner).add(o.item.getClass().asSubclass(Bag.class));
        }else{
            level.drop(o.item,hero.pos);
            hero.spendFixedActionTime(0);
        }
        party.itemAccess().invalidate(o.item);
        return true;
    }

    private boolean near(Level level,Hero hero,Shopkeeper shop){
        return party.canTrade(hero)&&!party.inputs().paused()&&visible(level,shop)
                &&hero.fieldOfView!=null&&hero.fieldOfView[shop.pos]&&level.adjacent(hero.pos,shop.pos);
    }

    private boolean sellable(Item item,Hero hero){
        return item!=null&&marketValue(item)>0&&!(item instanceof Bag)&&(!item.unique||item.stackable)
                &&CoopItemAccess.supportsDrop(item,hero);
    }

    /** Refresh only after inventory handles are updated. The current private
     * quotes are discarded when a player leaves a merchant or transfers a stack. */
    void refreshSales(Level level){
        Map<String,Sale> now=new HashMap<>();
        Map<Shopkeeper,List<Offer>> book=books.get(level);
        if(Dungeon.branch==0&&book!=null)for(Shopkeeper shop:book.keySet()){
            for(int slot=0;slot<2;slot++){
                Hero hero=party.heroes()[slot];
                if(!near(level,hero,shop))continue;
                for(Item item:hero.belongings.backpack){
                    if(!sellable(item,hero))continue;
                    int handle=party.itemAccess().inventoryHandle(item,hero,slot);
                    if(handle<=0)continue;
                    int quantity=item.quantity(),value=marketValue(item);
                    quote(now,shop,slot,item,handle,quantity,quantity,value);
                    // Native sell-one quote is stack value / stack count.
                    // Only offer it for regular consumable stacks with an
                    // evenly divisible unit quote; other items sell whole.
                    if((item instanceof Food||item instanceof Potion||item instanceof Scroll)
                            &&item.stackable&&quantity>1&&value%quantity==0&&value/quantity>0)
                        quote(now,shop,slot,item,handle,1,quantity,value);
                }
            }
        }
        saleQuotes=now;
    }

    private void quote(Map<String,Sale> now,Shopkeeper shop,int slot,Item item,int handle,int amount,int quantity,int value){
        String key=shop.id()+":"+slot+":"+handle+":"+amount;
        Sale old=saleQuotes.get(key);
        if(old==null||old.shop!=shop||old.item!=item||old.stackQuantity!=quantity||old.stackValue!=value)
            old=new Sale(nextId(),slot,handle,amount,quantity,value,shop,item);
        now.put(key,old);
    }

    private boolean saleCurrent(Level level,Hero hero,Sale sale){
        return sale.slot==party.slotOf(hero)&&near(level,hero,sale.shop)
                &&sellable(sale.item,hero)&&sale.item.quantity()==sale.stackQuantity
                &&marketValue(sale.item)==sale.stackValue
                &&party.itemAccess().inventoryHandle(sale.item,hero,sale.slot)==sale.handle
                &&(long)Dungeon.gold+sale.price<=Integer.MAX_VALUE
                &&Statistics.goldCollected<=Long.MAX_VALUE-sale.price;
    }
    List<SaleView> sales(Level level,int slot){
        List<SaleView> out=new ArrayList<>();
        Hero hero=party.heroes()[slot];
        for(Sale sale:saleQuotes.values())if(sale.slot==slot)
            out.add(new SaleView(sale,saleCurrent(level,hero,sale),party.privateVision()));
        out.sort(Comparator.comparingInt(s->s.id));
        return Collections.unmodifiableList(out);
    }
    private Sale saleCandidate(Level level,Hero hero,int id){
        if(id<=0)return null;
        for(Sale sale:saleQuotes.values())if(sale.id==id&&saleCurrent(level,hero,sale))return sale;
        return null;
    }
    boolean canSell(Level level,Hero hero,int id){return saleCandidate(level,hero,id)!=null;}

    boolean sell(Level level,Hero hero,int id){
        Sale sale=saleCandidate(level,hero,id);
        if(sale==null)return false;
        Item item=sale.item;
        Item sold=sale.amount==sale.stackQuantity?item.detachAll(hero.belongings.backpack):item.detach(hero.belongings.backpack);
        if(sold==null||sold.quantity()!=sale.amount||(sold==item&&hero.belongings.backpack.contains(sold)))
            throw new IllegalStateException("Native detach disagreed with validated sale");
        party.itemAccess().invalidate(item);
        saleQuotes.values().removeIf(q->q.item==item);
        // Sale revenue is not a new ground-gold pickup. Retain native pickup
        // time (including AUTO_PICK), but do not repeatedly award pickup talents.
        Dungeon.gold+=sale.price;
        Statistics.goldCollected+=sale.price;
        Catalog.setSeen(Gold.class);
        Statistics.itemTypesDiscovered.add(Gold.class);
        Badges.validateGoldCollected();
        List<Offer> list=books.get(level).get(sale.shop);
        sale.shop.buybackItems.add(sold);
        while(sale.shop.buybackItems.size()>Shopkeeper.MAX_BUYBACK_HISTORY)
            sale.shop.buybackItems.remove(0);
        list.removeIf(o->o.category==Category.SHARED_BUYBACK&&!sale.shop.buybackItems.contains(o.item));
        add(list,sale.shop,sold,null,-1,Category.SHARED_BUYBACK,sale.price);
        hero.spendAndNext(new Gold(sale.price).pickupDelay(hero));
        return true;
    }
}
