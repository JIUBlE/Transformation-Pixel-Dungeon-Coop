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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;


import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;
import static com.shatteredpixel.shatteredpixeldungeon.actors.Char.Property.BOSS;
import static com.shatteredpixel.shatteredpixeldungeon.actors.Char.Property.BOSS_MINION;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifeLink;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Resurrection;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ElmoParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.ScrollOfSublimation;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LloydsBeacon;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.KingSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.HashSet;

public class DwarfKing extends Mob implements Char.DeathListener {
    private static boolean coop(){return CoopParty.active()!=null;}
    public int coopPhase(){return phase;}
    public int coopSummonsMade(){return summonsMade;}
    public int[] coopSummoningCells(){
        return buffs(Summoning.class).stream().mapToInt(Summoning::getPos).sorted().toArray();
    }
    public int coopDeferredDamage(){
        CoopDeferred deferred=buff(CoopDeferred.class);
        return deferred==null?0:deferred.getDamage();
    }
    @Override public void onCharDied(Char deceased){}
    @Override public void onCharDeath(Char deceased,Char.DeathContext death){
        if(!coop()||phase!=2||deathCleanupStarted||!death.combat)return;
        KingDamager damager=deceased.buff(KingDamager.class);
        if(damager!=null)damager.rememberCredit(death.responsible!=null?death.responsible:
                CoopParty.active().combatStats().originFor(deceased,death.cause));
    }

    private boolean coopFree(int cell,Char mover){
        return ((CityBossLevel)Dungeon.level).coopArenaCell(cell)&&Dungeon.level.passable[cell]
                &&!Dungeon.level.pit[cell]&&(Actor.findChar(cell)==null||Actor.findChar(cell)==mover)
                &&(!Char.hasProp(mover,Property.LARGE)||Dungeon.level.openSpace[cell]);
    }

    private void coopRetireSubjects(){
        HashSet<Mob> subjects=getSubjects();
        Ghoul.GhoulLifeLink.TeardownPlan plan=Ghoul.GhoulLifeLink.planTeardown(Dungeon.level,subjects,
                m->m instanceof DKGhoul||m instanceof DKMonk||m instanceof DKWarlock||m instanceof DKGolem);
        if(plan==null||!plan.commit())throw new IllegalStateException("Cannot retire native dwarf subjects");
        for(Mob mob:subjects)if(Actor.findById(mob.id())==mob)mob.destroyWithoutRewards();
        CoopParty.active().refreshVision();
    }

