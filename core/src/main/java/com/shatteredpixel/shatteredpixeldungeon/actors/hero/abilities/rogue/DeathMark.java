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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.watabou.utils.BArray;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class DeathMark extends ArmorAbility {

	{
		baseChargeUse = 25f;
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
	public float chargeUse( Hero hero ) {
		float chargeUse = super.chargeUse(hero);
		if (hero.buff(DoubleMarkTracker.class) != null){
			//reduced charge use by 30%/50%/65%/75%
			chargeUse *= Math.pow(0.707, hero.pointsInTalent(Talent.DOUBLE_MARK));
		}
		return chargeUse;
	}

	@Override
	protected void activate(ClassArmor armor, Hero hero, Integer target) {
		if (target == null){
			return;
		}

		Char ch = Actor.findChar(target);

		if (ch == null || !Dungeon.level.heroFOV[target]){
			GLog.w(Messages.get(this, "no_target"));
			return;
		} else if (ch.alignment != Char.Alignment.ENEMY){
			GLog.w(Messages.get(this, "ally_target"));
			return;
		}

		if (ch != null){
			Buff.affect(ch, DeathMarkTracker.class, DeathMarkTracker.DURATION).setInitialHP(ch.HP);
		}

		armor.charge -= chargeUse( hero );
		Talent.onArmorAbility(hero, chargeUse(hero));
		armor.updateQuickslot();
		hero.sprite.zap(target);

		hero.next();

		if (hero.buff(DoubleMarkTracker.class) != null){
			hero.buff(DoubleMarkTracker.class).detach();
		} else if (hero.hasTalent(Talent.DOUBLE_MARK)) {
			Buff.affect(hero, DoubleMarkTracker.class, 0.01f);
		}

	}

    /** A single native mark owns the original +25% modifier/expiry. A second
     * authenticated caster cannot steal a live mark or stack another death
     * actor on the same enemy. Its owner may extend it as in solo. */
    public static boolean canAimForCoop(Hero owner,int cell){
        CoopParty party=CoopParty.active();
        if(party==null||!party.contains(owner)||owner.heroClass!=HeroClass.ROGUE||Dungeon.level==null
                ||!Dungeon.level.insideMap(cell)||owner.fieldOfView==null||!owner.fieldOfView[cell])return false;
        Char ch=Actor.findChar(cell);
        if(!(ch instanceof Mob)||ch.alignment!=Char.Alignment.ENEMY||!ch.isAlive()||ch.invisible!=0
                ||WarCommander.protects(ch)||ch.isImmune(DeathMarkTracker.class))return false;
        DeathMarkTracker mark=ch.buff(DeathMarkTracker.class);
        return mark==null?ch.HP>0:mark.coopOwner()==owner;
    }
    public boolean useForCoop(ClassArmor armor,Hero owner,int cell){
        CoopParty party=CoopParty.active();
        if(party==null||!Actor.isCurrentActor(owner)||owner.sprite!=null||owner.armorAbility!=this
                ||owner.belongings.armor!=armor||!party.canActivateArmorAbility(owner)||!canAimForCoop(owner,cell))return false;
        Char ch=Actor.findChar(cell);
        DeathMarkTracker mark=ch.buff(DeathMarkTracker.class);
        if(mark==null){
            mark=new DeathMarkTracker();
            mark.coopOwnerId=owner.id();
            if(!mark.attachTo(ch))return false;
        }
        // Native Buff.affect extends the existing exact actor rather than
        // replacing it. Preserve resistance, BronzeWatch and native duration.
        Buff.affect(ch,DeathMarkTracker.class,DeathMarkTracker.DURATION).setInitialHP(ch.HP);
        float cost=chargeUse(owner);
        armor.charge-=cost;
        Talent.onArmorAbility(owner,cost);
        armor.updateQuickslot();
        party.recordWandTrace(owner,new int[]{owner.pos,ch.pos},0xFFBD4444);
        DoubleMarkTracker doubleMark=owner.buff(DoubleMarkTracker.class);
        if(doubleMark!=null)doubleMark.detach();
        else if(owner.hasTalent(Talent.DOUBLE_MARK))Buff.affect(owner,DoubleMarkTracker.class,.01f);
        // Solo calls next() with no spend: exact zero game time in both seats.
        owner.commitCoopInstantAction();
        return true;
    }

    public static void validateRestored(Level floor,Hero a,Hero b){
        if(a.buff(DeathMarkTracker.class)!=null||b.buff(DeathMarkTracker.class)!=null)
            throw new IllegalArgumentException("Invalid player Death Mark");
        for(Mob mob:floor.mobs){
            java.util.Collection<DeathMarkTracker> marks=mob.buffs(DeathMarkTracker.class);
            if(marks.size()>1||(mob.deathMarked!=(marks.size()==1)))throw new IllegalArgumentException("Invalid saved Death Mark count");
            for(DeathMarkTracker mark:marks){
                Hero owner=mark.coopOwnerId==a.id()?a:mark.coopOwnerId==b.id()?b:null;
                if(owner==null||owner.heroClass!=HeroClass.ROGUE||!(owner.armorAbility instanceof DeathMark)
                        ||mark.initialHP<=0||mark.target!=mob)
                    throw new IllegalArgumentException("Invalid saved Death Mark owner");
            }
        }
    }

	public static void processFearTheReaper( Char ch ){
		if (ch.HP > 0 || ch.buff(DeathMarkTracker.class) == null){
			return;
		}

        CoopParty party=CoopParty.active();
        Hero owner=party==null?Dungeon.hero:ch.buff(DeathMarkTracker.class).coopOwner();
        if(party!=null&&(owner==null||party.incapacitated(owner)||ch.alignment!=Char.Alignment.ENEMY))return;
		if (owner.hasTalent(Talent.FEAR_THE_REAPER)) {
			if (owner.pointsInTalent(Talent.FEAR_THE_REAPER) >= 2) {
				Buff.prolong(ch, Terror.class, 5f).object = owner.id();
			}
			Buff.prolong(ch, Cripple.class, 5f);

			if (owner.pointsInTalent(Talent.FEAR_THE_REAPER) >= 3) {
				boolean[] passable = BArray.not(Dungeon.level.solid, null);
				PathFinder.buildDistanceMap(ch.pos, passable, 3);

				for (Char near : Actor.chars()) {
					if (near != ch && near.alignment == Char.Alignment.ENEMY
							&& PathFinder.distance[near.pos] != Integer.MAX_VALUE) {
						if (owner.pointsInTalent(Talent.FEAR_THE_REAPER) == 4) {
							Buff.prolong(near, Terror.class, 5f).object = owner.id();
						}
						Buff.prolong(near, Cripple.class, 5f);
					}
				}
			}
		}
	}

	public static class DoubleMarkTracker extends FlavourBuff{};

	@Override
	public int icon() {
		return HeroIcon.DEATH_MARK;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.FEAR_THE_REAPER, Talent.DEATHLY_DURABILITY, Talent.DOUBLE_MARK, Talent.HEROIC_ENERGY};
	}

	public static class DeathMarkTracker extends FlavourBuff {

		public static float DURATION = 5f;

		int initialHP = 0;
		private Char.DeathOrigin lethalOrigin;
        private int coopOwnerId;
        public Hero coopOwner(){
            CoopParty party=CoopParty.active();
            Char owner=coopOwnerId>0?Actor.findCharById(coopOwnerId):null;
            return party!=null&&owner instanceof Hero&&party.contains(owner)?(Hero)owner:null;
        }

		{
			type = buffType.NEGATIVE;
			announced = true;
		}

		@Override
		public int icon() {
			return BuffIndicator.INVERT_MARK;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(1f, 0.2f, 0.2f);
		}

		@Override
		public float iconFadePercent() {
			return Math.max(0, (DURATION - visualcooldown()) / DURATION);
		}

		private void setInitialHP( int hp ){
			if (initialHP < hp){
				initialHP = hp;
			}
		}

		@Override
		public boolean attachTo(Char target) {
			if (super.attachTo(target)){
				target.deathMarked = true;
				return true;
			} else {
				return false;
			}
		}

		@Override
		public void detach() {
			if (target == null || !target.buffs().contains(this)) return;
			Char.DeathOrigin origin = lethalOrigin;
            CoopParty party=CoopParty.active();
            Hero owner=party==null?Dungeon.hero:coopOwner();
			lethalOrigin = null;
			super.detach();
			target.deathMarked = false;
			// Actor.remove detaches buffs after removing the character from the live set.
			if (!target.isAlive() && Actor.chars().contains(target)){
				if(target.sprite!=null){
                    target.sprite.flash();
                    target.sprite.bloodBurstA(target.sprite.center(),target.HT*2);
                    Sample.INSTANCE.play(Assets.Sounds.HIT_STAB);
                    Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG);
                }
                // The stored lethal attacker, not the owner of the mark, keeps
                // native kill/loot attribution. Only the mark's caster earns
                // the original shield; a downed or lost caster cannot receive it.
				target.dieWithOrigin(this, origin);
				int shld = owner==null?0:Math.round(initialHP * (0.125f*owner.pointsInTalent(Talent.DEATHLY_DURABILITY)));
				if (shld > 0 && target.alignment != Char.Alignment.ALLY
                        &&(party==null||!party.incapacitated(owner))){
					if(owner.sprite!=null)owner.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(shld), FloatingText.SHIELDING);
					Buff.affect(owner, Barrier.class).setShield(shld);
				}
			}
		}

		public void rememberLethalOrigin(Char.DeathOrigin origin) {
			lethalOrigin = origin;
		}

		private static String INITIAL_HP = "initial_hp";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(INITIAL_HP, initialHP);
            if(coopOwnerId>0)bundle.put("coop_owner",coopOwnerId);
			if (lethalOrigin != null) lethalOrigin.storeInBundle(bundle);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			initialHP = bundle.getInt(INITIAL_HP);
            coopOwnerId=bundle.getInt("coop_owner");
			lethalOrigin = Char.DeathOrigin.restoreFromBundle(bundle);
		}
	}

}
