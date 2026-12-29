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

package com.shatteredpixel.shatteredpixeldungeon.items.bombs;

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.BlacksmithWebAnchor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Honeypot;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.MetalShard;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.AlchemyScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;

public class Bomb extends Item {
	
	{
		image = ItemSpriteSheet.BOMB;

		defaultAction = AC_LIGHTTHROW;
		usesTargeting = true;

		stackable = true;
	}

	public Fuse fuse;

	//FIXME using a static variable for this is kinda gross, should be a better way
	private static boolean lightingFuse = false;

	private static final String AC_LIGHTTHROW = "LIGHTTHROW";

	@Override
	public boolean isSimilar(Item item) {
		return super.isSimilar(item) && this.fuse == ((Bomb) item).fuse;
	}
	
	public boolean explodesDestructively(){
		return true;
	}

	protected int explosionRange(){
		return 1;
	}

	/** Called after this bomb has finished resolving its direct character hits. */
	protected void onExplosionComplete(ArrayList<Char> affectedChars) {
	}

	/**
	 * Returns whether the bomb participates in the bomb-related talent rules.
	 * Regrowth Bomb is intentionally excluded because it does not deal damage.
	 */
	public static boolean supportsBombTalents(Bomb bomb) {
		return !(bomb instanceof RegrowthBomb);
	}

	/** Applies Bomb Maniac's damage multiplier to a bomb or bomb-like effect. */
	public static int damageWithBombTalents(Hero hero, int damage) {
		if (hero != null && hero.hasTalent(Talent.BOMB_MANIAC)) {
			damage *= 1 + hero.pointsInTalent(Talent.BOMB_MANIAC) * 0.25f;
		}
		return damage;
	}

	/** Applies Bomb Maniac's damage multiplier when the source is a Bomb. */
	public static int damageWithBombTalents(Bomb bomb, Hero hero, int damage) {
		return supportsBombTalents(bomb) ? damageWithBombTalents(hero, damage) : damage;
	}

	/** Applies Shock Bomb once to a non-hero target. */
	public static void applyShockBomb(Hero hero, Char target) {
		if (hero != null && target != hero && hero.hasTalent(Talent.SHOCK_BOMB)) {
			Buff.affect(target, Paralysis.class, hero.pointsInTalent(Talent.SHOCK_BOMB));
		}
	}

