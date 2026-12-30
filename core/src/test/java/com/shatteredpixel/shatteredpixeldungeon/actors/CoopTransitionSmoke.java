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
            check(warning(run,slot,cell)&&!warning(run,1-slot,cell),"native collapse warning only in disclosed vision");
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
            try(CoopGeneratedRun run=CoopGeneratedRun.start(SEED,HeroClass.WARRIOR,HeroClass.MAGE)){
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

    /** Actual native generated Caves/Mine maps, real authority transitions.
     * Fixture grants the genuine pre-generated pick, supplies ore and removes
     * unported enemy actors. It does not pretend to implement their combat/UI. */
    public static final class MiningBranchSmoke {
        private static final class Fixture{
            final CoopGeneratedRun run;
            final Level main;
            final int mainCell,mineCell,depth,seat;
            Fixture(CoopGeneratedRun run,Level main,int mainCell,int mineCell,int depth,int seat){
                this.run=run;this.main=main;this.mainCell=mainCell;this.mineCell=mineCell;this.depth=depth;this.seat=seat;
            }
        }
        static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith smith(Level floor){
            for(Mob mob:floor.mobs)if(mob.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.class)
                return (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith)mob;
            return null;
        }
        static void removeMineFixtureEnemies(CoopGeneratedRun run){
            for(Mob mob:run.floor.mobs.toArray(new Mob[0])){
                if(mob.getClass().getSimpleName().equals("CrystalSpire")||mob.alignment==Char.Alignment.ENEMY)
                    mob.destroyWithoutRewards();
            }
            clearThreats(run);
            check(!com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.bossBeaten(),
                    "fixture cleanup did not credit boss");
        }
        static int dropMarker(Level floor,int avoid,int amount){
            for(int i=0;i<floor.length();i++)if(i!=avoid&&floor.insideMap(i)&&floor.passable[i]&&!floor.pit[i]
                    &&floor.traps.get(i)==null&&floor.heaps.get(i)==null&&floor.getTransition(i)==null&&Actor.findChar(i)==null){
                floor.drop(new Gold(amount),i);
                return i;
            }
            throw new AssertionError("marker cell");
        }
        static void marker(Level floor,int cell,int amount){
            check(floor.heaps.get(cell)!=null&&floor.heaps.get(cell).peek() instanceof Gold
                    &&floor.heaps.get(cell).peek().quantity()==amount,"exact floor retained marker");
        }
        static Fixture prepareMain(int seat,int quest)throws Exception{
            CoopGeneratedRun run=null;
            for(long seed=1;seed<=24&&run==null;seed++)for(int depth=12;depth<=14&&run==null;depth++){
                CoopGeneratedRun attempt=CoopGeneratedRun.startMiningDiagnostic(seed,HeroClass.WARRIOR,HeroClass.MAGE,depth);
                if(smith(attempt.floor)==null||com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.Type()!=quest){
                    attempt.close();continue;
                }
                run=attempt;
            }
            check(run!=null,"actual generated native quest type "+quest);
            Level main=run.floor;int depth=Dungeon.depth;
            clearThreats(run);
            LevelTransition entry=stair(main,LevelTransition.Type.BRANCH_EXIT);
            check(entry.destDepth==depth&&entry.destBranch==1,"native same-depth branch stair");
            place(run,entry);untilHero(run);
            vote(run,entry);
            check(run.party.votedTransition()==null,"unaccepted quest may not enter");
            run.party.inputs().invalidateWorldInput();
            // The actual NPC grant transaction/UI is separately gated. Use its
            // exact native planned physical objective, never an invented pick.
            Class<?> q=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.class;
            java.lang.reflect.Field given=q.getDeclaredField("given");given.setAccessible(true);
            Item pick=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.pickaxe;
            check(pick instanceof com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe&&pick.collect(run.party.heroes()[seat].belongings.backpack),"native planned pick custody");
            given.setBoolean(null,true);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.pickaxe=null;
            int markerCell=dropMarker(main,entry.cell(),439);
            return new Fixture(run,main,markerCell,-1,depth,seat);
        }
        static Fixture prepare(int seat,int quest)throws Exception{
            Fixture initial=prepareMain(seat,quest);
            CoopGeneratedRun run=initial.run;Level main=initial.main;
            int depth=initial.depth,markerCell=initial.mainCell;
            LevelTransition entry=stair(main,LevelTransition.Type.BRANCH_EXIT);
            Item pick=run.party.heroes()[seat].belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe.class);
            submit(run,seat,Kind.TRANSITION,entry.cell());
            check(run.party.votedTransition()==null,"one seat vote insufficient");
            run.party.inputs().setConnected(1-seat,false);
            check(run.party.votedTransition()==null,"disconnected partner cannot cross");
            run.party.inputs().setConnected(1-seat,true);
            run.party.inputs().invalidateWorldInput();
            submit(run,1-seat,Kind.TRANSITION,entry.cell());
            check(run.party.votedTransition()==null,"reconnect doesn't resurrect stale vote");
            submit(run,seat,Kind.TRANSITION,entry.cell());
            check(run.party.votedTransition()==entry,"both votes authorize real branch");
            Hero[] h=run.party.heroes();int id0=h[0].id(),id1=h[1].id();
            float time=Actor.absoluteTime()+run.driver.due().cooldown();
            CoopFloorDriver old=run.driver;
            check(old.advanceOne()==CoopFloorDriver.Result.TRANSITIONED,"native mine entry");
            check(Dungeon.depth==depth&&Dungeon.branch==1&&run.floor.getClass()==com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel.class&&run.floor!=main,"separate native same-depth mine");
            check(Actor.absoluteTime()==time&&Actor.findById(id0)==h[0]&&Actor.findById(id1)==h[1]
                    &&h[0].pos!=h[1].pos&&h[seat].belongings.contains(pick),"same heroes, time, physical pick retained");
            check(old.advanceOne()==CoopFloorDriver.Result.STOPPED,"old branch driver retired");
            marker(main,markerCell,439);
            removeMineFixtureEnemies(run);
            int mineCell=dropMarker(run.floor,-1,741);
            for(int i=0;i<2;i++)check(new com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold().quantity(i==seat?20:15).collect(h[i].belongings.backpack),"fixture physical ore on both heroes");
            return new Fixture(run,main,markerCell,mineCell,depth,seat);
        }
        static void settle(CoopGeneratedRun run,Level main,int mainCell,int mineCell,int depth,int seat){
            Hero[] h=run.party.heroes();
            Item pick=h[seat].belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe.class);
            check(pick!=null&&h[1-seat].belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe.class)==null,"one real pick owner");
            Level mine=run.floor;
            check(Dungeon.branch==1&&Dungeon.depth==depth&&mine.getClass()==com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel.class,
                    "active native mine identity");
            marker(mine,mineCell,741);
            LevelTransition exit=stair(mine,LevelTransition.Type.BRANCH_ENTRANCE);
            check(exit.destBranch==0&&exit.destDepth==depth,"native reciprocal stair");
            clearThreats(run);place(run,exit);untilHero(run);
            submit(run,seat,Kind.TRANSITION,exit.cell());
            check(run.party.votedTransition()==null,"exit likewise two votes");
            submit(run,1-seat,Kind.TRANSITION,exit.cell());
            check(run.party.votedTransition()==exit,"both voted actual exit");
            check(run.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED,"actual native return");
            check(Dungeon.branch==0&&Dungeon.depth==depth
                    &&(main==null||run.floor==main)&&run.floor!=mine&&smith(run.floor)!=null,
                    "return to original same-depth Caves");
            marker(run.floor,mainCell,439);marker(mine,mineCell,741);
            Class<?> q=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.class;
            check(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.completed()
                    &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.pickaxe==pick
                    &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.favor==1750,
                    "one exact pick returned and combined native adjusted reward");
            for(Hero hero:h){
                check(hero.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe.class)==null,"no duplicate pick");
                check(hero.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold.class)==null,"physical ore consumed once");
            }
            check(run.party.votedTransition()==null,"completed mine cannot reenter");
        }
        static com.watabou.utils.Bundle save(Fixture f){
            com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();
            b.put("room",f.run.checkpoint());b.put("depth",f.depth);b.put("seat",f.seat);
            b.put("main_marker",f.mainCell);b.put("mine_marker",f.mineCell);
            b.put("id0",f.run.party.heroes()[0].id());b.put("id1",f.run.party.heroes()[1].id());
            return b;
        }
        private static final class WireSeat implements AutoCloseable{
            final CoopNativeClient client;
            final java.util.HashMap<Long,Boolean> acknowledgements=new java.util.HashMap<>();
            WireSeat(int port,int slot,String token){client=new CoopNativeClient("127.0.0.1",port,"",slot,token);}
            com.badlogic.gdx.utils.JsonValue frame(){return client.latest();}
            void pump(){
                for(int i=0;i<256;i++){
                    com.badlogic.gdx.utils.JsonValue p=client.poll();
                    if(p==null)break;
                    String type=p.getString("type");
                    check(!"transport_error".equals(type),"actual TCP transport failure");
                    check(!"status".equals(type)||!"NATIVE_FAILURE".equals(p.getString("code","")),"authority native failure");
                    if("input_ack".equals(type))acknowledgements.put(p.getLong("sequence"),p.getBoolean("queued"));
                }
            }
            boolean ack(long seq){return Boolean.TRUE.equals(acknowledgements.get(seq));}
            @Override public void close(){client.close();}
        }
        static void waitWire(java.util.function.BooleanSupplier checkReady,WireSeat... clients)throws Exception{
            long until=System.nanoTime()+15_000_000_000L;
            while(System.nanoTime()<until){
                for(WireSeat seat:clients)seat.pump();
                if(checkReady.getAsBoolean())return;
                Thread.sleep(10);
            }
            throw new AssertionError("actual TCP branch state timeout");
        }
        static boolean stableWire(WireSeat a,WireSeat b){
            return a.client.ready()&&b.client.ready()&&!a.frame().getBoolean("paused")&&!b.frame().getBoolean("paused")
                    &&a.frame().getString("stream").equals(b.frame().getString("stream"))
                    &&a.frame().getLong("revision")==b.frame().getLong("revision")
                    &&a.frame().getLong("inputEpoch")==b.frame().getLong("inputEpoch");
        }
        static void wire(int seat,int quest,boolean entering)throws Exception{
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.atomic.AtomicReference<Throwable> error=new java.util.concurrent.atomic.AtomicReference<>();
            int[] proof=new int[4];
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-mine-wire-"),"0.3.2fix1",1006);
                    Fixture f=entering?prepareMain(seat,quest):prepare(seat,quest);
                    try(CoopGeneratedRun run=f.run){
                        LevelTransition t=stair(run.floor,entering?LevelTransition.Type.BRANCH_EXIT:LevelTransition.Type.BRANCH_ENTRANCE);
                        if(!entering)place(run,t);
                        untilHero(run);
                        run.party.inputs().invalidateWorldInput();
                        proof[0]=t.cell();proof[1]=f.depth;
                        Hero[] heroes=run.party.heroes();proof[2]=heroes[0].id();proof[3]=heroes[1].id();
                        Item pick=heroes[seat].belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe.class);
                        ready.countDown();server.serve(run);
                        check(Dungeon.branch==(entering?1:0)&&Dungeon.depth==f.depth&&run.party.heroes()[0]==heroes[0]
                                &&run.party.heroes()[1]==heroes[1],"actual authoritative TCP branch transition settled same party");
                        marker(f.main,f.mainCell,439);
                        if(entering)check(run.floor!=f.main&&run.floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel
                                &&heroes[seat].belongings.contains(pick),"native mine and exact pick carried");
                        else check(run.floor==f.main&&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.pickaxe==pick
                                &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.favor==1750,
                                "actual TCP return consumed ore and returned exact pick once");
                    }
                }catch(Throwable t){error.set(t);ready.countDown();server.close();}
            },"mining-native-authority");auth.start();
            try{
                check(ready.await(40,java.util.concurrent.TimeUnit.SECONDS),"real mine wire fixture ready");
                if(error.get()!=null)throw new AssertionError("real mine wire fixture",error.get());
                try(WireSeat a=new WireSeat(server.port(),0,t0);WireSeat b=new WireSeat(server.port(),1,t1)){
                    WireSeat first=seat==0?a:b,other=seat==0?b:a;
                    waitWire(()->stableWire(a,b),a,b);
                    int from=entering?0:1,to=1-from;
                    long generation=first.frame().getLong("floorGeneration");
                    String stream=first.frame().getString("stream");
                    check(a.frame().getInt("branch")==from&&b.frame().getInt("branch")==from,"real original branch wire snapshot");
                    long one=first.client.submit(Kind.TRANSITION,proof[0],0);
                    check(one>=0,"first actual TCP vote");
                    String voteField=seat==0?"firstTransitionVote":"secondTransitionVote";
                    waitWire(()->first.ack(one)&&first.frame().getInt(voteField)==proof[0],a,b);
                    check(a.frame().getInt("branch")==from&&b.frame().getInt("branch")==from,"one authenticated seat cannot cross branch");
                    long two=other.client.submit(Kind.TRANSITION,proof[0],0);
                    check(two>=0,"second actual TCP vote");
                    waitWire(()->other.ack(two)&&stableWire(a,b)&&a.frame().getInt("branch")==to&&b.frame().getInt("branch")==to,a,b);
                    check(a.frame().getInt("depth")==proof[1]&&b.frame().getInt("depth")==proof[1]
                            &&a.frame().getLong("floorGeneration")==generation+1
                            &&b.frame().getLong("floorGeneration")==generation+1
                            &&!a.frame().getString("stream").equals(stream),"same depth but actual new branch stream on both clients");
                    for(int i=0;i<2;i++){
                        int expected=proof[2+i];boolean observed=false;
                        for(com.badlogic.gdx.utils.JsonValue e:a.frame().get("entities"))if(e.getInt("slot",-1)==i&&e.getInt("id")==expected)observed=true;
                        check(observed,"actual preserved hero identity in branch frame");
                    }
                }
            }finally{server.close();auth.join(12000);}
            check(!auth.isAlive(),"native authority stopped");
            if(error.get()!=null)throw new AssertionError(error.get());
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];int seat=Integer.parseInt(args[1]),quest=Integer.parseInt(args[2]);
            if(mode.startsWith("wire-")){
                wire(seat,quest,mode.equals("wire-enter"));
                System.out.println("PASS actual TCP mining "+mode+" seat="+seat+" quest="+quest);
                return;
            }
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-coop-mine-"),"0.3.2fix1",1006);
            if(mode.startsWith("read")){
                com.watabou.utils.Bundle b;
                try(java.io.InputStream in=Files.newInputStream(Paths.get(args[3]))){b=com.watabou.utils.Bundle.read(in);}
                com.watabou.utils.Bundle room=b.getBundle("room");
                try{CoopGeneratedRun.restore(room);throw new AssertionError("normal restore exposed mining diagnostic");}
                catch(java.io.IOException expected){}
                try(CoopGeneratedRun run=CoopGeneratedRun.restoreMiningDiagnostic(room)){
                    check(run.party.miningDiagnostic()&&run.party.heroes()[0].id()==b.getInt("id0")&&run.party.heroes()[1].id()==b.getInt("id1"),
                            "diagnostic room identity after new JVM");
                    // Real restore retains input receipts and intentionally disconnects both seats.
                    check(run.party.inputs().paused(),"restored room waits for reconnect");
                    for(int i=0;i<2;i++)run.party.inputs().setConnected(i,true);
                    seq=Math.max(run.party.inputs().lastSequence(0),run.party.inputs().lastSequence(1));
                    if(mode.equals("read-active"))settle(run,null,b.getInt("main_marker"),b.getInt("mine_marker"),b.getInt("depth"),seat);
                    else {
                        check(Dungeon.depth==b.getInt("depth")&&Dungeon.branch==0
                                &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.completed(),"returned quest restore");
                        marker(run.floor,b.getInt("main_marker"),439);
                        check(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.favor==1750,"reward retained exactly");
                        com.watabou.utils.Bundle levels=run.checkpoint().getBundle("levels");
                        check(levels.contains(Integer.toString(Dungeon.depth))&&levels.contains(Integer.toString(1000+Dungeon.depth)),"retained same-depth branch survives restore");
                        java.lang.reflect.Field retained=CoopGeneratedRun.class.getDeclaredField("visitedFloors");retained.setAccessible(true);
                        java.util.Map<?,?> floors=(java.util.Map<?,?>)retained.get(run);
                        Level mine=(Level)floors.get(1000+Dungeon.depth);
                        check(floors.get(Dungeon.depth)==run.floor&&mine!=run.floor
                                &&mine.getClass()==com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel.class,"retained decoded mine distinct from current caves");
                        marker(mine,b.getInt("mine_marker"),741);
                    }
                }
            }else {
                Fixture f=prepare(seat,quest);
                try(CoopGeneratedRun run=f.run){
                    if(!mode.equals("write-active"))settle(run,f.main,f.mainCell,f.mineCell,f.depth,seat);
                    if(mode.startsWith("write"))try(java.io.OutputStream out=Files.newOutputStream(Paths.get(args[3]))){
                        check(com.watabou.utils.Bundle.write(save(f),out),"serialized real room");
                    }
                }
            }
            System.out.println("PASS mining branch "+mode+" seat="+seat+" quest="+quest);
        }
    }
}
