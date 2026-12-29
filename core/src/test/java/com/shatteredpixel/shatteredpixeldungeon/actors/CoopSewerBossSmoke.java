package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.badlogic.gdx.utils.JsonReader;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.WornKey;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.SoulEmberSeal;
import com.shatteredpixel.shatteredpixeldungeon.levels.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import java.nio.file.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopFirstShopSmoke.*;

/** Isolated actual generated D5 boss mechanics. Travel, positioning and health
 * fixtures are intentional; natural two-client playthrough is a separate gate. */
public final class CoopSewerBossSmoke {
    static Mob boss(CoopGeneratedRun r){
        for(Mob m:r.floor.mobs)if(m instanceof Goo||m instanceof WarriorBoss)return m;
        throw new AssertionError("missing generated D5 boss");
    }
    static void tick(CoopGeneratedRun r){
        Actor due=r.driver.due();
        if(due instanceof Hero&&((Hero)due).paralysed==0&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
            CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
        CoopFloorDriver.Result result=r.driver.advanceOne();
        check(result==CoopFloorDriver.Result.ADVANCED||result==CoopFloorDriver.Result.NEED_INPUT,"native boss actor boundary "+result);
    }
    static boolean warning(CoopGeneratedRun r,int mask){
        boolean found=false;
        for(int slot=0;slot<2;slot++){
            CoopWorldJournal.Frame f=r.driver.journal().snapshot(slot);
            int[] data=f.hazards();
            for(int i=0;i<data.length;i+=2)if((data[i+1]&mask)!=0){
                check(f.renderFov()[data[i]],"personal native warning only");found=true;
            }
            CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(f,true,r.party.inputs().lastSequence(slot))),slot);
        }
        return found;
    }
    static void travel(CoopGeneratedRun r){
        for(int d=1;d<5;d++){
            check(Dungeon.depth==d,"native generated depth");
            CoopTransitionSmoke.clearThreats(r);descend(r);
        }
        check(Dungeon.depth==5&&r.floor instanceof SewerBossLevel,"native sewer boss floor");
    }
    static int cellAt(Level l,int center,int min,int max,Hero member){
        for(int c=0;c<l.length();c++)if(l.insideMap(c)&&l.passable[c]&&!l.pit[c]&&l.distance(center,c)>=min
                &&l.distance(center,c)<=max&&(Actor.findChar(c)==null||Actor.findChar(c)==member)
                &&c!=l.entrance()&&c!=l.exit())return c;
        throw new AssertionError("legal native boss fixture location");
    }
    static boolean ability(CoopGeneratedRun r,Mob boss,Path save)throws Exception{
        return ability(r,boss,save,false);
    }
    static boolean ability(CoopGeneratedRun r,Mob boss,Path save,boolean lure)throws Exception{
        Hero a=r.party.heroes()[0],b=r.party.heroes()[1];
        a.HT=b.HT=a.HP=b.HP=500;
        moveFixture(r,a,cellAt(r.floor,boss.pos,6,30,a));
        moveFixture(r,b,cellAt(r.floor,boss.pos,1,1,b));
        long before=r.party.combatStats().run(1).taken;
        for(int i=0;i<600&&r.party.combatStats().run(1).taken==before;i++)tick(r);
        check(r.party.combatStats().run(1).taken>before&&b.HP<b.HT,"native boss attacks secondary hero");
        check(r.floor.locked&&a.buff(LockedFloor.class)!=null&&b.buff(LockedFloor.class)!=null&&Dungeon.hero==a,"native seal affects both, no hero swapping");
        boolean seen=false,completed=false;
        if(boss instanceof Goo){
            for(int i=0;i<1200;i++){
                a.HP=a.HT;b.HP=b.HT;
                if(warning(r,4194304)){
                    seen=true;if(save!=null){saveWarning(r,save);return false;}
                }
                else if(seen){completed=true;break;}
                tick(r);
            }
            check(seen&&completed,"real Goo charging warning evolves and resolves");
            check(boss.isAlive(),"native goo alive after attack phase");
        }else{
            // Low health naturally enables the original leap regardless of distance.
            boss.HP=15;
            WarriorBoss warrior=(WarriorBoss)boss;
            boolean movedOut=false,retargeted=false;
            for(int i=0;i<1600;i++){
                a.HP=a.HT;b.HP=b.HT;
                if(warning(r,8388608)){
                    if(!seen)check(boss.cooldown()>=1.999f,"ordinary native committed warning has two ticks");
                    seen=true;if(save!=null){saveWarning(r,save);return false;}
                }
                int[] marked=warrior.coopWarningCells();
                if(marked.length>0&&!movedOut){
                    moveFixture(r,b,safeOutside(r,warrior,b,marked));
                    check(java.util.Arrays.equals(marked,warrior.coopWarningCells()),"moving target does not move committed warning");
                    movedOut=true;
                    if(lure){
                        int food=safeOutside(r,warrior,a,marked);
                        r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.food.Food(),food);
                    }
                }
                if(seen&&boss.buff(Paralysis.class)!=null){completed=true;break;}
                int hpA=a.HP,hpB=b.HP,cellA=a.pos,cellB=b.pos;
                boolean bossDue=r.driver.due()==boss;
                tick(r);
                if(bossDue&&marked.length>0&&boss.buff(Paralysis.class)!=null){
                    check(java.util.Arrays.binarySearch(marked,boss.pos)>=0,"landing inside last actual warning");
                    if(java.util.Arrays.binarySearch(marked,cellA)<0)check(a.HP==hpA,"outside warning seat 0 avoids leap damage");
                    if(java.util.Arrays.binarySearch(marked,cellB)<0)check(b.HP==hpB,"outside warning seat 1 avoids leap damage");
                }else if(marked.length>0&&warrior.coopWarningCells().length>0&&!java.util.Arrays.equals(marked,warrior.coopWarningCells())){
                    check(!retargeted,"at most one food retarget in a warning phase");
                    check(boss.cooldown()>=1.999f,"food retarget gets independent two-tick warning");
                    retargeted=true;
                }
            }
            check(seen&&completed&&movedOut,"real Warrior committed warning, synchronous leap and native recovery paralysis");
            if(lure)check(retargeted,"actual food bait received a distinct warning before leap");
            check(Actor.findChar(boss.pos)==boss,"native leap landing occupancy");
        }
        check(r.party.bothActive(),"native abilities leave fixture pair active");
        System.out.println("PASS generated "+boss.getClass().getSimpleName()+" native target, special warning/attack and independent clocks");
        return true;
    }
    /** Generated boss fixture: put an ordinary seat in a real announced
     * radius-two footprint, then execute two actual scheduled movements.
     * No scripted teleport after the warning-start placement. */
    static void twoStepWarning(CoopGeneratedRun r,WarriorBoss boss,int slot){
        Hero a=r.party.heroes()[0],b=r.party.heroes()[1],h=r.party.heroes()[slot];
        a.HT=b.HT=a.HP=b.HP=500;
        moveFixture(r,a,cellAt(r.floor,boss.pos,6,30,a));
        moveFixture(r,b,cellAt(r.floor,boss.pos,1,1,b));
        boss.HP=15;
        for(int i=0;i<1600&&boss.coopWarningCells().length==0;i++)tick(r);
        int[] mark=boss.coopWarningCells();
        check(mark.length>0&&boss.cooldown()>=1.999f,"native two-tick warning dispatched");
        float deadline=Actor.absoluteTime()+boss.cooldown();
        Level l=r.floor;int from=-1,mid=-1,to=-1;
        for(int pass=0;pass<2&&from<0;pass++){
            // Prefer a center cell actually requiring two steps (no safe
            // adjacent cell), but every selected pair exercises two spends.
            for(int c:mark)if(from<0&&escapeCell(l,c,h)){
                boolean immediate=false;
                for(int n=0;n<l.length();n++)if(l.distance(c,n)==1&&escapeCell(l,n,h)
                        &&java.util.Arrays.binarySearch(mark,n)<0){immediate=true;break;}
                if(pass==0&&immediate)continue;
                for(int m:mark)if(from<0&&l.distance(c,m)==1&&escapeCell(l,m,h)){
                    for(int n=0;n<l.length();n++)if(l.distance(m,n)==1&&l.distance(c,n)==2&&escapeCell(l,n,h)
                            &&java.util.Arrays.binarySearch(mark,n)<0){from=c;mid=m;to=n;break;}
                }
            }
        }
        check(from>=0,"generated warning has traversable two-step escape");
        moveFixture(r,h,from);
        check(java.util.Arrays.equals(mark,boss.coopWarningCells()),"committed warning unchanged by controlled initial placement");
        long spends=h.actionSpendCount(),other=r.party.heroes()[1-slot].actionSpendCount();
        CoopDartSearchSmoke.send(r,h,Kind.CELL,mid);
        check(h.pos==mid&&java.util.Arrays.equals(mark,boss.coopWarningCells()),"first native move crosses warning before leap");
        CoopDartSearchSmoke.send(r,h,Kind.CELL,to);
        check(h.pos==to&&h.actionSpendCount()>=spends+2&&Actor.absoluteTime()<=deadline+.001f
                &&java.util.Arrays.equals(mark,boss.coopWarningCells()),"second native move leaves warning before impact pos="+h.pos+" expected="+to+" spends="+(h.actionSpendCount()-spends)+" time="+Actor.absoluteTime()+" deadline="+deadline+" warning="+java.util.Arrays.equals(mark,boss.coopWarningCells()));
        check(r.party.heroes()[1-slot].actionSpendCount()>other,"partner independently acts during escape");
        int hp=h.HP;boolean completed=false;
        for(int i=0;i<600;i++){
            if(boss.buff(Paralysis.class)!=null&&boss.coopWarningCells().length==0){completed=true;break;}
            tick(r);
        }
        check(completed&&h.HP==hp,"outside original warning avoids actual native leap damage");
        System.out.println("PASS generated WarriorBoss ordinary seat "+slot+" two native movements before announced leap "+from+"->"+mid+"->"+to);
    }
    private static boolean escapeCell(Level l,int c,Hero owner){
        if(!l.insideMap(c)||!l.passable[c]||l.pit[c]||l.traps.get(c)!=null||l.heaps.get(c)!=null
                ||c==l.entrance()||c==l.exit()||l.map[c]==Terrain.DOOR)return false;
        return Actor.findChar(c)==null||Actor.findChar(c)==owner;
    }
    static int safeOutside(CoopGeneratedRun r,WarriorBoss boss,Hero h,int[] marked){
        int best=-1,distance=Integer.MAX_VALUE;
        for(int c=0;c<r.floor.length();c++)if(r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.pit[c]
                &&Actor.findChar(c)==null&&java.util.Arrays.binarySearch(marked,c)<0&&boss.fieldOfView!=null&&boss.fieldOfView[c]){
            int d=r.floor.distance(h.pos,c);
            if(d<distance){best=c;distance=d;}
        }
        check(best>=0,"visible safe outside actual committed warning");return best;
    }
    static void saveWarning(CoopGeneratedRun r,Path path)throws Exception{
        Files.createDirectories(path);
        try(CoopRoomStore store=new CoopRoomStore(path)){store.write(r.checkpoint());}
        System.out.println("PASS active original D5 warning checkpoint written");
    }
    static void resumeWarning(CoopGeneratedRun r,Mob boss){
        int bit=boss instanceof Goo?4194304:8388608;
        check(warning(r,bit)&&r.floor.locked,"same native warning after fresh process restore");
        boolean completed=false;
        for(int i=0;i<1200;i++){
            for(Hero h:r.party.heroes())h.HP=h.HT;
            if(!warning(r,bit)&&(boss instanceof Goo||boss.buff(Paralysis.class)!=null)){completed=true;break;}
            tick(r);
        }
        check(completed,"restored native special actually resolves");
        System.out.println("PASS restarted native "+boss.getClass().getSimpleName()+" active warning and subsequent attack/recovery");
    }
    static void finish(CoopGeneratedRun r,Mob boss){
        Hero a=r.party.heroes()[0],b=r.party.heroes()[1];
        int ash=CoopTenguSmoke.countAsh(r);
        damageBoss(r,boss,b,10000);
        check(!boss.isAlive()&&!r.floor.locked&&Actor.findById(boss.id())==null,"native boss death and unseal");
        check(CoopTenguSmoke.countAsh(r)==ash+1,"exactly one physical soul ember seal");
        boss.die(b);check(CoopTenguSmoke.countAsh(r)==ash+1,"idempotent boss defeat");
        for(Hero h:r.party.heroes())check(h.buff(LockedFloor.class)==null,"each hero released from locked floor");
        long bSpend=b.actionSpendCount();boolean controlled=b.paralysed>0;
        for(int i=0;a.paralysed>0||b.paralysed>0;i++){
            check(i<200,"native paralysis debt expires without user input");tick(r);
        }
        if(controlled)check(b.actionSpendCount()>bSpend,"native personal control tick spent automatically");
        // A damage/mode boundary can revoke old intent; synchronize before issuing pickup.
        r.driver.advanceOne();
        moveFixture(r,b,findDrop(r,SoulEmberSeal.class));act(r,b,Kind.PICKUP_ASH,-1);
        check(r.party.ledger().seals()==1,"secondary picks shared ash");
        moveFixture(r,b,findDrop(r,WornKey.class));act(r,b,Kind.PICKUP_KEY,-1);
        for(int c=0;c<r.floor.length();c++)if(r.floor.map[c]==Terrain.LOCKED_EXIT){
            moveFixture(r,a,CoopTransitionSmoke.adjacent(r.floor,c));act(r,a,Kind.UNLOCK,c);break;
        }
        CoopTransitionSmoke.clearThreats(r);descend(r);
        check(Dungeon.depth==6&&r.party.heroes()[0]==a&&r.party.heroes()[1]==b,"actual native D6 with both seats");
        System.out.println("PASS D5 generated boss death, one ash, WornKey, actual D6 native transition");
    }
    public static void main(String[] args)throws Exception{
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-coop-sewer-boss-"),"0.3.2fix1",1006);
        if(args[0].equals("read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[1]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                Mob b=boss(r);resumeWarning(r,b);finish(r,b);
            }return;
        }
        long seed=Long.parseLong(args[0]);
        try(CoopGeneratedRun r=CoopGeneratedRun.start(seed,HeroClass.WARRIOR,HeroClass.MAGE)){
            travel(r);Mob boss=boss(r);
            System.out.println("D5 seed "+seed+" generated "+boss.getClass().getSimpleName());
            if(args.length>1&&args[1].equals("probe"))return;
            if(args.length>1)check(boss.getClass().getSimpleName().equals(args[1]),"expected actual generated boss");
            if(args.length==4&&args[2].equals("two-step")){twoStepWarning(r,(WarriorBoss)boss,Integer.parseInt(args[3]));return;}
            boolean lure=args.length>2&&args[2].equals("food");
            if(ability(r,boss,args.length>2&&!lure?Paths.get(args[2]):null,lure))finish(r,boss);
        }
    }
}
