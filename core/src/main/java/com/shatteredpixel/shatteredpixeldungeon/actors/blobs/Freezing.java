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
    /** Tower Fury cold must retain its audited original-bottle policy even
     * when mixed with an environmental or another proven source. */
    private boolean[] furyCold;
    private transient boolean[] nextFuryCold;
    private transient int furyDeliveryCell=-1,furyDeliveryToken;
    private boolean furyAt(int cell){return furyCold!=null&&furyCold[cell];}
    public boolean provenFuryPolicyAt(int cell){return cur!=null&&cell>=0&&cell<cur.length&&cur[cell]>0&&furyAt(cell);}
    public final boolean deliveringFuryColdAt(int cell){
        return coopEvolving&&Actor.isCurrentActor(this)&&furyDeliveryCell==cell&&cell>=0
                &&Dungeon.level.blobs.get(Freezing.class)==this;
    }
    public final int furyColdDeliveryToken(){
        if(!deliveringFuryColdAt(furyDeliveryCell))throw new IllegalStateException("Invalid native persistent cold delivery");
        return furyDeliveryToken;
    }
    public final Char furyColdDeliverySource(Char target){
        return source(furyColdDeliveryToken(),target);
    }
    public static Freezing seedFromFury(int cell,int amount,Char caster){
        Freezing result=seedFury(cell,amount,Freezing.class,caster);
        if(amount>0){
            if(result.furyCold==null)result.furyCold=new boolean[Dungeon.level.length()];
            result.furyCold[cell]=true;
        }
        return result;
    }
    public static Freezing seedFromFuryCold(int cell,int amount,Freezing source){
        if(source==null)throw new IllegalStateException("Missing native persistent cold source");
        int token=source.furyColdDeliveryToken();
        source.queueColdId(cell,amount,token,false,true);
        return source;
    }

    private boolean[] restrictedCold;
    private transient boolean[] nextRestricted;
    private boolean restrictedAt(int cell){return restrictedCold!=null&&restrictedCold[cell];}
    @Override public void storeInBundle(com.watabou.utils.Bundle b){
        super.storeInBundle(b);
        if(volume>0&&restrictedCold!=null)b.put("restricted_elemental_cold",restrictedCold);
        if(volume>0&&furyCold!=null)b.put("restricted_fury_cold",furyCold);
    }
    @Override public void restoreFromBundle(com.watabou.utils.Bundle b){
        super.restoreFromBundle(b);
        restrictedCold=b.contains("restricted_elemental_cold")?b.getBooleanArray("restricted_elemental_cold"):null;
        if(restrictedCold!=null&&(cur==null||restrictedCold.length!=cur.length))restrictedCold=null;
        furyCold=b.contains("restricted_fury_cold")?b.getBooleanArray("restricted_fury_cold"):null;
        if(furyCold!=null&&(cur==null||furyCold.length!=cur.length))throw new IllegalArgumentException("Invalid native Fury cold policy");
        if(casters!=null)for(int i=0;i<casters.length;i++)if(casters[i]<0&&(furyCold==null||!furyCold[i]))
            throw new IllegalArgumentException("Unproven signed cold token");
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
        queueColdId(cell,amount,source,restricted,false);
    }
    private void queueColdId(int cell,int amount,int source,boolean restricted,boolean fury){
        if(amount<=0)return;
        coldOwners[cell]=off[cell]==0?source:coldOwners[cell]==source?source:0;
        nextRestricted[cell]|=restricted;nextFuryCold[cell]|=fury;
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
        if(furyCold!=null)furyCold[cell]=false;
        if(!coopEvolving){super.clear(cell);return;}
        nextRestricted[cell]=false;nextFuryCold[cell]=false;
        volume-=cur[cell]+off[cell];
        cur[cell]=off[cell]=0;
        if(casters!=null)casters[cell]=0;
        coldOwners[cell]=0;
    }
    @Override public void fullyClear(){
        if(!coopEvolving){restrictedCold=null;furyCold=null;super.fullyClear();return;}
        if(restrictedCold!=null)java.util.Arrays.fill(restrictedCold,false);
        if(furyCold!=null)java.util.Arrays.fill(furyCold,false);
        java.util.Arrays.fill(nextRestricted,false);java.util.Arrays.fill(nextFuryCold,false);
        java.util.Arrays.fill(cur,0);java.util.Arrays.fill(off,0);
        if(casters!=null)java.util.Arrays.fill(casters,0);
        java.util.Arrays.fill(coldOwners,0);
        area.setEmpty();volume=0;
    }

    /** Pure preflight on the live actual footprint. Direct candidates
     * validate their own geometry without recursively revisiting the same
     * physical bottle. Nested cold becomes input of a later native tick. */
    public static boolean furyFootprintAllowed(int center,Char caster){
        for(int step:com.watabou.utils.PathFinder.NEIGHBOURS9){
            int cell=center+step;
            if(Dungeon.level.insideMap(cell)&&!Dungeon.level.solid[cell]&&!furyCellAllowed(cell,caster,false))return false;
        }
        return true;
    }
    private static boolean furyCellAllowed(int cell,Char caster,boolean nested){
        CoopParty party=CoopParty.active();Char ch=Actor.findChar(cell);
        Level floor=Dungeon.level;
        // The initial bottle checked these original hazards. Recheck the
        // actual live input as occupants/terrain can change before a later tick.
        if(!floor.insideMap(cell)||floor.solid[cell]||floor.pit[cell]||floor.getTransition(cell)!=null
                ||floor.map[cell]==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WELL
                ||floor.plants.get(cell)!=null||floor.traps.get(cell)!=null&&floor.traps.get(cell).active)return false;
        if(ch!=null&&ch.isAlive()&&(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic
                ||ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC
                ||Char.hasProp(ch,Char.Property.BOSS)||Char.hasProp(ch,Char.Property.BOSS_MINION)))return false;
        if(coldTarget(ch,caster,party)&&!ch.isImmune(Freezing.class)
                &&!(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic&&ch.alignment==Char.Alignment.NEUTRAL)
                &&ch.buff(Frost.class)==null&&!ch.isImmune(Frost.class)
                &&!Frost.coopFuryColdInventoryAllowed(ch,caster,nested))return false;
        Heap heap=Dungeon.level.heaps.get(cell);
        return heap==null||heap.coopFuryColdAllowed(caster,nested);
    }
    @Override public boolean act(){
        if(CoopParty.active()!=null&&volume>0&&furyCold!=null){
            // Validate every actual input before spending or mutating any
            // cell. Opposing native fire cancels cold without freezing.
            for(int cell=0;cell<cur.length;cell++)if(cur[cell]>0&&furyAt(cell)
                    &&Blob.volumeAt(cell,Fire.class)==0&&Blob.volumeAt(cell,CursedFlame.class)==0
                    &&!furyCellAllowed(cell,source(casterAt(cell),Actor.findChar(cell)),true))
                throw new IllegalStateException("Unadapted native Tower Fury cold candidate");
        }
        return super.act();
    }

    private void evolveCoop(){
        int left=area.left,right=area.right,top=area.top,bottom=area.bottom;
        Fire fire=(Fire)Dungeon.level.blobs.get(Fire.class);
        CursedFlame cursed=(CursedFlame)Dungeon.level.blobs.get(CursedFlame.class);
        java.util.Arrays.fill(off,0);
        coldOwners=new int[cur.length];nextRestricted=new boolean[cur.length];nextFuryCold=new boolean[cur.length];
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
                boolean restricted=restrictedAt(cell),fury=furyAt(cell);
                if(fury){
                    furyDeliveryCell=cell;furyDeliveryToken=source;
                    try{freeze(cell,source(source,Actor.findChar(cell)),true,this);}
                    finally{furyDeliveryCell=-1;furyDeliveryToken=0;}
                }else freeze(cell,owner(source),restricted);
                // Purity or another nested effect can clear this input.
                // Newly seeded ice is already in off, not this old input.
                int old=cur[cell];
                cur[cell]=0;volume-=old;
                queueColdId(cell,Math.max(0,old-1),source,restricted,fury);
            }
            volume=0;for(int value:off)volume+=value;
            casters=coldOwners;restrictedCold=nextRestricted;furyCold=nextFuryCold;
        }finally{
            coopEvolving=false;coldOwners=null;nextRestricted=null;nextFuryCold=null;
            furyDeliveryCell=-1;furyDeliveryToken=0;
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
	
    private static boolean coldTarget(Char ch,Char caster,CoopParty party){
        return ch!=null&&(party==null||ch.isAlive()&&!party.incapacitated(ch)
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(ch)
                &&!party.blocksFriendlyEffect(caster,ch));
    }

	public static void freeze(int cell){freeze(cell,null);}
    public static boolean coopFullFreezeAllowed(Char target,Hero source){return Frost.coopInventoryFreezeAllowed(target,source,true);}
    public static void freeze(int cell,Hero caster){freeze(cell,caster,false);}
    private static void freeze(int cell,Hero caster,boolean restricted){
        freeze(cell,caster,restricted,null);
    }
    private static void freeze(int cell,Char caster,boolean restricted,Freezing fury){
        Hero ordinaryCaster=caster instanceof Hero?(Hero)caster:null;
		BlacksmithWebAnchor.clearAt(cell);
		Char ch = Actor.findChar( cell );
		CoopParty party=CoopParty.active();
        if(coldTarget(ch,caster,party)&&!ch.isImmune(Freezing.class)
                &&(!restricted||!(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic&&ch.alignment==Char.Alignment.NEUTRAL))){
            if(party!=null)party.noteFriendlyAction(caster,ch);
			if (ch.buff(Frost.class) != null){
				if(fury!=null)Frost.applyFromFuryCold(ch,fury,2f);
                else if(restricted)Frost.applyFromCoop(ch,ordinaryCaster,2f,false);else Frost.affectFromCast(ch,ordinaryCaster,2f);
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
						!ch.isImmune(Frost.class)&&(!restricted||fury!=null||coopFullFreezeAllowed(ch,ordinaryCaster))){
                    if(fury!=null)Frost.applyFromFuryCold(ch,fury,Frost.DURATION);
                    else if(restricted)Frost.applyFromCoop(ch,ordinaryCaster,Frost.DURATION,false);else Frost.affectFromCast(ch,ordinaryCaster,Frost.DURATION);
				}
			}
		}
		
		Heap heap = Dungeon.level.heaps.get( cell );
		if (heap != null){
            if(fury!=null)heap.freezeForFuryCold(fury);
            else if(restricted)heap.freezeForCoop(ordinaryCaster);else heap.freeze(ordinaryCaster);
        }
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
	
    /** A committed chasm SnapFreeze is synchronous. Inspect the entire
     * original footprint and every genuine initial native item candidate.
     * An unverified nested callback defers the complete physical bottle,
     * not merely that candidate. No delayed cold policy or voluntary
     * throw/plant admission is changed by this internal arrival check. */
    public static boolean coopChasmSnapAllowed(int center){
        CoopParty party=CoopParty.active();
        Level floor=Dungeon.level;
        if(party==null||floor==null||Dungeon.branch!=0||!floor.insideMap(center))return false;
        for(int step:com.watabou.utils.PathFinder.NEIGHBOURS9){
            int cell=center+step;
            if(cell<0||cell>=floor.length())return false;
            if(floor.solid[cell])continue;
            if(!floor.insideMap(cell))return false;
            Char target=Actor.findChar(cell);
            if(coldTarget(target,null,party)){
                // The initial native attach may freeze ANY original direct
                // inventory candidate, not a filtered sample or a guessed
                // visible type. The exact splash-only pool cannot seed a
                // second delayed cold/fire or move someone into this scan.
                if(target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic
                        ||target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC
                        ||Char.hasProp(target,Char.Property.BOSS)||Char.hasProp(target,Char.Property.BOSS_MINION))return false;
                if(target.buff(Frost.class)==null&&!Frost.coopInventoryFreezeAllowed(target,null,false))return false;
            }
            Heap heap=floor.heaps.get(cell);
            if(heap==null||heap.type!=Heap.Type.HEAP)continue;
            for(com.shatteredpixel.shatteredpixeldungeon.items.Item item:heap.items){
                if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion&&!item.unique
                        &&!((com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion)item)
                        .canFreezeShatterForCoop(cell,null,false))return false;
                if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb
                        &&((com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)item).fuse!=null
                        &&!(item instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar.Spider)
                        &&(item.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.class
                        ||!(((com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)item).fuse
                        instanceof com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.CoopFuse)))return false;
            }
        }
        return true;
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
