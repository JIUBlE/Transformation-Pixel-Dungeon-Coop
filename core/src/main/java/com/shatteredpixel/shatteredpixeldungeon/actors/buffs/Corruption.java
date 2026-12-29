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

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class Corruption extends AllyBuff implements Buff.TotalDamage {

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	private float buildToDamage = 0f;

    /** Conversion came from this actual party hero. Older or environmental
     * corruptions intentionally retain no claimed owner. */
    private int coopOwnerId;
    void bindCoopOwner(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero owner){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        if(coopOwnerId==0&&party!=null&&party.contains(owner))coopOwnerId=owner.id();
    }
    public static com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero ownerFor(Char actor){
        if(actor==null||actor.alignment!=Char.Alignment.ALLY)return null;
        Corruption buff=actor.buff(Corruption.class);
        if(buff==null||buff.coopOwnerId<=0)return null;
        com.shatteredpixel.shatteredpixeldungeon.actors.Actor found=com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findById(buff.coopOwnerId);
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        return party!=null&&found instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero
                &&party.contains((com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero)found)
                ?(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero)found:null;
    }

	@Override public Buff.DamageEvent[] totalDamage() {
		return target == null || !target.isAlive() ? new Buff.DamageEvent[0]
				: new Buff.DamageEvent[]{new Buff.DamageEvent(target.HT, this, DamageTag.PHYSICAL, DamageTag.CORRUPTION)};
	}

	@Override public Buff.DamageEvent[] nextTurnDamage() {
		return target == null || !target.isAlive() ? new Buff.DamageEvent[0]
				: new Buff.DamageEvent[]{new Buff.DamageEvent((int)(buildToDamage + target.HT/100f), this, DamageTag.PHYSICAL, DamageTag.CORRUPTION)};
	}
	private static final String BUILD_TO_DAMAGE = "build_to_damage";

	//corrupted enemies are usually fully healed and cleansed of most debuffs
	public static void corruptionHeal(Char target){
        target.heal(target.HT);
		for (Buff buff : target.buffs()) {
			if (buff.type == Buff.buffType.NEGATIVE
					&& !(buff instanceof SoulMark)
					&& !(buff instanceof Corruption)) {
				buff.detach();
			}
		}
	}
	
	@Override
	public boolean act() {
		buildToDamage += target.HT/100f;

		int damage = (int)buildToDamage;
		buildToDamage -= damage;

		if (damage > 0)
			target.damage(damage, this, DamageTag.PHYSICAL, DamageTag.CORRUPTION);

		spend(TICK);

		return true;
	}

	@Override
	public void fx(boolean on) {
		if (on) target.sprite.add( CharSprite.State.DARKENED );
		else if (target.invisible == 0) target.sprite.remove( CharSprite.State.DARKENED );
	}

	@Override
	public int icon() {
		return BuffIndicator.CORRUPT;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(BUILD_TO_DAMAGE, buildToDamage);
        if(coopOwnerId>0)bundle.put("coop_owner",coopOwnerId);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		buildToDamage = bundle.getFloat(BUILD_TO_DAMAGE);
        coopOwnerId=bundle.getInt("coop_owner");
	}

}
