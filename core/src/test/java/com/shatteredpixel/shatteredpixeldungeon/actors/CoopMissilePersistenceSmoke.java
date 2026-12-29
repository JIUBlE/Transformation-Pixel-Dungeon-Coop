package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PinCushion;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.LuckyCoin;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SlimeBall;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.DamageGear;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import com.watabou.utils.Bundle;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;

public final class CoopMissilePersistenceSmoke {
    private static Class<? extends MissileWeapon> specialClass(String family){
        switch(family){
            case "LuckyCoin":return LuckyCoin.class;
            case "SlimeBall":return SlimeBall.class;
            case "DamageGear":return DamageGear.class;
            default:throw new IllegalArgumentException(family);
        }
    }
    private static Buff specialEffect(String family,Hero owner,Char target){
        if("LuckyCoin".equals(family))return owner.buff(LuckyCoin.LuckyStrikeTracker.class);
        if("SlimeBall".equals(family))return target.buff(SlimeBall.SlimeOoze.class);
        return null;
    }
    private static void special(CoopRoomStore store,String phase,String family)throws Exception{
        Class<? extends MissileWeapon> type=specialClass(family);
        if("write".equals(phase)){
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                CoopTransitionSmoke.clearThreats(r);
                Hero h=r.party.heroes()[1],other=r.party.heroes()[0];
                MissileWeapon m=type.getDeclaredConstructor().newInstance();
                m.identify();m.quantity(3);check(m.collect(h.belongings.backpack),"native special stack");
                h.quickSlots().setSlot(1,m);
                int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
                CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,other,c-w);
                Rat rat=CoopWandAreaSmoke.rat(r,c+1,500,500);rat.defenseSkill=0;
                CoopMissileSmoke.fire(r,h,m,c+w,true);
                CoopMissileSmoke.fire(r,h,m,rat.pos,true);
                Buff status=specialEffect(family,h,rat);
                check("DamageGear".equals(family)?rat.HP<500:status!=null,"actual special projectile effect");
                check(m.quantity()==1&&CoopMissileSmoke.onFloor(r,m.setID)==2,"one owned, two world physical units");
                Bundle root=r.checkpoint(),v=new Bundle();
                v.put("id",rat.id());v.put("hp",rat.HP);v.put("set",m.setID);
                v.put("wear",m.normalDurabilityLeft());v.put("ground",c+w);
                v.put("effect",status==null?-1:status.id());
                v.put("effect_time",status==null?-1f:status.cooldown());
                v.put("dealt",r.party.combatStats().run(1).dealt);
                v.put("deadline",r.driver.journal().snapshot(1).player(1).recoveryEnd);
                root.put("missile_verify",v);store.write(root);
                System.out.println("PASS saved native "+family+" ammo, status, quickslot and recovery");
            }
        }else{
            Bundle root=store.read(),v=root.getBundle("missile_verify");
            try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                Hero h=r.party.heroes()[1],other=r.party.heroes()[0];
                MissileWeapon m=h.belongings.getItem(type);
                Char rat=Actor.findCharById(v.getInt("id"));
                long set=v.getLong("set");
                check(m!=null&&m.setID==set&&m.quantity()==1&&m.normalDurabilityLeft()==v.getFloat("wear")
                        &&h.quickSlots().getItem(1)==m&&other.belongings.getItem(type)==null,"exact owned stack, quickslot, durability");
                Buff status=specialEffect(family,h,rat);
                check(v.getInt("effect")<0?status==null:status!=null&&status.id()==v.getInt("effect")
                        &&Math.abs(status.cooldown()-v.getFloat("effect_time"))<.0001f,"exact original status and remaining duration");
                check(rat.HP==v.getInt("hp")&&r.party.combatStats().run(1).dealt==v.getLong("dealt")
                        &&CoopMissileSmoke.onFloor(r,set)==2&&r.driver.recovery(1).kind==Kind.THROW_MISSILE
                        &&r.driver.journal().snapshot(1).player(1).recoveryEnd==v.getFloat("deadline")
                        &&r.driver.journal().snapshot(1).event.castTrace().length==0,"native world custody and recovery, no repeat animation");
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                CoopMissileSmoke.pick(r,other,v.getInt("ground"));
                check(CoopMissileSmoke.inventory(other,set)==1&&CoopMissileSmoke.inventory(h,set)==1
                        &&CoopMissileSmoke.onFloor(r,set)==1,"fresh JVM transfers one real ground unit only");
                System.out.println("PASS restored native "+family+" custody and status across fresh JVM");
            }
        }
    }
    public static void main(String[] args)throws Exception{
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-missile-persist-"),"0.3.2fix1",1006);
        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[1]))){
            if(args.length==3){special(store,args[0],args[2]);return;}
            if("write".equals(args[0])){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                    CoopTransitionSmoke.clearThreats(r);
                    Hero h=r.party.heroes()[1],other=r.party.heroes()[0];
                    ThrowingKnife knife=h.belongings.getItem(ThrowingKnife.class);
                    int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
                    CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,other,c-w);
                    // As for the special-ammunition fixture above, verify persistence using
                    // an exact one-hit, zero-evasion native target; no extra unit may be consumed by misses.
                    Rat rat=CoopWandAreaSmoke.rat(r,c+1,500,500);rat.defenseSkill=0;
                    CoopMissileSmoke.fire(r,h,knife,c+w,true);
                    Buff.affect(h,LuckyCoin.LuckyStrikeTracker.class,10);
                    CoopMissileSmoke.fire(r,h,knife,rat.pos,true);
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
