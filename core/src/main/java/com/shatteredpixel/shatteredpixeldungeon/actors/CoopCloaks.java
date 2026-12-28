package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;

final class CoopCloaks {
    private CoopCloaks(){}
    static CloakOfShadows find(CoopParty p,Hero h,int handle){
        for(Item item:h.belongings)if(item instanceof CloakOfShadows&&item.whaleOwner()==0&&!item.isExtractionRaidLoot()
                &&item.quantity()==1&&p.itemAccess().inventoryHandle(item,h,p.slotOf(h))==handle)return (CloakOfShadows)item;
        return null;
    }
    static boolean canToggle(CoopParty p,Hero h,int handle){
        CloakOfShadows c=find(p,h,handle);return c!=null&&c.coopCloakAllowed(h);
    }
    static boolean toggle(CoopParty p,Hero h,int handle){
        CloakOfShadows c=find(p,h,handle);return c!=null&&c.toggleForCoop(h);
    }
}
