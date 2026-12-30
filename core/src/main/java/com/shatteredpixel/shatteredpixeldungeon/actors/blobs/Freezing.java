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
    public static Freezing seedFromCast(int cell,int amount,Char caster){
        Freezing existing=(Freezing)Dungeon.level.blobs.get(Freezing.class);
        if(existing!=null&&existing.coopEvolving){
            existing.queueCold(cell,amount,caster);
            return existing;
        }
        return seedOwned(cell,amount,Freezing.class,caster);
    }
    /** Elemental Strike is admitted only for the separately verified
     * incidental potion pool. Ordinary original cold retains its wider
     * already-tested behavior. A mixed cold cell conservatively retains
     * the restricted source policy until its cold volume is gone. */
    public static Freezing seedFromElementalCast(int cell,int amount,Char caster){
        Freezing old=(Freezing)Dungeon.level.blobs.get(Freezing.class);
        if(old!=null&&old.coopEvolving){
            CoopParty party=CoopParty.active();
            old.queueColdId(cell,amount,party!=null&&party.contains(caster)?caster.id():0,true);
            return old;
        }
        Freezing result=seedOwned(cell,amount,Freezing.class,caster);
        if(amount>0&&CoopParty.active()!=null){
            if(result.restrictedCold==null)result.restrictedCold=new boolean[Dungeon.level.length()];
            result.restrictedCold[cell]=true;
        }
        return result;
    }
    private boolean[] restrictedCold;
    private transient boolean[] nextRestricted;
    private boolean restrictedAt(int cell){return restrictedCold!=null&&restrictedCold[cell];}
    @Override public void storeInBundle(com.watabou.utils.Bundle b){
        super.storeInBundle(b);
        if(volume>0&&restrictedCold!=null)b.put("restricted_elemental_cold",restrictedCold);
    }
    @Override public void restoreFromBundle(com.watabou.utils.Bundle b){
        super.restoreFromBundle(b);
        restrictedCold=b.contains("restricted_elemental_cold")?b.getBooleanArray("restricted_elemental_cold"):null;
        if(restrictedCold!=null&&(cur==null||restrictedCold.length!=cur.length))restrictedCold=null;
    }

    // A real cold tick can burst a Frost/Purity bottle during its own
    // iteration. In co-op the original input is processed at most once;
    // native new seed amounts merge into the next buffer with provenance.
    private transient boolean coopEvolving;
    private transient int[] coldOwners;

    private void queueCold(int cell,int amount,Char caster){
        if(amount<=0)return;
        CoopParty p=CoopParty.active();
        int source=p!=null&&p.contains(caster)?caster.id():0;
        queueColdId(cell,amount,source,false);
    }
    private void queueColdId(int cell,int amount,int source,boolean restricted){
        if(amount<=0)return;
        coldOwners[cell]=off[cell]==0?source:coldOwners[cell]==source?source:0;
        nextRestricted[cell]|=restricted;
        off[cell]+=amount;
        volume+=amount;
        area.union(cell%Dungeon.level.width(),cell/Dungeon.level.width());
    }
    @Override public void seed(Level level,int cell,int amount){
        if(coopEvolving)queueCold(cell,amount,null);
        else super.seed(level,cell,amount);
    }
    @Override public void clear(int cell){
        if(restrictedCold!=null)restrictedCold[cell]=false;
        if(!coopEvolving){super.clear(cell);return;}
        nextRestricted[cell]=false;
        volume-=cur[cell]+off[cell];
        cur[cell]=off[cell]=0;
        if(casters!=null)casters[cell]=0;
        coldOwners[cell]=0;
    }
    @Override public void fullyClear(){
        if(!coopEvolving){restrictedCold=null;super.fullyClear();return;}
        if(restrictedCold!=null)java.util.Arrays.fill(restrictedCold,false);
        java.util.Arrays.fill(nextRestricted,false);
        java.util.Arrays.fill(cur,0);java.util.Arrays.fill(off,0);
        if(casters!=null)java.util.Arrays.fill(casters,0);
        java.util.Arrays.fill(coldOwners,0);
        area.setEmpty();volume=0;
    }

    private void evolveCoop(){
        int left=area.left,right=area.right,top=area.top,bottom=area.bottom;
        Fire fire=(Fire)Dungeon.level.blobs.get(Fire.class);
        CursedFlame cursed=(CursedFlame)Dungeon.level.blobs.get(CursedFlame.class);
        java.util.Arrays.fill(off,0);
        coldOwners=new int[cur.length];nextRestricted=new boolean[cur.length];
        volume=0;for(int value:cur)volume+=value;
        coopEvolving=true;
        try{
            for(int x=left-1;x<=right;x++)for(int y=top-1;y<=bottom;y++){
                int cell=x+y*Dungeon.level.width();
                if(!Dungeon.level.insideMap(cell)||cur[cell]<=0)continue;
                // A preceding frozen bottle may have created one of the
                // opposing blobs; read the live level when resolving a cell.
                if(fire==null)fire=(Fire)Dungeon.level.blobs.get(Fire.class);
                if(cursed==null)cursed=(CursedFlame)Dungeon.level.blobs.get(CursedFlame.class);
                boolean hasFire=fire!=null&&fire.volume>0&&fire.cur[cell]>0;
                boolean hasCursed=cursed!=null&&cursed.volume>0&&cursed.cur[cell]>0;
                if(hasFire||hasCursed){
                    if(hasFire)fire.clear(cell);
                    if(hasCursed)cursed.clear(cell);
                    clear(cell);
                    continue;
                }
                int source=casterAt(cell);
                boolean restricted=restrictedAt(cell);
                freeze(cell,owner(source),restricted);
                // Purity or another nested effect can clear this input.
                // Newly seeded ice is already in off, not this old input.
                int old=cur[cell];
                cur[cell]=0;volume-=old;
                queueColdId(cell,Math.max(0,old-1),source,restricted);
            }
            volume=0;for(int value:off)volume+=value;
            casters=coldOwners;restrictedCold=nextRestricted;
        }finally{
            coopEvolving=false;coldOwners=null;nextRestricted=null;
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
        if(CoopParty.active()!=null){evolveCoop();return;}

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
	
    private static boolean coldTarget(Char ch,Hero caster,CoopParty party){
        return ch!=null&&(party==null||ch.isAlive()&&!party.incapacitated(ch)
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(ch)
                &&!party.blocksFriendlyEffect(caster,ch));
    }

	public static void freeze(int cell){freeze(cell,null);}
    public static boolean coopFullFreezeAllowed(Char target,Hero source){return Frost.coopInventoryFreezeAllowed(target,source,true);}
    public static void freeze(int cell,Hero caster){freeze(cell,caster,false);}
    private static void freeze(int cell,Hero caster,boolean restricted){
		BlacksmithWebAnchor.clearAt(cell);
		Char ch = Actor.findChar( cell );
		CoopParty party=CoopParty.active();
        if(coldTarget(ch,caster,party)&&!ch.isImmune(Freezing.class)
                &&(!restricted||!(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic&&ch.alignment==Char.Alignment.NEUTRAL))){
            if(party!=null)party.noteFriendlyAction(caster,ch);
			if (ch.buff(Frost.class) != null){
				if(restricted)Frost.applyFromCoop(ch,caster,2f,false);else Frost.affectFromCast(ch,caster,2f);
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
						!ch.isImmune(Frost.class)&&(!restricted||coopFullFreezeAllowed(ch,caster))){
                    if(restricted)Frost.applyFromCoop(ch,caster,Frost.DURATION,false);else Frost.affectFromCast(ch,caster,Frost.DURATION);
				}
			}
		}
		
		Heap heap = Dungeon.level.heaps.get( cell );
		if (heap != null){if(restricted)heap.freezeForCoop(caster);else heap.freeze(caster);}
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

    public static boolean affect(int cell,Hero caster){return affect(cell,caster,true);}
    public static boolean affect(int cell,Hero caster,boolean affectOccupant){
		BlacksmithWebAnchor.clearAt(cell);
		
		Char ch = Actor.findChar( cell );
        CoopParty party=CoopParty.active();
		if(affectOccupant&&coldTarget(ch,caster,party)){
            if(party!=null)party.noteFriendlyAction(caster,ch);
			if (Dungeon.level.water[ch.pos]){
				Frost.prolongFromCast(ch,caster,Frost.DURATION*3);
			} else {
				Frost.prolongFromCast(ch,caster,Frost.DURATION);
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
			heap.freeze(caster);
		}
		
		if (Dungeon.level.heroFOV[cell]) {
			if(com.watabou.noosa.Game.instance!=null&&com.watabou.noosa.Game.scene() instanceof GameScene) CellEmitter.get( cell ).start( SnowParticle.FACTORY, 0.2f, 6 );
			return true;
		} else {
			return false;
		}
	}
}
