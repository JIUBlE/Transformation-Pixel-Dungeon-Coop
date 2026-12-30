package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.WaterOfHealth;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Shuriken_Box;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfExperience;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.watabou.utils.Random;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import com.watabou.utils.Bundle;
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
    /** Actual native Ninja starting artifact in a controlled equipment fixture.
     * Entry into the unaudited full Ninja class remains disabled. */
    public static final class CoopShurikenBoxSmoke {
        public static int fixture(CoopGeneratedRun r,int slot,boolean charged){
            CoopTransitionSmoke.clearThreats(r);
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            a.pos=c-2;b.pos=c-w;
            Shuriken_Box box=new Shuriken_Box(),peer=new Shuriken_Box();
            if(charged){box.level(9);box.directCharge(100);}
            else box.identify(false);
            peer.level(3);peer.identify(false);peer.directCharge(100);
            check(box.collect(a.belongings.backpack)&&peer.collect(b.belongings.backpack),"two physical original boxes");
            Rat rat=new Rat();rat.pos=c;rat.HT=rat.HP=500;rat.state=rat.PASSIVE;
            r.floor.mobs.add(rat);Actor.addDelayed(rat,100f);
            r.floor.cleanWalls();r.party.refreshVision();
            return c;
        }
        private static Shuriken_Box box(Hero h){return h.belongings.getItem(Shuriken_Box.class);}
        private static void turn(CoopGeneratedRun r,Hero h){
            for(int i=0;i<1000;i++){
                Actor due=r.driver.due();
                if(due==h&&r.driver.recovery(r.party.slotOf(h))==null)return;
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
            throw new AssertionError("shuriken decision boundary");
        }
        private static int emptyAim(CoopGeneratedRun r,Hero h,Shuriken_Box box){
            for(int i=0;i<r.floor.length();i++)if(r.floor.passable[i]&&Actor.findChar(i)==null&&r.floor.heaps.get(i)==null
                    &&box.coopCanThrow(h,i))return i;
            throw new AssertionError("visible reachable empty target");
        }
        private static void write(CoopGeneratedRun r,int slot,java.nio.file.Path destination)throws Exception{
            int target=fixture(r,slot,false);Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            Shuriken_Box box=box(a),peer=box(b);
            int original=handle(r,a,box);
            act(r,a,Kind.THROW_SHURIKEN,original,target,false);
            act(r,b,Kind.EQUIP_ITEM,original,CoopEquipment.ARTIFACT,false);
            CoopEquipmentSmoke.equip(r,a,box,CoopEquipment.ARTIFACT);
            CoopEquipmentSmoke.equip(r,b,peer,CoopEquipment.MISC);
            check(a.buff(Shuriken_Box.shurikenRecharge.class).target==a&&b.buff(Shuriken_Box.shurikenRecharge.class).target==b,
                    "native physical equip creates owner recharge actors");
            a.earnExp(2*a.maxExp(),PotionOfExperience.class);
            check(box.level()==1&&peer.level()==3,"native experience upgrades only receiving owner's box");
            // Controlled high-level sample makes native paralysis probability 100%.
            box.level(9);box.directCharge(100);
            int old=handle(r,a,box),other=handle(r,b,peer),initial=box.coopCharge(),peerInitial=peer.coopCharge();
            act(r,a,Kind.THROW_SHURIKEN,other,target,false);
            act(r,a,Kind.THROW_SHURIKEN,old,a.pos,false);
            act(r,a,Kind.THROW_SHURIKEN,old,b.pos,false);
            act(r,a,Kind.THROW_SHURIKEN,old,target+4,false);
            Buff.affect(a,MagicImmune.class,20);
            act(r,a,Kind.THROW_SHURIKEN,old,target,false);
            a.buff(MagicImmune.class).detach();
            box.cursed=true;r.party.itemAccess().invalidate(box);
            act(r,a,Kind.THROW_SHURIKEN,handle(r,a,box),target,false);
            box.cursed=false;r.party.itemAccess().invalidate(box);
            check(box.coopCharge()==initial&&peer.coopCharge()==peerInitial,"rejections preserve both charges");
            // Real ordinary movement establishes Shuriken's native zero-delay edge.
            act(r,a,Kind.CELL,target-1,0,true);
            turn(r,a);
            check(a.justMoved,"actual native preceding movement");
            Buff.affect(a,Bless.class,10);
            Buff.affect(a,com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.LuckyCoin.LuckyStrikeTracker.class,10);
            float when=Actor.absoluteTime()+a.cooldown();
            int own=handle(r,a,box),before=box.coopCharge();Rat rat=(Rat)Actor.findChar(target);
            long damage=r.party.combatStats().run(slot).dealt,partnerDamage=r.party.combatStats().run(1-slot).dealt;
            act(r,a,Kind.THROW_SHURIKEN,own,target,true);
            check(Math.abs(Actor.absoluteTime()+a.cooldown()-when)<0.001f&&r.driver.recovery(slot)==null,
                    "original Shuriken instantaneous throw after move");
            check(rat.HP<500&&rat.buff(Paralysis.class)!=null&&rat.buff(Talent.SuckerPunchTracker.class)!=null,
                    "native actual hit, original armor bypass/stun tracker");
            check(box.coopCharge()==before-1&&peer.coopCharge()==peerInitial&&r.floor.heaps.get(target)==null,
                    "one personal charge; no extra physical projectile");
            check(r.party.combatStats().run(slot).dealt==damage+500-rat.HP
                    &&r.party.combatStats().run(1-slot).dealt==partnerDamage,"actual owner-only outgoing contribution");
            act(r,a,Kind.THROW_SHURIKEN,own,target,false);
            int empty=emptyAim(r,a,box);
            turn(r,a);when=Actor.absoluteTime()+a.cooldown();
            act(r,a,Kind.THROW_SHURIKEN,handle(r,a,box),empty,true);
            check(Actor.absoluteTime()+a.cooldown()>when&&r.floor.heaps.get(empty)==null,"ordinary throw original time and no heap");
            check(r.party.inputs().submit(slot,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1,0)
                    &&r.party.inputs().submit(1-slot,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1,0)
                    &&r.party.friendlyFire(),"both players explicitly enable friendly target");
            b.HT=b.HP=100;int hp=b.HP;
            // Controlled accuracy/defense fixture: preserve actual native attack and damage path,
            // but remove random misses and pre-existing shields from this PvP ownership assertion.
            for(int i=0;i<6&&b.HP==hp;i++){
                for(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff shield:b.buffs(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff.class))shield.decShield(shield.shielding());
                Buff.affect(a,Bless.class,10);
                Buff.affect(a,com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.LuckyCoin.LuckyStrikeTracker.class,10);
                act(r,a,Kind.THROW_SHURIKEN,handle(r,a,box),b.pos,true);
            }
            check(b.HP<hp,"consented PvP native damage hp="+b.HP);
            check(peer.coopCharge()==peerInitial,"consented PvP does not consume receiver's box: "+peer.coopCharge()+" vs "+peerInitial);
            check(r.party.inputs().submit(1-slot,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.FRIENDLY_FIRE_OFF,-1,0)
                    &&!r.party.friendlyFire(),"one player disables friendly targeting");
            act(r,a,Kind.THROW_SHURIKEN,handle(r,a,box),b.pos,false);
            CoopEquipmentSmoke.remove(r,a,box);
            check(a.buff(Shuriken_Box.shurikenRecharge.class)==null,"native unequip removes former owner's actor");
            act(r,a,Kind.THROW_SHURIKEN,handle(r,a,box),target,false);
            CoopEquipmentSmoke.equip(r,a,box,CoopEquipment.ARTIFACT);
            box.clearBattleCharge();r.party.itemAccess().invalidate(box);
            act(r,a,Kind.THROW_SHURIKEN,handle(r,a,box),target,false);
            for(int i=0;i<6000&&box.coopCharge()==0;i++)CoopWandAreaSmoke.next(r);
            check(box.coopCharge()==1&&peer.coopCharge()==peerInitial,"real owner recharge following empty meter");
            box.directCharge(100);a.quickSlots().setSlot(0,box);b.quickSlots().setSlot(0,peer);
            Bundle state=r.checkpoint(),proof=new Bundle();
            for(int i=0;i<2;i++){
                Hero h=r.party.heroes()[i];Shuriken_Box p=box(h);Buff recharge=h.buff(Shuriken_Box.shurikenRecharge.class);
                proof.put("id"+i,recharge.id());proof.put("cooldown"+i,recharge.cooldown());
                proof.put("charge"+i,p.coopCharge());proof.put("level"+i,p.level());
            }
            state.put("boxProof",proof);
            try(CoopRoomStore store=new CoopRoomStore(destination)){store.write(state);}
            check(Dungeon.hero==r.party.heroes()[0],"no primary hero impersonation");
            System.out.println("PASS native Shuriken Box equipment, XP, exact charge, instant movement throw and regular timing, enemy paralysis, private/stale/empty/cursed/immune rejection seat="+slot);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);java.nio.file.Path d=Paths.get(args[2]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shuriken-box-"),"0.3.2fix1",1006);
            if("write".equals(args[1])){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){write(r,slot,d);}
            }else try(CoopRoomStore store=new CoopRoomStore(d)){
                Bundle root=store.read(),proof=root.getBundle("boxProof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    for(int i=0;i<2;i++){
                        Hero h=r.party.heroes()[i];Shuriken_Box p=box(h);Buff recharge=h.buff(Shuriken_Box.shurikenRecharge.class);
                        check(p.coopCharge()==proof.getInt("charge"+i)&&p.level()==proof.getInt("level"+i)
                                &&recharge!=null&&recharge.target==h&&recharge.id()==proof.getInt("id"+i)
                                &&Math.abs(recharge.cooldown()-proof.getFloat("cooldown"+i))<0.001f
                                &&h.quickSlots().getItem(0)==p,"restored personal exact box and recharge actor");
                        r.party.inputs().setConnected(i,true);
                    }
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];Shuriken_Box p=box(a),peer=box(b);
                    int before=p.coopCharge(),other=peer.coopCharge();
                    act(r,a,Kind.THROW_SHURIKEN,handle(r,a,p),emptyAim(r,a,p),true);
                    check(p.coopCharge()==before-1&&peer.coopCharge()==other,"actual resumed owner cast");
                    System.out.println("PASS fresh JVM Shuriken Box private XP/charge/quickslot/recharge actor + real resumed throw seat="+slot);
                }
            }
        }
    }
    /** Native Light Box via a persisted class-talent replacement; no change to the class gate. */
    public static final class CoopLightBoxSmoke {
        public static void prepare(Hero h){
            h.upLevel(15);
            h.subClass=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.BERSERKER;
            h.metamorphedTalents.put(Talent.HOLD_FAST,Talent.LIGHT_BOX);
            h.talents.clear();Talent.initClassTalents(h);Talent.initSubclassTalents(h);
        }
        public static void networkFixture(CoopGeneratedRun r,int seat){
            CoopShurikenBoxSmoke.fixture(r,seat,true);
            for(Hero h:r.party.heroes()){
                prepare(h);
                h.belongings.getItem(Shuriken_Box.class).identify(false);
                h.upgradeTalent(Talent.LIGHT_BOX);
            }
            r.party.refreshVision();
        }
        private static void save(CoopGeneratedRun r,int seat,java.nio.file.Path path)throws Exception{
            int cell=CoopShurikenBoxSmoke.fixture(r,seat,false);
            Hero a=r.party.heroes()[seat],b=r.party.heroes()[1-seat];
            Shuriken_Box box=CoopShurikenBoxSmoke.box(a),peer=CoopShurikenBoxSmoke.box(b);
            prepare(b);
            a.upLevel(15);
            a.subClass=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.BERSERKER;
            Talent.initSubclassTalents(a);
            com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis scroll=
                    new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis();
            check(scroll.collect(a.belongings.backpack),"physical native metamorph scroll for Light Box");
            int talent=Talent.LIGHT_BOX.ordinal()+1;
            act(r,a,Kind.READ_TARGET_SCROLL,handle(r,a,scroll),CoopMetamorph.encode(3,Talent.HOLD_FAST.ordinal()+1,Talent.TalentType.ASSIST.ordinal()),true);
            check(r.party.pendingMetamorph(a)!=null&&r.party.pendingMetamorph(a).choices.length>0,"native third-tier choices");
            act(r,a,Kind.RESOLVE_PENDING_SCROLL,talent,r.party.pendingReadToken(a),true);
            check(a.metamorphedTalents.get(Talent.HOLD_FAST)==Talent.LIGHT_BOX&&a.pointsInTalent(Talent.LIGHT_BOX)==0,"actual native Light Box replacement");
            act(r,a,Kind.UPGRADE_TALENT,talent,0,true);
            check(box.coopThrowAllowed(a)&&!box.isEquipped(a)&&!peer.coopThrowAllowed(b)
                    &&a.buff(Shuriken_Box.shurikenRecharge.class).target==a&&b.buff(Shuriken_Box.shurikenRecharge.class)==null,"actual owner-only Light Box rank and activation");
            Buff recharge=a.buff(Shuriken_Box.shurikenRecharge.class);
            act(r,a,Kind.UPGRADE_TALENT,talent,1,true);
            check(a.buff(Shuriken_Box.shurikenRecharge.class)==recharge,"additional talent rank does not duplicate recharge actor");
            act(r,b,Kind.UPGRADE_TALENT,talent,0,true);
            check(peer.coopThrowAllowed(b)&&b.buff(Shuriken_Box.shurikenRecharge.class).target==b,"second independent Light Box");
            // Simulate the native rank-removal callback directly; actual acquisition above is via the scroll.
            a.talents.get(2).put(Talent.LIGHT_BOX,0);Talent.onTalentUpgraded(a,null);
            check(a.buff(Shuriken_Box.shurikenRecharge.class)==null&&!box.coopThrowAllowed(a),"replaced talent immediately removes obsolete recharge actor");
            act(r,a,Kind.UPGRADE_TALENT,talent,0,true);
            act(r,a,Kind.UPGRADE_TALENT,talent,1,true);
            int stock=box.coopCharge(),other=peer.coopCharge();
            act(r,a,Kind.THROW_SHURIKEN,handle(r,b,peer),cell,false);
            int empty=CoopShurikenBoxSmoke.emptyAim(r,a,box);
            act(r,a,Kind.THROW_SHURIKEN,handle(r,a,box),empty,true);
            check(box.coopCharge()==stock-1&&peer.coopCharge()==other,"backpack uses exact own native charge");
            CoopEquipmentSmoke.equip(r,a,box,CoopEquipment.ARTIFACT);
            check(a.buffs(Shuriken_Box.shurikenRecharge.class).size()==1&&box.isEquipped(a),"single actor equipped");
            CoopEquipmentSmoke.remove(r,a,box);
            check(a.buffs(Shuriken_Box.shurikenRecharge.class).size()==1&&box.coopThrowAllowed(a)&&!box.isEquipped(a),"still one active backpack actor");
            int at=a.pos;
            act(r,a,Kind.DROP_ITEM,handle(r,a,box),1,true);
            check(a.buff(Shuriken_Box.shurikenRecharge.class)==null&&!a.belongings.contains(box),"drop detaches former recharge actor");
            int peerAt=b.pos,park=CoopShurikenBoxSmoke.emptyAim(r,b,peer);
            check(park!=at&&park!=peerAt,"free seat for transfer fixture");
            CoopFirstShopSmoke.moveFixture(r,a,park);
            CoopFirstShopSmoke.moveFixture(r,b,at);
            act(r,b,Kind.PICKUP_ITEM,ground(r,at),0,false);
            check(b.buffs(Shuriken_Box.shurikenRecharge.class).size()==1&&!b.belongings.contains(box),"duplicate unique native artifact cannot attach a second actor");
            CoopFirstShopSmoke.moveFixture(r,b,peerAt);
            act(r,b,Kind.DROP_ITEM,handle(r,b,peer),1,true);
            check(b.buff(Shuriken_Box.shurikenRecharge.class)==null,"peer own artifact detached before transfer");
            CoopFirstShopSmoke.moveFixture(r,b,at);
            act(r,b,Kind.PICKUP_ITEM,ground(r,at),0,true);
            check(b.belongings.contains(box)&&box.coopThrowAllowed(b)&&!box.coopThrowAllowed(a)
                    &&b.buff(Shuriken_Box.shurikenRecharge.class).target==b&&a.buff(Shuriken_Box.shurikenRecharge.class)==null,"exact physical item activates new owner only");
            act(r,b,Kind.DROP_ITEM,handle(r,b,box),1,true);
            CoopFirstShopSmoke.moveFixture(r,b,peerAt);
            act(r,b,Kind.PICKUP_ITEM,ground(r,peerAt),0,true);
            CoopFirstShopSmoke.moveFixture(r,a,at);
            act(r,a,Kind.PICKUP_ITEM,ground(r,at),0,true);
            check(a.buffs(Shuriken_Box.shurikenRecharge.class).size()==1&&a.belongings.contains(box)&&box.coopThrowAllowed(a),"pickup reattaches exact item to current owner");
            Bundle state=r.checkpoint(),proof=new Bundle();
            for(int x=0;x<2;x++){
                Hero h=r.party.heroes()[x];Shuriken_Box p=CoopShurikenBoxSmoke.box(h);
                Buff buff=h.buff(Shuriken_Box.shurikenRecharge.class);
                proof.put("id"+x,buff.id());proof.put("cool"+x,buff.cooldown());proof.put("charge"+x,p.coopCharge());
            }
            state.put("lightBoxProof",proof);try(CoopRoomStore store=new CoopRoomStore(path)){store.write(state);}
            System.out.println("PASS Light Box native owner, rank, equip/unequip, drop/pickup and throw seat="+seat);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);java.nio.file.Path path=Paths.get(args[2]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-light-box-"),"0.3.2fix1",1006);
            if("write".equals(args[1])){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){save(r,seat,path);}
            }else try(CoopRoomStore store=new CoopRoomStore(path)){
                Bundle state=store.read(),proof=state.getBundle("lightBoxProof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                    for(int i=0;i<2;i++){
                        Hero h=r.party.heroes()[i];Shuriken_Box box=CoopShurikenBoxSmoke.box(h);
                        Buff buff=h.buff(Shuriken_Box.shurikenRecharge.class);
                        check(h.hasTalent(Talent.LIGHT_BOX)&&!box.isEquipped(h)&&box.coopThrowAllowed(h)&&buff!=null&&buff.target==h
                                &&buff.id()==proof.getInt("id"+i)&&Math.abs(buff.cooldown()-proof.getFloat("cool"+i))<.001f
                                &&box.coopCharge()==proof.getInt("charge"+i),"native persisted backpack actor and charge");
                        r.party.inputs().setConnected(i,true);
                    }
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero h=r.party.heroes()[seat];Shuriken_Box box=CoopShurikenBoxSmoke.box(h);
                    int stock=box.coopCharge();
                    act(r,h,Kind.THROW_SHURIKEN,handle(r,h,box),CoopShurikenBoxSmoke.emptyAim(r,h,box),true);
                    check(box.coopCharge()==stock-1,"actual post-restart backpack action");
                    System.out.println("PASS fresh JVM exact native Light Box seat="+seat);
                }
            }
        }
    }

    /** Controlled, already-equipped native Nature's Power diagnostic. The
     * real Huntress start and crown pickup are used; choice gate stays closed
     * while Nature's Wrath's environment branches remain unaudited. */
    public static final class NaturesPowerSmoke {
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.NaturesPower.naturesPowerTracker> TRACKER=
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.NaturesPower.naturesPowerTracker.class;
        private static com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor armor(Hero h){
            return (com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor)h.belongings.armor;
        }
        private static float time(Actor a){return Actor.absoluteTime()+a.cooldown();}
        private static void near(float a,float b,String label){check(Math.abs(a-b)<.001f,label+" got="+a+" expected="+b);}
        private static void decision(CoopGeneratedRun r,Hero h){
            for(int n=0;n<2000;n++){
                Actor next=r.driver.due();
                if(next==h&&r.driver.recovery(r.party.slotOf(h))==null)return;
                CoopWandAreaSmoke.next(r);
            }
            throw new AssertionError("native decision boundary");
        }
        public static int fixture(CoopGeneratedRun r,int seat,boolean ranked){
            return fixture(r,seat,ranked,false);
        }
        private static int prepareCrown(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            check(h.heroClass==HeroClass.HUNTRESS&&p.heroClass==HeroClass.HUNTRESS,"two actual original Huntress starts");
            CoopTransitionSmoke.clearThreats(r);
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c-w);
            h.upLevel(29);p.upLevel(5);
            int depth=Dungeon.depth;Dungeon.depth=20;
            check(r.party.ledger().registerBoss(20,0,54321),"controlled native crown receipt");
            r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown(),h.pos);
            int id=-1;
            for(CoopWorldJournal.HeapView item:r.driver.journal().snapshot(seat).visibleHeaps)
                if(item.cell==h.pos)id=item.itemHandle;
            act(r,h,Kind.PICKUP_ITEM,id,0,true);
            Dungeon.depth=depth;
            check(r.party.crownUnlocked()&&r.party.canChooseArmorAbility(h,1)&&r.party.canChooseArmorAbility(h,2)
                    &&r.party.canChooseArmorAbility(h,3)&&h.armorAbility==null&&p.armorAbility==null,
                    "original physical crown unlocks audited choices only, choices remain personal");
            return c;
        }
        private static int addRat(CoopGeneratedRun r,int c,boolean wrath) {
            Rat m=CoopWandAreaSmoke.rat(r,c+1,wrath?5000:500,wrath?5000:500);m.defenseSkill=0;
            r.party.refreshVision();return c+1;
        }
        /** Same physical crown and original room, no class armor preinstalled for the wire test. */
        public static int socketFixture(CoopGeneratedRun r,int seat) {
            return addRat(r,prepareCrown(r,seat),false);
        }
        public static int fixture(CoopGeneratedRun r,int seat,boolean ranked,boolean wrath){
            int c=prepareCrown(r,seat);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            act(r,h,Kind.CHOOSE_ARMOR_ABILITY,4,0,false);
            act(r,h,Kind.CHOOSE_ARMOR_ABILITY,2,0,true);
            check(r.party.armorAbilityIndex(h)==2&&h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.NaturesPower
                    &&h.buffs(com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor.Charger.class).size()==1
                    &&h.belongings.armor instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.HuntressArmor
                    &&p.armorAbility==null,"real native second crown selection, one charger, no peer conversion");
            near(armor(h).charge,50f,"native initial crown charge");
            // Controlled fixture charge for repeated original random plant and duration tests.
            armor(h).charge=100f;
            if(ranked){
                for(Talent t:new Talent[]{Talent.GROWING_POWER,Talent.WILD_MOMENTUM})
                    for(int rank=0;rank<2;rank++)act(r,h,Kind.UPGRADE_TALENT,t.ordinal()+1,rank,true);
                act(r,h,Kind.UPGRADE_TALENT,Talent.HEROIC_ENERGY.ordinal()+1,0,true);
            }
            act(r,p,Kind.UPGRADE_TALENT,Talent.NATURES_WRATH.ordinal()+1,0,false);
            if(wrath){
                for(int rank=0;rank<4;rank++)act(r,h,Kind.UPGRADE_TALENT,Talent.NATURES_WRATH.ordinal()+1,rank,true);
                check(h.pointsInTalent(Talent.NATURES_WRATH)==4&&p.pointsInTalent(Talent.NATURES_WRATH)==0,"actual rank4 only on owner");
            }else act(r,h,Kind.UPGRADE_TALENT,Talent.NATURES_WRATH.ordinal()+1,1,false);
            return addRat(r,c,wrath);
        }
        private static void activate(CoopGeneratedRun r,Hero h,Hero p,boolean ranked){
            SpiritBow bow=h.belongings.getItem(SpiritBow.class),pb=p.belongings.getItem(SpiritBow.class);
            decision(r,h);
            Buff.affect(h,Invisibility.class,20f);Buff.affect(p,Invisibility.class,20f);
            float speed=h.speed(),delay=bow.delayFactor(h),peerSpeed=p.speed(),peerDelay=pb.delayFactor(p);
            float now=time(h),other=time(p),charge=armor(h).charge,cost=h.armorAbility.chargeUse(h);long commits=h.actionSpendCount();
            near(cost,ranked?35f*.88f:35f,"native heroic energy charge");
            act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
            check(h.actionSpendCount()==commits+1&&h.buff(TRACKER)!=null&&p.buff(TRACKER)==null
                    &&h.buff(Invisibility.class)==null&&p.buff(Invisibility.class)!=null,"actual own activation and invisibility only");
            near(time(h)-now,1f,"native one-turn activation");near(time(p),other,"peer clock");
            near(armor(h).charge,charge-cost,"exact charge");
            near(h.speed(),speed*(ranked?2.5f:2f),"native movement multiplier");
            near(bow.delayFactor(h),delay/(1f+(ranked?10f:8f)/24f),"native growing-power bow delay");
            near(p.speed(),peerSpeed,"partner speed unchanged");near(pb.delayFactor(p),peerDelay,"partner bow unchanged");
            check(h.buff(TRACKER).extensionsLeft==2&&bow.coopAimAllowed(h)&&pb.coopAimAllowed(p),"two native extension opportunities; both real bows remain usable");
            for(int slot=0;slot<2;slot++){
                CoopWorldJournal.Frame f=r.driver.journal().snapshot(slot);
                check(f.event.kind==Kind.ACTIVATE_ARMOR_ABILITY,"actual ability receipt");
                com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient.validateFrame(
                        new com.badlogic.gdx.utils.JsonReader().parse(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(f,true,-1)),slot);
            }
        }
        private static void live(CoopGeneratedRun r,int seat,boolean ranked,java.nio.file.Path out)throws Exception{
            int c=fixture(r,seat,ranked);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            SpiritBow bow=h.belongings.getItem(SpiritBow.class);
            act(r,p,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,false);
            activate(r,h,p,ranked);
            decision(r,h);
            float before=time(h),other=time(p),arrowDelay=bow.knockArrow().castDelay(h,c);
            shoot(r,h,bow,c,true);
            near(time(h)-before,arrowDelay,"real empowered fractional bow action");near(time(p),other,"peer fractional time unchanged");
            check(h.buff(TRACKER).extensionsLeft==2,"nonlethal native arrow cannot extend");
            // A visible passive rat keeps the authority in combat while the
            // controlled actor test exercises a genuine movement action.
            decision(r,h);
            int cell=h.pos+r.floor.width();
            check(r.floor.passable[cell]&&Actor.findChar(cell)==null,"controlled walk tile");
            float movement=1f/h.speed();before=time(h);other=time(p);
            act(r,h,Kind.CELL,cell,0,true);
            check(h.pos==cell,"actual empowered move");
            near(time(h)-before,movement,"native faster movement");near(time(p),other,"peer uncharged by movement");
            // Move only the test actors back to a known open aim line.
            CoopFirstShopSmoke.moveFixture(r,h,c-3);
            Char existing=Actor.findChar(c);
            if(existing instanceof Rat)((Rat)existing).destroyWithoutRewards();
            r.party.refreshVision();
            if(ranked){
                for(int i=0;i<3;i++){
                    Rat target=CoopWandAreaSmoke.rat(r,c,1,1);target.defenseSkill=0;
                    for(int retry=0;retry<5&&target.isAlive();retry++){
                        decision(r,h);
                        com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.NaturesPower.naturesPowerTracker tracker=h.buff(TRACKER);
                        check(tracker!=null,"active native buff throughout kill");
                        float expires=time(tracker);int left=tracker.extensionsLeft;
                        shoot(r,h,bow,c,true);
                        if(target.isAlive()){
                            check(tracker.extensionsLeft==left,"miss cannot extend");
                        }else{
                            near(time(tracker)-expires,i<2?2f:0f,"native extension after real lethal shot");
                            check(tracker.extensionsLeft==Math.max(0,1-i),"two extensions, then exhausted");
                        }
                    }
                    check(!target.isAlive(),"actual native lethal arrow");
                }
                check(p.buff(TRACKER)==null&&h.buff(TRACKER).extensionsLeft==0,"no partner extension or renewable cap");
            }
            if(out!=null){
                decision(r,h);
                Bundle state=r.checkpoint(),proof=new Bundle();
                check(h.buff(TRACKER)!=null,"active tracker pre checkpoint");
                proof.put("id",h.buff(TRACKER).id());proof.put("cooldown",h.buff(TRACKER).cooldown());
                proof.put("left",h.buff(TRACKER).extensionsLeft);proof.put("charge",armor(h).charge);
                state.put("natureProof",proof);
                try(CoopRoomStore store=new CoopRoomStore(out)){store.write(state);}
            }
            check(Dungeon.hero==r.party.heroes()[0],"primary never impersonated");
            System.out.println("PASS Nature's Power actual owner activation, charge, fractional clock and native capped extension seat="+seat+" ranked="+ranked);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-nature-actor-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                    Bundle root=store.read(),proof=root.getBundle("natureProof");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                        check(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.NaturesPower
                                &&h.buff(TRACKER)!=null&&p.buff(TRACKER)==null&&h.buff(TRACKER).id()==proof.getInt("id")
                                &&h.buff(TRACKER).extensionsLeft==proof.getInt("left")&&h.buff(TRACKER).extensionsLeft==0,
                                "fresh JVM actual personal exhausted extension tracker");
                        near(h.buff(TRACKER).cooldown(),proof.getFloat("cooldown"),"native buff deadline");
                        near(armor(h).charge,proof.getFloat("charge"),"private charge");
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        decision(r,h);
                        float remaining=h.buff(TRACKER).cooldown();
                        act(r,h,Kind.WAIT,-1,0,true);
                        check(h.buff(TRACKER)!=null&&h.buff(TRACKER).extensionsLeft==0&&remaining>0,"actual resumed exhausted tracker");
                        System.out.println("PASS fresh JVM Nature's Power private effective timer and extension cap seat="+seat);
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                live(r,seat,!mode.equals("base"),mode.equals("write")?Paths.get(args[2]):null);
            }
        }
    }

    /** Sample real successful/missed attacks with the original rank-4 RNG.
     * Never call a selected plant directly or replace the native random draw. */
    public static final class NaturesWrathSmoke {
        private static Fire flame(CoopGeneratedRun r){return (Fire)r.floor.blobs.get(Fire.class);}
        private static void clearFire(CoopGeneratedRun r){
            Fire fire=flame(r);
            if(fire!=null)fire.fullyClear(); // isolated fixture between independent shots
        }
        private static int observed(Rat target,Hero owner,Fire fire,int cell){
            if(target.buff(Blindness.class)!=null){
                check(target.buff(Cripple.class)!=null,"native Blindweed also cripples");return 1;
            }
            if(fire!=null&&fire.provenOwnerAt(cell)==owner)return 2;
            if(target.buff(Frost.class)!=null)return 4;
            if(target.buff(Poison.class)!=null){
                check(target.buff(Poison.class).responsibleChar(target)==owner,"native poison source");return 8;
            }
            if(target.buff(Vertigo.class)!=null)return 16;
            return 0;
        }
        private static void live(CoopGeneratedRun r,int seat,java.nio.file.Path out)throws Exception{
            int cell=NaturesPowerSmoke.fixture(r,seat,false,true);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int w=r.floor.width();
            SpiritBow bow=h.belongings.getItem(SpiritBow.class);
            CoopFirstShopSmoke.moveFixture(r,p,cell-w);
            r.party.refreshVision();
            NaturesPowerSmoke.activate(r,h,p,false);
            int seen=0,misses=0,ordinary=0;
            Rat previous=(Rat)Actor.findChar(cell);
            Rat finalPoison=null;
            // Deterministic stream, actual native actor hit pipeline. 4/12 chance
            // conditional on native hit, five original outcomes equiprobable.
            for(int n=0;n<350;n++){
                if(previous!=null&&previous.isAlive())previous.destroyWithoutRewards();
                clearFire(r);
                NaturesPowerSmoke.decision(r,h);
                Buff.detach(p,Frost.class);
                if(h.buff(NaturesPowerSmoke.TRACKER)==null){
                    NaturesPowerSmoke.armor(h).charge=100f;
                    act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
                    NaturesPowerSmoke.decision(r,h);
                }
                // A real heap fixture on the adjacent icecap tile; no synthetic
                // status injection to identify the proc and no private RNG peek.
                int heapCell=cell+w;
                Heap old=r.floor.heaps.get(heapCell);
                if(old!=null)old.destroy();
                r.floor.drop(new MysteryMeat(),heapCell);
                Rat target=CoopWandAreaSmoke.rat(r,cell,5000,5000);
                target.defenseSkill=0;
                previous=target;
                r.party.refreshVision();
                long dealt=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
                Random.pushGenerator(9000L+n);
                try{shoot(r,h,bow,cell,true);}finally{Random.popGenerator();}
                int branch=observed(target,h,flame(r),cell);
                if(target.HP==5000){misses++;check(branch==0,"miss cannot trigger a plant");}
                else{
                    check(r.party.combatStats().run(seat).dealt-dealt==5000-target.HP
                            &&r.party.combatStats().run(1-seat).dealt==other,"actual native arrow owner damage");
                    if(branch==0)ordinary++;
                }
                if(branch==4){
                    check(p.buff(Frost.class)==null,"default friendly-fire denies Icecap collateral");
                    Heap heap=r.floor.heaps.get(heapCell);
                    check(heap!=null&&heap.peek() instanceof FrozenCarpaccio,"actual radius-one ground meat freezes");
                    check(target.buff(Frost.class).cooldown()>0,"real native freeze timer");
                }
                if(branch==2){
                    check(flame(r).cur[cell]==2,"native Firebloom duration 2");
                    check(flame(r).provenOwnerAt(cell)==h,"real blob provenance");
                }
                if(branch==8){
                    check(target.buff(Poison.class).nextTurnDamage().length>0,"real poison scheduled");
                }
                check(p.buff(NaturesPowerSmoke.TRACKER)==null&&p.pointsInTalent(Talent.NATURES_WRATH)==0,
                        "peer cannot gain personal crown proc");
                seen|=branch;
                if(seen==31&&ordinary>0&&branch==8){finalPoison=target;break;}
            }
            check(seen==31&&ordinary>0&&finalPoison!=null,"all five original plants and ordinary shots from native RNG, mask="+seen);
            check(Dungeon.hero==r.party.heroes()[0]&&bow.quantity()==1,"primary untouched and real bow preserved");
            if(out!=null){
                Bundle state=r.checkpoint(),proof=new Bundle();
                proof.put("target",finalPoison.id());
                proof.put("poison",finalPoison.buff(Poison.class).id());
                state.put("wrathProof",proof);
                try(CoopRoomStore store=new CoopRoomStore(out)){store.write(state);}
            }
            System.out.println("PASS native Nature's Wrath rank4 five plants, no-proc shots, icecap heap and FF, source seat="+seat+" misses="+misses+" ordinary="+ordinary);
        }

        private static void ensureActive(CoopGeneratedRun r,Hero h){
            NaturesPowerSmoke.decision(r,h);
            if(h.buff(NaturesPowerSmoke.TRACKER)==null){
                NaturesPowerSmoke.armor(h).charge=100f; // fixture, native activation below
                act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
                NaturesPowerSmoke.decision(r,h);
            }
        }
        private static Heap meat(CoopGeneratedRun r,int cell){
            Heap old=r.floor.heaps.get(cell);
            if(old!=null)old.destroy();
            return r.floor.drop(new MysteryMeat(),cell);
        }
        private static boolean frozen(CoopGeneratedRun r,int cell){
            Heap heap=r.floor.heaps.get(cell);
            return heap!=null&&heap.peek() instanceof FrozenCarpaccio;
        }

        private static void boundaries(CoopGeneratedRun r,int seat){
            int cell=NaturesPowerSmoke.fixture(r,seat,false,true),w=r.floor.width();
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            SpiritBow bow=h.belongings.getItem(SpiritBow.class);
            CoopFirstShopSmoke.moveFixture(r,p,cell-w);
            r.party.refreshVision();
            // Remove only test actors' risky freezeable potions. Their actual
            // unowned shatter callbacks are a separate, still gated boundary.
            for(Item item:new java.util.ArrayList<Item>(p.belongings.backpack.items))
                if(item instanceof Potion||item instanceof MysteryMeat)item.detachAll(p.belongings.backpack);
            Rat previous=(Rat)Actor.findChar(cell);
            NaturesPowerSmoke.activate(r,h,p,false);
            int dead=0;
            for(int n=0;n<350&&dead!=3;n++){
                if(previous!=null&&previous.isAlive())previous.destroyWithoutRewards();
                clearFire(r);ensureActive(r,h);meat(r,cell+w);
                Rat target=CoopWandAreaSmoke.rat(r,cell,1,1);target.defenseSkill=0;previous=target;
                Random.pushGenerator(12000L+n);
                try{shoot(r,h,bow,cell,true);}finally{Random.popGenerator();}
                if(!target.isAlive()){
                    if(flame(r)!=null&&flame(r).provenOwnerAt(cell)==h)dead|=1;
                    if(frozen(r,cell+w)){
                        dead|=2;check(p.buff(Frost.class)==null,"dead-target Icecap still protects teammate");
                    }
                }
            }
            check(dead==3,"dead targets retain both original environmental plants, mask="+dead);
            // Native consent and water: a real Icecap hits an ice-immune
            // monster's area, not the monster; a consented adjacent Hero
            // still receives real frost and their own inventory side effect.
            CoopWandAreaSmoke.allowFriendlyFire(r);
            check(new MysteryMeat().collect(p.belongings.backpack),"peer test raw meat");
            Level.set(p.pos,Terrain.WATER);
            boolean ice=false;
            for(int n=0;n<350&&!ice;n++){
                if(previous!=null&&previous.isAlive())previous.destroyWithoutRewards();
                clearFire(r);ensureActive(r,h);meat(r,cell+w);
                Rat target=CoopWandAreaSmoke.rat(r,cell,5000,5000);target.defenseSkill=0;previous=target;
                target.properties.add(Char.Property.ICY);
                check(target.isImmune(Frost.class),"original native icy property");
                Random.pushGenerator(13000L+n);
                try{shoot(r,h,bow,cell,true);}finally{Random.popGenerator();}
                if(frozen(r,cell+w)){
                    ice=true;
                    check(target.buff(Frost.class)==null,"native icy immunity prevents Frost");
                    Frost peer=p.buff(Frost.class);
                    check(peer!=null&&peer.cooldown()>=Frost.DURATION*3-.001f
                            &&p.belongings.getItem(FrozenCarpaccio.class)!=null
                            &&p.belongings.getItem(MysteryMeat.class)==null,"actual consented water duration and peer inventory freeze");
                    CoopWandAreaSmoke.disableFriendlyFire(r,p);
                    Buff.detach(p,Frost.class);
                }
            }
            check(ice&&!r.party.friendlyFire(),"real Icecap consent and one-vote revoke");
            Level.set(p.pos,Terrain.EMPTY);
            // Each native immunity is exercised on a real committed arrow.
            // A HazardAssistTracker with no other result distinguishes the
            // relevant resisted plant from a random no-proc attack.
            for(Char.Property prop:new Char.Property[]{Char.Property.INORGANIC,Char.Property.IMMOVABLE}){
                boolean resisted=false;
                for(int n=0;n<350&&!resisted;n++){
                    if(previous!=null&&previous.isAlive())previous.destroyWithoutRewards();
                    clearFire(r);ensureActive(r,h);meat(r,cell+w);
                    Rat target=CoopWandAreaSmoke.rat(r,cell,5000,5000);target.defenseSkill=0;previous=target;
                    target.properties.add(prop);
                    check(target.isImmune(prop==Char.Property.INORGANIC?Poison.class:Vertigo.class),"native immunity");
                    Random.pushGenerator(14000L+n+(prop==Char.Property.IMMOVABLE?1000:0));
                    try{shoot(r,h,bow,cell,true);}finally{Random.popGenerator();}
                    resisted=target.buff(Trap.HazardAssistTracker.class)!=null&&observed(target,h,flame(r),cell)==0;
                }
                check(resisted,"native committed plant resisted by "+prop);
            }
            // Firebloom's exact delayed native fire: its two-tick blob
            // burns a real ground dew and starts owner-attributed Burning.
            boolean burned=false;
            for(int n=0;n<350&&!burned;n++){
                if(previous!=null&&previous.isAlive())previous.destroyWithoutRewards();
                clearFire(r);ensureActive(r,h);
                Heap old=r.floor.heaps.get(cell);if(old!=null)old.destroy();
                r.floor.drop(new Dewdrop(),cell);
                Rat target=CoopWandAreaSmoke.rat(r,cell,5000,5000);target.defenseSkill=0;previous=target;
                Random.pushGenerator(16000L+n);
                try{shoot(r,h,bow,cell,true);}finally{Random.popGenerator();}
                if(flame(r)==null||flame(r).provenOwnerAt(cell)!=h)continue;
                for(int tick=0;tick<200&&target.buff(Burning.class)==null;tick++)CoopWandAreaSmoke.next(r);
                Burning burning=target.buff(Burning.class);
                check(burning!=null&&burning.responsibleChar(target)==h&&r.floor.heaps.get(cell)==null,
                        "real delayed Firebloom burning owner and evaporated ground dew");
                int hp=target.HP;long dealt=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
                for(int tick=0;tick<200&&target.HP==hp;tick++)CoopWandAreaSmoke.next(r);
                check(target.HP<hp&&r.party.combatStats().run(seat).dealt-dealt==hp-target.HP
                        &&r.party.combatStats().run(1-seat).dealt==other,"real delayed fire damage credited to source only");
                burned=true;
            }
            check(burned&&Dungeon.hero==r.party.heroes()[0],"actual Firebloom environmental source");
            // The actual original Icecap's radius must survive a nested
            // frozen Purity bottle calling PathFinder for a larger area.
            boolean radius=false;
            for(int n=0;n<350&&!radius;n++){
                if(previous!=null&&previous.isAlive())previous.destroyWithoutRewards();
                clearFire(r);ensureActive(r,h);meat(r,cell+w);meat(r,cell+2);
                Heap old=r.floor.heaps.get(cell-w);if(old!=null)old.destroy();
                r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity(),cell-w);
                Rat target=CoopWandAreaSmoke.rat(r,cell,5000,5000);target.defenseSkill=0;previous=target;
                Random.pushGenerator(17000L+n);
                try{shoot(r,h,bow,cell,true);}finally{Random.popGenerator();}
                if(frozen(r,cell+w)){
                    radius=true;
                    check(r.floor.heaps.get(cell-w)==null&&!frozen(r,cell+2)&&r.floor.heaps.get(cell+2).peek() instanceof MysteryMeat,
                            "real Icecap radius unchanged by larger native Purity PathFinder callback");
                }
            }
            check(radius,"actual Native Icecap re-entrant geometry");
            System.out.println("PASS native Nature's Wrath slain-target environment, water Icecap, consent/revoke, native immunity, delayed fire and nested radius seat="+seat);
        }

        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-wrath-"),"0.3.2fix1",1006);
            java.nio.file.Path path=Paths.get(args[2]);
            if(args[1].equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(path)){
                    Bundle state=store.read(),proof=state.getBundle("wrathProof");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                        Hero h=r.party.heroes()[seat];
                        Char target=(Char)Actor.findById(proof.getInt("target"));
                        Poison poison=target.buff(Poison.class);
                        check(poison!=null&&poison.id()==proof.getInt("poison")&&poison.responsibleChar(target)==h
                                &&h.pointsInTalent(Talent.NATURES_WRATH)==4,"fresh JVM actual plant poison and owner rank");
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        long owner=r.party.combatStats().run(seat).dealt,partner=r.party.combatStats().run(1-seat).dealt;
                        int hp=target.HP;
                        for(int n=0;n<200&&target.HP==hp;n++)CoopWandAreaSmoke.next(r);
                        check(target.HP<hp&&r.party.combatStats().run(seat).dealt-owner==hp-target.HP
                                &&r.party.combatStats().run(1-seat).dealt==partner,"actual resumed plant damage credited only to caster");
                        System.out.println("PASS fresh JVM original Nature's Wrath poison tick seat="+seat);
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                if(args[1].equals("boundaries"))boundaries(r,seat);
                else live(r,seat,path);
            }
        }
    }


    /** Native Spectral Blades authority. HP, placement, D20 receipt and
     * recharge resets are explicitly bounded test fixtures. */
    public static final class SpectralBladesSmoke {
        static final Talent[] TALENTS={Talent.FAN_OF_BLADES,Talent.PROJECTING_BLADES,Talent.SPIRIT_BLADES};
        static final int[] RANKS={2,2,4};
        static com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor armor(Hero h){
            return (com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor)h.belongings.armor;
        }
        public static int fixture(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            CoopTransitionSmoke.clearThreats(r);
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-2);
            CoopFirstShopSmoke.moveFixture(r,peer,c-w);
            h.upLevel(29);h.HT=h.HP=200;peer.HT=peer.HP=200;
            // Native +0 Gloves can roll 1 damage while a Rat rolls 1 DR.
            // This crown test is about actual delivery, proc and timing, not
            // a damage RNG lottery. Keep the physical original Gloves and
            // their half-turn rate, but use a legal +4 fixture weapon.
            check(h.belongings.weapon instanceof Gloves,"original physical Gloves fixture");
            h.belongings.weapon.level(4);
            check(h.belongings.weapon.min()>=5,"native minimum penetrates ordinary Rat DR even at half damage");
            int depth=Dungeon.depth;Dungeon.depth=20;
            check(r.party.ledger().registerBoss(20,0,54321),"controlled native crown receipt");
            r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown(),h.pos);
            int id=-1;
            for(CoopWorldJournal.HeapView item:r.driver.journal().snapshot(seat).visibleHeaps)if(item.cell==h.pos)id=item.itemHandle;
            check(id>0,"actual physical crown handle");
            act(r,h,Kind.PICKUP_ITEM,id,0,true);
            Dungeon.depth=depth;
            check(r.party.crownUnlocked()&&r.party.canChooseArmorAbility(h,1)&&r.party.canChooseArmorAbility(h,2)
                    &&r.party.canChooseArmorAbility(h,3),"all three native Huntress choices admitted");
            for(int cell:new int[]{c+1,c+1-w,c+1+w,c-3}){
                Rat rat=CoopWandAreaSmoke.rat(r,cell,5000,5000);rat.defenseSkill=0;
            }
            r.party.refreshVision();
            return c;
        }
        static void choose(CoopGeneratedRun r,Hero h){
            act(r,h,Kind.CHOOSE_ARMOR_ABILITY,1,0,true);
            check(r.party.armorAbilityIndex(h)==1&&h.buffs(com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor.Charger.class).size()==1,"original native crown conversion");
            armor(h).charge=100f;
        }
        static void train(CoopGeneratedRun r,Hero h){
            for(int i=0;i<TALENTS.length;i++)for(int rank=0;rank<RANKS[i];rank++)
                act(r,h,Kind.UPGRADE_TALENT,TALENTS[i].ordinal()+1,rank,true);
        }
        static Rat rat(int cell){return (Rat)Actor.findChar(cell);}
        static float time(Actor a){return Actor.absoluteTime()+a.cooldown();}
        static void cast(CoopGeneratedRun r,Hero h,Hero peer,int cell,int rays){
            NaturesPowerSmoke.decision(r,h);
            float now=time(h),other=time(peer),delay=h.peekAttackDelay(),charge=armor(h).charge,cost=h.armorAbility.chargeUse(h);
            long calls=h.actionSpendCount();int seat=r.party.slotOf(h);
            act(r,h,Kind.TARGET_ARMOR_ABILITY,cell,0,true);
            check(h.actionSpendCount()==calls+1&&Math.abs(time(h)-now-delay)<.001f&&Math.abs(time(peer)-other)<.001f,"one exact native attack-delay, not one tick per blade");
            check(Math.abs(armor(h).charge-charge+cost)<.001f,"one original crown charge cost");
            for(int viewer=0;viewer<2;viewer++){
                CoopWorldJournal.Frame f=r.driver.journal().snapshot(viewer);
                check(f.event.kind==Kind.TARGET_ARMOR_ABILITY&&f.event.actorId==h.id()&&f.event.castColor==0xFF99FFFF,"committed native spectral visual event");
                for(int tile:f.event.castTrace())check(f.renderFov()[tile],"private visibility clips every spectral edge");
                if(viewer==seat)check(f.event.castTrace().length==2*rays,"exact selected original blade targets");
                else check(f.event.inputSequence==-1,"peer does not receive private input sequence");
            }
        }
        static void live(CoopGeneratedRun r,int seat,String path)throws Exception{
            int c=fixture(r,seat),w=r.floor.width();
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            Rat main=rat(c+1),above=rat(c+1-w),below=rat(c+1+w),outside=rat(c-3);
            act(r,peer,Kind.TARGET_ARMOR_ABILITY,main.pos,0,false);
            choose(r,h);
            act(r,h,Kind.TARGET_ARMOR_ABILITY,h.pos,0,false);
            act(r,h,Kind.TARGET_ARMOR_ABILITY,peer.pos,0,false);
            NaturesPowerSmoke.decision(r,h);
            Buff.affect(h,Invisibility.class,20f);Buff.affect(peer,Invisibility.class,20f);
            long stat=r.party.combatStats().run(seat).dealt,otherStat=r.party.combatStats().run(1-seat).dealt;
            cast(r,h,peer,main.pos,1);
            check(main.HP<5000&&above.HP==5000&&below.HP==5000&&outside.HP==5000,"base native single blade");
            check(h.buff(Invisibility.class)==null&&peer.buff(Invisibility.class)!=null,"native invisibility only on caster");
            check(r.party.combatStats().run(seat).dealt-stat==5000-main.HP&&r.party.combatStats().run(1-seat).dealt==otherStat,"actual native owner damage");
            NaturesPowerSmoke.decision(r,h);armor(h).charge=100f;
            Level.set(c,Terrain.WALL);Buff.affect(h,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision.class,20f);
            r.party.refreshVision();
            check(h.fieldOfView[main.pos],"native MindVision proves target visibility, not wall penetration");
            act(r,h,Kind.TARGET_ARMOR_ABILITY,main.pos,0,false);
            Buff.detach(h,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision.class);Level.set(c,Terrain.EMPTY);r.party.refreshVision();
            main.invisible=1;act(r,h,Kind.TARGET_ARMOR_ABILITY,main.pos,0,false);main.invisible=0;
            train(r,h);
            act(r,peer,Kind.UPGRADE_TALENT,Talent.SPIRIT_BLADES.ordinal()+1,0,false);
            check(h.pointsInTalent(Talent.FAN_OF_BLADES)==2&&h.pointsInTalent(Talent.PROJECTING_BLADES)==2&&h.pointsInTalent(Talent.SPIRIT_BLADES)==4&&peer.pointsInTalent(Talent.SPIRIT_BLADES)==0,"actual personal talent ranks");
            SpiritBow bow=h.belongings.getItem(SpiritBow.class);
            bow.enchant(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Venomous());
            // Rank-4 original spirit tracker invokes the physical OWN bow's proc
            // on the actual melee attack. Check true Poison actor attribution.
            boolean poison=false;
            for(int n=0;n<20&&!poison;n++){
                NaturesPowerSmoke.decision(r,h);armor(h).charge=100f;
                int before=main.HP+above.HP+below.HP;
                stat=r.party.combatStats().run(seat).dealt;
                Random.pushGenerator(7781L+n);
                try{cast(r,h,peer,main.pos,3);}finally{Random.popGenerator();}
                int lost=before-main.HP-above.HP-below.HP;
                check(lost>0&&r.party.combatStats().run(seat).dealt-stat==lost&&outside.HP==5000,"native fan capped and all actual damage credited");
                for(Rat target:new Rat[]{main,above,below})
                    if(target.buff(Poison.class)!=null&&target.buff(Poison.class).responsibleChar(target)==h)poison=true;
            }
            check(main.HP<5000&&above.HP<5000&&below.HP<5000&&poison,"actual fan targets and owner bow enchantment proc");
            NaturesPowerSmoke.decision(r,h);armor(h).charge=100f;
            // Native MindVision makes a real target behind a wall visible.
            Level.set(c,Terrain.WALL);Buff.affect(h,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision.class,20f);
            r.party.refreshVision();
            check(h.fieldOfView[main.pos],"original MindVision sees target behind wall");
            check(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpectralBlades.canAimForCoop(h,main.pos),"original Projecting Blades wall allowance");
            int hp=main.HP;
            act(r,h,Kind.TARGET_ARMOR_ABILITY,main.pos,0,true);
            check(main.HP<hp,"actual native attack across wall");
            Level.set(c,Terrain.EMPTY);
            Buff.detach(h,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision.class);
            Buff.detach(peer,Invisibility.class);r.party.refreshVision();
            // True native hit on an authenticated partner, only after mutual opt-in.
            NaturesPowerSmoke.decision(r,h);armor(h).charge=100f;
            act(r,h,Kind.TARGET_ARMOR_ABILITY,peer.pos,0,false);
            CoopWandAreaSmoke.allowFriendlyFire(r);
            int partnerHP=peer.HP;
            for(int n=0;n<12&&peer.HP==partnerHP;n++){
                NaturesPowerSmoke.decision(r,h);armor(h).charge=100f;
                act(r,h,Kind.TARGET_ARMOR_ABILITY,peer.pos,0,true);
            }
            check(peer.HP<partnerHP&&peer.HP>0,"mutual consent authorizes actual native player hit");
            CoopWandAreaSmoke.disableFriendlyFire(r,peer);
            NaturesPowerSmoke.decision(r,h);armor(h).charge=100f;
            act(r,h,Kind.TARGET_ARMOR_ABILITY,peer.pos,0,false);
            Bundle root=r.checkpoint(),v=new Bundle();
            v.put("main",main.id());v.put("hp",main.HP);v.put("time",time(h));v.put("charge",armor(h).charge);
            v.put("above",above.id());v.put("aboveHp",above.HP);v.put("below",below.id());v.put("belowHp",below.HP);
            v.put("outside",outside.id());v.put("outsideHp",outside.HP);v.put("weaponLevel",h.belongings.weapon.level());
            v.put("dealt",r.party.combatStats().run(seat).dealt);root.put("spectral_verify",v);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
            System.out.println("PASS actual Spectral Blades actor, 3 real talents, owner bow proc, wall penetration and fractional clock seat="+seat);
        }
        static void read(int seat,String path)throws Exception{
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                Bundle root=store.read(),v=root.getBundle("spectral_verify");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];Rat target=(Rat)Actor.findById(v.getInt("main"));
                    Rat above=(Rat)Actor.findById(v.getInt("above")),below=(Rat)Actor.findById(v.getInt("below"));
                    Rat outside=(Rat)Actor.findById(v.getInt("outside"));
                    check(target!=null&&target.HP==v.getInt("hp")&&above!=null&&above.HP==v.getInt("aboveHp")
                            &&below!=null&&below.HP==v.getInt("belowHp")&&outside!=null&&outside.HP==v.getInt("outsideHp")
                            &&Math.abs(time(h)-v.getFloat("time"))<.001f
                            &&Math.abs(armor(h).charge-v.getFloat("charge"))<.001f
                            &&r.party.armorAbilityIndex(h)==1&&h.pointsInTalent(Talent.SPIRIT_BLADES)==4
                            &&h.pointsInTalent(Talent.FAN_OF_BLADES)==2&&h.pointsInTalent(Talent.PROJECTING_BLADES)==2
                            &&h.belongings.weapon instanceof Gloves&&h.belongings.weapon.level()==v.getInt("weaponLevel")
                            &&r.party.combatStats().run(seat).dealt==v.getLong("dealt")
                            &&peer.armorAbility==null,"actual native fresh-process state, targets and legal physical weapon");
                    // Restore only the controlled fixture's evasion; Rat's real
                    // native random DR remains active exactly as in the live test.
                    target.defenseSkill=above.defenseSkill=below.defenseSkill=0;
                    NaturesPowerSmoke.decision(r,h);armor(h).charge=100f;
                    int hp=target.HP,aboveHp=above.HP,belowHp=below.HP,outsideHp=outside.HP;
                    long before=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
                    cast(r,h,peer,target.pos,3);
                    int loss=hp-target.HP+aboveHp-above.HP+belowHp-below.HP;
                    check(target.HP<hp&&above.HP<aboveHp&&below.HP<belowHp&&outside.HP==outsideHp
                            &&loss>0&&r.party.combatStats().run(seat).dealt-before==loss
                            &&r.party.combatStats().run(1-seat).dealt==other,
                            "continued original native three crown attacks and exact actual owner damage after restore");
                    System.out.println("PASS actual Spectral Blades fresh JVM seat="+seat);
                }
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-spectral-"),"0.3.2fix1",1006);
            if("read".equals(args[1])){read(seat,args[2]);return;}
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){live(r,seat,args[2]);}
        }
    }
    /** Physical original crown and actual Spirit Hawk ability choice. */
    public static final class SpiritHawkSmoke{
        static com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpiritHawk.HawkAlly hawk(Hero h){
            return com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpiritHawk.coopHawk(h);
        }
        static com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor armor(Hero h){
            return (com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor)h.belongings.armor;
        }
        static float time(Actor a){return Actor.absoluteTime()+a.cooldown();}
        static void near(float a,float b,String m){check(Math.abs(a-b)<.001f,m+" "+a+" vs "+b);}
        static void rank(CoopGeneratedRun r,Hero h,Talent t,int points){
            for(int n=0;n<points;n++){CoopFirstShopSmoke.untilDue(r,h);check(r.party.canUpgradeCoopTalent(h,t.ordinal()+1,n),"hawk rank eligibility "+t+" rank="+n+" level="+h.lvl+" available="+h.talentPointsAvailable(4));act(r,h,Kind.UPGRADE_TALENT,t.ordinal()+1,n,true);}
            check(h.pointsInTalent(t)==points,"native rank "+t);
        }
        static void spawn(CoopGeneratedRun r,Hero h){
            Hero p=r.party.heroes()[1-r.party.slotOf(h)];
            CoopFirstShopSmoke.untilDue(r,h);
            float t=time(h),pt=time(p),cost=h.armorAbility.chargeUse(h),charge=armor(h).charge;
            act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
            near(time(h),t+1,"native summon one turn");near(time(p),pt,"peer clock");
            near(cost,35,"native charge");near(armor(h).charge,charge-cost,"charge deducted");
            check(hawk(h)!=null&&CoopParty.summonOwner(hawk(h))==h&&hawk(h).HP==10&&hawk(h).HT==10
                    &&h.armorAbility.chargeUse(h)==0&&r.party.armorTargeting(h),"native owned hawk");
        }
        static void command(CoopGeneratedRun r,Hero h,int cell){
            Hero p=r.party.heroes()[1-r.party.slotOf(h)];CoopFirstShopSmoke.untilDue(r,h);
            float t=time(h),pt=time(p),charge=armor(h).charge;
            act(r,h,Kind.TARGET_ARMOR_ABILITY,cell,0,true);
            near(time(h),t,"native zero-time command");near(time(p),pt,"peer clock");near(armor(h).charge,charge,"no extra charge");
        }

        static void vision(CoopGeneratedRun r,Hero h,Hero p){
            int origin=hawk(h).pos,unknown=-1;boolean found=false;
            for(int c=0;c<r.floor.length()&&!found;c++){
                if(h.fieldOfView[c]||p.fieldOfView[c]||!com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.safeDroneCell(r.floor,c))continue;
                unknown=c;hawk(h).pos=c;r.party.refreshVision();
                found=h.fieldOfView[c]&&!p.fieldOfView[c]&&r.floor.visited[c]&&r.floor.heroFOV[c];
            }
            hawk(h).pos=origin;r.party.refreshVision();
            check(found,"hawkeye private live sight and shared exploration");
            command(r,h,unknown);check(hawk(h).defendingCell()==unknown,"native scout direction to unseen cell without hidden-state query");
            command(r,h,h.pos);
        }
        static void flight(CoopGeneratedRun r,Hero h){
            CoopFirstShopSmoke.untilDue(r,h);
            int dest=-1;
            for(int d:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int cell=hawk(h).pos+d;
                if(r.floor.adjacent(hawk(h).pos,cell)&&com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.safeDroneCell(r.floor,cell)){dest=cell;break;}
            }
            check(dest>=0,"safe adjacent original flight destination");command(r,h,dest);
            boolean moved=false;
            for(int n=0;n<500&&!moved;n++){
                Actor due=r.driver.due();int before=hawk(h).pos;
                float clock=time(hawk(h)),life=hawk(h).remainingTime(),delay=1f/hawk(h).speed();
                CoopWandAreaSmoke.next(r);
                if(due==hawk(h)&&hawk(h).pos!=before){
                    check(hawk(h).pos==dest,"actual directed flying actor");
                    near(time(hawk(h))-clock,delay,"native fractional flight clock");
                    near(life-hawk(h).remainingTime(),delay,"native lifetime spends fractional turn");moved=true;
                }
            }
            check(moved,"actual native hawk flight");
        }
        static void combat(CoopGeneratedRun r,Hero h){
            int seat=r.party.slotOf(h),cell=-1;
            for(int d:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int c=hawk(h).pos+d;
                if(r.floor.adjacent(hawk(h).pos,c)&&h.fieldOfView[c]&&com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.safeDroneCell(r.floor,c)){cell=c;break;}
            }
            check(cell>=0,"safe actual target");
            Rat target=CoopWandAreaSmoke.rat(r,cell,500,500);target.defenseSkill=0;
            Actor.rebaseCoopActor(target,200f);r.party.refreshVision();command(r,h,cell);
            boolean hit=false;
            for(int n=0;n<500&&!hit;n++){
                Actor due=r.driver.due();int before=target.HP;
                long dealt=r.party.combatStats().run(seat).dealt,peer=r.party.combatStats().run(1-seat).dealt;
                CoopWandAreaSmoke.next(r);
                if(due==hawk(h)&&target.HP<before){
                    check(r.party.combatStats().run(seat).dealt==dealt+before-target.HP&&r.party.combatStats().run(1-seat).dealt==peer,"own hawk damage");
                    check(target.buff(Blindness.class)!=null&&target.buff(Cripple.class)!=null,"native eyes impair actual target");
                    hit=true;
                }
            }
            check(hit,"native actor attack");target.destroyWithoutRewards();r.party.refreshVision();
        }

        public static int socketFixture(CoopGeneratedRun r,int seat){
            int c=NaturesPowerSmoke.prepareCrown(r,seat);Hero p=r.party.heroes()[1-seat];p.upLevel(30-p.lvl);return c;
        }
        static void write(CoopGeneratedRun r,int seat,String path)throws Exception{
            NaturesPowerSmoke.prepareCrown(r,seat);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];p.upLevel(30-p.lvl);
            for(Hero a:r.party.heroes()){
                check(r.party.canChooseArmorAbility(a,3),"native third crown available independently");
                act(r,a,Kind.CHOOSE_ARMOR_ABILITY,3,0,true);
                check(r.party.armorAbilityIndex(a)==3&&a.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpiritHawk
                      &&a.buffs(com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor.Charger.class).size()==1,"native real crown conversion and unique charger");
                near(armor(a).charge,50f,"native starting charge");
            }
            rank(r,h,Talent.EAGLE_EYE,3);rank(r,h,Talent.GO_FOR_THE_EYES,3);rank(r,h,Talent.SWIFT_SPIRIT,2);rank(r,p,Talent.SWIFT_SPIRIT,1);
            spawn(r,h);vision(r,h,p);spawn(r,p);
            check(hawk(h)!=hawk(p)&&hawk(h).eagleEyeRank()==3&&hawk(p).eagleEyeRank()==0,"independent native hawks");
            near(hawk(h).speed(),3,"owner native speed");near(hawk(p).speed(),2.5f,"peer native speed");
            for(int n=0;n<4;n++)check(hawk(h).defenseSkill(p)==Char.INFINITE_EVASION,"native dodge budget");
            check(hawk(h).defenseSkill(p)!=Char.INFINITE_EVASION&&hawk(p).usedDodges()==0,"own dodge budget exhaustion");
            CoopFirstShopSmoke.untilDue(r,p);int ownHawk=hawk(h).id(),ownDefend=hawk(h).defendingCell();boolean ownFollow=hawk(h).movingToOwner();
            command(r,p,h.pos);check(hawk(h)!=null&&hawk(h).id()==ownHawk&&hawk(h).defendingCell()==ownDefend&&hawk(h).movingToOwner()==ownFollow,"peer click issues command only to its own hawk");
            flight(r,h);combat(r,h);command(r,h,h.pos);check(hawk(h).movingToOwner(),"actual follow owner");
            for(int i=0;i<2;i++)com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient.validateFrame(
                new com.badlogic.gdx.utils.JsonReader().parse(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(r.driver.journal().snapshot(i),true,-1)),i);
            int id=hawk(h).id(),pid=hawk(p).id();
            CoopTransitionSmoke.clearThreats(r);
            com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition exit=CoopTransitionSmoke.stair(r.floor,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT);
            CoopTransitionSmoke.place(r,exit);CoopTransitionSmoke.untilHero(r);CoopTransitionSmoke.vote(r,exit);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==2,"native transition");
            check(hawk(h)!=null&&hawk(p)!=null&&hawk(h).id()==id&&hawk(p).id()==pid,"native hawks migrate");
            Bundle root=r.checkpoint(),v=new Bundle();
            for(int i=0;i<2;i++){Hero a=r.party.heroes()[i];v.put("id"+i,hawk(a).id());v.put("life"+i,hawk(a).remainingTime());v.put("time"+i,time(hawk(a)));v.put("dodges"+i,hawk(a).usedDodges());}
            root.put("hawk_verify",v);try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
            System.out.println("PASS controlled native Spirit Hawk private vision, own attack, time, charge, dodge and transition seat="+seat);
        }

        static void read(int seat,String path)throws Exception{
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                Bundle root=store.read(),v=root.getBundle("hawk_verify");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    for(int i=0;i<2;i++){
                        Hero a=r.party.heroes()[i];
                        check(hawk(a)!=null&&hawk(a).id()==v.getInt("id"+i)&&hawk(a).usedDodges()==v.getInt("dodges"+i),"fresh JVM owner/dodges");
                        near(hawk(a).remainingTime(),v.getFloat("life"+i),"native duration");near(time(hawk(a)),v.getFloat("time"+i),"exact clock");
                        r.party.inputs().setConnected(i,true);
                    }
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    command(r,h,h.pos);int old=hawk(h).id(),other=hawk(p).id();
                    hawk(h).damage(10000,new Rat(),DamageTag.PHYSICAL);
                    check(hawk(h)==null&&hawk(p)!=null&&hawk(p).id()==other,"death clears only own binding");
                    CoopTransitionSmoke.clearThreats(r);armor(h).charge=100;spawn(r,h);
                    check(hawk(h).id()!=old&&hawk(p).id()==other,"native resummon");
                    int finalId=hawk(h).id();
                    for(int n=0;n<6000&&hawk(h)!=null;n++)CoopWandAreaSmoke.next(r);
                    check(hawk(h)==null&&Actor.findById(finalId)==null&&!r.party.armorTargeting(h),"actual native 100-turn lifetime expires binding");
                    System.out.println("PASS controlled native Spirit Hawk fresh JVM, death, resummon seat="+seat);
                }
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-hawk-"),"0.3.2fix1",1006);
            if("read".equals(args[1]))read(seat,args[2]);
            else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){write(r,seat,args[2]);}
        }
    }

    /** Actual native independent dew and personal waterskin, not a potion substitution. */
    public static final class WaterskinSmoke {
        public static com.shatteredpixel.shatteredpixeldungeon.items.Waterskin skin(Hero h){
            com.shatteredpixel.shatteredpixeldungeon.items.Waterskin skin=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.Waterskin.class);
            check(skin!=null,"original physical starter waterskin");return skin;
        }
        public static int fixture(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            CoopTransitionSmoke.clearThreats(r);
            r.party.refreshVision();
            int cell=freshCell(r,h);
            h.pos=cell;h.HP=h.HT-Math.round(h.HT*.2f);
            skin(h).volume=3;skin(peer).volume=7;
            check(r.party.ownerOf(skin(h))==h&&r.party.ownerOf(skin(peer))==peer&&skin(h)!=skin(peer),"both actual independent native starter waterskins");
            h.quickSlots().setSlot(5,skin(h));
            r.floor.drop(new Dewdrop(),cell);
            r.party.refreshVision();r.driver.journal().snapshot(seat);
            return cell;
        }
        private static int dew(CoopGeneratedRun r,Hero h){
            int seat=r.party.slotOf(h);r.party.refreshVision();
            for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(seat).visibleHeaps)
                if(heap.cell==h.pos&&heap.itemHandle>0)return heap.itemHandle;
            throw new AssertionError("actual ground dew capability");
        }
        private static CoopWorldJournal.InventoryItem view(CoopGeneratedRun r,Hero h){
            for(CoopWorldJournal.InventoryItem row:r.driver.journal().snapshot(r.party.slotOf(h)).inventory)
                if("Waterskin".equals(row.knownType))return row;
            throw new AssertionError("private actual waterskin");
        }
        private static void pickup(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int id=dew(r,h);
            act(r,peer,Kind.PICKUP_ITEM,id,0,false);
            check(skin(h).volume==3&&skin(peer).volume==7,"other seat cannot remotely collect ground dew");
            act(r,h,Kind.PICKUP_ITEM,id,0,true);
            check(skin(h).volume==4&&skin(peer).volume==7&&r.floor.heaps.get(h.pos)==null,"native single physical dew collected by owner, not duplicated");
            CoopWorldJournal.InventoryItem own=view(r,h),other=view(r,peer);
            check(own.displayName.contains("4/20")&&own.quickSlot==5&&own.drinkAllowed
                    &&other.displayName.contains("7/20")&&own.handle!=other.handle,"private native water capacity and quickslot");
        }
        private static void drink(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int handle=handle(r,h,skin(h));int peerHP=peer.HP;
            act(r,peer,Kind.DRINK_POTION,handle,0,false);
            check(skin(h).volume==4&&skin(peer).volume==7,"private drink handle denied cross-seat");
            CoopConsumableSmoke.waitDue(r,h);
            float start=Actor.absoluteTime()+h.cooldown(),peerTime=Actor.absoluteTime()+peer.cooldown();
            h.HP=h.HT-Math.round(h.HT*.2f);
            act(r,h,Kind.DRINK_POTION,handle(r,h,skin(h)),0,true);
            check(h.HP==h.HT&&skin(h).volume==0&&skin(peer).volume==7&&peer.HP==peerHP,"original precise heal and exact four droplets paid only by drinker");
            check(Math.abs(Actor.absoluteTime()+h.cooldown()-start-1f)<.001f&&Math.abs(Actor.absoluteTime()+peer.cooldown()-peerTime)<.001f,
                    "one native drink turn and independent peer time");
            CoopWorldJournal.InventoryItem own=view(r,h);
            check(own.displayName.contains("0/20")&&!own.drinkAllowed&&own.quickSlot==5,"empty skin persists, native quick slot cannot falsely drink");
            act(r,h,Kind.DRINK_POTION,own.handle,0,false);
        }
        private static void shieldAndFull(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            h.HP=h.HT;skin(h).volume=20;h.pos=freshCell(r,h);
            Dewdrop drop=new Dewdrop();r.floor.drop(drop,h.pos);
            int id=dew(r,h);
            act(r,h,Kind.PICKUP_ITEM,id,0,false);
            check(r.floor.heaps.get(h.pos).items.contains(drop)&&skin(h).volume==20,"full health and full skin cannot erase physical dew");
            h.HP=h.HT-1;
            act(r,h,Kind.PICKUP_ITEM,dew(r,h),0,true);
            check(h.HP==h.HT&&skin(h).volume==20&&r.floor.heaps.get(h.pos)==null,"full waterskin native on-ground direct heal");
            // Controlled diagnostic of original Warden talent; production specialization gate stays closed.
            h.subClass=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.WARDEN;
            Talent.initSubclassTalents(h);
            h.talents.get(2).put(Talent.SHIELDING_DEW,2);
            h.HP=h.HT;int before=h.shielding(),other=peer.shielding();
            r.floor.drop(new Dewdrop(),h.pos);
            act(r,h,Kind.PICKUP_ITEM,dew(r,h),0,true);
            check(h.shielding()==before+Math.round(h.HT*.05f)&&peer.shielding()==other&&skin(h).volume==20,
                    "original Warden excess dew creates only personal Barrier");
            // Only the actual owner owns the native blood vial.
            com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VialOfBlood vial=new com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VialOfBlood();
            check(vial.collect(h.belongings.backpack),"controlled physical owner vial");
            h.HP=h.HT-4;skin(h).volume=4;
            act(r,h,Kind.DRINK_POTION,handle(r,h,skin(h)),0,true);
            check(h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing.class)!=null
                    &&peer.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing.class)==null
                    &&skin(h).volume==0,"actual personal native Vial of Blood delayed burst healing");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-water-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    check(skin(r.party.heroes()[seat]).volume==4&&skin(r.party.heroes()[1-seat]).volume==7,"fresh JVM water volume exact");
                    drink(r,seat);shieldAndFull(r,seat);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                fixture(r,seat);pickup(r,seat);
                if("write".equals(mode))try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                else {drink(r,seat);shieldAndFull(r,seat);}
            }
            System.out.println("PASS actual native physical dew, own water volume, timing and private inventory seat="+seat+" mode="+mode);
        }
    }

    /** Actual native Ankh owner mechanics and resurrection. */
    public static final class AnkhSmoke {
        public static Ankh get(Hero hero,boolean blessed){
            for(Ankh a:hero.belongings.getAllItems(Ankh.class))if(a.isBlessed()==blessed)return a;
            return null;
        }
        public static int fixture(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            CoopTransitionSmoke.clearThreats(r);int c=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,peer,c+r.floor.width());
            h.talents.get(0).put(Talent.MILITARY_WATERSKIN,1);
            CoopHuntressSmoke.WaterskinSmoke.skin(h).volume=24;
            CoopHuntressSmoke.WaterskinSmoke.skin(peer).volume=20;
            check(new Ankh().collect(h.belongings.backpack)&&new Ankh().collect(peer.belongings.backpack),"physical native item fixture both seats");
            Level.set(c,Terrain.WELL);GameScene.add(Blob.seed(c,1,WaterOfHealth.class));
            r.party.refreshVision();return c;
        }
        private static void bless(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            Waterskin water=CoopHuntressSmoke.WaterskinSmoke.skin(h),other=CoopHuntressSmoke.WaterskinSmoke.skin(peer);
            Ankh item=get(h,false);int id=handle(r,h,item);check(id>0,"owner capability");
            CoopEquipmentSmoke.act(r,peer,Kind.BLESS_ANKH,id,0,false);
            water.volume=19;CoopEquipmentSmoke.act(r,h,Kind.BLESS_ANKH,id,0,false);
            check(!item.isBlessed()&&water.volume==19&&other.volume==20,"no cross-owner or underfunded blessing");
            water.volume=24;CoopConsumableSmoke.waitDue(r,h);
            float before=Actor.absoluteTime()+h.cooldown(),peerTime=Actor.absoluteTime()+peer.cooldown();
            CoopEquipmentSmoke.act(r,h,Kind.BLESS_ANKH,handle(r,h,item),0,true);
            check(item.isBlessed()&&water.volume==4&&other.volume==20&&get(peer,false)!=null,
                    "original own 20 decreases despite capacity35");
            check(Math.abs(Actor.absoluteTime()+h.cooldown()-before-1f)<.001f
                    &&Math.abs(Actor.absoluteTime()+peer.cooldown()-peerTime)<.001f,"one actual native action, peer clock untouched");
            CoopEquipmentSmoke.act(r,h,Kind.BLESS_ANKH,handle(r,h,item),0,false);
            check(water.volume==4,"already blessed cannot pay again");
        }
        private static void well(CoopGeneratedRun r,int seat,int c){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            Ankh unit=new Ankh();check(unit.collect(h.belongings.backpack),"second physical unblessed ankh");
            int id=handle(r,h,unit);
            CoopEquipmentSmoke.act(r,h,Kind.THROW_ITEM,id,c,true);
            check(unit.isBlessed()&&r.floor.map[c]==Terrain.EMPTY_WELL&&Blob.volumeAt(c,WaterOfHealth.class)==0
                    &&r.floor.heaps.get(c).peek()==unit&&r.party.ownerOf(unit)==null,"native well blesses physical item independently");
            CoopFirstShopSmoke.moveFixture(r,peer,c);
            int ground=-1;for(CoopWorldJournal.HeapView hview:r.driver.journal().snapshot(1-seat).visibleHeaps)
                if(hview.cell==c){ground=hview.itemHandle;check(hview.pickupSlotMask==3,"ordinary ankh freely transferable to either seat");}
            check(ground>0,"actual ground item handle");
            CoopEquipmentSmoke.act(r,peer,Kind.PICKUP_ITEM,ground,0,true);
            check(get(peer,true)==unit&&r.party.ownerOf(unit)==peer&&CoopHuntressSmoke.WaterskinSmoke.skin(h).volume==4,"native shared physical blessed ankh custody, no water charge from well");
        }
        private static void lethal(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            Ankh own=get(h,true),other=get(peer,true);
            check(own!=null&&other!=null&&get(peer,false)!=null,"independent blessed and unblessed post-checkpoint items");
            int hp=peer.HP,before=Statistics.ankhsUsed;
            h.HP=1;h.damage(h.HT*4,new RockfallTrap(),DamageTag.UNAVOIDABLE);
            check(r.party.life(seat)==CoopParty.Life.ACTIVE&&h.HP==h.HT/4&&get(h,true)==null
                    &&h.buff(Invulnerability.class)!=null&&Statistics.ankhsUsed==before+1,"actual Hero.damage/die native blessed ankh consumes only own and revives at quarter HP");
            check(peer.HP==hp&&get(peer,true)==other&&CoopHuntressSmoke.WaterskinSmoke.skin(peer).volume==20,"partner not consumed or healed");
            Buff.detach(h,Invulnerability.class);h.HP=1;
            h.damage(h.HT*4,new RockfallTrap(),DamageTag.UNAVOIDABLE);
            check(r.party.life(seat)==CoopParty.Life.DOWNED&&get(peer,true)==other,"without own blessed ankh ordinary team rescue applies");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-ankh-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    check(CoopHuntressSmoke.WaterskinSmoke.skin(r.party.heroes()[seat]).volume==4,"original own water saved");lethal(r,seat);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                int c=fixture(r,seat);bless(r,seat);well(r,seat,c);
                if("write".equals(mode))try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                else lethal(r,seat);
            }
            System.out.println("PASS native actual personal ankh blessing, health well custody and lethal resurrection seat="+seat+" "+mode);
        }
    }

    /** Lock/marker foundation only: no production unblessed resurrection admission. */
    public static final class LostPackSmoke {
        private static Item raw(Hero h,Class<?> kind){
            for(Item i:h.belongings)if(i.getClass()==kind)return i;
            return null;
        }
        public static int fixture(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            CoopTransitionSmoke.clearThreats(r);
            int c=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,h,c-1);
            CoopFirstShopSmoke.moveFixture(r,peer,c);
            com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing heal=
                    new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing();
            heal.identify();heal.quantity(3);
            check(heal.collect(h.belongings.backpack),"own physical healing stack");
            int staleHandle=handle(r,h,heal);
            Item weapon=h.belongings.weapon(),bow=h.belongings.getItem(SpiritBow.class),armor=h.belongings.armor();
            check(weapon!=null&&bow!=null&&armor!=null&&h.id()>0,"native starting inventory/owner");
            check(h.belongings.selectKeptForCoop(weapon,bow),"exact physical keep selection");
            Buff.affect(h,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory.class);
            check(h.belongings.lostInventory()&&h.belongings.weapon()==weapon&&h.belongings.armor()==null
                    &&h.belongings.getItem(SpiritBow.class)==bow&&r.party.ownerOf(heal)==h
                    &&!h.belongings.contains(heal)&&raw(h,heal.getClass())==heal
                    &&r.party.itemAccess().inventoryHandle(heal,h,seat)==-1,
                    "native keep flags preserve two physical items; stale handle disappears before refresh");
            check(!peer.belongings.lostInventory()&&peer.belongings.armor()!=null,"peer inventory unaffected");
            com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack marker=
                    com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack.forCoop(h);
            check(r.floor.heaps.get(c)==null,"empty fixture marker cell");
            r.floor.drop(marker,c);
            try{com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack.forCoop(h);throw new AssertionError("duplicate marker accepted");}
            catch(IllegalStateException expected){}
            r.party.refreshVision();
            CoopEquipmentSmoke.act(r,h,Kind.DRINK_POTION,staleHandle,0,false);
            return c;
        }
        private static void twin(CoopGeneratedRun r,int seat,int first){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            Item peerWeapon=peer.belongings.weapon(),peerBow=peer.belongings.getItem(SpiritBow.class);
            check(peer.belongings.selectKeptForCoop(peerWeapon,peerBow),"independent physical keep selection");
            Buff.affect(peer,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory.class);
            com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack a=
                    (com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack)r.floor.heaps.get(first).peek();
            int second=first+r.floor.width();
            check(r.floor.heaps.get(second)==null,"second physical marker has independent cell");
            com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack b=
                    com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack.forCoop(peer);
            r.floor.drop(b,second);r.party.refreshVision();
            check(a.canRecoverForCoop(h,first)&&!a.canRecoverForCoop(peer,first)
                    &&b.canRecoverForCoop(peer,second)&&!b.canRecoverForCoop(h,second),
                    "two simultaneously locked inventories have noninterchangeable physical markers");
            int firstHandle=ground(r,first);
            check(firstHandle>0,"first physical marker handle");
            CoopEquipmentSmoke.act(r,peer,Kind.PICKUP_ITEM,firstHandle,0,false);
            check(h.belongings.lostInventory()&&peer.belongings.lostInventory(),"neither owner's lock changed");
            CoopFirstShopSmoke.moveFixture(r,peer,second);
            CoopEquipmentSmoke.act(r,peer,Kind.PICKUP_ITEM,ground(r,second),0,true);
            check(!peer.belongings.lostInventory()&&h.belongings.lostInventory()
                    &&r.floor.heaps.get(first).peek()==a&&r.floor.heaps.get(second)==null,"own recovery cannot unlock peer");
            CoopFirstShopSmoke.moveFixture(r,peer,first);
            recover(r,seat);
        }
        private static int cell(CoopGeneratedRun r){
            for(Heap heap:r.floor.heaps.valueList())for(Item item:heap.items)
                if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack)return heap.pos;
            throw new AssertionError("expected physical persisted marker");
        }
        private static void recover(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int c=cell(r);
            Item heal=raw(h,com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing.class);
            Item originalArmor=h.belongings.armor;
            check(heal!=null&&heal.quantity()==3&&h.belongings.lostInventory()
                    &&originalArmor!=null&&h.belongings.armor()==null
                    &&r.party.ownerOf(heal)==h,"physical locked objects survive load");
            com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack pack=
                    (com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack)r.floor.heaps.get(c).peek();
            check(pack.canRecoverForCoop(h,c)&&!pack.canRecoverForCoop(peer,c),"stable physical Hero id and seat");
            int ground=-1;
            for(CoopWorldJournal.HeapView view:r.driver.journal().snapshot(seat).visibleHeaps)if(view.cell==c){
                check(view.pickupSlotMask==(1<<seat),"owner-only marker permission");ground=view.itemHandle;
            }
            check(ground>0,"visible marker handle");
            check(r.driver.journal().snapshot(seat).inventory.size()==2,"only two available physical items projected");
            int peerCount=r.driver.journal().snapshot(1-seat).inventory.size();
            check(peerCount>2,"peer own normal inventory available");
            CoopEquipmentSmoke.act(r,peer,Kind.PICKUP_ITEM,ground,0,false);
            check(r.floor.heaps.get(c).peek()==pack&&h.belongings.lostInventory(),"peer cannot unlock or remove physical marker");
            CoopFirstShopSmoke.moveFixture(r,peer,c+r.floor.width());
            CoopFirstShopSmoke.moveFixture(r,h,c);
            CoopConsumableSmoke.waitDue(r,h);
            float before=Actor.absoluteTime()+h.cooldown(),peerClock=Actor.absoluteTime()+peer.cooldown();
            CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,ground,0,true);
            check(r.floor.heaps.get(c)==null&&!h.belongings.lostInventory()&&h.belongings.armor()==originalArmor
                    &&h.belongings.contains(heal)&&heal.quantity()==3&&r.party.ownerOf(heal)==h
                    &&r.party.itemAccess().inventoryHandle(heal,h,seat)>0,"native original lock recovery, no cloned items");
            for(Item item:h.belongings)check(!item.keptThroughLostInventory(),"native keep flag reset");
            check(Math.abs(Actor.absoluteTime()+h.cooldown()-before-pack.pickupDelay(h))<.001f
                    &&Math.abs(Actor.absoluteTime()+peer.cooldown()-peerClock)<.001f
                    &&r.driver.journal().snapshot(1-seat).inventory.size()==peerCount,"native time and peer invariance");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String phase=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-lostpack-"),"0.3.2fix1",1006);
            if("read".equals(phase)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    recover(r,seat);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                int first=fixture(r,seat);
                if("write".equals(phase))try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                else if("twin".equals(phase))twin(r,seat,first);
                else recover(r,seat);
            }
            System.out.println("PASS native cooperative LostInventory/physical LostBackpack owner seat="+seat+" "+phase);
        }
    }

    /** Actual native retained item actions after the owner-local Hero.resurrect
     * body. The lethal/decision scheduler remains gated. */
    public static final class KeptItemsSmoke {
        private static <T extends Item> T raw(Hero h,Class<T> kind){
            for(Item item:h.belongings)if(kind.isInstance(item))return kind.cast(item);
            return null;
        }
        private static void collect(Hero h,Item i){check(i.collect(h.belongings.backpack),"physical fixture "+i.getClass().getSimpleName());}
        public static int fixture(CoopGeneratedRun r,int seat,String mode){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            CoopTransitionSmoke.clearThreats(r);int c=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,peer,c+r.floor.width());
            Item first=null,second=null,locked=h.belongings.armor;
            if("consumable".equals(mode)){
                if(raw(h,com.shatteredpixel.shatteredpixeldungeon.items.food.Food.class)==null)
                    collect(h,new com.shatteredpixel.shatteredpixeldungeon.items.food.Food());
                first=raw(h,com.shatteredpixel.shatteredpixeldungeon.items.food.Food.class);
                first.quantity(3);
                com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing heal=
                    new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing();
                heal.identify(false);heal.quantity(3);collect(h,heal);
                second=raw(h,heal.getClass());
            }else if("scroll".equals(mode)){
                com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade source=
                    new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade();
                source.identify(false);source.quantity(2);collect(h,source);
                first=raw(h,source.getClass());second=h.belongings.weapon();
            }else if("gear".equals(mode)){
                first=h.belongings.weapon();
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword sword=
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword();
                sword.identify(false);collect(h,sword);second=sword;
            }else if("armor".equals(mode)){
                first=h.belongings.armor();
                com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor armor=
                    new com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor();
                armor.identify(false);collect(h,armor);second=armor;locked=h.belongings.weapon();
            }else if("ring".equals(mode)){
                first=h.belongings.weapon();
                com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste ring=
                    new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste();
                ring.identify(false);collect(h,ring);second=ring;
            }else if("wand".equals(mode)){
                first=CoopWandAreaSmoke.collect(h,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile(),0);
                locked=CoopWandAreaSmoke.collect(h,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost(),0);
                second=h.belongings.weapon();CoopWandAreaSmoke.rat(r,c+1,100,100);
            }else if("staff".equals(mode)){
                first=h.belongings.weapon();
                check(first instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff,"native starter staff");
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff staff=
                    (com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff)first;
                staff.identify(false);staff.wand().identify(false);staff.wand().curCharges=staff.wand().maxCharges;
                second=h.belongings.armor();
                CoopWandAreaSmoke.rat(r,c+1,100,100);
                locked=CoopWandAreaSmoke.collect(h,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost(),0);
            }else if("bow".equals(mode)){
                first=raw(h,SpiritBow.class);second=h.belongings.weapon();
                CoopWandAreaSmoke.rat(r,c+1,100,100);
            }else throw new IllegalArgumentException(mode);
            check(first!=null&&second!=null&&locked!=null,"two distinct actual keep items and one locked item");
            Ankh forbidden=new Ankh();collect(h,forbidden);
            check(h.belongings.selectKeptForCoop(null,null)
                    &&!first.keptThroughLostInventory(h)&&!second.keptThroughLostInventory(h)
                    &&h.belongings.selectKeptForCoop(first,null)&&first.keptThroughLostInventory(h)
                    &&!second.keptThroughLostInventory(h)
                    &&!h.belongings.selectKeptForCoop(first,first)
                    &&!h.belongings.selectKeptForCoop(first,peer.belongings.weapon())
                    &&!h.belongings.selectKeptForCoop(first,forbidden)
                    &&h.belongings.selectKeptForCoop(first,second),"native 0-2 unique physical items, rejects foreign/duplicate/ankh");
            int stale=handle(r,h,locked);
            h.resurrect();
            check(h.belongings.lostInventory()&&h.belongings.contains(first)&&h.belongings.contains(second)
                    &&!h.belongings.contains(locked)&&r.party.ownerOf(locked)==h
                    &&r.party.itemAccess().inventoryHandle(locked,h,seat)==-1,"actual owner-local native resurrection body locks all other physical items");
            check(peer.belongings.weapon()!=null&&!peer.belongings.lostInventory(),"peer untouched");
            if("consumable".equals(mode)){
                Item split=second.split(1);
                check(split!=null&&split.keptThroughLostInventory(h)&&!split.keptThroughLostInventory(peer),"split physical unit retains original authority owner");
                Buff.affect(peer,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory.class);
                check(!peer.belongings.backpack.canHold(split)&&!split.collect(peer.belongings.backpack),"foreign retained unit cannot bypass another seat lock");
                Buff.detach(peer,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory.class);
                check(split.collect(h.belongings.backpack)&&second.quantity()==3,"original owner combines only same retained scope");
                h.HP=Math.max(1,h.HT/2);
            }
            if("wand".equals(mode)||"staff".equals(mode)){
                check(!charges(h,(com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand)locked),"unkept original wand no longer recharges");
                CoopEquipmentSmoke.act(r,h,Kind.ZAP_WAND,stale,c+1,false);
            }
            check(r.floor.heaps.get(c)==null,"safe marker fixture");
            r.floor.drop(com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack.forCoop(h),c);
            r.party.refreshVision();return c;
        }
        private static void use(CoopGeneratedRun r,int seat,String mode){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            check(h.belongings.lostInventory()&&r.driver.journal().snapshot(seat).inventory.size()==2,"private projection contains exactly kept items");
            int peerHP=peer.HP,peerInventory=r.driver.journal().snapshot(1-seat).inventory.size();
            if("consumable".equals(mode)){
                Item food=raw(h,com.shatteredpixel.shatteredpixeldungeon.items.food.Food.class);
                Item heal=raw(h,com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing.class);
                int fid=handle(r,h,food),hid=handle(r,h,heal);
                act(r,peer,Kind.DRINK_POTION,hid,0,false);
                act(r,h,Kind.EAT_RATION,fid,0,true);
                act(r,h,Kind.DRINK_POTION,handle(r,h,heal),0,true);
                check(food.quantity()==2&&heal.quantity()==2&&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing.class)!=null,
                        "actual original ration and healing potion consume exactly one selected unit");
            }else if("scroll".equals(mode)){
                Item scroll=raw(h,com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade.class);
                Item gear=h.belongings.weapon();int lv=gear.level();
                act(r,h,Kind.READ_TARGET_SCROLL,handle(r,h,scroll),handle(r,h,gear),true);
                check(scroll.quantity()==1&&gear.level()==lv+1&&h.belongings.armor()==null,
                        "actual native scroll upgrades only retained physical weapon");
            }else if("gear".equals(mode)){
                Item old=h.belongings.weapon(),sword=raw(h,com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword.class);
                act(r,h,Kind.EQUIP_ITEM,handle(r,h,sword),CoopEquipment.PRIMARY,true);
                check(h.belongings.weapon()==sword&&h.belongings.contains(old),"native replacement retains both originally selected physical objects");
                act(r,h,Kind.UNEQUIP_ITEM,handle(r,h,sword),0,true);
                act(r,h,Kind.EQUIP_ITEM,handle(r,h,old),CoopEquipment.PRIMARY,true);
                check(h.belongings.weapon()==old&&h.belongings.contains(sword)&&h.belongings.armor()==null,"native re-equip retains original lock");
            }else if("armor".equals(mode)){
                Item old=h.belongings.armor(),armor=raw(h,com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor.class);
                act(r,h,Kind.EQUIP_ITEM,handle(r,h,armor),CoopEquipment.ARMOR,true);
                check(h.belongings.armor()==armor&&h.belongings.contains(old),"native retained armor equip");
                act(r,h,Kind.UNEQUIP_ITEM,handle(r,h,armor),0,true);
                act(r,h,Kind.EQUIP_ITEM,handle(r,h,old),CoopEquipment.ARMOR,true);
                check(h.belongings.armor()==old&&h.belongings.contains(armor)&&h.belongings.weapon()==null,"native armor restoration preserves locked weapon");
            }else if("ring".equals(mode)){
                Item ring=raw(h,com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste.class);
                act(r,h,Kind.EQUIP_ITEM,handle(r,h,ring),CoopEquipment.RING,true);
                check(h.belongings.ring()==ring&&h.buff(com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste.Haste.class)!=null,
                        "native physical retained ring activates only owner");
                act(r,h,Kind.UNEQUIP_ITEM,handle(r,h,ring),0,true);
                check(h.belongings.ring()==null&&h.belongings.contains(ring)&&peer.belongings.ring()==null,"native ring deactivation preserves ownership");
            }else{
                Rat rat=null;for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                    if(m instanceof Rat)rat=(Rat)m;
                check(rat!=null,"actual retained native ranged target");
                if("bow".equals(mode)){
                    SpiritBow bow=raw(h,SpiritBow.class);shoot(r,h,bow,rat.pos,true);
                }else{
                    Item source="staff".equals(mode)?h.belongings.weapon():raw(h,com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile.class);
                    com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand wand=CoopWands.wand(source);
                    com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand frost=raw(h,com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost.class);
                    check(charges(h,wand)&&!charges(h,frost)&&!h.belongings.contains(frost),"actual native recharge custody survives restore");
                    int before=wand.curCharges,hp=rat.HP;
                    act(r,h,Kind.ZAP_WAND,handle(r,h,source),rat.pos,true);
                    check(wand.curCharges==before-1&&rat.HP<hp,"native retained wand or embedded staff hits and spends one charge");
                }
            }
            check(h.belongings.lostInventory()&&peer.HP==peerHP&&!peer.belongings.lostInventory()
                    &&r.driver.journal().snapshot(1-seat).inventory.size()==peerInventory,"retained action does not change peer inventory or unlock owner");
            if("wand".equals(mode)||"staff".equals(mode)){
                com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand frost=raw(h,com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost.class);
                int marker=-1;
                for(Heap heap:r.floor.heaps.valueList())if(heap.peek() instanceof com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack)marker=heap.pos;
                check(marker>=0,"owner marker remains after use");
                CoopFirstShopSmoke.moveFixture(r,h,marker);
                act(r,h,Kind.PICKUP_ITEM,ground(r,marker),0,true);
                check(!h.belongings.lostInventory()&&h.belongings.contains(frost)&&charges(h,frost),"actual persisted inactive wand reactivated after physical marker");
                int before=frost.curCharges;
                act(r,h,Kind.ZAP_WAND,handle(r,h,frost),marker+1,true);
                check(frost.curCharges==before-1,"formerly locked native wand now actually casts");
            }
        }
        public static HeroClass classFor(int slot,int seat,String mode){
            return slot==seat&&"staff".equals(mode)?HeroClass.MAGE:HeroClass.HUNTRESS;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1],phase=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-kept-items-"),"0.3.2fix1",1006);
            if("read".equals(phase)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    use(r,seat,mode);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,classFor(0,seat,mode),classFor(1,seat,mode))){
                fixture(r,seat,mode);
                if("write".equals(phase))try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
                else use(r,seat,mode);
            }
            System.out.println("PASS actual retained native "+mode+" owner seat="+seat+" "+phase);
        }
    }
}
