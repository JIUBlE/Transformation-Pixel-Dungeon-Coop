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

package com.shatteredpixel.shatteredpixeldungeon.items.wands;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.custom.agentMin.control.AgentMinGameplayDiagnostics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.RuneWeb;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Elastic;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TenguDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

public class WandOfBlastWave extends DamageWand {

	public interface KnockbackCallback {
		void call(boolean resolvedByThisPush, int actualDistance);
	}

	{
		image = ItemSpriteSheet.WAND_BLAST_WAVE;

		collisionProperties = Ballistica.PROJECTILE;
	}

	public int min(int lvl){
		return 1+lvl;
	}

	public int max(int lvl){
		return 3+3*lvl;
	}

	@Override
	public void onZap(Ballistica bolt) {
        if(cooperativePhysicalCast()){coopZap(bolt);return;}
		Sample.INSTANCE.play( Assets.Sounds.BLAST );
		if (hasCastVisuals()) BlastWave.blast(bolt.collisionPos);

		//presses all tiles in the AOE first
		for (int i : PathFinder.NEIGHBOURS9){
            if (!(Dungeon.level.traps.get(bolt.collisionPos+i) instanceof TenguDartTrap)) Dungeon.level.pressCell(bolt.collisionPos + i);
		}

		//throws other chars around the center.
		for (int i  : PathFinder.NEIGHBOURS8){
			Char ch = Actor.findChar(bolt.collisionPos + i);

			if (ch != null){
				wandProc(ch, chargesPerCast());
				if (ch.alignment != (nonHeroCast() ? caster().alignment : Char.Alignment.ALLY)) ch.damage(damageRoll(ch), this, DamageTag.MAGICAL);

				//do not push chars that are dieing over a pit, or that move due to the damage
				if ((ch.isAlive() || ch.flying || !Dungeon.level.pit[ch.pos])
						&& ch.pos == bolt.collisionPos + i) {
					Ballistica trajectory = new Ballistica(ch.pos, ch.pos + i, Ballistica.MAGIC_BOLT);
					int strength = Math.round(1.5f + buffedLvl() / 2f);
					throwChar(ch, trajectory, strength, false, true, this);
				}

			}
		}

		//throws the char at the center of the blast
		Char ch = Actor.findChar(bolt.collisionPos);
		if (ch != null){
			wandProc(ch, chargesPerCast());
			ch.damage(damageRoll(ch), this, DamageTag.MAGICAL);

			//do not push chars that are dieing over a pit, or that move due to the damage
			if ((ch.isAlive() || ch.flying || !Dungeon.level.pit[ch.pos])
					&& bolt.path.size() > bolt.dist+1 && ch.pos == bolt.collisionPos) {
				Ballistica trajectory = new Ballistica(ch.pos, bolt.path.get(bolt.dist + 1), Ballistica.MAGIC_BOLT);
				int strength = buffedLvl() + 3;
				throwChar(ch, trajectory, strength, false, true, this);
			}
		}
		
	}

    // Only graphics receipts. The actual Char positions and native damage are
    // settled synchronously before the authority commits its single action.
    private transient ArrayList<Integer> coopPushes;

    private static boolean auditedCell(int cell,boolean landing,Char moving){
        Level level=Dungeon.level;
        if(cell<0||cell>=level.length()||level.traps.get(cell)!=null||level.plants.get(cell)!=null)return false;
        int terrain=level.map[cell];
        if(terrain==Terrain.TRAP||terrain==Terrain.SECRET_TRAP||terrain==Terrain.WELL
                ||terrain==Terrain.HIGH_GRASS||terrain==Terrain.FURROWED_GRASS)return false;
        if(landing&&(level.pit[cell]&&!(CoopParty.active()!=null&&moving instanceof Hero&&CoopParty.active().contains(moving))
                ||Blob.volumeAt(cell,RuneWeb.class)>0
                ||Blob.volumeAt(cell,SacrificialFire.class)>0))return false;
        return true;
    }

