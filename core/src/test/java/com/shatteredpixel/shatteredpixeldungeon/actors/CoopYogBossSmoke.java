package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogFist;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.watabou.utils.PathFinder;
import java.nio.file.*;
import java.util.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopFirstShopSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopDM300Smoke.event;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopDM300Smoke.safe;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/**
 * Native floor/actor regression. Takes a real mainline D24 checkpoint, not a
 * fabricated boss room. Fixture positions, high HP and direct fist death
 * isolate the native gate, warning and stage lifecycle. They are not a full
 * graphical-client playthrough or a balance/normal-damage test.
 */
public final class CoopYogBossSmoke {
    static final int WARNING=131072;
    public static CoopGeneratedRun restore(Path path)throws Exception{
        try(CoopRoomStore store=new CoopRoomStore(path)){
            CoopGeneratedRun r=CoopGeneratedRun.restore(store.read());
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
            return r;
        }
    }
    static YogDzewa boss(CoopGeneratedRun r){
        for(Mob m:r.floor.mobs)if(m instanceof YogDzewa)return (YogDzewa)m;
        throw new AssertionError("actual native Yog");
    }
    static List<YogFist> fists(CoopGeneratedRun r){
        ArrayList<YogFist> found=new ArrayList<>();
        for(Mob m:r.floor.mobs)if(m instanceof YogFist)found.add((YogFist)m);
        return found;
    }
    static int[] entrancePair(CoopGeneratedRun r){
        int entrance=r.floor.entrance();
        for(int c=0;c<r.floor.length();c++){
            if(!safe(r,c)||r.floor.distance(entrance,c)!=2)continue;
            for(int off:PathFinder.NEIGHBOURS8){
                int from=c+off;
                if(safe(r,from)&&r.floor.adjacent(from,c)&&r.floor.distance(entrance,from)==1)return new int[]{from,c};
            }
        }
        throw new AssertionError("actual entrance approach");
    }
    static int far(CoopGeneratedRun r,int origin){
        int cell=-1;
        for(int c=0;c<r.floor.length();c++)if(safe(r,c)&&r.floor.distance(r.floor.entrance(),c)>=2
                &&(cell<0||r.floor.distance(origin,c)>r.floor.distance(origin,cell)))cell=c;
        check(cell>=0,"native far cell");return cell;
    }
    public static void descendFromCheckpoint(CoopGeneratedRun r,int challenge){
        check(Dungeon.depth==24&&Dungeon.branch==0&&r.party.bothActive()&&!r.floor.locked,"real active D24 checkpoint required");
        CoopTransitionSmoke.clearThreats(r);
        for(Hero h:r.party.heroes())h.HP=h.HT=2000;
        Dungeon.challenges|=challenge;
        descend(r);
        check(Dungeon.depth==25&&r.floor instanceof HallsBossLevel,"naturally generated D25");
    }
    static void enter(CoopGeneratedRun r){
        Hero[] h=r.party.heroes();
        // Move existing arrivals away from the candidate entrance cells.
        moveFixture(r,h[1],far(r,r.floor.entrance()));
        moveFixture(r,h[0],r.floor.entrance());
        int[] pair=entrancePair(r);
        moveFixture(r,h[1],pair[0]);act(r,h[1],Kind.CELL,pair[1]);
        check(!r.floor.locked&&r.floor.mobs.stream().noneMatch(m->m instanceof YogDzewa),"no premature seal");
        moveFixture(r,h[0],far(r,r.floor.exit()));
        act(r,h[1],Kind.CELL,pair[0]);act(r,h[1],Kind.CELL,pair[1]);
        YogDzewa b=boss(r);
        check(r.floor.locked&&Actor.findById(b.id())==b,"native actor and lock");
        for(Hero member:h)check(member.buff(LockedFloor.class)!=null,"both floor locks");
        if(b.coopPhase()==0){
            event(r,()->b.damage(10000,h[1],DamageTag.PHYSICAL));
            check(b.HP==b.HT,"prior-to-notice invulnerability");
        }
    }
    static void aim(CoopGeneratedRun r){
        YogDzewa b=boss(r);Hero[] h=r.party.heroes();
        moveFixture(r,h[0],far(r,b.pos));
        int near=-1;
        for(int c=0;c<r.floor.length();c++)if(safe(r,c)&&r.floor.distance(c,b.pos)>=2&&r.floor.distance(c,b.pos)<=3
                &&new com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica(c,b.pos,
                com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica.PROJECTILE).collisionPos==b.pos){near=c;break;}
        check(near>=0,"visible near cell");moveFixture(r,h[1],near);
        for(int i=0;b.coopBeamWarningCells().length==0;i++){check(i<600,"natural Yog warning");next(r);}
        check(b.coopAimTargetId()==h[1].id(),"real closer secondary is aimed");
        hud(r,b);
    }
    static void hud(CoopGeneratedRun r,YogDzewa b){
        Set<Integer> danger=new HashSet<>();for(int c:b.coopBeamWarningCells())danger.add(c);
        for(int slot=0;slot<2;slot++){
            CoopWorldJournal.Frame f=r.driver.journal().snapshot(slot);
            check(f.boss!=null&&f.boss.yogPhase==b.coopPhase()&&f.boss.hp==b.HP&&f.boss.yogShielded==b.coopShielded(),"authority boss phase");
            JsonValue packet=new JsonReader().parse(CoopNativeProtocol.frame(f,true,r.party.inputs().lastSequence(slot)));
            JsonValue boss=packet.get("boss");
            check(boss.getInt("yogPhase")==b.coopPhase()&&boss.getBoolean("yogShielded")==b.coopShielded()
                    &&boss.get("cell")==null&&boss.get("coopAimTargetId")==null,"no hidden boss coordinates or aim ID");
            int[] masks=f.hazards();boolean[] fov=f.renderFov();Set<Integer> visible=new HashSet<>();
            for(int i=0;i<masks.length;i+=2){
                check(fov[masks[i]],"hazard only in render FOV");
                if((masks[i+1]&WARNING)!=0)visible.add(masks[i]);
            }
            for(int cell:danger)if(cell>=0&&cell<fov.length&&fov[cell])check(visible.contains(cell),"visible ray is complete");
            for(int cell:visible)check(danger.contains(cell),"no invented warning");
        }
    }
    public static void prepareWarningForNetwork(CoopGeneratedRun r){descendFromCheckpoint(r,0);enter(r);aim(r);}
    static void finishWarning(CoopGeneratedRun r){
        YogDzewa b=boss(r);
        for(int i=0;b.coopBeamWarningCells().length>0;i++){check(i<120,"warning resolves");next(r);}
        check(b.coopAimTargetId()==-1,"old target cleared");hud(r,b);
    }
    static void phases(CoopGeneratedRun r){
        YogDzewa b=boss(r);Hero[] h=r.party.heroes();
        int[] floors={700,400,100};
        for(int phase=1;phase<=3;phase++){
            int slot=phase%2;
            check(b.coopPhase()==phase&&fists(r).isEmpty(),"pre-threshold phase");
            int before=b.HP;long dealt=r.party.combatStats().run(slot).dealt;
            event(r,()->b.damage(10000,h[slot],DamageTag.PHYSICAL));
            check(b.HP==floors[phase-1]&&b.coopPhase()==phase+1&&b.coopShielded(),"real native threshold");
            check(r.party.combatStats().run(slot).dealt-dealt==before-b.HP,"no phantom overkill in stats");
            List<YogFist> group=fists(r);
            check(group.size()==(Dungeon.isChallenged(Challenges.STRONGER_BOSSES)?2:1),"native original fist count");
            Set<Integer> cells=new HashSet<>();
            for(YogFist f:group)check(Actor.findById(f.id())==f&&cells.add(f.pos)&&f.pos!=h[0].pos&&f.pos!=h[1].pos,"registered distinct actors");
            int hp=b.HP;event(r,()->b.damage(10000,h[1-slot],DamageTag.PHYSICAL));
            check(hp==b.HP,"other seat cannot bypass shield");hud(r,b);
            // Explicit death fixtures: this does not test normal fist damage/deferred status.
            for(int i=0;i<group.size();i++){
                YogFist f=group.get(i);event(r,()->f.die(h[slot]));
                check(Actor.findById(f.id())==null&&countAsh(r)==0,"no fist ash");
                if(i+1<group.size())check(b.coopShielded(),"last fist exclusively ends immunity");
            }
        }
        check(b.coopPhase()==5&&!b.coopShielded(),"original final phase");
        event(r,()->b.damage(10000,h[0],DamageTag.PHYSICAL));
        check(!r.floor.locked&&r.floor.map[r.floor.exit()]==Terrain.EXIT&&Actor.findById(b.id())==null
                &&countAsh(r)==1,"one native death, one ash and exit");
        for(Hero member:h)check(member.buff(LockedFloor.class)==null,"both unlocked");
        b.die(h[1]);check(countAsh(r)==1,"no duplicated ash");
    }
    public static void main(String[] args)throws Exception{
        if(args.length<2)throw new IllegalArgumentException("mode and real checkpoint directory required");
        String mode=args[0];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-yog-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=restore(Paths.get(args[1]))){
            if("read-warning".equals(mode)){
                check(Dungeon.depth==25&&boss(r).coopBeamWarningCells().length>0,"persisted native ray");
                hud(r,boss(r));finishWarning(r);phases(r);
            }else{
                descendFromCheckpoint(r,"challenge".equals(mode)?Challenges.STRONGER_BOSSES:0);
                enter(r);aim(r);
                if("write-warning".equals(mode)){
                    check(args.length==3,"output checkpoint directory");
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                }else{
                    finishWarning(r);phases(r);
                    if("write-cleared".equals(mode)){
                        check(args.length==3,"cleared D25 checkpoint directory");
                        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                    }
                }
            }
            System.out.println("PASS native Yog phase/warning regression mode "+mode+" (fixture-assisted)");
        }
    }
    /** Genuine mixed-class specialization through randomly generated mainline,
     * both seat orientations, original D25 and terminal settlement. Only the
     * test fixture accelerates travel, HP and inflicted damage. */
    public static final class FriarTerminal {
        static void supply(CoopGeneratedRun r){
            for(Hero hero:r.party.heroes()){
                hero.HT=hero.HP=2000;hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger.class).level=0;
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Reason reason=hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Reason.class);
                if(reason!=null)reason.reason=100;
            }
        }
        static void prepareMixed(CoopGeneratedRun r,int seat){
            Hero friar=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            check(friar.heroClass==com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.FRIAR
                    &&peer.heroClass==com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.WARRIOR
                    &&friar.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Reason.class)!=null
                    &&peer.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Reason.class)==null,"actual starter class and mixed independent sanity");
            for(Hero owner:r.party.heroes())while(owner.lvl<25)owner.earnExp(owner.maxExp(),com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat.class);
            supply(r);
            java.util.function.Consumer<CoopGeneratedRun> promote=run->{
                supply(run);CoopTenguSmoke.MasterySmoke.claim(run,seat);
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass wanted=seat==0
                        ?com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.PIOUS:com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.ALCHEMIST;
                CoopEquipmentSmoke.act(run,friar,Kind.CHOOSE_SUBCLASS,wanted.ordinal()+1,0,true);
                CoopEquipmentSmoke.act(run,peer,Kind.CHOOSE_SUBCLASS,com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.BERSERKER.ordinal()+1,0,true);
                check(friar.subClass==wanted&&peer.subClass==com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.BERSERKER,"true mixed native mastery");
                CoopDwarfKingRecoverySmoke.waitFor(run,()->run.driver.recovery(0)==null&&run.driver.recovery(1)==null,"actual promotion recovery");
            };
            if(seat==0){CoopRogueBossSmoke.enter(r,false);CoopRogueBossSmoke.finish(r,false,promote);}
            else{CoopTenguSmoke.arrive(r);int id=CoopTenguSmoke.firstPhase(r);CoopTenguSmoke.enterArena(r,id);CoopTenguSmoke.finish(r,false,promote);}
            for(int d=11;d<15;d++){check(Dungeon.depth==d,"actual cave travel");supply(r);CoopTransitionSmoke.clearThreats(r);descend(r);}
            supply(r);
            if(seat==0){CoopDM300Smoke.enter(r);CoopDM300Smoke.finish(r,false);}
            else{CoopHuntressBossSmoke.enter(r);CoopHuntressBossSmoke.warden(r);CoopHuntressBossSmoke.mark(r);CoopHuntressBossSmoke.claim(r);CoopHuntressBossSmoke.teleport(r);CoopHuntressBossSmoke.finish(r,false);}
            for(int d=16;d<20;d++){check(Dungeon.depth==d,"actual city travel");supply(r);CoopTransitionSmoke.clearThreats(r);descend(r);}
            supply(r);CoopDwarfKingRecoverySmoke.enter(r);com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing king=CoopDwarfKingRecoverySmoke.boss(r);
            CoopDwarfKingRecoverySmoke.phase2(r,king,false);CoopDwarfKingRecoverySmoke.clearBoss(r,king);
            CoopTransitionSmoke.clearThreats(r);supply(r);
            int at=findDrop(r,com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown.class);moveFixture(r,friar,at);
            int handle=-1;
            for(CoopWorldJournal.HeapView row:r.driver.journal().snapshot(seat).visibleHeaps)
                if(row.cell==at){check(row.pickupSlotMask==3,"original mixed crown entitlement");handle=row.itemHandle;}
            check(handle>0,"real crown physical handle");CoopEquipmentSmoke.act(r,friar,Kind.PICKUP_ITEM,handle,0,true);
            CoopEquipmentSmoke.act(r,friar,Kind.CHOOSE_ARMOR_ABILITY,seat==0?3:1,0,true);
            CoopEquipmentSmoke.act(r,peer,Kind.CHOOSE_ARMOR_ABILITY,3,0,true);
            check(r.party.crownUnlocked()&&friar.belongings.armor instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.FriarArmor
                    &&peer.belongings.armor instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.WarriorArmor,"actual mixed native class armors");
            CoopDwarfKingRecoverySmoke.waitFor(r,()->r.driver.recovery(0)==null&&r.driver.recovery(1)==null,"actual crown recovery");
            descend(r);
            for(int d=21;d<24;d++){check(Dungeon.depth==d,"actual halls travel");supply(r);CoopTransitionSmoke.clearThreats(r);descend(r);}
            check(Dungeon.depth==24&&r.party.masteryUnlocked()&&r.party.crownUnlocked(),"actual mixed D24");
        }
        static com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Reason reason(Hero h){return h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Reason.class);}
        static boolean panic(Hero h){return h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Panic.class)!=null;}
        static void beam(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            supply(r);enter(r);aim(r);YogDzewa b=boss(r);
            ArrayList<Integer> cells=new ArrayList<>();
            for(int cell:b.coopBeamWarningCells())if(r.floor.insideMap(cell)&&r.floor.passable[cell]&&!r.floor.pit[cell]
                    &&(Actor.findChar(cell)==null||r.party.contains(Actor.findChar(cell))))cells.add(cell);
            check(cells.size()>=2,"actual native beam has two legal cells");
            int c=cells.get(0),d=cells.get(cells.size()-1);
            if(c==p.pos){int t=c;c=d;d=t;}
            moveFixture(r,h,c);moveFixture(r,p,d);
            check(!panic(h)&&!panic(p),"no prior panic from setup");reason(h).reason=100;
            int before=-1;boolean fired=false;
            for(int i=0;b.coopBeamWarningCells().length>0;i++){
                check(i<200,"native beam resolves");
                if(r.driver.due()==b){
                    before=reason(h).reason;next(r);
                    if(b.coopBeamWarningCells().length==0){fired=true;break;}
                }else next(r);
            }
            check(fired&&reason(h).reason==before-25&&panic(h)&&reason(p)==null&&!panic(p),
                    "actual beam costs exactly 25 owner sanity and only Friar panic; before="+before+" after="+reason(h).reason+" peer="+panic(p));
            System.out.println("PASS real Yog native beam personal Friar Reason/Panic, other class unchanged seat="+seat);
        }
        static void stages(CoopGeneratedRun r,int seat){
            YogDzewa b=boss(r);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            int[] floors={700,400,100};
            for(int phase=1;phase<=3;phase++){
                check(b.coopPhase()==phase&&fists(r).isEmpty(),"native stage");
                Hero attacker=(phase%2==0)?h:p;
                event(r,()->b.damage(10000,attacker,DamageTag.PHYSICAL));
                check(b.HP==floors[phase-1]&&b.coopPhase()==phase+1&&b.coopShielded()&&panic(h)&&!panic(p)
                        &&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Panic.class).cooldown()>=24.99f,
                        "actual phase threshold extends only Friar native panic");
                List<YogFist> group=fists(r);
                check(group.size()==1&&Actor.findById(group.get(0).id())==group.get(0),"actual native original fist");
                YogFist fist=group.get(0);event(r,()->fist.die(attacker));
                check(Actor.findById(fist.id())==null&&countAsh(r)==0,"native fist death");
                reason(h).reason=70; // isolate next phase from unrelated test travel or panic pulses
            }
            check(b.coopPhase()==5&&!b.coopShielded(),"native final phase");
            // Both seat orientations exercise original killer-owned Reason reward:
            // one Friar kill, one non-Friar kill, and no shared sanity credit.
            Hero killer=seat==0?h:p;
            int[] before={-1};
            event(r,()->{reason(h).reason=45;before[0]=reason(h).reason;b.damage(10000,killer,DamageTag.PHYSICAL);});
            check(!r.floor.locked&&countAsh(r)==1&&Actor.findById(b.id())==null,"native single actual final death");
            check(seat==0?reason(h).reason==100&&!panic(h):reason(h).reason==before[0]&&panic(h),"native killing-seat Yog sanity reward and panic removal");
            check(!panic(p)&&reason(p)==null,"non-Friar no foreign panic or Reason");
            // Explicit real cleansing potion after the non-Friar killing blow:
            // heal the independent owner's status before testing terminal/ascent.
            if(panic(h)){
                com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing potion=new com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing();
                potion.identify();check(potion.collect(h.belongings.backpack),"actual physical cleansing source");
                CoopEquipmentSmoke.act(r,h,Kind.DRINK_POTION,CoopItemTransferSmoke.handle(r,h,h.belongings.getItem(potion.getClass())),0,true);
                check(!panic(h),"native cleansing after boss");
            }
            System.out.println("PASS actual mixed D25 native phase-only panic and killer-owned reason reward seat="+seat);
        }
        static void save(CoopGeneratedRun r,String path)throws Exception{
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(r.checkpoint());}
        }
        static void state(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            check(h.heroClass==com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.FRIAR&&reason(h)!=null&&reason(h).target==h
                    &&reason(p)==null&&h.belongings.armor instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.FriarArmor
                    &&p.belongings.armor instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.WarriorArmor,"persisted actual mixed class kit and private Reason");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1],path=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-friar-terminal-"),"0.3.2fix1",1006);
            if(mode.equals("write")){
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass f=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.FRIAR,w=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.WARRIOR;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopClericSmoke.FriarAdmission.seed(seat),seat==0?f:w,seat==1?f:w)){
                    prepareMixed(r,seat);save(r,path+"-d24");
                    descendFromCheckpoint(r,0);beam(r,seat);stages(r,seat);state(r,seat);
                    CoopDwarfKingRecoverySmoke.waitFor(r,()->r.driver.recovery(0)==null&&r.driver.recovery(1)==null,"native postboss recovery");
                    save(r,path+"-cleared");
                }
            }else if(mode.equals("finish")){
                try(CoopGeneratedRun r=restore(Paths.get(path+"-cleared"))){
                    state(r,seat);supply(r);
                    if(seat==0){CoopEndgameSmoke.prepare(r);CoopEndgameSmoke.victory(r);}
                    else{CoopAscentSmoke.enter(r);CoopAscentSmoke.killReceipt(r);CoopAscentSmoke.returnSurface(r);}
                    state(r,seat);save(r,path);
                    System.out.println("PASS true mixed Friar "+(seat==0?"D26 terminal":"D1 ascent")+" victory seat="+seat);
                }
            }else try(CoopGeneratedRun r=restore(Paths.get(path))){
                if(seat==0)CoopEndgameSmoke.verifyWon(r);else CoopAscentSmoke.verifyWon(r);
                state(r,seat);System.out.println("PASS fresh JVM mixed Friar final settlement seat="+seat);
            }
        }
    }
}
