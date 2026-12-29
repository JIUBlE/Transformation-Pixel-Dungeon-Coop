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

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist;

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopFloorDriver;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MirrorSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.TargetHealthIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.tweeners.AlphaTweener;
import com.watabou.noosa.tweeners.Delayer;
import com.watabou.utils.Callback;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class Feint extends ArmorAbility {

	{
		baseChargeUse = 35;
	}

	@Override
	public int icon() {
		return HeroIcon.FEINT;
	}

	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	public int targetedPos(Char user, int dst) {
		return dst;
	}

	@Override
	protected void activate(ClassArmor armor, Hero hero, Integer target) {
		if (target == null){
			return;
		}

		if (!Dungeon.level.adjacent(hero.pos, target)){
			GLog.w(Messages.get(this, "too_far"));
			return;
		}

		if (Dungeon.hero.rooted){
			PixelScene.shake( 1, 1f );
			GLog.w(Messages.get(this, "bad_location"));
			return;
		}

		if (Dungeon.level.solid[target] || Actor.findChar(target) != null){
			GLog.w(Messages.get(this, "bad_location"));
			return;
		}

		hero.busy();
		Sample.INSTANCE.play(Assets.Sounds.MISS);
		hero.sprite.jump(hero.pos, target, 0, 0.1f, new Callback() {
			@Override
			public void call() {
				if (Dungeon.level.map[hero.pos] == Terrain.OPEN_DOOR) {
					Door.leave( hero.pos );
				}
				hero.pos = target;
				Dungeon.level.occupyCell(hero);
				Invisibility.dispel();
				hero.spendAndNext(1f);
			}
		});

		AfterImage image = new AfterImage();
		image.pos = hero.pos;
		GameScene.add(image, 1);

		int imageAttackPos;
		Char enemyTarget = TargetHealthIndicator.instance.target();
		if (enemyTarget != null && enemyTarget.alignment == Char.Alignment.ENEMY){
			imageAttackPos = enemyTarget.pos;
		} else {
			imageAttackPos = image.pos + (image.pos - target);
		}
		//do a purely visual attack
		hero.sprite.parent.add(new Delayer(0f){
			@Override
			protected void onComplete() {
				image.sprite.attack(imageAttackPos, new Callback() {
					@Override
					public void call() {
						//do nothing, attack is purely visual
					}
				});
			}
		});

		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )){
			if (shouldRedirectToAfterImage(m, hero, Dungeon.level.distance(m.pos, image.pos) <= 2)){
				m.aggro(image);
			}
		}

		armor.charge -= chargeUse(hero);
		Talent.onArmorAbility(hero, chargeUse(hero));
		Item.updateQuickslot();
	}

    /** Adjacent, personally visible, safe native landing. No client-selected
     * owner or global hero substitution, and no unaudited trap callbacks. */
    public static boolean canAimForCoop(Hero owner,int target){
        CoopParty party=CoopParty.active();
        return party!=null&&party.contains(owner)&&!owner.rooted&&Dungeon.level!=null
                &&target!=owner.pos&&Dungeon.level.insideMap(target)&&Dungeon.level.adjacent(owner.pos,target)
                &&owner.fieldOfView!=null&&target<owner.fieldOfView.length&&owner.fieldOfView[target]
                &&!Dungeon.level.solid[target]&&CoopFloorDriver.safeAbilityLanding(owner,target);
    }
    public boolean useForCoop(ClassArmor armor,Hero owner,int target){
        CoopParty party=CoopParty.active();
        if(party==null||!party.contains(owner)||!Actor.isCurrentActor(owner)||owner.sprite!=null
                ||owner.heroClass!=HeroClass.DUELIST||owner.armorAbility!=this||owner.belongings.armor!=armor
                ||!party.canActivateArmorAbility(owner)||!canAimForCoop(owner,target))return false;
        float cost=chargeUse(owner);
        int old=owner.pos;
        owner.busy();
        AfterImage image=new AfterImage();
        image.initializeCoopOwner(owner);
        image.pos=old;
        // Identical native delayed add rounds to the next whole tick. The
        // image acts before heroes at that boundary, not on input polling.
        GameScene.add(image,1);
        for(Mob m:Dungeon.level.mobs.toArray(new Mob[0])){
            if(m!=image&&shouldRedirectToAfterImage(m,owner,Dungeon.level.distance(m.pos,old)<=2))m.aggro(image);
        }
        armor.charge-=cost;
        Talent.onArmorAbility(owner,cost);
        armor.updateQuickslot();

        // The original Feint jump is not an ordinary Hero.move: leave the
        // original door and press only the actual landing, then reveal owner.
        if(Dungeon.level.map[old]==Terrain.OPEN_DOOR)Door.leave(old);
        owner.pos=target;
        Dungeon.level.occupyCell(owner);
        party.onMove(owner,old);
        Invisibility.dispel(owner);
        party.refreshVision();
        owner.spendAndNext(Actor.TICK);
        return true;
    }

    /** Images expire on departure; never retain a transient decoy on a visited
     * floor or let a saved owner id migrate to the other seat. */
    public static void validateRestored(Level floor,Hero first,Hero second,boolean current){
        for(Mob mob:floor.mobs)if(mob instanceof AfterImage){
            AfterImage image=(AfterImage)mob;
            Hero owner=image.coopOwnerId==first.id()?first:image.coopOwnerId==second.id()?second:null;
            if(!current||image.getClass()!=AfterImage.class||owner==null||owner.heroClass!=HeroClass.DUELIST
                    ||!(owner.armorAbility instanceof Feint)||image.HP!=1||image.HT!=1
                    ||image.alignment!=Char.Alignment.ALLY||image.state!=image.PASSIVE
                    ||!floor.insideMap(image.pos))throw new IllegalArgumentException("Invalid saved native afterimage");
        }
    }

	static boolean shouldRedirectToAfterImage(Mob mob, Hero hero, boolean nearby) {
		if (mob.state == mob.SLEEPING) return false;
		return (mob.isTargeting(hero) && mob.state == mob.HUNTING)
				|| (mob.alignment == Char.Alignment.ENEMY && mob.state != mob.PASSIVE && nearby);
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.FEIGNED_RETREAT, Talent.EXPOSE_WEAKNESS, Talent.COUNTER_ABILITY, Talent.HEROIC_ENERGY};
	}

	public static class AfterImage extends Mob implements CoopParty.OwnedSummon {

        private int coopOwnerId=-1;
        private static final String COOP_OWNER="coop_owner";
        private void initializeCoopOwner(Hero owner){
            CoopParty party=CoopParty.active();
            if(party==null||!party.contains(owner)||coopOwnerId!=-1||owner.heroClass!=HeroClass.DUELIST
                    ||!(owner.armorAbility instanceof Feint))throw new IllegalStateException("Invalid native afterimage owner");
            coopOwnerId=owner.id();
        }
        @Override public Char summonOwner(){
            CoopParty party=CoopParty.active();
            if(party==null)return Dungeon.hero;
            Actor actual=coopOwnerId<0?null:Actor.findById(coopOwnerId);
            return actual instanceof Hero&&party.contains((Hero)actual)?(Hero)actual:null;
        }
        @Override public void storeInBundle(Bundle bundle){
            super.storeInBundle(bundle);
            if(coopOwnerId>=0)bundle.put(COOP_OWNER,coopOwnerId);
        }
        @Override public void restoreFromBundle(Bundle bundle){
            super.restoreFromBundle(bundle);
            coopOwnerId=bundle.contains(COOP_OWNER)?bundle.getInt(COOP_OWNER):-1;
        }

		{
			spriteClass = AfterImageSprite.class;
			defenseSkill = 0;

			properties.add(Property.IMMOVABLE);

			alignment = Alignment.ALLY;
			state = PASSIVE;

			HP = HT = 1;

			//fades just before the hero's next action
			actPriority = Actor.HERO_PRIO+1;
		}

		@Override
		public boolean canInteract(Char c) {
			return false;
		}

		@Override
		protected boolean act() {
			destroy();
			if(sprite!=null)sprite.die();
			return true;
		}

		@Override
		public void damage(int dmg, Object src, DamageTag... damageTags) {

		}

		@Override
		public int defenseSkill(Char enemy) {
			if (enemy.alignment == Alignment.ENEMY) {
				if (enemy instanceof Mob) {
					((Mob) enemy).clearEnemy();
				}
				Buff.affect(enemy, FeintConfusion.class, 1);
				if (enemy.sprite != null) enemy.sprite.showLost();
				CoopParty party=CoopParty.active();
                Hero owner=party==null?Dungeon.hero:(Hero)summonOwner();
                if(owner!=null&&(party==null||!party.incapacitated(owner))){
                    if (owner.hasTalent(Talent.FEIGNED_RETREAT)) {
                        Buff.prolong(owner, Haste.class, 2f * owner.pointsInTalent(Talent.FEIGNED_RETREAT));
                    }
                    if (owner.hasTalent(Talent.EXPOSE_WEAKNESS)) {
                        Buff.prolong(enemy, Vulnerable.class, 2f * owner.pointsInTalent(Talent.EXPOSE_WEAKNESS));
                        Buff.prolong(enemy, Weakness.class, 2f * owner.pointsInTalent(Talent.EXPOSE_WEAKNESS));
                    }
                    if (owner.hasTalent(Talent.COUNTER_ABILITY)) {
                        Buff.prolong(owner, Talent.CounterAbilityTacker.class, 3f);
                    }
                }
			}
			return 0;
		}

		@Override
		public boolean add( Buff buff ) {
			return false;
		}

		{
			immunities.addAll(new BlobImmunity().immunities());
		}

		@Override
		public CharSprite sprite() {
			CharSprite s = super.sprite();
			((AfterImageSprite)s).updateArmor();
			return s;
		}

		public static class FeintConfusion extends FlavourBuff {

		}

		public static class AfterImageSprite extends MirrorSprite {
			@Override
			public void updateArmor() {
				updateArmor(6); //we can assume heroic armor
			}

			@Override
			public void resetColor() {
				super.resetColor();
				alpha(0.6f);
			}

			@Override
			public void die() {
				//don't interrupt current animation to start fading
				//this ensures the fake attack animation plays
				if (parent != null) {
					parent.add( new AlphaTweener( this, 0, 3f ) {
						@Override
						protected void onComplete() {
							AfterImageSprite.this.killAndErase();
						}
					} );
				}
			}
		}

	}
}
