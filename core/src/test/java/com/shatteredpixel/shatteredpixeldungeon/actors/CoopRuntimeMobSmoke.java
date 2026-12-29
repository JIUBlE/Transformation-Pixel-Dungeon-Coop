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

}
