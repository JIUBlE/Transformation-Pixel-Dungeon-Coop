/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2025 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.blobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SnowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;

public class Freezing extends OwnedFlame {
    // A bottle can break synchronously while this very blob is walking
    // its old grid. Native Blob.seed writes cur (and changes volume), which
    // would lose already-scanned cells at the upcoming cur/off swap.
    // Cooperative shatter appends to the next native grid exactly once.
    private transient boolean coopEvolving;
    private transient int[] pendingCold,pendingCasters;

    public static Freezing seedFromCast(int cell,int amount,Char caster){
        Freezing current=(Freezing)Dungeon.level.blobs.get(Freezing.class);
        if(CoopParty.active()!=null&&current!=null&&current.coopEvolving){
            current.queueCold(cell,amount,caster);
            return current;
        }
        return seedOwned(cell,amount,Freezing.class,caster);
    }
    private void queueCold(int cell,int amount,Char caster){
        if(amount<=0)return;
        if(!Dungeon.level.insideMap(cell))throw new IllegalArgumentException("Invalid cold shatter seed");
        if(pendingCold==null){pendingCold=new int[cur.length];pendingCasters=new int[cur.length];}
        int id=CoopParty.active().contains(caster)?caster.id():0;
        if(pendingCold[cell]==0)pendingCasters[cell]=id;
        else if(pendingCasters[cell]!=id)pendingCasters[cell]=0;
        pendingCold[cell]+=amount;
    }
    private void commitPendingCold(){
        if(pendingCold==null)return;
        for(int cell=0;cell<pendingCold.length;cell++)if(pendingCold[cell]>0){
            int id=pendingCasters[cell];
            int source=off[cell]==0?id:casterAt(cell)==id?id:0;
            if(source>0&&casters==null)casters=new int[cur.length];
            if(casters!=null)casters[cell]=source;
            off[cell]+=pendingCold[cell];volume+=pendingCold[cell];
            area.union(cell%Dungeon.level.width(),cell/Dungeon.level.width());
        }
    }

	/** Releases one frost potion's worth of cold around a cell on the active level. */
	public static void seedBurst(Level level, int center) {
		if (level == null || level != Dungeon.level || center < 0 || center >= level.length()) return;
		Freezing cold = null;
		int width = level.width();
		int centerX = center % width;
		int centerY = center / width;
		for (int y = Math.max(1, centerY - 1); y <= Math.min(level.height() - 2, centerY + 1); y++) {
			for (int x = Math.max(1, centerX - 1); x <= Math.min(width - 2, centerX + 1); x++) {
				int cell = x + y * width;
				if (!level.solid[cell]) cold = Blob.seed(cell, 10, Freezing.class, level);
			}
		}
		if (cold != null) GameScene.add(cold);
	}
	
	@Override
	protected void evolve() {
        if(CoopParty.active()==null){evolveNative();return;}
        coopEvolving=true;
        java.util.Arrays.fill(off,0);
        try{evolveNative();commitPendingCold();}
        finally{coopEvolving=false;pendingCold=null;pendingCasters=null;}
    }

    private void evolveNative() {
		
		int cell;
		
		Fire fire = (Fire)Dungeon.level.blobs.get( Fire.class );
		CursedFlame cursedFlame = (CursedFlame)Dungeon.level.blobs.get( CursedFlame.class );
		
		for (int i = area.left-1; i <= area.right; i++) {
			for (int j = area.top-1; j <= area.bottom; j++) {
				cell = i + j*Dungeon.level.width();
				if (CoopParty.active()!=null&&!Dungeon.level.insideMap(cell))continue;
				if (cur[cell] > 0) {
					boolean hasFire = fire != null && fire.volume > 0 && fire.cur[cell] > 0;
					boolean hasCursedFlame = cursedFlame != null && cursedFlame.volume > 0
							&& cursedFlame.cur[cell] > 0;
					
					if (hasFire || hasCursedFlame){
						if (hasFire) fire.clear(cell);
						if (hasCursedFlame) cursedFlame.clear(cell);
						off[cell] = cur[cell] = 0;
                        if(casters!=null)casters[cell]=0;
						continue;
					}
					
					Freezing.freeze(cell,owner(casterAt(cell)));
					
					off[cell] = cur[cell] - 1;
					volume += off[cell];
                        if(off[cell]<=0&&casters!=null)casters[cell]=0;
				} else {
					off[cell] = 0;
				}
			}
		}
	}
	
