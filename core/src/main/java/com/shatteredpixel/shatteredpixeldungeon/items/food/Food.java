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

package com.shatteredpixel.shatteredpixeldungeon.items.food;


import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Awareness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeroDisguise;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MostDegrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Reason;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.custom.agentMin.AgentMinDatasetRecorder;
import com.shatteredpixel.shatteredpixeldungeon.custom.agentMin.AgentMinRewardTracker;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

import java.util.ArrayList;

public class Food extends Item {

	public static final float TIME_TO_EAT	= 3f;
	
	public static final String AC_EAT	= "EAT";
	
	public float energy = Hunger.HUNGRY;
	
	{
		stackable = true;
		image = ItemSpriteSheet.RATION;

		defaultAction = AC_EAT;

		bones = true;
	}
	
	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_EAT );
		return actions;
	}
	
	@Override
	public void execute( Hero hero, String action ) {

		super.execute( hero, action );

		if (action.equals( AC_EAT )) consume(hero);
	}

	/** Whitelist only audited native foods; unsupported custom subclasses never use the authority path. */
	public static boolean supportedCoopFood(Item item) {
		if (item == null) return false;
		Class<?> c=item.getClass();
		return c==Food.class||c==SmallRation.class||c==Pasty.class||c==Pasty.FishLeftover.class
				||c==Tincture.class||c==MeatPie.class||c==PhantomMeat.class||c==MysteryMeat.class||c==StewedMeat.class||c==ChargrilledMeat.class||c==FrozenCarpaccio.class;
	}
	public static boolean canCoopEat(Hero hero,Item item) {
		return supportedCoopFood(item)&&item.quantity()>0&&item.whaleOwner()==0&&!item.isExtractionRaidLoot()
				&&!hero.belongings.lostInventory()&&hero.belongings.backpack.contains(item)
				&&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(hero);
	}

	/** Only the authority's scheduled, owned native food; no selector or static item user. */
	public boolean consumeCoopRation(Hero hero) {
		CoopParty party = CoopParty.active();
		if (party == null || !party.contains(hero) || hero.sprite != null || !Actor.isCurrentActor(hero)
				|| !canCoopEat(hero,this)) return false;
		return consume(hero);
	}

	private boolean consume(Hero hero) {
		AgentMinDatasetRecorder.onFoodEaten(this);
		AgentMinRewardTracker.onFoodEaten(hero);

		Item detached=detach( hero.belongings.backpack );
		boolean coop=CoopParty.active()!=null;
		if (coop && !(detached instanceof Food)) return false;
		// Use the actual detached portion in coop; seasonal or talent effects may mutate its energy.
		Food portion=coop?(Food)detached:this;
		Catalog.countUse(getClass());

		portion.satisfy(hero);
		GLog.i( Messages.get(this, "eat_msg") );

		if (hero.sprite != null) hero.sprite.operate(hero.pos);
		hero.busy();
		if (hero.sprite != null) {
			SpellSprite.show(hero, SpellSprite.FOOD);
			eatSFX();
		}

		spendEatingTime(hero);
		if (Dungeon.level != null) {
			Dungeon.level.onHeroConsumableUsed(hero, portion);
		}

		Talent.onFoodEaten(hero, portion.energy, portion);

		Statistics.foodEaten++;
		Badges.validateFoodEaten();
		//Buff.affect(hero, HeroDisguise.class,10);
		//Buff.affect(hero, Awareness.class,10);
		return true;
	}

	protected void eatSFX(){
		Sample.INSTANCE.play( Assets.Sounds.EAT );
	}

	protected void spendEatingTime(Hero hero) {
		hero.spend(eatingTime(hero));
	}

	protected float eatingTime(Hero hero){
		if(hero.hasTalent(Talent.EATEN_SLOWLY)){
			return 13;
		}
		if(hero.hasTalent(Talent.OVER_MEAL)){
			return TIME_TO_EAT-2-hero.pointsInTalent(Talent.OVER_MEAL)*0.5f;
		}else if (hero.hasTalent(Talent.IRON_STOMACH)
			|| hero.hasTalent(Talent.ENERGIZING_MEAL)
			|| hero.hasTalent(Talent.MYSTICAL_MEAL)
			|| hero.hasTalent(Talent.INVIGORATING_MEAL)
			|| hero.hasTalent(Talent.FOCUSED_MEAL)
			|| hero.hasTalent(Talent.BLESS_MEAL)
			|| hero.hasTalent(Talent.ENLIGHTENING_MEAL)
			|| hero.hasTalent(Talent.YUNYING_MEAL)
			|| hero.hasTalent(Talent.WHISPERING_MEAL)
			|| hero.hasTalent(Talent.ICE_MEAL)
			|| hero.hasTalent(Talent.ROYAL_MEAL)){
			return TIME_TO_EAT - 2;
		}else {
			return TIME_TO_EAT;
		}
	}
	
	protected void satisfy( Hero hero ){
		float foodVal = energy;

		if(hero.hasTalent(Talent.VEGETARIANISM)){
			foodVal*=0.7f;
		}
		if(hero.hasTalent(Talent.EATEN_SLOWLY)){
			foodVal*=1+0.3*hero.pointsInTalent(Talent.EATEN_SLOWLY);
		}
		if(hero.pointsInTalent(Talent.AID_STOMACH)==2 && this instanceof MysteryMeat){
			foodVal*=4/3f;
		}

		Artifact.ArtifactBuff buff = hero.buff( HornOfPlenty.hornRecharge.class );
		if (buff != null && buff.isCursed()){
			foodVal *= 0.67f;
			GLog.n( Messages.get(Hunger.class, "cursedhorn") );
		}

        if (Dungeon.isChallenged(Challenges.NO_FOOD)){
            foodVal /= 3f;
        }

		Buff.affect(hero, Hunger.class).satisfy(foodVal);
	}
	
	@Override
	public boolean isUpgradable() {
		return false;
	}
	
	@Override
	public boolean isIdentified() {
		return true;
	}
	
	@Override
	public int value() {
		return 10 * quantity;
	}
}
