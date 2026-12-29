package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Honeypot;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Authority-only owner actions for the native pot/bee family. Wild bees
 * retain native hostile AI; they are not automatically tamed player summons. */
final class CoopHoney {
    private CoopHoney(){}
    static boolean shatterAllowed(Hero h,Item item){return Honeypot.canShatterForCoop(h,item,h.pos);}
    static boolean throwAllowed(Hero h,Item item){
        return Honeypot.coopPotOwned(h,item)&&(item.getClass()==Honeypot.class||item.getClass()==Honeypot.ShatteredPot.class);
    }
    static boolean eatAllowed(Hero h,Item item){return Honeypot.canEatPotForCoop(h,item);}
    static boolean canUse(CoopParty party,Hero h,Kind kind,Item item,int arg){
        if(party==null||!party.canTrade(h)||item==null)return false;
        if(kind==Kind.HONEY_SHATTER)return arg==0&&shatterAllowed(h,item);
        if(kind==Kind.HONEY_EAT)return arg==0&&eatAllowed(h,item);
        return kind==Kind.HONEY_THROW&&throwAllowed(h,item)&&Honeypot.canThrowForCoop(h,item,arg);
    }
    static boolean execute(CoopParty party,Hero h,Kind kind,Item item,int arg){
        if(!Actor.isCurrentActor(h)||!canUse(party,h,kind,item,arg))return false;
        boolean ok=kind==Kind.HONEY_SHATTER?Honeypot.shatterInHandForCoop(h,item)
                :kind==Kind.HONEY_EAT?Honeypot.eatPotForCoop(h,item):Honeypot.throwPotForCoop(h,item,arg);
        if(ok)party.itemAccess().invalidate(item);
        return ok;
    }
}
