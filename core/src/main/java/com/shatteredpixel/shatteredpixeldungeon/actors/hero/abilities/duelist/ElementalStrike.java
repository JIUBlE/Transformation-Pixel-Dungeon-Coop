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

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist;

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Rapier;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Regrowth;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CounterBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hex;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.RainbowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.WondrousResin;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Annoying;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Dazzling;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Displacing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Friendly;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Heavy;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Polarized;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Pressurized;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Sacrificial;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wayward;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wondrous;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blooming;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Chilling;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.CorrosionEnchanted;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Corrupting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Elastic;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Eldritch;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Grim;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Kinetic;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Lucky;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Sweeping;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Unstable;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Vampiric;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Venomous;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Vorpal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ConeAOE;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.AttackIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayDeque;
import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;

public class ElementalStrike extends ArmorAbility {

	//TODO a few duplicates here (curse duplicates are fine)
	private static final HashMap<Class<?extends Weapon.Enchantment>, Integer> effectTypes = new HashMap<>();
	static {
		effectTypes.put(Blazing.class,      MagicMissile.FIRE_CONE);
		effectTypes.put(Chilling.class,     MagicMissile.FROST_CONE);
		effectTypes.put(Kinetic.class,      MagicMissile.FORCE_CONE);
		effectTypes.put(Shocking.class,     MagicMissile.SPARK_CONE);
		effectTypes.put(Blocking.class,     MagicMissile.WARD_CONE);
		effectTypes.put(Blooming.class,     MagicMissile.FOLIAGE_CONE);
		effectTypes.put(Elastic.class,      MagicMissile.FORCE_CONE);
		effectTypes.put(Lucky.class,        MagicMissile.RAINBOW_CONE);
		effectTypes.put(Projecting.class,   MagicMissile.PURPLE_CONE);
		effectTypes.put(Unstable.class,     MagicMissile.RAINBOW_CONE);
		effectTypes.put(Corrupting.class,   MagicMissile.SHADOW_CONE);
		effectTypes.put(Crystal.class,      MagicMissile.MAGIC_MISS_CONE);
		effectTypes.put(Grim.class,         MagicMissile.SHADOW_CONE);
		effectTypes.put(Vampiric.class,     MagicMissile.BLOOD_CONE);
		effectTypes.put(Sweeping.class,     MagicMissile.MAGIC_MISS_CONE);
        effectTypes.put(CorrosionEnchanted.class,      MagicMissile.CORROSION_CONE);
		effectTypes.put(Venomous.class,     MagicMissile.SPRAY_TOXIC_CONE);
		effectTypes.put(Vorpal.class,      MagicMissile.BLOOD_CONE);
		effectTypes.put(Eldritch.class,    MagicMissile.SHADOW_CONE);
		effectTypes.put(Pressurized.class, MagicMissile.SHADOW_CONE);
		effectTypes.put(Wondrous.class,    MagicMissile.SHADOW_CONE);

		effectTypes.put(Annoying.class,     MagicMissile.SHADOW_CONE);
		effectTypes.put(Displacing.class,   MagicMissile.SHADOW_CONE);
		effectTypes.put(Dazzling.class,     MagicMissile.SHADOW_CONE);
		effectTypes.put(Explosive.class,    MagicMissile.SHADOW_CONE);
		effectTypes.put(Sacrificial.class,  MagicMissile.SHADOW_CONE);
		effectTypes.put(Wayward.class,      MagicMissile.SHADOW_CONE);
		effectTypes.put(Polarized.class,    MagicMissile.SHADOW_CONE);
		effectTypes.put(Friendly.class,     MagicMissile.SHADOW_CONE);
		effectTypes.put(Heavy.class,     MagicMissile.SHADOW_CONE);
		effectTypes.put(null,               MagicMissile.MAGIC_MISS_CONE);
	}

	{
		baseChargeUse = 25;
	}

	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	public int targetedPos(Char user, int dst) {
		return dst;
	}

	boolean reactivate = false;

	@Override
	protected void activate(ClassArmor armor, Hero hero, Integer target) {
		if (target == null){
			return;
		}

		armor.charge -= chargeUse(hero);
		Talent.onArmorAbility(hero, chargeUse(hero));
		Item.updateQuickslot();

		Ballistica aim = new Ballistica(hero.pos, target, Ballistica.WONT_STOP);

		int maxDist = 4 + hero.pointsInTalent(Talent.ELEMENTAL_REACH);
		int dist = Math.min(aim.dist, maxDist);

		ConeAOE cone = new ConeAOE(aim,
				dist,
				65 + 10*hero.pointsInTalent(Talent.ELEMENTAL_REACH),
				Ballistica.STOP_SOLID | Ballistica.STOP_TARGET);

		KindOfWeapon w = hero.belongings.weapon();
		Weapon.Enchantment enchantment = null;
		if (w instanceof MeleeWeapon) {
			enchantment = ((MeleeWeapon) w).enchantment;
		}
		Class<?extends Weapon.Enchantment> enchCls = null;
		if (enchantment != null){
			enchCls = enchantment.getClass();
		}

		//cast to cells at the tip, rather than all cells, better performance.
		for (Ballistica ray : cone.outerRays){
			((MagicMissile)hero.sprite.parent.recycle( MagicMissile.class )).reset(
					effectTypes.get(enchCls),
					hero.sprite,
					ray.path.get(ray.dist),
					null
			);
		}

		Weapon.Enchantment finalEnchantment = enchantment;
		hero.sprite.attack(target, new Callback() {
			@Override
			public void call() {

				Char enemy = Actor.findChar(target);

				if (enemy != null) {
					if (hero.isCharmedBy(enemy)) {
						enemy = null;
					} else if (enemy.alignment == hero.alignment) {
						enemy = null;
					} else if (!hero.canAttackWithAbility(enemy)) {
						enemy = null;
					}
				}

				preAttackEffect(cone, hero, finalEnchantment);

				if (enemy != null){
					AttackIndicator.target(enemy);
					oldEnemyPos = enemy.pos;
					if (hero.attack(enemy, 1, 0, Char.INFINITE_ACCURACY)) {
						Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG);
					}
					if (!enemy.isAlive() && finalEnchantment instanceof Sweeping) {
						reactivate = true;
					}
				}

				perCellEffect(cone, hero, finalEnchantment);

				perCharEffect(cone, hero, enemy, finalEnchantment, w instanceof Weapon ? (Weapon) w : null);

				Invisibility.dispel();
				if (reactivate) {
					reactivate = false;
					activate(armor,hero,target);
					armor.charge += chargeUse(hero);
				}else{
					hero.spendAndNext(hero.attackDelay());
				}

			}
		});

