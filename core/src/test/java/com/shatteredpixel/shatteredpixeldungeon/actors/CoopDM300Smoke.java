package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.watabou.utils.Random;
import java.nio.file.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopFirstShopSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.*;

public final class CoopDM300Smoke {
    public static long seed(){
        for(long i=123456789L;i<123457000L;i++){
            Random.pushGenerator(i+1000000L);int prison=Random.Int(2);Random.popGenerator();
            if(prison==1&&!Dungeon.huntressBossForSeed(i))return i;
        }
        throw new AssertionError("natural Rogue and DM300 branches");
    }
    static DM300 boss(CoopGeneratedRun r){
        for(Mob m:r.floor.mobs)if(m instanceof DM300)return (DM300)m;
        throw new AssertionError("registered native DM300");
    }
    static Pylon active(CoopGeneratedRun r){
        Pylon active=null;
        for(Mob m:r.floor.mobs)if(m instanceof Pylon&&m.alignment==Char.Alignment.ENEMY){
            check(active==null,"exactly one active tower");active=(Pylon)m;
        }
        check(active!=null,"native active tower");return active;
    }
    static boolean safe(CoopGeneratedRun r,int cell){
        return r.floor.insideMap(cell)&&r.floor.passable[cell]&&!r.floor.pit[cell]&&Actor.findChar(cell)==null;
    }
    static void event(CoopGeneratedRun r,Runnable call){
        boolean[] done={false};
        Actor.addDelayed(new Actor(){
            {actPriority=VFX_PRIO;}
            @Override protected boolean act(){call.run();done[0]=true;Actor.remove(this);return true;}
        },0);
        for(int i=0;!done[0];i++){check(i<100,"authority event");next(r);}
    }
    public static void prepare(CoopGeneratedRun r,boolean challenge){prepare(r,challenge?Challenges.STRONGER_BOSSES:0);}
    static void travelToCaves(CoopGeneratedRun r,int challenges){
        CoopRogueBossSmoke.enter(r,false);
        CoopRogueBossSmoke.finish(r,false);
        for(int d=11;d<15;d++){
            check(Dungeon.depth==d,"natural floor "+d);
            CoopTransitionSmoke.clearThreats(r);
            if(d==14)Dungeon.challenges|=challenges;
            descend(r);
        }
        check(Dungeon.depth==15,"native actual D15");
        Hero[] h=r.party.heroes();h[0].HT=h[1].HT=h[0].HP=h[1].HP=2000;
    }
    static void prepare(CoopGeneratedRun r,int challenges){
        travelToCaves(r,challenges);
        check(r.floor instanceof CavesBossLevel,"native DM300 floor");
    }
    static int[] entryPair(CoopGeneratedRun r){
        for(int cell=0;cell<r.floor.length();cell++){
            if(!safe(r,cell)||r.floor.distance(cell,CavesBossLevel.pylonPositions[2])!=3)continue;
            for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int from=cell+off;
                if(safe(r,from)&&r.floor.adjacent(from,cell)&&r.floor.distance(from,CavesBossLevel.pylonPositions[2])>3)return new int[]{from,cell};
            }
        }
        throw new AssertionError("natural pylon path");
    }
    public static int prepareNetwork(CoopGeneratedRun r){
        prepare(r,false);
        Hero[] h=r.party.heroes();int[] pair=entryPair(r);
        moveFixture(r,h[0],CoopTransitionSmoke.adjacent(r.floor,r.floor.entrance()));
        moveFixture(r,h[1],pair[0]);
        Actor.addDelayed(new Actor(){
            {actPriority=VFX_PRIO;}
            @Override protected boolean act(){
                for(Mob m:r.floor.mobs)if(m instanceof DM300){
                    m.damage(10000,h[1],DamageTag.PHYSICAL);
                    Actor.remove(this);return true;
                }
                spend(TICK);return true;
            }
        },0);
        return pair[1];
    }
    static void enter(CoopGeneratedRun r){
        Hero[] h=r.party.heroes();int[] pair=entryPair(r);
        moveFixture(r,h[0],r.floor.entrance());moveFixture(r,h[1],pair[0]);
        act(r,h[1],Kind.CELL,pair[1]);
        check(!r.floor.locked&&r.floor.mobs.stream().noneMatch(x->x instanceof DM300),"not seal partner on entrance");
        moveFixture(r,h[0],CoopTransitionSmoke.adjacent(r.floor,r.floor.entrance()));
        act(r,h[1],Kind.CELL,pair[0]);act(r,h[1],Kind.CELL,pair[1]);
        check(r.floor.locked&&r.floor.map[r.floor.entrance()]==Terrain.WALL,"secondary member triggers actual seal");
        DM300 b=boss(r);check(Actor.findById(b.id())==b&&r.floor.openSpace[b.pos]&&countAsh(r)==0,"actual native boss actor");
        for(Hero member:h)check(member.buff(LockedFloor.class)!=null,"both lock");
        System.out.println("PASS native D15 secondary entrant, wait for companion and actual registered DM300");
    }
    static void hit(CoopGeneratedRun r,Mob b,Hero h,int dmg){
        // Sample inside the same native event: DM-300 can gain or lose
        // its wire shield while waiting for this actor, and effective output
        // explicitly includes absorbed shields, not only red HP.
        event(r,()->{
            int hp=b.HP,shield=b.shielding();
            long dealt=r.party.combatStats().run(r.party.slotOf(h)).dealt;
            b.damage(dmg,h,DamageTag.PHYSICAL);
            long effective=(long)Math.max(0,hp-b.HP)+Math.max(0,shield-b.shielding());
            check(r.party.combatStats().run(r.party.slotOf(h)).dealt-dealt==effective,
                    "actual damage stats including absorbed barrier, not inflated");
        });
    }
    static void hud(CoopGeneratedRun r,DM300 b){
        for(int slot=0;slot<2;slot++){
            CoopWorldJournal.Frame f=r.driver.journal().snapshot(slot);
            check(f.boss!=null&&f.boss.hp==b.HP&&f.boss.pylonsActivated==b.pylonsActivated&&f.boss.supercharged==b.supercharged,"same boss phase");
            JsonValue j=new JsonReader().parse(CoopNativeProtocol.frame(f,true,r.party.inputs().lastSequence(slot))).get("boss");
            check(j.getBoolean("supercharged")==b.supercharged&&j.getInt("pylonsTotal")==b.totalPylonsToActivate()&&j.get("cell")==null,"native wire charge");
        }
    }
    static void charged(CoopGeneratedRun r){
        DM300 b=boss(r);Hero[] h=r.party.heroes();
        hit(r,b,h[1],10000);
        check(b.supercharged&&b.pylonsActivated==1&&b.HP==b.HT/(b.totalPylonsToActivate()+1)*b.totalPylonsToActivate(),"native first threshold");
        hud(r,b);Pylon tower=active(r);
        long dmg=r.party.combatStats().run(1).dealt;
        hit(r,b,h[1],10000);
        check(r.party.combatStats().run(1).dealt==dmg&&b.supercharged,"charge invulnerability");
        check(r.floor.blobs.get(CavesBossLevel.PylonEnergy.class).volume>0,"original electric terrain registered");
        Pylon neutral=null;for(Mob m:r.floor.mobs)if(m instanceof Pylon&&m.alignment==Char.Alignment.NEUTRAL){neutral=(Pylon)m;break;}
        check(neutral!=null,"inactive tower");
        int hp=neutral.HP;hit(r,neutral,h[0],10000);check(neutral.HP==hp,"neutral tower immune");
        System.out.println("PASS original first threshold, true invulnerability, public charge, active and neutral pylons");
    }
    static void removeTower(CoopGeneratedRun r){
        DM300 b=boss(r);Pylon p=active(r);
        Hero a=r.party.heroes()[0],h=r.party.heroes()[1];
        int cell=p.nextShockCells().get(0);
        if(safe(r,cell))moveFixture(r,h,cell);
        else moveFixture(r,h,CoopTransitionSmoke.adjacent(r.floor,p.pos));
        r.party.refreshVision();
        int[] masks=r.driver.journal().snapshot(1).hazards();boolean show=false;
        for(int i=0;i<masks.length;i+=2)if((masks[i+1]&(2048|8192))!=0)show=true;
        check(show,"visible original electricity warning");
        long damage=r.party.combatStats().run(1).taken;
        int hp=h.HP;
        for(int i=0;i<100&&r.party.combatStats().run(1).taken==damage;i++)next(r);
        check(r.party.combatStats().run(1).taken>damage&&h.HP<hp,"native hostile pylon or ground damage on companion");
        hit(r,p,a,10000);
        check(!p.isAlive()&&!b.supercharged&&r.floor.locked&&countAsh(r)==0,"pylon dies once without ash and ends charge");
        System.out.println("PASS original tower electricity, visible warning, second hero damage and charge loss");
    }
    static void natural(CoopGeneratedRun r){
        DM300 b=boss(r);Hero[] h=r.party.heroes();
        int far=-1;for(int c=0;c<r.floor.length();c++)if(safe(r,c)&&(far<0||r.floor.distance(c,b.pos)>r.floor.distance(far,b.pos)))far=c;
        moveFixture(r,h[0],far);moveFixture(r,h[1],CoopTransitionSmoke.adjacent(r.floor,b.pos));
        for(int i=0;!((b.enemy()==h[1])&&(b.buff(DM300.PendingCoopGas.class)!=null
                ||b.buff(DM300.FallingRockBuff.class)!=null||r.floor.blobs.get(ToxicGas.class)!=null));i++){
            check(i<400,"actual enemy actor targeting second and using ability");next(r);
        }
        System.out.println("PASS native DM300 actual AI selects companion and uses native attack");
    }
    static void pending(CoopGeneratedRun r){
        DM300 b=boss(r);Hero h=r.party.heroes()[1];
        moveFixture(r,h,CoopTransitionSmoke.adjacent(r.floor,b.pos));
        event(r,()->{b.notice();b.ventGas(h);b.dropRocks(h);});
        check(b.buff(DM300.PendingCoopGas.class)!=null&&b.buff(DM300.FallingRockBuff.class)!=null,"two native pending actors");
    }
    static void resumePending(CoopGeneratedRun r){
        DM300 b=boss(r);
        DM300.PendingCoopGas g=b.buff(DM300.PendingCoopGas.class);
        DM300.FallingRockBuff k=b.buff(DM300.FallingRockBuff.class);
        check(g!=null&&k!=null&&Actor.findById(g.id())==g&&Actor.findById(k.id())==k&&k.warningCells().length>0,"both pending actors restored");
        for(int i=0;b.buffs(DM300.PendingCoopGas.class).contains(g)||b.buffs(DM300.FallingRockBuff.class).contains(k);i++){
            check(i<150,"native restored delayed events settle");next(r);
        }
        check(r.floor.blobs.get(ToxicGas.class)!=null&&r.floor.blobs.get(ToxicGas.class).volume>0,"native restored gas emitted");
        System.out.println("PASS native delayed gas and rock actors restored and settled");
    }
    static void abilities(CoopGeneratedRun r){
        DM300 b=boss(r);Hero a=r.party.heroes()[0],h=r.party.heroes()[1];
        int near=CoopTransitionSmoke.adjacent(r.floor,b.pos);
        moveFixture(r,h,near);
        // Actual native ability methods in scheduled authority events; no manual damage or synthetic blobs.
        event(r,()->b.ventGas(h));
        check(b.buff(DM300.PendingCoopGas.class)!=null||r.floor.blobs.get(ToxicGas.class)!=null,"native delayed gas");
        for(int i=0;r.floor.blobs.get(ToxicGas.class)==null;i++){check(i<100,"gas pending");next(r);}
        check(r.floor.blobs.get(ToxicGas.class).volume>0,"actual native toxin");
        event(r,()->b.dropRocks(h));
        DM300.FallingRockBuff rocks=b.buff(DM300.FallingRockBuff.class);
        check(rocks!=null&&rocks.warningCells().length>0,"original pending rock cells");
        int[] masks=r.driver.journal().snapshot(1).hazards();boolean warning=false;
        for(int i=0;i<masks.length;i+=2)if((masks[i+1]&4096)!=0)warning=true;
        check(warning,"native rocks visible projection");
        int at=-1;for(int c:rocks.warningCells())if(safe(r,c)){at=c;break;}
        check(at>=0,"native pending rock legal fixture");moveFixture(r,h,at);
        long before=r.party.combatStats().run(1).taken;
        for(int i=0;b.buffs(DM300.FallingRockBuff.class).contains(rocks);i++){check(i<150,"native rock falls");next(r);}
        check(h.buff(Paralysis.class)!=null&&r.party.combatStats().run(1).taken>before,"actual delayed rock damage/paralysis");
        System.out.println("PASS original gas and rock fall actor, secondary knockback/visible warning/damage");
    }
    static void finish(CoopGeneratedRun r){finish(r,false);}
    static void finish(CoopGeneratedRun r,boolean downed){
        DM300 b=boss(r);Hero[] h=r.party.heroes();
        for(int i=0;b.isAlive();i++){
            check(i<10,"boss phase progress");
            if(b.supercharged)removeTower(r);else{
                if(downed&&b.pylonsActivated==b.totalPylonsToActivate()){
                    r.party.defeat(h[1]);r.party.refreshVision();hit(r,b,h[0],10000);
                }else hit(r,b,h[i%2],10000);
            }
        }
        check(!r.floor.locked&&Actor.findById(b.id())==null&&countAsh(r)==1&&((CavesBossLevel)r.floor).ordinaryBossDefeated(),"one true death and gate");
        for(Hero hero:h)check(hero.buff(LockedFloor.class)==null,"both unlocked");
        b.die(h[0]);check(countAsh(r)==1,"no duplicate ash");
        if(downed){
            check(r.party.life(1)==CoopParty.Life.DOWNED,"final victory retains teammate");
            moveFixture(r,h[0],CoopTransitionSmoke.adjacent(r.floor,h[1].pos));
            com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing potion=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing();
            potion.identify();check(potion.collect(h[0].belongings.backpack),"rescue fixture potion");
            act(r,h[0],Kind.RESCUE,h[1].id());
            for(int i=0;r.party.life(1)!=CoopParty.Life.ACTIVE;i++){check(i<200,"rescue after DM300");next(r);}
            System.out.println("PASS native DM300 final victory with downed companion, actual rescue");
        }
        CoopTransitionSmoke.clearThreats(r);
        // Natural paralysis and attack recovery can still be running after victory.
        for(int i=0;h[0].paralysed>0||h[1].paralysed>0||h[0].rooted||h[1].rooted
                ||r.driver.recovery(0)!=null||r.driver.recovery(1)!=null;i++){
            check(i<200,"finish native recovery after boss");next(r);
        }
        descend(r);check(Dungeon.depth==16,"native D16 transition");
        System.out.println("PASS native DM300 all original tower thresholds, true death, one ash, unlocked D16");
    }
    public static void main(String[] args)throws Exception{
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-dm300-"),"0.3.2fix1",1006);
        if(args.length>0&&args[0].startsWith("read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[1]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                if(args[0].equals("read-pending")){
                    resumePending(r);charged(r);finish(r);
                }else{
                    check(boss(r).supercharged&&boss(r).pylonsActivated==1&&r.floor.locked,"active charge restored");
                    hud(r,boss(r));active(r);finish(r);
                    System.out.println("PASS DM300 phase and electric terrain restored");
                }
            }return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(seed(),HeroClass.WARRIOR,HeroClass.MAGE)){
            String mode=args.length==0?"":args[0];
            prepare(r,"extreme".equals(mode)?Challenges.STRONGER_BOSSES|Challenges.EXTREME_ENVIRONMENT:
                    "challenge".equals(mode)?Challenges.STRONGER_BOSSES:0);enter(r);
            if(args.length>0&&args[0].equals("natural")){natural(r);return;}
            if(args.length>0&&args[0].equals("write-pending")){
                pending(r);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[1]))){store.write(r.checkpoint());}
                System.out.println("PASS pending gas/rock native actors saved");return;
            }
            abilities(r);charged(r);
            if(args.length>0&&args[0].equals("write")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[1]))){store.write(r.checkpoint());}
                System.out.println("PASS native DM300 charge checkpoint");
            }else finish(r,"downed".equals(mode));
        }
    }
}
