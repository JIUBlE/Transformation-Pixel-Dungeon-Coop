package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.PrecognitiveEye;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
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
            check(r.floor.visited[q.loot]&&!r.floor.mapped[q.loot]&&r.party.personalVisited(1-slot)[q.loot],
                    "native peer had seen shared-unmapped terrain before paid scan");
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
            verifyPersonalScanMemory(r,slot,q);
            check(r.party.personalMapped(slot)[q.loot]&&!r.party.personalMapped(1-slot)[q.loot],
                    "paid cone reveals own private memory even when global visited was already true");
            check(!r.party.canUtility(a,Kind.SCRY_TALISMAN,id,q.dir),"old handle invalidated");
            t.charge(a,.25f);check(t.coopCharge()==95&&fraction(t)>=.5f&&fraction(t)<1,"native fractional charge");
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
            System.out.println("PASS native Talisman exact cone, hidden door/trap/rat/heap, private vision and upgrade/clock/guard seat="+slot);
        }
    }

    public static void verifyPersonalScanMemory(CoopGeneratedRun r,int slot,Fixture q){
        check(r.party.personalMapped(slot)[q.door]&&r.party.personalMapped(slot)[q.trap]
                &&r.party.personalTerrain(slot)[q.door]==Terrain.DOOR&&!r.party.personalMapped(1-slot)[q.door]
                &&!r.party.personalMapped(1-slot)[q.trap],"actual paid native cone recorded only in reader's private mapping memory");
    }

    /** Native charging and actual attack delivery, both seat orientations. */
    public static final class EyeSmoke {
        public static PrecognitiveEye eye(int level){
            PrecognitiveEye t=new PrecognitiveEye();t.identify(false);t.level(level);t.fillBattleCharge();return t;
        }
        private static int exp(PrecognitiveEye t){Bundle b=new Bundle();t.storeInBundle(b);return b.getInt("exp");}
        private static float fraction(PrecognitiveEye t){Bundle b=new Bundle();t.storeInBundle(b);return b.getFloat("partialcharge");}
        private static int dodges(Hero h){
            PrecognitiveEye.MomentaryForesight b=h.buff(PrecognitiveEye.MomentaryForesight.class);return b==null?0:b.uses();
        }
        private static int passive(Hero h){
            for(Buff b:h.buffs())if(b.getClass().getSimpleName().equals("EyeRecharge"))return b.id();
            return -1;
        }
        private static Rat rat(CoopGeneratedRun r,Hero a,Hero b){
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            a.pos=c-1;b.pos=c-w;
            Rat rat=new Rat();rat.pos=c;rat.state=rat.PASSIVE;rat.HP=rat.HT=500;
            r.floor.mobs.add(rat);Actor.addDelayed(rat,200);
            r.party.refreshVision();return rat;
        }
        private static void block(CoopGeneratedRun r,Hero h,PrecognitiveEye t){
            long seq=r.party.inputs().lastSequence(r.party.slotOf(h));
            CoopEquipmentSmoke.act(r,h,Kind.ACTIVATE_EYE,handle(r,h,t),0,false);
            check(r.party.inputs().lastSequence(r.party.slotOf(h))>seq,"rejected sequence");
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-eye-"),"0.3.2fix1",1006);
            if("read".equals(args[1])){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                    PrecognitiveEye t=(PrecognitiveEye)a.belongings.artifact,m=(PrecognitiveEye)b.belongings.misc;
                    check(t.level()==2&&m.level()==0&&t.coopCharge()==80&&m.coopCharge()==100&&dodges(a)==1&&dodges(b)==0,
                            "exact native eye charge, level, stored dodge and peer restore");
                    check(passive(a)>0&&passive(b)>0&&passive(a)!=passive(b),"restored owner passive actor identities");
                    float f=fraction(t);check(f>0&&f<1,"native fractional restoration");
                    t.charge(b,1);check(t.coopCharge()==80&&fraction(t)==f,"foreign meter blocked");
                    t.charge(a,(1-f)/3f+.0001f);check(t.coopCharge()==81,"restored owner fractional charge");
                    Rat rat=null;for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:r.floor.mobs)if(mob instanceof Rat)rat=(Rat)mob;
                    check(rat!=null,"restored native hostile");
                    int hp=a.HP;check(!rat.attack(a)&&a.HP==hp&&dodges(a)==0&&dodges(b)==0,"restored dodge is spent by native attack exactly once");
                    CoopEquipmentSmoke.act(r,a,Kind.ACTIVATE_EYE,handle(r,a,t),0,true);
                    check(dodges(a)==1&&dodges(b)==0,"continued native activation after restore");
                    System.out.println("PASS fresh JVM native eye stored dodge, fractional recharge, owner passive and continuation seat="+slot);
                }return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                CoopTransitionSmoke.clearThreats(r);
                Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                PrecognitiveEye t=eye(1),m=eye(0);
                check(t.collect(a.belongings.backpack)&&m.collect(b.belongings.backpack),"physical eyes");
                block(r,a,t);
                CoopEquipmentSmoke.equip(r,a,t,CoopEquipment.ARTIFACT);
                CoopEquipmentSmoke.equip(r,b,m,CoopEquipment.MISC);
                Rat rat=rat(r,a,b);
                check(passive(a)>0&&passive(b)>0,"native attached recharge actors");
                t.clearBattleCharge();block(r,a,t);t.fillBattleCharge();m.fillBattleCharge();
                CoopEquipmentSmoke.act(r,a,Kind.ACTIVATE_EYE,handle(r,b,m),0,false);
                Buff immunity=Buff.affect(a,MagicImmune.class,10);block(r,a,t);immunity.detach();
                t.cursed=true;block(r,a,t);t.cursed=false;
                CoopFirstShopSmoke.untilDue(r,a);
                float at=time(a),bt=time(b);int id=handle(r,a,t);
                CoopEquipmentSmoke.act(r,a,Kind.ACTIVATE_EYE,id,0,true);
                check(t.coopCharge()==80&&m.coopCharge()==100&&dodges(a)==1&&dodges(b)==0
                        &&Math.abs(time(a)-at)<.001f&&Math.abs(time(b)-bt)<.001f,"native zero-time private charge and one dodge");
                check(!r.party.canUtility(a,Kind.ACTIVATE_EYE,id,0),"stale private handle invalidated");
                CoopEquipmentSmoke.act(r,a,Kind.ACTIVATE_EYE,handle(r,a,t),0,true);
                check(dodges(a)==2&&t.coopCharge()==60&&!t.coopActivateAllowed(a),"native +1 two dodge capacity");
                block(r,a,t);
                Char.hit(b,a,false);check(dodges(a)==2,"ally hit check does not consume stored dodge");
                int hp=a.HP;check(!rat.attack(a)&&a.HP==hp&&dodges(a)==1&&dodges(b)==0,"native enemy attack consumed one owner dodge");
                check(!rat.attack(a)&&a.HP==hp&&dodges(a)==0&&dodges(b)==0,"second native dodge consumed");
                // Independent ordinary evasion grants native XP; a curse overrides it.
                t.onHeroGainExp(1.9f,b);check(exp(t)==0,"foreign experience rejected");
                t.onHeroGainExp(1.9f,a);check(exp(t)==190&&m.level()==0,"owner experience applied");
                Buff focus=Buff.affect(a,MonkEnergy.MonkAbility.Focus.FocusBuff.class);
                check(!Char.hit(rat,a,false)&&t.level()==2&&exp(t)==0&&m.level()==0,"native natural dodge awards upgrade only to defender");
                t.cursed=true;check(Char.hit(rat,a,false),"native cursed eye overrides guaranteed ordinary evasion");t.cursed=false;focus.detach();
                // Pause only one owner's recharge with native locked-floor allowance.
                t.clearBattleCharge();m.clearBattleCharge();LockedFloor lock=Buff.affect(a,LockedFloor.class);lock.removeTime(100);r.floor.locked=true;
                for(int i=0;i<80&&m.coopCharge()<2;i++){
                    Actor due=r.driver.due();if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                        CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                    CoopTransitionSmoke.advance(r);
                }
                check(t.coopCharge()==0&&fraction(t)==0&&m.coopCharge()>=2,"native recharge only obeys actual owner's lock");
                lock.detach();r.floor.locked=false;t.fillBattleCharge();m.fillBattleCharge();
                CoopEquipmentSmoke.act(r,a,Kind.ACTIVATE_EYE,handle(r,a,t),0,true);
                t.charge(a,.1f);check(t.coopCharge()==80&&fraction(t)>0&&fraction(t)<1,"native fractional charge before checkpoint");
                CoopWorldJournal.InventoryItem row=null;
                for(CoopWorldJournal.InventoryItem it:r.driver.journal().snapshot(slot).inventory)if("PrecognitiveEye".equals(it.knownType))row=it;
                check(row!=null&&row.eyeCharge==80&&row.eyeCapacity==3&&row.eyeDodges==1&&row.eyeActivateAllowed,"private owner projection");
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                System.out.println("PASS native eye zero-time, dodge, curse, XP, lock allowance and private projection seat="+slot);
            }
        }
    }
}
