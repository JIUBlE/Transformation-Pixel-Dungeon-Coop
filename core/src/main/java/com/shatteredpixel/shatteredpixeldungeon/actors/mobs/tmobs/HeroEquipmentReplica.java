package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfAccuracy;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfElements;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEvasion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfMight;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfSharpshooting;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfTenacity;

import java.util.HashMap;
import java.util.Map;
import com.watabou.utils.Bundle;

/** A live, non-owning view of the hero equipment used by hostile replicas. */
public final class HeroEquipmentReplica {

	public enum Scope {
		GUARD,
		MIRROR
	}

	public interface EquipmentSource {
		KindOfWeapon weapon();
		Armor armor();
		int strength();
		int ringBonus(Class<? extends Ring.RingBuff> type, boolean buffed);
	}

	@SuppressWarnings("unchecked")
	private static final Class<? extends Ring.RingBuff>[] COMBAT_RINGS = new Class[]{
			RingOfAccuracy.Accuracy.class,
			RingOfArcana.Arcana.class,
			RingOfElements.Resistance.class,
			RingOfEvasion.Evasion.class,
			RingOfForce.Force.class,
			RingOfFuror.Furor.class,
			RingOfHaste.Haste.class,
			RingOfMight.Might.class,
			RingOfSharpshooting.Aim.class,
			RingOfTenacity.Tenacity.class
	};

	private KindOfWeapon weapon;
	private Armor armor;
	private int strength = 10;
	private final Map<Class<? extends Ring.RingBuff>, Integer> ringBonuses = new HashMap<>();
	private final Map<Class<? extends Ring.RingBuff>, Integer> buffedRingBonuses = new HashMap<>();

	public void refresh(EquipmentSource source, Scope scope) {
		weapon = null;
		armor = null;
		strength = 10;
		ringBonuses.clear();
		buffedRingBonuses.clear();

		if (source == null) {
			return;
		}

		weapon = source.weapon();
		if (scope == Scope.GUARD) {
			strength = source.strength();
			armor = source.armor();
			for (Class<? extends Ring.RingBuff> ring : COMBAT_RINGS) {
				ringBonuses.put(ring, source.ringBonus(ring, false));
				buffedRingBonuses.put(ring, source.ringBonus(ring, true));
			}
		}
	}

	public KindOfWeapon weapon() {
		return weapon;
	}

	public Armor armor() {
		return armor;
	}

	public int strength() {
		return strength;
	}

	public int ringBonus(Class<? extends Ring.RingBuff> type, boolean buffed) {
		Integer result = (buffed ? buffedRingBonuses : ringBonuses).get(type);
		return result == null ? 0 : result;
	}

	/** Only virtual execution data, never an inventory item or accessible
	 * equipment handle. Preserve the previously observed cache across a save
	 * even when a hero changed gear before this mob's next actual turn. */
	Bundle checkpoint() {
		Bundle bundle = new Bundle();
		if (weapon != null) {
			bundle.put("weapon", weapon);
			if (weapon instanceof Weapon)
				bundle.put("weapon_effect", ((Weapon) weapon).snapshotEffectState());
		}
		if (armor != null) bundle.put("armor", armor);
		bundle.put("strength", strength);
		int[] plain = new int[COMBAT_RINGS.length], buffed = new int[COMBAT_RINGS.length];
		for (int i=0;i<COMBAT_RINGS.length;i++) {
			plain[i] = ringBonus(COMBAT_RINGS[i], false);
			buffed[i] = ringBonus(COMBAT_RINGS[i], true);
		}
		bundle.put("rings", plain);
		bundle.put("buffed_rings", buffed);
		return bundle;
	}

	void restoreCheckpoint(Bundle bundle, Char replica, Scope scope) {
		if (bundle == null || replica == null) throw new IllegalArgumentException("Missing replica snapshot");
		refresh(null, scope);
		if (bundle.contains("weapon")) {
			KindOfWeapon stored = (KindOfWeapon) bundle.get("weapon");
			if (!(stored instanceof Weapon)) throw new IllegalStateException("Invalid virtual replica weapon");
			Weapon.EffectState effect = (Weapon.EffectState) bundle.get("weapon_effect");
			weapon = ((Weapon) stored).nativeExecutionView(replica, effect);
		}
		if (bundle.contains("armor")) {
			if (scope != Scope.GUARD) throw new IllegalStateException("Invalid mirror armor snapshot");
			armor = ((Armor) bundle.get("armor")).nativeExecutionView(replica);
		}
		strength = bundle.getInt("strength");
		int[] plain = bundle.getIntArray("rings"), buffed = bundle.getIntArray("buffed_rings");
		if (plain == null || buffed == null || plain.length != COMBAT_RINGS.length
				|| buffed.length != COMBAT_RINGS.length)
			throw new IllegalStateException("Invalid replica ring snapshot");
		for (int i=0;i<COMBAT_RINGS.length;i++) {
			if (scope == Scope.MIRROR && (plain[i] != 0 || buffed[i] != 0))
				throw new IllegalStateException("Invalid mirror ring snapshot");
			ringBonuses.put(COMBAT_RINGS[i], plain[i]);
			buffedRingBonuses.put(COMBAT_RINGS[i], buffed[i]);
		}
	}

	public static EquipmentSource dungeonHeroSource() {
		return DungeonHeroSource.INSTANCE;
	}

	/** Hostile authority uses an isolated native execution view, not the
	 * source hero's physical weapon/armor or cached global identity. */
	public static EquipmentSource observedHeroSource(Hero owner, Char replica, Weapon.EffectState previousEffect) {
		if (owner == null || replica == null) return null;
		return new EquipmentSource() {
			@Override public KindOfWeapon weapon() {
				KindOfWeapon source = owner.belongings.attackingWeapon();
				if (source == null) return null;
				return source instanceof Weapon
						? previousEffect == null ? ((Weapon) source).nativeExecutionView(replica)
								: ((Weapon) source).nativeExecutionView(replica, previousEffect)
						: (KindOfWeapon) source.duplicate();
			}
			@Override public Armor armor() {
				Armor source = owner.belongings.armor();
				return source == null ? null : source.nativeExecutionView(replica);
			}
			@Override public int strength() {
				return owner.STR + ringBonus(RingOfMight.Might.class, false);
			}
			@Override public int ringBonus(Class<? extends Ring.RingBuff> type, boolean buffed) {
				int bonus = 0;
				for (Ring.RingBuff ring : owner.buffs(type)) bonus += ring.copiedEquipmentBonus(buffed);
				return bonus;
			}
		};
	}

	private enum DungeonHeroSource implements EquipmentSource {
		INSTANCE;

		@Override
		public KindOfWeapon weapon() {
			return Dungeon.hero == null ? null : Dungeon.hero.belongings.attackingWeapon();
		}

		@Override
		public Armor armor() {
			return Dungeon.hero == null ? null : Dungeon.hero.belongings.armor();
		}

		@Override
		public int strength() {
			return Dungeon.hero == null ? 10
					: Dungeon.hero.STR + ringBonus(RingOfMight.Might.class, false);
		}

		@Override
		public int ringBonus(Class<? extends Ring.RingBuff> type, boolean buffed) {
			if (Dungeon.hero == null) {
				return 0;
			}
			int bonus = 0;
			for (Ring.RingBuff ring : Dungeon.hero.buffs(type)) {
				bonus += ring.copiedEquipmentBonus(buffed);
			}
			return bonus;
		}
	}
}
