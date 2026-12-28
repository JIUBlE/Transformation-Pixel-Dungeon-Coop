package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;

/** Maps a private inventory handle to the actual owned wand, including a staff's embedded wand. */
final class CoopWands {
    private CoopWands() {}
    static Wand wand(Item item) {
        return item instanceof Wand ? (Wand)item : item instanceof MagesStaff ? ((MagesStaff)item).wand() : null;
    }
    private static Wand find(CoopParty party,Hero owner,int handle) {
        if(handle<=0 || owner.belongings.lostInventory())return null;
        for(Item item:owner.belongings) {
            if(item.whaleOwner()!=0||item.isExtractionRaidLoot()||item.quantity()!=1)continue;
            if(party.itemAccess().inventoryHandle(item,owner,party.slotOf(owner))==handle)return wand(item);
        }
        return null;
    }
    static boolean canZap(CoopParty party,Hero owner,int handle,int cell) {
        Wand wand=find(party,owner,handle);
        return wand!=null&&wand.coopCanZap(owner,cell);
    }
    static boolean zap(CoopParty party,Hero owner,int handle,int cell) {
        Wand wand=find(party,owner,handle);
        return wand!=null&&wand.castForCoop(owner,cell);
    }
}