	/** Applies Shock Bomb when the source is a Bomb. */
	public static void applyShockBomb(Bomb bomb, Hero hero, Char target) {
		if (supportsBombTalents(bomb)) {
			applyShockBomb(hero, target);
		}
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions( hero );
		actions.add ( AC_LIGHTTHROW );
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {

		if (action.equals(AC_LIGHTTHROW)) {
			lightingFuse = true;
			action = AC_THROW;
		} else
			lightingFuse = false;

		super.execute(hero, action);
	}

	protected Fuse createFuse(){
		return new Fuse();
	}

	@Override
	public void onThrow( int cell ) {
		if (!Dungeon.level.pit[ cell ] && lightingFuse) {
			Actor.addDelayed(fuse = createFuse().ignite(this), 2);
		}
		super.onThrow( cell );
	}

	@Override
	public boolean doPickUp(Hero hero, int pos) {
		if (fuse != null) {
			GLog.w( Messages.get(this, "snuff_fuse") );
			fuse = null;
		}
		return super.doPickUp(hero, pos);
	}

    /** Audited synchronous range-one blasts share the original geometry.
     * Enhanced/armed bombs have distinct callbacks or actor ownership and
     * must not enter through this boundary. A stack can be inspected for
     * loading; the effect itself requires an already detached unit. */
    private transient boolean coopBlastResolved;
    public final boolean coopExplosionTypeAllowed() {
        Class<?> type=getClass();
        return !coopBlastResolved&&fuse==null&&(type==Bomb.class||type==ConjuredBomb.class
                ||type==Explosive.ExplosiveCurseBomb.class);
    }

    private static ArrayList<Integer> auditedBlastCells(int center){
        Level l=Dungeon.level;
        if(l==null||!l.insideMap(center))return null;
        boolean[] explodable=BArray.not(l.solid,null);
        BArray.or(l.flamable,explodable,explodable);
        PathFinder.buildDistanceMap(center,explodable,1);
        ArrayList<Integer> cells=new ArrayList<>();
        for(int c=0;c<l.length();c++)if(PathFinder.distance[c]!=Integer.MAX_VALUE){
            if(!l.insideMap(c)||BlacksmithWebAnchor.existsAt(c))return null;
            if(l.flamable[c]){
                int t=l.map[c];
                if(l.traps.get(c)!=null||l.plants.get(c)!=null
                        ||(t!=Terrain.GRASS&&t!=Terrain.HIGH_GRASS&&t!=Terrain.DOOR
                        &&t!=Terrain.OPEN_DOOR&&t!=Terrain.BARRICADE))return null;
            }
            Heap heap=l.heaps.get(c);
            if(heap!=null&&heap.type==Heap.Type.HEAP)for(Item i:heap.items){
                if(i.unique||i.isUpgradable()||i instanceof EquipableItem)continue;
                // Native heap callbacks could shatter a potion, transform
                // a honeypot or chain into a different explosive. Do not
                // silently remove those items or lose their provenance.
                if(i instanceof Potion||i instanceof Bomb||i instanceof Honeypot.ShatteredPot)return null;
            }
            cells.add(c);
        }
        return cells;
    }

    /** Pure geometry/item safety preflight (apart from PathFinder scratch).
     * Callers validate the relevant exact physical input before spending. */
    public static boolean coopBlastAllowed(int center){
        return CoopParty.active()!=null&&auditedBlastCells(center)!=null;
    }

    /** Resolve one real native blast synchronously. No implicit item,
     * charge, ammunition or time consumption: the due owner's native
     * physical action validates and commits those exactly once itself.
     * This source may be a detached normal bomb or a transient conjuration,
     * never an inventory/heap bomb or an unexamined bomb subclass. */
    public final boolean explodeForCoop(Hero owner,int center){
        CoopParty party=CoopParty.active();
        if(party==null||owner==null||!party.contains(owner)||!owner.isAlive()
                ||party.incapacitated(owner)||!Actor.isCurrentActor(owner)||!coopExplosionTypeAllowed()
                ||quantity()!=1||party.ownerOf(this)!=null)return false;
        Level l=Dungeon.level;
        for(Heap heap:l.heaps.valueList())if(heap.items.contains(this))return false;
        ArrayList<Integer> cells=auditedBlastCells(center);
        if(cells==null)return false;
        coopBlastResolved=true;
        ArrayList<Char> victims=new ArrayList<>();
        for(int c:cells){Char ch=Actor.findChar(c);if(ch!=null)victims.add(ch);}
        for(int c:cells){
            if(l.flamable[c])l.destroy(c);
            Heap heap=l.heaps.get(c);if(heap!=null)heap.explode();
        }
        // The original damage ordering is map-cell order and DR is
        // applied after the actual caster's native talent multiplier.
        for(Char ch:victims){
            if(!ch.isAlive()||party.incapacitated(ch)||party.blocksFriendlyEffect(owner,ch)||WarCommander.protects(ch))continue;
            int dmg=damageWithBombTalents(this,owner,Random.NormalIntRange(4+Dungeon.scalingDepth(),12+3*Dungeon.scalingDepth()))-ch.drRoll();
            final int hit=dmg;
            if(hit>0)party.combatStats().withActorEffect(owner,ch,this,()->ch.damage(hit,this,DamageTag.PHYSICAL));
            if(ch.isAlive()&&!party.incapacitated(ch))applyShockBomb(this,owner,ch);
        }
        // All three exact admitted classes have an empty completion hook.
        onExplosionComplete(victims);
        for(int k:PathFinder.NEIGHBOURS9)l.destroyRegionDeco(center+k);
        party.refreshVision();
        return true;
    }

	public void explode(int cell){
		//We're blowing up, so no need for a fuse anymore.
		this.fuse = null;
		Hero hero = Dungeon.hero;

		Sample.INSTANCE.play( Assets.Sounds.BLAST );

		if (explodesDestructively()) {

			ArrayList<Integer> affectedCells = new ArrayList<>();
			ArrayList<Char> affectedChars = new ArrayList<>();
			
			if (ShatteredPixelDungeon.scene() instanceof GameScene && Dungeon.level.heroFOV[cell] ) {
				CellEmitter.center(cell).burst(BlastParticle.FACTORY, 30);
			}
			
			boolean terrainAffected = false;
			boolean[] explodable = new boolean[Dungeon.level.length()];
			BArray.not( Dungeon.level.solid, explodable);
			BArray.or( Dungeon.level.flamable, explodable, explodable);
			PathFinder.buildDistanceMap( cell, explodable, explosionRange() );
			for (int i = 0; i < PathFinder.distance.length; i++) {
				if (PathFinder.distance[i] != Integer.MAX_VALUE) {
					affectedCells.add(i);
					Char ch = Actor.findChar(i);
					if (ch != null) {
						affectedChars.add(ch);
					}
				}
			}

			for (int i : affectedCells){
				if (ShatteredPixelDungeon.scene() instanceof GameScene && Dungeon.level.heroFOV[i]) {
					CellEmitter.get(i).burst(SmokeParticle.FACTORY, 4);
				}

				if (Dungeon.level.flamable[i]) {
					Dungeon.level.destroy(i);
					GameScene.updateMap(i);
					terrainAffected = true;
				}

				//destroys items / triggers bombs caught in the blast.
				Heap heap = Dungeon.level.heaps.get(i);
				if (heap != null) {
					heap.explode();
				}
			}
			
			for (Char ch : affectedChars){

				//if they have already been killed by another bomb
				if(!ch.isAlive()){
					continue;
				}

				int dmg = Random.NormalIntRange(4 + Dungeon.scalingDepth(), 12 + 3*Dungeon.scalingDepth());
				dmg = damageWithBombTalents(this, hero, dmg);
				dmg -= ch.drRoll();


				if (dmg > 0) {
					ch.damage(dmg, this, DamageTag.PHYSICAL);
				}
				applyShockBomb(this, hero, ch);

				
				if (hero != null && ch == hero && !ch.isAlive()) {
					if (this instanceof ConjuredBomb){
						Badges.validateDeathFromFriendlyMagic();
					}
					GLog.n(Messages.get(this, "ondeath"));
					Dungeon.fail(this);
				}
			}
			

			onExplosionComplete(affectedChars);

			for (int p = 0; p < PathFinder.NEIGHBOURS9.length; p++) {
				int i = cell + PathFinder.NEIGHBOURS9[p];
				if (Dungeon.level.destroyRegionDeco(i)){
					Splash.at(i, 0x555555, 10);
					Sample.INSTANCE.play( Assets.Sounds.MINE, 0.6f );
					GameScene.updateMap(i);
					terrainAffected = true;
				}
			}
			if (terrainAffected) {
				Dungeon.observe();
			}
		}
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
	public Item random() {
		return randomType(null) == DoubleBomb.class ? new DoubleBomb() : this;
	}

	public static Class<? extends Bomb> randomType(java.util.Random generator) {
		int roll = generator == null ? Random.Int(4) : generator.nextInt(4);
		return roll == 0 ? DoubleBomb.class : Bomb.class;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return fuse != null ? new ItemSprite.Glowing( 0xFF0000, 0.6f) : null;
	}

	@Override
    public int value() {
        return value(quantity);
    }

    public static int value(int quantity) {
		return 15 * quantity;
	}
	
	@Override
	public String desc() {
		int depth = hero == null ? 1 : Dungeon.scalingDepth();
		String desc = Messages.get(this, "desc", 4+depth, 12+3*depth);
		if (fuse == null) {
			return desc + "\n\n" + Messages.get(this, "desc_fuse");
		} else {
			return desc + "\n\n" + Messages.get(this, "desc_burning");
		}
	}

	private static final String FUSE = "fuse";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put( FUSE, fuse );
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains( FUSE ))
			Actor.add( fuse = ((Fuse)bundle.get(FUSE)).ignite(this) );
	}

