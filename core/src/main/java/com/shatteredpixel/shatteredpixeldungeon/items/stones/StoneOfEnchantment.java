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

package com.shatteredpixel.shatteredpixeldungeon.items.stones;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.Enchanting;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfKing;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfEnchantment;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.*;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.*;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;
import com.watabou.utils.Bundle;
import java.util.Arrays;
import java.util.HashSet;
import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndEnchantmentChoice;

public class StoneOfEnchantment extends InventoryStone {
	
	{
		preferredBag = Belongings.Backpack.class;
		image = ItemSpriteSheet.STONE_ENCHANT;

		unique = true;
	}

	@Override
	protected boolean usableOnItem(Item item) {
		return ScrollOfEnchantment.enchantable(item);
	}
	
	@Override
	protected void onItemSelected(Item item) {
		if (!anonymous) {
			curItem.detach(curUser.belongings.backpack);
			Catalog.countUse(getClass());
			Talent.onRunestoneUsed(curUser, curUser.pos, getClass());
		}

		if (item instanceof Weapon) {
			if(hero.hasTalent(Talent.STR_RUNE)){
                final Weapon.Enchantment enchants[] = new Weapon.Enchantment[3];
                Class<? extends Weapon.Enchantment> existing = ((Weapon) item).enchantment != null ? ((Weapon) item).enchantment.getClass() : null;
                enchants[1] = Weapon.Enchantment.randomCommon( existing );
                enchants[2] = Weapon.Enchantment.randomUncommon( existing );
                enchants[0] = Weapon.Enchantment.random( existing, enchants[1].getClass(), enchants[2].getClass());

				GameScene.show(WndEnchantmentChoice.weapon(curUser, item, null, enchants, ((Weapon) item)::enchant));
			} else {
				((Weapon)item).enchant();
                curUser.sprite.emitter().start( Speck.factory( Speck.LIGHT ), 0.1f, 5 );
                GLog.p(Messages.get(this, "weapon"));
                Enchanting.show( curUser, item );
			}
		}else if(item instanceof RingOfKing){
            ((RingOfKing) item).enchant(this);
        } else {
            if(hero.hasTalent(Talent.STR_RUNE)){
                final Armor.Glyph glyphs[] = new Armor.Glyph[3];
                Class<? extends Armor.Glyph> existing = ((Armor) item).glyph != null ? ((Armor) item).glyph.getClass() : null;
                glyphs[1] = Armor.Glyph.randomCommon( existing );
                glyphs[2] = Armor.Glyph.randomUncommon( existing );
                glyphs[0] = Armor.Glyph.random( existing, glyphs[1].getClass(), glyphs[2].getClass());
                GameScene.show(WndEnchantmentChoice.glyph(curUser, item, null, glyphs, ((Armor) item)::inscribe));
            } else {
                ((Armor)item).inscribe();
                curUser.sprite.emitter().start( Speck.factory( Speck.LIGHT ), 0.1f, 5 );
                Enchanting.show( curUser, item );
                GLog.p(Messages.get(this, "armor"));
            }
			
		}


		if(hero.pointsNegative(Talent.CURSEDMAN)>0){
			if (item instanceof Weapon) {
				Weapon w = (Weapon) item;
				w.enchant(Weapon.Enchantment.randomCurse());
			} else if (item instanceof Armor){
				Armor a = (Armor) item;
				a.inscribe(Armor.Glyph.randomCurse());
			}
			item.cursed=true;

		}
		
		useAnimation();
		
	}
	
    /** Native quality pools, with reviewed companion-safe candidates. Random
     * mode uses the same seeded partition as solo, never a synthetic tier. */
    private static final Class<?>[] COOP_ENCHANTS={
        Blazing.class,Chilling.class,Kinetic.class,Venomous.class,
        Blocking.class,Blooming.class,Eldritch.class,Lucky.class,Projecting.class,CorrosionEnchanted.class,
        Grim.class,Vampiric.class,Crystal.class,Sweeping.class,Vorpal.class,Elastic.class,Shocking.class,Corrupting.class,Unstable.class,
        com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Heavy.class,
        com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Polarized.class,
        com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Friendly.class,
        com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wayward.class,
        com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Sacrificial.class
    };
    private static final Class<?>[] COOP_GLYPHS={
        Obfuscation.class,Swiftness.class,Potential.class,Viscosity.class,
        Brimstone.class,Entanglement.class,Camouflage.class,Flow.class,Repulsion.class,
        Affection.class,AntiMagic.class,Thorns.class,
        com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Bulk.class,
        com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Leaden.class,
        com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Metabolism.class
    };

