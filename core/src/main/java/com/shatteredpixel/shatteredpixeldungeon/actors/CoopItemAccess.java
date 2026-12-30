package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.TowerPotionRules;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.SoulEmberSeal;

import java.util.IdentityHashMap;

/** Authority-issued item handles. A handle describes a specific observed object
 * and quantity at its current location. It is not a client-owned item ID. */
final class CoopItemAccess {
    private static final class Entry {
        final int handle, location, quantity;
        final boolean equipped;
        Entry(int handle,int location,Item item,boolean equipped) {
            this.handle=handle;this.location=location;this.quantity=item.quantity();this.equipped=equipped;
        }
        boolean matches(int location,Item item,boolean equipped){
            return this.location==location&&quantity==item.quantity()&&this.equipped==equipped;
        }
    }
    private IdentityHashMap<Item,Entry> current=new IdentityHashMap<>();
    private static final class ContainerEntry {
        final int handle,cell;final Heap.Type type;final long generation;
        ContainerEntry(int handle,Heap heap,long generation){this.handle=handle;cell=heap.pos;type=heap.type;this.generation=generation;}
        boolean matches(Heap heap,long generation){return cell==heap.pos&&type==heap.type&&this.generation==generation;}
    }
    private IdentityHashMap<Heap,ContainerEntry> containers=new IdentityHashMap<>();
    /** Ephemeral capability for the exact original confirmation dialog.
     * The hidden state is compared only on authority, not serialized to the
     * viewer. IDs never overlap the ordinary inventory capability namespace. */
    static final class StaffImbueQuote {
        final int id,staffHandle,targetHandle,sourceLevel,targetLevel,resin,visibleLevel;
        final Hero owner;
        final MagesStaff staff;
        final Wand selected,previous;
        final com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment enchantment;
        final boolean preserve,staffKnown,staffCursed,staffCurseKnown,targetCursed,targetCurseKnown,targetIdentified;
        StaffImbueQuote(int id,Hero owner,MagesStaff staff,Wand selected,int staffHandle,int targetHandle){
            this.id=id;this.owner=owner;this.staff=staff;this.selected=selected;previous=staff.wand();
            this.staffHandle=staffHandle;this.targetHandle=targetHandle;
            enchantment=staff.enchantment;
            sourceLevel=staff.trueLevel();targetLevel=selected.trueLevel();resin=selected.resinBonus;
            preserve=staff.coopPreservesWand(owner);staffKnown=staff.levelKnown;
            staffCursed=staff.cursed;staffCurseKnown=staff.cursedKnown;
            targetCursed=selected.cursed;targetCurseKnown=selected.cursedKnown;
            targetIdentified=selected.isIdentified();
            visibleLevel=staffKnown&&targetIdentified?staff.imbuedLevel(selected):Integer.MIN_VALUE;
        }
        boolean matches(CoopItemAccess access,Hero owner,MagesStaff staff,Wand selected,int slot) {
            return this.owner==owner&&this.staff==staff&&this.selected==selected
                    &&staffHandle==access.inventoryHandle(staff,owner,slot)&&targetHandle==access.inventoryHandle(selected,owner,slot)
                    &&staff.coopImbueCandidate(owner,selected)&&staff.wand()==previous
                    &&sourceLevel==staff.trueLevel()&&targetLevel==selected.trueLevel()&&resin==selected.resinBonus
                    &&enchantment==staff.enchantment&&preserve==staff.coopPreservesWand(owner)&&staffKnown==staff.levelKnown
                    &&staffCursed==staff.cursed&&staffCurseKnown==staff.cursedKnown
                    &&targetCursed==selected.cursed&&targetCurseKnown==selected.cursedKnown&&targetIdentified==selected.isIdentified();
        }
    }
    private HashMap<Integer,StaffImbueQuote> staffQuotes=new HashMap<>();
    private void refreshStaffQuotes(CoopParty party){
        HashMap<Integer,StaffImbueQuote> old=staffQuotes,fresh=new HashMap<>();
        for(int slot=0;slot<2;slot++){
            Hero owner=party.heroes()[slot];
            if(!party.canTrade(owner)||party.hasPendingRead(owner))continue;
            for(Item source:owner.belongings)if(source instanceof MagesStaff){
                MagesStaff staff=(MagesStaff)source;
                if(!staff.coopImbueSource(owner))continue;
                for(Item item:owner.belongings)if(item instanceof Wand&&staff.coopImbueCandidate(owner,item)){
                    Wand wand=(Wand)item;StaffImbueQuote q=null;
                    int sid=inventoryHandle(staff,owner,slot),wid=inventoryHandle(wand,owner,slot);
                    if(sid<=0||wid<=0)continue;
                    for(StaffImbueQuote oldQuote:old.values())if(oldQuote.matches(this,owner,staff,wand,slot)){q=oldQuote;break;}
                    if(q==null)q=new StaffImbueQuote(allocate(),owner,staff,wand,sid,wid);
                    fresh.put(q.id,q);
                }
            }
        }
        staffQuotes=fresh;
    }
    StaffImbueQuote staffQuote(Hero owner,int slot,int staffHandle,int quoteId){
        StaffImbueQuote q=staffQuotes.get(quoteId);
        return q!=null&&q.staffHandle==staffHandle&&q.matches(this,owner,q.staff,q.selected,slot)?q:null;
    }
    int[] staffImbueOffers(Hero owner,Item staff){
        List<StaffImbueQuote> offers=new ArrayList<>();
        for(StaffImbueQuote q:staffQuotes.values())if(q.owner==owner&&q.staff==staff)offers.add(q);
        offers.sort((a,b)->Integer.compare(a.targetHandle,b.targetHandle));
        int[] rows=new int[offers.size()*3];int i=0;
        for(StaffImbueQuote q:offers){rows[i++]=q.targetHandle;rows[i++]=q.id;rows[i++]=q.visibleLevel;}
        return rows;
    }

