package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.act;

/** Generated native floor; fixture enemies and wands are introduced, all actions run through the scheduler. */
public final class CoopWandSmoke {
    static int target(CoopGeneratedRun r,Hero h,Wand wand){
        r.party.refreshVision();
        for(int i=0;i<r.floor.length();i++){
            if(!r.floor.insideMap(i)||!r.floor.passable[i]||r.floor.pit[i]||r.floor.heaps.get(i)!=null
                    ||r.floor.traps.get(i)!=null||r.floor.getTransition(i)!=null
                    ||Actor.findChar(i)!=null||!h.fieldOfView[i]||r.floor.distance(h.pos,i)<2)continue;
            Ballistica shot=new Ballistica(h.pos,i,wand.collisionProperties(i));
            // Magic bolt reaches an empty requested square before stopping further away.
            if(shot.path.contains(i)&&shot.path.indexOf(i)<=shot.dist)return i;
        }
        throw new AssertionError("no suitable ranged target");
    }
    static CoopWorldJournal.InventoryItem inventory(CoopGeneratedRun r,int slot,int handle){
        for(CoopWorldJournal.InventoryItem i:r.driver.journal().snapshot(slot).inventory)if(i.handle==handle)return i;
        throw new AssertionError("missing private inventory entry");
    }
    public static void main(String[] args)throws Exception {
        int slot=Integer.parseInt(args[0]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-wand-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            Hero owner=r.party.heroes()[slot],partner=r.party.heroes()[1-slot];
            CoopTransitionSmoke.clearThreats(r);
            WandOfMagicMissile missile=new WandOfMagicMissile();
            missile.level(4);missile.identify(false);
            check(missile.collect(owner.belongings.backpack),"own wand fixture");
            WandOfMagicMissile other=new WandOfMagicMissile();other.identify(false);
            check(other.collect(partner.belongings.backpack),"partner wand fixture");
            WandOfFrost frost=new WandOfFrost();frost.identify(false);
            check(frost.collect(owner.belongings.backpack),"frost fixture");
            WandOfPrismaticLight light=new WandOfPrismaticLight();light.identify(false);
            check(light.collect(owner.belongings.backpack),"light fixture");
            check(charges(owner,missile)&&charges(partner,other),"actual charging actors owned separately");
            int handle=handle(r,owner,missile),otherHandle=handle(r,partner,other);
            check(inventory(r,slot,handle).zapAllowed,"identified missile advertised");
            missile.curChargeKnown=false;
            check(inventory(r,slot,handle).wandCharges==-1&&inventory(r,slot,handle).wandMaxCharges==-1,"unidentified charges not leaked");
            missile.curChargeKnown=true;
            for(CoopWorldJournal.InventoryItem i:r.driver.journal().snapshot(1-slot).inventory)check(i.handle!=handle,"wand handle private");
            int pos=target(r,owner,missile);
            Rat rat=new Rat();rat.pos=pos;rat.HT=rat.HP=500;rat.state=rat.PASSIVE;
            r.floor.mobs.add(rat);Actor.add(rat);r.party.refreshVision();
            act(r,owner,Kind.ZAP_WAND,otherHandle,pos,false);
            act(r,owner,Kind.ZAP_WAND,handle,partner.pos,false);
            act(r,owner,Kind.ZAP_WAND,handle,owner.pos,false);
            act(r,owner,Kind.ZAP_WAND,handle,r.floor.length()+1,false);
            // Build a temporary opaque barrier around the fixture caster, then restore exact terrain.
            int[] offsets=com.watabou.utils.PathFinder.NEIGHBOURS8,old=new int[offsets.length];
            for(int i=0;i<offsets.length;i++){
                int cell=owner.pos+offsets[i];old[i]=r.floor.map[cell];
                com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(cell,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WALL);
            }
            check(!missile.coopCanZap(owner,pos),"opaque blocker rejects even before vision refresh");
            for(int i=0;i<offsets.length;i++)com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(owner.pos+offsets[i],old[i]);
            r.party.refreshVision();
            int hp=rat.HP,ownerHP=owner.HP,partnerHP=partner.HP;
            int charge=missile.curCharges,chargesOther=other.curCharges;
            long dealt=r.party.combatStats().run(slot).dealt,otherDealt=r.party.combatStats().run(1-slot).dealt;
            // Owner-only quick casting; partner has no points in it.
            LinkedHashMap<Talent,Integer> skills=new LinkedHashMap<>();skills.put(Talent.QUICK_CASTING,2);owner.talents.add(skills);
            act(r,owner,Kind.ZAP_WAND,handle,pos,true);
            check(rat.HP<hp&&owner.HP==ownerHP&&partner.HP==partnerHP,"native missile damages enemy only");
            check(missile.curCharges==charge-1&&other.curCharges==chargesOther,"only physical owned wand debited");
            check(r.party.combatStats().run(slot).dealt-dealt==hp-rat.HP&&r.party.combatStats().run(1-slot).dealt==otherDealt,"output credited to caster");
            for(int i=0;i<2;i++){
                CoopWorldJournal.Frame frame=r.driver.journal().snapshot(i);
                check(frame.player(slot).recoveryKind==Kind.ZAP_WAND,"both clients see casting recovery");
                check(frame.event.kind==Kind.ZAP_WAND&&frame.event.actorId==owner.id()
                        &&frame.event.targetCell==pos&&frame.event.targetId==-1,"both see cast cell, never private handle");
                String packet=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(frame,false,-1);
                check(new com.badlogic.gdx.utils.JsonReader().parse(packet).get("event").getInt("targetCell")==pos,"wire cast target");
                check(Math.abs(frame.player(slot).recoveryEnd-frame.player(slot).recoveryStarted-.5f)<.01f,"native quick casting cost");
            }
            CoopWorldJournal.InventoryItem projected=inventory(r,slot,handle);
            check(projected.wandChargesKnown&&projected.wandCharges==missile.curCharges,"private exact known charges");
            // Different native effects from same caster, including real staff's embedded wand.
            for(Item item:new Item[]{frost,light,owner.belongings.weapon}){
                Wand w=CoopWands.wand(item);
                if(w==null)continue;
                hp=rat.HP;charge=w.curCharges;
                act(r,owner,Kind.ZAP_WAND,handle(r,owner,item),pos,true);
                check(rat.HP<hp&&w.curCharges==charge-1,"physical native "+w.getClass().getSimpleName()+" effect and cost");
            }
            // Explicitly empty the charge fixture after the next owner boundary so recharge
            // cannot change it before validation.
            CoopFirstShopSmoke.untilDue(r,owner);
            missile.curCharges=0;
            check(!missile.coopCanZap(owner,pos),"empty charges rejected at decision boundary");
            long spent=owner.actionSpendCount();
            act(r,owner,Kind.ZAP_WAND,handle,pos,false);
            check(owner.actionSpendCount()==spent&&missile.curCharges==0,"fizzle does not advance");
            rat.destroyWithoutRewards();r.party.refreshVision();
            int before=missile.curCharges;
            for(int i=0;i<1600&&missile.curCharges==before;i++){
                Actor due=r.driver.due();
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
            check(missile.curCharges>before&&other.curCharges==chargesOther,"native recharge, partner stays full");
            check(Dungeon.hero==r.party.heroes()[0],"global primary never swapped");
            System.out.printf("PASS slot=%d native wand and staff, enemy target, owner charge, quick cast recovery, stat attribution, per-slot handles and recharge%n",slot);
        }
    }
}
