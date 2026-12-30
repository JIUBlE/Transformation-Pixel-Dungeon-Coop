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

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.watabou.utils.PathFinder;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.MeditationEncounter;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.custom.agentMin.AgentMinRewardTracker;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfFeatherFall;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.minigame.whale.WhaleChallengeRun;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.WeakFloorRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

public class Chasm implements Hero.Doom {

	public static boolean jumpConfirmed = false;
	
	public static void heroJump( final Hero hero, final int cell ) {
		final Level level = Dungeon.level;
		final int heroPos = hero.pos;
		final HeroAction action = hero.curAction;
		hero.interrupt();
		GameScene.showOnRenderThread(() -> {
			if (!jumpPromptCurrent(hero, action, level, heroPos, cell)) return null;
			return new WndOptions(new Image(level.tilesTex(), 176, 16, 16, 16),
					Messages.get(Chasm.class, "chasm"),
					Messages.get(Chasm.class, "jump"),
					Messages.get(Chasm.class, "yes"),
					Messages.get(Chasm.class, "no")) {

				private float elapsed = 0f;

				{
					optionControlId(0, "selection.chasm.jump");
					optionControlId(1, "selection.chasm.stay");
				}

				@Override
				public synchronized void update() {
					super.update();
					elapsed += Game.elapsed;
				}

				@Override
				public boolean agentMinCliCanCancel() {
					return elapsed > 0.2f;
				}

				@Override
				protected boolean optionCurrent(int index) {
					return agentMinCliCanCancel() && (index != 0 || jumpPromptCurrent(hero, action, level, heroPos, cell));
				}

				@Override
				public void hide() {
					if (agentMinCliCanCancel()) super.hide();
				}

				@Override
				protected void onSelect(int index) {
					if (index == 0) {
						jumpConfirmed = true;
						hero.resume();
					}
				}
			};
		});
	}

	private static boolean jumpPromptCurrent(Hero hero, HeroAction action, Level level, int origin, int cell) {
		return Dungeon.level == level && Dungeon.hero == hero && hero.isAlive() && hero.pos == origin
				&& !WhaleChallengeRun.protectsHero(hero)
				&& action != null && hero.lastAction == action && !hero.rooted
				&& level.pit[cell] && !level.solid[cell] && Actor.findChar(cell) == null;
	}
	
	public static void heroFall( int pos ) {
        // This legacy entry point cannot identify a secondary seat. A party
        // uses either its unanimous native migration or coopForcedChasm.
        if(CoopParty.active()!=null){jumpConfirmed=false;return;}
		if ((Dungeon.depth == 0 && Dungeon.branch == 0) || WhaleChallengeRun.protectsHero(Dungeon.hero)) {
			jumpConfirmed = false;
			GLog.w(Messages.get(PitfallTrap.class, "no_pit"));
			return;
		}
		
		jumpConfirmed = false;
		AgentMinRewardTracker.onFallDescend();
				
		Sample.INSTANCE.play( Assets.Sounds.FALLING );

		Level.beforeTransition();

		if (Dungeon.hero.isAlive()) {
			Dungeon.hero.interrupt();
			InterlevelScene.mode = InterlevelScene.Mode.FALL;
			if (Dungeon.level instanceof RegularLevel &&
						((RegularLevel)Dungeon.level).room( pos ) instanceof WeakFloorRoom){
				InterlevelScene.fallIntoPit = true;
				Notes.remove(Notes.Landmark.DISTANT_WELL);
			} else {
				InterlevelScene.fallIntoPit = false;
			}
			Game.switchScene( InterlevelScene.class );
		} else {
			Dungeon.hero.sprite.visible = false;
		}
	}

	@Override
	public void onDeath() {
		Badges.validateDeathFromFalling();

		if (Dungeon.fail( Chasm.class )) {
			GLog.n( Messages.get(Chasm.class, "ondeath") );
		}
	}

	public static void heroLand() {
        land(Dungeon.hero,true,true);
    }

    /** A unilateral environmental trap cannot split a shared-floor room.
     * The caught seat receives the original landing consequence on this
     * floor, without moving or penalizing the unaffected teammate. */
    public static void coopForcedPitfall(Hero hero){
        coopForcedPitfall(hero,null);
    }

    public static void coopForcedPitfall(Hero hero,Hero caster){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        if(party==null||!party.contains(hero)||party.incapacitated(hero)||caster!=null&&!party.contains(caster))
            throw new IllegalStateException("Expected active cooperative trap victim and optional native caster");
        land(hero,false,false,caster);
    }

    /**
     * A forced arrival on a real chasm must never invoke the solo transition,
     * or leave a live non-flying seat stranded on invalid ground. Resolve the
     * original landing consequences on the same floor. Prefer a known safe
     * take-off/knockback bank, otherwise search the connected chasm's shore.
     */
    public static void coopForcedChasm(Hero hero,int preferred){
        CoopParty party=CoopParty.active();Level level=Dungeon.level;
        if(party==null||!party.contains(hero)||party.incapacitated(hero)||hero.flying
                ||!level.insideMap(hero.pos)||!level.pit[hero.pos])return;
        int origin=hero.pos;
        int bank=coopBank(level,hero,preferred)?preferred:nearbyBank(level,hero);
        if(bank<0){
            // An isolated, fully occupied or sealed chasm has no legal
            // landing. Use the established invalid-cell LOST rule instead
            // of relocating a teammate or creating a duplicate occupant.
            party.defeat(hero);
        }else{
            hero.pos=bank;
            party.onMove(hero,origin);
            hero.interrupt();
            land(hero,false,false);
        }
        party.refreshVision();
    }

