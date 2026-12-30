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

    /** Real terminal HP, private non-time-consuming decision, rescue priority and native body. */
    public static final class UnblessedSmoke {
        private static void die(Hero h){h.HP=1;h.damage(h.HT*4,new RockfallTrap(),DamageTag.UNAVOIDABLE);}
        public static int fixture(CoopGeneratedRun r,int seat,boolean enabled,boolean twin){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            CoopTransitionSmoke.clearThreats(r);int c=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,h,c);
            CoopFirstShopSmoke.moveFixture(r,peer,c+1);
            check(new Ankh().collect(h.belongings.backpack),"actual own physical unblessed Ankh");
            check(new Ankh().collect(peer.belongings.backpack),"actual peer physical unblessed Ankh");
            com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing heal=
                    new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing();
            heal.identify();check(heal.collect(peer.belongings.backpack),"peer native rescue potion");
            if(enabled)r.party.enableDiagnosticUnblessed();
            die(h);if(twin)die(peer);
            r.party.refreshVision();
            check(r.party.life(seat)==CoopParty.Life.DOWNED&&r.party.ankhOfferToken(seat)>0==enabled,
                    "actual native lethal damage opens only diagnostic owner's offer");
            return c;
        }
        private static void choice(CoopGeneratedRun r,int seat,Kind kind,int a,int b,boolean queued,boolean accepted){
            Hero h=r.party.heroes()[seat];float before=Actor.absoluteTime();long seq=r.party.inputs().lastSequence(seat)+1;
            boolean submitted=r.party.inputs().submit(seat,seq,r.party.inputs().epoch(),kind,a,b);
            check(submitted==queued,"exact private action admission "+kind+" "+a+" "+b);
            if(!queued)return;
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"stable owner-only decision boundary");
            CoopWorldJournal.Event e=r.driver.journal().snapshot(seat).event;
            check(e.inputSequence==seq&&e.kind==kind&&e.actorId==h.id()
                    &&(e.type!=CoopWorldJournal.EventType.REJECTED_BOUNDARY)==accepted
                    &&Actor.absoluteTime()==before,"private receipt and no native time spend");
        }
        private static void confirm(CoopGeneratedRun r,int seat,boolean zero){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int a=handle(r,h,h.belongings.weapon()),b=handle(r,h,h.belongings.armor());
            int other=handle(r,peer,peer.belongings.weapon()),ankh=handle(r,h,AnkhSmoke.get(h,false));
            check(a>0&&b>0&&other>0&&ankh>0,"actual private physical capabilities");
            if(r.party.life(1-seat)==CoopParty.Life.ACTIVE)choice(r,1-seat,Kind.ANKH_CONFIRM,a,b,false,false);
            choice(r,seat,Kind.ANKH_CONFIRM,a,a,false,false);
            choice(r,seat,Kind.ANKH_CONFIRM,other,b,true,false);
            choice(r,seat,Kind.ANKH_CONFIRM,ankh,b,true,false);
            choice(r,seat,Kind.ANKH_CONFIRM,zero?0:a,zero?0:b,true,true);
        }
        private static void waitThrough(CoopGeneratedRun r,int seat){
            Hero peer=r.party.heroes()[1-seat];
            for(int n=0;n<1000&&r.party.deadline(seat)>=0;n++){
                if(r.driver.due()==peer){
                    long seq=r.party.inputs().lastSequence(1-seat)+1;
                    check(r.party.inputs().submit(1-seat,seq,r.party.inputs().epoch(),Kind.WAIT,-1,0),"survivor wait");
                }
                CoopFloorDriver.Result result=r.driver.advanceOne();
                check(result==CoopFloorDriver.Result.ADVANCED||result==CoopFloorDriver.Result.NEED_INPUT,
                      "native timer can advance: "+result+" due="+r.driver.due()+" life="+r.party.life(seat)+":"+r.party.life(1-seat));
            }
            check(r.party.deadline(seat)<0,"actual native bleedout fired");
        }
        private static void revived(CoopGeneratedRun r,int seat,int death,int otherCell,int used,boolean zero){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            check(r.party.life(seat)==CoopParty.Life.ACTIVE&&h.isAlive()&&h.HP==h.HT&&h.pos!=death&&peer.pos==otherCell
                    &&h.belongings.lostInventory()&&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility.class)!=null
                    &&AnkhSmoke.get(h,false)==null&&AnkhSmoke.get(peer,false)!=null&&Statistics.ankhsUsed==used+1,
                    "actual original full resurrection consumes only own unblessed Ankh, native HP/invisibility and owner-only relocation");
            check(r.driver.journal().snapshot(seat).inventory.size()==(zero?0:2),"exact selected items remain available");
            Heap heap=r.floor.heaps.get(death);
            check(heap!=null&&heap.peek() instanceof com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack,"actual original owner marker on death cell");
            com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack pack=
                    (com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack)heap.peek();
            check(pack.canRecoverForCoop(h,death)&&!pack.canRecoverForCoop(peer,death),"actual physical pack cannot be recovered by peer");
        }
        private static void scenario(CoopGeneratedRun r,int seat,String mode,int death){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int used=Statistics.ankhsUsed,other=peer.pos;
            if("gate".equals(mode)){
                check(r.party.ankhOfferToken(seat)==0,"normal production gate remains disabled");
                choice(r,seat,Kind.ANKH_CONFIRM,0,0,false,false);return;
            }
            if("late-decline".equals(mode)){
                waitThrough(r,seat);
                check(r.party.ankhExpired(seat),"expired modal awaits owner choice");
                choice(r,seat,Kind.ANKH_DECLINE,-1,0,true,true);
                check(r.party.life(seat)==CoopParty.Life.LOST&&AnkhSmoke.get(h,false)!=null&&Statistics.ankhsUsed==used,
                      "late decline loses only owner and never consumes physical item");
                return;
            }
            if("decline".equals(mode)){
                choice(r,seat,Kind.ANKH_DECLINE,-1,0,true,true);
                check(r.party.life(seat)==CoopParty.Life.DOWNED&&r.party.deadline(seat)>0,"decline preserves native rescue timer");
                waitThrough(r,seat);
                check(r.party.life(seat)==CoopParty.Life.LOST&&AnkhSmoke.get(h,false)!=null&&Statistics.ankhsUsed==used,"explicit decline never consumes");
                return;
            }
            if("read-confirmed".equals(mode)){
                check(r.party.ankhConfirmed(seat)&&!r.party.ankhExpired(seat)&&AnkhSmoke.get(h,false)!=null,
                      "fresh JVM keeps reserved selection and original Ankh, no early consumption");
                waitThrough(r,seat);revived(r,seat,death,other,used,false);return;
            }
            if("late".equals(mode)||"read".equals(mode)){
                if(!r.party.ankhExpired(seat))waitThrough(r,seat);
                check(r.party.ankhExpired(seat)&&r.party.life(seat)==CoopParty.Life.DOWNED&&!r.party.failed(),"only owner remains pending after native timer");
                confirm(r,seat,false);
                revived(r,seat,death,other,used,false);return;
            }
            if("twin".equals(mode)){
                float now=Actor.absoluteTime();
                check(r.party.awaitingAnkhDecision()&&!r.party.failed()&&r.driver.due()==null
                        &&r.driver.advanceOne()==CoopFloorDriver.Result.NEED_INPUT&&Actor.absoluteTime()==now,
                        "both downed with lawful offer stop native world for a private decision, not terminal failure");
                confirm(r,seat,true);
                revived(r,seat,death,other,used,true);
                check(r.party.life(1-seat)==CoopParty.Life.DOWNED&&Actor.absoluteTime()==now,"other downed state and native time unchanged");return;
            }
            confirm(r,seat,false);
            check(r.party.ankhConfirmed(seat)&&AnkhSmoke.get(h,false)!=null&&!h.belongings.lostInventory()
                    &&!h.belongings.weapon().keptThroughLostInventory(h),"confirmation only reserves, not consume or mutate keep flags");
            if("rescue".equals(mode)){
                // Advance actual survivor turns until the rescue completion coincides with bleedout.
                for(int n=0;n<16&&r.party.deadline(seat)-(Actor.absoluteTime()+Math.max(0,peer.cooldown()))>1.0001f;n++){
                    CoopConsumableSmoke.waitDue(r,peer);
                    CoopEquipmentSmoke.act(r,peer,Kind.WAIT,-1,0,true);
                }
                CoopConsumableSmoke.waitDue(r,peer);
                check(Math.abs(r.party.deadline(seat)-1f-Actor.absoluteTime()-Math.max(0,peer.cooldown()))<.001f,
                       "rescue completion exactly at native bleedout deadline");
                long seq=r.party.inputs().lastSequence(1-seat)+1;
                check(r.party.inputs().submit(1-seat,seq,r.party.inputs().epoch(),Kind.RESCUE,h.id(),0)
                        &&r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"native teammate rescue channel");
                for(int n=0;n<1000&&r.party.life(seat)==CoopParty.Life.DOWNED;n++)
                    check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"native rescue completes");
                check(r.party.life(seat)==CoopParty.Life.ACTIVE&&r.party.ankhOfferToken(seat)==0&&h.pos==death
                        &&h.HP==(int)Math.ceil(h.HT*.35)&&AnkhSmoke.get(h,false)!=null&&!h.belongings.lostInventory()
                        &&Statistics.ankhsUsed==used,"team resurrection at original cell/HP wins without spending Ankh");
                return;
            }
            waitThrough(r,seat);
            revived(r,seat,death,other,used,false);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-unblessed-"),"0.3.2fix1",1006);
            if("read".equals(mode)||"read-confirmed".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    scenario(r,seat,mode,r.party.heroes()[seat].pos);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                int death=fixture(r,seat,!"gate".equals(mode),"twin".equals(mode));
                if("write".equals(mode)||"write-confirmed".equals(mode)){
                    if("write-confirmed".equals(mode)){
                        confirm(r,seat,false);check(r.party.ankhConfirmed(seat)&&!r.party.ankhExpired(seat),"exact private reservation saved before expiry");
                    }else{waitThrough(r,seat);check(r.party.ankhExpired(seat),"actual expired pending decision");}
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                }else scenario(r,seat,mode,death);
            }
            System.out.println("PASS original unblessed decision "+mode+" owner seat="+seat);
        }
    }

    /** Both first-sewer boss variants: actual arena seal, suspended personal lock,
     * physical death/Ankh/pack and native same-floor resurrection. */
    public static final class UnblessedArenaSmoke {
        private static float allowance(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor lock){
            check(lock!=null,"actual owner arena lock");Bundle b=new Bundle();lock.storeInBundle(b);return b.getFloat("left");
        }
        private static com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor lock(Hero h){
            return h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor.class);
        }
        private static int safe(CoopGeneratedRun r,int center,Hero excluded){
            for(int c=0;c<r.floor.length();c++)if(r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.pit[c]
                    &&r.floor.distance(c,center)>3&&r.floor.traps.get(c)==null&&r.floor.heaps.get(c)==null
                    &&r.floor.plants.get(c)==null&&r.floor.getTransition(c)==null&&Actor.findChar(c)==null
                    &&(r.floor.map[c]==Terrain.EMPTY||r.floor.map[c]==Terrain.EMPTY_DECO||r.floor.map[c]==Terrain.GRASS)
                    &&r.floor.distance(c,excluded.pos)>1)return c;
            throw new AssertionError("generated first arena has no safe fixture");
        }
        public static int fixture(CoopGeneratedRun r,int seat,boolean twin,boolean goo){
            return fixture(r,seat,twin,goo,false);
        }
        private static int[] warnings(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob boss){
            return boss instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo
                    ?((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo)boss).coopWarningCells()
                    :((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WarriorBoss)boss).coopWarningCells();
        }
        private static int fixture(CoopGeneratedRun r,int seat,boolean twin,boolean goo,boolean armed){
            CoopSewerBossSmoke.travel(r);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob boss=CoopSewerBossSmoke.boss(r);
            check((boss instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo)==goo,"exact generated sewer boss variant");
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            CoopFirstShopSmoke.moveFixture(r,peer,CoopTransitionSmoke.adjacent(r.floor,boss.pos));
            CoopFirstShopSmoke.damageBoss(r,boss,peer,1);
            check(r.floor.locked&&lock(h)!=null&&lock(peer)!=null&&boss.isAlive()&&!Statistics.subLimation[0],
                    "actual native first seal and both personal lock buffs");
            if(armed){
                // Same native low-health Warrior leap fixture as the existing
                // D5 boss regression; all actual warning and scheduling retained.
                h.HP=h.HT=peer.HP=peer.HT=500;
                if(!goo)boss.HP=15;
                for(int i=0;warnings(boss).length==0;i++){
                    check(i<1600,"real boss warning before both owner deaths");
                    h.HP=h.HT;peer.HP=peer.HT;CoopSewerBossSmoke.tick(r);
                }
                check(warnings(boss).length>0,"actual pending boss warning");
            }
            // Unequal original allowance: resurrection must never refill either.
            lock(h).removeTime(7);lock(peer).removeTime(12);
            int c=safe(r,boss.pos,peer);CoopFirstShopSmoke.moveFixture(r,h,c);
            CoopFirstShopSmoke.moveFixture(r,peer,safe(r,boss.pos,h));
            check(new Ankh().collect(h.belongings.backpack)&&new Ankh().collect(peer.belongings.backpack),
                    "actual two physical Ankhs before native lethal damage");
            r.party.enableDiagnosticUnblessed();UnblessedSmoke.die(h);
            if(twin)UnblessedSmoke.die(peer);
            r.party.refreshVision();
            check(r.party.life(seat)==CoopParty.Life.DOWNED&&r.party.ankhOfferToken(seat)>0
                    &&r.floor.locked,"native arena downed owner has private diagnostic offer");
            return c;
        }
        private static void revive(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob boss=CoopSewerBossSmoke.boss(r);
            int bossId=boss.id(),bossHP=boss.HP,bossPos=boss.pos,death=h.pos,other=peer.pos,hp=peer.HP,used=Statistics.ankhsUsed;
            float bossDebt=boss.cooldown(),now=Actor.absoluteTime(),own=allowance(lock(h)),ally=allowance(lock(peer));
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor ownLock=lock(h),peerLock=lock(peer);
            Level floor=r.floor;int[] map=floor.map.clone(),warning=warnings(boss).clone();
            UnblessedSmoke.confirm(r,seat,false);
            UnblessedSmoke.revived(r,seat,death,other,used,false);
            check(r.floor==floor&&Dungeon.level==floor&&r.floor.locked&&java.util.Arrays.equals(map,floor.map)
                    &&Actor.findById(bossId)==boss&&boss.HP==bossHP&&boss.pos==bossPos&&boss.cooldown()==bossDebt
                    &&Actor.absoluteTime()==now&&peer.HP==hp&&peer.pos==other
                    &&lock(h)==ownLock&&lock(peer)==peerLock&&allowance(lock(h))==Math.min(own,ally)&&allowance(lock(peer))==ally
                    &&r.floor.distance(h.pos,boss.pos)>2&&java.util.Arrays.equals(warning,warnings(boss)),
                    "actual resurrection preserves sealed map, exact boss actor state/clock and warning, peer body and both lock budgets");
            for(int cell:warning)check(h.pos!=cell,"actual committed warning remains and is excluded from native revival landing");
            r.checkpoint();
        }
        private static void victory(CoopGeneratedRun r,int seat,boolean goo){
            int death=fixture(r,seat,false,goo);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            peer.HT=peer.HP=500;
            Level floor=r.floor;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob boss=CoopSewerBossSmoke.boss(r);
            int used=Statistics.ankhsUsed,other=peer.pos;
            UnblessedSmoke.confirm(r,seat,false);
            check(r.party.life(seat)==CoopParty.Life.DOWNED&&r.party.ankhConfirmed(seat),"native rescue priority retained during live boss");
            UnblessedSmoke.waitThrough(r,seat);UnblessedSmoke.revived(r,seat,death,other,used,false);
            check(r.floor==floor&&boss.isAlive()&&r.floor.locked&&lock(h)!=null&&lock(peer)!=null
                    &&allowance(lock(h))<=allowance(lock(peer)),"actual deadline revival retains arena and no downed allowance gain");
            Item pack=UnblessedCustodySmoke.marker(r.floor,seat);
            CoopFirstShopSmoke.damageBoss(r,boss,peer,10000);
            check(!boss.isAlive()&&!floor.locked&&lock(h)==null&&lock(peer)==null&&Statistics.subLimation[0]
                    &&UnblessedCustodySmoke.cell(floor,pack)==death,"actual native boss death unlocks both and retains physical marker");
            check(CoopFirstShopSmoke.findDrop(r,com.shatteredpixel.shatteredpixeldungeon.items.quest.SoulEmberSeal.class)>=0
                    &&CoopFirstShopSmoke.findDrop(r,com.shatteredpixel.shatteredpixeldungeon.items.keys.WornKey.class)>=0,
                    "original boss reward and native key still emitted");
            CoopTransitionSmoke.clearThreats(r);
            UnblessedCustodySmoke.take(r,seat,death);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean goo="goo".equals(args[1]);String mode=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-unblessed-arena-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    for(int slot=0;slot<2;slot++)r.party.inputs().setConnected(slot,true);
                    check(Dungeon.depth==5&&r.floor.locked&&r.party.ankhOfferToken(seat)>0,
                            "fresh JVM actual sealed arena and private downed offer");
                    revive(r,seat);
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(goo?100L:123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                if("victory".equals(mode)){victory(r,seat,goo);System.out.println("PASS native arena expiry, boss death and exact marker recovery "+args[1]+" seat="+seat);return;}
                fixture(r,seat,true,goo,"warning".equals(mode));
                if("warning".equals(mode))check(warnings(CoopSewerBossSmoke.boss(r)).length>0,"owner's offer opens while native warning remains committed");
                if("write".equals(mode)){
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
                }else revive(r,seat);
            }
            System.out.println("PASS original sealed first arena unblessed "+args[1]+" seat="+seat+" "+mode);
        }
    }

    /** Real native D10 map phases, same-floor resurrection and physical marker custody. */
    public static final class UnblessedPrisonSmoke {
        static boolean tengu(CoopGeneratedRun r){return r.floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;}
        static String stage(CoopGeneratedRun r){return tengu(r)?CoopTenguSmoke.prison(r).state().name():CoopRogueBossSmoke.arena(r).state.name();}
        public static long seed(boolean rogue){return rogue?CoopRogueBossSmoke.seed():CoopTenguSmoke.seed();}
        static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob boss(CoopGeneratedRun r){
            return tengu(r)?CoopTenguSmoke.boss(r):CoopRogueBossSmoke.boss(r);
        }
        static void assemble(CoopGeneratedRun r,boolean rogue){
            if(rogue)CoopRogueBossSmoke.enter(r,false);else CoopTenguSmoke.arrive(r);
            check(Dungeon.depth==10&&r.floor.locked&&boss(r).isAlive(),"actual original sealed D10");
        }
        static int safe(CoopGeneratedRun r,Hero h,int enemy){
            java.util.ArrayDeque<Integer> queue=new java.util.ArrayDeque<>();
            boolean[] seen=new boolean[r.floor.length()];queue.add(h.pos);seen[h.pos]=true;
            while(!queue.isEmpty()){
                int c=queue.removeFirst();
                if(r.floor.distance(c,enemy)>=2&&r.floor.passable[c]&&!r.floor.solid[c]&&!r.floor.pit[c]
                        &&r.floor.traps.get(c)==null&&r.floor.plants.get(c)==null&&r.floor.heaps.get(c)==null
                        &&r.floor.getTransition(c)==null&&(Actor.findChar(c)==null||Actor.findChar(c)==h)
                        &&(r.floor.map[c]==Terrain.EMPTY||r.floor.map[c]==Terrain.EMPTY_DECO||r.floor.map[c]==Terrain.GRASS))return c;
                for(int step:new int[]{-1,1,-r.floor.width(),r.floor.width()}){
                    int n=c+step;if(n>=0&&n<r.floor.length()&&r.floor.insideMap(n)&&r.floor.adjacent(c,n)
                            &&!seen[n]&&r.floor.passable[n]&&!r.floor.pit[n]&&(!r.floor.solid[n]||r.floor.map[n]==Terrain.DOOR)){
                        seen[n]=true;queue.add(n);
                    }
                }
            }
            throw new AssertionError("reachable native prison fixture");
        }
        static void prepareAnkhs(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            CoopFirstShopSmoke.moveFixture(r,h,safe(r,h,boss(r).pos));
            CoopFirstShopSmoke.moveFixture(r,peer,safe(r,peer,boss(r).pos));
            check(new Ankh().collect(h.belongings.backpack)&&new Ankh().collect(peer.belongings.backpack),"actual original physical owner Ankhs");
            r.party.enableDiagnosticUnblessed();
        }
        public static int fixture(CoopGeneratedRun r,int seat,boolean rogue,boolean twin){
            assemble(r,rogue);prepareAnkhs(r,seat);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];int death=h.pos;
            UnblessedSmoke.die(h);if(twin)UnblessedSmoke.die(peer);r.party.refreshVision();
            check(r.party.ankhOfferToken(seat)>0&&r.party.life(seat)==CoopParty.Life.DOWNED,"actual sealed prison private recovery");
            return death;
        }
        static com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor lock(Hero h){return UnblessedArenaSmoke.lock(h);}
        static void direct(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob boss=boss(r);
            int death=h.pos,other=peer.pos,bossHP=boss.HP,bossPos=boss.pos,used=Statistics.ankhsUsed,peerHP=peer.HP,id=boss.id();
            float now=Actor.absoluteTime(),bossDebt=boss.cooldown(),own=UnblessedArenaSmoke.allowance(lock(h)),ally=UnblessedArenaSmoke.allowance(lock(peer));
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor first=lock(h),second=lock(peer);
            String stage=stage(r);int[] map=r.floor.map.clone();Level floor=r.floor;
            UnblessedSmoke.confirm(r,seat,false);UnblessedSmoke.revived(r,seat,death,other,used,false);
            check(r.floor==floor&&Dungeon.level==floor&&stage(r).equals(stage)&&r.floor.locked&&java.util.Arrays.equals(map,floor.map)
                    &&Actor.findById(id)==boss&&boss.HP==bossHP&&boss.pos==bossPos&&boss.cooldown()==bossDebt
                    &&Actor.absoluteTime()==now&&peer.pos==other&&peer.HP==peerHP&&lock(h)==first&&lock(peer)==second
                    &&UnblessedArenaSmoke.allowance(lock(h))==Math.min(own,ally)&&UnblessedArenaSmoke.allowance(lock(peer))==ally,
                    "actual same-phase body revival preserves exact native map, boss actor/phase/clock, ally and seal budgets");
            if(!tengu(r))check(h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RogueBoss.BLiness.class)!=null
                    &&peer.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RogueBoss.BLiness.class)!=null,
                    "original sealed Rogue arena sight limitation retained");
            r.checkpoint();
        }
        static void checkMarker(CoopGeneratedRun r,Hero owner,Item pack){
            check(pack!=null,"one original owner marker");
            int at=UnblessedCustodySmoke.cell(r.floor,pack);
            check(at>=0&&r.floor.passable[at]&&!r.floor.solid[at]&&!r.floor.pit[at]
                    &&r.floor.getTransition(at)==null&&r.floor.traps.get(at)==null
                    &&((com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack)pack).canRecoverForCoop(owner,at),
                    "same physical owner marker safe after native map phase");
            java.util.ArrayDeque<Integer> queue=new java.util.ArrayDeque<>();boolean[] seen=new boolean[r.floor.length()];
            queue.add(owner.pos);seen[owner.pos]=true;
            while(!queue.isEmpty()){
                int c=queue.removeFirst();
                for(int step:new int[]{-1,1,-r.floor.width(),r.floor.width()}){
                    int n=c+step;if(n>=0&&n<r.floor.length()&&r.floor.insideMap(n)&&r.floor.adjacent(c,n)
                            &&!seen[n]&&r.floor.passable[n]&&!r.floor.pit[n]&&(!r.floor.solid[n]||r.floor.map[n]==Terrain.DOOR)){
                        seen[n]=true;queue.add(n);
                    }
                }
            }
            check(seen[at],"owner can reach actual marker in current native map");r.checkpoint();
        }
        static void hitTengu(CoopGeneratedRun r,Hero hitter,String state){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu b=CoopTenguSmoke.boss(r);
            for(int i=0;stage(r).equals(state);i++){
                check(i<12,"native Tengu HP stage advances");CoopTenguSmoke.hit(r,b,hitter);CoopTenguSmoke.finishPending(r,b);
            }
        }
        static void hitRogue(CoopGeneratedRun r,Hero hitter){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RogueBoss b=CoopRogueBossSmoke.boss(r);
            for(int i=0;b.HP>0;i++){check(i<40,"native alternate HP cap");CoopRogueBossSmoke.hit(r,b,hitter);}
            for(int i=0;!"WON".equals(stage(r));i++){check(i<100,"native victory event resolves");CoopTenguSmoke.next(r);}
        }
        static void firstMarker(CoopGeneratedRun r,int seat,boolean rogue){
            int death=fixture(r,seat,rogue,false);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int other=peer.pos,used=Statistics.ankhsUsed;peer.HP=peer.HT=500;
            UnblessedSmoke.confirm(r,seat,false);UnblessedSmoke.waitThrough(r,seat);
            UnblessedSmoke.revived(r,seat,death,other,used,false);
            check(r.floor.locked&&lock(h)!=null&&lock(peer)!=null,"actual expiry retains native seal");
            UnblessedCustodySmoke.seq(r);
        }
        static int pausedTenguId(CoopGeneratedRun r){
            Bundle b=new Bundle();r.floor.storeInBundle(b);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu t=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu)b.get("tengu");
            check(t!=null,"original Tengu retained in native pause state");return t.id();
        }
        static void migrate(CoopGeneratedRun r,int seat,Item pack){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];Level floor=r.floor;
            checkMarker(r,h,pack);
            Item ordinary=new com.shatteredpixel.shatteredpixeldungeon.items.food.Food();
            r.floor.drop(ordinary,UnblessedCustodySmoke.cell(r.floor,pack)); // original non-marker native stored item
            if(tengu(r)){
                int id="FIGHT_START".equals(stage(r))?boss(r).id():pausedTenguId(r);
                if("FIGHT_START".equals(stage(r)))hitTengu(r,peer,"FIGHT_START");
                check("FIGHT_PAUSE".equals(stage(r))&&r.floor.locked,"actual native pause");
                checkMarker(r,h,pack);CoopTenguSmoke.enterArena(r,id);
                check("FIGHT_ARENA".equals(stage(r)),"actual second arena");
                checkMarker(r,h,pack);hitTengu(r,peer,"FIGHT_ARENA");
            }else hitRogue(r,peer);
            check("WON".equals(stage(r))&&!r.floor.locked&&r.floor==floor&&lock(h)==null&&lock(peer)==null
                    &&CoopTenguSmoke.countAsh(r)==1,"native victory, map phase and original single reward");
            if(!tengu(r))check(h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RogueBoss.BLiness.class)==null
                    &&peer.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RogueBoss.BLiness.class)==null,"native Rogue end clears both arena statuses");
            checkMarker(r,h,pack);
            int count=0;for(Heap heap:r.floor.heaps.valueList())for(Item item:heap.items)if(item==ordinary)count++;
            check(count==1,"ordinary stored loot follows native final drop exactly once");
            UnblessedCustodySmoke.seq(r);CoopTransitionSmoke.clearThreats(r);
            UnblessedCustodySmoke.take(r,seat,UnblessedCustodySmoke.cell(r.floor,pack));
        }
        static void pending(CoopGeneratedRun r,int seat,boolean rogue,java.nio.file.Path write)throws Exception{
            assemble(r,rogue);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            if(!rogue){int id=boss(r).id();hitTengu(r,peer,"FIGHT_START");CoopTenguSmoke.enterArena(r,id);}
            if(rogue){
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RogueBoss b=CoopRogueBossSmoke.boss(r);
                while(b.HP>25)CoopRogueBossSmoke.hit(r,b,peer);
            }else{
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu b=CoopTenguSmoke.boss(r);
                while(b.HP>b.HT/8){CoopTenguSmoke.hit(r,b,peer);CoopTenguSmoke.finishPending(r,b);}
            }
            prepareAnkhs(r,seat);int death=h.pos,used=Statistics.ankhsUsed;
            UnblessedSmoke.die(h);r.party.refreshVision();int token=r.party.ankhOfferToken(seat);
            check(token>0,"private pending owner offer before native victory");
            if(rogue)hitRogue(r,peer);else hitTengu(r,peer,"FIGHT_ARENA");
            check("WON".equals(stage(r))&&!r.floor.locked&&h.pos!=death&&r.party.life(seat)==CoopParty.Life.DOWNED
                    &&r.party.ankhOfferToken(seat)==token&&AnkhSmoke.get(h,false)!=null&&Statistics.ankhsUsed==used,
                    "native victory relocates DOWNED, retains exact pending choice and unconsumed Ankh");
            if(write!=null){
                try(CoopRoomStore store=new CoopRoomStore(write)){store.write(r.checkpoint());}
            }else finishPending(r,seat);
        }
        static void finishPending(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            check("WON".equals(stage(r))&&!r.floor.locked&&r.party.life(seat)==CoopParty.Life.DOWNED
                    &&r.party.ankhOfferToken(seat)>0,"actual pending offer in relocated native final map");
            int relocated=h.pos,other=peer.pos,used=Statistics.ankhsUsed;
            UnblessedSmoke.confirm(r,seat,false);UnblessedSmoke.waitThrough(r,seat);
            UnblessedSmoke.revived(r,seat,relocated,other,used,false);Item pack=UnblessedCustodySmoke.marker(r.floor,seat);
            UnblessedCustodySmoke.seq(r);
            checkMarker(r,h,pack);UnblessedCustodySmoke.take(r,seat,UnblessedCustodySmoke.cell(r.floor,pack));
        }
        static void pendingStart(CoopGeneratedRun r,int seat){
            assemble(r,false);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu boss=CoopTenguSmoke.boss(r);
            while(boss.HP-boss.HT/8>boss.HT/2){CoopTenguSmoke.hit(r,boss,peer);CoopTenguSmoke.finishPending(r,boss);}
            check("FIGHT_START".equals(stage(r)),"actual first phase before native threshold");
            prepareAnkhs(r,seat);int used=Statistics.ankhsUsed;
            UnblessedSmoke.die(h);r.party.refreshVision();int token=r.party.ankhOfferToken(seat);
            UnblessedSmoke.confirm(r,seat,false);
            check(token>0&&r.party.ankhConfirmed(seat)&&r.party.life(seat)==CoopParty.Life.DOWNED,"actual confirmed first-phase reservation and team rescue priority");
            UnblessedCustodySmoke.seq(r);hitTengu(r,peer,"FIGHT_START");
            check("FIGHT_PAUSE".equals(stage(r))&&r.floor.locked&&r.party.ankhOfferToken(seat)==token
                    &&r.party.ankhConfirmed(seat)&&r.party.life(seat)==CoopParty.Life.DOWNED&&Statistics.ankhsUsed==used,
                    "actual first phase relocation preserves same confirmed unconsumed reservation");
            int death=h.pos,other=peer.pos;r.checkpoint();
            UnblessedSmoke.waitThrough(r,seat);UnblessedSmoke.revived(r,seat,death,other,used,false);
            UnblessedCustodySmoke.seq(r);migrate(r,seat,UnblessedCustodySmoke.marker(r.floor,seat));
        }
        static void warning(CoopGeneratedRun r,int seat,boolean shock){
            assemble(r,false);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int id=boss(r).id();hitTengu(r,peer,"FIGHT_START");CoopTenguSmoke.enterArena(r,id);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu b=CoopTenguSmoke.boss(r);
            if(shock){
                for(int n=0;b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu.BombAbility.class)==null;n++){
                    check(n<300,"actual Tengu first native bomb");CoopTenguSmoke.next(r);
                }
                for(int n=0;b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu.BombAbility.class)!=null;n++){
                    check(n<500,"actual pending native bomb resolves");CoopTenguSmoke.next(r);
                }
                CoopTenguSmoke.hit(r,b,peer);CoopTenguSmoke.finishPending(r,b);
                for(int n=0;b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu.ShockerAbility.class)==null;n++){
                    check(n<500,"actual second native shocker");CoopTenguSmoke.next(r);
                }
            }else for(int n=0;b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu.BombAbility.class)==null;n++){
                check(n<300,"actual native boss chooses scheduled bomb");CoopTenguSmoke.next(r);
            }
            prepareAnkhs(r,seat);UnblessedSmoke.die(h);UnblessedSmoke.die(peer);r.party.refreshVision();
            Buff hazard=shock?b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu.ShockerAbility.class)
                    :b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu.BombAbility.class);
            check(hazard!=null&&r.party.ankhOfferToken(seat)>0,"actual native pending hazard while both downed");
            float debt=hazard.cooldown();int used=Statistics.ankhsUsed;
            UnblessedSmoke.confirm(r,seat,false);
            check(r.party.life(seat)==CoopParty.Life.ACTIVE&&Statistics.ankhsUsed==used+1&&hazard.cooldown()==debt
                    &&b.buffs().contains(hazard),"actual same-phase resurrection neither removes nor advances pending hazard");
            if(shock){
                int at=((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu.ShockerAbility)hazard).shockerPos;
                check(r.floor.distance(h.pos,at)>1,"native shocker adjacent warning excluded");
            }else{
                int at=((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu.BombAbility)hazard).bombPos;
                com.watabou.utils.PathFinder.buildDistanceMap(at,com.watabou.utils.BArray.not(r.floor.solid,null),2);
                check(com.watabou.utils.PathFinder.distance[h.pos]==Integer.MAX_VALUE,"native bomb blast footprint excluded");
            }
            r.checkpoint();
        }
        static void lostOwner(CoopGeneratedRun r,int seat,boolean rogue){
            firstMarker(r,seat,rogue);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            Item pack=UnblessedCustodySmoke.marker(r.floor,seat);UnblessedSmoke.die(h);
            UnblessedSmoke.waitThrough(r,seat);UnblessedCustodySmoke.seq(r);
            check(r.party.life(seat)==CoopParty.Life.LOST&&h.belongings.lostInventory(),"actual LOST owner retains physical pack");
            if(tengu(r)){
                int id=boss(r).id();hitTengu(r,peer,"FIGHT_START");
                check("FIGHT_PAUSE".equals(stage(r))&&ownedPack(r,h)==pack,"spectator pack physical in native pause");
                CoopTenguSmoke.position(r,peer,10,9);CoopTenguSmoke.step(r,peer,10,8);
                check("FIGHT_ARENA".equals(stage(r))&&boss(r).id()==id&&ownedPack(r,h)==pack,
                        "survivor advances native final arena with exact spectator pack");
                hitTengu(r,peer,"FIGHT_ARENA");
            }else hitRogue(r,peer);
            int at=UnblessedCustodySmoke.cell(r.floor,pack);
            check("WON".equals(stage(r))&&!r.floor.locked&&r.party.life(seat)==CoopParty.Life.LOST
                    &&ownedPack(r,h)==pack&&at>=0&&r.floor.passable[at]&&!r.floor.pit[at]&&h.belongings.lostInventory()
                    &&!((com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack)pack).canRecoverForCoop(peer,at),
                    "native victory retains same spectator pack, peer cannot recover it");
            r.checkpoint();Level original=r.floor;
            UnblessedCustodySmoke.travel(r,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT);
            check(Dungeon.depth==11&&UnblessedCustodySmoke.cell(original,pack)==at&&r.party.life(seat)==CoopParty.Life.LOST,
                    "surviving member leaves actual prison with original retained spectator pack");
            r.checkpoint();
        }
        static Item ownedPack(CoopGeneratedRun r,Hero hero){
            Item found=null;
            for(Heap heap:r.floor.heaps.valueList())for(Item item:heap.items)
                if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack
                        &&((com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack)item).belongsToCoop(hero)){
                    check(found==null,"exact one physical pack per owner");found=item;
                }
            check(found!=null,"actual owner marker");return found;
        }
        static void twoMarkers(CoopGeneratedRun r,int seat,boolean rogue){
            fixture(r,seat,rogue,true);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];int used=Statistics.ankhsUsed;
            UnblessedSmoke.confirm(r,seat,false);Item first=ownedPack(r,h);
            UnblessedSmoke.confirm(r,1-seat,false);
            UnblessedSmoke.waitThrough(r,1-seat);Item second=ownedPack(r,peer);
            check(first!=second&&Statistics.ankhsUsed==used+2&&r.party.bothActive()&&h.belongings.lostInventory()&&peer.belongings.lostInventory(),
                    "two independent actual original Ankh revivals, two native packs");
            h.HP=h.HT=peer.HP=peer.HT=500;
            UnblessedCustodySmoke.seq(r);
            checkMarker(r,h,first);checkMarker(r,peer,second);
            if(tengu(r)){
                int id=boss(r).id();hitTengu(r,peer,"FIGHT_START");checkMarker(r,h,first);checkMarker(r,peer,second);
                CoopTenguSmoke.enterArena(r,id);checkMarker(r,h,first);checkMarker(r,peer,second);
                hitTengu(r,peer,"FIGHT_ARENA");
            }else hitRogue(r,peer);
            check("WON".equals(stage(r))&&!r.floor.locked&&UnblessedCustodySmoke.cell(r.floor,first)!=UnblessedCustodySmoke.cell(r.floor,second),
                    "native final map retains two distinct physical heaps");
            checkMarker(r,h,first);checkMarker(r,peer,second);
            UnblessedCustodySmoke.pickupMarker(r,seat,UnblessedCustodySmoke.cell(r.floor,first));
            check(!h.belongings.lostInventory()&&peer.belongings.lostInventory()&&ownedPack(r,peer)==second,
                    "first actual native pickup never unlocks peer inventory");
            UnblessedCustodySmoke.pickupMarker(r,1-seat,UnblessedCustodySmoke.cell(r.floor,second));
            check(!peer.belongings.lostInventory()&&UnblessedCustodySmoke.cell(r.floor,second)<0,"second exact marker recovered");
            r.checkpoint();
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean rogue="rogue".equals(args[1]);String mode=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-unblessed-prison-"),"0.3.2fix1",1006);
            if("read".equals(mode)||"read-pack".equals(mode)||"read-pending".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);UnblessedCustodySmoke.seq(r);
                    if("read".equals(mode))direct(r,seat);
                    else if("read-pending".equals(mode))finishPending(r,seat);
                    else migrate(r,seat,UnblessedCustodySmoke.marker(r.floor,seat));
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(seed(rogue),HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                if("pending".equals(mode)||"write-pending".equals(mode))pending(r,seat,rogue,"write-pending".equals(mode)?Paths.get(args[3]):null);
                else if("lost-owner".equals(mode))lostOwner(r,seat,rogue);
                else if("bomb-warning".equals(mode)||"shocker-warning".equals(mode))warning(r,seat,"shocker-warning".equals(mode));
                else if("pending-start".equals(mode))pendingStart(r,seat);
                else if("two-markers".equals(mode))twoMarkers(r,seat,rogue);
                else if("migrate".equals(mode)||"write-pack".equals(mode)){
                    firstMarker(r,seat,rogue);Item pack=UnblessedCustodySmoke.marker(r.floor,seat);
                    if("write-pack".equals(mode)){
                        if(!rogue)hitTengu(r,r.party.heroes()[1-seat],"FIGHT_START");
                        checkMarker(r,r.party.heroes()[seat],pack);
                        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
                    }else migrate(r,seat,pack);
                }else{
                    fixture(r,seat,rogue,true);
                    if("write".equals(mode))try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
                    else direct(r,seat);
                }
            }
            System.out.println("PASS actual sealed prison unblessed "+args[1]+" seat="+seat+" "+mode);
        }
    }

    /** Both original D15 variants; ordinary arena only, no return encounter reset. */
    public static final class UnblessedCavesSmoke {
        static boolean hunt(CoopGeneratedRun r){return r.floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.HuntressBossLevel;}
        public static long seed(boolean hunt){return hunt?CoopHuntressBossSmoke.seed():CoopDM300Smoke.seed();}
        static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob boss(CoopGeneratedRun r){
            return hunt(r)?CoopHuntressBossSmoke.boss(r):CoopDM300Smoke.boss(r);
        }
        static com.shatteredpixel.shatteredpixeldungeon.levels.returnboss.BlacksmithArena arena(CoopGeneratedRun r){
            return (com.shatteredpixel.shatteredpixeldungeon.levels.returnboss.BlacksmithArena)r.floor;
        }
        static void assemble(CoopGeneratedRun r,boolean hunt){
            if(hunt){CoopHuntressBossSmoke.prepare(r,0);CoopHuntressBossSmoke.enter(r);}
            else{CoopDM300Smoke.prepare(r,false);CoopDM300Smoke.enter(r);}
            check(Dungeon.depth==15&&r.floor.locked&&boss(r).isAlive()&&!arena(r).ordinaryBossDefeated()
                    &&arena(r).blacksmithEncounter().phase()==com.shatteredpixel.shatteredpixeldungeon.levels.returnboss.BlacksmithEncounter.AVAILABLE,"actual first sealed caves encounter");
        }
        static int safe(CoopGeneratedRun r,Hero member,boolean entrance){
            if(entrance&&!hunt(r)){
                int at=r.floor.entrance();
                for(int y=at/r.floor.width()-1;y<=at/r.floor.width()+1;y++)
                    for(int x=at%r.floor.width()-1;x<=at%r.floor.width()+1;x++){
                        int c=x+y*r.floor.width();
                        if(c!=at&&r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.solid[c]&&!r.floor.pit[c]
                                &&arena(r).containsCombatCell(c)&&r.floor.traps.get(c)==null&&r.floor.plants.get(c)==null
                                &&r.floor.heaps.get(c)==null&&r.floor.getTransition(c)==null
                                &&(Actor.findChar(c)==null||Actor.findChar(c)==member))return c;
                    }
                throw new AssertionError("actual entrance-side native pack fixture");
            }
            return UnblessedPrisonSmoke.safe(r,member,boss(r).pos);
        }
        static int down(CoopGeneratedRun r,int seat,boolean twin,boolean entrance){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            CoopFirstShopSmoke.moveFixture(r,h,safe(r,h,entrance));CoopFirstShopSmoke.moveFixture(r,peer,safe(r,peer,false));
            check(new Ankh().collect(h.belongings.backpack)&&new Ankh().collect(peer.belongings.backpack),"actual two physical native Ankhs");
            r.party.enableDiagnosticUnblessed();int at=h.pos;
            UnblessedSmoke.die(h);if(twin)UnblessedSmoke.die(peer);r.party.refreshVision();
            check(r.party.ankhOfferToken(seat)>0&&r.floor.locked&&r.party.life(seat)==CoopParty.Life.DOWNED,"actual sealed caves owner offer");
            return at;
        }
        public static int fixture(CoopGeneratedRun r,int seat,boolean hunt,boolean twin){
            assemble(r,hunt);
            if(hunt)CoopHuntressBossSmoke.aim(r);else CoopDM300Smoke.charged(r);
            return down(r,seat,twin,false);
        }
        static int[] warningCells(CoopGeneratedRun r){
            java.util.BitSet cells=new java.util.BitSet(r.floor.length());
            if(hunt(r)){
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuntressBoss b=CoopHuntressBossSmoke.boss(r);
                for(int c:b.coopGaleWarningCells())cells.set(c);
                if(b.plantHuntState()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuntressBoss.PlantHuntState.SELECTED){
                    int at=b.markedPlantCell();for(int c=0;c<r.floor.length();c++)if(r.floor.distance(c,at)<=1)cells.set(c);
                }
            }else{
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300 b=CoopDM300Smoke.boss(r);
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300.FallingRockBuff buff:b.buffs(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300.FallingRockBuff.class))
                    for(int c:buff.warningCells())if(c>=0&&c<r.floor.length())cells.set(c);
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300.PendingCoopGas buff:b.buffs(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300.PendingCoopGas.class))
                    for(int c:buff.warningCells())for(int n=0;n<r.floor.length();n++)if(r.floor.distance(c,n)<=1)cells.set(n);
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:r.floor.mobs)
                    if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pylon&&mob.alignment==Char.Alignment.ENEMY)
                        for(int c=0;c<r.floor.length();c++)if(r.floor.distance(c,mob.pos)<=1)cells.set(c);
            }
            return cells.stream().toArray();
        }
        static String state(CoopGeneratedRun r){
            if(hunt(r)){
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuntressBoss b=CoopHuntressBossSmoke.boss(r);
                return b.phase().name()+":"+b.galeState().name()+":"+b.plantHuntState().name()+":"+b.markedPlantCell();
            }
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300 b=CoopDM300Smoke.boss(r);
            return b.supercharged+":"+b.pylonsActivated+":"+b.totalPylonsToActivate();
        }
        static void direct(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];Level floor=r.floor;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob b=boss(r);String stage=state(r);
            int death=h.pos,other=peer.pos,hp=peer.HP,id=b.id(),bossHP=b.HP,bossPos=b.pos,used=Statistics.ankhsUsed;
            float now=Actor.absoluteTime(),debt=b.cooldown();
            int[] map=floor.map.clone(),warning=warningCells(r);
            java.util.IdentityHashMap<Actor,Float> agents=new java.util.IdentityHashMap<>();
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs){
                agents.put(m,m.cooldown());for(Buff buff:m.buffs())agents.put(buff,buff.cooldown());
            }
            check(warning.length>0,"actual native pending hazard or charged pylon");
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor lock=UnblessedArenaSmoke.lock(h),ally=UnblessedArenaSmoke.lock(peer);
            float own=UnblessedArenaSmoke.allowance(lock),budget=UnblessedArenaSmoke.allowance(ally);
            UnblessedSmoke.confirm(r,seat,false);UnblessedSmoke.revived(r,seat,death,other,used,false);
            check(r.floor==floor&&Dungeon.level==floor&&floor.locked&&java.util.Arrays.equals(map,floor.map)&&state(r).equals(stage)
                    &&Actor.findById(id)==b&&b.HP==bossHP&&b.pos==bossPos&&b.cooldown()==debt&&Actor.absoluteTime()==now
                    &&peer.HP==hp&&peer.pos==other&&UnblessedArenaSmoke.lock(h)==lock&&UnblessedArenaSmoke.lock(peer)==ally
                    &&UnblessedArenaSmoke.allowance(lock)==Math.min(own,budget)&&UnblessedArenaSmoke.allowance(ally)==budget,
                    "original D15 map, boss phase, exact native actor clock and peer unchanged");
            for(java.util.Map.Entry<Actor,Float> e:agents.entrySet())check(e.getKey().cooldown()==e.getValue()
                    &&(e.getKey() instanceof Buff||Actor.findById(e.getKey().id())==e.getKey()),"native enemy actor debt unchanged");
            check(java.util.Arrays.equals(warning,warningCells(r)),"native committed warning unchanged");
            for(int c:warning)check(h.pos!=c,"actual native warning excluded from revived tile");
            check(arena(r).containsCombatCell(h.pos)&&(!hunt(r)||CoopHuntressBossSmoke.floor(r).coopSealedCombatCell(h.pos)),
                    "same actual sealed combat component");
            if(r.floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel.PylonEnergy.class)!=null)
                check(Blob.volumeAt(h.pos,com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel.PylonEnergy.class)==0,"no native charged tile revival");
            r.checkpoint();
        }
        static void nativeWarnings(CoopGeneratedRun r,int seat,boolean hunt){
            assemble(r,hunt);
            if(hunt){CoopHuntressBossSmoke.warden(r);CoopHuntressBossSmoke.mark(r);}
            else CoopDM300Smoke.pending(r);
            down(r,seat,true,false);direct(r,seat);
        }
        static Item firstMarker(CoopGeneratedRun r,int seat,boolean hunt,boolean entrance){
            assemble(r,hunt);int death=down(r,seat,false,entrance);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];int other=peer.pos,used=Statistics.ankhsUsed;
            UnblessedSmoke.confirm(r,seat,false);UnblessedSmoke.waitThrough(r,seat);
            UnblessedSmoke.revived(r,seat,death,other,used,false);
            UnblessedCustodySmoke.seq(r);return UnblessedCustodySmoke.marker(r.floor,seat);
        }
        static void checkMarker(CoopGeneratedRun r,int seat,Item pack,int original){
            Hero owner=r.party.heroes()[seat];
            check(pack!=null&&UnblessedCustodySmoke.cell(r.floor,pack)==original&&r.floor.passable[original]&&!r.floor.pit[original]
                    &&r.floor.traps.get(original)==null&&r.floor.plants.get(original)==null&&r.floor.getTransition(original)==null
                    &&((com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack)pack).canRecoverForCoop(owner,original),
                    "exact physical owner marker stays on original native D15 death tile");
            r.checkpoint();
        }
        static void progressDM(CoopGeneratedRun r,Hero peer,boolean kill){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300 b=CoopDM300Smoke.boss(r);
            for(int i=0;b.isAlive();i++){
                check(i<12,"native DM300 phases progress");
                if(b.supercharged){
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pylon tower=CoopDM300Smoke.active(r);
                    CoopDM300Smoke.hit(r,tower,peer,10000);check(!tower.isAlive()&&!b.supercharged,"actual native active tower death and charge loss");
                }else{
                    if(!kill&&b.pylonsActivated==b.totalPylonsToActivate())return;
                    CoopDM300Smoke.hit(r,b,peer,10000);
                }
            }
        }
        static void progressHunt(CoopGeneratedRun r,Hero peer,boolean kill){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuntressBoss b=CoopHuntressBossSmoke.boss(r);
            for(int i=0;b.isAlive();i++){
                check(i<100,"native Huntress capped HP progress");
                if(!kill&&b.HP<=30)return;
                CoopHuntressBossSmoke.hit(r,b,peer);
            }
        }
        static void victory(CoopGeneratedRun r,int seat,Item pack,int death){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            checkMarker(r,seat,pack,death);
            if(hunt(r)){
                if(CoopHuntressBossSmoke.boss(r).phase()!=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuntressBoss.Phase.WARDEN)
                    CoopHuntressBossSmoke.warden(r);
                checkMarker(r,seat,pack,death);
                CoopHuntressBossSmoke.mark(r);CoopHuntressBossSmoke.claim(r);CoopHuntressBossSmoke.teleport(r);
                checkMarker(r,seat,pack,death);
                progressHunt(r,peer,true);
            }else{
                if(CoopDM300Smoke.boss(r).pylonsActivated==0)CoopDM300Smoke.charged(r);
                checkMarker(r,seat,pack,death);progressDM(r,peer,true);
            }
            check(!r.floor.locked&&arena(r).ordinaryBossDefeated()&&CoopFirstShopSmoke.findDrop(r,com.shatteredpixel.shatteredpixeldungeon.items.quest.SoulEmberSeal.class)>=0
                    &&UnblessedArenaSmoke.lock(h)==null&&UnblessedArenaSmoke.lock(peer)==null,
                    "native first D15 defeat unseals both and grants original reward");
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob smith=null;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ReturnBlacksmith)smith=m;
            check(smith!=null&&smith.pos!=death,"native Blacksmith NPC spawns without moving pack");
            checkMarker(r,seat,pack,death);
            CoopTransitionSmoke.clearThreats(r);UnblessedCustodySmoke.take(r,seat,death);
            UnblessedCustodySmoke.travel(r,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT);
            check(Dungeon.depth==16,"actual next native floor after physical pack recovered");
        }
        static void pendingVictory(CoopGeneratedRun r,int seat,boolean hunt,java.nio.file.Path write)throws Exception{
            assemble(r,hunt);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            if(hunt)progressHunt(r,peer,false);else progressDM(r,peer,false);
            int death=down(r,seat,false,!hunt),used=Statistics.ankhsUsed,token=r.party.ankhOfferToken(seat);
            if(hunt)progressHunt(r,peer,true);else progressDM(r,peer,true);
            check(!r.floor.locked&&arena(r).ordinaryBossDefeated()&&h.pos==death&&r.party.life(seat)==CoopParty.Life.DOWNED
                    &&r.party.ankhOfferToken(seat)==token&&Statistics.ankhsUsed==used&&AnkhSmoke.get(h,false)!=null,
                    "native D15 victory keeps unconsumed pending owner offer and downed position");
            if(write!=null)try(CoopRoomStore store=new CoopRoomStore(write)){store.write(r.checkpoint());}
            else finishPending(r,seat);
        }
        static void finishPending(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];int death=h.pos,used=Statistics.ankhsUsed;
            check(!r.floor.locked&&arena(r).ordinaryBossDefeated()&&r.party.life(seat)==CoopParty.Life.DOWNED
                    &&r.party.ankhOfferToken(seat)>0&&AnkhSmoke.get(h,false)!=null,"actual owner pending choice in won ordinary arena");
            int other=peer.pos;UnblessedSmoke.confirm(r,seat,false);UnblessedSmoke.waitThrough(r,seat);
            UnblessedSmoke.revived(r,seat,death,other,used,false);UnblessedCustodySmoke.seq(r);
            Item pack=UnblessedCustodySmoke.marker(r.floor,seat);checkMarker(r,seat,pack,death);
            UnblessedCustodySmoke.take(r,seat,death);
        }
        static void twoMarkers(CoopGeneratedRun r,int seat,boolean hunt){
            fixture(r,seat,hunt,true);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];int used=Statistics.ankhsUsed;
            UnblessedSmoke.confirm(r,seat,false);Item first=UnblessedPrisonSmoke.ownedPack(r,h);
            UnblessedSmoke.confirm(r,1-seat,false);UnblessedSmoke.waitThrough(r,1-seat);
            Item second=UnblessedPrisonSmoke.ownedPack(r,peer);
            int a=UnblessedCustodySmoke.cell(r.floor,first),b=UnblessedCustodySmoke.cell(r.floor,second);
            check(first!=second&&a!=b&&Statistics.ankhsUsed==used+2&&r.party.bothActive()
                    &&h.belongings.lostInventory()&&peer.belongings.lostInventory(),"two physical independent D15 native revivals");
            // Deliberately isolate native phase custody after proving original
            // resurrection, rather than testing boss kill HP balance here.
            h.HP=h.HT=peer.HP=peer.HT=500;
            UnblessedCustodySmoke.seq(r);checkMarker(r,seat,first,a);checkMarker(r,1-seat,second,b);
            if(hunt){
                CoopHuntressBossSmoke.warden(r);checkMarker(r,seat,first,a);checkMarker(r,1-seat,second,b);
                progressHunt(r,peer,true);
            }else progressDM(r,peer,true);
            check(!r.floor.locked&&arena(r).ordinaryBossDefeated(),"actual native boss victory after distinct owner revivals");
            checkMarker(r,seat,first,a);checkMarker(r,1-seat,second,b);
            CoopTransitionSmoke.clearThreats(r);UnblessedCustodySmoke.pickupMarker(r,seat,a);
            check(!h.belongings.lostInventory()&&peer.belongings.lostInventory()&&UnblessedPrisonSmoke.ownedPack(r,peer)==second,
                    "first D15 pickup never frees other owner's pack");
            UnblessedCustodySmoke.pickupMarker(r,1-seat,b);
            check(!peer.belongings.lostInventory()&&UnblessedCustodySmoke.cell(r.floor,second)<0,"second D15 marker recovered exactly once");
            r.checkpoint();
        }
        static void lostOwner(CoopGeneratedRun r,int seat,boolean hunt){
            Item pack=firstMarker(r,seat,hunt,!hunt);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int death=UnblessedCustodySmoke.cell(r.floor,pack),used=Statistics.ankhsUsed;
            UnblessedSmoke.die(h);UnblessedSmoke.waitThrough(r,seat);UnblessedCustodySmoke.seq(r);
            check(r.party.life(seat)==CoopParty.Life.LOST&&h.belongings.lostInventory()&&Statistics.ankhsUsed==used,
                    "second native death while locked never duplicates Ankh or D15 pack");
            if(hunt)progressHunt(r,peer,true);else progressDM(r,peer,true);
            check(!r.floor.locked&&arena(r).ordinaryBossDefeated()&&UnblessedPrisonSmoke.ownedPack(r,h)==pack
                    &&UnblessedCustodySmoke.cell(r.floor,pack)==death&&r.party.life(seat)==CoopParty.Life.LOST
                    &&!((com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack)pack).canRecoverForCoop(peer,death),
                    "actual D15 victory preserves physical LOST marker, never unlocks survivor");
            r.checkpoint();Level previous=r.floor;
            UnblessedCustodySmoke.travel(r,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT);
            check(Dungeon.depth==16&&UnblessedCustodySmoke.cell(previous,pack)==death&&r.party.life(seat)==CoopParty.Life.LOST,
                    "survivor progresses native D16 without stealing spectator marker");
            r.checkpoint();
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean hunt="huntress".equals(args[1]);String mode=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-unblessed-caves-"),"0.3.2fix1",1006);
            if("read".equals(mode)||"read-pack".equals(mode)||"read-pending".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);UnblessedCustodySmoke.seq(r);
                    if("read".equals(mode))direct(r,seat);
                    else if("read-pending".equals(mode))finishPending(r,seat);
                    else{Item pack=UnblessedCustodySmoke.marker(r.floor,seat);victory(r,seat,pack,UnblessedCustodySmoke.cell(r.floor,pack));}
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(seed(hunt),HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                if("warning".equals(mode))nativeWarnings(r,seat,hunt);
                else if("pending".equals(mode)||"write-pending".equals(mode))pendingVictory(r,seat,hunt,"write-pending".equals(mode)?Paths.get(args[3]):null);
                else if("two-markers".equals(mode))twoMarkers(r,seat,hunt);
                else if("lost-owner".equals(mode))lostOwner(r,seat,hunt);
                else if("victory".equals(mode)||"write-pack".equals(mode)){
                    Item pack=firstMarker(r,seat,hunt,!hunt);int at=UnblessedCustodySmoke.cell(r.floor,pack);
                    if("write-pack".equals(mode)){
                        if(hunt)CoopHuntressBossSmoke.warden(r);else CoopDM300Smoke.charged(r);
                        checkMarker(r,seat,pack,at);
                        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
                    }else victory(r,seat,pack,at);
                }else{
                    fixture(r,seat,hunt,true);
                    if("write".equals(mode))try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
                    else direct(r,seat);
                }
            }
            System.out.println("PASS actual native sealed caves unblessed "+args[1]+" seat="+seat+" "+mode);
        }
    }

    /** Ordinary native D20 arena only; the optional GreatShoper reseal is
     * deliberately not activated by the shared-floor resurrection policy. */
    public static final class UnblessedCitySmoke {
        static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing boss(CoopGeneratedRun r){
            return CoopDwarfKingRecoverySmoke.boss(r);
        }
        static com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel floor(CoopGeneratedRun r){
            return CoopDwarfKingRecoverySmoke.floor(r);
        }
        public static long seed(){return CoopDwarfKingRecoverySmoke.seed();}
        static void assemble(CoopGeneratedRun r,int phase){
            CoopDwarfKingRecoverySmoke.prepare(r,0);CoopDwarfKingRecoverySmoke.enter(r);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing b=boss(r);
            if(phase>=2)CoopDwarfKingRecoverySmoke.phase2(r,b,false);
            if(phase>=3)CoopDwarfKingRecoverySmoke.phase3(r,b);
            CoopDwarfKingRecoverySmoke.waitFor(r,()->b.coopSummoningCells().length>0,"native phase summon warning");
            if(phase==3){
                Hero h=r.party.heroes()[0],p=r.party.heroes()[1];
                CoopDM300Smoke.event(r,()->{b.damage(7,h,DamageTag.PHYSICAL);b.damage(11,p,DamageTag.PHYSICAL);});
                check(b.coopDeferredDamage()>0,"actual native phase3 shared deferred ledger");
            }
            check(Dungeon.depth==20&&floor(r).coopOrdinaryKingArena()&&r.floor.locked&&b.coopPhase()==phase,
                    "actual original sealed Dwarf King phase");
        }
        static int safe(CoopGeneratedRun r,Hero h,boolean throne){
            int origin=throne?com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel.throne:h.pos;
            int selected=-1;float best=Float.POSITIVE_INFINITY;
            for(int c=0;c<r.floor.length();c++)if(floor(r).coopArenaCell(c)&&r.floor.passable[c]&&!r.floor.solid[c]&&!r.floor.pit[c]
                    &&r.floor.traps.get(c)==null&&r.floor.plants.get(c)==null&&r.floor.heaps.get(c)==null&&r.floor.getTransition(c)==null
                    &&(Actor.findChar(c)==null||Actor.findChar(c)==h)&&(throne||r.floor.distance(c,boss(r).pos)>2)){
                float d=r.floor.trueDistance(origin,c);if(d<best){best=d;selected=c;}
            }
            check(selected>=0,"native safe component death fixture");return selected;
        }
        static int down(CoopGeneratedRun r,int seat,boolean twin,boolean throne){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            CoopFirstShopSmoke.moveFixture(r,h,safe(r,h,throne));
            CoopFirstShopSmoke.moveFixture(r,peer,safe(r,peer,false));
            check(new Ankh().collect(h.belongings.backpack)&&new Ankh().collect(peer.belongings.backpack),"actual two physical original Ankhs");
            r.party.enableDiagnosticUnblessed();int at=h.pos;
            UnblessedSmoke.die(h);if(twin)UnblessedSmoke.die(peer);r.party.refreshVision();
            check(r.party.ankhOfferToken(seat)>0&&floor(r).coopOrdinaryKingArena()&&r.party.life(seat)==CoopParty.Life.DOWNED,
                    "native private sealed D20 offer");
            return at;
        }
        public static int fixture(CoopGeneratedRun r,int seat,boolean twin){
            assemble(r,2);return down(r,seat,twin,false);
        }
        static void direct(CoopGeneratedRun r,int seat,int phase){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];Level level=r.floor;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing b=boss(r);
            int death=h.pos,other=peer.pos,hp=peer.HP,id=b.id(),bossHP=b.HP,bossPos=b.pos,shield=b.shielding(),
                    summons=b.coopSummonsMade(),deferred=b.coopDeferredDamage(),used=Statistics.ankhsUsed;
            float now=Actor.absoluteTime(),debt=b.cooldown();
            int[] map=level.map.clone(),warning=b.coopSummoningCells();
            check(warning.length>0,"actual committed native summon warning");
            java.util.IdentityHashMap<Actor,Float> agents=new java.util.IdentityHashMap<>();
            java.util.IdentityHashMap<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob,int[]> subjects=new java.util.IdentityHashMap<>();
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:level.mobs){
                agents.put(m,m.cooldown());subjects.put(m,new int[]{m.HP,m.pos});
                for(Buff buff:m.buffs())agents.put(buff,buff.cooldown());
            }
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor lock=UnblessedArenaSmoke.lock(h),ally=UnblessedArenaSmoke.lock(peer);
            float own=UnblessedArenaSmoke.allowance(lock),budget=UnblessedArenaSmoke.allowance(ally);
            UnblessedSmoke.confirm(r,seat,false);UnblessedSmoke.revived(r,seat,death,other,used,false);
            check(r.floor==level&&Dungeon.level==level&&level.locked&&java.util.Arrays.equals(map,level.map)&&b.coopPhase()==phase
                    &&Actor.findById(id)==b&&b.HP==bossHP&&b.pos==bossPos&&b.cooldown()==debt&&Actor.absoluteTime()==now
                    &&b.shielding()==shield&&b.coopSummonsMade()==summons&&b.coopDeferredDamage()==deferred
                    &&peer.HP==hp&&peer.pos==other&&UnblessedArenaSmoke.lock(h)==lock&&UnblessedArenaSmoke.lock(peer)==ally
                    &&UnblessedArenaSmoke.allowance(lock)==Math.min(own,budget)&&UnblessedArenaSmoke.allowance(ally)==budget,
                    "native D20 exact phase, shield, deferred debt, map, clocks and peer unchanged");
            for(java.util.Map.Entry<Actor,Float> e:agents.entrySet())check(e.getKey().cooldown()==e.getValue()
                    &&(e.getKey() instanceof Buff||Actor.findById(e.getKey().id())==e.getKey()),"actual native actor debt unchanged");
            for(java.util.Map.Entry<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob,int[]> e:subjects.entrySet())
                check(e.getKey().HP==e.getValue()[0]&&e.getKey().pos==e.getValue()[1],"original native subject physical state untouched");
            check(java.util.Arrays.equals(warning,b.coopSummoningCells())&&floor(r).coopArenaCell(h.pos),"native warning and component retained");
            for(int c:warning)check(level.distance(c,h.pos)>1,"native alternate adjacent summon warning excluded");
            r.checkpoint();
        }
        static Item firstMarker(CoopGeneratedRun r,int seat){
            assemble(r,1);int death=down(r,seat,false,true);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];int other=peer.pos,used=Statistics.ankhsUsed;
            UnblessedSmoke.confirm(r,seat,false);UnblessedSmoke.waitThrough(r,seat);
            UnblessedSmoke.revived(r,seat,death,other,used,false);
            h.HP=h.HT=peer.HP=peer.HT=500;
            UnblessedCustodySmoke.seq(r);return UnblessedPrisonSmoke.ownedPack(r,h);
        }
        static void checkMarker(CoopGeneratedRun r,int seat,Item pack,int at,boolean lost){
            Hero h=r.party.heroes()[seat];com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack marker=
                    (com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack)pack;
            check(pack!=null&&UnblessedPrisonSmoke.ownedPack(r,h)==pack&&UnblessedCustodySmoke.cell(r.floor,pack)==at
                    &&r.floor.passable[at]&&!r.floor.pit[at]&&r.floor.traps.get(at)==null&&r.floor.plants.get(at)==null
                    &&r.floor.getTransition(at)==null&&(lost||marker.canRecoverForCoop(h,at))
                    &&!marker.canRecoverForCoop(r.party.heroes()[1-seat],at),"same native D20 physical uniquely owned pack");
            r.checkpoint();
        }
        static void phase2(CoopGeneratedRun r,Hero peer){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing b=boss(r);
            if(b.coopPhase()!=1)return;
            CoopDM300Smoke.event(r,()->b.damage(10000,peer,DamageTag.PHYSICAL));
            check(b.coopPhase()==2&&b.shielding()==b.HT,"actual native phase2 barrier");
            CoopDwarfKingRecoverySmoke.waitFor(r,()->b.coopSummoningCells().length>0,"actual native phase2 summons");
        }
        static void phase3(CoopGeneratedRun r,Hero peer){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing b=boss(r);phase2(r,peer);
            for(int i=0;b.coopPhase()==2;i++){
                check(i<3000,"actual native shield waves");
                java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob> subjects=CoopDwarfKingRecoverySmoke.subjects(r);
                if(subjects.isEmpty()){CoopTenguSmoke.next(r);continue;}
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m=subjects.get(0);
                check(Actor.findById(m.id())==m,"actual registered native subject");
                CoopDM300Smoke.event(r,()->m.damage(10000,peer,DamageTag.PHYSICAL));
            }
            check(b.coopPhase()==3&&b.shielding()==0,"actual native third phase after real subject waves");
        }
        static void finishBattle(CoopGeneratedRun r,Hero peer){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing b=boss(r);phase3(r,peer);
            CoopDM300Smoke.event(r,()->b.damage(10000,peer,DamageTag.PHYSICAL));
            CoopDwarfKingRecoverySmoke.waitFor(r,()->!r.floor.mobs.contains(b),"actual native deferred death event");
            check(!r.floor.locked&&floor(r).coopOrdinaryKingArena()&&CoopTenguSmoke.countAsh(r)==1
                    &&Actor.findById(b.id())==null&&UnblessedArenaSmoke.lock(r.party.heroes()[0])==null
                    &&UnblessedArenaSmoke.lock(r.party.heroes()[1])==null,"one native King defeat and ordinary gate/reward");
        }
        static void accessibleNpc(CoopGeneratedRun r,int... markers){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob npc=null;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ShopBoss)npc=m;
            check(npc!=null&&Actor.findById(npc.id())==npc,"actual original post-victory NPC spawned");
            for(int cell:markers)check(npc.pos!=cell&&Actor.findChar(cell)!=npc,"actual native NPC never blocks owner marker");
        }
        static void victory(CoopGeneratedRun r,int seat,Item pack,int at){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];checkMarker(r,seat,pack,at,false);
            // Actual ordinary throne loot still follows original clearing.
            int throne=com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel.throne;
            System.out.println("native throne passable="+r.floor.passable[throne]+", actual marker="+at+", throne="+throne);
            Item food=new com.shatteredpixel.shatteredpixeldungeon.items.food.Food();r.floor.drop(food,throne);
            phase2(r,peer);checkMarker(r,seat,pack,at,false);phase3(r,peer);checkMarker(r,seat,pack,at,false);
            finishBattle(r,peer);checkMarker(r,seat,pack,at,false);accessibleNpc(r,at);
            int count=0,foodAt=-1;
            for(Heap heap:r.floor.heaps.valueList())for(Item item:heap.items)if(item==food){count++;foodAt=heap.pos;}
            check(count==1&&foodAt==throne+r.floor.width(),"ordinary native throne loot moved exactly once");
            // If native crown shares the pack's heap, its original priority
            // intentionally requires claiming that shared reward before pack.
            recoverCrown(r,peer);
            CoopTransitionSmoke.clearThreats(r);UnblessedCustodySmoke.take(r,seat,at);
            UnblessedCustodySmoke.travel(r,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT);
            check(Dungeon.depth==21,"actual next D21 after native recovery");
        }
        static void recoverCrown(CoopGeneratedRun r,Hero peer){
            int cell=CoopFirstShopSmoke.findDrop(r,com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown.class);
            check(cell>=0,"one actual original physical Crown");CoopFirstShopSmoke.moveFixture(r,peer,cell);int handle=-1;
            int seat=r.party.slotOf(peer);
            for(CoopWorldJournal.HeapView view:r.driver.journal().snapshot(seat).visibleHeaps)if(view.cell==cell)handle=view.itemHandle;
            check(handle>0,"native shared Crown projected independently of private marker");
            UnblessedCustodySmoke.seq(r);CoopEquipmentSmoke.act(r,peer,Kind.PICKUP_ITEM,handle,0,true);
            check(r.party.crownUnlocked(),"actual shared native Crown pickup");
        }
        static void pendingVictory(CoopGeneratedRun r,int seat,java.nio.file.Path write)throws Exception{
            assemble(r,3);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int death=down(r,seat,false,false),token=r.party.ankhOfferToken(seat),used=Statistics.ankhsUsed;
            finishBattle(r,peer);
            check(r.party.life(seat)==CoopParty.Life.DOWNED&&h.pos==death&&r.party.ankhOfferToken(seat)==token
                    &&Statistics.ankhsUsed==used&&AnkhSmoke.get(h,false)!=null,"native final deferred death preserves unconsumed exact reservation");
            if(write!=null)try(CoopRoomStore store=new CoopRoomStore(write)){store.write(r.checkpoint());}
            else finishPending(r,seat);
        }
        static void finishPending(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];int death=h.pos,other=peer.pos,used=Statistics.ankhsUsed;
            check(!r.floor.locked&&floor(r).coopOrdinaryKingArena()&&r.party.life(seat)==CoopParty.Life.DOWNED
                    &&r.party.ankhOfferToken(seat)>0,"actual private pending choice in original won D20");
            UnblessedSmoke.confirm(r,seat,false);UnblessedSmoke.waitThrough(r,seat);
            UnblessedSmoke.revived(r,seat,death,other,used,false);UnblessedCustodySmoke.seq(r);
            Item pack=UnblessedPrisonSmoke.ownedPack(r,h);checkMarker(r,seat,pack,death,false);
            recoverCrown(r,peer);UnblessedCustodySmoke.take(r,seat,death);
        }
        static void twoMarkers(CoopGeneratedRun r,int seat){
            fixture(r,seat,true);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];int used=Statistics.ankhsUsed;
            UnblessedSmoke.confirm(r,seat,false);Item first=UnblessedPrisonSmoke.ownedPack(r,h);
            UnblessedSmoke.confirm(r,1-seat,false);UnblessedSmoke.waitThrough(r,1-seat);
            Item second=UnblessedPrisonSmoke.ownedPack(r,peer);int a=UnblessedCustodySmoke.cell(r.floor,first),b=UnblessedCustodySmoke.cell(r.floor,second);
            check(first!=second&&a!=b&&Statistics.ankhsUsed==used+2&&r.party.bothActive(),"independent actual physical native D20 packs");
            h.HP=h.HT=peer.HP=peer.HT=500;UnblessedCustodySmoke.seq(r);
            checkMarker(r,seat,first,a,false);checkMarker(r,1-seat,second,b,false);finishBattle(r,peer);
            checkMarker(r,seat,first,a,false);checkMarker(r,1-seat,second,b,false);accessibleNpc(r,a,b);
            recoverCrown(r,peer);CoopTransitionSmoke.clearThreats(r);UnblessedCustodySmoke.pickupMarker(r,seat,a);
            check(!h.belongings.lostInventory()&&peer.belongings.lostInventory()&&UnblessedPrisonSmoke.ownedPack(r,peer)==second,
                    "first D20 pack pickup does not unlock other inventory");
            UnblessedCustodySmoke.pickupMarker(r,1-seat,b);check(!peer.belongings.lostInventory(),"each native marker unlocks its own owner only");
        }
        static void lostOwner(CoopGeneratedRun r,int seat){
            Item pack=firstMarker(r,seat);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int at=UnblessedCustodySmoke.cell(r.floor,pack),used=Statistics.ankhsUsed;
            UnblessedSmoke.die(h);UnblessedSmoke.waitThrough(r,seat);UnblessedCustodySmoke.seq(r);
            check(r.party.life(seat)==CoopParty.Life.LOST&&h.belongings.lostInventory()&&Statistics.ankhsUsed==used,
                    "actual repeat death cannot duplicate original marker");
            finishBattle(r,peer);checkMarker(r,seat,pack,at,true);accessibleNpc(r,at);recoverCrown(r,peer);
            checkMarker(r,seat,pack,at,true);
            Level original=r.floor;UnblessedCustodySmoke.travel(r,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT);
            check(Dungeon.depth==21&&r.party.life(seat)==CoopParty.Life.LOST&&UnblessedCustodySmoke.cell(original,pack)==at,
                    "native survivor D21, retained exact spectator pack and shared Crown: depth="+Dungeon.depth+" life="+r.party.life(seat)+" cell="+UnblessedCustodySmoke.cell(original,pack)+" expected="+at);
            r.checkpoint();
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-unblessed-city-"),"0.3.2fix1",1006);
            if(mode.startsWith("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);UnblessedCustodySmoke.seq(r);
                    if("read-pending".equals(mode))finishPending(r,seat);
                    else if("read-pack".equals(mode)){
                        Item pack=UnblessedPrisonSmoke.ownedPack(r,r.party.heroes()[seat]);victory(r,seat,pack,UnblessedCustodySmoke.cell(r.floor,pack));
                    }else direct(r,seat,boss(r).coopPhase());
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(seed(),HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                if("pending".equals(mode)||"write-pending".equals(mode))pendingVictory(r,seat,"write-pending".equals(mode)?Paths.get(args[2]):null);
                else if("two-markers".equals(mode))twoMarkers(r,seat);
                else if("lost-owner".equals(mode))lostOwner(r,seat);
                else if("victory".equals(mode)||"write-pack".equals(mode)){
                    Item pack=firstMarker(r,seat);int at=UnblessedCustodySmoke.cell(r.floor,pack);
                    if("write-pack".equals(mode)){
                        phase2(r,r.party.heroes()[1-seat]);checkMarker(r,seat,pack,at,false);
                        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                    }else victory(r,seat,pack,at);
                }else{
                    int phase=mode.endsWith("1")?1:mode.endsWith("2")?2:3;
                    assemble(r,phase);down(r,seat,true,false);
                    if(mode.startsWith("write"))try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                    else direct(r,seat,phase);
                }
            }
            System.out.println("PASS actual sealed city native unblessed seat="+seat+" "+mode);
        }
    }

    /** Ordinary original Yog: native seal, all fist phases and terminal custody. */
    public static final class UnblessedHallsSmoke {
        static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa boss(CoopGeneratedRun r){return CoopYogBossSmoke.boss(r);}
        static com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel floor(CoopGeneratedRun r){
            return (com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel)r.floor;
        }
        static void hit(CoopGeneratedRun r,Hero peer){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa b=boss(r);
            CoopDM300Smoke.event(r,()->b.damage(10000,peer,DamageTag.PHYSICAL));
        }
        static void clearFists(CoopGeneratedRun r,Hero peer){
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogFist fist:CoopYogBossSmoke.fists(r)){
                CoopDM300Smoke.event(r,()->fist.die(peer));
                check(Actor.findById(fist.id())==null&&CoopTenguSmoke.countAsh(r)==0,"actual native fist retirement never grants extra boss ash");
            }
        }
        static void progress(CoopGeneratedRun r,Hero peer,int phase,boolean leaveFist){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa b=boss(r);
            for(int i=0;b.coopPhase()<phase;i++){
                check(i<15,"native Yog phase advance");
                if(!CoopYogBossSmoke.fists(r).isEmpty())clearFists(r,peer);
                else if(b.coopPhase()<4){int old=b.coopPhase();hit(r,peer);
                    check(b.coopPhase()==old+1&&b.coopShielded()
                            &&CoopYogBossSmoke.fists(r).size()==(Dungeon.isChallenged(com.shatteredpixel.shatteredpixeldungeon.Challenges.STRONGER_BOSSES)?2:1),
                            "actual original threshold and generated native fists");
                }else{
                    for(int j=0;b.coopPhase()<5;j++){check(j<100,"last native fist phase completion");CoopTenguSmoke.next(r);}
                }
            }
            if(!leaveFist&&!CoopYogBossSmoke.fists(r).isEmpty())clearFists(r,peer);
            check(b.coopPhase()==phase,"actual desired native phase");
        }
        static void assemble(CoopGeneratedRun r,int phase,boolean stronger){
            CoopYogBossSmoke.descendFromCheckpoint(r,stronger?com.shatteredpixel.shatteredpixeldungeon.Challenges.STRONGER_BOSSES:0);
            CoopYogBossSmoke.enter(r);CoopYogBossSmoke.aim(r);
            progress(r,r.party.heroes()[1],phase,phase>1&&phase<5);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa b=boss(r);
            CoopDwarfKingRecoverySmoke.waitFor(r,()->b.coopBeamWarningCells().length>0,"actual committed native Yog ray");
            check(Dungeon.depth==25&&r.floor.locked&&floor(r).coopOrdinaryYogArena()
                    &&b.coopShielded()==(phase>1&&phase<5),"exact ordinary sealed Yog phase");
        }
        static int safe(CoopGeneratedRun r,Hero h,boolean near){
            int selected=-1;float best=near?Float.POSITIVE_INFINITY:Float.NEGATIVE_INFINITY;
            int origin=near?r.floor.exit()+r.floor.width()*3:boss(r).pos;
            for(int c=0;c<r.floor.length();c++)if(r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.solid[c]&&!r.floor.pit[c]
                    &&r.floor.traps.get(c)==null&&r.floor.plants.get(c)==null&&r.floor.heaps.get(c)==null&&r.floor.getTransition(c)==null
                    &&(Actor.findChar(c)==null||Actor.findChar(c)==h)){
                float d=r.floor.trueDistance(c,origin);if(near?d<best:d>best){selected=c;best=d;}
            }
            check(selected>=0,"native legal death position");return selected;
        }
        static int down(CoopGeneratedRun r,int seat,boolean twin,boolean near){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            CoopFirstShopSmoke.moveFixture(r,h,safe(r,h,near));CoopFirstShopSmoke.moveFixture(r,peer,safe(r,peer,false));
            check(new Ankh().collect(h.belongings.backpack)&&new Ankh().collect(peer.belongings.backpack),"actual two physical native Ankhs");
            r.party.enableDiagnosticUnblessed();int at=h.pos;
            UnblessedSmoke.die(h);if(twin)UnblessedSmoke.die(peer);r.party.refreshVision();
            check(r.party.ankhOfferToken(seat)>0&&floor(r).coopOrdinaryYogArena()&&r.party.life(seat)==CoopParty.Life.DOWNED,
                    "actual ordinary sealed Yog private offer");return at;
        }
        public static int fixture(CoopGeneratedRun r,int seat,boolean twin){
            assemble(r,2,false);return down(r,seat,twin,false);
        }
        static int[] warnings(CoopGeneratedRun r){
            java.util.BitSet cells=new java.util.BitSet(r.floor.length());
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs){
                int[] listed;
                if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa)
                    listed=((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa)m).coopBeamWarningCells();
                else if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa.YogEye)
                    listed=((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa.YogEye)m).coopWarningCells();
                else if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa.YogRipper)
                    listed=new int[]{((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa.YogRipper)m).coopWarningCell()};
                else continue;
                for(int c:listed)if(c>=0&&c<r.floor.length())cells.set(c);
            }
            return cells.stream().toArray();
        }
        static void direct(CoopGeneratedRun r,int seat,int phase){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];Level level=r.floor;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa b=boss(r);
            int death=h.pos,other=peer.pos,hp=peer.HP,id=b.id(),bossHP=b.HP,bossPos=b.pos,aim=b.coopAimTargetId(),used=Statistics.ankhsUsed;
            int view=level.viewDistance,allyView=peer.viewDistance,fists=CoopYogBossSmoke.fists(r).size();
            boolean shield=b.coopShielded();float now=Actor.absoluteTime(),debt=b.cooldown();
            int[] map=level.map.clone(),warning=warnings(r);
            check(phase==0?warning.length==0:warning.length>0,"actual native phase warning state");
            java.util.IdentityHashMap<Actor,Float> agents=new java.util.IdentityHashMap<>();
            java.util.IdentityHashMap<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob,int[]> mobs=new java.util.IdentityHashMap<>();
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:level.mobs){
                agents.put(m,m.cooldown());mobs.put(m,new int[]{m.HP,m.pos});
                for(Buff buff:m.buffs())agents.put(buff,buff.cooldown());
            }
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor lock=UnblessedArenaSmoke.lock(h),ally=UnblessedArenaSmoke.lock(peer);
            float own=UnblessedArenaSmoke.allowance(lock),budget=UnblessedArenaSmoke.allowance(ally);
            UnblessedSmoke.confirm(r,seat,false);UnblessedSmoke.revived(r,seat,death,other,used,false);
            check(r.floor==level&&Dungeon.level==level&&level.locked&&java.util.Arrays.equals(map,level.map)&&b.coopPhase()==phase
                    &&Actor.findById(id)==b&&b.HP==bossHP&&b.pos==bossPos&&b.cooldown()==debt&&Actor.absoluteTime()==now
                    &&b.coopShielded()==shield&&b.coopAimTargetId()==aim&&CoopYogBossSmoke.fists(r).size()==fists
                    &&peer.HP==hp&&peer.pos==other&&level.viewDistance==view&&peer.viewDistance==allyView
                    &&h.viewDistance==view&&UnblessedArenaSmoke.lock(h)==lock&&UnblessedArenaSmoke.lock(peer)==ally
                    &&UnblessedArenaSmoke.allowance(lock)==Math.min(own,budget)&&UnblessedArenaSmoke.allowance(ally)==budget,
                    "native Yog exact phase, fist shield, committed aim, fog, map, clocks and peer unchanged");
            for(java.util.Map.Entry<Actor,Float> e:agents.entrySet())check(e.getKey().cooldown()==e.getValue()
                    &&(e.getKey() instanceof Buff||Actor.findById(e.getKey().id())==e.getKey()),"actual native actor debt untouched");
            for(java.util.Map.Entry<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob,int[]> e:mobs.entrySet())
                check(e.getKey().HP==e.getValue()[0]&&e.getKey().pos==e.getValue()[1],"actual fist/summon HP and cell unchanged");
            check(java.util.Arrays.equals(warning,warnings(r)),"actual ray/leap and other warnings retained");
            for(int c:warning)check(h.pos!=c,"native committed hazard excluded from landing");
            if(phase>0)CoopYogBossSmoke.hud(r,b);r.checkpoint();
        }
        static int minionWarningCellCount(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m){
            if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa.YogEye)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa.YogEye)m).coopWarningCells().length;
            if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa.YogRipper)
                return ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa.YogRipper)m).coopWarningCell()>=0?1:0;
            return 0;
        }
        static int minionTarget(CoopGeneratedRun r,Hero h,com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m){
            for(int c=0;c<r.floor.length();c++)if(r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.solid[c]&&!r.floor.pit[c]
                    &&r.floor.distance(c,m.pos)>=3&&r.floor.distance(c,m.pos)<=5&&(Actor.findChar(c)==null||Actor.findChar(c)==h)
                    &&r.floor.getTransition(c)==null&&new com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica(m.pos,c,
                    com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica.PROJECTILE).collisionPos==c)return c;
            return -1;
        }
        static void assembleEye(CoopGeneratedRun r){
            // D24's accelerated fixture has zero recorded spawners: let
            // the actual generated native D24 spawner act, keep it alive
            // on its retained floor, and descend using the real team vote.
            check(Dungeon.depth==24,"actual generated D24 before Eye fixture");
            Level previous=r.floor;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonSpawner found=null;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:previous.mobs)
                if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonSpawner){found=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonSpawner)m;break;}
            check(found!=null&&Actor.findById(found.id())==found,"actual native D24 DemonSpawner retained");
            final com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonSpawner spawner=found;
            for(Hero h:r.party.heroes())h.HP=h.HT=2000;
            for(int i=0;!spawner.spawnRecorded;i++){check(i<500,"actual generated spawner first actor turn");CoopTenguSmoke.next(r);}
            check(Statistics.spawnersAlive>0&&spawner.isAlive(),"native spawner counted itself");
            // Ordinary fixture-assisted route removes unrelated threats,
            // not the actual living spawner that supplies Yog's Eye.
            com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition stair=CoopTransitionSmoke.stair(previous,DOWN);
            CoopTransitionSmoke.place(r,stair);
            for(int i=0;i<500;i++){
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:previous.mobs.toArray(new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob[0]))
                    if(m!=spawner&&m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                r.party.refreshVision();
                if(r.party.inputs().mode()==com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Mode.EXPLORATION)break;
                check(i<499,"native team can leave with distant living spawner");CoopTenguSmoke.next(r);
            }
            Dungeon.challenges|=com.shatteredpixel.shatteredpixeldungeon.Challenges.STRONGER_BOSSES;
            CoopFirstShopSmoke.descend(r);
            check(Dungeon.depth==25&&previous.mobs.contains(spawner)&&spawner.isAlive()&&Statistics.spawnersAlive>0,
                    "real retained spawner across native stair");
            CoopYogBossSmoke.enter(r);CoopYogBossSmoke.aim(r);progress(r,r.party.heroes()[1],2,true);
        }
        static void minionWarning(CoopGeneratedRun r,int seat,boolean eye){
            if(eye)assembleEye(r);else assemble(r,2,true);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob selected=null;
            // One original summon cycle may contain six classes, and the
            // native shielded phase adds up to 22 Yog turns between summons.
            // Count original boss turns rather than unrelated Buff/hero actor
            // events. Keep a separate finite scheduler-stall watchdog.
            int yogTurns=0;
            for(int i=0;selected==null;i++){
                check(i<16000&&yogTurns<=160,"actual native Yog generated warning-capable minion; boss turns="+yogTurns+" events="+i);
                if(r.driver.due()==boss(r))yogTurns++;
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                    if(eye?m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa.YogEye:
                            m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa.YogRipper){selected=m;break;}
                if(selected==null){h.HP=h.HT=peer.HP=peer.HT=2000;CoopTenguSmoke.next(r);}
            }
            check(Actor.findById(selected.id())==selected,"actual generated registered native minion");
            CoopFirstShopSmoke.moveFixture(r,peer,CoopYogBossSmoke.far(r,selected.pos));
            for(int i=0;minionWarningCellCount(selected)==0;i++){
                check(i<800,"actual native minion warning, never fabricating targeting fields");
                if(i%8==0){
                    int c=minionTarget(r,h,selected);
                    if(c>=0)CoopFirstShopSmoke.moveFixture(r,h,c);
                    h.HP=h.HT=peer.HP=peer.HT=2000;
                }
                CoopTenguSmoke.next(r);
            }
            down(r,seat,true,false);
            check(minionWarningCellCount(selected)>0,"actual generated minion warning survives native downing boundary");
            direct(r,seat,boss(r).coopPhase());
        }
        static Item firstMarker(CoopGeneratedRun r,int seat){
            assemble(r,1,false);int death=down(r,seat,false,true);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];int other=peer.pos,used=Statistics.ankhsUsed;
            UnblessedSmoke.confirm(r,seat,false);UnblessedSmoke.waitThrough(r,seat);
            UnblessedSmoke.revived(r,seat,death,other,used,false);h.HP=h.HT=peer.HP=peer.HT=500;
            UnblessedCustodySmoke.seq(r);return UnblessedPrisonSmoke.ownedPack(r,h);
        }
        static void checkMarker(CoopGeneratedRun r,int seat,Item pack,int at,boolean lost){
            Hero h=r.party.heroes()[seat];com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack marker=
                    (com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack)pack;
            check(pack!=null&&UnblessedPrisonSmoke.ownedPack(r,h)==pack&&UnblessedCustodySmoke.cell(r.floor,pack)==at
                    &&r.floor.passable[at]&&!r.floor.pit[at]&&r.floor.traps.get(at)==null&&r.floor.plants.get(at)==null&&r.floor.getTransition(at)==null
                    &&(lost||marker.canRecoverForCoop(h,at))&&!marker.canRecoverForCoop(r.party.heroes()[1-seat],at),
                    "same actual uniquely owned native Yog arena marker");
            r.checkpoint();
        }
        static void finishBattle(CoopGeneratedRun r,Hero peer){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa b=boss(r);
            progress(r,peer,5,false);check(!b.coopShielded(),"actual last native fist removed");
            hit(r,peer);
            check(!r.floor.locked&&floor(r).coopOrdinaryYogArena()&&Actor.findById(b.id())==null
                    &&CoopTenguSmoke.countAsh(r)==1&&UnblessedArenaSmoke.lock(r.party.heroes()[0])==null
                    &&UnblessedArenaSmoke.lock(r.party.heroes()[1])==null,"native final death and one original boss ash");
        }
        static void accessibleNpc(CoopGeneratedRun r,int... markers){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob npc=null;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.GreatImp)npc=m;
            check(npc!=null&&Actor.findById(npc.id())==npc,"actual original GreatImp after victory");
            for(int cell:markers)check(npc.pos!=cell&&Actor.findChar(cell)!=npc,"actual native NPC does not stand on physical owner marker");
            for(Heap heap:r.floor.heaps.valueList())for(Item item:heap.items)
                if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.quest.SoulEmberSeal
                        ||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.ScrollOfSublimation)
                    check(npc.pos!=heap.pos,"native GreatImp cannot obstruct actual boss reward");
        }
        private static final com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type UP=
                com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_ENTRANCE,
                DOWN=com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT;
        static void terminal(CoopGeneratedRun r,int seat,Item pack,int at,boolean lost,boolean ascent){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];Level old=r.floor;
            checkMarker(r,seat,pack,at,lost);accessibleNpc(r,at);
            UnblessedCustodySmoke.travel(r,DOWN);
            check(Dungeon.depth==26&&UnblessedCustodySmoke.cell(old,pack)==at,"actual final floor preserves original D25 marker");
            Item amulet=UnblessedTerminalSmoke.amulet(r);int cell=UnblessedCustodySmoke.cell(r.floor,amulet);
            CoopFirstShopSmoke.moveFixture(r,peer,cell);
            if(!lost){
                check(!r.party.availableAmulet(peer,amulet)&&!r.party.availableAmulet(h,amulet)&&!r.party.canVoteFinish(1-seat),
                        "actual living owner's retained D25 pack blocks irreversible unique Amulet");
                UnblessedCustodySmoke.travel(r,UP);check(r.floor==old,"actual D25 return through original stairs");
                checkMarker(r,seat,pack,at,false);UnblessedCustodySmoke.take(r,seat,at);
                UnblessedCustodySmoke.travel(r,DOWN);check(UnblessedTerminalSmoke.amulet(r)==amulet,"exact same native Amulet after recovery");
            }
            UnblessedTerminalSmoke.collect(r,peer,amulet);
            if(ascent){
                UnblessedCustodySmoke.travel(r,UP);
                com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition stair=CoopAscentSmoke.ready(r,UP);
                check(r.party.canVoteAscent(1-seat,stair.cell())&&!r.party.canVoteAscent(seat,stair.cell()),"only survivor can start actual ascent");
                CoopTransitionSmoke.submit(r,1-seat,Kind.START_ASCENT,stair.cell());
                check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&r.party.ascending()&&Dungeon.depth==24
                        &&UnblessedCustodySmoke.cell(old,pack)==at,"native ascent begins, exact old spectator marker retained");
                while(Dungeon.depth>1){peer.HP=peer.HT=2000;UnblessedCustodySmoke.travel(r,UP);}
                com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition exit=CoopAscentSmoke.ready(r,
                        com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.SURFACE);
                CoopTransitionSmoke.submit(r,1-seat,Kind.TRANSITION,exit.cell());
                check(r.driver.advanceOne()==CoopFloorDriver.Result.VICTORY&&r.party.victoryDepth()==1,"actual native surviving ascent to surface");
            }else{
                check(r.party.canVoteFinish(1-seat),"actual finish capability");
                CoopTransitionSmoke.submit(r,1-seat,Kind.FINISH_RUN,-1);
                if(!lost){check(!r.party.votedFinish(),"both live consents required");CoopTransitionSmoke.submit(r,seat,Kind.FINISH_RUN,-1);}
                for(int i=0;!r.party.won();i++){check(i<100,"actual terminal commit");r.driver.advanceOne();}
                check(r.party.victoryDepth()==26&&!r.party.ascending(),"actual ordinary terminal completion");
            }
            check(r.party.won()&&Statistics.gameWon&&r.party.amuletHolder()==1-seat&&r.driver.due()==null
                    &&(lost?UnblessedCustodySmoke.cell(old,pack)==at&&h.belongings.lostInventory():
                    UnblessedCustodySmoke.cell(old,pack)<0&&!h.belongings.lostInventory())
                    &&CoopEndgameSmoke.amuletCount(r)==1,"actual unique terminal reward and no orphan inventory lock");
            r.checkpoint();
        }
        static void victory(CoopGeneratedRun r,int seat,Item pack,int at,boolean terminal){
            Hero peer=r.party.heroes()[1-seat];checkMarker(r,seat,pack,at,false);
            if(boss(r).coopPhase()<=2)progress(r,peer,2,true);checkMarker(r,seat,pack,at,false);
            if(boss(r).coopPhase()<=3)progress(r,peer,3,true);checkMarker(r,seat,pack,at,false);
            if(boss(r).coopPhase()<=4)progress(r,peer,4,true);checkMarker(r,seat,pack,at,false);
            finishBattle(r,peer);checkMarker(r,seat,pack,at,false);
            if(terminal)terminal(r,seat,pack,at,false,false);
            else{accessibleNpc(r,at);UnblessedCustodySmoke.take(r,seat,at);}
        }
        static void pendingVictory(CoopGeneratedRun r,int seat,java.nio.file.Path write)throws Exception{
            assemble(r,5,false);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int death=down(r,seat,false,false),used=Statistics.ankhsUsed,token=r.party.ankhOfferToken(seat);
            finishBattle(r,peer);
            check(r.party.life(seat)==CoopParty.Life.DOWNED&&h.pos==death&&r.party.ankhOfferToken(seat)==token
                    &&Statistics.ankhsUsed==used&&AnkhSmoke.get(h,false)!=null,"actual Yog death leaves exact unconsumed reservation");
            if(write!=null)try(CoopRoomStore store=new CoopRoomStore(write)){store.write(r.checkpoint());}
            else finishPending(r,seat);
        }
        static void finishPending(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];int death=h.pos,other=peer.pos,used=Statistics.ankhsUsed;
            check(!r.floor.locked&&floor(r).coopOrdinaryYogArena()&&r.party.life(seat)==CoopParty.Life.DOWNED
                    &&r.party.ankhOfferToken(seat)>0,"actual won D25 private pending offer");
            UnblessedSmoke.confirm(r,seat,false);UnblessedSmoke.waitThrough(r,seat);
            UnblessedSmoke.revived(r,seat,death,other,used,false);UnblessedCustodySmoke.seq(r);
            Item pack=UnblessedPrisonSmoke.ownedPack(r,h);checkMarker(r,seat,pack,death,false);accessibleNpc(r,death);
            UnblessedCustodySmoke.take(r,seat,death);
        }
        static void twoMarkers(CoopGeneratedRun r,int seat){
            fixture(r,seat,true);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];int used=Statistics.ankhsUsed;
            UnblessedSmoke.confirm(r,seat,false);Item first=UnblessedPrisonSmoke.ownedPack(r,h);
            UnblessedSmoke.confirm(r,1-seat,false);UnblessedSmoke.waitThrough(r,1-seat);
            Item second=UnblessedPrisonSmoke.ownedPack(r,peer);int a=UnblessedCustodySmoke.cell(r.floor,first),b=UnblessedCustodySmoke.cell(r.floor,second);
            check(first!=second&&a!=b&&Statistics.ankhsUsed==used+2&&r.party.bothActive(),"actual independent native packs");
            h.HP=h.HT=peer.HP=peer.HT=500;UnblessedCustodySmoke.seq(r);
            checkMarker(r,seat,first,a,false);checkMarker(r,1-seat,second,b,false);
            finishBattle(r,peer);checkMarker(r,seat,first,a,false);checkMarker(r,1-seat,second,b,false);accessibleNpc(r,a,b);
            UnblessedCustodySmoke.pickupMarker(r,seat,a);
            check(!h.belongings.lostInventory()&&peer.belongings.lostInventory()&&UnblessedPrisonSmoke.ownedPack(r,peer)==second,
                    "first terminal arena pickup never releases peer");
            UnblessedCustodySmoke.pickupMarker(r,1-seat,b);check(!peer.belongings.lostInventory(),"both actual owner recoveries");
        }
        static void lostOwner(CoopGeneratedRun r,int seat,boolean ascent){
            Item pack=firstMarker(r,seat);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int at=UnblessedCustodySmoke.cell(r.floor,pack),used=Statistics.ankhsUsed;
            UnblessedSmoke.die(h);UnblessedSmoke.waitThrough(r,seat);UnblessedCustodySmoke.seq(r);
            check(r.party.life(seat)==CoopParty.Life.LOST&&h.belongings.lostInventory()&&Statistics.ankhsUsed==used,
                    "actual repeat death with outstanding native marker no duplicated offer");
            finishBattle(r,peer);terminal(r,seat,pack,at,true,ascent);
        }
        static void finalFloor(CoopGeneratedRun r,int seat,boolean lost,java.nio.file.Path write)throws Exception{
            assemble(r,1,false);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];finishBattle(r,peer);
            UnblessedCustodySmoke.travel(r,DOWN);
            Item amulet=UnblessedTerminalSmoke.amulet(r);int death=UnblessedCustodySmoke.cell(r.floor,amulet);
            check(Dungeon.depth==26&&death==com.shatteredpixel.shatteredpixeldungeon.levels.LastLevel.AMULET_POS,
                    "actual native final map unique Amulet");
            CoopFirstShopSmoke.moveFixture(r,h,death);int nearby=-1;
            for(int c=0;c<r.floor.length();c++)if(r.floor.insideMap(c)&&r.floor.adjacent(c,death)&&r.floor.passable[c]
                    &&!r.floor.solid[c]&&!r.floor.pit[c]&&Actor.findChar(c)==null){nearby=c;break;}
            check(nearby>=0,"actual native Amulet arrival adjacent");CoopFirstShopSmoke.moveFixture(r,peer,nearby);
            check(new Ankh().collect(h.belongings.backpack)&&new Ankh().collect(peer.belongings.backpack),"actual two final-floor Ankhs");
            r.party.enableDiagnosticUnblessed();
            UnblessedSmoke.die(h);r.party.refreshVision();
            check(r.party.ankhOfferToken(seat)>0&&!r.party.availableAmulet(peer,amulet)&&r.party.amuletHolder()==-1,
                    "native final-floor pending choice blocks irreversible Amulet pickup");
            for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(1-seat).visibleHeaps)
                if(heap.cell==death)check(heap.pickupSlotMask==0,"actual no premature Amulet capability");
            if(write!=null)try(CoopRoomStore store=new CoopRoomStore(write)){store.write(r.checkpoint());}
            else finishFinalFloor(r,seat,lost);
        }
        static void finishFinalFloor(CoopGeneratedRun r,int seat,boolean lost){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];Item amulet=UnblessedTerminalSmoke.amulet(r);
            int death=h.pos,used=Statistics.ankhsUsed,other=peer.pos;
            check(Dungeon.depth==26&&death==com.shatteredpixel.shatteredpixeldungeon.levels.LastLevel.AMULET_POS
                    &&r.party.life(seat)==CoopParty.Life.DOWNED&&r.party.ankhOfferToken(seat)>0
                    &&!r.party.availableAmulet(peer,amulet)&&r.party.amuletHolder()==-1,"native final-floor private reserved decision after restore");
            UnblessedSmoke.confirm(r,seat,false);UnblessedSmoke.waitThrough(r,seat);
            check(r.party.life(seat)==CoopParty.Life.ACTIVE&&h.HP==h.HT&&h.pos!=death&&peer.pos==other
                    &&Statistics.ankhsUsed==used+1&&AnkhSmoke.get(h,false)==null&&AnkhSmoke.get(peer,false)!=null
                    &&h.belongings.lostInventory()&&r.driver.journal().snapshot(seat).inventory.size()==2
                    &&!r.party.availableAmulet(peer,amulet),"actual final native owner resurrection consumes only own physical Ankh");
            Item pack=UnblessedPrisonSmoke.ownedPack(r,h);int at=UnblessedCustodySmoke.cell(r.floor,pack);
            check(at!=death&&r.floor.distance(at,death)==1&&UnblessedTerminalSmoke.amulet(r)==amulet
                    &&r.floor.heaps.get(death).peek()==amulet,"actual death directly on Amulet keeps unique item unobstructed and nearest physical owner marker");
            UnblessedCustodySmoke.seq(r);checkMarker(r,seat,pack,at,false);
            if(lost){
                UnblessedSmoke.die(h);UnblessedSmoke.waitThrough(r,seat);UnblessedCustodySmoke.seq(r);
                check(r.party.life(seat)==CoopParty.Life.LOST&&r.party.availableAmulet(peer,amulet),"actual LOST final-floor owner cannot veto surviving Amulet");
            }else UnblessedCustodySmoke.take(r,seat,at);
            UnblessedTerminalSmoke.collect(r,peer,amulet);
            CoopTransitionSmoke.submit(r,1-seat,Kind.FINISH_RUN,-1);
            if(!lost){check(!r.party.votedFinish(),"both active final consent");CoopTransitionSmoke.submit(r,seat,Kind.FINISH_RUN,-1);}
            for(int i=0;!r.party.won();i++){check(i<100,"native final commit after last-floor revival");r.driver.advanceOne();}
            check(r.party.won()&&Statistics.gameWon&&r.party.amuletHolder()==1-seat&&CoopEndgameSmoke.amuletCount(r)==1
                    &&(lost?UnblessedCustodySmoke.cell(r.floor,pack)==at&&h.belongings.lostInventory():
                        UnblessedCustodySmoke.cell(r.floor,pack)<0&&!h.belongings.lostInventory()),"actual terminal owner custody and unique reward");
            r.checkpoint();
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-unblessed-halls-"),"0.3.2fix1",1006);
            if(mode.startsWith("read")){
                try(CoopGeneratedRun r=CoopYogBossSmoke.restore(Paths.get(args[2]))){
                    if("read-final".equals(mode))finishFinalFloor(r,seat,false);
                    else if("read-terminal".equals(mode)){
                        Hero h=r.party.heroes()[seat];
                        check(r.party.won()&&Statistics.gameWon&&r.party.victoryDepth()==26&&r.party.amuletHolder()==1-seat
                                &&r.party.life(seat)==CoopParty.Life.LOST&&h.belongings.lostInventory()
                                &&r.driver.due()==null&&CoopEndgameSmoke.amuletCount(r)==1,
                                "fresh JVM terminal state validates actual retained D25 spectator marker");
                        r.checkpoint();
                    }else if("read-pending".equals(mode))finishPending(r,seat);
                    else if("read-pack".equals(mode)){
                        Item pack=UnblessedPrisonSmoke.ownedPack(r,r.party.heroes()[seat]);victory(r,seat,pack,UnblessedCustodySmoke.cell(r.floor,pack),true);
                    }else direct(r,seat,boss(r).coopPhase());
                }
            }else try(CoopGeneratedRun r=CoopYogBossSmoke.restore(Paths.get(args[2]))){
                if("direct0".equals(mode)){
                    CoopYogBossSmoke.descendFromCheckpoint(r,0);CoopYogBossSmoke.enter(r);
                    check(boss(r).coopPhase()==0&&boss(r).coopShielded(),"actual registered before-notice native Yog");
                    down(r,seat,true,false);direct(r,seat,0);
                }else if("pending".equals(mode)||"write-pending".equals(mode))pendingVictory(r,seat,"write-pending".equals(mode)?Paths.get(args[3]):null);
                else if("final-active".equals(mode)||"final-lost".equals(mode)||"write-final".equals(mode))finalFloor(r,seat,"final-lost".equals(mode),"write-final".equals(mode)?Paths.get(args[3]):null);
                else if("eye-warning".equals(mode)||"ripper-warning".equals(mode)){
                    // Explicit isolated reproducibility of a real original
                    // shuffled summon cycle; no monster or warning injection.
                    if(args.length>3)com.watabou.utils.Random.restoreCoopBase((Long.parseLong(args[3])^0x5DEECE66DL)&((1L<<48)-1));
                    minionWarning(r,seat,"eye-warning".equals(mode));
                }
                else if("two-markers".equals(mode))twoMarkers(r,seat);
                else if("lost-finish".equals(mode)||"lost-ascent".equals(mode)||"write-terminal".equals(mode)){
                    lostOwner(r,seat,"lost-ascent".equals(mode));
                    if("write-terminal".equals(mode))try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
                }
                else if("victory".equals(mode)||"recover-finish".equals(mode)||"write-pack".equals(mode)){
                    Item pack=firstMarker(r,seat);int at=UnblessedCustodySmoke.cell(r.floor,pack);
                    if("write-pack".equals(mode)){
                        progress(r,r.party.heroes()[1-seat],3,true);checkMarker(r,seat,pack,at,false);
                        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
                    }else victory(r,seat,pack,at,"recover-finish".equals(mode));
                }else{
                    int phase=mode.endsWith("1")?1:mode.endsWith("2")?2:mode.endsWith("3")?3:mode.endsWith("4")?4:5;
                    assemble(r,phase,mode.startsWith("strong"));down(r,seat,true,false);
                    if(mode.startsWith("write"))try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
                    else direct(r,seat,phase);
                }
            }
            System.out.println("PASS actual ordinary sealed final Yog unblessed seat="+seat+" "+mode);
        }
    }

    /** The D15 optional return trial remains fenced while its hazards and
     * two-player arrival/confirmation have not been ported. Reach its actual
     * native NPC after collecting the real Amulet, rather than testing a
     * generated mock challenge or replacing the ordinary boss. */
    public static final class ReturnBlacksmithGuardSmoke {
        static final com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type UP=
                com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_ENTRANCE,
                DOWN=com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT;
        static void reach(CoopGeneratedRun r,int holder){
            UnblessedHallsSmoke.assemble(r,1,false);
            Hero h=r.party.heroes()[holder],peer=r.party.heroes()[1-holder];
            UnblessedHallsSmoke.finishBattle(r,h);
            UnblessedCustodySmoke.travel(r,DOWN);
            UnblessedTerminalSmoke.collect(r,h,UnblessedTerminalSmoke.amulet(r));
            UnblessedCustodySmoke.travel(r,UP);
            com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition t=CoopAscentSmoke.ready(r,UP);
            check(r.party.canVoteAscent(holder,t.cell())&&r.party.canVoteAscent(1-holder,t.cell()),"both actual ascent consents");
            CoopTransitionSmoke.submit(r,holder,Kind.START_ASCENT,t.cell());
            check(r.party.votedTransition()==null,"only one ascent vote cannot transition");
            CoopTransitionSmoke.submit(r,1-holder,Kind.START_ASCENT,t.cell());
            check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==24&&r.party.ascending(),
                    "real native shared ascent");
            while(Dungeon.depth>15){
                h.HP=h.HT=2000;peer.HP=peer.HT=2000;
                UnblessedCustodySmoke.travel(r,UP);
            }
        }
        static void blocked(CoopGeneratedRun r,int holder){
            Hero h=r.party.heroes()[holder],peer=r.party.heroes()[1-holder];
            com.shatteredpixel.shatteredpixeldungeon.items.Amulet amulet=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.Amulet.class);
            com.shatteredpixel.shatteredpixeldungeon.levels.returnboss.BlacksmithEncounter encounter=
                    com.shatteredpixel.shatteredpixeldungeon.levels.returnboss.BlacksmithEncounter.current();
            check(Dungeon.depth==15&&Dungeon.branch==0&&r.party.ascending()&&r.party.bothActive()
                    &&encounter!=null&&encounter.arena().ordinaryBossDefeated()
                    &&encounter.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.returnboss.BlacksmithEncounter.AVAILABLE
                    &&!r.floor.locked&&amulet!=null&&r.party.amuletHolder()==holder&&CoopEndgameSmoke.amuletCount(r)==1,
                    "actual ordinary D15 victory and eligible native return scenario");
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ReturnBlacksmith smith=null;
            for(int i=0;smith==null;i++){
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                    if(m.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ReturnBlacksmith.class){
                        check(smith==null,"one original ReturnBlacksmith");smith=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ReturnBlacksmith)m;
                    }
                if(smith==null){check(i<100,"native delayed NPC arrival");CoopTenguSmoke.next(r);}
            }
            final com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ReturnBlacksmith npc=smith;
            check(Actor.findById(npc.id())==npc,"actual registered original NPC");
            CoopFirstShopSmoke.moveFixture(r,h,CoopTransitionSmoke.adjacent(r.floor,npc.pos));
            CoopFirstShopSmoke.moveFixture(r,peer,CoopTransitionSmoke.adjacent(r.floor,npc.pos));
            int[] terrain=r.floor.map.clone();int hp=h.pos,pp=peer.pos,np=npc.pos,mobs=r.floor.mobs.size();
            CoopDM300Smoke.event(r,()->{
                long hs=h.actionSpendCount(),ps=peer.actionSpendCount();
                float ht=h.cooldown(),pt=peer.cooldown();
                check(npc.interact(h)&&npc.interact(peer),"both native interaction entries safely consume no solo UI");
                check(!encounter.tryStart(h)&&!encounter.tryStart(peer),"authority refuses direct return challenge start even with physical Amulet");
                check(h.actionSpendCount()==hs&&peer.actionSpendCount()==ps&&h.cooldown()==ht&&peer.cooldown()==pt,
                        "both seats retain native time with rejected challenge");
            });
            check(!r.party.canUtility(h,Kind.INTERACT_BOSS,npc.pos)&&!r.party.canUtility(peer,Kind.INTERACT_BOSS,npc.pos),
                    "no cooperative return challenge capability on either seat");
            UnblessedCustodySmoke.seq(r);
            CoopEquipmentSmoke.act(r,h,Kind.INTERACT_BOSS,npc.pos,0,false);
            CoopEquipmentSmoke.act(r,peer,Kind.INTERACT_BOSS,npc.pos,0,false);
            check(java.util.Arrays.equals(terrain,r.floor.map)&&!r.floor.locked&&!encounter.active()&&encounter.id()==0
                    &&encounter.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.returnboss.BlacksmithEncounter.AVAILABLE
                    &&encounter.participants().isEmpty()&&r.floor.mobs.size()==mobs
                    &&h.pos==hp&&peer.pos==pp&&npc.pos==np&&Actor.findById(npc.id())==npc
                    &&h.belongings.contains(amulet)&&r.party.amuletHolder()==holder&&CoopEndgameSmoke.amuletCount(r)==1,
                    "rejected challenge never alters native floor, actors, participant state or unique Amulet");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-return-blacksmith-guard-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopYogBossSmoke.restore(Paths.get(args[2]))){
                if("write".equals(mode)){
                    reach(r,seat);blocked(r,seat);
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
                }else{
                    blocked(r,seat);
                    UnblessedCustodySmoke.travel(r,UP);
                    check(Dungeon.depth==14&&r.party.ascending()&&r.party.bothActive()&&r.party.amuletHolder()==seat
                            &&!r.floor.locked&&CoopEndgameSmoke.amuletCount(r)==1,
                            "ordinary ascent remains usable after refusing optional return trial");
                    r.checkpoint();
                }
            }
            System.out.println("PASS actual native ReturnBlacksmith cooperative guard seat="+seat+" "+mode);
        }
    }

    /** The original return merchant curse is a native periodic Buff.
     * Diagnose its actual authority scheduling on the real ascended D20
     * floor without admitting the still-unported return merchant boss. */
    public static final class GoldCurseSmoke {
        static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper.GoldCurse curse(Hero h){
            return h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper.GoldCurse.class);
        }
        static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper.GoldCurse attach(Hero h,float debt){
            check(curse(h)==null,"native curse is not stacked");
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper.GoldCurse c=
                    Buff.affect(h,com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper.GoldCurse.class);
            check(c!=null&&c.target==h&&c.revivePersists&&Actor.findById(c.id())==c,"registered native owner curse actor");
            Actor.rebaseCoopActor(c,debt); // diagnostic staggered native phases, never a production clock change
            return c;
        }
        static void guard(CoopGeneratedRun r,int seat,boolean halls){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob npc=null;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:r.floor.mobs){
                if(halls?mob.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.GreatImp.class
                        :mob.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ShopBoss.class){
                    check(npc==null,"one original return NPC");npc=mob;
                }
            }
            final com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob smith=npc;
            check(smith!=null&&Actor.findById(smith.id())==smith&&!r.floor.locked&&h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.Amulet.class)!=null,
                    "native eligible return guard fixture");
            CoopFirstShopSmoke.moveFixture(r,h,CoopTransitionSmoke.adjacent(r.floor,smith.pos));
            CoopFirstShopSmoke.moveFixture(r,peer,CoopTransitionSmoke.adjacent(r.floor,smith.pos));
            int[] map=r.floor.map.clone();int n=r.floor.mobs.size(),at=h.pos,other=peer.pos;
            CoopDM300Smoke.event(r,()->{
                check(smith.interact(h)&&smith.interact(peer),"both native optional NPC interactions safely rejected");
                r.floor.reseal(); // direct native backstop, not a cooperative ability
            });
            check(!r.floor.locked&&java.util.Arrays.equals(map,r.floor.map)&&r.floor.mobs.size()==n
                    &&Actor.findById(smith.id())==smith&&h.pos==at&&peer.pos==other
                    &&curse(h)==null&&curse(peer)==null&&CoopEndgameSmoke.amuletCount(r)==1,
                    "optional return challenge cannot reseal or teleport one cooperative seat");
        }
        static void reachCity(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            UnblessedHallsSmoke.assemble(r,1,false);UnblessedHallsSmoke.finishBattle(r,h);
            UnblessedCustodySmoke.travel(r,ReturnBlacksmithGuardSmoke.DOWN);
            UnblessedTerminalSmoke.collect(r,h,UnblessedTerminalSmoke.amulet(r));
            UnblessedCustodySmoke.travel(r,ReturnBlacksmithGuardSmoke.UP);guard(r,seat,true);
            com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition t=CoopAscentSmoke.ready(r,ReturnBlacksmithGuardSmoke.UP);
            check(r.party.canVoteAscent(seat,t.cell())&&r.party.canVoteAscent(1-seat,t.cell()),"both actual ascent consents");
            CoopTransitionSmoke.submit(r,seat,Kind.START_ASCENT,t.cell());
            CoopTransitionSmoke.submit(r,1-seat,Kind.START_ASCENT,t.cell());
            check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&r.party.ascending()&&Dungeon.depth==24,"actual native ascent");
            while(Dungeon.depth>20){
                h.HP=h.HT=2000;peer.HP=peer.HT=2000;
                UnblessedCustodySmoke.travel(r,ReturnBlacksmithGuardSmoke.UP);
            }
            check(Dungeon.depth==20&&r.party.ascending()&&r.party.bothActive()&&r.party.amuletHolder()==seat,"actual ascended native merchant floor");
            guard(r,seat,false);CoopTransitionSmoke.clearThreats(r);
            h.HP=h.HT=peer.HP=peer.HT=2000;
        }
        static void waitDue(CoopGeneratedRun r,Actor c){
            for(int i=0;r.driver.due()!=c;i++){
                check(i<1000,"actual next native curse actor");CoopTenguSmoke.next(r);
            }
        }
        static void tick(CoopGeneratedRun r,Actor c,int goldDelta,int selfDamage,int peerDamage,int seat){
            waitDue(r,c);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int gold=Dungeon.gold,hp=h.HP+h.shielding(),pp=p.HP+p.shielding();
            float time=Actor.absoluteTime()+c.cooldown();
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&Math.abs(Actor.absoluteTime()-time)<.001f
                    &&Math.abs(c.cooldown()-1f)<.001f,"actual one native curse actor tick");
            check(Dungeon.gold==gold+goldDelta&&h.HP+h.shielding()==hp-selfDamage&&p.HP+p.shielding()==pp-peerDamage,
                    "native wallet/owner-only curse damage gold="+Dungeon.gold+" before="+gold+" effectiveHP="+(h.HP+h.shielding())+" before="+hp+" peer="+(p.HP+p.shielding())+" before="+pp);
        }
        static void pair(CoopGeneratedRun r,int seat,java.nio.file.Path out)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Dungeon.gold=105;
            Actor a=attach(h,.125f),b=attach(p,.625f);
            tick(r,a,-10,0,0,seat);
            check(Dungeon.gold==95,"native threshold crosses within one shared payment");
            if(out!=null){try(CoopRoomStore store=new CoopRoomStore(out)){store.write(r.checkpoint());}}
            else finishPair(r,seat);
        }
        static void finishPair(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Actor a=curse(h),b=curse(p);
            check(a!=null&&b!=null&&Dungeon.gold==95&&Math.abs(a.cooldown()-1f)<.001f
                    &&Math.abs(b.cooldown()-.5f)<.001f,"actual staggered persistent settlement and both native actor deadlines");
            tick(r,b,0,0,0,seat); // already paid even though the wallet crossed the threshold
            tick(r,a,0,5,0,seat); // one unit later, shared wallet is no longer sufficient
            tick(r,b,0,0,5,seat); // peer native damage, not an alias of Dungeon.hero
            check(Dungeon.gold==95,"gold at or below threshold is never deducted");
            r.checkpoint();
        }
        static void single(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat];Actor a=attach(h,.25f);
            Dungeon.gold=100;
            tick(r,a,0,5,0,seat); // exact threshold, only actual cursed owner
            Dungeon.gold=101;tick(r,a,-10,0,0,seat);
            check(curse(r.party.heroes()[1-seat])==null&&Dungeon.gold==91,"uncursed companion never receives an artificial curse");
        }
        static void freeze(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass glass=
                    new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass();
            glass.identify(false);glass.fillBattleCharge();
            check(glass.collect(h.belongings.backpack),"native Hourglass fixture");
            CoopEquipmentSmoke.equip(r,h,glass,CoopEquipment.ARTIFACT);
            CoopFirstShopSmoke.untilDue(r,h);
            float offset=h.cooldown();Actor a=attach(h,offset+.25f),b=attach(p,offset+.75f);
            Dungeon.gold=200;float start=Actor.absoluteTime()+h.cooldown();
            int hp=h.HP,pp=p.HP;long other=p.actionSpendCount();
            CoopEquipmentSmoke.act(r,h,Kind.HOURGLASS_FREEZE,handle(r,h,glass),0,true);
            for(int i=0;i<3;i++){
                CoopEquipmentSmoke.act(r,h,Kind.WAIT,-1,0,true);
                check(Actor.absoluteTime()==start&&Dungeon.gold==200&&h.HP==hp&&p.HP==pp
                        &&p.actionSpendCount()==other&&Math.abs(a.cooldown()-.25f)<.001f&&Math.abs(b.cooldown()-.75f)<.001f,
                        "native world freeze never ticks curse or bills shared gold");
            }
            CoopEquipmentSmoke.act(r,h,Kind.HOURGLASS_STOP,handle(r,h,glass),0,true);
            tick(r,a,-10,0,0,seat);tick(r,b,0,0,0,seat);
        }
        static void rescue(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int c=CoopWandAreaSmoke.blastCenter(r);CoopFirstShopSmoke.moveFixture(r,h,c);
            CoopFirstShopSmoke.moveFixture(r,p,c+1);
            com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing heal=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing();
            heal.identify();check(heal.collect(p.belongings.backpack),"native team rescue potion");
            Ankh blessed=AnkhSmoke.get(h,true);if(blessed!=null)blessed.detach(h.belongings.backpack);
            Dungeon.gold=1000;
            Actor a=attach(h,.125f),b=attach(p,.625f);
            tick(r,a,-10,0,0,seat);
            UnblessedSmoke.die(h);
            check(r.party.life(seat)==CoopParty.Life.DOWNED&&r.party.suspended(a)&&curse(h)==a,"downed owner's native curse is suspended");
            tick(r,b,0,0,0,seat);tick(r,b,-10,0,0,seat);
            check(h.HP==0&&Dungeon.gold==980,"surviving curse pays once per world tick, not downed seat");
            CoopFirstShopSmoke.untilDue(r,p);
            check(r.party.canRescue(p,h),"actual team rescue available");
            CoopTransitionSmoke.submit(r,1-seat,Kind.RESCUE,h.id());
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"native team rescue starts");
            for(int i=0;r.party.life(seat)==CoopParty.Life.DOWNED;i++){check(i<100,"native rescue completion");CoopTenguSmoke.next(r);}
            check(r.party.life(seat)==CoopParty.Life.ACTIVE&&curse(h)==a&&curse(p)==b&&!r.party.suspended(a)
                    &&!p.belongings.contains(heal),"same native owner curse resumes through actual team rescue");
            // Verify the periodic pair again, without assuming its fractional rescue phase.
            int before=Dungeon.gold;float last=Actor.absoluteTime(),start=last;
            for(int i=0;Actor.absoluteTime()-start<3f;i++){
                check(i<1000,"resumed native curse world interval");CoopTenguSmoke.next(r);
                if(Dungeon.gold!=before){
                    check(Dungeon.gold==before-10,"one physical team charge");
                    if(last>start)check(Actor.absoluteTime()-last>=.999f,"paid windows never duplicate after rescue");
                    before=Dungeon.gold;last=Actor.absoluteTime();
                }
            }
            check(before<=970,"resumed native periodic team payment");
            r.checkpoint();
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-gold-curse-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopYogBossSmoke.restore(Paths.get(args[2]))){
                if("read".equals(mode))finishPair(r,seat);
                else{
                    reachCity(r,seat);
                    if("single".equals(mode))single(r,seat);
                    else if("freeze".equals(mode))freeze(r,seat);
                    else if("rescue".equals(mode))rescue(r,seat);
                    else pair(r,seat,"write".equals(mode)?Paths.get(args[3]):null);
                }
            }
            System.out.println("PASS actual native cooperative GoldCurse seat="+seat+" "+mode);
        }
    }

    /** Actual native phase-one GoldBoss subject. The ordinary ascended D20
     * floor, actors, physical weapons and owned Wraith are retained; only the
     * diagnostic subject placement/lock and talents are fixtures while the
     * optional GreatShoper entry remains unavailable. */
    public static final class GoldMonkSmoke {
        static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.MonkMaster monk(CoopGeneratedRun r){
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                if(m.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.MonkMaster.class)
                    return (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.MonkMaster)m;
            throw new AssertionError("actual registered native MonkMaster");
        }
        static int center(CoopGeneratedRun r){
            com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel l=(com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel)r.floor;
            int w=l.width();
            for(int c=0;c<l.length();c++){
                boolean ok=true;
                for(int x=-2;x<=2;x++)for(int y=-1;y<=1;y++){
                    int at=c+x+y*w;
                    if(!l.coopArenaCell(at)||!l.passable[at]||l.solid[at]||l.pit[at]||l.traps.get(at)!=null
                            ||l.heaps.get(at)!=null||Actor.findChar(at)!=null)ok=false;
                }
                if(ok)return c;
            }
            throw new AssertionError("native return arena geometry");
        }
        static void reducePressure(CoopGeneratedRun r){
            // Native actual ascent kill receipts, no direct pressure write.
            for(int i=0;r.party.ascentPressure()>=4;i++){
                check(i<12,"real native pressure reduction");
                Rat rat=new Rat();rat.pos=CoopTransitionSmoke.adjacent(r.floor,r.party.heroes()[0].pos);
                float before=r.party.ascentPressure();
                CoopDM300Smoke.event(r,()->{r.floor.mobs.add(rat);Actor.add(rat);rat.destroy();});
                check(r.party.ascentPressure()==before-1,"actual native eligible enemy receipt");
            }
        }
        static void setup(CoopGeneratedRun r,int seat){
            GoldCurseSmoke.reachCity(r,seat);reducePressure(r);CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste ring=
                    new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste();
            ring.level(4);ring.identify(false);check(ring.collect(h.belongings.backpack),"physical native fast owner ring");
            CoopEquipmentSmoke.equip(r,h,ring,CoopEquipment.RING);
            check(h.speed()>peer.speed()&&h.speed()>1,"actual owner speed difference after native ascent kills");
            // Actual ascent kill experience can legitimately update native HT.
            // Keep this later combat fixture nonlethal without changing any strike.
            h.HP=h.HT=peer.HP=peer.HT=2000;
            int c=center(r);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.MonkMaster m=
                    new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.MonkMaster();
            ((com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel)r.floor).coopRegisterSubject(m,c,1000);
            check(Actor.findById(m.id())==m&&m.EXP==0&&!CoopParty.isRewardBoss(m),"real registered native phase subject, no independent encounter ash");
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,peer,c+r.floor.width());
            m.aggro(h);r.party.refreshVision();
        }
        static float factor(Hero h){return h.speed()>1?h.speed()+1:1;}
        static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith owned(CoopGeneratedRun r,int seat){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith w=
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith.spawnAt(
                            CoopTransitionSmoke.adjacent(r.floor,monk(r).pos),
                            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith.class,Char.Alignment.ALLY);
            check(w!=null,"native spell ally spawn");w.bindCoopSummonOwner(r.party.heroes()[seat]);
            Actor.rebaseCoopActor(w,1000);
            check(CoopParty.summonOwner(w)==r.party.heroes()[seat]&&Actor.findById(w.id())==w,"actual persisted summon owner");
            return w;
        }
        static void speeds(CoopGeneratedRun r,int seat,boolean restored){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.MonkMaster m=monk(r);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith w=null;
            if(restored){
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob a:r.floor.mobs)
                    if(a instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith&&CoopParty.summonOwner(a)==h)
                        w=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith)a;
                check(w!=null&&m.enemy()==w,"fresh JVM restores exact native summoned prey and owner");
            }else w=owned(r,seat);
            m.aggro(peer);float base=m.speed()/factor(peer);
            m.aggro(h);check(Math.abs(m.speed()-base*factor(h))<.001f&&m.speed()>base*factor(peer),"native pursuit reacts to actual fast hero");
            m.aggro(w);check(Math.abs(m.speed()-base*factor(h))<.001f,"native pursuit reacts to owned summon actual caster");
            Rat independent=new Rat();independent.alignment=Char.Alignment.ALLY;independent.pos=CoopTransitionSmoke.adjacent(r.floor,m.pos);
            r.floor.mobs.add(independent);Actor.addDelayed(independent,1000);
            m.aggro(independent);check(Math.abs(m.speed()-base)<.001f,"ownerless actor gets original base rather than primary haste");
            check(m.attackProc(independent,10,DamageTag.PHYSICAL)==20,"ownerless victim gets native untalented double attack");
            independent.destroyWithoutRewards();m.aggro(w);
            check(Math.abs(m.attackDelay()-.5f)<.001f,"native base half-turn attack time");
        }
        static void installBorrowed(Hero h,int rank){
            // A native serializable original metamorph fixture, not an opened
            // talent gate or an added arbitrary tier.
            java.util.LinkedHashMap<Talent,Integer> tier=h.talents.get(0);
            Talent original=tier.keySet().iterator().next();
            check(original!=Talent.PROVOKED_ANGER&&rank<=Talent.PROVOKED_ANGER.maxPoints(),"native talent fixture rank");
            h.metamorphedTalents.put(original,Talent.PROVOKED_ANGER);tier.remove(original);
            tier.put(Talent.PROVOKED_ANGER,rank);
            check(h.pointsInTalent(Talent.PROVOKED_ANGER)==rank,"actual native copied talent");
        }
        static void trackers(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.MonkMaster m=monk(r);
            installBorrowed(h,1);installBorrowed(peer,2);
            Buff.affect(h,Talent.ProvokedAngerTracker.class,20f);Buff.affect(peer,Talent.ProvokedAngerTracker.class,20f);
            h.talents.get(0).put(Talent.BAT_SERUM,1);
            check(h.pointsNegative(Talent.BAT_SERUM)==1&&peer.pointsNegative(Talent.BAT_SERUM)==0,"native actual negative curse ranks");
            m.HP=400;
            CoopDM300Smoke.event(r,()->{
                check(m.attackProc(h,10,DamageTag.PHYSICAL)==23&&m.HP==402
                        &&h.buff(Talent.ProvokedAngerTracker.class)==null&&peer.buff(Talent.ProvokedAngerTracker.class)!=null,
                        "actual first target's native talent/negative-curse proc only");
                check(m.attackProc(peer,10,DamageTag.PHYSICAL)==25&&m.HP==402
                        &&peer.buff(Talent.ProvokedAngerTracker.class)==null,"second target's actual native rank and no Cross-hero healing");
                Char summon=m.enemy();
                check(CoopParty.summonOwner(summon)==h,"actual previously selected owned summon");
                Buff.affect(h,Talent.ProvokedAngerTracker.class,20f);Buff.affect(peer,Talent.ProvokedAngerTracker.class,20f);
                check(m.attackProc(summon,10,DamageTag.PHYSICAL)==23&&m.HP==404
                        &&h.buff(Talent.ProvokedAngerTracker.class)==null&&peer.buff(Talent.ProvokedAngerTracker.class)!=null,
                        "native owned summon uses only its actual caster's talent and curse");
                h.talents.get(0).remove(Talent.BAT_SERUM);
            });
        }
        static void combat(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.MonkMaster m=monk(r);
            // Actual scheduled hostile strike, personal target and original
            // half-turn cost, not a scripted damage replacement.
            CoopFirstShopSmoke.moveFixture(r,h,CoopTransitionSmoke.adjacent(r.floor,m.pos));
            Buff.affect(h,Talent.ProvokedAngerTracker.class,20f);
            Buff.affect(h,Paralysis.class,5f);
            m.aggro(h);Actor.rebaseCoopActor(m,0f);
            for(int i=0;h.buff(Talent.ProvokedAngerTracker.class)!=null;i++){
                check(i<6,"native actual MonkMaster hit");
                GoldCurseSmoke.waitDue(r,m);
                int before=h.HP+h.shielding(),other=peer.HP+peer.shielding();
                float when=Actor.absoluteTime()+m.cooldown();
                check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&m.enemy()==h&&Math.abs(Actor.absoluteTime()-when)<.001f
                        &&Math.abs(m.cooldown()-.5f)<.001f&&peer.HP+peer.shielding()==other,"actual native half-turn strike and independent peer");
                if(h.buff(Talent.ProvokedAngerTracker.class)==null)check(h.HP+h.shielding()<before&&r.party.bothActive(),"actual native hit damage to a living owner");
            }
            check(peer.buff(Talent.ProvokedAngerTracker.class)!=null,"native strike did not consume peer tracker");
            Buff.detach(h,Paralysis.class);Actor.rebaseCoopActor(m,1000f);
            // Physical equipment and real missile receipts, including peer
            // rejection. No mocked attack weapon is assigned.
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone item=
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone();
            item.quantity(8);item.identify(false);check(item.collect(h.belongings.backpack),"physical native owned projectile stack");
            CoopFirstShopSmoke.moveFixture(r,h,m.pos-2);
            Buff.affect(h,Bless.class,20f);int hp=m.HP;
            CoopEquipmentSmoke.act(r,peer,Kind.THROW_MISSILE,handle(r,h,item),m.pos,false);
            for(int i=0;m.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline.class)==null;i++){
                check(i<8,"actual native projectile lands on MonkMaster");
                try{CoopMissileSmoke.fire(r,h,item,m.pos,true);}
                catch(AssertionError e){throw new AssertionError("native missile state life="+r.party.life(seat)+" hp="+h.HP+" paralysis="+h.paralysed
                        +" now="+Actor.absoluteTime()+" cooldown="+h.cooldown()+" recovery="+r.driver.recovery(seat)
                        +" peer="+peer.cooldown()+" due="+r.driver.due()+" mode="+r.party.inputs().mode(),e);}
                check(m.HP==hp,"actual immune native missile never damages MonkMaster");
            }
            check(m.HP==hp&&Math.abs(m.attackDelay()-1f/3f)<.001f,"native counter Adrenaline and one-third turn strike");
            // Native melee remains effective against the same real boss.
            CoopFirstShopSmoke.moveFixture(r,h,CoopTransitionSmoke.adjacent(r.floor,m.pos));
            for(int i=0;m.HP==hp;i++){
                check(i<12,"actual ordinary physical melee hits");
                CoopEquipmentSmoke.act(r,h,Kind.ATTACK,m.id(),0,true);
            }
            check(m.HP<hp,"actual native non-missile melee damage");
            r.checkpoint();
        }
        static float left(Hero h){
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor b=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor.class);
            check(b!=null,"native LockedFloor fixture");Bundle state=new Bundle();b.storeInBundle(state);return state.getFloat("left");
        }
        static void reward(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.MonkMaster m=monk(r);
            Actor.rebaseCoopActor(m,1000f);
            int before=CoopTenguSmoke.countAsh(r),id=m.id();
            CoopDM300Smoke.event(r,()->{
                // Diagnostic owner lock only; no optional encounter start.
                r.floor.locked=true;r.party.lockMembers(true);
                h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor.class).removeTime(50);
                peer.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor.class).removeTime(50);
                float a=left(h),b=left(peer);m.HP=m.HT;
                m.damage(220,h,DamageTag.PHYSICAL);
                check(m.HP==m.HT-100&&Math.abs(left(h)-a-33f)<.001f&&Math.abs(left(peer)-b-33f)<.001f,
                        "native 100 per-hit cap and 0.33 lock allowance for both active avatars");
                int he=h.exp,pe=peer.exp,hl=h.lvl,pl=peer.lvl;
                for(int i=0;m.isAlive();i++){check(i<8,"native repeated capped damage");m.damage(100,h,DamageTag.PHYSICAL);}
                check(Actor.findById(id)==null&&!r.floor.mobs.contains(m)&&CoopTenguSmoke.countAsh(r)==before
                        &&h.exp==he&&peer.exp==pe&&h.lvl==hl&&peer.lvl==pl,"native phase subject retires, no independent XP or encounter ash");
                r.floor.reunseal();
            });
            check(!r.floor.locked,"diagnostic floor lock cleared");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-gold-monk-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopYogBossSmoke.restore(Paths.get(args[2]))){
                if("read".equals(mode)){speeds(r,seat,true);trackers(r,seat);combat(r,seat);reward(r,seat);}
                else{
                    setup(r,seat);speeds(r,seat,false);
                    if("write".equals(mode)){
                        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
                    }else{trackers(r,seat);combat(r,seat);reward(r,seat);}
                }
            }
            System.out.println("PASS actual native cooperative Gold MonkMaster seat="+seat+" "+mode);
        }
    }

    /** Exercise actual native GoldElemental scheduled attacks and four-mob spawn.
     * The optional full merchant encounter remains unavailable. */
    public static final class GoldElementalSmoke {
        static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.GoldElemental subject(CoopGeneratedRun r){
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                if(m.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.GoldElemental.class)
                    return (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.GoldElemental)m;
            throw new AssertionError("actual native GoldElemental");
        }
        static void setup(CoopGeneratedRun r,int seat){
            GoldCurseSmoke.reachCity(r,seat);GoldMonkSmoke.reducePressure(r);CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];h.HP=h.HT=p.HP=p.HT=2000;
            int c=GoldMonkSmoke.center(r);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.GoldElemental m=
                    new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.GoldElemental();
            ((com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel)r.floor).coopRegisterSubject(m,c,1000);
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c+2);
            m.aggro(h);r.party.refreshVision();
            check(Actor.findById(m.id())==m&&!CoopParty.isRewardBoss(m)&&m.EXP==0,"actual native phase subject");
        }
        public static int networkFixture(CoopGeneratedRun r,int seat){
            setup(r,seat);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.GoldElemental m=subject(r);
            Dungeon.gold=500;
            m.aggro(h);Actor.rebaseCoopActor(m,Math.max(h.cooldown(),p.cooldown())+1.5f);
            return m.id();
        }
        static long seed(boolean spawn,int index){
            for(long l=401L+index*113;l<401L+index*113+10000;l++)if(q(l)==spawn)return l;
            throw new AssertionError("native seed");
        }
        static boolean q(long l){
            Random.pushGenerator(l);
            try{return Random.Int(20)==1;}finally{Random.popGenerator();}
        }
        static int elements(CoopGeneratedRun r){
            int n=0;java.util.HashSet<Integer> cells=new java.util.HashSet<>();
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental){
                    n++;check(Actor.findById(m.id())==m&&r.floor.insideMap(m.pos)&&!r.floor.pit[m.pos]
                            &&cells.add(m.pos),"actual registered distinct native spawned elements");
                    check(m.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental.class
                            ||m.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FrostElemental.class
                            ||m.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.ShockElemental.class,
                            "one of original three spawned types");
                }
            return n;
        }
        static void attack(CoopGeneratedRun r,int seat,int initial,int finalGold){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.GoldElemental m=subject(r);
            Dungeon.gold=initial;m.aggro(h);Actor.rebaseCoopActor(m,0);
            int hp=h.HP+h.shielding(),pp=p.HP+p.shielding();
            // Native target paralysis raises original hit odds. Still execute
            // actual ranged-hit RNG; never synthesize a successful hit.
            Buff.affect(h,Paralysis.class,15f);
            for(int i=0;Dungeon.gold==initial;i++){
                check(i<12,"actual native ranged hit");
                GoldCurseSmoke.waitDue(r,m);float t=Actor.absoluteTime()+m.cooldown();
                Random.pushGenerator(seed(false,i));
                try{
                    check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED
                            &&m.enemy()==h&&Math.abs(Actor.absoluteTime()-t)<.001f
                            &&Math.abs(m.cooldown()-1f)<.001f,
                            "actual original one-tick ranged zap");
                }finally{Random.popGenerator();}
                check(h.HP+h.shielding()==hp&&p.HP+p.shielding()==pp&&elements(r)==0,
                        "original zap does not directly apply HP damage or spawn without native roll");
            }
            check(Dungeon.gold==finalGold,"actual original Hero-only gold effect at "+initial+" got="+Dungeon.gold);
            if(initial>300)check(m.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier.class)!=null
                    &&m.shielding()==20,"original +20 barrier after steal");
            Buff.detach(h,Paralysis.class);Actor.rebaseCoopActor(m,1000);
        }
        static void ownedSummon(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.GoldElemental m=subject(r);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith w=
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith.spawnAt(
                            CoopTransitionSmoke.adjacent(r.floor,m.pos),
                            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith.class,Char.Alignment.ALLY);
            check(w!=null,"actual summoned Wraith registered");
            w.bindCoopSummonOwner(h);Actor.rebaseCoopActor(w,1000);
            int wallet=Dungeon.gold,shield=m.shielding();
            CoopDM300Smoke.event(r,()->m.attackProc(w,10,DamageTag.PHYSICAL));
            check(CoopParty.summonOwner(w)==h&&Dungeon.gold==wallet&&m.shielding()<=shield,
                    "native summon ally target cannot transact shared wallet just from ownership");
            w.destroyWithoutRewards();
        }
        static void enemyProcs(CoopGeneratedRun r,int seat) {
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.GoldElemental gold=subject(r);
            int c=gold.pos;
            // Existing physical native children have the same three original
            // classes; cover each type irrespective of the native spawn roll.
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental[] types={
                new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental(),
                new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FrostElemental(),
                new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.ShockElemental()};
            com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel level=
                    (com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel)r.floor;
            CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,p,c-2);
            for(int i=0;i<types.length;i++){
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental m=types[i];
                level.coopRegisterSubject(m,c+r.floor.width()-1,1000);
                m.aggro(h);
                final int which=i;
                CoopDM300Smoke.event(r,()->{
                    if(which==0){
                        check(!r.floor.water[h.pos],"actual dry native fire victim");
                        for(int n=0;h.buff(Burning.class)==null;n++){
                            check(n<40,"native fire elemental melee chance");
                            m.attackProc(h,10,DamageTag.PHYSICAL);
                        }
                        check(p.buff(Burning.class)==null,"actual fire proc targets selected seat only");
                        Buff.detach(h,Burning.class);
                    }else if(which==1){
                        for(int n=0;h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill.class)==null;n++){
                            check(n<40,"native frost elemental melee chance");
                            m.attackProc(h,10,DamageTag.PHYSICAL);
                        }
                        check(p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill.class)==null,"actual frost proc targets selected seat only");
                        Buff.detach(h,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill.class);
                    }else{
                        int hp=p.HP+p.shielding();
                        m.attackProc(h,25,DamageTag.PHYSICAL);
                        check(p.HP+p.shielding()<hp,"actual native shock arc can harm both seats via original cell-chain");
                        for(int n=0;h.buff(Blindness.class)==null;n++){
                            check(n<40,"actual native shock ranged hit");
                            m.doRangedAttack(h);
                        }
                        check(p.buff(Blindness.class)==null,"actual lightning zap blinds selected seat only");
                        Buff.detach(h,Blindness.class);
                    }
                });
                m.destroyWithoutRewards();
            }
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c+2);
            check(elements(r)==0&&r.party.bothActive(),"native children retired without replacing original subject");
        }
        static void spawn(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.GoldElemental m=subject(r);
            Dungeon.gold=1000;Buff.detach(m,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier.class);
            Buff.affect(h,Paralysis.class,10f);
            m.aggro(h);Actor.rebaseCoopActor(m,0);
            GoldCurseSmoke.waitDue(r,m);float t=Actor.absoluteTime()+m.cooldown();
            Random.pushGenerator(seed(true,0));
            try{
                check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&m.enemy()==h
                        &&Math.abs(Actor.absoluteTime()-t)<.001f&&Math.abs(m.cooldown()-2f)<.001f,
                        "original native spawn branch spends two successive ranged turns, remaining="+m.cooldown());
            }finally{Random.popGenerator();}
            check(elements(r)==4,"native 1/20 spawn creates four live elementals");
            check((Dungeon.gold==1000||Dungeon.gold==700||Dungeon.gold==400)
                    &&m.shielding()==(1000-Dungeon.gold)/300*20,"at most two native zap transactions and matching barrier");
            for(int slot=0;slot<2;slot++){
                CoopWorldJournal.Frame frame=r.driver.journal().snapshot(slot);
                check(frame.gold==Dungeon.gold,"actual shared wallet is synchronized");
            }
        }
        static void restored(CoopGeneratedRun r,int seat){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.GoldElemental m=subject(r);
            check(elements(r)==4&&Math.abs(m.cooldown()-2f)<.001f
                    &&m.enemy()==r.party.heroes()[seat]&&m.shielding()==(1000-Dungeon.gold)/300*20,
                    "fresh JVM retains original four spawned mob actors, owner target, time and physical gold/barrier");
            int n=elements(r);
            for(int i=0;i<64;i++){
                if(r.driver.due() instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental){
                    int id=r.driver.due().id();
                    check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&Actor.findById(id)!=null,
                            "native restored element actor actually acts");
                    check(elements(r)==n&&r.party.bothActive(),"two living seats and no duplicate spawned actors");return;
                }
                CoopTenguSmoke.next(r);
            }
            throw new AssertionError("spawned native actor must become due");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-gold-elemental-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopYogBossSmoke.restore(Paths.get(args[2]))){
                if("read".equals(mode))restored(r,seat);
                else{
                    setup(r,seat);attack(r,seat,500,200);attack(r,seat,300,700);ownedSummon(r,seat);enemyProcs(r,seat);spawn(r,seat);
                    if("write".equals(mode)){
                        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
                    }else r.checkpoint();
                }
            }
            System.out.println("PASS actual native cooperative GoldElemental seat="+seat+" "+mode);
        }
    }

    public static final class GoldGolemSmoke {
        static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.GoldGolem subject(CoopGeneratedRun r){
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.GoldGolem)
                    return (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.GoldGolem)m;
            throw new AssertionError("actual native GoldGolem");
        }
        static com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity electricity(CoopGeneratedRun r){
            return (com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity)r.floor.blobs.get(
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity.class);
        }
        public static int setup(CoopGeneratedRun r,int seat){
            GoldCurseSmoke.reachCity(r,seat);GoldMonkSmoke.reducePressure(r);CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];h.HP=h.HT=p.HP=p.HT=2000;
            int c=GoldMonkSmoke.center(r);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.GoldGolem m=
                    new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.GoldGolem();
            com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel level=
                    (com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel)r.floor;
            level.coopRegisterSubject(m,c,1000);
            CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,p,c+1);
            m.aggro(h);r.party.refreshVision();
            check(Actor.findById(m.id())==m&&!CoopParty.isRewardBoss(m),"actual native golem phase actor");
            return m.id();
        }
        public static int[] networkFixture(CoopGeneratedRun r,int seat){
            setup(r,seat);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.GoldGolem m=subject(r);
            Actor.rebaseCoopActor(m,Math.max(h.cooldown(),p.cooldown())+1.5f);
            return new int[]{m.id(),m.pos};
        }
        static void startField(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.GoldGolem m=subject(r);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep sheep=
                    new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep();
            sheep.pos=m.pos+r.floor.width();sheep.initialize(30f);r.floor.mobs.add(sheep);Actor.add(sheep);
            int id=sheep.id(),ash=CoopTenguSmoke.countAsh(r),c=m.pos;
            Actor.rebaseCoopActor(m,0);GoldCurseSmoke.waitDue(r,m);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&Actor.findById(id)==null
                    &&!r.floor.mobs.contains(sheep)&&CoopTenguSmoke.countAsh(r)==ash,
                    "native scheduled golem immediately removes adjacent original Sheep without separate reward");
            check(m.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.ElectricityCooldown.class)!=null
                    &&Math.abs(m.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.ElectricityCooldown.class).cooldown()-10f)<.001f,
                    "actual native ten-tick electricity cooldown");
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity blob=electricity(r);
            check(blob!=null&&Actor.findById(blob.id())==blob&&blob.volume==90,"actual registered nine-cell ten-power native field");
            for(int d:com.watabou.utils.PathFinder.NEIGHBOURS9)check(blob.cur[c+d]==10,"native exact electricity seed footprint");
            for(int slot=0;slot<2;slot++){
                CoopWorldJournal.Frame f=r.driver.journal().snapshot(slot);
                boolean visible=false;int[] hazards=f.hazards();
                for(int i=0;i<hazards.length;i+=2)if(hazards[i]==c&&(hazards[i+1]&1048576)!=0)visible=true;
                check(f.renderFov()[c]&&visible,"original electricity hazard visible in both independent projections");
            }
        }
        static void exercise(CoopGeneratedRun r,int seat,boolean restored){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.GoldGolem m=subject(r);
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity blob=electricity(r);
            int c=m.pos,mhp=m.HP;
            check(blob!=null&&blob.volume==90&&Actor.findById(blob.id())==blob
                    &&m.enemy()==h&&m.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.ElectricityCooldown.class)!=null,
                    (restored?"fresh JVM restores":"native")+" actual live electric field, caster actor and cooldown");
            boolean harmed=false,peerHarmed=false;
            // The field is an actual environmental hazard: it affects both
            // adjacent heroes and instead grants haste to any GoldBoss.
            Actor.rebaseCoopActor(m,1000);
            for(int i=0;i<8&&(!harmed||!peerHarmed);i++){
                GoldCurseSmoke.waitDue(r,blob);
                int before=h.HP+h.shielding(),other=p.HP+p.shielding(),power=blob.cur[h.pos],otherPower=blob.cur[p.pos];
                check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native timed electricity actor");
                // Native regeneration may heal between blob ticks. Verify
                // effective damage immediately around this exact actor action.
                if(power%2==0)check(h.HP+h.shielding()==before,"even-power tick does not deal native damage");
                else harmed|=h.HP+h.shielding()<before;
                if(otherPower%2==0)check(p.HP+p.shielding()==other,"even-power peer tick does not deal native damage");
                else peerHarmed|=p.HP+p.shielding()<other;
                check(m.HP==mhp&&m.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste.class)!=null,
                        "original GoldBoss electrical haste, not damage");
                check(h.buff(Paralysis.class)!=null&&p.buff(Paralysis.class)!=null&&blob.cur[c]<10,
                        "original environmental paralysis on both actual occupants and countdown");
            }
            check(harmed&&peerHarmed&&r.party.bothActive(),
                    "actual odd-power native electric damage on both independent heroes");
            // Native cooldown can expire despite not running the golem actor,
            // allowing the next original pulse after the first is exhausted.
            Actor cool=m.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.ElectricityCooldown.class);
            check(cool!=null,"native cooldown remains registered until its deadline");
            GoldCurseSmoke.waitDue(r,cool);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED
                    &&m.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.ElectricityCooldown.class)==null,
                    "actual native cooldown expires without synthetic reset");
            Actor.rebaseCoopActor(m,0);GoldCurseSmoke.waitDue(r,m);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&electricity(r).cur[c]>=10
                    &&m.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.ElectricityCooldown.class)!=null,
                    "actual second native pulse refreshes original cooldown");
            r.checkpoint();
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-gold-golem-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopYogBossSmoke.restore(Paths.get(args[2]))){
                if("read".equals(mode))exercise(r,seat,true);
                else{
                    setup(r,seat);startField(r,seat);
                    if("write".equals(mode)){
                        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
                    }else exercise(r,seat,false);
                }
            }
            System.out.println("PASS actual native cooperative GoldGolem seat="+seat+" "+mode);
        }
    }

    /** True native two warning turns, area curse, and half-turn dark bolt. */
    public static final class GoldThymorSmoke {
        static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.Thymor subject(CoopGeneratedRun r){
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.Thymor)
                    return (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.Thymor)m;
            throw new AssertionError("actual native Thymor");
        }
        @SuppressWarnings("unchecked")
        static Class<? extends Buff>[] curseTypes(){
            return new Class[]{com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hex.class,
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable.class,
                    Blindness.class,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm.class,
                    Burning.class,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade.class,
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok.class,
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness.class,
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill.class,
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow.class};
        }
        static void clearCurse(Hero h){
            for(Class<? extends Buff> type:curseTypes())Buff.detach(h,type);
            Buff.detach(h,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MostDegrade.class);
        }
        static int curses(Hero h){
            int n=0;for(Class<? extends Buff> t:curseTypes())if(h.buff(t)!=null)n++;
            return n;
        }
        static int setup(CoopGeneratedRun r,int seat){
            GoldCurseSmoke.reachCity(r,seat);GoldMonkSmoke.reducePressure(r);CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];h.HP=h.HT=p.HP=p.HT=2000;
            clearCurse(h);clearCurse(p);
            int c=GoldMonkSmoke.center(r);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.Thymor m=
                    new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.Thymor();
            ((com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel)r.floor).coopRegisterSubject(m,c,1000);
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c+2);
            m.aggro(h);r.party.refreshVision();
            check(Actor.findById(m.id())==m&&!CoopParty.isRewardBoss(m),"native Thymor phase subject");
            return m.id();
        }
        public static int[] networkFixture(CoopGeneratedRun r,int seat){
            setup(r,seat);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.Thymor m=subject(r);
            Actor.rebaseCoopActor(m,Math.max(h.cooldown(),p.cooldown())+1.5f);
            return new int[]{m.id(),m.pos};
        }
        static void geometry(CoopGeneratedRun r){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.Thymor m=subject(r);
            int[] warning=m.coopWarningCells();java.util.HashSet<Integer> cells=new java.util.HashSet<>();
            for(int cell:warning)check(cells.add(cell)&&r.floor.insideMap(cell)&&!r.floor.solid[cell]
                    &&r.floor.distance(m.pos,cell)<=2,"original unique nonsolid radius-two warning");
            check(cells.contains(r.party.heroes()[0].pos)&&cells.contains(r.party.heroes()[1].pos),
                    "both actual heroes occupy native warning footprint");
            for(int slot=0;slot<2;slot++){
                CoopWorldJournal.Frame f=r.driver.journal().snapshot(slot);
                java.util.HashSet<Integer> visible=new java.util.HashSet<>();int[] data=f.hazards();boolean[] fov=f.renderFov();
                for(int i=0;i<data.length;i+=2)if((data[i+1]&m.CURSE_WARNING_MASK)!=0)visible.add(data[i]);
                for(int at:cells)check(visible.contains(at)==fov[at],"actual recipient-filtered native warning geometry");
                for(int at:visible)check(cells.contains(at)&&fov[at],"no warning leak outside the native area or FOV");
            }
        }
        static void warning(CoopGeneratedRun r,int seat,boolean first){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.Thymor m=subject(r);
            if(first){check(m.coopWarningCells().length==0,"no premature warning");Actor.rebaseCoopActor(m,0);}
            else geometry(r);
            GoldCurseSmoke.waitDue(r,m);float when=Actor.absoluteTime()+m.cooldown();
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&Math.abs(Actor.absoluteTime()-when)<.001f
                    &&Math.abs(m.cooldown()-1f)<.001f&&m.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.SheepCurseCooldown.class)==null,
                    "actual one-tick original warning only");
            geometry(r);
            check(curses(r.party.heroes()[0])==0&&curses(r.party.heroes()[1])==0,"both seats have legal response opportunity before curse");
        }
        static void unleash(CoopGeneratedRun r,int seat,boolean downed){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.Thymor m=subject(r);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith ally=
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith.spawnAt(
                            CoopTransitionSmoke.adjacent(r.floor,m.pos),
                            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith.class,Char.Alignment.ALLY);
            check(ally!=null,"actual summoned actor in curse warning");ally.bindCoopSummonOwner(p);Actor.rebaseCoopActor(ally,1000);
            int allyId=ally.id();
            if(downed){
                Ankh a=AnkhSmoke.get(p,true);if(a!=null)a.detach(p.belongings.backpack);
                UnblessedSmoke.die(p);
                check(r.party.life(1-seat)==CoopParty.Life.DOWNED,"actual second seat downed before hostile area curse");
            }
            GoldCurseSmoke.waitDue(r,m);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&m.coopWarningCells().length==0
                    &&m.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.SheepCurseCooldown.class)!=null
                    &&Math.abs(m.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.SheepCurseCooldown.class).cooldown()-20f)<.001f,
                    "actual native cast clears warnings and establishes twenty-tick cooldown");
            // Original Chill.attachTo extinguishes the preceding Burning.
            // The original super.act after the curse can hit one hero with a
            // DarkBolt, and native damage then removes that hero's Charm.
            for(Class<? extends Buff> t:curseTypes())if(t!=Burning.class&&t!=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm.class)
                check(h.buff(t)!=null,"native selected survivor curse "+t.getSimpleName());
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm charm=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm.class);
            check(h.buff(Burning.class)==null&&(charm!=null?charm.object==m.id():
                    h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MostDegrade.class)!=null),
                    "original native chill extinguishes burning; same-action DarkBolt may remove actual Charm");
            if(downed)check(r.party.life(1-seat)==CoopParty.Life.DOWNED&&curses(p)==0&&!r.party.failed(),
                    "downed partner cannot fall into native pet instant-death branch");
            else check(curses(p)==9&&p.buff(Burning.class)==null
                    &&p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm.class).object==m.id(),
                    "native independent area effects and actual companion Charm source");
            check(Actor.findById(allyId)==null&&!r.floor.mobs.contains(ally),"native non-boss hostile summon instant death preserved");
            clearCurse(h);if(!downed)clearCurse(p);
            Actor.rebaseCoopActor(m,1000);
        }
        static void bolt(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.Thymor m=subject(r);
            int c=m.pos;CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c+2);
            m.aggro(h);Actor.rebaseCoopActor(m,0);Buff.affect(h,Paralysis.class,10f);
            for(int i=0;h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MostDegrade.class)==null;i++){
                check(i<12,"actual native half-turn bolt hit");
                GoldCurseSmoke.waitDue(r,m);int hp=h.HP+h.shielding(),pp=p.HP+p.shielding();
                float when=Actor.absoluteTime()+m.cooldown();
                check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&Math.abs(Actor.absoluteTime()-when)<.001f
                        &&m.enemy()==h&&Math.abs(m.cooldown()-.5f)<.001f&&p.HP+p.shielding()==pp,
                        "actual original half-tick bolt and independent peer");
                if(h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MostDegrade.class)!=null)
                    check(h.HP+h.shielding()<hp,"actual native bolt damage with MostDegrade");
            }
            check(p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MostDegrade.class)==null
                    &&r.party.bothActive(),"only actual native victim is degraded");
            r.checkpoint();
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-gold-thymor-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopYogBossSmoke.restore(Paths.get(args[2]))){
                if("read".equals(mode)){geometry(r);warning(r,seat,false);unleash(r,seat,false);bolt(r,seat);}
                else{
                    setup(r,seat);warning(r,seat,true);
                    if("write".equals(mode)){
                        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
                    }else{warning(r,seat,false);unleash(r,seat,"downed".equals(mode));if(!"downed".equals(mode))bolt(r,seat);}
                }
            }
            System.out.println("PASS actual native cooperative GoldThymor seat="+seat+" "+mode);
        }
    }

    /** Complete native GreatShoper core without opening the optional NPC gate.
     * Diagnostics create the actual actor on its real returned arena, not a
     * fabricated phase flag. Every phase advances via native damage/death. */
    /** True optional return NPC path, not the diagnostic body registration. */
    public static final class GreatShoperConsentSmoke {
        static com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel city(CoopGeneratedRun r){
            return (com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel)r.floor;
        }
        static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ShopBoss npc(CoopGeneratedRun r){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ShopBoss n=city(r).coopReturnNpc();
            check(n!=null&&Actor.findById(n.id())==n,"actual post-victory native return merchant");return n;
        }
        static void eligible(CoopGeneratedRun r,int id){
            check(!r.floor.locked&&r.party.canVoteReturnBoss(0,id)&&r.party.canVoteReturnBoss(1,id)
                    &&r.party.eligibleReturnBoss(0)==id&&r.party.eligibleReturnBoss(1)==id
                    &&r.driver.journal().snapshot(0).returnBossId==id&&r.driver.journal().snapshot(1).returnBossId==id,
                    "both independently eligible actual visible NPC: locked="+r.floor.locked+" mode="+r.party.inputs().mode()
                    +" area="+city(r).coopArenaCell(r.party.heroes()[0].pos)+","+city(r).coopArenaCell(r.party.heroes()[1].pos)
                    +" threat="+r.party.hasThreat()+" depths="+Dungeon.depth+" asc="+r.party.ascending()+" npc="+id
                    +" cell="+npc(r).pos+" occupants="+r.party.heroes()[0].pos+","+r.party.heroes()[1].pos);
        }
        public static int prepare(CoopGeneratedRun r,int seat){
            GoldCurseSmoke.reachCity(r,seat);GoldMonkSmoke.reducePressure(r);CoopTransitionSmoke.clearThreats(r);
            Hero a=r.party.heroes()[0],b=r.party.heroes()[1];a.HP=a.HT=b.HP=b.HT=2000;Dungeon.gold=100000;
            int id=npc(r).id();
            CoopTransitionSmoke.untilHero(r);r.party.refreshVision();
            eligible(r,id);return id;
        }
        static void oneVote(CoopGeneratedRun r,int seat,int id){
            CoopTransitionSmoke.untilHero(r);
            long epoch=r.party.inputs().epoch();float time=Actor.absoluteTime();
            CoopTransitionSmoke.submit(r,seat,Kind.START_RETURN_BOSS,id);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.NEED_INPUT&&Actor.absoluteTime()==time&&r.party.inputs().epoch()==epoch
                    &&r.party.inputs().returnBossVote(seat)==id&&r.party.inputs().returnBossVote(1-seat)==-1
                    &&r.party.votedReturnBoss()==-1&&!r.floor.locked&&npc(r).id()==id,
                    "one real vote cannot spend time, seal, spawn or move a player");
        }
        static void start(CoopGeneratedRun r,int seat,int id){
            Hero a=r.party.heroes()[0],b=r.party.heroes()[1];int p0=a.pos,p1=b.pos,ash=CoopTenguSmoke.countAsh(r);
            check(r.party.inputs().returnBossVote(seat)==id&&r.party.votedReturnBoss()==-1,"first real vote retained");
            CoopTransitionSmoke.submit(r,1-seat,Kind.START_RETURN_BOSS,id);
            check(r.party.votedReturnBoss()==id,"both actual independent votes now agree");
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&r.floor.locked&&Actor.findById(id)==null
                    &&a.pos==p0&&b.pos==p1&&GreatShoperSmoke.boss(r).coopPhase()==1&&GreatShoperSmoke.boss(r).HP==1500
                    &&CoopParty.isRewardBoss(GreatShoperSmoke.boss(r))&&GoldCurseSmoke.curse(a)!=null&&GoldCurseSmoke.curse(b)!=null
                    &&a.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor.class)!=null
                    &&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor.class)!=null
                    &&r.floor.map[GreatShoperSmoke.door(r,true)]==Terrain.LOCKED_DOOR&&r.floor.map[GreatShoperSmoke.door(r,false)]==Terrain.LOCKED_DOOR
                    &&r.party.inputs().returnBossVote(0)==-1&&r.party.inputs().returnBossVote(1)==-1
                    &&CoopEndgameSmoke.amuletCount(r)==1&&CoopTenguSmoke.countAsh(r)==ash,
                    "true two-seat native NPC retirement, doors/curse, physical Amulet, original boss, no displacement or premature reward");
            check(!r.party.startReturnBoss(id)&&!r.party.canVoteReturnBoss(seat,id),"stale challenge cannot start a second boss");
        }
        static void cancelled(CoopGeneratedRun r,int seat,int id){
            oneVote(r,seat,id);
            CoopTransitionSmoke.submit(r,seat,Kind.CANCEL,-1);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.NEED_INPUT&&r.party.inputs().returnBossVote(seat)==-1&&!r.floor.locked,"actual vote withdrawal leaves native floor unchanged");
            oneVote(r,seat,id);
            long epoch=r.party.inputs().epoch();
            r.party.inputs().setConnected(1-seat,false);
            check(r.party.inputs().paused()&&r.party.inputs().returnBossVote(seat)==-1&&!r.floor.locked,"disconnect revokes live votes");
            r.party.inputs().setConnected(1-seat,true);
            check(r.party.inputs().epoch()!=epoch&&!r.party.inputs().submit(seat,++CoopTransitionSmoke.seq,epoch,Kind.START_RETURN_BOSS,id),"old connection epoch rejected");
            eligible(r,id);
            oneVote(r,seat,id);
            Hero mate=r.party.heroes()[1-seat];int old=mate.pos,dest=-1;
            for(int c=0;c<r.floor.length();c++)if(city(r).coopArenaCell(c)&&r.floor.passable[c]&&!r.floor.pit[c]
                    &&r.floor.traps.get(c)==null&&r.floor.distance(c,npc(r).pos)>2&&Actor.findChar(c)==null){dest=c;break;}
            check(dest>=0,"actual legal distant square");
            CoopFirstShopSmoke.moveFixture(r,mate,dest);r.party.refreshVision();
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&r.party.inputs().returnBossVote(seat)==-1&&!r.floor.locked,
                    "movement invalidates stale first vote");
            CoopFirstShopSmoke.moveFixture(r,mate,old);r.party.refreshVision();eligible(r,id);
            // Even a legal adjacent native step that keeps both inside
            // the arena revokes the pending meeting-position agreement.
            CoopTransitionSmoke.untilHero(r);
            Hero mover=(Hero)r.driver.due();int moverSlot=r.party.slotOf(mover),from=mover.pos,to=-1;
            for(int c=0;c<r.floor.length();c++)if(city(r).coopArenaCell(c)&&r.floor.passable[c]&&!r.floor.pit[c]
                    &&r.floor.traps.get(c)==null&&Actor.findChar(c)==null&&r.floor.adjacent(from,c)&&r.floor.adjacent(c,npc(r).pos)){to=c;break;}
            check(to>=0,"actual legal neighboring square at the same NPC");
            oneVote(r,1-moverSlot,id);
            CoopTransitionSmoke.submit(r,moverSlot,Kind.CELL,to);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&mover.pos==to&&!r.floor.locked
                    &&r.party.inputs().returnBossVote(1-moverSlot)==-1,"actual ordinary adjacent motion revokes the other seat's pending vote");
            r.party.refreshVision();eligible(r,id);CoopTransitionSmoke.untilHero(r);
        }
        static void battle(CoopGeneratedRun r,int seat){
            // After genuine consent use the same actual native actor
            // sequence already exercised by the body-only diagnostics.
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper body=GreatShoperSmoke.boss(r);
            int at=-1,peerAt=-1;
            for(int c=0;c<r.floor.length();c++)if(city(r).coopArenaCell(c)&&r.floor.passable[c]&&!r.floor.pit[c]
                    &&r.floor.traps.get(c)==null&&Actor.findChar(c)==null&&r.floor.distance(c,body.pos)==2
                    &&new com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica(body.pos,c,
                    com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica.PROJECTILE).collisionPos==c){
                if(at<0)at=c;else{peerAt=c;break;}
            }
            check(at>=0&&peerAt>=0,"native legal two-cell ranged attack test positions");
            CoopFirstShopSmoke.moveFixture(r,r.party.heroes()[seat],at);CoopFirstShopSmoke.moveFixture(r,r.party.heroes()[1-seat],peerAt);
            r.party.refreshVision();body.aggro(r.party.heroes()[seat]);
            Actor.rebaseCoopActor(body,1000);
            for(Hero h:r.party.heroes())Actor.rebaseCoopActor(GoldCurseSmoke.curse(h),1000);
            GreatShoperSmoke.firstPhase(r,seat);GreatShoperSmoke.barrier(r,seat);
            GreatShoperSmoke.nextPhase(r,seat);GreatShoperSmoke.finalPhase(r,seat);
            GreatShoperSmoke.fallingDamage(r,seat);GreatShoperSmoke.finish(r,seat);
            check(city(r).coopReturnNpc()==null&&r.party.eligibleReturnBoss(seat)==-1,"native optional encounter cannot be farmed after victory");
            Hero a=r.party.heroes()[0],b=r.party.heroes()[1];Buff.detach(a,Paralysis.class);Buff.detach(b,Paralysis.class);
            UnblessedCustodySmoke.travel(r,ReturnBlacksmithGuardSmoke.UP);
            check(Dungeon.depth==19&&r.party.bothActive()&&r.party.ascending()&&CoopEndgameSmoke.amuletCount(r)==1
                    &&GoldCurseSmoke.curse(a)==null&&GoldCurseSmoke.curse(b)==null,"actual ascent resumes after native victory, no lingering optional lock");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-greatshoper-consent-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopYogBossSmoke.restore(Paths.get(args[2]))){
                int id;
                if("read-vote".equals(mode)){
                    id=npc(r).id();
                    check(r.party.inputs().returnBossVote(0)==-1&&r.party.inputs().returnBossVote(1)==-1&&!r.floor.locked,
                            "fresh JVM never persists a half-vote");
                    r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                    r.party.refreshVision();eligible(r,id);oneVote(r,seat,id);start(r,seat,id);battle(r,seat);
                }else if("read-fight".equals(mode)){
                    check(r.floor.locked&&GreatShoperSmoke.boss(r).coopPhase()==1&&r.party.votedReturnBoss()==-1
                            &&GoldCurseSmoke.curse(r.party.heroes()[0])!=null&&GoldCurseSmoke.curse(r.party.heroes()[1])!=null,
                            "fresh JVM restores committed actual fight and both native curses, no transient votes");
                    r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);battle(r,seat);
                }else{
                    id=prepare(r,seat);cancelled(r,seat,id);oneVote(r,seat,id);
                    if("write-vote".equals(mode)){try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}}
                    else{
                        start(r,seat,id);
                        if("write-fight".equals(mode)){try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}}
                        else battle(r,seat);
                    }
                }
            }
            System.out.println("PASS actual GreatShoper return consent seat="+seat+" "+mode);
        }
    }

    public static final class GreatShoperSmoke {
        static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper boss(CoopGeneratedRun r){
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper)
                    return (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper)m;
            throw new AssertionError("actual native GreatShoper");
        }
        static int gold(CoopGeneratedRun r){
            int n=0;for(Heap h:r.floor.heaps.valueList())for(Item i:h.items)if(i instanceof com.shatteredpixel.shatteredpixeldungeon.items.Gold)n+=i.quantity();
            return n;
        }
        static int lore(CoopGeneratedRun r){
            int n=0;for(Heap h:r.floor.heaps.valueList())for(Item i:h.items)
                if(i instanceof com.shatteredpixel.shatteredpixeldungeon.items.journal.RegionLorePage.Backs
                        &&"shopkeeper".equals(((com.shatteredpixel.shatteredpixeldungeon.items.journal.RegionLorePage.Backs)i).page()))n++;
            return n;
        }
        static int door(CoopGeneratedRun r,boolean top){return 7+(top?25:37)*r.floor.width();}
        static int goldStacks(CoopGeneratedRun r){
            int n=0;for(Heap h:r.floor.heaps.valueList())for(Item i:h.items)if(i instanceof com.shatteredpixel.shatteredpixeldungeon.items.Gold)n++;
            return n;
        }
        static java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss> children(CoopGeneratedRun r){
            java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss> out=new java.util.ArrayList<>();
            java.util.HashSet<Integer> positions=new java.util.HashSet<>();
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss){
                check(Actor.findById(m.id())==m&&r.floor.insideMap(m.pos)&&r.floor.passable[m.pos]&&!r.floor.pit[m.pos]
                        &&positions.add(m.pos)&&Actor.findChar(m.pos)==m&&!CoopParty.isRewardBoss(m),
                        "actual unique original phase subject placement and no independent ash");
                out.add((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss)m);
            }
            return out;
        }
        static void wave(CoopGeneratedRun r,int phase){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper m=boss(r);
            java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss> a=children(r);
            check(m.coopPhase()==phase&&a.size()==2&&m.HP==500&&Char.hasProp(m,Char.Property.IMMOVABLE),
                    "actual native phase "+phase+" body health/immobility and two subjects");
            Bundle state=new Bundle();m.storeInBundle(state);
            java.util.HashSet<Integer> ids=new java.util.HashSet<>();
            ids.add(state.getInt("coop_subject_a"));ids.add(state.getInt("coop_subject_b"));
            int types=0;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss b:a){
                check(ids.contains(b.id()),"actual persistent native phase subject identity");
                if(b instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.GoldElemental)types|=1;
                if(b instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.MonkMaster)types|=2;
                if(b instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.GoldGolem)types|=4;
                if(b instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.Thymor)types|=8;
                Actor.rebaseCoopActor(b,1000);
            }
            check(types==(phase==2?3:12),"actual original subject types for each native stage");
        }
        static void setup(CoopGeneratedRun r,int seat){
            GoldCurseSmoke.reachCity(r,seat);GoldMonkSmoke.reducePressure(r);CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];h.HP=h.HT=p.HP=p.HT=2000;
            int c=GoldMonkSmoke.center(r);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper m=
                    new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper();
            ((com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel)r.floor).coopRegisterSubject(m,c,1000);
            check(m.coopPhase()==1&&m.HP==1500&&CoopParty.isRewardBoss(m),"actual registered original boss, entry gate remains closed");
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c+2);
            // Diagnostic floor lock only. Production NPC cannot yet invoke
            // this optional fight; body mechanics use the actual native floor.
            r.floor.locked=true;r.party.lockMembers(true);
            Level.set(door(r,true),Terrain.LOCKED_DOOR);Level.set(door(r,false),Terrain.LOCKED_DOOR);
            Dungeon.gold=100000;
            GoldCurseSmoke.attach(h,.25f);GoldCurseSmoke.attach(p,.75f);
            m.aggro(h);r.party.refreshVision();
        }
        static void firstPhase(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper m=boss(r);
            int gold=gold(r),mobCount=r.floor.mobs.size(),ash=CoopTenguSmoke.countAsh(r);
            Actor.rebaseCoopActor(m,0);GoldCurseSmoke.waitDue(r,m);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&m.coopPhase()==1
                    &&Math.abs(m.cooldown()-1f)<.001f&&gold(r)==gold+200&&m.enemy()==h,
                     "actual first native original ranged turn and physical 200 gold cd="+m.cooldown()+" gold="+gold(r)+" before="+gold+" enemy="+m.enemy()+" target="+h);
            check(r.floor.mobs.size()==mobCount+1,"actual native first summon selects one random DK subject");
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob a:r.floor.mobs)if(a!=m)Actor.rebaseCoopActor(a,1000);
            // Occupy both preferred stage pedestals; the original summons
            // must use legal free cells and neither hero should be pushed.
            int[] pedestal=com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel.pedestals;
            for(int i=0;i<2;i++){
                int destination=pedestal[i==0?0:3];Hero target=i==0?h:p;
                if(Actor.findChar(destination)==null)CoopFirstShopSmoke.moveFixture(r,target,destination);
            }
            int hcell=h.pos,pcell=p.pos;Char occupiedA=Actor.findChar(pedestal[0]),occupiedB=Actor.findChar(pedestal[3]);
            check(occupiedA!=null&&occupiedB!=null,"both original phase2 pedestals actually occupied");
            CoopDM300Smoke.event(r,()->{
                // Actual capped native damage; never assign phase or boss HP.
                h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor.class).removeTime(50);
                p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor.class).removeTime(50);
                float a=GoldMonkSmoke.left(h),b=GoldMonkSmoke.left(p);int hp=m.HP;
                m.damage(900,h,DamageTag.PHYSICAL);
                check(m.HP==hp-150&&Math.abs(GoldMonkSmoke.left(h)-a-49.5f)<.001f
                        &&Math.abs(GoldMonkSmoke.left(p)-b-49.5f)<.001f,"actual native 150 cap and both 0.33 lock allowances hp="+hp+"->"+m.HP+" debts="+a+"->"+GoldMonkSmoke.left(h)+","+b+"->"+GoldMonkSmoke.left(p));
                for(int n=0;m.coopPhase()==1;n++){
                    check(n<15,"native threshold crosses after legal capped hits");
                    m.damage(900,h,DamageTag.PHYSICAL);
                }
                check(h.pos==hcell&&p.pos==pcell&&Actor.findChar(pedestal[0])==occupiedA&&Actor.findChar(pedestal[3])==occupiedB
                        &&CoopTenguSmoke.countAsh(r)==ash,
                        "native stage transition neither moves seated hero nor issues premature ash");
            });
            wave(r,2);
        }
        static void barrier(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper m=boss(r);
            int hp=m.HP,shield=m.shielding();
            CoopDM300Smoke.event(r,()->m.damage(900,h,DamageTag.PHYSICAL));
            check(m.HP==hp&&m.shielding()==shield,"native phase2/3 invulnerability retains body and barrier");
            Actor.rebaseCoopActor(m,0);GoldCurseSmoke.waitDue(r,m);
            int before=m.shielding(),stacks=goldStacks(r);
            check(before<750,"native barrier threshold diagnostic");
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&m.shielding()==before+stacks*10,
                    "actual native physical gold stacks add ten shield without consuming gold");
            Actor.rebaseCoopActor(m,1000);
        }
        static void killSubjects(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int ash=CoopTenguSmoke.countAsh(r);
            java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss> a=children(r);
            check(a.size()==2,"actual original paired subjects");
            int he=h.exp,pe=p.exp,hl=h.lvl,pl=p.lvl;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper main=boss(r);int phase=main.coopPhase();
            for(int i=0;i<a.size();i++){
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss b=a.get(i);
                CoopDM300Smoke.event(r,()->{
                    for(int n=0;b.isAlive();n++){check(n<16,"actual capped subject health damage");b.damage(900,h,DamageTag.PHYSICAL);}
                    check(Actor.findById(b.id())==null&&!r.floor.mobs.contains(b),"actual original phase actor native death");
                });
                if(i==0){
                    Actor.rebaseCoopActor(main,0);GoldCurseSmoke.waitDue(r,main);
                    check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&main.coopPhase()==phase&&children(r).size()==1,
                            "one actual native subject death never releases protected phase");
                    Actor.rebaseCoopActor(main,1000);
                }
            }
            check(children(r).isEmpty()&&CoopTenguSmoke.countAsh(r)==ash&&h.exp==he&&p.exp==pe&&h.lvl==hl&&p.lvl==pl,
                    "actual native zero-XP and zero independent ash for both subjects");
        }
        static void nextPhase(CoopGeneratedRun r,int seat){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper m=boss(r);
            killSubjects(r,seat);
            Actor.rebaseCoopActor(m,0);GoldCurseSmoke.waitDue(r,m);
            int a=r.party.heroes()[seat].pos,b=r.party.heroes()[1-seat].pos;
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&m.coopPhase()==3
                    &&r.party.heroes()[seat].pos==a&&r.party.heroes()[1-seat].pos==b,
                    "actual native phase3 spawns new subjects without overwriting either seat");
            wave(r,3);
        }
        static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper.FallingGoldBuff falling(CoopGeneratedRun r){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper m=boss(r);
            java.util.Set<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper.FallingGoldBuff> all=
                    m.buffs(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper.FallingGoldBuff.class);
            check(all.size()==1,"actual unique delayed gold warning");
            return all.iterator().next();
        }
        static void goldWarnings(CoopGeneratedRun r){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper.FallingGoldBuff fall=falling(r);
            java.util.HashSet<Integer> cells=new java.util.HashSet<>();
            for(int c:fall.warningCells())check(r.floor.insideMap(c)&&!r.floor.solid[c]&&cells.add(c),"actual unique legal native falling cell");
            check(cells.size()>2,"actual random native falling area");
            for(int slot=0;slot<2;slot++){
                CoopWorldJournal.Frame f=r.driver.journal().snapshot(slot);int[] data=f.hazards();
                java.util.HashSet<Integer> visible=new java.util.HashSet<>();
                for(int i=0;i<data.length;i+=2)if((data[i+1]&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper.FALLING_GOLD_WARNING_MASK)!=0)visible.add(data[i]);
                for(int c:cells)check(visible.contains(c)==f.renderFov()[c],"only recipient-visible actual falling gold warning");
            }
        }
        static void finalPhase(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper m=boss(r);
            killSubjects(r,seat);
            // Position an actual legal target adjacent to the boss; an actual
            // original knockback is resolved before its falling area is marked.
            int at=-1,destination=-1;
            for(int d:com.watabou.utils.PathFinder.NEIGHBOURS8){
                boolean legal=true;
                for(int n=1;n<=3;n++){
                    int c=m.pos+n*d;Char occupant=Actor.findChar(c);
                    if(!r.floor.insideMap(c)||!r.floor.passable[c]||r.floor.pit[c]||r.floor.traps.get(c)!=null
                            ||occupant!=null&&occupant!=h)legal=false;
                }
                if(legal){at=m.pos+d;destination=m.pos+3*d;break;}
            }
            check(at>=0,"native actual boss has an open two-cell knockback trajectory");
            CoopFirstShopSmoke.moveFixture(r,h,at);
            if(r.floor.distance(p.pos,m.pos)<=1)CoopFirstShopSmoke.moveFixture(r,p,GoldMonkSmoke.center(r));
            int peerCell=p.pos,hp=m.HP+m.shielding();m.aggro(h);
            Actor.rebaseCoopActor(m,0);GoldCurseSmoke.waitDue(r,m);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&m.coopPhase()==4
                    &&!Char.hasProp(m,Char.Property.IMMOVABLE)&&p.pos==peerCell&&h.pos==destination&&h.pos!=p.pos
                    &&m.HP+m.shielding()<=hp-25&&Math.abs(m.cooldown()-3f)<.001f,
                    "actual native phase4 2t + 25 self-damage + original actor action");
            check(Math.abs(falling(r).cooldown()-2f)<.001f,"actual native two-tick falling gold warning");
            goldWarnings(r);
            Actor.rebaseCoopActor(m,1000); // isolate the already scheduled real delayed field
        }
        static void arrangeFallVictims(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper.FallingGoldBuff fall=falling(r);
            goldWarnings(r);
            int a=-1,b=-1,c=-1;
            for(int cell:fall.warningCells())if(r.floor.passable[cell]&&!r.floor.pit[cell]
                    &&((com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel)r.floor).coopArenaCell(cell)
                    &&!r.floor.invalidHeroPos(cell)&&Actor.findChar(cell)==null){
                if(a<0)a=cell;else if(b<0)b=cell;else if(c<0)c=cell;
            }
            check(a>=0&&b>=0&&c>=0,"actual warning contains distinct available target and empty drop cells");
            CoopFirstShopSmoke.moveFixture(r,h,a);CoopFirstShopSmoke.moveFixture(r,p,b);
            Buff.detach(h,Paralysis.class);Buff.detach(p,Paralysis.class);
            r.party.refreshVision();
        }
        static void fallingDamage(CoopGeneratedRun r,int seat){
            arrangeFallVictims(r,seat);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper m=boss(r);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper.FallingGoldBuff fall=falling(r);
            GoldCurseSmoke.waitDue(r,fall);int before=gold(r),hp=m.HP,ownHP=h.HP+h.shielding(),peerHP=p.HP+p.shielding();
            // Native falling gold rolls Random.Int(20), including a legal zero.
            // The older 5777 seed rolls zero for the second occupant on the
            // generated D24 return route's warning layout. Use a positive-hit
            // fixture seed (its first 96 bounded-20 draws are nonzero), so
            // both health-loss assertions exercise actual damaging impacts.
            Random.pushGenerator(5837L);
            try{
                check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&m.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper.FallingGoldBuff.class)==null
                        &&h.buff(Paralysis.class)!=null&&p.buff(Paralysis.class)!=null&&m.HP==hp&&gold(r)>before
                        &&h.HP+h.shielding()<ownHP&&p.HP+p.shielding()<peerHP&&r.party.bothActive(),
                        "actual native delayed gold damage both heroes, exempts boss, drops physical gold once on empty cells");
            }finally{Random.popGenerator();}
        }
        static int totalExperience(Hero h){
            int xp=h.exp;for(int lvl=1;lvl<h.lvl;lvl++)xp+=Hero.maxExp(lvl);return xp;
        }
        static void finish(CoopGeneratedRun r,int seat){finish(r,seat,false,false);}
        static void finish(CoopGeneratedRun r,int seat,boolean downed,boolean self){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper m=boss(r);
            check(m.coopPhase()==4&&r.floor.locked&&GoldCurseSmoke.curse(h)!=null&&GoldCurseSmoke.curse(p)!=null,
                    "actual native final body still locks full party");
            if(downed){
                Ankh a=AnkhSmoke.get(p,true);if(a!=null)a.detach(p.belongings.backpack);
                UnblessedSmoke.die(p);
                check(r.party.life(1-seat)==CoopParty.Life.DOWNED&&r.party.suspended(GoldCurseSmoke.curse(p)),
                        "actual downed member carries suspended native curse before victory life="+r.party.life(1-seat)+" hp="+p.HP+" curse="+GoldCurseSmoke.curse(p)+" suspended="+r.party.suspended(GoldCurseSmoke.curse(p)));
            }
            int before=gold(r),ash=CoopTenguSmoke.countAsh(r),id=m.id(),pages=lore(r);double score=Statistics.bossScores[6];
            check(m.EXP==50&&h.lvl<m.maxLvl&&p.lvl<m.maxLvl,"original body XP and eligible diagnostic avatars");
            int ownXP=totalExperience(h),peerXP=totalExperience(p);
            com.shatteredpixel.shatteredpixeldungeon.journal.Journal.loadGlobal();
            int pageDelta=com.shatteredpixel.shatteredpixeldungeon.journal.Document.BACKS.isPageFound("shopkeeper")?0:1;
            if(self){
                CoopDM300Smoke.event(r,()->{
                    for(int n=0;m.HP+m.shielding()>10;n++){
                        check(n<60&&m.isAlive(),"actual capped damage approaches native self-damage threshold");
                        m.damage(Math.min(150,m.HP+m.shielding()-10),h,DamageTag.PHYSICAL);
                    }
                    check(m.isAlive()&&m.HP+m.shielding()>0,"final body survives legitimate hits");
                });
                m.aggro(h);Actor.rebaseCoopActor(m,0);GoldCurseSmoke.waitDue(r,m);
                check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&Actor.findById(id)==null&&!r.floor.mobs.contains(m),
                        "actual original scheduled 25 self-damage completes encounter");
                for(Actor actor:Actor.all())if(actor instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper.FallingGoldBuff)
                    check(((Buff)actor).target!=m,"self-death clears newly scheduled native falling warning");
                CoopDM300Smoke.event(r,()->m.die(h)); // duplicate callback cannot pay twice
            }else CoopDM300Smoke.event(r,()->{
                for(int n=0;m.isAlive();n++){check(n<50,"actual final body killed by original capped damage");m.damage(900,h,DamageTag.PHYSICAL);}
                check(Actor.findById(id)==null&&!r.floor.mobs.contains(m),"actual final native boss actor retirement");
                m.die(h); // stale duplicate callback must not pay twice
            });
            check(gold(r)==before+114514&&CoopTenguSmoke.countAsh(r)==ash+1&&Statistics.bossScores[6]==score+10000
                    &&lore(r)==pages+pageDelta&&!r.floor.locked&&r.floor.map[door(r,true)]==Terrain.DOOR&&r.floor.map[door(r,false)]==Terrain.DOOR
                    &&GoldCurseSmoke.curse(h)==null&&GoldCurseSmoke.curse(p)==null
                    &&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor.class)==null
                    &&p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor.class)==null
                    &&totalExperience(h)==ownXP+50&&totalExperience(p)==peerXP+(downed?0:50)
                    &&(downed?r.party.life(seat)==CoopParty.Life.ACTIVE&&r.party.life(1-seat)==CoopParty.Life.DOWNED:r.party.bothActive())
                    &&CoopEndgameSmoke.amuletCount(r)==1,
                    "actual one final gold reward/one ash/one score increment, both curse locks end, physical Amulet unchanged");
            r.checkpoint();
        }
        public static int[] networkFixture(CoopGeneratedRun r,int seat){
            setup(r,seat);firstPhase(r,seat);barrier(r,seat);nextPhase(r,seat);finalPhase(r,seat);
            arrangeFallVictims(r,seat);
            return new int[]{boss(r).id(),r.party.heroes()[0].pos,r.party.heroes()[1].pos};
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-greatshoper-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopYogBossSmoke.restore(Paths.get(args[2]))){
                if("read2".equals(mode)){wave(r,2);barrier(r,seat);nextPhase(r,seat);finalPhase(r,seat);fallingDamage(r,seat);finish(r,seat);}
                else if("read4".equals(mode)){check(boss(r).coopPhase()==4,"actual restored final phase");fallingDamage(r,seat);finish(r,seat);}
                else{
                    setup(r,seat);firstPhase(r,seat);
                    if("write2".equals(mode)){
                        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
                    }else{
                        barrier(r,seat);nextPhase(r,seat);finalPhase(r,seat);
                        if("write4".equals(mode)){
                            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
                        }else{fallingDamage(r,seat);finish(r,seat,"downed".equals(mode),"self".equals(mode));}
                    }
                }
            }
            System.out.println("PASS actual native cooperative GreatShoper core phase chain seat="+seat+" "+mode);
        }
    }

    /** Endgame deliberately cannot acquire the one physical Amulet while an
     * ACTIVE owner still needs to return to a retained floor. A LOST owner can
     * spectate a genuine finish/ascent without forfeiting or moving their pack. */
    public static final class UnblessedTerminalSmoke {
        private static final com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type UP=
                com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_ENTRANCE;
        private static final com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type DOWN=
                com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT;
        private static com.shatteredpixel.shatteredpixeldungeon.items.Amulet amulet(CoopGeneratedRun r){
            for(Heap h:r.floor.heaps.valueList())if(h.peek() instanceof com.shatteredpixel.shatteredpixeldungeon.items.Amulet)
                return (com.shatteredpixel.shatteredpixeldungeon.items.Amulet)h.peek();
            throw new AssertionError("actual original final floor Amulet");
        }
        private static void collect(CoopGeneratedRun r,Hero peer,Item amulet){
            int at=UnblessedCustodySmoke.cell(r.floor,amulet);
            CoopFirstShopSmoke.moveFixture(r,peer,at);int handle=-1,slot=r.party.slotOf(peer);
            for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(slot).visibleHeaps)
                if(heap.cell==at&&(heap.pickupSlotMask&(1<<slot))!=0)handle=heap.itemHandle;
            check(handle>0&&r.party.availableAmulet(peer,amulet),"actual terminal native capability");
            UnblessedCustodySmoke.seq(r);CoopFirstShopSmoke.act(r,peer,Kind.PICKUP_ITEM,handle);
            check(r.party.amuletHolder()==slot&&peer.belongings.contains(amulet)
                    &&Statistics.amuletObtained&&!Statistics.gameWon,"one original Amulet and no automatic victory");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];boolean lost=!"recover-finish".equals(mode);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-unblessed-terminal-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopYogBossSmoke.restore(Paths.get(args[2]))){
                check(Dungeon.depth==24&&r.party.bothActive(),"actual generated D24 checkpoint after tested previous bosses");
                Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
                Level old=r.floor;int death=UnblessedCustodySmoke.resurrect(r,seat);
                Item pack=UnblessedCustodySmoke.marker(old,seat);
                CoopYogBossSmoke.descendFromCheckpoint(r,0);CoopYogBossSmoke.enter(r);
                CoopYogBossSmoke.aim(r);CoopYogBossSmoke.finishWarning(r);CoopYogBossSmoke.phases(r);
                check(Dungeon.depth==25&&!r.floor.locked&&UnblessedCustodySmoke.cell(old,pack)==death,
                        "actual D25 boss defeat with original D24 marker retained");
                UnblessedCustodySmoke.travel(r,DOWN);
                Item original=amulet(r);int at=UnblessedCustodySmoke.cell(r.floor,original);
                CoopFirstShopSmoke.moveFixture(r,peer,at);
                check(!r.party.availableAmulet(peer,original)&&!r.party.availableAmulet(h,original)
                        &&!r.party.canVoteFinish(1-seat),"both cannot claim one-way Amulet while living owner has old pack");
                for(int slot=0;slot<2;slot++)for(CoopWorldJournal.HeapView view:r.driver.journal().snapshot(slot).visibleHeaps)
                    if(view.cell==at)check(view.pickupSlotMask==0,"real authority publishes no false Amulet pickup capability");
                if(lost){
                    UnblessedSmoke.die(h);UnblessedSmoke.waitThrough(r,seat);
                    check(r.party.life(seat)==CoopParty.Life.LOST&&h.belongings.lostInventory()
                            &&UnblessedCustodySmoke.cell(old,pack)==death,"repeat native death retains actual old pack");
                }else{
                    UnblessedCustodySmoke.travel(r,UP);UnblessedCustodySmoke.travel(r,UP);
                    check(r.floor==old&&UnblessedCustodySmoke.cell(old,pack)==death,"actual reverse stairs remain available before unique Amulet");
                    UnblessedCustodySmoke.take(r,seat,death);
                    UnblessedCustodySmoke.travel(r,DOWN);UnblessedCustodySmoke.travel(r,DOWN);
                    check(amulet(r)==original,"same actual physical Amulet after reversible recovery");
                }
                collect(r,peer,original);
                if("lost-ascent".equals(mode)){
                    UnblessedCustodySmoke.travel(r,UP);
                    com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition stair=CoopAscentSmoke.ready(r,UP);
                    check(r.party.canVoteAscent(1-seat,stair.cell())&&!r.party.canVoteAscent(seat,stair.cell()),"only surviving active owner can consent to actual ascent");
                    CoopTransitionSmoke.submit(r,1-seat,Kind.START_ASCENT,stair.cell());
                    check(r.party.votedTransition()==stair&&r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED
                            &&r.party.ascending()&&Dungeon.depth==24&&r.floor==old&&UnblessedCustodySmoke.cell(old,pack)==death,
                            "actual shared optional ascent begins with old spectator marker retained");
                    while(Dungeon.depth>1){
                        peer.HP=peer.HT=2000;
                        UnblessedCustodySmoke.travel(r,UP);
                    }
                    com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition exit=CoopAscentSmoke.ready(r,
                            com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.SURFACE);
                    CoopTransitionSmoke.submit(r,1-seat,Kind.TRANSITION,exit.cell());
                    check(r.driver.advanceOne()==CoopFloorDriver.Result.VICTORY&&r.party.victoryDepth()==1&&r.party.ascending(),
                            "actual surviving hero reaches surface despite previous LOST pack");
                }else{
                    check(r.party.canVoteFinish(1-seat),"surviving member may vote");
                    CoopTransitionSmoke.submit(r,1-seat,Kind.FINISH_RUN,-1);
                    if(!lost){
                        check(!r.party.votedFinish(),"two active players still need both consents");
                        CoopTransitionSmoke.submit(r,seat,Kind.FINISH_RUN,-1);
                    }
                    for(int i=0;!r.party.won();i++){
                        check(i<100,"terminal vote at native boundary");
                        CoopFloorDriver.Result result=r.driver.advanceOne();
                        check(result==CoopFloorDriver.Result.ADVANCED||result==CoopFloorDriver.Result.VICTORY,"native finish");
                    }
                    check(r.party.victoryDepth()==26&&!r.party.ascending(),"actual ordinary endgame");
                }
                check(r.party.won()&&Statistics.gameWon&&r.party.amuletHolder()==1-seat&&r.driver.due()==null
                        &&(lost?UnblessedCustodySmoke.cell(old,pack)==death&&h.belongings.lostInventory()
                        :UnblessedCustodySmoke.cell(old,pack)<0&&!h.belongings.lostInventory())
                        &&CoopEndgameSmoke.amuletCount(r)==1,"no orphan/unlocked spectator marker at terminal authority");
                r.checkpoint();
                System.out.println("PASS actual D24 outstanding marker terminal policy seat="+seat+" "+mode);
            }
        }
    }

    /** Custody after real unblessed revival: native hazards and real retained-floor backtracking. */
    public static final class UnblessedCustodySmoke {
        private static void seq(CoopGeneratedRun r){
            CoopTransitionSmoke.seq=Math.max(CoopTransitionSmoke.seq,
                    Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1)));
        }
        public static int resurrect(CoopGeneratedRun r,int seat){
            int death=UnblessedSmoke.fixture(r,seat,true,false);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];int used=Statistics.ankhsUsed,other=peer.pos;
            UnblessedSmoke.confirm(r,seat,false);UnblessedSmoke.waitThrough(r,seat);
            UnblessedSmoke.revived(r,seat,death,other,used,false);seq(r);return death;
        }
        private static com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack marker(Level floor,int owner){
            com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack found=null;
            for(Heap heap:floor.heaps.valueList())for(Item item:heap.items)if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack){
                check(found==null,"exactly one actual physical marker expected");
                found=(com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack)item;
            }
            return found;
        }
        private static int cell(Level floor,Item marker){
            for(Heap heap:floor.heaps.valueList())if(heap.items.contains(marker))return heap.pos;
            return -1;
        }
        private static void moveAway(CoopGeneratedRun r,Hero h,int from){
            int selected=-1;
            for(int c=0;c<r.floor.length();c++)if(r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.pit[c]
                    &&r.floor.distance(c,from)>3&&r.floor.traps.get(c)==null&&Actor.findChar(c)==null
                    &&r.floor.getTransition(c)==null){selected=c;break;}
            check(selected>=0,"safe fixture away from native hazard");
            CoopFirstShopSmoke.moveFixture(r,h,selected);
        }
        private static void executeTrap(CoopGeneratedRun r,com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap trap){
            Actor.addDelayed(new Actor(){
                {actPriority=VFX_PRIO;}
                @Override protected boolean act(){trap.activate();Actor.remove(this);return true;}
            },0);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual scheduled native hazard activation");
        }
        private static void hazard(CoopGeneratedRun r,int seat,int death){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack pack=marker(r.floor,seat);
            check(pack!=null&&cell(r.floor,pack)==death,"actual original death marker");
            moveAway(r,h,death);moveAway(r,peer,death);
            final Level floor=r.floor;
            Heap heap=r.floor.heaps.get(death);
            Item scroll=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify();heap.drop(scroll);
            heap.burn();check(!heap.items.contains(scroll)&&heap.items.contains(pack),"native fire burns ordinary scroll but not unique marker");
            Item meat=new com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat();heap.drop(meat);
            heap.freeze();check(!heap.items.contains(meat)&&heap.items.contains(pack),"native cold converts ordinary meat but not unique marker");
            Item ration=new com.shatteredpixel.shatteredpixeldungeon.items.food.Food();heap.drop(ration);
            heap.explode();check(!heap.items.contains(ration)&&heap.items.contains(pack),"native explosion destroys ordinary ration but not marker");
            Item gold=new com.shatteredpixel.shatteredpixeldungeon.items.Gold(11);heap.drop(gold);
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap pit=new com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap();pit.pos=death;
            executeTrap(r,pit);
            for(int n=0;n<500;n++){
                boolean active=false;for(Hero hero:r.party.heroes())if(hero.buff(com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap.DelayedPit.class)!=null)active=true;
                if(!active)break;
                if(r.driver.due() instanceof Hero)CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)r.driver.due()),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
            java.util.ArrayList<Item> dropped=Dungeon.droppedItems.get(Dungeon.chasmDropKeyForLocation(Dungeon.depth,Dungeon.branch));
            check(r.floor==floor&&cell(floor,pack)==death&&dropped!=null&&dropped.contains(gold)&&!dropped.contains(pack),
                    "actual delayed native pitfall moves ordinary loot to chasm, preserves exact floor-bound marker");
            for(int i=0;i<12&&cell(floor,pack)==death;i++){
                com.shatteredpixel.shatteredpixeldungeon.levels.traps.TeleportationTrap trap=new com.shatteredpixel.shatteredpixeldungeon.levels.traps.TeleportationTrap();trap.pos=death;
                com.watabou.utils.Random.pushGenerator(5891L+i);
                try{executeTrap(r,trap);}finally{com.watabou.utils.Random.popGenerator();}
            }
            int moved=cell(floor,pack);check(moved>=0&&moved!=death,"actual native random item teleport moves unique marker once safely");
            moveAway(r,h,moved);moveAway(r,peer,moved);
            int destination=-1;
            for(int c=0;c<floor.length();c++)if(c!=moved&&floor.distance(c,moved)>1
                    &&com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack.canMoveTopForCoop(floor.heaps.get(moved),c)
                    &&Actor.findChar(c)==null){destination=c;break;}
            check(destination>=0,"safe connected gateway destination");
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.GatewayTrap gate=new com.shatteredpixel.shatteredpixeldungeon.levels.traps.GatewayTrap();
            gate.pos=moved;Bundle data=new Bundle();gate.storeInBundle(data);data.put("tele_pos",destination);gate.restoreFromBundle(data);
            executeTrap(r,gate);
            check(cell(floor,pack)==destination,"actual native fixed gateway moves same physical marker safely");
            take(r,seat,destination);
        }
        private static void collision(CoopGeneratedRun r,int seat,int death){
            Hero a=r.party.heroes()[seat],b=r.party.heroes()[1-seat];
            Item first=marker(r.floor,seat);
            CoopFirstShopSmoke.moveFixture(r,b,death);UnblessedSmoke.die(b);
            check(r.party.ankhOfferToken(1-seat)>0,"second owner death on existing marker still receives lawful offer");
            UnblessedSmoke.confirm(r,1-seat,false);UnblessedSmoke.waitThrough(r,1-seat);
            check(a.belongings.lostInventory()&&b.belongings.lostInventory(),"both actual native inventory locks exist");
            int firstCell=cell(r.floor,first),secondCell=-1;
            com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack second=null;
            for(Heap heap:r.floor.heaps.valueList())for(Item item:heap.items)if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack&&item!=first){
                check(second==null,"one second marker");second=(com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack)item;secondCell=heap.pos;
            }
            check(firstCell==death&&secondCell>=0&&secondCell!=firstCell
                    &&second.canRecoverForCoop(b,secondCell)&&!second.canRecoverForCoop(a,secondCell),
                    "second actual native pack uses nearest safe distinct heap rather than burying first owner");
            moveAway(r,a,firstCell);moveAway(r,b,firstCell);
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.GatewayTrap gate=new com.shatteredpixel.shatteredpixeldungeon.levels.traps.GatewayTrap();
            gate.pos=firstCell;Bundle data=new Bundle();gate.storeInBundle(data);data.put("tele_pos",secondCell);gate.restoreFromBundle(data);
            executeTrap(r,gate);
            check(cell(r.floor,first)==firstCell&&cell(r.floor,second)==secondCell,"native gateway cannot stack two protected markers");
            r.checkpoint();
            pickupMarker(r,seat,firstCell);
            check(!a.belongings.lostInventory()&&b.belongings.lostInventory()&&cell(r.floor,second)==secondCell,
                    "first recovery leaves peer's actual physical marker and lock");
            pickupMarker(r,1-seat,secondCell);
            check(!b.belongings.lostInventory()&&marker(r.floor,seat)==null,"second recovery clears only second lock");
        }
        private static void pickupMarker(CoopGeneratedRun r,int seat,int at){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            CoopFirstShopSmoke.moveFixture(r,h,at);int id=-1;
            for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(seat).visibleHeaps)if(heap.cell==at)id=heap.itemHandle;
            check(id>0,"actual owner-visible ground marker");seq(r);
            CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,id,0,true);
            check(!h.belongings.lostInventory()&&h.belongings.armor()!=null&&h.belongings.weapon()!=null,
                    "actual native marker pickup restores owner");
        }
        private static void take(CoopGeneratedRun r,int seat,int at){
            pickupMarker(r,seat,at);
            check(!r.party.heroes()[1-seat].belongings.lostInventory()&&marker(r.floor,seat)==null,
                    "ordinary single-marker recovery only owner");
        }
        public static void travel(CoopGeneratedRun r,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type t){
            seq(r);CoopTransitionSmoke.clearThreats(r);
            com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition stair=CoopTransitionSmoke.stair(r.floor,t);
            CoopTransitionSmoke.place(r,stair);CoopTransitionSmoke.untilHero(r);CoopTransitionSmoke.vote(r,stair);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED,"actual reversible native stair keeps retained-floor marker custody");
        }
        private static void repeat(CoopGeneratedRun r,int seat,int death){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            check(h.belongings.lostInventory(),"prior actual resurrection still locks inventory");
            int used=Statistics.ankhsUsed;
            UnblessedSmoke.die(h);
            check(r.party.life(seat)==CoopParty.Life.DOWNED&&r.party.ankhOfferToken(seat)==0,
                    "second death while prior physical marker outstanding does not create second resurrection offer");
            UnblessedSmoke.waitThrough(r,seat);
            check(r.party.life(seat)==CoopParty.Life.LOST&&h.belongings.lostInventory()&&Statistics.ankhsUsed==used,
                    "repeat death retains prior marker and never consumes another Ankh");
            Level original=r.floor;
            Item pack=marker(original,seat);
            travel(r,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT);
            check(r.party.life(seat)==CoopParty.Life.LOST&&h.belongings.lostInventory()&&cell(original,pack)==death
                    &&marker(r.floor,seat)==null,"survivor proceeds with original backpack retained on old floor and no duplicate");
            r.checkpoint();
            travel(r,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_ENTRANCE);
            check(r.floor==original&&cell(r.floor,pack)==death&&r.party.life(seat)==CoopParty.Life.LOST,
                    "reversible stair returns original marker without accidentally resurrecting spectator");
        }
        private static void voluntaryPit(CoopGeneratedRun r,int seat,int death){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            Item pack=marker(r.floor,seat);Level floor=r.floor;
            int cell=CoopTransitionSmoke.CoopPitSmoke.fixture(r,1-seat);
            check(r.party.canVoteFall(0,cell)&&r.party.canVoteFall(1,cell),"outstanding pack can remain on retained floor during voluntary fall");
            seq(r);CoopTransitionSmoke.untilHero(r);
            CoopTransitionSmoke.submit(r,seat,Kind.PIT_DESCENT,cell);
            check(r.party.votedFallCell()<0,"one vote never moves locked owner");
            CoopTransitionSmoke.submit(r,1-seat,Kind.PIT_DESCENT,cell);
            check(r.party.votedFallCell()==cell&&r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED
                    &&Dungeon.depth==2&&r.floor!=floor&&cell(floor,pack)==death&&marker(r.floor,seat)==null
                    &&h.belongings.lostInventory(),"actual native consensual fall retains old physical owner marker");
            for(int i=0;h.buff(com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm.Falling.class)!=null
                    ||peer.buff(com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm.Falling.class)!=null;i++){
                check(i<500,"actual landing actor");
                Actor due=r.driver.due();
                if(due instanceof Hero)CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
            r.checkpoint();
            travel(r,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_ENTRANCE);
            check(Dungeon.depth==1&&r.floor==floor&&cell(floor,pack)==death,"actual reciprocal entrance reaches original physical pack");
            take(r,seat,death);
        }
        public static int[] wireFixture(CoopGeneratedRun r,int seat){
            int death=resurrect(r,seat);
            travel(r,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT);
            int entrance=CoopTransitionSmoke.stair(r.floor,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_ENTRANCE).cell();
            travel(r,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_ENTRANCE);
            com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition exit=CoopTransitionSmoke.stair(r.floor,
                    com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT);
            CoopTransitionSmoke.place(r,exit);CoopTransitionSmoke.untilHero(r);
            check(marker(r.floor,seat)!=null&&r.party.heroes()[seat].belongings.lostInventory(),"actual retained marker and owner lock ready for TCP staircase");
            return new int[]{exit.cell(),entrance,death};
        }
        private static void merchant(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],buyer=r.party.heroes()[1-seat];
            for(int depth=1;depth<4;depth++)travel(r,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT);
            check(Dungeon.depth==4,"real original regular fourth floor");
            int death=resurrect(r,seat);Level original=r.floor;Item pack=marker(original,seat);
            UnblessedSmoke.die(h);UnblessedSmoke.waitThrough(r,seat);
            check(r.party.life(seat)==CoopParty.Life.LOST&&h.belongings.lostInventory(),"actual repeat death before recovery");
            travel(r,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT);
            check(Dungeon.depth==5,"actual native boss floor");
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob boss=null;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)if(CoopParty.isRewardBoss(m)){boss=m;break;}
            check(boss!=null&&boss.isAlive(),"actual native original boss");
            CoopFirstShopSmoke.moveFixture(r,buyer,CoopTransitionSmoke.adjacent(r.floor,boss.pos));
            CoopFirstShopSmoke.damageBoss(r,boss,buyer,1);
            check(r.floor.locked,"actual native arena locked");
            CoopFirstShopSmoke.damageBoss(r,boss,buyer,10000);
            check(!boss.isAlive()&&!r.floor.locked,"actual terminal boss native death unseals arena");
            int ash=CoopFirstShopSmoke.findDrop(r,com.shatteredpixel.shatteredpixeldungeon.items.quest.SoulEmberSeal.class);
            int key=CoopFirstShopSmoke.findDrop(r,com.shatteredpixel.shatteredpixeldungeon.items.keys.WornKey.class);
            seq(r);CoopFirstShopSmoke.moveFixture(r,buyer,ash);CoopFirstShopSmoke.act(r,buyer,Kind.PICKUP_ASH,-1);
            CoopFirstShopSmoke.moveFixture(r,buyer,key);CoopFirstShopSmoke.act(r,buyer,Kind.PICKUP_KEY,-1);
            int lock=-1;for(int c=0;c<r.floor.length();c++)if(r.floor.map[c]==Terrain.LOCKED_EXIT){lock=c;break;}
            check(lock>=0,"actual locked boss exit");
            CoopFirstShopSmoke.moveFixture(r,buyer,CoopTransitionSmoke.adjacent(r.floor,lock));
            CoopFirstShopSmoke.act(r,buyer,Kind.UNLOCK,lock);
            check(r.floor.map[lock]==Terrain.UNLOCKED_EXIT,"actual key opens exit");
            travel(r,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT);
            check(Dungeon.depth==6&&r.party.ledger().seals()==1&&h.belongings.lostInventory(),"actual shop arrival retains old owner lock and boss credit");
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper shop=null;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper){shop=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper)m;break;}
            check(shop!=null,"actual generated shop");
            CoopTransitionSmoke.clearThreats(r);
            CoopFirstShopSmoke.moveFixture(r,buyer,CoopTransitionSmoke.adjacent(r.floor,shop.pos));
            if(Dungeon.gold<500){
                r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.Gold(500-Dungeon.gold),buyer.pos);
                CoopFirstShopSmoke.act(r,buyer,Kind.PICKUP_GOLD,-1);
            }
            int gold=Dungeon.gold;CoopFirstShopSmoke.act(r,buyer,Kind.RECALL,shop.id());
            check(r.party.life(seat)==CoopParty.Life.ACTIVE&&h.belongings.lostInventory()&&h.HP==(int)Math.ceil(h.HT*.5)
                    &&Dungeon.gold==gold-500&&r.party.ledger().seals()==0&&cell(original,pack)==death,
                    "actual paid merchant recall revives same locked inventory without unlocking/moving old marker");
            travel(r,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_ENTRANCE);
            travel(r,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_ENTRANCE);
            check(Dungeon.depth==4&&r.floor==original&&cell(r.floor,pack)==death,"actual reverse stairs reach original native pack");
            take(r,seat,death);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-unblessed-custody-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    Hero h=r.party.heroes()[seat];
                    check(Dungeon.depth==2&&h.belongings.lostInventory()&&marker(r.floor,seat)==null,"fresh JVM preserves lock on different current floor");
                    travel(r,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_ENTRANCE);
                    Item pack=marker(r.floor,seat);check(pack!=null,"retained prior floor has actual unique marker after restore");
                    take(r,seat,cell(r.floor,pack));
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start("pit".equals(mode)?CoopTransitionSmoke.CoopPitSmoke.SEED:123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                if("merchant".equals(mode))merchant(r,seat);
                else if("stale".equals(mode)){
                    int death=UnblessedSmoke.fixture(r,seat,true,true);
                    Hero h=r.party.heroes()[seat];Ankh a=AnkhSmoke.get(h,false);
                    long seq=r.party.inputs().lastSequence(seat)+1;
                    check(r.party.inputs().submit(seat,seq,r.party.inputs().epoch(),Kind.ANKH_CONFIRM,0,0),
                            "private selection accepted while physical proof is valid");
                    a.detach(h.belongings.backpack); // fault fixture: actual reserved item removed by an unsupported future path.
                    check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED
                            &&r.driver.journal().snapshot(seat).event.type==CoopWorldJournal.EventType.REJECTED_BOUNDARY
                            &&r.driver.journal().snapshot(seat).event.inputSequence==seq&&r.party.life(seat)==CoopParty.Life.LOST
                            &&r.party.ankhOfferToken(seat)==0&&r.party.ankhOfferToken(1-seat)>0&&!r.party.failed(),
                            "invalid physical offer cannot deadlock both-downed room");
                }else{
                    int death=resurrect(r,seat);
                    if("pit".equals(mode))voluntaryPit(r,seat,death);
                    else if("hazard".equals(mode))hazard(r,seat,death);
                    else if("collision".equals(mode))collision(r,seat,death);
                    else if("repeat".equals(mode))repeat(r,seat,death);
                    else if("write".equals(mode)){
                        Level first=r.floor;Item pack=marker(first,seat);
                        travel(r,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT);
                        check(Dungeon.depth==2&&marker(r.floor,seat)==null&&cell(first,pack)==death
                                &&r.party.heroes()[seat].belongings.lostInventory(),"active owner can use ordinary stair without moving or unlocking original pack");
                        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                    }
                }
            }
            System.out.println("PASS native unblessed marker custody "+mode+" owner seat="+seat);
        }
    }
}