	//used to track the death from friendly magic badge, if an explosion was conjured by magic
	public static class ConjuredBomb extends Bomb{};

	public static class Fuse extends Actor{

		{
			actPriority = BLOB_PRIO+1; //after hero, before other actors
		}

		protected Bomb bomb;

		public Fuse ignite(Bomb bomb){
			this.bomb = bomb;
			return this;
		}

		@Override
		protected boolean act() {

			//something caused our bomb to explode early, or be defused. Do nothing.
			if (bomb.fuse != this){
				snuff();
				return true;
			}

			//look for our bomb, remove it from its heap, and blow it up.
			for (Heap heap : Dungeon.level.heaps.valueList()) {
				if (heap.items.contains(bomb)) {

					trigger(heap);
					return true;
				}
			}

			//can't find our bomb, something must have removed it, do nothing.
			bomb.fuse = null;
			snuff();
			return true;
		}

		protected void trigger(Heap heap){
			heap.remove(bomb);
			Catalog.countUse(bomb.getClass());
			bomb.explode(heap.pos);
			snuff();
		}

		public boolean freeze(){
			bomb.fuse = null;
			snuff();
			return true;
		}

		public void snuff(){
			Actor.remove( this );
		}
	}


	public static class DoubleBomb extends Bomb{

		{
			image = ItemSpriteSheet.DBL_BOMB;
			stackable = false;
		}

