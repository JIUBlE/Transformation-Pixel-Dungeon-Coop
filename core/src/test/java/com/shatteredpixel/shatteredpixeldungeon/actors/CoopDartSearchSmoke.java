package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import java.nio.file.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopFirstShopSmoke.*;

/** Isolated native mechanics fixtures on a generated floor. The graphical
 * journey independently tests natural secret discovery without fixtures. */
public final class CoopDartSearchSmoke {
    static void untilDecision(CoopGeneratedRun r,Hero h){
        for(int i=0;i<1000;i++){
            Actor due=r.driver.due();
            if(due instanceof Hero){
                int slot=r.party.slotOf((Hero)due);
                if(r.driver.recovery(slot)==null){
                    if(due==h)return;
                    CoopTransitionSmoke.submit(r,slot,Kind.WAIT,-1);
                }
            }
            CoopTransitionSmoke.advance(r);
        }
        throw new AssertionError("native decision boundary");
    }
    static void send(CoopGeneratedRun r,Hero h,Kind k,int cell){
        untilDecision(r,h);
        CoopTransitionSmoke.submit(r,r.party.slotOf(h),k,cell);
        CoopTransitionSmoke.advance(r);
    }
    static void search(CoopGeneratedRun r,Hero[] heroes){
        Hero h=heroes[1];Level l=r.floor;
        int door=-1,adj=-1;
        for(int c=0;c<l.length()&&door<0;c++)if(l.map[c]==Terrain.SECRET_DOOR||l.map[c]==Terrain.DOOR||l.map[c]==Terrain.OPEN_DOOR){
            for(int dy=-1;dy<=1&&door<0;dy++)for(int dx=-1;dx<=1;dx++){
                int n=c+dy*l.width()+dx;
                if(n!=c&&l.insideMap(n)&&l.passable[n]&&!l.pit[n]&&l.traps.get(n)==null&&Actor.findChar(n)==null){
                    door=c;adj=n;break;
                }
            }
        }
        check(door>=0,"original generated doorway fixture");
        Level.set(door,Terrain.SECRET_DOOR,l);
        moveFixture(r,h,adj);
        untilDecision(r,h);
        r.party.refreshVision();
        check(h.fieldOfView[door]&&l.secret[door],"secondary personally sees concealed terrain");
        check(!r.party.inputs().submit(1,99999,r.party.inputs().epoch(),Kind.SEARCH,door,0)
                &&!r.party.inputs().submit(1,99999,r.party.inputs().epoch(),Kind.SEARCH,-1,1),"search cannot accept attacker-chosen coordinates or quantities");
        long oldCount=h.actionSpendCount(),otherCount=heroes[0].actionSpendCount();
        CoopTransitionSmoke.submit(r,1,Kind.SEARCH,-1);
        CoopTransitionSmoke.advance(r);
        check(h.pos==adj&&l.map[door]==Terrain.DOOR&&h.actionSpendCount()>oldCount,"secondary native search discovers secret without movement");
        check(r.driver.recovery(1)!=null&&r.driver.recovery(1).kind==Kind.SEARCH
                &&Math.abs(h.cooldown()-2f)<.001f,"native two-turn searching cost");
        check(r.driver.journal().snapshot(0).terrain()[door]==Terrain.DOOR
                &&r.driver.journal().snapshot(1).terrain()[door]==Terrain.DOOR,"shared discovery, both projections");
        untilDecision(r,heroes[0]);
        check(r.driver.recovery(1)!=null,"other hero can act during search recovery");
        CoopTransitionSmoke.submit(r,0,Kind.WAIT,-1);CoopTransitionSmoke.advance(r);
        check(heroes[0].actionSpendCount()>otherCount,"other hero actually spent own turn");
        untilDecision(r,h);oldCount=h.actionSpendCount();
        CoopTransitionSmoke.submit(r,1,Kind.SEARCH,-1);CoopTransitionSmoke.advance(r);
        check(h.actionSpendCount()>oldCount&&r.driver.recovery(1)!=null,"search with already revealed door still spends original time");
        check(Dungeon.hero==heroes[0],"no hero swapping");
        untilDecision(r,h);
        System.out.println("PASS native secondary search, shared map, real two-turn timeline and partner decision");
    }
    static void trap(CoopGeneratedRun r,Hero[] heroes){
        Hero h=heroes[1];Level l=r.floor;
        int origin=h.pos, cell=CoopTransitionSmoke.adjacent(l,origin);
        Level.set(cell,Terrain.TRAP,l);
        WornDartTrap trap=new WornDartTrap();l.setTrap(trap,cell).reveal();
        int hp=h.HP,other=heroes[0].HP;
        send(r,h,Kind.CELL,cell);
        check(h.pos==cell&&!trap.active&&l.map[cell]==Terrain.INACTIVE_TRAP,"native manual step triggers and disarms active worn dart");
        untilDecision(r,h);
        check(h.HP<hp&&heroes[0].HP>=other&&h.isAlive(),"native headless dart hurts the triggering secondary, not primary");
        send(r,h,Kind.CELL,origin);
        int after=h.HP;
        send(r,h,Kind.CELL,cell);
        untilDecision(r,h);
        check(h.pos==cell&&h.HP>=after&&!trap.active,"spent native trap is traversable and cannot deal repeated damage");
        check(Dungeon.hero==heroes[0],"native trap never swaps hero");
        System.out.println("PASS original worn dart activation/damage and spent trap movement");
    }
    public static void main(String[] args)throws Exception{
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-coop-dart-search-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            CoopTransitionSmoke.clearThreats(r);
            Hero[] heroes=r.party.heroes();
            search(r,heroes);trap(r,heroes);
        }
    }
}
