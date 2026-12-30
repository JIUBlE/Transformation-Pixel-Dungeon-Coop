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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Sacrificial;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sickle;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

public class Bleeding extends Buff implements Buff.TotalDamage, Char.DeathAttribution {

	{
		type = buffType.NEGATIVE;
		announced = true;
	}
	
	protected float level;

	//used in specific cases where the source of the bleed is important for death logic
	private Class source;
    private int provenCasterId;

	public float level(){
		return level;
	}
	
	private static final String LEVEL	= "level";
	private static final String SOURCE	= "source";
	
	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LEVEL, level );
		bundle.put( SOURCE, source );
        bundle.put("proven_caster_id",provenCasterId);
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		level = bundle.getFloat( LEVEL );
		source = bundle.getClass( SOURCE );
        provenCasterId=bundle.getInt("proven_caster_id");
	}
	
	public void set( float level ) {
		set( level, null );
	}

	public void set( float level, Class source ){
        setFromCast(level,source,null);
    }
    /** A stronger native bleed replaces the previous source. Unknown additions
     * never create a false player-attributed damage event. */
    public void setFromCast(float level,Class source,Char caster){
		if (this.level < level) {
			this.level = Math.max(this.level, level);
			this.source = source;
            CoopParty party=CoopParty.active();
            provenCasterId=party!=null&&party.contains(caster)?caster.id():0;
		}
	}

    /**
     * One actual native monster hit may replace the bleed or add its own
     * ambush strength. Credit only a registered currently executing hostile
     * actor; a mixed stronger pre-existing bleed is deliberately unattributed.
     */
    public void setFromNativeAttack(float level, float extension, Char caster){
        CoopParty party=CoopParty.active();
        if(party==null||caster==null||target==null||!Actor.isCurrentActor(caster)
                ||Actor.findById(caster.id())!=caster||!Actor.isHostile(caster,target)
                ||party.incapacitated(target)||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(target))return;
        if(this.level<level){
            this.level=level;
            this.source=null;
            provenCasterId=caster.id();
        }
        if(extension>0){
            this.level+=extension;
            if(provenCasterId!=caster.id())provenCasterId=0;
        }
    }

	public void extend( float amount ) {
		level += amount;
        if(amount>0)provenCasterId=0;
	}
	
    @Override public Char responsibleChar(Char victim){
        Actor source=provenCasterId>0?Actor.findById(provenCasterId):null;
        return source instanceof Char?(Char)source:null;
    }

	@Override
	public int icon() {
		return BuffIndicator.BLEEDING;
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(Math.round(level));
	}
	
	@Override
	public boolean act() {
        CoopParty party=CoopParty.active();
        if(party!=null&&party.blocksFriendlyEffect(responsibleChar(target),target)){detach();return true;}
		if (target.isAlive()) {
			
			level = Random.NormalFloat(level / 2f, level);
			int dmg = Math.round(level);
			
			if (dmg > 0) {
				
				target.damage( dmg, this , DamageTag.PHYSICAL, DamageTag.BLEEDING);
				if (target.sprite != null && target.sprite.visible) {
					Splash.at( target.sprite.center(), -PointF.PI / 2, PointF.PI / 6,
							target.sprite.blood(), Math.min( 10 * dmg / target.HT, 10 ) );
				}
				
				if (com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active()==null && target == Dungeon.hero && !target.isAlive()) {
					if (source == Chasm.class){
						Badges.validateDeathFromFalling();
					} else if (source == Sacrificial.class){
						Badges.validateDeathFromFriendlyMagic();
					}
					if (Dungeon.fail( this )) {
						GLog.n( Messages.get(this, "ondeath") );
					}
				}

				if (source == Sickle.HarvestBleedTracker.class && !target.isAlive()){
					MeleeWeapon.onAbilityKill(Dungeon.hero, target);
				}
				
				spend( TICK );
			} else {
				detach();
			}
			
		} else {
			
			detach();
			
		}
		
		return true;
	}

	@Override
	public Buff.DamageEvent[] totalDamage() {
		// This branch reduces bleeding before each hit, so its remaining expectation is 3*level.
		return nextTurnDamage().length == 0 ? new Buff.DamageEvent[0]
				: new Buff.DamageEvent[]{new Buff.DamageEvent(level * 3f, this, DamageTag.PHYSICAL, DamageTag.BLEEDING)};
	}

	@Override
	public Buff.DamageEvent[] nextTurnDamage() {
		if (target == null || !target.isAlive() || level <= 0) return new Buff.DamageEvent[0];
		// The next hit rolls uniformly around level/2..level; display its expectation without RNG.
		return new Buff.DamageEvent[]{new Buff.DamageEvent(
				Math.max(0f, level * 0.75f), this, DamageTag.PHYSICAL, DamageTag.BLEEDING)};
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", Math.round(level));
	}
}
