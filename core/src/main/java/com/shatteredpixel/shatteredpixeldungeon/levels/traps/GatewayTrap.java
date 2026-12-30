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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Honeypot;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class GatewayTrap extends Trap {
	public static final boolean GENERATION_AVOIDS_CLOSED_SPACES = true;

	{
		color = TEAL;
		shape = CROSSHAIR;

		disarmedByActivation = false;
		avoidsClosedSpaces = GENERATION_AVOIDS_CLOSED_SPACES;
	}

	private int telePos = -1;
	private transient boolean coopActivating;

	@Override
	public void activate() {
		boolean coop = com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active() != null;
		if (coop && coopActivating) return;
		if (coop) coopActivating = true;
		try { activateGateway(coop); }
		finally { if (coop) coopActivating = false; }
	}

	private void activateGateway(boolean coop) {
		if (telePos == -1){
			for (int i : PathFinder.NEIGHBOURS9){
				Char ch = Actor.findChar(pos + i);
				if (ch != null && (!coop||teleportTargetAllowed(ch))){
					if (ch instanceof Ghost) {
						((Ghost) ch).teleportWithinQuestArea();
					} else if (coop?teleportTarget(ch,pos):ScrollOfTeleportation.teleportChar(ch)) {
						if (ch instanceof Mob && ((Mob) ch).state == ((Mob) ch).HUNTING) {
							((Mob) ch).state = ((Mob) ch).WANDERING;
							Buff.prolong(ch, Trap.HazardAssistTracker.class, HazardAssistTracker.DURATION);
						}
						telePos = ch.pos;
						break;
					}
				}
				Heap heap = Dungeon.level.heaps.get(pos + i);
				if (heap != null && heap.type == Heap.Type.HEAP&&(!coop||teleportHeapAllowed(heap))){
					int cell = coop?coopItemAnchor():Dungeon.level.randomRespawnCell( null );

					if (coop && (cell == -1||!com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack.canMoveTopForCoop(heap,cell))) continue;
					Item item = heap.pickUp();

					if (cell != -1) {
						Dungeon.level.drop( item, cell );
                        if(coop&&item instanceof Honeypot.ShatteredPot)
                            ((Honeypot.ShatteredPot)item).movePot(heap.pos,cell);
						telePos = cell;
						break;
					}
				}
			}
		}

		if (telePos != -1){

			ArrayList<Integer> telePositions = new ArrayList<>();
			for (int i : PathFinder.NEIGHBOURS8){
				if ((!coop || coopLanding(telePos+i)) && Dungeon.level.passable[telePos+i]
						&& Actor.findChar( telePos+i ) == null){
					telePositions.add(telePos+i);
				}
			}
			Random.shuffle(telePositions);

			if ((!coop || coopLanding(telePos)) && Dungeon.level.passable[telePos]
					&& Actor.findChar( telePos ) == null){
				telePositions.add(0, telePos);
			}

			ArrayList<Integer> largeCharPositions = new ArrayList<>();
			for (int pos : telePositions){
				if (Dungeon.level.openSpace[pos]){
					largeCharPositions.add(pos);
				}
			}

			for (int i : PathFinder.NEIGHBOURS9){

				Char ch = Actor.findChar(pos + i);
				if (ch != null && !Char.hasProp(ch, Char.Property.IMMOVABLE)&&(!coop||teleportTargetAllowed(ch))){
					if (ch instanceof Ghost) {
						((Ghost) ch).teleportWithinQuestArea();
					} else {
						int newPos = -1;
						if (Char.hasProp(ch, Char.Property.LARGE)){
							if (!largeCharPositions.isEmpty()){
								newPos = largeCharPositions.get(0);
							}
						} else {
							if (!telePositions.isEmpty()) {
								newPos = telePositions.get(0);
							}
						}

						if (newPos != -1){
                            // In co-op, different landing paths can become obstructed by terrain
                            // changes. Retry only available cells and never duplicate an occupant.
                            if(coop){
                                ArrayList<Integer> candidates=Char.hasProp(ch,Char.Property.LARGE)?largeCharPositions:telePositions;
                                newPos=-1;
                                for(int candidate:new ArrayList<>(candidates))
                                    if(ScrollOfTeleportation.teleportToLocation(ch,candidate)){
                                        newPos=candidate;
                                        if(coopReclaimOwner()!=null)
                                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active().noteFriendlyAction(coopReclaimOwner(),ch);
                                        break;
                                    }
                                if(newPos!=-1){
                                    telePositions.remove((Integer)newPos);largeCharPositions.remove((Integer)newPos);
                                    if(ch instanceof Mob && ((Mob)ch).state==((Mob)ch).HUNTING)((Mob)ch).state=((Mob)ch).WANDERING;
                                }
                            }else{
							telePositions.remove((Integer)newPos);
							largeCharPositions.remove((Integer)newPos);

							if (ScrollOfTeleportation.teleportToLocation(ch, newPos)){
								if (ch instanceof Mob && ((Mob) ch).state == ((Mob) ch).HUNTING) {
									((Mob) ch).state = ((Mob) ch).WANDERING;
								}
							}
                            }
						}
					}
				}

				Heap heap = Dungeon.level.heaps.get(pos + i);
                if (heap != null && heap.type == Heap.Type.HEAP&&(!coop||teleportHeapAllowed(heap))){
                    if(coop&&!com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack.canMoveTopForCoop(heap,telePos))continue;
                    Item item = heap.pickUp();
					Dungeon.level.drop( item, telePos );
					if (item instanceof Honeypot.ShatteredPot){
						((Honeypot.ShatteredPot)item).movePot(coop?heap.pos:pos, telePos);
					}
					Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
					if (!coop) CellEmitter.get(pos).burst(Speck.factory(Speck.LIGHT), 4);
				}
			}
		}

	}

	// Keep item-seeded anchors on the same connected component as the gate.
    private int coopItemAnchor(){
        PathFinder.buildDistanceMap(pos,com.watabou.utils.BArray.or(Dungeon.level.passable,Dungeon.level.avoid,null));
        ArrayList<Integer> candidates=new ArrayList<>();
        for(int c=0;c<Dungeon.level.length();c++)
            if(coopLanding(c)&&Dungeon.level.passable[c]&&PathFinder.distance[c]!=Integer.MAX_VALUE
                    &&Actor.findChar(c)==null&&!Dungeon.level.secret[c])candidates.add(c);
        return candidates.isEmpty()?-1:Random.element(candidates);
    }

    // Do not recursively chain permanent gateways or land in a pit.
	private boolean coopLanding(int cell) {
		Trap t = Dungeon.level.traps.get(cell);
        // Player-caused placement may use only audited pressure cells,
        // not trigger another unknown trap/plant/quest mechanism through
        // a randomly chosen adjacent anchor. Natural permanent gateways
        // retain their existing co-op destination rules.
		return Dungeon.level.insideMap(cell) && !Dungeon.level.pit[cell]
				&& (t == null || !t.active) && Dungeon.level.distance(pos,cell) > 1
                && (coopReclaimOwner()==null || (!Dungeon.level.secret[cell]&&coopOrdinarySummonPressure(cell)));
	}

	private static final String TELE_POS = "tele_pos";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TELE_POS, telePos);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		telePos = bundle.getInt(TELE_POS);
	}
}
