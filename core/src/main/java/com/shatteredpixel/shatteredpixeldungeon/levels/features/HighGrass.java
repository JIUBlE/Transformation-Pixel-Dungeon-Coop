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

package com.shatteredpixel.shatteredpixeldungeon.levels.features;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ArmoredStatue;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RotLasher;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Camouflage;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SandalsOfNature;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Berry;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.PetrifiedSeed;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level.Feeling;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class HighGrass {
	
	//prevents items dropped from grass, from trampling that same grass.
	//yes this is a bit ugly, oh well.
	private static boolean freezeTrample = false;

	private static void dropLoot(Level level, Item item, int pos) {
		Heap heap = level.drop(item, pos);
		if (heap.sprite != null) heap.sprite.drop();
	}

	public static void trample( Level level, int pos ) {
		
		if (freezeTrample) return;
		
		Char ch = Actor.findChar(pos);
        CoopParty party=CoopParty.active();
        Hero owner=party==null?hero:ch instanceof Hero&&party.contains(ch)?(Hero)ch:null;
		
		if (level.map[pos] == Terrain.FURROWED_GRASS){
			if (ch instanceof Hero && (((Hero) ch).heroClass == HeroClass.HUNTRESS
					|| (owner != null && owner.subClass.is(HeroSubClass.WARDEN)))){
				//Do nothing
				freezeTrample = true;
			} else {
				Level.set(pos, Terrain.GRASS);
			}
			
		} else {
			if (level instanceof TowerLevel && level.feeling == Feeling.THORNS && ch != null) {
				Buff.affect(ch, Bleeding.class).set(Random.IntRange(3, 5));
			}
			if(owner != null && owner.pointsNegative(Talent.THORNS_SPRANG)>Random.Int(10) && ch instanceof Hero){
				Buff.affect(ch, Bleeding.class).set(1);
			}
			if(owner != null && owner.pointsNegative(Talent.GRASS_MOB)>Random.Int(10)){
				ArrayList<Integer> respawnPoints = new ArrayList<>();
				for (int i = 0; i < PathFinder.NEIGHBOURS9.length; i++) {
					int p = pos + PathFinder.NEIGHBOURS9[i];
					if (Actor.findChar( p ) == null && Dungeon.level.passable[p]) {
						respawnPoints.add( p );
					}
				}
				if(party!=null){
                    respawnPoints.removeIf(c->!level.insideMap(c)||level.pit[c]||level.traps.get(c)!=null
                            ||level.plants.get(c)!=null||level.getTransition(c)!=null);
                    if(!respawnPoints.isEmpty()){
                        RotLasher mob=new RotLasher();
                        mob.pos=Random.element(respawnPoints);
                        GameScene.add(mob);
                        if(Actor.findById(mob.id())!=mob)Actor.add(mob);
                    }
                } else if(!respawnPoints.isEmpty()){
                    int index = Random.index(respawnPoints);
                    if(Actor.findChar(index)==null){
					RotLasher mob = new RotLasher();
					GameScene.add( mob );
					ScrollOfTeleportation.appear( mob, respawnPoints.get( index ) );
                    }
				}



			}
			if ((ch instanceof Hero && ((Hero) ch).heroClass == HeroClass.HUNTRESS)
					|| (owner != null && owner.subClass.is(HeroSubClass.WARDEN))){
				Level.set(pos, Terrain.FURROWED_GRASS);
				freezeTrample = true;
			} else {
				Level.set(pos, Terrain.GRASS);
				if(ch instanceof Mob && owner != null && owner.pointsInTalent(Talent.WAKE_SNAKE)>Random.Int(10)){
					Snake mob=new Snake();
					GameScene.add( mob );
					AllyBuff.affectAndLoot(mob, owner, Corruption.class);
					ScrollOfTeleportation.appear( mob, pos );


				}

			}
			
			int naturalismLevel = 0;
			
			if (ch != null) {
				SandalsOfNature.Naturalism naturalism = ch.buff( SandalsOfNature.Naturalism.class );
				if (naturalism != null) {
					if (!naturalism.isCursed()) {
						naturalismLevel = naturalism.itemLevel() + 1;
						naturalism.charge();
					} else {
						naturalismLevel = -1;
					}
				}

				//berries try to drop on floors 2/3/4/6/7/8, to a max of 4/6
				if (ch instanceof Hero && ((Hero) ch).hasTalent(Talent.NATURES_BOUNTY)){
					int berriesAvailable = 2 + 2*((Hero) ch).pointsInTalent(Talent.NATURES_BOUNTY);

					Talent.NatureBerriesDropped dropped = Buff.affect(ch, Talent.NatureBerriesDropped.class);
					berriesAvailable -= dropped.count();

					if (berriesAvailable > 0) {
						int targetFloor = 2 + 2 * ((Hero) ch).pointsInTalent(Talent.NATURES_BOUNTY);
						targetFloor -= berriesAvailable;
						targetFloor += (targetFloor >= 5) ? 3 : 2;

						//If we're behind: 1/10, if we're on page: 1/30, if we're ahead: 1/90
						boolean droppingBerry = false;
						if (Dungeon.scalingDepth() > targetFloor) droppingBerry = Random.Int(10) == 0;
						else if (Dungeon.scalingDepth() == targetFloor) droppingBerry = Random.Int(30) == 0;
						else if (Dungeon.scalingDepth() < targetFloor) droppingBerry = Random.Int(90) == 0;

						if (droppingBerry) {
							dropped.countUp(1);
							dropLoot(level, new Berry(), pos);
						}
					}

				}
			}

			//grass gives 1/3 the normal amount of loot in fungi level
			if (Dungeon.level instanceof MiningLevel
					&& Blacksmith.Quest.Type() == Blacksmith.Quest.FUNGI
					&& Random.Int(3) != 0){
				naturalismLevel = -1;
			}
			
			if (naturalismLevel >= 0) {
				// Seed, scales from 1/25 to 1/9
				float lootChance = 1/(25f - naturalismLevel*4f);
				if (VaultLevel.isActive()) lootChance /= 3;
				if(naturalismLevel>0 && owner != null && owner.hasTalent(Talent.JOURNEY_NATURE)){
					lootChance*=1.5f;
				}

				// absolute max drop rate is ~1/6.5 with footwear of nature, ~1/18 without
				lootChance *= party==null?PetrifiedSeed.grassLootMultiplier():PetrifiedSeed.grassLootMultiplier(owner);
				if(Dungeon.isChallenged(Challenges.NO_HERBALISM) && Dungeon.isChallenged(Challenges.EXTREME_ENVIRONMENT)){
					lootChance *= 0.5f;
				}

				float stoneChance = party==null?PetrifiedSeed.stoneInsteadOfSeedChance():PetrifiedSeed.stoneInsteadOfSeedChance(owner);
				if (level instanceof TowerLevel && level.feeling == Feeling.THORNS) {
					// Boost seeds only, preserving the trinket's absolute runestone drop chance.
					float multiplier = stoneChance + (1 - stoneChance) * 2.5f;
					lootChance *= multiplier;
					stoneChance /= multiplier;
				}
				if (Random.Float() < lootChance) {
					if (Random.Float() < stoneChance) {
						dropLoot(level, Generator.randomUsingDefaults(Generator.Category.STONE), pos);
					} else {
						dropLoot(level, Generator.random(Generator.Category.SEED), pos);
					}
				}
				
				// Dew, scales from 1/6 to 1/4
				lootChance = 1/(6f -naturalismLevel/2f);

				//grassy levels spawn half as much dew
				if (Dungeon.level != null && Dungeon.level.feeling == Level.Feeling.GRASS){
					lootChance /= 2;
				}

				if (Random.Float() < lootChance) {
					dropLoot(level, new Dewdrop(), pos);
				}
			}

			if (ch != null) {
				Camouflage.activate(ch, ch.glyphLevel(Camouflage.class));
			}
			
		}
		
		freezeTrample = false;

		if (com.watabou.noosa.Game.instance!=null && ShatteredPixelDungeon.scene() instanceof GameScene) {
			GameScene.updateMap(pos);

			CellEmitter.get(pos).burst(LeafParticle.LEVEL_SPECIFIC, 4);
			if (Dungeon.level.heroFOV[pos]) Dungeon.observe();
		}
	}
}
