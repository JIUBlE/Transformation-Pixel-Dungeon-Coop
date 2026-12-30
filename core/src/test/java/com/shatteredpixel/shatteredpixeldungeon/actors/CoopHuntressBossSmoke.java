package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.levels.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.watabou.utils.Random;
import java.nio.file.*;
import java.util.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopFirstShopSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopDM300Smoke.event;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopDM300Smoke.safe;

/** Native generated Huntress route. Travel, positions and high health isolate mechanics;
 * original actor turns, hits, shield, plant state and level transitions run on authority. */
public final class CoopHuntressBossSmoke {
    public static long seed(){
        for(long i=123456789L;i<123457000L;i++){
            Random.pushGenerator(i+1000000L);int prison=Random.Int(2);Random.popGenerator();
            if(prison==1&&Dungeon.huntressBossForSeed(i))return i;
        }
        throw new AssertionError("natural Huntress route");
    }
    static HuntressBoss boss(CoopGeneratedRun r){
        for(Mob m:r.floor.mobs)if(m instanceof HuntressBoss)return (HuntressBoss)m;
        throw new AssertionError("actual native Huntress");
    }
    static HuntressBossLevel floor(CoopGeneratedRun r){return (HuntressBossLevel)r.floor;}
    static int gate(CoopGeneratedRun r){return r.floor.entrance()-6*r.floor.width();}
    static int trigger(CoopGeneratedRun r){return gate(r)-r.floor.width();}
    public static void prepare(CoopGeneratedRun r,int challenges){
        CoopDM300Smoke.travelToCaves(r,challenges);
        check(r.floor instanceof HuntressBossLevel,"actual Huntress floor");
    }
    static int side(CoopGeneratedRun r){
        int t=trigger(r);
        for(int off:new int[]{-1,1,-r.floor.width()})if(safe(r,t+off)&&floor(r).containsCombatCell(t+off))return t+off;
        throw new AssertionError("arena side");
    }
    public static int prepareNetwork(CoopGeneratedRun r){
        prepare(r,0);Hero[] h=r.party.heroes();
        moveFixture(r,h[0],side(r));moveFixture(r,h[1],gate(r));
        Actor.addDelayed(new Actor(){
            {actPriority=VFX_PRIO;}
            @Override protected boolean act(){
                for(Mob m:r.floor.mobs)if(m instanceof HuntressBoss){
                    m.damage(10000,h[1],DamageTag.PHYSICAL);
                    if(((HuntressBoss)m).phase()==HuntressBoss.Phase.WARDEN){Actor.remove(this);return true;}
                    break;
                }
                spend(TICK);return true;
            }
        },0);
        return trigger(r);
    }
    static void enter(CoopGeneratedRun r){
        Hero[] h=r.party.heroes();
        moveFixture(r,h[0],r.floor.entrance());moveFixture(r,h[1],gate(r));
        act(r,h[1],Kind.CELL,trigger(r));
        check(h[1].pos==trigger(r)&&!r.floor.locked,"secondary alone does not seal");
        moveFixture(r,h[0],side(r));
        act(r,h[1],Kind.CELL,gate(r));act(r,h[1],Kind.CELL,trigger(r));
        HuntressBoss b=boss(r);
        check(r.floor.locked&&r.floor.map[gate(r)]==Terrain.WALL&&Actor.findById(b.id())==b,"original gate and actor");
        for(Hero member:h)check(member.buff(LockedFloor.class)!=null,"both native lock timers");
        hud(r,b);
        System.out.println("PASS native Huntress waits for both and registers on secondary entrance");
    }
    static void hud(CoopGeneratedRun r,HuntressBoss b){
        for(int slot=0;slot<2;slot++){
            CoopWorldJournal.Frame f=r.driver.journal().snapshot(slot);
            check(f.boss!=null&&b.HP==f.boss.hp&&b.phase().name().equals(f.boss.huntressPhase),"same native boss phase");
            JsonValue j=new JsonReader().parse(CoopNativeProtocol.frame(f,true,r.party.inputs().lastSequence(slot))).get("boss");
            check(j.getString("galeState").equals(b.galeState().name())&&j.get("cell")==null&&j.get("markedPlantCell")==null,"public boss HUD no target coordinates");
            int[] masks=f.hazards();boolean[] vision=f.renderFov();
            for(int i=0;i<masks.length;i+=2)if((masks[i+1]&(16384|32768))!=0)check(vision[masks[i]],"hazard respects viewer FOV");
        }
    }
    static void hit(CoopGeneratedRun r,HuntressBoss b,Hero h){
        int hp=b.HP;CoopDM300Smoke.hit(r,b,h,10000);
        check(hp-b.HP>=0&&hp-b.HP<=30,"native cap on HP loss");
    }
    static void positionForGale(CoopGeneratedRun r,HuntressBoss b,Hero[] h){
        boolean[] visible=new boolean[r.floor.length()];
        r.floor.updateFieldOfView(b,visible);
        int near=-1,far=-1;
        for(int c=0;c<r.floor.length();c++)if(safe(r,c)&&floor(r).coopSealedCombatCell(c)){
            int d=r.floor.distance(b.pos,c);
            if(visible[c]&&d>=2&&d<=5&&new com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica(b.pos,c,
                    com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica.PROJECTILE).collisionPos==c)near=c;
            if(far==-1||(!visible[c]&&visible[far])||visible[c]==visible[far]&&d>r.floor.distance(b.pos,far))far=c;
        }
        check(near>=0&&far>=0&&near!=far,"native visible corridor");
        moveFixture(r,h[0],far);moveFixture(r,h[1],near);
    }
    static void aim(CoopGeneratedRun r){
        HuntressBoss b=boss(r);Hero[] h=r.party.heroes();
        // Put the secondary hero in a legal visible corridor near the actual boss.
        positionForGale(r,b,h);
        boolean targeted=false;
        // A legitimate short warning can be unable to fit two targets. Let
        // it resolve naturally and seek a later valid two-character corridor.
        for(int i=0;b.galeState()!=HuntressBoss.GaleState.AIMED||legalRay(r,b).length<2;i++){
            check(i<1200,"natural native gale aim, "+b.galeState());
            if(b.galeState()==HuntressBoss.GaleState.AIMED)
                check(b.coopGaleWarningCells().length>0,"actual co-op aim cannot be an empty ray");
            // A sniper can seek cover and break LOS. Keep the scripted target
            // looking for a real visible corridor, rather than waiting forever
            // behind the same cover. The boss's native cadence still runs.
            if(b.galeState()==HuntressBoss.GaleState.READY){
                boolean[] visible=new boolean[r.floor.length()];
                r.floor.updateFieldOfView(b,visible);
                if(!visible[h[1].pos]||r.floor.distance(b.pos,h[1].pos)<2)positionForGale(r,b,h);
            }
            next(r);targeted|=b.enemy()==h[1];
        }
        check(targeted,"native AI targets secondary");
        check(b.coopGaleWarningCells().length>0,"actual warning ray");
        hud(r,b);
        System.out.println("PASS natural Huntress AI targets second hero and aims original gale");
    }
    static int[] legalRay(CoopGeneratedRun r,HuntressBoss b){
        return Arrays.stream(b.coopGaleWarningCells()).filter(c->r.floor.insideMap(c)&&floor(r).coopSealedCombatCell(c)&&r.floor.passable[c]&&!r.floor.pit[c]&&
                (Actor.findChar(c)==null||r.party.contains(Actor.findChar(c)))).toArray();
    }
    static void fire(CoopGeneratedRun r){
        HuntressBoss b=boss(r);Hero[] h=r.party.heroes();
        int[] cells=legalRay(r,b);
        check(cells.length>=2,"two legal gale ray cells");
        int a=cells[0],d=cells[1];
        if(h[1].pos==a){a=cells[1];d=cells[0];}
        moveFixture(r,h[0],a);moveFixture(r,h[1],d);
        r.party.refreshVision();
        hud(r,b);
        for(int slot=0;slot<2;slot++)check(warning(r,slot,16384),"both see genuine warning");
        for(int i=0;b.galeState()==HuntressBoss.GaleState.AIMED;i++){
            check(i<100,"original gale fires");next(r);
        }
        check(h[0].buff(Cripple.class)!=null&&h[1].buff(Cripple.class)!=null,"original gale crosses both independent characters");
        check(b.coopGaleWarningCells().length==0,"warning clears");
        hud(r,b);
        System.out.println("PASS native aimed gale resolves against both players");
    }
    static void warden(CoopGeneratedRun r){
        HuntressBoss b=boss(r);Hero[] h=r.party.heroes();
        for(int i=0;b.phase()!=HuntressBoss.Phase.WARDEN;i++){
            check(i<30,"Warden threshold");hit(r,b,h[i%2]);
        }
        check(b.HP>0&&b.HP<=b.HT/2&&r.floor.locked&&!r.floor.plants.valueList().isEmpty(),"original Warden terrain");
        int hawks=0,tentacles=0;
        for(Mob m:r.floor.mobs){
            if(m instanceof HuntressBoss.DistractingHawk)hawks++;
            if(m instanceof HuntressBoss.HuntressTentacle)tentacles++;
            if(m instanceof HuntressBoss.DistractingHawk||m instanceof HuntressBoss.HuntressTentacle)
                check(Actor.findById(m.id())==m&&floor(r).coopSealedCombatCell(m.pos),
                        "native summons scheduled inside gate: "+m.getClass().getSimpleName()+" cell="+m.pos+" trigger="+trigger(r)+" registered="+(Actor.findById(m.id())==m));
        }
        check(hawks>0&&tentacles>0,"both summon types");
        Mob hawk=r.floor.mobs.stream().filter(m->m instanceof HuntressBoss.DistractingHawk).findFirst().get();
        boolean[] mask=r.floor.passable.clone();
        hawk.modifyPassable(mask);
        for(int c=0;c<mask.length;c++)if(mask[c])check(floor(r).coopSealedCombatCell(c),"hawk native passability stays inside gate");
        int hawkHP=hawk.HP;
        {
            CoopDM300Smoke.hit(r,hawk,h[0],10000);check(hawk.HP==hawkHP,"hawk first protected hit");
            CoopDM300Smoke.hit(r,hawk,h[1],10000);check(hawk.HP==hawkHP,"hawk second protected hit");
            CoopDM300Smoke.hit(r,hawk,h[0],10000);check(!hawk.isAlive()&&countAsh(r)==0,"hawk third hit dies without ash");
        }
        Mob tentacle=r.floor.mobs.stream().filter(m->m instanceof HuntressBoss.HuntressTentacle).findFirst().get();
        event(r,()->tentacle.damage(1,new Burning(),DamageTag.MAGICAL));
        check(Actor.findById(tentacle.id())==null&&countAsh(r)==0,"burning removes real tentacle without reward");
        hud(r,b);
        System.out.println("PASS original Warden threshold and native hawk/tentacle/plant allocation");
    }
    static void mark(CoopGeneratedRun r){
        HuntressBoss b=boss(r);
        for(int i=0;b.plantHuntState()!=HuntressBoss.PlantHuntState.SELECTED;i++){
            check(i<800,"mark native plant; state="+b.plantHuntState()+" native plants="+r.floor.plants.keyArray().length);
            // The Warden allocation and summon checks above already tested
            // generated plants. Native random movement can consume every plant
            // before this separate explicit mark/claim scenario starts.
            // Supply an isolated *real* seed only if none is reachable; leave
            // all selection, path checks, state transitions and claim to the boss.
            if(!floor(r).hasReachablePlant(b)){
                int candidate=-1;
                for(int c=0;c<r.floor.length();c++){
                    int d=com.watabou.utils.PathFinder.distance[c];
                    if(d>2&&d<Integer.MAX_VALUE&&safe(r,c)&&floor(r).coopSealedCombatCell(c)
                            &&r.floor.traps.get(c)==null&&r.floor.getTransition(c)==null&&r.floor.plants.get(c)==null){
                        candidate=c;if(d>=4&&d<=8)break;
                    }
                }
                check(candidate>=0,"controlled mark fixture has a reachable native planting cell");
                r.floor.plant(new com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Seed(),candidate);
                check(floor(r).hasReachablePlant(b),"actual seeded plant satisfies native reachability");
            }
            next(r);
        }
        check(r.floor.plants.get(b.markedPlantCell())!=null,"selected real plant");
        hud(r,b);
        System.out.println("PASS original plant hunt selects a reachable plant");
    }
    static void claim(CoopGeneratedRun r){
        HuntressBoss b=boss(r);
        int plant=b.markedPlantCell();
        HuntressBoss.WardenBoon expected=HuntressBoss.boonForPlant(r.floor.plants.get(plant));
        check(plant>=0&&r.floor.plants.get(plant)!=null&&Actor.findChar(plant)==null,"marked plant survives");
        event(r,()->b.move(plant,false));
        check(expected!=null&&r.floor.plants.get(plant)==null
                &&(b.activeBoon()==expected||expected==HuntressBoss.WardenBoon.FADELEAF),"real plant claimed, "+expected+" / "+b.activeBoon());
        hud(r,b);
        System.out.println("PASS native plant claim through occupyCell");
    }
    static void assertFadeleafPair(CoopGeneratedRun r,HuntressBoss b,Hero target,Hero bystander,
                                   int bossBefore,int targetBefore,int bystanderBefore,int previousDistance){
        check(bystander.pos==bystanderBefore&&target.pos!=targetBefore&&b.pos!=bossBefore
                &&r.floor.distance(b.pos,target.pos)>previousDistance&&target.pos!=bystander.pos&&b.pos!=target.pos
                &&b.pos!=bystander.pos&&Actor.findChar(b.pos)==b&&Actor.findChar(target.pos)==target
                &&floor(r).coopSealedCombatCell(b.pos)&&floor(r).coopSealedCombatCell(target.pos)
                &&r.floor.passable[b.pos]&&r.floor.passable[target.pos]&&!r.floor.pit[b.pos]&&!r.floor.pit[target.pos]
                &&r.floor.traps.get(b.pos)==null&&r.floor.traps.get(target.pos)==null,
                "only true target moved, original increased separation and legal distinct destinations"
                +" before="+bystanderBefore+"/"+targetBefore+"/"+bossBefore+" distance="+previousDistance
                +" after="+bystander.pos+"/"+target.pos+"/"+b.pos);
    }
    static void teleport(CoopGeneratedRun r){
        HuntressBoss b=boss(r);Hero[] h=r.party.heroes();
        int near=CoopTransitionSmoke.adjacent(r.floor,b.pos);
        moveFixture(r,h[1],near);
        int[] committed={-1,-1,-1};
        event(r,()->{
            b.aggro(h[1]);
            // The event may run after other due native actors. Capture
            // all positions at the exact authority transaction, not before
            // enqueueing the VFX actor; retain every original geometric check.
            int bossBefore=b.pos,targetBefore=h[1].pos,peerBefore=h[0].pos;
            int previousDistance=r.floor.distance(bossBefore,targetBefore);
            check(b.enemy()==h[1]&&r.party.life(1)==CoopParty.Life.ACTIVE&&h[1].isAlive(),
                    "original actual active targeted partner before teleport");
            check(floor(r).teleportBossAndHero(b),"actual Fadeleaf escape");
            assertFadeleafPair(r,b,h[1],h[0],bossBefore,targetBefore,peerBefore,previousDistance);
            committed[0]=b.pos;committed[1]=h[1].pos;committed[2]=h[0].pos;
        });
        check(b.pos==committed[0]&&h[1].pos==committed[1]&&h[0].pos==committed[2],
                "actual committed atomic positions unchanged when callback finishes");
        System.out.println("PASS native Fadeleaf teleports actual targeted partner");
    }