    /** Conservative preflight for as-yet unaudited trap, plant and chasm callbacks.
     * Scan all possible landings, not just the first current character obstruction:
     * earlier affected enemies may move or die before a later push. */
    boolean coopBlastAllowed(Hero owner,Ballistica bolt){
        int center=bolt.collisionPos;
        for(int offset:PathFinder.NEIGHBOURS9){
            int cell=center+offset;
            if(!auditedCell(cell,false,null))return false;
            Char ch=Actor.findChar(cell);
            if(ch==null||!CoopParty.attackTarget(owner,ch)||!ch.isAlive()||ch.rooted
                    ||Char.hasProp(ch,Char.Property.IMMOVABLE))continue;
            if(ch.rejectsAttackDelivery(owner)||WarCommander.protects(ch))continue;
            if(offset==0&&bolt.path.size()<=bolt.dist+1)continue;
            int aim=offset==0?bolt.path.get(bolt.dist+1):cell+offset;
            int strength=offset==0?buffedLvl()+3:Math.round(1.5f+buffedLvl()/2f);
            if(Char.hasProp(ch,Char.Property.BOSS))strength=(strength+1)/2;
            Ballistica path=new Ballistica(cell,aim,Ballistica.WONT_STOP);
            for(int i=1;i<path.path.size()&&i<=strength;i++){
                int c=path.path.get(i);
                if(!auditedCell(c,true,ch))return false;
                // A closed door may be opened by the blast itself; solid
                // barriers cannot be passed by the native landing trajectory.
                if(Dungeon.level.solid[c]&&Dungeon.level.map[c]!=Terrain.DOOR)break;
            }
        }
        return true;
    }

    private void coopZap(Ballistica bolt){
        coopPushes=new ArrayList<>();
        Sample.INSTANCE.play(Assets.Sounds.BLAST);
        int center=bolt.collisionPos;
        // Native press precedes damage. Preflight ruled out unsafe callbacks.
        for(int offset:PathFinder.NEIGHBOURS9)Dungeon.level.pressCell(center+offset);
        // Use the original neighbor order and the actual native trajectories.
        for(int offset:PathFinder.NEIGHBOURS8)coopHit(bolt,center,offset);
        coopHit(bolt,center,0);
    }

    private void coopHit(Ballistica bolt,int center,int offset){
        int cell=center+offset;
        Char victim=Actor.findChar(cell);
        if(victim==null||!victim.isAlive()||!CoopParty.attackTarget(caster(),victim)
                ||victim.rejectsAttackDelivery(caster())||WarCommander.protects(victim))return;
        wandProc(victim,chargesPerCast());
        if(!victim.isAlive()||victim.pos!=cell)return;
        victim.damage(damageRoll(victim),this,DamageTag.MAGICAL);
        if(!victim.isAlive()||victim.pos!=cell||offset==0&&bolt.path.size()<=bolt.dist+1)return;
        Ballistica trajectory=new Ballistica(cell,offset==0?bolt.path.get(bolt.dist+1):cell+offset,Ballistica.MAGIC_BOLT);
        int strength=offset==0?buffedLvl()+3:Math.round(1.5f+buffedLvl()/2f);
        throwChar(victim,trajectory,strength,false,true,this,null,null,false,true);
        if(victim.isAlive()&&victim.pos!=cell&&Actor.findById(victim.id())==victim){
            coopPushes.add(victim.id());coopPushes.add(cell);coopPushes.add(victim.pos);
        }
    }

    @Override protected int[] coopCastDisplacements(){
        int[] result=coopPushes==null?new int[0]:coopPushes.stream().mapToInt(Integer::intValue).toArray();
        coopPushes=null;
        return result;
    }

	public static void throwChar(final Char ch, final Ballistica trajectory, int power,
	                             boolean closeDoors, boolean collideDmg, Object cause){
		throwChar(ch, trajectory, power, closeDoors, collideDmg, cause,
				null, null, false);
	}

