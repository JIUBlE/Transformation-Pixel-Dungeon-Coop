package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Eye;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RipperDemon;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import com.watabou.utils.PathFinder;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.BitSet;
import java.util.function.Supplier;

/** Real queued native hazards in generated ordinary floors, with a fixture
 * placement chosen to distinguish the unsafe old landing algorithm from the
 * actual committed owner resurrection. No production admission is granted. */
public final class CoopUnblessedLandingSmoke {
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);}
    private static boolean plain(Level l,int c){
        if(c<0||c>=l.length()||!l.insideMap(c)||!l.passable[c]||l.solid[c]||l.pit[c]
                ||l.traps.get(c)!=null||l.plants.get(c)!=null||l.getTransition(c)!=null||l.heaps.get(c)!=null)return false;
        return l.map[c]==Terrain.EMPTY||l.map[c]==Terrain.EMPTY_DECO||l.map[c]==Terrain.GRASS;
    }
    private static boolean empty(Level l,int c){return plain(l,c)&&Actor.findChar(c)==null;}
    private static boolean preWarningSafe(Level l,int c,int death,Hero owner,Hero peer){
        if(c==death||c==peer.pos||!plain(l,c))return false;
        Char ch=Actor.findChar(c);
        if(ch!=null&&ch!=owner)return false; // the fixture owner will stand at death instead
        for(Blob b:l.blobs.values())if(b.cur!=null&&c<b.cur.length&&b.cur[c]>0)return false;
        for(Mob m:l.mobs)if(m.isAlive()&&m.alignment==Char.Alignment.ENEMY&&l.distance(c,m.pos)<=1)return false;
        return true;
    }
    /** Independent old deterministic regular-floor landing geometry without
     * future warnings. Used only to prove a real discriminating fixture. */
    private static int oldLanding(Level l,int death,Hero h,Hero peer,BitSet avoid){
        int[] dist=new int[l.length()];Arrays.fill(dist,-1);dist[death]=0;
        ArrayDeque<Integer> q=new ArrayDeque<>();q.add(death);int best=-1;
        while(!q.isEmpty()){
            int c=q.removeFirst();
            if(preWarningSafe(l,c,death,h,peer)&&(avoid==null||!avoid.get(c))
                    &&(best<0||dist[c]>dist[best]))best=c;
            for(int step:new int[]{-1,1,-l.width(),l.width()}){
                int n=c+step;
                if(n>=0&&n<l.length()&&l.insideMap(n)&&l.adjacent(n,c)&&dist[n]<0&&l.passable[n]
                        &&!l.pit[n]&&(!l.solid[n]||l.map[n]==Terrain.DOOR)){
                    dist[n]=dist[c]+1;q.add(n);
                }
            }
        }
        return best;
    }
    private static BitSet bits(int[] cells){BitSet mask=new BitSet();for(int c:cells)if(c>=0)mask.set(c);return mask;}
    private static void markNeighbour(Level l,BitSet mask,int c){
        if(c<0||!l.insideMap(c))return;
        mask.set(c);
        for(int step:PathFinder.NEIGHBOURS8){int n=c+step;if(l.insideMap(n)&&l.adjacent(c,n))mask.set(n);}
    }
    private static void move(CoopGeneratedRun r,Hero h,int c){CoopFirstShopSmoke.moveFixture(r,h,c);}
    private static void tick(CoopGeneratedRun r){CoopSewerBossSmoke.tick(r);}
    private static int tip(CoopGeneratedRun r,Hero h,Hero peer){
        Level l=r.floor;
        int c=oldLanding(l,h.pos,h,peer,null);
        check(c>=0&&empty(l,c),"original farthest landing available");
        return c;
    }
    private static Supplier<BitSet> bomb(CoopGeneratedRun r,Hero h,Hero peer,int tip){
        Level l=r.floor;Bomb bomb=new Bomb();
        check(bomb.collect(peer.belongings.backpack),"physical bomb belongs to peer");
        int aim=-1;
        choose:for(int offset:PathFinder.NEIGHBOURS8){
            int c=tip+offset;
            if(!empty(l,c)||!l.adjacent(tip,c))continue;
            for(int shooter=0;shooter<l.length();shooter++){
                if(!empty(l,shooter)||shooter==tip||l.distance(shooter,c)<2||l.distance(shooter,c)>4)continue;
                move(r,peer,shooter);
                if(bomb.coopCanThrow(peer,c)){aim=c;break choose;}
            }
        }
        check(aim>=0,"actual throw geometry into adjacent danger area");
        CoopEquipmentSmoke.act(r,peer,Kind.THROW_BOMB,CoopItemTransferSmoke.handle(r,peer,bomb),aim,true);
        check(Bomb.hasCoopFuse(l),"registered physical native fuse");
        return ()->{
            int[] scratch=PathFinder.distance.clone();
            BitSet warning=bits(Bomb.coopWarningCells(l));
            check(Arrays.equals(scratch,PathFinder.distance),"warning query does not clobber live pathfinder scratch");
            return warning;
        };
    }
    private static Supplier<BitSet> pit(CoopGeneratedRun r,int tip){
        final Level l=r.floor;final PitfallTrap trap=new PitfallTrap();trap.pos=tip;
        Actor.addDelayed(new Actor(){
            {actPriority=VFX_PRIO;}
            @Override protected boolean act(){trap.activate();Actor.remove(this);return true;}
        },0);
        Supplier<BitSet> warning=()->{
            BitSet cells=new BitSet();
            for(Actor a:Actor.all())if(a instanceof PitfallTrap.DelayedPit){
                PitfallTrap.DelayedPit p=(PitfallTrap.DelayedPit)a;
                if(p.depth==Dungeon.depth&&p.branch==Dungeon.branch)cells.or(bits(p.positions));
            }
            return cells;
        };
        for(int i=0;warning.get().isEmpty();i++){check(i<20,"native delayed pit prepared");tick(r);}
        check(!l.pit[tip],"actual collapse has not fired");
        return warning;
    }
    private static Supplier<BitSet> mob(CoopGeneratedRun r,Hero h,Hero peer,int tip,String mode){
        Level l=r.floor;
        Mob mob="necro".equals(mode)?new Necromancer():"eye".equals(mode)?new Eye():new RipperDemon();
        // Native target is at the old farthest endpoint when the AI commits
        // its warning. The owner fixture subsequently moves the target away
        // without advancing or modifying that native warning.
        move(r,peer,tip);
        int at=-1;
        for(int c=0;c<l.length();c++)if(empty(l,c)&&l.distance(c,tip)>=3&&l.distance(c,tip)<=5
                &&new Ballistica(c,tip,Ballistica.STOP_TARGET|Ballistica.STOP_SOLID).collisionPos==tip){at=c;break;}
        check(at>=0,"native hostile actor has valid target geometry");
        mob.pos=at;mob.state=mob.HUNTING;l.mobs.add(mob);Actor.addDelayed(mob,0);
        mob.aggro(peer);mob.beckon(peer.pos);r.party.refreshVision();
        Supplier<BitSet> warning=()->{
            check(mob.isAlive()&&Actor.findById(mob.id())==mob,"actual registered hostile actor");
            if(mob instanceof Necromancer){
                BitSet cells=new BitSet();markNeighbour(l,cells,((Necromancer)mob).coopSummoningCell());return cells;
            }
            if(mob instanceof Eye)return bits(((Eye)mob).coopWarningCells());
            return bits(((RipperDemon)mob).coopLandingWarningCells());
        };
        for(int i=0;warning.get().isEmpty();i++){check(i<400,"actual native "+mode+" warning prepared");tick(r);}
        check(!warning.get().isEmpty(),"native pending AI warning");
        // Move the target off its committed danger geometry, as a real
        // player may prior to a deferred attack. No scheduler tick here.
        for(int c=0;c<l.length();c++)if(empty(l,c)&&!warning.get().get(c)&&l.distance(c,tip)>=4){
            move(r,peer,c);return warning;
        }
        throw new AssertionError("safe target fixture position after warning");
    }
    private static void lethal(Hero hero){
        hero.HP=1;hero.damage(hero.HT*4,new RockfallTrap(),DamageTag.UNAVOIDABLE);
    }
    static void fixture(CoopGeneratedRun r,int seat,String mode){
        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];Level l=r.floor;
        CoopTransitionSmoke.clearThreats(r);
        h.HP=h.HT=1000;peer.HP=peer.HT=1000;
        r.party.enableDiagnosticUnblessed();
        check(new Ankh().collect(h.belongings.backpack)&&new Ankh().collect(peer.belongings.backpack),"two distinct physical unblessed Ankhs");
        int tip=tip(r,h,peer);
        Supplier<BitSet> warning="bomb".equals(mode)?bomb(r,h,peer,tip):"pit".equals(mode)?pit(r,tip):mob(r,h,peer,tip,mode);
        BitSet mask=warning.get();
        check(!mask.isEmpty(),"native warning is committed");
        int death=-1,unsafe=-1,safe=-1;
        for(int c=0;c<l.length();c++){
            if(!plain(l,c)||c==peer.pos||Actor.findChar(c)!=null&&Actor.findChar(c)!=h)continue;
            int a=oldLanding(l,c,h,peer,null),b=oldLanding(l,c,h,peer,mask);
            if(a>=0&&mask.get(a)&&b>=0&&b!=a){death=c;unsafe=a;safe=b;break;}
        }
        check(death>=0,"warning demonstrably covers old furthest landing, with alternate safe candidate: "+mode+" tip="+tip+" warning="+mask);
        move(r,h,death);check(oldLanding(l,death,h,peer,null)==unsafe&&oldLanding(l,death,h,peer,mask)==safe,"fixture geometry unchanged");
        int used=Statistics.ankhsUsed,peerCell=peer.pos;
        lethal(h);lethal(peer);check(r.party.awaitingAnkhDecision()&&r.party.ankhOfferToken(seat)>0,"both actual native deaths leave a private offer");
        float time=Actor.absoluteTime();
        check(r.party.inputs().submit(seat,r.party.inputs().lastSequence(seat)+1,r.party.inputs().epoch(),Kind.ANKH_CONFIRM,0,0),"actual owner confirms empty keeper choice");
        check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"authoritative resurrection boundary");
        BitSet after=warning.get();Heap heap=l.heaps.get(death);
        check(r.party.life(seat)==CoopParty.Life.ACTIVE&&h.HP==h.HT&&h.pos==safe&&!after.get(h.pos)
                &&h.belongings.lostInventory()&&Statistics.ankhsUsed==used+1&&peer.pos==peerCell
                &&r.party.life(1-seat)==CoopParty.Life.DOWNED&&r.party.ankhOfferToken(1-seat)>0
                &&heap!=null&&heap.items.stream().anyMatch(i->i instanceof LostBackpack)
                &&Actor.absoluteTime()==time&&mask.equals(after),
                "actual native owner avoids already committed warning without moving peer or advancing hazard; old="+unsafe+" actual="+h.pos+" expected="+safe);
        System.out.println("PASS actual native "+mode+" displaced unsafe old landing="+unsafe+" to safe="+safe+" owner seat="+seat+" depth="+Dungeon.depth);
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String mode=args[1];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-ankh-landing-"),"0.3.2fix1",1006);
        if("eye".equals(mode)||"ripper".equals(mode)){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                check(Dungeon.depth==24,"real ordinary Halls checkpoint");
                fixture(r,seat,mode);
            }
        }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            if("necro".equals(mode))CoopSewerHazardsSmoke.PrisonActors.travel(r);
            fixture(r,seat,mode);
        }
    }
}
