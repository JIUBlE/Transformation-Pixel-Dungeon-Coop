package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Real generated D1 plus a controlled hidden geometry and native target fixture. */
public final class CoopTalismanSmoke {
    public static final class Fixture {
        public int dir,door,trap,loot,offAxis;
        public Rat rat;
    }
    public static Fixture fixture(CoopGeneratedRun r,int slot){
        Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
        int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
        a.pos=c-2;b.pos=c-2-w;
        for(int dy=-3;dy<=3;dy++)Level.set(c-1+dy*w,Terrain.WALL,r.floor);
        Fixture q=new Fixture();
        q.dir=c+3;q.door=c-1;q.trap=c+1-w;q.loot=c+1+w;q.offAxis=c-3-2*w;
        Level.set(q.door,Terrain.SECRET_DOOR,r.floor);
        Level.set(q.offAxis,Terrain.SECRET_DOOR,r.floor);
        r.floor.setTrap(new PoisonDartTrap().hide(),q.trap);
        Level.set(q.trap,Terrain.SECRET_TRAP,r.floor);
        q.rat=new Rat();q.rat.pos=c+1;q.rat.HT=q.rat.HP=500;q.rat.state=q.rat.PASSIVE;
        r.floor.mobs.add(q.rat);Actor.addDelayed(q.rat,200f);
        r.floor.drop(new Gold(1),q.loot);
        for(int cell:new int[]{q.door,q.trap,q.loot,q.rat.pos,q.offAxis}){
            r.floor.discoverable[cell]=true;r.floor.visited[cell]=false;r.floor.mapped[cell]=false;
        }
        r.party.refreshVision();
        check(!a.fieldOfView[q.rat.pos]&&!b.fieldOfView[q.rat.pos]&&!a.fieldOfView[q.trap],"wall hides remote target and trap");
        return q;
    }
    private static float time(Hero h){return Actor.absoluteTime()+h.cooldown();}
    private static <T extends Buff> int count(Hero h,Class<T> cls){return h.buffs(cls).size();}
    private static float fraction(TalismanOfForesight t){
        Bundle b=new Bundle();t.storeInBundle(b);return b.getFloat("partialcharge");
    }
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-talisman-"),"0.3.2fix1",1006);
        if("read".equals(args[1])){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                TalismanOfForesight t=(TalismanOfForesight)a.belongings.artifact,m=(TalismanOfForesight)b.belongings.misc;
                check(t.coopCharge()==95&&t.level()==1&&m.coopCharge()==100
                        &&a.buff(TalismanOfForesight.Foresight.class)!=null&&b.buff(TalismanOfForesight.Foresight.class)!=null,"native charge/passive restore");
                check(count(a,TalismanOfForesight.CharAwareness.class)==1&&count(b,TalismanOfForesight.CharAwareness.class)==0
                        &&count(a,TalismanOfForesight.HeapAwareness.class)==1,"only actual owner gets native awareness after restart");
                TalismanOfForesight.CharAwareness awareness=a.buff(TalismanOfForesight.CharAwareness.class);
                Actor detected=Actor.findById(awareness.charID);
                check(detected instanceof Rat&&a.fieldOfView[((Rat)detected).pos]&&!b.fieldOfView[((Rat)detected).pos],"persisted private vision identity");
                float before=fraction(t);
                t.charge(b,2);check(t.coopCharge()==95&&fraction(t)==before,"foreign fractional charge rejected");
                t.charge(a,(1-before)/2f+.0001f);
                check(t.coopCharge()==96&&m.coopCharge()==100,"owner fractional meter restored");
                for(int i=0;i<300&&a.buff(TalismanOfForesight.CharAwareness.class)!=null;i++){
                    Actor next=r.driver.due();
                    if(next instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)next))==null)
                        CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)next),Kind.WAIT,-1);
                    CoopTransitionSmoke.advance(r);
                }
                check(a.buff(TalismanOfForesight.CharAwareness.class)==null&&!a.fieldOfView[((Rat)detected).pos],"native timed detection expires");
                System.out.println("PASS fresh JVM Talisman private vision, passive, charge and expiry seat="+slot);
            }return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            CoopTransitionSmoke.clearThreats(r);
            Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            TalismanOfForesight t=new TalismanOfForesight(),m=new TalismanOfForesight();
            t.identify(false);m.identify(false);
            check(t.collect(a.belongings.backpack)&&m.collect(b.belongings.backpack),"physical talismans");
            CoopEquipmentSmoke.equip(r,a,t,CoopEquipment.ARTIFACT);
            CoopEquipmentSmoke.equip(r,b,m,CoopEquipment.MISC);
            Fixture q=fixture(r,slot);
            check(!t.coopScryAllowed(a)&&!m.coopScryAllowed(b),"native empty meter disables scry");
            CoopEquipmentSmoke.act(r,a,Kind.SCRY_TALISMAN,handle(r,a,t),q.dir,false);
            t.fillBattleCharge();m.fillBattleCharge();
            // Both heroes have the passive: only the one actually seeing a
            // searchable hidden trap in radius receives the native warning.
            int matePos=b.pos;b.pos=q.trap+r.floor.width()-1;
            r.party.refreshVision();
            check(!a.fieldOfView[q.trap]&&b.fieldOfView[q.trap],"warning fixture personal visibility");
            a.buff(TalismanOfForesight.Foresight.class).checkAwareness();
            b.buff(TalismanOfForesight.Foresight.class).checkAwareness();
            check(a.buff(TalismanOfForesight.Foresight.class).icon()==BuffIndicator.NONE
                    &&b.buff(TalismanOfForesight.Foresight.class).icon()==BuffIndicator.FORESIGHT,"warning follows personal FOV not team union");
            b.pos=matePos;r.party.refreshVision();
            b.buff(TalismanOfForesight.Foresight.class).checkAwareness();
            // The partner had legitimately seen the trap from the fixture side,
            // but has not revealed or searched it. The actual scry still discovers it.
            check(t.coopScryAllowed(a)&&m.coopScryAllowed(b)&&t.coopRange()==5,"native aimed scan range");
            CoopEquipmentSmoke.act(r,a,Kind.SCRY_TALISMAN,handle(r,b,m),q.dir,false);
            CoopEquipmentSmoke.act(r,a,Kind.SCRY_TALISMAN,handle(r,a,t),a.pos,false);
            Buff immunity=Buff.affect(a,MagicImmune.class,10);
            CoopEquipmentSmoke.act(r,a,Kind.SCRY_TALISMAN,handle(r,a,t),q.dir,false);immunity.detach();
            t.cursed=true;CoopEquipmentSmoke.act(r,a,Kind.SCRY_TALISMAN,handle(r,a,t),q.dir,false);t.cursed=false;
            CoopFirstShopSmoke.untilDue(r,a);
            float at=time(a),bt=time(b);int id=handle(r,a,t);
            CoopEquipmentSmoke.act(r,a,Kind.SCRY_TALISMAN,id,q.dir,true);
            check(t.coopCharge()==95&&t.level()==1&&t.coopRange()==7&&m.coopCharge()==100&&m.level()==0
                    &&Math.abs(time(a)-at-1)<.001f&&Math.abs(time(b)-bt)<.001f,"native cost/upgrade and independent clocks");
            check(r.floor.map[q.door]==Terrain.DOOR&&r.floor.map[q.trap]==Terrain.TRAP&&r.floor.traps.get(q.trap).visible
                    &&r.floor.map[q.offAxis]==Terrain.SECRET_DOOR,"native discovery limited to exact cone");
            check(count(a,TalismanOfForesight.CharAwareness.class)==1&&count(b,TalismanOfForesight.CharAwareness.class)==0
                    &&count(a,TalismanOfForesight.HeapAwareness.class)==1&&q.rat.buff(TalismanOfForesight.CharDetectTracker.class)!=null
                    &&a.fieldOfView[q.rat.pos]&&!b.fieldOfView[q.rat.pos]&&r.floor.heroFOV[q.rat.pos],"owner timed awareness plus shared explored map");
            check(r.driver.journal().snapshot(slot).terrain()[q.door]==Terrain.DOOR
                    &&r.driver.journal().snapshot(1-slot).terrain()[q.trap]==Terrain.TRAP,"both maps disclose discovered terrain");
            check(!r.party.canUtility(a,Kind.SCRY_TALISMAN,id,q.dir),"old handle invalidated");
            t.charge(a,.25f);check(t.coopCharge()==95&&fraction(t)>=.5f&&fraction(t)<1,"native fractional charge");
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
            System.out.println("PASS native Talisman exact cone, hidden door/trap/rat/heap, private vision and upgrade/clock/guard seat="+slot);
        }
    }
}