	public static void throwChar(final Char ch, final Ballistica trajectory, int power,
	                             boolean closeDoors, boolean collideDmg, Object cause, final Callback callback){
		throwChar(ch, trajectory, power, closeDoors, collideDmg, cause,
				callback, null, false);
	}

	/**
	 * Resolves knockback through a render-driven pushing effect. Unlike the normal
	 * Actor-backed path, this can safely be awaited while the current actor is busy.
	 */
	public static void throwCharImmediately(final Char ch, final Ballistica trajectory, int power,
	                                        boolean closeDoors, boolean collideDmg, Object cause,
	                                        final Callback callback){
		throwChar(ch, trajectory, power, closeDoors, collideDmg, cause,
				callback, null, true);
	}

	public static void throwCharImmediatelyWithResult(final Char ch,
	                                                  final Ballistica trajectory, int power,
	                                                  boolean closeDoors, boolean collideDmg,
	                                                  Object cause,
	                                                  final KnockbackCallback callback){
		throwChar(ch, trajectory, power, closeDoors, collideDmg, cause,
				null, callback, true);
	}

	private static void throwChar(final Char ch, final Ballistica trajectory, int power,
	                              boolean closeDoors, boolean collideDmg, Object cause,
	                              final Callback callback,
	                              final KnockbackCallback knockbackCallback,
	                              boolean startImmediately){
		throwChar(ch, trajectory, power, closeDoors, collideDmg, cause, callback, knockbackCallback, startImmediately, false);
	}

	/** Run the original collision/damage/landing path without a graphics callback. */
	public static void throwCharForGeyser(Char ch, Ballistica trajectory, int power, Object cause) {
		throwCharForGeyser(ch,trajectory,power,cause,null);
    }

    public static void throwCharForGeyser(Char ch,Ballistica trajectory,int power,Object cause,Hero caster){
        throwCharForGeyser(ch,trajectory,power,cause,caster,caster);
    }
    /** Physical clone causes actual collisions; FF and talent consent
     * resolve independently through that actor's true owning hero. */
    public static void throwCharForGeyser(Char ch,Ballistica trajectory,int power,Object cause,Char physicalCaster,Hero caster){
        CoopParty party=CoopParty.active();
        if(party==null)throw new IllegalStateException("Cooperative displacement only");
        if(!ch.isAlive())return;
        if(caster!=null){
            if(!party.contains(caster)||physicalCaster==null||!Actor.isCurrentActor(physicalCaster)
                    ||physicalCaster!=caster&&com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.coopClone(caster)!=physicalCaster
                    ||party.blocksFriendlyEffect(caster,ch))return;
            int strength=Char.hasProp(ch,Char.Property.BOSS)?(power+1)/2:power;
            for(int i=1;i<=Math.min(trajectory.dist,strength);i++)if(!auditedCell(trajectory.path.get(i),true,ch))return;
        }
        throwChar(ch,trajectory,power,true,true,caster==null?cause:new GeyserImpact(physicalCaster,cause),null,null,false,true);
    }
    private static final class GeyserImpact{
        final Char owner;final Object source;
        GeyserImpact(Char owner,Object source){this.owner=owner;this.source=source;}
    }

    /** Owner-attributed native impact wave, with the same audited landing boundary as Blast Wave. */
    public static void throwCharForHeroicLeap(Hero owner,Char victim,Ballistica trajectory,int power){
        CoopParty party=CoopParty.active();
        if(party==null||!party.contains(owner)||!Actor.isCurrentActor(owner)
                ||!victim.isAlive()
                ||!(CoopParty.attackTarget(owner,victim)||victim instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic
                    &&victim.alignment==Char.Alignment.NEUTRAL))return;
        int dist=Math.min(trajectory.dist,Char.hasProp(victim,Char.Property.BOSS)?(power+1)/2:power);
        // A trap, chasm or unaudited plant may change floors or invoke a solo callback.
        // An individual unsafe push is withheld, not the entire ability.
        for(int i=1;i<=dist;i++)if(!auditedCell(trajectory.path.get(i),true,victim))return;
        throwChar(victim,trajectory,power,true,true,new LeapImpact(owner),null,null,false,true);
    }
    /** Reactive armor glyph: the armour owner is defending, so the
     * attacking actor (not the defender) owns the current actor time.
     * Use the same native collision and landing logic without a sprite callback. */
    public static void throwCharForRepulsion(Char defender,Char attacker,Ballistica trajectory,int power,Object source){
        throwCharForEnchantment(defender,attacker,trajectory,power,true,source);
    }

