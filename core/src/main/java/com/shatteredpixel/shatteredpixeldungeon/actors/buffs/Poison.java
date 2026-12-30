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

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.PoisonParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.BronzeWatch;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class Poison extends Buff implements Hero.Doom, Buff.TotalDamage, Char.DeathAttribution {
	
	protected float left;
    private int provenCasterId;
	
	private static final String LEFT	= "left";

	{
		type = buffType.NEGATIVE;
		announced = true;
	}
	
	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LEFT, left );
        bundle.put("proven_caster_id",provenCasterId);
		
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		left = bundle.getFloat( LEFT );
        provenCasterId=bundle.getInt("proven_caster_id");
	}
	
	public void set( float duration ) {setFromCast(duration,null);}
    public void setFromCast(float duration,Char caster){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty p=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        int id=p!=null&&p.contains(caster)?caster.id():0;
        if(left<=0)provenCasterId=id;else if(provenCasterId!=id)provenCasterId=0;
        duration = BronzeWatch.adjustDuration(target, duration);
		this.left = Math.max(duration, left);
	}

    /** Actual native hostile attack. Keep the original duration and mixed-source
     * semantics; only the registered current attacker may supply attribution. */
    public void setFromNativeAttack(float duration,Char caster){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty p=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        if(p==null){set(duration);return;}
        if(target==null||caster==null||p.incapacitated(target)
                ||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(target)
                ||!com.shatteredpixel.shatteredpixeldungeon.actors.Actor.isHostile(caster,target))return;
        int id=com.shatteredpixel.shatteredpixeldungeon.actors.Actor.isCurrentActor(caster)
                &&com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findById(caster.id())==caster?caster.id():0;
        if(left<=0)provenCasterId=id;else if(provenCasterId!=id)provenCasterId=0;
        this.left=Math.max(BronzeWatch.adjustDuration(target,duration),left);
    }

	/** Applies a saved duration without applying BronzeWatch a second time. */
	void setUnadjusted(float duration) {
		left = Math.max(duration, left);
        provenCasterId=0;
	}

	@Override
	public void shortenDuration(int turns) {
		left = shortenedDuration(left, turns);
	}

	public void extend( float duration ) {
        if(duration>0)provenCasterId=0;
        this.left+=BronzeWatch.adjustDuration(target,duration);
    }
    public void extendFromCast(float duration,Char caster){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty p=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        int id=p!=null&&p.contains(caster)?caster.id():0;
        if(left<=0)provenCasterId=id;
        else if(duration>0&&provenCasterId!=id)provenCasterId=0;
        this.left+=BronzeWatch.adjustDuration(target,duration);
    }

	/** Delays the first poison tick without changing its stored duration. */
	public void delay( float duration ) {
		postpone(duration);
	}
	
	@Override
	public int icon() {
		return BuffIndicator.POISON;
	}
	
	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.6f, 0.2f, 0.6f);
	}

	public String iconTextDisplay(){
		return Integer.toString((int) left);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", dispTurns(left));
	}

	@Override
	public boolean attachTo(Char target) {
		if (super.attachTo(target)){
			if(target.sprite!=null)CellEmitter.center(target.pos).burst( PoisonParticle.SPLASH, 5 );
			return true;
		} else
			return false;
	}

    @Override public Char responsibleChar(Char victim){
        com.shatteredpixel.shatteredpixeldungeon.actors.Actor a=provenCasterId<=0?null:com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findById(provenCasterId);
        return a instanceof Char?(Char)a:null;
    }

	@Override
	public boolean act() {
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty p=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        if(p!=null&&p.blocksFriendlyEffect(responsibleChar(target),target)){detach();return true;}
        if (target.isAlive()) {
			
			target.damage( (int)(left / 3) + 1, this , DamageTag.PHYSICAL, DamageTag.POISON);
			spend( TICK );
			
			if ((left -= TICK) <= 0) {
				detach();
			}
			
		} else {
			
			detach();
			
		}
		
		return true;
	}

	@Override
	public Buff.DamageEvent[] totalDamage() {
		if (nextTurnDamage().length == 0) return new Buff.DamageEvent[0];
		java.util.ArrayList<Buff.DamageEvent> events = new java.util.ArrayList<>();
		for (float duration = left; duration > 0; duration -= TICK) {
			events.add(new Buff.DamageEvent((int)(duration / 3) + 1, this, DamageTag.PHYSICAL, DamageTag.POISON));
		}
		return events.toArray(new Buff.DamageEvent[0]);
	}

	@Override
	public Buff.DamageEvent[] nextTurnDamage() {
		if (target == null || !target.isAlive() || left <= 0) return new Buff.DamageEvent[0];
		return new Buff.DamageEvent[]{new Buff.DamageEvent(
				(int)(left / 3) + 1, this, DamageTag.PHYSICAL, DamageTag.POISON)};
	}

	@Override
	public void onDeath() {
		Badges.validateDeathFromPoison();
		
		if (Dungeon.fail( this )) {
			GLog.n( Messages.get(this, "ondeath") );
		}
	}
}
