package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol;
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
        check(t.visible&&(!t.active||kind.equals("gateway")),"native trap activation/disarm");
        if(b.fieldOfView[cell])check(containsTrap(r.driver.journal().snapshot(1).traps(),cell),"post-trigger actual native icon receipt");
        int bit=0;
        switch(kind){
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
            check(!a.fieldOfView[cell]&&!mask(r,0,cell,bit),"no hidden hazard leak");
            for(int i=0;i<100;i++){
                tick(r);
                if(kind.equals("chilling")&&(b.buff(Chill.class)!=null||b.buff(Frost.class)!=null))break;
                if(kind.equals("shocking")&&b.buff(Paralysis.class)!=null)break;
                if(kind.equals("toxic")&&b.HP<hp)break;
                if(kind.equals("confusion")&&b.buff(Vertigo.class)!=null)break;
            }
            check(a.HP>=other,"offscreen partner not affected by local hazard");
            check(kind.equals("chilling")?(b.buff(Chill.class)!=null||b.buff(Frost.class)!=null)
                    :kind.equals("shocking")?b.buff(Paralysis.class)!=null
                    :kind.equals("toxic")?b.HP<hp:b.buff(Vertigo.class)!=null,"native hazard evolves and affects victim");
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
        System.out.println("PASS native sewer "+kind+" with real secondary authority step");
    }
    public static void main(String[] args)throws Exception{
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-coop-sewer-hazard-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            scenario(r,args[0]);
        }
    }
}
