package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.WondrousResin;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wondrous;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.PathFinder;
import com.watabou.utils.BArray;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;

/** Ordinary native weapon proc amid actual Gnoll/Crab/Thief actors.
 * Exact selection, affected domain, private cancellation and delayed damage. */
public final class CoopWondrousDomainSmoke {
    public static boolean positive(String k){return k.startsWith("Positive");}
    public static boolean unsafe(String k){return k.endsWith("Unsafe")||k.endsWith("Earlier");}
    static Mob add(CoopGeneratedRun r,Mob mob,int cell,float debt){
        mob.pos=cell;mob.HP=mob.HT=500;mob.state=mob.SLEEPING;
        r.floor.mobs.add(mob);Actor.add(mob);Actor.rebaseCoopActor(mob,debt);return mob;
    }
    public static Bundle fixture(CoopGeneratedRun r,int seat,String k,boolean trace)throws Exception{
        Bundle b=CoopWondrousWeaponSmoke.fixture(r,seat,k,trace);
        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
        Char previous=Actor.findCharById(b.getInt("a"));r.floor.mobs.remove(previous);Actor.remove(previous);
        int c=b.getInt("c"),w=r.floor.width();float debt=Math.max(0,h.cooldown())+1000f;
        Mob target=add(r,new Gnoll(),c,debt),near=add(r,new Crab(),c-2,debt);
        boolean nearSpecial=k.contains("Ooze")&&unsafe(k);
        Mob special=add(r,new Thief(),nearSpecial?c-1-w:c+3+w,debt);
        if(k.contains("Flying"))Buff.affect(target,Levitation.class,20f);
        if(k.contains("Peer"))CoopWandAreaSmoke.allowFriendlyFire(r);
        r.party.refreshVision();
        PathFinder.buildDistanceMap(h.pos,BArray.not(r.floor.solid,null),2);
        check(PathFinder.distance[target.pos]<=2&&PathFinder.distance[near.pos]<=2
                &&(PathFinder.distance[special.pos]<=2)==nearSpecial&&h.canAttack(target)&&r.driver.due()==h,
                "actual non-Rat target and witness, precise original radius domain");
        b.put("a",target.id());b.put("near",near.id());b.put("special",special.id());
        b.put("nearSpecial",nearSpecial);b.put("kind",k);
        return b;
    }
    static String wanted(String k){return k.contains("InterFloor")?"InterFloorTeleport":k.contains("Levitate")?"Levitate":"SelfOoze";}
    static void trace(CoopGeneratedRun r,int seat)throws Exception{
        Bundle b=fixture(r,seat,"PositiveSelfOoze",true);
        Hero h=r.party.heroes()[seat];CoopWondrousWeaponSmoke.TraceWondrous t=
                (CoopWondrousWeaponSmoke.TraceWondrous)((Weapon)h.belongings.weapon).enchantment;
        Random.restoreCoopBase(CoopWondrousWeaponSmoke.TRACE_SEED);
        CoopEquipmentSmoke.act(r,h,Kind.ATTACK,b.getInt("a"),0,true);
        check(t.at>=0,"actual non-Rat native proc boundary");
        long state=CoopWondrousWeaponSmoke.TRACE_SEED;
        for(int i=0;i<300;i++,state=(state*CoopWondrousWeaponSmoke.MULT+CoopWondrousWeaponSmoke.ADD)&CoopWondrousWeaponSmoke.MASK)
            if(state==t.at){System.out.println("TRACE_STEPS "+i);return;}
        throw new AssertionError("native RNG boundary unavailable");
    }
    public static void seed(CoopGeneratedRun r,int seat,String k,Bundle b,int steps)throws Exception{
        Hero h=r.party.heroes()[seat];Weapon weapon=(Weapon)h.belongings.weapon;Char target=Actor.findCharById(b.getInt("a"));
        Method choose=CursedWand.class.getDeclaredMethod("randomValidEffect",Item.class,Char.class,Ballistica.class,boolean.class,boolean.class);
        choose.setAccessible(true);Ballistica bolt=new Ballistica(h.pos,target.pos,Ballistica.STOP_TARGET);
        for(int i=1;i<300000;i++){
            long proc=(314159265L*i)&CoopWondrousWeaponSmoke.MASK;
            Random.restoreCoopBase(proc);if(Random.Float()>=.125f)continue;
            boolean sign=Random.Float()<WondrousResin.positiveCurseEffectChance(h);
            check(sign==positive(k),"actual personal native Resin");
            Object effect=choose.invoke(null,weapon,h,bolt,sign,h.randomMode);
            if(!effect.getClass().getSimpleName().equals(wanted(k)))continue;
            b.put("selectedEnd",Random.coopBaseState());
            long attack=proc;for(int j=0;j<steps;j++)attack=((attack-CoopWondrousWeaponSmoke.ADD)*CoopWondrousWeaponSmoke.INV)&CoopWondrousWeaponSmoke.MASK;
            b.put("attackSeed",attack);b.put("procSeed",proc);Random.restoreCoopBase(attack);return;
        }
        throw new AssertionError("actual native selection unavailable "+k);
    }
    static void ooze(Char target,Hero owner,boolean expected){
        Ooze o=target.buff(Ooze.class);
        check(expected?o!=null&&o.provenOwner()==owner:o==null,"actual radius dose/proven physical owner "+target.getClass().getSimpleName());
    }
    public static void verify(CoopGeneratedRun r,int seat,String k,Bundle b){
        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
        Char a=Actor.findCharById(b.getInt("a")),near=Actor.findCharById(b.getInt("near")),special=Actor.findCharById(b.getInt("special"));
        check(a instanceof Gnoll&&a.HP<500&&a.HP>0&&near instanceof Crab&&near.HP==500
                &&special instanceof Thief&&special.HP==500&&p.HP==100&&h.HP==60,"actual ordinary physical strike, other immediate HP unchanged");
        check(h.belongings.weapon.cursed&&((Weapon)h.belongings.weapon).enchantment.getClass()==Wondrous.class
                &&r.party.wondrousWeaponFizzleSerial(seat)==(unsafe(k)?1:0)
                &&r.party.wondrousWeaponFizzleSerial(1-seat)==0&&r.party.wondrousReturnOffer()==null,
                "actual private selected fizzle only when unsafe, no Crown offer and physical weapon remains cursed");
        if(k.contains("InterFloor")){
            check(Dungeon.depth==(k.endsWith("Earlier")?2:1)&&(h.pos!=b.getInt("hPos"))==!unsafe(k),
                    "actual local relocation or precise earlier-floor refusal, never substituted offer");
        }else if(k.contains("Levitate")){
            check((h.buff(Levitation.class)!=null)==!unsafe(k)&&h.flying==!unsafe(k)
                    &&(a.buff(Levitation.class)!=null)==k.contains("Flying")&&p.buff(Levitation.class)==null
                    &&near.buff(Levitation.class)==null&&special.buff(Levitation.class)==null,
                    "actual original owner-only levitation; unreviewed new nonhero levitation rejected");
        }else{
            ooze(a,h,!unsafe(k));ooze(near,h,!unsafe(k));ooze(special,h,false);
            ooze(h,h,!positive(k)&&!unsafe(k));ooze(p,h,k.contains("Peer")&&!unsafe(k));
        }
        check(Random.coopBaseState()==b.getLong("endSeed"),"exact settled native RNG restored");
    }
    static void pulse(CoopGeneratedRun r,int seat,Char target){
        Ooze o=target.buff(Ooze.class);Hero h=r.party.heroes()[seat];
        check(o!=null&&o.provenOwner()==h,"actual restored native DoT actor");
        int hp=target.HP;long dealt=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
        for(Actor a:Actor.all())if(a!=o)Actor.rebaseCoopActor(a,30f);
        Actor.rebaseCoopActor(o,0f);check(r.driver.due()==o,"actual Ooze actor due");
        Random.restoreCoopBase(0L);check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual original early-depth Ooze tick");
        check(target.HP==hp-1&&r.party.combatStats().run(seat).dealt==dealt+1&&r.party.combatStats().run(1-seat).dealt==other,
                "actual delayed non-Rat damage credited solely real physical weapon owner");
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String k=args[1],phase=args[2],path=args[3];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("native-nonrat-wondrous-"),"0.3.2fix1",1006);
        if(phase.equals("trace")){
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){trace(r,seat);}return;
        }
        if(phase.equals("write")){
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                Bundle b=fixture(r,seat,k,false);seed(r,seat,k,b,Integer.parseInt(args[4]));
                Bundle root=r.checkpoint();root.put("domainProof",b);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
            }
        }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+(phase.equals("after")?"-after":"")));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
            Bundle b=store.read().getBundle("domainProof");
            Hero h=r.party.heroes()[seat];
            if(phase.equals("read")){
                check(Random.coopBaseState()==b.getLong("attackSeed"),"exact original seed fresh attack");
                long spend=h.actionSpendCount();
                CoopEquipmentSmoke.act(r,h,Kind.ATTACK,b.getInt("a"),0,true);
                check(h.actionSpendCount()==spend+1,"one actual physical attack, no duplicate spend");
                b.put("endSeed",Random.coopBaseState());verify(r,seat,k,b);
                Bundle root=r.checkpoint();root.put("domainProof",b);
                try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-after"))){out.write(root);}
            }else{
                verify(r,seat,k,b);
                if(k.contains("Ooze")&&!unsafe(k)){
                    pulse(r,seat,Actor.findCharById(b.getInt("a")));
                    pulse(r,seat,Actor.findCharById(b.getInt("near")));
                }
            }
        }
        System.out.println("PASS actual non-Rat Wondrous "+k+" "+phase+" seat="+seat);
    }
}
