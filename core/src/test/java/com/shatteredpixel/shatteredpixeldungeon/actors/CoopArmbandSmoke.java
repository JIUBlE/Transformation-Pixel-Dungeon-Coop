package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.items.*;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.MetalShard;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Native generated floor, real Gnoll gold and the shared native death tracker. */
public final class CoopArmbandSmoke {
    public static Gnoll fixture(CoopGeneratedRun r,int slot){
        Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
        int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
        a.pos=c-1;b.pos=c-w;
        Gnoll g=new Gnoll();g.pos=c;g.state=g.SLEEPING;
        r.floor.mobs.add(g);Actor.addDelayed(g,200f);
        r.party.refreshVision();
        check(a.fieldOfView[c]&&b.fieldOfView[c],"both see native target");
        return g;
    }
    public static MasterThievesArmband band(int level){
        MasterThievesArmband a=new MasterThievesArmband();
        a.identify(false);a.level(level);a.fillBattleCharge();return a;
    }
    private static float time(Hero h){return Actor.absoluteTime()+h.cooldown();}
    private static int physical(CoopGeneratedRun r,Class<? extends Item> kind){
        int n=0;
        for(Heap heap:r.floor.heaps.valueList())for(Item i:heap.items)if(kind.isInstance(i))n+=i.quantity();
        return n;
    }
    private static void specialLoot(int slot){
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            CoopTransitionSmoke.clearThreats(r);
            Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            a.pos=c-1;b.pos=c-w;
            HermitCrab crab=new HermitCrab();crab.pos=c;crab.HP=1;crab.defenseSkill=0;crab.state=crab.SLEEPING;
            r.floor.mobs.add(crab);Actor.addDelayed(crab,200f);r.party.refreshVision();
            int armor=physical(r,Armor.class);
            for(int i=0;i<20&&crab.isAlive();i++)CoopEquipmentSmoke.act(r,a,Kind.ATTACK,crab.id(),0,true);
            check(!crab.isAlive()&&physical(r,Armor.class)==armor+1,"actual native death gives exactly one guaranteed physical armor");
            CausticSlime slime=new CausticSlime();slime.pos=c;
            DM201 dm=new DM201();dm.pos=c;
            GnollExile exile=new GnollExile();exile.pos=c;
            int goo=physical(r,GooBlob.class),metal=physical(r,MetalShard.class);
            slime.rollToDropLoot();dm.rollToDropLoot();exile.rollToDropLoot();
            check(physical(r,GooBlob.class)==goo+1&&physical(r,MetalShard.class)==metal+1,"native rare quest drops remain physical without sprites");
            SmallRation food=new SmallRation();
            Mimic mimic=Mimic.fromContent(c,Mimic.class,1,java.util.Collections.singletonList(food));
            mimic.rollToDropLoot();
            boolean found=false;
            for(Heap heap:r.floor.heaps.valueList())for(Item item:heap.items)if(item==food)found=true;
            check(found&&mimic.items==null,"mimic preplanned inventory dropped as exact physical item");
            check(crab.coopArmbandLootChance()==0&&dm.coopArmbandLootChance()==0&&mimic.coopArmbandLootChance()==0,"special death rewards cannot be stolen");
            System.out.println("PASS native special drops without sprites: actual HermitCrab death, GooBlob, MetalShard, GnollExile, Mimic seat="+slot);
        }
    }
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-armband-"),"0.3.2fix1",1006);
        if("special".equals(args[1])){specialLoot(slot);return;}
        if("read".equals(args[1])){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                MasterThievesArmband arm=(MasterThievesArmband)a.belongings.artifact,mate=(MasterThievesArmband)b.belongings.misc;
                Gnoll g=null;
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                    if(m instanceof Gnoll&&m.buff(MasterThievesArmband.StolenTracker.class)!=null)g=(Gnoll)m;
                check(g!=null&&g.buff(MasterThievesArmband.StolenTracker.class).itemWasStolen(),"stolen death pool survives restart");
                check(arm.coopCharge()==9&&arm.coopChargeCap()==10&&mate.coopCharge()==4
                        &&a.buff(MasterThievesArmband.Thievery.class)!=null&&b.buff(MasterThievesArmband.Thievery.class)!=null,"owners' native passive and cap restored");
                arm.charge(b,10);check(arm.coopCharge()==9,"wrong owner cannot charge");
                arm.charge(a,5);check(arm.coopCharge()==10,"fractional charge survives checkpoint");
                int gold=Dungeon.gold;
                g.rollToDropLoot();
                check(Dungeon.gold==gold&&r.floor.heaps.get(g.pos)==null,"no second base reward on death");
                System.out.println("PASS restored armband passive, unique gold tracker, owner charging seat="+slot);
            }return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            CoopTransitionSmoke.clearThreats(r);
            Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            MasterThievesArmband arm=band(10),mate=band(0);
            check(arm.collect(a.belongings.backpack)&&mate.collect(b.belongings.backpack),"native physical artifacts");
            CoopEquipmentSmoke.equip(r,a,arm,CoopEquipment.ARTIFACT);
            CoopEquipmentSmoke.equip(r,b,mate,CoopEquipment.MISC);
            Gnoll g=fixture(r,slot);
            check(r.floor.heaps.get(g.pos)==null,"empty native target heap");
            CoopEquipmentSmoke.act(r,a,Kind.STEAL_ENEMY,handle(r,b,mate),g.pos,false);
            CoopEquipmentSmoke.act(r,a,Kind.STEAL_ENEMY,handle(r,a,arm),b.pos,false);
            Buff immune=Buff.affect(a,MagicImmune.class,10);
            CoopEquipmentSmoke.act(r,a,Kind.STEAL_ENEMY,handle(r,a,arm),g.pos,false);immune.detach();
            arm.cursed=true;CoopEquipmentSmoke.act(r,a,Kind.STEAL_ENEMY,handle(r,a,arm),g.pos,false);arm.cursed=false;
            CoopFirstShopSmoke.untilDue(r,a);
            // Keep a real sleeping target: native surprise multiplier at +10 gives a guaranteed 0.5*2.5 gold roll.
            g.state=g.SLEEPING;
            int gold=Dungeon.gold,old=handle(r,a,arm);
            float ta=time(a),tb=time(b);
            CoopEquipmentSmoke.act(r,a,Kind.STEAL_ENEMY,old,g.pos,true);
            check(Dungeon.gold>gold&&arm.coopCharge()==9&&mate.coopCharge()==5,"one native shared gold reward and actual owner charge only");
            check(Math.abs(time(a)-ta)<.001f&&Math.abs(time(b)-tb)<.001f,"native instant action spends no world time");
            check(g.buff(MasterThievesArmband.StolenTracker.class).itemWasStolen()&&g.buff(Blindness.class)!=null
                    &&g.buff(Cripple.class)!=null&&g.buff(Weakness.class)!=null,"native surprise debuffs and death tracker");
            check(!r.party.canUtility(a,Kind.STEAL_ENEMY,old,g.pos),"stale owner handle invalidated");
            gold=Dungeon.gold;
            CoopEquipmentSmoke.act(r,b,Kind.STEAL_ENEMY,handle(r,b,mate),g.pos,true);
            check(Dungeon.gold==gold&&mate.coopCharge()==4&&arm.coopCharge()==9,"second hero cannot reroll same monster");
            check(!r.party.canUtility(b,Kind.STEAL_ENEMY,handle(r,b,mate),a.pos),"no friendly theft");
            arm.charge(a,5);check(arm.coopCharge()==9,"partial charge");
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
            System.out.println("PASS native enemy theft, shared wallet, repeat prevention, zero-time and guards seat="+slot);
        }
    }
}
