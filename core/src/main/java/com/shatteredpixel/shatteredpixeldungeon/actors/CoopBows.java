package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;

/** Only the actual owned physical bow can perform a native ranged action. */
final class CoopBows {
    private CoopBows(){}
    private static SpiritBow find(CoopParty party,Hero owner,int handle){
        if(handle<=0||owner.belongings.lostInventory())return null;
        for(Item item:owner.belongings){
            if(!(item instanceof SpiritBow)||item.whaleOwner()!=0||item.isExtractionRaidLoot()||item.quantity()!=1)continue;
            if(party.itemAccess().inventoryHandle(item,owner,party.slotOf(owner))==handle)return (SpiritBow)item;
        }
        return null;
    }
    static boolean canShoot(CoopParty party,Hero owner,int handle,int cell){
        SpiritBow bow=find(party,owner,handle);
        return bow!=null&&bow.coopCanShoot(owner,cell);
    }
    static boolean shoot(CoopParty party,Hero owner,int handle,int cell){
        SpiritBow bow=find(party,owner,handle);
        return bow!=null&&bow.shootForCoop(owner,cell);
    }
}
