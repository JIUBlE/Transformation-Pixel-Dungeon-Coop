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

public class ToxicGas extends Blob implements Hero.Doom {

    // Conservatively attribute only an unmixed native cloud. Overlap with an
    // ordinary seed or a different caster is environmental (not false credit).
    private int provenCasterId;
    public static ToxicGas seedFromCast(int cell,int amount,Hero caster){
        ToxicGas previous=(ToxicGas)Dungeon.level.blobs.get(ToxicGas.class);
        int id=caster==null?0:caster.id();
        boolean unmixed=previous==null||previous.volume==0||previous.provenCasterId==id;
        ToxicGas gas=Blob.seed(cell,amount,ToxicGas.class);
        if(amount>0&&unmixed)gas.provenCasterId=id;
        return gas;
    }
    @Override public void seed(com.shatteredpixel.shatteredpixeldungeon.levels.Level level,int cell,int amount){
        super.seed(level,cell,amount);
        if(amount>0)provenCasterId=0;
    }
    @Override public void storeInBundle(com.watabou.utils.Bundle bundle){
        super.storeInBundle(bundle);
        bundle.put("proven_caster_id",provenCasterId);
    }
    @Override public void restoreFromBundle(com.watabou.utils.Bundle bundle){
        super.restoreFromBundle(bundle);
        provenCasterId=bundle.getInt("proven_caster_id");
    }

	@Override
	protected void evolve() {
		super.evolve();

		if(volume==0)provenCasterId=0;
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        Actor origin=party==null||provenCasterId<=0?null:Actor.findById(provenCasterId);
        int damage = 1 + Dungeon.scalingDepth()/5;

		Char ch;
		int cell;

		for (int i = area.left; i < area.right; i++){
			for (int j = area.top; j < area.bottom; j++){
				cell = i + j*Dungeon.level.width();
				if (cur[cell] > 0 && (ch = Actor.findChar( cell )) != null) {
					if (!ch.isImmune(this.getClass())) {
						if(this.getClass()== ToxicGas.class){
							if(origin instanceof Hero&&party.contains((Hero)origin)){
                                Char victim=ch;
                                party.combatStats().withActorEffect((Hero)origin,victim,this,
                                        ()->victim.damage(damage,this,DamageTag.PHYSICAL,DamageTag.TOXIC));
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
