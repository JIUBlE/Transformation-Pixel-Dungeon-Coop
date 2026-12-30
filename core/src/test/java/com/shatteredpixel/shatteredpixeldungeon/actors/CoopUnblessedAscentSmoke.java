package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Amulet;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack;
import com.shatteredpixel.shatteredpixeldungeon.levels.LastLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import java.nio.file.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopTransitionSmoke.check;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Exact native custody after claiming Amulet, and resurrection during the room's
 * actual ascent clock. Controlled positions, health, and enemy fixtures are not
 * claims about bot route or combat performance. No normal-room admission. */
public final class CoopUnblessedAscentSmoke {
    private static final LevelTransition.Type UP=LevelTransition.Type.REGULAR_ENTRANCE,
            DOWN=LevelTransition.Type.REGULAR_EXIT;
    static void sync(CoopGeneratedRun r){
        CoopTransitionSmoke.seq=Math.max(CoopTransitionSmoke.seq,
                Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1)));
    }
    static Hero hero(CoopGeneratedRun r,int s){return r.party.heroes()[s];}
    static Amulet amulet(CoopGeneratedRun r,int holder){
        check(r.party.amuletHolder()==holder&&Statistics.amuletObtained&&CoopEndgameSmoke.amuletCount(r)==1,
                "single immutable native Amulet holder receipt");
        Amulet found=null;
        for(Item item:hero(r,holder).belongings)if(item instanceof Amulet){
            check(found==null&&item.quantity()==1,"one physical Amulet");found=(Amulet)item;
        }
        check(found!=null,"native Amulet remains in raw owner inventory");return found;
    }
    static void save(CoopGeneratedRun r,Path file)throws Exception{
        try(CoopRoomStore store=new CoopRoomStore(file)){store.write(r.checkpoint());}
    }
    static void seqChoice(CoopGeneratedRun r,int s,Kind kind,int a,int b){
        float now=Actor.absoluteTime();long seq=r.party.inputs().lastSequence(s)+1;
        check(r.party.inputs().submit(s,seq,r.party.inputs().epoch(),kind,a,b),"owner choice queued");
        check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"owner choice boundary");
        CoopWorldJournal.Event e=r.driver.journal().snapshot(s).event;
        check(e.inputSequence==seq&&e.kind==kind&&e.type!=CoopWorldJournal.EventType.REJECTED_BOUNDARY
                &&Actor.absoluteTime()==now,"own decision receipt, unchanged clock");sync(r);
    }
    static void confirm(CoopGeneratedRun r,int s,int holder,boolean keep){
        Hero h=hero(r,s);int a=CoopItemTransferSmoke.handle(r,h,keep&&s==holder?amulet(r,holder):h.belongings.weapon());
        int b=CoopItemTransferSmoke.handle(r,h,h.belongings.armor());
        seqChoice(r,s,Kind.ANKH_CONFIRM,a,b);
    }
    static void expire(CoopGeneratedRun r,int s){
        for(int n=0;r.party.deadline(s)>=0;n++){
            check(n<1800,"actual native bleedout deadline");CoopTenguSmoke.next(r);
        }
    }
    static int marker(CoopGeneratedRun r,int s){
        Hero h=hero(r,s);int found=-1;
        for(Heap heap:r.floor.heaps.valueList())for(Item item:heap.items)
            if(item instanceof LostBackpack&&((LostBackpack)item).canRecoverForCoop(h,heap.pos)){
                check(found==-1&&!((LostBackpack)item).canRecoverForCoop(hero(r,1-s),heap.pos),"unique native owner-only marker");
                found=heap.pos;
            }
        check(found>=0,"physical LostBackpack exists for seat "+s);return found;
    }
    static void recover(CoopGeneratedRun r,int s){
        Hero h=hero(r,s);int at=marker(r,s),handle=-1;
        CoopFirstShopSmoke.moveFixture(r,h,at);
        for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(s).visibleHeaps)
            if(heap.cell==at)handle=heap.itemHandle;
        check(handle>0,"owner sees native recovery capability");sync(r);
        CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,handle,0,true);
        check(!h.belongings.lostInventory(),"actual marker recovers formerly locked physical inventory");
    }
    static void makeAmulet(CoopGeneratedRun r,int holder){
        CoopHuntressSmoke.UnblessedHallsSmoke.assemble(r,1,false);
        CoopHuntressSmoke.UnblessedHallsSmoke.finishBattle(r,hero(r,1-holder));
        CoopAscentSmoke.move(r,DOWN);
        check(Dungeon.depth==26&&r.floor instanceof LastLevel&&r.party.amuletHolder()==-1,"actual original D26");
        int pos=LastLevel.AMULET_POS,id=-1;
        check(r.floor.heaps.get(pos).peek() instanceof Amulet,"native unique generated artifact");
        Hero h=hero(r,holder);CoopFirstShopSmoke.moveFixture(r,h,pos);
        for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(holder).visibleHeaps)
            if(heap.cell==pos&&(heap.pickupSlotMask&(1<<holder))!=0)id=heap.itemHandle;
        check(id>0,"native owner pickup handle");
        CoopFirstShopSmoke.act(r,h,Kind.PICKUP_ITEM,id);amulet(r,holder);
    }
    static void enterAscent(CoopGeneratedRun r){
        CoopAscentSmoke.move(r,UP);
        LevelTransition stair=CoopAscentSmoke.ready(r,UP);
        check(Dungeon.depth==25&&!r.party.ascending()&&r.party.canVoteAscent(0,stair.cell())&&r.party.canVoteAscent(1,stair.cell()),"actual completed Yog arena ascent boundary");
        CoopTransitionSmoke.submit(r,0,Kind.START_ASCENT,stair.cell());
        check(!r.party.ascending()&&r.party.votedTransition()==null,"no unilateral curse acceptance");
        CoopTransitionSmoke.submit(r,1,Kind.START_ASCENT,stair.cell());
        check(r.party.votedTransition()==stair&&r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED
                &&Dungeon.depth==24&&r.party.ascending()&&r.party.ascentPressure()==2,"actual team ascent begins with one shared clock");
    }
    static Actor pulse(){
        Actor found=null;
        for(Actor a:Actor.all())if(CoopAscent.isPulse(a)){check(found==null,"exactly one shared native curse");found=a;}
        check(found!=null,"actual native ascent clock remains active");return found;
    }
    static void advanceTo(CoopGeneratedRun r,int depth){
        while(Dungeon.depth>depth){
            float pressure=r.party.ascentPressure();CoopAscentSmoke.move(r,UP);
            check(Statistics.highestAscent==Dungeon.depth&&r.party.ascentPressure()==pressure+(Dungeon.bossLevel()?0:2),
                    "actual new ordinary floor increments shared pressure exactly once");
        }
    }
    static boolean safe(CoopGeneratedRun r,int c){
        return r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.solid[c]&&!r.floor.pit[c]
                &&r.floor.traps.get(c)==null&&r.floor.plants.get(c)==null&&r.floor.heaps.get(c)==null
                &&r.floor.getTransition(c)==null&&Actor.findChar(c)==null;
    }
    static void prepareDeath(CoopGeneratedRun r,int s,boolean diagnostic){
        CoopTransitionSmoke.clearThreats(r);
        Hero a=hero(r,s),b=hero(r,1-s);
        int ca=-1,cb=-1;
        for(int c=0;c<r.floor.length()&&ca<0;c++)if(safe(r,c))
            for(int d=0;d<r.floor.length();d++)if(d!=c&&safe(r,d)&&r.floor.adjacent(c,d)){ca=c;cb=d;break;}
        check(ca>=0,"two safe fixture cells");CoopFirstShopSmoke.moveFixture(r,a,ca);CoopFirstShopSmoke.moveFixture(r,b,cb);
        for(Hero h:r.party.heroes()){
            // The controlled health fixture must survive actual resurrection:
            // Hero.resurrect() calls updateHT and discards a raw HT assignment.
            // Preserve ample health across real native ticks and both owner
            // decisions, while lethalPulse/die still set HP=1 explicitly.
            h.HTBoost+=2000;
            h.updateHT(false);h.HP=h.HT;
            Healing heal=h.buff(Healing.class);if(heal!=null)heal.detach();
            check(new Ankh().collect(h.belongings.backpack),"physical owner unblessed Ankh fixture");
        }
        if(diagnostic)r.party.enableDiagnosticUnblessed();
    }
    static void die(Hero h){h.HP=1;h.damage(h.HT*4,new RockfallTrap(),DamageTag.UNAVOIDABLE);}
    static void lethalPulse(CoopGeneratedRun r,int s,boolean twin){
        check(r.party.ascending()&&r.party.ascentPressure()>=8&&!Dungeon.bossLevel(),"native lethal-pressure floor");
        Actor clock=pulse();Hero a=hero(r,s),b=hero(r,1-s);
        for(int n=0;r.driver.due()!=clock;n++){check(n<1500,"actual pulse scheduled");CoopTenguSmoke.next(r);}
        // Deplete test-generated protective shields only at the fixture's lethal
        // boundary; the whole authentic damage/downed/offer path is still native.
        for(Hero member:r.party.heroes())
            for(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff shield:
                    member.buffs(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff.class))shield.absorbDamage(shield.shielding());
        a.HP=1;if(twin)b.HP=1;int hp=b.HP;
        check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native Pulse causes lethal Amulet damage");
        r.party.refreshVision();
        check(r.party.life(s)==CoopParty.Life.DOWNED&&(twin?r.party.life(1-s)==CoopParty.Life.DOWNED:
                r.party.life(1-s)==CoopParty.Life.ACTIVE&&b.HP<hp),"actual shared curse damages both eligible owners: hp="+a.HP+":"+b.HP+" life="+r.party.life(s)+":"+r.party.life(1-s)+" shield="+a.shielding()+":"+b.shielding()+" pressure="+r.party.ascentPressure()+" prior peer="+hp+" due="+r.driver.due());
        check(pulse()==clock,"pulse is not replaced on death");
    }
    static void expectOffer(CoopGeneratedRun r,int s,boolean twin){
        check(r.party.life(s)==CoopParty.Life.DOWNED&&r.party.ankhOfferToken(s)>0
                &&(twin?r.party.ankhOfferToken(1-s)>0&&r.party.ankhOfferToken(1-s)!=r.party.ankhOfferToken(s):
                        r.party.ankhOfferToken(1-s)==0),"private post-Amulet owner offer");
        if(twin)check(r.party.awaitingAnkhDecision()&&!r.party.failed()&&r.driver.due()==null,"pending pair freezes native scheduler");
    }
    static void assertRetained(CoopGeneratedRun r,int seat,int holder,boolean keep,Amulet original,int used){
        Hero h=hero(r,seat);
        check(r.party.life(seat)==CoopParty.Life.ACTIVE&&h.belongings.lostInventory()
                &&Statistics.ankhsUsed==used+1&&r.party.ankhOfferToken(seat)==0,"actual original resurrection spends one physical Ankh and creates owner debt");
        check(amulet(r,holder)==original,"the original artifact instance, no duplication or transfer");
        check(hero(r,holder).belongings.contains(original)==(seat!=holder||keep),"retained versus locked native Amulet visibility");
        marker(r,seat);
    }
    static void finishVotes(CoopGeneratedRun r,int depth){
        CoopTransitionSmoke.clearThreats(r);CoopTransitionSmoke.untilHero(r);
        if(depth==1){
            LevelTransition t=CoopAscentSmoke.ready(r,LevelTransition.Type.SURFACE);
            CoopTransitionSmoke.submit(r,0,Kind.TRANSITION,t.cell());
            check(r.party.votedTransition()==null,"one surface vote insufficient");
            CoopTransitionSmoke.submit(r,1,Kind.TRANSITION,t.cell());
            check(r.party.votedTransition()==t&&r.driver.advanceOne()==CoopFloorDriver.Result.VICTORY,"real surface victory");
        }else{
            CoopTransitionSmoke.submit(r,0,Kind.FINISH_RUN,-1);check(!r.party.votedFinish(),"one finish vote insufficient");
            CoopTransitionSmoke.submit(r,1,Kind.FINISH_RUN,-1);
            for(int n=0;!r.party.won();n++){check(n<100,"actual finish vote commit");r.driver.advanceOne();}
        }
        check(r.party.won()&&Statistics.gameWon&&r.party.victoryDepth()==depth&&r.driver.due()==null
                &&r.driver.advanceOne()==CoopFloorDriver.Result.STOPPED,"durable terminal receipt");
        r.checkpoint();
    }
    static void blockSurface(CoopGeneratedRun r){
        LevelTransition t=CoopAscentSmoke.ready(r,LevelTransition.Type.SURFACE);
        CoopTransitionSmoke.submit(r,0,Kind.TRANSITION,t.cell());CoopTransitionSmoke.submit(r,1,Kind.TRANSITION,t.cell());
        check(r.party.votedTransition()==null&&!r.party.won(),"outstanding owner pack blocks actual surface votes");
        r.party.inputs().invalidateWorldInput();
    }
    static void post(CoopGeneratedRun r,int s,int holder,boolean keep,boolean startAscent){
        Amulet original=amulet(r,holder);prepareDeath(r,s,true);
        die(hero(r,s));r.party.refreshVision();expectOffer(r,s,false);
        check(!r.party.canVoteFinish(1-s),"pending owner decision blocks finish");
        int used=Statistics.ankhsUsed;confirm(r,s,holder,keep);
        check(r.party.ankhConfirmed(s)&&!hero(r,s).belongings.lostInventory(),"confirmation reserves selection before rescue deadline");
        expire(r,s);assertRetained(r,s,holder,keep,original,used);
        check(!r.party.canVoteFinish(0)&&!r.party.canVoteFinish(1),"living owner's pack debt prevents finish even with kept Amulet");
        int at=marker(r,s);Level old=r.floor;
        CoopAscentSmoke.move(r,UP);LevelTransition t=CoopAscentSmoke.ready(r,UP);
        check(!r.party.canVoteAscent(0,t.cell())&&!r.party.canVoteAscent(1,t.cell()),"outstanding D26 pack prevents ascent acceptance");
        r.party.inputs().invalidateWorldInput();CoopAscentSmoke.move(r,DOWN);
        check(r.floor==old&&marker(r,s)==at,"reversible native travel preserves exact owner marker");
        recover(r,s);check(hero(r,holder).belongings.contains(original),"recovered original Amulet available");
        if(startAscent){enterAscent(r);check(r.party.ascending(),"actual accepted ascent after debt cleared");}
        else finishVotes(r,26);
    }
    static void shared(CoopGeneratedRun r,int s,int holder,boolean keep,boolean toSurface){
        expectOffer(r,s,true);Amulet original=amulet(r,holder);int used=Statistics.ankhsUsed;
        Actor clock=pulse();float pressure=r.party.ascentPressure(),now=Actor.absoluteTime(),debt=clock.cooldown();
        confirm(r,s,holder,keep);assertRetained(r,s,holder,keep,original,used);
        check(r.party.life(1-s)==CoopParty.Life.DOWNED&&Actor.absoluteTime()==now&&pulse()==clock
                &&clock.cooldown()==debt&&r.party.ascentPressure()==pressure,"actual first owner resurrection preserves peer and shared curse account");
        confirm(r,1-s,holder,keep);expire(r,1-s);
        check(hero(r,1-s).belongings.lostInventory()&&Statistics.ankhsUsed==used+2&&amulet(r,holder)==original
                &&pulse()==clock&&r.party.ascentPressure()==pressure&&hero(r,holder).belongings.contains(original)==keep,
                "actual second independent owner resurrection keeps exactly two marker debts and shared artifact");
        int at=marker(r,s),other=marker(r,1-s);check(at!=other,"two distinct physical native markers");
        recover(r,1-s);check(marker(r,s)==at&&hero(r,s).belongings.lostInventory(),"peer pick-up cannot erase another owner's marker");
        if(toSurface){
            check(Dungeon.depth==1,"actual surface route");blockSurface(r);
            Level originalLevel=r.floor;CoopAscentSmoke.move(r,DOWN);CoopAscentSmoke.move(r,UP);
            check(r.floor==originalLevel&&marker(r,s)==at&&pulse()==clock&&r.party.ascentPressure()==pressure,
                    "revisit does not erase marker, duplicate or reset shared pressure");
            recover(r,s);check(hero(r,holder).belongings.contains(original),"same artifact recoverable");
            finishVotes(r,1);
        }else{
            Level l=r.floor;CoopAscentSmoke.move(r,DOWN);CoopAscentSmoke.move(r,UP);
            check(r.floor==l&&marker(r,s)==at&&pulse()==clock&&r.party.ascentPressure()==pressure,"retained actual floor marker and single pressure history");
            recover(r,s);check(hero(r,holder).belongings.contains(original),"same physical Amulet after descent and recovery");r.checkpoint();
        }
    }
    static void rescue(CoopGeneratedRun r,int s,int holder){
        Amulet original=amulet(r,holder);Hero h=hero(r,s),peer=hero(r,1-s);int used=Statistics.ankhsUsed,death=h.pos;
        PotionOfHealing heal=new PotionOfHealing();heal.identify();check(heal.collect(peer.belongings.backpack),"actual rescue potion fixture");
        confirm(r,s,holder,true);CoopConsumableSmoke.waitDue(r,peer);
        check(r.party.inputs().submit(1-s,r.party.inputs().lastSequence(1-s)+1,r.party.inputs().epoch(),Kind.RESCUE,h.id(),0)
                &&r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native teammate rescue channel");sync(r);
        for(int i=0;r.party.life(s)==CoopParty.Life.DOWNED;i++){check(i<300,"native rescue");CoopTenguSmoke.next(r);}
        if(r.party.ascentPressure()>=8){
            // The following actual Pulse is a damage interrupt; rescue must not
            // magically complete or consume a potion when the source is hit.
            check(r.party.life(s)==CoopParty.Life.ACTIVE&&h.pos!=death&&h.belongings.lostInventory()
                    &&Statistics.ankhsUsed==used+1&&h.belongings.getItem(Ankh.class)==null&&peer.belongings.contains(heal)
                    &&amulet(r,holder)==original,"native high-pressure rescue interruption followed by reserved Ankh");
        }else check(r.party.life(s)==CoopParty.Life.ACTIVE&&h.pos==death&&!h.belongings.lostInventory()&&Statistics.ankhsUsed==used
                &&h.belongings.getItem(Ankh.class)!=null&&hero(r,holder).belongings.contains(original),"actual partner rescue has priority over reserved Ankh");
        r.checkpoint();
    }
    public static void main(String[] args)throws Exception{
        String mode=args[0];int seat=Integer.parseInt(args[1]),holder=Integer.parseInt(args[2]);boolean keep=Boolean.parseBoolean(args[3]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-postamulet-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=CoopYogBossSmoke.restore(Paths.get(args[4]))){
            if("make".equals(mode)){makeAmulet(r,holder);save(r,Paths.get(args[5]));}
            else if("ascend-base".equals(mode)){enterAscent(r);advanceTo(r,21);save(r,Paths.get(args[5]));}
            else if("ascent-low-base".equals(mode)){enterAscent(r);save(r,Paths.get(args[5]));}
            else if("surface-base".equals(mode)){advanceTo(r,1);save(r,Paths.get(args[5]));}
            else if("post".equals(mode)||"post-start".equals(mode))post(r,seat,holder,keep,"post-start".equals(mode));
            else if("read".equals(mode)||"read-surface".equals(mode))shared(r,seat,holder,keep,"read-surface".equals(mode));
            else if("gate".equals(mode)){
                prepareDeath(r,seat,false);lethalPulse(r,seat,true);
                check(r.party.ankhOfferToken(seat)==0&&r.party.ankhOfferToken(1-seat)==0&&r.party.failed(),"normal room remains fail-closed after Amulet");
            }else{
                prepareDeath(r,seat,true);
                boolean single="rescue".equals(mode)||"rescue-low".equals(mode);
                if("rescue-low".equals(mode)){check(r.party.ascending()&&r.party.ascentPressure()<8,"actual low-pressure ascent");die(hero(r,seat));r.party.refreshVision();}
                else lethalPulse(r,seat,!single);
                expectOffer(r,seat,!single);
                if("write".equals(mode))save(r,Paths.get(args[5]));
                else if(single)rescue(r,seat,holder);
                else shared(r,seat,holder,keep,Dungeon.depth==1);
            }
            System.out.println("PASS native post-Amulet/ascent "+mode+" seat="+seat+" holder="+holder+" keep="+keep);
        }
    }
}
