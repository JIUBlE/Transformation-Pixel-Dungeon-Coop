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

package com.shatteredpixel.shatteredpixeldungeon.plants;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfRegrowth;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class Plant implements Bundlable {
	
	public int image;
	public int pos;

	protected Class<? extends Plant.Seed> seedClass;
	private Item generationSeed;

	public final List<Item.GenerationSource> generationSources() {
		return generationSeed == null ? Collections.emptyList() : generationSeed.generationSources();
	}

	public void trigger(){

		Char ch = Actor.findChar(pos);
        CoopParty party=CoopParty.active();
        // Native environmental activation can benefit or damage a living
        // occupant. A co-op downed body or closed War preparation lease is
        // paused, not a legal plant recipient. Keep the real plant intact.
        if(party!=null&&ch!=null&&(!ch.isAlive()||party.incapacitated(ch)
                ||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(ch)))return;

		if (ch instanceof Hero){
			((Hero) ch).interrupt();
		}

        Hero[] observers=party==null?new Hero[]{Dungeon.hero}:party.heroes();
        for(Hero observer:observers){
            if(observer==null||party!=null&&(party.incapacitated(observer)
                    ||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(observer)))continue;
            boolean[] fov=party==null?Dungeon.level.heroFOV:observer.fieldOfView;
            if(observer.isAlive()&&fov!=null&&fov[pos]&&observer.hasTalent(Talent.NATURES_AID))
                Barkskin.conditionallyAppend(observer,2,1+2*observer.pointsInTalent(Talent.NATURES_AID));
        }
        if(party==null)wither();
        else wither(ch);
		activate( ch );
		Bestiary.setSeen(getClass());
		Bestiary.countEncounter(getClass());
	}
	
    protected final boolean hasPlantVisuals() {
        return CoopParty.active()==null || (com.watabou.noosa.Game.instance!=null
                && com.watabou.noosa.Game.scene() instanceof GameScene);
    }
	public abstract void activate( Char ch );

    /** A deliberate consumed body seed has an owner; a ground plant's
     * trigger is not proof of who created the environmental hazard. */
    protected void activateBodyForCoop(Hero owner){activate(owner);}

    /** Combatmaster's Entanglement attack awakens a native harmful plant
     * directly (there is no planted tile to trigger or wither). The holder,
     * rather than the floor's primary hero or the struck enemy, cast it. */
    public final void activateFromCombatMaster(Char target,Hero owner){
        CoopParty party=CoopParty.active();
        if(party==null||!party.contains(owner)||party.incapacitated(owner)
                ||!owner.subClass.is(HeroSubClass.COMBATMASTER)
                ||(target!=null&&(target.pos!=pos||!CoopParty.attackTarget(owner,target)
                    ||party.incapacitated(target)||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(target))))return;
        if(target!=null)party.noteFriendlyAction(owner,target);
        activateCombatForCoop(target,owner);
    }

    public final void activateFromNinjaThrow(Char target,Hero owner){
        CoopParty party=CoopParty.active();
        if(party==null||!party.contains(owner)||!Actor.isCurrentActor(owner)||party.incapacitated(owner)
                ||owner.heroClass!=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.NINJA
                ||owner.subClass!=HeroSubClass.NINJA_MASTER||target==null||target.pos!=pos
                ||!target.isAlive()||!CoopParty.attackTarget(owner,target)||party.incapacitated(target)
                ||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(target))return;
        boolean original=false;
        for(Class<? extends Plant> type:com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow.harmfulPlantPool())
            if(type==getClass()){original=true;break;}
        if(!original)return;
        party.noteFriendlyAction(owner,target);
        activateCombatForCoop(target,owner);
    }

    /** Only the actual Nature's Power bow proc invokes this. A slain enemy
     * passes null, preserving the original cell's Firebloom/Icecap effects.
     * Direct effects on other living entities obey the same native target
     * and friendly-fire rules as the committed shot. */
    public final void activateFromNaturesPower(Char target,Hero owner){
        CoopParty party=CoopParty.active();
        if(party==null||owner==null||!party.contains(owner)||!Actor.isCurrentActor(owner)
                ||owner.heroClass!=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.HUNTRESS
                ||!(owner.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.NaturesPower)
                ||owner.buff(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.NaturesPower.naturesPowerTracker.class)==null
                ||!Dungeon.level.insideMap(pos)
                ||target!=null&&(target.pos!=pos||!target.isAlive()||!CoopParty.attackTarget(owner,target)
                    ||party.incapacitated(target)||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(target)))return;
        boolean original=false;
        for(Class<? extends Plant> type:com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow.harmfulPlantPool())
            if(type==getClass()){original=true;break;}
        if(!original)return;
        if(target!=null)party.noteFriendlyAction(owner,target);
        activateCombatForCoop(target,owner);
    }

    /** Overgrowth retains its full default seed pool, applied to the
     * physical clone. Area effects use the actual equipment owner for
     * provenance/FF; no planted tile, trigger, or seed item is created. */
    public final void activateFromShadowOvergrowth(
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly clone,Hero owner){
        CoopParty party=CoopParty.active();
        if(party==null||owner==null||!party.contains(owner)||clone==null||!clone.isAlive()
                ||clone.pos!=pos||com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.coopClone(owner)!=clone)
            throw new IllegalStateException("Invalid copied native Overgrowth target");
        Class<?> type=getClass();
        // Exactly the eleven positive-weight native default seeds.
        if(type!=Sungrass.class&&type!=Fadeleaf.class&&type!=Icecap.class&&type!=Firebloom.class
                &&type!=Sorrowmoss.class&&type!=Swiftthistle.class&&type!=Blindweed.class&&type!=Stormvine.class
                &&type!=Earthroot.class&&type!=Mageroyal.class&&type!=Starflower.class)
            throw new IllegalStateException("Unreviewed native Overgrowth seed: "+type.getSimpleName());
        activateCombatForCoop(clone,owner);
    }

    /** The native cursed armor activates a default plant directly on its
     * actual wearer, not on a planted tile. Harmful area effects are sourced
     * to that wearer and obey the room's usual live friendly-fire consent. */
    public final void activateFromWearerOvergrowth(Hero wearer) {
        CoopParty party = CoopParty.active();
        if (party == null || wearer == null || !party.contains(wearer)
                || !wearer.isAlive() || party.incapacitated(wearer) || wearer.pos != pos
                || com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(wearer)) {
            return;
        }
        activateCombatForCoop(wearer, wearer);
    }

    protected void activateCombatForCoop(Char target,Hero owner){activate(target);}

	
	public void wither() { wither(null); }

    public void wither(Char source) {
		Dungeon.level.uproot( pos );

		if (com.watabou.noosa.Game.instance!=null&&com.watabou.noosa.Game.scene() instanceof GameScene&&Dungeon.level.heroFOV[pos]) {
			CellEmitter.get( pos ).burst( LeafParticle.GENERAL, 6 );
		}

		float seedChance = 0f;
		for (Char c : Actor.chars()){
			if (c instanceof WandOfRegrowth.Lotus){
				WandOfRegrowth.Lotus l = (WandOfRegrowth.Lotus) c;
				if (l.inRange(pos)){
					seedChance = Math.max(seedChance, l.seedPreservation());
				}
			}
		}
		CoopParty party=CoopParty.active();
        Hero talentOwner=party==null?Dungeon.hero:party.contains(source)?(Hero)source:null;
        if(talentOwner!=null&&talentOwner.pointsInTalent(Talent.SEED_RECYCLING)>Random.Int(5)){
			if (seedClass != null && seedClass != Rotberry.Seed.class) {
				Heap heap=Dungeon.level.drop(Reflection.newInstance(seedClass),pos);
                if(heap.sprite!=null)heap.sprite.drop();
			}
		}

		if (Random.Float() < seedChance){
			if (seedClass != null && seedClass != Rotberry.Seed.class) {
				Heap heap=Dungeon.level.drop(Reflection.newInstance(seedClass),pos);
                if(heap.sprite!=null)heap.sprite.drop();
			}
		}
		
	}
	
	private static final String POS	= "pos";
	private static final String GENERATION_SEED = "generation_seed";

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		pos = bundle.getInt( POS );
		generationSeed = bundle.contains(GENERATION_SEED) ? (Item) bundle.get(GENERATION_SEED) : null;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		bundle.put( POS, pos );
		if (generationSeed != null) bundle.put(GENERATION_SEED, generationSeed);
	}

	public String name(){
		return Messages.get(this, "name");
	}

	public String desc() {
		String desc = Messages.get(this, "desc");
		if (Dungeon.hero != null && Dungeon.hero.subClass.is(HeroSubClass.WARDEN)){
			desc += "\n\n" + Messages.get(this, "warden_desc");
		}
		return desc;
	}
	
	public static class Seed extends Item {

		public static final String AC_PLANT	= "PLANT";
		//史莱姆
		public static final String AC_PLANT_IN_BODY	= "PLANT_IN_BODY";
		public static final String AC_EAT	= "eat";
		
		private static final float TIME_TO_PLANT = 1f;
		private static final float TIME_TO_PLANT_IN_BODY = 1f;
		
		{
			stackable = true;
			defaultAction = AC_THROW;
		}
		
		protected Class<? extends Plant> plantClass;
		
		@Override
		public ArrayList<String> actions( Hero hero ) {
			ArrayList<String> actions = super.actions( hero );
			actions.add( AC_PLANT );
			//史莱姆
			if(hero.heroClass == HeroClass.SLIMEGIRL){
				actions.add( AC_PLANT_IN_BODY );
			}
			if(hero.heroClass !=HeroClass.SLIMEGIRL && hero.hasTalent(Talent.SLIME_GREENHOUSE)){
				actions.add( AC_EAT );
			}
			return actions;
		}
		
		@Override
		protected void onThrow( int cell ) {
            plantOnGround(cell,Dungeon.hero);
        }
        private void plantOnGround(int cell,Hero owner){
			if (Dungeon.level.map[cell] == Terrain.ALCHEMY
					|| Dungeon.level.pit[cell]
					|| Dungeon.level.traps.get(cell) != null
					|| Dungeon.isChallenged(Challenges.NO_HERBALISM)) {
				super.onThrow( cell );
			} else {
				Catalog.countUse(getClass());
				Dungeon.level.plant( this, cell );
				if (owner!=null&&owner.subClass.is(HeroSubClass.WARDEN)) {
					for (int i : PathFinder.NEIGHBOURS8) {
						int c = Dungeon.level.map[cell + i];
						if ( c == Terrain.EMPTY || c == Terrain.EMPTY_DECO
								|| c == Terrain.EMBERS || c == Terrain.GRASS){
							Level.set(cell + i, Terrain.FURROWED_GRASS);
							GameScene.updateMap(cell + i);
							if(CoopParty.active()==null)CellEmitter.get( cell + i ).burst( LeafParticle.LEVEL_SPECIFIC, 4 );
						}
					}
				}
			}
		}
		
		@Override
		public void execute( Hero hero, String action ) {

			super.execute (hero, action );

			if (action.equals( AC_PLANT )) {

				hero.busy();
				((Seed)detach( hero.belongings.backpack )).onThrow( hero.pos );
				hero.spend( TIME_TO_PLANT );

				hero.sprite.operate( hero.pos );
				
            }else if(action.equals(AC_PLANT_IN_BODY)){
                consumeBodySeed(hero,true);
            }else if(action.equals(AC_EAT)){
                consumeBodySeed(hero,false);
            }
        }

        /** Native time debt, including genuine zero-turn greenhouse planting. */
        private static float bodyTime(Hero owner,boolean body){
            boolean challenged=Dungeon.isChallenged(Challenges.NO_HERBALISM);
            int greenhouse=owner.pointsInTalent(Talent.SLIME_GREENHOUSE);
            if(body)return greenhouse==0?(challenged?20f:TIME_TO_PLANT_IN_BODY):(challenged?15f:0f);
            return challenged&&greenhouse==2?20f:TIME_TO_PLANT_IN_BODY;
        }

        private void consumeBodySeed(Hero owner,boolean body){
            CoopParty party=CoopParty.active();
            if(body)owner.busy();
            Seed unit=(Seed)detach(owner.belongings.backpack);
            if(unit==null)throw new IllegalStateException("Missing seed");
            if(!body)Buff.affect(owner,Hunger.class).satisfy(30);
            float debt=bodyTime(owner,body);
            if(debt>0)owner.spend(debt);
            else if(party!=null)owner.commitCoopInstantAction();
            if(body&&owner.pointsInTalent(Talent.SLIME_GREENHOUSE)==2)Buff.affect(owner,Hunger.class).satisfy(30);
            if(!body)owner.busy();
            if(body||owner.pointsInTalent(Talent.SLIME_GREENHOUSE)==2){
                // This is a living seed's actual native activation, not a
                // planted map object or a simulated healing replacement.
                Plant plant=(party==null?this:unit).couch(owner.pos,null);
                if(party==null)plant.activate(owner);
                else plant.activateBodyForCoop(owner);
            }
            if(owner.sprite!=null)owner.sprite.operate(owner.pos);
            if(!body){
                if(owner.sprite!=null)SpellSprite.show(owner,SpellSprite.FOOD);
                Sample.INSTANCE.play(Assets.Sounds.EAT);
            }
            if(party!=null)owner.next();
        }
        /** Reviewed native chasm-arrival ground plants. More dangerous
         * nested unreviewed area/freeze/teleport outcomes stay queued. */
        public final boolean coopChasmPlantAllowed(){
            Class<?> type=getClass();
            return type==Sungrass.Seed.class||type==Earthroot.Seed.class||type==Starflower.Seed.class
                    ||type==Mageroyal.Seed.class||type==Swiftthistle.Seed.class
                    ||type==Blindweed.Seed.class||type==Stormvine.Seed.class||type==Sorrowmoss.Seed.class
                    ||type==Firebloom.Seed.class||type==Rotberry.Seed.class||type==BlandfruitBush.Seed.class
                    ||type==Fadeleaf.Seed.class;
        }
        public boolean ordinaryCoopSeed(){
            return plantClass==Sungrass.class||plantClass==Earthroot.class||plantClass==Starflower.class
                    ||plantClass==Mageroyal.class||plantClass==Swiftthistle.class||plantClass==Fadeleaf.class
                    ||plantClass==Blindweed.class||plantClass==Stormvine.class||plantClass==Sorrowmoss.class
                    ||plantClass==Firebloom.class||plantClass==Icecap.class||plantClass==Rotberry.class;
        }
        public boolean personalBodyPlantSupported(){
            return ordinaryCoopSeed();
        }
        public boolean canPlantOnGroundForCoop(Hero owner){
            Level f=Dungeon.level;
            return ordinaryCoopSeed()&&f!=null&&f.insideMap(owner.pos)&&f.passable[owner.pos]&&!f.pit[owner.pos]
                    &&f.traps.get(owner.pos)==null&&f.map[owner.pos]!=Terrain.ALCHEMY;
        }
        public boolean plantForCoop(Hero owner,com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind action){
            CoopParty party=CoopParty.active();
            if(party==null||!party.contains(owner)||party.incapacitated(owner)||!Actor.isCurrentActor(owner)
                    ||party.ownerOf(this)!=owner||!owner.belongings.backpack.contains(this)||quantity()<=0)return false;
            switch(action){
                case SEED_BODY:
                    if(owner.heroClass!=HeroClass.SLIMEGIRL||!personalBodyPlantSupported())return false;
                    consumeBodySeed(owner,true);return true;
                case SEED_EAT:
                    if(owner.heroClass==HeroClass.SLIMEGIRL||!owner.hasTalent(Talent.SLIME_GREENHOUSE)||!ordinaryCoopSeed()
                            ||owner.pointsInTalent(Talent.SLIME_GREENHOUSE)==2&&!personalBodyPlantSupported())return false;
                    consumeBodySeed(owner,false);return true;
                case SEED_PLANT:
                    if(!canPlantOnGroundForCoop(owner))return false;
                    owner.busy();
                    Seed unit=(Seed)detach(owner.belongings.backpack);
                    if(unit==null)throw new IllegalStateException("Missing planted seed");
                    Hero previous=curUser;Item previousItem=curItem;
                    try{curUser=owner;curItem=unit;unit.plantOnGround(owner.pos,owner);}
                    finally{curUser=previous;curItem=previousItem;}
                    owner.spend(TIME_TO_PLANT);owner.next();return true;
                default:return false;
            }
        }

		public Plant couch( int pos, Level level ) {
			if (level != null && level.heroFOV != null && level.heroFOV[pos]) {
				Sample.INSTANCE.play(Assets.Sounds.PLANT);
			}
			Plant plant = Reflection.newInstance(plantClass);
			plant.pos = pos;
			if (!generationSources().isEmpty()) {
				// Reuse Item's source codec without copying gameplay state or quickslot assignments.
				Bundle stored = new Bundle();
				super.storeInBundle(stored);
				Bundle sources = new Bundle();
				sources.put("quantity", stored.getInt("quantity"));
				sources.put("generation_sources", stored.getStringArray("generation_sources"));
				sources.put("generation_source_first", stored.getIntArray("generation_source_first"));
				sources.put("generation_source_quantity", stored.getIntArray("generation_source_quantity"));
				plant.generationSeed = Reflection.newInstance(getClass());
				plant.generationSeed.restoreFromBundle(sources);
			}
			return plant;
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

		@Override
		public int energyVal() {
			return 2 * quantity;
		}

		@Override
		public String desc() {
			String desc = Messages.get(plantClass, "desc");
			if (Dungeon.hero != null && Dungeon.hero.subClass.is(HeroSubClass.WARDEN)){
				desc += "\n\n" + Messages.get(plantClass, "warden_desc");
			}
			return desc;
		}

		@Override
		public String info() {
			return Messages.get( Seed.class, "info", super.info() );
		}
		
		public static class PlaceHolder extends Seed {
			
			{
				image = ItemSpriteSheet.SEED_HOLDER;
			}
			
			@Override
			public boolean isSimilar(Item item) {
				return item instanceof Plant.Seed;
			}
			
			@Override
			public String info() {
				return "";
			}
		}
	}
}
