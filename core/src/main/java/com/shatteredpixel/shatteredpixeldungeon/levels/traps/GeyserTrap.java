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
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CursedFlame;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class GeyserTrap extends Trap {

	{
		color = TEAL;
		shape = DIAMOND;
	}

	public int centerKnockBackDirection = -1;
	public Object source = this;
    // Only a synchronous committed brew throw supplies a caster. Map traps
    // and other environmental activations retain their native behavior.
    public transient Hero coopCaster;
    private transient Char coopPhysicalCaster;
    /** Only the actual owner-bound copied Pressurized weapon may bind the
     * distinct, scheduled physical actor; a normal brew/trap keeps its
     * original explicit hero or unowned environment. */
    public void bindShadowCaster(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly clone,Hero owner){
        CoopParty party=CoopParty.active();
        if(party==null||owner==null||!party.contains(owner)||clone==null||!Actor.isCurrentActor(clone)
                ||com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.coopClone(owner)!=clone)
            throw new IllegalStateException("Invalid native copied geyser source");
        coopCaster=owner;coopPhysicalCaster=clone;
    }
    private Hero actualOwner(){return coopReclaimOwner()!=null?coopReclaimOwner():coopCaster;}
    private Char actualCaster(){return coopPhysicalCaster==null?actualOwner():coopPhysicalCaster;}

    /** Check every possible native push path before a reclaimed spell
     * is spent. The flood still changes ordinary terrain exactly as in the
     * original. Earlier knockbacks may vacate obstructions and the center
     * randomly chooses among directions after water conversion, so inspect
     * the entire terrain-limited potential trajectory, not one lucky roll.
     * Other original sources (natural traps, brews, clone proc) retain their
     * already separately verified native activation policies. */
    static boolean coopReclaimAllowed(Hero owner,int cell){
        CoopParty party=CoopParty.active();
        if(party==null||owner==null||!party.contains(owner)||Dungeon.level==null||!Dungeon.level.insideMap(cell))return false;
        for(int step:PathFinder.NEIGHBOURS9){
            int affected=cell+step;
            if(!Dungeon.level.insideMap(affected))continue;
            Char target=Actor.findChar(affected);
            if(target==null||!target.isAlive()||coopReclaimBlocks(owner,target)||target.rooted
                    ||Char.hasProp(target,Char.Property.IMMOVABLE))continue;
            int strength=Char.hasProp(target,Char.Property.BOSS)?1:2;
            if(step!=0){
                if(!reclaimedPushPathAllowed(target,affected,step,strength))return false;
            }else for(int direction:PathFinder.NEIGHBOURS8){
                // Any accessible center direction may become safe after
                // conversion. A solid barrier stops the original trajectory.
                if(!reclaimedPushPathAllowed(target,affected,direction,strength))return false;
            }
        }
        return true;
    }
    /**
     * An already committed ownerless chasm bottle selects exactly one original
     * destination before this internal check. Retain the entire physical bottle
     * if any native push may encounter an unaudited landing; never reroll,
     * suppress a chosen push, or reveal hidden contents through a free action.
     */
    public static boolean coopChasmLandingAllowed(int cell){
        CoopParty party=CoopParty.active();
        if(party==null||Dungeon.level==null||!Dungeon.level.insideMap(cell))return false;
        for(int step:PathFinder.NEIGHBOURS9){
            int affected=cell+step;
            if(!Dungeon.level.insideMap(affected))continue;
            Char target=Actor.findChar(affected);
            if(target==null||coopNaturalTargetBlocked(target)||target.rooted
                    ||Char.hasProp(target,Char.Property.IMMOVABLE))continue;
            int strength=Char.hasProp(target,Char.Property.BOSS)?1:2;
            // Water conversion or earlier native knockback may vacate
            // obstructions; inspect every terrain-limited future trajectory.
            if(step!=0){
                if(!reclaimedPushPathAllowed(target,affected,step,strength))return false;
            }else for(int direction:PathFinder.NEIGHBOURS8){
                if(!reclaimedPushPathAllowed(target,affected,direction,strength))return false;
            }
        }
        return true;
    }

    private static boolean reclaimedPushPathAllowed(Char target,int from,int direction,int power){
        if(!Dungeon.level.insideMap(from+direction))return true;
        // WONT_STOP covers a later vacated character; audit only cells the
        // native magic/physical ray can actually reach through terrain.
        int aim=from+direction;
        Ballistica path=new Ballistica(from,aim,Ballistica.WONT_STOP);
        int distance=0;
        for(int i=1;i<path.path.size()&&i<=power;i++){
            int cell=path.path.get(i);
            distance=i;
            if(Dungeon.level.solid[cell])break;
        }
        return WandOfBlastWave.coopElementalPathAllowed(target,path,distance);
    }

    private boolean hostileEffectAllowed(CoopParty party,Char target){
        if(coopReclaimOwner()!=null)return !coopReclaimBlocks(coopReclaimOwner(),target);
        return party==null||coopCaster==null||!party.blocksFriendlyEffect(coopCaster,target);
    }
    private void waterDamage(Char target,int amount){
        CoopParty party=CoopParty.active();
        if(party!=null&&party.contains(actualOwner()))
            party.combatStats().withActorEffect(actualCaster(),target,this,()->target.damage(amount,this,DamageTag.PHYSICAL,DamageTag.WATER));
        else target.damage(amount,this,DamageTag.PHYSICAL,DamageTag.WATER);
    }

	@Override
	public void activate() {
		if (CoopParty.active()==null) Splash.at( DungeonTilemap.tileCenterToWorld( pos ), -PointF.PI/2, PointF.PI/2, 0x5bc1e3, 100, 0.01f);
		Sample.INSTANCE.play(Assets.Sounds.GAS, 1f, 0.75f);

		Fire fire = (Fire) Dungeon.level.blobs.get(Fire.class);
		CursedFlame cursedFlame = (CursedFlame) Dungeon.level.blobs.get(CursedFlame.class);
		PathFinder.buildDistanceMap( pos, BArray.not( Dungeon.level.solid, null ), 2 );
		for (int i = 0; i < PathFinder.distance.length; i++) {
			if (PathFinder.distance[i] == 2 && Random.Int(3) > 0){
				Dungeon.level.setCellToWater(true, i);
				if (fire != null){
					fire.clear(i);
				}
				if (cursedFlame != null) cursedFlame.clear(i);
			} else if (PathFinder.distance[i] < 2){
				Dungeon.level.setCellToWater(true, i);
				if (fire != null){
					fire.clear(i);
				}
				if (cursedFlame != null) cursedFlame.clear(i);
			}
		}

		CoopParty party=CoopParty.active();
		// Authority pushes are synchronous. Snapshot original occupants so a pushed
		// character cannot be hit twice while the blast visits neighboring cells.
		Char center=Actor.findChar(pos);
		ArrayList<Char> neighbors=new ArrayList<>();
		for (int i : PathFinder.NEIGHBOURS8){
			if (!Dungeon.level.insideMap(pos + i)) continue;
			Char ch=Actor.findChar(pos+i);
			if(ch!=null)neighbors.add(ch);
		}
		for (Char ch : neighbors){
			if (ch != null){

				if (source == this && ch instanceof Mob){
					Buff.prolong(ch, Trap.HazardAssistTracker.class, HazardAssistTracker.DURATION);
				}

				//does the equivalent of a bomb's damage against fiery enemies.
				if (hostileEffectAllowed(party,ch)&&Char.hasProp(ch, Char.Property.FIERY)){
					int dmg = Random.NormalIntRange(5 + scalingDepth(), 10 + scalingDepth()*2);
					dmg *= 0.67f;
					if (!ch.isImmune(GeyserTrap.class)){
						waterDamage(ch,dmg);
					}
				}

				if (ch.isAlive()) {
					if (ch.buff(Burning.class) != null){
						ch.buff(Burning.class).detach();
					}

					//trace a ballistica to our target (which will also extend past them)
					Ballistica trajectory = new Ballistica(pos, ch.pos, Ballistica.STOP_TARGET);
					//trim it to just be the part that goes past them
					trajectory = new Ballistica(trajectory.collisionPos, trajectory.path.get(trajectory.path.size() - 1), Ballistica.PROJECTILE);
					//knock them back along that ballistica
					if(party!=null){
                        if(hostileEffectAllowed(party,ch))
                            WandOfBlastWave.throwCharForGeyser(ch,trajectory,2,source,actualCaster(),actualOwner());
                    }
					else WandOfBlastWave.throwChar(ch, trajectory, 2, true, true, source);
				}
			}
		}

		Char ch = party==null?Actor.findChar(pos):center;
		if (ch != null){
			if (source == this && ch instanceof Mob){
				Buff.prolong(ch, Trap.HazardAssistTracker.class, HazardAssistTracker.DURATION);
			}
			int targetpos = -1;
			if (centerKnockBackDirection != -1){
				targetpos = centerKnockBackDirection;
			} else if (ch == Dungeon.hero || party!=null && ch instanceof Hero && party.contains(ch)){
				//if it is the hero, random direction that isn't into a hazard
				ArrayList<Integer> candidates = new ArrayList<>();
				for (int i : PathFinder.NEIGHBOURS8){
					//add as a candidate if both cells on the trajectory are safe
					if (Dungeon.level.insideMap(pos + i) && Dungeon.level.insideMap(pos + i + i)
							&& !Dungeon.level.avoid[pos + i] && !Dungeon.level.avoid[pos + i + i]){
						candidates.add(pos + i);
					}
				}
				if (!candidates.isEmpty()){
					targetpos = Random.element(candidates);
				}
			} else {
				//random direction if it isn't the hero
				targetpos = pos + PathFinder.NEIGHBOURS8[Random.Int(8)];
			}
			if (targetpos != -1 && !Dungeon.level.insideMap(targetpos)) targetpos = -1;

			//does the equivalent of a bomb's damage against fiery enemies.
			if (hostileEffectAllowed(party,ch)&&Char.hasProp(ch, Char.Property.FIERY)){
				int dmg = Random.NormalIntRange(5 + scalingDepth(), 10 + scalingDepth()*2);
				if (!ch.isImmune(GeyserTrap.class)){
					waterDamage(ch,dmg);
				}
			}

			if (ch.isAlive()){
				if (ch.buff(Burning.class) != null){
					ch.buff(Burning.class).detach();
				}
			}
			if (ch.isAlive() && targetpos != -1){
				//trace a ballistica in the direction of our target
				Ballistica trajectory = new Ballistica(pos, targetpos, Ballistica.MAGIC_BOLT);
				//knock them back along that ballistica
				if(party!=null){
                        if(hostileEffectAllowed(party,ch))
                            WandOfBlastWave.throwCharForGeyser(ch,trajectory,2,source,actualCaster(),actualOwner());
                    }
				else WandOfBlastWave.throwChar(ch, trajectory, 2, true, true, source);
			}
		}
		if(party!=null)party.refreshVision();
	}
}
