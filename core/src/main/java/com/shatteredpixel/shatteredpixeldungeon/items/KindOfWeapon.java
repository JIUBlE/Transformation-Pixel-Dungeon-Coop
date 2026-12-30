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

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.KnightsLance;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.MagicFeather;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SpearShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

abstract public class KindOfWeapon extends EquipableItem {

    /** Durable identity of the hero who actually lost this physical weapon
     * to original disarming. It is a private map clue, never a pickup token. */
    private int coopDisarmedOwnerId,coopDisarmedCell=-1,coopDisarmedDepth,coopDisarmedBranch;
    public final void markCoopDisarmed(Hero owner,int cell){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        if(party==null||owner==null||!party.contains(owner)||party.ownerOf(this)!=null||stackable||quantity()!=1||!Dungeon.level.insideMap(cell))
            throw new IllegalStateException("Invalid physical disarmed weapon clue");
        coopDisarmedOwnerId=owner.id();coopDisarmedCell=cell;coopDisarmedDepth=Dungeon.depth;coopDisarmedBranch=Dungeon.branch;
    }
    /** A second unowned physical relocation must not leak a previously marked weapon. */
    public final void clearCoopDisarmClue(){coopDisarmedOwnerId=0;coopDisarmedCell=-1;coopDisarmedDepth=coopDisarmedBranch=0;}
    public final boolean disarmClueFor(Hero owner){return owner!=null&&coopDisarmedOwnerId>0&&coopDisarmedOwnerId==owner.id();}
    public final boolean disarmClueAt(Hero owner,int cell){return disarmClueFor(owner)&&coopDisarmedCell==cell&&coopDisarmedDepth==Dungeon.depth&&coopDisarmedBranch==Dungeon.branch;}
    @Override public boolean collect(com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag bag){
        boolean collected=super.collect(bag);
        // Any genuine pickup by either seat retires the lost weapon clue.
        if(collected)clearCoopDisarmClue();
        return collected;
    }
    @Override public void storeInBundle(com.watabou.utils.Bundle b){
        super.storeInBundle(b);if(coopDisarmedOwnerId>0){b.put("coop_disarmed_owner",coopDisarmedOwnerId);b.put("coop_disarmed_cell",coopDisarmedCell);b.put("coop_disarmed_depth",coopDisarmedDepth);b.put("coop_disarmed_branch",coopDisarmedBranch);}
    }
    @Override public void restoreFromBundle(com.watabou.utils.Bundle b){
        super.restoreFromBundle(b);coopDisarmedOwnerId=b.getInt("coop_disarmed_owner");
        if(coopDisarmedOwnerId>0){coopDisarmedCell=b.getInt("coop_disarmed_cell");coopDisarmedDepth=b.getInt("coop_disarmed_depth");coopDisarmedBranch=b.getInt("coop_disarmed_branch");}
        if(coopDisarmedOwnerId<0||coopDisarmedOwnerId>0&&(stackable||quantity()!=1||coopDisarmedCell<0||coopDisarmedDepth<=0||coopDisarmedBranch<0))throw new IllegalArgumentException("Invalid saved disarmed weapon clue");
    }

	protected String hitSound = Assets.Sounds.HIT;
	protected float hitSoundPitch = 1f;
	