    private int next=1;
    private final java.util.HashMap<String,Integer> alchemy0=new java.util.HashMap<>(),alchemy1=new java.util.HashMap<>();
    int alchemyId(int slot,String key){
        java.util.HashMap<String,Integer> ids=slot==0?alchemy0:alchemy1;
        Integer id=ids.get(key);if(id==null){id=allocate();ids.put(key,id);}return id;
    }
    void retainAlchemy(int slot,java.util.Set<String> keys){(slot==0?alchemy0:alchemy1).keySet().retainAll(keys);}

    int allocatePrivateHandle(){return allocate();}
    private int allocate(){if(next==Integer.MAX_VALUE)throw new IllegalStateException("Item handle space exhausted");return next++;}
    static boolean closedContainer(Heap heap){return heap!=null&&!heap.isEmpty()&&heap.type!=Heap.Type.HEAP&&heap.type!=Heap.Type.FOR_SALE;}
    int containerHandle(Heap heap,long generation){
        ContainerEntry entry=containers.get(heap);
        return closedContainer(heap)&&entry!=null&&entry.matches(heap,generation)?entry.handle:-1;
    }

    private static int inventoryLocation(int slot){return -2-slot;}
    private void observe(IdentityHashMap<Item,Entry> entries,Item item,int location,boolean equipped) {
        if(item==null||item.quantity()<=0)return;
        Entry old=current.get(item);
        if(old==null||!old.matches(location,item,equipped)){
            old=new Entry(allocate(),location,item,equipped);
        }
        if(entries.put(item,old)!=null)throw new IllegalStateException("Item appears in multiple locations");
    }