		@Override
		public boolean doPickUp(Hero hero, int pos) {
			Bomb bomb = new Bomb();
			bomb.quantity(2);
			if (bomb.doPickUp(hero, pos)) {
				//isaaaaac.... (don't bother doing this when not in english)
				if (hero.sprite != null && SPDSettings.language() == Languages.ENGLISH)
					hero.sprite.showStatus(CharSprite.NEUTRAL, "1+1 free!");
				return true;
			}
			return false;
		}
	}
	
	public static class EnhanceBomb extends Recipe {
		
		public static final LinkedHashMap<Class<?extends Item>, Class<?extends Bomb>> validIngredients = new LinkedHashMap<>();
		static {
			validIngredients.put(PotionOfFrost.class,           FrostBomb.class);
			validIngredients.put(ScrollOfMirrorImage.class,     WoollyBomb.class);
			
			validIngredients.put(PotionOfLiquidFlame.class,     Firebomb.class);
			validIngredients.put(ScrollOfRage.class,            Noisemaker.class);
			
			validIngredients.put(PotionOfInvisibility.class,    SmokeBomb.class);
			validIngredients.put(ScrollOfRecharging.class,      FlashBangBomb.class);
			
			validIngredients.put(PotionOfHealing.class,         RegrowthBomb.class);
			validIngredients.put(ScrollOfRemoveCurse.class,     HolyBomb.class);
			
			validIngredients.put(GooBlob.class,                 ArcaneBomb.class);
			validIngredients.put(MetalShard.class,              ShrapnelBomb.class);
		}
		
		private static final HashMap<Class<?extends Bomb>, Integer> bombCosts = new HashMap<>();
		static {
			bombCosts.put(FrostBomb.class,      0);
			bombCosts.put(WoollyBomb.class,     0);
			
			bombCosts.put(Firebomb.class,       1);
			bombCosts.put(Noisemaker.class,     1);
			
			bombCosts.put(SmokeBomb.class,      2);
			bombCosts.put(FlashBangBomb.class,      2);

			bombCosts.put(RegrowthBomb.class,   3);
			bombCosts.put(HolyBomb.class,       3);
			
			bombCosts.put(ArcaneBomb.class,     6);
			bombCosts.put(ShrapnelBomb.class,   6);
		}
		
		@Override
		public boolean testIngredients(ArrayList<Item> ingredients) {
			boolean bomb = false;
			boolean ingredient = false;
			
			for (Item i : ingredients){
				if (!i.isIdentified()) return false;
				if (i.getClass().equals(Bomb.class)){
					bomb = true;
				} else if (validIngredients.containsKey(i.getClass())){
					ingredient = true;
				}
			}
			
			return bomb && ingredient;
		}
		
		@Override
		public int cost(ArrayList<Item> ingredients) {
			for (Item i : ingredients){
				if (validIngredients.containsKey(i.getClass())){
					return (bombCosts.get(validIngredients.get(i.getClass())));
				}
			}
			return 0;
		}
		
		@Override
		public Item brew(ArrayList<Item> ingredients) {
			Item result = null;
			
			for (Item i : ingredients){
				i.quantity(i.quantity()-1);
				if (validIngredients.containsKey(i.getClass())){
					result = Reflection.newInstance(validIngredients.get(i.getClass()));
				}
			}

			if (result instanceof ArcaneBomb){
				Catalog.countUse(GooBlob.class);
			} else if (result instanceof ShrapnelBomb){
				Catalog.countUse(MetalShard.class);
			}

			return result;
		}
		
		@Override
		public Item sampleOutput(ArrayList<Item> ingredients) {
			for (Item i : ingredients){
				if (validIngredients.containsKey(i.getClass())){
					return Reflection.newInstance(validIngredients.get(i.getClass()));
				}
			}
			return null;
		}
	}
}
