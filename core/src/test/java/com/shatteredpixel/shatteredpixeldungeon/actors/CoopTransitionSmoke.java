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
import com.shatteredpixel.shatteredpixeldungeon.items.potions.*;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MailArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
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
     * Fixture uses the genuine native NPC authority action, supplies ore and removes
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
        static CoopGeneratedRun findMineQuest(int quest)throws Exception{
            return findMineQuest(quest,false);
        }
        static CoopGeneratedRun findMineQuest(int quest,boolean privateVision)throws Exception{
            CoopGeneratedRun run=null;
            for(long seed=1;seed<=24&&run==null;seed++)for(int depth=12;depth<=14&&run==null;depth++){
                CoopGeneratedRun attempt=CoopGeneratedRun.startMiningDiagnostic(seed,HeroClass.WARRIOR,HeroClass.MAGE,depth,privateVision);
                if(smith(attempt.floor)==null||com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.Type()!=quest){
                    attempt.close();continue;
                }
                run=attempt;
            }
            check(run!=null,"actual generated native quest type "+quest);
            return run;
        }
        static void untilSeat(CoopGeneratedRun run,int seat){
            for(int i=0;i<500;i++){
                Actor due=run.driver.due();
                if(due==run.party.heroes()[seat])return;
                if(due instanceof Hero)submit(run,run.party.slotOf((Hero)due),Kind.WAIT,-1);
                advance(run);
            }
            throw new AssertionError("actual requested hero opportunity");
        }
        static void placeMineStair(CoopGeneratedRun run,LevelTransition stair){
            Hero[] h=run.party.heroes();
            h[0].pos=stair.cell();
            if(h[1].pos==stair.cell()||!run.floor.adjacent(stair.cell(),h[1].pos)
                    ||!run.floor.passable[h[1].pos]||run.floor.pit[h[1].pos]||run.floor.traps.get(h[1].pos)!=null)
                h[1].pos=adjacent(run.floor,stair.cell());
            run.party.refreshVision();
        }
        static void placeSmith(CoopGeneratedRun run,int seat){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith smith=smith(run.floor);
            Hero h=run.party.heroes()[seat];
            h.pos=adjacent(run.floor,smith.pos);
            check(run.floor.heaps.get(h.pos)==null||run.floor.heaps.get(h.pos).type==Heap.Type.HEAP,
                    "actual safe fixture smith approach");
            run.party.refreshVision();
        }
        static Fixture prepareMain(int seat,int quest)throws Exception{
            return prepareMain(seat,quest,false);
        }
        static Fixture prepareMain(int seat,int quest,boolean privateVision)throws Exception{
            CoopGeneratedRun run=findMineQuest(quest,privateVision);
            Level main=run.floor;int depth=Dungeon.depth;
            clearThreats(run);
            LevelTransition entry=stair(main,LevelTransition.Type.BRANCH_EXIT);
            check(entry.destDepth==depth&&entry.destBranch==1,"native same-depth branch stair");
            place(run,entry);untilHero(run);
            vote(run,entry);
            check(run.party.votedTransition()==null,"unaccepted quest may not enter");
            run.party.inputs().invalidateWorldInput();
            // Genuine native Blacksmith authority action, no reflection or
            // manual item grant. Both fixture seats have actual NPC custody.
            Item pick=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.pickaxe;
            placeSmith(run,seat);untilSeat(run,seat);
            int id=smith(main).id();
            check(run.party.canUtility(run.party.heroes()[seat],Kind.INTERACT_BOSS,id,0),"owner actual smith authority acceptance");
            submit(run,seat,Kind.INTERACT_BOSS,id);
            advance(run);
            check(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.given()
                    &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.pickaxe==null
                    &&run.party.heroes()[seat].belongings.contains(pick),"actual NPC issued exact native planned pick");
            placeMineStair(run,entry);untilHero(run);
            int markerCell=dropMarker(main,entry.cell(),439);
            return new Fixture(run,main,markerCell,-1,depth,seat);
        }
        static Fixture prepare(int seat,int quest)throws Exception{
            return prepare(seat,quest,false);
        }
        static Fixture prepare(int seat,int quest,boolean privateVision)throws Exception{
            Fixture initial=prepareMain(seat,quest,privateVision);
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

    /** Exact owner native Blacksmith acceptance and full-backpack fallback. */
    public static final class MiningNpcSmoke {
        static Hero hero(CoopGeneratedRun r,int seat){return r.party.heroes()[seat];}
        static void talent(Hero h,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent t,int rank){
            java.util.LinkedHashMap<com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent,Integer> row=new java.util.LinkedHashMap<>();
            row.put(t,rank);h.talents.add(row);
            check(h.pointsInTalent(t)==rank,"actual fixture talent");
        }
        static int groundUnits(Heap heap,Item except){
            if(heap==null)return 0;
            int n=0;for(Item i:heap.items)if(i!=except)n+=i.quantity();return n;
        }
        static java.util.Map<Class<?>,Integer> physicalDrops(Heap heap,Item except){
            java.util.Map<Class<?>,Integer> result=new java.util.HashMap<>();
            if(heap!=null)for(Item i:heap.items)if(i!=except)
                result.put(i.getClass(),result.getOrDefault(i.getClass(),0)+i.quantity());
            return result;
        }
        static java.util.Map<Class<?>,Integer> expectedNativeDrops(int rank){
            // Native Gold can have a quantity >1 and mid value can double an
            // actual stack. Test two genuine generator rolls on an isolated RNG
            // preview, not the erroneous assumption of two unit counts.
            return com.watabou.utils.Random.previewCoopBase(()->{
                java.util.Map<Class<?>,Integer> result=new java.util.HashMap<>();
                for(int n=0;n<(rank==0?0:2);n++){
                    Item item=rank==2?com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfWealth.genMidValueConsumable()
                            :com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfWealth.genLowValueConsumable();
                    if(!com.shatteredpixel.shatteredpixeldungeon.Challenges.isItemBlocked(item))
                        result.put(item.getClass(),result.getOrDefault(item.getClass(),0)+item.quantity());
                }
                return result;
            });
        }
        static void fullBag(Hero h){
            for(int i=0;i<100;i++)if(!new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger().collect(h.belongings.backpack))return;
            throw new AssertionError("native backpack capacity not reached");
        }
        static int chooseSmithCell(CoopGeneratedRun r,int seat){
            MiningBranchSmoke.placeSmith(r,seat);
            Hero h=hero(r,seat);
            // Rank reward tests inspect the exact newly dropped physical heap.
            if(r.floor.heaps.get(h.pos)!=null){
                Mob smith=MiningBranchSmoke.smith(r.floor);
                for(int i=0;i<r.floor.length();i++)if(r.floor.adjacent(smith.pos,i)&&r.floor.insideMap(i)&&r.floor.passable[i]
                        &&!r.floor.pit[i]&&r.floor.traps.get(i)==null&&r.floor.heaps.get(i)==null&&Actor.findChar(i)==null){
                    h.pos=i;r.party.refreshVision();break;
                }
            }
            check(r.floor.heaps.get(h.pos)==null,"empty smith fixture entry");
            return h.pos;
        }
        static Item accept(CoopGeneratedRun r,int seat,int rank,boolean full){
            Hero h=hero(r,seat),peer=hero(r,1-seat);
            clearThreats(r);
            talent(h,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.AUTO_PICK,rank);
            talent(h,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.DUNGEON_HERO,rank);
            // A primary/peer skill must never supply the acting hero's rank.
            talent(peer,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.AUTO_PICK,2-rank);
            talent(peer,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.DUNGEON_HERO,2-rank);
            Item pick=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.pickaxe;
            Mob smith=MiningBranchSmoke.smith(r.floor);
            // The real target cannot be activated before approaching.
            for(int i=0;i<r.floor.length();i++)if(r.floor.insideMap(i)&&r.floor.passable[i]&&!r.floor.pit[i]
                    &&r.floor.traps.get(i)==null&&!r.floor.adjacent(smith.pos,i)&&i!=smith.pos&&Actor.findChar(i)==null){
                h.pos=i;break;
            }
            r.party.refreshVision();
            MiningBranchSmoke.untilSeat(r,seat);
            check(!r.party.canUtility(h,Kind.INTERACT_BOSS,smith.id(),0),"distant quest authority rejects");
            long count=h.actionSpendCount();float time=Actor.absoluteTime();
            submit(r,seat,Kind.INTERACT_BOSS,smith.id());
            check(r.driver.advanceOne()==CoopFloorDriver.Result.INVALID_ACTION&&h.actionSpendCount()==count&&Actor.absoluteTime()==time
                    &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.pickaxe==pick,
                    "distant NPC action consumes no time or quest grant");
            int cell=chooseSmithCell(r,seat);
            if(full)fullBag(h);
            MiningBranchSmoke.untilSeat(r,seat);
            float due=h.cooldown();
            check(r.party.canUtility(h,Kind.INTERACT_BOSS,smith.id(),0),"real adjacent native NPC authorized");
            java.util.Map<Class<?>,Integer> expected=expectedNativeDrops(rank);
            submit(r,seat,Kind.INTERACT_BOSS,smith.id());advance(r);
            check(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.given()
                    &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.pickaxe==null
                    &&!peer.belongings.contains(pick),"quest accepted once for actual seat");
            float cost=full?0f:pick.pickupDelay(h);
            check(Math.abs(h.cooldown()-cost)<.001f,"native owner pickup cooldown "+h.cooldown()+" expected "+cost+" starting "+due);
            Heap dropped=r.floor.heaps.get(cell);
            if(full)check(!h.belongings.contains(pick)&&dropped!=null&&dropped.items.contains(pick),"full bag dropped exact native pick");
            else check(h.belongings.contains(pick),"exact native pick delivered to acting inventory");
            check(physicalDrops(dropped,pick).equals(expected),"real owner exact two native DUNGEON_HERO generator rewards: "
                    +physicalDrops(dropped,pick)+" expected "+expected);
            check((smith.buff(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.SuckerPunchTracker.class)!=null)==(rank>0),
                    "native same NPC reward tracker");
            // Another player's explicit exact NPC interaction may not issue or
            // reroll a second physical pick or duplicate the two drops.
            h.pos=adjacent(r.floor,cell);
            peer.pos=cell;r.party.refreshVision();MiningBranchSmoke.untilSeat(r,1-seat);
            int before=groundUnits(r.floor.heaps.get(cell),pick);
            long spends=peer.actionSpendCount();
            submit(r,1-seat,Kind.INTERACT_BOSS,smith.id());
            check(r.driver.advanceOne()==CoopFloorDriver.Result.INVALID_ACTION&&peer.actionSpendCount()==spends
                    &&groundUnits(r.floor.heaps.get(cell),pick)==before&&!peer.belongings.contains(pick),"second actual NPC request rejected untouched");
            return pick;
        }
        static void pickupDropped(CoopGeneratedRun r,int seat,Item pick){
            Hero h=hero(r,seat);
            check(r.floor.heaps.get(h.pos)!=null&&r.floor.heaps.get(h.pos).items.contains(pick),"actual native dropped pick at receiving hero");
            MiningBranchSmoke.untilSeat(r,seat);
            r.driver.journal().snapshot(seat);
            int handle=r.party.itemAccess().groundHandle(pick,h.pos);
            check(handle>0&&r.party.canUtility(h,Kind.PICKUP_ITEM,handle,0),"actual visible authorized native pick handle");
            submit(r,seat,Kind.PICKUP_ITEM,handle);advance(r);
            check(h.belongings.contains(pick)&&!hero(r,1-seat).belongings.contains(pick)
                    &&(r.floor.heaps.get(h.pos)==null||!r.floor.heaps.get(h.pos).items.contains(pick)),"same physical pick transferred once");
        }
        static void transferDrop(CoopGeneratedRun r,int seat,Item pick){
            Hero owner=hero(r,seat),other=hero(r,1-seat);
            MiningBranchSmoke.untilSeat(r,seat);
            r.driver.journal().snapshot(seat);
            int handle=r.party.itemAccess().inventoryHandle(pick,owner,seat),cell=owner.pos;
            check(handle>0&&r.party.canUtility(owner,Kind.DROP_ITEM,handle,1)
                    &&!r.party.canUtility(other,Kind.DROP_ITEM,handle,1),"private exact drop capability only actual owner");
            check(r.party.inputs().submit(seat,++seq,r.party.inputs().epoch(),Kind.DROP_ITEM,handle,1),"actual pick drop");
            advance(r);
            check(!owner.belongings.contains(pick)&&r.floor.heaps.get(cell)!=null&&r.floor.heaps.get(cell).items.contains(pick),
                    "exact held physical pick now native heap");
            check(!r.party.canUtility(owner,Kind.DROP_ITEM,handle,1),"stale private drop handle invalid");
            owner.pos=adjacent(r.floor,cell);other.pos=cell;r.party.refreshVision();
            pickupDropped(r,1-seat,pick);
        }
        static void wire(int seat,int quest)throws Exception{
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.atomic.AtomicReference<Throwable> failure=new java.util.concurrent.atomic.AtomicReference<>();
            int[] id={0};Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-mine-npc-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=MiningBranchSmoke.findMineQuest(quest)){
                        clearThreats(r);int cell=chooseSmithCell(r,seat);
                        Hero h=hero(r,seat),other=hero(r,1-seat);
                        talent(h,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.DUNGEON_HERO,2);
                        Item pick=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.pickaxe;
                        MiningBranchSmoke.untilSeat(r,seat);
                        java.util.Map<Class<?>,Integer> expected=expectedNativeDrops(2);
                        id[0]=MiningBranchSmoke.smith(r.floor).id();ready.countDown();
                        server.serve(r);
                        check(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.given()
                                &&h.belongings.contains(pick)&&!other.belongings.contains(pick)
                                &&physicalDrops(r.floor.heaps.get(cell),pick).equals(expected),"actual TCP owner exact grant and two native generator rewards");
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"mining-npc-authority");auth.start();
            try{
                check(ready.await(40,java.util.concurrent.TimeUnit.SECONDS),"actual NPC TCP ready");
                if(failure.get()!=null)throw new AssertionError(failure.get());
                try(MiningBranchSmoke.WireSeat a=new MiningBranchSmoke.WireSeat(server.port(),0,t0);
                    MiningBranchSmoke.WireSeat b=new MiningBranchSmoke.WireSeat(server.port(),1,t1)){
                    MiningBranchSmoke.WireSeat me=seat==0?a:b,peer=seat==0?b:a;
                    MiningBranchSmoke.waitWire(()->MiningBranchSmoke.stableWire(a,b),a,b);
                    // If the partner is the currently due hero, wait only for
                    // its genuine scheduled opportunity, not a global clock.
                    if(me.frame().getInt("dueSlot")!=seat){
                        long step=peer.client.submit(Kind.WAIT,-1,0);check(step>=0,"peer genuine wait");
                        MiningBranchSmoke.waitWire(()->peer.ack(step)&&MiningBranchSmoke.stableWire(a,b)&&me.frame().getInt("dueSlot")==seat,a,b);
                    }
                    int before=me.frame().get("inventory").size,foreign=peer.frame().get("inventory").size;
                    long request=me.client.submit(Kind.INTERACT_BOSS,id[0],0);
                    check(request>=0,"actual owner sends native NPC accept");
                    MiningBranchSmoke.waitWire(()->me.ack(request)&&MiningBranchSmoke.stableWire(a,b)
                            &&me.frame().get("inventory").size==before+1,a,b);
                    boolean pick=false;for(com.badlogic.gdx.utils.JsonValue item:me.frame().get("inventory"))
                        if("Pickaxe".equals(item.getString("knownType","")))pick=true;
                    check(pick&&peer.frame().get("inventory").size==foreign,"actual private owner inventory only");
                }
            }finally{server.close();auth.join(12000);}
            check(!auth.isAlive(),"native NPC authority stopped");
            if(failure.get()!=null)throw new AssertionError(failure.get());
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];int seat=Integer.parseInt(args[1]),quest=Integer.parseInt(args[2]),rank=Integer.parseInt(args[3]);
            if(mode.equals("wire")){wire(seat,quest);System.out.println("PASS actual TCP blacksmith owner="+seat+" quest="+quest);return;}
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-mine-npc-"),"0.3.2fix1",1006);
            if(mode.equals("read-full")){
                com.watabou.utils.Bundle b;
                try(java.io.InputStream in=Files.newInputStream(Paths.get(args[4]))){b=com.watabou.utils.Bundle.read(in);}
                try(CoopGeneratedRun r=CoopGeneratedRun.restoreMiningDiagnostic(b.getBundle("room"))){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero h=hero(r,1-seat);
                    check(h.pos==b.getInt("cell")&&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.given(),"restored accepted quest and exact drop cell");
                    Item pick=null;
                    for(Item i:r.floor.heaps.get(h.pos).items)if(i instanceof com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe)pick=i;
                    check(pick!=null,"physical pick still on native restored heap");
                    pickupDropped(r,1-seat,pick);
                }
            }else try(CoopGeneratedRun r=MiningBranchSmoke.findMineQuest(quest)){
                boolean full=mode.contains("full");
                Item pick=accept(r,seat,rank,full);
                if(mode.equals("write-full")){
                    com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();b.put("room",r.checkpoint());b.put("cell",hero(r,1-seat).pos);
                    try(java.io.OutputStream out=Files.newOutputStream(Paths.get(args[4]))){check(com.watabou.utils.Bundle.write(b,out),"actual full fallback checkpoint");}
                }else if(full)pickupDropped(r,1-seat,pick);
                else if(mode.equals("drop"))transferDrop(r,seat,pick);
            }
            System.out.println("PASS native Blacksmith "+mode+" seat="+seat+" quest="+quest+" rank="+rank);
        }
    }

    /** Native generated mine terrain, explicit physical pick owner only. */
    public static final class MiningTerrainSmoke {
        static final class MiningCell {
            final int cell,at,terrain;
            MiningCell(int cell,int at,int terrain){this.cell=cell;this.at=at;this.terrain=terrain;}
        }
        static Hero hero(CoopGeneratedRun r,int seat){return r.party.heroes()[seat];}
        static com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold ore(Hero h){
            return h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold.class);
        }
        static int held(Hero h){return ore(h)==null?0:ore(h).quantity();}
        static void resetOre(CoopGeneratedRun r){
            for(Hero h:r.party.heroes())for(com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold item:
                    h.belongings.getAllItems(com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold.class))
                item.detachAll(h.belongings.backpack);
        }
        static MiningCell target(CoopGeneratedRun r,int seat,int terrain,boolean cascade){
            Level f=r.floor;Hero h=hero(r,seat),peer=hero(r,1-seat);
            for(int cell=0;cell<f.length();cell++){
                if(f.map[cell]!=terrain||!f.insideMap(cell)||f.heaps.get(cell)!=null||f.traps.get(cell)!=null
                        ||f.getTransition(cell)!=null||Actor.findChar(cell)!=null)continue;
                boolean nextCrystal=false;
                for(int i:PathFinder.NEIGHBOURS8)if(f.map[cell+i]==Terrain.MINE_CRYSTAL)nextCrystal=true;
                if(cascade&&!nextCrystal)continue;
                for(int i:PathFinder.NEIGHBOURS8){
                    int at=cell+i;
                    if(!f.insideMap(at)||!f.passable[at]||f.pit[at]||f.heaps.get(at)!=null||f.traps.get(at)!=null
                            ||f.getTransition(at)!=null||at==peer.pos)continue;
                    h.pos=at;r.party.refreshVision();
                    if(r.party.canUtility(h,Kind.MINE_TERRAIN,cell,terrain))return new MiningCell(cell,at,terrain);
                }
            }
            throw new AssertionError("actual generated visible mining terrain "+terrain+" cascade "+cascade);
        }
        static void untilSeat(CoopGeneratedRun r,int seat){
            for(int i=0;i<500;i++){
                Actor due=r.driver.due();
                if(due instanceof Hero){
                    int slot=r.party.slotOf((Hero)due);
                    if(r.driver.recovery(slot)==null){
                        if(slot==seat)return;
                        submit(r,slot,Kind.WAIT,-1);
                    }
                }
                advance(r);
            }
            throw new AssertionError("actual mining decision opportunity");
        }
        static void send(CoopGeneratedRun r,int seat,int cell,int terrain){
            check(r.party.inputs().submit(seat,++seq,r.party.inputs().epoch(),Kind.MINE_TERRAIN,cell,terrain),
                    "explicit terrain action submitted");
        }
        static void invalid(CoopGeneratedRun r,int seat,int target,int terrain){
            untilSeat(r,seat);
            Hero h=hero(r,seat);long count=h.actionSpendCount();float time=Actor.absoluteTime();
            send(r,seat,target,terrain);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.INVALID_ACTION&&h.actionSpendCount()==count
                    &&Actor.absoluteTime()==time,"rejected mining does not advance clock");
        }
        static void nativeMine(CoopGeneratedRun r,int seat,MiningCell cell,float expected){
            Hero h=hero(r,seat),other=hero(r,1-seat);
            check(h.pos==cell.at&&r.floor.map[cell.cell]==cell.terrain,"actual original mine target");
            untilSeat(r,seat);
            check(r.party.canUtility(h,Kind.MINE_TERRAIN,cell.cell,cell.terrain),"actual owner authority");
            int otherPos=other.pos;float otherTime=other.cooldown();float due=h.cooldown();
            int otherOre=held(other);int hHunger=h.buff(Hunger.class).hunger(),otherHunger=other.buff(Hunger.class).hunger();
            int[] old=r.floor.map.clone();
            int from=h.pos;send(r,seat,cell.cell,cell.terrain);advance(r);
            int dest=cell.terrain==Terrain.MINE_CRYSTAL?Terrain.EMPTY:Terrain.EMPTY_DECO;
            check(r.floor.map[cell.cell]==dest&&r.floor.passable[cell.cell]&&!r.floor.solid[cell.cell],"native terrain and flags expected="+dest+" actual="+r.floor.map[cell.cell]+" kind="+r.driver.journal().snapshot(seat).event.kind);
            for(int i:PathFinder.NEIGHBOURS9)check(r.floor.discoverable[cell.cell+i],"native changed neighbourhood discoverable");
            int count=0;
            for(int i:PathFinder.NEIGHBOURS8){
                if(old[cell.cell+i]==Terrain.MINE_CRYSTAL){
                    count++;
                    check(r.floor.map[cell.cell+i]==(cell.terrain==Terrain.WALL_DECO?Terrain.MINE_CRYSTAL:Terrain.EMPTY),
                            "native immediate crystal cascade except ore");
                }else check(r.floor.map[cell.cell+i]==old[cell.cell+i],"no unrelated terrain changed");
            }
            check(other.pos==otherPos&&h.pos==from&&held(other)==otherOre&&other.buff(Hunger.class).hunger()==otherHunger,
                    "peer position, ore and hunger unchanged by actual owner action");
            check(h.buff(Hunger.class).hunger()==hHunger+(cell.terrain==Terrain.WALL?3:0),
                    "native extra hunger only for ordinary wall "+hHunger+"=>"+h.buff(Hunger.class).hunger());
            check(Math.abs(h.cooldown()-expected)<.001f&&Math.abs(other.cooldown()-(otherTime-due))<.001f,
                    "native exact owner and separate peer scheduled time "+h.cooldown()+" expected "+expected);
            check((r.driver.recovery(seat)!=null)==(expected>0),"native recovery only while real time remains");
            CoopWorldJournal.Event event=r.driver.journal().snapshot(seat,false).event;
            check(event.kind==Kind.MINE_TERRAIN&&event.actorId==h.id()&&event.targetCell==cell.cell&&event.targetId==-1,
                    "native action journal uses visible target cell, never actor ID alias");
        }
        static void transfer(CoopGeneratedRun r,int seat,int amount){
            Hero owner=hero(r,seat),peer=hero(r,1-seat);
            untilSeat(r,seat);r.driver.journal().snapshot(seat);
            Item ore=ore(owner);int handle=r.party.itemAccess().inventoryHandle(ore,owner,seat),cell=owner.pos;
            check(ore!=null&&handle>0&&r.party.canUtility(owner,Kind.DROP_ITEM,handle,amount)
                    &&!r.party.canUtility(peer,Kind.DROP_ITEM,handle,amount),"authentic private ore inventory capability");
            int before=held(owner),foreign=held(peer);
            check(r.party.inputs().submit(seat,++seq,r.party.inputs().epoch(),Kind.DROP_ITEM,handle,amount),"drop native ore");
            advance(r);
            check(held(owner)==before-amount&&r.floor.heaps.get(cell)!=null,"exact physical ore removed into heap");
            owner.pos=adjacent(r.floor,cell);peer.pos=cell;r.party.refreshVision();
            untilSeat(r,1-seat);r.driver.journal().snapshot(1-seat);
            Item ground=r.floor.heaps.get(cell).peek();int gh=r.party.itemAccess().groundHandle(ground,cell);
            check(ground.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold.class
                    &&ground.quantity()==amount&&gh>0&&r.party.canUtility(peer,Kind.PICKUP_ITEM,gh,0),"native ore physical ground capability");
            submit(r,1-seat,Kind.PICKUP_ITEM,gh);advance(r);
            check(held(peer)==foreign+amount&&!r.party.canUtility(peer,Kind.PICKUP_ITEM,gh,0),"exact transfer once by opposite seat");
        }
        static void direct(int seat,int quest,String mode,int rank,int speed,String file)throws Exception{
            MiningBranchSmoke.Fixture f=MiningBranchSmoke.prepare(seat,quest,mode.equals("privacy"));
            try(CoopGeneratedRun r=f.run){
                Hero h=hero(r,seat),peer=hero(r,1-seat);
                resetOre(r);
                MiningNpcSmoke.talent(h,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.AUTO_PICK,rank);
                MiningNpcSmoke.talent(peer,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.AUTO_PICK,2-rank);
                if(speed<0)com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(h,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow.class,80f);
                if(speed>0)com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(h,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Speed.class,80f);
                float scale=speed<0?2f:speed>0?.5f:1f;
                boolean full=mode.equals("full")||mode.equals("write-full");
                if(full)MiningNpcSmoke.fullBag(h);
                MiningCell oreCell=target(r,seat,Terrain.WALL_DECO,mode.equals("gold-crystal"));
                if(mode.equals("invalid")){
                    // First demonstrate malformed terrain rejection at the
                    // protocol boundary, then wrong-owner/terrain/remote checks
                    // at an actual scheduled native actor opportunity.
                    check(!r.party.inputs().submit(seat,++seq,r.party.inputs().epoch(),Kind.MINE_TERRAIN,oreCell.cell,Terrain.EMPTY),
                            "non-mining expected terrain rejected");
                    invalid(r,seat,oreCell.cell,Terrain.WALL);
                    untilSeat(r,seat);
                    long spent=h.actionSpendCount();float time=Actor.absoluteTime();
                    submit(r,seat,Kind.CELL,oreCell.cell);
                    check(r.driver.advanceOne()==CoopFloorDriver.Result.INVALID_ACTION&&h.actionSpendCount()==spent
                            &&Actor.absoluteTime()==time&&r.floor.map[oreCell.cell]==Terrain.WALL_DECO,
                            "generic CELL is never mining");
                    invalid(r,1-seat,oreCell.cell,Terrain.WALL_DECO);
                    check(!r.party.canUtility(h,Kind.MINE_TERRAIN,h.pos,Terrain.WALL_DECO),"standing cell cannot mine");
                    check(!r.party.inputs().submit(seat,++seq,r.party.inputs().epoch(),Kind.MINE_TERRAIN,-1,Terrain.WALL_DECO),"negative cell rejected");
                }
                if(mode.equals("privacy")){
                    check(r.party.privateVision(),"actual private-vision mining diagnostic");
                    for(int pos=0;pos<r.floor.length();pos++){
                        if(!r.floor.insideMap(pos)||!r.floor.passable[pos]||r.floor.pit[pos]
                                ||r.floor.traps.get(pos)!=null||Actor.findChar(pos)!=null)continue;
                        peer.pos=pos;r.party.refreshVision();
                        if(!peer.fieldOfView[oreCell.cell]&&!peer.fieldOfView[h.pos])break;
                    }
                    check(!peer.fieldOfView[oreCell.cell]&&!peer.fieldOfView[h.pos],"actual ore hidden from peer");
                    int exposedBefore=r.driver.journal().snapshot(1-seat).terrain()[oreCell.cell];
                    nativeMine(r,seat,oreCell,scale*(1f-rank*.5f));
                    CoopWorldJournal.Frame other=r.driver.journal().snapshot(1-seat,false);
                    check(held(h)==1&&held(peer)==0&&other.terrain()[oreCell.cell]==exposedBefore&&other.event.kind==null
                            &&other.event.targetCell==-1&&other.event.actorId==0&&other.event.inputSequence==-1,
                            "hidden original ore action disclosed neither terrain update, actor, target nor foreign capability");
                    return;
                }
                // Test uses actual generated gold wall, exact native pickup delay
                // or one-turn full backpack fallback. AUTO_PICK rank discounts
                // the ore action itself, including original zero-time rank2.
                h.pos=oreCell.at;r.party.refreshVision();
                nativeMine(r,seat,oreCell,full?scale:scale*(1f-rank*.5f));
                check(held(h)==(full?0:1),"native ore only collected into actual pick owner's backpack");
                check(held(peer)==0,"no primary hero alias");
                if(full){
                    Heap heap=r.floor.heaps.get(h.pos);
                    check(heap!=null&&heap.peek().getClass()==com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold.class
                            &&heap.peek().quantity()==1,"native full bag fallback creates exactly one physical ore");
                    if(mode.equals("write-full")){
                        com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();
                        b.put("room",r.checkpoint());b.put("cell",h.pos);b.put("ore_wall",oreCell.cell);
                        try(java.io.OutputStream out=Files.newOutputStream(Paths.get(file))){
                            check(com.watabou.utils.Bundle.write(b,out),"real mine ore fallback checkpoint");
                        }
                    }else{
                        Item ground=heap.peek();h.pos=adjacent(r.floor,h.pos);peer.pos=heap.pos;r.party.refreshVision();
                        untilSeat(r,1-seat);r.driver.journal().snapshot(1-seat);
                        int gh=r.party.itemAccess().groundHandle(ground,peer.pos);
                        check(gh>0,"actual ground ore handle");
                        submit(r,1-seat,Kind.PICKUP_ITEM,gh);advance(r);
                        check(held(peer)==1&&held(h)==0,"other seat can take full backpack's real ore");
                    }
                    return;
                }
                if(mode.equals("ore")||mode.equals("gold-crystal"))return;
                if(mode.equals("transfer")){
                    MiningCell second=target(r,seat,Terrain.WALL_DECO,false);
                    nativeMine(r,seat,second,scale*(1f-rank*.5f));
                    check(held(h)==2,"two actual generated ore walls");
                    transfer(r,seat,1);check(held(h)==1&&held(peer)==1,"native stack partial transfer");
                    return;
                }
                MiningCell ordinary=target(r,seat,Terrain.WALL,false);
                nativeMine(r,seat,ordinary,scale);
                MiningCell obstacle=target(r,seat,quest==1?Terrain.MINE_CRYSTAL:Terrain.MINE_BOULDER,quest==1);
                nativeMine(r,seat,obstacle,scale);
                if(mode.equals("write")){
                    com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();
                    b.put("room",r.checkpoint());b.put("ore_wall",oreCell.cell);b.put("ordinary_wall",ordinary.cell);
                    b.put("obstacle",obstacle.cell);b.put("expected",quest==1?Terrain.EMPTY:Terrain.EMPTY_DECO);
                    try(java.io.OutputStream out=Files.newOutputStream(Paths.get(file))){
                        check(com.watabou.utils.Bundle.write(b,out),"native mined terrain checkpoint");
                    }
                }
            }
        }
        static void read(int seat,int quest,boolean full,String file)throws Exception{
            com.watabou.utils.Bundle b;
            try(java.io.InputStream in=Files.newInputStream(Paths.get(file))){b=com.watabou.utils.Bundle.read(in);}
            try(CoopGeneratedRun r=CoopGeneratedRun.restoreMiningDiagnostic(b.getBundle("room"))){
                check(Dungeon.branch==1&&r.floor.map[b.getInt("ore_wall")]==Terrain.EMPTY_DECO,"native ore wall stable after fresh JVM");
                check(r.party.inputs().paused(),"native saved room disconnected");
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                Hero h=hero(r,seat),peer=hero(r,1-seat);
                if(full){
                    int cell=b.getInt("cell");Heap heap=r.floor.heaps.get(cell);
                    check(heap!=null&&held(h)==0&&held(peer)==0&&heap.peek() instanceof com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold,
                            "exact physical fallback ore retained");
                    h.pos=adjacent(r.floor,cell);peer.pos=cell;r.party.refreshVision();
                    untilSeat(r,1-seat);r.driver.journal().snapshot(1-seat);
                    int gh=r.party.itemAccess().groundHandle(heap.peek(),cell);
                    submit(r,1-seat,Kind.PICKUP_ITEM,gh);advance(r);
                    check(held(peer)==1&&!r.party.canUtility(peer,Kind.PICKUP_ITEM,gh,0),"fresh JVM ore pickup once");
                }else{
                    check(held(h)==1&&held(peer)==0&&r.floor.map[b.getInt("ordinary_wall")]==Terrain.EMPTY_DECO
                            &&r.floor.map[b.getInt("obstacle")]==b.getInt("expected"),"physical ore owner and exact terrain stable");
                    MiningCell next=target(r,seat,Terrain.WALL_DECO,false);
                    nativeMine(r,seat,next,1f-h.pointsInTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.AUTO_PICK)*.5f);
                    check(held(h)==2,"next actual ore wall after restart");
                    transfer(r,seat,1);
                }
            }
        }
        static long oreWire(com.badlogic.gdx.utils.JsonValue frame){
            long amount=0;
            for(com.badlogic.gdx.utils.JsonValue item:frame.get("inventory"))
                if("DarkGold".equals(item.getString("knownType","")))amount+=item.getInt("quantity");
            return amount;
        }
        static void wire(int seat,int quest)throws Exception{
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.atomic.AtomicReference<Throwable> failure=new java.util.concurrent.atomic.AtomicReference<>();
            int[] proof=new int[3];
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-mine-terrain-wire-"),"0.3.2fix1",1006);
                    MiningBranchSmoke.Fixture f=MiningBranchSmoke.prepare(seat,quest);
                    try(CoopGeneratedRun r=f.run){
                        resetOre(r);Hero h=hero(r,seat),peer=hero(r,1-seat);
                        MiningNpcSmoke.talent(h,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.AUTO_PICK,1);
                        MiningNpcSmoke.talent(peer,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.AUTO_PICK,2);
                        MiningCell cell=target(r,seat,Terrain.WALL_DECO,false);
                        // Actual first actor action should be mining, not a
                        // wall movement or a fabricated event.
                        untilSeat(r,seat);r.party.inputs().invalidateWorldInput();
                        proof[0]=cell.cell;proof[1]=cell.at;proof[2]=h.id();
                        ready.countDown();server.serve(r);
                        check(r.floor.map[cell.cell]==Terrain.EMPTY_DECO&&held(h)==1&&held(peer)==0
                                &&h.pos==cell.at,"actual authority native ore and actor state");
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"mining-terrain-authority");auth.start();
            try{
                check(ready.await(40,java.util.concurrent.TimeUnit.SECONDS),"actual mining terrain TCP ready");
                if(failure.get()!=null)throw new AssertionError(failure.get());
                // A valid room credential with the prior protocol is not
                // admitted, before either real current client connects.
                try(java.net.Socket old=new java.net.Socket("127.0.0.1",server.port())){
                    old.setSoTimeout(5000);
                    String hello=CoopNativeProtocol.encode(CoopNativeProtocol.object("type","hello",
                            "slot",0,"token",t0,"protocol",CoopNativeProtocol.VERSION-1));
                    old.getOutputStream().write((hello+"\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    old.getOutputStream().flush();
                    check(old.getInputStream().read()==-1,"prior native protocol rejected");
                }
                try(MiningBranchSmoke.WireSeat a=new MiningBranchSmoke.WireSeat(server.port(),0,t0);
                    MiningBranchSmoke.WireSeat b=new MiningBranchSmoke.WireSeat(server.port(),1,t1)){
                    MiningBranchSmoke.WireSeat me=seat==0?a:b,peer=seat==0?b:a;
                    MiningBranchSmoke.waitWire(()->MiningBranchSmoke.stableWire(a,b),a,b);
                    check(me.frame().getInt("protocol")==CoopNativeProtocol.VERSION&&peer.frame().getInt("protocol")==CoopNativeProtocol.VERSION
                            &&me.frame().getInt("branch")==1&&me.frame().getInt("dueSlot")==seat,"real protocol92 branch1 owner due");
                    check(oreWire(me.frame())==0&&oreWire(peer.frame())==0,"initial physical ore empty");
                    long request=me.client.submit(Kind.MINE_TERRAIN,proof[0],Terrain.WALL_DECO);
                    check(request>=0,"actual TCP explicit mining");
                    MiningBranchSmoke.waitWire(()->me.ack(request)&&MiningBranchSmoke.stableWire(a,b)&&oreWire(me.frame())==1,a,b);
                    check(oreWire(peer.frame())==0&&me.frame().get("terrain").getInt(proof[0])==Terrain.EMPTY_DECO,
                            "actual TCP terrain and owner-private ore");
                    boolean recovered=false;
                    for(com.badlogic.gdx.utils.JsonValue e:me.frame().get("entities"))
                        if(e.getInt("id")==proof[2])recovered="MINE_TERRAIN".equals(e.getString("recoveryKind",""))
                                &&Math.abs(e.getFloat("recoveryEnd")-e.getFloat("recoveryStarted")-.5f)<.001f;
                    check(recovered,"actual native .5 recovery visible over TCP");
                }
            }finally{server.close();auth.join(12000);}
            check(!auth.isAlive(),"native mining authority stopped");
            if(failure.get()!=null)throw new AssertionError(failure.get());
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];int seat=Integer.parseInt(args[1]),quest=Integer.parseInt(args[2]);
            if(mode.equals("wire"))wire(seat,quest);
            else{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-mine-terrain-"),"0.3.2fix1",1006);
                if(mode.startsWith("read"))read(seat,quest,mode.equals("read-full"),args[3]);
                else direct(seat,quest,mode,Integer.parseInt(args[3]),Integer.parseInt(args[4]),args.length>5?args[5]:null);
            }
            System.out.println("PASS actual mine terrain "+mode+" seat="+seat+" quest="+quest);
        }
    }

    /** Actual native authority fixture shared by headless validation and real desktop GL. */
    public static final class MiningUiSmoke {
        public static final class Fixture {
            public final CoopGeneratedRun run;
            public final int target;
            Fixture(CoopGeneratedRun run,int target){this.run=run;this.target=target;}
        }
        public static Fixture fixture(int owner,int quest,boolean terrain)throws Exception{
            if(!terrain){
                CoopGeneratedRun r=MiningBranchSmoke.findMineQuest(quest);
                try{
                    clearThreats(r);
                    int cell=MiningNpcSmoke.chooseSmithCell(r,owner);
                    Mob smith=MiningBranchSmoke.smith(r.floor);
                    Hero h=r.party.heroes()[owner],peer=r.party.heroes()[1-owner];
                    // Controlled actual generated approach geometry, no grant.
                    for(int i:PathFinder.NEIGHBOURS8)if(r.floor.insideMap(smith.pos+i)&&r.floor.passable[smith.pos+i]
                            &&!r.floor.pit[smith.pos+i]&&r.floor.traps.get(smith.pos+i)==null
                            &&smith.pos+i!=cell&&Actor.findChar(smith.pos+i)==null){
                        peer.pos=smith.pos+i;break;
                    }
                    r.party.refreshVision();MiningTerrainSmoke.untilSeat(r,owner);r.party.inputs().invalidateWorldInput();
                    check(r.party.miningNpcId(h)==smith.id(),"actual native eligible NPC");
                    return new Fixture(r,smith.pos);
                }catch(Throwable fail){r.close();throw fail;}
            }
            MiningBranchSmoke.Fixture f=MiningBranchSmoke.prepare(owner,quest);
            CoopGeneratedRun r=f.run;
            try{
                MiningTerrainSmoke.resetOre(r);
                Hero h=r.party.heroes()[owner],peer=r.party.heroes()[1-owner];
                MiningNpcSmoke.talent(h,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.AUTO_PICK,1);
                MiningTerrainSmoke.MiningCell cell=MiningTerrainSmoke.target(r,owner,Terrain.WALL_DECO,false);
                for(int i:PathFinder.NEIGHBOURS8){
                    int at=cell.cell+i;
                    if(r.floor.insideMap(at)&&r.floor.passable[at]&&!r.floor.pit[at]&&r.floor.traps.get(at)==null
                            &&Actor.findChar(at)==null&&r.floor.heaps.get(at)==null){
                        peer.pos=at;r.party.refreshVision();break;
                    }
                }
                check(peer.fieldOfView[cell.cell],"actual peer sees physical ore wall");
                MiningTerrainSmoke.untilSeat(r,owner);r.party.inputs().invalidateWorldInput();
                return new Fixture(r,cell.cell);
            }catch(Throwable fail){r.close();throw fail;}
        }
        static com.badlogic.gdx.utils.JsonValue wire(CoopGeneratedRun r,int slot){
            CoopWorldJournal.Frame f=r.driver.journal().snapshot(slot,false);
            com.badlogic.gdx.utils.JsonValue packet=new com.badlogic.gdx.utils.JsonReader().parse(
                    CoopNativeProtocol.frame(f,true,r.party.inputs().lastSequence(slot)));
            CoopNativeClient.validateFrame(packet,slot);
            return packet;
        }
        static void checkBad(com.badlogic.gdx.utils.JsonValue frame,int slot){
            try{CoopNativeClient.validateFrame(frame,slot);throw new AssertionError("forged private mining target accepted");}
            catch(IllegalArgumentException expected){}
        }
        static void project(int owner,int quest,boolean terrain)throws Exception{
            Fixture fixture=fixture(owner,quest,terrain);
            try(CoopGeneratedRun r=fixture.run){
                Hero h=r.party.heroes()[owner],peer=r.party.heroes()[1-owner];
                com.badlogic.gdx.utils.JsonValue me=wire(r,owner),other=wire(r,1-owner);
                if(terrain){
                    int cell=fixture.target;
                    check(me.getInt("miningQuestType")==quest&&me.getInt("miningTeamOre")==0&&other.getInt("miningTeamOre")==0
                            &&me.getInt("miningNpcId")==-1&&other.getInt("miningNpcId")==-1
                            &&other.get("miningTargets").size==0
                            &&com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene.miningTarget(me,cell,Terrain.WALL_DECO)
                            &&!com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene.miningTarget(other,cell,Terrain.WALL_DECO),
                            "actual native owner-only pointer capability even with a visible wall for peer");
                    com.badlogic.gdx.utils.JsonValue forged=wire(r,1-owner);
                    forged.remove("miningTargets");
                    com.badlogic.gdx.utils.JsonValue values=new com.badlogic.gdx.utils.JsonValue(com.badlogic.gdx.utils.JsonValue.ValueType.array);
                    values.addChild(new com.badlogic.gdx.utils.JsonValue(cell));
                    values.addChild(new com.badlogic.gdx.utils.JsonValue(Terrain.WALL_DECO));
                    forged.addChild("miningTargets",values);checkBad(forged,1-owner);
                    MiningTerrainSmoke.nativeMine(r,owner,new MiningTerrainSmoke.MiningCell(cell,h.pos,Terrain.WALL_DECO),.5f);
                    me=wire(r,owner);other=wire(r,1-owner);
                    check(me.getInt("miningTeamOre")==1&&other.getInt("miningTeamOre")==1
                            &&!com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene.miningTarget(me,cell,Terrain.WALL_DECO),
                            "native actual mine changes team objective and revokes stale tile capability");
                }else{
                    Mob smith=MiningBranchSmoke.smith(r.floor);
                    check(me.getInt("miningNpcId")==smith.id()&&me.getInt("miningQuestType")==quest
                            &&me.get("miningTargets").size==0&&me.getInt("miningTransitionCell")==-1,
                            "native quest NPC visible; unopened mine not eligible");
                    submit(r,owner,Kind.INTERACT_BOSS,smith.id());advance(r);
                    LevelTransition stair=stair(r.floor,LevelTransition.Type.BRANCH_EXIT);
                    MiningBranchSmoke.placeMineStair(r,stair);
                    me=wire(r,owner);other=wire(r,1-owner);
                    check(me.getInt("miningNpcId")==-1&&other.getInt("miningNpcId")==-1&&
                            me.getInt("miningStairCell")==stair.cell()&&other.getInt("miningStairCell")==stair.cell()
                            &&me.getInt("miningTransitionCell")==stair.cell()&&other.getInt("miningTransitionCell")==stair.cell()
                            &&me.getInt("miningStairGraphic")>0&&other.getInt("miningStairGraphic")==me.getInt("miningStairGraphic")
                            &&h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe.class)!=null
                            &&peer.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe.class)==null,
                            "actual NPC acceptance reveals physical native ladder consent and exact sprite metadata, only owner receives pick");
                }
            }
        }
        public static void main(String[] args)throws Exception{
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-mine-ui-"),"0.3.2fix1",1006);
            if(args[0].equals("normal")){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(int slot=0;slot<2;slot++){
                        com.badlogic.gdx.utils.JsonValue f=wire(r,slot);
                        check(f.get("miningTargets").size==0&&f.getInt("miningNpcId")==-1&&f.getInt("miningQuestType")==0
                                &&f.getInt("miningStairCell")==-1&&f.getInt("miningTransitionCell")==-1&&f.getInt("miningTeamOre")==-1,
                                "normal room may not expose diagnostic capabilities");
                    }
                }
            }else project(Integer.parseInt(args[1]),Integer.parseInt(args[2]),args[0].equals("terrain"));
            System.out.println("PASS actual native mining UI projection "+args[0]);
        }
    }

    /** Actual generated Crystal quest boss. Fixture controls approach, not
     * damage, native phase transitions, actor scheduling or rewards. */
    public static final class MiningCrystalSmoke {
        static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire spire(CoopGeneratedRun r){
            for(Mob m:r.floor.mobs)if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire)
                return (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire)m;
            throw new AssertionError("actual generated crystal spire");
        }
        static CoopGeneratedRun live(int seat)throws Exception{
            MiningBranchSmoke.Fixture fixture=MiningBranchSmoke.prepareMain(seat,1);
            CoopGeneratedRun r=fixture.run;
            try{
                LevelTransition entry=stair(r.floor,LevelTransition.Type.BRANCH_EXIT);
                vote(r,entry);
                check(r.party.votedTransition()==entry&&r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED,
                        "actual generated Crystal mine entered by both votes");
                check(Dungeon.branch==1&&spire(r).HP==300,"native generated spire full HP");
                int guardians=0,wisps=0;
                for(Mob m:r.floor.mobs){
                    if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalGuardian)guardians++;
                    if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalWisp)wisps++;
                }
                check(guardians>0&&wisps>0,"actual generated live Guardian and Wisp actors retained");
                return r;
            }catch(Throwable failure){r.close();throw failure;}
        }
        static void placeHeroes(CoopGeneratedRun r,int seat){
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int boss=spire(r).pos;
            // The fixture relocates two heroes into genuine walkable native
            // arena cells. Other generated actors remain physically present.
            owner.pos=adjacent(r.floor,boss);peer.pos=adjacent(r.floor,boss);
            owner.HT=owner.HP=300;peer.HT=peer.HP=300;
            r.party.refreshVision();
        }
        static void nextSeat(CoopGeneratedRun r,int seat){
            MiningTerrainSmoke.untilSeat(r,seat);
        }
        /** Genuine generated branch, controlled player approach only. */
        public static MiningUiSmoke.Fixture graphicalFixture(int seat)throws Exception{
            CoopGeneratedRun r=live(seat);
            try{
                placeHeroes(r,seat);
                nextSeat(r,seat);
                r.party.inputs().invalidateWorldInput();
                check(spire(r).HP==300&&r.party.miningSpireId(r.party.heroes()[seat])==spire(r).id()
                        &&r.party.miningSpireId(r.party.heroes()[1-seat])==-1
                        &&r.party.heroes()[1-seat].fieldOfView[spire(r).pos],"actual native two-camera crystal fixture");
                return new MiningUiSmoke.Fixture(r,spire(r).pos);
            }catch(Throwable fail){r.close();throw fail;}
        }
        static void hit(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire m=spire(r);
            nextSeat(r,seat);
            check(r.floor.adjacent(h.pos,m.pos),"fixture owner native adjacent");
            check(r.party.canUtility(h,Kind.INTERACT_BOSS,m.id(),0)&&!r.party.canUtility(peer,Kind.INTERACT_BOSS,m.id(),0)
                    &&!r.party.canUtility(h,Kind.INTERACT_BOSS,m.id(),1),"actual private physical pick only");
            int before=m.HP;float delay=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe.class).delayFactor(m);
            int peerCell=peer.pos;long peerSpent=peer.actionSpendCount(),ownerSpent=h.actionSpendCount();
            long output=r.party.combatStats().run(seat).dealt,peerOutput=r.party.combatStats().run(1-seat).dealt;
            submit(r,seat,Kind.INTERACT_BOSS,m.id());advance(r);
            check(m.HP<before&&h.actionSpendCount()>ownerSpent&&peer.actionSpendCount()==peerSpent&&peer.pos==peerCell,
                    "actual native pick strike and only owner clock");
            check(r.party.combatStats().run(seat).dealt-output==before-m.HP&&r.party.combatStats().run(1-seat).dealt==peerOutput,"native spire output attributed only to physical pick owner");
            CoopFloorDriver.Recovery rec=r.driver.recovery(seat);
            check(rec!=null&&Math.abs(h.cooldown()-delay)<.0001f,"original exact pickaxe time cd="+h.cooldown()+" expected="+delay+" rec="+rec);
        }
        static void activate(CoopGeneratedRun r,int seat){
            placeHeroes(r,seat);
            for(int i=0;i<3;i++){
                hit(r,seat);
                if(i<2)check(!spire(r).coopActivated(),"before native third strike inactive");
            }
            check(spire(r).coopActivated()&&r.party.hasThreat(),"native active phase (not hostile normal attack)");
            check(!r.party.canUtility(r.party.heroes()[1-seat],Kind.INTERACT_BOSS,spire(r).id(),0),"non-owner still cannot attack");
        }
        static void toWarning(CoopGeneratedRun r){
            for(int i=0;i<350;i++){
                if(spire(r).coopWarningCells().length>0)return;
                if(r.driver.due() instanceof Hero){
                    int slot=r.party.slotOf((Hero)r.driver.due());if(r.driver.recovery(slot)==null)submit(r,slot,Kind.WAIT,-1);
                }
                advance(r);
            }
            throw new AssertionError("actual native spire scheduled warning");
        }
        static void resolveWave(CoopGeneratedRun r,int seat){resolveWave(r,seat,false);}
        static void resolveWave(CoopGeneratedRun r,int seat,boolean downPeer){
            int[] wave=spire(r).coopWarningCells();check(wave.length>0,"actual native warning retained");
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            // Put both heroes on distinct actual warned open cells with a
            // legal escape or blocked fallback; no synthesized warning.
            int first=-1,second=-1;
            for(int c:wave)if(r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.pit[c]&&r.floor.traps.get(c)==null
                    &&(Actor.findChar(c)==null||Actor.findChar(c)==owner||Actor.findChar(c)==peer)){
                if(first==-1)first=c;else if(c!=first){second=c;break;}
            }
            check(first!=-1&&second!=-1,"actual multi-cell native warning");
            owner.pos=first;peer.pos=second;r.party.refreshVision();
            // Public warning uses current disclosed FOV, not all future
            // wave cells. No substitute visual event.
            boolean[] visible=r.party.disclosureFov(seat);
            int[] pairs=CoopWorldJournal.visibleHazards(r.floor,visible);
            for(int c:wave)if(visible[c]){
                boolean warned=false;for(int i=0;i<pairs.length;i+=2)if(pairs[i]==c&&(pairs[i+1]&CoopNativeProtocol.TERRAIN_COLLAPSE_WARNING)!=0)warned=true;
                check(warned,"actual visible native spike warning");
            }
            int hp0=owner.HP,hp1=peer.HP;
            float before=Actor.absoluteTime();
            for(int i=0;i<350;i++){
                Actor due=r.driver.due();
                if(due==spire(r)){
                    if(downPeer)peer.HP=1;
                    hp0=owner.HP;hp1=peer.HP;
                    long taken0=r.party.combatStats().run(seat).taken,taken1=r.party.combatStats().run(1-seat).taken;
                    int peerBefore=peer.pos;
                    advance(r);
                    check(owner.HP<hp0&&peer.HP<hp1,"actual native spire hazard hits both regardless of friendly-fire");
                    check(r.party.combatStats().run(seat).taken>taken0&&r.party.combatStats().run(1-seat).taken>taken1,"exact native hostile spike accounting both");
                    if(downPeer)check(r.party.life(1-seat)==CoopParty.Life.DOWNED&&peer.pos==peerBefore,
                            "spike downed peer retained at safe original position");
                    check(owner.pos!=peer.pos&&r.floor.passable[owner.pos]&&r.floor.passable[peer.pos]&&!r.floor.pit[owner.pos]&&!r.floor.pit[peer.pos],
                            "real safe displacement never embeds either hero or collides");
                    check(Actor.absoluteTime()>=before,"native scheduled resolution");
                    return;
                }
                if(due instanceof Hero){
                    int slot=r.party.slotOf((Hero)due);if(r.driver.recovery(slot)==null)submit(r,slot,Kind.WAIT,-1);
                }
                advance(r);
            }
            throw new AssertionError("actual pending wave executed");
        }
        static void victory(CoopGeneratedRun r,int seat){
            // Actual boss can take many native strikes. After genuine first
            // 3 strikes plus its real scheduled wave, controlled low HP
            // isolates exact native final blow, callback and reward.
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire m=spire(r);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            h.pos=adjacent(r.floor,m.pos);peer.pos=adjacent(r.floor,m.pos);r.party.refreshVision();
            nextSeat(r,seat);m.HP=1;
            int bossID=m.id();int credits=r.party.ledger().seals(),embers=0;
            for(Heap heap:r.floor.heaps.valueList())for(Item item:heap.items)if(item.getClass().getSimpleName().equals("SoulEmberSeal"))embers+=item.quantity();
            hit(r,seat);
            check(Actor.findById(bossID)==null&&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.bossBeaten(),
                    "actual final Pickaxe strike native quest victory once");
            int after=0;for(Heap heap:r.floor.heaps.valueList())for(Item item:heap.items)if(item.getClass().getSimpleName().equals("SoulEmberSeal"))after+=item.quantity();
            check(after-embers+r.party.ledger().seals()-credits==1,"one physical boss ash or fallback ledger only");
            check(!r.party.canUtility(h,Kind.INTERACT_BOSS,bossID,0),"stale boss ID rejects repeat");
        }
        static void returnReward(CoopGeneratedRun r,int seat){
            // Isolate settlement after actual native victory: fixture clears
            // leftover hostile actors without rewards, not the spire or
            // quest flag. Actual ore mining and original exit are authority
            // actions; this is not a full-playthrough pathfinding test.
            clearThreats(r);
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            Item nativePick=owner.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe.class);
            clearThreats(r);
            int ash=-1;
            for(Heap heap:r.floor.heaps.valueList())for(Item item:heap.items)
                if(item.getClass().getSimpleName().equals("SoulEmberSeal"))ash=heap.pos;
            check(ash>=0,"physical mine Boss ash on original floor");
            peer.pos=ash;if(owner.pos==ash)owner.pos=adjacent(r.floor,ash);
            r.party.refreshVision();nextSeat(r,1-seat);
            int credits=r.party.ledger().seals();submit(r,1-seat,Kind.PICKUP_ASH,-1);advance(r);
            check(r.party.ledger().seals()==credits+1,"peer claimed actual physical spire ash");
            MiningTerrainSmoke.MiningCell ore=MiningTerrainSmoke.target(r,seat,Terrain.WALL_DECO,false);
            MiningTerrainSmoke.nativeMine(r,seat,ore,1f);
            check(MiningTerrainSmoke.held(owner)==1&&MiningTerrainSmoke.held(peer)==0,"one actual native ore");
            LevelTransition t=stair(r.floor,LevelTransition.Type.BRANCH_ENTRANCE);
            MiningBranchSmoke.placeMineStair(r,t);nextSeat(r,0);nextSeat(r,1);
            // Time recovery before consent may leave another active hero due;
            // shared branch transition still requires both votes and actual location.
            MiningBranchSmoke.placeMineStair(r,t);untilHero(r);
            vote(r,t);check(r.party.votedTransition()==t,"actual native exit both votes");
            check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.branch==0
                    &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.completed()
                    &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.bossBeaten()
                    &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.favor==1050
                    &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.pickaxe==nativePick
                    &&MiningTerrainSmoke.held(owner)==0,"real native quest returns exact unique pick, one ore +1000 boss favor");
        }
        static void wire(int seat)throws Exception{
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.atomic.AtomicReference<Throwable> failure=new java.util.concurrent.atomic.AtomicReference<>();
            int[] proof=new int[3];
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-crystal-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=live(seat)){
                        placeHeroes(r,seat);
                        nextSeat(r,seat);r.party.inputs().invalidateWorldInput();
                        proof[0]=spire(r).id();proof[1]=spire(r).HP;proof[2]=r.party.heroes()[seat].id();
                        check(r.party.miningSpireId(r.party.heroes()[seat])==proof[0]
                                &&r.party.miningSpireId(r.party.heroes()[1-seat])==-1,"authenticated private pick capability");
                        ready.countDown();server.serve(r);
                        check(spire(r).HP<proof[1]&&r.party.combatStats().run(seat).dealt==proof[1]-spire(r).HP
                                &&r.party.combatStats().run(1-seat).dealt==0,"true physical TCP native strike and owner output");
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"crystal-mine-authority");auth.start();
            try{
                check(ready.await(40,java.util.concurrent.TimeUnit.SECONDS),"native Crystal authority ready");
                if(failure.get()!=null)throw new AssertionError(failure.get());
                try(MiningBranchSmoke.WireSeat a=new MiningBranchSmoke.WireSeat(server.port(),0,t0);
                    MiningBranchSmoke.WireSeat b=new MiningBranchSmoke.WireSeat(server.port(),1,t1)){
                    MiningBranchSmoke.WireSeat me=seat==0?a:b,peer=seat==0?b:a;
                    MiningBranchSmoke.waitWire(()->MiningBranchSmoke.stableWire(a,b),a,b);
                    check(me.frame().getInt("protocol")==CoopNativeProtocol.VERSION&&peer.frame().getInt("protocol")==CoopNativeProtocol.VERSION
                            &&me.frame().getInt("miningSpireId")==proof[0]&&peer.frame().getInt("miningSpireId")==-1
                            &&me.frame().getInt("dueSlot")==seat,"strict private native spire capability both TCP seats");
                    long action=me.client.submit(Kind.INTERACT_BOSS,proof[0],0);
                    check(action>=0,"authenticated TCP strike submit");
                    MiningBranchSmoke.waitWire(()->me.ack(action)&&MiningBranchSmoke.stableWire(a,b)&&wireHP(me.frame(),proof[0])<proof[1],a,b);
                    check(wireHP(me.frame(),proof[0])==wireHP(peer.frame(),proof[0]),"shared actual boss damage on both TCP viewers");
                    boolean recovery=false;
                    for(com.badlogic.gdx.utils.JsonValue e:me.frame().get("entities"))
                        if(e.getInt("id")==proof[2])recovery="INTERACT_BOSS".equals(e.getString("recoveryKind",""))
                                &&Math.abs(e.getFloat("recoveryEnd")-e.getFloat("recoveryStarted")-1f)<.001f;
                    check(recovery,"exact owner native one turn recovery on actual wire");
                }
            }finally{server.close();auth.join(12000);}
            check(!auth.isAlive(),"actual native authority stopped");
            if(failure.get()!=null)throw new AssertionError(failure.get());
        }
        static int wireHP(com.badlogic.gdx.utils.JsonValue frame,int id){
            for(com.badlogic.gdx.utils.JsonValue e:frame.get("entities"))if(e.getInt("id")==id)return e.getInt("hp");
            return -1;
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];int seat=Integer.parseInt(args[1]);
            if(mode.equals("wire")){wire(seat);System.out.println("PASS actual native Crystal mine wire seat="+seat);return;}
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-crystal-native-"),"0.3.2fix1",1006);
            if(mode.equals("graphic-fixture")){
                MiningUiSmoke.Fixture f=graphicalFixture(seat);
                try(CoopGeneratedRun r=f.run){
                    check(r.driver.journal().snapshot(seat).miningSpireId==spire(r).id()
                            &&r.driver.journal().snapshot(1-seat).miningSpireId==-1,"actual graphics fixture projection");
                    hit(r,seat);
                    check(spire(r).HP<300,"actual first crystal strike in graphics fixture");
                }
            }else if(mode.equals("read")){
                com.watabou.utils.Bundle saved;try(java.io.InputStream in=Files.newInputStream(Paths.get(args[2]))){saved=com.watabou.utils.Bundle.read(in);}
                try(CoopGeneratedRun r=CoopGeneratedRun.restoreMiningDiagnostic(saved.getBundle("room"))){
                    check(r.party.inputs().paused()&&spire(r).coopActivated()
                            &&java.util.Arrays.equals(spire(r).coopWarningCells(),saved.getIntArray("warning"))
                            &&spire(r).HP==saved.getInt("hp"),"new JVM native pending spire wave, identity, damage retained");
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    resolveWave(r,seat);victory(r,seat);
                }
            }else try(CoopGeneratedRun r=live(seat)){
                activate(r,seat);toWarning(r);
                if(mode.equals("write")){
                    com.watabou.utils.Bundle saved=new com.watabou.utils.Bundle();saved.put("room",r.checkpoint());
                    saved.put("warning",spire(r).coopWarningCells());saved.put("hp",spire(r).HP);
                    try(java.io.OutputStream out=Files.newOutputStream(Paths.get(args[2]))){com.watabou.utils.Bundle.write(saved,out);}
                }else if(mode.equals("down"))resolveWave(r,seat,true);
                else{resolveWave(r,seat);victory(r,seat);if(mode.equals("return"))returnReward(r,seat);}
            }
            System.out.println("PASS actual native Crystal mine "+mode+" seat="+seat);
        }
    }

    /** Actual generated Gnoll mine environmental actors. This phase leaves
     * the Geomancer's armor/dash interaction and public gate closed. */
    public static final class MiningGnollHazardSmoke {
        static CoopGeneratedRun live(int seat)throws Exception{
            MiningBranchSmoke.Fixture f=MiningBranchSmoke.prepareMain(seat,2);
            CoopGeneratedRun r=f.run;
            try{
                LevelTransition t=stair(r.floor,LevelTransition.Type.BRANCH_EXIT);
                vote(r,t);check(r.party.votedTransition()==t&&r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED,"actual native Gnoll mine entry");
                check(Dungeon.branch==1,"actual Gnoll floor");
                return r;
            }catch(Throwable fail){r.close();throw fail;}
        }
        static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper sapper(CoopGeneratedRun r){
            for(Mob m:r.floor.mobs)if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper)
                return (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper)m;
            throw new AssertionError("actual generated Gnoll sapper");
        }
        static void isolate(CoopGeneratedRun r,Mob source){
            // Keep all generated actors, links, and terrain. Temporary
            // fixture stuns isolate the chosen actual attack (not a substitute).
            for(Mob m:r.floor.mobs)if(m!=source && !(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer))
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(m,
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class,30);
            for(Hero h:r.party.heroes())h.HT=h.HP=300;
        }
        static int targetPlace(CoopGeneratedRun r,int seat,com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper s,boolean throwRock){
            Hero hero=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];Level floor=r.floor;
            if(s.fieldOfView==null)s.fieldOfView=new boolean[floor.length()];
            floor.updateFieldOfView(s,s.fieldOfView);
            if(!throwRock){
                // Controlled fixture removes physically available boulders
                // rather than fabricating a pending fall or fixing AI RNG.
                // Original fall attack is the mandatory fallback in this
                // native geometry once no boulder remains to throw.
                for(int i=0;i<floor.length();i++)if(floor.map[i]==Terrain.MINE_BOULDER)
                    Level.set(i,Terrain.EMPTY);
                floor.updateFieldOfView(s,s.fieldOfView);
            }
            // Peer remains at genuine entrance, chosen target alone in FOV.
            peer.pos=floor.entrance();
            for(int cell=0;cell<floor.length();cell++){
                if(!floor.insideMap(cell)||!s.fieldOfView[cell]||!floor.passable[cell]||floor.pit[cell]
                        ||floor.traps.get(cell)!=null||cell==peer.pos||Actor.findChar(cell)!=null||floor.distance(cell,s.pos)<2
                        ||floor.getTransition(cell)!=null)continue;
                hero.pos=cell;
                com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica aim=
                        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.prepRockThrowAttack(hero,s);
                if((aim!=null)==throwRock){
                    boolean barricade=false;
                    for(int off:PathFinder.NEIGHBOURS8)if(floor.map[cell+off]==Terrain.BARRICADE||floor.map[cell+off]==Terrain.ENTRANCE)barricade=true;
                    if(throwRock!=barricade)continue;
                    r.party.refreshVision();s.aggro(hero);return cell;
                }
            }
            throw new AssertionError("actual generated native "+(throwRock?"boulder/barricade":"rockfall")+" geometry");
        }
        static void tick(CoopGeneratedRun r){
            if(r.driver.due() instanceof Hero){
                int slot=r.party.slotOf((Hero)r.driver.due());
                if(r.driver.recovery(slot)==null)submit(r,slot,Kind.WAIT,-1);
            }
            advance(r);
        }
        static void warn(CoopGeneratedRun r,com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper s,boolean throwing){
            for(int i=0;i<900;i++){
                boolean warned=throwing?s.throwingRockFromPos>=0:!s.buffs(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.GnollRockFall.class).isEmpty();
                if(warned)return;
                tick(r);
            }
            throw new AssertionError("actual original sapper AI scheduled "+(throwing?"throw":"fall"));
        }
        static void resolveThrow(CoopGeneratedRun r,int seat,com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper s,boolean down){
            Hero me=r.party.heroes()[seat],other=r.party.heroes()[1-seat];
            int boulder=s.throwingRockFromPos,to=s.throwingRockToPos;
            check(r.floor.map[boulder]==Terrain.MINE_BOULDER&&to==me.pos&&s.coopThrowWarningCells().length>0,"actual persisted native warning from physical boulder");
            int otherCell=other.pos;
            for(int i=0;i<500;i++){
                if(r.driver.due()==s){
                    int old=me.pos;if(down)me.HP=1;
                    int hp=me.HP,peerHP=other.HP;long taken=r.party.combatStats().run(seat).taken;
                    advance(r);
                    check(s.throwingRockFromPos==-1&&r.floor.map[boulder]==Terrain.EMPTY
                            &&me.HP<hp&&r.party.combatStats().run(seat).taken>taken,"original native boulder consumed once and hits actual target");
                    if(down)check(r.party.life(seat)==CoopParty.Life.DOWNED&&me.pos==old,"lethal boulder does not move downed hero");
                    else check(me.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)!=null,
                            "actual original boulder paralysis");
                    check(other.pos==otherCell&&other.HP==peerHP&&r.floor.passable[me.pos]&&!r.floor.pit[me.pos],
                            "real rock only target displaced safely without peer collision");
                    return;
                }
                tick(r);
            }
            throw new AssertionError("actual pending rock resolved");
        }
        static void resolveFall(CoopGeneratedRun r,int seat,com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper s){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.GnollRockFall pending=
                    s.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.GnollRockFall.class);
            check(pending!=null&&pending.warningCells().length>0,"actual native rockfall scheduled actor");
            Hero me=r.party.heroes()[seat],other=r.party.heroes()[1-seat];int first=-1,second=-1;
            for(int c:pending.warningCells())if(r.floor.passable[c]&&!r.floor.pit[c]&&r.floor.traps.get(c)==null
                    &&(Actor.findChar(c)==null||Actor.findChar(c)==me||Actor.findChar(c)==other)){
                if(first==-1)first=c;else if(c!=first){second=c;break;}
            }
            check(first>=0&&second>=0,"multiple actual native warned floor cells");
            me.pos=first;other.pos=second;r.party.refreshVision();
            int[] pairs=CoopWorldJournal.visibleHazards(r.floor,r.party.disclosureFov(seat));
            boolean a=false,b=false;
            for(int i=0;i<pairs.length;i+=2)if((pairs[i+1]&CoopNativeProtocol.TERRAIN_COLLAPSE_WARNING)!=0){
                if(pairs[i]==first)a=true;if(pairs[i]==second)b=true;
            }
            check(a&&b&&CoopWorldJournal.visibleHazards(r.floor,new boolean[r.floor.length()]).length==0,
                    "actual sapper warning visible only disclosed cells");
            for(int i=0;i<500;i++){
                if(r.driver.due()==pending){
                    int hp0=me.HP,hp1=other.HP;
                    long taken0=r.party.combatStats().run(seat).taken,taken1=r.party.combatStats().run(1-seat).taken;
                    advance(r);
                    check(me.HP<hp0&&other.HP<hp1&&r.party.combatStats().run(seat).taken>taken0&&r.party.combatStats().run(1-seat).taken>taken1,
                            "actual native timed hostile rockfall damages both, source credited");
                    check(me.pos==first&&other.pos==second&&r.floor.passable[first]&&r.floor.passable[second]
                            &&me.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)!=null
                            &&other.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)!=null
                            &&!s.buffs().contains(pending),"native original paralysis, no solid terrain under occupied cells, completed once");
                    return;
                }
                tick(r);
            }
            throw new AssertionError("actual delayed fall resolved");
        }
        static void trap(CoopGeneratedRun r,int seat){
            isolate(r,null);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];Level level=r.floor;
            int target=-1,approach=-1,peerCell=-1;
            for(com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap t:level.traps.valueList())
                if(t.getClass()==com.shatteredpixel.shatteredpixeldungeon.levels.traps.GnollRockfallTrap.class&&t.active){
                    boolean safe=true;
                    for(int off:PathFinder.NEIGHBOURS9)if(level.map[t.pos+off]==Terrain.BARRICADE)safe=false;
                    if(!safe)continue;
                    for(int off:PathFinder.NEIGHBOURS8){
                        int c=t.pos+off;if(!level.insideMap(c)||!level.passable[c]||level.pit[c]||level.traps.get(c)!=null||Actor.findChar(c)!=null)continue;
                        boolean nearBarricade=false;
                        for(int off2:PathFinder.NEIGHBOURS9)if(level.map[c+off2]==Terrain.BARRICADE)nearBarricade=true;
                        if(nearBarricade)continue;
                        if(approach<0)approach=c;else {peerCell=c;break;}
                    }
                    if(approach>=0&&peerCell>=0){target=t.pos;break;}
                    approach=peerCell=-1;
                }
            check(target>=0,"actual generated trap geometry and adjacent valid both-seat targets");
            h.pos=approach;peer.pos=peerCell;r.party.refreshVision();MiningTerrainSmoke.untilSeat(r,seat);
            int hp=h.HP,peerHP=peer.HP;check(CoopFloorDriver.safeStep(h,target),"explicit diagnostic native gnoll trap admitted");
            submit(r,seat,Kind.CELL,target);advance(r);
            check(h.pos==target&&peer.pos==peerCell&&h.HP<hp&&peer.HP<peerHP
                    &&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)!=null
                    &&peer.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)!=null
                    &&level.passable[target]&&level.passable[peerCell],"actual natural pressure hits both with original armor bypass and paralysis");
        }

        static int heroWireHP(com.badlogic.gdx.utils.JsonValue f,int slot){
            for(com.badlogic.gdx.utils.JsonValue e:f.get("entities"))if(e.getInt("slot",-1)==slot)return e.getInt("hp");
            return -1;
        }
        static void wire(int seat)throws Exception{
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.atomic.AtomicReference<Throwable> failure=new java.util.concurrent.atomic.AtomicReference<>();
            int[] proof=new int[4];
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-gnoll-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=live(seat)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper s=sapper(r);
                        isolate(r,s);targetPlace(r,seat,s,true);warn(r,s,true);
                        for(int i=0;i<500;i++){
                            Actor due=r.driver.due();
                            if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)break;
                            check(s.throwingRockFromPos>=0,"pending boulder retained until next input boundary");
                            tick(r);
                        }
                        check(r.driver.due() instanceof Hero&&s.throwingRockFromPos>=0,"real pending boulder at native client input boundary");
                        proof[0]=s.throwingRockFromPos;proof[1]=r.party.heroes()[seat].HP;
                        proof[2]=r.party.heroes()[1-seat].HP;proof[3]=s.throwingRockToPos;
                        r.party.inputs().invalidateWorldInput();ready.countDown();server.serve(r);
                        check(r.floor.map[proof[0]]==Terrain.EMPTY&&r.party.heroes()[seat].HP<proof[1]
                                &&r.party.heroes()[1-seat].HP==proof[2],"actual native TCP scheduled hazard target only");
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"gnoll-mine-authority");auth.start();
            try{
                check(ready.await(45,java.util.concurrent.TimeUnit.SECONDS),"actual gnoll native authority ready");
                if(failure.get()!=null)throw new AssertionError(failure.get());
                try(MiningBranchSmoke.WireSeat a=new MiningBranchSmoke.WireSeat(server.port(),0,t0);
                    MiningBranchSmoke.WireSeat b=new MiningBranchSmoke.WireSeat(server.port(),1,t1)){
                    MiningBranchSmoke.WireSeat me=seat==0?a:b;
                    MiningBranchSmoke.waitWire(()->MiningBranchSmoke.stableWire(a,b),a,b);
                    boolean warning=false;com.badlogic.gdx.utils.JsonValue cells=me.frame().get("hazards");
                    for(int i=0;i<cells.size;i+=2)if(cells.getInt(i)==proof[3]
                            &&(cells.getInt(i+1)&CoopNativeProtocol.TERRAIN_COLLAPSE_WARNING)!=0)warning=true;
                    check(warning&&heroWireHP(me.frame(),seat)==proof[1],"actual current visible native boulder warning and pre-impact HP");
                    for(int i=0;i<20&&heroWireHP(me.frame(),seat)==proof[1];i++){
                        MiningBranchSmoke.waitWire(()->MiningBranchSmoke.stableWire(a,b)
                                &&(heroWireHP(me.frame(),seat)<proof[1]||me.frame().getInt("dueSlot")>=0),a,b);
                        if(heroWireHP(me.frame(),seat)<proof[1])break;
                        int due=me.frame().getInt("dueSlot");check(due==0||due==1,"actual pending due hero decision");
                        MiningBranchSmoke.WireSeat who=due==0?a:b;
                        long prior=who.frame().getLong("revision");long request=who.client.submit(Kind.WAIT,-1,0);
                        check(request>=0,"actual authenticated native wait");
                        MiningBranchSmoke.waitWire(()->who.ack(request)&&MiningBranchSmoke.stableWire(a,b)&&who.frame().getLong("revision")>prior,a,b);
                    }
                    check(heroWireHP(me.frame(),seat)<proof[1]&&heroWireHP(me.frame(),1-seat)==proof[2]
                            &&heroWireHP(a.frame(),seat)==heroWireHP(b.frame(),seat),"actual native resolved hazard visible both clients");
                }
            }finally{server.close();auth.join(12000);}
            check(!auth.isAlive(),"native Gnoll authority stopped");
            if(failure.get()!=null)throw new AssertionError(failure.get());
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];int seat=Integer.parseInt(args[1]);boolean throwing=!mode.contains("fall");
            if(mode.equals("wire")){wire(seat);System.out.println("PASS actual native Gnoll wire seat="+seat);return;}
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-gnoll-hazard-"),"0.3.2fix1",1006);
            if(mode.startsWith("read")){
                com.watabou.utils.Bundle b;try(java.io.InputStream in=Files.newInputStream(Paths.get(args[2]))){b=com.watabou.utils.Bundle.read(in);}
                try(CoopGeneratedRun r=CoopGeneratedRun.restoreMiningDiagnostic(b.getBundle("room"))){
                    check(r.party.inputs().paused(),"restored native authority reconnect");
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper s=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper)Actor.findById(b.getInt("sapper"));
                    check(s!=null,"exact native sapper identity restored");
                    if(throwing){check(s.throwingRockFromPos==b.getInt("from")&&s.throwingRockToPos==b.getInt("to"),"native pending throw bundle");resolveThrow(r,seat,s,false);}
                    else{check(java.util.Arrays.equals(s.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.GnollRockFall.class).warningCells(),b.getIntArray("fall")),"actual delayed rockfall warning persisted");resolveFall(r,seat,s);}
                }
            }else try(CoopGeneratedRun r=live(seat)){
                if(mode.equals("trap")){trap(r,seat);System.out.println("PASS actual native Gnoll trap seat="+seat);return;}
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper s=sapper(r);
                isolate(r,s);targetPlace(r,seat,s,throwing);warn(r,s,throwing);
                if(mode.startsWith("write")){
                    com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();b.put("room",r.checkpoint());b.put("sapper",s.id());
                    if(throwing){b.put("from",s.throwingRockFromPos);b.put("to",s.throwingRockToPos);}
                    else b.put("fall",s.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.GnollRockFall.class).warningCells());
                    try(java.io.OutputStream out=Files.newOutputStream(Paths.get(args[2]))){com.watabou.utils.Bundle.write(b,out);}
                }else if(throwing)resolveThrow(r,seat,s,mode.contains("down"));else resolveFall(r,seat,s);
            }
            System.out.println("PASS actual native Gnoll "+mode+" seat="+seat);
        }
    }
    /** Genuine generated Gnoll quest boss, not a synthetic boss subclass.
     * Controlled fixture positioning, HP and upgrade isolate action phases;
     * all native phase transitions, links, clock, kills and reward are real. */
    public static final class MiningGeomancerSmoke {
        static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer boss(CoopGeneratedRun r){
            for(Mob m:r.floor.mobs)
                if(m.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.class)
                    return (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer)m;
            throw new AssertionError("actual generated Geomancer");
        }
        static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper linked(CoopGeneratedRun r){
            for(Mob m:r.floor.mobs)if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper
                    &&((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper)m).getPartner()==boss(r))
                return (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper)m;
            throw new AssertionError("actual linked living sapper");
        }
        static void approach(CoopGeneratedRun r,int seat,Mob target){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            // Relocate only fixture heroes to original native walkable cells.
            if(!r.floor.adjacent(h.pos,target.pos)||!r.floor.passable[h.pos]){
                int dest=-1;
                for(int off:PathFinder.NEIGHBOURS8){
                    int c=target.pos+off;
                    if(r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.pit[c]&&r.floor.traps.get(c)==null
                            &&Actor.findChar(c)==null){dest=c;break;}
                }
                if(dest<0){
                    StringBuilder msg=new StringBuilder("native approach "+target.pos+" HP="+target.HP+" state="+target.state);
                    for(int off:PathFinder.NEIGHBOURS8){int c=target.pos+off;msg.append(" ").append(c).append(":").append(r.floor.map[c]).append("/").append(r.floor.passable[c]);}
                    throw new AssertionError(msg);
                }
                h.pos=dest;
            }
            if(peer.pos==h.pos||!r.floor.passable[peer.pos]||r.floor.pit[peer.pos])
                peer.pos=adjacent(r.floor,target.pos);
            r.party.refreshVision();
        }
        static void openDormant(CoopGeneratedRun r,int seat){
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer m=boss(r);
            for(int off:PathFinder.NEIGHBOURS8){
                int c=m.pos+off;
                if(r.floor.passable[c]&&!r.floor.pit[c]&&r.floor.traps.get(c)==null&&Actor.findChar(c)==null)return;
            }
            // The native dormant boss is ringed by actual boulders. Use one
            // original physical mine action to expose it; never fake opening.
            for(int off:PathFinder.NEIGHBOURS8){
                int c=m.pos+off;
                if(r.floor.map[c]!=Terrain.MINE_BOULDER)continue;
                for(int off2:PathFinder.NEIGHBOURS8){
                    int from=c+off2;
                    if(!r.floor.insideMap(from)||!r.floor.passable[from]||r.floor.pit[from]
                            ||r.floor.traps.get(from)!=null||Actor.findChar(from)!=null)continue;
                    owner.pos=from;r.party.refreshVision();
                    MiningTerrainSmoke.untilSeat(r,seat);
                    if(!r.party.canUtility(owner,Kind.MINE_TERRAIN,c,Terrain.MINE_BOULDER))continue;
                    MiningTerrainSmoke.send(r,seat,c,Terrain.MINE_BOULDER);advance(r);
                    check(r.floor.map[c]==Terrain.EMPTY_DECO&&r.floor.passable[c],"actual native boulder mined to approach sleeping boss");
                    owner.pos=c;
                    // Other authenticated viewer also near opened native arena,
                    // never in occupied/solid tile.
                    peer.pos=from;r.party.refreshVision();return;
                }
            }
            throw new AssertionError("native mineable outer boulder approach");
        }
        static void ready(CoopGeneratedRun r,int seat,Mob target){
            for(int i=0;i<30;i++){
                MiningTerrainSmoke.untilSeat(r,seat);
                Hero h=r.party.heroes()[seat];
                if(h.paralysed<=0&&h.HP>0){approach(r,seat,target);return;}
                submit(r,seat,Kind.WAIT,-1);advance(r);
            }
            throw new AssertionError("actual recovered owner native turn");
        }
        static void hit(CoopGeneratedRun r,int seat){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer m=boss(r);
            ready(r,seat,m);Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            check(r.party.canUtility(owner,Kind.INTERACT_BOSS,m.id(),0)&&!r.party.canUtility(peer,Kind.INTERACT_BOSS,m.id(),0)
                    &&!r.party.canUtility(owner,Kind.INTERACT_BOSS,m.id(),1)
                    &&r.party.miningGeomancerId(owner)==m.id()&&r.party.miningGeomancerId(peer)==-1,
                    "actual private physical pick interaction");
            int shield=m.shielding(),hp=m.HP,peerCell=peer.pos;
            long ownerClock=owner.actionSpendCount(),peerClock=peer.actionSpendCount();
            long output=r.party.combatStats().run(seat).dealt,peerOutput=r.party.combatStats().run(1-seat).dealt;
            float delay=owner.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe.class).delayFactor(m);
            submit(r,seat,Kind.INTERACT_BOSS,m.id());advance(r);
            check(m.HP==hp&&m.shielding()<shield&&owner.actionSpendCount()>ownerClock
                    &&peer.actionSpendCount()==peerClock&&peer.pos==peerCell,"native actual armor only and owner clock");
            check(r.party.combatStats().run(seat).dealt-output==shield-m.shielding()
                    &&r.party.combatStats().run(1-seat).dealt==peerOutput,"actual shield lost counted only for pick owner");
            check(r.driver.recovery(seat)!=null&&Math.abs(owner.cooldown()-delay)<.0001f,"native exact pick time");
        }
        static void activate(CoopGeneratedRun r,int seat){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer m=boss(r);
            check(m.HP==150&&!m.coopActivated()&&m.coopRockArmored(),"native dormant full boss");
            MiningGnollHazardSmoke.isolate(r,m);openDormant(r,seat);int old=m.pos;int[] map=r.floor.map.clone();
            for(int i=0;i<3;i++){hit(r,seat);if(i<2)check(!m.coopActivated()&&m.pos==old,"native dormant until third pick hit");}
            check(m.coopActivated()&&m.pos!=old&&m.hasSapper()&&linked(r)!=null&&r.party.hasThreat(),"native third hit wake, physical dash and sapper link");
            check(!java.util.Arrays.equals(map,r.floor.map)&&r.floor.passable[m.pos]&&!r.floor.pit[m.pos]
                    &&Actor.findChar(m.pos)==m,"actual native dash excavates map and safe actor position");
            check(r.party.miningGeomancerId(r.party.heroes()[seat])==-1,"linked native sapper invulnerability suppresses useless pick");
        }
        static void attack(CoopGeneratedRun r,int seat,Mob m){
            Hero owner=r.party.heroes()[seat];
            for(int i=0;i<35&&m.isAlive();i++){
                ready(r,seat,m);
                long clock=owner.actionSpendCount();int hp=m.HP,shield=m.shielding();
                submit(r,seat,Kind.ATTACK,m.id());advance(r);
                if(m.HP<hp||m.shielding()<shield||!m.isAlive()){
                    check(owner.actionSpendCount()>clock,"actual melee attack spends native clock");return;
                }
            }
            throw new AssertionError("real equipped melee attack caused a hit");
        }
        static void killLink(CoopGeneratedRun r,int seat){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer m=boss(r);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper s=linked(r);
            check(m.hasSapper()&&m.isInvulnerable(com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe.class),"actual living sapper protects");
            // Controlled one-HP target, actual original physical attack and death callback.
            s.HP=1;s.defenseSkill=0;
            int id=s.id();attack(r,seat,s);
            check(Actor.findById(id)==null&&!m.hasSapper()&&!m.isInvulnerable(com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe.class),
                    "actual native sapper death removes original armor link");
        }
        static void strip(CoopGeneratedRun r,int seat){
            for(int i=0;i<15&&boss(r).coopRockArmored();i++)hit(r,seat);
            check(!boss(r).coopRockArmored()&&!boss(r).hasSapper(),"real special pick removes original remaining rock armor");
        }
        static void defeat(CoopGeneratedRun r,int seat,boolean settle){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer m=boss(r);
            Hero owner=r.party.heroes()[seat];owner.belongings.weapon().upgrade(100);
            // Real equipped native melee damage intentionally boosted in fixture
            // to cross original HP brackets. The native boss clamps effective
            // damage and performs all real linked phases, not test callbacks.
            int[] expected={51,1};
            for(int phase=0;phase<2;phase++){
                killLink(r,seat);strip(r,seat);
                int hp=m.HP,before=m.pos;long dealt=r.party.combatStats().run(seat).dealt;
                attack(r,seat,m);
                check(m.HP==expected[phase]&&m.pos!=before&&m.hasSapper()&&m.shielding()==25
                        &&r.party.combatStats().run(seat).dealt-dealt==hp-m.HP,
                        "native HP bracket clamp/dash/new 25 armor and actual effective output phase "+phase+" HP "+m.HP);
            }
            killLink(r,seat);strip(r,seat);
            int id=m.id(),credits=r.party.ledger().seals(),ashes=0;
            for(Heap heap:r.floor.heaps.valueList())for(Item item:heap.items)if(item.getClass().getSimpleName().equals("SoulEmberSeal"))ashes+=item.quantity();
            attack(r,seat,m);
            check(Actor.findById(id)==null&&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.bossBeaten(),
                    "actual native final branch boss defeated");
            int after=0;for(Heap heap:r.floor.heaps.valueList())for(Item item:heap.items)if(item.getClass().getSimpleName().equals("SoulEmberSeal"))after+=item.quantity();
            check(after-ashes+r.party.ledger().seals()-credits==1,"native one physical or fallback ash");
            if(settle)MiningCrystalSmoke.returnReward(r,seat);
        }
        static com.watabou.utils.Bundle state(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer m){
            com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();m.storeInBundle(b);return b;
        }
        /** Choose from the CURRENT physical generated map before a native
         * ability decision. A native fall may replace an old approach with a
         * boulder or consume a throw source; never keep a stale fixed target. */
        static int chooseHazardTarget(CoopGeneratedRun r,int seat,boolean throwing){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer m=boss(r);
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];Level floor=r.floor;
            if(m.fieldOfView==null)m.fieldOfView=new boolean[floor.length()];
            floor.updateFieldOfView(m,m.fieldOfView);
            // Retreat the fixture peer to an actually walkable place outside
            // boss FOV so native AI cannot substitute the untested target.
            int refuge=-1;
            if(floor.insideMap(floor.entrance())&&floor.passable[floor.entrance()]&&!m.fieldOfView[floor.entrance()]
                    &&(Actor.findChar(floor.entrance())==null||Actor.findChar(floor.entrance())==peer))refuge=floor.entrance();
            else for(int c=0;c<floor.length();c++)if(floor.insideMap(c)&&floor.passable[c]&&!floor.pit[c]
                    &&floor.traps.get(c)==null&&!m.fieldOfView[c]&&(Actor.findChar(c)==null||Actor.findChar(c)==peer)){
                if(refuge<0||floor.distance(c,m.pos)>floor.distance(refuge,m.pos))refuge=c;
            }
            check(refuge>=0,"actual native peer refuge outside boss FOV");
            peer.pos=refuge;
            int chosen=-1,best=0,old=owner.pos;
            for(int c=0;c<floor.length();c++){
                Char occupant=Actor.findChar(c);
                if(!floor.insideMap(c)||!m.fieldOfView[c]||!floor.passable[c]||floor.pit[c]||floor.traps.get(c)!=null
                        ||floor.getTransition(c)!=null||occupant!=null&&occupant!=owner||floor.distance(c,m.pos)<2)continue;
                boolean barricade=false;
                for(int off:PathFinder.NEIGHBOURS8)if(floor.map[c+off]==Terrain.BARRICADE||floor.map[c+off]==Terrain.ENTRANCE)barricade=true;
                if(!throwing){
                    if(!barricade){chosen=c;break;}
                    continue;
                }
                owner.pos=c;
                int rocks=0;
                for(int i=0;i<floor.length();i++)if(m.fieldOfView[i]&&floor.map[i]==Terrain.MINE_BOULDER
                        &&new com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica(i,c,
                        com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica.PROJECTILE).collisionPos==c)rocks++;
                if(rocks<2)continue;
                // Native AI always prefers a throw next to a barricade.
                // Else retain the legal cell with the most physical sources.
                if(barricade){chosen=c;break;}
                if(rocks>best){chosen=c;best=rocks;}
            }
            owner.pos=old;
            if(chosen>=0){owner.pos=chosen;r.party.refreshVision();m.aggro(owner);}
            return chosen;
        }
        static void prepareHazard(CoopGeneratedRun r,int seat,boolean throwing){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer m=boss(r);
            Hero owner=r.party.heroes()[seat];Level floor=r.floor;
            if(throwing){
                // Actual original second HP bracket supports two boulders.
                owner.belongings.weapon().upgrade(100);killLink(r,seat);strip(r,seat);attack(r,seat,m);
                check(m.HP==51&&m.hasSapper(),"actual two-rock HP bracket");
            }
            MiningGnollHazardSmoke.isolate(r,m);
            // Let any prior real warning complete instead of replacing it.
            for(int i=0;i<500;i++){
                if(m.coopThrowWarningCells().length==0&&m.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.GnollRockFall.class)==null)break;
                MiningGnollHazardSmoke.tick(r);
            }
            check(m.coopThrowWarningCells().length==0&&m.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.GnollRockFall.class)==null,"prior native attack completes");
            if(!throwing){
                // Original fallback once no physical boulders remain; no
                // artificial timers or pending actors.
                for(int i=0;i<floor.length();i++)if(floor.map[i]==Terrain.MINE_BOULDER)Level.set(i,Terrain.EMPTY);
            }
            int chosen=chooseHazardTarget(r,seat,throwing);
            check(chosen>=0,"actual native multi-boulder/rockfall target geometry");
            for(int i=0;i<1000;i++){
                com.watabou.utils.Bundle b=state(m);
                if(throwing&&b.contains("rock_from_pos")){
                    int count=0;for(int c:b.getIntArray("rock_from_pos"))if(c>=0)count++;
                    if(count==2&&b.getInt("rock_to_pos")==owner.pos)return;
                }
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.GnollRockFall pending=
                        m.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.GnollRockFall.class);
                if(!throwing&&pending!=null)return;
                // Let every original scheduled attack resolve. If the native
                // random choice was a fall, controlled fixture retreat avoids
                // its warned cells. Re-select CURRENT feasible physical
                // geometry after resolution, rather than teleport back into
                // a now-solid previous target.
                if(throwing&&pending!=null){
                    java.util.HashSet<Integer> warned=new java.util.HashSet<>();for(int c:pending.warningCells())warned.add(c);
                    if(warned.contains(owner.pos)){
                        for(int c=0;c<floor.length();c++)if(floor.insideMap(c)&&floor.passable[c]&&!floor.pit[c]
                                &&floor.traps.get(c)==null&&!warned.contains(c)&&Actor.findChar(c)==null){
                            owner.pos=c;r.party.refreshVision();break;
                        }
                    }
                }else if(!b.contains("rock_from_pos")){
                    chosen=chooseHazardTarget(r,seat,throwing);
                    check(chosen>=0,"actual remaining native physical target after prior warning");
                }
                MiningGnollHazardSmoke.tick(r);
            }
            throw new AssertionError("actual native geomancer scheduled "+(throwing?"two rocks":"fall"));
        }
        static void resolveHazard(CoopGeneratedRun r,int seat,boolean throwing){
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer m=boss(r);
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            if(throwing){
                com.watabou.utils.Bundle b=state(m);int[] from=b.getIntArray("rock_from_pos");int count=0;
                int to=b.getInt("rock_to_pos");
                check(to==owner.pos&&m.coopThrowWarningCells().length>0,"native pending two rock warning target");
                for(int c:from)if(c>=0){check(r.floor.map[c]==Terrain.MINE_BOULDER,"actual native pending physical boulder");count++;}
                check(count==2,"original second HP bracket two rocks");
                for(int i=0;i<500;i++){
                    if(r.driver.due()==m){
                        int hp=owner.HP,peerHP=peer.HP,peerCell=peer.pos;
                        long taken=r.party.combatStats().run(seat).taken;
                        advance(r);
                        for(int c:from)if(c>=0)check(r.floor.map[c]==Terrain.EMPTY,"native simultaneous physical rocks consumed");
                        check(m.coopThrowWarningCells().length==0&&owner.HP<hp&&peer.HP==peerHP&&peer.pos==peerCell
                                &&owner.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)!=null
                                &&r.party.combatStats().run(seat).taken>taken&&r.floor.passable[owner.pos]&&!r.floor.pit[owner.pos],
                                "native multi-rock target hit, source/clock, only target safely displaced");
                        return;
                    }
                    MiningGnollHazardSmoke.tick(r);
                }
            }else{
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.GnollRockFall pending=
                        m.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.GnollRockFall.class);
                check(pending!=null&&pending.warningCells().length>0,"actual native geomancer pending fall");
                int first=-1,second=-1;
                for(int c:pending.warningCells())if(r.floor.passable[c]&&!r.floor.pit[c]&&r.floor.traps.get(c)==null
                        &&(Actor.findChar(c)==null||Actor.findChar(c)==owner||Actor.findChar(c)==peer)){
                    if(first<0)first=c;else if(c!=first){second=c;break;}
                }
                check(first>=0&&second>=0,"native boss warning two actual legal cells");
                owner.pos=first;peer.pos=second;r.party.refreshVision();
                int[] pairs=CoopWorldJournal.visibleHazards(r.floor,r.party.disclosureFov(seat));
                boolean a=false,b=false;for(int i=0;i<pairs.length;i+=2)if((pairs[i+1]&CoopNativeProtocol.TERRAIN_COLLAPSE_WARNING)!=0){
                    if(pairs[i]==first)a=true;if(pairs[i]==second)b=true;
                }
                check(a&&b&&CoopWorldJournal.visibleHazards(r.floor,new boolean[r.floor.length()]).length==0,"actual original visible delayed fall warnings and no hidden cells");
                for(int i=0;i<500;i++){
                    if(r.driver.due()==pending){
                        int hp=owner.HP,peerHP=peer.HP;
                        long taken=r.party.combatStats().run(seat).taken,other=r.party.combatStats().run(1-seat).taken;
                        advance(r);
                        check(owner.HP<hp&&peer.HP<peerHP&&owner.pos==first&&peer.pos==second
                                &&r.floor.passable[first]&&r.floor.passable[second]
                                &&r.party.combatStats().run(seat).taken>taken&&r.party.combatStats().run(1-seat).taken>other
                                &&!m.buffs().contains(pending),"actual native boss delayed fall, both damage/provenance, no embedded heroes");
                        return;
                    }
                    MiningGnollHazardSmoke.tick(r);
                }
            }
            throw new AssertionError("native scheduled geomancer hazard resolves");
        }
        static int wireShield(com.badlogic.gdx.utils.JsonValue f,int id){
            for(com.badlogic.gdx.utils.JsonValue e:f.get("entities"))if(e.getInt("id")==id)return e.getInt("shield");
            return -1;
        }
        static void wire(int seat)throws Exception{
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.atomic.AtomicReference<Throwable> failure=new java.util.concurrent.atomic.AtomicReference<>();
            int[] proof=new int[3];
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-geomancer-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=MiningGnollHazardSmoke.live(seat)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer m=boss(r);
                        MiningGnollHazardSmoke.isolate(r,m);openDormant(r,seat);ready(r,seat,m);r.party.inputs().invalidateWorldInput();
                        proof[0]=m.id();proof[1]=m.shielding();proof[2]=r.party.heroes()[seat].id();
                        check(r.party.miningGeomancerId(r.party.heroes()[seat])==proof[0]
                                &&r.party.miningGeomancerId(r.party.heroes()[1-seat])==-1,"actual private physical pick wire capability");
                        ready.countDown();server.serve(r);
                        check(m.shielding()<proof[1]&&m.HP==150
                                &&r.party.combatStats().run(seat).dealt==proof[1]-m.shielding()
                                &&r.party.combatStats().run(1-seat).dealt==0,"actual native TCP owner shield loss");
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"geomancer-mine-authority");auth.start();
            try{
                check(ready.await(45,java.util.concurrent.TimeUnit.SECONDS),"actual geomancer native authority ready");
                if(failure.get()!=null)throw new AssertionError(failure.get());
                try(MiningBranchSmoke.WireSeat a=new MiningBranchSmoke.WireSeat(server.port(),0,t0);
                    MiningBranchSmoke.WireSeat b=new MiningBranchSmoke.WireSeat(server.port(),1,t1)){
                    MiningBranchSmoke.WireSeat me=seat==0?a:b,peer=seat==0?b:a;
                    MiningBranchSmoke.waitWire(()->MiningBranchSmoke.stableWire(a,b),a,b);
                    check(me.frame().getInt("protocol")==CoopNativeProtocol.VERSION&&peer.frame().getInt("protocol")==CoopNativeProtocol.VERSION
                            &&me.frame().getInt("miningGeomancerId")==proof[0]&&peer.frame().getInt("miningGeomancerId")==-1
                            &&me.frame().getInt("dueSlot")==seat,"strict viewer-private native armor pick both TCP seats");
                    long action=me.client.submit(Kind.INTERACT_BOSS,proof[0],0);check(action>=0,"native authenticated pick");
                    MiningBranchSmoke.waitWire(()->me.ack(action)&&MiningBranchSmoke.stableWire(a,b)
                            &&wireShield(me.frame(),proof[0])<proof[1],a,b);
                    check(wireShield(me.frame(),proof[0])==wireShield(peer.frame(),proof[0]),"shared actual shield loss");
                    boolean recovery=false;
                    for(com.badlogic.gdx.utils.JsonValue e:me.frame().get("entities"))
                        if(e.getInt("id")==proof[2])recovery="INTERACT_BOSS".equals(e.getString("recoveryKind",""))
                                &&Math.abs(e.getFloat("recoveryEnd")-e.getFloat("recoveryStarted")-1f)<.001f;
                    check(recovery,"actual original owner wire recovery");
                }
            }finally{server.close();auth.join(12000);}
            check(!auth.isAlive(),"actual native authority stopped");
            if(failure.get()!=null)throw new AssertionError(failure.get());
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];int seat=Integer.parseInt(args[1]);
            if(mode.equals("wire")){wire(seat);System.out.println("PASS native Geomancer wire seat="+seat);return;}
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-geomancer-native-"),"0.3.2fix1",1006);
            if(mode.startsWith("read")){
                com.watabou.utils.Bundle b;
                try(java.io.InputStream in=Files.newInputStream(Paths.get(args[2]))){b=com.watabou.utils.Bundle.read(in);}
                try(CoopGeneratedRun r=CoopGeneratedRun.restoreMiningDiagnostic(b.getBundle("room"))){
                    check(r.party.inputs().paused()&&boss(r).id()==b.getInt("boss")&&boss(r).pos==b.getInt("cell")
                            &&boss(r).coopActivated()&&boss(r).hasSapper()&&linked(r).id()==b.getInt("sapper")
                            &&boss(r).shielding()==b.getInt("shield"),"fresh JVM exact native armored boss and living sapper link");
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    if(mode.equals("read"))defeat(r,seat,true);
                    else{
                        boolean throwing=mode.contains("throw");
                        check(java.util.Arrays.equals(throwing?boss(r).coopThrowWarningCells():
                            boss(r).buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.GnollRockFall.class).warningCells(),
                            b.getIntArray("warning")),"original native pending boss warning restored");
                        resolveHazard(r,seat,throwing);
                    }
                }
            }else try(CoopGeneratedRun r=MiningGnollHazardSmoke.live(seat)){
                activate(r,seat);
                boolean hazard=mode.contains("throw")||mode.contains("fall"),throwing=mode.contains("throw");
                if(hazard)prepareHazard(r,seat,throwing);
                if(mode.startsWith("write")){
                    com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();b.put("room",r.checkpoint());b.put("boss",boss(r).id());
                    b.put("cell",boss(r).pos);b.put("sapper",linked(r).id());b.put("shield",boss(r).shielding());
                    if(hazard)b.put("warning",throwing?boss(r).coopThrowWarningCells():boss(r).buff(
                            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.GnollRockFall.class).warningCells());
                    try(java.io.OutputStream out=Files.newOutputStream(Paths.get(args[2]))){com.watabou.utils.Bundle.write(b,out);}
                }else if(hazard)resolveHazard(r,seat,throwing);
                else if(!mode.equals("activate"))defeat(r,seat,mode.equals("return"));
            }
            System.out.println("PASS native Geomancer "+mode+" seat="+seat);
        }
    }
    /** Native generated map fixture for actual desktop tap tests, not a
     * production entry flag. Every initial acceptance/mine action is native. */
    public static final class MiningBossUiSmoke {
        public static MiningUiSmoke.Fixture fixture(int owner,String mode)throws Exception{
            CoopGeneratedRun r=null;
            try{
                if(mode.equals("geomancer")){
                    r=MiningGnollHazardSmoke.live(owner);
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer m=MiningGeomancerSmoke.boss(r);
                    MiningGnollHazardSmoke.isolate(r,m);
                    MiningGeomancerSmoke.openDormant(r,owner);
                    MiningGeomancerSmoke.ready(r,owner,m);
                    r.party.inputs().invalidateWorldInput();
                    check(r.party.miningGeomancerId(r.party.heroes()[owner])==m.id()
                            &&r.party.miningGeomancerId(r.party.heroes()[1-owner])==-1,"actual generated owner pick capability");
                    return new MiningUiSmoke.Fixture(r,m.pos);
                }
                if(mode.equals("warning")){
                    r=MiningGnollHazardSmoke.live(owner);
                    MiningGeomancerSmoke.activate(r,owner);
                    MiningGeomancerSmoke.prepareHazard(r,owner,false);
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer m=MiningGeomancerSmoke.boss(r);
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.GnollRockFall pending=
                            m.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.GnollRockFall.class);
                    check(pending!=null,"actual scheduled native boss delayed warning");
                    int a=-1,b=-1;
                    for(int c:pending.warningCells())if(r.floor.passable[c]&&!r.floor.pit[c]&&r.floor.traps.get(c)==null&&Actor.findChar(c)==null){
                        if(a<0)a=c;else if(c!=a){b=c;break;}
                    }
                    check(a>=0&&b>=0,"actual native warned cells");
                    r.party.heroes()[owner].pos=a;r.party.heroes()[1-owner].pos=b;r.party.refreshVision();
                    for(int i=0;i<500;i++){
                        Actor due=r.driver.due();
                        if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null&&((Hero)due).paralysed==0)break;
                        check(m.buffs().contains(pending),"native pending warning has actual input boundary before resolution");
                        MiningGnollHazardSmoke.tick(r);
                    }
                    check(m.buffs().contains(pending)&&r.driver.due() instanceof Hero,"pending original warning retained");
                    r.party.inputs().invalidateWorldInput();
                    return new MiningUiSmoke.Fixture(r,a);
                }
                int quest=owner==0?1:2;
                if(mode.equals("enter")){
                    r=MiningBranchSmoke.prepareMain(owner,quest).run;
                    LevelTransition t=stair(r.floor,LevelTransition.Type.BRANCH_EXIT);
                    MiningBranchSmoke.placeMineStair(r,t);
                    r.party.inputs().invalidateWorldInput();
                    check(r.party.votedTransition()==null&&r.party.miningTransitionCell(r.party.heroes()[owner],t.cell())==t.cell(),"actual native ladder entry, no vote");
                    return new MiningUiSmoke.Fixture(r,t.cell());
                }
                check(mode.equals("return"),"known native mining graphical mode");
                r=quest==1?MiningCrystalSmoke.live(owner):MiningGnollHazardSmoke.live(owner);
                clearThreats(r);
                MiningTerrainSmoke.MiningCell ore=MiningTerrainSmoke.target(r,owner,Terrain.WALL_DECO,false);
                MiningTerrainSmoke.nativeMine(r,owner,ore,1f);
                check(MiningTerrainSmoke.held(r.party.heroes()[owner])==1&&!com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.bossBeaten(),
                        "actual native early return warning: one mined ore, no boss reward");
                LevelTransition t=stair(r.floor,LevelTransition.Type.BRANCH_ENTRANCE);
                MiningBranchSmoke.placeMineStair(r,t);MiningTerrainSmoke.untilSeat(r,owner);r.party.refreshVision();
                r.party.inputs().invalidateWorldInput();
                return new MiningUiSmoke.Fixture(r,t.cell());
            }catch(Throwable fail){if(r!=null)r.close();throw fail;}
        }
        public static void main(String[] args)throws Exception{
            int owner=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-mining-gl-fixture-"),"0.3.2fix1",1006);
            MiningUiSmoke.Fixture f=fixture(owner,mode);
            try(CoopGeneratedRun r=f.run){
                com.badlogic.gdx.utils.JsonValue a=MiningUiSmoke.wire(r,0),b=MiningUiSmoke.wire(r,1);
                if(mode.equals("geomancer")){
                    check(a.getString("renderFov").charAt(f.target)=='1'&&b.getString("renderFov").charAt(f.target)=='1',"real shared boss visible both");
                }else if(mode.equals("warning")){
                    for(com.badlogic.gdx.utils.JsonValue frame:new com.badlogic.gdx.utils.JsonValue[]{a,b}){
                        int seat=frame.getInt("slot",frame==a?0:1),cell=r.party.heroes()[seat].pos;boolean found=false;
                        com.badlogic.gdx.utils.JsonValue hazards=frame.get("hazards");
                        for(int i=0;i<hazards.size;i+=2)if(hazards.getInt(i)==cell&&(hazards.getInt(i+1)&CoopNativeProtocol.TERRAIN_COLLAPSE_WARNING)!=0)found=true;
                        check(found,"actual warning viewer at original cell");
                    }
                }else{
                    check(a.getInt("miningTransitionCell")==f.target&&b.getInt("miningTransitionCell")==f.target,"both native ladder capability");
                    vote(r,stair(r.floor,mode.equals("enter")?LevelTransition.Type.BRANCH_EXIT:LevelTransition.Type.BRANCH_ENTRANCE));
                    check(r.party.votedTransition()!=null&&r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED
                            &&Dungeon.branch==(mode.equals("enter")?1:0),"actual native fixture authentic two votes");
                    if(mode.equals("return"))check(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.completed()
                            &&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.favor==50,"real early return one ore/native 50 favor, no boss");
                }
            }
            System.out.println("PASS native graphical fixture "+mode+" seat="+owner);
        }
    }
    /** Ordinary physical gear and known native drinks in the actual generated
     * mine. Fixtures add equipment/stock and isolate unrelated enemies; all
     * equip, drink, recovery, effects, and wire commits are native authority actions. */
    public static final class MiningUtilitySmoke {
        static int handle(CoopGeneratedRun r,Hero h,Item item){
            return CoopItemTransferSmoke.handle(r,h,item);
        }
        static CoopWorldJournal.InventoryItem row(CoopGeneratedRun r,Hero h,Item item){
            int id=handle(r,h,item);
            for(CoopWorldJournal.InventoryItem inv:r.driver.journal().snapshot(r.party.slotOf(h)).inventory)
                if(inv.handle==id)return inv;
            throw new AssertionError("actual owner inventory projection");
        }
        static void ready(CoopGeneratedRun r,Hero h){MiningTerrainSmoke.untilSeat(r,r.party.slotOf(h));}
        static float action(CoopGeneratedRun r,Hero owner,Kind kind,int id,int quantity,boolean valid){
            ready(r,owner);
            int slot=r.party.slotOf(owner);Hero peer=r.party.heroes()[1-slot];
            float before=Actor.absoluteTime()+owner.cooldown(),other=Actor.absoluteTime()+peer.cooldown();
            long count=owner.actionSpendCount(),peerCount=peer.actionSpendCount();
            check(r.party.inputs().submit(slot,++seq,r.party.inputs().epoch(),kind,id,quantity),"submit actual "+kind);
            CoopFloorDriver.Result result=r.driver.advanceOne();
            check(result==(valid?CoopFloorDriver.Result.ADVANCED:CoopFloorDriver.Result.INVALID_ACTION),"native "+kind+" "+result);
            float spent=Actor.absoluteTime()+owner.cooldown()-before;
            check(Math.abs(Actor.absoluteTime()+peer.cooldown()-other)<.001f&&peer.actionSpendCount()==peerCount,
                    "mate's action clock unchanged for "+kind);
            if(valid)check(owner.actionSpendCount()>count&&spent>0,"actual native cost "+kind);
            else check(owner.actionSpendCount()==count&&Math.abs(spent)<.001f,"reject spends nothing "+kind);
            return spent;
        }
        static <T extends Item> T physical(Hero owner,T item){
            check(item.collect(owner.belongings.backpack)&&owner.belongings.backpack.contains(item),"exact physical test gear");
            return item;
        }
        static Potion stock(CoopGeneratedRun r,Hero owner,Potion item,boolean known){
            java.util.ArrayList<Item> existing=new java.util.ArrayList<>();
            for(Item old:owner.belongings)if(old.getClass()==item.getClass()&&owner.belongings.backpack.contains(old))existing.add(old);
            for(Item old:existing)old.detachAll(owner.belongings.backpack);
            item.quantity(2);
            check(item.collect(owner.belongings.backpack)&&owner.belongings.backpack.contains(item),"physical test potion stack");
            if(known){
                if(r.party.privateVision())r.party.learnType(owner,item.getClass());
                else item.identify();
                check(item.isKnown(),"native known bottle");
            }
            return item;
        }
        static void equip(CoopGeneratedRun r,Hero owner,Item gear,int slot){
            ready(r,owner);CoopWorldJournal.InventoryItem inv=row(r,owner,gear);
            check((inv.equipSlotMask&(1<<(slot-1)))!=0,"projected exact native equip capability");
            action(r,owner,Kind.EQUIP_ITEM,inv.handle,slot,true);
            check(CoopEquipment.slot(owner,gear)==slot&&owner.belongings.contains(gear),"exact gear physically equipped");
        }
        static void unequip(CoopGeneratedRun r,Hero owner,Item gear){
            ready(r,owner);CoopWorldJournal.InventoryItem inv=row(r,owner,gear);
            check(inv.unequipAllowed,"projected owner unequip capability");
            action(r,owner,Kind.UNEQUIP_ITEM,inv.handle,0,true);
            check(CoopEquipment.slot(owner,gear)==0&&owner.belongings.backpack.contains(gear),"same physical gear returned to pack");
        }
        static void gear(CoopGeneratedRun r,int seat,boolean mine){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            Item original=h.belongings.weapon,other=peer.belongings.weapon;
            Pickaxe pick=h.belongings.getItem(Pickaxe.class);
            check(pick!=null&&peer.belongings.getItem(Pickaxe.class)==null,"native unique quest pick");
            Shortsword sword=physical(h,new Shortsword());sword.level(2);
            int foreign=handle(r,h,sword);
            action(r,peer,Kind.EQUIP_ITEM,foreign,CoopEquipment.PRIMARY,false);
            equip(r,h,pick,CoopEquipment.PRIMARY);
            check(h.belongings.backpack.contains(original)&&peer.belongings.weapon==other,"native weapon swap keeps original physical weapon");
            if(mine)action(r,h,Kind.DROP_ITEM,handle(r,h,pick),1,false);
            equip(r,h,sword,CoopEquipment.PRIMARY);
            check(h.belongings.backpack.contains(pick)&&sword.trueLevel()==2&&peer.belongings.weapon==other,"unique pick and original gear remain owned");
            unequip(r,h,sword);
            if(mine)action(r,h,Kind.DROP_ITEM,handle(r,h,pick),1,false);
            equip(r,h,original,CoopEquipment.PRIMARY);
            Armor originalArmor=h.belongings.armor,peerArmor=peer.belongings.armor;
            BrokenSeal originalSeal=originalArmor.checkSeal();
            MailArmor armor=physical(h,new MailArmor());
            equip(r,h,armor,CoopEquipment.ARMOR);
            check(originalArmor.checkSeal()==originalSeal&&h.belongings.backpack.contains(originalArmor)
                    &&peer.belongings.armor==peerArmor,"native choice zero leaves the real seal and partner gear intact");
            unequip(r,h,armor);
            equip(r,h,originalArmor,CoopEquipment.ARMOR);
            RingOfHaste ring=physical(h,new RingOfHaste());ring.level(2);
            float base=RingOfHaste.speedMultiplier(h),mate=RingOfHaste.speedMultiplier(peer);
            for(int slot:new int[]{CoopEquipment.RING,CoopEquipment.MISC}){
                equip(r,h,ring,slot);
                check(RingOfHaste.speedMultiplier(h)>base&&RingOfHaste.speedMultiplier(peer)==mate,"actual native Haste ring only benefits its owner");
                unequip(r,h,ring);
                check(RingOfHaste.speedMultiplier(h)==base&&RingOfHaste.speedMultiplier(peer)==mate,"native ring unequip removes only owner buff");
            }
            if(mine){
                int id=handle(r,h,pick);
                action(r,h,Kind.DROP_ITEM,id,1,false);
                check(h.belongings.backpack.contains(pick),"mine never enables dropping the sole native quest tool");
            }
        }
        static void drink(CoopGeneratedRun r,Hero h,Potion pot){
            ready(r,h);CoopWorldJournal.InventoryItem inv=row(r,h,pot);
            check(inv.drinkAllowed&&pot.quantity()==2,"actual known available physical bottle projection");
            int peer=CoopItemTransferSmoke.count(r.party.heroes()[1-r.party.slotOf(h)],pot.getClass());
            float spend=action(r,h,Kind.DRINK_POTION,inv.handle,0,true);
            check(Math.abs(spend-1f)<.001f&&pot.quantity()==1&&h.belongings.backpack.contains(pot)
                    &&CoopItemTransferSmoke.count(r.party.heroes()[1-r.party.slotOf(h)],pot.getClass())==peer,
                    "one original bottle and one original turn, no peer consumption");
        }
        static void unknown(CoopGeneratedRun r,Hero h,Hero peer){
            Potion safe=null,unsafe=null;
            for(Potion sample:new Potion[]{new PotionOfPurity(),new PotionOfHaste(),new PotionOfInvisibility()})
                if(!r.party.knowsType(h,sample.getClass())){safe=stock(r,h,sample,false);break;}
            for(Potion sample:new Potion[]{new PotionOfLiquidFlame(),new PotionOfFrost(),new PotionOfToxicGas()})
                if(!r.party.knowsType(h,sample.getClass())){unsafe=stock(r,h,sample,false);break;}
            check(safe!=null&&unsafe!=null&&!r.party.knowsType(h,safe.getClass())&&!r.party.knowsType(h,unsafe.getClass()),
                    "two real unknown private bottle classes");
            r.party.learnType(peer,safe.getClass());r.party.learnType(peer,unsafe.getClass());
            for(Potion item:new Potion[]{safe,unsafe}){
                ready(r,h);CoopWorldJournal.InventoryItem inv=row(r,h,item);
                check(inv.knownType==null&&!inv.drinkAllowed,"unknown and mate-only knowledge have the same unavailable projection");
                action(r,h,Kind.DRINK_POTION,inv.handle,0,false);
                check(item.quantity()==2,"unknown bottle not consumed");
            }
            r.party.learnType(h,unsafe.getClass());ready(r,h);
            CoopWorldJournal.InventoryItem inv=row(r,h,unsafe);
            check(inv.knownType!=null&&!inv.drinkAllowed,"known unreviewed terrain effect stays closed");
            action(r,h,Kind.DRINK_POTION,inv.handle,0,false);
        }
        static void potions(CoopGeneratedRun r,int seat,boolean mine){
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            if(mine&&r.party.privateVision())unknown(r,h,peer);
            Potion strength=stock(r,h,new PotionOfStrength(),true);
            ready(r,h);
            int old=h.STR,other=peer.STR;
            action(r,peer,Kind.DRINK_POTION,handle(r,h,strength),0,false);
            drink(r,h,strength);
            check(h.STR==old+1&&peer.STR==other,"native permanent strength only actual drinker");
            Potion purity=stock(r,h,new PotionOfPurity(),true);
            drink(r,h,purity);
            check(h.buff(BlobImmunity.class)!=null&&peer.buff(BlobImmunity.class)==null,"native purity actual owner");
            Potion invis=stock(r,h,new PotionOfInvisibility(),true);
            drink(r,h,invis);
            check(h.buff(Invisibility.class)!=null&&h.invisible>0&&peer.buff(Invisibility.class)==null,"native invisibility actual owner");
            Potion haste=stock(r,h,new PotionOfHaste(),true);
            drink(r,h,haste);
            check(h.buff(Haste.class)!=null&&peer.buff(Haste.class)==null,"native haste actual owner");
            Potion healing=stock(r,h,new PotionOfHealing(),true);
            ready(r,h);h.HP=Math.max(1,h.HT/3);int hurt=h.HP;
            drink(r,h,healing);
            check(h.buff(Healing.class)!=null&&peer.buff(Healing.class)==null,"original delayed healing actor only actual owner");
            for(int i=0;h.HP<=hurt&&i<250;i++){
                Actor due=r.driver.due();
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                advance(r);
            }
            check(h.HP>hurt&&peer.buff(Healing.class)==null,"actual scheduled native healing progresses");
        }
        static void save(CoopGeneratedRun r,int seat,String file)throws Exception{
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            equip(r,h,h.belongings.getItem(Pickaxe.class),CoopEquipment.PRIMARY);
            Potion strength=stock(r,h,new PotionOfStrength(),true);int old=h.STR;
            drink(r,h,strength);check(h.STR==old+1,"original owner strength persisted");
            Potion healing=stock(r,h,new PotionOfHealing(),true);ready(r,h);h.HP=Math.max(1,h.HT/3);
            drink(r,h,healing);
            check(h.buff(Healing.class)!=null&&peer.buff(Healing.class)==null,"native healing pending at checkpoint");
            com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();
            b.put("room",r.checkpoint());b.put("owner",h.id());b.put("peer",peer.id());
            b.put("strength",h.STR);b.put("peerStrength",peer.STR);b.put("hp",h.HP);
            try(java.io.OutputStream out=Files.newOutputStream(Paths.get(file))){
                check(com.watabou.utils.Bundle.write(b,out),"real branch checkpoint");
            }
        }
        static void read(int seat,String file)throws Exception{
            com.watabou.utils.Bundle b;
            try(java.io.InputStream in=Files.newInputStream(Paths.get(file))){b=com.watabou.utils.Bundle.read(in);}
            try(CoopGeneratedRun r=CoopGeneratedRun.restoreMiningDiagnostic(b.getBundle("room"))){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
                check(Dungeon.branch==1&&r.party.miningDiagnostic()&&h.id()==b.getInt("owner")&&peer.id()==b.getInt("peer")
                        &&h.STR==b.getInt("strength")&&peer.STR==b.getInt("peerStrength"),"restored original owner, branch and permanent strength");
                check(h.belongings.weapon instanceof Pickaxe&&peer.belongings.getItem(Pickaxe.class)==null
                        &&CoopItemTransferSmoke.count(h,PotionOfStrength.class)==1
                        &&CoopItemTransferSmoke.count(h,PotionOfHealing.class)==1&&h.buff(Healing.class)!=null
                        &&peer.buff(Healing.class)==null,"exact pick slot, physical remaining stacks and private healing actor after JVM");
                for(int i=0;h.HP<=b.getInt("hp")&&i<250;i++){
                    Actor due=r.driver.due();
                    if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                    advance(r);
                }
                check(h.HP>b.getInt("hp"),"restored actual pending native heal executed");
                unequip(r,h,h.belongings.weapon);
                check(h.belongings.getItem(Pickaxe.class)!=null,"restored owner can unequip exact tool");
            }
        }
        static com.badlogic.gdx.utils.JsonValue wireRow(com.badlogic.gdx.utils.JsonValue f,String type) {
            if(f!=null)for(com.badlogic.gdx.utils.JsonValue row:f.get("inventory"))
                if(type.equals(row.getString("knownType","")))return row;
            return null;
        }
        static void reachWire(MiningBranchSmoke.WireSeat a,MiningBranchSmoke.WireSeat b,int seat)throws Exception{
            for(int i=0;i<20;i++){
                MiningBranchSmoke.waitWire(()->MiningBranchSmoke.stableWire(a,b)&&a.frame().getInt("dueSlot")>=0,a,b);
                if(a.frame().getInt("dueSlot")==seat)return;
                MiningBranchSmoke.WireSeat due=seat==0?b:a;
                long rev=due.frame().getLong("revision"),action=due.client.submit(Kind.WAIT,-1,0);
                check(action>=0,"actual other seat WAIT");
                MiningBranchSmoke.waitWire(()->due.ack(action)&&due.frame().getLong("revision")>rev,a,b);
            }
            throw new AssertionError("native wire decision never reached");
        }
        static void wire(int seat,int quest)throws Exception{
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.atomic.AtomicReference<Throwable> error=new java.util.concurrent.atomic.AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-mine-utility-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=MiningBranchSmoke.prepare(seat,quest,true).run){
                        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];Item other=peer.belongings.weapon;
                        Pickaxe pick=h.belongings.getItem(Pickaxe.class);Potion pot=stock(r,h,new PotionOfStrength(),true);
                        int strength=h.STR,peerStrength=peer.STR;
                        MiningUtilitySmoke.ready(r,h);r.party.inputs().invalidateWorldInput();
                        ready.countDown();server.serve(r);
                        check(h.belongings.weapon==pick&&peer.belongings.weapon==other&&h.STR==strength+1&&peer.STR==peerStrength
                                &&pot.quantity()==1&&h.belongings.backpack.contains(pot),"authenticated wire actual native equip and drink, exact authority identity");
                    }
                }catch(Throwable fail){error.set(fail);ready.countDown();server.close();}
            },"mining-utility-native-authority");authority.start();
            try{
                check(ready.await(45,java.util.concurrent.TimeUnit.SECONDS),"actual utility TCP fixture ready");
                if(error.get()!=null)throw new AssertionError(error.get());
                try(MiningBranchSmoke.WireSeat a=new MiningBranchSmoke.WireSeat(server.port(),0,t0);
                    MiningBranchSmoke.WireSeat b=new MiningBranchSmoke.WireSeat(server.port(),1,t1)){
                    MiningBranchSmoke.WireSeat actor=seat==0?a:b,other=seat==0?b:a;
                    reachWire(a,b,seat);
                    com.badlogic.gdx.utils.JsonValue pick=wireRow(actor.frame(),"Pickaxe");
                    check(pick!=null&&(pick.getInt("equipSlotMask")&1)!=0&&wireRow(other.frame(),"Pickaxe")==null,"exact wire owner-only pick");
                    long equip=actor.client.submit(Kind.EQUIP_ITEM,pick.getInt("handle"),CoopEquipment.PRIMARY);
                    check(equip>=0,"authenticated equip input");
                    MiningBranchSmoke.waitWire(()->actor.ack(equip)&&wireRow(actor.frame(),"Pickaxe")!=null
                            &&wireRow(actor.frame(),"Pickaxe").getInt("equippedSlot")==CoopEquipment.PRIMARY,a,b);
                    reachWire(a,b,seat);
                    com.badlogic.gdx.utils.JsonValue pot=wireRow(actor.frame(),"PotionOfStrength");
                    check(pot!=null&&pot.getBoolean("drinkAllowed")&&pot.getInt("quantity")==2,"authenticated known native drink button");
                    long dose=actor.client.submit(Kind.DRINK_POTION,pot.getInt("handle"),0);
                    check(dose>=0,"authenticated drink input");
                    MiningBranchSmoke.waitWire(()->actor.ack(dose)&&wireRow(actor.frame(),"PotionOfStrength")!=null
                            &&wireRow(actor.frame(),"PotionOfStrength").getInt("quantity")==1&&MiningBranchSmoke.stableWire(a,b),a,b);
                }
            }finally{server.close();authority.join(15000);}
            check(!authority.isAlive(),"native utility authority stopped");
            if(error.get()!=null)throw new AssertionError(error.get());
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];int seat=Integer.parseInt(args[1]),quest=Integer.parseInt(args[2]);
            if(mode.equals("wire")){wire(seat,quest);System.out.println("PASS actual mine utility TCP seat="+seat+" quest="+quest);return;}
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-mine-utility-"),"0.3.2fix1",1006);
            if(mode.equals("read"))read(seat,args[3]);
            else{
                // The native mining checkpoint restore diagnostic currently
                // admits shared vision only. Private direct and TCP modes are
                // separate exact tests; do not bypass the restore gate.
                boolean mine=!mode.equals("ordinary"),privateVision=mode.equals("private");
                MiningBranchSmoke.Fixture fixture=mine?MiningBranchSmoke.prepare(seat,quest,privateVision):MiningBranchSmoke.prepareMain(seat,quest);
                try(CoopGeneratedRun r=fixture.run){
                    check(Dungeon.branch==(mine?1:0)&&r.party.miningDiagnostic(),"actual generated branch fixture");
                    if(mode.equals("write"))save(r,seat,args[3]);
                    else{gear(r,seat,mine);potions(r,seat,mine);}
                }
            }
            System.out.println("PASS native mining utility "+mode+" seat="+seat+" quest="+quest);
        }
    }

}
