package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Shuriken_Box;

/** Only the actual owned physical bow can perform a native ranged action. */
final class CoopBows {
    private CoopBows(){}
    private static SpiritBow find(CoopParty party,Hero owner,int handle){
        if(handle<=0)return null;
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
    private static Tatteki findTatteki(CoopParty party,Hero owner,int handle){
        if(handle<=0||!(owner.belongings.secondWep() instanceof Tatteki))return null;
        Tatteki gun=(Tatteki)owner.belongings.secondWep();
        return party.itemAccess().inventoryHandle(gun,owner,party.slotOf(owner))==handle?gun:null;
    }
    static boolean canShootTatteki(CoopParty p,Hero h,int handle,int cell){
        Tatteki gun=findTatteki(p,h,handle);return gun!=null&&gun.coopCanShoot(h,cell);
    }
    static boolean shootTatteki(CoopParty p,Hero h,int handle,int cell){
        Tatteki gun=findTatteki(p,h,handle);return gun!=null&&gun.shootForCoop(h,cell);
    }
    private static Shuriken_Box findBox(CoopParty party,Hero owner,int handle){
        if(handle<=0)return null;
        for(Item item:owner.belongings){
            if(item.getClass()!=Shuriken_Box.class||!owner.belongings.contains(item)
                    ||owner.belongings.lostInventory()&&!item.keptThroughLostInventory(owner)
                    ||item.whaleOwner()!=0||item.isExtractionRaidLoot()||item.quantity()!=1)continue;
            if(party.itemAccess().inventoryHandle(item,owner,party.slotOf(owner))==handle)return (Shuriken_Box)item;
        }
        return null;
    }
    static boolean canThrowShuriken(CoopParty p,Hero owner,int handle,int cell){
        Shuriken_Box box=findBox(p,owner,handle);
        return box!=null&&box.coopCanThrow(owner,cell);
    }
    static boolean throwShuriken(CoopParty p,Hero owner,int handle,int cell){
        Shuriken_Box box=findBox(p,owner,handle);
        if(box==null||!box.throwForCoop(owner,cell))return false;
        p.itemAccess().invalidate(box);return true;
    }
}
