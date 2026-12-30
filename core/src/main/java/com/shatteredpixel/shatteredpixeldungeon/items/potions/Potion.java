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

package com.shatteredpixel.shatteredpixeldungeon.items.potions;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;
import static com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing.pharmacophobiaProc;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CursedFlame;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FireImbue;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.HungerKnight;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.custom.agentMin.AgentMinDatasetRecorder;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.ItemStatusHandler;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.Brew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfHoneyedHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.ExoticPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShroudingFog;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfSnapFreeze;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfStormClouds;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Blindweed;
import com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot;
import com.shatteredpixel.shatteredpixeldungeon.plants.Fadeleaf;
import com.shatteredpixel.shatteredpixeldungeon.plants.Firebloom;
import com.shatteredpixel.shatteredpixeldungeon.plants.Icecap;
import com.shatteredpixel.shatteredpixeldungeon.plants.Mageroyal;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.plants.Rotberry;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sorrowmoss;
import com.shatteredpixel.shatteredpixeldungeon.plants.Starflower;
import com.shatteredpixel.shatteredpixeldungeon.plants.Stormvine;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUseItem;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;

public class Potion extends Item {

	public static final String AC_DRINK = "DRINK";
	
	//used internally for potions that can be drunk or thrown
	public static final String AC_CHOOSE = "CHOOSE";

	private static final float TIME_TO_DRINK = 1f;

	private static final LinkedHashMap<String, Integer> colors = new LinkedHashMap<String, Integer>() {
		{
			put("crimson",ItemSpriteSheet.POTION_CRIMSON);
			put("amber",ItemSpriteSheet.POTION_AMBER);
			put("golden",ItemSpriteSheet.POTION_GOLDEN);
			put("jade",ItemSpriteSheet.POTION_JADE);
			put("turquoise",ItemSpriteSheet.POTION_TURQUOISE);
			put("azure",ItemSpriteSheet.POTION_AZURE);
			put("indigo",ItemSpriteSheet.POTION_INDIGO);
			put("magenta",ItemSpriteSheet.POTION_MAGENTA);
			put("bistre",ItemSpriteSheet.POTION_BISTRE);
			put("charcoal",ItemSpriteSheet.POTION_CHARCOAL);
			put("silver",ItemSpriteSheet.POTION_SILVER);
			put("ivory",ItemSpriteSheet.POTION_IVORY);
		}
	};

	protected static final HashSet<Class<?extends Potion>> mustThrowPots = new HashSet<>();
	static{
		mustThrowPots.add(PotionOfToxicGas.class);
		mustThrowPots.add(PotionOfLiquidFlame.class);
		mustThrowPots.add(PotionOfParalyticGas.class);
		mustThrowPots.add(PotionOfFrost.class);
		
		//exotic
		mustThrowPots.add(PotionOfCorrosiveGas.class);
		mustThrowPots.add(PotionOfSnapFreeze.class);
		mustThrowPots.add(PotionOfShroudingFog.class);
		mustThrowPots.add(PotionOfStormClouds.class);
		
		//also all brews except unstable, hardcoded
	}
	
	protected static final HashSet<Class<?extends Potion>> canThrowPots = new HashSet<>();
	static{
		canThrowPots.add(PotionOfPurity.class);
		canThrowPots.add(PotionOfLevitation.class);
		
		//exotic
		canThrowPots.add(PotionOfCleansing.class);
		
		//elixirs
		canThrowPots.add(ElixirOfHoneyedHealing.class);
	}
	
	protected static ItemStatusHandler<Potion> handler;
	
	protected String color;

	//affects how strongly on-potion talents trigger from this potion
	protected float talentFactor = 1;
	//the chance (0-1) of whether on-potion talents trigger from this potion
	protected float talentChance = 1;
	
	{
		stackable = true;
		defaultAction = AC_DRINK;
	}
	
	public static void initColors() {
		handler = initColors(null);
	}

	@SuppressWarnings("unchecked")
	public static ItemStatusHandler<Potion> initColors(java.util.Random generator) {
		return new ItemStatusHandler<>((Class<? extends Potion>[]) Generator.Category.POTION.classes, colors, generator);
	}

	public static void clearColors() {
		handler = null;
	}
	
	public static void save( Bundle bundle ) {
		if (handler == null) bundle.put("potion_handler_absent", true);
		else {
			bundle.remove("potion_handler_absent");
			handler.save( bundle );
		}
	}

	public static void saveSelectively( Bundle bundle, ArrayList<Item> items ) {
		ArrayList<Class<?extends Item>> classes = new ArrayList<>();
		for (Item i : items){
			if (i instanceof ExoticPotion){
				if (!classes.contains(ExoticPotion.exoToReg.get(i.getClass()))){
					classes.add(ExoticPotion.exoToReg.get(i.getClass()));
				}
			} else if (i instanceof Potion){
				if (!classes.contains(i.getClass())){
					classes.add(i.getClass());
				}
			}
		}
		handler.saveClassesSelectively( bundle, classes );
	}
	
	@SuppressWarnings("unchecked")
	public static void restore( Bundle bundle ) {
		if (bundle.getBoolean("potion_handler_absent")) {
			clearColors();
			return;
		}
		handler = new ItemStatusHandler<>( (Class<? extends Potion>[])Generator.Category.POTION.classes, colors, bundle );
	}
	
	public Potion() {
		super();
		reset();
	}
	
