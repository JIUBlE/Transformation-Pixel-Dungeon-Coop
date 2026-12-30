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
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.Honeypot;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

public class DisintegrationTrap extends Trap {
	public static final boolean GENERATION_CAN_BE_HIDDEN = false;
	public static final boolean GENERATION_AVOIDS_CLOSED_SPACES = true;

	{
		color = VIOLET;
		shape = CROSSHAIR;
		canBeHidden = GENERATION_CAN_BE_HIDDEN;
		avoidsClosedSpaces = GENERATION_AVOIDS_CLOSED_SPACES;
	}

    public static boolean coopHeapAllowed(int cell){
        if(Dungeon.level==null||!Dungeon.level.insideMap(cell))return false;
        Heap heap=Dungeon.level.heaps.get(cell);
        if(heap==null||heap.type!=Heap.Type.HEAP)return true;
        // These exact native ground callbacks are not yet audited for
        // reclaimed ray provenance. Permit chest opening and ordinary
        // breakable items; never consume the spell and silently omit a
        // potion burst, honeypot transformation or another bomb fuse.
        for(Item item:heap.items){
            if(item.unique||item.isUpgradable()||item instanceof EquipableItem)continue;
            if(item instanceof Potion||item instanceof Bomb||item instanceof Honeypot.ShatteredPot)return false;
        }
        return true;
    }

    private void activateForCoop(CoopParty party){
        Hero owner=coopReclaimOwner();
        if(owner!=null&&!coopHeapAllowed(pos))throw new IllegalStateException("unverified reclaimed disintegration heap");
        Char target=coopProjectileTarget(party,pos);
        // Preserve the original callback at the ray origin, even when a
        // physically intervening hero is protected or no target is found.
        Heap heap=Dungeon.level.heaps.get(pos);
        if(heap!=null){if(owner==null)heap.explodeFromNaturalBlast();else heap.explode();}
        if(!projectileEligible(party,target)||coopNaturalTargetBlocked(target)||coopReclaimBlocks(owner,target))return;
        if(target instanceof Mob)Buff.prolong(target,Trap.HazardAssistTracker.class,HazardAssistTracker.DURATION);
        final int damage=Random.NormalIntRange(30,50)+scalingDepth();
        if(owner==null)target.damage(damage,this,damageTag());
        else party.combatStats().withActorEffect(owner,target,this,()->target.damage(damage,this,damageTag()));
    }

	@Override
	public void activate() {
        CoopParty party=CoopParty.active();
        if(party!=null){activateForCoop(party);return;}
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
		
		Heap heap = Dungeon.level.heaps.get(pos);
		if (heap != null) heap.explode();
		
		if (target != null) {
			if (target instanceof Mob){
				Buff.prolong(target, Trap.HazardAssistTracker.class, HazardAssistTracker.DURATION);
			}
			if (Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[target.pos]) {
				Sample.INSTANCE.play(Assets.Sounds.RAY);
				ShatteredPixelDungeon.scene().add(new Beam.DeathRay(DungeonTilemap.tileCenterToWorld(pos), target.sprite.center()));
			}
			target.damage( Random.NormalIntRange(30, 50) + scalingDepth(), this , damageTag());
			if (target == Dungeon.hero){
				Hero hero = (Hero)target;
				if (!hero.isAlive()){
					Badges.validateDeathFromGrimOrDisintTrap();
					Dungeon.fail( this );
					GLog.n( Messages.get(this, "ondeath") );
					if (reclaimed) Badges.validateDeathFromFriendlyMagic();
				}
			}
		}

	}

	static DamageTag damageTag() {
		return DamageTag.MAGICAL;
	}
}
