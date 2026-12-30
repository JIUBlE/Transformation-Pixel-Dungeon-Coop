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

package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

public class WornDartTrap extends Trap {
	public static final boolean GENERATION_CAN_BE_HIDDEN = false;
	public static final boolean GENERATION_AVOIDS_CLOSED_SPACES = true;

	{
		color = GREY;
		shape = CROSSHAIR;
		canBeHidden = GENERATION_CAN_BE_HIDDEN;
		avoidsClosedSpaces = GENERATION_AVOIDS_CLOSED_SPACES;
	}

	@Override
	public void activate() {
        if(CoopParty.active()!=null){
            PendingDart.schedule(this,coopReclaimOwner());return;
        }

		//we handle this inside of a separate actor as the trap may produce a visual effect we need to pause for
		Actor.add(new Actor() {

			{
				actPriority = VFX_PRIO;
			}

			@Override
			protected boolean act() {
				Actor.remove(this);
				Char target = Actor.findChar(pos);

				//find the closest char that can be aimed at
				//can't target beyond view distance, with a min of 6 (torch range)
				//add 0.5 for better consistency with vision radius shape
				float range = Math.max(6, Dungeon.level.viewDistance)+0.5f;
				if (target == null){
					float closestDist = Float.MAX_VALUE;
					for (Char ch : Actor.chars()){
						if (!ch.isAlive()) continue;
						float curDist = Dungeon.level.trueDistance(pos, ch.pos);
						//invis targets are considered to be at max range
						if (ch.invisible > 0) curDist = Math.max(curDist, range);
						Ballistica bolt = new Ballistica(pos, ch.pos, Ballistica.PROJECTILE);
						if (bolt.collisionPos == ch.pos
								&& ( curDist < closestDist || (curDist == closestDist && target instanceof Hero))){
							target = ch;
							closestDist = curDist;
						}
					}
					if (closestDist > range){
						target = null;
					}
				}

				if (target != null) {
					if (target instanceof Mob){
						Buff.prolong(target, Trap.HazardAssistTracker.class, HazardAssistTracker.DURATION);
					}
					final Char finalTarget = target;
					if (Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[target.pos]) {
						((MissileSprite) ShatteredPixelDungeon.scene().recycle(MissileSprite.class)).
								reset(pos, finalTarget.sprite, new Dart(), new Callback() {
									@Override
									public void call() {
										int dmg = Random.NormalIntRange(4, 8) - finalTarget.drRoll();
										finalTarget.damage(dmg, WornDartTrap.this, DamageTag.PHYSICAL);
										if (finalTarget == Dungeon.hero && !finalTarget.isAlive()){
											Dungeon.fail( WornDartTrap.this  );
											GLog.n(Messages.get(WornDartTrap.class, "ondeath"));
											if (reclaimed) Badges.validateDeathFromFriendlyMagic();
										}
										Sample.INSTANCE.play(Assets.Sounds.HIT, 1, 1, Random.Float(0.8f, 1.25f));
										finalTarget.sprite.bloodBurstA(finalTarget.sprite.center(), dmg);
										finalTarget.sprite.flash();
										next();
									}
								});
						return false;
					} else {
						finalTarget.damage(Random.NormalIntRange(4, 8) - finalTarget.drRoll(), WornDartTrap.this, DamageTag.PHYSICAL);
						return true;
					}
				} else {
					return true;
				}
			}

		});
	}


