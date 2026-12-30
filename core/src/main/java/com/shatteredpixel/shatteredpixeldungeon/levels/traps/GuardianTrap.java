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
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.StatueSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

public class GuardianTrap extends Trap {

	{
		color = RED;
		shape = STARS;
	}

	@Override
	public boolean preservesTerrain() {
		return Dungeon.level != null
				&& pos >= 0 && pos < Dungeon.level.length()
				&& Dungeon.level.map[pos] != Terrain.SECRET_TRAP
				&& Dungeon.level.map[pos] != Terrain.TRAP
				&& Dungeon.level.map[pos] != Terrain.INACTIVE_TRAP;
	}

	@Override
	public void activate() {

        CoopParty party=CoopParty.active();
        Hero target=party==null?Dungeon.hero:coopTarget(party);
		for (Mob mob : party==null?Dungeon.level.mobs:java.util.Arrays.asList(Dungeon.level.mobs.toArray(new Mob[0]))) {
			mob.beckon( pos );
		}

		if (Dungeon.level.heroFOV[pos]) {
			GLog.w( Messages.get(this, "alarm") );
			if(party==null)CellEmitter.center(pos).start( Speck.factory(Speck.SCREAM), 0.3f, 3 );
		}

		Sample.INSTANCE.play( Assets.Sounds.ALERT );

		int guardians = (scalingDepth() - 5)/5;
		if (target != null ? target.randomMode : Dungeon.hero != null && Dungeon.hero.randomMode) {
			guardians = Math.max(1, guardians);
		}
		for (int i = 0; i < guardians; i++){
			Guardian guardian = new Guardian();
			guardian.createWeapon(false);
			guardian.state = guardian.WANDERING;
			guardian.pos = Dungeon.level.randomRespawnCell( guardian );
			if (guardian.pos != -1) {
                if(party==null){
                    GameScene.add(guardian);
                }else{
                    // The authority owns the current physical floor, not a
                    // graphical GameScene.level. Original spawn is immediate
                    // Actor.add, with no secondary pressure callback.
                    Dungeon.level.mobs.add(guardian);
                    Actor.add(guardian);
                }
                if(target!=null)guardian.beckon(target.pos);
			}
		}

	}

    /** Only the verified original main-branch regular respawn policy is
     * admitted by the cooperative action/pressure gates. Specialized boss,
     * raid and tower respawn policies are separate native mechanisms. */
    public static boolean coopPlacementSupported(){
        return Dungeon.branch==0&&Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
    }

    /** Natural pressure belongs to the real actor on the plate; an ephemeral
     * Reclaim trap belongs to its caster. An ownerless world trigger beckons
     * toward the nearest active player, not unconditionally seat zero. The
     * summoned Guardian is always a hostile world mob, never either's ally. */
    private Hero coopTarget(CoopParty party){
        Hero source=coopReclaimOwner();
        if(source!=null)return source;
        Char occupant=Actor.findChar(pos);
        Hero best=null;
        for(int slot=0;slot<2;slot++){
            Hero candidate=party.heroes()[slot];
            if(party.life(slot)!=CoopParty.Life.ACTIVE||!candidate.isAlive()||!Actor.isCurrentActor(candidate))continue;
            if(candidate==occupant)return candidate;
            if(best==null||Dungeon.level.distance(candidate.pos,pos)<Dungeon.level.distance(best.pos,pos)
                    ||(Dungeon.level.distance(candidate.pos,pos)==Dungeon.level.distance(best.pos,pos)&&candidate.id()<best.id()))best=candidate;
        }
        return best;
    }

	public static class Guardian extends Statue {

		{
			spriteClass = GuardianSprite.class;

			EXP = 0;
			state = WANDERING;

			levelGenStatue = false;
		}

		@Override
		public void createWeapon( boolean useDecks ) {
			weapon = (MeleeWeapon) Generator.randomUsingDefaults(Generator.Category.WEAPON);
			weapon.cursed = false;
			weapon.enchant(null);
			weapon.level(0);
		}

		@Override
		public void beckon(int cell) {
			//Beckon works on these ones, unlike their superclass.
			notice();

			if (state != HUNTING) {
				state = WANDERING;
			}
			target = cell;
		}

	}

	public static class GuardianSprite extends StatueSprite {

		public GuardianSprite(){
			super();
			tint(0, 0, 1, 0.2f);
		}

		@Override
		public void resetColor() {
			super.resetColor();
			tint(0, 0, 1, 0.2f);
		}
	}
}
