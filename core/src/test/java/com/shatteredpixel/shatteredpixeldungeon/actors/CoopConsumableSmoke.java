package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.WarEquipmentLoans;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.PrimordialHero;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.OrderKind;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity.DeferedDamage;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarVictory;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.items.*;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.*;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.act;

public final class CoopConsumableSmoke {
    static void waitDue(CoopGeneratedRun r,Hero h) {
        for(int i=0;i<1000;i++){
            Actor due=r.driver.due();
            if(due==h&&r.driver.recovery(r.party.slotOf(h))==null)return;
            if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
            CoopTransitionSmoke.advance(r);
        }
        throw new AssertionError("decision boundary");
    }
    static void pot(CoopGeneratedRun r,Hero a,Hero b,int index,boolean noHeal)throws Exception {
        Potion p=(Potion)Generator.Category.POTION.classes[index].getDeclaredConstructor().newInstance();
        if(noHeal)Dungeon.challenges|=Challenges.NO_HEALING;
        a.HP=Math.max(1,a.HT/2);b.HP=Math.max(1,b.HT/2);
        int aHP=a.HP,bHP=b.HP,as=a.STR,bs=b.STR,al=a.lvl,bl=b.lvl;
        check(p.quantity(2).collect(a.belongings.backpack),"potion stack fixture");
        p=a.belongings.getItem(p.getClass());
        int id=handle(r,a,p);
        // Every regular potion has the same action metadata, including unknown harmful types.
        boolean available=false;
        for(CoopWorldJournal.InventoryItem v:r.driver.journal().snapshot(r.party.slotOf(a)).inventory)
            if(v.handle==id)available=v.drinkAllowed;
        check(available,"regular potion can be drunk before identification");
        act(r,b,Kind.DRINK_POTION,id,0,false);
        waitDue(r,a);
        float start=Actor.absoluteTime()+a.cooldown();
        act(r,a,Kind.DRINK_POTION,id,0,true);
        check(p.quantity()==1&&a.belongings.backpack.contains(p),"exactly one physical potion consumed");
        check(b.HP==bHP&&b.STR==bs&&b.lvl==bl,"partner's direct hp/strength/level unchanged");
        CoopWorldJournal.Frame own=r.driver.journal().snapshot(r.party.slotOf(a)),other=r.driver.journal().snapshot(r.party.slotOf(b));
        check(own.player(r.party.slotOf(a)).recoveryKind==Kind.DRINK_POTION
                &&other.player(r.party.slotOf(a)).recoveryKind==Kind.DRINK_POTION
                &&Math.abs(own.player(r.party.slotOf(a)).recoveryEnd-start-1)<.001f,"one native drink turn, shared recovery");
        switch(index) {
            case 0: check(a.STR==as+1,"strength applies to drinker");break;
            case 1:
                if(noHeal)check(a.buff(Poison.class)!=null&&a.buff(Healing.class)==null,"NO_HEALING applies to both heroes");
                else check(a.buff(Healing.class)!=null&&b.buff(Healing.class)==null&&a.HP==aHP,"native timed healing only drinker");
                break;
            case 2: check(a.buff(MindVision.class)!=null&&b.buff(MindVision.class)==null,"personal mind vision");break;
            case 3: check(Blob.volumeAt(a.pos,Freezing.class)>0,"real freezing blob");break;
            case 4: check(Blob.volumeAt(a.pos,Fire.class)>0,"real fire blob");break;
            case 5: check(Blob.volumeAt(a.pos,ToxicGas.class)>0,"real toxic gas blob");break;
            case 6: check(a.buff(Haste.class)!=null&&b.buff(Haste.class)==null,"personal haste");break;
            case 7: check(a.buff(Invisibility.class)!=null&&b.buff(Invisibility.class)==null,"personal invisibility");break;
            case 8: check(a.buff(Levitation.class)!=null&&b.buff(Levitation.class)==null,"personal levitation");break;
            case 9: check(Blob.volumeAt(a.pos,ParalyticGas.class)>0,"real paralytic gas blob");break;
            case 10: check(a.buff(BlobImmunity.class)!=null&&b.buff(BlobImmunity.class)==null,"personal purity");break;
            case 11: check(a.lvl==al+1,"one real experience level");break;
            default: throw new AssertionError("test index");
        }
        // Replay the old handle at the next decision boundary. A hazardous area
        // is deliberately cleared only for this replay test, not the drinking test.
        for(Blob blob:new java.util.ArrayList<>(r.floor.blobs.values())) {blob.fullyClear();Actor.remove(blob);}
        act(r,a,Kind.DRINK_POTION,id,0,false);
        check(p.quantity()==1,"stale source cannot drink a second unit");
        if(index==1&&!noHeal)check(a.HP>aHP&&b.HP==bHP,"actual tick heals only drinker");
        System.out.printf("PASS slot=%d %s unknown-safe action exact consumption and native effect%s%n",r.party.slotOf(a),p.getClass().getSimpleName(),noHeal?" NO_HEALING":"");
    }
    static void throwPotion(CoopGeneratedRun r,Hero a,Hero b,int index)throws Exception{
        Potion p=(Potion)Generator.Category.POTION.classes[index].getDeclaredConstructor().newInstance();
        check(p.quantity(2).collect(a.belongings.backpack),"throw stack collected");
        p=a.belongings.getItem(p.getClass());
        int id=handle(r,a,p),slot=r.party.slotOf(a);
        int cell=-1;
        for(int c=0;c<r.floor.length();c++)if(p.canThrowForCoop(a,c)&&r.floor.distance(a.pos,c)>=2){cell=c;break;}
        if(cell<0)for(int c=0;c<r.floor.length();c++)if(p.canThrowForCoop(a,c)){cell=c;break;}
        check(cell>=0,"actual legal native throw cell");
        for(CoopWorldJournal.InventoryItem item:r.driver.journal().snapshot(slot).inventory)
            if(item.handle==id)check(item.drinkAllowed,"all regular unknown potions expose same action");
        act(r,b,Kind.THROW_POTION,id,cell,false);
        act(r,a,Kind.THROW_POTION,id,a.pos,false);
        act(r,a,Kind.THROW_POTION,id,b.pos,false);
        check(p.quantity()==2,"rejected throw consumes nothing");
        if(index==10) com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(Blob.seed(cell,100,ToxicGas.class));
        waitDue(r,a);
        float start=Actor.absoluteTime()+a.cooldown();
        int str=a.STR,level=a.lvl,hp=a.HP;boolean known=p.isKnown();
        long revision=r.driver.journal().snapshot(slot).revision;
        act(r,a,Kind.THROW_POTION,id,cell,true);
        check(p.quantity()==1&&a.belongings.backpack.contains(p),"exactly one actual bottle");
        check(a.STR==str&&a.lvl==level&&a.HP==hp,"thrown potion does not apply drink effect");
        CoopWorldJournal.Frame own=r.driver.journal().snapshot(slot),other=r.driver.journal().snapshot(1-slot);
        check(own.player(slot).recoveryKind==Kind.THROW_POTION&&other.player(slot).recoveryKind==Kind.THROW_POTION
                &&Math.abs(own.player(slot).recoveryEnd-start-1)<.001f,"shared original throw duration");
        boolean seen=false;
        for(CoopWorldJournal.Frame frame:r.driver.journal().after(slot,revision))
            if(frame.event.kind==Kind.THROW_POTION){seen=true;check(frame.event.targetCell==cell&&frame.event.castTrace().length>=2&&frame.event.targetId==-1,"native visible impact and no private item handle");}
        check(seen,"throw journal");
        for(int seat=0;seat<2;seat++)com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient.validateFrame(
            new com.badlogic.gdx.utils.JsonReader().parse(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(
                r.driver.journal().snapshot(seat),true,r.party.inputs().lastSequence(seat))),seat);
        switch(index){
            case 3:check(Blob.volumeAt(cell,Freezing.class)>0,"native frost");break;
            case 4:check(Blob.volumeAt(cell,Fire.class)>0,"native flame");break;
            case 5:check(Blob.volumeAt(cell,ToxicGas.class)>0,"native toxic gas");break;
            case 8:check(Blob.volumeAt(cell,ConfusionGas.class)>0,"native confusion gas");break;
            case 9:check(Blob.volumeAt(cell,ParalyticGas.class)>0,"native paralytic gas");break;
            case 10:check(Blob.volumeAt(cell,ToxicGas.class)==0,"native purity clears gas");break;
            default:check(p.isKnown()==known,"generic splash does not identify potion");
        }
        if(index==5){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat rat=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat();
            rat.pos=cell;rat.HP=rat.HT=100;r.floor.mobs.add(rat);Actor.addDelayed(rat,100);
            long before=r.party.combatStats().run(slot).dealt, partner=r.party.combatStats().run(1-slot).dealt;
            for(int k=0;k<80&&rat.HP==100;k++){
                Actor due=r.driver.due();
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopFloorDriver.Result step=r.driver.advanceOne();
                check(step==CoopFloorDriver.Result.ADVANCED||step==CoopFloorDriver.Result.NEED_INPUT,"native toxic tick "+step);
            }
            check(rat.HP<100&&r.party.combatStats().run(slot).dealt>before
                    &&r.party.combatStats().run(1-slot).dealt==partner,"native toxic tick credited thrower");
        }
        System.out.println("PASS native potion throw seat="+slot+" type="+p.getClass().getSimpleName());
    }
    static void friendlySplash(CoopGeneratedRun r,Hero a,Hero b,boolean self){
        waitDue(r,a);
        Hero target=self?a:b;
        Potion safe=new PotionOfMindVision();safe.quantity(2);
        Potion hazard=new PotionOfLiquidFlame();
        check(safe.collect(a.belongings.backpack)&&hazard.collect(a.belongings.backpack),"physical safe and dangerous bottles");
        safe=a.belongings.getItem(PotionOfMindVision.class);hazard=a.belongings.getItem(PotionOfLiquidFlame.class);
        Buff.affect(target,Burning.class).reignite(target,8);
        Buff.affect(target,Ooze.class).set(8);
        check(!safe.canThrowForCoop(a,target.pos)&&!hazard.canThrowForCoop(a,target.pos),"unknown bottle target policy never reveals subtype");
        hazard.identify();safe.identify();
        check(!hazard.canThrowForCoop(a,target.pos)&&safe.canThrowForCoop(a,target.pos),"only identified safe bottle may splash affected hero");
        int hp=target.HP,slot=r.party.slotOf(a);
        float start=Actor.absoluteTime()+a.cooldown();
        act(r,a,Kind.THROW_POTION,handle(r,a,safe),target.pos,true);
        check(target.buff(Burning.class)==null&&target.buff(Ooze.class)==null&&target.HP==hp
                &&target.buff(MindVision.class)==null&&safe.quantity()==1,"native splash extinguishes without drinking it");
        check(target.buff(Blindness.class)==null&&!safe.canThrowForCoop(a,target.pos),"cannot blind ally or waste safe potion on unaffected party");
        check(Math.abs(r.driver.journal().snapshot(slot).player(slot).recoveryEnd-start-1)<.001f,"native splash uses thrower time");
        System.out.println("PASS native emergency splash seat="+slot+" self="+self+" exact bottle, native cleanse, no hostility");
    }
    static void scroll(CoopGeneratedRun r,Hero a,Hero b) {
        // Same source ranges from actual chapter generation plan, introduced as a fixture.
        for(int d=1;d<=4;d++)for(ContentPlan.Source src:Dungeon.contentProfile.floor(d).sources)
            for(GenerationPlan.Drop drop:src.guaranteed)if(drop.type==ScrollOfUpgrade.class)
                check(drop.create().collect(a.belongings.backpack),"planned scroll fixture");
        ScrollOfUpgrade scroll=a.belongings.getItem(ScrollOfUpgrade.class);
        check(scroll!=null&&scroll.quantity()==3,"three actual planned scroll units");
        scroll.identify();
        Shortsword own=new Shortsword(),other=new Shortsword();
        own.level(2);other.level(2);own.cursed=true;
        check(own.collect(a.belongings.backpack)&&other.collect(b.belongings.backpack),"native targets");
        int id=handle(r,a,scroll),target=handle(r,a,own),foreign=handle(r,b,other);
        Set<String> before=origins(scroll);
        int used=Statistics.upgradesUsed;
        act(r,b,Kind.READ_TARGET_SCROLL,id,foreign,false);
        act(r,a,Kind.READ_TARGET_SCROLL,id,foreign,false);
        act(r,a,Kind.READ_TARGET_SCROLL,id,id,false);
        Buff blindness=Buff.affect(a,Blindness.class,20f);
        act(r,a,Kind.READ_TARGET_SCROLL,id,target,false);blindness.detach();
        check(scroll.quantity()==3&&own.trueLevel()==2&&other.trueLevel()==2,"invalid reads do not spend inventory");
        Buff da=Buff.affect(a,Degrade.class,20f),db=Buff.affect(b,Degrade.class,20f);
        Buff ia=Buff.affect(a,Invisibility.class,20f),ib=Buff.affect(b,Invisibility.class,20f);
        act(r,a,Kind.READ_TARGET_SCROLL,id,target,true);
        check(own.trueLevel()==3&&!own.cursed&&own.upgradeScrollUses==1&&other.trueLevel()==2&&other.upgradeScrollUses==0,"actual upgrade and curse removal only own target");
        check(!a.buffs().contains(da)&&b.buffs().contains(db)&&!a.buffs().contains(ia)&&b.buffs().contains(ib),"only reader's degradation and invisibility removed");
        check(scroll.quantity()==2&&Statistics.upgradesUsed==used+1,"one actual scroll and stat");
        check(origins(scroll).size()==2&&before.containsAll(origins(scroll)),"one source unit consumed, no duplicates");
        act(r,a,Kind.READ_TARGET_SCROLL,id,target,false);
        int newId=handle(r,a,scroll),newTarget=handle(r,a,own);
        check(newId!=id&&newTarget!=target,"source and target handles change after commit");
        act(r,a,Kind.READ_TARGET_SCROLL,newId,target,false);

        ScrollOfIdentify identify=new ScrollOfIdentify();identify.identify();
        check(identify.collect(a.belongings.backpack),"identify fixture");
        identify=a.belongings.getItem(ScrollOfIdentify.class);
        int idQty=identify.quantity();
        check(!own.isIdentified(),"upgrade does not automatically identify remaining unknown stats");
        act(r,a,Kind.READ_TARGET_SCROLL,handle(r,a,identify),newTarget,true);
        check(own.isIdentified()&&!other.isIdentified(),"native identify only actual owned target");
        check(CoopItemTransferSmoke.count(a,ScrollOfIdentify.class)==idQty-1,"one identify scroll consumed");
        System.out.printf("PASS slot=%d exact source units, actual native upgrade and identification, private handles, own curses and buffs, invalid/replayed/foreign reads%n",r.party.slotOf(a));
    }
    /** Generated D1, explicit placements only. Verify actual scheduled reads and two recipient frames. */
    static void direct(CoopGeneratedRun r,Hero reader,Hero partner,String type)throws Exception{
        boolean exotic=type.equals("Dread")||type.equals("PsionicBlast");
        Class<? extends Scroll> cls=Class.forName("com.shatteredpixel.shatteredpixeldungeon.items.scrolls."+(exotic?"exotic.":"")+"ScrollOf"+type).asSubclass(Scroll.class);
        Scroll scroll=cls.getDeclaredConstructor().newInstance();
        check(scroll.quantity(2).collect(reader.belongings.backpack),"scroll stack");
        scroll=reader.belongings.getItem(cls);
        int source=handle(r,reader,scroll);
        if(!scroll.isKnown()){
            for(CoopWorldJournal.InventoryItem item:r.driver.journal().snapshot(r.party.slotOf(reader)).inventory)
                if(item.handle==source)check(item.unknownScrollAllowed!=exotic&&!item.directScrollAllowed&&!item.targetScrollAllowed&&item.knownType==null,"generic unknown rune action, no leaked type");
        }
        scroll.identify(false);
        source=handle(r,reader,scroll);
        act(r,partner,Kind.READ_SCROLL,source,0,false);
        Buff blind=Buff.affect(reader,Blindness.class,20f);
        act(r,reader,Kind.READ_SCROLL,source,0,false);blind.detach();
        check(scroll.quantity()==2,"invalid reads never consume a unit");
        // Find a cell seen by reader and another not seen by reader. Generated
        // geometry determines the placements; no artificial FOV is installed.
        r.party.refreshVision();
        int visible=-1,hidden=-1;
        for(int i=0;i<r.floor.length();i++)if(r.floor.insideMap(i)&&r.floor.passable[i]&&!r.floor.pit[i]
                &&r.floor.traps.get(i)==null&&Actor.findChar(i)==null){
            if(reader.fieldOfView[i]&&visible<0)visible=i;
            if(!reader.fieldOfView[i]&&hidden<0)hidden=i;
        }
        check(visible>=0&&hidden>=0,"generated sight boundary");
        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat seen=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat(),
                unseen=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat();
        seen.pos=visible;unseen.pos=hidden;seen.state=seen.PASSIVE;unseen.state=unseen.PASSIVE;
        for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat rat:new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat[]{seen,unseen}){
            r.floor.mobs.add(rat);Actor.addDelayed(rat,100f);
        }
        r.party.refreshVision();
        waitDue(r,reader);
        if(type.equals("Lullaby"))reader.HP=reader.HT-5;
        if(type.equals("Retribution")){
            reader.HP=1;
            seen.HP=seen.HT=100;
            unseen.HP=unseen.HT=100;
        }
        if(type.equals("Teleportation"))Buff.affect(reader,Roots.class,20f);
        int readerPos=reader.pos,partnerPos=partner.pos,seenHP=seen.HP,unseenHP=unseen.HP;
        long readerDamage=r.party.combatStats().run(r.party.slotOf(reader)).dealt;
        long partnerDamage=r.party.combatStats().run(r.party.slotOf(partner)).dealt;
        int partnerHP=partner.HP,readerHP=reader.HP,readerShield=reader.shielding();
        float start=Actor.absoluteTime()+reader.cooldown();
        act(r,reader,Kind.READ_SCROLL,source,0,true);
        check(scroll.quantity()==1,"exact unit");
        for(int slot=0;slot<2;slot++){
            CoopWorldJournal.Frame f=r.driver.journal().snapshot(slot);
            check(f.event.kind==Kind.READ_SCROLL&&f.event.targetId==-1&&f.event.targetCell==-1,"read receipt, no leaked item handle");
            String wire=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(f,false,-1);
            com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient.validateFrame(new com.badlogic.gdx.utils.JsonReader().parse(wire),slot);
            check(f.player(r.party.slotOf(reader)).recoveryKind==Kind.READ_SCROLL
                    &&Math.abs(f.player(r.party.slotOf(reader)).recoveryEnd-start-1)<.001f,"actual one-turn read recovery");
            for(CoopWorldJournal.InventoryItem item:f.inventory)
                if(slot!=r.party.slotOf(reader))check(item.handle!=source,"no other inventory handle");
        }
        switch(type){
            case "MagicMapping":
                int[] map0=r.driver.journal().snapshot(0).terrain(),map1=r.driver.journal().snapshot(1).terrain();
                for(int i=0;i<r.floor.length();i++)if(r.floor.discoverable[i]){
                    check(r.floor.mapped[i],"native mapping bit");
                    check(map0[i]>=0&&map1[i]>=0,"team map revealed");
                }
                check(!reader.fieldOfView[hidden],"mapping does not create personal line of sight");
                break;
            case "Recharging": check(reader.buff(Recharging.class)!=null&&partner.buff(Recharging.class)==null,"personal wand recharge");break;
            case "Lullaby":
                check(reader.buff(Drowsy.class)!=null&&partner.buff(Drowsy.class)==null&&seen.buff(Drowsy.class)!=null&&unseen.buff(Drowsy.class)==null,"personal sleep and actual sight");
                int hp=reader.HP;
                boolean asleep=false,partnerActed=false;
                long partnerSpends=partner.actionSpendCount();
                for(int i=0;i<500&&reader.HP==hp;i++){
                    Actor due=r.driver.due();
                    if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null&&((Hero)due).paralysed==0)
                        CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                    CoopTransitionSmoke.advance(r);
                    if(reader.buff(MagicalSleep.class)!=null){asleep=true;partnerActed|=partner.actionSpendCount()>partnerSpends;}
                }
                check(asleep&&partnerActed&&reader.HP>hp&&partner.HP==partnerHP&&partner.buff(MagicalSleep.class)==null,"real automatic sleep tick heals only reader and leaves partner active");
                MagicalSleep magic=reader.buff(MagicalSleep.class);if(magic!=null)magic.detach();
                break;
            case "Rage": check(seen.buff(Amok.class)!=null&&unseen.buff(Amok.class)==null&&seen.state==seen.HUNTING&&unseen.state==unseen.WANDERING,"native beckon and local amok");break;
            case "Terror": check(seen.buff(Terror.class)!=null&&seen.buff(Terror.class).object==reader.id()&&unseen.buff(Terror.class)==null,"actual reader fear source");break;
            case "Dread":
                Dread dread=seen.buff(Dread.class);
                check(dread!=null&&dread.object==reader.id()&&unseen.buff(Dread.class)==null,"native dread source and personal FOV");
                // Controlled placement: use ordinary generated passable cells
                // outside the reader's sight, then let native scheduled ticks
                // distinguish teammate sight from absence of team sight.
                int far=-1,mateCell=-1;
                for(int c=0;c<r.floor.length()&&far<0;c++)if(r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.pit[c]
                        &&Actor.findChar(c)==null&&!reader.fieldOfView[c]&&r.floor.distance(c,reader.pos)>=6)
                    for(int delta:com.watabou.utils.PathFinder.NEIGHBOURS8){
                        int next=c+delta;
                        if(r.floor.insideMap(next)&&r.floor.adjacent(c,next)&&r.floor.passable[next]&&!r.floor.pit[next]&&Actor.findChar(next)==null){
                            far=c;mateCell=next;break;
                        }
                    }
                check(far>=0&&mateCell>=0,"generated distant fear escape area");
                seen.pos=far;partner.pos=mateCell;r.party.refreshVision();
                check(!reader.fieldOfView[far]&&partner.fieldOfView[far],"only teammate witnesses afraid monster");
                float until=Actor.absoluteTime()+2;
                for(int n=0;n<400&&Actor.absoluteTime()<until;n++){
                    Actor due=r.driver.due();
                    if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                        CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                    CoopTransitionSmoke.advance(r);
                }
                check(Actor.absoluteTime()>=until&&r.floor.mobs.contains(seen)&&seen.buff(Dread.class)!=null,"real dread ticks cannot erase teammate-visible enemy");
                partner.pos=partnerPos;r.party.refreshVision();
                check(!r.floor.heroFOV[far],"no active team sight");
                int originalExp=seen.EXP;
                for(int n=0;n<400&&r.floor.mobs.contains(seen);n++){
                    Actor due=r.driver.due();
                    if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                        CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                    CoopTransitionSmoke.advance(r);
                }
                check(!r.floor.mobs.contains(seen)&&seen.EXP==originalExp/2&&r.floor.mobs.contains(unseen),"actual unseen native fear escape and half XP");
                break;
            case "PsionicBlast":
                check(!r.floor.mobs.contains(seen)&&unseen.HP==unseenHP&&partner.HP==partnerHP,"native psionic kills visible normal mob only");
                check(reader.HP+reader.shielding()<readerHP+readerShield&&reader.buff(Blindness.class)!=null&&reader.buff(Weakness.class)!=null
                        &&partner.buff(Blindness.class)==null&&partner.buff(Weakness.class)==null,"original caster-only self damage and debuffs");
                check(r.party.combatStats().run(r.party.slotOf(reader)).dealt>readerDamage
                        &&r.party.combatStats().run(r.party.slotOf(partner)).dealt==partnerDamage,"native psionic cast credited to actual reader");
                break;
            case "Teleportation":
                check(reader.pos!=readerPos&&partner.pos==partnerPos&&reader.buff(Roots.class)==null
                        &&!r.floor.pit[reader.pos]&&r.floor.traps.get(reader.pos)==null,"personal safe actual relocation and native roots removal");
                com.watabou.utils.PathFinder.buildDistanceMap(readerPos,r.floor.passable);
                check(com.watabou.utils.PathFinder.distance[reader.pos]<Integer.MAX_VALUE,"reader not stranded beyond locked path");
                break;
            case "Retribution":
                check(seen.HP<seenHP&&unseen.HP==unseenHP&&partner.HP==partnerHP,"real personal visible damage");
                check(reader.buff(Blindness.class)!=null&&reader.buff(Weakness.class)!=null
                        &&partner.buff(Blindness.class)==null&&partner.buff(Weakness.class)==null,"personal self debuffs");
                check(r.party.combatStats().run(r.party.slotOf(reader)).dealt>readerDamage
                        &&r.party.combatStats().run(r.party.slotOf(partner)).dealt==partnerDamage,"actual caster damage attribution");
                break;
            case "MirrorImage":
                int count=0;
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:r.floor.mobs.toArray(new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob[0])){
                    if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage){
                        count++;
                        check(Actor.findById(mob.id())==mob&&((CoopParty.OwnedSummon)mob).summonOwner()==reader
                                &&r.floor.adjacent(reader.pos,mob.pos)&&mob.invisible>0,"native mirror registered with actual owner");
                        CoopWorldJournal.Frame readerFrame=r.driver.journal().snapshot(r.party.slotOf(reader));
                        boolean projected=false;
                        for(CoopWorldJournal.Entity entity:readerFrame.entities)
                            if(entity.id==mob.id()){
                                projected=true;
                                check(entity.summonOwnerSlot==r.party.slotOf(reader)&&!entity.hostile,"owned friendly mirror projection");
                            }
                        check(projected,"friendly invisible mirror visible to its owner");
                    }
                }
                check(count>0&&count<=2,"original mirror count");
                break;
            default: throw new AssertionError(type);
        }
        for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat rat:new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat[]{seen,unseen})if(rat.isAlive())rat.destroyWithoutRewards();
        Drowsy sleep=reader.buff(Drowsy.class);if(sleep!=null)sleep.detach();
        if(type.equals("Retribution")){Buff.detach(reader,Blindness.class);Buff.detach(reader,Weakness.class);}
        act(r,reader,Kind.READ_SCROLL,source,0,false);
        check(scroll.quantity()==1,"stale source rejected");
        System.out.printf("PASS slot=%d direct %s one native turn, actual personal effect, private and stale handles%n",r.party.slotOf(reader),type);
    }
    /** Real normal/rune/exotic/weapon transmutation using native action queue.
     * Fixture items are collected into generated hero inventories, never placed
     * directly into a replacement slot or manufactured by the client. */
    static void transmutation(CoopGeneratedRun r,Hero reader,Hero partner)throws Exception{
        ScrollOfTransmutation scroll=new ScrollOfTransmutation();
        scroll.identify(false);
        check(scroll.quantity(9).collect(reader.belongings.backpack),"physical transmutation scroll stack");
        scroll=reader.belongings.getItem(ScrollOfTransmutation.class);
        PotionOfHealing heal=new PotionOfHealing(),other=new PotionOfHealing();
        check(heal.quantity(2).collect(reader.belongings.backpack)&&other.quantity(2).collect(partner.belongings.backpack),"two actual owned potion stacks");
        heal=reader.belongings.getItem(PotionOfHealing.class);other=partner.belongings.getItem(PotionOfHealing.class);
        int before=heal.quantity(),otherBefore=other.quantity(),sourceBefore=scroll.quantity();
        int target=handle(r,reader,heal),source=handle(r,reader,scroll),foreign=handle(r,partner,other);
        boolean eligible=false;
        for(CoopWorldJournal.InventoryItem i:r.driver.journal().snapshot(r.party.slotOf(reader)).inventory)
            if(i.handle==target)eligible=i.transmutationTargetAllowed;
        check(eligible,"owned potion is eligible even if ordinary rune is not identified");
        act(r,reader,Kind.READ_TARGET_SCROLL,source,foreign,false);
        act(r,partner,Kind.READ_TARGET_SCROLL,source,target,false);
        check(scroll.quantity()==sourceBefore&&heal.quantity()==before&&other.quantity()==otherBefore,"foreign requests do not consume anything");
        transmute(r,reader,scroll,heal);
        check(scroll.quantity()==sourceBefore-1&&heal.quantity()==before-1&&other.quantity()==otherBefore,
                "one original potion converted, other seat unaffected");
        check(reader.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShielding.class)!=null
                &&partner.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShielding.class)==null,"native exotic potion result");
        act(r,reader,Kind.READ_TARGET_SCROLL,source,target,false);
        check(scroll.quantity()==sourceBefore-1,"stale source and target rejected");

        ScrollOfUpgrade upgrade=new ScrollOfUpgrade();
        check(upgrade.quantity(2).collect(reader.belongings.backpack),"limited native scroll stack");
        upgrade=reader.belongings.getItem(ScrollOfUpgrade.class);int quantity=upgrade.quantity();
        transmute(r,reader,scroll,upgrade);
        check(upgrade.quantity()==quantity-1&&reader.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfEnchantment.class)!=null,
                "one limited upgrade scroll converted, not duplicated");

        com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste ring=new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste();
        ring.level(3);ring.cursed=true;ring.cursedKnown=false;ring.levelKnown=false;
        check(ring.collect(reader.belongings.backpack),"native backpack ring");
        Set<Item> old=inventoryIdentity(reader);
        transmute(r,reader,scroll,ring);
        Item replacement=newItem(reader,old,com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring.class);
        check(replacement!=null&&replacement.getClass()!=ring.getClass()&&replacement.level()==ring.level()
                &&replacement.cursed==ring.cursed&&replacement.cursedKnown==ring.cursedKnown&&replacement.levelKnown==ring.levelKnown
                &&!reader.belongings.contains(ring),"native random ring preserves concealed level/curse");

        Shortsword sword=new Shortsword();
        sword.level(2);sword.cursed=true;sword.upgradeScrollUses=2;
        check(sword.collect(reader.belongings.backpack),"native backpack blade");
        old=inventoryIdentity(reader);
        transmute(r,reader,scroll,sword);
        replacement=newItem(reader,old,com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon.class);
        check(replacement instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon
                &&replacement.getClass()!=sword.getClass()
                &&((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon)replacement).tier==sword.tier
                &&replacement.level()==sword.level()&&replacement.upgradeScrollUses==2
                &&replacement.cursed&&!reader.belongings.contains(sword),"native blade tier/level/upgrade-use/curse preservation");

        com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingSpike missiles=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingSpike();
        missiles.level(1);missiles.quantity(3);
        check(missiles.collect(reader.belongings.backpack),"whole native missile set");
        old=inventoryIdentity(reader);int missileCount=missiles.quantity();
        transmute(r,reader,scroll,missiles);
        replacement=newItem(reader,old,com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon.class);
        check(replacement instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon
                &&replacement.getClass()!=missiles.getClass()&&replacement.quantity()>0&&replacement.quantity()<=missileCount
                &&!reader.belongings.contains(missiles),"native whole missile stack is conserved");

        com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost wand=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost();
        wand.level(2);wand.curCharges=1;wand.cursed=true;
        check(wand.collect(reader.belongings.backpack),"native charged backpack wand");
        old=inventoryIdentity(reader);
        transmute(r,reader,scroll,wand);
        replacement=newItem(reader,old,com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand.class);
        check(replacement instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand
                &&replacement.getClass()!=wand.getClass()&&replacement.level()==wand.level()
                &&((com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand)replacement).curCharges==1&&replacement.cursed
                &&!reader.belongings.contains(wand),"native wand charge/level/curse state and new owner collection");

        int left=scroll.quantity();
        check(left>=2,"same-stack fixture");
        transmute(r,reader,scroll,scroll);
        check(scroll.quantity()==left-2&&reader.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfUpTier.class)!=null,
                "same stack: exactly one read unit and one transformed unit");
        check(other.quantity()==otherBefore,"partner's original potion untouched throughout");
        for(int slot=0;slot<2;slot++)com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient.validateFrame(
                new com.badlogic.gdx.utils.JsonReader().parse(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(
                        r.driver.journal().snapshot(slot),true,r.party.inputs().lastSequence(slot))),slot);
        System.out.println("PASS native transmutation seat="+r.party.slotOf(reader)+" exact units, ownership, native random state, no missile duplication, same-stack and stale handles");
    }
    static Set<Item> inventoryIdentity(Hero reader){
        Set<Item> all=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for(Item item:reader.belongings)all.add(item);return all;
    }
    static Item newItem(Hero reader,Set<Item> before,Class<?> type){
        for(Item item:reader.belongings)if(type.isInstance(item)&&!before.contains(item))return item;
        return null;
    }
    static void transmute(CoopGeneratedRun r,Hero reader,ScrollOfTransmutation scroll,Item target){
        waitDue(r,reader);
        float start=Actor.absoluteTime()+reader.cooldown();
        act(r,reader,Kind.READ_TARGET_SCROLL,handle(r,reader,scroll),handle(r,reader,target),true);
        CoopWorldJournal.Entity hero=r.driver.journal().snapshot(r.party.slotOf(reader)).player(r.party.slotOf(reader));
        check(hero.recoveryKind==Kind.READ_TARGET_SCROLL&&Math.abs(hero.recoveryEnd-start-1)<.001f,"one native transmutation read turn");
    }

    static final class MirrorCheckpoint {
        static java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage> images(CoopGeneratedRun r,Hero owner){
            java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage> all=new java.util.ArrayList<>();
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:r.floor.mobs)
                if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage){
                    check(((CoopParty.OwnedSummon)mob).summonOwner()==owner&&Actor.findById(mob.id())==mob,"live saved actual owner");
                    all.add((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage)mob);
                }
            all.sort(java.util.Comparator.comparingInt(Actor::id));
            return all;
        }
        static String identity(CoopGeneratedRun r,Hero owner){
            StringBuilder id=new StringBuilder().append(owner.id()).append(':').append(r.party.heroes()[1-r.party.slotOf(owner)].id());
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage mob:images(r,owner))
                id.append(':').append(mob.id());
            return id.toString();
        }
        static void write(CoopGeneratedRun r,Hero owner,String file)throws Exception{
            ScrollOfMirrorImage source=new ScrollOfMirrorImage();
            source.identify(false);
            check(source.quantity(2).collect(owner.belongings.backpack),"real mirror scroll source");
            source=owner.belongings.getItem(ScrollOfMirrorImage.class);
            act(r,owner,Kind.READ_SCROLL,handle(r,owner,source),0,true);
            check(source.quantity()==1&&!images(r,owner).isEmpty(),"real native images and exact read unit");
            Files.write(Paths.get(file+".ids"),java.util.Collections.singletonList(identity(r,owner)),java.nio.charset.StandardCharsets.UTF_8);
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=
                        new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(file))){
                store.write(r.checkpoint());
            }
            System.out.println("PASS persisted native mirror actors and actual owner's read action");
        }
        static void read(int slot,String file)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=
                    new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(file));
                    CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                Hero owner=r.party.heroes()[slot];
                Hero partner=r.party.heroes()[1-slot];
                check(identity(r,owner).equals(Files.readAllLines(Paths.get(file+".ids"),java.nio.charset.StandardCharsets.UTF_8).get(0)),"same actor IDs in a fresh JVM");
                ScrollOfMirrorImage source=owner.belongings.getItem(ScrollOfMirrorImage.class);
                check(source!=null&&source.quantity()==1&&partner.belongings.getItem(ScrollOfMirrorImage.class)==null,"persisted exact personal inventory");
                java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage> copies=images(r,owner);
                check(!copies.isEmpty()&&copies.size()<=2,"native summon count restored");
                int cell=-1;
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage mob:copies){
                    for(int delta:com.watabou.utils.PathFinder.NEIGHBOURS8){
                        int at=mob.pos+delta;
                        if(r.floor.insideMap(at)&&r.floor.adjacent(mob.pos,at)&&r.floor.passable[at]&&!r.floor.pit[at]
                                &&Actor.findChar(at)==null&&r.floor.traps.get(at)==null&&r.floor.plants.get(at)==null){
                            cell=at;break;
                        }
                    }
                    if(cell>=0)break;
                }
                check(cell>=0,"actual generated neighboring enemy fixture cell");
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat rat=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat();
                rat.pos=cell;rat.state=rat.HUNTING;rat.HP=rat.HT=100;
                r.floor.mobs.add(rat);Actor.addDelayed(rat,100);
                r.party.refreshVision();
                long ownBefore=r.party.combatStats().run(slot).dealt,otherBefore=r.party.combatStats().run(1-slot).dealt;
                boolean mirrorAct=false;
                for(int i=0;i<500&&r.party.combatStats().run(slot).dealt==ownBefore;i++){
                    Actor due=r.driver.due();
                    if(due instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage)mirrorAct=true;
                    if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                        CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                    CoopTransitionSmoke.advance(r);
                }
                check(mirrorAct&&rat.HP<100&&r.party.combatStats().run(slot).dealt>ownBefore
                        &&r.party.combatStats().run(1-slot).dealt==otherBefore,"real native mirror attack credited only to restored owner");
                for(int i=0;i<2;i++)com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient.validateFrame(
                        new com.badlogic.gdx.utils.JsonReader().parse(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(
                                r.driver.journal().snapshot(i),true,r.party.inputs().lastSequence(i))),i);
                System.out.println("PASS fresh JVM mirror identity, physical unit, scheduled native combat and owner attribution seat="+slot);
            }
        }
    }

    private static void talent(CoopGeneratedRun r,Hero a,Hero b)throws Exception{
        Talent t=a.heroClass==HeroClass.WARRIOR?Talent.HEARTY_MEAL:Talent.EMPOWERING_MEAL;
        Talent foreign=a.heroClass==HeroClass.WARRIOR?Talent.EMPOWERING_MEAL:Talent.HEARTY_MEAL;
        int id=t.ordinal()+1,slot=r.party.slotOf(a);
        check(a.lvl==1&&a.talentPointsAvailable(1)==0,"native initial points");
        act(r,a,Kind.UPGRADE_TALENT,id,0,false);
        a.earnExp(a.maxExp(),null);
        check(a.lvl==2&&a.talentPointsAvailable(1)==1&&b.lvl==1,"independent native level points");
        act(r,a,Kind.UPGRADE_TALENT,foreign.ordinal()+1,0,false);
        act(r,a,Kind.UPGRADE_TALENT,Talent.BOSS_TALENT_SLOT_1.ordinal()+1,0,false);
        act(r,a,Kind.UPGRADE_TALENT,id,1,false);
        waitDue(r,a);
        float before=Actor.absoluteTime()+a.cooldown(),partner=Actor.absoluteTime()+b.cooldown();
        long partnerSpend=b.actionSpendCount();
        CoopWorldJournal.Frame immutable=r.driver.journal().snapshot(slot);
        act(r,a,Kind.UPGRADE_TALENT,id,0,true);
        check(a.rawTalentPoints(t)==1&&a.talentPointsAvailable(1)==0&&b.rawTalentPoints(t)==0,"only owner rank and budget");
        check(Math.abs(Actor.absoluteTime()+a.cooldown()-before)<.001f&&Math.abs(Actor.absoluteTime()+b.cooldown()-partner)<.001f
                &&b.actionSpendCount()==partnerSpend&&r.driver.recovery(slot)==null,"zero native time, no partner turn");
        check(immutable.talentPoints()[0]==1,"old checkpoint frame budget immutable");
        for(CoopWorldJournal.TalentView row:immutable.talents)if(row.id==id)check(row.rank==0,"old frame rank immutable");
        act(r,a,Kind.UPGRADE_TALENT,id,0,false);
        act(r,a,Kind.UPGRADE_TALENT,id,1,false);
        for(int seat=0;seat<2;seat++){
            CoopWorldJournal.Frame frame=r.driver.journal().snapshot(seat);
            boolean found=false;
            for(CoopWorldJournal.TalentView row:frame.talents)if(row.id==id){found=true;check(row.rank==1&&!row.upgradeAllowed,"owner rank projected");}
            check(found==(seat==slot),"no foreign talent projection");
            com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient.validateFrame(
                new com.badlogic.gdx.utils.JsonReader().parse(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.frame(frame,true,-1)),seat);
        }
        a.HP=Math.max(1,a.HT/4);b.HP=Math.max(1,b.HT/4);
        int hp=a.HP,mateHP=b.HP;
        com.shatteredpixel.shatteredpixeldungeon.items.food.Food ration=new com.shatteredpixel.shatteredpixeldungeon.items.food.Food();
        check(ration.collect(a.belongings.backpack),"native food");
        act(r,a,Kind.EAT_RATION,-1,0,true);
        if(t==Talent.HEARTY_MEAL)check(a.HP==hp+4&&b.HP==mateHP,"hearty meal native healing only owner");
        else check(a.buff(WandEmpower.class)!=null&&b.buff(WandEmpower.class)==null,"empowering meal native wand buff only owner");
        a.earnExp(a.maxExp(),null);a.earnExp(a.maxExp(),null);
        if(t==Talent.HEARTY_MEAL){
            waitDue(r,a);
            a.belongings.armor.levelKnown=false;a.belongings.armor.cursedKnown=false;
            b.belongings.armor.levelKnown=false;b.belongings.armor.cursedKnown=false;
            int armorTalent=Talent.VETERANS_INTUITION.ordinal()+1;
            act(r,a,Kind.UPGRADE_TALENT,armorTalent,0,true);
            act(r,a,Kind.UPGRADE_TALENT,armorTalent,1,true);
            check(a.belongings.armor.isIdentified()&&!b.belongings.armor.isIdentified(),"armor intuition identifies only owner");
            act(r,a,Kind.UPGRADE_TALENT,armorTalent,2,false);
        }else{
            act(r,a,Kind.UPGRADE_TALENT,id,1,true);
            act(r,a,Kind.UPGRADE_TALENT,id,2,false);
        }
        System.out.println("Native talent level/rank/time/ownership and food passed for seat "+slot);
    }

    private static void talentClass(CoopGeneratedRun r,Hero owner,Hero mate)throws Exception{
        Talent t;
        switch(owner.heroClass){
            case ROGUE:t=Talent.PROTECTIVE_SHADOWS;break;
            case HUNTRESS:t=Talent.FOLLOWUP_STRIKE;break;
            case DUELIST:t=Talent.STRENGTHENING_MEAL;break;
            case CLERIC:t=Talent.SATIATED_SPELLS;break;
            default:throw new AssertionError("native class fixture");
        }
        owner.earnExp(owner.maxExp(),null);
        waitDue(r,owner);
        float ownTime=Actor.absoluteTime()+owner.cooldown(),mateTime=Actor.absoluteTime()+mate.cooldown();
        act(r,owner,Kind.UPGRADE_TALENT,t.ordinal()+1,0,true);
        check(owner.rawTalentPoints(t)==1&&mate.rawTalentPoints(t)==0&&owner.talentPointsAvailable(1)==0,
                "actual class owner and points");
        check(Math.abs(Actor.absoluteTime()+owner.cooldown()-ownTime)<.001f&&Math.abs(Actor.absoluteTime()+mate.cooldown()-mateTime)<.001f,
                "zero native time for class upgrade");
        check(!r.party.canUpgradeCoopTalent(owner,t.ordinal()+1,1),"no excess points");
        if(owner.heroClass==HeroClass.HUNTRESS){
            while(owner.lvl<7)owner.earnExp(owner.maxExp(),null);
            act(r,owner,Kind.UPGRADE_TALENT,Talent.HEIGHTENED_SENSES.ordinal()+1,0,true);
            check(owner.rawTalentPoints(Talent.HEIGHTENED_SENSES)==1&&mate.rawTalentPoints(Talent.HEIGHTENED_SENSES)==0
                    &&owner.fieldOfView!=mate.fieldOfView&&owner.fieldOfView!=r.floor.heroFOV&&mate.fieldOfView!=r.floor.heroFOV,
                    "actual independent vision after heightened senses");
        }
        System.out.println("PASS native class talent "+owner.heroClass+" seat="+r.party.slotOf(owner));
    }
    private static void talentReload(int slot,String file)throws Exception{
        try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=
                    new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(file));
                CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
            Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            Talent t=a.heroClass==HeroClass.WARRIOR?Talent.HEARTY_MEAL:Talent.EMPOWERING_MEAL;
            check(a.rawTalentPoints(t)==1&&a.lvl==4&&b.lvl==1&&b.rawTalentPoints(t)==0
                    ||t==Talent.EMPOWERING_MEAL&&a.rawTalentPoints(t)==2&&a.lvl==4&&b.lvl==1&&b.rawTalentPoints(t)==0,
                    "fresh JVM native stored personal talent ranks");
            if(t==Talent.HEARTY_MEAL)check(a.rawTalentPoints(Talent.VETERANS_INTUITION)==2&&a.talentPointsAvailable(1)==0,"all warrior points persisted");
            else check(a.talentPointsAvailable(1)==1,"unspent mage point persisted");
            act(r,a,Kind.UPGRADE_TALENT,t.ordinal()+1,0,false);
            System.out.println("PASS fresh JVM native independent talent ranks and unspent point budget seat="+slot);
        }
    }

    public static void main(String[] args)throws Exception {
        int who=Integer.parseInt(args[0]);
        String op=args[1];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-consume-"),"0.3.2fix1",1006);
        if(op.equals("talent-read")){talentReload(who,args[2]);return;}
        if(op.equals("mirror-read")){MirrorCheckpoint.read(who,args[2]);return;}
        HeroClass first=op.equals("talent-class")?HeroClass.valueOf(args[2]):HeroClass.WARRIOR;
        HeroClass second=op.equals("talent-class")?HeroClass.valueOf(args[3]):HeroClass.MAGE;
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,first,second)){
            Hero a=r.party.heroes()[who],b=r.party.heroes()[1-who];
            CoopTransitionSmoke.clearThreats(r);
            if(op.equals("mirror-write"))MirrorCheckpoint.write(r,a,args[2]);
            else if(op.equals("splash-self")||op.equals("splash-mate"))friendlySplash(r,a,b,op.equals("splash-self"));
            else if(op.equals("throw"))throwPotion(r,a,b,Integer.parseInt(args[2]));
            else if(op.equals("transmutation"))transmutation(r,a,b);
            else if(op.equals("talent-class"))talentClass(r,a,b);
            else if(op.equals("talent")||op.equals("talent-write")){
                talent(r,a,b);
                if(op.equals("talent-write"))try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=
                        new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
            }
            else if(op.equals("scroll"))scroll(r,a,b);
            else if(op.equals("direct"))direct(r,a,b,args[2]);
            else pot(r,a,b,Integer.parseInt(op),args.length>2);
        }
    }
    /** Real regular bottle throw, single physical unit and actual native
     * diffusion/status timing. Same owner is restored across a fresh JVM. */
    public static final class OwnedPotionCloudSmoke {
        public static Class<? extends Potion> type(String kind){
            switch(kind){
                case "frost":return PotionOfFrost.class;
                case "paralysis":return PotionOfParalyticGas.class;
                case "vertigo":return PotionOfLevitation.class;
                default:throw new AssertionError(kind);
            }
        }
        public static int fixture(CoopGeneratedRun r,int seat,String kind)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            CoopTransitionSmoke.clearThreats(r);
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-3);CoopFirstShopSmoke.moveFixture(r,p,c+w);
            CoopWandAreaSmoke.rat(r,c,1000,1000);
            Buff.affect(h,BlobImmunity.class,100f); // controlled caster can keep scheduling tests
            // Environmentally shattered carried potions are a separate
            // unported path; here test only committed native throws.
            for(Item item:new java.util.ArrayList<Item>(p.belongings.backpack.items))
                if(item instanceof Potion)item.detachAll(p.belongings.backpack);
            Potion bottle=type(kind).getDeclaredConstructor().newInstance();
            bottle.identify(false);
            check(bottle.quantity(2).collect(h.belongings.backpack),"physical two bottles");
            r.party.refreshVision();
            return c;
        }
        private static Hero source(CoopGeneratedRun r,String kind,int cell){
            switch(kind){
                case "frost":
                    Freezing frost=(Freezing)r.floor.blobs.get(Freezing.class);
                    return frost==null?null:frost.provenOwnerAt(cell);
                case "paralysis":
                    ParalyticGas para=(ParalyticGas)r.floor.blobs.get(ParalyticGas.class);
                    return para==null?null:para.provenOwnerAt(cell);
                case "vertigo":
                    ConfusionGas conf=(ConfusionGas)r.floor.blobs.get(ConfusionGas.class);
                    return conf==null?null:conf.provenOwnerAt(cell);
                default:throw new AssertionError(kind);
            }
        }
        private static boolean affected(Char ch,String kind){
            switch(kind){
                case "frost":return ch.buff(Chill.class)!=null||ch.buff(Frost.class)!=null;
                case "paralysis":return ch.buff(Paralysis.class)!=null;
                case "vertigo":return ch.buff(Vertigo.class)!=null;
                default:throw new AssertionError(kind);
            }
        }
        private static void clear(Char ch,String kind){
            switch(kind){
                case "frost":Buff.detach(ch,Frost.class);Buff.detach(ch,Chill.class);break;
                case "paralysis":Buff.detach(ch,Paralysis.class);break;
                case "vertigo":Buff.detach(ch,Vertigo.class);break;
                default:throw new AssertionError(kind);
            }
        }
        private static void effects(CoopGeneratedRun r,int seat,String kind,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Char enemy=Actor.findChar(c);
            check(source(r,kind,c)==h,"fresh JVM original cloud owner");
            for(int n=0;n<160&&(source(r,kind,p.pos)!=h||!affected(enemy,kind));n++)CoopWandAreaSmoke.next(r);
            check(source(r,kind,p.pos)==h&&affected(enemy,kind)&&!affected(p,kind),
                    "native affected enemy, actual owner diffusion onto protected teammate");
            CoopWandAreaSmoke.allowFriendlyFire(r);
            for(int n=0;n<160&&!affected(p,kind);n++)CoopWandAreaSmoke.next(r);
            check(affected(p,kind)&&source(r,kind,p.pos)==h,"same persistent original cloud affects consented teammate");
            CoopWandAreaSmoke.disableFriendlyFire(r,p);
            clear(p,kind); // fixture clears the existing effect to detect reapplication
            float before=Actor.absoluteTime();
            for(int n=0;n<160&&Actor.absoluteTime()-before<1.1f;n++)CoopWandAreaSmoke.next(r);
            check(source(r,kind,p.pos)==h&&!affected(p,kind),
                    "native persistent cloud still exists, but no new teammate effect after one-vote revoke");
            check(Dungeon.hero==r.party.heroes()[0],"no global owner impersonation");
            System.out.println("PASS fresh JVM owned potion cloud native consent/revoke seat="+seat+" type="+kind);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[1],phase=args[2];
            java.nio.file.Path path=Paths.get(args[3]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-owned-potion-"),"0.3.2fix1",1006);
            if(phase.equals("read")||phase.equals("downed-read")){
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                    com.watabou.utils.Bundle state=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        effects(r,seat,kind,state.getInt("potionCloudCenter"));
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                int c=fixture(r,seat,kind);
                Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                Potion bottle=h.belongings.getItem(type(kind));
                int id=handle(r,h,bottle);
                act(r,p,Kind.THROW_POTION,id,c,false);
                act(r,h,Kind.THROW_POTION,id,p.pos,false);
                check(bottle.quantity()==2,"foreign/direct friendly throws consume nothing");
                waitDue(r,h);float now=Actor.absoluteTime()+h.cooldown(),peer=Actor.absoluteTime()+p.cooldown();
                act(r,h,Kind.THROW_POTION,id,c,true);
                check(bottle.quantity()==1&&source(r,kind,c)==h,"real consumed bottle and proven cloud owner");
                check(Math.abs(Actor.absoluteTime()+h.cooldown()-now-1f)<.001f
                        &&Math.abs(Actor.absoluteTime()+p.cooldown()-peer)<.001f,"actual throw's own one-turn recovery");
                com.watabou.utils.Bundle state=r.checkpoint();state.put("potionCloudCenter",c);
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(state);}
                System.out.println("PASS native regular potion throw one unit, owner and clock seat="+seat+" type="+kind);
            }
        }
    }

    /** Native cold actor, actual on-ground and carried bottles, re-entrant
     * original shatter callbacks, and actual restored actor provenance. */
    public static final class FrozenBottleSmoke {
        private static final class SelectorScope implements AutoCloseable {
            final java.lang.reflect.Field user,item,owner;
            final Object oldUser,oldItem,oldOwner;
            final Hero sentinel;final Item marker=new PotionOfHealing();
            SelectorScope(Hero h)throws Exception{
                sentinel=h;
                user=Item.class.getDeclaredField("curUser");
                item=Item.class.getDeclaredField("curItem");
                owner=Potion.class.getDeclaredField("coopEffectOwner");
                user.setAccessible(true);item.setAccessible(true);owner.setAccessible(true);
                oldUser=user.get(null);oldItem=item.get(null);oldOwner=owner.get(null);
                // Controlled stale selector context: prove the real native
                // environmental callback neither borrows it nor leaks into it.
                user.set(null,sentinel);owner.set(null,sentinel);item.set(null,marker);
            }
            void unchanged()throws Exception{
                check(user.get(null)==sentinel&&owner.get(null)==sentinel&&item.get(null)==marker,
                        "native shatter restores outer selector context");
            }
            @Override public void close()throws Exception{
                user.set(null,oldUser);item.set(null,oldItem);owner.set(null,oldOwner);
            }
        }
        public static int fixture(CoopGeneratedRun r,int seat,String kind)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            CoopTransitionSmoke.clearThreats(r);
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-3);CoopFirstShopSmoke.moveFixture(r,p,c+w);
            h.HT=h.HP=p.HT=p.HP=500;
            Buff.affect(h,BlobImmunity.class,100f);
            for(Item item:new java.util.ArrayList<Item>(p.belongings.backpack.items))
                if(item instanceof Potion||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat)
                    item.detachAll(p.belongings.backpack);
            if(kind.equals("owned")){
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief thief=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief();
                thief.HT=thief.HP=1000;thief.state=thief.PASSIVE;thief.pos=c;thief.item=new PotionOfParalyticGas();
                r.floor.mobs.add(thief);Actor.add(thief);
                r.floor.drop(new PotionOfFrost(),c+1);
                r.floor.drop(new PotionOfToxicGas(),c-1);
                Potion levitation=new PotionOfLevitation();levitation.identify(false);
                check(levitation.collect(p.belongings.backpack),"partner actual bottle");
                com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(p.pos,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER);
            }else{
                CoopWandAreaSmoke.rat(r,c,1000,1000);
                if(kind.equals("nested")){
                    r.floor.drop(new PotionOfToxicGas(),c+1);
                    Heap heap=r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfSnapFreeze(),c+1);
                    check(heap.peek() instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfSnapFreeze,
                            "nested original cold bottle first in physical heap");
                }else if(kind.equals("purity"))r.floor.drop(new PotionOfPurity(),c+1);
                else if(kind.equals("unknown"))r.floor.drop(new PotionOfToxicGas(),c+1);
                else throw new AssertionError(kind);
            }
            Potion frost=new PotionOfFrost();frost.identify(false);
            check(frost.quantity(2).collect(h.belongings.backpack),"actual frost throw stack");
            r.party.refreshVision();
            return c;
        }
        private static Freezing cold(CoopGeneratedRun r){return (Freezing)r.floor.blobs.get(Freezing.class);}
        private static void throwCold(CoopGeneratedRun r,Hero h,int c){
            Potion frost=h.belongings.getItem(PotionOfFrost.class);
            int before=frost.quantity();
            act(r,h,Kind.THROW_POTION,handle(r,h,frost),c,true);
            check(frost.quantity()==before-1&&cold(r)!=null&&cold(r).volume==90,"one actual frost bottle and native 9x10 ice");
        }
        private static void coldTick(CoopGeneratedRun r){
            Freezing ice=cold(r);
            for(int n=0;n<300;n++){
                if(r.driver.due()==ice){
                    CoopWandAreaSmoke.next(r);return;
                }
                CoopWandAreaSmoke.next(r);
            }
            throw new AssertionError("native cold actor was not due");
        }
        private static void exactVolume(Blob blob){
            int sum=0;for(int n:blob.cur)sum+=n;
            check(sum==blob.volume,"native blob buffer and volume agree "+sum+"/"+blob.volume);
        }
        private static void firstOwned(CoopGeneratedRun r,int seat,int c)throws Exception{
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief thief=
                    (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief)Actor.findChar(c);
            Freezing ice=cold(r);
            check(ice.volume==90&&ice.provenOwnerAt(c)==h,"restored native source frost actor before its tick");
            try(SelectorScope stale=new SelectorScope(p)){
                coldTick(r);stale.unchanged();
                check(r.floor.heaps.get(c+1)==null&&r.floor.heaps.get(c-1)==null,"actual two ground bottles frozen exactly once");
                check(ice.volume==171&&ice.cur[c+1]==19&&ice.cur[c+2]==10&&ice.provenOwnerAt(c+2)==h,
                        "actual same-class re-entrant 90 seed + old 81, new cell no extra tick: "+ice.volume);
                exactVolume(ice);
                ToxicGas toxic=(ToxicGas)r.floor.blobs.get(ToxicGas.class);
                check(toxic!=null&&toxic.volume==1000&&toxic.provenOwnerAt(c-1)==h,"actual ordinary ground toxic shatter owner, one bottle");
                for(int n=0;n<200&&thief.item!=null;n++)CoopWandAreaSmoke.next(r);
                stale.unchanged();exactVolume(ice);
                ParalyticGas para=(ParalyticGas)r.floor.blobs.get(ParalyticGas.class);
                check(thief.item==null&&thief.buff(Frost.class)!=null&&para!=null&&para.provenOwnerAt(c)==h,
                        "real native hostile Thief froze physical carried bottle with causal owner");
                check(p.belongings.getItem(PotionOfLevitation.class)!=null&&p.buff(Frost.class)==null
                        &&p.buff(Chill.class)==null,"default FF protects peer and peer's carried bottle");
                CoopWandAreaSmoke.allowFriendlyFire(r);
                for(int n=0;n<200&&p.belongings.getItem(PotionOfLevitation.class)!=null;n++)CoopWandAreaSmoke.next(r);
                stale.unchanged();exactVolume(ice);
                ConfusionGas confusion=(ConfusionGas)r.floor.blobs.get(ConfusionGas.class);
                check(p.belongings.getItem(PotionOfLevitation.class)==null&&p.buff(Frost.class)!=null
                        &&confusion!=null&&confusion.provenOwnerAt(p.pos)==h,"actual consented peer Frost consumes own bottle, secondary cloud causal source");
                CoopWandAreaSmoke.disableFriendlyFire(r,p);
                Buff.detach(p,Vertigo.class);
                float prior=Actor.absoluteTime();
                for(int n=0;n<200&&Actor.absoluteTime()-prior<2f;n++)CoopWandAreaSmoke.next(r);
                check(p.buff(Vertigo.class)==null&&confusion.provenOwnerAt(p.pos)==h,"secondary cloud honours later FF revoke");
                stale.unchanged();
            }
            check(Dungeon.hero==r.party.heroes()[0],"primary hero never impersonated");
            System.out.println("PASS fresh JVM actual frost actor nested same-class seed, ground bottle, Thief inventory, peer consent/revoke and scoped owner seat="+seat);
        }
        private static void boundary(CoopGeneratedRun r,int seat,String phase)throws Exception{
            int c=fixture(r,seat,phase);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            if(phase.equals("unknown")){
                // Controlled real environmental blob instead of a player
                // action: the normal scheduled native cold tick resolves it.
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(Blob.seed(c+1,10,Freezing.class));
            }else throwCold(r,h,c);
            try(SelectorScope stale=new SelectorScope(p)){
                coldTick(r);stale.unchanged();
                check(r.floor.heaps.get(c+1)==null,"physical ground source consumed");
                exactVolume(cold(r));
                if(phase.equals("purity")){
                    check(cold(r).volume==0,"actual re-entrant Purity clears old and new cold buffers");
                }else{
                    ToxicGas gas=(ToxicGas)r.floor.blobs.get(ToxicGas.class);
                    check(gas!=null&&gas.volume==1000,"one real ground toxic bottle despite nested snapshot, volume="+(gas==null?-1:gas.volume));
                    check(gas.provenOwnerAt(c+1)==(phase.equals("unknown")?null:h),
                            "exact proven/unknown environmental source, no stale selector");
                }
            }
            System.out.println("PASS native frozen bottle environmental boundary seat="+seat+" phase="+phase);
        }
        private static void assertProtectedBody(CoopGeneratedRun r,int seat,int paralysis){
            Hero p=r.party.heroes()[1-seat];
            check(r.party.life(1-seat)==CoopParty.Life.DOWNED&&!p.isAlive()&&Actor.findChar(p.pos)==p,
                    "native downed hero remains occupying original cell");
            check(p.belongings.getItem(PotionOfLevitation.class)!=null&&p.buff(Frost.class)==null
                    &&p.buff(Chill.class)==null&&p.buff(Roots.class)==null&&p.paralysed==paralysis,
                    "cold cannot control paused downed hero or shatter carried bottle");
        }
        private static void downedWrite(CoopGeneratedRun r,int seat,java.nio.file.Path path)throws Exception{
            int c=fixture(r,seat,"owned");
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob enemy=
                    (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)Actor.findChar(c);
            CoopWandAreaSmoke.allowFriendlyFire(r);
            Actor.addDelayed(new Actor(){
                {actPriority=VFX_PRIO;}
                @Override protected boolean act(){
                    p.damage(10000,enemy,DamageTag.PHYSICAL);Actor.remove(this);return true;
                }
            },0);
            for(int n=0;n<80&&r.party.life(1-seat)!=CoopParty.Life.DOWNED;n++)CoopWandAreaSmoke.next(r);
            check(r.party.life(1-seat)==CoopParty.Life.DOWNED,"native scheduled lethal damage enters downed state");
            int paralysis=p.paralysed;
            Potion retained=p.belongings.getItem(PotionOfLevitation.class);
            r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat(),p.pos);
            throwCold(r,h,c);coldTick(r);
            assertProtectedBody(r,seat,paralysis);
            check(r.floor.heaps.get(p.pos)!=null&&r.floor.heaps.get(p.pos).peek()
                    instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio,
                    "real cold actor still freezes ground meat next to protected body");
            // Explicit native instant cold and secondary Roots path; the
            // real physical item must be consumed even if a victim is downed.
            Potion snap=new com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfSnapFreeze();
            snap.identify(false);check(snap.collect(h.belongings.backpack),"actual native snap freeze bottle");
            act(r,h,Kind.THROW_POTION,handle(r,h,snap),c,true);
            check(h.belongings.getItem(snap.getClass())==null,"native SnapFreeze consumed");
            assertProtectedBody(r,seat,paralysis);
            check(p.belongings.getItem(PotionOfLevitation.class)==retained,"same physical protected carried bottle");
            // An unowned cold tick (rather than FF masking) must also
            // protect this body after actor graph restoration.
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(Blob.seed(p.pos,10,Freezing.class));
            check(cold(r).provenOwnerAt(p.pos)==null,"real unknown cold not attributed to survivor");
            com.watabou.utils.Bundle state=r.checkpoint();state.put("coldProtectedParalysis",paralysis);
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(state);}
            System.out.println("PASS actual lethal downed body native owned cold, SnapFreeze and unaffected ground seat="+seat);
        }
        private static void downedRead(CoopGeneratedRun r,int seat,int paralysis){
            Hero p=r.party.heroes()[1-seat];
            assertProtectedBody(r,seat,paralysis);
            check(cold(r).provenOwnerAt(p.pos)==null&&cold(r).cur[p.pos]>0,"restored native unowned cold");
            coldTick(r);
            assertProtectedBody(r,seat,paralysis);
            Buff.affect(p,Frost.class,Frost.DURATION);
            check(p.buff(Frost.class)==null,"legacy native direct Frost attachment rejected on downed body");
            assertProtectedBody(r,seat,paralysis);
            System.out.println("PASS fresh JVM actual unowned cold actor and legacy Frost protect downed body seat="+seat);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String phase=args[1];java.nio.file.Path path=Paths.get(args[2]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-frozen-bottles-"),"0.3.2fix1",1006);
            if(phase.equals("read")||phase.equals("downed-read")){
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                    com.watabou.utils.Bundle state=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        if(phase.equals("downed-read"))downedRead(r,seat,state.getInt("coldProtectedParalysis"));
                        else firstOwned(r,seat,state.getInt("frozenBottleCenter"));
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                if(phase.equals("write")){
                    int c=fixture(r,seat,"owned");Hero h=r.party.heroes()[seat];
                    throwCold(r,h,c);
                    com.watabou.utils.Bundle state=r.checkpoint();state.put("frozenBottleCenter",c);
                    try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(state);}
                    System.out.println("PASS actual regular frost attack checkpoint seat="+seat);
                }else if(phase.equals("downed-write"))downedWrite(r,seat,path);
                else boundary(r,seat,phase);
            }
        }
    }

    /** Real native known corrosive potion and scheduled gas, including a body
     * that remains in Actor.findChar after native lethal damage. */
    public static final class CorrosionProtectionSmoke {
        private static CorrosiveGas gas(CoopGeneratedRun r){return (CorrosiveGas)r.floor.blobs.get(CorrosiveGas.class);}
        private static void tick(CoopGeneratedRun r){
            CorrosiveGas gas=gas(r);
            for(int i=0;i<300;i++){
                if(r.driver.due()==gas){CoopWandAreaSmoke.next(r);return;}
                CoopWandAreaSmoke.next(r);
            }
            throw new AssertionError("native corrosion gas never due");
        }
        private static int total(CorrosiveGas gas){int sum=0;for(int n:gas.cur)sum+=n;return sum;}
        private static void downed(CoopGeneratedRun r,int seat){
            Hero p=r.party.heroes()[1-seat];
            check(r.party.life(1-seat)==CoopParty.Life.DOWNED&&!p.isAlive()&&Actor.findChar(p.pos)==p,
                    "actual native lethal body remains registered");
            check(p.buff(Corrosion.class)==null,"corrosive gas never inserts a new effect in paused downed body");
        }
        private static void write(CoopGeneratedRun r,int seat,java.nio.file.Path path)throws Exception{
            int c=FrozenBottleSmoke.fixture(r,seat,"owned");
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob enemy=
                    (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)Actor.findChar(c);
            Potion acidic=new com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCorrosiveGas();
            acidic.identify(false);check(acidic.collect(h.belongings.backpack),"actual known corrosive potion");
            int before=p.HP;
            act(r,h,Kind.THROW_POTION,handle(r,h,acidic),c,true);
            check(h.belongings.getItem(acidic.getClass())==null&&gas(r)!=null&&gas(r).volume==total(gas(r)),
                    "one actual native bottle consumed, original gas budget");
            tick(r);
            check(enemy.buff(Corrosion.class)!=null&&enemy.buff(Corrosion.class).responsibleChar(enemy)==h,
                    "actual hostile corrosion with correct causal owner");
            check(gas(r).cur[p.pos]>0&&gas(r).provenOwnerAt(p.pos)==h&&p.buff(Corrosion.class)==null&&p.HP==before,
                    "default FF protects peer in actual native gas");
            CoopWandAreaSmoke.allowFriendlyFire(r);tick(r);
            Corrosion consented=p.buff(Corrosion.class);
            check(consented!=null&&consented.responsibleChar(p)==h&&consented.nextTurnDamage().length>0,
                    "mutually consented actual corrosion effect and preview");
            CoopWandAreaSmoke.disableFriendlyFire(r,p);
            check(consented.nextTurnDamage().length==0,"revoked FF immediately hides harmful preview");
            int hp=p.HP;
            tick(r);check(p.HP==hp,"revoked consent protects from actual delayed native damage");
            // Remove the previous legitimate status as a controlled fixture,
            // so the new body protection can only pass if no fresh status is
            // applied after lethal damage (not if an old effect was hidden).
            Buff.detach(p,Corrosion.class);
            CoopWandAreaSmoke.allowFriendlyFire(r);
            Actor.addDelayed(new Actor(){
                {actPriority=VFX_PRIO;}
                @Override protected boolean act(){p.damage(10000,enemy,DamageTag.PHYSICAL);Actor.remove(this);return true;}
            },0);
            for(int n=0;n<80&&r.party.life(1-seat)!=CoopParty.Life.DOWNED;n++)CoopWandAreaSmoke.next(r);
            downed(r,seat);int volume=gas(r).volume;tick(r);downed(r,seat);
            check(gas(r).volume>0&&gas(r).volume!=volume&&gas(r).volume==total(gas(r))&&gas(r).cur[p.pos]>0,
                    "actual cloud evolves over downed body without applying corrosion");
            com.watabou.utils.Bundle state=r.checkpoint();state.put("corrosionCheckCell",p.pos);
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(state);}
            System.out.println("PASS actual dual-seat native corrosive potion, FF consent/revoke, lethal downed and continuing gas seat="+seat);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String phase=args[1];java.nio.file.Path path=Paths.get(args[2]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-corrosion-body-"),"0.3.2fix1",1006);
            if(phase.equals("write")){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){write(r,seat,path);}
            }else{
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                    com.watabou.utils.Bundle state=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        Hero p=r.party.heroes()[1-seat];
                        downed(r,seat);
                        check(p.pos==state.getInt("corrosionCheckCell")&&gas(r).cur[p.pos]>0
                                &&r.party.friendlyFire()&&gas(r).provenOwnerAt(p.pos)==r.party.heroes()[seat]
                                &&gas(r).volume==total(gas(r)),"real restored environmental gas and downed body");
                        tick(r);downed(r,seat);
                        check(gas(r).volume==total(gas(r))&&gas(r).cur[p.pos]>0,"native gas still evolves after fresh JVM restore");
                        System.out.println("PASS fresh JVM restored native corrosive gas does not attach to downed body seat="+seat);
                    }
                }
            }
        }
    }

    /** This is a controlled test on the native unsupported Tower branch, not
     * a cooperative transition or admission path. The original boss and its
     * own phase token must activate original WarCommander protection. The
     * headless-unsafe GUI/deployment Host is isolated in this fixture. */
    public static final class ColdWarProtectionSmoke {
        public static void main(String[] args)throws Exception{
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-war-cold-"),"0.3.2fix1",1006);
            com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.selectedClass=HeroClass.WARRIOR;
            Dungeon.seed=123456789L;Dungeon.daily=Dungeon.dailyReplay=false;Dungeon.customSeedText="";
            Dungeon.init();com.watabou.utils.Random.initCoopBase();
            Dungeon.challenges|=Challenges.TEST_MODE;
            Dungeon.branch=com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel.BRANCH;
            Dungeon.depth=1;
            int target=Dungeon.scheduleTowerBossOverride(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossGenerator.WAR_KNIGHT_ID);
            check(target>0,"native test mode can select actual War Knight floor");
            Dungeon.depth=target;
            Hero companion=new Hero();companion.enableIndependentQuickSlots();companion.live();
            HeroRandomizer.setupNewRun(companion,HeroClass.WARRIOR);HeroClass.WARRIOR.initHero(companion);
            com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=Dungeon.newLevel();
            check(floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel,"actual generated Tower boss floor");
            com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower=
                    (com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel)floor;
            Dungeon.installCoopInitialLevel(tower);
            Hero primary=Dungeon.hero;int spawn=-1;
            for(int offset:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int cell=primary.pos+offset;
                if(tower.insideMap(cell)&&tower.passable[cell]&&!tower.pit[cell]
                        &&tower.traps.get(cell)==null&&Actor.findChar(cell)==null){spawn=cell;break;}
            }
            check(spawn>=0,"real entrance companion fixture cell");
            companion.viewDistance=tower.viewDistance;
            try(CoopParty party=CoopParty.attach(tower,primary,companion,spawn)){
                int arena=-1;
                for(int cell=0;cell<tower.length();cell++)
                    if(tower.isBossArenaCell(cell)&&tower.insideMap(cell)&&tower.passable[cell]
                            &&tower.traps.get(cell)==null&&Actor.findChar(cell)==null){arena=cell;break;}
                check(arena>=0,"actual open War arena cell");
                // The full native Tower entry is deliberately NOT admitted:
                // its real seal path dispatches GUI callbacks on Gdx.app,
                // which is absent in a headless authority. Isolate its actual
                // controller/lease/marker semantics with a fixture Host,
                // using the generated floor, native boss and safe cells.
                // No production phase, marker or token is forged.
                int bossCell=-1;
                for(int cell=arena+1;cell<tower.length();cell++)
                    if(tower.isBossArenaCell(cell)&&tower.insideMap(cell)&&tower.passable[cell]
                            &&tower.traps.get(cell)==null&&Actor.findChar(cell)==null){bossCell=cell;break;}
                check(bossCell>=0,"actual native boss fixture cell");
                final int heroSeat=arena,bossSeat=bossCell;
                final com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarKnight boss=
                        new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarKnight();
                boss.pos=bossSeat;tower.mobs.add(boss);Actor.add(boss);
                final com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController battle=
                        new com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController();
                check(battle.bind(new com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController.Host(){
                    @Override public int ownerId(){return boss.id();}
                    @Override public com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarKnight owner(){return boss;}
                    @Override public String encounterToken(){return battle.encounterToken();}
                    @Override public com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel level(){return tower;}
                    @Override public com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController.Preparation preflight(
                            com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel f,
                            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarKnight owner){
                        check(f==tower&&owner==boss,"native controller preflight identities");
                        return new com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController.Preparation(heroSeat,bossSeat);
                    }
                    @Override public void enterPreparation(com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController b){
                        check(b==battle&&b.liveOwner()==boss,"live original owner in native phase transition");
                        check(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.install(primary,b)!=null
                                &&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.placeAtSavedSeats(primary,b),
                                "native commander marker and magic lease installed through actual transition");
                    }
                    @Override public void enterCommand(com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController b){throw new AssertionError("fixture outside phase");}
                    @Override public int survivorClassMask(com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController b){throw new AssertionError("fixture outside phase");}
                    @Override public void returnLoans(com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController b){throw new AssertionError("fixture outside phase");}
                    @Override public void removeCommandUnits(com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController b){throw new AssertionError("fixture outside phase");}
                    @Override public void releaseHeroRestrictions(com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController b){throw new AssertionError("fixture outside phase");}
                    @Override public void enterDuel(com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController b){throw new AssertionError("fixture outside phase");}
                    @Override public void clearOwnedState(com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController b,
                            com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController.ExitReason why){throw new AssertionError("fixture outside phase");}
                    @Override public void cancelCallbacks(com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController b){throw new AssertionError("fixture outside phase");}
                    @Override public void removeOwnedUnits(com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController b){throw new AssertionError("fixture outside phase");}
                }),"actual controller bound to live native boss");
                CorrosiveGas beforeGas=Blob.seed(primary.pos,50,CorrosiveGas.class).setStrength(2);
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(beforeGas);
                beforeGas.act();
                Corrosion beforeLease=primary.buff(Corrosion.class);
                check(beforeLease!=null&&beforeLease.nextTurnDamage().length>0,"real unowned preexisting corrosion before native War protection");
                check(battle.prepare(tower,boss)&&battle.begin()
                        &&battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.PREPARATION
                        &&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(primary)==battle,
                        "actual War controller starts preparation and resolves original protection");
                check(battle.liveOwner()==boss&&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(boss)
                        &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(companion),
                        "actual phase-specific commander and boss protection, not a global or peer lock");
                check(beforeLease.nextTurnDamage().length==0,"existing corrosion preview respects live native War protection");
                int beforeProtectedDamage=primary.HP;beforeLease.act();
                check(primary.HP==beforeProtectedDamage,"existing native corrosion damage respects live protection");
                Buff.detach(primary,Corrosion.class);
                beforeGas.fullyClear();
                int hp=primary.HP,cell=primary.pos,paralysis=primary.paralysed;
                primary.damage(100,boss,DamageTag.PHYSICAL);
                check(primary.HP==hp,"original commander native damage gate");
                int adjacent=-1;
                for(int offset:com.watabou.utils.PathFinder.NEIGHBOURS8){
                    int near=cell+offset;
                    if(tower.insideMap(near)&&tower.passable[near]&&Actor.findChar(near)==null){adjacent=near;break;}
                }
                check(adjacent>=0,"original seat has legal neighboring cell");
                primary.move(adjacent,false);check(primary.pos==cell,"original commander native movement gate");
                for(Item item:new java.util.ArrayList<Item>(primary.belongings.backpack.items))
                    if(item instanceof Potion)item.detachAll(primary.belongings.backpack);
                Potion bottle=new PotionOfLevitation();bottle.identify(false);check(bottle.collect(primary.belongings.backpack),"actual protected bottle");
                tower.drop(new com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat(),cell);
                Freezing.affect(cell,null);Freezing.freeze(cell,null);Buff.affect(primary,Frost.class,Frost.DURATION);
                check(primary.buff(Frost.class)==null&&primary.buff(Chill.class)==null
                        &&primary.paralysed==paralysis&&primary.belongings.getItem(PotionOfLevitation.class)==bottle,
                        "unowned native instant/periodic/legacy cold respects actual War protection and inventory");
                check(tower.heaps.get(cell)!=null&&tower.heaps.get(cell).peek() instanceof
                        com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio,"native ground effect proceeds despite protected body");
                Freezing.affect(boss.pos,null);Freezing.freeze(boss.pos,null);
                check(boss.buff(Frost.class)==null&&boss.buff(Chill.class)==null,"actual War Knight native cold immunity");
                CorrosiveGas acid=Blob.seed(primary.pos,50,CorrosiveGas.class).setStrength(2);
                Blob.seed(companion.pos,50,CorrosiveGas.class).setStrength(2);
                int acidBudget=acid.volume;
                acid.act();
                check(acid.volume>0&&acid.volume!=acidBudget&&acid.cur[primary.pos]>0
                        &&acid.cur[companion.pos]>0,"actual unowned original corrosion diffusion across both bodies");
                check(primary.buff(Corrosion.class)==null&&primary.HP==hp
                        &&companion.buff(Corrosion.class)!=null,
                        "native live War gate blocks new corrosion but not unprotected peer");
                Freezing.affect(companion.pos,null);
                check(companion.buff(Frost.class)!=null,"actual unprotected companion still receives original cold");
                check(Dungeon.hero==party.heroes()[0],"primary remains original identity");
                check(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.release(primary,battle),"native marker lease releases");
                System.out.println("PASS actual original War controller preparation damage/move/cold/corrosion guards, preexisting preview, unprotected companion and terrain (generated Tower floor, controlled Host only)");
            }finally{Actor.clear();Dungeon.hero=null;Dungeon.level=null;}
        }
    }

    /** Full original host path; branch remains unavailable in production. */
    public static final class NativeWarEntrySmoke {
        public static void main(String[] args)throws Exception{
            String mode=args[0];java.nio.file.Path path=Paths.get(args[1]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-war-entry-"),"0.3.2fix1",1006);
            if(mode.equals("read")){restoreAndFinish(path);return;}
            if(mode.equals("solo")){soloLoanRegression();return;}
            if(mode.equals("escrow-read")){restorePrivateEscrow(path);return;}
            if(mode.equals("reward-active-read")){restoreActiveReward(path);return;}
            if(mode.equals("reward-last-read")){restorePendingLastStand(path);return;}
            if(mode.equals("reward-native-mobs")){restorePendingLastStand(path,Integer.parseInt(args[2]));return;}
            if(mode.equals("reward-native-mobs-read")){restoreNativeDread(path,Integer.parseInt(args[2]));return;}
            boolean escrow=mode.equals("escrow-write");
            boolean reward=mode.equals("reward-win")||mode.equals("reward-loss")||mode.equals("reward-active-write");
            boolean exit=mode.equals("exit");
            boolean burnProtection=mode.equals("burn-protection");
            com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.selectedClass=HeroClass.WARRIOR;
            Dungeon.seed=exit?987654321L:123456789L;Dungeon.daily=Dungeon.dailyReplay=false;Dungeon.customSeedText="";
            Dungeon.init();com.watabou.utils.Random.initCoopBase();
            Dungeon.challenges|=Challenges.TEST_MODE;
            Dungeon.branch=com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel.BRANCH;
            Dungeon.depth=1;
            int target=Dungeon.scheduleTowerBossOverride(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossGenerator.WAR_KNIGHT_ID);
            check(target>0,"native test mode can select actual War Knight floor");
            Dungeon.depth=target;
            Hero companion=new Hero();companion.enableIndependentQuickSlots();companion.live();
            HeroRandomizer.setupNewRun(companion,HeroClass.WARRIOR);HeroClass.WARRIOR.initHero(companion);
            com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=Dungeon.newLevel();
            check(floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel,"actual generated Tower boss floor");
            com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower=
                    (com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel)floor;
            Dungeon.installCoopInitialLevel(tower);
            Hero primary=Dungeon.hero;int spawn=-1;
            for(int offset:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int cell=primary.pos+offset;
                if(tower.insideMap(cell)&&tower.passable[cell]&&!tower.pit[cell]
                        &&tower.traps.get(cell)==null&&Actor.findChar(cell)==null){spawn=cell;break;}
            }
            check(spawn>=0,"real entrance companion fixture cell");
            companion.viewDistance=tower.viewDistance;
            try(CoopParty party=CoopParty.attach(tower,primary,companion,spawn)){
                Wand[] rewardWands=reward?new Wand[2]:null;
                Artifact[] rewardArtifacts=reward?new Artifact[2]:null;
                if(reward)for(int seat=0;seat<2;seat++){
                    Hero h=party.heroes()[seat];
                    Wand wand=new WandOfMagicMissile();wand.identify(false);wand.cursed=false;wand.cursedKnown=true;
                    wand.curCharges=wand.maxCharges;wand.partialCharge=.375f;
                    check(wand.collect(h.belongings.backpack),"native reward owner wand fixture");
                    rewardWands[seat]=wand;
                    Artifact artifact=new TimekeepersHourglass();artifact.identify(false);artifact.cursed=false;
                    check(h.belongings.artifact==null,"controlled original artifact equipment slot");
                    // Controlled equipment fixture only; the War charge clear/refill is the actual native action.
                    h.belongings.artifact=artifact;artifact.activate(h);artifact.fillBattleCharge();
                    check(artifact.getArtifactCharge()==5f,"native initial worn artifact charge");
                    rewardArtifacts[seat]=artifact;
                    Buff.affectUnadjusted(h,Recharging.class,80f);
                }
                if(!exit){
                    Buff.affect(primary,MagicImmune.class,100f);
                    Buff.affect(companion,MagicImmune.class,130f);
                }
                int arena=-1;
                for(int cell=0;cell<tower.length();cell++)
                    if(tower.isBossArenaCell(cell)&&tower.insideMap(cell)&&tower.passable[cell]
                            &&tower.traps.get(cell)==null&&Actor.findChar(cell)==null){arena=cell;break;}
                check(arena>=0,"actual open War arena cell");

                // Controlled position only, then the full original occupancy
                // path invokes actual encounter, seal, host and army deployment.
                int originalCompanion=companion.pos;
                Burning[] priorBurn=null;Item[] burnable=null;
                if(burnProtection){
                    priorBurn=new Burning[2];burnable=new Item[2];
                    for(int seat=0;seat<2;seat++){
                        Hero h=party.heroes()[seat];h.HP=h.HT;
                        for(Item item:new java.util.ArrayList<Item>(h.belongings.backpack.items))
                            if(!item.unique&&(item instanceof Scroll||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat
                                    ||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio))item.detachAll(h.belongings.backpack);
                        burnable[seat]=new ScrollOfIdentify().quantity(2);
                        check(burnable[seat].collect(h.belongings.backpack),"real original burnable private item");
                        Burning fire=Buff.affect(h,Burning.class);fire.reignite(h,8f);
                        // Controlled prior burn age, forcing the next
                        // actual original inventory RNG to be certain.
                        // No branch of Burning.act is replaced.
                        java.lang.reflect.Field age=Burning.class.getDeclaredField("burnIncrement");age.setAccessible(true);age.setInt(fire,6);
                        check(h.buff(Burning.class)==fire&&fire.nextTurnDamage().length>0
                                &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(h),
                                "genuine native burning before commander protection");
                        priorBurn[seat]=fire;
                    }
                }
                primary.pos=arena;tower.occupyCell(primary);
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController battle=
                        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(primary);
                check(battle!=null&&battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.PREPARATION,
                        "real native War entry must complete preparation");
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarKnight boss=battle.liveOwner();
                check(boss!=null&&Actor.findById(boss.id())==boss&&tower.mobs.contains(boss)
                        &&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(boss),
                        "real original War boss registered and protected");
                check(tower.locked&&primary.pos==battle.spectatorCells()[0]
                        &&boss.pos==battle.spectatorCells()[1],"original seal and real spectator placement");
                check(primary.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarSituation.class)!=null,
                        "actual original War class status installed by host");
                check(companion.pos!=originalCompanion&&tower.isBossArenaCell(companion.pos)
                        &&companion.pos==battle.companionSeat()&&battle.companionId()==companion.id()
                        &&battle.spectatorCells().length==2,"real separately saved companion spectator, original seat pair retained");
                protectedBoth(party,battle);
                if(mode.equals("replica-protection")){
                    TowerPrismaticSourceSmoke.warProtect(party,battle);return;
                }
                if(mode.equals("fist-protection")){
                    TowerMechanicalFistSmoke.warProtect(party,battle);return;
                }
                if(mode.equals("chain-protection")){
                    TowerChainShadowThiefSmoke.warProtect(party,battle);return;
                }
                if(mode.equals("crocodile-protection")){
                    TowerCrocodileSmoke.warProtect(party,battle);return;
                }
                if(mode.equals("tapir-protection")){
                    TowerTapirSmoke.warProtect(party,battle);return;
                }
                if(mode.equals("spinner-protection")){
                    TowerRuneSpinnerSmoke.warProtect(party,battle);return;
                }
                if(mode.equals("spinner-curse-protection")){
                    TowerRuneCurseSmoke.warProtect(party,battle);return;
                }
                if(burnProtection){
                    verifyProtectedBurning(party,battle,priorBurn,burnable);return;
                }
                check(battle.spectatorCells()[1]-battle.spectatorCells()[0]==6
                        &&tower.distance(primary.pos,companion.pos)<=2,"original native hero/Boss seat distance and nearby companion");
                if(reward){exerciseNativeRewards(party,tower,battle,rewardWands,rewardArtifacts,
                        !mode.equals("reward-loss"),mode.equals("reward-active-write")?path:null);return;}
                WarEquipmentLoans loans=battle.loans();
                long[] loanIds=exerciseLoans(party,battle);
                long[] rangedIds=exerciseRangedLoans(party,battle);
                if(escrow){exercisePrivateEscrow(path,party,tower,battle,loanIds,rangedIds);return;}
                if(exit){
                    Item[] held={loans.loan(loanIds[0]).item(),loans.loan(loanIds[1]).item()};
                    Item wand=loans.loan(rangedIds[0]).item();
                    tower.onBeforeLevelLeave();
                    check(battle.cleanupComplete(),"real native floor exit retires command battle");
                    for(int seat=0;seat<2;seat++){
                        check(loans.loan(loanIds[seat]).state()==WarEquipmentLoans.State.RETURNED
                                &&party.ownerOf(held[seat])==party.heroes()[seat],"native floor exit returns physical loan to original seat "+seat);
                    }
                    verifyRangedReturned(party,loans,rangedIds,wand);
                    released(party,false);
                    System.out.println("PASS real independently regenerated Tower entry and original floor exit clear both companion/commander leases seed="+Dungeon.seed);
                    return;
                }
                java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.PrimordialHero> army=new java.util.ArrayList<>();
                java.util.Set<HeroClass> roles=new java.util.HashSet<>();
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:tower.mobs){
                    check(Actor.findById(mob.id())==mob,"every real entry mob registered");
                    if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.PrimordialHero){
                        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.PrimordialHero unit=
                                (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.PrimordialHero)mob;
                        check(battle.controls(unit),"actual initial native unit has current token");
                        int expected=unit.heroClass()==HeroClass.WARRIOR?primary.pos+3:
                                unit.heroClass()==HeroClass.MAGE?primary.pos-3-3*tower.width():
                                unit.heroClass()==HeroClass.ROGUE?primary.pos-3:primary.pos-3+3*tower.width();
                        check(unit.pos==expected,"exact original four-role formation unchanged "+unit.heroClass());
                        army.add(unit);roles.add(unit.heroClass());
                    }
                }
                check(army.size()==4&&roles.contains(HeroClass.WARRIOR)&&roles.contains(HeroClass.MAGE)
                        &&roles.contains(HeroClass.ROGUE)&&roles.contains(HeroClass.HUNTRESS),"actual full native 4 primordial army");
                int hp=primary.HP,peerHp=companion.HP,oldBossHp=boss.HP,cell=primary.pos,peerCell=companion.pos;
                primary.damage(100,boss,DamageTag.PHYSICAL);companion.damage(100,boss,DamageTag.PHYSICAL);
                boss.damage(100,primary,DamageTag.PHYSICAL);
                check(primary.HP==hp&&companion.HP==peerHp&&boss.HP==oldBossHp,"both actual native commanders and boss protected in preparation");
                int move=-1;for(int offset:com.watabou.utils.PathFinder.NEIGHBOURS8){
                    int near=cell+offset;if(tower.insideMap(near)&&tower.passable[near]&&Actor.findChar(near)==null){move=near;break;}
                }
                check(move>=0,"legal nearby arena cell");primary.move(move,false);check(primary.pos==cell,"actual chief cannot move out of seat");
                int peerMove=-1;for(int offset:com.watabou.utils.PathFinder.NEIGHBOURS8){
                    int near=peerCell+offset;if(tower.insideMap(near)&&tower.passable[near]&&Actor.findChar(near)==null){peerMove=near;break;}
                }
                check(peerMove>=0,"companion legal adjacent cell");
                companion.move(peerMove,false);check(companion.pos==peerCell,"actual second chief cannot leave spectator seat");
                Freezing.affect(peerCell,null);Freezing.freeze(peerCell,null);
                check(companion.buff(Frost.class)==null&&companion.buff(Chill.class)==null,
                        "companion War marker uses original native cold protection");
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.PrimordialHero commander=army.get(0);
                float timeBefore=Actor.absoluteTime();
                check(battle.issueOrder(companion,commander.id(),com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.OrderKind.HOLD,
                        commander.pos,-1)&&commander.orderKind()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.OrderKind.HOLD
                        &&Actor.absoluteTime()==timeBefore,"actual original native zero-time command on deployed unit");
                check(!battle.issueOrder(primary,primary.id(),com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.OrderKind.HOLD,
                        primary.pos,-1),"original authority rejects non-unit command");
                check(!battle.startWave(),"unscoped coop start rejected");
                check(battle.startWave(companion)&&battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.COMMAND
                        &&battle.waveIndex()==1&&battle.livingShadowCount()>0,"actual original native first wave published");
                int eyes=0;com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarEye eye=null;
                java.util.Set<Integer> occupied=new java.util.HashSet<>();
                occupied.add(primary.pos);occupied.add(companion.pos);
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:tower.mobs){
                    check(Actor.findById(mob.id())==mob&&occupied.add(mob.pos),"every actual first wave unit registered without overlap");
                    if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarEye){eyes++;eye=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarEye)mob;}
                }
                check(eyes==1&&eye.reflectedShadowCount()==battle.livingShadowCount()
                        &&eye.pos==boss.pos+5,"actual core and original eye offset/real living shadows");
                protectedBoth(party,battle);
                check(!primary.attack(eye,1f,0f,1f,DamageTag.PHYSICAL)
                        &&!companion.attack(eye,1f,0f,1f,DamageTag.PHYSICAL),
                        "both commanders rejected by original native direct attack gate");
                CoopFloorDriver driver=new CoopFloorDriver(party);
                long sequence=0;float start=Actor.absoluteTime();
                boolean primaryWait=false,peerWait=false,armyAct=false;
                for(int n=0;n<1400&&battle.elapsedWorldTime()<3f;n++){
                    Actor due=driver.due();
                    check(due!=null,"actual first wave scheduler remains live");
                    if(due instanceof Hero&&driver.recovery(party.slotOf((Hero)due))==null){
                        int slot=party.slotOf((Hero)due);
                        check(party.inputs().submit(slot,++sequence,party.inputs().epoch(),Kind.WAIT,-1),"legitimate original wait input");
                        if(slot==0)primaryWait=true;else peerWait=true;
                    }
                    if(due instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.PrimordialHero)armyAct=true;
                    CoopFloorDriver.Result result=driver.advanceOne();
                    check(result==CoopFloorDriver.Result.ADVANCED,"real native first wave actor commit "+result+" due="+due.getClass().getSimpleName());
                }
                check(primaryWait&&peerWait&&armyAct&&Actor.absoluteTime()-start>=3f&&battle.elapsedWorldTime()>=3f,
                        "real command clock advances through both player WAITs and native deployed army actors");
                check(primary.pos==cell&&primary.HP==hp&&companion.pos==peerCell&&companion.HP==peerHp&&boss.HP==oldBossHp,
                        "both native commanders/boss remain protected while first wave acts");
                protectedBoth(party,battle);
                // Controlled diagnostic receipt for this not-yet-admitted
                // branch, using the exact native game/floor/party/scheduler
                // serializers without relaxing CoopGeneratedRun's gate.
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=
                        new java.util.HashMap<>();visited.put(Dungeon.depth,tower);
                long rng=com.watabou.utils.Random.coopBaseState();
                com.watabou.utils.Bundle save=new com.watabou.utils.Bundle();
                save.put("game",Dungeon.coopGameBundle());save.put("companion",companion);save.put("floor",tower);
                save.put("party",party.checkpoint(visited));save.put("driver",driver.checkpoint());
                save.put("schedule",Actor.coopSchedule());save.put("rng",rng);
                save.put("hp",new int[]{primary.HP,companion.HP});
                for(int seat=0;seat<2;seat++){
                    check(loans.loan(loanIds[seat]).state()==WarEquipmentLoans.State.HELD,"actual physical loan remains in battle custody before save "+seat);
                    save.put("warLoan"+seat,loanIds[seat]);
                }
                for(int i=0;i<2;i++){
                    check(loans.loan(rangedIds[i]).state()==WarEquipmentLoans.State.HELD,"real ranged equipment still held before checkpoint "+i);
                    save.put("warRanged"+i,rangedIds[i]);
                }
                verifyRangedHeld(party,loans,rangedIds);
                save.put("nativeWarSeat",peerCell);save.put("nativeWarOwner",boss.id());save.put("nativeWarToken",battle.encounterToken());
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                    store.write(save);
                }
                check(Dungeon.hero==party.heroes()[0],"original primary identity never impersonated");
                System.out.println("PASS actual original generated Tower entry, separately seated protected companion, unchanged native army/eye, real dual WAIT scheduler and native bundle checkpoint");
            }finally{Actor.clear();Dungeon.hero=null;Dungeon.level=null;}
        }
        private static long[] exerciseLoans(CoopParty party,WarBattleController battle){
            Hero a=party.heroes()[0],b=party.heroes()[1];WarEquipmentLoans book=battle.loans();
            check(battle.canCommand(a)&&battle.canCommand(b)&&!battle.canCommand(new Hero()),"two real authenticated commanders, foreign unregistered Hero rejected");
            PrimordialHero unit=null;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:Dungeon.level.mobs)
                if(mob instanceof PrimordialHero&&((PrimordialHero)mob).heroClass()==HeroClass.WARRIOR)unit=(PrimordialHero)mob;
            check(unit!=null&&battle.controls(unit),"actual native warrior loan carrier");
            float before=Actor.absoluteTime();
            check(!battle.issueOrder(unit.id(),OrderKind.HOLD,unit.pos,-1)
                    &&!battle.issueOrder(new Hero(),unit.id(),OrderKind.HOLD,unit.pos,-1)
                    &&!battle.issueOrder(a,unit.id(),OrderKind.ATTACK,b.pos,b.id())
                    &&!battle.issueOrder(b,unit.id(),OrderKind.HOLD,a.pos,a.id()),"unscoped, nonexistent and spectator command rejected");
            check(battle.issueOrder(a,unit.id(),OrderKind.HOLD,unit.pos,-1)
                    &&battle.issueOrder(b,unit.id(),OrderKind.WANDER,-1,-1)
                    &&Actor.absoluteTime()==before,"actual same native unit accepts orders from both seats at zero time");
            check(!unit.interact(b)&&b.pos==battle.companionSeat(),"co-op companion interaction never swaps or opens headless solo command window");

            Item weapon=new Shortsword(),armor=new LeatherArmor();
            weapon.level(4);armor.level(3);
            for(Item item:new Item[]{weapon,armor}){item.identify(false);item.cursed=false;item.cursedKnown=true;}
            check(weapon.collect(a.belongings.backpack)&&armor.collect(b.belongings.backpack),"real distinct physical loan fixture items");
            check(!book.canPrepare(unit.id())&&book.canConfigure(a,unit.id())&&book.canConfigure(b,unit.id())
                    &&book.rejection(unit.id(),WarEquipmentLoans.Slot.WEAPON,weapon,1)==WarEquipmentLoans.Rejection.OWNERSHIP
                    &&book.rejection(b,unit.id(),WarEquipmentLoans.Slot.WEAPON,weapon,1)==WarEquipmentLoans.Rejection.OWNERSHIP
                    &&book.rejection(a,unit.id(),WarEquipmentLoans.Slot.ARMOR,armor,1)==WarEquipmentLoans.Rejection.OWNERSHIP
                    &&party.ownerOf(weapon)==a&&party.ownerOf(armor)==b,"actual owner/implicit and crossed-bag checks reject before detach");
            long x=book.lend(a,unit.id(),WarEquipmentLoans.Slot.WEAPON,weapon);
            long y=book.lend(b,unit.id(),WarEquipmentLoans.Slot.ARMOR,armor);
            check(x!=y&&book.loan(x).item()==weapon&&book.loan(y).item()==armor
                    &&book.loan(x).lenderSeat()==0&&book.loan(y).lenderSeat()==1
                    &&book.loan(x).lenderId()==a.id()&&book.loan(y).lenderId()==b.id()
                    &&party.ownerOf(weapon)==null&&party.ownerOf(armor)==null,"only exact shared-book custody holds each physical item");
            check(!book.takeBack(b,x)&&!book.takeBack(a,y)&&!book.takeBack(x),"wrong-seat and unscoped return rejected");
            // Controlled full-inventory condition: use real native collect until no more item fits.
            java.util.ArrayList<Item> fills=new java.util.ArrayList<>();
            boolean full=false;
            for(int i=0;i<200;i++){
                Item filler=new Shortsword();
                if(!filler.collect(a.belongings.backpack)){full=true;break;}
                fills.add(filler);
            }
            check(full&&a.belongings.backpack.items.size()>=a.belongings.backpack.capacity(),"controlled native full pack, no artificial capacity change");
            int heaps=groundItemCount(weapon);
            boolean noDestination=false;
            try{book.takeBack(a,x);}
            catch(WarEquipmentLoans.LoanFailure failure){noDestination=failure.reason==WarEquipmentLoans.Rejection.NO_DESTINATION;}
            check(noDestination&&book.loan(x).state()==WarEquipmentLoans.State.HELD&&book.loan(x).item()==weapon
                    &&party.ownerOf(weapon)==null&&groundItemCount(weapon)==heaps,
                    "full native backpack retains exact private return, no shared floor spill");
            for(Item filler:fills)check(filler.detachAll(a.belongings.backpack)==filler,"restore controlled inventory before retry");
            check(book.takeBack(a,x)&&party.ownerOf(weapon)==a&&book.takeBack(b,y)&&party.ownerOf(armor)==b
                    &&book.loan(x).item()==null&&book.loan(y).item()==null&&!book.takeBack(a,x),"native exact physical return and no duplicate");
            long[] result={book.lend(a,unit.id(),WarEquipmentLoans.Slot.WEAPON,weapon),
                    book.lend(b,unit.id(),WarEquipmentLoans.Slot.ARMOR,armor)};
            check(Actor.absoluteTime()==before,"native loan and return remain zero-time during preparation");
            System.out.println("PASS both real native command seats, crossed-bag/return and spectator rejection, physical shared-book loans and owner return");
            return result;
        }
        private static void exerciseNativeRewards(CoopParty party,
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower,WarBattleController battle,
                Wand[] wands,Artifact[] artifacts,boolean win,java.nio.file.Path savePath)throws Exception{
            Hero a=party.heroes()[0],b=party.heroes()[1];WarEquipmentLoans book=battle.loans();
            for(int seat=0;seat<2;seat++){
                Hero owner=party.heroes()[seat];
                check(party.ownerOf(wands[seat])==owner&&wands[seat].curCharges==0&&wands[seat].partialCharge==0f
                        &&artifacts[seat].getArtifactCharge()==0f
                        &&owner.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarSituation.class)!=null,
                        "actual original arena entry clears each separate owner's charge and installs native status "+seat);
            }
            long wandLoan=-1;
            if(win){
                wandLoan=book.lend(b,nativeUnit(HeroClass.MAGE).id(),WarEquipmentLoans.Slot.WAND,wands[1]);
                fillNativePack(b);
                boolean specializedFull=false;
                for(int i=0;i<200;i++){
                    Wand filler=new WandOfMagicMissile();
                    if(!filler.collect(b.belongings.backpack)){specializedFull=true;break;}
                }
                check(specializedFull,"controlled actual full wand storage for final reward");
            }
            CoopFloorDriver driver=new CoopFloorDriver(party);long sequence=0;
            for(int wave=1;wave<=(win?3:1);wave++){
                check(battle.startWave(party.heroes()[wave%2]),"actual reward native wave start "+wave);
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarEye core=null;
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob hostile=null;
                java.util.ArrayList<PrimordialHero> units=new java.util.ArrayList<>();
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:tower.mobs){
                    if(mob instanceof PrimordialHero&&battle.controls((PrimordialHero)mob))units.add((PrimordialHero)mob);
                    if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarEye)core=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarEye)mob;
                }
                check(core!=null&&units.size()==4,"actual four-role native reward wave roster");
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:tower.mobs)
                    if(Actor.isHostile(units.get(0),mob)&&!(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarKnight))hostile=mob;
                check(hostile!=null,"actual hostile for controlled real army defeat");
                final com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarEye objective=core;
                final com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob enemy=hostile;
                Actor.addDelayed(new Actor(){
                    {actPriority=VFX_PRIO;}
                    @Override protected boolean act(){
                        if(win)objective.damage(10000,units.get(0),DamageTag.PHYSICAL);
                        else for(PrimordialHero unit:units)for(int i=0;i<4&&unit.isAlive();i++)
                            unit.damage(10000,enemy,DamageTag.PHYSICAL);
                        Actor.remove(this);return true;
                    }
                },0);
                for(int n=0;n<500&&battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.COMMAND;n++){
                    Actor due=driver.due();check(due!=null,"actual original reward wave scheduler");
                    if(due instanceof Hero&&driver.recovery(party.slotOf((Hero)due))==null)
                        check(party.inputs().submit(party.slotOf((Hero)due),++sequence,party.inputs().epoch(),Kind.WAIT,-1),"actual duel reward WAIT");
                    check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"real native reward resolution");
                }
                check(battle.wins()==(win?wave:0),"actual earned wave result, never assigned");
                if(win&&wave<3)check(battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.WAVE_BREAK,
                        "original native wave break before next reward wave");
            }
            check(battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.DUEL_READY,"actual original command outcome");
            if(win){
                for(HeroClass role:new HeroClass[]{HeroClass.WARRIOR,HeroClass.MAGE,HeroClass.ROGUE,HeroClass.HUNTRESS})
                    check(WarVictory.rewards(battle,role),"actual surviving original reward role "+role);
                check(book.loan(wandLoan).state()==WarEquipmentLoans.State.RETURNED&&party.warReturnIds(b).size()==1
                        &&party.warReturnItem(b,party.warReturnIds(b).get(0))==wands[1]&&party.ownerOf(wands[1])==null
                        &&party.warReturnIds(a).isEmpty(),"actual full-pack final command award wand remains original seat private escrow");
            }
            for(int seat=0;seat<2;seat++){
                Hero h=party.heroes()[seat];
                if(win){
                    check(wands[seat].curCharges==wands[seat].maxCharges&&wands[seat].partialCharge==0f
                            &&artifacts[seat].getArtifactCharge()==5f
                            &&h.buff(WarVictory.WandRecharge.class)!=null&&h.buff(WarVictory.WornRecharge.class)!=null
                            &&h.buff(WarVictory.BattleSight.class)!=null,"actual three-win owner charges and native sustained rewards "+seat);
                }else{
                    check(wands[seat].curCharges==0&&h.buff(WarVictory.WandRecharge.class)==null
                            &&h.buff(WarVictory.WornRecharge.class)==null&&h.buff(WarVictory.BattleSight.class)==null,
                            "actual zero-win owner has no victory charge/recharge/sight award "+seat);
                }
            }
            if(win)check(a.buff(WarVictory.WandRecharge.class)!=b.buff(WarVictory.WandRecharge.class)
                    &&a.buff(WarVictory.WornRecharge.class)!=b.buff(WarVictory.WornRecharge.class)
                    &&a.buff(WarVictory.BattleSight.class)!=b.buff(WarVictory.BattleSight.class),"distinct native buff instances for true seats");
            final com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarKnight boss=battle.liveOwner();
            check(!battle.startDuelFromInteraction()&&!boss.interact(null),"implicit or foreign duel entry rejected");
            check(boss.interact(b)&&battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.DUEL
                            &&battle.duelTarget(boss)==b,
                    "original real duel start from actual companion");
            for(Hero h:party.heroes()){h.HT=1000;h.HP=1000;}
            long[] duelSequence={sequence};
            for(Hero owner:party.heroes()){
                if(owner==b)advanceRewardClock(party,driver,duelSequence);
                check(WarVictory.heavenPunishment(owner)==!win&&WarVictory.heroSpeed(owner,4f)==(win?8f:3f)
                        &&WarVictory.attackDelay(owner,.25f)==(win?.25f:.5f)
                        &&WarVictory.incomingDamageFactor(owner,false)==(win?.5f:1.5f),"exact original participant speed/attack/damage factors");
                int pool=deferredPool(boss);boss.damage(4,owner,DamageTag.PHYSICAL,DamageTag.NO_ARMOR);
                check(deferredPool(boss)-pool==(win?6:2),"real original deferred physical packet for actual seat "+party.slotOf(owner)+" delta="+(deferredPool(boss)-pool));
                pool=deferredPool(boss);Object effect=new Object();
                boss.damageFromHeroCast(owner,4,effect,DamageTag.MAGICAL,DamageTag.NO_ARMOR);
                check(deferredPool(boss)-pool==(win?8:2),"real original exact attributed deferred cast damage seat "+party.slotOf(owner)+" delta="+(deferredPool(boss)-pool));
                pool=deferredPool(boss);boss.damage(4,owner,DamageTag.PHYSICAL,DamageTag.MISSILE_WEAPON,DamageTag.NO_ARMOR);
                check(deferredPool(boss)-pool==(win?9:2),"real original combined physical and missile reward seat "+party.slotOf(owner));
                if(owner==a){
                    pool=deferredPool(boss);boss.damage(4,b,DamageTag.PHYSICAL,DamageTag.NO_ARMOR);
                    check(deferredPool(boss)==pool,"original native three-hits-per-world-window limit is shared across both seats");
                }
                advanceRewardClock(party,driver,duelSequence);
                pool=deferredPool(boss);
                boss.damage(4,effect,DamageTag.PHYSICAL,DamageTag.NO_ARMOR);
                int nativeUntyped=deferredPool(boss)-pool;
                pool=deferredPool(boss);
                party.combatStats().withActorEffect(owner,boss,effect,()->{
                    check(WarVictory.outgoingDamage(boss,4,effect,DamageTag.PHYSICAL,DamageTag.NO_ARMOR)==4,
                            "actual attributed but non-eligible packet retains original input");
                    boss.damage(4,effect,DamageTag.PHYSICAL,DamageTag.NO_ARMOR);
                });
                check(deferredPool(boss)-pool==nativeUntyped,
                        "contribution alone cannot amplify non-eligible native packet baseline="+nativeUntyped+" actual="+(deferredPool(boss)-pool));
                for(ShieldBuff shield:owner.buffs(ShieldBuff.class))if(shield.shielding()>0)shield.absorbDamage(shield.shielding());
                owner.HT=1000;owner.HP=1000;
                owner.damage(20,boss,DamageTag.PHYSICAL,DamageTag.NO_ARMOR);
                check(1000-owner.HP==(win?10:30),"real native damage received factor seat "+party.slotOf(owner)+" delta="+(1000-owner.HP));
            }
            advanceRewardClock(party,driver,duelSequence);
            int pool=deferredPool(boss);Object unknown=new Object();
            boss.damage(4,unknown,DamageTag.MAGICAL,DamageTag.NO_ARMOR);
            int baseline=deferredPool(boss)-pool;pool=deferredPool(boss);
            check(WarVictory.outgoingDamage(boss,4,unknown,DamageTag.MAGICAL,DamageTag.HERO_CAST)==4,"cast label alone never grants ownership");
            boss.damage(4,unknown,DamageTag.MAGICAL,DamageTag.HERO_CAST,DamageTag.NO_ARMOR);
            check(deferredPool(boss)-pool==baseline,"unknown source cannot gain either seat's combat reward or penalty");
            // War Knight deliberately deposits real damage into its original deferred pool.
            // Run the native deferred replay once and verify it never applies a second owner modifier.
            DeferedDamage replay=boss.buff(DeferedDamage.class);
            int stored=replay.getDamage(),before=boss.HP,receipt=Math.max(1,(int)(stored*.1f));
            int nativeReplayMultiplier=com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.profile(battle.wins()).conversionDamageMultiplier;
            check(replay.act()&&before-boss.HP==receipt*nativeReplayMultiplier&&deferredPool(boss)==stored-receipt,
                    "original native deferred replay exact profile damage and pool debit without duplicate reward");
            check(WarVictory.outgoingDamage(b,10,a,DamageTag.PHYSICAL)==10
                    &&WarVictory.outgoingDamage(a,10,b,DamageTag.PHYSICAL)==10,"War outgoing reward never amplifies teammate attacks");
            if(!win){
                // Actual attack path from the second Hero must install original target-side penalty.
                b.attack(boss,1f,0f,1f,DamageTag.PHYSICAL);
                WarVictory.TargetProtection marker=boss.buff(WarVictory.TargetProtection.class);
                check(marker!=null,"actual companion native attack installs zero-win target protection");
                a.attack(boss,1f,0f,1f,DamageTag.PHYSICAL);
                check(boss.buff(WarVictory.TargetProtection.class)==marker,"both attacks share one original target-turn protection");
            }
            if(savePath!=null){saveActiveReward(savePath,party,tower,driver,battle);return;}
            tower.onBeforeLevelLeave();
            check(battle.cleanupComplete(),"actual native duel exit cleanup");
            for(Hero h:party.heroes())check(h.buff(WarVictory.WandRecharge.class)==null&&h.buff(WarVictory.WornRecharge.class)==null
                    &&h.buff(WarVictory.BattleSight.class)==null&&h.buff(Recharging.class)!=null
                    &&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarSituation.class)==null,
                    "original source-scoped reward/status cleanup leaves unrelated native recharge");
            if(win)check(party.warReturnItem(b,party.warReturnIds(b).get(0))==wands[1]&&wands[1].curCharges==wands[1].maxCharges,
                    "private escrow wand keeps earned original charge after duel exit");
            System.out.println("PASS actual native War "+(win?"three-win all survivor roles":"zero-win defeat")
                    +" both separate owners' entry resources, source-bound rewards/penalties, real damage and cleanup");
        }
        private static Buff[] actualRewards(Hero owner){
            return new Buff[]{owner.buff(WarVictory.WandRecharge.class),owner.buff(WarVictory.WornRecharge.class),
                    owner.buff(WarVictory.BattleSight.class),
                    owner.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarSituation.class)};
        }
        private static void saveActiveReward(java.nio.file.Path path,CoopParty party,
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower,
                CoopFloorDriver driver,WarBattleController battle)throws Exception{
            Hero a=party.heroes()[0],b=party.heroes()[1];
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();
            visited.put(Dungeon.depth,tower);
            com.watabou.utils.Bundle save=new com.watabou.utils.Bundle();
            save.put("game",Dungeon.coopGameBundle());save.put("companion",b);save.put("floor",tower);
            save.put("party",party.checkpoint(visited));save.put("schedule",Actor.coopSchedule());
            save.put("driver",driver.checkpoint());save.put("rng",com.watabou.utils.Random.coopBaseState());
            save.put("hp",new int[]{a.HP,b.HP});save.put("owner",battle.ownerId());save.put("token",battle.encounterToken());
            save.put("private_wand",party.warReturnIds(b).get(0));
            for(int seat=0;seat<2;seat++){
                Buff[] buffs=actualRewards(party.heroes()[seat]);
                for(int i=0;i<buffs.length;i++){
                    check(buffs[i]!=null,"actual active reward checkpoint each seat");
                    save.put("reward_id_"+seat+"_"+i,buffs[i].id());
                    save.put("reward_time_"+seat+"_"+i,buffs[i].cooldown());
                }
            }
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(save);}
            System.out.println("PASS actual active duel owner rewards and private wand checkpoint");
        }
        private static void restoreActiveReward(java.nio.file.Path path)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle saved=store.read();
                Dungeon.restoreCoopGameBundle(saved.getBundle("game"));
                Hero a=Dungeon.hero,b=(Hero)saved.get("companion");b.enableIndependentQuickSlots();
                int[] hp=saved.getIntArray("hp");a.HP=hp[0];b.HP=hp[1];
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower=
                        (com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel)saved.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();
                visited.put(Dungeon.depth,tower);Dungeon.installCoopRestoredLevel(tower,b);
                try(CoopParty party=CoopParty.restoreCheckpoint(tower,a,b,saved.getBundle("party"),saved.getBundle("schedule"),visited)){
                    com.watabou.utils.Random.restoreCoopBase(saved.getLong("rng"));
                    CoopFloorDriver driver=new CoopFloorDriver(party,null,saved.getBundle("driver"));
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarKnight boss=
                            (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarKnight)Actor.findById(saved.getInt("owner"));
                    WarBattleController battle=boss.controller();
                    check(battle!=null&&battle.encounterToken().equals(saved.getString("token"))
                            &&battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.DUEL
                            &&battle.wins()==3&&battle.liveOwner()==boss,"actual active original encounter exact fresh restore");
                    Actor.validateCoopSchedule(saved.getBundle("schedule"));
                    long privateWand=saved.getLong("private_wand");
                    Item escrow=party.warReturnItem(b,privateWand);
                    check(escrow instanceof Wand&&((Wand)escrow).curCharges==((Wand)escrow).maxCharges
                            &&party.warReturnItem(a,privateWand)==null&&party.ownerOf(escrow)==null,
                            "fresh original private charged wand physical custody");
                    for(int seat=0;seat<2;seat++){
                        Hero owner=party.heroes()[seat];Buff[] buffs=actualRewards(owner);
                        for(int i=0;i<buffs.length;i++)check(buffs[i]!=null&&buffs[i].target==owner
                                &&buffs[i].id()==saved.getInt("reward_id_"+seat+"_"+i)
                                &&Math.abs(buffs[i].cooldown()-saved.getFloat("reward_time_"+seat+"_"+i))<.0001f,
                                "fresh exact active reward actor/clock/owner "+seat+"/"+i);
                        check(WarVictory.heroSpeed(owner,4f)==8f&&WarVictory.incomingDamageFactor(owner,false)==.5f,
                                "fresh actual native reward effect each owner");
                        party.inputs().setConnected(seat,true);
                    }
                    System.out.println("PASS fresh JVM exact active original duel reward actors, cooldowns, personal effects and private wand");
                    long[] sequence={Math.max(party.inputs().lastSequence(0),party.inputs().lastSequence(1))};
                    exerciseLastStand(party,tower,battle,boss,driver,sequence,store);
                }finally{Actor.clear();Dungeon.hero=null;Dungeon.level=null;}
            }
        }
        private static void exerciseLastStand(CoopParty party,
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower,
                WarBattleController battle,com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarKnight boss,
                CoopFloorDriver driver,long[] sequence,
                com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store)throws Exception{
            Hero a=party.heroes()[0],b=party.heroes()[1];
            // Restore the existing controlled combat fixture before running
            // any hostile scheduler steps. Fresh Hero restore recalculates HT
            // from native equipment/level, rather than saving this test-only
            // adjustment. Raising HP alone never revives an incapacitated seat.
            check(party.bothActive()&&a.isAlive()&&b.isAlive(),"actual fresh duel both seats active before fixture adjustment");
            a.HT=b.HT=1000;a.HP=a.HT;b.HP=b.HT;
            // Actual native P2 timed reinforcement and second-seat lethal recovery.
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob troop=null;
            for(int tick=0;tick<75&&troop==null;tick++){
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:tower.mobs){
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarOwned owned=mob.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarOwned.class);
                    if(mob.isAlive()&&mob.alignment==Char.Alignment.ENEMY&&owned!=null&&owned.belongsTo(battle.ownerId(),battle.encounterToken())
                            &&(owned.role()==com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarOwned.Role.SHADOW
                            ||owned.role()==com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarOwned.Role.REINFORCEMENT)){troop=mob;break;}
                }
                if(troop==null){
                    check(party.bothActive()&&a.isAlive()&&b.isAlive(),"actual controlled duel both seats active before WAIT");
                    a.HP=a.HT;b.HP=b.HT;advanceRewardClock(party,driver,sequence);
                    check(party.bothActive()&&a.isAlive()&&b.isAlive(),"actual controlled duel both seats survive native WAIT");
                }
            }
            check(troop!=null&&party.bothActive(),"actual native timed duel troop and two active seats");
            a.HT=b.HT=1000;a.HP=500;b.HP=500;troop.HP=1;
            for(ShieldBuff shield:troop.buffs(ShieldBuff.class))if(shield.shielding()>0)shield.absorbDamage(shield.shielding());
            troop.damage(1000,b,DamageTag.PHYSICAL,DamageTag.NO_ARMOR);
            check(!troop.isAlive()&&a.HP==500&&b.HP==700,"actual second-seat native duel troop lethal recovery only credited Hero: "
                    +troop.getClass().getSimpleName()+" hp="+troop.HP+" alive="+troop.isAlive()+" a="+a.HP+" b="+b.HP+" ht="+b.HT+" phase="+battle.phase());
            // Controlled boss HP only; actual original deferred replay enters P3.
            boss.HP=com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.lastStandThreshold(battle.wins())+1;
            advanceRewardClock(party,driver,sequence);
            if(battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.DUEL){
                boss.damage(100,b,DamageTag.PHYSICAL,DamageTag.NO_ARMOR);
                DeferedDamage replay=boss.buff(DeferedDamage.class);
                check(replay!=null&&replay.act(),"actual original deferred payment crosses threshold");
            }
            check(battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.LAST_STAND,
                    "actual native threshold enters LAST_STAND, never assign phase");
            check(boss.HP==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.lastStandThreshold(battle.wins()),
                    "native original exact threshold cap");
            Buff.affectUnadjusted(b,Haste.class,100f);boss.aggro(b);
            check(battle.duelTarget(boss)==b&&Math.abs(boss.speed()-Math.max(2f,b.speed()+1f))<.001f,
                    "LAST_STAND speed follows actual companion target");
            // Keep controlled positions in native legal terrain while advancing the real scheduler.
            int near=-1,far=-1;
            for(int step=0;step<100&&battle.lastStandTargetId()==0;step++){
                near=-1;far=-1;
                for(int cell=0;cell<tower.length();cell++){
                    if(!tower.isBossArenaCell(cell)||!tower.insideMap(cell)||!tower.passable[cell]||tower.pit[cell]
                            ||tower.traps.get(cell)!=null||Actor.findChar(cell)!=null)continue;
                    int dist=tower.distance(boss.pos,cell);
                    if(dist==2&&near<0)near=cell;
                    if(dist>=7&&far<0)far=cell;
                }
                check(near>=0&&far>=0,"native legal near and far controlled target cells");
                a.pos=far;b.pos=near;a.HP=a.HT;b.HP=b.HT;boss.aggro(b);
                Actor due=driver.due();check(due!=null,"actual LAST_STAND scheduler");
                if(due instanceof Hero&&driver.recovery(party.slotOf((Hero)due))==null)
                    check(party.inputs().submit(party.slotOf((Hero)due),++sequence[0],party.inputs().epoch(),Kind.WAIT,-1),"actual LAST_STAND WAIT");
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual LAST_STAND actor step");
            }
            // Other actors can consume many turns before the original 15-world-turn charge cooldown.
            // Continue using the real scheduler; do not force or call the skill directly.
            for(int step=0;step<5000&&battle.lastStandTargetId()==0;step++){
                a.HP=a.HT;b.HP=b.HT;boss.aggro(b);
                if(tower.distance(boss.pos,b.pos)>4){
                    for(int cell=0;cell<tower.length();cell++)if(tower.isBossArenaCell(cell)&&tower.passable[cell]&&!tower.pit[cell]
                            &&Actor.findChar(cell)==null&&tower.traps.get(cell)==null&&tower.distance(boss.pos,cell)==2){b.pos=cell;break;}
                }
                Actor due=driver.due();check(due!=null,"actual charge scheduler");
                if(due instanceof Hero&&driver.recovery(party.slotOf((Hero)due))==null)
                    check(party.inputs().submit(party.slotOf((Hero)due),++sequence[0],party.inputs().epoch(),Kind.WAIT,-1),"actual charge WAIT");
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual charge actor step");
            }
            int[] route=battle.lastStandChargeRoute();float deadline=battle.lastStandEffectAt();
            check(battle.lastStandTargetId()==b.id()&&route!=null&&route.length>0&&deadline>battle.elapsedWorldTime(),
                    "actual P3 native charge warning targets companion with original future deadline");
            boss.aggro(a);
            check(java.util.Arrays.equals(route,battle.lastStandChargeRoute())&&deadline==battle.lastStandEffectAt(),
                    "locked original route/deadline never retargets to primary");
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();
            visited.put(Dungeon.depth,tower);
            com.watabou.utils.Bundle save=new com.watabou.utils.Bundle();
            save.put("game",Dungeon.coopGameBundle());save.put("companion",b);save.put("floor",tower);
            save.put("party",party.checkpoint(visited));save.put("schedule",Actor.coopSchedule());
            save.put("driver",driver.checkpoint());save.put("rng",com.watabou.utils.Random.coopBaseState());
            save.put("hp",new int[]{a.HP,b.HP});save.put("owner",battle.ownerId());save.put("token",battle.encounterToken());
            save.put("charge_route",route);save.put("charge_due",deadline);save.put("charge_target",b.id());
            save.put("battle_time",battle.elapsedWorldTime());save.put("boss_pos",boss.pos);
            store.write(save);
            System.out.println("PASS actual native LOCKED charge warning checkpoint selects companion, deadline="+deadline);
        }
        private static void restorePendingLastStand(java.nio.file.Path path)throws Exception{restorePendingLastStand(path,-1);}
        private static void restorePendingLastStand(java.nio.file.Path path,int nativeSeat)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle saved=store.read();Dungeon.restoreCoopGameBundle(saved.getBundle("game"));
                Hero a=Dungeon.hero,b=(Hero)saved.get("companion");b.enableIndependentQuickSlots();
                int[] hp=saved.getIntArray("hp");a.HP=hp[0];b.HP=hp[1];
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower=
                        (com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel)saved.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();
                visited.put(Dungeon.depth,tower);Dungeon.installCoopRestoredLevel(tower,b);
                try(CoopParty party=CoopParty.restoreCheckpoint(tower,a,b,saved.getBundle("party"),saved.getBundle("schedule"),visited)){
                    com.watabou.utils.Random.restoreCoopBase(saved.getLong("rng"));Actor.validateCoopSchedule(saved.getBundle("schedule"));
                    CoopFloorDriver driver=new CoopFloorDriver(party,null,saved.getBundle("driver"));
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarKnight boss=
                            (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarKnight)Actor.findById(saved.getInt("owner"));
                    WarBattleController battle=boss.controller();
                    int[] route=saved.getIntArray("charge_route");float deadline=saved.getFloat("charge_due");
                    check(battle!=null&&battle.encounterToken().equals(saved.getString("token"))
                            &&battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.LAST_STAND
                            &&battle.liveOwner()==boss&&boss.pos==saved.getInt("boss_pos")
                            &&battle.lastStandTargetId()==b.id()&&b.id()==saved.getInt("charge_target")
                            &&java.util.Arrays.equals(route,battle.lastStandChargeRoute())
                            &&deadline==battle.lastStandEffectAt()&&battle.elapsedWorldTime()==saved.getFloat("battle_time"),
                            "fresh exact original locked P3 target, route, boss cell, deadline and world time");
                    // The earlier test-only 1000 HT is recalculated on Hero restore. Reapply
                    // that controlled capacity for this survival/pickup scenario, not production.
                    check(a.isAlive()&&b.isAlive(),"both actual heroes alive before P3 survival fixture");
                    a.HT=b.HT=1000;
                    for(int i=0;i<2;i++)party.inputs().setConnected(i,true);
                    long[] sequence={Math.max(party.inputs().lastSequence(0),party.inputs().lastSequence(1))};
                    boolean realImpact=false;
                    for(int i=0;i<5000&&battle.lastStandTargetId()!=0;i++){
                        a.HP=a.HT;b.HP=b.HT;
                        int aHP=a.HP,bHP=b.HP,aPos=a.pos,bPos=b.pos,origin=boss.pos;
                        int aShield=a.shielding(),bShield=b.shielding();
                        Actor due=driver.due();check(due!=null,"actual restored locked charge scheduler");
                        if(due instanceof Hero&&driver.recovery(party.slotOf((Hero)due))==null)
                            check(party.inputs().submit(party.slotOf((Hero)due),++sequence[0],party.inputs().epoch(),Kind.WAIT,-1),"actual restored charge WAIT");
                        check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual restored native charge step");
                        if(battle.lastStandTargetId()==0){
                            check(due==battle,"only original controller commits charge impact");
                            boolean onRoute=false;for(int cell:route)if(cell==boss.pos)onRoute=true;
                            check(onRoute,"actual knight lands on locked original route");
                            realImpact=boss.pos!=origin||a.pos!=aPos||b.pos!=bPos||a.HP<aHP||b.HP<bHP
                                    ||a.shielding()<aShield||b.shielding()<bShield;
                        }
                    }
                    check(realImpact&&battle.lastStandTargetId()==0&&battle.elapsedWorldTime()>=deadline,
                            "actual native restored charge impact resolves on scheduled deadline");
                    System.out.println("PASS fresh JVM exact persisted original P3 warning and real native charge impact");
                    if(nativeSeat>=0)exerciseNativeReinforcements(party,tower,battle,driver,sequence,nativeSeat,path.resolve("native-"+nativeSeat));
                    else finishWarVictory(party,tower,battle,boss,driver,sequence);
                }finally{Actor.clear();Dungeon.hero=null;Dungeon.level=null;}
            }
        }
        /** Actual original natural spawn factory + native P3 encounter mark.
         * The test chooses controlled generated cells/types, never replaces
         * their actor implementation, action delay, native spawn or revival. */
        private static void exerciseNativeReinforcements(CoopParty party,
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower,
                WarBattleController battle,CoopFloorDriver driver,long[] sequence,int first,java.nio.file.Path checkpoint)throws Exception{
            check(battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.LAST_STAND
                    &&battle.liveOwner()!=null&&party.bothActive(),"actual original P3 and both active heroes");
            Hero focus=party.heroes()[first],peer=party.heroes()[1-first];
            focus.HT=peer.HT=1000;focus.HP=peer.HP=1000;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:tower.mobs)mob.postpone(100f);
            int[] cells=reinforcementCells(tower);
            focus.pos=cells[0];peer.pos=cells[2];party.refreshVision();
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.RoastLambWarlock lamb=
                    (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.RoastLambWarlock)nativeReinforcement(
                            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.RoastLambWarlock.class,cells[1],battle,tower);
            lamb.aggro(focus);
            java.util.Set<Integer> expected=new java.util.HashSet<>();
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){int c=focus.pos+off;
                if(tower.insideMap(c)&&!tower.solid[c]&&!tower.pit[c]&&Actor.findChar(c)==null)expected.add(c);}
            check(expected.size()>=3,"actual natural valid sheep birth cells");
            float due=Actor.absoluteTime()+lamb.cooldown();
            nativeReinforcementAct(lamb,party,driver,sequence);
            check(Actor.absoluteTime()>=due&&lamb.cooldown()>0,"actual native ranged Flock scheduled action delay");
            java.util.Set<Integer> born=new java.util.HashSet<>();
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:tower.mobs){
                if(!(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep)||!expected.contains(mob.pos))continue;
                com.watabou.utils.Bundle data=new com.watabou.utils.Bundle();mob.storeInBundle(data);
                check(data.getFloat("lifespan")==6f&&mob.cooldown()>=4f&&mob.cooldown()<=8f
                        &&Actor.findChar(mob.pos)==mob&&Actor.findById(mob.id())==mob
                        &&nativeWarOwned(mob,battle),"actual original sheep birth, lifespan, registration and native encounter ownership");
                born.add(mob.pos);
            }
            check(born.equals(expected),"actual native sheep on every original eligible neighbor, no rendering-only spawn");
            com.watabou.utils.Bundle lambData=new com.watabou.utils.Bundle();lamb.storeInBundle(lambData);
            int[] flocked=lambData.getIntArray("flocked_target_ids");
            check(flocked.length==1&&flocked[0]==focus.id(),"original per-target Flock marker belongs to actual chosen seat");
            lamb.postpone(100f);
            // Controlled target geometry for the true first sight + 3-turn
            // Obscura summon and subsequent native WildDread revival.
            cells=reinforcementCells(tower);focus.pos=cells[0];peer.pos=cells[2];party.refreshVision();
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.Obscura obscura=
                    (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.Obscura)nativeReinforcement(
                            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.Obscura.class,cells[1],battle,tower);
            obscura.aggro(focus);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.WildDread dread=null;
            for(int n=0;n<8&&dread==null;n++){
                nativeReinforcementAct(obscura,party,driver,sequence);
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:tower.mobs){
                    if(!(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.WildDread))continue;
                    com.watabou.utils.Bundle data=new com.watabou.utils.Bundle();mob.storeInBundle(data);
                    if(data.getInt("owner_id")==obscura.id())dread=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.WildDread)mob;
                }
            }
            check(dread!=null&&dread.HP==dread.HT&&nativeWarOwned(dread,battle)&&Actor.findChar(dread.pos)==dread,
                    "actual original Obscura sight, charge and same native-owned WildDread generation");
            int id=dread.id(),cell=dread.pos,fullHealth=dread.HT;
            dread.damage(1000,focus,DamageTag.PHYSICAL,DamageTag.NO_ARMOR);
            com.watabou.utils.Bundle downed=new com.watabou.utils.Bundle();dread.storeInBundle(downed);
            check(downed.getBoolean("downed")&&dread.HP==0&&!tower.mobs.contains(dread)&&Actor.findById(id)!=dread
                    &&nativeWarOwned(dread,battle),"actual native Dread downed state and retained encounter marker");
            checkpointNativeDread(party,tower,battle,driver,first,obscura,dread,checkpoint);
            finishNativeDreadRevival(party,tower,battle,driver,sequence,obscura,dread,id,cell,fullHealth);
            System.out.println("PASS actual headless original War natural RoastLamb Flock and Obscura Dread revival seat="+first+" sheep="+born.size());
        }
        private static void finishNativeDreadRevival(CoopParty party,
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower,
                WarBattleController battle,CoopFloorDriver driver,long[] sequence,
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.Obscura obscura,
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.WildDread dread,int id,int cell,int fullHealth){
            // Other original P3 actors can occupy the death cell between
            // native turns. Test the true held state if that happens, then
            // control only their positions to expose the actual revived path.
            for(int attempt=0;attempt<4&&!tower.mobs.contains(dread);attempt++){
                Char occupant=Actor.findChar(cell);
                if(occupant!=null){
                    int relocation=-1;
                    for(int n=0;n<tower.length();n++)if(safeReinforcementCell(tower,n)&&tower.distance(n,cell)>=3){relocation=n;break;}
                    check(relocation>=0,"controlled original legal fresh cell for actual blocker");
                    occupant.pos=relocation;
                }
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:tower.mobs)if(mob!=obscura)mob.postpone(100f);
                party.refreshVision();
                nativeReinforcementAct(obscura,party,driver,sequence);
                if(!tower.mobs.contains(dread)){
                    com.watabou.utils.Bundle retained=new com.watabou.utils.Bundle();dread.storeInBundle(retained);
                    check(retained.getBoolean("downed")&&dread.HP==0&&Actor.findById(id)!=dread&&nativeWarOwned(dread,battle),
                            "native blocked revival retains same held entity and mark until real free cell");
                }
            }
            check(dread.id()==id&&dread.HP==fullHealth&&tower.distance(dread.pos,cell)<=1&&tower.passable[dread.pos]
                    &&tower.mobs.contains(dread)&&Actor.findChar(dread.pos)==dread&&Actor.findById(id)==dread&&nativeWarOwned(dread,battle),
                    "actual same physical native WildDread revived/registered on original legal cell: id="+dread.id()+" expected="+id+" HP="+dread.HP+" full="+fullHealth+" pos="+dread.pos+" deathCell="+cell+" onFloor="+tower.mobs.contains(dread)+" atCell="+Actor.findChar(cell)+" byId="+Actor.findById(id)+" marker="+nativeWarOwned(dread,battle)+" obscura="+obscura.pos);
            com.watabou.utils.Bundle revived=new com.watabou.utils.Bundle();dread.storeInBundle(revived);
            check(!revived.getBoolean("downed")&&revived.getInt("owner_id")==obscura.id()&&party.bothActive(),
                    "actual native restored Dread owner and both active participants");
        }
        private static void checkpointNativeDread(CoopParty party,
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower,
                WarBattleController battle,CoopFloorDriver driver,int seat,Char obscura,Char dread,java.nio.file.Path path)throws Exception{
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();
            visited.put(Dungeon.depth,tower);com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();
            b.put("game",Dungeon.coopGameBundle());b.put("companion",party.heroes()[1]);b.put("floor",tower);
            b.put("party",party.checkpoint(visited));b.put("schedule",Actor.coopSchedule());b.put("driver",driver.checkpoint());
            b.put("rng",com.watabou.utils.Random.coopBaseState());b.put("seat",seat);b.put("obscura",obscura.id());b.put("dread",dread.id());
            b.put("owner",battle.ownerId());b.put("token",battle.encounterToken());b.put("cell",dread.pos);b.put("full",dread.HT);
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(b);}
            System.out.println("PASS exact actual original held Dread checkpoint seat="+seat+" id="+dread.id());
        }
        private static void restoreNativeDread(java.nio.file.Path path,int seat)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path.resolve("native-"+seat))){
                com.watabou.utils.Bundle b=store.read();check(b.getInt("seat")==seat,"actual correct controlled source seat");
                Dungeon.restoreCoopGameBundle(b.getBundle("game"));Hero other=(Hero)b.get("companion");other.enableIndependentQuickSlots();
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower=
                        (com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel)b.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,tower);
                Dungeon.installCoopRestoredLevel(tower,other);
                try(CoopParty party=CoopParty.restoreCheckpoint(tower,Dungeon.hero,other,b.getBundle("party"),b.getBundle("schedule"),visited)){
                    com.watabou.utils.Random.restoreCoopBase(b.getLong("rng"));Actor.validateCoopSchedule(b.getBundle("schedule"));
                    CoopFloorDriver driver=new CoopFloorDriver(party,null,b.getBundle("driver"));
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarKnight boss=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarKnight)Actor.findById(b.getInt("owner"));
                    WarBattleController battle=boss.controller();
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.Obscura obscura=
                            (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.Obscura)Actor.findById(b.getInt("obscura"));
                    int id=b.getInt("dread"),cell=b.getInt("cell"),full=b.getInt("full");
                    java.lang.reflect.Field held=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.Obscura.class.getDeclaredField("downedDread");held.setAccessible(true);
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.WildDread dread=
                            (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.WildDread)held.get(obscura);
                    check(battle!=null&&battle.encounterToken().equals(b.getString("token"))&&battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.LAST_STAND
                            &&party.bothActive()&&dread!=null&&dread.id()==id&&dread.HP==0&&dread.HT==full&&dread.pos==cell
                            &&!tower.mobs.contains(dread)&&Actor.findById(id)!=dread&&nativeWarOwned(dread,battle),
                            "fresh original held Dread exact object identity, owner, health, deferred state and absent scheduler registration");
                    for(int s=0;s<2;s++){
                        Hero h=party.heroes()[s];check(h.isAlive(),"actual fresh active seat");h.HT=1000;h.HP=1000;party.inputs().setConnected(s,true);
                    }
                    long[] sequence={Math.max(party.inputs().lastSequence(0),party.inputs().lastSequence(1))};
                    finishNativeDreadRevival(party,tower,battle,driver,sequence,obscura,dread,id,cell,full);
                    check(held.get(obscura)==null,"actual original held record clears exactly once after restored revive");
                    System.out.println("PASS fresh JVM actual original held Dread resumes native revival same id="+id+" seat="+seat);
                }finally{Actor.clear();Dungeon.hero=null;Dungeon.level=null;}
            }
        }

        private static boolean nativeWarOwned(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob,WarBattleController battle){
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarOwned marker=
                    mob.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarOwned.class);
            return marker!=null&&marker.belongsTo(battle.ownerId(),battle.encounterToken())
                    &&marker.waveId()==battle.waveIndex()&&marker.role()==com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarOwned.Role.REINFORCEMENT;
        }
        private static int[] reinforcementCells(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower){
            for(int c=0;c<tower.length();c++)if(safeReinforcementCell(tower,c)){
                int around=0;for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8)if(safeReinforcementCell(tower,c+off))around++;
                if(around<3)continue;
                for(int m=0;m<tower.length();m++)if(safeReinforcementCell(tower,m)&&tower.distance(c,m)==2){
                    com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica ray=new com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica(m,c,
                            com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica.MAGIC_BOLT);
                    if(ray.collisionPos!=c)continue;
                    for(int p=0;p<tower.length();p++)if(safeReinforcementCell(tower,p)&&tower.distance(c,p)>=5&&tower.distance(m,p)>=5)
                        return new int[]{c,m,p};
                }
            }
            throw new AssertionError("actual legal original War arena target and ranged positions");
        }
        private static boolean safeReinforcementCell(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower,int c){
            return tower.insideMap(c)&&tower.isBossArenaCell(c)&&tower.passable[c]&&!tower.pit[c]&&Actor.findChar(c)==null
                    &&tower.traps.get(c)==null&&tower.getTransition(c)==null&&tower.plants.get(c)==null;
        }
        private static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob nativeReinforcement(
                Class<?> type,int cell,WarBattleController battle,com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob=null;
            // Controlled fixture type selection from the actual original
            // natural spawn factory. No production RNG filtering or pool change.
            for(int i=0;i<2048;i++){
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob candidate=
                        com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerMobRules.createNaturalSpawn();
                if(candidate.getClass()==type){mob=candidate;break;}
            }
            check(mob!=null,"actual native natural spawn factory includes "+type.getSimpleName());
            mob.pos=cell;mob.state=mob.WANDERING;
            check(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarOwned.install(mob,battle.ownerId(),battle.encounterToken(),battle.waveIndex(),
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarOwned.Role.REINFORCEMENT)!=null,
                    "actual real native encounter owner marker");
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(mob);tower.occupyCell(mob);
            check(tower.mobs.contains(mob)&&Actor.findById(mob.id())==mob,"actual native authoritative mob registration");
            return mob;
        }
        private static void nativeReinforcementAct(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob,
                CoopParty party,CoopFloorDriver driver,long[] sequence){
            for(int i=0;i<2500;i++){
                Actor due=driver.due();check(due!=null&&party.bothActive(),"actual native reinforcement scheduler");
                if(due instanceof Hero&&driver.recovery(party.slotOf((Hero)due))==null)
                    check(party.inputs().submit(party.slotOf((Hero)due),++sequence[0],party.inputs().epoch(),Kind.WAIT,-1),"actual reinforcement WAIT");
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native reinforcement actor step");
                if(due==mob)return;
            }
            throw new AssertionError("actual scheduled reinforcement actor not reached");
        }
        private static void finishWarVictory(CoopParty party,
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower,
                WarBattleController battle,com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarKnight boss,
                CoopFloorDriver driver,long[] sequence){
            Hero a=party.heroes()[0],b=party.heroes()[1];
            // Capture the reservation from the native boss serializer without rerolling generation.
            com.watabou.utils.Bundle reserved=new com.watabou.utils.Bundle();boss.storeInBundle(reserved);
            Item planned=(Item)reserved.get("planned_tower_reward");
            check(planned!=null,"actual generation-v2 reserved native reward");
            Set<Item> former=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Item,Boolean>());
            for(Heap heap:tower.heaps.valueList())former.addAll(heap.items);
            boss.HP=1; // controlled HP; lethal payment still requires original converted bleed and shielding.
            for(int i=0;i<120&&boss.isAlive();i++){
                advanceRewardClock(party,driver,sequence);
                if(!boss.isAlive())break;
                boss.damage(150,b,DamageTag.PHYSICAL,DamageTag.NO_ARMOR);
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarKnight.ConvertedBleeding bleed=
                        boss.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarKnight.ConvertedBleeding.class);
                check(bleed!=null&&bleed.responsibleChar(boss)==b,"original converted bleed retains real companion provenance");
            }
            check(!boss.isAlive()&&Actor.findById(boss.id())!=boss&&battle.cleanupComplete()
                    &&battle.exitReason()==WarBattleController.ExitReason.VICTORY&&tower.bossEncounterDefeated()&&!tower.locked,
                    "actual native final converted bleed lethal victory, actor retirement and arena release");
            int deathCell=boss.pos;
            java.util.ArrayList<Item> drops=new java.util.ArrayList<>();
            for(Heap heap:tower.heaps.valueList())for(Item item:heap.items)if(!former.contains(item))drops.add(item);
            int scrolls=0,rewards=0,ashes=0;
            Item ash=null;
            for(Item item:drops){
                if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.quest.SoulEmberSeal){ashes++;ash=item;}
                if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis)scrolls++;
                else if(item.getClass()==planned.getClass()&&item.level()==planned.level()&&item.isIdentified())rewards++;
            }
            check(scrolls==1&&rewards==1,"one native shared planned loot and one guaranteed scroll, never doubled");
            check(ashes==1&&ash!=null&&ash.quantity()==1,"exactly one shared boss ash seal after native War victory");
            boss.die(b);
            int total=0;for(Heap heap:tower.heaps.valueList())for(Item item:heap.items)if(!former.contains(item))total++;
            check(total==drops.size(),"repeat dead boss cannot create another native reward");
            // Use actual authority pickup handles, not Item.collect shortcuts. Controlled cleanup of test filler only.
            java.util.ArrayList<Item> filler=new java.util.ArrayList<>();
            for(Item item:b.belongings.backpack)if(item instanceof Shortsword||item instanceof Wand)filler.add(item);
            for(Item item:filler)item.detachAll(b.belongings.backpack);
            // The seal is its own shared resource, even if a different native reward is on top of the heap.
            b.pos=deathCell;if(a.pos==deathCell)a.pos=tower.entrance();
            party.refreshVision();driver.journal().snapshot(1);
            Heap ashHeap=tower.heaps.get(deathCell);
            check(ashHeap!=null&&CoopItemAccess.sharedGroundItem(ashHeap,Kind.PICKUP_ASH)==ash,
                    "actual native physical shared seal at boss death");
            int ashHandle=party.itemAccess().groundHandle(ash,deathCell),beforeAsh=party.ledger().seals();
            check(ashHandle>0&&party.canUtility(b,Kind.PICKUP_ASH,ashHandle),"native companion can collect actual seal capability");
            boolean ashPicked=false;
            for(int step=0;step<2500;step++){
                Actor due=driver.due();check(due!=null,"native seal pickup scheduler");
                if(due==b&&driver.recovery(1)==null){
                    check(party.inputs().submit(1,++sequence[0],party.inputs().epoch(),Kind.PICKUP_ASH,ashHandle),"actual companion seal pickup input");
                    check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native seal pickup");ashPicked=true;break;
                }
                if(due instanceof Hero&&driver.recovery(party.slotOf((Hero)due))==null)
                    check(party.inputs().submit(party.slotOf((Hero)due),++sequence[0],party.inputs().epoch(),Kind.WAIT,-1),"actual other seat waits for seal pickup");
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual shared seal pickup advance");
            }
            check(ashPicked&&party.ledger().seals()==beforeAsh+1
                            &&!party.canUtility(b,Kind.PICKUP_ASH,ashHandle)
                            &&driver.journal().snapshot(0).ashCredits==beforeAsh+1&&driver.journal().snapshot(1).ashCredits==beforeAsh+1,
                    "one native physically collected ash shared once in both seat receipts; stale replay denied");
            System.out.println("PASS actual War boss exactly one seal dropped and collected through companion actor; shared ash receipt both seats");
            for(int received=0;received<2;received++){
                Hero owner=party.heroes()[received];
                Heap heap=tower.heaps.get(deathCell);check(heap!=null,"physical shared native reward heap");
                Item item=CoopItemAccess.selectedGroundItem(heap);
                owner.pos=deathCell;
                Hero other=party.heroes()[1-received];if(other.pos==deathCell)other.pos=tower.entrance();
                // Controlled positioning must publish the actual current vision and item capability,
                // exactly as an ordinary authority frame does before clients can send pickup.
                party.refreshVision();driver.journal().snapshot(received);
                int handle=party.itemAccess().groundHandle(item,deathCell);
                check(item!=null&&drops.contains(item)&&party.canUtility(owner,Kind.PICKUP_ITEM,handle),"actual native post-victory item offer");
                boolean picked=false;
                for(int step=0;step<2500;step++){
                    Actor due=driver.due();check(due!=null,"actual native reward pickup scheduler");
                    if(due==owner&&driver.recovery(received)==null){
                        check(party.inputs().submit(received,++sequence[0],party.inputs().epoch(),Kind.PICKUP_ITEM,handle),"actual seat reward pickup input");
                        check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual reward pickup turn");picked=true;break;
                    }
                    if(due instanceof Hero&&driver.recovery(party.slotOf((Hero)due))==null)
                        check(party.inputs().submit(party.slotOf((Hero)due),++sequence[0],party.inputs().epoch(),Kind.WAIT,-1),"actual other seat waits for pickup");
                    check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native reward pickup advance");
                }
                check(picked&&party.ownerOf(item)==owner&&!party.canUtility(other,Kind.PICKUP_ITEM,handle),
                        "actual physical reward owned solely by picking seat, stale handle denied");
            }
            System.out.println("PASS native companion-targeted P3 charge deadline and resolution, real terminal bleed victory, unique shared loot each collected by actual seat");
        }
        private static void advanceRewardClock(CoopParty party,CoopFloorDriver driver,long[] sequence){
            int window=(int)Math.floor(Statistics.duration+Actor.now());
            for(int n=0;n<2500;n++){
                Actor due=driver.due();check(due!=null,"actual native duel scheduler");
                if(due instanceof Hero&&driver.recovery(party.slotOf((Hero)due))==null)
                    check(party.inputs().submit(party.slotOf((Hero)due),++sequence[0],party.inputs().epoch(),Kind.WAIT,-1),"actual native duel WAIT");
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual original duel clock step");
                if((int)Math.floor(Statistics.duration+Actor.now())>window)return;
            }
            throw new AssertionError("actual native duel world clock did not advance");
        }
        private static int deferredPool(Char target){
            DeferedDamage pool=target.buff(DeferedDamage.class);return pool==null?0:pool.getDamage();
        }
        private static void fillNativePack(Hero owner){
            for(int i=0;i<200;i++){
                Item filler=new Shortsword();
                if(!filler.collect(owner.belongings.backpack))return;
            }
            throw new AssertionError("controlled native inventory never became full");
        }
        private static void exercisePrivateEscrow(java.nio.file.Path path,CoopParty party,
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower,
                WarBattleController battle,long[] loanIds,long[] rangedIds)throws Exception{
            Hero a=party.heroes()[0],b=party.heroes()[1];WarEquipmentLoans book=battle.loans();
            Item weapon=book.loan(loanIds[0]).item(),armor=book.loan(loanIds[1]).item(),wand=book.loan(rangedIds[0]).item();
            fillNativePack(a);fillNativePack(b);
            // Specialized wand storage can still accept native wands when ordinary weapon slots are full.
            boolean wandFull=false;
            for(int i=0;i<200;i++){
                Wand filler=new WandOfMagicMissile();
                if(!filler.collect(b.belongings.backpack)){wandFull=true;break;}
            }
            check(wandFull,"controlled specialized wand storage also full");
            int heaps=groundItemCount(weapon);
            int armorHeaps=groundItemCount(armor);
            check(battle.startWave(a),"real native wave starts with controlled full packs");
            PrimordialHero warrior=nativeUnit(HeroClass.WARRIOR);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarEye core=null;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob enemy=null;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:tower.mobs){
                if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarEye)core=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarEye)mob;
                if(Actor.isHostile(warrior,mob)&&!(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarKnight))enemy=mob;
            }
            check(enemy!=null&&core!=null,"actual native wave enemy and core");
            final com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob actualEnemy=enemy;
            final com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarEye actualCore=core;
            final PrimordialHero actualMage=nativeUnit(HeroClass.MAGE);
            Actor.addDelayed(new Actor(){
                {actPriority=VFX_PRIO;}
                @Override protected boolean act(){
                    warrior.damage(10000,actualEnemy,DamageTag.PHYSICAL);
                    check(warrior.isAlive()&&warrior.HP==1,"native warrior one-time lethal protection used, not bypassed");
                    warrior.damage(10000,actualEnemy,DamageTag.PHYSICAL);
                    Actor.remove(this);return true;
                }
            },0);
            CoopFloorDriver driver=new CoopFloorDriver(party);long sequence=0;
            for(int n=0;n<500&&book.loan(loanIds[0]).state()==WarEquipmentLoans.State.HELD;n++){
                Actor due=driver.due();check(due!=null,"native carrier death scheduler");
                if(due instanceof Hero&&driver.recovery(party.slotOf((Hero)due))==null)
                    check(party.inputs().submit(party.slotOf((Hero)due),++sequence,party.inputs().epoch(),Kind.WAIT,-1),"actual commander WAIT");
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"native carrier retirement");
            }
            check(book.loan(loanIds[0]).state()==WarEquipmentLoans.State.RETURNED
                    &&book.loan(loanIds[1]).state()==WarEquipmentLoans.State.RETURNED
                    &&book.loan(loanIds[0]).item()==null&&book.loan(loanIds[1]).item()==null,
                    "actual native carrier death retires both physical loans without blocking");
            java.util.List<Long> first=party.warReturnIds(a),second=party.warReturnIds(b);
            check(first.size()==1&&second.size()==1&&party.warReturnItem(a,first.get(0))==weapon
                    &&party.warReturnItem(b,second.get(0))==armor
                    &&party.warReturnItem(a,second.get(0))==null&&party.warReturnItem(b,first.get(0))==null
                    &&!party.claimWarReturn(b,first.get(0))&&!party.claimWarReturn(a,second.get(0))
                    &&!party.claimWarReturn(a,first.get(0))
                    &&party.ownerOf(weapon)==null&&party.ownerOf(armor)==null
                    &&groundItemCount(weapon)==heaps&&groundItemCount(armor)==armorHeaps,
                    "actual automatic return becomes independent private escrow, no ground or protected manual claim");
            Actor.addDelayed(new Actor(){
                {actPriority=VFX_PRIO;}
                @Override protected boolean act(){
                    actualCore.damage(10000,actualMage,DamageTag.PHYSICAL);Actor.remove(this);return true;
                }
            },0);
            for(int n=0;n<500&&battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.COMMAND;n++){
                Actor due=driver.due();check(due!=null,"native escrow wave scheduler");
                if(due instanceof Hero&&driver.recovery(party.slotOf((Hero)due))==null)
                    check(party.inputs().submit(party.slotOf((Hero)due),++sequence,party.inputs().epoch(),Kind.WAIT,-1),"actual escrow wave WAIT");
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual escrow wave commit");
            }
            check(battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.WAVE_BREAK
                    &&battle.wins()==1&&party.warReturnItem(a,first.get(0))==weapon
                    &&party.warReturnItem(b,second.get(0))==armor&&battle.startWave(b),
                    "native wave resolution and next wave progress while full-pack private custody remains");
            // Actual original floor departure tears down command units and transfers remaining loans.
            tower.onBeforeLevelLeave();
            check(battle.cleanupComplete()&&book.loan(rangedIds[0]).state()==WarEquipmentLoans.State.RETURNED
                    &&book.loan(rangedIds[1]).state()==WarEquipmentLoans.State.RETURNED
                    &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(b),
                    "native cleanup and restriction release are not blocked by full inventories");
            first=party.warReturnIds(a);second=party.warReturnIds(b);
            System.out.println("War escrow diagnostic owner counts="+first.size()+","+second.size()
                    +" wandOwner="+party.slotOf(party.ownerOf(wand))+" pack sizes="+a.belongings.backpack.items.size()+"/"+a.belongings.backpack.capacity()
                    +","+b.belongings.backpack.items.size()+"/"+b.belongings.backpack.capacity());
            for(long id:first)System.out.println("War escrow seat0 id="+id+" type="+party.warReturnItem(a,id).getClass().getSimpleName());
            for(long id:second)System.out.println("War escrow seat1 id="+id+" type="+party.warReturnItem(b,id).getClass().getSimpleName());
            check(first.size()==1&&second.size()==2&&party.warReturnItem(a,first.get(0))==weapon
                    &&party.warReturnItem(b,second.get(0))==armor&&party.warReturnItem(b,second.get(1))==wand
                    &&!party.claimWarReturn(a,first.get(0))&&!party.claimWarReturn(b,second.get(1)),
                    "post-command full packs preserve exact weapon armor and wand, no shared item");
            groundItemCount(weapon);groundItemCount(armor);groundItemCount(wand);
            check(storedKnife(a).quantity()==3&&storedKnife(a).normalDurabilityLeft()==37f,
                    "native stack merge still succeeds for full-pack original seat");
            // Controlled diagnostic branch-floor transfer, using the actual departure hook above and
            // ordinary live party detachment/arrival; production Tower entry remains gated.
            Dungeon.detachCoopFloor();Dungeon.branch=0;Dungeon.depth=1;
            com.shatteredpixel.shatteredpixeldungeon.levels.Level destination=Dungeon.newLevel();
            Dungeon.installCoopLevel(destination,destination.entrance());
            int companionCell=-1;
            for(int offset:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int cell=a.pos+offset;
                if(destination.insideMap(cell)&&destination.passable[cell]&&!destination.pit[cell]
                        &&destination.traps.get(cell)==null&&Actor.findChar(cell)==null){companionCell=cell;break;}
            }
            check(companionCell>=0,"actual next native floor companion cell");
            party.arriveOnFloor(destination,companionCell);
            check(party.warReturnItem(a,first.get(0))==weapon&&party.warReturnItem(b,second.get(0))==armor
                    &&party.warReturnItem(b,second.get(1))==wand,"same physical private objects cross native floor boundary");
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();
            visited.put(Dungeon.depth,destination);
            com.watabou.utils.Bundle save=new com.watabou.utils.Bundle();
            save.put("game",Dungeon.coopGameBundle());save.put("companion",b);save.put("floor",destination);
            save.put("party",party.checkpoint(visited));save.put("schedule",Actor.coopSchedule());
            save.put("hp",new int[]{a.HP,b.HP});
            save.put("return0",first.get(0));save.put("return1",second.get(0));save.put("return2",second.get(1));
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                store.write(save);
            }
            System.out.println("PASS native carrier death, real wave break/next wave, full-pack command exit and new-floor private escrow checkpoint");
        }
        private static void restorePrivateEscrow(java.nio.file.Path path)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle saved=store.read();Dungeon.restoreCoopGameBundle(saved.getBundle("game"));
                Hero b=(Hero)saved.get("companion");b.enableIndependentQuickSlots();
                Hero a=Dungeon.hero;int[] hp=saved.getIntArray("hp");a.HP=hp[0];b.HP=hp[1];
                com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=(com.shatteredpixel.shatteredpixeldungeon.levels.Level)saved.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();
                visited.put(Dungeon.depth,floor);Dungeon.installCoopRestoredLevel(floor,b);
                try(CoopParty party=CoopParty.restoreCheckpoint(floor,a,b,saved.getBundle("party"),saved.getBundle("schedule"),visited)){
                    Actor.validateCoopSchedule(saved.getBundle("schedule"));
                    long[] ids={saved.getLong("return0"),saved.getLong("return1"),saved.getLong("return2")};
                    Hero[] owners={a,b,b};
                    Item[] items=new Item[3];
                    for(int i=0;i<3;i++){
                        Hero owner=owners[i],other=owner==a?b:a;Item item=party.warReturnItem(owner,ids[i]);items[i]=item;
                        check(item!=null&&item.level()==(i==0?4:i==1?3:2)&&party.ownerOf(item)==null
                                &&party.warReturnItem(other,ids[i])==null&&!party.claimWarReturn(other,ids[i])
                                &&!party.claimWarReturn(owner,ids[i]),"fresh JVM exact private escrow owner and full inventory rejection "+i);
                        groundItemCount(item);
                    }
                    check(items[0] instanceof Shortsword&&items[1] instanceof LeatherArmor&&items[2] instanceof WandOfMagicMissile
                            &&((Wand)items[2]).curCharges==1&&((Wand)items[2]).partialCharge==0.375f,"fresh JVM real exact equipment and charge state");
                    for(Hero owner:owners){
                        java.util.List<Item> fillers=new java.util.ArrayList<>();
                        for(Item item:owner.belongings)if(item instanceof Shortsword&&item.level()==0||item instanceof WandOfMagicMissile&&item.level()==0)fillers.add(item);
                        for(Item filler:fillers)filler.detachAll(owner.belongings.backpack);
                    }
                    for(int i=0;i<3;i++)check(party.claimWarReturn(owners[i],ids[i])
                            &&party.ownerOf(items[i])==owners[i]&&!party.claimWarReturn(owners[i],ids[i]),
                            "real original owner native claim, no duplicate after exact physical transfer "+i);
                    check(party.warReturnIds(a).isEmpty()&&party.warReturnIds(b).isEmpty()
                            &&a.buffs(Wand.Charger.class).isEmpty()&&b.buffs(Wand.Charger.class).size()==1,
                            "all private records retired and native wand charger restored only to original seat");
                    check(party.checkpoint(visited).getCollection("war_returns").isEmpty(),"claimed custody no longer persisted");
                    System.out.println("PASS fresh JVM cross-floor original-owner only private escrow reclamation, exact identities and native wand charger");
                }finally{Actor.clear();Dungeon.hero=null;Dungeon.level=null;}
            }
        }
        private static int groundItemCount(Item absent){
            int count=0;
            for(int cell=0;cell<Dungeon.level.length();cell++){
                Heap heap=Dungeon.level.heaps.get(cell);
                if(heap!=null){check(!heap.items.contains(absent),"private loan never appears on shared ground");count+=heap.items.size();}
            }
            return count;
        }
        private static PrimordialHero nativeUnit(HeroClass type){
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:Dungeon.level.mobs)
                if(mob instanceof PrimordialHero&&((PrimordialHero)mob).heroClass()==type)return (PrimordialHero)mob;
            throw new AssertionError("missing actual primordial role "+type);
        }
        private static long[] exerciseRangedLoans(CoopParty party,WarBattleController battle){
            Hero a=party.heroes()[0],b=party.heroes()[1];WarEquipmentLoans book=battle.loans();
            PrimordialHero mage=nativeUnit(HeroClass.MAGE),huntress=nativeUnit(HeroClass.HUNTRESS);
            check(battle.controls(mage)&&battle.controls(huntress),"actual mage and huntress share live source");
            Wand wand=new WandOfMagicMissile();wand.level(2);wand.identify(false);wand.cursed=false;wand.cursedKnown=true;wand.curChargeKnown=true;
            wand.curCharges=1;wand.partialCharge=0.375f;
            int firstChargers=a.buffs(Wand.Charger.class).size(),secondChargers=b.buffs(Wand.Charger.class).size();
            check(wand.collect(b.belongings.backpack)&&a.buffs(Wand.Charger.class).size()==firstChargers
                    &&b.buffs(Wand.Charger.class).size()==secondChargers+1,"native wand charger belongs only to lender's Hero");
            long w=book.lend(b,mage.id(),WarEquipmentLoans.Slot.WAND,wand);
            check(book.loan(w).item()==wand&&party.ownerOf(wand)==null&&b.buffs(Wand.Charger.class).size()==secondChargers
                    &&a.buffs(Wand.Charger.class).size()==firstChargers&&wand.curCharges==1&&wand.partialCharge==0.375f
                    &&!book.takeBack(a,w),"native lender-only wand detach/charge conservation, wrong seat rejected");
            check(book.takeBack(b,w)&&party.ownerOf(wand)==b&&b.buffs(Wand.Charger.class).size()==secondChargers+1
                    &&a.buffs(Wand.Charger.class).size()==firstChargers,"native returned wand renews exactly one lender charger");

            MissileWeapon ammo=new ThrowingKnife();ammo.quantity(3);ammo.identify(false);ammo.cursed=false;ammo.cursedKnown=true;
            ammo.setNormalDurability(37f);
            check(ammo.collect(a.belongings.backpack)&&party.ownerOf(ammo)==a&&ammo.quantity()==3,
                    "real source stack, native owner and quantity");
            int peerQuantity=0;
            for(Item item:b.belongings)if(item instanceof ThrowingKnife)peerQuantity+=item.quantity();
            long m=book.lend(a,huntress.id(),WarEquipmentLoans.Slot.MISSILE,ammo,2);
            MissileWeapon detached=(MissileWeapon)book.loan(m).item();
            check(detached!=ammo&&detached.quantity()==2&&ammo.quantity()==1&&party.ownerOf(ammo)==a
                    &&party.ownerOf(detached)==null&&ammo.normalDurabilityLeft()==37f&&detached.normalDurabilityLeft()==100f,
                    "native exact split quantity and total 237 durability preserved without preparing a throw");
            check(!book.takeBack(b,m)&&book.takeBack(a,m)&&ammo.quantity()==3&&ammo.normalDurabilityLeft()==37f
                    &&party.ownerOf(ammo)==a&&book.loan(m).item()==null,"native original owner merge conserves stack and durability");
            int peerAfter=0;for(Item item:b.belongings)if(item instanceof ThrowingKnife)peerAfter+=item.quantity();
            check(peerQuantity==peerAfter,"companion missile stack unchanged by foreign loan");

            long[] held={book.lend(b,mage.id(),WarEquipmentLoans.Slot.WAND,wand),
                    book.lend(a,huntress.id(),WarEquipmentLoans.Slot.MISSILE,ammo,2)};
            verifyRangedHeld(party,book,held);
            System.out.println("PASS native wand charging ownership, exact missile quantity/durability split and merge; full backpack pending physical custody");
            return held;
        }
        private static MissileWeapon storedKnife(Hero owner){
            for(Item item:owner.belongings)if(item instanceof ThrowingKnife)return (MissileWeapon)item;
            throw new AssertionError("missing native remaining knife stack");
        }
        private static void verifyRangedHeld(CoopParty party,WarEquipmentLoans book,long[] ids){
            Hero a=party.heroes()[0],b=party.heroes()[1];
            WarEquipmentLoans.Loan w=book.loan(ids[0]),m=book.loan(ids[1]);
            check(w.state()==WarEquipmentLoans.State.HELD&&w.lenderSeat()==1&&w.lenderId()==b.id()
                    &&w.item() instanceof WandOfMagicMissile&&party.ownerOf(w.item())==null,"actual saved wand physical custody owner");
            Wand wand=(Wand)w.item();
            check(wand.level()==2&&wand.curCharges==1&&wand.partialCharge==0.375f
                    &&b.buffs(Wand.Charger.class).isEmpty()&&a.buffs(Wand.Charger.class).isEmpty(),
                    "held original wand does not charge in either bag during native battle");
            check(m.state()==WarEquipmentLoans.State.HELD&&m.lenderSeat()==0&&m.lenderId()==a.id()
                    &&m.item() instanceof ThrowingKnife&&party.ownerOf(m.item())==null,"actual saved missile custody owner");
            MissileWeapon detached=(MissileWeapon)m.item(),remaining=storedKnife(a);
            check(detached.quantity()==2&&remaining.quantity()==1&&detached.normalDurabilityLeft()==100f
                    &&remaining.normalDurabilityLeft()==37f,"exact held remainder and detached stack across native battle and JVM");
        }
        private static void verifyRangedReturned(CoopParty party,WarEquipmentLoans book,long[] ids,Item wand){
            Hero a=party.heroes()[0],b=party.heroes()[1];
            check(book.loan(ids[0]).state()==WarEquipmentLoans.State.RETURNED&&book.loan(ids[0]).item()==null
                    &&party.ownerOf(wand)==b&&wand instanceof WandOfMagicMissile&&b.buffs(Wand.Charger.class).size()==1
                    &&a.buffs(Wand.Charger.class).isEmpty(),"actual wave/exit returns wand and only original lender charger");
            MissileWeapon remaining=storedKnife(a);
            check(book.loan(ids[1]).state()==WarEquipmentLoans.State.RETURNED&&book.loan(ids[1]).item()==null
                    &&remaining.quantity()==3&&remaining.normalDurabilityLeft()==37f,"actual wave/exit returns exact original missile quantity/durability");
            for(Item item:b.belongings)check(!(item instanceof ThrowingKnife),"original peer never receives missile loan");
        }
        private static void soloLoanRegression(){
            com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.selectedClass=HeroClass.WARRIOR;
            Dungeon.seed=123456789L;Dungeon.daily=Dungeon.dailyReplay=false;Dungeon.customSeedText="";
            Dungeon.init();Dungeon.challenges|=Challenges.TEST_MODE;
            Dungeon.branch=com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel.BRANCH;
            Dungeon.depth=1;
            Dungeon.depth=Dungeon.scheduleTowerBossOverride(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossGenerator.WAR_KNIGHT_ID);
            com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower=
                    (com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel)Dungeon.newLevel();
            Dungeon.installCoopInitialLevel(tower);Hero hero=Dungeon.hero;
            try{
                int arena=-1;
                for(int cell=0;cell<tower.length();cell++)
                    if(tower.isBossArenaCell(cell)&&tower.insideMap(cell)&&tower.passable[cell]&&tower.traps.get(cell)==null&&Actor.findChar(cell)==null){arena=cell;break;}
                check(arena>=0&&CoopParty.active()==null,"actual single-player native War arena");
                hero.pos=arena;tower.occupyCell(hero);
                WarBattleController battle=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(hero);
                check(battle!=null&&battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.PREPARATION,"native solo preparation");
                PrimordialHero unit=nativeUnit(HeroClass.WARRIOR);WarEquipmentLoans book=battle.loans();
                Item weapon=new Shortsword();weapon.identify(false);weapon.cursed=false;weapon.cursedKnown=true;
                check(weapon.collect(hero.belongings.backpack)&&book.canConfigure(unit.id()),"legacy implicit solo owner still authorized");
                long id=book.lend(unit.id(),WarEquipmentLoans.Slot.WEAPON,weapon);
                check(book.loan(id).item()==weapon&&book.loan(id).lenderSeat()==-1
                        &&!hero.belongings.contains(weapon)&&book.takeBack(id)&&hero.belongings.contains(weapon),
                        "original unscoped solo borrow and return, legacy metadata unchanged");
                long pending=book.lend(unit.id(),WarEquipmentLoans.Slot.WEAPON,weapon);
                check(battle.issueOrder(unit.id(),OrderKind.HOLD,unit.pos,-1)&&battle.startWave(),"original solo implicit order and wave start");
                tower.onBeforeLevelLeave();
                check(battle.cleanupComplete()&&book.loan(pending).state()==WarEquipmentLoans.State.RETURNED
                        &&hero.belongings.contains(weapon)&&Dungeon.hero==hero,"native solo floor exit loan return");
                System.out.println("PASS actual generated single-player War original implicit command/loan/wave/cleanup regression");
            }finally{Actor.clear();Dungeon.hero=null;Dungeon.level=null;}
        }
        private static void verifyProtectedBurning(CoopParty party,WarBattleController battle,Burning[] prior,Item[] held){
            CoopFloorDriver driver=new CoopFloorDriver(party);
            for(int seat=0;seat<2;seat++){
                Hero h=party.heroes()[seat];Burning fire=prior[seat];
                check(h.buff(Burning.class)==fire&&fire.iconTextDisplay().equals("8")
                        &&h.belongings.backpack.contains(held[seat])&&held[seat].quantity()==2
                        &&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(h)==battle,
                        "actual existing original burn and private physical stack persist into native protection");
                int hp=h.HP,shield=h.shielding(),cell=h.pos;long ownLoss=party.combatStats().run(seat).otherLoss;
                int flame=Blob.volumeAt(cell,Fire.class);
                com.watabou.utils.Bundle before=new com.watabou.utils.Bundle();fire.storeInBundle(before);
                // Controlled deadlines only: original actor scheduler must
                // execute this exact live buff while both real War leases hold.
                for(Actor actor:Actor.all())Actor.rebaseCoopActor(actor,100f);
                Actor.rebaseCoopActor(fire,0f);
                check(driver.due()==fire,"actual persistent original buff scheduled on protected commander");
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native scheduled fire tick");
                check(h.HP==hp&&h.shielding()==shield&&party.combatStats().run(seat).otherLoss==ownLoss
                        &&h.belongings.backpack.contains(held[seat])&&held[seat].quantity()==2
                        &&Blob.volumeAt(cell,Fire.class)==flame,
                        "actual commander protection prevents native persistent private destruction and ground ignition seat="+seat);
                com.watabou.utils.Bundle after=new com.watabou.utils.Bundle();fire.storeInBundle(after);
                check(after.getFloat("left")==before.getFloat("left")-1f
                        &&after.getInt("burnIncrement")==before.getInt("burnIncrement")
                        &&fire.nextTurnDamage().length==0,
                        "native burning duration advances once but private burn age/predicted damage remains protected");
                System.out.println("PASS actual full native War commander preexisting burning tick, physical custody and timer seat="+seat);
            }
            // The actual ordinary Fire blob must also not attach a new
            // burning effect to either protected original commander.
            int[] hp=new int[2];
            for(int seat=0;seat<2;seat++){
                Hero h=party.heroes()[seat];Buff.detach(h,Burning.class);hp[seat]=h.HP;
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(Blob.seed(h.pos,2,Fire.class));
            }
            Fire blob=(Fire)Dungeon.level.blobs.get(Fire.class);
            for(Actor actor:Actor.all())Actor.rebaseCoopActor(actor,100f);
            Actor.rebaseCoopActor(blob,0f);
            check(driver.due()==blob&&driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native ordinary Fire actor under both commander leases");
            for(int seat=0;seat<2;seat++){
                Hero h=party.heroes()[seat];
                check(h.HP==hp[seat]&&h.buff(Burning.class)==null&&h.belongings.backpack.contains(held[seat])
                        &&held[seat].quantity()==2,"actual new native Fire attachment blocked both seats, terrain still evolves");
            }
            System.out.println("PASS ordinary native Fire evolves around both protected original commanders without new Burning");
        }
        private static void protectedBoth(CoopParty party,com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController battle){
            Hero a=party.heroes()[0],b=party.heroes()[1];
            check(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(a)==battle
                    &&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(b)==battle
                    &&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(battle.liveOwner()),
                    "real native matching two commander markers plus actual boss protection");
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.HungerKnightMagicLease first=
                    a.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.HungerKnightMagicLease.class);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.HungerKnightMagicLease second=
                    b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.HungerKnightMagicLease.class);
            check(first!=null&&second!=null&&first!=second
                    &&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.HungerKnightMagicLease.hasWar(a,battle.ownerId(),battle.encounterToken())
                    &&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.HungerKnightMagicLease.hasWar(b,battle.ownerId(),battle.encounterToken())
                    &&a.buff(MagicImmune.class)!=b.buff(MagicImmune.class),"actual independent per-owner matching magic leases");
        }
        private static void released(CoopParty party,boolean earlierImmunity){
            Hero a=party.heroes()[0],b=party.heroes()[1];
            for(Hero h:party.heroes()){
                check(!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(h)
                        &&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.class)==null
                        &&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.HungerKnightMagicLease.class)==null,
                        "actual phase/exit removes both native protection markers and lease");
                check((h.buff(MagicImmune.class)!=null)==earlierImmunity,"only legitimate preexisting immunity remains");
            }
            if(earlierImmunity)check(b.buff(MagicImmune.class).cooldown()-a.buff(MagicImmune.class).cooldown()>25f
                    &&b.buff(MagicImmune.class).cooldown()-a.buff(MagicImmune.class).cooldown()<35f,
                    "distinct preexisting magic durations restored to exact owners, no lease left");
        }
        private static void restoreAndFinish(java.nio.file.Path path)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle saved=store.read();
                Dungeon.restoreCoopGameBundle(saved.getBundle("game"));
                Hero companion=(Hero)saved.get("companion");companion.enableIndependentQuickSlots();
                int[] hp=saved.getIntArray("hp");Dungeon.hero.HP=hp[0];companion.HP=hp[1];
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel tower=
                        (com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel)saved.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=
                        new java.util.HashMap<>();visited.put(Dungeon.depth,tower);
                Dungeon.installCoopRestoredLevel(tower,companion);
                try(CoopParty party=CoopParty.restoreCheckpoint(tower,Dungeon.hero,companion,saved.getBundle("party"),saved.getBundle("schedule"),visited)){
                    com.watabou.utils.Random.restoreCoopBase(saved.getLong("rng"));
                    CoopFloorDriver driver=new CoopFloorDriver(party,null,saved.getBundle("driver"));
                    com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleController battle=
                            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(companion);
                    check(battle!=null&&battle.ownerId()==saved.getInt("nativeWarOwner")&&battle.encounterToken().equals(saved.getString("nativeWarToken"))
                            &&battle.companionSeat()==saved.getInt("nativeWarSeat")&&battle.companionSeat()==companion.pos
                            &&battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.COMMAND
                            &&battle.waveIndex()==1&&Actor.findById(battle.id())==battle,"exact native restored command actor and companion identity");
                    protectedBoth(party,battle);
                    WarEquipmentLoans book=battle.loans();
                    long[] heldIds={saved.getLong("warLoan0"),saved.getLong("warLoan1")};
                    Item[] restoredLoans={null,null};
                    for(int seat=0;seat<2;seat++){
                        WarEquipmentLoans.Loan loan=book.loan(heldIds[seat]);
                        check(loan!=null&&loan.state()==WarEquipmentLoans.State.HELD&&loan.lenderSeat()==seat
                                &&loan.lenderId()==party.heroes()[seat].id()&&loan.item()!=null
                                &&loan.item().level()==(seat==0?4:3)&&party.ownerOf(loan.item())==null,
                                "fresh native exact loan metadata, owner identity and equipment level "+seat);
                        restoredLoans[seat]=loan.item();
                        check(!book.takeBack(party.heroes()[1-seat],heldIds[seat]),"fresh wrong owner rejected "+seat);
                    }
                    long[] rangedIds={saved.getLong("warRanged0"),saved.getLong("warRanged1")};
                    verifyRangedHeld(party,book,rangedIds);
                    Item restoredWand=book.loan(rangedIds[0]).item();
                    check(!book.takeBack(party.heroes()[0],rangedIds[0])&&!book.takeBack(party.heroes()[1],rangedIds[1]),"fresh ranged loan crossed-owner rejection");
                    Actor.validateCoopSchedule(saved.getBundle("schedule"));
                    for(int i=0;i<2;i++)party.inputs().setConnected(i,true);
                    long sequence=Math.max(party.inputs().lastSequence(0),party.inputs().lastSequence(1));
                    // Controlled acceleration through actual native lethal core
                    // damage and the actual scheduled resolution. Do not call
                    // finishCommand, write phase, or inject a victory counter.
                    for(int wave=1;wave<=3;wave++){
                        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarEye objective=null;
                        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.PrimordialHero source=null;
                        for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:tower.mobs){
                            if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarEye)
                                objective=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarEye)mob;
                            if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.PrimordialHero
                                    &&battle.controls((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.PrimordialHero)mob))
                                source=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.PrimordialHero)mob;
                        }
                        check(objective!=null&&source!=null&&battle.waveIndex()==wave,"actual live first/next wave core and native source");
                        final com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarEye core=objective;
                        final com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.PrimordialHero unit=source;
                        Actor.addDelayed(new Actor(){
                            {actPriority=VFX_PRIO;}
                            @Override protected boolean act(){
                                core.damage(10000,unit,DamageTag.PHYSICAL);Actor.remove(this);return true;
                            }
                        },0);
                        for(int n=0;n<400&&battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.COMMAND;n++){
                            Actor due=driver.due();check(due!=null,"native command resolution scheduler");
                            if(due instanceof Hero&&driver.recovery(party.slotOf((Hero)due))==null)
                                check(party.inputs().submit(party.slotOf((Hero)due),++sequence,party.inputs().epoch(),Kind.WAIT,-1),"real command resolution WAIT");
                            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native wave resolution");
                        }
                        check(battle.wins()==wave,"actual native lethal core earned exactly one victory");
                        if(wave<3){
                            check(battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.WAVE_BREAK,
                                    "actual original wave break");
                            protectedBoth(party,battle);
                            if(wave==1) {
                                for(int seat=0;seat<2;seat++){
                                    WarEquipmentLoans.Loan loan=book.loan(heldIds[seat]);
                                    if(loan.state()==WarEquipmentLoans.State.HELD){
                                        check(!book.takeBack(party.heroes()[1-seat],heldIds[seat]),"wave break crossed return rejected "+seat);
                                        check(book.takeBack(party.heroes()[seat],heldIds[seat]),"actual wave-break owner return "+seat);
                                    }
                                    check(loan.state()==WarEquipmentLoans.State.RETURNED&&party.ownerOf(restoredLoans[seat])==party.heroes()[seat],
                                            "native wave-break or unit death returns only to lender "+seat);
                                }
                                for(int i=0;i<2;i++){
                                    WarEquipmentLoans.Loan loan=book.loan(rangedIds[i]);
                                    if(loan.state()==WarEquipmentLoans.State.HELD)
                                        check(book.takeBack(party.heroes()[1-i],rangedIds[i]),"real ranged wave-break original lender return "+i);
                                }
                                verifyRangedReturned(party,book,rangedIds,restoredWand);
                            }
                            check(battle.startWave(party.heroes()[wave%2]),"real next wave honors protected companion reservation");
                            protectedBoth(party,battle);
                        }
                    }
                    check(battle.phase()==com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.DUEL_READY
                            &&battle.protectsBoss()&&!battle.protectsHero(),"native command completion, only Boss protected until duel");
                    released(party,true);
                    for(int seat=0;seat<2;seat++)check(book.loan(heldIds[seat]).state()==WarEquipmentLoans.State.RETURNED
                            &&party.ownerOf(restoredLoans[seat])==party.heroes()[seat],"actual command completion retains original owner inventory "+seat);
                    verifyRangedReturned(party,book,rangedIds,restoredWand);
                    check(battle.liveOwner().interact(party.heroes()[1])&&!battle.protectsBoss(),"actual original next duel phase releases boss");
                    released(party,true);
                    System.out.println("PASS fresh JVM exact native War actor/dual lease receipt, each real lethal core and wave break, original duel-ready/duel protection released");
                }finally{Actor.clear();Dungeon.hero=null;Dungeon.level=null;}
            }
        }

    }


    /** Normal, genuinely generated Tower atmosphere; branch admission remains closed. */
    public static final class TowerConstructionSmoke {
        public static com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel tower;
        public static CoopParty party;
        public static CoopFloorDriver driver;
        public static com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerConstructionController controller;
        private static final int ROCK = com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.TERRAIN_COLLAPSE_WARNING;

        public static void generation() throws Exception {
            com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.selectedClass=HeroClass.WARRIOR;
            Dungeon.seed=5104L;Dungeon.daily=Dungeon.dailyReplay=false;Dungeon.customSeedText="";
            Dungeon.init();com.watabou.utils.Random.initCoopBase();
            Dungeon.branch=com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel.BRANCH;Dungeon.depth=2;
            Hero b=new Hero();b.enableIndependentQuickSlots();b.live();
            HeroRandomizer.setupNewRun(b,HeroClass.WARRIOR);HeroClass.WARRIOR.initHero(b);
            tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel)Dungeon.newLevel();
            check(tower.feeling==com.shatteredpixel.shatteredpixeldungeon.levels.Level.Feeling.CONSTRUCTION
                    &&!(tower instanceof com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel),
                    "actual randomly generated original CONSTRUCTION floor from fixed seed");
            Dungeon.installCoopInitialLevel(tower);
            Hero a=Dungeon.hero;int spawn=-1;
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int c=a.pos+off;
                if(tower.insideMap(c)&&tower.passable[c]&&!tower.pit[c]&&tower.traps.get(c)==null&&Actor.findChar(c)==null){spawn=c;break;}
            }
            check(spawn>=0,"actual companion spawn");
            b.viewDistance=tower.viewDistance;
            party=CoopParty.attach(tower,a,b,spawn);
            // Controlled fixture only: isolate environmental controller from
            // unrelated unadmitted ordinary Tower monster combat. Native
            // map/painter, randomness, warning, damage and recovery are real.
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:tower.mobs.toArray(new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob[0]))
                m.destroyWithoutRewards();
            for(Hero h:party.heroes()){h.lvl=30;h.updateHT(true);h.HP=h.HT;h.belongings.armor=null;}
            controller=tower.constructionController();
            check(controller!=null&&Actor.findById(controller.id())==controller&&controller.remaining()==15f,
                    "native floor creates original 15-turn controller");
            driver=new CoopFloorDriver(party);
        }
        static void inputWaitStep(){
            Actor due=driver.due();check(due!=null,"actual controller scheduler alive");
            if(due instanceof Hero&&driver.recovery(party.slotOf((Hero)due))==null&&!party.inputs().standby(party.slotOf((Hero)due))){
                int seat=party.slotOf((Hero)due);
                check(party.inputs().submit(seat,party.inputs().lastSequence(seat)+1,party.inputs().epoch(),Kind.WAIT,-1),"actual WAIT");
            }
            long epoch=party.inputs().epoch();
            CoopFloorDriver.Result result=driver.advanceOne();
            check(result==CoopFloorDriver.Result.ADVANCED
                    ||(result==CoopFloorDriver.Result.NEED_INPUT&&party.inputs().epoch()!=epoch),
                    "native scheduler event "+due.getClass().getSimpleName()+" result="+result);
        }
        public static void warning(int victim){
            for(int n=0;n<2500;n++){
                if(driver.due()==controller&&controller.remaining()<=5f&&controller.warningCells().length==0
                        &&controller.cooldown()<=2.001f&&Actor.absoluteTime()+controller.cooldown()>=12.999f){
                    long epoch=party.inputs().epoch();
                    for(int s=0;s<2;s++)if(!party.incapacitated(party.heroes()[s])){
                        check(party.inputs().submit(s,party.inputs().lastSequence(s)+1,epoch,Kind.STANDBY_ON,-1),"actual held waiting");
                        check(party.inputs().standby(s),"queued standby before original warning");
                    }
                    check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"real warning actor");
                    check(party.inputs().epoch()>epoch&&!party.inputs().standby(0)&&!party.inputs().standby(1),"native warning revokes both automation leases");
                    break;
                }
                inputWaitStep();
            }
            check(Math.abs(Actor.absoluteTime()-13f)<.001f&&controller.remaining()==2f,"original two-turn boundary at t=13");
            int open=0;for(int c=0;c<tower.length();c++)if(tower.insideMap(c)&&!tower.solid[c])open++;
            int[] marks=controller.warningCells();
            check(marks.length==Math.round(open*.4f),"original 40 percent uniformly marked geometry");
            java.util.BitSet warning=new java.util.BitSet();
            for(int c:marks){check(tower.insideMap(c)&&!tower.solid[c]&&!warning.get(c),"unique native fall area");warning.set(c);}
            Hero hit=party.heroes()[victim],safe=party.heroes()[1-victim];
            int p=-1,q=-1;
            for(int c:marks)if(free(c)&&c!=safe.pos){
                for(int d=0;d<tower.length();d++)if(free(d)&&!warning.get(d)&&d!=hit.pos&&tower.distance(c,d)>12){p=c;q=d;break;}
                if(p>=0)break;
            }
            check(p>=0&&q>=0,"real separated warning and safe cells");
            // Controlled positioning: neither the chosen geometry nor the
            // original warning timer are edited; actual impact follows it.
            hit.pos=p;safe.pos=q;party.refreshVision();
            verifyViews();
            check(warning.get(hit.pos)&&!warning.get(safe.pos),"real victim on warning and other outside");
            System.out.println("PASS genuine original "+tower.getClass().getSimpleName()+" warning t=13 cells="+marks.length+" seat="+victim);
        }
        private static boolean free(int c){
            return tower.insideMap(c)&&tower.passable[c]&&!tower.pit[c]&&tower.traps.get(c)==null&&Actor.findChar(c)==null;
        }
        static void verifyViews(){
            java.util.BitSet actual=new java.util.BitSet();
            for(int c:controller.warningCells())actual.set(c);
            int privateCount=0;
            for(int s=0;s<2;s++){
                CoopWorldJournal.Frame f=driver.journal().snapshot(s);
                boolean[] fov=f.renderFov(),personal=f.personalFov(),other=driver.journal().snapshot(1-s).personalFov();
                check(java.util.Arrays.equals(fov,f.teamFov()),"normal native warnings use actual shared view");
                java.util.BitSet marks=new java.util.BitSet();
                int[] hazards=f.hazards();
                for(int i=0;i<hazards.length;i+=2)if((hazards[i+1]&ROCK)!=0)marks.set(hazards[i]);
                for(int c=0;c<fov.length;c++){
                    check(marks.get(c)==(actual.get(c)&&fov[c]),"exact per-recipient visible rock geometry seat="+s+" cell="+c);
                    if(marks.get(c)&&personal[c]&&!other[c])privateCount++;
                }
            }
            check(privateCount>0,"actual disjoint personal FOV warnings still shared in normal rendering");
        }
        public static void impact(int victim){
            Hero hit=party.heroes()[victim],safe=party.heroes()[1-victim];
            int hp=hit.HP,other=safe.HP;
            for(int n=0;n<2500&&controller.warningCells().length>0;n++)inputWaitStep();
            check(Math.abs(Actor.absoluteTime()-15f)<.001f&&controller.remaining()==15f&&controller.warningCells().length==0,"actual original strike t=15 and rearm");
            check(hit.HP<=hp-35&&hit.HP>=hp-70&&safe.HP==other,"native depth30 physical damage only marked victim, actual "+(hp-hit.HP));
            check(hit.buff(Paralysis.class)!=null&&safe.buff(Paralysis.class)==null,"native marked victim paralysis only");
            verifyEmpty();
            System.out.println("PASS original real RockfallTrap impact t=15 seat="+victim+" HP loss="+(hp-hit.HP)+" safe partner unchanged");
        }
        private static void verifyEmpty(){
            for(int s=0;s<2;s++){
                int[] data=driver.journal().snapshot(s).hazards();
                for(int i=1;i<data.length;i+=2)check((data[i]&ROCK)==0,"warning clears after original impact");
            }
        }
        private static void revisit(int victim)throws Exception{
            // Native controlled migration (not a production branch vote):
            // leave while the original warning is partially elapsed and
            // install a real adjacent Tower floor, then revisit the retained
            // original floor through the same native migration hooks.
            while(Actor.absoluteTime()<14f)inputWaitStep();
            float left=controller.remaining();int[] before=controller.warningCells();
            check(left==1f,"one elapsed warning turn before real floor departure");
            java.lang.reflect.Method leave=CoopParty.class.getDeclaredMethod("leaveFloor");leave.setAccessible(true);
            leave.invoke(party);
            Dungeon.depth=1;
            com.shatteredpixel.shatteredpixeldungeon.levels.Level other=Dungeon.newLevel();
            Dungeon.installCoopLevel(other,other.entrance());
            party.arriveOnFloor(other,arrival(other));
            check(!Actor.all().contains(controller),"old floor clock inactive on genuine adjacent floor");
            leave.invoke(party);
            Dungeon.depth=2;Dungeon.installCoopLevel(tower,tower.entrance());
            party.arriveOnFloor(tower,arrival(tower));
            driver=new CoopFloorDriver(party);
            check(Actor.findById(controller.id())==controller&&controller.remaining()==left
                    &&java.util.Arrays.equals(before,controller.warningCells()),"retained real warning geometry and exact remaining time, no reroll/extra hero offset");
            float until=Actor.absoluteTime()+left;
            Hero h=party.heroes()[victim];Hero safe=party.heroes()[1-victim];int p=-1,q=-1;
            for(int c:before)if(free(c)){p=c;break;}
            for(int c=0;c<tower.length();c++)if(free(c)&&java.util.Arrays.binarySearch(before,c)<0&&c!=p){q=c;break;}
            check(p>=0&&q>=0,"actual retained floor fixture cells");h.pos=p;safe.pos=q;party.refreshVision();
            int hp=h.HP,sp=safe.HP;
            for(int n=0;n<2500&&controller.warningCells().length>0;n++)inputWaitStep();
            check(Actor.absoluteTime()==until&&h.HP<hp&&safe.HP==sp&&controller.remaining()==15f,
                    "revisited native strike resolves once on retained due time");
            System.out.println("PASS actual adjacent Tower floor generation and retained construction revisit one remaining turn seat="+victim);
        }
        private static int arrival(com.shatteredpixel.shatteredpixeldungeon.levels.Level floor){
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int c=Dungeon.hero.pos+off;
                if(floor.insideMap(c)&&floor.passable[c]&&!floor.pit[c]&&floor.traps.get(c)==null&&Actor.findChar(c)==null)return c;
            }
            throw new AssertionError("controlled real adjacent arrival cell");
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];int victim=Integer.parseInt(args[1]);
            java.nio.file.Path path=Paths.get(args[2]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-construction-smoke-"),"0.3.2fix1",1006);
            try {
                if(mode.equals("read")){
                    try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                        com.watabou.utils.Bundle saved=store.read();
                        Dungeon.restoreCoopGameBundle(saved.getBundle("game"));
                        Hero peer=(Hero)saved.get("peer");peer.enableIndependentQuickSlots();
                        tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel)saved.get("floor");
                        java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();
                        visited.put(Dungeon.depth,tower);Dungeon.installCoopRestoredLevel(tower,peer);
                        party=CoopParty.restoreCheckpoint(tower,Dungeon.hero,peer,saved.getBundle("party"),saved.getBundle("schedule"),visited);
                        com.watabou.utils.Random.restoreCoopBase(saved.getLong("rng"));
                        driver=new CoopFloorDriver(party,null,saved.getBundle("driver"));
                        controller=tower.constructionController();
                        check(controller!=null&&controller.id()==saved.getInt("actor")&&Actor.findById(controller.id())==controller
                                &&controller.remaining()==2f&&Actor.absoluteTime()==13f
                                &&java.util.Arrays.equals(controller.warningCells(),saved.getIntArray("marks")),"fresh JVM exact original schedule, immutable warning and remaining clock");
                        party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);
                        verifyViews();impact(victim);
                    }
                } else {
                    generation();warning(victim);
                    if(mode.equals("write")){
                        java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,tower);
                        com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();
                        b.put("game",Dungeon.coopGameBundle());b.put("peer",party.heroes()[1]);b.put("floor",tower);
                        b.put("party",party.checkpoint(visited));b.put("schedule",Actor.coopSchedule());b.put("driver",driver.checkpoint());
                        b.put("rng",com.watabou.utils.Random.coopBaseState());b.put("actor",controller.id());b.put("marks",controller.warningCells());
                        try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(b);}
                        System.out.println("PASS genuine construction pending warning native exact checkpoint");
                    } else if(mode.equals("revisit")){
                        revisit(victim);
                    } else {
                        impact(victim);
                        Hero primary=party.heroes()[0],peer=party.heroes()[1];
                        party.defeat(primary);
                        check(party.incapacitated(primary)&&!party.incapacitated(peer),"controlled primary downed fixture");
                        check(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerConstructionController.active()==controller,"floor clock belongs to surviving companion");
                        for(int n=0;n<4000&&controller.warningCells().length==0;n++)inputWaitStep();
                        check(Math.abs(Actor.absoluteTime()-28f)<.001f&&controller.remaining()==2f,"surviving companion receives next genuine 15-turn cycle");
                        System.out.println("PASS actual companion-only original next warning t=28 after primary incapacitation");
                    }
                }
            } finally {
                if(party!=null)party.close();
                Actor.clear();Dungeon.hero=null;Dungeon.level=null;
            }
        }
    }

    /** Genuine original CHAOS floor; deterministic fixture RNG selects the
     * original event roll, never assigns the event or timer. Admission closed. */
    public static final class TowerChaosSmoke {
        public static com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel tower;
        public static com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController controller;
        public static CoopParty party;
        public static CoopFloorDriver driver;
        public static Wand[] wands=new Wand[2];
        public static int[] targets=new int[2];
        public static void generation(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.Event event)throws Exception {
            generation(event,HeroClass.WARRIOR,HeroClass.WARRIOR);
        }
        private static void generation(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.Event event,HeroClass first,HeroClass second)throws Exception {
            com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.selectedClass=first;
            Dungeon.seed=5006L;Dungeon.daily=Dungeon.dailyReplay=false;Dungeon.customSeedText="";
            Dungeon.init();com.watabou.utils.Random.initCoopBase();
            Dungeon.branch=com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel.BRANCH;Dungeon.depth=2;
            Hero peer=new Hero();peer.enableIndependentQuickSlots();peer.live();
            HeroRandomizer.setupNewRun(peer,second);second.initHero(peer);
            tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel)Dungeon.newLevel();
            check(tower.feeling==com.shatteredpixel.shatteredpixeldungeon.levels.Level.Feeling.CHAOS
                    &&!(tower instanceof com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel),
                    "actual seeded original CHAOS normal floor");
            // The original native Random.element chooses the requested event
            // from its own four-entry distribution; no event field is edited.
            com.watabou.utils.Random.restoreCoopBase(((long)event.ordinal())<<46);
            Dungeon.installCoopInitialLevel(tower);
            Hero a=Dungeon.hero;int spawn=-1;
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int c=a.pos+off;
                if(free(c)){spawn=c;break;}
            }
            check(spawn>=0,"real companion arrival");
            peer.viewDistance=tower.viewDistance;party=CoopParty.attach(tower,a,peer,spawn);
            controller=tower.chaosController();
            check(controller!=null&&controller.event()==event&&controller.remaining()==50f
                    &&controller.energy()==0f&&!controller.optimized()&&Actor.findById(controller.id())==controller,
                    "actual native event roll and 50-turn clock expected="+event+" actual="+(controller==null?null:controller.event()));
            // Isolate unrelated (not admitted) Tower enemy AI during this
            // environmental mechanic; native spawner itself remains registered.
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:tower.mobs.toArray(new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob[0]))
                m.destroyWithoutRewards();
            for(Actor actor:Actor.all())if(actor instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MobSpawner)actor.postpone(100f);
            for(int s=0;s<2;s++){
                Hero h=party.heroes()[s];h.lvl=30;h.updateHT(true);h.HP=h.HT;
                Wand wand=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfDisintegration();
                wand.level(11);wand.identify(false);wand.cursed=false;wand.cursedKnown=true;
                check(wand.collect(h.belongings.backpack),"controlled actual identified physical wand");
                wand.curCharges=wand.maxCharges;wand.partialCharge=.25f;wands[s]=wand;
            }
            party.refreshVision();driver=new CoopFloorDriver(party);
            for(int s=0;s<2;s++){
                Hero h=party.heroes()[s];targets[s]=-1;
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                    int c=h.pos+off;if(free(c)&&wands[s].coopCanZap(h,c)){targets[s]=c;break;}
                }
                check(targets[s]>=0,"actual original legal ground wand target seat="+s);
            }
            readout(0f);
        }
        private static boolean free(int c){
            return tower.insideMap(c)&&tower.passable[c]&&!tower.pit[c]&&tower.traps.get(c)==null&&Actor.findChar(c)==null;
        }
        private static void readout(float energy){
            for(int s=0;s<2;s++){
                ChaosMagicEnergy b=party.heroes()[s].buff(ChaosMagicEnergy.class);
                check(b!=null&&b.target==party.heroes()[s]&&Math.abs(b.energy()-energy)<.001f,"actual separate owner energy buff "+s);
                boolean owned=false;
                for(CoopBuffDetails.Row row:driver.journal().snapshot(s).selfBuffDetails)
                    if(row.icon==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.WAND&&row.mode.equals(CoopBuffDetails.NATIVE)
                            &&row.metric.equals(com.shatteredpixel.shatteredpixeldungeon.messages.Messages.decimalFormat("#.##",energy))){owned=true;break;}
                check(owned,"actual native private readout metric seat="+s+" energy="+energy);
            }
        }
        private static void step(){
            Actor due=driver.due();check(due!=null,"real world scheduler");
            if(due instanceof Hero&&driver.recovery(party.slotOf((Hero)due))==null&&!party.incapacitated((Hero)due)){
                int s=party.slotOf((Hero)due);
                check(party.inputs().submit(s,party.inputs().lastSequence(s)+1,party.inputs().epoch(),Kind.WAIT,-1),"actual WAIT");
            }
            long epoch=party.inputs().epoch();
            CoopFloorDriver.Result result=driver.advanceOne();
            check(result==CoopFloorDriver.Result.ADVANCED
                    ||result==CoopFloorDriver.Result.NEED_INPUT&&party.inputs().epoch()!=epoch,"actual native scheduler "+due.getClass().getSimpleName()+" "+result);
        }
        private static void due(int seat){
            for(int n=0;n<5000;n++){
                if(driver.due()==party.heroes()[seat]&&driver.recovery(seat)==null)return;
                step();
            }
            throw new AssertionError("real due seat "+seat);
        }
        public static void charge(int first){
            float energy=0f;
            for(int i=0;i<2;i++){
                int s=i==0?first:1-first;
                Hero h=party.heroes()[s];Wand wand=wands[s],other=wands[1-s];
                due(s);
                driver.journal().snapshot(s);driver.journal().snapshot(1-s);
                int id=party.itemAccess().inventoryHandle(wand,h,s),wrong=party.itemAccess().inventoryHandle(other,party.heroes()[1-s],1-s);
                check(!party.canUtility(h,Kind.ZAP_WAND,wrong,targets[s]),"foreign wand never contributes energy");
                float charge=wand.curCharges+wand.partialCharge;int level=wand.buffedLvl();
                long previous=h.actionSpendCount();
                check(party.inputs().submit(s,party.inputs().lastSequence(s)+1,party.inputs().epoch(),Kind.ZAP_WAND,id,targets[s]),"real private wand input");
                CoopFloorDriver.Result result=driver.advanceOne();
                check(result==CoopFloorDriver.Result.ADVANCED
                        &&h.actionSpendCount()>previous&&h.coopCommerceSucceeded(),"actual physical owner wand cast result="+result+" spend="+h.actionSpendCount()+" previous="+previous+" success="+h.coopCommerceSucceeded()+" canzap="+wand.coopCanZap(h,targets[s])+" energy="+controller.energy()+" due="+driver.due());
                float used=charge-wand.curCharges-wand.partialCharge;
                check(Math.abs(used-1f)<.001f&&level==11,"native original exact wand charge+level");
                energy+=level+1f+used;
                check(Math.abs(controller.energy()-energy)<.001f&&Math.abs(controller.remaining()-(50f-Actor.absoluteTime()-Math.max(0,energy-25f)*.5f))<.001f,
                        "native actual shared energy and accelerated half-clock");
                readout(energy);
                System.out.println("PASS actual owner cast seat="+s+" energy="+controller.energy()+" remaining="+controller.remaining()+" t="+Actor.absoluteTime());
            }
            check(controller.optimized()&&controller.energy()==26f,"actual two independent casts replace event at threshold 25");
        }
        private static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll testMob(int seat){
            Hero owner=party.heroes()[seat];int c=-1;
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){int p=owner.pos+off;if(free(p)){c=p;break;}}
            check(c>=0,"real free test enemy cell");
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll m=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll();
            m.HP=m.HT=10000;m.pos=c;m.state=m.PASSIVE;Actor.add(m);tower.mobs.add(m);m.postpone(100f);
            return m;
        }
        static void settle(boolean positive){
            settle(positive,positive?49.5f:50f);
        }
        static void settle(boolean positive,float t){
            for(int n=0;n<8000;n++){
                if(driver.due()==controller&&Math.abs(Actor.absoluteTime()+controller.cooldown()-t)<.001f)break;
                step();
            }
            check(driver.due()==controller&&Math.abs(Actor.absoluteTime()+controller.cooldown()-t)<.001f,"native exact expected event deadline "+t);
            // Fixtures of two real native mobs, placed immediately before
            // the resolving actor. This tests original mob effects without
            // replacing original event, clock, or any result.
            Hero a=party.heroes()[0],b=party.heroes()[1];int apart=-1;
            for(int c=0;c<tower.length();c++)if(free(c)&&tower.distance(a.pos,c)>10){apart=c;break;}
            check(apart>=0,"separated original mob targeting geometry");b.pos=apart;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll x=testMob(0),y=testMob(1);
            int ta=a.pointsInTalent(Talent.HEARTY_MEAL),tb=b.pointsInTalent(Talent.HEARTY_MEAL);
            party.refreshVision();
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&controller.resolving()&&controller.energy()==0f
                    &&Math.abs(Actor.absoluteTime()-t)<.001f,"actual original event commit at shared due time");
            readout(0f);
            switch(controller.event()){
                case TALENT:
                    if(positive){
                        for(Hero h:party.heroes())check(h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Revelation.RevelationBuff.class)!=null,"native Revelation each owner");
                        check(a.pointsInTalent(Talent.HEARTY_MEAL)==Math.min(ta+1,2)
                                &&b.pointsInTalent(Talent.HEARTY_MEAL)==Math.min(tb+1,2),"actual personal temporary talent effect");
                    }else for(Hero h:party.heroes()){
                        ChaosNegativeTalent n=h.buff(ChaosNegativeTalent.class);
                        boolean matched=false;for(Talent tal:Talent.values())if(n!=null&&n.matches(tal)&&h.pointsNegative(tal)>=2)matched=true;
                        check(matched&&n.cooldown()==200f,"native personal negative talent exact duration");
                    }
                    break;
                case SPAWNING:
                    if(positive)check(x.buff(Drowsy.class)!=null&&y.buff(Drowsy.class)!=null&&!controller.acceleratedSpawning(),"native mob sleep reward");
                    else check(controller.acceleratedSpawning()&&tower.respawnCooldown()==Math.max(5,Math.min(25,5*tower.mobCount())),"native accelerated respawn result");
                    break;
                case FURY:
                    if(positive)for(Hero h:party.heroes()){
                        check(h.buff(Invulnerability.class)!=null&&h.buff(Invulnerability.class).cooldown()==10f
                                &&h.buff(Recharging.class)!=null&&h.buff(Recharging.class).cooldown()==30f,"native personal invulnerability and recharge");
                    } else {
                        for(Char c:new Char[]{a,b,x,y})check(c.buff(ChaosMagicFury.class)!=null&&c.buff(ChaosMagicFury.class).cooldown()==50f,"original negative Fury buff installed");
                        check(x.buff(Amok.class)!=null&&y.buff(Amok.class)!=null,"native mob frenzy");
                        // Additional cursed attack effects are deliberately not
                        // claimed: they remain a separate branch admission blocker.
                    }
                    break;
                case FORESIGHT:
                    if(positive)for(Hero h:party.heroes()){
                        check(h.buff(GreaterHaste.class)!=null&&h.buff(ChaosShield.class)!=null
                                &&h.buff(ChaosShield.class).shielding()==50,"native personal 10 haste and 50 shield");
                    }else{
                        for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll m:new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll[]{x,y})
                            check(m.buff(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.PrecognitiveEye.MomentaryForesight.class)!=null
                                    &&m.buff(Haste.class)!=null&&m.buff(Haste.class).cooldown()==20f,"native mob foresight and haste");
                        check(x.isTargeting(a)&&y.isTargeting(b),"real nearest active hero target for each enemy");
                    }
                    break;
            }
            System.out.println("PASS actual native CHAOS "+controller.event()+" "+(positive?"reward":"negative effect installation")+" t="+Actor.absoluteTime());
        }
        private static int arrival(com.shatteredpixel.shatteredpixeldungeon.levels.Level floor){
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int c=Dungeon.hero.pos+off;
                if(floor.insideMap(c)&&floor.passable[c]&&!floor.pit[c]&&floor.traps.get(c)==null&&Actor.findChar(c)==null)return c;
            }
            throw new AssertionError("actual adjacent Tower companion arrival");
        }
        private static void revisit()throws Exception{
            while(Actor.absoluteTime()<2f)step();
            float left=controller.remaining(),energy=controller.energy();
            java.lang.reflect.Method leave=CoopParty.class.getDeclaredMethod("leaveFloor");leave.setAccessible(true);
            leave.invoke(party);
            Dungeon.depth=1;
            com.shatteredpixel.shatteredpixeldungeon.levels.Level other=Dungeon.newLevel();
            Dungeon.installCoopLevel(other,other.entrance());party.arriveOnFloor(other,arrival(other));
            check(!Actor.all().contains(controller)&&party.heroes()[0].buff(ChaosMagicEnergy.class)==null
                    &&party.heroes()[1].buff(ChaosMagicEnergy.class)==null,"real adjacent floor removes both readouts and retires current floor clock");
            leave.invoke(party);Dungeon.depth=2;Dungeon.installCoopLevel(tower,tower.entrance());party.arriveOnFloor(tower,arrival(tower));
            driver=new CoopFloorDriver(party);
            check(Actor.findById(controller.id())==controller&&controller.energy()==energy&&controller.remaining()==left
                    &&controller.optimized(),"actual retained chaos event, energy and fractional timer, no reset");
            readout(energy);settle(true,Actor.absoluteTime()+left);
            System.out.println("PASS native retained CHAOS floor after actual adjacent generation, exact half-step and both readouts");
        }
        private static void downed(){
            while(Actor.absoluteTime()<48f)step();
            Hero a=party.heroes()[0],b=party.heroes()[1];
            party.defeat(a);
            check(party.incapacitated(a)&&!party.incapacitated(b)
                    &&com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.active()==controller,"real surviving companion keeps floor clock");
            for(int n=0;n<2000&&!controller.resolving();n++)step();
            check(controller.resolving()&&Actor.absoluteTime()==49.5f&&a.buff(ChaosShield.class)==null
                    &&b.buff(ChaosShield.class)!=null&&b.buff(ChaosShield.class).shielding()==50,
                    "downed primary receives no reward, live companion actual native shield on exact due time");
            System.out.println("PASS native CHAOS reward resolves for surviving companion after primary downed");
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];
            com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.Event event=
                    com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.Event.valueOf(args[1]);
            boolean positive=Boolean.parseBoolean(args[2]);int first=Integer.parseInt(args[3]);java.nio.file.Path path=Paths.get(args[4]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-chaos-smoke-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("read")||mode.equals("resolved-read")){
                    try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                        com.watabou.utils.Bundle saved=store.read();Dungeon.restoreCoopGameBundle(saved.getBundle("game"));
                        Hero peer=(Hero)saved.get("peer");peer.enableIndependentQuickSlots();
                        tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel)saved.get("floor");
                        java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,tower);
                        Dungeon.installCoopRestoredLevel(tower,peer);
                        party=CoopParty.restoreCheckpoint(tower,Dungeon.hero,peer,saved.getBundle("party"),saved.getBundle("schedule"),visited);
                        com.watabou.utils.Random.restoreCoopBase(saved.getLong("rng"));
                        driver=new CoopFloorDriver(party,null,saved.getBundle("driver"));controller=tower.chaosController();
                        check(controller.id()==saved.getInt("actor")&&Actor.findById(controller.id())==controller
                                &&Actor.absoluteTime()==saved.getFloat("now")&&controller.remaining()==saved.getFloat("left")
                                &&controller.energy()==saved.getFloat("energy")&&controller.event()==event&&controller.optimized()==positive,"exact original half-timer actor, RNG and energy across fresh JVM");
                        party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);
                        readout(controller.energy());
                        if(mode.equals("resolved-read")){
                            check(controller.resolving()&&controller.energy()==0f&&controller.remaining()==0f
                                    &&party.heroes()[0].buff(ChaosShield.class).shielding()==45
                                    &&party.heroes()[1].buff(ChaosShield.class).shielding()==43,"actual resolved native reward and changed owner shielding persisted");
                            float next=Actor.absoluteTime()+1f;
                            for(int n=0;n<2000&&controller.resolving();n++)step();
                            check(!controller.resolving()&&!controller.optimized()&&controller.remaining()==50f
                                    &&Actor.absoluteTime()==next&&party.heroes()[0].buff(ChaosShield.class).shielding()==45
                                    &&party.heroes()[1].buff(ChaosShield.class).shielding()==43,"native next cycle after one turn, no repeated reward on restore");
                            readout(0f);
                            System.out.println("PASS fresh JVM after actual resolved event, no reward replay and original next cycle");
                        }else settle(positive);
                    }
                }else{
                    generation(event);
                    if(positive)charge(first);
                    if(mode.equals("write")||mode.equals("resolved-write")){
                        if(mode.equals("resolved-write")){
                            check(positive&&event==com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.Event.FORESIGHT,"resolved diagnostic case");
                            settle(true);
                            check(party.heroes()[0].buff(ChaosShield.class).absorbDamage(5)==0
                                    &&party.heroes()[1].buff(ChaosShield.class).absorbDamage(7)==0,"controlled native shield absorption differentiates replay");
                        }else while(Actor.absoluteTime()<2f)step();
                        java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,tower);
                        com.watabou.utils.Bundle saved=new com.watabou.utils.Bundle();
                        saved.put("game",Dungeon.coopGameBundle());saved.put("peer",party.heroes()[1]);saved.put("floor",tower);
                        saved.put("party",party.checkpoint(visited));saved.put("schedule",Actor.coopSchedule());saved.put("driver",driver.checkpoint());
                        saved.put("rng",com.watabou.utils.Random.coopBaseState());saved.put("actor",controller.id());saved.put("now",Actor.absoluteTime());
                        saved.put("left",controller.remaining());saved.put("energy",controller.energy());
                        try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(saved);}
                        System.out.println("PASS actual "+(controller.resolving()?"resolved reward":"half-turn clock/energy")+" and both private buff checkpoint");
                    }else if(mode.equals("revisit")){revisit();}
                    else if(mode.equals("downed")){downed();}
                    else settle(positive);
                }
            }finally{
                if(party!=null)party.close();
                Actor.clear();Dungeon.hero=null;Dungeon.level=null;
            }
        }
    }
    /** Real native negative Fury followed by a physical cast, then the exact
     * deferred event on its own actor boundary. Only the RNG fixture is
     * controlled, using the original full-table selector, never a forced effect. */
    public static final class TowerFurySmoke {
        public static CoopParty party;
        public static CoopFloorDriver driver;
        public static Hero owner;
        public static Char target;
        public static int seat, aim;
        public static void prepare(int first) throws Exception {
            seat=first;
            TowerChaosSmoke.generation(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.Event.FURY);
            TowerChaosSmoke.settle(false);
            party=TowerChaosSmoke.party;driver=TowerChaosSmoke.driver;owner=party.heroes()[seat];
            TowerChaosSmoke.due(seat);
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:TowerChaosSmoke.tower.mobs)
                if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll&&Dungeon.level.adjacent(owner.pos,mob.pos)){
                    target=mob;break;
                }
            check(target!=null&&target.buff(ChaosMagicFury.class)!=null,"real native mob affected by Fury");
            aim=target.pos;owner.HP=Math.max(1,owner.HT/2);
            party.refreshVision();driver.journal().snapshot(seat);driver.journal().snapshot(1-seat);
            check(TowerChaosSmoke.wands[seat].coopCanZap(owner,aim),"real owner wand target after native Fury");
        }
        public static ChaosMagicFury.Deferred pending() {
            ChaosMagicFury.Deferred found=null;
            for(Actor a:Actor.all())if(a instanceof ChaosMagicFury.Deferred){
                check(found==null,"one native deferred action only");found=(ChaosMagicFury.Deferred)a;
            }
            return found;
        }
        public static void cast() {
            Wand w=TowerChaosSmoke.wands[seat];int handle=party.itemAccess().inventoryHandle(w,owner,seat);
            float charge=w.curCharges+w.partialCharge;long count=owner.actionSpendCount();int hp=target.HP;
            check(party.inputs().submit(seat,party.inputs().lastSequence(seat)+1,party.inputs().epoch(),Kind.ZAP_WAND,handle,aim),"physical actual owner input");
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&owner.coopCommerceSucceeded()
                    &&owner.actionSpendCount()==count+1&&Math.abs(w.curCharges+w.partialCharge-charge+1)<.001f
                    &&target.HP<hp,"actual physical wand, charge, damage and time");
            check(pending()!=null&&pending()==driver.due()&&pending().cooldown()==0,"real deferred VFX event due before any next actor");
            ChaosMagicFury.onCompletedCast(owner,owner.pos);
            check(pending()==driver.due(),"same action coalesces, cannot overwrite original target");
        }
        private static long nativeSeed(String choice,Char caster,int cell,boolean harmTarget) {
            com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica bolt=
                    new com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica(caster.pos,cell,
                            com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica.MAGIC_BOLT);
            for(long i=0;i<200000;i++){
                long state=(i*0x5DEECE66DL+17)&((1L<<48)-1);
                com.watabou.utils.Random.restoreCoopBase(state);
                if(com.watabou.utils.Random.Int(2)!=0){
                    if(choice.equals("NONE"))return state;
                    continue;
                }
                if(choice.equals("NONE"))continue;
                com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand.CursedEffect e;
                do{
                    e=com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand.randomValidEffect(null,caster,bolt,false);
                }while(e instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand.AbortRetryFail
                        ||e instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand.InterFloorTeleport);
                if(e.getClass().getSimpleName().equals(choice)
                        &&(!(choice.equals("HealthTransfer")||choice.equals("RandomTeleport")||choice.equals("BurnAndFreeze"))||(com.watabou.utils.Random.Int(2)==0)==harmTarget)){
                    com.watabou.utils.Random.restoreCoopBase(state);
                    return state;
                }
            }
            throw new AssertionError("cannot locate original native RNG fixture "+choice);
        }
        public static long arm(String choice) {
            long seed=nativeSeed(choice,owner,aim,true);com.watabou.utils.Random.restoreCoopBase(seed);
            return seed;
        }
        private static void resolve(String choice) {
            ChaosMagicFury.Deferred pending=pending();check(pending!=null&&driver.due()==pending,"actual due persisted event");
            float time=Actor.absoluteTime(),dueTime=owner.cooldown();
            long ownerSpend=owner.actionSpendCount(),otherSpend=party.heroes()[1-seat].actionSpendCount();
            int hp=owner.HP,targetHP=target.HP;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob alarmMob=target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob
                    ?(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)target:null;
            Object alarmBefore=alarmMob==null?null:alarmMob.state;
            long dealt=party.combatStats().run(seat).dealt,otherDealt=party.combatStats().run(1-seat).dealt;
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&pending()==null
                    &&Actor.absoluteTime()==time&&owner.cooldown()==dueTime
                    &&owner.actionSpendCount()==ownerSpend&&party.heroes()[1-seat].actionSpendCount()==otherSpend,
                    "one native deferred event, same time, no extra action");
            if(choice.equals("MassInvuln")){
                for(Char c:Actor.chars())if(c.isAlive()&&!party.incapacitated(c))
                    check(c.buff(Invulnerability.class)!=null&&c.buff(Invulnerability.class).cooldown()==10f
                            &&c.buff(Bless.class)!=null&&c.buff(Bless.class).cooldown()==Bless.DURATION,
                            "actual original mass reward affects each living actor");
            }else if(choice.equals("Levitate")){
                check(target.buff(Levitation.class)!=null&&target.buff(Levitation.class).cooldown()==Levitation.DURATION
                        &&target.flying&&owner.buff(Levitation.class)==null&&party.heroes()[1-seat].buff(Levitation.class)==null,
                        "actual target, not primary or teammate, gains native 20-turn flight");
            }else if(choice.equals("HealthTransfer")){
                int n=Dungeon.scalingDepth()*2;
                check(owner.HP==Math.min(owner.HT,hp+n/2)&&target.HP==targetHP-n
                        &&party.combatStats().run(seat).dealt==dealt+n&&party.combatStats().run(1-seat).dealt==otherDealt,
                        "actual native fixed heal and attributed magical damage");
            }else if(choice.equals("Alarm")){
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)target;
                try {
                    java.lang.reflect.Field goal=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob.class.getDeclaredField("target");
                    goal.setAccessible(true);
                    check(mob.state==(alarmBefore==mob.HUNTING||alarmBefore==mob.FLEEING?alarmBefore:mob.WANDERING)
                            &&goal.getInt(mob)==owner.pos,"native alarm beckons actual caster cell and preserves native hunting/fleeing semantics");
                } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
            }else if(choice.equals("NONE")){
                check(owner.HP==hp&&target.HP==targetHP
                        &&target.buff(Levitation.class)==null&&target.buff(Invulnerability.class)==null,
                        "actual failed native 50-percent roll consumes no effect or extra time");
            }
            System.out.println("PASS actual owner="+seat+" native "+choice+" deferred Fury at "+time+" no extra spend");
        }
        private static void write(java.nio.file.Path path,String choice)throws Exception {
            prepare(seat);cast();arm(choice);
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,Dungeon.level);
            com.watabou.utils.Bundle saved=new com.watabou.utils.Bundle();
            saved.put("game",Dungeon.coopGameBundle());saved.put("peer",party.heroes()[1]);saved.put("floor",Dungeon.level);
            saved.put("party",party.checkpoint(visited));saved.put("schedule",Actor.coopSchedule());saved.put("driver",driver.checkpoint());
            saved.put("rng",com.watabou.utils.Random.coopBaseState());saved.put("pending",pending().id());saved.put("target",target.id());
            saved.put("time",Actor.absoluteTime());saved.put("debt",owner.cooldown());
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(saved);}
            System.out.println("PASS saved exact native deferred actor with original due time");
        }
        private static void read(java.nio.file.Path path,String choice)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle saved=store.read();Dungeon.restoreCoopGameBundle(saved.getBundle("game"));
                Hero peer=(Hero)saved.get("peer");peer.enableIndependentQuickSlots();
                com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=(com.shatteredpixel.shatteredpixeldungeon.levels.Level)saved.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,floor);
                Dungeon.installCoopRestoredLevel(floor,peer);
                party=CoopParty.restoreCheckpoint(floor,Dungeon.hero,peer,saved.getBundle("party"),saved.getBundle("schedule"),visited);
                com.watabou.utils.Random.restoreCoopBase(saved.getLong("rng"));
                driver=new CoopFloorDriver(party,null,saved.getBundle("driver"));owner=party.heroes()[seat];target=(Char)Actor.findById(saved.getInt("target"));
                check(pending()!=null&&pending().id()==saved.getInt("pending")&&driver.due()==pending()
                        &&owner.cooldown()==saved.getFloat("debt")&&Actor.absoluteTime()==saved.getFloat("time"),
                        "fresh JVM exact native pending actor ID, due and owner time");
                party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);
                // Monster HP>native HT is an isolated fixture. Its actual
                // serialized health/debt must first survive unchanged.
                resolve(choice);
            }
        }
        private static void mobCaster() throws Exception {
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob=
                    (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)target;
            mob.state=mob.HUNTING;mob.aggro(owner);Buff.detach(mob,Amok.class);
            // Controlled defensive fixture guarantees a real native hit; do
            // not call ChaosMagicFury's notification as a replacement.
            java.lang.reflect.Field evasion=Hero.class.getDeclaredField("defenseSkill");evasion.setAccessible(true);evasion.setInt(owner,0);
            for(Hero h:party.heroes())Actor.rebaseCoopActor(h,1f);
            Actor.rebaseCoopActor(mob,0f);
            for(int i=0;i<100&&driver.due()!=mob;i++)TowerChaosSmoke.step();
            check(driver.due()==mob&&owner.isAlive(),"actual due native monster");
            int before=owner.HP;
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&owner.HP<before
                    &&pending()!=null&&driver.due()==pending(),"actual native enemy attack queues one Fury actor");
            long seed=nativeSeed("Levitate",mob,owner.pos,true);com.watabou.utils.Random.restoreCoopBase(seed);
            float time=Actor.absoluteTime(),mobDebt=mob.cooldown();long spend=owner.actionSpendCount();
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&pending()==null&&Actor.absoluteTime()==time
                    &&mob.cooldown()==mobDebt&&owner.actionSpendCount()==spend
                    &&owner.buff(Levitation.class)!=null&&owner.flying
                    &&party.heroes()[1-seat].buff(Levitation.class)==null,"actual mob-caster native levitation targets correct seat without spending hero action");
            System.out.println("PASS native monster attack and independently deferred curse against seat="+seat);
        }
        private static void friendlyRevocation(){
            Hero peer=party.heroes()[1-seat];
            // Actual opposing seat accepted only through the bilateral option.
            peer.pos=target.pos;
            ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)target).destroyWithoutRewards();
            target=peer;aim=peer.pos;party.refreshVision();
            for(int s=0;s<2;s++)check(party.inputs().submit(s,party.inputs().lastSequence(s)+1,party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1,0),"actual bilateral PVP vote");
            check(party.friendlyFire(),"both consent");
            driver.journal().snapshot(seat);driver.journal().snapshot(1-seat);
            cast();
            int hp=peer.HP,ownBefore=owner.HP;
            check(party.inputs().submit(1-seat,party.inputs().lastSequence(1-seat)+1,party.inputs().epoch(),Kind.FRIENDLY_FIRE_OFF,-1,0)
                    &&!party.friendlyFire(),"actual immediate PVP revocation before deferred actor");
            arm("HealthTransfer");
            float now=Actor.absoluteTime();
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&pending()==null&&Actor.absoluteTime()==now
                    &&peer.HP==hp&&owner.HP==Math.min(owner.HT,ownBefore+Dungeon.scalingDepth()),
                    "original fixed heal completes but harmful teammate transfer is blocked by current option");
            System.out.println("PASS real PVP revocation between physical and deferred native curse owner="+seat);
        }
        private static void depart()throws Exception{
            com.shatteredpixel.shatteredpixeldungeon.levels.Level old= Dungeon.level;
            java.lang.reflect.Method leave=CoopParty.class.getDeclaredMethod("leaveFloor");leave.setAccessible(true);
            leave.invoke(party);Dungeon.depth=1;
            com.shatteredpixel.shatteredpixeldungeon.levels.Level next=Dungeon.newLevel();
            Dungeon.installCoopLevel(next,next.entrance());party.arriveOnFloor(next,TowerChaosSmoke.arrival(next));
            check(pending()==null,"actual departure cancels floor-bound pending cell");
            leave.invoke(party);Dungeon.depth=2;Dungeon.installCoopLevel(old,old.entrance());party.arriveOnFloor(old,TowerChaosSmoke.arrival(old));
            check(pending()==null,"actual retained floor cannot replay discarded pending curse");
            System.out.println("PASS native floor departure and return have no deferred stale cell");
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0],choice=args[1];seat=Integer.parseInt(args[2]);java.nio.file.Path path=Paths.get(args[3]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fury-smoke-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("write"))write(path,choice);
                else if(mode.equals("read"))read(path,choice);
                else{
                    prepare(seat);
                    if(mode.equals("mob")) { mobCaster();return; }
                    if(mode.equals("revoke")) { friendlyRevocation();return; }
                    cast();
                    if(mode.equals("depart")) { depart();return; }
                    if(mode.equals("cancel")){
                        float time=Actor.absoluteTime();owner.buff(ChaosMagicFury.class).detach();
                        check(pending()==null&&Actor.absoluteTime()==time,"removed owner buff cancels exact pending effect, no damage or time");
                    }else if(mode.equals("downed")){
                        party.defeat(owner);float time=Actor.absoluteTime();
                        check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&pending()==null&&Actor.absoluteTime()==time,
                                "downed caster cancels queued effect before next actor");
                    }else{
                        arm(choice);resolve(choice);
                    }
                }
            }finally{
                if(party!=null)party.close();
                Actor.clear();Dungeon.hero=null;Dungeon.level=null;
            }
        }
    }

    public static final class TowerFuryExtraSmoke {
        private static Hero owner;
        private static Char victim,caster;
        private static CoopParty party;
        private static CoopFloorDriver driver;
        private static int seat;
        private static void prepare(int s)throws Exception{
            seat=s;TowerFurySmoke.prepare(s);
            owner=TowerFurySmoke.owner;victim=TowerFurySmoke.target;caster=owner;party=TowerFurySmoke.party;driver=TowerFurySmoke.driver;
        }
        private static void attack(boolean mob)throws Exception{
            if(!mob){TowerFurySmoke.cast();return;}
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)victim;
            caster=m;victim=owner;
            m.state=m.HUNTING;m.aggro(owner);Buff.detach(m,Amok.class);
            java.lang.reflect.Field evasion=Hero.class.getDeclaredField("defenseSkill");evasion.setAccessible(true);evasion.setInt(owner,0);
            for(Hero h:party.heroes())Actor.rebaseCoopActor(h,1f);
            Actor.rebaseCoopActor(m,0f);
            for(int i=0;i<100&&driver.due()!=m;i++)TowerChaosSmoke.step();
            check(driver.due()==m,"actual scheduled native monster");
            int hp=owner.HP;
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&owner.HP<hp
                    &&TowerFurySmoke.pending()!=null&&driver.due()==TowerFurySmoke.pending(),
                    "actual monster attack schedules Fury before the next actor");
        }
        private static void arm(String effect,boolean harmTarget){
            long seed=TowerFurySmoke.nativeSeed(effect,caster,victim.pos,harmTarget);
            com.watabou.utils.Random.restoreCoopBase(seed);
        }
        /** Compute the test-only initial native RNG state from the original
         * seven draws of the controlled physical Disintegration action. */
        public static long wireSeed(String effect,boolean harmTarget)throws Exception {
            Char c=TowerFurySmoke.owner,t=TowerFurySmoke.target;
            long seed=TowerFurySmoke.nativeSeed(effect,c,t.pos,harmTarget);
            for(int i=0;i<7;i++)seed=((seed-11)*246154705703781L)&((1L<<48)-1);
            return seed;
        }
        private static void settle(String effect,boolean harmTarget,boolean blocked){
            int beforeCaster=caster.pos,beforeVictim=victim.pos,beforeOther=party.heroes()[1-seat].pos;
            long spend0=party.heroes()[0].actionSpendCount(),spend1=party.heroes()[1].actionSpendCount();
            float now=Actor.absoluteTime();
            check(!ChaosMagicFury.resolvingFor(caster)
                    &&!ScrollOfTeleportation.teleportFuryForCoop(caster,victim)&&victim.pos==beforeVictim,
                    "external call cannot use the deferred permission");
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&TowerFurySmoke.pending()==null
                    &&!ChaosMagicFury.resolvingFor(caster)&&Actor.absoluteTime()==now
                    &&party.heroes()[0].actionSpendCount()==spend0&&party.heroes()[1].actionSpendCount()==spend1,
                    "actual deferred action consumes no extra physical time/action and releases its permission");
            if(effect.equals("SelfOoze")){
                Ooze a=caster.buff(Ooze.class),b=victim.buff(Ooze.class);
                check(a!=null&&(blocked?b==null:b!=null),"original radius around actual caster, including self, with live friendly option");
                for(Ooze ooze:new Ooze[]{a,b})if(ooze!=null){
                    check(caster instanceof Hero ? ooze.provenOwner()==caster&&ooze.provenFuryActor()==null
                            : ooze.provenOwner()==null&&ooze.provenFuryActor()==caster,
                            "actual native persistent curse source is not borrowed from primary");
                    check(ooze.iconTextDisplay().equals("20"),"native exact 20-turn ooze dose");
                }
                if(victim!=party.heroes()[1-seat])check(party.heroes()[1-seat].buff(Ooze.class)==null,"far peer unaffected by radius");
            }else{
                Char moved=harmTarget?victim:caster;
                if(blocked)check(caster.pos==beforeCaster&&victim.pos==beforeVictim,"revoked teammate teleport does not reroll onto self");
                else{
                    check(moved.pos!=(harmTarget?beforeVictim:beforeCaster)
                            &&(harmTarget?caster.pos==beforeCaster:victim.pos==beforeVictim)
                            &&Dungeon.level.insideMap(moved.pos)&&Dungeon.level.passable[moved.pos]&&!Dungeon.level.pit[moved.pos]
                            &&moved.buff(Roots.class)==null,"native selected recipient moved, other unchanged, roots removed");
                    if(moved instanceof Hero){
                        com.watabou.utils.PathFinder.buildDistanceMap(harmTarget?beforeVictim:beforeCaster,Dungeon.level.passable);
                        check(com.watabou.utils.PathFinder.distance[moved.pos]!=Integer.MAX_VALUE,"actual hero connected landing");
                    }
                }
                if(victim!=party.heroes()[1-seat])check(party.heroes()[1-seat].pos==beforeOther,"distant other seat unchanged");
            }
            System.out.println("PASS actual "+effect+" caster="+caster.getClass().getSimpleName()+" seat="+seat+" targetRoll="+harmTarget+" blocked="+blocked);
        }
        private static void pvp(String effect,boolean revokeAfter)throws Exception{
            Hero peer=party.heroes()[1-seat];
            peer.pos=victim.pos;
            ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)victim).destroyWithoutRewards();
            victim=peer;TowerFurySmoke.target=peer;TowerFurySmoke.aim=peer.pos;
            party.refreshVision();
            for(int s=0;s<2;s++)check(party.inputs().submit(s,party.inputs().lastSequence(s)+1,party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1,0),"actual two seats consent");
            driver.journal().snapshot(seat);driver.journal().snapshot(1-seat);
            TowerFurySmoke.cast();
            if(!revokeAfter)revoke();
            arm(effect,true);settle(effect,true,!revokeAfter);
            if(revokeAfter){
                check(effect.equals("SelfOoze"),"actual persistent dose case");
                Ooze dose=peer.buff(Ooze.class);check(dose!=null&&dose.provenOwner()==owner,"actual consent dose");
                revoke();
                check(dose.nextTurnDamage().length==0,"current option suppresses persistent hostile dose");
                int hp=peer.HP;
                tick(dose);
                check(peer.HP==hp,"actual scheduled revoked dose does not damage teammate");
                System.out.println("PASS revocation after original applied ooze suppresses actual damage tick");
            }
        }
        private static void revoke(){
            check(party.inputs().submit(1-seat,party.inputs().lastSequence(1-seat)+1,party.inputs().epoch(),Kind.FRIENDLY_FIRE_OFF,-1,0)
                    &&!party.friendlyFire(),"actual immediate option revocation");
        }
        private static void tick(Ooze dose){
            for(int i=0;i<1000&&driver.due()!=dose;i++)TowerChaosSmoke.step();
            check(driver.due()==dose&&driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native ooze scheduled tick");
        }
        private static void checkpoint(java.nio.file.Path path,boolean isMob,String effect,boolean harmTarget)throws Exception{
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,Dungeon.level);
            com.watabou.utils.Bundle saved=new com.watabou.utils.Bundle();
            saved.put("game",Dungeon.coopGameBundle());saved.put("peer",party.heroes()[1]);saved.put("floor",Dungeon.level);
            saved.put("party",party.checkpoint(visited));saved.put("schedule",Actor.coopSchedule());saved.put("driver",driver.checkpoint());
            saved.put("rng",com.watabou.utils.Random.coopBaseState());saved.put("caster",caster.id());saved.put("victim",victim.id());
            saved.put("casterCell",caster.pos);saved.put("victimCell",victim.pos);saved.put("time",Actor.absoluteTime());
            if(effect.equals("SelfOoze"))saved.put("dose",victim.buff(Ooze.class).id());
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(saved);}
            System.out.println("PASS checkpoint after actual effect, exact physical positions and native actor graph");
        }
        private static void restore(java.nio.file.Path path,String effect,boolean isMob)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle saved=store.read();Dungeon.restoreCoopGameBundle(saved.getBundle("game"));
                Hero peer=(Hero)saved.get("peer");peer.enableIndependentQuickSlots();
                com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=(com.shatteredpixel.shatteredpixeldungeon.levels.Level)saved.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,floor);
                Dungeon.installCoopRestoredLevel(floor,peer);
                party=CoopParty.restoreCheckpoint(floor,Dungeon.hero,peer,saved.getBundle("party"),saved.getBundle("schedule"),visited);
                com.watabou.utils.Random.restoreCoopBase(saved.getLong("rng"));
                driver=new CoopFloorDriver(party,null,saved.getBundle("driver"));owner=party.heroes()[seat];
                caster=Actor.findCharById(saved.getInt("caster"));victim=Actor.findCharById(saved.getInt("victim"));
                check(caster!=null&&victim!=null&&caster.pos==saved.getInt("casterCell")&&victim.pos==saved.getInt("victimCell")
                        &&Actor.absoluteTime()==saved.getFloat("time")&&TowerFurySmoke.pending()==null,
                        "fresh JVM exact physical effect positions and no replay");
                party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);
                TowerChaosSmoke.party=party;TowerChaosSmoke.driver=driver;
                if(effect.equals("SelfOoze")){
                    Ooze dose=victim.buff(Ooze.class);
                    check(dose!=null&&dose.id()==saved.getInt("dose")&&dose.iconTextDisplay().equals("20")
                            &&(isMob?dose.provenFuryActor()==caster&&dose.provenOwner()==null:dose.provenOwner()==caster),
                            "fresh JVM native persistent curse exact actor/source and duration");
                    int before=victim.HP;
                    long dealt=party.combatStats().run(seat).dealt,taken=party.combatStats().run(seat).taken;
                    long other=party.combatStats().run(1-seat).dealt;
                    tick(dose);
                    int loss=before-victim.HP;
                    check(loss>0&&party.combatStats().run(1-seat).dealt==other
                            &&(isMob?party.combatStats().run(seat).taken==taken+loss:party.combatStats().run(seat).dealt==dealt+loss),
                            "actual persisted native damage tick attributed to actual source, not primary seat; loss="+loss);
                }
                System.out.println("PASS fresh JVM actual "+effect+" source/positions and no replay seat="+seat+" mob="+isMob);
            }
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0],effect=args[1];seat=Integer.parseInt(args[2]);boolean isMob=Boolean.parseBoolean(args[3]),harmTarget=Boolean.parseBoolean(args[4]);
            java.nio.file.Path path=Paths.get(args[5]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fury-extra-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("read"))restore(path,effect,isMob);
                else{
                    prepare(seat);
                    if(mode.equals("revoke-before"))pvp(effect,false);
                    else if(mode.equals("revoke-after"))pvp(effect,true);
                    else{
                        attack(isMob);
                        if(effect.equals("RandomTeleport"))Buff.affect(harmTarget?victim:caster,Roots.class,5f);
                        arm(effect,harmTarget);
                        settle(effect,harmTarget,false);
                        if(mode.equals("write"))checkpoint(path,isMob,effect,harmTarget);
                    }
                }
            }finally{
                if(party!=null)party.close();
                Actor.clear();Dungeon.hero=null;Dungeon.level=null;
            }
        }
    }


    /** Native Tower healing stock is capped independently per physical backpack;
     * both ordinary co-op custody and failure/restart preserve exact units. */
    public static final class TowerPotionCustodySmoke {
        public static CoopParty party;
        public static CoopFloorDriver driver;
        public static int groundCell;
        private static final int LIMIT=TowerPotionRules.HEALING_LIMIT;
        private static final String SOURCE="controlled-tower-potion-custody";
        private static int count(Hero h){return TowerPotionRules.countHealing(h.belongings.backpack);}
        private static PotionOfHealing sourced(int n,String id){
            PotionOfHealing potion=new PotionOfHealing();potion.quantity(n);
            com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();potion.storeInBundle(b);
            b.put("generation_sources",new String[]{id});b.put("generation_source_first",new int[]{0});
            b.put("generation_source_quantity",new int[]{n});potion.restoreFromBundle(b);
            return potion;
        }
        private static void ranges(Item item,String source,int start,int length){
            boolean[] seen=new boolean[length];
            for(Item.GenerationSource range:item.generationSources())if(source.equals(range.id)){
                for(int u=range.first;u<range.first+range.quantity;u++){
                    check(u>=start&&u<start+length&&!seen[u-start],"exact original physical unit range");
                    seen[u-start]=true;
                }
            }
            for(boolean unit:seen)check(unit,"no missing source unit");
        }
        private static void add(Hero h,int target){
            int n=target-count(h);if(n>0)check(new PotionOfHealing().quantity(n).collect(h.belongings.backpack),"actual owner healing stock");
            check(count(h)==target,"actual per-owner stock");
        }
        private static void stripHealing(Hero h){
            for(Item i:new java.util.ArrayList<Item>(h.belongings.backpack.items))
                if(i.getClass()==PotionOfHealing.class)i.detachAll(h.belongings.backpack);
            check(count(h)==0,"controlled initial no healing stock");
        }
        private static int cleanCell(Hero h){
            for(int c=0;c<Dungeon.level.length();c++)if(Dungeon.level.insideMap(c)&&Dungeon.level.passable[c]
                    &&!Dungeon.level.pit[c]&&Dungeon.level.traps.get(c)==null&&Dungeon.level.heaps.get(c)==null
                    &&Actor.findChar(c)==null&&Dungeon.level.distance(h.pos,c)<=3)return c;
            throw new AssertionError("actual legal clean native Tower floor cell");
        }
        private static Item ground(){
            Heap heap=Dungeon.level.heaps.get(groundCell);
            check(heap!=null&&heap.type==Heap.Type.HEAP,"actual retained native physical heap");
            for(Item i:heap.items)if(i.getClass()==PotionOfHealing.class)return i;
            throw new AssertionError("actual physical healing remainder");
        }
        private static void setup(int seat,boolean full)throws Exception{
            TowerChaosSmoke.generation(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.Event.FORESIGHT);
            party=TowerChaosSmoke.party;driver=TowerChaosSmoke.driver;
            // Warrior normally starts with healing knowledge. The controlled
            // fixture uses the original unidentified state to audit that
            // its public pickup permission does not disclose the potion type.
            Potion.getKnown().remove(PotionOfHealing.class);
            Hero own=party.heroes()[seat],other=party.heroes()[1-seat];
            stripHealing(own);stripHealing(other);add(other,7);
            if(!full){
                com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier bag=new com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier();
                check(bag.collect(own.belongings.backpack),"actual physical owner nested potion bag");
                add(own,11);
                check(TowerPotionRules.countHealing(bag)==11,"native potion nested storage");
                com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier incoming=new com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier();
                check(new PotionOfHealing().quantity(3).collect(incoming),"unowned incoming physical bag");
                check(!TowerPotionRules.canCollectBag(incoming,own.belongings.backpack)
                        &&!new PotionOfHealing().quantity(3).collect(bag)
                        &&TowerPotionRules.canCollectBag(incoming,other.belongings.backpack),
                        "actual whole bag and recursive cap with correct seat");
            }else{
                // Native backpack slot capacity, not a fake failure flag.
                while(own.belongings.backpack.items.size()<own.belongings.backpack.capacity()){
                    Item filler=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword();
                    check(filler.collect(own.belongings.backpack),"controlled physical full backpack");
                }
                check(!own.belongings.backpack.canHold(new PotionOfHealing()),"native backpack is full");
            }
            groundCell=cleanCell(own);own.pos=groundCell;
            // Both independently see the same actual heap.
            other.pos=cleanCell(own);party.refreshVision();
            Dungeon.level.drop(sourced(full?15:5,SOURCE),groundCell);party.refreshVision();
            frame(0);frame(1);
            check(ground().quantity()==(full?15:5),"original physical ground stack");
        }
        public static void networkFixture(int seat)throws Exception{setup(seat,false);}
        private static CoopWorldJournal.Frame frame(int seat){return driver.journal().snapshot(seat);}
        private static void action(int seat,Kind kind,int handle,int amount,boolean accepted){
            TowerChaosSmoke.due(seat);
            Hero owner=party.heroes()[seat];float before=Actor.absoluteTime()+owner.cooldown();
            check(party.inputs().submit(seat,party.inputs().lastSequence(seat)+1,party.inputs().epoch(),kind,handle,amount),
                    "actual submitted authority input");
            CoopFloorDriver.Result result=driver.advanceOne();
            check(result==(accepted?CoopFloorDriver.Result.ADVANCED:CoopFloorDriver.Result.INVALID_ACTION),
                    "actual native custody action "+kind+" accepted="+accepted+" got="+result);
            if(!accepted)check(Actor.absoluteTime()+owner.cooldown()==before,"rejected custody costs no owner time");
        }
        private static void partial(int seat)throws Exception{
            setup(seat,false);
            Hero own=party.heroes()[seat],other=party.heroes()[1-seat];Item original=ground();
            int handle=party.itemAccess().groundHandle(original,groundCell);
            check(party.canUtility(own,Kind.PICKUP_ITEM,handle,0),"actual own ground capability");
            check(!party.canUtility(other,Kind.PICKUP_ITEM,handle,0),"distant other seat cannot claim");
            action(seat,Kind.PICKUP_ITEM,handle,0,true);
            check(count(own)==LIMIT&&count(other)==7&&ground()==original&&original.quantity()==3,
                    "actual two accepted units and same physical three-unit remainder");
            ranges(original,SOURCE,2,3);
            Item picked=own.belongings.getItem(PotionOfHealing.class);
            ranges(picked,SOURCE,0,2);
            frame(0);frame(1);
            int newHandle=party.itemAccess().groundHandle(original,groundCell);
            check(handle!=newHandle,"quantity-bound old ground capability invalidated");
            check(frame(seat).player(seat).nextTime==frame(1-seat).player(seat).nextTime,"same authority clock in both viewers");
            action(seat,Kind.PICKUP_ITEM,handle,0,false);
            action(seat,Kind.PICKUP_ITEM,newHandle,0,false);
            check(count(own)==13&&original.quantity()==3,"full cap and replay preserve all units");
            PotionOfFrost ordinary=new PotionOfFrost();
            check(!ordinary.isKnown(),"actual unidentified non-healing Potion fixture");
            Dungeon.level.drop(ordinary,groundCell);frame(0);frame(1);
            int ordinaryHandle=party.itemAccess().groundHandle(ordinary,groundCell);
            check(party.canUtility(own,Kind.PICKUP_ITEM,ordinaryHandle,0),"same ordinary hidden Potion capability");
            action(seat,Kind.PICKUP_ITEM,ordinaryHandle,0,true);
            check(party.ownerOf(ordinary)==own&&count(own)==13&&ground()==original,
                    "other native Potion family unaffected by healing cap");
            // Test physical trade: actual owner drops a single source unit,
            // then the other seat may collect the whole shared remainder.
            int inventory=party.itemAccess().inventoryHandle(picked,own,seat);
            action(1-seat,Kind.DROP_ITEM,inventory,1,false);
            action(seat,Kind.DROP_ITEM,inventory,1,true);
            check(count(own)==12&&count(other)==7&&ground().quantity()==4,"native exact physical drop into heap");
            // Control only location, not pickup/collection, to make the test
            // short and avoid unrelated Tower movement/enemy admission.
            own.pos=cleanCell(own);other.pos=groundCell;party.refreshVision();frame(0);frame(1);
            int remainder=party.itemAccess().groundHandle(ground(),groundCell);
            action(1-seat,Kind.PICKUP_ITEM,remainder,0,true);
            check(count(own)==12&&count(other)==11&&Dungeon.level.heaps.get(groundCell)==null,
                    "actual teammate owns all four collected units, no duplication/deletion");
            System.out.println("PASS native partial pickup/full cap/replay and physical cross-seat handoff seat="+seat);
        }
        private static void full(int seat)throws Exception{
            setup(seat,true);
            Hero own=party.heroes()[seat],other=party.heroes()[1-seat];Item original=ground();
            int handle=party.itemAccess().groundHandle(original,groundCell);
            action(seat,Kind.PICKUP_ITEM,handle,0,false);
            check(ground()==original&&original.quantity()==15&&count(own)==0&&count(other)==7,
                    "failed partial native pickup restores exact quantity and identity");
            ranges(original,SOURCE,0,15);
            check(party.itemAccess().groundHandle(original,groundCell)==handle,"failed split leaves original capability");
            System.out.println("PASS full native backpack transactional rejection exact source units seat="+seat);
        }
        private static Hero peer(){
            Hero peer=new Hero();peer.enableIndependentQuickSlots();peer.live();
            HeroRandomizer.setupNewRun(peer,HeroClass.WARRIOR);HeroClass.WARRIOR.initHero(peer);
            return peer;
        }
        private static void init(){
            com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.selectedClass=HeroClass.WARRIOR;
            Dungeon.seed=5006L;Dungeon.daily=Dungeon.dailyReplay=false;Dungeon.customSeedText="";
            Dungeon.init();com.watabou.utils.Random.initCoopBase();
        }
        private static void enter(boolean solo)throws Exception{
            init();Dungeon.branch=0;Dungeon.depth=1;
            Hero a=Dungeon.hero,b=solo?null:peer();
            com.shatteredpixel.shatteredpixeldungeon.levels.Level first=Dungeon.newLevel();
            Dungeon.installCoopInitialLevel(first);
            if(!solo)party=CoopParty.attach(first,a,b,cleanCell(a));
            for(Hero h:solo?new Hero[]{a}:party.heroes()){
                stripHealing(h);
                com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier bag=new com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier();
                check(bag.collect(h.belongings.backpack),"native nested storage on ordinary floor");
                Item small=sourced(3,"entry-small-"+(h==a?0:1)),large=sourced(14,"entry-large-"+(h==a?0:1));
                // Separate physical stacks by direct controlled placement;
                // ordinary generated healing stacks normally merge.
                bag.items.add(small);bag.items.add(large);
                h.quickSlots().setSlot(0,small);h.quickSlots().setSlot(1,large);
                check(count(h)==17,"outside Tower cap not active");
            }
            if(solo){
                Actor.clear();Dungeon.level=null;
            }else{
                java.lang.reflect.Method leave=CoopParty.class.getDeclaredMethod("leaveFloor");leave.setAccessible(true);leave.invoke(party);
            }
            Dungeon.branch=com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel.BRANCH;Dungeon.depth=2;
            com.shatteredpixel.shatteredpixeldungeon.levels.Level next=Dungeon.newLevel();
            check(next instanceof com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel,"actual generated Tower floor");
            Dungeon.installCoopLevel(next,next.entrance());
            if(solo)TowerPotionRules.moveExcessToGround(a);else party.arriveOnFloor(next,cleanCell(a));
            for(Hero h:solo?new Hero[]{a}:party.heroes()){
                check(count(h)==13&&h.quickSlots().getItem(0)==null&&h.quickSlots().getItem(1)!=null,
                        "native overflow removed whole quickslot and preserved actual owner remainder");
                Heap heap=next.heaps.get(h.pos);check(heap!=null,"overflow dropped at actual owner arrival");
                int total=0;
                for(Item i:heap.items)if(i.getClass()==PotionOfHealing.class){
                    total+=i.quantity();ranges(i,"entry-small-"+(h==a?0:1),0,3);
                    ranges(i,"entry-large-"+(h==a?0:1),0,1);
                }
                check(total==4,"exact physical four excess at each actual owner location");
                check(!new PotionOfHealing().collect(h.belongings.backpack),"native cap after arrival");
            }
            System.out.println("PASS actual native "+(solo?"solo":"dual")+" Tower arrival, per-owner quickslots and conserved overflow");
        }
        private static void checkpoint(java.nio.file.Path path,int seat)throws Exception{
            setup(seat,false);Hero owner=party.heroes()[seat];
            action(seat,Kind.PICKUP_ITEM,party.itemAccess().groundHandle(ground(),groundCell),0,true);
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();
            visited.put(Dungeon.depth,Dungeon.level);com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();
            b.put("game",Dungeon.coopGameBundle());b.put("peer",party.heroes()[1]);b.put("floor",Dungeon.level);
            b.put("party",party.checkpoint(visited));b.put("schedule",Actor.coopSchedule());b.put("driver",driver.checkpoint());
            b.put("rng",com.watabou.utils.Random.coopBaseState());b.put("cell",groundCell);
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(b);}
            System.out.println("PASS checkpoint exact physical owner + remainder seat="+seat);
        }
        private static void restore(java.nio.file.Path path,int seat)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle b=store.read();Dungeon.restoreCoopGameBundle(b.getBundle("game"));
                Hero peer=(Hero)b.get("peer");peer.enableIndependentQuickSlots();
                com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=(com.shatteredpixel.shatteredpixeldungeon.levels.Level)b.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();
                visited.put(Dungeon.depth,floor);Dungeon.installCoopRestoredLevel(floor,peer);
                party=CoopParty.restoreCheckpoint(floor,Dungeon.hero,peer,b.getBundle("party"),b.getBundle("schedule"),visited);
                com.watabou.utils.Random.restoreCoopBase(b.getLong("rng"));driver=new CoopFloorDriver(party,null,b.getBundle("driver"));
                groundCell=b.getInt("cell");party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);
                TowerChaosSmoke.party=party;TowerChaosSmoke.driver=driver;frame(0);frame(1);
                Hero own=party.heroes()[seat];Item held=own.belongings.getItem(PotionOfHealing.class);
                check(count(own)==13&&count(party.heroes()[1-seat])==7&&ground().quantity()==3,
                        "fresh JVM exact owner totals and ground remainder");
                ranges(held,SOURCE,0,2);ranges(ground(),SOURCE,2,3);
                action(seat,Kind.PICKUP_ITEM,party.itemAccess().groundHandle(ground(),groundCell),0,false);
                check(ground().quantity()==3&&count(own)==13,"actual restarted authority still caps without deletion");
                System.out.println("PASS fresh JVM exact physical provenance and continued native cap seat="+seat);
            }
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];int seat=Integer.parseInt(args[1]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-tower-custody-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("partial"))partial(seat);
                else if(mode.equals("full"))full(seat);
                else if(mode.equals("enter"))enter(false);
                else if(mode.equals("solo"))enter(true);
                else if(mode.equals("write"))checkpoint(Paths.get(args[2]),seat);
                else if(mode.equals("read"))restore(Paths.get(args[2]),seat);
                else throw new AssertionError("unknown mode");
            }finally{if(party!=null)party.close();}
        }
    }

    /** Exact native BurnAndFreeze coin, true deferred actor source, six
     * splash-only bottles and food/Thief inventory mutation. */
    public static final class TowerFuryBurnFreezeSmoke {
        private static CoopParty party;
        private static CoopFloorDriver driver;
        private static Hero owner;
        private static Char caster,victim,burn,freeze;
        private static int seat;
        private static Item held;
        private static boolean potion,meat,thief;
        private static void prepare(int first,boolean mob,boolean burnTarget,String type)throws Exception{
            seat=first;TowerFuryExtraSmoke.prepare(seat);party=TowerFuryExtraSmoke.party;driver=TowerFuryExtraSmoke.driver;
            owner=TowerFuryExtraSmoke.owner;caster=TowerFuryExtraSmoke.caster;victim=TowerFuryExtraSmoke.victim;
            thief=type.startsWith("thief-");
            if(thief){
                check(!mob&&!burnTarget,"native actual Thief is freeze target");
                int cell=victim.pos;
                ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)victim).destroyWithoutRewards();
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief t=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief();
                t.pos=cell;t.HP=t.HT=10000;t.state=t.PASSIVE;Actor.add(t);Dungeon.level.mobs.add(t);t.postpone(100f);
                Buff.affect(t,ChaosMagicFury.class,20f);
                TowerFurySmoke.target=t;TowerFurySmoke.aim=cell;TowerFuryExtraSmoke.victim=t;victim=t;
                type=type.substring(6);
            }
            if(mob){Char before=caster;caster=victim;victim=before;}
            burn=burnTarget?victim:caster;freeze=burnTarget?caster:victim;
            potion=!"none".equals(type)&&!"meat".equals(type);
            meat="meat".equals(type);
            if(freeze instanceof Hero){
                Hero h=(Hero)freeze;
                // Keep the real native top-level candidate list controlled
                // without changing the effect selector or native detach logic.
                for(Item item:new java.util.ArrayList<Item>(h.belongings.backpack.items))
                    if(!item.unique&&(item instanceof Potion||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat))
                        item.detachAll(h.belongings.backpack);
                if(potion||meat){
                    held=meat?new com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat():bottle(type);
                    held.quantity(2);check(held.collect(h.belongings.backpack)&&h.belongings.backpack.items.contains(held),"real top-level native candidate");
                }
            }else if(thief){
                held=meat?new com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat():bottle(type);
                ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief)freeze).item=held;
            }else check(!potion&&!meat,"no original inventory on normal Gnoll");
            party.refreshVision();driver.journal().snapshot(0);driver.journal().snapshot(1);
        }
        private static Potion bottle(String name)throws Exception{
            if(name.equals("Shielding"))return new com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShielding();
            return (Potion)Class.forName("com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOf"+name)
                    .getDeclaredConstructor().newInstance();
        }
        private static void cast(boolean mob,boolean burnTarget)throws Exception{
            TowerFuryExtraSmoke.attack(mob);
            check(caster==TowerFuryExtraSmoke.caster&&victim==TowerFuryExtraSmoke.victim,"actual scheduled caster/impact identity");
            if(potion&&freeze instanceof Hero&&!held.unique)Buff.affect(freeze,Ooze.class).set(20f);
            check(driver.due()==TowerFurySmoke.pending(),"actual deferred actor remains next after controlled splash witness");
            TowerFuryExtraSmoke.arm("BurnAndFreeze",burnTarget);
        }
        private static void resolve(boolean blockedBurn,boolean blockedFreeze){
            long s0=party.heroes()[0].actionSpendCount(),s1=party.heroes()[1].actionSpendCount();
            float time=Actor.absoluteTime();
            check(!ChaosMagicFury.resolvingFor(caster)&&!Frost.coopFuryFreezeAllowed(freeze,caster),
                    "external caller cannot use deferred native inventory permission");
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&TowerFurySmoke.pending()==null
                    &&Actor.absoluteTime()==time&&!ChaosMagicFury.resolvingFor(caster)
                    &&party.heroes()[0].actionSpendCount()==s0&&party.heroes()[1].actionSpendCount()==s1,
                    "actual native deferred event zero extra action or world time");
            Burning fire=burn.buff(Burning.class);Frost ice=freeze.buff(Frost.class);
            check(blockedBurn?fire==null:fire!=null&&fire.responsibleChar(burn)==caster
                    &&fire.iconTextDisplay().equals("8"),"exact selected native burn recipient, source and 8-turn duration");
            check(blockedFreeze?ice==null:ice!=null&&Math.abs(ice.cooldown()-Frost.DURATION*freeze.resist(Frost.class))<.001f
                    &&freeze.paralysed>0,"exact selected native freeze recipient and actual control timer");
            if(held!=null){
                if(thief){
                    Item now=((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief)freeze).item;
                    check(meat?now instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio:now==null,
                            "actual native Thief carried item frozen exactly once");
                }else if(!blockedFreeze){
                    Hero h=(Hero)freeze;
                    if(held.unique)check(h.belongings.backpack.contains(held)&&held.quantity()==2,
                            "native unique strength resources protected from inventory freeze");
                    else check(h.belongings.backpack.contains(held)&&held.quantity()==1,"exact one native physical top-level unit frozen");
                    if(potion&&!held.unique)check(h.buff(Ooze.class)==null,"actual original splash clears ooze, not just deleting bottle");
                    if(meat)check(h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio.class)!=null,
                            "actual original mystery meat conversion");
                }else check(held.quantity()==2,"blocked teammate freeze retains both inventory units");
            }
            check(party.heroes()[1-seat]==burn||party.heroes()[1-seat]==freeze
                    ||party.heroes()[1-seat].buff(Burning.class)==null&&party.heroes()[1-seat].buff(Frost.class)==null,
                    "unrelated seat unaffected");
            System.out.println("PASS original BurnAndFreeze caster="+caster.getClass().getSimpleName()+" seat="+seat
                    +" burn="+burn.getClass().getSimpleName()+" freeze="+freeze.getClass().getSimpleName()+" held="+(held==null?"none":held.getClass().getSimpleName()));
        }
        private static void checkpoint(java.nio.file.Path path)throws Exception{
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,Dungeon.level);
            com.watabou.utils.Bundle saved=new com.watabou.utils.Bundle();
            saved.put("game",Dungeon.coopGameBundle());saved.put("peer",party.heroes()[1]);saved.put("floor",Dungeon.level);
            saved.put("party",party.checkpoint(visited));saved.put("schedule",Actor.coopSchedule());saved.put("driver",driver.checkpoint());
            saved.put("rng",com.watabou.utils.Random.coopBaseState());saved.put("caster",caster.id());saved.put("burn",burn.id());saved.put("freeze",freeze.id());
            saved.put("burnId",burn.buff(Burning.class).id());saved.put("iceId",freeze.buff(Frost.class).id());
            saved.put("iceTime",freeze.buff(Frost.class).cooldown());saved.put("time",Actor.absoluteTime());
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(saved);}
            System.out.println("PASS checkpoint actual native burn/frozen actor identities and state");
        }
        private static void restore(java.nio.file.Path path,boolean mob)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle saved=store.read();Dungeon.restoreCoopGameBundle(saved.getBundle("game"));Hero peer=(Hero)saved.get("peer");peer.enableIndependentQuickSlots();
                com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=(com.shatteredpixel.shatteredpixeldungeon.levels.Level)saved.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,floor);
                Dungeon.installCoopRestoredLevel(floor,peer);party=CoopParty.restoreCheckpoint(floor,Dungeon.hero,peer,saved.getBundle("party"),saved.getBundle("schedule"),visited);
                com.watabou.utils.Random.restoreCoopBase(saved.getLong("rng"));driver=new CoopFloorDriver(party,null,saved.getBundle("driver"));
                caster=Actor.findCharById(saved.getInt("caster"));burn=Actor.findCharById(saved.getInt("burn"));freeze=Actor.findCharById(saved.getInt("freeze"));
                Burning fire=burn.buff(Burning.class);Frost ice=freeze.buff(Frost.class);
                check(fire!=null&&fire.id()==saved.getInt("burnId")&&fire.responsibleChar(burn)==caster
                        &&ice!=null&&ice.id()==saved.getInt("iceId")&&ice.cooldown()==saved.getFloat("iceTime")
                        &&TowerFurySmoke.pending()==null&&Actor.absoluteTime()==saved.getFloat("time"),
                        "fresh JVM native exact persistent caster, fire, Frost control and no replay");
                party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);TowerChaosSmoke.party=party;TowerChaosSmoke.driver=driver;
                for(int i=0;i<1000&&driver.due()!=fire;i++)TowerChaosSmoke.step();
                check(driver.due()==fire,"actual native first persistent tick");
                int hp=burn.HP;long dealt=party.combatStats().run(seat).dealt,taken=party.combatStats().run(seat).taken;
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual scheduled persistent burning tick");
                int loss=hp-burn.HP;
                check(loss>0&&(mob?party.combatStats().run(seat).taken==taken+loss:party.combatStats().run(seat).dealt==dealt+loss),
                        "actual native persistent burning damage attributed to original hostile source, loss="+loss);
                System.out.println("PASS fresh JVM true persistent burning source/tick seat="+seat+" mob="+mob);
            }
        }
        public static long networkFixture(int s)throws Exception{
            prepare(s,false,true,"Healing");
            return TowerFuryExtraSmoke.wireSeed("BurnAndFreeze",true);
        }
        private static void pvp(int first,boolean burnTarget,boolean revoke)throws Exception{
            prepare(first,false,burnTarget,"none");
            Hero peer=party.heroes()[1-seat];peer.pos=victim.pos;
            ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)victim).destroyWithoutRewards();
            victim=peer;TowerFurySmoke.target=peer;TowerFurySmoke.aim=peer.pos;TowerFuryExtraSmoke.victim=peer;
            burn=burnTarget?peer:owner;freeze=burnTarget?owner:peer;
            // Force only a controlled real two-unit physical candidate on
            // the peer so that a revoked freeze cannot eat a private potion.
            if(!burnTarget){
                held=new PotionOfHealing().quantity(2);
                check(held.collect(peer.belongings.backpack),"actual peer inventory fixture");
                potion=true;
            }
            party.refreshVision();driver.journal().snapshot(0);driver.journal().snapshot(1);
            for(int s=0;s<2;s++)check(party.inputs().submit(s,party.inputs().lastSequence(s)+1,party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1,0),"actual mutual consent");
            TowerFurySmoke.cast();TowerFuryExtraSmoke.arm("BurnAndFreeze",burnTarget);
            if(revoke)check(party.inputs().submit(1-seat,party.inputs().lastSequence(1-seat)+1,party.inputs().epoch(),Kind.FRIENDLY_FIRE_OFF,-1,0),"live option revoke");
            // potion splash assertion only when the controlled ooze is present.
            if(!burnTarget&&!revoke)Buff.affect(peer,Ooze.class).set(20f);
            resolve(revoke&&burnTarget,revoke&&!burnTarget);
            if(burnTarget&&!revoke){
                Burning fire=peer.buff(Burning.class);
                check(fire!=null&&fire.responsibleChar(peer)==owner,"native applied peer burning originally consented");
                check(party.inputs().submit(1-seat,party.inputs().lastSequence(1-seat)+1,party.inputs().epoch(),Kind.FRIENDLY_FIRE_OFF,-1,0),"actual revoke after applied burn");
                for(int i=0;i<1000&&driver.due()!=fire;i++)TowerChaosSmoke.step();
                check(driver.due()==fire,"actual previously applied native fire tick");
                int hp=peer.HP;
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&peer.HP==hp&&peer.buff(Burning.class)==null,
                        "revoked consent stops actual persistent damage and fire inventory tick");
            }
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];seat=Integer.parseInt(args[1]);boolean mob=Boolean.parseBoolean(args[2]),burnTarget=Boolean.parseBoolean(args[3]);String type=args[4];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fury-burn-freeze-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("read"))restore(Paths.get(args[5]),mob);
                else if(mode.equals("pvp"))pvp(seat,burnTarget,Boolean.parseBoolean(type));
                else{
                    prepare(seat,mob,burnTarget,type);cast(mob,burnTarget);
                    if(mode.equals("pending")){
                        boolean rejected=false;
                        try{driver.advanceOne();}catch(IllegalStateException ex){rejected=ex.getMessage().contains("Unadapted native Tower Fury Frost inventory");}
                        check(rejected&&freeze.buff(Frost.class)==null&&burn.buff(Burning.class)==null&&held.quantity()==2,
                                "unreviewed original candidate diagnosed without subset reroll or mutation");
                        System.out.println("PASS explicit hazard gate blocker, no replacement selection");
                    }else{
                        resolve(false,false);
                        if(mode.equals("write"))checkpoint(Paths.get(args[5]));
                    }
                }
            }finally{if(party!=null)party.close();}
        }
    }

    /** Real native Fury Frost selects the original Purity bottle, including
     * its actual connected radius-three clearing and special EternalFire
     * global extinguish. No cast, healing, or private inventory shortcuts. */
    public static final class TowerFuryPuritySmoke {
        private static CoopParty party;
        private static CoopFloorDriver driver;
        public static int center,near,far,potionImage;
        private static int seat;
        private static void seed() {
            party=TowerFuryBurnFreezeSmoke.party;driver=TowerFuryBurnFreezeSmoke.driver;
            center=TowerFuryBurnFreezeSmoke.freeze.pos;
            com.watabou.utils.PathFinder.buildDistanceMap(center,com.watabou.utils.BArray.not(Dungeon.level.solid,null),3);
            near=far=-1;
            for(int c=0;c<Dungeon.level.length();c++)if(Dungeon.level.insideMap(c)&&Dungeon.level.passable[c]
                    &&!Dungeon.level.pit[c]&&Actor.findChar(c)==null){
                if(com.watabou.utils.PathFinder.distance[c]==3&&near<0)near=c;
                if(com.watabou.utils.PathFinder.distance[c]==Integer.MAX_VALUE&&Dungeon.level.distance(center,c)>6&&far<0)far=c;
            }
            check(near>=0&&far>=0,"actual connected radius edge and actual distant native ground cell");
            Hero own=party.heroes()[seat],other=party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(ToxicGas.seedFromCast(center,5,own));
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(ToxicGas.seedFromCast(near,7,own));
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(ToxicGas.seedFromCast(far,11,other));
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(Freezing.seedFromCast(near,4,own));
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(Freezing.seedFromCast(far,6,other));
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(Fire.seedFromCast(near,2,own));
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(Fire.seedFromCast(far,3,other));
            // The original EternalFire.clear extinguishes its entire wall
            // when one affected cell is selected, including outside radius.
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(Blob.seed(near,1,
                    com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire.class));
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(Blob.seed(far,1,
                    com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire.class));
            check(Blob.volumeAt(center,ToxicGas.class)==5&&Blob.volumeAt(near,ToxicGas.class)==7
                    &&Blob.volumeAt(far,ToxicGas.class)==11,"actual native gas input values");
            party.refreshVision();driver.journal().snapshot(0);driver.journal().snapshot(1);
        }
        private static void verify(boolean thief){
            Hero other=party.heroes()[1-seat];
            ToxicGas gas=(ToxicGas)Dungeon.level.blobs.get(ToxicGas.class);
            Freezing cold=(Freezing)Dungeon.level.blobs.get(Freezing.class);
            Fire fire=(Fire)Dungeon.level.blobs.get(Fire.class);
            check(gas!=null&&cold!=null&&fire!=null
                    &&gas.cur[center]==0&&gas.cur[near]==0&&gas.provenOwnerAt(center)==null&&gas.provenOwnerAt(near)==null
                    &&cold.cur[near]==0&&fire.cur[near]==0&&cold.provenOwnerAt(near)==null&&fire.provenOwnerAt(near)==null,
                    "actual Purity clears center/radius boundary and stale provenance");
            check(gas.cur[far]==11&&cold.cur[far]==6&&fire.cur[far]==3
                    &&gas.provenOwnerAt(far)==other&&cold.provenOwnerAt(far)==other&&fire.provenOwnerAt(far)==other,
                    "native ordinary blobs outside connected radius retained in exact other-seat custody");
            check(Blob.volumeAt(near,com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire.class)==0
                    &&Blob.volumeAt(far,com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire.class)==0,
                    "native special EternalFire whole-wall extinction preserved outside radius");
            check(gas.volume==java.util.Arrays.stream(gas.cur).sum()&&cold.volume==java.util.Arrays.stream(cold.cur).sum()
                    &&fire.volume==java.util.Arrays.stream(fire.cur).sum(),"actual native volume conservation after clearance");
            check(new PotionOfPurity().isKnown(),"original visible Purity shatter identifies potion");
            Char freeze=Actor.findChar(center);check(freeze!=null&&freeze.buff(Frost.class)!=null&&freeze.buff(BlobImmunity.class)==null,
                    "native actual Frost plus shatter, not drinking or granting immunity");
            if(thief)check(((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief)freeze).item==null,"actual native Thief potion gone once");
            else{
                Hero h=(Hero)freeze;Item item=h.belongings.getItem(PotionOfPurity.class);
                check(item!=null&&item.quantity()==1,"native one real bottle retained, never two consumed");
            }
            System.out.println("PASS original connected radius Purity clears true owned gas/cold/fire, retains far owner, native EternalFire whole wall");
        }
        private static void prepare(int first,boolean mob,boolean thief)throws Exception{
            seat=first;TowerFuryBurnFreezeSmoke.prepare(seat,mob,!mob&&!thief,thief?"thief-Purity":"Purity");
            party=TowerFuryBurnFreezeSmoke.party;driver=TowerFuryBurnFreezeSmoke.driver;
            check(!new PotionOfPurity().isKnown(),"native Purity starts unidentified in physical fixture");
        }
        public static long networkFixture(int first)throws Exception{
            prepare(first,false,false);seed();
            // Controlled initial hazard deadlines ensure the physical wand
            // precedes the first diffusion tick in either scheduler seat.
            // Native Fury, item draw, Purity clear and later actors remain real.
            for(Blob b:Dungeon.level.blobs.values())if(b instanceof ToxicGas||b instanceof Fire||b instanceof Freezing
                    ||b instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire)
                Actor.rebaseCoopActor(b,Math.max(1f,TowerFurySmoke.owner.cooldown()+1f));
            potionImage=TowerFuryBurnFreezeSmoke.held.image;
            check(driver.due()==TowerFurySmoke.owner,"actual native original caster still due before physical input");
            return TowerFuryExtraSmoke.wireSeed("BurnAndFreeze",true);
        }
        private static void save(java.nio.file.Path path)throws Exception{
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,Dungeon.level);
            com.watabou.utils.Bundle saved=new com.watabou.utils.Bundle();saved.put("game",Dungeon.coopGameBundle());saved.put("peer",party.heroes()[1]);saved.put("floor",Dungeon.level);
            saved.put("party",party.checkpoint(visited));saved.put("schedule",Actor.coopSchedule());saved.put("driver",driver.checkpoint());
            saved.put("rng",com.watabou.utils.Random.coopBaseState());saved.put("center",center);saved.put("near",near);saved.put("far",far);
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(saved);}
        }
        private static void restore(java.nio.file.Path path)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle saved=store.read();Dungeon.restoreCoopGameBundle(saved.getBundle("game"));Hero peer=(Hero)saved.get("peer");peer.enableIndependentQuickSlots();
                com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=(com.shatteredpixel.shatteredpixeldungeon.levels.Level)saved.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,floor);
                Dungeon.installCoopRestoredLevel(floor,peer);party=CoopParty.restoreCheckpoint(floor,Dungeon.hero,peer,saved.getBundle("party"),saved.getBundle("schedule"),visited);
                com.watabou.utils.Random.restoreCoopBase(saved.getLong("rng"));driver=new CoopFloorDriver(party,null,saved.getBundle("driver"));
                center=saved.getInt("center");near=saved.getInt("near");far=saved.getInt("far");
                check(TowerFurySmoke.pending()==null,"no repeated native Fury clearing after restart");verify(false);
                System.out.println("PASS fresh JVM exact cleared/remaining native hazards and persistent seat source");
            }
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];seat=Integer.parseInt(args[1]);boolean mob=Boolean.parseBoolean(args[2]),thief=Boolean.parseBoolean(args[3]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fury-purity-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("read"))restore(Paths.get(args[4]));
                else{
                    prepare(seat,mob,thief);TowerFuryBurnFreezeSmoke.cast(mob,!mob&&!thief);seed();
                    check(driver.due()==TowerFurySmoke.pending(),"actual deferred event precedes independent hazard evolution");
                    TowerFuryBurnFreezeSmoke.resolve(false,false);verify(thief);
                    if(mode.equals("write"))save(Paths.get(args[4]));
                }
            }finally{if(party!=null)party.close();}
        }
    }

    /** Original Fury bottle RNG, persistent cloud and native effect ticks.
     * Signed actor IDs remain private authority provenance, not wire data. */
    public static final class TowerFuryGasSmoke {
        private static CoopParty party;
        private static CoopFloorDriver driver;
        private static Char caster,target;
        private static OwnedCloud gas;
        public static int center,potionImage;
        private static int seat;
        private static String name;
        private static Class<? extends OwnedCloud> type(){
            return "ToxicGas".equals(name)?ToxicGas.class:"ParalyticGas".equals(name)?ParalyticGas.class:ConfusionGas.class;
        }
        private static void prepare(int first,boolean mob,boolean thief,String bottle)throws Exception{
            seat=first;name=bottle;TowerFuryBurnFreezeSmoke.prepare(seat,mob,!mob&&!thief,thief?"thief-"+name:name);
            party=TowerFuryBurnFreezeSmoke.party;driver=TowerFuryBurnFreezeSmoke.driver;
            caster=TowerFuryBurnFreezeSmoke.caster;target=TowerFuryBurnFreezeSmoke.freeze;
            center=target.pos;potionImage=TowerFuryBurnFreezeSmoke.held.image;
            OwnedCloud prior=type().cast(Dungeon.level.blobs.get(type()));
            // Isolate one original starting cloud in this controlled fixture.
            // Generated distant existing gases are not part of this source;
            // separate real mixed-source evolution is tested below.
            if(prior!=null)prior.fullyClear();
            // The native generated ToxicGasRoom has independent repeating
            // vents which would introduce unrelated environmental sources
            // during a provenance-only test. Stop those in the fixture;
            // native source mixing is then exercised explicitly.
            if(type()==ToxicGas.class){
                Blob vent=Dungeon.level.blobs.get(com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ToxicGasRoom.ToxicGasSeed.class);
                if(vent!=null)vent.fullyClear();
            }
            check(!TowerFuryBurnFreezeSmoke.held.isIdentified()&&!newBottleKnown(),"original unknown native physical bottle");
        }
        private static boolean newBottleKnown()throws Exception{
            return TowerFuryBurnFreezeSmoke.bottle(name).isKnown();
        }
        private static void resolve(boolean mob,boolean thief)throws Exception{
            TowerFuryBurnFreezeSmoke.cast(mob,!mob&&!thief);
            boolean failed=false;
            try{ToxicGas.seedFromFury(center,1,caster);}catch(IllegalStateException e){failed=true;}
            check(failed,"external caller may not manufacture deferred provenance");
            TowerFuryBurnFreezeSmoke.resolve(false,false);
            gas=type().cast(Dungeon.level.blobs.get(type()));
            verifyInitial();
            check(newBottleKnown(),"actual visible physical gas bottle identifies natively");
        }
        private static void verifyInitial(){
            check(gas!=null&&gas.cur[center]==1000&&gas.volume==1000
                    &&gas.provenSourceAt(center,target)==caster
                    &&gas.provenOwnerAt(center)==(caster instanceof Hero?caster:null)
                    &&TowerFurySmoke.pending()==null,
                    "exact native potency, physical initial cell and real actor provenance: "+(gas==null?"null":gas.cur[center]+"/"+gas.volume+" source="+gas.provenSourceAt(center,target)+" expected="+caster));
        }
        public static long networkFixture(int first,String bottle)throws Exception{
            prepare(first,false,false,bottle);
            return TowerFuryExtraSmoke.wireSeed("BurnAndFreeze",true);
        }
        private static void ready(){
            // Keep the genuine previous caster registered and alive but
            // postpone its unrelated next melee attack in this hazard-only
            // fixture. Do not modify the blob's own native deadline.
            for(Char ch:Actor.chars())if(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)ch.postpone(100f);
            for(int i=0;i<1000&&driver.due()!=gas;i++)TowerChaosSmoke.step();
            check(driver.due()==gas,"actual persistent cloud scheduler boundary");
        }
        private static void tick(){
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native persistent blob actor tick");
            check(gas.volume==java.util.Arrays.stream(gas.cur).sum()&&gas.cur[center]>0,"native diffusion volume and actual center: "+gas.volume+"/"+java.util.Arrays.stream(gas.cur).sum()+" center="+gas.cur[center]);
        }
        private static void place(Char witness){
            Char occupant=Actor.findChar(center);
            if(occupant!=null&&occupant!=witness){
                int former=witness.pos;occupant.pos=former;witness.pos=center;
            }else witness.pos=center;
            Buff.detach(witness,Frost.class);Buff.detach(witness,Paralysis.class);Buff.detach(witness,Vertigo.class);
            party.refreshVision();driver.journal().snapshot(0);driver.journal().snapshot(1);
        }
        private static void effect(Char witness,boolean blocked){
            ready();
            check(witness.pos==center&&witness.isAlive()&&!party.incapacitated(witness)
                    &&gas.cur[center]>0&&gas.provenSourceAt(center,witness)==caster,
                    "actual live target on native controlled cloud before effect");
            int hp=witness.HP,shield=witness.shielding();long dealt=party.combatStats().run(seat).dealt,taken=party.combatStats().run(seat).taken;
            long peerLoss=party.combatStats().run(1-seat).otherLoss,peerTaken=party.combatStats().run(1-seat).taken;
            tick();
            if(type()==ToxicGas.class){
                int loss=hp-witness.HP;
                if(blocked)check(loss==0&&witness.shielding()==shield
                        &&party.combatStats().run(1-seat).otherLoss==peerLoss&&party.combatStats().run(1-seat).taken==peerTaken,
                        "known cooperative gas damage blocked while other hostile cells may still be damaged");
                else {
                    int raw=1+Dungeon.scalingDepth()/5;
                    // The native hero pipeline may reduce actual HP loss
                    // (controlled peer has ordinary defensive effects).
                    // Verify exact effective loss classification and the
                    // unchanged native raw formula for unresisted cases.
                    if(caster instanceof Hero&&witness==party.heroes()[1-seat]){
                        int absorbed=Math.max(0,shield-witness.shielding()),effective=loss+absorbed;
                        check(effective>0&&effective<=raw&&party.combatStats().run(1-seat).otherLoss==peerLoss+effective
                                &&party.combatStats().run(1-seat).taken==peerTaken,
                                "actual friendly native HP/shield loss counted exactly as nonhostile: loss="+loss
                                        +" absorbed="+absorbed+" raw="+raw+" otherDelta="+(party.combatStats().run(1-seat).otherLoss-peerLoss)
                                        +" takenDelta="+(party.combatStats().run(1-seat).taken-peerTaken));
                    }else check(loss==raw,"exact native unresisted toxic HP loss "+loss+" expected="+raw);
                    if(!(witness instanceof Hero)&&caster instanceof Hero)
                        check(party.combatStats().run(seat).dealt==dealt+loss,"true native enemy damage credited to real originating hero");
                    if(witness instanceof Hero&&!(caster instanceof Hero))
                        check(party.combatStats().run(seat).taken==taken+loss,"true native monster cloud damage credited as hostile");
                }
            }else if(type()==ParalyticGas.class){
                check(blocked?witness.buff(Paralysis.class)==null:witness.buff(Paralysis.class)!=null
                        &&witness.buff(Paralysis.class).cooldown()==Paralysis.DURATION,"actual native paralysis duration and permission");
            }else {
                check(blocked?witness.buff(Vertigo.class)==null:witness.buff(Vertigo.class)!=null
                        &&witness.buff(Vertigo.class).cooldown()==2f,"actual native vertigo duration and permission");
            }
            int spread=0;
            for(int cell=0;cell<gas.cur.length;cell++)if(gas.cur[cell]>0){
                check(gas.provenSourceAt(cell,witness)==caster,"actual native diffusion carries exact origin to every nonmixed cell");
                if(cell!=center)spread++;
            }
            check(spread>0,"actual native diffusion reached other cells");
        }
        private static void seedOther(int cell,Hero owner){
            if(type()==ToxicGas.class)ToxicGas.seedFromCast(cell,100,owner);
            else if(type()==ParalyticGas.class)ParalyticGas.seedFromCast(cell,100,owner);
            else ConfusionGas.seedFromCast(cell,100,owner);
        }
        private static void mix(){
            int n=-1;
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS4){
                int cell=center+off;if(Dungeon.level.insideMap(cell)&&gas.cur[cell]>0){n=cell;break;}
            }
            check(n>=0,"actual diffused neighbor before mixed-source test");
            seedOther(n,party.heroes()[1-seat]);
            check(gas.provenSourceAt(n,null)==null&&gas.provenSourceAt(center,null)==caster,
                    "physically mixed cloud loses unique proof, independent cells preserve exact provenance");
            ready();tick();
            check(gas.provenSourceAt(center,null)==null,"actual native diffusion detects mixed contributor, never gives another seat credit");
            System.out.println("PASS original "+name+" native gas source/mixed diffusion seat="+seat+" caster="+caster.getClass().getSimpleName());
        }
        private static void consent(boolean allowed){
            for(int s=0;s<2;s++)check(party.inputs().submit(s,party.inputs().lastSequence(s)+1,party.inputs().epoch(),
                    allowed?Kind.FRIENDLY_FIRE_ON:Kind.FRIENDLY_FIRE_OFF,-1,0),"live original cooperative option");
        }
        private static void pvp()throws Exception{
            Hero peer=party.heroes()[1-seat];
            place(peer);effect(peer,true);
            consent(true);effect(peer,false);
            consent(false);Buff.detach(peer,Paralysis.class);Buff.detach(peer,Vertigo.class);
            effect(peer,true);
            System.out.println("PASS actual native "+name+" live friendly consent and revoke on same persistent cloud");
        }
        private static void save(java.nio.file.Path path)throws Exception{
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,Dungeon.level);
            com.watabou.utils.Bundle saved=new com.watabou.utils.Bundle();
            saved.put("game",Dungeon.coopGameBundle());saved.put("peer",party.heroes()[1]);saved.put("floor",Dungeon.level);
            saved.put("party",party.checkpoint(visited));saved.put("schedule",Actor.coopSchedule());saved.put("driver",driver.checkpoint());
            saved.put("rng",com.watabou.utils.Random.coopBaseState());saved.put("center",center);saved.put("caster",caster.id());
            saved.put("target",target.id());saved.put("gas",gas.id());saved.put("time",Actor.absoluteTime());
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(saved);}
            System.out.println("PASS persisted physical gas actual actor ID/clock/owner");
        }
        private static void restore(java.nio.file.Path path)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle saved=store.read();Dungeon.restoreCoopGameBundle(saved.getBundle("game"));Hero peer=(Hero)saved.get("peer");peer.enableIndependentQuickSlots();
                com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=(com.shatteredpixel.shatteredpixeldungeon.levels.Level)saved.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,floor);
                Dungeon.installCoopRestoredLevel(floor,peer);party=CoopParty.restoreCheckpoint(floor,Dungeon.hero,peer,saved.getBundle("party"),saved.getBundle("schedule"),visited);
                com.watabou.utils.Random.restoreCoopBase(saved.getLong("rng"));driver=new CoopFloorDriver(party,null,saved.getBundle("driver"));
                caster=Actor.findCharById(saved.getInt("caster"));target=Actor.findCharById(saved.getInt("target"));center=saved.getInt("center");
                gas=type().cast(floor.blobs.get(type()));verifyInitial();
                check(gas.id()==saved.getInt("gas")&&Actor.absoluteTime()==saved.getFloat("time"),"fresh JVM retains true blob actor and deadline");
                party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);TowerChaosSmoke.party=party;TowerChaosSmoke.driver=driver;
                System.out.println("PASS fresh JVM restores original Fury "+name+" actor and exact source");
                afterRestore();
            }
        }
        private static void afterRestore(){
            Char witness=target;
            if(caster instanceof Hero){
                witness=null;
                for(Char c:Actor.chars())if(c instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll&&Actor.isHostile(caster,c)){witness=c;break;}
                check(witness!=null,"actual native hostile witness");
            }
            place(witness);effect(witness,false);mix();
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];seat=Integer.parseInt(args[1]);boolean mob=Boolean.parseBoolean(args[2]),thief=Boolean.parseBoolean(args[3]);name=args[4];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fury-gas-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("read"))restore(Paths.get(args[5]));
                else{
                    prepare(seat,mob,thief,name);resolve(mob,thief);
                    if(mode.equals("write"))save(Paths.get(args[5]));
                    else if(mode.equals("pvp"))pvp();
                    else if(thief){effect(target,false);mix();}
                }
            }finally{if(party!=null)party.close();}
        }
    }

    /** Actual native Liquid Flame incidental shatter followed by original
     * scheduled Fire and Burning actors, including inherited monster source. */
    public static final class TowerFuryLiquidFireSmoke {
        private static CoopParty party;
        private static CoopFloorDriver driver;
        private static Char caster,freeze;
        private static Fire fire;
        private static int seat;
        public static int center,potionImage;
        private static void prepare(int first,boolean mob,boolean thief)throws Exception{
            prepareBottle(first,mob,thief,"LiquidFlame");
        }
        private static void prepareBottle(int first,boolean mob,boolean thief,String bottle)throws Exception{
            seat=first;TowerFuryBurnFreezeSmoke.prepare(seat,mob,!mob&&!thief,thief?"thief-"+bottle:bottle);
            party=TowerFuryBurnFreezeSmoke.party;driver=TowerFuryBurnFreezeSmoke.driver;
            caster=TowerFuryBurnFreezeSmoke.caster;freeze=TowerFuryBurnFreezeSmoke.freeze;
            // The default original start is adjacent to a floor transition
            // and deliberately fails the hazardous footprint preflight.
            // Choose actual generated safe terrain for this controlled
            // feature test, without editing production map/approval policy.
            Hero own=TowerFurySmoke.owner;Char enemy=TowerFurySmoke.target;int c0=-1,c1=-1;
            for(int cell=0;cell<Dungeon.level.length()&&c0<0;cell++)if(freeFixture(cell)&&safeFootprint(cell))
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                    int next=cell+off;if(freeFixture(next)){c0=cell;c1=next;break;}
                }
            check(c0>=0&&c1>=0,"actual generated original safe adjacent hazardous footprint");
            if(freeze==own){own.pos=c0;enemy.pos=c1;}else{enemy.pos=c0;own.pos=c1;}
            center=freeze.pos;TowerFurySmoke.aim=enemy.pos;
            party.refreshVision();driver.journal().snapshot(0);driver.journal().snapshot(1);
            check(TowerChaosSmoke.wands[seat].coopCanZap(own,enemy.pos),"actual physical native wand target in controlled safe footprint");
            potionImage=TowerFuryBurnFreezeSmoke.held.image;
            for(Blob b:Dungeon.level.blobs.values())if(b instanceof Fire||b instanceof Freezing||b instanceof CursedFlame)b.fullyClear();
            check(!TowerFuryBurnFreezeSmoke.bottle(bottle).isKnown(),"native physical unidentified hazard bottle");
        }
        private static boolean freeFixture(int cell){
            return Dungeon.level.insideMap(cell)&&Dungeon.level.passable[cell]&&!Dungeon.level.pit[cell]
                    &&Dungeon.level.traps.get(cell)==null&&Actor.findChar(cell)==null;
        }
        private static boolean safeFootprint(int cell){
            com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=Dungeon.level;
            boolean[] seen=new boolean[floor.length()];java.util.ArrayDeque<Integer> pending=new java.util.ArrayDeque<>();
            for(int step:com.watabou.utils.PathFinder.NEIGHBOURS9){
                int n=cell+step;if(floor.insideMap(n)&&!floor.solid[n]&&!seen[n]){seen[n]=true;pending.add(n);}
            }
            while(!pending.isEmpty()){
                int n=pending.remove();
                if(floor.pit[n]||floor.getTransition(n)!=null||floor.map[n]==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WELL
                        ||floor.plants.get(n)!=null||floor.traps.get(n)!=null&&floor.traps.get(n).active)return false;
                Char ch=Actor.findChar(n);
                if(ch!=null&&ch.isAlive()&&(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic
                        ||ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC
                        ||Char.hasProp(ch,Char.Property.BOSS)||Char.hasProp(ch,Char.Property.BOSS_MINION)))return false;
                Heap h=floor.heaps.get(n);if(h!=null)for(Item it:h.items)if(it instanceof com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)return false;
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS4){
                    int next=n+off;if(floor.insideMap(next)&&!seen[next]&&floor.flamable[next]){seen[next]=true;pending.add(next);}
                }
            }
            return true;
        }
        private static void verifyInitial(){
            fire=(Fire)Dungeon.level.blobs.get(Fire.class);
            int count=0;
            for(int cell=0;cell<Dungeon.level.length();cell++){
                boolean footprint=false;
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS9)if(cell==center+off&&Dungeon.level.insideMap(cell)&&!Dungeon.level.solid[cell])footprint=true;
                check(fire!=null&&fire.cur[cell]==(footprint?2:0),"original native 3x3 footprint cell="+cell);
                if(footprint){
                    count++;check(fire.provenSourceAt(cell,freeze)==caster
                            &&fire.provenOwnerAt(cell)==(caster instanceof Hero?caster:null),"actual initial cell source");
                }
            }
            check(count>0&&fire.volume==count*2&&new PotionOfLiquidFlame().isKnown(),"exact native flame seed volume and identification");
        }
        private static void resolve(boolean mob,boolean thief)throws Exception{
            TowerFuryBurnFreezeSmoke.cast(mob,!mob&&!thief);
            boolean refused=false;
            try{Fire.seedFromFury(center,2,caster);}catch(IllegalStateException e){refused=true;}
            check(refused,"external caller cannot claim original deferred source");
            TowerFuryBurnFreezeSmoke.resolve(false,false);verifyInitial();
            check(fire.provenFuryDelivery(freeze)==null,"no signed delivery scope outside actual Fire actor");
            check(TowerFurySmoke.pending()==null,"native deferred event settled once");
        }
        public static long networkFixture(int first)throws Exception{
            prepare(first,false,false);
            return TowerFuryExtraSmoke.wireSeed("BurnAndFreeze",true);
        }
        private static void waitActor(Actor actor){
            for(Char ch:Actor.chars())if(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)ch.postpone(100f);
            for(int i=0;i<1000&&driver.due()!=actor;i++)TowerChaosSmoke.step();
            check(driver.due()==actor,"actual native scheduled "+actor.getClass().getSimpleName());
        }
        private static void place(Char witness,int cell){
            Char occupant=Actor.findChar(cell);
            if(occupant!=null&&occupant!=witness)occupant.pos=witness.pos;
            witness.pos=cell;party.refreshVision();driver.journal().snapshot(0);driver.journal().snapshot(1);
        }
        private static void fireTick(Char witness,boolean blocked){
            waitActor(fire);
            check(witness.pos==center&&witness.isAlive()&&fire.cur[center]>0&&fire.provenSourceAt(center,witness)==caster,
                    "actual live witness on native source cell");
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&fire.volume==java.util.Arrays.stream(fire.cur).sum(),"actual original Fire.evolve");
            Burning burn=witness.buff(Burning.class);
            check(blocked?burn==null:burn!=null&&burn.responsibleChar(witness)==caster&&burn.iconTextDisplay().equals("8"),
                    "actual new original Burning, proven source and live permission");
            for(int cell=0;cell<fire.cur.length;cell++)if(fire.cur[cell]>0)
                check(fire.provenSourceAt(cell,witness)==caster,"actual original Fire diffusion/spread retains source");
        }
        private static void verifyPersistent(Char witness){
            Burning burn=witness.buff(Burning.class);
            check(burn!=null&&burn.responsibleChar(witness)==caster&&burn.provenFuryFireSource(witness.pos)==null,
                    "actual persistent origin retained, but no transferable terrain source permission outside scheduled actor");
            int far=-1;
            for(int cell=0;cell<Dungeon.level.length();cell++)if(Dungeon.level.insideMap(cell)&&Dungeon.level.passable[cell]
                    &&!Dungeon.level.pit[cell]&&Dungeon.level.map[cell]==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY
                    &&Dungeon.level.distance(center,cell)>6&&Actor.findChar(cell)==null
                    &&Dungeon.level.traps.get(cell)==null&&Dungeon.level.plants.get(cell)==null){far=cell;break;}
            check(far>=0,"controlled original distant native ignition terrain");
            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(far,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.GRASS);
            place(witness,far);
            check(Dungeon.level.flamable[far]&&Blob.volumeAt(far,Fire.class)==0,"actual flammable terrain not already ignited");
            waitActor(burn);
            int before=witness.HP;long dealt=party.combatStats().run(seat).dealt,taken=party.combatStats().run(seat).taken;
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&witness.HP<before,"actual persistent native Burning damage");
            int loss=before-witness.HP;
            if(caster instanceof Hero)check(party.combatStats().run(seat).dealt==dealt+loss,"real originating hero gets actual enemy HP loss");
            else check(party.combatStats().run(seat).taken==taken+loss,"real originating monster registers hostile loss");
            check(Blob.volumeAt(far,Fire.class)==4&&fire.provenSourceAt(far,witness)==caster,
                    "actual native Burning tick ignites new distant fire and inherits durable origin");
            System.out.println("PASS actual native LiquidFlame -> ground Fire -> Burning -> distant terrain Fire, real "+caster.getClass().getSimpleName()+" seat="+seat);
        }
        private static Char witness(){
            if(!(caster instanceof Hero))return freeze;
            for(Char c:Actor.chars())if(c instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll&&c.buff(Burning.class)==null&&Actor.isHostile(caster,c))return c;
            throw new AssertionError("actual separate hostile witness");
        }
        private static void nativeContinuation(Char witness){
            place(witness,center);Buff.detach(witness,Burning.class);Buff.detach(witness,Frost.class);
            // A controlled ordinary grass cell just beyond the actual
            // original 3x3 impact proves the native next-wave spread,
            // not merely the source retained in initial cells.
            int edge=-1;
            for(int c=0;c<fire.cur.length&&edge<0;c++)if(fire.cur[c]>0)
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS4){
                    int n=c+off;
                    if(freeFixture(n)&&fire.cur[n]==0&&Dungeon.level.getTransition(n)==null&&Dungeon.level.plants.get(n)==null){
                        edge=n;break;
                    }
                }
            check(edge>=0,"actual legal neighboring native spread cell");
            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(edge,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.GRASS);
            fireTick(witness,false);
            check(fire.cur[edge]==4&&fire.provenSourceAt(edge,witness)==caster,"actual native new cardinal spread carries original source");
            Fire.seedFromCast(edge,2,party.heroes()[1-seat]);
            check(fire.cur[edge]==6&&fire.provenSourceAt(edge,witness)==null&&fire.provenOwnerAt(edge)==null
                    &&fire.provenSourceAt(center,witness)==caster,
                    "actual mixed new fire cell never gains false party credit, original independent fire remains");
            verifyPersistent(witness);
        }
        private static void consent(boolean allow){
            for(int i=0;i<2;i++)check(party.inputs().submit(i,party.inputs().lastSequence(i)+1,party.inputs().epoch(),
                    allow?Kind.FRIENDLY_FIRE_ON:Kind.FRIENDLY_FIRE_OFF,-1,0),"actual live friendly consent option");
        }
        private static void pvp(){
            Hero peer=party.heroes()[1-seat];place(peer,center);fireTick(peer,true);
            consent(true);fireTick(peer,false);Burning burn=peer.buff(Burning.class);
            consent(false);waitActor(burn);int hp=peer.HP;
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&peer.HP==hp&&peer.buff(Burning.class)==null,
                    "actual revoked consent stops persistent native flame damage/inventory");
            System.out.println("PASS native fire cloud and persistent burn live mutual consent/revoke seat="+seat);
        }
        private static void unsafe()throws Exception{
            com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb bomb=new com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb();
            Dungeon.level.drop(bomb,center);
            TowerFuryBurnFreezeSmoke.cast(false,true);
            boolean failed=false;
            try{driver.advanceOne();}catch(IllegalStateException e){failed=e.getMessage().contains("Unadapted native Tower Fury Frost inventory");}
            check(failed&&freeze.buff(Frost.class)==null&&TowerFuryBurnFreezeSmoke.burn.buff(Burning.class)==null
                    &&TowerFuryBurnFreezeSmoke.held.quantity()==2&&Dungeon.level.heaps.get(center).items.contains(bomb)
                    &&Blob.volumeAt(center,Fire.class)==0,"unreviewed original explosion footprint fails before inventory/status mutation, never rerolls");
            System.out.println("PASS explicit original unsafe Bomb footprint diagnostic seat="+seat);
        }
        private static void save(java.nio.file.Path path)throws Exception{
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,Dungeon.level);
            com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();
            b.put("game",Dungeon.coopGameBundle());b.put("peer",party.heroes()[1]);b.put("floor",Dungeon.level);b.put("party",party.checkpoint(visited));
            b.put("schedule",Actor.coopSchedule());b.put("driver",driver.checkpoint());b.put("rng",com.watabou.utils.Random.coopBaseState());
            b.put("center",center);b.put("caster",caster.id());b.put("freeze",freeze.id());b.put("fire",fire.id());b.put("time",Actor.absoluteTime());
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(b);}
        }
        private static void restore(java.nio.file.Path path)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle b=store.read();Dungeon.restoreCoopGameBundle(b.getBundle("game"));Hero other=(Hero)b.get("peer");other.enableIndependentQuickSlots();
                com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=(com.shatteredpixel.shatteredpixeldungeon.levels.Level)b.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,floor);
                Dungeon.installCoopRestoredLevel(floor,other);party=CoopParty.restoreCheckpoint(floor,Dungeon.hero,other,b.getBundle("party"),b.getBundle("schedule"),visited);
                com.watabou.utils.Random.restoreCoopBase(b.getLong("rng"));driver=new CoopFloorDriver(party,null,b.getBundle("driver"));
                caster=Actor.findCharById(b.getInt("caster"));freeze=Actor.findCharById(b.getInt("freeze"));center=b.getInt("center");
                verifyInitial();check(fire.id()==b.getInt("fire")&&Actor.absoluteTime()==b.getFloat("time")&&TowerFurySmoke.pending()==null,
                        "fresh JVM exact native ground source actor and no replay");
                party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);TowerChaosSmoke.party=party;TowerChaosSmoke.driver=driver;
                nativeContinuation(witness());
            }
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];seat=Integer.parseInt(args[1]);boolean mob=Boolean.parseBoolean(args[2]),thief=Boolean.parseBoolean(args[3]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fury-liquid-fire-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("read"))restore(Paths.get(args[4]));
                else{
                    prepare(seat,mob,thief);
                    if(mode.equals("unsafe"))unsafe();
                    else{
                        resolve(mob,thief);
                        if(mode.equals("write"))save(Paths.get(args[4]));
                        else if(mode.equals("pvp"))pvp();
                        else nativeContinuation(thief?freeze:witness());
                    }
                }
            }finally{if(party!=null)party.close();}
        }
    }

    /** Native Fury Frost bottle and actual later scheduled restricted cold
     * input, including physical heap/inventory and recursively queued seeds. */
    public static final class TowerFuryFrostSmoke {
        private static CoopParty party;
        private static CoopFloorDriver driver;
        private static Char caster,freeze;
        private static Freezing cold;
        private static int seat;
        public static int center,potionImage;
        private static void prepare(int first,boolean mob,boolean thief)throws Exception{
            seat=first;TowerFuryLiquidFireSmoke.prepareBottle(seat,mob,thief,"Frost");
            party=TowerFuryBurnFreezeSmoke.party;driver=TowerFuryBurnFreezeSmoke.driver;
            caster=TowerFuryBurnFreezeSmoke.caster;freeze=TowerFuryBurnFreezeSmoke.freeze;
            center=freeze.pos;potionImage=TowerFuryBurnFreezeSmoke.held.image;
            // Isolate unrelated continuously seeded native gas-room vents.
            for(Blob blob:Dungeon.level.blobs.values())
                if(blob instanceof ToxicGas||blob instanceof ParalyticGas||blob instanceof ConfusionGas
                        ||blob instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ToxicGasRoom.ToxicGasSeed)blob.fullyClear();
        }
        private static boolean footprint(int cell,int origin){
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS9)
                if(cell==origin+off&&Dungeon.level.insideMap(cell)&&!Dungeon.level.solid[cell])return true;
            return false;
        }
        private static void verifyInitial(){
            cold=(Freezing)Dungeon.level.blobs.get(Freezing.class);
            int volume=0;
            for(int c=0;c<Dungeon.level.length();c++){
                boolean expected=footprint(c,center);
                check(cold!=null&&cold.cur[c]==(expected?10:0)&&cold.provenFuryPolicyAt(c)==expected,"native exact initial cold/policy cell "+c);
                if(expected){
                    volume+=10;
                    check(cold.provenSourceAt(c,freeze)==caster&&cold.provenOwnerAt(c)==(caster instanceof Hero?caster:null),
                            "exact native persistent original actor source");
                }
            }
            check(volume>0&&cold.volume==volume&&TowerFurySmoke.pending()==null&&new PotionOfFrost().isKnown(),
                    "original physical Frost shatter seeds exact native amount, no deferred replay");
        }
        private static void resolve(boolean mob,boolean thief)throws Exception{
            TowerFuryBurnFreezeSmoke.cast(mob,!mob&&!thief);
            boolean blocked=false;
            try{Freezing.seedFromFury(center,10,caster);}catch(IllegalStateException e){blocked=true;}
            check(blocked,"external caller cannot claim actual deferred native cold actor");
            TowerFuryBurnFreezeSmoke.resolve(false,false);verifyInitial();
            check(!cold.deliveringFuryColdAt(center),"no transferable persistent cold delivery scope");
        }
        private static void ready(){
            for(Char c:Actor.chars())if(c instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)c.postpone(100f);
            for(int i=0;i<1000&&driver.due()!=cold;i++)TowerChaosSmoke.step();
            check(driver.due()==cold,"actual original persistent cold actor due");
        }
        private static void tick(){
            ready();check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual scheduled original cold tick");
            check(cold.volume==java.util.Arrays.stream(cold.cur).sum(),"actual native cold volume equals live cells");
            check(!cold.deliveringFuryColdAt(center),"native persistent cold scope cleared after actor");
        }
        private static int nestedCell(Potion p){
            for(int c=0;c<cold.cur.length;c++)if(cold.cur[c]>0&&Actor.findChar(c)==null&&p.canFreezeShatterForTowerCold(c,caster,true))return c;
            throw new AssertionError("actual safe original nested physical ground cell "+p.getClass().getSimpleName());
        }
        private static void drop(Item item,int c){
            Dungeon.level.drop(item,c);check(Dungeon.level.heaps.get(c)!=null&&Dungeon.level.heaps.get(c).items.contains(item),
                    "actual original physical ground stack");
        }
        private static boolean absent(Item item,int c){
            Heap h=Dungeon.level.heaps.get(c);return h==null||!h.items.contains(item);
        }
        /** One original ground stack callback, not one callback per unit,
         * and newly seeded cold must wait for the next actor input buffer. */
        private static void nestedFrost(){
            Potion p=new PotionOfFrost();p.quantity(2);int c=nestedCell(p);
            int[] old=cold.cur.clone();drop(p,c);
            tick();
            int expectedVolume=0,expanded=0;
            for(int n=0;n<cold.cur.length;n++){
                int expected=Math.max(0,old[n]-1)+(footprint(n,c)?10:0);
                check(cold.cur[n]==expected,"original nested new cold queued exactly once, no same-tick recursion cell="+n+" expected="+expected+" actual="+cold.cur[n]);
                if(expected>0){
                    check(cold.provenFuryPolicyAt(n)&&cold.provenSourceAt(n,freeze)==caster,"nested queued cells keep strict real original actor");
                    if(old[n]==0)expanded++;
                }
                expectedVolume+=expected;
            }
            check(expanded>0&&cold.volume==expectedVolume&&absent(p,c),"native physical entire ground stack consumed once and region expanded");
            System.out.println("PASS native original Fury cold ground Frost stack queues next native input exactly once seat="+seat);
        }
        private static Class<? extends Blob> blobFor(String type){
            switch(type){case "ToxicGas":return ToxicGas.class;case "ParalyticGas":return ParalyticGas.class;
                case "Levitation":return ConfusionGas.class;case "LiquidFlame":return Fire.class;
                default:throw new AssertionError("unexpected nested potion");}
        }
        private static Char sourceAt(Blob b,int cell,Char target){
            if(b instanceof Fire)return ((Fire)b).provenSourceAt(cell,target);
            return ((OwnedCloud)b).provenSourceAt(cell,target);
        }
        private static void nestedHazard(String type,boolean mixed)throws Exception{
            Potion p=TowerFuryBurnFreezeSmoke.bottle(type);p.quantity(3);int c=nestedCell(p);
            if(mixed){
                Freezing.seedFromCast(c,3,party.heroes()[1-seat]);
                check(cold.provenSourceAt(c,freeze)==null&&cold.provenFuryPolicyAt(c),"mixed physical cold retains strict policy without false source");
            }
            drop(p,c);tick();
            Blob b=Dungeon.level.blobs.get(blobFor(type));
            check(b!=null&&absent(p,c)&&p.isKnown(),"actual original nested physical hazardous shatter and native identification");
            if(type.equals("LiquidFlame")){
                int live=0;for(int n=0;n<b.cur.length;n++)if(b.cur[n]>0){live++;check(b.cur[n]==2&&sourceAt(b,n,freeze)==(mixed?null:caster),
                        "actual native nested liquid flame source after opposing cold cancellation");}
                check(live>0,"native nested liquid flame surviving cells");
            }else check(b.cur[c]==1000&&sourceAt(b,c,freeze)==(mixed?null:caster),"native nested exact 1000 cloud source");
            System.out.println("PASS real nested "+type+" ground shatter from scheduled Fury cold source="+(mixed?"mixed":caster.getClass().getSimpleName())+" seat="+seat);
        }
        private static void purity(){
            Potion p=new PotionOfPurity();int c=nestedCell(p);drop(p,c);
            int far=-1;for(int n=0;n<cold.cur.length;n++)if(Dungeon.level.insideMap(n)&&Dungeon.level.passable[n]
                    &&Dungeon.level.distance(c,n)>6&&Actor.findChar(n)==null){far=n;break;}
            check(far>=0,"native distant independent cold fixture");
            Freezing.seedFromCast(far,4,party.heroes()[1-seat]);
            tick();
            check(cold.volume==3&&cold.cur[far]==3&&cold.provenOwnerAt(far)==party.heroes()[1-seat]
                    &&!cold.provenFuryPolicyAt(far)&&absent(p,c),"actual nested Purity clears old+queued native cold and policy, retains independent far source");
            for(int n=0;n<cold.cur.length;n++)if(n!=far)check(cold.cur[n]==0&&!cold.provenFuryPolicyAt(n),"no stale recursive native cold after Purity");
            System.out.println("PASS native nested Purity clears both input and queued provenance, exact independent cold remains");
        }
        private static Potion prepareInventory(Char target,String type)throws Exception{
            Potion p=TowerFuryBurnFreezeSmoke.bottle(type);p.quantity(2);
            if(target instanceof Hero){
                Hero h=(Hero)target;
                for(Item item:new java.util.ArrayList<Item>(h.belongings.backpack.items))
                    if(!item.unique&&(item instanceof Potion||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat))item.detachAll(h.belongings.backpack);
                check(p.collect(h.belongings.backpack),"actual nested physical inventory bottle");
            }else {
                check(target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief,"actual native carried item");
                p.quantity(1);((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief)target).item=p;
            }
            Buff.detach(target,Frost.class);Buff.detach(target,Chill.class);
            Buff.affect(target,Chill.class,Chill.DURATION-0.5f);
            return p;
        }
        private static void place(Char witness){
            Char occupant=Actor.findChar(center);
            if(occupant!=null&&occupant!=witness)occupant.pos=witness.pos;
            witness.pos=center;party.refreshVision();driver.journal().snapshot(0);driver.journal().snapshot(1);
        }
        private static void consent(boolean yes){
            for(int i=0;i<2;i++)check(party.inputs().submit(i,party.inputs().lastSequence(i)+1,party.inputs().epoch(),
                    yes?Kind.FRIENDLY_FIRE_ON:Kind.FRIENDLY_FIRE_OFF,-1,0),"actual live native friendly consent");
        }
        private static void inventory(boolean thief,boolean pvp)throws Exception{
            Char witness=pvp?party.heroes()[1-seat]:freeze;
            place(witness);Potion p=prepareInventory(witness,"ToxicGas");
            if(pvp){
                tick();
                check(witness.buff(Frost.class)==null&&p.quantity()==2&&Blob.volumeAt(center,ToxicGas.class)==0,
                        "default friendly cold no new freeze/private mutation");
                consent(true);Buff.affect(witness,Chill.class,Chill.DURATION);
            }
            tick();
            check(witness.buff(Frost.class)!=null&&witness.paralysed>0
                    &&(thief?((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief)witness).item==null:
                        ((Hero)witness).belongings.backpack.contains(p)&&p.quantity()==1),
                    "actual original periodic Chill cap and Frost attach freeze exactly one private/carried unit");
            ToxicGas gas=(ToxicGas)Dungeon.level.blobs.get(ToxicGas.class);
            check(gas!=null&&gas.cur[center]==1000&&gas.provenSourceAt(center,witness)==caster,
                    "actual recursive private toxic bottle native source");
            if(pvp){
                consent(false);Buff.detach(witness,Frost.class);Buff.affect(witness,Chill.class,Chill.DURATION);
                tick();check(p.quantity()==1&&witness.buff(Frost.class)==null,"live revoke blocks another private consumption");
            }
            System.out.println("PASS actual native periodic cold inventory shatter, source/control and consent seat="+seat+" thief="+thief);
        }
        private static void unsupported(boolean initial)throws Exception{
            Potion exotic=new com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShielding();
            if(initial){
                // Existing unknown physical candidate in initial actual
                // cold footprint; must stop original event before either effect.
                drop(exotic,center);
                TowerFuryBurnFreezeSmoke.cast(false,true);
                boolean refused=false;
                try{driver.advanceOne();}catch(IllegalStateException e){refused=e.getMessage().contains("Unadapted native Tower Fury Frost inventory");}
                check(refused&&freeze.buff(Frost.class)==null&&TowerFuryBurnFreezeSmoke.burn.buff(Burning.class)==null
                        &&TowerFuryBurnFreezeSmoke.held.quantity()==2&&!absent(exotic,center)
                        &&Blob.volumeAt(center,Freezing.class)==0,"initial actual unsupported bottle no physical or status mutation");
            }else {
                drop(exotic,center);ready();
                int[] before=cold.cur.clone();int volume=cold.volume;float due=cold.cooldown();int hp=freeze.HP;
                int count=TowerFuryBurnFreezeSmoke.held.quantity();Frost status=freeze.buff(Frost.class);
                boolean refused=false;
                try{driver.advanceOne();}catch(IllegalStateException e){refused=e.getMessage().contains("Unadapted native Tower Fury cold candidate");}
                check(refused&&java.util.Arrays.equals(before,cold.cur)&&cold.volume==volume&&freeze.HP==hp
                        &&!absent(exotic,center)&&TowerFuryBurnFreezeSmoke.held.quantity()==count
                        &&freeze.buff(Frost.class)==status&&cold.cooldown()<=due,"late actual unsupported cold actor preflight no resource/effect mutation");
            }
            System.out.println("PASS explicit actual unsupported native cold candidate before physical mutation initial="+initial+" seat="+seat);
        }
        private static void unsafeGeometry(){
            int c=nestedCell(new PotionOfHealing());
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap trap=
                    Dungeon.level.setTrap(new com.shatteredpixel.shatteredpixeldungeon.levels.traps.BurningTrap(),c);
            check(trap.active&&Dungeon.level.traps.get(c)==trap,"controlled actual newly introduced native trap");
            ready();int[] before=cold.cur.clone();int amount=cold.volume;boolean refused=false;
            try{driver.advanceOne();}catch(IllegalStateException e){refused=e.getMessage().contains("Unadapted native Tower Fury cold candidate");}
            check(refused&&trap.active&&Dungeon.level.traps.get(c)==trap&&cold.volume==amount
                    &&java.util.Arrays.equals(before,cold.cur),"late original hazardous geometry explicitly stops before actual cold mutation");
            System.out.println("PASS late native trap geometry rejected without changing actual cold or trap seat="+seat);
        }
        private static void solo(){
            TowerPotionCustodySmoke.init();Dungeon.branch=0;Dungeon.depth=1;
            com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=Dungeon.newLevel();Dungeon.installCoopInitialLevel(floor);
            check(CoopParty.active()==null,"actual original solo runtime");
            int c=-1;for(int n=0;n<floor.length();n++)if(floor.insideMap(n)&&floor.passable[n]&&Actor.findChar(n)==null&&floor.traps.get(n)==null){c=n;break;}
            check(c>=0,"actual native solo ground");
            Potion p=new PotionOfFrost();p.shatter(c);
            Freezing ice=(Freezing)floor.blobs.get(Freezing.class);
            check(ice!=null&&ice.cur[c]==10&&!ice.provenFuryPolicyAt(c)&&ice.provenSourceAt(c,null)==null,"solo original Frost seed without coop source/policy");
            check(ice.act()&&ice.cur[c]==9&&!ice.provenFuryPolicyAt(c),"solo original cold blob ticks and retains no new coop policy");
            System.out.println("PASS solo original Frost shatter and native cold evolve without cooperative marker");
        }
        public static long networkFixture(int first)throws Exception{
            prepare(first,false,false);
            return TowerFuryExtraSmoke.wireSeed("BurnAndFreeze",true);
        }
        private static void save(java.nio.file.Path path)throws Exception{
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,Dungeon.level);
            com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();
            b.put("game",Dungeon.coopGameBundle());b.put("peer",party.heroes()[1]);b.put("floor",Dungeon.level);b.put("party",party.checkpoint(visited));
            b.put("schedule",Actor.coopSchedule());b.put("driver",driver.checkpoint());b.put("rng",com.watabou.utils.Random.coopBaseState());
            b.put("center",center);b.put("caster",caster.id());b.put("freeze",freeze.id());b.put("cold",cold.id());b.put("time",Actor.absoluteTime());b.put("cells",cold.cur.clone());
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(b);}
        }
        private static void restore(java.nio.file.Path path,boolean nested)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle b=store.read();Dungeon.restoreCoopGameBundle(b.getBundle("game"));Hero other=(Hero)b.get("peer");other.enableIndependentQuickSlots();
                com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=(com.shatteredpixel.shatteredpixeldungeon.levels.Level)b.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,floor);
                Dungeon.installCoopRestoredLevel(floor,other);party=CoopParty.restoreCheckpoint(floor,Dungeon.hero,other,b.getBundle("party"),b.getBundle("schedule"),visited);
                com.watabou.utils.Random.restoreCoopBase(b.getLong("rng"));driver=new CoopFloorDriver(party,null,b.getBundle("driver"));
                caster=Actor.findCharById(b.getInt("caster"));freeze=Actor.findCharById(b.getInt("freeze"));center=b.getInt("center");
                cold=(Freezing)floor.blobs.get(Freezing.class);
                check(cold.id()==b.getInt("cold")&&Actor.absoluteTime()==b.getFloat("time")&&TowerFurySmoke.pending()==null
                        &&java.util.Arrays.equals(cold.cur,b.getIntArray("cells")),"fresh JVM exact original cold actor/deadline/cells");
                for(int c=0;c<cold.cur.length;c++)if(cold.cur[c]>0)
                    check(cold.provenFuryPolicyAt(c)&&cold.provenSourceAt(c,freeze)==caster,"fresh JVM actual strict source retained all cells");
                party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);TowerChaosSmoke.party=party;TowerChaosSmoke.driver=driver;
                if(nested){tick();System.out.println("PASS fresh JVM continues actual recursively queued native cold");}
                else {verifyInitial();nestedFrost();save(path.resolveSibling(path.getFileName().toString()+"-nested"));}
            }
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];seat=Integer.parseInt(args[1]);boolean mob=Boolean.parseBoolean(args[2]),thief=Boolean.parseBoolean(args[3]);String type=args[4];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fury-frost-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("solo"))solo();
                else if(mode.equals("read")||mode.equals("read-nested"))restore(Paths.get(args[5]),mode.equals("read-nested"));
                else{
                    prepare(seat,mob,thief);
                    if(mode.equals("unsafe-initial"))unsupported(true);
                    else{
                        resolve(mob,thief);
                        if(mode.equals("write"))save(Paths.get(args[5]));
                        else if(mode.equals("hazard"))nestedHazard(type,false);
                        else if(mode.equals("mixed"))nestedHazard(type,true);
                        else if(mode.equals("purity"))purity();
                        else if(mode.equals("inventory"))inventory(thief,false);
                        else if(mode.equals("pvp"))inventory(false,true);
                        else if(mode.equals("unsafe-late"))unsupported(false);
                        else if(mode.equals("unsafe-geometry"))unsafeGeometry();
                    }
                }
            }finally{if(party!=null)party.close();}
        }
    }

    /** Native Tower thief, ordinary original random selector, two genuine actors.
     * The fixture controls only stock, clear cells and RNG generation/accuracy;
     * the native mob scheduler, theft and recovery are real. Tower admission remains closed. */
    public static final class TowerChainShadowThiefSmoke {
        public static CoopParty party;
        public static CoopFloorDriver driver;
        public static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.ChainShadowThief thief;
        public static int image, peerImage, thiefId;
        private static Item victim, other;
        private static int seat;
        private static boolean stack;
        private static boolean free(int c){
            return TowerChaosSmoke.free(c)&&Dungeon.level.heaps.get(c)==null&&!Dungeon.level.solid[c];
        }
        private static boolean path(int from,int to){
            com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica line=
                    new com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica(from,to,
                            com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica.PROJECTILE);
            return line.collisionPos==to&&line.path.size()>=2&&!Dungeon.level.pit[line.path.get(1)];
        }
        private static void position(){
            int near=-1,far=-1,center=-1;
            outer:for(int c=0;c<Dungeon.level.length();c++)if(free(c))
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                    int a=c+2*off,b=c-2*off;
                    if(free(c+off)&&free(c-off)&&free(a)&&free(b)&&Dungeon.level.distance(c,a)==2
                            &&Dungeon.level.distance(c,b)==2&&path(c,a)&&path(c,b)){
                        center=c;near=a;far=b;break outer;
                    }
                }
            check(center>=0,"actual native legal clear chain geometry both heroes in range");
            party.heroes()[seat].pos=near;party.heroes()[1-seat].pos=far;thief.pos=center;
        }
        private static Item give(Hero h,boolean isStack,int n,String source){
            Item item=isStack?new PotionOfHealing():new Shortsword();
            item.quantity(n);item.identify(false);item.level(0);item.cursed=false;item.cursedKnown=true;
            com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();item.storeInBundle(b);
            b.put("generation_sources",new String[]{source});b.put("generation_source_first",new int[]{0});
            b.put("generation_source_quantity",new int[]{n});item.restoreFromBundle(b);
            check(item.collect(h.belongings.backpack)&&h.belongings.backpack.items.contains(item),"actual physical native top-level stock");
            h.quickSlots().setSlot(0,item);return item;
        }
        private static void strip(Hero h){
            for(int n=0;n<40;n++){
                boolean removed=false;
                for(Item x:new java.util.ArrayList<Item>(h.belongings.backpack.items))if(!x.unique&&x.level()<1){
                    x.detachAll(h.belongings.backpack);removed=true;
                }
                if(!removed)break;
            }
            for(Item x:h.belongings.backpack.items)check(x.unique||x.level()>=1,"only controlled eligible stock");
            h.quickSlots().reset();
        }
        private static boolean chainUsed(){
            com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();thief.storeInBundle(b);return b.getBoolean("chain_used");
        }
        public static void prepare(int s,boolean isStack)throws Exception{
            seat=s;stack=isStack;
            TowerChaosSmoke.generation(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.Event.FORESIGHT);
            party=TowerChaosSmoke.party;driver=TowerChaosSmoke.driver;
            for(int n=0;n<512;n++){
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m=
                        com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerMobRules.createNaturalSpawn();
                if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.ChainShadowThief){
                    thief=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.ChainShadowThief)m;break;
                }
            }
            check(thief!=null&&thief.state==thief.WANDERING&&!chainUsed(),"actual unmodified native random Tower spawn");
            Hero h=party.heroes()[seat],p=party.heroes()[1-seat];
            strip(h);strip(p);
            victim=give(h,stack,stack?3:1,"controlled-chain-target");
            // Same class but distinct source and independent quickslot. The
            // peer's different quantity also exposes whole-stack theft errors.
            other=give(p,stack,stack?5:1,"controlled-chain-peer");
            image=victim.image();peerImage=other.image();
            position();Dungeon.level.mobs.add(thief);Actor.add(thief);thief.postpone(1f);thiefId=thief.id();
            thief.aggro(h);party.refreshVision();driver.journal().snapshot(0);driver.journal().snapshot(1);
            check(thief.enemy()==h&&party.ownerOf(victim)==h&&party.ownerOf(other)==p&&thief.item==null,
                    "original exact selected enemy, distinct owner stock before chain");
        }
        private static void dueThief(){
            for(int n=0;n<1500&&driver.due()!=thief;n++)TowerChaosSmoke.step();
            check(driver.due()==thief,"native thief due in real actor schedule");
        }
        private static void range(Item item,String id,int quantity){
            TowerPotionCustodySmoke.ranges(item,id,0,quantity);
            check(item.quantity()==quantity,"exact native quantity");
        }
        private static void validateHeld(){
            Hero h=party.heroes()[seat],p=party.heroes()[1-seat];
            check(thief.item!=null&&thief.item==victim&&thief.state==thief.FLEEING&&chainUsed()
                    &&party.ownerOf(victim)==null&&!h.belongings.contains(victim)&&party.ownerOf(other)==p
                    &&p.quickSlots().getItem(0)==other,"native whole object held by thief, peer inventory/quickslot untouched");
            check(stack?h.quickSlots().getItem(0)==null:h.quickSlots().isPlaceholder(0)
                    &&h.quickSlots().getItem(0).getClass()==victim.getClass(),"native owner's stack clearing or non-stack placeholder");
            range(victim,"controlled-chain-target",stack?3:1);range(other,"controlled-chain-peer",stack?5:1);
        }
        private static void steal(){
            dueThief();float t=Actor.absoluteTime()+thief.cooldown();
            int a=party.heroes()[0].pos,b=party.heroes()[1].pos,from=thief.pos;
            long r=driver.journal().snapshot(0).revision;
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&Actor.absoluteTime()==t
                    &&Math.abs(thief.cooldown()-1f)<.001f&&thief.pos==from
                    &&party.heroes()[0].pos==a&&party.heroes()[1].pos==b,"actual one-tick native chain, not teleport or hero action");
            validateHeld();
            int seen=0;
            for(int s=0;s<2;s++){
                CoopWorldJournal.Frame f=driver.journal().snapshot(s);
                check(f.revision>r&&f.event.actorId==thief.id()&&f.event.type==CoopWorldJournal.EventType.WORLD,
                        "both users see same original native chain actor boundary");
                boolean own=false;
                for(CoopWorldJournal.InventoryItem row:f.inventory)if(row.image==image&&row.quickSlot==0)own=true;
                if(own)seen|=1<<s;
            }
            check(seen==1<<(1-seat),"private inventory projection removes victim only");
            System.out.println("PASS actual one-turn native whole "+(stack?"stack":"object")+" chain, seat="+seat+", both visible, peer private slot unchanged");
        }
        private static void recover(){
            Hero h=party.heroes()[seat],p=party.heroes()[1-seat];int cell=thief.pos;
            thief.HP=1;thief.damage(1000,h,DamageTag.PHYSICAL,DamageTag.NO_ARMOR);
            check(!thief.isAlive()&&thief.item==null&&!Dungeon.level.mobs.contains(thief),"real native death clears carried item exactly once");
            Heap heap=Dungeon.level.heaps.get(cell);
            check(heap!=null&&heap.items.contains(victim),"native carried same physical object dropped on original tile");
            h.pos=cell;party.refreshVision();driver.journal().snapshot(0);driver.journal().snapshot(1);
            TowerChaosSmoke.due(seat);
            int handle=party.itemAccess().groundHandle(victim,cell);
            check(!party.canUtility(p,Kind.PICKUP_ITEM,handle,0),"actual distant peer cannot pick up");
            if(stack){
                check(party.canUtility(h,Kind.PICKUP_ITEM,handle,0),"real admitted Tower healing custody permission");
                check(party.inputs().submit(seat,party.inputs().lastSequence(seat)+1,party.inputs().epoch(),Kind.PICKUP_ITEM,handle,0)
                        &&driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"real authenticated world pickup");
            }else{
                // The full ordinary Tower branch gate still rejects gear.
                // Test the exact lower native physical pickup implementation
                // at its real owner boundary, not a production authorization.
                check(!party.canUtility(h,Kind.PICKUP_ITEM,handle,0)
                        &&party.itemAccess().pickupCandidate(h,Dungeon.level,handle)==victim,"closed public gear gate preserved; valid native heap");
                Actor.enterCoopBoundary(h);long count=h.actionSpendCount();
                check(party.itemAccess().pickup(h,Dungeon.level,victim)&&h.actionSpendCount()==count+1,"actual native pickup codec and time (diagnostic only)");
            }
            check(party.ownerOf(victim)==h&&p.quickSlots().getItem(0)==other&&party.ownerOf(other)==p
                    &&(stack?h.quickSlots().getItem(0)==null:h.quickSlots().getItem(0)==victim),"native actual recovery and correct original quickslot");
            range(victim,"controlled-chain-target",stack?3:1);range(other,"controlled-chain-peer",stack?5:1);
            System.out.println("PASS native combat drops exact stolen object and actual pickup restores original owner, seat="+seat);
        }
        private static void save(java.nio.file.Path root)throws Exception{
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();
            visited.put(Dungeon.depth,Dungeon.level);com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();
            b.put("game",Dungeon.coopGameBundle());b.put("peer",party.heroes()[1]);b.put("floor",Dungeon.level);
            b.put("party",party.checkpoint(visited));b.put("schedule",Actor.coopSchedule());b.put("driver",driver.checkpoint());
            b.put("rng",com.watabou.utils.Random.coopBaseState());b.put("thief",thief.id());b.put("now",Actor.absoluteTime());b.put("due",thief.cooldown());
            // Invoke the exact production owner-slot codec, never pretend the
            // currently closed Tower branch is admitted by GeneratedRun.
            java.lang.reflect.Method slots=CoopGeneratedRun.class.getDeclaredMethod("slots",Hero.class);slots.setAccessible(true);
            for(int s=0;s<2;s++)b.put("qs"+s,(com.watabou.utils.Bundle)slots.invoke(null,party.heroes()[s]));
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(root)){store.write(b);}
        }
        private static void restore(java.nio.file.Path root)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(root)){
                com.watabou.utils.Bundle b=store.read();Dungeon.restoreCoopGameBundle(b.getBundle("game"));
                Hero peer=(Hero)b.get("peer");peer.enableIndependentQuickSlots();
                TowerChaosSmoke.tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel)b.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();
                visited.put(Dungeon.depth,TowerChaosSmoke.tower);Dungeon.installCoopRestoredLevel(TowerChaosSmoke.tower,peer);
                party=TowerChaosSmoke.party=CoopParty.restoreCheckpoint(TowerChaosSmoke.tower,Dungeon.hero,peer,b.getBundle("party"),b.getBundle("schedule"),visited);
                com.watabou.utils.Random.restoreCoopBase(b.getLong("rng"));driver=TowerChaosSmoke.driver=new CoopFloorDriver(party,null,b.getBundle("driver"));
                party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);
                java.lang.reflect.Method slots=CoopGeneratedRun.class.getDeclaredMethod("restoreSlots",Hero.class,com.watabou.utils.Bundle.class);slots.setAccessible(true);
                for(int s=0;s<2;s++)slots.invoke(null,party.heroes()[s],b.getBundle("qs"+s));
                thief=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.ChainShadowThief)Actor.findById(b.getInt("thief"));
                check(thief!=null&&Actor.absoluteTime()==b.getFloat("now")&&thief.cooldown()==b.getFloat("due"),"actual restored original thief identity and deadline");
                victim=thief.item;other=party.heroes()[1-seat].quickSlots().getItem(0);
                validateHeld();System.out.println("PASS fresh JVM held original generation units, chain flag and owner slot, seat="+seat);
            }
        }
        static void warProtect(CoopParty p,WarBattleController battle){
            party=TowerChaosSmoke.party=p;driver=TowerChaosSmoke.driver=new CoopFloorDriver(p);
            TowerChaosSmoke.tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel)Dungeon.level;
            Item[] stock=new Item[2];
            for(int s=0;s<2;s++){
                Hero h=p.heroes()[s];strip(h);stock[s]=give(h,false,1,"controlled-chain-war-"+s);
            }
            for(int s=0;s<2;s++){
                Hero h=p.heroes()[s];int cell=-1;
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8)if(free(h.pos+off)&&path(h.pos+off,h.pos)){cell=h.pos+off;break;}
                check(cell>=0&&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(h)==battle,
                        "real original protected seat can be geometrically reached");
                thief=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.ChainShadowThief();
                thief.pos=cell;thief.state=thief.WANDERING;Dungeon.level.mobs.add(thief);Actor.add(thief);
                thief.aggro(h);p.refreshVision();dueThief();
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&thief.item==null&&!chainUsed(),"actual native scheduled thief cannot steal from War protection");
                for(int i=0;i<2;i++){
                    Hero protectedSeat=p.heroes()[i];
                    check(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(protectedSeat)==battle
                            &&p.ownerOf(stock[i])==protectedSeat&&protectedSeat.quickSlots().getItem(0)==stock[i],
                            "real unchanged private stock and original War lease both commanders");
                }
                thief.destroyWithoutRewards();
                System.out.println("PASS actual original War preparation protects seat="+s+" from native chain");
            }
        }
        private static void solo() {
            Hero h=party.heroes()[0],peer=party.heroes()[1];party.close();Actor.remove(peer);
            check(CoopParty.active()==null&&Dungeon.hero==h&&h.quickSlots()==Dungeon.quickslot,"native solo original global slot state");
            int from=thief.pos;thief.aggro(h);
            check(((Actor)thief).act()&&thief.item==victim&&chainUsed()&&thief.state==thief.FLEEING&&thief.pos==from
                    &&!h.belongings.contains(victim)&&Dungeon.quickslot.isPlaceholder(0),"native actual original solo chain and placeholder");
            range(victim,"controlled-chain-target",1);System.out.println("PASS original solo native chain and global quickslot behavior");
        }
        private static void melee(){
            Hero h=party.heroes()[seat],p=party.heroes()[1-seat];
            int neighbor=-1,distant=-1;
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8)if(free(thief.pos+off)){neighbor=thief.pos+off;break;}
            for(int c=0;c<Dungeon.level.length();c++)if(free(c)&&Dungeon.level.distance(thief.pos,c)>8){distant=c;break;}
            check(neighbor>=0&&distant>=0,"actual original legal fixture positions");
            // A levitating adjacent target on a pit is melee-reachable but
            // the native chain refuses its first pit cell. Keep the thief's
            // actual chainUsed flag false; no synthetic state or attack hook.
            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(neighbor,
                    com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.CHASM);
            Buff.affect(h,Levitation.class,20f);h.pos=neighbor;p.pos=distant;
            check(h.flying&&Dungeon.level.pit[neighbor]&&Dungeon.level.adjacent(thief.pos,h.pos),"actual native pit restriction and flight");
            for(Item i:new java.util.ArrayList<Item>(h.belongings.backpack.items))
                if(i!=victim)i.detachAll(h.belongings.backpack);
            check(h.belongings.backpack.items.size()==1&&h.belongings.backpack.items.get(0)==victim,"controlled unambiguous native melee candidate; never override random selector");
            party.refreshVision();thief.aggro(h);
            for(int n=0;n<12&&thief.item==null;n++){
                dueThief();
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&thief.isAlive()&&!party.incapacitated(h)
                        &&!chainUsed(),"actual original scheduled adjacent melee rather than chain");
            }
            check(thief.item==victim&&thief.state==thief.FLEEING&&party.ownerOf(victim)==null&&party.ownerOf(other)==p
                    &&p.quickSlots().getItem(0)==other&&(stack?h.quickSlots().getItem(0)==null:h.quickSlots().isPlaceholder(0)),
                    "actual native successful melee takes full physical item and only victim slot");
            range(victim,"controlled-chain-target",stack?3:1);range(other,"controlled-chain-peer",stack?5:1);
            System.out.println("PASS native real scheduled melee theft with original pit-chain exclusion, seat="+seat+" stack="+stack);
        }
        private static void unavailable(boolean downed){
            Hero h=party.heroes()[seat],p=party.heroes()[1-seat];
            if(downed){
                int distant=-1;for(int c=0;c<Dungeon.level.length();c++)if(free(c)&&Dungeon.level.distance(thief.pos,c)>8){distant=c;break;}
                check(distant>=0,"actual distant other hero");p.pos=distant;party.defeat(h);
                check(party.incapacitated(h),"actual downed party member");
            }else{
                // The actual native chosen hero has no stealable item, while
                // the nearby peer does. Never reselect from secret inventory.
                victim.detachAll(h.belongings.backpack);
            }
            party.refreshVision();dueThief();
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&thief.item==null&&!chainUsed()
                    &&party.ownerOf(other)==p&&p.quickSlots().getItem(0)==other,"native chain cannot retarget because of hidden stock or incapacitation");
            if(downed)check(party.ownerOf(victim)==h,"downed physical stock untouched");
            System.out.println("PASS native "+(downed?"downed protection":"no private inventory-based retarget")+" seat="+seat);
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];seat=Integer.parseInt(args[1]);stack=Boolean.parseBoolean(args[2]);java.nio.file.Path root=Paths.get(args[3]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-chain-smoke-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("read")){restore(root);recover();}
                else{
                    prepare(seat,stack);
                    if(mode.equals("downed")||mode.equals("empty"))unavailable(mode.equals("downed"));
                    else if(mode.equals("melee"))melee();
                    else if(mode.equals("solo"))solo();
                    else {steal();if(mode.equals("write"))save(root);else recover();}
                }
            }finally{if(party!=null)party.close();Actor.clear();Dungeon.hero=null;Dungeon.level=null;}
        }
    }


    /** Actual original Tower fist actor and shared movement/clock boundary.
     * Positions, HP and optional Roots are controlled diagnostic fixtures;
     * the production mob attack, normal RNG, knockback and time are native. */
    public static final class TowerMechanicalFistSmoke {
        public static CoopParty party;
        public static CoopFloorDriver driver;
        public static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.MechanicalFist fist;
        public static int seat, original, landing, peerCell, actor;
        private static boolean dark;
        private static boolean free(int c){
            return TowerChaosSmoke.free(c)&&!Dungeon.level.solid[c]&&Dungeon.level.plants.get(c)==null
                    &&Dungeon.level.heaps.get(c)==null&&Dungeon.level.getTransition(c)==null;
        }
        public static void prepare(int s,boolean rare,boolean distant)throws Exception{
            seat=s;dark=rare;
            TowerChaosSmoke.generation(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.Event.FORESIGHT);
            party=TowerChaosSmoke.party;driver=TowerChaosSmoke.driver;Hero h=party.heroes()[seat],p=party.heroes()[1-seat];
            for(int n=0;n<2048;n++){
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m=com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerMobRules.createNaturalSpawn();
                if(m.getClass()==(rare?com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.DarkMechanicalFist.class:
                        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.MechanicalFist.class)){
                    fist=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.MechanicalFist)m;break;
                }
            }
            check(fist!=null,"actual native natural spawn class");
            int from=-1,target=-1,to=-1,other=-1;
            outer:for(int c=0;c<Dungeon.level.length();c++)if(free(c)&&Dungeon.level.openSpace[c]){
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                    if(!free(c+off)||!free(c+2*off)||!free(c+3*off)||!free(c+4*off)||Dungeon.level.distance(c,c+4*off)!=4)continue;
                    for(int side:com.watabou.utils.PathFinder.NEIGHBOURS8){
                        int q=c+side;if(side==off||!free(q)||q==c+2*off||q==c+3*off||q==c+4*off)continue;
                        from=c;target=c+(distant?3:1)*off;to=c+4*off;other=q;break outer;
                    }
                }
            }
            check(from>=0,"actual legal original clear three-cell knockback corridor");
            original=target;landing=to;peerCell=other;
            h.pos=original;p.pos=peerCell;fist.pos=from;
            Dungeon.level.mobs.add(fist);Actor.add(fist);fist.postpone(1f);actor=fist.id();fist.aggro(h);
            party.refreshVision();driver.journal().snapshot(0);driver.journal().snapshot(1);
            check(fist.enemy()==h,"actual hostile target");
        }
        private static void ownDue(){
            for(int n=0;n<1200&&driver.due()!=fist;n++)TowerChaosSmoke.step();
            check(driver.due()==fist,"real due original fist");
        }
        private static void nextOwner(){
            TowerChaosSmoke.due(seat);
            Hero h=party.heroes()[seat];long before=h.actionSpendCount();float deadline=Actor.absoluteTime()+h.cooldown();
            check(party.inputs().submit(seat,party.inputs().lastSequence(seat)+1,party.inputs().epoch(),Kind.WAIT,-1)
                    &&driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&h.actionSpendCount()==before+1
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-deadline-1f)<.001f,"actual owner can continue at correct next time after displacement");
        }
        private static void retireAfterTest(){fist.destroyWithoutRewards();party.refreshVision();}
        private static void knock(boolean rooted){
            Hero h=party.heroes()[seat],p=party.heroes()[1-seat];
            if(rooted)Buff.affect(h,Roots.class,20f);
            int runs=0;
            for(;runs<12;runs++){
                ownDue();
                h.curAction=new HeroAction.Move(landing);h.resting=true;h.damageInterrupt=false;
                p.curAction=new HeroAction.Move(p.pos);p.resting=true;p.damageInterrupt=false;
                float time=Actor.absoluteTime()+fist.cooldown();
                long epoch=party.inputs().epoch();
                long hSpend=h.actionSpendCount(),pSpend=p.actionSpendCount();int hp=h.HP,php=p.HP;
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&Math.abs(Actor.absoluteTime()-time)<.001f,
                        "actual one original mob actor boundary");
                if(h.pos!=original||rooted&&h.curAction==null){
                    check(h.pos==(rooted?original:landing)&&p.pos==peerCell&&p.HP==php&&h.curAction==null&&!h.resting
                            &&p.curAction!=null&&p.resting&&h.actionSpendCount()==hSpend&&p.actionSpendCount()==pSpend
                            &&h.HP<=hp&&h.buff(Paralysis.class)==null
                            &&Math.abs(fist.cooldown()-1f)<.001f,"native exact displacement and interrupted actual target only, no added collision paralysis/time");
                    if(!rooted)check(party.inputs().epoch()!=epoch,"forced native movement invalidates previous inputs");
                    for(int s=0;s<2;s++){
                        CoopWorldJournal.Frame f=driver.journal().snapshot(s);
                        check(f.player(seat).cell==h.pos&&f.player(1-seat).cell==p.pos&&f.event.actorId==fist.id(),
                                "both independent views see exact original world-effect placement");
                    }
                    if(dark)check(h.buff(Blindness.class)!=null&&Math.abs(h.buff(Blindness.class).cooldown()-3f)<.001f
                            &&p.buff(Blindness.class)==null,"actual original dark melee three-turn blindness on target");
                    break;
                }
            }
            check(runs<12,"real actual melee must eventually land");
            retireAfterTest();nextOwner();System.out.println("PASS native "+(dark?"Dark":"Mechanical")+" fist real three-cell/blocked push and actual target interrupt/next turn seat="+seat+" rooted="+rooted);
        }
        private static void laser(boolean downed){
            Hero h=party.heroes()[seat],p=party.heroes()[1-seat];
            // The target is three cells away, and the other is geometrically
            // visible. Native laser has no extra action time and prioritizes
            // the admitted target, independently of the visual sprite.
            if(downed)party.defeat(h);party.refreshVision();ownDue();
            int hp=h.HP,php=p.HP;float time=Actor.absoluteTime()+fist.cooldown();
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&Actor.absoluteTime()==time,
                    "actual native dark laser and base actor action");
            if(downed)check(party.incapacitated(h)&&h.HP==hp&&h.pos==original&&h.buff(Blindness.class)==null&&p.HP<php,
                    "native laser skips downed target, not its HP or control; legitimate other target hurt");
            else check(h.HP<hp&&p.HP==php&&h.pos==original&&h.buff(Blindness.class)==null,
                    "actual three-cell ranged laser damages only chosen seat and has no melee blindness");
            System.out.println("PASS actual dark mini laser owner/visibility/downed admission seat="+seat+" downed="+downed);
        }
        static void warProtect(CoopParty p,WarBattleController battle){
            party=TowerChaosSmoke.party=p;driver=TowerChaosSmoke.driver=new CoopFloorDriver(p);
            TowerChaosSmoke.tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel)Dungeon.level;
            for(int s=0;s<2;s++)for(boolean rare:new boolean[]{false,true}){
                Hero h=p.heroes()[s];int pos=-1;
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8)if(free(h.pos+off)){pos=h.pos+off;break;}
                check(pos>=0,"real geometrically adjacent War commander challenge");
                int[] hp={p.heroes()[0].HP,p.heroes()[1].HP},cells={p.heroes()[0].pos,p.heroes()[1].pos};
                fist=rare?new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.DarkMechanicalFist()
                        :new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.MechanicalFist();
                fist.pos=pos;Dungeon.level.mobs.add(fist);Actor.add(fist);fist.state=fist.WANDERING;
                fist.aggro(h);p.refreshVision();ownDue();
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native protected world actor");
                for(int i=0;i<2;i++){
                    Hero commander=p.heroes()[i];
                    check(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(commander)==battle
                            &&commander.HP==hp[i]&&commander.pos==cells[i]&&commander.buff(Blindness.class)==null,
                            "actual original command lease blocks shove, damage, laser, blindness");
                }
                fist.destroyWithoutRewards();
            }
            System.out.println("PASS original actual War preparation protects both commanders from ordinary/dark native fist");
        }
        private static void friendly(){
            Hero target=party.heroes()[seat],owner=party.heroes()[1-seat];
            int distant=-1;
            for(int c=0;c<Dungeon.level.length();c++)if(free(c)&&Dungeon.level.distance(fist.pos,c)>8){distant=c;break;}
            check(distant>=0,"real owner outside native laser targeting geometry");owner.pos=distant;
            check(AllyBuff.affectAndLoot(fist,owner,Corruption.class)
                    &&CoopParty.summonOwner(fist)==owner&&fist.alignment==Char.Alignment.ALLY,
                    "actual original corruption, known personal source");
            Buff.affect(fist,Amok.class,20f);Buff.affect(fist,Bless.class,20f);party.refreshVision();
            for(int n=0;n<3;n++){
                fist.aggro(target);ownDue();target.curAction=new HeroAction.Move(landing);target.resting=true;target.damageInterrupt=false;
                int hp=target.HP;long epoch=party.inputs().epoch();
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&target.HP==hp&&target.pos==original
                        &&target.buff(Blindness.class)==null&&target.curAction!=null&&target.resting
                        &&!party.friendlyFire(),"default FF rejects actual owned original secondary effects");
            }
            for(int i=0;i<2;i++)check(party.inputs().submit(i,party.inputs().lastSequence(i)+1,party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1),"actual two-seat explicit consent");
            check(party.friendlyFire(),"actual original room consent");
            boolean success=false;
            for(int n=0;n<5;n++){
                fist.aggro(target);ownDue();int hp=target.HP;
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual consensual original native actor");
                if(target.pos==landing){
                    check(target.HP<hp&&(!dark||target.buff(Blindness.class)!=null)&&owner.pos==distant,
                            "actual native consensual physical+secondary effects on correct target");success=true;break;
                }
            }
            check(success,"actual consent enables original push");
            // Put the actual target back into the same controlled legal test
            // cell, clear prior effects, then test immediate authenticated revoke.
            target.pos=original;Buff.detach(target,Blindness.class);party.refreshVision();
            check(party.inputs().submit(seat,party.inputs().lastSequence(seat)+1,party.inputs().epoch(),Kind.FRIENDLY_FIRE_OFF,-1)
                    &&!party.friendlyFire(),"actual immediate revoke");
            fist.aggro(target);ownDue();int hp=target.HP;
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&target.HP==hp&&target.pos==original
                    &&target.buff(Blindness.class)==null,"revoked native laser/melee effects blocked, original target remains");
            System.out.println("PASS actual known owner native corruption friendly consent/revoke, seat="+seat+" dark="+dark);
        }
        private static void solo(){
            Hero primary=party.heroes()[0],peer=party.heroes()[1];party.close();Actor.remove(peer);
            check(CoopParty.active()==null&&Dungeon.hero==primary,"actual single-player ownership");
            primary.damageInterrupt=false;primary.curAction=new HeroAction.Move(landing);primary.resting=true;
            // Solo Pushing expects a camera. Provide the genuine native
            // camera object for the headless scheduling check, not a fake
            // implementation of its animation or authority.
            com.watabou.noosa.Camera oldCamera=com.watabou.noosa.Camera.main;
            com.watabou.noosa.Camera.main=new com.watabou.noosa.Camera(0,0,320,240,1f);
            try{for(int n=0;n<12&&primary.curAction!=null;n++){fist.aggro(primary);((Actor)fist).act();}}
            finally{com.watabou.noosa.Camera.main=oldCamera;}
            check(primary.curAction==null&&!primary.resting&&primary.pos==original,
                    "original solo interrupt occurs immediately while graphical Pushing is queued");
            boolean actualPush=false;for(Actor a:Actor.all())
                if(a instanceof com.shatteredpixel.shatteredpixeldungeon.effects.Pushing)actualPush=true;
            check(actualPush,"solo retains actual original asynchronous Pushing actor, not coop immediate placement");
            System.out.println("PASS original solo native queued Pushing and interrupt (headless scheduling)");
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];int first=Integer.parseInt(args[1]);boolean rare=Boolean.parseBoolean(args[2]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-mechanical-smoke-"),"0.3.2fix1",1006);
            try{
                boolean ranged=mode.equals("laser")||mode.equals("downed");
                prepare(first,rare,ranged);
                if(ranged)laser(mode.equals("downed"));else if(mode.equals("friendly"))friendly();
                else if(mode.equals("solo"))solo();else knock(mode.equals("rooted"));
            }finally{if(party!=null)party.close();Actor.clear();Dungeon.hero=null;Dungeon.level=null;}
        }
    }


    /** Native initial sight and actual hostile equipment source. Diagnostic
     * scope is plain weapons/armor/rings; full copied enchantment admission
     * and the Tower branch stay explicitly closed. */
    public static final class TowerPrismaticSourceSmoke {
        public static CoopParty party;
        public static CoopFloorDriver driver;
        public static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.AlienatedPrismaticGuard guard;
        public static int actor, seat, origin, enemyCell;
        private static boolean rare;
        private static boolean free(int c){
            return TowerChaosSmoke.free(c)&&Dungeon.level.heaps.get(c)==null&&!Dungeon.level.solid[c];
        }
        private static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.HeroEquipmentReplica copied(
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.HeroReplicaMob mob)throws Exception{
            java.lang.reflect.Field field=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.HeroReplicaMob.class.getDeclaredField("replica");
            field.setAccessible(true);return (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.HeroEquipmentReplica)field.get(mob);
        }
        private static void gear(Hero h,int s){
            h.belongings.weapon=s==0?new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gloves():
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword();
            h.belongings.weapon.level(2+s*4);h.belongings.weapon.identify(false);
            h.belongings.armor=s==0?new LeatherArmor():new com.shatteredpixel.shatteredpixeldungeon.items.armor.PlateArmor();
            h.belongings.armor.level(1+s*3);h.belongings.armor.identify(false);
            com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring ring=s==0?
                    new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste():
                    new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror();
            ring.level(3+s);ring.identify(false);ring.cursed=false;h.belongings.ring=ring;ring.activate(h);
            h.STR=15+s*5;h.quickSlots().reset();h.quickSlots().setSlot(0,h.belongings.weapon);
        }
        public static CoopParty networkParty(){return party;}
        public static int networkActor(){return actor;}
        public static int networkOrigin(){return origin;}
        public static void prepare(int first,boolean black)throws Exception{
            prepare(first,black,false);
        }
        private static void prepare(int first,boolean black,boolean mixed)throws Exception{
            seat=first;rare=black;
            TowerChaosSmoke.generation(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.Event.FORESIGHT,
                    HeroClass.WARRIOR,mixed?HeroClass.MAGE:HeroClass.WARRIOR);
            party=TowerChaosSmoke.party;driver=TowerChaosSmoke.driver;
            for(int s=0;s<2;s++){
                Hero h=party.heroes()[s];
                // Real mixed Mage fixture: preserve his equipped staff and its native
                // charging actor in normal custody before replacing test gear.
                if(mixed&&h.belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff)
                    check(h.belongings.weapon.doUnequip(h,true,false),"native starter staff remains physically owned with charger");
                gear(h,s);
            }
            for(int n=0;n<4096;n++){
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob=com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerMobRules.createNaturalSpawn();
                if(mob.getClass()==(black?com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.MyriadBlackShadow.class:
                        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.AlienatedPrismaticGuard.class)){
                    guard=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.AlienatedPrismaticGuard)mob;break;
                }
            }
            check(guard!=null,"actual native natural guard variant");
            int c0=-1,c1=-1,far=-1;
            outer:for(int c=0;c<Dungeon.level.length();c++)if(free(c)){
                int count=0;for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8)if(free(c+off))count++;
                if(count<3)continue;
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8)
                    if(free(c+off)&&free(c+2*off)&&Dungeon.level.distance(c,c+2*off)==2){
                        c0=c;c1=c+2*off;break outer;
                    }
            }
            check(c0>=0,"actual original clear sight/spawn geometry");
            for(int c=0;c<Dungeon.level.length();c++)if(free(c)&&Dungeon.level.distance(c,c0)>12){far=c;break;}
            check(far>=0,"actual distant unseen other Hero");
            origin=c0;enemyCell=c1;guard.pos=c0;party.heroes()[seat].pos=c1;party.heroes()[1-seat].pos=far;
            Dungeon.level.mobs.add(guard);Actor.add(guard);guard.postpone(1f);actor=guard.id();
            guard.aggro(party.heroes()[seat]);party.refreshVision();driver.journal().snapshot(0);driver.journal().snapshot(1);
            check(guard.observedHero()==null,"native monster has not observed any hero yet");
        }
        public static void appearanceFixture(int first,boolean black,boolean bothVisible)throws Exception{
            prepare(first,black,true);
            check(party.heroes()[0].heroClass==HeroClass.WARRIOR&&party.heroes()[1].heroClass==HeroClass.MAGE,
                    "actual independently selected original starting classes");
            if(bothVisible){
                Hero peer=party.heroes()[1-seat];int near=-1;
                // Both actual personal fields see the guard, but the designated
                // target starts strictly closer (the original attack may retarget).
                for(int c=0;c<Dungeon.level.length();c++)if(free(c)&&Dungeon.level.distance(c,guard.pos)==3){
                    peer.pos=c;party.refreshVision();
                    if(peer.fieldOfView[guard.pos]){near=c;break;}
                }
                check(near>=0,"second legal visible but more distant seat");
                peer.pos=near;
                party.refreshVision();driver.journal().snapshot(0);driver.journal().snapshot(1);
            }
            assertAppearance(guard,null,-1);
        }
        private static void assertAppearance(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.HeroReplicaMob mob,
                                             HeroClass cl,int tier){
            check(mob.coopAppearanceClass()==cl&&mob.coopAppearanceTier()==tier,
                    "committed public silhouette class/tier");
            for(int s=0;s<2;s++){
                CoopWorldJournal.Entity found=null;
                for(CoopWorldJournal.Entity e:driver.journal().snapshot(s).entities){
                    if(e.id==mob.id())found=e;
                    if(e.slot>=0)check(e.replicaAppearanceClass==null&&e.replicaAppearanceTier==-1,
                            "ordinary Hero never gets a replica projection");
                }
                check(found!=null&&java.util.Objects.equals(found.replicaAppearanceClass,cl==null?null:cl.name())
                        &&found.replicaAppearanceTier==tier&&found.summonOwnerSlot==-1&&found.slot==-1,
                        "both public world frames exact native observed silhouette, not ownership");
            }
        }
        private static void due(){
            for(int n=0;n<2000&&driver.due()!=guard;n++)TowerChaosSmoke.step();
            check(driver.due()==guard,"real original guard due");
        }
        private static com.watabou.utils.Bundle state(){
            com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();guard.storeInBundle(b);return b;
        }
        private static void validate(int selected)throws Exception{
            Hero h=party.heroes()[selected],p=party.heroes()[1-selected];guard.attackDelay();
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.HeroEquipmentReplica r=copied(guard);
            check(guard.observedHero()==h&&r.weapon()!=null&&r.weapon()!=h.belongings.weapon&&r.weapon()!=p.belongings.weapon
                    &&r.armor()!=null&&r.armor()!=h.belongings.armor&&r.armor()!=p.belongings.armor
                    &&r.weapon().getClass()==h.belongings.weapon.getClass()&&r.armor().getClass()==h.belongings.armor.getClass()
                    &&party.ownerOf(r.weapon())==null&&party.ownerOf(r.armor())==null
                    &&party.ownerOf(h.belongings.weapon)==h&&party.ownerOf(h.belongings.armor)==h,
                    "real observed owner's native gear type copied into nonphysical execution view");
            check(r.weapon().level()==h.belongings.weapon.level()&&r.armor().level()==h.belongings.armor.level()
                    &&r.strength()==h.STR+com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring.getBonus(h,com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfMight.Might.class)&&h.quickSlots().getItem(0)==h.belongings.weapon
                    &&p.quickSlots().getItem(0)==p.belongings.weapon,"actual own levels/strength and both physical slots unchanged");
            check(r.ringBonus(com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste.Haste.class,true)
                    ==com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring.getBuffedBonus(h,com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste.Haste.class)
                    &&r.ringBonus(com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror.Furor.class,true)
                    ==com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring.getBuffedBonus(h,com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror.Furor.class),
                    "actual personal native copied ring bonuses independent of host seat");
        }
        private static void first(boolean isolateChild)throws Exception{
            due();int before=Dungeon.level.mobs.size();float t=Actor.absoluteTime()+guard.cooldown();
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&Actor.absoluteTime()==t,"actual native first sight actor");
            validate(seat);
            com.watabou.utils.Bundle s=state();
            check(s.getBoolean("hero_seen")&&!s.getBoolean("first_split_pending")&&s.getInt("split_charge")==0
                    &&Dungeon.level.mobs.size()==before+1,"actual original immediate first split occurs on observed hero, not host only");
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob child=null;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:Dungeon.level.mobs)if(m!=guard){check(child==null,"one actual split child");child=m;}
            check(child!=null&&child.HP==1&&child.HT==1&&child.EXP==0&&Actor.findById(child.id())==child,
                    "actual one-HP original offspring, registered actor");
            if(rare)check(child.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MyriadEcho.class)!=null,
                    "actual unfiltered native Myriad echo selection");
            else check(child instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.TwistedMirror,
                    "actual native twisted mirror");
            if(isolateChild)child.postpone(100f); // isolate only unrelated offspring AI for parent's timer check.
            party.refreshVision();
            for(int i=0;i<2;i++)driver.journal().snapshot(i);
            System.out.println("PASS original first sight, native isolated gear source seat="+seat+" variant="+rare+" offspring="+child.getClass().getSimpleName());
        }
        private static void timer()throws Exception{
            // Keep the parent in a legal existing cell and suppress unrelated
            // movement, not its original split state or actor timers.
            guard.state=guard.PASSIVE;
            int before=Dungeon.level.mobs.size();
            for(int n=1;n<=5;n++){
                due();check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native split charge turn");
                com.watabou.utils.Bundle b=state();
                if(n<5)check(b.getInt("split_charge")==n&&Dungeon.level.mobs.size()==before,"original exact five-turn interval");
                else check(b.getInt("split_charge")==0&&Dungeon.level.mobs.size()==before+1,"native next actual five-turn split");
            }
            validate(seat);System.out.println("PASS actual five original scheduled guard turns, source retained, original second split");
        }
        private static void attackCopy(boolean child)throws Exception{
            Hero h=party.heroes()[seat],p=party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.HeroReplicaMob source=guard;
            if(child){
                check(!rare,"normal twisted mirror mode");
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:Dungeon.level.mobs)
                    if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.TwistedMirror){
                        source=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.TwistedMirror)m;break;
                    }
                check(source!=guard,"actual naturally split native mirror");
                guard.postpone(120f);
            }
            int near=-1;
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8)if(free(source.pos+off)){near=source.pos+off;break;}
            check(near>=0,"actual native melee geometry");
            h.pos=near;source.aggro(h);party.refreshVision();
            long qsBefore=h.actionSpendCount();int max=0;
            for(int n=0;n<8;n++){
                for(int j=0;j<2000&&driver.due()!=source;j++)TowerChaosSmoke.step();
                check(driver.due()==source,"actual native copied attacker due");
                qsBefore=h.actionSpendCount();
                int hp=h.HP,php=p.HP;
                float time=Actor.absoluteTime()+source.cooldown();
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&Actor.absoluteTime()==time,
                        "actual native copied attack actor commit");
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.HeroEquipmentReplica r=copied(source);
                check(source.observedHero()==h&&r.weapon()!=null&&r.weapon()!=h.belongings.weapon
                        &&r.weapon().getClass()==h.belongings.weapon.getClass()
                        &&party.ownerOf(r.weapon())==null&&h.quickSlots().getItem(0)==h.belongings.weapon
                        &&source.cooldown()>0&&Math.abs(source.cooldown()-source.attackDelay())<.001f
                        &&p.HP==php&&h.actionSpendCount()==qsBefore,"actual source-aware native physical damage interval and no physical slot mutation");
                check(source.coopAppearanceClass()==h.heroClass&&source.coopAppearanceTier()==h.tier(),
                        "native attack observes actual target class and visible armor tier, including weapon-only mirror");
                if(child)check(r.armor()==null&&r.ringBonus(com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste.Haste.class,true)==0
                        &&r.ringBonus(com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror.Furor.class,true)==0,
                        "original native mirror copies weapon ONLY");
                if(h.HP<hp){max=hp-h.HP;break;}
                // Intervening actual waits consume legitimate time; update
                // spend baseline after reaching the next due actor below.
                qsBefore=h.actionSpendCount();
            }
            check(max>0,"actual native copied weapon attack dealt damage");
            System.out.println("PASS actual native copied "+(child?"mirror":"guard")+" melee damage="+max+" original delay="+source.cooldown()+" selected="+seat);
        }
        private static void downed()throws Exception{
            Hero h=party.heroes()[seat],p=party.heroes()[1-seat];party.defeat(h);party.refreshVision();due();
            int n=Dungeon.level.mobs.size();check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED
                    &&guard.observedHero()==null&&!state().getBoolean("hero_seen")&&Dungeon.level.mobs.size()==n,"actual downed/remote heroes fail native first-sight gate");
            int near=-1;for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8)if(free(guard.pos+off)){near=guard.pos+off;break;}
            check(near>=0,"actual other living hero can now be seen");p.pos=near;guard.aggro(p);party.refreshVision();
            due();check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&guard.observedHero()==p&&state().getBoolean("hero_seen")
                    &&Dungeon.level.mobs.size()==n+1,"actual active other hero triggers first original split");
            validate(1-seat);System.out.println("PASS native first sight refuses downed source, admits other active hero, seat="+seat);
        }
        static void warProtect(CoopParty p,WarBattleController battle)throws Exception{
            party=TowerChaosSmoke.party=p;driver=TowerChaosSmoke.driver=new CoopFloorDriver(p);
            TowerChaosSmoke.tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel)Dungeon.level;
            for(int s=0;s<2;s++)for(boolean black:new boolean[]{false,true}){
                Hero h=p.heroes()[s];int c=-1;
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8)if(free(h.pos+off)){c=h.pos+off;break;}check(c>=0,"actual legal protected commander sight");
                guard=black?new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.MyriadBlackShadow():
                        new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.AlienatedPrismaticGuard();
                guard.pos=c;Dungeon.level.mobs.add(guard);Actor.add(guard);guard.state=guard.WANDERING;
                guard.aggro(h);party.refreshVision();due();int n=Dungeon.level.mobs.size();
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&guard.observedHero()==null
                        &&!state().getBoolean("hero_seen")&&Dungeon.level.mobs.size()==n
                        &&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(h)==battle,
                        "actual native War protected seat not observed or split by replica");
                guard.destroyWithoutRewards();
            }
            System.out.println("PASS actual original both War commander leases prevent native guard/Myriad observation");
        }
        private static void switchOwner()throws Exception{
            Hero h=party.heroes()[seat],p=party.heroes()[1-seat];
            int old=h.pos;h.pos=p.pos;p.pos=old;guard.state=guard.PASSIVE;party.refreshVision();
            due();check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual visible target change on next native actor");
            validate(1-seat);System.out.println("PASS actual native visible source switches to other seat, no physical gear transfer");
        }
        /** Native equipment codec, controlled fixture because general Tower
         * equipment input is not publicly admitted. Never opens that gate. */
        private static void exchangeBeforeSave()throws Exception{
            Hero h=party.heroes()[seat],p=party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon old=h.belongings.weapon;
            com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor oldArmor=h.belongings.armor;
            com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring oldRing=h.belongings.ring;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.HeroEquipmentReplica r=copied(guard);
            float delay=guard.attackDelay();
            // Give the enemy a long legal deadline to isolate an intervening
            // owner equipment transition, without altering native equip time.
            guard.postpone(20f);
            com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon next=
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword();
            next.level(7+seat);next.identify(false);next.cursed=false;
            com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor nextArmor=new com.shatteredpixel.shatteredpixeldungeon.items.armor.MailArmor();
            nextArmor.level(6+seat);nextArmor.identify(false);nextArmor.cursed=false;
            com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring nextRing=
                    new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfMight();
            nextRing.level(5+seat);nextRing.identify(false);nextRing.cursed=false;
            Item[] choices={next,nextArmor,nextRing};int[] slots={CoopEquipment.PRIMARY,CoopEquipment.ARMOR,CoopEquipment.RING};
            for(int i=0;i<choices.length;i++){
                check(choices[i].collect(h.belongings.backpack),"actual alternative physical equipment");
                TowerChaosSmoke.due(seat);
                party.refreshVision();driver.journal().snapshot(seat);
                int handle=party.itemAccess().inventoryHandle(choices[i],h,seat);
                check(!party.canUtility(h,Kind.EQUIP_ITEM,handle,slots[i]),"production Tower equip gate remains closed");
                Actor.enterCoopBoundary(h);h.cancelNext();
                try {
                    check(CoopEquipment.execute(party,h,Kind.EQUIP_ITEM,handle,slots[i]),
                            "controlled original exact-owner native gear transition slot="+slots[i]);
                } finally {h.next();}

                check(CoopEquipment.slot(h,choices[i])==slots[i]&&party.ownerOf(choices[i])==h,"actual native physical custody");
            }
            h.quickSlots().setSlot(0,next);
            check(party.ownerOf(old)==h&&party.ownerOf(oldArmor)==h&&party.ownerOf(oldRing)==h
                    &&party.ownerOf(p.belongings.weapon)==p&&p.quickSlots().getItem(0)==p.belongings.weapon,
                    "all original physical gear kept by correct original owner");
            check(r.weapon().getClass()==old.getClass()&&r.armor().getClass()==oldArmor.getClass()
                    &&Math.abs(guard.attackDelay()-delay)<.001f&&guard.observedHero()==h,
                    "cached prior actual native source is unchanged until next enemy actor");
            System.out.println("PASS actual native gear exchange before enemy turn preserves cached previous weapon/armor/ring");
        }
        private static void save(java.nio.file.Path path)throws Exception{
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,Dungeon.level);
            com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();
            b.put("game",Dungeon.coopGameBundle());b.put("peer",party.heroes()[1]);b.put("floor",Dungeon.level);
            b.put("party",party.checkpoint(visited));b.put("schedule",Actor.coopSchedule());b.put("driver",driver.checkpoint());
            b.put("guard",guard.id());b.put("rng",com.watabou.utils.Random.coopBaseState());b.put("due",guard.cooldown());b.put("now",Actor.absoluteTime());b.put("delay",guard.attackDelay());
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.HeroEquipmentReplica view=copied(guard);
            if(guard.coopAppearanceClass()!=null){
                b.put("expectedVisibleClass",guard.coopAppearanceClass());b.put("expectedVisibleTier",guard.coopAppearanceTier());
            }
            b.put("cachedWeapon",view.weapon().getClass().getName());b.put("cachedWeaponLevel",view.weapon().level());
            b.put("cachedArmor",view.armor().getClass().getName());b.put("cachedArmorLevel",view.armor().level());
            b.put("cachedStrength",view.strength());
            b.put("cachedHaste",view.ringBonus(com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste.Haste.class,true));
            b.put("cachedFuror",view.ringBonus(com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror.Furor.class,true));
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.EffectState effect=
                    ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon)view.weapon()).snapshotEffectState();
            if(effect.hasExplosiveFuse())b.put("cachedFuse",effect.explosiveFuse());
            java.lang.reflect.Method slots=CoopGeneratedRun.class.getDeclaredMethod("slots",Hero.class);slots.setAccessible(true);
            for(int s=0;s<2;s++)b.put("qs"+s,(com.watabou.utils.Bundle)slots.invoke(null,party.heroes()[s]));
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(b);}
        }
        private static void restore(java.nio.file.Path path,boolean exchanged)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle b=store.read();Dungeon.restoreCoopGameBundle(b.getBundle("game"));Hero peer=(Hero)b.get("peer");peer.enableIndependentQuickSlots();
                TowerChaosSmoke.tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel)b.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,TowerChaosSmoke.tower);
                Dungeon.installCoopRestoredLevel(TowerChaosSmoke.tower,peer);
                party=TowerChaosSmoke.party=CoopParty.restoreCheckpoint(TowerChaosSmoke.tower,Dungeon.hero,peer,b.getBundle("party"),b.getBundle("schedule"),visited);
                com.watabou.utils.Random.restoreCoopBase(b.getLong("rng"));driver=TowerChaosSmoke.driver=new CoopFloorDriver(party,null,b.getBundle("driver"));
                party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);
                java.lang.reflect.Method slots=CoopGeneratedRun.class.getDeclaredMethod("restoreSlots",Hero.class,com.watabou.utils.Bundle.class);slots.setAccessible(true);
                for(int s=0;s<2;s++)slots.invoke(null,party.heroes()[s],b.getBundle("qs"+s));
                guard=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.AlienatedPrismaticGuard)Actor.findById(b.getInt("guard"));
                check(guard!=null&&guard.cooldown()==b.getFloat("due")&&Actor.absoluteTime()==b.getFloat("now")
                        &&guard.observedHero()==party.heroes()[seat],"fresh JVM exact native actor deadline and observed identity");
                if(b.contains("expectedVisibleClass")){
                    party.refreshVision();
                    assertAppearance(guard,b.getEnum("expectedVisibleClass",HeroClass.class),b.getInt("expectedVisibleTier"));
                }
                long rng=com.watabou.utils.Random.coopBaseState();
                check(Math.abs(guard.attackDelay()-b.getFloat("delay"))<.001f&&rng==com.watabou.utils.Random.coopBaseState(),"actual saved virtual gear snapshot and exact clock reconstructed without consuming native RNG");
                if(b.contains("cachedFuse"))check(virtualFuse()==b.getInt("cachedFuse")
                        &&physicalFuse()==EXPLOSIVE_FUSE,"fresh JVM exact independent virtual depleted fuse retained");
                if(exchanged){
                    Hero h=party.heroes()[seat];
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.HeroEquipmentReplica view=copied(guard);
                    check(view.weapon().getClass().getName().equals(b.getString("cachedWeapon"))&&view.weapon().level()==b.getInt("cachedWeaponLevel")
                            &&view.armor().getClass().getName().equals(b.getString("cachedArmor"))&&view.armor().level()==b.getInt("cachedArmorLevel")
                            &&view.strength()==b.getInt("cachedStrength")
                            &&view.ringBonus(com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste.Haste.class,true)==b.getInt("cachedHaste")
                            &&view.ringBonus(com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror.Furor.class,true)==b.getInt("cachedFuror")
                            &&view.weapon().getClass()!=h.belongings.weapon.getClass()&&view.armor().getClass()!=h.belongings.armor.getClass()
                            &&party.ownerOf(view.weapon())==null&&party.ownerOf(view.armor())==null
                            &&h.quickSlots().getItem(0)==h.belongings.weapon,
                            "fresh JVM exact prior virtual cache restored; new physical gear untouched");
                    // Only actual next native enemy actor now observes changed gear.
                    guard.state=guard.PASSIVE;due();check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual next enemy native turn");
                    validate(seat);
                    party.refreshVision();assertAppearance(guard,h.heroClass,h.tier());
                    check(guard.attackDelay()!=b.getFloat("delay"),"next actual enemy turn naturally observes new weapon and ring");
                    System.out.println("PASS fresh JVM actual intervening equipment swap retains prior snapshot until native enemy acts");
                }else{
                    validate(seat);System.out.println("PASS fresh JVM actual plain gear source, split actor and native clock seat="+seat);
                }
            }
        }
        private static final class BlastState {
            final int priorFuse, priorPeerHp;final long peerTaken;
            BlastState(int priorFuse,int priorPeerHp,long peerTaken){this.priorFuse=priorFuse;this.priorPeerHp=priorPeerHp;this.peerTaken=peerTaken;}
        }
        private static com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon physicalWeapon(){
            return (com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon)party.heroes()[seat].belongings.weapon;
        }
        private static int virtualFuse()throws Exception{
            guard.attackDelay();
            return ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon)copied(guard).weapon()).snapshotEffectState().explosiveFuse();
        }
        private static int physicalFuse(){
            return physicalWeapon().snapshotEffectState().explosiveFuse();
        }
        private static void highHealth(){
            // Controlled combat fixture only; native damage/time untouched.
            for(Hero h:party.heroes())if(!party.incapacitated(h))h.HP=h.HT=1000;
            guard.HP=guard.HT=1000;
            for(Hero h:party.heroes()){
                h.talents.get(0).put(Talent.SHOCK_BOMB,2);h.talents.get(0).put(Talent.BOMB_MANIAC,2);
            }
        }
        private static final int EXPLOSIVE_FUSE=24;
        public static void explosiveFixture(int selected,boolean black,boolean downed)throws Exception{
            prepare(selected,black);highHealth();
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive enchant=
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive();
            physicalWeapon().enchant(enchant);
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.EffectState initial=
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.EffectState();
            initial.explosiveFuse(EXPLOSIVE_FUSE);enchant.bindEffectState(initial);
            first(true);
            Hero h=party.heroes()[seat],p=party.heroes()[1-seat];
            h.talents.get(0).put(Talent.SHOCK_BOMB,2);h.talents.get(0).put(Talent.BOMB_MANIAC,2);
            p.talents.get(0).put(Talent.SHOCK_BOMB,2);p.talents.get(0).put(Talent.BOMB_MANIAC,2);
            check(h.hasTalent(Talent.SHOCK_BOMB)&&p.hasTalent(Talent.SHOCK_BOMB),"controlled actual hero-only bomb talent negative proof");
            // Use real legal adjacent geometry; both are in original radius.
            int center=-1,aim=-1,other=-1;
            outer:for(int c=0;c<Dungeon.level.length();c++)if(free(c)){
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8)if(free(c+off)){
                    guard.pos=c;h.pos=c+off;
                    if(!com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive.coopBlastAllowed(guard,h))continue;
                    for(int b:com.watabou.utils.PathFinder.NEIGHBOURS8)if(b!=off&&free(c+b)){
                        center=c;aim=c+off;other=c+b;break outer;
                    }
                }
            }
            check(center>=0&&other>=0,"actual native safe range-one blast footprint");
            guard.pos=center;h.pos=aim;p.pos=other;
            // Ensure physical damage on the second seat can be observed.
            // This is controlled input equipment, not a damage formula edit.
            com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor priorArmor=p.belongings.armor;
            p.belongings.armor=null;
            check(priorArmor.collect(p.belongings.backpack)&&party.ownerOf(priorArmor)==p,
                    "controlled lower defense keeps actual peer physical armor");
            if(downed)party.defeat(p);
            guard.aggro(h);party.refreshVision();driver.journal().snapshot(0);driver.journal().snapshot(1);
            check(virtualFuse()==EXPLOSIVE_FUSE&&physicalFuse()==EXPLOSIVE_FUSE,
                    "initial real physical fuse snapshot remains separate");
        }
        private static void explosiveStep(boolean untilBlast,boolean downed)throws Exception{
            Hero h=party.heroes()[seat],p=party.heroes()[1-seat];
            int start=virtualFuse(),priorPeer=p.HP;
            long dealt0=party.combatStats().run(0).dealt,dealt1=party.combatStats().run(1).dealt;
            int previous=start;boolean dec=false,detonated=false;
            for(int k=0;k<80;k++){
                guard.aggro(h);due();
                int hp=p.HP;long taken=party.combatStats().run(1-seat).taken;
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native hostile curse attack");
                int after=virtualFuse();
                check(physicalFuse()==EXPLOSIVE_FUSE&&party.ownerOf(physicalWeapon())==h
                        &&h.quickSlots().getItem(0)==physicalWeapon(),"copied curse never changes physical owner's actual fuse or slots");
                check(party.combatStats().run(0).dealt==dealt0&&party.combatStats().run(1).dealt==dealt1,
                        "hostile cloned effect never gives output credit to either player");
                check(h.buff(Paralysis.class)==null&&p.buff(Paralysis.class)==null,
                        "unowned hostile copied bomb does not borrow either hero's Shock Bomb talent");
                if(after<previous){dec=true;if(!untilBlast)break;}
                if(after==100&&previous<100){
                    detonated=true;
                    if(downed)check(party.incapacitated(p)&&p.HP==priorPeer,
                            "actual native blast does not harm downed peer");
                    else check(p.HP<hp&&party.combatStats().run(1-seat).taken-taken==hp-p.HP,
                            "actual native area damage on other active seat credited to hostile actor, not copied hero");
                    break;
                }
                check(after<=previous,"virtual native fuse must not reset every real enemy turn");
                previous=after;
            }
            check(untilBlast?detonated:dec,"actual native curse deterioration and original blast, not simulated proc");
            System.out.println("PASS actual hostile copied Explosive seat="+seat+" rare="+rare+" virtual "+start+" -> "+virtualFuse()+" peer damage="+(priorPeer-p.HP));
        }
        private static void explosiveSwitch()throws Exception{
            explosiveStep(false,false);
            Hero h=party.heroes()[seat],p=party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon source=physicalWeapon();
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon next=
                    (com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon)p.belongings.weapon;
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive newCurse=
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive();
            next.enchant(newCurse);com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.EffectState state=
                    new com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.EffectState();
            state.explosiveFuse(73);newCurse.bindEffectState(state);
            int far=-1;for(int c=0;c<Dungeon.level.length();c++)if(free(c)&&Dungeon.level.distance(c,guard.pos)>12){far=c;break;}
            check(far>=0,"actual other observer geometry");
            h.pos=far;guard.state=guard.PASSIVE;party.refreshVision();
            due();check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&guard.observedHero()==p,
                    "actual native new target selected");
            check(virtualFuse()==73&&source.snapshotEffectState().explosiveFuse()==EXPLOSIVE_FUSE
                    &&next.snapshotEffectState().explosiveFuse()==73&&party.ownerOf(source)==h&&party.ownerOf(next)==p,
                    "actual different observed owner starts own physical fuse snapshot, old virtual state does not follow or mutate either");
            System.out.println("PASS native observer switch correctly initializes independent copied fuse");
        }
        private static void unsafeExplosive()throws Exception{
            Hero h=party.heroes()[seat],p=party.heroes()[1-seat];
            int center=guard.pos;PotionOfHealing bottle=new PotionOfHealing();
            Dungeon.level.drop(bottle,center);
            check(!com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive.coopBlastAllowed(guard,h),
                    "real unsupported potentially nested shatter geometry detected");
            int start=virtualFuse(),hp=p.HP;
            for(int i=0;i<6;i++){
                guard.aggro(h);due();check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native physical attack in unsafe area");
                check(virtualFuse()==start&&physicalFuse()==EXPLOSIVE_FUSE&&p.HP==hp
                        &&Dungeon.level.heaps.get(center)!=null&&Dungeon.level.heaps.get(center).items.contains(bottle),
                        "unsafe nested potion blast fails closed before mutating virtual/physical fuse or bottle");
            }
            System.out.println("PASS unsafe copied blast rejects before physical nested potion loss; ordinary native attack remains");
        }
        public static void procFixture(int selected,boolean black,boolean glyph)throws Exception{
            prepare(selected,black);highHealth();
            Hero h=party.heroes()[seat];
            if(glyph){
                h.belongings.armor.inscribe(new com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Affection());
                com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring old=h.belongings.ring;
                old.suspendForVault(h);h.belongings.ring=null;
                check(old.collect(h.belongings.backpack)&&party.ownerOf(old)==h,"controlled original physical previous ring kept");
                com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring arcana=
                        new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana();
                arcana.level(12);arcana.identify(false);arcana.cursed=false;
                h.belongings.ring=arcana;arcana.activate(h);
            }else physicalWeapon().augment=com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Augment.MAGIC;
            first(true);
            int near=-1;for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8)if(free(guard.pos+off)){near=guard.pos+off;break;}
            if(!Dungeon.level.adjacent(h.pos,guard.pos)){check(near>=0,"actual native adjacent geometry");h.pos=near;}
            if(glyph)guard.postpone(20f);
            guard.aggro(h);party.refreshVision();driver.journal().snapshot(0);driver.journal().snapshot(1);
        }
        private static void magicReplica()throws Exception{
            Hero h=party.heroes()[seat],p=party.heroes()[1-seat];
            check(((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon)copied(guard).weapon()).augment
                    ==com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Augment.MAGIC,
                    "actual native hostile copied augment remains MAGIC");
            boolean dealt=false;
            for(int i=0;i<8;i++){
                guard.aggro(h);due();
                int hp=h.HP,shield=h.shielding(),peerHP=p.HP;
                long taken=party.combatStats().run(seat).taken,other=party.combatStats().run(seat).otherLoss;
                long out=party.combatStats().run(0).dealt+party.combatStats().run(1).dealt;
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual scheduled native MAGIC augment attack");
                int loss=hp-h.HP+Math.max(0,shield-h.shielding());
                if(loss>0){
                    check(party.combatStats().run(seat).taken-taken==loss&&party.combatStats().run(seat).otherLoss==other,
                            "both original physical and MAGIC extra typed hit recorded to actual hostile replica, not environment");
                    check(party.combatStats().run(0).dealt+party.combatStats().run(1).dealt==out&&p.HP==peerHP,
                            "no observed hero gets output credit or unrelated peer damage");
                    dealt=true;break;
                }
            }
            check(dealt&&physicalWeapon().augment==com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Augment.MAGIC,
                    "actual native augmented attack damages and leaves physical original equipment unchanged");
            System.out.println("PASS native hostile copied MAGIC actual attack, exact hostile damage panel attribution seat="+seat+" rare="+rare);
        }
        private static void glyphReplica()throws Exception{
            Hero h=party.heroes()[seat],p=party.heroes()[1-seat];
            check(copied(guard).armor().glyph instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Affection
                    &&copied(guard).armor()!=h.belongings.armor
                    &&copied(guard).ringBonus(com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana.Arcana.class,true)
                        ==com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring.getBuffedBonus(h,com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana.Arcana.class),
                    "actual native nonphysical copied defensive glyph and original personal Arcana");
            for(int i=0;i<8&&h.buff(Charm.class)==null;i++){
                TowerChaosSmoke.due(seat);party.refreshVision();driver.journal().snapshot(seat);
                check(party.inputs().submit(seat,party.inputs().lastSequence(seat)+1,party.inputs().epoch(),Kind.ATTACK,guard.id()),
                        "actual authenticated attacking hero native input");
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native combat defense proc");
            }
            Charm charm=h.buff(Charm.class);
            check(charm!=null&&charm.object==guard.id()&&p.buff(Charm.class)==null
                    &&party.ownerOf(h.belongings.armor)==h&&party.ownerOf(copied(guard).armor())==null
                    &&h.belongings.armor.glyph instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Affection,
                    "native copied enemy Affection charms actual attacking seat, sourced from enemy not observed hero");
            System.out.println("PASS actual hostile copied armor native Affection/Arcana owner and target seat="+seat+" rare="+rare);
        }
        private static void solo()throws Exception{
            Hero h=party.heroes()[0];
            party.close();party=null;
            check(CoopParty.active()==null&&Dungeon.hero==h,"original solo authority scope");
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.HeroEquipmentReplica r=
                    new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.HeroEquipmentReplica();
            r.refresh(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.HeroEquipmentReplica.dungeonHeroSource(),
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.HeroEquipmentReplica.Scope.GUARD);
            check(r.weapon()==h.belongings.weapon&&r.armor()==h.belongings.armor
                    &&r.ringBonus(com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste.Haste.class,true)
                    ==com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring.getBuffedBonus(h,com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste.Haste.class),
                    "original solo live physical source unchanged");
            r.refresh(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.HeroEquipmentReplica.dungeonHeroSource(),
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.HeroEquipmentReplica.Scope.MIRROR);
            check(r.weapon()==h.belongings.weapon&&r.armor()==null&&r.ringBonus(com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste.Haste.class,true)==0,
                    "original solo mirror remains weapon only");
            System.out.println("PASS original solo native source and mirror scope regression");
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];seat=Integer.parseInt(args[1]);rare=Boolean.parseBoolean(args[2]);java.nio.file.Path path=Paths.get(args[3]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-replica-smoke-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("appearance-read"))restore(path,true);
                else if(mode.startsWith("appearance-")){
                    appearanceFixture(seat,rare,false);
                    first(!mode.equals("appearance-child"));
                    Hero h=party.heroes()[seat];
                    assertAppearance(guard,h.heroClass,h.tier());
                    if(mode.equals("appearance-write")){
                        int old=h.tier();exchangeBeforeSave();
                        check(h.tier()!=old,"owner has physically changed visible tier");
                        assertAppearance(guard,h.heroClass,old);save(path);
                    }else if(mode.equals("appearance-switch")){
                        switchOwner();party.refreshVision();h=party.heroes()[1-seat];
                        assertAppearance(guard,h.heroClass,h.tier());
                    }else if(mode.equals("appearance-child"))attackCopy(true);
                    else throw new AssertionError("unknown appearance test mode");
                    System.out.println("PASS actual observed class and tier projection/cache seat="+seat+" rare="+rare+" mode="+mode);
                }
                else if(mode.equals("read")){restore(path,false);timer();}
                else if(mode.equals("cache-read"))restore(path,true);
                else if(mode.equals("magic-read")||mode.equals("glyph-read")){
                    restore(path,false);highHealth();
                    if(mode.equals("magic-read"))magicReplica();else glyphReplica();
                }else if(mode.equals("magic-write")||mode.equals("glyph-write")){
                    procFixture(seat,rare,mode.equals("glyph-write"));save(path);
                    if(mode.equals("magic-write"))magicReplica();else glyphReplica();
                }
                else if(mode.equals("explosive-read")){
                    restore(path,false);highHealth();explosiveStep(true,false);
                }else if(mode.startsWith("explosive-")){
                    explosiveFixture(seat,rare,mode.equals("explosive-downed"));
                    if(mode.equals("explosive-write")){explosiveStep(false,false);save(path);}
                    else if(mode.equals("explosive-unsafe"))unsafeExplosive();
                    else if(mode.equals("explosive-switch"))explosiveSwitch();
                    else explosiveStep(true,mode.equals("explosive-downed"));
                }
                else{prepare(seat,rare);if(mode.equals("solo"))solo();else if(mode.equals("downed"))downed();else{
                    first(!mode.equals("mirror"));if(mode.equals("cache-write")){exchangeBeforeSave();save(path);}else if(mode.equals("write"))save(path);else if(mode.equals("switch"))switchOwner();
                    else if(mode.equals("attack")||mode.equals("mirror"))attackCopy(mode.equals("mirror"));else timer();
                }}
            }finally{if(party!=null)party.close();Actor.clear();Dungeon.hero=null;Dungeon.level=null;}
        }
    }

    /** Real native natural crocodile / unfiltered Myriad echo variant, private
     * target ambush and persisted exact hostile bleeding. */
    public static final class TowerCrocodileSmoke {
        public static CoopParty party;
        public static CoopFloorDriver driver;
        public static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.MimicCrocodile crocodile;
        private static int seat;
        public static CoopParty networkParty(){return party;}
        public static int networkActor(){return crocodile.id();}
        private static boolean free(int c){return TowerChaosSmoke.free(c)&&Dungeon.level.heaps.get(c)==null;}
        private static Hero target(){return party.heroes()[seat];}
        private static Hero peer(){return party.heroes()[1-seat];}
        public static void prepare(int first,boolean echo,boolean mixed)throws Exception{
            seat=first;TowerChaosSmoke.generation(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.Event.FORESIGHT);
            party=TowerChaosSmoke.party;driver=TowerChaosSmoke.driver;
            for(int n=0;n<4096;n++){
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m=echo?
                        com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerMobRules.createMyriadEcho():
                        com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerMobRules.createNaturalSpawn();
                if(m.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.MimicCrocodile.class){
                    crocodile=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.MimicCrocodile)m;break;
                }
            }
            check(crocodile!=null&&(!echo||crocodile.HT==1&&crocodile.HP==1&&crocodile.EXP==0
                    &&crocodile.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MyriadEcho.class)!=null),
                    "actual native unfiltered natural or original echo factory");
            int c=-1,near=-1,far=-1;
            outer:for(int i=0;i<Dungeon.level.length();i++)if(free(i))
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8)if(free(i+off)){
                    c=i;near=i+off;break outer;
                }
            check(c>=0,"actual native crocodile attack geometry");
            for(int i=0;i<Dungeon.level.length();i++)if(free(i)&&Dungeon.level.distance(i,c)>12){far=i;break;}
            check(far>=0,"actual remote peer");
            for(Hero h:party.heroes()){
                h.HP=h.HT=500;h.belongings.armor=null; // controlled fixture, no armor DR for exact native 60 damage
            }
            // Native first hit must be guaranteed even with deliberately high evasion.
            java.lang.reflect.Field defense=Hero.class.getDeclaredField("defenseSkill");defense.setAccessible(true);
            defense.setInt(target(),10000);
            crocodile.pos=c;target().pos=near;peer().pos=far;
            Dungeon.level.mobs.add(crocodile);Actor.add(crocodile);
            crocodile.postpone(1f);crocodile.aggro(target());
            if(mixed){
                // Existing stronger native self bleed fixture. Its identity must
                // NOT be credited with the crocodile's later additive strength.
                Bleeding b=Buff.affect(target(),Bleeding.class);b.setFromCast(100f,null,target());b.postpone(4f);
            }
            party.refreshVision();
            check(crocodile.isLurking(),"native lurking opening before first actual attack");
            for(int s=0;s<2;s++)for(CoopWorldJournal.Entity e:driver.journal().snapshot(s).entities)
                check(e.id!=crocodile.id(),"native hidden crocodile has no target capability in either world frame");
        }
        private static void due(Actor wanted){
            for(int n=0;n<2000&&driver.due()!=wanted;n++)TowerChaosSmoke.step();
            check(driver.due()==wanted,"actual native named actor due "+wanted.getClass().getSimpleName());
        }
        private static void attack(boolean mixed)throws Exception{
            due(crocodile);Hero h=target(),p=peer();
            int hp=h.HP,ph=p.HP;long taken=party.combatStats().run(seat).taken,dealt=party.combatStats().run(seat).dealt;
            float when=Actor.absoluteTime()+crocodile.cooldown();
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&Actor.absoluteTime()==when,
                    "real native crocodile actor attack and clock");
            int loss=hp-h.HP;
            Bleeding b=h.buff(Bleeding.class);
            check(loss==60&&b!=null&&b.level()==(mixed?120f:50f)&&!crocodile.isLurking()
                    &&h.buff(Cripple.class)!=null&&p.HP==ph&&p.buff(Bleeding.class)==null&&p.buff(Cripple.class)==null,
                    "actual first native 60-hit, half-loss bleed plus 20 strength and cripple only actual Hero, loss="+loss+
                            " bleed="+(b==null?-1:b.level()));
            check(b.responsibleChar(h)==(mixed?null:crocodile)&&party.combatStats().run(seat).taken-taken==60
                    &&party.combatStats().run(seat).dealt==dealt,"exact enemy vs mixed provenance and native damage accounting");
            party.refreshVision();
            for(int s=0;s<2;s++){
                CoopWorldJournal.Entity found=null;
                for(CoopWorldJournal.Entity e:driver.journal().snapshot(s).entities)if(e.id==crocodile.id())found=e;
                check(found!=null&&found.summonOwnerSlot==-1&&found.hostile&&"MimicCrocodileSprite".equals(found.spriteType),
                        "committed native revealed actor and original sprite");
            }
            // Isolate the first native bleed tick, not its timing/damage.
            crocodile.postpone(75f);
            System.out.println("PASS original native Crocodile ambush seat="+seat+" damage="+loss+" bleed="+b.level()+" mixed="+mixed);
        }
        private static void normal()throws Exception{
            Hero h=target();h.buff(Bleeding.class).detach();
            java.lang.reflect.Field defense=Hero.class.getDeclaredField("defenseSkill");defense.setAccessible(true);defense.setInt(h,0);
            Actor.rebaseCoopActor(crocodile,0f);crocodile.aggro(h);due(crocodile);
            int hp=h.HP;
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual second native crocodile attack");
            int loss=hp-h.HP;Bleeding b=h.buff(Bleeding.class);
            check(loss>=20&&loss<=30&&b!=null&&b.level()==Math.max(1,Math.round(loss*.5f))
                    &&b.responsibleChar(h)==crocodile&&!crocodile.isLurking(),
                    "actual ordinary native hit after reveal never gets ambush bonus, damage="+loss);
            crocodile.postpone(75f);tick(false);
        }
        private static void downed()throws Exception{
            Hero h=target(),p=peer();party.defeat(h);party.refreshVision();
            due(crocodile);check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED
                    &&party.incapacitated(h)&&h.buff(Bleeding.class)==null&&h.buff(Cripple.class)==null
                    &&crocodile.isLurking(),"actual native downed victim not attacked or revealed");
            int near=-1;for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8)if(free(crocodile.pos+off)){near=crocodile.pos+off;break;}
            check(near>=0,"actual alternate living target geometry");
            p.pos=near;seat=1-seat;crocodile.aggro(p);party.refreshVision();
            attack(false);tick(false);
        }
        static void warProtect(CoopParty p,WarBattleController battle)throws Exception{
            party=TowerChaosSmoke.party=p;driver=TowerChaosSmoke.driver=new CoopFloorDriver(p);
            TowerChaosSmoke.tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel)Dungeon.level;
            for(int s=0;s<2;s++){
                Hero h=p.heroes()[s];int c=-1;
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8)if(free(h.pos+off)){c=h.pos+off;break;}
                check(c>=0,"actual legal protected commander geometry");
                crocodile=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.MimicCrocodile();crocodile.pos=c;
                Dungeon.level.mobs.add(crocodile);Actor.add(crocodile);crocodile.aggro(h);party.refreshVision();due(crocodile);
                int hp=h.HP;check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&h.HP==hp&&h.buff(Bleeding.class)==null
                        &&h.buff(Cripple.class)==null&&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(h)==battle,
                        "actual native Crocodile cannot harm or bleed original protected War commander seat="+s);
                crocodile.destroyWithoutRewards();
            }
            System.out.println("PASS native two actual War commander leases prevent Crocodile attack and bleeding");
        }
        private static void tick(boolean mixed)throws Exception{
            Hero h=target(),p=peer();Bleeding b=h.buff(Bleeding.class);check(b!=null,"actual pending native bleed actor");
            due(b);int hp=h.HP,ph=p.HP;
            long taken=party.combatStats().run(seat).taken,other=party.combatStats().run(seat).otherLoss;
            float level=b.level(),clock=Actor.absoluteTime()+b.cooldown();
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&Actor.absoluteTime()==clock,"actual due native bleeding tick");
            int loss=hp-h.HP;
            check(loss>0&&loss==Math.round(b.level())&&b.level()>=level/2f&&b.level()<=level
                    &&p.HP==ph&&party.combatStats().run(seat).taken-taken==(mixed?0:loss)
                    &&party.combatStats().run(seat).otherLoss-other==(mixed?loss:0),
                    "native actual decaying mixed/hostile bleed and correct output/taken stats");
            System.out.println("PASS real native bleed tick seat="+seat+" damage="+loss+" source="+(mixed?"mixed":"crocodile"));
        }
        private static void save(java.nio.file.Path path)throws Exception{
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> levels=new java.util.HashMap<>();
            levels.put(Dungeon.depth,Dungeon.level);
            com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();
            b.put("game",Dungeon.coopGameBundle());b.put("peer",party.heroes()[1]);b.put("floor",Dungeon.level);
            b.put("party",party.checkpoint(levels));b.put("schedule",Actor.coopSchedule());b.put("driver",driver.checkpoint());
            b.put("rng",com.watabou.utils.Random.coopBaseState());b.put("actor",crocodile.id());
            b.put("bleed",target().buff(Bleeding.class).id());b.put("level",target().buff(Bleeding.class).level());
            b.put("time",Actor.absoluteTime());b.put("clock",target().buff(Bleeding.class).cooldown());
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(b);}
        }
        private static void restore(java.nio.file.Path path)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle b=store.read();Dungeon.restoreCoopGameBundle(b.getBundle("game"));
                Hero peer=(Hero)b.get("peer");peer.enableIndependentQuickSlots();
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel floor=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel)b.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> levels=new java.util.HashMap<>();
                levels.put(Dungeon.depth,floor);Dungeon.installCoopRestoredLevel(floor,peer);
                party=TowerChaosSmoke.party=CoopParty.restoreCheckpoint(floor,Dungeon.hero,peer,b.getBundle("party"),b.getBundle("schedule"),levels);
                driver=TowerChaosSmoke.driver=new CoopFloorDriver(party,null,b.getBundle("driver"));
                TowerChaosSmoke.tower=floor;
                party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);
                com.watabou.utils.Random.restoreCoopBase(b.getLong("rng"));
                crocodile=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.MimicCrocodile)Actor.findById(b.getInt("actor"));
                Bleeding bleed=target().buff(Bleeding.class);
                check(crocodile!=null&&!crocodile.isLurking()&&bleed!=null&&bleed.id()==b.getInt("bleed")
                        &&bleed.responsibleChar(target())==crocodile&&bleed.level()==b.getFloat("level")
                        &&bleed.cooldown()==b.getFloat("clock")&&Actor.absoluteTime()==b.getFloat("time"),
                        "fresh JVM exact revealed native actor, hostile bleed source, strength and native clock");
                // Restore controlled HP fixture after validating original
                // serialization; native load recalculates maximum from level.
                for(Hero h:party.heroes())h.HP=h.HT=500;
                tick(false);
            }
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];seat=Integer.parseInt(args[1]);boolean echo=Boolean.parseBoolean(args[2]);
            java.nio.file.Path path=Paths.get(args[3]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-crocodile-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("read"))restore(path);
                else{
                    boolean mixed=mode.equals("mixed");
                    prepare(seat,echo,mixed);
                    if(mode.equals("downed"))downed();
                    else{
                        attack(mixed);
                        if(mode.equals("write"))save(path);
                        else if(mode.equals("normal"))normal();
                        else tick(mixed);
                    }
                }
            }finally{if(party!=null)party.close();Actor.clear();Dungeon.hero=null;Dungeon.level=null;}
        }
    }

    /** Native rare Tapir from actual natural pool, never a fabricated
     * Myriad Echo (the original echo factory only includes ordinary Croc). */
    public static final class TowerTapirSmoke {
        public static CoopParty party;
        public static CoopFloorDriver driver;
        private static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.TapirCrocodile tapir;
        private static int seat;
        public static CoopParty networkParty(){return party;}
        public static int networkActor(){return tapir.id();}
        private static Hero target(){return party.heroes()[seat];}
        private static Hero peer(){return party.heroes()[1-seat];}
        private static boolean free(int c){return TowerChaosSmoke.free(c)&&Dungeon.level.heaps.get(c)==null&&!Dungeon.level.solid[c];}
        public static void prepare(int first)throws Exception{
            seat=first;TowerChaosSmoke.generation(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.Event.FORESIGHT);
            party=TowerChaosSmoke.party;driver=TowerChaosSmoke.driver;
            for(int i=0;i<8192;i++){
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m=com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerMobRules.createNaturalSpawn();
                if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.TapirCrocodile){
                    tapir=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.TapirCrocodile)m;break;
                }
            }
            check(tapir!=null&&tapir.HT==100,"actual original natural rare tapir factory");
            int c=-1,near=-1,far=-1;
            outer:for(int i=0;i<Dungeon.level.length();i++)if(free(i))
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8)if(free(i+off)&&free(i+2*off)
                        &&Dungeon.level.distance(i,i+2*off)==2
                        &&new com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica(i,i+2*off,
                        com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica.MAGIC_BOLT).collisionPos==i+2*off){
                    c=i;near=i+2*off;break outer;
                }
            check(c>=0,"real original ranged magic line distance two");
            for(int i=0;i<Dungeon.level.length();i++)if(free(i)&&Dungeon.level.distance(i,c)>12){far=i;break;}
            check(far>=0,"real distant unseen peer");
            for(Hero h:party.heroes()){h.HP=h.HT=500;h.belongings.armor=null;}
            java.lang.reflect.Field defense=Hero.class.getDeclaredField("defenseSkill");defense.setAccessible(true);defense.setInt(target(),10000);
            tapir.pos=c;target().pos=near;peer().pos=far;Dungeon.level.mobs.add(tapir);Actor.add(tapir);
            tapir.postpone(1f);tapir.aggro(target());party.refreshVision();
            check(tapir.isLurking()&&tapir.canRangedAttack(target()),"actual original hidden ranged opening");
            for(int s=0;s<2;s++)for(CoopWorldJournal.Entity e:driver.journal().snapshot(s).entities)
                check(e.id!=tapir.id(),"actual hidden tapir has no target capability");
        }
        private static void step(){
            Actor due=driver.due();check(due!=null,"native Tapir world step");
            if(due==target()&&target().paralysed>0){
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native controlled sleeping owner turn");
            }else TowerChaosSmoke.step();
        }
        private static void due(Actor a){
            for(int n=0;n<3000&&driver.due()!=a;n++)step();
            check(driver.due()==a,"actual due native "+a.getClass().getSimpleName());
        }
        private static void first()throws Exception{
            due(tapir);Hero h=target(),p=peer();int hp=h.HP,ph=p.HP;long taken=party.combatStats().run(seat).taken;
            float clock=Actor.absoluteTime()+tapir.cooldown();
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&Actor.absoluteTime()==clock&&tapir.cooldown()==1f,
                    "actual native ranged magic exactly one turn");
            check(hp-h.HP==60&&h.buff(MagicalSleep.class)!=null&&h.paralysed>0
                    &&h.buff(Bleeding.class)==null&&p.HP==ph&&p.buff(MagicalSleep.class)==null
                    &&party.combatStats().run(seat).taken-taken==60&&!tapir.isLurking(),
                    "actual original guaranteed ranged60 and only victim native sleep with enemy attribution");
            System.out.println("PASS original rare Tapir actual ranged 60, one-turn, real native sleep seat="+seat);
        }
        private static void sleepTick()throws Exception{
            Hero h=target(),p=peer();MagicalSleep sleep=h.buff(MagicalSleep.class);
            check(sleep!=null&&h.paralysed>0,"actual target still magically asleep");
            tapir.postpone(50f);due(sleep);int hp=h.HP,ph=p.HP;
            long spent=h.actionSpendCount();float when=Actor.absoluteTime()+sleep.cooldown();
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&Actor.absoluteTime()==when
                    &&h.HP==hp+1&&p.HP==ph&&h.actionSpendCount()==spent,
                    "actual native sleep tick heals one HP without consuming either player's action");
            System.out.println("PASS actual native owner-only sleeping heal and original clock");
        }
        private static void save(java.nio.file.Path path)throws Exception{
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> levels=new java.util.HashMap<>();
            levels.put(Dungeon.depth,Dungeon.level);
            com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();b.put("game",Dungeon.coopGameBundle());b.put("peer",party.heroes()[1]);b.put("floor",Dungeon.level);
            b.put("party",party.checkpoint(levels));b.put("schedule",Actor.coopSchedule());b.put("driver",driver.checkpoint());b.put("rng",com.watabou.utils.Random.coopBaseState());
            b.put("tapir",tapir.id());b.put("sleep",target().buff(MagicalSleep.class).id());b.put("clock",target().buff(MagicalSleep.class).cooldown());
            b.put("time",Actor.absoluteTime());
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(b);}
        }
        private static void restore(java.nio.file.Path path)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle b=store.read();Dungeon.restoreCoopGameBundle(b.getBundle("game"));Hero peer=(Hero)b.get("peer");peer.enableIndependentQuickSlots();
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel floor=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel)b.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> levels=new java.util.HashMap<>();levels.put(Dungeon.depth,floor);
                Dungeon.installCoopRestoredLevel(floor,peer);party=TowerChaosSmoke.party=CoopParty.restoreCheckpoint(floor,Dungeon.hero,peer,b.getBundle("party"),b.getBundle("schedule"),levels);
                driver=TowerChaosSmoke.driver=new CoopFloorDriver(party,null,b.getBundle("driver"));TowerChaosSmoke.tower=floor;
                party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);com.watabou.utils.Random.restoreCoopBase(b.getLong("rng"));
                tapir=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.TapirCrocodile)Actor.findById(b.getInt("tapir"));
                MagicalSleep sleep=target().buff(MagicalSleep.class);
                check(tapir!=null&&!tapir.isLurking()&&sleep!=null&&sleep.id()==b.getInt("sleep")&&sleep.cooldown()==b.getFloat("clock")
                        &&target().paralysed>0&&Actor.absoluteTime()==b.getFloat("time")&&peer().buff(MagicalSleep.class)==null,
                        "fresh JVM exact hidden-to-revealed enemy, owner sleep actor and original fractional clock: tapir="+tapir+
                        " lurking="+(tapir==null?"null":tapir.isLurking())+" sleep="+sleep+" id="+(sleep==null?-1:sleep.id())+
                        " expectId="+b.getInt("sleep")+" clock="+(sleep==null?-1:sleep.cooldown())+" expectClock="+b.getFloat("clock")+
                        " para="+target().paralysed+" now="+Actor.absoluteTime()+" expect="+b.getFloat("time")+" peerSleep="+peer().buff(MagicalSleep.class));
                // Restore controlled HP fixture only after exact actor verification.
                target().HP=440;target().HT=500;peer().HP=peer().HT=500;
                sleepTick();
            }
        }
        private static void normal()throws Exception{
            Hero h=target(),p=peer();boolean slept=false,awake=false;
            java.lang.reflect.Field defense=Hero.class.getDeclaredField("defenseSkill");defense.setAccessible(true);defense.setInt(h,0);
            for(int i=0;i<16&&!(slept&&awake);i++){
                Buff.detach(h,MagicalSleep.class);Actor.rebaseCoopActor(tapir,0f);tapir.aggro(h);due(tapir);
                int before=h.HP,ph=p.HP;
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual normal ranged native actor");
                int loss=before-h.HP;
                check(loss>=20&&loss<=30&&p.HP==ph&&!tapir.isLurking(),"actual original ordinary ranged 20–30, no repeated ambush");
                if(h.buff(MagicalSleep.class)!=null)slept=true;else awake=true;
            }
            check(slept&&awake,"actual untouched original 50% sleep random outcomes both exercised");
            System.out.println("PASS original normal ranged random damage and both native sleep outcomes");
        }
        private static void melee()throws Exception{
            Hero h=target();int near=-1;
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8)if(free(tapir.pos+off)){near=tapir.pos+off;break;}
            check(near>=0,"actual adjacent sleeping victim fixture");h.pos=near;party.refreshVision();
            java.lang.reflect.Field defense=Hero.class.getDeclaredField("defenseSkill");defense.setAccessible(true);defense.setInt(h,0);
            Actor.rebaseCoopActor(tapir,0f);tapir.aggro(h);due(tapir);int hp=h.HP;
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native sleeping adjacent melee");
            int damage=hp-h.HP;Bleeding bleed=h.buff(Bleeding.class);
            check(damage>=20&&damage<=30&&h.buff(MagicalSleep.class)==null&&bleed!=null&&bleed.level()==Math.round(damage*.5f)
                    &&bleed.responsibleChar(h)==tapir,"actual normal melee wakes sleeping target and applies exact own bleed, no new ranged sleep");
            System.out.println("PASS actual sleeping adjacent Tapir ordinary melee and true enemy bleed");
        }
        static void warProtect(CoopParty p,WarBattleController battle)throws Exception{
            party=TowerChaosSmoke.party=p;driver=TowerChaosSmoke.driver=new CoopFloorDriver(p);
            TowerChaosSmoke.tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel)Dungeon.level;
            for(int s=0;s<2;s++){
                seat=s;Hero h=p.heroes()[s];int c=-1;
                for(int i=0;i<Dungeon.level.length();i++)if(free(i)&&Dungeon.level.distance(i,h.pos)==2
                        &&new com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica(i,h.pos,
                        com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica.MAGIC_BOLT).collisionPos==h.pos){c=i;break;}
                check(c>=0,"actual native ranged line toward protected original commander");
                tapir=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.TapirCrocodile();tapir.pos=c;
                Dungeon.level.mobs.add(tapir);Actor.add(tapir);tapir.aggro(h);party.refreshVision();due(tapir);
                int hp=h.HP;
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&h.HP==hp&&h.buff(MagicalSleep.class)==null
                        &&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(h)==battle,
                        "actual original rare Tapir cannot mental-shock or control protected commander seat="+s);
                tapir.destroyWithoutRewards();
            }
            System.out.println("PASS actual both native War commander leases prevent original Tapir mental shock and sleep");
        }
        private static void lethal()throws Exception{
            Hero h=target();h.HP=1;due(tapir);
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&party.incapacitated(h)
                    &&h.buff(MagicalSleep.class)==null&&!party.incapacitated(peer())&&!party.failed(),
                    "actual native lethal mental shock uses own downed mechanism, never solo fail or post-defeat sleep");
            System.out.println("PASS actual lethal native mental shock seat="+seat+" downed, peer remains active");
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];seat=Integer.parseInt(args[1]);java.nio.file.Path path=Paths.get(args[2]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-tapir-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("read"))restore(path);
                else{
                    prepare(seat);
                    if(mode.equals("lethal"))lethal();
                    else{
                        first();
                        if(mode.equals("write"))save(path);
                        else if(mode.equals("normal"))normal();
                        else if(mode.equals("melee"))melee();
                        else sleepTick();
                    }
                }
            }finally{if(party!=null)party.close();Actor.clear();Dungeon.hero=null;Dungeon.level=null;}
        }
    }

    /** Genuine ordinary Spider, natural RuneSpinner and original Myriad Echo.
     * No armor is equipped: the separate original curse pool is NOT admitted. */
    public static final class TowerRuneSpinnerSmoke {
        public static CoopParty party;
        public static CoopFloorDriver driver;
        private static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Spinner spinner;
        private static int seat,landing,moveCell,far;
        private static boolean rune;
        public static CoopParty networkParty(){return party;}
        public static int networkActor(){return spinner.id();}
        public static int networkLanding(){return landing;}
        private static Hero owner(){return party.heroes()[seat];}
        private static Hero peer(){return party.heroes()[1-seat];}
        private static boolean free(int c){return TowerChaosSmoke.free(c)&&!Dungeon.level.solid[c]&&Dungeon.level.heaps.get(c)==null;}
        private static Class<? extends Blob> webType(){return rune?RuneWeb.class:Web.class;}
        private static int volume(int c){return Blob.volumeAt(c,webType());}
        private static int sum(){Blob blob=Dungeon.level.blobs.get(webType());return blob==null?0:blob.volume;}
        private static com.watabou.utils.Bundle nativeMemory(){
            com.watabou.utils.Bundle data=new com.watabou.utils.Bundle();spinner.storeInBundle(data);return data;
        }
        public static void prepare(int first,String type,boolean web)throws Exception{
            seat=first;rune=!type.equals("ordinary");
            TowerChaosSmoke.generation(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.Event.FORESIGHT);
            party=TowerChaosSmoke.party;driver=TowerChaosSmoke.driver;
            if(!rune)spinner=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Spinner();
            else for(int n=0;n<4096;n++){
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m=type.equals("echo")
                        ?com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerMobRules.createMyriadEcho()
                        :com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerMobRules.createNaturalSpawn();
                if(m.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.RuneSpinner.class){
                    spinner=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Spinner)m;break;
                }
            }
            check(spinner!=null&&(!type.equals("echo")||spinner.HT==1&&spinner.EXP==0
                    &&spinner.buff(MyriadEcho.class)!=null),"real original unfiltered native factory");
            int c=-1,near=-1;
            outer:for(int i=0;i<Dungeon.level.length();i++)if(free(i))
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS4){
                    if(!free(i+off))continue;
                    if(web&&(!free(i+2*off)||!free(i+3*off)||!free(i+4*off)
                            ||Dungeon.level.distance(i,i+4*off)!=4))continue;
                    c=i;near=i+(web?2:1)*off;moveCell=i+3*off;landing=i+4*off;break outer;
                }
            check(c>=0,"real native legal geometry");
            far=-1;for(int i=0;i<Dungeon.level.length();i++)if(free(i)&&Dungeon.level.distance(c,i)>12){far=i;break;}
            check(far>=0,"real distant other seat");
            for(Hero h:party.heroes()){h.HP=h.HT=500;h.belongings.armor=null;}
            java.lang.reflect.Field defense=Hero.class.getDeclaredField("defenseSkill");defense.setAccessible(true);defense.setInt(owner(),0);
            spinner.pos=c;owner().pos=near;peer().pos=far;
            Dungeon.level.mobs.add(spinner);Actor.add(spinner);spinner.postpone(1f);spinner.aggro(owner());party.refreshVision();
        }
        private static void due(Actor a){
            for(int n=0;n<4000&&driver.due()!=a;n++)TowerChaosSmoke.step();
            check(driver.due()==a,"actual native due "+a.getClass().getSimpleName());
        }
        private static void stepOwner(int cell){
            Hero h=owner();Actor.rebaseCoopActor(h,0f);due(h);party.refreshVision();
            driver.journal().snapshot(seat);driver.journal().snapshot(1-seat);
            long spent=h.actionSpendCount();
            check(party.inputs().submit(seat,party.inputs().lastSequence(seat)+1,party.inputs().epoch(),Kind.CELL,cell),"actual legal CELL owner");
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&h.pos==cell&&h.actionSpendCount()==spent+1,
                    "actual committed owner step cell="+cell+" got="+h.pos);
        }
        private static void observe(){
            due(spinner);int seen=owner().pos;float clock=Actor.absoluteTime()+spinner.cooldown();
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&Actor.absoluteTime()==clock&&spinner.cooldown()>0
                    &&sum()==0&&nativeMemory().getInt("coop_last_enemy_id")==owner().id()
                    &&nativeMemory().getInt("last_enemy_pos")==seen,
                    "original native observation and normal action before first web");
        }
        public static void primeWeb(){
            observe();stepOwner(moveCell);
            check(owner().pos==moveCell&&spinner.webPos()==landing,"original ray leads actual moving seat");
        }
        private static void castWeb(){
            due(spinner);int near=owner().pos,ph=peer().HP,hp=owner().HP;float clock=Actor.absoluteTime()+spinner.cooldown();
            long epoch=party.inputs().epoch();
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&Actor.absoluteTime()==clock&&spinner.cooldown()==0
                    &&nativeMemory().getInt("web_cooldown")==10&&sum()>= (rune?3:20)&&sum()<=(rune?9:60)
                    &&volume(landing)==(rune?3:20)&&party.inputs().epoch()>epoch
                    &&owner().pos==near&&owner().HP==hp&&peer().HP==ph,
                    "original zero-time non-damaging web, native lifetime and finite cooldown");
            for(int s=0;s<2;s++) {
                int[] hazards=driver.journal().snapshot(s).hazards();boolean projected=false;
                for(int n=0;n+1<hazards.length;n+=2)if(hazards[n]==landing&&(hazards[n+1]&32)!=0)projected=true;
                if(s==seat)check(projected,"actual owner can see original web mark");
                // Far peer still receives a committed frame, not hidden terrain.
            }
            System.out.println("PASS actual original zero-time web seat="+seat+" strength="+volume(landing)+" cooldown=10");
        }
        private static void trigger(){
            check(rune&&volume(landing)>0,"actual live non-blocking native RuneWeb");
            check(!Dungeon.level.solid[landing],"native RuneWeb remains non-blocking");
            spinner.postpone(50f);stepOwner(landing);
            Slow slow=owner().buff(Slow.class);
            check(volume(landing)==0&&slow!=null&&slow.cooldown()<=RuneWeb.SLOW_DURATION&&slow.cooldown()>0
                    &&peer().buff(Slow.class)==null&&owner().buff(Roots.class)==null,
                    "actual entering seat clears one RuneWeb, native slow only, other seat unaffected");
            System.out.println("PASS actual native RuneWeb entry seat="+seat+" slow="+slow.cooldown());
        }
        private static void switchSeat(){
            observe();Hero old=owner();owner().pos=far;peer().pos=moveCell;seat=1-seat;spinner.aggro(owner());party.refreshVision();
            due(spinner);check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&sum()==0
                    &&nativeMemory().getInt("coop_last_enemy_id")==owner().id()
                    &&nativeMemory().getInt("last_enemy_pos")==owner().pos
                    &&old.buff(Slow.class)==null,"actual target switch never extrapolates another seat's position");
        }
        private static void hidden(boolean downed){
            observe();
            Hero old=owner();int known=old.pos;
            if(downed)party.defeat(old);
            else{old.pos=moveCell;Buff.affect(old,Invisibility.class,20f);}
            spinner.aggro(old);party.refreshVision();
            due(spinner);
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&sum()==0
                    &&nativeMemory().getInt("last_enemy_pos")!=moveCell
                    &&old.buff(Poison.class)==null&&old.buff(Slow.class)==null,
                    "unseen/downed actual target cannot disclose new position or get native web/poison");
            if(!downed)check(nativeMemory().getInt("last_enemy_pos")==known||nativeMemory().getInt("last_enemy_pos")==-1,
                    "last known true position or cleared history");
            System.out.println("PASS actual native hidden/downed target has no false trajectory, seat="+seat+" downed="+downed);
        }
        static void warProtect(CoopParty p,WarBattleController battle)throws Exception{
            party=TowerChaosSmoke.party=p;driver=TowerChaosSmoke.driver=new CoopFloorDriver(p);
            TowerChaosSmoke.tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel)Dungeon.level;
            rune=true;
            for(int s=0;s<2;s++){
                Hero h=p.heroes()[s];int cell=-1;
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8)if(free(h.pos+off)){cell=h.pos+off;break;}
                check(cell>=0,"actual native protected War commander attack geometry");
                spinner=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.RuneSpinner();spinner.pos=cell;
                Dungeon.level.mobs.add(spinner);Actor.add(spinner);spinner.aggro(h);party.refreshVision();due(spinner);
                int hp=h.HP;
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&h.HP==hp&&h.buff(Poison.class)==null
                        &&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(h)==battle,
                        "actual native protected commander cannot be hit or poisoned");
                // Controlled web under immovable commander's current cell;
                // real Level.occupyCell must neither consume it nor apply Slow.
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(Blob.seed(h.pos,RuneWeb.STRENGTH,RuneWeb.class));
                int web=Blob.volumeAt(h.pos,RuneWeb.class);
                Dungeon.level.occupyCell(h);
                check(h.buff(Slow.class)==null&&Blob.volumeAt(h.pos,RuneWeb.class)==web,
                        "actual protected commander cannot trigger or consume RuneWeb");
                spinner.destroyWithoutRewards();
            }
            System.out.println("PASS actual two native War commander leases prevent Spinner control and poison");
        }
        private static void hitPoison(boolean mixed){
            Hero h=owner();int peerHP=peer().HP;
            if(mixed){Poison prior=Buff.affect(h,Poison.class);prior.set(20f);prior.postpone(30f);}
            boolean hit=false;
            for(int n=0;n<24;n++){
                due(spinner);int hp=h.HP;long taken=party.combatStats().run(seat).taken;
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native Spinner attack boundary");
                if(h.HP<hp&&spinner.state==spinner.FLEEING&&h.buff(Poison.class)!=null){
                    int healthLost=hp-h.HP;Poison poison=h.buff(Poison.class);
                    check(poison.responsibleChar(h)==(mixed?null:spinner)
                            &&party.combatStats().run(seat).taken-taken==healthLost
                            &&peer().HP==peerHP&&peer().buff(Poison.class)==null
                            &&(mixed?Integer.parseInt(poison.iconTextDisplay())>=7:Integer.parseInt(poison.iconTextDisplay())>=7
                            &&Integer.parseInt(poison.iconTextDisplay())<=8),
                            "actual native rolled poison duration and hostile/mixed provenance: "+poison.iconTextDisplay());
                    hit=true;break;
                }
            }
            check(hit,"real native probability eventually produced poison");
            spinner.postpone(60f);
            if(mixed)Actor.rebaseCoopActor(owner().buff(Poison.class),0f);
            System.out.println("PASS actual original native hit, hostile poison seat="+seat+" mixed="+mixed);
        }
        private static void tick(boolean mixed){
            Hero h=owner();Poison poison=h.buff(Poison.class);due(poison);
            int hp=h.HP,ph=peer().HP;
            long taken=party.combatStats().run(seat).taken,other=party.combatStats().run(seat).otherLoss;
            float damage=poison.nextTurnDamage()[0].damage();float clock=Actor.absoluteTime()+poison.cooldown();
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&Actor.absoluteTime()==clock
                    &&hp-h.HP==damage&&peer().HP==ph&&party.combatStats().run(seat).taken-taken==(mixed?0:damage)
                    &&party.combatStats().run(seat).otherLoss-other==(mixed?damage:0),
                    "actual native Poison tick uses only original victim, exact damage and actual source");
            System.out.println("PASS real scheduled original native poison tick="+damage+" seat="+seat+" mixed="+mixed);
        }
        private static void save(java.nio.file.Path path,boolean web)throws Exception{
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> levels=new java.util.HashMap<>();levels.put(Dungeon.depth,Dungeon.level);
            com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();
            b.put("game",Dungeon.coopGameBundle());b.put("peer",party.heroes()[1]);b.put("floor",Dungeon.level);
            b.put("party",party.checkpoint(levels));b.put("schedule",Actor.coopSchedule());b.put("driver",driver.checkpoint());
            b.put("rng",com.watabou.utils.Random.coopBaseState());b.put("actor",spinner.id());
            b.put("time",Actor.absoluteTime());b.put("clock",spinner.cooldown());
            b.put("target",nativeMemory().getInt("coop_last_enemy_id"));b.put("last",nativeMemory().getInt("last_enemy_pos"));
            b.put("webCd",nativeMemory().getInt("web_cooldown"));b.put("land",landing);
            b.put("web",web);
            if(web)b.put("volume",volume(landing));
            else {Poison poison=owner().buff(Poison.class);b.put("poison",poison.id());b.put("duration",poison.iconTextDisplay());b.put("poisonClock",poison.cooldown());}
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(b);}
        }
        private static void restore(java.nio.file.Path path)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle b=store.read();Dungeon.restoreCoopGameBundle(b.getBundle("game"));Hero companion=(Hero)b.get("peer");companion.enableIndependentQuickSlots();
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel floor=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel)b.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> levels=new java.util.HashMap<>();levels.put(Dungeon.depth,floor);
                Dungeon.installCoopRestoredLevel(floor,companion);party=TowerChaosSmoke.party=CoopParty.restoreCheckpoint(floor,Dungeon.hero,companion,b.getBundle("party"),b.getBundle("schedule"),levels);
                driver=TowerChaosSmoke.driver=new CoopFloorDriver(party,null,b.getBundle("driver"));TowerChaosSmoke.tower=floor;
                party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);com.watabou.utils.Random.restoreCoopBase(b.getLong("rng"));
                spinner=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Spinner)Actor.findById(b.getInt("actor"));landing=b.getInt("land");
                check(spinner!=null&&Actor.absoluteTime()==b.getFloat("time")&&spinner.cooldown()==b.getFloat("clock")
                        &&nativeMemory().getInt("coop_last_enemy_id")==b.getInt("target")&&nativeMemory().getInt("last_enemy_pos")==b.getInt("last")
                        &&nativeMemory().getInt("web_cooldown")==b.getInt("webCd"),"fresh JVM exact native spinner target memory and fractional clock");
                for(Hero h:party.heroes())h.HP=h.HT=500; // after native serialization validation
                if(b.getBoolean("web")){check(volume(landing)==b.getInt("volume"),"fresh JVM exact native web cell strength");trigger();}
                else{
                    Poison poison=owner().buff(Poison.class);
                    check(poison!=null&&poison.id()==b.getInt("poison")&&poison.responsibleChar(owner())==spinner
                            &&poison.iconTextDisplay().equals(b.getString("duration"))&&poison.cooldown()==b.getFloat("poisonClock"),
                            "fresh JVM exact original hostile poison actor, duration & timer");
                    tick(false);
                }
            }
        }
        private static void soloBoundary()throws Exception{
            com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.selectedClass=HeroClass.WARRIOR;
            Dungeon.seed=5006L;Dungeon.daily=Dungeon.dailyReplay=false;Dungeon.customSeedText="";
            Dungeon.init();Dungeon.branch=0;Dungeon.depth=1;
            Dungeon.installCoopInitialLevel(Dungeon.newLevel());
            check(CoopParty.active()==null,"actual solo ownership boundary");
            Hero h=Dungeon.hero;
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(Blob.seed(h.pos,RuneWeb.STRENGTH,RuneWeb.class));
            Dungeon.level.occupyCell(h);
            check(Blob.volumeAt(h.pos,RuneWeb.class)==0&&h.buff(Slow.class)!=null
                            &&h.buff(Slow.class).cooldown()==RuneWeb.SLOW_DURATION,
                    "native solo RuneWeb original trigger and exact duration unchanged");
            Poison poison=Buff.affect(h,Poison.class);poison.set(7f);poison.extend(2f);
            check(poison.iconTextDisplay().equals("9")&&poison.responsibleChar(h)==null,
                    "native solo ordinary unowned poison duration and attribution unchanged");
            System.out.println("PASS solo native Level occupancy RuneWeb and regular poison regression (headless)");
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0],type=args[2];seat=Integer.parseInt(args[1]);rune=!type.equals("ordinary");java.nio.file.Path path=Paths.get(args[3]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-runespinner-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("read"))restore(path);
                else if(mode.equals("solo"))soloBoundary();
                else{
                    boolean web=mode.startsWith("web")||mode.equals("switch")||mode.equals("hidden")||mode.equals("downed");prepare(seat,type,web);
                    if(mode.equals("switch"))switchSeat();
                    else if(mode.equals("hidden")||mode.equals("downed"))hidden(mode.equals("downed"));
                    else if(web){primeWeb();castWeb();if(mode.equals("web-write"))save(path,true);else if(rune&&!mode.equals("web-finite"))trigger();else{due(spinner);check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&spinner.cooldown()>0,"actual finite native ordinary web continuation");}}
                    else {boolean mixed=mode.equals("mixed");hitPoison(mixed);if(mode.equals("poison-write"))save(path,false);else tick(mixed);}
                }
            }finally{if(party!=null)party.close();Actor.clear();Dungeon.hero=null;Dungeon.level=null;}
        }
    }

    /** Actual RuneSpinner attack (not direct glyph.proc). A test-only RNG
     * selects a specific real 1% roll and original unfiltered nine-kind pool. */
    public static final class TowerRuneCurseSmoke {
        private static final Class<?>[] CURSES=com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph.curses;
        private static final class Roll extends java.util.Random {
            final float roll; final int pick; int rolls,picks;
            Roll(float roll,int pick){super(287153L);this.roll=roll;this.pick=pick;}
            private boolean at(String method){
                for(StackTraceElement e:Thread.currentThread().getStackTrace())
                    if(e.getClassName().equals("com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.RuneSpinner")
                            &&e.getMethodName().equals(method))return true;
                return false;
            }
            @Override public float nextFloat(){if(at("rollArmorCurse")){rolls++;return roll;}return super.nextFloat();}
            @Override public int nextInt(int bound){if(at("randomArmorCurse")){picks++;check(bound==CURSES.length,"full original pool, never narrowed");return pick;}return super.nextInt(bound);}
        }
        private static CoopParty party;private static CoopFloorDriver driver;
        private static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.RuneSpinner spinner;
        private static int seat,index;
        private static com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor armor,otherArmor;
        private static Hero owner(){return party.heroes()[seat];}
        private static Hero peer(){return party.heroes()[1-seat];}
        public static CoopParty networkParty(){return party;}
        public static int networkActor(){return spinner.id();}
        private static boolean free(int cell){return TowerRuneSpinnerSmoke.free(cell);}
        private static boolean near(int a,int b){return Dungeon.level.distance(a,b)==1;}
        private static com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph glyph(Class<?> type)throws Exception{
            return (com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph)type.getDeclaredConstructor().newInstance();
        }
        public static void prepare(int first,int kind,boolean existing,boolean ff,boolean suppress)throws Exception{
            seat=first;index=kind;TowerRuneSpinnerSmoke.prepare(first,"natural",false);
            party=TowerRuneSpinnerSmoke.party;driver=TowerRuneSpinnerSmoke.driver;
            spinner=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.RuneSpinner)TowerRuneSpinnerSmoke.spinner;
            Hero h=owner(),p=peer();int oldH=h.pos,oldP=p.pos,oldM=spinner.pos;
            // Real legal three-character geometry, dry owner and a peer in
            // original curse range but farther from the genuine attacker.
            int c=-1,a=-1,b=-1;
            outer:for(int i=0;i<Dungeon.level.length();i++){
                if(!free(i)||Dungeon.level.water[i]||Dungeon.level.heaps.get(i)!=null)continue;
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS4){
                    if(free(i+off)&&free(i-off)&&Dungeon.level.distance(i+off,i-off)==2){
                        boolean safe=true;
                        if(kind==0)for(int step:com.watabou.utils.PathFinder.NEIGHBOURS8){
                            int cell=i+step;
                            if(Dungeon.level.insideMap(cell)&&Dungeon.level.heaps.get(cell)!=null){safe=false;break;}
                        }
                        if(!safe)continue;
                        a=i;c=i+off;b=i-off;break outer;
                    }
                }
            }
            check(c>=0,"real native curse attack geometry kind="+kind+" old="+oldH+","+oldP+","+oldM);
            h.pos=a;p.pos=b;spinner.pos=c;h.HP=470;h.HT=500;p.HP=p.HT=500;
            // A controlled native door tile lets the actual passive Bulk
            // effect run even on a Tower layout without ordinary doors.
            if(kind==7)com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(a,
                    com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.OPEN_DOOR);
            // Isolate the real new Stench dose from any original floor gas.
            ToxicGas prior=(ToxicGas)Dungeon.level.blobs.get(ToxicGas.class);
            if(prior!=null)prior.fullyClear();
            armor=new com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor();
            otherArmor=new com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor();
            h.belongings.armor=armor;p.belongings.armor=otherArmor;
            armor.identify(false);otherArmor.identify(false);
            if(existing){armor.inscribe(glyph(CURSES[kind]));armor.cursed=true;}
            if(suppress)Buff.affect(h,MagicImmune.class,50f);
            if(ff){
                for(int slot=0;slot<2;slot++)check(party.inputs().submit(slot,party.inputs().lastSequence(slot)+1,
                        party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1),"actual mutual room consent");
                check(party.friendlyFire(),"both actual votes enable FF");
            }
            spinner.aggro(h);party.refreshVision();
            check(party.ownerOf(armor)==h&&party.ownerOf(otherArmor)==p,"two separate physical equipped armors");
        }
        private static void due(Actor a){TowerRuneSpinnerSmoke.due(a);}
        private static void effect(boolean ff,int priorHP,int priorHunger,long beforeTaken,int from,int peerCell,float baselineSpeed,int baselineStr,int initialGasVolume){
            Hero h=owner(),p=peer();
            check(p.pos==peerCell&&p.belongings.armor()==otherArmor&&otherArmor.glyph==null&&!otherArmor.cursed,
                    "actual curse never inscribes or moves other seat's physical armor/actor");
            switch(index){
                case 0:
                    Burning burn=h.buff(Burning.class);
                    check(burn!=null&&burn.responsibleChar(h)==h&&spinner.buff(Frost.class)!=null
                            &&(p.buff(Frost.class)!=null)==ff,"native AntiEntropy burns actual wearer, freezes enemy and only consenting teammate");break;
                case 1:
                    Ooze ooze=h.buff(Ooze.class);
                    check(ooze!=null&&ooze.provenOwner()==h&&ooze.iconTextDisplay().equals("10")
                            &&spinner.buff(Ooze.class)!=null&&spinner.buff(Ooze.class).provenOwner()==h
                            &&(p.buff(Ooze.class)!=null)==ff&&(!ff||p.buff(Ooze.class).provenOwner()==h),
                            "native Corrosion applies original half-duration and actual armor owner to enemy/self/consenting teammate");break;
                case 2:
                    check(h.pos!=from&&h.HP==priorHP&&party.combatStats().run(seat).taken==beforeTaken,
                            "native Displacement real owner teleport and zero defense damage");break;
                case 3:
                    long damage=party.combatStats().run(seat).taken-beforeTaken;
                    check(h.buff(Hunger.class).hunger()-priorHunger==40&&h.HP==priorHP+4-damage,
                            "native Metabolism exactly four HP versus 40 hunger on actual wearer: hp="+h.HP+" hungerDelta="+(h.buff(Hunger.class).hunger()-priorHunger));break;
                case 5:
                    ToxicGas gas=(ToxicGas)Dungeon.level.blobs.get(ToxicGas.class);
                    check(gas!=null&&gas.volume==initialGasVolume+250&&gas.cur[h.pos]==250&&gas.provenOwnerAt(h.pos)==h,
                            "native Stench exact 250 owned toxic cloud at actual wearer: gas="+gas+" volume="+(gas==null?-1:gas.volume)
                                    +" cell="+(gas==null?-1:gas.cur[h.pos])+" source="+(gas==null?null:gas.provenOwnerAt(h.pos)));break;
                case 7:
                    check(Math.abs(h.speed()/baselineSpeed-1f/3f)<.0001f,
                            "native Bulk door speed exactly one third for actual wearer: "+h.speed()+" / "+baselineSpeed);break;
                case 8:
                    check(armor.STRReq()-baselineStr==2,"native Leaden exact actual wearer armor STR +2");break;
                default:throw new AssertionError("unreviewed original glyph effect");
            }
        }
        private static void attack(String mode,boolean ff)throws Exception{
            Hero h=owner(),p=peer();boolean existing=mode.equals("existing");
            boolean suppress=mode.equals("suppressed")||mode.equals("random-mode");
            boolean miss=mode.equals("threshold");
            if(mode.equals("random-mode")){h.randomMode=true;p.randomMode=false;}
            // Compute passive baseline using same original physical armor/door
            // before the native effect (restore fixture glyph immediately).
            com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph saved=armor.glyph;
            armor.glyph=null;float speed=h.speed();int str=armor.STRReq();armor.glyph=saved;
            due(spinner);int hp=h.HP,hunger=h.buff(Hunger.class).hunger(),from=h.pos,peerCell=p.pos;
            int peerHunger=p.buff(Hunger.class).hunger();long taken=party.combatStats().run(seat).taken;
            ToxicGas priorGas=(ToxicGas)Dungeon.level.blobs.get(ToxicGas.class);
            int initialGasVolume=priorGas==null?0:priorGas.volume;
            if(index==5)check(Blob.volumeAt(h.pos,ToxicGas.class)==0,"isolated actual fresh Stench seed cell");
            Roll rng=new Roll(miss?.01f:.009f,index);
            com.watabou.utils.Random.pushGenerator(rng);
            try{check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&spinner.cooldown()==1f,"actual native RuneSpinner registered attack and original turn");}
            finally{com.watabou.utils.Random.popGenerator();}
            check(!com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph.forcedCurseProcPending(h)
                    &&!com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph.forcedCurseProcPending(p)
                    &&p.buff(Hunger.class).hunger()==peerHunger&&p.belongings.armor()==otherArmor&&!otherArmor.cursed,
                    "one-hit forced glyph mark never leaks to either seat or other physical armor");
            if(miss){
                check(rng.rolls==1&&rng.picks==0&&armor.glyph==null&&!armor.cursed,"exact native 1% threshold excludes .01");
            }else{
                Class<?> expected=mode.equals("random-mode")?
                        com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph.qualityPool(true,Dungeon.seed,3)[index]:CURSES[index];
                check(armor.glyph!=null&&armor.glyph.getClass()==expected&&armor.cursed
                        &&rng.rolls==(existing?0:1)&&rng.picks==(existing?0:1)
                        &&(!existing||armor.glyph==saved),
                        "actual original full unfiltered random curse or exact existing glyph object on actual armor");
                if(!suppress)effect(ff,hp,hunger,taken,from,peerCell,speed,str,initialGasVolume);
                else check(h.buff(Ooze.class)==null&&h.buff(Burning.class)==null
                        &&h.pos==from&&Blob.volumeAt(h.pos,ToxicGas.class)==0,
                        "native MagicImmune suppresses glyph procs including pending original choices; no gate admission");
            }
            System.out.println("PASS actual original RuneSpinner armor curse seat="+seat+" mode="+mode+" index="+index+" FF="+ff);
        }
        private static String gasGeometry(ToxicGas gas,Hero h){
            int cell=h.pos,w=Dungeon.level.width(),t=Dungeon.level.map[cell];
            StringBuilder info=new StringBuilder("width=").append(w)
                    .append(" position=").append(cell).append(" tile=").append(t)
                    .append(" terrainSolid=").append((com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.flags[t]
                            &com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.SOLID)!=0)
                    .append(" solid=").append(Dungeon.level.solid[cell])
                    .append(" passable=").append(Dungeon.level.passable[cell])
                    .append(" inside=").append(Dungeon.level.insideMap(cell))
                    .append(" area=").append(gas.area.left).append(",").append(gas.area.top)
                    .append(",").append(gas.area.right).append(",").append(gas.area.bottom)
                    .append(" volume=").append(gas.volume).append(" cellVolume=").append(gas.cur[cell])
                    .append(" gasId=").append(gas.id()).append(" cooldown=").append(gas.cooldown())
                    .append(" due=").append(driver.due()==gas).append(" otherBlobs=");
            for(Blob blob:Dungeon.level.blobs.values())if(blob!=gas&&blob.cur!=null&&blob.cur[cell]>0)
                info.append(blob.getClass().getSimpleName()).append(":").append(blob.cur[cell]).append(";");
            return info.toString();
        }
        private static void tickRestored(){
            Hero h=owner();spinner.postpone(50f);
            if(index==1){
                Ooze ooze=h.buff(Ooze.class);due(ooze);
                int hp=h.HP,turns=Integer.parseInt(ooze.iconTextDisplay());
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&ooze.provenOwner()==h
                        &&Integer.parseInt(ooze.iconTextDisplay())==turns-1&&hp-h.HP==1+Dungeon.scalingDepth()/5,
                        "actual restored Ooze native decay and self damage following original depth formula");
            }else if(index==5){
                ToxicGas gas=(ToxicGas)Dungeon.level.blobs.get(ToxicGas.class);
                System.out.println("STENCH restored geometry "+gasGeometry(gas,h));
                // Actual native environmental seeding after checkpoint restore,
                // before the already registered gas actor takes its first tick.
                // Force a disjoint source rather than relying on unordered
                // monster scheduling to reproduce the lost-bounds failure.
                int remote=-1;
                for(int c=0;c<Dungeon.level.length();c++)if(Dungeon.level.insideMap(c)
                        &&!Dungeon.level.solid[c]&&Dungeon.level.distance(c,h.pos)>8
                        &&gas.cur[c]==0){remote=c;break;}
                check(remote>=0,"actual distant legal environmental cloud source");
                int oldVolume=gas.volume,oldDose=gas.cur[h.pos];
                check(Blob.seed(remote,80,ToxicGas.class)==gas&&gas.volume==oldVolume+80
                        &&gas.cur[h.pos]==oldDose&&gas.cur[remote]==80&&gas.provenOwnerAt(h.pos)==h
                        &&gas.provenOwnerAt(remote)==null,"new actual native source preserves stored cells and provenance");
                check(gas.area.inside(Dungeon.level.cellToPoint(h.pos))
                        &&gas.area.inside(Dungeon.level.cellToPoint(remote)),
                        "restore then native seed retains complete positive native cloud bounds");
                due(gas);
                System.out.println("STENCH due geometry "+gasGeometry(gas,h));
                int hp=h.HP;check(gas.provenOwnerAt(h.pos)==h,"actual restored Stench current source");
                int shield=h.shielding(),cell=h.pos,vol=gas.cur[cell];boolean immune=h.isImmune(ToxicGas.class);
                CoopFloorDriver.Result result=driver.advanceOne();
                check(result==CoopFloorDriver.Result.ADVANCED&&hp-h.HP==1+Dungeon.scalingDepth()/5
                        &&gas.provenOwnerAt(h.pos)==h,"actual restored native gas actor evolves and harms its true wearer result="+result+" loss="+(hp-h.HP)+" expected="+(1+Dungeon.scalingDepth()/5)+" shield="+shield+"/"+h.shielding()+" immune="+immune+" pos="+cell+"/"+h.pos+" volume="+vol+"/"+gas.cur[h.pos]+" source="+gas.provenOwnerAt(h.pos)+" buffs="+h.buffs()+" geometry="+gasGeometry(gas,h));
            }
        }
        private static void revoke(){
            Hero h=owner(),p=peer();spinner.postpone(50f);
            int s=1-seat;
            check(party.inputs().submit(s,party.inputs().lastSequence(s)+1,party.inputs().epoch(),
                    Kind.FRIENDLY_FIRE_OFF,-1)&&!party.friendlyFire(),"actual room revocation");
            if(index==1){
                Ooze ooze=p.buff(Ooze.class);check(ooze!=null&&ooze.provenOwner()==h,"actual prior consenting armor ooze");
                due(ooze);int hp=p.HP,turns=Integer.parseInt(ooze.iconTextDisplay());
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&p.HP==hp
                        &&Integer.parseInt(ooze.iconTextDisplay())==turns-1,"actual previously consented Ooze ages without revoked friendly damage");
            }else if(index==5){
                ToxicGas gas=(ToxicGas)Dungeon.level.blobs.get(ToxicGas.class);
                for(int n=0;n<5&&gas.provenOwnerAt(p.pos)!=h;n++){due(gas);check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual owned native gas diffusion");}
                check(gas.provenOwnerAt(p.pos)==h,"actual original gas cloud expands to real teammate's cell");
                due(gas);int hp=p.HP;
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&p.HP==hp,"actual revoked friendly gas damage blocked while native cloud still present");
            }
            System.out.println("PASS actual owner curse persistent friendly effect revocation index="+index+" seat="+seat);
        }
        static void warProtect(CoopParty room,WarBattleController battle)throws Exception{
            party=TowerRuneSpinnerSmoke.party=TowerChaosSmoke.party=room;
            driver=TowerRuneSpinnerSmoke.driver=TowerChaosSmoke.driver=new CoopFloorDriver(room);
            TowerChaosSmoke.tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel)Dungeon.level;
            for(int s=0;s<2;s++){
                Hero h=room.heroes()[s];com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor equipped=
                        new com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor();
                h.belongings.armor=equipped;equipped.identify(false);
                int c=-1;for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8)if(free(h.pos+off)){c=h.pos+off;break;}
                check(c>=0,"actual native protected commander fixture attack geometry");
                spinner=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.RuneSpinner();spinner.pos=c;
                Dungeon.level.mobs.add(spinner);Actor.add(spinner);spinner.aggro(h);party.refreshVision();due(spinner);
                Roll rng=new Roll(.009f,1);int hp=h.HP;
                com.watabou.utils.Random.pushGenerator(rng);
                try{check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual protected commander native actor boundary");}
                finally{com.watabou.utils.Random.popGenerator();}
                check(h.HP==hp&&equipped.glyph==null&&!equipped.cursed&&rng.rolls==0&&rng.picks==0
                        &&h.buff(Ooze.class)==null&&!com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph.forcedCurseProcPending(h)
                        &&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.source(h)==battle,
                        "actual War-protected armor cannot be inscribed or given curse proc");
                spinner.destroyWithoutRewards();
            }
            System.out.println("PASS actual both War commander leases protect physical armor from RuneSpinner native curse");
        }
        private static void save(java.nio.file.Path path)throws Exception{
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> levels=new java.util.HashMap<>();levels.put(Dungeon.depth,Dungeon.level);
            com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();b.put("game",Dungeon.coopGameBundle());b.put("peer",party.heroes()[1]);b.put("floor",Dungeon.level);
            b.put("party",party.checkpoint(levels));b.put("schedule",Actor.coopSchedule());b.put("driver",driver.checkpoint());b.put("rng",com.watabou.utils.Random.coopBaseState());
            b.put("spinner",spinner.id());b.put("time",Actor.absoluteTime());b.put("clock",spinner.cooldown());
            if(index==1){Ooze ooze=owner().buff(Ooze.class);b.put("ooze",ooze.id());b.put("effectClock",ooze.cooldown());}
            if(index==5){ToxicGas gas=(ToxicGas)Dungeon.level.blobs.get(ToxicGas.class);
                System.out.println("STENCH save geometry "+gasGeometry(gas,owner()));
                b.put("gas",gas.id());b.put("volume",gas.volume);b.put("effectClock",gas.cooldown());}
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(b);}
        }
        private static void restore(java.nio.file.Path path)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle b=store.read();Dungeon.restoreCoopGameBundle(b.getBundle("game"));Hero companion=(Hero)b.get("peer");companion.enableIndependentQuickSlots();
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel floor=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel)b.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> levels=new java.util.HashMap<>();levels.put(Dungeon.depth,floor);
                Dungeon.installCoopRestoredLevel(floor,companion);party=TowerRuneSpinnerSmoke.party=TowerChaosSmoke.party=CoopParty.restoreCheckpoint(floor,Dungeon.hero,companion,b.getBundle("party"),b.getBundle("schedule"),levels);
                driver=TowerRuneSpinnerSmoke.driver=TowerChaosSmoke.driver=new CoopFloorDriver(party,null,b.getBundle("driver"));TowerChaosSmoke.tower=floor;
                party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);com.watabou.utils.Random.restoreCoopBase(b.getLong("rng"));
                spinner=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.RuneSpinner)Actor.findById(b.getInt("spinner"));
                armor=owner().belongings.armor();otherArmor=peer().belongings.armor();
                check(spinner!=null&&Actor.absoluteTime()==b.getFloat("time")&&spinner.cooldown()==b.getFloat("clock")
                        &&armor.cursed&&armor.glyph.getClass()==CURSES[index]&&otherArmor.glyph==null
                        &&!otherArmor.cursed&&party.ownerOf(armor)==owner()
                        &&!com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph.forcedCurseProcPending(owner()),
                        "fresh JVM exact curse, equipment ownership and native actor clock without leaked forced marker");
                if(index==1){Ooze ooze=owner().buff(Ooze.class);check(ooze!=null&&ooze.id()==b.getInt("ooze")&&ooze.provenOwner()==owner()&&ooze.cooldown()==b.getFloat("effectClock"),"durable original Ooze armor owner and native clock");}
                if(index==5){ToxicGas gas=(ToxicGas)Dungeon.level.blobs.get(ToxicGas.class);
                    check(gas!=null&&gas.id()==b.getInt("gas")&&gas.volume==b.getInt("volume")&&gas.provenOwnerAt(owner().pos)==owner()&&gas.cooldown()==b.getFloat("effectClock"),"durable native toxic gas source, volume and native clock");}
                for(Hero h:party.heroes())h.HP=h.HT=500; // after exact native checkpoint verification
                tickRestored();
                System.out.println("PASS fresh JVM original RuneSpinner cursed physical armor and subsequent actual tick seat="+seat+" index="+index);
            }
        }
        private static void solo()throws Exception{
            com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.selectedClass=HeroClass.WARRIOR;
            Dungeon.seed=5006L;Dungeon.daily=Dungeon.dailyReplay=false;Dungeon.customSeedText="";
            Dungeon.init();Dungeon.branch=0;Dungeon.depth=1;Dungeon.installCoopInitialLevel(Dungeon.newLevel());
            Hero h=Dungeon.hero;h.HP=h.HT=500;
            com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor a=new com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor();
            h.belongings.armor=a;a.identify(false);int base=a.STRReq();
            java.lang.reflect.Field defense=Hero.class.getDeclaredField("defenseSkill");defense.setAccessible(true);defense.setInt(h,0);
            int c=-1;
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){int cell=h.pos+off;
                if(Dungeon.level.insideMap(cell)&&Dungeon.level.passable[cell]&&Actor.findChar(cell)==null){c=cell;break;}}
            check(c>=0&&CoopParty.active()==null,"actual legacy single-player ownership and legal attack geometry");
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.RuneSpinner mob=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.RuneSpinner();
            mob.pos=c;Dungeon.level.mobs.add(mob);Actor.add(mob);
            Roll rng=new Roll(.009f,8);com.watabou.utils.Random.pushGenerator(rng);
            try{check(mob.attack(h),"actual original solo attack resolution (headless direct attack)");}
            finally{com.watabou.utils.Random.popGenerator();}
            check(a.glyph!=null&&a.glyph.getClass()==CURSES[8]&&a.cursed&&a.STRReq()==base+2
                    &&rng.rolls==1&&rng.picks==1&&!com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph.forcedCurseProcPending(h),
                    "legacy host target original full random curse selection and Leaden native effect unchanged");
            System.out.println("PASS actual native solo direct RuneSpinner attack and original curse outcome");
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];seat=Integer.parseInt(args[1]);index=Integer.parseInt(args[2]);boolean ff=Boolean.parseBoolean(args[3]);java.nio.file.Path path=Paths.get(args[4]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-rune-curse-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("read"))restore(path);
                else if(mode.equals("solo"))solo();
                else{prepare(seat,index,mode.equals("existing"),ff,mode.equals("suppressed")||mode.equals("random-mode"));
                    attack(mode,ff);if(mode.equals("write"))save(path);else if(mode.equals("revoke"))revoke();}
            }finally{if(party!=null)party.close();Actor.clear();Dungeon.hero=null;Dungeon.level=null;}
        }
    }

    public static final class TowerMultiplicitySmoke {
        private static final Class<?> CURSE=com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Multiplicity.class;
        private static final class Roll extends java.util.Random {
            final boolean mirror; int branch,pool,roll;
            Roll(boolean mirror){super(278L);this.mirror=mirror;}
            boolean at(String type,String method){
                for(StackTraceElement e:Thread.currentThread().getStackTrace())
                    if(e.getClassName().endsWith("."+type)&&e.getMethodName().equals(method))return true;
                return false;
            }
            @Override public float nextFloat(){
                if(at("RuneSpinner","rollArmorCurse")){roll++;return .009f;}
                return super.nextFloat();
            }
            @Override public int nextInt(int bound){
                if(at("RuneSpinner","randomArmorCurse")){
                    check(bound==TowerRuneCurseSmoke.CURSES.length,"full native curse pool");pool++;return 4;
                }
                if(at("Multiplicity","proc")&&bound==2&&branch==0){branch++;return mirror?0:1;}
                return super.nextInt(bound);
            }
        }
        private static int seat; private static boolean mirror,fractional;
        private static CoopParty party; private static CoopFloorDriver driver;
        private static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.RuneSpinner source;
        private static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob copy;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless> BLESS=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless.class;
        public static void prepare(int s,boolean existing)throws Exception{
            seat=s;TowerRuneCurseSmoke.prepare(s,4,existing,false,false);
            party=TowerRuneCurseSmoke.party;driver=TowerRuneCurseSmoke.driver;source=TowerRuneCurseSmoke.spinner;
            // Original curse needs at least one unoccupied spawn neighbor.
            // Use real dry legal geometry with a shared line of sight.
            int center=-1,attacker=-1,peer=-1;
            outer:for(int i=0;i<Dungeon.level.length();i++)if(TowerRuneCurseSmoke.free(i)&&!Dungeon.level.water[i]){
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS4)
                    if(TowerRuneCurseSmoke.free(i+off)&&TowerRuneCurseSmoke.free(i-off)){
                        int eligible=0;
                        for(int step:com.watabou.utils.PathFinder.NEIGHBOURS8)
                            if(TowerRuneCurseSmoke.free(i+step)&&step!=off&&step!=-off)eligible++;
                        if(eligible>=2){center=i;attacker=i+off;peer=i-off;break outer;}
                    }
            }
            check(center>=0,"actual native spawn space for both Multiplicity outcomes");
            party.heroes()[seat].pos=center;party.heroes()[1-seat].pos=peer;source.pos=attacker;
            source.aggro(party.heroes()[seat]);party.refreshVision();
        }
        public static CoopParty networkParty(){return party;}
        public static int networkActor(){return source.id();}
        public static int[] originalMobs(){return Dungeon.level.mobs.stream().mapToInt(Actor::id).toArray();}
        private static void proveCopy() {
            Hero h=party.heroes()[seat],p=party.heroes()[1-seat];
            check(copy!=source&&copy.id()!=source.id()&&Actor.findById(source.id())==source
                    &&Actor.findById(copy.id())==copy&&Actor.findChar(copy.pos)==copy
                    &&Dungeon.level.mobs.contains(copy)&&copy.HP==copy.HT,
                    "native new mob registration, cell occupancy, HP and distinct identity");
            check(h.belongings.armor().glyph.getClass()==CURSE&&h.belongings.armor().cursed
                    &&p.belongings.armor().glyph==null&&party.ownerOf(h.belongings.armor())==h,
                    "actual physical wearer only");
            if(mirror){
                check(copy instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage
                        &&((CoopParty.OwnedSummon)copy).summonOwner()==h
                        &&copy.alignment==Char.Alignment.ALLY&&copy.HT==1,
                        "native MirrorImage bound to actual seat, not host");
            }else{
                check(copy.getClass()==source.getClass()&&copy.alignment==Char.Alignment.ENEMY
                        &&copy.buff(BLESS)!=null&&source.buff(BLESS)!=null
                        &&copy.buff(BLESS)!=source.buff(BLESS)
                        &&copy.buff(BLESS).id()!=source.buff(BLESS).id()
                        &&Actor.findById(copy.buff(BLESS).id())==copy.buff(BLESS)
                        &&Actor.findById(source.buff(BLESS).id())==source.buff(BLESS)
                        &&copy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PinCushion.class)==null
                        &&source.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PinCushion.class)!=null
                        &&source.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PinCushion.class).getStuckItems().size()==1,
                        "actual clone retains native independent buff, hostile identity and actor registration");
            }
        }
        private static void trigger(boolean existing)throws Exception{
            Buff.affect(source,BLESS,20f);
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone projectile=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone();
            Buff.affect(source,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PinCushion.class).stick(projectile);
            if(fractional)Actor.rebaseCoopActor(source,2.375f); // controlled test actor deadline, actual original attack below
            source.HP=Math.max(1,source.HT/2);
            TowerRuneCurseSmoke.due(source);
            float clock=Actor.absoluteTime()+source.cooldown(),before=Actor.now();
            com.watabou.utils.Bundle schedule=Actor.coopSchedule().getBundle("actors");
            float min=Float.MAX_VALUE;
            for(String key:schedule.getKeys())min=Math.min(min,schedule.getBundle(key).getFloat("time"));
            min=(int)min;
            float sourceTime=schedule.getBundle(Integer.toString(source.id())).getFloat("time");
            float buffTime=schedule.getBundle(Integer.toString(source.buff(BLESS).id())).getFloat("time");
            java.util.Set<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob> previous=new java.util.HashSet<>(Dungeon.level.mobs);
            Roll rng=new Roll(mirror);
            com.watabou.utils.Random.pushGenerator(rng);
            try{check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native attack triggers Multiplicity");}
            finally{com.watabou.utils.Random.popGenerator();}
            java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob> added=new java.util.ArrayList<>();
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:Dungeon.level.mobs)
                if(!previous.contains(mob))added.add(mob);
            check(added.size()==1&&rng.branch==1&&rng.pool==(existing?0:1)&&rng.roll==(existing?0:1),
                    "exact one original branch and one copy, native full unfiltered curse draw: added="+added.size()+" branch="+rng.branch+" pool="+rng.pool+" roll="+rng.roll+" glyph="+party.heroes()[seat].belongings.armor().glyph);
            copy=added.get(0);proveCopy();
            check(source.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PinCushion.class).getStuckItems().get(0)==projectile,
                    "original native stuck projectile identity not duplicated or dropped");
            check(Math.abs(Actor.absoluteTime()-clock)<.0001f&&Actor.now()==sourceTime&&Actor.now()>=before
                    &&Math.abs(source.cooldown()-1f)<.0001f&&source.HP<source.HT,
                    "source attack and shared clock conserved");
            if(!mirror)check(Math.abs(copy.cooldown()-(sourceTime-min))<.0001f
                            &&Math.abs(copy.buff(BLESS).cooldown()-(buffTime-min))<.0001f,
                    "exact original whole-turn-normalized copied native deadlines without global rebase");
            else check(copy.cooldown()==0f&&copy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage.MirrorInvis.class)!=null,
                    "original zero-delay image and native invisibility");
            System.out.println("PASS actual native Multiplicity branch seat="+seat+" mirror="+mirror+" source="+source.id()+" clone="+copy.id()+" clock="+clock+" cloneDue="+copy.cooldown());
        }
        private static void save(java.nio.file.Path path)throws Exception{
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> levels=new java.util.HashMap<>();levels.put(Dungeon.depth,Dungeon.level);
            com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();b.put("game",Dungeon.coopGameBundle());b.put("peer",party.heroes()[1]);b.put("floor",Dungeon.level);
            b.put("party",party.checkpoint(levels));b.put("schedule",Actor.coopSchedule());b.put("driver",driver.checkpoint());b.put("rng",com.watabou.utils.Random.coopBaseState());
            b.put("source",source.id());b.put("copy",copy.id());b.put("time",Actor.absoluteTime());
            b.put("copyClock",copy.cooldown());b.put("sourceClock",source.cooldown());
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(b);}
        }
        private static void actCopy(){
            source.postpone(50f);TowerRuneCurseSmoke.due(copy);
            float next=Actor.absoluteTime()+copy.cooldown();
            int id=copy.id(), sourceID=source.id();int oldCell=copy.pos;
            // Keep the saved actor real. Test fixture supplies HP only after
            // exact save validation; no gear or native action bypass.
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&Actor.absoluteTime()==next
                    &&Actor.findById(sourceID)==source
                    &&(Actor.findById(id)==copy?copy.cooldown()>0||copy.pos!=oldCell:!copy.isAlive()),
                    "actual new native actor independently spends or resolves its original action");
        }
        private static void restore(java.nio.file.Path path)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle b=store.read();Dungeon.restoreCoopGameBundle(b.getBundle("game"));Hero companion=(Hero)b.get("peer");companion.enableIndependentQuickSlots();
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel floor=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel)b.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> levels=new java.util.HashMap<>();levels.put(Dungeon.depth,floor);
                Dungeon.installCoopRestoredLevel(floor,companion);party=TowerRuneSpinnerSmoke.party=TowerChaosSmoke.party=CoopParty.restoreCheckpoint(floor,Dungeon.hero,companion,b.getBundle("party"),b.getBundle("schedule"),levels);
                driver=TowerRuneSpinnerSmoke.driver=TowerChaosSmoke.driver=new CoopFloorDriver(party,null,b.getBundle("driver"));TowerChaosSmoke.tower=floor;
                party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);com.watabou.utils.Random.restoreCoopBase(b.getLong("rng"));
                source=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.RuneSpinner)Actor.findById(b.getInt("source"));
                copy=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)Actor.findById(b.getInt("copy"));
                check(copy!=null&&source!=null&&Actor.absoluteTime()==b.getFloat("time")&&copy.cooldown()==b.getFloat("copyClock")&&source.cooldown()==b.getFloat("sourceClock"),"fresh JVM exact native actor IDs and deadlines");
                proveCopy();
                for(Hero h:party.heroes())h.HP=h.HT=500;
                actCopy();System.out.println("PASS fresh JVM actual independent Multiplicity actor seat="+seat+" mirror="+mirror);
            }
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];seat=Integer.parseInt(args[1]);mirror=Boolean.parseBoolean(args[2]);fractional=mode.contains("fractional");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-multiplicity-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("read"))restore(Paths.get(args[3]));
                else{boolean existing=!mode.equals("new");prepare(seat,existing);trigger(existing);
                    if(mode.startsWith("write"))save(Paths.get(args[3]));else actCopy();}
            }finally{if(party!=null)party.close();Actor.clear();Dungeon.hero=null;Dungeon.level=null;}
        }
    }

    public static final class TowerOvergrowthSmoke {
        private static final class Roll extends java.util.Random {
            final float seedRoll;final boolean poison;int seedDraws,curseDraws;
            Roll(float seedRoll,boolean poison){super(8742L);this.seedRoll=seedRoll;this.poison=poison;}
            private boolean at(String type,String method){
                for(StackTraceElement e:Thread.currentThread().getStackTrace())
                    if(e.getClassName().endsWith("."+type)&&e.getMethodName().equals(method))return true;
                return false;
            }
            @Override public float nextFloat(){
                if(at("RuneSpinner","rollArmorCurse"))return .009f;
                if(at("Generator","randomDefaultSeedForCoop")&&at("Random","chances")){seedDraws++;return seedRoll;}
                return super.nextFloat();
            }
            @Override public int nextInt(int bound){
                if(at("RuneSpinner","randomArmorCurse")){
                    check(bound==TowerRuneCurseSmoke.CURSES.length,"complete native curse selection");
                    curseDraws++;return 6;
                }
                if(at("Spinner","applyPoisonOnHit")&&bound==2)return poison?0:1;
                return super.nextInt(bound);
            }
        }
        private static int seat,index;private static boolean ff,warden,randomMode,mixed,peerRandom;
        private static CoopParty party;private static CoopFloorDriver driver;
        private static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.RuneSpinner spinner;
        private static Hero h(){return party.heroes()[seat];}
        private static Hero p(){return party.heroes()[1-seat];}
        public static CoopParty networkParty(){return party;}
        public static int networkActor(){return spinner.id();}
        public static void prepare(int s,boolean existing,boolean friendly)throws Exception{
            seat=s;ff=friendly;
            TowerRuneCurseSmoke.prepare(s,6,existing,friendly,false);
            party=TowerRuneCurseSmoke.party;driver=TowerRuneCurseSmoke.driver;spinner=TowerRuneCurseSmoke.spinner;
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire fire=(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire)Dungeon.level.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class);
            if(fire!=null)fire.fullyClear();
        }
        private static void configure(){
            if(warden){h().heroClass=HeroClass.HUNTRESS;h().subClass=HeroSubClass.WARDEN;}
            if(randomMode){h().randomMode=true;p().randomMode=false;}else if(peerRandom){h().randomMode=false;p().randomMode=true;}
            if(index==10){Buff.prolong(h(),Weakness.class,50f);Buff.prolong(p(),Weakness.class,50f);}
            
        }
        private static void verify(int priorCell,int peerCell){
            Hero h=h(),p=p();
            check(p.pos==peerCell&&p.belongings.armor().glyph==null&&!p.belongings.armor().cursed
                    &&h.belongings.armor().glyph instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Overgrowth
                    &&h.belongings.armor().cursed&&party.ownerOf(h.belongings.armor())==h
                    &&(!warden||h.subClass==HeroSubClass.WARDEN),
                    "original actual wearer only and original Warden restored");
            switch(index){
                case 1:{
                    com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Health health=h.buff(com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Health.class);
                    check(health!=null&&health.iconTextDisplay().equals(Integer.toString(h.HT))
                            &&p.buff(com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Health.class)==null
                            &&h.buff(Healing.class)==null,"native Sungrass Health vs Warden bonus, actual wearer only");break;
                }
                case 2:check(h.pos!=priorCell,"native Fadeleaf relocates actual owner, not other seat/floor");break;
                case 3:check(spinner.buff(Frost.class)!=null&&(p.buff(Frost.class)!=null)==ff
                        &&Blob.volumeAt(priorCell,com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class)==0
                        &&h.buff(FrostImbue.class)==null,
                        "native Icecap original radius, self heat extinguished, no Warden bonus, teammate only consent");break;
                case 4:{
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire fire=(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire)Dungeon.level.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class);
                    check(fire!=null&&fire.cur[h.pos]==2&&fire.provenOwnerAt(h.pos)==h&&h.buff(FireImbue.class)==null,
                            "native original Firebloom dose 2 and exact armor wearer source");break;
                }
                case 5:{
                    Poison poison=h.buff(Poison.class);
                    check(poison!=null&&poison.responsibleChar(h)==(mixed?null:h)
                            &&p.buff(Poison.class)==null&&h.buff(ToxicImbue.class)==null,
                            "native Sorrowmoss source (or truthful actual mixed Spinner poison), no Warden benefit");break;
                }
                case 6:check(h.buff(com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle.TimeBubble.class)!=null
                        &&h.buff(com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle.TimeBubble.class).remainingTurns()==7f
                        &&p.buff(com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle.TimeBubble.class)==null
                        &&h.buff(Haste.class)==null,"native original personal 7-turn TimeBubble, no Warden haste");break;
                case 7:check(h.buff(Blindness.class)!=null&&h.buff(Cripple.class)!=null&&h.buff(Invisibility.class)==null
                        &&p.buff(Blindness.class)==null&&p.buff(Cripple.class)==null,"native Blindweed owner debuffs, no Warden invisibility");break;
                case 8:check(h.buff(Vertigo.class)!=null&&h.buff(Levitation.class)==null&&p.buff(Vertigo.class)==null,"native Stormvine actual Vertigo, no Warden levitation");break;
                case 9:{
                    com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot.Armor root=h.buff(com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot.Armor.class);
                    check(root!=null&&root.getLevel()>0&&root.getLevel()<=h.HT
                            &&p.buff(com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot.Armor.class)==null
                            &&h.buff(Barkskin.class)==null,"native Earthroot armor and actual absorbed incoming damage, no Warden Barkskin");break;
                }
                case 10:check(h.buff(Weakness.class)==null&&p.buff(Weakness.class)!=null&&h.buff(BlobImmunity.class)==null,"native Mageroyal cures only wearer, no Warden gas immunity");break;
                case 11:check(h.buff(Bless.class)!=null&&p.buff(Bless.class)==null&&h.buff(Recharging.class)==null,"native Starflower blessing on wearer only, no Warden recharge");break;
                default:throw new AssertionError("invalid actual original default seed index");
            }
        }
        private static void run(boolean existing)throws Exception{
            configure();TowerRuneCurseSmoke.due(spinner);
            if(index==3){
                // Isolate the real native counter-element: seed after all
                // fixture waits so only this actual attack can extinguish it.
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire fire=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.seedFromCast(h().pos,2,h());
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(fire);fire.postpone(20f);
                check(Blob.volumeAt(h().pos,com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class)==2,"actual live Fire before Icecap");
            }
            int cell=h().pos,other=p().pos;
            float[] weights=com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.SEED.defaultProbs;
            check(weights.length==12&&weights[0]==0&&weights[11]==1,"complete original default native seed pool incl zero Rotberry");
            float sum=0,start=0;
            for(int i=0;i<weights.length;i++){if(i<index)start+=weights[i];sum+=weights[i];}
            float seedRoll=(randomMode||peerRandom)?.93f:(start+weights[index]/2f)/sum;
            Roll rng=new Roll(seedRoll,mixed);
            com.watabou.utils.Random.pushGenerator(rng);
            try{check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&spinner.cooldown()==1f,"actual native RuneSpinner attack with exact original turn");}
            finally{com.watabou.utils.Random.popGenerator();}
            check(rng.seedDraws==1&&rng.curseDraws==(existing?0:1)&&!com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph.forcedCurseProcPending(h()),
                    "one native unchanged default seed draw, no forced curse leakage");
            verify(cell,other);
            System.out.println("PASS actual native Overgrowth seat="+seat+" seed="+index+" Warden="+warden+" randomMode="+randomMode+" mixed="+mixed+" FF="+ff);
        }
        private static void restored(java.nio.file.Path path)throws Exception{
            TowerRuneCurseSmoke.seat=seat;TowerRuneCurseSmoke.index=6;
            TowerRuneCurseSmoke.restore(path);
            party=TowerRuneCurseSmoke.party;driver=TowerRuneCurseSmoke.driver;spinner=TowerRuneCurseSmoke.spinner;
            spinner.postpone(50f);Hero hero=h();
            if(index==4){
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire fire=(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire)Dungeon.level.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class);
                check(fire!=null&&fire.cur[hero.pos]==2&&fire.provenOwnerAt(hero.pos)==hero,"fresh JVM signed native Overgrowth fire dose");
                TowerRuneCurseSmoke.due(fire);
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&hero.buff(Burning.class)!=null
                        &&hero.buff(Burning.class).responsibleChar(hero)==hero,"real restored native Fire actor applies actual wearer Burning");
            }else if(index==5){
                Poison poison=hero.buff(Poison.class);
                check(poison!=null&&poison.responsibleChar(hero)==hero,"fresh JVM exact native Sorrowmoss owner");
                TowerRuneCurseSmoke.due(poison);int hp=hero.HP;
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&hero.HP<hp
                        &&poison.responsibleChar(hero)==hero,"native restored Poison tick and wearer source");
            }else if(index==6){
                com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle.TimeBubble bubble=hero.buff(com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle.TimeBubble.class);
                check(bubble!=null&&bubble.remainingTurns()==7f&&p().buff(com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle.TimeBubble.class)==null,
                        "fresh JVM actual wearer native private TimeBubble");
                TowerChaosSmoke.due(seat);
                long peerSpends=p().actionSpendCount();
                check(party.inputs().submit(seat,party.inputs().lastSequence(seat)+1,party.inputs().epoch(),Kind.WAIT,-1)
                        &&driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&bubble.remainingTurns()<7f
                        &&p().actionSpendCount()==peerSpends,"native actual solo wearer WAIT progresses only its bubble");
            }
            System.out.println("PASS fresh JVM native Overgrowth subsequent actual effect seat="+seat+" seed="+index);
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];seat=Integer.parseInt(args[1]);index=Integer.parseInt(args[2]);ff=Boolean.parseBoolean(args[3]);
            warden=mode.equals("warden");randomMode=mode.equals("random-mode");mixed=mode.equals("mixed");peerRandom=mode.equals("peer-random");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-overgrowth-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("read"))restored(Paths.get(args[4]));
                else{boolean existing=!mode.equals("new");prepare(seat,existing,ff);run(existing);
                    if(mode.equals("write"))TowerRuneCurseSmoke.save(Paths.get(args[4]));}
            }
            finally{if(party!=null)party.close();Actor.clear();Dungeon.hero=null;Dungeon.level=null;}
        }
    }

}
