package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.badlogic.gdx.utils.JsonReader;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShielding;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import java.nio.file.*;
import java.util.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.act;

/** Real original-engine unknown-rune paths. Test objects live in an ordinary
 * generated floor's real inventories; neither the authority nor wire is mocked. */
public final class CoopUnknownScrollSmoke {
    static Scroll source(CoopGeneratedRun r,Hero reader,String family)throws Exception{
        // Isolated run: reset native rune knowledge before constructing any
        // fixture scroll, including those sometimes known by starting classes.
        Scroll.initLabels();
        Class<? extends Scroll> cls=Class.forName("com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOf"+family).asSubclass(Scroll.class);
        Scroll scroll=cls.getDeclaredConstructor().newInstance();
        check(scroll.quantity(3).collect(reader.belongings.backpack),"physical unknown source");
        scroll=reader.belongings.getItem(cls);
        check(!scroll.isKnown(),"actual native rune unknown");
        int handle=handle(r,reader,scroll),slot=r.party.slotOf(reader);
        CoopWorldJournal.Frame own=r.driver.journal().snapshot(slot),mate=r.driver.journal().snapshot(1-slot);
        boolean projected=false;
        for(CoopWorldJournal.InventoryItem item:own.inventory)if(item.handle==handle){
            projected=true;
            check(item.unknownScrollAllowed&&!item.directScrollAllowed&&!item.targetScrollAllowed&&item.knownType==null,"uniform unknown rune action");
        }
        check(projected&&own.pendingScrollToken==0&&mate.pendingScrollToken==0,"no pending selector before actual reading");
        for(CoopWorldJournal.InventoryItem item:mate.inventory)check(item.handle!=handle,"foreign private handle");
        validate(r);
        return scroll;
    }
    static Item target(Hero reader,String family){
        Item item;
        if(family.equals("Transmutation"))item=new PotionOfHealing().quantity(2);
        else if(family.equals("RemoveCurse")){
            item=new Shortsword();item.cursed=true;
            for(java.util.LinkedHashMap<Talent,Integer> t:reader.talents)t.remove(Talent.ETERNAL_CURSE);
            java.util.LinkedHashMap<Talent,Integer> t=new java.util.LinkedHashMap<>();t.put(Talent.ETERNAL_CURSE,0);reader.talents.add(t);
            check(reader.pointsNegative(Talent.ETERNAL_CURSE)==2,"native two-unit negative talent");
        }else{
            item=new RingOfHaste();
            if(family.equals("Upgrade"))item.identify(false);
        }
        check(item.collect(reader.belongings.backpack),"actual owned target");
        return item;
    }
    static boolean targeted(String family){
        return Arrays.asList("Upgrade","Identify","RemoveCurse","Transmutation").contains(family);
    }
    static void validate(CoopGeneratedRun r){
        for(int slot=0;slot<2;slot++)CoopNativeClient.validateFrame(
                new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(slot),true,r.party.inputs().lastSequence(slot))),slot);
    }
    static int begin(CoopGeneratedRun r,Hero reader,String family,Scroll scroll,Item target)throws Exception{
        int who=r.party.slotOf(reader),handle=handle(r,reader,scroll),before=scroll.quantity();
        if(target!=null){
            act(r,reader,Kind.READ_TARGET_SCROLL,handle,handle(r,reader,target),false);
            check(scroll.quantity()==before&&!scroll.isKnown(),"unknown forged target cannot reveal rune or consume");
        }
        CoopConsumableSmoke.waitDue(r,reader);
        float due=Actor.absoluteTime()+reader.cooldown();
        act(r,reader,Kind.READ_SCROLL,handle,0,true);
        check(scroll.isKnown(),"actual read discovers the rune");
        int units=family.equals("RemoveCurse")?2:1;
        check(scroll.quantity()==before-units,"exact committed physical source units");
        CoopWorldJournal.Frame own=r.driver.journal().snapshot(who),mate=r.driver.journal().snapshot(1-who);
        check(own.event.kind==Kind.READ_SCROLL&&own.event.targetId==-1&&mate.event.targetId==-1,"anonymous public read receipt");
        validate(r);
        if(!targeted(family)){
            check(own.pendingScrollToken==0&&mate.pendingScrollToken==0,"direct effect no selector");
            if(!family.equals("Teleportation"))check(Math.abs(own.player(who).recoveryEnd-due-1)<.001f,"one native direct read");
            System.out.println("PASS unknown direct "+family+" slot="+who);
            return 0;
        }
        check(own.pendingScrollToken>0&&own.pendingScrollType.equals(scroll.getClass().getSimpleName())
                &&mate.pendingScrollToken==0&&mate.pendingScrollType==null&&mate.pendingScrollName==null,"private identified selector");
        check(r.driver.recovery(who)==null&&Math.abs(Actor.absoluteTime()+reader.cooldown()-due)<.001f,"native zero-time selector");
        int token=own.pendingScrollToken;
        Hero partner=r.party.heroes()[1-who];
        check(!r.party.inputs().submit(who,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.WAIT,-1,0),"reader cannot skip during selector");
        check(!r.party.inputs().submit(who,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.STANDBY_ON,-1,0),"reader cannot automate during selector");
        check(!r.party.inputs().submit(1-who,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.RESOLVE_PENDING_SCROLL,handle(r,reader,target),token),"partner cannot resolve private selector");
        // The other seat can still submit their normal native command.
        check(r.party.inputs().submit(1-who,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.WAIT,-1,0),"partner input independent");
        act(r,reader,Kind.RESOLVE_PENDING_SCROLL,handle(r,reader,target),token+1,false);
        check(r.party.pendingReadToken(reader)==token,"stale selector token rejected without consuming");
        check(r.party.pendingRead(reader)!=null&&r.party.pendingRead(reader).quantity()==1,"actual detached read unit");
        return token;
    }
    static void resolve(CoopGeneratedRun r,Hero reader,String family,Item target,int token){
        int who=r.party.slotOf(reader),oldLevel=target.level(),qty=target.quantity();
        CoopConsumableSmoke.waitDue(r,reader);float due=Actor.absoluteTime()+reader.cooldown();
        act(r,reader,Kind.RESOLVE_PENDING_SCROLL,handle(r,reader,target),token,true);
        CoopWorldJournal.Frame own=r.driver.journal().snapshot(who);
        check(own.pendingScrollToken==0&&r.party.pendingRead(reader)==null,"selector atomically consumed");
        check(own.player(who).recoveryKind==Kind.RESOLVE_PENDING_SCROLL&&Math.abs(own.player(who).recoveryEnd-due-1)<.001f,"one native resolved read");
        switch(family){
            case "Upgrade":check(target.level()==oldLevel+1,"actual upgrade target");break;
            case "Identify":check(target.isIdentified(),"actual identify target");break;
            case "RemoveCurse":check(!target.cursed,"actual curse removed");break;
            case "Transmutation":check(target.quantity()==qty-1&&reader.belongings.getItem(PotionOfShielding.class)!=null,"actual single potion conversion");break;
            default:throw new AssertionError(family);
        }
        check(!r.party.inputs().submit(who,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.RESOLVE_PENDING_SCROLL,handle(r,reader,target),token),"resolved selector replay not admitted");
        validate(r);
        System.out.println("PASS unknown targeted "+family+" slot="+who+" exact private selector and native effect");
    }
    static void cancel(CoopGeneratedRun r,Hero reader,Scroll scroll,Item target,int token){
        int slot=r.party.slotOf(reader),qty=scroll.quantity(),level=target.level();boolean identified=target.isIdentified();
        CoopConsumableSmoke.waitDue(r,reader);float due=Actor.absoluteTime()+reader.cooldown();
        act(r,reader,Kind.CANCEL_PENDING_SCROLL,-1,token,true);
        CoopWorldJournal.Frame own=r.driver.journal().snapshot(slot);
        check(own.pendingScrollToken==0&&scroll.quantity()==qty&&target.level()==level&&target.isIdentified()==identified,
                "cancel does not refund or execute target effect");
        check(own.player(slot).recoveryKind==Kind.CANCEL_PENDING_SCROLL&&Math.abs(own.player(slot).recoveryEnd-due-1)<.001f,"original cancel time");
        validate(r);
        System.out.println("PASS unknown target cancellation seat="+slot);
    }
    public static void main(String[] args)throws Exception{
        int who=Integer.parseInt(args[0]);String family=args[1],mode=args.length>2?args[2]:"normal";
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-unknown-scroll-"),"0.3.2fix1",1006);
        if(mode.equals("read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                Hero reader=r.party.heroes()[who];
                int token=r.party.pendingReadToken(reader);
                check(token==Integer.parseInt(Files.readAllLines(Paths.get(args[3]+".token")).get(0))
                        &&r.party.pendingRead(reader) instanceof ScrollOfUpgrade,"same detached source and token in new JVM");
                check(count(reader,ScrollOfUpgrade.class)==2,"persisted consumed source quantity");
                validate(r);
                resolve(r,reader,family,reader.belongings.getItem(RingOfHaste.class),token);
                System.out.println("PASS restart resumes actual unknown selector seat="+who);
            }return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            CoopTransitionSmoke.clearThreats(r);
            Hero reader=r.party.heroes()[who];
            Scroll scroll=source(r,reader,family);
            Item target=targeted(family)?target(reader,family):null;
            int token=begin(r,reader,family,scroll,target);
            if(token==0)return;
            if(mode.equals("write")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
                Files.write(Paths.get(args[3]+".token"),Collections.singletonList(Integer.toString(token)));
                System.out.println("PASS saved pending native scroll");
            }else if(mode.equals("cancel"))cancel(r,reader,scroll,target,token);
            else if(mode.equals("down")){
                reader.damage(200,new Rat(),DamageTag.PHYSICAL);
                check(r.party.incapacitated(reader)&&r.party.pendingRead(reader)==null&&scroll.quantity()==2,"downing consumes already-read unit, no refund");
                validate(r);
                System.out.println("PASS defeat clears pending native scroll seat="+who);
            }else resolve(r,reader,family,target,token);
        }
    }
}
