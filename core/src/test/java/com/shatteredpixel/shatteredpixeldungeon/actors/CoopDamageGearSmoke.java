package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.badlogic.gdx.utils.JsonReader;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.dm400.Routine;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.dm400.HoneyComb;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.Drone;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.dm400.Discharge_Gas;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.dm400.Discharge_Gas.DM400Gas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.DamageGear;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.watabou.utils.Bundle;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.act;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Diagnostic fixture only: DM400 admission remains closed in production. */
public final class CoopDamageGearSmoke {
    private static float time(Hero h){return Actor.absoluteTime()+h.cooldown();}
    private static void near(float actual,float expected,String label){
        check(Math.abs(actual-expected)<.001f,label+" expected="+expected+" actual="+actual);
    }
    public static void fixture(CoopGeneratedRun r,int seat){
        CoopRogueSmoke.QuickToolSmoke.fixture(r,seat);
        for(Hero h:r.party.heroes()){
            h.HT=100;h.HP=30;
            DamageGear gear=new DamageGear();gear.identify(false);gear.quantity(2);
            check(gear.collect(h.belongings.backpack),"physical native repair stack");
            gear.setNormalDurability(41f);
        }
        r.party.refreshVision();
    }
    static DamageGear gear(Hero h){return h.belongings.getItem(DamageGear.class);}
    private static void fix(CoopGeneratedRun r,Hero h,Hero peer,DamageGear gear,int expected){
        CoopFirstShopSmoke.untilDue(r,h);
        float now=time(h),peerTime=time(peer);
        int hp=h.HP,php=peer.HP,q=gear.quantity(),handle=handle(r,h,gear);
        int peerQty=count(peer,DamageGear.class);float peerDur=gear(peer).normalDurabilityLeft();
        long commits=h.actionSpendCount(),peerCommits=peer.actionSpendCount();
        check(r.party.damageGearFixAllowed(h,gear)&&!r.party.damageGearFixAllowed(peer,gear),"private permission");
        act(r,h,Kind.FIX_DAMAGE_GEAR,handle,0,true);
        near(time(h)-now,1f,"native one-turn repair");
        near(time(peer),peerTime,"other actor not charged");
        check(h.HP==Math.min(h.HT,hp+expected)&&peer.HP==php
                &&h.actionSpendCount()==commits+1&&peer.actionSpendCount()==peerCommits,
                "only actual owner receives original native healing/one action");
        check(count(h,DamageGear.class)==q-1&&count(peer,DamageGear.class)==peerQty
                &&gear(peer).normalDurabilityLeft()==peerDur,"one physical unit, foreign stack unchanged");
        if(q>1){
            check(h.belongings.backpack.contains(gear),"remaining physical stack");
            near(gear.normalDurabilityLeft(),100f,"native remaining stack durability reset");
            Bundle state=new Bundle();gear.storeInBundle(state);
            DamageGear restored=new DamageGear();restored.restoreFromBundle(state);
            check(restored.quantity()==q-1,"native item state stores consumed quantity");
            near(restored.normalDurabilityLeft(),100f,"native item state stores reset durability");
        }else check(!h.belongings.backpack.contains(gear),"last physical item gone");
        for(int seat=0;seat<2;seat++){
            CoopWorldJournal.Frame f=r.driver.journal().snapshot(seat);
            check(f.event.kind==Kind.FIX_DAMAGE_GEAR&&f.event.targetId==-1&&f.event.targetCell==-1,"private handle never disclosed as target");
            CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(f,true,-1)),seat);
        }
        act(r,h,Kind.FIX_DAMAGE_GEAR,handle,0,false);
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-gear-actor-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            fixture(r,seat);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            DamageGear own=gear(h),foreign=gear(peer);
            act(r,h,Kind.FIX_DAMAGE_GEAR,handle(r,peer,foreign),0,false);
            check(!r.party.canUtility(h,Kind.FIX_DAMAGE_GEAR,handle(r,h,own),1),"malformed amount denied");
            peer.heroClass=HeroClass.WARRIOR;
            act(r,peer,Kind.FIX_DAMAGE_GEAR,handle(r,peer,foreign),0,false);
            peer.heroClass=HeroClass.DM400;
            fix(r,h,peer,own,3);
            CoopFirstShopSmoke.untilDue(r,h);h.HP=h.HT;
            fix(r,h,peer,own,5); // still consumes at full health
            DamageGear unlimited=new DamageGear();unlimited.level(5);unlimited.levelKnown=false;
            unlimited.cursedKnown=false;unlimited.cursed=true;
            check(unlimited.collect(h.belongings.backpack),"native unknown repair gear");
            CoopFirstShopSmoke.untilDue(r,h);h.HP=10;
            check(unlimited.durabilityPerUse()==0f,"native infinite uses, zero durability cost");
            fix(r,h,peer,unlimited,50); // cap, not an artificial divide-by-zero gate
            System.out.println("PASS native DamageGear repair, owner, original time and physical stack, seat="+seat);
        }
    }

    /** True DM400 Gas crown selection, original rays, delayed cloud actor and per-owner state. */
    public static final class GasCrownSmoke {
        public static final class Fixture {
            public int center, first, second, hidden, invisible, drone, baseDamage;
        }
        private static Gnoll enemy(CoopGeneratedRun r,int cell) {
            Gnoll g=new Gnoll();g.pos=cell;g.HP=g.HT=100;g.state=g.PASSIVE;
            GameScene.add(g,90f);
            return g;
        }
        public static Fixture fixture(CoopGeneratedRun r,int seat,boolean actual) {
            if(actual){
                CoopTransitionSmoke.clearThreats(r);
                for(Hero h:r.party.heroes())
                    check(h.heroClass==HeroClass.DM400&&h.belongings.artifact instanceof InstructionTool,
                            "real native DM400 class and artifact in diagnostic restore branch");
            }else CoopRogueSmoke.QuickToolSmoke.fixture(r,seat);
            for(Hero h:r.party.heroes())h.upLevel(30-h.lvl);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-3);CoopFirstShopSmoke.moveFixture(r,p,c-2);
            int depth=Dungeon.depth;Dungeon.depth=20;
            check(r.party.ledger().registerBoss(20,0,62145),"native boss receipt for one physical crown fixture");
            r.floor.drop(new KingsCrown(),h.pos);
            int crown=-1;
            for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(seat).visibleHeaps)
                if(heap.cell==h.pos)crown=heap.itemHandle;
            act(r,h,Kind.PICKUP_ITEM,crown,0,true);Dungeon.depth=depth;
            check(r.party.crownUnlocked(),"actual crown pickup");
            h.viewDistance=2;p.viewDistance=8;
            Fixture f=new Fixture();f.center=c;f.baseDamage=1+Dungeon.scalingDepth()/5;f.first=c-1;f.second=c-3+2*w;f.hidden=c+3;f.invisible=c-3-w;f.drone=c-3+w;
            enemy(r,f.first);enemy(r,f.second);enemy(r,f.hidden);
            Gnoll unseen=enemy(r,f.invisible);Buff.affect(unseen,Invisibility.class,80f);
            InstructionTool.Drone drone=new InstructionTool.Drone();
            drone.initializeCoopOwner(p);drone.pos=f.drone;drone.followHero();GameScene.add(drone,90f);
            Buff.affect(h,Weakness.class,70f);Buff.affect(p,Weakness.class,70f);
            Buff.affect(h,Invisibility.class,70f);Buff.affect(p,Invisibility.class,70f);
            r.party.refreshVision();
            check(h.fieldOfView[f.first]&&h.fieldOfView[f.second]&&!h.fieldOfView[f.hidden]&&p.fieldOfView[f.hidden],
                    "own and peer-only native FOV are genuinely distinct");
            check(h.fieldOfView[f.invisible]&&unseen.invisible>0,"invisible native enemy in personal geometric FOV");
            return f;
        }
        private static void rank(CoopGeneratedRun r,Hero h,Talent talent,int points){
            for(int n=0;n<points;n++){
                act(r,h,Kind.UPGRADE_TALENT,talent.ordinal()+1,n,true);
                check(h.pointsInTalent(talent)==n+1,"actual crown talent rank");
            }
        }
        private static void choose(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            act(r,h,Kind.CHOOSE_ARMOR_ABILITY,2,0,true);
            check(h.armorAbility instanceof Discharge_Gas&&h.belongings.armor instanceof ClassArmor
                    &&r.party.armorAbilityIndex(h)==2&&!r.party.armorTargeting(h)
                    &&p.armorAbility==null,"actual untargeted native crown choice");
            check(!r.party.canUpgradeCoopTalent(p,Talent.DEADLY_GAS.ordinal()+1,0),"cannot upgrade unchosen peer gas talent");
            rank(r,h,Talent.OVER_TIME,2);rank(r,h,Talent.DEADLY_GAS,3);
            rank(r,h,Talent.DISCHARGE_HAPPY,2);rank(r,h,Talent.HEROIC_ENERGY,1);
        }
        private static DM400Gas gas(CoopGeneratedRun r){return (DM400Gas)r.floor.blobs.get(DM400Gas.class);}
        private static void tick(CoopGeneratedRun r,DM400Gas gas){
            for(int i=0;i<2000;i++){
                Actor due=r.driver.due();
                if(due==gas){CoopTransitionSmoke.advance(r);return;}
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
            throw new AssertionError("native scheduled gas actor never due");
        }
        private static boolean hazard(CoopWorldJournal.Frame frame,int cell){
            int[] hz=frame.hazards();
            for(int i=0;i<hz.length;i+=2)if(hz[i]==cell&&(hz[i+1]&4)!=0)return true;
            return false;
        }
        private static void launch(CoopGeneratedRun r,int seat,Fixture f){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            act(r,p,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,false);
            if(seat==1){
                for(int slot=0;slot<2;slot++)
                    check(r.party.inputs().submit(slot,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1,0),
                            "two actual friendly-fire consents");
                check(r.party.friendlyFire(),"native gas immunity also exercised with friendly fire enabled");
            }
            CoopFirstShopSmoke.untilDue(r,h);
            ClassArmor armor=(ClassArmor)h.belongings.armor;armor.charge=100f;
            float start=time(h),other=time(p),cost=h.armorAbility.chargeUse(h);long n=h.actionSpendCount();
            check(h.buff(Weakness.class)!=null&&p.buff(Weakness.class)!=null&&h.invisible>0&&p.invisible>0,
                    "actual personal negative and concealment effects before cast");
            act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
            DM400Gas gas=gas(r);
            int end=5+(int)(50f*(1+1.15f*2));
            check(gas!=null&&gas.cur[h.pos]==10&&gas.cur[p.pos]==5&&gas.cur[f.drone]==5
                    &&gas.cur[f.first]==end&&gas.cur[f.second]==end&&gas.cur[f.hidden]==0&&gas.cur[f.invisible]==0
                    &&gas.volume==20+2*end&&gas.provenOwnerAt(f.first)==h&&gas.provenOwnerAt(f.second)==h,
                    "original STOP_TARGET rays, exact volume, endpoint and owner-only target eligibility");
            near(cost,35f*.88f,"actual heroic energy discount");
            near(armor.charge,100f-cost,"private native class armor charge");near(time(h)-start,1f,"native one turn");
            near(time(p),other,"peer actor clock untouched");
            check(h.actionSpendCount()==n+1&&h.buff(Weakness.class)==null&&h.invisible==0
                    &&p.buff(Weakness.class)!=null&&p.invisible>0&&p.buff(Haste.class)==null&&h.buff(Haste.class)!=null,
                    "original private purge, concealment and haste");
            near(h.buff(Haste.class).cooldown(),4f,"rank-two native haste duration");
            for(int slot=0;slot<2;slot++){
                CoopWorldJournal.Frame view=r.driver.journal().snapshot(slot);
                check(view.event.kind==Kind.ACTIVATE_ARMOR_ABILITY&&view.event.targetId==-1&&view.event.targetCell==-1
                        &&hazard(view,f.first)&&!hazard(view,f.hidden),"native cast and no peer-only gas projection");
                int[] edges=view.event.castTrace();
                check(edges.length>0,"native gas visual receipt");
                for(int cell:edges)check(r.party.heroes()[slot].fieldOfView[cell]&&cell!=f.hidden&&cell!=f.invisible,
                        "cosmetic gas trace clips to actual viewer and eligible rays");
                CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(view,true,-1)),slot);
            }
        }
        private static void damage(CoopGeneratedRun r,int seat,Fixture f){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Char first=Actor.findChar(f.first),second=Actor.findChar(f.second),drone=Actor.findChar(f.drone);
            check(first instanceof Gnoll&&second instanceof Gnoll&&drone instanceof InstructionTool.Drone,"native targets and drone on actual rays");
            int ownHP=h.HP,peerHP=p.HP,droneHP=drone.HP,firstHP=first.HP,secondHP=second.HP;
            long before=r.party.combatStats().run(seat).dealt,peerBefore=r.party.combatStats().run(1-seat).dealt;
            int damage=1+Dungeon.scalingDepth()/5+3;
            tick(r,gas(r));
            check(first.HP==firstHP-damage&&second.HP==secondHP-damage
                    &&r.party.combatStats().run(seat).dealt-before==2*damage&&r.party.combatStats().run(1-seat).dealt==peerBefore,
                    "two native delayed physical hits and actual owning output");
            check(h.HP==ownHP&&p.HP==peerHP&&drone.HP==droneHP,"native hero and owned drone intrinsic immunity");
        }
        private static void mixed(CoopGeneratedRun r,int seat,Fixture f){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            act(r,p,Kind.CHOOSE_ARMOR_ABILITY,2,0,true);
            rank(r,p,Talent.DEADLY_GAS,1);
            DM400Gas gas=gas(r);gas.fullyClear();
            // Explicit controlled real native cloud seeds, used only to isolate
            // the independent/mixed-source damage rule at a scheduler boundary.
            GameScene.add(DM400Gas.seedFromDM400Cast(f.first,250,h));
            GameScene.add(DM400Gas.seedFromDM400Cast(f.first,250,p));
            GameScene.add(DM400Gas.seedFromDM400Cast(f.second,500,p));
            check(gas.provenOwnerAt(f.first)==null&&gas.provenOwnerAt(f.second)==p,"mixed versus separate native cell ownership");
            Char first=Actor.findChar(f.first),second=Actor.findChar(f.second);
            int firstHP=first.HP,secondHP=second.HP,base=1+Dungeon.scalingDepth()/5;
            long oldH=r.party.combatStats().run(seat).dealt,oldP=r.party.combatStats().run(1-seat).dealt;
            tick(r,gas);
            check(first.HP==firstHP-base&&second.HP==secondHP-base-1
                    &&r.party.combatStats().run(seat).dealt==oldH&&r.party.combatStats().run(1-seat).dealt-oldP==base+1,
                    "mixed cell ordinary base damage, separate peer native rank and no false credit");
            Bundle b=new Bundle();gas.storeInBundle(b);
            DM400Gas restored=new DM400Gas();restored.restoreFromBundle(b);
            check(java.util.Arrays.equals(gas.cur,restored.cur)&&restored.provenOwnerAt(f.second)==p
                    &&restored.provenOwnerAt(f.first)==null,"native per-cell bundle stores mixed ownership and volumes");
        }
        private static void empty(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            gas(r).fullyClear();CoopTransitionSmoke.clearThreats(r);
            CoopFirstShopSmoke.untilDue(r,h);
            ClassArmor armor=(ClassArmor)h.belongings.armor;armor.charge=100;
            Buff.affect(h,Weakness.class,10f);Buff.affect(p,Weakness.class,10f);
            float q=time(h),peerTime=time(p),cost=h.armorAbility.chargeUse(h);
            act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
            check(gas(r).volume==0&&h.buff(Weakness.class)==null&&p.buff(Weakness.class)!=null
                    &&h.buff(Haste.class)!=null,"original empty-room activation still provides own treatment");
            near(time(h)-q,1f,"empty activation original turn");near(time(p),peerTime,"empty activation peer untouched");
            near(armor.charge,100f-cost,"empty original charge");
        }
        private static Bundle proof(CoopGeneratedRun r,int seat,Fixture f){
            Hero h=r.party.heroes()[seat];DM400Gas gas=gas(r);
            Bundle b=r.checkpoint();Bundle proof=new Bundle();
            proof.put("first",f.first);proof.put("second",f.second);proof.put("hidden",f.hidden);
            proof.put("invisible",f.invisible);proof.put("drone",f.drone);proof.put("center",f.center);
            proof.put("cloudId",gas.id());proof.put("volume",gas.volume);proof.put("cur",gas.cur);
            proof.put("cloudClock",gas.cooldown());proof.put("hasteId",h.buff(Haste.class).id());
            proof.put("hasteClock",h.buff(Haste.class).cooldown());proof.put("charge",((ClassArmor)h.belongings.armor).charge);
            b.put("gasCrownProof",proof);return b;
        }
        private static void read(CoopGeneratedRun r,int seat,Bundle proof){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];DM400Gas gas=gas(r);
            Fixture f=new Fixture();f.first=proof.getInt("first");f.second=proof.getInt("second");
            f.hidden=proof.getInt("hidden");f.invisible=proof.getInt("invisible");f.drone=proof.getInt("drone");f.center=proof.getInt("center");
            check(h.heroClass==HeroClass.DM400&&h.armorAbility instanceof Discharge_Gas&&h.pointsInTalent(Talent.DEADLY_GAS)==3
                    &&gas.id()==proof.getInt("cloudId")&&gas.volume==proof.getInt("volume")
                    &&java.util.Arrays.equals(gas.cur,proof.getIntArray("cur"))&&gas.provenOwnerAt(f.first)==h
                    &&gas.provenOwnerAt(f.second)==h&&h.buff(Haste.class).id()==proof.getInt("hasteId")
                    &&h.buff(Weakness.class)==null&&p.buff(Weakness.class)!=null,
                    "fresh JVM native class ability, per-cell provenance and private purge/haste state");
            near(gas.cooldown(),proof.getFloat("cloudClock"),"fresh gas actor clock");
            near(h.buff(Haste.class).cooldown(),proof.getFloat("hasteClock"),"fresh haste actor clock");
            near(((ClassArmor)h.belongings.armor).charge,proof.getFloat("charge"),"fresh own class armor charge");
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
            r.party.refreshVision();damage(r,seat,f);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String phase=args.length>1?args[1]:"live";
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-gas-crown-"),"0.3.2fix1",1006);
            if("read".equals(phase)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                    Bundle root=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){read(r,seat,root.getBundle("gasCrownProof"));}
                }
            }else{
                boolean actual="write".equals(phase);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual?HeroClass.DM400:HeroClass.WARRIOR,actual?HeroClass.DM400:HeroClass.MAGE)){
                    Fixture f=fixture(r,seat,actual);choose(r,seat);launch(r,seat,f);
                    if(actual){try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(proof(r,seat,f));}}
                    else{damage(r,seat,f);mixed(r,seat,f);empty(r,seat);}
                }
            }
            System.out.println("PASS actual DM400 Discharge_Gas "+phase+" seat="+seat);
        }
    }

    public static final class DM400ArmorSmoke{
        static float time(Hero h){return Actor.absoluteTime()+h.cooldown();}
        static void near(float a,float b,String m){check(Math.abs(a-b)<.001f,m+" "+a+" vs "+b);}
        static ClassArmor armor(Hero h){return (ClassArmor)h.belongings.armor;}
        static Drone drone(Hero h){return InstructionTool.coopDrones(h).get(0);}
        static void rank(CoopGeneratedRun r,Hero h,Talent t,int n){
            for(int i=0;i<n;i++)act(r,h,Kind.UPGRADE_TALENT,t.ordinal()+1,i,true);
        }
        public static void fixture(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);
            Hero a=r.party.heroes()[seat],b=r.party.heroes()[1-seat];
            for(Hero h:r.party.heroes()){
                check(h.heroClass==HeroClass.DM400&&h.belongings.artifact instanceof InstructionTool,"actual DM400 starter");
                h.upLevel(30-h.lvl);
            }
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,a,c-1);CoopFirstShopSmoke.moveFixture(r,b,c-w);r.party.refreshVision();
            int depth=Dungeon.depth;Dungeon.depth=20;
            check(r.party.ledger().registerBoss(20,0,62145),"controlled boss receipt for one original Crown");
            r.floor.drop(new KingsCrown(),a.pos);
            int id=-1;
            for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(seat).visibleHeaps)if(heap.cell==a.pos)id=heap.itemHandle;
            act(r,a,Kind.PICKUP_ITEM,id,0,true);Dungeon.depth=depth;
            check(r.party.crownUnlocked(),"actual crown picked up");
            for(Hero h:r.party.heroes()){
                InstructionTool t=h.belongings.getItem(InstructionTool.class);
                act(r,h,Kind.DRONE_MAKE,handle(r,h,t),0,true);drone(h).state=drone(h).PASSIVE;
            }
            r.party.refreshVision();
        }
        public static void choices(CoopGeneratedRun r,int seat){
            Hero a=r.party.heroes()[seat],b=r.party.heroes()[1-seat];
            act(r,a,Kind.CHOOSE_ARMOR_ABILITY,1,0,true);act(r,b,Kind.CHOOSE_ARMOR_ABILITY,3,0,true);
            check(a.armorAbility instanceof Routine&&b.armorAbility instanceof HoneyComb,"actual separate original Crown skills");
            rank(r,a,Talent.OVER_EXTEND,1);rank(r,a,Talent.TERROR_MACH,2);rank(r,a,Talent.STRONG_PERSERVE,2);
            rank(r,b,Talent.PROCESS_EXTEND,2);rank(r,b,Talent.GLORIOUS_DEAD,2);rank(r,b,Talent.UPON_WAVE,2);
            // Original Crown starts at 50; explicitly controlled charge to cover
            // 90-cost HoneyComb without changing the original class balance.
            armor(a).charge=100;armor(b).charge=100;
        }
        static void save(CoopGeneratedRun r,int seat,String path)throws Exception{
            fixture(r,seat);choices(r,seat);
            Hero a=r.party.heroes()[seat],b=r.party.heroes()[1-seat];
            CoopFirstShopSmoke.untilDue(r,a);
            float start=time(a),other=time(b),speed=a.speed(),delay=a.attackDelay(),peerSpeed=b.speed(),peerDelay=b.attackDelay(),charge=armor(a).charge;
            act(r,a,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
            near(time(a)-start,4,"original four-turn Routine");near(time(b),other,"peer clock unchanged");near(armor(a).charge,charge-50,"original 50 charge");
            check(a.buff(Routine.OverLoad.class)!=null&&a.buff(Routine.preOverLoad.class)!=null&&b.buff(Routine.OverLoad.class)==null,"owner-only native overload");
            near(a.speed(),2*speed,"native movement multiplier");near(a.attackDelay(),delay/2,"native attack delay");near(b.speed(),peerSpeed,"peer movement unaffected");near(b.attackDelay(),peerDelay,"peer attack unaffected");
            check(a.buff(Barrier.class)!=null&&a.buff(Barrier.class).shielding()==(int)(a.HT*.1)
                    &&drone(a).buff(Barrier.class)!=null&&drone(a).buff(Barrier.class).shielding()==(int)(drone(a).HT*.1)
                    &&b.buff(Barrier.class)==null&&drone(b).buff(Barrier.class)==null,"physical native owner-only shields");
            Gnoll enemy=new Gnoll();enemy.HP=enemy.HT=300;enemy.state=enemy.PASSIVE;
            enemy.pos=CoopTransitionSmoke.adjacent(r.floor,a.pos);
            GameScene.add(enemy,.1f);r.party.refreshVision();
            boolean feared=false;int peerActions=0;
            for(int n=0;n<800;n++){
                Actor due=r.driver.due();if(due==a)break;
                if(due==b)peerActions++;
                CoopWandAreaSmoke.next(r);
                Terror fear=enemy.buff(Terror.class);
                if(fear!=null&&fear.object==a.id()&&enemy.buff(Routine.TerrorCd.class)!=null)feared=true;
            }
            check(feared&&peerActions>=2,"actual mob scheduler sees real overload caster, another hero acts during 4-turn lock");
            CoopFirstShopSmoke.untilDue(r,b);start=time(b);other=time(a);charge=armor(b).charge;
            act(r,b,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
            near(time(b)-start,1,"original HoneyComb one turn");near(time(a),other,"other actor clock unchanged");near(armor(b).charge,charge-90,"original 90 charge");
            check(b.buff(HoneyComb.HoneyCombBuff.class)!=null&&a.buff(HoneyComb.HoneyCombBuff.class)==null,"actual own native HoneyComb");
            // Explicit controlled HP loss and lethal damage, actual native death effect.
            a.HP=a.HT/2;b.HP=b.HT/2;
            int ph=a.HP,hp=b.HP,heal=(int)(b.HT*(.04f+.005f*b.pointsInTalent(Talent.GLORIOUS_DEAD)));
            Drone dying=drone(b),peer=drone(a);int droneId=dying.id(),peerId=peer.id();
            dying.damage(dying.HP+1000,new Object(),DamageTag.PHYSICAL);
            check(Actor.findById(droneId)==null&&Actor.findById(peerId)==peer&&b.HP==hp+heal&&a.HP==ph
                    &&b.buff(ArtifactRecharge.class)!=null&&a.buff(ArtifactRecharge.class)==null,"native owned drone death heals only its actual caster with original recharge");
            CoopTransitionSmoke.untilHero(r);
            Bundle proof=new Bundle();
            proof.put("overload",a.buff(Routine.OverLoad.class).id());proof.put("overloadClock",a.buff(Routine.OverLoad.class).cooldown());
            proof.put("honey",b.buff(HoneyComb.HoneyCombBuff.class).id());proof.put("honeyClock",b.buff(HoneyComb.HoneyCombBuff.class).cooldown());
            proof.put("enemy",enemy.id());proof.put("peerDrone",peerId);
            Bundle root=r.checkpoint();root.put("dmArmorProof",proof);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
            System.out.println("PASS real DM400 Routine 4-turn lock, peer decisions, native Terror source, HoneyComb drone death/recharge seat="+seat);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-dm400-armor-"),"0.3.2fix1",1006);
            if("write".equals(args[1]))try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.DM400,HeroClass.DM400)){save(r,seat,args[2]);}
            else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                Bundle root=store.read(),proof=root.getBundle("dmArmorProof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    Hero a=r.party.heroes()[seat],b=r.party.heroes()[1-seat];
                    Buff ol=a.buff(Routine.OverLoad.class),hc=b.buff(HoneyComb.HoneyCombBuff.class);
                    check(ol!=null&&hc!=null&&ol.id()==proof.getInt("overload")&&hc.id()==proof.getInt("honey")
                            &&a.armorAbility instanceof Routine&&b.armorAbility instanceof HoneyComb&&a.buff(HoneyComb.HoneyCombBuff.class)==null&&b.buff(Routine.OverLoad.class)==null
                            &&Actor.findById(proof.getInt("peerDrone"))==drone(a)&&InstructionTool.coopDrones(b).isEmpty(),"fresh JVM restores exact active owner and lost drone");
                    near(ol.cooldown(),proof.getFloat("overloadClock"),"exact overload clock");near(hc.cooldown(),proof.getFloat("honeyClock"),"exact HoneyComb clock");
                    check(((Mob)Actor.findById(proof.getInt("enemy"))).buff(Routine.TerrorCd.class)!=null,"native once-per-monster cooldown persisted");
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    for(int n=0;n<2500&&(a.buff(Routine.OverLoad.class)!=null||b.buff(HoneyComb.HoneyCombBuff.class)!=null);n++)CoopWandAreaSmoke.next(r);
                    check(a.buff(Routine.OverLoad.class)==null&&b.buff(HoneyComb.HoneyCombBuff.class)==null,"actual natural expiry");
                    System.out.println("PASS actual DM400 Routine/HoneyComb fresh JVM and natural expiry seat="+seat);
                }
            }
        }
    }
    
}
