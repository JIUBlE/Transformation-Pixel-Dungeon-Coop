package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.*;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.WondrousResin;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wondrous;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.lang.reflect.Method;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;

/** Real ordinary weapon-origin curse selection, never a Crown substitute. */
public final class CoopWondrousWeaponSmoke {
    public static boolean positive(String k){return k.startsWith("Positive");}
    public static boolean transformed(String k){return k.startsWith("Transform");}
    static final long MASK=(1L<<48)-1L,MULT=0x5DEECE66DL,INV=0xDFE05BCB1365L,ADD=11;
    static final long TRACE_SEED=123456789123L;
    /** Only used in the discarded calibration JVM. Every acceptance JVM uses
     * the exact original Wondrous class and one genuine scheduled strike. */
    static final class TraceWondrous extends Wondrous {
        long at=-1;
        @Override public int proc(Weapon weapon,Char attacker,Char defender,int damage){
            at=Random.coopBaseState();
            return super.proc(weapon,attacker,defender,damage);
        }
    }
    public static Bundle fixture(CoopGeneratedRun r,int seat,String kind,boolean trace)throws Exception{
        CoopTransitionSmoke.clearThreats(r);
        if(kind.equals("NegativeInterFloorEarlier")){
            com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition exit=CoopTransitionSmoke.stair(r.floor,
                    com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT);
            CoopTransitionSmoke.place(r,exit);CoopTransitionSmoke.untilHero(r);CoopTransitionSmoke.vote(r,exit);
            check(r.party.votedTransition()==exit&&r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==2,
                    "actual two-seat descent to generated depth2");
            CoopTransitionSmoke.clearThreats(r);
        }
        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
        Weapon weapon=(Weapon)h.belongings.weapon;
        check(weapon!=null&&!weapon.unique&&r.party.ownerOf(weapon)==h,"actual starter physical nonunique weapon");
        weapon.identify();weapon.enchant(trace?new TraceWondrous():new Wondrous());weapon.cursed=weapon.cursedKnown=true;
        h.quickSlots().setSlot(0,weapon);
        h.HP=kind.equals("ExplosionDown")?1:60;h.HT=100;p.HP=p.HT=100;
        WondrousResin resin=new WondrousResin();resin.level(3);resin.identify();
        Hero resinOwner=positive(kind)?h:p;
        check(resin.collect(resinOwner.belongings.backpack)&&r.party.ownerOf(resin)==resinOwner
                &&WondrousResin.positiveCurseEffectChance(h)==(positive(kind)?1f:0f),"real personal native Resin, peer differs");
        int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
        CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,p,c-2+w);
        Rat a=CoopDuelistSmoke.ElementalStrikeSmoke.rat(c);a.defenseSkill=2;a.HP=a.HT=500;
        a.state=a.SLEEPING;Buff.affect(h,Invisibility.class,20f);
        if(kind.equals("UnsafeExplosion"))r.floor.drop(new PotionOfFrost(),c+1);
        if(kind.contains("Nova")||kind.contains("Gravity")){
            for(int dy=-3;dy<=3;dy++)for(int dx=-3;dx<=4;dx++)
                Level.set(c+dx+dy*w,dy==-3||dy==3||dx==-3||dx==4?Terrain.WALL:Terrain.EMPTY);
            check(kind.contains("Nova")?SuperNovaTracker.coopCanArm(h,c,positive(kind)):GravityChaosTracker.coopCanArm(h,positive(kind)),
                    "actual selected timed proc domain is admissible");
        }
        if(kind.equals("NegativeInterFloorEarlier"))check(Dungeon.depth==2&&Dungeon.interfloorTeleportAllowed()
                &&Dungeon.returnTeleportPositionAllowed(h.pos)&&Dungeon.returnTeleportLocationAllowed(1,Dungeon.branch),
                "genuine native earlier-floor branch has actual nonzero weight");
        r.party.refreshVision();
        // Fixed ordinary actor ordering without any pre-command movement.
        Actor.rebaseCoopActor(h,0f);Actor.rebaseCoopActor(p,.125f);Actor.rebaseCoopActor(a,1000f);
        CoopDuelistSmoke.ready(r,h);float due=Math.max(0,h.cooldown());Actor.rebaseCoopActor(p,due+.125f);Actor.rebaseCoopActor(a,due+1000f);
        r.party.refreshVision();
        check(r.driver.due()==h&&h.canAttack(a)&&r.party.ownerOf(weapon)==h,"actual actor due and adjacent strike");
        Bundle b=new Bundle();b.put("c",c);b.put("a",a.id());b.put("handle",handle(r,h,weapon));b.put("peerWeapon",p.belongings.weapon.getClass().getName());
        b.put("weapon",weapon.getClass().getName());b.put("hHP",h.HP);b.put("pHP",p.HP);b.put("hPos",h.pos);
        b.put("quick",h.quickSlots().getSlot(weapon));b.put("peerBefore",CoopDuelistSmoke.ElementalStrikeSmoke.deadline(p));
        return b;
    }
    static int calibrate(CoopGeneratedRun r,int seat,String kind)throws Exception{
        Bundle b=fixture(r,seat,kind,true);
        Hero h=r.party.heroes()[seat];TraceWondrous e=(TraceWondrous)((Weapon)h.belongings.weapon).enchantment;
        Random.restoreCoopBase(TRACE_SEED);CoopEquipmentSmoke.act(r,h,Kind.ATTACK,b.getInt("a"),0,true);
        check(e.at>=0,"actual normal native proc boundary reached");
        long state=TRACE_SEED;
        for(int i=0;i<300;i++,state=(state*MULT+ADD)&MASK)if(state==e.at){System.out.println("TRACE_STEPS "+i);return i;}
        throw new AssertionError("cannot map exact base RNG attack draws "+e.at);
    }
    static String wanted(String k){
        if(transformed(k)||k.equals("PositiveMetamorph"))return "RandomTransmogrify";
        if(k.equals("PositiveHex"))return "CurseEquipment";
        if(k.equals("UnsafeExplosion")||k.equals("Explosion")||k.equals("ExplosionDown"))return "Explosion";
        if(k.contains("Nova"))return "SuperNova";
        if(k.contains("Gravity"))return "GravityChaos";
        if(k.equals("Petrify"))return "Petrify";
        if(k.contains("InterFloor"))return "InterFloorTeleport";
        if(k.equals("PositiveHealth"))return "HealthTransfer";
        return "Bubbles";
    }
    static Bundle nativeReward(Hero h)throws Exception{
        Generator.State prior=Generator.snapshot();
        Bundle expected=new Bundle();
        try{
            Method draw=Generator.class.getDeclaredMethod("drawItem",Generator.Category.class,Generator.State.class,
                    GenerationPlan.Context.class,boolean.class,java.util.Random.class);draw.setAccessible(true);
            Item result;Generator.Category cat;
            do{
                cat=Random.oneOf(Generator.Category.WEAPON,Generator.Category.ARMOR,Generator.Category.RING,Generator.Category.ARTIFACT);
                result=((GenerationPlan.Drop)draw.invoke(null,cat,null,GenerationPlan.Context.captureForActor(h),true,null)).create();
            }while(result.cursed);
            if(result.isUpgradable())result.upgrade();
            expected.put("category",cat.name());expected.put("rewardType",result.getClass().getName());
            expected.put("rewardLevel",result.level());expected.put("rewardImage",result.image());
            return expected;
        }finally{Generator.restore(prior);}
    }
    /** Select an isolated controlled seed by the actual native physical pool
     * and the attack's independently measured base-stream draw count.
     * No gameplay attack is retried, no force-proc, and acceptance uses the
     * real original RNG, native attack, owner context and effect. */
    public static void seed(CoopGeneratedRun r,int seat,String k,Bundle proof,int steps)throws Exception{
        Hero h=r.party.heroes()[seat];Weapon w=(Weapon)h.belongings.weapon;
        Char target=Actor.findCharById(proof.getInt("a"));
        Method select=CursedWand.class.getDeclaredMethod("randomValidEffect",Item.class,Char.class,Ballistica.class,boolean.class,boolean.class);select.setAccessible(true);
        Ballistica bolt=new Ballistica(h.pos,target.pos,Ballistica.STOP_TARGET);
        for(int i=1;i<300000;i++){
            long proc=(314159265L*i)&MASK;Random.restoreCoopBase(proc);
            if(Random.Float()>=.125f)continue;
            boolean sign=Random.Float()<WondrousResin.positiveCurseEffectChance(h);
            Object effect=select.invoke(null,w,h,bolt,sign,h.randomMode);
            if(!effect.getClass().getSimpleName().equals(wanted(k)))continue;
            if(transformed(k)){
                Bundle result=nativeReward(h);
                if(!result.getString("category").equals(k.substring(9).toUpperCase(java.util.Locale.ROOT)))continue;
                proof.put("reward",result);
            }
            long attack=proc;
            for(int j=0;j<steps;j++)attack=((attack-ADD)*INV)&MASK;
            proof.put("attackSeed",attack);proof.put("procSeed",proc);
            Random.restoreCoopBase(attack);return;
        }
        throw new AssertionError("native selection seed missing "+k);
    }
    static void verify(CoopGeneratedRun r,int seat,String k,Bundle b,boolean after){
        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char a=Actor.findCharById(b.getInt("a"));int c=b.getInt("c");
        long fizzle=k.equals("UnsafeExplosion")||k.equals("NegativeInterFloorEarlier")?1L:0L;
        check(r.party.wondrousWeaponFizzleSerial(seat)==fizzle&&r.party.wondrousWeaponFizzleSerial(1-seat)==0,
                "actual selected cancellation uniquely recorded to equipped owner, including independent JVM restore");
        check(a!=null&&a.HP<500&&a.HP>0&&r.party.combatStats().run(1-seat).dealt==0,"actual ordinary physical strike continues and no wrong-seat damage");
        check(p.belongings.weapon.getClass().getName().equals(b.getString("peerWeapon"))&&p.HP==100,
                "peer equipment and HP unaffected");
        if(transformed(k)){
            check(h.belongings.weapon==null&&h.quickSlots().getItem(b.getInt("quick"))==null,"actual transformed physical weapon unequipped, quickslot invalidated");
            Heap heap=r.floor.heaps.get(b.getInt("hPos"));Bundle expected=b.getBundle("reward");
            check(heap!=null&&heap.items.size()==1,"one actual native replacement object on caster cell");
            Item item=heap.items.getFirst();
            check(item.getClass().getName().equals(expected.getString("rewardType"))&&item.level()==expected.getInt("rewardLevel")
                    &&item.cursed&&item.cursedKnown&&r.party.ownerOf(item)==null,"exact native actual category/item/upgrade/cursed and ground custody");
        }else{
            check(h.belongings.weapon!=null&&((Weapon)h.belongings.weapon).enchantment.getClass()==Wondrous.class
                    &&h.belongings.weapon.cursed,"original weapon remains cursed and in owner custody");
            if(k.equals("ExplosionDown"))check(r.party.incapacitated(h)&&!r.party.incapacitated(p),"native weapon blast downs actual owner, not protected peer");
            else if(k.contains("Nova"))check(h.buff(SuperNovaTracker.class)!=null&&h.buff(SuperNovaTracker.class).cooperativeTimedNova()
                    &&h.buff(SuperNovaTracker.class).harmsAllies!=positive(k)&&p.buff(SuperNovaTracker.class)==null,
                    "actual native deferred Nova on physical user only");
            else if(k.contains("Gravity"))check(h.buff(GravityChaosTracker.class)!=null&&h.buff(GravityChaosTracker.class).positiveOnly==positive(k)
                    &&p.buff(GravityChaosTracker.class)==null,"actual native deferred Gravity on physical user only");
            else if(k.equals("Petrify"))check(h.buff(TimeStasis.class)!=null&&p.buff(TimeStasis.class)==null,"actual native 100-turn physical owner stasis");
            else if(k.equals("NegativeInterFloorEarlier"))check(Dungeon.depth==2&&h.pos==b.getInt("hPos")&&!r.party.incapacitated(h),
                    "actual selected earlier-floor branch cancelled, normal physical hit retained, no substituted teleport");
            else if(k.contains("InterFloor"))check(Dungeon.depth==1&&h.pos!=b.getInt("hPos")&&!r.party.incapacitated(h),
                    "actual native same-floor weapon teleport, not Crown offer");
            else if(k.equals("PositiveHex"))check(a.buff(Hex.class)!=null&&h.buff(Hex.class)==null&&p.buff(Hex.class)==null,"actual individual selected hex");
            else if(k.equals("PositiveHealth"))check(h.HP==61,"native positive HealthTransfer actual caster healed by depth");
            else if(k.equals("UnsafeExplosion"))check(h.HP==60&&r.floor.heaps.get(c+1)!=null&&r.floor.heaps.get(c+1).peek() instanceof PotionOfFrost,
                    "unsafe selected effect cancelled with actual normal hit and no volatile destruction");
            else if(k.equals("Explosion"))check(h.HP<60,"actual selected normal weapon-origin explosion damages owner");
            else if(k.equals("PositiveMetamorph"))check(r.party.hasPendingRead(h)&&!r.party.hasPendingRead(p),"actual positive native owner-only metamorph prompt, no scroll fabricated");
        }
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String k=args[1],mode=args[2];String path=args.length>3?args[3]:"";
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-wondrous-weapon-"),"0.3.2fix1",1006);
        if(mode.equals("trace")){
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){calibrate(r,seat,k);}return;
        }
        if(mode.equals("write")){
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                Bundle b=fixture(r,seat,k,false);seed(r,seat,k,b,Integer.parseInt(args[4]));
                Bundle root=r.checkpoint();root.put("weaponCurseProof",b);
                try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(root);}
            }
        }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+(mode.equals("after")?"-after":"")));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
            Bundle b=store.read().getBundle("weaponCurseProof");Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            if(mode.equals("read")){
                Weapon orig=(Weapon)h.belongings.weapon;check(orig!=null&&Random.coopBaseState()==b.getLong("attackSeed"),"persisted real original physical curse and base RNG");
                int old=handle(r,h,orig);long spends=h.actionSpendCount();
                CoopEquipmentSmoke.act(r,h,Kind.ATTACK,b.getInt("a"),0,true);
                check(h.actionSpendCount()==spends+1,"actual one normal attack turn and no extra equip/debit");
                verify(r,seat,k,b,false);
                if(transformed(k)){
                    check(r.party.ownerOf(orig)==null&&!h.belongings.contains(orig)&&!p.belongings.contains(orig),"old original exact unit destroyed, not cloned or transferred");
                    CoopEquipmentSmoke.act(r,h,Kind.DROP_ITEM,old,1,false);
                }
                Bundle root=r.checkpoint();root.put("weaponCurseProof",b);
                try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-after"))){out.write(root);}
            }else{
                verify(r,seat,k,b,true);
                if(transformed(k)){
                    int cell=b.getInt("hPos");Item reward=r.floor.heaps.get(cell).items.getFirst();
                    CoopFirstShopSmoke.moveFixture(r,h,cell-1);CoopFirstShopSmoke.moveFixture(r,p,cell);
                    r.party.refreshVision();int handle=-1;
                    for(CoopWorldJournal.HeapView row:r.driver.journal().snapshot(1-seat).visibleHeaps)if(row.cell==cell)handle=row.itemHandle;
                    check(handle>0,"real replacement ground capability available to peer");
                    CoopEquipmentSmoke.act(r,p,Kind.PICKUP_ITEM,handle,0,true);
                    check(r.party.ownerOf(reward)==p&&p.belongings.contains(reward)&&r.floor.heaps.get(cell)==null,"actual peer native pickup transfers sole exact replacement");
                }
            }
        }
        System.out.println("PASS real native physical Wondrous "+k+" "+mode+" seat "+seat);
    }
}
