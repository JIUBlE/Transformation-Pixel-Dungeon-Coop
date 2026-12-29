package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Swarm;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.AntiEntropy;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Overgrowth;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sorrowmoss;
import com.watabou.utils.Random;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.check;

/** Native runtime mob creation, actual successful Swarm melee split, and fresh JVM exact schedule. */
public final class CoopRuntimeMobSmoke {
    private static Swarm child(CoopGeneratedRun r){
        for(Mob m:r.floor.mobs)if(m instanceof Swarm&&m.EXP==0)return (Swarm)m;
        return null;
    }
    private static void registered(CoopGeneratedRun r){
        for(Mob m:r.floor.mobs)check(Actor.findById(m.id())==m&&Actor.all().contains(m),"runtime mob registered exactly once");
        for(Actor a:Actor.all())check(!(a instanceof Pushing),"headless split does not persist visual actor");
    }
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-runtime-mob-"),"0.3.2fix1",1006);
        if("read".equals(args[1])){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                registered(r);Swarm clone=child(r);
                check(clone!=null&&clone.isAlive(),"real split child survived fresh JVM schedule validation");
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                boolean acted=false;
                for(int i=0;i<300;i++){
                    Actor due=r.driver.due();
                    if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                        CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                    CoopTransitionSmoke.advance(r);
                    if(due==clone){acted=true;break;}
                }
                check(acted&&Actor.findById(clone.id())==clone,"restored native child takes an actual world turn");
                System.out.println("PASS fresh JVM exact split mob schedule and actual world turn seat="+slot);
            }return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            CoopTransitionSmoke.clearThreats(r);
            Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            int center=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            a.pos=center-1;b.pos=center-w;a.HT=a.HP=1000;b.HT=b.HP=1000;
            Swarm original=new Swarm();original.pos=center;original.HP=original.HT=200;original.state=original.PASSIVE;
            GameScene.add(original,100f);
            Rat immediate=new Rat();immediate.pos=center+w;immediate.state=immediate.PASSIVE;
            GameScene.add(immediate);
            registered(r);
            check(original.cooldown()>=99&&immediate.cooldown()<=1,"native immediate and delayed spawn clocks");
            r.party.refreshVision();
            Swarm clone=null;
            for(int i=0;i<12&&clone==null;i++){
                CoopEquipmentSmoke.act(r,a,Kind.ATTACK,original.id(),0,true);
                clone=child(r);
            }
            check(clone!=null&&clone.isAlive()&&clone.HP>0&&clone.HP<original.HT&&clone.pos!=original.pos,
                    "actual native melee split creates a physical living child");
            registered(r);
            check(r.driver.journal().snapshot(slot).entity(clone.id())!=null,"real child disclosed by authority");
            // The old bug must never silently overwrite a good room again.
            Rat unregistered=new Rat();unregistered.pos=center+2;
            r.floor.mobs.add(unregistered);
            boolean refused=false;
            try{r.checkpoint();}catch(IllegalStateException expected){refused=expected.getMessage().contains("Unregistered floor mob");}
            finally{r.floor.mobs.remove(unregistered);}
            check(refused,"unsafe unscheduled mob checkpoint fails before write");
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
            System.out.println("PASS native Swarm split, immediate/delayed GameScene.add, no ghost mob or visual actor seat="+slot);
        }
    }

    /** The native curse callback, forced using the original Glyph test hook,
     * retains real gameplay effects without the absent GameScene/hero sprite. */
    public static final class CoopArmorCurseSmoke {
        private static long poisonSeed(){
            // Native default seed draw; the first Float is the curse proc roll.
            for(long seed=0;seed<300;seed++){
                Random.pushGenerator(seed);
                try{
                    Random.Float();
                    if(Generator.randomUsingDefaults(Generator.Category.SEED) instanceof Sorrowmoss.Seed)return seed;
                }finally{Random.popGenerator();}
            }
            throw new AssertionError("native Sorrowmoss fixture seed");
        }
        private static void proc(CoopGeneratedRun r,Hero defender,Gnoll attacker,Armor.Glyph glyph,long seed){
            Armor armor=defender.belongings.armor;
            armor.inscribe(glyph);
            Armor.Glyph.forceNextCurseProc(defender,glyph);
            Actor.addDelayed(new Actor(){
                {actPriority=VFX_PRIO;}
                @Override protected boolean act(){
                    Random.pushGenerator(seed);
                    try{armor.proc(attacker,defender,3);}
                    finally{Random.popGenerator();Actor.remove(this);}
                    return true;
                }
            },0);
            CoopTransitionSmoke.advance(r);
            check(!Armor.Glyph.forcedCurseProcPending(defender),"native curse invoked");
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-armor-curse-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                CoopTransitionSmoke.clearThreats(r);
                Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
                a.pos=c;b.pos=c-2*w;Gnoll g=new Gnoll();g.pos=c+1;g.state=g.PASSIVE;
                r.floor.mobs.add(g);Actor.addDelayed(g,200f);r.party.refreshVision();
                check(a.sprite==null&&b.sprite==null&&!r.floor.water[c],"headless dry equipped owner fixture");
                proc(r,a,g,new Overgrowth(),poisonSeed());
                check(a.buff(Poison.class)!=null&&b.buff(Poison.class)==null,"native plant poisons actual curse wearer only");
                proc(r,a,g,new AntiEntropy(),42L);
                check(a.buff(Burning.class)!=null&&b.buff(Burning.class)==null,"native anti-entropy burns actual curse wearer only");
                System.out.println("PASS headless native Overgrowth plant and AntiEntropy fire owner seat="+slot);
            }
        }
    }
    /** Gated class fixture, using a physical D20 crown receipt and the real armor action queue. */
    public static final class RatmogrifySmoke {
        private static final com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent RESIST=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.RATSISTANCE,
                DIPLOMACY=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.RATLOMACY,
                REINFORCE=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.RATFORCEMENTS,
                ENERGY=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.HEROIC_ENERGY;
        private static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify.TransmogRat> TRANSFORM=com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify.TransmogRat.class;
        public static int fixture(CoopGeneratedRun r,int slot){return fixture(r,slot,new Gnoll());}
        private static int fixture(CoopGeneratedRun r,int slot,Mob original){
            CoopTransitionSmoke.clearThreats(r);
            Hero owner=r.party.heroes()[slot],mate=r.party.heroes()[1-slot];
            int center=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            owner.pos=center-1;mate.pos=center-w;owner.HP=owner.HT=mate.HP=mate.HT=200;
            r.party.refreshVision();
            int depth=com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=20;
            check(r.party.ledger().registerBoss(20,0,54321),"explicit test crown receipt");
            r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown(),owner.pos);
            int handle=-1;
            for(CoopWorldJournal.HeapView item:r.driver.journal().snapshot(slot).visibleHeaps)if(item.cell==owner.pos)handle=item.itemHandle;
            CoopEquipmentSmoke.act(r,owner,Kind.PICKUP_ITEM,handle,0,true);
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=depth;
            check(r.party.crownUnlocked(),"actual crown unlock");
            owner.heroClass=HeroClass.RATKING;
            CoopEquipmentSmoke.act(r,owner,Kind.CHOOSE_ARMOR_ABILITY,1,0,true);
            check(owner.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify,"native Ratmogrify choice");
            owner.talents.get(3).put(RESIST,4);owner.talents.get(3).put(DIPLOMACY,2);owner.talents.get(3).put(REINFORCE,2);owner.talents.get(3).put(ENERGY,2);
            ((com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor)owner.belongings.armor).charge=100f;
            original.HP=original.HT=40;original.pos=center;original.state=original.SLEEPING;
            GameScene.add(original,60f);r.party.refreshVision();
            return center;
        }
        private static com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify.TransmogRat rat(CoopGeneratedRun r){
            for(Mob m:r.floor.mobs)if(TRANSFORM.isInstance(m))return TRANSFORM.cast(m);
            return null;
        }
        private static void ready(CoopGeneratedRun r,Hero h){CoopDartSearchSmoke.untilDecision(r,h);}
        private static void target(CoopGeneratedRun r,Hero h,int c,boolean valid){CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c,0,valid);}
        private static void expiry(CoopGeneratedRun r,Hero owner,int originalId,int hp,float debt,int kills,Class<?> originalType){
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify.TransmogRat transformed=rat(r);
            check(transformed!=null&&transformed.getOriginal().id()==originalId&&Actor.findById(originalId)==null,"native dormant original id");
            for(int i=0;i<1000&&r.floor.mobs.contains(transformed);i++)CoopWandAreaSmoke.next(r);
            Mob restored=(Mob)Actor.findById(originalId);
            check(restored!=null&&restored.getClass()==originalType&&r.floor.mobs.contains(restored)&&restored.HP==hp
                    &&Math.abs(restored.cooldown()-debt)<0.01f&&!Actor.all().contains(transformed)
                    &&com.shatteredpixel.shatteredpixeldungeon.Statistics.enemiesSlain==kills,"expiry restores original HP, ID and frozen cooldown without kill credit: "+(restored==null?"missing":restored.cooldown()+" expected "+debt));
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-rat-"),"0.3.2fix1",1006);
            if(mode.equals("read")||mode.equals("ally-read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    String[] data=new String(Files.readAllBytes(Paths.get(args[2],"fixture.txt")),java.nio.charset.StandardCharsets.UTF_8).split(" ");
                    com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify.TransmogRat m=rat(r);
                    check(m!=null&&m.transformer()==r.party.heroes()[slot]&&m.id()==Integer.parseInt(data[0])
                            &&m.remainingTransformation()==Float.parseFloat(data[1]),"restored native timed rat actor and owning caster");
                    if(mode.equals("ally-read")){
                        check(m.alignment==Char.Alignment.ALLY&&m.summonOwner()==r.party.heroes()[slot]&&Float.isInfinite(m.remainingTransformation()),"restore permanent native rat and true adopter");
                        int count=0;for(Mob x:r.floor.mobs)if(x instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify.ReinforcementRat){
                            check(((CoopParty.OwnedSummon)x).summonOwner()==r.party.heroes()[slot]&&x.alignment==Char.Alignment.ALLY,"restore reinforcement ownership");count++;
                        }
                        check(count==2,"restore exact two physical reinforcements");
                        int id=m.id();for(int i=0;i<100;i++)CoopWandAreaSmoke.next(r);
                        check(Actor.findById(id)==m&&Float.isInfinite(m.remainingTransformation()),"permanent rat takes real restored turns without reverting");
                    }else expiry(r,r.party.heroes()[slot],Integer.parseInt(data[2]),Integer.parseInt(data[3]),Float.parseFloat(data[4]),Integer.parseInt(data[5]),Gnoll.class);
                    System.out.println("PASS fresh JVM native rat "+mode+" seat="+slot);
                }return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                Mob template=mode.equals("crab")?new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Crab():
                        mode.equals("snake")?new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake():
                        mode.equals("bat")?new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bat():new Gnoll();
                int center=fixture(r,slot,template);
                Hero owner=r.party.heroes()[slot],mate=r.party.heroes()[1-slot];
                Mob original=(Mob)Actor.findChar(center);int originalId=original.id();
                com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor armor=(com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor)owner.belongings.armor;
                ready(r,mate);target(r,mate,center,false);
                ready(r,owner);target(r,owner,mate.pos,false);
                ready(r,owner);
                float charge=armor.charge,cost=owner.armorAbility.chargeUse(owner),debt=original.cooldown();
                long mateActions=mate.actionSpendCount();
                target(r,owner,center,true);
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify.TransmogRat m=rat(r);
                check(m!=null&&m.getOriginal()==original&&m.transformer()==owner&&m.remainingTransformation()==6f
                        &&m.summonOwner()==null&&m.HP==40&&m.HT==40&&Actor.findById(originalId)==null
                        &&Math.abs(armor.charge-(charge-cost))<.002f&&owner.cooldown()==1f&&mate.actionSpendCount()==mateActions,"actual native transform and personal charge/time");
                Random.pushGenerator(9L);int base=original.damageRoll();Random.popGenerator();Random.pushGenerator(9L);int reduced=m.damageRoll();Random.popGenerator();
                check(reduced==(int)(base*Math.pow(0.9f,4)),"caster RATSISTANCE damage formula");
                m.state=m.PASSIVE; // freeze movement only, retaining genuine native scheduler and spend clock.
                m.damage(7,new Object(),DamageTag.PHYSICAL,DamageTag.NO_ARMOR);int hp=m.HP;
                int kills=com.shatteredpixel.shatteredpixeldungeon.Statistics.enemiesSlain;
                if(mode.equals("expiry")||mode.equals("crab")||mode.equals("snake")||mode.equals("bat")){expiry(r,owner,originalId,hp,debt,kills,template.getClass());}
                else if(mode.equals("ally")||mode.equals("ally-write")){
                    ready(r,owner);charge=armor.charge;target(r,owner,m.pos,true);
                    check(m.alignment==Char.Alignment.ALLY&&m.summonOwner()==owner&&m.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline.class)!=null
                            &&Float.isInfinite(m.remainingTransformation())&&Math.abs(armor.charge-(charge-cost))<.002f,"native rat diplomacy and original owner-scoped adrenaline");
                    ready(r,owner);armor.charge=100f;target(r,owner,owner.pos,true);
                    int count=0;for(Mob x:r.floor.mobs)if(x instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify.ReinforcementRat){
                        check(((CoopParty.OwnedSummon)x).summonOwner()==owner&&x.alignment==Char.Alignment.ALLY&&x instanceof Rat,"native reinforcement rat owns caster");count++;
                    }
                    check(count==2&&Math.abs(armor.charge-(100f-cost))<.002f,"native exact reinforcement talent count and charge");
                    for(int viewer=0;viewer<2;viewer++){
                        boolean seen=false;for(CoopWorldJournal.Entity e:r.driver.journal().snapshot(viewer).entities)if(e.id==m.id())seen=e.summonOwnerSlot==slot;
                        check(seen,"shared rat diplomacy owner projection");
                    }
                    Rat prey=new Rat();prey.pos=center+r.floor.width()*2;prey.HP=prey.HT=400;prey.state=prey.PASSIVE;
                    GameScene.add(prey,100f);
                    long ownCredit=r.party.combatStats().run(slot).dealt,peerCredit=r.party.combatStats().run(1-slot).dealt;
                    int preyHP=prey.HP;
                    prey.damage(10,m,DamageTag.PHYSICAL,DamageTag.NO_ARMOR);
                    check(prey.HP<preyHP&&r.party.combatStats().run(slot).dealt-ownCredit==preyHP-prey.HP
                            &&r.party.combatStats().run(1-slot).dealt==peerCredit,"actual native summoned damage credited only to rat adopter");
                }
                if(mode.equals("write")||mode.equals("ally-write")){
                    if(mode.equals("write")){
                    for(int i=0;i<1000&&m.remainingTransformation()==6f;i++)CoopWandAreaSmoke.next(r);
                    check(m.remainingTransformation()<6f&&m.remainingTransformation()>0f,"checkpoint partial genuine timer");}
                    // Keep the public class admission closed, and use the actual
                    // supported original hero for this native mob persistence test.
                    owner.heroClass=slot==0?HeroClass.WARRIOR:HeroClass.MAGE;owner.armorAbility=null;owner.talents.get(3).clear();
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                    Files.write(Paths.get(args[2],"fixture.txt"),(m.id()+" "+m.remainingTransformation()+" "+originalId+" "+hp+" "+debt+" "+kills).getBytes(java.nio.charset.StandardCharsets.UTF_8));
                }
                System.out.println("PASS native Ratmogrify "+mode+" seat="+slot);
            }
        }
    }


    /** Native boss-talent followers with actual attack actors, old-floor custody, and fresh JVM return. */
    public static final class RatFollowersSmoke {
        private static final com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent FOLLOWER=
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.SUMMON_FOLLOWER;

        public static int fixture(CoopGeneratedRun r,int slot){
            int center=RatmogrifySmoke.fixture(r,slot);
            Hero owner=r.party.heroes()[slot];
            owner.talents.get(3).put(FOLLOWER,2); // explicit native boss-talent fixture; public acquisition remains gated
            CoopTransitionSmoke.clearThreats(r);
            return center;
        }
        private static boolean follower(Mob m){
            return m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify.MonkFollower
                    ||m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify.WarlockFollower;
        }
        private static boolean summoned(Mob m){
            return follower(m)||m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify.ReinforcementRat;
        }
        private static java.util.List<Mob> summons(CoopGeneratedRun r){
            java.util.ArrayList<Mob> result=new java.util.ArrayList<>();
            for(Mob m:r.floor.mobs)if(summoned(m))result.add(m);
            result.sort(java.util.Comparator.comparingInt(Actor::id));return result;
        }
        private static void attackCredit(CoopGeneratedRun r,Hero owner,Mob actor,boolean ranged){
            for(Mob m:summons(r))m.state=m.PASSIVE;
            int[] line=CoopWandAreaSmoke.line(r);
            actor.pos=line[0];
            Gnoll prey=new Gnoll();prey.pos=line[ranged?3:1];prey.HP=prey.HT=300;prey.defenseSkill=0;prey.state=prey.HUNTING;
            GameScene.add(prey,100f);
            actor.state=actor.HUNTING;actor.aggro(prey);
            int slot=r.party.slotOf(owner),hp=prey.HP;long own=r.party.combatStats().run(slot).dealt,peer=r.party.combatStats().run(1-slot).dealt;
            for(int i=0;i<1000&&prey.HP==hp;i++){
                Actor due=r.driver.due();
                if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                    CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                CoopFloorDriver.Result result=r.driver.advanceOne();
                if(result==CoopFloorDriver.Result.NEED_INPUT)continue; // real combat epoch change invalidates old queued wait
                check(result==CoopFloorDriver.Result.ADVANCED,"native follower scheduler: "+result);
                if(prey.HP<hp)check(due==actor,"native scheduled follower delivered the hit");
            }
            check(prey.HP<hp&&r.party.combatStats().run(slot).dealt-own==hp-prey.HP
                    &&r.party.combatStats().run(1-slot).dealt==peer,
                    "native "+(ranged?"typed DarkBolt":"melee")+" output credited actual owner only");
            if(ranged)check(!r.floor.adjacent(actor.pos,prey.pos),"real Warlock ranged attack, not adjacent melee");
            prey.destroyWithoutRewards();actor.state=actor.PASSIVE;actor.clearEnemy();
        }
        private static void transition(CoopGeneratedRun r,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type kind){
            CoopTransitionSmoke.clearThreats(r);
            com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition stair=CoopTransitionSmoke.stair(r.floor,kind);
            CoopTransitionSmoke.place(r,stair);CoopTransitionSmoke.untilHero(r);CoopTransitionSmoke.vote(r,stair);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED,"real native two votes transition");
        }
        private static void verifyProjection(CoopGeneratedRun r,Hero owner,Mob mob){
            int slot=r.party.slotOf(owner);
            for(int viewer=0;viewer<2;viewer++){
                boolean seen=false;
                for(CoopWorldJournal.Entity e:r.driver.journal().snapshot(viewer).entities)if(e.id==mob.id()){
                    check(e.summonOwnerSlot==slot&&e.hp==mob.HP&&!e.hostile,"shared native summon identity");seen=true;
                }
                check(seen,"both visible recipient projections include summon");
            }
        }

        private static void retransform(CoopGeneratedRun r,int slot){
            int center=RatmogrifySmoke.fixture(r,slot);
            Hero owner=r.party.heroes()[slot],mate=r.party.heroes()[1-slot];
            mate.heroClass=HeroClass.RATKING;
            CoopEquipmentSmoke.act(r,mate,Kind.CHOOSE_ARMOR_ABILITY,1,0,true);
            mate.talents.get(3).put(RatmogrifySmoke.RESIST,1);
            mate.talents.get(3).put(RatmogrifySmoke.DIPLOMACY,3);
            com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor a=(com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor)owner.belongings.armor;
            com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor b=(com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor)mate.belongings.armor;
            Mob original=(Mob)Actor.findChar(center);
            int id=original.id(),kills=com.shatteredpixel.shatteredpixeldungeon.Statistics.enemiesSlain;
            RatmogrifySmoke.ready(r,owner);a.charge=100f;float debt=original.cooldown();
            RatmogrifySmoke.target(r,owner,center,true);
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify.TransmogRat first=RatmogrifySmoke.rat(r);
            int firstId=first.id();first.state=first.PASSIVE;
            first.damage(6,new Object(),DamageTag.PHYSICAL,DamageTag.NO_ARMOR);
            int hp=first.HP;
            RatmogrifySmoke.expiry(r,owner,id,hp,debt,kills,Gnoll.class);
            RatmogrifySmoke.ready(r,mate);b.charge=100f;
            RatmogrifySmoke.target(r,mate,original.pos,true);
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify.TransmogRat second=RatmogrifySmoke.rat(r);
            check(second!=null&&second.id()!=firstId&&second.transformer()==mate&&second.getOriginal()==original
                    &&second.HP==hp&&Actor.findById(id)==null,"same restored original re-transformed by independent seat");
            Random.pushGenerator(9L);int base=original.damageRoll();Random.popGenerator();
            Random.pushGenerator(9L);int reduction=second.damageRoll();Random.popGenerator();
            check(reduction==(int)(base*0.9f),"new transformer resistance rather than stale original owner's rank");
            second.state=second.PASSIVE;
            RatmogrifySmoke.ready(r,owner);a.charge=100f;
            RatmogrifySmoke.target(r,owner,second.pos,true);
            check(second.transformer()==mate&&second.summonOwner()==owner&&second.alignment==Char.Alignment.ALLY
                    &&Float.isInfinite(second.remainingTransformation())&&com.shatteredpixel.shatteredpixeldungeon.Statistics.enemiesSlain==kills,
                    "the other seat can adopt, retaining independent transformer and adopter identity without kill reward");
            RatmogrifySmoke.target(r,mate,second.pos,false);
            System.out.println("PASS two native transformations of same actor followed by cross-owner adoption slot="+slot);
        }

        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-rat-follower-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                    com.watabou.utils.Bundle state=store.read(),proof=state.getBundle("ratFollowerProof");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        int[] ids=proof.getIntArray("ids"),hp=proof.getIntArray("hp"),positions=proof.getIntArray("positions");
                        check(com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth==2&&summons(r).isEmpty(),"native non-intelligent summons are not transported to fresh floor");
                        for(int id:ids)check(Actor.findById(id)==null,"old floor mobs absent from active scheduler");
                        transition(r,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_ENTRANCE);
                        check(com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth==1&&summons(r).size()==4,"exact four physical native summons return only upon revisiting their floor");
                        Hero owner=r.party.heroes()[slot];
                        for(int i=0;i<ids.length;i++){
                            Mob m=(Mob)Actor.findById(ids[i]);
                            check(m!=null&&m.isAlive()&&m.HP==hp[i]&&m.pos==positions[i]&&m.alignment==Char.Alignment.ALLY
                                    &&((CoopParty.OwnedSummon)m).summonOwner()==owner&&r.floor.mobs.contains(m),"fresh JVM retained exact old-floor actor identity, position, HP and owner");
                        }
                        Mob actual=summons(r).get(0);boolean acted=false;
                        for(int i=0;i<1000;i++){
                            Actor due=r.driver.due();CoopWandAreaSmoke.next(r);
                            if(due==actual){acted=true;break;}
                        }
                        check(acted&&Actor.findById(actual.id())==actual,"revisited real native actor scheduled normally");
                        System.out.println("PASS fresh JVM cross-floor custody and exact summoned actor identity seat="+slot);
                    }
                }return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                if(mode.equals("retransform")){retransform(r,slot);return;}
                int center=fixture(r,slot);
                Hero owner=r.party.heroes()[slot],mate=r.party.heroes()[1-slot];
                RatmogrifySmoke.ready(r,owner);
                long mateActions=mate.actionSpendCount();
                com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor armor=(com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor)owner.belongings.armor;
                armor.charge=100f;float cost=owner.armorAbility.chargeUse(owner);
                Random.pushGenerator(2L);
                try{RatmogrifySmoke.target(r,owner,owner.pos,true);}finally{Random.popGenerator();}
                java.util.List<Mob> list=summons(r);
                check(list.size()==4&&owner.cooldown()==1f&&Math.abs(armor.charge-(100f-cost))<.002f&&mate.actionSpendCount()==mateActions,
                        "native two reinforcement rats plus two talent followers, one actual action and cost");
                Mob monk=null,warlock=null;int followers=0;
                for(Mob m:list){
                    check(((CoopParty.OwnedSummon)m).summonOwner()==owner&&m.alignment==Char.Alignment.ALLY
                            &&Actor.findById(m.id())==m&&r.floor.passable[m.pos]&&!r.floor.pit[m.pos]
                            &&r.floor.traps.get(m.pos)==null&&r.floor.plants.get(m.pos)==null&&r.floor.getTransition(m.pos)==null,
                            "real native actor and safe cell");
                    verifyProjection(r,owner,m);
                    if(follower(m)){followers++;check(m.buff(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong.Enthralled.class)!=null,"native conversion buff present");}
                    if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify.MonkFollower)monk=m;
                    if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify.WarlockFollower)warlock=m;
                }
                check(followers==2&&monk!=null&&warlock!=null,"deterministic test seed exercises both native follower templates");
                attackCredit(r,owner,monk,false);attackCredit(r,owner,warlock,true);
                for(Mob m:list)m.state=m.PASSIVE;
                com.shatteredpixel.shatteredpixeldungeon.levels.Level first=r.floor;
                transition(r,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT);
                check(com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth==2&&summons(r).isEmpty(),"vanilla floor-local summons do not follow");
                int[] ids=new int[list.size()],hp=new int[list.size()],positions=new int[list.size()];
                for(int i=0;i<list.size();i++){
                    Mob m=list.get(i);ids[i]=m.id();hp[i]=m.HP;positions[i]=m.pos;
                    check(first.mobs.contains(m)&&Actor.findById(ids[i])==null,"source floor retains native summon, no duplicate active actor");
                }
                // The real public class exclusion remains enabled on save/restore.
                owner.heroClass=slot==0?HeroClass.WARRIOR:HeroClass.MAGE;owner.armorAbility=null;owner.talents.get(3).clear();
                CoopTransitionSmoke.clearThreats(r);CoopTransitionSmoke.untilHero(r);
                com.watabou.utils.Bundle state=r.checkpoint(),proof=new com.watabou.utils.Bundle();
                proof.put("ids",ids);proof.put("hp",hp);proof.put("positions",positions);state.put("ratFollowerProof",proof);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(state);}
                System.out.println("PASS native follower spawn, Monk melee, Warlock typed spell damage, exact old-floor custody seat="+slot);
            }
        }
    }
}
