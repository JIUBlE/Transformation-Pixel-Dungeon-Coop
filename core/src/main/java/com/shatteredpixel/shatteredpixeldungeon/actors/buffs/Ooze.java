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

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.BronzeWatch;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class Ooze extends Buff implements Buff.TotalDamage {

	public static final float DURATION = 20f;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	private float left;
	private int provenCasterId;
    private boolean acted = false; //whether the debuff has done any damage at all yet

	private static final String LEFT	= "left";
	private static final String ACTED   = "acted";
	
	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LEFT, left );
		bundle.put( ACTED, acted );
        bundle.put("proven_caster_id",provenCasterId);
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
		left = bundle.getFloat(LEFT);
		acted = bundle.getBoolean(ACTED);
        provenCasterId=bundle.getInt("proven_caster_id");
	}
	
	@Override
	public int icon() {
		return BuffIndicator.OOZE;
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, (DURATION - left) / DURATION);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString((int)left);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", dispTurns(left));
	}
	
	public void set(float left){setFrom(left,null);}

    /** set replaces the native duration rather than stacking a second dose. */
    public void setFrom(float duration,Hero caster){
        this.left=BronzeWatch.adjustDuration(target,duration);
        acted=false;
        CoopParty party=CoopParty.active();
        provenCasterId=party!=null&&party.contains(caster)?caster.id():0;
    }

    public Hero provenOwner(){
        CoopParty party=CoopParty.active();
        if(party!=null&&provenCasterId>0)for(Hero hero:party.heroes())
            if(hero.id()==provenCasterId)return hero;
        return null;
    }

    private Hero talentOwner(){return CoopParty.active()==null?hero:provenOwner();}

    private boolean protectedTeammate(){
        CoopParty party=CoopParty.active();
        return party!=null&&party.blocksFriendlyEffect(provenOwner(),target);
    }

    private void oozeDamage(int amount){
        CoopParty party=CoopParty.active();Hero caster=provenOwner();
        Char victim=target;
        if(party!=null&&caster!=null)
            party.combatStats().withActorEffect(caster,victim,this,()->victim.damage(amount,this,DamageTag.PHYSICAL,DamageTag.OOZE));
        else victim.damage(amount,this,DamageTag.PHYSICAL,DamageTag.OOZE);
    }

	/** Restores a saved state without applying BronzeWatch a second time. */
	void setUnadjusted(float duration, boolean acted) {
		if(duration>left)provenCasterId=0;
        left = Math.max(duration, left);
		this.acted = acted;
	}

	@Override
	public void shortenDuration(int turns) {
		left = shortenedDuration(left, turns);
	}

	public void extend( float duration ) {
		left += BronzeWatch.adjustDuration(target, duration);
	}

	void extendForSwampEntry() {
		left += 3f;
	}

	private boolean cleansingWater() {
		return target != null && !target.flying && Dungeon.level != null
				&& Dungeon.level.water != null && target.pos >= 0
				&& target.pos < Dungeon.level.water.length && Dungeon.level.water[target.pos]
				&& !SwampEntanglement.isSwamp(Dungeon.level);
	}

	@Override
	public boolean act() {
		if (target == null) return true;
		Hero talentOwner=talentOwner();
        boolean potentOoze = talentOwner != null && talentOwner.hasTalent(Talent.POTENT_OOZE);
		//washing away happens before debuff effects if debuff has gotten to act
		//史莱姆
		if (acted && cleansingWater() && !potentOoze){
			detach();
		} else if (target.isAlive()) {
			if(target instanceof Hero && ((Hero) target).subClass.is(HeroSubClass.DARKSLIME)){
				detach();
				return true;
			}
			if(potentOoze && acted && cleansingWater()){
				left -=4 - talentOwner.pointsInTalent(Talent.POTENT_OOZE);
			}
			acted = true;
			if (protectedTeammate()){
                // Existing doses age normally; disabling friendly fire suppresses their damage.
            } else if (Dungeon.scalingDepth() > 5) {
                oozeDamage(1 + Dungeon.scalingDepth() / 5);
			} else if (Dungeon.scalingDepth() == 5){
				oozeDamage(1); //1 dmg per turn vs Goo
			} else if (Random.Int(2) == 0) {
				oozeDamage(1); //0.5 dmg per turn in sewers
			}

			if (!target.isAlive() && target == Dungeon.hero) {
				if (Dungeon.fail( this )) {
					GLog.n( Messages.get(this, "ondeath") );
				}
			}
			spend( TICK );
			left -= TICK;
			if (left <= 0){
				detach();
			}
		} else {
			detach();
		}
		if (cleansingWater() && !potentOoze){
			detach();
		}
		return true;


	}

	@Override
	public Buff.DamageEvent[] totalDamage() {
		int ticks = (int)Math.ceil(left / TICK);
		if (cleansingWater()) {
			Hero talentOwner=talentOwner();
            if (talentOwner == null || !talentOwner.hasTalent(Talent.POTENT_OOZE)) ticks = Math.min(1, ticks);
            else ticks = (int)Math.ceil(left / (TICK + 4 - talentOwner.pointsInTalent(Talent.POTENT_OOZE)));
		}
		return Buff.repeatDamage(nextTurnDamage(), ticks);
	}

	@Override
	public Buff.DamageEvent[] nextTurnDamage() {
		if (target == null || !target.isAlive()||protectedTeammate()) return new Buff.DamageEvent[0];
		if (target instanceof Hero && ((Hero) target).subClass.is(HeroSubClass.DARKSLIME)) {
			return new Buff.DamageEvent[0];
		}
		Hero talentOwner=talentOwner();
        boolean potentOoze = talentOwner != null && talentOwner.hasTalent(Talent.POTENT_OOZE);
		if (acted && cleansingWater() && !potentOoze) return new Buff.DamageEvent[0];

		float expectedDamage;
		if (Dungeon.scalingDepth() > 5) {
			expectedDamage = 1 + Dungeon.scalingDepth() / 5;
		} else if (Dungeon.scalingDepth() == 5) {
			expectedDamage = 1;
		} else {
			expectedDamage = 0.5f;
		}
		return new Buff.DamageEvent[]{new Buff.DamageEvent(
				expectedDamage, this, DamageTag.PHYSICAL, DamageTag.OOZE)};
	}
	/*
	@Override
	public boolean act() {
		//washing away happens before debuff effects if debuff has gotten to act
		if (acted && Dungeon.level.water[target.pos] && !target.flying){
			detach();
		} else if (target.isAlive()) {

			acted = true;
			if (Dungeon.scalingDepth() > 5) {
				target.damage(1 + Dungeon.scalingDepth() / 5, this);
			} else if (Dungeon.scalingDepth() == 5){
				target.damage(1, this); //1 dmg per turn vs Goo
			} else if (Random.Int(2) == 0) {
				target.damage(1, this); //0.5 dmg per turn in sewers
			}

			if (!target.isAlive() && target == Dungeon.hero) {
				Dungeon.fail( this );
				GLog.n( Messages.get(this, "ondeath") );
			}
			spend( TICK );
			left -= TICK;
			if (left <= 0){
				detach();
			}
		} else {
			detach();
		}
		if (Dungeon.level.water[target.pos] && !target.flying){
			detach();
		}
		return true;
	}

	 */

}
