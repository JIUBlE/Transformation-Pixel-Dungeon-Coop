package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PinCushion;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import com.watabou.utils.Bundle;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;

public final class CoopMissilePersistenceSmoke {
    public static void main(String[] args)throws Exception{
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-missile-persist-"),"0.3.2fix1",1006);
        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[1]))){
            if("write".equals(args[0])){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                    CoopTransitionSmoke.clearThreats(r);
                    Hero h=r.party.heroes()[1],other=r.party.heroes()[0];
                    ThrowingKnife knife=h.belongings.getItem(ThrowingKnife.class);
                    int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
                    CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,other,c-w);
                    Rat rat=CoopWandAreaSmoke.rat(r,c+1,500,500);
                    CoopMissileSmoke.fire(r,h,knife,c+w,true);
                    for(int i=0;i<2&&rat.HP==500;i++)CoopMissileSmoke.fire(r,h,knife,rat.pos,true);
                    PinCushion pin=rat.buff(PinCushion.class);
                    check(pin!=null&&knife.quantity()>0&&pin.getStuckItems().size()==1&&r.driver.recovery(1).kind==Kind.THROW_MISSILE,"native embedded and grounded ammunition and running recovery");
                    Bundle root=r.checkpoint(),v=new Bundle();
                    v.put("id",rat.id());v.put("hp",rat.HP);v.put("pin",pin.id());v.put("set",knife.setID);
                    v.put("qty",knife.quantity());v.put("wear",knife.normalDurabilityLeft());v.put("ground",c+w);
                    v.put("dealt",r.party.combatStats().run(1).dealt);v.put("deadline",r.driver.journal().snapshot(1).player(1).recoveryEnd);
                    root.put("missile_verify",v);store.write(root);
                    System.out.println("PASS saved physical missile, embedded projectile, ground projectile and exact recovery");
                }
            }else{
                Bundle root=store.read(),v=root.getBundle("missile_verify");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    Hero h=r.party.heroes()[1],other=r.party.heroes()[0];ThrowingKnife knife=h.belongings.getItem(ThrowingKnife.class);
                    Char rat=Actor.findCharById(v.getInt("id"));PinCushion pin=rat.buff(PinCushion.class);long set=v.getLong("set");
                    check(knife.setID==set&&knife.quantity()==v.getInt("qty")&&knife.normalDurabilityLeft()==v.getFloat("wear")
                            &&h.quickSlots().getItem(1)==knife&&other.belongings.getItem(ThrowingKnife.class).setID!=set,"exact owned stack, quickslot and durability");
                    check(pin.id()==v.getInt("pin")&&pin.getStuckItems().size()==1&&pin.getStuckItems().get(0).setID==set
                            &&rat.HP==v.getInt("hp")&&r.party.combatStats().run(1).dealt==v.getLong("dealt"),"exact native embedded projectile, enemy and credited damage");
                    check(CoopMissileSmoke.inventory(h,set)+CoopMissileSmoke.onFloor(r,set)==3
                            &&r.driver.recovery(1).kind==Kind.THROW_MISSILE
                            &&r.driver.journal().snapshot(1).player(1).recoveryEnd==v.getFloat("deadline")
                            &&r.driver.journal().snapshot(1).event.castTrace().length==0,"quantity and exact scheduler, no replay");
                    for(int s=0;s<2;s++)r.party.inputs().setConnected(s,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    int ground=v.getInt("ground");
                    CoopMissileSmoke.pick(r,other,ground);
                    check(CoopMissileSmoke.inventory(other,set)==1&&CoopMissileSmoke.inventory(h,set)+CoopMissileSmoke.onFloor(r,set)==2,"recovered physical ground knife once");
                    // Native buff detach is the same release operation used by monster death.
                    int cell=rat.pos;pin.detach();r.party.refreshVision();
                    Heap heap=r.floor.heaps.get(cell);
                    check(heap!=null&&rat.buff(PinCushion.class)==null&&CoopMissileSmoke.onFloor(r,set)==1,"embedded projectile drops once on native buff removal");
                    System.out.println("PASS restored and released original missile custody without replay or duplicate ammo");
                }
            }
        }
    }
}