    /** Validate the complete original random pool before a scheduled
     * cooperative Chill may become Frost. Late arrivals are rechecked. */
    public static boolean coopFullFreezeAllowed(Char ch,Hero source){
        return Frost.coopInventoryFreezeAllowed(ch,source,true);
    }
	public static void freeze(int cell){freeze(cell,null);}
    public static void freeze(int cell,Hero caster){
		BlacksmithWebAnchor.clearAt(cell);
		Char ch = Actor.findChar( cell );
		CoopParty party=CoopParty.active();
        if (ch != null && !ch.isImmune(Freezing.class)
                &&(party==null||(!(ch instanceof Mimic&&ch.alignment==Char.Alignment.NEUTRAL)
                        &&!party.blocksFriendlyEffect(caster,ch)))) {
            if(party!=null)party.noteFriendlyAction(caster,ch);
			if (ch.buff(Frost.class) != null){
				Buff.affect(ch, Frost.class, 2f);
			} else {
				Chill chill = ch.buff(Chill.class);
				float turnsToAdd = Dungeon.level.water[cell] ? 5f : 3f;
				if (chill != null){
					float chillToCap = Chill.DURATION - chill.cooldown();
					chillToCap /= ch.resist(Chill.class); //account for resistance to chill
					turnsToAdd = Math.min(turnsToAdd, chillToCap);
				}
				if (turnsToAdd > 0f) {
					Buff.affect(ch, Chill.class, turnsToAdd);
				}
				if (chill != null
						&& chill.cooldown() >= Chill.DURATION &&
						!ch.isImmune(Frost.class)&&(party==null||coopFullFreezeAllowed(ch,caster))){
					if(party==null)Buff.affect(ch, Frost.class, Frost.DURATION);
                    else Frost.applyFromCoop(ch,caster,Frost.DURATION,false);
				}
			}
		}
		
		Heap heap = Dungeon.level.heaps.get( cell );
		if (heap != null) { if(party==null)heap.freeze();else heap.freezeForCoop(caster); }
	}
	
	@Override
	public void use( BlobEmitter emitter ) {
		super.use( emitter );
		emitter.start( SnowParticle.FACTORY, 0.05f, 0 );
	}
	
	@Override
	public String tileDesc() {
		return Messages.get(this, "desc");
	}
	
	//legacy functionality from before this was a proper blob. Returns true if this cell is visible
	public static boolean affect( int cell ) {return affect(cell,null);}

    public static boolean affect(int cell,Hero caster){
		BlacksmithWebAnchor.clearAt(cell);
		
		Char ch = Actor.findChar( cell );
        CoopParty party=CoopParty.active();
		if (ch != null&&(party==null||!party.blocksFriendlyEffect(caster,ch))) {
            if(party!=null)party.noteFriendlyAction(caster,ch);
			if (Dungeon.level.water[ch.pos]){
				if(party==null)Buff.prolong(ch, Frost.class, Frost.DURATION * 3);
                else Frost.applyFromCoop(ch,caster,Frost.DURATION*3,true);
			} else {
				if(party==null)Buff.prolong(ch, Frost.class, Frost.DURATION);
                else Frost.applyFromCoop(ch,caster,Frost.DURATION,true);
			}
		}

		Fire fire = (Fire) Dungeon.level.blobs.get(Fire.class);
		if (fire != null && fire.volume > 0) {
			fire.clear( cell );
		}
		CursedFlame cursedFlame = (CursedFlame) Dungeon.level.blobs.get(CursedFlame.class);
		if (cursedFlame != null && cursedFlame.volume > 0) {
			cursedFlame.clear(cell);
		}

		MagicalFireRoom.EternalFire eternalFire = (MagicalFireRoom.EternalFire)Dungeon.level.blobs.get(MagicalFireRoom.EternalFire.class);
		if (eternalFire != null && eternalFire.volume > 0) {
			eternalFire.clear( cell );
		}
		
		Heap heap = Dungeon.level.heaps.get( cell );
		if (heap != null) {
			if(party==null)heap.freeze();else heap.freezeForCoop(caster);
		}
		
		if (Dungeon.level.heroFOV[cell]) {
			if(com.watabou.noosa.Game.instance!=null&&com.watabou.noosa.Game.scene() instanceof GameScene) CellEmitter.get( cell ).start( SnowParticle.FACTORY, 0.2f, 6 );
			return true;
		} else {
			return false;
		}
	}
}