    // A shared progression reward must not be permanently hidden under a
    // non-pickable boss material in the same heap. Otherwise preserve top-only.
    static Item selectedGroundItem(Heap heap){
        CoopParty party=CoopParty.active();
        if(party!=null&&heap.type==Heap.Type.HEAP&&!party.masteryUnlocked()){
            for(Item item:heap.items)if(item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.TengusMask.class)
                for(Hero h:party.heroes())if(party.canClaimMasteryMask(h,item))return item;
        }
        if(party!=null&&heap.type==Heap.Type.HEAP&&!party.crownUnlocked()){
            for(Item item:heap.items)if(item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown.class)
                for(Hero h:party.heroes())if(party.canClaimCrown(h,item))return item;
        }
        return heap.peek();
    }
    /** First collectible candidate per already disclosed shared resource.
     * Unlike the top-only ordinary handle, these preserve explicit shared
     * resource identity even when a different item is rendered on top. */
    static Item sharedGroundItem(Heap heap,Kind kind){
        if(heap==null||heap.type!=Heap.Type.HEAP)return null;
        for(Item item:heap.items)if(item.quantity()>0&&(
                kind==Kind.PICKUP_ASH&&item instanceof SoulEmberSeal
                ||kind==Kind.PICKUP_GOLD&&item.getClass()==Gold.class
                ||kind==Kind.PICKUP_KEY&&CoopParty.supportedKey(item)
                ||kind==Kind.PICKUP_ENERGY&&item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal.class))return item;
        return null;
    }
    void refresh(CoopParty party,Level floor) {
        IdentityHashMap<Item,Entry> entries=new IdentityHashMap<>();
        for(int slot=0;slot<2;slot++){
            Hero h=party.heroes()[slot];
            for(Item item:h.belongings)if(inventoryAvailable(h,item))observe(entries,item,inventoryLocation(slot),item.isEquipped(h));
        }
        IdentityHashMap<Heap,ContainerEntry> visibleContainers=new IdentityHashMap<>();
        for(Heap heap:floor.heaps.valueList()){
            if(floor.heroFOV[heap.pos]&&closedContainer(heap)){
                ContainerEntry prior=containers.get(heap);
                if(prior==null||!prior.matches(heap,party.floorGeneration()))
                    prior=new ContainerEntry(allocate(),heap,party.floorGeneration());
                visibleContainers.put(heap,prior);
            }
            // Do not publish or keep handles for contents of closed/sale containers.
            if(heap.type==Heap.Type.HEAP&&floor.heroFOV[heap.pos]){
                Item top=selectedGroundItem(heap);
                observe(entries,top,heap.pos,false);
                for(Kind kind:new Kind[]{Kind.PICKUP_ASH,Kind.PICKUP_GOLD,Kind.PICKUP_KEY,Kind.PICKUP_ENERGY}){
                    Item shared=sharedGroundItem(heap,kind);
                    if(shared!=top)observe(entries,shared,heap.pos,false);
                }
            }
        }
        current=entries;containers=visibleContainers;refreshStaffQuotes(party);
    }
    void invalidate(Item item){current.remove(item);}
    private int id(Item item,int location,boolean equipped){
        Entry e=current.get(item);return e!=null&&e.matches(location,item,equipped)?e.handle:-1;
    }
    /** Physical ownership and present native availability are distinct while the
     * owner's LostInventory buff is active. A previously issued handle must
     * cease to authorize an unavailable object even before refresh. */
    static boolean inventoryAvailable(Hero owner,Item item){
        return owner!=null&&item!=null&&(!owner.belongings.lostInventory()||item.keptThroughLostInventory(owner));
    }
    int inventoryHandle(Item item,Hero owner,int slot){
        return inventoryAvailable(owner,item)?id(item,inventoryLocation(slot),item.isEquipped(owner)):-1;
    }
    int groundHandle(Item item,int cell){return id(item,cell,false);}

    private static boolean inertBomb(Item item){
        return item instanceof com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb
                &&(item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.class
                ||item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.DoubleBomb.class&&item.quantity()==1)
                &&((com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)item).fuse==null;
    }
    static boolean ordinary(Item item) {
        return item!=null&&item.quantity()>0&&item.whaleOwner()==0&&!item.isExtractionRaidLoot()
                &&!Challenges.isItemBlocked(item)
                && !(item instanceof ClassArmor)
                && !(item instanceof Armor && ((Armor)item).checkSeal()!=null)
                && (item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.Torch.class||item instanceof Food||item instanceof Scroll||item instanceof Potion
                ||item instanceof com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed
                ||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.stones.Runestone
                ||item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.Ankh.class&&item.quantity()==1
                ||item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin.class
                ||item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob.class
                ||item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.quest.MetalShard.class
                ||item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.spells.ReclaimTrap.class
                    &&((com.shatteredpixel.shatteredpixeldungeon.items.spells.ReclaimTrap)item).coopTransferable()
                ||inertBomb(item)
                ||item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.Honeypot.class
                ||item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.Honeypot.ShatteredPot.class
                ||item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.spells.MetamorphosisPrism.class
                ||item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal.class
                ||item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff.class
                ||item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow.class
                || Artifact.coopEquipmentSupported(item)
                || !item.unique&&(item instanceof MeleeWeapon||item instanceof Armor||item instanceof Ring
                ||item instanceof Wand||item instanceof Artifact
                ||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon&&((com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon)item).coopOrdinaryMissile()));
    }

