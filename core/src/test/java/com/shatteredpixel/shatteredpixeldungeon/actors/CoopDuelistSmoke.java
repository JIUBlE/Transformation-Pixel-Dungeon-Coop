package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hex;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Heavy;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wayward;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Polarized;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfMight;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ThirteenLeafClover;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Annoying;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Lucky;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.UnstableBrew;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ConeAOE;
import com.watabou.utils.PathFinder;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Kinetic;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingSpike;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import com.watabou.utils.Bundle;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;

public final class CoopDuelistSmoke {
    static MeleeWeapon.Charger charger(Hero h){
        MeleeWeapon.Charger c=h.buff(MeleeWeapon.Charger.class);
        check(c!=null&&c.target==h&&h.buffs(MeleeWeapon.Charger.class).size()==1,"one actual owner charge Actor");
        return c;
    }
    static MeleeWeapon rapier(Hero h){
        check(h.heroClass==HeroClass.DUELIST&&h.belongings.weapon instanceof Rapier
                &&h.quickSlots().getItem(0)==h.belongings.weapon
                &&h.quickSlots().getItem(1) instanceof ThrowingSpike,"original native Duelist class/gear");
        return (MeleeWeapon)h.belongings.weapon;
    }
    static void ability(CoopGeneratedRun r,Hero h,MeleeWeapon blade,int cell,boolean valid){
        CoopEquipmentSmoke.act(r,h,Kind.WEAPON_ABILITY,handle(r,h,blade),cell,valid);
        if(valid){
            int slot=r.party.slotOf(h);
            for(int viewer=0;viewer<2;viewer++){
                CoopWorldJournal.Frame f=r.driver.journal().snapshot(viewer);
                check(f.event.kind==Kind.WEAPON_ABILITY&&f.event.actorId==h.id(),"actual original weapon ability event");
                check(f.event.targetCell<0||f.renderFov()[f.event.targetCell],"visible-only target cell");
                if(viewer==slot)check(f.event.targetCell==cell,"owner target cell");
                if(viewer!=slot)check(f.event.inputSequence==-1,"teammate sequence not leaked");
            }
            check(h.belongings.abilityWeapon==null&&Dungeon.hero==r.party.heroes()[0],"temporary weapon scope released");
        }
    }
    static void ready(CoopGeneratedRun r,Hero h){
        for(int i=0;i<1000;i++){
            if(r.driver.due()==h&&r.driver.recovery(r.party.slotOf(h))==null)return;
            CoopWandAreaSmoke.next(r);
        }
        throw new AssertionError("decision boundary");
    }
    /** Paralysis is a scheduled native personal tick, not an invalid zero-time command. */
    static void blockedAbility(CoopGeneratedRun r,Hero h,Hero other,MeleeWeapon blade,Rat target){
        ready(r,h);
        int slot=r.party.slotOf(h),cell=h.pos,otherCell=other.pos,hp=target.HP,handle=handle(r,h,blade);
        int ownCharges=charger(h).charges,otherCharges=charger(other).charges;
        long actions=h.actionSpendCount(),otherActions=other.actionSpendCount();
        float now=Actor.absoluteTime()+h.cooldown(),otherNext=Actor.absoluteTime()+other.cooldown();
        Paralysis stun=Buff.affect(h,Paralysis.class,10f);
        check(h.paralysed>0&&r.driver.due()==h&&!blade.coopCanUseAbility(h,target.pos),"actual paralysis blocks native ability");
        long seq=++CoopTransitionSmoke.seq;
        check(r.party.inputs().submit(slot,seq,r.party.inputs().epoch(),Kind.WEAPON_ABILITY,handle,target.pos),"controlled queued intent");
        check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"controlled tick advances without executing intent");
        check(h.actionSpendCount()==actions+1&&Math.abs(Actor.absoluteTime()+h.cooldown()-now-Actor.TICK)<.0001f,
                "controlled owner spends exactly one native tick");
        check(h.pos==cell&&target.HP==hp&&charger(h).charges==ownCharges&&r.driver.recovery(slot)==null,
                "controlled weapon ability never lands, deals damage or consumes charge");
        check(other.pos==otherCell&&other.actionSpendCount()==otherActions&&
                Math.abs(Actor.absoluteTime()+other.cooldown()-otherNext)<.0001f&&charger(other).charges==otherCharges,
                "controlled tick does not take teammate's decision");
        for(int viewer=0;viewer<2;viewer++){
            CoopWorldJournal.Event e=r.driver.journal().snapshot(viewer).event;
            check(e.type==CoopWorldJournal.EventType.HERO&&e.actorId==h.id()&&e.kind==null&&e.targetCell==-1
                    &&e.inputSequence==(viewer==slot?seq:-1),"controlled event acknowledges only owner and exposes no cast");
        }
        stun.detach();
        check(h.paralysed==0,"native paralysis detached");
        ready(r,h);
    }
    static void lunge(CoopGeneratedRun r,int slot){
        Hero h=r.party.heroes()[slot],other=r.party.heroes()[1-slot];
        MeleeWeapon blade=rapier(h),otherBlade=rapier(other);
        MeleeWeapon.Charger a=charger(h),b=charger(other);
        check(a!=b&&a.charges==2&&b.charges==2&&a.chargeCap()==2,"independent initial charges");
        RingOfFuror ring=new RingOfFuror();ring.level(5);ring.identify();
        check(ring.collect(h.belongings.backpack),"ring fixture");
        CoopEquipmentSmoke.equip(r,h,ring,CoopEquipment.RING);
        int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
        CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,other,c-2*w);
        Rat rat=CoopWandAreaSmoke.rat(r,c,500,500);
        CoopEquipmentSmoke.act(r,other,Kind.WEAPON_ABILITY,handle(r,h,blade),c,false);
        ability(r,h,blade,other.pos,false);
        ability(r,h,blade,c+1,false);
        h.rooted=true;ability(r,h,blade,c,false);h.rooted=false;
        blade.augment=com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Augment.MAGIC;
        ability(r,h,blade,c,false);
        blade.augment=com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Augment.NONE;
        blockedAbility(r,h,other,blade,rat);
        rat.invisible=1;ability(r,h,blade,c,false);rat.invisible=0;
        for(int tile:new int[]{c-1,c-1-w,c-1+w})Level.set(tile,Terrain.WALL);
        r.party.refreshVision();ability(r,h,blade,c,false);
        for(int tile:new int[]{c-1,c-1-w,c-1+w})Level.set(tile,Terrain.EMPTY);
        r.party.refreshVision();
        ready(r,h);
        h.HT=100;h.HP=40;
        CoopHuntressSmoke.talent(h,Talent.AGGRESSIVE_BARRIER,2);
        Buff.affect(h,Invisibility.class,20f);
        Buff.affect(other,Invisibility.class,20f);
        check(a.charges==2&&b.charges==2&&rat.HP==500,"rejections cause no charge or hit");
        float expected=h.peekAttackDelay(),oldTime=Actor.absoluteTime()+h.cooldown();
        check(expected<other.peekAttackDelay(),"native Furor timing");
        ability(r,h,blade,c,true);
        check(h.pos==c-1&&rat.HP<500&&a.charges==1&&b.charges==2,"real jump, damage and personal charge");
        check(Math.abs(Actor.absoluteTime()+h.cooldown()-oldTime-expected)<.0001f,"exact native attack debt");
        check(r.driver.recovery(slot)!=null&&r.driver.recovery(slot).kind==Kind.WEAPON_ABILITY,"recovery projection");
        check(h.buff(Barrier.class)!=null&&h.shielding()==5&&other.buff(Barrier.class)==null,"own native aggressive barrier");
        check(h.invisible==0&&other.invisible==1,"only attacker revealed");
        check(r.party.combatStats().run(slot).dealt==500-rat.HP&&r.party.combatStats().run(1-slot).dealt==0,"own damage attribution");
        int hp=rat.HP;
        ability(r,other,otherBlade,c,true);
        check(other.pos==c-w&&rat.HP<hp&&b.charges==1&&a.charges==1,"second simultaneous Duelist retains own charge and damage");
        // The real LockedFloor allowances can differ. Only one charger may regenerate.
        r.floor.locked=true;
        LockedFloor exhausted=Buff.affect(h,LockedFloor.class);exhausted.removeTime(100);
        a.charges=b.charges=0;a.partialCharge=b.partialCharge=0;
        int seen=0;
        for(int i=0;i<1000&&seen<4;i++){
            Actor due=r.driver.due();
            CoopWandAreaSmoke.next(r);
            if(due==b)seen++;
        }
        check(seen==4&&a.partialCharge==0&&b.partialCharge>0,"charged by own LockedFloor allowance, not Dungeon.hero");
        System.out.println("PASS native Duelist lunge slot="+slot+": flags, personal controlled tick, original hit/jump, private charge/defense/time, personal regen gate");
    }
    static MeleeWeapon sword(int which){
        switch(which){
            case 0:return new WornShortsword();
            case 1:return new Shortsword();
            case 2:return new Sword();
            case 3:return new Longsword();
            case 4:return new Greatsword();
            default:throw new AssertionError("family");
        }
    }
    static MeleeWeapon equipSword(CoopGeneratedRun r,Hero h,int which){
        MeleeWeapon blade=sword(which);blade.level(4);blade.identify();h.STR=30;
        check(blade.collect(h.belongings.backpack),"physical blade");
        CoopEquipmentSmoke.equip(r,h,blade,CoopEquipment.PRIMARY);
        return blade;
    }
    static void cleave(CoopGeneratedRun r,int slot,int family){
        Hero h=r.party.heroes()[slot],other=r.party.heroes()[1-slot];MeleeWeapon blade=equipSword(r,h,family);
        MeleeWeapon.Charger a=charger(h),b=charger(other);
        int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
        CoopFirstShopSmoke.moveFixture(r,h,c);CoopFirstShopSmoke.moveFixture(r,other,c-w);
        Rat doomed=CoopWandAreaSmoke.rat(r,c+1,1,25),tough=CoopWandAreaSmoke.rat(r,c-1,500,500);
        ready(r,h);
        float now=Actor.absoluteTime()+h.cooldown();int before=a.charges;
        ability(r,h,blade,doomed.pos,true);
        check(!doomed.isAlive()&&a.charges==before-1&&b.charges==2,"actual cleave kill and one charge");
        check(Math.abs(now-Actor.absoluteTime()-h.cooldown())<.0001f&&r.driver.recovery(slot)==null,"native kill instant, no debt");
        check(h.buff(Sword.CleaveTracker.class)!=null&&other.buff(Sword.CleaveTracker.class)==null,"private followup opportunity");
        check(blade.abilityChargeUse(h,tough)==0,"actual native zero cost");
        now=Actor.absoluteTime()+h.cooldown();float delay=h.peekAttackDelay();
        ability(r,h,blade,tough.pos,true);
        check(tough.HP<500&&a.charges==before-1&&h.buff(Sword.CleaveTracker.class)==null&&b.charges==2,"zero-charge followup and one-time token");
        check(Math.abs(Actor.absoluteTime()+h.cooldown()-now-delay)<.0001f&&r.driver.recovery(slot)!=null,"nonlethal followup pays native time");
        a.charges=0;a.partialCharge=0;ability(r,h,blade,tough.pos,false);
        check(a.charges==0&&tough.HP<500,"empty charge rejected");
        System.out.println("PASS native "+blade.getClass().getSimpleName()+" cleave slot="+slot+": real kill instant, private free followup and ordinary attack debt");
    }
    static void save(CoopGeneratedRun r,String path)throws Exception{
        Hero a=r.party.heroes()[0],b=r.party.heroes()[1];
        MeleeWeapon blade=equipSword(r,a,1);
        int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
        CoopFirstShopSmoke.moveFixture(r,a,c);CoopFirstShopSmoke.moveFixture(r,b,c-2*w);
        Rat rat=CoopWandAreaSmoke.rat(r,c+1,1,25),other=CoopWandAreaSmoke.rat(r,c+2-w,500,500);
        ability(r,a,blade,rat.pos,true);
        ability(r,b,rapier(b),other.pos,true);
        check(a.buff(Sword.CleaveTracker.class)!=null&&r.driver.recovery(1)!=null,"save live special states");
        Bundle root=r.checkpoint(),v=new Bundle();
        v.put("tracker",a.buff(Sword.CleaveTracker.class).id());v.put("enemy",other.id());v.put("hp",other.HP);
        for(int i=0;i<2;i++){
            Hero h=r.party.heroes()[i];MeleeWeapon.Charger ch=charger(h);
            v.put("charger"+i,ch.id());v.put("charges"+i,ch.charges);v.put("partial"+i,ch.partialCharge);v.put("cell"+i,h.pos);
        }
        v.put("action",r.driver.recovery(1).actionId);
        root.put("duelist_verify",v);
        try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
        System.out.println("PASS saved live cleave tracker, two original charge Actors, damage and recovery");
    }
    static void restore(String path)throws Exception{
        try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
            Bundle root=store.read(),v=root.getBundle("duelist_verify");
            try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                for(int i=0;i<2;i++){
                    Hero h=r.party.heroes()[i];MeleeWeapon.Charger ch=charger(h);
                    check(ch.id()==v.getInt("charger"+i)&&ch.charges==v.getInt("charges"+i)
                            &&Math.abs(ch.partialCharge-v.getFloat("partial"+i))<.00001f&&h.pos==v.getInt("cell"+i),"exact charge Actor and landing");
                }
                Hero a=r.party.heroes()[0],b=r.party.heroes()[1];
                check(a.belongings.weapon instanceof Shortsword&&rapier(b)!=null&&a.buff(Sword.CleaveTracker.class).id()==v.getInt("tracker")
                        &&b.buff(Sword.CleaveTracker.class)==null,"own weapon and free followup restored");
                check(Actor.findCharById(v.getInt("enemy")).HP==v.getInt("hp")
                        &&r.driver.recovery(1).actionId==v.getLong("action"),"exact world impact and action debt");
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                Rat target=CoopWandAreaSmoke.rat(r,a.pos-1,500,500);
                int charges=charger(a).charges;
                ability(r,a,(MeleeWeapon)a.belongings.weapon(),target.pos,true);
                check(charger(a).charges==charges&&a.buff(Sword.CleaveTracker.class)==null&&target.HP<500,"resumed free followup settles once");
                System.out.println("PASS restored charge Actor IDs, cleave/free followup, world/debt, no duplicate");
            }
        }
    }
    public static void main(String[] args)throws Exception{
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-duelist-"),"0.3.2fix1",1006);
        if("read".equals(args[0])){restore(args[1]);return;}
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.DUELIST,HeroClass.DUELIST)){
            CoopTransitionSmoke.clearThreats(r);
            if("write".equals(args[0]))save(r,args[1]);
            else if(args.length==1)lunge(r,Integer.parseInt(args[0]));
            else cleave(r,Integer.parseInt(args[0]),Integer.parseInt(args[1]));
        }
    }

    public static final class CoopMartialStanceSmoke {
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            boolean staff=Boolean.parseBoolean(args[1]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-martial-"),"0.3.2fix1",1006);
            if("read".equals(args[2])){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero h=r.party.heroes()[slot],m=r.party.heroes()[1-slot];
                    MeleeWeapon weapon=(MeleeWeapon)h.belongings.weapon;
                    check(h.hasMartialMastery()&&!m.hasMartialMastery()&&charger(h).charges==1
                        &&h.buff(Quarterstaff.DefensiveStance.class)!=null&&m.buff(Quarterstaff.DefensiveStance.class)==null
                        &&weapon.coopAbilityAllowed(h),"saved actual martial mastery meter and stance");
                    ability(r,h,weapon,h.pos,true);
                    check(charger(h).charges==0,"resumed native stance consumes final charge");
                    System.out.println("PASS martial stance fresh JVM, seat="+slot+" staff="+staff);
                }return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                CoopTransitionSmoke.clearThreats(r);
                Hero h=r.party.heroes()[slot],m=r.party.heroes()[1-slot];
                MeleeWeapon weapon=staff?new Quarterstaff():new WalkStick(),other=new WalkStick();
                h.STR=15;m.STR=15;
                weapon.identify(false);other.identify(false);
                check(weapon.collect(h.belongings.backpack)&&other.collect(m.belongings.backpack),"physical native weapon fixtures");
                CoopEquipmentSmoke.equip(r,h,weapon,CoopEquipment.PRIMARY);CoopEquipmentSmoke.equip(r,m,other,CoopEquipment.PRIMARY);
                check(!weapon.coopAbilityAllowed(h)&&!other.coopAbilityAllowed(m),"no native training before original grant");
                h.grantMartialMastery();check(weapon.coopAbilityAllowed(h)&&charger(h).charges==2&&!other.coopAbilityAllowed(m),"personal original charger");
                Rat rat=CoopChainsSmoke.fixture(r,slot);
                CoopEquipmentSmoke.act(r,m,Kind.WEAPON_ABILITY,handle(r,h,weapon),m.pos,false);
                ability(r,h,weapon,m.pos,false);ability(r,h,weapon,rat.pos,false);
                ready(r,h);
                float before=Actor.absoluteTime()+h.cooldown(),peer=Actor.absoluteTime()+m.cooldown();
                int def=h.defenseSkill(rat),mateDef=m.defenseSkill(rat);
                if(def<=0)throw new AssertionError("fixture evasion");
                ability(r,h,weapon,h.pos,true);
                check(charger(h).charges==1&&h.buff(Quarterstaff.DefensiveStance.class)!=null
                    &&m.buff(Quarterstaff.DefensiveStance.class)==null&&h.defenseSkill(rat)==3*def&&m.defenseSkill(rat)==mateDef
                    &&Math.abs(h.buff(Quarterstaff.DefensiveStance.class).cooldown()-(staff?3:4))<.001f
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-before)<.001f&&Math.abs(Actor.absoluteTime()+m.cooldown()-peer)<.001f
                    &&r.driver.recovery(slot)==null,"native stance: triple evasion, exact zero-time charge/duration and no other intervention");
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
                System.out.println("PASS native mastery stance, seat="+slot+" staff="+staff);
            }
        }
    }

    /** Genuine physical crown pickup and native armor choice. Depth/boss receipt,
     * XP, placement and enemy schedule are controlled test fixtures, not a playthrough. */
    public static final class FeintSmoke {
        public static final Talent[] TRAIN={Talent.FEIGNED_RETREAT,Talent.EXPOSE_WEAKNESS,Talent.COUNTER_ABILITY};
        private static com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint.AfterImage image(CoopGeneratedRun r,int seat){
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint.AfterImage found=null;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint.AfterImage
                        &&((CoopParty.OwnedSummon)m).summonOwner()==r.party.heroes()[seat]){
                    check(found==null,"one fixture afterimage");
                    found=(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint.AfterImage)m;
                }
            return found;
        }
        private static com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor armor(Hero h){
            return (com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor)h.belongings.armor;
        }
        public static void prepare(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            check(h.heroClass==HeroClass.DUELIST&&p.heroClass==HeroClass.DUELIST&&rapier(h)!=null&&rapier(p)!=null,
                    "actual native two Duelist starter kits");
            check(!r.party.canChooseArmorAbility(h,3)&&!r.party.canChooseArmorAbility(p,3),"no early armor choice");
            while(h.lvl<30)h.earnExp(h.maxExp(),null);
            int depth=Dungeon.depth;
            try{
                Dungeon.depth=20;
                check(r.party.ledger().registerBoss(20,0,54323),"controlled boss receipt for physical crown");
                com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown crown=new com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown();
                r.floor.drop(crown,h.pos);r.party.refreshVision();
                int id=-1;
                for(CoopWorldJournal.HeapView row:r.driver.journal().snapshot(seat).visibleHeaps)
                    if(row.cell==h.pos&&row.image==crown.image()){id=row.itemHandle;check(row.pickupSlotMask==3,"team eligible real crown");}
                check(id>0,"native physical crown handle");
                CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,id,0,true);
                CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,id,0,false);
                check(r.party.crownUnlocked(),"only physical crown consumed");
            }finally{Dungeon.depth=depth;}
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_ARMOR_ABILITY,3,0,true);
            check(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint
                    &&h.belongings.armor instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.DuelistArmor
                    &&p.armorAbility==null&&r.party.armorAbilityIndex(h)==3,"lawful actual Duelist armor choice only owner");
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_ARMOR_ABILITY,3,0,false);
            int budget=h.talentPointsAvailable(4);check(budget>=9,"native earned fourth-tier points");
            for(Talent t:TRAIN){
                int id=t.ordinal()+1;
                CoopEquipmentSmoke.act(r,p,Kind.UPGRADE_TALENT,id,0,false);
                for(int rank=0;rank<3;rank++)CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,id,rank,true);
                check(h.rawTalentPoints(t)==3&&p.rawTalentPoints(t)==0,"actual three-rank owner talent");
            }
            check(h.talentPointsAvailable(4)==budget-9,"exact nine points spent once");
        }
        private static Rat rat(CoopGeneratedRun r,int cell,boolean target,Hero victim){
            Rat a=new Rat();a.pos=cell;a.HT=a.HP=500;a.defenseSkill=0;
            a.state=target?a.HUNTING:a.PASSIVE;
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(a,90f);
            if(victim!=null)a.aggro(victim);
            return a;
        }
        /** Actual generated map with controlled clear geometry and real native actors. */
        public static int geometry(CoopGeneratedRun r,int seat,boolean rejected){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width(),old=c-1;
            CoopFirstShopSmoke.moveFixture(r,h,old);CoopFirstShopSmoke.moveFixture(r,p,c+3*w+2);
            Level.set(old,Terrain.OPEN_DOOR);
            Rat attacker=rat(r,c-2,true,h),counter=rat(r,c+2,false,null);
            Rat cross=rat(r,c+3*w+1,false,null);cross.state=cross.WANDERING;
            Rat sleeper=rat(r,c-2-w,false,null);sleeper.state=sleeper.SLEEPING;
            Rat far=rat(r,c+3+2*w,true,h);
            armor(h).charge=100;charger(h).charges=1;charger(h).partialCharge=0;
            r.party.refreshVision();
            if(rejected){
                CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,old,0,false);
                CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c+3,0,false);
                CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,attacker.pos,0,false);
                CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,p.pos,0,false);
                h.rooted=true;CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c,0,false);h.rooted=false;
                check(h.pos==old&&image(r,seat)==null&&armor(h).charge==100,"invalid adjacent/occupied/root requests debited nothing");
            }
            ready(r,h);
            float due=Math.max(0,h.cooldown());
            Actor.rebaseCoopActor(p,due+.125f);
            Actor.rebaseCoopActor(attacker,due+.25f);
            Actor.rebaseCoopActor(cross,due+.5f);
            Buff.affect(h,Invisibility.class,20f);
            if(rejected)Buff.affect(p,Invisibility.class,20f);
            r.party.refreshVision();
            check(counter.pos==c+2&&far.isTargeting(h)&&sleeper.state==sleeper.SLEEPING,"real sleeping and distant hunting fixtures");
            return c;
        }
        static Bundle cast(CoopGeneratedRun r,int seat,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int old=h.pos;
            float charge=armor(h).charge,peerNext=Actor.absoluteTime()+p.cooldown(),start=Actor.absoluteTime()+h.cooldown();
            long peerSpends=p.actionSpendCount();
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c,0,true);
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint.AfterImage image=image(r,seat);
            check(h.pos==c&&image!=null&&image.pos==old&&Actor.findById(image.id())==image
                    &&Actor.findChar(old)==image&&image.HP==1&&r.floor.map[old]==Terrain.OPEN_DOOR,"real native jump, physical afterimage on original door");
            check(Math.abs(armor(h).charge-charge+35f)<.001f&&h.invisible==0&&p.invisible>0
                    &&p.actionSpendCount()==peerSpends&&Math.abs(Actor.absoluteTime()+p.cooldown()-peerNext)<.001f
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-start-1f)<.001f,
                    "one native charge/debt and personal visibility only");
            check(image.cooldown()>=.999f&&image.cooldown()<2.001f&&image.actPriority()>h.actPriority(),
                    "original rounded whole-turn afterimage lifetime");
            int w=r.floor.width();
            Rat attacker=(Rat)Actor.findChar(c-2),far=(Rat)Actor.findChar(c+3+2*w),sleeper=(Rat)Actor.findChar(c-2-w);
            check(attacker.isTargeting(image)&&far.isTargeting(image)&&!sleeper.isTargeting(image)&&sleeper.state==sleeper.SLEEPING,
                    "near and distant already-targeting enemy redirected, sleeper not");
            // Preserve actual peer visibility until this assertion, then remove
            // this explicit fixture buff to exercise the nearest-peer target path.
            p.buff(Invisibility.class).detach();r.party.refreshVision();
            for(int i=0;i<2;i++){
                CoopWorldJournal.Frame f=r.driver.journal().snapshot(i);
                CoopWorldJournal.Entity e=f.entity(image.id());
                check(e!=null&&e.summonOwnerSlot==seat&&e.cell==old&&e.spriteType.equals("AfterImageSprite")&&!e.hostile,
                        "both recipients project real native owner image");
                com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient.validateFrame(new com.badlogic.gdx.utils.JsonReader().parse(
                        com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(f,true,-1)),i);
            }
            Bundle proof=new Bundle();proof.put("image",image.id());proof.put("owner",h.id());
            proof.put("old",old);proof.put("dest",c);proof.put("expires",Actor.absoluteTime()+image.cooldown());return proof;
        }
        static void finish(CoopGeneratedRun r,int seat,Bundle proof){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int c=proof.getInt("dest"),w=r.floor.width(),id=proof.getInt("image");
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint.AfterImage image=image(r,seat);
            check(image!=null&&image.id()==id&&image.pos==proof.getInt("old")&&h.id()==proof.getInt("owner")
                    &&h.pos==c&&Math.abs(Actor.absoluteTime()+image.cooldown()-proof.getFloat("expires"))<.001f,
                    "same native afterimage owner and actor debt");
            Rat attacker=(Rat)Actor.findChar(c-2);
            for(int i=0;r.driver.due()!=attacker;i++){check(i<200,"enemy turn before native fade");CoopWandAreaSmoke.next(r);}
            CoopWandAreaSmoke.next(r);
            check(attacker.buff(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint.AfterImage.FeintConfusion.class)!=null
                    &&attacker.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable.class)!=null
                    &&attacker.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness.class)!=null
                    &&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste.class)!=null
                    &&h.buff(Talent.CounterAbilityTacker.class)!=null&&p.buff(Talent.CounterAbilityTacker.class)==null
                    &&p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste.class)==null
                    &&Actor.findById(id)==image&&image.HP==1&&!attacker.isTargeting(image),
                    "actual enemy strike produces all original effects, image invulnerable and owner-only haste/counter");
            Rat cross=(Rat)Actor.findChar(c+3*w+1);
            for(int i=0;r.driver.due()!=cross;i++){check(i<200,"nearest peer hostile turn");CoopWandAreaSmoke.next(r);}
            CoopWandAreaSmoke.next(r);
            check(cross.isTargeting(p)&&!cross.isTargeting(image),"another hero targeted normally, no foreign afterimage diversion");
            ready(r,h);
            check(h.buff(Talent.CounterAbilityTacker.class)!=null,"usable real counter token in native duration");
            MeleeWeapon weapon=rapier(h);MeleeWeapon.Charger own=charger(h),other=charger(p);
            own.charges=1;own.partialCharge=0;
            float peerCharge=other.charges+other.partialCharge;
            Rat victim=(Rat)Actor.findChar(c+2);victim.defenseSkill=0;int hp=victim.HP;
            ability(r,h,weapon,victim.pos,true);
            check(victim.HP<hp&&h.buff(Talent.CounterAbilityTacker.class)==null
                    &&Math.abs(own.charges+own.partialCharge-1.125f)<.001f
                    &&Math.abs(other.charges+other.partialCharge-peerCharge)<.001f,
                    "actual physical weapon ability costs one and refunds exactly 3*.375 only to owner");
            for(int i=0;Actor.findById(id)!=null;i++){check(i<200,"natural image fade");CoopWandAreaSmoke.next(r);}
            check(!r.floor.mobs.contains(image)&&image(r,seat)==null,"native actor disappears, no rewards or duplicate");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1],path=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-feint-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                    Bundle root=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        check(r.party.crownUnlocked()&&r.party.armorAbilityIndex(r.party.heroes()[seat])==3,"actual crown choice restored");
                        for(Talent t:TRAIN)check(r.party.heroes()[seat].rawTalentPoints(t)==3,"native rank restored");
                        finish(r,seat,root.getBundle("feint_verify"));
                        System.out.println("PASS fresh JVM real native Feint actor, owner, enemy attack, counter and fade seat "+seat);
                    }
                }
                return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.DUELIST,HeroClass.DUELIST)){
                prepare(r,seat);int c=geometry(r,seat,true);Bundle proof=cast(r,seat,c);
                Bundle root=r.checkpoint();root.put("feint_verify",proof);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
                finish(r,seat,proof);
                System.out.println("PASS actual Feint crown choice, three talents, native enemy strike, exact refund and fade/checkpoint seat "+seat);
            }
        }
    }

    /** Original physical secondary weapon, fixed Champion talent set and zero-time native swap. */
    public static final class ChampionSmoke {
        static final Talent[] TRAIN={Talent.VARIED_CHARGE,Talent.TWIN_UPGRADES,Talent.COMBINED_LETHALITY};
        static final int[] RANKS={2,3,3};
        static MeleeWeapon main(Hero h){return (MeleeWeapon)h.belongings.weapon;}
        static MeleeWeapon off(Hero h){return (MeleeWeapon)h.belongings.secondWep;}
        public static void prepare(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass champ=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.CHAMPION;
            check(!r.party.canChooseSubclass(h,champ),"no early specialization");
            CoopTenguSmoke.MasterySmoke.prepareUnlocked(r);
            check(r.party.masteryUnlocked()&&Dungeon.depth==11,"real single native mask unlock");
            for(Hero owner:r.party.heroes()){
                CoopEquipmentSmoke.act(r,owner,Kind.CHOOSE_SUBCLASS,champ.ordinal()+1,0,true);
                check(owner.subClass==champ&&!r.party.canChooseSubclass(owner,champ),"lawful own Champion selection");
            }
            check(!r.party.canUpgradeCoopTalent(peer,Talent.WEAPON_ABILITY_MASTER.ordinal()+1,0)
                    &&!r.party.canUpgradeCoopTalent(peer,Talent.ALTERNATING_WEAPONS.ordinal()+1,0)
                    &&!r.party.canUpgradeCoopTalent(peer,Talent.SKILLED_PARRY.ordinal()+1,0),"alternate pools not opened");
            while(h.lvl<20)h.earnExp(h.maxExp(),null);
            for(int j=0;j<TRAIN.length;j++)for(int n=0;n<RANKS[j];n++)
                CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,TRAIN[j].ordinal()+1,n,true);
            for(int j=0;j<TRAIN.length;j++)check(h.rawTalentPoints(TRAIN[j])==RANKS[j]&&peer.rawTalentPoints(TRAIN[j])==0,
                    "fixed native rank owner only "+TRAIN[j]);
            h.STR=30;
            Sword sword=new Sword();sword.level(4);sword.identify();
            check(sword.collect(h.belongings.backpack),"physical secondary weapon fixture");
            CoopEquipmentSmoke.equip(r,h,sword,CoopEquipment.SECONDARY);
            check(main(h) instanceof Rapier&&off(h)==sword&&h.belongings.weapon.level()<sword.level()
                    &&main(h).buffedLvl()==sword.buffedLvl()&&peer.belongings.secondWep==null,
                    "actual native twin upgrade applies without changing physical primary level");
            check(charger(h).chargeCap()==MeleeWeapon.Charger.combinedCap(h.lvl,0,true)
                    &&charger(h)!=charger(peer),"one actual owner-native Champion charger +2 cap");
            CoopTransitionSmoke.clearThreats(r);
            int center=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,center-1);CoopFirstShopSmoke.moveFixture(r,peer,center-w);
            Rat target=CoopWandAreaSmoke.rat(r,center,1000,1000);
            target.defenseSkill=0;
            Rat victim=CoopWandAreaSmoke.rat(r,center-3,300,1000);
            victim.defenseSkill=0;
            r.party.refreshVision();
            ready(r,h);
            charger(h).charges=4;charger(h).partialCharge=0;
            check(off(h).coopAbilityAllowed(h)&&main(h).coopAbilityAllowed(h),"actual both physical audited abilities");
        }
        static Bundle begin(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            MeleeWeapon primary=main(h),secondary=off(h);
            int center=h.pos+1;
            int mainHandle=handle(r,h,primary),offHandle=handle(r,h,secondary);
            CoopEquipmentSmoke.act(r,h,Kind.CHAMPION_SWAP,handle(r,peer,main(peer)),offHandle,false);
            ready(r,h);
            float due=Actor.absoluteTime()+h.cooldown(),mateDue=Actor.absoluteTime()+peer.cooldown();
            float amount=charger(h).charges+charger(h).partialCharge;
            CoopEquipmentSmoke.act(r,h,Kind.CHAMPION_SWAP,mainHandle,offHandle,true);
            check(main(h)==secondary&&off(h)==primary&&Actor.absoluteTime()+h.cooldown()==due
                    &&Actor.absoluteTime()+peer.cooldown()==mateDue&&charger(h).charges+charger(h).partialCharge==amount,
                    "zero-time native raw swap, same physical items and personal shared charges");
            CoopEquipmentSmoke.act(r,h,Kind.CHAMPION_SWAP,mainHandle,offHandle,false);
            // Switch back; cast the sword from actual secondary without changing equipped slots.
            CoopEquipmentSmoke.act(r,h,Kind.CHAMPION_SWAP,handle(r,h,secondary),handle(r,h,primary),true);
            ready(r,h);charger(h).charges=4;charger(h).partialCharge=0;
            Rat target=(Rat)Actor.findChar(center);
            int hp=target.HP;
            float peerCharge=charger(peer).charges+charger(peer).partialCharge;
            ability(r,h,secondary,center,true);
            check(main(h)==primary&&off(h)==secondary&&target.HP<hp&&charger(h).charges==3
                    &&charger(peer).charges+charger(peer).partialCharge==peerCharge,
                    "real secondary cleave spends exactly one native shared owner charge");
            Talent.CombinedLethalityAbilityTracker tracker=h.buff(Talent.CombinedLethalityAbilityTracker.class);
            check(tracker!=null&&tracker.sameWeapon(secondary)&&!tracker.sameWeapon(primary)
                    &&!tracker.sameWeapon((MeleeWeapon)secondary.duplicate())&&peer.buff(Talent.CombinedLethalityAbilityTracker.class)==null,
                    "physical combo source is neither the primary weapon, its clone nor a teammate");
            check(h.buff(Talent.VariedChargeTracker.class)!=null,"actual native varied ability marker");
            Bundle b=new Bundle();b.put("center",center);b.put("source_hp",target.HP);return b;
        }
        static void finish(CoopGeneratedRun r,int seat,Bundle proof){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            MeleeWeapon primary=main(h),secondary=off(h);
            check(primary instanceof Rapier&&secondary instanceof Sword&&primary.buffedLvl()==secondary.buffedLvl(),
                    "same native physical slots and twin effective level restored");
            Talent.CombinedLethalityAbilityTracker tracker=h.buff(Talent.CombinedLethalityAbilityTracker.class);
            check(tracker!=null&&tracker.sameWeapon(secondary)&&!tracker.sameWeapon(primary)
                    &&!tracker.sameWeapon((MeleeWeapon)secondary.duplicate()),"short-lived original exact physical identity survives checkpoint");
            int center=proof.getInt("center");Rat victim=(Rat)Actor.findChar(center-3);
            check(victim!=null&&victim.HP==300&&Actor.findChar(center).HP==proof.getInt("source_hp"),"native two actual victims restored");
            ready(r,h);
            check(h.buff(Talent.CombinedLethalityAbilityTracker.class)!=null&&h.buff(Talent.VariedChargeTracker.class)!=null,
                    "one action cooldown preserves native combined tracker");
            float charge=charger(h).charges+charger(h).partialCharge,peerCharge=charger(peer).charges+charger(peer).partialCharge;
            long dealt=r.party.combatStats().run(seat).dealt;
            ability(r,h,primary,victim.pos,true);
            check(!victim.isAlive()&&r.party.combatStats().run(seat).dealt==dealt+300
                    &&Math.abs(charger(h).charges+charger(h).partialCharge-(charge-1+2/6f))<.001f
                    &&charger(peer).charges+charger(peer).partialCharge==peerCharge,
                    "actual cross-weapon execution and native varied refund attributed only to owner");
            check(h.buff(Talent.VariedChargeTracker.class)==null&&h.buff(Talent.CombinedLethalityAbilityTracker.class).sameWeapon(primary),
                    "old variation consumed and new actual combo source selected");
        }
        static void families(CoopGeneratedRun r,int seat){
            prepare(r,seat);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            MeleeWeapon first=main(h);
            // Directly observe the original Charger Actor's next scheduled tick;
            // fixture sets the meter, the authority (not the test) performs recharge.
            MeleeWeapon.Charger own=charger(h),mate=charger(peer);
            own.charges=3;own.partialCharge=0;
            for(int i=0;r.driver.due()!=own;i++){
                check(i<1000,"native Champion charger scheduled");
                CoopWandAreaSmoke.next(r);
            }
            float before=own.charges+own.partialCharge,peerBefore=mate.charges+mate.partialCharge;
            float expected=MeleeWeapon.Charger.masteryRechargeRate(own.chargeCap(),own.charges)
                    *MeleeWeapon.Charger.championRechargeMultiplier(0);
            CoopWandAreaSmoke.next(r);
            check(Math.abs(own.charges+own.partialCharge-before-expected)<.00001f
                    &&mate.charges+mate.partialCharge==peerBefore,"native scheduled 1.5x Champion recharge belongs to current owner");
            CoopTransitionSmoke.clearThreats(r);
            for(MeleeWeapon abilityWeapon:new MeleeWeapon[]{new WornShortsword(),new Shortsword(),new Sword(),
                    new Longsword(),new Greatsword(),new Rapier(),new WalkStick(),new Quarterstaff()}){
                abilityWeapon.level(5);abilityWeapon.identify();abilityWeapon.enchant(null);
                check(abilityWeapon.collect(h.belongings.backpack),"physical fixture for "+abilityWeapon.getClass().getSimpleName());
                CoopEquipmentSmoke.equip(r,h,abilityWeapon,CoopEquipment.SECONDARY);
                check(off(h)==abilityWeapon&&main(h)==first,"actual native offhand family equipped");
                CoopTransitionSmoke.clearThreats(r);
                int center=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
                CoopFirstShopSmoke.moveFixture(r,h,center);
                CoopFirstShopSmoke.moveFixture(r,peer,center-w);
                Rat target=CoopWandAreaSmoke.rat(r,center+(abilityWeapon instanceof Rapier?2:1),500,500);
                target.defenseSkill=0;
                ready(r,h);
                // Isolate distinct family executions. Existing live trackers are
                // already tested in begin/finish; do not mix them with each fixture.
                for(Class<? extends Buff> buff:java.util.Arrays.<Class<? extends Buff>>asList(
                        Talent.VariedChargeTracker.class,Talent.CombinedLethalityAbilityTracker.class,
                        Sword.CleaveTracker.class,Quarterstaff.DefensiveStance.class)){
                    Buff existing=h.buff(buff);if(existing!=null)existing.detach();
                }
                own.charges=4;own.partialCharge=0;peerBefore=mate.charges+mate.partialCharge;
                long action=h.actionSpendCount();float due=Actor.absoluteTime()+h.cooldown();
                boolean self=abilityWeapon instanceof WalkStick||abilityWeapon instanceof Quarterstaff;
                ability(r,h,abilityWeapon,self?h.pos:target.pos,true);
                check(h.actionSpendCount()==action+1&&main(h)==first&&off(h)==abilityWeapon
                        &&own.charges+own.partialCharge==3f&&mate.charges+mate.partialCharge==peerBefore,
                        "exact physical offhand one-charge, own native action "+abilityWeapon.getClass().getSimpleName());
                if(self){
                    check(h.buff(Quarterstaff.DefensiveStance.class)!=null&&peer.buff(Quarterstaff.DefensiveStance.class)==null
                            &&Math.abs(Actor.absoluteTime()+h.cooldown()-due)<.001f&&target.HP==500,
                            "native zero-time personal stance from actual offhand");
                }else check(target.HP<500&&Actor.absoluteTime()+h.cooldown()>due,
                        "real original offhand damage and action debt");
                if(abilityWeapon instanceof Rapier)check(first.level()!=abilityWeapon.level()
                        &&first.tier==abilityWeapon.tier&&first.buffedLvl()==abilityWeapon.buffedLvl(),
                        "rank 3 true same-tier twin upgrade without changing physical level");
                System.out.println("PASS Champion native physical secondary family "+abilityWeapon.getClass().getSimpleName()+" seat "+seat);
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1],path=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-champion-"),"0.3.2fix1",1006);
            if("families".equals(mode)){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopTenguSmoke.MasterySmoke.tenguSeed(),HeroClass.DUELIST,HeroClass.DUELIST)){
                    families(r,seat);
                }return;
            }
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                    Bundle root=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        finish(r,seat,root.getBundle("champion_verify"));
                    }
                }
                System.out.println("PASS fresh JVM original Champion physical secondary, combo identity, actual execution and varied refund seat "+seat);return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopTenguSmoke.MasterySmoke.tenguSeed(),HeroClass.DUELIST,HeroClass.DUELIST)){
                prepare(r,seat);
                Bundle proof=begin(r,seat),root=r.checkpoint();root.put("champion_verify",proof);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
                finish(r,seat,proof);
                System.out.println("PASS actual Champion native D10 choice, fixed talents, shared recharge, swap and physical offhand execution seat "+seat);
            }
        }
    }

    /** Real native Hourglass freeze with actual Champion physical slot custody,
     * private projection and fresh-process reconstruction. */
    public static final class ChampionFreezeSmoke {
        static com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass glass(Hero h){
            return h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass.class);
        }
        static com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass.timeFreeze freeze(Hero h){
            return h.buff(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass.timeFreeze.class);
        }
        static void swaps(CoopGeneratedRun r,Hero h,int main,int off){
            int seat=r.party.slotOf(h);Hero peer=r.party.heroes()[1-seat];
            ready(r,h);
            float now=Actor.absoluteTime(),due=now+h.cooldown(),peerDue=now+peer.cooldown();
            int charge=glass(h).coopCharge();float left=freeze(h).remainingTurns();
            long action=h.actionSpendCount();
            MeleeWeapon oldMain=(MeleeWeapon)h.belongings.weapon,oldOff=(MeleeWeapon)h.belongings.secondWep;
            CoopEquipmentSmoke.act(r,h,Kind.CHAMPION_SWAP,main,off,true);
            check(h.belongings.weapon==oldOff&&h.belongings.secondWep==oldMain&&h.actionSpendCount()==action+1
                    &&Actor.absoluteTime()==now&&Actor.absoluteTime()+h.cooldown()==due&&Actor.absoluteTime()+peer.cooldown()==peerDue
                    &&glass(h).coopCharge()==charge&&freeze(h).remainingTurns()==left
                    &&r.driver.recovery(seat)==null,"real native zero-time swap inside conscious freeze without affecting either clock or sand");
        }
        static Bundle build(CoopGeneratedRun r,int seat){
            ChampionSmoke.prepare(r,seat);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            MeleeWeapon peerRapier=(MeleeWeapon)peer.belongings.weapon;
            check(peerRapier instanceof Rapier&&peer.belongings.secondWep==null,"native one-weapon peer");
            CoopEquipmentSmoke.act(r,peer,Kind.CHAMPION_SWAP,handle(r,peer,peerRapier),0,true);
            check(peer.belongings.weapon==null&&peer.belongings.secondWep==peerRapier&&peer.quickSlots().getItem(0)==peerRapier,
                    "physical one-weapon exchange into empty primary");
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass g=
                    new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass();
            g.upgrade(2);g.identify(false);g.fillBattleCharge();
            check(g.collect(h.belongings.backpack),"physical Hourglass fixture");
            CoopEquipmentSmoke.equip(r,h,g,CoopEquipment.ARTIFACT);
            CoopTransitionSmoke.clearThreats(r);
            ready(r,h);int sand=g.coopCharge();
            CoopEquipmentSmoke.act(r,h,Kind.HOURGLASS_FREEZE,handle(r,h,g),0,true);
            check(freeze(h)!=null&&freeze(peer)==null&&g.coopCharge()==sand-1&&g.coopStopAllowed(h)
                    &&r.party.championSwapAllowed(h),"actual conscious native Hourglass only owner and exact activation cost");
            MeleeWeapon main=(MeleeWeapon)h.belongings.weapon,off=(MeleeWeapon)h.belongings.secondWep;
            swaps(r,h,handle(r,h,main),handle(r,h,off));
            Bundle proof=new Bundle();
            proof.put("owner",h.id());proof.put("companion",peer.id());
            proof.put("sand",g.coopCharge());proof.put("duration",freeze(h).remainingTurns());
            proof.put("time",Actor.absoluteTime());proof.put("ownDue",Actor.absoluteTime()+h.cooldown());
            proof.put("peerDue",Actor.absoluteTime()+peer.cooldown());proof.put("charger",charger(h).id());
            proof.put("mainLevel",h.belongings.weapon.level());proof.put("offLevel",h.belongings.secondWep.level());
            return proof;
        }
        static void restoreProof(CoopGeneratedRun r,int seat,Bundle proof){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            check(h.id()==proof.getInt("owner")&&peer.id()==proof.getInt("companion")
                    &&h.belongings.weapon instanceof Sword&&h.belongings.secondWep instanceof Rapier
                    &&peer.belongings.weapon==null&&peer.belongings.secondWep instanceof Rapier
                    &&h.belongings.weapon!=peer.belongings.secondWep&&h.belongings.secondWep!=peer.belongings.secondWep
                    &&r.party.ownerOf(h.belongings.weapon)==h&&r.party.ownerOf(h.belongings.secondWep)==h
                    &&r.party.ownerOf(peer.belongings.secondWep)==peer
                    &&h.quickSlots().getItem(0)==h.belongings.secondWep&&peer.quickSlots().getItem(0)==peer.belongings.secondWep
                    &&h.belongings.weapon.level()==proof.getInt("mainLevel")&&h.belongings.secondWep.level()==proof.getInt("offLevel"),
                    "physical swapped slots, distinct owner items, quickslots and true native levels persisted");
            check(glass(h)!=null&&freeze(h)!=null&&glass(h).coopStopAllowed(h)&&freeze(peer)==null
                    &&glass(h).coopCharge()==proof.getInt("sand")
                    &&freeze(h).remainingTurns()==proof.getFloat("duration")&&charger(h).id()==proof.getInt("charger")
                    &&Math.abs(Actor.absoluteTime()-proof.getFloat("time"))<.001f
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-proof.getFloat("ownDue"))<.001f
                    &&Math.abs(Actor.absoluteTime()+peer.cooldown()-proof.getFloat("peerDue"))<.001f,
                    "same actual native Hourglass, recharge Actor and frozen scheduler reconstructed");
            for(int i=0;i<2;i++){
                CoopWorldJournal.Frame frame=r.driver.journal().snapshot(i);
                com.badlogic.gdx.utils.JsonValue json=new com.badlogic.gdx.utils.JsonReader().parse(
                        com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(frame,true,-1));
                com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient.validateFrame(json,i);
                com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene.ChampionSwapPlan plan=
                        com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene.ChampionSwapPlan.select(json,i);
                check(plan!=null&&plan.primary==(i==seat?handle(r,h,h.belongings.weapon):0)
                        &&plan.secondary==(i==seat?handle(r,h,h.belongings.secondWep):handle(r,peer,peer.belongings.secondWep)),
                        "exact private action-tag projection after native room persistence");
            }
            swaps(r,h,handle(r,h,h.belongings.weapon),handle(r,h,h.belongings.secondWep));
            check(h.belongings.weapon instanceof Rapier&&h.belongings.secondWep instanceof Sword,"resumed native zero-time swap");
            CoopEquipmentSmoke.act(r,h,Kind.HOURGLASS_STOP,handle(r,h,glass(h)),0,true);
            check(freeze(h)==null&&r.party.championSwapAllowed(h),"conscious freeze can exit normally");
            ready(r,peer);
            CoopEquipmentSmoke.act(r,peer,Kind.CHAMPION_SWAP,0,handle(r,peer,peer.belongings.secondWep),true);
            check(peer.belongings.weapon instanceof Rapier&&peer.belongings.secondWep==null
                    &&peer.quickSlots().getItem(0)==peer.belongings.weapon,"empty-primary restored physical peer can swap back");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1],path=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-champion-freeze-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                    Bundle root=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        restoreProof(r,seat,root.getBundle("champion_freeze_verify"));
                    }
                }
                System.out.println("PASS fresh JVM Champion native Hourglass swap, physical empty slot ownership, private tag and resumed clock seat "+seat);return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopTenguSmoke.MasterySmoke.tenguSeed(),HeroClass.DUELIST,HeroClass.DUELIST)){
                Bundle proof=build(r,seat),root=r.checkpoint();root.put("champion_freeze_verify",proof);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
                restoreProof(r,seat,proof);
            }
            System.out.println("PASS actual conscious freeze swap and empty-slot native ownership/checkpoint seat "+seat);
        }
    }

    /** Controlled map geometry, real crown pickup and native zero-time duel.
     * No synthetic combat implementation or global hero switch. */
    public static final class ChallengeSmoke {
        public static final Talent[] TRAIN={Talent.CLOSE_THE_GAP,Talent.INVIGORATING_VICTORY,Talent.ELIMINATION_MATCH};
        static ClassArmor armor(Hero h){return (ClassArmor)h.belongings.armor;}
        public static HeroClass hero(int slot,int seat){return seat==slot?HeroClass.DUELIST:HeroClass.WARRIOR;}
        public static void prepare(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            check(owner.heroClass==HeroClass.DUELIST&&(peer.heroClass==HeroClass.WARRIOR||peer.heroClass==HeroClass.DUELIST)
                    &&rapier(owner)!=null,"actual Duelist and native peer starters");
            check(!r.party.canChooseArmorAbility(owner,1),"early Challenge choice closed");
            while(owner.lvl<30)owner.earnExp(owner.maxExp(),null);
            int depth=Dungeon.depth;
            try{
                Dungeon.depth=20;
                check(r.party.ledger().registerBoss(20,0,54323),"controlled boss receipt for native crown");
                com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown crown=new com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown();
                r.floor.drop(crown,owner.pos);r.party.refreshVision();
                int id=-1;
                for(CoopWorldJournal.HeapView row:r.driver.journal().snapshot(seat).visibleHeaps)
                    if(row.cell==owner.pos&&row.image==crown.image())id=row.itemHandle;
                check(id>0,"real physical crown");
                CoopEquipmentSmoke.act(r,owner,Kind.PICKUP_ITEM,id,0,true);
                CoopEquipmentSmoke.act(r,owner,Kind.PICKUP_ITEM,id,0,false);
            }finally{Dungeon.depth=depth;}
            CoopEquipmentSmoke.act(r,owner,Kind.CHOOSE_ARMOR_ABILITY,1,0,true);
            check(owner.armorAbility instanceof Challenge&&peer.armorAbility==null,"only native Duelist chooses Challenge");
            CoopEquipmentSmoke.act(r,owner,Kind.CHOOSE_ARMOR_ABILITY,1,0,false);
            int budget=owner.talentPointsAvailable(4);check(budget>=9,"native earned talent budget");
            for(Talent talent:TRAIN){
                int id=talent.ordinal()+1;
                CoopEquipmentSmoke.act(r,peer,Kind.UPGRADE_TALENT,id,0,false);
                for(int rank=0;rank<3;rank++)CoopEquipmentSmoke.act(r,owner,Kind.UPGRADE_TALENT,id,rank,true);
                check(owner.rawTalentPoints(talent)==3&&peer.rawTalentPoints(talent)==0,"three actual owner ranks");
            }
            check(owner.talentPointsAvailable(4)==budget-9,"exact lawful spending");
        }
        static Rat rat(int cell){
            Rat mob=new Rat();mob.pos=cell;mob.HP=mob.HT=500;mob.defenseSkill=0;mob.state=mob.PASSIVE;
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(mob,90f);
            return mob;
        }
        public static int geometry(CoopGeneratedRun r,int seat,boolean rejected){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width(),old=c-3;
            CoopFirstShopSmoke.moveFixture(r,h,old);CoopFirstShopSmoke.moveFixture(r,p,c+1+w);
            Rat rival=rat(c+1),spectator=rat(c+2+w);
            // A normal hunting-capable rival; native aggro never changes a
            // PASSIVE mob into HUNTING, and would not uphold the stair gate.
            rival.state=rival.WANDERING;
            armor(h).charge=100;
            h.HP=h.HT=100;p.HP=p.HT=100;
            r.party.refreshVision();
            if(rejected){
                CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,h.pos,0,false);
                CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,p.pos,0,false);
                CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-w,0,false);
                check(armor(h).charge==100&&h.pos==old&&h.buff(Challenge.DuelParticipant.class)==null,"invalid empty/ally/self no movement or debit");
            }
            ready(r,h);
            float due=Math.max(0,h.cooldown());
            Actor.rebaseCoopActor(p,due+.125f);
            Actor.rebaseCoopActor(rival,due+30f);
            Actor.rebaseCoopActor(spectator,due+31f);
            Buff.affect(spectator,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness.class,25f);
            Buff.affect(h,Invisibility.class,20f);
            r.party.refreshVision();
            return c;
        }
        static float deadline(Actor actor){return Actor.absoluteTime()+actor.cooldown();}
        static Bundle cast(CoopGeneratedRun r,int seat,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int w=r.floor.width();
            Rat rival=(Rat)Actor.findChar(c+1),spectator=(Rat)Actor.findChar(c+2+w);
            float ownDue=deadline(h),peerDue=deadline(p),rivalDue=deadline(rival),spectatorDue=deadline(spectator),
                    oldWeak=deadline(spectator.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness.class));
            int peerHP=p.HP;long peerSpends=p.actionSpendCount();
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,rival.pos,0,true);
            check(h.pos==c&&h.invisible==0&&Math.abs(armor(h).charge-65f)<.001f
                    &&Math.abs(deadline(h)-ownDue)<.001f&&Math.abs(deadline(p)-peerDue)<.001f
                    &&p.HP==peerHP&&p.actionSpendCount()==peerSpends,"native nearest blink, personal 35 charge, zero time");
            check(h.buff(Challenge.DuelParticipant.class)!=null&&rival.buff(Challenge.DuelParticipant.class)!=null
                    &&p.buff(Challenge.DuelParticipant.class)==null&&p.buff(Challenge.SpectatorFreeze.class)==null
                    &&spectator.buff(Challenge.SpectatorFreeze.class)!=null&&!rival.isInvulnerable(Challenge.class)
                    &&spectator.isInvulnerable(Challenge.class)&&!p.isInvulnerable(Challenge.class)
                    &&rival.isTargeting(h),"paired native duel and only actual enemy spectator protected");
            check(Math.abs(deadline(rival)-rivalDue)<.001f&&Math.abs(deadline(spectator)-spectatorDue-10f)<.001f
                    &&Math.abs(deadline(spectator.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness.class))-oldWeak-10f)<.001f,
                    "native whole-ten-turn character and existing buff delay, not rival/player time");
            check(!r.party.canActivateArmorAbility(h),"no overlapping session");
            long ownSpends=h.actionSpendCount();
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,rival.pos,0,false);
            check(h.actionSpendCount()==ownSpends,"no second cast of active challenge");
            // Native actual protection rejects ordinary damage and further buffs.
            int old=spectator.HP;
            spectator.damage(12,p);
            Buff.affect(spectator,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable.class,3f);
            check(spectator.HP==old&&spectator.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable.class)==null,
                    "real frozen enemy immunity to damage and new buff, not peer invulnerability");
            h.damage(12,rival);int taken=100-h.HP;
            check(taken>0&&h.HP>0,"actual native Hero.damage records duel wounds");
            Bundle proof=new Bundle();proof.put("owner",h.id());proof.put("rival",rival.id());proof.put("spectator",spectator.id());
            proof.put("taken",taken);proof.put("delay",spectatorDue);proof.put("weak",oldWeak);proof.put("cell",c);return proof;
        }
        static void finish(CoopGeneratedRun r,int seat,Bundle proof){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Char rival=Actor.findCharById(proof.getInt("rival")),spectator=Actor.findCharById(proof.getInt("spectator"));
            check(h.id()==proof.getInt("owner")&&h.buff(Challenge.DuelParticipant.class)!=null&&rival!=null&&spectator!=null
                    &&spectator.buff(Challenge.SpectatorFreeze.class)!=null&&p.buff(Challenge.DuelParticipant.class)==null,
                    "same owner/rival/spectator active native session");
            // Reload restores the original Rat's nonzero evasion (the write fixture
            // used defenseSkill=0); do not make a legitimate native miss fail a
            // capability test. At this actual decision boundary use a reproducible
            // headless test RNG state, not a forced hit or altered hero/monster stats.
            ready(r,p);
            com.watabou.utils.Random.restoreCoopBase(25214905967L);
            int peerHP=p.HP,before=rival.HP;long spends=p.actionSpendCount();
            CoopEquipmentSmoke.act(r,p,Kind.ATTACK,rival.id(),0,true);
            check(rival.HP<before&&p.actionSpendCount()>spends&&!p.isInvulnerable(Challenge.class),"ordinary unchallenged Warrior still attacks actual rival");
            float remaining=spectator.buff(Challenge.SpectatorFreeze.class).cooldown(),delayed=deadline(spectator);
            int hp=h.HP;
            rival.damage(rival.HP+100,p,DamageTag.UNAVOIDABLE);
            int rank=h.pointsInTalent(Talent.INVIGORATING_VICTORY);
            int heal=(int)Math.round(proof.getInt("taken")*(1f-Math.pow(.707f,rank)))+5*rank;
            check(Actor.findCharById(rival.id())==null&&h.HP==Math.min(h.HT,hp+heal)&&p.HP==peerHP
                    &&h.buff(Challenge.DuelParticipant.class)==null&&spectator.buff(Challenge.SpectatorFreeze.class)==null
                    &&h.buff(Challenge.EliminationMatchTracker.class)!=null&&p.buff(Challenge.EliminationMatchTracker.class)==null,
                    "real death settles owner-only original wound recovery and discount, releases all spectators");
            check(Math.abs(deadline(spectator)-delayed+remaining)<.001f&&!spectator.isInvulnerable(Challenge.class),
                    "refund exactly outstanding native spectator delay");
            float discount=h.armorAbility.chargeUse(h);
            check(Math.abs(discount-35f*Math.pow(.84f,3))<.001f,"original rank-three elimination discount");
            // The previous spectator is an actual now-active enemy. Rechallenge
            // promptly, then allow the new native duel to expire naturally.
            ready(r,h);
            float charge=armor(h).charge,cost=h.armorAbility.chargeUse(h);
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,spectator.pos,0,true);
            check(Math.abs(armor(h).charge-charge+cost)<.001f&&h.buff(Challenge.EliminationMatchTracker.class)==null,
                    "rechallenge debits exact discounted charge and consumes personal tracker");
            for(int i=0;h.buff(Challenge.DuelParticipant.class)!=null;i++){
                check(i<500,"native challenge timer expires");
                CoopWandAreaSmoke.next(r);
            }
            check(spectator.buff(Challenge.DuelParticipant.class)==null&&h.buff(Challenge.EliminationMatchTracker.class)!=null,
                    "native timeout releases paired target and grants elimination window");
        }
        static void preflight(CoopGeneratedRun r,int seat,int c){
            Hero h=r.party.heroes()[seat];Char rival=Actor.findChar(c+1);
            int old=h.pos;float cost=armor(h).charge;long spends=h.actionSpendCount();
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap trap=r.floor.setTrap(
                    new com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap().hide(),c);
            Level.set(c,Terrain.SECRET_TRAP);r.party.refreshVision();
            check(trap.active&&!trap.visible&&r.floor.hiddenTrapAt(c),"actual natively hideable trap fixture before rejected cast");
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,rival.pos,0,false);
            check(trap.active&&!trap.visible&&h.pos==old&&armor(h).charge==cost&&h.actionSpendCount()==spends,
                    "unsafe hidden native trap is neither triggered nor identified by the refused cast");
            r.floor.traps.remove(c);Level.set(c,Terrain.EMPTY);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo boss=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo();
            boss.pos=c-r.floor.width();boss.state=boss.PASSIVE;
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(boss,90f);
            r.party.refreshVision();
            check(Char.hasProp(boss,Char.Property.BOSS)&&r.party.canActivateArmorAbility(h),"boss type is not exposed by private ability-ready field");
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,boss.pos,0,false);
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,rival.pos,0,false);
            check(h.pos==old&&armor(h).charge==cost&&h.buff(Challenge.DuelParticipant.class)==null
                    &&boss.buff(Challenge.SpectatorFreeze.class)==null,"real boss target and collateral unsafe freeze rejected");
            boss.destroyWithoutRewards();
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic mimic=
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic.fromContent(c-r.floor.width(),
                            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic.class,1,
                            java.util.Collections.singletonList(new com.shatteredpixel.shatteredpixeldungeon.items.Gold(5)));
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(mimic,90f);
            r.party.refreshVision();
            check(mimic.alignment==Char.Alignment.NEUTRAL&&r.party.canActivateArmorAbility(h),
                    "real neutral native mimic, ability-ready does not signal type");
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,mimic.pos,0,false);
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,rival.pos,0,false);
            check(mimic.alignment==Char.Alignment.NEUTRAL&&mimic.buff(Challenge.SpectatorFreeze.class)==null
                    &&mimic.buff(Challenge.DuelParticipant.class)==null&&armor(h).charge==cost&&h.pos==old,
                    "unported native mimic reveal path never reached by target or collateral freeze");
            mimic.destroyWithoutRewards();
            Buff.affect(rival,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability.class,10f);
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,rival.pos,0,false);
            rival.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability.class).detach();
            check(h.pos==old&&armor(h).charge==cost&&h.actionSpendCount()==spends,"native invulnerable rival no payment");
            r.party.refreshVision();
        }
        static void defeatOwner(CoopGeneratedRun r,int seat,Bundle proof){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Char rival=Actor.findCharById(proof.getInt("rival")),spectator=Actor.findCharById(proof.getInt("spectator"));
            float delayed=deadline(spectator),rest=spectator.buff(Challenge.SpectatorFreeze.class).cooldown();
            h.damage(h.HP+1000,rival,DamageTag.UNAVOIDABLE);
            check(r.party.life(seat)==CoopParty.Life.DOWNED&&h.HP==0&&p.isAlive()
                    &&h.buff(Challenge.DuelParticipant.class)==null&&rival.buff(Challenge.DuelParticipant.class)==null
                    &&spectator.buff(Challenge.SpectatorFreeze.class)==null&&h.buff(Challenge.EliminationMatchTracker.class)==null
                    &&p.buff(Challenge.EliminationMatchTracker.class)==null&&Math.abs(deadline(spectator)-delayed+rest)<.001f,
                    "native owner defeat cleans session and refunds old delays, never heals/rescues or grants discount");
        }
        static void checkDefeatRestored(CoopGeneratedRun r,int seat,Bundle proof){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Char rival=Actor.findCharById(proof.getInt("rival")),spectator=Actor.findCharById(proof.getInt("spectator"));
            check(r.party.life(seat)==CoopParty.Life.DOWNED&&h.HP==0&&p.isAlive()
                    &&h.buff(Challenge.DuelParticipant.class)==null&&rival!=null&&rival.buff(Challenge.DuelParticipant.class)==null
                    &&spectator!=null&&spectator.buff(Challenge.SpectatorFreeze.class)==null
                    &&h.buff(Challenge.EliminationMatchTracker.class)==null,"fresh JVM downed owner and both free original mobs, no orphan session");
        }
        static void corrupt(Bundle root){
            int spectator=root.getBundle("challenge_verify").getInt("spectator");
            boolean found=false;
            for(Bundle mob:root.getBundle("levels").getBundle("1").getBundleArray("mobs"))
                if(mob.getInt("id")==spectator)
                    for(Bundle buff:mob.getBundleArray("buffs"))if(buff.contains("coop_owner")&&buff.contains("coop_rival")){
                        buff.put("coop_owner",Integer.MAX_VALUE);found=true;
                    }
            check(found,"actual serialized spectator owner field to corrupt");
            try(CoopGeneratedRun ignored=CoopGeneratedRun.restore(root)){
                throw new AssertionError("malformed saved Challenge ownership admitted");
            }catch(java.io.IOException expected){
                check(expected.getCause()!=null&&String.valueOf(expected.getCause().getMessage()).contains("Invalid saved challenge spectator"),
                        "exact native linkage validation, not an unrelated restore failure: "+expected.getCause());
            }
        }
        static void transition(CoopGeneratedRun r,int seat,Bundle proof){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Level first=r.floor;Char rival=Actor.findCharById(proof.getInt("rival"));
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob spectator=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)Actor.findCharById(proof.getInt("spectator"));
            int hCell=h.pos,pCell=p.pos,id=spectator.id();
            com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition exit=CoopTransitionSmoke.stair(first,
                    com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT);
            CoopTransitionSmoke.place(r,exit);
            for(int slot=0;slot<2;slot++)r.party.inputs().submit(slot,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.TRANSITION,exit.cell(),0);
            check(r.party.votedTransition()==null&&r.floor==first&&r.party.hasThreat(),"active native duel cannot bypass real two-seat stair threat gate");
            r.party.inputs().invalidateWorldInput();
            CoopFirstShopSmoke.moveFixture(r,h,hCell);CoopFirstShopSmoke.moveFixture(r,p,pCell);
            rival.damage(rival.HP+100,p,DamageTag.UNAVOIDABLE);
            check(h.buff(Challenge.DuelParticipant.class)==null&&spectator.buff(Challenge.SpectatorFreeze.class)==null,"real rival death released session before travel");
            CoopTransitionSmoke.place(r,exit);
            int safe=-1;
            for(int i=0;i<first.length();i++)if(first.insideMap(i)&&first.passable[i]&&!first.pit[i]
                    &&first.traps.get(i)==null&&first.plants.get(i)==null&&first.getTransition(i)==null&&Actor.findChar(i)==null
                    &&!h.fieldOfView[i]&&!p.fieldOfView[i]){safe=i;break;}
            check(safe>=0,"generated remote retained living enemy fixture");
            spectator.pos=safe;spectator.state=spectator.PASSIVE;spectator.clearEnemy();r.party.refreshVision();
            for(int i=0;r.party.inputs().mode()!=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Mode.EXPLORATION;i++){
                check(i<300,"ordinary combat linger resolves");CoopWandAreaSmoke.next(r);
            }
            CoopTransitionSmoke.untilHero(r);CoopTransitionSmoke.vote(r,exit);
            check(r.party.votedTransition()==exit&&r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==2,
                    "actual native floor transition after ordinary duel ends");
            check(first.mobs.contains(spectator)&&spectator.buff(Challenge.SpectatorFreeze.class)==null,"no frozen actor retained on prior floor");
            r.checkpoint();
            CoopTransitionSmoke.clearThreats(r);
            com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition entry=CoopTransitionSmoke.stair(r.floor,
                    com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_ENTRANCE);
            CoopTransitionSmoke.place(r,entry);CoopTransitionSmoke.untilHero(r);CoopTransitionSmoke.vote(r,entry);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&r.floor==first&&Dungeon.depth==1
                    &&Actor.findCharById(id)==spectator&&spectator.buff(Challenge.SpectatorFreeze.class)==null,
                    "native retained-floor revisit same actual released actor");
            r.checkpoint();
        }
        static void distanceOrRoots(CoopGeneratedRun r,int seat,int c,boolean roots){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Char rival=Actor.findChar(c+1),spectator=Actor.findChar(c+2+r.floor.width());
            int old=h.pos;
            if(roots)Buff.affect(h,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class,6f);
            else rival.pos=c+3;
            r.party.refreshVision();
            float start=Actor.absoluteTime();
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,rival.pos,0,true);
            check(h.pos==(roots?old:c+1)&&(!roots||h.rooted)&&h.buff(Challenge.DuelParticipant.class)!=null
                    &&spectator.buff(Challenge.SpectatorFreeze.class)!=null&&armor(h).charge==65f,
                    "native rooted close-target challenge or extended close-the-gap landing");
            if(roots){
                rival.damage(rival.HP+100,p,DamageTag.UNAVOIDABLE);
                check(h.buff(Challenge.DuelParticipant.class)==null&&spectator.buff(Challenge.SpectatorFreeze.class)==null,
                        "rooted caster still settles native rival defeat");
            }else{
                for(int i=0;i<4;i++)CoopEquipmentSmoke.act(r,h,Kind.CELL,h.pos-1,0,true);
                check(h.pos==old&&r.floor.distance(h.pos,rival.pos)==6,"four actual personal native movements beyond original duel radius");
                for(int i=0;h.buff(Challenge.DuelParticipant.class)!=null;i++){
                    check(i<50,"distance departure cleans native duel");CoopWandAreaSmoke.next(r);
                }
                check(rival.isAlive()&&rival.buff(Challenge.DuelParticipant.class)==null
                        &&spectator.buff(Challenge.SpectatorFreeze.class)==null&&Actor.absoluteTime()-start<10f,
                        "actual native radius departure releases living rival and spectator before full duration");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1],path=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-challenge-"),"0.3.2fix1",1006);
            if("corrupt".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){corrupt(store.read());}
                System.out.println("PASS rejected actual corrupt Challenge spectator owner checkpoint seat "+seat);return;
            }
            if("down-read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                    Bundle root=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){checkDefeatRestored(r,seat,root.getBundle("challenge_verify"));}
                }
                System.out.println("PASS fresh JVM native downed Challenge owner, released rival and spectator seat "+seat);return;
            }
            if("distance".equals(mode)||"rooted".equals(mode)){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,hero(0,seat),hero(1,seat))){
                    prepare(r,seat);int c=geometry(r,seat,false);
                    distanceOrRoots(r,seat,c,"rooted".equals(mode));
                    System.out.println("PASS actual Challenge "+mode+" native timing and cleanup seat "+seat);
                }
                return;
            }
            if("down-write".equals(mode)||"transition".equals(mode)||"overlap".equals(mode)){
                boolean overlap="overlap".equals(mode);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,overlap?HeroClass.DUELIST:hero(0,seat),overlap?HeroClass.DUELIST:hero(1,seat))){
                    prepare(r,seat);
                    Hero peer=r.party.heroes()[1-seat];
                    if(overlap){
                        CoopEquipmentSmoke.act(r,peer,Kind.CHOOSE_ARMOR_ABILITY,1,0,true);armor(peer).charge=100;
                    }
                    int c=geometry(r,seat,true);preflight(r,seat,c);Bundle proof=cast(r,seat,c);
                    if("transition".equals(mode)){
                        transition(r,seat,proof);
                        System.out.println("PASS native Challenge preflight, blocked active stairs, actual departure and released retained-floor actor seat "+seat);
                    }else if(overlap){
                        Char rival=Actor.findCharById(proof.getInt("rival"));int hp=rival.HP;float charge=armor(peer).charge;
                        check(!r.party.canActivateArmorAbility(peer),"second lawful Challenge owner cannot overlap global spectator clock");
                        CoopEquipmentSmoke.act(r,peer,Kind.TARGET_ARMOR_ABILITY,rival.pos,0,false);
                        check(armor(peer).charge==charge&&peer.buff(Challenge.DuelParticipant.class)==null,"second cast no charge or pair");
                        CoopEquipmentSmoke.act(r,peer,Kind.ATTACK,rival.id(),0,true);
                        check(rival.HP<hp,"second Duelist ordinary physical attack remains legal");
                        System.out.println("PASS two lawful Challenge Duelists no overlapping delay; ordinary physical attack seat "+seat);
                    }else{
                        defeatOwner(r,seat,proof);
                        Bundle root=r.checkpoint();root.put("challenge_verify",proof);
                        try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
                        System.out.println("PASS native Challenge preflight and downed owner exact release checkpoint seat "+seat);
                    }
                }
                return;
            }
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                    Bundle root=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        check(r.party.crownUnlocked()&&r.party.armorAbilityIndex(r.party.heroes()[seat])==1,"native restored crown choice");
                        for(Talent t:TRAIN)check(r.party.heroes()[seat].rawTalentPoints(t)==3,"native restored talent rank");
                        finish(r,seat,root.getBundle("challenge_verify"));
                        System.out.println("PASS fresh JVM actual Challenge session and native owner settlement seat "+seat);
                    }
                }
                return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,hero(0,seat),hero(1,seat))){
                prepare(r,seat);int c=geometry(r,seat,true);Bundle proof=cast(r,seat,c);
                Bundle root=r.checkpoint();root.put("challenge_verify",proof);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
                finish(r,seat,proof);
                System.out.println("PASS native Challenge zero-time blink/freeze/three talents/mixed class actor and save seat "+seat);
            }
        }
    }

    /** The production crown entry remains closed. The test uses original ClassArmor
     * upgrade/Talent initialization after a genuine physical crown receipt. */
    public static final class ElementalStrikeSmoke {
        public static final Talent[] TRAIN={Talent.ELEMENTAL_REACH,Talent.STRIKING_FORCE,Talent.DIRECTED_POWER};
        public static Weapon.Enchantment enchantment(String kind){
            switch(kind){
                case "none": return null;
                case "Blocking":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking();
                case "Vampiric":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Vampiric();
                case "Projecting":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting();
                case "Blazing":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing();
                case "Chilling":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Chilling();
                case "Shocking":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking();
                case "Eldritch":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Eldritch();
                case "Annoying":return new Annoying();
                case "Elastic":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Elastic();
                case "Pressurized":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Pressurized();
                case "Displacing":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Displacing();
                case "Wondrous":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wondrous();
                case "Unstable":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Unstable();
                case "Sweeping":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Sweeping();
                case "Explosive":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive();
                case "Dazzling":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Dazzling();
                case "Lucky":return new Lucky();
                case "Corrupting":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Corrupting();
                case "Grim":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Grim();
                case "Sacrificial":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Sacrificial();
                case "Friendly":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Friendly();
                case "Heavy":return new Heavy();
                case "Wayward":return new Wayward();
                case "Polarized":return new Polarized();
                case "Blooming":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blooming();
                case "Kinetic":return new Kinetic();
                case "Crystal":return new Crystal();
                case "Venomous":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Venomous();
                case "Vorpal":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Vorpal();
                case "CorrosionEnchanted":return new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.CorrosionEnchanted();
                default:throw new AssertionError("unsupported diagnostic "+kind);
            }
        }
        public static boolean hits(String kind){return "none".equals(kind)||"Projecting".equals(kind);}
        static ClassArmor armor(Hero h){return (ClassArmor)h.belongings.armor;}
        public static void prepare(CoopGeneratedRun r,int seat,String kind){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            MeleeWeapon weapon=rapier(h);
            check(p.heroClass==HeroClass.WARRIOR&&!r.party.canChooseArmorAbility(h,2),"production Elemental Strike choice closed");
            while(h.lvl<30)h.earnExp(h.maxExp(),null);
            int depth=Dungeon.depth;
            try{
                Dungeon.depth=20;
                check(r.party.ledger().registerBoss(20,0,54323),"controlled boss receipt for native physical crown");
                com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown crown=new com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown();
                r.floor.drop(crown,h.pos);r.party.refreshVision();
                int id=-1;
                for(CoopWorldJournal.HeapView row:r.driver.journal().snapshot(seat).visibleHeaps)
                    if(row.cell==h.pos&&row.image==crown.image())id=row.itemHandle;
                check(id>0,"actual crown handle");
                CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,id,0,true);
            }finally{Dungeon.depth=depth;}
            check(r.party.crownUnlocked()&&!r.party.canChooseArmorAbility(h,2),"normal choice still explicitly closed even after real crown");
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_ARMOR_ABILITY,2,0,false);
            com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor old=h.belongings.armor;
            ClassArmor upgraded=ClassArmor.upgrade(h,old);
            int quick=h.quickSlots().getSlot(old);
            old.suspendForVault(h);h.belongings.armor=upgraded;upgraded.activate(h);
            if(quick>=0)h.quickSlots().setSlot(quick,upgraded);
            h.armorAbility=h.heroClass.armorAbilities()[1];Talent.initArmorTalents(h);
            check(h.armorAbility instanceof ElementalStrike&&r.party.armorAbilityIndex(h)==2&&p.armorAbility==null,
                    "isolated test-only native armor setup, not production admission");
            int budget=h.talentPointsAvailable(4);check(budget>=9,"actual talent budget");
            for(Talent talent:TRAIN){
                int id=talent.ordinal()+1;
                CoopEquipmentSmoke.act(r,p,Kind.UPGRADE_TALENT,id,0,false);
                for(int rank=0;rank<3;rank++)CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,id,rank,true);
                check(h.rawTalentPoints(talent)==3&&p.rawTalentPoints(talent)==0,"owner native three talent ranks");
            }
            check(h.talentPointsAvailable(4)==budget-9,"exact native spending");
            // The actual +0 Rapier can legitimately roll 1 against native
            // Rat DR 1. This one projection fixture needs a guaranteed
            // positive physical hit, not probabilistic "no hit" ambiguity.
            if("Projecting".equals(kind))weapon.level(3);
            weapon.enchant(enchantment(kind));
        }
        static Rat rat(int cell){
            Rat rat=new Rat();rat.pos=cell;rat.HP=rat.HT=500;rat.defenseSkill=0;rat.state=rat.PASSIVE;
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(rat,90f);return rat;
        }
        public static int geometry(CoopGeneratedRun r,int seat,String kind,boolean rejected){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c+w);
            Rat a=rat(hits(kind)?c-1:c),b=rat(c+1);
            armor(h).charge=100;h.HT=100;h.HP=60;p.HP=p.HT=100;
            r.party.refreshVision();
            ready(r,h);
            float due=Math.max(0,h.cooldown());
            Actor.rebaseCoopActor(p,due+.125f);Actor.rebaseCoopActor(a,due+30f);Actor.rebaseCoopActor(b,due+31f);
            Buff.affect(h,Invisibility.class,20f);Buff.affect(p,Invisibility.class,20f);
            r.party.refreshVision();
            if(rejected){
                MeleeWeapon weapon=rapier(h);Weapon.Enchantment normal=weapon.enchantment;
                long spends=h.actionSpendCount();weapon.enchant(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Unstable());
                check(r.party.canActivateArmorAbility(h),"public ready does not reveal unsupported enchantment");
                CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);
                check(armor(h).charge==100&&h.actionSpendCount()==spends&&a.HP==500&&b.HP==500,
                        "unreviewed multi-actor Unstable domain refused without substituting a default cone");
                weapon.enchant(normal);
                CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,h.pos,0,false);
                check(armor(h).charge==100&&h.actionSpendCount()==spends,"invalid self aim no debit");
            }
            return c;
        }
        static float deadline(Actor actor){return Actor.absoluteTime()+actor.cooldown();}
        static Bundle cast(CoopGeneratedRun r,int seat,String kind,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Rat a=(Rat)Actor.findChar(hits(kind)?c-1:c),b=(Rat)Actor.findChar(c+1);
            float start=deadline(h),other=deadline(p),delay=h.attackDelay();long peerSpends=p.actionSpendCount();
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,true);
            check(Math.abs(armor(h).charge-75f)<.001f&&Math.abs(deadline(h)-start-delay)<.001f
                    &&Math.abs(deadline(p)-other)<.001f&&p.actionSpendCount()==peerSpends&&p.HP==100
                    &&h.invisible==0&&p.invisible>0,"exact original 25 charge, native owner attack-time and personal invisibility/ordinary peer safety");
            if(hits(kind)){
                check(a.HP<500&&b.HP<500,"real primary physical attack and original secondary cone damage");
            }else{
                check(a.HP==500&&b.HP==500,"original non-damaging shield/healing cone does not fabricate damage");
            }
            if("Blocking".equals(kind)){
                Barrier barrier=h.buff(Barrier.class);
                check(barrier!=null&&barrier.shielding()==23&&p.buff(Barrier.class)==null,"exact native 6*2*1.9 personal shield");
            }
            if("Vampiric".equals(kind))check(h.HP==70&&p.HP==100,"exact native 2.5*2*1.9 rounded heal only owner");
            ElementalStrike.DirectedPowerTracker boost=h.buff(ElementalStrike.DirectedPowerTracker.class);
            if(!hits(kind))check(boost!=null&&Math.abs(boost.enchBoost-1.8f)<.001f&&p.buff(ElementalStrike.DirectedPowerTracker.class)==null,
                    "exact original directed enchant multiplier for two targets without primary attack");
            Bundle proof=new Bundle();proof.put("owner",h.id());proof.put("a",a.id());proof.put("b",b.id());
            proof.put("a_hp",a.HP);proof.put("b_hp",b.HP);proof.put("owner_hp",h.HP);
            proof.put("charge",armor(h).charge);proof.put("boost",boost==null?-1f:boost.enchBoost);proof.put("cell",c);return proof;
        }
        static void verify(CoopGeneratedRun r,int seat,String kind,Bundle proof){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Char a=Actor.findCharById(proof.getInt("a")),b=Actor.findCharById(proof.getInt("b"));
            check(h.id()==proof.getInt("owner")&&h.armorAbility instanceof ElementalStrike&&a!=null&&b!=null
                    &&a.HP==proof.getInt("a_hp")&&b.HP==proof.getInt("b_hp")&&h.HP==proof.getInt("owner_hp")
                    &&Math.abs(armor(h).charge-proof.getFloat("charge"))<.001f&&p.HP==100
                    &&r.party.ownerOf(rapier(h))==h&&r.party.armorAbilityIndex(h)==2,
                    "same native physical weapon, actual cone damage and owner charge checkpoint");
            ElementalStrike.DirectedPowerTracker boost=h.buff(ElementalStrike.DirectedPowerTracker.class);
            check(Math.abs((boost==null?-1f:boost.enchBoost)-proof.getFloat("boost"))<.001f,
                    "exact native temporary directed power value preserved until scheduled expiry");
            Weapon.Enchantment expected=enchantment(kind),actual=rapier(h).enchantment;
            check(expected==null?actual==null:actual!=null&&expected.getClass()==actual.getClass(),"exact physical enchantment persists");
            for(int i=0;h.buff(ElementalStrike.DirectedPowerTracker.class)!=null;i++){
                check(i<100,"native temporary boost expiry");CoopWandAreaSmoke.next(r);
            }
            if(hits(kind)){
                CoopWandAreaSmoke.allowFriendlyFire(r);
                int hp=p.HP;
                CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,proof.getInt("cell")-1,0,true);
                check(p.HP<hp,"explicit both-seat friendly authorization enables actual native damaging cone against teammate");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-strike-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                    Bundle root=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        for(Talent t:TRAIN)check(r.party.heroes()[seat].rawTalentPoints(t)==3,"native ranks restored");
                        verify(r,seat,kind,root.getBundle("elemental_verify"));
                        System.out.println("PASS fresh JVM native ElementalStrike diagnostic "+kind+" seat "+seat);
                    }
                }
                return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                prepare(r,seat,kind);int c=geometry(r,seat,kind,true);Bundle proof=cast(r,seat,kind,c);
                Bundle root=r.checkpoint();root.put("elemental_verify",proof);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
                verify(r,seat,kind,proof);
                System.out.println("PASS native ElementalStrike diagnostic closed crown, "+kind+" original cone/effect, ranks and actual checkpoint seat "+seat);
            }
        }
    }

    public static final class ElementalFlameSmoke {
        public static Class<? extends Blob> type(String kind){
            return "Blazing".equals(kind)?Fire.class:"Chilling".equals(kind)?Freezing.class:Electricity.class;
        }
        static Hero proven(String kind,int cell){
            Blob blob=Dungeon.level.blobs.get(type(kind));
            if(blob instanceof Fire)return ((Fire)blob).provenOwnerAt(cell);
            if(blob instanceof Freezing)return ((Freezing)blob).provenOwnerAt(cell);
            return blob instanceof Electricity?((Electricity)blob).provenOwnerAt(cell):null;
        }
        static ConeAOE cone(Hero h,int dst){
            Ballistica aim=new Ballistica(h.pos,dst,Ballistica.WONT_STOP);
            return new ConeAOE(aim,Math.min(aim.dist,7),95,Ballistica.STOP_SOLID|Ballistica.STOP_TARGET);
        }
        public static int[] fixture(CoopGeneratedRun r,int seat,String kind,boolean reject){
            ElementalStrikeSmoke.prepare(r,seat,kind);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int c=ElementalStrikeSmoke.geometry(r,seat,kind,false),w=r.floor.width();
            ConeAOE area=cone(h,c-1);
            check(area.cells.contains(c)&&area.cells.contains(c+1)&&area.cells.contains(p.pos),"actual seeded cone includes both rats and peer");
            int edge=-1,spread=-1;
            for(int cell:area.cells){
                if(cell/w<c/w-2||cell/w>c/w+2||cell%w<c%w-2||cell%w>c%w+3||r.floor.solid[cell])continue;
                for(int offset:PathFinder.NEIGHBOURS4){
                    int n=cell+offset;
                    if(!area.cells.contains(n)&&r.floor.insideMap(n)&&r.floor.map[n]==Terrain.EMPTY
                            &&Actor.findChar(n)==null&&r.floor.heaps.get(n)==null&&r.floor.traps.get(n)==null
                            &&r.floor.getTransition(n)==null&&r.floor.plants.get(n)==null){
                        edge=cell;spread=n;break;
                    }
                }
                if(spread>=0)break;
            }
            check(spread>=0,"actual native propagation edge");
            if("Blazing".equals(kind)){
                Level.set(edge,Terrain.GRASS);Level.set(spread,Terrain.GRASS);
            }else if("Shocking".equals(kind)){
                Level.set(edge,Terrain.WATER);Level.set(spread,Terrain.WATER);
            }else{
                Level.set(c,Terrain.WATER);r.floor.drop(new MysteryMeat(),c+1);
            }
            r.party.refreshVision();
            if(reject){
                Item unsafe="Blazing".equals(kind)?new Bomb():"Chilling".equals(kind)?new UnstableBrew():null;
                int cell="Blazing".equals(kind)?spread:c-1;
                if(unsafe!=null)r.floor.drop(unsafe,cell);
                else Level.set(c-1,Terrain.WELL);
                long old=h.actionSpendCount();
                CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);
                check(ElementalStrikeSmoke.armor(h).charge==100&&h.actionSpendCount()==old&&Blob.volumeAt(c,type(kind))==0,
                        "unsafe cone or extended conductive/combustible domain rejected atomically");
                if(unsafe!=null)r.floor.heaps.get(cell).destroy();
                else Level.set(c-1,Terrain.EMPTY);
                r.party.refreshVision();
            }
            return new int[]{c,edge,spread};
        }
        static Bundle cast(CoopGeneratedRun r,int seat,String kind,int[] cells){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int c=cells[0],edge=cells[1],spread=cells[2];
            ConeAOE area=cone(h,c-1);
            long old=p.actionSpendCount();
            float start=ElementalStrikeSmoke.deadline(h),peer=ElementalStrikeSmoke.deadline(p),delay=h.attackDelay();
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,true);
            check(ElementalStrikeSmoke.armor(h).charge==75f&&Math.abs(ElementalStrikeSmoke.deadline(h)-start-delay)<.001f
                    &&Math.abs(ElementalStrikeSmoke.deadline(p)-peer)<.001f&&p.actionSpendCount()==old,
                    "original armor and physical attack timing, one owner debit");
            for(int cell:area.cells)check(Blob.volumeAt(cell,type(kind))==15&&proven(kind,cell)==h,
                    "each actual native cone cell seeded exact round(8*1.9), proven owner "+cell);
            check(Blob.volumeAt(spread,type(kind))==0,"no premature propagation before native blob actor");
            Bundle b=new Bundle();b.put("owner",h.id());b.put("cell",c);b.put("edge",edge);b.put("spread",spread);
            b.put("rat",Actor.findChar(c).id());b.put("second",Actor.findChar(c+1).id());return b;
        }
        static boolean harmful(String kind,Char target){
            if("Blazing".equals(kind))return target.buff(Burning.class)!=null;
            if("Chilling".equals(kind))return target.buff(Chill.class)!=null||target.buff(Frost.class)!=null;
            return target.buff(Paralysis.class)!=null;
        }
        static boolean heapHas(int cell,Class<? extends Item> cls){
            Heap heap=Dungeon.level.heaps.get(cell);
            if(heap!=null)for(Item item:heap.items)if(item.getClass()==cls)return true;
            return false;
        }
        static void verify(CoopGeneratedRun r,int seat,String kind,Bundle proof){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int c=proof.getInt("cell"),spread=proof.getInt("spread");
            Char rat=Actor.findCharById(proof.getInt("rat")),second=Actor.findCharById(proof.getInt("second"));
            check(h.id()==proof.getInt("owner")&&rat!=null&&second!=null&&ElementalStrikeSmoke.armor(h).charge==75f
                    &&Blob.volumeAt(c,type(kind))==15&&proven(kind,c)==h&&rapier(h).enchantment.getClass()==ElementalStrikeSmoke.enchantment(kind).getClass(),
                    "checkpoint preserves exact original native blob cells/volume/caster and weapon");
            // A real physical potion arrives after the cast. On the next
            // native cold ticks it must not trigger a solo-only shatter.
            if("Chilling".equals(kind)){
                r.floor.drop(new UnstableBrew(),c-1);
                check(new UnstableBrew().collect(p.belongings.backpack),"controlled physical late entrant unsupported brew");
            }
            long before=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            for(int i=0;!harmful(kind,rat)||(!"Chilling".equals(kind)&&Blob.volumeAt(spread,type(kind))==0);i++){
                check(i<200,"native scheduled pulse and propagation");CoopWandAreaSmoke.next(r);
            }
            check(!harmful(kind,p)&&p.HP==100,"default teammate safety throughout actual native blob evolution");
            if(!"Chilling".equals(kind))check(proven(kind,spread)==h,"authentic fire/water spread preserves attributable caster");
            else check(heapHas(c+1,FrozenCarpaccio.class)&&heapHas(c-1,UnstableBrew.class),
                    "actual native frozen meat, late unreviewed physical brew preserved");
            CoopWandAreaSmoke.allowFriendlyFire(r);
            for(int i=0;!harmful(kind,p);i++){
                check(i<200&&Blob.volumeAt(c,type(kind))>0,"next real pulse with both-seat consent");CoopWandAreaSmoke.next(r);
            }
            check(harmful(kind,p),"existing owner FF policy actually enables native status");
            if("Chilling".equals(kind)){
                for(int i=0;rat.buff(Frost.class)==null;i++){
                    check(i<200,"native chill cap must become frost on ordinary enemy");CoopWandAreaSmoke.next(r);
                }
                check(p.buff(Chill.class)!=null&&p.buff(Frost.class)==null&&heapHas(c-1,UnstableBrew.class),
                        "late personal cold never enters unreviewed shatter, ordinary enemy fully frozen");
            }else{
                for(int i=0;r.party.combatStats().run(seat).dealt<=before;i++){
                    check(i<250,"actual deferred elemental damage was not attributed");CoopWandAreaSmoke.next(r);
                }
                check(r.party.combatStats().run(1-seat).dealt==other,"no cross-seat attribution");
            }
            System.out.println("PASS actual native "+kind+" actor propagation, ownership, safe FF and delayed state seat "+seat);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-flame-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                    Bundle root=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        verify(r,seat,kind,root.getBundle("flame_verify"));
                    }
                }
                return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                int[] cells=fixture(r,seat,kind,true);Bundle proof=cast(r,seat,kind,cells);
                Bundle root=r.checkpoint();root.put("flame_verify",proof);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
                verify(r,seat,kind,proof);
            }
        }
    }

    public static final class ElementalIceSmoke {
        public static Potion bottle(String kind){
            return "frost".equals(kind)?new PotionOfFrost():"flame".equals(kind)?new PotionOfLiquidFlame():new PotionOfHealing();
        }
        static Class<? extends Potion> bottleType(String kind){
            return "frost".equals(kind)?PotionOfFrost.class:"flame".equals(kind)?PotionOfLiquidFlame.class:PotionOfHealing.class;
        }
        static int qty(Hero h,String kind){
            int sum=0;
            for(Item item:h.belongings.backpack.items)if(item.getClass()==bottleType(kind))sum+=item.quantity();
            return sum;
        }
        public static int[] fixture(CoopGeneratedRun r,int seat,String kind){
            int[] cells=ElementalFlameSmoke.fixture(r,seat,"Chilling",false);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Potion a=bottle(kind),b=bottle(kind);a.quantity(2);b.quantity(2);
            check(a.collect(h.belongings.backpack)&&b.collect(p.belongings.backpack)
                    &&h.belongings.backpack.items.contains(a)&&p.belongings.backpack.items.contains(b),"two independent actual top-level bottle stacks");
            check(qty(h,kind)==2&&qty(p,kind)==2,"controlled native quantities");
            if("frost".equals(kind)){
                // A remote native cone edge whose bottle footprint does
                // not already cover the caster's original square.
                ConeAOE area=ElementalFlameSmoke.cone(h,cells[0]-1);
                int center=cells[0],w=r.floor.width();cells[1]=-1;cells[2]=-1;
                for(int e:area.cells){
                    if(r.floor.distance(h.pos,e)<=1||r.floor.solid[e]||e/w<center/w-2||e/w>center/w+2||e%w<center%w-2||e%w>center%w+2)continue;
                    for(int offset:PathFinder.NEIGHBOURS4){
                        int n=e+offset;
                        if(!area.cells.contains(n)&&r.floor.insideMap(n)&&r.floor.map[n]==Terrain.EMPTY
                                &&Actor.findChar(n)==null&&r.floor.heaps.get(n)==null&&r.floor.getTransition(n)==null&&r.floor.traps.get(n)==null&&r.floor.plants.get(n)==null){
                            cells[1]=e;cells[2]=n;break;
                        }
                    }
                    if(cells[1]>=0)break;
                }
                check(cells[1]>=0,"separate native ground potion footprint");
                Potion ground=bottle(kind);ground.quantity(3);r.floor.drop(ground,cells[1]);
                check(ElementalFlameSmoke.heapHas(cells[1],PotionOfFrost.class),"one real floor stack quantity three");
            }
            // The ally has no Cold damage consent yet, so their bottle
            // cannot be selected by the other player's cold.
            check(!r.party.friendlyFire(),"default FF off");
            return cells;
        }
        static void verify(CoopGeneratedRun r,int seat,String kind,Bundle proof){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int cell=proof.getInt("cell"),edge=proof.getInt("edge"),spread=proof.getInt("spread");
            check(qty(h,kind)==2&&qty(p,kind)==2&&Blob.volumeAt(cell,Freezing.class)==15
                    &&ElementalFlameSmoke.proven("Chilling",cell)==h,"before pulse exact saved custody and caster");
            if("frost".equals(kind)){
                check(ElementalFlameSmoke.heapHas(edge,PotionOfFrost.class),"actual saved ground stack");
                for(int i=0;ElementalFlameSmoke.heapHas(edge,PotionOfFrost.class);i++){
                    check(i<150,"actual timed ground shatter");CoopWandAreaSmoke.next(r);
                }
                check(Blob.volumeAt(spread,Freezing.class)>0&&ElementalFlameSmoke.proven("Chilling",spread)==h,
                        "floor potion actual native 3x3 cold and original caster, complete stack removed");
            }else{
                Char enemy=Actor.findCharById(proof.getInt("rat"));
                for(int i=0;enemy.buff(Chill.class)==null&&enemy.buff(Frost.class)==null;i++){
                    check(i<150,"ordinary native cold pulse");CoopWandAreaSmoke.next(r);
                }
            }
            check(qty(p,kind)==2&&p.buff(Chill.class)==null&&p.buff(Frost.class)==null&&p.HP==100,
                    "protected teammate's actual potion and status are unchanged");
            if("frost".equals(kind)){
                // One real player-directed adjacent step into own cloud:
                // a player is not protected from their own cold.
                CoopEquipmentSmoke.act(r,h,Kind.CELL,cell-1,0,true);
                check(h.pos==cell-1,"actual owner moved into their own native cloud");
                for(int i=0;h.buff(Frost.class)==null;i++){
                    check(i<300,"actual self chill becomes frost");CoopWandAreaSmoke.next(r);
                }
                check(qty(h,kind)==1&&qty(p,kind)==2&&h.paralysed>0,"one owner's bottle breaks on native frost attach; protected teammate remains intact");
            }
            CoopWandAreaSmoke.allowFriendlyFire(r);
            for(int i=0;p.buff(Frost.class)==null;i++){
                check(i<300,"actual consented victim Chill cap to Frost");CoopWandAreaSmoke.next(r);
            }
            check(qty(p,kind)==1&&qty(h,kind)==("frost".equals(kind)?1:2)&&p.paralysed>0,
                    "one actual victim inventory bottle consumed; no extra attacker bottle or debt transfer");
            if("flame".equals(kind)){
                check(Blob.volumeAt(p.pos,Fire.class)>0&&ElementalFlameSmoke.proven("Blazing",p.pos)==h,
                        "actual liquid flame shatter reuses original 3x3 seed, harm source is caster not victim");
            }
            for(int i=0;i<5;i++)CoopWandAreaSmoke.next(r);
            check(qty(p,kind)==1,"native Frost extension never repeats item detachment");
            System.out.println("PASS native cold "+kind+" actual inventory and heap shatter, source, consent, one removal seat "+seat);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-ice-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                    Bundle root=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        verify(r,seat,kind,root.getBundle("ice_verify"));
                    }
                }
                return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                int[] cells=fixture(r,seat,kind);Bundle proof=ElementalFlameSmoke.cast(r,seat,"Chilling",cells);
                Bundle root=r.checkpoint();root.put("ice_verify",proof);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
                verify(r,seat,kind,proof);
            }
        }
    }

    public static final class ElementalIceFloorSmoke {
        static void stairs(CoopGeneratedRun run,boolean down){
            com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition t=CoopTransitionSmoke.stair(run.floor,
                    down?com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT:
                            com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_ENTRANCE);
            CoopTransitionSmoke.place(run,t);
            // A native crown cast has a real recovery boundary. The room
            // must settle it first; a voted stair cannot skip action debt.
            for(int i=0;run.driver.recovery(0)!=null||run.driver.recovery(1)!=null;i++){
                check(i<100,"settle personal action recovery before stair");
                CoopWandAreaSmoke.next(run);
            }
            CoopTransitionSmoke.untilHero(run);CoopTransitionSmoke.vote(run,t);
            check(run.party.votedTransition()==t,"real jointly voted stair");
        }
        static Bundle depart(CoopGeneratedRun run,int seat){
            int[] cells=ElementalIceSmoke.fixture(run,seat,"frost");
            // Only test fixture removes ordinary test rats before the cast
            // so the original exploration-only stair vote can be lawful.
            CoopTransitionSmoke.clearThreats(run);
            Hero h=run.party.heroes()[seat];
            ElementalStrikeSmoke.armor(h).charge=100;
            CoopEquipmentSmoke.act(run,h,Kind.TARGET_ARMOR_ABILITY,cells[0]-1,0,true);
            stairs(run,true);
            Freezing ice=(Freezing)run.floor.blobs.get(Freezing.class);
            check(ice!=null&&Blob.volumeAt(cells[0],Freezing.class)>0&&ice.provenOwnerAt(cells[0])==h,"actual live cold before stair");
            Bundle proof=new Bundle();proof.put("cell",cells[0]);proof.put("edge",cells[1]);proof.put("spread",cells[2]);
            proof.put("actor",ice.id());proof.put("source",h.id());proof.put("grid",ice.cur.clone());proof.put("volume",ice.volume);
            proof.put("ground",ElementalFlameSmoke.heapHas(cells[1],PotionOfFrost.class));
            CoopFloorDriver.Result result=run.driver.advanceOne();
            check(result==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==2&&Actor.findById(ice.id())==null,
                    "real new floor detached native cold actor, result="+result+" depth="+Dungeon.depth+" registered="+Actor.findById(ice.id()));
            return proof;
        }
        static void revisit(CoopGeneratedRun run,int seat,Bundle proof){
            Hero h=run.party.heroes()[seat],p=run.party.heroes()[1-seat];
            check(Dungeon.depth==2&&h.id()==proof.getInt("source")&&Actor.findById(proof.getInt("actor"))==null,
                    "old level native cold not registered during D2");
            CoopTransitionSmoke.clearThreats(run);stairs(run,false);
            check(run.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==1,"real ascent to retained level");
            Freezing ice=(Freezing)run.floor.blobs.get(Freezing.class);
            int cell=proof.getInt("cell"),edge=proof.getInt("edge"),spread=proof.getInt("spread");
            check(ice!=null&&ice.id()==proof.getInt("actor")&&Actor.findById(ice.id())==ice
                    &&ice.provenOwnerAt(cell)==h&&ice.volume==proof.getInt("volume")
                    &&java.util.Arrays.equals(ice.cur,proof.getIntArray("grid")),
                    "retained frozen grid, actual actor identity and owning hero recovered exactly");
            boolean hadGround=proof.getBoolean("ground");
            check(hadGround==ElementalFlameSmoke.heapHas(edge,PotionOfFrost.class),"retained physical ground custody");
            CoopFirstShopSmoke.moveFixture(run,h,cell-2);CoopFirstShopSmoke.moveFixture(run,p,cell+run.floor.width());
            run.party.refreshVision();
            if(hadGround){
                for(int i=0;ElementalFlameSmoke.heapHas(edge,PotionOfFrost.class);i++){
                    check(i<200,"resumed native pending shatter");CoopWandAreaSmoke.next(run);
                }
                check(Blob.volumeAt(spread,Freezing.class)>0&&ice.provenOwnerAt(spread)==h,"retained physical bottle shatters using restored source, not current seat by accident");
            }else{
                for(int i=0;Blob.volumeAt(cell,Freezing.class)==proof.getIntArray("grid")[cell];i++){
                    check(i<200,"resumed native cold actor");CoopWandAreaSmoke.next(run);
                }
                check(ice.provenOwnerAt(cell)==h,"resumed original source");
            }
            check(ElementalIceSmoke.qty(h,"frost")==2&&ElementalIceSmoke.qty(p,"frost")==2&&p.buff(Chill.class)==null,
                    "revisited cold preserves private inventory and default teammate immunity");
            System.out.println("PASS native cold D1-D2-D1 retained floor actor/source/grid and real shatter seat "+seat);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1],path=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-ice-floor-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                    Bundle root=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        revisit(r,seat,root.getBundle("ice_floor_verify"));
                    }
                }
                return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                Bundle proof=depart(r,seat);
                Bundle root=r.checkpoint();root.put("ice_floor_verify",proof);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
                revisit(r,seat,proof);
            }
        }
    }

    public static final class ElementalDotSmoke {
        static Buff effect(Char ch,String kind){
            return "Venomous".equals(kind)?ch.buff(Poison.class):"Vorpal".equals(kind)?ch.buff(Bleeding.class):ch.buff(Corrosion.class);
        }
        static Char source(Char ch,String kind){
            Buff b=effect(ch,kind);
            return b instanceof Char.DeathAttribution?((Char.DeathAttribution)b).responsibleChar(ch):null;
        }
        static void exact(Char ch,Hero owner,String kind){
            Buff b=effect(ch,kind);check(b!=null&&source(ch,kind)==owner,"actual original status proven caster");
            Bundle state=new Bundle();b.storeInBundle(state);
            if("Venomous".equals(kind))check(Math.abs(state.getFloat("left")-19f)<.001f&&b.cooldown()>=2.99f,
                    "native 10*1.9 poison duration and first tick delay");
            else if("Vorpal".equals(kind))check(Math.abs(state.getFloat("level")-19f)<.001f,"native 10*1.9 Bleeding strength");
            else check(Math.abs(state.getFloat("left")-11.4f)<.001f&&Math.abs(state.getFloat("damage")-3f)<.001f,
                    "native 6*1.9 corrosion duration and floor(2*1.9) first damage");
        }
        public static int fixture(CoopGeneratedRun r,int seat,String kind,boolean primary){
            ElementalStrikeSmoke.prepare(r,seat,kind);
            Hero h=r.party.heroes()[seat];
            int c=ElementalStrikeSmoke.geometry(r,seat,kind,false);
            if(primary){
                // Four native enemies in the real cone provide the original
                // Directed Power multiplier > 4, making all three ordinary
                // weapon proc chances >=1 without bypassing native RNG.
                rapier(h).level(3);
                Rat main=ElementalStrikeSmoke.rat(c-1);Rat fourth=null;
                for(int e:ElementalFlameSmoke.cone(h,c-1).cells)
                    if(r.floor.insideMap(e)&&r.floor.passable[e]&&!r.floor.pit[e]&&Actor.findChar(e)==null
                            &&r.floor.traps.get(e)==null&&r.floor.getTransition(e)==null){
                        fourth=ElementalStrikeSmoke.rat(e);break;
                    }
                check(fourth!=null,"actual four enemy cone");
                float due=Math.max(0,h.cooldown());
                Actor.rebaseCoopActor(main,due+32f);Actor.rebaseCoopActor(fourth,due+33f);
                r.party.refreshVision();
            }
            return c;
        }
        static Bundle cast(CoopGeneratedRun r,int seat,String kind,int c,boolean primary){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char a=Actor.findChar(c),b=Actor.findChar(c+1),target=Actor.findChar(c-1);
            float now=ElementalStrikeSmoke.deadline(h),peer=ElementalStrikeSmoke.deadline(p),delay=h.attackDelay();
            long spends=p.actionSpendCount();
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,true);
            check(ElementalStrikeSmoke.armor(h).charge==75f&&Math.abs(ElementalStrikeSmoke.deadline(h)-now-delay)<.001f
                    &&Math.abs(ElementalStrikeSmoke.deadline(p)-peer)<.001f&&p.actionSpendCount()==spends,
                    "actual personal armor charge/attack delay");
            exact(a,h,kind);exact(b,h,kind);
            check(effect(p,kind)==null&&p.HP==100,"default peer not affected by native cone");
            if(primary){
                check(target!=null&&effect(target,kind)!=null&&source(target,kind)==h,
                        "original actual primary weapon enchantment exercised with Directed Power");
                if(!"Vorpal".equals(kind))check(target.HP<500,"native direct weapon physical damage");
                else check(((Bleeding)effect(target,kind)).level()>0,"native Vorpal main attack converted physical hit into real bleed");
            }else check(a.HP==500&&b.HP==500,"empty aim correct original status-only cone");
            Bundle proof=new Bundle();proof.put("owner",h.id());proof.put("a",a.id());proof.put("b",b.id());proof.put("cell",c);return proof;
        }
        static void verify(CoopGeneratedRun r,int seat,String kind,Bundle proof){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Char a=Actor.findCharById(proof.getInt("a")),b=Actor.findCharById(proof.getInt("b"));
            check(h.id()==proof.getInt("owner")&&a!=null&&b!=null&&ElementalStrikeSmoke.armor(h).charge==75f&&effect(p,kind)==null,
                    "exact native checkpoint owner and armor");
            exact(a,h,kind);exact(b,h,kind);
            CoopWandAreaSmoke.allowFriendlyFire(r);
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,proof.getInt("cell")-1,0,true);
            check(effect(p,kind)!=null&&source(p,kind)==h&&p.HP==100,"bilateral consent attaches actual status to native peer");
            CoopWandAreaSmoke.disableFriendlyFire(r,p);
            long before=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            for(int i=0;r.party.combatStats().run(seat).dealt<=before;i++){
                check(i<300,"actual delayed status damage tick");CoopWandAreaSmoke.next(r);
            }
            for(int i=0;i<5;i++)CoopWandAreaSmoke.next(r);
            check(p.HP==100&&r.party.combatStats().run(1-seat).dealt==other,"revocation protects later friendly ticks, enemy damage belongs to caster");
            System.out.println("PASS native ElementalStrike "+kind+" status magnitude, owner, checkpoint and dynamic consent seat "+seat);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-dot-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                    Bundle root=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        verify(r,seat,kind,root.getBundle("dot_verify"));
                    }
                }
                return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                boolean primary="primary".equals(mode);
                int cell=fixture(r,seat,kind,primary);Bundle proof=cast(r,seat,kind,cell,primary);
                if(primary){System.out.println("PASS actual primary weapon "+kind+" plus native secondary statuses seat "+seat);return;}
                Bundle root=r.checkpoint();root.put("dot_verify",proof);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
                verify(r,seat,kind,proof);
            }
        }
    }

    /** Crown gate remains closed. These tests attach native armor/talents as
     * the established diagnostic, then exercise ordinary authority actions. */
    public static final class ElementalPhysicalSmoke {
        public static boolean kinetic(String kind){return kind.startsWith("Kinetic");}
        public static boolean primary(String kind){return kind.endsWith("Primary");}
        public static boolean exhausted(String kind){return "CrystalExhausted".equals(kind);}
        public static int bonus(Hero h){
            Kinetic.ConservedDamage b=h.buff(Kinetic.ConservedDamage.class);return b==null?0:b.damageBonus();
        }
        static void close(float a,float b,String message){check(Math.abs(a-b)<.002f,message+": "+a+" expected "+b);}
        static void crystalDetails(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            MeleeWeapon blade=rapier(h);
            if(!(blade.enchantment instanceof Crystal))return;
            String text=com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(Crystal.class,Crystal.conditionKey(blade));
            String own=CoopEquipment.stoneEnchantDetails(r.party,h,blade);
            check(!text.isEmpty()&&own.contains(text)&&CoopEquipment.stoneEnchantDetails(r.party,p,blade).isEmpty(),
                    "native condition word belongs exclusively to current identified physical owner");
            int handle=handle(r,h,blade);boolean found=false,unknown=false;
            for(CoopWorldJournal.InventoryItem row:r.driver.journal().snapshot(seat).inventory){
                if(row.handle==handle){found=true;check(own.equals(row.stoneEnchantDetails),"exact native condition in private owner frame");}
                if(row.image==blade.image()&&row.handle!=handle&&row.knownType==null){
                    unknown=true;check(row.stoneEnchantDetails.isEmpty(),"no condition or enchant identification via unknown weapon detail");
                }
            }
            check(found&&unknown,"actual owner-known and unknown crystal weapons");
            for(CoopWorldJournal.InventoryItem row:r.driver.journal().snapshot(1-seat).inventory)
                check(!row.stoneEnchantDetails.contains(text),"peer inventory never receives other owner's crystal condition");
        }
        static void ordinaryOverkill(CoopGeneratedRun r,Hero h,int cell){
            Char victim=Actor.findChar(cell);
            check(victim instanceof Rat&&victim.HP==1&&r.floor.adjacent(h.pos,cell),"real adjacent native attack fixture");
            ready(r,h);
            // A native restored Rat has its ordinary evasion; the fixture's
            // transient zero defense is not serialized. Choose a reproducible
            // native RNG state at the input boundary, not a forced hit, so the
            // intended overkill path is tested across independent JVMs.
            com.watabou.utils.Random.restoreCoopBase(25214905967L);
            CoopEquipmentSmoke.act(r,h,Kind.ATTACK,victim.id(),0,true);
            check(!victim.isAlive()&&bonus(h)>0&&bonus(r.party.heroes()[1-r.party.slotOf(h)])==0,
                    "actual native overkill grants the attacking hero only a conserved bonus: victimHP="
                            +victim.HP+", owner="+bonus(h)+", peer="+bonus(r.party.heroes()[1-r.party.slotOf(h)]));
            ready(r,h);
        }
        public static int fixture(CoopGeneratedRun r,int seat,String kind){
            ElementalStrikeSmoke.prepare(r,seat,kinetic(kind)?"Kinetic":"Crystal");
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            MeleeWeapon w=rapier(h);w.level(5);
            RingOfFuror speed=new RingOfFuror();speed.level(3);speed.identify();
            check(speed.collect(h.belongings.backpack),"actual native Furor ring");
            CoopEquipmentSmoke.equip(r,h,speed,CoopEquipment.MISC);
            int c=ElementalStrikeSmoke.geometry(r,seat,kind,false);
            if(primary(kind))ElementalStrikeSmoke.rat(c-1);
            if(kinetic(kind)){
                Rat seed=ElementalStrikeSmoke.rat(c-3);seed.HP=1;
                // Seed #2 supplies the later consented cast with a fresh
                // actual overkill, not a manufactured buff or damage amount.
                Rat seed2=ElementalStrikeSmoke.rat(c-2-r.floor.width());seed2.HP=1;
                r.party.refreshVision();
                ordinaryOverkill(r,h,c-3);
            }else{
                w.applyCrystalWear(exhausted(kind)?w.crystalDurability():w.crystalDurability()-30f);
                check(w.isCrystalExhausted()==exhausted(kind),"actual native crystal wear state");
                Rapier unknown=new Rapier();unknown.enchant(new Crystal());unknown.applyCrystalWear(unknown.crystalDurability());
                check(!unknown.isIdentified()&&unknown.collect(h.belongings.backpack)&&r.party.ownerOf(unknown)==h,
                        "actual unidentified physical crystal remains private");
            }
            ready(r,h);
            float due=Math.max(0,h.cooldown());
            Actor.rebaseCoopActor(p,due+.125f);
            for(Char ch:Actor.chars())if(ch instanceof Rat)
                Actor.rebaseCoopActor(ch,due+30f+ch.pos%3);
            Buff.affect(h,Invisibility.class,20f);Buff.affect(p,Invisibility.class,20f);
            r.party.refreshVision();
            check(h.attackDelay()>0f&&h.attackDelay()<1f&&p.attackDelay()>=1f,
                    "actual owner Furor provides fractional ordinary attack delay");
            crystalDetails(r,seat);
            return c;
        }
        static Bundle proof(CoopGeneratedRun r,int seat,String kind,int cell){
            Hero h=r.party.heroes()[seat];MeleeWeapon w=rapier(h);
            Bundle b=new Bundle();b.put("owner",h.id());b.put("cell",cell);
            b.put("bonus",bonus(h));b.put("durability",w.crystalDurability());b.put("exhausted",w.isCrystalExhausted());
            return b;
        }
        static void verifyProof(CoopGeneratedRun r,int seat,Bundle b){
            Hero h=r.party.heroes()[seat];
            check(b.getInt("owner")==h.id()&&bonus(h)==b.getInt("bonus")&&rapier(h).isCrystalExhausted()==b.getBoolean("exhausted")
                    &&r.party.ownerOf(rapier(h))==h,"exact personal saved native weapon/buff state");
            close(rapier(h).crystalDurability(),b.getFloat("durability"),"exact physical crystal durability");
            crystalDetails(r,seat);
        }
        static void cast(CoopGeneratedRun r,int seat,String kind,int c,boolean friendly){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];MeleeWeapon w=rapier(h);
            ready(r,h);
            Char a=Actor.findChar(c),b=Actor.findChar(c+1),main=Actor.findChar(c-1);
            check(a!=null&&b!=null,"native distinct two secondary enemies");
            int first=a.HP,second=b.HP,peerHP=p.HP,mainHP=main==null?0:main.HP;
            float now=ElementalStrikeSmoke.deadline(h),peer=ElementalStrikeSmoke.deadline(p),
                    delay=h.attackDelay(),charge=ElementalStrikeSmoke.armor(h).charge,wear=w.crystalDurability();
            int stored=bonus(h);boolean depleted=w.isCrystalExhausted();
            long otherSpent=p.actionSpendCount(),otherDealt=r.party.combatStats().run(1-seat).dealt;
            long personalDealt=r.party.combatStats().run(seat).dealt;
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,true);
            close(ElementalStrikeSmoke.armor(h).charge,charge-25f,"actual native armor debit");
            close(ElementalStrikeSmoke.deadline(h),now+delay,"actual fractional original attack delay");
            close(ElementalStrikeSmoke.deadline(p),peer,"other seat time unchanged");
            check(p.actionSpendCount()==otherSpent&&bonus(p)==0&&r.party.combatStats().run(1-seat).dealt==otherDealt,
                    "no duplicate other-seat time, damage, or conserved state");
            if(kinetic(kind)){
                int expected=Math.round(stored*.4f*1.9f);
                check(stored>0&&first-a.HP==expected&&second-b.HP==expected&&bonus(h)==0,
                        "actual native saved overkill fraction, then exact consumption");
                if(friendly)check(peerHP-p.HP==expected,"actual consented native overkill spill");
                else check(p.HP==peerHP,"default peer protected");
            }else{
                final float repair=4f*1.9f*(friendly?3:2);
                if(depleted){
                    // Ordinary 0 -> 7.6 -> 15.2: both original secondary
                    // damage gates precede that target's repair, not vice versa.
                    check(first==a.HP&&second==b.HP&&p.HP==peerHP&&!w.isCrystalExhausted(),
                            "native exhausted cast repairs but first two secondary hits do not damage");
                    close(w.crystalDurability(),wear+repair,"native depleted physical repair");
                }else{
                    check(first-a.HP>=19&&first-a.HP<=38&&second-b.HP>=19&&second-b.HP<=38,
                            "actual original per-secondary native magic damage");
                    if(friendly)check(peerHP-p.HP>=19&&peerHP-p.HP<=38,"actual consented native crystal hit");
                    else check(p.HP==peerHP,"default peer protected");
                    if(main==null)close(w.crystalDurability(),wear+repair,"exact actual per-target physical repair");
                    else{
                        float used=wear+repair-w.crystalDurability();
                        float low=Crystal.wearAmount(w.normalCrystalLevel(),w.delayFactor(h),.5f),
                                high=Crystal.wearAmount(w.normalCrystalLevel(),w.delayFactor(h),1.5f);
                        check(used>=low-.002f&&used<=high+.002f,"one actual native primary wear plus exactly two secondary repairs: "+used);
                    }
                }
            }
            if(main!=null)check(main.HP<mainHP,"real main weapon native physical attack, not cone replacement");
            if(!depleted)check(r.party.combatStats().run(seat).dealt>personalDealt,"actual cone damage attributed to owner");
            crystalDetails(r,seat);
        }
        static void round(CoopGeneratedRun r,int seat,String kind,int cell){
            cast(r,seat,kind,cell,false);
            if(primary(kind))return;
            Hero h=r.party.heroes()[seat];
            if(kinetic(kind))ordinaryOverkill(r,h,cell-2-r.floor.width());
            CoopWandAreaSmoke.allowFriendlyFire(r);
            cast(r,seat,kind,cell,true);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-physical-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                    Bundle root=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        verifyProof(r,seat,root.getBundle("physical_before"));
                        round(r,seat,kind,root.getBundle("physical_before").getInt("cell"));
                        Bundle after=proof(r,seat,kind,root.getBundle("physical_before").getInt("cell"));
                        Bundle settled=r.checkpoint();settled.put("physical_after",after);
                        try(CoopRoomStore afterStore=new CoopRoomStore(Paths.get(path+"-after"))){afterStore.write(settled);}
                    }
                }
            }else if("after".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+"-after"));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    Bundle b=store.read().getBundle("physical_after");verifyProof(r,seat,b);
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,
                        seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,kind);Bundle root=r.checkpoint();
                    root.put("physical_before",proof(r,seat,kind,c));
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
                    round(r,seat,kind,c);
                }
            }
            System.out.println("PASS actual ElementalStrike "+kind+" physical custody, native overkill/repair, fractional action and "+mode+" seat "+seat);
        }
    }


    /** Native grass/Roots and its original anti-farming budget. The formal
     * crown choice is deliberately still closed in the production catalog. */
    public static final class ElementalBloomSmoke {
        public static float count(Hero h){
            ElementalStrike.ElementalStrikeFurrowCounter c=h.buff(ElementalStrike.ElementalStrikeFurrowCounter.class);
            return c==null?0:c.count();
        }
        static void close(float a,float b,String what){check(Math.abs(a-b)<.002f,what+": "+a+" expected "+b);}
        static boolean cap(String kind){return "cap".equals(kind);}
        static boolean primary(String kind){return "primary".equals(kind)||"locked".equals(kind);}
        static boolean locked(String kind){return "locked".equals(kind);}
        static java.util.ArrayList<Integer> grassCells(CoopGeneratedRun r,Hero h,int target){
            java.util.ArrayList<Integer> cells=new java.util.ArrayList<>();
            for(int cell:ElementalFlameSmoke.cone(h,target).cells){
                int t=r.floor.map[cell];
                if(t==Terrain.EMPTY||t==Terrain.EMPTY_DECO||t==Terrain.EMBERS||t==Terrain.GRASS
                        ||t==Terrain.HIGH_GRASS||t==Terrain.FURROWED_GRASS)cells.add(cell);
            }
            return cells;
        }
        static int terrainCount(CoopGeneratedRun r,java.util.List<Integer> cells,int terrain){
            int result=0;for(int c:cells)if(r.floor.map[c]==terrain)result++;return result;
        }
        static void resetGrass(CoopGeneratedRun r,java.util.List<Integer> cells){
            // Repeat the same originally safe fixture geometry to isolate the
            // persistent anti-farming counter, not present as production action.
            for(int cell:cells)Level.set(cell,Terrain.EMPTY);
            r.party.refreshVision();
        }
        static void cast(CoopGeneratedRun r,int seat,int target){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            ready(r,h);
            float charge=ElementalStrikeSmoke.armor(h).charge,own=ElementalStrikeSmoke.deadline(h),
                    peer=ElementalStrikeSmoke.deadline(p),delay=h.attackDelay();
            long peerSpends=p.actionSpendCount();
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,target,0,true);
            close(ElementalStrikeSmoke.armor(h).charge,charge-25,"exact native armor debit");
            close(ElementalStrikeSmoke.deadline(h),own+delay,"exact original native action time");
            close(ElementalStrikeSmoke.deadline(p),peer,"other seat clock unchanged");
            check(p.actionSpendCount()==peerSpends&&count(p)==0,"no other-seat action or anti-farming counter");
        }
        static void cappedBudget(CoopGeneratedRun r,int seat,int target){
            Hero h=r.party.heroes()[seat];
            CoopTransitionSmoke.clearThreats(r);
            // Actual wait establishes a fresh empty personal vision decision.
            CoopEquipmentSmoke.act(r,h,Kind.WAIT,-1,0,true);ready(r,h);r.party.refreshVision();
            check(h.visibleEnemies()==0,"owner actually sees no enemies");
            java.util.ArrayList<Integer> cells=grassCells(r,h,target);
            check(cells.size()>0,"native grass cone geometry");
            for(int n=0;n<10;n++){
                // Controlled reset of test armor charge and harmless terrain
                // avoids hundreds of unrelated starvation/healing ticks.
                ElementalStrikeSmoke.armor(h).charge=100f;
                cast(r,seat,target);close(count(h),(n+1)*4f,"original no-target counter increments four");
                check(terrainCount(r,cells,Terrain.HIGH_GRASS)==Math.min(15,cells.size())
                        &&terrainCount(r,cells,Terrain.FURROWED_GRASS)==0,"original shuffled 15 high-grass placement cap");
                resetGrass(r,cells);
                ready(r,h);
            }
            close(count(h),40,"real repeated crown actions reach native cap");
            ElementalStrikeSmoke.armor(h).charge=100f;
        }
        public static int fixture(CoopGeneratedRun r,int seat,String kind){
            ElementalStrikeSmoke.prepare(r,seat,"Blooming");
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];rapier(h).level(5);
            int c=ElementalStrikeSmoke.geometry(r,seat,kind,false);
            if(primary(kind))ElementalStrikeSmoke.rat(c-1);
            if(cap(kind))cappedBudget(r,seat,c-1);
            ready(r,h);
            float due=Math.max(0,h.cooldown());
            Actor.rebaseCoopActor(p,due+.125f);
            for(Char ch:Actor.chars())if(ch instanceof Rat)Actor.rebaseCoopActor(ch,due+30f+ch.pos%3);
            Buff.affect(h,Invisibility.class,20f);Buff.affect(p,Invisibility.class,20f);
            r.party.refreshVision();
            if(locked(kind)){
                // The actual personal regeneration allowance (even while
                // the other seat's native allowance remains enabled).
                r.floor.seal();
                h.buff(LockedFloor.class).removeTime(100f);
                check(h.buff(LockedFloor.class)!=null&&p.buff(LockedFloor.class)!=null
                        &&!Regeneration.regenOn(h)&&Regeneration.regenOn(p),"distinct actual native regeneration allowance on sealed floor");
            }
            return c;
        }
        static void root(Char ch){
            Roots roots=ch.buff(Roots.class);
            check(roots!=null&&ch.rooted&&Math.abs(roots.cooldown()-11f)<.002f,
                    "original 6*1.9 rounded native Roots duration: "+(roots==null?"none":roots.cooldown()));
        }
        static void afterCast(CoopGeneratedRun r,int seat,String kind,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            java.util.ArrayList<Integer> cells=grassCells(r,h,c-1);
            check(!cells.isEmpty(),"original actual cone");
            if(cap(kind)){
                cast(r,seat,c-1);close(count(h),40,"cap not incremented");
                check(terrainCount(r,cells,Terrain.FURROWED_GRASS)==Math.min(15,cells.size())
                        &&terrainCount(r,cells,Terrain.HIGH_GRASS)==0&&p.buff(Roots.class)==null,"native cap only furrowed terrain");
                // Award actual shared XP through an ordinary native kill.
                // The controlled victim qualifies for both levels and uses
                // one quarter of the owner's native level requirement.
                Rat reward=ElementalStrikeSmoke.rat(c-3);
                reward.HP=1;reward.maxLvl=Hero.MAX_LEVEL;reward.EXP=Math.max(1,h.maxExp()/4);
                float expected=40f-20f*reward.EXP/(float)h.maxExp();
                r.party.refreshVision();ready(r,h);
                CoopEquipmentSmoke.act(r,h,Kind.ATTACK,reward.id(),0,true);
                check(!reward.isAlive(),"actual ordinary native reward kill");
                close(count(h),expected,"native XP lowers only the existing owner's counter");
                check(count(p)==0,"shared kill XP does not create a teammate farming counter");
                resetGrass(r,cells);ready(r,h);
                ElementalStrikeSmoke.armor(h).charge=100f;
                cast(r,seat,c-1);check(count(h)<40&&terrainCount(r,cells,Terrain.HIGH_GRASS)>0,
                        "original high-grass allocation recovers after earned XP");
                return;
            }
            Char a=Actor.findChar(c),b=Actor.findChar(c+1),main=Actor.findChar(c-1);
            check(a!=null&&b!=null,"actual enemy cone");
            if(!primary(kind)){
                // Native Fire is allowed on the floor but a new connected
                // grass domain must be rejected before expanding it.
                Fire fire=Fire.seedFromCast(c,3,h);com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(fire);
                long spends=h.actionSpendCount();float charge=ElementalStrikeSmoke.armor(h).charge;
                CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);
                check(h.actionSpendCount()==spends&&ElementalStrikeSmoke.armor(h).charge==charge&&count(h)==0
                        &&a.buff(Roots.class)==null,"unsafe connected fire preflight is atomic");
                fire.clear(c);
            }
            cast(r,seat,c-1);
            close(count(h),1,"actual hostile target increments once");
            root(a);root(b);
            check(p.buff(Roots.class)==null&&!p.rooted&&p.HP==100,"ordinary FF-off peer has no harmful roots");
            if(main!=null){
                check(main.HP<500,"actual main weapon physical hit");root(main);
                check(r.floor.map[c-1]==(locked(kind)?Terrain.FURROWED_GRASS:Terrain.HIGH_GRASS),
                        "native primary Blooming proc uses actual owner's regeneration state");
            }else{
                check(a.HP==500&&b.HP==500&&terrainCount(r,cells,Terrain.HIGH_GRASS)==Math.min(15,cells.size()),
                        "native root-only secondary and exact shuffled grass cap");
                resetGrass(r,cells);ready(r,h);
                CoopWandAreaSmoke.allowFriendlyFire(r);
                cast(r,seat,c-1);root(p);
                check(p.HP==100,"explicit bilateral consent attaches real roots not invented damage");
            }
        }
        static Bundle proof(CoopGeneratedRun r,int seat,int c,String kind){
            Hero h=r.party.heroes()[seat];Bundle b=new Bundle();b.put("owner",h.id());b.put("cell",c);
            b.put("count",count(h));b.put("terrain",r.floor.map.clone());b.put("locked",!Regeneration.regenOn(h));return b;
        }
        static void verify(CoopGeneratedRun r,int seat,Bundle b){
            Hero h=r.party.heroes()[seat];
            check(h.id()==b.getInt("owner")&&rapier(h).enchantment instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blooming
                    &&java.util.Arrays.equals(r.floor.map,b.getIntArray("terrain"))&&!Regeneration.regenOn(h)==b.getBoolean("locked"),
                    "actual floor terrain/physical growing weapon/personal allowance persisted");
            close(count(h),b.getFloat("count"),"actual native anti-farming counter restored");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-bloom-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                    Bundle root=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        Bundle b=root.getBundle("bloom_before");verify(r,seat,b);
                        afterCast(r,seat,kind,b.getInt("cell"));
                        Bundle settled=r.checkpoint();settled.put("bloom_after",proof(r,seat,b.getInt("cell"),kind));
                        try(CoopRoomStore saved=new CoopRoomStore(Paths.get(path+"-after"))){saved.write(settled);}
                    }
                }
            }else if("after".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+"-after"));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    Bundle b=store.read().getBundle("bloom_after");verify(r,seat,b);
                    if(!cap(kind)){
                        Char a=Actor.findChar(b.getInt("cell")),target=Actor.findChar(b.getInt("cell")+1);
                        check(a!=null&&target!=null&&a.rooted&&target.rooted&&a.buff(Roots.class)!=null&&target.buff(Roots.class)!=null,
                                "native root actors with remaining duration persisted");
                    }
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,
                        seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,kind);Bundle root=r.checkpoint();root.put("bloom_before",proof(r,seat,c,kind));
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
                    afterCast(r,seat,kind,c);
                }
            }
            System.out.println("PASS native Blooming ElementalStrike "+kind+" grass/roots budget/XP/owner and "+mode+" seat "+seat);
        }
    }


    public static final class ElementalBasicCurseSmoke {
        // Native saved RNG states, not forced-proc flags. The first selected
        // state gives two >.95 rolls; state zero gives normal <.95 rolls.
        // The production action and native probability code are unchanged.
        public static final long MISS_STATE=15220678820816L;
        static boolean heavy(String k){return k.startsWith("Heavy");}
        static boolean wayward(String k){return k.startsWith("Wayward");}
        static boolean polarized(String k){return k.startsWith("Polarized");}
        static boolean primary(String k){return k.endsWith("Primary");}
        static boolean miss(String k){return k.endsWith("Miss");}
        static String enchant(String k){return heavy(k)?"Heavy":wayward(k)?"Wayward":"Polarized";}
        static Buff status(Char ch,String k){return heavy(k)?ch.buff(Weakness.class):wayward(k)?ch.buff(Hex.class):null;}
        static void close(float a,float b,String what){check(Math.abs(a-b)<.003f,what+": "+a+" expected "+b);}
        static void cloverOwner(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            ThirteenLeafClover clover=new ThirteenLeafClover();clover.level(3);clover.identify();
            check(clover.collect(h.belongings.backpack)&&r.party.ownerOf(clover)==h
                    &&ThirteenLeafClover.alterHeroDamageChance(h)==1f&&ThirteenLeafClover.alterHeroDamageChance(p)==0f,
                    "actual personal physical Clover distinguishes hero damage distributions");
            RingOfMight m=new RingOfMight();m.level(3);m.identify();
            RingOfMight m2=new RingOfMight();m2.level(3);m2.identify();
            check(m.collect(h.belongings.backpack)&&m2.collect(p.belongings.backpack),"actual native strength rings");
            CoopEquipmentSmoke.equip(r,h,m,CoopEquipment.RING);
            CoopEquipmentSmoke.equip(r,p,m2,CoopEquipment.RING);
            MeleeWeapon own=rapier(h),peer=(MeleeWeapon)p.belongings.weapon;
            int ownMax=h.STR()-own.STRReq(),peerMax=p.STR()-peer.STRReq();
            check(ownMax>1&&peerMax>1,"actual positive different physical excess strength");
            long saved=com.watabou.utils.Random.coopBaseState();boolean interior=false;
            try{
                for(int j=0;j<40;j++){
                    long state=(j*8796093022211L)&((1L<<48)-1);
                    com.watabou.utils.Random.restoreCoopBase(state);
                    int boosted=own.excessStrengthDamage(h);
                    com.watabou.utils.Random.restoreCoopBase(state);
                    int normal=peer.excessStrengthDamage(p);
                    check(boosted==0||boosted==ownMax,"actual owner's Clover chooses extreme native excess-strength roll");
                    check(normal>=0&&normal<=peerMax,"actual other physical native strength bound");
                    interior|=normal>0&&normal<peerMax;
                }
            }finally{com.watabou.utils.Random.restoreCoopBase(saved);}
            check(interior,"other hero without Clover retains actual normal inner excess-strength rolls");
        }
        public static int fixture(CoopGeneratedRun r,int seat,String kind){
            ElementalStrikeSmoke.prepare(r,seat,enchant(kind));
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];MeleeWeapon w=rapier(h);
            w.level(primary(kind)&&polarized(kind)?10:heavy(kind)&&!primary(kind)?0:5);
            RingOfFuror speed=new RingOfFuror();speed.level(3);speed.identify();
            check(speed.collect(h.belongings.backpack),"actual owned Furor ring");
            CoopEquipmentSmoke.equip(r,h,speed,CoopEquipment.MISC);
            if(polarized(kind))cloverOwner(r,seat);
            int c=ElementalStrikeSmoke.geometry(r,seat,kind,false);
            if(primary(kind)){
                ElementalStrikeSmoke.rat(c-1);Rat fourth=null;
                for(int e:ElementalFlameSmoke.cone(h,c-1).cells)
                    if(r.floor.insideMap(e)&&r.floor.passable[e]&&!r.floor.pit[e]&&Actor.findChar(e)==null
                            &&r.floor.traps.get(e)==null&&r.floor.getTransition(e)==null){
                        fourth=ElementalStrikeSmoke.rat(e);break;
                    }
                check(fourth!=null,"four native enemies in real cone guarantee original boosted primary proc probability");
            }
            ready(r,h);
            float due=Math.max(0,h.cooldown());
            Actor.rebaseCoopActor(p,due+.125f);
            for(Char ch:Actor.chars())if(ch instanceof Rat)Actor.rebaseCoopActor(ch,due+30f+ch.pos%3);
            r.party.refreshVision();
            com.watabou.utils.Random.restoreCoopBase(miss(kind)?MISS_STATE:0L);
            return c;
        }
        public static float nativeDelay(Hero h,String kind,boolean main,int targets){
            MeleeWeapon w=rapier(h);
            float base=h.attackDelay();
            if(!heavy(kind)||main)return base;
            // Native Heavy's strength requirement consumes the original
            // Directed Power tracker at the attack-delay query if there
            // was no main weapon hit to consume it first.
            int oldEnc=w.effectiveEncumbrance(h);
            int req=w.STRReq(w.level())+(int)(2f*(1f+.30f*targets*h.pointsInTalent(Talent.DIRECTED_POWER)));
            int newEnc=Math.max(0,req-h.STR());
            return base*(float)Math.pow(1.2,newEnc-oldEnc);
        }
        static float remaining(Char target,String kind){Buff b=status(target,kind);return b==null?0f:b.cooldown();}
        static void statusCheck(Char target,String kind,int before,boolean expected,boolean exact,float previous){
            if(polarized(kind)){
                int loss=before-target.HP;
                if(expected)check(loss==24||loss==36,"actual personal Clover extreme 24/36 native Polarized secondary damage: "+loss);
                else check(loss==0,"original no-proc leaves HP unchanged");
            }else{
                Buff buff=status(target,kind);
                check((buff!=null)==expected&&target.HP==before,"actual native harmful status, no invented damage");
                if(expected&&exact)close(buff.cooldown(),previous+6f,"original six-tick additive status");
            }
        }
        static void cast(CoopGeneratedRun r,int seat,String kind,int c,boolean consent){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ready(r,h);
            Char a=Actor.findChar(c),b=Actor.findChar(c+1),main=Actor.findChar(c-1);
            int aHP=a.HP,bHP=b.HP,pHP=p.HP,mainHP=main==null?0:main.HP;
            float aOld=remaining(a,kind),bOld=remaining(b,kind),pOld=remaining(p,kind);
            float charge=ElementalStrikeSmoke.armor(h).charge,now=ElementalStrikeSmoke.deadline(h),peer=ElementalStrikeSmoke.deadline(p);
            float expected=nativeDelay(h,kind,main!=null,main==null?2:4);
            long otherSpent=p.actionSpendCount(),otherDealt=r.party.combatStats().run(1-seat).dealt;
            long dealt=r.party.combatStats().run(seat).dealt;
            com.watabou.utils.Random.restoreCoopBase(miss(kind)?MISS_STATE:0L);
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,true);
            close(ElementalStrikeSmoke.armor(h).charge,charge-25,"actual native cursed crown charge");
            close(ElementalStrikeSmoke.deadline(h),now+expected,"native exact Heavy requirement/ordinary Furor fractional time");
            close(ElementalStrikeSmoke.deadline(p),peer,"other seat deadline unchanged");
            check(p.actionSpendCount()==otherSpent&&r.party.combatStats().run(1-seat).dealt==otherDealt,
                    "no borrowed action/payment/credit");
            if(main==null){
                statusCheck(a,kind,aHP,!miss(kind),true,aOld);statusCheck(b,kind,bHP,!miss(kind),true,bOld);
            }else{
                check(main.HP<mainHP,"actual main physical hit");
                if(polarized(kind))check(mainHP-main.HP>36,"main Polarized physical damage beyond one secondary extreme");
                if(wayward(kind)){
                    Wayward.WaywardBuff active=h.buff(Wayward.WaywardBuff.class);
                    check(active!=null&&p.buff(Wayward.WaywardBuff.class)==null,"native main Wayward proc only on actual attacker");
                    close(active.cooldown(),Wayward.WaywardBuff.DURATION,"original actual self Wayward duration");
                }
                // Primary consumes original random numbers before area
                // rolls; assess actual triggered status/damage, not claim
                // a guaranteed 95% roll on every target.
                boolean hitA=polarized(kind)?a.HP<aHP:status(a,kind)!=null,hitB=polarized(kind)?b.HP<bHP:status(b,kind)!=null;
                check(hitA||hitB,"at least one actual secondary original effect");
                statusCheck(a,kind,aHP,hitA,true,aOld);statusCheck(b,kind,bHP,hitB,true,bOld);
            }
            if(consent)statusCheck(p,kind,pHP,true,true,pOld);
            else statusCheck(p,kind,pHP,false,true,pOld);
            if(heavy(kind))check(h.buff(ElementalStrike.DirectedPowerTracker.class)==null,
                    "actual original Heavy requirement consumes temporary Directed Power, not duplicated credit");
            if(polarized(kind)&&!miss(kind))check(r.party.combatStats().run(seat).dealt>dealt,"actual damage source belongs to caster");
        }
        static void round(CoopGeneratedRun r,int seat,String kind,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            cast(r,seat,kind,c,false);
            if(primary(kind)||miss(kind))return;
            ready(r,h);CoopWandAreaSmoke.allowFriendlyFire(r);
            cast(r,seat,kind,c,true);
        }
        static Bundle proof(CoopGeneratedRun r,int seat,int cell,String kind){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Bundle b=new Bundle();b.put("owner",h.id());b.put("cell",cell);b.put("owner_time",ElementalStrikeSmoke.deadline(h));
            b.put("peer_time",ElementalStrikeSmoke.deadline(p));b.put("charge",ElementalStrikeSmoke.armor(h).charge);
            b.put("self_wayward",h.buff(Wayward.WaywardBuff.class)!=null);
            Char a=Actor.findChar(cell),target=Actor.findChar(cell+1);
            b.put("a_hp",a.HP);b.put("b_hp",target.HP);b.put("a_status",status(a,kind)!=null);b.put("b_status",status(target,kind)!=null);
            b.put("peer_hp",p.HP);b.put("peer_status",status(p,kind)!=null);return b;
        }
        static void verify(CoopGeneratedRun r,int seat,String kind,Bundle b){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Char a=Actor.findChar(b.getInt("cell")),target=Actor.findChar(b.getInt("cell")+1);
            check(h.id()==b.getInt("owner")&&rapier(h).enchantment.getClass()==ElementalStrikeSmoke.enchantment(enchant(kind)).getClass()
                    &&a!=null&&target!=null&&a.HP==b.getInt("a_hp")&&target.HP==b.getInt("b_hp")
                    &&(status(a,kind)!=null)==b.getBoolean("a_status")&&(status(target,kind)!=null)==b.getBoolean("b_status")
                    &&(h.buff(Wayward.WaywardBuff.class)!=null)==b.getBoolean("self_wayward")
                    &&p.HP==b.getInt("peer_hp")&&(status(p,kind)!=null)==b.getBoolean("peer_status"),
                    "exact physical native cursed weapon, status/victim state restored");
            close(ElementalStrikeSmoke.deadline(h),b.getFloat("owner_time"),"owner fractional persistence");
            close(ElementalStrikeSmoke.deadline(p),b.getFloat("peer_time"),"peer deadline persistence");
            close(ElementalStrikeSmoke.armor(h).charge,b.getFloat("charge"),"exact native charge restored");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-basic-curse-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                    Bundle root=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        Bundle b=root.getBundle("curse_before");verify(r,seat,kind,b);
                        round(r,seat,kind,b.getInt("cell"));
                        Bundle settled=r.checkpoint();settled.put("curse_after",proof(r,seat,b.getInt("cell"),kind));
                        try(CoopRoomStore saved=new CoopRoomStore(Paths.get(path+"-after"))){saved.write(settled);}
                    }
                }
            }else if("after".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+"-after"));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    Bundle b=store.read().getBundle("curse_after");verify(r,seat,kind,b);
                    if(wayward(kind)&&primary(kind)){
                        Hero h=r.party.heroes()[seat];Char target=Actor.findChar(b.getInt("cell")-1);
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        check(h.buff(Wayward.WaywardBuff.class)!=null&&target!=null,"restored actual active native self curse");
                        ready(r,h);CoopEquipmentSmoke.act(r,h,Kind.ATTACK,target.id(),0,true);
                        check(h.buff(Wayward.WaywardBuff.class)==null,"actual next ordinary native hit cancels Wayward self curse");
                    }
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,
                        seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,kind);Bundle root=r.checkpoint();root.put("curse_before",proof(r,seat,c,kind));
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
                    round(r,seat,kind,c);
                }
            }
            System.out.println("PASS native ElementalStrike "+kind+" actual original curse/owner/clock and "+mode+" seat "+seat);
        }
    }


    /** Diagnostic physical native crown: actual damage, chance and curse sources.
     * No production armor choice is granted. */
    public static final class ElementalFatalSmoke {
        public static boolean grim(String k){return k.startsWith("Grim");}
        public static boolean sacrifice(String k){return k.startsWith("Sacrificial");}
        public static boolean primary(String k){return k.endsWith("Primary");}
        public static boolean miss(String k){return k.endsWith("Miss");}
        static String enchant(String k){return grim(k)?"Grim":sacrifice(k)?"Sacrificial":"Friendly";}
        static Buff status(Char ch,String k){
            return ch==null||grim(k)?null:sacrifice(k)?ch.buff(Bleeding.class):ch.buff(Charm.class);
        }
        static int hp(Char ch){return ch==null?0:Math.max(0,ch.HP);}
        static void close(float a,float b,String what){ElementalBasicCurseSmoke.close(a,b,what);}
        static int source(Char ch,String k){
            Buff b=status(ch,k);
            if(b instanceof Charm)return ((Charm)b).object;
            if(b instanceof Bleeding){Char src=((Bleeding)b).responsibleChar(ch);return src==null?0:src.id();}
            return 0;
        }
        static float magnitude(Char ch,String k){
            Buff b=status(ch,k);return b==null?0:b instanceof Bleeding?((Bleeding)b).level():b.cooldown();
        }
        public static int fixture(CoopGeneratedRun r,int seat,String kind){
            ElementalStrikeSmoke.prepare(r,seat,enchant(kind));
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            rapier(h).level(5);
            RingOfFuror speed=new RingOfFuror();speed.level(3);speed.identify();
            check(speed.collect(h.belongings.backpack),"physical speed ring");
            CoopEquipmentSmoke.equip(r,h,speed,CoopEquipment.RING);
            int c=ElementalStrikeSmoke.geometry(r,seat,kind,false);
            if(grim(kind)){
                Actor.findChar(c).HP=10;Actor.findChar(c+1).HP=10;p.HP=10;
            }else if(sacrifice(kind)){h.HT=h.HP=500;}
            if(primary(kind)){
                Rat main=ElementalStrikeSmoke.rat(c-1);
                if(grim(kind))main.HP=80;
                int count=3;
                for(int e:ElementalFlameSmoke.cone(h,c-1).cells){
                    if(count>=10)break;
                    if(r.floor.insideMap(e)&&r.floor.passable[e]&&!r.floor.pit[e]&&Actor.findChar(e)==null
                            &&r.floor.traps.get(e)==null&&r.floor.getTransition(e)==null){
                        Rat rat=ElementalStrikeSmoke.rat(e);if(grim(kind))rat.HP=10;count++;
                    }
                }
                check(count==10,"ten actual enemies supply original Directed Power guaranteed primary proc");
            }
            ready(r,h);float due=Math.max(0,h.cooldown());
            Actor.rebaseCoopActor(p,due+.125f);
            for(Char ch:Actor.chars())if(ch instanceof Rat)Actor.rebaseCoopActor(ch,due+30f+ch.pos%3);
            r.party.refreshVision();
            com.watabou.utils.Random.restoreCoopBase(miss(kind)?ElementalBasicCurseSmoke.MISS_STATE:0L);
            return c;
        }
        public static float delay(CoopGeneratedRun r,int seat){return r.party.heroes()[seat].attackDelay();}
        static void exactStatus(Char victim,Hero owner,String k,float amount){
            check(victim!=null&&status(victim,k)!=null&&source(victim,k)==owner.id(),"actual original owner-bound status");
            close(magnitude(victim,k),amount,"actual native effect strength/duration");
        }
        static void cast(CoopGeneratedRun r,int seat,String kind,int c,boolean consent){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ready(r,h);
            Char a=Actor.findChar(c),b=Actor.findChar(c+1),main=Actor.findChar(c-1);
            int aHp=hp(a),bHp=hp(b),pHp=p.HP,hHp=h.HP,mainHp=hp(main);
            float charge=ElementalStrikeSmoke.armor(h).charge,now=ElementalStrikeSmoke.deadline(h),
                    peer=ElementalStrikeSmoke.deadline(p),delay=h.attackDelay();
            float aOld=magnitude(a,kind),bOld=magnitude(b,kind),pOld=magnitude(p,kind);
            long otherSpent=p.actionSpendCount(),otherDealt=r.party.combatStats().run(1-seat).dealt;
            long own=r.party.combatStats().run(seat).dealt;
            com.watabou.utils.Random.restoreCoopBase(miss(kind)?ElementalBasicCurseSmoke.MISS_STATE:0L);
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,true);
            close(ElementalStrikeSmoke.armor(h).charge,charge-25f,"original armor debit");
            close(ElementalStrikeSmoke.deadline(h),now+delay,"native fractional attack time");
            close(ElementalStrikeSmoke.deadline(p),peer,"independent peer deadline");
            check(p.actionSpendCount()==otherSpent&&r.party.combatStats().run(1-seat).dealt==otherDealt,
                    "no borrowed peer payment or attribution");
            if(!consent)check(p.HP==pHp&&status(p,kind)==null&&!r.party.incapacitated(p),"default actual peer protected");
            if(grim(kind)){
                if(miss(kind))check(hp(a)==aHp&&hp(b)==bHp,"original failed Grim rolls don't damage");
                else if(!consent){
                    check(hp(a)<aHp||hp(b)<bHp||primary(kind),"actual native lethal cone");
                    check(r.party.combatStats().run(seat).dealt>own,"actual Grim lethal source credit");
                }
                if(main!=null)check(!main.isAlive()&&r.party.combatStats().run(seat).dealt>=own+mainHp,"actual native primary Grim kill");
                if(consent)check(p.HP==pHp||r.party.incapacitated(p),"actual original all-current-HP strike or failed proc");
            }else if(sacrifice(kind)){
                check(h.HP==hHp,"sacrifice creates real delayed bleed, not instant damage");
                exactStatus(h,h,kind,primary(kind)?hHp/8f:19f);
                check(!ElementalStrike.isCoopSacrificialPrimary(h,rapier(h)),"exact crown primary scope cleared after actual committed attack");
                exactStatus(a,h,kind,22.8f);exactStatus(b,h,kind,22.8f);
                if(main!=null)check(main.HP<mainHp&&source(main,kind)==h.id()&&Math.abs(magnitude(main,kind)-22.8f)<.002f,
                        "actual native physical main + Sacrificial cone");
                if(consent)exactStatus(p,h,kind,22.8f);
            }else{
                if(miss(kind))check(status(a,kind)==null&&status(b,kind)==null,"actual failed friendly curse rolls");
                else{
                    boolean hitA=status(a,kind)!=null,hitB=status(b,kind)!=null;
                    if(!consent&&!primary(kind))check(hitA&&hitB,"native high probability with actual saved RNG");
                    if(primary(kind))check(hitA||hitB,"native secondary charm after primary");
                    if(hitA)check(source(a,kind)==h.id()&&magnitude(a,kind)>=aOld,"actual bound secondary Charm");
                    if(hitB)check(source(b,kind)==h.id()&&magnitude(b,kind)>=bOld,"actual bound secondary Charm");
                    if(consent&&status(p,kind)!=null)check(source(p,kind)==h.id()&&magnitude(p,kind)>=pOld+5.99f&&p.isCharmedBy(h),
                            "native six tick Charm targets actual original owner");
                }
                if(main!=null){
                    check(main.HP<mainHp&&h.isCharmedBy(main)&&main.isCharmedBy(h),"real primary native reciprocal Charm");
                    close(magnitude(h,kind),Charm.DURATION,"actual owner original self Charm duration");
                }
            }
        }
        static Bundle entity(Char ch,String kind){
            Bundle b=new Bundle();b.put("id",ch==null?0:ch.id());b.put("hp",hp(ch));
            b.put("source",source(ch,kind));b.put("amount",magnitude(ch,kind));
            if(status(ch,kind) instanceof Charm)b.put("ignore",((Charm)status(ch,kind)).ignoreNextHit);
            return b;
        }
        static void verifyEntity(Char ch,String kind,Bundle b){
            check((ch==null?0:ch.id())==b.getInt("id")&&hp(ch)==b.getInt("hp")&&source(ch,kind)==b.getInt("source"),
                    "real entity and status source persistence");
            close(magnitude(ch,kind),b.getFloat("amount"),"exact status magnitude persistence");
            if(status(ch,kind) instanceof Charm)check(((Charm)status(ch,kind)).ignoreNextHit==b.getBoolean("ignore"),"native recovery state persisted");
        }
        static Bundle proof(CoopGeneratedRun r,int seat,String kind,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Bundle b=new Bundle();b.put("c",c);
            b.put("h",entity(h,kind));b.put("p",entity(p,kind));b.put("a",entity(Actor.findChar(c),kind));
            b.put("b",entity(Actor.findChar(c+1),kind));b.put("main",entity(Actor.findChar(c-1),kind));
            b.put("charge",ElementalStrikeSmoke.armor(h).charge);b.put("time",ElementalStrikeSmoke.deadline(h));b.put("peer",ElementalStrikeSmoke.deadline(p));
            b.put("down",r.party.incapacitated(p));return b;
        }
        static void verify(CoopGeneratedRun r,int seat,String kind,Bundle b){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int c=b.getInt("c");
            verifyEntity(h,kind,b.getBundle("h"));verifyEntity(p,kind,b.getBundle("p"));
            verifyEntity(Actor.findChar(c),kind,b.getBundle("a"));verifyEntity(Actor.findChar(c+1),kind,b.getBundle("b"));verifyEntity(Actor.findChar(c-1),kind,b.getBundle("main"));
            close(ElementalStrikeSmoke.armor(h).charge,b.getFloat("charge"),"native armor debit persists");
            close(ElementalStrikeSmoke.deadline(h),b.getFloat("time"),"owner deadline persists");
            close(ElementalStrikeSmoke.deadline(p),b.getFloat("peer"),"independent peer deadline persists");
            check(r.party.incapacitated(p)==b.getBoolean("down")&&rapier(h).enchantment.getClass()==ElementalStrikeSmoke.enchantment(enchant(kind)).getClass(),
                    "exact native physical weapon and party life persisted");
        }
        static void connect(CoopGeneratedRun r){
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
        }
        static void consent(CoopGeneratedRun r,int seat,String kind,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            if(primary(kind)||miss(kind))return;
            CoopWandAreaSmoke.allowFriendlyFire(r);
            for(int i=0;i<3&&!r.party.incapacitated(p)&&status(p,kind)==null;i++){
                ready(r,h);cast(r,seat,kind,c,true);
            }
            check(grim(kind)?r.party.incapacitated(p):status(p,kind)!=null,"actual two-seat consented effect");
        }
        static void ordinaryAfterPrimary(CoopGeneratedRun r,int seat,String kind,int c){
            if(!sacrifice(kind)||!primary(kind))return;
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char main=Actor.findChar(c-1);
            check(main instanceof Rat&&r.floor.adjacent(h.pos,main.pos),"actual native ordinary attack target");
            check(!ElementalStrike.isCoopSacrificialPrimary(h,rapier(h)),"no saved or leaked crown action scope");
            // Independent ordinary proc diagnostic: preserve the previous
            // crown's real status proof above, then start a fresh self-cost.
            Buff.detach(h,Bleeding.class);h.HP=h.HT=500;main.HP=main.HT=50000;
            for(int i=0;i<100&&h.buff(Bleeding.class)==null;i++){
                ready(r,h);CoopEquipmentSmoke.act(r,h,Kind.ATTACK,main.id(),0,true);
            }
            Bleeding nativeCost=h.buff(Bleeding.class);
            check(nativeCost!=null&&nativeCost.level()>0&&nativeCost.responsibleChar(h)==null
                    &&p.buff(Bleeding.class)==null,"real ordinary Sacrificial self-cost retains original unattributed semantics after crown");
            boolean tick=false;
            for(int i=0;i<300&&!tick;i++){
                Actor due=r.driver.due();int ownHP=h.HP,peerHP=p.HP;
                long own=r.party.combatStats().run(seat).dealt,peer=r.party.combatStats().run(1-seat).dealt;
                long otherLoss=r.party.combatStats().run(seat).otherLoss;
                CoopWandAreaSmoke.next(r);
                if(due==nativeCost){check(h.HP<ownHP&&p.HP==peerHP&&r.party.combatStats().run(seat).dealt==own
                        &&r.party.combatStats().run(1-seat).dealt==peer&&r.party.combatStats().run(seat).otherLoss>otherLoss,
                        "native self-cost decreases only wielder HP and records non-hostile loss, never output");tick=true;}
            }
            check(tick,"actual native ordinary self-cost actor ticks");
        }
        static void tickAfterRevocation(CoopGeneratedRun r,int seat,String kind){
            if(!sacrifice(kind)||primary(kind))return;
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int hHp=h.HP,pHp=p.HP;long own=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            CoopWandAreaSmoke.disableFriendlyFire(r,p);
            for(int i=0;status(p,kind)!=null||h.HP==hHp||r.party.combatStats().run(seat).dealt==own;i++){
                check(i<300,"actual delayed self and hostile bleed ticks after revocation");CoopWandAreaSmoke.next(r);
            }
            check(h.HP<hHp&&p.HP==pHp&&r.party.combatStats().run(1-seat).dealt==other,"actual self-harm preserved, revoked peer ticks blocked, correct hostile source credit");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-fatal-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                    Bundle root=store.read();try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        connect(r);Bundle b=root.getBundle("fatal");verify(r,seat,kind,b);consent(r,seat,kind,b.getInt("c"));
                        Bundle settled=r.checkpoint();settled.put("fatal",proof(r,seat,kind,b.getInt("c")));
                        try(CoopRoomStore saved=new CoopRoomStore(Paths.get(path+"-after"))){saved.write(settled);}
                    }
                }
            }else if("after".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+"-after"));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    connect(r);Bundle b=store.read().getBundle("fatal");verify(r,seat,kind,b);tickAfterRevocation(r,seat,kind);
                    ordinaryAfterPrimary(r,seat,kind,b.getInt("c"));
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,
                        seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,kind);cast(r,seat,kind,c,false);
                    Bundle root=r.checkpoint();root.put("fatal",proof(r,seat,kind,c));
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
                }
            }
            System.out.println("PASS native ElementalStrike "+kind+" actual curse/Grim and "+mode+" seat "+seat);
        }
    }


    public static final class ElementalLootSmoke {
        static boolean lucky(String k){return k.startsWith("Lucky");}
        static boolean primary(String k){return k.endsWith("Primary")||k.endsWith("Kill");}
        static boolean miss(String k){return k.endsWith("Miss");}
        static String enchant(String k){return lucky(k)?"Lucky":"Corrupting";}
        public static int fixture(CoopGeneratedRun r,int seat,String k){
            ElementalStrikeSmoke.prepare(r,seat,enchant(k));
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            rapier(h).level(5);
            RingOfFuror speed=new RingOfFuror();speed.level(3);speed.identify();
            check(speed.collect(h.belongings.backpack),"actual physical Furor");CoopEquipmentSmoke.equip(r,h,speed,CoopEquipment.RING);
            int c=ElementalStrikeSmoke.geometry(r,seat,k,false);
            Rat a=(Rat)Actor.findChar(c),b=(Rat)Actor.findChar(c+1);
            a.HP=lucky(k)&&!primary(k)?1:lucky(k)?500:10;a.EXP=1;a.maxLvl=lucky(k)&&!primary(k)?5:30;
            if(lucky(k)&&!primary(k))p.belongings.weapon.level(5);
            // For the non-primary probability/cap case there is precisely one
            // native witness. No production mob state is bypassed.
            if(!primary(k)){r.floor.mobs.remove(b);Actor.remove(b);}
            else{
                Rat main=ElementalStrikeSmoke.rat(c-1);main.HP=k.endsWith("Primary")&&lucky(k)?500:1;
                main.maxLvl=30;main.EXP=1;
                int count=3;
                for(int e:ElementalFlameSmoke.cone(h,c-1).cells){
                    if(count>=10)break;
                    if(r.floor.insideMap(e)&&r.floor.passable[e]&&!r.floor.pit[e]&&Actor.findChar(e)==null
                            &&r.floor.traps.get(e)==null&&r.floor.getTransition(e)==null&&r.floor.heaps.get(e)==null){
                        ElementalStrikeSmoke.rat(e);count++;
                    }
                }
                check(count==10,"ten actual original targets provide Guaranteed Directed Power primary chance");
            }
            ready(r,h);float due=Math.max(0,h.cooldown());Actor.rebaseCoopActor(p,due+.125f);
            for(Char mob:Actor.chars())if(mob instanceof Rat)Actor.rebaseCoopActor(mob,due+30f+mob.pos%3);
            r.party.refreshVision();com.watabou.utils.Random.restoreCoopBase(miss(k)?ElementalBasicCurseSmoke.MISS_STATE:0L);
            return c;
        }
        static int loot(CoopGeneratedRun r,int cell){
            Heap heap=r.floor.heaps.get(cell);int result=0;
            if(heap!=null)for(Item item:heap.items)result+=item.quantity();
            return result;
        }
        static boolean tracked(Char ch){return ch!=null&&ch.buff(ElementalStrike.ElementalStrikeLuckyTracker.class)!=null;}
        static int converted(Char ch){Hero owner=Corruption.ownerFor(ch);return owner==null?0:owner.id();}
        static int luckRank(Char ch){Lucky.LuckProc proc=ch==null?null:ch.buff(Lucky.LuckProc.class);return proc==null?-99:proc.ringLevel;}
        static int slain(){return com.shatteredpixel.shatteredpixeldungeon.Statistics.enemiesSlain;}
        public static float delay(CoopGeneratedRun r,int seat){return r.party.heroes()[seat].attackDelay();}
        static void cast(CoopGeneratedRun r,int seat,String k,int c,boolean repeat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ready(r,h);
            Char a=Actor.findChar(c),main=Actor.findChar(c-1);
            float now=ElementalStrikeSmoke.deadline(h),peer=ElementalStrikeSmoke.deadline(p),charge=ElementalStrikeSmoke.armor(h).charge,delay=h.attackDelay();
            int hHp=h.HP,pHp=p.HP,peerExp=p.exp,peerLvl=p.lvl,oldSlain=slain(),oldLoot=loot(r,c);
            long spend=p.actionSpendCount(),credit=r.party.combatStats().run(1-seat).dealt;
            com.watabou.utils.Random.restoreCoopBase(miss(k)?ElementalBasicCurseSmoke.MISS_STATE:0L);
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,true);
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.armor(h).charge,charge-25,"native armor charge");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),now+delay,"native fractional time");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(p),peer,"unborrowed peer deadline");
            check(p.HP==pHp&&h.HP==hHp&&p.actionSpendCount()==spend&&r.party.combatStats().run(1-seat).dealt==credit,
                    "actual default or consented loot/conversion never invents player loot/turn/damage");
            if(lucky(k)){
                if(!primary(k)){
                    if(miss(k))check(!tracked(a)&&loot(r,c)==0,"native failed loot roll no item or tracker");
                    else if(repeat)check(tracked(a)&&loot(r,c)==oldLoot,"real one native drop per actual mob, even with repeated crown");
                    else check(tracked(a)&&loot(r,c)>0&&a.HP==1,"actual native area drop and unique tracker; no damage");
                    check(!tracked(p)&&slain()==oldSlain,"Lucky never creates player loot or false kill");
                }else if(k.endsWith("Kill")){
                    check(main!=null&&!main.isAlive()&&loot(r,c-1)>0&&slain()==oldSlain+1,"actual physical kill settles native Lucky loot once");
                }else{
                    check(main!=null&&main.HP<500&&luckRank(main)==0,"actual native primary proc ring level -10+round(5*2)");
                }
            }else if(!primary(k)){
                if(miss(k))check(converted(a)==0&&a.HP==10&&slain()==oldSlain,"native failed conversion no heal/no reward");
                else if(repeat)check(converted(a)==h.id()&&slain()==oldSlain&&p.exp==peerExp&&p.lvl==peerLvl,"actual same ally no additional conversion rewards");
                else check(converted(a)==h.id()&&CoopParty.summonOwner(a)==h&&a.HP==a.HT
                        &&slain()==oldSlain+1&&p.exp==peerExp+1,"original healing/actual owner & one native shared XP");
                check(converted(p)==0,"no player corruption from area including bilateral friendly consent");
            }else{
                check(main!=null&&main.isAlive()&&main.HP==main.HT&&converted(main)==h.id()
                        &&CoopParty.summonOwner(main)==h&&slain()>oldSlain,
                        "native primary lethal Corrupting converts with actual owner and reward");
            }
        }
        static Bundle proof(CoopGeneratedRun r,int seat,String k,int c){
            Bundle b=new Bundle();Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char a=Actor.findChar(c),main=Actor.findChar(c-1);
            b.put("c",c);b.put("owner",h.id());b.put("loot",loot(r,c));b.put("mainLoot",loot(r,c-1));b.put("track",tracked(a));
            b.put("source",converted(a));b.put("mainSource",converted(main));b.put("luckRank",luckRank(main));
            b.put("slain",slain());b.put("peerExp",p.exp);b.put("peerLvl",p.lvl);
            b.put("hp",a==null?0:a.HP);b.put("mainHp",main==null?0:main.HP);
            b.put("charge",ElementalStrikeSmoke.armor(h).charge);b.put("ownerTime",ElementalStrikeSmoke.deadline(h));b.put("peerTime",ElementalStrikeSmoke.deadline(p));return b;
        }
        static void verify(CoopGeneratedRun r,int seat,String k,Bundle b){
            Bundle a=proof(r,seat,k,b.getInt("c"));
            for(String key:new String[]{"owner","loot","mainLoot","source","mainSource","luckRank","slain","peerExp","peerLvl","hp","mainHp"})
                check(b.getInt(key)==a.getInt(key),"exact saved original loot/conversion "+key+": "+a.getInt(key)+"/"+b.getInt(key));
            check(b.getBoolean("track")==a.getBoolean("track"),"actual unique tracker persisted");
            for(String key:new String[]{"charge","ownerTime","peerTime"})ElementalBasicCurseSmoke.close(a.getFloat(key),b.getFloat(key),key);
        }
        static void preflight(CoopGeneratedRun r,int seat,int c){
            Hero h=r.party.heroes()[seat];ready(r,h);
            float charge=ElementalStrikeSmoke.armor(h).charge,clock=ElementalStrikeSmoke.deadline(h);
            Heap chest=new Heap();chest.type=Heap.Type.LOCKED_CHEST;chest.pos=c;r.floor.heaps.put(c,chest);
            try{CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);}
            finally{r.floor.heaps.remove(c);}
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap trap=
                new com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap();
            r.floor.setTrap(trap,c);
            try{CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);}
            finally{r.floor.traps.remove(c);}
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.armor(h).charge,charge,"unsafe native loot drop/hidden trap preflight no debit");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),clock,"unsafe drop preflight no time");
        }
        static void pickup(CoopGeneratedRun r,int seat,int c){
            Hero p=r.party.heroes()[1-seat];Char target=Actor.findChar(c);
            Heap heap=r.floor.heaps.get(c);check(heap!=null&&heap.items.size()==1&&target!=null,"one actual native Lucky heap");
            Item unit=heap.peek();int qty=unit.quantity(),oldGold=Dungeon.gold,oldCount=count(p,unit.getClass());
            check(r.floor.adjacent(p.pos,c)&&target.HP==1,"actual drop adjacent to second hero");
            ready(r,p);CoopEquipmentSmoke.act(r,p,Kind.ATTACK,target.id(),0,true);
            check(!target.isAlive(),"ordinary second-seat native attack clears the drop location");
            ready(r,p);CoopEquipmentSmoke.act(r,p,Kind.CELL,c,0,true);
            check(p.pos==c,"ordinary second-seat native movement to shared physical drop");
            if(r.floor.heaps.get(c)!=null){
                r.party.refreshVision();int handle=-1;
                for(CoopWorldJournal.HeapView row:r.driver.journal().snapshot(1-seat).visibleHeaps)if(row.cell==c)
                    handle=unit instanceof com.shatteredpixel.shatteredpixeldungeon.items.Gold?row.goldHandle:row.itemHandle;
                check(handle>0,"actual second-seat private permitted ground handle");
                CoopEquipmentSmoke.act(r,p,unit instanceof com.shatteredpixel.shatteredpixeldungeon.items.Gold?Kind.PICKUP_GOLD:Kind.PICKUP_ITEM,handle,0,true);
            }
            check(r.floor.heaps.get(c)==null&&(unit instanceof com.shatteredpixel.shatteredpixeldungeon.items.Gold?
                    Dungeon.gold==oldGold+qty:count(p,unit.getClass())==oldCount+qty),"real generated native loot picked up once by non-caster");
        }
        static void repeat(CoopGeneratedRun r,int seat,String k,int c){
            if(primary(k)||miss(k))return;
            CoopWandAreaSmoke.allowFriendlyFire(r);
            cast(r,seat,k,c,true);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-loot-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                    Bundle root=store.read();try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        ElementalFatalSmoke.connect(r);Bundle b=root.getBundle("lootProof");verify(r,seat,k,b);repeat(r,seat,k,b.getInt("c"));
                        Bundle saved=r.checkpoint();saved.put("lootProof",proof(r,seat,k,b.getInt("c")));
                        try(CoopRoomStore s=new CoopRoomStore(Paths.get(path+"-after"))){s.write(saved);}
                    }
                }
            }else if("after".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+"-after"));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    ElementalFatalSmoke.connect(r);Bundle b=store.read().getBundle("lootProof");verify(r,seat,k,b);
                    if("Lucky".equals(k))pickup(r,seat,b.getInt("c"));
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,
                        seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,k);preflight(r,seat,c);cast(r,seat,k,c,false);
                    Bundle saved=r.checkpoint();saved.put("lootProof",proof(r,seat,k,c));
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(saved);}
                }
            }
            System.out.println("PASS native ElementalStrike "+k+" original loot/converted owner and "+mode+" seat "+seat);
        }
    }

    public static final class ElementalWitnessSmoke {
        static boolean primary(String k){return k.endsWith("Primary");}
        static boolean miss(String k){return k.endsWith("Miss");}
        static boolean eld(String k){return k.startsWith("Eldritch");}
        static boolean dazzling(String k){return k.startsWith("Dazzling");}
        static String enchant(String k){return eld(k)?"Eldritch":dazzling(k)?"Dazzling":"Annoying";}
        public static long state(String k){return miss(k)?ElementalBasicCurseSmoke.MISS_STATE:"AnnoyingPrimary".equals(k)?314159265L:0L;}
        static Buff status(Char ch,String k){return ch==null?null:eld(k)?ch.buff(Terror.class):dazzling(k)?ch.buff(Blindness.class):ch.buff(Amok.class);}
        static int source(Char ch,String k){Buff b=status(ch,k);return b instanceof Terror?((Terror)b).object:0;}
        static float remaining(Char ch,String k){Buff b=status(ch,k);return b==null?0:b.cooldown();}
        static void fov(CoopGeneratedRun r,Char c){c.fieldOfView=new boolean[r.floor.length()];r.floor.updateFieldOfView(c,c.fieldOfView);}
        public static int fixture(CoopGeneratedRun r,int seat,String k){
            ElementalStrikeSmoke.prepare(r,seat,enchant(k));
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];rapier(h).level(5);
            RingOfFuror speed=new RingOfFuror();speed.level(3);speed.identify();check(speed.collect(h.belongings.backpack),"actual Furor");
            CoopEquipmentSmoke.equip(r,h,speed,CoopEquipment.RING);
            int c=ElementalStrikeSmoke.geometry(r,seat,k,false);
            // The native primary witness is behind the caster, outside the
            // cone, but sees the adjacent primary attack using real level FOV.
            if(primary(k)){
                ElementalStrikeSmoke.rat(c-1);
                Rat witness=ElementalStrikeSmoke.rat(c-3);
                check(!ElementalFlameSmoke.cone(h,c-1).cells.contains(witness.pos),"real outside cone witness");
                int count=3;
                for(int e:ElementalFlameSmoke.cone(h,c-1).cells){
                    if(count>=10)break;if(r.floor.insideMap(e)&&r.floor.passable[e]&&!r.floor.pit[e]&&Actor.findChar(e)==null
                            &&r.floor.traps.get(e)==null&&r.floor.getTransition(e)==null){ElementalStrikeSmoke.rat(e);count++;}
                }
                check(count==10,"actual original Directed Power cone");
            }
            ready(r,h);float due=Math.max(0,h.cooldown());Actor.rebaseCoopActor(p,due+.125f);
            for(Char mob:Actor.chars())if(mob instanceof Rat){Actor.rebaseCoopActor(mob,due+30f+mob.pos%3);fov(r,mob);}
            r.party.refreshVision();
            if(primary(k))check(Actor.findChar(c-3).fieldOfView[c-1],"actual outside witness sees physical target");
            com.watabou.utils.Random.restoreCoopBase(state(k));
            return c;
        }

        static void preflight(CoopGeneratedRun r,int seat,String k,int c){
            if(!primary(k))return;
            Hero h=r.party.heroes()[seat];int cell=c-3+r.floor.width();
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic witness=
                    new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic();
            witness.pos=cell;witness.HP=witness.HT=50;witness.alignment=Char.Alignment.ENEMY;witness.state=witness.WANDERING;
            check(Actor.findChar(cell)==null&&!ElementalFlameSmoke.cone(h,c-1).cells.contains(cell),"unsafe special witness strictly outside cone");
            r.floor.mobs.add(witness);Actor.add(witness);Actor.rebaseCoopActor(witness,Math.max(0,h.cooldown())+60f);fov(r,witness);
            check(witness.fieldOfView[c-1],"actual special witness sees the primary");
            // Reconcile the actual world-mode change caused by adding an
            // enemy fixture before submitting the next physical intent.
            check(r.driver.advanceOne()==CoopFloorDriver.Result.NEED_INPUT,"actual synchronized world boundary after special witness");
            ready(r,h);float charge=ElementalStrikeSmoke.armor(h).charge,clock=ElementalStrikeSmoke.deadline(h);
            try{CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);}
            finally{r.floor.mobs.remove(witness);Actor.remove(witness);r.party.refreshVision();
                check(r.driver.advanceOne()==CoopFloorDriver.Result.NEED_INPUT,"actual synchronized boundary after witness removed");
            }
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.armor(h).charge,charge,"unsafe primary special witness rejected without spending");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),clock,"unsafe special witness no action time");
        }
        public static float delay(CoopGeneratedRun r,int seat){return r.party.heroes()[seat].attackDelay();}
        static boolean cast(CoopGeneratedRun r,int seat,String k,int c,boolean consent){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ready(r,h);
            Char a=Actor.findChar(c),b=Actor.findChar(c+1),main=Actor.findChar(c-1),witness=Actor.findChar(c-3);
            int hHP=h.HP,pHP=p.HP,mHP=main==null?0:main.HP;
            float own=ElementalStrikeSmoke.deadline(h),peer=ElementalStrikeSmoke.deadline(p),charge=ElementalStrikeSmoke.armor(h).charge,delay=h.attackDelay();
            long peerSpend=p.actionSpendCount();
            com.watabou.utils.Random.restoreCoopBase(state(k));
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,true);
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.armor(h).charge,charge-25f,"original charge");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),own+delay,"actual fractional time");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(p),peer,"actual independent peer deadline");
            check(h.HP==hHP&&p.HP==pHP&&p.actionSpendCount()==peerSpend,"native status only, no peer time");
            if(!consent)check(status(p,k)==null,"default peer protected");
            if(miss(k))check(status(a,k)==null&&status(b,k)==null,"two actual failed native chance rolls");
            else if(!primary(k)&&!consent){
                check(status(a,k)!=null,"actual native secondary effect");
                if(eld(k))check(source(a,k)==h.id()&&source(b,k)==h.id()&&remaining(a,k)==19f,"actual 19 tick native fear owner");
            }
            if(primary(k)){
                check(main!=null&&main.HP<mHP,"actual primary physical hit");
                if(eld(k))check(status(witness,k)!=null&&source(witness,k)==h.id()&&((Rat)witness).state==((Rat)witness).FLEEING,
                        "native owner-bound fear extends to actual outside primary witness");
                else if(dazzling(k))check(status(witness,k)!=null&&status(h,k)!=null&&remaining(h,k)==Blindness.DURATION,
                        "native primary self blindness and actual outside witness");
                else check(((Rat)witness).state==((Rat)witness).WANDERING,
                        "native primary annoyance beckons actual outside witness toward caster");
            }
            if(eld(k)&&status(p,k)!=null)check(source(p,k)==h.id(),"actual consented fear references true caster");
            return status(p,k)!=null;
        }
        static Bundle proof(CoopGeneratedRun r,int seat,String k,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Bundle b=new Bundle();b.put("c",c);Char[] chars={h,p,Actor.findChar(c),Actor.findChar(c+1),Actor.findChar(c-1),Actor.findChar(c-3)};
            for(int i=0;i<chars.length;i++){Char ch=chars[i];b.put("src"+i,source(ch,k));b.put("duration"+i,remaining(ch,k));b.put("state"+i,ch instanceof Rat?((Rat)ch).state==((Rat)ch).WANDERING: false);}
            b.put("charge",ElementalStrikeSmoke.armor(h).charge);b.put("own",ElementalStrikeSmoke.deadline(h));b.put("peer",ElementalStrikeSmoke.deadline(p));return b;
        }
        static void verify(CoopGeneratedRun r,int seat,String k,Bundle b){
            Bundle a=proof(r,seat,k,b.getInt("c"));for(int i=0;i<6;i++){
                check(a.getInt("src"+i)==b.getInt("src"+i)&&a.getBoolean("state"+i)==b.getBoolean("state"+i),"actual witness source/AI persistence");
                ElementalBasicCurseSmoke.close(a.getFloat("duration"+i),b.getFloat("duration"+i),"actual status duration persistence");
            }
            for(String key:new String[]{"charge","own","peer"})ElementalBasicCurseSmoke.close(a.getFloat(key),b.getFloat(key),key);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-witness-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                    Bundle root=store.read();try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        ElementalFatalSmoke.connect(r);Bundle b=root.getBundle("witness");verify(r,seat,k,b);
                        if(!primary(k)&&!miss(k)){
                            CoopWandAreaSmoke.allowFriendlyFire(r);boolean hit=false;
                            for(int i=0;!hit&&i<3;i++)hit=cast(r,seat,k,b.getInt("c"),true);
                            check(hit,"actual explicit consent status");
                        }
                        Bundle saved=r.checkpoint();saved.put("witness",proof(r,seat,k,b.getInt("c")));
                        try(CoopRoomStore s=new CoopRoomStore(Paths.get(path+"-after"))){s.write(saved);}
                    }
                }
            }else if("after".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+"-after"));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    ElementalFatalSmoke.connect(r);verify(r,seat,k,store.read().getBundle("witness"));
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,
                        seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,k);preflight(r,seat,k,c);cast(r,seat,k,c,false);
                    Bundle saved=r.checkpoint();saved.put("witness",proof(r,seat,k,c));
                    try(CoopRoomStore s=new CoopRoomStore(Paths.get(path))){s.write(saved);}
                }
            }
            System.out.println("PASS native ElementalStrike "+k+" actual original witness domain/owner and "+mode+" seat "+seat);
        }
    }

    public static final class ElementalExplosiveSmoke {
        public static boolean primary(String k){return k.endsWith("Primary");}
        public static boolean miss(String k){return k.endsWith("Miss");}
        public static boolean consent(String k){return k.endsWith("Peer");}
        public static boolean unsafe(String k){return k.endsWith("Unsafe");}
        public static long state(String k){return miss(k)?ElementalBasicCurseSmoke.MISS_STATE:0L;}
        static int fuse(Hero h){
            Bundle b=new Bundle();rapier(h).enchantment.storeInBundle(b);return b.getInt("durability");
        }
        public static int fixture(CoopGeneratedRun r,int seat,String k){
            ElementalStrikeSmoke.prepare(r,seat,"Explosive");Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            rapier(h).level(5);
            RingOfFuror speed=new RingOfFuror();speed.level(3);speed.identify();check(speed.collect(h.belongings.backpack),"actual Furor");
            CoopEquipmentSmoke.equip(r,h,speed,CoopEquipment.RING);
            int c=ElementalStrikeSmoke.geometry(r,seat,k,false);
            // The original ConjuredBomb can choose either rat (or consented
            // peer); their real blast regions overlap this physical heap.
            Level.set(c+1,Terrain.HIGH_GRASS);
            r.floor.drop(new Gold(7),c+1);
            r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger(),c+1);
            if(primary(k)){
                ElementalStrikeSmoke.rat(c-1);
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive curse=
                        new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive();
                Bundle low=new Bundle();low.put("durability",1);low.put("coopExactFuse",true);
                curse.restoreFromBundle(low);rapier(h).enchant(curse);
                check(fuse(h)==1,"actual native near-discharge fuse diagnostic, not public hidden value");
            }
            ready(r,h);float due=Math.max(0,h.cooldown());Actor.rebaseCoopActor(p,due+.125f);
            for(Char mob:Actor.chars())if(mob instanceof Rat)Actor.rebaseCoopActor(mob,due+30f+mob.pos%3);
            if(unsafe(k))r.floor.setTrap(new com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap(),c+1);
            r.party.refreshVision();com.watabou.utils.Random.restoreCoopBase(state(k));return c;
        }
        static void preflight(CoopGeneratedRun r,int seat,int c){
            Hero h=r.party.heroes()[seat];int prior=fuse(h);float charge=ElementalStrikeSmoke.armor(h).charge,clock=ElementalStrikeSmoke.deadline(h);
            long rng=com.watabou.utils.Random.coopBaseState(),spends=h.actionSpendCount();
            Item[] volatileItems={new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing(),new com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb()};
            for(Item item:volatileItems){
                Heap heap=r.floor.drop(item,c+1);
                try{
                    CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);
                    check(heap.items.contains(item),"unreviewed bottle/chain bomb keeps exact physical custody");
                }finally{heap.remove(item);}
            }
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap trap=
                    new com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap();
            r.floor.setTrap(trap,c+1);
            boolean visible=trap.visible;
            try{
                CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);
                check(r.floor.traps.get(c+1)==trap&&trap.active&&trap.visible==visible
                        &&r.floor.map[c+1]==Terrain.HIGH_GRASS,"unsafe destructible terrain keeps exact trap visibility");
            }finally{r.floor.traps.remove(c+1);}
            check(fuse(h)==prior&&ElementalStrikeSmoke.armor(h).charge==charge&&h.actionSpendCount()==spends
                    &&com.watabou.utils.Random.coopBaseState()==rng&&Actor.findChar(c).HP==500,
                    "unsafe possible explosion rejected before curse fuse, charge, RNG or damage");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),clock,"unsafe explosion no actor time");
        }
        static boolean heapHas(CoopGeneratedRun r,int cell,Class<?> type){
            Heap heap=r.floor.heaps.get(cell);if(heap==null)return false;
            for(Item item:heap.items)if(item.getClass()==type)return true;return false;
        }
        static Bundle cast(CoopGeneratedRun r,int seat,String k,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ready(r,h);
            Char a=Actor.findChar(c),b=Actor.findChar(c+1),m=Actor.findChar(c-1);
            int hp=h.HP,peerHP=p.HP,startFuse=fuse(h);
            long dealt=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt,
                    self=r.party.combatStats().run(seat).otherLoss,pLoss=r.party.combatStats().run(1-seat).otherLoss,pSpend=p.actionSpendCount();
            float own=ElementalStrikeSmoke.deadline(h),peer=ElementalStrikeSmoke.deadline(p),delay=h.attackDelay();
            if(consent(k))CoopWandAreaSmoke.allowFriendlyFire(r);
            com.watabou.utils.Random.restoreCoopBase(state(k));
            long beforeRng=com.watabou.utils.Random.coopBaseState();
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,!unsafe(k));
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.armor(h).charge,unsafe(k)?100f:75f,"actual native charge or atomic rejection");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),own+(unsafe(k)?0:delay),"actual native owner time");
            if(unsafe(k))check(com.watabou.utils.Random.coopBaseState()==beforeRng
                    &&r.floor.traps.get(c+1)!=null&&r.floor.traps.get(c+1).active,"unsafe actual cast preserves RNG and active trap");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(p),peer,"actual independent peer deadline");
            check(p.actionSpendCount()==pSpend,"no peer action spending");
            if(miss(k)||unsafe(k)){
                check(a.HP==500&&b.HP==500&&h.HP==hp&&p.HP==peerHP&&fuse(h)==startFuse,
                        "actual failed original random explosion");
                check(heapHas(r,c+1,Gold.class)&&r.floor.map[c+1]==Terrain.HIGH_GRASS,"actual native missed terrain and heap");
            }else if(primary(k)){
                check(m!=null&&m.HP<500&&h.HP<hp&&fuse(h)==100,"actual primary native fuse discharged and damaged its real self");
                check(r.party.combatStats().run(seat).otherLoss-self==hp-h.HP,"native self injury excluded from output");
            }else{
                check(a.HP<500&&b.HP<500&&fuse(h)==startFuse,"one conjured blast, no fictitious physical fuse debit");
                check(!heapHas(r,c+1,Gold.class)&&r.floor.map[c+1]!=Terrain.HIGH_GRASS,
                        "native terrain destruction and physical non-upgradable heap loss");
            }
            if(!consent(k))check(p.HP==peerHP,"default protects peer even within native blast radius");
            else check(p.HP<peerHP&&r.party.combatStats().run(1-seat).otherLoss-pLoss==peerHP-p.HP,"actual bilateral native blast injury");
            check(heapHas(r,c+1,com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger.class),
                    "native upgradable equipment survives actual blast");
            long losses=500-a.HP+500-b.HP+(m==null?0:500-m.HP);
            check(r.party.combatStats().run(seat).dealt-dealt==losses&&r.party.combatStats().run(1-seat).dealt==other,
                    "actual enemy damage only credited true caster");
            Bundle ids=new Bundle();ids.put("ids",new int[]{a.id(),b.id(),m==null?0:m.id()});ids.put("c",c);
            Bundle proof=proof(r,seat,ids);proof.put("fuse",fuse(h));proof.put("hHp",h.HP);
            proof.put("terrain",r.floor.map[c+1]);proof.put("gold",heapHas(r,c+1,Gold.class));proof.put("self",r.party.combatStats().run(seat).otherLoss);
            proof.put("trap",r.floor.traps.get(c+1)!=null&&r.floor.traps.get(c+1).active);
            return proof;
        }
        public static float delay(CoopGeneratedRun r,int seat){return r.party.heroes()[seat].attackDelay();}
        static Bundle proof(CoopGeneratedRun r,int seat,Bundle ids){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Bundle b=new Bundle();
            int[] actors=ids.getIntArray("ids");b.put("ids",actors);b.put("c",ids.getInt("c"));
            for(int i=0;i<actors.length;i++)if(actors[i]>0){
                Char ch=(Char)Actor.findById(actors[i]);check(ch!=null,"actual blast actor survives");
                b.put("pos"+i,ch.pos);b.put("hp"+i,ch.HP);b.put("hunt"+i,ch instanceof Rat&&((Rat)ch).state==((Rat)ch).HUNTING);
                Buff par=ch.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class);
                b.put("par"+i,par==null?0:par.cooldown());
            }
            b.put("peerPos",p.pos);b.put("peerHp",p.HP);b.put("charge",ElementalStrikeSmoke.armor(h).charge);
            b.put("own",ElementalStrikeSmoke.deadline(h));b.put("peer",ElementalStrikeSmoke.deadline(p));
            b.put("ownerDealt",r.party.combatStats().run(seat).dealt);b.put("peerDealt",r.party.combatStats().run(1-seat).dealt);
            return b;
        }
        static void verifyProof(CoopGeneratedRun r,int seat,Bundle saved){
            Bundle now=proof(r,seat,saved);
            int[] ids=saved.getIntArray("ids");for(int i=0;i<ids.length;i++)if(ids[i]>0){
                check(now.getInt("pos"+i)==saved.getInt("pos"+i)&&now.getInt("hp"+i)==saved.getInt("hp"+i)
                        &&now.getBoolean("hunt"+i)==saved.getBoolean("hunt"+i),"actual native blast actor persistence");
                ElementalBasicCurseSmoke.close(now.getFloat("par"+i),saved.getFloat("par"+i),"native collision paralysis persistence");
            }
            check(now.getInt("peerPos")==saved.getInt("peerPos")&&now.getInt("peerHp")==saved.getInt("peerHp")
                    &&now.getLong("ownerDealt")==saved.getLong("ownerDealt")&&now.getLong("peerDealt")==saved.getLong("peerDealt"),"peer and actual damage counter persistence");
            for(String key:new String[]{"charge","own","peer"})ElementalBasicCurseSmoke.close(now.getFloat(key),saved.getFloat(key),key);
        }
        static void verify(CoopGeneratedRun r,int seat,Bundle b){
            verifyProof(r,seat,b);
            Hero h=r.party.heroes()[seat];int c=b.getInt("c");
            check(fuse(h)==b.getInt("fuse")&&h.HP==b.getInt("hHp")&&r.floor.map[c+1]==b.getInt("terrain")
                    &&heapHas(r,c+1,Gold.class)==b.getBoolean("gold")
                    &&(r.floor.traps.get(c+1)!=null&&r.floor.traps.get(c+1).active)==b.getBoolean("trap")
                    &&heapHas(r,c+1,com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger.class)
                    &&r.party.combatStats().run(seat).otherLoss==b.getLong("self"),"actual fuse/terrain/heap/self injury persistence");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-explosive-"),"0.3.2fix1",1006);
            if("read".equals(mode)||"after".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+("after".equals(mode)?"-after":"")));
                    CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    ElementalFatalSmoke.connect(r);Bundle b=store.read().getBundle("explosive");verify(r,seat,b);
                    if("read".equals(mode)){
                        Bundle root=r.checkpoint();root.put("explosive",b);
                        try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-after"))){out.write(root);}
                    }
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,
                        seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,k);if(!unsafe(k))preflight(r,seat,c);Bundle proof=cast(r,seat,k,c);
                    Bundle root=r.checkpoint();root.put("explosive",proof);
                    try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(root);}
                }
            }
            System.out.println("PASS native ElementalStrike "+k+" actual bomb/fuse and "+mode+" seat "+seat);
        }
    }
    public static final class ElementalDisplacementSmoke {
        static boolean primary(String k){return k.endsWith("Primary");}
        static boolean miss(String k){return k.endsWith("Miss");}
        static boolean blocked(String k){return k.endsWith("Blocked");}
        static int hiddenLandings(CoopGeneratedRun r){
            int count=0;
            for(int cell=0;cell<r.floor.length();cell++){
                com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap trap=r.floor.traps.get(cell);
                if(trap!=null&&trap.active&&!trap.visible&&r.floor.hiddenTrapAt(cell))count++;
            }
            return count;
        }
        public static boolean consent(String k){return k.endsWith("Peer");}
        public static long state(String k){return miss(k)?ElementalBasicCurseSmoke.MISS_STATE:0L;}
        public static float delay(CoopGeneratedRun r,int seat){return r.party.heroes()[seat].attackDelay();}
        public static int fixture(CoopGeneratedRun r,int seat,String k){
            ElementalStrikeSmoke.prepare(r,seat,"Displacing");
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];rapier(h).level(5);
            RingOfFuror speed=new RingOfFuror();speed.level(3);speed.identify();check(speed.collect(h.belongings.backpack),"actual Furor");
            CoopEquipmentSmoke.equip(r,h,speed,CoopEquipment.RING);
            if(primary(k)){
                com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana rune=
                        new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana();
                rune.level(20);rune.identify();check(rune.collect(h.belongings.backpack),"actual Arcana diagnostic magnitude");
                CoopEquipmentSmoke.equip(r,h,rune,CoopEquipment.MISC);
            }
            int c=ElementalStrikeSmoke.geometry(r,seat,k,false),w=r.floor.width();
            Rat a=(Rat)Actor.findChar(c),b=(Rat)Actor.findChar(c+1);
            // Two real eligible cone victims, not a synthetic direct curse invocation.
            a.pos=c-w;
            Level.set(c+3-2*w,Terrain.WALL);
            Level.set(c+3+2*w,Terrain.WALL);
            a.state=a.HUNTING;b.state=b.HUNTING;
            if(primary(k)){Rat m=ElementalStrikeSmoke.rat(c-1);m.state=m.HUNTING;}
            if(blocked(k)){
                // Fill every otherwise valid vacant destination with a genuine
                // concealed trap. Native casts may spend time/charge and roll,
                // but a successful proc must not invent an unsafe landing.
                for(int i=0;i<r.floor.length();i++){
                    int terrain=r.floor.map[i];
                    if(!r.floor.insideMap(i)||!r.floor.passable[i]||Actor.findChar(i)!=null
                            ||r.floor.getTransition(i)!=null||r.floor.traps.get(i)!=null
                            ||(terrain!=Terrain.EMPTY&&terrain!=Terrain.EMPTY_DECO&&terrain!=Terrain.GRASS&&terrain!=Terrain.EMBERS))continue;
                    r.floor.setTrap(new com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap().hide(),i);
                    Level.set(i,Terrain.SECRET_TRAP);
                }
                check(hiddenLandings(r)>10,"real concealed unsafe landing domain");
                r.party.refreshVision();
                check(r.driver.advanceOne()==CoopFloorDriver.Result.NEED_INPUT,"real world boundary after unsafe destinations");
            }
            ready(r,h);float due=Math.max(0,h.cooldown());Actor.rebaseCoopActor(p,due+.125f);
            for(Char mob:Actor.chars())if(mob instanceof Rat){Actor.rebaseCoopActor(mob,due+30f+mob.pos%3);ElementalWitnessSmoke.fov(r,mob);}
            r.party.refreshVision();check(ElementalFlameSmoke.cone(h,c-1).cells.contains(a.pos)&&
                    ElementalFlameSmoke.cone(h,c-1).cells.contains(p.pos),"actual cone fixture");
            com.watabou.utils.Random.restoreCoopBase(state(k));return c;
        }
        static Bundle cast(CoopGeneratedRun r,int seat,String k,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ready(r,h);int w=r.floor.width();
            Char a=Actor.findChar(c-w),b=Actor.findChar(c+1),main=Actor.findChar(c-1);
            int aPos=a.pos,bPos=b.pos,pPos=p.pos,hidden=hiddenLandings(r);
            int primaryHp=main==null?0:main.HP;
            float own=ElementalStrikeSmoke.deadline(h),peer=ElementalStrikeSmoke.deadline(p),charge=ElementalStrikeSmoke.armor(h).charge,delay=h.attackDelay();
            long peerSpend=p.actionSpendCount(),dealt=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            if(consent(k))CoopWandAreaSmoke.allowFriendlyFire(r);
            com.watabou.utils.Random.restoreCoopBase(state(k));
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,true);
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.armor(h).charge,charge-25f,"actual original charge");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),own+delay,"actual native duration");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(p),peer,"independent peer duration");
            check(p.actionSpendCount()==peerSpend&&h.pos==c-2,"no borrowed time or moved caster");
            if(!consent(k))check(p.pos==pPos&&p.HP==100,"default peer protection");
            else check(p.pos!=pPos&&p.HP==100,"explicit bilateral consent moves actual peer without injury");
            if(miss(k)||blocked(k)){
                check(a.pos==aPos&&b.pos==bPos&&a.HP==500&&b.HP==500,"actual miss or no safe landing");
                check(((Rat)a).state==((Rat)a).HUNTING&&((Rat)b).state==((Rat)b).HUNTING,"no fictitious hunt-state clearing without move");
                if(blocked(k))check(hidden>10&&hiddenLandings(r)==hidden,"all real concealed traps still active and hidden after failed landing");
            }
            else {
                check(b.pos!=bPos,"actual secondary displacement");
                check(a.HP==500&&b.HP==500&&((Rat)b).state==((Rat)b).WANDERING,"native teleport has no fabricated hit and clears hunt");
                for(Char moved:new Char[]{a,b,p})if(moved.pos!=(moved==a?aPos:moved==b?bPos:pPos))
                    check(r.floor.traps.get(moved.pos)==null&&r.floor.plants.get(moved.pos)==null
                            &&r.floor.getTransition(moved.pos)==null&&!r.floor.pit[moved.pos]&&!r.floor.secret[moved.pos],
                            "actual safe random landing");
            }
            if(primary(k)){
                check(main!=null&&main.pos!=c-1&&main.HP<500,"actual primary native proc moved and physical hit");
            }
            check(r.party.combatStats().run(seat).dealt-dealt==(main==null?0:primaryHp-main.HP)
                    &&r.party.combatStats().run(1-seat).dealt==other,"only actual primary physical hit credited, no fabricated displacement damage");
            Bundle ids=new Bundle();ids.put("c",c);ids.put("ids",new int[]{a.id(),b.id(),main==null?0:main.id()});
            return proof(r,seat,ids);
        }
        static Bundle proof(CoopGeneratedRun r,int seat,Bundle ids){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Bundle b=new Bundle();
            int[] actors=ids.getIntArray("ids");b.put("ids",actors);b.put("c",ids.getInt("c"));
            for(int i=0;i<actors.length;i++)if(actors[i]>0){
                Char ch=(Char)Actor.findById(actors[i]);check(ch!=null,"actual displaced actor survives");
                b.put("pos"+i,ch.pos);b.put("hp"+i,ch.HP);b.put("hunt"+i,ch instanceof Rat&&((Rat)ch).state==((Rat)ch).HUNTING);
                Buff par=ch.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class);
                b.put("par"+i,par==null?0:par.cooldown());
            }
            b.put("hiddenLandings",hiddenLandings(r));
            b.put("peerPos",p.pos);b.put("peerHp",p.HP);b.put("charge",ElementalStrikeSmoke.armor(h).charge);
            b.put("own",ElementalStrikeSmoke.deadline(h));b.put("peer",ElementalStrikeSmoke.deadline(p));
            b.put("ownerDealt",r.party.combatStats().run(seat).dealt);b.put("peerDealt",r.party.combatStats().run(1-seat).dealt);
            return b;
        }
        static void verify(CoopGeneratedRun r,int seat,Bundle saved){
            Bundle now=proof(r,seat,saved);
            int[] ids=saved.getIntArray("ids");for(int i=0;i<ids.length;i++)if(ids[i]>0){
                check(now.getInt("pos"+i)==saved.getInt("pos"+i)&&now.getInt("hp"+i)==saved.getInt("hp"+i)
                        &&now.getBoolean("hunt"+i)==saved.getBoolean("hunt"+i),"actual native moved actor persistence");
                ElementalBasicCurseSmoke.close(now.getFloat("par"+i),saved.getFloat("par"+i),"native collision paralysis persistence");
            }
            check(now.getInt("hiddenLandings")==saved.getInt("hiddenLandings"),"actual concealed landing hazard persistence");
            check(now.getInt("peerPos")==saved.getInt("peerPos")&&now.getInt("peerHp")==saved.getInt("peerHp")
                    &&now.getLong("ownerDealt")==saved.getLong("ownerDealt")&&now.getLong("peerDealt")==saved.getLong("peerDealt"),"peer and actual damage counter persistence");
            for(String key:new String[]{"charge","own","peer"})ElementalBasicCurseSmoke.close(now.getFloat(key),saved.getFloat(key),key);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-displacement-"),"0.3.2fix1",1006);
            if("read".equals(mode)||"after".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+("after".equals(mode)?"-after":"")));
                    CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    ElementalFatalSmoke.connect(r);Bundle b=store.read().getBundle("displacement");verify(r,seat,b);
                    if("read".equals(mode)){
                        Bundle root=r.checkpoint();root.put("displacement",proof(r,seat,b));
                        try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-after"))){out.write(root);}
                    }
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,
                        seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,k);Bundle proof=cast(r,seat,k,c);
                    Bundle root=r.checkpoint();root.put("displacement",proof);
                    try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(root);}
                }
            }
            System.out.println("PASS native ElementalStrike "+k+" original teleport and "+mode+" seat "+seat);
        }
    }

    public static final class ElementalSweepingSmoke {
        public static boolean primary(String k){return !k.equals("Sweeping");}
        public static boolean kill(String k){return k.contains("Kill");}
        static boolean unsafe(String k){return k.endsWith("Unsafe");}
        public static boolean consent(String k){return k.endsWith("Peer");}
        static float boost(Hero h){
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike.DirectedPowerTracker t=
                    h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike.DirectedPowerTracker.class);
            return t==null?-1f:t.enchBoost;
        }
        public static int fixture(CoopGeneratedRun r,int seat,String k){
            ElementalStrikeSmoke.prepare(r,seat,"Sweeping");Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            rapier(h).level(5);
            RingOfFuror speed=new RingOfFuror();speed.level(3);speed.identify();check(speed.collect(h.belongings.backpack),"actual Furor");
            CoopEquipmentSmoke.equip(r,h,speed,CoopEquipment.RING);
            int c=ElementalStrikeSmoke.geometry(r,seat,k,false);
            Char b=Actor.findChar(c+1);b.pos=c+3;
            Rat witness=ElementalStrikeSmoke.rat(c-3);
            if(primary(k)){Rat m=ElementalStrikeSmoke.rat(c-1);if(kill(k))m.HP=1;}
            if(kill(k))ElementalStrikeSmoke.armor(h).charge=25f;
            ready(r,h);float due=Math.max(0,h.cooldown());Actor.rebaseCoopActor(p,due+.125f);
            for(Char mob:Actor.chars())if(mob instanceof Rat){Actor.rebaseCoopActor(mob,due+30f+mob.pos%3);ElementalWitnessSmoke.fov(r,mob);}
            r.party.refreshVision();check(ElementalFlameSmoke.cone(h,c-1).cells.contains(b.pos)
                    &&!ElementalFlameSmoke.cone(h,c-1).cells.contains(witness.pos),"actual native far cone and outside primary sweep witness");
            if(unsafe(k))addUnsafeSpecial(r,h,c);
            com.watabou.utils.Random.restoreCoopBase(0L);return c;
        }
        static Char addUnsafeSpecial(CoopGeneratedRun r,Hero h,int c){
            int cell=c-3+r.floor.width();
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic special=
                    new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic();
            special.pos=cell;special.HP=special.HT=50;special.alignment=Char.Alignment.ENEMY;special.state=special.WANDERING;
            check(!ElementalFlameSmoke.cone(h,c-1).cells.contains(cell),"actual special outside the cone");
            r.floor.mobs.add(special);Actor.add(special);Actor.rebaseCoopActor(special,Math.max(0,h.cooldown())+60f);
            r.party.refreshVision();check(r.driver.advanceOne()==CoopFloorDriver.Result.NEED_INPUT,"actual world boundary after special witness added");
            return special;
        }
        static void preflight(CoopGeneratedRun r,int seat,String k,int c){
            if(!primary(k)||unsafe(k))return;
            Hero h=r.party.heroes()[seat];Char special=addUnsafeSpecial(r,h,c);
            ready(r,h);float charge=ElementalStrikeSmoke.armor(h).charge,clock=ElementalStrikeSmoke.deadline(h);
            long rng=com.watabou.utils.Random.coopBaseState(),spends=h.actionSpendCount();
            try{CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);}
            finally{
                r.floor.mobs.remove(special);Actor.remove(special);r.party.refreshVision();
                check(r.driver.advanceOne()==CoopFloorDriver.Result.NEED_INPUT,"actual world boundary after special witness removed");
            }
            check(ElementalStrikeSmoke.armor(h).charge==charge&&h.actionSpendCount()==spends
                    &&com.watabou.utils.Random.coopBaseState()==rng&&special.HP==50,
                    "outside primary sweep safety preflight no charge, time, RNG or damage");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),clock,"unsafe outside primary witness no action time");
        }
        static Bundle cast(CoopGeneratedRun r,int seat,String k,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ready(r,h);
            Char a=Actor.findChar(c),b=Actor.findChar(c+3),w=Actor.findChar(c-3),m=Actor.findChar(c-1);
            int mainHp=m==null?0:m.HP,pHP=p.HP;
            float own=ElementalStrikeSmoke.deadline(h),peer=ElementalStrikeSmoke.deadline(p),charge=ElementalStrikeSmoke.armor(h).charge,delay=h.attackDelay();
            long pSpend=p.actionSpendCount(),dealt=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            if(unsafe(k)){
                Char special=Actor.findChar(c-3+r.floor.width());
                check(special instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic,"real outside-cone enemy");
                long rng=com.watabou.utils.Random.coopBaseState(),spend=h.actionSpendCount();
                CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);
                check(special.HP==50&&a.HP==500&&b.HP==500&&w.HP==500&&m.HP==mainHp&&p.HP==pHP
                        &&h.actionSpendCount()==spend&&p.actionSpendCount()==pSpend&&h.invisible>0&&p.invisible>0
                        &&r.party.combatStats().run(seat).dealt==dealt&&r.party.combatStats().run(1-seat).dealt==other
                        &&com.watabou.utils.Random.coopBaseState()==rng,"unsafe primary rejected before native combat or RNG");
                ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.armor(h).charge,charge,"unsafe no charge");
                ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),own,"unsafe no actor time");
                ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(p),peer,"unsafe no peer time");
                Bundle ids=new Bundle();ids.put("ids",new int[]{a.id(),b.id(),w.id(),special.id()});ids.put("c",c);
                Bundle proof=ElementalDisplacementSmoke.proof(r,seat,ids);
                proof.put("mainId",m.id());proof.put("mainHp",m.HP);proof.put("mainAlive",true);proof.put("boost",boost(h));return proof;
            }
            if(consent(k))CoopWandAreaSmoke.allowFriendlyFire(r);
            java.util.HashMap<Char,Integer> expect=new java.util.HashMap<>();
            if(!primary(k)){
                com.watabou.utils.Random.restoreCoopBase(0L);
                for(Char ch:Actor.chars())if(ch.alignment==Char.Alignment.ENEMY&&ElementalFlameSmoke.cone(h,c-1).cells.contains(ch.pos))
                    expect.put(ch,Math.round((1f+.30f*h.pointsInTalent(Talent.STRIKING_FORCE))*Hero.heroDamageIntRange(h,6,12)));
            }
            com.watabou.utils.Random.restoreCoopBase(0L);
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,true);
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.armor(h).charge,charge-25f,"one original charge even for native replay at exact remaining charge");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),own+delay,"one actual attack delay after all native cones");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(p),peer,"peer independent deadline");
            check(p.actionSpendCount()==pSpend&&h.invisible==0&&p.invisible>0,"personal native visibility/time");
            if(!consent(k))check(p.HP==pHP,"default peer protection");else check(p.HP<pHP,"actual consented native cone damage");
            if(!primary(k)){
                for(Char victim:expect.keySet())check(500-victim.HP==expect.get(victim),"exact original area RNG roll");
                check(w.HP==500,"no fictitious outside attack on area-only cast");
            }else{
                check(w.HP<500,"actual original primary weapon sweep hits outside cone");
                if(kill(k)){
                    check(!m.isAlive()&&b.HP<477,"actual second native cone after a physical primary kill, even with only one cost");
                    ElementalBasicCurseSmoke.close(boost(h),1.8f,"original second cone reinitializes Directed Power after the first native proc");
                }else{
                    check(m.HP<mainHp&&m.isAlive()&&b.HP>=477&&b.HP<500,"no replay without primary kill");
                    check(boost(h)<0,"original primary native sweep consumed Directed Power");
                }
            }
            long enemyLoss=500-a.HP+500-b.HP+500-w.HP+(m==null?0:mainHp-Math.max(0,m.HP));
            check(r.party.combatStats().run(seat).dealt-dealt==enemyLoss&&r.party.combatStats().run(1-seat).dealt==other,"both native cone losses credited only true caster");
            Bundle ids=new Bundle();ids.put("ids",new int[]{a.id(),b.id(),w.id()});ids.put("c",c);
            Bundle proof=ElementalDisplacementSmoke.proof(r,seat,ids);
            proof.put("mainId",m==null?0:m.id());proof.put("mainHp",m==null?0:m.HP);proof.put("mainAlive",m!=null&&m.isAlive());proof.put("boost",boost(h));return proof;
        }
        static void verify(CoopGeneratedRun r,int seat,Bundle b){
            ElementalDisplacementSmoke.verify(r,seat,b);
            Hero h=r.party.heroes()[seat];Char m=b.getInt("mainId")<=0?null:(Char)Actor.findById(b.getInt("mainId"));
            check(b.getBoolean("mainAlive")?m!=null&&m.HP==b.getInt("mainHp"):m==null||!m.isAlive(),
                    "native primary death/survival persistence");
            ElementalBasicCurseSmoke.close(boost(h),b.getFloat("boost"),"actual replay Directed Power persistence");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-sweeping-"),"0.3.2fix1",1006);
            if("read".equals(mode)||"after".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+("after".equals(mode)?"-after":"")));
                    CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    ElementalFatalSmoke.connect(r);Bundle b=store.read().getBundle("sweeping");verify(r,seat,b);
                    if("read".equals(mode)){
                        Bundle root=r.checkpoint();root.put("sweeping",b);
                        try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-after"))){out.write(root);}
                    }
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,
                        seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,k);preflight(r,seat,k,c);Bundle proof=cast(r,seat,k,c);
                    Bundle root=r.checkpoint();root.put("sweeping",proof);
                    try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(root);}
                }
            }
            System.out.println("PASS native ElementalStrike "+k+" actual sweeping reactivation and "+mode+" seat "+seat);
        }
    }

    public static final class ElementalElasticSmoke {
        static boolean primary(String k){return k.contains("Primary");}
        static boolean miss(String k){return k.endsWith("Miss");}
        static boolean unsafe(String k){return k.contains("Unsafe");}
        static int hazard(String k,int c){return k.startsWith("Pressurized")&&primary(k)?c-3:c+2;}
        public static boolean consent(String k){return k.endsWith("Peer");}
        public static long state(String k){return miss(k)?ElementalBasicCurseSmoke.MISS_STATE:0L;}
        public static float delay(CoopGeneratedRun r,int seat){return r.party.heroes()[seat].attackDelay();}
        public static int fixture(CoopGeneratedRun r,int seat,String k){
            ElementalStrikeSmoke.prepare(r,seat,k.startsWith("Pressurized")?"Pressurized":"Elastic");
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];rapier(h).level(5);
            RingOfFuror speed=new RingOfFuror();speed.level(3);speed.identify();check(speed.collect(h.belongings.backpack),"actual Furor");
            CoopEquipmentSmoke.equip(r,h,speed,CoopEquipment.RING);
            if(primary(k)){
                com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana rune=
                        new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana();
                rune.level(20);rune.identify();check(rune.collect(h.belongings.backpack),"actual Arcana diagnostic magnitude");
                CoopEquipmentSmoke.equip(r,h,rune,CoopEquipment.MISC);
            }
            int c=ElementalStrikeSmoke.geometry(r,seat,k,false),w=r.floor.width();
            Rat a=(Rat)Actor.findChar(c),b=(Rat)Actor.findChar(c+1);
            // Independent native rays; the eastern rat hits the actual wall
            // after two cells. The north-east ray hits another real wall.
            a.pos=c-w;
            if("ElasticDoor".equals(k))Level.set(c+1,Terrain.OPEN_DOOR);
            Level.set(c+3-2*w,Terrain.WALL);
            Level.set(c+3+2*w,Terrain.WALL);
            a.state=a.HUNTING;b.state=b.HUNTING;
            if(primary(k)){Rat m=ElementalStrikeSmoke.rat(c-1);m.state=m.HUNTING;}
            ready(r,h);float due=Math.max(0,h.cooldown());Actor.rebaseCoopActor(p,due+.125f);
            for(Char mob:Actor.chars())if(mob instanceof Rat){Actor.rebaseCoopActor(mob,due+30f+mob.pos%3);ElementalWitnessSmoke.fov(r,mob);}
            r.party.refreshVision();check(ElementalFlameSmoke.cone(h,c-1).cells.contains(a.pos)&&
                    ElementalFlameSmoke.cone(h,c-1).cells.contains(p.pos),"actual cone fixture");
            if(unsafe(k)){
                int cell=hazard(k,c);
                r.floor.setTrap(new com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap().hide(),cell);
                Level.set(cell,Terrain.SECRET_TRAP);r.party.refreshVision();
                check(r.floor.hiddenTrapAt(cell),"actual hidden unsafe landing");
            }
            com.watabou.utils.Random.restoreCoopBase(state(k));return c;
        }
        static void preflight(CoopGeneratedRun r,int seat,String k,int c){
            if(unsafe(k))return;
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int blocked=c+2;
            float charge=ElementalStrikeSmoke.armor(h).charge,clock=ElementalStrikeSmoke.deadline(h);
            long actions=h.actionSpendCount(),rng=com.watabou.utils.Random.coopBaseState();
            int peer=p.pos,terrain=r.floor.map[blocked];
            Level.set(blocked,Terrain.HIGH_GRASS);r.party.refreshVision();
            try{CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);}
            finally{Level.set(blocked,terrain);r.party.refreshVision();}
            Level.set(blocked,Terrain.CHASM);r.party.refreshVision();
            try{CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);}
            finally{Level.set(blocked,terrain);r.party.refreshVision();}
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap trap=r.floor.setTrap(
                    new com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap().hide(),blocked);
            Level.set(blocked,Terrain.SECRET_TRAP);r.party.refreshVision();
            try{
                CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);
                check(trap.active&&!trap.visible&&r.floor.hiddenTrapAt(blocked),"unsafe hidden landing remains hidden and untriggered");
            }finally{r.floor.traps.remove(blocked);Level.set(blocked,terrain);r.party.refreshVision();}
            check(ElementalStrikeSmoke.armor(h).charge==charge&&h.actionSpendCount()==actions&&p.pos==peer
                    &&Actor.findChar(c+1).HP==500&&com.watabou.utils.Random.coopBaseState()==rng,
                    "unsafe native landing rejects before charge, physical hit, RNG or displacement");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),clock,"unsafe native landing no time");
        }
        static Bundle unsafeCast(CoopGeneratedRun r,int seat,String k,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ready(r,h);
            Char a=Actor.findChar(c-r.floor.width()),b=Actor.findChar(c+1),main=Actor.findChar(c-1);
            Bundle ids=new Bundle();ids.put("c",c);ids.put("ids",new int[]{a.id(),b.id(),main==null?0:main.id()});
            Bundle before=proof(r,seat,ids);int cell=hazard(k,c);
            long rng=com.watabou.utils.Random.coopBaseState(),ownSpend=h.actionSpendCount(),peerSpend=p.actionSpendCount();
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);
            verify(r,seat,before);
            check(h.actionSpendCount()==ownSpend&&p.actionSpendCount()==peerSpend&&h.invisible>0&&p.invisible>0
                    &&r.floor.hiddenTrapAt(cell)&&r.floor.traps.get(cell).active&&!r.floor.traps.get(cell).visible
                    &&com.watabou.utils.Random.coopBaseState()==rng,"atomic unsafe displacement rejection leaves actual hidden hazard, time, damage, RNG and terrain unchanged");
            return before;
        }
        static Bundle cast(CoopGeneratedRun r,int seat,String k,int c){
            if(unsafe(k))return unsafeCast(r,seat,k,c);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ready(r,h);int w=r.floor.width();
            Char a=Actor.findChar(c-w),b=Actor.findChar(c+1),main=Actor.findChar(c-1);
            int bPos=b.pos,pPos=p.pos,mainHp=main==null?0:main.HP;
            float own=ElementalStrikeSmoke.deadline(h),peer=ElementalStrikeSmoke.deadline(p),charge=ElementalStrikeSmoke.armor(h).charge,delay=h.attackDelay();
            long peerSpend=p.actionSpendCount(),dealt=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            if(consent(k))CoopWandAreaSmoke.allowFriendlyFire(r);
            com.watabou.utils.Random.restoreCoopBase(state(k));
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,true);
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.armor(h).charge,charge-25f,"actual original charge");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),own+delay,"actual native duration");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(p),peer,"independent peer duration");
            check(p.actionSpendCount()==peerSpend&&h.pos==c-2,"no borrowed time or moved caster");
            if(!consent(k))check(p.pos==pPos&&p.HP==100,"default peer protection");
            else check(p.pos!=pPos,"explicit bilateral consent moves actual peer");
            check(b.pos==c+3&&b.HP<500&&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)!=null,
                    "actual native wall collision endpoint, injury and timed paralysis");
            if("ElasticDoor".equals(k))check(r.floor.map[bPos]==Terrain.DOOR,"actual native departure closes open door");
            check(r.party.combatStats().run(seat).dealt-dealt==500-a.HP+500-b.HP+(main==null?0:mainHp-main.HP)
                    &&r.party.combatStats().run(1-seat).dealt==other,"only exact actual native enemy losses attributed to the true caster");
            if(primary(k)){
                check(main!=null&&main.pos!=c-1&&main.HP<500,"actual primary native proc moved and physical hit");
                check(main.pos==c,"native primary displacement not repeated by cone");
            }
            Bundle ids=new Bundle();ids.put("c",c);ids.put("ids",new int[]{a.id(),b.id(),main==null?0:main.id()});
            return proof(r,seat,ids);
        }
        static Bundle proof(CoopGeneratedRun r,int seat,Bundle ids){
            Bundle b=ElementalDisplacementSmoke.proof(r,seat,ids);
            Hero h=r.party.heroes()[seat];b.put("hPos",h.pos);b.put("hHp",h.HP);b.put("terrain",r.floor.map.clone());
            b.put("trap",r.floor.traps.get(ids.getInt("c")-1)!=null);return b;
        }
        static void verify(CoopGeneratedRun r,int seat,Bundle saved){
            ElementalDisplacementSmoke.verify(r,seat,saved);
            Hero h=r.party.heroes()[seat];
            check(h.pos==saved.getInt("hPos")&&h.HP==saved.getInt("hHp")
                    &&java.util.Arrays.equals(r.floor.map,saved.getIntArray("terrain")),"native collision motion/whole map persistence");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-elastic-"),"0.3.2fix1",1006);
            if("read".equals(mode)||"after".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+("after".equals(mode)?"-after":"")));
                    CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    ElementalFatalSmoke.connect(r);Bundle b=store.read().getBundle("elastic");verify(r,seat,b);
                    if("read".equals(mode)){
                        Bundle root=r.checkpoint();root.put("elastic",proof(r,seat,b));
                        try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-after"))){out.write(root);}
                    }
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,
                        seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,k);preflight(r,seat,k,c);Bundle proof=cast(r,seat,k,c);
                    Bundle root=r.checkpoint();root.put("elastic",proof);
                    try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(root);}
                }
            }
            System.out.println("PASS native ElementalStrike "+k+" original elastic displacement/collision and "+mode+" seat "+seat);
        }
    }

    public static final class ElementalPressureSmoke {
        static boolean primary(String k){return k.contains("Primary");}
        static boolean consent(String k){return k.endsWith("Peer");}
        static boolean fiery(String k){return k.contains("Fiery");}
        public static int fixture(CoopGeneratedRun r,int seat,String k){
            int c=ElementalElasticSmoke.fixture(r,seat,k);
            if(!primary(k)){
                // The original water conversion may erase this native hidden
                // trap under the aimed empty cell; no character lands there.
                r.floor.setTrap(new com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap().hide(),c-1);
                Level.set(c-1,Terrain.SECRET_TRAP);r.party.refreshVision();
                check(r.floor.hiddenTrapAt(c-1),"actual hidden native water conversion fixture");
            }
            if(fiery(k)){
                Hero h=r.party.heroes()[seat];int cell=c-1-r.floor.width();
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental elemental=
                        new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental();
                elemental.pos=cell;elemental.HP=elemental.HT=500;elemental.state=elemental.PASSIVE;
                check(Actor.findChar(cell)==null&&r.floor.map[cell]==Terrain.EMPTY,"actual dry fiery witness cell");
                r.floor.mobs.add(elemental);Actor.add(elemental);
                float due=Math.max(0,h.cooldown());Actor.rebaseCoopActor(elemental,due+80f);
                // Native FireElementals fly and resist Roots. Real solid
                // walls stop both the geyser's northern ray and the later
                // cone's north-east ray instead of inventing a rooted actor.
                Level.set(cell-r.floor.width(),Terrain.WALL);
                Level.set(cell-r.floor.width()+1,Terrain.WALL);
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob fire=
                        com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.seed(cell,20,
                                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class);
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(fire);Actor.rebaseCoopActor(fire,due+80f);
                r.party.refreshVision();
                check(r.driver.advanceOne()==CoopFloorDriver.Result.NEED_INPUT&&elemental.flying
                        &&com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(cell,com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class)>0,
                        "real flying fiery actor behind solid barriers with actual fire before native geyser");
                com.watabou.utils.Random.restoreCoopBase(ElementalElasticSmoke.state(k));
            }
            return c;
        }
        static void preflight(CoopGeneratedRun r,int seat,String k,int c){
            if(ElementalElasticSmoke.unsafe(k))return;
            Hero h=r.party.heroes()[seat];int near=c+2;
            float cost=ElementalStrikeSmoke.armor(h).charge,clock=ElementalStrikeSmoke.deadline(h);
            long spends=h.actionSpendCount(),rng=com.watabou.utils.Random.coopBaseState();
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap trap=r.floor.setTrap(
                    new com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap().hide(),near);
            Level.set(near,Terrain.SECRET_TRAP);r.party.refreshVision();
            try{
                CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);
                check(trap.active&&!trap.visible&&r.floor.hiddenTrapAt(near),"unsafe future ray leaves the hidden trap untriggered");
            }finally{r.floor.traps.remove(near);Level.set(near,Terrain.EMPTY);r.party.refreshVision();}
            if(primary(k)){
                int back=c-3,terrain=r.floor.map[back];
                com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap future=r.floor.setTrap(
                        new com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap().hide(),back);
                Level.set(back,Terrain.SECRET_TRAP);r.party.refreshVision();
                try{
                    CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);
                    check(future.active&&!future.visible&&r.floor.hiddenTrapAt(back),
                            "native primary predicts caster's unsafe possible rear landing");
                }finally{r.floor.traps.remove(back);Level.set(back,terrain);r.party.refreshVision();}
            }
            check(ElementalStrikeSmoke.armor(h).charge==cost&&h.actionSpendCount()==spends
                    &&com.watabou.utils.Random.coopBaseState()==rng&&h.pos==c-2,"unsafe primary/area ray no native mutation");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),clock,"unsafe predicted ray no time");
        }
        static Bundle cast(CoopGeneratedRun r,int seat,String k,int c){
            if(ElementalElasticSmoke.unsafe(k))return ElementalElasticSmoke.unsafeCast(r,seat,k,c);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ready(r,h);
            Char a=Actor.findChar(c-r.floor.width()),b=Actor.findChar(c+1),main=Actor.findChar(c-1);
            int pPos=p.pos,hPos=h.pos,bPos=b.pos,mainHp=main==null?0:main.HP;
            int fieryCell=c-1-r.floor.width();Char fiery=fiery(k)?Actor.findChar(fieryCell):null;
            if(fiery!=null)check(Char.hasProp(fiery,Char.Property.FIERY)&&fiery.HP==500&&fiery.flying,"actual flying fiery target behind native walls");
            float own=ElementalStrikeSmoke.deadline(h),peer=ElementalStrikeSmoke.deadline(p),delay=h.attackDelay();
            long pSpend=p.actionSpendCount(),dmg=r.party.combatStats().run(seat).dealt,secondary=r.party.combatStats().run(1-seat).dealt;
            if(consent(k))CoopWandAreaSmoke.allowFriendlyFire(r);
            boolean expectedTrapWater=false;
            java.util.HashMap<Integer,Boolean> expected=new java.util.HashMap<>();
            if(!primary(k)){
                // Replay the native per-cell RNG on an independent saved
                // base state, then rewind before the actual physical intent.
                com.watabou.utils.Random.restoreCoopBase(ElementalElasticSmoke.state(k));
                for(int cell:ElementalFlameSmoke.cone(h,c-1).cells){
                    boolean roll=com.watabou.utils.Random.Float()<.5f*(1f+.30f*h.pointsInTalent(Talent.STRIKING_FORCE));
                    if(cell==c-1)expectedTrapWater=roll;
                    if(r.floor.map[cell]==Terrain.EMPTY&&r.floor.distance(c,cell)<=2)expected.put(cell,roll);
                }
            }
            com.watabou.utils.Random.restoreCoopBase(ElementalElasticSmoke.state(k));
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,true);
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.armor(h).charge,75f,"native charge");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),own+delay,"own fractional clock (even if primary moved caster)");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(p),peer,"peer clock");
            check(p.actionSpendCount()==pSpend,"no borrowed peer time");
            if(!consent(k))check(p.pos==pPos&&p.HP==100,"default friendly protection");
            else check(p.pos!=pPos,"explicit real peer push");
            check(b.pos!=bPos&&b.HP<500&&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)!=null,
                    "actual weaker native cone collision");
            check(r.party.combatStats().run(seat).dealt-dmg==500-a.HP+500-b.HP+(main==null?0:mainHp-main.HP)+(fiery==null?0:500-fiery.HP)
                    &&r.party.combatStats().run(1-seat).dealt==secondary,
                    "true collision owner");
            if(primary(k)){
                check(h.pos!=hPos&&main!=null&&main.pos!=c-1&&main.HP<500,"real primary geyser moved caster and hit actual original enemy");
                check(r.floor.map[c-1]==Terrain.WATER,"native primary geyser water");
            }else{
                check(h.pos==hPos,"no fabricated caster push in area-only spell");
                check((r.floor.map[c-1]==Terrain.WATER)==expectedTrapWater&&
                        (r.floor.traps.get(c-1)==null)==expectedTrapWater,"exact native random non-triggering hidden trap water conversion");
                boolean skipped=false,wet=false;
                for(Integer cell:expected.keySet()){
                    boolean actual=r.floor.map[cell]==Terrain.WATER;
                    check(actual==expected.get(cell),"exact native water RNG per eligible cell");
                    skipped|=!actual;wet|=actual;
                }
                check(wet,"native water created");if(k.endsWith("Miss"))check(skipped,"actual failed native water roll");
            }
            if(fiery!=null)check(fiery.pos==fieryCell&&fiery.HP>0&&fiery.HP<500&&fiery.flying
                    &&r.floor.water[fieryCell]&&com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(fieryCell,com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class)==0,
                    "actual native water damage without collision and the real fire extinguished");
            Bundle ids=new Bundle();ids.put("ids",new int[]{a.id(),b.id(),main==null?0:main.id(),fiery==null?0:fiery.id()});ids.put("c",c);
            Bundle proof=ElementalElasticSmoke.proof(r,seat,ids);proof.put("hPos",h.pos);proof.put("hHp",h.HP);
            proof.put("terrain",r.floor.map.clone());proof.put("trap",r.floor.traps.get(c-1)!=null);
            if(fiery!=null)proof.put("fieryCell",fieryCell);
            return proof;
        }
        static void verify(CoopGeneratedRun r,int seat,Bundle b){
            ElementalElasticSmoke.verify(r,seat,b);
            Hero h=r.party.heroes()[seat];int c=b.getInt("c");
            check(h.pos==b.getInt("hPos")&&h.HP==b.getInt("hHp")&&
                    java.util.Arrays.equals(r.floor.map,b.getIntArray("terrain"))&&
                    (r.floor.traps.get(c-1)!=null)==b.getBoolean("trap"),"actual caster motion and native terrain/trap persistence");
            if(b.contains("fieryCell"))check(r.floor.water[b.getInt("fieryCell")]&&
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(b.getInt("fieryCell"),com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class)==0,
                    "extinguished real fire/water persistence");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-pressure-"),"0.3.2fix1",1006);
            if("read".equals(mode)||"after".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+("after".equals(mode)?"-after":"")));
                    CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    ElementalFatalSmoke.connect(r);Bundle b=store.read().getBundle("pressure");verify(r,seat,b);
                    if("read".equals(mode)){
                        Bundle root=r.checkpoint();root.put("pressure",b);
                        try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-after"))){out.write(root);}
                    }
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,
                        seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,k);preflight(r,seat,k,c);Bundle proof=cast(r,seat,k,c);
                    Bundle root=r.checkpoint();root.put("pressure",proof);
                    try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(root);}
                }
            }
            System.out.println("PASS native ElementalStrike "+k+" actual water and displacement "+mode+" seat "+seat);
        }
    }


    public static final class ElementalUnstablePoolSmoke {
        public static final String[] POOL={"Blazing","Blocking","Blooming","Chilling","Kinetic","Corrupting","Elastic","Grim",
                "Lucky","Shocking","Vampiric","Sweeping","Venomous","Vorpal","Eldritch","Crystal"};
        public static boolean primary(String k){return k.equals("Primary");}
        public static long selectionState(Hero h,String k)throws Exception{
            if(primary(k)){com.watabou.utils.Random.restoreCoopBase(0L);return 0L;}
            java.lang.reflect.Field field=com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Unstable.class.getDeclaredField("randomEnchants");
            field.setAccessible(true);Class<?>[] actual=(Class<?>[])field.get(null);
            check(actual.length==POOL.length,"complete original unstable pool, not subset");
            int desired=-1;for(int i=0;i<POOL.length;i++){
                check(actual[i].getSimpleName().equals(POOL[i]),"original exact pool and native order");
                if(POOL[i].equals("PeerCrystal".equals(k)?"Crystal":k))desired=i;
            }
            check(desired>=0,"actual native pool selection");
            // A Crown area-only proc rolls the actual physical weapon
            // damage argument before Random.oneOf, even if returned damage
            // is ignored. Locate a reproducible state without changing the
            // production selection or executing/retrying a proc.
            for(int i=0;i<4096;i++){
                long seed=(314159265L*(i+1))&((1L<<48)-1);
                com.watabou.utils.Random.restoreCoopBase(seed);
                rapier(h).damageRoll(h);
                if(com.watabou.utils.Random.Int(actual.length)==desired){
                    com.watabou.utils.Random.restoreCoopBase(seed);return seed;
                }
            }
            throw new AssertionError("unable to locate original RNG selection state");
        }
        public static int fixture(CoopGeneratedRun r,int seat,String k)throws Exception{
            ElementalStrikeSmoke.prepare(r,seat,"Unstable");Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];rapier(h).level(5);
            RingOfFuror speed=new RingOfFuror();speed.level(3);speed.identify();check(speed.collect(h.belongings.backpack),"actual Furor");
            CoopEquipmentSmoke.equip(r,h,speed,CoopEquipment.RING);
            com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana arcana=
                    new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana();
            arcana.level("PeerCrystal".equals(k)?0:20);arcana.identify();check(arcana.collect(h.belongings.backpack),"actual original high proc multiplier");
            CoopEquipmentSmoke.equip(r,h,arcana,CoopEquipment.MISC);
            int c=ElementalStrikeSmoke.geometry(r,seat,k,false);
            Rat a=(Rat)Actor.findChar(c),extra=(Rat)Actor.findChar(c+1);r.floor.mobs.remove(extra);Actor.remove(extra);
            if(primary(k))a.pos=c-1;
            a.HP=a.HT=10000;
            if("PeerCrystal".equals(k)){r.floor.mobs.remove(a);Actor.remove(a);p.pos=c;}
            Rat witness=ElementalStrikeSmoke.rat(c-2-r.floor.width());witness.HP=witness.HT=10000;
            Buff.affect(h,Kinetic.ConservedDamage.class).setBonus(9);
            ready(r,h);float due=Math.max(0,h.cooldown());Actor.rebaseCoopActor(p,due+.125f);
            for(Char mob:Actor.chars())if(mob instanceof Rat){Actor.rebaseCoopActor(mob,due+30f+mob.pos%3);ElementalWitnessSmoke.fov(r,mob);}
            r.party.refreshVision();
            check(ElementalFlameSmoke.cone(h,c-1).cells.contains("PeerCrystal".equals(k)?p.pos:a.pos)&&!ElementalFlameSmoke.cone(h,c-1).cells.contains(witness.pos),
                    "exact single proc target plus real outside collateral witness");
            selectionState(h,k);return c;
        }
        static void preflight(CoopGeneratedRun r,int seat,String k,int c)throws Exception{
            Hero h=r.party.heroes()[seat];float charge=ElementalStrikeSmoke.armor(h).charge,clock=ElementalStrikeSmoke.deadline(h);
            long spends=h.actionSpendCount(),seed=selectionState(h,k);
            Rat another=ElementalStrikeSmoke.rat(c+1);Actor.rebaseCoopActor(another,Math.max(0,h.cooldown())+60f);
            r.party.refreshVision();
            try{
                CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);
                check(another.HP==500,"unaudited multi-proc chain rejected before any target mutation");
            }finally{r.floor.mobs.remove(another);Actor.remove(another);r.party.refreshVision();}
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap trap=r.floor.setTrap(
                    new com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap().hide(),c+1);
            Level.set(c+1,Terrain.SECRET_TRAP);r.party.refreshVision();
            try{
                CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);
                check(trap.active&&!trap.visible&&r.floor.hiddenTrapAt(c+1),"potential original Elastic landing rejected without revealing trap");
            }finally{r.floor.traps.remove(c+1);Level.set(c+1,Terrain.EMPTY);r.party.refreshVision();}
            check(ElementalStrikeSmoke.armor(h).charge==charge&&h.actionSpendCount()==spends
                    &&com.watabou.utils.Random.coopBaseState()==seed&&h.buff(Kinetic.ConservedDamage.class)!=null,
                    "union preflight consumes no charge/RNG/conserved buff");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),clock,"unsupported multi-proc no time");
        }
        static Bundle effects(CoopGeneratedRun r,int seat,Char a,Char w,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Bundle b=new Bundle();
            b.put("hHp",h.HP);b.put("shield",h.shielding());b.put("pHp",p.HP);b.put("grass",r.floor.map.clone());
            b.put("conserved",h.buff(Kinetic.ConservedDamage.class)!=null);
            b.put("kinetic",h.buff(Kinetic.KineticTracker.class)==null?-1:h.buff(Kinetic.KineticTracker.class).conservedDamage);
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Grim.GrimTracker grim=h.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Grim.GrimTracker.class);
            b.put("grim",grim==null?-1f:grim.maxChance);b.put("badge",grim!=null&&grim.qualifiesForBadge);
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Vorpal.VorpalTracker vorpal=h.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Vorpal.VorpalTracker.class);
            b.put("vorpal",vorpal==null?-1:vorpal.targetId);b.put("vorpalPower",vorpal==null?-1f:vorpal.powerMulti);
            Lucky.LuckProc loot=a.buff(Lucky.LuckProc.class);b.put("luck",loot==null?Integer.MIN_VALUE:loot.ringLevel);
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Corrupting.CorruptingTracker corruption=
                    a.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Corrupting.CorruptingTracker.class);
            Bundle cb=new Bundle();if(corruption!=null)corruption.storeInBundle(cb);
            b.put("corruptOwner",cb.getInt("owner_id"));
            Burning burning=a.buff(Burning.class);Poison poison=a.buff(Poison.class);
            b.put("burnOwner",burning==null||burning.responsibleChar(a)==null?-1:burning.responsibleChar(a).id());
            b.put("poisonOwner",poison==null||poison.responsibleChar(a)==null?-1:poison.responsibleChar(a).id());
            b.put("chill",a.buff(Chill.class)==null?-1f:a.buff(Chill.class).cooldown());
            b.put("terror",w.buff(Terror.class)==null?-1:w.buff(Terror.class).object);
            b.put("aHp",a.HP);b.put("wHp",w.HP);b.put("aPos",a.pos);return b;
        }
        static Bundle cast(CoopGeneratedRun r,int seat,String k,int c)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ready(r,h);
            Char a=Actor.findChar(primary(k)?c-1:c),w=Actor.findChar(c-2-r.floor.width());
            float own=ElementalStrikeSmoke.deadline(h),peer=ElementalStrikeSmoke.deadline(p),charge=ElementalStrikeSmoke.armor(h).charge,delay=h.attackDelay();
            long peerSpend=p.actionSpendCount(),damage=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            selectionState(h,k);CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,true);
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.armor(h).charge,charge-25f,"exact native charge");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),own+delay,"exact own native fractional time");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(p),peer,"independent peer time");
            check(p.actionSpendCount()==peerSpend&&p.shielding()==0,"native random proc does not spend the peer turn");
            if("PeerCrystal".equals(k))check(p.HP<100&&p.HP>0,"actual native Crystal harm after explicit bilateral consent");
            else check(p.HP==100,"default peer unmodified by random pool");
            Bundle b=effects(r,seat,a,w,c);
            check(!b.getBoolean("conserved")&&rapier(h).enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Unstable.class
                    &&!rapier(h).hasCrystalEnchantment(),"actual native consumption and unchanged unstable physical enchantment");
            switch(k){
                case "Blazing":check(b.getInt("burnOwner")==h.id()&&a.HP<10000,"actual native burning/magical owner");break;
                case "Blocking":check(h.shielding()>0&&a.HP==10000,"actual native self shield");break;
                case "Blooming":check(r.floor.map[c]==Terrain.HIGH_GRASS||r.floor.map[c]==Terrain.FURROWED_GRASS,"actual native grass growth");break;
                case "Chilling":check(b.getFloat("chill")>0,"actual native Chill");break;
                case "Kinetic":check(b.getInt("kinetic")==0&&a.HP==10000,"actual unused native kinetic tracker, return ignored");break;
                case "Corrupting":check(b.getInt("corruptOwner")==h.id(),"actual native corruption tracker true owner");break;
                case "Elastic":check(a.pos!=c&&a.HP<10000,"actual native displacement/collision");break;
                case "Grim":check(b.getFloat("grim")>0&&!b.getBoolean("badge")&&a.HP==10000,"actual native grim tracker not a fabricated kill");break;
                case "Lucky":check(b.getInt("luck")>=-5,"actual native LuckProc");break;
                case "Shocking":check(w.HP<10000&&a.HP==10000,"actual native arc hits outside witness, not own defender");break;
                case "Vampiric":check(h.HP>60&&a.HP==10000,"actual native owner heal from original proc argument");break;
                case "Sweeping":check(w.HP<10000&&a.HP==10000,"actual native weapon sweep outside cone");break;
                case "Venomous":check(b.getInt("poisonOwner")==h.id(),"actual native poison owner");break;
                case "Vorpal":check(b.getInt("vorpal")==a.id()&&b.getFloat("vorpalPower")>=1f&&a.HP==10000,"actual native target matched tracker, no fabricated bleed");break;
                case "Eldritch":check(b.getInt("terror")==h.id(),"actual native outside witness fear true owner");break;
                case "PeerCrystal":check(a==p&&a.HP<100&&w.HP==10000,"actual native PvP Crystal target, not collateral");break;
                case "Crystal":check(a.HP<10000&&!rapier(h).hasCrystalEnchantment(),"actual native independent crystal bonus without fictitious crystal wear");break;
                case "Primary":check(a.HP<10000,"actual original physical primary hit plus random native proc");break;
                default:throw new AssertionError(k);
            }
            check(r.party.combatStats().run(seat).dealt-damage==("PeerCrystal".equals(k)?0:20000-a.HP-w.HP)&&r.party.combatStats().run(1-seat).dealt==other,
                    "actual native damage credited only true caster");
            Bundle ids=new Bundle();ids.put("ids",new int[]{a.id(),w.id(),0});ids.put("c",c);
            Bundle proof=ElementalDisplacementSmoke.proof(r,seat,ids);proof.put("randomEffects",b);return proof;
        }
        static void verify(CoopGeneratedRun r,int seat,Bundle b){
            ElementalDisplacementSmoke.verify(r,seat,b);int[] ids=b.getIntArray("ids");
            Bundle expected=b.getBundle("randomEffects"),actual=effects(r,seat,(Char)Actor.findById(ids[0]),(Char)Actor.findById(ids[1]),b.getInt("c"));
            for(String key:new String[]{"hHp","shield","pHp","kinetic","vorpal","luck","corruptOwner","burnOwner","poisonOwner","terror","aHp","wHp","aPos"})
                check(actual.getInt(key)==expected.getInt(key),"actual native random effect persistence "+key);
            for(String key:new String[]{"grim","vorpalPower","chill"})ElementalBasicCurseSmoke.close(actual.getFloat(key),expected.getFloat(key),key);
            check(actual.getBoolean("conserved")==expected.getBoolean("conserved")&&actual.getBoolean("badge")==expected.getBoolean("badge")
                    &&java.util.Arrays.equals(actual.getIntArray("grass"),expected.getIntArray("grass")),"actual native random terrain and tracker state persistence");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-unstable-"),"0.3.2fix1",1006);
            if("read".equals(mode)||"after".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+("after".equals(mode)?"-after":"")));
                    CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    ElementalFatalSmoke.connect(r);Bundle b=store.read().getBundle("unstable");verify(r,seat,b);
                    if("read".equals(mode)){
                        Bundle root=r.checkpoint();root.put("unstable",b);
                        try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-after"))){out.write(root);}
                    }
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,
                        seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,k);
                    if("PeerCrystal".equals(k))CoopWandAreaSmoke.allowFriendlyFire(r);
                    preflight(r,seat,k,c);Bundle proof=cast(r,seat,k,c);
                    Bundle root=r.checkpoint();root.put("unstable",proof);
                    try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(root);}
                }
            }
            System.out.println("PASS native ElementalStrike original Unstable "+k+" actual pool selection "+mode+" seat "+seat);
        }
    }

    public static final class ElementalWondrousAreaSmoke {
        static final Class<?>[] CLOUDS={com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Regrowth.class,
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ConfusionGas.class,
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas.class,
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas.class};
        static boolean positive(String k){return k.startsWith("Positive");}
        static boolean unsupported(String k){return k.endsWith("Unsupported");}
        static boolean peerHex(String k){return k.equals("PositivePeerHex");}
        static String selected(String k){
            if(k.contains("SuperNova"))return "SuperNova";
            if(k.contains("GravityChaos"))return "GravityChaos";
            if(k.contains("GoldenMimic"))return "SpawnGoldenMimic";
            if(k.contains("ForestFire"))return "ForestFire";
            if(k.contains("SinkHole"))return "SinkHole";
            if(k.contains("Petrify"))return "Petrify";
            if(k.contains("InterFloorTeleport"))return "InterFloorTeleport";
            if(k.contains("RandomArea"))return "RandomAreaEffect";
            if(k.contains("RandomPlant"))return "RandomPlant";
            if(k.contains("SummonMonsters"))return "SummonMonsters";
            if(k.contains("SheepPolymorph"))return "SheepPolymorph";
            if(k.contains("ConeOfColors"))return "ConeOfColors";
            if(k.contains("HeroShapeShift"))return "HeroShapeShift";
            if(k.contains("AbortRetryFail"))return "AbortRetryFail";
            if(k.contains("BurnAndFreeze"))return "BurnAndFreeze";
            if(k.contains("FireBall"))return "FireBall";
            if(k.contains("Geyser"))return "Geyser";
            if(k.startsWith("Explosion"))return "Explosion";
            if(k.startsWith("Lightning"))return "LightningBolt";
            if(k.startsWith("SummonSheep"))return "SummonSheep";
            if(k.startsWith("Gas"))return "RandomGas";
            if(k.startsWith("Health"))return "HealthTransfer";
            if(k.startsWith("Teleport"))return "RandomTeleport";
            if(k.equals("PositiveHex")||peerHex(k))return "CurseEquipment";
            if(k.equals("PositiveUnsupported"))return "SuperNova";
            if(k.startsWith("Positive"))return k.substring(8);
            if(k.equals("Unsupported"))return "SuperNova";
            return k;
        }
        public static long selectionState(Hero h,Char a,String k)throws Exception{
            java.lang.reflect.Method nativeSelect=com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand.class.getDeclaredMethod(
                    "randomValidEffect",Item.class,Char.class,Ballistica.class,boolean.class,boolean.class);
            nativeSelect.setAccessible(true);
            float chance=com.shatteredpixel.shatteredpixeldungeon.items.trinkets.WondrousResin.positiveCurseEffectChance(h);
            check(chance==(positive(k)?1f:0f),"actual personal physical Resin, never other seat's Resin");
            float power=1f+.3f*h.pointsInTalent(Talent.STRIKING_FORCE);
            for(int i=0;i<65536;i++){
                long seed=(314159265L*(i+1))&((1L<<48)-1);com.watabou.utils.Random.restoreCoopBase(seed);
                boolean p=com.watabou.utils.Random.Float()<chance;
                boolean hit=com.watabou.utils.Random.Float()<power/2f;
                if(!hit){if(k.equals("Miss")){com.watabou.utils.Random.restoreCoopBase(seed);return seed;}continue;}
                Object effect=nativeSelect.invoke(null,null,h,new Ballistica(h.pos,a.pos,Ballistica.STOP_TARGET),p,h.randomMode);
                if(!effect.getClass().getSimpleName().equals(selected(k)))continue;
                if(k.contains("GravityChaos")){
                    com.watabou.utils.Random.NormalIntRange(30,70);
                    if(PathFinder.NEIGHBOURS8[com.watabou.utils.Random.Int(8)]!=1)continue;
                }
                if(k.equals("PositiveGoldenMimicLedger")&&ElementalWondrousGoldenSmoke.nativeRoll(h,a.pos,true).getInt("ledgerDelta")==0)continue;
                if(k.contains("GoldenMimic")&&!positive(k)&&!k.endsWith("Unsafe")
                        &&!ElementalWondrousGoldenSmoke.nativeRoll(h,a.pos,false).getString("category").equals(k.substring(11)))continue;
                if(k.contains("ForestFire")&&!positive(k)){
                    int count=ElementalWondrousForestSmoke.nativeFireRolls().size();
                    if(k.contains("Many")?count<3:count!=1)continue;
                }
                if(k.contains("RandomArea")&&com.watabou.utils.Random.Int(3)!=ElementalWondrousSpawnSmoke.area(k))continue;
                if(k.contains("RandomPlant")&&!ElementalWondrousSpawnSmoke.nativeSeed(h).equals(ElementalWondrousSpawnSmoke.seed(k)))continue;
                if(k.contains("SummonMonsters")&&!positive(k)&&ElementalWondrousSpawnSmoke.rollCount()!=ElementalWondrousSpawnSmoke.count(k))continue;
                if(k.contains("ConeOfColors")){
                    com.watabou.utils.Random.NormalIntRange(5+Dungeon.scalingDepth(),10+Dungeon.scalingDepth()*2);
                    if(com.watabou.utils.Random.Int(5)!=ElementalWondrousIdentitySmoke.element(k))continue;
                }
                if(k.contains("BurnAndFreeze")&&com.watabou.utils.Random.Int(2)!=(k.contains("FreezeTarget")?1:0))continue;
                if(k.contains("Geyser")){
                    PathFinder.buildDistanceMap(a.pos,com.watabou.utils.BArray.not(Dungeon.level.solid,null),2);
                    for(int j=0;j<PathFinder.distance.length;j++)if(PathFinder.distance[j]==2)com.watabou.utils.Random.Int(3);
                    // Diagnostic fixture selects an actual native eastward center
                    // roll where both intended cells are empty. No production reroll.
                    if(k.endsWith("Peer"))com.watabou.utils.Random.NormalIntRange(2,4); // native prior wall collision
                    if(PathFinder.NEIGHBOURS8[com.watabou.utils.Random.Int(8)]!=1)continue;
                }
                if(k.startsWith("Gas")&&com.watabou.utils.Random.Int(3)!=(k.equals("GasConfusion")?0:k.equals("GasToxic")?1:2))continue;
                if(k.startsWith("Health")&&com.watabou.utils.Random.Int(2)!=(k.equals("HealthTarget")?0:1))continue;
                if(k.startsWith("Teleport")&&com.watabou.utils.Random.Int(2)!=(k.equals("TeleportTarget")?0:1))continue;
                com.watabou.utils.Random.restoreCoopBase(seed);return seed;
            }
            throw new AssertionError("Unable to locate the exact original Wondrous state "+k);
        }
        public static int fixture(CoopGeneratedRun r,int seat,String k)throws Exception{
            ElementalStrikeSmoke.prepare(r,seat,"Wondrous");
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            RingOfFuror speed=new RingOfFuror();speed.level(3);speed.identify();check(speed.collect(h.belongings.backpack),"actual owner Furor");
            CoopEquipmentSmoke.equip(r,h,speed,CoopEquipment.RING);
            com.shatteredpixel.shatteredpixeldungeon.items.trinkets.WondrousResin resin=
                    new com.shatteredpixel.shatteredpixeldungeon.items.trinkets.WondrousResin();
            resin.level(3);resin.identify();Hero owner=positive(k)?h:p;
            check(resin.collect(owner.belongings.backpack)&&r.party.ownerOf(resin)==owner,"real personal Resin");
            int c=ElementalStrikeSmoke.geometry(r,seat,k,false);
            Rat a=(Rat)Actor.findChar(c),extra=(Rat)Actor.findChar(c+1);r.floor.mobs.remove(extra);Actor.remove(extra);
            a.HP=480;
            if(peerHex(k)){r.floor.mobs.remove(a);Actor.remove(a);p.pos=c;}
            Rat witness=ElementalStrikeSmoke.rat(c-3);witness.state=witness.PASSIVE;
            ready(r,h);float due=Math.max(0,h.cooldown());Actor.rebaseCoopActor(p,due+.125f);
            for(Char mob:Actor.chars())if(mob instanceof Rat){Actor.rebaseCoopActor(mob,due+30f+mob.pos%3);ElementalWitnessSmoke.fov(r,mob);}
            r.party.refreshVision();
            check(ElementalFlameSmoke.cone(h,c-1).cells.contains(peerHex(k)?p.pos:a.pos)&&!ElementalFlameSmoke.cone(h,c-1).cells.contains(witness.pos),
                    "single actual recipient and outside caster-neighbour witness");
            // The same real native negative selection is now implemented only
            // in a reviewed whole-blast domain. Keep an actual unsupported
            // well in this fixture rather than arbitrarily rejecting it.
            if(k.equals("Unsupported"))Level.set(c+2,Terrain.WELL);
            selectionState(h,peerHex(k)?p:a,k);return c;
        }
        static void preflight(CoopGeneratedRun r,int seat,String k,int c)throws Exception{
            Hero h=r.party.heroes()[seat];Char a=Actor.findChar(c);float charge=ElementalStrikeSmoke.armor(h).charge,clock=ElementalStrikeSmoke.deadline(h);
            long spends=h.actionSpendCount(),state=com.watabou.utils.Random.coopBaseState();
            // The negative fixture's peer-only Resin keeps this exact
            // unadapted original selection valid. Positive client variants
            // use their own distinct original positive selection.
            int oldTerrain=r.floor.map[c+2];
            if(!positive(k))Level.set(c+2,Terrain.WELL);
            state=selectionState(h,a,positive(k)?"PositiveUnsupported":"Unsupported");
            try{CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);}
            finally{if(!positive(k))Level.set(c+2,oldTerrain);}
            check(com.watabou.utils.Random.coopBaseState()==state,"unadapted original effect: no reroll or live RNG spend");
            state=selectionState(h,a,k);
            Rat other=ElementalStrikeSmoke.rat(c+1);Actor.rebaseCoopActor(other,Math.max(0,h.cooldown())+60f);r.party.refreshVision();
            try{
                CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);
                check(other.HP==500,"no partial effect on interacting multi-target cone");
            }finally{r.floor.mobs.remove(other);Actor.remove(other);r.party.refreshVision();}
            int original=a.pos;
            a.pos=c-1;r.party.refreshVision();
            try{CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);}
            finally{a.pos=original;r.party.refreshVision();}
            check(com.watabou.utils.Random.coopBaseState()==state&&ElementalStrikeSmoke.armor(h).charge==charge
                    &&h.actionSpendCount()==spends&&a.HP==(peerHex(k)?100:480),"rejected primary/multi-proc action preserves charge, native RNG and health");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),clock,"rejected action no time");
        }
        static Bundle proof(CoopGeneratedRun r,int seat,Bundle ids){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Bundle b=ElementalDisplacementSmoke.proof(r,seat,ids);int c=ids.getInt("c");
            int[] actors=ids.getIntArray("ids");Char a=(Char)Actor.findById(actors[0]),w=(Char)Actor.findById(actors[1]);
            b.put("ownResin",com.shatteredpixel.shatteredpixeldungeon.items.trinkets.WondrousResin.positiveCurseEffectChance(h));
            b.put("peerResin",com.shatteredpixel.shatteredpixeldungeon.items.trinkets.WondrousResin.positiveCurseEffectChance(p));
            b.put("hPos",h.pos);b.put("hHp",h.HP);b.put("aflying",a.flying);b.put("hflying",h.flying);
            Char[] checkChars={h,p,a,w};
            for(int i=0;i<checkChars.length;i++){
                Char ch=checkChars[i];
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze ooze=ch.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze.class);
                b.put("ooze"+i,ooze==null||ooze.provenOwner()==null?0:ooze.provenOwner().id());
                b.put("invul"+i,ch.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability.class)!=null);
                b.put("bless"+i,ch.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless.class)!=null);
                b.put("hex"+i,ch.buff(Hex.class)!=null);
            }
            for(int i=0;i<CLOUDS.length;i++){
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.OwnedCloud cloud=(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.OwnedCloud)r.floor.blobs.get(CLOUDS[i]);
                b.put("cloud"+i,cloud==null?0:cloud.cur[c]);
                b.put("owner"+i,cloud==null||cloud.provenOwnerAt(c)==null?0:cloud.provenOwnerAt(c).id());
            }
            b.put("wState",((Rat)w).state==((Rat)w).WANDERING);Bundle wb=new Bundle();w.storeInBundle(wb);b.put("wTarget",wb.getInt("target"));
            com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfChallenge.ChallengeArena arena=
                    h.buff(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfChallenge.ChallengeArena.class);
            b.put("arena",arena==null?new int[0]:arena.coopArenaCells());
            b.put("peerArena",p.buff(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfChallenge.ChallengeArena.class)!=null);
            return b;
        }
        static void verify(CoopGeneratedRun r,int seat,Bundle b){
            ElementalDisplacementSmoke.verify(r,seat,b);Bundle actual=proof(r,seat,b);
            check(actual.getFloat("ownResin")==b.getFloat("ownResin")&&actual.getFloat("peerResin")==b.getFloat("peerResin"),"actual personal Resin ownership persisted");
            check(actual.getInt("hHp")==b.getInt("hHp")&&actual.getInt("hPos")==b.getInt("hPos")&&actual.getBoolean("aflying")==b.getBoolean("aflying")
                    &&actual.getBoolean("hflying")==b.getBoolean("hflying")&&actual.getBoolean("wState")==b.getBoolean("wState")&&actual.getInt("wTarget")==b.getInt("wTarget"),"actual movement/status persistence");
            check(java.util.Arrays.equals(actual.getIntArray("arena"),b.getIntArray("arena"))&&actual.getBoolean("peerArena")==b.getBoolean("peerArena"),"native personal arena survives checkpoint");
            for(int i=0;i<4;i++)check(actual.getInt("ooze"+i)==b.getInt("ooze"+i)&&actual.getInt("cloud"+i)==b.getInt("cloud"+i)
                    &&actual.getInt("owner"+i)==b.getInt("owner"+i)&&actual.getBoolean("invul"+i)==b.getBoolean("invul"+i)
                    &&actual.getBoolean("bless"+i)==b.getBoolean("bless"+i)&&actual.getBoolean("hex"+i)==b.getBoolean("hex"+i),"actual original Wondrous actor and owned blob persistence");
        }
        static Bundle cast(CoopGeneratedRun r,int seat,String k,int c)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ready(r,h);
            Char a=Actor.findChar(c),w=Actor.findChar(c-3);float own=ElementalStrikeSmoke.deadline(h),peer=ElementalStrikeSmoke.deadline(p),
                    charge=ElementalStrikeSmoke.armor(h).charge,delay=h.attackDelay();
            int hPos=h.pos,dmg=Dungeon.scalingDepth()*2;
            long peerSpends=p.actionSpendCount(),otherDealt=r.party.combatStats().run(1-seat).dealt,dealt=r.party.combatStats().run(seat).dealt;
            long state=selectionState(h,a,k);
            check(ElementalStrike.canAimForCoop(h,c-1)!=unsupported(k)
                    &&com.watabou.utils.Random.coopBaseState()==state,"pure exact native selection preflight does not consume live RNG");
            long expectedEnd=-1;
            if(k.equals("Miss")||k.equals("Bubbles")){
                boolean positive=com.watabou.utils.Random.Float()<com.shatteredpixel.shatteredpixeldungeon.items.trinkets.WondrousResin.positiveCurseEffectChance(h);
                float power=1f+.3f*h.pointsInTalent(Talent.STRIKING_FORCE);
                if(com.watabou.utils.Random.Float()<power/2f){
                    java.lang.reflect.Method select=com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand.class.getDeclaredMethod(
                            "randomValidEffect",Item.class,Char.class,Ballistica.class,boolean.class,boolean.class);
                    select.setAccessible(true);check(select.invoke(null,null,h,new Ballistica(h.pos,a.pos,Ballistica.STOP_TARGET),positive,h.randomMode)
                            .getClass().getSimpleName().equals("Bubbles"),"original cosmetic branch");
                }
                expectedEnd=com.watabou.utils.Random.coopBaseState();com.watabou.utils.Random.restoreCoopBase(state);
            }
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,!unsupported(k));
            if(expectedEnd>=0)check(com.watabou.utils.Random.coopBaseState()==expectedEnd,"original live RNG consumed once, not a narrowed reroll");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.armor(h).charge,charge-(unsupported(k)?0f:25f),"original charge");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),own+(unsupported(k)?0f:delay),"actual exact owner deadline");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(p),peer,"independent peer deadline");
            check(p.HP==100&&p.actionSpendCount()==peerSpends,"default peer safety and time");
            Bundle ids=new Bundle();ids.put("ids",new int[]{a.id(),w.id(),0});ids.put("c",c);Bundle b=proof(r,seat,ids);
            switch(k){
                case "SpawnRegrowth":case "GasConfusion":case "GasToxic":case "GasParalytic":
                    int i=k.equals("SpawnRegrowth")?0:k.equals("GasConfusion")?1:k.equals("GasToxic")?2:3;
                    check(b.getInt("cloud"+i)==new int[]{30,800,500,200}[i]&&b.getInt("owner"+i)==h.id(),"original exact native volume/actor provenance");break;
                case "TeleportTarget":check(a.pos!=c&&h.pos==hPos,"original target teleport only");break;
                case "TeleportOwner":check(h.pos!=hPos&&a.pos==c,"original caster teleport only");break;
                case "SelfOoze":check(b.getInt("ooze0")==h.id()&&b.getInt("ooze1")==0&&b.getInt("ooze3")==h.id(),"actual self and outside caster-neighbour Ooze, peer protected");break;
                case "PositiveSelfOoze":check(b.getInt("ooze0")==0&&b.getInt("ooze1")==0&&b.getInt("ooze3")==h.id(),"native positive-only ally exclusion");break;
                case "HealthTarget":check(h.HP==60+dmg/2&&a.HP==480-dmg&&r.party.combatStats().run(seat).dealt-dealt==dmg,"native owner heal and target damage");break;
                case "HealthOwner":check(h.HP==60-dmg&&a.HP==480+dmg/2,"original reciprocal owner damage/target heal");break;
                case "Levitate":check(a.flying&&!h.flying,"native target levitation");break;
                case "PositiveLevitate":check(h.flying&&!a.flying,"native positive-only caster levitation");break;
                case "MassInvuln":for(int i2=0;i2<4;i2++)check(b.getBoolean("invul"+i2)&&b.getBoolean("bless"+i2),"native global beneficial status");break;
                case "Alarm":case "PositiveAlarm":
                    check(b.getBoolean("wState")&&b.getInt("wTarget")==h.pos,"native alarm beckons actual outside mob to true caster");
                    check(!b.getBoolean("peerArena")&&(k.equals("PositiveAlarm")?java.util.Arrays.binarySearch(b.getIntArray("arena"),h.pos)>=0:b.getIntArray("arena").length==0),"only positive original alarm creates native owner arena");
                    if(k.equals("PositiveAlarm"))for(int viewer=0;viewer<2;viewer++){
                        CoopWorldJournal.Frame f=r.driver.journal().snapshot(viewer);
                        int[] cells=f.challengeArenas();boolean found=false;for(int j=0;j<cells.length;j+=2){
                            check(f.renderFov()[cells[j]]&&cells[j+1]==1<<seat,"arena respects visibility and physical owner");
                            if(cells[j]==h.pos)found=true;
                        }
                        check(found,"visible original arena caster cell reaches teammate journal");
                    }
                    break;
                case "PositivePeerHex":check(a==p&&b.getBoolean("hex1")&&b.getBoolean("hex2")&&!b.getBoolean("hex0")&&!b.getBoolean("hex3"),"actual original positive Hex on expressly consented peer");break;
                case "PositiveHex":check(b.getBoolean("hex2")&&!b.getBoolean("hex0")&&!b.getBoolean("hex1"),"original positive-only Hex");break;
                case "Unsupported":case "PositiveUnsupported":check(com.watabou.utils.Random.coopBaseState()==state&&h.invisible>0,"unsupported original selection atomically rejected");break;
                case "Miss":case "Bubbles":check(a.HP==480&&h.HP==60,"actual original non-harmful/no-hit branch");break;
                default:throw new AssertionError(k);
            }
            check(r.party.combatStats().run(1-seat).dealt==otherDealt,"no wrong-seat damage credit");return b;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-wondrous-"),"0.3.2fix1",1006);
            if("read".equals(mode)||"after".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+("after".equals(mode)?"-after":"")));
                    CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    ElementalFatalSmoke.connect(r);Bundle b=store.read().getBundle("wondrous");verify(r,seat,b);
                    if("read".equals(mode)){Bundle root=r.checkpoint();root.put("wondrous",b);
                        try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-after"))){out.write(root);}
                    }
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,k);
                    if(peerHex(k))CoopWandAreaSmoke.allowFriendlyFire(r);
                    preflight(r,seat,k,c);
                    Bundle proof=cast(r,seat,k,c);Bundle root=r.checkpoint();root.put("wondrous",proof);
                    try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(root);}
                }
            }
            System.out.println("PASS native ElementalStrike original Wondrous "+k+" actual selected effect "+mode+" seat "+seat);
        }
    }

    public static final class ElementalWondrousPoolAuditSmoke {
        static final String[] FULL={"BurnAndFreeze","SpawnRegrowth","RandomTeleport","RandomGas","RandomAreaEffect","Bubbles","RandomWand","SelfOoze",
                "RandomPlant","HealthTransfer","Explosion","LightningBolt","Geyser","SummonSheep","Levitate","Alarm",
                "SheepPolymorph","CurseEquipment","InterFloorTeleport","SummonMonsters","FireBall","ConeOfColors","MassInvuln","Petrify",
                "ForestFire","SpawnGoldenMimic","AbortRetryFail","RandomTransmogrify","HeroShapeShift","SuperNova","SinkHole","GravityChaos"};
        static boolean reviewed(String name,boolean positive){
            return java.util.Arrays.asList("Bubbles","SpawnRegrowth","RandomGas","RandomTeleport","SelfOoze","HealthTransfer","Levitate","MassInvuln","Explosion","LightningBolt","SummonSheep","Geyser","FireBall","BurnAndFreeze","SheepPolymorph","ConeOfColors","HeroShapeShift","AbortRetryFail","RandomAreaEffect","RandomPlant","SummonMonsters","Petrify","InterFloorTeleport","ForestFire","SinkHole","SpawnGoldenMimic","GravityChaos").contains(name)
                    ||name.equals("Alarm")||name.equals("CurseEquipment")&&positive||name.equals("RandomTransmogrify")&&positive;
        }
        static void audit(CoopGeneratedRun r,int seat,boolean positive,boolean randomMode,int c)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char target=Actor.findChar(c);
            h.randomMode=randomMode;p.randomMode=!randomMode;
            java.lang.reflect.Method all=com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand.class.getDeclaredMethod("allEffects");
            all.setAccessible(true);
            java.util.List<?> pool=(java.util.List<?>)all.invoke(null);
            check(pool.size()==FULL.length,"complete native 32 member null-origin pool including invalid selections");
            java.util.LinkedHashSet<String> valid=new java.util.LinkedHashSet<>();
            Ballistica bolt=new Ballistica(h.pos,target.pos,Ballistica.STOP_TARGET);
            for(int i=0;i<FULL.length;i++){
                com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand.CursedEffect effect=
                        (com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand.CursedEffect)pool.get(i);
                String name=effect.getClass().getSimpleName();
                check(name.equals(FULL[i]),"unchanged actual original pool/order "+name);
                if(effect.valid(null,h,bolt,positive))valid.add(name);
            }
            java.lang.reflect.Method selector=com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand.class.getDeclaredMethod(
                    "randomValidEffect",Item.class,Char.class,Ballistica.class,boolean.class,boolean.class);
            selector.setAccessible(true);
            float chance=com.shatteredpixel.shatteredpixeldungeon.items.trinkets.WondrousResin.positiveCurseEffectChance(h);
            float power=1f+.3f*h.pointsInTalent(Talent.STRIKING_FORCE);
            check(chance==(positive?1f:0f),"actual personal Resin positivity");
            java.util.LinkedHashMap<String,Long> selected=new java.util.LinkedHashMap<>();
            // Pure native selection on each fixed diagnostic seed. No
            // gameplay proc executes, and no live result can be resampled.
            for(int i=0;i<65536&&selected.size()<valid.size();i++){
                long state=(314159265L*(i+1))&((1L<<48)-1);
                com.watabou.utils.Random.restoreCoopBase(state);
                boolean sign=com.watabou.utils.Random.Float()<chance;
                if(com.watabou.utils.Random.Float()>=power/2f)continue;
                Object effect=selector.invoke(null,null,h,bolt,sign,h.randomMode);
                String name=effect.getClass().getSimpleName();
                check(valid.contains(name),"native validity rejection and unchanged category draw");
                if(!selected.containsKey(name))selected.put(name,state);
            }
            check(selected.keySet().equals(valid),"all genuinely valid original selections found "+selected.keySet()+" / "+valid);
            long ownSpend=h.actionSpendCount(),peerSpend=p.actionSpendCount();
            float charge=ElementalStrikeSmoke.armor(h).charge,ownClock=ElementalStrikeSmoke.deadline(h),peerClock=ElementalStrikeSmoke.deadline(p);
            int[] terrain=r.floor.map.clone();int hp=h.HP,peerHp=p.HP,targetHp=target.HP,targetPos=target.pos;
            int admitted=0,rejected=0;
            for(String name:valid){
                long state=selected.get(name);com.watabou.utils.Random.restoreCoopBase(state);
                boolean supported=reviewed(name,positive);
                if(name.equals("SuperNova")){
                    // Independently known invalid callback domain: a real well
                    // in the potential blast range, outside the casting ray.
                    // The separate native Nova matrix exercises the same exact
                    // effect in admitted and dynamically invalidated domains.
                    int old=r.floor.map[c+2];
                    Level.set(c+2,Terrain.WELL);
                    try{
                        check(!ElementalStrike.canAimForCoop(h,c-1)&&com.watabou.utils.Random.coopBaseState()==state,"native Nova rejects actual unsafe closure without resampling");
                        CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);rejected++;
                    }finally{Level.set(c+2,old);}
                    check(h.actionSpendCount()==ownSpend&&p.actionSpendCount()==peerSpend&&ElementalStrikeSmoke.armor(h).charge==charge
                            &&com.watabou.utils.Random.coopBaseState()==state&&target.HP==targetHp&&java.util.Arrays.equals(terrain,r.floor.map),
                            "actual unsupported native Nova no partial mutation");
                    continue;
                }
                if(name.equals("CurseEquipment")&&!positive){
                    com.watabou.utils.Random.Float();com.watabou.utils.Random.Float();
                    check(selector.invoke(null,null,h,bolt,false,h.randomMode).getClass().getSimpleName().equals(name),"native negative curse selection");
                    Class<?> glyph=com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph.randomClass(h.randomMode,Dungeon.seed,null,3);
                    supported=ElementalWondrousEquipmentSmoke.reviewedGlyph(glyph);
                    com.watabou.utils.Random.restoreCoopBase(state);
                }
                check(ElementalStrike.canAimForCoop(h,c-1)==supported&&com.watabou.utils.Random.coopBaseState()==state,
                        "pure native selection preflight "+name+" positive="+positive+" random="+randomMode);
                if(supported){admitted++;continue;}
                CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);rejected++;
                check(com.watabou.utils.Random.coopBaseState()==state&&ElementalStrikeSmoke.armor(h).charge==charge
                        &&h.HP==hp&&p.HP==peerHp&&target.HP==targetHp&&target.pos==targetPos
                        &&h.actionSpendCount()==ownSpend&&p.actionSpendCount()==peerSpend&&java.util.Arrays.equals(terrain,r.floor.map),
                        "actual unsupported native effect atomically rejected "+name);
                ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),ownClock,"rejected owner clock");
                ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(p),peerClock,"rejected peer clock");
            }
            System.out.println("PASS exact Wondrous native pool seat "+seat+" positive="+positive+" randomMode="+randomMode
                    +" full="+pool.size()+" valid="+valid.size()+" admitted="+admitted+" rejectedActual="+rejected
                    +" invalid="+(pool.size()-valid.size()));
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean positive=Boolean.parseBoolean(args[1]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-elemental-wondrous-pool-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,
                    seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                int c=ElementalWondrousAreaSmoke.fixture(r,seat,positive?"PositiveHex":"Bubbles");
                long base=314159265L;com.watabou.utils.Random.restoreCoopBase(base);
                int expected=com.watabou.utils.Random.Int(997,false);com.watabou.utils.Random.restoreCoopBase(base);
                int cloned=com.watabou.utils.Random.previewCoopBase(()->com.watabou.utils.Random.Int(997,false));
                check(expected==cloned&&com.watabou.utils.Random.coopBaseState()==base,"preview bottom generator exact and isolated");
                audit(r,seat,positive,false,c);audit(r,seat,positive,true,c);
            }
        }
    }

    /** Null-origin Crown blast, two-neighborhood lightning and real neutral flock. */
    public static final class ElementalWondrousImpactSmoke {
        public static boolean explosion(String k){return k.contains("Explosion");}
        public static boolean lightning(String k){return k.contains("Lightning");}
        public static boolean flock(String k){return k.contains("SummonSheep");}
        public static boolean unsafe(String k){return k.endsWith("Unsafe");}
        public static boolean consent(String k){return k.endsWith("Peer");}
        public static boolean positive(String k){return k.startsWith("Positive");}
        public static int victimCell(String k,int c,int w){return "ExplosionPeer".equals(k)?c-w:c;}
        public static int lootCell(String k,int c,int w){return victimCell(k,c,w)+1;}
        public static float delay(CoopGeneratedRun r,int seat){return r.party.heroes()[seat].attackDelay();}
        public static int fixture(CoopGeneratedRun r,int seat,String k)throws Exception{
            int c=ElementalWondrousAreaSmoke.fixture(r,seat,k),w=r.floor.width();
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char a=Actor.findChar(c);
            if("ExplosionPeer".equals(k)){
                a.pos=victimCell(k,c,w);p.pos=c-1-2*w;
                check(r.floor.distance(a.pos,p.pos)==1,"actual collateral peer inside native blast");
            }else if("LightningPeer".equals(k)){
                p.pos=c-3+w;
                check(r.floor.distance(h.pos,p.pos)==1,"actual collateral peer in caster's native lightning neighborhood");
            }
            if(explosion(k)){
                int loot=lootCell(k,c,w);
                Level.set(loot,Terrain.HIGH_GRASS);r.floor.drop(new Gold(7),loot);
                r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger(),loot);
                if(unsafe(k))r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing(),loot);
            }
            if(flock(k)&&unsafe(k)){
                r.floor.setTrap(new com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap().hide(),c+1);
                Level.set(c+1,Terrain.SECRET_TRAP);
            }
            ready(r,h);float due=Math.max(0,h.cooldown());Actor.rebaseCoopActor(p,due+.125f);
            for(Char mob:Actor.chars())if(mob instanceof Rat){Actor.rebaseCoopActor(mob,due+30f+mob.pos%3);ElementalWitnessSmoke.fov(r,mob);}
            r.party.refreshVision();
            check(ElementalFlameSmoke.cone(h,c-1).cells.contains(a.pos)
                    &&(!consent(k)||!ElementalFlameSmoke.cone(h,c-1).cells.contains(p.pos)),
                    "one real native proc recipient; any consented collateral peer is outside the Crown cone");
            ElementalWondrousAreaSmoke.selectionState(h,a,k);
            return c;
        }
        static java.util.Set<Integer> flockCells(CoopGeneratedRun r,int cell){
            com.watabou.utils.PathFinder.buildDistanceMap(cell,com.watabou.utils.BArray.not(r.floor.solid,null),2);
            java.util.TreeSet<Integer> expected=new java.util.TreeSet<>();
            for(int i=0;i<r.floor.length();i++)if(com.watabou.utils.PathFinder.distance[i]<Integer.MAX_VALUE&&r.floor.insideMap(i)
                    &&Actor.findChar(i)==null&&!r.floor.pit[i])expected.add(i);
            return expected;
        }
        static java.util.TreeMap<Integer,Char> sheep(CoopGeneratedRun r){
            java.util.TreeMap<Integer,Char> result=new java.util.TreeMap<>();
            for(Char ch:Actor.chars())if(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep)
                result.put(ch.id(),ch);
            return result;
        }
        static Bundle proof(CoopGeneratedRun r,int seat,Bundle ids){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Bundle b=ElementalDisplacementSmoke.proof(r,seat,ids);int[] actors=ids.getIntArray("ids");int c=ids.getInt("c");
            Char a=(Char)Actor.findById(actors[0]),w=(Char)Actor.findById(actors[1]);
            b.put("hHp",h.HP);b.put("hPos",h.pos);b.put("terrain",r.floor.map.clone());b.put("loot",ids.getInt("loot"));
            int loot=ids.getInt("loot");
            b.put("gold",ElementalExplosiveSmoke.heapHas(r,loot,Gold.class));
            b.put("dagger",ElementalExplosiveSmoke.heapHas(r,loot,com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger.class));
            b.put("potion",ElementalExplosiveSmoke.heapHas(r,loot,com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing.class));
            Char[] recipients={h,p,a,w};
            for(int i=0;i<recipients.length;i++){
                Buff recharge=recipients[i].buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging.class);
                Buff par=recipients[i].buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class);
                b.put("recharge"+i,recharge==null?0f:recharge.cooldown());b.put("paralysis"+i,par==null?0f:par.cooldown());
            }
            java.util.TreeMap<Integer,Char> flock=sheep(r);int[] sheepIds=new int[flock.size()],cells=new int[flock.size()];float[] due=new float[flock.size()];
            int i=0;for(Char sh:flock.values()){
                check(sh.isAlive()&&sh.alignment==Char.Alignment.NEUTRAL&&CoopParty.summonOwner(sh)==null,"actual neutral, unowned native sheep");
                sheepIds[i]=sh.id();cells[i]=sh.pos;due[i]=ElementalStrikeSmoke.deadline(sh);i++;
            }
            b.put("sheep",sheepIds);b.put("sheepCells",cells);b.put("sheepDue",due);return b;
        }
        static void verify(CoopGeneratedRun r,int seat,Bundle b){
            ElementalDisplacementSmoke.verify(r,seat,b);Bundle actual=proof(r,seat,b);
            check(actual.getInt("hHp")==b.getInt("hHp")&&actual.getInt("hPos")==b.getInt("hPos")
                    &&java.util.Arrays.equals(actual.getIntArray("terrain"),b.getIntArray("terrain"))
                    &&actual.getBoolean("gold")==b.getBoolean("gold")&&actual.getBoolean("dagger")==b.getBoolean("dagger")
                    &&actual.getBoolean("potion")==b.getBoolean("potion"),"original blast terrain and exact heap/hero state retained");
            for(int i=0;i<4;i++){
                ElementalBasicCurseSmoke.close(actual.getFloat("recharge"+i),b.getFloat("recharge"+i),"native recharge duration persistence");
                ElementalBasicCurseSmoke.close(actual.getFloat("paralysis"+i),b.getFloat("paralysis"+i),"native paralysis duration persistence");
            }
            check(java.util.Arrays.equals(actual.getIntArray("sheep"),b.getIntArray("sheep"))
                    &&java.util.Arrays.equals(actual.getIntArray("sheepCells"),b.getIntArray("sheepCells")),"actual sheep ids and occupancy persistence");
            float[] expected=b.getFloatArray("sheepDue"),now=actual.getFloatArray("sheepDue");
            check(expected.length==now.length,"same real sheep actor schedule");
            for(int i=0;i<now.length;i++)ElementalBasicCurseSmoke.close(now[i],expected[i],"native sheep expiry time");
        }
        static Bundle cast(CoopGeneratedRun r,int seat,String k,int c)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ready(r,h);
            int cell=victimCell(k,c,r.floor.width()),loot=lootCell(k,c,r.floor.width());
            Char a=Actor.findChar(cell),w=Actor.findChar(c-3);
            check(a!=null&&w!=null&&a.HP==480&&w.HP==500&&sheep(r).isEmpty(),"actual native recipients before impact");
            Bundle ids=new Bundle();ids.put("ids",new int[]{a.id(),w.id(),0});ids.put("c",c);ids.put("loot",loot);
            if(consent(k))CoopWandAreaSmoke.allowFriendlyFire(r);
            long rng=ElementalWondrousAreaSmoke.selectionState(h,a,k);
            float charge=ElementalStrikeSmoke.armor(h).charge,own=ElementalStrikeSmoke.deadline(h),peer=ElementalStrikeSmoke.deadline(p),delay=h.attackDelay();
            long hSpend=h.actionSpendCount(),pSpend=p.actionSpendCount(),dealt=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            Bundle before=proof(r,seat,ids);java.util.Set<Integer> expected=flock(k)?flockCells(r,cell):java.util.Collections.emptySet();
            if(explosion(k)&&!unsafe(k)){
                // A genuine flammable landing with a concealed native trap
                // must reject the same selected explosion, not reroll it.
                com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap trap=r.floor.setTrap(
                        new com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap().hide(),loot);
                r.party.refreshVision();
                try{
                    CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,false);
                    check(trap.active&&!trap.visible&&r.floor.traps.get(loot)==trap,"unsafe blast trap unchanged");
                }finally{r.floor.traps.remove(loot);r.party.refreshVision();}
                check(com.watabou.utils.Random.coopBaseState()==rng&&h.actionSpendCount()==hSpend,"unsafe blast does not reroll or spend");
            }
            check(ElementalStrike.canAimForCoop(h,c-1)!=unsafe(k)&&com.watabou.utils.Random.coopBaseState()==rng,
                    "exact original selected effect and pure safety preview");
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,!unsafe(k));
            if(unsafe(k)){
                verify(r,seat,before);
                check(h.actionSpendCount()==hSpend&&p.actionSpendCount()==pSpend&&h.invisible>0
                        &&com.watabou.utils.Random.coopBaseState()==rng,"unsafe native callback preserved actual RNG/time/charge");
                return before;
            }
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.armor(h).charge,charge-25f,"one actual native charge");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),own+delay,"one actual owner attack delay");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(p),peer,"independent peer clock");
            check(p.actionSpendCount()==pSpend&&h.pos==before.getInt("hPos")&&p.pos==before.getInt("peerPos"),"no borrowed time or implicit movement");
            if(explosion(k)){
                check(a.HP<480&&w.HP==500&&h.HP==60&&r.floor.map[loot]!=Terrain.HIGH_GRASS
                        &&!ElementalExplosiveSmoke.heapHas(r,loot,Gold.class)
                        &&ElementalExplosiveSmoke.heapHas(r,loot,com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger.class),
                        "actual original fixed blast damages victim, destroys grass/non-upgradable heap, keeps upgradable item");
                check(consent(k)?p.HP<100:p.HP==100,"actual native collateral peer protection/consent");
            }else if(lightning(k)){
                check(a.HP<480&&w.HP<500&&a.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)!=null
                        &&w.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)!=null,
                        "actual target and outside caster-neighbor native electric damage and paralysis");
                check(h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging.class)!=null
                        &&p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging.class)!=null,
                        "native beneficial recharge on both players even without FF");
                check(positive(k)?h.HP==60&&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)==null:
                        h.HP<60&&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)!=null,
                        "positive excludes caster injury; negative retains original self shock");
                check(consent(k)?p.HP<100&&p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)!=null:
                        p.HP==100&&p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)==null,
                        "actual peer shock requires bilateral consent");
            }else{
                java.util.TreeSet<Integer> actual=new java.util.TreeSet<>();
                for(Char sh:sheep(r).values()){
                    check(actual.add(sh.pos)&&sh.alignment==Char.Alignment.NEUTRAL&&CoopParty.summonOwner(sh)==null
                            &&ElementalStrikeSmoke.deadline(sh)>=own+4f&&ElementalStrikeSmoke.deadline(sh)<own+8f,
                            "actual native neutral flock lifespan 6 +/- 2 and unique occupancy");
                }
                check(expected.size()>10&&actual.equals(expected)&&a.HP==480&&w.HP==500&&h.HP==60&&p.HP==100,
                        "entire native two-cell flock, no fabricated damage");
            }
            check(r.party.combatStats().run(seat).dealt-dealt==480-a.HP+500-w.HP
                    &&r.party.combatStats().run(1-seat).dealt==other,"exact actual enemy losses solely true caster");
            return proof(r,seat,ids);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-wondrous-impact-"),"0.3.2fix1",1006);
            if("read".equals(mode)||"after".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+("after".equals(mode)?"-after":"")));
                    CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    ElementalFatalSmoke.connect(r);Bundle b=store.read().getBundle("impact");verify(r,seat,b);
                    if("read".equals(mode)){Bundle root=r.checkpoint();root.put("impact",b);
                        try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-after"))){out.write(root);}
                    }
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,k);Bundle b=cast(r,seat,k,c);Bundle root=r.checkpoint();root.put("impact",b);
                    try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(root);}
                }
            }
            System.out.println("PASS native Wondrous "+k+" actual null-origin impact "+mode+" seat "+seat);
        }
    }

    /** Actual null-origin water, radial fire and reciprocal native cold. */
    public static final class ElementalWondrousTemperatureSmoke {
        public static boolean fire(String k){return k.contains("FireBall");}
        public static boolean water(String k){return k.contains("Geyser");}
        public static boolean burnTarget(String k){return !k.contains("FreezeTarget");}
        public static boolean positive(String k){return k.startsWith("Positive");}
        public static boolean unsafe(String k){return k.endsWith("Unsafe");}
        public static boolean consent(String k){return k.endsWith("Peer");}
        public static int victimCell(String k,int c,int w){return consent(k)?c+(water(k)?w:-w):c;}
        public static int grass(String k,int c,int w){return victimCell(k,c,w)+(fire(k)?3:w+1);}
        public static int spread(String k,int c,int w){return grass(k,c,w)+1;}
        static void seedFires(CoopGeneratedRun r,Hero h,Char a,Hero p,int grass){
            Level.set(grass,Terrain.GRASS);
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(Fire.seedFromCast(grass,4,h));
            for(Char ch:new Char[]{a,p}){
                Burning b=Buff.affect(ch,Burning.class);b.reigniteFrom(ch,h);
                Actor.rebaseCoopActor(b,Math.max(0,h.cooldown())+20f);
            }
            Actor.rebaseCoopActor(r.floor.blobs.get(Fire.class),Math.max(0,h.cooldown())+20f);
        }
        public static int fixture(CoopGeneratedRun r,int seat,String k)throws Exception{
            int c=ElementalWondrousAreaSmoke.fixture(r,seat,k),w=r.floor.width();
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char a=Actor.findChar(c);
            if(consent(k)){
                a.pos=victimCell(k,c,w);p.pos=c-1+(water(k)?2*w:-2*w);
                if(water(k)){
                    // Open the real outward two-cell peer path, avoiding
                    // a prior collision draw before the center's native coin.
                    for(int d=1;d<=2;d++){
                        int n=p.pos+d*(w-1);
                        check(r.floor.insideMap(n)&&r.floor.traps.get(n)==null&&r.floor.plants.get(n)==null
                                &&r.floor.heaps.get(n)==null&&r.floor.getTransition(n)==null&&Actor.findChar(n)==null,
                                "isolated native outward water path");
                        Level.set(n,Terrain.EMPTY);
                    }
                    int wall=p.pos+3*(w-1);
                    if(r.floor.insideMap(wall)){
                        check(r.floor.traps.get(wall)==null&&r.floor.plants.get(wall)==null
                                &&r.floor.heaps.get(wall)==null&&r.floor.getTransition(wall)==null&&Actor.findChar(wall)==null,
                                "actual isolated water collision wall");
                        Level.set(wall,Terrain.WALL);
                    }
                }
            }
            int grass=grass(k,c,w),spread=spread(k,c,w);
            if(water(k)){
                seedFires(r,h,a,p,grass);
                if(unsafe(k)) {
                    // A live concealed trap within the potential water
                    // conversion domain, on the random radial path.
                    int danger=a.pos+2; r.floor.setTrap(new com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap().hide(),danger);
                    Level.set(danger,Terrain.SECRET_TRAP);
                }
            }else if(fire(k)){
                Level.set(grass,Terrain.GRASS);Level.set(spread,Terrain.GRASS);
                Level.set(h.pos,Terrain.GRASS);Level.set(p.pos,Terrain.GRASS);
                if(unsafe(k)){
                    // Actual concealed trap on a flammable leaf outside
                    // the initial radius, reached only by deferred spread.
                    r.floor.setTrap(new com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap().hide(),spread);
                }
            }else{
                // Original Frost has access to the actual top-level
                // owner backpack; a safe or unadapted bottle remains in
                // the complete candidate set, never silently filtered.
                Potion bottle=unsafe(k)?new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfParalyticGas():new PotionOfHealing();
                bottle.quantity(2);
                check(bottle.collect(h.belongings.backpack)&&h.belongings.backpack.items.contains(bottle),"actual owned native freeze candidate");
                Potion other=new PotionOfHealing();other.quantity(2);check(other.collect(p.belongings.backpack),"independent peer freeze candidate");
                if(burnTarget(k)&&!positive(k)&&!unsafe(k)){
                    // Native initial Frost turns off prior Burning.
                    Burning b=Buff.affect(h,Burning.class);b.reigniteFrom(h,h);
                    Actor.rebaseCoopActor(b,Math.max(0,h.cooldown())+20f);
                }
            }
            ready(r,h);float due=Math.max(0,h.cooldown());Actor.rebaseCoopActor(p,due+.125f);
            for(Char mob:Actor.chars())if(mob instanceof Rat){Actor.rebaseCoopActor(mob,due+30f+mob.pos%3);ElementalWitnessSmoke.fov(r,mob);}
            r.party.refreshVision();
            check(ElementalFlameSmoke.cone(h,c-1).cells.contains(a.pos)
                    &&(!consent(k)||!ElementalFlameSmoke.cone(h,c-1).cells.contains(p.pos)),"exact single recipient and consented collateral outside cone");
            ElementalWondrousAreaSmoke.selectionState(h,a,k);return c;
        }
        static int qty(Hero h,Class<?> type){
            int n=0;for(Item it:h.belongings.backpack.items)if(it.getClass()==type)n+=it.quantity();return n;
        }
        static int fireQty(int cell){return Blob.volumeAt(cell,Fire.class);}
        static Bundle proof(CoopGeneratedRun r,int seat,Bundle ids){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Bundle b=ElementalDisplacementSmoke.proof(r,seat,ids);int[] id=ids.getIntArray("ids");
            b.put("hHp",h.HP);b.put("hPos",h.pos);b.put("terrain",r.floor.map.clone());b.put("grass",ids.getInt("grass"));
            b.put("heal",qty(h,PotionOfHealing.class));b.put("peerHeal",qty(p,PotionOfHealing.class));
            b.put("gas",qty(h,com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfParalyticGas.class));
            Fire f=(Fire)r.floor.blobs.get(Fire.class);
            b.put("fire",f==null||f.cur==null?new int[r.floor.length()]:f.cur.clone());
            b.put("fireOwner",f==null||f.provenOwnerAt(ids.getInt("grass"))==null?0:f.provenOwnerAt(ids.getInt("grass")).id());
            Char[] targets={h,p,Actor.findCharById(id[0]),Actor.findCharById(id[1])};
            for(int i=0;i<targets.length;i++){
                Char ch=targets[i];Burning burn=ch.buff(Burning.class);Frost frost=ch.buff(Frost.class);
                b.put("burn"+i,burn!=null);b.put("burnOwner"+i,burn==null||burn.responsibleChar(ch)==null?0:burn.responsibleChar(ch).id());
                b.put("frost"+i,frost==null?0f:frost.cooldown());b.put("paralysed"+i,ch.paralysed);
            }
            return b;
        }
        static void verify(CoopGeneratedRun r,int seat,Bundle b){
            ElementalDisplacementSmoke.verify(r,seat,b);Bundle a=proof(r,seat,b);
            for(String key:new String[]{"hHp","hPos","heal","peerHeal","gas","fireOwner"})check(a.getInt(key)==b.getInt(key),"native persisted "+key);
            for(String key:new String[]{"terrain","fire"})check(java.util.Arrays.equals(a.getIntArray(key),b.getIntArray(key)),"actual native persisted "+key);
            for(int i=0;i<4;i++){
                check(a.getBoolean("burn"+i)==b.getBoolean("burn"+i)&&a.getInt("burnOwner"+i)==b.getInt("burnOwner"+i)
                        &&a.getInt("paralysed"+i)==b.getInt("paralysed"+i),"native status origin and paralysis persistence");
                ElementalBasicCurseSmoke.close(a.getFloat("frost"+i),b.getFloat("frost"+i),"native Frost deadline");
            }
        }
        static Bundle cast(CoopGeneratedRun r,int seat,String k,int c)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ready(r,h);
            int w=r.floor.width(),cell=victimCell(k,c,w),grass=grass(k,c,w);
            Char a=Actor.findChar(cell),witness=Actor.findChar(c-3);
            Bundle ids=new Bundle();ids.put("ids",new int[]{a.id(),witness.id(),0});ids.put("c",c);ids.put("grass",grass);
            if(consent(k))CoopWandAreaSmoke.allowFriendlyFire(r);
            long rng=ElementalWondrousAreaSmoke.selectionState(h,a,k),hSpend=h.actionSpendCount(),pSpend=p.actionSpendCount();
            float charge=ElementalStrikeSmoke.armor(h).charge,own=ElementalStrikeSmoke.deadline(h),peer=ElementalStrikeSmoke.deadline(p),delay=h.attackDelay();
            long dealt=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            Bundle before=proof(r,seat,ids);
            check(ElementalStrike.canAimForCoop(h,c-1)!=unsafe(k)&&com.watabou.utils.Random.coopBaseState()==rng,
                    "pure exact original water/fire/cold safety preview "+k);
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,!unsafe(k));
            if(unsafe(k)){
                verify(r,seat,before);
                check(h.actionSpendCount()==hSpend&&p.actionSpendCount()==pSpend&&h.invisible>0
                        &&com.watabou.utils.Random.coopBaseState()==rng,"unsafe chosen effect rejects all time, resource, RNG and world mutation");
                return before;
            }
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.armor(h).charge,charge-25f,"exact actual charge");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),own+delay,"one owner native delay");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(p),peer,"independent peer time");
            check(p.actionSpendCount()==pSpend,"no peer action debt");
            if(water(k)){
                check(a.pos==cell+2&&r.floor.map[grass]==Terrain.WATER&&r.floor.map[cell]==Terrain.WATER&&fireQty(grass)==0
                        &&a.buff(Burning.class)==null&&p.buff(Burning.class)==null,"actual native center direction/2 cells, water, fire and status extinguishing: "+a.pos+" expected "+(cell+2)+" peer "+p.pos+" expected start "+before.getInt("peerPos")+" water "+r.floor.map[grass]+"/"+r.floor.map[cell]+" fire "+fireQty(grass)+" burn "+a.buff(Burning.class)+"/"+p.buff(Burning.class));
                check(consent(k)?p.pos!=before.getInt("peerPos"):p.pos==before.getInt("peerPos"),"actual water knockback consent, beneficial extinguishing is independent");
                check(h.HP==60&&a.HP==480&&witness.HP==500
                        &&(consent(k)?p.HP>=96&&p.HP<=98&&p.buff(Paralysis.class)!=null:p.HP==100),
                        "actual non-fiery native water cause: only consented two-cell wall collision injures/paralyses peer, HP="+p.HP);
            }else if(fire(k)){
                check(a.HP<480&&a.buff(Burning.class)!=null&&a.buff(Burning.class).responsibleChar(a)==h&&fireQty(grass)==4
                        &&((Fire)r.floor.blobs.get(Fire.class)).provenOwnerAt(grass)==h
                        &&fireQty(spread(k,c,w))==0,"actual native radial fire, direct damage and initial attributable seed; outside edge initially unseeded");
                check(positive(k)?h.HP==60&&h.buff(Burning.class)==null&&fireQty(h.pos)==0:
                        h.HP<60&&h.buff(Burning.class)!=null&&fireQty(h.pos)==4,"native positive excludes entire allied occupied initial cell; negative self fire");
                check(consent(k)&&!positive(k)?p.HP<100&&p.buff(Burning.class)!=null:p.HP==100&&p.buff(Burning.class)==null,
                        "actual bilateral FF collateral policy and original positive exclusion");
            }else{
                check(a.HP==480&&h.HP==60&&p.HP==100&&witness.HP==500,"reciprocal statuses do not invent direct damage");
                check(burnTarget(k)?a.buff(Burning.class)!=null&&a.buff(Burning.class).responsibleChar(a)==h&&a.buff(Frost.class)==null:
                        a.buff(Frost.class)!=null&&a.paralysed>0&&a.buff(Burning.class)==null,"actual original single coin target status");
                check(positive(k)?h.buff(Frost.class)==null&&h.buff(Burning.class)==null:
                        burnTarget(k)?h.buff(Frost.class)!=null&&h.paralysed>0&&h.buff(Burning.class)==null:
                                h.buff(Burning.class)!=null&&h.buff(Burning.class).responsibleChar(h)==h,"positive only omits caster status; exact native reciprocal sign");
                check(qty(h,PotionOfHealing.class)==before.getInt("heal")-(!positive(k)&&burnTarget(k)?1:0)
                        &&qty(p,PotionOfHealing.class)==before.getInt("peerHeal"),"actual native Frost breaks exactly one owner bottle and not peer");
            }
            check(r.party.combatStats().run(seat).dealt-dealt==480-a.HP+500-witness.HP
                    &&r.party.combatStats().run(1-seat).dealt==other,"exact actual enemy losses, only caster credited");
            return proof(r,seat,ids);
        }
        static void deferred(CoopGeneratedRun r,int seat,String k,Bundle b){
            if(unsafe(k)||water(k)||!fire(k)&&!burnTarget(k))return;
            Hero h=r.party.heroes()[seat];Char a=Actor.findCharById(b.getIntArray("ids")[0]);
            int hp=a.HP,spread=spread(k,b.getInt("c"),r.floor.width());long before=r.party.combatStats().run(seat).dealt,peer=r.party.combatStats().run(1-seat).dealt;
            for(int i=0;a.HP==hp||fire(k)&&fireQty(spread)==0;i++){
                check(i<200,"actual scheduled native burning pulse and fire spread");
                CoopWandAreaSmoke.next(r);
            }
            check(a.HP<hp&&r.party.combatStats().run(seat).dealt>before&&r.party.combatStats().run(1-seat).dealt==peer,
                    "actual deferred native burning damage attributed solely to real caster after restore");
            if(fire(k))check(((Fire)r.floor.blobs.get(Fire.class)).provenOwnerAt(spread)==h,
                    "actual previously unseeded radius-four grass spread uses same original owner");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-wondrous-temperature-"),"0.3.2fix1",1006);
            if("read".equals(mode)||"after".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+("after".equals(mode)?"-after":"")));
                    CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    ElementalFatalSmoke.connect(r);Bundle b=store.read().getBundle("temperature");verify(r,seat,b);
                    if("read".equals(mode)){Bundle root=r.checkpoint();root.put("temperature",b);
                        try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-after"))){out.write(root);}
                    }else deferred(r,seat,k,b);
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,k);Bundle b=cast(r,seat,k,c);Bundle root=r.checkpoint();root.put("temperature",b);
                    try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(root);}
                }
            }
            System.out.println("PASS actual native Wondrous "+k+" "+mode+" seat "+seat);
        }
    }

    /** Real native sheep replacement, five-color null-origin fallback,
     * cosmetic authority appearance, and multiplayer-safe faux crash. */
    public static final class ElementalWondrousIdentitySmoke {
        public static boolean sheep(String k){return k.contains("SheepPolymorph");}
        public static boolean colors(String k){return k.contains("ConeOfColors");}
        public static boolean disguise(String k){return k.contains("HeroShapeShift");}
        public static boolean unsafe(String k){return k.contains("Unsafe");}
        public static boolean peer(String k){return k.endsWith("Peer");}
        public static boolean positive(String k){return k.startsWith("Positive");}
        public static int element(String k){return k.contains("Fire")?0:k.contains("Frost")?1:k.contains("Poison")?2:k.contains("Ooze")?3:4;}
        static final Class<? extends Buff>[] STATUS=new Class[]{Burning.class,Frost.class,Poison.class,Ooze.class,Paralysis.class};
        public static String status(String k){return STATUS[element(k)].getSimpleName();}
        static com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeroDisguise disguise(Hero h){
            return h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeroDisguise.class);
        }
        static int qty(Hero h,Class<?> type){return ElementalWondrousTemperatureSmoke.qty(h,type);}
        public static int fixture(CoopGeneratedRun r,int seat,String k)throws Exception{
            int c=ElementalWondrousAreaSmoke.fixture(r,seat,k);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char a=Actor.findChar(c);
            if(peer(k)){
                r.floor.mobs.remove(a);Actor.remove(a);p.pos=c;a=p;
                Potion bottle=unsafe(k)?new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfParalyticGas():new PotionOfHealing();
                bottle.quantity(2);check(bottle.collect(p.belongings.backpack)&&p.belongings.backpack.items.contains(bottle),"actual peer top-level freeze bottle");
            }
            if(sheep(k)&&unsafe(k))r.floor.locked=true;
            if(colors(k)&&element(k)==0&&unsafe(k)){
                Level.set(c+1,Terrain.GRASS);r.floor.setTrap(new com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap().hide(),c+1);
            }
            ready(r,h);float due=Math.max(0,h.cooldown());Actor.rebaseCoopActor(p,due+.125f);
            for(Char mob:Actor.chars())if(mob instanceof Rat){Actor.rebaseCoopActor(mob,due+30f+mob.pos%3);ElementalWitnessSmoke.fov(r,mob);}
            r.party.refreshVision();
            check(ElementalFlameSmoke.cone(h,c-1).cells.contains(a.pos),"actual native single recipient");
            ElementalWondrousAreaSmoke.selectionState(h,a,k);return c;
        }
        static Bundle expectedAppearance(Hero h,Char a)throws Exception{
            java.lang.reflect.Method selector=com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand.class.getDeclaredMethod(
                    "randomValidEffect",Item.class,Char.class,Ballistica.class,boolean.class,boolean.class);
            selector.setAccessible(true);long state=com.watabou.utils.Random.coopBaseState();
            try{
                boolean pos=com.watabou.utils.Random.Float()<com.shatteredpixel.shatteredpixeldungeon.items.trinkets.WondrousResin.positiveCurseEffectChance(h);
                com.watabou.utils.Random.Float();
                Object effect=selector.invoke(null,null,h,new Ballistica(h.pos,a.pos,Ballistica.STOP_TARGET),pos,h.randomMode);
                check("HeroShapeShift".equals(effect.getClass().getSimpleName()),"actual selected appearance effect");
                HeroClass face;int skin;
                do{face=com.watabou.utils.Random.oneOf(HeroClass.values());skin=com.watabou.utils.Random.Int(face.getSkinNums());}
                while(face==h.heroClass||face==HeroClass.RATKING);
                Bundle out=new Bundle();out.put("appearance",face);out.put("skin",skin);return out;
            }finally{com.watabou.utils.Random.restoreCoopBase(state);}
        }
        static Bundle proof(CoopGeneratedRun r,int seat,Bundle ids){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Char a=Actor.findCharById(ids.getInt("victim")),outside=Actor.findCharById(ids.getInt("outside"));
            Bundle b=new Bundle();b.put("victim",ids.getInt("victim"));b.put("outside",ids.getInt("outside"));b.put("c",ids.getInt("c"));
            b.put("hp",a==null?-1:a.HP);b.put("outsideHp",outside.HP);b.put("hHp",h.HP);b.put("pHp",p.HP);
            b.put("hPos",h.pos);b.put("pPos",p.pos);b.put("kills",com.shatteredpixel.shatteredpixeldungeon.Statistics.enemiesSlain);
            b.put("hExp",h.exp);b.put("pExp",p.exp);b.put("ownerDealt",r.party.combatStats().run(seat).dealt);b.put("peerDealt",r.party.combatStats().run(1-seat).dealt);
            b.put("charge",ElementalStrikeSmoke.armor(h).charge);b.put("own",ElementalStrikeSmoke.deadline(h));b.put("peer",ElementalStrikeSmoke.deadline(p));b.put("terrain",r.floor.map.clone());
            b.put("peerHeal",qty(p,PotionOfHealing.class));b.put("peerGas",qty(p,com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfParalyticGas.class));
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeroDisguise d=disguise(h);
            b.put("appearance",d==null?"":d.getDisguise().name());b.put("skin",d==null?0:d.getSkin());b.put("magic",d!=null&&d.isMagicGirlDisguise());
            b.put("disguiseDue",d==null?0f:ElementalStrikeSmoke.deadline(d));b.put("peerDisguise",disguise(p)!=null);
            for(int i=0;i<STATUS.length;i++){
                Buff status=a==null?null:a.buff(STATUS[i]);b.put("status"+i,status!=null);
                b.put("statusDue"+i,status==null?0f:ElementalStrikeSmoke.deadline(status));
                b.put("statusOwner"+i,status instanceof Burning&&((Burning)status).responsibleChar(a)!=null?((Burning)status).responsibleChar(a).id():
                        status instanceof Poison&&((Poison)status).responsibleChar(a)!=null?((Poison)status).responsibleChar(a).id():
                        status instanceof Ooze&&((Ooze)status).provenOwner()!=null?((Ooze)status).provenOwner().id():0);
            }
            java.util.TreeMap<Integer,Char> flock=ElementalWondrousImpactSmoke.sheep(r);b.put("sheepCount",flock.size());
            if(!flock.isEmpty()){
                Char sh=flock.firstEntry().getValue();check(sh.alignment==Char.Alignment.NEUTRAL&&CoopParty.summonOwner(sh)==null,"actual neutral unowned replacement");
                b.put("sheepId",sh.id());b.put("sheepCell",sh.pos);b.put("sheepDue",ElementalStrikeSmoke.deadline(sh));
            }
            return b;
        }
        static void verify(CoopGeneratedRun r,int seat,Bundle b){
            Bundle a=proof(r,seat,b);
            for(String key:new String[]{"hp","outsideHp","hHp","pHp","hPos","pPos","kills","hExp","pExp","peerHeal","peerGas","skin","sheepCount","sheepId","sheepCell"})
                check(a.getInt(key)==b.getInt(key),"actual native persisted "+key);
            for(String key:new String[]{"ownerDealt","peerDealt"})check(a.getLong(key)==b.getLong(key),"actual native persisted "+key);
            for(String key:new String[]{"charge","own","peer","disguiseDue","sheepDue"})ElementalBasicCurseSmoke.close(a.getFloat(key),b.getFloat(key),"native persisted "+key);
            check(a.getString("appearance").equals(b.getString("appearance"))&&a.getBoolean("magic")==b.getBoolean("magic")&&a.getBoolean("peerDisguise")==b.getBoolean("peerDisguise")
                    &&java.util.Arrays.equals(a.getIntArray("terrain"),b.getIntArray("terrain")),"exact persisted appearance and terrain");
            for(int i=0;i<STATUS.length;i++){
                check(a.getBoolean("status"+i)==b.getBoolean("status"+i)&&a.getInt("statusOwner"+i)==b.getInt("statusOwner"+i),"actual persisted color source");
                ElementalBasicCurseSmoke.close(a.getFloat("statusDue"+i),b.getFloat("statusDue"+i),"actual persisted status due");
            }
            if(disguise(r.party.heroes()[seat])!=null){
                Hero h=r.party.heroes()[seat];
                check(h.heroClass==HeroClass.DUELIST&&h.armorAbility instanceof ElementalStrike&&h.name().equals(disguise(h).getDisguise().title()),
                        "real identity and power remain owner; display name only is native face");
            }
        }
        static Bundle cast(CoopGeneratedRun r,int seat,String k,int c)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ready(r,h);Char a=Actor.findChar(c),outside=Actor.findChar(c-3);
            Bundle ids=new Bundle();ids.put("victim",a.id());ids.put("outside",outside.id());ids.put("c",c);
            if(peer(k))CoopWandAreaSmoke.allowFriendlyFire(r);
            long rng=ElementalWondrousAreaSmoke.selectionState(h,a,k),hSpend=h.actionSpendCount(),pSpend=p.actionSpendCount();
            Bundle before=proof(r,seat,ids),appearance=disguise(k)?expectedAppearance(h,a):null;float delay=h.attackDelay();
            check(ElementalStrike.canAimForCoop(h,c-1)!=unsafe(k)&&com.watabou.utils.Random.coopBaseState()==rng,"actual native selection safety preview "+k);
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,!unsafe(k));
            if(unsafe(k)){
                verify(r,seat,before);
                check(h.actionSpendCount()==hSpend&&p.actionSpendCount()==pSpend&&com.watabou.utils.Random.coopBaseState()==rng,
                        "unadapted native replacement or color callback rejected atomically");
                return before;
            }
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.armor(h).charge,before.getFloat("charge")-25f,"single charge");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),before.getFloat("own")+delay,"one native owner action debt");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(p),before.getFloat("peer"),"independent teammate clock");
            check(p.actionSpendCount()==pSpend&&h.HP==60&&outside.HP==500,"no other actor clock or physical-Wand cone hit");
            if(sheep(k)){
                Char sh=Actor.findChar(c);
                check(Actor.findById(a.id())==null&&a.HP==0&&!r.floor.mobs.contains(a)&&sh instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep
                        &&sh.alignment==Char.Alignment.NEUTRAL&&CoopParty.summonOwner(sh)==null&&ElementalWondrousImpactSmoke.sheep(r).size()==1
                        &&ElementalStrikeSmoke.deadline(sh)>=before.getFloat("own")+8f&&ElementalStrikeSmoke.deadline(sh)<before.getFloat("own")+12f,
                        "actual native no-damage destroy replacement, exact neutral 10+/-2 sheep");
                check(com.shatteredpixel.shatteredpixeldungeon.Statistics.enemiesSlain==before.getInt("kills")+1&&r.floor.heaps.get(c)==null
                        &&h.exp==before.getInt("hExp")&&p.exp==before.getInt("pExp")+((Rat)a).EXP,
                        "native shared level-eligible progression once, ordinary target no fabricated loot");
            }else if(colors(k)){
                boolean affect=!peer(k)||!positive(k);
                check(affect?a.HP<before.getInt("hp")&&a.buff(STATUS[element(k)])!=null:a.HP==before.getInt("hp")&&a.buff(STATUS[element(k)])==null,
                        "exact actual null-origin five-color selected native harm/status and positive allied exclusion");
                for(int i=0;i<STATUS.length;i++)if(i!=element(k))check(a.buff(STATUS[i])==null,"no different color/status substituted");
                if(affect&&element(k)==0)check(a.buff(Burning.class).responsibleChar(a)==h,"native fire true owner");
                if(affect&&element(k)==2)check(a.buff(Poison.class).responsibleChar(a)==h,"native poison true owner");
                if(affect&&element(k)==3)check(a.buff(Ooze.class).provenOwner()==h,"native ooze true owner");
                check(qty(p,PotionOfHealing.class)==before.getInt("peerHeal")-(affect&&peer(k)&&element(k)==1?1:0),"one actual peer potion lost only to consented Frost");
            }else if(disguise(k)){
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeroDisguise face=disguise(h);
                check(face!=null&&face.getDisguise()==appearance.getEnum("appearance",HeroClass.class)&&face.getSkin()==appearance.getInt("skin")
                        &&!face.isMagicGirlDisguise()&&disguise(p)==null&&h.heroClass==HeroClass.DUELIST&&h.armorAbility instanceof ElementalStrike
                        &&h.name().equals(face.getDisguise().title()),"real original RNG-selected appearance, actual power/class and other seat unchanged");
                ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(face),before.getFloat("own")+1000f,"native appearance duration");
                check(a.HP==480&&p.HP==100,"native cosmetic effect no harm");
            }else{
                check("AbortRetryFail".equals(ElementalWondrousAreaSmoke.selected(k))&&a.HP==480&&p.HP==100
                        &&disguise(h)==null&&ElementalWondrousImpactSmoke.sheep(r).isEmpty()&&java.util.Arrays.equals(before.getIntArray("terrain"),r.floor.map),
                        "multiplayer cosmetic faux crash settles exactly one action without world mutation or process exit");
            }
            long loss=colors(k)&&!peer(k)?before.getInt("hp")-a.HP:0;
            check(r.party.combatStats().run(seat).dealt-before.getLong("ownerDealt")==loss&&r.party.combatStats().run(1-seat).dealt==before.getLong("peerDealt"),
                    "only actual hostile direct damage, no synthetic replacement damage or other credit");
            return proof(r,seat,ids);
        }
        static void after(CoopGeneratedRun r,int seat,String k,Bundle b){
            if(unsafe(k))return;
            Hero h=r.party.heroes()[seat];
            if(sheep(k)){
                int id=b.getInt("sheepId");for(int i=0;Actor.findById(id)!=null;i++){check(i<500,"actual sheep scheduled expiry");CoopWandAreaSmoke.next(r);}
                check(Actor.findById(b.getInt("victim"))==null,"native replaced enemy does not return");
            }else if(disguise(k)){
                // Test-only time shortening after exact full-duration restores;
                // expiry itself still executes the real scheduled buff.
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeroDisguise d=disguise(h);
                d.shortenDuration(999);
                for(int i=0;disguise(h)!=null;i++){check(i<100,"actual native appearance expiry after controlled time shortening");CoopWandAreaSmoke.next(r);}
                check(h.heroClass==HeroClass.DUELIST&&h.armorAbility instanceof ElementalStrike,"expiration restores display without class mutation");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-wondrous-identity-"),"0.3.2fix1",1006);
            if("read".equals(mode)||"after".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+("after".equals(mode)?"-after":"")));
                    CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    ElementalFatalSmoke.connect(r);Bundle b=store.read().getBundle("identity");verify(r,seat,b);
                    if("read".equals(mode)){Bundle root=r.checkpoint();root.put("identity",b);
                        try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-after"))){out.write(root);}
                    }else after(r,seat,k,b);
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,k);Bundle b=cast(r,seat,k,c);Bundle root=r.checkpoint();root.put("identity",b);
                    try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(root);}
                }
            }
            System.out.println("PASS native Wondrous "+k+" "+mode+" seat "+seat);
        }
    }


    public static final class ElementalWondrousSpawnSmoke {
        public static boolean areaKind(String k){return k.contains("RandomArea");}
        public static boolean plant(String k){return k.contains("RandomPlant");}
        public static boolean positive(String k){return k.startsWith("Positive");}
        public static boolean unsafe(String k){return k.endsWith("Unsafe");}
        public static boolean consent(String k){return k.endsWith("Peer")||k.contains("BottleUnsafe");}
        public static int area(String k){return k.contains("Fire")?0:k.contains("Cold")?1:2;}
        public static String hazard(String k){return area(k)==0?"Blazing":area(k)==1?"Chilling":"Shocking";}
        public static int volume(String k){return area(k)==0?2:10;}
        public static String seed(String k){return k.substring(k.indexOf("RandomPlant")+11).replace("Unsafe","");}
        public static int count(String k){return positive(k)?2:k.contains("Three")?3:k.contains("Two")?2:1;}
        static int rollCount(){return com.watabou.utils.Random.Int(2)==0?(com.watabou.utils.Random.Int(2)==0?3:2):1;}
        /** Isolated test oracle: the actual unchanged SOLO default seed
         * selector with the real caster's mode, not a replacement table. */
        static String nativeSeed(Hero h){
            Hero primary=Dungeon.hero;
            try{
                Dungeon.hero=h;
                return com.shatteredpixel.shatteredpixeldungeon.items.Generator.randomUsingDefaults(
                        com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.SEED).getClass().getEnclosingClass().getSimpleName();
            }finally{Dungeon.hero=primary;}
        }
        public static int expectedPlantImage(String k)throws Exception{
            return ((com.shatteredpixel.shatteredpixeldungeon.plants.Plant)Class.forName(
                    "com.shatteredpixel.shatteredpixeldungeon.plants."+seed(k)).getDeclaredConstructor().newInstance()).image;
        }
        public static int fixture(CoopGeneratedRun r,int seat,String k)throws Exception{
            int c=ElementalWondrousAreaSmoke.fixture(r,seat,k),w=r.floor.width();
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.randomMode=plant(k)&&positive(k);p.randomMode=!h.randomMode;
            if(consent(k)){
                // Adjacent actual collateral actor outside the sole
                // direct cone-recipient geometry when FF is enabled.
                Actor.findChar(c).pos=c+w;p.pos=c-1+2*w;c+=w;
                check(!ElementalFlameSmoke.cone(h,h.pos+1).cells.contains(p.pos)
                        &&ElementalFlameSmoke.cone(h,h.pos+1).cells.contains(c),"native area collateral outside direct cone");
            }
            if(unsafe(k)){
                if(k.contains("BottleUnsafe")){
                    Potion bottle=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfParalyticGas();
                    bottle.quantity(2);check(bottle.collect(p.belongings.backpack)&&p.belongings.backpack.items.contains(bottle),"actual peer unreviewed top-level potion");
                }else if(areaKind(k)){
                    // A real active trap among the selected native seeds.
                    Level.set(c+1,Terrain.GRASS);
                    r.floor.setTrap(new com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap().hide(),c+1);
                }else if(plant(k)){
                    Level.set(c,Terrain.WELL); // native random plant validity permits it; co-op pressure is unreviewed.
                }else r.floor.plant(new com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Seed(),c+1);
            }
            ready(r,h);float due=Math.max(0,h.cooldown());Actor.rebaseCoopActor(p,due+.125f);
            for(Char mob:Actor.chars())if(mob instanceof Rat){Actor.rebaseCoopActor(mob,due+30f+mob.pos%3);ElementalWitnessSmoke.fov(r,mob);}
            r.party.refreshVision();
            ElementalWondrousAreaSmoke.selectionState(h,Actor.findChar(c),k);return c;
        }
        public static int[] ids(CoopGeneratedRun r){
            return r.floor.mobs.stream().mapToInt(ch->ch.id()).sorted().toArray();
        }
        static Bundle proof(CoopGeneratedRun r,int seat,String k,int c,int target,int[] initial){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char a=Actor.findCharById(target);
            Bundle b=new Bundle();b.put("cell",c);b.put("target",target);b.put("initial",initial);b.put("mobs",ids(r));
            b.put("hp",a.HP);b.put("ownHp",h.HP);b.put("peerHp",p.HP);b.put("own",ElementalStrikeSmoke.deadline(h));
            b.put("peer",ElementalStrikeSmoke.deadline(p));b.put("charge",ElementalStrikeSmoke.armor(h).charge);
            b.put("terrain",r.floor.map.clone());
            b.put("peerBottle",ElementalWondrousTemperatureSmoke.qty(p,com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfParalyticGas.class));
            int[] cells=new int[9],vols=new int[9],owners=new int[9];int i=0;
            for(int delta:PathFinder.NEIGHBOURS9){
                int cell=c+delta;cells[i]=cell;
                vols[i]=Blob.volumeAt(cell,ElementalFlameSmoke.type(hazard(k)));Hero owner=ElementalFlameSmoke.proven(hazard(k),cell);
                owners[i]=owner==null?0:owner.id();i++;
            }
            b.put("cells",cells);b.put("vols",vols);b.put("owners",owners);
            com.shatteredpixel.shatteredpixeldungeon.plants.Plant pl=r.floor.plants.get(c);
            b.put("plant",pl==null?"":pl.getClass().getSimpleName());b.put("plantImage",pl==null?-1:pl.image);
            b.put("assist",a.buff(com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap.HazardAssistTracker.class)!=null);
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)if(java.util.Arrays.binarySearch(initial,m.id())<0){
                Bundle row=new Bundle();row.put("cell",m.pos);row.put("type",m.getClass().getSimpleName());
                row.put("owner",r.party.slotOf(CoopParty.summonOwner(m)));row.put("due",ElementalStrikeSmoke.deadline(m));
                b.put("spawn"+m.id(),row);
            }
            return b;
        }
        static void verify(CoopGeneratedRun r,int seat,String k,Bundle expected){
            Bundle b=proof(r,seat,k,expected.getInt("cell"),expected.getInt("target"),expected.getIntArray("initial"));
            for(String key:new String[]{"hp","ownHp","peerHp","plantImage","peerBottle"})check(b.getInt(key)==expected.getInt(key),"exact persisted "+key);
            for(String key:new String[]{"own","peer","charge"})ElementalBasicCurseSmoke.close(b.getFloat(key),expected.getFloat(key),"exact persisted "+key);
            for(String key:new String[]{"mobs","terrain","cells","vols","owners"})check(java.util.Arrays.equals(b.getIntArray(key),expected.getIntArray(key)),"exact persisted "+key);
            check(b.getString("plant").equals(expected.getString("plant"))&&b.getBoolean("assist")==expected.getBoolean("assist"),"actual native plant/trap assist persisted");
            for(int id:b.getIntArray("mobs"))if(java.util.Arrays.binarySearch(b.getIntArray("initial"),id)<0){
                Bundle x=b.getBundle("spawn"+id),y=expected.getBundle("spawn"+id);
                check(x.getString("type").equals(y.getString("type"))&&x.getInt("cell")==y.getInt("cell")&&x.getInt("owner")==y.getInt("owner"),"actual native summoned stable identity/cell/owner");
                ElementalBasicCurseSmoke.close(x.getFloat("due"),y.getFloat("due"),"actual native scheduled summon");
            }
        }
        static Bundle cast(CoopGeneratedRun r,int seat,String k,int c)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char a=Actor.findChar(c);
            if(consent(k))CoopWandAreaSmoke.allowFriendlyFire(r);
            long rng=ElementalWondrousAreaSmoke.selectionState(h,a,k),hs=h.actionSpendCount(),ps=p.actionSpendCount();
            int[] initial=ids(r);Bundle before=proof(r,seat,k,c,a.id(),initial);float delay=h.attackDelay();
            check(ElementalStrike.canAimForCoop(h,h.pos+1)!=unsafe(k)&&com.watabou.utils.Random.coopBaseState()==rng,"exact native selection preflight "+k);
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,h.pos+1,0,!unsafe(k));
            if(unsafe(k)){
                verify(r,seat,k,before);
                check(h.actionSpendCount()==hs&&p.actionSpendCount()==ps&&com.watabou.utils.Random.coopBaseState()==rng,"unsafe native full domain refused atomically");
                return before;
            }
            Bundle b=proof(r,seat,k,c,a.id(),initial);
            check(a.HP==480&&h.HP==60&&p.HP==100&&p.actionSpendCount()==ps,"original no instant native damage/peer time");
            ElementalBasicCurseSmoke.close(b.getFloat("charge"),before.getFloat("charge")-25f,"one native debit");
            ElementalBasicCurseSmoke.close(b.getFloat("own"),before.getFloat("own")+delay,"one native owner attack debt");
            ElementalBasicCurseSmoke.close(b.getFloat("peer"),before.getFloat("peer"),"no peer debt");
            if(areaKind(k)){
                for(int i=0;i<9;i++){
                    int cell=b.getIntArray("cells")[i];int vol=b.getIntArray("vols")[i];
                    check(vol==(r.floor.solid[cell]?0:volume(k))&&(vol==0||b.getIntArray("owners")[i]==h.id()),"actual native selected 3x3 trap amount and owner");
                }
                check(b.getBoolean("assist")&&r.floor.traps.get(c)==null&&java.util.Arrays.equals(initial,b.getIntArray("mobs")),"native trap activation assist, no placed trap or summons");
            }else if(plant(k)){
                check(seed(k).equals(b.getString("plant"))&&r.floor.map[c]==Terrain.GRASS&&b.getInt("plantImage")==expectedPlantImage(k),"actual precise original default seed plant and grass");
                check(java.util.Arrays.equals(initial,b.getIntArray("mobs")),"no fabricated summon");
            }else{
                check(b.getIntArray("mobs").length-initial.length==count(k),"actual original summon count");
                for(int id:b.getIntArray("mobs"))if(java.util.Arrays.binarySearch(initial,id)<0){
                    Char ch=Actor.findCharById(id);Bundle row=b.getBundle("spawn"+id);
                    check(r.floor.adjacent(c,ch.pos)&&ch.pos!=c&&ch.isAlive(),"native legal adjacent spawn");
                    if(positive(k))check(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage
                            &&CoopParty.summonOwner(ch)==h&&row.getInt("owner")==seat,"actual MirrorImage duplicates actual casting hero");
                    else check(ch.alignment==Char.Alignment.ENEMY&&CoopParty.summonOwner(ch)==null
                            &&Math.abs(row.getFloat("due")-before.getFloat("own")-2f)<.002f,"actual neutral-cause hostile mob with original two-turn delay");
                }
            }
            return b;
        }
        static void after(CoopGeneratedRun r,int seat,String k,Bundle b){
            if(unsafe(k))return;
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char a=Actor.findCharById(b.getInt("target"));int c=b.getInt("cell");
            if(areaKind(k)){
                for(int i=0;!ElementalFlameSmoke.harmful(hazard(k),a);i++){
                    check(i<200,"native area deferred tick");CoopWandAreaSmoke.next(r);
                }
                check(consent(k)?ElementalFlameSmoke.harmful(hazard(k),p):!ElementalFlameSmoke.harmful(hazard(k),p)&&p.HP==100,
                        "native area hazard respects both-seat collateral consent");
            }else if(plant(k)){
                r.floor.occupyCell(a);
                check(r.floor.plants.get(c)==null,"actual native ground pressure triggers and withers original plant");
            }else{
                for(int id:b.getIntArray("mobs"))if(java.util.Arrays.binarySearch(b.getIntArray("initial"),id)<0){
                    Char ch=Actor.findCharById(id);
                    check(ch!=null&&(positive(k)?CoopParty.summonOwner(ch)==h:ch.alignment==Char.Alignment.ENEMY),"real restored summon can enter scheduler");
                }
                for(int i=0;i<8;i++)CoopWandAreaSmoke.next(r);
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-wondrous-spawn-"),"0.3.2fix1",1006);
            if("read".equals(mode)||"after".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+("after".equals(mode)?"-after":"")));
                    CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    ElementalFatalSmoke.connect(r);Bundle b=store.read().getBundle("spawn");verify(r,seat,k,b);
                    if("read".equals(mode)){Bundle root=r.checkpoint();root.put("spawn",b);
                        try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-after"))){out.write(root);}
                    }else after(r,seat,k,b);
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,k);Bundle b=cast(r,seat,k,c);Bundle root=r.checkpoint();root.put("spawn",b);
                    try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(root);}
                }
            }
            System.out.println("PASS native Wondrous "+k+" "+mode+" seat "+seat);
        }
    }


    public static final class ElementalWondrousSelfSmoke {
        public static boolean petrify(String k){return k.contains("Petrify");}
        public static boolean unsafe(String k){return k.endsWith("Unsafe");}
        public static boolean d2(String k){return k.contains("Depth2");}
        public static boolean lock(String k){return k.endsWith("Locked");}
        static com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TimeStasis stasis(Hero h){
            return h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TimeStasis.class);
        }
        static int hunger(Hero h){return h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger.class).hunger();}
        public static int fixture(CoopGeneratedRun r,int seat,String k)throws Exception{
            if(d2(k)){
                Level prior=r.floor;
                CoopTransitionSmoke.clearThreats(r);
                com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition exit=CoopTransitionSmoke.stair(r.floor,
                        com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT);
                CoopTransitionSmoke.place(r,exit);CoopTransitionSmoke.untilHero(r);CoopTransitionSmoke.vote(r,exit);
                check(r.party.votedTransition()==exit&&r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==2,
                        "real prior transition to a genuinely generated depth 2");
                // Actual earlier-floor refusal requires an unsafe retained
                // destination, rather than an arbitrary ban on prior floors.
                if(unsafe(k)){
                    int entrance=prior.getTransition((com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type)null).cell();
                    prior.traps.put(entrance,new com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap().set(entrance));
                }
                // The existing Wondrous single ordinary-recipient gate
                // excludes unrelated special generated actors (e.g. D2
                // Sentry). Isolate the actual floor without changing gate.
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:r.floor.mobs.toArray(new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob[0]))
                    if(mob.alignment!=Char.Alignment.ENEMY){r.floor.mobs.remove(mob);Actor.remove(mob);}
            }
            int c=ElementalWondrousAreaSmoke.fixture(r,seat,k);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            if(lock(k))r.floor.seal();
            if(unsafe(k))check(Dungeon.depth==2&&!r.floor.locked&&Dungeon.interfloorTeleportAllowed()
                    &&Dungeon.returnTeleportPositionAllowed(h.pos)&&Dungeon.returnTeleportLocationAllowed(1,Dungeon.branch),
                    "the actual original negative cross-floor weight is nonzero, not same-floor fallback");
            if(lock(k))check(!Dungeon.interfloorTeleportAllowed(),"actual sealed level makes original local fallback");
            if(petrify(k)){
                // Actual non-starving hunger state, enough to witness the native compensation.
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger hg=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger.class);
                hg.affectHunger(hg.hunger()-180,true);
            }
            ready(r,h);float due=Math.max(0,h.cooldown());Actor.rebaseCoopActor(p,due+.125f);
            for(Char mob:Actor.chars())if(mob instanceof Rat){Actor.rebaseCoopActor(mob,due+30f+mob.pos%3);ElementalWitnessSmoke.fov(r,mob);}
            r.party.refreshVision();
            ElementalWondrousAreaSmoke.selectionState(h,Actor.findChar(c),k);return c;
        }
        static Bundle proof(CoopGeneratedRun r,int seat,int target,int outside){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Char a=Actor.findCharById(target),w=Actor.findCharById(outside);
            Bundle b=new Bundle();b.put("target",target);b.put("outside",outside);
            b.put("targetHp",a.HP);b.put("targetPos",a.pos);b.put("outsideHp",w.HP);b.put("outsidePos",w.pos);
            b.put("hPos",h.pos);b.put("pPos",p.pos);b.put("hHp",h.HP);b.put("pHp",p.HP);
            b.put("hunger",hunger(h));b.put("peerHunger",hunger(p));b.put("hParalysed",h.paralysed);b.put("pParalysed",p.paralysed);
            b.put("hInvisible",h.invisible);b.put("pInvisible",p.invisible);b.put("hStasis",stasis(h)!=null);b.put("pStasis",stasis(p)!=null);
            b.put("stasisDue",stasis(h)==null?0f:ElementalStrikeSmoke.deadline(stasis(h)));
            b.put("charge",ElementalStrikeSmoke.armor(h).charge);b.put("own",ElementalStrikeSmoke.deadline(h));b.put("peer",ElementalStrikeSmoke.deadline(p));
            b.put("depth",Dungeon.depth);b.put("branch",Dungeon.branch);b.put("locked",r.floor.locked);b.put("terrain",r.floor.map.clone());
            return b;
        }
        static void verifyStasisHud(Hero h,Hero p){
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TimeStasis nativeBuff=stasis(h);
            int rows=0;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.Row row:
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.capture(h).rows)
                if(row.icon==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.TIME){
                    check(nativeBuff!=null&&row.name.equals(nativeBuff.name())
                            &&row.description.equals(nativeBuff.desc())&&row.mode.equals("NATIVE")&&!row.description.contains("%s"),
                            "actual localized private native stasis explanation : "+row.name+" / "+row.description+" / "+row.mode
                                    +" vs "+(nativeBuff==null?"null":nativeBuff.name()+" / "+nativeBuff.desc()));
                    ElementalBasicCurseSmoke.close(row.turns,nativeBuff.remainingTurns(),"actual personal stasis remaining, no fake duration");
                    check(row.metric.equals(Integer.toString((int)Math.ceil(row.turns))),"native metric is same real countdown");
                    rows++;
                }
            check(rows==(nativeBuff==null?0:1),"exact native self countdown row");
            for(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.Row row:
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.capture(p).rows)
                check(row.icon!=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.TIME,"no peer personal countdown");
        }
        static void verify(CoopGeneratedRun r,int seat,Bundle expected){
            Bundle b=proof(r,seat,expected.getInt("target"),expected.getInt("outside"));
            verifyStasisHud(r.party.heroes()[seat],r.party.heroes()[1-seat]);
            for(String key:new String[]{"targetHp","targetPos","outsideHp","outsidePos","hPos","pPos","hHp","pHp","hunger","peerHunger",
                    "hParalysed","pParalysed","hInvisible","pInvisible","depth","branch"})
                check(b.getInt(key)==expected.getInt(key),"native persisted "+key+" "+b.getInt(key)+"/"+expected.getInt(key));
            for(String key:new String[]{"stasisDue","charge","own","peer"})
                ElementalBasicCurseSmoke.close(b.getFloat(key),expected.getFloat(key),"native persisted "+key);
            for(String key:new String[]{"hStasis","pStasis","locked"})check(b.getBoolean(key)==expected.getBoolean(key),"native persisted "+key);
            check(java.util.Arrays.equals(b.getIntArray("terrain"),expected.getIntArray("terrain")),"exact native persisted settled floor");
        }
        static Bundle cast(CoopGeneratedRun r,int seat,String k,int c)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char a=Actor.findChar(c),w=Actor.findChar(c-3);
            long rng=ElementalWondrousAreaSmoke.selectionState(h,a,k),hs=h.actionSpendCount(),ps=p.actionSpendCount();
            Bundle before=proof(r,seat,a.id(),w.id());float delay=h.attackDelay();Level floor=r.floor;
            check(ElementalStrike.canAimForCoop(h,h.pos+1)!=unsafe(k)&&com.watabou.utils.Random.coopBaseState()==rng,"exact native self effect preflight");
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,h.pos+1,0,!unsafe(k));
            if(unsafe(k)){
                verify(r,seat,before);check(r.floor==floor&&h.actionSpendCount()==hs&&p.actionSpendCount()==ps
                        &&com.watabou.utils.Random.coopBaseState()==rng,"actual genuine cross-floor unsupported effect rejects atomically");
                return before;
            }
            Bundle b=proof(r,seat,a.id(),w.id());
            check(r.floor==floor&&Dungeon.depth==before.getInt("depth")&&h.HP==60&&p.HP==100&&a.HP==480&&w.HP==500
                    &&p.pos==before.getInt("pPos")&&a.pos==c&&w.pos==c-3&&p.actionSpendCount()==ps,"native self effect, other actors/floor unchanged");
            ElementalBasicCurseSmoke.close(b.getFloat("charge"),before.getFloat("charge")-25f,"one native debit");
            ElementalBasicCurseSmoke.close(b.getFloat("own"),before.getFloat("own")+delay,"one native owner command debt");
            ElementalBasicCurseSmoke.close(b.getFloat("peer"),before.getFloat("peer"),"independent peer clock");
            if(petrify(k)){
                check(stasis(h)!=null&&stasis(p)==null&&h.paralysed==1&&p.paralysed==0&&h.invisible==1
                        &&h.pos==before.getInt("hPos")&&hunger(h)<=before.getInt("hunger")-99
                        &&hunger(p)==before.getInt("peerHunger"),"actual native Petrify paralysis/invisibility and self-only Hunger compensation");
                ElementalBasicCurseSmoke.close(b.getFloat("stasisDue"),before.getFloat("own")+100f,"exact native 100-turn stasis");
                check(!r.party.canActivateArmorAbility(h),"real personal stasis blocks a new Crown action");
                verifyStasisHud(h,p);
            }else{
                PathFinder.buildDistanceMap(before.getInt("hPos"),r.floor.passable);
                check(h.pos!=before.getInt("hPos")&&PathFinder.distance[h.pos]<Integer.MAX_VALUE&&r.floor.traps.get(h.pos)==null
                        &&r.floor.plants.get(h.pos)==null&&stasis(h)==null,"actual native local return with connected safe caster landing, not party transition");
            }
            return b;
        }
        static void tick(CoopGeneratedRun r){
            Actor due=r.driver.due();
            if(due instanceof Hero&&((Hero)due).paralysed==0&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
            CoopTransitionSmoke.advance(r);
        }
        static void after(CoopGeneratedRun r,int seat,String k,Bundle b){
            if(unsafe(k)||!petrify(k))return;
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char a=Actor.findCharById(b.getInt("target"));
            int hp=h.HP;h.damage(12,a,DamageTag.PHYSICAL);
            check(h.HP==hp&&stasis(h)!=null,"actual native self damage immunity while petrified");
            long peerStart=p.actionSpendCount();float due=b.getFloat("stasisDue");boolean peerMoved=false;
            for(int i=0;stasis(h)!=null;i++){
                check(i<2500,"actual entire original stasis duration naturally expires at scheduler");
                tick(r);
                if(p.actionSpendCount()>peerStart)peerMoved=true;
                check(p.paralysed==0&&stasis(p)==null,"peer never inherits self stasis");
            }
            check(peerMoved&&p.actionSpendCount()>peerStart+20&&Actor.absoluteTime()+.002f>=due&&h.paralysed==0&&h.invisible==0,
                    "actual peer can advance many native moves while caster remains immobilized until native 100-turn expiry");
            verifyStasisHud(h,p);
            ready(r,h);long old=h.actionSpendCount();CoopEquipmentSmoke.act(r,h,Kind.WAIT,-1,0,true);
            check(h.actionSpendCount()>old&&stasis(h)==null,"actual caster regains native input after natural expiry");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-wondrous-self-"),"0.3.2fix1",1006);
            if("read".equals(mode)||"after".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+("after".equals(mode)?"-after":"")));
                    CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    ElementalFatalSmoke.connect(r);Bundle b=store.read().getBundle("self");verify(r,seat,b);
                    if("read".equals(mode)){Bundle root=r.checkpoint();root.put("self",b);
                        try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-after"))){out.write(root);}
                    }else after(r,seat,k,b);
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,k);Bundle b=cast(r,seat,k,c);Bundle root=r.checkpoint();root.put("self",b);
                    try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(root);}
                }
            }
            System.out.println("PASS native Wondrous "+k+" "+mode+" seat "+seat);
        }
    }


    public static final class ElementalWondrousSinkSmoke {
        public static boolean positive(String k){return k.startsWith("Positive");}
        public static boolean consent(String k){return k.endsWith("Peer");}
        static boolean feather(String k){return k.endsWith("Feather");}
        public static int fixture(CoopGeneratedRun r,int seat,String k)throws Exception{
            int c=ElementalWondrousAreaSmoke.fixture(r,seat,k);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            p.pos=c-3+r.floor.width();
            check(!ElementalFlameSmoke.cone(h,h.pos+1).cells.contains(p.pos),"collateral peer outside actual direct cone");
            check(r.floor.heaps.get(c+1)==null,"empty native loot fixture");
            r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing(),c+1);
            if(feather(k))Buff.affect(h,com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfFeatherFall.FeatherBuff.class,40f);
            r.party.refreshVision();ElementalWondrousAreaSmoke.selectionState(h,Actor.findChar(c),k);
            return c;
        }
        public static int[] nativeCells(Hero h){
            boolean[] passable=com.watabou.utils.BArray.not(Dungeon.level.solid,null);
            com.watabou.utils.BArray.or(passable,Dungeon.level.passable,passable);
            PathFinder.buildDistanceMap(h.pos,passable,5);java.util.ArrayList<Integer> cells=new java.util.ArrayList<>();
            for(int i=0;i<PathFinder.distance.length;i++)if(PathFinder.distance[i]<Integer.MAX_VALUE&&(!Dungeon.level.solid[i]||Dungeon.level.passable[i]))cells.add(i);
            return cells.stream().mapToInt(Integer::intValue).toArray();
        }
        static com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap.DelayedPit pit(Hero h){
            return h.buff(com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap.DelayedPit.class);
        }
        static Bundle cast(CoopGeneratedRun r,int seat,String k,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char a=Actor.findChar(c);
            int[] cells=nativeCells(h);float delay=h.attackDelay(),own=ElementalStrikeSmoke.deadline(h),peer=ElementalStrikeSmoke.deadline(p),charge=ElementalStrikeSmoke.armor(h).charge;
            check(java.util.Arrays.stream(cells).anyMatch(x->x==p.pos)&&java.util.Arrays.stream(cells).anyMatch(x->x==c+1),"actual peer and heap in original five-radius domain");
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,true);
            check(h.HP==60&&p.HP==100&&a.HP==480&&pit(h)!=null&&pit(p)==null,"actual delayed cast on true owner, no immediate damage");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),own+delay,"one native action debt");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(p),peer,"peer clock unchanged");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.armor(h).charge,charge-25f,"one native armor charge");
            Bundle b=new Bundle();b.put("cells",cells);b.put("a",a.id());b.put("h",h.pos);b.put("p",p.pos);b.put("c",c);
            b.put("depth",Dungeon.depth);b.put("branch",Dungeon.branch);b.put("positive",positive(k));b.put("cooldown",pit(h).cooldown());verify(r,seat,b);return b;
        }
        static void verify(CoopGeneratedRun r,int seat,Bundle b){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap.DelayedPit pit=pit(h);
            check(pit!=null&&pit(p)==null&&pit.castOwnerId()==h.id()&&pit.ignoreAllies==b.getBoolean("positive")
                    &&pit.depth==b.getInt("depth")&&pit.branch==b.getInt("branch")
                    &&java.util.Arrays.equals(pit.positions,b.getIntArray("cells")),"actual persisted complete native delay region and source/positive policy");
            ElementalBasicCurseSmoke.close(pit.cooldown(),b.getFloat("cooldown"),"actual delay persistence");
            check(h.HP==60&&p.HP==100&&h.pos==b.getInt("h")&&p.pos==b.getInt("p")
                    &&Actor.findCharById(b.getInt("a")).HP==480&&r.floor.heaps.get(b.getInt("c")+1)!=null,"no premature fall or lost heap");
        }
        static void after(CoopGeneratedRun r,int seat,String k,Bundle b){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            for(int i=0;pit(h)!=null;i++){check(i<150,"actual native scheduled pit resolves");CoopWandAreaSmoke.next(r);}
            check(Dungeon.depth==b.getInt("depth")&&Dungeon.branch==b.getInt("branch")&&h.pos==b.getInt("h")&&p.pos==b.getInt("p"),"shared floor and seats not relocated");
            check(Actor.findCharById(b.getInt("a"))==null,"actual native mob fall performed");
            check((positive(k)||feather(k)?h.HP==60&&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding.class)==null:
                    h.HP<60&&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding.class)!=null),"actual caster native fall or protection");
            check((!positive(k)&&consent(k)?p.HP<100&&p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding.class)!=null:
                    p.HP==100&&p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding.class)==null),"actual default/consent collateral");
            check((r.floor.heaps.get(b.getInt("c")+1)!=null)==positive(k),"actual original positive loot protection or fall to chasm");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-wondrous-sink-"),"0.3.2fix1",1006);
            if("read".equals(mode)||"after".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+("after".equals(mode)?"-after":"")));
                    CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    ElementalFatalSmoke.connect(r);Bundle b=store.read().getBundle("sink");verify(r,seat,b);
                    if("read".equals(mode)){Bundle root=r.checkpoint();root.put("sink",b);
                        try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-after"))){out.write(root);}
                    }else after(r,seat,k,b);
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,k);if(consent(k))CoopWandAreaSmoke.allowFriendlyFire(r);
                    Bundle b=cast(r,seat,k,c);Bundle root=r.checkpoint();root.put("sink",b);
                    try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(root);}
                }
            }
            System.out.println("PASS native Wondrous "+k+" "+mode+" seat "+seat);
        }
    }

    public static final class ElementalWondrousGoldenSmoke {
        static boolean positive(String k){return k.startsWith("Positive");}
        static boolean unsafe(String k){return k.endsWith("Unsafe");}
        static String category(Item item){
            if(item instanceof Weapon)return "Weapon";
            if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor)return "Armor";
            if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring)return "Ring";
            if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand)return "Wand";
            return "";
        }
        static String attributes(Item item){
            if(item==null)return "";
            String out=item.getClass().getName()+":"+item.level()+":"+item.cursed+":"+item.quantity();
            if(item instanceof Weapon){
                Weapon.Enchantment e=((Weapon)item).enchantment;
                out+=":"+(e==null?"":e.getClass().getName());
            }else if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor){
                com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph g=((com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor)item).glyph;
                out+=":"+(g==null?"":g.getClass().getName());
            }else if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand){
                com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand w=(com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand)item;
                out+=":"+w.curCharges+":"+w.maxCharges;
            }
            return out;
        }
        static String deck(){
            Bundle b=new Bundle();com.shatteredpixel.shatteredpixeldungeon.items.Generator.storeInBundle(b);return b.toString();
        }
        static java.util.Map<Long,Integer> ledger(Hero owner){
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon.UpgradedSetTracker t=
                    owner.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon.UpgradedSetTracker.class);
            return t==null?java.util.Collections.emptyMap():new java.util.HashMap<>(t.levelThresholds);
        }
        /** Isolated oracle uses the unchanged native SOLO spawn and prize
         * constructors with the actual caster. No actor joins the world. */
        static Bundle nativeRoll(Hero h,int c,boolean positive){
            long rng=com.watabou.utils.Random.coopBaseState();Hero prior=Dungeon.hero;
            java.util.Map<Long,Integer> oldLedger=ledger(h);
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon.UpgradedSetTracker oldTracker=
                    h.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon.UpgradedSetTracker.class);
            com.shatteredpixel.shatteredpixeldungeon.items.Generator.State state=com.shatteredpixel.shatteredpixeldungeon.items.Generator.snapshot();
            try{
                Dungeon.hero=h;
                java.util.ArrayList<Integer> candidates=new java.util.ArrayList<>();
                for(int delta:PathFinder.NEIGHBOURS8){
                    int cell=c+delta;
                    if(Dungeon.level.passable[cell]&&Actor.findChar(cell)==null)candidates.add(cell);
                }
                int cell=com.watabou.utils.Random.element(candidates);
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic mimic=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic.spawnAt(cell,
                        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldenMimic.class,false);
                mimic.items.clear();Item reward=null;
                if(!positive)do{
                    reward=com.shatteredpixel.shatteredpixeldungeon.items.Generator.randomUsingDefaults(com.watabou.utils.Random.oneOf(
                        com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.WEAPON,
                        com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.ARMOR,
                        com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.RING,
                        com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.WAND));
                }while(reward.level()<1);
                Bundle b=new Bundle();b.put("cell",cell);b.put("category",category(reward));
                b.put("attributes",attributes(reward));b.put("hp",mimic.HP);b.put("stealthy",mimic.stealthy());
                b.put("deck",deck());b.put("ledgerDelta",ledger(h).size()-oldLedger.size());return b;
            }finally{
                // Native prize may upgrade a subsequently discarded missile.
                // Restore exactly the only touched canonical-level map so
                // seed diagnostics cannot pre-create gameplay ledger entries.
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon.UpgradedSetTracker tracker=
                        h.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon.UpgradedSetTracker.class);
                if(tracker!=null){if(oldTracker==null)tracker.detach();
                    else{tracker.levelThresholds.clear();tracker.levelThresholds.putAll(oldLedger);}}
                Dungeon.hero=prior;com.shatteredpixel.shatteredpixeldungeon.items.Generator.restore(state);
                com.watabou.utils.Random.restoreCoopBase(rng);
            }
        }
        public static Bundle expected(Hero h,Char a,String k)throws Exception{
            long rng=com.watabou.utils.Random.coopBaseState();
            try{
                java.lang.reflect.Method selector=com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand.class.getDeclaredMethod(
                        "randomValidEffect",Item.class,Char.class,Ballistica.class,boolean.class,boolean.class);
                selector.setAccessible(true);
                boolean positive=com.watabou.utils.Random.Float()<com.shatteredpixel.shatteredpixeldungeon.items.trinkets.WondrousResin.positiveCurseEffectChance(h);
                check(com.watabou.utils.Random.Float()<(1f+.3f*h.pointsInTalent(Talent.STRIKING_FORCE))/2f,"actual native Wondrous proc");
                Object effect=selector.invoke(null,null,h,new Ballistica(h.pos,a.pos,Ballistica.STOP_TARGET),positive,h.randomMode);
                check(effect.getClass().getSimpleName().equals("SpawnGoldenMimic"),"actual unmodified native mimic selection");
                return nativeRoll(h,a.pos,positive);
            }finally{com.watabou.utils.Random.restoreCoopBase(rng);}
        }
        public static int fixture(CoopGeneratedRun r,int seat,String k)throws Exception{
            int c=ElementalWondrousAreaSmoke.fixture(r,seat,k);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.randomMode=k.contains("Ring")||k.contains("Wand")||k.contains("Stealthy");p.randomMode=!h.randomMode;
            Hero trinketOwner=k.contains("Stealthy")?h:p;
            com.shatteredpixel.shatteredpixeldungeon.items.trinkets.MimicTooth tooth=new com.shatteredpixel.shatteredpixeldungeon.items.trinkets.MimicTooth();
            tooth.level(2);tooth.identify();check(tooth.collect(trinketOwner.belongings.backpack)&&r.party.ownerOf(tooth)==trinketOwner,"actual personal Mimic Tooth");
            if(k.endsWith("Peer")){
                int w=r.floor.width();Actor.findChar(c).pos=c+w;p.pos=c-1+2*w;c+=w;
                check(!ElementalFlameSmoke.cone(h,h.pos+1).cells.contains(p.pos)
                        &&ElementalFlameSmoke.cone(h,h.pos+1).cells.contains(c),"actual peer outside sole native cone victim");
            }
            if(unsafe(k))r.floor.plant(new com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Seed(),c+1);
            r.party.refreshVision();ElementalWondrousAreaSmoke.selectionState(h,Actor.findChar(c),k);return c;
        }
        static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldenMimic golden(CoopGeneratedRun r){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldenMimic out=null;
            for(Char ch:r.floor.mobs)if(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldenMimic){
                check(out==null,"one native Golden Mimic");out=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldenMimic)ch;
            }
            return out;
        }
        static void verify(CoopGeneratedRun r,int seat,String k,Bundle b){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char a=Actor.findCharById(b.getInt("target"));
            check(a!=null&&a.HP==480&&h.HP==60&&p.HP==100,"actual native summon no instant inflicted harm");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),b.getFloat("own"),"exact owner timer");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(p),b.getFloat("peer"),"exact peer timer");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.armor(h).charge,b.getFloat("charge"),"exact native charge");
            check(deck().equals(b.getString("deck")),"native generator deck state persisted");
            check(ledger(h).size()==b.getInt("ownLedger")&&ledger(p).size()==b.getInt("peerLedger"),
                    "actual personal missile-set ledger persisted, other seat unchanged");
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldenMimic m=golden(r);
            if(unsafe(k)){check(m==null,"unsafe native spawn domain no mutation");return;}
            check(m!=null&&m.id()==b.getInt("id")&&Actor.findCharById(m.id())==m&&m.pos==b.getInt("cell")
                    &&m.HP==b.getInt("hp")&&m.stealthy()==b.getBoolean("stealthy"),"actual stable native Golden Mimic id/cell/stats/trinket");
            check(m.alignment==(positive(k)?Char.Alignment.ALLY:Char.Alignment.ENEMY)
                    &&(m.buff(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong.Enthralled.class)!=null)==positive(k)
                    &&CoopParty.summonOwner(m)==(positive(k)?h:null),"actual native Enthralled ownership, hostile remains unaffiliated");
            check(m.items!=null&&m.items.size()==(positive(k)?0:1)&&attributes(m.items.isEmpty()?null:m.items.get(0)).equals(b.getString("attributes")),
                    "actual native precise generated upgraded reward, no discarded bonus retained");
        }
        static Bundle cast(CoopGeneratedRun r,int seat,String k,int c)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char a=Actor.findChar(c);
            if(k.endsWith("Peer"))CoopWandAreaSmoke.allowFriendlyFire(r);
            long rng=ElementalWondrousAreaSmoke.selectionState(h,a,k),hs=h.actionSpendCount(),ps=p.actionSpendCount();
            float charge=ElementalStrikeSmoke.armor(h).charge,own=ElementalStrikeSmoke.deadline(h),peer=ElementalStrikeSmoke.deadline(p),delay=h.attackDelay();
            String oldDeck=deck();java.util.Map<Long,Integer> oldOwn=ledger(h),oldPeer=ledger(p);
            Bundle b=unsafe(k)?new Bundle():expected(h,a,k);
            check(ledger(h).equals(oldOwn)&&ledger(p).equals(oldPeer),"diagnostic native oracle restored both actual ledgers");
            check(ElementalStrike.canAimForCoop(h,h.pos+1)!=unsafe(k)&&com.watabou.utils.Random.coopBaseState()==rng&&deck().equals(oldDeck),
                    "exact native selection and pressure preflight is pure");
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,h.pos+1,0,!unsafe(k));
            b.put("target",a.id());b.put("own",own+(unsafe(k)?0:delay));b.put("peer",peer);b.put("charge",charge-(unsafe(k)?0:25f));
            if(unsafe(k)){
                check(h.actionSpendCount()==hs&&com.watabou.utils.Random.coopBaseState()==rng&&deck().equals(oldDeck),"unsafe native pool no spend or generation");
                b.put("deck",oldDeck);
            }else{
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldenMimic m=golden(r);
                check(m!=null&&m.state==m.HUNTING,"native revealed mimic actual Hunting state");
                b.put("id",m.id());
                if(!positive(k))check(m.items.get(0).level()>=1&&category(m.items.get(0)).equals(k.substring(11)),
                        "actual original upgraded category never narrowed");
            }
            check(ledger(p).equals(oldPeer)&&ledger(h).size()==oldOwn.size()+b.getInt("ledgerDelta")
                    &&ledger(h).entrySet().containsAll(oldOwn.entrySet()),"actual native base reward ledger only actual caster");
            if(k.equals("PositiveGoldenMimicLedger"))check(b.getInt("ledgerDelta")>0,"actual discarded bonus missile upgraded by the original native roll");
            b.put("ownLedger",ledger(h).size());b.put("peerLedger",oldPeer.size());
            check(p.actionSpendCount()==ps,"peer timer never charged");verify(r,seat,k,b);return b;
        }
        static void after(CoopGeneratedRun r,int seat,String k,Bundle b){
            if(unsafe(k))return;
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldenMimic m=golden(r);
            if(positive(k)){
                check(!CoopParty.attackTarget(h,m)&&!CoopParty.attackTarget(p,m),"actual native ally not a hostile target of either seat");
                for(int i=0;i<8;i++)CoopWandAreaSmoke.next(r);
                check(m.isAlive()&&CoopParty.summonOwner(m)==h&&m.items.isEmpty(),"actual restored native ally enters scheduler with no reward");
            }else{
                Item reward=m.items.get(0);int cell=m.pos;
                // Actual native death/drop path, controlled lethal fixture.
                m.damage(m.HP+100,p,DamageTag.UNAVOIDABLE);
                Heap heap=r.floor.heaps.get(cell);
                check(!m.isAlive()&&heap!=null&&heap.items.size()==1&&heap.peek()==reward,"actual hostile Mimic death drops only native upgraded prize");
                CoopFirstShopSmoke.moveFixture(r,p,cell);ready(r,p);r.party.refreshVision();
                int handle=-1;
                for(CoopWorldJournal.HeapView row:r.driver.journal().snapshot(1-seat).visibleHeaps)if(row.cell==cell)handle=row.itemHandle;
                check(handle>0,"real second-seat permitted item handle");
                CoopEquipmentSmoke.act(r,p,Kind.PICKUP_ITEM,handle,0,true);
                check(r.floor.heaps.get(cell)==null&&r.party.ownerOf(reward)==p,"native exact generated loot picked once by other seat");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-wondrous-golden-"),"0.3.2fix1",1006);
            if("read".equals(mode)||"after".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+("after".equals(mode)?"-after":"")));
                    CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    ElementalFatalSmoke.connect(r);Bundle b=store.read().getBundle("golden");verify(r,seat,k,b);
                    if("read".equals(mode)){Bundle root=r.checkpoint();root.put("golden",b);
                        try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-after"))){out.write(root);}
                    }else after(r,seat,k,b);
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,k);Bundle b=cast(r,seat,k,c);Bundle root=r.checkpoint();root.put("golden",b);
                    try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(root);}
                }
            }
            System.out.println("PASS native Wondrous "+k+" "+mode+" seat "+seat);
        }
    }

    public static final class ElementalWondrousGravitySmoke {
        static boolean positive(String k){return k.startsWith("Positive");}
        static boolean consent(String k){return k.endsWith("Peer");}
        static boolean unsafe(String k){return k.endsWith("Unsafe")&&!k.contains("Dynamic");}
        static boolean dynamic(String k){return k.contains("Dynamic");}
        static com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GravityChaosTracker gravity(Hero h){
            return h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GravityChaosTracker.class);
        }
        /** Clean bounded actual native room; only the ordinary walls and
         * pressure cells of the controlled fixture are changed. */
        public static int fixture(CoopGeneratedRun r,int seat,String k)throws Exception{
            int c=ElementalWondrousAreaSmoke.fixture(r,seat,k),w=r.floor.width();
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];p.pos=c-2+w;
            Rat a=(Rat)Actor.findChar(c),rear=(Rat)Actor.findChar(c-3);
            rear.pos=c-2-2*w;Rat front=ElementalStrikeSmoke.rat(c-1-2*w);
            for(int dy=-3;dy<=3;dy++)for(int dx=-3;dx<=4;dx++)
                if(dy==-3||dy==3||dx==-3||dx==4)Level.set(c+dx+dy*w,Terrain.WALL);
            Level.set(c,Terrain.OPEN_DOOR);Level.set(c+3,Terrain.WATER);
            for(Rat m:new Rat[]{a,rear,front}){
                m.state=m.SLEEPING;Actor.rebaseCoopActor(m,1000f);
                ElementalWitnessSmoke.fov(r,m);
            }
            check(ElementalFlameSmoke.cone(h,h.pos+1).cells.contains(c)&&!ElementalFlameSmoke.cone(h,h.pos+1).cells.contains(rear.pos)
                    &&!ElementalFlameSmoke.cone(h,h.pos+1).cells.contains(front.pos)&&!ElementalFlameSmoke.cone(h,h.pos+1).cells.contains(p.pos),
                    "actual sole native cone victim and two distinct remote blocked-chain actors");
            if(unsafe(k))r.floor.plant(new com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Seed(),c+2);
            r.party.refreshVision();ElementalWondrousAreaSmoke.selectionState(h,a,k);return c;
        }
        static Bundle original(Hero h,Char a,String k)throws Exception{
            long rng=com.watabou.utils.Random.coopBaseState();
            try{
                java.lang.reflect.Method selector=com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand.class.getDeclaredMethod(
                        "randomValidEffect",Item.class,Char.class,Ballistica.class,boolean.class,boolean.class);
                selector.setAccessible(true);
                boolean p=com.watabou.utils.Random.Float()<com.shatteredpixel.shatteredpixeldungeon.items.trinkets.WondrousResin.positiveCurseEffectChance(h);
                check(com.watabou.utils.Random.Float()<(1f+.3f*h.pointsInTalent(Talent.STRIKING_FORCE))/2f,"actual native Wondrous proc");
                Object effect=selector.invoke(null,null,h,new Ballistica(h.pos,a.pos,Ballistica.STOP_TARGET),p,h.randomMode);
                check(effect.getClass().getSimpleName().equals("GravityChaos"),"actual native gravity pool selection");
                Bundle b=new Bundle();
                b.put("left",com.watabou.utils.Random.NormalIntRange(30,70));
                b.put("state",com.watabou.utils.Random.coopBaseState());
                check(PathFinder.NEIGHBOURS8[com.watabou.utils.Random.Int(8)]==1,"actual native eastward pulse from diagnostic seed");
                b.put("interval",com.watabou.utils.Random.IntRange(1,3));return b;
            }finally{com.watabou.utils.Random.restoreCoopBase(rng);}
        }
        static void hud(Hero h,Hero p,String k){
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GravityChaosTracker tracker=gravity(h);int count=0;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.Row row:
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.capture(h).rows)
                if(row.icon==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.VERTIGO){
                    check(tracker!=null&&row.mode.equals("NATIVE")&&row.name.equals(tracker.name())&&row.description.equals(tracker.desc())
                            &&row.turns<0&&row.metric.isEmpty()&&row.red==(positive(k)?0:1)&&row.green==(positive(k)?1:0),
                            "actual native tinted gravity description, deliberately unknown duration");count++;
                }
            check(count==(tracker==null?0:1),"actual own gravity row");
            for(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.Row row:
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.capture(p).rows)
                check(row.icon!=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.VERTIGO,"other seat lacks private gravity detail");
        }
        static Bundle cast(CoopGeneratedRun r,int seat,String k,int c)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char a=Actor.findChar(c);
            if(consent(k))CoopWandAreaSmoke.allowFriendlyFire(r);
            long rng=ElementalWondrousAreaSmoke.selectionState(h,a,k),hs=h.actionSpendCount(),ps=p.actionSpendCount();
            Bundle b=original(h,a,k);float charge=ElementalStrikeSmoke.armor(h).charge,own=ElementalStrikeSmoke.deadline(h),peer=ElementalStrikeSmoke.deadline(p),delay=h.attackDelay();
            check(ElementalStrike.canAimForCoop(h,h.pos+1)!=unsafe(k)&&com.watabou.utils.Random.coopBaseState()==rng,"exact full native gravity preflight is pure");
            b.put("initialRng",rng);
            b.put("c",c);b.put("a",a.id());b.put("rear",Actor.findChar(c-2-2*r.floor.width()).id());b.put("front",Actor.findChar(c-1-2*r.floor.width()).id());
            b.put("h",h.pos);b.put("p",p.pos);b.put("own",own+(unsafe(k)?0:delay));b.put("peer",peer);b.put("charge",charge-(unsafe(k)?0:25f));
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,h.pos+1,0,!unsafe(k));
            if(unsafe(k)){
                check(gravity(h)==null&&h.actionSpendCount()==hs&&com.watabou.utils.Random.coopBaseState()==rng,"unsafe native gravity entire domain atomically refused");
            }else{
                check(gravity(h)!=null&&gravity(h).left==b.getInt("left")&&gravity(h).positiveOnly==positive(k)
                        &&com.watabou.utils.Random.coopBaseState()==b.getLong("state"),"exact actual native random constructor and no replacement draws");
                b.put("tracker",gravity(h).id());b.put("due",ElementalStrikeSmoke.deadline(gravity(h)));
            }
            check(p.actionSpendCount()==ps,"peer action not charged");
            verify(r,seat,k,b);return b;
        }
        static void verify(CoopGeneratedRun r,int seat,String k,Bundle b){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            check(h.pos==b.getInt("h")&&p.pos==b.getInt("p")&&h.HP==60&&p.HP==100
                    &&Actor.findCharById(b.getInt("a")).pos==b.getInt("c")&&Actor.findCharById(b.getInt("a")).HP==480,"native deferred gravity has no instant move or harm");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),b.getFloat("own"),"exact owner time");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(p),b.getFloat("peer"),"exact peer time");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.armor(h).charge,b.getFloat("charge"),"exact charge");
            check(gravity(p)==null,"one actual caster gravity actor");
            check(com.watabou.utils.Random.coopBaseState()==b.getLong(unsafe(k)?"initialRng":"state"),"exact genuine base RNG persisted before next pulse");
            if(unsafe(k))check(gravity(h)==null,"unsafe no persisted actor");
            else{
                check(gravity(h)!=null&&gravity(h).id()==b.getInt("tracker")&&gravity(h).target==h
                        &&gravity(h).positiveOnly==positive(k)&&gravity(h).left==b.getInt("left"),"exact native owner, signed status and original random duration persisted");
                ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(gravity(h)),b.getFloat("due"),"exact scheduled gravity pulse");
            }
            hud(h,p,k);
        }
        static void after(CoopGeneratedRun r,int seat,String k,Bundle b){
            if(unsafe(k))return;
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int c=b.getInt("c"),w=r.floor.width(),left=b.getInt("left");
            Char a=Actor.findCharById(b.getInt("a")),rear=Actor.findCharById(b.getInt("rear")),front=Actor.findCharById(b.getInt("front"));
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GravityChaosTracker g=gravity(h);
            for(int i=0;r.driver.due()!=g;i++){check(i<80,"original native gravity due");CoopWandAreaSmoke.next(r);}
            // Controlled exact genuine direction draw after other native buffs.
            // The pulse and every movement still run through real scheduler.
            com.watabou.utils.Random.restoreCoopBase(b.getLong("state"));
            if(dynamic(k))r.floor.plant(new com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Seed(),c+2);
            float due=ElementalStrikeSmoke.deadline(g);CoopTransitionSmoke.advance(r);
            if(dynamic(k)){
                check(gravity(h)==null&&h.pos==b.getInt("h")&&p.pos==b.getInt("p")&&a.pos==c&&rear.pos==c-2-2*w&&front.pos==c-1-2*w,
                        "new unreviewed landing terminates entire real pulse, no reroll or partial push");return;
            }
            check(gravity(h)==g&&g.left==left-1,"actual one native pulse, not one per blocked retry");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(g),due+b.getInt("interval"),"exact native 1-3 turn interval");
            check(a.pos==c+3&&rear.pos==c+1-2*w&&front.pos==c+2-2*w,"actual simultaneous occupied-chain re-push and three-cell native landings");
            check(((Rat)a).state==((Rat)a).WANDERING&&((Rat)rear).state==((Rat)rear).WANDERING&&((Rat)front).state==((Rat)front).WANDERING,"native gravity wakes actual sleeping enemies");
            check(h.pos==b.getInt("h")+(positive(k)?0:1)&&p.pos==b.getInt("p")+(!positive(k)&&consent(k)?3:0)
                    &&h.HP==60&&p.HP==100&&a.HP==480&&r.floor.map[c]==Terrain.OPEN_DOOR,
                    "native planned owner/consenting peer displacement, no collision damage and doors remain open");
            if(k.contains("Expiry")){
                // Let every original randomly timed pulse finish naturally.
                // No counter shortening or direct tracker.act invocation.
                int processed=1,events=0;
                while(gravity(h)!=null){
                    check(processed<=left&&events++<12000,"gravity original full duration/event bound");
                    if(r.driver.due()==g){int prev=g.left;CoopTransitionSmoke.advance(r);processed++;
                        if(gravity(h)!=null)check(g.left==prev-1,"one decrement per complete native scheduled pulse");}
                    else CoopWandAreaSmoke.next(r);
                }
                check(processed==left,"native original randomly chosen full number of pulses expires naturally");
                hud(h,p,k);
            }
        }
        /** Checkpoint mid-effect after one real full pulse. */
        static Bundle pulseProof(CoopGeneratedRun r,int seat,Bundle b){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GravityChaosTracker g=gravity(h);
            Bundle proof=new Bundle();
            proof.put("left",g.left);proof.put("tracker",g.id());proof.put("due",ElementalStrikeSmoke.deadline(g));
            proof.put("state",com.watabou.utils.Random.coopBaseState());proof.put("h",h.pos);proof.put("p",p.pos);
            int[] ids={b.getInt("a"),b.getInt("rear"),b.getInt("front")},positions=new int[3];
            for(int i=0;i<3;i++)positions[i]=Actor.findCharById(ids[i]).pos;
            proof.put("ids",ids);proof.put("positions",positions);return proof;
        }
        static void resumePulse(CoopGeneratedRun r,int seat,String k,Bundle b){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GravityChaosTracker g=gravity(h);
            check(g!=null&&g.target==h&&g.left==b.getInt("left")&&g.id()==b.getInt("tracker")
                    &&g.positiveOnly==positive(k)&&h.pos==b.getInt("h")&&p.pos==b.getInt("p")
                    &&com.watabou.utils.Random.coopBaseState()==b.getLong("state"),"mid-effect checkpoint exact native remaining duration, positions, owner and RNG");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(g),b.getFloat("due"),"mid-effect exact next timer");
            for(int i=0;i<3;i++)check(Actor.findCharById(b.getIntArray("ids")[i]).pos==b.getIntArray("positions")[i],"actual stable moved actors");
            hud(h,p,k);
            if(!positive(k)&&consent(k)){
                check(r.party.friendlyFire(),"both votes persisted before revoke");
                CoopTransitionSmoke.submit(r,1-seat,Kind.FRIENDLY_FIRE_OFF,-1);
                check(!r.party.friendlyFire(),"real peer revokes consent before next native pulse");
            }
            for(int i=0;r.driver.due()!=g;i++){check(i<100,"restored native second scheduled pulse");CoopWandAreaSmoke.next(r);}
            int oldPeer=p.pos,oldOwn=h.pos,before=g.left;CoopTransitionSmoke.advance(r);
            check(gravity(h)==g&&g.left==before-1&&(positive(k)?h.pos==oldOwn:true)&&p.pos==oldPeer,
                    "actual continued restored native pulse re-evaluates revoked consent");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-wondrous-gravity-"),"0.3.2fix1",1006);
            if("pulse-read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+"-pulse"));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    ElementalFatalSmoke.connect(r);resumePulse(r,seat,k,store.read().getBundle("pulse"));
                }
            }else if("read".equals(mode)||"after".equals(mode)||"pulse-save".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+("after".equals(mode)||"pulse-save".equals(mode)?"-after":"")));
                    CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    ElementalFatalSmoke.connect(r);Bundle b=store.read().getBundle("gravity");verify(r,seat,k,b);
                    if("read".equals(mode)){Bundle root=r.checkpoint();root.put("gravity",b);
                        try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-after"))){out.write(root);}
                    }else{
                        after(r,seat,k,b);
                        if("pulse-save".equals(mode)){
                            Bundle root=r.checkpoint();root.put("pulse",pulseProof(r,seat,b));
                            try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-pulse"))){out.write(root);}
                        }
                    }
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,k);Bundle b=cast(r,seat,k,c);Bundle root=r.checkpoint();root.put("gravity",b);
                    try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(root);}
                }
            }
            System.out.println("PASS native Wondrous "+k+" "+mode+" seat "+seat);
        }
    }

    public static final class ElementalWondrousForestSmoke {
        static final Class<? extends Blob> GRASS=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Regrowth.class;
        public static boolean positive(String k){return k.startsWith("Positive");}
        public static boolean unsafe(String k){return k.endsWith("Unsafe");}
        public static boolean consent(String k){return k.endsWith("Peer");}
        static java.util.ArrayList<Integer> nativeFireRolls(){
            java.util.ArrayList<Integer> out=new java.util.ArrayList<>();
            do{out.add(Dungeon.level.randomDestination(null));}while(com.watabou.utils.Random.Int(5)!=0);
            return out;
        }
        public static int[] expectedFire(Hero h,Char a,String k)throws Exception{
            int[] result=new int[Dungeon.level.length()];
            if(positive(k))return result;
            java.lang.reflect.Method selector=com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand.class.getDeclaredMethod(
                    "randomValidEffect",Item.class,Char.class,Ballistica.class,boolean.class,boolean.class);
            selector.setAccessible(true);long state=com.watabou.utils.Random.coopBaseState();
            try{
                boolean p=com.watabou.utils.Random.Float()<com.shatteredpixel.shatteredpixeldungeon.items.trinkets.WondrousResin.positiveCurseEffectChance(h);
                com.watabou.utils.Random.Float();
                Object effect=selector.invoke(null,null,h,new Ballistica(h.pos,a.pos,Ballistica.STOP_TARGET),p,h.randomMode);
                check(effect.getClass().getSimpleName().equals("ForestFire"),"actual native forest chosen before original fire loop");
                for(int cell:nativeFireRolls())result[cell]+=10;
                return result;
            }finally{com.watabou.utils.Random.restoreCoopBase(state);}
        }
        public static int fixture(CoopGeneratedRun r,int seat,String k)throws Exception{
            int c=ElementalWondrousAreaSmoke.fixture(r,seat,k),w=r.floor.width();
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            // Regrowth turns empty line cells into opaque high grass.
            // A native water square remains transparent; retain actual
            // enemy visibility after the effect without bypassing FOV.
            Level.set(c-1,Terrain.WATER);
            if(consent(k)){
                p.pos=c-3+w;
                check(!ElementalFlameSmoke.cone(h,h.pos+1).cells.contains(p.pos),"actual collateral peer outside sole direct recipient");
            }
            if(unsafe(k)){
                // Existing original fire would interact with whole-floor
                // growth; retain its exact state on rejected selection.
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(Blob.seed(c+1,8,Fire.class));
                Actor.rebaseCoopActor(r.floor.blobs.get(Fire.class),Math.max(0,h.cooldown())+35f);
            }
            ready(r,h);float due=Math.max(0,h.cooldown());Actor.rebaseCoopActor(p,due+.125f);
            for(Char mob:Actor.chars())if(mob instanceof Rat){Actor.rebaseCoopActor(mob,due+30f+mob.pos%3);ElementalWitnessSmoke.fov(r,mob);}
            r.party.refreshVision();
            ElementalWondrousAreaSmoke.selectionState(h,Actor.findChar(c),k);return c;
        }
        static Bundle proof(CoopGeneratedRun r,int seat,int target){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char a=Actor.findCharById(target);
            Bundle b=new Bundle();b.put("target",target);b.put("targetHp",a.HP);b.put("targetPos",a.pos);
            b.put("hPos",h.pos);b.put("pPos",p.pos);b.put("hHp",h.HP);b.put("pHp",p.HP);b.put("terrain",r.floor.map.clone());
            b.put("own",ElementalStrikeSmoke.deadline(h));b.put("peer",ElementalStrikeSmoke.deadline(p));b.put("charge",ElementalStrikeSmoke.armor(h).charge);
            Blob gr=r.floor.blobs.get(GRASS);Fire f=(Fire)r.floor.blobs.get(Fire.class);
            int[] grass=new int[r.floor.length()],fire=new int[grass.length],go=new int[grass.length],fo=new int[grass.length];
            for(int i=0;i<grass.length;i++){
                grass[i]=Blob.volumeAt(i,GRASS);fire[i]=Blob.volumeAt(i,Fire.class);
                Hero gc=gr==null?null:((com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Regrowth)gr).provenOwnerAt(i);
                Hero fc=f==null?null:f.provenOwnerAt(i);go[i]=gc==null?0:gc.id();fo[i]=fc==null?0:fc.id();
            }
            b.put("grass",grass);b.put("fire",fire);b.put("grassOwners",go);b.put("fireOwners",fo);
            return b;
        }
        static void verify(CoopGeneratedRun r,int seat,Bundle expected){
            Bundle b=proof(r,seat,expected.getInt("target"));
            for(String key:new String[]{"targetHp","targetPos","hPos","pPos","hHp","pHp"})check(b.getInt(key)==expected.getInt(key),"actual persisted "+key);
            for(String key:new String[]{"own","peer","charge"})ElementalBasicCurseSmoke.close(b.getFloat(key),expected.getFloat(key),"actual persisted "+key);
            for(String key:new String[]{"terrain","grass","fire","grassOwners","fireOwners"})check(java.util.Arrays.equals(b.getIntArray(key),expected.getIntArray(key)),"actual persisted full-floor "+key);
        }
        static Bundle cast(CoopGeneratedRun r,int seat,String k,int c)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char a=Actor.findChar(c);
            if(consent(k))CoopWandAreaSmoke.allowFriendlyFire(r);
            long rng=ElementalWondrousAreaSmoke.selectionState(h,a,k),hs=h.actionSpendCount(),ps=p.actionSpendCount();
            int[] expected=expectedFire(h,a,k);
            Bundle before=proof(r,seat,a.id());float delay=h.attackDelay();
            boolean allowed=ElementalStrike.canAimForCoop(h,h.pos+1);
            check(allowed!=unsafe(k)&&com.watabou.utils.Random.coopBaseState()==rng,"actual original full-floor preflight "+k+" allowed="+allowed+" nativeFire="+java.util.Arrays.stream(expected).sum());
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,h.pos+1,0,!unsafe(k));
            if(unsafe(k)){
                verify(r,seat,before);check(h.actionSpendCount()==hs&&p.actionSpendCount()==ps&&com.watabou.utils.Random.coopBaseState()==rng,
                        "unsafe full forest selection rejects atomically before any seeds");
                return before;
            }
            Bundle b=proof(r,seat,a.id());
            check(h.HP==60&&p.HP==100&&a.HP==480&&p.actionSpendCount()==ps&&java.util.Arrays.equals(b.getIntArray("terrain"),before.getIntArray("terrain")),
                    "original no instant damage or terrain change, peer independent");
            ElementalBasicCurseSmoke.close(b.getFloat("charge"),before.getFloat("charge")-25f,"one native charge");
            ElementalBasicCurseSmoke.close(b.getFloat("own"),before.getFloat("own")+delay,"one native action debt");
            ElementalBasicCurseSmoke.close(b.getFloat("peer"),before.getFloat("peer"),"no peer clock change");
            for(int i=0;i<r.floor.length();i++)
                check(b.getIntArray("grass")[i]==15&&b.getIntArray("grassOwners")[i]==h.id()
                        &&b.getIntArray("fire")[i]==expected[i]&&b.getIntArray("fireOwners")[i]==(expected[i]>0?h.id():0),
                        "actual entire native 15-volume seed plus original exact random 10-volume fire at "+i);
            return b;
        }
        static void after(CoopGeneratedRun r,int seat,String k,Bundle b){
            if(unsafe(k))return;
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char a=Actor.findCharById(b.getInt("target"));int c=a.pos;
            int free=c+1;
            check(r.floor.map[free]==Terrain.EMPTY&&Actor.findChar(free)==null,"native free growth fixture");
            for(int i=0;a.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class)==null;i++){
                check(i<200,"native full-floor regrowth pulse");CoopWandAreaSmoke.next(r);
            }
            check(r.floor.map[free]==Terrain.HIGH_GRASS&&r.floor.map[c]==Terrain.GRASS
                    &&(consent(k)?p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class)!=null:
                      p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class)==null&&p.HP==100),
                    "actual native growing terrain/roots and collateral consent");
            if(!positive(k)){
                int seed=-1;
                for(int i=0;i<r.floor.length();i++)if(b.getIntArray("fire")[i]>0&&Actor.findChar(i)==null){seed=i;break;}
                check(seed>=0,"at least one actual uncontrolled original fire destination is free");
                a.pos=seed;
                for(int i=0;a.buff(Burning.class)==null;i++){
                    check(i<200,"actual native deferred fire contact");CoopWandAreaSmoke.next(r);
                }
                check(a.buff(Burning.class).responsibleChar(a)==h,"actual random forest fire burn attributed to caster");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-wondrous-forest-"),"0.3.2fix1",1006);
            if("read".equals(mode)||"after".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+("after".equals(mode)?"-after":"")));
                    CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    ElementalFatalSmoke.connect(r);Bundle b=store.read().getBundle("forest");verify(r,seat,b);
                    if("read".equals(mode)){Bundle root=r.checkpoint();root.put("forest",b);
                        try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-after"))){out.write(root);}
                    }else after(r,seat,k,b);
                }
            }else{
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,k);Bundle b=cast(r,seat,k,c);Bundle root=r.checkpoint();root.put("forest",b);
                    try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(root);}
                }
            }
            System.out.println("PASS native Wondrous "+k+" "+mode+" seat "+seat);
        }
    }

    public static final class ElementalWondrousEquipmentSmoke {
        static boolean nativeCurseGlyph(Class<?> glyph){return java.util.Arrays.asList("AntiEntropy","Corrosion","Displacement","Metabolism","Stench","Overgrowth","Bulk","Leaden","Multiplicity").contains(glyph.getSimpleName());}
        static boolean reviewedGlyph(Class<?> glyph){return nativeCurseGlyph(glyph)||java.util.Arrays.asList("Obfuscation","Swiftness","Viscosity","Potential","Brimstone","Stone","Entanglement","Repulsion","Camouflage","Flow","Affection","AntiMagic","Thorns").contains(glyph.getSimpleName());}
        public static boolean unsafe(String k){return k.endsWith("Unsafe");}
        public static boolean weapon(String k){return k.equals("ExistingWeapon");}
        static long state(Hero h,Char a,String k)throws Exception{
            java.lang.reflect.Method select=com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand.class.getDeclaredMethod(
                    "randomValidEffect",Item.class,Char.class,Ballistica.class,boolean.class,boolean.class);select.setAccessible(true);
            float power=1f+.3f*h.pointsInTalent(Talent.STRIKING_FORCE);
            for(int i=0;i<65536;i++){
                long seed=(314159265L*(i+1))&((1L<<48)-1);com.watabou.utils.Random.restoreCoopBase(seed);
                com.watabou.utils.Random.Float();
                if(com.watabou.utils.Random.Float()>=power/2f)continue;
                Object effect=select.invoke(null,null,h,new Ballistica(h.pos,a.pos,Ballistica.STOP_TARGET),false,h.randomMode);
                if(!effect.getClass().getSimpleName().equals("CurseEquipment"))continue;
                if(k.startsWith("Existing")){
                    if(com.watabou.utils.Random.Int(2)!=(weapon(k)?0:1))continue;
                }else{
                    Class<?> glyph=com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph.randomClass(h.randomMode,Dungeon.seed,null,3);
                    if(k.startsWith("RandomMode")){if(!reviewedGlyph(glyph)||nativeCurseGlyph(glyph)==k.equals("RandomModeBeneficial"))continue;}
                    else if(!glyph.getSimpleName().equals(k.replace("Unsafe","")))continue;
                }
                com.watabou.utils.Random.restoreCoopBase(seed);return seed;
            }
            throw new AssertionError("original equipment curse state not found "+k);
        }
        public static int fixture(CoopGeneratedRun r,int seat,String k)throws Exception{
            int c=ElementalWondrousAreaSmoke.fixture(r,seat,"Bubbles");Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            ClassArmor ar=ElementalStrikeSmoke.armor(h);ar.inscribe(k.startsWith("Existing")?new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Flow():null);
            ar.cursed=ar.cursedKnown=false;MeleeWeapon w=rapier(h);w.cursed=w.cursedKnown=false;
            check(ar.isUpgradable()&&w.isUpgradable()&&r.party.ownerOf(ar)==h&&r.party.ownerOf(w)==h,"actual physical gear");
            h.randomMode=k.startsWith("RandomMode");p.randomMode=!h.randomMode;
            state(h,Actor.findChar(c),k);return c;
        }
        static Bundle proof(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ClassArmor ar=ElementalStrikeSmoke.armor(h);MeleeWeapon w=rapier(h);
            Bundle b=new Bundle();b.put("glyph",ar.glyph==null?"":ar.glyph.getClass().getSimpleName());
            b.put("aC",ar.cursed);b.put("aK",ar.cursedKnown);b.put("wC",w.cursed);b.put("wK",w.cursedKnown);
            b.put("enchant",w.enchantment.getClass().getSimpleName());b.put("pA",p.belongings.armor.cursed);b.put("pW",p.belongings.weapon().cursed);
            b.put("pAK",p.belongings.armor.cursedKnown);b.put("pWK",p.belongings.weapon().cursedKnown);
            b.put("charge",ar.charge);b.put("clock",ElementalStrikeSmoke.deadline(h));b.put("peerClock",ElementalStrikeSmoke.deadline(p));
            check(r.party.ownerOf(ar)==h&&r.party.ownerOf(w)==h,"original physical gear owner");return b;
        }
        static void same(Bundle a,Bundle b){
            for(String k:new String[]{"glyph","enchant"})check(a.getString(k).equals(b.getString(k)),"persistent "+k);
            for(String k:new String[]{"aC","aK","wC","wK","pA","pW","pAK","pWK"})check(a.getBoolean(k)==b.getBoolean(k),"persistent "+k);
            for(String k:new String[]{"charge","clock","peerClock"})ElementalBasicCurseSmoke.close(a.getFloat(k),b.getFloat(k),"persistent "+k);
        }
        static Bundle cast(CoopGeneratedRun r,int seat,String k,int c)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ready(r,h);Bundle before=proof(r,seat);Char a=Actor.findChar(c);
            float delay=h.attackDelay();long ps=p.actionSpendCount(),hs=h.actionSpendCount();
            long seed=state(h,a,k);check(ElementalStrike.canAimForCoop(h,c-1)!=unsafe(k)&&com.watabou.utils.Random.coopBaseState()==seed,"pure original curse preflight");
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,!unsafe(k));Bundle after=proof(r,seat);
            if(unsafe(k)){same(before,after);check(h.actionSpendCount()==hs&&com.watabou.utils.Random.coopBaseState()==seed,"no partial curse");}
            else{
                check(after.getBoolean("wC")==weapon(k)&&after.getBoolean("wK")==weapon(k)&&after.getBoolean("aC")==!weapon(k)&&after.getBoolean("aK")==!weapon(k),"one real equipped piece cursed");
                String glyph=after.getString("glyph");check(k.startsWith("Existing")?glyph.equals("Flow"):k.startsWith("RandomMode")?!glyph.isEmpty():glyph.equals(k),"original glyph");
                check(after.getString("enchant").equals("Wondrous"),"retained original Wondrous");
                ElementalBasicCurseSmoke.close(after.getFloat("charge"),before.getFloat("charge")-25f,"native charge");
                ElementalBasicCurseSmoke.close(after.getFloat("clock"),before.getFloat("clock")+delay,"fractional action");
                int handle=handle(r,h,weapon(k)?rapier(h):ElementalStrikeSmoke.armor(h));boolean found=false;
                for(CoopWorldJournal.InventoryItem row:r.driver.journal().snapshot(seat).inventory)if(row.handle==handle){check(row.cursed&&row.curseKnown&&!row.unequipAllowed,"private known curse and stuck equipment");found=true;}
                check(found,"owner inventory");
            }
            for(String key:new String[]{"pA","pW","pAK","pWK"})check(before.getBoolean(key)==after.getBoolean(key),"peer gear unchanged");
            check(p.actionSpendCount()==ps&&p.HP==100&&a.HP==480,"no peer time or damage");return after;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-wondrous-equipment-"),"0.3.2fix1",1006);
            if(mode.equals("write")){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,k);Bundle b=cast(r,seat,k,c),root=r.checkpoint();root.put("curseEquipment",b);
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
                }
            }else{
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+(mode.equals("after")?"-after":"")));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    Bundle b=store.read().getBundle("curseEquipment");same(b,proof(r,seat));
                    if(mode.equals("read")){Bundle root=r.checkpoint();root.put("curseEquipment",b);try(CoopRoomStore after=new CoopRoomStore(Paths.get(path+"-after"))){after.write(root);}}
                }
            }
            System.out.println("PASS real Wondrous personal equipment "+k+" "+mode+" seat "+seat);
        }
    }

    /** Real native delayed Supernova, including repeated native deaths and
     * accumulating terrain destruction, exact warning deadlines and private HUD. */
    public static final class ElementalWondrousNovaSmoke {
        public static boolean positive(String k){return k.startsWith("Positive");}
        public static boolean unsafe(String k){return k.endsWith("Unsafe")&&!k.contains("Dynamic");}
        public static boolean consent(String k){return k.contains("Peer");}
        static com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SuperNovaTracker nova(Hero h){
            return h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SuperNovaTracker.class);
        }
        static final int TARGETED=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.TARGETED;
        public static int fixture(CoopGeneratedRun r,int seat,String k)throws Exception{
            int c=ElementalWondrousAreaSmoke.fixture(r,seat,k),w=r.floor.width();
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            p.pos=c-2+w;h.HP=h.HT=500;p.HP=p.HT=500;
            Rat a=(Rat)Actor.findChar(c),witness=(Rat)Actor.findChar(c-3);
            witness.pos=c-2-2*w;witness.HP=1;
            for(int dy=-3;dy<=3;dy++)for(int dx=-3;dx<=4;dx++){
                int cell=c+dx+dy*w;
                Level.set(cell,dy==-3||dy==3||dx==-3||dx==4?Terrain.WALL:Terrain.EMPTY);
            }
            Level.set(c+1,Terrain.BARRICADE);Level.set(c+3+w,Terrain.WATER);
            for(Rat m:new Rat[]{a,witness}){m.state=m.PASSIVE;Actor.rebaseCoopActor(m,1000f);ElementalWitnessSmoke.fov(r,m);}
            // Normal missile recovery is native PinCushion death loot,
            // persisted across the warning, and survives subsequent blasts.
            Buff.affect(witness,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PinCushion.class).stick(
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Shuriken());
            Heap heap=r.floor.drop(new Gold(7),c+2+w);heap.type=Heap.Type.CHEST;
            if(k.contains("ChestUnsafe"))heap.items.add(new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost());
            if(k.contains("LootUnsafe"))Buff.affect(witness,Lucky.LuckProc.class);
            if(k.contains("Talent")){
                // Actual persisted native metamorph layout, not an altered
                // damage roll or copied talent implementation.
                h.metamorphedTalents.put(Talent.FOCUSED_MEAL,Talent.BOMB_MANIAC);
                h.metamorphedTalents.put(Talent.LIQUID_AGILITY,Talent.SHOCK_BOMB);
                h.talents.get(1).remove(Talent.FOCUSED_MEAL);h.talents.get(1).remove(Talent.LIQUID_AGILITY);
                h.talents.get(1).put(Talent.BOMB_MANIAC,2);h.talents.get(1).put(Talent.SHOCK_BOMB,2);
                check(h.pointsInTalent(Talent.BOMB_MANIAC)==2&&h.pointsInTalent(Talent.SHOCK_BOMB)==2
                        &&p.pointsInTalent(Talent.BOMB_MANIAC)==0&&p.pointsInTalent(Talent.SHOCK_BOMB)==0,"sole actual native bomb talent owner");
            }
            if(k.contains("Dynamic")){
                com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost frost=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost();
                frost.identify();check(frost.collect(p.belongings.backpack),"actual peer frost potion for real late drop");
            }
            if(k.contains("Down"))h.HP=1;
            check(ElementalFlameSmoke.cone(h,c-1).cells.contains(c)&&!ElementalFlameSmoke.cone(h,c-1).cells.contains(witness.pos)
                    &&!ElementalFlameSmoke.cone(h,c-1).cells.contains(p.pos),"sole original cone victim and separate near blast recipients");
            r.party.refreshVision();ElementalWondrousAreaSmoke.selectionState(h,a,k);return c;
        }
        public static void earlyPoison(CoopGeneratedRun r,int seat){
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison poison=Buff.affect(r.party.heroes()[seat],
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison.class);
            poison.set(4);Actor.rebaseCoopActor(poison,2f);
        }
        static void projection(CoopGeneratedRun r,int seat,int c,int radius){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];boolean[] expected=new boolean[r.floor.length()];
            if(radius>=0){com.watabou.utils.Point point=r.floor.cellToPoint(c);
                com.shatteredpixel.shatteredpixeldungeon.mechanics.ShadowCaster.castShadow(point.x,point.y,r.floor.width(),expected,r.floor.solid,radius);}
            for(int i=0;i<2;i++){
                CoopWorldJournal.Frame projection=r.driver.journal().snapshot(i);
                int[] cells=projection.hazards();boolean[] sent=new boolean[expected.length];
                for(int j=0;j<cells.length;j+=2)if((cells[j+1]&1024)!=0)sent[cells[j]]=true;
                boolean[] fov=projection.renderFov();
                for(int j=0;j<sent.length;j++)check(sent[j]==(fov[j]&&expected[j]),"exact native warning geometry clipped to recipient sight at "+j+" radius "+radius);
            }
            for(int i=0;i<2;i++){
                Hero owner=r.party.heroes()[i];int count=0;
                for(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.Row row:
                        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.capture(owner).rows)if(row.icon==TARGETED){
                    check(i==seat&&nova(h)!=null&&row.name.equals(nova(h).name())&&row.description.equals(nova(h).desc())
                            &&Math.abs(row.turns-nova(h).remainingTurns())<.002f,"actual private native Nova countdown");count++;}
                check(count==(i==seat&&radius>=0?1:0),"only actual owner countdown");
            }
        }
        static Bundle cast(CoopGeneratedRun r,int seat,String k,int c)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char a=Actor.findChar(c),witness=Actor.findChar(c-2-2*r.floor.width());
            if(consent(k))CoopWandAreaSmoke.allowFriendlyFire(r);
            long state=ElementalWondrousAreaSmoke.selectionState(h,a,k);
            float before=ElementalStrikeSmoke.deadline(h),peer=ElementalStrikeSmoke.deadline(p),charge=ElementalStrikeSmoke.armor(h).charge;
            check(ElementalStrike.canAimForCoop(h,c-1)!=unsafe(k)&&com.watabou.utils.Random.coopBaseState()==state,
                    "actual whole native Supernova admission and pure RNG");
            long ownSpend=h.actionSpendCount(),peerSpend=p.actionSpendCount();
            float delay=h.attackDelay();
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,!unsafe(k));
            Bundle b=new Bundle();b.put("c",c);b.put("a",a.id());b.put("w",witness.id());
            b.put("hHP",h.HP);b.put("pHP",p.HP);b.put("dealt",r.party.combatStats().run(seat).dealt);b.put("other",r.party.combatStats().run(1-seat).dealt);
            check(p.actionSpendCount()==peerSpend&&a.HP==480&&witness.HP==1,"no damage before original delay");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(p),peer,"peer timer independent");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(h),before+(unsafe(k)?0:delay),"exact cast timer");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.armor(h).charge,charge-(unsafe(k)?0:25f),"exact cast charge");
            if(unsafe(k)){
                check(nova(h)==null&&h.actionSpendCount()==ownSpend&&com.watabou.utils.Random.coopBaseState()==state,"unsafe entire native closure atomically rejected");
                projection(r,seat,c,-1);
            }else{
                check(nova(h)!=null&&nova(h).target==h&&nova(h).harmsAllies!=positive(k),"real signed native timed effect");
                b.put("id",nova(h).id());b.put("start",ElementalStrikeSmoke.deadline(nova(h)));
                projection(r,seat,c,1);
            }
            return b;
        }
        static void restoreCheck(CoopGeneratedRun r,int seat,String k,Bundle b,int pulse){
            Hero h=r.party.heroes()[seat];int c=b.getInt("c");
            if(unsafe(k)){check(nova(h)==null,"unsafe no delayed timer");return;}
            check(nova(h)!=null&&nova(h).id()==b.getInt("id")&&nova(h).harmsAllies!=positive(k)&&nova(h).pos==c,
                    "actual same timed owner effect restored");
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(nova(h)),b.getFloat("start")+pulse,"exact native next warning deadline");
            projection(r,seat,c,Math.max(1,Math.min(8,pulse)));
        }
        static void step(CoopGeneratedRun r,int seat,int c,int pulse,Bundle b){
            Hero h=r.party.heroes()[seat];
            for(int j=0;r.driver.due()!=nova(h);j++){check(j<300&&nova(h)!=null,"native Nova due bounded");CoopWandAreaSmoke.next(r);}
            ElementalBasicCurseSmoke.close(ElementalStrikeSmoke.deadline(nova(h)),b.getFloat("start")+pulse,"one real native timer tick");
            CoopTransitionSmoke.advance(r);
            if(pulse<10)projection(r,seat,c,Math.min(8,pulse+1));
        }
        static void finish(CoopGeneratedRun r,int seat,String k,Bundle b){
            if(unsafe(k))return;
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int c=b.getInt("c"),w=r.floor.width();
            Rat a=(Rat)Actor.findById(b.getInt("a")),victim=(Rat)Actor.findById(b.getInt("w"));
            if(k.contains("Dynamic"))r.floor.heaps.get(c+2+w).items.add(new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost());
            int hHP=h.HP,pHP=p.HP;
            for(int i=5;i<=10;i++){
                step(r,seat,c,i,b);
                if(i<10)check(a.HP==480&&victim.HP==1&&r.floor.map[c+1]==Terrain.BARRICADE,"native warnings do not blast early");
            }
            check(nova(h)==null,"actual final native timer detached");
            projection(r,seat,c,-1);
            if(k.contains("Dynamic")){
                check(a.HP==480&&victim.HP==1&&r.floor.map[c+1]==Terrain.BARRICADE&&r.floor.heaps.get(c+2+w).type==Heap.Type.CHEST,
                        "unsafe newly introduced chest callback terminates entire explosion atomically");return;
            }
            check(a.HP<480-(12+3*Dungeon.scalingDepth())&&a.HP>0&&Actor.findById(victim.id())==null,"multiple original native bombs and verified actual death");
            if(k.contains("Talent")){
                // Native Buff.affect repeatedly accumulates duration;
                // subsequent real physical damage may break Paralysis
                // and installs the actual resistance until the next turn.
                Paralysis stun=a.buff(Paralysis.class);float duration=stun==null?0:stun.cooldown();
                check(h.pointsInTalent(Talent.BOMB_MANIAC)==2&&h.pointsInTalent(Talent.SHOCK_BOMB)==2
                        &&a.buff(Paralysis.ParalysisResist.class)!=null
                        &&(stun==null?a.isImmune(Paralysis.class):duration>=2f&&duration<=18f&&Math.abs(duration/2f-Math.round(duration/2f))<.002f)
                        &&p.buff(Paralysis.class)==null,"actual repeated native two-rank Shock Bomb duration/resistance, own positive ally spared, ranks="
                        +h.pointsInTalent(Talent.BOMB_MANIAC)+"/"+h.pointsInTalent(Talent.SHOCK_BOMB)+" duration="+duration);
                System.out.println("Native Shock Bomb accumulated duration="+duration+" breakImmunity="+a.isImmune(Paralysis.class));
            }
            System.out.println("Nova native enemy loss "+(480-a.HP)+" kind="+k+" seat="+seat);
            check(r.floor.map[c]==Terrain.EMBERS&&r.floor.map[c+1]==Terrain.EMBERS&&r.floor.map[c+3+w]==Terrain.WATER
                    &&r.floor.heaps.get(c+2+w)==null,"actual dynamic open barricade and native chest destruction, preserved water");
            Heap loot=r.floor.heaps.get(victim.pos);
            check(loot!=null&&loot.items.size()==1&&loot.items.getFirst() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Shuriken,
                    "actual death-generated PinCushion missile survived later native blasts");
            check(r.party.combatStats().run(seat).dealt-b.getLong("dealt")==481-a.HP&&r.party.combatStats().run(1-seat).dealt==b.getLong("other"),
                    "actual repeated injury and lethal damage credited to actual caster only");
            if(positive(k))check(h.HP==hHP&&p.HP==pHP,"original positive native ally immunity");
            else{
                check(k.contains("Down")?r.party.incapacitated(h):h.HP<hHP,"negative caster receives original multiple blasts");
                check(consent(k)?p.HP<pHP:p.HP==pHP,"actual bilateral consent determines negative peer damage");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],mode=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-supernova-"),"0.3.2fix1",1006);
            if("write".equals(mode)){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    Bundle b=cast(r,seat,k,fixture(r,seat,k)),root=r.checkpoint();root.put("nova",b);
                    try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(root);}
                }
            }else{
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+("after".equals(mode)?"-after":"")));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    ElementalFatalSmoke.connect(r);Bundle b=store.read().getBundle("nova");int c=b.getInt("c");
                    restoreCheck(r,seat,k,b,"read".equals(mode)?0:5);
                    if("read".equals(mode)){
                        if(!unsafe(k)){
                            for(int i=0;i<5;i++){
                                step(r,seat,c,i,b);
                                if(i==0&&k.contains("EarlyDown")){
                                    Hero h=r.party.heroes()[seat];
                                    h.damage(h.HP+100,new Object(),DamageTag.UNAVOIDABLE);
                                    check(r.party.incapacitated(h)&&nova(h)!=null,"real earlier lethal damage does not pause native environmental warning");
                                }
                            }
                            b.put("earlyDown",r.party.incapacitated(r.party.heroes()[seat]));
                        }
                        Bundle root=r.checkpoint();root.put("nova",b);
                        try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-after"))){out.write(root);}
                    }else{if(!unsafe(k))check(r.party.incapacitated(r.party.heroes()[seat])==b.getBoolean("earlyDown"),"actual persisted prior down status");finish(r,seat,k,b);}
                }
            }
            System.out.println("PASS actual native Supernova "+k+" "+mode+" seat "+seat);
        }
    }
}