	//anonymous potions are always IDed, do not affect ID status,
	//and their sprite is replaced by a placeholder if they are not known,
	//useful for items that appear in UIs, or which are only spawned for their effects
	protected boolean anonymous = false;
	public void anonymize(){
		if (!isKnown()) image = ItemSpriteSheet.POTION_HOLDER;
		anonymous = true;
	}

	@Override
	public void reset(){
		super.reset();
		if (handler != null && handler.contains(this)) {
			image = handler.image(this);
			color = handler.label(this);
		} else {
			image = ItemSpriteSheet.POTION_CRIMSON;
			color = "crimson";
		}
	}

	@Override
	public String defaultAction() {
		if (isKnown() && mustThrowPots.contains(this.getClass())) {
			return AC_THROW;
		} else if (isKnown() &&canThrowPots.contains(this.getClass())){
			return AC_CHOOSE;
		} else {
			return AC_DRINK;
		}
	}
	
	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_DRINK );
		return actions;
	}
	
	@Override
	public void execute( final Hero hero, String action ) {

		super.execute( hero, action );
		
		if (action.equals( AC_CHOOSE )){
			
			GameScene.show(new WndUseItem(null, this) );
			
		} else if (action.equals( AC_DRINK )) {
			
			if (isKnown() && mustThrowPots.contains(getClass())) {
				
					GameScene.show(
						new WndOptions(new ItemSprite(this),
								Messages.get(Potion.class, "harmful"),
								Messages.get(Potion.class, "sure_drink"),
								Messages.get(Potion.class, "yes"), Messages.get(Potion.class, "no") ) {
							{
								optionControlId(0, "selection.potion.harmful_drink");
								optionControlId(1, "selection.potion.cancel");
							}

							@Override
							protected void onSelect(int index) {
								if (index == 0) {
									drink( hero );
								}
							}
						}
					);
					
				} else {
					drink( hero );
					if(hero.pointsNegative(Talent.CHILL_WATER)*3> Random.Int(20)
							&& hero.pointsNegative(Talent.CHILL_WATER)==2){
						Buff.affect(hero, Chill.class,3);
						}

					if(hero.hasTalent(Talent.WATER_ISFOOD)){
						Buff.affect(hero, Hunger.class).affectHunger(30);
						if(hero.pointsInTalent(Talent.WATER_ISFOOD)==3){
							Talent.onFoodEaten(hero,0,null);
						}
					}
				}
			
		}
	}
	
	@Override
	public void doThrow( final Hero hero ) {

		if (isKnown()
				&& !mustThrowPots.contains(this.getClass())
				&& !canThrowPots.contains(this.getClass())) {
		
			GameScene.show(
				new WndOptions(new ItemSprite(this),
						Messages.get(Potion.class, "beneficial"),
						Messages.get(Potion.class, "sure_throw"),
						Messages.get(Potion.class, "yes"), Messages.get(Potion.class, "no") ) {
					{
						optionControlId(0, "selection.potion.beneficial_throw");
						optionControlId(1, "selection.potion.cancel");
					}

					@Override
					protected void onSelect(int index) {
						if (index == 0) {
							Potion.super.doThrow( hero );
						}
					}
				}
			);
			
		} else {
			super.doThrow( hero );
		}
	}
	
    /** This is a physical regular potion, regardless of whether its type is known. */
    public final boolean regularCoopPotion() {
        if (anonymous) return false;
        for (Class<?> c : Generator.Category.POTION.classes) if (getClass() == c) return true;
        return false;
    }

    // These elixirs have owner-specific native apply/buff paths. Do not
    // expand the projectile whitelist: their drinking support is separate.
    public final boolean drinkableCoopPotion(){
        return regularCoopPotion()||!anonymous&&(getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfArcaneArmor.class
                ||getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfAquaticRejuvenation.class
                ||getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfDragonsBlood.class
                ||getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfIcyTouch.class
                ||getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfToxicEssence.class
                ||getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfMight.class
                ||getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfHoneyedHealing.class
                ||getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfFeatherFall.class
                ||isKnown()&&(getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing.class
                    ||getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfEarthenArmor.class
                    ||getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfMagicalSight.class
                    ||getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShielding.class
                    ||getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfStamina.class));
    }
    public final boolean throwableCoopPotion(){
        return regularCoopPotion()||!anonymous&&(getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.BlizzardBrew.class
                ||getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.InfernalBrew.class
                ||getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.ShockingBrew.class
                ||getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.CausticBrew.class
                ||getClass()==AquaBrew.class||getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfHoneyedHealing.class||isKnown()&&(getClass()==PotionOfCleansing.class
                    ||getClass()==PotionOfCorrosiveGas.class||getClass()==PotionOfSnapFreeze.class
                    ||getClass()==PotionOfShroudingFog.class||getClass()==PotionOfStormClouds.class));
    }
    // Only explicitly committed actions or proven native hazards supply
    // potion provenance. Unknown environmental shatters never inherit it.
    protected static Hero coopEffectOwner;
    protected static boolean restrictedFreezeShatter;
    private static Potion furyShatterItem;
    private static Char furyShatterCaster;
    private static Potion furyColdShatterItem;
    private static com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing furyColdShatterBlob;
    private static int furyColdShatterCell=-1;
    protected final com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing furyColdShatterSource(){
        return this==furyColdShatterItem&&curItem==this&&restrictedFreezeShatter&&furyColdShatterBlob!=null
                &&furyColdShatterBlob.deliveringFuryColdAt(furyColdShatterCell)?furyColdShatterBlob:null;
    }
    // An exact bottle may supply nonhero provenance only during this one
    // validated original Fury callback; unrelated nested splashes cannot
    // inherit the token merely from a global selected wand or curUser.
    protected final Char furyShatterActor(){
        return furyShatterItem==this&&curItem==this&&restrictedFreezeShatter
                &&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChaosMagicFury.resolvingFor(furyShatterCaster)
                ?furyShatterCaster:null;
    }

    /** The native freezing callback has already removed the physical bottle.
     * Run its real shatter with scoped source, including nested callbacks.
     * This is not a throw, drink, talent proc, item activation or extra turn.
     * It does not change any of the co-op potion action admission rules. */
    public final void shatterFromEnvironment(Hero caster,int cell){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        if(party==null){shatter(cell);return;}
        Hero source=party.contains(caster)?caster:null;
        Hero previousUser=curUser,previousOwner=coopEffectOwner;
        Item previousItem=curItem;boolean previousRestricted=restrictedFreezeShatter;
        try{
            restrictedFreezeShatter=false;curUser=source;coopEffectOwner=source;curItem=this;
            shatter(cell);
        }finally{
            curUser=previousUser;curItem=previousItem;coopEffectOwner=previousOwner;restrictedFreezeShatter=previousRestricted;
        }
    }

    /**
     * Original chasm arrival shatters the entire physical bottle/stack once,
     * without a voluntary user. Exact reviewed passive and native typed
     * fire/gas outcomes are admitted, including Purity's original blob
     * clear; unreviewed nested freeze, terrain and other effects stay queued.
     */
    public final boolean coopChasmShatterAllowed(){
        Class<?> type=getClass();
        return type==PotionOfExperience.class||type==PotionOfHaste.class||type==PotionOfHealing.class
                ||type==PotionOfInvisibility.class||type==PotionOfMindVision.class||type==PotionOfPurity.class
                ||type==PotionOfLiquidFlame.class||type==PotionOfToxicGas.class
                ||type==PotionOfParalyticGas.class||type==PotionOfLevitation.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCorrosiveGas.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShroudingFog.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfStormClouds.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfHoneyedHealing.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.CausticBrew.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.ShockingBrew.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.InfernalBrew.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfSnapFreeze.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDragonsBreath.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfEarthenArmor.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfMagicalSight.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfMastery.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShielding.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfStamina.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfAquaticRejuvenation.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfArcaneArmor.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfDragonsBlood.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfFeatherFall.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfIcyTouch.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfMight.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfToxicEssence.class;
    }

    /** Validate the single native chosen arrival before consuming a special
     * bottle. This is never a client or inventory action admission query. */
    public final boolean coopChasmShatterAllowed(int cell){
        return coopChasmShatterAllowed()
                &&(getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew.class
                ||com.shatteredpixel.shatteredpixeldungeon.levels.traps.GeyserTrap.coopChasmLandingAllowed(cell))
                &&(getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfSnapFreeze.class
                ||com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing.coopChasmSnapAllowed(cell));
    }

    /** Exact queued native environmental callback, not drinking, throwing,
     * exercising talents, identifying by command, or assigning Dungeon.hero.
     * Natural falls have no accountable cast source. Preserve the calling
     * context rather than borrowing an unrelated previous potion user. */
    public final void shatterForCoopChasmArrival(int cell){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        if(party==null||Dungeon.level==null||!Dungeon.level.insideMap(cell)
                ||quantity()<=0||!coopChasmShatterAllowed(cell))
            throw new IllegalStateException("Unaudited native chasm bottle");
        Hero previousUser=curUser,previousOwner=coopEffectOwner;
        Item previousItem=curItem;boolean previousRestricted=restrictedFreezeShatter;
        try{
            curUser=null;curItem=this;coopEffectOwner=null;restrictedFreezeShatter=false;
            shatter(cell);
        }finally{
            curUser=previousUser;curItem=previousItem;coopEffectOwner=previousOwner;restrictedFreezeShatter=previousRestricted;
        }
    }

    /** Environmental cold is not a voluntary throw. Keep its physical
     * shatter callback, but validate exact bottle families and terrain before
     * detaching from a particular inventory or removing a ground stack. */
    public final boolean canFreezeShatterForCoop(int cell,Hero source,boolean provenContext){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=Dungeon.level;
        if(party==null||floor==null||Dungeon.branch!=0||source!=null&&!party.contains(source)
                ||!floor.insideMap(cell)||quantity()<=0||unique||whaleOwner()!=0||isExtractionRaidLoot()
                ||com.shatteredpixel.shatteredpixeldungeon.Challenges.isItemBlocked(this))return false;
        Class<?> type=getClass();
        // Exact six original splash-only families. Unknown color is not
        // identified by the check, only actual native shattering can do so.
        if(type==PotionOfExperience.class||type==PotionOfHaste.class||type==PotionOfHealing.class
                ||type==PotionOfInvisibility.class||type==PotionOfMindVision.class||type==PotionOfStrength.class)return true;
        if(!provenContext||type!=PotionOfFrost.class&&type!=PotionOfLiquidFlame.class)return false;
        return safeColdHazardFootprint(floor,cell,type);
    }

    private static boolean safeColdHazardFootprint(com.shatteredpixel.shatteredpixeldungeon.levels.Level floor,int cell,Class<?> type){
        // These two regular bottles seed the native 3x3 cells. Fire can then
        // continue into cardinal flammable neighbours. Check the footprint
        // afresh at actual shatter time, including any late actor or trap.
        boolean fire=type==PotionOfLiquidFlame.class;
        boolean[] seen=new boolean[floor.length()];
        java.util.ArrayDeque<Integer> pending=new java.util.ArrayDeque<>();
        for(int step:com.watabou.utils.PathFinder.NEIGHBOURS9){
            int n=cell+step;
            if(floor.insideMap(n)&&!floor.solid[n]&&!seen[n]){seen[n]=true;pending.add(n);}
        }
        while(!pending.isEmpty()){
            int n=pending.remove();
            if(floor.pit[n]||floor.getTransition(n)!=null||floor.map[n]==Terrain.WELL||floor.plants.get(n)!=null
                    ||floor.traps.get(n)!=null&&floor.traps.get(n).active)return false;
            Char ch=Actor.findChar(n);
            if(ch!=null&&ch.isAlive()&&(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic
                    ||ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC
                    ||Char.hasProp(ch,Char.Property.BOSS)||Char.hasProp(ch,Char.Property.BOSS_MINION)))return false;
            com.shatteredpixel.shatteredpixeldungeon.items.Heap heap=floor.heaps.get(n);
            if(fire&&heap!=null)for(Item item:heap.items)
                if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)return false;
            if(fire)for(int step:com.watabou.utils.PathFinder.NEIGHBOURS4){
                int next=n+step;
                if(floor.insideMap(next)&&!seen[next]&&floor.flamable[next]){seen[next]=true;pending.add(next);}
            }
        }
        return true;
    }

    /** Deferred Tower Fury has the native initial Frost inventory callback,
     * not a voluntary throw. Admit exact verified splash, area clearance,
     * cloud and bounded native fire paths; an unverified candidate must
     * explicitly fail before mutation, never be rerolled or omitted from
     * the original item draw. Tower admission remains independently gated. */
    public final boolean canFreezeShatterForFury(Char caster,int cell){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        if(party==null||!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChaosMagicFury.resolvingFor(caster))return false;
        return canFreezeShatterForTowerCold(cell,party.combatStats().originFor(Actor.findChar(cell),caster),true);
    }

    /** Pure authority preflight; not an item action or a player-side
     * availability probe. Check every actual candidate before drawing. */
    public final boolean canFreezeShatterForTowerCold(int cell,Char caster,boolean nested){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=Dungeon.level;
        if(party==null||floor==null
                ||Dungeon.branch!=com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel.BRANCH
                ||!(floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel)
                ||floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerBossLevel
                ||!floor.insideMap(cell)||quantity()<=0||unique||whaleOwner()!=0||isExtractionRaidLoot()
                ||Challenges.isItemBlocked(this))return false;
        Class<?> type=getClass();
        return type==PotionOfExperience.class||type==PotionOfHaste.class||type==PotionOfHealing.class
                ||type==PotionOfInvisibility.class||type==PotionOfMindVision.class||type==PotionOfStrength.class
                ||type==PotionOfPurity.class||type==PotionOfToxicGas.class
                ||type==PotionOfParalyticGas.class||type==PotionOfLevitation.class
                ||type==PotionOfLiquidFlame.class&&safeColdHazardFootprint(floor,cell,type)
                ||type==PotionOfFrost.class&&safeColdHazardFootprint(floor,cell,type)
                    &&(!nested||com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing.furyFootprintAllowed(cell,caster));
    }

    public final void freezeShatterForFury(Char caster,int cell){
        if(!canFreezeShatterForFury(caster,cell))throw new IllegalStateException("Unverified native Tower Fury bottle");
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        Char accountable=party.combatStats().originFor(Actor.findChar(cell),caster);
        Hero previousUser=curUser,previousOwner=coopEffectOwner;
        Item previousItem=curItem;boolean previousRestricted=restrictedFreezeShatter;
        Potion previousBottle=furyShatterItem;Char previousCaster=furyShatterCaster;
        try{
            furyShatterItem=this;furyShatterCaster=caster;
            // No voluntary item use, potion talent, primary hero alias or turn.
            curUser=null;curItem=this;coopEffectOwner=party.contains(accountable)?(Hero)accountable:null;
            restrictedFreezeShatter=true;shatter(cell);
        }finally{
            curUser=previousUser;curItem=previousItem;coopEffectOwner=previousOwner;
            restrictedFreezeShatter=previousRestricted;
            furyShatterItem=previousBottle;furyShatterCaster=previousCaster;
        }
    }

    /** The actual currently scheduled native cold actor has already
     * removed this physical bottle from its original target/heap. */
    public final void freezeShatterForFuryCold(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing cold,int cell){
        if(cold==null||!cold.deliveringFuryColdAt(cell))
            throw new IllegalStateException("Invalid native Fury cold shatter callback");
        Char caster=cold.furyColdDeliverySource(Actor.findChar(cell));
        if(!canFreezeShatterForTowerCold(cell,caster,true))
            throw new IllegalStateException("Unverified native Fury cold physical bottle");
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        Hero previousUser=curUser,previousOwner=coopEffectOwner;
        Item previousItem=curItem;boolean previousRestricted=restrictedFreezeShatter;
        Potion previousBottle=furyColdShatterItem;
        com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing previousBlob=furyColdShatterBlob;
        int previousCell=furyColdShatterCell;
        try{
            furyColdShatterItem=this;furyColdShatterBlob=cold;furyColdShatterCell=cell;
            curUser=null;curItem=this;coopEffectOwner=party.contains(caster)?(Hero)caster:null;
            restrictedFreezeShatter=true;shatter(cell);
        }finally{
            curUser=previousUser;curItem=previousItem;coopEffectOwner=previousOwner;restrictedFreezeShatter=previousRestricted;
            furyColdShatterItem=previousBottle;furyColdShatterBlob=previousBlob;furyColdShatterCell=previousCell;
        }
    }

    /** Called only after the exact physical bottle/stack has been removed.
     * curUser is null because incidental ice breakage is not someone's
     * voluntary projectile; source supplies only the proven hazard owner. */
    public final void freezeShatterForCoop(int cell,Hero source,boolean provenContext){
        if(!canFreezeShatterForCoop(cell,source,provenContext))
            throw new IllegalStateException("Unverified incidental potion shatter");
        Hero previousUser=curUser,previousSource=coopEffectOwner;
        boolean previousRestricted=restrictedFreezeShatter;
        Item previousItem=curItem;
        try{curUser=null;curItem=this;coopEffectOwner=source;restrictedFreezeShatter=true;shatter(cell);}
        finally{curUser=previousUser;curItem=previousItem;coopEffectOwner=previousSource;restrictedFreezeShatter=previousRestricted;}
    }


    /** An unidentified bottle is never distinguished by an ally-target probe.
     * Only already-known, non-hazardous native splashes can be used to
     * extinguish fire or wash ooze from a member of the party. */
    public final boolean safeCoopSplash(){
        if(!regularCoopPotion()||!isKnown())return false;
        Class<?> type=getClass();
        return type==PotionOfStrength.class||type==PotionOfHealing.class||type==PotionOfExperience.class
                ||type==PotionOfMindVision.class||type==PotionOfHaste.class||type==PotionOfInvisibility.class
                ||type==PotionOfPurity.class;
    }

    /** All unidentified regular potions use the same target policy.
     * Do not route unsupported wells, falling items, plants or live traps
     * through the solo projectile callbacks. */
    public final boolean canThrowForCoop(Hero owner,int cell){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=Dungeon.level;
        if(party==null||owner==null||!party.contains(owner)||party.incapacitated(owner)
                ||!owner.isAlive()||party.ownerOf(this)!=owner||!throwableCoopPotion()
                ||quantity()<=0||whaleOwner()!=0||isExtractionRaidLoot()||owner.belongings.lostInventory()
                ||!owner.belongings.backpack.contains(this)||Dungeon.branch!=0
                ||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(owner)
                ||!floor.insideMap(cell)||owner.fieldOfView==null||!owner.fieldOfView[cell]
                ||floor.pit[cell]||floor.map[cell]==Terrain.WELL||floor.plants.get(cell)!=null
                ||(floor.traps.get(cell)!=null&&floor.traps.get(cell).active&&!(isKnown()&&getClass()==PotionOfStormClouds.class)))return false;
        // A visible EternalFire wall stops the original projectile on
        // its near side. Accept that native impact only when it is visible,
        // adjacent to the wall, and otherwise a normal legal target.
        int impact=coopPotionImpact(owner,cell);
        if(impact<0||!floor.insideMap(impact)||!owner.fieldOfView[impact]
                ||floor.pit[impact]||floor.map[impact]==Terrain.WELL||floor.plants.get(impact)!=null
                ||(floor.traps.get(impact)!=null&&floor.traps.get(impact).active&&!(isKnown()&&getClass()==PotionOfStormClouds.class)))return false;
        Char victim=Actor.findChar(impact);
        if(victim!=null){
            if(!victim.isAlive()||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(victim))return false;
            if(victim instanceof Hero&&party.contains((Hero)victim)){
                if(party.incapacitated((Hero)victim))return false;
                boolean safe=safeCoopSplash()&&(victim.buff(Burning.class)!=null||victim.buff(Ooze.class)!=null);
                boolean advanced=!regularCoopPotion()&&(victim==owner||party.friendlyTarget(owner,victim));
                boolean honey=getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfHoneyedHealing.class
                        &&!Dungeon.isChallenged(Challenges.NO_HEALING);
                boolean supportive=isKnown()&&(getClass()==PotionOfCleansing.class||getClass()==PotionOfShroudingFog.class||getClass()==PotionOfStormClouds.class);
                if(!safe&&!advanced&&!supportive&&!honey)return false;
            }else if((!Actor.isHostile(owner,victim)&&!(getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfHoneyedHealing.class
                    &&victim.alignment==Char.Alignment.ALLY))||victim.invisible!=0)return false;
        }
        return victim!=null||floor.passable[impact]||isKnown()&&getClass()==PotionOfStormClouds.class
                &&!floor.solid[impact]&&floor.traps.get(impact)!=null;
    }

    private int coopPotionImpact(Hero owner,int target){
        int impact=throwPos(owner,target);
        if(impact==target)return impact;
        com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=Dungeon.level;
        com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob flame=
                floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire.class);
        // No identity check: unknown regular potions all have the same
        // destination eligibility. Never retarget to an intervening actor.
        if(flame instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire
                &&!floor.solid[target]&&((com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire)flame).flameAt(target)
                &&floor.insideMap(impact)&&floor.distance(impact,target)==1
                &&floor.passable[impact]&&Actor.findChar(impact)==null)return impact;
        return -1;
    }

    /** Execute the actual native impact at the authoritative actor boundary. */
    public final boolean throwForCoop(Hero owner,int cell){
        if(!Actor.isCurrentActor(owner)||owner.sprite!=null||!canThrowForCoop(owner,cell))return false;
        cell=coopPotionImpact(owner,cell);
        Hero previousUser=curUser;
        Item previousItem=curItem;
        Hero previousEffectOwner=coopEffectOwner;
        try{
            curUser=owner;curItem=this;coopEffectOwner=owner;
            Char victim=Actor.findChar(cell);
            owner.beginRangedAction();
            float delay=castDelay(owner,cell);
            com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica shot=
                    new com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica(owner.pos,cell,
                            com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica.WONT_STOP);
            int dist=Math.min(256,shot.path.indexOf(cell));int[] edges=new int[Math.max(0,dist)*2];
            for(int i=0;i<dist;i++){edges[2*i]=shot.path.get(i);edges[2*i+1]=shot.path.get(i+1);}
            Item detached=detach(owner.belongings.backpack);
            if(!(detached instanceof Potion))throw new IllegalStateException("Verified potion could not detach");
            curItem=detached;
            java.util.LinkedHashMap<Char,Integer> pushOrigins=new java.util.LinkedHashMap<>();
            if(detached instanceof AquaBrew)for(int offset:com.watabou.utils.PathFinder.NEIGHBOURS9){
                int pos=cell+offset;
                if(!Dungeon.level.insideMap(pos))continue;
                Char occupant=Actor.findChar(pos);
                if(occupant!=null)pushOrigins.put(occupant,pos);
            }
            if(victim==null)owner.spend(delay);
            ((Potion)detached).onThrow(cell);
            if(victim!=null){
                if(victim.isAlive()&&Actor.isHostile(owner,victim)&&owner.hasTalent(Talent.IMPROVISED_PROJECTILES)
                        &&owner.buff(Talent.ImprovisedProjectileCooldown.class)==null){
                    Buff.affect(victim,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness.class,
                            1f+owner.pointsInTalent(Talent.IMPROVISED_PROJECTILES));
                    Buff.affect(owner,Talent.ImprovisedProjectileCooldown.class,20f);
                }
                if(owner.buff(Talent.LethalMomentumTracker.class)!=null){
                    owner.buff(Talent.LethalMomentumTracker.class).detach();delay=0f;
                }
                owner.spend(delay);
            }
            int[] pushes=new int[pushOrigins.size()*3];int pushCount=0;
            for(java.util.Map.Entry<Char,Integer> entry:pushOrigins.entrySet()){
                Char displaced=entry.getKey();int before=entry.getValue();
                if(displaced.pos!=before&&Dungeon.level.insideMap(displaced.pos)){
                    pushes[pushCount++]=displaced.id();pushes[pushCount++]=before;pushes[pushCount++]=displaced.pos;
                }
            }
            com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active()
                    .recordWandTrace(owner,edges,0xFFC6D2E8,java.util.Arrays.copyOf(pushes,pushCount));
            owner.next();
            return true;
        }finally{
            curUser=previousUser;curItem=previousItem;coopEffectOwner=previousEffectOwner;
        }
    }

    /** Explicit committed drink; the legacy local selector is not used. */
    public final boolean drinkForCoop(Hero hero) {
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party =
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        if (party == null || !party.contains(hero) || hero.sprite != null
                || !com.shatteredpixel.shatteredpixeldungeon.actors.Actor.isCurrentActor(hero)
                || !drinkableCoopPotion() || quantity() <= 0 || !hero.belongings.contains(this) || !hero.belongings.backpack.contains(this)) return false;
        // Several legacy shatter effects read curUser. Keep that selector context strictly scoped.
        Hero previousUser = curUser;
        Item previousItem = curItem;
        Hero previousEffectOwner=coopEffectOwner;
        try {
            curUser = hero;
            coopEffectOwner=hero;
            curItem = this;
            drink(hero);
        } finally {
            curUser = previousUser;
            curItem = previousItem;
            coopEffectOwner=previousEffectOwner;
        }
        return true;
    }

    protected void drink( Hero hero ) {
		boolean challengeAlreadyPoisons = !anonymous
				&& Dungeon.isChallenged(Challenges.NO_HEALING)
				&& Dungeon.isChallenged(Challenges.EXTREME_ENVIRONMENT)
				&& !hero.buffs(PotionCooldown.class).isEmpty();
		AgentMinDatasetRecorder.onPotionDrank(this);
		
		Item consumed=detach( hero.belongings.backpack );
		
		hero.spend( TIME_TO_DRINK );
		if (!anonymous && Dungeon.level != null) {
			Dungeon.level.onHeroConsumableUsed(hero, this);
		}
		hero.busy();
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty room=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        if(room!=null&&room.privateVision())room.withKnowledgeReader(hero,()->apply(hero));
        else apply(hero);
        if(room!=null&&(getClass()==PotionOfStrength.class
                ||getClass()==com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfMight.class))
            room.recordStrengthDose(hero,consumed);
		
		Sample.INSTANCE.play( Assets.Sounds.DRINK );

		
		if (hero.sprite != null) hero.sprite.operate( hero.pos );

		if (!anonymous) {
			Catalog.countUse(getClass());
			if((this instanceof PotionOfLiquidFlame) && hero.hasTalent(Talent.BACKFIRED)){
				Buff.affect(hero,FireImbue.class).set(2+hero.pointsInTalent(Talent.BACKFIRED)*3);
			}
			if(hero.hasTalent(Talent.BOOZY)){
				Buff.affect(hero, Healing.class).setHeal(5*hero.pointsInTalent(Talent.BOOZY),0.2f,1);
				Barkskin.conditionallyAppend(hero, 5*hero.pointsInTalent(Talent.BOOZY), 1 );
			}
			if (Random.Float() < talentChance) {
				Talent.onPotionUsed(hero, hero.pos, talentFactor, this);
			}
			if(Dungeon.isChallenged(Challenges.NO_HEALING) && Dungeon.isChallenged(Challenges.EXTREME_ENVIRONMENT) && !hero.buffs(PotionCooldown.class).isEmpty()){
				pharmacophobiaProc( hero );
				GLog.w(Messages.get(this,"no_healing"));
			}
			if(Dungeon.isChallenged(Challenges.NO_HEALING) && Dungeon.isChallenged(Challenges.EXTREME_ENVIRONMENT) && hero.buffs(PotionCooldown.class).isEmpty()){
				Buff.affect(hero,PotionCooldown.class,20f);
				GLog.w(Messages.get(this,"no_healing"));
			}
		}
		HungerKnight.onPotionDrank(hero, challengeAlreadyPoisons);
	}
	
	@Override
	protected void onThrow( int cell ) {
		if (Dungeon.level.map[cell] == Terrain.WELL || Dungeon.level.pit[cell]) {
			
			super.onThrow( cell );
			
		} else  {

			//aqua brew and storm clouds specifically don't press cells, so they can disarm traps
			if (!(this instanceof AquaBrew) && !(this instanceof PotionOfStormClouds)){
				Dungeon.level.pressCell( cell );
			}
			shatter( cell );

			if (!anonymous && (mustThrowPots.contains(getClass())
					|| canThrowPots.contains(getClass()) || this instanceof Brew)) {
				Catalog.countUse(getClass());
				if (Random.Float() < talentChance) {
					Talent.onPotionUsed(curUser, cell, talentFactor, this);
				}
			}
			
		}
	}
	
	public void apply( Hero hero ) {
		shatter( hero.pos );
	}
	
	public void shatter( int cell ) {
		splash( cell );
		if (Dungeon.level.heroFOV[cell]) {
			GLog.i( Messages.get(Potion.class, "shatter") );
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
		}
	}

	@Override
	public void cast( final Hero user, int dst ) {
			super.cast(user, dst);
	}
	
    /** Native shatter has already reached its original visual identification
     * branch. Hard rooms award it only to genuine active observers. */
    protected final void identifyVisibleShatter(int cell){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        if(party==null||!party.privateVision()){identify();return;}
        for(Hero witness:party.heroes())if(!party.incapacitated(witness)&&witness.isAlive()
                &&witness.fieldOfView!=null&&cell>=0&&cell<witness.fieldOfView.length&&witness.fieldOfView[cell])
            party.withKnowledgeReader(witness,()->identify());
    }

	public boolean isKnown() {
		return anonymous || (handler != null && handler.isKnown( this ));
	}
	
	public void setKnown() {
		if (!anonymous) {
			if (!isKnown()) {
				handler.know(this);
				updateQuickslot();
			}
			
            com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty p=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
            Hero observer=p!=null&&p.privateVision()?p.knowledgeRecipient(this):Dungeon.hero;
			if (observer!=null && observer.isAlive()) {
				Catalog.setSeen(getClass());
				Statistics.itemTypesDiscovered.add(getClass());
			}
		}
	}
	
	@Override
	public Item identify( boolean byHero ) {
		super.identify(byHero);

		if (!isKnown()) {
			setKnown();
		}
		return this;
	}
	
	@Override
	public String name() {
		return isKnown() ? super.name() : Messages.get(this, color);
	}

	@Override
	public String info() {
		//skip custom notes if anonymized and un-Ided
		return (anonymous && (handler == null || !handler.isKnown( this ))) ? desc() : super.info();
	}

	@Override
	public String desc() {
		if (!isKnown()) return Messages.get(this, "unknown_desc");
		String desc = super.desc();
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty p=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        Hero observer=p!=null&&p.privateVision()?p.knowledgeRecipient(this):Dungeon.hero;
		if (observer != null && (observer.heroClass == HeroClass.FRIAR
				|| observer.subClass.is(HeroSubClass.ALCHEMIST))) {
			String key = observer.subClass.is(HeroSubClass.ALCHEMIST) ? "alchemist_desc" : "friar_desc";
			if (Messages.canget(getClass(), key)) desc += "\n\n" + Messages.get(this, key);
		}
		return desc;
	}
	
	@Override
	public boolean isIdentified() {
		return isKnown();
	}
	
	@Override
	public boolean isUpgradable() {
		return false;
	}
	
	public static HashSet<Class<? extends Potion>> getKnown() {
		return handler.known();
	}
	
	public static HashSet<Class<? extends Potion>> getUnknown() {
		return handler.unknown();
	}
	
	public static boolean allKnown() {
		return handler != null && handler.known().size() == Generator.Category.POTION.classes.length;
	}
	
	protected int splashColor(){
		return anonymous ? 0x00AAFF : ItemSprite.pick( image, 5, 9 );
	}
	
    /** The physical bottle still shatters and affects terrain, but its direct
     * splash/cleansing must not mutate a paused downed body or a protected
     * native War preparation actor. Ordinary live recipients are unchanged. */
    protected static boolean splashTargetAllowed(Char ch){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        return ch!=null&&(party==null||ch.isAlive()&&!party.incapacitated(ch)
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(ch));
    }

	protected void splash( int cell ) {
		Fire fire = (Fire)Dungeon.level.blobs.get( Fire.class );
		if (fire != null) {
			fire.clear(cell);
		}
		CursedFlame cursedFlame = (CursedFlame) Dungeon.level.blobs.get(CursedFlame.class);
		if (cursedFlame != null) cursedFlame.clear(cell);

		Char ch = Actor.findChar(cell);
		if (splashTargetAllowed(ch) && ch.alignment == Char.Alignment.ALLY) {
			Buff.detach(ch, Burning.class);
			Buff.detach(ch, Ooze.class);
		}

		if (com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active() == null && Dungeon.level.heroFOV[cell]) {
			if (ch != null) {
				Splash.at(ch.sprite.center(), splashColor(), 5);
			} else {
				Splash.at(cell, splashColor(), 5);
			}
		}
	}
	
	@Override
    public int value() {
        return value(Potion.class, quantity, false);
    }

    /** Pure value using regular-type knowledge, including for exotic forms. */
    public static int value(Class<?> type, int quantity, boolean known) {
        Class<?> regular = com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.ExoticPotion.exoToReg.get(type);
        if (regular != null) return (value(regular, 1, known) + 20) * quantity;
        if (known && (type == PotionOfInvisibility.class || type == PotionOfLevitation.class || type == PotionOfParalyticGas.class || type == PotionOfPurity.class || type == PotionOfHaste.class)) return 40 * quantity;
        if (known && (type == PotionOfStrength.class || type == PotionOfExperience.class)) return 50 * quantity;
        return 30 * quantity;
    }

	@Override
	public int energyVal() {
		return 6 * quantity;
	}

	public static class PlaceHolder extends Potion {
		
		{
			image = ItemSpriteSheet.POTION_HOLDER;
		}
		
		@Override
		public boolean isSimilar(Item item) {
			return ExoticPotion.regToExo.containsKey(item.getClass())
					|| ExoticPotion.regToExo.containsValue(item.getClass());
		}
		
		@Override
		public String info() {
			return "";
		}
	}
	
	public static class SeedToPotion extends Recipe {
		
		public static HashMap<Class<?extends Plant.Seed>, Class<?extends Potion>> types = new HashMap<>();
		static {
			types.put(Blindweed.Seed.class,     PotionOfInvisibility.class);
			types.put(Mageroyal.Seed.class,     PotionOfPurity.class);
			types.put(Earthroot.Seed.class,     PotionOfParalyticGas.class);
			types.put(Fadeleaf.Seed.class,      PotionOfMindVision.class);
			types.put(Firebloom.Seed.class,     PotionOfLiquidFlame.class);
			types.put(Icecap.Seed.class,        PotionOfFrost.class);
			types.put(Rotberry.Seed.class,      PotionOfStrength.class);
			types.put(Sorrowmoss.Seed.class,    PotionOfToxicGas.class);
			types.put(Starflower.Seed.class,    PotionOfExperience.class);
			types.put(Stormvine.Seed.class,     PotionOfLevitation.class);
			types.put(Sungrass.Seed.class,      PotionOfHealing.class);
			types.put(Swiftthistle.Seed.class,  PotionOfHaste.class);
		}
		
		@Override
		public boolean testIngredients(ArrayList<Item> ingredients) {
			if (ingredients.size() != 3) {
				return false;
			}
			
			for (Item ingredient : ingredients){
				if (!(ingredient instanceof Plant.Seed
						&& ingredient.quantity() >= 1
						&& types.containsKey(ingredient.getClass()))){
					return false;
				}
			}
			return true;
		}
		
		@Override
		public int cost(ArrayList<Item> ingredients) {
			return 0;
		}
		
		@Override
		public Item brew(ArrayList<Item> ingredients) {
            return brewFor(hero,ingredients);
        }

        public Item brewFor(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero owner,ArrayList<Item> ingredients) {
			if (!testIngredients(ingredients)) return null;
			
			for (Item ingredient : ingredients){
				ingredient.quantity(ingredient.quantity() - 1);
			}
			
			ArrayList<Class<?extends Plant.Seed>> seeds = new ArrayList<>();
			for (Item i : ingredients) {
				if (!seeds.contains(i.getClass())) {
					seeds.add((Class<? extends Plant.Seed>) i.getClass());
				}
			}
			
			Potion result;
			
			if ( (seeds.size() == 2 && Random.Int(4) == 0)
					|| (seeds.size() == 3 && Random.Int(2) == 0)) {
				
				result = (Potion) Generator.randomUsingDefaults( Generator.Category.POTION );
				
			} else {
				result = Reflection.newInstance(types.get(Random.element(ingredients).getClass()));
				
			}
			
			if (seeds.size() == 1){
				result.identify();
			}

			while (result instanceof PotionOfHealing
					&& Random.Int(10) < Dungeon.LimitedDrops.COOKING_HP.count) {

				result = (Potion) Generator.randomUsingDefaults(Generator.Category.POTION);
			}
			
			if (result instanceof PotionOfHealing) {
				Dungeon.LimitedDrops.COOKING_HP.count++;
			}
			int outQuantity = 1;
			result.quantity(outQuantity + Talent.miracleAlchemyBonus(owner, result));
			
			return result;
		}
		
		@Override
		public Item sampleOutput(ArrayList<Item> ingredients) {
			try {
				Item result = new WndBag.Placeholder(ItemSpriteSheet.POTION_HOLDER){

					@Override
					public String name() {
						return Messages.get(Potion.SeedToPotion.class, "name");
					}

					@Override
					public String info() {
						return "";
					}
				};
				int outQuantity = 1;
				result.quantity(outQuantity + Talent.miracleAlchemyBonus(hero, result));
				return result;
			} catch (Exception e) {
				ShatteredPixelDungeon.reportException( e );
				return null;
			}
		}
	}

	public static class PotionCooldown extends FlavourBuff {
		public int icon() { return BuffIndicator.TIME; }
		public void tintIcon(Image icon) { icon.hardlight(0.608f, 0.196f, 0.6f); }
		public float iconFadePercent() { return Math.max(0, visualcooldown() / 20); }
	};
}
