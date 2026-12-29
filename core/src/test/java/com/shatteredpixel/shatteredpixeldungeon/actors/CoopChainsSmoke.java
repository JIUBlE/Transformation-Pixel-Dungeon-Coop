package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.EtherealChains;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LloydsBeacon;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Controlled position/target fixtures in a real generated floor; every cast is a native actor input. */
public final class CoopChainsSmoke {
    public static Rat fixture(CoopGeneratedRun r,int slot){
        Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
        int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
        a.pos=c-2;b.pos=c-w;
        Rat rat=new Rat();rat.pos=c;rat.HT=rat.HP=500;rat.state=rat.PASSIVE;
        r.floor.mobs.add(rat);Actor.addDelayed(rat,100f);
        r.party.refreshVision();
        return rat;
    }
    static int anchor(CoopGeneratedRun r,Hero a,EtherealChains c){
        for(int cell=0;cell<r.floor.length();cell++)
            if(r.floor.insideMap(cell)&&a.fieldOfView[cell]&&r.floor.distance(a.pos,cell)>=1
                    &&r.floor.passable[cell]&&r.floor.traps.get(cell)==null&&r.floor.plants.get(cell)==null
                    &&r.floor.getTransition(cell)==null&&Actor.findChar(cell)==null&&c.canCastForCoop(a,cell))return cell;
        throw new AssertionError("missing native anchor");
    }
    private static float time(Hero h){return Actor.absoluteTime()+h.cooldown();}
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-chains-"),"0.3.2fix1",1006);
        if(args[1].equals("read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                EtherealChains c=(EtherealChains)a.belongings.artifact,d=(EtherealChains)b.belongings.misc;
                check(c.coopCharge()==6&&d.coopCharge()==5&&c.level()==2
                        &&a.buff(EtherealChains.chainsRecharge.class)!=null&&b.buff(EtherealChains.chainsRecharge.class)!=null,
                        "native equipment/charge/passive restored");
                c.charge(b,2);check(c.coopCharge()==6,"foreign restoration charge blocked");
                c.charge(a,1);check(c.coopCharge()==7&&d.coopCharge()==5,"native fractional charge restored");
                com.watabou.utils.Bundle before=new com.watabou.utils.Bundle(),after=new com.watabou.utils.Bundle(),mate=new com.watabou.utils.Bundle();
                c.storeInBundle(before);
                a.earnExp(a.maxExp()/2,Rat.class);
                c.storeInBundle(after);d.storeInBundle(mate);
                check(after.getInt("exp")>before.getInt("exp")&&after.getFloat("partialcharge")>before.getFloat("partialcharge")
                        &&mate.getInt("exp")==0,"native XP charge belongs to the actual earning hero");
                System.out.println("PASS fresh JVM chains owner, fractional meter and native experience seat="+slot);
            }return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            CoopTransitionSmoke.clearThreats(r);
            Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            EtherealChains c=new EtherealChains(),d=new EtherealChains();
            c.level(2);c.identify(false);d.identify(false);
            check(c.collect(a.belongings.backpack)&&d.collect(b.belongings.backpack),"native chain fixtures");
            CoopEquipmentSmoke.equip(r,a,c,CoopEquipment.ARTIFACT);
            CoopEquipmentSmoke.equip(r,b,d,CoopEquipment.MISC);
            Rat rat=fixture(r,slot);
            int src=a.pos,enemy=rat.pos;
            c.charge(b,100);check(c.coopCharge()==5,"foreign direct charge rejected");
            check(c.coopCastAllowed(a)&&d.coopCastAllowed(b)&&c.canCastForCoop(a,enemy),"native pull available");
            CoopEquipmentSmoke.act(r,a,Kind.CAST_CHAINS,handle(r,b,d),enemy,false);
            CoopEquipmentSmoke.act(r,a,Kind.CAST_CHAINS,handle(r,a,c),b.pos,false);
            Buff immunity=Buff.affect(a,MagicImmune.class,10);
            CoopEquipmentSmoke.act(r,a,Kind.CAST_CHAINS,handle(r,a,c),enemy,false);immunity.detach();
            c.cursed=true;
            CoopEquipmentSmoke.act(r,a,Kind.CAST_CHAINS,handle(r,a,c),enemy,false);c.cursed=false;
            CoopFirstShopSmoke.untilDue(r,a);
            float t=time(a),bt=time(b);int old=handle(r,a,c);
            CoopEquipmentSmoke.act(r,a,Kind.CAST_CHAINS,old,enemy,true);
            check(rat.pos==src+1&&a.pos==src&&c.coopCharge()==4&&d.coopCharge()==5
                    &&Math.abs(time(a)-t-1)<.001f&&Math.abs(time(b)-bt)<.001f,"native pull charge and clocks");
            CoopEquipmentSmoke.act(r,a,Kind.CAST_CHAINS,old,enemy,false);
            rat.pos=enemy;a.talents.get(1).put(Talent.STRENGTHEN_CHAIN,2);r.party.refreshVision();
            CoopFirstShopSmoke.untilDue(r,a);t=time(a);bt=time(b);
            CoopEquipmentSmoke.act(r,a,Kind.CAST_CHAINS,handle(r,a,c),enemy,true);
            check(rat.pos==src+1&&rat.buff(Cripple.class)!=null&&c.coopCharge()==3&&Math.abs(time(a)-t)<.001f
                    &&Math.abs(time(b)-bt)<.001f,"rank two native zero-time cripple pull");
            rat.destroyWithoutRewards();r.party.refreshVision();
            int dst=anchor(r,a,c),cost=r.floor.distance(a.pos,dst);
            a.rooted=true;
            check(!c.canCastForCoop(a,dst),"rooted location rejected");
            a.rooted=false;
            CoopFirstShopSmoke.untilDue(r,a);t=time(a);bt=time(b);
            CoopEquipmentSmoke.act(r,a,Kind.CAST_CHAINS,handle(r,a,c),dst,true);
            check(a.pos==dst&&c.coopCharge()==3-cost+(cost>1?1:0)&&d.coopCharge()==5
                    &&Math.abs(time(a)-t-1)<.001f&&Math.abs(time(b)-bt)<.001f,"native anchor movement and refund");
            // Store explicit controlled fractional state after testing native casts.
            c.charge(a,2*(6-c.coopCharge()));
            // Preserve native fraction, then arrange exactly one half charge using the real charge method.
            check(c.coopCharge()==6,"fixture charge");
            c.charge(a,1);
            check(c.coopCharge()==6&&d.coopCharge()==5,"fraction retained");
            r.party.refreshVision();
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
            System.out.println("PASS native chains enemy/anchor, private charge, rank two, invalid target/owner/curse/immunity seat="+slot);
        }
    }

    public static final class BeaconSmoke {
        private static void act(CoopGeneratedRun r,Hero h,Kind kind,LloydsBeacon item,int target,boolean valid){
            CoopEquipmentSmoke.act(r,h,kind,handle(r,h,item),target,valid);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-beacon-"),"0.3.2fix1",1006);
            if(args[1].equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                    LloydsBeacon c=(LloydsBeacon)a.belongings.artifact,d=(LloydsBeacon)b.belongings.misc;
                    check(c.level()==1&&c.coopCharge()==4&&c.coopCap()==4&&d.coopCharge()==0,"exact upgraded meter restore");
                    check(c.coopMarkerDepth()==1&&d.coopMarkerDepth()==1&&c.coopMarkerCell()!=d.coopMarkerCell(),"separate markers restored");
                    check(a.buff(LloydsBeacon.beaconRecharge.class)!=null&&b.buff(LloydsBeacon.beaconRecharge.class)!=null,"passives restored");
                    Bundle state=new Bundle();d.storeInBundle(state);
                    check(Math.abs(state.getFloat("partialcharge")-.399f)<.0001f,"fractional recharge restored");
                    d.charge(a,100);check(d.coopCharge()==0,"foreign recharge rejected after restore");
                    d.charge(b,5);check(d.coopCharge()==1,"fraction combines with actual owner recharge");
                    System.out.println("PASS native beacon fresh JVM, upgraded cap, personal markers and fractional recharge seat="+slot);
                }return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                CoopTransitionSmoke.clearThreats(r);
                Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                LloydsBeacon c=new LloydsBeacon(),d=new LloydsBeacon();c.identify(false);d.identify(false);
                check(c.collect(a.belongings.backpack)&&d.collect(b.belongings.backpack),"native beacon fixtures");
                CoopEquipmentSmoke.equip(r,a,c,CoopEquipment.ARTIFACT);CoopEquipmentSmoke.equip(r,b,d,CoopEquipment.MISC);
                Rat rat=fixture(r,slot);
                int src=a.pos,mate=b.pos,enemy=rat.pos;
                check(c.coopCharge()==0&&d.coopCharge()==0,"original empty meter");
                c.charge(b,100);check(c.coopCharge()==0,"foreign recharge rejected");
                CoopFirstShopSmoke.untilDue(r,a);float t=time(a),bt=time(b);
                act(r,a,Kind.BEACON_SET,c,0,true);
                check(c.coopMarkerCell()==src&&d.coopMarkerCell()==-1&&Math.abs(time(a)-t-1)<.001f
                        &&Math.abs(time(b)-bt)<.001f,"free private marker costs owner's turn only");
                act(r,b,Kind.BEACON_SET,d,0,false);
                c.fillBattleCharge();
                CoopEquipmentSmoke.act(r,a,Kind.CAST_BEACON,handle(r,b,d),enemy,false);
                act(r,a,Kind.CAST_BEACON,c,mate,false);
                Buff immunity=Buff.affect(a,MagicImmune.class,10);
                act(r,a,Kind.CAST_BEACON,c,enemy,false);immunity.detach();
                a.pos=src+r.floor.width();b.pos=src;r.party.refreshVision();
                act(r,a,Kind.BEACON_RETURN,c,0,false);
                check(c.coopCharge()==3,"occupied marker cannot consume charge");
                b.pos=mate;r.party.refreshVision();
                CoopFirstShopSmoke.untilDue(r,a);t=time(a);bt=time(b);
                act(r,a,Kind.BEACON_RETURN,c,0,true);
                check(a.pos==src&&b.pos==mate&&c.coopCharge()==0&&Math.abs(time(a)-t-1)<.001f
                        &&Math.abs(time(b)-bt)<.001f,"native return and independent clocks");
                c.fillBattleCharge();
                CoopFirstShopSmoke.untilDue(r,a);t=time(a);bt=time(b);
                act(r,a,Kind.CAST_BEACON,c,enemy,true);
                check(rat.pos!=enemy&&a.pos==src&&b.pos==mate&&c.level()==1&&c.coopCharge()==2&&d.coopCharge()==0
                        &&Math.abs(time(a)-t-1)<.001f&&Math.abs(time(b)-bt)<.001f,"native enemy zap and progression");
                rat.destroyWithoutRewards();r.party.refreshVision();
                act(r,b,Kind.BEACON_SET,d,0,true);
                CoopFirstShopSmoke.untilDue(r,a);t=time(a);bt=time(b);
                act(r,a,Kind.CAST_BEACON,c,src,true);
                check(a.pos!=src&&b.pos==mate&&c.coopMarkerCell()==src&&c.coopCharge()==1
                        &&Math.abs(time(a)-t-1)<.001f&&Math.abs(time(b)-bt)<.001f,"self displacement only");
                c.fillBattleCharge();d.charge(b,3);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                System.out.println("PASS native beacon set/return, enemy/self zap, private charge and clocks, occupied and invalid casts seat="+slot);
            }
        }
    }
}
