package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PinCushion;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfSharpshooting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;

public final class CoopMissileSmoke {
    static void fire(CoopGeneratedRun r,Hero h,MissileWeapon m,int cell,boolean valid){
        CoopEquipmentSmoke.act(r,h,Kind.THROW_MISSILE,handle(r,h,m),cell,valid);
        if(valid){
            for(int slot=0;slot<2;slot++){
                CoopWorldJournal.Frame f=r.driver.journal().snapshot(slot);
                check(f.event.kind==Kind.THROW_MISSILE,"native throw event");
                if(slot==r.party.slotOf(h))check(f.event.castTrace().length>=2&&f.event.targetCell==cell,"own target and trajectory");
                for(int at:f.event.castTrace())check(f.renderFov()[at],"recipient visible-only trace");
            }
        }
    }
    static int inventory(Hero h,long set){
        int total=0;
        for(Item i:h.belongings)if(i instanceof MissileWeapon&&((MissileWeapon)i).setID==set)total+=i.quantity();
        return total;
    }
    static int onFloor(CoopGeneratedRun r,long set){
        int count=0;
        for(Heap heap:r.floor.heaps.valueList())for(Item i:heap.items)
            if(i instanceof MissileWeapon&&((MissileWeapon)i).setID==set)count+=i.quantity();
        for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:r.floor.mobs){
            PinCushion pin=mob.buff(PinCushion.class);
            if(pin!=null)for(MissileWeapon m:pin.getStuckItems())if(m.setID==set)count+=m.quantity();
        }
        return count;
    }
    static void pick(CoopGeneratedRun r,Hero h,int cell){
        CoopFirstShopSmoke.moveFixture(r,h,cell);
        Heap heap=r.floor.heaps.get(cell);check(heap!=null,"real ground item");
        int id=r.party.itemAccess().groundHandle(heap.peek(),cell);
        CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,id,0,true);
    }
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);boolean stones=args.length>1;
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-missile-"),"0.3.2fix1",1006);
        HeroClass own=stones?HeroClass.WARRIOR:HeroClass.ROGUE;
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,slot==0?own:HeroClass.HUNTRESS,slot==1?own:HeroClass.HUNTRESS)){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[slot],other=r.party.heroes()[1-slot];
            MissileWeapon m=stones?h.belongings.getItem(ThrowingStone.class):h.belongings.getItem(ThrowingKnife.class);
            check(m!=null&&m.coopThrowAllowed(h)&&h.quickSlots().getItem(stones?0:1)==m,"native starting missiles and quickslot");
            long set=m.setID;
            check(m.quantity()==3,"original three projectiles");
            RingOfSharpshooting ring=new RingOfSharpshooting();ring.level(2);
            int baseMax=m.max();float baseCost=m.durabilityPerUse();
            check(ring.collect(h.belongings.backpack),"ring fixture");
            CoopEquipmentSmoke.equip(r,h,ring,CoopEquipment.RING);
            check(m.max()>baseMax&&m.durabilityPerUse()<baseCost&&RingOfSharpshooting.levelDamageBonus(other)==0,"owner ring damage/durability");
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,other,c-1);
            Rat rat=CoopWandAreaSmoke.rat(r,c+1,500,500);
            CoopEquipmentSmoke.act(r,other,Kind.THROW_MISSILE,handle(r,h,m),rat.pos,false);
            fire(r,h,m,other.pos,false);fire(r,h,m,rat.pos,false);
            CoopFirstShopSmoke.moveFixture(r,other,c-w);
            Level.set(c,Terrain.WALL);r.party.refreshVision();fire(r,h,m,rat.pos,false);
            Level.set(c,Terrain.EMPTY);r.party.refreshVision();
            rat.invisible=1;fire(r,h,m,rat.pos,false);rat.invisible=0;
            int empty=c+w;
            fire(r,h,m,empty,true);
            check(inventory(h,set)==2&&onFloor(r,set)==1&&m.normalDurabilityLeft()==100f,"empty throw moves one physical unit without wear");
            pick(r,other,empty);
            check(inventory(h,set)==2&&inventory(other,set)==1&&onFloor(r,set)==0,"teammate picks up exact physical unit");
            MissileWeapon taken=stones?other.belongings.getItem(ThrowingStone.class):other.belongings.getItem(ThrowingKnife.class);
            check(taken!=null&&taken.setID==set&&taken.parent==null&&taken.max()==baseMax&&taken.durabilityPerUse()==baseCost,"transfer clears attack parent and owner's bonuses");
            CoopFirstShopSmoke.moveFixture(r,other,c-w);
            CoopEquipmentSmoke.act(r,other,Kind.DROP_ITEM,handle(r,other,taken),1,true);
            pick(r,h,c-w);
            check(inventory(h,set)==3&&inventory(other,set)==0&&onFloor(r,set)==0,"native same-set merge, no ammo duplicated");
            m=stones?h.belongings.getItem(ThrowingStone.class):h.belongings.getItem(ThrowingKnife.class);
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,other,c-w);
            float wearBefore=m.normalDurabilityLeft(),expected=m.durabilityPerUse();
            for(int i=0;i<3&&rat.HP==500;i++)fire(r,h,m,rat.pos,true);
            check(rat.HP<500,"actual hit with original ranged damage");
            check(r.party.combatStats().run(slot).dealt==500-rat.HP&&r.party.combatStats().run(1-slot).dealt==0,"output belongs to firing hero");
            check(inventory(h,set)+onFloor(r,set)==3,"all surviving physical ammo accounted for");
            if(inventory(h,set)>0)check(Math.abs(m.normalDurabilityLeft()-(wearBefore-expected))<.01f,"exact owner-specific native stack wear");
            if(!stones)check(rat.buff(PinCushion.class)!=null,"original sticky missile embedded in enemy");
            check(h.belongings.thrownWeapon==null&&Dungeon.hero==r.party.heroes()[0],"no permanent weapon/global owner swap");
            System.out.println("PASS native "+(stones?"stone":"knife")+" slot="+slot+" ownership, collision, transfer, native hit and durability");
        }
    }
}
