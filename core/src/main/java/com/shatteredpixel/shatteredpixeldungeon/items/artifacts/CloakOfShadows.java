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
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Preparation;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class CloakOfShadows extends Artifact {

	{
		image = ItemSpriteSheet.ARTIFACT_CLOAK;

		exp = 0;
		levelCap = 10;

		charge = Math.min(level()+3, 10);
		partialCharge = 0;
		chargeCap = Math.min(level()+3, 10);

		defaultAction = AC_STEALTH;

		unique = true;
		bones = false;
	}

	public static final String AC_STEALTH = "STEALTH";

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		if ((isEquipped( hero ) || hero.hasTalent(Talent.LIGHT_CLOAK))
				&& !visiblyCursed()
				&& hero.buff(MagicImmune.class) == null
				&& (charge > 0 || activeBuff != null)) {
			actions.add(AC_STEALTH);
		}
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {

		super.execute(hero, action);

		if (hero.buff(MagicImmune.class) != null) return;

		if (action.equals( AC_STEALTH )) {

			if (activeBuff == null){
				if (!isEquipped(hero) && !hero.hasTalent(Talent.LIGHT_CLOAK)) GLog.i( Messages.get(Artifact.class, "need_to_equip") );
				else if (cursed)       GLog.i( Messages.get(this, "cursed") );
				else if (charge <= 0)  GLog.i( Messages.get(this, "no_charge") );
				else {
					hero.spend( 1f );
					hero.busy();
					Sample.INSTANCE.play(Assets.Sounds.MELD);
					activeBuff = activeBuff();
					activeBuff.attachTo(hero);
					if(hero.pointsInTalent(Talent.INVISIBILITY_SHADOWS)>0 && hero.buffs(Talent.InvShaCooldown.class).isEmpty()){
						ArrayList<Integer> respawnPoints = new ArrayList<>();
						for (int i = 0; i < PathFinder.NEIGHBOURS9.length; i++) {
							int p = hero.pos + PathFinder.NEIGHBOURS9[i];
							if (Actor.findChar( p ) == null && Dungeon.level.passable[p]) {
								respawnPoints.add( p );
							}
						}
						if(respawnPoints.size() > 0){
						int index = Random.index( respawnPoints );
						MirrorImage mob = new MirrorImage();
						mob.duplicate( hero );
						//Monk mob = new Monk();
						GameScene.add( mob );
						Buff.prolong(mob, StoneOfAggression.Aggression.class, StoneOfAggression.Aggression.DURATION);
						ScrollOfTeleportation.appear( mob, respawnPoints.get( index ) );
						Buff.affect(hero,Talent.InvShaCooldown.class,50-hero.pointsInTalent(Talent.INVISIBILITY_SHADOWS)*10);}
					}
					Talent.onArtifactUsed(Dungeon.hero);
					hero.sprite.operate(hero.pos);
				}
			} else {
				activeBuff.detach();
				activeBuff = null;
				if (hero.invisible <= 0 && hero.buff(Preparation.class) != null){
					hero.buff(Preparation.class).detach();
				}
				hero.sprite.operate( hero.pos );
			}

		}
	}

    private transient Bundle coopRechargeState;
    // Detach removes the native item-bound buff from its owner and registry,
    // but does not clear Buff.target. Never save a detached recharge actor.
    private boolean rechargeAttached(){
        return passiveBuff!=null&&passiveBuff.target!=null&&passiveBuff.target.buffs().contains(passiveBuff);
    }
    private transient Bundle coopStealthState;
    private transient Hero coopEquipOwner;

    private boolean physicallyEquipped(Hero owner){
        return owner!=null&&(owner.belongings.artifact==this||owner.belongings.misc==this);
    }
    private boolean holdsBackpackRank(Hero owner){
        return owner!=null&&owner.rawTalentPoints(Talent.LIGHT_CLOAK)>0;
    }
    private boolean ownsBackpackCapability(Hero owner){
        return owner!=null&&owner.belongings.backpack.contains(this)&&holdsBackpackRank(owner);
    }
    private void clearCoopStealth(){
        if(activeBuff!=null){
            Hero owner=activeBuff.target instanceof Hero?(Hero)activeBuff.target:null;
            if(activeBuff.target!=null)activeBuff.detach();else activeBuff=null;
            if(owner!=null&&owner.invisible<=0&&owner.buff(Preparation.class)!=null)
                owner.buff(Preparation.class).detach();
        }
    }
    private void clearCoopActors(){
        clearCoopStealth();
        if(passiveBuff!=null){
            if(passiveBuff.target!=null)passiveBuff.detach();
            passiveBuff=null;
        }
    }

    /** The native talent hooks also run after replacing a talent. */
    public void coopSyncLightCloak(Hero owner){
        if(CoopParty.active()==null||physicallyEquipped(owner)||owner==null||!owner.belongings.backpack.contains(this))return;
        if(ownsBackpackCapability(owner)){
            if(!owner.belongings.lostInventory()||keptThroughLostInventory())activate(owner);
        }else clearCoopActors();
    }

    /** Equipment movement is an atomic same-owner handoff, unlike a floor drop. */
    public void beginCoopSameOwnerEquip(Hero owner){
        CoopParty party=CoopParty.active();
        if(party!=null&&Actor.isCurrentActor(owner)&&party.ownerOf(this)==owner&&ownsBackpackCapability(owner))
            coopEquipOwner=owner;
    }
    public void endCoopSameOwnerEquip(Hero owner){
        if(coopEquipOwner==owner){
            coopEquipOwner=null;
            if(!physicallyEquipped(owner)&&!owner.belongings.backpack.contains(this))clearCoopActors();
        }
    }
    @Override protected boolean retainCoopPassiveOnUnequip(Hero owner,boolean collect){
        return CoopParty.active()!=null&&collect&&ownsBackpackCapability(owner)
                &&passiveBuff!=null&&passiveBuff.target==owner;
    }

    public boolean coopCloakAllowed(Hero owner) {
        CoopParty party=CoopParty.active();
        return party!=null&&owner!=null&&party.contains(owner)&&party.ownerOf(this)==owner
                &&owner.isAlive()&&!party.incapacitated(owner)&&owner.paralysed==0
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(owner)
                &&(isEquipped(owner)||ownsBackpackCapability(owner)&&(activeBuff!=null||owner.hasTalent(Talent.LIGHT_CLOAK)))
                &&passiveBuff!=null&&passiveBuff.target==owner
                &&!owner.belongings.lostInventory()&&isIdentified()&&!cursed
                &&quantity()==1&&whaleOwner()==0&&!isExtractionRaidLoot()
                &&owner.buff(MagicImmune.class)==null&&owner.pointsInTalent(Talent.INVISIBILITY_SHADOWS)==0
                &&(activeBuff!=null?activeBuff.target==owner:charge>0);
    }
    public boolean coopCloaked(){return activeBuff!=null;}
    public int coopCharge(){return charge;}
    public int coopChargeCap(){return chargeCap;}

    /** Native personal artifact buff, no animation callback or global hero substitution. */
    public boolean toggleForCoop(Hero owner){
        if(!Actor.isCurrentActor(owner)||owner.sprite!=null||!coopCloakAllowed(owner))return false;
        if(activeBuff==null){
            ArtifactBuff buff=activeBuff();
            if(!buff.attachTo(owner))return false;
            activeBuff=buff;
            owner.spend(1f);
            Talent.onArtifactUsed(owner);
        }else{
            clearCoopStealth();
            // Native manual cancellation is instantaneous but is still one committed input.
            owner.spendConstant(0f);
        }
        owner.next();
        return true;
    }

	@Override
	public void activate(Char ch){
        if(CoopParty.active()!=null){
            if(rechargeAttached()&&passiveBuff.target==ch)return;
            if(passiveBuff!=null&&!rechargeAttached())passiveBuff=null;
            // Older checkpoints could contain a detached actor on a lost item.
            // Actual live re-equip/recovery must create its new native actor.
            if(Actor.isCurrentActor(ch))coopRechargeState=null;
        }
        if(coopRechargeState!=null){
            if(passiveBuff!=null)throw new IllegalStateException("Duplicate native cloak recharge actor");
            passiveBuff=passiveBuff();
            // Restore only while decoding detached owners, retaining the
            // saved native deadline after ArtifactBuff's attach delay.
            if(Actor.chars().contains(ch))throw new IllegalStateException("Saved recharge cannot attach to a live registered actor");
            if(!passiveBuff.attachTo(ch))throw new IllegalStateException("Cannot restore cloak recharge");
            passiveBuff.restoreFromBundle(coopRechargeState);
            coopRechargeState=null;
        }else super.activate(ch);
		if (activeBuff != null && activeBuff.target == null){
			if(!activeBuff.attachTo(ch)&&coopStealthState!=null)throw new IllegalStateException("Cannot attach restored cloak");
            if(coopStealthState!=null){
                activeBuff.restoreFromBundle(coopStealthState);
                coopStealthState=null;
            }
        }
	}

	@Override
	public boolean doUnequip(Hero hero, boolean collect, boolean single) {
		if (super.doUnequip(hero, collect, single)){
            if(CoopParty.active()!=null){
                if(collect&&ownsBackpackCapability(hero))activate(hero);
                else clearCoopActors();
                return true;
            }
			if (!collect || !hero.hasTalent(Talent.LIGHT_CLOAK)){
				if (activeBuff != null){
					activeBuff.detach();
					activeBuff = null;
				}
			} else {
				activate(hero);
			}

			return true;
		} else
			return false;
	}

	@Override
	public boolean collect( Bag container ) {
		if (super.collect(container)){
			if (container.owner instanceof Hero
					&& passiveBuff == null
					&& (coopRechargeState!=null||(CoopParty.active()==null?((Hero)container.owner).hasTalent(Talent.LIGHT_CLOAK)
                    :ownsBackpackCapability((Hero)container.owner)))){
                Hero owner=(Hero)container.owner;
                // Native Bag decoding precedes attaching the cooperative
                // party. An unselected lost artifact must stay dormant.
                boolean cooperativeInventory=CoopParty.active()!=null
                        ||container.isLoading()&&com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime.isAuthorityRuntime();
                if(!cooperativeInventory||!owner.belongings.lostInventory()||keptThroughLostInventory(owner))
                    activate(owner);
			}
			return true;
		} else{
			return false;
		}
	}

	@Override
	protected void onDetach() {
        if(CoopParty.active()!=null){
            if(coopEquipOwner!=null)return;
            clearCoopActors();return;
        }
		if (passiveBuff != null){
			passiveBuff.detach();
			passiveBuff = null;
		}
		if (activeBuff != null && !isEquipped((Hero) activeBuff.target)){
			activeBuff.detach();
			activeBuff = null;
		}
	}

	@Override
	protected ArtifactBuff passiveBuff() {
		return new cloakRecharge();
	}

	@Override
	protected ArtifactBuff activeBuff( ) {

		return new cloakStealth();
	}
	
	@Override
	public void charge(Hero target, float amount) {
        if(CoopParty.active()!=null&&(target==null||CoopParty.active().ownerOf(this)!=target
                ||!Float.isFinite(amount)||amount<=0||target.belongings.lostInventory()
                ||!isEquipped(target)&&!target.hasTalent(Talent.LIGHT_CLOAK)))return;
		if (cursed || target.buff(MagicImmune.class) != null) return;

		if (charge < chargeCap) {
			if (!isEquipped(target)) amount *= 0.75f*target.pointsInTalent(Talent.LIGHT_CLOAK)/3f;
			partialCharge += 0.25f*amount;
			while (partialCharge >= 1f) {
				charge++;
				partialCharge--;
			}
			if (charge >= chargeCap){
				partialCharge = 0;
				charge = chargeCap;
			}
			updateQuickslot();
		}
	}

	public void directCharge(int amount){
		charge = Math.min(charge+amount, chargeCap);
		updateQuickslot();
	}
	
	@Override
	public Item upgrade() {
		chargeCap = Math.min(chargeCap + 1, 10);
		return super.upgrade();
	}

	private static final String STEALTHED = "stealthed";
	private static final String BUFF = "buff";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle(bundle);
		if (activeBuff != null) bundle.put(BUFF, activeBuff);
        if(CoopParty.active()!=null&&rechargeAttached()){
            if(Actor.findById(passiveBuff.id())!=passiveBuff)
                throw new IllegalStateException("Attached native recharge actor is not registered");
            Bundle recharge=new Bundle();passiveBuff.storeInBundle(recharge);bundle.put("coop_recharge",recharge);
            if(activeBuff!=null){Bundle stealth=new Bundle();activeBuff.storeInBundle(stealth);bundle.put("coop_stealth",stealth);}
        }
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
        if(bundle.contains("coop_recharge"))coopRechargeState=bundle.getBundle("coop_recharge");
        if(bundle.contains("coop_stealth"))coopStealthState=bundle.getBundle("coop_stealth");
        if (bundle.contains(BUFF)){
			activeBuff = new cloakStealth();
			activeBuff.restoreFromBundle(bundle.getBundle(BUFF));
		}
	}

	@Override
    public int value() {
        return value(quantity);
    }

    public static int value(int quantity) {
        return 0;
    }

	public class cloakRecharge extends ArtifactBuff{
		@Override
		public boolean act() {
            Hero owner=CoopParty.active()==null?hero:target instanceof Hero?(Hero)target:null;
            if(CoopParty.active()!=null){
                if(owner==null||!physicallyEquipped(owner)&&!ownsBackpackCapability(owner)){
                    if(passiveBuff==this)clearCoopActors();
                    else detach();
                    return true;
                }
                if(owner.belongings.lostInventory()&&!keptThroughLostInventory()
                        ||!physicallyEquipped(owner)&&!owner.hasTalent(Talent.LIGHT_CLOAK)){
                    spend(TICK);return true;
                }
            }
			if (charge < chargeCap && !cursed && target.buff(MagicImmune.class) == null) {
                if (activeBuff == null && Regeneration.regenOn(owner)) {
					float missing = (chargeCap - charge);
					if (level() > 7) missing += 5*(level() - 7)/3f;
					float turnsToCharge = (45 - missing);
					turnsToCharge /= RingOfEnergy.continuousArtifactChargeMultiplier(target);
					float chargeToGain = (1f / turnsToCharge);
					if(owner.pointsInTalent(Talent.STRENGTH_CLOAK)==3){
						chargeToGain*=1.2f;
					}
					if (!isEquipped(owner)){
						chargeToGain *= 0.75f* owner.pointsInTalent(Talent.LIGHT_CLOAK)/3f;
					}

					partialCharge += chargeToGain;
				}

				while (partialCharge >= 1) {
					charge++;
					partialCharge -= 1;
					if (charge == chargeCap){
						partialCharge = 0;
					}

				}
			} else {
				partialCharge = 0;
			}

			if (cooldown > 0)
				cooldown --;

			updateQuickslot();

			spend( TICK );

			return true;
		}

	}

	public class cloakStealth extends ArtifactBuff{
		
		{
			type = buffType.POSITIVE;
		}

		int turnsToCost = 0;

		@Override
		public int icon() {
			return BuffIndicator.INVISIBLE;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.brightness(0.6f);
		}

		@Override
		public float iconFadePercent() {
			return (4f - turnsToCost) / 4f;
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString(turnsToCost);
		}

		@Override
		public String desc() {
			return Messages.get(this, "desc", turnsToCost);
		}

		@Override
		public boolean attachTo( Char target ) {
			if (super.attachTo( target )) {
				target.invisible++;
				if (target instanceof Hero && ((Hero) target).subClass.is(HeroSubClass.ASSASSIN)){
					Buff.affect(target, Preparation.class);
				}
				if (target instanceof Hero && ((Hero) target).hasTalent(Talent.PROTECTIVE_SHADOWS)){
					Buff.affect(target, Talent.ProtectiveShadowsTracker.class);
				}
				return true;
			} else {
				return false;
			}
		}

		@Override
		public boolean act(){
			Hero owner=CoopParty.active()==null?hero:(Hero)target;
            if(CoopParty.active()!=null&&(!physicallyEquipped(owner)&&!ownsBackpackCapability(owner)
                    ||owner.belongings.lostInventory()&&!keptThroughLostInventory())){
                if(activeBuff==this)clearCoopStealth();else detach();
                return true;
            }
			turnsToCost--;
			
			if (turnsToCost <= 0){
				charge--;
				if (charge < 0) {
					charge = 0;
					detach();
					GLog.w(Messages.get(this, "no_charge"));
					((Hero) target).interrupt();
				} else {
					//target hero level is 1 + 2*cloak level
					int lvlDiffFromTarget = ((Hero) target).lvl - (1+level()*2);
					//plus an extra one for each level after 6
					if (level() >= 7){
						lvlDiffFromTarget -= level()-6;
					}
					if (lvlDiffFromTarget >= 0){
						exp += Math.round(10f * Math.pow(1.1f, lvlDiffFromTarget));
					} else {
						exp += Math.round(10f * Math.pow(0.75f, -lvlDiffFromTarget));
					}
					
					if (exp >= (level() + 1) * 50 && level() < levelCap) {
						upgrade();
						Catalog.countUse(CloakOfShadows.class);
						exp -= level() * 50;
						GLog.p(Messages.get(this, "levelup"));
						
					}
					turnsToCost = 4;
					if(owner.hasTalent(Talent.STRENGTH_CLOAK)){
						turnsToCost+=0.5f+0.5f*owner.pointsInTalent(Talent.STRENGTH_CLOAK);
					}
				}
				updateQuickslot();
			}

			spend( TICK );

			return true;
		}

		public void dispel(){
			if (turnsToCost <= 0 && charge > 0){
				charge--;
			}
			updateQuickslot();
			detach();
		}

		@Override
		public void fx(boolean on) {
			if (on) target.sprite.add( CharSprite.State.INVISIBLE );
			else if (target.invisible == 0) target.sprite.remove( CharSprite.State.INVISIBLE );
		}

		@Override
		public void detach() {
			activeBuff = null;
			if (target.invisible > 0)   target.invisible--;
			Hero owner=CoopParty.active()==null?hero:(Hero)target;
			if(target==owner && owner.hasTalent(Talent.PHANTOM_STEP)){
                if(owner.buff(Haste.class)!=null) Buff.affect(owner, Haste.class,Math.min(1+2*owner.pointsInTalent(Talent.PHANTOM_STEP),(1+2*owner.pointsInTalent(Talent.PHANTOM_STEP))*2-owner.buff(Haste.class).getturns()));
				else Buff.affect(owner, Haste.class,1+2*owner.pointsInTalent(Talent.PHANTOM_STEP));
				Buff.affect(owner,Talent.PhantomStep.class,owner.pointsInTalent(Talent.PHANTOM_STEP));
			}
			updateQuickslot();
			super.detach();
		}
		
		private static final String TURNSTOCOST = "turnsToCost";
		private static final String BARRIER_INC = "barrier_inc";
		
		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			
			bundle.put( TURNSTOCOST , turnsToCost);
		}
		
		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			
			turnsToCost = bundle.getInt( TURNSTOCOST );
		}
	}
}
