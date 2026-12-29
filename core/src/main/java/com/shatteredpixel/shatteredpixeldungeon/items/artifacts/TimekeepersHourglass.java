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

package com.shatteredpixel.shatteredpixeldungeon.items.artifacts;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.BronzeWatch;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.plants.Rotberry;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class TimekeepersHourglass extends Artifact {

	{
		image = ItemSpriteSheet.ARTIFACT_HOURGLASS;

		levelCap = 5;

		charge = 5+level();
		partialCharge = 0;
		chargeCap = 5+level();

		defaultAction = AC_ACTIVATE;
	}

	@Override
	public void resetForTrinity(int visibleLevel) {
		super.resetForTrinity(visibleLevel);
		charge = visibleLevel/2 - 1; //grants 4-10 turns of time freeze
	}

	public static final String AC_ACTIVATE = "ACTIVATE";

	//keeps track of generated sandbags.
	public int sandBags = 0;

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		if (isEquipped( hero )
				&& !cursed
				&& hero.buff(MagicImmune.class) == null
				&& (charge > 0 || activeBuff != null)) {
			actions.add(AC_ACTIVATE);
		}
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {

		super.execute(hero, action);

		if (hero.buff(MagicImmune.class) != null) return;

		if (action.equals(AC_ACTIVATE)){

			if (!isEquipped( hero ))        GLog.i( Messages.get(Artifact.class, "need_to_equip") );
			else if (activeBuff != null) {
				if (activeBuff instanceof timeStasis) { //do nothing
				} else {
					activeBuff.detach();
					GLog.i( Messages.get(this, "deactivate") );
				}
			} else if (charge <= 0)         GLog.i( Messages.get(this, "no_charge") );
			else if (cursed)                GLog.i( Messages.get(this, "cursed") );
			else GameScene.show(
						new WndOptions(new ItemSprite(this),
								Messages.titleCase(name()),
								Messages.get(this, "prompt"),
								Messages.get(this, "stasis"),
								Messages.get(this, "freeze")) {
							@Override
							protected void onSelect(int index) {
								if (index == 0) {
									GLog.i( Messages.get(TimekeepersHourglass.class, "onstasis") );
									GameScene.flash(0x80FFFFFF);
									Sample.INSTANCE.play(Assets.Sounds.TELEPORT);

									activeBuff = new timeStasis();
									Talent.onArtifactUsed(Dungeon.hero);
									activeBuff.attachTo(Dungeon.hero);
								} else if (index == 1) {

									//This might be really good...
									for (Mob mob : Dungeon.level.mobs.toArray( new Mob[0] )) {
										if (Dungeon.level.heroFOV[mob.pos]) {
											artifactProc(mob, visiblyUpgraded(), 1);
										}
									}
									GLog.i( Messages.get(TimekeepersHourglass.class, "onfreeze") );
									GameScene.flash(0x80FFFFFF);
									Sample.INSTANCE.play(Assets.Sounds.TELEPORT);

									Invisibility.dispel(Dungeon.hero);
									activeBuff = new timeFreeze();
									Talent.onArtifactUsed(Dungeon.hero);
									activeBuff.attachTo(Dungeon.hero);
									charge--;
									((timeFreeze)activeBuff).processTime(0f);
								}
							}
						}
				);
		}
	}

    private transient Bundle coopPassiveState,coopActiveState;

    private boolean coopOwner(Hero owner){
        CoopParty party=CoopParty.active();
        return party!=null&&owner!=null&&party.contains(owner)&&owner.isAlive()&&party.ownerOf(this)==owner
                &&isEquipped(owner)&&!owner.belongings.lostInventory()&&isIdentified()&&quantity()==1
                &&whaleOwner()==0&&!isExtractionRaidLoot();
    }
    public int coopCharge(){return charge;}
    public int coopChargeCap(){return chargeCap;}
    private boolean coopTimeReady(Hero owner){
        return coopOwner(owner)&&owner.paralysed<=0&&!cursed&&owner.buff(MagicImmune.class)==null
                &&activeBuff==null&&charge>0&&owner.buff(timeFreeze.class)==null
                &&owner.buff(timeStasis.class)==null&&owner.buff(com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle.TimeBubble.class)==null
                &&owner.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TimeStasis.class)==null;
    }
    public boolean coopFreezeAllowed(Hero owner){return coopTimeReady(owner)&&!owner.isImmune(timeFreeze.class);}
    public boolean coopStasisAllowed(Hero owner){
        return coopTimeReady(owner)&&!owner.isImmune(timeStasis.class);
    }
    public boolean stasisForCoop(Hero owner){
        if(!Actor.isCurrentActor(owner)||owner.sprite!=null||!coopStasisAllowed(owner))return false;
        timeStasis stasis=new timeStasis();
        if(!stasis.attachTo(owner))return false;
        activeBuff=stasis;
        Talent.onArtifactUsed(owner);
        CoopParty.active().inputs().interruptPlayer(CoopParty.active().slotOf(owner));
        owner.commitCoopInstantAction();
        owner.next();
        return true;
    }
    public boolean coopStopAllowed(Hero owner){
        // Stopping is always possible for the actual conscious owner, even if a
        // new curse or immunity has appeared since activation.
        return coopOwner(owner)&&owner.paralysed<=0&&activeBuff instanceof timeFreeze&&activeBuff.target==owner;
    }
    public boolean freezeForCoop(Hero owner){
        if(!Actor.isCurrentActor(owner)||owner.sprite!=null||!coopFreezeAllowed(owner))return false;
        // The native artifact proc applies to the activating character's own
        // discovered enemies, never the companion's personal field of view.
        for(Mob mob:Dungeon.level.mobs.toArray(new Mob[0])){
            if(mob.isAlive()&&owner.fieldOfView!=null&&mob.pos>=0&&mob.pos<owner.fieldOfView.length&&owner.fieldOfView[mob.pos])
                artifactProc(owner,mob,visiblyUpgraded(),1);
        }
        Invisibility.dispelForActor(owner);
        timeFreeze freeze=new timeFreeze();
        if(!freeze.attachTo(owner))return false;
        activeBuff=freeze;
        Talent.onArtifactUsed(owner);
        charge--;
        freeze.processTime(0f);
        owner.commitCoopInstantAction();
        owner.next();
        return true;
    }
    public boolean stopForCoop(Hero owner){
        if(!Actor.isCurrentActor(owner)||owner.sprite!=null||!coopStopAllowed(owner))return false;
        owner.commitCoopInstantAction();
        activeBuff.detach();
        return true;
    }

    @Override
    public void activate(Char ch) {
        if(coopPassiveState!=null){
            passiveBuff=passiveBuff();
            if(!passiveBuff.attachTo(ch))throw new IllegalStateException("Cannot restore hourglass passive");
            passiveBuff.restoreFromBundle(coopPassiveState);
            coopPassiveState=null;
        }else super.activate(ch);
        if(activeBuff!=null){
            if(coopActiveState!=null){
                if(activeBuff instanceof timeStasis){
                    if(!((timeStasis)activeBuff).restoreForCoop(ch,coopActiveState))
                        throw new IllegalStateException("Cannot restore hourglass stasis");
                }else if(activeBuff instanceof timeFreeze&&activeBuff.attachTo(ch)){
                    activeBuff.restoreFromBundle(coopActiveState);
                    ((timeFreeze)activeBuff).restored=false;
                }else throw new IllegalStateException("Unsupported restored hourglass effect");
                coopActiveState=null;
            }else activeBuff.attachTo(ch);
        }
    }

	@Override
	public boolean doUnequip(Hero hero, boolean collect, boolean single) {
		if (super.doUnequip(hero, collect, single)){
			if (activeBuff != null){
				activeBuff.detach();
				activeBuff = null;
			}
			return true;
		} else
			return false;
	}

	@Override
	protected ArtifactBuff passiveBuff() {
		return new hourglassRecharge();
	}
	
	@Override
	public void charge(Hero target, float amount) {
        if(CoopParty.active()!=null&&CoopParty.active().ownerOf(this)!=target)return;
		if (charge < chargeCap && !cursed && target.buff(MagicImmune.class) == null){

			partialCharge += 0.25f*amount;

			while (partialCharge >= 1){
				partialCharge--;
				charge++;
			}
			if (charge >= chargeCap){
                if(CoopParty.active()!=null)charge=chargeCap;
				partialCharge = 0;
			}
			updateQuickslot();
		}
	}

	@Override
	public Item upgrade() {
		chargeCap+= 1;

		//for artifact transmutation.
		while (level()+1 > sandBags)
			sandBags ++;

		return super.upgrade();
	}

	@Override
	public String desc() {
		String desc = super.desc();

		if (isEquipped( Dungeon.hero )){
			if (!cursed) {
				if (level() < levelCap )
					desc += "\n\n" + Messages.get(this, "desc_hint");

			} else
				desc += "\n\n" + Messages.get(this, "desc_cursed");
		}
		return desc;
	}


	private static final String SANDBAGS =  "sandbags";
	private static final String BUFF =      "buff";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle(bundle);
		bundle.put( SANDBAGS, sandBags );
        if(CoopParty.active()!=null&&passiveBuff!=null){
            Bundle state=new Bundle();passiveBuff.storeInBundle(state);bundle.put("coop_passive",state);
            if(activeBuff!=null){
                Bundle active=new Bundle();activeBuff.storeInBundle(active);bundle.put("coop_active",active);
            }
        }

		if (activeBuff != null)
			bundle.put( BUFF , activeBuff );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
		sandBags = bundle.getInt( SANDBAGS );
        // The base Artifact clamps to the constructor's cap before the
        // restored level can set the native hourglass capacity.
        chargeCap=5+level();
        charge=Math.max(0,Math.min(chargeCap,bundle.getInt("charge")));
        coopPassiveState=bundle.contains("coop_passive")?bundle.getBundle("coop_passive"):null;
        coopActiveState=bundle.contains("coop_active")?bundle.getBundle("coop_active"):null;

		//these buffs belong to hourglass, need to handle unbundling within the hourglass class.
		if (bundle.contains( BUFF )){
			Bundle buffBundle = bundle.getBundle( BUFF );

			if (buffBundle.contains( timeFreeze.PRESSES ))
				activeBuff = new timeFreeze();
			else
				activeBuff = new timeStasis();

			activeBuff.restoreFromBundle(buffBundle);
		}
	}

	public class hourglassRecharge extends ArtifactBuff {
		@Override
		public boolean act() {

            Hero owner=CoopParty.active()==null?hero:(Hero)target;
			if (charge < chargeCap
					&& !cursed
					&& target.buff(MagicImmune.class) == null
					&& Regeneration.regenOn(owner)) {
				//90 turns to charge at full, 60 turns to charge at 0/10
				float chargeGain = 1 / (90f - (chargeCap - charge)*3f);
				chargeGain *= RingOfEnergy.continuousArtifactChargeMultiplier(target);
				if(owner!=null&&owner.pointsInTalent(Talent.TIME_SAND)==3){
					chargeGain*=1.2f;
				}
				partialCharge += chargeGain;

				while (partialCharge >= 1) {
					partialCharge --;
					charge ++;

					if (charge == chargeCap){
						partialCharge = 0;
					}
				}
			} else if (cursed && Random.Int(10) == 0)
				((Hero) target).spend( TICK );

			updateQuickslot();

			spend( TICK );

			return true;
		}
	}

	public class timeStasis extends ArtifactBuff {
		
		{
			type = buffType.POSITIVE;
			actPriority = BUFF_PRIO-3; //acts after all other buffs, so they are prevented
		}

		@Override
		public boolean attachTo(Char target) {

			if (super.attachTo(target)) {

                boolean cooperative=CoopParty.active()!=null;
                Hero owner=cooperative?(Hero)target:hero;
                if(cooperative)Invisibility.dispelForActor(owner);
                else Invisibility.dispel();

				int usedCharge = Math.min(charge, 2);
                Hunger hunger = Buff.affect(target, Hunger.class);
                int truns = 5;
				if(owner!=null && owner.hasTalent(Talent.TIME_SAND)){
                    truns=10;
				}
				int stasisTurns = BronzeWatch.adjustDuration(target, truns*usedCharge);
                spend(stasisTurns);

				//buffs always act last, so the stasis buff should end a turn early.
				//spend(5*usedCharge);

				//shouldn't punish the player for going into stasis frequently
				if (hunger != null && !hunger.isStarving()) {
					hunger.satisfy(stasisTurns);
				}

				charge -= usedCharge;

				target.invisible++;
				target.paralysed++;
                // The authority commits the activation receipt before yielding.
				if(!cooperative)target.next();

				updateQuickslot();

				if (!cooperative&&Dungeon.hero != null) {
					Dungeon.observe();
				}

				return true;
			} else {
				return false;
			}
		}

        /** Restore the actual scheduler state without spending charges, food or
         * an action a second time. Char's derived counters are not serialized. */
        private boolean restoreForCoop(Char owner,Bundle state){
            if(!super.attachTo(owner))return false;
            restoreFromBundle(state);
            owner.invisible++;
            owner.paralysed++;
            return true;
        }
        public float remainingTurns(){return Math.max(0f,cooldown());}
        @Override public int icon(){return CoopParty.active()!=null?BuffIndicator.TIME:super.icon();}
        @Override public String desc(){
            return CoopParty.active()!=null?Messages.get(this,"desc",Messages.decimalFormat("#.##",remainingTurns())):super.desc();
        }
        @Override public void tintIcon(Image icon){if(CoopParty.active()!=null)icon.hardlight(.45f,.75f,1f);}

		@Override
		public boolean act() {
			detach();
			return true;
		}

		@Override
		public void detach() {
			if (target.invisible > 0) target.invisible--;
			if (target.paralysed > 0) target.paralysed--;
			super.detach();
			activeBuff = null;
			if(CoopParty.active()==null)Dungeon.observe();
		}

		@Override
		public void fx(boolean on) {
			if (on) target.sprite.add( CharSprite.State.PARALYSED );
			else {
				if (target.paralysed == 0) target.sprite.remove( CharSprite.State.PARALYSED );
				if (target.invisible == 0) target.sprite.remove( CharSprite.State.INVISIBLE );
			}
		}
	}

	public class timeFreeze extends ArtifactBuff {
		
		{
			type = buffType.POSITIVE;
		}

		float turnsToCost = 2f;
		boolean restored = false;

		ArrayList<Integer> presses = new ArrayList<>();

		@Override
		public boolean attachTo(Char target) {
			if (super.attachTo(target)){
				if (!restored) {
					turnsToCost = BronzeWatch.adjustDuration(target, turnsPerCharge());
				}
				restored = false;
				return true;
			} else {
				return false;
			}
		}

		private float turnsPerCharge(){
			Hero owner=CoopParty.active()==null?hero:(Hero)target;
            return owner!=null&&owner.pointsInTalent(Talent.TIME_SAND)>=2?3f:2f;
		}

		public void processTime(float time){
			turnsToCost -= time;

			//use 1/1,000 to account for rounding errors
			while (turnsToCost < -0.001f){
				turnsToCost += BronzeWatch.adjustDuration(target, turnsPerCharge());
				charge --;
			}

			updateQuickslot();

			if (charge < 0 || charge == 0 && turnsToCost <= 0){
				charge = 0;
				detach();
			}

		}

		@Override
		public void shortenDuration(int turns) {
			float advance = remainingTurns() - TICK;
			if (advance > 0f) processTime(Math.min(turns, advance));
		}

		public float remainingTurns() {
			float turnsPerCharge = BronzeWatch.adjustDuration(target, turnsPerCharge());
			return Math.max(0, turnsToCost + Math.max(0, charge) * turnsPerCharge);
		}

		public void setDelayedPress(int cell){
			if (!presses.contains(cell))
				presses.add(cell);
		}

		public void triggerPresses(){
			for (int cell : presses){
				Plant p = Dungeon.level.plants.get(cell);
				if (p != null){
					p.trigger();
				}
				Trap t = Dungeon.level.traps.get(cell);
				if (t != null){
					t.trigger();
				}
			}

			presses = new ArrayList<>();
		}

		public void disarmPresses(){
			for (int cell : presses){
				Plant p = Dungeon.level.plants.get(cell);
				if (p != null && !(p instanceof Rotberry)) {
					Dungeon.level.uproot(cell);
				}
				Trap t = Dungeon.level.traps.get(cell);
				if (t != null && t.disarmedByActivation) {
					t.disarm();
				}
			}

			presses = new ArrayList<>();
		}

        /** Room disposal is not a gameplay cancellation: retain the checkpoint
         * and do not activate its deferred traps in the discarded world. */
        public void discardForCoopClose(){
            if(CoopParty.active()==null)throw new IllegalStateException("Not a cooperative room");
            super.detach();
            activeBuff=null;
            presses.clear();
        }

		@Override
		public void detach(){
			updateQuickslot();
			super.detach();
			activeBuff = null;
			triggerPresses();
			target.next();
		}

		@Override
		public void fx(boolean on) {
			if (!(target instanceof Hero)) return;
			Emitter.freezeEmitters = on;
			if (on){
				for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
					if (mob.sprite != null) mob.sprite.add(CharSprite.State.PARALYSED);
				}
			} else {
				for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
					if (mob.paralysed <= 0) mob.sprite.remove(CharSprite.State.PARALYSED);
				}
			}
		}

		@Override
		public int icon() {
			return BuffIndicator.TIME;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(1f, 0.5f, 0);
		}

		@Override
		public float iconFadePercent() {
			return Math.max(0, (2f - turnsToCost) / 2f);
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString((int)(turnsToCost + 0.001f));
		}

		@Override
		public String desc() {
			return Messages.get(this, "desc", Messages.decimalFormat("#.##", Math.max(0, turnsToCost)));
		}

		private static final String PRESSES = "presses";
		private static final String TURNSTOCOST = "turnsToCost";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);

			int[] values = new int[presses.size()];
			for (int i = 0; i < values.length; i ++)
				values[i] = presses.get(i);
			bundle.put( PRESSES , values );

			bundle.put( TURNSTOCOST , turnsToCost);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);

			int[] values = bundle.getIntArray( PRESSES );
			presses.clear();
			for (int value : values)
				presses.add(value);

			turnsToCost = bundle.getFloat( TURNSTOCOST );
			restored = true;
		}
	}

    /** Sand bags are consumable upgrades, not backpack items. A valid physical
     * owner can use one even with a full backpack. Never grant a second artifact. */
    public static TimekeepersHourglass coopSandTarget(Hero owner){
        CoopParty p=CoopParty.active();
        if(p==null||owner==null||!p.contains(owner)||p.incapacitated(owner)||!owner.isAlive()
                ||owner.belongings.lostInventory())return null;
        for(Item i:owner.belongings){
            if(i.getClass()!=TimekeepersHourglass.class||p.ownerOf(i)!=owner)continue;
            TimekeepersHourglass glass=(TimekeepersHourglass)i;
            if(glass.isIdentified()&&!glass.cursed&&glass.level()<glass.levelCap&&glass.quantity()==1
                    &&glass.whaleOwner()==0&&!glass.isExtractionRaidLoot())return glass;
        }
        return null;
    }

	public static class sandBag extends Item {

		{
			image = ItemSpriteSheet.SANDBAG;
		}

		@Override
		public boolean doPickUp(Hero hero, int pos) {
            boolean coop=CoopParty.active()!=null;
            if(coop&&(!Actor.isCurrentActor(hero)||hero.sprite!=null||quantity()!=1))return false;
            TimekeepersHourglass target=coop?coopSandTarget(hero):hero.belongings.getItem(TimekeepersHourglass.class);
            if(coop&&target==null)return false;
			Catalog.setSeen(getClass());
			Statistics.itemTypesDiscovered.add(getClass());
			TimekeepersHourglass hourglass = target;
			if (hourglass != null && !hourglass.cursed) {
				hourglass.upgrade();
				Catalog.countUses(hourglass.getClass(), 2);
				Sample.INSTANCE.play( Assets.Sounds.DEWDROP );
				if (hourglass.level() == hourglass.levelCap)
					GLog.p( Messages.get(this, "maxlevel") );
				else
					GLog.i( Messages.get(this, "levelup") );
				GameScene.pickUp(this, pos);
                if(coop)CoopParty.active().invalidateCoopItem(hourglass);
				hero.spendAndNext(coop?pickupDelay(hero):pickupDelay());
				return true;
			} else {
				GLog.w( Messages.get(this, "no_hourglass") );
				return false;
			}
		}

		@Override
        public int value() {
            return value(quantity);
        }

        public static int value(int quantity) {
            return 30;
        }

		@Override
		public boolean isUpgradable() {
			return false;
		}

		@Override
		public boolean isIdentified() {
			return true;
		}
	}


}