    static boolean supportsPickupAt(Item item,Hero owner,int cell){
        if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack)
            return ((com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack)item).canRecoverForCoop(owner,cell);
        return item!=null&&item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop.class
                ? !Challenges.isItemBlocked(item)&&((com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop)item).canPickupForCoop(owner,cell)
                : supportsPickup(item,owner);
    }
    /** Before entering the mine only: the native unique quest pick may
     * be handed across by a real dropped item, including full-inventory
     * fallback. No ordinary unique equipment or inside-mine drops admitted. */
    private static boolean miningPickCustody(Item item,Hero owner){
        CoopParty party=CoopParty.active();
        return party!=null&&party.miningDiagnostic()&&owner!=null&&party.contains(owner)
                &&!owner.belongings.lostInventory()&&Dungeon.branch==0
                &&Dungeon.level!=null&&Dungeon.level.getClass()==com.shatteredpixel.shatteredpixeldungeon.levels.CavesLevel.class
                &&Dungeon.depth>=12&&Dungeon.depth<=14
                &&item!=null&&item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe.class
                &&item.quantity()==1&&!Challenges.isItemBlocked(item)
                &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.given()
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.started()
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.completed()
                &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.pickaxe==null;
    }
    static boolean miningOreCustody(Item item,Hero owner){
        CoopParty party=CoopParty.active();
        return party!=null&&party.miningDiagnostic()&&owner!=null&&party.contains(owner)
                &&!owner.belongings.lostInventory()&&Dungeon.branch==1
                &&Dungeon.level!=null&&Dungeon.level.getClass()==com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel.class
                &&item!=null&&item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold.class
                &&item.quantity()>0&&item.whaleOwner()==0&&!item.isExtractionRaidLoot()&&!Challenges.isItemBlocked(item)
                &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.given()
                &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.started()
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.completed();
    }
    static boolean supportsPickup(Item item,Hero owner) {
        if(miningOreCustody(item,owner))return owner.pointsNegative(Talent.ENDLESS_MALICE)==0;
        if(miningPickCustody(item,owner)){
            if(owner.pointsNegative(Talent.BE_INCONSTANT)>0)return false;
            for(Hero hero:CoopParty.active().heroes())for(Item held:hero.belongings)
                if(held instanceof com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe)return false;
            return true;
        }
        if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack)
            return owner!=null&&((com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack)item).canRecoverForCoop(owner,owner.pos);
        if(item!=null&&item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.Waterskin.class)
            return !Challenges.isItemBlocked(item)&&((com.shatteredpixel.shatteredpixeldungeon.items.Waterskin)item).canRecoverCoopWell(owner);
        if(item!=null&&item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop.class)
            return owner!=null&&supportsPickupAt(item,owner,owner.pos);
        if(item!=null&&item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.Amulet.class){
            CoopParty party=CoopParty.active();return party!=null&&party.availableAmulet(owner,item);
        }
        if(item!=null&&item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.TengusMask.class){
            CoopParty party=CoopParty.active();return party!=null&&party.canClaimMasteryMask(owner,item);
        }
        if(item!=null&&item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown.class){
            CoopParty party=CoopParty.active();return party!=null&&party.canClaimCrown(owner,item);
        }
        if(item!=null&&item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass.sandBag.class)
            return item.quantity()==1&&item.whaleOwner()==0&&!item.isExtractionRaidLoot()&&!Challenges.isItemBlocked(item)
                    &&com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass.coopSandTarget(owner)!=null;
        // A naturally burning, registered normal ground bomb is handled
        // only by native pickup/defusing, not ordinary stock/drop pathways.
        if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb
                &&((com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)item).coopLitPickupAllowed())return true;
        if(!ordinary(item))return false;
        // No second persistent recharge actor of the same native unique artifact on one hero.
        if(item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Shuriken_Box.class
                &&owner.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Shuriken_Box.class)!=null)return false;
        if(item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.class
                &&owner.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.class)!=null)return false;
        if(item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows.class
                &&owner.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows.class)!=null)return false;
        if(inertBomb(item))return true;
        if(item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.Honeypot.ShatteredPot.class)return true;
        if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon)return true;
        // Forced auto-equipping invokes the legacy selector/equipment path.
        if(item instanceof MeleeWeapon&&owner.pointsNegative(Talent.BE_INCONSTANT)>0)return false;
        try {
            Class<?> declaring=item.getClass().getMethod("doPickUp",Hero.class,int.class).getDeclaringClass();
            return declaring==Item.class||declaring==EquipableItem.class||declaring==MeleeWeapon.class;
        }catch(NoSuchMethodException impossible){throw new AssertionError(impossible);}
    }
    /** Original well-eligible transferable gear, excluding specialist throws. */
    public static boolean supportsGearWellThrow(Item item,Hero owner) {
        if(owner==null||item==null||item.unique||item.quantity()!=1||
                !(item instanceof MeleeWeapon||item instanceof Armor||item instanceof Ring||item instanceof Wand)||
                !supportsDrop(item,owner)||!supportsPickup(item,owner))return false;
        for(Class<?> c=item.getClass();c!=null;c=c.getSuperclass()) {
            try {c.getDeclaredMethod("onThrow",int.class);return c==Item.class||c==MeleeWeapon.class||c==Wand.class;}
            catch(NoSuchMethodException ignored){}
        }
        return false;
    }
    static boolean supportsDrop(Item item,Hero owner) {
        if(miningPickCustody(item,owner)||miningOreCustody(item,owner))return !item.isEquipped(owner)&&owner.belongings.backpack.contains(item);
        if(owner==null||owner.belongings.lostInventory()||!inventoryAvailable(owner,item)
                ||!ordinary(item)||item.isEquipped(owner)||!owner.belongings.backpack.contains(item))return false;
        if(inertBomb(item))return true;
        if(item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.Honeypot.ShatteredPot.class)return true;
        if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon){
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon missile=(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon)item;
            return missile.isIdentified()&&missile.level()==0&&missile.truelevel()==0&&missile.enchantment==null&&!missile.cursed;
        }
        try {
            Class<?> declaring=item.getClass().getMethod("doDrop",Hero.class).getDeclaringClass();
            return declaring==Item.class||declaring==EquipableItem.class;
        }catch(NoSuchMethodException impossible){throw new AssertionError(impossible);}
    }

    Item pickupCandidate(Hero owner,Level floor,int handle) {
        Heap heap=floor.heaps.get(owner.pos);
        if(heap==null||heap.type!=Heap.Type.HEAP)return null;
        Item item=selectedGroundItem(heap);
        return handle>0&&groundHandle(item,owner.pos)==handle&&supportsPickupAt(item,owner,owner.pos)?item:null;
    }

    Item dropCandidate(Hero owner,int slot,int handle,int amount) {
        if(handle<=0||amount<=0)return null;
        for(Item item:owner.belongings.backpack){
            if(inventoryHandle(item,owner,slot)!=handle)continue;
            if(!supportsDrop(item,owner)||amount>item.quantity()||amount!=item.quantity()&&!item.stackable)return null;
            return item;
        }
        return null;
    }

    boolean pickup(Hero owner,Level floor,Item item) {
        Heap heap=floor.heaps.get(owner.pos);
        if(heap==null||heap.type!=Heap.Type.HEAP||selectedGroundItem(heap)!=item||!supportsPickupAt(item,owner,owner.pos))return false;
        if(item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.TengusMask.class)
            return CoopParty.active().claimMasteryMask(owner,item);
        if(item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown.class)
            return CoopParty.active().claimCrown(owner,item);
        int accepted=TowerPotionRules.pickupAmount(item,owner.belongings.backpack);
        if(accepted<=0)return false;
        if(accepted<item.quantity()){
            if(!item.pickupTowerHealingPortion(owner,owner.pos,accepted))return false;
            // Keep the same physical remainder in the same heap, but revoke
            // the old quantity-bound capability from both viewers.
            invalidate(item);
            return true;
        }
        if(!item.doPickUp(owner,owner.pos))return false;
        heap.remove(item);
        invalidate(item);
        return true;
    }

    boolean drop(Hero owner,Item item,int amount) {
        if(!supportsDrop(item,owner)||amount<=0||amount>item.quantity()||amount!=item.quantity()&&!item.stackable)return false;
        if(!item.dropFromCoopInventory(owner,amount))return false;
        invalidate(item);
        return true;
    }
}
