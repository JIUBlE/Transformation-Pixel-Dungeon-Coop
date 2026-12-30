package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.*;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.*;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CapeOfThorns;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.*;

/** Native equipment actions with an explicit, server-validated slot. Special
 * equipment that opens a local modal or has an unaudited lifecycle fails closed. */
final class CoopEquipment {
    static final int PRIMARY=1, SECONDARY=2, ARMOR=3, RING=4, MISC=5, ARTIFACT=6;

    static Item at(Hero h,int slot) {
        switch(slot) {
            case PRIMARY: return h.belongings.weapon;
            case SECONDARY: return h.belongings.secondWep;
            case ARMOR: return h.belongings.armor;
            case RING: return h.belongings.ring;
            case MISC: return h.belongings.misc;
            case ARTIFACT: return h.belongings.artifact;
            default: return null;
        }
    }
    static int slot(Hero h,Item item) {
        if(item!=null)for(int i=1;i<=6;i++)if(at(h,i)==item)return i;
        return 0;
    }
    private static boolean ordinary(Item item) {
        return item!=null&&item.quantity()==1&&item.whaleOwner()==0&&!item.isExtractionRaidLoot()
                &&!Challenges.isItemBlocked(item);
    }
    static boolean weapon(Item item) {
        if(!(item instanceof MeleeWeapon))return false;
        try {
            Class<?> c=item.getClass();
            Class<?> activation=c.getMethod("activate",Char.class).getDeclaringClass();
            return c.getMethod("doEquip",Hero.class).getDeclaringClass()==KindOfWeapon.class
                    &&c.getMethod("doUnequip",Hero.class,boolean.class,boolean.class).getDeclaringClass()==KindOfWeapon.class
                    &&c.getMethod("equipSecondary",Hero.class).getDeclaringClass()==KindOfWeapon.class
                    &&(activation==MeleeWeapon.class||activation==MagesStaff.class);
        } catch(ReflectiveOperationException e) {return false;}
    }
    static boolean armor(Item item) {
        if(item==null)return false;
        Class<?> c=item.getClass();
        return c==ClothArmor.class||c==LeatherArmor.class||c==MailArmor.class||c==ScaleArmor.class||c==PlateArmor.class;
    }
    private static boolean ring(Item item) {
        if(item==null)return false;
        Class<?> c=item.getClass();
        return c==RingOfHaste.class||c==RingOfFuror.class||c==RingOfMight.class||c==RingOfAccuracy.class
                ||c==RingOfEvasion.class||c==RingOfTenacity.class||c==RingOfElements.class||c==RingOfEnergy.class||c==RingOfSharpshooting.class
                ||c==RingOfArcana.class||c==RingOfForce.class||c==RingOfWealth.class||c==RingOfKing.class;
    }
    static boolean classArmorTransferTarget(Hero h,Item item){
        if(h.belongings.lostInventory()||!ordinary(item)||!armor(item)||slot(h,item)!=0
                ||!h.belongings.backpack.contains(item)||!(h.belongings.armor instanceof ClassArmor)
                ||h.belongings.armor.isPermanentlyBound()
                ||h.belongings.armor instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.SlimeGirlArmor)return false;
        Armor source=(Armor)item;
        Armor current=h.belongings.armor;
        return !source.isPermanentlyBound()&&(source.checkSeal()==null||current.checkSeal()==null);
    }
    static boolean stoneEnchantTarget(CoopParty party,Hero h,Item item){
        return !h.belongings.lostInventory()&&ordinary(item)&&h.belongings.contains(item)
                &&party.ownerOf(item)==h&&(weapon(item)||armor(item))
                &&com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfEnchantment.enchantable(item);
    }
    static String stoneEnchantDetails(CoopParty party,Hero h,Item item){
        if(!stoneEnchantTarget(party,h,item)||!item.isIdentified())return "";
        if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon){
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon weapon=
                    (com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon)item;
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment e=weapon.enchantment;
            if(e instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal){
                // The native item inspection shows a condition bucket, not
                // internal numeric durability. This is the existing
                // identified, exact-owner inventory detail only.
                return e.name()+"\n\n"+com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(
                        com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal.class,
                        com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal.conditionKey(weapon));
            }
            return e==null?"":e.name();
        }
        Armor.Glyph g=((Armor)item).glyph;
        return g==null?"":g.name();
    }
    static boolean upgradeTarget(Hero h,Item item) {
        if(!ordinary(item)||!item.isUpgradable()||!h.belongings.contains(item))return false;
        if(weapon(item)||armor(item)||ring(item)||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor&&h.belongings.armor==item)return true;
        if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand) {
            try {
                return item.getClass().getMethod("upgrade").getDeclaringClass()
                        ==com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand.class;
            } catch(ReflectiveOperationException e) {return false;}
        }
        return false;
    }
    static boolean canUnequip(Hero h,Item item) {
        return h.belongings.contains(item)&&ordinary(item)&&slot(h,item)!=0
                &&(!h.belongings.lostInventory()||h.belongings.backpack.canHold(item)
                &&(weapon(item)||armor(item)||ring(item)))
                &&(weapon(item)||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki||armor(item)&&!((Armor)item).isPermanentlyBound()||ring(item)||Artifact.coopEquipmentSupported(item))
                &&(!item.cursed||h.buff(MagicImmune.class)!=null);
    }
    private static boolean chalice(Item item){return item!=null&&item.getClass()==ChaliceOfBlood.class;}
    private static boolean canReplace(Hero h,Item item,int slot) {
        Item old=at(h,slot);
        if(old==null)return true;
        if(!canUnequip(h,old))return false;
        if(item instanceof Ring && !(old instanceof Ring))return false;
        if(Artifact.coopEquipmentSupported(item)&&!Artifact.coopEquipmentSupported(old))return false;
        return true;
    }
    /** Bits 0–5 are native slots; bits 6–7 are explicit armor transfer choices.
     * Never reveal a hidden curse/glyph via the availability of those choices. */
    static int mask(Hero h,Item item) {
        if(!h.belongings.contains(item)||!ordinary(item)||slot(h,item)!=0||!h.belongings.backpack.contains(item)
                ||h.belongings.lostInventory()&&!(weapon(item)||armor(item)||ring(item))
                ||item instanceof RingOfKing&&h.heroClass!=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.PRINCESS)return 0;
        int m=0;
        if(item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki.class){
            if(h.subClass==HeroSubClass.TATTEKI_NINJA&&canReplace(h,item,SECONDARY)
                    &&(at(h,SECONDARY)!=null||h.belongings.backpack.canReserveSecondaryWeaponSlot(item)))m|=1<<(SECONDARY-1);
        }else if(weapon(item)) {
            if(canReplace(h,item,PRIMARY))m|=1<<(PRIMARY-1);
            if(h.subClass.is(HeroSubClass.CHAMPION)&&canReplace(h,item,SECONDARY)
                    &&(at(h,SECONDARY)!=null||h.belongings.backpack.canReserveSecondaryWeaponSlot(item)))m|=1<<(SECONDARY-1);
        }else if(armor(item)&&canReplace(h,item,ARMOR)){
            m|=1<<(ARMOR-1);
            Armor old=h.belongings.armor;
            if(((Armor)item).checkSeal()==null&&old!=null&&old.checkSeal()!=null){
                m|=1<<(ARMOR_TRANSFER_SEAL-1);
                m|=1<<(ARMOR_KEEP_NEW_GLYPH-1);
            }
        }else if(Artifact.coopEquipmentSupported(item)){
            // Keep native same-type restriction; only reviewed gear can be replaced.
            Item dedicated=at(h,ARTIFACT),misc=at(h,MISC);
            if((dedicated==null||dedicated.getClass()!=item.getClass())&&(misc==null||misc.getClass()!=item.getClass())){
                if(canReplace(h,item,ARTIFACT))m|=1<<(ARTIFACT-1);
                if(canReplace(h,item,MISC))m|=1<<(MISC-1);
            }
        }else if(ring(item)) {
            if(canReplace(h,item,RING))m|=1<<(RING-1);
            if(canReplace(h,item,MISC))m|=1<<(MISC-1);
            if(h.pointsInTalent(Talent.MORE_RING)>(item instanceof RingOfKing?0:1)&&canReplace(h,item,ARTIFACT))m|=1<<(ARTIFACT-1);
        }
        return m;
    }
    /** The original already audited physical gear operations, with a
     * narrower mine-only capability. No class armor, secondary weapon,
     * seal transfer, special accessory slot or artifact activation. */
    private static boolean miningGear(Item item) {
        return item!=null&&(weapon(item)||armor(item)||ring(item));
    }
    private static final int MINING_SLOTS=(1<<(PRIMARY-1))|(1<<(ARMOR-1))|(1<<(RING-1))|(1<<(MISC-1));
    static int miningMask(CoopParty p,Hero h,Item item) {
        if(!p.miningUtilityOwner(h)||!miningGear(item))return 0;
        int m=mask(h,item)&MINING_SLOTS;
        for(int slot=1;slot<=6;slot++){
            Item old=at(h,slot);
            if(old!=null&&!miningGear(old))m&=~(1<<(slot-1));
        }
        return m;
    }
    static boolean miningUnequipAllowed(CoopParty p,Hero h,Item item) {
        int slot=slot(h,item);
        return p.miningUtilityOwner(h)&&miningGear(item)&&slot>0
                &&(MINING_SLOTS&(1<<(slot-1)))!=0&&canUnequip(h,item);
    }
    static com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty hornCandidate(CoopParty p,Hero h,int handle,boolean feed){
        if(handle<=0)return null;
        for(Item item:h.belongings)if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty
                &&item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty.class
                &&p.itemAccess().inventoryHandle(item,h,p.slotOf(h))==handle){
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty horn=(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty)item;
            return (feed?horn.coopFeedAllowed(h):horn.coopEatAllowed(h))?horn:null;
        }
        return null;
    }
    static TimekeepersHourglass hourglassCandidate(CoopParty p,Hero h,int handle,boolean stop){
        if(handle<=0)return null;
        for(Item item:h.belongings)if(item.getClass()==TimekeepersHourglass.class&&p.itemAccess().inventoryHandle(item,h,p.slotOf(h))==handle){
            TimekeepersHourglass glass=(TimekeepersHourglass)item;
            return (stop?glass.coopStopAllowed(h):glass.coopFreezeAllowed(h))?glass:null;
        }
        return null;
    }
    static TimekeepersHourglass stasisCandidate(CoopParty p,Hero h,int handle){
        if(handle<=0)return null;
        for(Item item:h.belongings)if(item.getClass()==TimekeepersHourglass.class&&p.itemAccess().inventoryHandle(item,h,p.slotOf(h))==handle
                &&((TimekeepersHourglass)item).coopStasisAllowed(h))return (TimekeepersHourglass)item;
        return null;
    }
    static CapeOfThorns capeCandidate(CoopParty p,Hero h,int handle){
        if(handle<=0)return null;
        for(Item item:h.belongings)if(item.getClass()==CapeOfThorns.class&&p.itemAccess().inventoryHandle(item,h,p.slotOf(h))==handle
                &&((CapeOfThorns)item).coopReleaseAllowed(h))return (CapeOfThorns)item;
        return null;
    }
    static ChaliceOfBlood prickCandidate(CoopParty p,Hero h,int handle){
        if(handle<=0)return null;
        for(Item item:h.belongings)if(chalice(item)&&p.itemAccess().inventoryHandle(item,h,p.slotOf(h))==handle
                &&((ChaliceOfBlood)item).coopPrickAllowed(h))return (ChaliceOfBlood)item;
        return null;
    }
    static Item candidate(CoopParty p,Hero h,Kind kind,int handle,int quantity) {
        if(handle<=0)return null;
        for(Item item:h.belongings)if(p.itemAccess().inventoryHandle(item,h,p.slotOf(h))==handle){
            if(kind==Kind.EQUIP_ITEM&&quantity>=1&&quantity<=ARMOR_KEEP_NEW_GLYPH&&(mask(h,item)&(1<<(quantity-1)))!=0)return item;
            if(kind==Kind.UNEQUIP_ITEM&&quantity==0&&canUnequip(h,item))return item;
            if(kind==Kind.TRANSFER_CLASS_ARMOR&&quantity>0&&p.canTransferClassArmor(h,item)
                    &&p.itemAccess().inventoryHandle(h.belongings.armor,h,p.slotOf(h))==quantity)return item;
            return null;
        }
        return null;
    }
    static boolean execute(CoopParty p,Hero h,Kind kind,int handle,int quantity) {
        Item item=candidate(p,h,kind,handle,quantity);
        if(item==null)return false;
        if(kind==Kind.TRANSFER_CLASS_ARMOR){
            ClassArmor destination=(ClassArmor)h.belongings.armor;
            if(!destination.transferFromForCoop(h,(Armor)item))return false;
            p.itemAccess().invalidate(item);
            p.itemAccess().invalidate(destination);
            return true;
        }
        int quick=h.quickSlots().getSlot(item);
        int actualSlot=quantity>=ARMOR_TRANSFER_SEAL?ARMOR:quantity;
        Item old=kind==Kind.EQUIP_ITEM?at(h,actualSlot):null;
        int oldQuick=old==null?-1:h.quickSlots().getSlot(old);
        boolean success;
        if(kind==Kind.UNEQUIP_ITEM)success=((EquipableItem)item).doUnequip(h,true);
        else if(item instanceof Armor)success=((Armor)item).doEquipForCoop(h,quantity==ARMOR_TRANSFER_SEAL?1:quantity==ARMOR_KEEP_NEW_GLYPH?2:0);
        else if(item instanceof KindofMisc)success=((KindofMisc)item).equipRingForCoop(h,quantity);
        else if(quantity==SECONDARY)success=((KindOfWeapon)item).equipSecondary(h);
        else success=((EquipableItem)item).doEquip(h);
        if(success){
            if(kind==Kind.EQUIP_ITEM){
                if(quick>=0)h.quickSlots().setSlot(quick,item);
                else if(oldQuick>=0&&item.defaultAction()!=null)h.quickSlots().setSlot(oldQuick,item);
            }
            p.itemAccess().invalidate(item);
            if(old!=null)p.itemAccess().invalidate(old);
        }
        return success;
    }
}
