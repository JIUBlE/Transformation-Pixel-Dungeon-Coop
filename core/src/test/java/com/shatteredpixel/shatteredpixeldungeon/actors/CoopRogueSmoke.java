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
}
