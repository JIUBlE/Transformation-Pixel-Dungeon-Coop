package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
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
                        &&(!(choice.equals("HealthTransfer")||choice.equals("RandomTeleport"))||(com.watabou.utils.Random.Int(2)==0)==harmTarget)){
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

}