    public boolean coopOrdinaryRuneAllowed(Hero owner){
        CoopParty party=CoopParty.active();
        // The solo mixed negative/strong window has an independent curse
        // overwrite before selection. Keep that unreviewed combination closed.
        return coopSourceAllowed(party,owner)&&!(owner.hasTalent(Talent.STR_RUNE)&&owner.pointsNegative(Talent.CURSEDMAN)>0);
    }

    private boolean coopSourceAllowed(CoopParty party,Hero owner){
        return party!=null&&owner!=null&&party.contains(owner)&&owner.isAlive()&&!party.incapacitated(owner)&&!party.won()
                &&owner.paralysed==0&&com.shatteredpixel.shatteredpixeldungeon.Dungeon.branch==0
                &&owner.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune.class)==null
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(owner)
                &&party.ownerOf(this)==owner&&owner.belongings.backpack.contains(this)&&!owner.belongings.lostInventory()
                &&!anonymous&&quantity()>0&&isIdentified()&&whaleOwner()==0&&!isExtractionRaidLoot();
    }

    private static Class<?>[] quality(boolean weapon,boolean random,int quality){
        long seed=com.shatteredpixel.shatteredpixeldungeon.Dungeon.seed;
        return weapon?Weapon.Enchantment.qualityPool(random,seed,quality):Armor.Glyph.qualityPool(random,seed,quality);
    }
    private static ArrayList<Class<?>> pool(boolean weapon,boolean random,boolean tatteki,int quality,Class<?>... exclude){
        ArrayList<Class<?>> out=new ArrayList<>();
        if(quality<0)for(int q=0;q<3;q++)out.addAll(Arrays.asList(quality(weapon,random,q)));
        else out.addAll(Arrays.asList(quality(weapon,random,quality)));
        out.retainAll(Arrays.asList(weapon?COOP_ENCHANTS:COOP_GLYPHS));
        if(tatteki)out.removeIf(type->!Tatteki.coopEnchantTypeAllowed(type));
        out.removeAll(Arrays.asList(exclude));
        return out;
    }
    private static Class<?> roll(boolean weapon,boolean random,boolean tatteki,int quality,Class<?>... excluded){
        if(quality<0&&!random){
            float[] weights=(weapon?Weapon.Enchantment.typeChances:Armor.Glyph.typeChances).clone();
            for(int q=0;q<3;q++)if(pool(weapon,false,tatteki,q,excluded).isEmpty())weights[q]=0;
            if(weights[0]+weights[1]+weights[2]==0)return null;
            quality=Random.chances(weights);
        }
        ArrayList<Class<?>> choices=pool(weapon,random,tatteki,quality,excluded);
        // Match native quality fallback, while still excluding old and
        // already offered types and never falling back to unaudited effects.
        if(choices.isEmpty()&&quality>=0&&quality!=3)return roll(weapon,random,tatteki,-1,excluded);
        return choices.isEmpty()?null:Random.element(choices);
    }
    public static int choiceMask(int rank){return rank==1?3:rank==2?5:rank==3?7:0;}
    private static Class<?> effectClass(Item target,boolean weapon){
        Object effect=target instanceof RingOfKing
                ?(weapon?((RingOfKing)target).enchantment:((RingOfKing)target).glyph)
                :(weapon?((Weapon)target).enchantment:((Armor)target).glyph);
        return effect==null?null:effect.getClass();
    }
    private static String key(Class<?> effect){return effect==null?"":effect.getSimpleName();}
    public static Class<?> coopEffect(boolean weapon,String name){
        for(Class<?> c:weapon?COOP_ENCHANTS:COOP_GLYPHS)if(c.getSimpleName().equals(name))return c;
        return null;
    }
    public static String effectName(boolean weapon,String name){
        Class<?> c=coopEffect(weapon,name);
        if(c==null)return "";
        Object e=Reflection.newInstance(c);
        return weapon?((Weapon.Enchantment)e).name():((Armor.Glyph)e).name();
    }
    public static String effectDescription(boolean weapon,String name){
        Class<?> c=coopEffect(weapon,name);
        if(c==null)return "";
        Object e=Reflection.newInstance(c);
        return weapon?((Weapon.Enchantment)e).desc():((Armor.Glyph)e).desc();
    }

    public boolean coopCanInscribe(Hero owner,Item target){
        return coopOrdinaryRuneAllowed(owner)&&coopCanRuneTarget(owner,target,false,target instanceof Weapon);
    }

    private static boolean validTarget(CoopParty party,Hero owner,Item target,boolean royal){
        return party!=null&&target!=null&&(royal
                ?target instanceof RingOfKing&&((RingOfKing)target).coopRuneTarget(owner)
                :party.stoneEnchantTarget(owner,target));
    }

    public static boolean coopCanRuneTarget(Hero owner,Item target,boolean royal,boolean weapon){
        CoopParty party=CoopParty.active();
        if(owner==null||!validTarget(party,owner,target,royal)||party.activeStoneTargetToken(target.coopStoneTargetToken()))return false;
        if(!royal&&weapon!=(target instanceof Weapon)||royal&&owner.pointsNegative(Talent.CURSEDMAN)>0)return false;
        Class<?> old=effectClass(target,weapon);
        int rank=owner.pointsInTalent(Talent.STR_RUNE);
        boolean tatteki=target.getClass()==Tatteki.class;
        if(rank>0)return choiceMask(rank)!=0&&pool(weapon,owner.randomMode,tatteki,-1,old).size()>=3;
        if(owner.pointsNegative(Talent.CURSEDMAN)>0)return !pool(weapon,owner.randomMode,tatteki,3).isEmpty();
        return !pool(weapon,owner.randomMode,tatteki,-1,old).isEmpty();
    }

    private static void apply(Item target,boolean weapon,Class<?> effect){
        Object nativeEffect=Reflection.newInstance(effect);
        if(target instanceof RingOfKing){
            if(weapon)((RingOfKing)target).applyEnchantment((Weapon.Enchantment)nativeEffect);
            else ((RingOfKing)target).applyGlyph((Armor.Glyph)nativeEffect);
        }else if(weapon)((Weapon)target).enchant((Weapon.Enchantment)nativeEffect);
        else ((Armor)target).inscribe((Armor.Glyph)nativeEffect);
    }
    /** Committed choice: exact target object in memory and exact reservation
     * marker on disk. No mutable inventory index or client handle is saved. */
    public static final class Selection {
        public final boolean weapon,random,royal;
        public final int rank;
        private final String old,targetType;
        private final String[] choices;
        private Item target;
        private int token;
        private Selection(Item target,boolean weapon,boolean random,boolean royal,int rank,String old,String targetType,String[] choices){
            this.target=target;this.weapon=weapon;this.random=random;this.royal=royal;this.rank=rank;
            this.old=old;this.targetType=targetType;this.choices=choices.clone();
        }
        public String[] choices(){return choices.clone();}
        public void reserve(int token){
            if(this.token!=0||token<=0||target==null||target.coopStoneTargetToken()!=0)throw new IllegalStateException("invalid stone reservation");
            this.token=token;target.setCoopStoneTargetToken(token);
        }
        public Item currentTarget(CoopParty party,Hero owner){
            return target!=null&&target.coopStoneTargetToken()==token&&validTarget(party,owner,target,royal)
                    &&key(effectClass(target,weapon)).equals(old)?target:null;
        }
        public boolean canChoose(CoopParty party,Hero owner,int choice){
            return choice>=1&&choice<=3&&(choiceMask(rank)&1<<(choice-1))!=0&&currentTarget(party,owner)!=null;
        }
        public Item choose(CoopParty party,Hero owner,int choice){
            if(!Actor.isCurrentActor(owner)||!canChoose(party,owner,choice))return null;
            Item item=target;
            apply(item,weapon,coopEffect(weapon,choices[choice-1]));
            return item;
        }
        public void clear(){if(target!=null&&target.coopStoneTargetToken()==token)target.setCoopStoneTargetToken(0);target=null;}
        public Bundle bundle(){
            Bundle b=new Bundle();b.put("weapon",weapon);b.put("random",random);b.put("royal",royal);b.put("rank",rank);b.put("old",old);
            b.put("target_type",targetType);b.put("choices",choices);return b;
        }
        public static Selection load(Bundle b,CoopParty party,Hero owner,int token){
            boolean weapon=b.getBoolean("weapon"),random=b.getBoolean("random"),royal=b.getBoolean("royal");int rank=b.getInt("rank");
            String old=b.getString("old"),targetType=b.getString("target_type");String[] choices=b.getStringArray("choices");
            if(choiceMask(rank)==0||owner.pointsInTalent(Talent.STR_RUNE)!=rank||owner.randomMode!=random
                    ||choices==null||choices.length!=3||targetType==null||targetType.isEmpty()||old==null)
                throw new IllegalArgumentException("invalid saved native stone choices");
            HashSet<String> seen=new HashSet<>();
            ArrayList<Class<?>> nativePool=pool(weapon,random,Tatteki.class.getName().equals(targetType),-1);
            for(String name:choices)if(name==null||name.equals(old)||!seen.add(name)||!nativePool.contains(coopEffect(weapon,name)))
                throw new IllegalArgumentException("invalid saved native stone candidate");
            Item found=null;
            for(Item item:owner.belongings)if(item.coopStoneTargetToken()==token){
                if(found!=null||!item.getClass().getName().equals(targetType)||(royal?!(item instanceof RingOfKing):weapon!=(item instanceof Weapon)
                        ||!(item instanceof Weapon||item instanceof Armor)))throw new IllegalArgumentException("ambiguous saved native stone target");
                found=item;
            }
            Selection selection=new Selection(found,weapon,random,royal,rank,old,targetType,choices);selection.token=token;
            return selection;
        }
    }

    public boolean inscribeEquipmentForCoop(Hero owner,Item target){
        return inscribeForCoop(this,owner,target,false,target instanceof Weapon);
    }

    public static boolean inscribeForCoop(Item source,Hero owner,Item target,boolean royal,boolean weapon){
        CoopParty party=CoopParty.active();
        if(owner==null||!Actor.isCurrentActor(owner)||!coopCanRuneTarget(owner,target,royal,weapon))return false;
        if(source==null)return false;
        boolean stone=source.getClass()==StoneOfEnchantment.class;
        boolean rune=source.getClass()==RuneString.class;
        if(!stone&&!rune)return false;
        if(stone&&!(royal?((StoneOfEnchantment)source).coopRingRuneAllowed(owner):((StoneOfEnchantment)source).coopOrdinaryRuneAllowed(owner))
                ||rune&&!(royal?((RuneString)source).coopRingRuneAllowed(owner):((RuneString)source).coopOrdinaryRuneAllowed(owner)))return false;
        boolean random=owner.randomMode,tatteki=target.getClass()==Tatteki.class;
        Class<?> old=effectClass(target,weapon);
        int rank=owner.pointsInTalent(Talent.STR_RUNE);
        Selection selection=null;
        Class<?> effect=null;
        if(rank>0){
            Class<?> common=roll(weapon,random,tatteki,0,old);
            Class<?> uncommon=roll(weapon,random,tatteki,1,old,common);
            Class<?> any=roll(weapon,random,tatteki,-1,old,common,uncommon);
            if(common==null||uncommon==null||any==null)return false;
            // The native RingOfKing weapon window orders common, uncommon,
            // random. All other native windows order random, common, uncommon.
            String[] choices=royal&&weapon?new String[]{key(common),key(uncommon),key(any)}
                    :new String[]{key(any),key(common),key(uncommon)};
            selection=new Selection(target,weapon,random,royal,rank,key(old),target.getClass().getName(),choices);
        }else{
            effect=roll(weapon,random,tatteki,-1,old);
            if(!royal&&owner.pointsInTalent(Talent.KEBI)>1&&Random.Int(5)==1)effect=roll(weapon,random,tatteki,2,effect);
            if(owner.pointsNegative(Talent.CURSEDMAN)>0)effect=roll(weapon,random,tatteki,3);
            if(effect==null)return false;
        }
        Item paid=source.detach(owner.belongings.backpack);
        if(paid==null)return false;
        Catalog.countUse(source.getClass());
        if(stone)Talent.onRunestoneUsed(owner,owner.pos,source.getClass());
        else{
            RuneString.RuneString1 spent=new RuneString.RuneString1();
            spent.quantity(1).identify(false);
            if(!spent.collect(owner.belongings.backpack))com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.drop(spent,owner.pos);
        }
        target.setCoopStoneTargetToken(0);
        if(selection!=null)party.beginPendingStone(owner,paid,selection);
        else{
            apply(target,weapon,effect);
            if(owner.pointsNegative(Talent.CURSEDMAN)>0)target.cursed=true;
        }
        owner.spend(1f);owner.busy();
        Invisibility.dispel(owner);
        updateQuickslot();
        return true;
    }

    public boolean coopRingRuneAllowed(Hero owner){
        return coopSourceAllowed(CoopParty.active(),owner)&&owner.pointsNegative(Talent.CURSEDMAN)==0
                &&owner.heroClass==com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.PRINCESS;
    }

    public boolean inscribeRingForCoop(Hero owner,RingOfKing target,boolean glyph){
        return inscribeForCoop(this,owner,target,true,!glyph);
    }

	@Override
	public int value() {
		return 30 * quantity;
	}

	@Override
	public int energyVal() {
		return 5 * quantity;
	}

}
