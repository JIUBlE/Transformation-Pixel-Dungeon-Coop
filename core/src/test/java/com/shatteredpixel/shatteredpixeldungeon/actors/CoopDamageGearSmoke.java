package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.badlogic.gdx.utils.JsonReader;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.DamageGear;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.watabou.utils.Bundle;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.act;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Diagnostic fixture only: DM400 admission remains closed in production. */
public final class CoopDamageGearSmoke {
    private static float time(Hero h){return Actor.absoluteTime()+h.cooldown();}
    private static void near(float actual,float expected,String label){
        check(Math.abs(actual-expected)<.001f,label+" expected="+expected+" actual="+actual);
    }
    public static void fixture(CoopGeneratedRun r,int seat){
        CoopRogueSmoke.QuickToolSmoke.fixture(r,seat);
        for(Hero h:r.party.heroes()){
            h.HT=100;h.HP=30;
            DamageGear gear=new DamageGear();gear.identify(false);gear.quantity(2);
            check(gear.collect(h.belongings.backpack),"physical native repair stack");
            gear.setNormalDurability(41f);
        }
        r.party.refreshVision();
    }
    static DamageGear gear(Hero h){return h.belongings.getItem(DamageGear.class);}
    private static void fix(CoopGeneratedRun r,Hero h,Hero peer,DamageGear gear,int expected){
        CoopFirstShopSmoke.untilDue(r,h);
        float now=time(h),peerTime=time(peer);
        int hp=h.HP,php=peer.HP,q=gear.quantity(),handle=handle(r,h,gear);
        int peerQty=count(peer,DamageGear.class);float peerDur=gear(peer).normalDurabilityLeft();
        long commits=h.actionSpendCount(),peerCommits=peer.actionSpendCount();
        check(r.party.damageGearFixAllowed(h,gear)&&!r.party.damageGearFixAllowed(peer,gear),"private permission");
        act(r,h,Kind.FIX_DAMAGE_GEAR,handle,0,true);
        near(time(h)-now,1f,"native one-turn repair");
        near(time(peer),peerTime,"other actor not charged");
        check(h.HP==Math.min(h.HT,hp+expected)&&peer.HP==php
                &&h.actionSpendCount()==commits+1&&peer.actionSpendCount()==peerCommits,
                "only actual owner receives original native healing/one action");
        check(count(h,DamageGear.class)==q-1&&count(peer,DamageGear.class)==peerQty
                &&gear(peer).normalDurabilityLeft()==peerDur,"one physical unit, foreign stack unchanged");
        if(q>1){
            check(h.belongings.backpack.contains(gear),"remaining physical stack");
            near(gear.normalDurabilityLeft(),100f,"native remaining stack durability reset");
            Bundle state=new Bundle();gear.storeInBundle(state);
            DamageGear restored=new DamageGear();restored.restoreFromBundle(state);
            check(restored.quantity()==q-1,"native item state stores consumed quantity");
            near(restored.normalDurabilityLeft(),100f,"native item state stores reset durability");
        }else check(!h.belongings.backpack.contains(gear),"last physical item gone");
        for(int seat=0;seat<2;seat++){
            CoopWorldJournal.Frame f=r.driver.journal().snapshot(seat);
            check(f.event.kind==Kind.FIX_DAMAGE_GEAR&&f.event.targetId==-1&&f.event.targetCell==-1,"private handle never disclosed as target");
            CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(f,true,-1)),seat);
        }
        act(r,h,Kind.FIX_DAMAGE_GEAR,handle,0,false);
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-gear-actor-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            fixture(r,seat);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            DamageGear own=gear(h),foreign=gear(peer);
            act(r,h,Kind.FIX_DAMAGE_GEAR,handle(r,peer,foreign),0,false);
            check(!r.party.canUtility(h,Kind.FIX_DAMAGE_GEAR,handle(r,h,own),1),"malformed amount denied");
            peer.heroClass=HeroClass.WARRIOR;
            act(r,peer,Kind.FIX_DAMAGE_GEAR,handle(r,peer,foreign),0,false);
            peer.heroClass=HeroClass.DM400;
            fix(r,h,peer,own,3);
            CoopFirstShopSmoke.untilDue(r,h);h.HP=h.HT;
            fix(r,h,peer,own,5); // still consumes at full health
            DamageGear unlimited=new DamageGear();unlimited.level(5);unlimited.levelKnown=false;
            unlimited.cursedKnown=false;unlimited.cursed=true;
            check(unlimited.collect(h.belongings.backpack),"native unknown repair gear");
            CoopFirstShopSmoke.untilDue(r,h);h.HP=10;
            check(unlimited.durabilityPerUse()==0f,"native infinite uses, zero durability cost");
            fix(r,h,peer,unlimited,50); // cap, not an artificial divide-by-zero gate
            System.out.println("PASS native DamageGear repair, owner, original time and physical stack, seat="+seat);
        }
    }
}
