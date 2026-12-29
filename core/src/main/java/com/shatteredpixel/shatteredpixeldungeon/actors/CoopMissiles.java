package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;

/** Physical, recipient-private native missile handles. */
final class CoopMissiles {
    private CoopMissiles(){}
    private static MissileWeapon find(CoopParty p,Hero h,int handle){
        if(handle<=0)return null;
        for(Item item:h.belongings.backpack)if(item instanceof MissileWeapon
                &&p.itemAccess().inventoryHandle(item,h,p.slotOf(h))==handle)return (MissileWeapon)item;
        return null;
    }
    static boolean canThrow(CoopParty p,Hero h,int handle,int cell){
        MissileWeapon missile=find(p,h,handle);
        return missile!=null&&missile.coopCanThrow(h,cell);
    }
    static boolean throwItem(CoopParty p,Hero h,int handle,int cell){
        MissileWeapon missile=find(p,h,handle);
        return missile!=null&&missile.throwForCoop(h,cell);
    }
    private static Bomb findBomb(CoopParty p,Hero h,int handle){
        if(handle<=0)return null;
        for(Item item:h.belongings.backpack)if(item.getClass()==Bomb.class
                &&p.itemAccess().inventoryHandle(item,h,p.slotOf(h))==handle)return (Bomb)item;
        return null;
    }
    static boolean canThrowBomb(CoopParty p,Hero h,int handle,int cell){
        Bomb bomb=findBomb(p,h,handle);return bomb!=null&&bomb.coopCanThrow(h,cell);
    }
    static boolean throwBomb(CoopParty p,Hero h,int handle,int cell){
        Bomb bomb=findBomb(p,h,handle);return bomb!=null&&bomb.throwForCoop(h,cell);
    }
}
