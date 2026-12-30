package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SprayGun;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.friar.HolyPrayer;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.friar.ReasonDose;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.friar.ConcentratedPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.FriarArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Cudgel;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.LuckyCoin;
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

    /** Isolated specialist verification while production class admission remains closed. */
    public static final class FriarSpray {
        public static com.shatteredpixel.shatteredpixeldungeon.items.weapon.SprayGun gun(Hero h){
            return h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.weapon.SprayGun.class);
        }
        public static Reason reason(Hero h){return h.buff(Reason.class);}
        public static void fixture(CoopGeneratedRun r,boolean actual){
            CoopTransitionSmoke.clearThreats(r);
            for(Hero h:r.party.heroes()){
                if(!actual){
                    h.heroClass=HeroClass.FRIAR;
                    h.talents.clear();Talent.initClassTalents(h);
                    check(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.SprayGun().collect(h.belongings.backpack),"physical gun");
                    Buff.affect(h,Reason.class);
                }
                check(h.heroClass==HeroClass.FRIAR&&gun(h)!=null&&reason(h)!=null&&reason(h).target==h,"native specialist item and reason actor");
                if(actual)check(h.belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.LatherWhip&&h.quickSlots().getItem(0)==gun(h),"actual Friar starter and quickslot");
            }
        }
        public static <P extends com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion> P potion(Hero h,P p){
            p.identify();check(p.collect(h.belongings.backpack),"physical known potion");return p;
        }
        static void act(CoopGeneratedRun r,Hero h,Kind k,int source,int q,boolean valid){
            CoopEquipmentSmoke.act(r,h,k,source,q,valid);
            if(valid){
                CoopWorldJournal.Event e=r.driver.journal().snapshot(r.party.slotOf(h)).event;
                check(e.kind==k&&e.actorId==h.id(),"actual spray action");
                if(k==Kind.SPRAY_GUN)check(e.targetCell==q&&e.castTrace().length>0&&e.castColor!=0,"native visible trace");
                else check(e.targetCell==-1&&e.targetId==-1,"private material handle not projected");
            }
        }
        static void run(CoopGeneratedRun r,int seat,boolean actual,String path)throws Exception{
            fixture(r,actual);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];SprayGun a=gun(h),b=gun(p);
            h.lvl=10;p.lvl=1;h.HT=h.HP=100;p.HT=100;p.HP=40;
            reason(h).reason=80;reason(p).reason=65;Dungeon.energy=1;
            check(a.coopMaxCharges()==8&&b.coopMaxCharges()==6&&a.charges()==6&&b.charges()==6,"owner level cap");
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();CoopFirstShopSmoke.moveFixture(r,h,c);CoopFirstShopSmoke.moveFixture(r,p,c-w);
            PotionOfHealing heal=potion(h,new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing());
            PotionOfHealing peerHeal=potion(p,new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing());
            PotionOfHaste haste=potion(h,new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHaste());
            PotionOfStrength strength=potion(h,new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength());
            PotionOfToxicGas toxic=potion(h,new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfToxicGas());
            int id=handle(r,h,a),peerId=handle(r,p,b);
            act(r,p,Kind.SPRAY_GUN,id,h.pos,false);
            act(r,h,Kind.SPRAY_LOAD_POTION,id,handle(r,p,peerHeal),false);
            act(r,h,Kind.SPRAY_GUN,id,h.pos,false);
            if(!r.party.friendlyFire())act(r,h,Kind.SPRAY_GUN,id,p.pos,false);
            act(r,h,Kind.SPRAY_LOAD_POTION,id,handle(r,h,strength),true);
            check(h.belongings.backpack.contains(strength)&&a.coopLoaded().equals("STRENGTH")&&a.charges()==6,"native strength catalyst preserved");
            act(r,h,Kind.SPRAY_LOAD_POTION,id,handle(r,h,heal),true);
            check(!h.belongings.backpack.contains(heal)&&a.charges()==8&&b.charges()==6&&a.coopLoaded().equals("HEALING")&&b.coopLoaded().equals("NONE"),"one actual potion and independent cap/load");
            act(r,h,Kind.SPRAY_GUN,id,p.pos,true);
            check(p.HP==80&&a.charges()==7&&b.charges()==6,"native healing 30% plus owner level, no teammate charge");
            act(r,h,Kind.SPRAY_LOAD_POTION,id,handle(r,h,haste),true);
            CoopDuelistSmoke.ready(r,h);float now=Actor.absoluteTime()+h.cooldown();
            Buff.affect(h,Invisibility.class,20);Buff.affect(p,Invisibility.class,20);
            act(r,h,Kind.SPRAY_GUN,id,c+1,true);
            check(a.charges()==7&&h.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.SprayGun.HasteSprayCooldown.class)!=null
                    &&p.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.SprayGun.HasteSprayCooldown.class)==null
                    &&Math.abs(now-Actor.absoluteTime()-h.cooldown())<.0001f&&r.driver.recovery(seat)==null&&h.invisible==0&&p.invisible>0,"native zero-time haste, private cooldown and invisibility");
            // Consume second shot inside cooldown and refill from shared energy then personal sanity.
            act(r,h,Kind.SPRAY_GUN,id,c+1,true);
            check(a.charges()==6&&r.driver.recovery(seat)!=null,"haste cooldown repeats pay native time");
            int rh=reason(h).reason,rp=reason(p).reason;
            act(r,h,Kind.SPRAY_LOAD_ENERGY,id,0,true);
            check(Dungeon.energy==0&&a.charges()==8&&reason(h).reason==rh-5&&reason(p).reason==rp,"one energy then five owner reason, never teammate");
            act(r,h,Kind.SPRAY_LOAD_ENERGY,id,0,false);
            // Native poison application and impact displacement on hostile target.
            act(r,h,Kind.SPRAY_LOAD_POTION,id,handle(r,h,toxic),true);
            Rat rat=CoopWandAreaSmoke.rat(r,c+1,500,500);
            act(r,h,Kind.SPRAY_GUN,id,rat.pos,true);
            check(a.charges()==7&&rat.buff(Poison.class)!=null&&rat.buff(Poison.class).responsibleChar(rat)==h,"actual poison and owner attribution");
            int hReason=reason(h).reason,peerReason=reason(p).reason;
            h.damage(1,new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith(),DamageTag.PHYSICAL);
            check(reason(h).reason==hReason-5&&reason(p).reason==peerReason,"native Wraith reason loss only victim");
            Buff.affect(h,Virtue.Firm.class,100);reason(h).reason=0;
            // Exercise the native scheduled reason Actor, not a manual assignment of its result.
            for(int i=0;i<1000&&reason(h).reason==0;i++)CoopWandAreaSmoke.next(r);
            check(reason(h).reason==100&&reason(p).reason==peerReason&&h.buff(Virtue.Firm.class)==null,"virtue recovers exact owner");
            r.party.refreshVision();
            CoopBuffDetails.Row mine=r.driver.journal().snapshot(seat).selfBuffDetails.stream().filter(row->row.icon==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.REASON).findFirst().orElseThrow(()->new AssertionError("missing reason metric"));
            CoopBuffDetails.Row other=r.driver.journal().snapshot(1-seat).selfBuffDetails.stream().filter(row->row.icon==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.REASON).findFirst().orElseThrow(()->new AssertionError("missing reason metric"));
            check(mine.metric.equals("100/100")&&other.metric.equals(peerReason+"/100"),"private actual reason metrics");
            check(Dungeon.hero==r.party.heroes()[0],"no hero swap");
            if(!actual){for(Hero hero:r.party.heroes()){hero.heroClass=HeroClass.MAGE;hero.talents.clear();Talent.initClassTalents(hero);}}
            Bundle state=r.checkpoint(),proof=new Bundle();
            for(int i=0;i<2;i++){
                Hero owner=r.party.heroes()[i];proof.put("reason"+i,reason(owner).reason);proof.put("actor"+i,reason(owner).id());proof.put("charge"+i,gun(owner).charges());proof.put("load"+i,gun(owner).coopLoaded());
            }
            state.put("friar_proof",proof);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(state);}
            System.out.println("PASS Friar native spray+sanity seat="+seat+" actual="+actual);
        }
        static void trial(CoopGeneratedRun r,int seat,boolean actual){
            fixture(r,actual);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.HT=h.HP=p.HT=p.HP=100;reason(h).reason=0;reason(p).reason=80;
            for(int i=0;i<1000&&!reason(h).kaoyan;i++)CoopWandAreaSmoke.next(r);
            check(reason(h).kaoyan&&reason(p).reason==80&&!reason(p).kaoyan,"native owner enters trial");
            for(int i=0;i<1000&&reason(h).kaoyan;i++)CoopWandAreaSmoke.next(r);
            check(!reason(h).kaoyan&&reason(h).reason>0&&(h.hasBuffOfType(Suffering.class)||h.hasBuffOfType(Virtue.class))
                    &&reason(p).reason==80&&!p.hasBuffOfType(Suffering.class)&&!p.hasBuffOfType(Virtue.class),"native trial rolls only owner");
            for(Buff buff:h.buffs())if(buff instanceof Virtue||buff instanceof Suffering)buff.detach();
            Buff.affect(h,Suffering.Fear.class,300);
            reason(h).reason=0;
            for(int i=0;i<1000&&r.party.life(seat)==CoopParty.Life.ACTIVE;i++)CoopWandAreaSmoke.next(r);
            check(r.party.life(seat)==CoopParty.Life.DOWNED&&r.party.life(1-seat)==CoopParty.Life.ACTIVE&&!r.party.failed(),
                    "native reason collapse cooperatively downs only owner");
            System.out.println("PASS native personal sanity trial and collapse seat="+seat);
        }
        static void mode(CoopGeneratedRun r,int seat,int mode,boolean actual){
            fixture(r,actual);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.HT=h.HP=100;p.HT=100;p.HP=40;
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c);CoopFirstShopSmoke.moveFixture(r,p,c-w);
            com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion pot;
            switch(mode){
                case 0:pot=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength();break;
                case 1:pot=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame();break;
                case 2:pot=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHaste();break;
                case 3:pot=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing();break;
                case 4:pot=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost();break;
                case 5:pot=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLevitation();break;
                case 6:pot=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfToxicGas();break;
                case 7:pot=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity();break;
                case 8:pot=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfParalyticGas();break;
                case 9:pot=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfExperience();break;
                case 10:pot=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfMindVision();break;
                case 11:pot=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility();break;
                default:throw new AssertionError("mode");
            }
            potion(h,pot);int id=handle(r,h,gun(h));act(r,h,Kind.SPRAY_LOAD_POTION,id,handle(r,h,pot),true);
            Rat rat=CoopWandAreaSmoke.rat(r,c+1,500,500);
            CoopDuelistSmoke.ready(r,h);
            if(mode==7)Buff.affect(rat,Poison.class).set(10);
            int old=rat.buff(Poison.class)==null?0:Integer.parseInt(rat.buff(Poison.class).iconTextDisplay());
            int target=(mode==3||mode==9)?p.pos:rat.pos;
            int prior=gun(h).charges(),peer=gun(p).charges(),hp=rat.HP;
            act(r,h,Kind.SPRAY_GUN,id,target,true);
            check(gun(h).charges()==prior-1&&gun(p).charges()==peer,"personal physical usage");
            switch(mode){
                case 0:check(rat.buff(Weakness.class)!=null,"native weakness");break;
                case 1:check(rat.HP<hp&&rat.buff(Burning.class)!=null&&r.party.combatStats().run(seat).dealt==hp-rat.HP,"native fire with owner damage");break;
                case 2:check(rat.buff(Cripple.class)!=null&&h.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.SprayGun.HasteSprayCooldown.class)!=null,"native haste");break;
                case 3:check(p.HP==70,"native personal heal");break;
                case 4:check(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(target,com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing.class)>0,"native frost blob");break;
                case 5:check(rat.buff(Vertigo.class)!=null,"native levitation mode");break;
                case 6:check(rat.buff(Poison.class)!=null,"native poison");break;
                case 7:check(Integer.parseInt(rat.buff(Poison.class).iconTextDisplay())==old+2,"native purity extension");break;
                case 8:check(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(target,com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity.class)>0,"native electricity");break;
                case 9:check(p.buff(Bless.class)!=null&&h.buff(Bless.class)==null,"native blessing recipient");break;
                case 10:check(rat.pos!=target,"native mind-vision teleport");break;
                case 11:check(rat.buff(Blindness.class)!=null,"native invisibility mode");break;
            }
            System.out.println("PASS spray mode "+mode+" seat="+seat);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>3&&args[3].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-friar-"),"0.3.2fix1",1006);
            if(args[1].equals("trial")){
                HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){trial(r,seat,actual);}
            }else if(args[1].equals("mode")){
                HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){mode(r,seat,Integer.parseInt(args[2]),actual);}
            }else if(args[1].equals("write")){
                HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){run(r,seat,actual,args[2]);}
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                Bundle state=store.read(),proof=state.getBundle("friar_proof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                    for(int i=0;i<2;i++){
                        Hero h=r.party.heroes()[i];check(reason(h).id()==proof.getInt("actor"+i)&&reason(h).reason==proof.getInt("reason"+i)
                                &&gun(h).charges()==proof.getInt("charge"+i)&&gun(h).coopLoaded().equals(proof.getString("load"+i)),"exact physical gun and reason persisted");
                        if(actual)check(h.heroClass==HeroClass.FRIAR,"actual class preserved");
                    }
                    System.out.println("PASS fresh JVM spray/Reason seat="+seat+" actual="+actual);
                }
            }
        }
    }

    /** Native Alchemist cone on a real generated floor; only the fixture selects the gated subclass. */
    public static final class AlchemistCone {
        public static int fixture(CoopGeneratedRun r,int seat,boolean actual){return fixture(r,seat,actual,false);}
        private static int fixture(CoopGeneratedRun r,int seat,boolean actual,boolean conservation){
            FriarSpray.fixture(r,actual);
            for(Hero hero:r.party.heroes()){
                hero.subClass=HeroSubClass.ALCHEMIST;
                Talent.initSubclassTalents(hero);
                hero.HT=hero.HP=100;
            }
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            // Controlled level grants native points; exercise real upgrade input and
            // native rank limits before reducing the level to the original cone test.
            h.lvl=20;p.HP=80;
            FriarSpray.reason(h).reason=80;FriarSpray.reason(p).reason=65;
            PiousPromotion.upgrade(r,h,Talent.ALCHEMY_SHIELD,2);
            PiousPromotion.upgrade(r,h,Talent.FAST_RELOAD,2);
            PiousPromotion.upgrade(r,h,Talent.CLOSE_BLAST,2);
            if(conservation)PiousPromotion.upgrade(r,h,Talent.CONSERVATION,3);
            h.lvl=10;
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c);CoopFirstShopSmoke.moveFixture(r,p,c+2+w);
            CoopWandAreaSmoke.rat(r,c+1,1000,1000);
            CoopWandAreaSmoke.rat(r,c+2-w,1000,1000);
            FriarSpray.potion(h,new PotionOfHealing());FriarSpray.potion(p,new PotionOfHealing());
            FriarSpray.potion(h,new PotionOfStrength());FriarSpray.potion(h,new PotionOfFrost());
            FriarSpray.potion(h,new PotionOfHaste());
            Dungeon.energy=1;r.party.refreshVision();
            check(!r.party.friendlyFire(),"default friendly damage disabled");
            return c+3;
        }
        static void load(CoopGeneratedRun r,Hero h,Class<? extends Potion> type){
            FriarSpray.act(r,h,Kind.SPRAY_LOAD_POTION,handle(r,h,FriarSpray.gun(h)),handle(r,h,h.belongings.getItem(type)),true);
        }
        static void spray(CoopGeneratedRun r,Hero h,int aim){
            FriarSpray.act(r,h,Kind.SPRAY_GUN,handle(r,h,FriarSpray.gun(h)),aim,true);
            check(r.driver.journal().snapshot(r.party.slotOf(h)).event.castTrace().length>6,"native cone rays, not line");
        }
        static void write(CoopGeneratedRun r,int seat,boolean actual,String path)throws Exception{
            int aim=fixture(r,seat,actual);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];SprayGun a=FriarSpray.gun(h),b=FriarSpray.gun(p);
            Rat x=(Rat)Actor.findChar(h.pos+1),y=(Rat)Actor.findChar(h.pos+2-r.floor.width());
            int peerPos=p.pos,xPos=x.pos,yPos=y.pos;
            int gun=handle(r,h,a);
            FriarSpray.act(r,p,Kind.SPRAY_GUN,gun,aim,false);
            FriarSpray.act(r,h,Kind.SPRAY_LOAD_POTION,gun,handle(r,p,p.belongings.getItem(PotionOfHealing.class)),false);
            load(r,h,PotionOfHealing.class);
            check(a.charges()==8&&b.charges()==6&&h.belongings.getItem(PotionOfHealing.class)==null,"only one physical healing potion");
            spray(r,h,aim);
            check(a.charges()==7&&b.charges()==6&&p.HP==100&&p.shielding()==40&&p.pos==peerPos
                    &&x.HP<1000&&y.HP<1000&&xPos!=x.pos&&yPos!=y.pos
                    &&r.party.combatStats().run(seat).dealt==2000-x.HP-y.HP,"native area heal/overflow barrier, two real enemies, credited displacement");
            load(r,h,PotionOfStrength.class);
            spray(r,h,aim);
            check(a.charges()==6&&p.HP==100&&p.pos==peerPos&&p.buff(Weakness.class)==null,"friendly-fire off cone");
            CoopDuelistSmoke.ready(r,h);float time=Actor.absoluteTime()+h.cooldown();
            FriarSpray.act(r,h,Kind.SPRAY_LOAD_ENERGY,gun,0,true);
            check(a.charges()==8&&Dungeon.energy==0&&FriarSpray.reason(h).reason==75&&FriarSpray.reason(p).reason==65
                    &&h.buff(Talent.AlchemyShield.class).iconTextDisplay().equals("2")&&p.buff(Talent.AlchemyShield.class)==null
                    &&h.buff(GreaterHaste.class)!=null&&p.buff(GreaterHaste.class)==null
                    &&Math.abs(time-Actor.absoluteTime()-h.cooldown())<.0001f,"native instant fast reload, personal shield and energy/sanity");
            int hp=h.HP;
            h.damage(10,new Rat(),DamageTag.PHYSICAL);
            check(h.HP==hp-5&&h.buff(Talent.AlchemyShield.class).iconTextDisplay().equals("1"),"one native layer, five damage reduced");
            check(r.party.inputs().submit(0,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1)
                    &&r.party.inputs().submit(1,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1),"both explicit votes");
            int pool=p.HP+p.shielding();
            spray(r,h,aim);
            check(p.HP+p.shielding()<pool&&p.buff(Weakness.class)!=null,"opt-in cone actually affects teammate");
            check(r.party.inputs().submit(seat,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.FRIENDLY_FIRE_OFF,-1),"disable friendly fire");
            CoopFirstShopSmoke.moveFixture(r,p,peerPos);
            p.buff(Weakness.class).detach();
            load(r,h,PotionOfFrost.class);
            spray(r,h,aim);
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing frost=(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing)r.floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing.class);
            check(frost!=null&&frost.provenOwnerAt(p.pos)==h&&p.buff(Frost.class)==null&&p.buff(Roots.class)==null,"attributed native frost area and protected teammate");
            int amount=frost.cur[p.pos];
            for(int i=0;i<100&&frost.cur[p.pos]==amount;i++){
                CoopWandAreaSmoke.next(r);
                check(p.buff(Chill.class)==null&&p.buff(Frost.class)==null,"actual lingering frost respects teammate");
            }
            check(frost.cur[p.pos]<amount&&frost.provenOwnerAt(p.pos)==h,"cold provenance survives actual actor pulse");
            r.party.refreshVision();
            check(r.driver.journal().snapshot(seat).selfBuffDetails.stream().anyMatch(row->row.icon==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.ENERGY_SHIELD&&row.metric.equals("1"))
                    &&r.driver.journal().snapshot(1-seat).selfBuffDetails.stream().noneMatch(row->row.icon==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.ENERGY_SHIELD),"personal shield detail");
            if(!actual)for(Hero owner:r.party.heroes()){
                owner.heroClass=HeroClass.MAGE;owner.subClass=HeroSubClass.NONE;owner.talents.clear();Talent.initClassTalents(owner);
            }
            Bundle state=r.checkpoint(),proof=new Bundle();
            proof.put("owner",h.id());proof.put("peerCell",p.pos);proof.put("shieldActor",h.buff(Talent.AlchemyShield.class).id());proof.put("charge",a.charges());
            state.put("alchemist_proof",proof);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(state);}
            check(Dungeon.hero==r.party.heroes()[0],"no primary hero swap");
            System.out.println("PASS native Alchemist cone, reload/ward/attributed frost seat="+seat+" actual="+actual);
        }

        static void conservation(CoopGeneratedRun r,int seat,boolean actual){
            int aim=fixture(r,seat,actual,true);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            SprayGun a=FriarSpray.gun(h),b=FriarSpray.gun(p);
            // Actual rank purchased above; isolate deterministic RNG branch only.
            check(h.pointsInTalent(Talent.CONSERVATION)==3&&p.pointsInTalent(Talent.CONSERVATION)==0,"real conservation rank");
            PotionOfHaste pot=h.belongings.getItem(PotionOfHaste.class);
            CoopDuelistSmoke.ready(r,h);
            com.watabou.utils.Random.pushGenerator(new java.util.Random(1){@Override public float nextFloat(){return .20f;}});
            try{load(r,h,PotionOfHaste.class);}finally{com.watabou.utils.Random.popGenerator();}
            check(h.belongings.getItem(PotionOfHaste.class)==pot&&a.charges()==8&&b.charges()==6,"native preservation branch, no material removed");
            CoopDuelistSmoke.ready(r,h);
            com.watabou.utils.Random.pushGenerator(new java.util.Random(2){@Override public float nextFloat(){return .20f;}});
            try{spray(r,h,aim);}finally{com.watabou.utils.Random.popGenerator();}
            check(a.charges()==8&&b.charges()==6&&p.buff(Adrenaline.class)!=null&&h.buff(SprayGun.HasteSprayCooldown.class)!=null
                    &&p.buff(SprayGun.HasteSprayCooldown.class)==null,"native conservation and haste benefit, charge retained");
            CoopDuelistSmoke.ready(r,h);
            com.watabou.utils.Random.pushGenerator(new java.util.Random(3){@Override public float nextFloat(){return .95f;}});
            try{spray(r,h,aim);}finally{com.watabou.utils.Random.popGenerator();}
            check(a.charges()==7&&b.charges()==6,"native failed preservation roll consumes one charge");
            CoopDuelistSmoke.ready(r,h);
            com.watabou.utils.Random.pushGenerator(new java.util.Random(4){@Override public float nextFloat(){return .95f;}});
            try{load(r,h,PotionOfHaste.class);}finally{com.watabou.utils.Random.popGenerator();}
            check(h.belongings.getItem(PotionOfHaste.class)==null&&a.charges()==8&&b.charges()==6,"native failed material preservation roll consumes one potion");
            System.out.println("PASS native Alchemist conservation success/failure seat="+seat);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>3&&args[3].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-alchemist-"),"0.3.2fix1",1006);
            if(args[1].equals("conservation")){
                HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){conservation(r,seat,actual);}
            }else if(args[1].equals("write")){
                HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){write(r,seat,actual,args[2]);}
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                Bundle state=store.read(),proof=state.getBundle("alchemist_proof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing frost=(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing)r.floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing.class);
                    check(h.id()==proof.getInt("owner")&&FriarSpray.gun(h).charges()==proof.getInt("charge")
                            &&FriarSpray.gun(h).coopLoaded().equals("FROST")&&h.buff(Talent.AlchemyShield.class).id()==proof.getInt("shieldActor")
                            &&h.buff(Talent.AlchemyShield.class).iconTextDisplay().equals("1")&&p.buff(Talent.AlchemyShield.class)==null
                            &&frost.provenOwnerAt(proof.getInt("peerCell"))==h,"fresh process exact charge, shield, attributed cold");
                    if(actual)check(h.heroClass==HeroClass.FRIAR&&h.subClass==HeroSubClass.ALCHEMIST,"gated native class fixture persists");
                    check(Dungeon.hero==r.party.heroes()[0],"no hero swap");
                    System.out.println("PASS native Alchemist fresh process seat="+seat);
                }
            }
        }
    }

    /** Gate remains closed: fixture supplies the native subclass kit only. All
     * strikes, kills, blood marks and ritual charge transitions are real actions. */
    public static final class PiousRitual {
        public static RitualDagger dagger(Hero h){return h.belongings.getItem(RitualDagger.class);}
        public static int fixture(CoopGeneratedRun r,int seat,boolean actual){
            FriarSpray.fixture(r,actual);
            for(Hero h:r.party.heroes()){
                h.subClass=HeroSubClass.PIOUS;Talent.initSubclassTalents(h);h.ensureSubclassBuffs();
                RitualDagger d=new RitualDagger();d.identify();check(d.collect(h.belongings.backpack),"physical ritual dagger");
                d.resetRitual(h);h.HT=h.HP=100;
                check(d.killsToRitual()==13&&h.buff(RitualDagger.RitualTracker.class)!=null,"native ritual tracker");
            }
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.lvl=10;p.lvl=1;FriarSpray.reason(h).reason=30;FriarSpray.reason(p).reason=65;
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c);CoopFirstShopSmoke.moveFixture(r,p,c-w);
            r.party.refreshVision();
            check(dagger(h).level()==2&&dagger(p).level()==0,"actual owner level");
            return c;
        }
        static void act(CoopGeneratedRun r,Hero h,Kind k,int cell,boolean valid){
            CoopEquipmentSmoke.act(r,h,k,handle(r,h,dagger(h)),cell,valid);
            if(valid){
                CoopWorldJournal.Event e=r.driver.journal().snapshot(r.party.slotOf(h)).event;
                check(e.kind==k&&e.actorId==h.id()&&e.targetCell==cell&&e.targetId==-1,"native action, no handle in receipt");
                if(cell!=h.pos)check(e.castTrace().length>=2&&e.castColor!=0,"actual visible strike");
            }
        }
        static void kill(CoopGeneratedRun r,Hero h,int cell){
            Rat rat=CoopWandAreaSmoke.rat(r,cell,1,1);
            for(int i=0;i<20&&rat.isAlive();i++)act(r,h,Kind.RITUAL_ATTACK,cell,true);
            check(!rat.isAlive(),"genuine enemy death");
        }
        public static void fill(CoopGeneratedRun r,Hero h,int cell,int count){
            for(int i=0;i<count;i++){
                int old=dagger(h).killsToRitual();
                kill(r,h,cell);
                check(dagger(h).killsToRitual()==Math.max(0,old-1),"exact one native kill progress");
            }
        }
        public static void networkFixture(CoopGeneratedRun r,int seat,boolean actual){
            int c=fixture(r,seat,actual);Hero h=r.party.heroes()[seat];
            fill(r,h,c+1,12);
            CoopWandAreaSmoke.rat(r,c+1,1,1);
            CoopWandAreaSmoke.rat(r,c-1,2000,2000);
            FriarSpray.reason(h).reason=20;
            r.party.refreshVision();
        }
        static void write(CoopGeneratedRun r,int seat,boolean actual,String path)throws Exception{
            int c=fixture(r,seat,actual);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];RitualDagger a=dagger(h),b=dagger(p);
            int w=r.floor.width(),enemyCell=c+1;
            act(r,h,Kind.RITUAL_STAB,h.pos,false);
            act(r,h,Kind.RITUAL_ATTACK,h.pos,false);
            act(r,h,Kind.RITUAL_ATTACK,p.pos,false);
            CoopEquipmentSmoke.act(r,h,Kind.RITUAL_ATTACK,handle(r,p,b),enemyCell,false);
            Rat mark=CoopWandAreaSmoke.rat(r,enemyCell,2000,2000);
            CoopDuelistSmoke.ready(r,h);float before=Actor.absoluteTime()+h.cooldown();
            int previous=mark.HP,reason=FriarSpray.reason(h).reason,otherReason=FriarSpray.reason(p).reason;
            act(r,h,Kind.RITUAL_ATTACK,enemyCell,true);
            check(Math.abs(Actor.absoluteTime()+h.cooldown()-before-.5f)<.0001f&&r.driver.recovery(seat)!=null,"original half-turn dagger timing");
            for(int i=0;i<20&&mark.buff(RitualDagger.BloodGift.class)==null;i++)act(r,h,Kind.RITUAL_ATTACK,enemyCell,true);
            check(mark.HP<previous&&mark.buff(RitualDagger.BloodGift.class)!=null&&FriarSpray.reason(h).reason>reason
                    &&FriarSpray.reason(p).reason==otherReason&&h.belongings.abilityWeapon==null,"first physical mark restores attacker");
            CoopDuelistSmoke.ready(r,h);previous=mark.HP;reason=FriarSpray.reason(h).reason;
            for(int i=0;i<20&&mark.HP==previous;i++)act(r,h,Kind.RITUAL_ATTACK,enemyCell,true);
            check(FriarSpray.reason(h).reason-reason==Math.max(1,(previous-mark.HP)/5)&&FriarSpray.reason(p).reason==otherReason,"subsequent native marked hit credits actual attacker");
            mark.destroyWithoutRewards();
            fill(r,h,enemyCell,12);
            check(a.killsToRitual()==1&&b.killsToRitual()==13&&h.buff(RitualDagger.RitualTracker.class)!=null,"12 kills only owner's counter");
            kill(r,p,p.pos+1);
            check(a.killsToRitual()==1&&b.killsToRitual()==12,"partner kill does not advance owner");
            fill(r,h,enemyCell,1);
            check(a.ritualReady()&&!b.ritualReady()&&h.buff(RitualDagger.RitualTracker.class)==null&&p.buff(RitualDagger.RitualTracker.class)!=null
                    &&FriarSpray.reason(h).actionIcon()==com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon.RITUAL
                    &&FriarSpray.reason(p).actionIcon()==com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon.REASON,"personal 13-kill readiness");
            Rat enemy=CoopWandAreaSmoke.rat(r,enemyCell,2000,2000);
            CoopDuelistSmoke.ready(r,h);FriarSpray.reason(h).reason=20;otherReason=FriarSpray.reason(p).reason;
            before=Actor.absoluteTime()+h.cooldown();
            act(r,h,Kind.RITUAL_STAB,enemyCell,true);
            int damage=2000-enemy.HP;
            check(damage>0&&a.killsToRitual()==13&&h.buff(RitualDagger.RitualTracker.class)!=null
                    &&FriarSpray.reason(h).reason==Math.min(100,70+Math.max(1,damage/5))&&FriarSpray.reason(p).reason==otherReason
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-before)<.0001f&&r.driver.recovery(seat)==null,"instant native special strike and +50 sanity plus blood gift");
            enemy.destroyWithoutRewards();
            fill(r,h,enemyCell,13);
            check(a.ritualReady(),"second actual ritual charge earned");
            // Test FF enable and normal attack without PvE reward farming.
            check(r.party.inputs().submit(0,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1)
                    &&r.party.inputs().submit(1,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1),"both friendly fire votes");
            int hp=p.HP;reason=FriarSpray.reason(h).reason;
            for(int i=0;i<20&&p.HP==hp;i++)act(r,h,Kind.RITUAL_ATTACK,p.pos,true);
            check(p.HP<hp&&p.buff(RitualDagger.BloodGift.class)==null&&FriarSpray.reason(h).reason==reason&&a.ritualReady(),"opt-in PvP actual damage, no blood/charge farming");
            check(r.party.inputs().submit(seat,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.FRIENDLY_FIRE_OFF,-1),"friendly fire disable");
            CoopDuelistSmoke.ready(r,h);FriarSpray.reason(h).reason=80;
            before=Actor.absoluteTime()+h.cooldown();hp=h.HP;
            act(r,h,Kind.RITUAL_STAB,h.pos,true);
            check(FriarSpray.reason(h).reason==0&&h.HP==hp-1&&a.killsToRitual()==13&&b.killsToRitual()==12
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-before)<.0001f&&r.driver.recovery(seat)==null,"native instant self ritual, no peer costs");
            for(int i=0;i<1000&&!FriarSpray.reason(h).kaoyan;i++)CoopWandAreaSmoke.next(r);
            check(FriarSpray.reason(h).kaoyan&&!FriarSpray.reason(p).kaoyan,"only owner enters original sanity trial");
            for(int i=0;i<1000&&FriarSpray.reason(h).kaoyan;i++)CoopWandAreaSmoke.next(r);
            check(!FriarSpray.reason(h).kaoyan&&(h.buff(Suffering.Ecstasy.class)!=null||h.hasBuffOfType(Virtue.class))
                    &&!p.hasBuffOfType(Suffering.class)&&!p.hasBuffOfType(Virtue.class),"native Pious-specific trial resolved on owner");
            r.party.refreshVision();
            check(r.driver.journal().snapshot(seat).selfBuffDetails.stream().anyMatch(row->row.icon==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.RITUAL&&row.metric.equals("13"))
                    &&r.driver.journal().snapshot(1-seat).selfBuffDetails.stream().anyMatch(row->row.icon==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.RITUAL&&row.metric.equals("12")),"distinct private progress details");
            // Persist a partial ritual charge and a real marked enemy.
            fill(r,h,enemyCell,3);
            Rat saved=CoopWandAreaSmoke.rat(r,enemyCell,2000,2000);
            for(int i=0;i<20&&saved.buff(RitualDagger.BloodGift.class)==null;i++)act(r,h,Kind.RITUAL_ATTACK,enemyCell,true);
            check(saved.buff(RitualDagger.BloodGift.class)!=null,"real marked target before checkpoint");
            if(!actual)for(Hero owner:r.party.heroes()){
                owner.heroClass=HeroClass.MAGE;owner.subClass=HeroSubClass.NONE;owner.talents.clear();Talent.initClassTalents(owner);
            }
            Bundle state=r.checkpoint(),proof=new Bundle();
            proof.put("actor",h.buff(RitualDagger.RitualTracker.class).id());proof.put("otherActor",p.buff(RitualDagger.RitualTracker.class).id());
            proof.put("enemy",saved.id());proof.put("blood",saved.buff(RitualDagger.BloodGift.class).id());proof.put("reason",FriarSpray.reason(h).reason);
            state.put("pious_proof",proof);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(state);}
            check(Dungeon.hero==r.party.heroes()[0],"no hero swap");
            System.out.println("PASS native Pious full ritual cycle seat="+seat+" actual="+actual);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>3&&args[3].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-pious-"),"0.3.2fix1",1006);
            if(args[1].equals("write")){
                HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){write(r,seat,actual,args[2]);}
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                Bundle state=store.read(),proof=state.getBundle("pious_proof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char enemy=Actor.findCharById(proof.getInt("enemy"));
                    check(dagger(h).killsToRitual()==10&&dagger(p).killsToRitual()==12&&FriarSpray.reason(h).reason==proof.getInt("reason")
                            &&h.buff(RitualDagger.RitualTracker.class).id()==proof.getInt("actor")&&p.buff(RitualDagger.RitualTracker.class).id()==proof.getInt("otherActor")
                            &&enemy.buff(RitualDagger.BloodGift.class).id()==proof.getInt("blood"),"fresh process exact ritual progress and blood marker identities");
                    if(actual){
                        check(h.heroClass==HeroClass.FRIAR&&h.subClass==HeroSubClass.PIOUS,"actual class and subclass");
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        int hp=enemy.HP;
                        for(int i=0;i<20&&enemy.HP==hp;i++)act(r,h,Kind.RITUAL_ATTACK,enemy.pos,true);
                        check(enemy.HP<hp&&dagger(h).killsToRitual()==10&&h.belongings.abilityWeapon==null,"native follow-up after restore");
                    }
                    System.out.println("PASS fresh JVM Pious seat="+seat+" actual="+actual);
                }
            }
        }
    }
    public static final class PiousPromotion {
        static void masteryFixture(CoopGeneratedRun r)throws Exception{
            // Isolated fixture, not a floor/Boss test or a public admission path.
            java.lang.reflect.Field field=CoopParty.class.getDeclaredField("masteryUnlocked");
            field.setAccessible(true);field.setBoolean(r.party,true);
            r.party.ledger().registerBoss(10,0,100000);
        }
        public static void fixture(CoopGeneratedRun r,int seat,boolean actual)throws Exception{
            FriarSpray.fixture(r,actual);masteryFixture(r);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.lvl=10;p.lvl=1;h.HT=h.HP=100;p.HT=100;p.HP=40;
            FriarSpray.reason(h).reason=80;FriarSpray.reason(p).reason=65;
            int c=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,h,c);CoopFirstShopSmoke.moveFixture(r,p,c-r.floor.width());
            FriarSpray.potion(h,new PotionOfHealing());Dungeon.energy=0;
            r.party.refreshVision();
        }
        public static void networkFixture(CoopGeneratedRun r,int seat,boolean actual)throws Exception{
            check(actual,"production Friar must be used for promotion");
            fixture(r,seat,true);
        }
        static void upgrade(CoopGeneratedRun r,Hero h,Talent talent,int n) {
            for(int i=0;i<n;i++)CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,talent.ordinal()+1,i,true);
        }
        static void write(CoopGeneratedRun r,int seat,boolean actual,String path)throws Exception{
            fixture(r,seat,actual);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            SprayGun a=FriarSpray.gun(h),b=FriarSpray.gun(p);Reason ra=FriarSpray.reason(h),rb=FriarSpray.reason(p);
            int id=handle(r,h,a);h.quickSlots().setSlot(0,a);
            PotionOfHealing heal=h.belongings.getItem(PotionOfHealing.class);
            FriarSpray.act(r,h,Kind.SPRAY_LOAD_POTION,id,handle(r,h,heal),true);
            FriarSpray.act(r,h,Kind.SPRAY_GUN,id,p.pos,true);
            check(p.HP==80&&a.charges()==7&&b.charges()==6,"native pre-promotion spray");
            int selection=HeroSubClass.PIOUS.ordinal()+1;
            check(actual&&CoopParty.portedSubclass(HeroSubClass.PIOUS),"native Pious admission");
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.TATTEKI_NINJA.ordinal()+1,0,false);
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,selection,0,true);
            RitualDagger dagger=PiousRitual.dagger(h);
            check(h.subClass==HeroSubClass.PIOUS&&p.subClass==HeroSubClass.NONE&&dagger!=null&&dagger.killsToRitual()==13
                    &&PiousRitual.dagger(p)==null&&FriarSpray.gun(h)==a&&FriarSpray.reason(h)==ra&&FriarSpray.reason(p)==rb
                    &&h.quickSlots().getItem(0)==a&&a.charges()==7&&a.coopLoaded().equals("HEALING"),"promotion preserves physical gun and Reason, grants one owner dagger");
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,selection,0,false);
            p.HP=40;
            FriarSpray.act(r,h,Kind.SPRAY_GUN,id,p.pos,true);
            check(p.HP==80&&a.charges()==6&&b.charges()==6,"native Pious still uses linear healing spray");
            upgrade(r,h,Talent.FAST_RELOAD,2);
            CoopDuelistSmoke.ready(r,h);float before=Actor.absoluteTime()+h.cooldown();
            FriarSpray.act(r,h,Kind.SPRAY_LOAD_ENERGY,id,0,true);
            check(ra.reason==70&&rb.reason==65&&a.charges()==8&&h.buff(GreaterHaste.class)!=null
                    &&p.buff(GreaterHaste.class)==null&&Math.abs(Actor.absoluteTime()+h.cooldown()-before)<.0001f,"instant personal fast reload");
            h.lvl=20;
            upgrade(r,h,Talent.REWIND_TIME,1);upgrade(r,h,Talent.BRIGHT_WARRIOR,1);upgrade(r,h,Talent.NEVER_COMPROMISE,1);
            CoopDuelistSmoke.ready(r,h);
            Buff.affect(h,Suffering.Fear.class,200f);ra.reason=24;
            Reason.loseReason(h,5);
            check(ra.reason==49&&rb.reason==65&&h.buff(Talent.RewindTimeUsed.class)!=null&&p.buff(Talent.RewindTimeUsed.class)==null,"owner rewind upon native reason loss");
            ra.reason=24;Reason.loseReason(h,5);
            check(ra.reason==19,"rewind cooldown restricts repeat");
            h.buff(Suffering.Fear.class).detach();ra.reason=80;
            CoopDuelistSmoke.ready(r,h);
            Buff.affect(h,Virtue.Fearless.class,100f);float old=h.buff(Virtue.Fearless.class).cooldown();
            PiousRitual.fill(r,h,h.pos+1,1);
            check(h.buff(Virtue.Fearless.class).cooldown()>=old+5f&&p.buff(Virtue.Fearless.class)==null&&dagger.killsToRitual()==12,"native Bright Warrior extends virtue and owner ritual charge");
            h.HP=1;old=h.buff(Virtue.Fearless.class).cooldown();
            h.damage(100,new Rat(),DamageTag.PHYSICAL);
            check(h.HP==1&&r.party.life(seat)==CoopParty.Life.ACTIVE&&h.buff(Talent.DyingWill.class)!=null
                    &&p.buff(Talent.DyingWill.class)==null&&Math.abs(h.buff(Virtue.Fearless.class).cooldown()-(old-50f))<.001f,"Never Compromise trades elapsed native virtue and prevents only owner's lethal hit");
            h.buff(Virtue.Fearless.class).detach();
            for(int i=0;i<1000&&h.buff(Talent.DyingWill.class)!=null;i++)CoopWandAreaSmoke.next(r);
            check(h.buff(Talent.DyingWill.class)==null&&h.buff(Talent.HeavyWound.class)!=null&&p.buff(Talent.HeavyWound.class)==null,"actual scheduled heavy wound penalty");
            h.HP=h.HT;
            if(!actual)for(Hero owner:r.party.heroes()){
                owner.heroClass=HeroClass.MAGE;owner.subClass=HeroSubClass.NONE;owner.talents.clear();Talent.initClassTalents(owner);
            }
            Bundle state=r.checkpoint(),proof=new Bundle();
            proof.put("reason",ra.reason);proof.put("reasonActor",ra.id());proof.put("charges",a.charges());proof.put("kills",dagger.killsToRitual());
            state.put("promotion_proof",proof);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(state);}
            check(Dungeon.hero==r.party.heroes()[0],"no authority hero swap");
            System.out.println("PASS native Pious promotion kit and personal talents seat="+seat+" actual="+actual);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=true; // Production admission regression.
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-pious-promotion-"),"0.3.2fix1",1006);
            if(args[1].equals("write")){
                HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){write(r,seat,actual,args[2]);}
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                Bundle state=store.read(),proof=state.getBundle("promotion_proof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];SprayGun gun=FriarSpray.gun(h);
                    check(gun.coopLoaded().equals("HEALING")&&gun.charges()==proof.getInt("charges")
                            &&FriarSpray.reason(h).id()==proof.getInt("reasonActor")&&FriarSpray.reason(h).reason==proof.getInt("reason")
                            &&PiousRitual.dagger(h).killsToRitual()==proof.getInt("kills")&&PiousRitual.dagger(p)==null,"fresh JVM actual personal kit persistence");
                    if(actual){
                        check(h.heroClass==HeroClass.FRIAR&&h.subClass==HeroSubClass.PIOUS&&h.pointsInTalent(Talent.FAST_RELOAD)==2
                                &&h.pointsInTalent(Talent.NEVER_COMPROMISE)==1,"native class, promotion and talent choices restored");
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        p.HP=1;int hp=p.HP;
                        FriarSpray.act(r,h,Kind.SPRAY_GUN,handle(r,h,gun),p.pos,true);
                        check(p.HP>hp&&gun.charges()==proof.getInt("charges")-1,"resumed native spray after restore");
                    }
                    System.out.println("PASS fresh JVM Pious promotion seat="+seat+" actual="+actual);
                }
            }
        }
    }
    public static final class FriarPrayer {
        public static void fixture(CoopGeneratedRun r,int seat,boolean actual)throws Exception{
            FriarSpray.fixture(r,actual);
            java.lang.reflect.Field field=CoopParty.class.getDeclaredField("crownUnlocked");
            field.setAccessible(true);field.setBoolean(r.party,true);
            r.party.ledger().registerBoss(20,0,100001);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.lvl=30;p.lvl=1;h.HT=100;h.HP=40;p.HT=100;p.HP=30;
            FriarSpray.reason(h).reason=95;FriarSpray.reason(p).reason=65;
            int c=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,h,c);CoopFirstShopSmoke.moveFixture(r,p,c-r.floor.width());
            Buff.affect(h,Virtue.Fearless.class,100f);
            r.party.refreshVision();
        }
        static HolyPrayer.HolyPrayerBlessing blessing(Char h){return h.buff(HolyPrayer.HolyPrayerBlessing.class);}
        static void run(CoopGeneratedRun r,int seat,boolean actual,String path)throws Exception{
            fixture(r,seat,actual);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            CoopEquipmentSmoke.act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,false);
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_ARMOR_ABILITY,3,0,true);
            check(h.armorAbility instanceof HolyPrayer&&h.belongings.armor instanceof FriarArmor&&p.armorAbility==null,"one actual crown native armor selection");
            ClassArmor armor=(ClassArmor)h.belongings.armor;
            PiousPromotion.upgrade(r,h,Talent.PIOUS_FAITH,2);
            PiousPromotion.upgrade(r,h,Talent.SUPREME_BLESSING,1);
            PiousPromotion.upgrade(r,h,Talent.HATRED_OF_EVIL,2);
            CoopDuelistSmoke.ready(r,h);
            armor.charge=100;
            // Deterministic damage inputs for the original attack resolver; native
            // rat/skeleton properties, blessing and combat logic remain unchanged.
            Rat ally=new Rat(){
                @Override public int damageRoll(){return 10;}
                @Override public int attackSkill(Char target){return INFINITE_ACCURACY;}
            };
            ally.alignment=Char.Alignment.ALLY;ally.state=ally.PASSIVE;ally.pos=h.pos+1;ally.HT=100;ally.HP=30;r.floor.mobs.add(ally);Actor.add(ally);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton target=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton(){
                @Override public int drRoll(){return 0;}
            };
            target.pos=h.pos+2;target.state=target.PASSIVE;target.HT=target.HP=500;r.floor.mobs.add(target);Actor.add(target);
            r.party.refreshVision();CoopDuelistSmoke.ready(r,h);armor.charge=100;
            int hSkill=h.attackSkill(target),pSkill=p.attackSkill(target),expectedHP=Math.min(h.HT,h.HP+45);
            float before=Actor.absoluteTime()+h.cooldown(),virtue=h.buff(Virtue.Fearless.class).cooldown();
            CoopEquipmentSmoke.act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
            check(h.HP==expectedHP&&p.HP==70&&ally.HP==70&&FriarSpray.reason(h).reason==100&&FriarSpray.reason(p).reason==65
                    &&armor.charge==50&&Math.abs(Actor.absoluteTime()+h.cooldown()-before)<.001f&&r.driver.recovery(seat)==null,"native instantaneous owner charge, reason overflow and real ally heal: hp="+h.HP+"/"+p.HP+"/"+ally.HP+" HT="+h.HT+"/"+p.HT+" reason="+FriarSpray.reason(h).reason+"/"+FriarSpray.reason(p).reason+" charge="+armor.charge+" time="+(Actor.absoluteTime()+h.cooldown()-before)+" recovery="+r.driver.recovery(seat));
            check(blessing(h).accuracyAndEvasionFactor()==1.5f&&blessing(p).accuracyAndEvasionFactor()==2f&&blessing(ally).accuracyAndEvasionFactor()==2f
                    &&blessing(h).baneRank()==2&&blessing(p).baneRank()==2&&blessing(ally).baneRank()==2
                    &&h.attackSkill(target)==Math.round(hSkill*1.5f)&&p.attackSkill(target)==pSkill*2
                    &&Math.abs(h.buff(Virtue.Fearless.class).cooldown()-Math.min(Virtue.DURATION,virtue+75f))<.001f,"native owner-captured ranks, real accuracy and virtue duration: "+blessing(h).accuracyAndEvasionFactor()+"/"+blessing(p).accuracyAndEvasionFactor()+"/"+blessing(ally).accuracyAndEvasionFactor()+" ranks="+blessing(h).baneRank()+"/"+blessing(p).baneRank()+"/"+blessing(ally).baneRank()+" attack="+hSkill+"->"+h.attackSkill(target)+" "+pSkill+"->"+p.attackSkill(target)+" virtue="+virtue+"->"+h.buff(Virtue.Fearless.class).cooldown());
            check(ally.attack(target,1f,0f,1f)&&target.HP==486,"actual original combat resolver: captured +40 percent bane damage");
            ally.destroyWithoutRewards();target.destroyWithoutRewards();
            r.party.refreshVision();
            check(r.driver.journal().snapshot(seat).selfBuffDetails.stream().anyMatch(row->row.icon==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HOLYPRAER&&row.turns>0)
                    &&r.driver.journal().snapshot(1-seat).selfBuffDetails.stream().anyMatch(row->row.icon==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HOLYPRAER&&row.turns>0),"private native blessing durations");
            if(!actual)for(Hero owner:r.party.heroes()){
                owner.heroClass=HeroClass.MAGE;owner.subClass=HeroSubClass.NONE;owner.talents.clear();Talent.initClassTalents(owner);
            }
            Bundle state=r.checkpoint(),proof=new Bundle();
            proof.put("mine",blessing(h).id());proof.put("peer",blessing(p).id());
            state.put("prayer_proof",proof);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(state);}
            if(!actual){h.heroClass=HeroClass.FRIAR;Talent.initClassTalents(h);Talent.initArmorTalents(h);}
            blessing(p).detach();p.damage(1000,new Rat(),DamageTag.PHYSICAL,DamageTag.NO_ARMOR);
            check(r.party.life(1-seat)==CoopParty.Life.DOWNED,"controlled native downing before second prayer");
            armor.charge=100;
            CoopEquipmentSmoke.act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
            check(p.HP==0&&blessing(p)==null&&r.party.life(1-seat)==CoopParty.Life.DOWNED,"holy prayer cannot resurrect or bless a downed partner");
            armor.charge=0;
            CoopEquipmentSmoke.act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,false);
            check(Dungeon.hero==r.party.heroes()[0],"no hero swap");
            System.out.println("PASS native personal Holy Prayer seat="+seat+" actual="+actual);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>3&&args[3].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-friar-prayer-"),"0.3.2fix1",1006);
            if(args[1].equals("write")){
                HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){run(r,seat,actual,args[2]);}
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                Bundle state=store.read(),proof=state.getBundle("prayer_proof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    check(blessing(h).id()==proof.getInt("mine")&&blessing(p).id()==proof.getInt("peer")
                            &&blessing(h).baneRank()==2&&blessing(p).baneRank()==2&&blessing(h).accuracyAndEvasionFactor()==1.5f
                            &&blessing(p).accuracyAndEvasionFactor()==2f&&h.belongings.armor instanceof FriarArmor&&((ClassArmor)h.belongings.armor).charge==50
                            &&h.armorAbility instanceof HolyPrayer,"fresh JVM native ability, caster-specific blessing and armor charge");
                    if(actual){
                        check(h.heroClass==HeroClass.FRIAR&&h.pointsInTalent(Talent.HATRED_OF_EVIL)==2&&p.heroClass==HeroClass.FRIAR,"actual native class and talent choices");
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        int hp=p.HP;
                        CoopEquipmentSmoke.act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
                        check(p.HP>hp&&((ClassArmor)h.belongings.armor).charge<1,"actual cast after fresh restore");
                    }
                    System.out.println("PASS fresh JVM native prayer seat="+seat+" actual="+actual);
                }
            }
        }
    }
    public static final class FriarDose {
        public static void fixture(CoopGeneratedRun r,int seat,boolean actual)throws Exception{
            FriarPrayer.fixture(r,seat,actual);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            FriarSpray.reason(h).reason=35;FriarSpray.reason(p).reason=45;
            for(Hero hero:new Hero[]{h,p}){
                Buff.affect(hero,Panic.class,100f);Buff.affect(hero,Weakness.class,100f);
                hero.buff(Hunger.class).level=150f;
            }
            r.party.refreshVision();
        }
        static void run(CoopGeneratedRun r,int seat,boolean actual,String path)throws Exception{
            fixture(r,seat,actual);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            CoopEquipmentSmoke.act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,false);
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_ARMOR_ABILITY,1,0,true);
            check(h.armorAbility instanceof ReasonDose&&h.belongings.armor instanceof FriarArmor&&p.armorAbility==null,"real owner armor choice");
            CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,Talent.PIOUS_FAITH.ordinal()+1,0,false);
            PiousPromotion.upgrade(r,h,Talent.HEART_DOSE,2);PiousPromotion.upgrade(r,h,Talent.SHIELD_DOSE,3);
            PiousPromotion.upgrade(r,h,Talent.CALM_DOSE,3);PiousPromotion.upgrade(r,h,Talent.HEROIC_ENERGY,1);
            CoopDuelistSmoke.ready(r,h);
            ClassArmor armor=(ClassArmor)h.belongings.armor;armor.charge=100;
            float before=Actor.absoluteTime()+h.cooldown(),hunger=h.buff(Hunger.class).level,peerHunger=p.buff(Hunger.class).level;
            int hp=h.HP,peerHP=p.HP,shield=h.shielding(),peerShield=p.shielding();
            int expectedReason=Math.min(100,FriarSpray.reason(h).reason+50),peerReason=FriarSpray.reason(p).reason;
            float expectedCharge=100-h.armorAbility.chargeUse(h);
            check(Math.abs(expectedCharge-56)<.001f,"native HEROIC_ENERGY cost reduction");
            CoopEquipmentSmoke.act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
            PotionOfCleansing.Cleanse cleanse=h.buff(PotionOfCleansing.Cleanse.class);
            check(FriarSpray.reason(h).reason==expectedReason&&FriarSpray.reason(p).reason==peerReason&&h.buff(Panic.class)==null&&p.buff(Panic.class)!=null
                    &&h.HP==Math.min(h.HT,hp+Math.round(h.HT*.15f))&&p.HP==peerHP
                    &&h.shielding()==shield+40&&p.shielding()==peerShield,"actual owner-only reason, HP, shield and panic removal: reason="+FriarSpray.reason(h).reason+"/"+FriarSpray.reason(p).reason+" HP="+hp+"->"+h.HP+"/"+peerHP+"->"+p.HP+" HT="+h.HT+" shield="+shield+"->"+h.shielding()+"/"+peerShield+"->"+p.shielding()+" panic="+(h.buff(Panic.class)!=null)+"/"+(p.buff(Panic.class)!=null));
            check(h.buff(Weakness.class)==null&&p.buff(Weakness.class)!=null&&cleanse!=null&&p.buff(PotionOfCleansing.Cleanse.class)==null
                    &&Math.abs(cleanse.cooldown()-7)<.001f&&h.buff(Virtue.Fearless.class)!=null
                    &&h.buff(Hunger.class).level==hunger&&p.buff(Hunger.class).level==peerHunger,"native calm immunity, no hunger restoration and peer unaffected");
            Buff.affect(h,Weakness.class,5f);
            check(h.buff(Weakness.class)==null&&Math.abs(armor.charge-expectedCharge)<.001f
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-before)<.001f&&r.driver.recovery(seat)==null,"actual immunity and zero-time personal cost");
            r.party.refreshVision();
            check(r.driver.journal().snapshot(seat).selfBuffDetails.stream().anyMatch(row->row.icon==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.IMMUNITY&&row.turns>0)
                    &&r.driver.journal().snapshot(1-seat).selfBuffDetails.stream().noneMatch(row->row.icon==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.IMMUNITY),"private immunity details");
            if(!actual)for(Hero owner:r.party.heroes()){
                owner.heroClass=HeroClass.MAGE;owner.subClass=HeroSubClass.NONE;owner.talents.clear();Talent.initClassTalents(owner);
            }
            Bundle checkpoint=r.checkpoint(),proof=new Bundle();
            proof.put("reason",FriarSpray.reason(h).id());proof.put("reasonValue",expectedReason);proof.put("peerReason",peerReason);proof.put("cleanse",cleanse.id());
            proof.put("shield",h.buff(Barrier.class).id());proof.put("charge",armor.charge);
            checkpoint.put("dose_proof",proof);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(checkpoint);}
            check(Dungeon.hero==r.party.heroes()[0],"no hero swap");
            System.out.println("PASS native personal Reason Dose seat="+seat+" actual="+actual);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>3&&args[3].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-friar-dose-"),"0.3.2fix1",1006);
            if(args[1].equals("write")){
                HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){run(r,seat,actual,args[2]);}
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                Bundle state=store.read(),proof=state.getBundle("dose_proof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ClassArmor armor=(ClassArmor)h.belongings.armor;
                    check(h.armorAbility instanceof ReasonDose&&FriarSpray.reason(h).id()==proof.getInt("reason")
                            &&h.buff(PotionOfCleansing.Cleanse.class).id()==proof.getInt("cleanse")
                            &&h.buff(Barrier.class).id()==proof.getInt("shield")&&h.shielding()==40
                            &&Math.abs(armor.charge-proof.getFloat("charge"))<.001f&&FriarSpray.reason(h).reason==proof.getInt("reasonValue")
                            &&FriarSpray.reason(p).reason==proof.getInt("peerReason")&&p.buff(PotionOfCleansing.Cleanse.class)==null,"fresh native ability, exact buff/Reason actor identity and resources");
                    if(actual){
                        check(h.heroClass==HeroClass.FRIAR&&h.pointsInTalent(Talent.HEART_DOSE)==2&&h.pointsInTalent(Talent.CALM_DOSE)==3,"real armor talent restoration");
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        CoopDuelistSmoke.ready(r,h);
                        int hp=h.HP,shield=h.shielding();float cost=h.armorAbility.chargeUse(h),before=armor.charge;
                        CoopEquipmentSmoke.act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
                        check(FriarSpray.reason(h).reason==100&&h.HP==Math.min(h.HT,hp+Math.round(h.HT*.15f))
                                &&h.shielding()==shield+40&&Math.abs(armor.charge-before+cost)<.001f,"second native dose after restoration");
                        CoopEquipmentSmoke.act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,false);
                    }
                    System.out.println("PASS fresh JVM native dose seat="+seat+" actual="+actual);
                }
            }
        }
    }
    public static final class FriarConcentrated {
        public static void fixture(CoopGeneratedRun r,int seat,boolean actual)throws Exception{
            FriarPrayer.fixture(r,seat,actual);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            p.HP=5;FriarSpray.potion(h,new PotionOfHealing());FriarSpray.potion(h,new PotionOfToxicGas());
            FriarSpray.reason(h).reason=80;FriarSpray.reason(p).reason=65;
            Dungeon.energy=0;r.party.refreshVision();
        }
        public static void coneFixture(CoopGeneratedRun r,int seat,boolean actual)throws Exception{
            fixture(r,seat,actual);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            // Controlled subclass fixture; production Alchemist admission stays closed.
            h.subClass=HeroSubClass.ALCHEMIST;Talent.initSubclassTalents(h);h.ensureSubclassBuffs();
            int c=h.pos,w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,p,c+2+w);
            CoopWandAreaSmoke.rat(r,c+1,2000,2000);CoopWandAreaSmoke.rat(r,c+2-w,2000,2000);
            r.party.refreshVision();
        }
        static void cone(CoopGeneratedRun r,int seat,boolean actual)throws Exception{
            coneFixture(r,seat,actual);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];SprayGun gun=FriarSpray.gun(h);
            Rat a=(Rat)Actor.findChar(h.pos+1),b=(Rat)Actor.findChar(h.pos+2-r.floor.width());
            choose(r,h);prepare(r,h,true);
            PotionOfHealing heal=h.belongings.getItem(PotionOfHealing.class);
            FriarSpray.act(r,h,Kind.SPRAY_LOAD_POTION,handle(r,h,gun),handle(r,h,heal),true);
            p.HP=5;
            seededSpray(r,h,gun,h.pos+3,99L);
            check(p.HP==100&&p.shielding()==5&&p.buff(Corrosion.class)==null&&p.buff(Weakness.class)==null
                    &&a.buff(Corrosion.class)!=null&&b.buff(Corrosion.class)!=null&&a.buff(Weakness.class)!=null&&b.buff(Weakness.class)!=null
                    &&a.buff(Corrosion.class).responsibleChar(a)==h&&b.buff(Corrosion.class).responsibleChar(b)==h
                    &&a.HP<2000&&b.HP<2000&&r.party.combatStats().run(seat).dealt==4000-a.HP-b.HP
                    &&r.driver.journal().snapshot(seat).event.castTrace().length>6&&!gun.coopConcentrated()&&gun.charges()==11,
                    "native concentration and same random compatible effects affect both cone enemies; enhanced ally heal and overflow shield without friendly harm: ally="+p.HP+"/"+p.shielding()+" enemy="+a.HP+"/"+b.HP+" dealt="+r.party.combatStats().run(seat).dealt+" corrosions="+(a.buff(Corrosion.class)!=null)+"/"+(b.buff(Corrosion.class)!=null));
            System.out.println("PASS native concentrated Alchemist cone seat="+seat+" actual="+actual);
        }
        static void choose(CoopGeneratedRun r,Hero h){
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_ARMOR_ABILITY,2,0,true);
            check(h.armorAbility instanceof ConcentratedPotion&&h.belongings.armor instanceof FriarArmor,"native concentrated armor choice");
            PiousPromotion.upgrade(r,h,Talent.CONCENTRATED_ESSENCE,2);PiousPromotion.upgrade(r,h,Talent.REAGENT_ENHANCEMENT,2);
            PiousPromotion.upgrade(r,h,Talent.REUSE_REAGENT,2);
        }
        static void prepare(CoopGeneratedRun r,Hero h,boolean valid){
            CoopEquipmentSmoke.act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,valid);
        }
        static void seededSpray(CoopGeneratedRun r,Hero h,SprayGun gun,int cell,long seed){
            CoopDuelistSmoke.ready(r,h);
            com.watabou.utils.Random.pushGenerator(seed);
            try{FriarSpray.act(r,h,Kind.SPRAY_GUN,handle(r,h,gun),cell,true);}
            finally{com.watabou.utils.Random.popGenerator();}
        }
        static void run(CoopGeneratedRun r,int seat,boolean actual,String path)throws Exception{
            fixture(r,seat,actual);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            SprayGun gun=FriarSpray.gun(h),peerGun=FriarSpray.gun(p);
            choose(r,h);ClassArmor armor=(ClassArmor)h.belongings.armor;
            check(gun.charges()==6&&gun.coopMaxCharges()==12&&h.armorAbility.chargeUse(h)==35,"native low-ammo full price");
            gun.detachAll(h.belongings.backpack);
            prepare(r,h,false);
            check(!gun.coopConcentrated()&&peerGun.charges()==6,"cannot use peer gun or charge armor with own gun absent");
            check(gun.collect(h.belongings.backpack),"restore physical test gun");h.quickSlots().setSlot(0,gun);
            CoopDuelistSmoke.ready(r,h);armor.charge=100;float before=Actor.absoluteTime()+h.cooldown();
            prepare(r,h,true);
            check(gun.coopConcentrated()&&gun.charges()==12&&gun.coopLoaded().equals("NONE")&&peerGun.charges()==6&&!peerGun.coopConcentrated()
                    &&gun.buffedLvl()==10&&Math.abs(armor.charge-65f)<.001f
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-before-1)<.001f&&r.driver.recovery(seat)!=null,"native +6 capped refill, +4 potency, full cost, one turn and one marker");
            PotionOfHealing healing=h.belongings.getItem(PotionOfHealing.class);
            FriarSpray.act(r,h,Kind.SPRAY_LOAD_POTION,handle(r,h,gun),handle(r,h,healing),true);
            check(gun.coopConcentrated()&&gun.coopLoaded().equals("HEALING")&&!h.belongings.backpack.contains(healing),"normal physical potion load preserves concentration");
            CoopDuelistSmoke.ready(r,h);float charge=armor.charge;
            check(Math.abs(h.armorAbility.chargeUse(h)-24.5f)<.001f,"native Reuse Reagent discount at >6 rounds");
            prepare(r,h,true);
            check(gun.charges()==12&&gun.coopConcentrated()&&Math.abs(armor.charge-charge+24.5f)<.001f,"native capped second prep cannot bank extra enhanced shots");
            p.HP=5;
            // Fixed seed in this isolated fixture gives TOXIC_GAS and STRENGTH
            // as the original two additional effects. Friendly support remains safe.
            seededSpray(r,h,gun,p.pos,99L);
            check(p.HP==85&&p.buff(Poison.class)==null&&p.buff(Weakness.class)==null&&!gun.coopConcentrated()
                    &&gun.charges()==11&&gun.buffedLvl()==6,"native one-shot +20 heal and allied protection");
            p.HP=5;FriarSpray.act(r,h,Kind.SPRAY_GUN,handle(r,h,gun),p.pos,true);
            check(p.HP==65&&gun.charges()==10&&!gun.coopConcentrated(),"next ordinary shot restores native normal potency and cost");
            PotionOfToxicGas toxic=h.belongings.getItem(PotionOfToxicGas.class);
            FriarSpray.act(r,h,Kind.SPRAY_LOAD_POTION,handle(r,h,gun),handle(r,h,toxic),true);
            CoopDuelistSmoke.ready(r,h);prepare(r,h,true);
            Rat rat=CoopWandAreaSmoke.rat(r,h.pos+1,2000,2000);
            r.party.refreshVision();CoopDuelistSmoke.ready(r,h);before=Actor.absoluteTime()+h.cooldown();
            // This seed gives native HASTE + STRENGTH alongside TOXIC_GAS.
            seededSpray(r,h,gun,rat.pos,32L);
            check(rat.buff(Weakness.class)!=null&&rat.buff(Cripple.class)!=null&&rat.buff(Poison.class)!=null
                    &&rat.buff(Poison.class).responsibleChar(rat)==h&&h.buff(SprayGun.HasteSprayCooldown.class)!=null
                    &&Math.round(h.buff(SprayGun.HasteSprayCooldown.class).cooldown())==29&&p.buff(SprayGun.HasteSprayCooldown.class)==null
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-before)<.001f&&r.driver.recovery(seat)==null
                    &&!gun.coopConcentrated()&&gun.charges()==11,"actual compatible random effects, original rare haste zero-time cooldown and exact owner attribution");
            check(Math.round(rat.buff(Weakness.class).cooldown())==14&&Math.round(rat.buff(Cripple.class).cooldown())==7,"native enhanced effect durations");
            rat.destroyWithoutRewards();r.party.refreshVision();CoopDuelistSmoke.ready(r,h);
            armor.charge=40;prepare(r,h,true);
            check(gun.coopConcentrated()&&gun.charges()==12&&gun.coopLoaded().equals("TOXIC_GAS")
                    &&FriarSpray.reason(h).reason==80&&FriarSpray.reason(p).reason==65&&Dungeon.energy==0,"pending concentration costs armor only");
            check(r.driver.journal().snapshot(seat).inventory.stream().anyMatch(row->"SprayGun".equals(row.knownType)&&row.sprayConcentrated)
                    &&r.driver.journal().snapshot(1-seat).inventory.stream().noneMatch(row->row.sprayConcentrated),"private pending marker");
            if(!actual)for(Hero owner:r.party.heroes()){
                owner.heroClass=HeroClass.MAGE;owner.subClass=HeroSubClass.NONE;owner.talents.clear();Talent.initClassTalents(owner);
            }
            Bundle state=r.checkpoint(),proof=new Bundle();proof.put("charge",armor.charge);state.put("concentrated_proof",proof);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(state);}
            check(Dungeon.hero==r.party.heroes()[0],"no authority hero swap");
            System.out.println("PASS native Concentrated Potion seat="+seat+" actual="+actual);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>3&&args[3].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-friar-concentrated-"),"0.3.2fix1",1006);
            if(args[1].equals("cone")){
                HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){cone(r,seat,actual);}
            }else if(args[1].equals("write")){
                HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){run(r,seat,actual,args[2]);}
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                Bundle state=store.read(),proof=state.getBundle("concentrated_proof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];SprayGun gun=FriarSpray.gun(h);
                    check(h.armorAbility instanceof ConcentratedPotion&&gun.coopConcentrated()&&gun.charges()==12
                            &&gun.coopLoaded().equals("TOXIC_GAS")&&!FriarSpray.gun(p).coopConcentrated()
                            &&Math.abs(((ClassArmor)h.belongings.armor).charge-proof.getFloat("charge"))<.001f,"fresh JVM exact pending physical charge and native armor");
                    if(actual){
                        check(h.heroClass==HeroClass.FRIAR&&h.pointsInTalent(Talent.REAGENT_ENHANCEMENT)==2&&gun.buffedLvl()==10,"actual class and talent ranks");
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        Rat rat=CoopWandAreaSmoke.rat(r,h.pos+1,2000,2000);r.party.refreshVision();
                        seededSpray(r,h,gun,rat.pos,32L);
                        check(!gun.coopConcentrated()&&gun.charges()==11&&rat.buff(Poison.class)!=null,"actual restored next-shot effect consumed once");
                    }
                    System.out.println("PASS fresh JVM native Concentrated Potion seat="+seat+" actual="+actual);
                }
            }
        }
    }
    /** Controlled native Friar talents using production admission. */
    public static final class FriarTalents {
        private static final Talent[] BASE={Talent.WHISPERING_MEAL,Talent.LIQUID_BARRIER,Talent.HUMAN_GLORY};
        private static final Talent[] ALCHEMIST={Talent.ALCHEMY_SHIELD,Talent.CLOSE_BLAST,Talent.CONSERVATION};
        public static void fixture(CoopGeneratedRun r,int seat,boolean actual)throws Exception{
            FriarSpray.fixture(r,actual);
            PiousPromotion.masteryFixture(r);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.lvl=20;p.lvl=1;h.HT=h.HP=p.HT=p.HP=100;
            check(actual&&CoopParty.portedSubclass(HeroSubClass.ALCHEMIST),"production Alchemist admission");
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c);CoopFirstShopSmoke.moveFixture(r,p,c+2+w);
            h.viewDistance=1;p.viewDistance=8;
            Rat near=CoopWandAreaSmoke.rat(r,c+1,1000,1000),far=CoopWandAreaSmoke.rat(r,c+3,1000,1000);
            Actor.rebaseCoopActor(near,100);Actor.rebaseCoopActor(far,100);
            com.shatteredpixel.shatteredpixeldungeon.items.food.Food food=new com.shatteredpixel.shatteredpixeldungeon.items.food.Food();
            check(food.collect(h.belongings.backpack),"real food");
            com.shatteredpixel.shatteredpixeldungeon.items.food.Tincture tincture=new com.shatteredpixel.shatteredpixeldungeon.items.food.Tincture();
            check(tincture.collect(h.belongings.backpack),"real tincture");
            FriarSpray.potion(h,new PotionOfHaste());
            FriarSpray.potion(p,new PotionOfHaste());
            FriarSpray.reason(h).reason=20;FriarSpray.reason(p).reason=65;Dungeon.energy=1;
            r.party.refreshVision();
            check(h.fieldOfView[near.pos]&&!h.fieldOfView[far.pos]&&p.fieldOfView[far.pos],"different personal FOV");
        }
        static void write(CoopGeneratedRun r,int seat,boolean actual,String path)throws Exception{
            fixture(r,seat,actual);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.TATTEKI_NINJA.ordinal()+1,0,false);
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.ALCHEMIST.ordinal()+1,0,true);
            for(Talent talent:BASE)CoopEquipmentSmoke.act(r,p,Kind.UPGRADE_TALENT,talent.ordinal()+1,0,false);
            for(Talent talent:ALCHEMIST)CoopEquipmentSmoke.act(r,p,Kind.UPGRADE_TALENT,talent.ordinal()+1,0,false);
            Rat near=(Rat)Actor.findChar(h.pos+1),far=(Rat)Actor.findChar(h.pos+3);
            int accuracy=h.attackSkill(near),defense=h.defenseSkill(near),defense2=h.defenseSkill2(near),peerAccuracy=p.attackSkill(far);
            for(Talent talent:BASE)PiousPromotion.upgrade(r,h,talent,2);
            for(Talent talent:ALCHEMIST)PiousPromotion.upgrade(r,h,talent,1);
            check(Math.abs(h.attackSkill(near)-Math.round(accuracy*1.2f))<=1
                    &&Math.abs(h.defenseSkill(near)-Math.round(defense*1.2f))<=1
                    &&Math.abs(h.defenseSkill2(near)-Math.round(defense2*1.2f))<=1
                    &&p.attackSkill(far)==peerAccuracy,"native personal accuracy and both defense calculations "+accuracy+" -> "+h.attackSkill(near));
            com.shatteredpixel.shatteredpixeldungeon.items.food.Food food=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.food.Food.class);
            check(food.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.food.Food.class,"ordinary food fixture");
            int foodQty=food.quantity();CoopDuelistSmoke.ready(r,h);float time=Actor.absoluteTime()+h.cooldown();
            CoopEquipmentSmoke.act(r,h,Kind.EAT_RATION,handle(r,h,food),0,true);
            check(Math.abs(Actor.absoluteTime()+h.cooldown()-time-1f)<.001f&&(foodQty==1?!h.belongings.backpack.contains(food):food.quantity()==foodQty-1)
                    &&near.buff(Terror.class)!=null&&near.buff(Terror.class).object==h.id()
                    &&Math.abs(near.buff(Terror.class).cooldown()-4f)<.001f&&far.buff(Terror.class)==null,
                    "native one-turn food and fear only on personal visible enemy: time="+(Actor.absoluteTime()+h.cooldown()-time)+" food="+foodQty+"->"+food.quantity()+" near="+(near.buff(Terror.class)==null?"none":near.buff(Terror.class).object+"/"+near.buff(Terror.class).cooldown())+" far="+(far.buff(Terror.class)!=null)+" vis="+h.fieldOfView[near.pos]+"/"+h.fieldOfView[far.pos]);
            CoopDuelistSmoke.ready(r,h);
            com.shatteredpixel.shatteredpixeldungeon.items.food.Tincture tincture=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.food.Tincture.class);
            Buff.affect(h,Panic.class,20);Buff.affect(p,Panic.class,20);
            int before=FriarSpray.reason(h).reason,peerReason=FriarSpray.reason(p).reason;
            time=Actor.absoluteTime()+h.cooldown();
            CoopEquipmentSmoke.act(r,h,Kind.EAT_RATION,handle(r,h,tincture),0,true);
            check(Math.abs(Actor.absoluteTime()+h.cooldown()-time)<.001f&&!h.belongings.backpack.contains(tincture)
                    &&FriarSpray.reason(h).reason==Math.min(100,before+51)&&FriarSpray.reason(p).reason==peerReason
                    &&h.buff(Panic.class)==null&&p.buff(Panic.class)!=null,"native owner tincture recovery and zero duration");
            p.buff(Panic.class).detach();
            Potion potion=h.belongings.getItem(PotionOfHaste.class);
            CoopEquipmentSmoke.act(r,h,Kind.DRINK_POTION,handle(r,h,potion),0,true);
            check(h.buff(BlobImmunity.class)!=null&&h.buff(BlobImmunity.class).cooldown()>=9.99f
                    &&p.buff(BlobImmunity.class)==null&&h.isImmune(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas.class)
                    &&!p.isImmune(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas.class),"native private ten-turn liquid barrier");
            // Controlled deterministic trial roll 30: fails base 25%, succeeds with +2 35%.
            Reason reason=FriarSpray.reason(h);reason.kaoyan=true;
            for(int i=0;r.driver.due()!=reason&&i<1000;i++)CoopWandAreaSmoke.next(r);
            check(r.driver.due()==reason,"native scheduled sanity trial");
            com.watabou.utils.Random.pushGenerator(new java.util.Random(1){@Override public int nextInt(int bound){return bound==100?30:0;}});
            try{CoopTransitionSmoke.advance(r);}finally{com.watabou.utils.Random.popGenerator();}
            check(!reason.kaoyan&&h.hasBuffOfType(Virtue.class)&&!p.hasBuffOfType(Virtue.class)&&!h.hasBuffOfType(Suffering.class),"actual owner talent raises native virtue threshold");
            // Native reload: energy consumption provides the installed personal layer.
            FriarSpray.act(r,h,Kind.SPRAY_GUN,handle(r,h,FriarSpray.gun(h)),near.pos,true);
            FriarSpray.act(r,h,Kind.SPRAY_LOAD_ENERGY,handle(r,h,FriarSpray.gun(h)),0,true);
            check(h.buff(Talent.AlchemyShield.class)!=null&&h.buff(Talent.AlchemyShield.class).iconTextDisplay().equals("1")
                    &&p.buff(Talent.AlchemyShield.class)==null&&Dungeon.energy==0,"native one energy grants only purchased layer");
            if(!actual)for(Hero owner:r.party.heroes()){
                owner.heroClass=HeroClass.MAGE;owner.subClass=HeroSubClass.NONE;owner.talents.clear();Talent.initClassTalents(owner);
            }
            Bundle state=r.checkpoint(),proof=new Bundle();proof.put("seat",seat);proof.put("shield",h.buff(Talent.AlchemyShield.class).id());
            proof.put("reason",reason.id());state.put("friar_talent_proof",proof);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(state);}
            check(Dungeon.hero==r.party.heroes()[0],"no primary hero swap");
            System.out.println("PASS native owner Friar base talents and Alchemist upgrades seat="+seat+" actual="+actual);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=true; // Production admission regression.
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-friar-talents-"),"0.3.2fix1",1006);
            if(args[1].equals("write")){
                HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){write(r,seat,actual,args[2]);}
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                Bundle state=store.read(),proof=state.getBundle("friar_talent_proof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    if(actual){
                        for(Talent talent:BASE)check(h.pointsInTalent(talent)==2&&p.pointsInTalent(talent)==0,"personal base rank persists");
                        for(Talent talent:ALCHEMIST)check(h.pointsInTalent(talent)==1&&p.pointsInTalent(talent)==0,"personal Alchemist rank persists");
                        check(h.subClass==HeroSubClass.ALCHEMIST&&h.heroClass==HeroClass.FRIAR,"native class persists");
                    }
                    check(h.buff(Talent.AlchemyShield.class).id()==proof.getInt("shield")
                            &&FriarSpray.reason(h).id()==proof.getInt("reason")&&h.hasBuffOfType(Virtue.class)&&!p.hasBuffOfType(Virtue.class),
                            "fresh native shield, Reason actor and owner virtue");
                    System.out.println("PASS fresh JVM Friar talents seat="+seat+" actual="+actual);
                }
            }
        }
    }

    public static final class RavensEye {
        public static final class Gear {
            static com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword sword(Hero h){
                return h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword.class);
            }
            static com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger dagger(Hero h){
                return h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger.class);
            }
            static com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HandAxe axe(Hero h){
                return h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HandAxe.class);
            }
            static void put(Hero h,com.shatteredpixel.shatteredpixeldungeon.items.Item item,boolean cursed){
                item.level(3);item.levelKnown=false;item.cursedKnown=false;item.cursed=cursed;
                check(item.collect(h.belongings.backpack),"native unID gear");
            }
        }
        public static void fixture(CoopGeneratedRun r,int seat,boolean actual){
            FriarSpray.fixture(r,actual);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.lvl=p.lvl=5;h.HT=h.HP=p.HT=p.HP=100;
            Gear.put(h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword(),true);
            Gear.put(h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger(),false);
            Gear.put(h,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HandAxe(),true);
            Gear.put(p,new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword(),false);
            FriarSpray.reason(h).reason=65;FriarSpray.reason(p).reason=80;
            r.party.refreshVision();
        }
        static void write(CoopGeneratedRun r,int seat,boolean actual,String path)throws Exception{
            fixture(r,seat,actual);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.items.Item sword=Gear.sword(h),dagger=Gear.dagger(h),axe=Gear.axe(h),peer=Gear.sword(p);
            check(r.party.ravenInspectCost(h,sword)==0&&!sword.cursedKnown&&!sword.levelKnown,"no talent, no permission");
            CoopEquipmentSmoke.act(r,h,Kind.RAVENS_INSPECT,handle(r,h,sword),0,false);
            PiousPromotion.upgrade(r,h,Talent.RAVENS_EYE,1);
            PiousPromotion.upgrade(r,p,Talent.RAVENS_EYE,1);
            check(r.party.ravenInspectCost(h,sword)==30&&r.party.ravenInspectCost(h,peer)==0,"rank one personal permission");
            CoopEquipmentSmoke.act(r,h,Kind.RAVENS_INSPECT,handle(r,p,peer),0,false);
            CoopEquipmentSmoke.act(r,p,Kind.RAVENS_INSPECT,handle(r,h,sword),0,false);
            CoopDuelistSmoke.ready(r,h);float time=Actor.absoluteTime()+h.cooldown();int id=handle(r,h,sword);
            FriarSpray.act(r,h,Kind.RAVENS_INSPECT,id,0,true);
            check(sword.cursedKnown&&sword.cursed&&!sword.levelKnown&&!sword.isIdentified()&&!peer.cursedKnown
                    &&FriarSpray.reason(h).reason==35&&FriarSpray.reason(p).reason==80&&r.party.ravenInspectCost(h,sword)==0
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-time-1f)<.001f&&r.driver.recovery(seat)!=null,"native one turn, rank one 30 Reason and only native curse flag");
            CoopEquipmentSmoke.act(r,h,Kind.RAVENS_INSPECT,id,0,false);
            CoopEquipmentSmoke.act(r,h,Kind.RAVENS_INSPECT,handle(r,h,sword),0,false);
            CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,Talent.RAVENS_EYE.ordinal()+1,1,true);
            check(r.party.ravenInspectCost(h,dagger)==20,"rank two price 20");
            FriarSpray.act(r,h,Kind.RAVENS_INSPECT,handle(r,h,dagger),0,true);
            check(dagger.cursedKnown&&!dagger.cursed&&!dagger.levelKnown&&!dagger.isIdentified()
                    &&FriarSpray.reason(h).reason==15&&!axe.cursedKnown&&r.party.ravenInspectCost(h,axe)==0,"uncursed actual reveal, unaffordable third item");
            CoopEquipmentSmoke.act(r,h,Kind.RAVENS_INSPECT,handle(r,h,axe),0,false);
            check(!axe.cursedKnown&&!peer.cursedKnown&&FriarSpray.reason(h).reason==15&&FriarSpray.reason(p).reason==80,"rejections do not mutate material or resource");
            if(!actual)for(Hero owner:r.party.heroes()){owner.heroClass=HeroClass.MAGE;owner.talents.clear();Talent.initClassTalents(owner);}
            Bundle state=r.checkpoint(),proof=new Bundle();proof.put("reason",FriarSpray.reason(h).id());state.put("raven_proof",proof);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(state);}
            check(Dungeon.hero==r.party.heroes()[0],"no hero swap");
            System.out.println("PASS native Raven Eye both ranks, one-turn exact curse reveal seat="+seat+" actual="+actual);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>3&&args[3].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-raven-"),"0.3.2fix1",1006);
            if(args[1].equals("write")){
                HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){write(r,seat,actual,args[2]);}
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                Bundle state=store.read(),proof=state.getBundle("raven_proof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    check(Gear.sword(h).cursedKnown&&Gear.sword(h).cursed&&!Gear.sword(h).levelKnown
                            &&Gear.dagger(h).cursedKnown&&!Gear.dagger(h).cursed&&!Gear.dagger(h).levelKnown
                            &&!Gear.axe(h).cursedKnown&&!Gear.sword(p).cursedKnown
                            &&FriarSpray.reason(h).id()==proof.getInt("reason")&&FriarSpray.reason(h).reason==15&&FriarSpray.reason(p).reason==80,
                            "fresh JVM exact physical curse flags and owner Reason");
                    if(actual)check(h.heroClass==HeroClass.FRIAR&&h.pointsInTalent(Talent.RAVENS_EYE)==2&&p.pointsInTalent(Talent.RAVENS_EYE)==1
                            &&r.party.ravenInspectCost(h,Gear.axe(h))==0&&r.party.ravenInspectCost(p,Gear.sword(p))==30,"exact native ability across process");
                    System.out.println("PASS fresh JVM native Raven Eye seat="+seat+" actual="+actual);
                }
            }
        }
    }

    /** Paid finite native Friar shop entitlement; actual generated D6 merchant. */
    public static final class TinctureShop {
        static java.util.List<CoopShopBook.OfferView> offers(CoopGeneratedRun r,int slot){
            return CoopFirstShopSmoke.offers(r,slot,CoopShopBook.Category.PERSONAL_TINCTURE);
        }
        static java.util.Set<Integer> ids(CoopGeneratedRun r,int slot){return CoopFirstShopSmoke.ids(offers(r,slot));}
        static int count(Hero hero){return CoopItemTransferSmoke.count(hero,com.shatteredpixel.shatteredpixeldungeon.items.food.Tincture.class);}
        public static void fixture(CoopGeneratedRun r,int seat,boolean actual){
            FriarSpray.fixture(r,actual);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.lvl=p.lvl=5;h.HT=h.HP=p.HT=p.HP=100;
            PiousPromotion.upgrade(r,h,Talent.TRANQUIL_TINCTURE,2);
            PiousPromotion.upgrade(r,p,Talent.TRANQUIL_TINCTURE,1);
            check(com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ShopRoom.tincturesToSpawn(h)==3
                    &&com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ShopRoom.tincturesToSpawn(p)==2,"native original ranks-to-stock rule");
            CoopArmbandSmoke.CoopArmbandShopSmoke.fixture(r,seat);
            Dungeon.gold=500;FriarSpray.reason(h).reason=20;FriarSpray.reason(p).reason=65;
            r.party.refreshVision();
            check(Dungeon.depth==6&&count(h)==0&&count(p)==0,"native D6 actual shop no free tinctures");
        }
        static void write(CoopGeneratedRun r,int seat,boolean actual,String path)throws Exception{
            fixture(r,seat,actual);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            java.util.List<CoopShopBook.OfferView> mine=offers(r,seat),peer=offers(r,1-seat);
            check(mine.size()==3&&peer.size()==2&&java.util.Collections.disjoint(ids(r,seat),ids(r,1-seat)),"distinct native quota per eligible seat");
            java.util.Set<Integer> mineIds=ids(r,seat),peerIds=ids(r,1-seat);
            int id=mine.get(0).id,peerId=peer.get(0).id,price=mine.get(0).price;
            check(price==50&&peer.get(0).price==price&&mine.get(0).quantity==1&&mine.get(0).canBuyHere&&peer.get(0).canBuyHere,
                    "native actual merchant price and single-unit offers");
            for(com.shatteredpixel.shatteredpixeldungeon.items.Heap heap:r.floor.heaps.valueList())
                check(heap.type!=com.shatteredpixel.shatteredpixeldungeon.items.Heap.Type.FOR_SALE
                        ||!(heap.peek() instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.Tincture),"no primary-generated duplicate physical stock");
            CoopEquipmentSmoke.act(r,h,Kind.BUY_OFFER,peerId,0,false);
            CoopEquipmentSmoke.act(r,p,Kind.BUY_OFFER,id,0,false);
            check(Dungeon.gold==500&&count(h)==0&&count(p)==0,"forged offer unchanged");
            CoopEquipmentSmoke.act(r,h,Kind.BUY_OFFER,id,0,true);mineIds.remove(id);
            check(Dungeon.gold==500-price&&count(h)==1&&count(p)==0&&mineIds.equals(ids(r,seat))&&peerIds.equals(ids(r,1-seat)),"one actual purchase, other private quota unaffected");
            CoopEquipmentSmoke.act(r,h,Kind.BUY_OFFER,id,0,false);
            CoopEquipmentSmoke.act(r,p,Kind.BUY_OFFER,peerId,0,true);peerIds.remove(peerId);
            check(Dungeon.gold==500-2*price&&count(h)==1&&count(p)==1,"shared gold debited exactly twice");
            com.shatteredpixel.shatteredpixeldungeon.items.food.Tincture tincture=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.food.Tincture.class);
            CoopEquipmentSmoke.act(r,h,Kind.EAT_RATION,handle(r,h,tincture),0,true);
            check(count(h)==0&&count(p)==1&&FriarSpray.reason(h).reason==71&&FriarSpray.reason(p).reason==65,"real purchased native tincture consumed and distinct Reason");
            // Let the native multi-turn food operation finish before both vote.
            for(int i=0;r.driver.recovery(0)!=null||r.driver.recovery(1)!=null;i++){
                check(i<500,"complete authentic food recovery");CoopWandAreaSmoke.next(r);
            }
            // Return through actual stair transitions, not a direct ledger reset.
            com.shatteredpixel.shatteredpixeldungeon.levels.Level shopFloor=r.floor;
            CoopTransitionSmoke.clearThreats(r);
            com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition entrance=CoopTransitionSmoke.stair(r.floor,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_ENTRANCE);
            CoopTransitionSmoke.place(r,entrance);CoopTransitionSmoke.untilHero(r);CoopTransitionSmoke.vote(r,entrance);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==5,"actual revisit stair");
            CoopTransitionSmoke.clearThreats(r);CoopFirstShopSmoke.descend(r);
            check(r.floor==shopFloor&&Dungeon.depth==6,"retained physical floor");
            CoopTransitionSmoke.clearThreats(r);
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper){
                CoopFirstShopSmoke.moveFixture(r,h,CoopTransitionSmoke.adjacent(r.floor,m.pos));
                CoopFirstShopSmoke.moveFixture(r,p,CoopTransitionSmoke.adjacent(r.floor,m.pos));break;
            }
            check(mineIds.equals(ids(r,seat))&&peerIds.equals(ids(r,1-seat))&&Dungeon.gold==400,"finite shop allocation survives actual revisit");
            if(!actual)for(Hero owner:r.party.heroes()){owner.heroClass=HeroClass.MAGE;owner.talents.clear();Talent.initClassTalents(owner);}
            Bundle state=r.checkpoint(),proof=new Bundle();proof.put("mine",mineIds.stream().mapToInt(Integer::intValue).toArray());proof.put("peer",peerIds.stream().mapToInt(Integer::intValue).toArray());state.put("tincture_shop_proof",proof);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(state);}
            System.out.println("PASS native generated D6 personal tincture quota, wallet and revisit seat="+seat+" actual="+actual);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>3&&args[3].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-tincture-shop-"),"0.3.2fix1",1006);
            if(args[1].equals("write")){
                HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){write(r,seat,actual,args[2]);}
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                Bundle state=store.read(),proof=state.getBundle("tincture_shop_proof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    java.util.Set<Integer> mine=new java.util.HashSet<>(),peer=new java.util.HashSet<>();
                    for(int n:proof.getIntArray("mine"))mine.add(n);for(int n:proof.getIntArray("peer"))peer.add(n);
                    check(mine.equals(ids(r,seat))&&peer.equals(ids(r,1-seat))&&count(h)==0&&count(p)==1
                            &&Dungeon.gold==400&&FriarSpray.reason(h).reason==71&&FriarSpray.reason(p).reason==65,"fresh JVM exact owner offer IDs, paid inventory and shared wallet");
                    if(actual)check(h.heroClass==HeroClass.FRIAR&&h.pointsInTalent(Talent.TRANQUIL_TINCTURE)==2&&p.pointsInTalent(Talent.TRANQUIL_TINCTURE)==1,"actual native ranks");
                    for(int n=0;n<2;n++)r.party.inputs().setConnected(n,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    CoopEquipmentSmoke.act(r,h,Kind.BUY_OFFER,ids(r,seat).iterator().next(),0,true);
                    check(count(h)==1&&count(p)==1&&ids(r,seat).size()==1&&ids(r,1-seat).size()==1&&Dungeon.gold==350,"actual fresh process purchase once, no restock");
                    System.out.println("PASS fresh JVM native tincture shop seat="+seat+" actual="+actual);
                }
            }
        }
    }

    public static final class ReasonTorch {
        static com.shatteredpixel.shatteredpixeldungeon.items.Torch torch(Hero owner){
            return owner.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.Torch.class);
        }
        static int count(Hero owner){return CoopItemTransferSmoke.count(owner,com.shatteredpixel.shatteredpixeldungeon.items.Torch.class);}
        static void whip(Hero owner,CoopGeneratedRun r,boolean actual){
            if(!actual){
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.LatherWhip whip=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.LatherWhip();
                whip.identify();check(whip.collect(owner.belongings.backpack),"controlled original whip kit");CoopEquipmentSmoke.equip(r,owner,whip,CoopEquipment.PRIMARY);
            }
            check(owner.belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.LatherWhip
                    &&owner.belongings.weapon.reachFactor(owner)==3,"native starter reach three");
        }
        public static void fixture(CoopGeneratedRun r,int seat,boolean actual,boolean dark){
            FriarSpray.fixture(r,actual);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.HT=h.HP=p.HT=p.HP=100;
            whip(h,r,actual);whip(p,r,actual);
            int c=CoopChainsSmoke.AlchemySmoke.fixture(r,seat);
            if(dark)Dungeon.challenges|=com.shatteredpixel.shatteredpixeldungeon.Challenges.DARKNESS;
            // Controlled short base field to test native personal illumination.
            r.floor.viewDistance=2;h.viewDistance=2;p.viewDistance=2;
            check(new com.shatteredpixel.shatteredpixeldungeon.items.Torch().quantity(2).collect(h.belongings.backpack)
                    &&new com.shatteredpixel.shatteredpixeldungeon.items.Torch().collect(p.belongings.backpack),"physical torches");
            FriarSpray.reason(h).reason=10;FriarSpray.reason(p).reason=5;Dungeon.energy=0;r.party.refreshVision();
            check(!h.fieldOfView[c+2]&&p.fieldOfView[c+2]&&CoopAlchemy.reasonAllowed(r.party,h)
                    &&!CoopAlchemy.reasonAllowed(r.party,p),"actual station and split private eligibility");
        }
        static void write(CoopGeneratedRun r,int seat,boolean actual,boolean dark,String path)throws Exception{
            fixture(r,seat,actual,dark);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int station=h.pos+1;
            int exact=h.pos;
            CoopFirstShopSmoke.moveFixture(r,h,station-3);
            CoopEquipmentSmoke.act(r,h,Kind.ALCHEMY_REASON,-1,0,false);
            CoopFirstShopSmoke.moveFixture(r,h,exact);
            Dungeon.energy=Integer.MAX_VALUE;
            CoopEquipmentSmoke.act(r,h,Kind.ALCHEMY_REASON,-1,0,false);
            check(Dungeon.energy==Integer.MAX_VALUE&&FriarSpray.reason(h).reason==10,"no overflow or debit");
            Dungeon.energy=0;
            CoopEquipmentSmoke.act(r,p,Kind.ALCHEMY_REASON,-1,0,false);
            CoopDuelistSmoke.ready(r,h);float time=Actor.absoluteTime()+h.cooldown();
            float peerTime=Actor.absoluteTime()+p.cooldown();
            FriarSpray.act(r,h,Kind.ALCHEMY_REASON,-1,0,true);
            check(Dungeon.energy==1&&FriarSpray.reason(h).reason==5&&FriarSpray.reason(p).reason==5
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-time)<.001f&&Math.abs(Actor.absoluteTime()+p.cooldown()-peerTime)<.001f
                    &&r.driver.recovery(seat)==null,"native zero-time conversion, personal Reason and shared one energy");
            CoopEquipmentSmoke.act(r,h,Kind.ALCHEMY_REASON,-1,0,false);
            CoopEquipmentSmoke.act(r,h,Kind.LIGHT_TORCH,handle(r,p,torch(p)),0,false);
            CoopEquipmentSmoke.act(r,p,Kind.LIGHT_TORCH,handle(r,h,torch(h)),0,false);
            // Explicit physical stack split and re-pickup, not a free utility.
            CoopEquipmentSmoke.act(r,h,Kind.DROP_ITEM,handle(r,h,torch(h)),1,true);
            check(count(h)==1,"one physical torch dropped");
            CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,ground(r,h.pos),0,true);
            check(count(h)==2&&count(p)==1,"same physical unit re-collected");
            CoopDuelistSmoke.ready(r,h);time=Actor.absoluteTime()+h.cooldown();
            int old=handle(r,h,torch(h));
            FriarSpray.act(r,h,Kind.LIGHT_TORCH,old,0,true);
            int gain=dark?5:10;
            check(count(h)==1&&count(p)==1&&h.buff(Light.class)!=null&&p.buff(Light.class)==null
                    &&Math.abs(h.buff(Light.class).cooldown()-Light.DURATION)<.001f&&h.viewDistance==Light.litDistance(r.floor.viewDistance)
                    &&p.viewDistance==2&&h.fieldOfView[station+2]&&FriarSpray.reason(h).reason==5+gain&&FriarSpray.reason(p).reason==5
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-time-1f)<.001f&&r.driver.recovery(seat)!=null,
                    "native exact torch spend, private 250-turn Light and personal FOV/Reason gain");
            CoopEquipmentSmoke.act(r,h,Kind.LIGHT_TORCH,old,0,false);
            if(!actual)for(Hero owner:r.party.heroes()){owner.heroClass=HeroClass.MAGE;owner.talents.clear();Talent.initClassTalents(owner);}
            Bundle state=r.checkpoint(),proof=new Bundle();proof.put("light",h.buff(Light.class).id());proof.put("reason",FriarSpray.reason(h).id());
            proof.put("gain",gain);state.put("reason_torch_proof",proof);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(state);}
            check(Dungeon.hero==r.party.heroes()[0],"no hero swap");
            System.out.println("PASS native owner reason conversion and torch seat="+seat+" actual="+actual+" darkness="+dark);
        }
        public static void reachFixture(CoopGeneratedRun r,int seat,boolean actual){
            FriarSpray.fixture(r,actual);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.HT=h.HP=p.HT=p.HP=100;whip(h,r,actual);whip(p,r,actual);
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,p,c+w);
            Rat near=CoopWandAreaSmoke.rat(r,c+2,500,500),far=CoopWandAreaSmoke.rat(r,c+3,500,500);
            // Preserve original reach, and use a native upgraded whip in the damage
            // fixture: a level-zero min roll can legitimately be absorbed by Rat DR.
            h.belongings.weapon.level(4);
            // Native Lucky Coin buff guarantees one hit without bypassing damage rules.
            Buff.affect(h,LuckyCoin.LuckyStrikeTracker.class,100f);
            Buff.affect(near,Paralysis.class,50f);Buff.affect(far,Paralysis.class,50f);
            Actor.rebaseCoopActor(near,100);Actor.rebaseCoopActor(far,100);
            r.party.refreshVision();
            check(h.canAttack(near)&&!h.canAttack(far)&&h.fieldOfView[near.pos]&&h.fieldOfView[far.pos]
                    &&r.floor.distance(h.pos,near.pos)==3&&r.floor.distance(h.pos,far.pos)==4,"native starter reach 3 not 4");
        }
        static void reach(CoopGeneratedRun r,int seat,boolean actual){
            reachFixture(r,seat,actual);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Rat near=(Rat)Actor.findChar(h.pos+3),far=(Rat)Actor.findChar(h.pos+4);
            CoopEquipmentSmoke.act(r,h,Kind.ATTACK,far.id(),0,false);
            long dealt=r.party.combatStats().run(seat).dealt,peer=r.party.combatStats().run(1-seat).dealt;
            int peerHP=p.HP;
            CoopEquipmentSmoke.act(r,h,Kind.ATTACK,near.id(),0,true);
            check(near.HP<500&&far.HP==500&&p.HP==peerHP&&r.party.combatStats().run(seat).dealt-dealt==500-near.HP
                    &&r.party.combatStats().run(1-seat).dealt==peer&&h.buff(LuckyCoin.LuckyStrikeTracker.class)==null,"real physical reach-three attack and attribution: near="+near.HP+" far="+far.HP+" peerHP="+p.HP+" dealt="+(r.party.combatStats().run(seat).dealt-dealt)+" peerDealt="+(r.party.combatStats().run(1-seat).dealt-peer));
            System.out.println("PASS native LatherWhip reach three seat="+seat+" actual="+actual);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>3&&args[3].equals("actual"),dark=args.length>4&&args[4].equals("dark");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reason-torch-"),"0.3.2fix1",1006);
            if(args[1].equals("reach")){
                HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){reach(r,seat,actual);}
            }else if(args[1].equals("write")){
                HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){write(r,seat,actual,dark,args[2]);}
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                Bundle state=store.read(),proof=state.getBundle("reason_torch_proof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    check(Dungeon.energy==1&&count(h)==1&&count(p)==1&&FriarSpray.reason(h).id()==proof.getInt("reason")
                            &&FriarSpray.reason(h).reason==5+proof.getInt("gain")&&FriarSpray.reason(p).reason==5
                            &&h.buff(Light.class).id()==proof.getInt("light")&&p.buff(Light.class)==null
                            &&h.belongings.weapon.reachFactor(h)==3&&p.belongings.weapon.reachFactor(p)==3,"fresh process exact owner Light, Reason, torch and energy");
                    if(actual){
                        check(h.heroClass==HeroClass.FRIAR&&p.heroClass==HeroClass.FRIAR&&CoopAlchemy.reasonAllowed(r.party,h),"native class restored at real station");
                        for(int n=0;n<2;n++)r.party.inputs().setConnected(n,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        FriarSpray.act(r,h,Kind.ALCHEMY_REASON,-1,0,true);
                        check(Dungeon.energy==2&&FriarSpray.reason(h).reason==proof.getInt("gain"),"real fresh-process native conversion");
                    }
                    System.out.println("PASS fresh JVM native reason/torch seat="+seat+" actual="+actual+" darkness="+dark);
                }
            }
        }
    }

    /** Native physical well and healing/Reason paths. All position/resources
     * supplied here are controlled fixture inputs; action logic stays real. */
    public static final class FriarWell {
        static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.blobs.WaterOfHealth> WELL=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.WaterOfHealth.class;
        static final Class<com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing> CLEANSE=com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing.class;
        static final Class<com.shatteredpixel.shatteredpixeldungeon.items.Ankh> ANKH=com.shatteredpixel.shatteredpixeldungeon.items.Ankh.class;
        static final Class<com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VialOfBlood> VIAL=com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VialOfBlood.class;
        static Reason reason(Hero h){return FriarSpray.reason(h);}
        static void panic(Hero h){Buff.affect(h,Panic.class,150f);}
        static void wound(Hero h,int sanity){
            h.HP=Math.max(2,h.HT/3);reason(h).reason=sanity;
            h.buff(Hunger.class).affectHunger(h.buff(Hunger.class).level-400,true);
            h.belongings.weapon.cursed=true;panic(h);Buff.affect(h,Weakness.class,150f);
        }
        public static int fixture(CoopGeneratedRun r,int seat,boolean actual,boolean vial){
            FriarSpray.fixture(r,actual);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,p,c+w);
            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(c,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WELL);
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob water=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.seed(c,1,WELL);
            if(!Actor.all().contains(water))Actor.add(water);
            com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VialOfBlood trinket=new com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VialOfBlood();
            trinket.level(2);trinket.identify(false);check(trinket.collect((vial?h:p).belongings.backpack),"physical level-2 personal blood vial");
            wound(h,25);wound(p,30);
            FriarSpray.potion(h,new com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing());
            FriarSpray.potion(p,new com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing());
            r.party.refreshVision();return c;
        }
        static void well(CoopGeneratedRun r,int seat,boolean actual,boolean vial,String path)throws Exception{
            int c=fixture(r,seat,actual,vial);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            CoopDuelistSmoke.ready(r,h);int hp=h.HP,pHP=p.HP;
            float peerHunger=p.buff(Hunger.class).level;
            CoopEquipmentSmoke.act(r,h,Kind.CELL,c,0,true);
            check(h.pos==c&&r.floor.map[c]==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY_WELL
                    &&com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(c,WELL)==0
                    &&reason(h).reason==100&&reason(p).reason==30&&h.buff(Panic.class)==null&&h.buff(Weakness.class)==null
                    &&p.buff(Panic.class)!=null&&p.buff(Weakness.class)!=null&&!h.belongings.weapon.cursed&&p.belongings.weapon.cursed
                    &&p.HP==pHP&&p.buff(Hunger.class).level==peerHunger&&h.buff(Hunger.class).level<100,
                    "single actual health well consumed by entering owner only");
            check(vial?h.buff(Healing.class)!=null&&h.HP==hp&&p.buff(Healing.class)==null:h.HP==h.HT&&h.buff(Healing.class)==null&&p.buff(Healing.class)==null,
                    "actual well uses personal vial, not seat zero or teammate vial");
            // Competing move onto occupied cell is refused, then actual second
            // player steps onto empty well after owner leaves: nothing restores.
            CoopEquipmentSmoke.act(r,p,Kind.CELL,c,0,false);
            CoopEquipmentSmoke.act(r,h,Kind.CELL,c-1,0,true);
            CoopDuelistSmoke.ready(r,p);int pre=reason(p).reason;int peerHP=p.HP;
            CoopEquipmentSmoke.act(r,p,Kind.CELL,c,0,true);
            check(p.pos==c&&reason(p).reason==pre&&p.buff(Panic.class)!=null&&p.belongings.weapon.cursed&&p.HP==peerHP
                    &&com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(c,WELL)==0,"no second use or free team health: pos="+p.pos+" c="+c+" reason="+reason(p).reason+" panic="+(p.buff(Panic.class)!=null)+" cursed="+p.belongings.weapon.cursed+" HP="+p.HP+"/"+pHP);
            // Authentic cleansing applies direct +20 plus normal satiation's +4.
            CoopDuelistSmoke.ready(r,p);int before=reason(p).reason;
            int selfBefore=reason(h).reason;
            CoopEquipmentSmoke.act(r,p,Kind.DRINK_POTION,handle(r,p,p.belongings.getItem(CLEANSE)),0,true);
            check(reason(p).reason==before+24&&reason(h).reason==selfBefore&&p.buff(Panic.class)==null&&p.buff(Weakness.class)==null
                    &&p.buff(com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing.Cleanse.class)!=null
                    &&count(p,CLEANSE)==0&&count(h,CLEANSE)==1&&p.belongings.weapon.cursed,"real owner cleansing and satiation, no foreign effect");
            if(!actual)for(Hero owner:r.party.heroes()){owner.heroClass=HeroClass.MAGE;owner.talents.clear();Talent.initClassTalents(owner);}
            Bundle state=r.checkpoint(),proof=new Bundle();proof.put("well",c);proof.put("reason",reason(p).id());proof.put("peer",reason(p).reason);proof.put("owner",reason(h).reason);state.put("friar_well_proof",proof);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(state);}
            System.out.println("PASS native one-use well and cleansing seat="+seat+" actual="+actual+" vial="+vial);
        }
        public static void resurrectionFixture(CoopGeneratedRun r,int seat,boolean actual,boolean ankh,boolean positive){
            FriarSpray.fixture(r,actual);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int c=CoopWandAreaSmoke.blastCenter(r);CoopFirstShopSmoke.moveFixture(r,h,c);CoopFirstShopSmoke.moveFixture(r,p,c+1);
            reason(h).reason=positive?78:0;reason(p).reason=72;
            Buff.affect(h,Suffering.Despair.class,160f);Buff.affect(p,Suffering.Fear.class,160f);
            FriarSpray.potion(p,new PotionOfHealing());
            if(ankh){
                com.shatteredpixel.shatteredpixeldungeon.items.Ankh a=new com.shatteredpixel.shatteredpixeldungeon.items.Ankh();a.bless();
                check(a.collect(h.belongings.backpack),"physical blessed ankh");
            }
            if(positive)Actor.addDelayed(new Actor(){
                {actPriority=VFX_PRIO;}
                @Override protected boolean act(){h.damage(100000,this,DamageTag.UNAVOIDABLE);Actor.remove(this);return true;}
            },0);
            else Actor.rebaseCoopActor(reason(h),0);
            for(int i=0;i<500;i++){
                if(ankh&&h.belongings.getItem(ANKH)==null||!ankh&&r.party.life(seat)==CoopParty.Life.DOWNED)break;
                check(i<499,"real scheduled native terminal Reason/combat damage");CoopWandAreaSmoke.next(r);
            }
            if(ankh)check(r.party.life(seat)==CoopParty.Life.ACTIVE&&h.isAlive()&&reason(h).reason==50
                    &&h.buff(Suffering.Despair.class)==null&&p.buff(Suffering.Fear.class)!=null&&reason(p).reason==72,
                    "real blessed ankh precedes team rescue; +50 and cleanse actual owner only");
            else check(r.party.life(seat)==CoopParty.Life.DOWNED&&(!positive?reason(h).reason==0:reason(h).reason>0)
                    &&h.buff(Suffering.Despair.class)!=null,"native downing, preserve actual personal state");
            r.party.refreshVision();
        }
        static void rescue(CoopGeneratedRun r,int seat,boolean actual,boolean ankh,boolean positive,String path)throws Exception{
            resurrectionFixture(r,seat,actual,ankh,positive);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int expected=ankh?50:Math.max(1,reason(h).reason);
            if(!ankh){
                CoopEquipmentSmoke.act(r,p,Kind.RESCUE,h.id(),0,true);
                for(int i=0;r.party.rescue()!=null;i++){check(i<500,"real rescue finish");CoopWandAreaSmoke.next(r);}
                check(r.party.life(seat)==CoopParty.Life.ACTIVE&&h.isAlive()&&reason(h).reason==expected&&reason(p).reason==72
                        &&h.buff(Suffering.Despair.class)!=null&&p.buff(Suffering.Fear.class)!=null&&count(p,PotionOfHealing.class)==0,
                        "actual 35% team rescue, no greater than one emergency sanity, suffering retained");
                // Native scheduled Reason ticks must no longer immediately re-down and
                // the rescued actor must get a real turn and execute a movement.
                CoopEquipmentSmoke.act(r,h,Kind.CELL,h.pos-r.floor.width(),0,true);
                check(h.isAlive()&&r.party.life(seat)==CoopParty.Life.ACTIVE&&reason(h).reason==expected,"rescued owner actually moves after terminal suffering");
            }
            if(!actual)for(Hero owner:r.party.heroes()){owner.heroClass=HeroClass.MAGE;owner.talents.clear();Talent.initClassTalents(owner);}
            Bundle state=r.checkpoint(),proof=new Bundle();proof.put("expected",expected);proof.put("reason",reason(h).id());proof.put("ankh",ankh);
            state.put("friar_resurrection_proof",proof);try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(state);}
            System.out.println("PASS native Friar resurrection seat="+seat+" actual="+actual+" ankh="+ankh+" positive="+positive);
        }
        public static int recallFixture(CoopGeneratedRun r,int seat,boolean actual){
            FriarSpray.fixture(r,actual);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            for(int d=1;d<5;d++){CoopTransitionSmoke.clearThreats(r);CoopFirstShopSmoke.descend(r);}
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob boss=null;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo||m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WarriorBoss)boss=m;
            check(boss!=null&&Dungeon.depth==5,"actual generated first boss");
            CoopFirstShopSmoke.moveFixture(r,p,CoopTransitionSmoke.adjacent(r.floor,boss.pos));CoopFirstShopSmoke.damageBoss(r,boss,p,1);
            CoopFirstShopSmoke.damageBoss(r,boss,p,10000);check(!boss.isAlive()&&!r.floor.locked,"actual boss terminal death");
            int ash=CoopFirstShopSmoke.findDrop(r,com.shatteredpixel.shatteredpixeldungeon.items.quest.SoulEmberSeal.class);
            int key=CoopFirstShopSmoke.findDrop(r,com.shatteredpixel.shatteredpixeldungeon.items.keys.WornKey.class);
            CoopFirstShopSmoke.moveFixture(r,p,ash);CoopFirstShopSmoke.act(r,p,Kind.PICKUP_ASH,-1);
            CoopFirstShopSmoke.moveFixture(r,p,key);CoopFirstShopSmoke.act(r,p,Kind.PICKUP_KEY,-1);
            int lock=-1;
            for(int i=0;i<r.floor.length();i++)if(r.floor.map[i]==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.LOCKED_EXIT){lock=i;break;}
            check(lock>=0,"real locked exit");CoopFirstShopSmoke.moveFixture(r,p,CoopTransitionSmoke.adjacent(r.floor,lock));
            CoopFirstShopSmoke.act(r,p,Kind.UNLOCK,lock);CoopTransitionSmoke.clearThreats(r);CoopFirstShopSmoke.descend(r);
            CoopTransitionSmoke.clearThreats(r);com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper shop=null;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper){shop=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper)m;break;}
            check(shop!=null&&Dungeon.depth==6&&r.party.ledger().seals()==1,"real shop and actual boss seal");
            CoopFirstShopSmoke.moveFixture(r,p,CoopTransitionSmoke.adjacent(r.floor,shop.pos));
            if(Dungeon.gold<500){r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.Gold(500-Dungeon.gold),p.pos);CoopFirstShopSmoke.act(r,p,Kind.PICKUP_GOLD,-1);}
            reason(h).reason=0;reason(h).kaoyan=true;reason(p).reason=72;
            Buff.affect(h,Suffering.Fear.class,160f);Buff.affect(p,Suffering.Paranoia.class,160f);
            Actor.rebaseCoopActor(reason(h),0);
            for(int i=0;r.party.life(seat)!=CoopParty.Life.LOST;i++){check(i<500,"real terminal Reason/deadline and departure");CoopWandAreaSmoke.next(r);}
            check(reason(h).reason==0&&reason(h).kaoyan&&h.buff(Suffering.Fear.class)!=null&&r.party.canRecall(p,shop),"actual lost Friar, original pending suffering, eligible recall");
            return shop.id();
        }
        static void recall(CoopGeneratedRun r,int seat,boolean actual,String path)throws Exception{
            int id=recallFixture(r,seat,actual);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int wallet=Dungeon.gold;int beforeID=h.id();CoopEquipmentSmoke.act(r,p,Kind.RECALL,id,0,true);
            check(r.party.life(seat)==CoopParty.Life.ACTIVE&&h.isAlive()&&h.id()==beforeID&&reason(h).reason==100&&!reason(h).kaoyan
                    &&reason(p).reason==72&&h.buff(Suffering.Fear.class)==null&&p.buff(Suffering.Paranoia.class)!=null
                    &&Dungeon.gold==wallet-500&&r.party.ledger().seals()==0,"actual priced full resurrection restores lost owner only");
            if(!actual)for(Hero owner:r.party.heroes()){owner.heroClass=HeroClass.MAGE;owner.talents.clear();Talent.initClassTalents(owner);}
            Bundle state=r.checkpoint(),proof=new Bundle();proof.put("wallet",wallet-500);proof.put("reason",reason(h).id());
            state.put("friar_recall_proof",proof);try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(state);}
            System.out.println("PASS real D6 Friar full recall seat="+seat+" actual="+actual);
        }
        public static int awarenessFixture(CoopGeneratedRun r,int seat,boolean actual){
            FriarSpray.fixture(r,actual);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,p,c+w);
            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(c,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WELL);
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob water=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.seed(c,1,
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.WaterOfAwareness.class);
            if(!Actor.all().contains(water))Actor.add(water);
            com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShardOfOblivion shard=new com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShardOfOblivion();
            shard.identify(false);check(shard.collect(p.belongings.backpack),"peer shard cannot block actual entrant observation");
            for(Hero owner:r.party.heroes()){
                owner.belongings.weapon.levelKnown=false;owner.belongings.weapon.cursedKnown=false;
                check(!owner.belongings.weapon.isIdentified(),"controlled unknown actual weapon");
                reason(owner).reason=60;
            }
            r.party.refreshVision();return c;
        }
        static void awareness(CoopGeneratedRun r,int seat,boolean actual){
            int c=awarenessFixture(r,seat,actual);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int[] oldTerrain=r.floor.map.clone();
            CoopEquipmentSmoke.act(r,h,Kind.CELL,c,0,true);
            int discoveryReward=0;
            for(int i=0;i<oldTerrain.length;i++){
                if(oldTerrain[i]==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.SECRET_DOOR
                        &&r.floor.map[i]==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.DOOR)discoveryReward+=5;
                if(oldTerrain[i]==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.SECRET_TRAP
                        &&r.floor.map[i]==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.TRAP)discoveryReward+=2;
            }
            check(h.belongings.weapon.isIdentified()&&!p.belongings.weapon.isIdentified()
                    &&h.buff(Awareness.class)!=null&&p.buff(Awareness.class)==null&&reason(h).reason==Math.min(100,60+discoveryReward)&&reason(p).reason==60
                    &&r.floor.map[c]==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY_WELL,"actual owner awareness, peer shard/knowledge/sanity isolated: identified="+h.belongings.weapon.isIdentified()+"/"+p.belongings.weapon.isIdentified()+" reason="+reason(h).reason+"/"+reason(p).reason+" buff="+(h.buff(Awareness.class)!=null)+"/"+(p.buff(Awareness.class)!=null)+" terrain="+r.floor.map[c]);
            System.out.println("PASS native awareness well seat="+seat+" actual="+actual);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>3&&args[3].equals("actual");
            String mode=args[4];boolean well=mode.equals("well")||mode.equals("vial");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-friar-well-"),"0.3.2fix1",1006);
            if(args[1].equals("write")){
                HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){
                    if(well)well(r,seat,actual,mode.equals("vial"),args[2]);else if(mode.equals("awareness"))awareness(r,seat,actual);else if(mode.equals("recall"))recall(r,seat,actual,args[2]);else rescue(r,seat,actual,mode.equals("ankh"),mode.equals("positive"),args[2]);
                }
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                Bundle state=store.read();
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    if(well){
                        Bundle proof=state.getBundle("friar_well_proof");int c=proof.getInt("well");
                        check(reason(h).reason==proof.getInt("owner")&&reason(p).reason==proof.getInt("peer")&&reason(p).id()==proof.getInt("reason")
                                &&p.pos==c&&r.floor.map[c]==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY_WELL
                                &&com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(c,WELL)==0
                                &&count(h,CLEANSE)==1&&count(p,CLEANSE)==0&&p.buff(Panic.class)==null&&p.belongings.weapon.cursed,
                                "fresh process used well, owner curse/reason, exact potion balance");
                    }else if(mode.equals("recall")){
                        Bundle proof=state.getBundle("friar_recall_proof");
                        check(Dungeon.depth==6&&Dungeon.gold==proof.getInt("wallet")&&r.party.ledger().seals()==0
                                &&reason(h).id()==proof.getInt("reason")&&reason(h).reason==100&&!reason(h).kaoyan
                                &&h.buff(Suffering.Fear.class)==null&&p.buff(Suffering.Paranoia.class)!=null&&reason(p).reason==72
                                &&h.isAlive()&&r.party.life(seat)==CoopParty.Life.ACTIVE,"fresh process full native recall survives");
                    }else{
                        Bundle proof=state.getBundle("friar_resurrection_proof");boolean ankh=proof.getBoolean("ankh");
                        check(reason(h).reason==proof.getInt("expected")&&reason(h).id()==proof.getInt("reason")
                                &&reason(p).reason==72&&h.isAlive()&&r.party.life(seat)==CoopParty.Life.ACTIVE
                                &&(h.buff(Suffering.Despair.class)==null)==ankh&&p.buff(Suffering.Fear.class)!=null,
                                "fresh process actual revived owner and persistent suffering");
                    }
                    if(actual)check(h.heroClass==HeroClass.FRIAR&&p.heroClass==HeroClass.FRIAR,"native two Friars retained");
                    System.out.println("PASS fresh JVM Friar "+mode+" seat="+seat+" actual="+actual);
                }
            }
        }
    }

    public static final class FriarGlory {
        static final Class<com.shatteredpixel.shatteredpixeldungeon.items.food.PhantomMeat> MEAT=com.shatteredpixel.shatteredpixeldungeon.items.food.PhantomMeat.class;
        public static int fixture(CoopGeneratedRun r,int seat,boolean actual)throws Exception{
            FriarSpray.fixture(r,actual);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            // Controlled XP grant, actual native level-up determines skill and max health.
            for(Hero owner:r.party.heroes()){
                while(owner.lvl<20)owner.earnExp(owner.maxExp(),Rat.class);
                check(owner.lvl==20,"genuine native level growth");
            }
            PiousPromotion.masteryFixture(r);
            if(actual)CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.ALCHEMIST.ordinal()+1,0,true);
            else {
                CoopDuelistSmoke.ready(r,h);
                java.lang.reflect.Method method=CoopParty.class.getDeclaredMethod("completeSubclassChoice",Hero.class,HeroSubClass.class);
                method.setAccessible(true);check(Boolean.TRUE.equals(method.invoke(r.party,h,HeroSubClass.ALCHEMIST)),"controlled subclass to unlock tier 3");
            }
            for(Hero owner:r.party.heroes()){
                owner.HP=10;FriarSpray.reason(owner).reason=60;
                owner.buff(Hunger.class).level=400;
                Buff.affect(owner,Poison.class).set(50);
                check(new com.shatteredpixel.shatteredpixeldungeon.items.food.PhantomMeat().quantity(owner==h?2:1).collect(owner.belongings.backpack),"physical phantom meat");
                Actor.rebaseCoopActor(owner.buff(Poison.class),100);
            }
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c);CoopFirstShopSmoke.moveFixture(r,p,c+w);
            Rat rat=CoopWandAreaSmoke.rat(r,c+1,500,500);Actor.rebaseCoopActor(rat,100);
            r.party.refreshVision();return rat.id();
        }
        static void write(CoopGeneratedRun r,int seat,boolean actual,String path)throws Exception{
            int id=fixture(r,seat,actual);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Rat rat=(Rat)Actor.findCharById(id);
            int[] own={h.attackSkill(rat),h.defenseSkill(rat),h.defenseSkill2(rat)};
            int[] other={p.attackSkill(rat),p.defenseSkill(rat),p.defenseSkill2(rat)};
            for(int i=1;i<=3;i++){
                CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,Talent.HUMAN_GLORY.ordinal()+1,i-1,true);
                check(h.attackSkill(rat)==Math.round(own[0]*(1f+.1f*i))&&h.defenseSkill(rat)==Math.round(own[1]*(1f+.1f*i))
                    &&h.defenseSkill2(rat)==Math.round(own[2]*(1f+.1f*i))
                    &&p.attackSkill(rat)==other[0]&&p.defenseSkill(rat)==other[1]&&p.defenseSkill2(rat)==other[2],
                    "actual Human Glory rank "+i+" accuracy and both defenses: "+java.util.Arrays.toString(own)+" -> "+h.attackSkill(rat)+"/"+h.defenseSkill(rat)+"/"+h.defenseSkill2(rat));
            }
            CoopEquipmentSmoke.act(r,p,Kind.EAT_RATION,handle(r,h,h.belongings.getItem(MEAT)),0,false);
            CoopDuelistSmoke.ready(r,h);
            int hp=h.HP,mateHP=p.HP,reason=FriarSpray.reason(h).reason,peer=FriarSpray.reason(p).reason;
            float hunger=p.buff(Hunger.class).level,clock=Actor.absoluteTime()+h.cooldown();
            CoopEquipmentSmoke.act(r,h,Kind.EAT_RATION,handle(r,h,h.belongings.getItem(MEAT)),0,true);
            check(count(h,MEAT)==1&&count(p,MEAT)==1&&h.HP==Math.min(h.HT,hp+h.HT/4)&&p.HP==mateHP
                    &&h.buff(Hunger.class).level==0&&p.buff(Hunger.class).level==hunger
                    &&FriarSpray.reason(h).reason==reason+9&&FriarSpray.reason(p).reason==peer
                    &&h.buff(Barkskin.class)!=null&&Integer.parseInt(h.buff(Barkskin.class).iconTextDisplay())==h.HT/4
                    &&h.buff(Invisibility.class)!=null&&h.buff(Poison.class)==null
                    &&p.buff(Poison.class)!=null&&p.buff(Barkskin.class)==null&&p.buff(Invisibility.class)==null
                    &&r.driver.recovery(seat)!=null&&Actor.absoluteTime()+h.cooldown()>clock,
                    "native one meat, actual nine reason, native healing, satiation, cure, barkskin and invisibility; peer isolated");
            if(!actual)for(Hero owner:r.party.heroes()){owner.heroClass=HeroClass.MAGE;owner.subClass=HeroSubClass.NONE;owner.talents.clear();Talent.initClassTalents(owner);}
            Bundle state=r.checkpoint(),proof=new Bundle();proof.put("reason",FriarSpray.reason(h).reason);proof.put("peer",FriarSpray.reason(p).reason);
            proof.put("actor",FriarSpray.reason(h).id());proof.put("rat",id);proof.put("attack",h.attackSkill(rat));
            proof.put("defense",h.defenseSkill(rat));proof.put("defense2",h.defenseSkill2(rat));state.put("friar_glory_proof",proof);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(state);}
            System.out.println("PASS native phantom meat and Human Glory all ranks seat="+seat+" actual="+actual);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>3&&args[3].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-friar-glory-"),"0.3.2fix1",1006);
            if(args[1].equals("write")){
                HeroClass type=actual?HeroClass.FRIAR:HeroClass.MAGE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,type,type)){write(r,seat,actual,args[2]);}
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                Bundle state=store.read(),proof=state.getBundle("friar_glory_proof");
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    check(count(h,MEAT)==1&&count(p,MEAT)==1&&h.buff(Barkskin.class)!=null&&p.buff(Barkskin.class)==null
                            &&h.buff(Invisibility.class)!=null&&p.buff(Invisibility.class)==null&&h.buff(Poison.class)==null&&p.buff(Poison.class)!=null
                            &&FriarSpray.reason(h).id()==proof.getInt("actor")&&FriarSpray.reason(h).reason==proof.getInt("reason")
                            &&FriarSpray.reason(p).reason==proof.getInt("peer"),"fresh native effects and physical stock");
                    if(actual){
                        Rat rat=(Rat)Actor.findCharById(proof.getInt("rat"));
                        check(h.pointsInTalent(Talent.HUMAN_GLORY)==3&&p.pointsInTalent(Talent.HUMAN_GLORY)==0
                                &&h.attackSkill(rat)==proof.getInt("attack")&&h.defenseSkill(rat)==proof.getInt("defense")&&h.defenseSkill2(rat)==proof.getInt("defense2"),
                                "fresh native personal rank and stats");
                    }
                    System.out.println("PASS fresh JVM native Phantom Meat/Human Glory seat="+seat+" actual="+actual);
                }
            }
        }
    }

    /** Complete seeded native travel/claim proof, requiring *actual* FRIAR admission.
     * No reflection, fake receipts, direct subclass/armor assignment or fabricated boss loot.
     * Keep separate from the standard gated regression until all admission criteria are met. */
    public static final class FriarAdmission {
        static HeroSubClass subclass(int slot,int reverse){return slot==reverse?HeroSubClass.ALCHEMIST:HeroSubClass.PIOUS;}
        static int ability(int slot,int reverse){return reverse==0?(slot==0?1:2):(slot==0?3:2);}
        static long seed(int reverse){
            if(reverse==0)return CoopDM300Smoke.seed();
            for(long i=123456789L;i<123457000L;i++){
                com.watabou.utils.Random.pushGenerator(i+1000000L);
                int prison=com.watabou.utils.Random.Int(2);com.watabou.utils.Random.popGenerator();
                if(prison==0&&Dungeon.huntressBossForSeed(i))return i;
            }
            throw new AssertionError("native Tengu/Huntress seed");
        }
        static void supply(CoopGeneratedRun r){
            // Large health and restored sanity/hunger are explicit test resources;
            // bosses, physical rewards, transitions and all owner actions remain real.
            for(Hero owner:r.party.heroes()){
                owner.HT=owner.HP=2000;FriarSpray.reason(owner).reason=100;
                owner.buff(Hunger.class).level=0;
            }
        }
        static void subclassChoice(CoopGeneratedRun r,int reverse){
            Hero[] heroes=r.party.heroes();
            SprayGun[] guns={FriarSpray.gun(heroes[0]),FriarSpray.gun(heroes[1])};Reason[] reasons={FriarSpray.reason(heroes[0]),FriarSpray.reason(heroes[1])};
            CoopTenguSmoke.MasterySmoke.claim(r,reverse);
            for(int s=0;s<2;s++){
                Hero h=heroes[s],p=heroes[1-s];HeroSubClass want=subclass(s,reverse);
                CoopDuelistSmoke.ready(r,h);
                check(r.party.canChooseSubclass(h,want)&&!r.party.canChooseSubclass(h,HeroSubClass.WARLOCK),"actual specialist unlocked by genuine mask");
                CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.WARLOCK.ordinal()+1,0,false);
                HeroSubClass before=p.subClass;
                CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,want.ordinal()+1,0,true);
                check(h.subClass==want&&p.subClass==before&&FriarSpray.gun(h)==guns[s]&&FriarSpray.reason(h)==reasons[s]
                        &&h.quickSlots().getItem(0)==guns[s]&&r.driver.recovery(s)!=null,"native individual promotion retains real starting objects");
                check((h.belongings.getItem(RitualDagger.class)!=null)==(want==HeroSubClass.PIOUS),"native one Pious dagger only");
                CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,want.ordinal()+1,0,false);
                PiousPromotion.upgrade(r,h,want==HeroSubClass.ALCHEMIST?Talent.CONSERVATION:Talent.BRIGHT_WARRIOR,1);
            }
            check(r.party.masteryUnlocked()&&CoopTenguSmoke.MasterySmoke.masks(r)==0,"one real mask used for both private choices");
            System.out.println("PASS actual D10 Friar native mask and both independent specializations: "+heroes[0].subClass+"/"+heroes[1].subClass);
        }
        public static void arriveD20(CoopGeneratedRun r,int reverse,String path){
            // Start actual native class, then controlled level-ups provide genuine
            // talent points without replacing starter objects or equipment.
            for(Hero h:r.party.heroes()){
                check(h.heroClass==HeroClass.FRIAR&&h.belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.LatherWhip
                        &&h.quickSlots().getItem(0)==FriarSpray.gun(h)&&FriarSpray.reason(h).target==h,"genuine Friar starting kit");
                while(h.lvl<25)h.earnExp(h.maxExp(),Rat.class);
            }
            supply(r);
            java.util.function.Consumer<CoopGeneratedRun> choose=run->{
                supply(run);
                CoopFirstShopSmoke.moveFixture(run,run.party.heroes()[reverse],CoopFirstShopSmoke.findDrop(run,com.shatteredpixel.shatteredpixeldungeon.items.TengusMask.class));
                try{save(run,path+"-before-mask");}catch(Exception e){throw new AssertionError("native pre-mask checkpoint",e);}
                subclassChoice(run,reverse);
            };
            if(reverse==0){
                CoopRogueBossSmoke.enter(r,false);CoopRogueBossSmoke.finish(r,false,choose);
            }else{
                CoopTenguSmoke.arrive(r);int id=CoopTenguSmoke.firstPhase(r);
                CoopTenguSmoke.enterArena(r,id);CoopTenguSmoke.abilities(r);CoopTenguSmoke.finish(r,false,choose);
            }
            for(int d=11;d<15;d++){
                check(Dungeon.depth==d,"real generated depth after mastery");
                supply(r);CoopTransitionSmoke.clearThreats(r);CoopFirstShopSmoke.descend(r);
            }
            supply(r);
            if(reverse==0){
                CoopDM300Smoke.enter(r);CoopDM300Smoke.finish(r,false);
            }else{
                CoopHuntressBossSmoke.enter(r);CoopHuntressBossSmoke.warden(r);CoopHuntressBossSmoke.mark(r);
                CoopHuntressBossSmoke.claim(r);CoopHuntressBossSmoke.teleport(r);CoopHuntressBossSmoke.finish(r,false);
            }
            for(int d=16;d<20;d++){
                check(Dungeon.depth==d,"native actual city depth");
                supply(r);CoopTransitionSmoke.clearThreats(r);CoopFirstShopSmoke.descend(r);
            }
            supply(r);CoopDwarfKingRecoverySmoke.enter(r);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing king=CoopDwarfKingRecoverySmoke.boss(r);
            CoopDwarfKingRecoverySmoke.phase2(r,king,false);CoopDwarfKingRecoverySmoke.clearBoss(r,king);
            check(Dungeon.depth==20&&!r.floor.locked&&!r.party.crownUnlocked()&&r.party.ledger().defeatedAt(20,0),"actual native crown eligible after king victory");
            CoopTransitionSmoke.clearThreats(r);supply(r);
            Hero picker=r.party.heroes()[reverse];
            CoopFirstShopSmoke.moveFixture(r,picker,CoopFirstShopSmoke.findDrop(r,com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown.class));
            r.party.refreshVision();
        }
        static void claimCrown(CoopGeneratedRun r,int reverse){
            Hero picker=r.party.heroes()[reverse];
            int cell=picker.pos;int handle=-1;
            com.shatteredpixel.shatteredpixeldungeon.items.Item crown=null;
            for(com.shatteredpixel.shatteredpixeldungeon.items.Item item:r.floor.heaps.get(cell).items)
                if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown)crown=item;
            check(crown!=null&&crown.quantity()==1,"exact natural crown physical stock");
            for(CoopWorldJournal.HeapView row:r.driver.journal().snapshot(reverse).visibleHeaps)
                if(row.cell==cell&&row.image==crown.image()){handle=row.itemHandle;check(row.pickupSlotMask==3,"real owner eligible crown");}
            check(handle>0,"actual crown projected");
            CoopEquipmentSmoke.act(r,picker,Kind.CHOOSE_ARMOR_ABILITY,1,0,false);
            CoopEquipmentSmoke.act(r,picker,Kind.PICKUP_ITEM,handle,0,true);
            check(r.party.crownUnlocked(),"one real crown unlocked both");
            CoopEquipmentSmoke.act(r,picker,Kind.PICKUP_ITEM,handle,0,false);
            for(int s=0;s<2;s++){
                Hero h=r.party.heroes()[s],p=r.party.heroes()[1-s];
                for(int choice=1;choice<=3;choice++)check(r.party.canChooseArmorAbility(h,choice),"native actual armor option "+choice);
                check(!r.party.canChooseArmorAbility(h,99),"foreign invalid ability");
                int old=r.party.armorAbilityIndex(p);
                CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_ARMOR_ABILITY,ability(s,reverse),0,true);
                check(h.belongings.armor instanceof FriarArmor&&r.party.armorAbilityIndex(h)==ability(s,reverse)
                        &&r.party.armorAbilityIndex(p)==old,"real armor upgrade and private owner ability");
                CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_ARMOR_ABILITY,ability(s,reverse),0,false);
            }
            System.out.println("PASS actual D20 Friar single physical crown, two native armor choices");
        }
        static void activate(CoopGeneratedRun r,int reverse){
            Hero[] h=r.party.heroes();supply(r);
            // Controlled charge/Reason on the newly evolved physical armor;
            // action itself is authoritative and native.
            for(Hero owner:h){
                ((ClassArmor)owner.belongings.armor).charge=100;
                FriarSpray.reason(owner).reason=40;owner.HP=100;
            }
            int c=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,h[0],c);CoopFirstShopSmoke.moveFixture(r,h[1],c+r.floor.width());
            for(int s=0;s<2;s++){
                Hero owner=h[s],peer=h[1-s];CoopDuelistSmoke.ready(r,owner);
                ClassArmor armor=(ClassArmor)owner.belongings.armor,mate=(ClassArmor)peer.belongings.armor;
                float ownCharge=armor.charge,otherCharge=mate.charge,cost=owner.armorAbility.chargeUse(owner);
                int oldReason=FriarSpray.reason(owner).reason,peerReason=FriarSpray.reason(peer).reason;
                CoopEquipmentSmoke.act(r,owner,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
                check(Math.abs(armor.charge-(ownCharge-cost))<.001f&&Math.abs(mate.charge-otherCharge)<.001f,"actual own armor charge only");
                if(owner.armorAbility instanceof ReasonDose)check(FriarSpray.reason(owner).reason==Math.min(100,oldReason+50)&&FriarSpray.reason(peer).reason==peerReason,"actual Reason Dose own sanity");
                if(owner.armorAbility instanceof ConcentratedPotion)check(FriarSpray.gun(owner).coopConcentrated()&&!FriarSpray.gun(peer).coopConcentrated(),"actual next shot enhancement owner only");
                if(owner.armorAbility instanceof HolyPrayer)check(owner.buff(HolyPrayer.HolyPrayerBlessing.class)!=null&&peer.buff(HolyPrayer.HolyPrayerBlessing.class)!=null,"actual native adjacent blessings");
            }
            check(Dungeon.hero==h[0],"no singleton swapping");
        }
        static void resume(CoopGeneratedRun r,int reverse,String path)throws Exception{
            claimCrown(r,reverse);activate(r,reverse);checkState(r,reverse);
            CoopTransitionSmoke.clearThreats(r);
            CoopDwarfKingRecoverySmoke.waitFor(r,()->r.driver.recovery(0)==null&&r.driver.recovery(1)==null
                    &&r.party.inputs().mode()==com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Mode.EXPLORATION,"both native ability recoveries complete");
            CoopFirstShopSmoke.descend(r);
            check(Dungeon.depth==21,"native reciprocal exit after both class armors");save(r,path);
            System.out.println("PASS genuine dual FRIAR D1-21 mastery and crown route reverse="+reverse);
        }
        static void save(CoopGeneratedRun r,String path)throws Exception{try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(r.checkpoint());}}
        static void checkState(CoopGeneratedRun r,int reverse){
            check(r.party.masteryUnlocked()&&r.party.crownUnlocked()&&r.party.ledger().defeatedAt(10,0)&&r.party.ledger().defeatedAt(20,0),"actual persistent boss and shared entitlement ledger");
            for(int s=0;s<2;s++){
                Hero owner=r.party.heroes()[s];HeroSubClass sub=subclass(s,reverse);
                check(owner.heroClass==HeroClass.FRIAR&&owner.subClass==sub&&r.party.armorAbilityIndex(owner)==ability(s,reverse)
                        &&owner.belongings.armor instanceof FriarArmor&&FriarSpray.gun(owner)!=null&&FriarSpray.reason(owner).target==owner
                        &&(owner.belongings.getItem(RitualDagger.class)!=null)==(sub==HeroSubClass.PIOUS)
                        &&owner.pointsInTalent(sub==HeroSubClass.ALCHEMIST?Talent.CONSERVATION:Talent.BRIGHT_WARRIOR)==1,"native persistent exact specialist and physical gear");
            }
        }
        public static void main(String[] args)throws Exception{
            int reverse=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-friar-admission-"),"0.3.2fix1",1006);
            if(mode.equals("write")){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(seed(reverse),HeroClass.FRIAR,HeroClass.FRIAR)){
                    arriveD20(r,reverse,args[2]);
                    save(r,args[2]+"-before-crown");
                    resume(r,reverse,args[2]);
                }
            }else if(mode.equals("resume")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]+"-before-crown"));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    for(int s=0;s<2;s++)r.party.inputs().setConnected(s,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    resume(r,reverse,args[2]);
                }
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                check(Dungeon.depth==21,"fresh native D21 room");checkState(r,reverse);
                for(int s=0;s<2;s++)r.party.inputs().setConnected(s,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                for(Hero owner:r.party.heroes()){
                    CoopEquipmentSmoke.act(r,owner,Kind.CHOOSE_SUBCLASS,owner.subClass.ordinal()+1,0,false);
                    CoopEquipmentSmoke.act(r,owner,Kind.CHOOSE_ARMOR_ABILITY,r.party.armorAbilityIndex(owner),0,false);
                }
                System.out.println("PASS fresh JVM authentic D10/D20 owner choices and D21 reverse="+reverse);
            }
        }
    }
    public static final class FriarEnvironment {
        static final Class<com.shatteredpixel.shatteredpixeldungeon.items.food.Food> FOOD=com.shatteredpixel.shatteredpixeldungeon.items.food.Food.class;
        public static void fixture(CoopGeneratedRun r,int seat,boolean actual){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            if(!actual){h.heroClass=HeroClass.FRIAR;h.talents.clear();Talent.initClassTalents(h);Buff.affect(h,Reason.class);}
            check(h.heroClass==HeroClass.FRIAR&&FriarSpray.reason(h)!=null&&p.buff(Reason.class)==null,"native mixed hero sanity");
            for(Hero owner:r.party.heroes()){owner.HP=owner.HT=100;owner.buff(Hunger.class).level=0;}
            FriarSpray.reason(h).reason=80;
            int c=CoopWandAreaSmoke.blastCenter(r);CoopFirstShopSmoke.moveFixture(r,h,c);CoopFirstShopSmoke.moveFixture(r,p,c-r.floor.width());
        }
        static void untilActor(CoopGeneratedRun r,Actor actor){
            for(int i=0;r.driver.due()!=actor;i++){check(i<500,"native actor opportunity");CoopTenguSmoke.next(r);}
        }
        static void starvation(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Reason reason=FriarSpray.reason(h);
            Hunger hunger=h.buff(Hunger.class);hunger.level=Hunger.STARVING-1;
            untilActor(r,hunger);int old=reason.reason,hp=h.HP,mate=p.HP;CoopTenguSmoke.next(r);
            check(hunger.isStarving()&&reason.reason==old-2&&h.HP<hp&&p.HP==mate&&p.buff(Reason.class)==null,"original entering starvation hurts only actual Friar, minus two sanity level="+hunger.level+" reason="+old+"->"+reason.reason+" hp="+hp+"->"+h.HP+" peer="+mate+"->"+p.HP);
            h.HP=h.HT=2000;untilActor(r,hunger);old=reason.reason;hp=h.HP;CoopTenguSmoke.next(r);
            check(reason.reason==old-2&&h.HP<hp&&p.buff(Reason.class)==null,"ongoing native starvation pulse owner only");
            check(new com.shatteredpixel.shatteredpixeldungeon.items.food.Food().collect(h.belongings.backpack),"actual physical food");
            CoopDuelistSmoke.ready(r,h);old=reason.reason;
            CoopEquipmentSmoke.act(r,h,Kind.EAT_RATION,handle(r,h,h.belongings.getItem(FOOD)),0,true);
            check(reason.reason==old+3&&!hunger.isStarving()&&p.buff(Reason.class)==null,"native ordinary ration satiation restores three Reason");
            h.HT=100;h.HP=20;
        }
        static void combat(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Reason reason=FriarSpray.reason(h);
            Rat rat=new Rat(){
                @Override public int attackSkill(Char target){return INFINITE_ACCURACY;}
                @Override public int damageRoll(){return 10;}
            };
            rat.pos=h.pos+1;rat.HP=rat.HT=500;rat.state=rat.PASSIVE;r.floor.mobs.add(rat);Actor.addDelayed(rat,100);
            int old=reason.reason,hp=h.HP;
            CoopDM300Smoke.event(r,()->check(rat.attack(h,1f,0f,1f),"native Rat attack hit"));
            int lost=hp-h.HP;
            check(lost>0&&reason.reason>=old-lost-6&&reason.reason<=old-lost-2,"native low-HP living enemy loss, actual damage bounds: "+old+"->"+reason.reason+" HP="+hp+"->"+h.HP);
            old=reason.reason;CoopDM300Smoke.event(r,()->check(rat.attack(p,1f,0f,1f),"native peer hit"));
            check(reason.reason==old&&p.buff(Reason.class)==null,"non-Friar hit never charges companion");
            rat.destroyWithoutRewards();
            h.HP=100;com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith wraith=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith();
            old=reason.reason;CoopDM300Smoke.event(r,()->h.damage(1,wraith,DamageTag.PHYSICAL));
            check(reason.reason==old-5&&p.buff(Reason.class)==null,"native Wraith always removes five owner sanity");
            Buff.detach(h,Panic.class);
            h.HP=100;
        }
        static void trap(CoopGeneratedRun r,Hero h,Hero peer){
            com.shatteredpixel.shatteredpixeldungeon.levels.Level l=r.floor;
            int cell=CoopTransitionSmoke.adjacent(l,h.pos);
            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(cell,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.TRAP,l);
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap trap=new com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap();
            l.setTrap(trap,cell).reveal();
            Hero friar=h.buff(Reason.class)!=null?h:peer;
            CoopDuelistSmoke.ready(r,h);int before=FriarSpray.reason(friar).reason,hp=h.HP;
            CoopEquipmentSmoke.act(r,h,Kind.CELL,cell,0,true);
            CoopDuelistSmoke.ready(r,h);
            check(!trap.active&&h.pos==cell&&h.HP<hp&&FriarSpray.reason(friar).reason==before-(friar==h?10:0),"native live trap costs ten sanity only on actual Friar trigger");
        }
        public static int concealed(CoopGeneratedRun r,int cell,boolean door){
            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(cell,door?com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.SECRET_DOOR:com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.SECRET_TRAP,r.floor);
            if(!door)r.floor.setTrap(new com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap().hide(),cell);
            r.floor.discoverable[cell]=true;return cell;
        }
        public static int remaining(CoopGeneratedRun r){
            int result=0;for(int c=0;c<r.floor.length();c++)if(r.floor.discoverable[c]){
                if(r.floor.map[c]==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.SECRET_DOOR)result+=5;
                if(r.floor.map[c]==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.SECRET_TRAP)result+=2;
            }
            return result;
        }
        static void discoveries(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Reason reason=FriarSpray.reason(h);
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();CoopFirstShopSmoke.moveFixture(r,h,c);CoopFirstShopSmoke.moveFixture(r,p,c-w);
            int door=concealed(r,c+1,true),trap=concealed(r,c+w,false);r.party.refreshVision();
            CoopDuelistSmoke.ready(r,h);reason.reason=30;
            CoopEquipmentSmoke.act(r,h,Kind.SEARCH,-1,0,true);
            check(reason.reason==37&&r.floor.map[door]==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.DOOR&&r.floor.map[trap]==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.TRAP,"actual personal search native +5/+2");
            CoopEquipmentSmoke.act(r,h,Kind.SEARCH,-1,0,true);
            check(reason.reason==37,"already exposed secrets cannot restore Reason again");
            concealed(r,c+2,true);concealed(r,c+2+w,false);
            com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping map=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping();map.identify();
            check(map.collect(h.belongings.backpack),"physical mapping scroll");
            CoopDuelistSmoke.ready(r,h);reason.reason=20;int value=remaining(r);
            check(value>=7,"real mapping discovery count");
            CoopEquipmentSmoke.act(r,h,Kind.READ_SCROLL,handle(r,h,h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping.class)),0,true);
            check(reason.reason==Math.min(100,20+value)&&remaining(r)==0&&p.buff(Reason.class)==null,"native mapping credits every newly disclosed original secret to actual reader only");
            concealed(r,c+2-w,true);concealed(r,c-2,false);
            map=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping();map.identify();check(map.collect(p.belongings.backpack),"peer physical mapping scroll");
            CoopDuelistSmoke.ready(r,p);int old=reason.reason;
            CoopEquipmentSmoke.act(r,p,Kind.READ_SCROLL,handle(r,p,p.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping.class)),0,true);
            check(reason.reason==old&&remaining(r)==0,"peer shared mapping never restores Friar sanity");
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight talisman=new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight();
            talisman.identify(false);check(talisman.collect(h.belongings.backpack),"physical personal talisman");
            CoopEquipmentSmoke.equip(r,h,talisman,CoopEquipment.ARTIFACT);talisman.fillBattleCharge();
            CoopTalismanSmoke.Fixture q=CoopTalismanSmoke.fixture(r,seat);
            CoopDuelistSmoke.ready(r,h);reason.reason=20;
            CoopEquipmentSmoke.act(r,h,Kind.SCRY_TALISMAN,handle(r,h,talisman),q.dir,true);
            check(reason.reason==27&&r.floor.map[q.offAxis]==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.SECRET_DOOR,"native talisman direct cone credits actual owner once");
            q.rat.destroyWithoutRewards();r.party.refreshVision();
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>3&&args[3].equals("actual");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-friar-env-"),"0.3.2fix1",1006);
            if(args[1].equals("write")){
                HeroClass friar=actual?HeroClass.FRIAR:HeroClass.MAGE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?friar:HeroClass.WARRIOR,seat==1?friar:HeroClass.WARRIOR)){
                    fixture(r,seat,actual);starvation(r,seat);combat(r,seat);trap(r,r.party.heroes()[seat],r.party.heroes()[1-seat]);
                    trap(r,r.party.heroes()[1-seat],r.party.heroes()[seat]);discoveries(r,seat);
                    Hero h=r.party.heroes()[seat];if(!actual){h.heroClass=HeroClass.MAGE;h.talents.clear();Talent.initClassTalents(h);}
                    Bundle state=r.checkpoint();state.put("env_reason",FriarSpray.reason(h).reason);state.put("env_reason_actor",FriarSpray.reason(h).id());
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(state);}
                    System.out.println("PASS native mixed Friar environment personal starvation, food, hit, traps and search/mapping/scry seat="+seat+" actual="+actual);
                }
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                Bundle state=store.read();
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                check(FriarSpray.reason(h)!=null&&FriarSpray.reason(h).reason==state.getInt("env_reason")&&FriarSpray.reason(h).id()==state.getInt("env_reason_actor")&&p.buff(Reason.class)==null,
                        "restored actual personal environment balance, no Reason on other class");
                System.out.println("PASS fresh JVM mixed Friar environment seat="+seat+" actual="+actual);
                }
            }
        }
    }
    /** Diagnostic imported LIGHT_READING rank, not a progression admission.
     * Both characters are actual production Clerics. The authority currently
     * rejects selection of this rank, so no native subclass/rank gate opens. */
    public static final class PackedHolyTomeLossSmoke {
        static Hero hero(CoopGeneratedRun r,int seat){return r.party.heroes()[seat];}
        static HolyTome raw(Hero h){
            for(com.shatteredpixel.shatteredpixeldungeon.items.Item i:h.belongings)if(i instanceof HolyTome)return (HolyTome)i;
            throw new AssertionError("original physical tome");
        }
        static Buff recharge(Hero h){
            Buff b=charger(h);
            check(Actor.findById(b.id())==b&&Actor.all().contains(b),"actual registered native tome actor");
            return b;
        }
        static void connect(CoopGeneratedRun r){
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
        }
        static void verify(CoopGeneratedRun r,int seat,boolean lost,boolean keep){
            Hero h=hero(r,seat),peer=hero(r,1-seat);HolyTome t=raw(h);
            check(h.heroClass==HeroClass.CLERIC&&h.subClass==HeroSubClass.NONE&&h.rawTalentPoints(Talent.LIGHT_READING)==3
                    &&h.belongings.lostInventory()==lost&&h.belongings.backpack.contains(t)&&!t.isEquipped(h)
                    &&r.party.ownerOf(t)==h&&!peer.belongings.contains(t)&&!t.coopCastAllowed(h,HolyWard.INSTANCE)
                    &&!r.party.canUpgradeCoopTalent(h,Talent.LIGHT_READING.ordinal()+1,3),
                    "diagnostic native rank, actual packed custody and production spell/rank gates unchanged");
            if(lost)check(t.keptThroughLostInventory(h)==keep,"actual native retained choice");
            if(!lost||keep)recharge(h);else check(h.buff(HolyTome.TomeRecharge.class)==null,"unselected packed tome must stay dormant");
            check(tome(peer)!=t&&peer.rawTalentPoints(Talent.LIGHT_READING)==0,"surviving actual independent Cleric starter");
            recharge(peer);
        }
        static void train(CoopGeneratedRun r,int seat){
            Hero h=hero(r,seat),peer=hero(r,1-seat);
            check(tome(h)!=tome(peer)&&recharge(h).id()!=recharge(peer).id(),"actual native independent class starters");
            h.upLevel(19);
            // The co-op admission is deliberately still closed (no supported
            // Cleric mastery). Exercise an old/diagnostic original rank without
            // modifying the authoritative admission or retagging either hero.
            CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,Talent.LIGHT_READING.ordinal()+1,0,false);
            check(h.rawTalentPoints(Talent.LIGHT_READING)==0,"rank command stays rejected");
            for(int i=0;i<3;i++)h.upgradeTalent(Talent.LIGHT_READING);
            check(h.rawTalentPoints(Talent.LIGHT_READING)==3&&peer.rawTalentPoints(Talent.LIGHT_READING)==0,
                    "only controlled original rank exists on diagnostic owner");
            HolyTome t=tome(h);int old=recharge(h).id();
            CoopEquipmentSmoke.remove(r,h,t);verify(r,seat,false,false);
            check(recharge(h).id()!=old&&Actor.findById(old)==null,"actual native backpack activation retires equipped actor");
        }
        static void write(CoopGeneratedRun r,int seat,boolean keep,String dest)throws Exception{
            Hero h=hero(r,seat),p=hero(r,1-seat);
            CoopTransitionSmoke.clearThreats(r);train(r,seat);
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,p,c-w);
            check(new com.shatteredpixel.shatteredpixeldungeon.items.Ankh().collect(h.belongings.backpack),"physical unblessed Ankh");
            HolyTome t=raw(h),other=raw(p);int retired=recharge(h).id(),charge=t.coopCharge(),pId=recharge(p).id(),pCharge=other.coopCharge();
            for(ShieldBuff shield:h.buffs(ShieldBuff.class))shield.absorbDamage(shield.shielding());
            CoopUnblessedAscentSmoke.die(h);r.party.refreshVision();CoopUnblessedAscentSmoke.expectOffer(r,seat,false);
            CoopUnblessedAscentSmoke.seqChoice(r,seat,Kind.ANKH_CONFIRM,
                    handle(r,h,keep?t:h.belongings.weapon()),handle(r,h,h.belongings.armor()));
            CoopUnblessedAscentSmoke.expire(r,seat);CoopUnblessedAscentSmoke.marker(r,seat);
            verify(r,seat,true,keep);
            check(raw(h)==t&&t.coopCharge()==charge&&Actor.findById(retired)==null
                    &&recharge(p).id()==pId&&other.coopCharge()==pCharge,"actual death preserves item/charges/peer but retires original actor");
            Bundle proof=new Bundle();proof.put("retired",retired);proof.put("charge",charge);proof.put("peerId",pId);proof.put("peerCharge",pCharge);
            if(keep){Buff a=recharge(h);proof.put("id",a.id());proof.put("cooldown",a.cooldown());check(a.id()!=retired,"legitimate retained actor");}
            Bundle root=r.checkpoint();root.put("packedTome",proof);try(CoopRoomStore store=new CoopRoomStore(Paths.get(dest))){store.write(root);}
        }
        static void recover(CoopGeneratedRun r,Bundle root,int seat,boolean keep,String dest)throws Exception{
            Hero h=hero(r,seat),p=hero(r,1-seat);HolyTome t=raw(h);Bundle saved=root.getBundle("packedTome");int retired=saved.getInt("retired");
            verify(r,seat,true,keep);
            check(retired>0&&Actor.findById(retired)==null&&t.coopCharge()==saved.getInt("charge")
                    &&recharge(p).id()==saved.getInt("peerId")&&raw(p).coopCharge()==saved.getInt("peerCharge"),
                    "fresh actual dormant or kept packed state and surviving peer unchanged");
            if(keep)check(recharge(h).id()==saved.getInt("id")&&Math.abs(recharge(h).cooldown()-saved.getFloat("cooldown"))<.001f,
                    "exact saved retained native actor deadline");
            CoopUnblessedAscentSmoke.recover(r,seat);verify(r,seat,false,false);
            Buff a=recharge(h);
            check(raw(h)==t&&t.coopCharge()==saved.getInt("charge")&&Actor.findById(retired)==null
                    &&a.id()!=retired&&(!keep||a.id()==saved.getInt("id")),"actual marker recovers same item and native retained/new actor");
            saved.put("id",a.id());saved.put("cooldown",a.cooldown());Bundle state=r.checkpoint();state.put("packedTome",saved);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(dest))){store.write(state);}
        }
        static void read(CoopGeneratedRun r,Bundle root,int seat){
            Hero h=hero(r,seat),peer=hero(r,1-seat);HolyTome t=raw(h);Buff actor=recharge(h);Bundle s=root.getBundle("packedTome");
            verify(r,seat,false,false);
            check(actor.id()==s.getInt("id")&&Math.abs(actor.cooldown()-s.getFloat("cooldown"))<.001f
                    &&Actor.findById(s.getInt("retired"))==null&&t.coopCharge()==s.getInt("charge")
                    &&recharge(peer).id()==s.getInt("peerId")&&raw(peer).coopCharge()==s.getInt("peerCharge"),
                    "fresh actual exact active packed actor, timer and charges");
            int charge=t.coopCharge(),pCharge=raw(peer).coopCharge();
            CoopEquipmentSmoke.act(r,peer,Kind.HOLY_WARD,handle(r,h,t),peer.pos,false);
            CoopEquipmentSmoke.act(r,h,Kind.HOLY_WARD,handle(r,h,t),h.pos,false);
            check(t.coopCharge()==charge,"closed packed spell costs no charge");
            CoopEquipmentSmoke.equip(r,h,t,CoopEquipment.ARTIFACT);recharge(h);
            check(tome(h)==t&&t.coopCastAllowed(h,HolyWard.INSTANCE),"actual re-equip reopens only previously admitted spell");
            cast(r,h,Kind.HOLY_WARD,h.pos,true);
            check(t.coopCharge()==charge-1&&h.buff(HolyWard.HolyArmBuff.class)!=null
                    &&peer.buff(HolyWard.HolyArmBuff.class)==null&&raw(peer).coopCharge()==pCharge,
                    "actual restored personal spell spends original cost and no peer mutation");
            r.checkpoint();
        }
        public static void main(String[] args)throws Exception{
            String phase=args[0];int seat=Integer.parseInt(args[1]);boolean hard=Boolean.parseBoolean(args[2]),keep=Boolean.parseBoolean(args[3]);String path=args[4];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-packed-holytome-loss-"),"0.3.2fix1",1006);
            if("write".equals(phase)){
                try(CoopGeneratedRun r=CoopGeneratedRun.startProduction(123456789L,HeroClass.CLERIC,HeroClass.CLERIC,hard)){
                    connect(r);write(r,seat,keep,path);
                }
            }else{
                Bundle root;try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){root=store.read();}
                try(CoopGeneratedRun r=CoopGeneratedRun.restoreProduction(root)){
                    connect(r);check(r.party.hardcore()==hard,"actual saved mode");
                    if("recover".equals(phase))recover(r,root,seat,keep,args[5]);else read(r,root,seat);
                }
            }
            System.out.println("PASS actual HolyTome packed diagnostic rank "+phase+" seat="+seat+" hard="+hard+" keep="+keep);
        }
    }

}
