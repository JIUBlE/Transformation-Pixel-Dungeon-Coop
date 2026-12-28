package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gloves;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfSharpshooting;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.act;

public final class CoopHuntressSmoke {
    static void talent(Hero h,Talent t,int points){
        for(java.util.Map<Talent,Integer> tier:h.talents)if(tier.containsKey(t)){tier.put(t,points);return;}
        throw new AssertionError("No native talent "+t);
    }
    static void shoot(CoopGeneratedRun r,Hero hero,SpiritBow bow,int cell,boolean valid){
        act(r,hero,Kind.SHOOT_BOW,handle(r,hero,bow),cell,valid);
        if(valid){
            for(int slot=0;slot<2;slot++){
                CoopWorldJournal.Frame frame=r.driver.journal().snapshot(slot);
                check(frame.event.kind==Kind.SHOOT_BOW,"committed original ranged event");
                int[] trace=frame.event.castTrace();
                if(slot==r.party.slotOf(hero))check(trace.length>=2,"owner trajectory");
                for(int at:trace)check(frame.renderFov()[at],"recipient visible-only arrow trace");
                String json=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(frame,false,-1);
                check(new com.badlogic.gdx.utils.JsonReader().parse(json).get("event").get("castTrace").size==trace.length,"wire trajectory");
            }
        }
    }
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);boolean both=args.length>1;
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-huntress-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,
                slot==0||both?HeroClass.HUNTRESS:HeroClass.WARRIOR,
                slot==1||both?HeroClass.HUNTRESS:HeroClass.MAGE)){
            Hero owner=r.party.heroes()[slot],partner=r.party.heroes()[1-slot];
            CoopTransitionSmoke.clearThreats(r);
            SpiritBow bow=owner.belongings.getItem(SpiritBow.class);
            check(owner.heroClass==HeroClass.HUNTRESS&&owner.belongings.weapon instanceof Gloves&&bow!=null&&owner.quickSlots().getItem(0)==bow,
                    "original huntress gear/class/quickslot");
            check(bow.coopAimAllowed(owner),"owned original bow action");
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,owner,c-2);CoopFirstShopSmoke.moveFixture(r,partner,c-1);
            Rat rat=CoopWandAreaSmoke.rat(r,c+1,500,500);
            owner.lvl=15;partner.lvl=1;
            check(bow.level()==3&&bow.min(0)==4&&bow.max(0)==12,"owner-level bow stats");
            if(both){
                SpiritBow other=partner.belongings.getItem(SpiritBow.class);
                check(other!=null&&other!=bow&&other.level()==0&&other.min(0)==1&&other.max(0)==6,"two distinct bows and level scaling");
            }
            int bowHandle=handle(r,owner,bow);
            act(r,partner,Kind.SHOOT_BOW,bowHandle,rat.pos,false);
            shoot(r,owner,bow,rat.pos,false);
            shoot(r,owner,bow,partner.pos,false);
            CoopFirstShopSmoke.moveFixture(r,partner,c-w);
            Level.set(c,Terrain.WALL);r.party.refreshVision();
            shoot(r,owner,bow,rat.pos,false);
            Level.set(c,Terrain.EMPTY);r.party.refreshVision();
            rat.invisible=1;shoot(r,owner,bow,rat.pos,false);rat.invisible=0;
            RingOfSharpshooting ring=new RingOfSharpshooting();ring.level(3);
            check(ring.collect(owner.belongings.backpack),"ring fixture");
            CoopEquipmentSmoke.equip(r,owner,ring,CoopEquipment.RING);
            check(bow.min(0)>4&&bow.knockArrow().min(0)==bow.min(0),"actual sharpshooting owner's arrow stats");
            if(both)check(partner.belongings.getItem(SpiritBow.class).min(0)==1,"ring does not buff partner");
            Buff.affect(owner,Invisibility.class,20);Buff.affect(partner,Invisibility.class,20);
            long before=r.party.combatStats().run(slot).dealt,other=r.party.combatStats().run(1-slot).dealt;
            int hp=rat.HP;
            for(int i=0;i<8&&rat.HP==hp;i++)shoot(r,owner,bow,rat.pos,true);
            check(rat.HP<hp&&r.party.combatStats().run(slot).dealt-before==hp-rat.HP&&r.party.combatStats().run(1-slot).dealt==other,"native hit and precise owner output");
            check(owner.buff(Invisibility.class)==null&&partner.buff(Invisibility.class)!=null,"ranged attack dispels only own invisibility");
            check(bow.quantity()==1&&owner.belongings.getItem(SpiritBow.class)==bow&&owner.belongings.weapon instanceof Gloves
                    &&owner.belongings.thrownWeapon==null,"infinite original arrow, physical bow and melee weapon preserved");
            talent(owner,Talent.SEER_SHOT,2);
            int empty=c-1+w;
            shoot(r,owner,bow,empty,true);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RevealedArea area=owner.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RevealedArea.class);
            check(area!=null&&area.pos==empty&&partner.buff(Talent.SeerShotCooldown.class)==null,"native personal seer shot");
            shoot(r,owner,bow,rat.pos,true);
            CoopWorldJournal.Entity beforeSpeed=r.driver.journal().snapshot(slot).player(slot);
            float normal=beforeSpeed.recoveryEnd-beforeSpeed.recoveryStarted;
            RingOfFuror furor=new RingOfFuror();furor.level(12);
            check(furor.collect(owner.belongings.backpack),"furor fixture");
            CoopEquipmentSmoke.equip(r,owner,furor,CoopEquipment.MISC);
            shoot(r,owner,bow,rat.pos,true);
            CoopWorldJournal.Entity fast=r.driver.journal().snapshot(slot).player(slot);
            float faster=fast.recoveryEnd-fast.recoveryStarted;
            check(normal>0&&faster>0&&faster<normal*.5f&&RingOfFuror.attackSpeedMultiplier(partner)==1,
                    "actual high-level attack speed gives shorter authority recovery without buffing partner");
            check(Dungeon.hero==r.party.heroes()[0],"primary never swapped");
            System.out.println("PASS native huntress slot="+slot+" dual="+both+" ownership, collision, hit, timing, invisibility and seer shot");
        }
    }
}
