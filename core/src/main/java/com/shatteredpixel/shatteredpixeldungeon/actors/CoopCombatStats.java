package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;

import java.util.IdentityHashMap;
import java.util.Map;
import com.watabou.utils.Bundle;

/** Authority-owned combat contribution. No client-supplied counters and no wall-clock DPS.
 * Floors are keyed by the actual retained Level object, so returning to a floor retains its totals. */
public final class CoopCombatStats {
    // Opt-in generated-world diagnostics. Never carried on the game protocol.
    private static final boolean TRACE_DAMAGE=Boolean.getBoolean("tpd.coop.traceDamage");
    public static final class Totals {
        public final long dealt, taken, shieldAbsorbed, otherLoss;
        public Totals(long dealt, long taken, long shieldAbsorbed, long otherLoss) {
            if (dealt < 0 || taken < 0 || shieldAbsorbed < 0 || otherLoss < 0 || shieldAbsorbed > taken)
                throw new IllegalArgumentException("Invalid contribution");
            this.dealt = dealt; this.taken = taken; this.shieldAbsorbed = shieldAbsorbed; this.otherLoss = otherLoss;
        }
    }

    private static final class Counter {
        long dealt, taken, shieldAbsorbed, otherLoss;
        Totals snapshot(){return new Totals(dealt,taken,shieldAbsorbed,otherLoss);}
    }
    private static final class Pair {
        final Counter[] counters = {new Counter(), new Counter()};
    }

    private final CoopParty party;
    private final Pair run = new Pair();
    private final Map<Level,Pair> floors = new IdentityHashMap<>();

    // A native explicit cast supplies a proven caster only for the exact target/source
    // call. Never attribute arbitrary nested/rebound damage to the currently acting hero.
    private Cast cast;
    private Char effectOwner;
    private Char effectTarget;
    private Object effectSource;
    private Char splitTarget;
    private Object splitSource;
    private int[] splitWeights;
    private static final class Cast {
        final Hero hero;
        final Char target;
        final Object source;
        Cast(Hero hero, Char target, Object source) { this.hero=hero; this.target=target; this.source=source; }
    }

    CoopCombatStats(CoopParty party){this.party=party;}
    void withHeroCast(Hero hero, Char target, Object source, Runnable action) {
        Cast previous=cast;
        cast = party.contains(hero) ? new Cast(hero,target,source) : null;
        try { action.run(); } finally { cast=previous; }
    }

    /** Native non-hero effects retain their actual damage source; only attribution is scoped. */
    public void withActorEffect(Char owner,Char target,Object source,Runnable action) {
        Char priorOwner=effectOwner,priorTarget=effectTarget;
        Object priorSource=effectSource;
        effectOwner=owner;effectTarget=target;effectSource=source;
        try{action.run();}finally{effectOwner=priorOwner;effectTarget=priorTarget;effectSource=priorSource;}
    }

    /** An actual synchronous cast, scoped to one exact target and source. */
    public Hero explicitCaster(Char target,Object source){
        return CoopParty.active()==party&&cast!=null&&cast.target==target&&cast.source==source?cast.hero:null;
    }
    /** Resolve only the origin of this exact native damage delivery. */
    public Char originFor(Char target,Object source){
        if(splitTarget==target&&splitSource==source&&splitWeights!=null){
            if(splitWeights[0]>0&&splitWeights[1]==0&&splitWeights[2]==0)return party.heroes()[0];
            if(splitWeights[1]>0&&splitWeights[0]==0&&splitWeights[2]==0)return party.heroes()[1];
            return null;
        }
        return responsible(target,source);
    }

    /** The third bucket is unattributed/environmental damage. One native hit,
     * apportioned only after actual HP/shield loss is known. */
    public void withSplitEffect(Char target,Object source,int[] weights,Runnable action){
        if(weights==null||weights.length!=3||weights[0]<0||weights[1]<0||weights[2]<0
                ||(long)weights[0]+weights[1]+weights[2]<=0)throw new IllegalArgumentException("Invalid damage split");
        Char previousTarget=splitTarget;Object previousSource=splitSource;int[] previousWeights=splitWeights;
        splitTarget=target;splitSource=source;splitWeights=weights.clone();
        try{action.run();}finally{splitTarget=previousTarget;splitSource=previousSource;splitWeights=previousWeights;}
    }

    void withLinkedEffect(Char original,Object source,Char linked,Object link,Runnable action){
        if(splitTarget==original&&splitSource==source&&splitWeights!=null)
            withSplitEffect(linked,link,splitWeights,action);
        else withActorEffect(originFor(original,source),linked,link,action);
    }

    /** Preserve actual native attack/effect classes, but attribute both
     * melee and typed projectile deliveries from owned summons to their owner. */
    private Char creditSummon(Char target,Char actor){
        if(actor!=null&&actor!=target){
            Char owner=CoopParty.summonOwner(actor);
            if(party.contains(owner))return owner;
        }
        return actor;
    }

    private Char responsible(Char target,Object source) {
        if(source instanceof Char.NonCombatDamageSource)return null;
        if(effectOwner!=null&&effectTarget==target&&effectSource==source)return creditSummon(target,effectOwner);
        if(source instanceof Char)return creditSummon(target,(Char)source);
        if(source instanceof Char.DeathAttribution) {
            Char attributed=((Char.DeathAttribution)source).responsibleChar(target);
            if(attributed!=null)return creditSummon(target,attributed);
        }
        if(explicitCaster(target,source)!=null)return explicitCaster(target,source);
        return null;
    }

