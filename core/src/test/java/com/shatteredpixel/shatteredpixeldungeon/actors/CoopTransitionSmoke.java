package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfFeatherFall;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.PitRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.WeakFloorRoom;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.watabou.utils.PathFinder;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopViewReplica;
import java.nio.file.Files;
import java.nio.file.Paths;

public final class CoopTransitionSmoke {
    static long seq;
    static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);}
    static void submit(CoopGeneratedRun run,int slot,Kind kind,int target) {
        check(run.party.inputs().submit(slot,++seq,run.party.inputs().epoch(),kind,target),"submit "+kind);
    }
    static void advance(CoopGeneratedRun run) {check(run.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"advance");}
    static void untilHero(CoopGeneratedRun run){
        for(int i=0;i<500;i++){
            if(run.driver.due() instanceof Hero)return;
            advance(run);
        }
        throw new AssertionError("due");
    }
    static LevelTransition stair(Level floor,LevelTransition.Type type) {
        for(LevelTransition t:floor.transitions)if(t.type==type)return t;
        throw new AssertionError("missing actual stair");
    }
    static int adjacent(Level l,int c){
        for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
            int i=c+dy*l.width()+dx;
            if(i!=c && l.insideMap(i)&&l.passable[i]&&!l.pit[i]&&l.traps.get(i)==null&&Actor.findChar(i)==null)return i;
        }
        throw new AssertionError("fixture placement");
    }
    static void clearThreats(CoopGeneratedRun run) {
        for(Mob mob:run.floor.mobs.toArray(new Mob[0])) if(mob.alignment==Char.Alignment.ENEMY) mob.destroyWithoutRewards();
        run.party.refreshVision();
        for(int i=0;run.party.inputs().mode()!=com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Mode.EXPLORATION;i++){
            check(i<500,"leave combat");
            if(run.driver.due() instanceof Hero)submit(run,run.party.slotOf((Hero)run.driver.due()),Kind.WAIT,-1);
            advance(run);
        }
    }
    /** Fixture brings actors to actual generated stair, avoiding a separate
     * pathfinding/combat test. Transition itself must use real authority inputs. */
    static void place(CoopGeneratedRun run,LevelTransition stair){
        Hero[] h=run.party.heroes();
        int active=run.party.life(0)==CoopParty.Life.ACTIVE?0:1;
        h[active].pos=stair.cell();
        h[1-active].pos=run.party.bothActive()?adjacent(run.floor,stair.cell()):stair.cell();
        run.party.refreshVision();
    }
    static void vote(CoopGeneratedRun run,LevelTransition stair){
        for(int s=0;s<2;s++)if(run.party.life(s)==CoopParty.Life.ACTIVE)submit(run,s,Kind.TRANSITION,stair.cell());
    }
    static void kill(CoopGeneratedRun run,int slot){
        Hero lost=run.party.heroes()[slot];
        Rat source=new Rat();
        Actor.addDelayed(new Actor(){
            {actPriority=VFX_PRIO;}
            @Override protected boolean act(){
                lost.damage(200,source,DamageTag.PHYSICAL);
                Actor.remove(this);return true;
            }
        },0);
        advance(run);
        check(run.party.life(slot)==CoopParty.Life.DOWNED,"downed");
    }
    public static void main(String[] args)throws Exception {
        int lostSlot=Integer.parseInt(args[0]); // -1 = both live, 0/1 = LOST.
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-coop-transfer-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            Level first=run.floor; CoopParty party=run.party; Hero[] h=party.heroes();
            int id0=h[0].id(),id1=h[1].id(); Item w0=h[0].belongings.weapon(),w1=h[1].belongings.weapon();
            clearThreats(run);
            LevelTransition exit=stair(first,LevelTransition.Type.REGULAR_EXIT);
            place(run,exit); untilHero(run);
            // Existing physical heap and shared room resources must survive the visit.
            int markerCell=adjacent(first,exit.cell());
            Heap marker=first.drop(new Gold(123),markerCell);
            party.ledger().collect(2); Dungeon.gold=777;
            if(lostSlot>=0){
                kill(run,lostSlot);
                check(party.votedTransition()==null,"cannot abandon DOWNED");
                for(int i=0;party.life(lostSlot)!=CoopParty.Life.LOST;i++){
                    check(i<500,"expiry");
                    if(run.driver.due() instanceof Hero)submit(run,1-lostSlot,Kind.WAIT,-1);
                    advance(run);
                }
                clearThreats(run); place(run,exit);
                party.inputs().setConnected(lostSlot,false);
                check(!party.inputs().paused(),"offline spectator does not gate stairs");
            }
            untilHero(run);
            if(lostSlot<0){
                submit(run,0,Kind.TRANSITION,exit.cell());
                check(party.votedTransition()==null,"one vote not enough");
                submit(run,1,Kind.TRANSITION,exit.cell());
                first.locked=true;
                check(party.votedTransition()==null,"sealed exit rejects");
                first.locked=false;
                party.inputs().invalidateWorldInput();
                check(party.votedTransition()==null,"danger/epoch clears votes");
                // Deliberately give a live teammate genuine pending action debt.
                Hero due=(Hero)run.driver.due(), other=h[1-party.slotOf(due)];
                Actor.rebaseCoopActor(other,1.75f+due.cooldown());
            }
            vote(run,exit);
            check(party.votedTransition()==exit,"eligible actual stair");
            long beforeEpoch=party.inputs().epoch(); float dueTime=Actor.absoluteTime()+run.driver.due().cooldown();
            float[] dueDebt={Math.max(0,h[0].cooldown()-run.driver.due().cooldown()),Math.max(0,h[1].cooldown()-run.driver.due().cooldown())};
            Hunger[] hunger={h[0].buff(Hunger.class),h[1].buff(Hunger.class)};
            CoopFloorDriver old=run.driver;
            CoopWorldJournal.Frame oldFrame=old.journal().snapshot(0);
            CoopViewReplica replica=new CoopViewReplica(0);replica.reset(oldFrame);
            check(old.advanceOne()==CoopFloorDriver.Result.TRANSITIONED,"actual native second floor");
            check(run.floor!=first && Dungeon.depth==2 && run.party==party && Dungeon.hero==h[0],"new generated map same room");
            check(Actor.absoluteTime()==dueTime && Actor.findById(id0)==h[0]&&Actor.findById(id1)==h[1],"absolute time and stable IDs");
            check(h[0].belongings.weapon()==w0&&h[1].belongings.weapon()==w1&&Dungeon.gold==777&&party.ledger().seals()==2,"inventory and wallet preserved");
            for(int s=0;s<2;s++){
                check(h[s].buff(Hunger.class)==hunger[s],"buff object retained");
                if(party.life(s)==CoopParty.Life.ACTIVE)check(Math.abs(h[s].cooldown()-dueDebt[s])<.001f,"native action debt preserved");
            }
            check(!party.inputs().submit(lostSlot<0?0:1-lostSlot,999,beforeEpoch,Kind.WAIT,-1),"stale old-floor packet");
            check(old.advanceOne()==CoopFloorDriver.Result.STOPPED,"old actor driver retired");
            CoopWorldJournal.Frame newFrame=run.driver.journal().snapshot(0);
            check(newFrame.floorGeneration==1&&newFrame.depth==2&&!newFrame.stream.equals(oldFrame.stream)&&newFrame.ashCredits==2,"new map full frame");
            replica.reset(newFrame);
            check(replica.accept(oldFrame)==CoopViewReplica.Apply.WRONG_STREAM,"old frame rejected");
            try{replica.reset(oldFrame);throw new AssertionError("old snapshot rollback");}
            catch(IllegalArgumentException expected){}
            if(lostSlot>=0){
                check(party.life(lostSlot)==CoopParty.Life.LOST&&!party.inputs().paused(),"lost role preserved");
                CoopWorldJournal.Frame spectator=run.driver.journal().snapshot(lostSlot);
                check(spectator.spectator&&spectator.cameraTargetId==h[1-lostSlot].id(),"spectator follows over floor");
                check(Actor.findChar(h[1-lostSlot].pos)==h[1-lostSlot],"lost does not occupy arrival");
            }
            // Real second floor entrance returns to the existing original first floor.
            clearThreats(run); LevelTransition entrance=stair(run.floor,LevelTransition.Type.REGULAR_ENTRANCE);
            place(run,entrance);untilHero(run);vote(run,entrance);
            check(run.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED,"actual ascent");
            check(Dungeon.depth==1&&run.floor==first&&first.heaps.get(markerCell)==marker,"previous floor retained not regenerated");
            check(run.party.ledger().seals()==2&&Dungeon.gold==777&&party.floorGeneration()==2,"same room retained on revisit");
            check(old.advanceOne()==CoopFloorDriver.Result.STOPPED,"old driver cannot revive on revisit");
            System.out.println("PASS real generated 1->2->1, lostSlot="+lostSlot+"; party, clocks, frame generations, heap retained");
        }
    }

    /** Original seed provides a real generated WeakFloor and PitRoom; fixture only
     * clears enemies and positions the two heroes by the real pit. */
    public static final class CoopPitSmoke {
        public static final long SEED=10;
        public static int fixture(CoopGeneratedRun run,int protectedSlot){
            clearThreats(run);
            RegularLevel f=(RegularLevel)run.floor;
            for(int cell=0;cell<f.length();cell++){
                if(!f.insideMap(cell)||!f.pit[cell]||f.solid[cell]||!(f.room(cell) instanceof WeakFloorRoom))continue;
                int first=-1,second=-1;
                for(int d:PathFinder.NEIGHBOURS8){
                    int p=cell+d;
                    if(!f.insideMap(p)||!f.passable[p]||f.pit[p]||f.traps.get(p)!=null||f.getTransition(p)!=null||Actor.findChar(p)!=null)continue;
                    if(first<0)first=p;else{second=p;break;}
                }
                if(second<0)continue;
                Hero[] h=run.party.heroes();h[0].pos=first;h[1].pos=second;
                for(Hero hero:h)hero.HP=hero.HT=80;
                run.party.refreshVision();
                if(!run.party.canVoteFall(0,cell)||!run.party.canVoteFall(1,cell))continue;
                ElixirOfFeatherFall elixir=new ElixirOfFeatherFall();elixir.identify(false);
                check(elixir.collect(h[protectedSlot].belongings.backpack),"native feather bottle");
                return cell;
            }
            throw new AssertionError("seed missing actual shared WeakFloor approach");
        }
        private static boolean warning(CoopGeneratedRun run,int slot,int cell){
            int[] h=run.driver.journal().snapshot(slot).hazards();
            for(int i=0;i<h.length;i+=2)if(h[i]==cell&&(h[i+1]&CoopNativeProtocol.TERRAIN_COLLAPSE_WARNING)!=0)return true;
            return false;
        }
        private static void trap(CoopGeneratedRun run,int slot,boolean feather){
            clearThreats(run);
            Hero victim=run.party.heroes()[slot],peer=run.party.heroes()[1-slot];
            victim.HT=victim.HP=80;peer.HT=peer.HP=80;
            if(feather){
                ElixirOfFeatherFall bottle=new ElixirOfFeatherFall();bottle.identify(false);
                check(bottle.collect(victim.belongings.backpack),"native trap feather bottle");
                CoopEquipmentSmoke.act(run,victim,Kind.DRINK_POTION,CoopItemTransferSmoke.handle(run,victim,bottle),0,true);
            }
            Level l=run.floor;
            int cell=-1;
            for(int p=0;p<l.length()&&cell<0;p++){
                if(!l.insideMap(p)||l.distance(peer.pos,p)<6||peer.fieldOfView[p])continue;
                boolean clean=true;
                for(int d:PathFinder.NEIGHBOURS9){
                    int n=p+d;
                    if(!l.insideMap(n)||!l.passable[n]||l.pit[n]||l.traps.get(n)!=null||l.heaps.get(n)!=null
                            ||l.plants.get(n)!=null||Actor.findChar(n)!=null||l.getTransition(n)!=null)clean=false;
                }
                if(clean)cell=p;
            }
            check(cell>=0,"generated clear trap placement");
            victim.pos=cell+1;run.party.refreshVision();
            Level.set(cell,Terrain.TRAP,l);PitfallTrap trap=new PitfallTrap();l.setTrap(trap,cell).reveal();
            CoopDartSearchSmoke.untilDecision(run,victim);
            int hp=victim.HP,other=peer.HP,peerPos=peer.pos,depth=Dungeon.depth;
            submit(run,slot,Kind.CELL,cell);
            advance(run);
            check(victim.pos==cell&&!trap.active&&victim.buff(PitfallTrap.DelayedPit.class)!=null,"real native delayed pit activation on seat");
            // The native warning is personal in private vision, shared in normal co-op.
            // The fixture must still be outside the partner's *personal* FOV.
            check(victim.fieldOfView[cell]&&!peer.fieldOfView[cell],"collapse fixture belongs to victim's personal vision");
            check(warning(run,slot,cell),"victim sees native collapse warning");
            check(run.driver.journal().snapshot(1-slot).renderFov()[cell]==!run.party.privateVision(),
                    "partner disclosure follows room vision policy");
            check(warning(run,1-slot,cell)==!run.party.privateVision(),
                    "collapse warning follows private versus shared vision");
            for(int i=0;victim.buff(PitfallTrap.DelayedPit.class)!=null;i++){
                check(i<500,"delayed native pit must resolve");
                Actor due=run.driver.due();
                if(due instanceof Hero&&run.driver.recovery(run.party.slotOf((Hero)due))==null)submit(run,run.party.slotOf((Hero)due),Kind.WAIT,-1);
                advance(run);
            }
            check(!warning(run,slot,cell),"resolved warning cleared");
            check(run.floor==l&&Dungeon.depth==depth&&peer.pos==peerPos&&victim.pos==cell&&Actor.findChar(cell)==victim
                            &&peer.HP==other&&peer.buff(Bleeding.class)==null,"trap must not move or damage uncaught peer or replace shared floor");
            if(feather)check(victim.HP==hp&&victim.buff(Bleeding.class)==null&&victim.buff(ElixirOfFeatherFall.FeatherBuff.class)!=null
                   &&victim.buff(ElixirOfFeatherFall.FeatherBuff.class).cooldown()<41,"native feather fall protects actual caught hero");
            else check(victim.HP<hp&&victim.buff(Bleeding.class)!=null,"native fall injury and bleeding on actual caught hero");
            System.out.println("PASS delayed native pit, independent caught hero seat="+slot+" feather="+feather);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-pit-native-"),"0.3.2fix1",1006);
            boolean privateVision=args.length>2&&args[2].equals("private");
            try(CoopGeneratedRun run=CoopVisionFixture.start(SEED,HeroClass.WARRIOR,HeroClass.MAGE,privateVision)){
                if(args.length>1){trap(run,slot,args[1].equals("feather-trap"));return;}
                int cell=fixture(run,slot);Hero a=run.party.heroes()[slot],b=run.party.heroes()[1-slot];
                ElixirOfFeatherFall item=a.belongings.getItem(ElixirOfFeatherFall.class);
                check(item!=null,"native feather potion");
                CoopEquipmentSmoke.act(run,a,Kind.DRINK_POTION,CoopItemTransferSmoke.handle(run,a,item),0,true);
                check(a.buff(ElixirOfFeatherFall.FeatherBuff.class)!=null&&b.buff(ElixirOfFeatherFall.FeatherBuff.class)==null,"personal original feather");
                // Finish the personal drink and reach an actual hero input boundary.
                for(int i=0;run.driver.recovery(slot)!=null;i++){
                    check(i<500,"consumption recovery");
                    Actor due=run.driver.due();
                    if(due instanceof Hero&&run.driver.recovery(run.party.slotOf((Hero)due))==null)submit(run,run.party.slotOf((Hero)due),Kind.WAIT,-1);
                    advance(run);
                }
                untilHero(run);int hpA=a.HP,hpB=b.HP;
                Level old=run.floor;long epoch=run.party.inputs().epoch();CoopFloorDriver oldDriver=run.driver;
                submit(run,slot,Kind.PIT_DESCENT,cell);
                check(run.party.votedFallCell()==-1&&run.floor==old&&Dungeon.depth==1,"one protected vote never commits descent");
                submit(run,1-slot,Kind.TRANSITION,cell);
                check(run.party.votedFallCell()==-1&&run.party.votedTransition()==null,"stair vote cannot substitute for pit consent");
                run.party.inputs().invalidateWorldInput();
                submit(run,0,Kind.PIT_DESCENT,cell);submit(run,1,Kind.PIT_DESCENT,cell);
                check(run.party.votedFallCell()==cell&&oldDriver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED,"actual authority pit relocation");
                check(Dungeon.depth==2&&run.floor!=old&&Dungeon.hero==run.party.heroes()[0]&&Actor.findById(a.id())==a&&Actor.findById(b.id())==b,"native map and actor identities");
                check(a.pos!=b.pos&&run.floor.adjacent(a.pos,b.pos),"two distinct local landing cells");
                check(((RegularLevel)run.floor).room(a.pos) instanceof PitRoom&&((RegularLevel)run.floor).room(a.pos)==((RegularLevel)run.floor).room(b.pos),"both reached actual native PitRoom");
                check(!run.party.inputs().submit(slot,999999,epoch,Kind.PIT_DESCENT,cell),"stale old-floor vote denied");
                check(a.buff(Chasm.Falling.class)!=null&&b.buff(Chasm.Falling.class)!=null,"actual native fall actor per seat");
                for(int i=0;a.buff(Chasm.Falling.class)!=null||b.buff(Chasm.Falling.class)!=null;i++){
                    check(i<500,"landing actor scheduled");
                    Actor due=run.driver.due();
                    if(due instanceof Hero)submit(run,run.party.slotOf((Hero)due),Kind.WAIT,-1);
                    advance(run);
                }
                check(a.HP==hpA&&a.buff(Bleeding.class)==null&&b.HP<hpB&&b.buff(Bleeding.class)!=null,"native landing penalty, independent feather protection");
                check(a.buff(ElixirOfFeatherFall.FeatherBuff.class)!=null&&a.buff(ElixirOfFeatherFall.FeatherBuff.class).cooldown()<41,"native ten-turn feather fall cost");
                System.out.println("PASS actual WeakFloor to PitRoom, two votes, no stair bypass, both land; feather seat="+slot);
            }
        }
    }
}
