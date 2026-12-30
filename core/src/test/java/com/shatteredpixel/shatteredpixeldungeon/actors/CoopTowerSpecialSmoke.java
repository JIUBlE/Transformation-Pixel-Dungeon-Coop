package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.*;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import java.nio.file.Files;
import java.nio.file.Paths;

/** Scoped native Tower CHAOS/Fury diagnostics adapted from original isolated
 * author branches; no production tower admission. */
public final class CoopTowerSpecialSmoke {
    static void check(boolean b,String label){if(!b)throw new AssertionError(label);}

    /** Genuine original CHAOS floor; deterministic fixture RNG selects the
     * original event roll, never assigns the event or timer. Admission closed. */
    public static final class TowerChaosSmoke {
        public static com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel tower;
        public static com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController controller;
        public static CoopParty party;
        public static CoopFloorDriver driver;
        public static Wand[] wands=new Wand[2];
        public static int[] targets=new int[2];
        public static void generation(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.Event event)throws Exception {
            com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.selectedClass=HeroClass.WARRIOR;
            Dungeon.seed=5006L;Dungeon.daily=Dungeon.dailyReplay=false;Dungeon.customSeedText="";
            Dungeon.init();com.watabou.utils.Random.initCoopBase();
            Dungeon.branch=com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel.BRANCH;Dungeon.depth=2;
            Hero peer=new Hero();peer.enableIndependentQuickSlots();peer.live();
            HeroRandomizer.setupNewRun(peer,HeroClass.WARRIOR);HeroClass.WARRIOR.initHero(peer);
            tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel)Dungeon.newLevel();
            check(tower.feeling==com.shatteredpixel.shatteredpixeldungeon.levels.Level.Feeling.CHAOS
                    &&!(tower instanceof com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel),
                    "actual seeded original CHAOS normal floor");
            // The original native Random.element chooses the requested event
            // from its own four-entry distribution; no event field is edited.
            com.watabou.utils.Random.restoreCoopBase(((long)event.ordinal())<<46);
            Dungeon.installCoopInitialLevel(tower);
            Hero a=Dungeon.hero;int spawn=-1;
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int c=a.pos+off;
                if(free(c)){spawn=c;break;}
            }
            check(spawn>=0,"real companion arrival");
            peer.viewDistance=tower.viewDistance;party=CoopParty.attach(tower,a,peer,spawn);
            controller=tower.chaosController();
            check(controller!=null&&controller.event()==event&&controller.remaining()==50f
                    &&controller.energy()==0f&&!controller.optimized()&&Actor.findById(controller.id())==controller,
                    "actual native event roll and 50-turn clock expected="+event+" actual="+(controller==null?null:controller.event()));
            // Isolate unrelated (not admitted) Tower enemy AI during this
            // environmental mechanic; native spawner itself remains registered.
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:tower.mobs.toArray(new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob[0]))
                m.destroyWithoutRewards();
            for(Actor actor:Actor.all())if(actor instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MobSpawner)actor.postpone(100f);
            for(int s=0;s<2;s++){
                Hero h=party.heroes()[s];h.lvl=30;h.updateHT(true);h.HP=h.HT;
                Wand wand=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfDisintegration();
                wand.level(11);wand.identify(false);wand.cursed=false;wand.cursedKnown=true;
                check(wand.collect(h.belongings.backpack),"controlled actual identified physical wand");
                wand.curCharges=wand.maxCharges;wand.partialCharge=.25f;wands[s]=wand;
            }
            party.refreshVision();driver=new CoopFloorDriver(party);
            for(int s=0;s<2;s++){
                Hero h=party.heroes()[s];targets[s]=-1;
                for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                    int c=h.pos+off;if(free(c)&&wands[s].coopCanZap(h,c)){targets[s]=c;break;}
                }
                check(targets[s]>=0,"actual original legal ground wand target seat="+s);
            }
            readout(0f);
        }
        private static boolean free(int c){
            return tower.insideMap(c)&&tower.passable[c]&&!tower.pit[c]&&tower.traps.get(c)==null&&Actor.findChar(c)==null;
        }
        private static void readout(float energy){
            for(int s=0;s<2;s++){
                ChaosMagicEnergy b=party.heroes()[s].buff(ChaosMagicEnergy.class);
                check(b!=null&&b.target==party.heroes()[s]&&Math.abs(b.energy()-energy)<.001f,"actual separate owner energy buff "+s);
                boolean owned=false;
                for(CoopBuffDetails.Row row:driver.journal().snapshot(s).selfBuffDetails)
                    if(row.icon==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.WAND&&row.mode.equals(CoopBuffDetails.NATIVE)
                            &&row.metric.equals(com.shatteredpixel.shatteredpixeldungeon.messages.Messages.decimalFormat("#.##",energy))){owned=true;break;}
                check(owned,"actual native private readout metric seat="+s+" energy="+energy);
            }
        }
        private static void step(){
            Actor due=driver.due();check(due!=null,"real world scheduler");
            if(due instanceof Hero&&driver.recovery(party.slotOf((Hero)due))==null&&!party.incapacitated((Hero)due)){
                int s=party.slotOf((Hero)due);
                check(party.inputs().submit(s,party.inputs().lastSequence(s)+1,party.inputs().epoch(),Kind.WAIT,-1),"actual WAIT");
            }
            long epoch=party.inputs().epoch();
            CoopFloorDriver.Result result=driver.advanceOne();
            check(result==CoopFloorDriver.Result.ADVANCED
                    ||result==CoopFloorDriver.Result.NEED_INPUT&&party.inputs().epoch()!=epoch,"actual native scheduler "+due.getClass().getSimpleName()+" "+result);
        }
        private static void due(int seat){
            for(int n=0;n<5000;n++){
                if(driver.due()==party.heroes()[seat]&&driver.recovery(seat)==null)return;
                step();
            }
            throw new AssertionError("real due seat "+seat);
        }
        public static void charge(int first){
            float energy=0f;
            for(int i=0;i<2;i++){
                int s=i==0?first:1-first;
                Hero h=party.heroes()[s];Wand wand=wands[s],other=wands[1-s];
                due(s);
                driver.journal().snapshot(s);driver.journal().snapshot(1-s);
                int id=party.itemAccess().inventoryHandle(wand,h,s),wrong=party.itemAccess().inventoryHandle(other,party.heroes()[1-s],1-s);
                check(!party.canUtility(h,Kind.ZAP_WAND,wrong,targets[s]),"foreign wand never contributes energy");
                float charge=wand.curCharges+wand.partialCharge;int level=wand.buffedLvl();
                long previous=h.actionSpendCount();
                check(party.inputs().submit(s,party.inputs().lastSequence(s)+1,party.inputs().epoch(),Kind.ZAP_WAND,id,targets[s]),"real private wand input");
                CoopFloorDriver.Result result=driver.advanceOne();
                check(result==CoopFloorDriver.Result.ADVANCED
                        &&h.actionSpendCount()>previous&&h.coopCommerceSucceeded(),"actual physical owner wand cast result="+result+" spend="+h.actionSpendCount()+" previous="+previous+" success="+h.coopCommerceSucceeded()+" canzap="+wand.coopCanZap(h,targets[s])+" energy="+controller.energy()+" due="+driver.due());
                float used=charge-wand.curCharges-wand.partialCharge;
                check(Math.abs(used-1f)<.001f&&level==11,"native original exact wand charge+level");
                energy+=level+1f+used;
                check(Math.abs(controller.energy()-energy)<.001f&&Math.abs(controller.remaining()-(50f-Actor.absoluteTime()-Math.max(0,energy-25f)*.5f))<.001f,
                        "native actual shared energy and accelerated half-clock");
                readout(energy);
                System.out.println("PASS actual owner cast seat="+s+" energy="+controller.energy()+" remaining="+controller.remaining()+" t="+Actor.absoluteTime());
            }
            check(controller.optimized()&&controller.energy()==26f,"actual two independent casts replace event at threshold 25");
        }
        private static com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll testMob(int seat){
            Hero owner=party.heroes()[seat];int c=-1;
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){int p=owner.pos+off;if(free(p)){c=p;break;}}
            check(c>=0,"real free test enemy cell");
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll m=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll();
            m.HP=m.HT=10000;m.pos=c;m.state=m.PASSIVE;Actor.add(m);tower.mobs.add(m);m.postpone(100f);
            return m;
        }
        static void settle(boolean positive){
            settle(positive,positive?49.5f:50f);
        }
        static void settle(boolean positive,float t){
            for(int n=0;n<8000;n++){
                if(driver.due()==controller&&Math.abs(Actor.absoluteTime()+controller.cooldown()-t)<.001f)break;
                step();
            }
            check(driver.due()==controller&&Math.abs(Actor.absoluteTime()+controller.cooldown()-t)<.001f,"native exact expected event deadline "+t);
            // Fixtures of two real native mobs, placed immediately before
            // the resolving actor. This tests original mob effects without
            // replacing original event, clock, or any result.
            Hero a=party.heroes()[0],b=party.heroes()[1];int apart=-1;
            for(int c=0;c<tower.length();c++)if(free(c)&&tower.distance(a.pos,c)>10){apart=c;break;}
            check(apart>=0,"separated original mob targeting geometry");b.pos=apart;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll x=testMob(0),y=testMob(1);
            int ta=a.pointsInTalent(Talent.HEARTY_MEAL),tb=b.pointsInTalent(Talent.HEARTY_MEAL);
            party.refreshVision();
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&controller.resolving()&&controller.energy()==0f
                    &&Math.abs(Actor.absoluteTime()-t)<.001f,"actual original event commit at shared due time");
            readout(0f);
            switch(controller.event()){
                case TALENT:
                    if(positive){
                        for(Hero h:party.heroes())check(h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Revelation.RevelationBuff.class)!=null,"native Revelation each owner");
                        check(a.pointsInTalent(Talent.HEARTY_MEAL)==Math.min(ta+1,2)
                                &&b.pointsInTalent(Talent.HEARTY_MEAL)==Math.min(tb+1,2),"actual personal temporary talent effect");
                    }else for(Hero h:party.heroes()){
                        ChaosNegativeTalent n=h.buff(ChaosNegativeTalent.class);
                        boolean matched=false;for(Talent tal:Talent.values())if(n!=null&&n.matches(tal)&&h.pointsNegative(tal)>=2)matched=true;
                        check(matched&&n.cooldown()==200f,"native personal negative talent exact duration");
                    }
                    break;
                case SPAWNING:
                    if(positive)check(x.buff(Drowsy.class)!=null&&y.buff(Drowsy.class)!=null&&!controller.acceleratedSpawning(),"native mob sleep reward");
                    else check(controller.acceleratedSpawning()&&tower.respawnCooldown()==Math.max(5,Math.min(25,5*tower.mobCount())),"native accelerated respawn result");
                    break;
                case FURY:
                    if(positive)for(Hero h:party.heroes()){
                        check(h.buff(Invulnerability.class)!=null&&h.buff(Invulnerability.class).cooldown()==10f
                                &&h.buff(Recharging.class)!=null&&h.buff(Recharging.class).cooldown()==30f,"native personal invulnerability and recharge");
                    } else {
                        for(Char c:new Char[]{a,b,x,y})check(c.buff(ChaosMagicFury.class)!=null&&c.buff(ChaosMagicFury.class).cooldown()==50f,"original negative Fury buff installed");
                        check(x.buff(Amok.class)!=null&&y.buff(Amok.class)!=null,"native mob frenzy");
                        // Additional cursed attack effects are deliberately not
                        // claimed: they remain a separate branch admission blocker.
                    }
                    break;
                case FORESIGHT:
                    if(positive)for(Hero h:party.heroes()){
                        check(h.buff(GreaterHaste.class)!=null&&h.buff(ChaosShield.class)!=null
                                &&h.buff(ChaosShield.class).shielding()==50,"native personal 10 haste and 50 shield");
                    }else{
                        for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll m:new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll[]{x,y})
                            check(m.buff(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.PrecognitiveEye.MomentaryForesight.class)!=null
                                    &&m.buff(Haste.class)!=null&&m.buff(Haste.class).cooldown()==20f,"native mob foresight and haste");
                        check(x.isTargeting(a)&&y.isTargeting(b),"real nearest active hero target for each enemy");
                    }
                    break;
            }
            System.out.println("PASS actual native CHAOS "+controller.event()+" "+(positive?"reward":"negative effect installation")+" t="+Actor.absoluteTime());
        }
        private static int arrival(com.shatteredpixel.shatteredpixeldungeon.levels.Level floor){
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int c=Dungeon.hero.pos+off;
                if(floor.insideMap(c)&&floor.passable[c]&&!floor.pit[c]&&floor.traps.get(c)==null&&Actor.findChar(c)==null)return c;
            }
            throw new AssertionError("actual adjacent Tower companion arrival");
        }
        private static void revisit()throws Exception{
            while(Actor.absoluteTime()<2f)step();
            float left=controller.remaining(),energy=controller.energy();
            java.lang.reflect.Method leave=CoopParty.class.getDeclaredMethod("leaveFloor");leave.setAccessible(true);
            leave.invoke(party);
            Dungeon.depth=1;
            com.shatteredpixel.shatteredpixeldungeon.levels.Level other=Dungeon.newLevel();
            Dungeon.installCoopLevel(other,other.entrance());party.arriveOnFloor(other,arrival(other));
            check(!Actor.all().contains(controller)&&party.heroes()[0].buff(ChaosMagicEnergy.class)==null
                    &&party.heroes()[1].buff(ChaosMagicEnergy.class)==null,"real adjacent floor removes both readouts and retires current floor clock");
            leave.invoke(party);Dungeon.depth=2;Dungeon.installCoopLevel(tower,tower.entrance());party.arriveOnFloor(tower,arrival(tower));
            driver=new CoopFloorDriver(party);
            check(Actor.findById(controller.id())==controller&&controller.energy()==energy&&controller.remaining()==left
                    &&controller.optimized(),"actual retained chaos event, energy and fractional timer, no reset");
            readout(energy);settle(true,Actor.absoluteTime()+left);
            System.out.println("PASS native retained CHAOS floor after actual adjacent generation, exact half-step and both readouts");
        }
        private static void downed(){
            while(Actor.absoluteTime()<48f)step();
            Hero a=party.heroes()[0],b=party.heroes()[1];
            party.defeat(a);
            check(party.incapacitated(a)&&!party.incapacitated(b)
                    &&com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.active()==controller,"real surviving companion keeps floor clock");
            for(int n=0;n<2000&&!controller.resolving();n++)step();
            check(controller.resolving()&&Actor.absoluteTime()==49.5f&&a.buff(ChaosShield.class)==null
                    &&b.buff(ChaosShield.class)!=null&&b.buff(ChaosShield.class).shielding()==50,
                    "downed primary receives no reward, live companion actual native shield on exact due time");
            System.out.println("PASS native CHAOS reward resolves for surviving companion after primary downed");
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];
            com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.Event event=
                    com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.Event.valueOf(args[1]);
            boolean positive=Boolean.parseBoolean(args[2]);int first=Integer.parseInt(args[3]);java.nio.file.Path path=Paths.get(args[4]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-chaos-smoke-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("read")||mode.equals("resolved-read")){
                    try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                        com.watabou.utils.Bundle saved=store.read();Dungeon.restoreCoopGameBundle(saved.getBundle("game"));
                        Hero peer=(Hero)saved.get("peer");peer.enableIndependentQuickSlots();
                        tower=(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel)saved.get("floor");
                        java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,tower);
                        Dungeon.installCoopRestoredLevel(tower,peer);
                        party=CoopParty.restoreCheckpoint(tower,Dungeon.hero,peer,saved.getBundle("party"),saved.getBundle("schedule"),visited);
                        com.watabou.utils.Random.restoreCoopBase(saved.getLong("rng"));
                        driver=new CoopFloorDriver(party,null,saved.getBundle("driver"));controller=tower.chaosController();
                        check(controller.id()==saved.getInt("actor")&&Actor.findById(controller.id())==controller
                                &&Actor.absoluteTime()==saved.getFloat("now")&&controller.remaining()==saved.getFloat("left")
                                &&controller.energy()==saved.getFloat("energy")&&controller.event()==event&&controller.optimized()==positive,"exact original half-timer actor, RNG and energy across fresh JVM");
                        party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);
                        readout(controller.energy());
                        if(mode.equals("resolved-read")){
                            check(controller.resolving()&&controller.energy()==0f&&controller.remaining()==0f
                                    &&party.heroes()[0].buff(ChaosShield.class).shielding()==45
                                    &&party.heroes()[1].buff(ChaosShield.class).shielding()==43,"actual resolved native reward and changed owner shielding persisted");
                            float next=Actor.absoluteTime()+1f;
                            for(int n=0;n<2000&&controller.resolving();n++)step();
                            check(!controller.resolving()&&!controller.optimized()&&controller.remaining()==50f
                                    &&Actor.absoluteTime()==next&&party.heroes()[0].buff(ChaosShield.class).shielding()==45
                                    &&party.heroes()[1].buff(ChaosShield.class).shielding()==43,"native next cycle after one turn, no repeated reward on restore");
                            readout(0f);
                            System.out.println("PASS fresh JVM after actual resolved event, no reward replay and original next cycle");
                        }else settle(positive);
                    }
                }else{
                    generation(event);
                    if(positive)charge(first);
                    if(mode.equals("write")||mode.equals("resolved-write")){
                        if(mode.equals("resolved-write")){
                            check(positive&&event==com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.Event.FORESIGHT,"resolved diagnostic case");
                            settle(true);
                            check(party.heroes()[0].buff(ChaosShield.class).absorbDamage(5)==0
                                    &&party.heroes()[1].buff(ChaosShield.class).absorbDamage(7)==0,"controlled native shield absorption differentiates replay");
                        }else while(Actor.absoluteTime()<2f)step();
                        java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,tower);
                        com.watabou.utils.Bundle saved=new com.watabou.utils.Bundle();
                        saved.put("game",Dungeon.coopGameBundle());saved.put("peer",party.heroes()[1]);saved.put("floor",tower);
                        saved.put("party",party.checkpoint(visited));saved.put("schedule",Actor.coopSchedule());saved.put("driver",driver.checkpoint());
                        saved.put("rng",com.watabou.utils.Random.coopBaseState());saved.put("actor",controller.id());saved.put("now",Actor.absoluteTime());
                        saved.put("left",controller.remaining());saved.put("energy",controller.energy());
                        try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(saved);}
                        System.out.println("PASS actual "+(controller.resolving()?"resolved reward":"half-turn clock/energy")+" and both private buff checkpoint");
                    }else if(mode.equals("revisit")){revisit();}
                    else if(mode.equals("downed")){downed();}
                    else settle(positive);
                }
            }finally{
                if(party!=null)party.close();
                Actor.clear();Dungeon.hero=null;Dungeon.level=null;
            }
        }
    }
    /** Real native negative Fury followed by a physical cast, then the exact
     * deferred event on its own actor boundary. Only the RNG fixture is
     * controlled, using the original full-table selector, never a forced effect. */
    public static final class TowerFurySmoke {
        public static CoopParty party;
        public static CoopFloorDriver driver;
        public static Hero owner;
        public static Char target;
        public static int seat, aim;
        public static void prepare(int first) throws Exception {
            seat=first;
            TowerChaosSmoke.generation(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.Event.FURY);
            TowerChaosSmoke.settle(false);
            party=TowerChaosSmoke.party;driver=TowerChaosSmoke.driver;owner=party.heroes()[seat];
            TowerChaosSmoke.due(seat);
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:TowerChaosSmoke.tower.mobs)
                if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll&&Dungeon.level.adjacent(owner.pos,mob.pos)){
                    target=mob;break;
                }
            check(target!=null&&target.buff(ChaosMagicFury.class)!=null,"real native mob affected by Fury");
            aim=target.pos;owner.HP=Math.max(1,owner.HT/2);
            party.refreshVision();driver.journal().snapshot(seat);driver.journal().snapshot(1-seat);
            check(TowerChaosSmoke.wands[seat].coopCanZap(owner,aim),"real owner wand target after native Fury");
        }
        public static ChaosMagicFury.Deferred pending() {
            ChaosMagicFury.Deferred found=null;
            for(Actor a:Actor.all())if(a instanceof ChaosMagicFury.Deferred){
                check(found==null,"one native deferred action only");found=(ChaosMagicFury.Deferred)a;
            }
            return found;
        }
        public static void cast() {
            Wand w=TowerChaosSmoke.wands[seat];int handle=party.itemAccess().inventoryHandle(w,owner,seat);
            float charge=w.curCharges+w.partialCharge;long count=owner.actionSpendCount();int hp=target.HP;
            check(party.inputs().submit(seat,party.inputs().lastSequence(seat)+1,party.inputs().epoch(),Kind.ZAP_WAND,handle,aim),"physical actual owner input");
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&owner.coopCommerceSucceeded()
                    &&owner.actionSpendCount()==count+1&&Math.abs(w.curCharges+w.partialCharge-charge+1)<.001f
                    &&target.HP<hp,"actual physical wand, charge, damage and time");
            check(pending()!=null&&pending()==driver.due()&&pending().cooldown()==0,"real deferred VFX event due before any next actor");
            ChaosMagicFury.onCompletedCast(owner,owner.pos);
            check(pending()==driver.due(),"same action coalesces, cannot overwrite original target");
        }
        private static long nativeSeed(String choice,Char caster,int cell,boolean harmTarget) {
            com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica bolt=
                    new com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica(caster.pos,cell,
                            com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica.MAGIC_BOLT);
            for(long i=0;i<200000;i++){
                long state=(i*0x5DEECE66DL+17)&((1L<<48)-1);
                com.watabou.utils.Random.restoreCoopBase(state);
                if(com.watabou.utils.Random.Int(2)!=0){
                    if(choice.equals("NONE"))return state;
                    continue;
                }
                if(choice.equals("NONE"))continue;
                com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand.CursedEffect e;
                do{
                    e=com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand.randomValidEffect(null,caster,bolt,false);
                }while(e instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand.AbortRetryFail
                        ||e instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand.InterFloorTeleport);
                if(e.getClass().getSimpleName().equals(choice)
                        &&(!(choice.equals("HealthTransfer")||choice.equals("RandomTeleport")||choice.equals("BurnAndFreeze"))||(com.watabou.utils.Random.Int(2)==0)==harmTarget)){
                    com.watabou.utils.Random.restoreCoopBase(state);
                    return state;
                }
            }
            throw new AssertionError("cannot locate original native RNG fixture "+choice);
        }
        public static long arm(String choice) {
            long seed=nativeSeed(choice,owner,aim,true);com.watabou.utils.Random.restoreCoopBase(seed);
            return seed;
        }
        private static void resolve(String choice) {
            ChaosMagicFury.Deferred pending=pending();check(pending!=null&&driver.due()==pending,"actual due persisted event");
            float time=Actor.absoluteTime(),dueTime=owner.cooldown();
            long ownerSpend=owner.actionSpendCount(),otherSpend=party.heroes()[1-seat].actionSpendCount();
            int hp=owner.HP,targetHP=target.HP;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob alarmMob=target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob
                    ?(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)target:null;
            Object alarmBefore=alarmMob==null?null:alarmMob.state;
            long dealt=party.combatStats().run(seat).dealt,otherDealt=party.combatStats().run(1-seat).dealt;
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&pending()==null
                    &&Actor.absoluteTime()==time&&owner.cooldown()==dueTime
                    &&owner.actionSpendCount()==ownerSpend&&party.heroes()[1-seat].actionSpendCount()==otherSpend,
                    "one native deferred event, same time, no extra action");
            if(choice.equals("MassInvuln")){
                for(Char c:Actor.chars())if(c.isAlive()&&!party.incapacitated(c))
                    check(c.buff(Invulnerability.class)!=null&&c.buff(Invulnerability.class).cooldown()==10f
                            &&c.buff(Bless.class)!=null&&c.buff(Bless.class).cooldown()==Bless.DURATION,
                            "actual original mass reward affects each living actor");
            }else if(choice.equals("Levitate")){
                check(target.buff(Levitation.class)!=null&&target.buff(Levitation.class).cooldown()==Levitation.DURATION
                        &&target.flying&&owner.buff(Levitation.class)==null&&party.heroes()[1-seat].buff(Levitation.class)==null,
                        "actual target, not primary or teammate, gains native 20-turn flight");
            }else if(choice.equals("HealthTransfer")){
                int n=Dungeon.scalingDepth()*2;
                check(owner.HP==Math.min(owner.HT,hp+n/2)&&target.HP==targetHP-n
                        &&party.combatStats().run(seat).dealt==dealt+n&&party.combatStats().run(1-seat).dealt==otherDealt,
                        "actual native fixed heal and attributed magical damage");
            }else if(choice.equals("Alarm")){
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)target;
                try {
                    java.lang.reflect.Field goal=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob.class.getDeclaredField("target");
                    goal.setAccessible(true);
                    check(mob.state==(alarmBefore==mob.HUNTING||alarmBefore==mob.FLEEING?alarmBefore:mob.WANDERING)
                            &&goal.getInt(mob)==owner.pos,"native alarm beckons actual caster cell and preserves native hunting/fleeing semantics");
                } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
            }else if(choice.equals("NONE")){
                check(owner.HP==hp&&target.HP==targetHP
                        &&target.buff(Levitation.class)==null&&target.buff(Invulnerability.class)==null,
                        "actual failed native 50-percent roll consumes no effect or extra time");
            }
            System.out.println("PASS actual owner="+seat+" native "+choice+" deferred Fury at "+time+" no extra spend");
        }
        private static void write(java.nio.file.Path path,String choice)throws Exception {
            prepare(seat);cast();arm(choice);
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,Dungeon.level);
            com.watabou.utils.Bundle saved=new com.watabou.utils.Bundle();
            saved.put("game",Dungeon.coopGameBundle());saved.put("peer",party.heroes()[1]);saved.put("floor",Dungeon.level);
            saved.put("party",party.checkpoint(visited));saved.put("schedule",Actor.coopSchedule());saved.put("driver",driver.checkpoint());
            saved.put("rng",com.watabou.utils.Random.coopBaseState());saved.put("pending",pending().id());saved.put("target",target.id());
            saved.put("time",Actor.absoluteTime());saved.put("debt",owner.cooldown());
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(saved);}
            System.out.println("PASS saved exact native deferred actor with original due time");
        }
        private static void read(java.nio.file.Path path,String choice)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle saved=store.read();Dungeon.restoreCoopGameBundle(saved.getBundle("game"));
                Hero peer=(Hero)saved.get("peer");peer.enableIndependentQuickSlots();
                com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=(com.shatteredpixel.shatteredpixeldungeon.levels.Level)saved.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,floor);
                Dungeon.installCoopRestoredLevel(floor,peer);
                party=CoopParty.restoreCheckpoint(floor,Dungeon.hero,peer,saved.getBundle("party"),saved.getBundle("schedule"),visited);
                com.watabou.utils.Random.restoreCoopBase(saved.getLong("rng"));
                driver=new CoopFloorDriver(party,null,saved.getBundle("driver"));owner=party.heroes()[seat];target=(Char)Actor.findById(saved.getInt("target"));
                check(pending()!=null&&pending().id()==saved.getInt("pending")&&driver.due()==pending()
                        &&owner.cooldown()==saved.getFloat("debt")&&Actor.absoluteTime()==saved.getFloat("time"),
                        "fresh JVM exact native pending actor ID, due and owner time");
                party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);
                // Monster HP>native HT is an isolated fixture. Its actual
                // serialized health/debt must first survive unchanged.
                resolve(choice);
            }
        }
        private static void mobCaster() throws Exception {
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob=
                    (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)target;
            mob.state=mob.HUNTING;mob.aggro(owner);Buff.detach(mob,Amok.class);
            // Controlled defensive fixture guarantees a real native hit; do
            // not call ChaosMagicFury's notification as a replacement.
            java.lang.reflect.Field evasion=Hero.class.getDeclaredField("defenseSkill");evasion.setAccessible(true);evasion.setInt(owner,0);
            for(Hero h:party.heroes())Actor.rebaseCoopActor(h,1f);
            Actor.rebaseCoopActor(mob,0f);
            for(int i=0;i<100&&driver.due()!=mob;i++)TowerChaosSmoke.step();
            check(driver.due()==mob&&owner.isAlive(),"actual due native monster");
            int before=owner.HP;
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&owner.HP<before
                    &&pending()!=null&&driver.due()==pending(),"actual native enemy attack queues one Fury actor");
            long seed=nativeSeed("Levitate",mob,owner.pos,true);com.watabou.utils.Random.restoreCoopBase(seed);
            float time=Actor.absoluteTime(),mobDebt=mob.cooldown();long spend=owner.actionSpendCount();
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&pending()==null&&Actor.absoluteTime()==time
                    &&mob.cooldown()==mobDebt&&owner.actionSpendCount()==spend
                    &&owner.buff(Levitation.class)!=null&&owner.flying
                    &&party.heroes()[1-seat].buff(Levitation.class)==null,"actual mob-caster native levitation targets correct seat without spending hero action");
            System.out.println("PASS native monster attack and independently deferred curse against seat="+seat);
        }
        private static void friendlyRevocation(){
            Hero peer=party.heroes()[1-seat];
            // Actual opposing seat accepted only through the bilateral option.
            peer.pos=target.pos;
            ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)target).destroyWithoutRewards();
            target=peer;aim=peer.pos;party.refreshVision();
            for(int s=0;s<2;s++)check(party.inputs().submit(s,party.inputs().lastSequence(s)+1,party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1,0),"actual bilateral PVP vote");
            check(party.friendlyFire(),"both consent");
            driver.journal().snapshot(seat);driver.journal().snapshot(1-seat);
            cast();
            int hp=peer.HP,ownBefore=owner.HP;
            check(party.inputs().submit(1-seat,party.inputs().lastSequence(1-seat)+1,party.inputs().epoch(),Kind.FRIENDLY_FIRE_OFF,-1,0)
                    &&!party.friendlyFire(),"actual immediate PVP revocation before deferred actor");
            arm("HealthTransfer");
            float now=Actor.absoluteTime();
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&pending()==null&&Actor.absoluteTime()==now
                    &&peer.HP==hp&&owner.HP==Math.min(owner.HT,ownBefore+Dungeon.scalingDepth()),
                    "original fixed heal completes but harmful teammate transfer is blocked by current option");
            System.out.println("PASS real PVP revocation between physical and deferred native curse owner="+seat);
        }
        private static void depart()throws Exception{
            com.shatteredpixel.shatteredpixeldungeon.levels.Level old= Dungeon.level;
            java.lang.reflect.Method leave=CoopParty.class.getDeclaredMethod("leaveFloor");leave.setAccessible(true);
            leave.invoke(party);Dungeon.depth=1;
            com.shatteredpixel.shatteredpixeldungeon.levels.Level next=Dungeon.newLevel();
            Dungeon.installCoopLevel(next,next.entrance());party.arriveOnFloor(next,TowerChaosSmoke.arrival(next));
            check(pending()==null,"actual departure cancels floor-bound pending cell");
            leave.invoke(party);Dungeon.depth=2;Dungeon.installCoopLevel(old,old.entrance());party.arriveOnFloor(old,TowerChaosSmoke.arrival(old));
            check(pending()==null,"actual retained floor cannot replay discarded pending curse");
            System.out.println("PASS native floor departure and return have no deferred stale cell");
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0],choice=args[1];seat=Integer.parseInt(args[2]);java.nio.file.Path path=Paths.get(args[3]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fury-smoke-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("write"))write(path,choice);
                else if(mode.equals("read"))read(path,choice);
                else{
                    prepare(seat);
                    if(mode.equals("mob")) { mobCaster();return; }
                    if(mode.equals("revoke")) { friendlyRevocation();return; }
                    cast();
                    if(mode.equals("depart")) { depart();return; }
                    if(mode.equals("cancel")){
                        float time=Actor.absoluteTime();owner.buff(ChaosMagicFury.class).detach();
                        check(pending()==null&&Actor.absoluteTime()==time,"removed owner buff cancels exact pending effect, no damage or time");
                    }else if(mode.equals("downed")){
                        party.defeat(owner);float time=Actor.absoluteTime();
                        check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&pending()==null&&Actor.absoluteTime()==time,
                                "downed caster cancels queued effect before next actor");
                    }else{
                        arm(choice);resolve(choice);
                    }
                }
            }finally{
                if(party!=null)party.close();
                Actor.clear();Dungeon.hero=null;Dungeon.level=null;
            }
        }
    }

    public static final class TowerFuryExtraSmoke {
        private static Hero owner;
        private static Char victim,caster;
        private static CoopParty party;
        private static CoopFloorDriver driver;
        private static int seat;
        private static void prepare(int s)throws Exception{
            seat=s;TowerFurySmoke.prepare(s);
            owner=TowerFurySmoke.owner;victim=TowerFurySmoke.target;caster=owner;party=TowerFurySmoke.party;driver=TowerFurySmoke.driver;
        }
        private static void attack(boolean mob)throws Exception{
            if(!mob){TowerFurySmoke.cast();return;}
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)victim;
            caster=m;victim=owner;
            m.state=m.HUNTING;m.aggro(owner);Buff.detach(m,Amok.class);
            java.lang.reflect.Field evasion=Hero.class.getDeclaredField("defenseSkill");evasion.setAccessible(true);evasion.setInt(owner,0);
            for(Hero h:party.heroes())Actor.rebaseCoopActor(h,1f);
            Actor.rebaseCoopActor(m,0f);
            for(int i=0;i<100&&driver.due()!=m;i++)TowerChaosSmoke.step();
            check(driver.due()==m,"actual scheduled native monster");
            int hp=owner.HP;
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&owner.HP<hp
                    &&TowerFurySmoke.pending()!=null&&driver.due()==TowerFurySmoke.pending(),
                    "actual monster attack schedules Fury before the next actor");
        }
        private static void arm(String effect,boolean harmTarget){
            long seed=TowerFurySmoke.nativeSeed(effect,caster,victim.pos,harmTarget);
            com.watabou.utils.Random.restoreCoopBase(seed);
        }
        /** Compute the test-only initial native RNG state from the original
         * seven draws of the controlled physical Disintegration action. */
        public static long wireSeed(String effect,boolean harmTarget)throws Exception {
            Char c=TowerFurySmoke.owner,t=TowerFurySmoke.target;
            long seed=TowerFurySmoke.nativeSeed(effect,c,t.pos,harmTarget);
            for(int i=0;i<7;i++)seed=((seed-11)*246154705703781L)&((1L<<48)-1);
            return seed;
        }
        private static void settle(String effect,boolean harmTarget,boolean blocked){
            int beforeCaster=caster.pos,beforeVictim=victim.pos,beforeOther=party.heroes()[1-seat].pos;
            long spend0=party.heroes()[0].actionSpendCount(),spend1=party.heroes()[1].actionSpendCount();
            float now=Actor.absoluteTime();
            check(!ChaosMagicFury.resolvingFor(caster)
                    &&!ScrollOfTeleportation.teleportFuryForCoop(caster,victim)&&victim.pos==beforeVictim,
                    "external call cannot use the deferred permission");
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&TowerFurySmoke.pending()==null
                    &&!ChaosMagicFury.resolvingFor(caster)&&Actor.absoluteTime()==now
                    &&party.heroes()[0].actionSpendCount()==spend0&&party.heroes()[1].actionSpendCount()==spend1,
                    "actual deferred action consumes no extra physical time/action and releases its permission");
            if(effect.equals("SelfOoze")){
                Ooze a=caster.buff(Ooze.class),b=victim.buff(Ooze.class);
                check(a!=null&&(blocked?b==null:b!=null),"original radius around actual caster, including self, with live friendly option");
                for(Ooze ooze:new Ooze[]{a,b})if(ooze!=null){
                    check(caster instanceof Hero ? ooze.provenOwner()==caster&&ooze.provenFuryActor()==null
                            : ooze.provenOwner()==null&&ooze.provenFuryActor()==caster,
                            "actual native persistent curse source is not borrowed from primary");
                    check(ooze.iconTextDisplay().equals("20"),"native exact 20-turn ooze dose");
                }
                if(victim!=party.heroes()[1-seat])check(party.heroes()[1-seat].buff(Ooze.class)==null,"far peer unaffected by radius");
            }else{
                Char moved=harmTarget?victim:caster;
                if(blocked)check(caster.pos==beforeCaster&&victim.pos==beforeVictim,"revoked teammate teleport does not reroll onto self");
                else{
                    check(moved.pos!=(harmTarget?beforeVictim:beforeCaster)
                            &&(harmTarget?caster.pos==beforeCaster:victim.pos==beforeVictim)
                            &&Dungeon.level.insideMap(moved.pos)&&Dungeon.level.passable[moved.pos]&&!Dungeon.level.pit[moved.pos]
                            &&moved.buff(Roots.class)==null,"native selected recipient moved, other unchanged, roots removed");
                    if(moved instanceof Hero){
                        com.watabou.utils.PathFinder.buildDistanceMap(harmTarget?beforeVictim:beforeCaster,Dungeon.level.passable);
                        check(com.watabou.utils.PathFinder.distance[moved.pos]!=Integer.MAX_VALUE,"actual hero connected landing");
                    }
                }
                if(victim!=party.heroes()[1-seat])check(party.heroes()[1-seat].pos==beforeOther,"distant other seat unchanged");
            }
            System.out.println("PASS actual "+effect+" caster="+caster.getClass().getSimpleName()+" seat="+seat+" targetRoll="+harmTarget+" blocked="+blocked);
        }
        private static void pvp(String effect,boolean revokeAfter)throws Exception{
            Hero peer=party.heroes()[1-seat];
            peer.pos=victim.pos;
            ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)victim).destroyWithoutRewards();
            victim=peer;TowerFurySmoke.target=peer;TowerFurySmoke.aim=peer.pos;
            party.refreshVision();
            for(int s=0;s<2;s++)check(party.inputs().submit(s,party.inputs().lastSequence(s)+1,party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1,0),"actual two seats consent");
            driver.journal().snapshot(seat);driver.journal().snapshot(1-seat);
            TowerFurySmoke.cast();
            if(!revokeAfter)revoke();
            arm(effect,true);settle(effect,true,!revokeAfter);
            if(revokeAfter){
                check(effect.equals("SelfOoze"),"actual persistent dose case");
                Ooze dose=peer.buff(Ooze.class);check(dose!=null&&dose.provenOwner()==owner,"actual consent dose");
                revoke();
                check(dose.nextTurnDamage().length==0,"current option suppresses persistent hostile dose");
                int hp=peer.HP;
                tick(dose);
                check(peer.HP==hp,"actual scheduled revoked dose does not damage teammate");
                System.out.println("PASS revocation after original applied ooze suppresses actual damage tick");
            }
        }
        private static void revoke(){
            check(party.inputs().submit(1-seat,party.inputs().lastSequence(1-seat)+1,party.inputs().epoch(),Kind.FRIENDLY_FIRE_OFF,-1,0)
                    &&!party.friendlyFire(),"actual immediate option revocation");
        }
        private static void tick(Ooze dose){
            for(int i=0;i<1000&&driver.due()!=dose;i++)TowerChaosSmoke.step();
            check(driver.due()==dose&&driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native ooze scheduled tick");
        }
        private static void checkpoint(java.nio.file.Path path,boolean isMob,String effect,boolean harmTarget)throws Exception{
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,Dungeon.level);
            com.watabou.utils.Bundle saved=new com.watabou.utils.Bundle();
            saved.put("game",Dungeon.coopGameBundle());saved.put("peer",party.heroes()[1]);saved.put("floor",Dungeon.level);
            saved.put("party",party.checkpoint(visited));saved.put("schedule",Actor.coopSchedule());saved.put("driver",driver.checkpoint());
            saved.put("rng",com.watabou.utils.Random.coopBaseState());saved.put("caster",caster.id());saved.put("victim",victim.id());
            saved.put("casterCell",caster.pos);saved.put("victimCell",victim.pos);saved.put("time",Actor.absoluteTime());
            if(effect.equals("SelfOoze"))saved.put("dose",victim.buff(Ooze.class).id());
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(saved);}
            System.out.println("PASS checkpoint after actual effect, exact physical positions and native actor graph");
        }
        private static void restore(java.nio.file.Path path,String effect,boolean isMob)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle saved=store.read();Dungeon.restoreCoopGameBundle(saved.getBundle("game"));
                Hero peer=(Hero)saved.get("peer");peer.enableIndependentQuickSlots();
                com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=(com.shatteredpixel.shatteredpixeldungeon.levels.Level)saved.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,floor);
                Dungeon.installCoopRestoredLevel(floor,peer);
                party=CoopParty.restoreCheckpoint(floor,Dungeon.hero,peer,saved.getBundle("party"),saved.getBundle("schedule"),visited);
                com.watabou.utils.Random.restoreCoopBase(saved.getLong("rng"));
                driver=new CoopFloorDriver(party,null,saved.getBundle("driver"));owner=party.heroes()[seat];
                caster=Actor.findCharById(saved.getInt("caster"));victim=Actor.findCharById(saved.getInt("victim"));
                check(caster!=null&&victim!=null&&caster.pos==saved.getInt("casterCell")&&victim.pos==saved.getInt("victimCell")
                        &&Actor.absoluteTime()==saved.getFloat("time")&&TowerFurySmoke.pending()==null,
                        "fresh JVM exact physical effect positions and no replay");
                party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);
                TowerChaosSmoke.party=party;TowerChaosSmoke.driver=driver;
                if(effect.equals("SelfOoze")){
                    Ooze dose=victim.buff(Ooze.class);
                    check(dose!=null&&dose.id()==saved.getInt("dose")&&dose.iconTextDisplay().equals("20")
                            &&(isMob?dose.provenFuryActor()==caster&&dose.provenOwner()==null:dose.provenOwner()==caster),
                            "fresh JVM native persistent curse exact actor/source and duration");
                    int before=victim.HP;
                    long dealt=party.combatStats().run(seat).dealt,taken=party.combatStats().run(seat).taken;
                    long other=party.combatStats().run(1-seat).dealt;
                    tick(dose);
                    int loss=before-victim.HP;
                    check(loss>0&&party.combatStats().run(1-seat).dealt==other
                            &&(isMob?party.combatStats().run(seat).taken==taken+loss:party.combatStats().run(seat).dealt==dealt+loss),
                            "actual persisted native damage tick attributed to actual source, not primary seat; loss="+loss);
                }
                System.out.println("PASS fresh JVM actual "+effect+" source/positions and no replay seat="+seat+" mob="+isMob);
            }
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0],effect=args[1];seat=Integer.parseInt(args[2]);boolean isMob=Boolean.parseBoolean(args[3]),harmTarget=Boolean.parseBoolean(args[4]);
            java.nio.file.Path path=Paths.get(args[5]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fury-extra-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("read"))restore(path,effect,isMob);
                else{
                    prepare(seat);
                    if(mode.equals("revoke-before"))pvp(effect,false);
                    else if(mode.equals("revoke-after"))pvp(effect,true);
                    else{
                        attack(isMob);
                        if(effect.equals("RandomTeleport"))Buff.affect(harmTarget?victim:caster,Roots.class,5f);
                        arm(effect,harmTarget);
                        settle(effect,harmTarget,false);
                        if(mode.equals("write"))checkpoint(path,isMob,effect,harmTarget);
                    }
                }
            }finally{
                if(party!=null)party.close();
                Actor.clear();Dungeon.hero=null;Dungeon.level=null;
            }
        }
    }


    /** Native Tower healing stock is capped independently per physical backpack;
     * both ordinary co-op custody and failure/restart preserve exact units. */
    public static final class TowerPotionCustodySmoke {
        public static CoopParty party;
        public static CoopFloorDriver driver;
        public static int groundCell;
        private static final int LIMIT=TowerPotionRules.HEALING_LIMIT;
        private static final String SOURCE="controlled-tower-potion-custody";
        private static int count(Hero h){return TowerPotionRules.countHealing(h.belongings.backpack);}
        private static PotionOfHealing sourced(int n,String id){
            PotionOfHealing potion=new PotionOfHealing();potion.quantity(n);
            com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();potion.storeInBundle(b);
            b.put("generation_sources",new String[]{id});b.put("generation_source_first",new int[]{0});
            b.put("generation_source_quantity",new int[]{n});potion.restoreFromBundle(b);
            return potion;
        }
        private static void ranges(Item item,String source,int start,int length){
            boolean[] seen=new boolean[length];
            for(Item.GenerationSource range:item.generationSources())if(source.equals(range.id)){
                for(int u=range.first;u<range.first+range.quantity;u++){
                    check(u>=start&&u<start+length&&!seen[u-start],"exact original physical unit range");
                    seen[u-start]=true;
                }
            }
            for(boolean unit:seen)check(unit,"no missing source unit");
        }
        private static void add(Hero h,int target){
            int n=target-count(h);if(n>0)check(new PotionOfHealing().quantity(n).collect(h.belongings.backpack),"actual owner healing stock");
            check(count(h)==target,"actual per-owner stock");
        }
        private static void stripHealing(Hero h){
            for(Item i:new java.util.ArrayList<Item>(h.belongings.backpack.items))
                if(i.getClass()==PotionOfHealing.class)i.detachAll(h.belongings.backpack);
            check(count(h)==0,"controlled initial no healing stock");
        }
        private static int cleanCell(Hero h){
            for(int c=0;c<Dungeon.level.length();c++)if(Dungeon.level.insideMap(c)&&Dungeon.level.passable[c]
                    &&!Dungeon.level.pit[c]&&Dungeon.level.traps.get(c)==null&&Dungeon.level.heaps.get(c)==null
                    &&Actor.findChar(c)==null&&Dungeon.level.distance(h.pos,c)<=3)return c;
            throw new AssertionError("actual legal clean native Tower floor cell");
        }
        private static Item ground(){
            Heap heap=Dungeon.level.heaps.get(groundCell);
            check(heap!=null&&heap.type==Heap.Type.HEAP,"actual retained native physical heap");
            for(Item i:heap.items)if(i.getClass()==PotionOfHealing.class)return i;
            throw new AssertionError("actual physical healing remainder");
        }
        private static void setup(int seat,boolean full)throws Exception{
            TowerChaosSmoke.generation(com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController.Event.FORESIGHT);
            party=TowerChaosSmoke.party;driver=TowerChaosSmoke.driver;
            // Warrior normally starts with healing knowledge. The controlled
            // fixture uses the original unidentified state to audit that
            // its public pickup permission does not disclose the potion type.
            Potion.getKnown().remove(PotionOfHealing.class);
            Hero own=party.heroes()[seat],other=party.heroes()[1-seat];
            stripHealing(own);stripHealing(other);add(other,7);
            if(!full){
                com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier bag=new com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier();
                check(bag.collect(own.belongings.backpack),"actual physical owner nested potion bag");
                add(own,11);
                check(TowerPotionRules.countHealing(bag)==11,"native potion nested storage");
                com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier incoming=new com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier();
                check(new PotionOfHealing().quantity(3).collect(incoming),"unowned incoming physical bag");
                check(!TowerPotionRules.canCollectBag(incoming,own.belongings.backpack)
                        &&!new PotionOfHealing().quantity(3).collect(bag)
                        &&TowerPotionRules.canCollectBag(incoming,other.belongings.backpack),
                        "actual whole bag and recursive cap with correct seat");
            }else{
                // Native backpack slot capacity, not a fake failure flag.
                while(own.belongings.backpack.items.size()<own.belongings.backpack.capacity()){
                    Item filler=new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword();
                    check(filler.collect(own.belongings.backpack),"controlled physical full backpack");
                }
                check(!own.belongings.backpack.canHold(new PotionOfHealing()),"native backpack is full");
            }
            groundCell=cleanCell(own);own.pos=groundCell;
            // Both independently see the same actual heap.
            other.pos=cleanCell(own);party.refreshVision();
            Dungeon.level.drop(sourced(full?15:5,SOURCE),groundCell);party.refreshVision();
            frame(0);frame(1);
            check(ground().quantity()==(full?15:5),"original physical ground stack");
        }
        public static void networkFixture(int seat)throws Exception{setup(seat,false);}
        private static CoopWorldJournal.Frame frame(int seat){return driver.journal().snapshot(seat);}
        private static void action(int seat,Kind kind,int handle,int amount,boolean accepted){
            TowerChaosSmoke.due(seat);
            Hero owner=party.heroes()[seat];float before=Actor.absoluteTime()+owner.cooldown();
            check(party.inputs().submit(seat,party.inputs().lastSequence(seat)+1,party.inputs().epoch(),kind,handle,amount),
                    "actual submitted authority input");
            CoopFloorDriver.Result result=driver.advanceOne();
            check(result==(accepted?CoopFloorDriver.Result.ADVANCED:CoopFloorDriver.Result.INVALID_ACTION),
                    "actual native custody action "+kind+" accepted="+accepted+" got="+result);
            if(!accepted)check(Actor.absoluteTime()+owner.cooldown()==before,"rejected custody costs no owner time");
        }
        private static void partial(int seat)throws Exception{
            setup(seat,false);
            Hero own=party.heroes()[seat],other=party.heroes()[1-seat];Item original=ground();
            int handle=party.itemAccess().groundHandle(original,groundCell);
            check(party.canUtility(own,Kind.PICKUP_ITEM,handle,0),"actual own ground capability");
            check(!party.canUtility(other,Kind.PICKUP_ITEM,handle,0),"distant other seat cannot claim");
            action(seat,Kind.PICKUP_ITEM,handle,0,true);
            check(count(own)==LIMIT&&count(other)==7&&ground()==original&&original.quantity()==3,
                    "actual two accepted units and same physical three-unit remainder");
            ranges(original,SOURCE,2,3);
            Item picked=own.belongings.getItem(PotionOfHealing.class);
            ranges(picked,SOURCE,0,2);
            frame(0);frame(1);
            int newHandle=party.itemAccess().groundHandle(original,groundCell);
            check(handle!=newHandle,"quantity-bound old ground capability invalidated");
            check(frame(seat).player(seat).nextTime==frame(1-seat).player(seat).nextTime,"same authority clock in both viewers");
            action(seat,Kind.PICKUP_ITEM,handle,0,false);
            action(seat,Kind.PICKUP_ITEM,newHandle,0,false);
            check(count(own)==13&&original.quantity()==3,"full cap and replay preserve all units");
            PotionOfFrost ordinary=new PotionOfFrost();
            check(!ordinary.isKnown(),"actual unidentified non-healing Potion fixture");
            Dungeon.level.drop(ordinary,groundCell);frame(0);frame(1);
            int ordinaryHandle=party.itemAccess().groundHandle(ordinary,groundCell);
            check(party.canUtility(own,Kind.PICKUP_ITEM,ordinaryHandle,0),"same ordinary hidden Potion capability");
            action(seat,Kind.PICKUP_ITEM,ordinaryHandle,0,true);
            check(party.ownerOf(ordinary)==own&&count(own)==13&&ground()==original,
                    "other native Potion family unaffected by healing cap");
            // Test physical trade: actual owner drops a single source unit,
            // then the other seat may collect the whole shared remainder.
            int inventory=party.itemAccess().inventoryHandle(picked,own,seat);
            action(1-seat,Kind.DROP_ITEM,inventory,1,false);
            action(seat,Kind.DROP_ITEM,inventory,1,true);
            check(count(own)==12&&count(other)==7&&ground().quantity()==4,"native exact physical drop into heap");
            // Control only location, not pickup/collection, to make the test
            // short and avoid unrelated Tower movement/enemy admission.
            own.pos=cleanCell(own);other.pos=groundCell;party.refreshVision();frame(0);frame(1);
            int remainder=party.itemAccess().groundHandle(ground(),groundCell);
            action(1-seat,Kind.PICKUP_ITEM,remainder,0,true);
            check(count(own)==12&&count(other)==11&&Dungeon.level.heaps.get(groundCell)==null,
                    "actual teammate owns all four collected units, no duplication/deletion");
            System.out.println("PASS native partial pickup/full cap/replay and physical cross-seat handoff seat="+seat);
        }
        private static void full(int seat)throws Exception{
            setup(seat,true);
            Hero own=party.heroes()[seat],other=party.heroes()[1-seat];Item original=ground();
            int handle=party.itemAccess().groundHandle(original,groundCell);
            action(seat,Kind.PICKUP_ITEM,handle,0,false);
            check(ground()==original&&original.quantity()==15&&count(own)==0&&count(other)==7,
                    "failed partial native pickup restores exact quantity and identity");
            ranges(original,SOURCE,0,15);
            check(party.itemAccess().groundHandle(original,groundCell)==handle,"failed split leaves original capability");
            System.out.println("PASS full native backpack transactional rejection exact source units seat="+seat);
        }
        private static Hero peer(){
            Hero peer=new Hero();peer.enableIndependentQuickSlots();peer.live();
            HeroRandomizer.setupNewRun(peer,HeroClass.WARRIOR);HeroClass.WARRIOR.initHero(peer);
            return peer;
        }
        private static void init(){
            com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.selectedClass=HeroClass.WARRIOR;
            Dungeon.seed=5006L;Dungeon.daily=Dungeon.dailyReplay=false;Dungeon.customSeedText="";
            Dungeon.init();com.watabou.utils.Random.initCoopBase();
        }
        private static void enter(boolean solo)throws Exception{
            init();Dungeon.branch=0;Dungeon.depth=1;
            Hero a=Dungeon.hero,b=solo?null:peer();
            com.shatteredpixel.shatteredpixeldungeon.levels.Level first=Dungeon.newLevel();
            Dungeon.installCoopInitialLevel(first);
            if(!solo)party=CoopParty.attach(first,a,b,cleanCell(a));
            for(Hero h:solo?new Hero[]{a}:party.heroes()){
                stripHealing(h);
                com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier bag=new com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier();
                check(bag.collect(h.belongings.backpack),"native nested storage on ordinary floor");
                Item small=sourced(3,"entry-small-"+(h==a?0:1)),large=sourced(14,"entry-large-"+(h==a?0:1));
                // Separate physical stacks by direct controlled placement;
                // ordinary generated healing stacks normally merge.
                bag.items.add(small);bag.items.add(large);
                h.quickSlots().setSlot(0,small);h.quickSlots().setSlot(1,large);
                check(count(h)==17,"outside Tower cap not active");
            }
            if(solo){
                Actor.clear();Dungeon.level=null;
            }else{
                java.lang.reflect.Method leave=CoopParty.class.getDeclaredMethod("leaveFloor");leave.setAccessible(true);leave.invoke(party);
            }
            Dungeon.branch=com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel.BRANCH;Dungeon.depth=2;
            com.shatteredpixel.shatteredpixeldungeon.levels.Level next=Dungeon.newLevel();
            check(next instanceof com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel,"actual generated Tower floor");
            Dungeon.installCoopLevel(next,next.entrance());
            if(solo)TowerPotionRules.moveExcessToGround(a);else party.arriveOnFloor(next,cleanCell(a));
            for(Hero h:solo?new Hero[]{a}:party.heroes()){
                check(count(h)==13&&h.quickSlots().getItem(0)==null&&h.quickSlots().getItem(1)!=null,
                        "native overflow removed whole quickslot and preserved actual owner remainder");
                Heap heap=next.heaps.get(h.pos);check(heap!=null,"overflow dropped at actual owner arrival");
                int total=0;
                for(Item i:heap.items)if(i.getClass()==PotionOfHealing.class){
                    total+=i.quantity();ranges(i,"entry-small-"+(h==a?0:1),0,3);
                    ranges(i,"entry-large-"+(h==a?0:1),0,1);
                }
                check(total==4,"exact physical four excess at each actual owner location");
                check(!new PotionOfHealing().collect(h.belongings.backpack),"native cap after arrival");
            }
            System.out.println("PASS actual native "+(solo?"solo":"dual")+" Tower arrival, per-owner quickslots and conserved overflow");
        }
        private static void checkpoint(java.nio.file.Path path,int seat)throws Exception{
            setup(seat,false);Hero owner=party.heroes()[seat];
            action(seat,Kind.PICKUP_ITEM,party.itemAccess().groundHandle(ground(),groundCell),0,true);
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();
            visited.put(Dungeon.depth,Dungeon.level);com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();
            b.put("game",Dungeon.coopGameBundle());b.put("peer",party.heroes()[1]);b.put("floor",Dungeon.level);
            b.put("party",party.checkpoint(visited));b.put("schedule",Actor.coopSchedule());b.put("driver",driver.checkpoint());
            b.put("rng",com.watabou.utils.Random.coopBaseState());b.put("cell",groundCell);
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(b);}
            System.out.println("PASS checkpoint exact physical owner + remainder seat="+seat);
        }
        private static void restore(java.nio.file.Path path,int seat)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle b=store.read();Dungeon.restoreCoopGameBundle(b.getBundle("game"));
                Hero peer=(Hero)b.get("peer");peer.enableIndependentQuickSlots();
                com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=(com.shatteredpixel.shatteredpixeldungeon.levels.Level)b.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();
                visited.put(Dungeon.depth,floor);Dungeon.installCoopRestoredLevel(floor,peer);
                party=CoopParty.restoreCheckpoint(floor,Dungeon.hero,peer,b.getBundle("party"),b.getBundle("schedule"),visited);
                com.watabou.utils.Random.restoreCoopBase(b.getLong("rng"));driver=new CoopFloorDriver(party,null,b.getBundle("driver"));
                groundCell=b.getInt("cell");party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);
                TowerChaosSmoke.party=party;TowerChaosSmoke.driver=driver;frame(0);frame(1);
                Hero own=party.heroes()[seat];Item held=own.belongings.getItem(PotionOfHealing.class);
                check(count(own)==13&&count(party.heroes()[1-seat])==7&&ground().quantity()==3,
                        "fresh JVM exact owner totals and ground remainder");
                ranges(held,SOURCE,0,2);ranges(ground(),SOURCE,2,3);
                action(seat,Kind.PICKUP_ITEM,party.itemAccess().groundHandle(ground(),groundCell),0,false);
                check(ground().quantity()==3&&count(own)==13,"actual restarted authority still caps without deletion");
                System.out.println("PASS fresh JVM exact physical provenance and continued native cap seat="+seat);
            }
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];int seat=Integer.parseInt(args[1]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-tower-custody-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("partial"))partial(seat);
                else if(mode.equals("full"))full(seat);
                else if(mode.equals("enter"))enter(false);
                else if(mode.equals("solo"))enter(true);
                else if(mode.equals("write"))checkpoint(Paths.get(args[2]),seat);
                else if(mode.equals("read"))restore(Paths.get(args[2]),seat);
                else throw new AssertionError("unknown mode");
            }finally{if(party!=null)party.close();}
        }
    }


    /** Exact native BurnAndFreeze coin, true deferred actor source, six
     * splash-only bottles and food/Thief inventory mutation. */
    public static final class TowerFuryBurnFreezeSmoke {
        private static CoopParty party;
        private static CoopFloorDriver driver;
        private static Hero owner;
        private static Char caster,victim,burn,freeze;
        private static int seat;
        private static Item held;
        private static boolean potion,meat,thief;
        private static void prepare(int first,boolean mob,boolean burnTarget,String type)throws Exception{
            seat=first;TowerFuryExtraSmoke.prepare(seat);party=TowerFuryExtraSmoke.party;driver=TowerFuryExtraSmoke.driver;
            owner=TowerFuryExtraSmoke.owner;caster=TowerFuryExtraSmoke.caster;victim=TowerFuryExtraSmoke.victim;
            thief=type.startsWith("thief-");
            if(thief){
                check(!mob&&!burnTarget,"native actual Thief is freeze target");
                int cell=victim.pos;
                ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)victim).destroyWithoutRewards();
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief t=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief();
                t.pos=cell;t.HP=t.HT=10000;t.state=t.PASSIVE;Actor.add(t);Dungeon.level.mobs.add(t);t.postpone(100f);
                Buff.affect(t,ChaosMagicFury.class,20f);
                TowerFurySmoke.target=t;TowerFurySmoke.aim=cell;TowerFuryExtraSmoke.victim=t;victim=t;
                type=type.substring(6);
            }
            if(mob){Char before=caster;caster=victim;victim=before;}
            burn=burnTarget?victim:caster;freeze=burnTarget?caster:victim;
            potion=!"none".equals(type)&&!"meat".equals(type);
            meat="meat".equals(type);
            if(freeze instanceof Hero){
                Hero h=(Hero)freeze;
                // Keep the real native top-level candidate list controlled
                // without changing the effect selector or native detach logic.
                for(Item item:new java.util.ArrayList<Item>(h.belongings.backpack.items))
                    if(!item.unique&&(item instanceof Potion||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat))
                        item.detachAll(h.belongings.backpack);
                if(potion||meat){
                    held=meat?new com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat():bottle(type);
                    held.quantity(2);check(held.collect(h.belongings.backpack)&&h.belongings.backpack.items.contains(held),"real top-level native candidate");
                }
            }else if(thief){
                held=meat?new com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat():bottle(type);
                ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief)freeze).item=held;
            }else check(!potion&&!meat,"no original inventory on normal Gnoll");
            party.refreshVision();driver.journal().snapshot(0);driver.journal().snapshot(1);
        }
        private static Potion bottle(String name)throws Exception{
            return (Potion)Class.forName("com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOf"+name)
                    .getDeclaredConstructor().newInstance();
        }
        private static void cast(boolean mob,boolean burnTarget)throws Exception{
            TowerFuryExtraSmoke.attack(mob);
            check(caster==TowerFuryExtraSmoke.caster&&victim==TowerFuryExtraSmoke.victim,"actual scheduled caster/impact identity");
            if(potion&&freeze instanceof Hero&&!held.unique)Buff.affect(freeze,Ooze.class).set(20f);
            check(driver.due()==TowerFurySmoke.pending(),"actual deferred actor remains next after controlled splash witness");
            TowerFuryExtraSmoke.arm("BurnAndFreeze",burnTarget);
        }
        private static void resolve(boolean blockedBurn,boolean blockedFreeze){
            long s0=party.heroes()[0].actionSpendCount(),s1=party.heroes()[1].actionSpendCount();
            float time=Actor.absoluteTime();
            check(!ChaosMagicFury.resolvingFor(caster)&&!Frost.coopFuryFreezeAllowed(freeze,caster),
                    "external caller cannot use deferred native inventory permission");
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&TowerFurySmoke.pending()==null
                    &&Actor.absoluteTime()==time&&!ChaosMagicFury.resolvingFor(caster)
                    &&party.heroes()[0].actionSpendCount()==s0&&party.heroes()[1].actionSpendCount()==s1,
                    "actual native deferred event zero extra action or world time");
            Burning fire=burn.buff(Burning.class);Frost ice=freeze.buff(Frost.class);
            check(blockedBurn?fire==null:fire!=null&&fire.responsibleChar(burn)==caster
                    &&fire.iconTextDisplay().equals("8"),"exact selected native burn recipient, source and 8-turn duration");
            check(blockedFreeze?ice==null:ice!=null&&Math.abs(ice.cooldown()-Frost.DURATION*freeze.resist(Frost.class))<.001f
                    &&freeze.paralysed>0,"exact selected native freeze recipient and actual control timer");
            if(held!=null){
                if(thief){
                    Item now=((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief)freeze).item;
                    check(meat?now instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio:now==null,
                            "actual native Thief carried item frozen exactly once");
                }else if(!blockedFreeze){
                    Hero h=(Hero)freeze;
                    if(held.unique)check(h.belongings.backpack.contains(held)&&held.quantity()==2,
                            "native unique strength resources protected from inventory freeze");
                    else check(h.belongings.backpack.contains(held)&&held.quantity()==1,"exact one native physical top-level unit frozen");
                    if(potion&&!held.unique)check(h.buff(Ooze.class)==null,"actual original splash clears ooze, not just deleting bottle");
                    if(meat)check(h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio.class)!=null,
                            "actual original mystery meat conversion");
                }else check(held.quantity()==2,"blocked teammate freeze retains both inventory units");
            }
            check(party.heroes()[1-seat]==burn||party.heroes()[1-seat]==freeze
                    ||party.heroes()[1-seat].buff(Burning.class)==null&&party.heroes()[1-seat].buff(Frost.class)==null,
                    "unrelated seat unaffected");
            System.out.println("PASS original BurnAndFreeze caster="+caster.getClass().getSimpleName()+" seat="+seat
                    +" burn="+burn.getClass().getSimpleName()+" freeze="+freeze.getClass().getSimpleName()+" held="+(held==null?"none":held.getClass().getSimpleName()));
        }
        private static void checkpoint(java.nio.file.Path path)throws Exception{
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,Dungeon.level);
            com.watabou.utils.Bundle saved=new com.watabou.utils.Bundle();
            saved.put("game",Dungeon.coopGameBundle());saved.put("peer",party.heroes()[1]);saved.put("floor",Dungeon.level);
            saved.put("party",party.checkpoint(visited));saved.put("schedule",Actor.coopSchedule());saved.put("driver",driver.checkpoint());
            saved.put("rng",com.watabou.utils.Random.coopBaseState());saved.put("caster",caster.id());saved.put("burn",burn.id());saved.put("freeze",freeze.id());
            saved.put("burnId",burn.buff(Burning.class).id());saved.put("iceId",freeze.buff(Frost.class).id());
            saved.put("iceTime",freeze.buff(Frost.class).cooldown());saved.put("time",Actor.absoluteTime());
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(saved);}
            System.out.println("PASS checkpoint actual native burn/frozen actor identities and state");
        }
        private static void restore(java.nio.file.Path path,boolean mob)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle saved=store.read();Dungeon.restoreCoopGameBundle(saved.getBundle("game"));Hero peer=(Hero)saved.get("peer");peer.enableIndependentQuickSlots();
                com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=(com.shatteredpixel.shatteredpixeldungeon.levels.Level)saved.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,floor);
                Dungeon.installCoopRestoredLevel(floor,peer);party=CoopParty.restoreCheckpoint(floor,Dungeon.hero,peer,saved.getBundle("party"),saved.getBundle("schedule"),visited);
                com.watabou.utils.Random.restoreCoopBase(saved.getLong("rng"));driver=new CoopFloorDriver(party,null,saved.getBundle("driver"));
                caster=Actor.findCharById(saved.getInt("caster"));burn=Actor.findCharById(saved.getInt("burn"));freeze=Actor.findCharById(saved.getInt("freeze"));
                Burning fire=burn.buff(Burning.class);Frost ice=freeze.buff(Frost.class);
                check(fire!=null&&fire.id()==saved.getInt("burnId")&&fire.responsibleChar(burn)==caster
                        &&ice!=null&&ice.id()==saved.getInt("iceId")&&ice.cooldown()==saved.getFloat("iceTime")
                        &&TowerFurySmoke.pending()==null&&Actor.absoluteTime()==saved.getFloat("time"),
                        "fresh JVM native exact persistent caster, fire, Frost control and no replay");
                party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);TowerChaosSmoke.party=party;TowerChaosSmoke.driver=driver;
                for(int i=0;i<1000&&driver.due()!=fire;i++)TowerChaosSmoke.step();
                check(driver.due()==fire,"actual native first persistent tick");
                int hp=burn.HP;long dealt=party.combatStats().run(seat).dealt,taken=party.combatStats().run(seat).taken;
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual scheduled persistent burning tick");
                int loss=hp-burn.HP;
                check(loss>0&&(mob?party.combatStats().run(seat).taken==taken+loss:party.combatStats().run(seat).dealt==dealt+loss),
                        "actual native persistent burning damage attributed to original hostile source, loss="+loss);
                System.out.println("PASS fresh JVM true persistent burning source/tick seat="+seat+" mob="+mob);
            }
        }
        public static long networkFixture(int s)throws Exception{
            prepare(s,false,true,"Healing");
            return TowerFuryExtraSmoke.wireSeed("BurnAndFreeze",true);
        }
        private static void pvp(int first,boolean burnTarget,boolean revoke)throws Exception{
            prepare(first,false,burnTarget,"none");
            Hero peer=party.heroes()[1-seat];peer.pos=victim.pos;
            ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)victim).destroyWithoutRewards();
            victim=peer;TowerFurySmoke.target=peer;TowerFurySmoke.aim=peer.pos;TowerFuryExtraSmoke.victim=peer;
            burn=burnTarget?peer:owner;freeze=burnTarget?owner:peer;
            // Force only a controlled real two-unit physical candidate on
            // the peer so that a revoked freeze cannot eat a private potion.
            if(!burnTarget){
                held=new PotionOfHealing().quantity(2);
                check(held.collect(peer.belongings.backpack),"actual peer inventory fixture");
                potion=true;
            }
            party.refreshVision();driver.journal().snapshot(0);driver.journal().snapshot(1);
            for(int s=0;s<2;s++)check(party.inputs().submit(s,party.inputs().lastSequence(s)+1,party.inputs().epoch(),Kind.FRIENDLY_FIRE_ON,-1,0),"actual mutual consent");
            TowerFurySmoke.cast();TowerFuryExtraSmoke.arm("BurnAndFreeze",burnTarget);
            if(revoke)check(party.inputs().submit(1-seat,party.inputs().lastSequence(1-seat)+1,party.inputs().epoch(),Kind.FRIENDLY_FIRE_OFF,-1,0),"live option revoke");
            // potion splash assertion only when the controlled ooze is present.
            if(!burnTarget&&!revoke)Buff.affect(peer,Ooze.class).set(20f);
            resolve(revoke&&burnTarget,revoke&&!burnTarget);
            if(burnTarget&&!revoke){
                Burning fire=peer.buff(Burning.class);
                check(fire!=null&&fire.responsibleChar(peer)==owner,"native applied peer burning originally consented");
                check(party.inputs().submit(1-seat,party.inputs().lastSequence(1-seat)+1,party.inputs().epoch(),Kind.FRIENDLY_FIRE_OFF,-1,0),"actual revoke after applied burn");
                for(int i=0;i<1000&&driver.due()!=fire;i++)TowerChaosSmoke.step();
                check(driver.due()==fire,"actual previously applied native fire tick");
                int hp=peer.HP;
                check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED&&peer.HP==hp&&peer.buff(Burning.class)==null,
                        "revoked consent stops actual persistent damage and fire inventory tick");
            }
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];seat=Integer.parseInt(args[1]);boolean mob=Boolean.parseBoolean(args[2]),burnTarget=Boolean.parseBoolean(args[3]);String type=args[4];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fury-burn-freeze-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("read"))restore(Paths.get(args[5]),mob);
                else if(mode.equals("pvp"))pvp(seat,burnTarget,Boolean.parseBoolean(type));
                else{
                    prepare(seat,mob,burnTarget,type);cast(mob,burnTarget);
                    if(mode.equals("pending")){
                        boolean rejected=false;
                        try{driver.advanceOne();}catch(IllegalStateException ex){rejected=ex.getMessage().contains("Unadapted native Tower Fury Frost inventory");}
                        check(rejected&&freeze.buff(Frost.class)==null&&burn.buff(Burning.class)==null&&held.quantity()==2,
                                "unreviewed original candidate diagnosed without subset reroll or mutation");
                        System.out.println("PASS explicit hazard gate blocker, no replacement selection");
                    }else{
                        resolve(false,false);
                        if(mode.equals("write"))checkpoint(Paths.get(args[5]));
                    }
                }
            }finally{if(party!=null)party.close();}
        }
    }


    /** Real native Fury Frost selects the original Purity bottle, including
     * its actual connected radius-three clearing and special EternalFire
     * global extinguish. No cast, healing, or private inventory shortcuts. */
    public static final class TowerFuryPuritySmoke {
        private static CoopParty party;
        private static CoopFloorDriver driver;
        public static int center,near,far,potionImage;
        private static int seat;
        private static void seed() {
            party=TowerFuryBurnFreezeSmoke.party;driver=TowerFuryBurnFreezeSmoke.driver;
            center=TowerFuryBurnFreezeSmoke.freeze.pos;
            com.watabou.utils.PathFinder.buildDistanceMap(center,com.watabou.utils.BArray.not(Dungeon.level.solid,null),3);
            near=far=-1;
            for(int c=0;c<Dungeon.level.length();c++)if(Dungeon.level.insideMap(c)&&Dungeon.level.passable[c]
                    &&!Dungeon.level.pit[c]&&Actor.findChar(c)==null){
                if(com.watabou.utils.PathFinder.distance[c]==3&&near<0)near=c;
                if(com.watabou.utils.PathFinder.distance[c]==Integer.MAX_VALUE&&Dungeon.level.distance(center,c)>6&&far<0)far=c;
            }
            check(near>=0&&far>=0,"actual connected radius edge and actual distant native ground cell");
            Hero own=party.heroes()[seat],other=party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(ToxicGas.seedFromCast(center,5,own));
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(ToxicGas.seedFromCast(near,7,own));
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(ToxicGas.seedFromCast(far,11,other));
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(Freezing.seedFromCast(near,4,own));
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(Freezing.seedFromCast(far,6,other));
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(Fire.seedFromCast(near,2,own));
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(Fire.seedFromCast(far,3,other));
            // The original EternalFire.clear extinguishes its entire wall
            // when one affected cell is selected, including outside radius.
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(Blob.seed(near,1,
                    com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire.class));
            com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(Blob.seed(far,1,
                    com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire.class));
            check(Blob.volumeAt(center,ToxicGas.class)==5&&Blob.volumeAt(near,ToxicGas.class)==7
                    &&Blob.volumeAt(far,ToxicGas.class)==11,"actual native gas input values");
            party.refreshVision();driver.journal().snapshot(0);driver.journal().snapshot(1);
        }
        private static void verify(boolean thief){
            Hero other=party.heroes()[1-seat];
            ToxicGas gas=(ToxicGas)Dungeon.level.blobs.get(ToxicGas.class);
            Freezing cold=(Freezing)Dungeon.level.blobs.get(Freezing.class);
            Fire fire=(Fire)Dungeon.level.blobs.get(Fire.class);
            check(gas!=null&&cold!=null&&fire!=null
                    &&gas.cur[center]==0&&gas.cur[near]==0&&gas.provenOwnerAt(center)==null&&gas.provenOwnerAt(near)==null
                    &&cold.cur[near]==0&&fire.cur[near]==0&&cold.provenOwnerAt(near)==null&&fire.provenOwnerAt(near)==null,
                    "actual Purity clears center/radius boundary and stale provenance");
            check(gas.cur[far]==11&&cold.cur[far]==6&&fire.cur[far]==3
                    &&gas.provenOwnerAt(far)==other&&cold.provenOwnerAt(far)==other&&fire.provenOwnerAt(far)==other,
                    "native ordinary blobs outside connected radius retained in exact other-seat custody");
            check(Blob.volumeAt(near,com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire.class)==0
                    &&Blob.volumeAt(far,com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire.class)==0,
                    "native special EternalFire whole-wall extinction preserved outside radius");
            check(gas.volume==java.util.Arrays.stream(gas.cur).sum()&&cold.volume==java.util.Arrays.stream(cold.cur).sum()
                    &&fire.volume==java.util.Arrays.stream(fire.cur).sum(),"actual native volume conservation after clearance");
            check(new PotionOfPurity().isKnown(),"original visible Purity shatter identifies potion");
            Char freeze=Actor.findChar(center);check(freeze!=null&&freeze.buff(Frost.class)!=null&&freeze.buff(BlobImmunity.class)==null,
                    "native actual Frost plus shatter, not drinking or granting immunity");
            if(thief)check(((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief)freeze).item==null,"actual native Thief potion gone once");
            else{
                Hero h=(Hero)freeze;Item item=h.belongings.getItem(PotionOfPurity.class);
                check(item!=null&&item.quantity()==1,"native one real bottle retained, never two consumed");
            }
            System.out.println("PASS original connected radius Purity clears true owned gas/cold/fire, retains far owner, native EternalFire whole wall");
        }
        private static void prepare(int first,boolean mob,boolean thief)throws Exception{
            seat=first;TowerFuryBurnFreezeSmoke.prepare(seat,mob,!mob&&!thief,thief?"thief-Purity":"Purity");
            party=TowerFuryBurnFreezeSmoke.party;driver=TowerFuryBurnFreezeSmoke.driver;
            check(!new PotionOfPurity().isKnown(),"native Purity starts unidentified in physical fixture");
        }
        public static long networkFixture(int first)throws Exception{
            prepare(first,false,false);seed();
            // Controlled initial hazard deadlines ensure the physical wand
            // precedes the first diffusion tick in either scheduler seat.
            // Native Fury, item draw, Purity clear and later actors remain real.
            for(Blob b:Dungeon.level.blobs.values())if(b instanceof ToxicGas||b instanceof Fire||b instanceof Freezing
                    ||b instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire)
                Actor.rebaseCoopActor(b,Math.max(1f,TowerFurySmoke.owner.cooldown()+1f));
            potionImage=TowerFuryBurnFreezeSmoke.held.image;
            check(driver.due()==TowerFurySmoke.owner,"actual native original caster still due before physical input");
            return TowerFuryExtraSmoke.wireSeed("BurnAndFreeze",true);
        }
        private static void save(java.nio.file.Path path)throws Exception{
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,Dungeon.level);
            com.watabou.utils.Bundle saved=new com.watabou.utils.Bundle();saved.put("game",Dungeon.coopGameBundle());saved.put("peer",party.heroes()[1]);saved.put("floor",Dungeon.level);
            saved.put("party",party.checkpoint(visited));saved.put("schedule",Actor.coopSchedule());saved.put("driver",driver.checkpoint());
            saved.put("rng",com.watabou.utils.Random.coopBaseState());saved.put("center",center);saved.put("near",near);saved.put("far",far);
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(saved);}
        }
        private static void restore(java.nio.file.Path path)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle saved=store.read();Dungeon.restoreCoopGameBundle(saved.getBundle("game"));Hero peer=(Hero)saved.get("peer");peer.enableIndependentQuickSlots();
                com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=(com.shatteredpixel.shatteredpixeldungeon.levels.Level)saved.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,floor);
                Dungeon.installCoopRestoredLevel(floor,peer);party=CoopParty.restoreCheckpoint(floor,Dungeon.hero,peer,saved.getBundle("party"),saved.getBundle("schedule"),visited);
                com.watabou.utils.Random.restoreCoopBase(saved.getLong("rng"));driver=new CoopFloorDriver(party,null,saved.getBundle("driver"));
                center=saved.getInt("center");near=saved.getInt("near");far=saved.getInt("far");
                check(TowerFurySmoke.pending()==null,"no repeated native Fury clearing after restart");verify(false);
                System.out.println("PASS fresh JVM exact cleared/remaining native hazards and persistent seat source");
            }
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];seat=Integer.parseInt(args[1]);boolean mob=Boolean.parseBoolean(args[2]),thief=Boolean.parseBoolean(args[3]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fury-purity-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("read"))restore(Paths.get(args[4]));
                else{
                    prepare(seat,mob,thief);TowerFuryBurnFreezeSmoke.cast(mob,!mob&&!thief);seed();
                    check(driver.due()==TowerFurySmoke.pending(),"actual deferred event precedes independent hazard evolution");
                    TowerFuryBurnFreezeSmoke.resolve(false,false);verify(thief);
                    if(mode.equals("write"))save(Paths.get(args[4]));
                }
            }finally{if(party!=null)party.close();}
        }
    }


    /** Original Fury bottle RNG, persistent cloud and native effect ticks.
     * Signed actor IDs remain private authority provenance, not wire data. */
    public static final class TowerFuryGasSmoke {
        private static CoopParty party;
        private static CoopFloorDriver driver;
        private static Char caster,target;
        private static OwnedCloud gas;
        public static int center,potionImage;
        private static int seat;
        private static String name;
        private static Class<? extends OwnedCloud> type(){
            return "ToxicGas".equals(name)?ToxicGas.class:"ParalyticGas".equals(name)?ParalyticGas.class:ConfusionGas.class;
        }
        private static void prepare(int first,boolean mob,boolean thief,String bottle)throws Exception{
            seat=first;name=bottle;TowerFuryBurnFreezeSmoke.prepare(seat,mob,!mob&&!thief,thief?"thief-"+name:name);
            party=TowerFuryBurnFreezeSmoke.party;driver=TowerFuryBurnFreezeSmoke.driver;
            caster=TowerFuryBurnFreezeSmoke.caster;target=TowerFuryBurnFreezeSmoke.freeze;
            center=target.pos;potionImage=TowerFuryBurnFreezeSmoke.held.image;
            OwnedCloud prior=type().cast(Dungeon.level.blobs.get(type()));
            // Isolate one original starting cloud in this controlled fixture.
            // Generated distant existing gases are not part of this source;
            // separate real mixed-source evolution is tested below.
            if(prior!=null)prior.fullyClear();
            // The native generated ToxicGasRoom has independent repeating
            // vents which would introduce unrelated environmental sources
            // during a provenance-only test. Stop those in the fixture;
            // native source mixing is then exercised explicitly.
            if(type()==ToxicGas.class){
                Blob vent=Dungeon.level.blobs.get(com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ToxicGasRoom.ToxicGasSeed.class);
                if(vent!=null)vent.fullyClear();
            }
            check(!TowerFuryBurnFreezeSmoke.held.isIdentified()&&!newBottleKnown(),"original unknown native physical bottle");
        }
        private static boolean newBottleKnown()throws Exception{
            return TowerFuryBurnFreezeSmoke.bottle(name).isKnown();
        }
        private static void resolve(boolean mob,boolean thief)throws Exception{
            TowerFuryBurnFreezeSmoke.cast(mob,!mob&&!thief);
            boolean failed=false;
            try{ToxicGas.seedFromFury(center,1,caster);}catch(IllegalStateException e){failed=true;}
            check(failed,"external caller may not manufacture deferred provenance");
            TowerFuryBurnFreezeSmoke.resolve(false,false);
            gas=type().cast(Dungeon.level.blobs.get(type()));
            verifyInitial();
            check(newBottleKnown(),"actual visible physical gas bottle identifies natively");
        }
        private static void verifyInitial(){
            check(gas!=null&&gas.cur[center]==1000&&gas.volume==1000
                    &&gas.provenSourceAt(center,target)==caster
                    &&gas.provenOwnerAt(center)==(caster instanceof Hero?caster:null)
                    &&TowerFurySmoke.pending()==null,
                    "exact native potency, physical initial cell and real actor provenance: "+(gas==null?"null":gas.cur[center]+"/"+gas.volume+" source="+gas.provenSourceAt(center,target)+" expected="+caster));
        }
        public static long networkFixture(int first,String bottle)throws Exception{
            prepare(first,false,false,bottle);
            return TowerFuryExtraSmoke.wireSeed("BurnAndFreeze",true);
        }
        private static void ready(){
            // Keep the genuine previous caster registered and alive but
            // postpone its unrelated next melee attack in this hazard-only
            // fixture. Do not modify the blob's own native deadline.
            for(Char ch:Actor.chars())if(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)ch.postpone(100f);
            for(int i=0;i<1000&&driver.due()!=gas;i++)TowerChaosSmoke.step();
            check(driver.due()==gas,"actual persistent cloud scheduler boundary");
        }
        private static void tick(){
            check(driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual native persistent blob actor tick");
            check(gas.volume==java.util.Arrays.stream(gas.cur).sum()&&gas.cur[center]>0,"native diffusion volume and actual center: "+gas.volume+"/"+java.util.Arrays.stream(gas.cur).sum()+" center="+gas.cur[center]);
        }
        private static void place(Char witness){
            Char occupant=Actor.findChar(center);
            if(occupant!=null&&occupant!=witness){
                int former=witness.pos;occupant.pos=former;witness.pos=center;
            }else witness.pos=center;
            Buff.detach(witness,Frost.class);Buff.detach(witness,Paralysis.class);Buff.detach(witness,Vertigo.class);
            party.refreshVision();driver.journal().snapshot(0);driver.journal().snapshot(1);
        }
        private static void effect(Char witness,boolean blocked){
            ready();
            check(witness.pos==center&&witness.isAlive()&&!party.incapacitated(witness)
                    &&gas.cur[center]>0&&gas.provenSourceAt(center,witness)==caster,
                    "actual live target on native controlled cloud before effect");
            int hp=witness.HP,shield=witness.shielding();long dealt=party.combatStats().run(seat).dealt,taken=party.combatStats().run(seat).taken;
            long peerLoss=party.combatStats().run(1-seat).otherLoss,peerTaken=party.combatStats().run(1-seat).taken;
            tick();
            if(type()==ToxicGas.class){
                int loss=hp-witness.HP;
                if(blocked)check(loss==0&&witness.shielding()==shield
                        &&party.combatStats().run(1-seat).otherLoss==peerLoss&&party.combatStats().run(1-seat).taken==peerTaken,
                        "known cooperative gas damage blocked while other hostile cells may still be damaged");
                else {
                    int raw=1+Dungeon.scalingDepth()/5;
                    // The native hero pipeline may reduce actual HP loss
                    // (controlled peer has ordinary defensive effects).
                    // Verify exact effective loss classification and the
                    // unchanged native raw formula for unresisted cases.
                    if(caster instanceof Hero&&witness==party.heroes()[1-seat]){
                        int absorbed=Math.max(0,shield-witness.shielding()),effective=loss+absorbed;
                        check(effective>0&&effective<=raw&&party.combatStats().run(1-seat).otherLoss==peerLoss+effective
                                &&party.combatStats().run(1-seat).taken==peerTaken,
                                "actual friendly native HP/shield loss counted exactly as nonhostile: loss="+loss
                                        +" absorbed="+absorbed+" raw="+raw+" otherDelta="+(party.combatStats().run(1-seat).otherLoss-peerLoss)
                                        +" takenDelta="+(party.combatStats().run(1-seat).taken-peerTaken));
                    }else check(loss==raw,"exact native unresisted toxic HP loss "+loss+" expected="+raw);
                    if(!(witness instanceof Hero)&&caster instanceof Hero)
                        check(party.combatStats().run(seat).dealt==dealt+loss,"true native enemy damage credited to real originating hero");
                    if(witness instanceof Hero&&!(caster instanceof Hero))
                        check(party.combatStats().run(seat).taken==taken+loss,"true native monster cloud damage credited as hostile");
                }
            }else if(type()==ParalyticGas.class){
                check(blocked?witness.buff(Paralysis.class)==null:witness.buff(Paralysis.class)!=null
                        &&witness.buff(Paralysis.class).cooldown()==Paralysis.DURATION,"actual native paralysis duration and permission");
            }else {
                check(blocked?witness.buff(Vertigo.class)==null:witness.buff(Vertigo.class)!=null
                        &&witness.buff(Vertigo.class).cooldown()==2f,"actual native vertigo duration and permission");
            }
            int spread=0;
            for(int cell=0;cell<gas.cur.length;cell++)if(gas.cur[cell]>0){
                check(gas.provenSourceAt(cell,witness)==caster,"actual native diffusion carries exact origin to every nonmixed cell");
                if(cell!=center)spread++;
            }
            check(spread>0,"actual native diffusion reached other cells");
        }
        private static void seedOther(int cell,Hero owner){
            if(type()==ToxicGas.class)ToxicGas.seedFromCast(cell,100,owner);
            else if(type()==ParalyticGas.class)ParalyticGas.seedFromCast(cell,100,owner);
            else ConfusionGas.seedFromCast(cell,100,owner);
        }
        private static void mix(){
            int n=-1;
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS4){
                int cell=center+off;if(Dungeon.level.insideMap(cell)&&gas.cur[cell]>0){n=cell;break;}
            }
            check(n>=0,"actual diffused neighbor before mixed-source test");
            seedOther(n,party.heroes()[1-seat]);
            check(gas.provenSourceAt(n,null)==null&&gas.provenSourceAt(center,null)==caster,
                    "physically mixed cloud loses unique proof, independent cells preserve exact provenance");
            ready();tick();
            check(gas.provenSourceAt(center,null)==null,"actual native diffusion detects mixed contributor, never gives another seat credit");
            System.out.println("PASS original "+name+" native gas source/mixed diffusion seat="+seat+" caster="+caster.getClass().getSimpleName());
        }
        private static void consent(boolean allowed){
            for(int s=0;s<2;s++)check(party.inputs().submit(s,party.inputs().lastSequence(s)+1,party.inputs().epoch(),
                    allowed?Kind.FRIENDLY_FIRE_ON:Kind.FRIENDLY_FIRE_OFF,-1,0),"live original cooperative option");
        }
        private static void pvp()throws Exception{
            Hero peer=party.heroes()[1-seat];
            place(peer);effect(peer,true);
            consent(true);effect(peer,false);
            consent(false);Buff.detach(peer,Paralysis.class);Buff.detach(peer,Vertigo.class);
            effect(peer,true);
            System.out.println("PASS actual native "+name+" live friendly consent and revoke on same persistent cloud");
        }
        private static void save(java.nio.file.Path path)throws Exception{
            java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,Dungeon.level);
            com.watabou.utils.Bundle saved=new com.watabou.utils.Bundle();
            saved.put("game",Dungeon.coopGameBundle());saved.put("peer",party.heroes()[1]);saved.put("floor",Dungeon.level);
            saved.put("party",party.checkpoint(visited));saved.put("schedule",Actor.coopSchedule());saved.put("driver",driver.checkpoint());
            saved.put("rng",com.watabou.utils.Random.coopBaseState());saved.put("center",center);saved.put("caster",caster.id());
            saved.put("target",target.id());saved.put("gas",gas.id());saved.put("time",Actor.absoluteTime());
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){store.write(saved);}
            System.out.println("PASS persisted physical gas actual actor ID/clock/owner");
        }
        private static void restore(java.nio.file.Path path)throws Exception{
            try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(path)){
                com.watabou.utils.Bundle saved=store.read();Dungeon.restoreCoopGameBundle(saved.getBundle("game"));Hero peer=(Hero)saved.get("peer");peer.enableIndependentQuickSlots();
                com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=(com.shatteredpixel.shatteredpixeldungeon.levels.Level)saved.get("floor");
                java.util.Map<Integer,com.shatteredpixel.shatteredpixeldungeon.levels.Level> visited=new java.util.HashMap<>();visited.put(Dungeon.depth,floor);
                Dungeon.installCoopRestoredLevel(floor,peer);party=CoopParty.restoreCheckpoint(floor,Dungeon.hero,peer,saved.getBundle("party"),saved.getBundle("schedule"),visited);
                com.watabou.utils.Random.restoreCoopBase(saved.getLong("rng"));driver=new CoopFloorDriver(party,null,saved.getBundle("driver"));
                caster=Actor.findCharById(saved.getInt("caster"));target=Actor.findCharById(saved.getInt("target"));center=saved.getInt("center");
                gas=type().cast(floor.blobs.get(type()));verifyInitial();
                check(gas.id()==saved.getInt("gas")&&Actor.absoluteTime()==saved.getFloat("time"),"fresh JVM retains true blob actor and deadline");
                party.inputs().setConnected(0,true);party.inputs().setConnected(1,true);TowerChaosSmoke.party=party;TowerChaosSmoke.driver=driver;
                System.out.println("PASS fresh JVM restores original Fury "+name+" actor and exact source");
                afterRestore();
            }
        }
        private static void afterRestore(){
            Char witness=target;
            if(caster instanceof Hero){
                witness=null;
                for(Char c:Actor.chars())if(c instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll&&Actor.isHostile(caster,c)){witness=c;break;}
                check(witness!=null,"actual native hostile witness");
            }
            place(witness);effect(witness,false);mix();
        }
        public static void main(String[] args)throws Exception{
            String mode=args[0];seat=Integer.parseInt(args[1]);boolean mob=Boolean.parseBoolean(args[2]),thief=Boolean.parseBoolean(args[3]);name=args[4];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fury-gas-"),"0.3.2fix1",1006);
            try{
                if(mode.equals("read"))restore(Paths.get(args[5]));
                else{
                    prepare(seat,mob,thief,name);resolve(mob,thief);
                    if(mode.equals("write"))save(Paths.get(args[5]));
                    else if(mode.equals("pvp"))pvp();
                    else if(thief){effect(target,false);mix();}
                }
            }finally{if(party!=null)party.close();}
        }
    }

}
