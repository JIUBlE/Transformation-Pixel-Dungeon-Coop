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

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ElmoParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Brimstone;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.food.ChargrilledMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.BronzeWatch;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class Burning extends Buff implements Hero.Doom, Buff.TotalDamage, Char.DeathAttribution {
	
	private static final float DURATION = 8f;
	
	private float left;
	private boolean acted = false; //whether the debuff has done any damage at all yet
	private int provenCasterId;
    private int provenFuryActorId;
	private int burnIncrement = 0; //for tracking burning of hero items
	
	private static final String LEFT	= "left";
	private static final String ACTED	= "acted";
	private static final String BURN	= "burnIncrement";

	{
		type = buffType.NEGATIVE;
		announced = true;
	}
	
	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LEFT, left );
		bundle.put( ACTED, acted );
		bundle.put( BURN, burnIncrement );
        bundle.put("proven_caster_id",provenCasterId);
        if(provenFuryActorId>0)bundle.put("proven_fury_actor_id",provenFuryActorId);
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
		left = bundle.getFloat( LEFT );
		acted = bundle.getBoolean( ACTED );
		burnIncrement = bundle.getInt( BURN );
        provenCasterId=bundle.getInt("proven_caster_id");
        provenFuryActorId=bundle.getInt("proven_fury_actor_id");
        if(provenFuryActorId<0||provenFuryActorId>0&&provenCasterId>0)throw new IllegalArgumentException("Invalid native burning origin");
	}

	@Override
	public boolean attachTo(Char target) {
		Buff.detach( target, Chill.class);

		return super.attachTo(target);
	}

	/** Restores a saved state without invoking Actor.restoreFromBundle. */
	void setUnadjusted(float duration, boolean acted, int burnIncrement) {
		left = Math.max(duration, left);
		this.acted = acted;
		this.burnIncrement = burnIncrement;
        provenCasterId=0;provenFuryActorId=0;
	}

	@Override
	public void detach() {
		super.detach();
        if(target instanceof Hero && (CoopParty.active()==null||target.isAlive()) && ((Hero) target).hasTalent(Talent.NIRVANA)){
			Hero hero = (Hero) target;
			if (hero.HP < hero.HT ) {
				hero.heal(Math.round(hero.lvl/2));
			}
		}

	}

	@Override
	public boolean act() {
        CoopParty party=CoopParty.active();
        if(party!=null&&party.blocksFriendlyEffect(responsibleChar(target),target)){detach();return true;}
        // The live native commander protection must shield an existing
        // periodic effect before any private inventory RNG, collateral
        // ignition or status mutation, not merely its HP damage. Age the
        // original timer once without incrementing the inventory burn age.
        if(party!=null&&(party.incapacitated(target)
                ||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(target))){
            spend(TICK);left-=TICK;
            if(left<=0)detach();
            return true;
        }

		if (acted && Dungeon.level.water[target.pos] && !target.flying){
			Hero owner=target instanceof Hero?(Hero)target:null;
            if (owner!=null && owner.pointsNegative(Talent.UPDRAFT)>0){
				Buff levitation=owner.buff(Levitation.class);
				if(levitation!=null){
					levitation.detach();
				}
			}
			detach();
			return true;
		} else if (target.isAlive() && !target.isImmune(getClass())) {
			Hero owner=target instanceof Hero?(Hero)target:null;
            if(owner!=null && owner.pointsNegative(Talent.UPDRAFT)>0 && owner.buffs(Levitation.class).isEmpty() && left>1){
				Buff.affect(owner, Levitation.class,left);
			}

			acted = true;
			int damage = Random.NormalIntRange( 1, 3 + Dungeon.scalingDepth()/4 );
			Buff.detach( target, Chill.class);

			if (target instanceof Hero
					&& target.buff(TimekeepersHourglass.timeStasis.class) == null
					&& target.buff(TimeStasis.class) == null) {
				
				Hero hero = (Hero)target;

				hero.damage( damage, this , DamageTag.PHYSICAL, DamageTag.FIRE);
                if(CoopParty.active()!=null && !hero.isAlive()){
                    // This tick caused incapacitation. Settle the tick but do not
                    // mutate a downed hero's backpack after the life transition.
                    if(target!=null){spend(TICK);left-=TICK;if(left<=0)detach();}
                    return true;
                }

				burnIncrement++;

				//at 4+ turns, there is a (turns-3)/3 chance an item burns\
				int chance = burnIncrement - 3;
				if(hero.pointsNegative(Talent.BONE_FIRE)==2){
					chance *= 2;
				}
				if (Random.Int(3) < chance && !VaultLevel.isActive()){
					burnIncrement = 0;

					ArrayList<Item> burnable = new ArrayList<>();
					//does not reach inside of containers
					if (!hero.belongings.lostInventory()) {
						for (Item i : hero.belongings.backpack.items) {
							if (!i.unique && (i instanceof Scroll || i instanceof MysteryMeat || i instanceof FrozenCarpaccio)) {
								burnable.add(i);
							}
						}
					}

					if (!burnable.isEmpty()){
						Item toBurn = Random.element(burnable).detach(hero.belongings.backpack);
						GLog.w( Messages.capitalize(Messages.get(this, "burnsup", toBurn.title())) );
						if (toBurn instanceof MysteryMeat || toBurn instanceof FrozenCarpaccio){
							ChargrilledMeat steak = new ChargrilledMeat();
							if (!steak.collect( hero.belongings.backpack )) {
								Heap heap=Dungeon.level.drop(steak,hero.pos);
                                if(heap.sprite!=null)heap.sprite.drop();
							}
						}
						Heap.burnFX( hero.pos );
					}
				}
				
			} else {
				target.damage( damage, this , DamageTag.PHYSICAL, DamageTag.FIRE);
			}

			// Final death removes this buff while damage is being resolved.
			// Do not continue with the now-detached target or burning actor.
			if (target == null || !target.isAlive()) {
				return true;
			}

			if (target instanceof Thief && ((Thief) target).item != null) {

				Item item = ((Thief) target).item;

				if (!item.unique && item instanceof Scroll) {
					if(target.sprite!=null)target.sprite.emitter().burst( ElmoParticle.FACTORY, 6 );
					((Thief)target).item = null;
				} else if (item instanceof MysteryMeat) {
					if(target.sprite!=null)target.sprite.emitter().burst( ElmoParticle.FACTORY, 6 );
					((Thief)target).item = new ChargrilledMeat();
				}

			}

		} else {

			detach();
			return true;
		}
		
		if (Dungeon.level.flamable[target.pos] && Blob.volumeAt(target.pos, Fire.class) == 0) {
			Char caster=responsibleChar(target);
            if(CoopParty.active()!=null&&caster!=null&&provenFuryActorId>0&&!(caster instanceof Hero))
                GameScene.add(Fire.seedFromFuryBurning(target.pos,4,this));
            else GameScene.add(CoopParty.active()!=null && caster!=null
                    ? Fire.seedFromCast(target.pos,4,caster) : Blob.seed(target.pos,4,Fire.class));
		}
		
		spend( TICK );
		left -= TICK;
		
		if (left <= 0 ||
			(Dungeon.level.water[target.pos] && !target.flying)) {
			
			detach();
		}
		
		return true;
	}

	@Override
	public Buff.DamageEvent[] totalDamage() {
		int ticks = (int)Math.ceil(left / TICK);
		if (Dungeon.level != null && target != null && Dungeon.level.water[target.pos] && !target.flying) ticks = Math.min(1, ticks);
		return Buff.repeatDamage(nextTurnDamage(), ticks);
	}

	@Override
	public Buff.DamageEvent[] nextTurnDamage() {
        CoopParty party=CoopParty.active();
		if (target == null || !target.isAlive() || left <= 0 || target.isImmune(getClass())
                || party!=null&&(party.incapacitated(target)
                    ||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(target)
                    ||party.blocksFriendlyEffect(responsibleChar(target),target))) {
			return new Buff.DamageEvent[0];
		}
		if (acted && Dungeon.level != null && target.pos >= 0
				&& target.pos < Dungeon.level.length()
				&& Dungeon.level.water[target.pos] && !target.flying) {
			return new Buff.DamageEvent[0];
		}
		int maxDamage = 3 + Dungeon.scalingDepth() / 4;
		float expectedDamage = (1 + maxDamage) / 2f;
		return new Buff.DamageEvent[]{new Buff.DamageEvent(
				expectedDamage, this, DamageTag.PHYSICAL, DamageTag.FIRE)};
	}
	
	public void reignite( Char ch ) {
		reignite( ch, DURATION );
	}
	
	public void reignite( Char ch, float duration ) {
        reigniteFrom(ch,duration,null);
    }

    public void reigniteFrom(Char ch,Char caster) { reigniteFrom(ch,DURATION,caster); }

    public void reigniteFrom(Char ch,float duration,Char caster) {
        int nextCaster=CoopParty.active()!=null&&CoopParty.active().contains(caster)?caster.id():0;
        mergeOrigin(nextCaster,0);
        reigniteDuration(ch,duration);
    }

    private void mergeOrigin(int heroId,int furyId){
        if(left<=0){provenCasterId=heroId;provenFuryActorId=furyId;}
        else if(provenCasterId!=heroId||provenFuryActorId!=furyId){provenCasterId=0;provenFuryActorId=0;}
    }

    public void reigniteFromFury(Char ch,Char caster){
        if(!ChaosMagicFury.resolvingFor(caster))throw new IllegalStateException("Invalid deferred burning origin");
        CoopParty party=CoopParty.active();Char accountable=party.combatStats().originFor(ch,caster);
        int owner=party.contains(accountable)?accountable.id():0;
        mergeOrigin(owner,owner==0&&!party.contains(caster)?caster.id():0);
        reigniteDuration(ch,DURATION);
    }

    /** Native per-cell Fire delivery after the original Fury event, not a
     * fresh wand cast or a public origin setter. */
    public void reigniteFromFuryFire(Char ch,Fire blob){
        Char caster=blob==null?null:blob.provenFuryDelivery(ch);
        if(caster==null||ch==null)throw new IllegalStateException("Invalid native Fury fire delivery");
        if(target!=ch)return; // native attach failed (e.g. actual immunity)
        mergeOrigin(0,caster.id());reigniteDuration(ch,DURATION);
    }

    /** A real subsequent Burning tick may seed native terrain fire, using
     * only its already-established original monster provenance. */
    public Char provenFuryFireSource(int cell){
        CoopParty party=CoopParty.active();
        if(party==null||!Actor.isCurrentActor(this)||target==null||!target.isAlive()
                ||target.pos!=cell||Actor.findChar(cell)!=target||provenFuryActorId<=0
                ||party.incapacitated(target)||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(target))return null;
        Char actor=responsibleChar(target);
        return actor!=null&&!(actor instanceof Hero)&&actor.id()==provenFuryActorId?actor:null;
    }

    private void reigniteDuration(Char ch,float duration){
        duration = BronzeWatch.adjustDuration(ch, duration);
		if (ch.isImmune(Burning.class)){
			/*
			if (ch.glyphLevel(Brimstone.class) >= 0){
				//generate avg of 1 shield per turn per 50% boost, to a max of 4x boost
				float shieldChance = 2*(Armor.Glyph.genericProcChanceMultiplier(ch) - 1f);
				int shieldCap = Math.round(shieldChance*4f);
				int shieldGain = (int)shieldChance;
				if (Random.Float() < shieldChance%1) shieldGain++;
				if (shieldCap > 0 && shieldGain > 0){
					Barrier barrier = Buff.affect(ch, Barrier.class);
					if (barrier.shielding() < shieldCap){
						barrier.incShield(1);
					}
				}
			}

			 */
			if (ch.glyphLevel(Brimstone.class) >= 0){
				//generate avg of 1 shield per turn per 50% boost, to a max of 4x boost
				float shieldChance = 2*(Armor.Glyph.genericProcChanceMultiplier(ch) - 1f);
				int shieldCap = Math.round(shieldChance*4f);
				int shieldGain = (int)shieldChance;
				if (Random.Float() < shieldChance%1) shieldGain++;
				if (shieldCap > 0 && shieldGain > 0){
					Barrier barrier = Buff.affect(ch, Barrier.class);
					if (barrier.shielding() < shieldCap){
						barrier.incShield(Math.min(shieldGain, shieldCap - barrier.shielding()));
					}
				}
			}
		}
		if (left < duration) left = duration;
		acted = false;
	}

	@Override
	public void shortenDuration(int turns) {
		left = shortenedDuration(left, turns);
	}

	public void extend( float duration ) {
		left += BronzeWatch.adjustDuration(target, duration);
        if(duration>0){provenCasterId=0;provenFuryActorId=0;}
	}
	
    /** Native additive burning with the cast owner retained only while all
     * contributing durations have provably the same source. */
    public void extendFromCast(float duration,Char caster){
        int next=CoopParty.active()!=null&&CoopParty.active().contains(caster)?caster.id():0;
        mergeOrigin(next,0);
        left+=BronzeWatch.adjustDuration(target,duration);
    }

    @Override public Char responsibleChar(Char victim){
        Actor caster=provenCasterId>0?Actor.findById(provenCasterId):null;
        if(caster instanceof Char)return (Char)caster;
        CoopParty party=CoopParty.active();
        if(party==null||provenFuryActorId<=0)return null;
        Char actor=Actor.findCharById(provenFuryActorId);
        // An original monster cause may not be reassigned retroactively
        // to a hero who later converts that monster into a summon.
        return actor!=null&&!(actor instanceof Hero)&&actor.isAlive()
                &&(actor==victim||!party.contains(CoopParty.summonOwner(actor)))?actor:null;
    }

	@Override
	public int icon() {
		return BuffIndicator.FIRE;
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
	public void fx(boolean on) {
        if(target==null||target.sprite==null)return;
		if (on) target.sprite.add(CharSprite.State.BURNING);
		else target.sprite.remove(CharSprite.State.BURNING);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", dispTurns(left));
	}

	@Override
	public void onDeath() {
		
		Badges.validateDeathFromFire();
		
		if (Dungeon.fail( this )) {
			GLog.n( Messages.get(this, "ondeath") );
		}
	}
}