		Sample.INSTANCE.play(Assets.Sounds.CHARGEUP);
		hero.busy();

	}

    /** Diagnostic admission only: exact native starter weapon. A public
     * armor choice must remain closed until the full enchantment table is
     * accounted for. Enchantment readiness is deliberately not published. */
    public static boolean hasCoopWeapon(Hero owner){
        CoopParty party=CoopParty.active();
        if(party==null||!party.contains(owner)||party.incapacitated(owner)||owner.sprite!=null
                ||owner.heroClass!=HeroClass.DUELIST||!(owner.armorAbility instanceof ElementalStrike)
                ||owner.belongings.abilityWeapon!=null)return false;
        KindOfWeapon weapon=owner.belongings.weapon();
        return weapon!=null&&weapon.getClass()==Rapier.class&&owner.belongings.weapon==weapon&&party.ownerOf(weapon)==owner;
    }

    private static boolean supportedCoopEnchant(Weapon.Enchantment ench){
        return ench==null||ench.getClass()==Blocking.class||ench.getClass()==Vampiric.class||ench.getClass()==Projecting.class
                ||ench.getClass()==Blazing.class||ench.getClass()==Chilling.class||ench.getClass()==Shocking.class
                ||ench.getClass()==Venomous.class||ench.getClass()==Vorpal.class||ench.getClass()==CorrosionEnchanted.class
                ||ench.getClass()==Kinetic.class||ench.getClass()==Crystal.class||ench.getClass()==Blooming.class
                ||ench.getClass()==Heavy.class||ench.getClass()==Wayward.class||ench.getClass()==Polarized.class
                ||ench.getClass()==Grim.class||ench.getClass()==Sacrificial.class||ench.getClass()==Friendly.class
                ||ench.getClass()==Lucky.class||ench.getClass()==Corrupting.class
                ||ench.getClass()==Eldritch.class||ench.getClass()==Dazzling.class||ench.getClass()==Annoying.class
                ||ench.getClass()==Elastic.class||ench.getClass()==Pressurized.class
                ||ench.getClass()==Explosive.class||ench.getClass()==Displacing.class||ench.getClass()==Sweeping.class||ench.getClass()==Unstable.class||ench.getClass()==Wondrous.class;
    }
    private static boolean safeCoopVictim(Hero owner,Char ch){
        CoopParty party=CoopParty.active();
        if(ch==null||ch==owner||!ch.isAlive()||party==null||!CoopParty.attackTarget(owner,ch))return false;
        if(party.contains(ch))return party.friendlyTarget(owner,ch);
        return ch instanceof Mob&&!(ch instanceof NPC)&&!(ch instanceof Mimic)
                &&!Char.hasProp(ch,Char.Property.BOSS)&&!Char.hasProp(ch,Char.Property.BOSS_MINION);
    }
    private static ConeAOE coopCone(Hero owner,int dst){
        return coopCone(owner,dst,false);
    }
    private static ConeAOE coopCone(Hero owner,int dst,boolean nativeReplay){
        if(!hasCoopWeapon(owner)||Dungeon.level==null||dst<0||dst>=Dungeon.level.length()
                ||!Dungeon.level.insideMap(dst)||dst==owner.pos||!nativeReplay&&(owner.fieldOfView==null
                ||dst>=owner.fieldOfView.length||!owner.fieldOfView[dst]))return null;
        MeleeWeapon weapon=(MeleeWeapon)owner.belongings.weapon();
        if(!supportedCoopEnchant(weapon.enchantment))return null;
        Ballistica aim=new Ballistica(owner.pos,dst,Ballistica.WONT_STOP);
        int rank=owner.pointsInTalent(Talent.ELEMENTAL_REACH);
        ConeAOE cone=new ConeAOE(aim,Math.min(aim.dist,4+rank),65+10*rank,Ballistica.STOP_SOLID|Ballistica.STOP_TARGET);
        // Special boss phases or solo-only reveal callbacks must not be
        // discovered via a partially settled attack. No hidden enchant/type
        // detail is exposed; authority rejects the attempted cast atomically.
        for(Char ch:Actor.chars())if(ch!=owner&&ch.isAlive()&&(ch.pos==dst||cone.cells.contains(ch.pos))
                &&(ch instanceof Mimic||Char.hasProp(ch,Char.Property.BOSS)||Char.hasProp(ch,Char.Property.BOSS_MINION)))return null;
        if(!safeCoopCellEffects(owner,dst,cone,weapon.enchantment))return null;
        if(weapon.enchantment instanceof Blooming&&!safeCoopBlooming(owner,dst,cone))return null;
        if((weapon.enchantment instanceof Lucky||weapon.enchantment instanceof Corrupting)&&!safeCoopLootEffects(owner,dst,cone))return null;
        if(!safeCoopWitnessEffects(owner,dst,weapon.enchantment))return null;
        if(weapon.enchantment instanceof Elastic&&!safeCoopElastic(owner,dst,cone))return null;
        if(weapon.enchantment instanceof Pressurized&&!safeCoopPressurized(owner,dst,cone))return null;
        if(weapon.enchantment instanceof Explosive&&!safeCoopExplosive(owner,dst,cone))return null;
        if(weapon.enchantment instanceof Sweeping&&!safeCoopSweeping(owner,dst))return null;
        if(weapon.enchantment instanceof Unstable&&!safeCoopSingleUnstable(owner,dst,cone))return null;
        if(weapon.enchantment instanceof Wondrous&&!safeCoopWondrousArea(owner,dst,cone))return null;
        return cone;
    }

    /** Native Elastic resolves the primary proc first, then traverses the
     * cone in distance order. Preflight ignores the movable bodies that can
     * disappear from a later ray; it must still stop at native terrain.
     * The primary proc strength depends on its actual consumed enchantment
     * boosts. Read none of those buffs here: conservatively inspect its
     * entire terrain-limited ray rather than consume a proc or roll RNG. */
    private static boolean safeCoopElastic(Hero owner,int dst,ConeAOE cone){
        int knockback=Math.round(5*(1f+.30f*owner.pointsInTalent(Talent.STRIKING_FORCE)));
        for(Char ch:Actor.chars()){
            if(!safeCoopVictim(owner,ch)||ch.rooted||Char.hasProp(ch,Char.Property.IMMOVABLE))continue;
            if(!cone.cells.contains(ch.pos))continue;
            Ballistica aim=new Ballistica(owner.pos,ch.pos,Ballistica.WONT_STOP);
            if(!WandOfBlastWave.coopElementalPathAllowed(ch,
                    new Ballistica(ch.pos,aim.collisionPos,Ballistica.STOP_SOLID),knockback))return false;
        }
        Char primary=Actor.findChar(dst);
        if(safeCoopVictim(owner,primary)&&!primary.rooted&&!Char.hasProp(primary,Char.Property.IMMOVABLE)
                &&!owner.isCharmedBy(primary)&&owner.canAttackWithAbility(primary)){
            Ballistica original=new Ballistica(owner.pos,primary.pos,Ballistica.STOP_TARGET);
            return WandOfBlastWave.coopElementalPathAllowed(primary,new Ballistica(original.collisionPos,
                    original.path.get(original.path.size()-1),Ballistica.STOP_TARGET|Ballistica.STOP_SOLID),Integer.MAX_VALUE);
        }
        return true;
    }

    /** The primary Pressurized proc is an actual GeyserTrap. It can
     * displace the caster and neighbours before the later, original Crown
     * cone tests their new positions. Predict the superset of possible
     * two-cell landings without changing terrain, rolling RNG or consuming
     * the enchantment boost. Compare each possible resulting ray. */
    private static boolean safeCoopPressurized(Hero owner,int dst,ConeAOE cone){
        CoopParty party=CoopParty.active();
        int power=Math.round(2f*(1f+.30f*owner.pointsInTalent(Talent.STRIKING_FORCE)));
        Char primary=Actor.findChar(dst);
        boolean geyser=safeCoopVictim(owner,primary)&&!owner.isCharmedBy(primary)&&owner.canAttackWithAbility(primary);
        HashMap<Char,ArrayList<Integer>> potential=new HashMap<>();
        for(Char ch:Actor.chars()){
            if(!ch.isAlive())continue;
            ArrayList<Integer> positions=new ArrayList<>();positions.add(ch.pos);potential.put(ch,positions);
            if(!geyser||Dungeon.level.distance(dst,ch.pos)>1)continue;
            // The native primary geyser can move allies and self, as well as
            // ordinary enemies. Special entities must not discover a solo
            // callback after the main physical attack was already charged.
            if(!party.contains(ch)&&(!(ch instanceof Mob)||ch instanceof NPC||ch instanceof Mimic
                    ||Char.hasProp(ch,Char.Property.BOSS)||Char.hasProp(ch,Char.Property.BOSS_MINION)))return false;
            if(party.blocksFriendlyEffect(owner,ch)||ch.rooted||Char.hasProp(ch,Char.Property.IMMOVABLE))continue;
            Ballistica line;
            if(ch==primary){
                Ballistica aim=new Ballistica(owner.pos,dst,Ballistica.STOP_TARGET);
                if(aim.path.size()<=aim.dist+1)continue;
                line=new Ballistica(dst,aim.path.get(aim.dist+1),Ballistica.STOP_SOLID);
            }else{
                Ballistica aim=new Ballistica(dst,ch.pos,Ballistica.STOP_TARGET);
                line=new Ballistica(ch.pos,aim.path.get(aim.path.size()-1),Ballistica.STOP_TARGET|Ballistica.STOP_SOLID);
            }
            if(!WandOfBlastWave.coopElementalPathAllowed(ch,line,2))return false;
            for(int i=1;i<=Math.min(2,line.dist);i++)positions.add(line.path.get(i));
        }
        ArrayList<Integer> origins=potential.get(owner);
        if(origins==null)return false;
        for(Char ch:potential.keySet()){
            if(!safeCoopVictim(owner,ch)||ch.rooted||Char.hasProp(ch,Char.Property.IMMOVABLE))continue;
            for(int from:origins)for(int pos:potential.get(ch)){
                if(!cone.cells.contains(pos)||from==pos)continue;
                Ballistica aim=new Ballistica(from,pos,Ballistica.WONT_STOP);
                if(!WandOfBlastWave.coopElementalPathAllowed(ch,
                        new Ballistica(pos,aim.collisionPos,Ballistica.STOP_SOLID),power))return false;
            }
        }
        return true;
    }

    /** The original curse selects one actual affected actor after the
     * physical primary. Preflight every possible current blast center;
     * when a primary attack may kill/split/move an actor, cover the fixed
     * whole cone as well. No native fuse state or random roll is consumed.
     * A newly created unforeseeable volatile heap is still revalidated by
     * the existing native Bomb authority at the actual cast. */
    private static boolean safeCoopExplosive(Hero owner,int dst,ConeAOE cone){
        Char primary=Actor.findChar(dst);
        boolean physical=safeCoopVictim(owner,primary)&&!owner.isCharmedBy(primary)&&owner.canAttackWithAbility(primary);
        for(Char ch:Actor.chars())if(safeCoopVictim(owner,ch)&&cone.cells.contains(ch.pos)
                &&!safeCoopExplosionCenter(ch.pos))return false;
        if(physical){
            // The separate native weapon curse's fuse may discharge in
            // its own closest-neighbour center instead of a cone center.
            if(!Explosive.coopBlastAllowed(owner,primary))return false;
            for(Char ch:Actor.chars())if(ch.isAlive()&&Dungeon.level.distance(dst,ch.pos)<=2&&unsafeCoopBlastChar(ch))return false;
            for(int cell:cone.cells)if(Dungeon.level.insideMap(cell)
                    &&(!Dungeon.level.solid[cell]||Actor.findChar(cell)!=null)
                    &&!safeCoopExplosionCenter(cell))return false;
        }
        return true;
    }
    private static boolean safeCoopExplosionCenter(int cell){
        if(!Bomb.coopBlastAllowed(cell))return false;
        for(Char ch:Actor.chars())if(ch.isAlive()&&Dungeon.level.distance(cell,ch.pos)<=1&&unsafeCoopBlastChar(ch))return false;
        return true;
    }
    private static boolean unsafeCoopBlastChar(Char ch){
        return ch instanceof NPC||ch instanceof Mimic||Char.hasProp(ch,Char.Property.BOSS)||Char.hasProp(ch,Char.Property.BOSS_MINION);
    }

    /** The ordinary primary Sweeping enchant can hit enemies outside
     * this cone. Its original per-candidate procChanceMultiplier consumes
     * Directed Power and other one-use boosts in Actor iteration order.
     * Never evaluate that mutating multiplier early. Conservatively reject
     * an unsupported hostile special anywhere in its possible primary
     * sweep domain, while retaining the complete ordinary native loop. */
    private static boolean safeCoopSweeping(Hero owner,int dst){
        Char primary=Actor.findChar(dst);
        if(!safeCoopVictim(owner,primary)||owner.isCharmedBy(primary)||!owner.canAttackWithAbility(primary))return true;
        for(Char ch:Actor.chars())if(ch!=primary&&ch!=owner&&ch.isAlive()
                &&ch.alignment==Char.Alignment.ENEMY&&!owner.isCharmedBy(ch)&&unsafeCoopBlastChar(ch))return false;
        return true;
    }

    /** Wondrous can alter the caster, terrain and other actors. Until
     * primary procs and interacting cone selections are audited, only
     * the empty or one-recipient area diagnostic may enter. */
    private static boolean safeCoopWondrousArea(Hero owner,int dst,ConeAOE cone){
        Char primary=Actor.findChar(dst);
        if(safeCoopVictim(owner,primary)&&!owner.isCharmedBy(primary)&&owner.canAttackWithAbility(primary))return false;
        if(owner.hasTalent(Talent.SUMMON_FOLLOWER))return false; // RNG before the native selection.
        Char victim=null;
        for(Char ch:Actor.chars())if(ch.isAlive()){
            if(unsafeCoopBlastChar(ch)||ch instanceof Mob&&ch.getClass()!=Rat.class)return false;
            if(safeCoopVictim(owner,ch)&&cone.cells.contains(ch.pos)){
                if(victim!=null)return false;victim=ch;
            }
        }
        if(victim!=null){
            Level floor=Dungeon.level;int cell=victim.pos;
            if(!floor.insideMap(cell)||floor.pit[cell]||floor.getTransition(cell)!=null||floor.plants.get(cell)!=null)return false;
            Trap trap=floor.traps.get(cell);if(trap!=null&&trap.active)return false;
        }
        float power=1f+.30f*owner.pointsInTalent(Talent.STRIKING_FORCE);
        return CursedWand.canPreviewElementalWondrous(owner,victim,power);
    }

    /** Unstable's complete native pool is not replaced or rerolled.
     * For this closed-gate diagnostic, admit only a single actual native
     * proc destination: the multi-proc interaction domain (new grass in
     * a later throw trajectory, dead/new victims after arcs) must be
     * audited separately. Reject before any roll, charge or physical hit.
     * Both primary and secondary procs need a reviewed no-spawn death domain. */
    private static boolean safeCoopSingleUnstable(Hero owner,int dst,ConeAOE cone){
        // The original armour hook may create new actors before this
        // single-recipient domain executes. It has not been audited here.
        if(owner.hasTalent(Talent.SUMMON_FOLLOWER))return false;
        Char primary=Actor.findChar(dst);
        if(!safeCoopVictim(owner,primary)||owner.isCharmedBy(primary)||!owner.canAttackWithAbility(primary))primary=null;
        Char victim=primary;
        for(Char ch:Actor.chars())if(safeCoopVictim(owner,ch)&&cone.cells.contains(ch.pos)&&ch!=primary){
            if(victim!=null)return false;victim=ch;
        }
        if(victim==null)return true;
        for(Char ch:Actor.chars()){
            if(ch.isAlive()&&unsafeCoopBlastChar(ch))return false;
            // Native Sweep/Lightning can kill witnesses even outside the
            // cone. Until spawn-on-death actors have an interaction audit,
            // both paths admit only the plain native Rat domain.
            if(ch.isAlive()&&ch instanceof Mob&&ch.getClass()!=Rat.class)return false;
        }
        if(primary!=null&&primary.getClass()!=Rat.class)return false;
        if(!safeCoopLootEffects(owner,dst,cone))return false;
        if(!safeCoopCellEffects(owner,victim.pos,Collections.singleton(victim.pos),new Blazing()))return false;
        boolean[] grass=new boolean[Dungeon.level.length()];
        for(int offset:PathFinder.NEIGHBOURS9){
            int cell=victim.pos+offset;
            if(cell<0||cell>=grass.length)return false;
            int t=Dungeon.level.map[cell];
            if(t==Terrain.EMPTY||t==Terrain.EMPTY_DECO||t==Terrain.EMBERS||t==Terrain.GRASS||t==Terrain.FURROWED_GRASS)grass[cell]=true;
        }
        if(!safeCoopBloomingDomain(grass))return false;
        if(!victim.rooted&&!Char.hasProp(victim,Char.Property.IMMOVABLE)){
            Ballistica aim=new Ballistica(owner.pos,victim.pos,Ballistica.STOP_TARGET);
            if(!WandOfBlastWave.coopElementalPathAllowed(victim,new Ballistica(victim.pos,aim.path.get(aim.path.size()-1),
                    Ballistica.STOP_TARGET|Ballistica.STOP_SOLID),Integer.MAX_VALUE))return false;
        }
        return true;
    }

    // Native Fire can propagate to flammable neighbours and Electricity
    // floods connected water. Validate their whole reachable domain before
    // the physical attack and charge debit, not just visible cone cells.
    /** Shared native null-origin FireBall/BurnAndFreeze terrain domain;
     * no gameplay changes and no random draws in this preflight. */
    public static boolean coopFireDomainAllowed(Hero owner,Iterable<Integer> cells){
        return safeCoopCellEffects(owner,-1,cells,new Blazing());
    }
    /** Native null-origin RandomAreaEffect has the same full hazard
     * domains, but no primary melee arc. */
    public static boolean coopColdDomainAllowed(Hero owner,Iterable<Integer> cells){
        return safeCoopCellEffects(owner,-1,cells,new Chilling());
    }
    public static boolean coopElectricDomainAllowed(Hero owner,Iterable<Integer> cells){
        return safeCoopCellEffects(owner,-1,cells,new Shocking());
    }
    private static boolean safeCoopCellEffects(Hero owner,int dst,ConeAOE cone,Weapon.Enchantment ench){
        return safeCoopCellEffects(owner,dst,cone.cells,ench);
    }
    private static boolean safeCoopCellEffects(Hero owner,int dst,Iterable<Integer> cells,Weapon.Enchantment ench){
        boolean fire=ench instanceof Blazing,cold=ench instanceof Chilling,electric=ench instanceof Shocking;
        if(!fire&&!cold&&!electric)return true;
        Level floor=Dungeon.level;
        boolean[] seen=new boolean[floor.length()];
        ArrayDeque<Integer> pending=new ArrayDeque<>();
        for(int cell:cells)if(floor.insideMap(cell)&&!seen[cell]){seen[cell]=true;pending.add(cell);}
        while(!pending.isEmpty()){
            int cell=pending.remove();
            if(floor.pit[cell]||floor.map[cell]==Terrain.WELL||floor.getTransition(cell)!=null
                    ||floor.plants.get(cell)!=null)return false;
            Trap trap=floor.traps.get(cell);
            if(trap!=null&&trap.active)return false;
            Char ch=Actor.findChar(cell);
            if(ch!=null&&ch.isAlive()&&(ch instanceof NPC||ch instanceof Mimic
                    ||Char.hasProp(ch,Char.Property.BOSS)||Char.hasProp(ch,Char.Property.BOSS_MINION)))return false;
            if(cold&&ch!=null&&!CoopParty.active().blocksFriendlyEffect(owner,ch)&&!Freezing.coopFullFreezeAllowed(ch,owner))return false;
            Heap heap=floor.heaps.get(cell);
            if(heap!=null){
                if(cold&&!heap.coopFreezeAllowed(owner))return false;
                if(fire)for(Item item:heap.items)if(item instanceof Bomb)return false;
            }
            if(fire||electric)for(int step:PathFinder.NEIGHBOURS4){
                int next=cell+step;
                if(floor.insideMap(next)&&!seen[next]&&(fire?floor.flamable[next]:floor.water[next])){
                    seen[next]=true;pending.add(next);
                }
            }
        }
        // Primary Shocking weapon proc can arc recursively through actors
        // outside the cone. Compute the original potential chain without
        // buffing or damaging anyone, and reject unreviewed targets.
        Char primary=Actor.findChar(dst);
        if(electric&&safeCoopVictim(owner,primary)&&!owner.isCharmedBy(primary)&&owner.canAttackWithAbility(primary)){
            ArrayList<Char> affected=new ArrayList<>();
            Shocking.arc(owner,primary,2,affected,new ArrayList<Lightning.Arc>());
            for(Char ch:affected)if(ch instanceof NPC||ch instanceof Mimic||Char.hasProp(ch,Char.Property.BOSS)
                    ||Char.hasProp(ch,Char.Property.BOSS_MINION))return false;
        }
        return true;
    }

    /** Primary native procs also act on witnesses outside the cone. Check
     * the complete original candidate domain before any irreversible attack. */
    private static boolean safeCoopWitnessEffects(Hero owner,int dst,Weapon.Enchantment ench){
        if(!(ench instanceof Annoying||ench instanceof Dazzling||ench instanceof Eldritch))return true;
        Char primary=Actor.findChar(dst);
        if(!safeCoopVictim(owner,primary)||owner.isCharmedBy(primary)||!owner.canAttackWithAbility(primary))return true;
        if(ench instanceof Annoying){
            for(Mob mob:Dungeon.level.mobs.toArray(new Mob[0]))if(mob.isAlive()&&mob.alignment==Char.Alignment.ENEMY
                    &&(mob instanceof NPC||mob instanceof Mimic||Char.hasProp(mob,Char.Property.BOSS)||Char.hasProp(mob,Char.Property.BOSS_MINION)))return false;
            return true;
        }
        for(Char ch:Actor.chars()){
            if(!ch.isAlive()||ch==owner||!(ch instanceof NPC||ch instanceof Mimic
                    ||Char.hasProp(ch,Char.Property.BOSS)||Char.hasProp(ch,Char.Property.BOSS_MINION)))continue;
            if(ch.fieldOfView!=null&&dst<ch.fieldOfView.length){
                if(ench instanceof Dazzling&&ch.fieldOfView[dst])return false;
                if(ench instanceof Eldritch&&ch!=primary&&ch.alignment!=owner.alignment
                    &&(ch.fieldOfView[dst]||owner.pos<ch.fieldOfView.length&&ch.fieldOfView[owner.pos]))return false;
            }
        }
        return true;
    }

    /** Native loot or conversion can produce a physical drop at the victim.
     * Do not begin an irreversible strike if that drop may be redirected or
     * trigger an unaudited hazard. The same preflight is used for both seats. */
    private static boolean safeCoopLootEffects(Hero owner,int dst,ConeAOE cone){
        Level floor=Dungeon.level;
        for(Char ch:Actor.chars())if(ch instanceof Mob&&safeCoopVictim(owner,ch)&&(ch.pos==dst||cone.cells.contains(ch.pos))){
            int cell=ch.pos;
            if(!floor.insideMap(cell)||floor.pit[cell]||floor.getTransition(cell)!=null||floor.plants.get(cell)!=null)return false;
            Trap trap=floor.traps.get(cell);if(trap!=null&&trap.active)return false;
            Heap heap=floor.heaps.get(cell);if(heap!=null&&heap.type!=Heap.Type.HEAP)return false;
        }
        return true;
    }

    /** Original Blooming mutates cone cells and may plant in the primary
     * weapon proc's full adjacent footprint. Reject unsafe terrain or
     * expanding an already burning connected domain before any debit. */
    private static boolean safeCoopBlooming(Hero owner,int dst,ConeAOE cone){
        Level floor=Dungeon.level;
        boolean[] possible=new boolean[floor.length()];
        for(int cell:cone.cells){
            if(!floor.insideMap(cell))continue;
            int t=floor.map[cell];
            if(t==Terrain.EMPTY||t==Terrain.EMPTY_DECO||t==Terrain.EMBERS||t==Terrain.GRASS)possible[cell]=true;
        }
        Char primary=Actor.findChar(dst);
        if(safeCoopVictim(owner,primary)&&!owner.isCharmedBy(primary)&&owner.canAttackWithAbility(primary)){
            for(int step:PathFinder.NEIGHBOURS9){
                int cell=dst+step;
                if(cell<0||cell>=floor.length())return false;
                int t=floor.map[cell];
                if(t==Terrain.EMPTY||t==Terrain.EMPTY_DECO||t==Terrain.EMBERS||t==Terrain.GRASS||t==Terrain.FURROWED_GRASS)
                    possible[cell]=true;
            }
        }
        return safeCoopBloomingDomain(possible);
    }
    /** ForestFire seeds every cell, so future Regrowth grass and the
     * complete native cardinal fire reach must be settled before debit.
     * No random destinations are filtered or drawn again. */
    public static boolean coopForestDomainAllowed(Hero owner,Iterable<Integer> fireSeeds){
        Level floor=Dungeon.level;
        if(!com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap.coopOrdinarySummonFloor())return false;
        // The entire floor becomes a new cloud. Reject existing mixed
        // environmental sources instead of falsely proving ownership.
        Blob grass=floor.blobs.get(Regrowth.class),fire=floor.blobs.get(Fire.class);
        if(grass!=null&&grass.volume>0||fire!=null&&fire.volume>0)return false;
        for(Char ch:Actor.chars())if(ch.isAlive()&&ch.buff(Burning.class)!=null)return false;
        boolean[] growth=new boolean[floor.length()];
        for(int cell=0;cell<floor.length();cell++)if(floor.insideMap(cell)&&!floor.solid[cell]){
            int t=floor.map[cell];
            growth[cell]=t==Terrain.EMPTY||t==Terrain.EMPTY_DECO||t==Terrain.EMBERS
                    ||(t==Terrain.GRASS||t==Terrain.FURROWED_GRASS)&&floor.plants.get(cell)==null;
        }
        if(!safeCoopBloomingDomain(growth))return false;
        ArrayList<Integer> domain=new ArrayList<>();ArrayDeque<Integer> pending=new ArrayDeque<>();
        boolean[] seen=new boolean[floor.length()];
        for(int cell:fireSeeds){
            if(!floor.insideMap(cell)||!floor.passable[cell])return false;
            if(!seen[cell]){seen[cell]=true;pending.add(cell);}
        }
        while(!pending.isEmpty()){
            int cell=pending.remove();
            domain.add(cell);
            for(int step:PathFinder.NEIGHBOURS4){
                int n=cell+step;
                if(floor.insideMap(n)&&!seen[n]&&(floor.flamable[n]||growth[n])){
                    seen[n]=true;pending.add(n);
                }
            }
        }
        return safeCoopCellEffects(owner,-1,domain,new Blazing());
    }

    private static boolean safeCoopBloomingDomain(boolean[] possible){
        Level floor=Dungeon.level;
        ArrayDeque<Integer> pending=new ArrayDeque<>();
        boolean[] seen=new boolean[floor.length()];
        for(int cell=0;cell<possible.length;cell++)if(possible[cell]){
            if(!floor.insideMap(cell)||floor.pit[cell]||floor.getTransition(cell)!=null||floor.plants.get(cell)!=null)return false;
            Trap trap=floor.traps.get(cell);if(trap!=null&&trap.active)return false;
            Char ch=Actor.findChar(cell);
            if(ch!=null&&ch.isAlive()&&(ch instanceof NPC||ch instanceof Mimic||Char.hasProp(ch,Char.Property.BOSS)
                    ||Char.hasProp(ch,Char.Property.BOSS_MINION)||ch.buff(Burning.class)!=null))return false;
            seen[cell]=true;pending.add(cell);
        }
        // Fire's native propagation follows contiguous flammable cells.
        // Changing its already-audited reach mid-burn can introduce an
        // unreviewed secondary heap/plant/actor. Reject only connected fire.
        Fire fire=(Fire)floor.blobs.get(Fire.class);
        if(fire!=null&&fire.volume>0&&fire.cur!=null){
            while(!pending.isEmpty()){
                int cell=pending.remove();
                if(fire.cur[cell]>0)return false;
                for(int step:PathFinder.NEIGHBOURS4){
                    int next=cell+step;
                    if(!floor.insideMap(next))continue;
                    if(fire.cur[next]>0)return false;
                    if(!seen[next]&&(floor.flamable[next]||possible[next])){
                        seen[next]=true;pending.add(next);
                    }
                }
            }
        }
        return true;
    }
    public static boolean canAimForCoop(Hero owner,int dst){return coopCone(owner,dst)!=null;}
    // Exact, non-persistent scope for the original crown's physical primary
    // attack. Ordinary weapon attacks retain native unattributed self-cost;
    // another actor, a copied weapon, or a later attack cannot borrow this.
    private transient Hero coopSacrificialPrimaryOwner;
    private transient Weapon coopSacrificialPrimaryWeapon;
    public static boolean isCoopSacrificialPrimary(Char attacker,Weapon weapon){
        CoopParty party=CoopParty.active();
        if(!(attacker instanceof Hero)||party==null||!party.contains(attacker))return false;
        Hero owner=(Hero)attacker;
        if(!(owner.armorAbility instanceof ElementalStrike))return false;
        ElementalStrike strike=(ElementalStrike)owner.armorAbility;
        return strike.coopSacrificialPrimaryOwner==owner&&strike.coopSacrificialPrimaryWeapon==weapon
                &&owner.belongings.weapon()==weapon;
    }
    public boolean useForCoop(ClassArmor armor,Hero owner,int dst){
        CoopParty party=CoopParty.active();
        if(party==null||!party.contains(owner)||!Actor.isCurrentActor(owner)||owner.sprite!=null
                ||owner.armorAbility!=this||owner.belongings.armor!=armor||!party.canActivateArmorAbility(owner))return false;
        ConeAOE cone=coopCone(owner,dst);
        if(cone==null)return false;
        MeleeWeapon weapon=(MeleeWeapon)owner.belongings.weapon();
        Weapon.Enchantment ench=weapon.enchantment;
        if(ench instanceof Sweeping)return useSweepingForCoop(armor,owner,dst,cone,weapon);
        Char enemy=Actor.findChar(dst);
        if(!safeCoopVictim(owner,enemy)||owner.isCharmedBy(enemy)||!owner.canAttackWithAbility(enemy))enemy=null;
        float cost=chargeUse(owner);
        armor.charge-=cost;
        Talent.onArmorAbility(owner,cost);
        armor.updateQuickslot();
        owner.busy();
        // Shared original pre-attack function; neither seat ever swaps Dungeon.hero.
        preAttackEffect(cone,owner,ench);
        if(enemy!=null){
            oldEnemyPos=enemy.pos;
            if(ench instanceof Sacrificial){
                coopSacrificialPrimaryOwner=owner;
                coopSacrificialPrimaryWeapon=weapon;
            }
            try{
                owner.attack(enemy,1,0,Char.INFINITE_ACCURACY);
            }finally{
                coopSacrificialPrimaryOwner=null;
                coopSacrificialPrimaryWeapon=null;
            }
        }
        perCellEffect(cone,owner,ench);
        perCharEffect(cone,owner,enemy,ench,weapon);
        Invisibility.dispel(owner);
        party.refreshVision();
        owner.spendAndNext(owner.attackDelay());
        return true;
    }

    /** Native Sweeping reactivates on a killed physical primary. Settle
     * each actual native cone synchronously on the same actor turn, never
     * substitute a doubled harm roll or charge another player's clock.
     * In solo the previous callback schedules activate() (including its
     * charge and Talent hook), refunds the replay charge, then the next
     * callback performs the second physical/per-cell/per-char effects. */
    private boolean useSweepingForCoop(ClassArmor armor,Hero owner,int dst,ConeAOE first,MeleeWeapon weapon){
        CoopParty party=CoopParty.active();
        ConeAOE cone=first;
        boolean replay=false;
        java.util.HashSet<Char> killedPrimaries=new java.util.HashSet<>();
        while(cone!=null){
            float cost=chargeUse(owner);
            armor.charge-=cost;
            Talent.onArmorAbility(owner,cost);
            armor.updateQuickslot();
            if(replay)armor.charge+=chargeUse(owner);
            owner.busy();
            Char enemy=Actor.findChar(dst);
            if(!safeCoopVictim(owner,enemy)||owner.isCharmedBy(enemy)||!owner.canAttackWithAbility(enemy))enemy=null;
            preAttackEffect(cone,owner,weapon.enchantment);
            boolean again=false;
            if(enemy!=null){
                oldEnemyPos=enemy.pos;
                owner.attack(enemy,1,0,Char.INFINITE_ACCURACY);
                again=!enemy.isAlive()&&killedPrimaries.add(enemy);
            }
            perCellEffect(cone,owner,weapon.enchantment);
            perCharEffect(cone,owner,enemy,weapon.enchantment,weapon);
            Invisibility.dispel(owner);
            if(!again)break;
            party.refreshVision();
            // The original reactivation is not a fresh user-target request.
            // Recompute from the real position/world after that kill, while
            // retaining the safe native actor boundary for newly created cells.
            cone=coopCone(owner,dst,true);
            replay=true;
        }
        party.refreshVision();
        owner.spendAndNext(owner.attackDelay());
        return true;
    }

	//effects that trigger before the attack
	private void preAttackEffect(ConeAOE cone, Hero hero, Weapon.Enchantment ench){

		int targetsHit = 0;
		for (Char ch : Actor.chars()){
			if (ch.alignment == Char.Alignment.ENEMY && cone.cells.contains(ch.pos)){
				targetsHit++;
			}
		}

		if (hero.hasTalent(Talent.DIRECTED_POWER)){
			float enchBoost = 0.30f * targetsHit * hero.pointsInTalent(Talent.DIRECTED_POWER);
			Buff.affect(hero, DirectedPowerTracker.class, 0f).enchBoost = enchBoost;
		}

		float powerMulti = 1f + 0.30f*hero.pointsInTalent(Talent.STRIKING_FORCE);

		//*** Kinetic ***
		if (ench instanceof Kinetic){
			if (hero.buff(Kinetic.ConservedDamage.class) != null) {
				storedKineticDamage = hero.buff(Kinetic.ConservedDamage.class).damageBonus();
			}

		//*** Blocking ***
		} else if (ench instanceof Blocking){
			if (targetsHit > 0){
				int shield = Math.round(Math.round(6f*targetsHit*powerMulti));
				Buff.affect(hero, Barrier.class).setShield(Math.round(6f*targetsHit*powerMulti));
				if(hero.sprite!=null)hero.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(shield), FloatingText.SHIELDING);
			}

		//*** Vampiric ***
		} else if (ench instanceof Vampiric){
			if (targetsHit > 0){
				int heal = Math.round(2.5f*targetsHit*powerMulti);
                hero.heal(heal);

			}

		//*** Sacrificial ***
		} else if (ench instanceof Sacrificial) {
			if(CoopParty.active()==null)Buff.affect(hero, Bleeding.class).set(10 * powerMulti);
            else Buff.affect(hero,Bleeding.class).setFromCast(10f*powerMulti,null,hero);
		}



	}

	public static class DirectedPowerTracker extends FlavourBuff{
		public float enchBoost = 0f;
        @Override public void storeInBundle(Bundle b){super.storeInBundle(b);b.put("ench_boost",enchBoost);}
        @Override public void restoreFromBundle(Bundle b){super.restoreFromBundle(b);enchBoost=b.getFloat("ench_boost");}
	}

	public static class ElementalStrikeLuckyTracker extends Buff{};

	private int storedKineticDamage = 0;

	public static class ElementalStrikeFurrowCounter extends CounterBuff{{revivePersists = true;}};

	//effects that affect the cells of the environment themselves
	private void perCellEffect(ConeAOE cone, Hero hero, Weapon.Enchantment ench){

		int targetsHit = 0;
		for (Char ch : Actor.chars()){
			if (ch.alignment == Char.Alignment.ENEMY && cone.cells.contains(ch.pos)){
				targetsHit++;
			}
		}

		float powerMulti = 1f + 0.30f*hero.pointsInTalent(Talent.STRIKING_FORCE);

		//*** Blazing ***
		if (ench instanceof Blazing){
			for (int cell : cone.cells) {
				GameScene.add(CoopParty.active()==null ? Blob.seed(cell, Math.round(8 * powerMulti), Fire.class)
                        : Fire.seedFromCast(cell, Math.round(8 * powerMulti), hero));
			}

		//*** Chilling ***
		} else if (ench instanceof Chilling){
			for (int cell : cone.cells) {
				GameScene.add(CoopParty.active()==null ? Blob.seed(cell, Math.round(8 * powerMulti), Freezing.class)
                        : Freezing.seedFromElementalCast(cell, Math.round(8 * powerMulti), hero));
			}

		//*** Shocking ***
		} else if (ench instanceof Shocking){
			for (int cell : cone.cells) {
				GameScene.add(CoopParty.active()==null ? Blob.seed(cell, Math.round(8 * powerMulti), Electricity.class)
                        : Electricity.seedFromCast(cell, Math.round(8 * powerMulti), hero));
			}

		//*** Blooming ***
		} else if (ench instanceof Blooming){
			ArrayList<Integer> cells = new ArrayList<>(cone.cells);
			Random.shuffle(cells);
			int grassToPlace = Math.round(8*powerMulti);

			//start spawning furrowed grass if exp is not being gained
			// each hero level is worth 20 normal uses, but just 5 if no enemies are present
			// cap of 40/10 uses
			int highGrassType = Terrain.HIGH_GRASS;
            Hero grower=CoopParty.active()==null?Dungeon.hero:hero;
			if (Buff.affect(grower, ElementalStrikeFurrowCounter.class).count() >= 40){
				highGrassType = Terrain.FURROWED_GRASS;
			} else {
				if (grower.visibleEnemies() == 0 && targetsHit == 0) {
					Buff.count(grower, ElementalStrikeFurrowCounter.class, 4f);
				} else {
					Buff.count(grower, ElementalStrikeFurrowCounter.class, 1f);
				}
			}

			for (int cell : cells) {
				int terr = Dungeon.level.map[cell];
				if (terr == Terrain.EMPTY || terr == Terrain.EMBERS || terr == Terrain.EMPTY_DECO ||
						terr == Terrain.GRASS) {
					if (grassToPlace > 0
							&& !Char.hasProp(Actor.findChar(cell), Char.Property.IMMOVABLE)
							&& Dungeon.level.plants.get(cell) == null){
						Level.set(cell, highGrassType);
						grassToPlace--;
					} else {
						Level.set(cell, Terrain.GRASS);
					}
					GameScene.updateMap( cell );
				}
			}
			if(CoopParty.active()==null)Dungeon.observe();
            else CoopParty.active().refreshVision();

		//*** Pressurized ***
		} else if (ench instanceof Pressurized){
			for (int cell : cone.cells) {
				if (Random.Float() < powerMulti / 2f && Dungeon.level != null) {
					if(CoopParty.active()==null)Splash.at(cell, 0x5bc1e3, 5);
					Dungeon.level.setCellToWater(true, cell);
				}
			}
		}
	}

	private int oldEnemyPos;

	//effects that affect the characters within the cone AOE
	private void perCharEffect(ConeAOE cone, Hero hero, Char primaryTarget, Weapon.Enchantment ench, Weapon sourceWeapon) {

		float powerMulti = 1f + 0.30f * hero.pointsInTalent(Talent.STRIKING_FORCE);

		ArrayList<Char> affected = new ArrayList<>();

		for (Char ch : Actor.chars()) {
			if (cone.cells.contains(ch.pos)
                    &&(CoopParty.active()==null?ch.alignment!=Char.Alignment.ALLY:safeCoopVictim(hero,ch))) {
				affected.add(ch);
			}
		}

		//*** no enchantment ***
		if (ench == null) {
			for (Char ch : affected){
				ch.damageFromHeroCast(hero, Math.round(powerMulti* (CoopParty.active()==null?Hero.heroDamageIntRange(6,12):Hero.heroDamageIntRange(hero,6,12))), ElementalStrike.this, DamageTag.MAGICAL);
			}

		//*** Crystal ***
		} else if (ench instanceof Crystal) {
			for (Char ch : affected){
                if(CoopParty.active()==null)Crystal.applyElementalStrike(sourceWeapon,ch,primaryTarget,powerMulti);
                else Crystal.applyElementalStrikeForCoop(hero,sourceWeapon,ch,primaryTarget,powerMulti);
            }

		//*** Kinetic ***
		} else if (ench instanceof Kinetic){
			if (storedKineticDamage > 0) {
				for (Char ch : affected) {
					if (ch != primaryTarget) {
						ch.damageFromHeroCast(hero, Math.round(storedKineticDamage * 0.4f * powerMulti), ench, DamageTag.PHYSICAL);
					}
				}
				storedKineticDamage = 0;
			}
			//clear stored damage if there was no primary target
			if (primaryTarget == null && hero.buff(Kinetic.ConservedDamage.class) != null){
				hero.buff(Kinetic.ConservedDamage.class).detach();
			}

		//*** Blooming ***
		} else if (ench instanceof Blooming){
			for (Char ch : affected){
				if(CoopParty.active()!=null)CoopParty.active().noteFriendlyAction(hero,ch);
				Buff.affect(ch, Roots.class, Math.round(6f*powerMulti));
			}

		//*** Elastic ***
		} else if (ench instanceof Elastic){

			//sorts affected from furthest to closest
			Collections.sort(affected, new Comparator<Char>() {
				@Override
				public int compare(Char a, Char b) {
					return Dungeon.level.distance(hero.pos, a.pos) - Dungeon.level.distance(hero.pos, b.pos);
				}
			});

			for (Char ch : affected){
				if (ch == primaryTarget && oldEnemyPos != primaryTarget.pos) continue;

				Ballistica aim = new Ballistica(hero.pos, ch.pos, Ballistica.WONT_STOP);
				int knockback = Math.round(5*powerMulti);
                Ballistica trajectory=new Ballistica(ch.pos,aim.collisionPos,Ballistica.MAGIC_BOLT);
                if(CoopParty.active()!=null)
                    WandOfBlastWave.throwCharForEnchantment(hero,ch,trajectory,knockback,true,ElementalStrike.this);
                else WandOfBlastWave.throwChar(ch,trajectory,knockback,true,true,ElementalStrike.this);
			}

		//*** Lucky ***
		} else if (ench instanceof Lucky){
			for (Char ch : affected){
				if (ch.alignment == Char.Alignment.ENEMY
						&& Random.Float() < 0.125f*powerMulti
						&& ch.buff(ElementalStrikeLuckyTracker.class) == null) {
					Dungeon.level.dropAndAnimate(Lucky.genLoot(),ch.pos);
                    if(ch.sprite!=null)Lucky.showFlare(ch.sprite);
					Buff.affect(ch, ElementalStrikeLuckyTracker.class);
				}
			}

		//*** Projecting ***
		} else if (ench instanceof Projecting){
			for (Char ch : affected){
				if (ch != primaryTarget) {
					ch.damageFromHeroCast(hero, Math.round(hero.damageRoll() * 0.3f * powerMulti), ench, DamageTag.PHYSICAL);
				}
			}

		//*** Unstable ***
		} else if (ench instanceof Unstable){
			KindOfWeapon w = hero.belongings.weapon();
			if (w instanceof Weapon) {
				for (Char ch : affected){
					if (ch != primaryTarget) {
                        if(CoopParty.active()!=null)CoopParty.active().noteFriendlyAction(hero,ch);
						ench.proc((Weapon) w, hero, ch, w.damageRoll(hero));
					}
				}
			}

		//*** Venomous ***
		} else if (ench instanceof Venomous){
			for (Char ch : affected){
				if (ch != primaryTarget){
					Poison poison = ch.buff(Poison.class);
					if (poison == null){
						poison = Buff.affect(ch, Poison.class);
						if (poison != null){
							poison.delay(3f);
							poison = ch.buff(Poison.class);
						}
					}
					if (poison != null){
						if(CoopParty.active()==null)poison.extend(10f*powerMulti);
                        else{
                            CoopParty.active().noteFriendlyAction(hero,ch);
                            poison.extendFromCast(10f*powerMulti,hero);
                        }
					}
				}
			}

		//*** Vorpal ***
		} else if (ench instanceof Vorpal){
			for (Char ch : affected){
				if (ch != primaryTarget && !ch.isImmune(Bleeding.class)){
					if(CoopParty.active()==null)Buff.affect(ch, Bleeding.class).set(10f*powerMulti, Vorpal.class);
                    else{
                        CoopParty.active().noteFriendlyAction(hero,ch);
                        Buff.affect(ch,Bleeding.class).setFromCast(10f*powerMulti,Vorpal.class,hero);
                    }
				}
			}

		//*** Eldritch ***
		} else if (ench instanceof Eldritch){
			for (Char ch : affected){
				if(CoopParty.active()!=null)CoopParty.active().noteFriendlyAction(hero,ch);
                Terror terror = Buff.affect(ch, Terror.class, 10f*powerMulti);
				if (terror != null){
					terror.object = hero.id();
				}
			}

		//*** Wondrous ***
		} else if (ench instanceof Wondrous){
			boolean positiveOnly = Random.Float() < (CoopParty.active()==null?WondrousResin.positiveCurseEffectChance():WondrousResin.positiveCurseEffectChance(hero));
			for (Char ch : affected){
				if (Random.Float() < powerMulti / 2f){
                    if(CoopParty.active()!=null){
                        CursedWand.applyElementalWondrous(hero,ch,positiveOnly);
                        continue;
                    }
					Ballistica aim = new Ballistica(hero.pos, ch.pos, Ballistica.STOP_TARGET);
					if (ch.sprite != null){
						ch.sprite.emitter().burst(RainbowParticle.BURST, 25);
					}
					CursedWand.CursedEffect effect = CursedWand.randomValidEffect(null, hero, aim, positiveOnly);
					if (effect != null){
						effect.effect(null, hero, aim, positiveOnly);
					}
				}
			}

		//*** Pressurized ***
		} else if (ench instanceof Pressurized){
			Collections.sort(affected, new Comparator<Char>() {
				@Override
				public int compare(Char a, Char b) {
					return Dungeon.level.distance(hero.pos, a.pos) - Dungeon.level.distance(hero.pos, b.pos);
				}
			});
			for (Char ch : affected){
				if (ch == primaryTarget && oldEnemyPos != primaryTarget.pos) continue;
				Ballistica aim = new Ballistica(hero.pos, ch.pos, Ballistica.WONT_STOP);
				int knockback = Math.round(2f*powerMulti);
                Ballistica trajectory=new Ballistica(ch.pos,aim.collisionPos,Ballistica.MAGIC_BOLT);
                if(CoopParty.active()!=null)
                    WandOfBlastWave.throwCharForEnchantment(hero,ch,trajectory,knockback,true,ElementalStrike.this);
                else WandOfBlastWave.throwChar(ch,trajectory,knockback,true,true,ElementalStrike.this);
			}

		//*** Corrupting ***
		} else if (ench instanceof Corrupting){
			for (Char ch : affected){
				if (ch != primaryTarget
						&& !ch.isImmune(Corruption.class)
						&& ch.buff(Corruption.class) == null
						&& ch instanceof Mob
						&& ch.isAlive()) {
					float hpMissing = 1f - (ch.HP / (float)ch.HT);
					float chance = 0.05f + 0.2f*hpMissing; //5-25%
					if (Random.Float() < chance*powerMulti){
						Corruption.corruptionHeal(ch);
						AllyBuff.affectAndLoot((Mob) ch, hero, Corruption.class);
					}
				}
			}

		//*** Grim ***
		} else if (ench instanceof Grim){
			for (Char ch : affected){
				if (ch != primaryTarget) {
					float hpMissing = 1f - (ch.HP / (float)ch.HT);
					float chance = 0.06f + 0.24f*hpMissing; //6-30%
					if (Random.Float() < chance*powerMulti){
						ch.damageFromHeroCast(hero, ch.HP, Grim.class, DamageTag.MAGICAL);
						if(ch.sprite!=null)ch.sprite.emitter().burst( ShadowParticle.UP, 5 );
					}
				}
			}

		//*** Annoying ***
		} else if (ench instanceof Annoying){
			for (Char ch : affected){
				if (Random.Float() < 0.2f*powerMulti){
					//TODO totally should add a bit of dialogue here
                    if(CoopParty.active()!=null)CoopParty.active().noteFriendlyAction(hero,ch);
					Buff.affect(ch, Amok.class, 6f);
				}
			}

		//*** Displacing ***
		} else if (ench instanceof Displacing){
			for (Char ch : affected){
				if (Random.Float() < 0.5f*powerMulti){
					int oldpos = ch.pos;
					boolean moved=CoopParty.active()==null?ScrollOfTeleportation.teleportChar(ch):
                            ScrollOfTeleportation.teleportDisplacedForCoop(hero,ch);
                    if (moved){
						if (CoopParty.active()==null&&Dungeon.level.heroFOV[oldpos]) {
							CellEmitter.get( oldpos ).start( Speck.factory( Speck.LIGHT ), 0.2f, 3 );
						}

						if (ch instanceof Mob && ((Mob) ch).state == ((Mob) ch).HUNTING){
							((Mob) ch).state = ((Mob) ch).WANDERING;
						}
					}
				}
			}

		//*** Dazzling ***
		} else if (ench instanceof Dazzling){
			for (Char ch : affected){
				if (Random.Float() < 0.5f*powerMulti){
					if(CoopParty.active()!=null)CoopParty.active().noteFriendlyAction(hero,ch);
                    Buff.affect(ch, Blindness.class, 6f);
				}
			}

		//*** Explosive ***
		} else if (ench instanceof Explosive){
			if (Random.Float() < 0.5f*powerMulti){
				Char exploding = Random.element(affected);
                if(exploding!=null){
                    Bomb.ConjuredBomb bomb=new Bomb.ConjuredBomb();
                    if(CoopParty.active()==null)bomb.explode(exploding.pos);
                    else if(safeCoopExplosionCenter(exploding.pos))bomb.explodeForCoop(hero,exploding.pos);
                }
			}

		//*** Sacrificial ***
		} else if (ench instanceof Sacrificial){
			for (Char ch : affected){
				if(CoopParty.active()==null)Buff.affect(ch, Bleeding.class).set(12f*powerMulti);
                else{
                    CoopParty.active().noteFriendlyAction(hero,ch);
                    Buff.affect(ch,Bleeding.class).setFromCast(12f*powerMulti,null,hero);
                }
			}

		//*** Wayward ***
		} else if (ench instanceof Wayward){
			for (Char ch : affected){
				if (Random.Float() < 0.5f*powerMulti){
					if(CoopParty.active()!=null)CoopParty.active().noteFriendlyAction(hero,ch);
					Buff.affect(ch, Hex.class, 6f);
				}
			}

		//*** Polarized ***
		} else if (ench instanceof Polarized){
			for (Char ch : affected){
				if (Random.Float() < 0.5f*powerMulti){
					ch.damageFromHeroCast(hero, (CoopParty.active()==null?Hero.heroDamageIntRange(24,36):Hero.heroDamageIntRange(hero,24,36)), ElementalStrike.this, DamageTag.MAGICAL);
				}
			}

		//*** Friendly ***
		} else if (ench instanceof Friendly){
			for (Char ch : affected){
				if (Random.Float() < 0.5f*powerMulti){
					if(CoopParty.active()!=null)CoopParty.active().noteFriendlyAction(hero,ch);
                    Buff.affect(ch, Charm.class, 6f).object = hero.id();
				}
			}
			//*** Heavy ***
		}else if (ench instanceof Heavy){
			for (Char ch : affected){
				if (Random.Float() < 0.5f*powerMulti){
					if(CoopParty.active()!=null)CoopParty.active().noteFriendlyAction(hero,ch);
					Buff.affect(ch, Weakness.class, 6f);
				}
			}
		}
			//*** Sweeping ***
		else if (ench instanceof Sweeping) {
			for (Char ch : affected) {
				ch.damageFromHeroCast(hero, Math.round(powerMulti * (CoopParty.active()==null?Hero.heroDamageIntRange(6,12):Hero.heroDamageIntRange(hero,6,12))), ench, DamageTag.PHYSICAL);
			}
		}else if (ench instanceof CorrosionEnchanted){
            for (Char ch : affected){
                if(CoopParty.active()==null)Buff.affect(ch, Corrosion.class).set(6f*powerMulti, (int)(2*powerMulti), null);
                else{
                    CoopParty.active().noteFriendlyAction(hero,ch);
                    Buff.affect(ch,Corrosion.class).set(6f*powerMulti,(int)(2*powerMulti),null,0,false,hero.id());
                }
            }
        }


	}

	@Override
	public String desc() {
		String desc = Messages.get(this, "desc");
		if (Game.scene() instanceof GameScene){
			KindOfWeapon w = Dungeon.hero.belongings.weapon();
			if (w instanceof MeleeWeapon && ((MeleeWeapon) w).enchantment != null){
				desc += "\n\n" + Messages.get(((MeleeWeapon) w).enchantment, "elestrike_desc");
			} else {
				desc += "\n\n" + Messages.get(this, "generic_desc");
			}
		} else {
			desc += "\n\n" + Messages.get(this, "generic_desc");
		}
		desc += "\n\n" + Messages.get(this, "cost", (int)baseChargeUse);
		return desc;
	}

	@Override
	public int icon() {
		return HeroIcon.ELEMENTAL_STRIKE;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.ELEMENTAL_REACH, Talent.STRIKING_FORCE, Talent.DIRECTED_POWER, Talent.HEROIC_ENERGY};
	}

}