    private static boolean coopBank(Level level,Hero hero,int cell){
        if(!level.insideMap(cell)||!level.passable[cell]||level.pit[cell]||level.solid[cell]
                ||level.traps.get(cell)!=null||level.getTransition(cell)!=null)return false;
        Char occupied=Actor.findChar(cell);
        return occupied==null||occupied==hero;
    }

    private static int nearbyBank(Level level,Hero hero){
        // Traverse the connected pit, never walls or unrelated rooms.
        int[] queue=new int[level.length()];
        boolean[] seen=new boolean[level.length()];
        int front=0,back=0;queue[back++]=hero.pos;seen[hero.pos]=true;
        while(front<back){
            int cell=queue[front++];
            for(int offset:PathFinder.NEIGHBOURS8){
                int n=cell+offset;
                if(!level.insideMap(n)||seen[n])continue;
                seen[n]=true;
                if(coopBank(level,hero,n))return n;
                if(level.pit[n]&&!level.solid[n])queue[back++]=n;
            }
        }
        return -1;
    }

    private static void land(Hero hero,boolean visual,boolean occupy){
        land(hero,visual,occupy,null);
    }

    private static void land(Hero hero,boolean visual,boolean occupy,Hero caster){
        if(hero==null||!hero.isAlive())return;
		
		ElixirOfFeatherFall.FeatherBuff b = hero.buff(ElixirOfFeatherFall.FeatherBuff.class);
		boolean featherFallActive = b != null;

		if (b != null){
			if(visual&&hero.sprite!=null)hero.sprite.emitter().burst( Speck.factory( Speck.JET ), 20);
			b.processFall();
		}
		if (shouldApplyPotentialEnergy(featherFallActive, hero.hasTalent(Talent.POTENTIAL_ENERGY))){
			Buff.affect(hero, Haste.class,1+2*hero.pointsInTalent(Talent.POTENTIAL_ENERGY));
		}
		if (featherFallActive){
			return;
		}
		
		if(visual)PixelScene.shake( 4, 1f );

		if(occupy)Dungeon.level.occupyCell(hero );
		if(hero.pointsNegative(Talent.MAMBA_OUT)>0){
			Viscosity.DeferedDamage deferred = Buff.affect( hero, Viscosity.DeferedDamage.class );
			deferred.prolong( (int)(hero.HT*0.25*hero.pointsNegative(Talent.MAMBA_OUT)) );
		}
		if(hero.pointsInTalent(Talent.DROP_RESISTANT)==1){
			Buff.affect( hero, Bleeding.class).setFromCast( Math.round(hero.HT / (6f + (6f*(hero.HP/(float)hero.HT)))), Chasm.class,caster);
		}else if(hero.pointsInTalent(Talent.DROP_RESISTANT)==2){
			//Buff.affect( hero, Bleeding.class).setFromCast( Math.round(hero.HT / (6f + (6f*(hero.HP/(float)hero.HT)))), Chasm.class,caster);
		}else{
			if(!hero.hasTalent(Talent.POTENTIAL_ENERGY)){
				Buff.prolong( hero, Cripple.class, Cripple.DURATION );
			}
			Buff.affect( hero, Bleeding.class).setFromCast( Math.round(hero.HT / (6f + (6f*(hero.HP/(float)hero.HT)))), Chasm.class,caster);
		}

		//The lower the hero's HP, the more bleed and the less upfront damage.
		//Hero has a 50% chance to bleed out at 66% HP, and begins to risk instant-death at 25%

		Chasm source=new Chasm();
        int damage=Math.max(hero.HP/2,Random.NormalIntRange(hero.HP/2,hero.HT/4));
        if(caster==null)hero.damage(damage,source,DamageTag.PHYSICAL,DamageTag.NO_ARMOR);
        else CoopParty.active().combatStats().withActorEffect(caster,hero,source,
                ()->hero.damage(damage,source,DamageTag.PHYSICAL,DamageTag.NO_ARMOR));
	}

	static boolean shouldApplyPotentialEnergy(boolean featherFallActive, boolean hasTalent) {
		return hasTalent;
	}
	/*
	public static void mobFall( Mob mob ) {
		if (mob.isAlive()) mob.die( Chasm.class );
		
		if (mob.sprite != null) ((MobSprite)mob.sprite).fall();
	}

	 */

	public static void mobFall( Mob mob ) {
		if (MeditationEncounter.blocksDeath(mob, Chasm.class)) return;
		if (mob.isAlive()) {
			Buff.prolong(mob, Trap.HazardAssistTracker.class, Trap.HazardAssistTracker.DURATION);
			mob.die( Chasm.class );
		}

		if (mob.sprite != null) ((MobSprite)mob.sprite).fall();
	}
	
	public static class Falling extends Buff {
		
		{
			actPriority = VFX_PRIO;
		}
		
		@Override
		public boolean act() {
            com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
            if(party!=null){
                if(target instanceof Hero&&party.contains(target)&&!party.incapacitated(target))land((Hero)target,false,true);
            }else heroLand();
            detach();
			return true;
		}
	}

}
