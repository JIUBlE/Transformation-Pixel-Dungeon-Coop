package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SentryRoom.Sentry;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.items.*;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLevitation;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfFeatherFall;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopFirstShopSmoke.moveFixture;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopFirstShopSmoke.descend;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopFirstShopSmoke.damageBoss;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopVisionFixture;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import java.nio.file.Path;
import com.badlogic.gdx.utils.JsonReader;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashSet;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopTransitionSmoke.check;

/** Isolated trap fixtures on a generated sewer floor; all triggers are real authority steps. */
public final class CoopSewerHazardsSmoke {
    private static void tick(CoopGeneratedRun r) {
        Actor a=r.driver.due();
        if (a instanceof Hero && ((Hero)a).paralysed==0 && r.driver.recovery(r.party.slotOf((Hero)a))==null)
            CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)a),Kind.WAIT,-1);
        CoopTransitionSmoke.advance(r);
    }
    private static boolean mask(CoopGeneratedRun r,int slot,int cell,int bit){
        int[] data=r.driver.journal().snapshot(slot).hazards();
        for(int i=0;i<data.length;i+=2)if(data[i]==cell&&(data[i+1]&bit)!=0)return true;
        return false;
    }
    private static boolean containsTrap(int[] pairs,int cell){
        for(int i=0;i<pairs.length;i+=2)if(pairs[i]==cell)return true;
        return false;
    }
    private static Trap trap(String kind){
        switch(kind){
            case "chilling":return new ChillingTrap();
            case "shocking":return new ShockingTrap();
            case "toxic":return new ToxicTrap();
            case "confusion":return new ConfusionTrap();
            case "ooze":return new OozeTrap();
            case "alarm":return new AlarmTrap();
            case "flock":return new FlockTrap();
            case "summoning":return new SummoningTrap();
            case "teleportation":return new TeleportationTrap();
            case "gateway":return new GatewayTrap();
            case "burning":return new BurningTrap();
            case "gripping":return new GrippingTrap();
            case "geyser":return new GeyserTrap();
            default:throw new IllegalArgumentException(kind);
        }
    }
    private static void scenario(CoopGeneratedRun r,String kind){
        Hero a=r.party.heroes()[0],b=r.party.heroes()[1];Level l=r.floor;
        CoopTransitionSmoke.clearThreats(r);
        int origin=-1,cell=-1;
        // Choose a legal open 3x3 room away from the first seat and any other trap.
        for(int p=0;p<l.length()&&cell<0;p++){
            if(!l.insideMap(p)||l.distance(a.pos,p)<6||a.fieldOfView[p]||!l.passable[p]||Actor.findChar(p)!=null)continue;
            boolean clean=true;
            for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
                int n=p+dx+dy*l.width();
                if(!l.insideMap(n)||!l.passable[n]||l.pit[n]||l.traps.get(n)!=null||l.heaps.get(n)!=null
                        ||l.plants.get(n)!=null||Actor.findChar(n)!=null||n==l.entrance()||n==l.exit())clean=false;
            }
            if(clean){cell=p;origin=p+1;}
        }
        check(cell>=0,"generated open trap test location");
        b.pos=origin;
        r.party.refreshVision();
        Trap t=trap(kind);
        Level.set(cell,Terrain.SECRET_TRAP,l);l.setTrap(t,cell).hide();
        check(!containsTrap(CoopWorldJournal.visibleTraps(l,b.fieldOfView),cell),"hidden trap identity not sent");
        if(!kind.equals("chilling")) { Level.set(cell,Terrain.TRAP,l);t.reveal(); }
        if(t.visible)check(containsTrap(CoopWorldJournal.visibleTraps(l,b.fieldOfView),cell),"visible trap icon from original atlas");
        check(!containsTrap(CoopWorldJournal.visibleTraps(l,a.fieldOfView),cell),"offscreen trap identity not sent");
        HashSet<Mob> before=new HashSet<>(l.mobs);
        Rat rat=null;
        if(kind.equals("alarm")){
            rat=new Rat();rat.pos=origin+ l.width();rat.state=rat.SLEEPING;
            l.mobs.add(rat);Actor.addDelayed(rat,10f);
            // Fixture insertion can change combat epoch; settle it before submitting the real action.
            CoopFloorDriver.Result boundary=r.driver.advanceOne();
            check(boundary==CoopFloorDriver.Result.NEED_INPUT||boundary==CoopFloorDriver.Result.ADVANCED,"alarm fixture mode boundary "+boundary);
        }
        CoopDartSearchSmoke.untilDecision(r,b);
        int hp=b.HP,other=a.HP;
        long spend=b.actionSpendCount(),partner=a.actionSpendCount();
        CoopTransitionSmoke.submit(r,1,Kind.CELL,cell);
        CoopFloorDriver.Result result=r.driver.advanceOne();
        check(result==CoopFloorDriver.Result.ADVANCED,"real trap action "+kind+" result="+result);
        check(b.actionSpendCount()>spend&&Dungeon.hero==a,"secondary uses real movement time without hero swapping");
        check(t.visible&&(!t.active||kind.equals("gateway")||kind.equals("gripping")),"native trap activation/disarm");
        if(b.fieldOfView[cell]&&!kind.equals("geyser"))check(containsTrap(r.driver.journal().snapshot(1).traps(),cell),"post-trigger actual native icon receipt");
        int bit=0;
        switch(kind){
            case "burning":bit=2;check(Blob.volumeAt(cell,Fire.class)>0,"native fire seeded");break;
            case "gripping":check(b.buff(Bleeding.class)!=null&&b.buff(Cripple.class)!=null&&a.buff(Cripple.class)==null&&t.active,"repeatable native bleed/cripple belongs to actual victim");break;
            case "geyser":
                check(l.water[cell]&&l.traps.get(cell)==null,"original geyser floods and removes trap");
                check(b.pos!=cell&&Actor.findChar(b.pos)==b&&l.insideMap(b.pos),"native geyser displacement has actual destination");
                check(r.driver.journal().snapshot(1).player(1).cell==b.pos,"actual geyser destination in frame");
                break;
            case "chilling":bit=16;check(Blob.volumeAt(cell,Freezing.class)>0,"original freezing blob");break;
            case "shocking":bit=1048576;check(Blob.volumeAt(cell,Electricity.class)>0,"original electricity blob");break;
            case "toxic":bit=4;check(Blob.volumeAt(cell,ToxicGas.class)>0,"original toxic gas");break;
            case "confusion":bit=2097152;check(Blob.volumeAt(cell,ConfusionGas.class)>0,"original confusion gas");break;
            case "ooze":check(b.buff(Ooze.class)!=null&&a.buff(Ooze.class)==null,"ooze belongs to actual victim");break;
            case "alarm":check(rat.state==rat.WANDERING||rat.state==rat.HUNTING,"native alarm wakes and attracts mob");break;
            case "flock":check(l.mobs.stream().anyMatch(m->m instanceof Sheep&&!before.contains(m)&&Actor.findChar(m.pos)==m),"native sheep registered before pressure");break;
            case "summoning":check(l.mobs.stream().anyMatch(m->!before.contains(m)&&m.alignment==Char.Alignment.ENEMY&&Actor.findChar(m.pos)==m),"native delayed enemy summon registered");break;
            case "teleportation":case "gateway":
                check(b.pos!=cell&&b.pos!=origin&&Actor.findChar(b.pos)==b&&l.insideMap(b.pos),"original teleport has actual authority destination");
                if(kind.equals("gateway")){
                    com.watabou.utils.PathFinder.buildDistanceMap(cell,com.watabou.utils.BArray.or(l.passable,l.avoid,null));
                    check(com.watabou.utils.PathFinder.distance[b.pos]!=Integer.MAX_VALUE&&l.distance(cell,b.pos)>1,"permanent anchor must be reachable and outside origin blast");
                }
                check(r.driver.journal().snapshot(1).player(1).cell==b.pos,"recipient receives displacement");
                break;
            default:throw new AssertionError();
        }
        if(bit!=0){
            check(mask(r,1,cell,bit),"visible personal hazard projection");
            // Validate while the newly seeded hazard is still present, not merely after it expires.
            CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(1),true,r.party.inputs().lastSequence(1))),1);
            check(!a.fieldOfView[cell]&&b.fieldOfView[cell],"hazard fixture outside partner's personal vision");
            check(r.driver.journal().snapshot(0).renderFov()[cell]==!r.party.privateVision(),
                    "partner disclosure follows room vision policy");
            check(mask(r,0,cell,bit)==!r.party.privateVision(),
                    "same live hazard is shared in normal co-op and hidden in private vision");
            for(int i=0;i<100;i++){
                tick(r);
                if(kind.equals("chilling")&&(b.buff(Chill.class)!=null||b.buff(Frost.class)!=null))break;
                if(kind.equals("shocking")&&b.buff(Paralysis.class)!=null)break;
                if(kind.equals("toxic")&&b.HP<hp)break;
                if(kind.equals("confusion")&&b.buff(Vertigo.class)!=null)break;
                if(kind.equals("burning")&&b.buff(Burning.class)!=null)break;
            }
            check(a.HP>=other,"offscreen partner not affected by local hazard");
            check(kind.equals("chilling")?(b.buff(Chill.class)!=null||b.buff(Frost.class)!=null)
                    :kind.equals("shocking")?b.buff(Paralysis.class)!=null
                    :kind.equals("toxic")?b.HP<hp:kind.equals("burning")?b.buff(Burning.class)!=null:b.buff(Vertigo.class)!=null,"native hazard evolves and affects victim");
        }
        if(kind.equals("shocking")){
            long previousSpend=b.actionSpendCount();int at=b.pos;
            for(int i=0;i<200&&b.actionSpendCount()==previousSpend;i++)tick(r);
            check(b.actionSpendCount()>previousSpend&&b.pos==at,"native paralysis consumes own turn without any input or movement");
        }
        if(kind.equals("gripping")){
            for(int i=0;i<200&&b.HP>=hp;i++)tick(r);
            check(b.HP<hp&&t.active,"native bleeding actor ticks while gripping trap remains active");
        }
        if(kind.equals("flock")){
            for(int i=0;i<300&&l.mobs.stream().anyMatch(m->m instanceof Sheep&&!before.contains(m));i++)tick(r);
            check(l.mobs.stream().noneMatch(m->m instanceof Sheep&&!before.contains(m)),"native sheep expires headlessly");
        }
        for(int i=0;i<100&&a.actionSpendCount()==partner;i++)tick(r);
        check(a.actionSpendCount()>partner,"partner has independent opportunity after trap");
        if(kind.equals("gateway")){
            b.pos=origin;r.party.refreshVision();
            CoopDartSearchSmoke.send(r,b,Kind.CELL,cell);
            check(t.active&&b.pos!=cell&&Actor.findChar(b.pos)==b,"repeatable native gateway without recursive activation");
        }
        for(int slot=0;slot<2;slot++){
            CoopWorldJournal.Frame frame=r.driver.journal().snapshot(slot);
            CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(frame,true,r.party.inputs().lastSequence(slot))),slot);
        }
        System.out.println("PASS native regional trap "+kind+" with real secondary authority step");
        if(kind.equals("confusion")) {
            // Separate controlled fixture after original gas evolution.
            // Verify both heroes, without changing the natural journey.
            for(Blob blob:new java.util.ArrayList<>(l.blobs.values())) {
                if(blob instanceof ConfusionGas){blob.fullyClear();Actor.remove(blob);}
            }
            redirectedPit(r,a);
            redirectedPit(r,b);
        }
    }
    private static void redirectedPit(CoopGeneratedRun r,Hero h) {
        Level l=r.floor;Hero other=r.party.heroes()[1-r.party.slotOf(h)];
        CoopDartSearchSmoke.untilDecision(r,h);
        int center=-1;
        for(int p=0;p<l.length()&&center<0;p++){
            if(!l.insideMap(p)||l.distance(other.pos,p)<4)continue;
            boolean clean=true;
            for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
                int n=p+dx+dy*l.width();
                if(!l.insideMap(n)||!l.passable[n]||l.pit[n]||l.traps.get(n)!=null
                        ||l.heaps.get(n)!=null||l.plants.get(n)!=null||Actor.findChar(n)!=null
                        ||n==l.entrance()||n==l.exit())clean=false;
            }
            if(clean)center=p;
        }
        check(center>=0,"generated clear room for redirected pit fixture");
        moveFixture(r,h,center);
        int safe=center+1,pit=center-1,old=l.map[pit],partner=other.pos,depth=Dungeon.depth;
        Level.set(pit,Terrain.CHASM,l);
        check(l.pit[pit]&&CoopFloorDriver.safeStep(h,safe)&&!CoopFloorDriver.safeStep(h,pit),"one valid move, one forbidden shared floor fall");
        try {
            Buff.prolong(h,Vertigo.class,20f);
            // Predict only the random draw used by actual Char.move, then
            // replay that draw. This forced geometry/RNG fixture would have
            // invoked Chasm.heroFall and crashed the headless primary seat.
            long seed=-1;
            for(long s=0;s<1000;s++){
                com.watabou.utils.Random.pushGenerator(s);
                int cell;
                try{cell=center+com.watabou.utils.PathFinder.NEIGHBOURS8[com.watabou.utils.Random.Int(8)];}
                finally{com.watabou.utils.Random.popGenerator();}
                if(cell==pit){seed=s;break;}
            }
            check(seed>=0,"deterministic native Vertigo pit draw");
            com.watabou.utils.Random.pushGenerator(seed);
            try{h.move(safe,true);}finally{com.watabou.utils.Random.popGenerator();}
            check(h.pos==center&&Actor.findChar(center)==h&&other.pos==partner&&Dungeon.level==l&&Dungeon.depth==depth,
                    "redirected pit draw remains in place, no solo scene transition or actor overlap");
            // A real scheduled command must still spend the hero's native
            // movement time, whether it redirects to a legal cell or fails.
            long spend=h.actionSpendCount();
            CoopTransitionSmoke.submit(r,r.party.slotOf(h),Kind.CELL,safe);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED
                    &&h.actionSpendCount()>spend&&Dungeon.level==l&&Dungeon.depth==depth&&!l.pit[h.pos]
                    &&Actor.findChar(h.pos)==h&&other.pos==partner,"real scheduled Vertigo move preserves party floor and native time");
            for(int slot=0;slot<2;slot++)CoopNativeClient.validateFrame(new JsonReader().parse(
                    CoopNativeProtocol.frame(r.driver.journal().snapshot(slot),true,r.party.inputs().lastSequence(slot))),slot);
            System.out.printf("PASS slot=%d native Vertigo pit redirect rejects solo floor fall and keeps movement time%n",r.party.slotOf(h));
        } finally {
            Level.set(pit,old,l);
            Buff.detach(h,Vertigo.class);
            r.party.refreshVision();
        }
    }
    private static Sentry sentry(CoopGeneratedRun r){
        for(Mob mob:r.floor.mobs)if(mob instanceof Sentry)return (Sentry)mob;
        throw new AssertionError("seed must generate real D2 red sentry");
    }
    private static void travelSentry(CoopGeneratedRun r){
        CoopTransitionSmoke.clearThreats(r);descend(r);
        check(Dungeon.depth==2&&sentry(r).pos==596,"same generated D2 sentinel room");
    }
    private static void sentryDowned(CoopGeneratedRun r,int slot){
        travelSentry(r);
        Hero[] heroes=r.party.heroes();
        moveFixture(r,heroes[0],888);moveFixture(r,heroes[1],889);
        heroes[1-slot].HT=heroes[1-slot].HP=400;
        float start=Actor.absoluteTime();
        CoopTransitionSmoke.kill(r,slot);
        // Actual enemies stay present; only placement/HP/defeat are fixtures.
        for(int i=0;i<250;i++)tick(r);
        check(Actor.absoluteTime()>start+5&&r.party.life(slot)==CoopParty.Life.LOST
                &&r.party.life(1-slot)==CoopParty.Life.ACTIVE&&sentry(r).cooldown()>=0,
                "real sentry cannot monopolize world clock after either seat falls");
        System.out.println("PASS generated D2 sentry with downed/lost seat "+slot+" time="+Actor.absoluteTime());
    }
    private static float[] sentryDeadlines(Sentry sentry){
        Bundle state=new Bundle();sentry.storeInBundle(state);
        return state.contains("coop_fire_at")?state.getFloatArray("coop_fire_at"):new float[]{-1,-1};
    }
    private static void checkSentryFire(CoopGeneratedRun r,Sentry sentry,int slot){
        Hero target=r.party.heroes()[slot],other=r.party.heroes()[1-slot];
        float until=sentryDeadlines(sentry)[slot];
        int hp=target.HP,otherHp=other.HP;
        boolean fired=false,damaged=false;
        for(int i=0;i<400&&!(fired&&damaged);i++){
            tick(r);
            CoopWorldJournal.Frame frame=r.driver.journal().snapshot(slot,false);
            if(frame.event.actorId==sentry.id()&&frame.event.castTrace().length>0){
                int[] trace=frame.event.castTrace();
                for(int j=0;j<trace.length;j+=2)if(trace[j]==sentry.pos&&trace[j+1]==target.pos){
                    check(Actor.absoluteTime()+.002f>=until,"no early beam");
                    fired=true;
                }
                check(!other.fieldOfView[target.pos],"beam target outside partner personal vision");
                int[] peerTrace=r.driver.journal().snapshot(1-slot,false).event.castTrace();
                check(r.party.privateVision()?peerTrace.length==0:java.util.Arrays.equals(trace,peerTrace),
                        "beam trace is shared in normal room and hidden in private vision");
                for(int viewer=0;viewer<2;viewer++)CoopNativeClient.validateFrame(new JsonReader().parse(
                        CoopNativeProtocol.frame(r.driver.journal().snapshot(viewer),false,r.party.inputs().lastSequence(viewer))),viewer);
                if(target.HP<hp)damaged=true;
            }
        }
        check(fired&&damaged&&other.HP==otherHp&&Dungeon.hero==r.party.heroes()[0],"native sentry hits only exposed actual seat");
    }
    private static void sentryFire(CoopGeneratedRun r,int slot,Path save)throws Exception{
        travelSentry(r);CoopTransitionSmoke.clearThreats(r);
        Sentry sentry=sentry(r);Hero target=r.party.heroes()[slot],other=r.party.heroes()[1-slot];
        moveFixture(r,other,888);
        target.HT=target.HP=100;other.HT=other.HP=100;
        int goal=-1,origin=-1;
        boolean[] fov=new boolean[r.floor.length()];r.floor.updateFieldOfView(sentry,fov);
        for(int c=0;c<r.floor.length()&&goal<0;c++)if(fov[c]&&sentry.guardsFloor(r.floor,c)&&r.floor.passable[c]&&Actor.findChar(c)==null){
            for(int a=0;a<r.floor.length();a++)if(r.floor.adjacent(c,a)&&r.floor.passable[a]&&!r.floor.pit[a]
                    &&!sentry.guardsFloor(r.floor,a)&&r.floor.traps.get(a)==null&&Actor.findChar(a)==null){goal=c;origin=a;break;}
        }
        check(goal>=0&&origin>=0,"native entry/exit fixture");
        moveFixture(r,target,origin);Buff.affect(target,Haste.class,10f);
        CoopDartSearchSmoke.send(r,target,Kind.CELL,goal);
        float deadline=sentryDeadlines(sentry)[slot];
        check(target.pos==goal&&deadline>Actor.absoluteTime()&&sentryDeadlines(sentry)[1-slot]<0
                &&r.party.inputs().mode()==com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Mode.COMBAT,
                "real entry starts personal charge and combat clock");
        check(!other.fieldOfView[goal]&&mask(r,slot,goal,33554432),"personal visible red sentry danger projection");
        check(mask(r,1-slot,goal,33554432)==!r.party.privateVision(),"sentry warning follows room vision policy");
        // Haste cancels exposure on a real native exit before the first deadline.
        CoopDartSearchSmoke.send(r,target,Kind.CELL,origin);
        check(target.pos==origin&&Actor.absoluteTime()<deadline&&!sentry.coopCharging()&&target.HP==100,"haste exit resets charge without damage");
        CoopDartSearchSmoke.send(r,target,Kind.CELL,goal);
        check(sentryDeadlines(sentry)[slot]>deadline,"re-entry starts fresh deadline");
        if(save!=null){
            try(CoopRoomStore store=new CoopRoomStore(save)){store.write(r.checkpoint());}
            System.out.println("PASS write native sentry pending charge for slot "+slot);
        }else{
            checkSentryFire(r,sentry,slot);
            System.out.println("PASS original D2 sentry entry, haste exit, personal magical beam and private warning for slot "+slot);
        }
    }
    private static void sentryBoth(CoopGeneratedRun r){
        travelSentry(r);CoopTransitionSmoke.clearThreats(r);
        Sentry sentry=sentry(r);Hero[] heroes=r.party.heroes();
        boolean[] fov=new boolean[r.floor.length()];r.floor.updateFieldOfView(sentry,fov);
        int a=-1,b=-1;
        for(int cell=0;cell<r.floor.length()&&b<0;cell++)if(fov[cell]&&sentry.guardsFloor(r.floor,cell)&&r.floor.passable[cell]&&Actor.findChar(cell)==null){
            for(int other=0;other<r.floor.length();other++)if(other!=cell&&r.floor.adjacent(cell,other)
                    &&fov[other]&&sentry.guardsFloor(r.floor,other)&&r.floor.passable[other]&&Actor.findChar(other)==null){a=cell;b=other;break;}
        }
        check(a>=0&&b>=0,"two native guarded cells");
        moveFixture(r,heroes[0],a);moveFixture(r,heroes[1],b);
        for(Hero hero:heroes)hero.HT=hero.HP=100;
        tick(r);
        float[] until=sentryDeadlines(sentry);
        check(until[0]>Actor.absoluteTime()&&until[1]==until[0],"each exposed seat independently charged at same boundary");
        boolean beam=false;
        for(int i=0;i<400&&(!beam||heroes[0].HP==100||heroes[1].HP==100);i++){
            tick(r);
            CoopWorldJournal.Event e=r.driver.journal().snapshot(0).event;
            if(e.actorId==sentry.id()&&e.castTrace().length==4){
                int[] trace=e.castTrace();
                check(trace[0]==sentry.pos&&trace[1]==a&&trace[2]==sentry.pos&&trace[3]==b,
                        "stable seat-order dual magical beam receipt");
                beam=true;
            }
        }
        check(beam&&heroes[0].HP<100&&heroes[1].HP<100,"both exposed native heroes take damage");
        System.out.println("PASS simultaneous native sentry targets, independent exposure and ordered dual beam");
    }
    /** Generated native floor, isolated damage/teleport checks (not a natural journey). */
    private static void fishOwnership(CoopGeneratedRun r,int slot){
        Level l=r.floor;Hero[] h=r.party.heroes();Hero fisher=h[slot],mate=h[1-slot];
        CoopTransitionSmoke.clearThreats(r);
        int center=-1,far=-1;
        for(int p=0;p<l.length()&&center<0;p++){
            if(!l.insideMap(p)||l.distance(p,mate.pos)<6)continue;
            boolean clean=true;
            for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
                int n=p+dx+dy*l.width();
                if(!l.insideMap(n)||!l.passable[n]||l.pit[n]||Actor.findChar(n)!=null||l.traps.get(n)!=null
                        ||l.plants.get(n)!=null||n==l.entrance()||n==l.exit())clean=false;
            }
            if(clean)center=p;
        }
        check(center>=0,"generated clean bank");
        for(int p=0;p<l.length()&&far<0;p++)if(l.insideMap(p)&&l.passable[p]&&!l.pit[p]
                &&l.distance(center,p)>4&&l.distance(mate.pos,p)>3&&Actor.findChar(p)==null
                &&l.traps.get(p)==null&&l.plants.get(p)==null&&p!=l.entrance()&&p!=l.exit())far=p;
        check(far>=0,"generated distant fish position");
        moveFixture(r,fisher,center);
        Level.set(center+1,Terrain.WATER,l);Level.set(far,Terrain.WATER,l);
        java.util.LinkedHashMap<com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent,Integer> talent=new java.util.LinkedHashMap<>();
        talent.put(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.FISHING_TIME,2);fisher.talents.add(talent);
        check(fisher.hasTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.FISHING_TIME)
                &&!mate.hasTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.FISHING_TIME),"one actual fisher");
        Piranha p=new Piranha();p.pos=center+1;p.HP=p.HT=100;l.mobs.add(p);Actor.addDelayed(p,0);
        r.party.refreshVision();
        check(p.surprisedBy(fisher,false)&&p.surprisedBy(mate,false),"sleeping piranha is vulnerable to either actual hero");
        p.damage(10,fisher,DamageTag.PHYSICAL);check(p.HP==87,"fisher gets native fishing damage, slot "+slot+" HP "+p.HP);
        p.damage(10,mate,DamageTag.PHYSICAL);check(p.HP==77,"other seat cannot borrow fishing talent");
        p.damage(10,new Object(),DamageTag.PHYSICAL);check(p.HP==67,"environment cannot borrow primary talent");
        com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile wand=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile();
        p.damageFromHeroCast(fisher,10,wand,DamageTag.MAGICAL);check(p.HP==54,"explicit actual cast gets personal talent");
        p.damageFromHeroCast(mate,10,wand,DamageTag.MAGICAL);check(p.HP==44,"cast by other seat does not borrow personal talent");
        p.destroy();
        Rat rat=new Rat();rat.pos=center+1;l.mobs.add(rat);Actor.addDelayed(rat,0);
        check(rat.surprisedBy(fisher,false)&&rat.surprisedBy(mate,false),"sleeping ordinary mob is vulnerable to both seats");
        rat.destroy();
        LandPiranha land=new LandPiranha();land.pos=center+1;land.HP=land.HT=100;l.mobs.add(land);Actor.addDelayed(land,0);
        land.damage(10,fisher,DamageTag.PHYSICAL);land.damage(10,mate,DamageTag.PHYSICAL);
        check(land.HP==77,"land fish uses actual fisher only");land.destroy();
        PhantomPiranha ph=new PhantomPiranha();ph.pos=far;ph.HP=ph.HT=100;l.mobs.add(ph);Actor.addDelayed(ph,0);
        ph.damageFromHeroCast(fisher,10,wand,DamageTag.MAGICAL);
        check(ph.pos==far&&ph.HP==93,"max fishing talent retains native two-stage damage and suppresses teleport: "+ph.HP);
        fisher.talents.remove(talent);
        ph.damageFromHeroCast(fisher,10,wand,DamageTag.MAGICAL);
        check(l.adjacent(ph.pos,center)&&l.water[ph.pos]&&Actor.findChar(ph.pos)==ph&&ph.isTargeting(fisher)&&ph.HP==88,
                "phantom teleports to actual caster, not primary, using native damage and world placement: at="+ph.pos+" center="+center+" hp="+ph.HP+" targeting="+ph.isTargeting(fisher));
        check(r.party.combatStats().run(slot).dealt>r.party.combatStats().run(1-slot).dealt,"native outgoing stats remain attributed");
        ph.destroy();
        PhantomLandPiranha pl=new PhantomLandPiranha();pl.pos=far;pl.HP=pl.HT=100;l.mobs.add(pl);Actor.addDelayed(pl,0);
        pl.damageFromHeroCast(fisher,10,wand,DamageTag.MAGICAL);
        check(l.adjacent(pl.pos,center)&&Actor.findChar(pl.pos)==pl&&pl.isTargeting(fisher)&&pl.HP==95,
                "land phantom teleports near actual caster without sprite");
        check(Dungeon.hero==h[0]&&Actor.findChar(center)==fisher,"unchanged primary and two real actors");
        r.party.refreshVision();
        for(int i=0;i<2;i++)CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(i),true,r.party.inputs().lastSequence(i))),i);
        System.out.println("PASS native piranha family personal talent, surprise, actual caster and headless teleport slot "+slot);
    }
    /** Real scheduled FOLLOW, with a visible fire wall between the pair.
     * Before the shared caution mask, the greedy step entered cardinal heat. */
    private static void eternalFollow(CoopGeneratedRun r,int slot){
        for(int d=1;d<3;d++){CoopTransitionSmoke.clearThreats(r);descend(r);}
        CoopTransitionSmoke.clearThreats(r);
        Level l=r.floor;Hero follower=r.party.heroes()[slot],leader=r.party.heroes()[1-slot];
        com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire flame=
                (com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire)
                        l.blobs.get(com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire.class);
        final int from=1089,goal=1092;
        check(flame!=null&&flame.flameAt(1091)&&l.passable[from]&&l.passable[goal],"actual generated fire barrier and near/far floor");
        moveFixture(r,follower,from);moveFixture(r,leader,goal);
        leader.HP=leader.HT=100;
        int oldGreedy=-1,dist=l.distance(from,goal);
        for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
            if(dx==0&&dy==0)continue;int c=from+dx+dy*l.width();
            if(CoopFloorDriver.safeStep(follower,c)&&l.distance(c,goal)<dist){
                oldGreedy=c;dist=l.distance(c,goal);
            }
        }
        check(oldGreedy>=0&&flame.heatsCell(l,oldGreedy)&&mask(r,slot,oldGreedy,CoopNativeProtocol.ETERNAL_FIRE_HEAT),
                "unmasked greedy follow would enter personally disclosed heat");
        CoopDartSearchSmoke.untilDecision(r,follower);
        float due=Actor.absoluteTime()+follower.cooldown();
        long spent=follower.actionSpendCount();
        CoopTransitionSmoke.submit(r,slot,Kind.FOLLOW,-1);
        CoopFloorDriver.Result result=r.driver.advanceOne();
        // This fixture deliberately has no disclosed safe route across the
        // undoused fire barrier. Old FOLLOW waited; v34 correctly relinquishes
        // control. Assert the committed failure and unspent native time.
        check(result==CoopFloorDriver.Result.INVALID_ACTION&&follower.pos==from
                &&follower.actionSpendCount()==spent&&Math.abs(Actor.absoluteTime()+follower.cooldown()-due)<.0001f
                &&!r.party.inputs().follow(slot),"blocked fire route releases FOLLOW without movement or time");
        CoopWorldJournal.Frame frame=r.driver.journal().snapshot(slot);
        check(frame.event.type==CoopWorldJournal.EventType.REJECTED_BOUNDARY&&frame.event.kind==Kind.FOLLOW,
                "committed follow refusal at native fire");
        check(!flame.heatsCell(l,follower.pos),"actual authority FOLLOW avoids visible native heat");
        System.out.println("PASS generated D3 blocked fire FOLLOW releases without time or heat slot "+slot+" old="+oldGreedy+" actual="+follower.pos);
    }
    /** Actual generated D3 puzzle; fixture travel/placement, native fire,
     * projectile, damage and clearing. No modification to fire damage. */
    private static void eternalFire(CoopGeneratedRun r,int slot,Path save)throws Exception{
        for(int d=1;d<3;d++){CoopTransitionSmoke.clearThreats(r);descend(r);}
        CoopTransitionSmoke.clearThreats(r);
        Level l=r.floor;
        Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
        com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire flame=
                (com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire)
                        l.blobs.get(com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire.class);
        final int WALL=CoopNativeProtocol.ETERNAL_FIRE_WALL,HEAT=CoopNativeProtocol.ETERNAL_FIRE_HEAT;
        check(Dungeon.depth==3&&flame!=null&&flame.volume>0,"actual generated permanent fire");
        int wall=-1,heat=-1,safe=-1;
        // Find a straight, visible and traversable retreat adjacent to native wall.
        for(int p=0;p<l.length()&&wall<0;p++)if(flame.flameAt(p)){
            for(int delta:new int[]{-1,1,-l.width(),l.width()}){
                int q=p+delta,t=q+delta;
                if(!l.insideMap(q)||!l.insideMap(t)||!l.passable[q]||!l.passable[t]
                        ||l.water[q]||l.water[t]||l.traps.get(q)!=null||l.traps.get(t)!=null
                        ||l.distance(p,q)!=1||l.distance(q,t)!=1||flame.heatsCell(l,t)
                        ||Actor.findChar(q)!=null||Actor.findChar(t)!=null)continue;
                wall=p;heat=q;safe=t;break;
            }
        }
        check(wall>=0&&!l.passable[wall]&&flame.heatsCell(l,heat),"real impassable wall and cardinal heat");
        moveFixture(r,a,heat);
        check(mask(r,slot,wall,WALL)&&mask(r,slot,heat,HEAT)&&!mask(r,slot,safe,HEAT),"per-seat source and heat projection");
        check(!b.fieldOfView[wall],"fire wall outside partner personal vision");
        check(mask(r,1-slot,wall,WALL)==!r.party.privateVision(),"fire wall follows room vision policy");
        a.HT=a.HP=150; int hp=a.HP;
        for(int i=0;i<200&&(a.buff(Burning.class)==null||a.HP==hp);i++)tick(r);
        check(a.buff(Burning.class)!=null&&a.HP<hp,"native adjacent flame actually ignites and damages owner");
        CoopDartSearchSmoke.send(r,a,Kind.CELL,safe);
        check(a.pos==safe,"actual retreat outside heat footprint");
        com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost frost=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost();
        com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfToxicGas toxic=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfToxicGas();
        check(frost.collect(a.belongings.backpack)&&toxic.collect(a.belongings.backpack),"owned original potion fixtures");
        check(frost.canThrowForCoop(a,wall)&&toxic.canThrowForCoop(a,wall),"same target eligibility for regular potion identities");
        if(save!=null){
            check(wall==1091&&heat==1090&&safe==1089,"known generated fixture positions for restart");
            try(CoopRoomStore store=new CoopRoomStore(save.resolve("active"))){store.write(r.checkpoint());}
        }
        int count=CoopItemTransferSmoke.count(a,frost.getClass());
        CoopEquipmentSmoke.act(r,a,Kind.THROW_POTION,CoopItemTransferSmoke.handle(r,a,frost),wall,true);
        check(CoopItemTransferSmoke.count(a,frost.getClass())==count-1,"real frost potion consumed");
        for(int i=0;i<300&&flame.volume>0;i++)tick(r);
        check(flame.volume==0&&l.passable[wall],"native frost clears wall and opens path");
        check(!mask(r,slot,wall,WALL)&&!mask(r,slot,heat,HEAT),"cleared projection");
        for(int i=0;i<2;i++)CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(i),true,r.party.inputs().lastSequence(i))),i);
        if(save!=null)try(CoopRoomStore store=new CoopRoomStore(save.resolve("cleared"))){store.write(r.checkpoint());}
        System.out.println("PASS generated D3 permanent flame damage, retreat, actual Frost, visibility and clearance slot "+slot+" wall="+wall+" heat="+heat+" safe="+safe);
    }
    private static void eternalRestore(Path save,int slot,boolean active)throws Exception{
        try(CoopRoomStore store=new CoopRoomStore(save);CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
            final int wall=1091,heat=1090,safe=1089;
            Level l=r.floor;Hero owner=r.party.heroes()[slot];
            com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire flame=
                    (com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire)
                            l.blobs.get(com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire.class);
            check(Dungeon.depth==3&&owner.pos==safe&&l.passable[wall]!=active,"actual saved passability and owner position");
            check((flame!=null&&flame.flameAt(wall))==active,"native saved blob state");
            check(mask(r,slot,wall,CoopNativeProtocol.ETERNAL_FIRE_WALL)==active
                    &&mask(r,slot,heat,CoopNativeProtocol.ETERNAL_FIRE_HEAT)==active,"restored exact hazard projection");
            for(int i=0;i<2;i++)CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(i),true,r.party.inputs().lastSequence(i))),i);
            // Actor scheduling continues normally after either checkpoint.
            long spend=owner.actionSpendCount();
            for(int i=0;i<300&&owner.actionSpendCount()==spend;i++)tick(r);
            check(owner.actionSpendCount()>spend,"owner remains independently schedulable after restart");
            System.out.println("PASS cross-JVM D3 permanent fire "+(active?"active":"cleared")+" slot "+slot);
        }
    }
    public static void main(String[] args)throws Exception{
        if(args[0].equals("forced-pit")){ForcedPitSmoke.main(new String[]{args[1],args[2]});return;}
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-coop-sewer-hazard-"),"0.3.2fix1",1006);
        if(args[0].equals("eternal-read")){
            eternalRestore(Paths.get(args[2]),Integer.parseInt(args[1]),Boolean.parseBoolean(args[3]));return;
        }
        if(args[0].equals("sentry-read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                int slot=Integer.parseInt(args[1]);Sentry sentry=sentry(r);
                check(Dungeon.depth==2&&sentryDeadlines(sentry)[slot]>Actor.absoluteTime()&&sentryDeadlines(sentry)[1-slot]<0,
                        "independent pending charge restored");
                checkSentryFire(r,sentry,slot);
                System.out.println("PASS cross-JVM native sentry pending charge slot "+slot);
            }return;
        }
        if(args[0].equals("summon-read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                Necromancer caster=null;
                for(Mob m:r.floor.mobs)if(m instanceof Necromancer&&((Necromancer)m).coopSummoningCell()>=0){caster=(Necromancer)m;break;}
                check(caster!=null&&Dungeon.depth==7,"pending D7 necromancer restored");
                check(mask(r,1,caster.coopSummoningCell(),16777216),"restored native pending summon warning");
                PrisonActors.completeSummon(r,caster,args[1]);
                System.out.println("PASS cross-JVM native "+args[1]+" warning, spawn, owner and death");
            }return;
        }
        boolean privateVision=args.length>1&&args[args.length-1].equals("private");
        try(CoopGeneratedRun r=CoopVisionFixture.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE,privateVision)){
            if(args[0].equals("eternal-follow")){eternalFollow(r,Integer.parseInt(args[1]));return;}
            if(args[0].equals("eternal")){eternalFire(r,Integer.parseInt(args[1]),args.length==3&&!privateVision?Paths.get(args[2]):null);return;}
            if(args[0].equals("fish")){fishOwnership(r,Integer.parseInt(args[1]));return;}
            if(args[0].equals("sentry-both")){sentryBoth(r);return;}
            if(args[0].equals("sentry-down")){sentryDowned(r,Integer.parseInt(args[1]));return;}
            if(args[0].equals("sentry-fire")||args[0].equals("sentry-write")){
                sentryFire(r,Integer.parseInt(args[1]),args.length==3&&!privateVision?Paths.get(args[2]):null);return;
            }
            if(args[0].equals("summon-write")){
                PrisonActors.travel(r);PrisonActors.fixture(r,args[1],Paths.get(args[2]));return;
            }
            if(args[0].equals("burning")||args[0].equals("gripping")||args[0].equals("geyser")) {
                PrisonActors.travel(r);
            }
            if(args[0].equals("guard")||args[0].equals("dm100")||args[0].equals("skeleton")||args[0].equals("thief")||args[0].equals("thief-pot")||args[0].equals("necromancer")||args[0].equals("spectral")){
                PrisonActors.travel(r);PrisonActors.fixture(r,args[0],null);
            }else scenario(r,args[0]);
        }
    }
    /** Isolated generated D7 fixtures. Travel and placements are not natural playthrough. */
    static final class PrisonActors {
        static void travel(CoopGeneratedRun r)throws Exception {
            CoopSewerBossSmoke.travel(r);
            Mob boss=CoopSewerBossSmoke.boss(r);
            CoopSewerBossSmoke.ability(r,boss,null);
            CoopSewerBossSmoke.finish(r,boss);
            CoopTransitionSmoke.clearThreats(r);descend(r);
            check(Dungeon.depth==7&&r.floor instanceof PrisonLevel,"generated prison");
            CoopTransitionSmoke.clearThreats(r);
        }
        static void completeSummon(CoopGeneratedRun r,Necromancer caster,String kind){
            Level l=r.floor;Hero b=r.party.heroes()[1];
            Mob minion=null;
            for(int i=0;i<400&&minion==null;i++){
                CoopSewerBossSmoke.tick(r);
                for(Mob m:l.mobs)if(m!=caster&&(kind.equals("spectral")?m instanceof Wraith:m instanceof Necromancer.NecroSkeleton))minion=m;
            }
            check(minion!=null&&Actor.findById(minion.id())==minion&&Actor.findChar(minion.pos)==minion,"native minion registered in world");
            if(kind.equals("necromancer")){
                for(int i=0;i<150&&minion.buff(Adrenaline.class)==null;i++)CoopSewerBossSmoke.tick(r);
                check(minion.HP==minion.HT||minion.buff(Adrenaline.class)!=null,"native heal or adrenaline resolved without sprite callback");
            }
            damageBoss(r,caster,b,10000);
            check(!caster.isAlive()&&!minion.isAlive()&&Actor.findById(minion.id())==null,"native caster death releases its actual summoned actor");
        }
        static void fixture(CoopGeneratedRun r,String kind,Path save)throws Exception{
            Hero a=r.party.heroes()[0],b=r.party.heroes()[1];Level l=r.floor;
            // Native item-info strength estimate must not reveal an unidentified +3.
            com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor unknown=new com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor();
            unknown.upgrade(3);unknown.levelKnown=false;
            check(unknown.collect(b.belongings.backpack),"unidentified equipment projection fixture");
            CoopSewerBossSmoke.tick(r);
            int estimateHandle=r.party.itemAccess().inventoryHandle(unknown,b,1);boolean found=false;
            for(CoopWorldJournal.InventoryItem i:r.driver.journal().snapshot(1).inventory)if(i.handle==estimateHandle){
                check(i.equipmentTier==unknown.tier&&i.strengthRequirement==unknown.STRReq(0)&&i.displayedLevel==0&&!i.levelKnown,"native +0 estimate does not reveal hidden level");
                found=true;
            }
            check(found,"own equipment estimate present");
            check(r.driver.journal().snapshot(0).inventory.stream().noneMatch(i->i.handle==estimateHandle),"other recipient never gets private item handle");
            unknown.detachAll(b.belongings.backpack);
            boolean theft=kind.startsWith("thief");
            boolean summon=kind.equals("necromancer")||kind.equals("spectral");
            Mob enemy=theft?new Thief():kind.equals("necromancer")?new Necromancer():kind.equals("spectral")?new SpectralNecromancer():kind.equals("guard")?new Guard():kind.equals("dm100")?new DM100():new Skeleton();
            int pos=-1,victim=-1;
            int range=theft||kind.equals("skeleton")?1:3;
            for(int c=0;c<l.length()&&pos<0;c++){
                if(!l.insideMap(c)||!l.passable[c]||l.pit[c]||l.traps.get(c)!=null||l.distance(a.pos,c)<7||Actor.findChar(c)!=null||a.fieldOfView[c])continue;
                for(int d=0;d<l.length();d++){
                    if(!l.insideMap(d)||!l.passable[d]||l.pit[d]||l.traps.get(d)!=null||l.distance(c,d)!=range
                        ||l.distance(a.pos,d)<7||Actor.findChar(d)!=null||a.fieldOfView[d])continue;
                    Ballistica path=new Ballistica(c,d,Ballistica.PROJECTILE);
                    if(path.collisionPos==d){pos=c;victim=d;break;}
                }
            }
            check(pos>=0,"legal isolated prison actor position");
            moveFixture(r,b,victim);
            Item theftStack=null;int primaryFood=CoopItemTransferSmoke.count(a,Food.class);
            if(theft){
                // Isolate the victim's actual randomUnequipped selection, not the
                // thief's hit, detachment, physical drop or ownership logic.
                for(Item i:new java.util.ArrayList<>(b.belongings.backpack.items))i.detachAll(b.belongings.backpack);
                theftStack=kind.equals("thief")?new Food():new Honeypot();
                theftStack.quantity(3);check(theftStack.collect(b.belongings.backpack),"victim fixture stack");
            }
            enemy.pos=pos;enemy.state=enemy.HUNTING;l.mobs.add(enemy);Actor.addDelayed(enemy,0);
            enemy.beckon(b.pos);r.party.refreshVision();
            int hp=b.HP,partner=a.HP;long taken=r.party.combatStats().run(1).taken,spend=a.actionSpendCount();
            if(summon){
                Necromancer caster=(Necromancer)enemy;int warning=-1;
                for(int i=0;i<400;i++){
                    warning=caster.coopSummoningCell();
                    if(warning>=0)break;
                    CoopSewerBossSmoke.tick(r);
                }
                check(warning>=0&&l.distance(warning,b.pos)<=1,"native summoning target near actual secondary");
                check(!a.fieldOfView[warning]&&mask(r,1,warning,16777216),"native pending summon warning in target vision");
                check(mask(r,0,warning,16777216)==!r.party.privateVision(),"pending summon warning follows room vision policy");
                CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(1),true,r.party.inputs().lastSequence(1))),1);
                if(save!=null){
                    Files.createDirectories(save);
                    try(CoopRoomStore store=new CoopRoomStore(save)){store.write(r.checkpoint());}
                    System.out.println("PASS saved D7 "+kind+" pending native summoning");
                    return;
                }
                completeSummon(r,caster,kind);
            } else if(theft){
                Thief thief=(Thief)enemy;
                for(int i=0;i<300&&thief.item==null;i++)CoopSewerBossSmoke.tick(r);
                Item carried=thief.item;
                check(carried!=null&&carried.quantity()==1&&theftStack.quantity()==2&&thief.state==thief.FLEEING,"native thief steals one secondary unit then flees");
                check(CoopItemTransferSmoke.count(a,Food.class)==primaryFood,"primary inventory unmodified");
                if(kind.equals("thief-pot"))check(carried instanceof Honeypot.ShatteredPot&&l.mobs.stream().anyMatch(m->m instanceof Bee&&((Bee)m).potHolderID()==thief.id()&&Actor.findById(m.id())==m),"stolen pot spawns real bee linked to thief");
                int drop=thief.pos;damageBoss(r,thief,b,10000);
                check(thief.item==null&&!thief.isAlive(),"thief killed and carried unit released");
                Heap heap=l.heaps.get(drop);check(heap!=null&&heap.items.stream().anyMatch(i->i==carried),"stolen original object in physical heap exactly once");
                if(kind.equals("thief-pot"))check(l.mobs.stream().anyMatch(m->m instanceof Bee&&((Bee)m).potPos()==drop&&((Bee)m).potHolderID()==-1),"bee linked to dropped pot");
                else{
                    moveFixture(r,b,drop);
                    check(CoopItemTransferSmoke.count(b,Food.class)==2,"two retained original food units before ground pickup");
                    // A real thief death may also generate ordinary loot or
                    // land on an existing pile. The wire handle represents
                    // its CURRENT top, not necessarily the stolen object.
                    // Collect the disclosed top through actual authority
                    // actions until the carried instance is exposed.
                    boolean recovered=false;
                    for(int attempt=0;attempt<12&&!recovered;attempt++){
                        Heap pile=l.heaps.get(drop);
                        check(pile!=null&&pile.items.contains(carried),"carried original unit remains until actual pickup");
                        Item top=pile.peek();
                        int countBefore=CoopItemTransferSmoke.count(b,Food.class);
                        if(top.getClass()==Gold.class){
                            CoopDartSearchSmoke.send(r,b,Kind.PICKUP_GOLD,-1);
                        }else if(CoopParty.supportedKey(top)){
                            CoopDartSearchSmoke.send(r,b,Kind.PICKUP_KEY,-1);
                        }else{
                            int handle=-1;
                            for(CoopWorldJournal.HeapView hv:r.driver.journal().snapshot(1).visibleHeaps)
                                if(hv.cell==drop&&(hv.pickupSlotMask&2)!=0)handle=hv.itemHandle;
                            check(handle>0,"actual projected top item is collectible: "+top.getClass().getSimpleName());
                            int units=top.getClass()==Food.class?top.quantity():0;
                            CoopItemTransferSmoke.act(r,b,Kind.PICKUP_ITEM,handle,0,true);
                            check(CoopItemTransferSmoke.count(b,Food.class)==countBefore+units,
                                    "only actual picked food units added: "+top.getClass().getSimpleName());
                            if(top==carried){
                                check(units==1,"exact stolen physical unit, not a different pile item");
                                Heap remaining=l.heaps.get(drop);
                                check(remaining==null||!remaining.items.contains(carried),"picked original carried instance removed from ground");
                                recovered=true;
                            }
                        }
                    }
                    check(recovered,"recover original stolen food through real top-item actions");
                }
            } else if(kind.equals("skeleton")){
                damageBoss(r,enemy,b,10000);
                check(!enemy.isAlive()&&b.HP<hp,"native skeleton bone explosion hits secondary victim");
            } else {
                for(int i=0;i<600;i++){
                    if(kind.equals("guard")&&b.pos!=victim&&b.buff(Cripple.class)!=null)break;
                    if(kind.equals("dm100")&&r.party.combatStats().run(1).taken>taken)break;
                    CoopSewerBossSmoke.tick(r);
                }
                if(kind.equals("guard"))check(b.pos!=victim&&l.distance(enemy.pos,b.pos)==1&&b.buff(Cripple.class)!=null,"native guard chain and cripple secondary");
                else check(l.distance(enemy.pos,b.pos)>1&&r.party.combatStats().run(1).taken>taken,"native ranged lightning damage without adjacency; hp "+hp+"->"+b.HP+" dist="+l.distance(enemy.pos,b.pos)+" taken="+taken+"->"+r.party.combatStats().run(1).taken+" enemy="+enemy.pos+" victim="+b.pos);
            }
            check(a.HP>=partner&&Dungeon.hero==a&&Actor.findChar(b.pos)==b,"no primary bleed/target swap or phantom occupancy");
            for(int i=0;i<200&&a.actionSpendCount()==spend;i++)CoopSewerBossSmoke.tick(r);
            check(a.actionSpendCount()>spend,"partner still has independent action");
            for(int slot=0;slot<2;slot++)CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(slot),true,r.party.inputs().lastSequence(slot))),slot);
            System.out.println("PASS native D7 "+kind+" actual secondary victim and independent authority clock");
        }
    }
    /** Local pit geometry fixture; real native movement, buff, and wand path. */
    public static final class ForcedPitSmoke {
        private static void drink(CoopGeneratedRun run,Hero h,Potion potion){
            potion.identify(false);check(potion.collect(h.belongings.backpack),"actual bottle collected");
            CoopEquipmentSmoke.act(run,h,Kind.DRINK_POTION,CoopItemTransferSmoke.handle(run,h,potion),0,true);
            CoopDartSearchSmoke.untilDecision(run,h);
        }
        private static void nativeCallback(CoopGeneratedRun run,Runnable callback){
            Actor due=run.driver.due();
            check(due instanceof Hero,"native fixture input boundary");
            Actor.addDelayed(new Actor(){
                { actPriority=VFX_PRIO;}
                @Override protected boolean act(){callback.run();Actor.remove(this);return true;}
            },0);
            CoopTransitionSmoke.advance(run);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);String mode=args[1];
            boolean feather=mode.endsWith("-feather");if(feather)mode=mode.substring(0,mode.length()-8);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-coop-forced-pit-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                CoopTransitionSmoke.clearThreats(run);
                Hero victim=run.party.heroes()[slot],peer=run.party.heroes()[1-slot];Level floor=run.floor;int depth=Dungeon.depth;
                int center=CoopWandAreaSmoke.blastCenter(run);
                victim.HP=victim.HT=400;peer.HP=peer.HT=400;
                victim.pos=center;peer.pos=center-2;run.party.refreshVision();
                if(feather)drink(run,victim,new ElixirOfFeatherFall());
                if(mode.equals("flight"))drink(run,victim,new PotionOfLevitation());
                int pit=center+(mode.startsWith("blast")?3:1);
                Level.set(pit,Terrain.CHASM,floor);run.party.refreshVision();
                CoopDartSearchSmoke.untilDecision(run,victim);
                int hp=victim.HP,other=peer.HP,otherPos=peer.pos;
                if(mode.equals("move")||mode.equals("flight")){
                    nativeCallback(run,()->victim.move(pit,false));
                    if(mode.equals("flight")){
                        check(victim.flying&&victim.pos==pit&&victim.HP==hp,"flying displaced hero may remain above pit");
                        for(int i=0;victim.buff(Levitation.class)!=null;i++){
                            check(i<1000,"natural levitation expires");
                            CoopWandAreaSmoke.next(run);
                        }
                        check(!victim.flying,"native levitation expiry");
                    }else check(victim.pos==center,"native movement recovered at actual origin bank");
                }else if(mode.equals("occupy")){
                    nativeCallback(run,()->{victim.pos=pit;floor.occupyCell(victim);});
                }else if(mode.equals("blast-off")){
                    Wand wand=CoopWandAreaSmoke.collect(peer,new WandOfBlastWave(),4);
                    CoopDartSearchSmoke.untilDecision(run,peer);int charges=wand.curCharges;
                    CoopWandAreaSmoke.zap(run,peer,wand,center,false);
                    check(wand.curCharges==charges&&victim.HP==hp&&victim.pos==center&&!run.party.inputs().friendlyFire(),
                            "disabled friendly fire rejects direct chasm blast");
                    System.out.println("PASS disabled friendly chasm blast seat="+slot);
                    return;
                }else if(mode.equals("blast")){
                    Wand wand=CoopWandAreaSmoke.collect(peer,new WandOfBlastWave(),4);
                    CoopDartSearchSmoke.untilDecision(run,peer);
                    check(run.party.inputs().submit(0,++CoopTransitionSmoke.seq,run.party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1)
                            &&run.party.inputs().submit(1,++CoopTransitionSmoke.seq,run.party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1),"both friendly fire votes");
                    int charges=wand.curCharges;
                    CoopWandAreaSmoke.zap(run,peer,wand,center,true);
                    check(wand.curCharges==charges-1&&victim.pos==center+2,"real native blast displacement to last solid bank");
                    if(feather) check(victim.HP<hp,"direct wand damage is not prevented by feather");
                }else throw new AssertionError(mode);
                check(run.floor==floor&&Dungeon.depth==depth&&Dungeon.hero==run.party.heroes()[0],"same map native authority");
                check(victim.isAlive()&&floor.passable[victim.pos]&&!floor.pit[victim.pos]&&Actor.findChar(victim.pos)==victim,"actual own legal bank");
                check(peer.HP==other&&peer.pos==otherPos&&peer.buff(Bleeding.class)==null,"unaffected peer never moved or damaged");
                if(feather)check(victim.buff(Bleeding.class)==null&&(mode.equals("blast")||victim.HP==hp),"owner feather blocks only landing injury");
                else check(victim.HP<hp&&victim.buff(Bleeding.class)!=null,"native injury and bleeding on actual victim");
                System.out.println("PASS actual native "+mode+" forced chasm, seat="+slot+" feather="+feather);
            }
        }
    }

    /** Gated class-mechanics fixture only: the public start/restore class gate remains closed. */
    public static final class SlimeSpecialistSmoke {
        public static void fixture(CoopGeneratedRun r,int slot,int greenhouse){
            CoopTransitionSmoke.clearThreats(r);Hero h=r.party.heroes()[slot];h.heroClass=HeroClass.SLIMEGIRL;
            if(greenhouse>=0)h.talents.get(1).put(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.SLIME_GREENHOUSE,greenhouse);
            h.lvl=12;h.STR=9;h.updateHT(true);
            h.belongings.armor=new com.shatteredpixel.shatteredpixeldungeon.items.armor.SlimeArmor();
            h.belongings.armor.identify(false);
            r.party.refreshVision();
        }
        private static Item collect(Hero h,Item i){check(i.collect(h.belongings.backpack),"native fixture unit");return i;}
        private static void ready(CoopGeneratedRun r,Hero h){CoopDartSearchSmoke.untilDecision(r,h);}
        private static void act(CoopGeneratedRun r,Hero h,Kind kind,Item i,boolean valid){
            CoopEquipmentSmoke.act(r,h,kind,CoopItemTransferSmoke.handle(r,h,i),0,valid);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]),greenhouse=Integer.parseInt(args[1]);boolean challenge=Boolean.parseBoolean(args[2]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-slime-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                fixture(r,slot,greenhouse);
                Hero h=r.party.heroes()[slot],mate=r.party.heroes()[1-slot];
                int cell=h.pos;
                Item seed=collect(h,new com.shatteredpixel.shatteredpixeldungeon.plants.Starflower.Seed().quantity(2));
                check(!CoopSlime.bodyAllowed(mate,seed)&&CoopSlime.bodyAllowed(h,seed),"only owner and slime can body plant");
                check(CoopSlime.bodyAllowed(h,collect(h,new com.shatteredpixel.shatteredpixeldungeon.plants.Icecap.Seed())),"owner-attributed Icecap body activation available");
                ready(r,h);
                if(challenge)Dungeon.challenges|=com.shatteredpixel.shatteredpixeldungeon.Challenges.NO_HERBALISM;
                h.buff(Hunger.class).affectHunger(-100f);
                int beforeHunger=h.buff(Hunger.class).hunger(),mateHunger=mate.buff(Hunger.class).hunger();
                long before=h.actionSpendCount(),mateBefore=mate.actionSpendCount();float now=Actor.absoluteTime();
                act(r,h,Kind.SEED_BODY,seed,true);
                float expected=greenhouse==0?(challenge?20f:1f):(challenge?15f:0f);
                check(Actor.absoluteTime()==now&&Math.abs(h.cooldown()-expected)<.002f&&h.actionSpendCount()==before+1
                        &&mate.actionSpendCount()==mateBefore,"exact native body time including challenge and instant: "+h.cooldown());
                check(seed.quantity()==1&&h.buff(Bless.class)!=null&&mate.buff(Bless.class)==null&&r.floor.plants.get(cell)==null,"actual owner plant activation only, consumed exactly one");
                check(h.buff(Hunger.class).hunger()==beforeHunger-(greenhouse==2?30:0)&&mate.buff(Hunger.class).hunger()==mateHunger,"actual own greenhouse hunger");
                for(int i=0;i<2;i++)CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(i),true,r.party.inputs().lastSequence(i))),i);
                // Test native seed placement independently of challenge.
                Dungeon.challenges&=~com.shatteredpixel.shatteredpixeldungeon.Challenges.NO_HERBALISM;
                ready(r,h);act(r,h,Kind.SEED_PLANT,seed,true);
                check(r.floor.plants.get(cell) instanceof com.shatteredpixel.shatteredpixeldungeon.plants.Starflower,"native ground seed remains physical");
                Item goo=collect(h,new com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob());
                ready(r,h);act(r,h,Kind.SLIME_MATERIAL,goo,true);
                check(h.cooldown()==0&&!h.belongings.backpack.contains(goo)&&h.buff(com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfAquaticRejuvenation.AquaHealing.class)!=null
                        &&mate.buff(com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfAquaticRejuvenation.AquaHealing.class)==null,"zero-time native owner material heal");
                Item metal=collect(h,new com.shatteredpixel.shatteredpixeldungeon.items.quest.MetalShard());
                ready(r,h);act(r,h,Kind.SLIME_MATERIAL,metal,true);
                check(h.cooldown()==0&&h.belongings.armor.curseInfusionBonus&&h.belongings.armor.cursed&&!mate.belongings.armor.curseInfusionBonus,"native own armor curse-infusion, no mate mutation");
                com.shatteredpixel.shatteredpixeldungeon.items.armor.SlimeGirlArmor ca=new com.shatteredpixel.shatteredpixeldungeon.items.armor.SlimeGirlArmor();
                h.belongings.armor=ca;ca.level(0);
                check(ca.STRReq(0)==9&&ca.level()==2,"owner-level body class armor, not main hero");
                h.talents.get(1).put(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.ENERGY_ABSORPTION,2);
                h.HP=h.HT=80;mate.HP=mate.HT=80;
                h.damage(30,new Object(),DamageTag.PHYSICAL,DamageTag.NO_ARMOR);
                mate.damage(30,new Object(),DamageTag.PHYSICAL,DamageTag.NO_ARMOR);
                check(h.HP==70&&mate.HP==50,"actual slime owner damage cap only");
                System.out.println("PASS native slime body seed/ground/material/armor/cap seat="+slot+" greenhouse="+greenhouse+" challenged="+challenge);
            }
        }
    }

    /** Save and restore a supported hero's actual metamorphed greenhouse talent
     * and physical seed stack. Does not bypass the specialist class gate. */
    public static final class SlimeGreenhouseSaveSmoke {
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);boolean writing=args[1].equals("write");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-slime-save-"),"0.3.2fix1",1006);
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=writing
                    ?CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE):CoopGeneratedRun.restore(store.read())){
                Hero h=r.party.heroes()[slot],mate=r.party.heroes()[1-slot];
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent talent=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.SLIME_GREENHOUSE;
                if(writing){
                    CoopTransitionSmoke.clearThreats(r);
                    com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent old=h.talents.get(1).keySet().iterator().next();
                    h.metamorphedTalents.put(old,talent);h.talents.get(1).remove(old);h.talents.get(1).put(talent,2);
                    Item seed=new com.shatteredpixel.shatteredpixeldungeon.plants.Starflower.Seed().quantity(2);
                    check(seed.collect(h.belongings.backpack),"native seed collected");
                    CoopDartSearchSmoke.untilDecision(r,h);
                    h.buff(Hunger.class).affectHunger(-100f);int before=h.buff(Hunger.class).hunger();
                    CoopEquipmentSmoke.act(r,h,Kind.SEED_EAT,CoopItemTransferSmoke.handle(r,h,seed),0,true);
                    check(seed.quantity()==1&&h.buff(Bless.class)!=null&&h.buff(Hunger.class).hunger()==before-30
                            &&mate.buff(Bless.class)==null&&h.cooldown()==1,"native metamorphed owner eat activation and one-turn cost");
                    store.write(r.checkpoint());
                }else{
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    Item seed=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.plants.Starflower.Seed.class);
                    check(h.pointsInTalent(talent)==2&&seed!=null&&seed.quantity()==1&&h.buff(Bless.class)!=null
                            &&mate.buff(Bless.class)==null&&r.driver.recovery(slot)!=null&&r.driver.recovery(slot).kind==Kind.SEED_EAT,
                            "restored concrete consumed stack, owner native buff and recovery");
                }
                System.out.println("PASS native metamorphed greenhouse "+args[1]+" seat="+slot);
            }
        }
    }
    /** Native body hazard tests: actual scheduled effects, never grant a specialist
     * save exception. Fresh-JVM persistence uses native metamorphed greenhouse. */
    public static final class SlimeHazardsSmoke {
        public static Item seed(String type){
            if(type.equals("fire"))return new com.shatteredpixel.shatteredpixeldungeon.plants.Firebloom.Seed();
            if(type.equals("ice"))return new com.shatteredpixel.shatteredpixeldungeon.plants.Icecap.Seed();
            if(type.equals("toxic"))return new com.shatteredpixel.shatteredpixeldungeon.plants.Rotberry.Seed();
            throw new IllegalArgumentException(type);
        }
        public static void place(CoopGeneratedRun r,int slot,String type){
            Hero h=r.party.heroes()[slot],mate=r.party.heroes()[1-slot];
            int[] line=CoopWandAreaSmoke.line(r);
            for(int cell:line)Level.set(cell,Terrain.EMPTY);
            moveFixture(r,h,line[0]);moveFixture(r,mate,line[1]);
            if(type.equals("fire")){
                Level.set(line[1],Terrain.GRASS);
                Level.set(line[2],Terrain.GRASS);
            }
            if(type.equals("ice"))Level.set(line[1],Terrain.WATER);
            h.HT=h.HP=100;mate.HT=mate.HP=100;
            r.party.refreshVision();
        }
        private static void verifyStart(CoopGeneratedRun r,int slot,String type,boolean ff){
            Hero h=r.party.heroes()[slot],mate=r.party.heroes()[1-slot];
            if(type.equals("ice")){
                check(h.buff(Frost.class)!=null&&h.buff(Frost.class).cooldown()>=Frost.DURATION
                        &&(mate.buff(Frost.class)!=null)==ff,"native owner freezing and peer consent");
                if(ff)check(mate.buff(Frost.class).cooldown()>=3*Frost.DURATION,"actual water freeze duration");
            }else if(type.equals("fire")){
                Fire fire=(Fire)r.floor.blobs.get(Fire.class);
                check(fire!=null&&Blob.volumeAt(h.pos,Fire.class)==2&&fire.provenOwnerAt(h.pos)==h,"native two-unit owner fire");
            }else{
                check(Blob.volumeAt(h.pos,ToxicGas.class)==100,"native Rotberry cloud quantity");
            }
            for(int i=0;i<2;i++)CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(i),true,r.party.inputs().lastSequence(i))),i);
        }
        private static void verifyTicks(CoopGeneratedRun r,int slot,String type,boolean ff){
            if(type.equals("ice"))return;
            Hero h=r.party.heroes()[slot],mate=r.party.heroes()[1-slot];
            int hp=h.HP,other=mate.HP;
            int cell=mate.pos;
            Rat sentinel=null;
            if(type.equals("toxic")){
                int dx=mate.pos-h.pos,p=mate.pos+dx;
                sentinel=CoopWandAreaSmoke.rat(r,p,500,500);
            }
            Fire f=type.equals("fire")?(Fire)r.floor.blobs.get(Fire.class):null;
            for(int i=0;i<2000;i++){
                tick(r);
                boolean own=type.equals("fire")?h.buff(Burning.class)!=null:h.HP<hp;
                boolean reached=type.equals("fire")?Blob.volumeAt(cell,Fire.class)>0:Blob.volumeAt(cell,ToxicGas.class)>0;
                if(reached&&own&&(!ff||type.equals("fire")&&mate.buff(Burning.class)!=null||type.equals("toxic")&&mate.HP<other))break;
            }
            if(type.equals("fire")){
                check(h.buff(Burning.class)!=null&&h.buff(Burning.class).responsibleChar(h)==h,"actual self-burning retains source");
                check(Blob.volumeAt(cell,Fire.class)>0&&f.provenOwnerAt(cell)==h,"native fire spread retains body caster");
                check((mate.buff(Burning.class)!=null)==ff,"default skips only peer burning");
                if(ff)check(mate.buff(Burning.class).responsibleChar(mate)==h,"actual consenting peer debuff source");
            }else{
                check(h.HP<hp&&Blob.volumeAt(cell,ToxicGas.class)>0,"native source is not immune to own gas");
                // Wait for gas damage after it reaches the peer and farther enemy.
                for(int i=0;i<2000&&(sentinel.HP==500||ff&&mate.HP==other);i++)tick(r);
                check(sentinel.HP<500&&r.party.combatStats().run(slot).dealt==500-sentinel.HP,"native poison damage attribution survived diffusion");
                check((mate.HP<other)==ff,"default protects even in persistent toxic cloud; consent enables damage");
            }
            if(ff){
                CoopWandAreaSmoke.disableFriendlyFire(r,mate);
                int before=mate.HP;
                for(int i=0;i<2000;i++){
                    if(type.equals("fire")&&mate.buff(Burning.class)==null)break;
                    if(type.equals("toxic")&&i>=30)break;
                    tick(r);
                }
                check(mate.HP==before&&(type.equals("toxic")||mate.buff(Burning.class)==null),"revocation stops continuing attributed harm");
            }else check(mate.HP==other,"unconsenting peer HP intact");
        }
        private static void prepare(CoopGeneratedRun r,int slot,String type,boolean persistence,boolean ff){
            Hero h=r.party.heroes()[slot],mate=r.party.heroes()[1-slot];
            if(!persistence)SlimeSpecialistSmoke.fixture(r,slot,2);
            else{
                CoopTransitionSmoke.clearThreats(r);
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent greenhouse=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.SLIME_GREENHOUSE,
                        old=h.talents.get(1).keySet().iterator().next();
                h.metamorphedTalents.put(old,greenhouse);
                h.talents.get(1).remove(old);h.talents.get(1).put(greenhouse,2);
            }
            place(r,slot,type);
            Item unit=seed(type).quantity(2),other=seed(type);
            check(unit.collect(h.belongings.backpack)&&other.collect(mate.belongings.backpack),"physical seed stacks");
            check(!CoopSlime.bodyAllowed(mate,unit),"foreign seed denied");
            if(ff)CoopWandAreaSmoke.allowFriendlyFire(r);
            CoopDartSearchSmoke.untilDecision(r,h);
            float before=Actor.absoluteTime();long mateSpend=mate.actionSpendCount();
            CoopEquipmentSmoke.act(r,h,persistence?Kind.SEED_EAT:Kind.SEED_BODY,CoopItemTransferSmoke.handle(r,h,unit),0,true);
            check(unit.quantity()==1&&other.quantity()==1&&r.floor.plants.get(h.pos)==null,"exact consumed seed, no ground-object substitute");
            check(Actor.absoluteTime()==before&&Math.abs(h.cooldown()-(persistence?1:0))<.001f&&mate.actionSpendCount()==mateSpend,"native greenhouse time and peer clock");
            verifyStart(r,slot,type,ff);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);String type=args[1],mode=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-slime-hazards-"),"0.3.2fix1",1006);
            boolean persistence=mode.equals("save")||mode.equals("restore");
            if(persistence){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]));
                    CoopGeneratedRun r=mode.equals("save")?CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE):CoopGeneratedRun.restore(store.read())){
                    if(mode.equals("save")){
                        prepare(r,slot,type,true,false);store.write(r.checkpoint());
                    }else{
                        Hero h=r.party.heroes()[slot];
                        check(h.pointsInTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.SLIME_GREENHOUSE)==2
                            &&CoopItemTransferSmoke.count(h,seed(type).getClass())==1,"restored owner greenhouse and seed remainder");
                        verifyStart(r,slot,type,false);
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        verifyTicks(r,slot,type,false);
                    }
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                boolean ff=mode.equals("on");
                prepare(r,slot,type,false,ff);verifyTicks(r,slot,type,ff);
                check(Dungeon.hero==r.party.heroes()[0],"no global hero alias");
            }
            System.out.println("PASS native slime body "+type+" "+mode+" seat="+slot);
        }
    }

    /** Actual player command and native ability-landing entry paths, not direct Trap.trigger fixtures. */
    public static final class CurseLandingSmoke {
        private static final class Gear {
            final com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon weapon;
            final com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor armor;
            final com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste ring;
            Gear(Hero h,boolean keepArmor){
                weapon=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword();weapon.identify(false);weapon.cursed=false;
                armor=keepArmor?h.belongings.armor:new com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor();armor.identify(false);armor.cursed=false;
                ring=new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste();ring.identify(false);ring.cursed=false;
                h.belongings.weapon=weapon;h.belongings.armor=armor;h.belongings.ring=ring;weapon.activate(h);ring.activate(h);
            }
            int count(){return (weapon.cursed?1:0)+(armor.cursed?1:0)+(ring.cursed?1:0);}
            void verify(CoopParty p,Hero h,boolean malice,boolean effect){
                check(p.ownerOf(weapon)==h&&p.ownerOf(armor)==h&&p.ownerOf(ring)==h&&weapon.isEquipped(h)&&armor.isEquipped(h)&&ring.isEquipped(h),
                        "actual independent physical gear stays at its owner");
                if(!effect){check(count()==0&&weapon.enchantment==null&&armor.glyph==null,"unaffected actual individual gear");return;}
                if(malice)check(count()==3&&weapon.enchantment!=null&&armor.glyph!=null,"actual native Malice curses all own gear once");
                else check(count()==1&&!ring.cursed&&(weapon.cursed?weapon.enchantment!=null:armor.glyph!=null),"actual native ordinary trap curse exactly one selected own gear");
            }
        }
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Reason> REASON=
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Reason.class;
        private static int reason(Hero h){return h.buff(REASON)==null?-1:h.buff(REASON).reason;}
        private static void leap(CoopGeneratedRun r,Hero h){
            // Controlled reward floor/physical Crown fixture, real pickup and
            // original class-armor selector/action path with no ability injection.
            int depth=Dungeon.depth;Dungeon.depth=20;
            check(r.party.ledger().registerBoss(20,0,33121),"controlled boss receipt");
            r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown(),h.pos);r.party.refreshVision();int id=-1;
            for(CoopWorldJournal.HeapView row:r.driver.journal().snapshot(r.party.slotOf(h)).visibleHeaps)if(row.cell==h.pos)id=row.itemHandle;
            check(id>0,"actual physical crown handle");CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,id,0,true);Dungeon.depth=depth;
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_ARMOR_ABILITY,1,0,true);
            check(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.HeroicLeap,"actual native HeroicLeap choice");
        }
        public static void main(String[] args)throws Exception{
            int s=Integer.parseInt(args[0]);boolean malice=args[1].equals("malice");String mode=args[2];
            boolean jump=mode.equals("leap"),downed=mode.equals("downed"),flying=mode.equals("flight"),visible=mode.equals("visible");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-curse-landing-"),"0.3.2fix1",1006);
            HeroClass first=jump&&s==0?HeroClass.WARRIOR:HeroClass.FRIAR,second=jump&&s==1?HeroClass.WARRIOR:HeroClass.FRIAR;
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,first,second)){
                CoopTransitionSmoke.clearThreats(r);Hero h=r.party.heroes()[s],p=r.party.heroes()[1-s];
                if(jump)leap(r,h);
                int c=CoopWandAreaSmoke.blastCenter(r),start=c-(jump?3:1),other=c+2*r.floor.width();
                moveFixture(r,h,start);moveFixture(r,p,other);r.party.refreshVision();
                Gear own=new Gear(h,jump),peer=new Gear(p,false);
                for(Hero member:r.party.heroes())if(member.buff(REASON)!=null){member.buff(REASON).reason=100;Actor.rebaseCoopActor(member.buff(REASON),999f);}
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon ground=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger();ground.identify(false);ground.cursed=false;
                com.shatteredpixel.shatteredpixeldungeon.items.Heap heap=r.floor.drop(ground,c);
                check(heap.pos==c&&heap.items.contains(ground),"physical shared heap before hidden pressure activation");
                Trap trap=malice?new MaliceTrap():new CursingTrap();
                Level.set(c,visible?Terrain.TRAP:Terrain.SECRET_TRAP);r.floor.setTrap(trap,c);
                if(visible)trap.reveal();else trap.hide();r.party.refreshVision();
                check(Actor.findChar(c)==null&&h.fieldOfView[c]&&trap.active&&trap.visible==visible,"actual legal trap cell in private vision");
                if(!visible)for(int slot=0;slot<2;slot++)check(!containsTrap(r.driver.journal().snapshot(slot).traps(),c),"hidden identity not disclosed before move or ability");
                if(flying){com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(h,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Levitation.class,50f);check(h.flying,"native flying state");}
                if(downed){h.HP=1;h.damage(h.HT*4,new RockfallTrap(),DamageTag.UNAVOIDABLE);check(r.party.incapacitated(h),"native downed body");}
                int sanity=reason(h),peerSanity=reason(p);long peerSpend=p.actionSpendCount(),spent=h.actionSpendCount();
                if(downed){
                    float time=Actor.absoluteTime();
                    check(!r.party.inputs().submit(s,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.CELL,c,0)
                            &&h.actionSpendCount()==spent&&Actor.absoluteTime()==time&&h.pos==start&&trap.active&&!ground.cursed,
                            "actual downed input rejects before cell trap or time mutation");
                }else{
                    CoopDartSearchSmoke.untilDecision(r,h);peerSpend=p.actionSpendCount();spent=h.actionSpendCount();
                    check(CoopFloorDriver.safeAbilityLanding(h,c),"actual supported exact-class landing, even when hidden");
                    if(jump){
                        com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor a=(com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor)h.belongings.armor;a.charge=100;
                        float charge=a.charge,expected=h.armorAbility.chargeUse(h);
                        check(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.HeroicLeap.canAimForCoop(h,c),"actual original leap target permitted");
                        CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c,0,true);
                        check(Math.abs(a.charge-(charge-expected))<.001f&&r.driver.recovery(s)!=null,"actual charged native leap and recovery");
                    }else CoopEquipmentSmoke.act(r,h,Kind.CELL,c,0,true);
                    check(h.pos==c&&h.actionSpendCount()==spent+1&&p.actionSpendCount()==peerSpend&&p.pos==other,"actual landing exactly one owner action, independent peer clock and position");
                    check(r.driver.journal().snapshot(s).player(s).cell==c&&r.driver.journal().snapshot(1-s).player(s).cell==c,"both actual authority views agree on landing");
                }
                boolean affects=!downed&&!flying;
                own.verify(r.party,h,malice,affects);peer.verify(r.party,p,malice,false);
                check(ground.cursed==affects&&heap.items.contains(ground)&&r.party.ownerOf(ground)==null,"actual shared heap cursed only on physical activation, never moved into inventory");
                if(affects){
                    check(!trap.active&&trap.visible&&r.floor.map[c]==Terrain.INACTIVE_TRAP&&ground.enchantment!=null,
                            "actual native pressure reveals/disarms trap and shared curse");
                    check(containsTrap(r.driver.journal().snapshot(s).traps(),c),"actual native icon disclosed only after entry");
                }else check(trap.active&&!ground.cursed,"no native pressure from flying or downed");
                check(reason(h)==sanity-(affects&&!jump?20:0)&&reason(p)==peerSanity,"actual original Reason both trap+equip cost only affected Friar");
                check(Dungeon.hero==r.party.heroes()[0],"no global hero swapping");
            }
            System.out.println("PASS actual original curse landing seat="+s+" trap="+args[1]+" mode="+mode);
        }
    }
}
