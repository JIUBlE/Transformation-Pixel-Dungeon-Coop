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

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FireImbue;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Brimstone;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;

public class Fire extends OwnedFlame {

    public static Fire seedFromCast(int cell,int amount,Char caster){
        return seedOwned(cell,amount,Fire.class,caster);
    }
    public static Fire seedFromFury(int cell,int amount,Char caster){
        return seedFury(cell,amount,Fire.class,caster);
    }
    public static Fire seedFromFuryCold(int cell,int amount,Freezing cold){
        return seedFuryCold(cell,amount,Fire.class,cold);
    }

    /** Only a real scheduled attributed Burning actor can inherit its
     * established monster cause into a subsequently ignited ground cell. */
    public static Fire seedFromFuryBurning(int cell,int amount,Burning burning){
        Char actor=burning==null?null:burning.provenFuryFireSource(cell);
        if(actor==null)throw new IllegalStateException("Invalid persistent Fury fire source");
        return seedToken(cell,amount,Fire.class,-actor.id());
    }

    private transient Char deliveryActor,deliveryVictim;
    private transient int deliveryCell=-1;
    public final Char provenFuryDelivery(Char victim){
        return Actor.isCurrentActor(this)&&victim!=null&&victim==deliveryVictim&&victim.pos==deliveryCell
                &&Actor.findChar(deliveryCell)==victim&&deliveryActor!=null&&deliveryActor.isAlive()
                &&!(deliveryActor instanceof Hero)&&Actor.findCharById(deliveryActor.id())==deliveryActor
                &&Dungeon.level.blobs.get(Fire.class)==this?deliveryActor:null;
    }
    private void burnOwnedCell(int cell,int token){
        Char victim=Actor.findChar(cell),caster=source(token,victim);
        if(token<0&&caster!=null){
            if(!Actor.isCurrentActor(this))throw new IllegalStateException("Unscheduled persistent Fury fire delivery");
            deliveryActor=caster;deliveryVictim=victim;deliveryCell=cell;
            try{burnCell(cell,caster,this);}
            finally{deliveryActor=null;deliveryVictim=null;deliveryCell=-1;}
        }else burnCell(cell,caster,null);
    }

	@Override
	protected void evolve() {

		boolean[] flamable = Dungeon.level.flamable;
		int cell;
		int fire;
		
		Freezing freeze = (Freezing)Dungeon.level.blobs.get( Freezing.class );

		boolean observe = false;
        CoopParty party=CoopParty.active();
        int[] nextCasters=casters==null?null:new int[cur.length];

		for (int i = area.left-1; i <= area.right; i++) {
			for (int j = area.top-1; j <= area.bottom; j++) {
				cell = i + j*Dungeon.level.width();
				if (!Dungeon.level.insideMap(cell)) {
					if (cell >= 0 && cell < off.length) {
						off[cell] = 0;
					}
					continue;
				}
				if (cur[cell] > 0) {
					
					if (freeze != null && freeze.volume > 0 && freeze.cur[cell] > 0){
						freeze.clear(cell);
						off[cell] = cur[cell] = 0;
						continue;
					}

                    Hero caster=owner(casterAt(cell));
                    burnOwnedCell(cell,casterAt(cell));

                    fire=cur[cell]-1;
                    Hero fireTalent=party==null?hero:caster;
                    if(fireTalent!=null && fireTalent.pointsNegative(Talent.BONE_FIRE)>0){
						fire = cur[cell];
					}
                    if(fire>0&&nextCasters!=null)nextCasters[cell]=casterAt(cell);
                    if (fire <= 0 && flamable[cell]) {

						Dungeon.level.destroy( cell );

						observe = true;
						GameScene.updateMap( cell );

					}

				} else if (freeze == null || freeze.volume <= 0 || freeze.cur[cell] <= 0) {

					if (flamable[cell]
							&& (cur[cell-1] > 0
							|| cur[cell+1] > 0
							|| cur[cell-Dungeon.level.width()] > 0
							|| cur[cell+Dungeon.level.width()] > 0)) {
						fire = 4;
                        int source=spreadCaster(cell);
                        if(nextCasters!=null)nextCasters[cell]=source;
                        burnOwnedCell(cell,source);
						area.union(i, j);
					} else {
						fire = 0;
					}

				} else {
					fire = 0;
				}

				volume += (off[cell] = fire);
			}
		}

        casters=nextCasters;
        if (observe) {
			Dungeon.observe();
		}
	}
	
	public static void burn( int pos ) { burn(pos,null); }

    public static void burn(int pos,Hero caster) {
        burnCell(pos,caster,null);
    }
    private static void burnCell(int pos,Char caster,Fire provenBlob) {
		BlacksmithWebAnchor.clearAt(pos);
		Char ch = Actor.findChar( pos );
        CoopParty party=CoopParty.active();
        boolean allowed=party==null||!party.incapacitated(ch)
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(ch)
                &&!party.blocksFriendlyEffect(caster,ch);
		if(ch!=null&&ch.isAlive()&&!ch.isImmune(Fire.class)
                &&allowed&&(party==null||!(ch instanceof Mimic&&ch.alignment==Char.Alignment.NEUTRAL))){
            Burning burning=Buff.affect(ch,Burning.class);
            if(provenBlob!=null)burning.reigniteFromFuryFire(ch,provenBlob);
            else burning.reigniteFrom(ch,caster);
        }
        if(ch instanceof Hero&&allowed){
            Hero victim=(Hero)ch;
            if(victim.glyphLevel(Brimstone.class)>=0 && victim.subClass.is(HeroSubClass.COMBATMASTER)){
                Buff.affect(victim, FireImbue.class).set(4f);
            }
        }
		
		Heap heap = Dungeon.level.heaps.get( pos );
		if (heap != null) {
            if(party==null)heap.burn();
            else heap.burnFromCoopFlame(caster,false);
		}

		Plant plant = Dungeon.level.plants.get( pos );
		if (plant != null){
			if(CoopParty.active()!=null)plant.wither(caster);
            else plant.wither();
		}
	}
	
	@Override
	public void use( BlobEmitter emitter ) {
		super.use( emitter );
		emitter.pour( FlameParticle.FACTORY, 0.03f );
	}
	
	@Override
	public String tileDesc() {
		return Messages.get(this, "desc");
	}
}
