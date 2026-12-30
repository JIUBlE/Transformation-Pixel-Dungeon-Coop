package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.badlogic.gdx.utils.JsonReader;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.OneSword;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.ally.AuxiliaryDrone;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.items.*;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.*;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Shuriken_Box;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Wakizashi;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import java.nio.file.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.act;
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

    /** Starter choices and progression, including the actual native Freeman class now admitted. */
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
        // Controlled progress only: native two independent DM400 starters;
        // actual physical Mask pickup and authority subclass actions.
        static void nativeMasteries(CoopGeneratedRun r,int seat,HeroSubClass own,HeroSubClass peerClass){
            CoopTransitionSmoke.clearThreats(r);
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            for(Hero h:r.party.heroes()){
                InstructionTool starter=tool(h);
                check(h.heroClass==HeroClass.DM400&&h.belongings.artifact==starter&&starter!=null
                        &&recharge(h)!=null&&recharge(h).target==h&&h.properties().contains(Char.Property.INORGANIC),
                        "native original class artifact, inorganic property and recharge owner");
                h.upLevel(15);
                ScrollOfUpgrade upgrade=new ScrollOfUpgrade();upgrade.identify(false);
                check(upgrade.collect(h.belongings.backpack),"controlled physical upgrade");
            }
            check(tool(owner)!=tool(peer)&&recharge(owner)!=recharge(peer),"two independent original kits");
            int depth=Dungeon.depth;Dungeon.depth=10;
            check(r.party.ledger().registerBoss(10,0,97125),"controlled boss receipt");
            r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.TengusMask(),owner.pos);
            int id=-1;
            for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(seat).visibleHeaps)if(heap.cell==owner.pos)id=heap.itemHandle;
            act(r,owner,Kind.PICKUP_ITEM,id,0,true);Dungeon.depth=depth;
            for(Hero h:r.party.heroes()){
                InstructionTool starter=tool(h);HeroSubClass choice=h==owner?own:peerClass;
                act(r,h,Kind.CHOOSE_SUBCLASS,choice.ordinal()+1,0,true);
                check(h.subClass==choice&&tool(h)==starter,"native mastery selects own subclass without duplicating artifact");
            }
            int center=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,owner,center-1);CoopFirstShopSmoke.moveFixture(r,peer,center-r.floor.width());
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

    /** Actual Rogue starter cloaks: Light Cloak, same-owner handoff and both native buff timers. */
    public static final class LightCloakSmoke {
        private static final Talent LIGHT=Talent.LIGHT_CLOAK;
        private static int tid(){return LIGHT.ordinal()+1;}
        private static CloakOfShadows item(Hero h){return h.belongings.getItem(CloakOfShadows.class);}
        private static Buff recharge(Hero h){return h.buff(CloakOfShadows.cloakRecharge.class);}
        private static Buff stealth(Hero h){return h.buff(CloakOfShadows.cloakStealth.class);}
        private static void act(CoopGeneratedRun r,Hero h,Kind k,int source,int target,boolean ok){CoopEquipmentSmoke.act(r,h,k,source,target,ok);}
        private static void rank(CoopGeneratedRun r,Hero h,int n){act(r,h,Kind.UPGRADE_TALENT,tid(),n,true);}
        private static void tick(CoopGeneratedRun r){
            Actor due=r.driver.due();
            if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
            CoopFloorDriver.Result result=r.driver.advanceOne();
            check(result==CoopFloorDriver.Result.ADVANCED||result==CoopFloorDriver.Result.NEED_INPUT,"native scheduler");
        }
        private static void nextBuff(CoopGeneratedRun r,Buff expected){
            check(expected!=null,"actual native buff");
            for(int i=0;i<1000;i++){Actor due=r.driver.due();tick(r);if(due==expected)return;}
            throw new AssertionError("native cloak buff not scheduled");
        }
        private static float partial(CloakOfShadows c){Bundle state=new Bundle();c.storeInBundle(state);return state.getFloat("partialcharge");}
        private static int turns(Buff b){Bundle state=new Bundle();b.storeInBundle(state);return state.getInt("turnsToCost");}
        private static void separate(CoopGeneratedRun r,Hero a,Hero b){
            int c=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,a,c-1);CoopFirstShopSmoke.moveFixture(r,b,c-r.floor.width());
        }
        public static void fixture(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);
            for(Hero h:r.party.heroes()){
                check(h.heroClass==HeroClass.ROGUE&&h.belongings.artifact==item(h),"real native Rogue starter");
                h.upLevel(15);
                // Test-only early subclass selection; real mastery requires the native mask.
                check(!r.party.masteryUnlocked(),"fixture has not earned the real mask");
                h.subClass=HeroSubClass.FREERUNNER;Talent.initSubclassTalents(h);
                CoopEquipmentSmoke.remove(r,h,item(h));
                check(recharge(h)==null&&!item(h).coopCloakAllowed(h),"rank-zero packed original cloak unavailable");
            }
            separate(r,r.party.heroes()[seat],r.party.heroes()[1-seat]);r.party.refreshVision();
        }
        private static void startSpend(CoopGeneratedRun r,Hero h,CloakOfShadows c){
            int stock=c.coopCharge();
            toggle(r,h,c,true);
            check(h.cooldown()==1f&&stealth(h)!=null&&h.invisible==1,"native start spends one turn, only actual owner invisible");
            nextBuff(r,stealth(h));
            check(c.coopCharge()==stock-1,"one real native stealth upkeep charge");
        }
        private static void cancel(CoopGeneratedRun r,Hero h,CloakOfShadows c){
            toggle(r,h,c,true);
            check(h.cooldown()==0f&&stealth(h)==null&&!c.coopCloaked()&&h.invisible==0,"instant cancellation removes personal native buff");
        }
        private static void checkRecharge(CoopGeneratedRun r,Hero h,CloakOfShadows c,int rank){
            float before=partial(c);int charge=c.coopCharge();
            float expected=(0.75f*rank/3f)/(45f-(c.coopChargeCap()-charge));
            nextBuff(r,recharge(h));
            check(c.coopCharge()==charge&&Math.abs(partial(c)-before-expected)<.0001f,
                    "native fractional backpack recharge rank="+rank);
        }
        private static void checkpoint(CoopGeneratedRun r,int seat,String path)throws Exception{
            fixture(r,seat);Hero a=r.party.heroes()[seat],b=r.party.heroes()[1-seat];
            CloakOfShadows c=item(a),d=item(b);
            act(r,a,Kind.TOGGLE_CLOAK,handle(r,a,c),0,false);
            rank(r,a,0);Buff passive=recharge(a);
            check(c.coopCloakAllowed(a)&&passive.target==a&&recharge(b)==null&&!d.coopCloakAllowed(b),"only invested Rogue receives packed ability");
            rank(r,b,0);rank(r,b,1);rank(r,b,2);
            check(b.buffs(CloakOfShadows.cloakRecharge.class).size()==1,"higher talent ranks keep single native passive");
            act(r,b,Kind.TOGGLE_CLOAK,handle(r,a,c),0,false);
            startSpend(r,a,c);cancel(r,a,c);startSpend(r,b,d);cancel(r,b,d);
            checkRecharge(r,a,c,1);checkRecharge(r,b,d,3);
            // Seal is temporary: do not delete the exact actor.
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.HungerKnightTalentSeal seal=Buff.affect(a,
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.HungerKnightTalentSeal.class);
            seal.add(LIGHT);float before=partial(c);nextBuff(r,recharge(a));
            check(recharge(a)==passive&&partial(c)==before&&!c.coopCloakAllowed(a),"temporary seal pauses native packed recharge");
            seal.detach();check(c.coopCloakAllowed(a)&&recharge(a)==passive,"same actor resumes");
            startSpend(r,a,c);Buff active=stealth(a);int activeId=active.id(),passiveId=passive.id();
            CoopEquipmentSmoke.equip(r,a,c,CoopEquipment.ARTIFACT);
            check(c.isEquipped(a)&&stealth(a)==active&&recharge(a)==passive&&a.invisible==1,"pack->equipped preserves both native actors");
            CoopEquipmentSmoke.remove(r,a,c);
            check(!c.isEquipped(a)&&stealth(a)==active&&recharge(a)==passive&&a.invisible==1
                    &&active.id()==activeId&&passive.id()==passiveId,"equipped->pack preserves same native active/passive identity");
            cancel(r,a,c);
            // Exercise a genuine active cloak drop and physical transfer.
            c.fillBattleCharge();startSpend(r,a,c);
            int at=a.pos,other=b.pos;
            act(r,a,Kind.DROP_ITEM,handle(r,a,c),1,true);
            check(recharge(a)==null&&stealth(a)==null&&a.invisible==0&&!a.belongings.contains(c),"active physical drop ends former owner stealth/recharge");
            int park=CoopTransitionSmoke.adjacent(r.floor,at);
            CoopFirstShopSmoke.moveFixture(r,a,park);CoopFirstShopSmoke.moveFixture(r,b,at);
            act(r,b,Kind.PICKUP_ITEM,ground(r,at),0,false);
            check(!b.belongings.contains(c)&&b.buffs(CloakOfShadows.cloakRecharge.class).size()==1,"duplicate unique cloak rejected");
            CoopFirstShopSmoke.moveFixture(r,b,other);
            act(r,b,Kind.DROP_ITEM,handle(r,b,d),1,true);
            CoopFirstShopSmoke.moveFixture(r,b,at);
            act(r,b,Kind.PICKUP_ITEM,ground(r,at),0,true);
            check(c.coopCloakAllowed(b)&&!c.coopCloaked()&&recharge(b).target==b&&recharge(a)==null,"pickup attaches only new owner's passive, never transfers stealth");
            act(r,b,Kind.DROP_ITEM,handle(r,b,c),1,true);
            CoopFirstShopSmoke.moveFixture(r,b,other);
            act(r,b,Kind.PICKUP_ITEM,ground(r,other),0,true);
            CoopFirstShopSmoke.moveFixture(r,a,at);
            act(r,a,Kind.PICKUP_ITEM,ground(r,at),0,true);
            check(a.belongings.contains(c)&&recharge(a).target==a&&c.coopCloakAllowed(a),"exact physical original cloak returned");
            // Top up explicit test fixture before constructing two mid-stealth save states.
            c.fillBattleCharge();d.fillBattleCharge();toggle(r,a,c,true);toggle(r,b,d,true);
            check(stealth(a)!=null&&stealth(b)!=null,"both independently hidden");
            Bundle state=r.checkpoint(),proof=new Bundle();
            for(int i=0;i<2;i++){
                Hero h=r.party.heroes()[i];CloakOfShadows u=item(h);
                proof.put("passive"+i,recharge(h).id());proof.put("pTime"+i,recharge(h).cooldown());
                proof.put("active"+i,stealth(h).id());proof.put("aTime"+i,stealth(h).cooldown());proof.put("turns"+i,turns(stealth(h)));
                proof.put("charge"+i,u.coopCharge());proof.put("cap"+i,u.coopChargeCap());proof.put("partial"+i,partial(u));
            }
            state.put("lightCloakProof",proof);try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(state);}
            System.out.println("PASS actual Rogue Light Cloak rank, native upkeep/regen, seal, same actor equip conversion and transfer seat="+seat);
        }
        private static void meta(CoopGeneratedRun r,int seat,String path)throws Exception{
            CoopTransitionSmoke.clearThreats(r);
            Hero a=r.party.heroes()[seat],b=r.party.heroes()[1-seat];
            check(a.heroClass==HeroClass.WARRIOR&&b.heroClass==HeroClass.ROGUE,"actual native class pair");
            a.upLevel(15);a.subClass=HeroSubClass.BERSERKER;Talent.initSubclassTalents(a);
            CloakOfShadows c=item(b);CoopEquipmentSmoke.remove(r,b,c);separate(r,a,b);
            int at=b.pos;act(r,b,Kind.DROP_ITEM,handle(r,b,c),1,true);
            CoopFirstShopSmoke.moveFixture(r,b,CoopTransitionSmoke.adjacent(r.floor,at));
            CoopFirstShopSmoke.moveFixture(r,a,at);act(r,a,Kind.PICKUP_ITEM,ground(r,at),0,true);
            check(a.belongings.contains(c)&&!c.coopCloakAllowed(a)&&recharge(a)==null,"physical transferred original cloak only");
            com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis scroll=
                    new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis();
            check(scroll.collect(a.belongings.backpack),"physical native metamorph scroll");
            act(r,a,Kind.READ_TARGET_SCROLL,handle(r,a,scroll),CoopMetamorph.encode(3,Talent.HOLD_FAST.ordinal()+1,Talent.TalentType.ASSIST.ordinal()),true);
            check(r.party.pendingMetamorph(a)!=null,"actual native selection");
            act(r,a,Kind.RESOLVE_PENDING_SCROLL,tid(),r.party.pendingReadToken(a),true);
            rank(r,a,0);
            float multiplier=com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy.artifactChargeMultiplier(a);
            check(Math.abs(multiplier-(1f+.2f/3f))<.0001f&&c.coopCloakAllowed(a)&&recharge(a).target==a,
                    "non-Rogue native general artifact multiplier and actual acquired backpack cloak");
            startSpend(r,a,c);
            Bundle state=r.checkpoint(),proof=new Bundle();
            proof.put("passive",recharge(a).id());proof.put("active",stealth(a).id());
            proof.put("pTime",recharge(a).cooldown());proof.put("aTime",stealth(a).cooldown());
            proof.put("charge",c.coopCharge());proof.put("turns",turns(stealth(a)));
            state.put("lightCloakMetaProof",proof);try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(state);}
            System.out.println("PASS actual non-Rogue metamorph acquisition, transferred original cloak and general charge bonus seat="+seat);
        }
        private static void metaRead(CoopGeneratedRun r,int seat,Bundle proof)throws Exception{
            Hero a=r.party.heroes()[seat];CloakOfShadows c=item(a);
            check(a.heroClass==HeroClass.WARRIOR&&a.hasTalent(LIGHT)&&!c.isEquipped(a)&&c.coopCloakAllowed(a)&&c.coopCloaked()
                    &&a.invisible==1&&recharge(a).id()==proof.getInt("passive")&&stealth(a).id()==proof.getInt("active")
                    &&Math.abs(recharge(a).cooldown()-proof.getFloat("pTime"))<.001f&&Math.abs(stealth(a).cooldown()-proof.getFloat("aTime"))<.001f
                    &&c.coopCharge()==proof.getInt("charge")&&turns(stealth(a))==proof.getInt("turns")
                    &&Math.abs(com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy.artifactChargeMultiplier(a)-(1f+.2f/3f))<.0001f,
                    "fresh JVM actual non-Rogue acquired active/passive cloak and general multiplier");
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
            com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis scroll=
                    new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis();
            check(scroll.collect(a.belongings.backpack),"second physical native metamorph scroll");
            act(r,a,Kind.READ_TARGET_SCROLL,handle(r,a,scroll),CoopMetamorph.encode(3,tid(),Talent.TalentType.ASSIST.ordinal()),true);
            int replacement=r.party.pendingMetamorph(a).choices[0];
            act(r,a,Kind.RESOLVE_PENDING_SCROLL,replacement,r.party.pendingReadToken(a),true);
            check(!a.hasTalent(LIGHT)&&!c.coopCloakAllowed(a)&&recharge(a)==null&&stealth(a)==null&&a.invisible==0
                    &&a.belongings.contains(c)&&com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy.artifactChargeMultiplier(a)==1f,
                    "real native replacement immediately ends obsolete buff and bonus, keeps physical cloak");
            System.out.println("PASS fresh JVM actual non-Rogue native cloak plus real metamorph replacement cleanup seat="+seat);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-light-cloak-"),"0.3.2fix1",1006);
            if(mode.equals("meta")){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.WARRIOR:HeroClass.ROGUE,seat==0?HeroClass.ROGUE:HeroClass.WARRIOR)){meta(r,seat,args[2]);}
            }else if(mode.equals("meta-read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                    Bundle state=store.read();try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){metaRead(r,seat,state.getBundle("lightCloakMetaProof"));}
                }
            }else if(mode.equals("write")){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){checkpoint(r,seat,args[2]);}
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                Bundle state=store.read(),proof=state.getBundle("lightCloakProof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                    for(int i=0;i<2;i++){
                        Hero h=r.party.heroes()[i];CloakOfShadows c=item(h);Buff p=recharge(h),a=stealth(h);
                        check(h.heroClass==HeroClass.ROGUE&&h.hasTalent(LIGHT)&&!c.isEquipped(h)&&c.coopCloakAllowed(h)&&c.coopCloaked()
                                &&h.invisible==1&&h.buffs(CloakOfShadows.cloakRecharge.class).size()==1&&h.buffs(CloakOfShadows.cloakStealth.class).size()==1
                                &&p.target==h&&a.target==h&&p.id()==proof.getInt("passive"+i)&&a.id()==proof.getInt("active"+i)
                                &&Math.abs(p.cooldown()-proof.getFloat("pTime"+i))<.001f&&Math.abs(a.cooldown()-proof.getFloat("aTime"+i))<.001f
                                &&turns(a)==proof.getInt("turns"+i)&&c.coopCharge()==proof.getInt("charge"+i)&&c.coopChargeCap()==proof.getInt("cap"+i)
                                &&Math.abs(partial(c)-proof.getFloat("partial"+i))<.00001f,"fresh JVM exact native cloak actors and meter");
                        r.party.inputs().setConnected(i,true);
                    }
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];cancel(r,h,item(h));
                    check(stealth(peer)!=null&&peer.invisible==1&&item(peer).coopCloaked(),"post-restart cancellation affects only actual owner");
                    System.out.println("PASS fresh JVM native active/passive backpack cloak exact timers, charge and own cancellation seat="+seat);
                }
            }
        }
    }

    /** Native class choice at the authority, actual preparation actor and precise
     * subclass Prism recipe/selection; fixtures supply boss receipt and materials. */
    public static final class AssassinSmoke {
        private static final Talent LETHAL=Talent.ENHANCED_LETHALITY, REACH=Talent.ASSASSINS_REACH,
                BOUNTY=Talent.BOUNTY_HUNTER, SURPRISE=Talent.UNEXPECTED_STRIKE,
                HASTE=Talent.CLOSING_STAGE, FINALE=Talent.PERFECT_FINALE;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.items.spells.MetamorphosisPrism> PRISM=
                com.shatteredpixel.shatteredpixeldungeon.items.spells.MetamorphosisPrism.class;
        static com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Preparation prep(Hero h){
            return h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Preparation.class);
        }
        static void act(CoopGeneratedRun r,Hero h,Kind k,int id,int qty,boolean ok){CoopEquipmentSmoke.act(r,h,k,id,qty,ok);}
        public static int code(Talent old,Talent next,int rank){
            return com.shatteredpixel.shatteredpixeldungeon.items.spells.MetamorphosisPrism.coopChoiceCode(old.ordinal()+1,next==null?0:next.ordinal()+1,rank);
        }
        private static void rank(CoopGeneratedRun r,Hero h,Talent t,int count){
            for(int n=0;n<count;n++)act(r,h,Kind.UPGRADE_TALENT,t.ordinal()+1,n,true);
        }
        public static int fixture(CoopGeneratedRun r,int slot){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[slot],peer=r.party.heroes()[1-slot];
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,peer,c-w);
            // Explicit D10 receipt fixture; real physical pickup and per-seat
            // CHOOSE_SUBCLASS, not direct subclass assignment.
            int depth=com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=10;
            r.party.ledger().registerBoss(10,0,9001);
            com.shatteredpixel.shatteredpixeldungeon.items.TengusMask mask=new com.shatteredpixel.shatteredpixeldungeon.items.TengusMask();
            r.floor.drop(mask,h.pos);
            try{act(r,h,Kind.PICKUP_ITEM,ground(r,h.pos),0,true);}
            finally{com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=depth;}
            check(r.party.masteryUnlocked(),"physical mastery unlocked");
            for(Hero a:r.party.heroes()){
                a.upLevel(20);
                act(r,a,Kind.CHOOSE_SUBCLASS,HeroSubClass.ASSASSIN.ordinal()+1,0,true);
                check(a.subClass==HeroSubClass.ASSASSIN&&a.talents.get(2).get(LETHAL)==0,"actual native subclass and talent layout");
            }
            rank(r,h,LETHAL,3);rank(r,h,REACH,2);rank(r,h,BOUNTY,3);
            check(peer.pointsInTalent(LETHAL)==0&&peer.pointsInTalent(REACH)==0&&peer.pointsInTalent(BOUNTY)==0,"personal talent investment");
            check(com.shatteredpixel.shatteredpixeldungeon.items.spells.MetamorphosisPrism.coopPool(HeroSubClass.ASSASSIN).size()==6,"all original and extended talents");
            return c;
        }
        private static void prepare(CoopGeneratedRun r,Hero h,int ticks){
            com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility pot=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility();
            pot.identify(false);check(pot.collect(h.belongings.backpack),"physical potion fixture");
            act(r,h,Kind.DRINK_POTION,handle(r,h,pot),0,true);
            check(prep(h)!=null&&prep(h).target==h&&h.invisible>0,"actual native invisibility creates preparation");
            for(int n=0;n<1800&&prep(h)!=null&&prep(h).turnsPrepared()<ticks;n++)CoopWandAreaSmoke.next(r);
            check(prep(h)!=null&&prep(h).turnsPrepared()>=ticks,"native actor accumulated actual elapsed ticks");
            CoopFirstShopSmoke.untilDue(r,h);
        }
        static final class LootProbe extends Rat {
            float chance=-1;
            @Override public void rollToDropLoot(){chance=adjustedLootChance(.5f);}
        }
        private static LootProbe probe(CoopGeneratedRun r,int pos,int hp,int ht){
            LootProbe m=new LootProbe();m.pos=pos;m.HP=hp;m.HT=ht;m.state=m.PASSIVE;
            r.floor.mobs.add(m);Actor.add(m);r.party.refreshVision();return m;
        }
        private static void oldTalents(CoopGeneratedRun r,int slot,int c){
            Hero h=r.party.heroes()[slot],peer=r.party.heroes()[1-slot];int w=r.floor.width();
            prepare(r,h,9);
            check(prep(h).attackLevel()==4&&prep(h).blinkDistance()==8&&prep(h).executionThreshold()==1f
                    &&prep(peer)==null,"native fourth stage/range/threshold only owner");
            LootProbe m=probe(r,c+2,500,1000);
            m.properties.add(Char.Property.MINIBOSS);check(!prep(h).canKO(m),"native one-fifth boss threshold");
            m.properties.remove(Char.Property.MINIBOSS);check(prep(h).canKO(m),"native owner execution threshold");
            act(r,peer,Kind.PREPARED_ATTACK,m.id(),0,false);
            act(r,h,Kind.PREPARED_ATTACK,peer.id(),0,false);
            Buff.affect(h,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class,5f);
            act(r,h,Kind.PREPARED_ATTACK,m.id(),0,false);
            Buff.detach(h,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class);
            CoopFirstShopSmoke.untilDue(r,h);
            int p=h.pos,dest=prep(h).coopLanding(h,m);float delay=h.peekAttackDelay();
            long spent=h.actionSpendCount();check(dest!=p&&dest>=0,"native non-adjacent strike has safe landing");
            act(r,h,Kind.PREPARED_ATTACK,m.id(),0,true);
            check(h.pos==dest&&h.actionSpendCount()==spent+1&&Math.abs(h.cooldown()-delay)<.001f
                    &&!m.isAlive()&&Actor.findById(m.id())==null,"native blink, exactly one attack delay and KO execution");
            check(Math.abs(m.chance-.74f)<.001f,"actual killer's Bounty Hunter adjusted drop chance, never peer");
            check(h.invisible==0&&prep(h)==null&&prep(peer)==null,"only attacker dispelled");
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,peer,c-w);
        }
        static com.shatteredpixel.shatteredpixeldungeon.items.spells.MetamorphosisPrism craft(CoopGeneratedRun r,Hero h,int c,int amount){
            com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis scroll=
                    new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis();
            scroll.identify(false);scroll.quantity(3*amount);
            check(scroll.collect(h.belongings.backpack),"native materials fixture");
            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(c,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.ALCHEMY);
            r.party.refreshVision();
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.energy=3*amount;
            for(int t=0;t<1000&&!CoopAlchemy.available(r.party,h);t++)CoopWandAreaSmoke.next(r);
            // As in a real frame, publish exact owned material handle first.
            check(handle(r,h,scroll)>0&&CoopAlchemy.available(r.party,h),"native station and private scroll stack");
            for(int i=0;i<amount;i++){
                CoopAlchemy.Plan plan=null;for(CoopAlchemy.Plan row:CoopAlchemy.plans(r.party,h))if(row.recipe.getClass()==
                        com.shatteredpixel.shatteredpixeldungeon.items.spells.MetamorphosisPrism.Recipe.class)plan=row;
                check(plan!=null&&plan.cost==3&&plan.materialHandles.length==3,"real native 3-scroll prism alchemy offer; mode="+r.party.inputs().mode()+" avail="+CoopAlchemy.available(r.party,h)+" actual="+(plan==null?"none":plan.cost)+"/"+(plan==null?"none":plan.materialHandles.length)+" scrolls="+count(h,scroll.getClass())+" plans="+CoopAlchemy.plans(r.party,h).size()+" fov="+h.fieldOfView[c]);
                act(r,h,Kind.ALCHEMY_PLAN,plan.id,plan.cost+1,true);
            }
            check(count(h,scroll.getClass())==0&&com.shatteredpixel.shatteredpixeldungeon.Dungeon.energy==0&&count(h,PRISM)==amount,"native recipe consumes exact scroll and energy stock");
            return h.belongings.getItem(PRISM);
        }
        static void replace(CoopGeneratedRun r,Hero h,com.shatteredpixel.shatteredpixeldungeon.items.spells.MetamorphosisPrism p,Talent old,Talent next,int rank){
            int n=count(h,PRISM),id=handle(r,h,p);float before=com.shatteredpixel.shatteredpixeldungeon.Statistics.metamorphosis;
            act(r,h,Kind.SUBCLASS_PRISM,id,code(old,next,rank),true);
            check(count(h,PRISM)==n-1&&h.cooldown()==1f,"one physical prism and native turn");
            if(next!=null)check(h.pointsInTalent(next)==rank&&!h.talents.get(2).containsKey(old)
                    &&h.metamorphedTalents.get(old)==next&&com.shatteredpixel.shatteredpixeldungeon.Statistics.metamorphosis==before+1,"native preserved rank and mapping");
            else check(h.pointsInTalent(old)==rank&&com.shatteredpixel.shatteredpixeldungeon.Statistics.metamorphosis==before,"native confirmed cancel consumes without replacement");
        }
        private static void advanced(CoopGeneratedRun r,int slot,int c,boolean network){
            Hero h=r.party.heroes()[slot],peer=r.party.heroes()[1-slot];
            CoopFirstShopSmoke.moveFixture(r,h,c-1);
            com.shatteredpixel.shatteredpixeldungeon.items.spells.MetamorphosisPrism prism=craft(r,h,c,network?1:4);
            if(network)return;
            int id=handle(r,h,prism);
            act(r,peer,Kind.SUBCLASS_PRISM,id,code(LETHAL,SURPRISE,3),false);
            act(r,h,Kind.SUBCLASS_PRISM,id,code(LETHAL,HASTE,1),false);
            act(r,h,Kind.SUBCLASS_PRISM,id,code(LETHAL,Talent.LIGHT_CLOAK,3),false);
            replace(r,h,prism,LETHAL,null,3);
            replace(r,h,prism,LETHAL,SURPRISE,3);
            replace(r,h,prism,REACH,HASTE,2);
            replace(r,h,prism,BOUNTY,FINALE,3);
            check(count(h,PRISM)==0&&peer.pointsInTalent(SURPRISE)==0&&peer.pointsInTalent(HASTE)==0&&peer.pointsInTalent(FINALE)==0,"independent advanced skills");
            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(c,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY);
            CoopFirstShopSmoke.moveFixture(r,h,c-2);
            prepare(r,h,9);
            check(prep(h).attackLevel()==4&&prep(h).blinkDistance()==4&&prep(h).executionThreshold()==.5f,
                    "original reach/lethality gone after native replacements");
            com.watabou.utils.Random.pushGenerator(9991L);
            int expected;
            try{expected=Math.round(Math.max(h.damageRoll(),Math.max(h.damageRoll(),h.damageRoll()))*1.8f);}
            finally{com.watabou.utils.Random.popGenerator();}
            com.watabou.utils.Random.pushGenerator(9991L);
            try{check(prep(h).damageRoll(h)==expected,"Unexpected Strike uses native 3-roll maximum and +80% bonus");}
            finally{com.watabou.utils.Random.popGenerator();}
        }
        public static void networkFixture(CoopGeneratedRun r,int slot){
            int c=fixture(r,slot);advanced(r,slot,c,true);
            // Eligible physical prism remains for an authenticated wire action.
            Hero h=r.party.heroes()[slot],peer=r.party.heroes()[1-slot];
            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(c,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY);
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,peer,c-r.floor.width());
            // Actual rat is remote but in the owner's personal vision.
            CoopWandAreaSmoke.rat(r,c+2,100,100);
            cloak(h).fillBattleCharge();r.party.refreshVision();
        }
        private static void finalStrike(CoopGeneratedRun r,Hero h,Hero peer,int c){
            LootProbe m=probe(r,c+2,1,500);
            CoopFirstShopSmoke.untilDue(r,h);
            CloakOfShadows cloak=h.belongings.getItem(CloakOfShadows.class);
            cloak.clearBattleCharge();
            int peerCharge=peer.belongings.getItem(CloakOfShadows.class).coopCharge();
            int lvl=prep(h).attackLevel();check(lvl==4,"restored fourth stage");
            act(r,h,Kind.PREPARED_ATTACK,m.id(),0,true);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste haste=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste.class);
            check(!m.isAlive()&&Math.abs(m.chance-.5f)<.001f&&haste!=null&&Math.abs(haste.getturns()-7f)<.001f
                    &&peer.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste.class)==null,"native closing-stage rank2 seven-turn haste, no obsolete bounty");
            Bundle meter=new Bundle();cloak.storeInBundle(meter);
            check(cloak.coopCharge()==1&&Math.abs(meter.getFloat("partialcharge")-.375f)<.001f
                    &&peer.belongings.getItem(CloakOfShadows.class).coopCharge()==peerCharge,"native perfect finale 5.5 charge time, exactly owner");
            check(prep(h)==null&&h.invisible==0,"strike consumes invisibility");
        }
        private static void friendlyAndManualCancel(CoopGeneratedRun r,Hero h,Hero peer,int c){
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,peer,c+2);
            prepare(r,h,5);
            CoopWandAreaSmoke.allowFriendlyFire(r);
            Buff.affect(peer,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class,5f);
            int hp=peer.HP;
            act(r,h,Kind.PREPARED_ATTACK,peer.id(),0,true);
            check(peer.HP<hp&&peer.HP>0&&!r.party.incapacitated(peer)&&prep(h)==null&&peer.buff(Talent.BountyHunterTracker.class)==null,
                    "opt-in native friendly damage, never same-alignment execution");
            Buff.detach(peer,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class);
            CoopTransitionSmoke.submit(r,r.party.slotOf(h),Kind.FRIENDLY_FIRE_OFF,-1);
            check(!r.party.friendlyFire(),"friendly fire revoked");
            CloakOfShadows own=h.belongings.getItem(CloakOfShadows.class);
            own.fillBattleCharge();toggle(r,h,own,true);
            for(int n=0;n<1000&&prep(h)!=null&&prep(h).turnsPrepared()<3;n++)CoopWandAreaSmoke.next(r);
            CoopFirstShopSmoke.untilDue(r,h);check(prep(h)!=null&&prep(h).turnsPrepared()>=3,"native cloak preparation");
            toggle(r,h,own,true);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste haste=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste.class);
            check(prep(h)==null&&h.invisible==0&&h.cooldown()==0&&haste!=null&&haste.getturns()<=7.001f&&haste.getturns()>0
                    &&peer.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste.class)==null,"manual cloak stop, native capped Closing Stage on actual owner only");
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-assassin-"),"0.3.2fix1",1006);
            if("write".equals(args[1]))try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                int c=fixture(r,slot);oldTalents(r,slot,c);advanced(r,slot,c,false);
                Hero h=r.party.heroes()[slot];
                Bundle root=r.checkpoint(),proof=new Bundle();
                proof.put("cell",c);proof.put("prepId",prep(h).id());proof.put("turns",prep(h).turnsPrepared());
                proof.put("deadline",prep(h).cooldown());root.put("assassinProof",proof);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(root);}
                System.out.println("PASS native assassin old+new talents, physical prism recipes, blink/KO/loot & active native save seat="+slot);
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                Bundle root=store.read(),proof=root.getBundle("assassinProof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    Hero h=r.party.heroes()[slot],peer=r.party.heroes()[1-slot];
                    check(h.subClass==HeroSubClass.ASSASSIN&&h.pointsInTalent(SURPRISE)==3&&h.pointsInTalent(HASTE)==2
                            &&h.pointsInTalent(FINALE)==3&&prep(h).id()==proof.getInt("prepId")
                            &&prep(h).turnsPrepared()==proof.getInt("turns")&&Math.abs(prep(h).cooldown()-proof.getFloat("deadline"))<.001f
                            &&h.metamorphedTalents.get(LETHAL)==SURPRISE&&h.metamorphedTalents.get(REACH)==HASTE
                            &&h.metamorphedTalents.get(BOUNTY)==FINALE,"exact native prep actor, rank and replacement mappings in fresh JVM");
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    finalStrike(r,h,peer,proof.getInt("cell"));
                    friendlyAndManualCancel(r,h,peer,proof.getInt("cell"));
                    System.out.println("PASS fresh JVM assassin exact restored Preparation and advanced talent effects seat="+slot);
                }
            }
        }
    }


    /** Native Ninja diagnostic fixtures, with separate locally gated actual-class mode.
     * Production profession admission remains closed. Test-only positioning and HP
     * support coverage; all item, armor, hit and talent actions use authority. */

    public static final class CoopNinjaTransportSmoke {
        private static final Class<Ninja_Energy> ENERGY=Ninja_Energy.class;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire> FIRE=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity> ELECTRIC=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity.class;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas> GAS=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas.class;
        public static int[] fixture(CoopGeneratedRun r,int seat,int mode,boolean actual,boolean rank){
            CoopNinjaSmoke.initializeFixture(r,seat,actual);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            h.upLevel(13);
            if(actual){
                int depth=Dungeon.depth;Dungeon.depth=10;
                check(r.party.ledger().registerBoss(10,0,98231),"native mask receipt");
                r.floor.drop(new TengusMask(),h.pos);
                int id=-1;
                for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(seat).visibleHeaps)if(heap.cell==h.pos)id=heap.itemHandle;
                act(r,h,Kind.PICKUP_ITEM,id,0,true);Dungeon.depth=depth;
                act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.NINJA_MASTER.ordinal()+1,0,true);
            }else{
                // Scope-only gate-off fixture; genuine mask path tested in a
                // non-published class-admission overlay.
                check(!CoopParty.portedSubclass(HeroSubClass.NINJA_MASTER),"public incomplete class gate closed");
                h.subClass=HeroSubClass.NINJA_MASTER;Talent.initSubclassTalents(h);h.ensureSubclassBuffs();
            }
            check(h.buff(ENERGY)!=null&&peer.buff(ENERGY)==null,"real owner subclass energy only");
            if(rank){
                CoopNinjaSmoke.rank(r,h,Talent.MIND_WATER,3);
                CoopNinjaSmoke.rank(r,h,Talent.USE_ENVIRONMENT,3);
            }
            int[] line=CoopWandAreaSmoke.line(r);
            CoopFirstShopSmoke.moveFixture(r,h,line[0]);CoopFirstShopSmoke.moveFixture(r,peer,line[4]);
            int terrain=mode==1?com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.GRASS:
                    mode==2?com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER:com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY;
            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(h.pos,terrain);
            CoopConsumableSmoke.waitDue(r,h);
            h.buff(ENERGY).energy=5;h.buff(ENERGY).partenergy=0; // precise initial energy fixture
            r.party.refreshVision();
            check(r.driver.journal().snapshot(seat).ninjaTransportMode==mode&&r.driver.journal().snapshot(seat).ninjaTransportCost==(rank?1:2)
                    &&r.driver.journal().snapshot(seat).ninjaTransportAllowed&&r.driver.journal().snapshot(1-seat).ninjaTransportMode==-1,
                    "private real native terrain/cost authorization");
            return line;
        }
        private static void blobs(CoopGeneratedRun r,Hero h,int near,int far){
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.seed(near,8,FIRE));
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.seed(near,8,ELECTRIC));
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.seed(near,8,GAS));
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.seed(far,8,GAS));
        }
        private static java.util.ArrayList<RotLasher> lashers(CoopGeneratedRun r,Hero h){
            java.util.ArrayList<RotLasher> result=new java.util.ArrayList<>();
            for(Mob m:r.floor.mobs)if(m instanceof RotLasher&&CoopParty.summonOwner(m)==h)result.add((RotLasher)m);
            return result;
        }
        private static void use(CoopGeneratedRun r,int seat,int mode,int[] line,boolean rank){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];Ninja_Energy energy=h.buff(ENERGY);
            int stale=(mode+1)%3;
            act(r,h,Kind.NINJA_TRANSPORT,stale==0?line[2]:-1,stale,false);
            if(mode==0)act(r,h,Kind.NINJA_TRANSPORT,line[4],0,false);
            check(energy.energy==5&&h.pos==line[0],"wrong mode/invalid range cannot spend or move");
            CoopConsumableSmoke.waitDue(r,h);
            if(rank)blobs(r,h,line[1],line[3]);
            float speed=h.speed();int hp=peer.HP;
            long spends=h.actionSpendCount();float absolute=Actor.absoluteTime()+h.cooldown();
            act(r,h,Kind.NINJA_TRANSPORT,mode==0?line[2]:-1,mode,true);
            check(energy.energy==5-(rank?1:2)&&h.actionSpendCount()>spends&&peer.HP==hp&&peer.pos==line[4]
                    &&peer.buff(Ninja_Energy.WaterSmooth.class)==null&&peer.buff(Invisibility.class)==null,
                    "exact personal energy/actual action and independent peer");
            if(mode==0){
                check(h.pos==line[2]&&h.buff(Invisibility.class)!=null&&h.buff(Invisibility.class).cooldown()==5f
                        &&Math.abs(Actor.absoluteTime()+h.cooldown()-absolute-1f)<.001f,"actual native two-tile jump and five-turn invisibility costs one turn");
            }else{
                check(h.pos==line[0]&&Math.abs(Actor.absoluteTime()+h.cooldown()-absolute)<.001f,"native immediate terrain ability preserves time");
                if(mode==2)check(h.buff(Ninja_Energy.WaterSmooth.class)!=null&&h.buff(Ninja_Energy.WaterSmooth.class).cooldown()==8f
                        &&Math.abs(h.speed()-2*speed)<.001f,"native eight-turn water speed exactly doubles owner");
                else{
                    java.util.ArrayList<RotLasher> mobs=lashers(r,h);
                    check(mobs.size()>=1&&mobs.size()<=3,"native 1-3 genuine immobile RotLashers");
                    for(RotLasher m:mobs)check(m.alignment==Char.Alignment.ALLY&&r.floor.adjacent(m.pos,h.pos)&&m.HT==80
                            &&m.buff(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong.Enthralled.class)!=null
                            &&r.driver.journal().snapshot(seat).entity(m.id()).summonOwnerSlot==seat,"native actual RotLasher with persisted owner");
                }
            }
            if(rank){
                check(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(line[1],FIRE)==0
                        &&com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(line[1],ELECTRIC)==0
                        &&com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(line[1],GAS)==0
                        &&com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(line[3],GAS)>0,
                        "original source radius1 clears selected harmful blob volumes, never distant gas");
                check(h.buff(FireImbue.class)!=null&&h.buff(Recharging.class)!=null&&h.buff(ArtifactRecharge.class)!=null
                        &&h.buff(Ninja_Energy.Gas_Storage.class)!=null&&h.buff(Ninja_Energy.Gas_Storage.class).blobs.containsKey(GAS)
                        &&peer.buff(FireImbue.class)==null&&peer.buff(Ninja_Energy.Gas_Storage.class)==null,"owner-only native environment rewards/storage");
            }
            check(r.driver.journal().snapshot(seat).ninjaEnergy==energy.energy&&r.driver.journal().snapshot(1-seat).ninjaEnergy==0,"native owner-only frame energy");
        }
        private static void dismiss(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            RotLasher m=lashers(r,h).get(0);
            // Prove the original summon can actually fight, not just project
            // an owner label; real native hit accounting belongs to its caster.
            Rat enemy=CoopWandAreaSmoke.rat(r,CoopTransitionSmoke.adjacent(r.floor,m.pos),100,100);
            enemy.state=enemy.SLEEPING;Actor.rebaseCoopActor(enemy,120f);
            CoopDM300Smoke.event(r,()->{
                int before=enemy.HP;
                long own=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
                Buff.affect(m,LuckyCoin.LuckyStrikeTracker.class);
                check(m.attack(enemy,1f,0f,1f,DamageTag.PHYSICAL,DamageTag.MELEE)&&enemy.HP<before
                        &&enemy.buff(Cripple.class)!=null&&r.party.combatStats().run(seat).dealt-own==before-enemy.HP
                        &&r.party.combatStats().run(1-seat).dealt==other,"native summoned Lasher attack/cripple and true owner contribution");
            });
            float energy=h.buff(ENERGY).energy;
            int hp=m.HP;
            act(r,peer,Kind.NINJA_DISMISS,m.id(),0,false);
            check(m.HP==hp,"peer cannot dismiss owner's native lasher");
            act(r,h,Kind.NINJA_DISMISS,m.id(),0,true);
            check(!m.isAlive()&&h.buff(ENERGY).energy==energy,"owner dismisses exact native lasher without extra energy");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),mode=Integer.parseInt(args[1]);String stage=args[2];
            boolean actual=args.length>4&&args[4].equals("actual"),rank=args.length<=5||Boolean.parseBoolean(args[5]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ninja-transport-"),"0.3.2fix1",1006);
            if(stage.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero h=r.party.heroes()[seat];
                    check(actual&&h.heroClass==HeroClass.NINJA&&h.subClass==HeroSubClass.NINJA_MASTER&&h.buff(ENERGY).energy==(rank?4:3),
                            "fresh JVM native ninja and exact personal remaining energy");
                    if(rank)check(h.buff(Ninja_Energy.Gas_Storage.class)!=null&&h.buff(Ninja_Energy.Gas_Storage.class).blobs.containsKey(GAS),"fresh JVM stored actual gas type");
                    if(mode==0)check(h.buff(Invisibility.class)!=null,"fresh JVM native invisibility");
                    if(mode==2)check(h.buff(Ninja_Energy.WaterSmooth.class)!=null,"fresh JVM actual WaterSmooth");
                    if(mode==1){check(!lashers(r,h).isEmpty(),"fresh JVM actual Lasher owner");dismiss(r,seat);}
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopNinjaSmoke.seed(),actual&&seat==0?HeroClass.NINJA:HeroClass.ROGUE,
                    actual&&seat==1?HeroClass.NINJA:HeroClass.ROGUE)){
                int[] line=fixture(r,seat,mode,actual,rank);
                use(r,seat,mode,line,rank);
                if(stage.equals("write")){
                    check(actual,"diagnostic native class admission only");
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
                }else if(mode==1)dismiss(r,seat);
            }
            System.out.println("PASS native Ninja Transported mode="+mode+" seat="+seat+" "+stage+" actual="+actual+" rank="+rank);
        }
    }

    public static final class CoopNinjaTaijutsuSmoke {
        public static class AuditRat extends Rat {
            public final java.util.ArrayList<Integer> packets=new java.util.ArrayList<>();
            boolean forceEvasion;
            @Override public int defenseSkill(Char attacker){return forceEvasion?Char.INFINITE_EVASION:10000;}
            @Override public int defenseProc(Char attacker,int damage,DamageTag... tags){
                packets.add(damage);
                return super.defenseProc(attacker,damage,tags);
            }
        }
        static Class<? extends Buff> status(int mode){
            return mode==0?Vertigo.class:mode==1?Roots.class:Chill.class;
        }
        public static AuditRat rat(CoopGeneratedRun r,int cell,int hp){
            AuditRat m=new AuditRat();m.pos=cell;m.HP=hp;m.HT=1000;m.defenseSkill=1000000;m.state=m.PASSIVE;
            r.floor.mobs.add(m);Actor.add(m);Actor.rebaseCoopActor(m,200f);r.party.refreshVision();
            return m;
        }
        public static void deterministicWeapon(Hero h){
            h.belongings.weapon.level(4);
            h.STR=((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon)h.belongings.weapon).STRReq();
            com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SpearShield spear=new com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SpearShield();
            Bundle state=new Bundle();spear.level(3);spear.storeInBundle(state);state.put("mode",1);
            spear=new com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SpearShield();spear.restoreFromBundle(state);
            check(spear.collect(h.belongings.backpack),"native fixed-damage trinket fixture");
        }
        public static AuditRat fixture(CoopGeneratedRun r,int seat,int mode,boolean actual,boolean ranked){
            int[] line=CoopNinjaTransportSmoke.fixture(r,seat,mode,actual,ranked);
            Hero h=r.party.heroes()[seat];
            deterministicWeapon(h);
            AuditRat target=rat(r,line[mode==2?2:1],1000);
            check(r.driver.journal().snapshot(seat).ninjaTaijutsuCost==(ranked?1:2)
                    &&r.driver.journal().snapshot(seat).ninjaTaijutsuAllowed
                    &&r.driver.journal().snapshot(1-seat).ninjaTaijutsuCost==0
                    &&!r.driver.journal().snapshot(1-seat).ninjaTaijutsuAllowed,"own native Taijutsu authorization only");
            return target;
        }
        static void verifyAttack(CoopGeneratedRun r,int seat,int mode,AuditRat target,boolean ranked,boolean killing){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            CoopConsumableSmoke.waitDue(r,h);r.party.refreshVision();
            int base=h.damageRoll();for(int i=0;i<16;i++)check(h.damageRoll()==base,"native weapon damage fixed by original trinket");
            Buff.affect(h,Invisibility.class,5);Buff.affect(p,Invisibility.class,20);
            float energy=h.buff(Ninja_Energy.class).energy;
            int hp=target.HP,peerHp=p.HP;
            long own=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            long actions=h.actionSpendCount();float time=Actor.absoluteTime()+h.cooldown();
            float previousStatus=target.buff(status(mode))==null?0:target.buff(status(mode)).cooldown();
            target.packets.clear();
            act(r,h,Kind.NINJA_TAIJUTSU,target.id(),mode,true);
            int expected=Math.round(base*(mode==0?.8f:mode==1?1.25f:1f));
            int hits=mode==0&&!killing?2:1;
            check(target.packets.size()==hits,"actual native hit count "+target.packets+" expected "+hits);
            for(int amount:target.packets)check(amount==expected,"original terrain multiplier "+amount+" vs "+expected);
            check(killing?!target.isAlive():target.isAlive()&&target.buff(status(mode))!=null&&Math.abs(target.buff(status(mode)).cooldown()-previousStatus-5f)<.005f,
                    "native adds five turns to existing status exactly as solo and lethal first-hit completion");
            int actualDamage=hp-Math.max(0,target.HP);
            check(actualDamage>0&&r.party.combatStats().run(seat).dealt-own==actualDamage&&r.party.combatStats().run(1-seat).dealt==other,
                    "actual damage attributed only to original actor");
            check(h.buff(Ninja_Energy.class).energy==energy-(ranked?1:2)&&h.actionSpendCount()>actions
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-time-1f)<.005f
                    &&h.buff(Invisibility.class)==null&&p.buff(Invisibility.class)!=null&&p.HP==peerHp&&p.buff(status(mode))==null,
                    "original energy/turn/stealth and independent other seat");
            check(h.buff(FireImbue.class)==null&&h.buff(Ninja_Energy.Gas_Storage.class)==null,"Taijutsu does not invoke unrelated USE_ENVIRONMENT effect");
            for(int i=0;i<2;i++){
                CoopWorldJournal.Frame frame=r.driver.journal().snapshot(i);
                int[] trace=frame.event.castTrace();
                check(frame.event.kind==Kind.NINJA_TAIJUTSU&&frame.event.targetId==-1&&frame.ninjaTaijutsuCost==(i==seat?(ranked?1:2):0),
                        "authenticated private combat receipt");
                if(i==seat)check(trace.length==hits*2&&frame.event.castColor!=0,"native strike visual receipt per hit");
                for(int cell:trace)check(frame.renderFov()[cell],"never reveal unseen cells in strike trace");
            }
        }
        static void reject(CoopGeneratedRun r,int seat,int mode,AuditRat target){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            act(r,p,Kind.NINJA_TAIJUTSU,target.id(),mode,false);
            CoopConsumableSmoke.waitDue(r,h);
            float energy=h.buff(Ninja_Energy.class).energy,clock=Actor.absoluteTime()+h.cooldown();
            int hp=target.HP;
            act(r,h,Kind.NINJA_TAIJUTSU,target.id(),(mode+1)%3,false);
            act(r,h,Kind.NINJA_TAIJUTSU,h.id(),mode,false);
            check(h.buff(Ninja_Energy.class).energy==energy&&target.HP==hp&&target.packets.isEmpty()
                    &&Actor.absoluteTime()+h.cooldown()==clock,"mode spoof and self cannot consume anything");
        }
        static void friendly(CoopGeneratedRun r,int seat,int mode,AuditRat target,boolean ranked){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int cell=target.pos;target.destroy();
            CoopFirstShopSmoke.moveFixture(r,p,cell);r.party.refreshVision();CoopConsumableSmoke.waitDue(r,h);
            p.HP=p.HT=1000;
            int hp=p.HP;float energy=h.buff(Ninja_Energy.class).energy,clock=Actor.absoluteTime()+h.cooldown();
            act(r,h,Kind.NINJA_TAIJUTSU,p.id(),mode,false);
            check(p.HP==hp&&p.buff(status(mode))==null&&h.buff(Ninja_Energy.class).energy==energy
                    &&Actor.absoluteTime()+h.cooldown()==clock,"default peer protection including debuff/energy");
            CoopWandAreaSmoke.allowFriendlyFire(r);CoopConsumableSmoke.waitDue(r,h);
            act(r,h,Kind.NINJA_TAIJUTSU,p.id(),mode,true);
            check(p.HP<hp&&p.buff(status(mode))!=null&&h.buff(Ninja_Energy.class).energy==energy-(ranked?1:2),
                    "explicit bilateral consent allows actual physical attack and terrain control");
            CoopWandAreaSmoke.disableFriendlyFire(r,p);
            CoopConsumableSmoke.waitDue(r,h);
            hp=p.HP;energy=h.buff(Ninja_Energy.class).energy;
            act(r,h,Kind.NINJA_TAIJUTSU,p.id(),mode,false);
            check(p.HP==hp&&h.buff(Ninja_Energy.class).energy==energy,"revocation stops new delivery");
        }
        static void range(CoopGeneratedRun r,int seat,boolean reach){
            int[] line=CoopNinjaTransportSmoke.fixture(r,seat,2,false,true);
            Hero h=r.party.heroes()[seat];
            CoopEquipmentSmoke.remove(r,h,h.belongings.weapon);
            if(reach){
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Spear spear=
                        new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Spear();
                spear.level(4);spear.identify();check(spear.collect(h.belongings.backpack),"native reach weapon");
                CoopEquipmentSmoke.equip(r,h,spear,CoopEquipment.PRIMARY);
                h.STR=spear.STRReq();
                check(h.weaponReachForAbility()==2,"real equipped spear reach");
            }else{
                com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce force=new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce();
                force.level(4);force.identify();check(force.collect(h.belongings.backpack),"native unarmed damage ring");
                CoopEquipmentSmoke.equip(r,h,force,CoopEquipment.MISC);
            }
            if(reach){
                int replacement=-1;
                for(int i=0;i<r.floor.length();i++)if(r.floor.insideMap(i)&&r.floor.passable[i]&&!r.floor.pit[i]&&r.floor.traps.get(i)==null
                        &&r.floor.getTransition(i)==null&&Actor.findChar(i)==null&&i!=line[1]&&i!=line[2]&&i!=line[3]){replacement=i;break;}
                check(replacement>=0,"peer outside weapon range fixture");
                CoopFirstShopSmoke.moveFixture(r,r.party.heroes()[1-seat],replacement);
            }
            AuditRat tooFar=rat(r,line[reach?4:3],1000);
            act(r,h,Kind.NINJA_TAIJUTSU,tooFar.id(),2,false);
            tooFar.destroy();
            AuditRat valid=rat(r,line[reach?3:2],1000);
            int hp=valid.HP;
            Buff.affect(h,Invisibility.class,10);
            act(r,h,Kind.NINJA_TAIJUTSU,valid.id(),2,true);
            check(valid.HP<hp&&valid.buff(Chill.class)!=null&&valid.packets.size()==1,"native water range for "+(reach?"reach+1":"bare hands two tiles"));
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),mode=Integer.parseInt(args[1]);String stage=args[2];
            boolean actual=args.length>4&&args[4].equals("actual"),ranked=args.length<=5||Boolean.parseBoolean(args[5]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ninja-taijutsu-"),"0.3.2fix1",1006);
            if(stage.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){
                    Bundle root=store.read(),proof=root.getBundle("taijutsu_proof");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        Hero h=r.party.heroes()[seat];AuditRat target=(AuditRat)Actor.findCharById(proof.getInt("id"));
                        check(actual&&h.heroClass==HeroClass.NINJA&&h.subClass==HeroSubClass.NINJA_MASTER
                                &&h.buff(Ninja_Energy.class).energy==(ranked?4:3)&&target!=null&&target.HP==proof.getInt("hp")
                                &&target.buff(status(mode))!=null&&target.buff(status(mode)).cooldown()==proof.getFloat("duration")
                                &&r.party.heroes()[1-seat].buff(Ninja_Energy.class)==null,"fresh JVM original class, exact energy, actor identity and native debuff");
                        verifyAttack(r,seat,mode,target,ranked,false);
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopNinjaSmoke.seed(),actual&&seat==0?HeroClass.NINJA:HeroClass.ROGUE,
                    actual&&seat==1?HeroClass.NINJA:HeroClass.ROGUE)){
                if(stage.equals("unarmed")||stage.equals("reach"))range(r,seat,stage.equals("reach"));
                else{
                    AuditRat target=fixture(r,seat,mode,actual,ranked&&!stage.equals("rank1"));
                    if(stage.equals("rank1")){
                        Hero h=r.party.heroes()[seat];
                        CoopNinjaSmoke.rank(r,h,Talent.MIND_WATER,1);
                        check(r.driver.journal().snapshot(seat).ninjaTaijutsuCost==1
                                &&r.driver.journal().snapshot(seat).ninjaTransportCost==2,"native Taijutsu discount starts at rank 1, not Transported's rank 3");
                        ranked=true;
                    }
                    if(stage.equals("evasion")){
                        Hero h=r.party.heroes()[seat];target.forceEvasion=true;
                        int hp=target.HP;float energy=h.buff(Ninja_Energy.class).energy;
                        act(r,h,Kind.NINJA_TAIJUTSU,target.id(),mode,true);
                        check(target.HP==hp&&target.packets.isEmpty()&&target.buff(status(mode))!=null
                                &&h.buff(Ninja_Energy.class).energy==energy-(ranked?1:2),
                                "native guaranteed evasion wins over original high accuracy without canceling the status/cost");
                    }else if(stage.equals("friendly"))friendly(r,seat,mode,target,ranked);
                    else{
                        reject(r,seat,mode,target);
                        boolean killing=stage.equals("kill");if(killing)target.HP=1;
                        verifyAttack(r,seat,mode,target,ranked,killing);
                        if(stage.equals("write")){
                            check(actual,"actual class admission only on diagnostic overlay");
                            Bundle root=r.checkpoint(),proof=new Bundle();
                            proof.put("id",target.id());proof.put("hp",target.HP);proof.put("duration",target.buff(status(mode)).cooldown());
                            root.put("taijutsu_proof",proof);
                            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(root);}
                        }
                    }
                }
            }
            System.out.println("PASS native Ninja Taijutsu mode="+mode+" seat="+seat+" "+stage+" actual="+actual+" ranked="+ranked);
        }
    }

    public static final class CoopNinjaThrowSmoke {
        static final Class<Ninja_Energy.Throw_Skill> PENDING=Ninja_Energy.Throw_Skill.class;
        static final Class<Ninja_Energy.Gas_Storage> STORAGE=Ninja_Energy.Gas_Storage.class;
        static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas> TOXIC=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas.class;
        static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob>[] GASES=gasTypes();
        @SuppressWarnings("unchecked")
        static Class<com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob>[] gasTypes(){
            return new Class[]{com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard.class,
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ConfusionGas.class,
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CursedFlame.class,
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing.class,
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno.class,
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas.class,
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Regrowth.class,
                    SmokeScreen.class,StenchGas.class,
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud.class,TOXIC};
        }
        public static Item projectile(Hero owner,String source){
            if(source.equals("box"))return owner.belongings.getItem(Shuriken_Box.class);
            if(source.equals("bow"))return owner.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow.class);
            return owner.belongings.getItem(ThrowingKnife.class);
        }
        public static Kind kind(String source){return source.equals("box")?Kind.THROW_SHURIKEN:source.equals("bow")?Kind.SHOOT_BOW:Kind.THROW_MISSILE;}
        static int amount(Item item){
            return item instanceof Shuriken_Box?((Shuriken_Box)item).coopCharge():item instanceof MissileWeapon?item.quantity():1;
        }
        static MissileWeapon nativeProjectile(Item item){
            return item instanceof MissileWeapon?(MissileWeapon)item:item instanceof Shuriken_Box?
                    ((Shuriken_Box)item).knockArrow():((com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow)item).knockArrow();
        }
        static void terrain(Hero h,int mode){
            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(h.pos,mode==1?com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.GRASS:
                    mode==2?com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER:com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY);
        }
        public static int fixture(CoopGeneratedRun r,int seat,int mode,boolean actual,int rank,String source){
            CoopNinjaTransportSmoke.fixture(r,seat,mode,actual,rank==3);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            if(rank>0&&rank<3)CoopNinjaSmoke.rank(r,h,Talent.MIND_WATER,rank);
            if(source.equals("box"))((Shuriken_Box)projectile(h,source)).directCharge(100);
            else if(source.equals("bow")){
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow bow=
                        new com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow();
                bow.identify();check(bow.collect(h.belongings.backpack),"real original bow in scope");
            }else{
                ThrowingKnife knives=new ThrowingKnife();knives.identify();knives.quantity(5);
                check(knives.collect(h.belongings.backpack),"five original identified projectiles");
            }
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,peer,c-w);
            terrain(h,mode);
            if(mode==2)com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(h.pos-1,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER);
            h.STR=Math.max(h.STR,16);
            CoopConsumableSmoke.waitDue(r,h);h.buff(Ninja_Energy.class).energy=5;h.buff(Ninja_Energy.class).partenergy=0;
            r.party.refreshVision();
            check(r.driver.journal().snapshot(seat).ninjaThrowCost==(rank>=2?1:2)
                    &&r.driver.journal().snapshot(seat).ninjaThrowAllowed&&!r.driver.journal().snapshot(seat).ninjaThrowPending
                    &&r.driver.journal().snapshot(1-seat).ninjaThrowCost==0&&!r.driver.journal().snapshot(1-seat).ninjaThrowGasSafe,
                    "private original throwing authorization and rank two cost threshold");
            return c;
        }
        static void prepare(CoopGeneratedRun r,int seat,int mode,int rank){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            act(r,p,Kind.NINJA_THROW_PREPARE,-1,mode,false);CoopConsumableSmoke.waitDue(r,h);
            float e=h.buff(Ninja_Energy.class).energy,t=Actor.absoluteTime()+h.cooldown();
            act(r,h,Kind.NINJA_THROW_PREPARE,-1,(mode+1)%3,false);
            act(r,h,Kind.NINJA_THROW_PREPARE,-1,mode,true);
            check(h.buff(PENDING)!=null&&p.buff(PENDING)==null&&h.buff(Ninja_Energy.class).energy==e-(rank>=2?1:2)
                    &&Actor.absoluteTime()+h.cooldown()==t&&r.driver.recovery(seat)==null,
                    "native preparation is one personal charge and zero world time");
            act(r,h,Kind.NINJA_THROW_PREPARE,-1,mode,false);
            check(h.buff(Ninja_Energy.class).energy==e-(rank>=2?1:2)&&r.driver.journal().snapshot(seat).ninjaThrowPending
                    &&!r.driver.journal().snapshot(seat).ninjaThrowAllowed&&!r.driver.journal().snapshot(1-seat).ninjaThrowPending,
                    "pending cannot be charged again and peer does not get permission");
        }
        static void shoot(CoopGeneratedRun r,Hero h,String source,int cell,boolean valid){
            Item item=projectile(h,source);check(item!=null,"original ranged source");
            CoopConsumableSmoke.waitDue(r,h);
            int before=amount(item);
            float absolute=Actor.absoluteTime()+h.cooldown(),delay=nativeProjectile(item).castDelay(h,cell)
                    +com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.tier6.TwoHandedGreatsword.extraActionDelay(h);
            long set=item instanceof MissileWeapon?((MissileWeapon)item).setID:0;
            int total=set==0?0:CoopMissileSmoke.inventory(h,set)+CoopMissileSmoke.onFloor(r,set);
            act(r,h,kind(source),handle(r,h,item),cell,valid);
            if(valid){
                if(source.equals("box")||source.equals("knife"))check(amount(item)==before-1,"exact original projectile/box charge consumed");
                if(set!=0)check(CoopMissileSmoke.inventory(h,set)+CoopMissileSmoke.onFloor(r,set)==total,"physical missile quantity conserved");
                check(r.driver.journal().snapshot(r.party.slotOf(h)).event.castTrace().length>=2,"real physical projectile geometry");
                check(Math.abs(Actor.absoluteTime()+h.cooldown()-absolute-delay)<.005f,"exact original physical projectile action delay "+delay);
            }
        }
        static int plantResult(CoopGeneratedRun r,Hero h,Char target){
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire fire=(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire)
                    r.floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class);
            if(fire!=null&&fire.provenOwnerAt(target.pos)==h)return 1;
            if(target.buff(Poison.class)!=null&&target.buff(Poison.class).responsibleChar(target)==h)return 3;
            if(target.buff(Blindness.class)!=null&&target.buff(Cripple.class)!=null)return 0;
            if(target.buff(Vertigo.class)!=null)return 4;
            // Icecap is native pre-damage Frost: that exact same hit immediately
            // breaks Frost on a dry tile, while native hazard assist survives.
            if(target.buff(Chill.class)!=null||target.buff(Frost.class)!=null
                    ||target.buff(com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap.HazardAssistTracker.class)!=null)return 2;
            return -1;
        }
        static void checkWater(CoopGeneratedRun r,Hero h,int c){
            check(!r.floor.water[h.pos]&&!r.floor.water[h.pos-1],"native original two source water cells removed");
            int count=0;for(int off:com.watabou.utils.PathFinder.NEIGHBOURS9)if(r.floor.water[c+off])count++;
            check(count==2,"native destination 3x3 receives exactly the two water tiles: "+count);
        }
        static void checkSource(CoopGeneratedRun r,int seat,int mode,String source,int c,long rng){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            // A real occupied-target hit uses the native accuracy mechanic, not manually applied effects.
            Rat enemy=CoopWandAreaSmoke.rat(r,c,1000,1000);Actor.rebaseCoopActor(enemy,180f);
            int hp=enemy.HP,peerHp=p.HP;
            Rat frostWitness=null;
            if(mode==1&&source.equals("knife")&&rng==14){
                frostWitness=CoopWandAreaSmoke.rat(r,c+r.floor.width(),1000,1000);
                Actor.rebaseCoopActor(frostWitness,180f);
            }
            CoopConsumableSmoke.waitDue(r,h);
            Buff.affect(h,LuckyCoin.LuckyStrikeTracker.class,10);
            float e=h.buff(Ninja_Energy.class).energy;
            com.watabou.utils.Random.pushGenerator(rng);
            try{shoot(r,h,source,c,true);}finally{com.watabou.utils.Random.popGenerator();}
            check(enemy.HP<hp&&h.buff(PENDING)==null&&p.buff(PENDING)==null&&p.HP==peerHp
                    &&h.buff(Ninja_Energy.class).energy==e,"native successful throw consumes prepared effect once; no extra energy or peer damage");
            if(mode==0){
                Bleeding bleed=enemy.buff(Bleeding.class);
                check(bleed!=null&&Math.abs(bleed.level()-(hp-enemy.HP)*.5f)<.001f
                        &&bleed.responsibleChar(enemy)==h&&enemy.buff(Cripple.class)!=null&&enemy.buff(Cripple.class).cooldown()==5f,
                        "native half-damage bleed with owner provenance and five-turn cripple");
            }else if(mode==1){
                int observed=plantResult(r,h,enemy);
                check(observed>=0,"one of the five real original harmful plant effects");
                System.out.println("native grass result "+observed+" rng="+rng);
                // Controlled native random generator, no replacement plant or direct buff.
                if(source.equals("knife")&&rng>=1&&rng<=14&&(rng==1||rng==2||rng==6||rng==9||rng==14)){
                    int expected=rng==1?1:rng==2?0:rng==6?4:rng==9?3:2;
                    check(observed==expected,"exact original native seed outcome "+expected);
                    if(expected==2)check(frostWitness!=null&&frostWitness.buff(Frost.class)!=null&&enemy.buff(Frost.class)==null
                                    &&p.buff(Frost.class)==null&&p.buff(Chill.class)==null,
                            "real native Icecap freezes adjacent enemy, impact releases direct dry target, default FF protects peer");
                }
            }else checkWater(r,h,c);
        }
        static void empty(CoopGeneratedRun r,int seat,int mode,String source,int c){
            Hero h=r.party.heroes()[seat];CoopConsumableSmoke.waitDue(r,h);
            Item item=projectile(h,source);
            MissileWeapon missile=nativeProjectile(item);
            boolean wasWater=r.floor.water[h.pos];
            float before=h.buff(Ninja_Energy.class).energy;
            missile.castDelay(h,c);
            check(h.buff(PENDING)!=null&&r.floor.water[h.pos]==wasWater&&h.buff(Ninja_Energy.class).energy==before,
                    "ranged delay query is pure even while water throw is prepared");
            shoot(r,h,source,c,true);
            check(h.buff(Ninja_Energy.class).energy==before,"empty shot never consumes another energy");
            if(mode==2){check(h.buff(PENDING)==null,"water empty impact consumes marker");checkWater(r,h,c);}
            else check(h.buff(PENDING)!=null,"normal or grass empty impact keeps native pending marker");
        }
        static void miss(CoopGeneratedRun r,int seat,int mode,String source,int c){
            Hero h=r.party.heroes()[seat];
            CoopNinjaTaijutsuSmoke.AuditRat rat=CoopNinjaTaijutsuSmoke.rat(r,c,1000);rat.forceEvasion=true;
            int hp=rat.HP;
            shoot(r,h,source,c,true);
            check(rat.HP==hp&&h.buff(PENDING)!=null&&rat.buff(Bleeding.class)==null
                    &&r.floor.water[h.pos]==(mode==2),"native missed occupied target never consumes effect or moves water");
        }
        static void collectGas(CoopGeneratedRun r,int seat,int finalMode,boolean all){
            Hero h=r.party.heroes()[seat];terrain(h,2);
            int where=h.pos+1;
            if(all)for(Class<? extends com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob> type:GASES)
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.seed(where,8,type));
            else com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.seed(where,8,TOXIC));
            act(r,h,Kind.NINJA_TRANSPORT,-1,2,true);
            check(h.buff(STORAGE)!=null&&h.buff(STORAGE).blobs.size()==(all?GASES.length:1),"original native capture of exact supported storage types");
            terrain(h,finalMode);r.party.refreshVision();
        }
        static Hero gasOwner(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob blob,int c)throws Exception{
            // Public inherited native provenance method, diagnostic only.
            java.lang.reflect.Method owner=blob.getClass().getMethod("provenOwnerAt",int.class);
            owner.setAccessible(true);return (Hero)owner.invoke(blob,c);
        }
        static void gas(CoopGeneratedRun r,int seat,int mode,String source,int c,boolean empty)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];collectGas(r,seat,mode,true);
            prepare(r,seat,mode,3);
            if(!empty){
                Rat rat=CoopWandAreaSmoke.rat(r,c,1000,1000);Actor.rebaseCoopActor(rat,180f);
                Buff.affect(h,LuckyCoin.LuckyStrikeTracker.class,10);
            }
            int hp=p.HP;
            shoot(r,h,source,c,true);
            check(h.buff(STORAGE)==null&&p.buff(STORAGE)==null&&h.buff(PENDING)==null&&p.HP==hp,"release actual combined native gas once with peer unharmed at impact");
            for(Class<? extends com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob> type:GASES){
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob blob=r.floor.blobs.get(type);
                check(blob!=null&&com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(c,type)==(empty?10:30)
                        &&gasOwner(blob,c)==h,"exact original gas "+type.getSimpleName()+" amount and owner");
            }
        }
        /** Diagnostic original source cells, fixed at a real input boundary. */
        public static int seedNewClouds(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            terrain(h,2);CoopConsumableSmoke.waitDue(r,h);
            int cell=h.pos+1;
            SmokeScreen smoke=SmokeScreen.seedFromCast(cell,8,peer);
            StenchGas stench=StenchGas.seedFromCast(cell,8,peer);
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(smoke);
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(stench);
            // Do not let fixture clouds diffuse before the native capture input.
            Actor.rebaseCoopActor(smoke,1f);Actor.rebaseCoopActor(stench,1f);
            r.party.refreshVision();
            check(smoke.provenOwnerAt(cell)==peer&&stench.provenOwnerAt(cell)==peer,
                    "initial true source attribution before conversion");
            return cell;
        }
        static void cloudPair(CoopGeneratedRun r,int seat,String source,int c,boolean friendly)throws Exception{
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int where=seedNewClouds(r,seat);
            check(r.driver.journal().snapshot(seat).ninjaGasCaptureAllowed,"two reviewed native cloud types");
            act(r,h,Kind.NINJA_TRANSPORT,-1,2,true);
            Ninja_Energy.Gas_Storage storage=h.buff(STORAGE);
            check(storage!=null&&storage.blobs.size()==2&&storage.blobs.containsKey(SmokeScreen.class)
                    &&storage.blobs.containsKey(StenchGas.class)&&peer.buff(STORAGE)==null
                    &&Blob.volumeAt(where,SmokeScreen.class)==0&&Blob.volumeAt(where,StenchGas.class)==0,
                    "exact native cloud types captured once by actual owner");
            Bundle stored=new Bundle();storage.storeInBundle(stored);
            Ninja_Energy.Gas_Storage restored=new Ninja_Energy.Gas_Storage();restored.restoreFromBundle(stored);
            check(restored.blobs.size()==2&&restored.blobs.containsKey(SmokeScreen.class)
                    &&restored.blobs.containsKey(StenchGas.class),"native storage bundle retains exact types");
            terrain(h,0);r.party.refreshVision();
            if(friendly)CoopWandAreaSmoke.allowFriendlyFire(r);
            prepare(r,seat,0,3);
            Rat target=CoopWandAreaSmoke.rat(r,c,1000,1000);Actor.rebaseCoopActor(target,180f);
            Rat witness=CoopWandAreaSmoke.rat(r,c+2,1000,1000);Actor.rebaseCoopActor(witness,180f);
            witness.viewDistance=8;
            boolean[] sight=new boolean[r.floor.length()];r.floor.updateFieldOfView(witness,sight);
            check(sight[h.pos],"clear native enemy sight before smoke release");
            CoopConsumableSmoke.waitDue(r,h);Buff.affect(h,LuckyCoin.LuckyStrikeTracker.class,10);
            int hp=target.HP;
            shoot(r,h,source,c,true);
            SmokeScreen smoke=(SmokeScreen)r.floor.blobs.get(SmokeScreen.class);
            StenchGas stench=(StenchGas)r.floor.blobs.get(StenchGas.class);
            check(target.HP<hp&&h.buff(PENDING)==null&&h.buff(STORAGE)==null&&peer.buff(STORAGE)==null
                    &&Blob.volumeAt(c,SmokeScreen.class)==30&&Blob.volumeAt(c,StenchGas.class)==30
                    &&smoke.provenOwnerAt(c)==h&&stench.provenOwnerAt(c)==h,
                    "original occupied hit emits 30 of each cloud with releasing owner's source");
            r.floor.updateFieldOfView(witness,sight);
            check(!sight[h.pos]&&h.fieldOfView[witness.pos],"native smoke obstructs enemy sight, not allied hero sight");
            Bundle sb=new Bundle(),tb=new Bundle();smoke.storeInBundle(sb);stench.storeInBundle(tb);
            SmokeScreen smokeCopy=new SmokeScreen();smokeCopy.restoreFromBundle(sb);
            StenchGas stenchCopy=new StenchGas();stenchCopy.restoreFromBundle(tb);
            check(smokeCopy.provenOwnerAt(c)==h&&stenchCopy.provenOwnerAt(c)==h
                    &&smokeCopy.cur[c]==30&&stenchCopy.cur[c]==30,"cloud bundles retain actual density and owner");
            boolean reached=false,enemyParalyzed=false,peerParalyzed=false;
            for(int i=0;i<1000&&stench.volume>0;i++){
                boolean gasDue=r.driver.due()==stench;
                boolean peerExposed=stench.provenOwnerAt(peer.pos)==h;
                CoopWandAreaSmoke.next(r);
                enemyParalyzed|=target.buff(Paralysis.class)!=null;
                peerParalyzed|=peer.buff(Paralysis.class)!=null;
                reached|=gasDue&&peerExposed;
                if(reached&&enemyParalyzed&&(!friendly||peerParalyzed))break;
            }
            check(reached&&enemyParalyzed&&peerParalyzed==friendly,
                    "actual native Stench paralysis on enemy and peer only with mutual consent");
            // A mixture is environmental, not falsely attributed to either seat.
            int mixed=c+2*r.floor.width();
            SmokeScreen.seedFromCast(mixed,8,h);SmokeScreen.seedFromCast(mixed,8,peer);
            check(smoke.provenOwnerAt(mixed)==null,"mixed smoke cannot claim a false source");
            if(friendly)CoopWandAreaSmoke.disableFriendlyFire(r,peer);
        }
        static void gasFriendly(CoopGeneratedRun r,int seat,String source,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];collectGas(r,seat,0,false);
            p.HP=p.HT=1000;
            prepare(r,seat,0,3);
            Rat target=CoopWandAreaSmoke.rat(r,c,1000,1000);Actor.rebaseCoopActor(target,180f);
            Buff.affect(h,LuckyCoin.LuckyStrikeTracker.class,10);
            shoot(r,h,source,c,true);
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas gas=(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas)r.floor.blobs.get(TOXIC);
            int hp=p.HP,targetHp=target.HP;
            long own=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            for(int i=0;i<1000&&(gas.provenOwnerAt(p.pos)!=h||target.HP==targetHp);i++)CoopWandAreaSmoke.next(r);
            check(gas.provenOwnerAt(p.pos)==h&&target.HP<targetHp&&p.HP==hp
                    &&r.party.combatStats().run(seat).dealt>own&&r.party.combatStats().run(1-seat).dealt==other,
                    "actual propagated native gas reaches peer and hurts enemy only with proven owner");
            CoopWandAreaSmoke.allowFriendlyFire(r);
            for(int i=0;i<200&&p.HP==hp;i++)CoopWandAreaSmoke.next(r);
            check(p.HP<hp,"propagated native gas harms peer only after mutual opt-in");
            CoopWandAreaSmoke.disableFriendlyFire(r,p);hp=p.HP;
            for(int i=0;i<200&&gas.volume>0;i++)CoopWandAreaSmoke.next(r);
            check(p.HP==hp,"revoking consent stops later harm from the same gas");
        }
        static void unsupported(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat];terrain(h,2);
            Class<com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas> unsafe=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas.class;
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.seed(h.pos+1,8,unsafe));
            CoopConsumableSmoke.waitDue(r,h);
            float energy=h.buff(Ninja_Energy.class).energy;
            act(r,h,Kind.NINJA_TRANSPORT,-1,2,false);
            check(h.buff(Ninja_Energy.class).energy==energy&&h.buff(STORAGE)==null&&com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(h.pos+1,unsafe)>0
                    &&!r.driver.journal().snapshot(seat).ninjaGasCaptureAllowed,"unported cloud capture stops atomically, not silently deletes gas");
            // Simulate a legitimately captured legacy marker from a previous build.
            Ninja_Energy.Gas_Storage old=Buff.affect(h,STORAGE);old.blobs.put(unsafe,new com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas());
            act(r,h,Kind.NINJA_THROW_PREPARE,-1,2,false);
            check(h.buff(Ninja_Energy.class).energy==energy&&h.buff(PENDING)==null&&h.buff(STORAGE)==old
                    &&!r.driver.journal().snapshot(seat).ninjaThrowGasSafe,"legacy unsupported storage not silently released or discarded");
        }
        static void friendly(CoopGeneratedRun r,int seat,String source,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];CoopFirstShopSmoke.moveFixture(r,p,c);r.party.refreshVision();
            p.HP=p.HT=1000;
            prepare(r,seat,0,3);
            int hp=p.HP;
            shoot(r,h,source,c,false);
            check(p.HP==hp&&p.buff(Bleeding.class)==null&&h.buff(PENDING)!=null,"default no friendly damage or marker use");
            CoopWandAreaSmoke.allowFriendlyFire(r);CoopConsumableSmoke.waitDue(r,h);
            Buff.affect(h,LuckyCoin.LuckyStrikeTracker.class,10);
            shoot(r,h,source,c,true);
            check(p.HP<hp&&p.buff(Bleeding.class)!=null&&p.buff(Bleeding.class).responsibleChar(p)==h
                    &&p.buff(Cripple.class)!=null&&h.buff(PENDING)==null,"consented actual bleed and source");
            CoopWandAreaSmoke.disableFriendlyFire(r,p);
            hp=p.HP;
            for(int i=0;i<100&&p.buff(Bleeding.class)!=null;i++)CoopWandAreaSmoke.next(r);
            check(p.HP==hp&&p.buff(Bleeding.class)==null,"revocation of consent prevents delayed attributed bleed");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),mode=Integer.parseInt(args[1]);String stage=args[2],source=args[3];
            boolean actual=args.length>5&&args[5].equals("actual");
            int rank=args.length>6?Integer.parseInt(args[6]):3;
            long rng=args.length>7?Long.parseLong(args[7]):12345L;
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ninja-throw-"),"0.3.2fix1",1006);
            if(stage.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[4]))){
                    Bundle root=store.read(),proof=root.getBundle("throw_proof");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        Hero h=r.party.heroes()[seat];int c=proof.getInt("cell");
                        check(actual&&h.heroClass==HeroClass.NINJA&&h.subClass==HeroSubClass.NINJA_MASTER&&h.buff(PENDING)!=null
                                &&h.buff(Ninja_Energy.class).energy==proof.getFloat("energy")
                                &&h.buff(STORAGE)!=null&&h.buff(STORAGE).blobs.containsKey(TOXIC)
                                &&r.party.heroes()[1-seat].buff(PENDING)==null,"fresh JVM native character, prepared marker, own energy and stored gas");
                        checkSource(r,seat,mode,source,c,rng);
                        com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas gas=(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas)r.floor.blobs.get(TOXIC);
                        check(gas.provenOwnerAt(c)==h&&gas.volumeAt(c,TOXIC)==30&&h.buff(STORAGE)==null,"fresh JVM prepared attack releases actual attributed gas");
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopNinjaSmoke.seed(),actual&&seat==0?HeroClass.NINJA:HeroClass.ROGUE,
                    actual&&seat==1?HeroClass.NINJA:HeroClass.ROGUE)){
                int c=fixture(r,seat,mode,actual,rank,source);
                if(stage.equals("gas")||stage.equals("gas-empty"))gas(r,seat,mode,source,c,stage.equals("gas-empty"));
                else if(stage.equals("unsupported"))unsupported(r,seat);
                else if(stage.equals("friendly"))friendly(r,seat,source,c);
                else if(stage.equals("gas-friendly"))gasFriendly(r,seat,source,c);
                else if(stage.equals("clouds")||stage.equals("clouds-ff"))cloudPair(r,seat,source,c,stage.equals("clouds-ff"));
                else{
                    if(stage.equals("write"))collectGas(r,seat,mode,false);
                    prepare(r,seat,mode,rank);
                    if(stage.equals("write")){
                        check(actual,"actual diagnostic class and Mask selection");
                        Bundle root=r.checkpoint(),proof=new Bundle();proof.put("cell",c);proof.put("energy",r.party.heroes()[seat].buff(Ninja_Energy.class).energy);
                        root.put("throw_proof",proof);
                        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[4]))){store.write(root);}
                    }else if(stage.equals("empty"))empty(r,seat,mode,source,c);
                    else if(stage.equals("miss"))miss(r,seat,mode,source,c);
                    else if(stage.equals("switch")){
                        check(mode==0,"normal preparation before actual impact terrain changes");
                        Hero owner=r.party.heroes()[seat];
                        terrain(owner,2);
                        com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(owner.pos-1,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER);
                        checkSource(r,seat,2,source,c,rng);
                    }else if(stage.equals("followup")){
                        check(mode!=2,"normal/grass empty flight before later native hit");
                        empty(r,seat,mode,source,c);
                        checkSource(r,seat,mode,source,c,rng);
                    }else checkSource(r,seat,mode,source,c,rng);
                }
            }
            System.out.println("PASS native Ninja Throw mode="+mode+" seat="+seat+" "+stage+" source="+source+" actual="+actual+" rank="+rank);
        }
    }

    public static final class CoopNinjaSmoke {
        public static long seed(){return CoopDwarfKingRecoverySmoke.seed();}
        static void near(float a,float b,String label){check(Math.abs(a-b)<.005f,label+" "+a+" vs "+b);}
        static void rank(CoopGeneratedRun r,Hero h,Talent t,int n){
            for(int i=0;i<n;i++)act(r,h,Kind.UPGRADE_TALENT,t.ordinal()+1,i,true);
            check(h.rawTalentPoints(t)==n,"actual original rank "+t);
        }
        static void initializeFixture(CoopGeneratedRun r,int seat,boolean actual){
            Hero h=r.party.heroes()[seat];
            CoopTransitionSmoke.clearThreats(r);
            if(actual){
                check(h.heroClass==HeroClass.NINJA&&h.belongings.weapon instanceof Wakizashi
                        &&h.belongings.artifact instanceof Shuriken_Box,"actual native Ninja initial setup");
            }else{
                h.heroClass=HeroClass.NINJA;h.talents.clear();Talent.initClassTalents(h);
                Wakizashi blade=new Wakizashi();blade.identify();check(blade.collect(h.belongings.backpack),"native Wakizashi fixture");
                CoopEquipmentSmoke.equip(r,h,blade,CoopEquipment.PRIMARY);
                Shuriken_Box box=new Shuriken_Box();box.identify();check(box.collect(h.belongings.backpack),"native box fixture");
                CoopEquipmentSmoke.equip(r,h,box,CoopEquipment.ARTIFACT);
            }
            h.upLevel(15);
            r.party.refreshVision();
        }
        public static int prepareFeintTcp(CoopGeneratedRun r,int seat){
            initializeFixture(r,seat,false);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            rank(r,h,Talent.FEINT,2);
            Food food=new Food();food.quantity(3);check(food.collect(h.belongings.backpack),"real network food stack");
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,p,c-w);
            r.party.refreshVision();CoopConsumableSmoke.waitDue(r,h);return c;
        }
        public static int prepareTatteki(CoopGeneratedRun r,int seat,boolean actual){
            for(int n=0;n<2;n++){initializeFixture(r,n,actual);r.party.heroes()[n].upLevel(13);}
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int depth=Dungeon.depth;Dungeon.depth=10;
            check(r.party.ledger().registerBoss(10,0,97122),"fixture original mask receipt");
            r.floor.drop(new TengusMask(),h.pos);
            int id=-1;for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(seat).visibleHeaps)if(heap.cell==h.pos)id=heap.itemHandle;
            act(r,h,Kind.PICKUP_ITEM,id,0,true);Dungeon.depth=depth;
            check(r.party.masteryUnlocked(),"one physical shared mask");
            for(Hero owner:r.party.heroes()){
                act(r,owner,Kind.CHOOSE_SUBCLASS,HeroSubClass.TATTEKI_NINJA.ordinal()+1,0,true);
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki gun=gun(owner);
                check(gun!=null&&owner.belongings.secondWep()==null&&gun.isIdentified(),"native solo mastery kit granted exactly once");
                act(r,owner,Kind.CHOOSE_SUBCLASS,HeroSubClass.TATTEKI_NINJA.ordinal()+1,0,false);
                act(r,owner,Kind.EQUIP_ITEM,handle(r,owner,gun),1,false);
                CoopEquipmentSmoke.equip(r,owner,gun,CoopEquipment.SECONDARY);
                rank(r,owner,Talent.SOKO,owner==h?2:1);
                rank(r,owner,Talent.KONO_FUKUSA,1);
                check(owner.belongings.secondWep()==gun&&owner.belongings.weapon instanceof Wakizashi,"physical secondary native slot");
            }
            h.belongings.weapon.level(4);peer.belongings.weapon.level(1);
            h.lvl=21;peer.lvl=17;
            check(gun(h).buffedLvl()==4&&gun(peer).buffedLvl()==1&&gun(h).max(4)==145&&gun(peer).max(1)==95,"native wearer level scaling, not seat0 singleton");
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,peer,c-w);
            Rat target=CoopWandAreaSmoke.rat(r,c,10000,10000);target.state=target.PASSIVE;
            Buff.affect(target,Paralysis.class,100f);Actor.rebaseCoopActor(target,200f);
            Rat bystander=CoopWandAreaSmoke.rat(r,c+w,10000,10000);
            Buff.affect(bystander,Paralysis.class,100f);Actor.rebaseCoopActor(bystander,200f);
            for(Hero owner:r.party.heroes()){
                ThrowingKnife knife=new ThrowingKnife();knife.identify();check(knife.collect(owner.belongings.backpack),"physical native mark projectile");
                knife=owner.belongings.getItem(ThrowingKnife.class);
                Buff.affect(owner,LuckyCoin.LuckyStrikeTracker.class,100f);
                r.party.refreshVision();act(r,owner,Kind.THROW_MISSILE,handle(r,owner,knife),c,true);
                check(target.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki.Fix.class)!=null
                        &&target.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki.Fix.class).markedBy(owner),"actual missile hits add independent original mark");
            }
            CoopConsumableSmoke.waitDue(r,h);r.party.refreshVision();
            return c;
        }
        static com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki gun(Hero h){
            return h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki.class);
        }
        static void fireTatteki(CoopGeneratedRun r,int seat,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Rat target=(Rat)Actor.findChar(c);
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki.Fix fix=target.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki.Fix.class);
            check(fix.markedBy(h)&&fix.markedBy(p),"two actual owner marks");
            act(r,p,Kind.SHOOT_TATTEKI,handle(r,h,gun(h)),c,false);
            act(r,h,Kind.SHOOT_TATTEKI,handle(r,h,gun(h)),p.pos,false);
            CoopConsumableSmoke.waitDue(r,h);
            int hp=target.HP;long dealt=r.party.combatStats().run(seat).dealt;
            act(r,h,Kind.SHOOT_TATTEKI,handle(r,h,gun(h)),c,true);
            check(!fix.markedBy(h)&&fix.markedBy(p)&&target.HP<hp
                    &&r.party.combatStats().run(seat).dealt-dealt==hp-target.HP,"only one consuming marked native hit and correct attribution");
            check(h.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki.LoadCooldown.class)!=null
                    &&p.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki.LoadCooldown.class)==null
                    &&Math.abs(h.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki.LoadCooldown.class).cooldown()-23f)<.001f,
                    "rank 2 original 23 turn personal load cooldown");
            // The directly hit target can recover from Terror through original damage logic.
            // Observe an independent visible mob that did not receive the hit.
            Char bystander=Actor.findChar(c+r.floor.width());
            check(bystander.buff(Terror.class)!=null&&bystander.buff(Terror.class).object==h.id(),"native terror is actual shooter");
            for(int n=0;n<2;n++){
                CoopWorldJournal.Frame f=r.driver.journal().snapshot(n);
                check(f.event.kind==Kind.SHOOT_TATTEKI&&f.event.targetCell==c&&(n==seat||f.event.targetId==-1),"private physical gun handle, public cell");
                CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(f,true,-1)),n);
            }
            act(r,h,Kind.SHOOT_TATTEKI,handle(r,h,gun(h)),c,false);
            hp=target.HP;act(r,p,Kind.SHOOT_TATTEKI,handle(r,p,gun(p)),c,true);
            check(target.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki.Fix.class)==null&&target.HP<hp
                    &&p.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki.LoadCooldown.class)!=null,"second own marker consumed independently");
            System.out.println("PASS original native Tatteki dual owned marks, fire, cooldown, terror seat "+seat);
        }
        static void feint(CoopGeneratedRun r,int seat,boolean actual){
            initializeFixture(r,seat,actual);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            rank(r,h,Talent.FEINT,2);
            Food food=new Food();food.quantity(4);check(food.collect(h.belongings.backpack),"real stack");
            food=h.belongings.getItem(Food.class);
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,p,c-w);
            Rat rat=CoopWandAreaSmoke.rat(r,c+2,500,500);
            rat.state=rat.SLEEPING;
            r.party.refreshVision();
            int handle=handle(r,h,food),quantity=food.quantity();
            act(r,p,Kind.THROW_ITEM,handle,c,false);
            act(r,h,Kind.THROW_ITEM,handle,p.pos,false);
            CoopConsumableSmoke.waitDue(r,h);
            float due=Actor.absoluteTime()+h.cooldown();
            act(r,h,Kind.THROW_ITEM,handle,c,true);
            near(Actor.absoluteTime()+h.cooldown()-due,1f,"ordinary original throw one turn");
            Bundle mob=new Bundle();rat.storeInBundle(mob);
            check(rat.state==rat.WANDERING&&mob.getInt("target")==c,"native beckon by thrown food");
            check(food.quantity()==quantity-1&&r.floor.heaps.get(c).peek() instanceof Food,"physical food lands without duplication");
            near(h.buff(Talent.FeintCooldown.class).cooldown(),15f,"native rank two cooldown");
            check(p.buff(Talent.FeintCooldown.class)==null,"peer cooldown unchanged");
            check(r.driver.journal().snapshot(seat).event.kind==Kind.THROW_ITEM,"native committed throw");
            check(r.driver.journal().snapshot(seat).event.targetCell==c&&r.driver.journal().snapshot(1-seat).event.targetId==-1,"no inventory handle disclosure");
            rat.destroyWithoutRewards();r.party.refreshVision();
            CoopConsumableSmoke.waitDue(r,h);
            float expiry=Actor.absoluteTime()+h.buff(Talent.FeintCooldown.class).cooldown();
            act(r,h,Kind.THROW_ITEM,handle(r,h,food),c+w,true);
            near(Actor.absoluteTime()+h.buff(Talent.FeintCooldown.class).cooldown(),expiry,"throw during cooldown does not refresh");
            System.out.println("PASS original native FEINT owner and physical toss seat "+seat);
        }
        static void starter(CoopGeneratedRun r,int seat,boolean actual){
            initializeFixture(r,seat,actual);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            rank(r,h,Talent.NINJA_MEAL,2);
            // Native identification now admits publicly curse-resolved ordinary missiles.
            // Retain the wrong-class denial, and exercise the actual owner's two ranks.
            act(r,p,Kind.UPGRADE_TALENT,Talent.HUNTING_INTUITION.ordinal()+1,0,false);
            rank(r,h,Talent.HUNTING_INTUITION,2);
            rank(r,h,Talent.YUNYING_MEAL,2);rank(r,h,Talent.XIA,2);
            Shuriken_Box box=h.belongings.getItem(Shuriken_Box.class);
            CoopConsumableSmoke.waitDue(r,h);
            int charge=box.coopCharge(),meals=Dungeon.eat_item;
            Food food=new Food();check(food.collect(h.belongings.backpack),"native food");
            food=h.belongings.getItem(Food.class);
            long before=h.actionSpendCount();float due=Actor.absoluteTime()+h.cooldown();
            act(r,h,Kind.EAT_RATION,handle(r,h,food),0,true);
            check(box.coopCharge()==charge+2&&Dungeon.eat_item==meals+1&&h.buff(Invisibility.class)!=null
                    &&p.buff(Invisibility.class)==null&&h.actionSpendCount()>before,"owner meal box refill/invisibility and native shared use cap");
            near(Actor.absoluteTime()+h.cooldown()-due,1f,"native fast meal");
            check(h.buff(Invisibility.class).cooldown()>=3.99f,"native 4-turn invisibility");
            ThrowingKnife m=new ThrowingKnife();m.quantity(2);check(m.collect(h.belongings.backpack),"physical un-ID missile");
            check(!m.isIdentified()&&!m.coopThrowAllowed(h),"unreviewed unknown sets remain closed");
            int c=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,p,c-r.floor.width());
            Rat rat=CoopWandAreaSmoke.rat(r,c,500,500);r.party.refreshVision();
            CoopConsumableSmoke.waitDue(r,h);
            Buff.affect(h,LuckyCoin.LuckyStrikeTracker.class);
            act(r,h,Kind.THROW_MISSILE,handle(r,h,m),rat.pos,false);
            m.identify(); // controlled ordinary base-set fixture; unknown/upgraded sets not claimed
            CoopMissileSmoke.fire(r,h,m,rat.pos,true);
            check(rat.HP<500,"native known ordinary missile hits");
            rat.destroyWithoutRewards();r.party.refreshVision();
            ScrollOfMagicMapping scroll=new ScrollOfMagicMapping();scroll.identify();
            check(scroll.collect(h.belongings.backpack),"physical mapping scroll");
            scroll=h.belongings.getItem(ScrollOfMagicMapping.class);
            act(r,h,Kind.READ_SCROLL,handle(r,h,scroll),0,true);
            check(h.buff(Talent.XiaDef.class)!=null&&h.buff(Talent.XiaDef.class).cooldown()>=4.99f
                    &&p.buff(Talent.XiaDef.class)==null,"native scroll-triggered personal 5-turn dodge buff");
            System.out.println("PASS Ninja native starter meal, ordinary missile and scroll seat "+seat+" actual="+actual);
        }
        public static void prepareArmor(CoopGeneratedRun r,int seat,boolean actual){
            // Always use genuine native floor, bosses, crown and legal talent upgrades.
            CoopDwarfKingRecoverySmoke.prepare(r,0);CoopDwarfKingRecoverySmoke.enter(r);
            DwarfKing b=CoopDwarfKingRecoverySmoke.boss(r);
            CoopDwarfKingRecoverySmoke.phase2(r,b,false);CoopDwarfKingRecoverySmoke.clearBoss(r,b);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            initializeFixture(r,seat,actual);
            int cell=CoopFirstShopSmoke.findDrop(r,KingsCrown.class);
            act(r,h,Kind.CHOOSE_ARMOR_ABILITY,3,0,false);
            CoopFirstShopSmoke.moveFixture(r,h,cell);
            int id=-1;
            for(CoopWorldJournal.HeapView v:r.driver.journal().snapshot(seat).visibleHeaps)if(v.cell==cell)id=v.itemHandle;
            check(id>0,"physical native crown");
            act(r,h,Kind.PICKUP_ITEM,id,0,true);check(r.party.crownUnlocked(),"real crown unlocked");
            act(r,h,Kind.CHOOSE_ARMOR_ABILITY,3,0,true);
            check(h.armorAbility instanceof OneSword&&h.belongings.armor instanceof NinjaArmor&&p.armorAbility==null,"only actual owner original ninja armor");
            h.lvl=30;h.HP=h.HT=1000;
            rank(r,h,Talent.OFFENSIVE,2);rank(r,h,Talent.GLIMPSE,2);rank(r,h,Talent.KILL_CONTINUE,3);
            ((ClassArmor)h.belongings.armor).charge=100;
            CoopConsumableSmoke.waitDue(r,h);
        }
        static void use(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            ClassArmor a=(ClassArmor)h.belongings.armor;
            // A guaranteed hit is not a guaranteed kill: native +0 tier-one
            // weapons may roll 1 against the Rat's native 0..1 armor. Keep
            // both original physical weapons/traits and DR; legal +4 fixture
            // weapons make the one-HP kill deterministic without fake damage.
            check(h.belongings.weapon instanceof Wakizashi&&p.belongings.weapon!=null,"physical native melee weapons");
            h.belongings.weapon.level(4);p.belongings.weapon.level(4);
            check(h.belongings.weapon.min()>=5&&p.belongings.weapon.min()>=5,"actual weapon minimum exceeds native Rat armor");
            float speed=h.speed(),attack=h.attackDelay(),peerSpeed=p.speed(),peerAttack=p.attackDelay();
            float charge=a.charge,cost=h.armorAbility.chargeUse(h);
            Buff.affect(h,Invisibility.class,20f);Buff.affect(p,Invisibility.class,20f);
            CoopConsumableSmoke.waitDue(r,h);
            float time=Actor.absoluteTime()+h.cooldown();
            act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
            near(a.charge,charge-cost,"native armor charge");
            near(Actor.absoluteTime()+h.cooldown()-time,1f,"native one turn activation");
            OneSword.OKU_OneSword buff=h.buff(OneSword.OKU_OneSword.class);
            check(buff!=null&&p.buff(OneSword.OKU_OneSword.class)==null&&h.invisible==0&&p.invisible>0,"actual self-only sword and invisibility dispel");
            near(buff.cooldown(),10f,"native 10-turn effect");
            near(h.speed()/speed,2.75f,"native GLIMPSE rank 2 speed");
            near(attack/h.attackDelay(),1.75f,"native OFFENSIVE rank 2 attack speed");
            near(p.speed(),peerSpeed,"peer movement untouched");
            near(p.attackDelay(),peerAttack,"peer attack untouched");
            Rat rat=CoopFreemanContractSmoke.target(r,h);
            // Wakizashi carries the original blade trait; never assume its coefficient.
            int mult=Talent.onAttackProcMult(h,rat,100);
            int expected=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon.hasTrait(h.belongings.weapon,
                    com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon.WeaponTrait.ONE_SWORD_BLADE,h)?180:160;
            check(Math.abs(mult-expected)<=1,"native blade multiplier "+mult+" expected "+expected);
            check(Talent.onAttackProcMult(p,rat,100)==100,"peer damage not inherited");
            rat.HP=1;
            CoopConsumableSmoke.waitDue(r,h);
            float old=Actor.absoluteTime()+buff.cooldown();long dealt=r.party.combatStats().run(seat).dealt;
            long peerDealt=r.party.combatStats().run(1-seat).dealt,calls=h.actionSpendCount();
            Buff.affect(h,LuckyCoin.LuckyStrikeTracker.class);
            act(r,h,Kind.ATTACK,rat.id(),0,true);
            check(!rat.isAlive()&&r.party.combatStats().run(seat).dealt-dealt==1
                    &&r.party.combatStats().run(1-seat).dealt==peerDealt
                    &&h.actionSpendCount()==calls+1,"native actual owner melee kill and exact health loss");
            near(Actor.absoluteTime()+buff.cooldown(),old+3,"actual owner's original kill extension");
            Rat other=CoopFreemanContractSmoke.target(r,p);other.HP=1;
            CoopConsumableSmoke.waitDue(r,p);old=Actor.absoluteTime()+buff.cooldown();
            peerDealt=r.party.combatStats().run(1-seat).dealt;dealt=r.party.combatStats().run(seat).dealt;
            calls=p.actionSpendCount();
            Buff.affect(p,LuckyCoin.LuckyStrikeTracker.class);
            act(r,p,Kind.ATTACK,other.id(),0,true);
            check(!other.isAlive()&&r.party.combatStats().run(1-seat).dealt-peerDealt==1
                    &&r.party.combatStats().run(seat).dealt==dealt
                    &&p.actionSpendCount()==calls+1,"actual peer kill and exact health loss");
            near(Actor.absoluteTime()+buff.cooldown(),old,"peer kill does not renew owner's sword");
            for(int s=0;s<2;s++)CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(s),true,-1)),s);
            System.out.println("PASS Ninja native OneSword owner timing, speed, hit and kill extensions seat "+seat);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];boolean actual=args.length>3&&args[3].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-ninja-"),"0.3.2fix1",1006);
            if(mode.equals("tatteki-cooldown-write")||mode.equals("tatteki-cooldown-read")){
                if(mode.endsWith("write")){
                    check(actual,"isolated actual class diagnostic only");
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(seed(),HeroClass.NINJA,HeroClass.NINJA)){
                        fireTatteki(r,seat,prepareTatteki(r,seat,true));
                        Bundle state=r.checkpoint(),proof=new Bundle();
                        for(int n=0;n<2;n++){
                            com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki.LoadCooldown cd=r.party.heroes()[n].buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki.LoadCooldown.class);
                            proof.put("id"+n,cd.id());proof.put("deadline"+n,Actor.absoluteTime()+cd.cooldown());
                        }
                        state.put("tatteki_cooldown",proof);
                        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(state);}
                    }
                }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                    Bundle state=store.read(),proof=state.getBundle("tatteki_cooldown");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                        for(int n=0;n<2;n++){
                            Hero h=r.party.heroes()[n];
                            com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki.LoadCooldown cd=h.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki.LoadCooldown.class);
                            check(cd!=null&&cd.id()==proof.getInt("id"+n)&&!gun(h).coopAimAllowed(h),"fresh native reload actor ID");
                            near(Actor.absoluteTime()+cd.cooldown(),proof.getFloat("deadline"+n),"exact cooldown absolute expiry");
                            r.party.inputs().setConnected(n,true);
                        }
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        for(int i=0;i<1000&&(!gun(r.party.heroes()[0]).coopAimAllowed(r.party.heroes()[0])||!gun(r.party.heroes()[1]).coopAimAllowed(r.party.heroes()[1]));i++)CoopWandAreaSmoke.next(r);
                        for(Hero h:r.party.heroes())check(gun(h).coopAimAllowed(h),"native actor time expires reload and reopens aim");
                        System.out.println("PASS fresh Tatteki independent cooldown actor expiry seat "+seat);
                    }
                }
                return;
            }
            if(mode.equals("tatteki")||mode.equals("tatteki-write")||mode.equals("tatteki-read")){
                if(mode.equals("tatteki-read")){
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                        for(int n=0;n<2;n++){r.party.inputs().setConnected(n,true);}
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        Hero h=r.party.heroes()[seat];int cell=h.pos+1;
                        check(gun(h).buffedLvl()==4,"fresh process owner native primary level");
                        fireTatteki(r,seat,cell);
                    }
                }else{
                    HeroClass type=actual?HeroClass.NINJA:HeroClass.ROGUE;
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(seed(),type,type)){
                        int cell=prepareTatteki(r,seat,actual);
                        if(mode.equals("tatteki-write")){check(actual,"actual diagnostic class only");try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}}
                        else fireTatteki(r,seat,cell);
                    }
                }
                return;
            }
            if(mode.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    check(h.heroClass==HeroClass.NINJA&&h.armorAbility instanceof OneSword
                            &&h.buff(OneSword.OKU_OneSword.class)!=null&&p.buff(OneSword.OKU_OneSword.class)==null
                            &&h.pointsInTalent(Talent.KILL_CONTINUE)==3,"actual scratch gate fresh JVM exact original skill/talents");
                }
            }else{
                HeroClass a=actual?HeroClass.NINJA:HeroClass.ROGUE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(seed(),seat==0?a:HeroClass.WARRIOR,seat==1?a:HeroClass.MAGE)){
                    if(mode.equals("starter"))starter(r,seat,actual);
                    else if(mode.equals("feint"))feint(r,seat,actual);
                    else{prepareArmor(r,seat,actual);use(r,seat);
                        if(mode.equals("write")&&actual){try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}}
                    }
                }
            }
        }
    }
    /** The five native AT400 combat blueprints, physical scroll receipt, actual AI attacks and fresh JVM. */
    public static final class CombatDroneSmoke {
        public static final String[] MODELS={"FlashDrone","LaserDrone","AnesthesiaDrone","RaidDrone","ShockDrone"};
        private static final Class<?>[] PROGRAMS={com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse.class,
                com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging.class,
                com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfLullaby.class,
                com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRage.class,
                com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTerror.class};
        public static void fixture(CoopGeneratedRun r,int seat,int model){
            fixture(r,seat,model,false);
        }
        public static void fixture(CoopGeneratedRun r,int seat,int model,boolean actual){
            if(actual) {
                CoopTransitionSmoke.clearThreats(r);
                Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
                for(Hero owner:r.party.heroes()){
                    check(owner.heroClass==HeroClass.DM400&&owner.belongings.artifact instanceof InstructionTool,"actual original DM400 starter");
                    owner.upLevel(15);
                }
                int depth=Dungeon.depth;Dungeon.depth=10;
                check(r.party.ledger().registerBoss(10,0,97125),"real native mastery item fixture");
                r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.TengusMask(),h.pos);
                int id=-1;
                for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(seat).visibleHeaps)if(heap.cell==h.pos)id=heap.itemHandle;
                act(r,h,Kind.PICKUP_ITEM,id,0,true);
                Dungeon.depth=depth;
                for(Hero owner:r.party.heroes()){
                    InstructionTool starter=QuickToolSmoke.tool(owner);
                    act(r,owner,Kind.CHOOSE_SUBCLASS,HeroSubClass.AT400.ordinal()+1,0,true);
                    check(owner.subClass==HeroSubClass.AT400&&QuickToolSmoke.tool(owner)==starter,"native AT400 Mask selection retains exact starter");
                }
                int c=CoopWandAreaSmoke.blastCenter(r);
                CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,peer,c-r.floor.width());
                r.party.refreshVision();
            }else QuickToolSmoke.fixture(r,seat);
            for(Hero h:r.party.heroes()){
                Item scroll=(Item)com.watabou.utils.Reflection.newInstance(PROGRAMS[model-1]);
                scroll.identify(false);check(scroll.collect(h.belongings.backpack),"physical native programming scroll");
            }
        }
        public static String scrollType(int model){return PROGRAMS[model-1].getSimpleName();}
        private static Item program(Hero h,int model){
            for(Item item:h.belongings.backpack)if(item.getClass()==PROGRAMS[model-1])return item;
            throw new AssertionError("missing own blueprint scroll");
        }
        private static void rank(CoopGeneratedRun r,Hero h,Talent talent,int count){
            for(int i=0;i<count;i++)act(r,h,Kind.UPGRADE_TALENT,talent.ordinal()+1,i,true);
        }
        private static InstructionTool.Drone owned(Hero h,int model){
            for(InstructionTool.Drone d:InstructionTool.coopDrones(h))if(MODELS[model-1].equals(d.getClass().getSimpleName()))return d;
            return null;
        }
        private static void live(CoopGeneratedRun r,int seat,int model,String path,boolean actual)throws Exception{
            fixture(r,seat,model,actual);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            rank(r,h,Talent.QUICK_TOOL,1);rank(r,p,Talent.QUICK_TOOL,1);
            rank(r,h,Talent.RECOVER_CHARGE,1);rank(r,h,Talent.FLY_DRONE,1);
            InstructionTool tool=QuickToolSmoke.tool(h),peerTool=QuickToolSmoke.tool(p);
            InstructionTool.Drone base=QuickToolSmoke.make(r,h,p),peer=QuickToolSmoke.make(r,p,h);
            base.state=base.PASSIVE;peer.state=peer.PASSIVE;
            int cell=base.pos,oldId=base.id();
            Item scroll=program(h,model),foreign=program(p,model);
            act(r,h,Kind.DRONE_UPGRADE,handle(r,h,tool),handle(r,p,foreign),false);
            DM400TalentSmoke.decision(r,h);
            int charge=tool.coopCharge(),otherCharge=peerTool.coopCharge(),count=scroll.quantity();
            long actions=h.actionSpendCount();
            act(r,h,Kind.DRONE_UPGRADE,handle(r,h,tool),handle(r,h,scroll),true);
            InstructionTool.Drone d=owned(h,model);
            int expectedHP=3+(int)(h.HT*(model==1?.2f:model==3?.33f:.1f));
            check(d!=null&&d.pos==cell&&d.id()!=oldId&&Actor.findById(oldId)==null&&!r.floor.mobs.contains(base)
                    &&d.HP==expectedHP&&d.HT==expectedHP&&d.summonOwner()==h&&peer.summonOwner()==p&&peerTool.coopBlueprintMask()==0
                    &&tool.coopBlueprintMask()==1<<(model-1)&&tool.coopCharge()==Math.min(charge+1,tool.coopCap())
                    &&peerTool.coopCharge()==otherCharge&&h.actionSpendCount()==actions+1&&h.cooldown()==1f,
                    "actual program replaces only own base at same location with native owner stats");
            check(!h.belongings.backpack.contains(scroll)&&p.belongings.backpack.contains(foreign)&&count==1,"one physical own scroll");
            act(r,h,Kind.DRONE_MAKE,handle(r,h,tool),0,false);
            act(r,h,Kind.DRONE_MAKE,handle(r,h,tool),model%5+1,false);
            act(r,h,Kind.DRONE_MAKE,handle(r,h,tool),model,true);
            check(InstructionTool.coopDrones(h).size()==2&&InstructionTool.coopDrones(p).size()==1,"actual manufacture selected exact blueprint");
            // Native FLY_DRONE provides two forced evasions at rank 1; no partner borrowing.
            check(d.defenseSkill(peer)==Char.INFINITE_EVASION&&d.defenseSkill(peer)==Char.INFINITE_EVASION
                    &&d.defenseSkill(peer)!=Char.INFINITE_EVASION&&peer.defenseSkill(d)!=Char.INFINITE_EVASION,
                    "consumable native own dodge count");
            // Place a real high-HP target in a currently visible safe adjacent tile.
            int target=-1;
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int c=d.pos+off;
                if(InstructionTool.safeDroneCell(r.floor,c)&&h.fieldOfView[c]){target=c;break;}
            }
            check(target>=0,"safe visible native drone target");
            Rat rat=new Rat();rat.HP=rat.HT=500;rat.defenseSkill=0;rat.pos=target;rat.state=rat.SLEEPING;
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(rat,90f);r.party.refreshVision();
            InstructionTool.InstructionMark.markFor(p,rat,3);
            if(model==1){
                d.attackProc(rat,8);
                check(rat.buff(Blindness.class)==null,"partner mark cannot proc flash blindness");
            }
            InstructionTool.InstructionMark.markFor(h,rat,3);
            // Verify each native status branch with deterministic isolated RNG kicks.
            boolean status=false;
            for(int n=0;n<50&&!status;n++){
                com.watabou.utils.Random.pushGenerator(7000L+n);
                try{d.attackProc(rat,8);}finally{com.watabou.utils.Random.popGenerator();}
                status=model==1?rat.buff(Blindness.class)!=null:model==2?rat.buff(Burning.class)!=null
                        :model==3?rat.buff(Vertigo.class)!=null:model==4?rat.buff(Amok.class)!=null:rat.buff(Terror.class)!=null;
            }
            check(status,"native marked model-specific control status");
            // The real scheduler must then execute an actual attack by a manufactured drone.
            if(!rat.isAlive())throw new AssertionError("controlled target must survive status checks");
            r.party.refreshVision();
            act(r,h,Kind.DRONE_GUIDE,handle(r,h,tool),rat.pos,true);
            boolean hit=false;
            for(int n=0;n<700&&!hit&&rat.isAlive();n++){
                Actor due=r.driver.due();int before=rat.HP;
                CoopWandAreaSmoke.next(r);
                hit=due instanceof InstructionTool.Drone&&((InstructionTool.Drone)due).summonOwner()==h&&rat.HP<before;
            }
            check(hit,"scheduled native drone actor actually reduced target HP");
            act(r,h,Kind.DRONE_RECYCLE,handle(r,h,tool),peer.id(),false);
            // Stop incidental combat and preserve the exact two advanced actors.
            if(rat.isAlive())rat.destroy();for(InstructionTool.Drone a:InstructionTool.coopDrones(h))a.state=a.PASSIVE;peer.state=peer.PASSIVE;
            com.shatteredpixel.shatteredpixeldungeon.levels.Level oldFloor=r.floor;
            int id=d.id(),peerId=peer.id();
            QuickToolSmoke.transition(r,LevelTransition.Type.REGULAR_EXIT);
            check(!oldFloor.mobs.contains(d)&&!oldFloor.mobs.contains(peer)&&r.floor.mobs.contains(d)&&r.floor.mobs.contains(peer)
                    &&Actor.findById(id)==d&&Actor.findById(peerId)==peer&&d.summonOwner()==h&&peer.summonOwner()==p
                    &&InstructionTool.coopDrones(h).size()==2,"native advanced and base actor migrate once with real owners");
            if(!actual)for(int i=0;i<2;i++){
                Hero owner=r.party.heroes()[i];owner.heroClass=i==0?HeroClass.WARRIOR:HeroClass.MAGE;owner.subClass=HeroSubClass.NONE;
                owner.metamorphedTalents.put(i==0?Talent.HOLD_FAST:Talent.DESPERATE_POWER,Talent.QUICK_TOOL);
            }
            CoopTransitionSmoke.untilHero(r);
            Bundle proof=new Bundle();proof.put("id",d.id());proof.put("peer",peer.id());proof.put("hp",d.HP);proof.put("clock",d.cooldown());
            Bundle root=r.checkpoint();root.put("combatDroneProof",proof);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
            System.out.println("PASS native combat drone "+MODELS[model-1]+" program, manufacture, status, scheduler and checkpoint seat="+seat);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),model=Integer.parseInt(args[1]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-combat-drone-"),"0.3.2fix1",1006);
            boolean actual=args.length>4&&"actual".equals(args[4]);
            if("write".equals(args[2]))try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual?HeroClass.DM400:HeroClass.WARRIOR,actual?HeroClass.DM400:HeroClass.MAGE)){live(r,seat,model,args[3],actual);}
            else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){
                Bundle root=store.read(),proof=root.getBundle("combatDroneProof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    if(actual)check(h.heroClass==HeroClass.DM400&&p.heroClass==HeroClass.DM400&&h.subClass==HeroSubClass.AT400&&p.subClass==HeroSubClass.AT400,"real DM400 class and mastery restored");
                    InstructionTool tool=QuickToolSmoke.tool(h),other=QuickToolSmoke.tool(p);
                    InstructionTool.Drone d=(InstructionTool.Drone)Actor.findById(proof.getInt("id"));
                    check(d!=null&&d.summonOwner()==h&&MODELS[model-1].equals(d.getClass().getSimpleName())
                            &&d.HP==proof.getInt("hp")&&Math.abs(d.cooldown()-proof.getFloat("clock"))<.0001f
                            &&tool.coopBlueprintMask()==1<<(model-1)&&other.coopBlueprintMask()==0&&InstructionTool.coopDrones(h).size()==2
                            &&((InstructionTool.Drone)Actor.findById(proof.getInt("peer"))).summonOwner()==p,"exact physical model, clock and program in fresh JVM");
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    r.party.refreshVision();
                    check(tool.canRecycleForCoop(h,d.id()),"restored own advanced drone visible and recyclable");
                    act(r,h,Kind.DRONE_RECYCLE,handle(r,h,tool),d.id(),true);
                    check(Actor.findById(d.id())==null&&InstructionTool.coopDrones(h).size()==1&&InstructionTool.coopDrones(p).size()==1,"actual advanced drone recycle after restore");
                    System.out.println("PASS fresh JVM combat drone "+MODELS[model-1]+" seat="+seat+" actual="+actual);
                }
            }
        }
    }
    /** Native AU400 blueprints, owner-local clocks and real scheduler effects. */
    public static final class AuxiliaryDroneSmoke {
        public static final String[] MODELS={"ScoutDrone","MirrorDrone","ProtectDrone","EscortDrone"};
        private static final Class<?>[] PROGRAMS={com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify.class,
                com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMirrorImage.class,
                com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation.class,
                com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping.class};
        public static String type(int model){return MODELS[model-6];}
        public static String scrollType(int model){return PROGRAMS[model-6].getSimpleName();}
        public static Item program(Hero owner,int model){
            for(Item item:owner.belongings.backpack)if(item.getClass()==PROGRAMS[model-6])return item;
            throw new AssertionError("real physical program");
        }
        public static AuxiliaryDrone owned(Hero owner,int model){
            for(InstructionTool.Drone drone:InstructionTool.coopDrones(owner))
                if(type(model).equals(drone.getClass().getSimpleName()))return (AuxiliaryDrone)drone;
            return null;
        }
        private static void rank(CoopGeneratedRun r,Hero owner,Talent t,int n){
            for(int i=0;i<n;i++)act(r,owner,Kind.UPGRADE_TALENT,t.ordinal()+1,i,true);
            check(owner.rawTalentPoints(t)==n,"actual native rank "+t);
        }
        public static void fixture(CoopGeneratedRun r,int seat,int model,boolean actual){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            if(actual){
                CoopTransitionSmoke.clearThreats(r);
                for(Hero owner:r.party.heroes()){
                    check(owner.heroClass==HeroClass.DM400&&owner.belongings.artifact instanceof InstructionTool,"actual original DM400 starter");
                    owner.upLevel(15);
                }
                int depth=Dungeon.depth;Dungeon.depth=10;
                check(r.party.ledger().registerBoss(10,0,97125),"real native mastery item fixture");
                r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.TengusMask(),h.pos);
                int id=-1;
                for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(seat).visibleHeaps)if(heap.cell==h.pos)id=heap.itemHandle;
                act(r,h,Kind.PICKUP_ITEM,id,0,true);
                Dungeon.depth=depth;
                for(Hero owner:r.party.heroes()){
                    act(r,owner,Kind.CHOOSE_SUBCLASS,HeroSubClass.AU400.ordinal()+1,0,true);
                    check(owner.subClass==HeroSubClass.AU400,"actual native AU400 Mask selection");
                    ScrollOfUpgrade upgrade=new ScrollOfUpgrade();upgrade.identify(false);
                    check(upgrade.collect(owner.belongings.backpack),"physical tool upgrade");
                }
                int c=CoopWandAreaSmoke.blastCenter(r);
                CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,peer,c-r.floor.width());
            }else{
                QuickToolSmoke.fixture(r,seat);
                for(Hero owner:r.party.heroes()){
                    owner.subClass=HeroSubClass.AU400;
                    for(Talent t:new Talent[]{Talent.SUSTAIN_MARK,Talent.BATTLE_UPGRADE,Talent.FLY_DRONE})owner.talents.get(2).remove(t);
                    Talent.initSubclassTalents(owner);
                }
            }
            for(Hero owner:r.party.heroes()){
                Item scroll=(Item)com.watabou.utils.Reflection.newInstance(PROGRAMS[model-6]);
                scroll.identify(false);check(scroll.collect(owner.belongings.backpack),"native physical programming scroll");
            }
            r.party.refreshVision();
        }
        private static float time(Hero h){return Actor.absoluteTime()+h.cooldown();}
        private static int dr(Hero h,long seed){
            com.watabou.utils.Random.pushGenerator(seed);
            try{return h.drRoll();}finally{com.watabou.utils.Random.popGenerator();}
        }
        private static MirrorImage clone(Hero h){
            for(Mob m:Dungeon.level.mobs)if(m instanceof MirrorImage&&((MirrorImage)m).summonOwner()==h)return (MirrorImage)m;
            return null;
        }
        private static int mirrorClock(AuxiliaryDrone drone){
            Bundle state=new Bundle();drone.storeInBundle(state);return state.getInt("fast");
        }
        private static void support(CoopGeneratedRun r,Hero h,Hero peer,AuxiliaryDrone d,int model){
            // No test-direct buff or pre-filled timer. Let the real native
            // actors register, spend, reach their exact original thresholds.
            int loops=0;
            while((d.buff(AuxiliaryDrone.DroneShield.class)==null||d.buff(AuxiliaryDrone.DroneFast.class)==null
                    ||model==9&&d.buff(AuxiliaryDrone.DroneEscort.class)==null)&&loops++<1000)CoopWandAreaSmoke.next(r);
            AuxiliaryDrone.DroneShield shield=d.buff(AuxiliaryDrone.DroneShield.class);
            AuxiliaryDrone.DroneFast fast=d.buff(AuxiliaryDrone.DroneFast.class);
            AuxiliaryDrone.DroneEscort escort=d.buff(AuxiliaryDrone.DroneEscort.class);
            check(shield!=null&&fast!=null&&(model!=9||escort!=null),"real native support actors attached");
            boolean gotShield=false,gotFast=false,gotEscort=model!=9,gotMirror=model!=7;
            for(int n=0;n<15000&&!(gotShield&&gotFast&&gotEscort&&gotMirror);n++){
                Actor due=r.driver.due();int shieldBefore=shield.left1,fastBefore=fast.left1,escortBefore=escort==null?-1:escort.left;
                int peerShield=peer.shielding();boolean otherHaste=peer.buff(Haste.class)!=null,otherInvis=peer.buff(Invisibility.class)!=null;
                MirrorImage prior=clone(h);int mirrorBefore=model==7&&due==d?mirrorClock(d):-1;
                CoopWandAreaSmoke.next(r);
                if(due==shield&&shieldBefore==50){
                    check(shield.left1==0&&h.shielding()>=4,"exact native rank1 shield after 51 own buff ticks");gotShield=true;
                    check(peer.shielding()==peerShield,"peer never receives owner shield");
                }
                if(due==fast&&fastBefore==70){
                    check(fast.left1==0&&h.buff(Haste.class)!=null,"exact native rank2 cruise after 71 own buff ticks");gotFast=true;
                    check((peer.buff(Haste.class)!=null)==otherHaste,"peer never receives owner haste");
                }
                if(due==escort&&escort!=null&&escortBefore==50){
                    check(escort.left==0&&h.buff(Invisibility.class)!=null,"native escort 51 tick invisibility");gotEscort=true;
                    check((peer.buff(Invisibility.class)!=null)==otherInvis,"peer never receives owner invisibility");
                }
                if(model==7&&due==d&&prior==null&&clone(h)!=null){
                    check(clone(h).summonOwner()==h&&clone(peer)==null&&mirrorBefore==41-d.ownedToolLevel()
                            &&mirrorClock(d)==0,"exact native mirror tick and duplicate only original owner");
                    gotMirror=true;
                }
            }
            check(gotShield&&gotFast&&gotEscort&&gotMirror,"real native support clock effects all reached");
        }

        private static void scout(CoopGeneratedRun r,Hero h,Hero peer,AuxiliaryDrone d){
            // Actual distant generated floor cell outside both heroes' sight,
            // and native scout LOS adds it to only bound owner's personal mask.
            int remote=-1;
            for(int c=0;c<r.floor.length();c++)if(!h.fieldOfView[c]&&!peer.fieldOfView[c]&&InstructionTool.safeDroneCell(r.floor,c)){
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                    int at=c+off;
                    if(r.floor.insideMap(at)&&!h.fieldOfView[at]&&!peer.fieldOfView[at]&&InstructionTool.safeDroneCell(r.floor,at)){
                        remote=c;break;
                    }
                }
                if(remote>=0)break;
            }
            check(remote>=0,"generated remote native scout room");
            int original=d.pos;d.pos=remote;d.state=d.PASSIVE;r.party.refreshVision();
            check(h.fieldOfView[remote]&&!peer.fieldOfView[remote]&&r.floor.heroFOV[remote]
                    &&d.viewDistance==3+d.ownedToolLevel()/3,"native scout owner-only LOS, shared known terrain");
            int target=-1;
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int at=remote+off;
                if(InstructionTool.safeDroneCell(r.floor,at)&&h.fieldOfView[at]&&!peer.fieldOfView[at]){target=at;break;}
            }
            check(target>=0,"actual visible remote foe");
            Rat rat=CoopWandAreaSmoke.rat(r,target,1000,1000);Actor.rebaseCoopActor(rat,180f);
            r.party.refreshVision();
            int ownSeat=r.party.slotOf(h),peerSeat=r.party.slotOf(peer);
            CoopWorldJournal.Frame ownFrame=r.driver.journal().snapshot(ownSeat),otherFrame=r.driver.journal().snapshot(peerSeat);
            check(ownFrame.personalFov()[target]&&otherFrame.teamFov()[target]&&!otherFrame.personalFov()[target]
                    &&ownFrame.renderFov()[target]&&otherFrame.renderFov()[target]
                    &&ownFrame.entity(rat.id())!=null&&otherFrame.entity(rat.id())!=null,
                    "normal mode shares live scout rendering but only scout owner gains physical LOS");
            CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(ownFrame,true,-1)),ownSeat);
            CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(otherFrame,true,-1)),peerSeat);
            act(r,peer,Kind.ATTACK,rat.id(),0,false); // known team actor never grants personal targeting
            for(int n=0;n<15000&&rat.buff(AuxiliaryDrone.WeaknessMark.class)==null;n++)CoopWandAreaSmoke.next(r);
            check(rat.buff(AuxiliaryDrone.WeaknessMark.class)!=null&&h.buff(AuxiliaryDrone.WeaknessMark.class)==null
                    &&peer.buff(AuxiliaryDrone.WeaknessMark.class)==null,"real native scout status in genuine private LOS");
            rat.destroy();
            check(InstructionTool.safeDroneCell(r.floor,original),"native return setup cell");d.pos=original;
            r.party.refreshVision();
        }

        private static void live(CoopGeneratedRun r,int seat,int model,String path,boolean actual)throws Exception{
            fixture(r,seat,model,actual);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            rank(r,h,Talent.QUICK_TOOL,1);rank(r,peer,Talent.QUICK_TOOL,1);
            rank(r,h,Talent.RECOVER_CHARGE,1);
            rank(r,h,Talent.ASSIST_UPGRADE,1);rank(r,h,Talent.FAST_CRUISE,2);
            InstructionTool tool=QuickToolSmoke.tool(h),other=QuickToolSmoke.tool(peer);
            InstructionTool.Drone base=QuickToolSmoke.make(r,h,peer),foreign=QuickToolSmoke.make(r,peer,h);
            base.state=base.PASSIVE;foreign.state=foreign.PASSIVE;
            int cell=base.pos,id=base.id(),hp=3+(int)(h.HT*.33f);
            int beforeDR=dr(h,101),peerDR=dr(peer,101);
            act(r,h,Kind.DRONE_UPGRADE,handle(r,h,tool),handle(r,peer,program(peer,model)),false);
            Item unsafe=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTransmutation();unsafe.identify(false);
            check(unsafe.collect(h.belongings.backpack),"actual unsupported original Chaos blueprint");
            act(r,h,Kind.DRONE_UPGRADE,handle(r,h,tool),handle(r,h,unsafe),false);
            Item bomb=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRetribution();bomb.identify(false);
            check(bomb.collect(h.belongings.backpack),"actual unsupported original Bomb blueprint");
            act(r,h,Kind.DRONE_UPGRADE,handle(r,h,tool),handle(r,h,bomb),false);
            Item wrongClass=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRage();wrongClass.identify(false);
            check(wrongClass.collect(h.belongings.backpack),"actual AT400-only program");
            act(r,h,Kind.DRONE_UPGRADE,handle(r,h,tool),handle(r,h,wrongClass),false);
            Item scroll=program(h,model);DM400TalentSmoke.decision(r,h);
            int charge=tool.coopCharge(),peerCharge=other.coopCharge();
            float clock=time(h),peerClock=time(peer);
            act(r,h,Kind.DRONE_UPGRADE,handle(r,h,tool),handle(r,h,scroll),true);
            AuxiliaryDrone d=owned(h,model);
            check(d!=null&&d.pos==cell&&d.id()!=id&&Actor.findById(id)==null&&d.HP==hp&&d.HT==hp
                    &&d.summonOwner()==h&&foreign.summonOwner()==peer&&tool.coopBlueprintMask()==1<<(model-1)
                    &&tool.coopCharge()==Math.min(charge+1,tool.coopCap())&&other.coopBlueprintMask()==0
                    &&other.coopCharge()==peerCharge&&time(h)-clock==1f&&time(peer)==peerClock
                    &&!h.belongings.backpack.contains(scroll)&&peer.belongings.backpack.contains(program(peer,model)),
                    "native physical program replaces own base and spends one own turn/scroll");
            if(model==8){int delta=dr(h,101)-beforeDR;check(delta>=1&&delta<=3&&dr(peer,101)==peerDR,"Protect original DR only owned native drone");}
            int waypoint=-1;
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int at=d.pos+off;
                if(InstructionTool.safeDroneCell(r.floor,at)&&h.fieldOfView[at]){waypoint=at;break;}
            }
            check(waypoint>=0,"real model movement waypoint");
            act(r,h,Kind.DRONE_GUIDE,handle(r,h,tool),peer.pos,false);
            act(r,h,Kind.DRONE_GUIDE,handle(r,h,tool),waypoint,true);
            int peerPos=foreign.pos;
            for(int n=0;n<1000&&d.pos!=waypoint;n++)CoopWandAreaSmoke.next(r);
            check(d.pos==waypoint&&foreign.pos==peerPos,"actual owned model moves, peer drone untouched");
            d.state=d.PASSIVE;
            if(model==6)scout(r,h,peer,d);
            support(r,h,peer,d,model);
            act(r,h,Kind.DRONE_MAKE,handle(r,h,tool),0,false);
            act(r,h,Kind.DRONE_MAKE,handle(r,h,tool),model==9?6:model+1,false);
            // Long-running native clocks allow recharge; if needed use the real upgrade.
            if(!tool.coopMakeAllowed(h)){
                ScrollOfUpgrade upgrade=h.belongings.getItem(ScrollOfUpgrade.class);
                act(r,h,Kind.DRONE_UPGRADE,handle(r,h,tool),handle(r,h,upgrade),true);
            }
            act(r,h,Kind.DRONE_MAKE,handle(r,h,tool),model,true);
            check(InstructionTool.coopDrones(h).size()==2&&InstructionTool.coopDrones(peer).size()==1,"real owned model manufactured");
            InstructionTool.Drone second=InstructionTool.coopDrones(h).get(1);
            act(r,h,Kind.DRONE_RECYCLE,handle(r,h,tool),foreign.id(),false);
            if(model==8){
                int target=-1;
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8)if(InstructionTool.safeDroneCell(r.floor,second.pos+off)){target=second.pos+off;break;}
                check(target>=0,"native protect foe location");
                Rat rat=CoopWandAreaSmoke.rat(r,target,1000,1000);int old=rat.pos,partnerPos=peer.pos,ownerPos=h.pos;
                second.damage(100000,rat,DamageTag.PHYSICAL);
                check(!second.isAlive()&&rat.isAlive()&&rat.pos!=old&&r.floor.insideMap(rat.pos)&&h.pos==ownerPos&&peer.pos==partnerPos,
                        "native lethal Protect teleports actual enemy, neither hero");
                rat.destroy();
            }else act(r,h,Kind.DRONE_RECYCLE,handle(r,h,tool),second.id(),true);
            // Native follower migration: preserve exact active support actor identity.
            int ownerId=d.id(),peerId=foreign.id(),shieldId=d.buff(AuxiliaryDrone.DroneShield.class).id();
            com.shatteredpixel.shatteredpixeldungeon.levels.Level old=r.floor;
            for(Mob m:r.floor.mobs.toArray(new Mob[0]))if(m instanceof MirrorImage)m.destroy();
            QuickToolSmoke.transition(r,LevelTransition.Type.REGULAR_EXIT);
            check(!old.mobs.contains(d)&&!old.mobs.contains(foreign)&&r.floor.mobs.contains(d)&&r.floor.mobs.contains(foreign)
                    &&Actor.findById(ownerId)==d&&Actor.findById(peerId)==foreign&&d.summonOwner()==h&&foreign.summonOwner()==peer
                    &&d.buff(AuxiliaryDrone.DroneShield.class).id()==shieldId,"native owned migration with exact support actor");
            if(path.equals("_"))return;
            check(actual,"actual diagnostic class for fresh JVM");
            CoopTransitionSmoke.untilHero(r);
            Bundle proof=new Bundle();proof.put("id",ownerId);proof.put("peer",peerId);proof.put("hp",d.HP);proof.put("clock",d.cooldown());
            AuxiliaryDrone.DroneShield shield=d.buff(AuxiliaryDrone.DroneShield.class);
            AuxiliaryDrone.DroneFast fast=d.buff(AuxiliaryDrone.DroneFast.class);
            proof.put("shieldID",shield.id());proof.put("shieldLeft",shield.left1);proof.put("shieldClock",shield.cooldown());
            proof.put("fastID",fast.id());proof.put("fastLeft",fast.left1);proof.put("fastClock",fast.cooldown());
            if(model==9){AuxiliaryDrone.DroneEscort e=d.buff(AuxiliaryDrone.DroneEscort.class);proof.put("escortID",e.id());proof.put("escortLeft",e.left);proof.put("escortClock",e.cooldown());}
            if(model==7){Bundle b=new Bundle();d.storeInBundle(b);proof.put("mirror",b.getInt("fast"));}
            Bundle root=r.checkpoint();root.put("auxiliaryDroneProof",proof);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
        }

        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),model=Integer.parseInt(args[1]);String stage=args[2],path=args[3];boolean actual=args.length>4&&args[4].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-au-drone-"),"0.3.2fix1",1006);
            if(stage.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                    Bundle root=store.read(),proof=root.getBundle("auxiliaryDroneProof");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];InstructionTool tool=QuickToolSmoke.tool(h);
                        AuxiliaryDrone d=(AuxiliaryDrone)Actor.findById(proof.getInt("id"));
                        AuxiliaryDrone.DroneShield shield=d.buff(AuxiliaryDrone.DroneShield.class);AuxiliaryDrone.DroneFast fast=d.buff(AuxiliaryDrone.DroneFast.class);
                        check(h.heroClass==HeroClass.DM400&&h.subClass==HeroSubClass.AU400&&d.summonOwner()==h
                                &&type(model).equals(d.getClass().getSimpleName())&&d.HP==proof.getInt("hp")&&Math.abs(d.cooldown()-proof.getFloat("clock"))<.001f
                                &&tool.coopBlueprintMask()==1<<(model-1)&&QuickToolSmoke.tool(peer).coopBlueprintMask()==0
                                &&((InstructionTool.Drone)Actor.findById(proof.getInt("peer"))).summonOwner()==peer
                                &&shield.id()==proof.getInt("shieldID")&&shield.left1==proof.getInt("shieldLeft")&&Math.abs(shield.cooldown()-proof.getFloat("shieldClock"))<.001f
                                &&fast.id()==proof.getInt("fastID")&&fast.left1==proof.getInt("fastLeft")&&Math.abs(fast.cooldown()-proof.getFloat("fastClock"))<.001f,
                                "fresh JVM exact native owner, scroll, actor clocks and support state");
                        if(model==9){AuxiliaryDrone.DroneEscort e=d.buff(AuxiliaryDrone.DroneEscort.class);check(e.id()==proof.getInt("escortID")&&e.left==proof.getInt("escortLeft")&&Math.abs(e.cooldown()-proof.getFloat("escortClock"))<.001f,"fresh escort clock");}
                        if(model==7){Bundle b=new Bundle();d.storeInBundle(b);check(b.getInt("fast")==proof.getInt("mirror"),"fresh native mirror timer");}
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        r.party.refreshVision();
                        check(tool.canRecycleForCoop(h,d.id()),"native saved own drone in actual arrival view");
                        act(r,h,Kind.DRONE_RECYCLE,handle(r,h,tool),d.id(),true);
                        check(Actor.findById(d.id())==null&&InstructionTool.coopDrones(peer).size()==1,"restored exact own native recycle");
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual?HeroClass.DM400:HeroClass.WARRIOR,actual?HeroClass.DM400:HeroClass.MAGE)){
                live(r,seat,model,path,actual);
            }
            System.out.println("PASS native AU400 "+type(model)+" "+stage+" seat="+seat+" actual="+actual);
        }
    }

    /** Native DM400 class talents through real owner decisions, including zero-time nourishment. */
    public static final class DM400TalentSmoke {
        public static void fixture(CoopGeneratedRun r,int seat){
            fixture(r,seat,false);
        }
        public static void fixture(CoopGeneratedRun r,int seat,boolean actual){
            if(actual)QuickToolSmoke.nativeMasteries(r,seat,HeroSubClass.AT400,HeroSubClass.AU400);
            else QuickToolSmoke.fixture(r,seat);
            for(Hero h:r.party.heroes()){
                Food food=new Food();food.quantity(5);
                check(food.collect(h.belongings.backpack),"controlled physical provisions");
            }
        }
        private static void decision(CoopGeneratedRun r,Hero h){
            for(int i=0;i<1000;i++){
                Actor next=r.driver.due();
                if(next==h&&r.driver.recovery(r.party.slotOf(h))==null)return;
                if(next instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)next))==null)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)next),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
            throw new AssertionError("real non-recovery decision");
        }
        private static float time(Hero h){return Actor.absoluteTime()+h.cooldown();}
        private static void eat(CoopGeneratedRun r,Hero owner,Hero peer,float expected){
            decision(r,owner);
            float now=time(owner),other=time(peer);long commits=owner.actionSpendCount();
            Food food=owner.belongings.getItem(Food.class);
            int quantity=count(owner,Food.class),peerQuantity=count(peer,Food.class);
            act(r,owner,Kind.EAT_RATION,handle(r,owner,food),0,true);
            check(Math.abs(time(owner)-now-expected)<.0001f&&Math.abs(time(peer)-other)<.0001f
                    &&owner.actionSpendCount()==commits+1&&count(owner,Food.class)==quantity-1&&count(peer,Food.class)==peerQuantity,
                    "actual food, own and peer clocks, exact native eating time "+expected+" got "+(time(owner)-now));
        }
        private static void horn(CoopGeneratedRun r,Hero h,Hero p,com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty horn,float expected){
            decision(r,h);
            float start=time(h),peer=time(p);long n=h.actionSpendCount();int charge=horn.coopCharge();
            act(r,h,Kind.HORN_SNACK,handle(r,h,horn),0,true);
            check(Math.abs(time(h)-start-expected)<.0001f&&time(p)==peer&&h.actionSpendCount()==n+1&&horn.coopCharge()==charge-1,
                    "actual horn snack same owner clock and charge: expected="+expected+" actual="+(time(h)-start)+" peer="+(time(p)-peer)+" count="+(h.actionSpendCount()-n)+" charge="+(charge-horn.coopCharge()));
        }
        private static int dr(InstructionTool.Drone d,long seed){
            com.watabou.utils.Random.pushGenerator(seed);
            try{return d.drRoll();}finally{com.watabou.utils.Random.popGenerator();}
        }
        private static int proc(InstructionTool.Drone d,Char enemy,long seed){
            com.watabou.utils.Random.pushGenerator(seed);
            try{return d.attackProc(enemy,20);}finally{com.watabou.utils.Random.popGenerator();}
        }
        private static void rank(CoopGeneratedRun r,Hero h,Talent t,int n){
            for(int i=0;i<n;i++)act(r,h,Kind.UPGRADE_TALENT,t.ordinal()+1,i,true);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>1&&"actual".equals(args[1]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-dm-talents-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual?HeroClass.DM400:HeroClass.WARRIOR,actual?HeroClass.DM400:HeroClass.MAGE)){
                fixture(r,seat,actual);
                Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                if(!actual){
                    p.subClass=HeroSubClass.AU400;
                    for(Talent t:new Talent[]{Talent.SUSTAIN_MARK,Talent.BATTLE_UPGRADE,Talent.FLY_DRONE})p.talents.get(2).remove(t);
                    Talent.initSubclassTalents(p);
                }
                com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty horn=new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty();
                check(horn.collect(h.belongings.backpack),"owned native horn");
                CoopEquipmentSmoke.equip(r,h,horn,CoopEquipment.ARTIFACT);horn.charge(h,100);
                eat(r,h,p,3f);
                rank(r,h,Talent.OVER_MEAL,1);
                eat(r,h,p,.5f);horn(r,h,p,horn,.5f);
                act(r,h,Kind.UPGRADE_TALENT,Talent.OVER_MEAL.ordinal()+1,1,true);
                eat(r,h,p,0f);horn(r,h,p,horn,0f);
                eat(r,p,h,3f);
                rank(r,h,Talent.RECOVER_CHARGE,2);rank(r,h,Talent.BODY_REINFORCE,2);
                rank(r,h,Talent.QUICK_TOOL,1);rank(r,p,Talent.QUICK_TOOL,1);
                InstructionTool ours=QuickToolSmoke.tool(h),other=QuickToolSmoke.tool(p);
                InstructionTool.Drone own=QuickToolSmoke.make(r,h,p),theirs=QuickToolSmoke.make(r,p,h);
                own.state=own.PASSIVE;theirs.state=theirs.PASSIVE;
                ScrollOfUpgrade scroll=h.belongings.getItem(ScrollOfUpgrade.class);
                decision(r,h);
                int charge=ours.coopCharge(),partnerCharge=other.coopCharge(),before=scroll.quantity();
                act(r,h,Kind.DRONE_UPGRADE,handle(r,h,ours),handle(r,h,scroll),true);
                check(ours.level()==2&&ours.coopCharge()==charge+2&&other.level()==0&&other.coopCharge()==partnerCharge
                        &&count(h,ScrollOfUpgrade.class)==before-1,"RECOVER_CHARGE native physical scroll refunds only owner");
                // Different controlled native armor, direct real drone DR rolls, and deterministic RNG baseline.
                h.belongings.armor().level(12);
                p.belongings.armor().level(0);
                int[] enhanced=new int[20],peerRolls=new int[20];
                for(int i=0;i<20;i++){enhanced[i]=dr(own,9000+i);peerRolls[i]=dr(theirs,9000+i);}
                Integer points=h.talents.get(1).remove(Talent.BODY_REINFORCE);
                int delta=0;for(int i=0;i<20;i++){
                    int plain=dr(own,9000+i);
                    check(enhanced[i]>=plain&&peerRolls[i]==dr(theirs,9000+i),"owner only native armor bonus");
                    delta+=enhanced[i]-plain;
                }
                h.talents.get(1).put(Talent.BODY_REINFORCE,points);
                check(delta>0,"nontrivial body-reinforce bonus");
                // Actual legal subclass talent ranks; test native per-owner marker duration and damage roll.
                rank(r,h,Talent.SUSTAIN_MARK,1);rank(r,h,Talent.BATTLE_UPGRADE,1);
                act(r,h,Kind.UPGRADE_TALENT,Talent.SPECIAL_MARK.ordinal()+1,0,false);
                act(r,p,Kind.UPGRADE_TALENT,Talent.SUSTAIN_MARK.ordinal()+1,0,false);
                rank(r,p,Talent.SPECIAL_MARK,3);
                Rat enemy=new Rat();enemy.HP=enemy.HT=500;enemy.defenseSkill=0;
                int cell=CoopTransitionSmoke.adjacent(r.floor,h.pos);enemy.pos=cell;enemy.state=enemy.SLEEPING;
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(enemy,90f);r.party.refreshVision();
                for(int i=0;i<4&&InstructionTool.InstructionMark.forOwner(enemy,h)==null;i++)act(r,h,Kind.ATTACK,enemy.id(),0,true);
                InstructionTool.InstructionMark m=InstructionTool.InstructionMark.forOwner(enemy,h);
                check(m!=null&&DM400MarkSmoke.left(m)>=5&&InstructionTool.InstructionMark.forOwner(enemy,p)==null,"SUSTAIN_MARK actual enemy attack extends only own mark");
                int ownDamage=proc(own,enemy,0x6a11L),otherDamage=proc(theirs,enemy,0x6a11L);
                check(ownDamage>=23&&otherDamage==20,"BATTLE_UPGRADE real drone proc only actual owner "+ownDamage+"/"+otherDamage);
                Rat otherRat=new Rat();otherRat.HP=otherRat.HT=500;otherRat.defenseSkill=0;
                otherRat.pos=CoopTransitionSmoke.adjacent(r.floor,p.pos);otherRat.state=otherRat.SLEEPING;
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(otherRat,90f);r.party.refreshVision();
                for(int n=0;n<16&&otherRat.buff(com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression.Aggression.class)==null;n++)
                    act(r,p,Kind.ATTACK,otherRat.id(),0,true);
                check(InstructionTool.InstructionMark.forOwner(otherRat,p)!=null
                        &&InstructionTool.InstructionMark.forOwner(otherRat,h)==null
                        &&otherRat.buff(com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression.Aggression.class)!=null,
                        "AU400 native SPECIAL_MARK actual attack aggression and independent owner");
                System.out.println("PASS DM400 native meal clocks 3/.5/0, horn, recover charge, drone armor, extended marks, battle upgrades and SPECIAL_MARK seat="+seat);
            }
        }
    }
    /** Future DM400 class fixture, using real combat, food, scheduler and checkpoint. */
    public static final class DM400MarkSmoke {
        private static float left(InstructionTool.InstructionMark mark){
            Bundle proof=new Bundle();mark.storeInBundle(proof);return proof.getFloat("left");
        }
        private static InstructionTool.InstructionMark mark(Char victim,Hero owner){
            return InstructionTool.InstructionMark.forOwner(victim,owner);
        }
        private static void rank(CoopGeneratedRun r,Hero h,Talent t,int count){
            for(int n=0;n<count;n++)act(r,h,Kind.UPGRADE_TALENT,t.ordinal()+1,n,true);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>3&&"actual".equals(args[3]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-dm-mark-"),"0.3.2fix1",1006);
            if("read".equals(args[1])){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                    Bundle root=store.read(),proof=root.getBundle("dmMarkProof");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        if(actual)check(r.party.heroes()[seat].heroClass==HeroClass.DM400&&r.party.heroes()[seat].subClass==HeroSubClass.AT400
                                &&r.party.heroes()[1-seat].heroClass==HeroClass.DM400&&r.party.heroes()[1-seat].subClass==HeroSubClass.AU400,"real mixed native subclasses in fresh JVM");
                        Rat enemy=(Rat)Actor.findById(proof.getInt("enemy"));
                        for(int i=0;i<2;i++){
                            Hero owner=r.party.heroes()[i];r.party.inputs().setConnected(i,true);
                            InstructionTool.InstructionMark m=mark(enemy,owner);
                            check(m!=null&&m.id()==proof.getInt("id"+i)&&left(m)==proof.getFloat("left"+i)
                                    &&Math.abs(m.cooldown()-proof.getFloat("cool"+i))<.001f,"exact owner mark restored");
                        }
                        check(enemy.buffs(InstructionTool.InstructionMark.class).size()==2,"two native marks survive fresh JVM");
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        boolean independent=false;
                        for(int i=0;i<1000&&!enemy.buffs(InstructionTool.InstructionMark.class).isEmpty();i++){
                            CoopWandAreaSmoke.next(r);
                            independent|=mark(enemy,r.party.heroes()[seat])!=null&&mark(enemy,r.party.heroes()[1-seat])==null;
                        }
                        check(independent&&enemy.buffs(InstructionTool.InstructionMark.class).isEmpty(),"normal buff actors expire independently");
                        System.out.println("PASS DM400 actual independent mark expiry and persisted actor clocks seat="+seat);
                    }
                }
                return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual?HeroClass.DM400:HeroClass.WARRIOR,actual?HeroClass.DM400:HeroClass.MAGE)){
                if(actual)QuickToolSmoke.nativeMasteries(r,seat,HeroSubClass.AT400,HeroSubClass.AU400);
                else QuickToolSmoke.fixture(r,seat);
                Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
                if(!actual)peer.subClass=HeroSubClass.AU400;
                rank(r,owner,Talent.MARK_MEAL,2);
                rank(r,owner,Talent.TARGET_TARGETING,2);
                rank(r,peer,Talent.TARGET_TARGETING,1);
                Food food=owner.belongings.getItem(Food.class);
                if(food==null){food=new Food();check(food.collect(owner.belongings.backpack),"native food test fixture");}
                act(r,owner,Kind.EAT_RATION,handle(r,owner,food),0,true);
                check(owner.buff(Talent.MarkMeal.class)!=null&&owner.buff(Talent.MarkMeal.class).left==3
                        &&peer.buff(Talent.MarkMeal.class)==null,"meal charges are private");
                Rat enemy=new Rat();enemy.HP=enemy.HT=500;enemy.defenseSkill=0;enemy.pos=owner.pos+1;enemy.state=enemy.SLEEPING;
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(enemy,90f);r.party.refreshVision();
                for(int n=0;n<4&&mark(enemy,owner)==null;n++)act(r,owner,Kind.ATTACK,enemy.id(),0,true);
                InstructionTool.InstructionMark own=mark(enemy,owner);
                check(own!=null&&mark(enemy,peer)==null&&own.icon()==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.AT400MARK
                        &&owner.buff(Talent.MarkMeal.class).left==2&&left(own)>=6,"real own attack, meal duration, no partner mark");
                for(int n=0;n<4&&mark(enemy,peer)==null;n++)act(r,peer,Kind.ATTACK,enemy.id(),0,true);
                InstructionTool.InstructionMark other=mark(enemy,peer);
                check(other!=null&&other!=own&&own==mark(enemy,owner)&&enemy.buffs(InstructionTool.InstructionMark.class).size()==2
                        &&other.icon()==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.AU400MARK,"second native attack has separate owner icon and actor");
                // Refresh first mark through a normal attack; only its own meal charge changes.
                float before=left(other);
                act(r,owner,Kind.ATTACK,enemy.id(),0,true);
                check(mark(enemy,owner)==own&&mark(enemy,peer)==other&&left(other)<=before
                        &&owner.buff(Talent.MarkMeal.class).left==1&&peer.buff(Talent.MarkMeal.class)==null,"refresh does not extend or consume partner mark");
                // Restore supported admission class pair for this diagnostic only.
                if(!actual)for(int i=0;i<2;i++){
                    Hero h=r.party.heroes()[i];h.heroClass=i==0?HeroClass.WARRIOR:HeroClass.MAGE;h.subClass=HeroSubClass.NONE;
                    h.talents.clear();Talent.initClassTalents(h);
                }
                CoopTransitionSmoke.untilHero(r);
                Bundle proof=new Bundle();proof.put("enemy",enemy.id());
                for(int i=0;i<2;i++){
                    InstructionTool.InstructionMark m=mark(enemy,r.party.heroes()[i]);
                    check(m!=null,"both marks present at checkpoint");
                    proof.put("id"+i,m.id());proof.put("left"+i,left(m));proof.put("cool"+i,m.cooldown());
                }
                Bundle state=r.checkpoint();state.put("dmMarkProof",proof);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(state);}
                System.out.println("PASS DM400 real attacks, private meal, separate mark refresh and checkpoint seat="+seat);
            }
        }
    }
    /** Native subclass energy diagnostics. The class and subclass are test-only
     * transplants until all active skills, class admission and real client UI pass. */
    public static final class NinjaEnergyOwnerSmoke {
        static void kill(CoopGeneratedRun r,Hero owner){
            int cell=CoopTransitionSmoke.adjacent(r.floor,owner.pos);
            Rat enemy=new Rat();enemy.pos=cell;enemy.HP=1;enemy.defenseSkill=0;enemy.state=enemy.SLEEPING;
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(enemy,70f);
            r.party.refreshVision();
            act(r,owner,Kind.ATTACK,enemy.id(),0,true);
            check(!enemy.isAlive(),"real native attack and reward lifecycle");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ninja-energy-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopNinjaSmoke.seed(),HeroClass.ROGUE,HeroClass.ROGUE)){
                for(int n=0;n<2;n++){
                    CoopNinjaSmoke.initializeFixture(r,n,false);
                    Hero owner=r.party.heroes()[n];
                    owner.upLevel(13);owner.subClass=HeroSubClass.NINJA_MASTER;
                    Talent.initSubclassTalents(owner);owner.ensureSubclassBuffs();
                    CoopNinjaSmoke.rank(r,owner,Talent.SOUL_HUNTING,n==seat?3:1);
                    owner.belongings.weapon().level(10);
                }
                Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                Ninja_Energy a=h.buff(Ninja_Energy.class),b=p.buff(Ninja_Energy.class);
                check(a!=null&&b!=null&&a!=b&&Actor.findById(a.id())==a&&Actor.findById(b.id())==b,
                        "two independent native buff actors");
                r.floor.seal();
                LockedFloor la=h.buff(LockedFloor.class),lb=p.buff(LockedFloor.class);
                lb.removeTime(1000);
                a.energy=b.energy=5f;a.partenergy=b.partenergy=.25f;
                for(int n=0;n<1000&&a.partenergy==.25f;n++)CoopWandAreaSmoke.next(r);
                CoopNinjaSmoke.near(a.partenergy,.275f,"one actual native fractional recharge tick");
                CoopNinjaSmoke.near(b.partenergy,.25f,"partner locked-floor allowance exhausted");
                kill(r,h);
                check(a.energy==6f&&a.partenergy>=.75f&&a.partenergy<1f
                        &&b.energy==5f&&b.partenergy==.25f,"rank3 native shared reward only where regen allows");
                la.removeTime(1000);lb.addTime(2000);
                float aDebt=a.partenergy;
                kill(r,p);
                check(a.energy==6f&&a.partenergy==aDebt&&b.energy==5f
                        &&b.partenergy>=.75f&&b.partenergy<1f,"opposite seat rank1 reward and independent lock");
                // Native bundle field round-trip for the precise fractional state.
                Bundle proof=new Bundle();b.storeInBundle(proof);
                Ninja_Energy restored=new Ninja_Energy();restored.restoreFromBundle(proof);
                check(Float.floatToIntBits(restored.energy)==Float.floatToIntBits(b.energy)
                        &&Float.floatToIntBits(restored.partenergy)==Float.floatToIntBits(b.partenergy),
                        "exact original fractional energy persistence");
                r.floor.unseal();
            }
            System.out.println("PASS native Ninja subclass energy owners and locked floor allowances seat="+seat);
        }
    }

    /** Actual admitted Rogues, physical crown receipt, independent original
     * smoke talents and actor deadlines. Geometry/charge are explicit fixtures. */
    public static final class SmokeBombSmoke {
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb.NinjaLog> LOG=
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb.NinjaLog.class;
        private static final Talent[] SKILLS={Talent.HASTY_RETREAT,Talent.BODY_REPLACEMENT,Talent.SHADOW_STEP,Talent.HEROIC_ENERGY};

        public static int fixture(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            check(h.heroClass==HeroClass.ROGUE&&p.heroClass==HeroClass.ROGUE,"both actual admitted rogues");
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-2);
            CoopFirstShopSmoke.moveFixture(r,p,c+w);
            h.upLevel(29);p.upLevel(29);
            int depth=Dungeon.depth;Dungeon.depth=20;
            check(r.party.ledger().registerBoss(20,0,54321),"fixture native crown boss receipt");
            r.floor.drop(new KingsCrown(),h.pos);
            int id=-1;
            r.party.refreshVision();
            for(CoopWorldJournal.HeapView item:r.driver.journal().snapshot(seat).visibleHeaps)
                if(item.cell==h.pos)id=item.itemHandle;
            act(r,h,Kind.PICKUP_ITEM,id,0,true);
            Dungeon.depth=depth;
            check(r.party.crownUnlocked(),"actual physical crown claimed");
            r.party.refreshVision();
            return c;
        }
        private static void select(CoopGeneratedRun r,Hero h){
            check(r.party.canChooseArmorAbility(h,1),"actual original smoke bomb crown choice");
            act(r,h,Kind.CHOOSE_ARMOR_ABILITY,1,0,true);
            check(h.armorAbility.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb.class
                    &&h.belongings.armor instanceof ClassArmor&&r.party.armorTargeting(h),"real original class armor and aim");
        }
        private static void rank(CoopGeneratedRun r,Hero h,int[] ranks){
            for(int i=0;i<SKILLS.length;i++)
                for(int n=0;n<ranks[i];n++)act(r,h,Kind.UPGRADE_TALENT,SKILLS[i].ordinal()+1,n,true);
            for(int i=0;i<SKILLS.length;i++)check(h.pointsInTalent(SKILLS[i])==ranks[i],"native skill rank "+SKILLS[i]);
        }
        private static com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb.NinjaLog log(CoopGeneratedRun r,Hero h){
            for(Mob m:r.floor.mobs)if(LOG.isInstance(m)&&CoopParty.summonOwner(m)==h)return LOG.cast(m);
            return null;
        }
        private static Rat mob(CoopGeneratedRun r,int pos,Char.Alignment a){
            Rat m=CoopWandAreaSmoke.rat(r,pos,500,500);m.alignment=a;m.state=m.HUNTING;
            Actor.rebaseCoopActor(m,200f);r.party.refreshVision();return m;
        }
        private static float time(Hero h){return Actor.absoluteTime()+h.cooldown();}
        private static void near(float a,float b,String m){check(Math.abs(a-b)<.001f,m+" actual="+a+" expected="+b);}
        private static void frames(CoopGeneratedRun r){
            for(int i=0;i<2;i++)
                CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(i),true,-1)),i);
        }
        private static void cast(CoopGeneratedRun r,Hero h,int target,boolean instant){
            Hero p=r.party.heroes()[1-r.party.slotOf(h)];
            CoopFirstShopSmoke.untilDue(r,h);
            ClassArmor armor=(ClassArmor)h.belongings.armor;
            float before=armor.charge,cost=h.armorAbility.chargeUse(h),when=time(h),other=time(p);
            int peerPos=p.pos,peerHP=p.HP;long count=h.actionSpendCount(),peerCount=p.actionSpendCount();
            act(r,h,Kind.TARGET_ARMOR_ABILITY,target,0,true);
            near(armor.charge,before-cost,"native exact armor charge");
            near(time(h),when+(instant?0:1),"native original instant or one tick");
            near(time(p),other,"peer actor deadline unchanged");
            check(h.pos==target&&p.pos==peerPos&&p.HP==peerHP&&h.actionSpendCount()==count+1
                    &&p.actionSpendCount()==peerCount,"actual target and action count, peer unaffected");
            for(int i=0;i<2;i++){
                CoopWorldJournal.Event event=r.driver.journal().snapshot(i).event;
                check(event.kind==Kind.TARGET_ARMOR_ABILITY
                        &&event.castColor==com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb.COOP_SMOKE_COLOR
                        &&event.castTrace().length==0,"original teleport receipt, not leap/beam");
            }
            frames(r);
        }
        private static void verifyLog(CoopGeneratedRun r,Hero h,int pos,int rank){
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb.NinjaLog l=log(r,h);
            check(l!=null&&l.pos==pos&&l.HT==20*rank&&l.HP==l.HT
                    &&l.coopOwnerId()==h.id()&&l.alignment==Char.Alignment.ALLY&&Actor.findChar(pos)==l,"real native personal log");
            for(int i=0;i<24;i++){
                int dr=l.drRoll();check(dr>=rank&&dr<=3*rank,"original log DR actual owner rank "+rank+" got "+dr);
            }
            for(CoopWorldJournal.Entity e:r.driver.journal().snapshot(r.party.slotOf(h)).entities)
                if(e.id==l.id())check(e.summonOwnerSlot==r.party.slotOf(h)&&"NinjaLogSprite".equals(e.spriteType),"native log art and owner projection");
        }
        private static void reject(CoopGeneratedRun r,Hero h,int target){
            CoopFirstShopSmoke.untilDue(r,h);
            float charge=((ClassArmor)h.belongings.armor).charge,when=time(h);
            int pos=h.pos;long count=h.actionSpendCount();
            act(r,h,Kind.TARGET_ARMOR_ABILITY,target,0,false);
            check(h.pos==pos&&((ClassArmor)h.belongings.armor).charge==charge&&time(h)==when
                    &&h.actionSpendCount()==count,"illegal smoke target no native mutation");
        }
        private static void live(CoopGeneratedRun r,int seat,int c,boolean save,String path)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int w=r.floor.width();
            select(r,h);select(r,p);
            Rat hostile=mob(r,c-3,Char.Alignment.ENEMY),ally=mob(r,c-2-w,Char.Alignment.ALLY);
            Rat neutral=mob(r,c-3+w,Char.Alignment.NEUTRAL);
            int source=h.pos;
            // Native self smoke is legal even while rooted if no log spawns.
            Buff.affect(h,Roots.class,20);reject(r,h,c-1);
            cast(r,h,source,false);h.buff(Roots.class).detach();
            check(hostile.buff(Blindness.class)!=null&&neutral.buff(Blindness.class)!=null
                    &&hostile.state==hostile.WANDERING&&neutral.state==neutral.WANDERING
                    &&ally.buff(Blindness.class)==null&&log(r,h)==null&&h.invisible==0&&p.invisible==0,
                    "original adjacent ordinary smoke blinds non-allied mobs and loses hunt, not partner/allies");
            ((ClassArmor)h.belongings.armor).charge=100;((ClassArmor)p.belongings.armor).charge=100;
            rank(r,h,new int[]{2,2,2,3});rank(r,p,new int[]{1,1,3,4});
            CoopFirstShopSmoke.untilDue(r,h);r.party.refreshVision();
            reject(r,h,h.pos);reject(r,h,p.pos);reject(r,h,hostile.pos);
            check(!r.party.canUtility(h,Kind.TARGET_ARMOR_ABILITY,-1,0),"malformed negative target forbidden before queuing");
            int vis=h.viewDistance;h.viewDistance=1;r.party.refreshVision();
            check(!h.fieldOfView[c+2]&&p.fieldOfView[c+2],"peer-only target fixture");
            reject(r,h,c+2);h.viewDistance=vis;r.party.refreshVision();
            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(c-1,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.CHASM);
            r.party.refreshVision();reject(r,h,c-1);
            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(c-1,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY);
            r.party.refreshVision();
            float normal=50f*.68f;near(h.armorAbility.chargeUse(h),normal,"native Heroic Energy rank 3");
            cast(r,h,c-1,false);verifyLog(r,h,source,2);
            check(h.buff(Haste.class)!=null&&h.buff(Invisibility.class)!=null&&h.invisible>0
                    &&p.buff(Haste.class)==null&&p.invisible==0,"personal Hasty Retreat native buffs");
            CoopFirstShopSmoke.untilDue(r,h);
            check(h.invisible>0,"original retreat still invisible on next owner turn");
            near(h.armorAbility.chargeUse(h),(float)(normal*Math.pow(.84,2)),"native Shadow Step rank 2");
            int priorLog=log(r,h).id(),priorCell=h.pos;
            Rat shadowNeighbor=mob(r,c-1+w,Char.Alignment.ENEMY);
            cast(r,h,c,true);
            check(log(r,h).id()==priorLog&&shadowNeighbor.buff(Blindness.class)==null&&shadowNeighbor.state==shadowNeighbor.HUNTING
                    &&h.invisible>0&&Actor.findChar(priorCell)==null,"zero-time shadow step has no replacement or ordinary blindness");
            int pSource=p.pos;cast(r,p,c+w+1,false);verifyLog(r,p,pSource,1);
            check(log(r,h).id()==priorLog,"second seat's original log never destroys first's");
            // Save native active actor state after both independent casts.
            if(save){
                Bundle root=r.checkpoint(),proof=new Bundle();
                for(int i=0;i<2;i++){
                    Hero owner=r.party.heroes()[i];Buff haste=owner.buff(Haste.class),invis=owner.buff(Invisibility.class);
                    proof.put("log"+i,log(r,owner).id());proof.put("hp"+i,log(r,owner).HP);proof.put("pos"+i,log(r,owner).pos);
                    proof.put("charge"+i,((ClassArmor)owner.belongings.armor).charge);
                    proof.put("haste"+i,haste==null?-1f:haste.cooldown());proof.put("invis"+i,invis==null?-1f:invis.cooldown());
                }
                root.put("smoke_verify",proof);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
            }else{
                // A later ordinary cast removes only its owner's existing log.
                Invisibility.dispel(h);((ClassArmor)h.belongings.armor).charge=100;
                int otherLog=log(r,p).id(),old=log(r,h).id();
                cast(r,h,c+1,false);
                check(Actor.findById(old)==null&&log(r,h).id()!=old&&log(r,p).id()==otherLog,"only actual owner's old log replaced");
                log(r,h).damage(200,hostile,DamageTag.PHYSICAL);
                check(log(r,h)==null&&log(r,p).id()==otherLog,"native log dies without deleting partner log");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1],path=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-smoke-bomb-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                    Bundle root=store.read(),v=root.getBundle("smoke_verify");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        for(int i=0;i<2;i++){
                            r.party.inputs().setConnected(i,true);
                            Hero owner=r.party.heroes()[i];Buff haste=owner.buff(Haste.class),invis=owner.buff(Invisibility.class);
                            check(log(r,owner)!=null&&log(r,owner).id()==v.getInt("log"+i)&&log(r,owner).HP==v.getInt("hp"+i)
                                    &&log(r,owner).pos==v.getInt("pos"+i)&&log(r,owner).coopOwnerId()==owner.id(),"fresh JVM exact native owned log");
                            near(((ClassArmor)owner.belongings.armor).charge,v.getFloat("charge"+i),"fresh JVM native armor charge");
                            near(haste==null?-1f:haste.cooldown(),v.getFloat("haste"+i),"restored native haste actor");
                            near(invis==null?-1f:invis.cooldown(),v.getFloat("invis"+i),"restored native invisibility actor");
                        }
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                        int peerLog=log(r,p).id(),own=log(r,h).id();
                        Invisibility.dispel(h);((ClassArmor)h.belongings.armor).charge=100;
                        cast(r,h,h.pos+1,false);
                        check(Actor.findById(own)==null&&log(r,p).id()==peerLog,"restored owner-specific replacement remains live");
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                int c=fixture(r,seat);live(r,seat,c,"write".equals(mode),path);
            }
            System.out.println("PASS real Rogue Smoke Bomb, original native talents and private logs seat="+seat+" "+mode);
        }
    }

    /** Real native Death Mark: personal caster, deferred lethal origin and zero time.
     * Fixture health/geometry make the original damage path deterministic, never a production switch. */
    public static final class DeathMarkSmoke {
        static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.DeathMark.DeathMarkTracker> MARK=
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.DeathMark.DeathMarkTracker.class;
        static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.DeathMark.DoubleMarkTracker> DOUBLE=
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.DeathMark.DoubleMarkTracker.class;
        static float time(Actor a){return Actor.absoluteTime()+a.cooldown();}
        static ClassArmor armor(Hero h){return (ClassArmor)h.belongings.armor;}
        static void near(float a,float b,String m){check(Math.abs(a-b)<.001f,m+" "+a+" vs "+b);}
        public static int fixture(CoopGeneratedRun r,int seat){
            int c=SmokeBombSmoke.fixture(r,seat),w=r.floor.width();
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            CoopFirstShopSmoke.moveFixture(r,p,c+w);
            h.HP=h.HT=200;p.HP=p.HT=200;
            Rat main=CoopWandAreaSmoke.rat(r,c,40,40),second=CoopWandAreaSmoke.rat(r,c+1,40,40);
            Actor.rebaseCoopActor(main,200f);Actor.rebaseCoopActor(second,200f);
            r.party.refreshVision();
            return c;
        }
        static void select(CoopGeneratedRun r,Hero h){
            act(r,h,Kind.CHOOSE_ARMOR_ABILITY,2,0,true);
            check(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.DeathMark
                    &&r.party.armorTargeting(h),"original Death Mark chosen");
        }
        static void rank(CoopGeneratedRun r,Hero h,Talent talent,int rank){
            for(int n=0;n<rank;n++)act(r,h,Kind.UPGRADE_TALENT,talent.ordinal()+1,n,true);
            check(h.pointsInTalent(talent)==rank,"original rank "+talent);
        }
        static void cast(CoopGeneratedRun r,Hero h,Hero p,int cell){
            CoopFirstShopSmoke.untilDue(r,h);
            float t=time(h),pt=time(p),charge=armor(h).charge,cost=h.armorAbility.chargeUse(h);
            long spends=h.actionSpendCount();
            act(r,h,Kind.TARGET_ARMOR_ABILITY,cell,0,true);
            near(time(h),t,"exact zero native time");near(time(p),pt,"peer time unchanged");
            near(armor(h).charge,charge-cost,"one exact native charge");
            check(h.actionSpendCount()==spends+1,"one zero-time action receipt");
            for(int viewer=0;viewer<2;viewer++){
                CoopWorldJournal.Frame f=r.driver.journal().snapshot(viewer);
                check(f.event.kind==Kind.TARGET_ARMOR_ABILITY&&f.event.actorId==h.id(),"actual shared native mark event");
                for(int tile:f.event.castTrace())check(f.renderFov()[tile],"private visibility clips cast event");
            }
        }
        static void assertMarked(CoopGeneratedRun r,Char target,Hero owner){
            check(target.isAlive()&&target.deathMarked&&target.buff(MARK)!=null&&target.buff(MARK).coopOwner()==owner,"exact native owned mark survives");
            for(int viewer=0;viewer<2;viewer++){
                CoopWorldJournal.Frame f=r.driver.journal().snapshot(viewer);
                boolean seen=false;
                for(CoopWorldJournal.Entity e:f.entities)if(e.id==target.id())seen=e.hp==target.HP&&e.buffs.contains("DeathMarkTracker");
                check(seen,"marked zero-HP enemy remains in both real visible projections");
            }
        }
        static void write(CoopGeneratedRun r,int seat,String path)throws Exception{
            int c=fixture(r,seat),w=r.floor.width();Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            select(r,h);select(r,p);
            rank(r,h,Talent.FEAR_THE_REAPER,4);rank(r,h,Talent.DEATHLY_DURABILITY,2);rank(r,h,Talent.DOUBLE_MARK,2);
            armor(h).charge=100;armor(p).charge=100;
            Rat main=(Rat)Actor.findChar(c),second=(Rat)Actor.findChar(c+1);
            CoopWandAreaSmoke.allowFriendlyFire(r);
            act(r,h,Kind.TARGET_ARMOR_ABILITY,p.pos,0,false);
            CoopWandAreaSmoke.disableFriendlyFire(r,p);
            CoopFirstShopSmoke.untilDue(r,h);near(h.armorAbility.chargeUse(h),25,"native base price");
            cast(r,h,p,c);assertMarked(r,main,h);
            check(h.buff(DOUBLE)!=null&&p.buff(DOUBLE)==null,"native personal Double Mark window");
            near(h.armorAbility.chargeUse(h),(float)(25*Math.pow(.707,2)),"native Double Mark discount");
            cast(r,h,p,c+1);assertMarked(r,second,h);
            check(h.buff(DOUBLE)==null,"second native cast consumes its own discount");
            act(r,p,Kind.TARGET_ARMOR_ABILITY,c,0,false);
            check(main.buff(MARK).coopOwner()==h&&p.buff(DOUBLE)==null,"other caster cannot steal live mark");
            // Exercise actual native damage (not forced attack RNG) with a real peer source.
            long dealt=r.party.combatStats().run(1-seat).dealt;
            main.damage(4,p,DamageTag.PHYSICAL);
            check(main.HP==35&&r.party.combatStats().run(1-seat).dealt==dealt+5,"original 25 percent multiplier credits attacking peer");
            main.damage(100,p,DamageTag.PHYSICAL);
            check(main.HP==0&&main.isAlive()&&main.buff(MARK)!=null,"native deferred death, zero HP still live");
            check(main.buff(Terror.class)!=null&&main.buff(Terror.class).object==h.id()&&main.buff(Cripple.class)!=null
                    &&second.buff(Terror.class)!=null&&second.buff(Terror.class).object==h.id()&&second.buff(Cripple.class)!=null,
                    "native Fear the Reaper correctly points at caster, not lethal attacker");
            r.party.refreshVision();assertMarked(r,main,h);
            Bundle origin=new Bundle();main.buff(MARK).storeInBundle(origin);
            check(origin.getInt("combat_death_actor")==p.id(),"lethal source is actual peer");
            Bundle root=r.checkpoint(),v=new Bundle();
            v.put("target",main.id());v.put("mark",main.buff(MARK).id());v.put("deadline",time(main.buff(MARK)));
            v.put("dealt",r.party.combatStats().run(1-seat).dealt);v.put("charge",armor(h).charge);
            root.put("mark_verify",v);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
            System.out.println("PASS real Death Mark, zero time, Double Mark, fear, peer damage and origin seat="+seat);
        }
        static void read(int seat,String path)throws Exception{
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                Bundle root=store.read(),v=root.getBundle("mark_verify");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Rat target=(Rat)Actor.findById(v.getInt("target"));
                    check(target!=null&&target.HP==0&&target.buff(MARK)!=null&&target.buff(MARK).id()==v.getInt("mark"),"fresh JVM exact deferred native mark identity");
                    near(time(target.buff(MARK)),v.getFloat("deadline"),"exact saved mark deadline");near(armor(h).charge,v.getFloat("charge"),"saved charge");
                    Bundle origin=new Bundle();target.buff(MARK).storeInBundle(origin);
                    check(origin.getInt("combat_death_actor")==p.id(),"actual lethal actor persisted");
                    r.party.refreshVision();assertMarked(r,target,h);
                    for(int i=0;i<300&&Actor.findById(target.id())!=null;i++)CoopWandAreaSmoke.next(r);
                    check(Actor.findById(target.id())==null&&!target.isAlive(),"native expiration executes deferred death");
                    check(h.buff(Barrier.class)!=null&&h.shielding()==10&&p.buff(Barrier.class)==null,
                            "native Deathly Durability rewards caster only");
                    check(r.party.combatStats().run(1-seat).dealt==v.getLong("dealt"),"native deferred death does not credit damage twice");
                    System.out.println("PASS real Death Mark fresh JVM exact origin, expiry and owner shield seat="+seat);
                }
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-death-mark-"),"0.3.2fix1",1006);
            if("read".equals(args[1]))read(seat,args[2]);
            else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){write(r,seat,args[2]);}
        }
    }


    /** Native actor and Perfect Copy phase. Gear-copy talents and production
     * crown selection stay closed until their owner/proc audit is complete. */
    public static final class ShadowCloneSmoke {
        static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly> CLONE=
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly.class;
        public static com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly clone(Hero h){
            return com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.coopClone(h);
        }
        static ClassArmor armor(Hero h){return (ClassArmor)h.belongings.armor;}
        static float time(Actor a){return Actor.absoluteTime()+a.cooldown();}
        static void near(float a,float b,String m){check(Math.abs(a-b)<.001f,m+" "+a+" vs "+b);}
        public static int fixture(CoopGeneratedRun r,int seat){
            int c=SmokeBombSmoke.fixture(r,seat);
            for(Hero h:r.party.heroes()){
                check(!r.party.canChooseArmorAbility(h,3),"unreviewed gear-copy crown remains closed");
                Armor old=h.belongings.armor;ClassArmor upgraded=ClassArmor.upgrade(h,old);
                old.suspendForVault(h);h.belongings.armor=upgraded;upgraded.activate(h);
                h.armorAbility=new com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone();
                Talent.initArmorTalents(h);upgraded.charge=100;
                check(r.party.armorAbilityIndex(h)==3&&!r.party.armorTargeting(h),"native fixture crown #3");
            }
            return c;
        }
        static void rank(CoopGeneratedRun r,Hero h,int points){
            for(int n=0;n<points;n++)act(r,h,Kind.UPGRADE_TALENT,Talent.PERFECT_COPY.ordinal()+1,n,true);
            check(h.pointsInTalent(Talent.PERFECT_COPY)==points,"legal original Perfect Copy points");
            check(!r.party.canUpgradeCoopTalent(h,Talent.SHADOW_BLADE.ordinal()+1,0)
                &&!r.party.canUpgradeCoopTalent(h,Talent.CLONED_ARMOR.ordinal()+1,0),"unsafe copy talents closed");
        }
        static void spawn(CoopGeneratedRun r,Hero h){
            Hero p=r.party.heroes()[1-r.party.slotOf(h)];CoopFirstShopSmoke.untilDue(r,h);
            float t=time(h),pt=time(p),cost=h.armorAbility.chargeUse(h),charge=armor(h).charge;
            act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
            near(time(h),t+1,"original summon time");near(time(p),pt,"peer clock");
            near(cost,35,"original charge");near(armor(h).charge,charge-cost,"one original charge");
            check(clone(h)!=null&&CoopParty.summonOwner(clone(h))==h&&r.floor.adjacent(h.pos,clone(h).pos)
                &&clone(h).HP==clone(h).HT&&clone(h).HT==80+Math.round(.1f*h.pointsInTalent(Talent.PERFECT_COPY)*(15+5*h.lvl))
                &&clone(h).attackSkill(h)==h.lvl+10
                &&h.armorAbility.chargeUse(h)==0&&r.party.armorTargeting(h),"actual bound native clone and stats");
        }
        static int safeCell(CoopGeneratedRun r,Hero h,int min,int max){
            for(int c=0;c<r.floor.length();c++){
                int distance=r.floor.distance(h.pos,c);
                if(distance>=min&&distance<=max&&h.fieldOfView[c]&&InstructionTool.safeDroneCell(r.floor,c))return c;
            }
            throw new AssertionError("fixture native safe clone cell");
        }
        static void command(CoopGeneratedRun r,Hero h,int cell){
            Hero p=r.party.heroes()[1-r.party.slotOf(h)];CoopFirstShopSmoke.untilDue(r,h);
            float t=time(h),pt=time(p),charge=armor(h).charge;
            act(r,h,Kind.TARGET_ARMOR_ABILITY,cell,0,true);
            near(time(h),t,"original instant command");near(time(p),pt,"peer clock");
            near(armor(h).charge,charge,"no command charge");
        }
        static void swap(CoopGeneratedRun r,Hero h,boolean instant){
            Hero p=r.party.heroes()[1-r.party.slotOf(h)];CoopFirstShopSmoke.untilDue(r,h);
            int old=h.pos;clone(h).pos=safeCell(r,h,instant?2:1,instant?3:1);int dest=clone(h).pos;
            r.party.refreshVision();float t=time(h),pt=time(p),charge=armor(h).charge,cost=instant?0:1f/h.speed();
            act(r,h,Kind.SHADOW_CLONE_SWAP,clone(h).id(),0,true);
            check(h.pos==dest&&clone(h).pos==old&&Actor.findChar(dest)==h&&Actor.findChar(old)==clone(h),"real native occupancy swap");
            near(time(h),t+cost,"native swap actor cost");near(time(p),pt,"peer clock");
            near(armor(h).charge,charge,"no swap armor charge");
        }
        static void combat(CoopGeneratedRun r,Hero h){
            CoopFirstShopSmoke.untilDue(r,h);
            clone(h).pos=safeCell(r,h,1,1);r.party.refreshVision();
            int targetCell=-1;
            for(int d:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int c=clone(h).pos+d;
                if(r.floor.adjacent(clone(h).pos,c)&&h.fieldOfView[c]&&InstructionTool.safeDroneCell(r.floor,c)){targetCell=c;break;}
            }
            check(targetCell>=0,"safe native combat fixture");
            Rat target=CoopWandAreaSmoke.rat(r,targetCell,500,500);
            Actor.rebaseCoopActor(target,200f);
            command(r,h,targetCell);
            int owner=r.party.slotOf(h);boolean hit=false;
            for(int n=0;n<500&&!hit;n++){
                Actor due=r.driver.due();int before=target.HP;
                long dealt=r.party.combatStats().run(owner).dealt,peer=r.party.combatStats().run(1-owner).dealt;
                CoopWandAreaSmoke.next(r);
                if(due==clone(h)&&target.HP<before){
                    check(r.party.combatStats().run(owner).dealt==dealt+before-target.HP
                            &&r.party.combatStats().run(1-owner).dealt==peer,"native clone damage belongs only to actual director");
                    hit=true;
                }
            }
            check(hit,"native summoned actor attacks its commanded target");
            target.destroyWithoutRewards();r.party.refreshVision();
        }
        static void write(CoopGeneratedRun r,int seat,String path)throws Exception{
            fixture(r,seat);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            rank(r,h,4);spawn(r,h);spawn(r,p);
            check(clone(h)!=clone(p)&&clone(h).HT>clone(p).HT,"independent native actors and HP");
            int id=clone(h).id(),peerId=clone(p).id();
            act(r,p,Kind.SHADOW_CLONE_SWAP,id,0,false);
            act(r,p,Kind.TARGET_ARMOR_ABILITY,h.pos,0,false);
            swap(r,p,false);swap(r,h,true);combat(r,h);
            command(r,h,h.pos);check(clone(h).coopMovingToHero(),"native follow order");
            int cell=safeCell(r,p,1,3);command(r,p,cell);
            check(clone(p).coopDefendingCell()==cell,"native independent defend order");
            for(int i=0;i<2;i++)CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(i),true,-1)),i);
            clone(h).damage(7,new Rat(),DamageTag.PHYSICAL);check(clone(h).isAlive(),"actual damaged summon");
            int hp=clone(h).HP;
            CoopTransitionSmoke.clearThreats(r);
            LevelTransition exit=CoopTransitionSmoke.stair(r.floor,LevelTransition.Type.REGULAR_EXIT);
            CoopTransitionSmoke.place(r,exit);CoopTransitionSmoke.untilHero(r);
            CoopTransitionSmoke.vote(r,exit);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==2,"native shared stairs");
            check(clone(h)!=null&&clone(h).id()==id&&clone(h).HP==hp&&clone(p)!=null&&clone(p).id()==peerId,
                  "exact native clones migrate with two owners and HP");
            CoopTransitionSmoke.clearThreats(r);command(r,h,h.pos);
            Bundle root=r.checkpoint(),v=new Bundle();
            for(int s=0;s<2;s++){
                Hero a=r.party.heroes()[s];com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly ally=clone(a);
                v.put("id"+s,ally.id());v.put("hp"+s,ally.HP);v.put("pos"+s,ally.pos);
                v.put("time"+s,time(ally));v.put("follow"+s,ally.coopMovingToHero());v.put("charge"+s,armor(a).charge);
            }
            root.put("clone_verify",v);try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
            System.out.println("PASS native Shadow Clone actual owned summon, command, swap, team floor transition seat="+seat);
        }
        static void read(int seat,String path)throws Exception{
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                Bundle root=store.read(),v=root.getBundle("clone_verify");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    for(int s=0;s<2;s++){
                        Hero a=r.party.heroes()[s];com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly ally=clone(a);
                        check(ally!=null&&ally.id()==v.getInt("id"+s)&&ally.HP==v.getInt("hp"+s)&&ally.pos==v.getInt("pos"+s)
                                &&ally.coopMovingToHero()==v.getBoolean("follow"+s)&&CoopParty.summonOwner(ally)==a,
                                "fresh JVM native clone identity/status");
                        near(time(ally),v.getFloat("time"+s),"exact native ally actor time");near(armor(a).charge,v.getFloat("charge"+s),"exact native armor charge");
                        r.party.inputs().setConnected(s,true);
                    }
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    command(r,h,h.pos);check(clone(h).coopMovingToHero(),"post-restore native follow");
                    int old=clone(h).id(),peer=clone(p).id();
                    clone(h).damage(10000,new Rat(),DamageTag.PHYSICAL);
                    check(clone(h)==null&&Actor.findById(old)==null&&clone(p)!=null&&clone(p).id()==peer,"native death unbinds owner only");
                    armor(h).charge=100;CoopTransitionSmoke.clearThreats(r);spawn(r,h);
                    check(clone(h).id()!=old&&clone(p).id()==peer,"new native summon after real death");
                    System.out.println("PASS native Shadow Clone fresh JVM, continuation and death seat="+seat);
                }
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-clone-"),"0.3.2fix1",1006);
            if("read".equals(args[1]))read(seat,args[2]);
            else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){write(r,seat,args[2]);}
        }
    }

    /** Isolated original gear-copy fixture; never unlocks the production crown
     * or rank selectors. Uses native actors and exact physical equipped items. */
    public static final class ShadowCloneGearSmoke {
        private static com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly ally(Hero h){
            return ShadowCloneSmoke.clone(h);
        }
        private static void fixtureRank(Hero h,Talent talent){
            check(h.talentPointsAvailable(4)>=4&&h.rawTalentPoints(talent)==0,"native tier-four allocation fixture");
            for(int i=0;i<4;i++)h.upgradeTalent(talent);
            check(h.pointsInTalent(talent)==4,"actual original copied native talent rank");
        }
        private static void configure(CoopGeneratedRun r,int seat,boolean burning){
            ShadowCloneSmoke.fixture(r,seat);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Dagger w=(Dagger)h.belongings.weapon();w.level(30);w.enchant(burning?
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing():
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking());
            w.augment=com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Augment.MAGIC;
            ClassArmor a=ShadowCloneSmoke.armor(p);a.level(20);a.inscribe(new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Thorns());
            fixtureRank(h,Talent.SHADOW_BLADE);fixtureRank(p,Talent.CLONED_ARMOR);
            check(!CoopParty.portedTalent(Talent.SHADOW_BLADE)&&!CoopParty.portedTalent(Talent.CLONED_ARMOR),"copy rank selectors still closed");
            ShadowCloneSmoke.spawn(r,h);ShadowCloneSmoke.spawn(r,p);
        }
        private static Rat target(CoopGeneratedRun r,Hero h){
            CoopFirstShopSmoke.untilDue(r,h);ally(h).pos=ShadowCloneSmoke.safeCell(r,h,1,1);r.party.refreshVision();
            for(int d:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int cell=ally(h).pos+d;
                if(r.floor.adjacent(ally(h).pos,cell)&&h.fieldOfView[cell]&&!r.floor.water[cell]&&InstructionTool.safeDroneCell(r.floor,cell)){
                    Rat rat=CoopWandAreaSmoke.rat(r,cell,5000,5000);Actor.rebaseCoopActor(rat,250f);return rat;
                }
            }
            throw new AssertionError("native copy gear target fixture");
        }
        private static void strike(CoopGeneratedRun r,Hero h,Rat target,Class<? extends Buff> effect,boolean self){
            ShadowCloneSmoke.command(r,h,target.pos);
            int seat=r.party.slotOf(h);boolean proved=false;int nativeAttempts=0;
            for(int i=0;i<(effect==Charm.class?2000:500)&&!proved;i++){
                Actor due=r.driver.due();int hp=target.HP;
                // A rare original Friendly proc must be tested, not left to
                // the bot's stochastic outcome. Select deterministic base
                // RNG only at the actual clone decision boundary. The
                // unchanged scheduler, hit, curse, damage and buffs execute.
                if(effect==Charm.class&&due==ally(h))
                    com.watabou.utils.Random.restoreCoopBase((314159265L*(++nativeAttempts))&((1L<<48)-1));
                long dealt=r.party.combatStats().run(seat).dealt,peer=r.party.combatStats().run(1-seat).dealt;
                CoopWandAreaSmoke.next(r);
                if(due==ally(h)&&target.HP<hp){
                    check(r.party.combatStats().run(seat).dealt==dealt+hp-target.HP
                            &&r.party.combatStats().run(1-seat).dealt==peer,"physical and magic augment from exact clone owner");
                    if((self?ally(h):target).buff(effect)!=null)proved=true;
                }
            }
            check(proved,"actual native copied proc "+effect.getSimpleName()+" attempts="+nativeAttempts);
        }
        private static void weapon(CoopGeneratedRun r,Hero h,com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment enchantment){
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword item=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword();
            item.level(30);item.enchant(enchantment);item.identify();item.augment=com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Augment.MAGIC;
            check(item.collect(h.belongings.backpack),"actual replacement blade in owner's pack");
            act(r,h,Kind.EQUIP_ITEM,handle(r,h,item),CoopEquipment.PRIMARY,true);
            check(h.belongings.weapon()==item,"actual native physical weapon changed");
        }
        static void formula(Hero h,Hero p){
            int expected,actual;
            com.watabou.utils.Random.pushGenerator(57761L);
            try{
                expected=com.watabou.utils.Random.NormalIntRange(10,20);
                int copied=h.damageRoll();copied/=h.attackDelay();
                expected+=Math.max(0,Math.round(.08f*h.pointsInTalent(Talent.SHADOW_BLADE)*copied));
            }finally{com.watabou.utils.Random.popGenerator();}
            com.watabou.utils.Random.pushGenerator(57761L);
            try{actual=ally(h).damageRoll();}finally{com.watabou.utils.Random.popGenerator();}
            check(actual==expected,"native normalized damage uses actual personal gear and speed");
            com.watabou.utils.Random.pushGenerator(71819L);
            try{
                expected=com.watabou.utils.Random.NormalIntRange(0,0)
                        +Math.max(0,Math.round(.12f*p.pointsInTalent(Talent.CLONED_ARMOR)*p.drRoll()));
            }finally{com.watabou.utils.Random.popGenerator();}
            com.watabou.utils.Random.pushGenerator(71819L);
            try{actual=ally(p).drRoll();}finally{com.watabou.utils.Random.popGenerator();}
            check(actual==expected,"native armor reduction draws from real personal gear");
        }
        private static void auraBoundary(CoopGeneratedRun r){
            Hero auraOwner=r.party.heroes()[0],other=r.party.heroes()[1];
            // A native external Aura can supply another hero's armor proc;
            // it is not the clone's copied item. Use an explicit fixture to
            // exercise the original inherited defenseProc entry headlessly.
            ally(other).pos=ShadowCloneSmoke.safeCell(r,auraOwner,1,1);r.party.refreshVision();
            int cell=-1;
            for(int d:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int at=ally(other).pos+d;
                if(r.floor.adjacent(ally(other).pos,at)&&InstructionTool.safeDroneCell(r.floor,at)){cell=at;break;}
            }
            check(cell>=0,"native aura fixture attacker cell");
            Rat attacker=CoopWandAreaSmoke.rat(r,cell,5000,5000);
            Buff.affect(auraOwner,com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.AuraOfProtection.AuraBuff.class,5f);
            boolean hit=false;
            for(int i=0;i<20&&!hit;i++)hit=attacker.attack(ally(other),1f,0f,1000f,DamageTag.PHYSICAL);
            check(hit&&ally(other).isAlive(),"original external aura proc does not masquerade as owned copied armor");
            Buff.detach(auraOwner,com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.AuraOfProtection.AuraBuff.class);
            attacker.destroyWithoutRewards();r.party.refreshVision();
        }
        static void write(CoopGeneratedRun r,int seat,String path)throws Exception{
            configure(r,seat,false);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];auraBoundary(r);formula(h,p);
            Rat first=target(r,h);
            strike(r,h,first,com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking.BlockBuff.class,true);
            check(h.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking.BlockBuff.class)==null
                    &&p.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking.BlockBuff.class)==null,
                    "original blocking protects physical clone, not either hero");
            first.destroyWithoutRewards();r.party.refreshVision();
            weapon(r,h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Chilling());
            Rat second=target(r,h);strike(r,h,second,Chill.class,false);
            second.destroyWithoutRewards();r.party.refreshVision();

            Rat attacker=target(r,p);
            for(int i=0;i<80&&attacker.buff(Bleeding.class)==null;i++)
                attacker.attack(ally(p),1f,0f,1000f,DamageTag.PHYSICAL);
            check(attacker.buff(Bleeding.class)!=null&&attacker.buff(Bleeding.class).responsibleChar(attacker)==p
                    &&ally(p).isAlive(),"original Thorns reflects through personal armor on physical clone");
            attacker.destroyWithoutRewards();r.party.refreshVision();
            LeatherArmor replacement=new LeatherArmor();replacement.level(12);
            replacement.inscribe(new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Brimstone());replacement.identify();
            check(replacement.collect(p.belongings.backpack),"actual replacement armor in owner pack");
            act(r,p,Kind.TRANSFER_CLASS_ARMOR,handle(r,p,replacement),handle(r,p,p.belongings.armor),true);
            check(ally(p).isImmune(Burning.class)&&!ally(h).isImmune(Burning.class),"original copied Brimstone immunity follows native transfer");

            weapon(r,h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing());
            Rat last=target(r,h);strike(r,h,last,Burning.class,false);
            check(last.buff(Burning.class).responsibleChar(last)==h,"actual copied flame has personal proven caster");
            // Saved active fire on the other clone must not be rerolled with
            // the process-primary owner's Brimstone during bundle decoding.
            Burning cloneFire=Buff.affect(ally(h),Burning.class);cloneFire.reignite(ally(h),8f);
            check(ally(h).buff(Burning.class)==cloneFire&&!ally(h).isImmune(Burning.class),"actual unprotected clone fire");
            Bundle root=r.checkpoint(),v=new Bundle();
            v.put("cloneFire",cloneFire.id());v.put("cloneFireDeadline",ShadowCloneSmoke.time(cloneFire));
            v.put("ownerClone",ally(h).id());v.put("armorClone",ally(p).id());
            v.put("target",last.id());v.put("burn",last.buff(Burning.class).id());
            root.put("copy_verify",v);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
            System.out.println("PASS native copied gear formula, real blocking/chill/fire/Thorns and Brimstone equip/transfer seat="+seat);
        }
        static void read(int seat,String path)throws Exception{
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                Bundle root=store.read(),v=root.getBundle("copy_verify");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    check(ally(h).id()==v.getInt("ownerClone")&&ally(p).id()==v.getInt("armorClone")
                            &&h.pointsInTalent(Talent.SHADOW_BLADE)==4&&p.pointsInTalent(Talent.CLONED_ARMOR)==4
                            &&ally(p).isImmune(Burning.class),"fresh JVM actual copy rank/actor/equipment binding");
                    Burning cloneFire=ally(h).buff(Burning.class);
                    check(cloneFire!=null&&cloneFire.id()==v.getInt("cloneFire"),"saved physical clone fire survives without primary glyph alias");
                    ShadowCloneSmoke.near(ShadowCloneSmoke.time(cloneFire),v.getFloat("cloneFireDeadline"),"saved physical clone fire deadline");
                    Rat target=(Rat)Actor.findById(v.getInt("target"));
                    check(target!=null&&target.buff(Burning.class)!=null&&target.buff(Burning.class).id()==v.getInt("burn")
                            &&target.buff(Burning.class).responsibleChar(target)==h,"fresh JVM copied fire proven native caster");
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    formula(h,p);
                    target.destroyWithoutRewards();r.party.refreshVision();
                    Rat next=target(r,h);strike(r,h,next,Burning.class,false);
                    check(next.buff(Burning.class).responsibleChar(next)==h,"continued actual copied fire after restore");
                    System.out.println("PASS fresh JVM native copied gear and continued original attack seat="+seat);
                }
            }
        }
        public static int networkFixture(CoopGeneratedRun r,int seat){
            configure(r,seat,true);
            return target(r,r.party.heroes()[seat]).pos;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-copy-"),"0.3.2fix1",1006);
            if("read".equals(args[1]))read(seat,args[2]);
            else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){write(r,seat,args[2]);}
        }
    }

    /** Additional original physical copied proc matrix. Production crown and
     * talent selectors remain closed; actual item fixtures enter native gear. */
    public static final class ShadowCloneMoreGearSmoke {
        static final Class<com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Kinetic.ConservedDamage> KINETIC=
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Kinetic.ConservedDamage.class;
        static final Class<com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot.Armor> ROOT=
                com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot.Armor.class;
        static final Class<com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity.DeferedDamage> DEFERRED=
                com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity.DeferedDamage.class;
        static com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly ally(Hero h){
            return ShadowCloneSmoke.clone(h);
        }
        static void blade(CoopGeneratedRun r,Hero h,com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment effect){
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword item=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword();
            item.level(30);item.enchant(effect);item.identify();
            item.augment=com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Augment.NONE;
            check(item.collect(h.belongings.backpack),"actual original copied blade fixture");
            act(r,h,Kind.EQUIP_ITEM,handle(r,h,item),CoopEquipment.PRIMARY,true);
            check(h.belongings.weapon()==item,"native physical copied blade equipped");
        }
        static void armor(CoopGeneratedRun r,Hero h,int level,Armor.Glyph effect){
            LeatherArmor item=new LeatherArmor();item.level(level);item.inscribe(effect);item.identify();
            check(item.collect(h.belongings.backpack),"actual original copied glyph fixture");
            act(r,h,Kind.TRANSFER_CLASS_ARMOR,handle(r,h,item),handle(r,h,h.belongings.armor),true);
            check(h.belongings.armor.glyph==effect,"native copied glyph transferred into actual class armor");
        }
        static void earthroot(CoopGeneratedRun r,Hero owner,Hero peer){
            armor(r,owner,12,new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Entanglement());
            Rat enemy=ShadowCloneGearSmoke.target(r,owner);
            for(int i=0;i<80&&ally(owner).buff(ROOT)==null;i++)
                enemy.attack(ally(owner),1f,0,1000f,DamageTag.PHYSICAL);
            check(ally(owner).buff(ROOT)!=null&&ally(owner).buff(ROOT).getLevel()==5+2*owner.belongings.armor.buffedLvl()
                    &&owner.buff(ROOT)==null&&peer.buff(ROOT)==null,"native copied earth armor lives on physical clone only");
            enemy.destroyWithoutRewards();r.party.refreshVision();
            int old=ally(owner).pos,cell=ShadowCloneSmoke.safeCell(r,owner,2,3);
            ShadowCloneSmoke.command(r,owner,cell);
            for(int i=0;i<250&&ally(owner).buff(ROOT)!=null;i++)CoopWandAreaSmoke.next(r);
            check(ally(owner).pos!=old&&ally(owner).buff(ROOT)==null,"original positional earth armor ends on native summon movement");
        }
        static void repulsion(CoopGeneratedRun r,Hero owner,Hero peer,int center){
            armor(r,owner,30,new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Repulsion());
            // Original fixture has a native clear three-cell corridor and a wall
            // at center+4. Only actor placement is fixture; actual push/collision is native.
            ally(peer).pos=ShadowCloneSmoke.safeCell(r,peer,1,1);
            if(ally(peer).pos>=center&&ally(peer).pos<=center+3)
                ally(peer).pos=ShadowCloneSmoke.safeCell(r,peer,2,3);
            check(Actor.findChar(center+1)==null||Actor.findChar(center+1)==ally(owner),"copy repulsion corridor clone position");
            ally(owner).pos=center+1;
            CoopFirstShopSmoke.moveFixture(r,owner,center);r.party.refreshVision();
            check(Actor.findChar(center+2)==null&&Actor.findChar(center+3)==null&&r.floor.solid[center+4],"native collision fixture");
            Rat enemy=CoopWandAreaSmoke.rat(r,center+2,5000,5000);
            int slot=r.party.slotOf(owner);boolean moved=false;
            for(int i=0;i<80&&!moved;i++){
                int before=enemy.HP,old=enemy.pos;long dealt=r.party.combatStats().run(slot).dealt,other=r.party.combatStats().run(1-slot).dealt;
                enemy.attack(ally(owner),1,0,1000f,DamageTag.PHYSICAL);
                if(enemy.pos!=old){
                    check(enemy.pos==center+3&&enemy.HP<before&&Actor.findChar(enemy.pos)==enemy
                            &&r.party.combatStats().run(slot).dealt==dealt+before-enemy.HP
                            &&r.party.combatStats().run(1-slot).dealt==other,"actual original collision, displacement and owning clone damage");
                    moved=true;
                }
            }
            check(moved&&ally(owner).isAlive(),"native copied repulsion works");
            enemy.destroyWithoutRewards();r.party.refreshVision();
        }
        static void vampiric(CoopGeneratedRun r,Hero h,Hero p){
            blade(r,h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Vampiric());
            ally(h).HP=15;Rat enemy=ShadowCloneGearSmoke.target(r,h);
            ShadowCloneSmoke.command(r,h,enemy.pos);int slot=r.party.slotOf(h);boolean healed=false;
            for(int i=0;i<500&&!healed;i++){
                Actor due=r.driver.due();int hp=enemy.HP,body=ally(h).HP,a=h.HP,b=p.HP;
                long before=r.party.combatStats().run(slot).dealt,other=r.party.combatStats().run(1-slot).dealt;
                CoopWandAreaSmoke.next(r);
                if(due==ally(h)&&enemy.HP<hp){
                    check(r.party.combatStats().run(slot).dealt==before+hp-enemy.HP
                            &&r.party.combatStats().run(1-slot).dealt==other&&h.HP==a&&p.HP==b,"actual copied vampiric battle only touches physical clone/enemy");
                    healed=ally(h).HP>body;
                }
            }
            check(healed,"native Vampiric healed the actual summoned actor");
            enemy.destroyWithoutRewards();r.party.refreshVision();
        }
        static void grim(CoopGeneratedRun r,Hero h){
            blade(r,h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Grim());
            Rat enemy=ShadowCloneGearSmoke.target(r,h);enemy.HP=300;
            ShadowCloneSmoke.command(r,h,enemy.pos);int slot=r.party.slotOf(h);boolean executed=false;
            for(int i=0;i<500&&!executed;i++){
                Actor due=r.driver.due();int hp=enemy.HP;
                long before=r.party.combatStats().run(slot).dealt,other=r.party.combatStats().run(1-slot).dealt;
                CoopWandAreaSmoke.next(r);
                if(due==ally(h)&&!enemy.isAlive()){
                    check(hp>200&&r.party.combatStats().run(slot).dealt==before+hp
                           &&r.party.combatStats().run(1-slot).dealt==other,"original Grim execution on actual physical clone hit");
                    executed=true;
                }
            }
            check(executed,"native Grim killed the enemy through actual final damage pipeline");
        }
        static Rat venom(CoopGeneratedRun r,Hero h){
            blade(r,h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Venomous());
            Rat enemy=ShadowCloneGearSmoke.target(r,h);
            ShadowCloneGearSmoke.strike(r,h,enemy,Poison.class,false);
            check(enemy.buff(Poison.class).responsibleChar(enemy)==h,"native copied delayed poison belongs to real hero");
            check(enemy.buff(Poison.class).cooldown()>0,"native first poison tick remains delayed");
            return enemy;
        }
        static void kinetic(CoopGeneratedRun r,Hero h){
            blade(r,h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Kinetic());
            Rat enemy=ShadowCloneGearSmoke.target(r,h);enemy.HP=1;
            ShadowCloneGearSmoke.strike(r,h,enemy,KINETIC,true);
            check(!enemy.isAlive()&&ally(h).buff(KINETIC)!=null&&ally(h).buff(KINETIC).damageBonus()>0
                    &&h.buff(KINETIC)==null,"actual hostile overkill stored on clone only");
        }
        static void viscosity(CoopGeneratedRun r,Hero owner,Hero peer){
            armor(r,owner,0,new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity());
            ally(owner).HP=ally(owner).HT;Rat enemy=ShadowCloneGearSmoke.target(r,owner);
            int hp=ally(owner).HP;
            for(int i=0;i<15&&ally(owner).buff(DEFERRED)==null;i++)
                enemy.attack(ally(owner),1,10,1000f,DamageTag.PHYSICAL);
            check(ally(owner).buff(DEFERRED)!=null&&ally(owner).buff(DEFERRED).getDamage()>0&&ally(owner).HP<hp
                    &&owner.buff(DEFERRED)==null&&peer.buff(DEFERRED)==null,"original immediate/deferred damage on physical clone only");
            enemy.destroyWithoutRewards();r.party.refreshVision();
        }
        static void write(CoopGeneratedRun r,int seat,String path)throws Exception{
            ShadowCloneGearSmoke.configure(r,seat,false);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int center=h.pos+2;
            earthroot(r,p,h);repulsion(r,p,h,center);vampiric(r,h,p);grim(r,h);
            Rat poisoned=venom(r,h);kinetic(r,h);viscosity(r,p,h);
            Poison poison=poisoned.buff(Poison.class);
            check(poison!=null&&poison.responsibleChar(poisoned)==h&&ally(h).buff(KINETIC)!=null&&ally(p).buff(DEFERRED)!=null,
                    "three actual ongoing native effects before checkpoint");
            Bundle root=r.checkpoint(),v=new Bundle();
            v.put("poisoned",poisoned.id());v.put("poison",poison.id());v.put("poisonTime",ShadowCloneSmoke.time(poison));
            v.put("kinetic",ally(h).buff(KINETIC).id());v.put("kineticBonus",ally(h).buff(KINETIC).damageBonus());v.put("kineticTime",ShadowCloneSmoke.time(ally(h).buff(KINETIC)));
            v.put("deferred",ally(p).buff(DEFERRED).id());v.put("deferredDamage",ally(p).buff(DEFERRED).getDamage());
            v.put("deferredTime",ShadowCloneSmoke.time(ally(p).buff(DEFERRED)));root.put("more_clone_verify",v);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
            System.out.println("PASS native copied Venomous/Kinetic/Vampiric/Grim and Entanglement/Repulsion/Viscosity seat="+seat);
        }
        static void read(int seat,String path)throws Exception{
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                Bundle root=store.read(),v=root.getBundle("more_clone_verify");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Rat poisoned=(Rat)Actor.findById(v.getInt("poisoned"));
                    Poison poison=poisoned.buff(Poison.class);
                    check(poison!=null&&poison.id()==v.getInt("poison")&&poison.responsibleChar(poisoned)==h
                            &&ally(h).buff(KINETIC).id()==v.getInt("kinetic")&&ally(h).buff(KINETIC).damageBonus()==v.getInt("kineticBonus")
                            &&ally(p).buff(DEFERRED).id()==v.getInt("deferred")&&ally(p).buff(DEFERRED).getDamage()==v.getInt("deferredDamage"),
                            "fresh JVM actual poison origin/conserved physical clone damage/deferred damage identities");
                    ShadowCloneSmoke.near(ShadowCloneSmoke.time(poison),v.getFloat("poisonTime"),"saved poison time");
                    ShadowCloneSmoke.near(ShadowCloneSmoke.time(ally(h).buff(KINETIC)),v.getFloat("kineticTime"),"saved kinetic time");
                    ShadowCloneSmoke.near(ShadowCloneSmoke.time(ally(p).buff(DEFERRED)),v.getFloat("deferredTime"),"saved deferred time");
                    Buff deferred=ally(p).buff(DEFERRED);
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    boolean poisonTick=false,deferredTick=false;
                    for(int i=0;i<500&&(!poisonTick||!deferredTick);i++){
                        Actor due=r.driver.due();int enemyHP=poisoned.HP,cloneHP=ally(p).HP,heroHP=p.HP;
                        long dealt=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
                        CoopWandAreaSmoke.next(r);
                        if(due==poison){
                            check(poisoned.HP<enemyHP&&r.party.combatStats().run(seat).dealt==dealt+enemyHP-poisoned.HP
                                    &&r.party.combatStats().run(1-seat).dealt==other,"continued poison actor credits actual copy owner after fresh JVM");
                            poisonTick=true;
                        }
                        if(due==deferred){
                            check(ally(p).HP<cloneHP&&p.HP==heroHP,"continued deferred actor hurts only physical clone");
                            deferredTick=true;
                        }
                    }
                    check(poisonTick&&deferredTick,"native persisted actors actually ticked");
                    poisoned.destroyWithoutRewards();r.party.refreshVision();
                    Rat next=ShadowCloneGearSmoke.target(r,h);ShadowCloneSmoke.command(r,h,next.pos);
                    boolean hit=false;
                    for(int i=0;i<500&&!hit;i++){
                        Actor due=r.driver.due();int hp=next.HP;
                        CoopWandAreaSmoke.next(r);
                        if(due==ally(h)&&next.HP<hp){
                            check(ally(h).buff(KINETIC)==null,"native next non-overkill hit consumes old copied bonus");
                            hit=true;
                        }
                    }
                    check(hit,"real continued copied Kinetic attack");
                    System.out.println("PASS fresh JVM copied Poison/Kinetic/Viscosity exact native actor state and continuation seat="+seat);
                }
            }
        }
        public static int networkFixture(CoopGeneratedRun r,int seat){
            ShadowCloneGearSmoke.configure(r,seat,false);
            Hero h=r.party.heroes()[seat];blade(r,h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Venomous());
            return ShadowCloneGearSmoke.target(r,h).pos;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-more-procs-"),"0.3.2fix1",1006);
            if("read".equals(args[1]))read(seat,args[2]);
            else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){write(r,seat,args[2]);}
        }
    }

    /** Native copied terrain, control and delayed enchant effects. No production selection gate. */
    public static final class ShadowCloneThirdGearSmoke {
        static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly> COPY=
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly.class;
        static final int EMPTY=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY;
        static final int HIGH=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.HIGH_GRASS;
        static final int FURROW=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.FURROWED_GRASS;
        static com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly ally(Hero h){
            return ShadowCloneSmoke.clone(h);
        }
        static void terrain(int cell,int value){com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(cell,value);}
        static void remove(CoopGeneratedRun r,Rat rat){rat.destroyWithoutRewards();r.party.refreshVision();}
        static void blooming(CoopGeneratedRun r,Hero h,Hero p){
            ShadowCloneMoreGearSmoke.blade(r,h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blooming());
            // Original floor locking attaches two actual independent allowance actors.
            for(int n=0;n<2;n++){
                r.floor.seal();(n==0?h:p).buff(LockedFloor.class).removeTime(1000f);
                check(Regeneration.regenOn(h)==(n!=0)&&Regeneration.regenOn(p)==(n==0),"fixture native per-owner sealed floor allowance");
                Rat enemy=ShadowCloneGearSmoke.target(r,h);int cell=enemy.pos;
                terrain(cell,EMPTY);r.party.refreshVision();
                int expected=n==0?FURROW:HIGH;
                ShadowCloneSmoke.command(r,h,cell);
                boolean grew=false;
                for(int i=0;i<500&&!grew;i++){
                    Actor due=r.driver.due();int hp=enemy.HP;
                    CoopWandAreaSmoke.next(r);
                    if(r.floor.map[cell]!=EMPTY){
                        check(due==ally(h)&&r.floor.map[cell]==expected&&enemy.HP<hp,
                                "actual copied native Blooming uses its own physical weapon owner's regen state");
                        grew=true;
                    }
                }
                check(grew,"native hit grew actual dungeon grass");
                remove(r,enemy);terrain(cell,EMPTY);r.floor.unseal();r.party.refreshVision();
            }
        }
        static void elastic(CoopGeneratedRun r,Hero h,Hero p,int center){
            ShadowCloneMoreGearSmoke.blade(r,h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Elastic());
            CoopFirstShopSmoke.untilDue(r,h);
            ally(p).pos=ShadowCloneSmoke.safeCell(r,p,1,1);
            if(ally(p).pos>=center&&ally(p).pos<=center+3)ally(p).pos=ShadowCloneSmoke.safeCell(r,p,2,3);
            check(Actor.findChar(center+1)==null||Actor.findChar(center+1)==ally(h),"elastic actual clear summon corridor");
            ally(h).pos=center+1;CoopFirstShopSmoke.moveFixture(r,h,center);
            for(int i=0;i<4;i++){int cell=center+i;check(r.floor.passable[cell]&&!r.floor.solid[cell],"native collision corridor");terrain(cell,EMPTY);}
            r.party.refreshVision();
            check(Actor.findChar(center+2)==null&&Actor.findChar(center+3)==null&&r.floor.solid[center+4],"native collision geometry");
            Rat enemy=CoopWandAreaSmoke.rat(r,center+2,5000,5000);
            Actor.rebaseCoopActor(enemy,250f);ShadowCloneSmoke.command(r,h,enemy.pos);
            int seat=r.party.slotOf(h);boolean moved=false;
            for(int i=0;i<500&&!moved;i++){
                Actor due=r.driver.due();int hp=enemy.HP,old=enemy.pos,peerHP=p.HP;
                long dealt=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
                CoopWandAreaSmoke.next(r);
                if(enemy.pos!=old){
                    // Physical clone source survives native knockback, wall
                    // collision and final melee health loss in one actor step.
                    check(due==ally(h)&&enemy.pos==center+3&&Actor.findChar(enemy.pos)==enemy&&enemy.HP<hp
                                    &&r.party.combatStats().run(seat).dealt==dealt+hp-enemy.HP
                                    &&r.party.combatStats().run(1-seat).dealt==other&&p.HP==peerHP,
                            "native Elastic displacement/collision and copy owner's complete combat attribution");
                    moved=true;
                }
            }
            check(moved,"original actual copied Elastic proc moved hostile");
            remove(r,enemy);
        }
        static void potential(CoopGeneratedRun r,Hero owner,Hero other){
            ShadowCloneMoreGearSmoke.armor(r,owner,30,new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Potential());
            com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand a=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile();
            com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand b=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile();
            check(a.collect(owner.belongings.backpack)&&b.collect(other.belongings.backpack),"two native actual personal wand items and chargers");
            Rat attacker=ShadowCloneGearSmoke.target(r,owner);
            a.clearBattleCharge();b.clearBattleCharge();int hits=0;
            for(int i=0;i<40&&hits<20;i++)
                if(attacker.attack(ally(owner),1f,0f,1000f,DamageTag.PHYSICAL))hits++;
            check(hits==20&&a.curCharges==0&&a.partialCharge==0&&b.curCharges==0&&b.partialCharge==0,
                    "native Potential checks defender instanceof Hero: no wand charging from a physical clone");
            // The identical armor's native proc does activate on its genuine
            // hero defender, proving we did not suppress the glyph globally.
            attacker.pos=ShadowCloneSmoke.safeCell(r,owner,1,1);r.party.refreshVision();
            for(int i=0;i<40&&a.curCharges==0;i++)
                attacker.attack(owner,1f,0f,1000f,DamageTag.PHYSICAL);
            check(a.curCharges>0&&b.curCharges==0&&b.partialCharge==0,"actual hero Potential charges only her native wand");
            remove(r,attacker);
        }
        static Rat vorpal(CoopGeneratedRun r,Hero h){
            ShadowCloneMoreGearSmoke.blade(r,h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Vorpal());
            Rat enemy=ShadowCloneGearSmoke.target(r,h);ShadowCloneSmoke.command(r,h,enemy.pos);
            int slot=r.party.slotOf(h);boolean converted=false;
            for(int n=0;n<500&&!converted;n++){
                Actor due=r.driver.due();long before=r.party.combatStats().run(slot).dealt,peer=r.party.combatStats().run(1-slot).dealt;
                int hp=enemy.HP;CoopWandAreaSmoke.next(r);
                if(enemy.buff(Bleeding.class)!=null){
                    check(due==ally(h)&&enemy.HP==hp&&enemy.buff(Bleeding.class).responsibleChar(enemy)==h
                            &&enemy.buff(Bleeding.class).level()>2f&&r.party.combatStats().run(slot).dealt==before
                            &&r.party.combatStats().run(1-slot).dealt==peer,"original native Vorpal converts physical hit to delayed bleeding from actual owner");
                    converted=true;
                }
            }
            check(converted,"native copied Vorpal converted actual attack");
            ShadowCloneSmoke.command(r,h,h.pos);return enemy;
        }
        static Rat corrosion(CoopGeneratedRun r,Hero h){
            ShadowCloneMoreGearSmoke.blade(r,h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.CorrosionEnchanted());
            Rat rat=ShadowCloneGearSmoke.target(r,h);ShadowCloneGearSmoke.strike(r,h,rat,Corrosion.class,false);
            check(rat.buff(Corrosion.class).responsibleChar(rat)==h,"actual delayed corrosion's proven real copy owner");
            return rat;
        }
        static Rat witness(CoopGeneratedRun r,Hero h,Rat primary){
            for(int d:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int cell=primary.pos+d;
                if(r.floor.adjacent(primary.pos,cell)&&h.fieldOfView[cell]&&InstructionTool.safeDroneCell(r.floor,cell)){
                    Rat rat=CoopWandAreaSmoke.rat(r,cell,5000,5000);
                    Actor.rebaseCoopActor(rat,250f);
                    rat.fieldOfView=new boolean[r.floor.length()];
                    r.floor.updateFieldOfView(rat,rat.fieldOfView);
                    check(rat.fieldOfView[primary.pos]||rat.fieldOfView[ally(h).pos],"native actual witness sees attack");
                    return rat;
                }
            }
            throw new AssertionError("native visible witness fixture");
        }
        static void control(CoopGeneratedRun r,Hero h,Hero p,Bundle v){
            ShadowCloneMoreGearSmoke.armor(r,p,30,new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Affection());
            Rat charmed=ShadowCloneGearSmoke.target(r,p);
            ShadowCloneMoreGearSmoke.blade(r,h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Eldritch());
            Rat primary=ShadowCloneGearSmoke.target(r,h),afraid=witness(r,h,primary);
            int pos=afraid.pos;ShadowCloneSmoke.command(r,h,primary.pos);
            boolean terror=false;
            for(int n=0;n<500&&!terror;n++){
                Actor due=r.driver.due();CoopWandAreaSmoke.next(r);
                if(afraid.buff(Terror.class)!=null){
                    check(due==ally(h)&&afraid.buff(Terror.class).object==ally(h).id()
                            &&primary.buff(Terror.class)==null&&p.buff(Vertigo.class)==null&&h.buff(Vertigo.class)==null
                            &&afraid.pos==pos,"original native Eldritch fear identifies real attacking summon, skips primary and both allies");
                    terror=true;
                }
            }
            check(terror,"actual witnessed clone attack applied Eldritch");
            // Another actual hostile attack against the physical other clone
            // supplies the copied Charm, without advancing the witness clock.
            int adjacent=-1;
            for(int d:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int cell=ally(p).pos+d;
                if(r.floor.adjacent(ally(p).pos,cell)&&InstructionTool.safeDroneCell(r.floor,cell)){adjacent=cell;break;}
            }
            check(adjacent>=0,"native physical clone charm attacker geometry");charmed.pos=adjacent;r.party.refreshVision();
            for(int i=0;i<60&&charmed.buff(Charm.class)==null;i++)
                charmed.attack(ally(p),1f,0f,1000f,DamageTag.PHYSICAL);
            check(charmed.buff(Charm.class)!=null&&charmed.isCharmedBy(ally(p))&&!charmed.isCharmedBy(h)&&!charmed.isCharmedBy(p),
                    "original Affection charm targets actual defending clone, not either player");
            v.put("primary",primary.id());v.put("afraid",afraid.id());v.put("terror",afraid.buff(Terror.class).id());v.put("terrorTime",ShadowCloneSmoke.time(afraid.buff(Terror.class)));
            v.put("charmed",charmed.id());v.put("charm",charmed.buff(Charm.class).id());v.put("charmTime",ShadowCloneSmoke.time(charmed.buff(Charm.class)));
        }
        static void write(CoopGeneratedRun r,int seat,String path,boolean controls)throws Exception{
            ShadowCloneGearSmoke.configure(r,seat,false);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Bundle v=new Bundle();
            if(controls)control(r,h,p,v);
            else{
                int center=h.pos+2;blooming(r,h,p);elastic(r,h,p,center);potential(r,p,h);
                Rat bleeding=vorpal(r,h),corroding=corrosion(r,h);
                Bleeding bleed=bleeding.buff(Bleeding.class);Corrosion rust=corroding.buff(Corrosion.class);
                check(bleed!=null&&bleed.responsibleChar(bleeding)==h&&rust!=null&&rust.responsibleChar(corroding)==h,
                        "two actual ongoing delayed native weapon effects");
                v.put("bleeding",bleeding.id());v.put("bleed",bleed.id());v.put("bleedTime",ShadowCloneSmoke.time(bleed));v.put("bleedLevel",bleed.level());
                v.put("corroding",corroding.id());v.put("corrosion",rust.id());v.put("corrosionTime",ShadowCloneSmoke.time(rust));v.put("corrosionDamage",rust.nextTurnDamage()[0].damage());
            }
            Bundle root=r.checkpoint();root.put("third_clone_verify",v);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
            System.out.println("PASS native copied "+(controls?"Eldritch and Affection":"Blooming, Elastic, Potential, Vorpal and Corrosion")+" physical actor effects seat="+seat);
        }
        static void read(int seat,String path,boolean controls)throws Exception{
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                Bundle root=store.read(),v=root.getBundle("third_clone_verify");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    if(controls){
                        Rat afraid=(Rat)Actor.findById(v.getInt("afraid")),charmed=(Rat)Actor.findById(v.getInt("charmed"));
                        Terror terror=afraid.buff(Terror.class);Charm charm=charmed.buff(Charm.class);
                        check(terror!=null&&terror.id()==v.getInt("terror")&&terror.object==ally(h).id()
                                &&charm!=null&&charm.id()==v.getInt("charm")&&charmed.isCharmedBy(ally(p))&&!charmed.isCharmedBy(p),
                                "fresh JVM exact native control targets, not process primary");
                        ShadowCloneSmoke.near(ShadowCloneSmoke.time(terror),v.getFloat("terrorTime"),"saved terror time");
                        ShadowCloneSmoke.near(ShadowCloneSmoke.time(charm),v.getFloat("charmTime"),"saved charm time");
                        // Original finite native actor expiry. Don't reroll or
                        // renew control while testing expiry.
                        Rat primary=(Rat)Actor.findById(v.getInt("primary"));if(primary!=null)remove(r,primary);
                        ShadowCloneSmoke.command(r,h,h.pos);
                        ShadowCloneSmoke.command(r,p,p.pos);
                        // Remove physical weapons to avoid a re-proc on the same host.
                        ShadowCloneMoreGearSmoke.blade(r,h,null);
                        ShadowCloneMoreGearSmoke.armor(r,p,12,null);
                        for(int n=0;n<500&&(afraid.buff(Terror.class)!=null||charmed.buff(Charm.class)!=null);n++)CoopWandAreaSmoke.next(r);
                        check(afraid.buff(Terror.class)==null&&charmed.buff(Charm.class)==null,"actual stored control actors expired normally");
                    }else{
                        Rat bleeding=(Rat)Actor.findById(v.getInt("bleeding")),corroding=(Rat)Actor.findById(v.getInt("corroding"));
                        Bleeding bleed=bleeding.buff(Bleeding.class);Corrosion rust=corroding.buff(Corrosion.class);
                        check(bleed!=null&&bleed.id()==v.getInt("bleed")&&bleed.responsibleChar(bleeding)==h
                                &&rust!=null&&rust.id()==v.getInt("corrosion")&&rust.responsibleChar(corroding)==h,
                                "fresh JVM actual copied bleed/corrosion attribution");
                        ShadowCloneSmoke.near(bleed.level(),v.getFloat("bleedLevel"),"saved bleed strength");
                        ShadowCloneSmoke.near(ShadowCloneSmoke.time(bleed),v.getFloat("bleedTime"),"saved bleed time");
                        ShadowCloneSmoke.near(ShadowCloneSmoke.time(rust),v.getFloat("corrosionTime"),"saved corrosion time");
                        ShadowCloneSmoke.near(rust.nextTurnDamage()[0].damage(),v.getFloat("corrosionDamage"),"saved corrosion strength");
                        boolean b=false,c=false;
                        for(int i=0;i<500&&(!b||!c);i++){
                            Actor due=r.driver.due();int hp1=bleeding.HP,hp2=corroding.HP;
                            long dealt=r.party.combatStats().run(seat).dealt,peer=r.party.combatStats().run(1-seat).dealt;
                            CoopWandAreaSmoke.next(r);
                            if(due==bleed){
                                check(bleeding.HP<hp1&&r.party.combatStats().run(seat).dealt==dealt+hp1-bleeding.HP
                                        &&r.party.combatStats().run(1-seat).dealt==peer,"continued native copied bleed credits owner");
                                b=true;
                            }
                            if(due==rust){
                                check(corroding.HP<hp2&&r.party.combatStats().run(seat).dealt==dealt+hp2-corroding.HP
                                        &&r.party.combatStats().run(1-seat).dealt==peer,"continued native copied corrosion credits owner");
                                c=true;
                            }
                        }
                        check(b&&c,"real persisted delayed damage actors ticked");
                    }
                    System.out.println("PASS fresh JVM original copied "+(controls?"control actors":"bleed/corrosion actors")+" exact identity and deadlines seat="+seat);
                }
            }
        }
        public static int networkFixture(CoopGeneratedRun r,int seat){
            ShadowCloneGearSmoke.configure(r,seat,false);
            Hero h=r.party.heroes()[seat];ShadowCloneMoreGearSmoke.blade(r,h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.CorrosionEnchanted());
            return ShadowCloneGearSmoke.target(r,h).pos;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean controls="control".equals(args[3]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-third-procs-"),"0.3.2fix1",1006);
            if("read".equals(args[1]))read(seat,args[2],controls);
            else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){write(r,seat,args[2],controls);}
        }
    }

    /** Ordinary physical weapons and remaining deterministic positive enchant procs. */
    public static final class ShadowCloneOrdinaryGearSmoke {
        static com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly copy(Hero h){
            return ShadowCloneSmoke.clone(h);
        }
        static com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon weapon(CoopGeneratedRun r,Hero h,com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon item,
                         int tierLevel,com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment effect){
            item.level(tierLevel);item.enchant(effect);item.identify();
            check(item.collect(h.belongings.backpack),"actual ordinary native blade in own pack");
            act(r,h,Kind.EQUIP_ITEM,handle(r,h,item),CoopEquipment.PRIMARY,true);
            check(h.belongings.weapon()==item,"actual exact ordinary weapon equipped");
            return item;
        }
        static void ownerRng(Hero h,com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon weapon){
            int strength=h.STR()-weapon.STRReq();
            check(strength>3,"fixture actual excess strength interval");
            for(long seed=21;seed<41;seed++){
                int expected,actual;
                com.watabou.utils.Random.pushGenerator(seed);
                try{expected=Hero.heroDamageIntRange(h,0,strength);}finally{com.watabou.utils.Random.popGenerator();}
                com.watabou.utils.Random.pushGenerator(seed);
                try{actual=weapon.excessStrengthDamage(h);}finally{com.watabou.utils.Random.popGenerator();}
                check(actual==expected,"actual owner's excess strength RNG, not process primary");
            }
        }
        static void equipment(CoopGeneratedRun r,Hero h,Hero p){
            h.STR=30;p.STR=30;
            com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ThirteenLeafClover clover=new com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ThirteenLeafClover();
            clover.level(3);clover.identify();
            check(clover.collect(h.belongings.backpack)&&com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ThirteenLeafClover.alterHeroDamageChance(h)==1f
                    &&com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ThirteenLeafClover.alterHeroDamageChance(p)==0f,
                    "actual separate owner-only native damage distribution");
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon[] weapons={
                new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword(),
                new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Longsword(),
                new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword(),
                new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Spear(),
                new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Quarterstaff(),
                new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Mace(),
                new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HandAxe(),
                new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BattleAxe()
            };
            Class<com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking.BlockBuff> block=
                    com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking.BlockBuff.class;
            for(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon blade:weapons){
                weapon(r,h,blade,12,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking());
                ownerRng(h,blade);ownerRng(p,(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon)p.belongings.weapon());
                ShadowCloneGearSmoke.formula(h,p);
                Rat rat=ShadowCloneGearSmoke.target(r,h);Buff.detach(copy(h),block);
                ShadowCloneGearSmoke.strike(r,h,rat,block,true);
                check(copy(h).buff(block)!=null&&h.buff(block)==null&&p.buff(block)==null,"native ordinary weapon proc copied onto physical clone");
                ShadowCloneThirdGearSmoke.remove(r,rat);
            }
            Armor[] armors={new ClothArmor(),new LeatherArmor(),new MailArmor(),new ScaleArmor(),new PlateArmor()};
            for(int i=0;i<armors.length;i++){
                Armor source=armors[i];source.level(12);source.inscribe(new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Thorns());source.identify();
                check(source.collect(p.belongings.backpack),"actual ordinary armor");
                ClassArmor actual=(ClassArmor)p.belongings.armor;
                act(r,p,Kind.TRANSFER_CLASS_ARMOR,handle(r,p,source),handle(r,p,actual),true);
                check(p.belongings.armor==actual&&actual.tier==i+1&&actual.trueLevel()==12&&actual.glyph==source.glyph,"actual native armor tier transfer into same crown object");
                ShadowCloneGearSmoke.formula(h,p);
                Rat enemy=ShadowCloneGearSmoke.target(r,p);
                for(int n=0;n<50&&enemy.buff(Bleeding.class)==null;n++)
                    enemy.attack(copy(p),1f,0f,1000f,DamageTag.PHYSICAL);
                check(enemy.buff(Bleeding.class)!=null&&enemy.buff(Bleeding.class).responsibleChar(enemy)==p&&copy(p).isAlive(),
                        "actual native armor tier's copied glyph and defense tested");
                ShadowCloneThirdGearSmoke.remove(r,enemy);
            }
        }
        static Rat[] pair(CoopGeneratedRun r,Hero h,Hero p,int center){
            CoopFirstShopSmoke.untilDue(r,h);
            int w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,center-2);CoopFirstShopSmoke.moveFixture(r,p,center+w);
            copy(h).pos=center-1;copy(p).pos=center+3+3*w;r.party.refreshVision();
            check(r.floor.passable[copy(p).pos]&&Actor.findChar(center)==null&&Actor.findChar(center+1)==null,"native pair geometry");
            Rat first=CoopWandAreaSmoke.rat(r,center,5000,5000),second=CoopWandAreaSmoke.rat(r,center+1,5000,5000);
            Actor.rebaseCoopActor(first,250f);Actor.rebaseCoopActor(second,250f);r.party.refreshVision();
            return new Rat[]{first,second};
        }
        static void area(CoopGeneratedRun r,Hero h,Hero p,int center,boolean shock){
            weapon(r,h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Spear(),30,shock?
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking():
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Sweeping());
            Rat[] pair=pair(r,h,p,center);ShadowCloneSmoke.command(r,h,pair[0].pos);
            int seat=r.party.slotOf(h);boolean proc=false;
            int ownHP=h.HP,peerHP=p.HP;
            for(int n=0;n<500&&!proc;n++){
                Actor due=r.driver.due();int a=pair[0].HP,b=pair[1].HP;
                long before=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
                CoopWandAreaSmoke.next(r);
                if(due==copy(h)&&pair[1].HP<b){
                    check(pair[0].HP<a&&r.party.combatStats().run(seat).dealt==before+a+b-pair[0].HP-pair[1].HP
                            &&r.party.combatStats().run(1-seat).dealt==other&&h.HP==ownHP&&p.HP==peerHP,
                            "actual copied native area hit credits primary and splash to same real owner without friendly collateral");
                    proc=true;
                }
            }
            check(proc,"native copied "+(shock?"Shocking":"Sweeping")+" actual secondary damage");
            ShadowCloneThirdGearSmoke.remove(r,pair[0]);ShadowCloneThirdGearSmoke.remove(r,pair[1]);
        }
        static void projecting(CoopGeneratedRun r,Hero h,Hero p,int center){
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon wep=weapon(r,h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Spear(),30,
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting());
            Rat[] pair=pair(r,h,p,center);ShadowCloneThirdGearSmoke.remove(r,pair[0]);
            Rat distant=pair[1];
            check(wep.reachFactor(h)>wep.RCH&&h.canAttack(distant)&&r.floor.distance(copy(h).pos,distant.pos)==2,
                    "original Projecting increases the actual hero weapon's range");
            ShadowCloneSmoke.command(r,h,distant.pos);boolean moved=false,hit=false;
            for(int n=0;n<200&&!hit;n++){
                Actor due=r.driver.due();int before=distant.HP,from=copy(h).pos;
                CoopWandAreaSmoke.next(r);
                if(due==copy(h)){
                    if(copy(h).pos!=from&&distant.HP==before)moved=true;
                    if(distant.HP<before){
                        check(moved&&r.floor.adjacent(copy(h).pos,distant.pos),"original clone only copies Projecting on-hit no-op, not weapon reach");
                        hit=true;
                    }
                }
            }
            check(hit,"actual native copied Projecting attack after moving adjacent");ShadowCloneThirdGearSmoke.remove(r,distant);
        }
        static int heapSize(CoopGeneratedRun r,int cell){
            com.shatteredpixel.shatteredpixeldungeon.items.Heap heap=r.floor.heaps.get(cell);
            return heap==null?0:heap.items.size();
        }
        static void lucky(CoopGeneratedRun r,Hero h){
            weapon(r,h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword(),30,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Lucky());
            boolean drop=false;
            for(int attempt=0;attempt<14&&!drop;attempt++){
                Rat rat=ShadowCloneGearSmoke.target(r,h);rat.HP=1;rat.maxLvl=Hero.MAX_LEVEL;
                int cell=rat.pos,before=heapSize(r,cell);ShadowCloneSmoke.command(r,h,cell);
                for(int n=0;n<150&&rat.isAlive();n++){
                    Actor due=r.driver.due();CoopWandAreaSmoke.next(r);
                    if(!rat.isAlive()){
                        check(due==copy(h),"actual lucky clone killed hostile");
                        int count=heapSize(r,cell)-before;check(count>=0&&count<=1,"native Lucky doesn't duplicate shared loot");
                        drop=count==1;
                    }
                }
                check(!rat.isAlive(),"actual normal lethal hit");
            }
            check(drop,"native actual Lucky proc created a shared consumable");
        }
        static Rat corrupt(CoopGeneratedRun r,Hero h){
            weapon(r,h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Longsword(),30,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Corrupting());
            for(int attempt=0;attempt<10;attempt++){
                Rat rat=ShadowCloneGearSmoke.target(r,h);rat.HP=1;int id=rat.id();
                ShadowCloneSmoke.command(r,h,rat.pos);
                for(int n=0;n<150&&rat.isAlive()&&rat.alignment!=Char.Alignment.ALLY;n++){
                    Actor due=r.driver.due();CoopWandAreaSmoke.next(r);
                    if(rat.alignment==Char.Alignment.ALLY){
                        check(due==copy(h)&&rat.id()==id&&rat.isAlive()&&rat.HP==rat.HT
                                &&rat.buff(Corruption.class)!=null&&CoopParty.summonOwner(rat)==h,
                                "original Corrupting lethal settlement transforms same native mob and binds actual clone owner");
                        return rat;
                    }
                }
                check(!rat.isAlive(),"native lethal nonproc");
            }
            throw new AssertionError("native copied Corrupting never converted");
        }
        static com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon crystal(CoopGeneratedRun r,Hero h,Hero p){
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon blade=weapon(r,h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword(),30,
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal());
            blade.setCrystalDurability(55f);
            Rat rat=ShadowCloneGearSmoke.target(r,h);ShadowCloneSmoke.command(r,h,rat.pos);
            int seat=r.party.slotOf(h);boolean hit=false;
            for(int n=0;n<300&&!hit;n++){
                Actor due=r.driver.due();int hp=rat.HP;float before=blade.crystalDurability();
                long dealt=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
                CoopWandAreaSmoke.next(r);
                if(due==copy(h)&&rat.HP<hp){
                    check(r.party.combatStats().run(seat).dealt==dealt+hp-rat.HP&&r.party.combatStats().run(1-seat).dealt==other
                                &&blade.crystalDurability()==before,
                            "actual Crystal magic subhit and physical hit both attributed, original copied proc does not wear real weapon");
                    hit=true;
                }
            }
            check(hit,"actual copied native Crystal strike");
            // Same physical clone, same native target and seeded native hit:
            // MagicImmune removes the extra magical damage only. This proves
            // the owner statistic actually included Crystal, not just melee.
            int oldHP=rat.HP,normal,immune;float unchanged=blade.crystalDurability();
            com.watabou.utils.Random.pushGenerator(7319L);
            try{check(copy(h).attack(rat,1f,0f,1000f,DamageTag.PHYSICAL),"native copied Crystal fixture hit");}
            finally{com.watabou.utils.Random.popGenerator();}
            normal=oldHP-rat.HP;rat.HP=oldHP;
            Buff.affect(rat,MagicImmune.class,20f);
            com.watabou.utils.Random.pushGenerator(7319L);
            try{check(copy(h).attack(rat,1f,0f,1000f,DamageTag.PHYSICAL),"native copied physical hit against MagicImmune");}
            finally{com.watabou.utils.Random.popGenerator();}
            immune=oldHP-rat.HP;
            check(normal>immune&&immune>0&&blade.crystalDurability()==unchanged,"actual additional Crystal magic proven against same native physical hit; no copied wear");
            ShadowCloneThirdGearSmoke.remove(r,rat);
            // Input accepted is not synonymous with a landed attack.
            // Reproduce the real native miss (base RNG state 0) that used
            // to make this test intermittent, then independently commit
            // the actual native hit (base RNG state 15220678820816).
            // Both states are fixed before the authority action, never
            // redrawn until a result happens. Native wear belongs only to
            // a landed attack of the exact physical wielder's weapon.
            ownerCrystalAttack(r,h,blade,0L,false);
            ownerCrystalAttack(r,h,blade,15220678820816L,true);
            return blade;
        }
        static void ownerCrystalAttack(CoopGeneratedRun r,Hero h,
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon blade,long state,boolean landed){
            CoopFirstShopSmoke.untilDue(r,h);
            int seat=r.party.slotOf(h),cell=ShadowCloneSmoke.safeCell(r,h,1,1);
            Rat enemy=CoopWandAreaSmoke.rat(r,cell,5000,5000);
            Actor.rebaseCoopActor(enemy,250f);r.party.refreshVision();
            check(r.driver.due()==h&&h.belongings.weapon()==blade&&blade.crystalDurability()>0f,
                    "actual due owner and same unexhausted physical Crystal weapon");
            float before=blade.crystalDurability();int hp=enemy.HP;
            long own=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            com.watabou.utils.Random.restoreCoopBase(state);
            act(r,h,Kind.ATTACK,enemy.id(),0,true);
            if(landed){
                check(enemy.HP<hp&&blade.crystalDurability()<before
                        &&r.party.combatStats().run(seat).dealt-own==hp-enemy.HP,
                        "actual owner native Crystal landed hit consumes original wear and credits actual damage");
            }else{
                check(enemy.HP==hp&&blade.crystalDurability()==before&&r.party.combatStats().run(seat).dealt==own,
                        "actual owner native Crystal miss spends time but neither wear nor damage");
            }
            check(r.party.combatStats().run(1-seat).dealt==other,
                    "actual owner native Crystal attack never borrows peer attribution");
            System.out.println("PASS exact original Crystal "+(landed?"landed hit":"miss")
                    +" seat="+seat+" base RNG state="+state+" target HP="+hp+"->"+enemy.HP
                    +" physical weapon durability="+before+"->"+blade.crystalDurability());
            ShadowCloneThirdGearSmoke.remove(r,enemy);
        }
        static void write(CoopGeneratedRun r,int seat,String path,boolean gear)throws Exception{
            ShadowCloneGearSmoke.configure(r,seat,false);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int center=h.pos+2;
            Bundle v=new Bundle();
            if(gear){
                equipment(r,h,p);
                v.put("copyWeapon",h.belongings.weapon().getClass().getName());v.put("armorTier",p.belongings.armor.tier);
            }else{
                area(r,h,p,center,true);area(r,h,p,center,false);projecting(r,h,p,center);lucky(r,h);
                Rat ally=corrupt(r,h);
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon blade=crystal(r,h,p);
                check(CoopParty.summonOwner(ally)==h&&ally.isAlive(),"native converted ally survives subsequent exact gear changes");
                v.put("converted",ally.id());v.put("corruption",ally.buff(Corruption.class).id());v.put("corruptionTime",ShadowCloneSmoke.time(ally.buff(Corruption.class)));
                v.put("wear",blade.crystalDurability());
            }
            Bundle root=r.checkpoint();root.put("ordinary_clone_verify",v);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
            System.out.println("PASS native copied "+(gear?"8 ordinary real melee weapons and all 5 real armor tiers":"Shocking/Sweeping/Projecting/Lucky/Corrupting/Crystal")+" seat="+seat);
        }
        static void read(int seat,String path,boolean gear)throws Exception{
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                Bundle root=store.read(),v=root.getBundle("ordinary_clone_verify");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    if(gear){
                        check(h.belongings.weapon().getClass().getName().equals(v.getString("copyWeapon"))
                                &&p.belongings.armor.tier==v.getInt("armorTier"),"fresh JVM actual ordinary native weapon and armor tier");
                        ownerRng(h,(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon)h.belongings.weapon());
                        ShadowCloneGearSmoke.formula(h,p);
                        Rat enemy=ShadowCloneGearSmoke.target(r,h);
                        Buff.detach(copy(h),com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking.BlockBuff.class);
                        ShadowCloneGearSmoke.strike(r,h,enemy,com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking.BlockBuff.class,true);
                    }else{
                        Rat ally=(Rat)Actor.findById(v.getInt("converted"));Corruption corruption=ally.buff(Corruption.class);
                        check(corruption!=null&&corruption.id()==v.getInt("corruption")&&CoopParty.summonOwner(ally)==h,"fresh JVM actual converted summon owner and actor");
                        ShadowCloneSmoke.near(ShadowCloneSmoke.time(corruption),v.getFloat("corruptionTime"),"saved corruption deadline");
                        com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon blade=(com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon)h.belongings.weapon();
                        ShadowCloneSmoke.near(blade.crystalDurability(),v.getFloat("wear"),"same physical weapon crystal durability");
                        int hp=ally.HP;boolean tick=false;
                        for(int n=0;n<200&&!tick;n++){
                            Actor due=r.driver.due();int before=ally.HP;CoopWandAreaSmoke.next(r);
                            if(due==corruption){check(ally.HP<before,"real original converted ally's corruption decay");tick=true;}
                        }
                        check(tick&&ally.HP<hp,"converted native actor resumes decay");
                    }
                    System.out.println("PASS fresh JVM native copied "+(gear?"ordinary equipment and continued actual strike":"Corruption actor ownership/decay and actual Crystal wear")+" seat="+seat);
                }
            }
        }
        public static int[] networkFixture(CoopGeneratedRun r,int seat){
            ShadowCloneGearSmoke.configure(r,seat,false);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int c=h.pos+2;
            weapon(r,h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Spear(),30,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking());
            Rat[] pair=pair(r,h,p,c);return new int[]{pair[0].pos,pair[1].pos};
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean gear="gear".equals(args[3]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-ordinary-"),"0.3.2fix1",1006);
            if("read".equals(args[1]))read(seat,args[2],gear);
            else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){write(r,seat,args[2],gear);}
        }
    }

    /** Original random enchant dispatch and remaining passive positive glyphs. */
    public static final class ShadowClonePositiveFinishSmoke {
        static final int WATER=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER;
        static final int GRASS=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.HIGH_GRASS;
        static final int EMPTY=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY;
        static final Class<com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Flow.FlowTracker> FLOW=
                com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Flow.FlowTracker.class;
        static com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly copy(Hero h){
            return ShadowCloneSmoke.clone(h);
        }
        static int adjacent(CoopGeneratedRun r,Char actor){
            for(int d:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int c=actor.pos+d;
                if(r.floor.adjacent(actor.pos,c)&&InstructionTool.safeDroneCell(r.floor,c))return c;
            }
            throw new AssertionError("native actor adjacent cell fixture");
        }
        static void passive(CoopGeneratedRun r,Hero h,Hero p,Bundle v){
            p.STR=30;
            ShadowCloneMoreGearSmoke.armor(r,p,12,null);
            CoopFirstShopSmoke.untilDue(r,p);copy(p).pos=adjacent(r,p);r.party.refreshVision();
            float heroStealth=p.stealth(),cloneStealth=copy(p).stealth(),heroSpeed=p.speed(),cloneSpeed=copy(p).speed();
            ShadowCloneMoreGearSmoke.armor(r,p,12,new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Obfuscation());
            int lvl=p.belongings.armor.buffedLvl();
            ShadowCloneSmoke.near(p.stealth(),heroStealth+1+lvl/3f,"actual original personal Obfuscation stealth");
            ShadowCloneSmoke.near(copy(p).stealth(),cloneStealth,"original copied Obfuscation proc is no-op, clone has no worn glyph");
            check(copy(p).glyphLevel(com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Obfuscation.class)<0,"no fabricated copied passive glyph");
            ShadowCloneMoreGearSmoke.armor(r,p,12,new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Swiftness());
            float noEnemyBoost=1.2f+.04f*p.belongings.armor.buffedLvl();
            ShadowCloneSmoke.near(p.speed(),heroSpeed*noEnemyBoost,"native actual Swiftness once for either hero seat");
            // Physical clone speed must be measured in the same following
            // geometry, not accidentally doubled by its own catch-up rule.
            CoopFirstShopSmoke.untilDue(r,p);copy(p).pos=adjacent(r,p);r.party.refreshVision();
            ShadowCloneSmoke.near(copy(p).speed(),cloneSpeed,"copied passive Swiftness no owner armor movement on clone");
            Rat near=CoopWandAreaSmoke.rat(r,adjacent(r,p),5000,5000);Actor.rebaseCoopActor(near,250f);
            ShadowCloneSmoke.near(p.speed(),heroSpeed,"native Swiftness disables near real hostile");
            ShadowCloneThirdGearSmoke.remove(r,near);

            ShadowCloneMoreGearSmoke.armor(r,p,12,new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Flow());
            CoopFirstShopSmoke.untilDue(r,p);
            int wetFrom=p.pos,wetTo=adjacent(r,p);
            ShadowCloneThirdGearSmoke.terrain(wetFrom,WATER);ShadowCloneThirdGearSmoke.terrain(wetTo,WATER);
            r.party.refreshVision();
            ShadowCloneSmoke.near(p.speed(),heroSpeed*2f,"native actual Flow speed exactly doubled, never squared on seat one");
            act(r,p,Kind.CELL,wetTo,0,true);
            check(p.pos==wetTo&&p.buff(FLOW)!=null&&h.buff(FLOW)==null&&copy(p).buff(FLOW)==null,"real native water step grants only personal Flow tracker");
            check(copy(p).glyphLevel(com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Flow.class)<0,"clone has no copied passive Flow level");
            int dry=adjacent(r,p);ShadowCloneThirdGearSmoke.terrain(dry,EMPTY);
            act(r,p,Kind.CELL,dry,0,true);
            ShadowCloneSmoke.near(p.speed(),heroSpeed*2f,"original Flow aftereffect continues on dry cell");
            ShadowCloneThirdGearSmoke.terrain(wetFrom,EMPTY);ShadowCloneThirdGearSmoke.terrain(wetTo,EMPTY);r.party.refreshVision();

            ShadowCloneMoreGearSmoke.armor(r,p,12,new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Camouflage());
            CoopFirstShopSmoke.untilDue(r,p);int grass=adjacent(r,p);
            ShadowCloneThirdGearSmoke.terrain(grass,GRASS);r.party.refreshVision();
            act(r,p,Kind.CELL,grass,0,true);
            check(p.pos==grass&&p.invisible>0&&p.buff(Invisibility.class)!=null&&h.invisible==0,"native physical owner grass step grants personal Camouflage");
            int cloneGrass=adjacent(r,copy(p));ShadowCloneThirdGearSmoke.terrain(cloneGrass,GRASS);r.party.refreshVision();
            copy(p).move(cloneGrass);r.party.refreshVision();
            check(copy(p).pos==cloneGrass&&copy(p).invisible==0&&copy(p).buff(Invisibility.class)==null,
                    "native physical clone grass step does not gain unowned passive Camouflage");

            ShadowCloneMoreGearSmoke.armor(r,p,12,new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic());
            int magic=45,heroHP=p.HP,copyHP=copy(p).HP,peerHP=h.HP;
            p.damage(magic,com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile.class,DamageTag.MAGICAL);
            copy(p).damage(magic,com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile.class,DamageTag.MAGICAL);
            check(heroHP-p.HP<magic&&copyHP-copy(p).HP==magic&&h.HP==peerHP&&copy(p).isAlive()
                    &&copy(p).glyphLevel(com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.class)<0,
                    "native magic mitigation applies only where original worn glyph exists, not physical copied on-hit armor");
            Invisibility invisible=p.buff(Invisibility.class);
            check(invisible!=null&&p.invisible>0,"actual remaining personal Camouflage actor");
            v.put("invisibility",invisible.id());v.put("invisibilityTime",ShadowCloneSmoke.time(invisible));
        }
        static void checkRandomPool()throws Exception{
            java.lang.reflect.Field f=com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Unstable.class.getDeclaredField("randomEnchants");
            f.setAccessible(true);Class<?>[] actual=(Class<?>[])f.get(null);
            String[] original={"Blazing","Blocking","Blooming","Chilling","Kinetic","Corrupting","Elastic","Grim","Lucky","Shocking","Vampiric","Sweeping","Venomous","Vorpal","Eldritch","Crystal"};
            check(actual.length==original.length,"original full Unstable native random pool not pruned");
            for(int i=0;i<actual.length;i++)check(actual[i].getSimpleName().equals(original[i]),"original random dispatch class "+i);
        }
        static int seen(Rat target,Hero owner){
            int mask=0;
            Poison poison=target.buff(Poison.class);
            if(poison!=null){check(poison.responsibleChar(target)==owner,"actual random Venomous source");mask|=1;}
            Burning burning=target.buff(Burning.class);
            if(burning!=null){check(burning.responsibleChar(target)==owner,"actual random Blazing source");mask|=2;}
            Bleeding bleeding=target.buff(Bleeding.class);
            if(bleeding!=null){check(bleeding.responsibleChar(target)==owner,"actual random Vorpal source");mask|=4;}
            if(target.buff(Chill.class)!=null)mask|=8;
            if(copy(owner).buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking.BlockBuff.class)!=null)mask|=16;
            return mask;
        }
        static Buff dot(Rat target){
            if(target.buff(Poison.class)!=null)return target.buff(Poison.class);
            if(target.buff(Burning.class)!=null)return target.buff(Burning.class);
            return target.buff(Bleeding.class);
        }
        static Rat unstable(CoopGeneratedRun r,Hero h,Bundle v)throws Exception{
            checkRandomPool();
            ShadowCloneMoreGearSmoke.kinetic(r,h);
            Buff stored=copy(h).buff(ShadowCloneMoreGearSmoke.KINETIC);
            check(stored!=null,"native saved overkill bonus before random weapon swap");
            ShadowCloneOrdinaryGearSmoke.weapon(r,h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword(),30,
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Unstable());
            Rat rat=ShadowCloneGearSmoke.target(r,h);rat.HP=rat.HT=50000;
            Actor.rebaseCoopActor(rat,600f);ShadowCloneSmoke.command(r,h,rat.pos);
            check(copy(h).buff(ShadowCloneMoreGearSmoke.KINETIC)==stored,"real conserved native state survives physical equipment swap until actual attack");
            int effects=0,seat=r.party.slotOf(h);boolean spent=false;
            for(int i=0;i<2000&&(!spent||Integer.bitCount(effects)<2||dot(rat)==null);i++){
                Actor due=r.driver.due();int hp=rat.HP;
                long dealt=r.party.combatStats().run(seat).dealt,peer=r.party.combatStats().run(1-seat).dealt;
                CoopWandAreaSmoke.next(r);
                if(due==copy(h)){
                    // Blooming and Elastic still go through the same actual
                    // pool. Preserve every native result; observed status can
                    // be produced only by the unchanged random dispatcher.
                    check(r.party.combatStats().run(seat).dealt==dealt+hp-rat.HP&&r.party.combatStats().run(1-seat).dealt==peer,
                            "actual random native copy damage has exact owner");
                    int e=seen(rat,h);effects|=e;
                    if(copy(h).buff(ShadowCloneMoreGearSmoke.KINETIC)!=stored)spent=true;
                }
            }
            Buff effect=dot(rat);
            check(spent&&Integer.bitCount(effects)>=2&&effect!=null&&rat.isAlive(),"real unchanged Unstable dispatch, actual conserved damage consumption and varied delayed status");
            v.put("enemy",rat.id());v.put("dot",effect.id());v.put("dotTime",ShadowCloneSmoke.time(effect));
            v.put("observed",effects);
            return rat;
        }
        static void write(CoopGeneratedRun r,int seat,String path,boolean glyphs)throws Exception{
            ShadowCloneGearSmoke.configure(r,seat,false);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Bundle v=new Bundle();if(glyphs)passive(r,h,p,v);else unstable(r,h,v);
            Bundle root=r.checkpoint();root.put("positive_clone_verify",v);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
            System.out.println("PASS native copied "+(glyphs?"five passive positive glyphs and actual hero speed/steps":"full Unstable random dispatch and real copied status")+" seat="+seat);
        }
        static void read(int seat,String path,boolean glyphs)throws Exception{
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                Bundle root=store.read(),v=root.getBundle("positive_clone_verify");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    if(glyphs){
                        Buff invisible=p.buff(Invisibility.class);
                        check(invisible!=null&&invisible.id()==v.getInt("invisibility")&&p.invisible>0&&h.invisible==0&&copy(p).invisible==0,
                                "fresh JVM original personal Camouflage only, native physical clone unaffected");
                        ShadowCloneSmoke.near(ShadowCloneSmoke.time(invisible),v.getFloat("invisibilityTime"),"saved personal Invisibility deadline");
                        check(p.glyphLevel(com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.class)>=0
                                &&copy(p).glyphLevel(com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.class)<0,
                                "exact current genuine worn glyph after fresh JVM");
                    }else{
                        Rat enemy=(Rat)Actor.findById(v.getInt("enemy"));Buff effect=(Buff)Actor.findById(v.getInt("dot"));
                        check(effect!=null&&effect.target==enemy&&((Char.DeathAttribution)effect).responsibleChar(enemy)==h
                                &&h.belongings.weapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword
                                &&((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon)h.belongings.weapon()).enchantment instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Unstable,
                                "fresh JVM actual random copied native source and equipped dispatcher");
                        ShadowCloneSmoke.near(ShadowCloneSmoke.time(effect),v.getFloat("dotTime"),"stored random copied effect deadline");
                        boolean tick=false;
                        for(int i=0;i<500&&!tick;i++){
                            Actor due=r.driver.due();int hp=enemy.HP;long dealt=r.party.combatStats().run(seat).dealt,peer=r.party.combatStats().run(1-seat).dealt;
                            CoopWandAreaSmoke.next(r);
                            if(due==effect){
                                check(enemy.HP<hp&&r.party.combatStats().run(seat).dealt==dealt+hp-enemy.HP&&r.party.combatStats().run(1-seat).dealt==peer,
                                        "continued native random delayed effect real owner damage after restore");
                                tick=true;
                            }
                        }
                        check(tick,"actual restored random proc ticked");
                    }
                    System.out.println("PASS fresh JVM native copied "+(glyphs?"passive actual glyph and personal invisibility":"Unstable and random delayed actor continuation")+" seat="+seat);
                }
            }
        }
        public static int[] networkFixture(CoopGeneratedRun r,int seat){
            ShadowCloneGearSmoke.configure(r,seat,false);
            Hero h=r.party.heroes()[seat];
            ShadowCloneOrdinaryGearSmoke.weapon(r,h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword(),30,
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Unstable());
            Rat enemy=ShadowCloneGearSmoke.target(r,h);enemy.HP=enemy.HT=50000;Actor.rebaseCoopActor(enemy,600f);return new int[]{enemy.pos,enemy.id()};
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean glyphs="glyph".equals(args[3]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-positive-"),"0.3.2fix1",1006);
            if("read".equals(args[1]))read(seat,args[2],glyphs);
            else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){write(r,seat,args[2],glyphs);}
        }
    }

    /** Original curse procs retain the real physical attacker/defender. */
    public static final class ShadowCloneCurseSmoke {
        static final Class<com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wayward.WaywardBuff> WAYWARD=
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wayward.WaywardBuff.class;
        static com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly copy(Hero h){
            return ShadowCloneSmoke.clone(h);
        }
        static com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon weapon(CoopGeneratedRun r,Hero h,int level,
                   com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment effect){
            return ShadowCloneOrdinaryGearSmoke.weapon(r,h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword(),level,effect);
        }
        static void direct(Char attacker,Char target){
            for(int i=0;i<20;i++)if(attacker.attack(target,1f,0f,1000f,DamageTag.PHYSICAL))return;
            throw new AssertionError("actual native hit fixture");
        }
        static int target(Mob mob){
            Bundle b=new Bundle();mob.storeInBundle(b);return b.getInt("target");
        }
        static void blade(CoopGeneratedRun r,Hero h,Hero p){
            h.STR=30;com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon sword=weapon(r,h,0,null);
            int req=sword.STRReq();h.STR-=h.STR()-req;
            float delay=h.attackDelay();
            sword=weapon(r,h,0,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Heavy());
            check(sword.STRReq()==req+2,"actual original Heavy strength penalty");
            ShadowCloneSmoke.near(h.attackDelay(),delay*1.44f,"actual Heavy personal delay, not physical clone attack delay");
            h.STR=30;
            weapon(r,h,30,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wayward());
            Rat enemy=ShadowCloneGearSmoke.target(r,h);ShadowCloneGearSmoke.strike(r,h,enemy,WAYWARD,true);
            check(copy(h).buff(WAYWARD)!=null&&h.buff(WAYWARD)==null&&p.buff(WAYWARD)==null,
                    "original Wayward personal physical clone debuff, not actual item owner's state");
            // Original clone attackSkill is not the copied weapon's accuracy.
            check(copy(h).attackSkill(enemy)==h.lvl+10,"original physical clone accuracy is unchanged by copied weapon accuracy");
            direct(copy(h),enemy);check(copy(h).buff(WAYWARD)==null,"actual next successful strike removes original Wayward");
            ShadowCloneThirdGearSmoke.remove(r,enemy);

            weapon(r,h,30,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Polarized());
            enemy=ShadowCloneGearSmoke.target(r,h);
            boolean zero=false,positive=false;
            for(int i=0;i<120&&(!zero||!positive);i++){
                int hp=enemy.HP;long dealt=r.party.combatStats().run(r.party.slotOf(h)).dealt,
                        peer=r.party.combatStats().run(r.party.slotOf(p)).dealt;
                direct(copy(h),enemy);
                int loss=hp-enemy.HP;
                if(loss==0)zero=true;else positive=true;
                check(r.party.combatStats().run(r.party.slotOf(h)).dealt==dealt+loss&&r.party.combatStats().run(r.party.slotOf(p)).dealt==peer,
                        "actual original Polarized zero or positive damage retains owner ledger");
            }
            check(zero&&positive,"both actual original random Polarized hit outcomes");
            ShadowCloneThirdGearSmoke.remove(r,enemy);

            weapon(r,h,30,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Annoying());
            enemy=ShadowCloneGearSmoke.target(r,h);
            Rat witness=CoopWandAreaSmoke.rat(r,ShadowClonePositiveFinishSmoke.adjacent(r,p),5000,5000);
            witness.state=witness.SLEEPING;Actor.rebaseCoopActor(witness,300f);
            int otherTarget=target(copy(p));int heroInvisible=h.invisible,otherInvisible=p.invisible;
            Buff.affect(h,Invisibility.class,1000f);Buff.affect(p,Invisibility.class,1000f);Buff.affect(copy(h),Invisibility.class,1000f);
            for(int i=0;i<500&&witness.state==witness.SLEEPING;i++)direct(copy(h),enemy);
            check(witness.state==witness.WANDERING&&target(witness)==copy(h).pos&&copy(h).invisible==0,
                    "real copied Annoying draws hostile native mob and dispels physical attacker");
            check(target(copy(p))==otherTarget&&h.invisible>heroInvisible&&p.invisible>otherInvisible,
                    "Annoying never beckons the peer summon or dispels either hero");
            ShadowCloneThirdGearSmoke.remove(r,witness);ShadowCloneThirdGearSmoke.remove(r,enemy);
        }
        static void armor(CoopGeneratedRun r,Hero h,Hero p,Bundle v){
            p.STR=30;
            ShadowCloneMoreGearSmoke.armor(r,p,12,null);
            int req=p.belongings.armor.STRReq();p.STR-=p.STR()-req;float speed=p.speed();
            ShadowCloneMoreGearSmoke.armor(r,p,12,new com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Leaden());
            check(p.belongings.armor.STRReq()==req+2,"original Leaden exact wearer strength penalty");
            ShadowCloneSmoke.near(p.speed(),speed/1.44f,"original personal Leaden movement cost");
            p.STR=30;
            ShadowCloneMoreGearSmoke.armor(r,p,12,new com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Bulk());
            CoopFirstShopSmoke.untilDue(r,p);copy(p).pos=ShadowClonePositiveFinishSmoke.adjacent(r,p);r.party.refreshVision();
            float heroSpeed=p.speed(),copySpeed=copy(p).speed();
            ShadowCloneThirdGearSmoke.terrain(p.pos,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.OPEN_DOOR);
            ShadowCloneThirdGearSmoke.terrain(copy(p).pos,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.OPEN_DOOR);
            r.party.refreshVision();
            ShadowCloneSmoke.near(p.speed(),heroSpeed/3f,"native Bulk exactly thirds actual wearer speed once in either seat");
            ShadowCloneSmoke.near(copy(p).speed(),copySpeed,"original copied Bulk proc no-op; no copied passive glyph");
            ShadowCloneThirdGearSmoke.terrain(p.pos,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY);
            ShadowCloneThirdGearSmoke.terrain(copy(p).pos,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY);
            r.party.refreshVision();

            ShadowCloneMoreGearSmoke.armor(r,p,30,new com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Metabolism());
            Hunger ph=Buff.affect(p,Hunger.class),hh=Buff.affect(h,Hunger.class);
            ph.level=30;hh.level=40;
            Buff.detach(p,WellFed.class);Buff.detach(p,NewCycleHungerProtection.class);
            p.HP=p.HT-15;copy(p).HP=copy(p).HT-20;
            Rat enemy=ShadowCloneGearSmoke.target(r,p);
            float hunger=ph.level,peerHunger=hh.level;
            int hp=p.HP,copyHp=copy(p).HP,peerHp=h.HP;
            for(int i=0;i<80;i++)direct(enemy,copy(p));
            check(ph.level==hunger&&hh.level==peerHunger&&p.HP==hp&&h.HP==peerHp&&copy(p).HP<=copyHp&&copy(p).isAlive(),
                    "native Metabolism does not convert owner's food into physical summon HP");
            for(int i=0;i<150&&ph.level==hunger;i++)direct(enemy,p);
            check(ph.level>hunger&&p.HP>hp&&hh.level==peerHunger&&h.HP==peerHp,
                    "actual original Metabolism heals real wearer by spending only own hunger");
            v.put("hunger",ph.level);v.put("ownerHP",p.HP);v.put("peerHunger",hh.level);
            ShadowCloneThirdGearSmoke.remove(r,enemy);
        }
        static Rat sacrificial(CoopGeneratedRun r,Hero h,Hero p,Bundle v){
            weapon(r,h,30,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Sacrificial());
            Rat enemy=ShadowCloneGearSmoke.target(r,h);enemy.HP=enemy.HT=50000;
            int cloneHp=copy(h).HP,heroHp=h.HP,peerHp=p.HP;
            check(copy(h).isImmune(Bleeding.class)&&!h.isImmune(Bleeding.class),"original inorganic native clone is immune to its own sacrificial bleeding");
            for(int i=0;i<80;i++)direct(copy(h),enemy);
            check(copy(h).buff(Bleeding.class)==null&&copy(h).HP==cloneHp&&h.HP==heroHp&&p.HP==peerHp
                    &&h.buff(Bleeding.class)==null&&p.buff(Bleeding.class)==null,
                    "real copied Sacrificial retains original inorganic immunity and cannot transfer curse to either hero");
            for(int i=0;i<200&&h.buff(Bleeding.class)==null;i++)direct(h,enemy);
            Bleeding b=h.buff(Bleeding.class);
            check(b!=null&&b.level()>0&&b.responsibleChar(h)==null&&p.buff(Bleeding.class)==null&&copy(h).buff(Bleeding.class)==null,
                    "same actual native Sacrificial weapon creates self-bleed on real organic wielder only");
            v.put("bleed",b.id());v.put("bleedLevel",b.level());v.put("bleedTime",ShadowCloneSmoke.time(b));return enemy;
        }
        static void friendly(CoopGeneratedRun r,Hero h,Hero p,Bundle v){
            weapon(r,h,30,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Friendly());
            Rat enemy=ShadowCloneGearSmoke.target(r,h);ShadowCloneGearSmoke.strike(r,h,enemy,Charm.class,true);
            Charm own=copy(h).buff(Charm.class),other=enemy.buff(Charm.class);
            check(own!=null&&other!=null&&own.object==enemy.id()&&other.object==copy(h).id()&&other.target==enemy
                    &&h.buff(Charm.class)==null&&p.buff(Charm.class)==null,"actual reciprocal Friendly native actor IDs, not personal heroes");
            v.put("friendlySelf",own.id());v.put("friendlyEnemy",other.id());v.put("enemy",enemy.id());
            v.put("selfDeadline",ShadowCloneSmoke.time(own));v.put("enemyDeadline",ShadowCloneSmoke.time(other));
            v.put("ignoreHit",other.ignoreNextHit);
        }
        static void write(CoopGeneratedRun r,int seat,String path,String kind)throws Exception{
            ShadowCloneGearSmoke.configure(r,seat,false);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Bundle v=new Bundle();
            if("blade".equals(kind)){blade(r,h,p);sacrificial(r,h,p,v);}
            else if("armor".equals(kind))armor(r,h,p,v);
            else friendly(r,h,p,v);
            Bundle root=r.checkpoint();root.put("curse_clone_verify",v);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
            System.out.println("PASS native copied original curses "+kind+" seat="+seat);
        }
        static void read(int seat,String path,String kind)throws Exception{
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                Bundle root=store.read(),v=root.getBundle("curse_clone_verify");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    if("blade".equals(kind)){
                        Bleeding b=h.buff(Bleeding.class);
                        check(b!=null&&b.id()==v.getInt("bleed")&&b.level()==v.getFloat("bleedLevel")
                                &&b.responsibleChar(h)==null&&copy(h).buff(Bleeding.class)==null&&p.buff(Bleeding.class)==null,
                                "fresh JVM original inorganic immunity and actual personal Sacrificial self-bleeding");
                        ShadowCloneSmoke.near(ShadowCloneSmoke.time(b),v.getFloat("bleedTime"),"original curse deadline");
                        boolean tick=false;
                        for(int i=0;i<500&&!tick;i++){
                            Actor due=r.driver.due();int hp=h.HP,cloneHP=copy(h).HP,peerHP=p.HP;
                            long own=r.party.combatStats().run(seat).dealt,peer=r.party.combatStats().run(1-seat).dealt;
                            CoopWandAreaSmoke.next(r);
                            if(due==b){
                                check(h.HP<hp&&copy(h).HP==cloneHP&&p.HP==peerHP
                                        &&r.party.combatStats().run(seat).dealt==own&&r.party.combatStats().run(1-seat).dealt==peer,
                                        "continued native Sacrificial self damage not another player's damage");
                                tick=true;
                            }
                        }
                        check(tick,"restored real bleed ticks");
                    }else if("armor".equals(kind)){
                        check(p.HP==v.getInt("ownerHP")&&p.buff(Hunger.class).level==v.getFloat("hunger")
                                &&h.buff(Hunger.class).level==v.getFloat("peerHunger")
                                &&p.belongings.armor.glyph instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Metabolism,
                                "fresh JVM exact native food/HP and physical actual curse");
                    }else{
                        Char enemy=(Char)Actor.findById(v.getInt("enemy"));
                        Charm own=copy(h).buff(Charm.class),other=enemy.buff(Charm.class);
                        check(own!=null&&other!=null&&own.id()==v.getInt("friendlySelf")&&other.id()==v.getInt("friendlyEnemy")
                                &&own.object==enemy.id()&&other.object==copy(h).id()&&other.ignoreNextHit==v.getBoolean("ignoreHit"),
                                "fresh JVM reciprocal actual actor IDs and original Charm recovery flag");
                        ShadowCloneSmoke.near(ShadowCloneSmoke.time(own),v.getFloat("selfDeadline"),"original own Charm deadline");
                        ShadowCloneSmoke.near(ShadowCloneSmoke.time(other),v.getFloat("enemyDeadline"),"original other Charm deadline");
                        check(h.buff(Charm.class)==null&&p.buff(Charm.class)==null,"never transferred Charm to either hero");
                    }
                    System.out.println("PASS fresh JVM native copied original curses "+kind+" seat="+seat);
                }
            }
        }
        public static int[] networkFixture(CoopGeneratedRun r,int seat){
            ShadowCloneGearSmoke.configure(r,seat,false);Hero h=r.party.heroes()[seat];
            weapon(r,h,30,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Friendly());
            Rat enemy=ShadowCloneGearSmoke.target(r,h);return new int[]{enemy.pos,enemy.id()};
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-curses-"),"0.3.2fix1",1006);
            if("read".equals(args[1]))read(seat,args[2],kind);
            else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){write(r,seat,args[2],kind);}
        }
    }

    /** Actual owner-aware native area curses: no replacement of physical actor or native geometry. */
    public static final class ShadowCloneAreaCurseSmoke {
        static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas> GAS=
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas.class;
        static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire> FIRE=
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class;
        static com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly copy(Hero h){
            return ShadowCloneSmoke.clone(h);
        }
        static Rat position(CoopGeneratedRun r,Hero owner,Hero peer,int c){
            int w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,owner,c-2);CoopFirstShopSmoke.moveFixture(r,peer,c+w);
            copy(owner).pos=c;copy(peer).pos=c+3+w;
            check(r.floor.passable[copy(peer).pos]&&Actor.findChar(c+1)==null,"native area curse clear physical geometry");
            Rat rat=CoopWandAreaSmoke.rat(r,c+1,50000,50000);Actor.rebaseCoopActor(rat,500f);
            r.party.refreshVision();
            eyes(r,copy(owner));eyes(r,rat);
            return rat;
        }
        static void eyes(CoopGeneratedRun r,Char actor){
            actor.fieldOfView=new boolean[r.floor.length()];r.floor.updateFieldOfView(actor,actor.fieldOfView);
        }
        static void cleanBlind(CoopGeneratedRun r,Char... actors){
            for(Char a:actors)Buff.detach(a,Blindness.class);
            r.party.refreshVision();for(Char a:actors)eyes(r,a);
        }
        static void scheduleDazzling(CoopGeneratedRun r,Hero h,Hero p,Rat rat,int c){
            // The scheduler may run an autonomous clone while waiting for
            // the commander's boundary. Isolate this one fixture contact.
            Actor.rebaseCoopActor(copy(h),Math.max(0,h.cooldown())+60f);
            Actor.rebaseCoopActor(copy(p),Math.max(0,h.cooldown())+60f);
            Actor.rebaseCoopActor(rat,Math.max(0,h.cooldown())+500f);
            CoopFirstShopSmoke.untilDue(r,h);
            copy(h).pos=c;copy(p).pos=c+3+r.floor.width();
            check(rat.pos==c+1&&Actor.findChar(c)==copy(h)&&Actor.findChar(c+1)==rat,
                    "actual adjacent physical clone and native target");
            float ready=Math.max(0,h.cooldown());
            Actor.rebaseCoopActor(copy(h),ready+.125f);
            Actor.rebaseCoopActor(copy(p),ready+60f);
            Actor.rebaseCoopActor(p,ready+.25f);
            r.party.refreshVision();eyes(r,copy(h));eyes(r,rat);
            check(h.fieldOfView[rat.pos]&&p.fieldOfView[rat.pos]&&copy(h).fieldOfView[rat.pos]&&rat.fieldOfView[rat.pos],
                    "actual two players, clone and native target sight");
        }
        static void dazzlingContact(CoopGeneratedRun r,Hero h,Hero p,Rat rat,int c,long state,
                                    boolean hit,boolean proc,boolean consent){
            scheduleDazzling(r,h,p,rat,c);
            check(r.party.friendlyFire()==consent,"actual room consent");
            ShadowCloneSmoke.command(r,h,rat.pos);
            for(int i=0;i<100&&r.driver.due()!=copy(h);i++)CoopWandAreaSmoke.next(r);
            check(r.driver.due()==copy(h)&&copy(h).pos==c&&rat.pos==c+1,"actual next scheduled adjacent clone contact");
            eyes(r,copy(h));eyes(r,rat);r.party.refreshVision();
            check(h.fieldOfView[rat.pos]&&p.fieldOfView[rat.pos]&&copy(h).fieldOfView[rat.pos]&&rat.fieldOfView[rat.pos],
                    "exact native witness sight immediately before contact");
            check(copy(h).buff(Blindness.class)==null&&h.buff(Blindness.class)==null
                    &&rat.buff(Blindness.class)==null&&p.buff(Blindness.class)==null,"no previous area status can satisfy this contact");
            int before=rat.HP,seat=r.party.slotOf(h);
            long own=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            com.watabou.utils.Random.restoreCoopBase(state);
            CoopWandAreaSmoke.next(r);
            check((hit?rat.HP<before:rat.HP==before)
                    &&r.party.combatStats().run(seat).dealt-own==before-rat.HP
                    &&r.party.combatStats().run(1-seat).dealt==other,"actual native accuracy and physical clone damage owner");
            check((copy(h).buff(Blindness.class)!=null)==proc&&(h.buff(Blindness.class)!=null)==proc
                    &&(rat.buff(Blindness.class)!=null)==proc&&(p.buff(Blindness.class)!=null)==(proc&&consent),
                    "one seeded native curse roll gives exact actual witness and bilateral consent effects");
        }
        static void dazzling(CoopGeneratedRun r,Hero h,Hero p,Bundle v){
            ShadowCloneCurseSmoke.weapon(r,h,30,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Dazzling());
            CoopFirstShopSmoke.untilDue(r,h);
            int c=CoopWandAreaSmoke.blastCenter(r);
            Rat rat=position(r,h,p,c);
            // Each controlled contact is a real next scheduled clone action,
            // not a loop until RNG happens to satisfy the status assertion.
            // The first stream misses native accuracy; the second hits but
            // fails the native curse proc, and the third hits and procs.
            dazzlingContact(r,h,p,rat,c,0L,false,false,false);
            dazzlingContact(r,h,p,rat,c,314159265L,true,false,false);
            dazzlingContact(r,h,p,rat,c,15220678820816L,true,true,false);
            check(copy(h).buff(Blindness.class)!=null&&h.buff(Blindness.class)!=null
                    &&rat.buff(Blindness.class)!=null&&p.buff(Blindness.class)==null,"real area contact blinds clone/actual owner/enemy while opt-out peer is protected");
            cleanBlind(r,h,p,copy(h),copy(p),rat);
            CoopWandAreaSmoke.allowFriendlyFire(r);
            // The same original equipped weapon and actual autonomous
            // contact now settle one identical successful native stream.
            dazzlingContact(r,h,p,rat,c,15220678820816L,true,true,true);
            Blindness self=copy(h).buff(Blindness.class),other=p.buff(Blindness.class);
            check(self!=null&&other!=null&&h.buff(Blindness.class)!=null&&rat.buff(Blindness.class)!=null,
                    "only bilateral opt-in enables actual peer area blind");
            check(self.cooldown()>other.cooldown(),"native original full self and half-area duration preserved");
            v.put("cloneBlind",self.id());v.put("cloneDeadline",ShadowCloneSmoke.time(self));
            v.put("peerBlind",other.id());v.put("peerDeadline",ShadowCloneSmoke.time(other));
        }
        static void ooze(CoopGeneratedRun r,Hero h,Hero p,Bundle v){
            ShadowCloneMoreGearSmoke.armor(r,p,30,new com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Corrosion());
            int c=CoopWandAreaSmoke.blastCenter(r);Rat enemy=position(r,p,h,c);
            check(!r.party.friendlyFire(),"initial FF opt-out");
            for(int i=0;i<500&&enemy.buff(Ooze.class)==null;i++)ShadowCloneCurseSmoke.direct(enemy,copy(p));
            check(enemy.buff(Ooze.class)!=null&&enemy.buff(Ooze.class).provenOwner()==p
                    &&copy(p).buff(Ooze.class)!=null&&copy(p).buff(Ooze.class).provenOwner()==p&&h.buff(Ooze.class)==null,
                    "native Ooze radius covers enemy and physical defender, not protected peer; correct item owner");
            Buff.detach(enemy,Ooze.class);Buff.detach(copy(p),Ooze.class);CoopWandAreaSmoke.allowFriendlyFire(r);
            for(int i=0;i<500&&h.buff(Ooze.class)==null;i++)ShadowCloneCurseSmoke.direct(enemy,copy(p));
            check(h.buff(Ooze.class)!=null&&h.buff(Ooze.class).provenOwner()==p
                    &&enemy.buff(Ooze.class)!=null&&enemy.buff(Ooze.class).provenOwner()==p,"bilateral FF enables actual proven-owner curse on other hero");
            CoopWandAreaSmoke.disableFriendlyFire(r,h);
            Ooze dot=enemy.buff(Ooze.class),peer=h.buff(Ooze.class);
            v.put("enemy",enemy.id());v.put("ooze",dot.id());v.put("oozeDeadline",ShadowCloneSmoke.time(dot));
            v.put("peerOoze",peer.id());v.put("peerDeadline",ShadowCloneSmoke.time(peer));
        }
        static void anti(CoopGeneratedRun r,Hero h,Hero p,Bundle v){
            ShadowCloneMoreGearSmoke.armor(r,p,30,new com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.AntiEntropy());
            int c=CoopWandAreaSmoke.blastCenter(r);Rat enemy=position(r,p,h,c);
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(Blob.seed(enemy.pos,8,FIRE));
            for(int i=0;i<500&&copy(p).buff(Burning.class)==null;i++)ShadowCloneCurseSmoke.direct(enemy,copy(p));
            Burning b=copy(p).buff(Burning.class);
            check(b!=null&&b.responsibleChar(copy(p))==p&&enemy.buff(Frost.class)!=null
                    &&h.buff(Frost.class)==null&&Blob.volumeAt(enemy.pos,FIRE)==0,
                    "native actual AntiEntropy freezes neighboring enemy and extinguishes flame, burns physical clone, protects other seat");
            Buff.detach(copy(p),Burning.class);Buff.detach(enemy,Frost.class);
            CoopWandAreaSmoke.allowFriendlyFire(r);
            // Native water suppresses only defender's self-ignition, not the
            // adjacent Frost status. The same physical hit retains its radius.
            ShadowCloneThirdGearSmoke.terrain(copy(p).pos,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER);
            r.party.refreshVision();
            for(int i=0;i<500&&h.buff(Frost.class)==null;i++)ShadowCloneCurseSmoke.direct(enemy,copy(p));
            check(h.buff(Frost.class)!=null&&enemy.buff(Frost.class)!=null&&copy(p).buff(Burning.class)==null,
                    "actual water suppresses native self-burn, bilateral FF enables neighbor Frost");
            Frost frost=h.buff(Frost.class);
            v.put("frost",frost.id());v.put("frostDeadline",ShadowCloneSmoke.time(frost));v.put("paralysed",h.paralysed);
        }
        static void stench(CoopGeneratedRun r,Hero h,Hero p,Bundle v){
            ShadowCloneMoreGearSmoke.armor(r,p,30,new com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Stench());
            int c=CoopWandAreaSmoke.blastCenter(r);Rat enemy=position(r,p,h,c);
            for(int i=0;i<500&&Blob.volumeAt(c,GAS)==0;i++)ShadowCloneCurseSmoke.direct(enemy,copy(p));
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas gas=(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas)r.floor.blobs.get(GAS);
            check(gas!=null&&Blob.volumeAt(c,GAS)==250&&gas.provenOwnerAt(c)==p
                    &&copy(p).isImmune(GAS),"native 250-volume cloud centered on actual physical clone retaining inorganic immunity");
            int peerHp=h.HP,enemyHp=enemy.HP;boolean reached=false;
            for(int i=0;i<600&&!reached;i++){
                Actor due=r.driver.due();int hp=enemy.HP,ph=h.HP;
                CoopWandAreaSmoke.next(r);
                if(due==gas&&enemy.HP<hp&&Blob.volumeAt(h.pos,GAS)>0){
                    check(h.HP==ph&&gas.provenOwnerAt(enemy.pos)==p,"actual owned gas damage and default FF protection");
                    reached=true;
                }
            }
            check(reached&&enemy.HP<enemyHp&&h.HP==peerHp,"actual spreading native owned cloud through both target squares");
            CoopWandAreaSmoke.allowFriendlyFire(r);
            boolean harmed=false;
            for(int i=0;i<600&&!harmed;i++){
                Actor due=r.driver.due();int hp=h.HP;CoopWandAreaSmoke.next(r);
                if(due==gas&&h.HP<hp)harmed=true;
            }
            check(harmed&&gas.provenOwnerAt(h.pos)==p,"bilateral opt-in enables actual native attributed toxic damage");
            CoopWandAreaSmoke.disableFriendlyFire(r,h);
            v.put("gas",gas.id());v.put("cell",h.pos);v.put("volume",Blob.volumeAt(h.pos,GAS));v.put("gasDeadline",ShadowCloneSmoke.time(gas));
            v.put("enemy",enemy.id());
        }
        static void write(CoopGeneratedRun r,int seat,String path,String kind)throws Exception{
            ShadowCloneGearSmoke.configure(r,seat,false);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Bundle v=new Bundle();
            if("dazzling".equals(kind))dazzling(r,h,p,v);
            else if("ooze".equals(kind))ooze(r,h,p,v);
            else if("anti".equals(kind))anti(r,h,p,v);
            else stench(r,h,p,v);
            Bundle root=r.checkpoint();root.put("area_curse_verify",v);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
            System.out.println("PASS native original copied area curse "+kind+" seat="+seat);
        }
        static void read(int seat,String path,String kind)throws Exception{
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                Bundle root=store.read(),v=root.getBundle("area_curse_verify");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    if("dazzling".equals(kind)){
                        Blindness self=copy(h).buff(Blindness.class),other=p.buff(Blindness.class);
                        check(r.party.friendlyFire()&&self!=null&&other!=null&&self.id()==v.getInt("cloneBlind")
                                &&other.id()==v.getInt("peerBlind"),"fresh JVM actual clone and peer personal original Blindness");
                        ShadowCloneSmoke.near(ShadowCloneSmoke.time(self),v.getFloat("cloneDeadline"),"clone native Blindness deadline");
                        ShadowCloneSmoke.near(ShadowCloneSmoke.time(other),v.getFloat("peerDeadline"),"peer native Blindness deadline");
                    }else if("ooze".equals(kind)){
                        Char enemy=(Char)Actor.findById(v.getInt("enemy"));Ooze other=h.buff(Ooze.class),dot=enemy.buff(Ooze.class);
                        check(!r.party.friendlyFire()&&other!=null&&dot!=null&&other.id()==v.getInt("peerOoze")&&dot.id()==v.getInt("ooze")
                                &&other.provenOwner()==p&&dot.provenOwner()==p,"fresh JVM actual delayed Ooze source both actors");
                        ShadowCloneSmoke.near(ShadowCloneSmoke.time(other),v.getFloat("peerDeadline"),"peer delayed native Ooze deadline");
                        ShadowCloneSmoke.near(ShadowCloneSmoke.time(dot),v.getFloat("oozeDeadline"),"enemy delayed native Ooze deadline");
                        int hp=h.HP;boolean tick=false;
                        for(int i=0;i<700&&!tick;i++){
                            Actor due=r.driver.due();int before=enemy.HP;long dealt=r.party.combatStats().run(1-seat).dealt,peer=r.party.combatStats().run(seat).dealt;
                            CoopWandAreaSmoke.next(r);
                            if(due==dot&&enemy.HP<before){
                                check(r.party.combatStats().run(1-seat).dealt==dealt+before-enemy.HP
                                        &&r.party.combatStats().run(seat).dealt==peer,"restored actual Ooze hostile damage correct owner");
                                tick=true;
                            }
                        }
                        check(tick&&h.HP==hp,"restored Ooze damage and immediate FF revocation");
                    }else if("anti".equals(kind)){
                        Frost frost=h.buff(Frost.class);
                        check(r.party.friendlyFire()&&frost!=null&&frost.id()==v.getInt("frost")&&h.paralysed==v.getInt("paralysed")&&copy(p).buff(Burning.class)==null,
                                "fresh JVM exact neighbor Frost and original water-suppressed self-burn");
                        ShadowCloneSmoke.near(ShadowCloneSmoke.time(frost),v.getFloat("frostDeadline"),"native Frost deadline");
                    }else{
                        com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas gas=(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas)r.floor.blobs.get(GAS);
                        int cell=v.getInt("cell");
                        check(!r.party.friendlyFire()&&gas.id()==v.getInt("gas")&&gas.provenOwnerAt(cell)==p&&Blob.volumeAt(cell,GAS)==v.getInt("volume"),
                                "fresh JVM per-cell actual native gas volume and source");
                        ShadowCloneSmoke.near(ShadowCloneSmoke.time(gas),v.getFloat("gasDeadline"),"original gas actor deadline");
                        Char enemy=(Char)Actor.findById(v.getInt("enemy"));int hp=h.HP;boolean tick=false;
                        for(int i=0;i<700&&!tick;i++){
                            Actor due=r.driver.due();int before=enemy.HP;long dealt=r.party.combatStats().run(1-seat).dealt,peer=r.party.combatStats().run(seat).dealt;
                            CoopWandAreaSmoke.next(r);
                            if(due==gas&&enemy.HP<before){
                                check(r.party.combatStats().run(1-seat).dealt==dealt+before-enemy.HP
                                        &&r.party.combatStats().run(seat).dealt==peer,"restored native gas damage correct wearer");
                                tick=true;
                            }
                        }
                        check(tick&&h.HP==hp,"restored native gas damage with revocation protection");
                    }
                    System.out.println("PASS fresh JVM native original copied area curse "+kind+" seat="+seat);
                }
            }
        }
        public static int[] networkFixture(CoopGeneratedRun r,int seat){
            ShadowCloneGearSmoke.configure(r,seat,false);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            ShadowCloneCurseSmoke.weapon(r,h,30,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Dazzling());
            CoopFirstShopSmoke.untilDue(r,h);
            int c=CoopWandAreaSmoke.blastCenter(r);
            Rat enemy=position(r,h,p,c);
            scheduleDazzling(r,h,p,enemy,c);
            com.watabou.utils.Random.restoreCoopBase(15220678820816L);
            return new int[]{enemy.pos,enemy.id()};
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-area-curses-"),"0.3.2fix1",1006);
            if("read".equals(args[1]))read(seat,args[2],kind);
            else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){write(r,seat,args[2],kind);}
        }
    }

    /** Native copied Stone, both displacement curses and remaining standard
     * melee weapons; actual item, actor and local scheduler, never hero alias. */
    public static final class ShadowCloneDisplacementSmoke {
        static com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly copy(Hero h){
            return ShadowCloneSmoke.clone(h);
        }
        static void verifyLanding(CoopGeneratedRun r,Char actor,int previous,Hero owner,Hero peer,int ownerPos,int peerPos){
            check(actor.pos!=previous&&r.floor.insideMap(actor.pos)&&r.floor.passable[actor.pos]
                    &&!r.floor.pit[actor.pos]&&r.floor.traps.get(actor.pos)==null&&r.floor.plants.get(actor.pos)==null
                    &&Actor.findChar(actor.pos)==actor&&owner.pos==ownerPos&&peer.pos==peerPos&&actor.buff(Roots.class)==null,
                    "same native actor safely teleported; neither physical player moved");
        }
        static void offensiveContact(CoopGeneratedRun r,Hero h,Hero p,Rat enemy,int c,long state,
                                     boolean hit,boolean displacement){
            // Hold the two autonomous clones until the real owner's command
            // boundary; do not let an incidental earlier action choose the
            // location or consume the copied curse roll.
            ShadowCloneAreaCurseSmoke.scheduleDazzling(r,h,p,enemy,c);
            int old=enemy.pos,own=h.pos,peer=p.pos;
            ShadowCloneSmoke.command(r,h,old);
            for(int i=0;i<100&&r.driver.due()!=copy(h);i++)CoopWandAreaSmoke.next(r);
            check(r.driver.due()==copy(h)&&copy(h).pos==c&&enemy.pos==old
                    &&enemy.buff(Roots.class)!=null,"actual scheduled adjacent rooted native target");
            ShadowCloneAreaCurseSmoke.eyes(r,copy(h));ShadowCloneAreaCurseSmoke.eyes(r,enemy);
            r.party.refreshVision();
            check(copy(h).fieldOfView[old]&&h.fieldOfView[old],"actual contact visible before copied curse");
            int hp=enemy.HP,seat=r.party.slotOf(h);
            long dealt=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            com.watabou.utils.Random.restoreCoopBase(state);
            CoopWandAreaSmoke.next(r);
            check(enemy.isAlive()&&(hit?enemy.HP<hp:enemy.HP==hp)
                    &&r.party.combatStats().run(seat).dealt==dealt+hp-enemy.HP
                    &&r.party.combatStats().run(1-seat).dealt==other,
                    "actual native scheduled clone hit result and credits its actual owner");
            check((enemy.pos!=old)==displacement,"exact native Displacing proc outcome");
            if(displacement)verifyLanding(r,enemy,old,h,p,own,peer);
            else check(enemy.buff(Roots.class)!=null&&Actor.findChar(old)==enemy&&h.pos==own&&p.pos==peer,
                    "miss or non-proc keeps the same rooted native target and physical players");
        }
        static Rat offensive(CoopGeneratedRun r,Hero h,Hero p,Bundle v){
            ShadowCloneCurseSmoke.weapon(r,h,30,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Displacing());
            CoopFirstShopSmoke.untilDue(r,h);
            int c=CoopWandAreaSmoke.blastCenter(r);
            Rat enemy=ShadowCloneAreaCurseSmoke.position(r,h,p,c);
            Buff.affect(enemy,Roots.class,100f);
            // Controlled base RNG at the selected actual actor boundary,
            // including a miss and successful hit that does not proc.
            offensiveContact(r,h,p,enemy,c,0L,false,false);
            offensiveContact(r,h,p,enemy,c,314159265L,true,false);
            offensiveContact(r,h,p,enemy,c,15220678820816L,true,true);
            v.put("actor",enemy.id());v.put("cell",enemy.pos);return enemy;
        }
        static void defensive(CoopGeneratedRun r,Hero h,Hero p,Bundle v){
            ShadowCloneMoreGearSmoke.armor(r,p,30,new com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Displacement());
            Rat enemy=ShadowCloneAreaCurseSmoke.position(r,p,h,CoopWandAreaSmoke.blastCenter(r));Char ally=copy(p);
            int old=ally.pos,own=h.pos,peer=p.pos;Buff.affect(ally,Roots.class,100f);
            boolean proved=false;
            for(int i=0;i<500&&!proved;i++){
                int hp=ally.HP;
                ShadowCloneCurseSmoke.direct(enemy,ally);
                if(ally.pos!=old){check(ally.HP==hp,"native copied defensive displacement cancels the triggering hit");proved=true;}
            }
            check(proved&&ally.isAlive(),"original copied Displacement on physical clone, not player");
            verifyLanding(r,ally,old,h,p,own,peer);
            v.put("actor",ally.id());v.put("cell",ally.pos);v.put("enemy",enemy.id());
        }
        static int stoneExpected(Char enemy,Char ally,int damage,float blessFactor){
            float accuracy=enemy.attackSkill(ally),evasion=ally.defenseSkill(enemy);
            check(accuracy>0&&evasion>0,"actual native Stone accuracy and evasion available");
            evasion*=blessFactor*com.shatteredpixel.shatteredpixeldungeon.items.trinkets.FerretTuft.evasionMultiplier();
            float hit=evasion>=accuracy?(accuracy/evasion)/2f:1f-(evasion/accuracy)/2f;
            return (int)Math.ceil(damage*Math.max(.25f,Math.min(1f,(1+3*hit)/4f)));
        }
        static void stoneFormula(CoopGeneratedRun r,Hero h,Hero p,Rat enemy,boolean injectBless){
            Char ally=copy(p);int damage=10000;
            int expected=stoneExpected(enemy,ally,damage,1f);
            check(expected<damage&&ally.defenseProc(enemy,damage,DamageTag.PHYSICAL)==expected,"native copied Stone original 75% dodge-to-DR equation");
            if(injectBless){
                // Test-only original metamorphed talent rank; no new production
                // admission. Its authority must be the armor's actual owner.
                h.talents.get(0).put(Talent.BLESS,2);
                check(ally.defenseProc(enemy,damage,DamageTag.PHYSICAL)==expected,"unrelated player's Bless never substitutes clone's owner");
                h.talents.get(0).remove(Talent.BLESS);
                p.talents.get(0).put(Talent.BLESS,2);
                int blessed=stoneExpected(enemy,ally,damage,1.05f);
                check(blessed<expected&&ally.defenseProc(enemy,damage,DamageTag.PHYSICAL)==blessed,"native copied Stone applies actual owner Bless only");
                p.talents.get(0).remove(Talent.BLESS);
            }
        }
        static void stone(CoopGeneratedRun r,Hero h,Hero p,Bundle v){
            ShadowCloneMoreGearSmoke.armor(r,p,30,new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Stone());
            Rat enemy=ShadowCloneAreaCurseSmoke.position(r,p,h,CoopWandAreaSmoke.blastCenter(r));
            com.shatteredpixel.shatteredpixeldungeon.items.trinkets.FerretTuft tuft=
                    new com.shatteredpixel.shatteredpixeldungeon.items.trinkets.FerretTuft();
            tuft.level(3);tuft.identify();
            check(tuft.collect(h.belongings.backpack)&&com.shatteredpixel.shatteredpixeldungeon.items.trinkets.FerretTuft.evasionMultiplier()==1.5f,
                    "physical Ferret Tuft shares its one original evasion aura regardless of which seat owns it");
            stoneFormula(r,h,p,enemy,true);
            ShadowCloneCurseSmoke.direct(enemy,copy(p));check(copy(p).isAlive(),"actual native hit against copied Stone");
            v.put("actor",copy(p).id());v.put("cell",copy(p).pos);v.put("enemy",enemy.id());
        }
        static void surprise(Hero h,Rat enemy,com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon blade){
            float factor=blade instanceof Dagger?.75f:blade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dirk?.67f:.5f;
            boolean dirk=blade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dirk;
            enemy.state=enemy.SLEEPING;h.chooseEnemy(enemy);
            check(enemy.surprisedBy(h),"actual native owner surprise target");
            int min=blade.min(),max=blade.max(),extra=h.STR()-blade.STRReq();
            check(extra>3,"actual strength bonus fixture");
            for(long seed=21;seed<41;seed++){
                int expected,actual;
                com.watabou.utils.Random.pushGenerator(seed);
                try{
                    expected=blade.augment.damageFactor(Hero.heroDamageIntRange(h,min+Math.round((max-min)*factor),max));
                    if(dirk)expected=Math.max(expected,blade.augment.damageFactor(Hero.heroDamageIntRange(h,min,max))+Hero.heroDamageIntRange(h,0,extra));
                    expected+=Hero.heroDamageIntRange(h,0,extra);
                }finally{com.watabou.utils.Random.popGenerator();}
                com.watabou.utils.Random.pushGenerator(seed);
                try{actual=blade.damageRoll(h);}finally{com.watabou.utils.Random.popGenerator();}
                check(actual==expected,"native original surprise roll and owner-specific excess-strength RNG "+blade.getClass().getSimpleName());
            }
            h.chooseEnemy(null);
        }
        static void ordinary(CoopGeneratedRun r,Hero h,Hero p,boolean first,Bundle v){
            h.STR=p.STR=30;
            com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ThirteenLeafClover clover=new com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ThirteenLeafClover();
            clover.level(3);clover.identify();
            check(clover.collect(h.belongings.backpack)
                    &&com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ThirteenLeafClover.alterHeroDamageChance(h)==1f
                    &&com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ThirteenLeafClover.alterHeroDamageChance(p)==0f,"personal original trinket RNG isolated");
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon[] weapons=first
                ?new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon[]{
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AssassinsBlade(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Bracer(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Cudgel(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dirk(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gauntlet(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Glaive(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gloves(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greataxe(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatshield(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Katana(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.LatherWhip(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Rapier()}
                :new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon[]{
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RoundShield(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RunicBlade(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sai(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scimitar(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sickle(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SpearOfConqueror(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SteelWhip(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Wakizashi(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WarHammer(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WarScythe(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Whip(),
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword()};
            Class<com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking.BlockBuff> block=
                    com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking.BlockBuff.class;
            for(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon blade:weapons){
                Item old=h.belongings.weapon();
                ShadowCloneOrdinaryGearSmoke.weapon(r,h,blade,12,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking());
                // Fixture cleanup after actual equip, not a production action.
                old.detachAll(h.belongings.backpack);
                ShadowCloneOrdinaryGearSmoke.ownerRng(h,blade);ShadowCloneGearSmoke.formula(h,p);
                Rat enemy=ShadowCloneGearSmoke.target(r,h);
                if(blade instanceof Dagger||blade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dirk
                        ||blade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AssassinsBlade)surprise(h,enemy,blade);
                Buff.detach(copy(h),block);ShadowCloneGearSmoke.strike(r,h,enemy,block,true);
                check(copy(h).buff(block)!=null&&h.buff(block)==null&&p.buff(block)==null,"actual original physical weapon's copied proc "+blade.getClass().getSimpleName());
                ShadowCloneThirdGearSmoke.remove(r,enemy);
            }
            v.put("actor",copy(h).id());v.put("cell",copy(h).pos);v.put("blade",h.belongings.weapon().getClass().getName());
        }
        static void write(CoopGeneratedRun r,int seat,String path,String kind)throws Exception{
            ShadowCloneGearSmoke.configure(r,seat,false);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Bundle v=new Bundle();
            if("offensive".equals(kind))offensive(r,h,p,v);
            else if("defensive".equals(kind))defensive(r,h,p,v);
            else if("stone".equals(kind))stone(r,h,p,v);
            else ordinary(r,h,p,"gear-a".equals(kind),v);
            Bundle root=r.checkpoint();root.put("shadow_displacement_verify",v);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
            System.out.println("PASS native copied "+kind+" seat="+seat);
        }
        static void read(int seat,String path,String kind)throws Exception{
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                Bundle root=store.read(),v=root.getBundle("shadow_displacement_verify");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Char actor=(Char)Actor.findById(v.getInt("actor"));
                    check(actor!=null&&actor.isAlive()&&actor.pos==v.getInt("cell"),"fresh JVM same original actor and landing cell");
                    if("stone".equals(kind)){
                        check(com.shatteredpixel.shatteredpixeldungeon.items.trinkets.FerretTuft.evasionMultiplier()==1.5f,"fresh JVM exact physical shared aura");
                        stoneFormula(r,h,p,(Rat)Actor.findById(v.getInt("enemy")),false);
                    }else if("offensive".equals(kind)){
                        check(actor instanceof Rat&&actor.buff(Roots.class)==null,"original target and roots removal restored");
                        ShadowCloneThirdGearSmoke.remove(r,(Rat)actor);offensive(r,h,p,new Bundle());
                    }else if("defensive".equals(kind)){
                        check(actor==copy(p)&&actor.buff(Roots.class)==null,"same original native clone and cleared roots");
                        ShadowCloneThirdGearSmoke.remove(r,(Rat)Actor.findById(v.getInt("enemy")));defensive(r,h,p,new Bundle());
                    }else{
                        check(h.belongings.weapon().getClass().getName().equals(v.getString("blade")),"same physical weapon restored");
                        ShadowCloneGearSmoke.formula(h,p);
                        Rat enemy=ShadowCloneGearSmoke.target(r,h);
                        Buff.detach(copy(h),com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking.BlockBuff.class);
                        ShadowCloneGearSmoke.strike(r,h,enemy,com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking.BlockBuff.class,true);
                    }
                    System.out.println("PASS fresh JVM continued native copied "+kind+" seat="+seat);
                }
            }
        }
        public static int[] networkFixture(CoopGeneratedRun r,int seat){
            ShadowCloneGearSmoke.configure(r,seat,false);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            ShadowCloneCurseSmoke.weapon(r,h,30,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Displacing());
            CoopFirstShopSmoke.untilDue(r,h);
            int c=CoopWandAreaSmoke.blastCenter(r);
            Rat enemy=ShadowCloneAreaCurseSmoke.position(r,h,p,c);
            Buff.affect(enemy,Roots.class,100f);
            ShadowCloneAreaCurseSmoke.scheduleDazzling(r,h,p,enemy,c);
            com.watabou.utils.Random.restoreCoopBase(15220678820816L);
            return new int[]{enemy.pos,enemy.id(),h.pos,p.pos};
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-displacement-"),"0.3.2fix1",1006);
            if("read".equals(args[1]))read(seat,args[2],kind);
            else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){write(r,seat,args[2],kind);}
        }
    }

    /** Original private command parity (no production crown or copy rank unlock). */
    public static final class ShadowCloneCommandSmoke {
        static com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly copy(Hero owner){return ShadowCloneSmoke.clone(owner);}
        static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone> ABILITY=
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.class;
        public static int socketFixture(CoopGeneratedRun r,int seat){
            int c=ShadowCloneSmoke.fixture(r,seat),w=r.floor.width();
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.pos=c-w;p.pos=c+w;int scout=c+2;
            for(int dy=-3;dy<=2;dy++)com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(c+1+dy*w,
                    com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WALL);
            for(int cell:new int[]{c+3*w,c+1+3*w,c+2+3*w,c+2+2*w,c+2+w,c+2})
                com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(cell,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY);
            r.party.refreshVision();r.floor.visited[scout]=false;r.floor.mapped[scout]=false;
            ShadowCloneSmoke.spawn(r,h);ShadowCloneSmoke.spawn(r,p);
            // This test exercises a reachable unknown-square command, not a
            // contested route. An unordered companion clone roams natively;
            // if it randomly blocks the lower bend, DirectableAlly correctly
            // abandons its defense order. Station that real second actor with
            // its own original zero-time command outside the inspected path.
            int guard=-1;
            for(int cell:new int[]{c-3+w,c-3+2*w,c-3,c-2+w})
                if(p.fieldOfView[cell]&&InstructionTool.safeDroneCell(r.floor,cell)){guard=cell;break;}
            check(guard>=0,"actual native companion clone guard fixture");
            ShadowCloneSmoke.command(r,p,guard);
            for(int i=0;i<600&&copy(p).pos!=guard;i++)CoopWandAreaSmoke.next(r);
            check(copy(p).pos==guard&&copy(p).coopDefendingCell()==guard,
                    "actual companion clone guards unobstructing cell under its own native command");
            // The random second-actor setup must not leave the tested clone
            // outside its owner's initial visibility; only arrange this
            // fixture before the real route command, never move it afterward.
            int start=c-1-w;
            check(InstructionTool.safeDroneCell(r.floor,start)||copy(h).pos==start,
                    "clear initial owner clone test square");
            copy(h).pos=start;
            r.party.refreshVision();unrevealed(r,scout);
            return scout;
        }
        public static void unrevealed(CoopGeneratedRun r,int cell){
            check(!r.floor.heroFOV[cell]&&!r.party.heroes()[0].fieldOfView[cell]&&!r.party.heroes()[1].fieldOfView[cell],
                    "native Shadow Clone does NOT confer Spirit Hawk vision");
            for(int seat=0;seat<2;seat++)check(r.driver.journal().snapshot(seat).terrain()[cell]<0,"unseen target terrain remains unknown to both projections");
        }
        static void hidden(CoopGeneratedRun r,Hero h,Hero p){
            int cell=ShadowCloneSmoke.safeCell(r,h,1,2);
            Rat rat=CoopWandAreaSmoke.rat(r,cell,500,500);rat.invisible=1;Actor.rebaseCoopActor(rat,250f);
            r.party.refreshVision();
            check(h.fieldOfView[cell]&&r.driver.journal().snapshot(r.party.slotOf(h)).entity(rat.id())==null,
                    "visible terrain contains an actually hidden occupant");
            ShadowCloneSmoke.command(r,h,cell);
            check(copy(h).coopDefendingCell()==cell&&!copy(h).coopMovingToHero(),
                    "same legal private command as empty square, never locks hidden actor");
            ShadowCloneThirdGearSmoke.remove(r,rat);
            CoopFirstShopSmoke.untilDue(r,h);
            check(h.fieldOfView[p.pos],"visible teammate fixture");
            act(r,h,Kind.TARGET_ARMOR_ABILITY,p.pos,0,false);
        }
        static void blocked(CoopGeneratedRun r,Hero h,Hero p,int scout){
            // Preserve the original negative case: an unknown destination
            // occupied by a companion clone is a legal private command, but
            // native movement cannot displace it. Arrange the blocker ONLY in
            // this isolated fixture, then exercise authority command and act.
            int cell=scout+r.floor.width(),guard=copy(p).pos;
            check(InstructionTool.safeDroneCell(r.floor,cell)&&!h.fieldOfView[cell]&&!p.fieldOfView[cell],
                    "unknown adjacent native blocking fixture");
            copy(p).pos=cell;copy(p).defendPos(cell);r.party.refreshVision();
            ShadowCloneSmoke.command(r,h,cell);
            check(copy(h).coopDefendingCell()==cell&&copy(h).pos==scout,
                    "actual original private command accepts unknown occupied square without disclosing blocker");
            for(int i=0;i<600&&copy(h).coopDefendingCell()==cell;i++)CoopWandAreaSmoke.next(r);
            check(copy(h).pos==scout&&copy(h).coopDefendingCell()==scout&&copy(p).pos==cell,
                    "original DirectableAlly abandons blocked defense without displacing either clone");
            copy(p).pos=guard;copy(p).defendPos(guard);r.party.refreshVision();
            unrevealed(r,scout);
            System.out.println("PASS original blocked unknown Shadow Clone order defends current cell, no artificial path override");
        }
        static void write(CoopGeneratedRun r,int seat,String path)throws Exception{
            int scout=socketFixture(r,seat);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int guard=copy(p).pos;
            hidden(r,h,p);int owned=copy(h).id(),peer=copy(p).id(),ownCell=h.pos,peerCell=p.pos;
            ShadowCloneSmoke.command(r,h,scout);
            check(copy(h).coopDefendingCell()==scout,"actual zero-time defend command in unknown square");
            for(int i=0;i<600&&copy(h).pos!=scout;i++)CoopWandAreaSmoke.next(r);
            check(copy(h).pos==scout&&copy(h).id()==owned&&copy(p).id()==peer&&copy(p).pos==guard
                            &&copy(p).coopDefendingCell()==guard&&h.pos==ownCell&&p.pos==peerCell,
                    "actual native clone walks around real wall, companion guards, cannot move either hero");
            blocked(r,h,p,scout);
            unrevealed(r,scout);
            check(r.driver.journal().snapshot(seat).entity(owned)==null&&r.driver.journal().snapshot(1-seat).entity(owned)==null,
                    "neither projection reveals the unseen live clone marker");
            Bundle root=r.checkpoint(),v=new Bundle();v.put("target",scout);v.put("own",owned);v.put("peer",peer);
            v.put("ownCell",ownCell);v.put("peerCell",peerCell);root.put("shadow_command_verify",v);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
            System.out.println("PASS actual native private Shadow Clone unknown command, hidden-actor defense and ground route seat="+seat);
        }
        static void read(int seat,String path)throws Exception{
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                Bundle root=store.read(),v=root.getBundle("shadow_command_verify");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int scout=v.getInt("target");
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    check(copy(h).id()==v.getInt("own")&&copy(p).id()==v.getInt("peer")&&copy(h).pos==scout
                            &&copy(h).coopDefendingCell()==scout,"exact real owned clone position and order restored");
                    unrevealed(r,scout);ShadowCloneSmoke.command(r,h,h.pos);
                    for(int i=0;i<600&&!r.floor.adjacent(copy(h).pos,h.pos);i++)CoopWandAreaSmoke.next(r);
                    check(r.floor.adjacent(copy(h).pos,h.pos)&&copy(h).id()==v.getInt("own")&&h.pos==v.getInt("ownCell")
                            &&p.pos==v.getInt("peerCell")&&copy(p).id()==v.getInt("peer"),"actual zero-time personal recall and native ground route home");
                    unrevealed(r,scout);
                    System.out.println("PASS native private Shadow Clone fresh JVM unknown command and same actor recall seat="+seat);
                }
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-command-"),"0.3.2fix1",1006);
            if("read".equals(args[1]))read(seat,args[2]);
            else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){write(r,seat,args[2]);}
        }
    }
    /** Original copied innate blast and geyser with physical source, FF and
     * actual native fuse state. Crown and both rank selectors remain closed. */
    public static final class ShadowCloneBurstCurseSmoke {
        static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire> FIRE=
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class;
        static final Class<com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive> EXPLOSIVE=
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive.class;
        static com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly copy(Hero h){return ShadowCloneSmoke.clone(h);}
        static com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon blade(Hero h){
            return (com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon)h.belongings.weapon();
        }
        static int fuse(Hero h){return blade(h).snapshotEffectState().explosiveFuse();}
        static int center(CoopGeneratedRun r){return CoopWandAreaSmoke.blastCenter(r);}
        static Rat explosiveFixture(CoopGeneratedRun r,Hero h,Hero p,int c){
            ShadowCloneCurseSmoke.weapon(r,h,30,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive());
            // Setup only when the director is due: no random native wander
            // can move the physical clone before the actual attack order.
            CoopFirstShopSmoke.untilDue(r,h);
            Rat rat=ShadowCloneAreaCurseSmoke.position(r,h,p,c);
            CoopFirstShopSmoke.moveFixture(r,h,c-1);
            copy(p).defendPos(copy(p).pos);
            r.party.refreshVision();
            return rat;
        }
        static int nextHit(CoopGeneratedRun r,Hero h,Rat target){
            Hero p=r.party.heroes()[1-r.party.slotOf(h)];
            for(int i=0;i<500;i++){
                Actor due=r.driver.due();int hp=target.HP,peerHP=p.HP;
                CoopWandAreaSmoke.next(r);
                if(due==copy(h)&&target.HP<hp)return peerHP;
            }
            throw new AssertionError("actual native clone strike");
        }
        static void waitBlast(CoopGeneratedRun r,Hero h,Hero p,Rat rat,int c,boolean ff){
            int peerPos=p.pos;
            int grass=c-r.floor.width();
            ShadowCloneThirdGearSmoke.terrain(grass,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.GRASS);
            check(com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.coopBlastAllowed(c),"actual audited native blast geometry");
            boolean exploded=false;
            for(int i=0;i<900&&!exploded;i++){
                Actor due=r.driver.due();int before=fuse(h),hp=rat.HP,oldHP=p.HP,oldOwn=h.HP,oldClone=copy(h).HP;
                int slot=r.party.slotOf(h);long dealt=r.party.combatStats().run(slot).dealt,other=r.party.combatStats().run(1-slot).dealt;
                CoopWandAreaSmoke.next(r);
                if(due==copy(h)&&before<100&&fuse(h)==100){
                    check(rat.HP<hp&&r.party.combatStats().run(slot).dealt>=dealt+hp-rat.HP
                            &&r.party.combatStats().run(1-slot).dealt==other,
                            "original native blast and physical hit attributed to actual owner only");
                    check(copy(h).HP<oldClone&&h.HP<oldOwn&&p.pos==peerPos,
                            "actual clone-centered blast harms physical caster and actual owner: clone="+copy(h).HP+"/"+oldClone
                                    +" owner="+h.HP+"/"+oldOwn+" position="+copy(h).pos+"/"+c);
                    check(ff?p.HP<oldHP:p.HP==oldHP,ff?"bilateral opt-in native copied blast damage":"default FF opt-out protects peer from native copied blast");
                    exploded=true;
                }
            }
            check(exploded&&r.floor.map[grass]!=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.GRASS
                    &&p.pos==peerPos,"original clone-centered explosion destroys native grass");
        }
        static void explosive(CoopGeneratedRun r,Hero h,Hero p,Bundle v){
            ShadowCloneMoreGearSmoke.armor(r,p,0,null);
            int c=center(r);Rat rat=explosiveFixture(r,h,p,c);
            int unsafe=c-r.floor.width();
            com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing potion=
                    new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing();
            Heap heap=r.floor.drop(potion,unsafe);
            check(!com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.coopBlastAllowed(c),"native unsupported heap preflight");
            ShadowCloneSmoke.command(r,h,rat.pos);int peerHP=nextHit(r,h,rat);
            check(fuse(h)==100&&r.floor.heaps.get(unsafe)==heap&&heap.items.contains(potion)
                    &&p.HP==peerHP,"unsafe autonomous strike retains actual physical fuse and item, no silent destruction: fuse="+fuse(h)
                            +" heap="+(r.floor.heaps.get(unsafe)==heap)+" item="+heap.items.contains(potion)
                            +" peer HP="+p.HP+"/"+peerHP+" clone="+copy(h).pos+"/"+c+" enemy="+rat.pos);
            heap.remove(potion);r.party.refreshVision();
            waitBlast(r,h,p,rat,c,false);
            // Continue native actual strikes until a partial fuse exists;
            // persistence stores the exact physical enchantment, not a second fuse.
            for(int i=0;i<20&&fuse(h)==100;i++)nextHit(r,h,rat);
            check(fuse(h)>0&&fuse(h)<100,"actual original partial native weapon fuse");
            v.put("center",c);v.put("rat",rat.id());v.put("fuse",fuse(h));v.put("clone",copy(h).id());v.put("hp",copy(h).HP);
        }
        static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental geyserFixture(CoopGeneratedRun r,Hero h,Hero p,int c,boolean equip){
            if(equip)ShadowCloneCurseSmoke.weapon(r,h,30,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Pressurized());
            int w=r.floor.width();
            // Actual native dry cells permit two-cell pushes, including a
            // diagonal away from the center to the peer's west/south.
            for(int dy=-2;dy<=2;dy++)for(int dx=-2;dx<=3;dx++){
                int cell=c+dx+dy*w;
                if(r.floor.insideMap(cell)&&Actor.findChar(cell)==null)
                    ShadowCloneThirdGearSmoke.terrain(cell,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY);
            }
            Rat old=ShadowCloneAreaCurseSmoke.position(r,h,p,c);old.destroyWithoutRewards();
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental target=
                    new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental();
            target.pos=c+1;target.HP=target.HT=50000;target.state=target.PASSIVE;
            r.floor.mobs.add(target);Actor.add(target);Actor.rebaseCoopActor(target,600f);
            Blob fire=Blob.seed(c+1,20,FIRE);
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(fire);Actor.rebaseCoopActor(fire,600f);
            r.party.refreshVision();ShadowCloneAreaCurseSmoke.eyes(r,copy(h));ShadowCloneAreaCurseSmoke.eyes(r,target);
            return target;
        }
        static void waitGeyser(CoopGeneratedRun r,Hero h,Hero p,Mob target,int c,boolean ff){
            int original=target.pos,peerCell=p.pos,source=copy(h).pos;
            check(Blob.volumeAt(original,FIRE)>0&&r.floor.map[original]==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY,
                    "actual native Fire and dry starting cells");
            ShadowCloneSmoke.command(r,h,original);boolean geyser=false;
            for(int i=0;i<600&&!geyser;i++){
                Actor due=r.driver.due();int hp=target.HP,peerHP=p.HP;
                int slot=r.party.slotOf(h);long dealt=r.party.combatStats().run(slot).dealt,other=r.party.combatStats().run(1-slot).dealt;
                CoopWandAreaSmoke.next(r);
                if(r.floor.water[original]){
                    check(due==copy(h)&&target.HP<hp&&r.party.combatStats().run(slot).dealt>=dealt+hp-target.HP
                            &&r.party.combatStats().run(1-slot).dealt==other,
                            "native geyser actual physical clone hit and fiery enemy damage credited to owner");
                    check(ff?p.pos!=peerCell:p.pos==peerCell&&p.HP==peerHP,
                            ff?"FF opt-in allows real geyser peer knockback":"default FF opt-out protects peer on actual geyser actor tick");
                    geyser=true;
                }
            }
            check(geyser&&Blob.volumeAt(original,FIRE)==0&&target.pos!=original&&copy(h).pos!=source,
                    "native water extinguishes fire, pushes actual target and physical caster in opposite directions");

        }
        static void geyser(CoopGeneratedRun r,Hero h,Hero p,Bundle v){
            int c=center(r);Mob first=geyserFixture(r,h,p,c,true);waitGeyser(r,h,p,first,c,false);
            first.destroyWithoutRewards();r.party.refreshVision();
            CoopWandAreaSmoke.allowFriendlyFire(r);
            Mob second=geyserFixture(r,h,p,c,false);waitGeyser(r,h,p,second,c,true);
            v.put("center",c);v.put("target",second.id());v.put("targetCell",second.pos);v.put("peerCell",p.pos);
            v.put("clone",copy(h).id());v.put("damage",r.party.combatStats().run(r.party.slotOf(h)).dealt);
        }
        static void write(CoopGeneratedRun r,int seat,String path,String kind)throws Exception{
            ShadowCloneGearSmoke.configure(r,seat,false);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Bundle v=new Bundle();
            if("explosive".equals(kind))explosive(r,h,p,v);else geyser(r,h,p,v);
            Bundle root=r.checkpoint();root.put("shadow_burst_verify",v);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
            System.out.println("PASS original native copied "+kind+" physical source/FF seat="+seat);
        }
        static void read(int seat,String path,String kind)throws Exception{
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
                Bundle root=store.read(),v=root.getBundle("shadow_burst_verify");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    check(copy(h).id()==v.getInt("clone"),"same actual original clone after restart");
                    int c=v.getInt("center");
                    if("explosive".equals(kind)){
                        Rat rat=(Rat)Actor.findById(v.getInt("rat"));
                        check(EXPLOSIVE.isInstance(blade(h).enchantment)&&fuse(h)==v.getInt("fuse")&&copy(h).HP==v.getInt("hp")
                                &&!r.party.friendlyFire(),"fresh JVM original physical copied fuse, clone HP and FF opt-out");
                        CoopWandAreaSmoke.allowFriendlyFire(r);ShadowCloneSmoke.command(r,h,rat.pos);
                        waitBlast(r,h,p,rat,c,true);
                    }else{
                        Mob target=(Mob)Actor.findById(v.getInt("target"));
                        check(r.party.friendlyFire()&&target.pos==v.getInt("targetCell")&&p.pos==v.getInt("peerCell")
                                &&r.floor.water[c+1]&&r.party.combatStats().run(seat).dealt==v.getLong("damage"),
                                "fresh JVM exact native geyser terrain, actual target and peer displacement/attribution");
                        target.destroyWithoutRewards();r.party.refreshVision();CoopWandAreaSmoke.disableFriendlyFire(r,h);
                        Mob continued=geyserFixture(r,h,p,c,false);waitGeyser(r,h,p,continued,c,false);
                    }
                    System.out.println("PASS fresh JVM continued native copied "+kind+" seat="+seat);
                }
            }
        }
        public static int[] networkFixture(CoopGeneratedRun r,int seat,String kind){
            ShadowCloneGearSmoke.configure(r,seat,false);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int c=center(r);
            Mob target;
            if("explosive".equals(kind)){
                target=explosiveFixture(r,h,p,c);
                // The victim's tile is always inside the original adjacent
                // blast center, even if the summoned actor approaches on a
                // different legal side during network scheduling.
                ShadowCloneThirdGearSmoke.terrain(target.pos,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.GRASS);
            }else target=geyserFixture(r,h,p,c,true);
            r.party.refreshVision();
            return new int[]{target.pos,target.id(),target.pos,p.pos,p.HP,(int)r.party.combatStats().run(1-seat).taken};
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shadow-burst-"),"0.3.2fix1",1006);
            if("read".equals(args[1]))read(seat,args[2],kind);
            else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){write(r,seat,args[2],kind);}
        }
    }
    /** Existing admitted Rogue/DM400 cohort, genuine native starter artifacts,
     * production unblessed/lost marker and exact item-bound actor registry. */
    public static final class ArtifactLostRebindSmoke {
        static Hero hero(CoopGeneratedRun r,int seat){return r.party.heroes()[seat];}
        static com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact raw(Hero h){
            for(Item item:h.belongings)if(item instanceof CloakOfShadows||item instanceof InstructionTool)
                return (com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact)item;
            throw new AssertionError("actual equipped native cohort item");
        }
        static int charge(Hero h){Item a=raw(h);return a instanceof CloakOfShadows?((CloakOfShadows)a).coopCharge():((InstructionTool)a).coopCharge();}
        static Buff rechargeOrNull(Hero h){
            return raw(h) instanceof CloakOfShadows?h.buff(CloakOfShadows.cloakRecharge.class)
                    :h.buff(InstructionTool.toolRecharge.class);
        }
        static Buff recharge(Hero h){
            Buff b=rechargeOrNull(h);
            check(b!=null&&b.target==h&&Actor.findById(b.id())==b&&Actor.all().contains(b),
                    "actual cohort recharge owner/registry id="+(b==null?-1:b.id())+" lookup="+(b==null?"none":Actor.findById(b.id())));
            int count=0;
            for(Buff x:h.buffs())if(b.getClass()==x.getClass())count++;
            check(count==1,"exactly one native owner recharge actor");
            return b;
        }
        static boolean allowed(Hero h){Item a=raw(h);return a instanceof CloakOfShadows?((CloakOfShadows)a).coopCloakAllowed(h):((InstructionTool)a).coopToolAllowed(h);}
        static void connect(CoopGeneratedRun r){
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
        }
        static Kind kind(Hero h){return raw(h) instanceof CloakOfShadows?Kind.TOGGLE_CLOAK:Kind.DRONE_MAKE;}
        static void verify(CoopGeneratedRun r,int seat,String type){
            Hero h=hero(r,seat),p=hero(r,1-seat);Item a=raw(h),b=raw(p);
            check(h.heroClass==("cloak".equals(type)?HeroClass.ROGUE:HeroClass.DM400)
                    &&p.heroClass==("cloak".equals(type)?HeroClass.DM400:HeroClass.ROGUE)
                    &&h.belongings.artifact()==a&&p.belongings.artifact()==b&&h.quickSlots().getItem(0)==a
                    &&p.quickSlots().getItem(0)==b&&r.party.ownerOf(a)==h&&r.party.ownerOf(b)==p
                    &&allowed(h)&&allowed(p)&&recharge(h).id()!=recharge(p).id(),"actual admitted native starters / recharge / independent quick slots");
        }
        static void actArtifact(CoopGeneratedRun r,int seat){
            Hero h=hero(r,seat),peer=hero(r,1-seat);
            CoopTransitionSmoke.clearThreats(r);
            int center=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,center-1);CoopFirstShopSmoke.moveFixture(r,peer,center-w);
            int p=charge(peer),before=charge(h);
            int cost=raw(h) instanceof InstructionTool?((InstructionTool)raw(h)).coopProductionCost(h):0;
            CoopEquipmentSmoke.act(r,peer,kind(h),handle(r,h,raw(h)),0,false);
            CoopEquipmentSmoke.act(r,h,kind(h),handle(r,h,raw(h)),0,true);
            if(raw(h) instanceof CloakOfShadows){
                check(((CloakOfShadows)raw(h)).coopCloaked()&&h.invisible>0&&peer.invisible==0,
                        "actual owner cloak toggled; peer not cloaked");
            }else{
                check(charge(h)==before-cost&&InstructionTool.coopDrones(h).size()==1
                        &&InstructionTool.coopDrones(peer).isEmpty(),"actual native manufacture and single owner charge/drone");
            }
            check(charge(peer)==p,"no partner charge mutation");
        }
        static void write(CoopGeneratedRun r,int seat,String type,boolean hard,String destination)throws Exception{
            verify(r,seat,type);Hero h=hero(r,seat),p=hero(r,1-seat);
            CoopTransitionSmoke.clearThreats(r);int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,p,c-w);
            Item a=raw(h);int retired=recharge(h).id(),before=charge(h),pId=recharge(p).id(),pCharge=charge(p);
            check(new Ankh().collect(h.belongings.backpack),"controlled physical native unblessed ankh");
            for(ShieldBuff shield:h.buffs(ShieldBuff.class))shield.absorbDamage(shield.shielding());
            CoopUnblessedAscentSmoke.die(h);r.party.refreshVision();
            CoopUnblessedAscentSmoke.expectOffer(r,seat,false);r.checkpoint();
            // DM400 has a native starting tool but no primary weapon.
            // Choose the same two actual ordinary retained objects (armor
            // and waterskin) for either class, leaving the artifact dormant.
            CoopUnblessedAscentSmoke.seqChoice(r,seat,Kind.ANKH_CONFIRM,handle(r,h,h.belongings.armor()),
                    handle(r,h,h.belongings.getItem(Waterskin.class)));
            CoopUnblessedAscentSmoke.expire(r,seat);
            check(h.belongings.lostInventory()&&raw(h)==a&&charge(h)==before&&rechargeOrNull(h)==null
                    &&Actor.findById(retired)==null&&!allowed(h),"actual lost dormant physical item/charge, retired actor");
            CoopUnblessedAscentSmoke.marker(r,seat);
            check(recharge(p).id()==pId&&charge(p)==pCharge,"distinct surviving native artifact remains untouched");
            Bundle proof=new Bundle();proof.put("retired",retired);proof.put("charge",before);proof.put("peerId",pId);proof.put("peerCharge",pCharge);
            proof.put("hard",hard);Bundle root=r.checkpoint();root.put("artifact_lost",proof);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(destination))){store.write(root);}
        }
        static void recover(CoopGeneratedRun r,Bundle root,int seat,String type,boolean hard,String dest)throws Exception{
            Bundle proof=root.getBundle("artifact_lost");Hero h=hero(r,seat),p=hero(r,1-seat);Item a=raw(h);int retired=proof.getInt("retired");
            check(h.belongings.lostInventory()&&retired>0&&Actor.findById(retired)==null&&!allowed(h)
                    &&charge(h)==proof.getInt("charge")&&recharge(p).id()==proof.getInt("peerId")
                    &&charge(p)==proof.getInt("peerCharge")&&r.party.hardcore()==hard,"fresh JVM exact dormant and surviving artifact state");
            CoopUnblessedAscentSmoke.recover(r,seat);
            verify(r,seat,type);Buff re=recharge(h);
            check(raw(h)==a&&re.id()!=retired&&Actor.findById(retired)==null&&charge(h)==proof.getInt("charge"),
                    "actual recovered same physical item, new legitimate actor identity and no free charge");
            Bundle active=new Bundle();active.put("retired",retired);active.put("id",re.id());active.put("charge",charge(h));
            active.put("cooldown",re.cooldown());active.put("peerId",recharge(p).id());active.put("peerCharge",charge(p));
            Bundle state=r.checkpoint();state.put("artifact_back",active);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(dest))){store.write(state);}
        }
        public static void main(String[] args)throws Exception{
            String phase=args[0];int seat=Integer.parseInt(args[1]);String type=args[2];boolean hard=Boolean.parseBoolean(args[3]);
            String input=args[4];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-artifact-loss-"),"0.3.2fix1",1006);
            if("write".equals(phase)){
                HeroClass own="cloak".equals(type)?HeroClass.ROGUE:HeroClass.DM400,peer=own==HeroClass.ROGUE?HeroClass.DM400:HeroClass.ROGUE;
                try(CoopGeneratedRun r=CoopGeneratedRun.startProduction(123456789L,seat==0?own:peer,seat==1?own:peer,hard)){
                    connect(r);write(r,seat,type,hard,input);
                }
            }else{
                Bundle root;try(CoopRoomStore store=new CoopRoomStore(Paths.get(input))){root=store.read();}
                try(CoopGeneratedRun r=CoopGeneratedRun.restoreProduction(root)){
                    connect(r);CoopUnblessedProductionSmoke.origin(r.checkpoint());
                    if("recover".equals(phase))recover(r,root,seat,type,hard,args[5]);
                    else{
                        verify(r,seat,type);Bundle proof=root.getBundle("artifact_back");
                        Hero h=hero(r,seat),p=hero(r,1-seat);Buff re=recharge(h);
                        check(r.party.hardcore()==hard&&re.id()==proof.getInt("id")&&Actor.findById(proof.getInt("retired"))==null
                                &&Math.abs(re.cooldown()-proof.getFloat("cooldown"))<.001f&&charge(h)==proof.getInt("charge")
                                &&recharge(p).id()==proof.getInt("peerId")&&charge(p)==proof.getInt("peerCharge"),
                                "fresh exact native active actor deadline/charge");
                        actArtifact(r,seat);r.checkpoint();
                    }
                }
            }
            System.out.println("PASS admitted cohort artifact lost rebind "+phase+" "+type+" seat="+seat+" hardcore="+hard);
        }
    }

    /** Native actual admitted Light Cloak/Quick Tool inventory ownership and
     * kept/unselected LostBackpack recharge across fresh JVMs. */
    public static final class PackedArtifactLostSmoke {
        static Hero hero(CoopGeneratedRun r,int seat){return ArtifactLostRebindSmoke.hero(r,seat);}
        static Item raw(Hero h){return ArtifactLostRebindSmoke.raw(h);}
        static Buff recharge(Hero h){return ArtifactLostRebindSmoke.recharge(h);}
        static int charge(Hero h){return ArtifactLostRebindSmoke.charge(h);}
        static Talent talent(Hero h){return h.heroClass==HeroClass.ROGUE?Talent.LIGHT_CLOAK:Talent.QUICK_TOOL;}
        static boolean allowed(Hero h){return ArtifactLostRebindSmoke.allowed(h);}
        static void verify(CoopGeneratedRun r,int seat,boolean lost,boolean keep){
            Hero h=hero(r,seat),p=hero(r,1-seat);Item item=raw(h);
            check(h.belongings.lostInventory()==lost&&h.rawTalentPoints(talent(h))==3
                    &&!item.isEquipped(h)&&h.belongings.backpack.contains(item)
                    &&r.party.ownerOf(item)==h&&!p.belongings.contains(item)
                    &&allowed(h)==!lost,"actual native talent, physical backpack custody and lost action gate");
            recharge(p);
            if(!lost||keep)recharge(h);
            else check(ArtifactLostRebindSmoke.rechargeOrNull(h)==null,"dormant backpack may not have an orphan native recharge");
            if(lost)check(item.keptThroughLostInventory(h)==keep,"native retained item choice");
        }
        static void train(CoopGeneratedRun r,int seat){
            Hero h=hero(r,seat);CoopTransitionSmoke.clearThreats(r);h.upLevel(19);
            int original=Dungeon.depth;Dungeon.depth=10;
            try{
                check(r.party.ledger().registerBoss(10,0,77998),"controlled native boss receipt");
                TengusMask mask=new TengusMask();r.floor.drop(mask,h.pos);r.party.refreshVision();
                int id=-1;
                for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(seat).visibleHeaps)
                    if(heap.cell==h.pos&&heap.image==mask.image())id=heap.itemHandle;
                check(id>0,"actual physical native mastery");
                CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,id,0,true);
            }finally{Dungeon.depth=original;}
            HeroSubClass mastery=h.heroClass==HeroClass.ROGUE?HeroSubClass.FREERUNNER:HeroSubClass.AT400;
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,mastery.ordinal()+1,0,true);
            check(h.subClass==mastery,"actual accepted native mastery");
            for(int rank=0;rank<3;rank++)CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,talent(h).ordinal()+1,rank,true);
            Item a=raw(h);CoopEquipmentSmoke.remove(r,h,a);verify(r,seat,false,false);
        }
        static void write(CoopGeneratedRun r,int seat,boolean keep,String dest)throws Exception{
            Hero h=hero(r,seat),p=hero(r,1-seat);train(r,seat);
            CoopTransitionSmoke.clearThreats(r);int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,p,c-w);
            check(new Ankh().collect(h.belongings.backpack),"controlled actual unblessed Ankh");
            Item item=raw(h);int retired=recharge(h).id(),before=charge(h),pId=recharge(p).id(),pCharge=charge(p);
            for(ShieldBuff shield:h.buffs(ShieldBuff.class))shield.absorbDamage(shield.shielding());
            CoopUnblessedAscentSmoke.die(h);r.party.refreshVision();CoopUnblessedAscentSmoke.expectOffer(r,seat,false);
            CoopUnblessedAscentSmoke.seqChoice(r,seat,Kind.ANKH_CONFIRM,
                    handle(r,h,keep?item:h.belongings.getItem(Waterskin.class)),handle(r,h,h.belongings.armor()));
            CoopUnblessedAscentSmoke.expire(r,seat);CoopUnblessedAscentSmoke.marker(r,seat);
            verify(r,seat,true,keep);
            check(raw(h)==item&&charge(h)==before&&Actor.findById(retired)==null
                    &&recharge(p).id()==pId&&charge(p)==pCharge,"actual original charge, retired native actor, and surviving partner");
            Bundle proof=new Bundle();proof.put("retired",retired);proof.put("charge",before);proof.put("peerId",pId);proof.put("peerCharge",pCharge);
            if(keep){Buff a=recharge(h);proof.put("id",a.id());proof.put("cooldown",a.cooldown());check(a.id()!=retired,"legitimate retained actor");}
            Bundle root=r.checkpoint();root.put("packed",proof);try(CoopRoomStore store=new CoopRoomStore(Paths.get(dest))){store.write(root);}
        }
        static void recover(CoopGeneratedRun r,Bundle root,int seat,boolean keep,String dest)throws Exception{
            Hero h=hero(r,seat),p=hero(r,1-seat);Item a=raw(h);Bundle saved=root.getBundle("packed");int retired=saved.getInt("retired");
            verify(r,seat,true,keep);
            check(retired>0&&Actor.findById(retired)==null&&charge(h)==saved.getInt("charge")
                    &&recharge(p).id()==saved.getInt("peerId")&&charge(p)==saved.getInt("peerCharge"),"fresh JVM actual charge, retired actor, peer");
            if(keep)check(recharge(h).id()==saved.getInt("id")&&Math.abs(recharge(h).cooldown()-saved.getFloat("cooldown"))<.001f,
                    "fresh JVM legitimate retained exact native actor deadline");
            CoopUnblessedAscentSmoke.recover(r,seat);verify(r,seat,false,false);
            Buff actor=recharge(h);
            check(raw(h)==a&&charge(h)==saved.getInt("charge")&&Actor.findById(retired)==null
                    &&actor.id()!=retired&&(!keep||actor.id()==saved.getInt("id")),"native original object, proper kept/new actor after actual marker");
            saved.put("id",actor.id());saved.put("cooldown",actor.cooldown());Bundle state=r.checkpoint();state.put("packed",saved);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(dest))){store.write(state);}
        }
        public static void main(String[] args)throws Exception{
            String phase=args[0];int seat=Integer.parseInt(args[1]);String type=args[2];boolean hard=Boolean.parseBoolean(args[3]);
            boolean keep=Boolean.parseBoolean(args[4]);String path=args[5];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-packed-artifact-loss-"),"0.3.2fix1",1006);
            if("write".equals(phase)){
                HeroClass own="cloak".equals(type)?HeroClass.ROGUE:HeroClass.DM400,peer=own==HeroClass.ROGUE?HeroClass.DM400:HeroClass.ROGUE;
                try(CoopGeneratedRun r=CoopGeneratedRun.startProduction(123456789L,seat==0?own:peer,seat==1?own:peer,hard)){
                    ArtifactLostRebindSmoke.connect(r);write(r,seat,keep,path);
                }
            }else{
                Bundle root;try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){root=store.read();}
                try(CoopGeneratedRun r=CoopGeneratedRun.restoreProduction(root)){
                    ArtifactLostRebindSmoke.connect(r);check(r.party.hardcore()==hard,"native saved mode");
                    if("recover".equals(phase))recover(r,root,seat,keep,args[6]);
                    else{
                        Hero h=hero(r,seat),p=hero(r,1-seat);Bundle saved=root.getBundle("packed");Buff actor=recharge(h);
                        verify(r,seat,false,false);check(actor.id()==saved.getInt("id")&&Math.abs(actor.cooldown()-saved.getFloat("cooldown"))<.001f
                                &&charge(h)==saved.getInt("charge")&&Actor.findById(saved.getInt("retired"))==null
                                &&recharge(p).id()==saved.getInt("peerId")&&charge(p)==saved.getInt("peerCharge"),
                                "actual fresh active backpack actor deadline and charge; peer unchanged");
                        ArtifactLostRebindSmoke.actArtifact(r,seat);r.checkpoint();
                    }
                }
            }
            System.out.println("PASS admitted actual packed artifact "+phase+" "+type+" seat="+seat+" hardcore="+hard+" keep="+keep);
        }
    }

    /** Isolated actual factory admission proof: native D1/D2, no diagnostic
     * item manufacture, no rank or skill gate expansion. */
    public static final class NinjaProductionPathSmoke {
        static final long SEED=123456789L;
        static Hero hero(CoopGeneratedRun r,int seat){return r.party.heroes()[seat];}
        public static Shuriken_Box box(Hero h){return h.belongings.getItem(Shuriken_Box.class);}
        static Buff recharge(Hero h){
            java.util.Set<Shuriken_Box.shurikenRecharge> buffs=h.buffs(Shuriken_Box.shurikenRecharge.class);
            check(buffs.size()==1,"exactly one native recharge actor for entitled hero");
            Buff b=buffs.iterator().next();
            check(b.target==h&&Actor.findById(b.id())==b&&Actor.all().contains(b),
                    "native item-bound actor actual owner/registry, id="+b.id()+" lookup="+Actor.findById(b.id()));
            return b;
        }
        public static CoopGeneratedRun start(int seat,boolean dual,boolean hard){
            return CoopGeneratedRun.startProduction(SEED,
                    seat==0||dual?HeroClass.NINJA:HeroClass.WARRIOR,
                    seat==1||dual?HeroClass.NINJA:HeroClass.MAGE,hard);
        }
        static void connect(CoopGeneratedRun r){
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
        }
        public static void initial(CoopGeneratedRun r,int seat,boolean dual,boolean hard){
            check(Dungeon.depth==1&&r.party.hardcore()==hard&&r.party.bothActive(),"actual production D1 and selected mode");
            CoopUnblessedProductionSmoke.origin(r.checkpoint());
            verify(r,seat,dual);
            for(int i=0;i<2;i++)if(i==seat||dual)
                check(hero(r,i).lvl==1&&box(hero(r,i)).coopCharge()==10&&box(hero(r,i)).coopSoftCap()==5,
                        "unchanged original level-1 ten-charge starter box");
            // claimArtifact returns false without changing the pool if the
            // native starter already reserved the globally unique reward.
            check(!Generator.claimArtifact(Shuriken_Box.class),"two starters cannot create a third random artifact claim");
        }
        static void verify(CoopGeneratedRun r,int seat,boolean dual){
            for(int i=0;i<2;i++){
                Hero h=hero(r,i),p=hero(r,1-i);
                if(i==seat||dual){
                    Shuriken_Box b=box(h);
                    check(h.heroClass==HeroClass.NINJA&&h.subClass==HeroSubClass.NONE&&h.armorAbility==null
                            &&h.belongings.weapon instanceof Wakizashi&&h.belongings.artifact==b
                            &&b!=null&&b.isIdentified()&&h.quickSlots().getItem(0)==b
                            &&r.party.ownerOf(b)==h&&!p.belongings.contains(b)
                            &&b.coopThrowAllowed(h)&&!b.coopThrowAllowed(p),
                            "actual native starter weapon/unique artifact/quickslot and owner-only authorization, seat="+i);
                    recharge(h);
                }else check(h.heroClass==(i==0?HeroClass.WARRIOR:HeroClass.MAGE)&&box(h)==null
                        &&h.buff(Shuriken_Box.shurikenRecharge.class)==null,
                        "ordinary companion cannot obtain a foreign starter or recharge actor");
            }
            if(dual)check(box(hero(r,0))!=box(hero(r,1))
                    &&recharge(hero(r,0)).id()!=recharge(hero(r,1)).id(),"independent physical boxes and scheduler ids");
        }
        static void frames(CoopGeneratedRun r){
            for(int i=0;i<2;i++){
                CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(
                        r.driver.journal().snapshot(i),true,r.party.inputs().lastSequence(i))),i);
            }
        }
        static int empty(CoopGeneratedRun r,Hero h){
            Shuriken_Box b=box(h);
            for(int c=0;c<r.floor.length();c++)if(r.floor.passable[c]&&Actor.findChar(c)==null
                    &&r.floor.heaps.get(c)==null&&r.floor.traps.get(c)==null&&b.coopCanThrow(h,c))return c;
            throw new AssertionError("native visible empty aim fixture");
        }
        public static int enemyFixture(CoopGeneratedRun r,int seat){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=hero(r,seat),p=hero(r,1-seat);
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,p,c-w);
            Rat target=CoopWandAreaSmoke.rat(r,c,500,500);
            target.state=target.PASSIVE;r.party.refreshVision();
            return c;
        }
        static void actualThrow(CoopGeneratedRun r,int seat,boolean dual){
            Hero h=hero(r,seat),p=hero(r,1-seat);Shuriken_Box b=box(h),other=box(p);
            int c=enemyFixture(r,seat),otherCharge=dual?other.coopCharge():-1;
            CoopEquipmentSmoke.act(r,p,Kind.THROW_SHURIKEN,handle(r,h,b),c,false);
            if(dual)CoopEquipmentSmoke.act(r,h,Kind.THROW_SHURIKEN,handle(r,p,other),c,false);
            CoopEquipmentSmoke.act(r,h,Kind.THROW_SHURIKEN,handle(r,h,b),p.pos,false);
            Rat target=(Rat)Actor.findChar(c);
            int old=b.coopCharge(),hp=target.HP;
            Buff.affect(h,LuckyCoin.LuckyStrikeTracker.class,10);
            long dealt=r.party.combatStats().run(seat).dealt,pDealt=r.party.combatStats().run(1-seat).dealt;
            CoopEquipmentSmoke.act(r,h,Kind.THROW_SHURIKEN,handle(r,h,b),c,true);
            check(target.HP<hp&&b.coopCharge()==old-1
                    &&r.party.combatStats().run(seat).dealt-dealt==hp-target.HP
                    &&r.party.combatStats().run(1-seat).dealt==pDealt&&(!dual||other.coopCharge()==otherCharge),
                    "native actual charge, enemy hit and owner-only damage/foreign denial");
            target.destroyWithoutRewards();r.party.refreshVision();
        }
        static void naturalRecharge(CoopGeneratedRun r,int seat,boolean dual){
            Hero h=hero(r,seat),p=hero(r,1-seat);Shuriken_Box b=box(h),other=box(p);
            int peer=dual?other.coopCharge():-1,identity=recharge(h).id();
            while(b.coopCharge()>=b.coopSoftCap()){
                int before=b.coopCharge();CoopEquipmentSmoke.act(r,h,Kind.THROW_SHURIKEN,handle(r,h,b),empty(r,h),true);
                check(b.coopCharge()==before-1,"native empty cast spends one genuine starting charge");
            }
            int before=b.coopCharge();float t=Actor.absoluteTime();
            for(int n=0;b.coopCharge()==before;n++){
                check(n<100,"native real timed recharge below soft cap");
                CoopEquipmentSmoke.act(r,h,Kind.WAIT,-1,0,true);
            }
            check(b.coopCharge()==before+1&&Actor.absoluteTime()>t&&recharge(h).id()==identity
                    &&(!dual||other.coopCharge()==peer),
                    "original scheduled recharge increases only own charge with same actor id");
        }
        static Bundle proof(CoopGeneratedRun r,int seat,boolean dual,boolean hard){
            Bundle b=new Bundle();b.put("depth",Dungeon.depth);b.put("hard",hard);
            for(int i=0;i<2;i++)if(i==seat||dual){
                Hero h=hero(r,i);Buff re=recharge(h);b.put("id"+i,re.id());b.put("charge"+i,box(h).coopCharge());
                b.put("cooldown"+i,re.cooldown());b.put("level"+i,box(h).level());
            }
            Bundle root=r.checkpoint();root.put("ninja_production",b);return root;
        }
        static void restoreVerify(CoopGeneratedRun r,Bundle root,int seat,boolean dual,boolean hard){
            Bundle b=root.getBundle("ninja_production");
            check(Dungeon.depth==b.getInt("depth")&&r.party.hardcore()==hard&&b.getBoolean("hard")==hard,
                    "actual saved floor and selected vision mode");
            verify(r,seat,dual);
            for(int i=0;i<2;i++)if(i==seat||dual){
                Hero h=hero(r,i);Buff re=recharge(h);
                check(re.id()==b.getInt("id"+i)&&Math.abs(re.cooldown()-b.getFloat("cooldown"+i))<.001f
                        &&box(h).coopCharge()==b.getInt("charge"+i)&&box(h).level()==b.getInt("level"+i),
                        "new JVM exact actual charge, level, recharge actor identity and deadline");
            }
            CoopUnblessedProductionSmoke.origin(r.checkpoint());frames(r);
        }
        static void save(CoopGeneratedRun r,String path,int seat,boolean dual,boolean hard)throws Exception{
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(proof(r,seat,dual,hard));}
        }
        static Shuriken_Box rawBox(Hero h){
            for(Item item:h.belongings)if(item instanceof Shuriken_Box)return (Shuriken_Box)item;
            throw new AssertionError("physical locked starter box");
        }
        static Bundle lossProof(CoopGeneratedRun r,int seat,boolean dual,boolean hard){
            Hero h=hero(r,seat);Shuriken_Box b=rawBox(h);
            check(h.belongings.lostInventory()&&box(h)==null&&!b.coopThrowAllowed(h)
                    &&h.buff(Shuriken_Box.shurikenRecharge.class)==null,
                    "unselected physical box dormant without recharge during LostInventory");
            Bundle proof=new Bundle();
            proof.put("boxCharge",b.coopCharge());proof.put("hard",hard);
            if(dual){
                Hero peer=hero(r,1-seat);proof.put("peerCharge",box(peer).coopCharge());proof.put("peerId",recharge(peer).id());
            }
            Bundle root=r.checkpoint();root.put("ninja_loss",proof);return root;
        }
        static void lose(CoopGeneratedRun r,int seat,boolean dual,boolean hard,String path)throws Exception{
            Hero h=hero(r,seat),p=hero(r,1-seat);
            CoopTransitionSmoke.clearThreats(r);
            // The original native entrance is intentionally not a valid
            // LostBackpack tile. Use an ordinary adjacent safe square.
            int cell=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,cell-1);CoopFirstShopSmoke.moveFixture(r,p,cell-w);
            check(new Ankh().collect(h.belongings.backpack),"controlled one physical native unblessed Ankh");
            Shuriken_Box original=box(h);
            int charge=original.coopCharge(),oldId=recharge(h).id(),peerCharge=dual?box(p).coopCharge():-1,peerId=dual?recharge(p).id():-1;
            // Ensure the controlled lethal boundary cannot fail due to incidental shields.
            for(ShieldBuff shield:h.buffs(ShieldBuff.class))shield.absorbDamage(shield.shielding());
            CoopUnblessedAscentSmoke.die(h);r.party.refreshVision();
            CoopUnblessedAscentSmoke.expectOffer(r,seat,false);
            CoopUnblessedAscentSmoke.confirm(r,seat,-1,false);
            CoopUnblessedAscentSmoke.expire(r,seat);
            check(r.party.life(seat)==CoopParty.Life.ACTIVE&&rawBox(h)==original
                    &&original.coopCharge()==charge&&h.belongings.getItem(Ankh.class)==null,
                    "actual consumed unblessed ankh retains dormant physical box with charge");
            CoopUnblessedAscentSmoke.marker(r,seat);
            if(dual)check(box(p).coopCharge()==peerCharge&&recharge(p).id()==peerId,"peer untouched by actual owner resurrection");
            check(Actor.findById(oldId)==null,"actual death retires the old recharge actor identity");
            frames(r);Bundle saved=lossProof(r,seat,dual,hard);saved.getBundle("ninja_loss").put("retiredId",oldId);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(saved);}
        }
        static void recover(CoopGeneratedRun r,Bundle root,int seat,boolean dual,boolean hard){
            Bundle proof=root.getBundle("ninja_loss");Hero h=hero(r,seat),p=hero(r,1-seat);
            check(Dungeon.depth==2&&r.party.hardcore()==hard&&proof.getBoolean("hard")==hard,"persisted D2/mode while lost");
            Shuriken_Box stored=rawBox(h);
            lossProof(r,seat,dual,hard);check(stored.coopCharge()==proof.getInt("boxCharge")
                    &&proof.getInt("retiredId")>0&&Actor.findById(proof.getInt("retiredId"))==null,"exact fresh JVM dormant charge, no retired recharge actor");
            if(dual)check(box(p).coopCharge()==proof.getInt("peerCharge")&&recharge(p).id()==proof.getInt("peerId"),
                    "fresh JVM peer unchanged");
            CoopUnblessedAscentSmoke.recover(r,seat);
            verify(r,seat,dual);
            check(box(h)==stored&&stored.coopCharge()==proof.getInt("boxCharge")
                    &&recharge(h).id()!=proof.getInt("retiredId")&&Actor.findById(proof.getInt("retiredId"))==null,
                    "original marker rebinds same object, creates legitimate new recharge identity, no free charge");
            actualThrow(r,seat,dual);frames(r);
        }
        public static void main(String[] args)throws Exception{
            String phase=args[0];int seat=Integer.parseInt(args[1]);boolean dual=Boolean.parseBoolean(args[2]);
            boolean hard=Boolean.parseBoolean(args[3]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ninja-production-"),"0.3.2fix1",1006);
            if("write".equals(phase)){
                try(CoopGeneratedRun r=start(seat,dual,hard)){
                    connect(r);initial(r,seat,dual,hard);actualThrow(r,seat,dual);naturalRecharge(r,seat,dual);
                    if(dual)actualThrow(r,1-seat,true);
                    frames(r);save(r,args[4],seat,dual,hard);
                }
            }else{
                Bundle root;try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[4]))){root=store.read();}
                try(CoopGeneratedRun r=CoopGeneratedRun.restoreProduction(root)){
                    connect(r);
                    if("recover".equals(phase)){recover(r,root,seat,dual,hard);save(r,args[5],seat,dual,hard);}
                    else{
                    restoreVerify(r,root,seat,dual,hard);
                    if("lose".equals(phase))lose(r,seat,dual,hard,args[5]);
                    else if("migrate".equals(phase)){
                        Hero h=hero(r,seat);Shuriken_Box b=box(h);int id=recharge(h).id();
                        check(Dungeon.depth==1,"genuine D1 before migration");
                        CoopTransitionSmoke.clearThreats(r);CoopFirstShopSmoke.descend(r);
                        check(Dungeon.depth==2&&box(h)==b&&recharge(h).id()==id,"native D1->D2 with same physical object/actor");
                        verify(r,seat,dual);frames(r);save(r,args[5],seat,dual,hard);
                    }else{
                        check(Dungeon.depth==2,"fresh JVM actual D2");
                        actualThrow(r,seat,dual);frames(r);
                    }
                    }
                }
            }
            System.out.println("PASS Ninja actual production D1/D2 "+phase+" seat="+seat+" dual="+dual+" hardcore="+hard);
        }
    }

    /** Actual Ninja legal mastery and LIGHT_BOX backpack reactivation.
     * D2 geometry and boss-receipt/level are controlled; all native choice,
     * equip, throwing, loss and marker operations remain authoritative. */
    public static final class NinjaLightBoxLossSmoke {
        static void train(CoopGeneratedRun r,int seat){
            Hero h=NinjaProductionPathSmoke.hero(r,seat);
            CoopTransitionSmoke.clearThreats(r);h.upLevel(19);
            int original=Dungeon.depth;
            try{
                Dungeon.depth=10;
                check(r.party.ledger().registerBoss(10,0,77997),"controlled genuine mask receipt");
                TengusMask mask=new TengusMask();r.floor.drop(mask,h.pos);r.party.refreshVision();
                int handle=-1;
                for(CoopWorldJournal.HeapView row:r.driver.journal().snapshot(seat).visibleHeaps)
                    if(row.cell==h.pos&&row.image==mask.image())handle=row.itemHandle;
                check(handle>0,"actual physical native mastery");
                CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,handle,0,true);
            }finally{Dungeon.depth=original;}
            check(r.party.masteryUnlocked(),"actual mask pickup");
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.TATTEKI_NINJA.ordinal()+1,0,true);
            check(h.subClass==HeroSubClass.TATTEKI_NINJA&&CoopNinjaSmoke.gun(h)!=null,"actual native chosen mastery kit");
            for(int rank=0;rank<3;rank++)CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,Talent.LIGHT_BOX.ordinal()+1,rank,true);
            Shuriken_Box b=NinjaProductionPathSmoke.box(h);Buff recharge=NinjaProductionPathSmoke.recharge(h);
            CoopEquipmentSmoke.remove(r,h,b);
            Buff backpack=NinjaProductionPathSmoke.recharge(h);
            // Native Shuriken doUnequip detaches the old equipped actor and
            // activates the backpack one; both must never remain registered.
            check(h.rawTalentPoints(Talent.LIGHT_BOX)==3&&h.belongings.backpack.contains(b)&&!b.isEquipped(h)
                    &&backpack!=recharge&&Actor.findById(recharge.id())==null&&b.coopThrowAllowed(h),
                    "native actual LIGHT_BOX rank, legitimate new backpack actor and no orphan");
            int charge=b.coopCharge();
            CoopEquipmentSmoke.act(r,h,Kind.THROW_SHURIKEN,handle(r,h,b),NinjaProductionPathSmoke.empty(r,h),true);
            check(b.coopCharge()==charge-1,"actual native backpack throw before death");
        }
        static void verify(CoopGeneratedRun r,int seat,boolean dual){
            Hero h=NinjaProductionPathSmoke.hero(r,seat),p=NinjaProductionPathSmoke.hero(r,1-seat);
            Shuriken_Box b=NinjaProductionPathSmoke.box(h);
            check(h.subClass==HeroSubClass.TATTEKI_NINJA&&h.heroClass==HeroClass.NINJA
                    &&h.rawTalentPoints(Talent.LIGHT_BOX)==3&&CoopNinjaSmoke.gun(h)!=null
                    &&h.belongings.backpack.contains(b)&&!b.isEquipped(h)&&h.quickSlots().getItem(0)==b
                    &&b.coopThrowAllowed(h)&&!b.coopThrowAllowed(p)&&r.party.ownerOf(b)==h,
                    "persisted actual native rank, personal source and original private quick slot");
            NinjaProductionPathSmoke.recharge(h);
            if(dual)check(NinjaProductionPathSmoke.box(p).isEquipped(p)
                    &&NinjaProductionPathSmoke.box(p)!=b&&NinjaProductionPathSmoke.recharge(p).target==p,
                    "peer stays unchanged actual equipped starter");
        }
        static void recover(CoopGeneratedRun r,Bundle root,int seat,boolean dual,boolean hard,String dest)throws Exception{
            Hero h=NinjaProductionPathSmoke.hero(r,seat),p=NinjaProductionPathSmoke.hero(r,1-seat);
            Bundle proof=root.getBundle("ninja_loss");int retired=proof.getInt("retiredId");
            Shuriken_Box b=NinjaProductionPathSmoke.rawBox(h);
            NinjaProductionPathSmoke.lossProof(r,seat,dual,hard);
            check(retired>0&&Actor.findById(retired)==null&&b.coopCharge()==proof.getInt("boxCharge")
                    &&h.rawTalentPoints(Talent.LIGHT_BOX)==3,"fresh JVM actual dormant backpack rank/charge");
            if(dual)check(NinjaProductionPathSmoke.recharge(p).id()==proof.getInt("peerId")
                    &&NinjaProductionPathSmoke.box(p).coopCharge()==proof.getInt("peerCharge"),"untouched active partner");
            CoopUnblessedAscentSmoke.recover(r,seat);
            verify(r,seat,dual);
            check(NinjaProductionPathSmoke.box(h)==b&&b.coopCharge()==proof.getInt("boxCharge")
                    &&NinjaProductionPathSmoke.recharge(h).id()!=retired&&Actor.findById(retired)==null,
                    "native marker activates new valid actor on same unbound box, charge preserved");
            NinjaProductionPathSmoke.save(r,dest,seat,dual,hard);
        }
        static void keepLoss(CoopGeneratedRun r,int seat,boolean dual,boolean hard,String path)throws Exception{
            Hero h=NinjaProductionPathSmoke.hero(r,seat),p=NinjaProductionPathSmoke.hero(r,1-seat);
            CoopTransitionSmoke.clearThreats(r);int cell=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,cell-1);CoopFirstShopSmoke.moveFixture(r,p,cell-w);
            check(new Ankh().collect(h.belongings.backpack),"actual physical Ankh for native keep choice");
            Shuriken_Box b=NinjaProductionPathSmoke.box(h);
            int charge=b.coopCharge(),retired=NinjaProductionPathSmoke.recharge(h).id();
            int pCharge=dual?NinjaProductionPathSmoke.box(p).coopCharge():-1;
            int pId=dual?NinjaProductionPathSmoke.recharge(p).id():-1;
            for(ShieldBuff shield:h.buffs(ShieldBuff.class))shield.absorbDamage(shield.shielding());
            CoopUnblessedAscentSmoke.die(h);r.party.refreshVision();
            CoopUnblessedAscentSmoke.expectOffer(r,seat,false);
            CoopUnblessedAscentSmoke.seqChoice(r,seat,Kind.ANKH_CONFIRM,handle(r,h,b),handle(r,h,h.belongings.armor()));
            CoopUnblessedAscentSmoke.expire(r,seat);CoopUnblessedAscentSmoke.marker(r,seat);
            check(h.belongings.lostInventory()&&NinjaProductionPathSmoke.box(h)==b&&b.keptThroughLostInventory(h)
                    &&b.coopCharge()==charge&&!b.coopThrowAllowed(h)&&Actor.findById(retired)==null,
                    "actual native retained backpack choice active recharge but blocked lost action");
            if(dual)check(NinjaProductionPathSmoke.box(p).coopCharge()==pCharge&&NinjaProductionPathSmoke.recharge(p).id()==pId,
                    "native loss does not mutate surviving partner");
            Bundle root=NinjaProductionPathSmoke.proof(r,seat,dual,hard);
            root.getBundle("ninja_production").put("retired",retired);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
        }
        static void keepRecover(CoopGeneratedRun r,Bundle root,int seat,boolean dual,boolean hard,String dest)throws Exception{
            Hero h=NinjaProductionPathSmoke.hero(r,seat);Shuriken_Box b=NinjaProductionPathSmoke.rawBox(h);
            Bundle proof=root.getBundle("ninja_production");int id=proof.getInt("id"+seat),retired=proof.getInt("retired");
            check(h.belongings.lostInventory()&&NinjaProductionPathSmoke.box(h)==b&&b.keptThroughLostInventory(h)
                    &&!b.coopThrowAllowed(h)&&retired>0&&id!=retired&&Actor.findById(retired)==null,
                    "fresh JVM legally kept native backpack object with no retired actor");
            for(int i=0;i<2;i++)if(i==seat||dual){
                Hero owner=NinjaProductionPathSmoke.hero(r,i);Buff actor=NinjaProductionPathSmoke.recharge(owner);
                check(actor.id()==proof.getInt("id"+i)&&Math.abs(actor.cooldown()-proof.getFloat("cooldown"+i))<.001f
                        &&NinjaProductionPathSmoke.box(owner).coopCharge()==proof.getInt("charge"+i),
                        "exact retained and surviving actor identities, native deadlines and charges");
            }
            CoopUnblessedAscentSmoke.recover(r,seat);verify(r,seat,dual);
            check(NinjaProductionPathSmoke.box(h)==b&&NinjaProductionPathSmoke.recharge(h).id()==id
                    &&b.coopCharge()==proof.getInt("charge"+seat)&&Actor.findById(retired)==null,
                    "actual marker preserves legitimately retained active recharge actor without duplicates/free charge");
            NinjaProductionPathSmoke.save(r,dest,seat,dual,hard);
        }
        public static void main(String[] args)throws Exception{
            String phase=args[0];int seat=Integer.parseInt(args[1]);boolean dual=Boolean.parseBoolean(args[2]);
            boolean hard=Boolean.parseBoolean(args[3]);String path=args[4];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ninja-light-box-loss-"),"0.3.2fix1",1006);
            Bundle root;try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){root=store.read();}
            try(CoopGeneratedRun r=CoopGeneratedRun.restoreProduction(root)){
                NinjaProductionPathSmoke.connect(r);
                check(Dungeon.depth==2&&r.party.hardcore()==hard,"actual production D2 and mode");
                if("lose".equals(phase)||"keep-write".equals(phase)){
                    NinjaProductionPathSmoke.restoreVerify(r,root,seat,dual,hard);train(r,seat);
                    verify(r,seat,dual);
                    if("keep-write".equals(phase))keepLoss(r,seat,dual,hard,args[5]);
                    else NinjaProductionPathSmoke.lose(r,seat,dual,hard,args[5]);
                }else if("keep-recover".equals(phase))keepRecover(r,root,seat,dual,hard,args[5]);
                else if("recover".equals(phase))recover(r,root,seat,dual,hard,args[5]);
                else{
                    verify(r,seat,dual);Bundle b=root.getBundle("ninja_production");
                    for(int i=0;i<2;i++)if(i==seat||dual){
                        Hero h=NinjaProductionPathSmoke.hero(r,i);Buff actor=NinjaProductionPathSmoke.recharge(h);
                        check(actor.id()==b.getInt("id"+i)&&Math.abs(actor.cooldown()-b.getFloat("cooldown"+i))<.001f
                                &&NinjaProductionPathSmoke.box(h).coopCharge()==b.getInt("charge"+i),
                                "actual fresh JVM exact reactivated backpack id/deadline/charge");
                    }
                    NinjaProductionPathSmoke.actualThrow(r,seat,dual);NinjaProductionPathSmoke.frames(r);r.checkpoint();
                }
            }
            System.out.println("PASS Ninja actual LIGHT_BOX backpack loss "+phase+" seat="+seat+" dual="+dual+" hardcore="+hard);
        }
    }

}
