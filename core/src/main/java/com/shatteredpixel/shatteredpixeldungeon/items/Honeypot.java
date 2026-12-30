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

package com.shatteredpixel.shatteredpixeldungeon.items;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bee;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Piranha;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.tweeners.AlphaTweener;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class Honeypot extends Item {
	
	public static final String AC_SHATTER	= "SHATTER";
	
	{
		image = ItemSpriteSheet.HONEYPOT;

		defaultAction = AC_THROW;
		usesTargeting = true;

		stackable = true;
	}
	
	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_SHATTER );
		return actions;
	}
	
	@Override
	public void execute( final Hero hero, String action ) {

		super.execute( hero, action );

		if (action.equals( AC_SHATTER )) {
			
			hero.sprite.zap( hero.pos );
			
			detach( hero.belongings.backpack );
			Catalog.countUse(getClass());

			Item item = shatter( hero, hero.pos );
			if (!item.collect()){
				Dungeon.level.drop(item, hero.pos);
				if (item instanceof ShatteredPot){
					((ShatteredPot) item).dropPot(hero, hero.pos);
				}
			}

			hero.next();

		}
	}
	
	@Override
	protected void onThrow( int cell ) {
		if (Dungeon.level.pit[cell]) {
			super.onThrow( cell );
		} else {
			Catalog.countUse(getClass());
			Dungeon.level.drop(shatter( null, cell ), cell);
		}
	}
	
	public Item shatter( Char owner, int pos ) {
        Hero source=CoopParty.active()==null?hero:owner instanceof Hero?(Hero)owner:null;
        return shatterForHero(owner,pos,source);
    }

    /** Source hero owns the native talent; pot holder may instead be a thief. */
    public Item shatterForHero(Char owner,int pos,Hero source){
        CoopParty party=CoopParty.active();
        Hero talentHero=party==null?hero:source;
		if (Dungeon.level.heroFOV[pos]) {
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
			if(party==null)Splash.at( pos, 0xffd500, 5 );
		}
		
		int newPos = pos;
		if (Actor.findChar( pos ) != null) {
			ArrayList<Integer> candidates = new ArrayList<>();
			
			for (int n : PathFinder.NEIGHBOURS4) {
				int c = pos + n;
				if (!Dungeon.level.solid[c] && Actor.findChar(c)==null
                            &&(party==null||safeCoopPotCell(c))) {
					candidates.add( c );
				}
			}
	
			newPos = candidates.size() > 0 ? Random.element( candidates ) : -1;
		}
		
		if (newPos != -1) {
			if(talentHero!=null&&talentHero.hasTalent(Talent.HONEY_FISH)){
				if(talentHero.pointsInTalent(Talent.HONEY_FISH)==2){
					if(party==null)new AquaBrew().shatter(newPos);
                    else new AquaBrew().shatterForCoop(talentHero,newPos);
				}
				Dungeon.level.setCellToWater(true, newPos);
				Mob piranha = Piranha.random();
				Buff.affect(piranha,Amok.class,50);
				piranha.pos=newPos;
				if(party==null)GameScene.add(piranha);
                else {Dungeon.level.mobs.add(piranha);Actor.addDelayed(piranha,1f);}
			}else {
				Bee bee = new Bee();
				bee.spawn(Dungeon.scalingDepth());
				bee.setPotInfo(pos, owner);
				bee.HP = bee.HT;
				bee.pos = newPos;

                if(party==null){
                    GameScene.add(bee);
                    if(newPos!=pos)Actor.add(new Pushing(bee,pos,newPos));
                    bee.sprite.alpha(0);
                    bee.sprite.parent.add(new AlphaTweener(bee.sprite,1,0.15f));
                }else{
                    Dungeon.level.mobs.add(bee);Actor.addDelayed(bee,1f);
                }
			}
			Sample.INSTANCE.play( Assets.Sounds.BEE );
			return new ShatteredPot();
		} else {
			return this;
		}
	}
	
    /** Original natural chasm arrival has no player caster or holder. Keep
     * one native shatter per physical stack, including the intact fallback.
     * A redirected chest drop must update only the Bee this callback created,
     * not some other wild Bee anchored at the initial arrival cell. */
    public final void shatterForCoopChasmArrival(int cell){
        CoopParty party=CoopParty.active();
        com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=Dungeon.level;
        if(party==null||floor==null||!floor.insideMap(cell)||quantity()<=0||getClass()!=Honeypot.class)
            throw new IllegalStateException("Invalid native chasm honeypot");
        java.util.HashSet<Mob> previous=new java.util.HashSet<>(floor.mobs);
        Item result=shatterForHero(null,cell,null);
        Bee spawned=null;
        for(Mob mob:floor.mobs)if(!previous.contains(mob)){
            if(!(mob instanceof Bee)||spawned!=null)
                throw new IllegalStateException("Unexpected natural honeypot spawn");
            spawned=(Bee)mob;
        }
        if(result==this){
            if(spawned!=null)throw new IllegalStateException("Intact natural pot spawned Bee");
            floor.drop(result,cell);
            return;
        }
        if(result==null||result.getClass()!=ShatteredPot.class||spawned==null)
            throw new IllegalStateException("Incomplete natural honeypot outcome");
        java.util.List<Item.GenerationSource> origins=generationSources();
        if(quantity()==1&&origins.size()==1)result.inheritSingleGenerationSource(origins.get(0));
        Heap actual=floor.drop(result,cell);
        if(floor.heaps.get(actual.pos)==actual)
            spawned.setPotInfo(actual.pos,null);
        else
            spawned.setPotInfo(-1,null); // pot fell again or was blocked; no floor anchor
    }

    private static boolean safeCoopPotCell(int cell){
        com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=Dungeon.level;
        if(!floor.insideMap(cell))return false;
        Heap heap=floor.heaps.get(cell);
        return floor.passable[cell]&&!floor.pit[cell]
                &&floor.traps.get(cell)==null&&floor.plants.get(cell)==null
                &&(heap==null||heap.type==Heap.Type.HEAP);
    }

    public static boolean coopPotOwned(Hero owner,Item item){
        CoopParty party=CoopParty.active();
        return party!=null&&party.contains(owner)&&owner.isAlive()&&!party.incapacitated(owner)
                &&!owner.belongings.lostInventory()&&item!=null&&item.quantity()>0&&item.whaleOwner()==0
                &&!item.isExtractionRaidLoot()&&owner.belongings.backpack.contains(item)
                &&!com.shatteredpixel.shatteredpixeldungeon.Challenges.isItemBlocked(item)
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(owner);
    }
    public static boolean canShatterForCoop(Hero owner,Item item,int cell){
        if(!coopPotOwned(owner,item)||item.getClass()!=Honeypot.class||!safeCoopPotCell(cell))return false;
        if(Actor.findChar(cell)==null)return true;
        for(int n:PathFinder.NEIGHBOURS4)if(safeCoopPotCell(cell+n)&&Actor.findChar(cell+n)==null)return true;
        return false;
    }
    public static boolean canThrowForCoop(Hero owner,Item item,int cell){
        if(!coopPotOwned(owner,item)||(item.getClass()!=Honeypot.class&&item.getClass()!=ShatteredPot.class)
                ||!safeCoopPotCell(cell)||owner.fieldOfView==null||!owner.fieldOfView[cell]
                ||item.throwPos(owner,cell)!=cell)return false;
        Char target=Actor.findChar(cell);
        CoopParty party=CoopParty.active();
        if(target!=null&&(target==owner||!target.isAlive()||target.invisible!=0
                ||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(target)
                ||!CoopParty.attackTarget(owner,target)))return false;
        return item.getClass()==ShatteredPot.class||canShatterForCoop(owner,item,cell);
    }
    private static Item shatterUnit(Hero owner,Honeypot unit,Char holder,int pos){
        Catalog.countUse(unit.getClass());
        java.util.List<Item.GenerationSource> origins=unit.generationSources();
        Item result=unit.shatterForHero(holder,pos,owner);
        if(result.getClass()!=ShatteredPot.class)throw new IllegalStateException("Verified native honeypot failed to shatter");
        if(origins.size()==1)result.inheritSingleGenerationSource(origins.get(0));
        return result;
    }
    private static java.util.LinkedHashMap<Char,Integer> traceOrigins(){
        java.util.LinkedHashMap<Char,Integer> origins=new java.util.LinkedHashMap<>();
        for(Char ch:Actor.chars())if(ch.isAlive())origins.put(ch,ch.pos);
        return origins;
    }
    private static void trace(Hero owner,int[] edges,java.util.LinkedHashMap<Char,Integer> origins){
        int[] pushes=new int[origins.size()*3];int n=0;
        for(java.util.Map.Entry<Char,Integer> e:origins.entrySet())if(e.getKey().pos!=e.getValue()
                &&Dungeon.level.insideMap(e.getKey().pos)){
            pushes[n++]=e.getKey().id();pushes[n++]=e.getValue();pushes[n++]=e.getKey().pos;
        }
        CoopParty.active().recordWandTrace(owner,edges,0xFFE6B943,java.util.Arrays.copyOf(pushes,n));
    }
    public static boolean shatterInHandForCoop(Hero owner,Item item){
        if(!Actor.isCurrentActor(owner)||!canShatterForCoop(owner,item,owner.pos))return false;
        java.util.LinkedHashMap<Char,Integer> origins=traceOrigins();
        Item unit=item.detach(owner.belongings.backpack);
        if(!(unit instanceof Honeypot))throw new IllegalStateException("Missing native honeypot");
        Item result=shatterUnit(owner,(Honeypot)unit,owner,owner.pos);
        if(!result.collect(owner.belongings.backpack)){
            ((ShatteredPot)result).dropPot(owner,owner.pos);
            Dungeon.level.drop(result,owner.pos);
        }
        trace(owner,new int[0],origins);
        // The native in-hand shatter calls next() without spending time.
        owner.commitCoopInstantAction();owner.next();return true;
    }
    public static boolean throwPotForCoop(Hero owner,Item item,int cell){
        if(!Actor.isCurrentActor(owner)||!canThrowForCoop(owner,item,cell))return false;
        Hero previousUser=curUser;Item previousItem=curItem;
        try{
            curUser=owner;curItem=item;
            Char target=Actor.findChar(cell);owner.beginRangedAction();item.throwSound();
            float delay=item.castDelay(owner,cell);
            com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica line=
                new com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica(owner.pos,cell,
                    com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica.WONT_STOP);
            int dist=Math.min(256,line.path.indexOf(cell));int[] edges=new int[Math.max(0,dist)*2];
            for(int i=0;i<dist;i++){edges[2*i]=line.path.get(i);edges[2*i+1]=line.path.get(i+1);}
            java.util.LinkedHashMap<Char,Integer> origins=traceOrigins();
            Item unit=item.detach(owner.belongings.backpack);
            if(unit==null)throw new IllegalStateException("Missing native pot");
            curItem=unit;
            if(target==null)owner.spend(delay);
            if(unit instanceof Honeypot){
                Dungeon.level.drop(shatterUnit(owner,(Honeypot)unit,null,cell),cell);
            }else{
                unit.onThrow(cell);
            }
            if(target!=null){
                if(Actor.isHostile(owner,target)&&target.isAlive()&&owner.hasTalent(Talent.IMPROVISED_PROJECTILES)
                        &&owner.buff(Talent.ImprovisedProjectileCooldown.class)==null){
                    Buff.affect(target,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness.class,
                            1f+owner.pointsInTalent(Talent.IMPROVISED_PROJECTILES));
                    Buff.affect(owner,Talent.ImprovisedProjectileCooldown.class,20f);
                }
                if(owner.buff(Talent.LethalMomentumTracker.class)!=null){
                    owner.buff(Talent.LethalMomentumTracker.class).detach();delay=0f;
                }
                owner.spend(delay);
            }
            trace(owner,edges,origins);owner.next();return true;
        }finally{curUser=previousUser;curItem=previousItem;}
    }
    public static boolean canEatPotForCoop(Hero owner,Item item){
        return owner!=null&&owner.heroClass==HeroClass.SLIMEGIRL&&coopPotOwned(owner,item)&&item.getClass()==ShatteredPot.class;
    }
    public static boolean eatPotForCoop(Hero owner,Item item){
        if(!Actor.isCurrentActor(owner)||!canEatPotForCoop(owner,item))return false;
        Item unit=item.detach(owner.belongings.backpack);
        if(unit==null)throw new IllegalStateException("Missing native broken pot");
        Buff.detach(owner,Poison.class);Catalog.countUse(unit.getClass());
        Talent.onFoodEaten(owner,60,unit);GLog.i(Messages.get(unit,"eat"));
        Talent.onFoodEaten(owner,60,unit);Statistics.foodEaten++;
        Sample.INSTANCE.play(Assets.Sounds.EAT);Badges.validateFoodEaten();
        owner.spendAndNext(1f);return true;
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
        return value(quantity);
    }

    public static int value(int quantity) {
		return 30 * quantity;
	}

	//The bee's broken 'home', all this item does is let its bee know where it is, and who owns it (if anyone).
	public static class ShatteredPot extends Item {

		{
			image = ItemSpriteSheet.SHATTPOT;
			stackable = true;
		}
		public static final String AC_EAT	= "EAT";
		@Override
		public ArrayList<String> actions( Hero hero ) {
			ArrayList<String> actions = super.actions( hero );
			if(hero.heroClass== HeroClass.SLIMEGIRL){
				actions.add( AC_EAT );
			}

			return actions;
		}
		@Override
		public void execute( final Hero hero, String action ) {

			super.execute( hero, action );

			if (action.equals( AC_EAT )) {
				if(hero.buff(Poison.class)!=null){
					hero.buff(Poison.class).detach();
				}
				detach( hero.belongings.backpack );
				Catalog.countUse(getClass());
				Talent.onFoodEaten(hero,60,this);
				GLog.i( Messages.get(this, "eat") );
				hero.sprite.operate( hero.pos );
				hero.busy();
				SpellSprite.show( hero, SpellSprite.FOOD );
				hero.spend( 1f );
				Talent.onFoodEaten(hero, 60, this);
				Statistics.foodEaten++;
                Sample.INSTANCE.play( Assets.Sounds.EAT );
				Badges.validateFoodEaten();

			}
		}

		@Override
		public boolean doPickUp(Hero hero, int pos) {
			ArrayList<Bee> matched=findBees(pos);
            if ( super.doPickUp(hero, pos) ){
                for(Bee bee:matched)updateBee(bee,-1,hero);
				return true;
			} else {
				return false;
			}
		}

		@Override
		public void doDrop(Hero hero) {
			ArrayList<Bee> matched=findBees(hero);
            super.doDrop(hero);
            for(Bee bee:matched)updateBee(bee,hero.pos,null);
		}

		@Override
		protected void onThrow(int cell) {
			ArrayList<Bee> matched=findBees(curUser);
            super.onThrow(cell);
            for(Bee bee:matched)updateBee(bee,cell,null);
		}

		public void pickupPot(Char holder){
			for (Bee bee : findBees(holder.pos)){
				updateBee(bee, -1, holder);
			}
		}
		
		public void dropPot( Char holder, int dropPos ){
			for (Bee bee : findBees(holder)){
				updateBee(bee, dropPos, null);
			}
		}

		public void movePot( int oldpos, int movePos){
			for (Bee bee : findBees(oldpos)){
				updateBee(bee, movePos, null);
			}
		}

		public void destroyPot( int potPos ){
			for (Bee bee : findBees(potPos)){
				updateBee(bee, -1, null);
			}
		}

		private void updateBee( Bee bee, int cell, Char holder ){
			if (bee != null && bee.alignment == Char.Alignment.ENEMY)
				bee.setPotInfo( cell, holder );
		}
		
		//returns up to quantity bees which match the current pot Pos
		private ArrayList<Bee> findBees( int potPos ){
			ArrayList<Bee> bees = new ArrayList<>();
            if(quantity<=0||potPos<0)return bees;
			for (Char c : Actor.chars()){
				if (c instanceof Bee && ((Bee) c).potPos() == potPos){
					bees.add((Bee) c);
					if (bees.size() >= quantity) {
						break;
					}
				}
			}
			
			return bees;
		}
		
		//returns up to quantity bees which match the current pot holder
		private ArrayList<Bee> findBees( Char potHolder ){
			ArrayList<Bee> bees = new ArrayList<>();
            if(quantity<=0||potHolder==null)return bees;
			for (Char c : Actor.chars()){
				if (c instanceof Bee && ((Bee) c).potHolderID() == potHolder.id()){
					bees.add((Bee) c);
					if (bees.size() >= quantity) {
						break;
					}
				}
			}
			
			return bees;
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
			return 5 * quantity;
		}
	}
}