    /** The original deferred projectile launch is a native VFX-priority actor.
     * PendingDart is the existing persisted class name; grim uses the same
     * sole level-owned queue and adds a backwards-compatible type flag.
     * A level owns the pending event (not its caster, who may be downed).
     * Its exact clock and source survive a checkpoint before impact. */
    public static final class PendingDart extends Actor {
        private int cell=-1, ownerId, depth, branch;
        private boolean poison,grim,tengu;
        { actPriority=VFX_PRIO; }
        public PendingDart(){}
        static void schedule(Trap source,Hero owner){
            CoopParty party=CoopParty.active();
            if(party==null||Dungeon.level==null||!Dungeon.level.insideMap(source.pos)
                    ||source.getClass()!=WornDartTrap.class&&source.getClass()!=PoisonDartTrap.class&&source.getClass()!=GrimTrap.class&&source.getClass()!=TenguDartTrap.class
                    ||source.getClass()==TenguDartTrap.class&&owner==null
                    ||source.reclaimed!=(owner!=null)||owner!=null&&!party.contains(owner))
                throw new IllegalStateException("invalid cooperative native dart launch");
            PendingDart event=new PendingDart();
            event.cell=source.pos;event.ownerId=owner==null?0:owner.id();
            event.tengu=source.getClass()==TenguDartTrap.class;
            event.poison=source.getClass()==PoisonDartTrap.class||event.tengu;
            event.grim=source.getClass()==GrimTrap.class;
            event.depth=Dungeon.depth;event.branch=Dungeon.branch;
            Dungeon.level.coopPendingDarts.add(event);
            Actor.add(event);
        }
        public int cell(){return cell;}
        public int ownerId(){return ownerId;}
        public boolean poison(){return poison;}
        public boolean grim(){return grim;}
        public boolean tengu(){return tengu;}
        public boolean validForLevel(com.shatteredpixel.shatteredpixeldungeon.levels.Level level){
            return level!=null&&level.insideMap(cell)&&ownerId>=0&&(!poison||ownerId>0)&&!(poison&&grim)&&(!tengu||poison&&ownerId>0);
        }
        @Override public void storeInBundle(Bundle b){
            super.storeInBundle(b);b.put("cell",cell);b.put("owner",ownerId);b.put("poison",poison);
            b.put("depth",depth);b.put("branch",branch);if(grim)b.put("grim",true);if(tengu)b.put("tengu",true);
        }
        @Override public void restoreFromBundle(Bundle b){
            super.restoreFromBundle(b);cell=b.getInt("cell");ownerId=b.getInt("owner");
            poison=b.getBoolean("poison");grim=b.getBoolean("grim");tengu=b.getBoolean("tengu");depth=b.getInt("depth");branch=b.getInt("branch");
            if(cell<0||ownerId<0||poison&&ownerId==0||poison&&grim||tengu&&(!poison||ownerId==0)||depth<1)throw new IllegalStateException("invalid saved native dart");
        }
        @Override protected boolean act(){
            CoopParty party=CoopParty.active();
            if(party==null||!validForLevel(Dungeon.level)||Dungeon.depth!=depth||Dungeon.branch!=branch
                    ||!Dungeon.level.coopPendingDarts.remove(this))
                throw new IllegalStateException("invalid pending cooperative dart boundary");
            Actor.remove(this);
            Hero owner=null;
            if(ownerId>0){
                for(Hero h:party.heroes())if(h.id()==ownerId){owner=h;break;}
                if(owner==null)throw new IllegalStateException("missing actual reclaimed dart owner");
            }
            Trap source=grim?new GrimTrap():tengu?new TenguDartTrap():poison?new PoisonDartTrap():new WornDartTrap();
            // Preserve the actual subclass's native immunity (Tengu itself),
            // but not consent as a target-selection filter. A protected hero
            // still physically intercepts a dart, with no silent retarget.
            java.util.function.Predicate<Char> nativeCanTarget=source instanceof PoisonDartTrap
                    ?((PoisonDartTrap)source)::canTarget:ch->true;
            Char target=coopProjectileTarget(party,cell,nativeCanTarget);
            if(target==null||coopNaturalTargetBlocked(target)||coopReclaimBlocks(owner,target))return true;
            source.pos=cell;source.reclaimed=owner!=null;
            if(target instanceof Mob)Buff.prolong(target,Trap.HazardAssistTracker.class,HazardAssistTracker.DURATION);
            final int damage=grim?GrimTrap.grimDamage(target):Random.NormalIntRange(4,8)-target.drRoll();
            final Char victim=target;
            final Hero caster=owner;
            Runnable impact=()->{
                if(grim)victim.damage(damage,source,DamageTag.MAGICAL);
                else if(poison)victim.damage(damage,source,DamageTag.PHYSICAL,DamageTag.POISON);
                else victim.damage(damage,source,DamageTag.PHYSICAL);
                if(poison&&projectileEligible(party,victim))
                    Buff.affect(victim,Poison.class).setFromCast(((PoisonDartTrap)source).poisonAmount(),caster);
                if(tengu&&party.contains(victim)&&Dungeon.depth==10){
                    com.shatteredpixel.shatteredpixeldungeon.Statistics.qualifiedForBossChallengeBadge=false;
                    com.shatteredpixel.shatteredpixeldungeon.Statistics.bossScores[1]-=100;
                }
            };
            if(owner==null)impact.run();
            else party.combatStats().withActorEffect(owner,target,source,impact);
            return true;
        }
    }
}
