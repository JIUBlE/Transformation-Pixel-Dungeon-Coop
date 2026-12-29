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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.tier6.TwoHandedGreatsword;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RevealedArea;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.NaturesPower;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfSharpshooting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Blindweed;
import com.shatteredpixel.shatteredpixeldungeon.plants.Firebloom;
import com.shatteredpixel.shatteredpixeldungeon.plants.Icecap;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sorrowmoss;
import com.shatteredpixel.shatteredpixeldungeon.plants.Stormvine;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public class SpiritBow extends Weapon {
	
	public static final String AC_SHOOT		= "SHOOT";
	
	{
		image = ItemSpriteSheet.SPIRIT_BOW;
		
		defaultAction = AC_SHOOT;
		usesTargeting = true;
		
		unique = true;
		bones = false;
	}
	
	public boolean sniperSpecial = false;
	public float sniperSpecialBonusDamage = 0f;
	
	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.remove(AC_EQUIP);
		actions.add(AC_SHOOT);
		return actions;
	}
	
	@Override
	public void execute(Hero hero, String action) {
		
		super.execute(hero, action);
		
		if (action.equals(AC_SHOOT)) {
			
			curUser = hero;
			curItem = this;
			GameScene.selectCell( shooter );
			
		}
	}


	private static final Class<? extends Plant>[] HARMFUL_PLANTS = plantClasses(
			Blindweed.class,
			Firebloom.class,
			Icecap.class,
			Sorrowmoss.class,
			Stormvine.class);

	@SafeVarargs
	private static Class<? extends Plant>[] plantClasses(Class<? extends Plant>... classes) {
		return classes;
	}

	public static Class<? extends Plant>[] harmfulPlantPool() {
		return HARMFUL_PLANTS.clone();
	}

	public static Class<? extends Plant> harmfulPlantClass(int index) {
		if (index < 0 || index >= HARMFUL_PLANTS.length) {
			throw new IllegalArgumentException("harmful plant index out of bounds: " + index);
		}
		return HARMFUL_PLANTS[index];
	}

	public static void activateHarmfulPlant(Char defender, int index) {
		Plant plant = Reflection.newInstance(harmfulPlantClass(index));
		plant.pos = defender.pos;
		plant.activate(defender.isAlive() ? defender : null);
	}

    private transient boolean coopNatureProc;

	@Override
	public int proc(Char attacker, Char defender, int damage) {

		if (attacker.buff(NaturesPower.naturesPowerTracker.class) != null && !sniperSpecial){

            // The solo VFX actor is intentionally not a network or save actor.
            // Remember the actual native attack-proc hook and run the effect
            // after synchronous damage/weapon effects in the authority shot.
            if(CoopParty.active()!=null){
                if(attacker instanceof Hero&&Actor.isCurrentActor(attacker)&&effectOwner()==attacker)
                    coopNatureProc=true;
                return super.proc(attacker,defender,damage);
            }

			Actor.add(new Actor() {
				{
					actPriority = VFX_PRIO;
				}

				@Override
				protected boolean act() {

					if (Random.Int(12) < ((Hero)attacker).pointsInTalent(Talent.NATURES_WRATH)){
						activateHarmfulPlant(defender, Random.Int(HARMFUL_PLANTS.length));
					}

					if (!defender.isAlive()){
						NaturesPower.naturesPowerTracker tracker = attacker.buff(NaturesPower.naturesPowerTracker.class);
						if (tracker != null){
							tracker.extend(((Hero) attacker).pointsInTalent(Talent.WILD_MOMENTUM));
						}
					}

					Actor.remove(this);
					return true;
				}
			});

		}

		return super.proc(attacker, defender, damage);
	}

	@Override
	public String info() {
		String info = super.info();
		
		info += "\n\n" + Messages.get( SpiritBow.class, "stats",
				Math.round(augment.damageFactor(min())),
				Math.round(augment.damageFactor(max())),
				STRReq());
		
		Hero infoOwner=effectOwner();
        if (infoOwner!=null && STRReq() > infoOwner.STR()) {
			info += " " + Messages.get(Weapon.class, "too_heavy");
		} else if (infoOwner!=null && infoOwner.STR() > STRReq()){
			info += " " + Messages.get(Weapon.class, "excess_str", infoOwner.STR() - STRReq());
		}
		info += RingOfForce.weaponBonusInfo(this);
		
		switch (augment) {
			case SPEED:
				info += "\n\n" + Messages.get(Weapon.class, "faster");
				break;
			case DAMAGE:
				info += "\n\n" + Messages.get(Weapon.class, "stronger");
				break;
			case NONE:
		}

		if (enchantment != null && (cursedKnown || !enchantment.curse())){
			info += "\n\n" + Messages.capitalize(Messages.get(Weapon.class, "enchanted", enchantment.name()));
			if (enchantHardened) info += " " + Messages.get(Weapon.class, "enchant_hardened");
			info += " " + enchantment.desc(this);
		} else if (enchantHardened){
			info += "\n\n" + Messages.get(Weapon.class, "hardened_no_enchant");
		}
		
		if (cursed && infoOwner!=null && isEquipped(infoOwner)) {
			info += "\n\n" + Messages.get(Weapon.class, "cursed_worn");
		} else if (cursedKnown && cursed) {
			info += "\n\n" + Messages.get(Weapon.class, "cursed");
		} else if (!isIdentified() && cursedKnown){
			info += "\n\n" + Messages.get(Weapon.class, "not_cursed");
		}
		
		info += "\n\n" + Messages.get(MissileWeapon.class, "distance");
		
		return info;
	}
	
	@Override
	public int STRReq(int lvl) {
		return STRReq(1, lvl); //tier 1
	}
	
	@Override
	public int min(int lvl) {
		Hero owner=effectOwner();int heroLevel=owner==null?1:owner.lvl;
        int dmg = 1 + (isCrystalExhausted() ? 0 : heroLevel/5)
				+ (owner==null?0:RingOfSharpshooting.levelDamageBonus(owner))
				+ (!isCrystalExhausted() && curseInfusionBonus ? 1 + heroLevel/30 : 0);
		return Math.max(0, dmg);
	}
	
	@Override
	public int max(int lvl) {
		Hero owner=effectOwner();int heroLevel=owner==null?1:owner.lvl;
        int dmg = 6 + (isCrystalExhausted() ? 0 : (int)(heroLevel/2.5f))
				+ 2*(owner==null?0:RingOfSharpshooting.levelDamageBonus(owner))
				+ (!isCrystalExhausted() && curseInfusionBonus ? 2 + heroLevel/15 : 0);
		return Math.max(0, dmg);
	}

	@Override
	public int targetingPos(Hero user, int dst) {
		return knockArrow().targetingPos(user, dst);
	}
	
	private int targetPos;
	
	@Override
	public int damageRoll(Char owner) {
		int damage = augment.damageFactor(super.damageRoll(owner));
		
		if (owner instanceof Hero) {
			int exStr = ((Hero)owner).STR() - STRReq();
			if (exStr > 0) {
				damage += Hero.heroDamageIntRange( 0, exStr );
			}
			if(((Hero)owner).hasTalent(Talent.STRENGTH_GREATEST)){
				damage += Hero.heroDamageIntRange( 0, ((Hero)owner).pointsInTalent(Talent.STRENGTH_GREATEST) );
			}
		}

		if (sniperSpecial){
			damage = Math.round(damage * (1f + sniperSpecialBonusDamage));

			switch (augment){
				case NONE:
					damage = Math.round(damage * 0.667f);
					break;
				case SPEED:
					damage = Math.round(damage * 0.5f);
					break;
				case DAMAGE:
					//as distance increases so does damage, capping at 3x:
					//1.20x|1.35x|1.52x|1.71x|1.92x|2.16x|2.43x|2.74x|3.00x
					int distance = Dungeon.level.distance(owner.pos, targetPos) - 1;
					float multiplier = Math.min(3f, 1.2f * (float)Math.pow(1.125f, distance));
					damage = Math.round(damage * multiplier);
					break;
			}
		}
		
		return damage;
	}
	
	@Override
	protected float baseDelay(Char owner) {
		if (sniperSpecial){
			switch (augment){
				case NONE: default:
					return 0f;
				case SPEED:
					return 1f;
				case DAMAGE:
					return 2f;
			}
		} else{
			return super.baseDelay(owner);
		}
	}

	@Override
	protected float speedMultiplier(Char owner) {
		float speed = super.speedMultiplier(owner);
		if (owner.buff(NaturesPower.naturesPowerTracker.class) != null){
			// +33% speed to +50% speed, depending on talent points
			speed += ((8 + ((Hero)owner).pointsInTalent(Talent.GROWING_POWER)) / 24f);
		}
		return speed;
	}

	@Override
	public int level() {
		Hero owner=effectOwner();
        int level=owner==null?0:owner.lvl/5;
		if (curseInfusionBonus) level += 1 + level/6;
		return level;
	}

	@Override
	public int buffedLvl() {
		//level isn't affected by buffs/debuffs
		return effectiveWeaponLevel(level());
	}
	
	@Override
	public boolean isUpgradable() {
		return false;
	}
	
    /** Physical native bow, no unequipping, no consumed arrow, no graphics callbacks. */
    public boolean coopAimAllowed(Hero owner) {
        CoopParty party=CoopParty.active();
        return party!=null && owner!=null && party.contains(owner) && party.ownerOf(this)==owner
                && owner.belongings.contains(this) && !owner.belongings.lostInventory()
                && quantity()==1 && !sniperSpecial
                &&(owner.buff(NaturesPower.naturesPowerTracker.class)==null
                    ||owner.heroClass==com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.HUNTRESS
                    &&owner.armorAbility instanceof NaturesPower)
                // Repeat volleys, phantom follow-ups and their special UI require separate authority adapters.
                && owner.pointsInTalent(Talent.QIANFA_THROWING)==0 && owner.pointsInTalent(Talent.PHANTOM_SHOOTER)==0
                && owner.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TwinDemonEyes.class)==null
                && com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Throw.coopProjectileAllowed(owner);
    }

    public boolean coopCanShoot(Hero owner,int cell){
        if(!coopAimAllowed(owner)||WarCommander.protects(owner)||!owner.isAlive()
                ||!Dungeon.level.insideMap(cell)||cell==owner.pos||owner.fieldOfView==null||!owner.fieldOfView[cell])return false;
        Char victim=Actor.findChar(cell);
        if(victim!=null && (!(victim instanceof Mob)&&!CoopParty.active().friendlyTarget(owner,victim)||!CoopParty.attackTarget(owner,victim)||!victim.isAlive()
                ||victim.invisible!=0||victim.rejectsAttackDelivery(owner)
                ||WarCommander.protects(victim)||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark.hasUnportedMark(victim)))return false;
        // The native projectile's collision or explicitly supported penetration decides reach.
        SpiritArrow arrow=knockArrow();
        return arrow.throwPos(owner,cell)==cell;
    }

    public boolean shootForCoop(Hero owner,int cell){
        if(!Actor.isCurrentActor(owner)||owner.sprite!=null||!coopCanShoot(owner,cell))return false;
        SpiritArrow arrow=knockArrow();
        targetPos=cell;
        Char enemy=Actor.findChar(cell);
        owner.beginRangedAction();
        if(enemy==null&&owner.hasTalent(Talent.SEER_SHOT)&&owner.buff(Talent.SeerShotCooldown.class)==null){
            RevealedArea area=Buff.affect(owner,RevealedArea.class,5*owner.pointsInTalent(Talent.SEER_SHOT));
            area.depth=Dungeon.depth;area.branch=Dungeon.branch;area.pos=cell;
            Buff.affect(owner,Talent.SeerShotCooldown.class,20f);
        }
        float delay=arrow.castDelay(owner,cell)+TwoHandedGreatsword.extraActionDelay(owner);
        // Capture trajectory prior to impact; authority, never a client, sets the geometry.
        Ballistica shot=new Ballistica(owner.pos,cell,Ballistica.WONT_STOP);
        int dist=Math.min(256,shot.path.indexOf(cell));int[] edges=new int[Math.max(0,dist)*2];
        for(int i=0;i<dist;i++){edges[2*i]=shot.path.get(i);edges[2*i+1]=shot.path.get(i+1);}
        if(enemy==null){
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Throw.coopEmptyImpact(owner,cell);
            owner.spend(delay);
            Talent.onRangedAttackLanded(owner,cell,arrow);
        }else{
            Crystal.AttackWear wear=Crystal.prepareAttack(this,owner);
            boolean hit,natureProc;
            coopNatureProc=false;
            try{
                hit=owner.shoot(enemy,arrow);
                natureProc=coopNatureProc;
            }finally{coopNatureProc=false;}
            if(hit&&wear!=null)wear.consume(owner);
            if(natureProc)resolveNatureForCoop(owner,enemy);
            if(owner.buff(Talent.LethalMomentumTracker.class)!=null){
                owner.buff(Talent.LethalMomentumTracker.class).detach();
                delay=0;
            }
            owner.spend(delay);
        }
        CoopParty.active().recordWandTrace(owner,edges,0xFFC7EFA6);
        owner.next();
        return true;
    }

    /** Resolve the original post-impact VFX actor synchronously on authority.
     * Keep the same RNG draw, native plant pool, dead-target cell and extension order. */
    private void resolveNatureForCoop(Hero owner,Char defender){
        CoopParty party=CoopParty.active();
        if(party==null||owner==null||defender==null)return;
        if(Random.Int(12)<owner.pointsInTalent(Talent.NATURES_WRATH)){
            Plant plant=Reflection.newInstance(harmfulPlantClass(Random.Int(HARMFUL_PLANTS.length)));
            plant.pos=defender.pos;
            plant.activateFromNaturesPower(defender.isAlive()?defender:null,owner);
        }
        // A downed teammate is not a slain enemy and must not be a source
        // of renewable WILD_MOMENTUM extensions.
        if(defender instanceof Mob&&!defender.isAlive()&&defender.alignment!=Char.Alignment.ALLY){
            NaturesPower.naturesPowerTracker tracker=owner.buff(NaturesPower.naturesPowerTracker.class);
            if(tracker!=null)tracker.extend(owner.pointsInTalent(Talent.WILD_MOMENTUM));
        }
    }

	public SpiritArrow knockArrow(){
		return new SpiritArrow();
	}
	
	public class SpiritArrow extends MissileWeapon implements MissileWeapon.QianfaRepeatProjectile {

		public SpiritBow sourceBow() {
			return SpiritBow.this;
		}
        @Override protected Hero effectOwner(){return CoopParty.active()==null?super.effectOwner():SpiritBow.this.effectOwner();}
		
		{
			image = ItemSpriteSheet.SPIRIT_ARROW;

			hitSound = Assets.Sounds.HIT_ARROW;

			setID = 0;
		}

		@Override
		public int defaultQuantity() {
			return 1;
		}

		public boolean isIdentified() {
			return true;
		}

		@Override
		protected MissileWeapon createPhantomProjectile() {
			return markAsPhantom(SpiritBow.this.knockArrow());
		}
		@Override
		public int min(int lvl) {
			if(CoopParty.active()!=null)return SpiritBow.this.min(lvl);
            int dmg = 1 + (SpiritBow.this.isCrystalExhausted() ? 0 : Dungeon.hero.lvl/5)
					+ RingOfSharpshooting.levelDamageBonus(Dungeon.hero)
					+ (!SpiritBow.this.isCrystalExhausted() && curseInfusionBonus ? 1 + Dungeon.hero.lvl/30 : 0);
			return Math.max(0, dmg);
		}

		@Override
		public int max(int lvl) {
			if(CoopParty.active()!=null)return SpiritBow.this.max(lvl);
            int dmg = 6 + (SpiritBow.this.isCrystalExhausted() ? 0 : (int)(Dungeon.hero.lvl/2.5f))
					+ 2*RingOfSharpshooting.levelDamageBonus(Dungeon.hero)
					+ (!SpiritBow.this.isCrystalExhausted() && curseInfusionBonus ? 2 + Dungeon.hero.lvl/15 : 0);
			return Math.max(0, dmg);
		}

		@Override
		public Emitter emitter() {
			if (Dungeon.hero.buff(NaturesPower.naturesPowerTracker.class) != null && !sniperSpecial){
				Emitter e = new Emitter();
				e.pos(5, 5);
				e.fillTarget = false;
				e.pour(LeafParticle.GENERAL, 0.01f);
				return e;
			} else {
				return super.emitter();
			}
		}

		@Override
		public int damageRoll(Char owner) {
			return SpiritBow.this.damageRoll(owner);
		}
		
		@Override
		public boolean hasEnchant(Class<? extends Enchantment> type, Char owner) {
			return SpiritBow.this.hasEnchant(type, owner);
		}

        public Enchantment getEnchant(){
            return SpiritBow.this.getEnchant();
        }

		
		@Override
		public int proc(Char attacker, Char defender, int damage) {

			return SpiritBow.this.proc(attacker, defender, damage);
		}
		
		@Override
		public float delayFactor(Char user) {
			return SpiritBow.this.delayFactor(user);
		}
		
		@Override
		public float accuracyFactor(Char owner, Char target) {
			if (sniperSpecial && SpiritBow.this.augment == Augment.DAMAGE){
				return Float.POSITIVE_INFINITY;
			} else {
				return super.accuracyFactor(owner, target);
			}
		}
		
		@Override
		public int STRReq(int lvl) {
			return SpiritBow.this.STRReq(lvl);
		}

		@Override
		public int STRReq() {
			return SpiritBow.this.STRReq();
		}

		@Override
		protected void onThrow( int cell ) {
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal.AttackWear crystalWear = prepareCrystalSourceUse();
			Char enemy = Actor.findChar( cell );
			if (enemy == null || enemy == curUser) {
				parent = null;
				Talent.onRangedAttackLanded(curUser, cell, this);
				Splash.at( cell, 0xCC99FFFF, 1 );
			} else {
				if (!curUser.shoot( enemy, this )) {
					Splash.at(cell, 0xCC99FFFF, 1);
				} else {
					consumeCrystalSource(crystalWear);
					onSuccessfulThrow(enemy);
				}
				if (!phantomProjectile && sniperSpecial && SpiritBow.this.augment != Augment.SPEED) sniperSpecial = false;
			}
		}

		@Override
		public void throwSound() {
			Sample.INSTANCE.play( Assets.Sounds.ATK_SPIRITBOW, 1, Random.Float(0.87f, 1.15f) );
		}

		int flurryCount = -1;
		Actor flurryActor = null;

		@Override
		public void cast(final Hero user, final int dst) {
			final int cell = throwPos( user, dst );
			SpiritBow.this.targetPos = cell;
			if (sniperSpecial && SpiritBow.this.augment == Augment.SPEED){
				if (flurryCount == -1) flurryCount = 3;
				
				final Char enemy = Actor.findChar( cell );
				
				if (enemy == null){
					if (user.buff(Talent.LethalMomentumTracker.class) != null){
						user.buff(Talent.LethalMomentumTracker.class).detach();
						user.next();
					} else {
						user.spendAndNext(castDelay(user, cell));
					}
					sniperSpecial = false;
					flurryCount = -1;

					if (flurryActor != null){
						flurryActor.next();
						flurryActor = null;
					}
					return;
				}

				QuickSlotButton.target(enemy);
				
				user.beginRangedAction();
				
				throwSound();

				user.sprite.zap(cell);
				((MissileSprite) user.sprite.parent.recycle(MissileSprite.class)).
						reset(user.sprite,
								cell,
								this,
								new Callback() {
									@Override
									public void call() {
										if (enemy.isAlive()) {
											curUser = user;
											onThrow(cell);
										}

										flurryCount--;
										if (flurryCount > 0){
											Actor.add(new Actor() {

												{
													actPriority = VFX_PRIO-1;
												}

												@Override
												protected boolean act() {
													flurryActor = this;
													int target = QuickSlotButton.autoAim(enemy, SpiritArrow.this);
													if (target == -1) target = cell;
													cast(user, target);
													Actor.remove(this);
													return false;
												}
											});
											curUser.next();
										} else {
											if (user.buff(Talent.LethalMomentumTracker.class) != null){
												user.buff(Talent.LethalMomentumTracker.class).detach();
												user.next();
											} else {
												user.spendAndNext(castDelay(user, cell));
											}
											sniperSpecial = false;
											flurryCount = -1;
										}

										if (flurryActor != null){
											flurryActor.next();
											flurryActor = null;
										}
									}
								});
				
			} else {

				if (user.hasTalent(Talent.SEER_SHOT)
						&& user.buff(Talent.SeerShotCooldown.class) == null){
					int shotPos = throwPos(user, dst);
					if (Actor.findChar(shotPos) == null) {
						RevealedArea a = Buff.affect(user, RevealedArea.class, 5 * user.pointsInTalent(Talent.SEER_SHOT));
						a.depth = Dungeon.depth;
						a.branch = Dungeon.branch;
						a.pos = shotPos;
						Buff.affect(user, Talent.SeerShotCooldown.class, 20f);
					}
				}

				super.cast(user, dst);
			}
		}
	}
	
	private CellSelector.Listener shooter = new CellSelector.Listener() {
		@Override
		public void onSelect( Integer target ) {
			if (target != null) {
				knockArrow().cast(curUser, target);
			}
		}
		@Override
		public String prompt() {
			return Messages.get(SpiritBow.class, "prompt");
		}
	};
}