	@Override
	public void execute(Hero hero, String action) {
		if (hero.subClass.is(HeroSubClass.CHAMPION) && action.equals(AC_EQUIP)){
			usesTargeting = false;
			KindOfWeapon primary = hero.belongings.weapon;
			KindOfWeapon secondary = hero.belongings.secondWep;
			String primaryName = Messages.titleCase(primary != null ? primary.name() : Messages.get(KindOfWeapon.class, "empty"));
			String secondaryName = Messages.titleCase(secondary != null ? secondary.name() : Messages.get(KindOfWeapon.class, "empty"));
			if (primaryName.length() > 18) primaryName = primaryName.substring(0, 15) + "...";
			if (secondaryName.length() > 18) secondaryName = secondaryName.substring(0, 15) + "...";
			GameScene.show(new WndOptions(
					new ItemSprite(this),
					Messages.titleCase(name()),
					Messages.get(KindOfWeapon.class, "which_equip_msg"),
					Messages.get(KindOfWeapon.class, "which_equip_primary", primaryName),
					Messages.get(KindOfWeapon.class, "which_equip_secondary", secondaryName)
			){
				{
					optionControlId(0, "selection.weapon.equip.primary");
					optionControlId(1, "selection.weapon.equip.secondary");
				}

				@Override
				protected boolean optionCurrent(int index) {
					return Dungeon.hero == hero && hero.subClass.is(HeroSubClass.CHAMPION)
							&& hero.belongings.weapon == primary && hero.belongings.secondWep == secondary
							&& primary != KindOfWeapon.this && secondary != KindOfWeapon.this
							&& hero.belongings.backpack.contains(KindOfWeapon.this)
							&& (!hero.belongings.lostInventory() || keptThroughLostInventory());
				}

				@Override
				protected void onSelect(int index) {
					super.onSelect(index);
					if (index == 0 || index == 1){
						//In addition to equipping itself, item reassigns itself to the quickslot
						//This is a special case as the item is being removed from inventory, but is staying with the hero.
						int slot = Dungeon.quickslot.getSlot( KindOfWeapon.this );
						slotOfUnequipped = -1;
						if (index == 0) {
							doEquip(hero);
						} else {
							equipSecondary(hero);
						}
						if (slot != -1) {
							Dungeon.quickslot.setSlot( slot, KindOfWeapon.this );
							updateQuickslot();
						//if this item wasn't quickslotted, but the item it is replacing as equipped was
						//then also have the item occupy the unequipped item's quickslot
						} else if (slotOfUnequipped != -1 && defaultAction() != null) {
							Dungeon.quickslot.setSlot( slotOfUnequipped, KindOfWeapon.this );
							updateQuickslot();
						}
					}
				}
			});
		} else {
			super.execute(hero, action);
		}
	}

	@Override
	public boolean isEquipped( Hero hero ) {
		return hero != null && (hero.belongings.weapon() == this || hero.belongings.secondWep() == this);
	}

	private static boolean isSwiftEquipping = false;

	protected float timeToEquip( Hero hero ) {
		return isSwiftEquipping ? 0f : super.timeToEquip(hero);
	}
	
	@Override
	public boolean doEquip( Hero hero ) {

		isSwiftEquipping = false;
		if (hero.belongings.contains(this) && hero.hasTalent(Talent.SWIFT_EQUIP)){
			if (hero.buff(Talent.SwiftEquipCooldown.class) == null
					|| hero.buff(Talent.SwiftEquipCooldown.class).hasSecondUse()){
				isSwiftEquipping = true;
			}
		}

		detachAll( hero.belongings.backpack );
		
		if (hero.belongings.weapon == null || hero.belongings.weapon.doUnequip( hero, true )) {
			
			hero.belongings.weapon = this;
			activate( hero );
			Talent.onItemEquipped(hero, this);
			Badges.validateDuelistUnlock();
			updateQuickslot();

			cursedKnown = true;
			if (cursed) {
				equipCursed( hero );
				GLog.n( Messages.get(KindOfWeapon.class, "equip_cursed") );
			}

			hero.spendAndNext( timeToEquip(hero) );
			if (isSwiftEquipping) {
				GLog.i(Messages.get(this, "swift_equip"));
				if (hero.buff(Talent.SwiftEquipCooldown.class) == null){
					Buff.affect(hero, Talent.SwiftEquipCooldown.class, 19f)
							.secondUse = hero.pointsInTalent(Talent.SWIFT_EQUIP) == 2;
				} else if (hero.buff(Talent.SwiftEquipCooldown.class).hasSecondUse()) {
					hero.buff(Talent.SwiftEquipCooldown.class).secondUse = false;
				}
				isSwiftEquipping = false;
			}
			return true;
			
		} else {
			isSwiftEquipping = false;
			collect( hero.belongings.backpack );
			return false;
		}
	}

