package com.shatteredpixel.shatteredpixeldungeon.actors;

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

}