    /** A Crown cone validates every terrain-limited possible landing
     * before the action is spent. Unlike an independent melee proc this
     * covers vacated character obstructions between successive rays. */
    public static boolean coopElementalPathAllowed(Char victim,Ballistica path,int maxPower){
        // A primary geyser can move the victim and caster before the
        // Crown's area phase, so path.sourcePos may predict a future cell.
        if(CoopParty.active()==null||victim==null||path.sourcePos==null||!Dungeon.level.insideMap(path.sourcePos))return false;
        for(int i=1;i<=Math.min(path.dist,maxPower);i++){
            int cell=path.path.get(i);
            if(!auditedCell(cell,true,victim)||Dungeon.level.getTransition(cell)!=null)return false;
        }
        return true;
    }

    /** Native attack and rune knockback: retain power, trajectory, collision
     * damage and door behavior, but settle on the authority with proven origin. */
    public static void throwCharForEnchantment(Char source,Char victim,Ballistica trajectory,int power,boolean closeDoors,Object cause){
        CoopParty party=CoopParty.active();
        if(party==null||source==null||victim==null||!source.isAlive()||!victim.isAlive()
                ||party.incapacitated(source)||party.incapacitated(victim)||!CoopParty.attackTarget(source,victim)
                ||WarCommander.protects(victim)||trajectory.sourcePos!=victim.pos)return;
        int dist=Math.min(trajectory.dist,Char.hasProp(victim,Char.Property.BOSS)?(power+1)/2:power);
        for(int i=1;i<=dist;i++)if(!auditedCell(trajectory.path.get(i),true,victim))return;
        throwChar(victim,trajectory,power,closeDoors,true,new ReactiveImpact(source,cause),null,null,false,true);
    }
    /** Original mine boulder impact: native power 1, no extra collision
     * damage, no door closing. Only the actual scheduled Gnoll actor may
     * move its physical victim, including another gnoll hit by the rock. */
    public static void throwCharForGnollBoulder(Char source,Char victim,Ballistica path,Object cause){
        CoopParty party=CoopParty.active();
        if(party==null||!party.miningDiagnostic()||Dungeon.branch!=1
                ||!(source instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer
                ||source instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper)
                ||!Actor.isCurrentActor(source)||victim==null||!victim.isAlive()||party.incapacitated(victim)
                ||WarCommander.protects(victim)||path.sourcePos!=victim.pos
                ||!(cause instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.Boulder))return;
        for(int i=1;i<=Math.min(path.dist,1);i++){
            int cell=path.path.get(i);
            if(!auditedCell(cell,true,victim)||Dungeon.level.getTransition(cell)!=null
                    ||Dungeon.level.pit[cell]||!Dungeon.level.passable[cell])return;
        }
        throwChar(victim,path,1,false,false,new ReactiveImpact(source,cause),null,null,false,true);
    }

