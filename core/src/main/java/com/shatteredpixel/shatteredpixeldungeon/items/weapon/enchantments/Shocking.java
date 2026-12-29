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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.utils.BArray;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class Shocking extends Weapon.Enchantment {

	private static ItemSprite.Glowing WHITE = new ItemSprite.Glowing( 0xFFFFFF, 0.5f );

	@Override
	public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
		int level = Math.max( 0, weapon.buffedLvl() );

		// flat 33% proc chance, effect scales with level via damage dealt
		float procChance = (1/3f) * procChanceMultiplier(attacker);
		if (procChance(procChance)) {

			float powerMulti = Math.max(1f, procChance);
			
			affected.clear();
			arcs.clear();
			
			arc(attacker, defender, 2, affected, arcs);
			
			affected.remove(defender); //defender isn't hurt by lightning
            CoopParty party=CoopParty.active();
			for (Char ch : affected) {
                boolean allowed=party==null?ch.alignment!=attacker.alignment:
                        ch.isAlive()&&!party.incapacitated(ch)&&!party.blocksFriendlyEffect(attacker,ch)
                                &&(ch.alignment!=attacker.alignment||party.friendlyTarget(attacker,ch));
                if(allowed){
                    int splash=Math.round(damage*0.5f*powerMulti);
                    if(party!=null){
                        party.noteFriendlyAction(attacker,ch);
                        party.combatStats().withActorEffect(attacker,ch,this,()->ch.damage(splash,this,DamageTag.PHYSICAL));
                    }else ch.damage(splash,this,DamageTag.PHYSICAL);
                }
			}

			if(attacker.sprite!=null&&attacker.sprite.parent!=null&&!arcs.isEmpty())
                attacker.sprite.parent.addToFront( new Lightning( arcs, null ) );
			Sample.INSTANCE.play( Assets.Sounds.LIGHTNING );
			
		}

		return damage;

	}

	@Override
	public ItemSprite.Glowing glowing() {
		return WHITE;
	}

	public ArrayList<Char> affected = new ArrayList<>();

	public ArrayList<Lightning.Arc> arcs = new ArrayList<>();
	
	public static void arc( Char attacker, Char defender, int dist, ArrayList<Char> affected, ArrayList<Lightning.Arc> arcs ) {

        if(defender.sprite!=null&&defender.sprite.parent!=null){
            defender.sprite.centerEmitter().burst(SparkParticle.FACTORY,3);
            defender.sprite.flash();
        }

		ArrayList<Char> hitThisArc = new ArrayList<>();
		PathFinder.buildDistanceMap( defender.pos, BArray.not( Dungeon.level.solid, null ), dist );
		for (int i = 0; i < PathFinder.distance.length; i++) {
			if (PathFinder.distance[i] < Integer.MAX_VALUE) {
				Char n = Actor.findChar(i);
				if (n != null && n != attacker && !affected.contains(n)) {
					hitThisArc.add(n);
				}
			}
		}

		affected.addAll(hitThisArc);
		for (Char hit : hitThisArc){
			if(defender.sprite!=null&&hit.sprite!=null)arcs.add(new Lightning.Arc(defender.sprite.center(), hit.sprite.center()));
			arc(attacker, hit, (Dungeon.level.water[hit.pos] && !hit.flying) ? 2 : 1, affected, arcs);
		}

	}
    public static void arc1( Char attacker, Char defender, int dist, ArrayList<Char> affected, ArrayList<Lightning.Arc> arcs ) {

        if(defender.sprite!=null&&defender.sprite.parent!=null){
            defender.sprite.centerEmitter().burst(SparkParticle.FACTORY,3);
            defender.sprite.flash();
        }

        ArrayList<Char> hitThisArc = new ArrayList<>();
        PathFinder.buildDistanceMap( defender.pos, BArray.not( Dungeon.level.solid, null ), dist );
        for (int i = 0; i < PathFinder.distance.length; i++) {
            if (PathFinder.distance[i] < Integer.MAX_VALUE) {
                Char n = Actor.findChar(i);
                if (n != null && n != attacker && !affected.contains(n)) {
                    hitThisArc.add(n);
                }
            }
        }

        affected.addAll(hitThisArc);
        for (Char hit : hitThisArc){
            if(defender.sprite!=null&&hit.sprite!=null)arcs.add(new Lightning.Arc(defender.sprite.center(), hit.sprite.center()));
            arc1(attacker, hit, (Dungeon.level.water[hit.pos] && !hit.flying) ? dist+1 : dist, affected, arcs);
        }

    }
}
