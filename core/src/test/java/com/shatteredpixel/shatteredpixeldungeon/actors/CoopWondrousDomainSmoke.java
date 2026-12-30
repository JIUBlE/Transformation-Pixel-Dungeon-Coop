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
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;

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

    /** Real mixed mob weapon curse; original two-direction transfer and displacement. */
    public static final class TransferSmoke {
        public static boolean positive(String k){return k.startsWith("Positive");}
        public static boolean blocked(String k){return k.endsWith("Blocked");}
        public static boolean unsafe(String k){return k.endsWith("Unsafe");}
        public static boolean peer(String k){return k.contains("Peer");}
        public static boolean health(String k){return k.contains("Health");}
        public static boolean ownerBranch(String k){return k.contains("Owner")||k.contains("Down");}
        public static boolean lethal(String k){return k.contains("Lethal");}

        public static Bundle fixture(CoopGeneratedRun r,int seat,String k,boolean trace)throws Exception{
            Bundle b=CoopWondrousDomainSmoke.fixture(r,seat,positive(k)?"PositiveSelfOoze":"NegativeSelfOoze",trace);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Char a=Actor.findCharById(b.getInt("a"));
            int cell=a.pos;
            if(peer(k)||k.contains("Crab")||k.contains("Thief")){
                r.floor.mobs.remove(a);Actor.remove(a);
                if(peer(k)){
                    CoopFirstShopSmoke.moveFixture(r,p,cell);a=p;
                    if(!blocked(k))CoopWandAreaSmoke.allowFriendlyFire(r);
                }else a=CoopWondrousDomainSmoke.add(r,k.contains("Crab")?new Crab():new Thief(),cell,Math.max(0,h.cooldown())+1000f);
            }
            if(k.contains("Crab")){
                // A legal native zero-damage hit can still proc Wondrous, but
                // this fixture explicitly tests retained nonzero physical
                // damage as well. The native +5 starter blade minimum (6)
                // exceeds this plain Crab's native maximum DR (4). Never
                // retry the actual attack or change the selected curse.
                ((Weapon)h.belongings.weapon).level(5);
                check(((Weapon)h.belongings.weapon).min(5)>4,"verified actual melee minimum exceeds native armor maximum");
            }
            if(health(k))a.HP=lethal(k)?1:a.HT-1;
            else if(peer(k))a.HP=99;
            if(k.contains("Down"))h.HP=1;
            Char special=Actor.findCharById(b.getInt("special"));
            if(k.contains("Linked")){
                Buff.affect(a,LifeLink.class,100f).object=special.id();
            }
            // Preserve exact recipient of the actual native teleport root clear.
            if(!health(k)&&!blocked(k)){
                Char recipient=ownerBranch(k)?h:a;
                Buff.affect(recipient,Roots.class,100f);
            }
            b.put("a",a.id());b.put("hHP",h.HP);b.put("pHP",p.HP);
            b.put("targetHP",a.HP);b.put("targetPos",a.pos);b.put("peerPos",p.pos);
            b.put("hExp",h.exp);b.put("pExp",p.exp);b.put("kills",Statistics.enemiesSlain);
            b.put("kind",k);
            r.party.refreshVision();
            check(r.driver.due()==h&&h.canAttack(a)&&CoopParty.attackTarget(h,a)==!blocked(k),"real mixed-room ordinary attack or no-consent target");
            return b;
        }
        static void trace(CoopGeneratedRun r,int seat,String k)throws Exception{
            Bundle b=fixture(r,seat,k,true);
            Hero h=r.party.heroes()[seat];
            CoopWondrousWeaponSmoke.TraceWondrous t=(CoopWondrousWeaponSmoke.TraceWondrous)((Weapon)h.belongings.weapon).enchantment;
            Random.restoreCoopBase(CoopWondrousWeaponSmoke.TRACE_SEED);
            CoopEquipmentSmoke.act(r,h,Kind.ATTACK,b.getInt("a"),0,true);
            check(t.at>=0,"actual native proc boundary");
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
                check(sign==positive(k),"real personal native Resin");
                Object effect=choose.invoke(null,weapon,h,bolt,sign,h.randomMode);
                if(!effect.getClass().getSimpleName().equals(health(k)?"HealthTransfer":"RandomTeleport"))continue;
                // The original native short-circuit directional coin. Do not
                // force a result or draw it in the actual accepted attack.
                boolean owner=!sign&&Random.Int(2)!=0;
                if(owner!=ownerBranch(k))continue;
                b.put("selectedEnd",Random.coopBaseState());
                long attack=proc;for(int j=0;j<steps;j++)attack=((attack-CoopWondrousWeaponSmoke.ADD)*CoopWondrousWeaponSmoke.INV)&CoopWondrousWeaponSmoke.MASK;
                b.put("attackSeed",attack);b.put("procSeed",proc);Random.restoreCoopBase(attack);return;
            }
            throw new AssertionError("actual native directional selection unavailable "+k);
        }
        static void safeLanding(CoopGeneratedRun r,Char ch,int old){
            int cell=ch.pos;
            check(cell!=old&&r.floor.passable[cell]&&!r.floor.pit[cell]&&r.floor.traps.get(cell)==null
                    &&r.floor.plants.get(cell)==null&&r.floor.getTransition(cell)==null&&Actor.findChar(cell)==ch&&ch.buff(Roots.class)==null,
                    "native actual displacement only, safe real physical arrival and original root clear");
            if(ch instanceof Hero){
                PathFinder.buildDistanceMap(old,r.floor.passable);
                check(PathFinder.distance[cell]!=Integer.MAX_VALUE,"real party teleport retains path-connected region");
            }
        }
        public static void verify(CoopGeneratedRun r,int seat,String k,Bundle b){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Char a=Actor.findCharById(b.getInt("a")),near=Actor.findCharById(b.getInt("near")),special=Actor.findCharById(b.getInt("special"));
            boolean reject=blocked(k)||unsafe(k);
            check(h.belongings.weapon.cursed&&((Weapon)h.belongings.weapon).enchantment.getClass()==Wondrous.class
                    &&r.party.wondrousWeaponFizzleSerial(seat)==(unsafe(k)?1:0)&&r.party.wondrousWeaponFizzleSerial(1-seat)==0
                    &&r.party.wondrousReturnOffer()==null,"original cursed weapon and private selected cancellation only");
            check(near.HP==500&&(k.contains("Linked")?special.HP<500:special.HP==500),"physical witness never receives unrelated curse");
            CoopCombatStats.Totals hs=r.party.combatStats().run(seat),ps=r.party.combatStats().run(1-seat);
            check(ps.dealt==0,"never wrong-seat contribution");
            if(blocked(k)){
                check(h.HP==b.getInt("hHP")&&p.HP==b.getInt("pHP")&&h.pos==b.getInt("hPos")&&p.pos==b.getInt("peerPos")
                        &&hs.dealt==0&&hs.otherLoss==0&&ps.otherLoss==0,"nonconsenting peer target rejected before original physical proc");
            }else if(health(k)){
                int effectiveDamage=Dungeon.scalingDepth()*2;
                int expectedH=reject?b.getInt("hHP"):ownerBranch(k)?Math.max(0,b.getInt("hHP")-effectiveDamage):b.getInt("hHP")+effectiveDamage/2;
                check(h.HP==expectedH&&h.pos==b.getInt("hPos")&&p.pos==b.getInt("peerPos")
                        &&r.party.incapacitated(h)==k.contains("Down"),"actual reciprocal native heal/harm (or selected refusal) on owner "+h.HP+" expected "+expectedH);
                if(lethal(k)){
                    check(a==null&&Actor.findChar(b.getInt("targetPos"))==null&&hs.dealt==1
                            &&Statistics.enemiesSlain==b.getInt("kills")+1&&h.exp==b.getInt("hExp")+2&&p.exp==b.getInt("pExp")+2,
                            "actual one magic lethal outcome, exact overkill-conserved credit and one native shared EXP reward");
                }else{
                    int initial=b.getInt("targetHP")+(!reject&&ownerBranch(k)?effectiveDamage/2:0);
                    check(a!=null&&a.HP>0&&a.HP<initial&&a.pos==b.getInt("targetPos"),"original ordinary strike retained after actual selected transfer "+(a==null?-1:a.HP));
                    long lost=initial-a.HP+(k.contains("Linked")?500-special.HP:0);
                    if(peer(k))check(hs.dealt==0&&ps.otherLoss==lost,"real FF peer damage attributed as other loss, not enemy damage");
                    else check(hs.dealt==lost&&p.HP==b.getInt("pHP"),"actual enemy HP loss precisely credited true weapon owner "+hs.dealt+" expected "+lost);
                }
                check(hs.otherLoss==(ownerBranch(k)&&!reject?Math.min(b.getInt("hHP"),effectiveDamage):0),"only actual owner self-damage counted");
            }else{
                check(a!=null&&a.HP>0&&a.HP<b.getInt("targetHP")&&h.HP==b.getInt("hHP"),"actual ordinary strike retained after native move actualTarget="+(a==null?"missing":a.HP+" at "+a.pos)+" initial="+b.getInt("targetHP")+" owner="+h.HP+" expected="+b.getInt("hHP")+" dealt="+hs.dealt);
                if(peer(k))check(hs.dealt==0&&ps.otherLoss==b.getInt("targetHP")-a.HP,"actual consented peer loss");
                else check(hs.dealt==b.getInt("targetHP")-a.HP&&p.HP==b.getInt("pHP"),"actual physical loss credited only owner");
                Char recipient=ownerBranch(k)?h:a;
                if(unsafe(k)){
                    check(recipient.buff(Roots.class)!=null&&h.pos==b.getInt("hPos")&&a.pos==b.getInt("targetPos"),"unaudited actual recipient cancels entire selected move");
                } else{
                    safeLanding(r,recipient,ownerBranch(k)?b.getInt("hPos"):b.getInt("targetPos"));
                    check(ownerBranch(k)?a.pos==b.getInt("targetPos"):h.pos==b.getInt("hPos"),"only selected actual teleport receiver moves");
                }
            }
            check(Random.coopBaseState()==b.getLong("endSeed"),"exact settled real RNG restored");
        }
        public static void main(String[]args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],phase=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("native-transfer-wondrous-"),"0.3.2fix1",1006);
            if(phase.equals("trace")){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){trace(r,seat,k);}return;
            }
            if(phase.equals("write")){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                    Bundle b=fixture(r,seat,k,false);seed(r,seat,k,b,Integer.parseInt(args[4]));
                    Bundle root=r.checkpoint();root.put("transferProof",b);
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(root);}
                }
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+(phase.equals("after")?"-after":"")));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                Bundle b=store.read().getBundle("transferProof");
                Hero h=r.party.heroes()[seat];
                if(phase.equals("read")){
                    check(Random.coopBaseState()==b.getLong("attackSeed"),"exact original seed at fresh attack");
                    long spend=h.actionSpendCount();
                    CoopEquipmentSmoke.act(r,h,Kind.ATTACK,b.getInt("a"),0,!blocked(k));
                    check(h.actionSpendCount()==spend+(blocked(k)?0:1),"one actual attack or no-consent no-spend");
                    b.put("endSeed",Random.coopBaseState());verify(r,seat,k,b);
                    Bundle root=r.checkpoint();root.put("transferProof",b);
                    try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-after"))){out.write(root);}
                }else verify(r,seat,k,b);
            }
            System.out.println("PASS actual native Wondrous transfer "+k+" "+phase+" seat="+seat);
        }
    }

    /** Actual ordinary physical placement or replacement with mixed, native
     * living monsters. Preserve the original selected effect and geometry. */
    public static final class PlacementSmoke {
        public static boolean plant(String k){return k.contains("RandomPlant");}
        public static boolean flock(String k){return k.contains("SummonSheep");}
        public static boolean poly(String k){return k.contains("SheepPolymorph");}
        public static boolean denied(String k){return k.endsWith("Unsafe");}
        static String effect(String k){return plant(k)?"RandomPlant":flock(k)?"SummonSheep":"SheepPolymorph";}
        public static Bundle prepare(CoopGeneratedRun r,int seat,String k)throws Exception{
            Bundle b=CoopWondrousDomainSmoke.fixture(r,seat,k,false);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char a=Actor.findCharById(b.getInt("a"));
            int c=a.pos;float due=CoopDuelistSmoke.ElementalStrikeSmoke.deadline(h);
            if(k.contains("Crab")||k.contains("Thief")){
                r.floor.mobs.remove(a);Actor.remove(a);
                a=add(r,k.contains("Crab")?new Crab():new Thief(),c,Math.max(0,h.cooldown())+1000f);
                b.put("a",a.id());
                if(k.contains("Crab"))((Weapon)h.belongings.weapon).level(5);
            }
            if(k.contains("Existing")){
                Plant prior=r.floor.plant(new Sungrass.Seed(),c);
                check(prior!=null,"actual existing native plant");
                b.put("priorPlant",prior.getClass().getSimpleName());b.put("priorImage",prior.image);
            }
            if(k.contains("Trap")||k.contains("Pressure")){
                int trap=k.contains("Trap")?c+1:c;
                r.floor.setTrap(new ChillingTrap().hide(),trap);Level.set(trap,Terrain.SECRET_TRAP);
                b.put("trap",trap);
            }
            b.put("ownDue",due);b.put("ownExp",h.exp);b.put("peerExp",p.exp);
            b.put("targetExp",((Mob)a).EXP);b.put("kills",Statistics.enemiesSlain);
            b.put("targetType",a.getClass().getSimpleName());b.put("cell",c);
            b.put("ownDealt",r.party.combatStats().run(seat).dealt);b.put("peerDealt",r.party.combatStats().run(1-seat).dealt);
            b.put("mapBefore",r.floor.map.clone());
            int[] wanted=new int[0];
            if(!denied(k)&&flock(k)){
                PathFinder.buildDistanceMap(c,BArray.not(r.floor.solid,null),2);
                wanted=java.util.stream.IntStream.range(0,r.floor.length())
                        .filter(i->PathFinder.distance[i]<Integer.MAX_VALUE&&r.floor.insideMap(i)&&Actor.findChar(i)==null&&!r.floor.pit[i]).toArray();
                check(wanted.length>6,"actual complete native flock domain");
            }else if(!denied(k)&&poly(k))wanted=new int[]{c};
            b.put("sheepCells",wanted);
            check(sheep(r).isEmpty()&&h.canAttack(a)&&r.driver.due()==h
                    &&r.floor.heaps.get(c)==null,"real adjacent native strike, no prior sheep or loot");
            r.party.refreshVision();return b;
        }
        static java.util.TreeMap<Integer,Sheep> sheep(CoopGeneratedRun r){
            java.util.TreeMap<Integer,Sheep> result=new java.util.TreeMap<>();
            for(Mob m:r.floor.mobs)if(m instanceof Sheep){
                check(result.put(m.pos,(Sheep)m)==null,"one actual native sheep per cell");
            }
            return result;
        }
        public static void select(CoopGeneratedRun r,int seat,String k,Bundle b)throws Exception{
            Hero h=r.party.heroes()[seat];Weapon w=(Weapon)h.belongings.weapon;Char a=Actor.findCharById(b.getInt("a"));
            Method select=CursedWand.class.getDeclaredMethod("randomValidEffect",Item.class,Char.class,Ballistica.class,boolean.class,boolean.class);
            select.setAccessible(true);Ballistica bolt=new Ballistica(h.pos,a.pos,Ballistica.STOP_TARGET);
            for(int i=1;i<300000;i++){
                long proc=(314159265L*i)&CoopWondrousWeaponSmoke.MASK;
                Random.restoreCoopBase(proc);if(Random.Float()>=.125f)continue;
                boolean positive=Random.Float()<WondrousResin.positiveCurseEffectChance(h);
                check(positive==CoopWondrousDomainSmoke.positive(k),"actual owner Resin sign");
                if(!effect(k).equals(select.invoke(null,w,h,bolt,positive,h.randomMode).getClass().getSimpleName()))continue;
                long selected=Random.coopBaseState();
                if(plant(k)&&!denied(k)){
                    Generator.State prior=Generator.snapshot();
                    String name;
                    try{name=CoopDuelistSmoke.ElementalWondrousSpawnSmoke.nativeSeed(h);}
                    finally{Generator.restore(prior);}
                    b.put("expectedPlant",name);
                    b.put("expectedImage",((Plant)Class.forName("com.shatteredpixel.shatteredpixeldungeon.plants."+name).getDeclaredConstructor().newInstance()).image);
                }
                float[] expectedDue=new float[b.getIntArray("sheepCells").length];
                Random.restoreCoopBase(selected);
                for(int j=0;j<expectedDue.length;j++)
                    expectedDue[j]=b.getFloat("ownDue")+(flock(k)?6f:10f)+Random.Float(-2f,2f);
                b.put("expectedDue",expectedDue);
                long attack=proc;for(int j=0;j<16;j++)attack=((attack-CoopWondrousWeaponSmoke.ADD)*CoopWondrousWeaponSmoke.INV)&CoopWondrousWeaponSmoke.MASK;
                b.put("attackSeed",attack);Random.restoreCoopBase(attack);return;
            }
            throw new AssertionError("actual native physical selection unavailable "+k);
        }
        public static void verify(CoopGeneratedRun r,int seat,String k,Bundle b,boolean restored){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char a=Actor.findCharById(b.getInt("a"));
            Char near=Actor.findCharById(b.getInt("near")),special=Actor.findCharById(b.getInt("special"));
            boolean replaced=poly(k)&&!denied(k);int c=b.getInt("cell");
            check(h.HP==60&&p.HP==100&&h.pos==b.getInt("hPos")&&near instanceof Crab&&near.HP==500&&special instanceof Thief&&special.HP==500,
                    "actual mixed-mob physical placement did not alter unrelated hero or witness");
            check(replaced?a==null:a!=null&&a.getClass().getSimpleName().equals(b.getString("targetType"))&&a.HP>0&&a.HP<500,
                    "actual native replacement or conserved physical hit on original victim");
            check(r.party.wondrousWeaponFizzleSerial(seat)==(denied(k)?1:0)&&r.party.wondrousWeaponFizzleSerial(1-seat)==0
                    &&h.belongings.weapon.cursed&&((Weapon)h.belongings.weapon).enchantment.getClass()==Wondrous.class
                    &&r.floor.heaps.get(c)==null,"actual owner fizzle, existing physical curse and no fabricated reward");
            check(Statistics.enemiesSlain==b.getInt("kills")+(replaced?1:0)
                    &&h.exp==b.getInt("ownExp")+(replaced?b.getInt("targetExp"):0)
                    &&p.exp==b.getInt("peerExp")+(replaced?b.getInt("targetExp"):0),
                    "original destroy progression once, no extra kill/XP");
            check(r.party.combatStats().run(1-seat).dealt==b.getLong("peerDealt")
                    &&r.party.combatStats().run(seat).dealt==b.getLong("ownDealt")+(replaced?0:500-a.HP),
                    "real physical HP damage only; polymorph not fake HP damage credit");
            java.util.TreeMap<Integer,Sheep> sheep=sheep(r);
            int[] cells=sheep.keySet().stream().mapToInt(Integer::intValue).toArray();
            check(java.util.Arrays.equals(cells,b.getIntArray("sheepCells")),"exact native flock/replacement occupied cells, no subset");
            int[] ids=new int[cells.length];float[] due=new float[cells.length];
            for(int i=0;i<cells.length;i++){
                Sheep s=sheep.get(cells[i]);ids[i]=s.id();due[i]=CoopDuelistSmoke.ElementalStrikeSmoke.deadline(s);
                check(s.isAlive()&&s.alignment==Char.Alignment.NEUTRAL&&CoopParty.summonOwner(s)==null&&Actor.findChar(s.pos)==s,
                        "actual neutral native sheep, not owned summon");
                check(Math.abs(due[i]-b.getFloatArray("expectedDue")[i])<.002f,"exact native six/ten +/-2 expiry roll");
            }
            if(restored){
                check(java.util.Arrays.equals(ids,b.getIntArray("sheepIds")),"same real restored sheep actor IDs");
                for(int i=0;i<cells.length;i++)check(Math.abs(due[i]-b.getFloatArray("sheepDue")[i])<.002f,"same native restored expiry");
            }else{b.put("sheepIds",ids);b.put("sheepDue",due);}
            Plant result=r.floor.plants.get(c);
            String expected=plant(k)&&(!denied(k)||b.contains("priorPlant"))?b.getString(denied(k)?"priorPlant":"expectedPlant"):null;
            check(expected==null?result==null:result!=null&&result.getClass().getSimpleName().equals(expected)
                    &&result.image==b.getInt(denied(k)?"priorImage":"expectedImage"),"actual original default seed native plant or unchanged prior plant");
            int[] terrain=b.getIntArray("mapBefore");
            if(plant(k)&&!denied(k))terrain[c]=Terrain.GRASS;
            check(java.util.Arrays.equals(terrain,r.floor.map),"only original native plant terrain change, no unsafe pressure mutation");
            if(b.contains("trap")){
                int trap=b.getInt("trap");check(r.floor.traps.get(trap) instanceof ChillingTrap&&r.floor.traps.get(trap).active
                        &&!r.floor.traps.get(trap).visible,"actual hidden unpressed trap preserved");
            }
            check(!restored||Random.coopBaseState()==b.getLong("endSeed"),"exact persisted original RNG");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String k=args[1],phase=args[2],path=args[3];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("native-placement-"),"0.3.2fix1",1006);
            if(phase.equals("write")){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                    Bundle b=prepare(r,seat,k);select(r,seat,k,b);
                    Bundle saved=r.checkpoint();saved.put("proof",b);
                    try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(saved);}
                }
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(path+(phase.equals("after")?"-after":"")));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                Bundle b=store.read().getBundle("proof");Hero h=r.party.heroes()[seat];
                if(phase.equals("read")){
                    check(Random.coopBaseState()==b.getLong("attackSeed"),"exact restored real native attack seed");
                    long spend=h.actionSpendCount();
                    CoopEquipmentSmoke.act(r,h,Kind.ATTACK,b.getInt("a"),0,true);
                    check(h.actionSpendCount()==spend+1,"exactly one real physical attack spend");
                    b.put("endSeed",Random.coopBaseState());verify(r,seat,k,b,false);
                    Bundle save=r.checkpoint();save.put("proof",b);
                    try(CoopRoomStore out=new CoopRoomStore(Paths.get(path+"-after"))){out.write(save);}
                }else verify(r,seat,k,b,true);
            }
            System.out.println("PASS actual native physical Wondrous placement "+k+" "+phase+" seat="+seat);
        }
    }
}
