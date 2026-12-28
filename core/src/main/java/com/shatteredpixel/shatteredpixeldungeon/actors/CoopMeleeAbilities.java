package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;

/** Authority-only selection of the original equipped melee weapon, never a client-selected type. */
final class CoopMeleeAbilities {
    private CoopMeleeAbilities(){}
    private static MeleeWeapon find(CoopParty p,Hero h,int handle){
        Item item=h.belongings.weapon();
        return handle>0&&item instanceof MeleeWeapon&&p.itemAccess().inventoryHandle(item,h,p.slotOf(h))==handle
                ?(MeleeWeapon)item:null;
    }
    static boolean canUse(CoopParty p,Hero h,int handle,int cell){
        MeleeWeapon weapon=find(p,h,handle);
        return weapon!=null&&weapon.coopCanUseAbility(h,cell);
    }
    static boolean use(CoopParty p,Hero h,int handle,int cell){
        MeleeWeapon weapon=find(p,h,handle);
        return weapon!=null&&weapon.useAbilityForCoop(h,cell);
    }
}
