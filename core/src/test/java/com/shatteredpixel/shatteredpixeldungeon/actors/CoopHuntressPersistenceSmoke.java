package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RevealedArea;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfSharpshooting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import com.watabou.utils.Bundle;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.check;

/** Real save/restore in separate JVMs, including personal bow and native action debt. */
public final class CoopHuntressPersistenceSmoke {
    public static void main(String[] args)throws Exception{
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-bow-persist-"),"0.3.2fix1",1006);
        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[1]))){
            if("write".equals(args[0])){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                    CoopTransitionSmoke.clearThreats(r);
                    Hero owner=r.party.heroes()[1],partner=r.party.heroes()[0];
                    owner.lvl=15;partner.lvl=1;
                    SpiritBow bow=owner.belongings.getItem(SpiritBow.class);
                    SpiritBow other=partner.belongings.getItem(SpiritBow.class);
                    bow.enchant(new Crystal());other.enchant(new Crystal());
                    float durability=bow.crystalDurability(),otherDurability=other.crystalDurability();
                    RingOfSharpshooting ring=new RingOfSharpshooting();ring.level(3);
                    check(ring.collect(owner.belongings.backpack),"private ring fixture");
                    CoopEquipmentSmoke.equip(r,owner,ring,CoopEquipment.RING);
                    int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
                    CoopFirstShopSmoke.moveFixture(r,owner,c-2);CoopFirstShopSmoke.moveFixture(r,partner,c-w);
                    Rat rat=CoopWandAreaSmoke.rat(r,c+1,500,500);
                    for(int i=0;i<10&&rat.HP==500;i++)CoopHuntressSmoke.shoot(r,owner,bow,rat.pos,true);
                    check(rat.HP<500&&r.party.combatStats().run(1).dealt==500-rat.HP&&bow.crystalDurability()<durability&&other.crystalDurability()==otherDurability,
                            "actual companion hit wears own crystal only");
                    CoopHuntressSmoke.talent(owner,Talent.SEER_SHOT,2);
                    CoopHuntressSmoke.shoot(r,owner,bow,c-1+w,true);
                    RevealedArea area=owner.buff(RevealedArea.class);
                    check(area!=null&&r.driver.recovery(1).kind==Kind.SHOOT_BOW,"actual arrow recovery and revealed area");
                    Bundle root=r.checkpoint(),v=new Bundle();
                    v.put("target_id",rat.id());v.put("hp",rat.HP);v.put("dealt",r.party.combatStats().run(1).dealt);
                    v.put("bow_wear",bow.crystalDurability());v.put("other_wear",other.crystalDurability());v.put("damage_min",bow.min(0));
                    v.put("area_id",area.id());v.put("area_pos",area.pos);v.put("area_time",area.cooldown());
                    v.put("recovery",r.driver.journal().snapshot(1).player(1).recoveryEnd);
                    v.put("time",Actor.absoluteTime());v.put("due",r.driver.due().id());
                    root.put("bow_verify",v);store.write(root);
                    System.out.println("PASS stored distinct native bows, crystal wear, enemy, personal reveal and recovery");
                }
            }else{
                Bundle root=store.read(),v=root.getBundle("bow_verify");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    Hero owner=r.party.heroes()[1],partner=r.party.heroes()[0];
                    SpiritBow bow=owner.belongings.getItem(SpiritBow.class),other=partner.belongings.getItem(SpiritBow.class);
                    check(owner.heroClass==HeroClass.HUNTRESS&&partner.heroClass==HeroClass.HUNTRESS&&bow!=other
                            &&owner.quickSlots().getItem(0)==bow&&partner.quickSlots().getItem(0)==other,"both native classes and private quickslots restored");
                    check(bow.crystalDurability()==v.getFloat("bow_wear")&&other.crystalDurability()==v.getFloat("other_wear")
                            &&bow.min(0)==v.getInt("damage_min")&&other.min(0)==1,"exact independent crystal and ring stats");
                    Char rat=Actor.findCharById(v.getInt("target_id"));RevealedArea area=owner.buff(RevealedArea.class);
                    check(rat.HP==v.getInt("hp")&&r.party.combatStats().run(1).dealt==v.getLong("dealt"),"no duplicated impact or stats");
                    check(area!=null&&area.id()==v.getInt("area_id")&&area.pos==v.getInt("area_pos")
                            &&area.cooldown()==v.getFloat("area_time")&&partner.buff(RevealedArea.class)==null
                            &&owner.buff(Talent.SeerShotCooldown.class)!=null,"personal native reveal duration");
                    check(r.driver.recovery(1).kind==Kind.SHOOT_BOW&&r.driver.journal().snapshot(1).player(1).recoveryEnd==v.getFloat("recovery")
                            &&Actor.absoluteTime()==v.getFloat("time")&&r.driver.due().id()==v.getInt("due")
                            &&r.driver.journal().snapshot(1).event.castTrace().length==0,"exact scheduler and no arrow replay");
                    check(r.party.inputs().paused(),"fresh connection required");
                    for(int slot=0;slot<2;slot++)r.party.inputs().setConnected(slot,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    int hp=rat.HP;
                    for(int i=0;i<10&&rat.HP==hp;i++)CoopHuntressSmoke.shoot(r,owner,bow,rat.pos,true);
                    check(rat.HP<hp&&r.party.combatStats().run(1).dealt-v.getLong("dealt")==hp-rat.HP,"fresh post-restart arrow hit");
                    System.out.println("PASS restored native bows, ring, crystal, personal reveal, exact scheduler and new shot");
                }
            }
        }
    }
}