	{
		spriteClass = KingSprite.class;

		HP = HT = Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? 450 : 300;
		EXP = 40;
		defenseSkill = 22;

		properties.add(Property.BOSS);
		properties.add(Property.UNDEAD);
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 15, 25 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 26;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 10);
	}

	private int phase = 1;
	private int summonsMade = 0;
	private boolean deathCleanupStarted;

	private float summonCooldown = 0;
	private float abilityCooldown = 0;
	private final int MIN_COOLDOWN = Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? 8 : 10;
	private final int MAX_COOLDOWN = Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? 10 : 14;

	private int lastAbility = 0;
	private static final int NONE = 0;
	private static final int LINK = 1;
	private static final int TELE = 2;

	private static final String PHASE = "phase";
	private static final String SUMMONS_MADE = "summons_made";

	private static final String SUMMON_CD = "summon_cd";
	private static final String ABILITY_CD = "ability_cd";
	private static final String LAST_ABILITY = "last_ability";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put( PHASE, phase );
		bundle.put( SUMMONS_MADE, summonsMade );
		bundle.put( SUMMON_CD, summonCooldown );
		bundle.put( ABILITY_CD, abilityCooldown );
		bundle.put( LAST_ABILITY, lastAbility );
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		phase = bundle.getInt( PHASE );
		summonsMade = bundle.getInt( SUMMONS_MADE );
		summonCooldown = bundle.getFloat( SUMMON_CD );
		abilityCooldown = bundle.getFloat( ABILITY_CD );
		lastAbility = bundle.getInt( LAST_ABILITY );

		if (phase == 2) properties.add(Property.IMMOVABLE);

		BossHealthBar.assignBoss(this);
		if (phase == 3) BossHealthBar.bleed(true);
	}

	@Override
	protected boolean act() {
		if (pos == CityBossLevel.throne){
			throwItems();
		}

		if (phase == 1) {

			if (summonCooldown <= 0 && summonSubject(Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? 2 : 3)){
				summonsMade++;
				summonCooldown += Random.NormalIntRange(MIN_COOLDOWN, MAX_COOLDOWN);
			} else if (summonCooldown > 0){
				summonCooldown--;
			}

			if (paralysed > 0){
				spend(TICK);
				return true;
			}

			if (abilityCooldown <= 0){

				if (lastAbility == NONE) {
					//50/50 either ability
					lastAbility = Random.Int(2) == 0 ? LINK : TELE;
				} else if (lastAbility == LINK) {
					//more likely to use tele
					lastAbility = Random.Int(8) == 0 ? LINK : TELE;
				} else {
					//more likely to use link
					lastAbility = Random.Int(8) != 0 ? LINK : TELE;
				}

				if (lastAbility == LINK && lifeLinkSubject()){
					abilityCooldown += Random.NormalIntRange(MIN_COOLDOWN, MAX_COOLDOWN);
					spend(TICK);
					return true;
				} else if (teleportSubject()) {
					lastAbility = TELE;
					abilityCooldown += Random.NormalIntRange(MIN_COOLDOWN, MAX_COOLDOWN);
					spend(TICK);
					return true;
				}

			} else {
				abilityCooldown--;
			}

		} else if (phase == 2){

			if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES)){
				//challenge logic
				if (summonsMade < 6){
					if (summonsMade == 0) {
						if(sprite!=null)sprite.centerEmitter().start(Speck.factory(Speck.SCREAM), 0.4f, 2);
						if(!coop())Sample.INSTANCE.play(Assets.Sounds.CHALLENGE);
						yell(Messages.get(this, "wave_1"));
					}
					summonSubject(3, DKGhoul.class);
					summonSubject(3, DKGhoul.class);
					spend(3 * TICK);
					summonsMade += 2;
					return true;
				} else if (shielding() <= 300 && summonsMade < 12){
					if (summonsMade == 6) {
						if(sprite!=null)sprite.centerEmitter().start(Speck.factory(Speck.SCREAM), 0.4f, 2);
						if(!coop())Sample.INSTANCE.play(Assets.Sounds.CHALLENGE);
						yell(Messages.get(this, "wave_2"));
					}
					summonSubject(3, DKGhoul.class);
					summonSubject(3, DKGhoul.class);
					if (summonsMade == 6) {
						summonSubject(3, DKMonk.class);
					} else {
						summonSubject(3, DKWarlock.class);
					}
					summonsMade += 3;
					spend(3*TICK);
					return true;
				} else if (shielding() <= 150 && summonsMade < 18) {
					if (summonsMade == 12) {
						if(sprite!=null)sprite.centerEmitter().start(Speck.factory(Speck.SCREAM), 0.4f, 2);
						if(!coop())Sample.INSTANCE.play(Assets.Sounds.CHALLENGE);
						yell(Messages.get(this, "wave_3"));
						summonSubject(3, DKWarlock.class);
						summonSubject(3, DKMonk.class);
						summonSubject(3, DKGhoul.class);
						summonSubject(3, DKGhoul.class);
						summonsMade += 4;
						spend(3*TICK);
					} else {
						summonSubject(3, DKGolem.class);
						summonSubject(3, DKGolem.class);
						summonsMade += 2;
						spend(TICK);
					}
					return true;
				} else {
					int n = 0;
					for(Mob m:Dungeon.level.mobs.toArray( new Mob[0] )){
						if((m instanceof DKWarlock ) || (m instanceof DKMonk ) || (m instanceof DKGhoul ) || (m instanceof DKGolem )){
							n++;
						}
					}
					if(n==0){
						summonSubject(1, DKGhoul.class);
						spend(TICK);
						return true;
					}
					spend(TICK);
					return true;
				}
			} else {
				//non-challenge logic
				if (summonsMade < 4) {
					if (summonsMade == 0) {
						if(sprite!=null)sprite.centerEmitter().start(Speck.factory(Speck.SCREAM), 0.4f, 2);
						if(!coop())Sample.INSTANCE.play(Assets.Sounds.CHALLENGE);
						yell(Messages.get(this, "wave_1"));
					}
					summonSubject(3, DKGhoul.class);
					spend(3 * TICK);
					summonsMade++;
					return true;
				} else if (shielding() <= 200 && summonsMade < 8) {
					if (summonsMade == 4) {
						if(sprite!=null)sprite.centerEmitter().start(Speck.factory(Speck.SCREAM), 0.4f, 2);
						if(!coop())Sample.INSTANCE.play(Assets.Sounds.CHALLENGE);
						yell(Messages.get(this, "wave_2"));
					}
					if (summonsMade == 7) {
						summonSubject(3, Random.Int(2) == 0 ? DKMonk.class : DKWarlock.class);
					} else {
						summonSubject(3, DKGhoul.class);
					}
					summonsMade++;
					spend(TICK);
					return true;
				} else if (shielding() <= 100 && summonsMade < 12) {
					if(sprite!=null)sprite.centerEmitter().start(Speck.factory(Speck.SCREAM), 0.4f, 2);
					if(!coop())Sample.INSTANCE.play(Assets.Sounds.CHALLENGE);
					yell(Messages.get(this, "wave_3"));
					summonSubject(4, DKWarlock.class);
					summonSubject(4, DKMonk.class);
					summonSubject(4, DKGhoul.class);
					summonSubject(4, DKGhoul.class);
					summonsMade = 12;
					spend(TICK);
					return true;
				} else {
					int n = 0;
					for(Mob m:Dungeon.level.mobs.toArray( new Mob[0] )){
						if((m instanceof DKWarlock ) || (m instanceof DKMonk ) || (m instanceof DKGhoul ) || (m instanceof DKGolem )){
							n++;
						}
					}
					if(n==0){
						summonSubject(2, DKGhoul.class);
						spend(TICK);
						return true;
					}
					spend(TICK);
					return true;
				}
			}
		} else if (phase == 3 && buffs(Summoning.class).size() < 4){
			if (summonSubject(Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? 2 : 3)) summonsMade++;
		}

		return super.act();
	}

	static boolean shouldUseAnimationCallbacks(boolean animationsEnabled) {
		return animationsEnabled;
	}

	static boolean shouldResolveAttackSynchronously(boolean animationsEnabled) {
		return !shouldUseAnimationCallbacks(animationsEnabled);
	}

	@Override
	protected boolean doAttack(Char enemy) {
        if(coop())return super.doAttack(enemy);
		if (shouldResolveAttackSynchronously(SPDSettings.charAnimations())) {
			boolean hit = attack(enemy);
			completePhysicalAttack(enemy, hit);
			Invisibility.dispel(this);
			spend(attackDelay());
			return true;
		}
		return super.doAttack(enemy);
	}

	private boolean summonSubject( int delay ){
		if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES)) {
			//every 3rd summon is always a monk or warlock, otherwise ghoul
			//except every 9th summon, which is a golem!
			if (summonsMade % 3 == 2) {
				if (summonsMade % 9 == 8){
					return summonSubject(delay, DKGolem.class);
				} else {
					return summonSubject(delay, Random.Int(2) == 0 ? DKMonk.class : DKWarlock.class);
				}
			} else {
				return summonSubject(delay, DKGhoul.class);
			}

		} else {
			//every 4th summon is always a monk or warlock, otherwise ghoul
			if (summonsMade % 4 == 3) {
				return summonSubject(delay, Random.Int(2) == 0 ? DKMonk.class : DKWarlock.class);
			} else {
				return summonSubject(delay, DKGhoul.class);
			}
		}
	}

	private boolean summonSubject( int delay, Class<?extends Mob> type ){
		Summoning s = new Summoning();
		s.pos = ((CityBossLevel)Dungeon.level).getSummoningPos();
		if (s.pos == -1) return false;
		s.summon = type;
		s.delay = delay;
		s.attachTo(this);
		return true;
	}

	private void removeSubjectForPhaseChange(Mob mob) {
		if (SPDSettings.charAnimations()) {
			mob.die(null);
		} else {
			mob.destroy();
			if (mob.sprite != null) {
				mob.sprite.killAndErase();
			}
		}
	}

	boolean beginDeathCleanup() {
		if (deathCleanupStarted) return false;
		deathCleanupStarted = true;
		return true;
	}

	static boolean isActiveSubjectForCleanup(Mob mob) {
		return mob != null
				&& mob.isAlive()
				&& Char.hasProp(mob, BOSS_MINION)
				&& Actor.findById(mob.id()) == mob;
	}

	private HashSet<Mob> getSubjects(){
		HashSet<Mob> subjects = new HashSet<>();
		if (Dungeon.level == null) return subjects;
		for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])){
			if (m.alignment == alignment && isActiveSubjectForCleanup(m)
					&& (m instanceof Ghoul || m instanceof Monk || m instanceof Warlock || m instanceof Golem)){
				subjects.add(m);
			}
		}
		return subjects;
	}

	private boolean lifeLinkSubject(){
		Mob furthest = null;

		for (Mob m : getSubjects()){
			boolean alreadyLinked = false;
			for (LifeLink l : m.buffs(LifeLink.class)){
				if (l.object == id()) alreadyLinked = true;
			}
			if (!alreadyLinked) {
				if (furthest == null || Dungeon.level.distance(pos, furthest.pos) < Dungeon.level.distance(pos, m.pos)){
					furthest = m;
				}
			}
		}

		if (furthest != null) {
			Buff.append(furthest, LifeLink.class, 100f).object = id();
			Buff.append(this, LifeLink.class, 100f).object = furthest.id();
			yell(Messages.get(this, "lifelink_" + Random.IntRange(1, 2)));
			if(sprite!=null&&furthest.sprite!=null&&sprite.parent!=null)sprite.parent.add(new Beam.HealthRay(sprite.destinationCenter(), furthest.sprite.destinationCenter()));
			return true;

		}
		return false;
	}

	private boolean teleportSubject(){
		if (enemy == null||coop()&&CoopParty.active().incapacitated(enemy)) return false;

		Mob furthest = null;

		for (Mob m : getSubjects()){
			if (furthest == null || Dungeon.level.distance(pos, furthest.pos) < Dungeon.level.distance(pos, m.pos)){
				furthest = m;
			}
		}

		if (furthest != null){

			float bestDist;
			int bestPos = pos;

			Ballistica trajectory = new Ballistica(enemy.pos, pos, Ballistica.STOP_TARGET);
			int targetCell = trajectory.dist+1<trajectory.path.size()?trajectory.path.get(trajectory.dist+1):pos;
			//if the position opposite the direction of the hero is open, go there
			if (coop()?coopFree(targetCell,this):Actor.findChar(targetCell) == null && !Dungeon.level.solid[targetCell]){
				bestPos = targetCell;

			//Otherwise go to the neighbour cell that's open and is furthest
			} else {
				bestDist = Dungeon.level.trueDistance(pos, enemy.pos);

				for (int i : PathFinder.NEIGHBOURS8){
					if ((coop()?coopFree(pos+i,this):Actor.findChar(pos+i) == null&&!Dungeon.level.solid[pos+i])
							&& Dungeon.level.trueDistance(pos+i, enemy.pos) > bestDist){
						bestPos = pos+i;
						bestDist = Dungeon.level.trueDistance(pos+i, enemy.pos);
					}
				}
			}

			if (!coop()&&shouldUseAnimationCallbacks(SPDSettings.charAnimations())) {
				Actor.add(new Pushing(this, pos, bestPos));
			} else if (sprite != null) {
				sprite.interruptMotion();
				sprite.place(bestPos);
				sprite.idle();
			}
			if(coop()){if(pos!=bestPos)move(bestPos,false);}
            else {pos = bestPos;GameScene.sortMobSprites();}

			//find closest cell that's adjacent to enemy, place subject there
			bestDist = Dungeon.level.trueDistance(enemy.pos, pos);
			bestPos = enemy.pos;
			for (int i : PathFinder.NEIGHBOURS8){
				if ((coop()?coopFree(enemy.pos+i,furthest):Actor.findChar(enemy.pos+i) == null&&!Dungeon.level.solid[enemy.pos+i])
						&& Dungeon.level.trueDistance(enemy.pos+i, pos) < bestDist){
					bestPos = enemy.pos+i;
					bestDist = Dungeon.level.trueDistance(enemy.pos+i, pos);
				}
			}

			if (bestPos != enemy.pos){if(coop()){furthest.move(bestPos,false);CoopParty.active().refreshVision();}else ScrollOfTeleportation.appear(furthest, bestPos);}
			yell(Messages.get(this, "teleport_" + Random.IntRange(1, 2)));
			return true;
		}
		return false;
	}

	@Override
	public void notice() {
        if(coop()){BossHealthBar.assignBoss(this);return;}
		super.notice();
		if (!BossHealthBar.isAssigned()) {
			BossHealthBar.assignBoss(this);
            if(hero!=null && hero.heroClass== HeroClass.PRINCESS){
                yell(Messages.get(this, "notice1"));
            }else{
                yell(Messages.get(this, "notice"));
            }
			for (Char ch : Actor.chars()){
				if (ch instanceof DriedRose.GhostHero){
					((DriedRose.GhostHero) ch).sayBoss();
				}
			}
		}
	}

	@Override
	public boolean isInvulnerable(Class effect) {
		if (effect == KingDamager.class){
			return false;
		} else {
			return phase == 2 || super.isInvulnerable(effect);
		}
	}

    @Override
    protected int limitDamageHealthLoss(int amount,Object source){
        int loss=super.limitDamageHealthLoss(amount,source);
        if(!coop())return loss;
        if(phase==2)return 0;
        if(phase==1)return Math.min(loss,Math.max(0,HP-(Dungeon.isChallenged(Challenges.STRONGER_BOSSES)?100:50)));
        return loss;
    }

    private void coopDamage(int dmg,Object src,DamageTag... tags){
        if(deathCleanupStarted||!Dungeon.level.mobs.contains(this)||src==null)return;
        CoopParty party=CoopParty.active();
        if(src instanceof Hero&&party.contains((Hero)src)&&(!RingOfForce.fightingUnarmed((Hero)src)
                ||((Hero)src).buff(RingOfForce.Force.class)!=null)
                ||src instanceof Wand&&!(src instanceof WandOfLightning)||src instanceof ClericSpell)
            Statistics.qualifiedForBossChallengeBadge=false;
        if(isInvulnerable(src.getClass())){super.damage(dmg,src,tags);return;}
        boolean harsh=phase==1&&Dungeon.isChallenged(Challenges.STRONGER_BOSSES)&&Dungeon.isChallenged(Challenges.HARSH_ENVIRONMENT);
        if((phase==3||harsh)&&!(src instanceof Viscosity.DeferedDamage)){
            if(dmg>0){
                int slot=party.slotOf(party.combatStats().originFor(this,src));
                Buff.affect(this,CoopDeferred.class).prolongFor(dmg,slot);
            }
            return;
        }
        int before=HP,shieldBefore=shielding();
        super.damage(dmg,src,tags);
        int actual=Math.max(0,before-HP)+Math.max(0,shieldBefore-shielding());
        if(actual>0)party.extendBossLock(actual/(Dungeon.isChallenged(Challenges.STRONGER_BOSSES)?5f:3f));
        if(deathCleanupStarted)return;
        if(phase==1){
            int taken=before-HP;
            abilityCooldown-=taken/8f;summonCooldown-=taken/8f;
            int threshold=Dungeon.isChallenged(Challenges.STRONGER_BOSSES)?100:50;
            if(HP<=threshold){
                HP=threshold;
                CityBossLevel level=(CityBossLevel)Dungeon.level;
                int throneCell=level.coopFreeArenaCell(CityBossLevel.throne,this);
                if(throneCell<0)throw new IllegalStateException("No safe Dwarf King throne cell");
                if(throneCell!=pos)move(throneCell,false);
                phase=2;summonsMade=0;properties.add(Property.IMMOVABLE);
                Buff.affect(this,DKBarrior.class).setShield(HT);
                for(Summoning summon:buffs(Summoning.class))summon.detach();
                coopRetireSubjects();
                for(LifeLink link:buffs(LifeLink.class))link.detach();
                party.inputs().invalidateWorldInput();
            }
        }else if(phase==2&&shielding()==0){
            properties.remove(Property.IMMOVABLE);phase=3;summonsMade=1;
            BossHealthBar.bleed(true);party.inputs().invalidateWorldInput();
        }else if(phase==3&&before>20&&HP<20&&isAlive())yell(Messages.get(this,"losing"));
    }

	@Override
	public void damage(int dmg, Object src, DamageTag... damageTags) {
        if(coop()){coopDamage(dmg,src,damageTags);return;}
		//hero counts as unarmed if they aren't attacking with a weapon and aren't benefiting from force
		if (src == Dungeon.hero && (!RingOfForce.fightingUnarmed(Dungeon.hero) || Dungeon.hero.buff(RingOfForce.Force.class) != null)){
			Statistics.qualifiedForBossChallengeBadge = false;
		//Corrosion, corruption, and regrowth do no direct damage and so have their own custom logic
		//Transfusion damages DK and so doesn't need custom logic
		//Lightning has custom logic so that chaining it doesn't DQ for the badge
		} else if (src instanceof Wand && !(src instanceof WandOfLightning)){
			Statistics.qualifiedForBossChallengeBadge = false;
		//Only damage-dealing spells from the Cleric
		} else if (src instanceof ClericSpell){
			Statistics.qualifiedForBossChallengeBadge = false;
		}

		if (isInvulnerable(src.getClass())){
			super.damage(dmg, src, damageTags);
			return;
		} else if (phase == 3 && !(src instanceof Viscosity.DeferedDamage)){
			if (dmg >= 0) {
				Viscosity.DeferedDamage deferred = Buff.affect( this, Viscosity.DeferedDamage.class );
				deferred.prolong( dmg );

				sprite.showStatus( CharSprite.WARNING, Messages.get(Viscosity.class, "deferred", dmg) );
			}
			return;
		}else if(phase == 1 && !(src instanceof Viscosity.DeferedDamage) && Dungeon.isChallenged(Challenges.STRONGER_BOSSES) && Dungeon.isChallenged(Challenges.HARSH_ENVIRONMENT)){
			if (dmg >= 0) {
				Viscosity.DeferedDamage deferred = Buff.affect( this, Viscosity.DeferedDamage.class );
				deferred.prolong( dmg );

				sprite.showStatus( CharSprite.WARNING, Messages.get(Viscosity.class, "deferred", dmg) );
			}
			return;
		}
		int preHP = HP;
		super.damage(dmg, src, damageTags);

		LockedFloor lock = Dungeon.hero.buff(LockedFloor.class);
		if (lock != null && !isImmune(src.getClass()) && !isInvulnerable(src.getClass())){
			if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES))   lock.addTime(dmg/5f);
			else                                                    lock.addTime(dmg/3f);
		}

		if (phase == 1) {
			int dmgTaken = preHP - HP;
			abilityCooldown -= dmgTaken/8f;
			summonCooldown -= dmgTaken/8f;
			if (HP <= (Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? 100 : 50)) {
				HP = (Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? 100 : 50);
				sprite.showStatus(CharSprite.POSITIVE, Messages.get(this, "invulnerable"));
				ScrollOfTeleportation.appear(this, CityBossLevel.throne);
				properties.add(Property.IMMOVABLE);
				phase = 2;
				summonsMade = 0;
				sprite.idle();
				Buff.affect(this, DKBarrior.class).setShield(HT);
				for (Summoning s : buffs(Summoning.class)) {
					s.detach();
				}
				Bestiary.skipCountingEncounters = true;
				for (Mob m : getSubjects()) {
					removeSubjectForPhaseChange(m);
				}
				Bestiary.skipCountingEncounters = false;
				for (Buff b: buffs()){
					if (b instanceof LifeLink){
						b.detach();
					}
				}
			}
		} else if (phase == 2 && shielding() == 0) {
			properties.remove(Property.IMMOVABLE);
			phase = 3;
			summonsMade = 1; //monk/warlock on 3rd summon
			sprite.centerEmitter().start( Speck.factory( Speck.SCREAM ), 0.4f, 2 );
			Sample.INSTANCE.play( Assets.Sounds.CHALLENGE );
			yell(  Messages.get(this, "enraged", Dungeon.hero.name()) );
			BossHealthBar.bleed(true);
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					Music.INSTANCE.fadeOut(0.5f, new Callback() {
						@Override
						public void call() {
							Music.INSTANCE.play(Assets.Music.CITY_BOSS_FINALE, true);
						}
					});
				}
			});
		} else if (phase == 3 && preHP > 20 && HP < 20 && isAlive()){
			yell( Messages.get(this, "losing") );
		}
	}

	@Override
	public boolean isAlive() {
		return super.isAlive() || phase != 3;
	}

    private void coopDie(Object cause){
        if(phase!=3||HP>0||!Dungeon.level.mobs.contains(this)||!beginDeathCleanup())return;
        GameScene.bossSlain();
        super.die(cause);
        Heap heap=Dungeon.level.heaps.get(CityBossLevel.throne);
        if(heap!=null){for(Item item:new ArrayList<>(heap.items))Dungeon.level.drop(item,CityBossLevel.throne+Dungeon.level.width());heap.destroy();}
        int rewardCell=Dungeon.level.solid[pos]?pos+Dungeon.level.width():pos;
        if(!Dungeon.level.dropContentRewards(DwarfKing.class,rewardCell))Dungeon.level.drop(new KingsCrown(),rewardCell);
        if(!Statistics.subLimation[3]){Dungeon.level.drop(new ScrollOfSublimation().type("DWARFKING"),rewardCell);Statistics.subLimation[3]=true;}
        Badges.validateBossSlain(Badges.BossIdentity.DWARF_KING);Badges.validatePrincessUnlock();
        if(Statistics.qualifiedForBossChallengeBadge)Badges.validateBossChallengeCompleted();
        Statistics.bossScores[3]+=4000;
        Dungeon.level.unseal();
        if(!(Dungeon.isChallenged(Challenges.STRONGER_BOSSES)&&Dungeon.isChallenged(Challenges.EXTREME_ENVIRONMENT)))coopRetireSubjects();
        for(Hero member:CoopParty.active().heroes()){
            LloydsBeacon beacon=member.belongings.getItem(LloydsBeacon.class);
            if(beacon!=null)beacon.upgrade();
            Degrade degrade=member.buff(Degrade.class);if(degrade!=null)degrade.detach();
        }
        yell(Messages.get(this,"defeated"));
    }

	@Override
	public void die(Object cause) {
        if(coop()){coopDie(cause);return;}
		if (!beginDeathCleanup()) return;

		GameScene.bossSlain();

		super.die( cause );

		Heap h = Dungeon.level.heaps.get(CityBossLevel.throne);
		if (h != null) {
			for (Item i : h.items) {
				Dungeon.level.drop(i, CityBossLevel.throne + Dungeon.level.width());
			}
			h.destroy();
		}

		if (Dungeon.level.solid[pos]){
			if (!Dungeon.level.dropContentRewards(DwarfKing.class, pos + Dungeon.level.width())) {
				Dungeon.level.drop(new KingsCrown(), pos + Dungeon.level.width()).sprite.drop(pos);
			}
			if(!Statistics.subLimation[3]){
				Dungeon.level.drop(new ScrollOfSublimation().type("DWARFKING"), pos + Dungeon.level.width()).sprite.drop(pos);
				Statistics.subLimation[3] = true;
			}

		} else {
			if (!Dungeon.level.dropContentRewards(DwarfKing.class, pos)) {
				Dungeon.level.drop(new KingsCrown(), pos).sprite.drop();
			}
			if(!Statistics.subLimation[3]){
				Dungeon.level.drop( new ScrollOfSublimation().type("DWARFKING"), pos ).sprite.drop();
				Statistics.subLimation[3] = true;
			}
		}

		Badges.validateBossSlain(Badges.BossIdentity.DWARF_KING);
        Badges.validatePrincessUnlock();
		if (Statistics.qualifiedForBossChallengeBadge){
			Badges.validateBossChallengeCompleted();
		}
		Statistics.bossScores[3] += 4000;

		Dungeon.level.unseal();
		Bestiary.skipCountingEncounters = true;
		try {
			if (!(Dungeon.isChallenged(Challenges.STRONGER_BOSSES)
					&& Dungeon.isChallenged(Challenges.EXTREME_ENVIRONMENT))) {
				for (Mob m : getSubjects().toArray(new Mob[0])) {
					if (isActiveSubjectForCleanup(m)) m.die(null);
				}
			}
		} finally {
			Bestiary.skipCountingEncounters = false;
		}

		LloydsBeacon beacon = Dungeon.hero.belongings.getItem(LloydsBeacon.class);
		if (beacon != null) {
			beacon.upgrade();
		}

		//cleanses degrade that may have been applied by a DK warlock, mainly for convenience
		if (Dungeon.hero.buff(Degrade.class) != null){
			Dungeon.hero.buff(Degrade.class).detach();
		}

		yell( Messages.get(this, "defeated") );

	}

	@Override
	public boolean isImmune(Class effect) {
		//immune to damage amplification from doomed in 2nd phase or later, but it can still be applied
		if (phase > 1 && effect == Doom.class && buff(Doom.class) != null ){
			return true;
		}
		return super.isImmune(effect);
	}

	public static class DKGhoul extends Ghoul {
		{
			properties.add(Property.BOSS_MINION);
			state = HUNTING;
		}

		@Override
		protected boolean act() {
			partnerID = -2; //no partners
			return super.act();
		}
	}

	public static class DKMonk extends Monk {
		{
			properties.add(Property.BOSS_MINION);
			state = HUNTING;
		}
	}

	public static class DKWarlock extends Warlock {
		{
			properties.add(Property.BOSS_MINION);
			state = HUNTING;
		}

		@Override
		protected void zap() {
			if (coop()?CoopParty.active().contains(enemy):enemy == Dungeon.hero){
				Statistics.bossScores[3] -= 400;
			}
			super.zap();
		}

		@Override
		public boolean doRangedAttack(Char enemy) {
			if (!coop()&&shouldUseAnimationCallbacks(SPDSettings.charAnimations())) {
				return super.doRangedAttack(enemy);
			}
			zap();
			return true;
		}
	}

	public static class DKGolem extends Golem {
		{
			properties.add(Property.BOSS_MINION);
			state = HUNTING;
		}

		@Override
		protected boolean shouldUseZapAnimation() {
			return !coop()&&shouldUseAnimationCallbacks(SPDSettings.charAnimations());
		}
	}

	public static class Summoning extends Buff {

		private int delay;
		private int pos;
		private Class<?extends Mob> summon;

		private Emitter particles;

		public int getPos() {
			return pos;
		}

		@Override
		public boolean act() {
			delay--;

			if (delay <= 0){

                if(!coop()&&particles!=null){
				if (summon == DKGolem.class){
					particles.burst(SparkParticle.FACTORY, 10);
					Sample.INSTANCE.play(Assets.Sounds.CHARGEUP);
				} else if (summon == DKWarlock.class){
					particles.burst(ShadowParticle.CURSE, 10);
					Sample.INSTANCE.play(Assets.Sounds.CURSED);
				} else if (summon == DKMonk.class){
					particles.burst(ElmoParticle.FACTORY, 10);
					Sample.INSTANCE.play(Assets.Sounds.BURNING);
				} else {
					particles.burst(Speck.factory(Speck.BONE), 10);
					Sample.INSTANCE.play(Assets.Sounds.BONES);
				}
				}
                particles = null;

				if (Actor.findChar(pos) != null){
					ArrayList<Integer> candidates = new ArrayList<>();
					for (int i : PathFinder.NEIGHBOURS8){
						if ((!coop()||((CityBossLevel)Dungeon.level).coopArenaCell(pos+i))&&Dungeon.level.passable[pos+i] && Actor.findChar(pos+i) == null){
							candidates.add(pos+i);
						}
					}
					if (!candidates.isEmpty()){
						pos = Random.element(candidates);
					}
				}

				//kill sheep that are right on top of the spawner instead of failing to spawn
				if (Actor.findChar(pos) instanceof Sheep){
					Actor.findChar(pos).die(null);
				}

				if (Actor.findChar(pos) == null) {
					Mob m = Reflection.newInstance(summon);
					m.alignment = target.alignment;
                    m.updateSpriteState();
					m.pos = pos;
					m.maxLvl = -2;
					if(coop())((CityBossLevel)Dungeon.level).coopRegisterSubject(m,pos,1f);else GameScene.add(m);
					Dungeon.level.occupyCell(m);
					m.state = m.HUNTING;
					if (((DwarfKing)target).phase == 2){
						Buff.affect(m, KingDamager.class);
					}
				} else {
					Char ch = Actor.findChar(pos);
					int hit=Random.NormalIntRange(20,40);
                    if(coop())CoopParty.active().combatStats().withActorEffect(target,ch,this,()->ch.damage(hit,this,DamageTag.PHYSICAL));
                    else ch.damage(hit,this,DamageTag.PHYSICAL);
					if (((DwarfKing)target).phase == 2){
						if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES)){
							target.damage(target.HT/18, new KingDamager(), DamageTag.PHYSICAL, DamageTag.NO_ARMOR);
						} else {
							target.damage(target.HT/12, new KingDamager(), DamageTag.PHYSICAL, DamageTag.NO_ARMOR);
						}
					}
					if (!coop()&&!ch.isAlive() && ch == Dungeon.hero) {
						Dungeon.fail(DwarfKing.class);
						GLog.n( Messages.capitalize(Messages.get(Char.class, "kill", Messages.get(DwarfKing.class, "name"))));
					}
				}

				detach();
			}

			spend(TICK);
			return true;
		}

		@Override
		public void fx(boolean on) {
            if(coop())return;
			if (on && (particles == null || particles.parent == null)) {
				particles = CellEmitter.get(pos);

				if (summon == DKGolem.class){
					particles.pour(SparkParticle.STATIC, 0.05f);
				} else if (summon == DKWarlock.class){
					particles.pour(ShadowParticle.UP, 0.1f);
				} else if (summon == DKMonk.class){
					particles.pour(ElmoParticle.FACTORY, 0.1f);
				} else {
					particles.pour(Speck.factory(Speck.RATTLE), 0.1f);
				}

			} else if (!on && particles != null) {
				particles.on = false;
			}
		}

		private static final String DELAY = "delay";
		private static final String POS = "pos";
		private static final String SUMMON = "summon";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(DELAY, delay);
			bundle.put(POS, pos);
			bundle.put(SUMMON, summon);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			delay = bundle.getInt(DELAY);
			pos = bundle.getInt(POS);
			summon = bundle.getClass(SUMMON);
		}
	}

	    /** Original 10% deferred-damage tick, with one shared debt pool and
     * proportionate exact attribution to the two native source seats. */
    public static final class CoopDeferred extends Viscosity.DeferedDamage {
        private int[] debt=new int[3];
        public void prolongFor(int amount,int slot){
            if(amount<=0)return;
            int index=slot==0||slot==1?slot:2;
            Math.addExact(damage,amount);
            debt[index]=Math.addExact(debt[index],amount);super.prolong(amount);
        }
        @Override public boolean act(){
            if(target==null||!target.isAlive()||damage<=0){detach();return true;}
            int hit=Math.max(1,(int)(damage*.1f));
            int[] share=new int[3];long cumulative=0;int previous=0;
            for(int i=0;i<3;i++){cumulative+=debt[i];int boundary=(int)((long)hit*cumulative/damage);share[i]=boundary-previous;previous=boundary;debt[i]-=share[i];}
            if(previous!=hit)throw new IllegalStateException("Deferred dwarf damage ledger mismatch");
            Char victim=target;
            CoopParty.active().combatStats().withSplitEffect(victim,this,share,
                    ()->victim.damage(hit,this,DamageTag.PHYSICAL,DamageTag.DEFERRED));
            spend(TICK);damage-=hit;if(damage<=0)detach();return true;
        }
        @Override public void storeInBundle(Bundle b){super.storeInBundle(b);b.put("coop_debt",debt);}
        @Override public void restoreFromBundle(Bundle b){
            super.restoreFromBundle(b);debt=b.getIntArray("coop_debt");
            if(debt==null||debt.length!=3||debt[0]<0||debt[1]<0||debt[2]<0||damage<0
                    ||(long)debt[0]+debt[1]+debt[2]!=damage)throw new IllegalArgumentException("Invalid deferred dwarf ledger");
        }
    }

    public static class KingDamager extends Buff {
        private int credit=-1;
        public void rememberCredit(Char source){
            if(coop()){int slot=CoopParty.active().slotOf(source);if(slot>=0)credit=slot;}
        }
        @Override public void storeInBundle(Bundle b){super.storeInBundle(b);b.put("coop_credit",credit);}
        @Override public void restoreFromBundle(Bundle b){super.restoreFromBundle(b);credit=b.contains("coop_credit")?b.getInt("coop_credit"):-1;if(credit< -1||credit>1)throw new IllegalArgumentException("Invalid king shield credit");}

		{
			revivePersists = true;
		}

		@Override
		public boolean act() {
			if (target.alignment != Alignment.ENEMY){
				detach();
			}
			spend( TICK );
			return true;
		}

		@Override
		public void detach() {
			if (damageApplied) return;
			damageApplied = true;
			super.detach();
			if (Dungeon.level == null) return;
			for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])){
				if (m instanceof DwarfKing && m.isAlive()
						&& !((DwarfKing) m).deathCleanupStarted){
					int damage = m.HT / (Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? 18 : 12);
					if(coop()){
                        if(((DwarfKing)m).phase!=2)continue;
                        Hero credited=credit<0?null:CoopParty.active().heroes()[credit];
                        CoopParty.active().combatStats().withActorEffect(credited,m,this,()->m.damage(damage,this,DamageTag.PHYSICAL));
                    }else m.damage(damage, this, DamageTag.PHYSICAL);
				}
			}
		}

		private boolean damageApplied;
	}

	public static class DKBarrior extends Barrier{

		@Override
		public boolean act() {
			incShield();
			return super.act();
		}

		@Override
		public int icon() {
			return BuffIndicator.NONE;
		}
	}

}
