package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.act;

/** Generated native floor; fixture enemies and wands are introduced, all actions run through the scheduler. */
public final class CoopWandSmoke {
    static int target(CoopGeneratedRun r,Hero h,Wand wand){
        r.party.refreshVision();
        for(int i=0;i<r.floor.length();i++){
            if(!r.floor.insideMap(i)||!r.floor.passable[i]||r.floor.pit[i]||r.floor.heaps.get(i)!=null
                    ||r.floor.traps.get(i)!=null||r.floor.getTransition(i)!=null
                    ||Actor.findChar(i)!=null||!h.fieldOfView[i]||r.floor.distance(h.pos,i)<2)continue;
            Ballistica shot=new Ballistica(h.pos,i,wand.collisionProperties(i));
            // Magic bolt reaches an empty requested square before stopping further away.
            if(shot.path.contains(i)&&shot.path.indexOf(i)<=shot.dist)return i;
        }
        throw new AssertionError("no suitable ranged target");
    }
    static CoopWorldJournal.InventoryItem inventory(CoopGeneratedRun r,int slot,int handle){
        for(CoopWorldJournal.InventoryItem i:r.driver.journal().snapshot(slot).inventory)if(i.handle==handle)return i;
        throw new AssertionError("missing private inventory entry");
    }
    public static void main(String[] args)throws Exception {
        int slot=Integer.parseInt(args[0]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-wand-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            Hero owner=r.party.heroes()[slot],partner=r.party.heroes()[1-slot];
            CoopTransitionSmoke.clearThreats(r);
            WandOfMagicMissile missile=new WandOfMagicMissile();
            missile.level(4);missile.identify(false);
            check(missile.collect(owner.belongings.backpack),"own wand fixture");
            WandOfMagicMissile other=new WandOfMagicMissile();other.identify(false);
            check(other.collect(partner.belongings.backpack),"partner wand fixture");
            WandOfFrost frost=new WandOfFrost();frost.identify(false);
            check(frost.collect(owner.belongings.backpack),"frost fixture");
            WandOfPrismaticLight light=new WandOfPrismaticLight();light.identify(false);
            check(light.collect(owner.belongings.backpack),"light fixture");
            check(charges(owner,missile)&&charges(partner,other),"actual charging actors owned separately");
            int handle=handle(r,owner,missile),otherHandle=handle(r,partner,other);
            check(inventory(r,slot,handle).zapAllowed,"identified missile advertised");
            missile.curChargeKnown=false;
            check(inventory(r,slot,handle).wandCharges==-1&&inventory(r,slot,handle).wandMaxCharges==-1,"unidentified charges not leaked");
            missile.curChargeKnown=true;
            for(CoopWorldJournal.InventoryItem i:r.driver.journal().snapshot(1-slot).inventory)check(i.handle!=handle,"wand handle private");
            int pos=target(r,owner,missile);
            Rat rat=new Rat();rat.pos=pos;rat.HT=rat.HP=500;rat.state=rat.PASSIVE;
            r.floor.mobs.add(rat);Actor.add(rat);r.party.refreshVision();
            act(r,owner,Kind.ZAP_WAND,otherHandle,pos,false);
            act(r,owner,Kind.ZAP_WAND,handle,partner.pos,false);
            act(r,owner,Kind.ZAP_WAND,handle,owner.pos,false);
            act(r,owner,Kind.ZAP_WAND,handle,r.floor.length()+1,false);
            // Build a temporary opaque barrier around the fixture caster, then restore exact terrain.
            int[] offsets=com.watabou.utils.PathFinder.NEIGHBOURS8,old=new int[offsets.length];
            for(int i=0;i<offsets.length;i++){
                int cell=owner.pos+offsets[i];old[i]=r.floor.map[cell];
                com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(cell,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WALL);
            }
            check(!missile.coopCanZap(owner,pos),"opaque blocker rejects even before vision refresh");
            for(int i=0;i<offsets.length;i++)com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(owner.pos+offsets[i],old[i]);
            r.party.refreshVision();
            int hp=rat.HP,ownerHP=owner.HP,partnerHP=partner.HP;
            int charge=missile.curCharges,chargesOther=other.curCharges;
            long dealt=r.party.combatStats().run(slot).dealt,otherDealt=r.party.combatStats().run(1-slot).dealt;
            // Owner-only quick casting; partner has no points in it.
            LinkedHashMap<Talent,Integer> skills=new LinkedHashMap<>();skills.put(Talent.QUICK_CASTING,2);owner.talents.add(skills);
            act(r,owner,Kind.ZAP_WAND,handle,pos,true);
            check(rat.HP<hp&&owner.HP==ownerHP&&partner.HP==partnerHP,"native missile damages enemy only");
            check(missile.curCharges==charge-1&&other.curCharges==chargesOther,"only physical owned wand debited");
            check(r.party.combatStats().run(slot).dealt-dealt==hp-rat.HP&&r.party.combatStats().run(1-slot).dealt==otherDealt,"output credited to caster");
            for(int i=0;i<2;i++){
                CoopWorldJournal.Frame frame=r.driver.journal().snapshot(i);
                check(frame.player(slot).recoveryKind==Kind.ZAP_WAND,"both clients see casting recovery");
                check(frame.event.kind==Kind.ZAP_WAND&&frame.event.actorId==owner.id()
                        &&frame.event.targetCell==pos&&frame.event.targetId==-1,"both see cast cell, never private handle");
                String packet=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(frame,false,-1);
                check(new com.badlogic.gdx.utils.JsonReader().parse(packet).get("event").getInt("targetCell")==pos,"wire cast target");
                check(Math.abs(frame.player(slot).recoveryEnd-frame.player(slot).recoveryStarted-.5f)<.01f,"native quick casting cost");
            }
            CoopWorldJournal.InventoryItem projected=inventory(r,slot,handle);
            check(projected.wandChargesKnown&&projected.wandCharges==missile.curCharges,"private exact known charges");
            // Different native effects from same caster, including real staff's embedded wand.
            for(Item item:new Item[]{frost,light,owner.belongings.weapon}){
                Wand w=CoopWands.wand(item);
                if(w==null)continue;
                hp=rat.HP;charge=w.curCharges;
                act(r,owner,Kind.ZAP_WAND,handle(r,owner,item),pos,true);
                check(rat.HP<hp&&w.curCharges==charge-1,"physical native "+w.getClass().getSimpleName()+" effect and cost");
                if(w==light)check(r.party.personalMapped(slot)[pos]&&!r.party.personalMapped(1-slot)[pos],
                        "actual Prismatic Light native mapping from the real caster only");
            }
            // Explicitly empty the charge fixture after the next owner boundary so recharge
            // cannot change it before validation.
            CoopFirstShopSmoke.untilDue(r,owner);
            missile.curCharges=0;
            check(!missile.coopCanZap(owner,pos),"empty charges rejected at decision boundary");
            long spent=owner.actionSpendCount();
            act(r,owner,Kind.ZAP_WAND,handle,pos,false);
            check(owner.actionSpendCount()==spent&&missile.curCharges==0,"fizzle does not advance");
            rat.destroyWithoutRewards();r.party.refreshVision();
            int before=missile.curCharges;
            for(int i=0;i<1600&&missile.curCharges==before;i++){
                Actor due=r.driver.due();
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
            check(missile.curCharges>before&&other.curCharges==chargesOther,"native recharge, partner stays full");
            check(Dungeon.hero==r.party.heroes()[0],"global primary never swapped");
            System.out.printf("PASS slot=%d native wand and staff, enemy target, owner charge, quick cast recovery, stat attribution, per-slot handles and recharge%n",slot);
        }
    }
}

/** Native generated-floor Warlock fixture. Actual casts and original buff clocks,
 * with controlled damage and talents so ownership is independently observable. */
final class CoopSoulMarkSmoke {
    private static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    private static com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulMark mark(Char target,Hero h){
        return com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulMark.forHero(target,h);
    }
    private static void talents(Hero h,int siphon){
        h.subClass=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.WARLOCK;
        Talent.initSubclassTalents(h);
        h.talents.get(2).put(Talent.SOUL_SIPHON,siphon);
        h.talents.get(2).put(Talent.SOUL_EATER,3);
        h.talents.get(2).put(Talent.FINE_TASTING,3);
        h.talents.get(2).put(Talent.MIND_IMPRISONMENT,3);
        h.talents.get(2).put(Talent.NECROMANCERS_MINIONS,3);
    }
    private static int target(CoopGeneratedRun r,Hero[] h,Wand wand){
        for(int c=0;c<r.floor.length();c++){
            if(!r.floor.insideMap(c)||!r.floor.passable[c]||r.floor.pit[c]||Actor.findChar(c)!=null
                    ||r.floor.traps.get(c)!=null||r.floor.plants.get(c)!=null||r.floor.getTransition(c)!=null
                    ||!h[0].fieldOfView[c]||!h[1].fieldOfView[c])continue;
            boolean ok=true;
            for(int i=0;i<2;i++){
                Ballistica path=new Ballistica(h[i].pos,c,wand.collisionProperties(c));
                int at=path.path.indexOf(c),other=path.path.indexOf(h[1-i].pos);
                if(at<0||at>path.dist||other>=0&&other<at||r.floor.distance(h[i].pos,c)<2)ok=false;
            }
            if(ok)return c;
        }
        throw new AssertionError("shared visible native target");
    }
    private static void cast(CoopGeneratedRun r,Hero h,Wand w,Rat rat){
        int old=w.curCharges;
        act(r,h,Kind.ZAP_WAND,handle(r,h,w),rat.pos,true);
        check(w.curCharges==old-1&&rat.isAlive()&&mark(rat,h)!=null,"real cast applies owner's mark");
    }
    private static void injury(Hero h){
        h.HP=5;
        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger hunger=h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger.class);
        hunger.affectHunger(-100);
    }
    private static int hunger(Hero h){return h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger.class).hunger();}
    private static boolean rangedBlocked(Rat rat,Hero h)throws Exception{
        java.lang.reflect.Method m=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob.class.getDeclaredMethod("soulMarkBlocksRangedAttack",Char.class);
        m.setAccessible(true);return (Boolean)m.invoke(rat,h);
    }
    private static void validate(CoopGeneratedRun r){
        for(int i=0;i<2;i++)com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient.validateFrame(new com.badlogic.gdx.utils.JsonReader().parse(
                com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(r.driver.journal().snapshot(i),true,r.party.inputs().lastSequence(i))),i);
    }
    private static void validateMarks(CoopGeneratedRun r,Rat rat,int expected){
        for(int i=0;i<2;i++){
            com.badlogic.gdx.utils.JsonValue f=new com.badlogic.gdx.utils.JsonReader().parse(
                    com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(r.driver.journal().snapshot(i),true,r.party.inputs().lastSequence(i)));
            com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient.validateFrame(f,i);
            com.badlogic.gdx.utils.JsonValue target=null;
            for(com.badlogic.gdx.utils.JsonValue e:f.get("entities"))if(e.getInt("id")==rat.id()){target=e;break;}
            check(target!=null&&target.getInt("soulMarkOwners")==expected,"both projections agree on actual owner mask "+expected);
            target.remove("soulMarkOwners");target.addChild("soulMarkOwners",new com.badlogic.gdx.utils.JsonValue(4294967297L));
            boolean rejected=false;
            try{com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient.validateFrame(f,i);}
            catch(IllegalArgumentException invalid){rejected=true;}
            check(rejected,"reject out-of-range mark owner wire value");
        }
    }
    private static void checkExpiry(CoopGeneratedRun r,Rat rat,Hero shortOwner,Hero longOwner){
        for(int i=0;i<2000&&mark(rat,shortOwner)!=null;i++)CoopSewerBossSmoke.tick(r);
        check(mark(rat,shortOwner)==null&&mark(rat,longOwner)!=null,"shorter native mark expires without clearing other mark");
        validateMarks(r,rat,1<<r.party.slotOf(longOwner));
        for(int i=0;i<2000&&mark(rat,longOwner)!=null;i++)CoopSewerBossSmoke.tick(r);
        check(mark(rat,longOwner)==null,"second native mark expires on own timer");
        validateMarks(r,rat,0);
        validate(r);
    }
    private static void minions(CoopGeneratedRun r,Hero first,Hero second,Rat rat){
        // Deadly native attacks on controlled low-HP marked enemies. The first
        // seat in this scenario is the only owner eligible for a summon.
        second.talents.get(2).put(Talent.NECROMANCERS_MINIONS,0);
        java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith> minions=new java.util.ArrayList<>();
        int pos=rat.pos;
        rat.destroyWithoutRewards();
        for(int i=0;i<20&&minions.isEmpty();i++){
            int cell=-1;
            for(int c=0;c<r.floor.length();c++)if(r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.pit[c]&&Actor.findChar(c)==null
                    &&r.floor.traps.get(c)==null&&r.floor.plants.get(c)==null&&r.floor.getTransition(c)==null&&r.floor.distance(pos,c)<4){cell=c;break;}
            check(cell>=0,"native marked enemy cell");
            Rat victim=new Rat();victim.pos=cell;victim.state=victim.PASSIVE;victim.HP=1;victim.HT=1;
            r.floor.mobs.add(victim);Actor.add(victim);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulMark.markForCoop(victim,first,10);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulMark.markForCoop(victim,second,10);
            victim.damage(100,second,DamageTag.PHYSICAL);
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:r.floor.mobs)
                if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith)minions.add((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith)mob);
            check(minions.size()<=1,"one native minion maximum for first successful death");
        }
        check(minions.size()==1&&minions.get(0).summonOwner()==first&&minions.get(0).alignment==Char.Alignment.ALLY
                &&minions.get(0).buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption.class)!=null
                &&Actor.findChar(minions.get(0).pos)==minions.get(0),"actual native summon belongs to eligible mark owner, not killer/primary");
        validate(r);
    }
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);String mode=args[1];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-soulmark-"),"0.3.2fix1",1006);
        if("read".equals(mode)){
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(args[2]))){
                com.watabou.utils.Bundle root=store.read();
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                    com.watabou.utils.Bundle stamp=root.getBundle("soul_mark_test");
                    Rat rat=(Rat)Actor.findById(stamp.getInt("rat"));
                    check(rat!=null&&mark(rat,a)!=null&&mark(rat,b)!=null&&mark(rat,a).id()==stamp.getInt("mark_a")
                            &&mark(rat,b).id()==stamp.getInt("mark_b"),"restored actual separate buff identities");
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith minion=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith)Actor.findById(stamp.getInt("minion"));
                    check(minion!=null&&minion.summonOwner()==a&&minion.isAlive()&&minion.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption.class)!=null,"restored owned native wraith");
                    check(Math.abs(mark(rat,a).cooldown()-stamp.getFloat("time_a"))<0.01f&&
                            Math.abs(mark(rat,b).cooldown()-stamp.getFloat("time_b"))<0.01f,"restored independent native deadlines");
                    checkExpiry(r,rat,a,b);
                    System.out.println("PASS cross-JVM Warlock marks independent expiry slot "+slot);
                }
            }return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
            CoopTransitionSmoke.clearThreats(r);
            Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            talents(a,3);talents(b,0);
            WandOfMagicMissile w=new WandOfMagicMissile(),v=new WandOfMagicMissile();
            w.level(35);v.level(42);w.identify(false);v.identify(false);
            check(w.collect(a.belongings.backpack)&&v.collect(b.belongings.backpack),"owned caster wand fixtures");
            Rat rat=new Rat();rat.pos=target(r,r.party.heroes(),w);rat.HP=rat.HT=5000;rat.state=rat.PASSIVE;
            r.floor.mobs.add(rat);Actor.add(rat);r.party.refreshVision();
            cast(r,a,w,rat);
            check(mark(rat,b)==null&&rangedBlocked(rat,a)&&!rangedBlocked(rat,b),"single mark blocks ranged attack toward actual owner only");
            validateMarks(r,rat,1<<slot);
            check(a.defenseProc(rat,10,DamageTag.PHYSICAL)==8&&b.defenseProc(rat,10,DamageTag.PHYSICAL)==10
                    &&a.defenseProc(rat,10,DamageTag.MAGICAL)==10,"physical reduction belongs to actual marker, not teammate or magic");
            injury(a);injury(b);
            int ah=hunger(a),bh=hunger(b);
            rat.defenseProc(a,10,DamageTag.PHYSICAL);
            check(a.HP==12&&b.HP==5&&hunger(a)==ah-10&&hunger(b)==bh,"native own-hit siphon/heal/feed only actual caster");
            rat.defenseProc(b,10,DamageTag.PHYSICAL);
            check(a.HP==14&&b.HP==5&&hunger(a)==ah-14&&hunger(b)==bh,"teammate hit gives owner partial siphon only");
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulMark first=mark(rat,a);
            cast(r,b,v,rat);
            check(mark(rat,a)==first&&mark(rat,b)!=first&&rat.buffs(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulMark.class).size()==2,
                    "independent dual native marks");
            validateMarks(r,rat,3);
            check(com.shatteredpixel.shatteredpixeldungeon.items.wands.CorruptionDebuffRules.resistanceMultiplier(rat)==0.5f,"dual ownership does not double major-debuff scaling");
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulMark second=mark(rat,b);
            float secondDeadline=Actor.absoluteTime()+second.cooldown();
            cast(r,a,w,rat);
            check(mark(rat,a)==first&&mark(rat,b)==second
                    &&Math.abs(Actor.absoluteTime()+second.cooldown()-secondDeadline)<0.01f
                    &&first.cooldown()<second.cooldown(),"reread refreshes only actual caster, not partner");
            if("write".equals(mode)){
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith minion=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith.spawnSoulMinionForCoop(rat.pos,a);
                check(minion!=null&&minion.summonOwner()==a,"native minion checkpoint fixture");
                com.watabou.utils.Bundle root=r.checkpoint(),stamp=new com.watabou.utils.Bundle();
                stamp.put("minion",minion.id());stamp.put("rat",rat.id());stamp.put("mark_a",first.id());stamp.put("mark_b",second.id());
                stamp.put("time_a",first.cooldown());stamp.put("time_b",second.cooldown());root.put("soul_mark_test",stamp);
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(args[2]))){store.write(root);}
                System.out.println("PASS saved native Warlock marks slot "+slot);return;
            }
            injury(a);injury(b);
            rat.defenseProc(b,10,DamageTag.PHYSICAL);
            check(a.HP==7&&b.HP==12,"both native caster healing effects independent, siphon vs own hit");
            if("down".equals(mode)){
                a.damage(10000,rat,DamageTag.PHYSICAL);
                check(r.party.life(slot)==CoopParty.Life.DOWNED,"actual native downing");
                int before=b.HP;rat.defenseProc(b,10,DamageTag.PHYSICAL);
                check(a.HP==0&&r.party.life(slot)==CoopParty.Life.DOWNED&&b.HP>=before,"mark cannot bypass rescue or heal downed owner");
            } else if("minion".equals(mode))minions(r,a,b,rat);
            else checkExpiry(r,rat,a,b);
            check(Dungeon.hero==r.party.heroes()[0],"no primary swapping");
            validate(r);
            System.out.println("PASS Warlock "+mode+" slot "+slot+" native cast, mark, personal protection and restoration");
        }
    }
}