	public boolean equipSecondary( Hero hero ){

		isSwiftEquipping = false;
		if (hero.belongings.secondWep == null
				&& !hero.belongings.backpack.canReserveSecondaryWeaponSlot(this)) {
			GLog.w(Messages.get(MeleeWeapon.class, "swap_full"));
			return false;
		}
		if (hero.belongings.contains(this) && hero.hasTalent(Talent.SWIFT_EQUIP)){
			if (hero.buff(Talent.SwiftEquipCooldown.class) == null
					|| hero.buff(Talent.SwiftEquipCooldown.class).hasSecondUse()){
				isSwiftEquipping = true;
			}
		}

		boolean wasInInv = hero.belongings.contains(this);
		detachAll( hero.belongings.backpack );

		if (hero.belongings.secondWep == null || hero.belongings.secondWep.doUnequip( hero, true )) {

			hero.belongings.secondWep = this;
			hero.belongings.onSecondaryWeaponChanged();
			activate( hero );
			Talent.onItemEquipped(hero, this);
			Badges.validateDuelistUnlock();
			updateQuickslot();

			cursedKnown = true;
			if (cursed) {
				equipCursed( hero );
				GLog.n( Messages.get(KindOfWeapon.class, "equip_cursed") );
			}

			hero.spendAndNext( timeToEquip(hero) );
			if (isSwiftEquipping) {
				GLog.i(Messages.get(this, "swift_equip"));
				if (hero.buff(Talent.SwiftEquipCooldown.class) == null){
					Buff.affect(hero, Talent.SwiftEquipCooldown.class, 19f)
							.secondUse = hero.pointsInTalent(Talent.SWIFT_EQUIP) == 2;
				} else if (hero.buff(Talent.SwiftEquipCooldown.class).hasSecondUse()) {
					hero.buff(Talent.SwiftEquipCooldown.class).secondUse = false;
				}
				isSwiftEquipping = false;
			}
			return true;

		} else {
			isSwiftEquipping = false;
			collect( hero.belongings.backpack );
			return false;
		}
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		boolean second = hero.belongings.secondWep == this;

		if (second){
			//do this first so that the item can go to a full inventory
			hero.belongings.secondWep = null;
		}

		if (super.doUnequip( hero, collect, single )) {

			if (!second){
				hero.belongings.weapon = null;
			}
			hero.belongings.onSecondaryWeaponChanged();
			return true;

		} else {

			if (second){
				hero.belongings.secondWep = this;
			}
			hero.belongings.onSecondaryWeaponChanged();
			return false;

		}
	}

	public int min(){

		return min(buffedLvl());
	}

	public int max(){
		return max(buffedLvl());
	}

	abstract public int min(int lvl);
	abstract public int max(int lvl);

	protected int heroDamageRangeRoll(int min, int max) {
		return heroDamageRangeRoll(Dungeon.hero, min, max);
	}

	protected int heroDamageRangeRoll(Hero hero, int min, int max) {
		SpearShield spearShield = hero.belongings.getItem(SpearShield.class);
		if (spearShield != null) {
			int adjustedMin = spearShield.changeDmgMin(min, max);
			int adjustedMax = spearShield.changeDmgMax(min, max);
			return Hero.heroDamageIntRange(hero, adjustedMin, adjustedMax);
		}
		return Hero.heroDamageIntRange(hero, min, max);
	}

	public int damageRoll( Char owner ) {
		if (owner instanceof Hero){
			return heroDamageRangeRoll((Hero) owner, min(), max());
		} else {
			return Random.NormalIntRange(min(), max());
		}
	}
	
	public float accuracyFactor( Char owner, Char target ) {
		return 1f;
	}
	
	public float delayFactor( Char owner ) {
		return 1f;
	}

	public int reachFactor( Char owner ){
		return 1;
	}
	
	public boolean canReach( Char owner, int target){
		return canReach(owner, target, 0);
	}

	public boolean canReach( Char owner, int target, int extraReach ){
		int reach = reachFactor(owner) + extraReach;
		if (!(this instanceof MissileWeapon)) reach += KnightsLance.reachBonus(owner);
		if (Dungeon.level.distance( owner.pos, target ) > reach){
			return false;
		} else {
			boolean[] passable = BArray.not(Dungeon.level.solid, null);
			for (Char ch : Actor.chars()) {
				if (ch != owner) passable[ch.pos] = false;
			}
			
			PathFinder.buildDistanceMap(target, passable, reach);
			
			return PathFinder.distance[owner.pos] <= reach;
		}
	}

	public int defenseFactor( Char owner ) {
		return 0;
	}
	
	public int proc( Char attacker, Char defender, int damage ) {
		return damage;
	}

	public void onAttackResolved(Hero attacker, Char defender, boolean hit,
	                             int damageDealt, DamageTag... damageTags) {
		// Default implementation intentionally does nothing.
	}

	public void hitSound( float pitch ){
		Sample.INSTANCE.play(hitSound, 1, pitch * hitSoundPitch);
	}
	
}
