/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2024 Evan Debenham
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

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopFloorDriver;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.MeditationEncounter;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class SmokeBomb extends ArmorAbility {

	{
		baseChargeUse = 50;
	}

	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	public boolean useTargeting() {
		return false;
	}

	@Override
	public float chargeUse(Hero hero) {
		if (!hero.hasTalent(Talent.SHADOW_STEP) || hero.invisible <= 0){
			return super.chargeUse(hero);
		} else {
			//reduced charge use by 16%/30%/41%/50%
			return (float)(super.chargeUse(hero) * Math.pow(0.84, hero.pointsInTalent(Talent.SHADOW_STEP)));
		}
	}

    /** Receipt color identifies a native smoke teleport (not a leap or a beam). */
    public static final int COOP_SMOKE_COLOR=0xFFB8B1A7;

    private static boolean shadowStepping(Hero owner){
        return owner.invisible>0&&owner.hasTalent(Talent.SHADOW_STEP);
    }
    private static boolean quietCell(Level floor,int cell){
        Trap trap=floor.traps.get(cell);
        return floor.passable[cell]&&!floor.pit[cell]&&(trap==null||!trap.active)
                &&floor.plants.get(cell)==null;
    }
    public static boolean canAimForCoop(Hero owner,int target){
        CoopParty party=CoopParty.active();Level floor=Dungeon.level;
        if(party==null||owner==null||!party.contains(owner)||owner.heroClass!=HeroClass.ROGUE
                ||!(owner.armorAbility instanceof SmokeBomb)||floor==null
                ||!floor.insideMap(target)||owner.fieldOfView==null||!owner.fieldOfView[target])return false;
        boolean replacement=!shadowStepping(owner)&&owner.hasTalent(Talent.BODY_REPLACEMENT);
        // The solo self-cast leaves overlapping actors; a shared-floor authority
        // cannot install this state. A replacement also needs a non-redirecting
        // landing so the source remains reserved for the native log.
        if(replacement&&(target==owner.pos||!quietCell(floor,owner.pos)||!quietCell(floor,target)))return false;
        if(target==owner.pos){
            Trap trap=floor.traps.get(target);
            if(trap!=null&&trap.active)return false; // no unreviewed re-press while standing on a live trap
        }
        if(target!=owner.pos&&(owner.rooted||MeditationEncounter.preventMovement(owner)
                ||!CoopFloorDriver.safeAbilityLanding(owner,target)))return false;
        PathFinder.buildDistanceMap(owner.pos,BArray.or(floor.passable,floor.avoid,null),6);
        return PathFinder.distance[target]!=Integer.MAX_VALUE;
    }

    /** Authority-only adaptation of the original crown action; same charge,
     * mob blindness/state, native talents and actor time, with personal vision. */
    public boolean useForCoop(ClassArmor armor,Hero owner,int target){
        CoopParty party=CoopParty.active();
        if(party==null||owner==null||!party.contains(owner)||!Actor.isCurrentActor(owner)
                ||owner.sprite!=null||owner.armorAbility!=this||owner.belongings.armor!=armor
                ||!party.canActivateArmorAbility(owner)||!canAimForCoop(owner,target))return false;
        Level floor=Dungeon.level;
        int source=owner.pos;
        boolean shadowStep=shadowStepping(owner);
        float cost=chargeUse(owner);
        armor.charge-=cost;Talent.onArmorAbility(owner,cost);armor.updateQuickslot();

        if(!shadowStep){
            for(Mob mob:floor.mobs.toArray(new Mob[0])){
                if(floor.adjacent(mob.pos,source)&&mob.alignment!=Char.Alignment.ALLY){
                    Buff.prolong(mob,Blindness.class,Blindness.DURATION/2f);
                    if(mob.state==mob.HUNTING)mob.state=mob.WANDERING;
                }
            }
            if(owner.hasTalent(Talent.BODY_REPLACEMENT)){
                for(Mob mob:floor.mobs.toArray(new Mob[0]))
                    if(mob instanceof NinjaLog&&((NinjaLog)mob).summonOwner()==owner)mob.die(null);
                NinjaLog log=new NinjaLog();log.initializeCoopOwner(owner);log.pos=source;
                floor.mobs.add(log);Actor.add(log);floor.occupyCell(log);
            }
            if(owner.hasTalent(Talent.HASTY_RETREAT)){
                float duration=.67f+owner.pointsInTalent(Talent.HASTY_RETREAT);
                Buff.affect(owner,Haste.class,duration);
                Buff.affect(owner,Invisibility.class,duration);
            }
        }
        // Char.move runs native terrain occupancy and party movement callbacks.
        // Do not press the cell twice or call the graphical solo teleport.
        owner.move(target,false);
        party.refreshVision();
        party.recordWandTrace(owner,new int[0],COOP_SMOKE_COLOR);
        if(!shadowStep)owner.spendAndNext(Actor.TICK);
        else {owner.commitCoopInstantAction();owner.next();}
        return true;
    }

    public static void validateRestored(Level floor,Hero first,Hero second){
        java.util.HashSet<Integer> owners=new java.util.HashSet<>();
        for(Mob mob:floor.mobs)if(mob instanceof NinjaLog){
            NinjaLog log=(NinjaLog)mob;
            Hero owner=log.coopOwnerId()==first.id()?first:log.coopOwnerId()==second.id()?second:null;
            if(log.getClass()!=NinjaLog.class||owner==null||owner.heroClass!=HeroClass.ROGUE
                    ||!(owner.armorAbility instanceof SmokeBomb)||!log.isAlive()||log.alignment!=Char.Alignment.ALLY
                    ||log.HT<20||log.HT>80||log.HT%20!=0||!floor.insideMap(log.pos)
                    ||!owners.add(log.coopOwnerId()))
                throw new IllegalArgumentException("Invalid saved native smoke log owner");
        }
    }

	@Override
	protected void activate(ClassArmor armor, Hero hero, Integer target) {
		if (target != null) {

			if (target != hero.pos && hero.rooted){
				PixelScene.shake( 1, 1f );
				return;
			}

			PathFinder.buildDistanceMap(hero.pos, BArray.or(Dungeon.level.passable, Dungeon.level.avoid, null), 6);

			if ( PathFinder.distance[target] == Integer.MAX_VALUE ||
					!Dungeon.level.heroFOV[target] ||
					(target != hero.pos && Actor.findChar( target ) != null)) {

				GLog.w( Messages.get(this, "fov") );
				return;
			}

			armor.charge -= chargeUse(hero);
			Talent.onArmorAbility(hero, chargeUse(hero));
			Item.updateQuickslot();

			boolean shadowStepping = hero.invisible > 0 && hero.hasTalent(Talent.SHADOW_STEP);

			if (!shadowStepping) {
				for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
					if (Dungeon.level.adjacent(mob.pos, hero.pos) && mob.alignment != Char.Alignment.ALLY) {
						Buff.prolong(mob, Blindness.class, Blindness.DURATION / 2f);
						if (mob.state == mob.HUNTING) mob.state = mob.WANDERING;
						mob.sprite.emitter().burst(Speck.factory(Speck.LIGHT), 4);
					}
				}

				if (hero.hasTalent(Talent.BODY_REPLACEMENT)) {
					for (Char ch : Actor.chars()){
						if (ch instanceof NinjaLog){
							ch.die(null);
						}
					}

					NinjaLog n = new NinjaLog();
					n.pos = hero.pos;
					GameScene.add(n);
					Dungeon.level.occupyCell(n);
				}

				if (hero.hasTalent(Talent.HASTY_RETREAT)){
					//effectively 1/2/3/4 turns
					float duration = 0.67f + hero.pointsInTalent(Talent.HASTY_RETREAT);
					Buff.affect(hero, Haste.class, duration);
					Buff.affect(hero, Invisibility.class, duration);
				}
			}

			CellEmitter.get( hero.pos ).burst( Speck.factory( Speck.WOOL ), 10 );
			ScrollOfTeleportation.appear( hero, target );
			Sample.INSTANCE.play( Assets.Sounds.PUFF );
			Dungeon.level.occupyCell( hero );
			Dungeon.observe();
			GameScene.updateFog();

			if (!shadowStepping) {
				hero.spendAndNext(Actor.TICK);
			} else {
				hero.next();
			}
		}
	}

	@Override
	public int icon() {
		return HeroIcon.SMOKE_BOMB;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.HASTY_RETREAT, Talent.BODY_REPLACEMENT, Talent.SHADOW_STEP, Talent.HEROIC_ENERGY};
	}

	public static class NinjaLog extends NPC implements CoopParty.OwnedSummon {

		{
			spriteClass = NinjaLogSprite.class;
			defenseSkill = 0;

			properties.add(Property.INORGANIC); //wood is organic, but this is accurate for game logic

			alignment = Alignment.ALLY;

			HT = 20;
			if (CoopParty.active()==null && Dungeon.hero != null) HT *= Dungeon.hero.pointsInTalent(Talent.BODY_REPLACEMENT);
			HP = HT;
		}

        private int coopOwnerId=-1;
        public void initializeCoopOwner(Hero owner){
            CoopParty party=CoopParty.active();
            if(party==null||!party.contains(owner)||coopOwnerId!=-1||owner.heroClass!=HeroClass.ROGUE
                    ||!(owner.armorAbility instanceof SmokeBomb)||!owner.hasTalent(Talent.BODY_REPLACEMENT))
                throw new IllegalStateException("Invalid native smoke log owner");
            coopOwnerId=owner.id();HP=HT=20*owner.pointsInTalent(Talent.BODY_REPLACEMENT);
        }
        public int coopOwnerId(){return coopOwnerId;}
        @Override public Char summonOwner(){
            Actor actor=coopOwnerId<0?null:Actor.findById(coopOwnerId);
            CoopParty party=CoopParty.active();
            return actor instanceof Hero&&party!=null&&party.contains((Hero)actor)?(Hero)actor:null;
        }
        @Override public void storeInBundle(Bundle bundle){
            super.storeInBundle(bundle);if(coopOwnerId>0)bundle.put("coop_owner",coopOwnerId);
        }
        @Override public void restoreFromBundle(Bundle bundle){
            super.restoreFromBundle(bundle);coopOwnerId=bundle.contains("coop_owner")?bundle.getInt("coop_owner"):-1;
        }

        @Override public int drRoll(){
            Hero owner=CoopParty.active()==null?Dungeon.hero:(Hero)summonOwner();
            int rank=owner==null?0:owner.pointsInTalent(Talent.BODY_REPLACEMENT);
            return super.drRoll()+Random.NormalIntRange(rank,3*rank);
        }
        @Override public void die(Object cause){
            Hero owner=CoopParty.active()==null?hero:(Hero)summonOwner();
            if(owner!=null&&owner.pointsInTalent(Talent.BEHEST)>=1)
                Buff.affect(owner,Adrenaline.class,owner.pointsInTalent(Talent.BEHEST)*5);
            // An owned log has no native enemy loot or EXP. Avoid global hero
            // kill/loot hooks; retain the real actor and floor death lifecycle.
            if(CoopParty.active()!=null)super.dieWithoutRewards(cause);
            else super.die(cause);
        }

		{
			immunities.add( Dread.class );
			immunities.add( Terror.class );
			immunities.add( Amok.class );
			immunities.add( Charm.class );
			immunities.add( Sleep.class );
			immunities.add( AllyBuff.class );
		}

	}

	public static class NinjaLogSprite extends MobSprite {

		public NinjaLogSprite(){
			super();

			texture( Assets.Sprites.NINJA_LOG );

			TextureFilm frames = new TextureFilm( texture, 11, 12 );

			idle = new Animation( 0, true );
			idle.frames( frames, 0 );

			run = idle.clone();
			attack = idle.clone();
			zap = attack.clone();

			die = new Animation( 12, false );
			die.frames( frames, 1, 2, 3, 4 );

			play( idle );

		}

		@Override
		public void showAlert() {
			//do nothing
		}

		@Override
		public int blood() {
			return 0xFF966400;
		}

	}
}
