package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.function.BooleanSupplier;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopFirstShopSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.next;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.countAsh;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopDM300Smoke.event;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Native original D20 actor/phase/transfer regression. Damage and placement
 * fixtures are intentional, not a full human playthrough. */
public final class CoopDwarfKingRecoverySmoke {
    public static long seed(){return CoopHuntressBossSmoke.seed();}
    static DwarfKing boss(CoopGeneratedRun r){
        for(Mob mob:r.floor.mobs)if(mob instanceof DwarfKing)return (DwarfKing)mob;
        throw new AssertionError("missing actual Dwarf King");
    }
    static ArrayList<Mob> subjects(CoopGeneratedRun r){
        ArrayList<Mob> list=new ArrayList<>();
        for(Mob m:r.floor.mobs)if(m instanceof DwarfKing.DKGhoul||m instanceof DwarfKing.DKMonk
                ||m instanceof DwarfKing.DKWarlock||m instanceof DwarfKing.DKGolem)list.add(m);
        return list;
    }
    static CityBossLevel floor(CoopGeneratedRun r){return (CityBossLevel)r.floor;}
    static int gate(CoopGeneratedRun r){
        for(int cell=r.floor.length()-r.floor.width()-1;cell>=r.floor.width();cell--)
            if(r.floor.passable[cell]&&!floor(r).coopArenaCell(cell)&&floor(r).coopArenaCell(cell-r.floor.width())
                    &&r.floor.passable[cell-r.floor.width()]&&!r.floor.pit[cell])return cell;
        throw new AssertionError("native bottom gate");
    }
    static int inside(CoopGeneratedRun r){return gate(r)-r.floor.width();}
    public static void prepare(CoopGeneratedRun r,int challenge){
        CoopHuntressBossSmoke.prepare(r,0);
        CoopHuntressBossSmoke.enter(r);CoopHuntressBossSmoke.aim(r);CoopHuntressBossSmoke.fire(r);
        CoopHuntressBossSmoke.warden(r);CoopHuntressBossSmoke.mark(r);CoopHuntressBossSmoke.claim(r);
        CoopHuntressBossSmoke.teleport(r);CoopHuntressBossSmoke.finish(r,false);
        for(int depth=16;depth<20;depth++){
            check(Dungeon.depth==depth,"native generated depth");
            CoopTransitionSmoke.clearThreats(r);if(depth==19)Dungeon.challenges|=challenge;descend(r);
        }
        check(Dungeon.depth==20&&r.floor instanceof CityBossLevel&&!r.floor.locked,"native actual D20");
        for(Hero h:r.party.heroes())h.HP=h.HT=2000;
    }
    public static int prepareNetwork(CoopGeneratedRun r){
        prepare(r,0);
        Hero[] h=r.party.heroes();
        int trigger=inside(r);
        int side=-1;
        for(int t:new int[]{trigger-1,trigger+1,trigger-r.floor.width()})
            if(floor(r).coopArenaCell(t)&&r.floor.passable[t]&&Actor.findChar(t)==null){side=t;break;}
        check(side>=0,"arena side for network fixture");moveFixture(r,h[0],side);
        check(floor(r).coopArenaCell(h[0].pos),"first seat arena fixture");
        moveFixture(r,h[1],gate(r));
        return trigger;
    }
    public static void prepareWarningForNetwork(CoopGeneratedRun r){
        prepare(r,0);enter(r);DwarfKing b=boss(r);phase2(r,b,false);
        int warning=b.coopSummoningCells()[0];
        Hero h=r.party.heroes()[1];
        // Place a threatened seat near an existing native summon warning.
        // Do not alter the warning, boss phase, or actor clock.
        if(Actor.findChar(warning)==null&&r.floor.passable[warning])moveFixture(r,h,warning);
        check(r.driver.journal().snapshot(1).renderFov()[warning],"network warning in personal view");
    }
    static void enter(CoopGeneratedRun r){
        Hero[] h=r.party.heroes();int trigger=inside(r),gate=gate(r);
        moveFixture(r,h[0],r.floor.entrance());moveFixture(r,h[1],gate);
        act(r,h[1],Kind.CELL,trigger);
        check(!r.floor.locked&&h[1].pos==trigger,"one seat cannot close the boss gate");
        int side=-1;
        for(int t:new int[]{trigger-1,trigger+1,trigger-r.floor.width()})
            if(floor(r).coopArenaCell(t)&&r.floor.passable[t]&&Actor.findChar(t)==null){side=t;break;}
        check(side>=0,"second arena placement");moveFixture(r,h[0],side);
        act(r,h[1],Kind.CELL,gate);act(r,h[1],Kind.CELL,trigger);
        DwarfKing b=boss(r);
        check(r.floor.locked&&Actor.findById(b.id())==b&&r.party.bothActive(),"two seats seal native boss");
        for(Hero member:h)check(member.buff(LockedFloor.class)!=null,"both lock timers");
        hud(r,b);
    }
    static void waitFor(CoopGeneratedRun r,BooleanSupplier condition,String name){
        for(int i=0;!condition.getAsBoolean();i++){check(i<3000,name);next(r);}
    }
    static void hud(CoopGeneratedRun r,DwarfKing b){
        for(int slot=0;slot<2;slot++){
            CoopWorldJournal.Frame f=r.driver.journal().snapshot(slot);
            check(f.boss!=null&&f.boss.kingPhase==b.coopPhase()&&f.boss.kingShield==b.shielding()
                    &&f.boss.kingDeferred==b.coopDeferredDamage(),"native same king HUD");
            JsonValue json=new JsonReader().parse(CoopNativeProtocol.frame(f,true,r.party.inputs().lastSequence(slot)));
            check(json.get("boss").getInt("kingPhase")==b.coopPhase(),"wire native phase");
            boolean[] fov=f.renderFov();int[] hazards=f.hazards();
            for(int cell:b.coopSummoningCells()){
                boolean shown=false;for(int i=0;i<hazards.length;i+=2)if(hazards[i]==cell&&(hazards[i+1]&65536)!=0)shown=true;
                check(shown==fov[cell],"personal summoning warning filtering");
            }
        }
    }
    static void phase2(CoopGeneratedRun r,DwarfKing b,boolean harsh){
        Hero h=r.party.heroes()[1];
        waitFor(r,()->b.coopSummoningCells().length>0,"actual phase1 summon warning");hud(r,b);
        waitFor(r,()->!subjects(r).isEmpty(),"actual phase1 native subject");
        int hp=b.HP;
        event(r,()->b.damage(10000,h,DamageTag.PHYSICAL));
        if(harsh){
            check(b.HP==hp&&b.coopDeferredDamage()>0,"harsh phase1 native deferred");
            waitFor(r,()->b.coopPhase()==2,"harsh threshold");
        }
        check(b.coopPhase()==2&&b.shielding()==b.HT&&b.HP==(Dungeon.isChallenged(Challenges.STRONGER_BOSSES)?100:50),"native health threshold and barrier");
        int shield=b.shielding();event(r,()->b.damage(10000,h,DamageTag.PHYSICAL));
        check(b.shielding()==shield&&b.coopPhase()==2,"ordinary attacks cannot destroy barrier");
        waitFor(r,()->b.coopSummoningCells().length>0,"phase2 native wave warning");hud(r,b);
    }
    static void phase3(CoopGeneratedRun r,DwarfKing b){
        for(int i=0;b.coopPhase()==2;i++){
            check(i<3000,"native shield waves");
            ArrayList<Mob> active=subjects(r);
            if(active.isEmpty()){next(r);continue;}
            Mob m=active.get(0);
            check(Actor.findById(m.id())==m,"registered native subject");
            Hero attacker=r.party.heroes()[i%2];event(r,()->m.damage(10000,attacker,DamageTag.PHYSICAL));
        }
        check(b.coopPhase()==3&&b.shielding()==0,"native third phase, barrier depleted");hud(r,b);
    }
    static void deferred(CoopGeneratedRun r,DwarfKing b){
        int before=b.HP,old=b.coopDeferredDamage();
        event(r,()->{
            b.damage(300,r.party.heroes()[0],DamageTag.PHYSICAL);
            b.damage(400,r.party.heroes()[1],DamageTag.PHYSICAL);
        });
        check(b.HP==before&&b.coopDeferredDamage()==old+700,"one native boss deferred pool");
        hud(r,b);
    }
    static void finish(CoopGeneratedRun r,DwarfKing b){
        if(b.coopPhase()==2)phase3(r,b);
        if(b.coopPhase()==3&&b.isAlive()&&b.coopDeferredDamage()==0)deferred(r,b);
        waitFor(r,()->!r.floor.mobs.contains(b),"real native dwarf death");
        check(!r.floor.locked&&countAsh(r)==1&&Actor.findById(b.id())==null,"one boss ash and native exit");
        for(Hero h:r.party.heroes())check(h.buff(LockedFloor.class)==null,"both heroes unlocked");
        b.die(r.party.heroes()[1]);check(countAsh(r)==1,"duplicate death no extra ash");
        CoopTransitionSmoke.clearThreats(r);descend(r);
        check(Dungeon.depth==21,"real reciprocal D21 stair");
        System.out.println("PASS native Dwarf King death, wave shield, one ash, D21 (fixture-assisted)");
    }
    static void toD24(CoopGeneratedRun r){
        for(int depth=21;depth<24;depth++){
            check(Dungeon.depth==depth,"native deeper floor");CoopTransitionSmoke.clearThreats(r);descend(r);
        }
        check(Dungeon.depth==24,"native D24 after actual D20 battle");
    }
    static void save(CoopGeneratedRun r,String path)throws Exception{
        try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(r.checkpoint());}
    }
    public static void main(String[] args)throws Exception {
        String mode=args.length==0?"normal":args[0];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-d20-recovery-"),"0.3.2fix1",1006);
        if(mode.startsWith("read")){
            try(CoopGeneratedRun r=CoopYogBossSmoke.restore(Paths.get(args[1]))){
                DwarfKing b=boss(r);
                if("read-wave".equals(mode))check(b.coopPhase()==2&&b.coopSummoningCells().length>0,"native restored warning");
                else check(b.coopPhase()==3&&b.coopDeferredDamage()>0,"native restored deferred debt");
                hud(r,b);finish(r,b);
            }
            return;
        }
        int challenge="stronger".equals(mode)?Challenges.STRONGER_BOSSES:"harsh".equals(mode)?Challenges.STRONGER_BOSSES|Challenges.HARSH_ENVIRONMENT:0;
        try(CoopGeneratedRun r=CoopGeneratedRun.start(seed(),HeroClass.WARRIOR,HeroClass.MAGE)){
            prepare(r,challenge);enter(r);DwarfKing b=boss(r);phase2(r,b,"harsh".equals(mode));
            if("write-wave".equals(mode)){save(r,args[1]);return;}
            phase3(r,b);
            if(!"harsh".equals(mode)||b.coopDeferredDamage()==0)deferred(r,b);
            if("write-deferred".equals(mode)){save(r,args[1]);return;}
            finish(r,b);
            if("write-d24".equals(mode)){toD24(r);save(r,args[1]);System.out.println("PASS generated D24 after native D20 battle (no D20 bypass)");}
        }
    }
}
