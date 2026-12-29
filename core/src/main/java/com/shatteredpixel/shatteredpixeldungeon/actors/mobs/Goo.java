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

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.challenges;
import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;
import static com.shatteredpixel.shatteredpixeldungeon.actors.Char.Property.BOSS;
import static com.shatteredpixel.shatteredpixeldungeon.actors.Char.Property.BOSS_MINION;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Resurrection;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.ScrollOfSublimation;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Shuriken_Box;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.SkeletonKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.WornKey;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GooSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.GameMath;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class Goo extends Mob implements PhysicalRangedAttack {

	{
		HP = HT = Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? 120 : 100;
		EXP = 10;
		defenseSkill = 8;
		spriteClass = GooSprite.class;

		properties.add(Property.BOSS);
		properties.add(Property.DEMONIC);
		properties.add(Property.ACIDIC);
	}


	private int pumpedUp = 0;
	private int healInc = 1;

	private static com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty coopParty(){
		return com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
	}

	/** Real native pumped-up melee/ranged reach, projected only in recipient vision. */
	public int[] coopWarningCells(){
		if(pumpedUp<=0||!isAlive())return new int[0];
		java.util.ArrayList<Integer> cells=new java.util.ArrayList<>();
		int mode=Ballistica.STOP_TARGET|Ballistica.STOP_SOLID|Ballistica.IGNORE_SOFT_SOLID;
		for(int c=0;c<Dungeon.level.length();c++){
			if(c==pos||!Dungeon.level.insideMap(c)||Dungeon.level.distance(pos,c)>2||Dungeon.level.solid[c])continue;
			if(Dungeon.level.adjacent(pos,c)||(new Ballistica(pos,c,mode).collisionPos==c&&new Ballistica(c,pos,mode).collisionPos==pos))cells.add(c);
		}
		return cells.stream().mapToInt(Integer::intValue).toArray();
	}

	private boolean[] summon = new boolean[5];

	@Override
	public int damageRoll() {
		int min = 1;
		int max = (HP*2 <= HT) ? 12 : 8;
		if (pumpedUp > 0) {
			pumpedUp = 0;
			if (enemy == Dungeon.hero || (coopParty()!=null && coopParty().contains(enemy))) {
				Statistics.qualifiedForBossChallengeBadge = false;
				Statistics.bossScores[0] -= 100;
			}
			return Random.NormalIntRange( min*3, max*3 );
		} else {
			return Random.NormalIntRange( min, max );
		}
	}

	@Override
	public int attackSkill( Char target ) {
		int attack = 10;
		if (HP*2 <= HT) attack = 15;
		if (pumpedUp > 0) attack *= 2;
		if(pumpedUp >0 && Dungeon.isChallenged(Challenges.EXTREME_ENVIRONMENT) && Dungeon.isChallenged(Challenges.STRONGER_BOSSES)){
			attack = INFINITE_ACCURACY;
		}
		return attack;
	}

	@Override
	public int defenseSkill(Char enemy) {
		return (int)(super.defenseSkill(enemy) * ((HP*2 <= HT)? 1.5 : 1));
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 2);
	}

	@Override
	public boolean act() {

		if (state != HUNTING && pumpedUp > 0){
			pumpedUp = 0;
			if (sprite != null) sprite.idle();
		}

		if (!flying && Dungeon.level.water[pos] && HP < HT) {
			int maxHeakInc = 3;
			if(Dungeon.isChallenged(Challenges.HARSH_ENVIRONMENT) && Dungeon.isChallenged(Challenges.STRONGER_BOSSES)){
				maxHeakInc = 4;
			}
			Statistics.qualifiedForBossChallengeBadge = false;

			float healCost=Dungeon.isChallenged(Challenges.STRONGER_BOSSES)?healInc:healInc*1.5f;
			if(coopParty()!=null){
				for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero member:coopParty().heroes()){
					LockedFloor lock=member.buff(LockedFloor.class);
					if(lock!=null)lock.removeTime(healCost);
				}
			}else{
				LockedFloor lock=Dungeon.hero.buff(LockedFloor.class);
				if(lock!=null)lock.removeTime(healCost);
			}

			if (Dungeon.level.heroFOV[pos] ){
				heal(healInc);
			}else{
                heal(healInc,false);
            }
			if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES) && healInc < maxHeakInc) {
				healInc++;
			}
			if (HP*2 > HT) {
				BossHealthBar.bleed(false);
				if (sprite != null) ((GooSprite)sprite).spray(false);
				HP = Math.min(HP, HT);
			}
		} else {
			healInc = 1;
		}
		
		if (state != SLEEPING){
			Dungeon.level.seal();
		}

		return super.act();
	}

	@Override
	public boolean canRangedAttack(Char enemy) {
		int mode = Ballistica.STOP_TARGET | Ballistica.STOP_SOLID | Ballistica.IGNORE_SOFT_SOLID;
		return pumpedUp > 0
				&& !Dungeon.level.adjacent(pos, enemy.pos)
				&& Dungeon.level.distance(enemy.pos, pos) <= 2
				&& new Ballistica(pos, enemy.pos, mode).collisionPos == enemy.pos
				&& new Ballistica(enemy.pos, pos, mode).collisionPos == pos;
	}

	@Override
	public int attackProc( Char enemy, int damage , DamageTag... damageTags) {
		damage = super.attackProc(enemy, damage, damageTags);
		if (Random.Int( 3 ) == 0) {
			Buff.affect( enemy, Ooze.class ).set( Ooze.DURATION );
			if (enemy.sprite != null) enemy.sprite.burst( 0x000000, 5 );
		}

		if (pumpedUp > 0) {
			if (coopParty()==null) PixelScene.shake( 3, 0.2f );
		}

		return damage;
	}

	@Override
	public void updateSpriteState() {
		super.updateSpriteState();

		if (pumpedUp > 0){
			if (sprite != null) ((GooSprite)sprite).pumpUp( pumpedUp );
		}
	}

	@Override
	protected boolean doAttack( Char enemy ) {
		if (pumpedUp == 1) {
			pumpedUp++;
			if (sprite != null) ((GooSprite)sprite).pumpUp( pumpedUp );

			spend( attackDelay() );

			return true;
		} else if (pumpedUp >= 2 || Random.Int( (HP*2 <= HT) ? 2 : 5 ) > 0) {

			boolean visible = sprite != null && Dungeon.level.heroFOV[pos];
			boolean ranged = !Dungeon.level.adjacent(pos, enemy.pos);
			if (ranged) {
				beginPhysicalRangedAttack();
			}

			if (visible) {
				if (pumpedUp >= 2) {
					((GooSprite) sprite).pumpAttack();
				} else {
					sprite.attack(enemy.pos);
				}
			} else {
				if (pumpedUp >= 2){
					if (sprite != null) ((GooSprite)sprite).triggerEmitters();
				}
				boolean hit = attack( enemy );
				if (ranged) {
					completePhysicalAttack(enemy, hit);
				}
				Invisibility.dispel(this);
				spend( attackDelay() );
			}

			return !visible;

		} else {

			if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES)){
				pumpedUp += 2;
				//don't want to overly punish players with slow move or attack speed
				spend(GameMath.gate(attackDelay(), (int)Math.ceil(enemy.cooldown()), 3*attackDelay()));
			} else {
				pumpedUp++;
				spend( attackDelay() );
			}

			if (sprite != null) ((GooSprite)sprite).pumpUp( pumpedUp );

			if (Dungeon.level.heroFOV[pos]) {
				if (sprite != null) sprite.showStatus( CharSprite.WARNING, Messages.get(this, "!!!") );
				GLog.n( Messages.get(this, "pumpup") );
			}

			return true;
		}
	}

	@Override
	public boolean attack(Char enemy, float dmgMulti, float dmgBonus, float accMulti,
			DamageTag... damageTags) {
		boolean result = super.attack(enemy, dmgMulti, dmgBonus, accMulti, damageTags);
		if (pumpedUp > 0) {
			pumpedUp = 0;
			if (enemy == Dungeon.hero || (coopParty()!=null && coopParty().contains(enemy))) {
				Statistics.qualifiedForBossChallengeBadge = false;
				Statistics.bossScores[0] -= 100;
			}
		}
		return result;
	}

	@Override
	protected boolean getCloser( int target ) {
		if (pumpedUp != 0) {
			pumpedUp = 0;
			if (sprite != null) sprite.idle();
		}
		return super.getCloser( target );
	}

	@Override
	protected boolean getFurther(int target) {
		if (pumpedUp != 0) {
			pumpedUp = 0;
			if (sprite != null) sprite.idle();
		}
		return super.getFurther( target );
	}

	@Override
	public void damage(int dmg, Object src, DamageTag... damageTags) {


		boolean bleeding = (HP*2 <= HT);
        if ((HP*2 <= HT) && !bleeding){
            BossHealthBar.bleed(true);
            if (sprite != null) sprite.showStatus(CharSprite.WARNING, Messages.get(this, "enraged"));
            if (sprite != null) ((GooSprite)sprite).spray(true);
            yell(Messages.get(this, "gluuurp"));
        }
        LockedFloor lock = Dungeon.hero.buff(LockedFloor.class);
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party = com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        if ((party != null || lock != null) && src != null && !isImmune(src.getClass()) && !isInvulnerable(src.getClass())) {
            float lockTime = Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? dmg : dmg*1.5f;
            if (party != null) party.extendBossLock(lockTime);
            else if (lock != null) lock.addTime(lockTime);
        }
        super.damage(dmg, src, damageTags);
        if (!BossHealthBar.isAssigned() && this.isAlive()){
            BossHealthBar.assignBoss( this );
            Dungeon.level.seal();
        }
		if (isAlive()
				&& Dungeon.isChallenged(Challenges.STRONGER_BOSSES)
				&& Dungeon.isChallenged(Challenges.EXTREME_ENVIRONMENT)) {
			Set<Integer> reserved = new HashSet<>();
			for (int i = 1; i < 5; i++) {
				if (!summon[i] && HP < HT / 5 * i) {
					ArrayList<Integer> candidates = summonCandidates(Dungeon.level, pos, reserved);
					if (candidates.isEmpty()) break;

					int cell = Random.element(candidates);
					CausticSlime mob = new CausticSlime();
					prepareSummonedSlime(mob);
					mob.pos = cell;
					if(party!=null){Dungeon.level.mobs.add(mob);Actor.add(mob);}
					else GameScene.add(mob);
					summon[i] = true;
					reserved.add(cell);
				}
			}
		}

	}

	void prepareSummonedSlime(CausticSlime mob) {
		mob.alignment = alignment;
		mob.state = mob.HUNTING;
		Char target=coopParty()==null?Dungeon.hero:enemy;
		if(coopParty()!=null&&(target==null||!target.isActive()||!Actor.isHostile(mob,target))){
			target=null;
			for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero h:coopParty().heroes())
				if(!coopParty().incapacitated(h)&&Actor.isHostile(mob,h)&&(target==null||Dungeon.level.distance(pos,h.pos)<Dungeon.level.distance(pos,target.pos)))target=h;
		}
		if(target!=null&&Actor.isHostile(mob,target))mob.aggro(target);
		if(coopParty()==null)mob.updateSpriteState();
	}

	static ArrayList<Integer> summonCandidates(Level level, int pos, Set<Integer> reserved) {
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int offset : PathFinder.NEIGHBOURS8) {
			int cell = pos + offset;
			if (!level.insideMap(cell)
					|| !level.passable[cell]
					|| level.solid[cell]
					|| level.pit[cell]
					|| reserved.contains(cell)
					|| level.findMob(cell) != null
					|| Actor.findChar(cell) != null
					|| (Dungeon.hero != null && Dungeon.hero.pos == cell)) {
				continue;
			}
			candidates.add(cell);
		}
		return candidates;
	}

	@Override
	public void die( Object cause ) {

		
		boolean coop = com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active() != null;
        if (coop && Actor.findById(id()) != this) return;
        super.die( cause );
        if (coop && Actor.findById(id()) == this) return;
		if(!Statistics.subLimation[0]){
			Dungeon.level.dropAndAnimate( new ScrollOfSublimation().type("GOO"), pos );
			Statistics.subLimation[0] = true;
		}
		Dungeon.level.unseal();
		
		GameScene.bossSlain();
		if (!Dungeon.level.dropContentRewards(Goo.class, pos)) {
			Dungeon.level.dropAndAnimate( new WornKey( Dungeon.depth ), pos );
			int blobs = Random.chances(new float[]{0, 0, 6, 3, 1});
			for (int i = 0; i < blobs; i++){
				int ofs;
				do {
					ofs = PathFinder.NEIGHBOURS8[Random.Int(8)];
				} while (!Dungeon.level.passable[pos + ofs]);
				Dungeon.level.dropAndAnimate( new GooBlob(), pos + ofs , pos);
			}
		}
		
		Badges.validateBossSlain(Badges.BossIdentity.GOO);
		Badges.validateSlimeUnlock();
		if (Statistics.qualifiedForBossChallengeBadge){
			Badges.validateBossChallengeCompleted();
		}
		Statistics.bossScores[0] += 1000;
		
		yell( Messages.get(this, "defeated") );
	}
	
	@Override
	public void notice() {
		super.notice();
		if (!BossHealthBar.isAssigned()) {
			BossHealthBar.assignBoss(this);
			Dungeon.level.seal();
			yell(Messages.get(this, "notice"));
			for (Char ch : Actor.chars()){
				if (ch instanceof DriedRose.GhostHero){
					((DriedRose.GhostHero) ch).sayBoss();
				}
			}
		}
	}

	private final String PUMPEDUP = "pumpedup";
	private final String HEALINC = "healinc";
	private final String SUMMON = "summon";

	@Override
	public void storeInBundle( Bundle bundle ) {

		super.storeInBundle( bundle );

		bundle.put( PUMPEDUP , pumpedUp );
		bundle.put( HEALINC, healInc );
		bundle.put( SUMMON, summon );

	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {

		super.restoreFromBundle( bundle );

		pumpedUp = bundle.getInt( PUMPEDUP );
		if (state != SLEEPING) BossHealthBar.assignBoss(this);
		if ((HP*2 <= HT)) BossHealthBar.bleed(true);

		healInc = bundle.getInt(HEALINC);
		if (bundle.contains( SUMMON ))summon = bundle.getBooleanArray(SUMMON);
		else                                summon = new boolean[5];



	}
	
}