    /** Delayed original RapidWater uses the blob's scheduled action, not
     * the casting hero's current turn. Knockback never adds collision damage. */
    public static void throwCharForRapidWater(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.RapidWaterfall.RapidWater water,
                                              Hero owner,Char victim,Ballistica trajectory,int power){
        CoopParty party=CoopParty.active();
        if(party==null||water==null||!Actor.isCurrentActor(water)||owner==null||!party.contains(owner)
                ||!owner.isAlive()||party.incapacitated(owner)||victim==null||!victim.isAlive()
                ||victim instanceof Hero||victim.alignment==Char.Alignment.ALLY||WarCommander.protects(victim)
                ||victim.rejectsAttackDelivery(owner)||trajectory.sourcePos!=victim.pos
                ||water.coopEffectOwnerAt(victim.pos)!=owner||Char.hasProp(victim,Char.Property.BOSS)
                ||Char.hasProp(victim,Char.Property.BOSS_MINION))return;
        int dist=Math.min(trajectory.dist,power);
        for(int i=1;i<=dist;i++)if(!auditedCell(trajectory.path.get(i),true,victim))return;
        throwChar(victim,trajectory,power,true,false,new ReactiveImpact(owner,water),null,null,false,true);
    }
    private static final class ReactiveImpact {
        final Char owner;final Object source;
        ReactiveImpact(Char owner,Object source){this.owner=owner;this.source=source;}
    }

    private static final class LeapImpact {
        final Hero owner;
        LeapImpact(Hero owner){this.owner=owner;}
    }

	/** Resolve a no-collision-damage push before the caller computes a second landing. */
	public static void placeKnockbackImmediately(Char ch, Ballistica trajectory, int power, Object cause,
	                                             KnockbackCallback callback) {
		throwChar(ch, trajectory, power, false, false, cause, null, callback, false, true);
	}

