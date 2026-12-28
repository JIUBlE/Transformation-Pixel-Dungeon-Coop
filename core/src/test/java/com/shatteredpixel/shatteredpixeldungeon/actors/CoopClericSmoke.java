package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Cudgel;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import com.watabou.utils.Bundle;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;

public final class CoopClericSmoke {
    static HolyTome tome(Hero h){
        check(h.heroClass==HeroClass.CLERIC&&h.belongings.weapon instanceof Cudgel&&h.belongings.artifact instanceof HolyTome
                &&h.quickSlots().getItem(0)==h.belongings.artifact,"native Cleric starter");
        return (HolyTome)h.belongings.artifact;
    }
    static HolyTome.TomeRecharge charger(Hero h){
        HolyTome.TomeRecharge c=h.buff(HolyTome.TomeRecharge.class);
        check(c!=null&&c.target==h&&h.buffs(HolyTome.TomeRecharge.class).size()==1,"one personal tome actor");
        return c;
    }
    static Bundle itemState(HolyTome t){Bundle b=new Bundle();t.storeInBundle(b);return b;}
    static void cast(CoopGeneratedRun r,Hero h,Kind k,int cell,boolean valid){
        CoopEquipmentSmoke.act(r,h,k,handle(r,h,tome(h)),cell,valid);
        if(valid){
            CoopWorldJournal.Frame frame=r.driver.journal().snapshot(r.party.slotOf(h));
            check(frame.event.kind==k&&frame.event.actorId==h.id()&&frame.event.targetCell==cell,"actual spell event");
        }
    }
    static void run(CoopGeneratedRun r,int slot){
        Hero h=r.party.heroes()[slot],other=r.party.heroes()[1-slot];
        HolyTome a=tome(h),b=tome(other);HolyTome.TomeRecharge ac=charger(h),bc=charger(other);
        check(a!=b&&ac!=bc&&a.coopCharge()==3&&b.coopCharge()==3,"independent starting lore and charges");
        int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
        CoopFirstShopSmoke.moveFixture(r,h,c);CoopFirstShopSmoke.moveFixture(r,other,c+w);
        Rat rat=CoopWandAreaSmoke.rat(r,c+2,500,500);
        CoopEquipmentSmoke.act(r,other,Kind.GUIDING_LIGHT,handle(r,h,a),rat.pos,false);
        cast(r,h,Kind.GUIDING_LIGHT,other.pos,false);
        cast(r,h,Kind.HOLY_WARD,other.pos,false);
        cast(r,h,Kind.BLESS_SPELL,other.pos,false);
        rat.invisible=1;cast(r,h,Kind.GUIDING_LIGHT,rat.pos,false);rat.invisible=0;
        CoopFirstShopSmoke.moveFixture(r,other,c+1);
        cast(r,h,Kind.GUIDING_LIGHT,rat.pos,false);
        CoopFirstShopSmoke.moveFixture(r,other,c+w);
        Buff.affect(h,MagicImmune.class,20);
        cast(r,h,Kind.HOLY_WEAPON,h.pos,false);h.buff(MagicImmune.class).detach();
        check(a.coopCharge()==3&&b.coopCharge()==3&&rat.HP==500,"rejections leave both charges alone");
        CoopDuelistSmoke.ready(r,h);
        Buff.affect(h,Invisibility.class,20f);Buff.affect(other,Invisibility.class,20f);
        float time=Actor.absoluteTime()+h.cooldown();
        cast(r,h,Kind.HOLY_WEAPON,h.pos,true);
        check(a.coopCharge()==1&&h.buff(HolyWeapon.HolyWepBuff.class)!=null
                &&other.buff(HolyWeapon.HolyWepBuff.class)==null&&h.invisible==0&&other.invisible>0
                &&Math.abs(Actor.absoluteTime()+h.cooldown()-time)<.0001f&&r.driver.recovery(slot)==null,"private native instant weapon buff");
        cast(r,h,Kind.HOLY_WARD,h.pos,true);
        check(a.coopCharge()==0&&b.coopCharge()==3&&h.buff(HolyWard.HolyArmBuff.class)!=null
                &&other.buff(HolyWard.HolyArmBuff.class)==null&&r.driver.recovery(slot)==null,"private native instant ward");
        cast(r,h,Kind.GUIDING_LIGHT,rat.pos,false);
        a.directCharge(3);
        // Different hero levels must drive the original tome experience formula.
        h.lvl=5;other.lvl=1;
        int beforeExp=itemState(a).getInt("exp");
        CoopDuelistSmoke.ready(r,h);time=Actor.absoluteTime()+h.cooldown();
        cast(r,h,Kind.GUIDING_LIGHT,rat.pos,true);
        check(rat.HP<500&&rat.buff(GuidingLight.Illuminated.class)!=null&&a.coopCharge()==2&&b.coopCharge()==3
                &&itemState(a).getInt("exp")-beforeExp==Math.round(10f*(float)Math.pow(1.1,4)),
                "native damage/illumination and caster level experience");
        check(Math.abs(Actor.absoluteTime()+h.cooldown()-time-1f)<.0001f&&r.driver.recovery(slot)!=null
                &&r.party.combatStats().run(slot).dealt==500-rat.HP,"actual cast time and damage attribution");
        CoopHuntressSmoke.talent(h,Talent.BLESS,2);
        other.HT=100;other.HP=90;
        cast(r,h,Kind.BLESS_SPELL,rat.pos,false);
        cast(r,h,Kind.BLESS_SPELL,other.pos,true);
        check(other.HP==100&&other.shielding()==5&&other.buff(Bless.class)!=null
                &&h.buff(Bless.class)==null&&a.coopCharge()==1&&b.coopCharge()==3,"native ally heal, excess shield and one owner cost");
        cast(r,h,Kind.BLESS_SPELL,h.pos,true);
        check(h.buff(Bless.class)!=null&&h.shielding()==15&&a.coopCharge()==0,"native self blessing is shield, not heal");
        // The illuminated native physical hit receives the real personal weapon bonus;
        // the combat panel must include all effective damage, including the attributed spell proc.
        Rat melee=CoopWandAreaSmoke.rat(r,c-1,500,500);
        Buff.affect(melee,GuidingLight.Illuminated.class);
        long priorDealt=r.party.combatStats().run(slot).dealt;
        CoopEquipmentSmoke.act(r,h,Kind.ATTACK,melee.id(),0,true);
        check(melee.HP<500&&melee.buff(GuidingLight.Illuminated.class)==null
                &&r.party.combatStats().run(slot).dealt-priorDealt==500-melee.HP,"native holy weapon hit and fully attributed magic bonus, HP="+melee.HP+", illuminated="+(melee.buff(GuidingLight.Illuminated.class)!=null)+", delta="+(r.party.combatStats().run(slot).dealt-priorDealt)+", holy="+(h.buff(HolyWeapon.HolyWepBuff.class)!=null));
        // Regeneration allowance and charge rates are constructed from the actual buff owner.
        a.directCharge(3);
        cast(r,h,Kind.HOLY_WARD,h.pos,true);
        cast(r,other,Kind.HOLY_WARD,other.pos,true);
        r.floor.locked=true;
        LockedFloor exhausted=Buff.affect(h,LockedFloor.class);exhausted.removeTime(100);
        float ap=itemState(a).getFloat("partialcharge"),bp=itemState(b).getFloat("partialcharge");
        int count=0;
        for(int i=0;i<1000&&count<4;i++){Actor due=r.driver.due();CoopWandAreaSmoke.next(r);if(due==bc)count++;}
        check(count==4&&Math.abs(itemState(a).getFloat("partialcharge")-ap)<.00001f
                &&itemState(b).getFloat("partialcharge")>bp,"locked floor owner-only recharge");
        a.directCharge(3);
        r.party.defeat(other);r.party.refreshVision();
        int prev=a.coopCharge();
        cast(r,h,Kind.BLESS_SPELL,other.pos,false);
        check(a.coopCharge()==prev&&other.HP==0&&r.party.life(1-slot)==CoopParty.Life.DOWNED,
                "blessing cannot bypass cooperative rescue");
        System.out.println("PASS native Cleric slot="+slot+": original tome, three personal spells, actual blessing/healing, charge/exp/Actor debt and recharge ownership");
    }
    static void save(CoopGeneratedRun r,String path)throws Exception{
        Hero a=r.party.heroes()[0],b=r.party.heroes()[1];int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
        CoopFirstShopSmoke.moveFixture(r,a,c);CoopFirstShopSmoke.moveFixture(r,b,c+w);
        Rat rat=CoopWandAreaSmoke.rat(r,c+1,500,500);
        a.lvl=20;
        cast(r,a,Kind.HOLY_WEAPON,a.pos,true);
        check(tome(a).level()>0&&tome(a).coopChargeCap()>3,"actual tome upgrade after charge spent");
        cast(r,b,Kind.GUIDING_LIGHT,rat.pos,true);
        Bundle root=r.checkpoint(),v=new Bundle();v.put("enemy",rat.id());v.put("hp",rat.HP);
        v.put("weapon",a.buff(HolyWeapon.HolyWepBuff.class).id());
        v.put("recovery",r.driver.recovery(1).actionId);
        for(int i=0;i<2;i++){
            Hero h=r.party.heroes()[i];Bundle data=itemState(tome(h));v.put("charge"+i,tome(h).coopCharge());
            v.put("cap"+i,tome(h).coopChargeCap());v.put("level"+i,tome(h).level());
            v.put("partial"+i,data.getFloat("partialcharge"));v.put("exp"+i,data.getInt("exp"));v.put("actor"+i,charger(h).id());
        }
        root.put("cleric_verify",v);
        try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
        System.out.println("PASS saved actual Cleric tome charge actors, buff and spell recovery");
    }
    static void restore(String path)throws Exception{
        try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){
            Bundle root=store.read(),v=root.getBundle("cleric_verify");
            try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                for(int i=0;i<2;i++){
                    Hero h=r.party.heroes()[i];HolyTome tome=tome(h);Bundle data=itemState(tome);
                    check(tome.coopCharge()==v.getInt("charge"+i)&&tome.coopChargeCap()==v.getInt("cap"+i)
                            &&tome.level()==v.getInt("level"+i)&&data.getInt("exp")==v.getInt("exp"+i)
                            &&Math.abs(data.getFloat("partialcharge")-v.getFloat("partial"+i))<.00001f
                            &&charger(h).id()==v.getInt("actor"+i),"exact owner tome state and recharge identity");
                }
                Hero a=r.party.heroes()[0],b=r.party.heroes()[1];Char enemy=Actor.findCharById(v.getInt("enemy"));
                check(a.buff(HolyWeapon.HolyWepBuff.class).id()==v.getInt("weapon")&&enemy.HP==v.getInt("hp")
                        &&enemy.buff(GuidingLight.Illuminated.class)!=null&&r.driver.recovery(1).actionId==v.getLong("recovery"),"actual buffs, enemy HP and recovery restored");
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                cast(r,a,Kind.HOLY_WARD,a.pos,true);
                check(tome(a).coopCharge()==0&&tome(b).coopCharge()==2&&a.buff(HolyWard.HolyArmBuff.class)!=null
                        &&Dungeon.hero==a,"resumed cast once from own charge");
                System.out.println("PASS exact Cleric restart state, native follow-up and no replay");
            }
        }
    }
    public static void main(String[] args)throws Exception{
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-cleric-"),"0.3.2fix1",1006);
        if("read".equals(args[0])){restore(args[1]);return;}
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.CLERIC,HeroClass.CLERIC)){
            CoopTransitionSmoke.clearThreats(r);
            if("write".equals(args[0]))save(r,args[1]);else run(r,Integer.parseInt(args[0]));
        }
    }
}
