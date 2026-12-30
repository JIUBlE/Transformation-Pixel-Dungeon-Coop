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

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class ToxicGas extends OwnedCloud implements Hero.Doom {

    public static ToxicGas seedFromCast(int cell,int amount,Hero caster){
        return seedOwned(cell,amount,ToxicGas.class,caster);
    }
    public static ToxicGas seedFromFury(int cell,int amount,Char caster){
        return seedFury(cell,amount,ToxicGas.class,caster);
    }
    public static ToxicGas seedFromFuryCold(int cell,int amount,Freezing cold){
        return seedFuryCold(cell,amount,ToxicGas.class,cold);
    }
    @Override public void storeInBundle(com.watabou.utils.Bundle bundle){
        super.storeInBundle(bundle);
        // Keep the older field only when exactly representable. A mixed or
        // multi-owner map must never masquerade as one player's whole cloud.
        if(casters!=null&&volume>0&&cur!=null){
            int legacy=0;boolean seen=false;
            for(int i=0;i<cur.length;i++)if(cur[i]>0){
                int source=casterAt(i);
                if(!seen){legacy=source;seen=true;}
                else if(legacy!=source){legacy=0;break;}
            }
            if(legacy>0)bundle.put("proven_caster_id",legacy);
        }
    }
    @Override public void restoreFromBundle(com.watabou.utils.Bundle bundle){
        super.restoreFromBundle(bundle);
        // Earlier cooperative checkpoints recorded one proven caster for the
        // entire (unmixed) cloud, not a per-cell map. Restore only that proof.
        int legacy=bundle.getInt("proven_caster_id");
        if(casters==null&&legacy>0&&volume>0&&cur!=null){
            casters=new int[cur.length];
            for(int i=0;i<cur.length;i++)if(cur[i]>0)casters[i]=legacy;
        }
    }

	@Override
	protected void evolve() {
		super.evolve();

        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        int damage = 1 + Dungeon.scalingDepth()/5;

		Char ch;
		int cell;

		for (int i = area.left; i < area.right; i++){
			for (int j = area.top; j < area.bottom; j++){
				cell = i + j*Dungeon.level.width();
				if (cur[cell] > 0 && (ch = Actor.findChar( cell )) != null) {
					if (!ch.isImmune(this.getClass())) {
						if(this.getClass()== ToxicGas.class){
							Char caster=source(casterAt(cell),ch);
                            if(caster!=null){
                                if(!party.blocksFriendlyEffect(caster,ch)){
                                    Char victim=ch;
                                    party.combatStats().withActorEffect(caster,victim,this,
                                            ()->victim.damage(damage,this,DamageTag.PHYSICAL,DamageTag.TOXIC));
                                }
                            }else ch.damage(damage, this, DamageTag.PHYSICAL, DamageTag.TOXIC);
						}

					}
				}
			}
		}
	}
	
	@Override
	public void use( BlobEmitter emitter ) {
		super.use( emitter );

		emitter.pour( Speck.factory( Speck.TOXIC ), 0.4f );
	}
	
	@Override
	public String tileDesc() {
		return Messages.get(this, "desc");
	}
	
	@Override
	public void onDeath() {
		
		Badges.validateDeathFromGas();
		
		if (Dungeon.fail( this )) {
			GLog.n( Messages.get(this, "ondeath") );
		}
	}
}
