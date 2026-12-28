package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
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
    public static void main(String[] args)throws Exception {
        int who=Integer.parseInt(args[0]);
        String op=args[1];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-consume-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            Hero a=r.party.heroes()[who],b=r.party.heroes()[1-who];
            CoopTransitionSmoke.clearThreats(r);
            if(op.equals("scroll"))scroll(r,a,b);
            else pot(r,a,b,Integer.parseInt(op),args.length>2);
        }
    }
}
