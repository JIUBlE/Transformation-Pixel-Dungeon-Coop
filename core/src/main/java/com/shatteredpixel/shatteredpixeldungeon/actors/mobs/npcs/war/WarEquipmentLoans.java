package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarOwned;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;

/** Source-bound sole custody of real items. Returned records retain identity, never an Item snapshot. */
public class WarEquipmentLoans {
    public enum Slot { WEAPON, ARMOR, WAND, MISSILE }
    public enum State { HELD, RETURNED }
    public enum ReturnReason { UNIT_REMOVED, COMMAND_END, CLEANUP }
    public enum Rejection { PHASE, SOURCE, SLOT, OCCUPIED, OWNERSHIP, UNKNOWN, CURSED, QUANTITY, BOUND, INVALIDATED, NO_DESTINATION }
    public static class LoanFailure extends IllegalStateException {
        public final Rejection reason;
        public LoanFailure(Rejection reason) { super(reason.name()); this.reason = reason; }
    }
    public static final class Loan implements Bundlable {
        private long id;
        private int unitId;
        private int lenderSeat = -1, lenderId = -1;
        private Slot slot;
        private State state = State.HELD;
        private Item item;
        public Loan() { }
        public long id() { return id; }
        public int unitId() { return unitId; }
        public int lenderSeat() { return lenderSeat; }
        public int lenderId() { return lenderId; }
        public Slot slot() { return slot; }
        public State state() { return state; }
        /** Actual reference for read-only consumers; not a saved pickup copy. */
        public Item item() { return item; }
        @Override public void storeInBundle(Bundle b) {
            b.put("id",id); b.put("unit",unitId); b.put("slot",slot); b.put("state",state);
            if(lenderSeat>=0) { b.put("lender_seat",lenderSeat); b.put("lender_id",lenderId); }
            if(state==State.HELD) b.put("item",item);
        }
        @Override public void restoreFromBundle(Bundle b) {
            id=b.getLong("id"); unitId=b.getInt("unit"); slot=b.getEnum("slot",Slot.class); state=b.getEnum("state",State.class);
            item=state==State.HELD?(Item)b.get("item"):null;
            lenderSeat=b.contains("lender_seat")?b.getInt("lender_seat"):-1;
            lenderId=b.contains("lender_id")?b.getInt("lender_id"):-1;
            if (!(lenderSeat==-1 && lenderId==-1) && (lenderSeat<0 || lenderSeat>1 || lenderId<=0))
                throw new IllegalStateException("Invalid War lender identity");
        }
    }
    private final WarBattleController controller;
    private final Map<Long,Loan> records = new LinkedHashMap<>();
    private long nextId=1;
    private String sourceToken;
    private int sourceOwner;
    private boolean returning;
    private transient boolean draining;
    public WarEquipmentLoans(WarBattleController controller) {
        if(controller==null) throw new IllegalArgumentException("Missing controller");
        this.controller=controller;
    }
    public static Slot[] slots(HeroClass type) {
        switch(type) {
            case WARRIOR:return new Slot[]{Slot.WEAPON,Slot.ARMOR};
            case MAGE:return new Slot[]{Slot.WAND};
            case ROGUE:return new Slot[]{Slot.WEAPON};
            case HUNTRESS:return new Slot[]{Slot.MISSILE};
            default:return new Slot[0];
        }
    }
    public static boolean accepts(HeroClass type, Slot slot, Item item) {
        if (type == null || slot == null || item instanceof SpiritBow || item instanceof Tatteki
                || item instanceof RitualDagger) return false;
        switch (slot) {
            case WEAPON: return (type == HeroClass.WARRIOR || type == HeroClass.ROGUE) && item instanceof MeleeWeapon;
            case ARMOR: return type == HeroClass.WARRIOR && item instanceof Armor;
            case WAND: return type == HeroClass.MAGE && item instanceof Wand;
            case MISSILE: return type == HeroClass.HUNTRESS && item instanceof MissileWeapon;
            default: return false;
        }
    }
    private PrimordialHero unit(int id) {
        if(Dungeon.level!=null && Dungeon.level.mobs!=null)
            for(Mob mob:Dungeon.level.mobs.toArray(new Mob[0]))
                if(mob.id()==id && mob instanceof PrimordialHero) return (PrimordialHero)mob;
        return null;
    }
    private boolean sameSource() {
        return sourceToken==null || (sourceToken.equals(controller.encounterToken()) && sourceOwner==controller.ownerId());
    }
    private Rejection configuration(int unitId) {
        Phase phase=controller.phase(); int wave=controller.waveIndex();
        if(returning || !(phase==Phase.PREPARATION && wave==0 || phase==Phase.WAVE_BREAK && (wave==1||wave==2))) return Rejection.PHASE;
        return sameSource() && controller.controls(unit(unitId))?null:Rejection.SOURCE;
    }
    private boolean permitted(Hero requester) {
        return requester != null && (CoopParty.active()==null ? requester==Dungeon.hero : controller.canCommand(requester));
    }
    private Hero lender(Loan loan) {
        CoopParty party=CoopParty.active();
        if(party==null) return loan.lenderSeat<0 ? Dungeon.hero : null;
        if(loan.lenderSeat<0 || loan.lenderSeat>1) return null;
        Hero hero=party.heroes()[loan.lenderSeat];
        return hero.id()==loan.lenderId?hero:null;
    }
    /** Saved physical objects must be disjoint from either real backpack. Validate before any cleanup return. */
    public void validateRestoredCustody() {
        CoopParty party=CoopParty.active();
        if(party==null) return;
        if(!sameSource() || !records.isEmpty() && sourceToken==null) throw new LoanFailure(Rejection.SOURCE);
        java.util.Set<Item> custody=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Item,Boolean>());
        for(Loan loan:records.values()) {
            if(lender(loan)==null) throw new LoanFailure(Rejection.OWNERSHIP);
            if(loan.state==State.HELD && (loan.item==null || loan.item.quantity()<=0
                    || party.ownerOf(loan.item)!=null || !custody.add(loan.item))) throw new LoanFailure(Rejection.INVALIDATED);
        }
    }
    public boolean canPrepare(Hero requester,int unitId) { return permitted(requester) && configuration(unitId)==null; }
    public boolean canPrepare(int unitId) { return CoopParty.active()==null && canPrepare(Dungeon.hero,unitId); }
    public boolean canConfigure(Hero requester,int unitId) {
        return canPrepare(requester,unitId) && slots(unit(unitId).heroClass()).length != 0;
    }
    public boolean canConfigure(int unitId) { return CoopParty.active()==null && canConfigure(Dungeon.hero,unitId); }
    private boolean owned(Item item,Hero hero) {
        return item!=null && (hero.belongings.backpack.contains(item) || hero.belongings.weapon==item
                || hero.belongings.secondWep==item || hero.belongings.armor==item);
    }
    public Rejection rejection(int unitId, Slot slot, Item item, int quantity) {
        return CoopParty.active()==null?rejection(Dungeon.hero,unitId,slot,item,quantity):Rejection.OWNERSHIP;
    }
    public Rejection rejection(Hero hero,int unitId,Slot slot,Item item,int quantity) {
        if(!permitted(hero)) return Rejection.OWNERSHIP;
        Rejection invalid=configuration(unitId); if(invalid!=null) return invalid;
        CoopParty party=CoopParty.active();
        if(!owned(item,hero) || party!=null && (party.ownerOf(item)!=hero || item.whaleOwner()!=0 || item.isExtractionRaidLoot())) return Rejection.OWNERSHIP;
        PrimordialHero unit=unit(unitId);
        if(!accepts(unit.heroClass(),slot,item)) return Rejection.SLOT;
        if(loanFor(unitId,slot)!=null) return Rejection.OCCUPIED;
        if(!item.cursedKnown || !item.isIdentified()) return Rejection.UNKNOWN;
        if(item.cursed) return Rejection.CURSED;
        if(quantity<=0 || quantity>item.quantity() || quantity<item.quantity()&&!item.stackable) return Rejection.QUANTITY;
        if(item==hero.belongings.armor && ((Armor)item).isPermanentlyBound()) return Rejection.BOUND;
        if(item instanceof MissileWeapon && !MissileWeapon.UpgradedSetTracker.custodyReturnValid(hero,(MissileWeapon)item)) return Rejection.INVALIDATED;
        if(party!=null) {
            // Reserve a real return slot for each held item; never spill a private loan on shared ground.
            int required=1;
            for(Loan loan:records.values()) if(loan.state==State.HELD && lender(loan)==hero) required++;
            if(hero.belongings.backpack.capacity()-hero.belongings.backpack.items.size()<required) return Rejection.NO_DESTINATION;
        }
        return null;
    }
    public long lend(int unitId, Slot slot, Item item) { return lend(unitId,slot,item,item==null?0:item.quantity()); }
    public long lend(int unitId, Slot slot, Item item, int quantity) {
        if(CoopParty.active()!=null) throw new LoanFailure(Rejection.OWNERSHIP);
        return lend(Dungeon.hero,unitId,slot,item,quantity);
    }
    public long lend(Hero hero,int unitId,Slot slot,Item item) { return lend(hero,unitId,slot,item,item==null?0:item.quantity()); }
    public long lend(Hero hero,int unitId,Slot slot,Item item,int quantity) {
        Rejection invalid=rejection(hero,unitId,slot,item,quantity); if(invalid!=null) throw new LoanFailure(invalid);
        if(nextId==Long.MAX_VALUE) throw new IllegalStateException("Loan identity exhausted");
        Item transferred;
        if(quantity<item.quantity()) {
            transferred=item instanceof MissileWeapon?((MissileWeapon)item).splitForTransfer(quantity):item.split(quantity);
            if(transferred==null) throw new LoanFailure(Rejection.QUANTITY);
            item.updateQuickslot();
        } else {
            boolean worn=hero.belongings.weapon==item || hero.belongings.secondWep==item || hero.belongings.armor==item;
            if(worn) {
                if(!(item instanceof EquipableItem) || !((EquipableItem)item).doUnequipForTransformation(hero))
                    throw new LoanFailure(Rejection.BOUND);
                transferred=item;
            } else transferred=item.detachAll(hero.belongings.backpack);
        }
        Loan loan=new Loan(); loan.id=nextId++; loan.unitId=unitId; loan.slot=slot; loan.item=transferred;
        CoopParty party=CoopParty.active();
        if(party!=null) { loan.lenderSeat=party.slotOf(hero); loan.lenderId=hero.id(); }
        if(transferred==null || party!=null && party.ownerOf(transferred)!=null)
            throw new IllegalStateException("War transfer did not detach physical item");
        records.put(loan.id,loan); sourceToken=controller.encounterToken(); sourceOwner=controller.ownerId();
        return loan.id;
    }
    public boolean takeBack(long loanId) {
        return CoopParty.active()==null && takeBack(Dungeon.hero,loanId);
    }
    public boolean takeBack(Hero requester,long loanId) {
        Loan loan=records.get(loanId); if(loan==null || loan.state==State.RETURNED || !permitted(requester) || lender(loan)!=requester) return false;
        Rejection invalid=configuration(loan.unitId); if(invalid!=null) throw new LoanFailure(invalid);
        giveBack(loan,false); drainRemovedCarriers(); return true;
    }
    /** A native collect/drop has not yet committed its loan record. */
    public boolean returnInProgress() { return returning; }
    private void giveBack(Loan loan,boolean automatic) {
        if(loan.state==State.RETURNED || returning) return;
        if(!sameSource()) throw new LoanFailure(Rejection.SOURCE);
        Hero hero=lender(loan); Item item=loan.item;
        CoopParty party=CoopParty.active();
        if(party!=null && item!=null && party.ownerOf(item)!=null) throw new LoanFailure(Rejection.INVALIDATED);
        if(hero==null || hero.belongings==null || item==null) throw new LoanFailure(Rejection.NO_DESTINATION);
        if(item instanceof MissileWeapon && !MissileWeapon.UpgradedSetTracker.custodyReturnValid(hero,(MissileWeapon)item))
            throw new LoanFailure(Rejection.INVALIDATED);
        // Snapshot the actual carriers before native transfer callbacks can change graph membership.
        List<Char> characters=WarMissileAdapter.sourceGraph(Dungeon.level,unit(loan.unitId));
        returning=true;
        try {
            if(!item.collect(hero.belongings.backpack)) {
                if(party!=null) {
                    // A manual failed request remains in the native loan. Automatic retirement must
                    // not block a wave or floor leave, and must never leak private equipment on the ground.
                    if(!automatic) throw new LoanFailure(Rejection.NO_DESTINATION);
                    party.retainWarReturn(controller,loan,hero);
                } else {
                    if(Dungeon.level==null || hero.pos<0 || hero.pos>=Dungeon.level.length()
                            || Dungeon.level.heaps==null || Dungeon.level.pit[hero.pos]) throw new LoanFailure(Rejection.NO_DESTINATION);
                    Heap returned = Dungeon.level.drop(item, hero.pos);
                    if (item instanceof Wand && controller.protectsHero()
                            && returned != null && returned.items.contains(item)) {
                        ((Wand) item).markWarChargeReturn(controller.encounterToken());
                    }
                }
            }
            loan.state=State.RETURNED; loan.item=null;
            WarMissileAdapter.retireLoan(sourceOwner,sourceToken,loan.unitId,loan.id,characters);
        } finally { returning=false; }
    }
    public void returnForUnit(int unitId) {
        if(returning) return;
        for(Loan loan:records.values().toArray(new Loan[0])) if(loan.unitId==unitId) giveBack(loan,true);
        drainRemovedCarriers();
    }
    public void returnAll(ReturnReason reason) {
        if(reason==null) throw new IllegalArgumentException("Missing return reason");
        if(returning) return;
        for(Loan loan:records.values().toArray(new Loan[0])) giveBack(loan,true);
        drainRemovedCarriers();
    }
    /** Saved loans from before the narrower slots never supply combat equipment. Return them if safe. */
    public void returnIncompatible() {
        if (returning || !sameSource()) return;
        for (Loan loan : records.values().toArray(new Loan[0])) {
            if (loan.state != State.HELD) continue;
            PrimordialHero holder = unit(loan.unitId);
            if (holder == null || !controller.controls(holder) || accepts(holder.heroClass(), loan.slot, loan.item))
                continue;
            try {
                giveBack(loan,true);
            } catch (LoanFailure failure) {
                // Leave the real item in custody if native return cannot commit.
                if (failure.reason != Rejection.NO_DESTINATION && failure.reason != Rejection.INVALIDATED)
                    throw failure;
            }
        }
        drainRemovedCarriers();
    }
    /** Successful outer boundaries finish every real same-book removal carrier, not only this loan's unit. */
    private void drainRemovedCarriers() {
        if(returning || draining || !sameSource() || Dungeon.level==null || Dungeon.level.mobs==null) return;
        draining=true;
        try {
            boolean progressed;
            do {
                progressed=false;
                for(Mob mob:Dungeon.level.mobs.toArray(new Mob[0])) if(mob instanceof PrimordialHero) {
                    PrimordialHero carrier=(PrimordialHero)mob;
                    WarOwned source=carrier.buff(WarOwned.class);
                    if(source!=null && source.role()==WarOwned.Role.PRIMORDIAL
                            && source.belongsTo(controller.ownerId(),controller.encounterToken()))
                        progressed=carrier.retryRemoval(this) || progressed;
                }
            } while(progressed);
        } finally { draining=false; }
    }
    public Loan loan(long loanId) { return records.get(loanId); }
    public Loan loanFor(int unitId, Slot slot) {
        for(Loan loan:records.values()) if(loan.unitId==unitId && loan.slot==slot && loan.state==State.HELD) return loan;
        return null;
    }
    public void storeInBundle(Bundle bundle) {
        bundle.put("next",nextId); bundle.put("owner",sourceOwner);
        if(sourceToken!=null) bundle.put("token",sourceToken);
        bundle.put("records",records.values());
    }
    public void restoreFromBundle(Bundle bundle) {
        records.clear(); nextId=Math.max(1,bundle.getLong("next")); sourceOwner=bundle.getInt("owner");
        sourceToken=bundle.contains("token")?bundle.getString("token"):null;
        for(Bundlable value:bundle.getCollection("records")) {
            Loan loan=(Loan)value;
            if(loan.id<=0 || loan.id==Long.MAX_VALUE || loan.unitId<=0 || loan.slot==null || loan.state==null
                    || records.put(loan.id,loan)!=null) throw new IllegalStateException("Invalid War loan record");
            nextId=Math.max(nextId,loan.id+1);
        }
        returning=false; draining=false;
    }
}

