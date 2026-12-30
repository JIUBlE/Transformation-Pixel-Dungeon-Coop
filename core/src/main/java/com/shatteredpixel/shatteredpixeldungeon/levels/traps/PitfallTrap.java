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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.PitfallParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;

import java.util.ArrayList;

public class PitfallTrap extends Trap {

	{
		color = RED;
		shape = DIAMOND;
	}

	@Override
	public void activate() {
		
		boolean towerFloor = Dungeon.branch == TowerLevel.BRANCH && Dungeon.depth > 1
				&& Dungeon.level instanceof TowerLevel && !(Dungeon.level instanceof TowerBossLevel);
		if (!towerFloor && (Dungeon.bossLevel() || Dungeon.depth <= 0
				|| Dungeon.depth > 25 || Dungeon.branch != 0)) {
			GLog.w(Messages.get(this, "no_pit"));
			return;
		}

		CoopParty party=CoopParty.active();
        Hero caster=coopReclaimOwner();
        Hero timerOwner=caster==null?Dungeon.hero:caster;
        if(party!=null){
            // A floor-owned trap timer needs an alive anchor even when the
            // original primary seat is a spectator.
            Char triggering=Actor.findChar(pos);
            if(caster==null&&triggering instanceof Hero&&party.contains(triggering)&&!party.incapacitated(triggering))timerOwner=(Hero)triggering;
            else if(party.incapacitated(timerOwner))timerOwner=party.heroes()[1];
            if(party.incapacitated(timerOwner))return;
        }
        DelayedPit p = Buff.append(timerOwner, DelayedPit.class, 1);
		p.depth = Dungeon.depth;
		p.branch = Dungeon.branch;
        p.coopCasterId=caster==null?0:caster.id();

		ArrayList<Integer> positions = new ArrayList<>();
		for (int i : PathFinder.NEIGHBOURS9){
			int cell = pos + i;
			if (!Dungeon.level.solid[cell] || Dungeon.level.passable[cell]){
				emitPitfall(cell, PitfallParticle.FACTORY4, 8);
				positions.add(pos+i);
			}
		}
		p.setPositions(positions);

		if (pos == Dungeon.hero.pos || party!=null&&Actor.findChar(pos) instanceof Hero&&party.contains(Actor.findChar(pos))){
			GLog.n(Messages.get(this, "triggered_hero"));
		} else if (Dungeon.level.heroFOV[pos]){
			GLog.n(Messages.get(this, "triggered"));
		}

	}

	private static void emitPitfall(int cell, Emitter.Factory particles, int amount) {
		Emitter emitter = GameScene.floorEmitter();
		if (emitter == null) return;
		PointF p = DungeonTilemap.tileToWorld(cell);
		emitter.pos(p.x, p.y, DungeonTilemap.SIZE, DungeonTilemap.SIZE);
		emitter.burst(particles, amount);
	}

	public static class DelayedPit extends FlavourBuff {

		{
			revivePersists = true;
		}

		public int[] positions = new int[0];
		public int depth;
		public int branch;

		public boolean ignoreAllies = false;
        // Source is independent of the hero carrying the native timer.
        private int coopCasterId;

		@Override
		public boolean act() {

			boolean herofell = false;
            CoopParty party=CoopParty.active();
            ArrayList<Hero> caught=new ArrayList<>();
            Hero caster=null;
            if(party!=null&&coopCasterId!=0){
                for(Hero h:party.heroes())if(h.id()==coopCasterId){caster=h;break;}
                if(caster==null)throw new IllegalStateException("missing reclaimed pitfall owner");
            }
			if (depth == Dungeon.depth && branch == Dungeon.branch && positions != null) {
				for (int cell : positions) {

					if (!Dungeon.level.insideMap(cell)
							|| (Dungeon.level.solid[cell] && !Dungeon.level.passable[cell])){
						continue;
					}

					emitPitfall(cell, PitfallParticle.FACTORY8, 12);

					Char ch = Actor.findChar(cell);
					//don't trigger on flying chars, or immovable neutral chars
					if (ch != null && !ch.flying
							&& !(ch.alignment == Char.Alignment.NEUTRAL && Char.hasProp(ch, Char.Property.IMMOVABLE))
							&& !(ch.alignment == Char.Alignment.ALLY && ignoreAllies)
                            && (party==null||!coopNaturalTargetBlocked(ch)&&!coopReclaimBlocks(caster,ch))) {
						if(party!=null&&ch instanceof Hero&&party.contains(ch)){
                            if(!party.incapacitated(ch)&&!caught.contains(ch))caught.add((Hero)ch);
                        }else if(ch==Dungeon.hero){
                            herofell=true;
                        }else if(ch instanceof Mob){
                            Chasm.mobFall((Mob)ch);
                        }
					}

					Heap heap = Dungeon.level.heaps.get(cell);
					if (heap != null && !ignoreAllies
							&& heap.type != Heap.Type.FOR_SALE
							&& heap.type != Heap.Type.LOCKED_CHEST
							&& heap.type != Heap.Type.CRYSTAL_CHEST) {
                        if(party!=null){
                            boolean bound=false;
                            for(Item item:heap.items)if(com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack.isCoopMarker(item)){bound=true;break;}
                            if(bound){
                                // The co-op pitfall is a same-floor forced fall. Preserve
                                // the unique recovery marker there, but retain the original
                                // drop-to-chasm action for every ordinary object in its heap.
                                for(Item item:new ArrayList<>(heap.items))
                                    if(!com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack.isCoopMarker(item)){
                                        heap.remove(item);Dungeon.dropToChasm(item);
                                    }
                                continue;
                            }
                        }
                        for (Item item : heap.items) {
                            Dungeon.dropToChasm(item);
                        }
						if(heap.sprite!=null){heap.sprite.kill();GameScene.discard(heap);heap.sprite.drop();}
						Dungeon.level.heaps.remove(cell);
					}

				}
			}

			// Resolve caught cooperative seats independently. A unilateral
            // trap cannot replace the room's shared map or teleport the peer.
            if(party!=null)for(Hero hero:caught)
                if(!party.incapacitated(hero)){
                    if(caster!=null)party.noteFriendlyAction(caster,hero);
                    Chasm.coopForcedPitfall(hero,caster);
                }
            //process solo hero falling last
            if (herofell){
				Chasm.heroFall(Dungeon.hero.pos);
			}

			detach();
			return !herofell;
		}

		public void setPositions(ArrayList<Integer> positions){
			this.positions = new int[positions.size()];
			for (int i = 0; i < this.positions.length; i++){
				this.positions[i] = positions.get(i);
			}
		}

		private static final String POSITIONS = "positions";
		private static final String DEPTH = "depth";
		private static final String BRANCH = "branch";

		private static final String IGNORE_ALLIES = "ignore_allies";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(POSITIONS, positions);
			bundle.put(DEPTH, depth);
			bundle.put(BRANCH, branch);
			bundle.put(IGNORE_ALLIES, ignoreAllies);
            bundle.put("coop_pit_caster",coopCasterId);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			positions = bundle.getIntArray(POSITIONS);
			depth = bundle.getInt(DEPTH);
			branch = bundle.getInt(BRANCH);
			ignoreAllies = bundle.getBoolean(IGNORE_ALLIES);
            coopCasterId=bundle.getInt("coop_pit_caster");
            if(coopCasterId<0)throw new IllegalStateException("invalid reclaimed pitfall owner");
		}

	}
}
