package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonLevel;
import com.shatteredpixel.shatteredpixeldungeon.items.*;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopFirstShopSmoke.moveFixture;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopFirstShopSmoke.descend;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopFirstShopSmoke.damageBoss;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import java.nio.file.Path;
import com.badlogic.gdx.utils.JsonReader;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashSet;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopTransitionSmoke.check;

/** Isolated trap fixtures on a generated sewer floor; all triggers are real authority steps. */
public final class CoopSewerHazardsSmoke {
    private static void tick(CoopGeneratedRun r) {
        Actor a=r.driver.due();
        if (a instanceof Hero && ((Hero)a).paralysed==0 && r.driver.recovery(r.party.slotOf((Hero)a))==null)
            CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)a),Kind.WAIT,-1);
        CoopTransitionSmoke.advance(r);
    }
    private static boolean mask(CoopGeneratedRun r,int slot,int cell,int bit){
        int[] data=r.driver.journal().snapshot(slot).hazards();
        for(int i=0;i<data.length;i+=2)if(data[i]==cell&&(data[i+1]&bit)!=0)return true;
        return false;
    }
    private static boolean containsTrap(int[] pairs,int cell){
        for(int i=0;i<pairs.length;i+=2)if(pairs[i]==cell)return true;
        return false;
    }
    private static Trap trap(String kind){
        switch(kind){
            case "chilling":return new ChillingTrap();
            case "shocking":return new ShockingTrap();
            case "toxic":return new ToxicTrap();
            case "confusion":return new ConfusionTrap();
            case "ooze":return new OozeTrap();
            case "alarm":return new AlarmTrap();
            case "flock":return new FlockTrap();
            case "summoning":return new SummoningTrap();
            case "teleportation":return new TeleportationTrap();
            case "gateway":return new GatewayTrap();
            case "burning":return new BurningTrap();
            case "gripping":return new GrippingTrap();
            case "geyser":return new GeyserTrap();
            default:throw new IllegalArgumentException(kind);
        }
    }
    private static void scenario(CoopGeneratedRun r,String kind){
        Hero a=r.party.heroes()[0],b=r.party.heroes()[1];Level l=r.floor;
        CoopTransitionSmoke.clearThreats(r);
        int origin=-1,cell=-1;
        // Choose a legal open 3x3 room away from the first seat and any other trap.
        for(int p=0;p<l.length()&&cell<0;p++){
            if(!l.insideMap(p)||l.distance(a.pos,p)<6||a.fieldOfView[p]||!l.passable[p]||Actor.findChar(p)!=null)continue;
            boolean clean=true;
            for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
                int n=p+dx+dy*l.width();
                if(!l.insideMap(n)||!l.passable[n]||l.pit[n]||l.traps.get(n)!=null||l.heaps.get(n)!=null
                        ||l.plants.get(n)!=null||Actor.findChar(n)!=null||n==l.entrance()||n==l.exit())clean=false;
            }
            if(clean){cell=p;origin=p+1;}
        }
        check(cell>=0,"generated open trap test location");
        b.pos=origin;
        r.party.refreshVision();
        Trap t=trap(kind);
        Level.set(cell,Terrain.SECRET_TRAP,l);l.setTrap(t,cell).hide();
        check(!containsTrap(CoopWorldJournal.visibleTraps(l,b.fieldOfView),cell),"hidden trap identity not sent");
        if(!kind.equals("chilling")) { Level.set(cell,Terrain.TRAP,l);t.reveal(); }
        if(t.visible)check(containsTrap(CoopWorldJournal.visibleTraps(l,b.fieldOfView),cell),"visible trap icon from original atlas");
        check(!containsTrap(CoopWorldJournal.visibleTraps(l,a.fieldOfView),cell),"offscreen trap identity not sent");
        HashSet<Mob> before=new HashSet<>(l.mobs);
        Rat rat=null;
        if(kind.equals("alarm")){
            rat=new Rat();rat.pos=origin+ l.width();rat.state=rat.SLEEPING;
            l.mobs.add(rat);Actor.addDelayed(rat,10f);
            // Fixture insertion can change combat epoch; settle it before submitting the real action.
            CoopFloorDriver.Result boundary=r.driver.advanceOne();
            check(boundary==CoopFloorDriver.Result.NEED_INPUT||boundary==CoopFloorDriver.Result.ADVANCED,"alarm fixture mode boundary "+boundary);
        }
        CoopDartSearchSmoke.untilDecision(r,b);
        int hp=b.HP,other=a.HP;
        long spend=b.actionSpendCount(),partner=a.actionSpendCount();
        CoopTransitionSmoke.submit(r,1,Kind.CELL,cell);
        CoopFloorDriver.Result result=r.driver.advanceOne();
        check(result==CoopFloorDriver.Result.ADVANCED,"real trap action "+kind+" result="+result);
        check(b.actionSpendCount()>spend&&Dungeon.hero==a,"secondary uses real movement time without hero swapping");
        check(t.visible&&(!t.active||kind.equals("gateway")||kind.equals("gripping")),"native trap activation/disarm");
        if(b.fieldOfView[cell]&&!kind.equals("geyser"))check(containsTrap(r.driver.journal().snapshot(1).traps(),cell),"post-trigger actual native icon receipt");
        int bit=0;
        switch(kind){
            case "burning":bit=2;check(Blob.volumeAt(cell,Fire.class)>0,"native fire seeded");break;
            case "gripping":check(b.buff(Bleeding.class)!=null&&b.buff(Cripple.class)!=null&&a.buff(Cripple.class)==null&&t.active,"repeatable native bleed/cripple belongs to actual victim");break;
            case "geyser":
                check(l.water[cell]&&l.traps.get(cell)==null,"original geyser floods and removes trap");
                check(b.pos!=cell&&Actor.findChar(b.pos)==b&&l.insideMap(b.pos),"native geyser displacement has actual destination");
                check(r.driver.journal().snapshot(1).player(1).cell==b.pos,"actual geyser destination in frame");
                break;
            case "chilling":bit=16;check(Blob.volumeAt(cell,Freezing.class)>0,"original freezing blob");break;
            case "shocking":bit=1048576;check(Blob.volumeAt(cell,Electricity.class)>0,"original electricity blob");break;
            case "toxic":bit=4;check(Blob.volumeAt(cell,ToxicGas.class)>0,"original toxic gas");break;
            case "confusion":bit=2097152;check(Blob.volumeAt(cell,ConfusionGas.class)>0,"original confusion gas");break;
            case "ooze":check(b.buff(Ooze.class)!=null&&a.buff(Ooze.class)==null,"ooze belongs to actual victim");break;
            case "alarm":check(rat.state==rat.WANDERING||rat.state==rat.HUNTING,"native alarm wakes and attracts mob");break;
            case "flock":check(l.mobs.stream().anyMatch(m->m instanceof Sheep&&!before.contains(m)&&Actor.findChar(m.pos)==m),"native sheep registered before pressure");break;
            case "summoning":check(l.mobs.stream().anyMatch(m->!before.contains(m)&&m.alignment==Char.Alignment.ENEMY&&Actor.findChar(m.pos)==m),"native delayed enemy summon registered");break;
            case "teleportation":case "gateway":
                check(b.pos!=cell&&b.pos!=origin&&Actor.findChar(b.pos)==b&&l.insideMap(b.pos),"original teleport has actual authority destination");
                if(kind.equals("gateway")){
                    com.watabou.utils.PathFinder.buildDistanceMap(cell,com.watabou.utils.BArray.or(l.passable,l.avoid,null));
                    check(com.watabou.utils.PathFinder.distance[b.pos]!=Integer.MAX_VALUE&&l.distance(cell,b.pos)>1,"permanent anchor must be reachable and outside origin blast");
                }
                check(r.driver.journal().snapshot(1).player(1).cell==b.pos,"recipient receives displacement");
                break;
            default:throw new AssertionError();
        }
        if(bit!=0){
            check(mask(r,1,cell,bit),"visible personal hazard projection");
            // Validate while the newly seeded hazard is still present, not merely after it expires.
            CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(1),true,r.party.inputs().lastSequence(1))),1);
            check(!a.fieldOfView[cell]&&!mask(r,0,cell,bit),"no hidden hazard leak");
            for(int i=0;i<100;i++){
                tick(r);
                if(kind.equals("chilling")&&(b.buff(Chill.class)!=null||b.buff(Frost.class)!=null))break;
                if(kind.equals("shocking")&&b.buff(Paralysis.class)!=null)break;
                if(kind.equals("toxic")&&b.HP<hp)break;
                if(kind.equals("confusion")&&b.buff(Vertigo.class)!=null)break;
                if(kind.equals("burning")&&b.buff(Burning.class)!=null)break;
            }
            check(a.HP>=other,"offscreen partner not affected by local hazard");
            check(kind.equals("chilling")?(b.buff(Chill.class)!=null||b.buff(Frost.class)!=null)
                    :kind.equals("shocking")?b.buff(Paralysis.class)!=null
                    :kind.equals("toxic")?b.HP<hp:kind.equals("burning")?b.buff(Burning.class)!=null:b.buff(Vertigo.class)!=null,"native hazard evolves and affects victim");
        }
        if(kind.equals("shocking")){
            long previousSpend=b.actionSpendCount();int at=b.pos;
            for(int i=0;i<200&&b.actionSpendCount()==previousSpend;i++)tick(r);
            check(b.actionSpendCount()>previousSpend&&b.pos==at,"native paralysis consumes own turn without any input or movement");
        }
        if(kind.equals("gripping")){
            for(int i=0;i<200&&b.HP>=hp;i++)tick(r);
            check(b.HP<hp&&t.active,"native bleeding actor ticks while gripping trap remains active");
        }
        if(kind.equals("flock")){
            for(int i=0;i<300&&l.mobs.stream().anyMatch(m->m instanceof Sheep&&!before.contains(m));i++)tick(r);
            check(l.mobs.stream().noneMatch(m->m instanceof Sheep&&!before.contains(m)),"native sheep expires headlessly");
        }
        for(int i=0;i<100&&a.actionSpendCount()==partner;i++)tick(r);
        check(a.actionSpendCount()>partner,"partner has independent opportunity after trap");
        if(kind.equals("gateway")){
            b.pos=origin;r.party.refreshVision();
            CoopDartSearchSmoke.send(r,b,Kind.CELL,cell);
            check(t.active&&b.pos!=cell&&Actor.findChar(b.pos)==b,"repeatable native gateway without recursive activation");
        }
        for(int slot=0;slot<2;slot++){
            CoopWorldJournal.Frame frame=r.driver.journal().snapshot(slot);
            CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(frame,true,r.party.inputs().lastSequence(slot))),slot);
        }
        System.out.println("PASS native regional trap "+kind+" with real secondary authority step");
        if(kind.equals("confusion")) {
            // Separate controlled fixture after original gas evolution.
            // Verify both heroes, without changing the natural journey.
            for(Blob blob:new java.util.ArrayList<>(l.blobs.values())) {
                if(blob instanceof ConfusionGas){blob.fullyClear();Actor.remove(blob);}
            }
            redirectedPit(r,a);
            redirectedPit(r,b);
        }
    }
    private static void redirectedPit(CoopGeneratedRun r,Hero h) {
        Level l=r.floor;Hero other=r.party.heroes()[1-r.party.slotOf(h)];
        CoopDartSearchSmoke.untilDecision(r,h);
        int center=-1;
        for(int p=0;p<l.length()&&center<0;p++){
            if(!l.insideMap(p)||l.distance(other.pos,p)<4)continue;
            boolean clean=true;
            for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
                int n=p+dx+dy*l.width();
                if(!l.insideMap(n)||!l.passable[n]||l.pit[n]||l.traps.get(n)!=null
                        ||l.heaps.get(n)!=null||l.plants.get(n)!=null||Actor.findChar(n)!=null
                        ||n==l.entrance()||n==l.exit())clean=false;
            }
            if(clean)center=p;
        }
        check(center>=0,"generated clear room for redirected pit fixture");
        moveFixture(r,h,center);
        int safe=center+1,pit=center-1,old=l.map[pit],partner=other.pos,depth=Dungeon.depth;
        Level.set(pit,Terrain.CHASM,l);
        check(l.pit[pit]&&CoopFloorDriver.safeStep(h,safe)&&!CoopFloorDriver.safeStep(h,pit),"one valid move, one forbidden shared floor fall");
        try {
            Buff.prolong(h,Vertigo.class,20f);
            // Predict only the random draw used by actual Char.move, then
            // replay that draw. This forced geometry/RNG fixture would have
            // invoked Chasm.heroFall and crashed the headless primary seat.
            long seed=-1;
            for(long s=0;s<1000;s++){
                com.watabou.utils.Random.pushGenerator(s);
                int cell;
                try{cell=center+com.watabou.utils.PathFinder.NEIGHBOURS8[com.watabou.utils.Random.Int(8)];}
                finally{com.watabou.utils.Random.popGenerator();}
                if(cell==pit){seed=s;break;}
            }
            check(seed>=0,"deterministic native Vertigo pit draw");
            com.watabou.utils.Random.pushGenerator(seed);
            try{h.move(safe,true);}finally{com.watabou.utils.Random.popGenerator();}
            check(h.pos==center&&Actor.findChar(center)==h&&other.pos==partner&&Dungeon.level==l&&Dungeon.depth==depth,
                    "redirected pit draw remains in place, no solo scene transition or actor overlap");
            // A real scheduled command must still spend the hero's native
            // movement time, whether it redirects to a legal cell or fails.
            long spend=h.actionSpendCount();
            CoopTransitionSmoke.submit(r,r.party.slotOf(h),Kind.CELL,safe);
            check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED
                    &&h.actionSpendCount()>spend&&Dungeon.level==l&&Dungeon.depth==depth&&!l.pit[h.pos]
                    &&Actor.findChar(h.pos)==h&&other.pos==partner,"real scheduled Vertigo move preserves party floor and native time");
            for(int slot=0;slot<2;slot++)CoopNativeClient.validateFrame(new JsonReader().parse(
                    CoopNativeProtocol.frame(r.driver.journal().snapshot(slot),true,r.party.inputs().lastSequence(slot))),slot);
            System.out.printf("PASS slot=%d native Vertigo pit redirect rejects solo floor fall and keeps movement time%n",r.party.slotOf(h));
        } finally {
            Level.set(pit,old,l);
            Buff.detach(h,Vertigo.class);
            r.party.refreshVision();
        }
    }
    public static void main(String[] args)throws Exception{
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-coop-sewer-hazard-"),"0.3.2fix1",1006);
        if(args[0].equals("summon-read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                Necromancer caster=null;
                for(Mob m:r.floor.mobs)if(m instanceof Necromancer&&((Necromancer)m).coopSummoningCell()>=0){caster=(Necromancer)m;break;}
                check(caster!=null&&Dungeon.depth==7,"pending D7 necromancer restored");
                check(mask(r,1,caster.coopSummoningCell(),16777216),"restored native pending summon warning");
                PrisonActors.completeSummon(r,caster,args[1]);
                System.out.println("PASS cross-JVM native "+args[1]+" warning, spawn, owner and death");
            }return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            if(args[0].equals("summon-write")){
                PrisonActors.travel(r);PrisonActors.fixture(r,args[1],Paths.get(args[2]));return;
            }
            if(args[0].equals("burning")||args[0].equals("gripping")||args[0].equals("geyser")) {
                PrisonActors.travel(r);
            }
            if(args[0].equals("guard")||args[0].equals("dm100")||args[0].equals("skeleton")||args[0].equals("thief")||args[0].equals("thief-pot")||args[0].equals("necromancer")||args[0].equals("spectral")){
                PrisonActors.travel(r);PrisonActors.fixture(r,args[0],null);
            }else scenario(r,args[0]);
        }
    }
    /** Isolated generated D7 fixtures. Travel and placements are not natural playthrough. */
    static final class PrisonActors {
        static void travel(CoopGeneratedRun r)throws Exception {
            CoopSewerBossSmoke.travel(r);
            Mob boss=CoopSewerBossSmoke.boss(r);
            CoopSewerBossSmoke.ability(r,boss,null);
            CoopSewerBossSmoke.finish(r,boss);
            CoopTransitionSmoke.clearThreats(r);descend(r);
            check(Dungeon.depth==7&&r.floor instanceof PrisonLevel,"generated prison");
            CoopTransitionSmoke.clearThreats(r);
        }
        static void completeSummon(CoopGeneratedRun r,Necromancer caster,String kind){
            Level l=r.floor;Hero b=r.party.heroes()[1];
            Mob minion=null;
            for(int i=0;i<400&&minion==null;i++){
                CoopSewerBossSmoke.tick(r);
                for(Mob m:l.mobs)if(m!=caster&&(kind.equals("spectral")?m instanceof Wraith:m instanceof Necromancer.NecroSkeleton))minion=m;
            }
            check(minion!=null&&Actor.findById(minion.id())==minion&&Actor.findChar(minion.pos)==minion,"native minion registered in world");
            if(kind.equals("necromancer")){
                for(int i=0;i<150&&minion.buff(Adrenaline.class)==null;i++)CoopSewerBossSmoke.tick(r);
                check(minion.HP==minion.HT||minion.buff(Adrenaline.class)!=null,"native heal or adrenaline resolved without sprite callback");
            }
            damageBoss(r,caster,b,10000);
            check(!caster.isAlive()&&!minion.isAlive()&&Actor.findById(minion.id())==null,"native caster death releases its actual summoned actor");
        }
        static void fixture(CoopGeneratedRun r,String kind,Path save)throws Exception{
            Hero a=r.party.heroes()[0],b=r.party.heroes()[1];Level l=r.floor;
            // Native item-info strength estimate must not reveal an unidentified +3.
            com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor unknown=new com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor();
            unknown.upgrade(3);unknown.levelKnown=false;
            check(unknown.collect(b.belongings.backpack),"unidentified equipment projection fixture");
            CoopSewerBossSmoke.tick(r);
            int estimateHandle=r.party.itemAccess().inventoryHandle(unknown,b,1);boolean found=false;
            for(CoopWorldJournal.InventoryItem i:r.driver.journal().snapshot(1).inventory)if(i.handle==estimateHandle){
                check(i.equipmentTier==unknown.tier&&i.strengthRequirement==unknown.STRReq(0)&&i.displayedLevel==0&&!i.levelKnown,"native +0 estimate does not reveal hidden level");
                found=true;
            }
            check(found,"own equipment estimate present");
            check(r.driver.journal().snapshot(0).inventory.stream().noneMatch(i->i.handle==estimateHandle),"other recipient never gets private item handle");
            unknown.detachAll(b.belongings.backpack);
            boolean theft=kind.startsWith("thief");
            boolean summon=kind.equals("necromancer")||kind.equals("spectral");
            Mob enemy=theft?new Thief():kind.equals("necromancer")?new Necromancer():kind.equals("spectral")?new SpectralNecromancer():kind.equals("guard")?new Guard():kind.equals("dm100")?new DM100():new Skeleton();
            int pos=-1,victim=-1;
            int range=theft||kind.equals("skeleton")?1:3;
            for(int c=0;c<l.length()&&pos<0;c++){
                if(!l.insideMap(c)||!l.passable[c]||l.pit[c]||l.traps.get(c)!=null||l.distance(a.pos,c)<7||Actor.findChar(c)!=null||a.fieldOfView[c])continue;
                for(int d=0;d<l.length();d++){
                    if(!l.insideMap(d)||!l.passable[d]||l.pit[d]||l.traps.get(d)!=null||l.distance(c,d)!=range
                        ||l.distance(a.pos,d)<7||Actor.findChar(d)!=null||a.fieldOfView[d])continue;
                    Ballistica path=new Ballistica(c,d,Ballistica.PROJECTILE);
                    if(path.collisionPos==d){pos=c;victim=d;break;}
                }
            }
            check(pos>=0,"legal isolated prison actor position");
            moveFixture(r,b,victim);
            Item theftStack=null;int primaryFood=CoopItemTransferSmoke.count(a,Food.class);
            if(theft){
                // Isolate the victim's actual randomUnequipped selection, not the
                // thief's hit, detachment, physical drop or ownership logic.
                for(Item i:new java.util.ArrayList<>(b.belongings.backpack.items))i.detachAll(b.belongings.backpack);
                theftStack=kind.equals("thief")?new Food():new Honeypot();
                theftStack.quantity(3);check(theftStack.collect(b.belongings.backpack),"victim fixture stack");
            }
            enemy.pos=pos;enemy.state=enemy.HUNTING;l.mobs.add(enemy);Actor.addDelayed(enemy,0);
            enemy.beckon(b.pos);r.party.refreshVision();
            int hp=b.HP,partner=a.HP;long taken=r.party.combatStats().run(1).taken,spend=a.actionSpendCount();
            if(summon){
                Necromancer caster=(Necromancer)enemy;int warning=-1;
                for(int i=0;i<400;i++){
                    warning=caster.coopSummoningCell();
                    if(warning>=0)break;
                    CoopSewerBossSmoke.tick(r);
                }
                check(warning>=0&&l.distance(warning,b.pos)<=1,"native summoning target near actual secondary");
                check(mask(r,1,warning,16777216)&&!mask(r,0,warning,16777216),"native pending summon warning per recipient");
                CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(1),true,r.party.inputs().lastSequence(1))),1);
                if(save!=null){
                    Files.createDirectories(save);
                    try(CoopRoomStore store=new CoopRoomStore(save)){store.write(r.checkpoint());}
                    System.out.println("PASS saved D7 "+kind+" pending native summoning");
                    return;
                }
                completeSummon(r,caster,kind);
            } else if(theft){
                Thief thief=(Thief)enemy;
                for(int i=0;i<300&&thief.item==null;i++)CoopSewerBossSmoke.tick(r);
                Item carried=thief.item;
                check(carried!=null&&carried.quantity()==1&&theftStack.quantity()==2&&thief.state==thief.FLEEING,"native thief steals one secondary unit then flees");
                check(CoopItemTransferSmoke.count(a,Food.class)==primaryFood,"primary inventory unmodified");
                if(kind.equals("thief-pot"))check(carried instanceof Honeypot.ShatteredPot&&l.mobs.stream().anyMatch(m->m instanceof Bee&&((Bee)m).potHolderID()==thief.id()&&Actor.findById(m.id())==m),"stolen pot spawns real bee linked to thief");
                int drop=thief.pos;damageBoss(r,thief,b,10000);
                check(thief.item==null&&!thief.isAlive(),"thief killed and carried unit released");
                Heap heap=l.heaps.get(drop);check(heap!=null&&heap.items.stream().anyMatch(i->i==carried),"stolen original object in physical heap exactly once");
                if(kind.equals("thief-pot"))check(l.mobs.stream().anyMatch(m->m instanceof Bee&&((Bee)m).potPos()==drop&&((Bee)m).potHolderID()==-1),"bee linked to dropped pot");
                else{
                    moveFixture(r,b,drop);
                    check(CoopItemTransferSmoke.count(b,Food.class)==2,"two retained original food units before ground pickup");
                    // A real thief death may also generate ordinary loot or
                    // land on an existing pile. The wire handle represents
                    // its CURRENT top, not necessarily the stolen object.
                    // Collect the disclosed top through actual authority
                    // actions until the carried instance is exposed.
                    boolean recovered=false;
                    for(int attempt=0;attempt<12&&!recovered;attempt++){
                        Heap pile=l.heaps.get(drop);
                        check(pile!=null&&pile.items.contains(carried),"carried original unit remains until actual pickup");
                        Item top=pile.peek();
                        int countBefore=CoopItemTransferSmoke.count(b,Food.class);
                        if(top.getClass()==Gold.class){
                            CoopDartSearchSmoke.send(r,b,Kind.PICKUP_GOLD,-1);
                        }else if(CoopParty.supportedKey(top)){
                            CoopDartSearchSmoke.send(r,b,Kind.PICKUP_KEY,-1);
                        }else{
                            int handle=-1;
                            for(CoopWorldJournal.HeapView hv:r.driver.journal().snapshot(1).visibleHeaps)
                                if(hv.cell==drop&&(hv.pickupSlotMask&2)!=0)handle=hv.itemHandle;
                            check(handle>0,"actual projected top item is collectible: "+top.getClass().getSimpleName());
                            int units=top.getClass()==Food.class?top.quantity():0;
                            CoopItemTransferSmoke.act(r,b,Kind.PICKUP_ITEM,handle,0,true);
                            check(CoopItemTransferSmoke.count(b,Food.class)==countBefore+units,
                                    "only actual picked food units added: "+top.getClass().getSimpleName());
                            if(top==carried){
                                check(units==1,"exact stolen physical unit, not a different pile item");
                                Heap remaining=l.heaps.get(drop);
                                check(remaining==null||!remaining.items.contains(carried),"picked original carried instance removed from ground");
                                recovered=true;
                            }
                        }
                    }
                    check(recovered,"recover original stolen food through real top-item actions");
                }
            } else if(kind.equals("skeleton")){
                damageBoss(r,enemy,b,10000);
                check(!enemy.isAlive()&&b.HP<hp,"native skeleton bone explosion hits secondary victim");
            } else {
                for(int i=0;i<600;i++){
                    if(kind.equals("guard")&&b.pos!=victim&&b.buff(Cripple.class)!=null)break;
                    if(kind.equals("dm100")&&r.party.combatStats().run(1).taken>taken)break;
                    CoopSewerBossSmoke.tick(r);
                }
                if(kind.equals("guard"))check(b.pos!=victim&&l.distance(enemy.pos,b.pos)==1&&b.buff(Cripple.class)!=null,"native guard chain and cripple secondary");
                else check(l.distance(enemy.pos,b.pos)>1&&r.party.combatStats().run(1).taken>taken,"native ranged lightning damage without adjacency; hp "+hp+"->"+b.HP+" dist="+l.distance(enemy.pos,b.pos)+" taken="+taken+"->"+r.party.combatStats().run(1).taken+" enemy="+enemy.pos+" victim="+b.pos);
            }
            check(a.HP>=partner&&Dungeon.hero==a&&Actor.findChar(b.pos)==b,"no primary bleed/target swap or phantom occupancy");
            for(int i=0;i<200&&a.actionSpendCount()==spend;i++)CoopSewerBossSmoke.tick(r);
            check(a.actionSpendCount()>spend,"partner still has independent action");
            for(int slot=0;slot<2;slot++)CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(slot),true,r.party.inputs().lastSequence(slot))),slot);
            System.out.println("PASS native D7 "+kind+" actual secondary victim and independent authority clock");
        }
    }
}