	private static void throwChar(final Char ch, final Ballistica trajectory, int power,
	                              boolean closeDoors, boolean collideDmg, Object cause,
	                              final Callback callback, final KnockbackCallback knockbackCallback,
	                              boolean startImmediately, boolean immediatePlacement) {
		if (ch.properties().contains(Char.Property.BOSS)) {
			power = (power+1)/2;
		}

		int dist = Math.min(trajectory.dist, power);

		boolean collided = dist == trajectory.dist;

		if (dist <= 0
				|| ch.rooted
				|| ch.properties().contains(Char.Property.IMMOVABLE)) {
			completeKnockback(callback, knockbackCallback, true, 0);
			return;
		}

		//large characters cannot be moved into non-open space
		if (Char.hasProp(ch, Char.Property.LARGE)) {
			for (int i = 1; i <= dist; i++) {
				if (!Dungeon.level.openSpace[trajectory.path.get(i)]){
					dist = i-1;
					collided = true;
					break;
				}
			}
		}

		if (Actor.findChar(trajectory.path.get(dist)) != null){
			dist--;
			collided = true;
		}

		if (dist < 0) {
			completeKnockback(callback, knockbackCallback, true, 0);
			return;
		}

		final int newPos = trajectory.path.get(dist);
        final boolean coopHeroPit=CoopParty.active()!=null&&ch instanceof Hero
                &&CoopParty.active().contains(ch)&&Dungeon.level.pit[newPos]&&!ch.flying;
        // When the original trajectory ends in a pit, retain all valid
        // displacement before the hole. Choose the last safe bank on that
        // trajectory, never a teammate or a new trap.
        int bank=-1;
        if(coopHeroPit)for(int i=dist-1;i>=0;i--){
            int candidate=trajectory.path.get(i);
            Level f=Dungeon.level;
            if(f.insideMap(candidate)&&f.passable[candidate]&&!f.pit[candidate]&&!f.solid[candidate]
                    &&f.traps.get(candidate)==null&&f.getTransition(candidate)==null
                    &&(Actor.findChar(candidate)==null||Actor.findChar(candidate)==ch)){
                bank=candidate;break;
            }
        }
        final int lastBank=bank;

		if (newPos == ch.pos) {
			completeKnockback(callback, knockbackCallback, true, 0);
			return;
		}

		final int finalDist = dist;
		final boolean finalCollided = collided && collideDmg;
		final int initialpos = ch.pos;
		final CharSprite pushingSprite = ch.sprite;
        final Char coopCaster=cause instanceof WandOfBlastWave && ((WandOfBlastWave)cause).cooperativePhysicalCast()
                ? ((WandOfBlastWave)cause).caster():cause instanceof LeapImpact?((LeapImpact)cause).owner:cause instanceof GeyserImpact?((GeyserImpact)cause).owner:
                cause instanceof ReactiveImpact?((ReactiveImpact)cause).owner:null;
        if(coopCaster!=null&&!auditedCell(newPos,true,ch)){
            // Exceptional movement callbacks may change a landing after preflight.
            completeKnockback(callback,knockbackCallback,false,0);return;
        }

		Callback land = new Callback() {
			public void call() {
				boolean pushSpriteInvalid = pushingSprite == null
						|| ch.sprite != pushingSprite || pushingSprite.parent == null;
				boolean resultTargetInvalid = knockbackCallback != null
						&& (!ch.isAlive() || Actor.findById(ch.id()) != ch);
				if (WarCommander.protects(ch) || !immediatePlacement && pushSpriteInvalid || resultTargetInvalid || initialpos != ch.pos
						|| Actor.findChar(newPos) != null) {
					//something caused movement or added chars before pushing resolved, cancel to be safe.
					if (!pushSpriteInvalid) pushingSprite.place(ch.pos);
					completeKnockback(callback, knockbackCallback, false, 0);
					return;
				}
				int oldPos = ch.pos;
				ch.pos = newPos;
                CoopParty party=CoopParty.active();
                if(party!=null&&party.contains(ch)){
                    Hero moved=(Hero)ch;party.onMove(moved,oldPos);moved.interrupt();
                    party.noteFriendlyAction(party.contains(coopCaster)?coopCaster:CoopParty.summonOwner(coopCaster),moved);
                }
			AgentMinGameplayDiagnostics trace = AgentMinGameplayDiagnostics.current();
			if (trace != null) trace.knockback(ch.diagnosticId(), oldPos, newPos);
                // Falling into an open pit isn't a wall collision. Resolve
                // the real landing injury only after the seat is on safe
                // ground, so a lethal hit can follow normal rescue rules.
                if(coopHeroPit&&ch.isAlive())Chasm.coopForcedChasm((Hero)ch,lastBank);
				if (finalCollided && !coopHeroPit && ch.isActive()) {
					ch.damage(Random.NormalIntRange(finalDist, 2*finalDist), new Knockback(coopCaster), DamageTag.PHYSICAL, DamageTag.NO_ARMOR);
					if (ch.isActive()) {
						Paralysis.prolong(ch, Paralysis.class, 1 + finalDist/2f);
					} else if (ch == Dungeon.hero){
						if (cause instanceof WandOfBlastWave){
							Badges.validateDeathFromFriendlyMagic();
						}
						GLog.n(Messages.get(WandOfBlastWave.class, "knockback_ondeath"));
						Dungeon.fail(cause instanceof GeyserImpact?((GeyserImpact)cause).source:cause instanceof ReactiveImpact?((ReactiveImpact)cause).source:cause);
					}
				}
				if (closeDoors && Dungeon.level.map[oldPos] == Terrain.OPEN_DOOR){
					Door.leave(oldPos);
				}
				if(!coopHeroPit&&(CoopParty.active()==null||ch.isAlive()))Dungeon.level.occupyCell(ch);
                if(coopCaster!=null)CoopParty.active().refreshVision();
				if (ch.sprite != null && ch.sprite == pushingSprite) {
					pushingSprite.place(ch.pos);
				}
				if (ch == Dungeon.hero){
					Dungeon.observe();
					GameScene.updateFog();
				} else if (Dungeon.level.heroFOV[initialpos] != Dungeon.level.heroFOV[newPos]){
					Dungeon.observe();
				}
				completeKnockback(callback, knockbackCallback, true, coopHeroPit?Dungeon.level.distance(initialpos,ch.pos):finalDist);
			}
		};
		if (immediatePlacement) {
			land.call();
			return;
		}
		Pushing pushing = new Pushing(ch, ch.pos, newPos, land);
		if (startImmediately) {
			pushing.startImmediately();
		} else {
			Actor.add(pushing);
		}
	}

