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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Honeypot;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;

public class DisarmingTrap extends Trap{

	{
		color = RED;
		shape = LARGE_DOT;
	}

    // The cooperative callback uses the actual pressure occupant, never
    // Dungeon.hero as an implicit target. Retain original native solo below.
    private static com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty room(){return com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();}
    private static boolean auditedGround(Item item){
        if(item==null||item.unique||item.whaleOwner()!=0||item.isExtractionRaidLoot()||item.quantity()<=0
                ||com.shatteredpixel.shatteredpixeldungeon.Challenges.isItemBlocked(item))return false;
        if(item instanceof KindOfWeapon)return com.shatteredpixel.shatteredpixeldungeon.actors.CoopFloorDriver.nativeDisarmWeaponAllowed((KindOfWeapon)item);
        // Exact ordinary stationary item families. No bombs/fuses, honeypots,
        // linked quest markers or special containers are detached here.
        return item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor
                ||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring
                ||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion
                ||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll
                ||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.Food
                ||item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.Gold.class;
    }
    private static boolean auditedEquipment(Hero owner){
        KindOfWeapon weapon=owner.belongings.weapon;
        return owner.flying||weapon==null||weapon.cursed||(!owner.belongings.lostInventory()||weapon.keptThroughLostInventory(owner))
                &&room().ownerOf(weapon)==owner&&weapon!=owner.belongings.secondWep
                &&com.shatteredpixel.shatteredpixeldungeon.actors.CoopFloorDriver.nativeDisarmWeaponAllowed(weapon);
    }
    public static boolean coopLandingAllowed(Hero owner,int cell){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=room();
        if(party==null||owner==null||!party.contains(owner)||party.incapacitated(owner)||Dungeon.branch!=0
                ||Dungeon.level==null||!Dungeon.level.insideMap(cell)||Dungeon.level.locked||Dungeon.bossLevel()||!auditedEquipment(owner))return false;
        Trap trap=Dungeon.level.traps.get(cell);if(trap==null||trap.getClass()!=DisarmingTrap.class||!trap.active)return false;
        Heap heap=Dungeon.level.heaps.get(cell);return heap==null||heap.type!=Heap.Type.HEAP||auditedGround(heap.peek());
    }
    private static boolean destinationAllowed(int cell){
        com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=Dungeon.level;
        if(cell<0||!floor.insideMap(cell)||!floor.passable[cell]||floor.pit[cell]||floor.getTransition(cell)!=null||Actor.findChar(cell)!=null)return false;
        Trap trap=floor.traps.get(cell);if(trap!=null&&trap.active)return false;
        Heap heap=floor.heaps.get(cell);
        if(heap!=null){if(heap.type!=Heap.Type.HEAP)return false;for(Item item:heap.items)if(!auditedGround(item))return false;}
        return true;
    }
    private void mapDestination(Hero owner,int cell,boolean mapped){
        for(int offset:PathFinder.NEIGHBOURS9)if(Dungeon.level.insideMap(cell+offset))room().noteDisarmCell(owner,cell+offset,mapped);
        GameScene.updateFog(cell,1);
    }
    private static void unsupported(){GLog.w("Co-op disarming: special relocation unavailable; item retained.");}
    private void animateCoop(){
        Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
        if(com.watabou.noosa.Game.instance!=null&&com.watabou.noosa.Game.scene() instanceof GameScene)
            CellEmitter.get(pos).burst(Speck.factory(Speck.LIGHT),4);
    }
    private boolean ordinaryStatueAllowed(Statue statue){
        if(statue.getClass()!=Statue.class&&statue.getClass()!=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ArmoredStatue.class)return false;
        if(statue.weapon()==null||!auditedGround(statue.weapon()))return false;
        if(statue instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ArmoredStatue
                &&!auditedGround(((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ArmoredStatue)statue).armor()))return false;
        Trap t=Dungeon.level.traps.get(pos);
        if(t!=null&&t.active)return false;
        Heap heap=Dungeon.level.heaps.get(pos);
        if(heap!=null){
            if(heap.type!=Heap.Type.HEAP)return false;
            for(Item item:heap.items)if(!auditedGround(item))return false;
        }
        return true;
    }
    private void activateCoop(){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=room();
        Char occupant=Actor.findChar(pos);
        Hero owner=occupant instanceof Hero&&party.contains(occupant)&&occupant.isAlive()&&!party.incapacitated(occupant)
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(occupant)
                &&!coopReclaimBlocks(occupant)?(Hero)occupant:null;
        // A reclaimed trap's environmental ground loot is independent of
        // its actual protected target. Only the caster learns this ground clue.
        Hero groundObserver=coopReclaimOwner()==null?owner:coopReclaimOwner();
        Heap heap=Dungeon.level.heaps.get(pos);
        if(heap!=null&&heap.type==Heap.Type.HEAP){
            Item item=heap.peek();
            if(!auditedGround(item))unsupported();else{
                // Native ordinary heap fling uses one random respawn cell.
                int cell=Dungeon.level.randomRespawnCell(null);
                if(cell!=-1){if(!destinationAllowed(cell))unsupported();else{
                    Item physical=heap.pickUp();if(physical!=item)throw new IllegalStateException("Disarmed ground item identity changed");
                    if(physical instanceof KindOfWeapon)((KindOfWeapon)physical).clearCoopDisarmClue();
                    Heap dropped=Dungeon.level.drop(physical,cell);dropped.seen=true;
                    if(groundObserver!=null&&physical instanceof KindOfWeapon&&dropped.items.contains(physical))((KindOfWeapon)physical).markCoopDisarmed(groundObserver,dropped.pos);
                    mapDestination(groundObserver,dropped.pos,false);animateCoop();
                }}
            }
        }
        // Ordinary statues use the native cooperative death, resurrection
        // and physical loot path; special subclasses remain unadmitted.
        if(occupant instanceof Statue){
            if(coopNaturalTargetBlocked(occupant)||coopReclaimBlocks(occupant))return;
            if(!ordinaryStatueAllowed((Statue)occupant)){unsupported();return;}
            Hero caster=coopReclaimOwner();
            if(caster==null)occupant.die(this);
            else party.combatStats().withActorEffect(caster,occupant,this,()->occupant.die(this));
            animateCoop();return;
        }
        if(owner==null||owner.flying)return;
        KindOfWeapon weapon=owner.belongings.weapon;
        if(weapon==null||weapon.cursed)return;
        if(!auditedEquipment(owner)){unsupported();return;}
        int cell=-1,tries=50;
        // Original native target search: unseen respawn and graph distance
        // 10..20, rejecting unsafe co-op destinations within the same
        // search budget (other actors, transitions, special heaps and traps).
        // Bound the original pathological all--1 loop as no target.
        do{
            cell=Dungeon.level.randomRespawnCell(null);
            if(tries--<0)return;
            PathFinder.buildDistanceMap(pos,Dungeon.level.passable);
        }while(cell==-1||PathFinder.distance[cell]<10||PathFinder.distance[cell]>20||!destinationAllowed(cell));
        if(tries<0)return;
        // The same native primary slot detach, plus scoped quickslots and
        // the Mage staff's real recharge callback (no orphan charger).
        if(weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff){
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff staff=(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff)weapon;
            if(staff.wand()!=null){owner.quickSlots().clearItem(staff.wand());staff.wand().stopCharging();}
        }
        owner.belongings.disarmWeapon();owner.quickSlots().clearItem(weapon);
        Heap dropped=Dungeon.level.drop(weapon,cell);
        if(dropped==null||dropped.type!=Heap.Type.HEAP||!dropped.items.contains(weapon)||party.ownerOf(weapon)!=null)
            throw new IllegalStateException("Native disarmed weapon did not land intact");
        dropped.seen=true;weapon.markCoopDisarmed(owner,dropped.pos);mapDestination(owner,dropped.pos,true);
        if(coopReclaimOwner()!=null)party.noteFriendlyAction(coopReclaimOwner(),owner);
        GLog.w(Messages.get(this,"disarm"));animateCoop();
    }

