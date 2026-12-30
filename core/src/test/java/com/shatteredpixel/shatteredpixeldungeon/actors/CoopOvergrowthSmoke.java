package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.AuraOfProtection;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.LifeLinkSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Overgrowth;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.plants.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;

/** Actual enemy actor attacks its own physical cursed armor defender.
 * Calibration never supplies accepted effects; real runs use Overgrowth.class. */
public final class CoopOvergrowthSmoke {
    static final long MASK=(1L<<48)-1,MULT=0x5DEECE66DL,INV=0xDFE05BCB1365L,ADD=11,TRACE_SEED=123456789123L;
    static final class TraceOvergrowth extends Overgrowth{
        long boundary=-1;
        @Override public int proc(Armor armor,Char attacker,Char defender,int damage){
            boundary=Random.coopBaseState(); return super.proc(armor,attacker,defender,damage);
        }
    }
    static final String[] SEEDS={"Sungrass","Fadeleaf","Icecap","Firebloom","Sorrowmoss","Swiftthistle","Blindweed","Stormvine","Earthroot","Mageroyal","Starflower"};
    static String seedName(Class<?> type){return type.getEnclosingClass().getSimpleName();}
    static float[] weights(boolean mode){
        float[] weights=Generator.Category.SEED.defaultProbs.clone();
        if(mode)for(int i=0;i<weights.length;i++)if(weights[i]>0)weights[i]=1f;
        int n=0;for(float v:weights)if(v>0)n++;
        check(n==SEEDS.length&&weights[0]==0,"complete native valid pool and quest seed exclusion");
        return weights;
    }
    static String exactDraw(boolean mode){
        return seedName(Generator.Category.SEED.classes[Random.chances(weights(mode))]);
    }
    static void setTalent(Hero h,int rank){
        h.subClass=HeroSubClass.PALADIN;Talent.initSubclassTalents(h);
        h.talents.get(2).put(Talent.AURA_OF_PROTECTION,rank);
        check(h.pointsInTalent(Talent.AURA_OF_PROTECTION)==rank,"real native aura rank fixture");
        Buff.affect(h,AuraOfProtection.AuraBuff.class,AuraOfProtection.AuraBuff.DURATION);
    }
    public static Bundle fixture(CoopGeneratedRun r,int seat,String kind,boolean mode,boolean trace,boolean aura)throws Exception{
        CoopTransitionSmoke.clearThreats(r);
        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
        Armor armor=h.belongings.armor();
        check(armor!=null&&r.party.ownerOf(armor)==h,"actual equipped physical armor");
        armor.identify();armor.inscribe(trace?new TraceOvergrowth():new Overgrowth());armor.cursed=armor.cursedKnown=true;
        h.randomMode=mode;p.randomMode=!mode;
        int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
        CoopFirstShopSmoke.moveFixture(r,h,c);
        CoopFirstShopSmoke.moveFixture(r,p,kind.equals("Icecap")||aura?c-w:c-2*w);
        h.HP=70;h.HT=100;p.HP=p.HT=100;
        if(kind.equals("Mageroyal")){
            Buff.prolong(h,Blindness.class,10f); Buff.prolong(p,Blindness.class,10f);
        }
        if(kind.equals("Icecap"))r.floor.drop(new PotionOfHealing(),c+1+w);
        if(aura)setTalent(p,3);
        Rat rat=new Rat();rat.HP=rat.HT=500;rat.pos=c+1;rat.state=rat.HUNTING;
        r.floor.mobs.add(rat);Actor.add(rat);rat.aggro(h);
        Buff.affect(rat,Invisibility.class,20f);
        r.party.refreshVision();
        // Deterministic fixture only: freeze other scheduled callbacks until
        // the actual Rat acts. This does not force the native glyph proc.
        for(Actor actor:Actor.all())if(actor!=rat)Actor.rebaseCoopActor(actor,30f);
        Actor.rebaseCoopActor(rat,0f);
        check(r.driver.due()==rat&&rat.isTargeting(h),"actual native Rat actor due and physical target");
        Bundle b=new Bundle();b.put("a",rat.id());b.put("c",c);b.put("p",p.pos);b.put("peerHP",p.HP);
        b.put("kind",kind);b.put("mode",mode);b.put("aura",aura);b.put("hBefore",h.HP);
        return b;
    }
    public static void stopAfterOneNetworkAttack(CoopGeneratedRun r,int seat){
        Actor.rebaseCoopActor(r.party.heroes()[seat],.25f);
        Actor.rebaseCoopActor(r.party.heroes()[1-seat],.375f);
    }
    static void strike(CoopGeneratedRun r,Bundle b){
        Actor a=Actor.findById(b.getInt("a"));
        check(a!=null&&r.driver.due()==a,"actual native enemy due before one attack");
        check(r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"native Rat executes actual attack");
        check(a.cooldown()>0,"native enemy action was charged");
        b.put("endRng",Random.coopBaseState());
    }
    static void calibrate(CoopGeneratedRun r,int seat,boolean mode)throws Exception{
        Bundle b=fixture(r,seat,"Sorrowmoss",mode,true,false);
        TraceOvergrowth glyph=(TraceOvergrowth)r.party.heroes()[seat].belongings.armor().glyph;
        Random.restoreCoopBase(TRACE_SEED);strike(r,b);
        check(glyph.boundary>=0,"actual native defensive armor proc reached");
        long state=TRACE_SEED;
        for(int i=0;i<200;i++,state=(state*MULT+ADD)&MASK)if(state==glyph.boundary){
            System.out.println("TRACE_STEPS "+i);return;
        }
        throw new AssertionError("cannot map native attack RNG boundary");
    }
    public static void seed(CoopGeneratedRun r,int seat,String kind,Bundle b,int steps){
        boolean mode=b.getBoolean("mode"),aura=b.getBoolean("aura");
        Hero h=r.party.heroes()[seat];
        float multi=Armor.Glyph.genericProcChanceMultiplier(h);
        check(Math.abs(multi-(aura?2f:1f))<.001f,"real aura multiplier applied to actual recipient only");
        for(int i=1;i<500000;i++){
            long proc=(314159265L*i)&MASK;Random.restoreCoopBase(proc);
            float chance=Random.Float();
            if(chance>=.05f*multi||aura&&chance<.05f)continue;
            if(!exactDraw(mode).equals(kind))continue;
            Random.restoreCoopBase(proc);Random.Float();
            String alternate=exactDraw(!mode);
            // All valid categories are kept. Select a controlled input that
            // distinguishes personal vs the other seat's actual mode when
            // the two native distributions have a differing interval.
            // The first uniform interval and last weighted interval are
            // wholly contained in the other distribution; they cannot
            // individually distinguish modes. All other cases do.
            boolean nested=mode&&kind.equals("Sungrass")||!mode&&kind.equals("Starflower");
            if(alternate.equals(kind)&&!nested)continue;
            long attack=proc;for(int j=0;j<steps;j++)attack=((attack-ADD)*INV)&MASK;
            b.put("rng",attack);b.put("proc",proc);b.put("different",alternate);
            Random.restoreCoopBase(attack);return;
        }
        throw new AssertionError("no distinguishable original native controlled selection "+kind+" mode "+mode);
    }
    public static void verify(CoopGeneratedRun r,int seat,Bundle b){
        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Char a=Actor.findCharById(b.getInt("a"));
        String k=b.getString("kind");int c=b.getInt("c");
        check(a!=null&&a.HP==500&&h.belongings.armor().glyph.getClass()==Overgrowth.class
                &&h.belongings.armor().cursed&&r.party.ownerOf(h.belongings.armor())==h&&p.HP==b.getInt("peerHP")
                &&p.pos==b.getInt("p")&&r.floor.plants.get(c)==null,"unchanged custody/pool, no fabricated planted seed");
        switch(k){
            case "Sungrass":check(h.buff(Sungrass.Health.class)!=null&&p.buff(Sungrass.Health.class)==null,"actual wearer receives native healing plant");break;
            case "Fadeleaf":check(h.pos!=c&&!r.floor.pit[h.pos]&&r.floor.traps.get(h.pos)==null,"actual native wearer teleport");break;
            case "Icecap":check(p.buff(Frost.class)!=null&&a.buff(Frost.class)!=null&&r.floor.heaps.get(c+1+r.floor.width())==null,"actual environmental area frost and carried ground potion shatter");break;
            case "Firebloom":check(Blob.volumeAt(c,Fire.class)==2&&p.buff(Burning.class)==null,"actual environmental Fire seed volume");break;
            case "Sorrowmoss":check(h.buff(Poison.class)!=null&&p.buff(Poison.class)==null,"actual physical defender native poison");break;
            case "Swiftthistle":check(h.buff(Swiftthistle.TimeBubble.class)!=null&&p.buff(Swiftthistle.TimeBubble.class)==null,"actual personal native time bubble");break;
            case "Blindweed":check(h.buff(Blindness.class)!=null&&h.buff(Cripple.class)!=null&&p.buff(Blindness.class)==null,"actual wearer native blindness and cripple");break;
            case "Stormvine":check(h.buff(Vertigo.class)!=null&&p.buff(Vertigo.class)==null,"actual wearer native vertigo");break;
            case "Earthroot":check(h.buff(Earthroot.Armor.class)!=null&&p.buff(Earthroot.Armor.class)==null,"actual wearer native earthroot armor");break;
            case "Mageroyal":check(h.buff(Blindness.class)==null&&p.buff(Blindness.class)!=null,"actual wearer native cure while peer status remains");break;
            case "Starflower":check(h.buff(Bless.class)!=null&&p.buff(Bless.class)==null,"actual wearer native Bless");break;
            default:throw new AssertionError(k);
        }
        check(Random.coopBaseState()==b.getLong("endRng"),"exact settled native base RNG survives checkpoint");
        if(b.getBoolean("aura"))
            check(Math.abs(Armor.Glyph.genericProcChanceMultiplier(h)-2f)<.001f,"actual saved caster rank and live aura survive checkpoint");
        System.out.println("NATIVE "+k+" owner-mode="+b.getBoolean("mode")+" other-native-selection="+b.getString("different"));
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String kind=args[1];boolean mode=Boolean.parseBoolean(args[2]);
        String phase=args[3];String path=args[4];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("overgrowth-native-"),"0.3.2fix1",1006);
        if(phase.equals("trace")){
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){calibrate(r,seat,mode);}return;
        }
        if(phase.equals("write")){
            boolean aura=args.length>6&&args[6].equals("aura");
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,aura&&seat==1?HeroClass.CLERIC:HeroClass.WARRIOR,
                    aura&&seat==0?HeroClass.CLERIC:HeroClass.WARRIOR)){
                Bundle b=fixture(r,seat,kind,mode,false,args.length>6&&args[6].equals("aura"));
                seed(r,seat,kind,b,Integer.parseInt(args[5]));
                strike(r,b);verify(r,seat,b);
                Bundle root=r.checkpoint();root.put("overgrowthProof",b);
                try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(root);}
            }
        }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(path));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
            verify(r,seat,store.read().getBundle("overgrowthProof"));
        }
        System.out.println("PASS actual Overgrowth "+kind+" "+phase+" seat "+seat+" mode "+mode);
    }
}
