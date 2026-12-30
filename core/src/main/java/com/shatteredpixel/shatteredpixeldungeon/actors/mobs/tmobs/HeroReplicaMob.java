package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeceptiveHeroTarget;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingBonusProvider;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfAccuracy;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEvasion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfSharpshooting;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfTenacity;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MirrorSprite;
import com.watabou.utils.Random;
import com.watabou.utils.Bundle;

/** Shared combat implementation for hostile creatures which copy hero equipment. */
public abstract class HeroReplicaMob extends Mob implements DeceptiveHeroTarget, RingBonusProvider {

	protected final HeroEquipmentReplica replica = new HeroEquipmentReplica();

	private static final String OBSERVED_HERO = "coop_observed_hero";
	private int observedHeroId;
	// Visible avatar only. Never claim summon ownership or serialize private equipment
	// through the journal; this cache changes only when the actual native actor sees a hero.
	private HeroClass replicaAppearanceClass;
	private int replicaAppearanceTier=-1;
	private static final String APPEARANCE_CLASS = "coop_replica_appearance_class";
	private static final String APPEARANCE_TIER = "coop_replica_appearance_tier";

	public HeroClass coopAppearanceClass(){return replicaAppearanceClass;}
	public int coopAppearanceTier(){return replicaAppearanceTier;}
	private void observeAppearance(Hero source){
		replicaAppearanceClass=source==null?null:source.heroClass;
		replicaAppearanceTier=source==null?-1:source.tier();
	}
	private transient boolean replicaPrepared;
	private static final String REPLICA_SNAPSHOT = "coop_replica_snapshot";
	private transient Bundle pendingReplicaSnapshot;
	// The physical item pointer is only an identity comparison, never the
	// actual proc target. Preserve virtual proc history on the same item.
	private transient Weapon virtualSourceWeapon;
	private transient Weapon.Enchantment virtualSourceEnchant;
	private transient int virtualSourceOwnerId;

	protected abstract HeroEquipmentReplica.Scope replicaScope();

	/** Actual last observed active target, never a summon ownership claim. */
	public Hero observedHero() {
		CoopParty party = CoopParty.active();
		if (party == null || observedHeroId <= 0) return null;
		Actor actor = Actor.findById(observedHeroId);
		if (!(actor instanceof Hero) || !party.contains((Hero) actor)
				|| party.incapacitated((Hero) actor) || !((Hero) actor).isAlive()
				|| WarCommander.protects((Hero) actor)) return null;
		return (Hero) actor;
	}

	private boolean visibleHero(Hero hero) {
		return hero != null && hero.isAlive() && canSeeTarget(hero) && Actor.isHostile(this, hero);
	}