    /** Actual native target becomes downed at the authority callback, rather
     * than assigning life or asserting against a stale pre-event fixture. */
    public static final class FadeleafEligibilitySmoke {
        static boolean safeCell(CoopGeneratedRun r,int c){
            return safe(r,c)&&floor(r).coopSealedCombatCell(c)&&!r.floor.invalidHeroPos(c)
                    &&r.floor.traps.get(c)==null&&r.floor.plants.get(c)==null&&r.floor.heaps.get(c)==null;
        }
        static int near(CoopGeneratedRun r,int center){
            for(int c=0;c<r.floor.length();c++)if(safeCell(r,c)&&r.floor.adjacent(center,c))return c;
            throw new AssertionError("controlled native sealed arena nearby safe cell near "+center);
        }
        static void pair(CoopGeneratedRun r,HuntressBoss b,Hero target,Hero other){
            // Use the actual native boss's cell and non-colliding sealed
            // geometry, with two close eligible targets. No terrain edits.
            moveFixture(r,target,near(r,b.pos));
            moveFixture(r,other,near(r,b.pos));
            check(target.pos!=other.pos&&Actor.findChar(target.pos)==target&&Actor.findChar(other.pos)==other,
                    "actual native registered hero positions");
        }
        static void down(Hero h,CoopGeneratedRun r){
            // Real damage passes native Hero death checks and cooperative
            // rescue lifecycle. No fabricated life state or enemy alias.
            for(com.shatteredpixel.shatteredpixeldungeon.items.Item i:new java.util.ArrayList<>(h.belongings.backpack.items))
                if(i instanceof com.shatteredpixel.shatteredpixeldungeon.items.Ankh
                        &&((com.shatteredpixel.shatteredpixeldungeon.items.Ankh)i).isBlessed())i.detach(h.belongings.backpack);
            h.damage(Math.max(1000,h.HT*4),new com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap(),DamageTag.UNAVOIDABLE);
            int slot=r.party.slotOf(h);
            check(r.party.life(slot)==CoopParty.Life.DOWNED&&r.party.incapacitated(h)&&h.HP==0
                    &&Actor.findChar(h.pos)==h,"actual lethal native hit produces seated downed character, not spectator");
        }
        static void blockDowned(CoopGeneratedRun r,HuntressBoss b,Hero target,Hero other){
            int bc=b.pos,tc=target.pos,oc=other.pos;
            check(!floor(r).teleportBossAndTargetApart(b,target)
                    &&b.pos==bc&&target.pos==tc&&other.pos==oc,
                    "explicit downed target rejects both native moves atomically");
        }
        static void fallback(CoopGeneratedRun r,HuntressBoss b,Hero expired,Hero survivor){
            check(r.party.incapacitated(expired)&&r.party.life(r.party.slotOf(survivor))==CoopParty.Life.ACTIVE
                    &&survivor.isAlive(),"fallback only when another real member is active");
            int bc=b.pos,tc=survivor.pos,oc=expired.pos,d=r.floor.distance(bc,tc);
            check(floor(r).teleportBossAndHero(b),"real Fadeleaf selects active survivor after stale target");
            assertFadeleafPair(r,b,survivor,expired,bc,tc,oc,d);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fadeleaf-eligibility-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopGeneratedRun.start(seed(),HeroClass.WARRIOR,HeroClass.MAGE)){
                prepare(r,0);enter(r);aim(r);fire(r);warden(r);
                HuntressBoss b=boss(r);Hero target=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
                // Isolate this native transaction from later autonomous
                // plant interactions. Native Warden activation occurred above.
                Actor.rebaseCoopActor(b,1000);
                for(Mob m:r.floor.mobs)if(m!=b)Actor.rebaseCoopActor(m,1000);
                pair(r,b,target,peer);
                int[] committed={-1,-1,-1};
                event(r,()->{
                    b.aggro(target);
                    check(b.enemy()==target&&r.party.bothActive(),"actual target before authority eligibility change");
                    if("active".equals(mode)){
                        // Peer takes a real native move IN the same callback,
                        // before the teleport; it must not be moved again.
                        int old=peer.pos,step=near(r,old);
                        peer.move(step,false);
                        check(peer.pos==step&&peer.pos!=old&&Actor.findChar(step)==peer,"genuine peer move before transaction");
                        int bc=b.pos,tc=target.pos,oc=peer.pos,d=r.floor.distance(bc,tc);
                        check(floor(r).teleportBossAndHero(b),"actual chosen active target escape");
                        assertFadeleafPair(r,b,target,peer,bc,tc,oc,d);
                    }else{
                        down(target,r);
                        check(b.enemy()==target,"original stale targeted actor remains until native boss retarget");
                        blockDowned(r,b,target,peer);
                        if("both-down".equals(mode)){
                            down(peer,r);
                            int bc=b.pos,tc=target.pos,oc=peer.pos;
                            check(!floor(r).teleportBossAndHero(b)&&b.pos==bc&&target.pos==tc&&peer.pos==oc,
                                    "neither live seat available means no native teleport");
                        }else{
                            // Stale target is genuinely downed/registered. The
                            // only legal fallback is the living peer.
                            fallback(r,b,target,peer);
                            check(r.party.life(seat)==CoopParty.Life.DOWNED&&Actor.findChar(target.pos)==target,
                                    "downed body remains in original registered location");
                        }
                    }
                    committed[0]=b.pos;committed[1]=target.pos;committed[2]=peer.pos;
                });
                check(b.pos==committed[0]&&target.pos==committed[1]&&peer.pos==committed[2],"exact native transaction positions after callback");
                r.checkpoint();
            }
            System.out.println("PASS actual native Fadeleaf eligible fallback seat="+seat+" "+mode);
        }
    }

    static void finish(CoopGeneratedRun r,boolean downed){
        HuntressBoss b=boss(r);Hero[] h=r.party.heroes();
        for(int i=0;b.isAlive();i++){
            check(i<80,"boss death");
            if(downed&&b.HP<=30&&!r.party.incapacitated(h[1]))r.party.defeat(h[1]);
            hit(r,b,r.party.incapacitated(h[1])?h[0]:h[i%2]);
        }
        check(!r.floor.locked&&floor(r).ordinaryBossDefeated()&&countAsh(r)==1&&Actor.findById(b.id())==null,"actual kill one ash gate opens");
        check(r.floor.mobs.stream().noneMatch(m->m instanceof HuntressBoss.DistractingHawk||m instanceof HuntressBoss.HuntressTentacle),"all summons removed");
        for(Hero member:h)check(member.buff(LockedFloor.class)==null,"both unlocked");
        b.die(h[0]);check(countAsh(r)==1,"no duplicate reward");
        if(downed){
            check(r.party.life(1)==CoopParty.Life.DOWNED,"downed persists victory");
            moveFixture(r,h[0],CoopTransitionSmoke.adjacent(r.floor,h[1].pos));
            PotionOfHealing potion=new PotionOfHealing();potion.identify();
            check(potion.collect(h[0].belongings.backpack),"rescue potion");
            act(r,h[0],Kind.RESCUE,h[1].id());
            for(int i=0;r.party.life(1)!=CoopParty.Life.ACTIVE;i++){check(i<200,"rescue");next(r);}
        }
        CoopTransitionSmoke.clearThreats(r);
        for(int i=0;h[0].paralysed>0||h[1].paralysed>0||h[0].rooted||h[1].rooted||r.driver.recovery(0)!=null||r.driver.recovery(1)!=null;i++){check(i<200,"recovery");next(r);}
        descend(r);check(Dungeon.depth==16,"native next floor");
        System.out.println("PASS original Huntress true death, one ash, two unlocked heroes and D16");
    }
    public static void main(String[] args)throws Exception{
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-huntressboss-"),"0.3.2fix1",1006);
        String mode=args.length==0?"normal":args[0];
        if(mode.startsWith("read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[1]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                hud(r,boss(r));
                if(mode.equals("read-gale")){
                    check(boss(r).galeState()==HuntressBoss.GaleState.AIMED,"pending gale restored");fire(r);warden(r);mark(r);
                }else check(boss(r).plantHuntState()==HuntressBoss.PlantHuntState.SELECTED,"marked plant state restored");
                claim(r);teleport(r);finish(r,false);
            }return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(seed(),HeroClass.WARRIOR,HeroClass.MAGE)){
            prepare(r,mode.equals("challenge")?Challenges.STRONGER_BOSSES|Challenges.HARSH_ENVIRONMENT:0);
            enter(r);aim(r);
            if(!mode.equals("write-gale")){fire(r);warden(r);mark(r);}
            if(mode.startsWith("write")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[1]))){store.write(r.checkpoint());}
                System.out.println("PASS native Huntress checkpoint "+mode);return;
            }
            claim(r);teleport(r);finish(r,mode.equals("downed"));
        }
    }
}