	@Override
	public void activate() {
        if(room()!=null){activateCoop();return;}
		Heap heap = Dungeon.level.heaps.get( pos );

		if (heap != null && heap.type == Heap.Type.HEAP){

			int cell;
			do {
				cell = Dungeon.level.randomRespawnCell(null);
			} while (cell != -1 && Dungeon.level.heaps.get( pos ) != null
						&& Dungeon.level.heaps.get( pos ).type != Heap.Type.HEAP);

			if (cell != -1) {
				Item item = heap.pickUp();
				Heap dropped = Dungeon.level.drop( item, cell );
				dropped.seen = true;
				if (item instanceof Honeypot.ShatteredPot){
					((Honeypot.ShatteredPot)item).movePot(pos, cell);
				}
				for (int i : PathFinder.NEIGHBOURS9) Dungeon.level.visited[cell+i] = true;
				GameScene.updateFog();
				Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
				CellEmitter.get(pos).burst(Speck.factory(Speck.LIGHT), 4);
			}
		}

		if (Actor.findChar(pos) instanceof Statue){
			Actor.findChar(pos).die(this);
			Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
			CellEmitter.get(pos).burst(Speck.factory(Speck.LIGHT), 4);
		}

		if (Dungeon.hero.pos == pos && !Dungeon.hero.flying){
			Hero hero = Dungeon.hero;
			KindOfWeapon weapon = hero.belongings.weapon;

			if (weapon != null && !weapon.cursed) {

				int cell;
				int tries = 50;
				do {
					cell = Dungeon.level.randomRespawnCell( null );
					if (tries-- < 0 && cell != -1) break;

					PathFinder.buildDistanceMap(pos, Dungeon.level.passable);
				} while (cell == -1 || PathFinder.distance[cell] < 10 || PathFinder.distance[cell] > 20);

				if (tries < 0){
					return;
				}

				hero.belongings.disarmWeapon();
				Dungeon.quickslot.clearItem(weapon);
				weapon.updateQuickslot();

				Dungeon.level.drop(weapon, cell).seen = true;
				for (int i : PathFinder.NEIGHBOURS9) {
					Dungeon.level.mapped[cell + i] = true;
				}
				GameScene.updateFog(cell, 1);

				GLog.w( Messages.get(this, "disarm") );

				Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
				CellEmitter.get(pos).burst(Speck.factory(Speck.LIGHT), 4);

			}
		}
	}
}
