package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SuperNovaTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ShadowCaster;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.watabou.utils.Bundle;
import com.watabou.utils.Point;
import com.watabou.utils.Random;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopNovaReturnCrossSmoke.*;

/** Whole-domain native Nova admission excludes transitions. Exercise the
 * dynamic case: a real cast behind a closed door, native movement opens it,
 * then a paused warning legally reaches the actual entrance before return. */
public final class CoopNovaReturnEntranceSmoke {
    static boolean[] sight(Level floor,int c,int radius){
        boolean[] cells=new boolean[floor.length()];Point p=floor.cellToPoint(c);
        ShadowCaster.castShadow(p.x,p.y,floor.width(),cells,floor.solid,radius);return cells;
    }
    static void next(CoopGeneratedRun r){CoopWandAreaSmoke.next(r);}
    static void move(CoopGeneratedRun r,Hero h,int c){
        check(r.driver.due()==h&&r.floor.adjacent(h.pos,c)&&Actor.findChar(c)==null,"actual adjacent actor movement");
        long spends=h.actionSpendCount();seq(r);
        CoopTransitionSmoke.submit(r,r.party.slotOf(h),Kind.CELL,c);
        CoopTransitionSmoke.advance(r);
        check(h.pos==c&&h.actionSpendCount()==spends+1,"ordinary movement action actually spent");
    }
    static boolean safe(Level floor,int c){return floor.insideMap(c)&&floor.passable[c]&&!floor.pit[c]
            &&!floor.solid[c]&&floor.traps.get(c)==null&&floor.plants.get(c)==null;}
    static boolean outside(Level floor,boolean[] max,int c){
        int w=floor.width();
        for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
            int n=c+dx+dy*w;if(n>=0&&n<max.length&&max[n])return false;
        }
        return true;
    }
    static int escape(Level floor,Hero h,boolean[] max,boolean alreadyMoved){
        if(outside(floor,max,h.pos)&&alreadyMoved)return -1;
        int[] first=new int[floor.length()];Arrays.fill(first,-1);
        ArrayDeque<Integer> queue=new ArrayDeque<>();
        queue.add(h.pos);first[h.pos]=h.pos;
        int w=floor.width();
        while(!queue.isEmpty()){
            int c=queue.removeFirst();
            if(c!=h.pos&&outside(floor,max,c))return first[c];
            for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
                int n=c+dx+dy*w;
                if(n<0||n>=first.length||first[n]!=-1||!safe(floor,n)
                        ||!floor.adjacent(c,n)||Actor.findChar(n)!=null)continue;
                first[n]=c==h.pos?n:first[c];queue.add(n);
            }
        }
        throw new AssertionError("no escaped warning route");
    }
    static Bundle savedOffer(CoopGeneratedRun r){
        return r.checkpoint().getBundle("party").getBundle("wondrous_return").getBundle("offer");
    }
    static void checkClockAndFrame(CoopGeneratedRun r,Bundle proof){
        float created=proof.getFloat("created"),expires=proof.getFloat("expires");
        double exact=(double)created+6d;
        float expected=(float)Math.min(6d,Math.max(0d,exact-Actor.absoluteTime()));
        check(expires==created+6f&&expires-created!=6f
                &&Math.abs(r.party.wondrousReturnRemaining()-expected)<.00001f,
                "canonical saved float sum and exact origin-based countdown");
        for(int slot=0;slot<2;slot++){
            JsonValue frame=new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(slot),true,r.party.inputs().lastSequence(slot)));
            CoopNativeClient.validateFrame(frame,slot);
            check(Math.abs(frame.getFloat("wondrousReturnRemaining")-expected)<.00001f,
                    "actual strict recipient wire frame preserves bounded real countdown");
        }
    }
    static void accept(CoopGeneratedRun r,int seat,Level original,Bundle proof){
        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
        SuperNovaTracker nova=h.buff(SuperNovaTracker.class);
        int entrance=proof.getInt("entrance"),id=proof.getInt("id"),remaining=proof.getInt("left"),radius=proof.getInt("radius");
        boolean[] warning=proof.getBooleanArray("warning");
        int ownHP=h.HP,peerHP=p.HP;
        CoopWondrousReturnSmoke.settle(r,seat,1,entrance,"accept");
        check((original==null||r.floor==original)&&h.pos==entrance&&Actor.findById(id)==nova&&left(nova)==remaining&&nova.coopWarningRadius()==radius
                &&Arrays.equals(warning,nova.coopWarningCells())&&warning[h.pos]&&h.HP==ownHP&&p.HP==peerHP,
                "actual returned entrance is warned immediately, native timer unchanged and no instant harm");
        original=r.floor;int c=nova.pos,door=entrance+2*original.width();
        projection(r,warning);
        check(CoopWandAreaSmoke.hasHazard(r.driver.journal().snapshot(seat),entrance,1024),"caster sees actual warning on their arrival tile");
        boolean[] max=sight(original,c,8);boolean[] moved=new boolean[2];
        seq(r);
        for(int i=0;!(moved[0]&&moved[1]&&outside(original,max,h.pos)&&outside(original,max,p.pos));i++){
            check(i<500&&h.buff(SuperNovaTracker.class)==nova&&left(nova)>0,"both native actors can escape before the original blast deadline");
            Actor actor=r.driver.due();
            if(actor instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)actor))==null){
                Hero hero=(Hero)actor;int slot=r.party.slotOf(hero);
                int step=escape(original,hero,max,moved[slot]);
                if(step>=0){move(r,hero,step);moved[slot]=true;continue;}
            }
            next(r);
        }
        check(h.HP==ownHP&&p.HP==peerHP,"both original heroes acted and escaped before damage");
        int atEscape=left(nova);
        for(int i=0;h.buff(SuperNovaTracker.class)!=null;i++){check(i<500,"actual native final boundary");next(r);}
        check(h.HP==ownHP&&p.HP==peerHP&&r.floor==original&&original.getTransition((LevelTransition.Type)null).cell()==entrance
                &&original.map[door]==Terrain.OPEN_DOOR,"protected-stair dynamic domain dissipates atomically with no blast");
        projection(r,null);
        System.out.println("PASS genuine dynamic entrance Nova return seat "+seat+" paused "+remaining+" escaped "+atEscape);
    }
    static void stored(int seat,String phase,String path)throws Exception{
        boolean after=phase.startsWith("after-");
        String actual=after?path+"-"+phase.substring(6):path;
        try(CoopRoomStore store=new CoopRoomStore(Paths.get(actual))){
            Bundle raw=store.read(),proof=raw.getBundle("entranceProof");
            if(phase.equals("tamper-up")||phase.equals("tamper-down")){
                byte[] original=Files.readAllBytes(Paths.get(actual).resolve("coop-room-v1.dat"));
                Bundle offer=raw.getBundle("party").getBundle("wondrous_return").getBundle("offer");
                float expiry=offer.getFloat("expires");
                offer.put("expires",phase.equals("tamper-up")?Math.nextUp(expiry):Math.nextDown(expiry));
                boolean rejected=false;
                try(CoopGeneratedRun invalid=CoopGeneratedRun.restore(raw)){throw new AssertionError("noncanonical fractional expiry admitted");}
                catch(java.io.IOException e){rejected=e.getCause() instanceof IllegalArgumentException&&e.getCause().getMessage().contains("curse return");}
                catch(IllegalArgumentException e){rejected=e.getMessage().contains("curse return");}
                check(rejected&&Arrays.equals(original,Files.readAllBytes(Paths.get(actual).resolve("coop-room-v1.dat"))),
                        "single-ULP malformed save rejected, actual valid archive untouched");
                return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.restore(raw)){
                Hero h=r.party.heroes()[seat];SuperNovaTracker nova=h.buff(SuperNovaTracker.class);
                r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);seq(r);
                boolean accepted=phase.endsWith("accept");
                if(after){
                    check(r.party.wondrousReturnToken()==0&&r.party.wondrousReturnResolvedOwnerSlot()==seat
                            &&r.party.wondrousReturnResolvedTargetDepth()==1
                            &&r.party.wondrousReturnResolution()==(accepted?CoopWondrousReturn.Resolution.RETURNED:CoopWondrousReturn.Resolution.EXPIRED),
                            "actual fractional terminal receipt survives fresh JVM");
                    check(accepted?Dungeon.depth==1&&nova==null:
                            Dungeon.depth==3&&nova!=null&&nova.id()==proof.getInt("id")&&left(nova)==proof.getInt("left"),
                            "real resolved floor and native Nova lifecycle survive fresh JVM");
                    return;
                }
                check(phase.equals("read-accept")||phase.equals("read-expiry"),"explicit read phase");
                check(Dungeon.depth==3&&r.party.wondrousReturnToken()>proof.getInt("token")
                        &&r.party.floorGeneration()==proof.getLong("generation")+1&&r.party.wondrousReturnOwnerSlot()==seat
                        &&nova!=null&&nova.id()==proof.getInt("id")&&left(nova)==proof.getInt("left")&&nova.coopWarningCells()==null,
                        "actual fresh JVM renews token, preserves exact timer and no off-floor warning");
                Bundle offer=savedOffer(r);
                check(offer.getFloat("created")==proof.getFloat("created")&&offer.getFloat("expires")==proof.getFloat("expires"),
                        "fresh JVM preserves canonical original fractional clock origin exactly");
                checkClockAndFrame(r,proof);
                check(!CoopWondrousReturnSmoke.decision(r,1-seat,Kind.WONDROUS_RETURN_AGREE,proof.getInt("token"),r.party.inputs().epoch()),
                        "old token rejected after restore");
                if(accepted)accept(r,seat,null,proof);
                else{
                    double deadline=(double)proof.getFloat("created")+6d;
                    int token=r.party.wondrousReturnToken();
                    long spent=h.actionSpendCount()+r.party.heroes()[1-seat].actionSpendCount();
                    for(int i=0;r.party.wondrousReturnToken()>0;i++){
                        check(i<500&&left(nova)==proof.getInt("left"),"actual native time, paused off-floor warning");
                        checkClockAndFrame(r,proof);
                        next(r);
                    }
                    check((double)Actor.absoluteTime()>=deadline&&r.party.wondrousReturnResolvedToken()==token
                            &&r.party.wondrousReturnResolution()==CoopWondrousReturn.Resolution.EXPIRED&&Dungeon.depth==3
                            &&r.party.wondrousReturnResolvedDecisionSlot()==-1
                            &&h.actionSpendCount()+r.party.heroes()[1-seat].actionSpendCount()>spent,
                            "exact six-turn native expiration is not early and does not freeze or relocate either player");
                    check(!CoopWondrousReturnSmoke.decision(r,1-seat,Kind.WONDROUS_RETURN_AGREE,token,r.party.inputs().epoch()),"expired token cannot be replayed");
                }
                Bundle resolved=r.checkpoint();resolved.put("entranceProof",proof);
                try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-"+(accepted?"accept":"expiry")))){out.write(resolved);}
            }
        }
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String phase=args.length==1?"local":args[1],path=args.length==1?null:args[2];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-nova-entrance-"),"0.3.2fix1",1006);
        if(!phase.equals("local")&&!phase.equals("write")){
            stored(seat,phase,path);
            System.out.println("PASS actual fractional native return "+seat+" "+phase);
            return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Level original=r.floor;int w=original.width(),entrance=original.getTransition((LevelTransition.Type)null).cell();
            CoopTransitionSmoke.clearThreats(r);
            int old=CoopDuelistSmoke.ElementalWondrousAreaSmoke.fixture(r,seat,"SuperNova");
            Rat target=(Rat)Actor.findChar(old);
            for(Mob mob:r.floor.mobs.toArray(new Mob[0]))if(mob!=target&&mob.alignment==Char.Alignment.ENEMY)mob.destroyWithoutRewards();
            // Actual generated entrance remains unmodified. Arrange a small
            // sealed fixture room south of it; opening the real native door
            // after the cast will expose the entrance through that corridor.
            int c=entrance+4*w,door=entrance+2*w;
            for(int dy=-2;dy<=2;dy++)for(int dx=-3;dx<=3;dx++){
                int n=c+dx+dy*w;
                check(original.insideMap(n)&&original.getTransition(n)==null&&original.traps.get(n)==null
                        &&original.plants.get(n)==null&&original.heaps.get(n)==null,"controlled arena does not replace generated stairs or hazards");
                Level.set(n,Math.abs(dx)==3||Math.abs(dy)==2?Terrain.WALL:Terrain.EMPTY);
            }
            Level.set(door,Terrain.DOOR);
            original.drop(new Gold(1),door); // native door stays open when a heap occupies it
            check(original.passable[entrance]&&original.passable[entrance+w],"actual approach to retained entrance");
            h.pos=c-2;p.pos=door+w;target.pos=c;target.HP=480;target.state=target.PASSIVE;
            h.HT=h.HP=p.HT=p.HP=500;
            CoopDuelistSmoke.ready(r,h);
            float due=Math.max(0,h.cooldown());Actor.rebaseCoopActor(p,due+.125f);Actor.rebaseCoopActor(target,due+1000f);
            r.party.refreshVision();
            long rng=CoopDuelistSmoke.ElementalWondrousAreaSmoke.selectionState(h,target,"SuperNova");
            Level.set(door,Terrain.OPEN_DOOR);r.party.refreshVision();
            check(sight(original,c,8)[entrance]&&!SuperNovaTracker.coopCanArm(h,c,false)
                    &&!ElementalStrike.canAimForCoop(h,c-1)&&Random.coopBaseState()==rng,
                    "legally unarmable original fixed selection if whole warning domain includes native entrance");
            Level.set(door,Terrain.DOOR);r.party.refreshVision();
            check(!sight(original,c,8)[entrance]&&SuperNovaTracker.coopCanArm(h,c,false)&&ElementalStrike.canAimForCoop(h,c-1),"actual closed native door permits safe original cast");
            long own=h.actionSpendCount(),peer=p.actionSpendCount();
            float charge=CoopDuelistSmoke.ElementalStrikeSmoke.armor(h).charge;
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c-1,0,true);
            SuperNovaTracker nova=h.buff(SuperNovaTracker.class);
            check(nova!=null&&nova.pos==c&&nova.target==h&&nova.harmsAllies&&h.actionSpendCount()==own+1&&p.actionSpendCount()==peer
                    &&Math.abs(CoopDuelistSmoke.ElementalStrikeSmoke.armor(h).charge-charge+25f)<.002f,"actual paid negative native Nova");
            // Nothing synthetic is written to the warning/timer. Actual peer
            // movement opens a door, and the next native pulses update sight.
            seq(r);
            for(int i=0;r.driver.due()!=p;i++){check(i<200,"peer enters door");next(r);}
            move(r,p,door);
            check(original.map[door]==Terrain.OPEN_DOOR,"actual native door opened by peer action");
            for(int i=0;r.driver.due()!=p;i++){check(i<200,"peer leaves door");next(r);}
            move(r,p,entrance+w);
            check(original.map[door]==Terrain.OPEN_DOOR&&original.heaps.get(door)!=null,"actual door stays open with native physical heap");
            while(!nova.coopWarningCells()[entrance]){check(left(nova)>1,"native warning reaches entrance before detonation");next(r);}
            check(!Bomb.coopSuperNovaDomain(h,sight(original,c,8),false),"dynamic final blast domain now includes protected stairs");
            CoopTransitionSmoke.clearThreats(r);
            LevelTransition exit=CoopTransitionSmoke.stair(original,LevelTransition.Type.REGULAR_EXIT);
            CoopTransitionSmoke.place(r,exit);CoopTransitionSmoke.untilHero(r);CoopTransitionSmoke.vote(r,exit);
            int remaining=left(nova),id=nova.id(),radius=nova.coopWarningRadius();boolean[] warning=nova.coopWarningCells();
            check(remaining>1&&warning[entrance],"native warning covers actual entrance at departure");
            check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==2,"actual dual stairs");
            check(left(nova)==remaining&&nova.coopWarningCells()==null,"native warning and count paused off-floor");
            CoopTransitionSmoke.clearThreats(r);stair(r);CoopTransitionSmoke.clearThreats(r);
            check(Dungeon.depth==3&&left(nova)==remaining&&nova.coopWarningCells()==null,"second actual dual stair preserves pause");
            int cast=CoopDuelistSmoke.ElementalStrikeSmoke.geometry(r,seat,"Wondrous",false);
            Mob extra=(Mob)Actor.findChar(cast+1);r.floor.mobs.remove(extra);Actor.remove(extra);r.party.refreshVision();
            float fractional=Actor.absoluteTime();
            check(fractional+6f-fractional!=6f&&r.party.canOpenWondrousReturn(h,1),
                    "real native fractional due time must admit canonical rounded offer without an extra WAIT");
            CoopWondrousReturnSmoke.choose(h,Actor.findChar(cast),1);
            CoopWondrousReturnSmoke.Fixture f=new CoopWondrousReturnSmoke.Fixture(r,cast-1,1,seat,original);
            CoopWondrousReturnSmoke.cast(f);
            Bundle offer=savedOffer(r);
            float created=offer.getFloat("created"),expires=offer.getFloat("expires");
            check(expires==created+6f&&expires-created!=6f&&r.party.wondrousReturnRemaining()<=6f,
                    "actual paid fractional offer preserves canonical sum and bounded wire countdown");
            Bundle proof=new Bundle();
            proof.put("id",id);proof.put("left",remaining);proof.put("radius",radius);proof.put("warning",warning);
            proof.put("entrance",entrance);proof.put("created",created);proof.put("expires",expires);
            proof.put("token",r.party.wondrousReturnToken());proof.put("generation",r.party.floorGeneration());
            checkClockAndFrame(r,proof);
            if(phase.equals("write")){
                Bundle checkpoint=r.checkpoint();checkpoint.put("entranceProof",proof);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(checkpoint);}
            }else accept(r,seat,original,proof);
        }
        System.out.println("PASS actual fractional native return "+seat+" "+phase);
    }
}
