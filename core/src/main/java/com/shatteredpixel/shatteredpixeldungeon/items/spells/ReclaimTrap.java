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

package com.shatteredpixel.shatteredpixeldungeon.items.spells;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.MetalShard;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public class ReclaimTrap extends TargetedSpell {

	{
		image = ItemSpriteSheet.RECLAIM_TRAP;

		talentChance = 1/(float)Recipe.OUT_QUANTITY;
	}

	//This class has a variety of code for compat with pre-v3.0.0 saves
	//Stored traps used to be a property of the item itself, but in 3.0.0 this was changed to be
	//a buff attached to the hero, which is much more resistant to exploits

	private Class<?extends Trap> storedTrap = null;

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		//prevents exploits, pre-v3.0.0
		if (storedTrap != null){
			actions.remove(AC_DROP);
			actions.remove(AC_THROW);
		}
		return actions;
	}


    /** Scoped native owner authority. Only explicitly audited trap activation
     * implementations may be reclaimed in a networked run. */
    private Class<? extends Trap> storedFor(Hero owner){
        ReclaimedTrap personal=owner==null?null:owner.buff(ReclaimedTrap.class);
        return storedTrap!=null?storedTrap:personal==null?null:personal.trap;
    }

    public Class<? extends Trap> coopStoredFor(Hero owner){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        return party!=null&&owner!=null&&party.ownerOf(this)==owner?storedFor(owner):null;
    }

    public boolean coopTransferable(){return storedTrap==null;}

    public String coopStoredName(Hero owner){
        Class<? extends Trap> stored=coopStoredFor(owner);
        if(stored==null)return "";
        String name=Messages.get(stored,"name");
        if(name==null||name.isEmpty()||name.equals(Messages.NO_TEXT_FOUND))name=stored.getSimpleName();
        return name.length()>96?name.substring(0,96):name;
    }

    /** Only the audited original first Tengu encounter admits its own
     * exact dart. Stage is public; individual hidden cells never affect
     * this capability. All other boss/locked-floor Reclaim rules stay shut. */
    private static boolean coopTenguStage(){
        return Dungeon.branch==0&&Dungeon.depth==10&&Dungeon.bossLevel()
                &&Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel
                &&Dungeon.level.locked
                &&((com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel)Dungeon.level).state()
                  ==com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel.State.FIGHT_START;
    }
    private static boolean coopFloorAdmits(Class<? extends Trap> stored){
        return Dungeon.branch==0&&!Dungeon.bossLevel()&&!Dungeon.level.locked
                ||coopTenguStage()&&(stored==null||stored==com.shatteredpixel.shatteredpixeldungeon.levels.traps.TenguDartTrap.class);
    }

    /** Private readiness is independent of unknown map contents. A target
     * is revalidated on the authoritative actor boundary. */
    public boolean coopCanBegin(Hero owner){
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        return party!=null&&owner!=null&&party.mayGroundThrow(owner)&&party.ownerOf(this)==owner
                &&owner.belongings.backpack.contains(this)&&(!owner.belongings.lostInventory()||keptThroughLostInventory(owner))
                &&quantity>0&&whaleOwner()==0&&!isExtractionRaidLoot()
                &&owner.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune.class)==null
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(owner)
                &&coopFloorAdmits(storedFor(owner))
                &&(storedFor(owner)==null||Trap.coopReclaimTypeSupported(storedFor(owner)));
    }

    public boolean coopCanCast(Hero owner,int target){
        if(!coopCanBegin(owner)||!Dungeon.level.insideMap(target)||owner.fieldOfView==null||!owner.fieldOfView[target]
                ||new Ballistica(owner.pos,target,collisionProperties).collisionPos!=target)return false;
        Class<? extends Trap> stored=storedFor(owner);
        if(stored==null){
            Trap t=Dungeon.level.traps.get(target);
            return t!=null&&t.active&&t.visible&&Trap.coopReclaimTypeSupported(t.getClass())
                    &&(!coopTenguStage()||t.getClass()==com.shatteredpixel.shatteredpixeldungeon.levels.traps.TenguDartTrap.class);
        }
        return Trap.coopReclaimTypeSupported(stored)&&!Dungeon.level.solid[target]&&!Dungeon.level.pit[target]
                &&Dungeon.level.getTransition(target)==null&&Trap.coopReclaimLandingAllowed(stored,owner,target);
    }

    public boolean coopCast(Hero owner,int target){
        if(!com.shatteredpixel.shatteredpixeldungeon.actors.Actor.isCurrentActor(owner)
                ||owner.sprite!=null||!coopCanCast(owner,target))return false;
        Class<? extends Trap> stored=storedFor(owner);
        // Native targeted spell follows the same Ballistica path as solo.
        // The journal clips every edge to each recipient's own vision.
        Ballistica bolt=new Ballistica(owner.pos,target,collisionProperties);
        int count=Math.min(Math.min(bolt.dist,bolt.path.size()-1),256);
        int[] edges=new int[count*2];
        for(int n=0;n<count;n++){edges[2*n]=bolt.path.get(n);edges[2*n+1]=bolt.path.get(n+1);}
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active().recordWandTrace(owner,edges,0xFFD4E9FF);
        if(stored==null){
            Trap t=Dungeon.level.traps.get(target);
            // Original increments the stack before common detach and pays
            // both its storage and common completion time debts.
            quantity++;
            t.disarm();
            ScrollOfRecharging.charge(owner);
            Buff.affect(owner,ReclaimedTrap.class).trap=t.getClass();
            Bestiary.setSeen(t.getClass());
            Invisibility.dispel(owner);
            owner.spendAndNext(timeToCast());
        }else{
            if(storedTrap!=null){storedTrap=null;}
            else owner.buff(ReclaimedTrap.class).detach();
            if(Random.Int(2+owner.pointsInTalent(Talent.TRAP_MASTER))!=0&&owner.pointsInTalent(Talent.TRAP_MASTER)>0)quantity++;
            Trap t=Reflection.newInstance(stored);
            t.pos=target;t.reclaimed=true;
            Bestiary.countEncounter(t.getClass());
            if(!t.activateReclaimedForCoop(owner))throw new IllegalStateException("validated native trap activation changed");
        }
        detach(owner.belongings.backpack);
        Invisibility.dispel(owner);
        updateQuickslot();
        owner.spendAndNext(timeToCast());
        Catalog.countUse(getClass());
        if(Random.Float()<talentChance)Talent.onScrollUsed(owner,owner.pos,talentFactor,getClass());
        return true;
    }

	@Override
	protected void affectTarget(Ballistica bolt, Hero hero) {
		Class<?extends Trap> storedTrap = null;
		//pre-v3.0.0
		if (this.storedTrap != null){
			storedTrap = this.storedTrap;
			this.storedTrap = null;
		} else {
			if (hero.buff(ReclaimedTrap.class) != null){
				storedTrap = hero.buff(ReclaimedTrap.class).trap;
				hero.buff(ReclaimedTrap.class).detach();
			}
		}
		if (storedTrap == null) {
			quantity++; //storing a trap doesn't consume the spell
			Trap t = Dungeon.level.traps.get(bolt.collisionPos);
			if (t != null && t.active && t.visible) {
				t.disarm(); //even disarms traps that normally wouldn't be

				Sample.INSTANCE.play(Assets.Sounds.LIGHTNING);
				ScrollOfRecharging.charge(hero);
				Buff.affect(hero, ReclaimedTrap.class).trap = t.getClass();
				Bestiary.setSeen(t.getClass());

			} else {
				GLog.w(Messages.get(this, "no_trap"));
			}

			//spell is not consumed, so doesn't count as a full use
			Invisibility.dispel();
			curUser.spendAndNext( timeToCast() );
            onSpellused();

		} else {
			if (Random.Int(2+hero.pointsInTalent(Talent.TRAP_MASTER))!=0 && hero.pointsInTalent(Talent.TRAP_MASTER)>0){
				quantity++;
			}

			Trap t = Reflection.newInstance(storedTrap);

			t.pos = bolt.collisionPos;
			t.reclaimed = true;
			Bestiary.countEncounter(t.getClass());
			t.activate();

			onSpellused();

		}
	}

	@Override
	public String desc() {
		String desc = super.desc();
		if (storedTrap != null){
			desc += "\n\n" + Messages.get(this, "desc_trap", Messages.get(storedTrap, "name"));
		} else if (Dungeon.hero != null && Dungeon.hero.belongings.contains(this) && Dungeon.hero.buff(ReclaimedTrap.class) != null){
			desc += "\n\n" + Messages.get(this, "desc_trap", Messages.get(Dungeon.hero.buff(ReclaimedTrap.class).trap, "name"));
		}
		return desc;
	}

	private static final ItemSprite.Glowing[] COLORS = new ItemSprite.Glowing[]{
			new ItemSprite.Glowing( 0xFF0000 ),
			new ItemSprite.Glowing( 0xFF8000 ),
			new ItemSprite.Glowing( 0xFFFF00 ),
			new ItemSprite.Glowing( 0x00FF00 ),
			new ItemSprite.Glowing( 0x00FFFF ),
			new ItemSprite.Glowing( 0x8000FF ),
			new ItemSprite.Glowing( 0xFFFFFF ),
			new ItemSprite.Glowing( 0x808080 ),
			new ItemSprite.Glowing( 0x000000 )
	};

	@Override
	public ItemSprite.Glowing glowing() {
		if (storedTrap != null){
			return COLORS[Reflection.newInstance(storedTrap).color];
		} else if (Dungeon.hero != null && Dungeon.hero.belongings.contains(this) && Dungeon.hero.buff(ReclaimedTrap.class) != null){
			return COLORS[Reflection.newInstance(Dungeon.hero.buff(ReclaimedTrap.class).trap).color];
		}
		return null;
	}

	@Override
	public int value() {
		return (int)(60 * (quantity/(float)Recipe.OUT_QUANTITY));
	}

	@Override
	public int energyVal() {
		return (int)(12 * (quantity/(float)Recipe.OUT_QUANTITY));
	}

	private static final String STORED_TRAP = "stored_trap";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (storedTrap != null) bundle.put(STORED_TRAP, storedTrap);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(STORED_TRAP)) storedTrap = bundle.getClass(STORED_TRAP);
	}

	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {

		private static final int OUT_QUANTITY = 5;

		{
			inputs =  new Class[]{ScrollOfMagicMapping.class, MetalShard.class};
			inQuantity = new int[]{1, 1};

			cost = 8;

			output = ReclaimTrap.class;
			outQuantity = OUT_QUANTITY;
		}

		@Override
		public Item brew(ArrayList<Item> ingredients) {
			Catalog.countUse(MetalShard.class);
			return super.brew(ingredients);
		}

        public Item brewForCoop(Hero owner,ArrayList<Item> ingredients){
            Item result=super.brewFor(owner,ingredients);
            if(result!=null)Catalog.countUse(MetalShard.class);
            return result;
        }
	}

	public static class ReclaimedTrap extends Buff {

		{
			revivePersists = true;
		}

		private Class<?extends Trap> trap;

		private static final String TRAP = "trap";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(TRAP, trap);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			trap = bundle.getClass(TRAP);
		}
	}

}

