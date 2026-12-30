package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;

/** Authority-only selection of the original equipped melee weapon, never a client-selected type. */
final class CoopMeleeAbilities {
    private CoopMeleeAbilities(){}
    private static MeleeWeapon find(CoopParty p,Hero h,int handle){
        if(handle<=0)return null;
        Item item=h.belongings.weapon();
        if(item instanceof MeleeWeapon&&p.ownerOf(item)==h&&p.itemAccess().inventoryHandle(item,h,p.slotOf(h))==handle)
            return (MeleeWeapon)item;
        if(h.heroClass==com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.DUELIST
                &&h.subClass==com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.CHAMPION){
            item=h.belongings.secondWep();
            if(item instanceof MeleeWeapon&&p.ownerOf(item)==h&&p.itemAccess().inventoryHandle(item,h,p.slotOf(h))==handle)
                return (MeleeWeapon)item;
        }
        return null;
    }
    private static RingOfForce stanceRing(CoopParty p,Hero h,int handle){
        if(handle<=0)return null;
        for(int slot=CoopEquipment.RING;slot<=CoopEquipment.ARTIFACT;slot++){
            Item item=CoopEquipment.at(h,slot);
            if(item instanceof RingOfForce&&p.itemAccess().inventoryHandle(item,h,p.slotOf(h))==handle
                    &&((RingOfForce)item).coopCanToggle(h))return (RingOfForce)item;
        }
        return null;
    }
    static boolean canUse(CoopParty p,Hero h,int handle,int cell){
        if(cell==h.pos&&stanceRing(p,h,handle)!=null)return true;
        MeleeWeapon weapon=find(p,h,handle);
        return weapon!=null&&weapon.coopCanUseAbility(h,cell);
    }
    static boolean use(CoopParty p,Hero h,int handle,int cell){
        if(cell==h.pos){
            RingOfForce ring=stanceRing(p,h,handle);
            if(ring!=null)return ring.toggleForCoop(h);
        }
        MeleeWeapon weapon=find(p,h,handle);
        return weapon!=null&&weapon.useAbilityForCoop(h,cell);
    }
}