	private static void completeKnockback(Callback callback,
	                                       KnockbackCallback knockbackCallback,
	                                       boolean resolvedByThisPush, int actualDistance) {
		if (callback != null) callback.call();
		if (knockbackCallback != null) {
			knockbackCallback.call(resolvedByThisPush, actualDistance);
		}
	}

	public static class Knockback implements Char.DeathAttribution {
        private final Char caster;
        public Knockback(){this(null);}
        private Knockback(Char caster){this.caster=caster;}
        @Override public Char responsibleChar(Char victim){return caster;}
    }

	@Override
	public void onHit(MagesStaff staff, Char attacker, Char defender, int damage) {

		if (defender.buff(Paralysis.class) != null && defender.buff(BWaveOnHitTracker.class) == null){
			defender.buff(Paralysis.class).detach();
            Hero owner = CoopParty.active() == null ? Dungeon.hero : attacker instanceof Hero ? (Hero)attacker : null;
            int dmg = Hero.heroDamageIntRange(owner,8+2*buffedLvl(),12+3*buffedLvl());
			int procDamage=Math.round(procChanceMultiplier(attacker) * dmg);
            if(CoopParty.active()!=null&&owner!=null)
                defender.damageFromHeroCast(owner,procDamage,this,DamageTag.MAGICAL);
            else defender.damage(procDamage,this,DamageTag.MAGICAL);
			if (attacker.sprite != null) BlastWave.blast(defender.pos);
			Sample.INSTANCE.play( Assets.Sounds.BLAST );

			//brief immunity, to prevent stacking absurd damage with it with things like para gas
			Buff.prolong(defender, BWaveOnHitTracker.class, 3f);
		}
	}

	public static class BWaveOnHitTracker extends FlavourBuff{}

	@Override
	public String upgradeStat2(int level) {
		return Integer.toString(3 + level);
	}

	@Override
	public void fx(Ballistica bolt, Callback callback) {
		if (!hasCastVisuals()) { callback.call(); return; }
		MagicMissile.boltFromChar( caster().sprite.parent,
				MagicMissile.FORCE,
				caster().sprite,
				bolt.collisionPos,
				callback);
		Sample.INSTANCE.play(Assets.Sounds.ZAP);
	}

	@Override
	public void staffFx(MagesStaff.StaffParticle particle) {
		particle.color( 0x664422 ); particle.am = 0.6f;
		particle.setLifespan(3f);
		particle.speed.polar(Random.Float(PointF.PI2), 0.3f);
		particle.setSize( 1f, 2f);
		particle.radiateXY(2.5f);
	}

	public static class BlastWave extends Image {

		private static final float TIME_TO_FADE = 0.2f;

		private float time;
		private float size;

		public BlastWave(){
			super(Effects.get(Effects.Type.RIPPLE));
			origin.set(width / 2, height / 2);
		}

		public void reset(int pos, float size) {
			revive();

			x = (pos % Dungeon.level.width()) * DungeonTilemap.SIZE + (DungeonTilemap.SIZE - width) / 2;
			y = (pos / Dungeon.level.width()) * DungeonTilemap.SIZE + (DungeonTilemap.SIZE - height) / 2;

			resetColor();
			scale.set(0);

			time = TIME_TO_FADE;
			this.size = size;
		}

		@Override
		public void update() {
			super.update();

			if ((time -= Game.elapsed) <= 0) {
				kill();
			} else {
				float p = time / TIME_TO_FADE;
				alpha(p);
				scale.y = scale.x = (1-p)*size;
			}
		}

		public static void blast(int pos) {
			blast(pos, 3);
		}

		public static void blast(int pos, float radius) {
			blast(pos, radius, -1);
		}

		public static void blast(int pos, float radius, int hardLight){
			Group parent = Dungeon.hero.sprite.parent;
			BlastWave b = (BlastWave) parent.recycle(BlastWave.class);
			parent.bringToFront(b);
			b.reset(pos, radius);
			if (hardLight != -1){
				b.hardlight(hardLight);
			}
		}

	}
}