    private static long add(long value,long delta) {
        return Long.MAX_VALUE-value<delta?Long.MAX_VALUE:value+delta;
    }
    private void count(Pair pair,int from,int to,long effective,long shields,boolean hostile,boolean outgoing){
        if(outgoing)pair.counters[from].dealt=add(pair.counters[from].dealt,effective);
        if(to>=0) {
            Counter c=pair.counters[to];
            if(hostile) {
                c.taken=add(c.taken,effective);
                c.shieldAbsorbed=add(c.shieldAbsorbed,shields);
            } else c.otherLoss=add(c.otherLoss,effective);
        }
    }

    void record(Char target,Object source,Level level,int hpLost,int absorbed) {
        if(CoopParty.active()!=party || level!=Dungeon.level || hpLost<0 || absorbed<0
                || (hpLost==0 && absorbed==0))return;
        int to=party.slotOf(target);
        if(TRACE_DAMAGE&&to>=0){
            String cause=source==null?"null":source instanceof Enum?((Enum<?>)source).name():source.getClass().getSimpleName();
            System.out.println("COOP_DAMAGE depth="+Dungeon.depth+" time="+Actor.absoluteTime()+" seat="+to
                    +" cell="+target.pos+" source="+cause+" hpLost="+hpLost+" shield="+absorbed+" hp="+target.HP);
        }
        if(to<0&&target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob
                &&splitTarget==target&&splitSource==source&&splitWeights!=null){
            long effective=(long)hpLost+absorbed;
            long total=(long)splitWeights[0]+splitWeights[1]+splitWeights[2],cumulative=0,previous=0;
            Pair floor=floors.computeIfAbsent(level,l->new Pair());
            for(int i=0;i<2;i++){
                cumulative+=splitWeights[i];
                long boundary=effective*cumulative/total,credit=boundary-previous;
                previous=boundary;
                if(credit>0&&Actor.isHostile(party.heroes()[i],target)){
                    count(run,i,-1,credit,0,false,true);count(floor,i,-1,credit,0,false,true);
                }
            }
            return;
        }
        Char owner=responsible(target,source);
        int from=party.slotOf(owner);
        boolean hostile=owner!=null && source!=null && Actor.isHostile(owner,target);
        // CrystalSpire must retain its original NEUTRAL alignment (physical
        // pick interaction, not an ordinary enemy attack). Attribute only
        // actual native scoped pick strikes and its hostile spike wave.
        if(Dungeon.branch==1&&party.miningDiagnostic()&&owner!=null&&source!=null&&effectOwner==owner&&effectTarget==target&&effectSource==source){
            if(from>=0&&target.getClass()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire.class
                    &&source.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe.class)hostile=true;
            else if(to>=0&&owner instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire
                    &&source instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire.SpireSpike)hostile=true;
        }
        // Only party damage to actual hostile non-party monsters counts as output.
        boolean outgoing=from>=0 && to<0 && target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob && hostile;
        if(!outgoing && to<0)return;
        long effective=(long)hpLost+absorbed;
        count(run,from,to,effective,absorbed,hostile&&from<0,outgoing);
        count(floors.computeIfAbsent(level,l->new Pair()),from,to,effective,absorbed,hostile&&from<0,outgoing);
    }

    private static long[] encode(Pair p){
        long[] v=new long[8];
        for(int i=0;i<2;i++){Totals t=p.counters[i].snapshot();v[i*4]=t.dealt;v[i*4+1]=t.taken;v[i*4+2]=t.shieldAbsorbed;v[i*4+3]=t.otherLoss;}
        return v;
    }
    private static void decode(Pair p,long[] v){
        if(v==null||v.length!=8)throw new IllegalArgumentException("Invalid combat stats");
        for(int i=0;i<2;i++){
            Totals t=new Totals(v[i*4],v[i*4+1],v[i*4+2],v[i*4+3]);
            Counter c=p.counters[i];c.dealt=t.dealt;c.taken=t.taken;c.shieldAbsorbed=t.shieldAbsorbed;c.otherLoss=t.otherLoss;
        }
    }
    Bundle checkpoint(Map<Integer,Level> visited){
        if(cast!=null||effectOwner!=null||splitWeights!=null)throw new IllegalStateException("Unsettled combat effect");
        Bundle b=new Bundle();b.put("run",encode(run));
        for(Map.Entry<Integer,Level> e:visited.entrySet())if(floors.containsKey(e.getValue()))
            b.put("floor_"+e.getKey(),encode(floors.get(e.getValue())));
        return b;
    }
    void restoreCheckpoint(Bundle b,Map<Integer,Level> visited){
        decode(run,b.getLongArray("run"));floors.clear();
        for(Map.Entry<Integer,Level> e:visited.entrySet())if(b.contains("floor_"+e.getKey())){
            Pair p=new Pair();decode(p,b.getLongArray("floor_"+e.getKey()));floors.put(e.getValue(),p);
        }
    }

    public Totals run(int slot){return run.counters[slot].snapshot();}
    public Totals floor(int slot,Level level){
        Pair p=floors.get(level);
        return p==null?new Totals(0,0,0,0):p.counters[slot].snapshot();
    }
}