/*
public class ReclaimTrap extends TargetedSpell {
	
	{
		image = ItemSpriteSheet.RECLAIM_TRAP;

		talentChance = 1/(float)Recipe.OUT_QUANTITY;
	}

	//This class has a variety of code for compat with pre-v3.0.0 saves
	//Stored traps used to be a property of the item itself, but in 3.0.0 this was changed to be
	//a buff attached to the hero, which is much more resistant to exploits
	
	private Class<?extends Trap> storedTrap = null;
	
	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		//prevents exploits, pre-v3.0.0
		if (storedTrap != null){
			actions.remove(AC_DROP);
			actions.remove(AC_THROW);
		}
		return actions;
	}

	@Override
	protected void affectTarget(Ballistica bolt, Hero hero) {
		Class<?extends Trap> storedTrap = null;
		//pre-v3.0.0
		if (this.storedTrap != null){
			storedTrap = this.storedTrap;
			this.storedTrap = null;
		} else {
			if (hero.buff(ReclaimedTrap.class) != null){
				storedTrap = hero.buff(ReclaimedTrap.class).trap;
				hero.buff(ReclaimedTrap.class).detach();
			}
		}
		if (storedTrap == null) {
			quantity++; //storing a trap doesn't consume the spell
			Trap t = Dungeon.level.traps.get(bolt.collisionPos);
			if (t != null && t.active && t.visible) {

				t.disarm(); //even disarms traps that normally wouldn't be
				
				Sample.INSTANCE.play(Assets.Sounds.LIGHTNING);
				ScrollOfRecharging.charge(hero);
				storedTrap = t.getClass();
				Bestiary.setSeen(t.getClass());



				
			} else {
				GLog.w(Messages.get(this, "no_trap"));
			}
		} else {
			if (hero.pointsInTalent(Talent.TRAP_MASTER)> Random.Int(4)){
				quantity++;
			}
			
			Trap t = Reflection.newInstance(storedTrap);
			//storedTrap = null;
			
			t.pos = bolt.collisionPos;
			t.reclaimed = true;
			Bestiary.countEncounter(t.getClass());
			t.activate();
			
		}
	}
	
	@Override
	public String desc() {
		String desc = super.desc();
		if (storedTrap != null){
			desc += "\n\n" + Messages.get(this, "desc_trap", Messages.get(storedTrap, "name"));
		}
		return desc;
	}
	
	private static final ItemSprite.Glowing[] COLORS = new ItemSprite.Glowing[]{
			new ItemSprite.Glowing( 0xFF0000 ),
			new ItemSprite.Glowing( 0xFF8000 ),
			new ItemSprite.Glowing( 0xFFFF00 ),
			new ItemSprite.Glowing( 0x00FF00 ),
			new ItemSprite.Glowing( 0x00FFFF ),
			new ItemSprite.Glowing( 0x8000FF ),
			new ItemSprite.Glowing( 0xFFFFFF ),
			new ItemSprite.Glowing( 0x808080 ),
			new ItemSprite.Glowing( 0x000000 )
	};
	
	@Override
	public ItemSprite.Glowing glowing() {
		if (storedTrap != null){
			return COLORS[Reflection.newInstance(storedTrap).color];
		}
		return null;
	}
	
	@Override
	public int value() {
		return (int)(60 * (quantity/(float)Recipe.OUT_QUANTITY));
	}

	@Override
	public int energyVal() {
		return (int)(12 * (quantity/(float)Recipe.OUT_QUANTITY));
	}
	
	private static final String STORED_TRAP = "stored_trap";
	
	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (storedTrap != null) bundle.put(STORED_TRAP, storedTrap);
	}
	
	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(STORED_TRAP)) storedTrap = bundle.getClass(STORED_TRAP);
	}
	
	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {

		private static final int OUT_QUANTITY = 5;
		
		{
			inputs =  new Class[]{ScrollOfMagicMapping.class, MetalShard.class};
			inQuantity = new int[]{1, 1};
			
			cost = 8;
			
			output = ReclaimTrap.class;
			outQuantity = OUT_QUANTITY;
		}

		@Override
		public Item brew(ArrayList<Item> ingredients) {
			Catalog.countUse(MetalShard.class);
			return super.brew(ingredients);
		}
	}
	public static class ReclaimedTrap extends Buff {

		{
			revivePersists = true;
		}

		private Class<?extends Trap> trap;

		private static final String TRAP = "trap";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(TRAP, trap);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {

 */