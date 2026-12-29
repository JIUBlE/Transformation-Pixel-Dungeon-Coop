package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import com.watabou.utils.Bundle;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;

public final class CoopRogueSmoke {
    static CloakOfShadows cloak(Hero h){
        CloakOfShadows c=h.belongings.getItem(CloakOfShadows.class);
        check(h.heroClass==HeroClass.ROGUE&&h.belongings.artifact==c&&h.quickSlots().getItem(0)==c
                &&h.belongings.weapon instanceof Dagger&&c!=null,"real rogue class and own equipped cloak");
        return c;
    }
    static void toggle(CoopGeneratedRun r, Hero h, CloakOfShadows c, boolean valid){
        CoopEquipmentSmoke.act(r,h,Kind.TOGGLE_CLOAK,handle(r,h,c),0,valid);
        if(valid)check(r.driver.journal().snapshot(r.party.slotOf(h)).event.kind==Kind.TOGGLE_CLOAK,"native toggle receipt");
    }
    static void untilCharge(CoopGeneratedRun r,CloakOfShadows c,int goal){
        for(int i=0;i<2000&&c.coopCharge()!=goal;i++)CoopWandAreaSmoke.next(r);
        check(c.coopCharge()==goal,"finite native charge");
    }
    public static void main(String[] args)throws Exception{
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-rogue-"),"0.3.2fix1",1006);
        String mode=args[0];
        if("read".equals(mode)){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[1]))){
                Bundle root=store.read(),v=root.getBundle("cloak_verify");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    for(int i=0;i<2;i++){
                        Hero h=r.party.heroes()[i];CloakOfShadows c=cloak(h);
                        check(c.coopCloaked()&&h.invisible==1&&c.coopCharge()==v.getInt("charge"+i)
                                &&h.buff(CloakOfShadows.cloakRecharge.class).id()==v.getInt("passive"+i)
                                &&h.buff(CloakOfShadows.cloakStealth.class).id()==v.getInt("active"+i),"same personal active/passive actors after JVM restart");
                    }
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero owner=r.party.heroes()[1];CloakOfShadows c=cloak(owner);
                    toggle(r,owner,c,true);
                    check(!c.coopCloaked()&&owner.invisible==0&&r.party.heroes()[0].invisible==1,"resumed personal cancellation only");
                    System.out.println("PASS restored both original cloak actors and independent cancellation");
                }
            }
            return;
        }
        boolean save="write".equals(mode);
        int slot=save?1:Integer.parseInt(mode);
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[slot],other=r.party.heroes()[1-slot];CloakOfShadows c=cloak(h),d=cloak(other);
            check(c!=d&&c.coopCharge()==3&&d.coopCharge()==3,"two distinct original finite cloaks");
            CoopEquipmentSmoke.act(r,other,Kind.TOGGLE_CLOAK,handle(r,h,c),0,false);
            Buff.affect(h,MagicImmune.class,10);toggle(r,h,c,false);h.buff(MagicImmune.class).detach();
            toggle(r,h,c,true);
            check(h.invisible==1&&other.invisible==0&&c.coopCloaked()&&!d.coopCloaked()&&r.driver.recovery(slot).kind==Kind.TOGGLE_CLOAK,"own native cloak and one action debt");
            untilCharge(r,c,2);check(d.coopCharge()==3,"no cross-player charge drain");
            toggle(r,other,d,true);
            check(other.invisible==1&&h.invisible==1,"both active");
            if(save){
                Bundle root=r.checkpoint(),v=new Bundle();
                for(int i=0;i<2;i++){
                    Hero owner=r.party.heroes()[i];CloakOfShadows cloak=cloak(owner);
                    v.put("charge"+i,cloak.coopCharge());v.put("passive"+i,owner.buff(CloakOfShadows.cloakRecharge.class).id());v.put("active"+i,owner.buff(CloakOfShadows.cloakStealth.class).id());
                }
                root.put("cloak_verify",v);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[1]))){store.write(root);}
                System.out.println("PASS saved both active and passive cloak actors");return;
            }
            // Native melee attack reveals only the attacking hero, not its partner.
            int center=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,center-1);CoopFirstShopSmoke.moveFixture(r,other,center-w);
            Rat rat=CoopWandAreaSmoke.rat(r,center,500,500);
            CoopEquipmentSmoke.act(r,h,Kind.ATTACK,rat.id(),0,true);
            check(!c.coopCloaked()&&h.invisible==0&&d.coopCloaked()&&other.invisible==1,"melee reveals actual attacker");
            toggle(r,other,d,true);
            check(!d.coopCloaked()&&other.invisible==0,"manual cancellation");
            c.clearBattleCharge();toggle(r,h,c,false);
            untilCharge(r,c,1);check(c.coopCharge()==1&&r.party.heroes()[slot].buff(CloakOfShadows.cloakRecharge.class)!=null,"native passive recharge");
            System.out.println("PASS native rogue slot="+slot+" gear, forged/immune/empty rejection, charge, dual stealth, own melee reveal, recharge");
        }
    }

    /** Explicit future-class equipment fixtures; class entry gates stay closed.
     * Verifies the actual item-bound actors and personal armor scaling without
     * claiming that Shuriken Box shooting, drones or slime planting are exposed. */
    public static final class FutureClassPrerequisites {
        private static com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact artifact(Hero h,int relative){
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact a=(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact)h.belongings.artifact;
            check(relative==0?a instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Shuriken_Box
                    :a instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool,"native equipped artifact fixture");
            return a;
        }
        private static Buff recharge(Hero h,int relative){
            Buff b=relative==0?h.buff(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Shuriken_Box.shurikenRecharge.class)
                    :h.buff(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.toolRecharge.class);
            check(b!=null&&b.target==h,"item-bound recharge actor attached to actual owner");return b;
        }
        static void armor(Hero h,Hero p){
            com.shatteredpixel.shatteredpixeldungeon.items.armor.SlimeArmor own=new com.shatteredpixel.shatteredpixeldungeon.items.armor.SlimeArmor(),
                    other=new com.shatteredpixel.shatteredpixeldungeon.items.armor.SlimeArmor();
            own.identify(false);other.identify(false);
            check(own.collect(h.belongings.backpack)&&other.collect(p.belongings.backpack),"personal armor fixtures");
            int a=h.lvl,b=p.lvl;
            h.lvl=3;p.lvl=15;
            check(own.level()==1&&other.level()==3,"slime level uses item owner, never global primary");
            HeroClass cls=h.heroClass;int strength=h.STR;
            h.heroClass=HeroClass.SLIMEGIRL;h.STR=9;
            check(own.STRReq(0)==9,"slime armor strength requirement uses the actual slime owner");
            h.heroClass=cls;h.STR=strength;h.lvl=a;p.lvl=b;
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-class-prereq-"),"0.3.2fix1",1006);
            if("write".equals(args[1]))try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                CoopTransitionSmoke.clearThreats(r);
                Hero owner=r.party.heroes()[slot],partner=r.party.heroes()[1-slot];
                owner.belongings.artifact=new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Shuriken_Box();
                partner.belongings.artifact=new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool();
                armor(owner,partner);
                for(int rel=0;rel<2;rel++){
                    Hero h=r.party.heroes()[rel==0?slot:1-slot];
                    com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact a=artifact(h,rel);
                    a.identify(false);a.clearBattleCharge();a.activate(h);h.quickSlots().setSlot(0,a);
                    check(a.getArtifactCharge()==0,"empty meter fixture");recharge(h,rel);
                }
                for(int i=0;i<6000&&(artifact(owner,0).getArtifactCharge()==0||artifact(partner,1).getArtifactCharge()==0);i++)CoopWandAreaSmoke.next(r);
                check(artifact(owner,0).getArtifactCharge()>0&&artifact(partner,1).getArtifactCharge()>0,"both owned native recharge actors actually produce charge");
                Bundle state=r.checkpoint(),proof=new Bundle();
                for(int rel=0;rel<2;rel++){
                    Hero h=r.party.heroes()[rel==0?slot:1-slot];
                    Buff b=recharge(h,rel);proof.put("id"+rel,b.id());proof.put("cooldown"+rel,b.cooldown());proof.put("charge"+rel,artifact(h,rel).getArtifactCharge());
                }
                state.put("classPrereqProof",proof);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(state);}
                System.out.println("PASS native future class artifact passive recharge and armor owner isolation seat="+slot);
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                Bundle state=store.read(),proof=state.getBundle("classPrereqProof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                    for(int rel=0;rel<2;rel++){
                        Hero h=r.party.heroes()[rel==0?slot:1-slot];Buff b=recharge(h,rel);
                        check(b.id()==proof.getInt("id"+rel)&&Math.abs(b.cooldown()-proof.getFloat("cooldown"+rel))<.001f
                                &&artifact(h,rel).getArtifactCharge()==proof.getFloat("charge"+rel)&&h.quickSlots().getItem(0)==artifact(h,rel),"exact persisted native actor and charge/quickslot");
                    }
                    System.out.println("PASS fresh JVM future class artifact actors restore seat="+slot);
                }
            }
        }
    }

    /** Starter choices and progression. The public class gate stays closed;
     * this explicit fixture enables native Freeman class state for the tested owner. */
    public static final class FreemanStarterSmoke {
        public static void fixture(CoopGeneratedRun r,int slot,boolean both){
            CoopTransitionSmoke.clearThreats(r);
            int c=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,r.party.heroes()[slot],c-1);
            CoopFirstShopSmoke.moveFixture(r,r.party.heroes()[1-slot],c+1);
            for(int n=0;n<(both?2:1);n++){
                Hero h=r.party.heroes()[n==0?slot:1-slot];
                if(h.heroClass!=HeroClass.FREEMAN){
                    h.heroClass=HeroClass.FREEMAN;h.talents.clear();
                    com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.initClassTalents(h);
                    check(new com.shatteredpixel.shatteredpixeldungeon.items.SpecialPackage().collect(h.belongings.backpack),"explicit native starter package fixture");
                }
                h.upLevel(15);
            }
            r.party.refreshVision();
        }
        private static com.shatteredpixel.shatteredpixeldungeon.items.SpecialPackage pkg(Hero h){
            return h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.SpecialPackage.class);
        }
        private static void choose(CoopGeneratedRun r,Hero h,int choice){
            com.shatteredpixel.shatteredpixeldungeon.items.SpecialPackage p=pkg(h);int id=handle(r,h,p);check(p.coopChoiceAllowed(h),"private package permission");
            CoopEquipmentSmoke.act(r,h,Kind.PACKAGE_CHOOSE,id,choice,true);
            check(h.coopPackageChoice()==choice&&pkg(h)==null&&h.cooldown()==0,"exact one native package and zero-time choice");
            check(r.driver.journal().snapshot(r.party.slotOf(h)).event.targetId==-1,"no private item handle in event");
            CoopEquipmentSmoke.act(r,h,Kind.PACKAGE_CHOOSE,id,choice,false);
        }
        private static com.shatteredpixel.shatteredpixeldungeon.items.Item take(CoopGeneratedRun r,Hero h,Class<?> expected){
            com.shatteredpixel.shatteredpixeldungeon.items.Heap heap=r.floor.heaps.get(h.pos);check(heap!=null&&heap.peek().getClass()==expected,"native exact reward type");com.shatteredpixel.shatteredpixeldungeon.items.Item reward=heap.peek();
            int id=ground(r,h.pos);check(id>0,"real public physical reward handle");
            int quantity=reward.quantity(),before=0;
            for(com.shatteredpixel.shatteredpixeldungeon.items.Item item:h.belongings.backpack)if(item.getClass()==expected)before+=item.quantity();
            CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,id,0,true);
            int after=0;for(com.shatteredpixel.shatteredpixeldungeon.items.Item item:h.belongings.backpack)if(item.getClass()==expected)after+=item.quantity();
            check(after==before+quantity&&(!reward.stackable?h.belongings.contains(reward):true),"picked exact physical reward units");return reward;
        }
        private static void progression(CoopGeneratedRun r,Hero h,Hero p){
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent T1=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.POTENTIAL_1;
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent T6=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.POTENTIAL_6;
            int before=com.shatteredpixel.shatteredpixeldungeon.Dungeon.talent_item;
            CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,T1.ordinal()+1,0,true);
            check(h.pointsInTalent(T1)==1&&p.pointsInTalent(T1)==0&&com.shatteredpixel.shatteredpixeldungeon.Dungeon.talent_item==before+1,"one native first potential reward, owner only");
            take(r,h,com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis.class);
            CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,T1.ordinal()+1,0,false);
            CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,T1.ordinal()+1,1,true);
            check(com.shatteredpixel.shatteredpixeldungeon.Dungeon.talent_item==before+1,"tier one second rank does not mint another scroll");
            CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,T6.ordinal()+1,0,true);
            CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,T6.ordinal()+1,1,true);
            check(com.shatteredpixel.shatteredpixeldungeon.Dungeon.talent_item==before+3&&h.pointsInTalent(T6)==2,"native third-tier two-rank reward");
            com.shatteredpixel.shatteredpixeldungeon.items.Heap heap=r.floor.heaps.get(h.pos);
            check(heap!=null&&heap.peek() instanceof com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis&&heap.peek().quantity()==2,"two physical native metamorphosis scrolls");
            take(r,h,com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis.class);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]),choice=Integer.parseInt(args[1]);String mode=args[2];boolean actual=args.length>4&&args[4].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-freeman-starter-"),"0.3.2fix1",1006);
            if("write".equals(mode)){
                HeroClass a=actual?HeroClass.FREEMAN:HeroClass.MAGE,b=a;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,a,b)){
                    fixture(r,slot,true);Hero h=r.party.heroes()[slot],p=r.party.heroes()[1-slot];
                    int hId=handle(r,h,pkg(h)),pId=handle(r,p,pkg(p));check(hId!=pId,"distinct exact packages");
                    CoopEquipmentSmoke.act(r,p,Kind.PACKAGE_CHOOSE,hId,choice,false);
                    choose(r,h,choice);check(pkg(p)!=null&&p.coopPackageChoice()==0,"partner package and ledger untouched");
                    switch(choice){
                        case 1:{
                            com.shatteredpixel.shatteredpixeldungeon.items.Item seal=take(r,h,com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal.class);
                            int s=handle(r,h,seal),foreign=handle(r,p,p.belongings.armor),own=handle(r,h,h.belongings.armor);
                            CoopEquipmentSmoke.act(r,h,Kind.AFFIX_SEAL,s,foreign,false);
                            CoopEquipmentSmoke.act(r,h,Kind.AFFIX_SEAL,s,own,true);
                            check(h.belongings.armor.checkSeal()==seal&&p.belongings.armor.checkSeal()==null,"original item affixed to owner's armor");break;
                        }
                        case 2:take(r,h,com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff.class);break;
                        case 3:{
                            com.shatteredpixel.shatteredpixeldungeon.items.Item cloak=take(r,h,CloakOfShadows.class);CoopEquipmentSmoke.equip(r,h,cloak,CoopEquipment.ARTIFACT);
                            toggle(r,h,(CloakOfShadows)cloak,true);check(h.invisible==1&&p.invisible==0,"native package cloak active");break;
                        }
                        case 4:take(r,h,com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow.class);break;
                        case 5:check(h.hasMartialMastery()&&!p.hasMartialMastery()&&h.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon.Charger.class)!=null,"personal martial mastery and native charger");break;
                        case 6:{
                            com.shatteredpixel.shatteredpixeldungeon.items.Item tome=take(r,h,com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome.class);CoopEquipmentSmoke.equip(r,h,tome,CoopEquipment.ARTIFACT);
                            check(((com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome)tome).coopCastAllowed(h,com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.GuidingLight.INSTANCE),"physical package tome original spell");break;
                        }
                    }
                    if(choice==3||choice==6){choose(r,p,choice);com.shatteredpixel.shatteredpixeldungeon.items.Heap heap=r.floor.heaps.get(p.pos);check(heap!=null&&heap.peek() instanceof com.shatteredpixel.shatteredpixeldungeon.items.Gold&&heap.peek().quantity()==100,"native single world artifact claim yields exactly 100 gold duplicate compensation");}
                    else choose(r,p,5);
                    check(p.coopPackageChoice()==(choice==3||choice==6?choice:5),"independent choices");
                    progression(r,h,p);
                    check(com.shatteredpixel.shatteredpixeldungeon.Statistics.specialPackageChoice==0,"legacy solo statistics unchanged");
                    if(!actual){for(Hero hero:r.party.heroes()){hero.heroClass=HeroClass.MAGE;hero.talents.clear();com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.initClassTalents(hero);}}
                    Bundle state=r.checkpoint();Bundle proof=new Bundle();proof.put("owner",choice);proof.put("peer",p.coopPackageChoice());state.put("freemanProof",proof);
                    try(CoopRoomStore st=new CoopRoomStore(Paths.get(args[3]))){st.write(state);}
                    System.out.println("PASS native starter choice, exclusion, progression, exact rewards, checkpoint seat="+slot+" choice="+choice+" actual="+actual);
                }
            }else try(CoopRoomStore st=new CoopRoomStore(Paths.get(args[3]))){
                Bundle state=st.read(),proof=state.getBundle("freemanProof");try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                    Hero h=r.party.heroes()[slot],p=r.party.heroes()[1-slot];
                    check(h.coopPackageChoice()==proof.getInt("owner")&&p.coopPackageChoice()==proof.getInt("peer")&&pkg(h)==null&&pkg(p)==null,"persisted independent exact one-time claims");
                    if(actual)check(h.heroClass==HeroClass.FREEMAN&&p.heroClass==HeroClass.FREEMAN&&h.pointsInTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.POTENTIAL_6)==2,"actual persisted original talent points");
                    check(h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis.class).quantity()==3,"actual collected original reward scrolls persisted");
                    System.out.println("PASS fresh JVM private starter claims and physical rewards seat="+slot+" choice="+choice+" actual="+actual);
                }
            }
        }
    }
    /** Base-model QUICK_TOOL remains a genuine native item/actor, not a simulated drone. */
    public static final class QuickToolSmoke {
        private static final Talent QUICK=Talent.QUICK_TOOL;
        private static int tid(){return QUICK.ordinal()+1;}
        private static InstructionTool tool(Hero h){return h.belongings.getItem(InstructionTool.class);}
        private static Buff recharge(Hero h){return h.buff(InstructionTool.toolRecharge.class);}
        public static void fixture(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);
            int center=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            for(Hero actor:r.party.heroes()){
                actor.upLevel(15);
                // Future class fixture only. Base-model drones use no unaudited subclass talent.
                actor.heroClass=HeroClass.DM400;actor.subClass=HeroSubClass.AT400;
                actor.talents.clear();Talent.initClassTalents(actor);Talent.initSubclassTalents(actor);
                InstructionTool t=new InstructionTool();t.identify(false);
                check(t.collect(actor.belongings.backpack)&&recharge(actor)==null,"initial physical tool in backpack, inactive without rank");
                ScrollOfUpgrade scroll=new ScrollOfUpgrade();scroll.identify(false);
                check(scroll.collect(actor.belongings.backpack),"native upgrade scroll fixture");
            }
            CoopFirstShopSmoke.moveFixture(r,h,center-1);CoopFirstShopSmoke.moveFixture(r,p,center-w);
            r.party.refreshVision();
        }
        private static void act(CoopGeneratedRun r,Hero h,Kind action,int id,int quantity,boolean valid){
            CoopEquipmentSmoke.act(r,h,action,id,quantity,valid);
        }
        private static void rank(CoopGeneratedRun r,Hero h,int rank){act(r,h,Kind.UPGRADE_TALENT,tid(),rank,true);}
        private static float partial(InstructionTool t){Bundle b=new Bundle();t.storeInBundle(b);return b.getFloat("partialcharge");}
        private static void tick(CoopGeneratedRun r){
            Actor due=r.driver.due();
            if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
            CoopFloorDriver.Result result=r.driver.advanceOne();
            check(result==CoopFloorDriver.Result.ADVANCED||result==CoopFloorDriver.Result.NEED_INPUT,"native scheduler advance");
        }
        private static void nextBuff(CoopGeneratedRun r,Hero h){
            for(int i=0;i<2000;i++){
                Actor due=r.driver.due();tick(r);if(due==recharge(h))return;
            }
            throw new AssertionError("native tool recharge due");
        }
        private static InstructionTool.Drone make(CoopGeneratedRun r,Hero owner,Hero peer){
            InstructionTool t=tool(owner);int charge=t.coopCharge(),cost=t.coopProductionCost(owner);
            long actions=owner.actionSpendCount();
            act(r,owner,Kind.DRONE_MAKE,handle(r,owner,t),0,true);
            java.util.ArrayList<InstructionTool.Drone> ds=InstructionTool.coopDrones(owner);
            check(t.coopCharge()==charge-cost&&owner.actionSpendCount()==actions+1&&owner.cooldown()==1f&&!ds.isEmpty(),
                    "native manufacture spends exact owner meter and one action");
            InstructionTool.Drone d=ds.get(ds.size()-1);
            check(d.summonOwner()==owner&&Actor.findById(d.id())==d&&d.HP==3+(int)(owner.HT*.33f)
                    &&!InstructionTool.coopDrones(peer).contains(d),"real native ally and owner scaling");
            return d;
        }
        private static void transition(CoopGeneratedRun r,LevelTransition.Type type){
            CoopTransitionSmoke.clearThreats(r);LevelTransition stair=CoopTransitionSmoke.stair(r.floor,type);
            CoopTransitionSmoke.place(r,stair);CoopTransitionSmoke.untilHero(r);CoopTransitionSmoke.vote(r,stair);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED,"actual two-seat stair vote");
        }
        private static void save(CoopGeneratedRun r,int seat,String path)throws Exception{
            fixture(r,seat);Hero a=r.party.heroes()[seat],b=r.party.heroes()[1-seat];
            InstructionTool t=tool(a),p=tool(b);
            check(!t.coopToolAllowed(a)&&!p.coopToolAllowed(b),"rank zero cannot use packed tool");
            rank(r,a,0);Buff original=recharge(a);
            check(t.coopMakeAllowed(a)&&original.target==a&&recharge(b)==null&&!p.coopMakeAllowed(b),"only first owner activates");
            rank(r,b,0);rank(r,b,1);rank(r,b,2);
            check(recharge(b).target==b&&b.buffs(InstructionTool.toolRecharge.class).size()==1,"three ranks still one owner actor");
            act(r,a,Kind.DRONE_MAKE,handle(r,b,p),0,false);
            InstructionTool.Drone own=make(r,a,b),peer=make(r,b,a);
            float before=partial(t);nextBuff(r,a);float gain=partial(t)-before;
            before=partial(p);nextBuff(r,b);float peerGain=partial(p)-before;
            check(Math.abs(gain-0.25f/80f)<.0001f&&Math.abs(peerGain-0.75f/80f)<.0001f,
                    "actual native rank one and three recharge tick rates, got "+gain+" and "+peerGain);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.HungerKnightTalentSeal seal=
                    Buff.affect(a,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.HungerKnightTalentSeal.class);
            seal.add(QUICK);before=partial(t);
            nextBuff(r,a);
            check(!t.coopToolAllowed(a)&&recharge(a)==original&&partial(t)==before,"sealed talent pauses, not destroys native recharge actor");
            seal.detach();
            check(t.coopToolAllowed(a)&&recharge(a)==original,"release resumes same actor");
            act(r,a,Kind.DRONE_RECYCLE,handle(r,a,t),peer.id(),false);
            act(r,a,Kind.DRONE_GUIDE,handle(r,a,t),b.pos,false);
            long spend=a.actionSpendCount();
            act(r,a,Kind.DRONE_GUIDE,handle(r,a,t),a.pos,true);
            check(a.actionSpendCount()==spend+1&&a.cooldown()==0f,"native directive is a zero-time action");
            // Actual recycle followed by remanufacture, with exact own refund.
            int charge=t.coopCharge();
            act(r,a,Kind.DRONE_RECYCLE,handle(r,a,t),own.id(),true);
            check(t.coopCharge()==charge+1&&Actor.findById(own.id())==null&&Actor.findById(peer.id())==peer,"native healthy recycle returns one charge, only own drone removed");
            own=make(r,a,b);
            // Park native followers for the fixture's direct hero placements
            // during item handoff. Real floor migration resets follow commands.
            own.state=own.PASSIVE;peer.state=peer.PASSIVE;
            ScrollOfUpgrade scroll=a.belongings.getItem(ScrollOfUpgrade.class),other=b.belongings.getItem(ScrollOfUpgrade.class);
            act(r,a,Kind.DRONE_UPGRADE,handle(r,a,t),handle(r,b,other),false);
            int quantity=scroll.quantity(),level=t.level();
            act(r,a,Kind.DRONE_UPGRADE,handle(r,a,t),handle(r,a,scroll),true);
            check(t.level()==level+2&&count(a,ScrollOfUpgrade.class)==quantity-1&&tool(b).level()==0
                    &&b.belongings.contains(other),"one exact scroll upgrades only selected tool twice");
            CoopEquipmentSmoke.equip(r,a,t,CoopEquipment.ARTIFACT);
            check(a.buffs(InstructionTool.toolRecharge.class).size()==1&&t.isEquipped(a),"equipped tool one recharge actor");
            CoopEquipmentSmoke.remove(r,a,t);
            check(a.buffs(InstructionTool.toolRecharge.class).size()==1&&t.coopToolAllowed(a)&&!t.isEquipped(a),"unequipped tool remains active");
            int at=a.pos,peerAt=b.pos;
            act(r,a,Kind.DROP_ITEM,handle(r,a,t),1,true);
            check(recharge(a)==null&&!a.belongings.contains(t)&&Actor.findById(own.id())==own&&own.summonOwner()==a,"drop detaches charge, does not transfer existing drones");
            int park=CoopTransitionSmoke.adjacent(r.floor,at);
            CoopFirstShopSmoke.moveFixture(r,a,park);CoopFirstShopSmoke.moveFixture(r,b,at);
            act(r,b,Kind.PICKUP_ITEM,ground(r,at),0,false);
            check(!b.belongings.contains(t)&&b.buffs(InstructionTool.toolRecharge.class).size()==1,"deny duplicate unique native tool");
            CoopFirstShopSmoke.moveFixture(r,b,peerAt);
            act(r,b,Kind.DROP_ITEM,handle(r,b,p),1,true);
            check(recharge(b)==null,"peer tool detached");
            CoopFirstShopSmoke.moveFixture(r,b,at);
            act(r,b,Kind.PICKUP_ITEM,ground(r,at),0,true);
            check(t.coopToolAllowed(b)&&!t.coopToolAllowed(a)&&own.summonOwner()==a&&recharge(b).target==b,"physical tool changes owner, actual drones remain owned by builder");
            act(r,b,Kind.DROP_ITEM,handle(r,b,t),1,true);
            CoopFirstShopSmoke.moveFixture(r,b,peerAt);
            act(r,b,Kind.PICKUP_ITEM,ground(r,peerAt),0,true);
            CoopFirstShopSmoke.moveFixture(r,a,at);
            act(r,a,Kind.PICKUP_ITEM,ground(r,at),0,true);
            check(a.buffs(InstructionTool.toolRecharge.class).size()==1&&a.belongings.contains(t)&&t.coopToolAllowed(a),"new correct actor after round-trip transfer");
            int idA=own.id(),idB=peer.id();com.shatteredpixel.shatteredpixeldungeon.levels.Level old=r.floor;
            transition(r,LevelTransition.Type.REGULAR_EXIT);
            check(!old.mobs.contains(own)&&!old.mobs.contains(peer)&&r.floor.mobs.contains(own)&&r.floor.mobs.contains(peer)
                    &&Actor.findById(idA)==own&&Actor.findById(idB)==peer&&own.summonOwner()==a&&peer.summonOwner()==b,
                    "native intelligent drone actually migrates with its own player, no old-floor duplicate");
            // Save with original supported class pair. The complete talent layout
            // and item/actor state are persisted without opening future-class admission.
            for(int i=0;i<2;i++){
                Hero h=r.party.heroes()[i];h.heroClass=i==0?HeroClass.WARRIOR:HeroClass.MAGE;h.subClass=HeroSubClass.NONE;
                // Explicit test-only mapping into the original supported class,
                // so the native serializer restores the physical backpack state.
                h.metamorphedTalents.put(i==0?Talent.HOLD_FAST:Talent.DESPERATE_POWER,QUICK);
            }
            CoopTransitionSmoke.clearThreats(r);CoopTransitionSmoke.untilHero(r);
            Bundle state=r.checkpoint(),proof=new Bundle();
            for(int i=0;i<2;i++){
                Hero h=r.party.heroes()[i];InstructionTool u=tool(h);Buff buff=recharge(h);
                proof.put("actor"+i,buff.id());proof.put("cool"+i,buff.cooldown());proof.put("charge"+i,u.coopCharge());
                proof.put("cap"+i,u.coopCap());proof.put("partial"+i,partial(u));
                InstructionTool.Drone d=InstructionTool.coopDrones(h).get(0);
                proof.put("drone"+i,d.id());proof.put("hp"+i,d.HP);
            }
            state.put("quickToolProof",proof);try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(state);}
            System.out.println("PASS native QUICK_TOOL rank, manufacture, direction, recycling, scroll, transfer and cross-floor actor migration seat="+seat);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-quick-tool-"),"0.3.2fix1",1006);
            if(args[1].equals("write")){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){save(r,seat,args[2]);}
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                Bundle state=store.read(),proof=state.getBundle("quickToolProof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                    for(int i=0;i<2;i++){
                        Hero h=r.party.heroes()[i];InstructionTool t=tool(h);Buff buff=recharge(h);
                        check(h.hasTalent(QUICK)&&t.coopToolAllowed(h)&&!t.isEquipped(h)&&buff!=null&&buff.target==h
                                &&buff.id()==proof.getInt("actor"+i)&&Math.abs(buff.cooldown()-proof.getFloat("cool"+i))<.001f
                                &&t.coopCharge()==proof.getInt("charge"+i)&&t.coopCap()==proof.getInt("cap"+i)
                                &&Math.abs(partial(t)-proof.getFloat("partial"+i))<.00001f,"exact native backpack actor and meter from fresh JVM");
                        InstructionTool.Drone d=(InstructionTool.Drone)Actor.findById(proof.getInt("drone"+i));
                        check(d!=null&&d.summonOwner()==h&&d.HP==proof.getInt("hp"+i)&&r.floor.mobs.contains(d),"same real migrated actor restored");
                        r.party.inputs().setConnected(i,true);
                    }
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    transition(r,LevelTransition.Type.REGULAR_ENTRANCE);
                    for(int i=0;i<2;i++){
                        Hero h=r.party.heroes()[i];
                        check(InstructionTool.coopDrones(h).size()==1&&InstructionTool.coopDrones(h).get(0).id()==proof.getInt("drone"+i),"exact single drone returned on revisiting start floor");
                    }
                    Hero h=r.party.heroes()[seat];InstructionTool t=tool(h);int id=proof.getInt("drone"+seat);
                    int charge=t.coopCharge();
                    act(r,h,Kind.DRONE_RECYCLE,handle(r,h,t),id,true);
                    check(Actor.findById(id)==null&&t.coopCharge()==Math.min(charge+1,t.coopCap()),"real post-restart recycle");
                    System.out.println("PASS fresh JVM native backpack recharge identity, meter, migration return and recycle seat="+seat);
                }
            }
        }
    }

}
