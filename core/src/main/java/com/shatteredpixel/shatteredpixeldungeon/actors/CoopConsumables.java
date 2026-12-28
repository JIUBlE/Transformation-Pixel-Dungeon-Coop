package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.UnstableSpellbook;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** A committed use of one physical source and, for targeted scrolls, one
 * observed inventory target. No local GUI selectors run in the authority. */
final class CoopConsumables {
    private static boolean portable(Hero h,Item item) {
        return item!=null&&item.quantity()>0&&item.whaleOwner()==0&&!item.isExtractionRaidLoot()
                &&!h.belongings.lostInventory()&&h.belongings.contains(item);
    }
    static boolean canDrink(Hero h,Item item) {
        return portable(h,item)&&h.belongings.backpack.contains(item)
                &&item instanceof Potion&&((Potion)item).regularCoopPotion()&&!WarCommander.protects(h);
    }
    static boolean canRead(Hero h,Item item) {
        if(!portable(h,item)||!h.belongings.backpack.contains(item)||!(item instanceof Scroll)
                ||!((Scroll)item).knownTargetScrollForCoop()||WarCommander.protects(h)
                ||h.buff(MagicImmune.class)!=null||h.buff(Blindness.class)!=null)return false;
        UnstableSpellbook.bookRecharge book=h.buff(UnstableSpellbook.bookRecharge.class);
        return book==null||!book.isCursed();
    }
    static boolean upgradeTarget(Hero h,Item item) {
        return portable(h,item)&&CoopEquipment.upgradeTarget(h,item);
    }
    static boolean identifyTarget(Hero h,Item item) {
        return portable(h,item)&&!item.isIdentified();
    }
    private static Item find(CoopParty p,Hero h,int handle) {
        if(handle<=0)return null;
        for(Item item:h.belongings)if(p.itemAccess().inventoryHandle(item,h,p.slotOf(h))==handle)return item;
        return null;
    }
    static boolean canUse(CoopParty p,Hero h,Kind kind,int source,int target) {
        Item from=find(p,h,source);
        if(kind==Kind.DRINK_POTION)return target==0&&canDrink(h,from);
        if(kind!=Kind.READ_TARGET_SCROLL||!canRead(h,from)||source==target)return false;
        Item to=find(p,h,target);
        return from instanceof ScrollOfUpgrade?upgradeTarget(h,to):identifyTarget(h,to);
    }
    static boolean execute(CoopParty p,Hero h,Kind kind,int source,int target) {
        if(!Actor.isCurrentActor(h)||!canUse(p,h,kind,source,target))return false;
        Item from=find(p,h,source);
        if(kind==Kind.DRINK_POTION){
            if(!((Potion)from).drinkForCoop(h))return false;
        } else {
            Item to=find(p,h,target);
            // Validation precedes consumption. Only one unit is removed, even if several stack.
            Scroll used=(Scroll)from.detach(h.belongings.backpack);
            if(used==null)return false;
            if(used instanceof ScrollOfUpgrade){
                used.readAnimation(h);
                if(((ScrollOfUpgrade)used).upgradeItem(h,to)!=to)
                    throw new IllegalStateException("Unsupported replacement upgrade");
            } else {
                ScrollOfIdentify.IDItem(to);
                used.readAnimation(h);
            }
            p.itemAccess().invalidate(to);
        }
        p.itemAccess().invalidate(from);
        return true;
    }
}
