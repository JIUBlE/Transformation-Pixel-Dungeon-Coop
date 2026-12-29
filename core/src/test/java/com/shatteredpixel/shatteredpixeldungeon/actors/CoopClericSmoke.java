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
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Cudgel;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger;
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
        public static int fixture(CoopGeneratedRun r,int seat,boolean actual){
            FriarSpray.fixture(r,actual);
            for(Hero hero:r.party.heroes()){
                hero.subClass=HeroSubClass.ALCHEMIST;
                Talent.initSubclassTalents(hero);
                hero.HT=hero.HP=100;
            }
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.lvl=10;p.HP=80;
            FriarSpray.reason(h).reason=80;FriarSpray.reason(p).reason=65;
            CoopHuntressSmoke.talent(h,Talent.ALCHEMY_SHIELD,2);
            CoopHuntressSmoke.talent(h,Talent.FAST_RELOAD,2);
            CoopHuntressSmoke.talent(h,Talent.CLOSE_BLAST,2);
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
            int aim=fixture(r,seat,actual);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            SprayGun a=FriarSpray.gun(h),b=FriarSpray.gun(p);
            // The fixture selects the talent and deterministic RNG branch only,
            // while physical ammo/material consumption runs through real input.
            CoopHuntressSmoke.talent(h,Talent.CONSERVATION,3);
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
        static void promoteFixture(CoopGeneratedRun r,Hero h)throws Exception{
            check(!CoopParty.portedSubclass(HeroSubClass.PIOUS)&&!r.party.canChooseSubclass(h,HeroSubClass.PIOUS),"production admission remains closed");
            CoopDuelistSmoke.ready(r,h);
            // Exercise only the private production grant in a controlled fixture.
            java.lang.reflect.Method method=CoopParty.class.getDeclaredMethod("completeSubclassChoice",Hero.class,HeroSubClass.class);
            method.setAccessible(true);
            check(Boolean.TRUE.equals(method.invoke(r.party,h,HeroSubClass.PIOUS)),"native grant fixture");
            r.party.refreshVision();
        }
        public static void networkFixture(CoopGeneratedRun r,int seat,boolean actual)throws Exception{
            fixture(r,seat,actual);
            if(!actual)promoteFixture(r,r.party.heroes()[seat]);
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
            if(actual)CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,selection,0,true);
            else{
                CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,selection,0,false);
                promoteFixture(r,h);
            }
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
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>3&&args[3].equals("actual");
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
}