	/** One original observed target, selected only from public geometry. */
	protected Hero visibleReplicaHero() {
		CoopParty party = CoopParty.active();
		if (party == null || Dungeon.level == null) return null;
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length())
			fieldOfView = new boolean[Dungeon.level.length()];
		Dungeon.level.updateFieldOfView(this, fieldOfView);
		if (enemy() instanceof Hero && visibleHero((Hero) enemy())) return (Hero) enemy();
		Hero best = null;
		for (Hero candidate : party.heroes()) if (visibleHero(candidate)) {
			if (best == null || Dungeon.level.distance(pos,candidate.pos) < Dungeon.level.distance(pos,best.pos)
					|| Dungeon.level.distance(pos,candidate.pos) == Dungeon.level.distance(pos,best.pos)
					&& candidate.id() < best.id()) best = candidate;
		}
		return best;
	}

	protected HeroEquipmentReplica.EquipmentSource equipmentSource() {
		return CoopParty.active() == null ? HeroEquipmentReplica.dungeonHeroSource()
				: HeroEquipmentReplica.observedHeroSource(observedHero(), this, null);
	}

	/** Exact already-bound nonphysical weapon on the current native actor.
	 * Neither the observed hero nor that hero's item can be a proc owner. */
	public boolean coopVirtualWeapon(Weapon weapon) {
		return CoopParty.active()!=null && Actor.isCurrentActor(this)
				&& isAlive() && replicaPrepared && weapon!=null && replica.weapon()==weapon;
	}

	private Bundle snapshotWithSource() {
		Bundle snapshot=replica.checkpoint();
		if (!(replica.weapon() instanceof Weapon)
				|| !((Weapon)replica.weapon()).snapshotEffectState().hasExplosiveFuse()
				|| virtualSourceWeapon==null || virtualSourceEnchant==null
				|| virtualSourceWeapon.enchantment!=virtualSourceEnchant || virtualSourceOwnerId<=0)
			return snapshot;
		Actor owner=Actor.findById(virtualSourceOwnerId);
		CoopParty party=CoopParty.active();
		if (!(owner instanceof Hero) || !party.contains((Hero)owner)) return snapshot;
		int index=0;
		for (Item item:((Hero)owner).belongings) {
			if (item==virtualSourceWeapon) {
				snapshot.put("source_owner", virtualSourceOwnerId);
				snapshot.put("source_index", index);
				snapshot.put("source_type", item.getClass().getName());
				snapshot.put("source_enchant", virtualSourceEnchant.getClass().getName());
				break;
			}
			index++;
		}
		return snapshot;
	}

	private void resolveSourceReference(Bundle snapshot) {
		virtualSourceWeapon=null;virtualSourceEnchant=null;virtualSourceOwnerId=0;
		int id=snapshot.getInt("source_owner");
		Actor actor=id<=0?null:Actor.findById(id);
		CoopParty party=CoopParty.active();
		if (!(actor instanceof Hero) || !party.contains((Hero)actor)) return;
		int index=0;
		for (Item item:((Hero)actor).belongings) {
			if (index++!=snapshot.getInt("source_index")) continue;
			if (item instanceof Weapon && item.getClass().getName().equals(snapshot.getString("source_type"))
					&& ((Weapon)item).enchantment!=null
					&& ((Weapon)item).enchantment.getClass().getName().equals(snapshot.getString("source_enchant"))) {
				virtualSourceWeapon=(Weapon)item;
				virtualSourceEnchant=virtualSourceWeapon.enchantment;
				virtualSourceOwnerId=id;
			}
			break;
		}
	}

	private void refreshNativeReplica() {
		replicaPrepared = true;
		pendingReplicaSnapshot = null;
		if (CoopParty.active() == null) {
			replica.refresh(equipmentSource(), replicaScope());
		} else {
			// Creating an isolated execution view is not a gameplay random
			// action: preserve the original native RNG stream.
			Hero source=observedHero();
			KindOfWeapon physical=source==null?null:source.belongings.attackingWeapon();
			Weapon.EffectState previous=null;
			if (physical instanceof Weapon && source.id()==virtualSourceOwnerId
					&& physical==virtualSourceWeapon
					&& ((Weapon)physical).enchantment==virtualSourceEnchant
					&& replica.weapon() instanceof Weapon) {
				Weapon.EffectState effect=((Weapon)replica.weapon()).snapshotEffectState();
				if (effect.hasExplosiveFuse()) previous=effect;
			}
			long rng = Random.coopBaseState();
			try { replica.refresh(HeroEquipmentReplica.observedHeroSource(source, this, previous), replicaScope()); }
			finally { Random.restoreCoopBase(rng); }
			virtualSourceWeapon=physical instanceof Weapon?(Weapon)physical:null;
			virtualSourceEnchant=virtualSourceWeapon==null?null:virtualSourceWeapon.enchantment;
			virtualSourceOwnerId=source==null?0:source.id();
		}
	}

	private void ensureReplica() {
		if (!replicaPrepared && CoopParty.active() != null) {
			if (pendingReplicaSnapshot == null) refreshNativeReplica();
			else {
				long rng = Random.coopBaseState();
				try {
					replica.restoreCheckpoint(pendingReplicaSnapshot, this, replicaScope());
					resolveSourceReference(pendingReplicaSnapshot);
					replicaPrepared = true;
					pendingReplicaSnapshot = null;
				} finally { Random.restoreCoopBase(rng); }
			}
		}
	}

	protected void refreshReplica() {
		if (CoopParty.active() != null) {
			if (pendingReplicaSnapshot!=null) ensureReplica();
			Hero source = visibleReplicaHero();
			if (source != null) {
				observedHeroId = source.id();
				observeAppearance(source);
			} else if (observedHero() == null) {
				observedHeroId = 0;
				observeAppearance(null);
			}
		}
		refreshNativeReplica();
		if (sprite instanceof MirrorSprite) {
			((MirrorSprite) sprite).updateArmor();
		}
	}

	@Override
	protected boolean act() {
		refreshReplica();
		return performReplicaBaseAct();
	}

	protected boolean performReplicaBaseAct() {
		return super.act();
	}

	@Override
	protected boolean doAttack(Char target) {
		if (CoopParty.active() != null && target instanceof Hero && visibleHero((Hero) target)) {
			observeAppearance((Hero)target);
			if(target.id()!=observedHeroId){
				observedHeroId = target.id();
				refreshNativeReplica();
			}
		}
		return super.doAttack(target);
	}

	@Override public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (observedHeroId > 0) bundle.put(OBSERVED_HERO, observedHeroId);
		if (replicaAppearanceClass!=null){
			bundle.put(APPEARANCE_CLASS,replicaAppearanceClass);
			bundle.put(APPEARANCE_TIER,replicaAppearanceTier);
		}
		if (pendingReplicaSnapshot != null) bundle.put(REPLICA_SNAPSHOT, pendingReplicaSnapshot);
		else if (replicaPrepared && CoopParty.active() != null)
			bundle.put(REPLICA_SNAPSHOT, snapshotWithSource());
	}

	@Override public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		observedHeroId = Math.max(0, bundle.getInt(OBSERVED_HERO));
		observeAppearance(null);
		if(observedHeroId>0&&bundle.contains(APPEARANCE_CLASS)&&bundle.contains(APPEARANCE_TIER)){
			int restoredTier=bundle.getInt(APPEARANCE_TIER);
			if(restoredTier>=0&&restoredTier<=6){
				replicaAppearanceClass=bundle.getEnum(APPEARANCE_CLASS,HeroClass.class);
				replicaAppearanceTier=replicaAppearanceClass==null?-1:restoredTier;
			}
		}
		replicaPrepared = false;
		pendingReplicaSnapshot = bundle.contains(REPLICA_SNAPSHOT) ? bundle.getBundle(REPLICA_SNAPSHOT) : null;
	}

	@Override
	public int damageRoll() {
		ensureReplica();
		KindOfWeapon weapon = replica.weapon();
		if (weapon != null) {
			if (weapon instanceof MissileWeapon) {
				MissileWeapon missile = (MissileWeapon) weapon;
				int aimBonus = replicaScope() == HeroEquipmentReplica.Scope.GUARD
						? replica.ringBonus(RingOfSharpshooting.Aim.class, true) : 0;
				return missile.damageRollWithLevelBonus(this, aimBonus);
			}
			return weapon.damageRoll(this) + armedForceDamageBonus();
		}
		return unarmedDamageRoll();
	}

	protected int armedForceDamageBonus() {
		return RingOfForce.armedDamageBonus(this);
	}

	protected int unarmedDamageRoll() {
		ensureReplica();
		int level = replica.ringBonus(RingOfForce.Force.class, true);
		if (replicaScope() != HeroEquipmentReplica.Scope.GUARD || level == 0) {
			return super.damageRoll();
		}

		float tier = Math.max(1f, (replica.strength() - 8) / 2f);
		if (tier > 5f) {
			tier = 5f + (tier - 5f) / 2f;
		}
		if (level <= 0) {
			tier = 1f;
		}
		int min = Math.max(0, Math.round(tier + level));
		int max = Math.max(0, Math.round(5f * (tier + 1f) + level * (tier + 1f)));
		return Random.NormalIntRange(min, max);
	}

	@Override
	public int attackSkill(Char target) {
		ensureReplica();
		float weaponAccuracy = replica.weapon() == null
				? 1f : replica.weapon().accuracyFactor(this, target);
		return Math.round(40f * weaponAccuracy * accuracyRingMultiplier());
	}

	protected float accuracyRingMultiplier() {
		return RingOfAccuracy.accuracyMultiplier(this);
	}

	@Override
	public int defenseSkill(Char enemy) {
		ensureReplica();
		float defense = 20f;
		Armor armor = replica.armor();
		if (armor != null) {
			defense = armor.replicaEvasionFactor(this, defense);
		}
		return Math.round(defense * evasionRingMultiplier());
	}

	protected float evasionRingMultiplier() {
		return RingOfEvasion.evasionMultiplier(this);
	}

	@Override
	public float attackDelay() {
		ensureReplica();
		float delay = super.attackDelay();
		if (replica.weapon() != null) {
			delay *= replica.weapon().delayFactor(this);
		}
		return delay / furorRingMultiplier();
	}

	protected float furorRingMultiplier() {
		return RingOfFuror.attackSpeedMultiplier(this);
	}

	@Override
	public float speed() {
		ensureReplica();
		float speed = super.speed() * hasteRingMultiplier();
		Armor armor = replica.armor();
		return armor == null ? speed : armor.replicaSpeedFactor(this, speed);
	}

	protected float hasteRingMultiplier() {
		return RingOfHaste.speedMultiplier(this);
	}

	@Override
	protected boolean canAttack(Char target) {
		ensureReplica();
		KindOfWeapon weapon = replica.weapon();
		return weapon != null && weapon.canReach(this, target.pos, 0) || super.canAttack(target);
	}

	@Override
	public int drRoll() {
		ensureReplica();
		int dr = baseDrRoll();
		Armor armor = replica.armor();
		if (armor != null) {
			dr += Random.NormalIntRange(armor.replicaDRMin(), armor.replicaDRMax());
		}
		KindOfWeapon weapon = replica.weapon();
		if (weapon != null) {
			dr += rollWeaponDefense(Math.max(0, weapon.defenseFactor(this)));
		}
		return dr;
	}

	protected int baseDrRoll() {
		return super.drRoll();
	}

	protected int rollWeaponDefense(int maximum) {
		return Random.NormalIntRange(0, maximum);
	}

	@Override
	public int attackProc(Char target, int damage, DamageTag... tags) {
		ensureReplica();
		damage = processBaseAttackProc(target, damage, tags);
		KindOfWeapon weapon = replica.weapon();
		return weapon == null ? damage : weapon.proc(this, target, damage);
	}

	protected int processBaseAttackProc(Char target, int damage, DamageTag... tags) {
		return super.attackProc(target, damage, tags);
	}

	@Override
	public int defenseProc(Char enemy, int damage, DamageTag... tags) {
		ensureReplica();
		damage = processBaseDefenseProc(enemy, damage, tags);
		Armor armor = replica.armor();
		if (armor != null) {
			damage = armor.proc(enemy, this, damage);
		}
		return damage;
	}

	protected int processBaseDefenseProc(Char enemy, int damage, DamageTag... tags) {
		return super.defenseProc(enemy, damage, tags);
	}

	@Override
	public int glyphLevel(Class<? extends Armor.Glyph> glyph) {
		ensureReplica();
		Armor armor = replica.armor();
		if (armor != null && armor.hasGlyph(glyph, this)) {
			return Math.max(super.glyphLevel(glyph), armor.buffedLvl());
		}
		return super.glyphLevel(glyph);
	}

	@Override
	public void damage(int damage, Object source, DamageTag... tags) {
		ensureReplica();
		damage = applyTenacity(damage, tags);
		super.damage(damage, source, tags);
	}

	protected int applyTenacity(int damage, DamageTag... tags) {
		if (tags != null) {
			for (DamageTag tag : tags) {
				if (tag == DamageTag.UNAVOIDABLE) return damage;
			}
		}
		return (int) Math.ceil(damage * tenacityRingMultiplier());
	}

	protected float tenacityRingMultiplier() {
		return RingOfTenacity.damageMultiplier(this);
	}

	@Override
	public int copiedRingBonus(Class<? extends Ring.RingBuff> type, boolean buffed) {
		ensureReplica();
		return replica.ringBonus(type, buffed);
	}
}
