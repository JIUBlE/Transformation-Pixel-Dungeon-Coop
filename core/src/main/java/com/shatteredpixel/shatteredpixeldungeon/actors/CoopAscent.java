package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Ghoul;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RipperDemon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.Bundle;
import java.util.HashSet;

/** One native scheduler actor and one ascent pressure account per room.
 * Never attach two copies of the old single-hero AscensionChallenge buff. */
final class CoopAscent {
    private final CoopParty party;
    private Pulse pulse;
    private float pressure,damageRemainder;
    private boolean lowered;
    private final HashSet<Integer> kills=new HashSet<>();
    CoopAscent(CoopParty party){this.party=party;}

    boolean active(){return pulse!=null;}
    float pressure(){return pressure;}
    boolean lowered(){return lowered;}

    void begin(){
        if(active()||CoopParty.active()!=party||Dungeon.depth!=25||Dungeon.branch!=0
                ||party.amuletHolder()<0||Statistics.highestAscent!=0||Actor.processing())
            throw new IllegalStateException("Invalid cooperative ascent start");
        Statistics.highestAscent=25;
        pulse=new Pulse(this);Actor.addDelayed(pulse,Actor.TICK);
    }

    void onArrive(){
        if(!active()||CoopParty.active()!=party||Actor.processing())throw new IllegalStateException("Invalid ascent arrival");
        // Actor.normalizeCoopFloorTimes retained the remaining delay on this object.
        // Actor.clear removed its old registration, not its accumulated fractional debt.
        Actor.add(pulse);
        Level level=Dungeon.level;
        if(Dungeon.depth<Statistics.highestAscent){
            Statistics.highestAscent=Dungeon.depth;
            if(Dungeon.bossLevel()){
                damageRemainder=0;
                for(Hero member:party.heroes())if(!party.incapacitated(member)&&member.isAlive()){
                    Hunger hunger=member.buff(Hunger.class);
                    if(hunger!=null)hunger.satisfy(Hunger.STARVING);
                    Buff.affect(member,Healing.class).setHeal(member.HT,0,20);
                }
            }else{
                pressure+=2;
                for(int i=0;i<level.length();i++)if(level.map[i]==Terrain.HERO_LKD_DR)Level.set(i,Terrain.DOOR,level);
                for(Mob mob:level.mobs.toArray(new Mob[0])){
                    // Keep independent allied actors and persistent quest/merchant actors;
                    // ordinary nonpersistent enemies use the normal native removal lifecycle.
                    if(mob instanceof CoopParty.OwnedSummon||mob.alignment==Char.Alignment.ALLY)continue;
                    if(!mob.reset())mob.destroyWithoutRewards();
                }
                party.refreshVision();
                level.spawnMob(12);
            }
        }
        if(Statistics.highestAscent<20)
            for(Mob mob:level.mobs.toArray(new Mob[0]))if(mob instanceof Shopkeeper)((Shopkeeper)mob).flee();
        party.refreshVision();
    }

    void enemyKilled(Char enemy){
        // AscensionChallenge.processEnemyKill has already checked the original
        // native boosted-class list and AscensionBuffBlocker.
        if(!active()||CoopParty.active()!=party||enemy==null||!kills.add(enemy.id()))return;
        float before=pressure;
        pressure=Math.max(0,pressure-((enemy instanceof Ghoul||enemy instanceof RipperDemon)?.5f:1f));
        lowered=true;
        // Preserve the original max-level recharge opportunity for each active participant.
        if(before>pressure)for(Hero h:party.heroes())
            if(!party.incapacitated(h)&&h.isAlive()&&h.lvl==Hero.MAX_LEVEL)
                h.earnExp(Math.round(10*(before-pressure)),AscensionChallenge.class);
    }

    private void tick(AscensionChallenge damageSource){
        AscensionChallenge.beckonEnemies();
        if(pressure>=8&&!Dungeon.bossLevel()){
            damageRemainder+=(pressure-4)/4f;
            int damage=(int)damageRemainder;
            damageRemainder-=damage;
            if(damage>0)for(Hero h:party.heroes())if(!party.incapacitated(h)&&h.isAlive())
                h.damage(damage,damageSource,DamageTag.PHYSICAL,DamageTag.AMULET);
        }else damageRemainder=0;
    }

    static boolean isPulse(Actor actor){return actor instanceof Pulse;}

    private static final class Pulse extends Actor {
        final CoopAscent owner;
        private final AscensionChallenge damageSource=new AscensionChallenge();
        Pulse(CoopAscent owner){this.owner=owner;actPriority=BUFF_PRIO;}
        @Override protected boolean act(){
            if(CoopParty.active()!=owner.party||owner.pulse!=this){Actor.remove(this);return true;}
            owner.tick(damageSource);spend(TICK);return true;
        }
    }

    Bundle checkpoint(){
        if(!active()||Actor.processing()||Actor.findById(pulse.id())!=pulse)throw new IllegalStateException("Missing ascent clock");
        Bundle b=new Bundle(),timer=new Bundle();
        pulse.storeInBundle(timer);b.put("pulse",timer);
        b.put("pressure",pressure);b.put("remainder",damageRemainder);b.put("lowered",lowered);
        b.put("kills",kills.stream().mapToInt(Integer::intValue).sorted().toArray());
        return b;
    }

    void restore(Bundle b){
        if(active()||CoopParty.active()!=party||party.amuletHolder()<0
                ||Statistics.highestAscent<1||Statistics.highestAscent>25
                ||Statistics.highestAscent>Dungeon.depth)
            throw new IllegalArgumentException("Invalid saved ascent");
        pressure=b.getFloat("pressure");damageRemainder=b.getFloat("remainder");lowered=b.getBoolean("lowered");
        int[] saved=b.getIntArray("kills");
        if(!Float.isFinite(pressure)||pressure<0||pressure>48||!Float.isFinite(damageRemainder)
                ||damageRemainder<0||damageRemainder>=1||saved==null||!b.contains("pulse")
                ||lowered!=(saved.length>0))throw new IllegalArgumentException("Invalid ascent ledger");
        for(int id:saved)if(id<=0||!kills.add(id))throw new IllegalArgumentException("Invalid ascent kill receipt");
        pulse=new Pulse(this);pulse.restoreFromBundle(b.getBundle("pulse"));Actor.add(pulse);
    }

    void close(){if(pulse!=null){Actor.remove(pulse);pulse=null;}}
}
