package com.shatteredpixel.shatteredpixeldungeon.actors.blobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CursedBurning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CursedFlameDamage;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.CursedFlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

/** A persistent green fire, independent from ordinary Fire and Burning. */
public class CursedFlame extends OwnedFlame implements Hero.Doom, Char.DeathAttribution {
    private transient Hero damageOwner;
    public static CursedFlame seedFromCast(int cell,int amount,Char caster){
        return seedOwned(cell,amount,CursedFlame.class,caster);
    }
    @Override public Char responsibleChar(Char victim){return damageOwner;}

    /** Matches the lifetime ordinary fire assigns when it spreads to combustible terrain. */
    public static final int COMBUSTIBLE_TERRAIN_DURATION = 4;

    /** Cursed flame may occupy open terrain and combustible obstacles, but not inert solid terrain. */
    public static boolean canIgnite(Level level, int cell) {
        return level != null && level.insideMap(cell)
                && (!level.solid[cell] || level.flamable[cell]);
    }

    /** Returns the shared terrain lifetime while preserving the caller's open-cell duration. */
    public static int ignitionDuration(Level level, int cell, int openCellDuration) {
        return level != null && level.insideMap(cell) && level.flamable[cell]
                ? COMBUSTIBLE_TERRAIN_DURATION : openCellDuration;
    }

    @Override protected void evolve() {
        Freezing freeze = (Freezing) Dungeon.level.blobs.get(Freezing.class);
        boolean observe = false;
        int width = Dungeon.level.width();
        int[] nextCasters=casters==null?null:new int[cur.length];
        for (int x = area.left - 1; x <= area.right; x++) {
            for (int y = area.top - 1; y <= area.bottom; y++) {
                int cell = x + y * width;
                if (!Dungeon.level.insideMap(cell)) continue;

                if (!canIgnite(Dungeon.level, cell)) {
                    off[cell] = 0;
                    continue;
                }

                boolean freezing = freeze != null && freeze.volume > 0 && freeze.cur != null
                        && freeze.cur[cell] > 0;
                int remaining;
                if (cur[cell] > 0) {
                    if (freezing) {
                        freeze.clear(cell);
                        cur[cell] = off[cell] = 0;
                        continue;
                    }
                    int source=casterAt(cell);
                    burn(cell,owner(source));
                    remaining = cur[cell] - 1;
                    if(remaining>0&&nextCasters!=null)nextCasters[cell]=source;
                    if (remaining == 0 && Dungeon.level.flamable[cell]) {
                        Dungeon.level.destroy(cell);
                        GameScene.updateMap(cell);
                        observe = true;
                    }
                } else if (!freezing && Dungeon.level.flamable[cell]
                        && (hasFlame(x - 1, y) || hasFlame(x + 1, y)
                        || hasFlame(x, y - 1) || hasFlame(x, y + 1))) {
                    remaining = COMBUSTIBLE_TERRAIN_DURATION;
                    int source=spreadCaster(cell);
                    if(nextCasters!=null)nextCasters[cell]=source;
                    burn(cell,owner(source));
                    area.union(x, y);
                } else {
                    remaining = 0;
                }
                off[cell] = remaining;
                volume += remaining;
            }
        }
        casters=nextCasters;
        if (observe) Dungeon.observe();
    }

    private boolean hasFlame(int x, int y) {
        int cell = x + y * Dungeon.level.width();
        return Dungeon.level.insideMap(cell) && cur[cell] > 0;
    }

    private void burn(int cell,Hero caster) {
        Char target = Actor.findChar(cell);
        CoopParty party=CoopParty.active();
        if (target != null && (party==null || target.isAlive()&&!party.incapacitated(target)
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(target)
                &&!party.blocksFriendlyEffect(caster,target))
                && !target.isImmune(CursedFlame.class)) {
            Hero previous=damageOwner;
            damageOwner=caster;
            try {
                CursedFlameDamage.apply(target, CursedFlameDamage.roll(target), this);
            } finally {
                damageOwner=previous;
            }
            if (target.isAlive()) CursedBurning.applyFrom(target, CursedBurning.DURATION,caster);
        }
        Heap heap = Dungeon.level.heaps.get(cell);
        if (heap != null) {
            if(party==null)heap.burnWithCursedFlame();
            else heap.burnFromCoopFlame(caster,true);
        }
        Plant plant = Dungeon.level.plants.get(cell);
        if (plant != null){
            if(CoopParty.active()!=null)plant.wither(caster);
            else plant.wither();
        }
    }

    @Override public void use(BlobEmitter emitter) {
        super.use(emitter);
        emitter.pour(CursedFlameParticle.FACTORY, 0.03f);
    }

    @Override public String tileDesc() { return Messages.get(this, "desc"); }

    @Override public void onDeath() {
        Badges.validateDeathFromFire();
        if (Dungeon.fail(this)) GLog.n(Messages.get(this, "ondeath"));
    }
}
