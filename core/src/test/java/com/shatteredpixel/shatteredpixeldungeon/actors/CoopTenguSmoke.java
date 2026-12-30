package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.items.*;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TenguDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.SoulEmberSeal;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import java.nio.file.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopFirstShopSmoke.*;

/** Original generated D10 and native Tengu actors. Travel and health fixtures isolate boss
 * rules; gate movements, dart hits, actions, cooldown and stage changes use the authority. */
public final class CoopTenguSmoke {
    static long seed(){
        for(long i=123456789L;i<123457000L;i++){
            Random.pushGenerator(i+1000000L);
            int value=Random.Int(2);Random.popGenerator();
            if(value==0)return i;
        }
        throw new AssertionError("Tengu seed");
    }
    static Tengu boss(CoopGeneratedRun r){
        for(Mob m:r.floor.mobs)if(m instanceof Tengu)return (Tengu)m;
        throw new AssertionError("missing real Tengu actor");
    }
    static PrisonBossLevel prison(CoopGeneratedRun r){return (PrisonBossLevel)r.floor;}
    static int cell(CoopGeneratedRun r,int x,int y){return x+y*r.floor.width();}
    static void position(CoopGeneratedRun r,Hero h,int x,int y){moveFixture(r,h,cell(r,x,y));}
    static void step(CoopGeneratedRun r,Hero h,int x,int y){act(r,h,Kind.CELL,cell(r,x,y));check(h.pos==cell(r,x,y),"actual native step");}
    static int countAsh(CoopGeneratedRun r){
        int n=0;for(Heap heap:r.floor.heaps.valueList())for(Item item:heap.items)if(item instanceof SoulEmberSeal)n+=item.quantity();return n;
    }
    static void next(CoopGeneratedRun r){
        if(r.driver.due() instanceof Hero)CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)r.driver.due()),Kind.WAIT,-1);
        CoopTransitionSmoke.advance(r);
    }
    static void finishPending(CoopGeneratedRun r,Tengu t){
        for(int i=0;t.buff(Tengu.CoopPhaseAction.class)!=null;i++){
            check(i<200,"phase event boundary");next(r);
        }
    }
    static void travelToPrison(CoopGeneratedRun r){travelToPrison(r,false);}
    static void travelToPrison(CoopGeneratedRun r,boolean strongerPrison){
        Hero a=r.party.heroes()[0];
        for(int d=1;d<10;d++){
            check(Dungeon.depth==d,"actual floor "+d);
            if(d==5){
                Mob boss=null;for(Mob m:r.floor.mobs)if(m instanceof Goo||m instanceof WarriorBoss)boss=m;
                check(boss!=null,"first native boss");
                moveFixture(r,a,CoopTransitionSmoke.adjacent(r.floor,boss.pos));
                damageBoss(r,boss,a,10000);
                check(!boss.isAlive(),"first boss fixture defeated");
                moveFixture(r,a,findDrop(r,WornKey.class));act(r,a,Kind.PICKUP_KEY,-1);
                for(int c=0;c<r.floor.length();c++)if(r.floor.map[c]==Terrain.LOCKED_EXIT){
                    moveFixture(r,a,CoopTransitionSmoke.adjacent(r.floor,c));act(r,a,Kind.UNLOCK,c);break;
                }
            }
            CoopTransitionSmoke.clearThreats(r);
            if(d==9&&strongerPrison)Dungeon.challenges|=com.shatteredpixel.shatteredpixeldungeon.Challenges.STRONGER_BOSSES;
            descend(r);
        }
    }
    static void arrive(CoopGeneratedRun r){
        travelToPrison(r);
        Hero a=r.party.heroes()[0],b=r.party.heroes()[1];
        check(Dungeon.depth==10&&r.floor instanceof PrisonBossLevel,"original seeded Tengu level");
        a.HT=b.HT=a.HP=b.HP=500; // fixture isolates stage mechanics, not balancing
        moveFixture(r,a,findDrop(r,IronKey.class));act(r,a,Kind.PICKUP_KEY,-1);
        position(r,a,10,22);position(r,b,10,21);
        act(r,a,Kind.UNLOCK,cell(r,10,23));
        step(r,a,10,23);step(r,a,10,24);
        check(prison(r).state()==PrisonBossLevel.State.START&&!r.floor.locked,"early entrant not sealed alone");
        step(r,a,9,24);
        position(r,b,10,23);step(r,b,10,24);
        check(prison(r).state()==PrisonBossLevel.State.FIGHT_START&&r.floor.locked,"both actual players seal the original room");
        check(Actor.findById(boss(r).id())==boss(r),"native Tengu registered on authority");
        for(Hero h:r.party.heroes())check(h.buff(LockedFloor.class)!=null,"own locked floor actor");
    }
    static void hit(CoopGeneratedRun r,Tengu t,Hero h){
        int before=t.HP; long dealt=r.party.combatStats().run(r.party.slotOf(h)).dealt;
        damageBoss(r,t,h,10000);
        check(before-t.HP>0&&before-t.HP<=t.HT/8,"native bracket, before="+before+" after="+t.HP);
        check(r.party.combatStats().run(r.party.slotOf(h)).dealt-dealt==before-t.HP,"actual effective damage stats");
    }
    static int firstPhase(CoopGeneratedRun r){
        Tengu t=boss(r);Hero[] h=r.party.heroes();
        hit(r,t,h[1]);finishPending(r,t);
        check(prison(r).state()==PrisonBossLevel.State.FIGHT_START&&!r.floor.traps.valueList().isEmpty(),"real HP jump builds original dart traps");
        int dart=-1,approach=-1;
        for(com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap trap:r.floor.traps.valueList()){
            if(!(trap instanceof TenguDartTrap)||Actor.findChar(trap.pos)!=null)continue;
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int c=trap.pos+off;
                if(r.floor.insideMap(c)&&r.floor.adjacent(c,trap.pos)&&r.floor.passable[c]&&!r.floor.pit[c]
                        &&r.floor.traps.get(c)==null&&Actor.findChar(c)==null){dart=trap.pos;approach=c;break;}
            }
            if(approach>=0)break;
        }
        check(dart>=0&&approach>=0,"generated native trap with legal adjacent approach");
        int[] hazards=r.driver.journal().snapshot(1).hazards();
        boolean shown=false;for(int i=1;i<hazards.length;i+=2)shown|=(hazards[i]&128)!=0;
        check(shown,"current recipient trap warning");
        moveFixture(r,h[1],approach);int hp=h[1].HP;
        act(r,h[1],Kind.CELL,dart);
        check(h[1].pos==dart&&h[1].buff(Poison.class)!=null&&h[1].HP<=hp,"native dart on secondary player");
        h[1].buff(Poison.class).detach();
        for(int i=0;prison(r).state()==PrisonBossLevel.State.FIGHT_START;i++){
            check(i<10,"first stage completes");hit(r,t,h[i%2]);finishPending(r,t);
        }
        check(prison(r).state()==PrisonBossLevel.State.FIGHT_PAUSE&&r.floor.locked&&Actor.findById(t.id())==null&&countAsh(r)==0,"intermission without kill or ash");
        return t.id();
    }
    static void enterArena(CoopGeneratedRun r,int previousBossId){
        Hero[] h=r.party.heroes();
        position(r,h[0],10,9);position(r,h[1],10,14);
        step(r,h[0],10,8);
        check(prison(r).state()==PrisonBossLevel.State.FIGHT_PAUSE,"arena waits for second participant");
        position(r,h[1],10,12);step(r,h[1],10,11);
        check(prison(r).state()==PrisonBossLevel.State.FIGHT_ARENA&&boss(r).id()==previousBossId,"same native Tengu returns");
        check(h[0].pos!=h[1].pos&&r.floor.passable[h[0].pos]&&r.floor.passable[h[1].pos],"two legal arena arrivals");
    }
    static boolean warning(CoopGeneratedRun r,int slot,int bit){
        int[] hazard=r.driver.journal().snapshot(slot).hazards();
        for(int i=1;i<hazard.length;i+=2)if((hazard[i]&bit)!=0)return true;
        return false;
    }
    static void abilities(CoopGeneratedRun r) {
        Tengu t=boss(r);Hero[] h=r.party.heroes();
        // Actual Tengu hunting turn selects the bomber, then its original timer and blast.
        for(int n=0;t.buff(Tengu.BombAbility.class)==null;n++){
            check(n<300,"Tengu uses native bomb on its own turn");next(r);
        }
        Tengu.BombAbility bomb=t.buff(Tengu.BombAbility.class);
        moveFixture(r,h[0],bomb.bombPos);
        moveFixture(r,h[1],CoopTransitionSmoke.adjacent(r.floor,bomb.bombPos));
        check(warning(r,0,1024)&&warning(r,1,1024),"both recipients see native blast footprint");
        boolean exploded=false;
        for(int n=0;!exploded;n++){
            check(n<300,"bomb timer expires");
            if(r.driver.due()==bomb){
                Bundle b=new Bundle();bomb.storeInBundle(b);
                if(b.getInt("timer")==0){
                    long before0=r.party.combatStats().run(0).taken,before1=r.party.combatStats().run(1).taken;
                    int hp0=h[0].HP,hp1=h[1].HP;
                    next(r);
                    check(h[0].HP<hp0&&h[1].HP<hp1
                            &&r.party.combatStats().run(0).taken>before0&&r.party.combatStats().run(1).taken>before1,"bomb explosion damages both, credited as hostile");
                    exploded=true;continue;
                }
            }
            next(r);
        }
        check(!t.buffs(Tengu.BombAbility.class).contains(bomb),"native bomb removed");
        // The first actual HP jump enables additional native ability slots.
        hit(r,t,h[1]);finishPending(r,t);
        for(int n=0;t.buff(Tengu.ShockerAbility.class)==null;n++){
            check(n<500,"native second ability uses shocker");next(r);
        }
        Tengu.ShockerAbility shocker=t.buff(Tengu.ShockerAbility.class);
        moveFixture(r,h[0],shocker.shockerPos);
        moveFixture(r,h[1],CoopTransitionSmoke.adjacent(r.floor,shocker.shockerPos));
        boolean electric=false;
        for(int n=0;!electric;n++){
            check(n<250,"native shocker blob ticks");
            long taken=r.party.combatStats().run(0).taken;
            Actor due=r.driver.due();next(r);
            if(due instanceof Tengu.ShockerAbility.ShockerBlob&&r.party.combatStats().run(0).taken>taken)electric=true;
        }
        // Exercise the native fire cast itself on a scheduled fixture event (no substitute fire effect).
        Actor.addDelayed(new Actor(){
            {actPriority=VFX_PRIO;}
            @Override protected boolean act(){
                check(Tengu.throwFire(t,h[1]),"native fire throw");
                Actor.remove(this);return true;
            }
        },0);
        CoopTransitionSmoke.advance(r);
        for(int n=0;!warning(r,0,256)&&!warning(r,1,256);n++){
            check(n<300,"actual visible fire wave");next(r);
        }
        System.out.println("PASS native Tengu bomb timer, both hostile damage totals, shocker tick and fire wave warning");
    }
    static void finish(CoopGeneratedRun r){ finish(r,false); }
    static void finish(CoopGeneratedRun r,boolean downed){finish(r,downed,null);}
    static void finish(CoopGeneratedRun r,boolean downed,boolean mastery){finish(r,downed,mastery?run->MasterySmoke.claimAndChoose(run,1):null);}
    static void finish(CoopGeneratedRun r,boolean downed,java.util.function.Consumer<CoopGeneratedRun> afterVictory){
        Tengu t=boss(r);Hero[] h=r.party.heroes();
        for(int i=0;prison(r).state()==PrisonBossLevel.State.FIGHT_ARENA;i++){
            check(i<10,"second stage completes");
            if(downed&&t.HP<t.HT/8&&r.party.life(1)==CoopParty.Life.ACTIVE){r.party.defeat(h[1]);r.party.refreshVision();}
            hit(r,t,h[downed&&r.party.life(1)==CoopParty.Life.DOWNED?0:i%2]);finishPending(r,t);
        }
        check(prison(r).state()==PrisonBossLevel.State.WON&&!r.floor.locked&&Actor.findById(t.id())==null,"native arena victory, unseal and remove Tengu");
        check(countAsh(r)==1,"one physical boss ash");t.die(h[0]);check(countAsh(r)==1,"idempotent reward");
        check(h[0].pos!=h[1].pos&&r.floor.passable[h[0].pos]&&r.floor.passable[h[1].pos],"both legal victory positions");
        check(h[0].buff(LockedFloor.class)==null&&h[1].buff(LockedFloor.class)==null,"both locks released");
        if(downed){
            com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing medicine=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing();
            medicine.identify();check(medicine.collect(h[0].belongings.backpack),"rescue potion fixture");
            check(r.party.life(1)==CoopParty.Life.DOWNED&&r.floor.adjacent(h[0].pos,h[1].pos),"downed member relocated safely, not revived or abandoned");
            act(r,h[0],Kind.RESCUE,h[1].id());
            for(int i=0;r.party.life(1)!=CoopParty.Life.ACTIVE;i++){check(i<100,"rescue in victory map");next(r);}
            System.out.println("PASS native Tengu arena victory preserves DOWNED and actual rescue");
        }
        moveFixture(r,h[1],findDrop(r,SoulEmberSeal.class));act(r,h[1],Kind.PICKUP_ASH,-1);
        check(r.party.ledger().seals()==1,"ash in actual party ledger");
        if(afterVictory!=null)afterVictory.accept(r);
        CoopTransitionSmoke.clearThreats(r);descend(r);
        check(Dungeon.depth==11,"next original generated floor");
        System.out.println("PASS D10 two-stage native Tengu, trap warning/hit, party gates, damage brackets, real ash and depth 11");
    }
    public static void main(String[] args)throws Exception{
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-tengu-"),"0.3.2fix1",1006);
        if(args.length>0&&args[0].equals("read-pause")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[1]))){
                Bundle root=store.read();try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    check(prison(r).state()==PrisonBossLevel.State.FIGHT_PAUSE&&r.floor.locked&&countAsh(r)==0,"restored intermission without premature victory");
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    enterArena(r,root.getInt("tengu_pending_id"));abilities(r);finish(r);
                }
            }
            return;
        }
        if(args.length>0&&args[0].equals("read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[1]))){
                Bundle root=store.read();try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    check(prison(r).state()==PrisonBossLevel.State.FIGHT_ARENA,"restored arena phase");
                    Tengu t=boss(r);check(t.buff(Tengu.CoopPhaseAction.class)!=null,"restored pending native jump");
                    Bundle proof=root.getBundle("tengu_verify");
                    check(t.buff(Tengu.ShockerAbility.class).id()==proof.getInt("shocker")
                            && t.buff(Tengu.FireAbility.class).id()==proof.getInt("fire")
                            && java.util.Arrays.equals(r.driver.journal().snapshot(0).hazards(), proof.getIntArray("hazards")),
                            "exact live native hazard actors and recipient telegraph after restart");
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    finishPending(r,t);finish(r);
                }
            }
            return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(seed(),HeroClass.WARRIOR,HeroClass.MAGE)){
            arrive(r);int bossId=firstPhase(r);
            if(args.length>0&&args[0].equals("write-pause")){
                Bundle root=r.checkpoint();root.put("tengu_pending_id",bossId);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[1]))){store.write(root);}
                System.out.println("PASS first phase checkpoint: detached original boss, both players and sealed intermission");
                return;
            }
            enterArena(r,bossId);
            if(args.length>0&&args[0].equals("write")){
                abilities(r);
                hit(r,boss(r),r.party.heroes()[0]);
                check(boss(r).buff(Tengu.CoopPhaseAction.class)!=null,"pending jump");
                Bundle root=r.checkpoint(),proof=new Bundle();
                proof.put("shocker",boss(r).buff(Tengu.ShockerAbility.class).id());
                proof.put("fire",boss(r).buff(Tengu.FireAbility.class).id());
                proof.put("hazards",r.driver.journal().snapshot(0).hazards());
                root.put("tengu_verify",proof);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[1]))){store.write(root);}
                System.out.println("PASS saved exact original arena with pending native jump");
            }else { abilities(r);finish(r,args.length>0&&args[0].equals("downed"),args.length>0&&args[0].equals("mastery")); }
        }
    }

    /** Native D10 reward test. Boss travel and HP fixtures isolate the original
     * encounter; no fabricated boss or mastery reward is used for the unlock. */
    public static final class MasterySmoke {
        static int masks(CoopGeneratedRun r){
            int n=0;for(Heap heap:r.floor.heaps.valueList())for(Item item:heap.items)if(item.getClass()==TengusMask.class)n+=item.quantity();
            return n;
        }
        static void claim(CoopGeneratedRun r,int pickupSlot){
            Hero[] h=r.party.heroes();Hero picker=h[pickupSlot];
            check(Dungeon.depth==10&&!r.floor.locked&&!r.party.masteryUnlocked()&&masks(r)==1,"exact original single physical mask, no early unlock");
            CoopEquipmentSmoke.act(r,picker,Kind.CHOOSE_SUBCLASS,(pickupSlot==0?HeroSubClass.BERSERKER:HeroSubClass.WARLOCK).ordinal()+1,0,false);
            int at=findDrop(r,TengusMask.class);
            moveFixture(r,picker,at);
            Item real=null;for(Item item:r.floor.heaps.get(at).items)if(item.getClass()==TengusMask.class)real=item;
            check(real!=null,"physical generated boss mask");
            int handle=-1;
            for(CoopWorldJournal.HeapView row:r.driver.journal().snapshot(pickupSlot).visibleHeaps)
                if(row.cell==at&&row.image==real.image()){handle=row.itemHandle;check(row.pickupSlotMask==3,"both eligible pickup seats");}
            check(handle>0,"actual mask projected even under other boss material");
            CoopEquipmentSmoke.act(r,picker,Kind.PICKUP_ITEM,handle,0,true);
            check(masks(r)==0&&r.party.masteryUnlocked()&&h[0].belongings.getItem(TengusMask.class)==null
                    &&h[1].belongings.getItem(TengusMask.class)==null,"one physical mask consumed for team unlock, never duplicated");
            CoopEquipmentSmoke.act(r,picker,Kind.PICKUP_ITEM,handle,0,false);
        }
        static void claimAndChoose(CoopGeneratedRun r,int pickupSlot){
            claim(r,pickupSlot);
            Hero[] h=r.party.heroes();
            for(int seat=0;seat<2;seat++){
                Hero owner=h[seat],mate=h[1-seat];
                HeroSubClass want=owner.heroClass==HeroClass.WARRIOR?HeroSubClass.BERSERKER:
                        owner.heroClass==HeroClass.DUELIST?HeroSubClass.CHAMPION:HeroSubClass.WARLOCK;
                HeroSubClass wrong=want==HeroSubClass.WARLOCK?HeroSubClass.BERSERKER:HeroSubClass.WARLOCK;
                CoopConsumableSmoke.waitDue(r,owner);
                check(r.party.canChooseSubclass(owner,want)&&!r.party.canChooseSubclass(owner,wrong),"native class, own specialization");
                CoopEquipmentSmoke.act(r,owner,Kind.CHOOSE_SUBCLASS,wrong.ordinal()+1,0,false);
                CoopConsumableSmoke.waitDue(r,owner);
                float start=Actor.absoluteTime()+owner.cooldown(),other=Actor.absoluteTime()+mate.cooldown();
                long otherCount=mate.actionSpendCount();
                HeroSubClass oldMate=mate.subClass;
                CoopEquipmentSmoke.act(r,owner,Kind.CHOOSE_SUBCLASS,want.ordinal()+1,0,true);
                check(owner.subClass==want&&mate.subClass==oldMate&&!r.party.canChooseSubclass(owner,want)
                        &&mate.actionSpendCount()==otherCount&&Math.abs(Actor.absoluteTime()+mate.cooldown()-other)<.001f,"one choice, owner only");
                check(r.driver.recovery(seat)!=null&&r.driver.recovery(seat).kind==Kind.CHOOSE_SUBCLASS
                        &&Math.abs(Actor.absoluteTime()+owner.cooldown()-start-1)<.001f,"original one action recovery");
                CoopEquipmentSmoke.act(r,owner,Kind.CHOOSE_SUBCLASS,want.ordinal()+1,0,false);
                for(int viewer=0;viewer<2;viewer++){
                    CoopWorldJournal.Frame f=r.driver.journal().snapshot(viewer);
                    check(f.masteryUnlocked&&f.subclass.equals(h[viewer].subClass.name()),"private own native specialization");
                    CoopNativeClient.validateFrame(new com.badlogic.gdx.utils.JsonReader().parse(CoopNativeProtocol.frame(f,true,-1)),viewer);
                }
                if(want==HeroSubClass.WARLOCK){
                    Talent t=Talent.SOUL_EATER;
                    while(owner.lvl<13)owner.earnExp(owner.maxExp(),null);
                    check(owner.talentPointsAvailable(3)>0&&r.party.canUpgradeCoopTalent(owner,t.ordinal()+1,0),"genuine specialization unlocks native tier-three talents");
                    CoopEquipmentSmoke.act(r,owner,Kind.UPGRADE_TALENT,t.ordinal()+1,0,true);
                    check(owner.rawTalentPoints(t)==1&&mate.rawTalentPoints(t)==0,"native Warlock tier-three investment independent");
                }
                if(want==HeroSubClass.CHAMPION){
                    Item secondary=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword();
                    secondary.identify();
                    check(secondary.collect(owner.belongings.backpack),"controlled native secondary weapon fixture");
                    int secondaryHandle=CoopItemTransferSmoke.handle(r,owner,secondary);
                    CoopEquipmentSmoke.act(r,owner,Kind.EQUIP_ITEM,secondaryHandle,CoopEquipment.SECONDARY,true);
                    check(owner.belongings.secondWep()==secondary&&mate.belongings.secondWep()==null,"actual champion's second weapon only belongs to owner");
                }
                if(want==HeroSubClass.BERSERKER){
                    // Actual native defense calculation accumulates rage. Isolate
                    // its activation and ownership; no synthetic healing or HP rule.
                    owner.defenseProc(new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat(),owner.HT*3);
                    Berserk rage=owner.buff(Berserk.class);
                    check(rage!=null&&rage.ragePower()>=1&&mate.buff(Berserk.class)==null,"native defense builds personal rage");
                    CoopConsumableSmoke.waitDue(r,owner);
                    check(r.party.canActivateBerserk(owner),"native shield and rage prerequisites");
                    start=Actor.absoluteTime()+owner.cooldown();
                    CoopEquipmentSmoke.act(r,owner,Kind.ACTIVATE_BERSERK,-1,0,true);
                    check(rage.isBerserking()&&owner.shielding()>0&&mate.buff(Berserk.class)==null
                            &&Math.abs(Actor.absoluteTime()+owner.cooldown()-start)<.001f,"real zero-time native berserk shield activation");
                    CoopEquipmentSmoke.act(r,owner,Kind.ACTIVATE_BERSERK,-1,0,false);
                }
            }
            System.out.println("PASS native D10 single physical mask unlock, both choices, one-turn recovery and stale/foreign choice rejected");
        }
        public static void prepareUnlocked(CoopGeneratedRun r){
            CoopTenguSmoke.arrive(r);int bossId=CoopTenguSmoke.firstPhase(r);
            CoopTenguSmoke.enterArena(r,bossId);CoopTenguSmoke.abilities(r);
            CoopTenguSmoke.finish(r,false,run->claim(run,0));
            CoopTransitionSmoke.clearThreats(r);
        }
        public static long tenguSeed(){return CoopTenguSmoke.seed();}
        public static void main(String[] args)throws Exception{
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-mastery-"),"0.3.2fix1",1006);
            String mode=args[0],file=args[1];
            if(mode.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(file));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    check(Dungeon.depth==11&&r.party.masteryUnlocked(),"single-mask entitlement persisted across native floor and JVM");
                    for(Hero owner:r.party.heroes()){
                        HeroSubClass expected=owner.heroClass==HeroClass.WARRIOR?HeroSubClass.BERSERKER:owner.heroClass==HeroClass.DUELIST?HeroSubClass.CHAMPION:HeroSubClass.WARLOCK;
                        check(owner.subClass==expected&&!r.party.canChooseSubclass(owner,owner.subClass),"permanent individual choices restored");
                        if(expected==HeroSubClass.WARLOCK)check(owner.rawTalentPoints(Talent.SOUL_EATER)==1,"actual tier-three talent survived reload");
                        if(expected==HeroSubClass.CHAMPION)check(owner.belongings.secondWep()!=null,"actual secondary weapon survived reload");
                        CoopEquipmentSmoke.act(r,owner,Kind.CHOOSE_SUBCLASS,owner.subClass.ordinal()+1,0,false);
                    }
                    System.out.println("PASS fresh-JVM original subclass and shared unlock checkpoint");
                }return;
            }
            boolean rogue=mode.equals("rogue");
            boolean reversed=mode.equals("tengu-reversed");
            HeroClass first=rogue?HeroClass.DUELIST:reversed?HeroClass.MAGE:HeroClass.WARRIOR;
            HeroClass second=reversed?HeroClass.WARRIOR:HeroClass.MAGE;
            try(CoopGeneratedRun r=CoopGeneratedRun.start(rogue?CoopRogueBossSmoke.seed():CoopTenguSmoke.seed(),first,second)){
                Hero a=r.party.heroes()[0];
                check(!r.party.canClaimMasteryMask(a,new TengusMask())&&!r.party.canChooseSubclass(a,HeroSubClass.BERSERKER),"fake early mask and arbitrary early choice rejected");
                if(rogue){CoopRogueBossSmoke.enter(r,false);CoopRogueBossSmoke.awaitInvisibility(r);CoopRogueBossSmoke.abilities(r);CoopRogueBossSmoke.finish(r,false,true);}
                else{CoopTenguSmoke.arrive(r);int id=CoopTenguSmoke.firstPhase(r);CoopTenguSmoke.enterArena(r,id);CoopTenguSmoke.abilities(r);CoopTenguSmoke.finish(r,false,true);}
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(file))){store.write(r.checkpoint());}
            }
        }
    }

    /** Real physical D10 mastery entitlement and fixed original Battlemage pool.
     * The trip uses the existing boss/health fixture. XP, staff level, artifacts
     * and the stationary target are explicitly controlled balance fixtures, not loot claims. */
    public static final class BattlemageAdmissionSmoke {
        public static final Talent[] ORIGINAL={Talent.EMPOWERED_STRIKE,Talent.MYSTICAL_CHARGE,Talent.EXCESS_CHARGE};
        public static final Talent[] ALTERNATE={Talent.FOCUSED_CASTING,Talent.ARCANE_CONFLUENCE,Talent.LONG_ARM};
        public static final int[] RANKS={3,3,2};
        public static CoopGeneratedRun start(int seat)throws Exception{
            return CoopGeneratedRun.start(seed(),seat==0?HeroClass.MAGE:HeroClass.WARRIOR,
                    seat==1?HeroClass.MAGE:HeroClass.WARRIOR);
        }
        private static com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff staff(Hero h){
            return h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff.class);
        }
        public static int prepare(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            check(CoopParty.portedSubclass(HeroSubClass.BATTLEMAGE)
                    &&!r.party.canChooseSubclass(h,HeroSubClass.BATTLEMAGE)
                    &&!r.party.canChooseSubclass(p,HeroSubClass.BATTLEMAGE),"no early specialization before real mask");
            MasterySmoke.prepareUnlocked(r);
            check(Dungeon.depth==11&&r.party.masteryUnlocked()
                    &&h.subClass==HeroSubClass.NONE&&p.subClass==HeroSubClass.NONE,"real shared mask and unselected owners");
            while(h.lvl<20)h.earnExp(h.maxExp(),null); // controlled XP, native advancement and points
            check(h.talentPointsAvailable(3)==0,"third tier unavailable before actual choice");
            check(staff(h)!=null&&h.belongings.weapon()==staff(h)&&r.party.ownerOf(staff(h))==h
                    &&staff(h).wand() instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile,
                    "original exact Mage starting staff retained through D10");
            staff(h).level(6);staff(h).updateWand(false);staff(h).wand().fillBattleCharge(); // controlled level on same physical artifact
            for(Hero a:r.party.heroes()){
                com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows cloak=
                        new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows();
                cloak.identify(false);
                check(cloak.collect(a.belongings.backpack),"controlled physical artifact");
                CoopEquipmentSmoke.equip(r,a,cloak,CoopEquipment.ARTIFACT);
            }
            int c=CoopWandAreaSmoke.blastCenter(r);
            moveFixture(r,h,c-1);moveFixture(r,p,c+r.floor.width());
            CoopWandAreaSmoke.rat(r,c,5000,5000).defenseSkill=0;
            check(r.party.canChooseSubclass(h,HeroSubClass.BATTLEMAGE)
                    &&!r.party.canChooseSubclass(p,HeroSubClass.BATTLEMAGE)
                    &&!r.party.canChooseSubclass(h,HeroSubClass.BERSERKER),"exact class entitlement");
            return c;
        }
        static void selected(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            check(h.subClass==HeroSubClass.BATTLEMAGE&&p.subClass==HeroSubClass.NONE
                    &&!r.party.canChooseSubclass(h,HeroSubClass.BATTLEMAGE),"one owner choice, no repeat");
            for(Talent t:ORIGINAL)check(h.talents.get(2).containsKey(t)&&!p.talents.get(2).containsKey(t)
                    &&!CoopMetamorph.safe(t),"original subclass-only talent, never general replacement");
            for(Talent t:ALTERNATE)check(!h.talents.get(2).containsKey(t)&&!CoopParty.portedTalent(t)
                    &&!CoopMetamorph.safe(t),"replacement pool remains closed");
        }
        static void chooseAndTrain(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int sub=HeroSubClass.BATTLEMAGE.ordinal()+1;
            CoopEquipmentSmoke.act(r,p,Kind.CHOOSE_SUBCLASS,sub,0,false);
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.BERSERKER.ordinal()+1,0,false);
            CoopConsumableSmoke.waitDue(r,h);
            float start=Actor.absoluteTime()+h.cooldown(),peerNext=Actor.absoluteTime()+p.cooldown();
            long other=p.actionSpendCount();
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,sub,0,true);
            check(r.driver.recovery(seat)!=null&&r.driver.recovery(seat).kind==Kind.CHOOSE_SUBCLASS
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-start-1f)<.001f
                    &&Math.abs(Actor.absoluteTime()+p.cooldown()-peerNext)<.001f&&p.actionSpendCount()==other,
                    "one-turn owner mastery choice");
            selected(r,seat);
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,sub,0,false);
            int pool=h.talentPointsAvailable(3);
            check(pool>=8,"native tier-three point budget");
            for(int i=0;i<ORIGINAL.length;i++){
                Talent t=ORIGINAL[i];int id=t.ordinal()+1;
                CoopEquipmentSmoke.act(r,p,Kind.UPGRADE_TALENT,id,0,false);
                for(int rank=0;rank<RANKS[i];rank++) {
                    CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,id,rank,true);
                    check(h.rawTalentPoints(t)==rank+1&&p.rawTalentPoints(t)==0,"exact legal owner rank");
                }
                CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,id,0,false);
            }
            for(Talent t:ALTERNATE)CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,t.ordinal()+1,0,false);
            check(h.talentPointsAvailable(3)==pool-8,"eight native points debited, no foreign effects");
            for(int n=0;n<2;n++){
                CoopWorldJournal.Frame f=r.driver.journal().snapshot(n);
                CoopNativeClient.validateFrame(new com.badlogic.gdx.utils.JsonReader().parse(CoopNativeProtocol.frame(f,true,-1)),n);
                check(f.masteryUnlocked&&f.subclass.equals(n==seat?"BATTLEMAGE":"NONE"),"private native subclass frame");
                for(int i=0;i<ORIGINAL.length;i++){
                    boolean seen=false;
                    for(CoopWorldJournal.TalentView row:f.talents)if(row.id==ORIGINAL[i].ordinal()+1){
                        check(row.rank==RANKS[i]&&row.ported&&row.tier==3,"exact private original rank");seen=true;
                    }
                    check(seen==(n==seat),"other class has no private specialist row");
                }
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-battlemage-admission-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                    Bundle root=store.read(),proof=root.getBundle("battlemage_verify");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        Hero h=r.party.heroes()[seat];
                        check(Dungeon.depth==11&&r.party.masteryUnlocked()&&h.id()==proof.getInt("owner")
                                &&r.party.ownerOf(staff(h))==h&&staff(h).level()==6
                                &&Math.abs(staff(h).wand().curCharges+staff(h).wand().partialCharge-proof.getFloat("charge"))<.001f,
                                "actual mastery, owner, staff level and physical charge restored");
                        selected(r,seat);
                        for(int i=0;i<ORIGINAL.length;i++)check(h.rawTalentPoints(ORIGINAL[i])==RANKS[i],"original ranks restored");
                        int c=proof.getInt("cell");
                        check(Actor.findChar(c) instanceof Rat&&Actor.findChar(c).id()==proof.getInt("target"),"original target actor restored");
                        // The controlled defense-zero fixture is not a native
                        // persistent Rat attribute. Reestablish it after reading
                        // the genuine restored actor to guarantee an actual hit.
                        ((Rat)Actor.findChar(c)).defenseSkill=0;
                        CoopWandAreaSmoke.StaffTalentSmoke.original(r,seat,c);
                        CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.BATTLEMAGE.ordinal()+1,0,false);
                        System.out.println("PASS fresh JVM lawful native Battlemage mastery, talents, staff cast/melee, seat "+seat);
                    }
                }
                return;
            }
            try(CoopGeneratedRun r=start(seat)){
                int c=prepare(r,seat);chooseAndTrain(r,seat);
                CoopWandAreaSmoke.StaffTalentSmoke.original(r,seat,c);
                Hero h=r.party.heroes()[seat];Bundle root=r.checkpoint(),proof=new Bundle();
                proof.put("owner",h.id());proof.put("cell",c);proof.put("target",Actor.findChar(c).id());
                proof.put("charge",staff(h).wand().curCharges+staff(h).wand().partialCharge);
                root.put("battlemage_verify",proof);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(root);}
                System.out.println("PASS exact physical mask, lawful Battlemage choice, three actual owner talents, staff cast/melee/checkpoint seat "+seat);
            }
        }
    }
    /** Actual generated native Slimegirl and physical D10 mask. Verifies both
     * production-admitted specialties, mutual exclusion once selected. */
    public static final class WaterSlimeAdmissionSmoke {
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SlimeBall> BALL=
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SlimeBall.class;
        private static void starter(CoopGeneratedRun r,Hero h){
            Item ball=h.belongings.getItem(BALL);Item armor=h.belongings.armor,weapon=h.belongings.weapon;
            check(h.heroClass==HeroClass.SLIMEGIRL&&h.subClass==HeroSubClass.NONE&&h.HT==25&&h.HP==25&&h.STR==9
                    &&armor.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.SlimeArmor.class
                    &&h.belongings.armor.isPermanentlyBound()&&weapon.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SpearOfConqueror.class
                    &&h.belongings.weapon().reachFactor(h)==2&&Math.abs(h.attackDelay()-1.5f)<.001f
                    &&ball!=null&&ball.quantity()==2&&h.quickSlots().getItem(0)==ball
                    &&r.party.ownerOf(armor)==h&&r.party.ownerOf(weapon)==h&&r.party.ownerOf(ball)==h,
                    "actual native class creation STR/HT/physical body/spear reach and delay/projectiles/quickslot owner");
        }
        private static void rank(CoopGeneratedRun r,Hero h,Talent t,int amount){
            for(int p=0;p<amount;p++){
                check(h.rawTalentPoints(t)==p&&h.talents.get(t==Talent.ORIGINAL_MONSTER||t==Talent.WATER_BODY||t==Talent.WATER_REVIVAL||t==Talent.WATER_REGENERATION?2:
                        t==Talent.RESILIENT_MEAL||t==Talent.LIQUID_ARMOR?0:1).containsKey(t),"actual eligible native talent list");
                CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,t.ordinal()+1,p,true);
                check(h.pointsInTalent(t)==p+1,"actual rank committed");
            }
        }
        private static void learn(CoopGeneratedRun r,Hero h,Hero peer){
            if(h.lvl<30)h.upLevel(30-h.lvl); // isolate native rank availability, not fabricated skill points
            check(h.talentPointsAvailable(3)==0&&h.subClass==HeroSubClass.NONE,"original tier three requires a real subclass");
            CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,Talent.ORIGINAL_MONSTER.ordinal()+1,0,false);
            Item body=h.belongings.armor,blade=h.belongings.weapon;
            check(r.party.canChooseSubclass(h,HeroSubClass.DARKSLIME),"other production-admitted native Slime specialty is also eligible before selection");
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.BERSERKER.ordinal()+1,0,false);
            check(r.party.canChooseSubclass(h,HeroSubClass.WATERSLIME),"actual physical mastery entitlement reveals this native specialization");
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.WATERSLIME.ordinal()+1,0,true);
            check(h.subClass==HeroSubClass.WATERSLIME&&h.HT==214&&h.talentPointsAvailable(3)>0&&h.belongings.armor==body&&h.belongings.weapon==blade,
                    "real native mask specialization consumes one action, recalculates max HP, preserves body and spear");
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.WATERSLIME.ordinal()+1,0,false);
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.DARKSLIME.ordinal()+1,0,false);
            int dr=h.belongings.armor.DRMin(),otherDR=peer.belongings.armor.DRMin();
            rank(r,h,Talent.RESILIENT_MEAL,2);rank(r,h,Talent.LIQUID_ARMOR,2);
            check(h.belongings.armor.DRMin()==dr+2&&peer.belongings.armor.DRMin()==otherDR,"native liquid armor actual personal DRMin gain");
            rank(r,h,Talent.TOUGH_MEAL,2);rank(r,h,Talent.SLIME_GREENHOUSE,2);rank(r,h,Talent.ENERGY_ABSORPTION,2);
            rank(r,h,Talent.ORIGINAL_MONSTER,3);rank(r,h,Talent.WATER_BODY,3);rank(r,h,Talent.WATER_REVIVAL,1);rank(r,h,Talent.WATER_REGENERATION,1);
            check(h.HT==259&&h.belongings.armor.isPermanentlyBound()&&h.belongings.armor.level()==5&&h.belongings.armor.tier==5,
                    "real native base and subclass ranks drive max HP and permanent armor level");
        }
        private static void effects(CoopGeneratedRun r,Hero h,Hero peer){
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();moveFixture(r,h,c-1);moveFixture(r,peer,c-w);r.party.refreshVision();
            h.HP=h.HT-100;Buff.detach(h,com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Health.class);
            Item food=new com.shatteredpixel.shatteredpixeldungeon.items.food.Food();check(food.collect(h.belongings.backpack),"actual physical ration fixture");
            Item ration=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.food.Food.class);int count=ration.quantity();
            Buff.affect(h,Hunger.class).affectHunger(-100);
            CoopEquipmentSmoke.act(r,h,Kind.EAT_RATION,CoopItemTransferSmoke.handle(r,h,ration),0,true);
            com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Health health=h.buff(com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Health.class);
            check(ration.quantity()==count-1||count==1&&!h.belongings.backpack.contains(ration),"one physical meal consumed");
            check(h.buff(Talent.ResilientArmor.class)!=null&&h.buff(Talent.ResilientArmor.class).left==5&&health!=null
                    &&Integer.parseInt(health.iconTextDisplay())==22,"native resilient five armor charges and tough + original-monster actual 22 queued recovery");
            check(com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfElements.resist(h,Burning.class)<1f,"original rank2 elemental protection with health pool");
            // Real native body seed, hunger gain and zero-time rank2 activation.
            com.shatteredpixel.shatteredpixeldungeon.plants.Starflower.Seed seed=new com.shatteredpixel.shatteredpixeldungeon.plants.Starflower.Seed();seed.quantity(2);
            check(seed.collect(h.belongings.backpack),"native physical seed stack");
            com.shatteredpixel.shatteredpixeldungeon.plants.Starflower.Seed stack=h.belongings.getItem(seed.getClass());
            int qty=stack.quantity(),hunger=h.buff(Hunger.class).hunger(),mateHunger=peer.buff(Hunger.class).hunger();
            CoopDartSearchSmoke.untilDecision(r,h);h.buff(Hunger.class).affectHunger(-100);float when=Actor.absoluteTime()+h.cooldown();hunger=h.buff(Hunger.class).hunger();mateHunger=peer.buff(Hunger.class).hunger();
            CoopEquipmentSmoke.act(r,h,Kind.SEED_BODY,CoopItemTransferSmoke.handle(r,h,stack),0,true);
            check(stack.quantity()==qty-1&&h.buff(Bless.class)!=null&&h.buff(Hunger.class).hunger()==hunger-30
                    &&peer.buff(Hunger.class).hunger()==mateHunger&&Math.abs(Actor.absoluteTime()+h.cooldown()-when)<.001f,
                    "real rank2 greenhouse exactly one item, actual native bless, 30 own hunger and zero native time");
            h.HP=h.HT;Buff.detach(h,com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Health.class);Buff.detach(h,Talent.ResilientArmor.class);
            int before=h.HP,other=peer.HP;h.damage(100,new com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap(),DamageTag.PHYSICAL);
            check(before-h.HP==h.HT/8&&peer.HP==other,"actual energy absorption rank2 native max damage cap at this owner's HP");
        }
        private static void full(CoopGeneratedRun r,int seat,boolean dual){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];starter(r,h);if(dual)starter(r,peer);
            check(!r.party.masteryUnlocked()&&!r.party.canChooseSubclass(h,HeroSubClass.WATERSLIME),"no mastery without D10 native physical pickup");
            MasterySmoke.prepareUnlocked(r);check(Dungeon.depth==11&&r.party.masteryUnlocked(),"actual full Tengu stages, physical mask, actual D11 native transition");
            if(!dual){check(!r.party.canChooseSubclass(peer,HeroSubClass.WATERSLIME),"other real class cannot steal slime subclass");}
            learn(r,h,peer);effects(r,h,peer);
            if(dual){learn(r,peer,h);effects(r,peer,h);check(h.subClass==HeroSubClass.WATERSLIME&&peer.subClass==HeroSubClass.WATERSLIME,"both real slime owners independently use one physical entitlement");}
            else check(peer.subClass==HeroSubClass.NONE,"unselected peer unchanged");
            check(Dungeon.hero==r.party.heroes()[0],"original primary pointer retained throughout native generated route");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean dual=args[1].equals("dual");String mode=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-water-mastery-actual-"),"0.3.2fix1",1006);
            if(mode.equals("read"))try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int s=0;s<2;s++)r.party.inputs().setConnected(s,true);CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                check(Dungeon.depth==11&&r.party.masteryUnlocked(),"real mastery and D11 saved across JVM");
                for(Hero h:r.party.heroes())if(h.heroClass==HeroClass.SLIMEGIRL){check(h.subClass==HeroSubClass.WATERSLIME&&h.pointsInTalent(Talent.ORIGINAL_MONSTER)==3&&h.pointsInTalent(Talent.ENERGY_ABSORPTION)==2
                        &&h.HT==259&&h.belongings.armor.isPermanentlyBound()&&h.quickSlots().getItem(0)==h.belongings.getItem(BALL),"saved genuine separate native actual class/choice/skills/physical body/quickslot");
                    CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.WATERSLIME.ordinal()+1,0,false);}
            }else{
                HeroClass first=dual||seat==0?HeroClass.SLIMEGIRL:HeroClass.WARRIOR,second=dual||seat==1?HeroClass.SLIMEGIRL:HeroClass.MAGE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(MasterySmoke.tenguSeed(),first,second)){
                    full(r,seat,dual);
                    if(mode.equals("write"))try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
                }
            }
            System.out.println("PASS actual D10 WaterSlime mastery and six base talents seat="+seat+" dual="+dual+" mode="+mode);
        }
    }
    /** Actual second specialization selected from the real D10 physical mask,
     * with the original DarkHook lifecycle and shared native progression. */
    public static final class DarkSlimeAdmissionSmoke {
        private static void darkRank(CoopGeneratedRun r,Hero h,Talent talent,int desired){
            for(int p=0;p<desired;p++){
                check(h.talents.get(2).containsKey(talent)&&h.rawTalentPoints(talent)==p,"actual Dark subclass tier-three list");
                CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,talent.ordinal()+1,p,true);
                check(h.pointsInTalent(talent)==p+1,"native Dark rank earned");
            }
        }
        private static void learn(CoopGeneratedRun r,Hero h,Hero peer){
            if(h.lvl<30)h.upLevel(30-h.lvl);
            check(h.talentPointsAvailable(3)==0&&h.subClass==HeroSubClass.NONE,"original tier three requires a subtype before talents");
            CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,Talent.ORIGINAL_MONSTER.ordinal()+1,0,false);
            Item body=h.belongings.armor,blade=h.belongings.weapon;
            check(r.party.canChooseSubclass(h,HeroSubClass.WATERSLIME),"other production-admitted native Slime specialty is also eligible before selection");
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.BERSERKER.ordinal()+1,0,false);
            check(r.party.canChooseSubclass(h,HeroSubClass.DARKSLIME),"physical real D10 mask enables original Dark specialization");
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.DARKSLIME.ordinal()+1,0,true);
            check(h.subClass==HeroSubClass.DARKSLIME&&h.HT==159&&h.buff(DarkHook.class)!=null&&h.talentPointsAvailable(3)>0
                    &&h.belongings.armor==body&&h.belongings.weapon==blade,"real Dark selection recalculates original 80% HT, installs own hook, retains physical gear");
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.DARKSLIME.ordinal()+1,0,false);
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.WATERSLIME.ordinal()+1,0,false);
            int dr=h.belongings.armor.DRMin(),otherDR=peer.belongings.armor.DRMin();
            WaterSlimeAdmissionSmoke.rank(r,h,Talent.RESILIENT_MEAL,2);WaterSlimeAdmissionSmoke.rank(r,h,Talent.LIQUID_ARMOR,2);
            check(h.belongings.armor.DRMin()==dr+2&&peer.belongings.armor.DRMin()==otherDR,"native liquid armor personal only after real Dark transition");
            WaterSlimeAdmissionSmoke.rank(r,h,Talent.TOUGH_MEAL,2);WaterSlimeAdmissionSmoke.rank(r,h,Talent.SLIME_GREENHOUSE,2);
            WaterSlimeAdmissionSmoke.rank(r,h,Talent.ENERGY_ABSORPTION,2);WaterSlimeAdmissionSmoke.rank(r,h,Talent.ORIGINAL_MONSTER,3);
            darkRank(r,h,Talent.POTENT_OOZE,2);darkRank(r,h,Talent.DARK_GAS,2);darkRank(r,h,Talent.DARK_LIQUID,1);
            check(h.HT==159&&h.belongings.armor.isPermanentlyBound()&&h.belongings.armor.level()==5&&h.belongings.armor.tier==5,
                    "real native Dark base/subclass talents and bound scaled armor");
        }
        private static void hook(CoopGeneratedRun r,Hero h,Hero peer){
            int seat=r.party.slotOf(h);com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat target=CoopEquipmentSmoke.DarkSlimeSmoke.target(r,seat);
            CoopEquipmentSmoke.act(r,h,Kind.DARK_HOOK,peer.pos,0,false);
            check(h.buff(Talent.DarkHookCooldown.class)==null,"default friendly fire blocks native hook without cost");
            CoopDartSearchSmoke.untilDecision(r,h);
            int cell=h.pos+1,previous=target.pos;
            float time=Actor.absoluteTime()+h.cooldown(),peerTime=Actor.absoluteTime()+peer.cooldown();long own=h.actionSpendCount(),other=peer.actionSpendCount();
            Buff peerCD=peer.buff(Talent.DarkHookCooldown.class);
            CoopEquipmentSmoke.act(r,h,Kind.DARK_HOOK,previous,0,true);
            check(target.pos==cell&&target.buff(Roots.class)!=null&&Math.abs(target.buff(Roots.class).cooldown()-4f)<.001f
                    &&target.buff(Ooze.class)==null&&h.buff(Talent.DarkHookCooldown.class)!=null
                    &&Math.abs(h.buff(Talent.DarkHookCooldown.class).cooldown()-65)<.001f&&peer.buff(Talent.DarkHookCooldown.class)==peerCD
                    &&Math.abs(Actor.absoluteTime()+h.cooldown()-time)<.001f&&Math.abs(Actor.absoluteTime()+peer.cooldown()-peerTime)<.001f
                    &&h.actionSpendCount()==own+1&&peer.actionSpendCount()==other,"actual native rank1 Dark zero-time hook, per-owner cooldown and roots");
            CoopEquipmentSmoke.act(r,h,Kind.DARK_HOOK,cell,0,false);
        }
        private static void full(CoopGeneratedRun r,int seat,boolean dual){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];WaterSlimeAdmissionSmoke.starter(r,h);if(dual)WaterSlimeAdmissionSmoke.starter(r,peer);
            check(!r.party.masteryUnlocked()&&!r.party.canChooseSubclass(h,HeroSubClass.DARKSLIME),"no mastery without D10 physical mask");
            MasterySmoke.prepareUnlocked(r);check(Dungeon.depth==11&&r.party.masteryUnlocked(),"actual original Tengu phases/kill/physical mask and next floor");
            if(!dual)check(!r.party.canChooseSubclass(peer,HeroSubClass.DARKSLIME),"different genuine class cannot choose Dark");
            learn(r,h,peer);WaterSlimeAdmissionSmoke.effects(r,h,peer);hook(r,h,peer);
            if(dual){CoopTransitionSmoke.clearThreats(r);learn(r,peer,h);WaterSlimeAdmissionSmoke.effects(r,peer,h);hook(r,peer,h);
                check(h.subClass==HeroSubClass.DARKSLIME&&peer.subClass==HeroSubClass.DARKSLIME&&h.buff(DarkHook.class)!=peer.buff(DarkHook.class),
                        "both genuine Dark actors independently share one native physical mastery entitlement");}
            else check(peer.subClass==HeroSubClass.NONE&&peer.buff(DarkHook.class)==null,"unselected other class remains separate");
            check(Dungeon.hero==r.party.heroes()[0],"native primary retained");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean dual=args[1].equals("dual");String mode=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-dark-mastery-actual-"),"0.3.2fix1",1006);
            if(mode.equals("read"))try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int s=0;s<2;s++)r.party.inputs().setConnected(s,true);CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                check(Dungeon.depth==11&&r.party.masteryUnlocked(),"actual D11 and shared physical entitlement restored");
                for(Hero h:r.party.heroes())if(h.heroClass==HeroClass.SLIMEGIRL){check(h.subClass==HeroSubClass.DARKSLIME&&h.pointsInTalent(Talent.ORIGINAL_MONSTER)==3
                        &&h.pointsInTalent(Talent.ENERGY_ABSORPTION)==2&&h.pointsInTalent(Talent.DARK_LIQUID)==1&&h.HT==159
                        &&h.buff(DarkHook.class)!=null&&h.belongings.armor.isPermanentlyBound()&&h.quickSlots().getItem(0)==h.belongings.getItem(WaterSlimeAdmissionSmoke.BALL)
                        &&h.buff(Talent.DarkHookCooldown.class)!=null,"actual preserved independent original class/subclass/ranks/tool cooldown and physical body/quickslot");
                    CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,HeroSubClass.DARKSLIME.ordinal()+1,0,false);}
            }else{
                HeroClass first=dual||seat==0?HeroClass.SLIMEGIRL:HeroClass.WARRIOR,second=dual||seat==1?HeroClass.SLIMEGIRL:HeroClass.MAGE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(MasterySmoke.tenguSeed(),first,second)){
                    full(r,seat,dual);
                    if(mode.equals("write"))try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
                }
            }
            System.out.println("PASS actual D10 DarkSlime mastery and six base talents seat="+seat+" dual="+dual+" mode="+mode);
        }
    }
    /** Combined real class and both real native specializations in one room. */
    public static final class SlimeJointAdmissionSmoke {
        private static void choose(CoopGeneratedRun r,Hero h,HeroSubClass specialization){
            if(h.lvl<30)h.upLevel(30-h.lvl);
            check(h.subClass==HeroSubClass.NONE&&r.party.canChooseSubclass(h,HeroSubClass.WATERSLIME)&&r.party.canChooseSubclass(h,HeroSubClass.DARKSLIME),
                    "two genuine original options on real Slimegirl after one physical D10 mask");
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_SUBCLASS,specialization.ordinal()+1,0,true);
            check(h.subClass==specialization&&!r.party.canChooseSubclass(h,HeroSubClass.DARKSLIME)&&!r.party.canChooseSubclass(h,HeroSubClass.WATERSLIME),"native one permanent own specialization choice");
            WaterSlimeAdmissionSmoke.rank(r,h,Talent.ORIGINAL_MONSTER,3);
            WaterSlimeAdmissionSmoke.rank(r,h,Talent.ENERGY_ABSORPTION,2);
            if(specialization==HeroSubClass.WATERSLIME){WaterSlimeAdmissionSmoke.rank(r,h,Talent.WATER_BODY,3);WaterSlimeAdmissionSmoke.rank(r,h,Talent.WATER_REVIVAL,1);
                WaterSlimeAdmissionSmoke.rank(r,h,Talent.WATER_REGENERATION,1);}
            else{DarkSlimeAdmissionSmoke.darkRank(r,h,Talent.POTENT_OOZE,2);DarkSlimeAdmissionSmoke.darkRank(r,h,Talent.DARK_GAS,2);DarkSlimeAdmissionSmoke.darkRank(r,h,Talent.DARK_LIQUID,1);}
        }
        private static void verify(CoopGeneratedRun r,int water){
            Hero a=r.party.heroes()[water],b=r.party.heroes()[1-water];
            check(r.party.masteryUnlocked()&&a.heroClass==HeroClass.SLIMEGIRL&&b.heroClass==HeroClass.SLIMEGIRL
                    &&a.subClass==HeroSubClass.WATERSLIME&&b.subClass==HeroSubClass.DARKSLIME&&a.HT==259&&b.HT==159
                    &&a.pointsInTalent(Talent.ORIGINAL_MONSTER)==3&&b.pointsInTalent(Talent.ORIGINAL_MONSTER)==3
                    &&a.pointsInTalent(Talent.WATER_BODY)==3&&b.pointsInTalent(Talent.WATER_BODY)==0&&a.pointsInTalent(Talent.DARK_LIQUID)==0&&b.pointsInTalent(Talent.DARK_LIQUID)==1
                    &&a.buff(DarkHook.class)==null&&b.buff(DarkHook.class)!=null
                    &&r.party.ownerOf(a.belongings.armor)==a&&r.party.ownerOf(b.belongings.armor)==b
                    &&a.belongings.armor!=b.belongings.armor&&Dungeon.hero==r.party.heroes()[0],"actual same-room distinct specializations, private talent pools, body armor and native Hook ownership");
        }
        private static void nativeActions(CoopGeneratedRun r,int water){
            Hero h=r.party.heroes()[water],peer=r.party.heroes()[1-water];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlimeMucus m=CoopEquipmentSmoke.WaterSlimeSmoke.split(r,water,1);
            CoopEquipmentSmoke.WaterSlimeSmoke.position(r,h,peer,m);h.HP=50;
            CoopEquipmentSmoke.act(r,peer,Kind.SLIME_ABSORB,m.id(),0,false);
            int before=h.HP,other=peer.HP,id=m.id();CoopDartSearchSmoke.untilDecision(r,h);before=h.HP;other=peer.HP;
            float time=Actor.absoluteTime()+h.cooldown();CoopEquipmentSmoke.act(r,h,Kind.SLIME_ABSORB,id,0,true);
            check(h.HP-before==(int)(h.HT*.125)&&peer.HP==other&&Actor.findById(id)==null&&Math.abs(Actor.absoluteTime()+h.cooldown()-time)<.001f,
                    "actual Water owner alone absorbs its native unit in mixed subtype room, zero time");
            DarkSlimeAdmissionSmoke.hook(r,peer,h);verify(r,water);
            check(h.buff(Talent.SlimeMucusCooldown.class)!=null&&h.buff(Talent.DarkHookCooldown.class)==null
                    &&peer.buff(Talent.DarkHookCooldown.class)!=null&&peer.buff(Talent.SlimeMucusCooldown.class)==null,"native separate simultaneous cooldowns for different specializations");
        }
        public static void main(String[] args)throws Exception{
            int water=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-slime-joint-actual-"),"0.3.2fix1",1006);
            if(mode.equals("read"))try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                verify(r,water);check(r.party.heroes()[water].buff(Talent.SlimeMucusCooldown.class)!=null
                        &&r.party.heroes()[1-water].buff(Talent.DarkHookCooldown.class)!=null,"actual joint mixed native cooldown persistence");
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(MasterySmoke.tenguSeed(),HeroClass.SLIMEGIRL,HeroClass.SLIMEGIRL)){
                for(Hero h:r.party.heroes())WaterSlimeAdmissionSmoke.starter(r,h);
                MasterySmoke.prepareUnlocked(r);check(Dungeon.depth==11,"actual mixed room D10 physical mastery route");
                choose(r,r.party.heroes()[water],HeroSubClass.WATERSLIME);choose(r,r.party.heroes()[1-water],HeroSubClass.DARKSLIME);
                verify(r,water);nativeActions(r,water);
                if(mode.equals("write"))try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
            }
            System.out.println("PASS actual Water+Dark mixed native same-room admission and ownership water seat="+water+" mode="+mode);
        }
    }

    /** Continue a genuine mixed Water+Dark D11 checkpoint through the native
     * D15 and D20 encounters; crown abilities use the actual physical reward. */
    public static final class SlimeCrownAdmissionSmoke {
        private static void enterD20(CoopGeneratedRun r){
            check(Dungeon.depth==11&&r.party.masteryUnlocked()&&!r.party.crownUnlocked(),"authentic mixed D11 route checkpoint");
            for(int depth=11;depth<15;depth++){
                check(Dungeon.depth==depth,"actual floor route "+depth);CoopTransitionSmoke.clearThreats(r);descend(r);
            }
            // Controlled vitality only; actual native bosses and phases execute.
            for(Hero h:r.party.heroes())h.HP=h.HT=2000;
            if(r.floor instanceof CavesBossLevel){
                CoopDM300Smoke.enter(r);CoopDM300Smoke.abilities(r);CoopDM300Smoke.charged(r);CoopDM300Smoke.finish(r);
            }else if(r.floor instanceof HuntressBossLevel){
                CoopHuntressBossSmoke.enter(r);CoopHuntressBossSmoke.aim(r);CoopHuntressBossSmoke.fire(r);CoopHuntressBossSmoke.warden(r);
                CoopHuntressBossSmoke.mark(r);CoopHuntressBossSmoke.claim(r);CoopHuntressBossSmoke.teleport(r);CoopHuntressBossSmoke.finish(r,false);
            }else throw new AssertionError("unexpected actual D15 class "+r.floor.getClass());
            for(int depth=16;depth<20;depth++){
                check(Dungeon.depth==depth,"actual original floor "+depth);CoopTransitionSmoke.clearThreats(r);descend(r);
            }
            check(Dungeon.depth==20&&r.floor instanceof CityBossLevel,"actual D20 generated City boss");
            for(Hero h:r.party.heroes())h.HP=h.HT=2000;
            CoopDwarfKingRecoverySmoke.enter(r);DwarfKing boss=CoopDwarfKingRecoverySmoke.boss(r);
            CoopDwarfKingRecoverySmoke.phase2(r,boss,false);CoopDwarfKingRecoverySmoke.phase3(r,boss);
            CoopDwarfKingRecoverySmoke.deferred(r,boss);CoopDwarfKingRecoverySmoke.clearBoss(r,boss);
            CoopTransitionSmoke.clearThreats(r);
            Hero owner=r.party.heroes()[0];int c=findDrop(r,KingsCrown.class);moveFixture(r,owner,c);r.party.refreshVision();int id=-1;
            for(CoopWorldJournal.HeapView heap:r.driver.journal().snapshot(0).visibleHeaps)if(heap.cell==c)id=heap.itemHandle;
            check(id>0,"actual D20 native physical crown handle");CoopEquipmentSmoke.act(r,owner,Kind.PICKUP_ITEM,id,0,true);
            check(r.party.crownUnlocked()&&!r.floor.locked,"actual physical crown and native victory unlock");
            for(Hero hero:r.party.heroes()){hero.updateHT(false);hero.HP=hero.HT;
                Buff.detach(hero,com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Health.class);
                Buff.detach(hero,Talent.ResilientArmor.class);Buff.detach(hero,Barrier.class);Buff.detach(hero,Healing.class);}
            System.out.println("PASS native D11→D15→D20 actual phases and real physical crown from two genuine previously selected specializations");
        }
        private static void learnCrown(CoopGeneratedRun r,int seat,String ability){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            check(h.subClass!=HeroSubClass.NONE&&peer.subClass!=HeroSubClass.NONE&&h.armorAbility==null&&peer.armorAbility==null
                    &&r.party.crownUnlocked(),"both genuine native specializations preserved before independent Crown choice");
            CoopTransitionSmoke.clearThreats(r);
            check(new com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration().identify(false).collect(h.belongings.backpack),"physical native crown inspiration fixture");
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            if(ability.equals("spring")){
                moveFixture(r,h,c-1);moveFixture(r,peer,c-w-1);r.party.refreshVision();
                check(new com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor().identify(false).collect(h.belongings.backpack),"native replacement forbidden fixture");
                CoopEquipmentSmoke.SlimeBaseSpringSmoke.choose(r,seat);
                h.HP=h.HT-100;peer.HP=12;Buff.detach(h,com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Health.class);Buff.detach(peer,com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Health.class);
                com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor armor=(com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor)h.belongings.armor;armor.charge=100;
                CoopDartSearchSmoke.untilDecision(r,h);long before=h.actionSpendCount(),other=peer.actionSpendCount();
                CoopEquipmentSmoke.act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
                check(h.actionSpendCount()==before+1&&peer.actionSpendCount()==other&&Math.abs(armor.charge-50)<.001f
                        &&Integer.parseInt(h.buff(com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Health.class).iconTextDisplay())==67
                        &&Integer.parseInt(peer.buff(com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Health.class).iconTextDisplay())==67,
                        "native selected actual Spring crown 50 charge/one turn/67 original healing for both living actors");
            }else if(ability.equals("mad")){
                moveFixture(r,h,c-1);moveFixture(r,peer,c-w-1);r.party.refreshVision();
                CoopWandAreaSmoke.rat(r,c,31,31);
                CoopEquipmentSmoke.MadSlimeSmoke.choose(r,seat,"bonus");CoopEquipmentSmoke.MadSlimeSmoke.cast(r,seat,c,"bonus");
            }else{
                check(ability.equals("rapid"),"known crown test branch");moveFixture(r,h,c);moveFixture(r,peer,c-w);
                Elemental.FireElemental elemental=new Elemental.FireElemental();elemental.pos=c+1;elemental.HP=elemental.HT=100;elemental.state=elemental.PASSIVE;
                r.floor.mobs.add(elemental);Actor.add(elemental);
                Level.set(c-1,Terrain.SECRET_TRAP);r.floor.setTrap(new com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrippingTrap().hide(),c-1);
                Level.set(c+w,Terrain.GRASS);r.party.refreshVision();
                CoopEquipmentSmoke.RapidWaterSmoke.choose(r,seat,4);CoopEquipmentSmoke.RapidWaterSmoke.launch(r,seat,c,4);
                evolveD20(r,seat,c);
                check(h.rawTalentPoints(Talent.NEW_TRAP)==0,"unadmitted New Trap remains closed despite real supported native crown");
            }
            check(h.armorAbility!=null&&peer.armorAbility==null&&h.belongings.armor.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.SlimeGirlArmor.class
                    &&h.belongings.armor.isPermanentlyBound()&&r.party.ownerOf(h.belongings.armor)==h&&r.party.ownerOf(peer.belongings.armor)==peer,
                    "genuine actual Crown upgrades and retains private physical body only for selected owner");
        }
        /** Physical target/terrain and vitality setup only on restored genuine D20.
         * Class, mastery, Crown unlock and subsequent actions all remain native. */
        public static int wireFixture(CoopGeneratedRun r,int seat,String ability){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            check(Dungeon.depth==20&&r.party.crownUnlocked()&&r.party.masteryUnlocked()
                    &&h.heroClass==HeroClass.SLIMEGIRL&&peer.heroClass==HeroClass.SLIMEGIRL
                    &&h.subClass!=peer.subClass&&h.subClass!=HeroSubClass.NONE&&peer.subClass!=HeroSubClass.NONE
                    &&h.armorAbility==null&&peer.armorAbility==null,"restored genuine D20 specialization/crown checkpoint, no class reassignment");
            CoopTransitionSmoke.clearThreats(r);int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            check(new com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration().identify(false).collect(h.belongings.backpack),"physical inspiration fixture");
            if(ability.equals("rapid")){
                moveFixture(r,h,c);moveFixture(r,peer,c-w);
                Elemental.FireElemental e=new Elemental.FireElemental();e.pos=c+1;e.HP=e.HT=100;e.state=e.PASSIVE;r.floor.mobs.add(e);Actor.add(e);
                Level.set(c-1,Terrain.SECRET_TRAP);r.floor.setTrap(new com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrippingTrap().hide(),c-1);
                Level.set(c+w,Terrain.GRASS);
            }else{
                moveFixture(r,h,c-1);moveFixture(r,peer,c-w-1);
                h.HP=h.HT-100;if(ability.equals("spring"))peer.HP=12;
                else if(ability.equals("mad")){
                    CoopWandAreaSmoke.rat(r,c,31,31);
                    // Controlled charged-equipment fixture: native ring/charger ticks,
                    // not an injected charge or bypass after the real wire choice.
                    check(h.belongings.ring==null,"free physical ring slot in checkpoint");
                    com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy ring=new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy();
                    ring.level(40);ring.identify(false);h.belongings.ring=ring;ring.activate(h);
                }
            }
            r.party.refreshVision();return c;
        }
        private static void evolveD20(CoopGeneratedRun r,int seat,int center){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];int peerCell=peer.pos,peerHP=peer.HP;
            Char elemental=Actor.findChar(center+1);int hp=elemental.HP;long dealt=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            check(Dungeon.scalingDepth()==20&&elemental instanceof Elemental.FireElemental,"native D20 scaling depth and real elemental");
            boolean ran=false;
            for(int i=0;i<500;i++){
                Actor due=r.driver.due();
                if(due==CoopEquipmentSmoke.RapidWaterSmoke.water(r)){CoopTransitionSmoke.advance(r);ran=true;break;}
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopTransitionSmoke.advance(r);
            }
            check(ran&&r.floor.water[center]&&r.floor.water[center-1]&&r.floor.water[center+r.floor.width()]
                    &&r.floor.traps.get(center-1)==null&&CoopEquipmentSmoke.RapidWaterSmoke.fire(r).cur[center+r.floor.width()]==0,"actual native D20 water conversion, trap and fire removal");
            check(elemental.pos==center+3&&elemental.HP==hp-5&&r.party.combatStats().run(seat).dealt-dealt==5
                    &&r.party.combatStats().run(1-seat).dealt==other&&peer.pos==peerCell&&peer.HP==peerHP,
                    "native D20 formula 1+scalingDepth/5=5, exact two-cell knockback credited only to caster, peer unchanged");
            CoopEquipmentSmoke.StoneChoiceSmoke.frames(r);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-slime-crown-actual-"),"0.3.2fix1",1006);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                if(mode.equals("prepare")){enterD20(r);try(CoopRoomStore out=new CoopRoomStore(Paths.get(args[3]))){out.write(r.checkpoint());}}
                else if(mode.startsWith("read-")){
                    Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];String expected=mode.endsWith("spring")?"SpringSpell":mode.endsWith("mad")?"MadSlime":"RapidWaterfall";
                    check(r.party.crownUnlocked()&&h.armorAbility!=null&&h.armorAbility.getClass().getSimpleName().equals(expected)&&peer.armorAbility==null
                            &&h.belongings.armor.isPermanentlyBound()&&r.party.ownerOf(h.belongings.armor)==h,"fresh JVM actual native Crown and private body ownership");
                }else{learnCrown(r,seat,mode);try(CoopRoomStore out=new CoopRoomStore(Paths.get(args[3]))){out.write(r.checkpoint());}}
            }
            System.out.println("PASS actual original Slime D20 crown seat="+seat+" mode="+mode);
        }
    }

    /** Production admission refusal tests: never trust diagnostic forged state. */
    public static final class SlimeAdmissionGateSmoke {
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-slime-admission-gate-"),"0.3.2fix1",1006);
            com.watabou.utils.Bundle bad;
            if(mode.equals("rank"))try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                Hero h=r.party.heroes()[seat];check(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.RapidWaterfall&&h.rawTalentPoints(Talent.NEW_TRAP)==0,"real native pre-forge checkpoint crown");
                h.talents.get(3).put(Talent.NEW_TRAP,4);bad=r.checkpoint();
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(MasterySmoke.tenguSeed(),HeroClass.SLIMEGIRL,HeroClass.SLIMEGIRL)){
                Hero h=r.party.heroes()[seat];WaterSlimeAdmissionSmoke.starter(r,h);
                if(mode.equals("subclass"))h.subClass=HeroSubClass.BERSERKER;
                else if(mode.equals("crown"))h.armorAbility=new com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.HeroicLeap();
                else throw new AssertionError("unknown admission negative mode");
                bad=r.checkpoint();
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.restore(bad)){throw new AssertionError("forged unsupported Slime state entered production");}
            catch(java.io.IOException expected){check(expected.getCause() instanceof IllegalArgumentException&&Dungeon.hero==null&&CoopParty.active()==null,"actual invalid restored state safely refused");}
            System.out.println("PASS production slime admission forged "+mode+" rejected seat="+seat);
        }
    }

    /** Both actual native specialization members from an admitted, genuine D20
     * physical Crown room through native Yog, settlement and separate ascent. */
    public static final class SlimeTerminalAdmissionSmoke {
        static void state(CoopGeneratedRun r,int water){
            Hero a=r.party.heroes()[water],b=r.party.heroes()[1-water];
            check(a.heroClass==HeroClass.SLIMEGIRL&&b.heroClass==HeroClass.SLIMEGIRL&&a.subClass==HeroSubClass.WATERSLIME&&b.subClass==HeroSubClass.DARKSLIME
                    &&r.party.masteryUnlocked()&&r.party.crownUnlocked()&&Dungeon.hero==r.party.heroes()[0]
                    &&a.pointsInTalent(Talent.ORIGINAL_MONSTER)==3&&b.pointsInTalent(Talent.ORIGINAL_MONSTER)==3
                    &&a.pointsInTalent(Talent.WATER_BODY)==3&&b.pointsInTalent(Talent.WATER_BODY)==0
                    &&a.pointsInTalent(Talent.DARK_LIQUID)==0&&b.pointsInTalent(Talent.DARK_LIQUID)==1
                    &&a.buff(DarkHook.class)==null&&b.buff(DarkHook.class)!=null,"actual separate real Slime specializations and native talent pools");
            check(a.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.SpringSpell
                    &&b.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.MadSlime
                    &&a.belongings.armor.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.SlimeGirlArmor.class
                    &&b.belongings.armor.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.SlimeGirlArmor.class
                    &&a.belongings.armor!=b.belongings.armor&&r.party.ownerOf(a.belongings.armor)==a&&r.party.ownerOf(b.belongings.armor)==b
                    &&a.belongings.armor.isPermanentlyBound()&&b.belongings.armor.isPermanentlyBound(),"native different private evolved body armor and abilities across floors");
        }
        static void save(CoopGeneratedRun r,String path)throws Exception{try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(r.checkpoint());}}
        public static void main(String[] args)throws Exception{
            int water=Integer.parseInt(args[0]);String mode=args[1],path=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-slime-terminal-actual-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopYogBossSmoke.restore(Paths.get(path))){
                if(mode.equals("prepare")){
                    check(Dungeon.depth==20&&r.party.crownUnlocked()&&r.party.masteryUnlocked(),"actual saved D20 physical native Crown");
                    Hero dark=r.party.heroes()[1-water];check(dark.armorAbility==null&&dark.subClass==HeroSubClass.DARKSLIME,"genuine Dark counterpart has not yet chosen Crown");
                    CoopEquipmentSmoke.MadSlimeSmoke.chooseCrown(r,1-water);state(r,water);
                    CoopYogBossSmoke.FriarTerminal.supply(r);CoopTransitionSmoke.clearThreats(r);
                    // The saved real Spring recovery and second Crown spend must
                    // drain on the scheduler before a valid team stair vote.
                    CoopDwarfKingRecoverySmoke.waitFor(r,()->r.driver.recovery(0)==null&&r.driver.recovery(1)==null
                            &&r.party.inputs().mode()==CoopActorInputs.Mode.EXPLORATION,"both native Crown recovery clocks drain before D21");
                    descend(r);
                    for(int depth=21;depth<24;depth++){
                        check(Dungeon.depth==depth,"actual native Halls floor "+depth);CoopYogBossSmoke.FriarTerminal.supply(r);
                        CoopTransitionSmoke.clearThreats(r);descend(r);
                    }
                    CoopYogBossSmoke.descendFromCheckpoint(r,0);CoopYogBossSmoke.enter(r);CoopYogBossSmoke.aim(r);CoopYogBossSmoke.finishWarning(r);CoopYogBossSmoke.phases(r);
                    state(r,water);CoopDwarfKingRecoverySmoke.waitFor(r,()->r.driver.recovery(0)==null&&r.driver.recovery(1)==null,"actual native Slime recovery");
                    check(Dungeon.depth==25&&countAsh(r)==1&&!r.floor.locked,"real native Yog death, exactly one material boss ash, native exit");
                    save(r,args[3]);
                }else if(mode.equals("settle")||mode.equals("ascent")){
                    state(r,water);check(Dungeon.depth==25&&countAsh(r)==1,"actual saved D25 boss-death checkpoint");CoopYogBossSmoke.FriarTerminal.supply(r);
                    if(mode.equals("settle")){CoopEndgameSmoke.prepare(r);CoopEndgameSmoke.victory(r);}
                    else{CoopAscentSmoke.enter(r);CoopAscentSmoke.killReceipt(r);CoopAscentSmoke.returnSurface(r);}
                    state(r,water);save(r,args[3]);
                }else{
                    if(mode.equals("read-settle"))CoopEndgameSmoke.verifyWon(r);
                    else if(mode.equals("read-ascent"))CoopAscentSmoke.verifyWon(r);
                    else throw new AssertionError("unknown native terminal mode");
                    state(r,water);
                }
            }
            System.out.println("PASS genuine Water+Dark mixed native terminal and ownership water seat="+water+" mode="+mode);
        }
    }
}
