package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.RogueArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Multiplicity;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.ArrayList;

/** Actual native scheduled hostile melee on a real bound ShadowAlly.
 * Test-only Crown/rank and geometry; neither production choice is opened.
 * Final acceptance uses exact ordinary RogueArmor + Multiplicity classes. */
public final class CoopCloneMultiplicitySmoke {
    static final long FORCED_SEED=628318530L, NO_PROC_SEED=314159265L;
    static final long MASK=(1L<<48)-1L,MULT=0x5DEECE66DL;
    // An isolated discarded calibration JVM measured thirteen base-stream
    // draws before the real ordinary melee reaches Multiplicity. These
    // fixed seeds cover native chance <1/20, miss, and both native coins.
    // The acceptance JVM uses only exact uninstrumented production classes.
    static long naturalSeed(int seat){return seat==0?8796459420L:5654866770L;}
    static void expectedNativeRoll(String mode,int seat,long seed){
        long s=seed;
        for(int i=0;i<14;i++)s=(s*MULT+11)&MASK;
        float roll=(s>>>24)*0x1.0p-24f;
        int coin=(int)(((s*MULT+11)&MASK)>>>47);
        if(mode.equals("natural"))check(roll<.05f&&coin==seat,"actual controlled original probability seed and coin");
        else if(mode.equals("forced"))check(roll>=.05f&&coin==0,"native coin would select a Hero image, but real defender is not a Hero");
        else check(mode.equals("no-proc")&&roll>=.05f,"actual original unsuccessful curse roll seed");
    }
    public static final class Fixture {
        public final CoopGeneratedRun run;
        public final int seat;
        public final Hero owner,peer;
        public final ShadowClone.ShadowAlly clone;
        public final RogueArmor armor;
        public final Mob attacker;
        public final Item stolen;
        Fixture(CoopGeneratedRun r,int s,Hero h,Hero p,ShadowClone.ShadowAlly clone,RogueArmor ar,Mob attacker,Item stolen){
            run=r;seat=s;owner=h;peer=p;this.clone=clone;armor=ar;this.attacker=attacker;this.stolen=stolen;
        }
    }
    static void check(boolean yes,String msg){if(!yes)throw new AssertionError(msg);}
    static float time(Actor a){return Actor.absoluteTime()+a.cooldown();}
    static void near(float a,float b,String msg){check(Math.abs(a-b)<.004f,msg+" "+a+" vs "+b);}
    static void unique(CoopGeneratedRun r){
        HashSet<Integer> ids=new HashSet<>();
        for(Actor a:Actor.all())check(ids.add(a.id())&&Actor.findById(a.id())==a,"unique registered Actor "+a.id());
        HashSet<Integer> pos=new HashSet<>();
        for(Char ch:Actor.chars())if(ch.isAlive()){
            check(pos.add(ch.pos)&&Actor.findChar(ch.pos)==ch,"unique live native occupancy "+ch.pos);
            check(!(ch instanceof MirrorImage),"non-Hero clone defense never manufactures a MirrorImage");
        }
    }
    /** networkBoundary leaves owner due before the attacker; owner WAIT
     * through its authenticated socket advances to genuine hostile turn. */
    public static Fixture fixture(CoopGeneratedRun r,int seat,String kind,boolean force,boolean networkBoundary){
        CoopRogueSmoke.ShadowCloneSmoke.fixture(r,seat);
        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
        CoopRogueSmoke.ShadowCloneMoreGearSmoke.armor(r,h,0,new Multiplicity());
        check(h.belongings.armor() instanceof RogueArmor&&h.belongings.armor().glyph.getClass()==Multiplicity.class
                &&r.party.ownerOf(h.belongings.armor())==h&&p.belongings.armor().glyph==null,"exact actual physical owner's RogueArmor and only owner glyph");
        check(!CoopParty.portedTalent(Talent.CLONED_ARMOR)&&!r.party.canUpgradeCoopTalent(h,Talent.CLONED_ARMOR.ordinal()+1,0),"production copy-rank remains closed");
        for(int i=0;i<4;i++)h.upgradeTalent(Talent.CLONED_ARMOR);
        check(h.pointsInTalent(Talent.CLONED_ARMOR)==4,"native original maximum clone armor copy chance fixture");
        CoopRogueSmoke.ShadowCloneSmoke.spawn(r,h);
        ShadowClone.ShadowAlly clone=ShadowClone.coopClone(h);
        RogueArmor armor=(RogueArmor)h.belongings.armor();
        check(clone!=null&&CoopParty.summonOwner(clone)==h&&ShadowClone.coopClone(p)==null,"actual only bound native clone");
        int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
        CoopFirstShopSmoke.moveFixture(r,h,c-2);
        CoopFirstShopSmoke.moveFixture(r,p,c-2+w);
        clone.pos=c;
        Mob enemy;
        Item stolen=null;
        switch(kind){
            case "rat":enemy=new Rat();break;
            case "gnoll":enemy=new Gnoll();break;
            case "thief":Thief thief=new Thief();stolen=new PotionOfHealing();stolen.identify();
                thief.item=stolen;enemy=thief;break;
            default:throw new AssertionError("unknown genuine attacker");
        }
        enemy.pos=c+1;enemy.HP=enemy.HT-1;enemy.state=enemy.HUNTING;
        r.floor.mobs.add(enemy);Actor.add(enemy);
        if(kind.equals("gnoll"))Buff.affect(enemy,ChampionEnemy.Projecting.class);
        // Controlled legitimate native paralysis eliminates unrelated hit
        // stochasticity, not the ordinary curse probability or real defense
        // callback. Heroes remain hidden from hostile target selection.
        Buff.affect(clone,Paralysis.class,20f);
        Buff.affect(h,Invisibility.class,20f);Buff.affect(p,Invisibility.class,20f);
        enemy.aggro(clone);
        r.party.refreshVision();
        int enemyPos=enemy.pos;
        // Explicit bounded fixture scheduling, no direct attack/proc call.
        Actor.rebaseCoopActor(h,networkBoundary?0f:8f);
        Actor.rebaseCoopActor(p,8.25f);Actor.rebaseCoopActor(clone,8.5f);
        Actor.rebaseCoopActor(enemy,networkBoundary?.125f:0f);
        if(force){
            Armor.Glyph.forceNextCurseProc(clone,armor.glyph);
            Buff pending=clone.buff(Armor.Glyph.ForcedCurseProc.class);
            check(pending!=null&&Armor.Glyph.forcedCurseProcTargets(clone,armor.glyph),"real physical defender's exact native force buff fixture");
            Actor.rebaseCoopActor(pending,5f);
        }else check(!Armor.Glyph.forcedCurseProcPending(clone),"ordinary native probability has no forced proc");
        Actor expected=networkBoundary?h:enemy;
        for(int i=0;r.driver.due()!=expected;i++){
            check(i<500&&r.driver.due()!=enemy&&r.driver.due()!=clone&&r.driver.due()!=h&&r.driver.due()!=p,"unrelated native actors settle before actual fixture due turn");
            CoopTransitionSmoke.advance(r);
        }
        check(enemy.pos==enemyPos&&clone.pos==c&&enemy.isTargeting(clone)&&enemy.alignment==Char.Alignment.ENEMY&&clone.alignment==Char.Alignment.ALLY
                &&clone.paralysed>0&&clone.defenseSkill(enemy)==0,"native hostile adjacent target and legitimate paralysis");
        unique(r);
        return new Fixture(r,seat,h,p,clone,armor,enemy,stolen);
    }
    static Bundle attack(Fixture f,String mode,long seed){
        CoopGeneratedRun r=f.run;Hero h=f.owner,p=f.peer;Mob enemy=f.attacker;ShadowClone.ShadowAlly clone=f.clone;
        check(r.driver.due()==enemy,"real scheduled hostile turn");
        HashSet<Mob> before=new HashSet<>(r.floor.mobs);int cloneHP=clone.HP,sourceHP=enemy.HP,sourcePos=enemy.pos;
        int hHP=h.HP,pHP=p.HP;float own=time(h),peer=time(p),target=time(clone),source=time(enemy),delay=enemy.attackDelay(),charge=f.armor.charge;
        long spent=h.actionSpendCount(),other=p.actionSpendCount();
        ChampionEnemy.Projecting original=enemy.buff(ChampionEnemy.Projecting.class);
        expectedNativeRoll(mode,f.seat,seed);Random.restoreCoopBase(seed);
        CoopTransitionSmoke.advance(r);
        ArrayList<Mob> spawned=new ArrayList<>();
        for(Mob m:r.floor.mobs)if(!before.contains(m))spawned.add(m);
        System.out.println("native scheduled seed "+seed+" source "+enemy.getClass().getSimpleName()+" result "+spawned.size()+" clone hp "+cloneHP+"->"+clone.HP);
        check(enemy.isTargeting(clone)&&enemy.pos==sourcePos&&enemy.HP==sourceHP&&Actor.findById(enemy.id())==enemy
                &&clone.HP<=cloneHP&&h.HP==hHP&&p.HP==pHP,"actual native enemy attack on physical clone, neither hero attacked");
        near(time(enemy),source+delay,"actual single hostile attack delay");
        near(time(h),own,"owner time untouched");near(time(p),peer,"peer time untouched");near(time(clone),target,"defense proc spends no clone time");
        near(f.armor.charge,charge,"native copied defense consumes no original Crown charge");
        check(h.actionSpendCount()==spent&&p.actionSpendCount()==other&&h.belongings.armor()==f.armor
                &&r.party.ownerOf(f.armor)==h&&f.armor.glyph.getClass()==Multiplicity.class,"same physically owned original armor no hero action");
        check(!Armor.Glyph.forcedCurseProcPending(clone)&&!Armor.Glyph.forcedCurseProcPending(h)&&!Armor.Glyph.forcedCurseProcPending(p),"actual native forced buff consumed only on physical clone or absent");
        boolean expect=!mode.equals("no-proc");
        check(spawned.size()==(expect?1:0),"original single native probability result, never rerolled");
        Mob made=expect?spawned.get(0):null;
        if(expect){
            check(made.getClass()==enemy.getClass()&&made!=enemy&&made.id()!=enemy.id()
                    &&Actor.findById(made.id())==made&&Actor.findChar(made.pos)==made
                    &&r.floor.adjacent(clone.pos,made.pos)&&made.alignment==Char.Alignment.ENEMY&&made.HP==made.HT&&made.HT==enemy.HT
                    &&CoopParty.summonOwner(made)==null,"native non-Hero branch creates one independent full-HP hostile attacker copy");
            if(original!=null){
                ChampionEnemy.Projecting copied=made.buff(ChampionEnemy.Projecting.class);
                check(copied!=null&&copied!=original&&copied.id()!=original.id()&&Actor.findById(copied.id())==copied
                        &&Actor.findById(original.id())==original,"actual source and copied champion modifier globally distinct");
            }
        }else check(clone.HP<cloneHP,"ordinary failed curse roll still processes actual damaging hit");
        if(enemy instanceof Thief)
            check(((Thief)enemy).item==f.stolen&&(made==null||((Thief)made).item==null),"original physical stolen item neither duplicated nor lost");
        unique(r);
        Bundle b=new Bundle();b.put("owner",h.id());b.put("peer",p.id());b.put("clone",clone.id());b.put("source",enemy.id());
        b.put("sourceType",enemy.getClass());b.put("sourceHP",enemy.HP);b.put("cloneHP",clone.HP);b.put("charge",f.armor.charge);
        b.put("spawn",made==null?-1:made.id());b.put("spawnPos",made==null?-1:made.pos);
        b.put("sourceTime",time(enemy));b.put("cloneTime",time(clone));b.put("ownerTime",time(h));b.put("peerTime",time(p));
        if(original!=null){b.put("sourceBuff",original.id());b.put("copyBuff",made==null?-1:made.buff(ChampionEnemy.Projecting.class).id());}
        return b;
    }
    static void verify(CoopGeneratedRun r,int seat,String kind,Bundle b){
        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];ShadowClone.ShadowAlly clone=ShadowClone.coopClone(h);
        Mob source=(Mob)Actor.findById(b.getInt("source"));
        check(h.id()==b.getInt("owner")&&p.id()==b.getInt("peer")&&clone!=null&&clone.id()==b.getInt("clone")
                &&CoopParty.summonOwner(clone)==h&&clone.HP==b.getInt("cloneHP")&&source!=null&&source.HP==b.getInt("sourceHP")
                &&h.belongings.armor() instanceof RogueArmor&&h.belongings.armor().glyph.getClass()==Multiplicity.class
                &&r.party.ownerOf(h.belongings.armor())==h&&h.pointsInTalent(Talent.CLONED_ARMOR)==4&&!CoopParty.portedTalent(Talent.CLONED_ARMOR),
                "fresh JVM retains actual physical armor owner, independent clone and source");
        near(time(h),b.getFloat("ownerTime"),"restored owner clock");near(time(p),b.getFloat("peerTime"),"restored peer clock");
        near(time(clone),b.getFloat("cloneTime"),"restored clone clock");near(time(source),b.getFloat("sourceTime"),"restored source clock");
        near(((RogueArmor)h.belongings.armor()).charge,b.getFloat("charge"),"physical charge persisted");
        Mob made=b.getInt("spawn")<0?null:(Mob)Actor.findById(b.getInt("spawn"));
        if(b.getInt("spawn")>0)
            check(made!=null&&made!=source&&made.getClass()==source.getClass()&&made.HP==made.HT&&made.pos==b.getInt("spawnPos")
                    &&r.floor.mobs.contains(made)&&Actor.findChar(made.pos)==made&&made.alignment==Char.Alignment.ENEMY
                    &&CoopParty.summonOwner(made)==null,"fresh JVM independent exact spawned enemy");
        if(kind.equals("thief"))check(((Thief)source).item instanceof PotionOfHealing&&(made==null||((Thief)made).item==null),"fresh JVM original stolen physical potion only");
        if(kind.equals("gnoll")){
            check(Actor.findById(b.getInt("sourceBuff"))==source.buff(ChampionEnemy.Projecting.class),"original native modifier identity persisted");
            if(made!=null)check(Actor.findById(b.getInt("copyBuff"))==made.buff(ChampionEnemy.Projecting.class)&&b.getInt("copyBuff")!=b.getInt("sourceBuff"),"copied independent modifier identity persisted");
        }
        unique(r);
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String kind=args[1],mode=args[2],phase=args[3],path=args[4];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("clone-multiplicity-"),"0.3.2fix1",1006);
        if(phase.equals("write")){
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                Fixture fixture=fixture(r,seat,kind,mode.equals("forced"),false);
                long seed=mode.equals("forced")?FORCED_SEED:mode.equals("natural")?naturalSeed(seat):NO_PROC_SEED;
                Bundle proof=attack(fixture,mode,seed),root=r.checkpoint();root.put("multiplicityProof",proof);
                try(CoopRoomStore out=new CoopRoomStore(Paths.get(path))){out.write(root);}
            }
        }else{
            try(CoopRoomStore in=new CoopRoomStore(Paths.get(path));CoopGeneratedRun r=CoopGeneratedRun.restore(in.read())){
                verify(r,seat,kind,in.read().getBundle("multiplicityProof"));
            }
        }
        System.out.println("PASS scheduled ordinary native Multiplicity against ShadowAlly "+seat+" "+kind+" "+mode+" "+phase);
    }
}
