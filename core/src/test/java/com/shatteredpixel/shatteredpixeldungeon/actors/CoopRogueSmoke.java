package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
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
}
