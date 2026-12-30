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

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Momentum;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.MeditationEncounter;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpiritHawk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Brimstone;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.tweeners.Tweener;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class ShadowClone extends ArmorAbility {

	@Override
	public String targetingPrompt() {
		if (getShadowAlly() == null) {
			return super.targetingPrompt();
		} else {
			return Messages.get(this, "prompt");
		}
	}

	@Override
	public boolean useTargeting(){
		return false;
	}

	{
		baseChargeUse = 35f;
	}

	@Override
	public float chargeUse(Hero hero) {
		if (CoopParty.active()==null?getShadowAlly()==null:coopCloneId<0) {
			return super.chargeUse(hero);
		} else {
			return 0;
		}
	}

    // A room can retain an ally on another visited floor. Its real actor ID
    // remains bound to this ability until native destruction; no duplicate.
    private int coopCloneId=-1;

    private static ShadowClone ability(Hero owner){
        return owner!=null&&owner.heroClass==HeroClass.ROGUE&&owner.armorAbility instanceof ShadowClone
            ?(ShadowClone)owner.armorAbility:null;
    }
    // The crown and both copied-gear rank selectors remain closed. The
    // isolated native fixture only admits these audited physical item/proc
    // combinations; don't turn an unsupported proc into a silent no-op.
    private static boolean audited(Hero owner){
        return owner!=null&&((owner.rawTalentPoints(Talent.SHADOW_BLADE)==0&&owner.pointsInTalent(Talent.SHADOW_BLADE)==0)
                ||copyWeaponAudited(owner))
            &&((owner.rawTalentPoints(Talent.CLONED_ARMOR)==0&&owner.pointsInTalent(Talent.CLONED_ARMOR)==0)
                ||copyArmorAudited(owner));
    }
    private static boolean copyWeaponAudited(Hero owner){
        if(owner.belongings.weapon()==null)return true;
        if(!(owner.belongings.weapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon))return false;
        com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon w=(com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon)owner.belongings.weapon();
        if(w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Longsword.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Spear.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Quarterstaff.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Mace.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HandAxe.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BattleAxe.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AssassinsBlade.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Bracer.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Cudgel.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dirk.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gauntlet.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Glaive.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gloves.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greataxe.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatshield.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Katana.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.LatherWhip.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Rapier.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RoundShield.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RunicBlade.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sai.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scimitar.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sickle.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SpearOfConqueror.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SteelWhip.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Wakizashi.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WarHammer.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WarScythe.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Whip.class
                &&w.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword.class)return false;
        return w.enchantment==null
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Chilling.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Venomous.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Kinetic.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Vampiric.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Vorpal.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blooming.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Eldritch.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Elastic.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.CorrosionEnchanted.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Lucky.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Corrupting.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Sweeping.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Unstable.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Annoying.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Sacrificial.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wayward.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Polarized.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Friendly.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Heavy.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Dazzling.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Displacing.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Pressurized.class
                ||w.enchantment.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Grim.class;
    }
    private static boolean copyArmorAudited(Hero owner){
        com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor a=owner.belongings.armor();
        if(a==null)return true;
        if(a.getClass()!=com.shatteredpixel.shatteredpixeldungeon.items.armor.RogueArmor.class)return false;
        return a.glyph==null
                ||a.glyph.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Thorns.class
                ||a.glyph.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Brimstone.class
                ||a.glyph.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity.class
                ||a.glyph.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Entanglement.class
                ||a.glyph.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Potential.class
                ||a.glyph.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Affection.class
                ||a.glyph.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Obfuscation.class
                ||a.glyph.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Swiftness.class
                ||a.glyph.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Flow.class
                ||a.glyph.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Camouflage.class
                ||a.glyph.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.class
                ||a.glyph.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Metabolism.class
                ||a.glyph.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Bulk.class
                ||a.glyph.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Leaden.class
                ||a.glyph.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Corrosion.class
                ||a.glyph.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.AntiEntropy.class
                ||a.glyph.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Stench.class
                ||a.glyph.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Multiplicity.class
                ||a.glyph.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Displacement.class
                ||a.glyph.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Stone.class
                ||a.glyph.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Repulsion.class;
    }
    /** Original proc receiver remains the real clone. This only resolves the
     * current, physically equipped item owner's native talent/buff context. */
    public static Hero coopCopiedWeaponOwner(ShadowAlly clone,com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon weapon){
        Hero owner=clone.directorHero();
        if(CoopParty.active()==null||owner==null||coopClone(owner)!=clone||owner.belongings.weapon()!=weapon||owner.pointsInTalent(Talent.SHADOW_BLADE)<=0||!copyWeaponAudited(owner))
            throw new IllegalStateException("Unaudited or mismatched native copied weapon");
        return owner;
    }
    public static Hero coopCopiedArmorOwner(ShadowAlly clone,com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor armor){
        Hero owner=clone.directorHero();
        if(CoopParty.active()==null||owner==null||coopClone(owner)!=clone||owner.belongings.armor()!=armor||owner.pointsInTalent(Talent.CLONED_ARMOR)<=0||!copyArmorAudited(owner))
            throw new IllegalStateException("Unaudited or mismatched native copied armor");
        return owner;
    }
    public static ShadowAlly coopClone(Hero owner){
        ShadowClone ability=ability(owner);CoopParty party=CoopParty.active();
        if(ability==null||party==null||!party.contains(owner)||Dungeon.level==null||ability.coopCloneId<=0)return null;
        Actor a=Actor.findById(ability.coopCloneId);
        if(a instanceof ShadowAlly&&a.getClass()==ShadowAlly.class&&Dungeon.level.mobs.contains(a)
                &&((ShadowAlly)a).summonOwner()==owner&&((ShadowAlly)a).isAlive()
                &&((ShadowAlly)a).alignment==Char.Alignment.ALLY)return (ShadowAlly)a;
        return null;
    }
    public static boolean hasCoopClone(Hero owner){return coopClone(owner)!=null;}
    private static ArrayList<Integer> spawnCells(Hero owner){
        ArrayList<Integer> cells=new ArrayList<>();
        if(owner==null||Dungeon.level==null)return cells;
        for(int offset:PathFinder.NEIGHBOURS8){
            int cell=owner.pos+offset;
            if(Dungeon.level.adjacent(owner.pos,cell)&&InstructionTool.safeDroneCell(Dungeon.level,cell)
                    &&owner.fieldOfView!=null&&owner.fieldOfView[cell])cells.add(cell);
        }
        return cells;
    }
    public static boolean canUseForCoop(Hero owner){
        ShadowClone ability=ability(owner);
        return ability!=null&&audited(owner)&&(hasCoopClone(owner)||ability.coopCloneId<0&&!spawnCells(owner).isEmpty());
    }
    public static boolean canAimForCoop(Hero owner,int cell){
        if(!hasCoopClone(owner)||!audited(owner)||!Dungeon.level.insideMap(cell))return false;
        // Native DirectableAlly may defend an unexplored square. Its command
        // acceptance never discloses unseen terrain, traps or hidden actors.
        if(owner.fieldOfView==null||!owner.fieldOfView[cell])return true;
        Char target=Actor.findChar(cell);
        // A visible second hero is not a command target: selecting a real
        // player never changes their controls or attempts a clone swap.
        return !(target instanceof Hero&&target!=owner&&target.invisible==0);
    }
    public boolean useForCoop(ClassArmor armor,Hero owner,int target){
        CoopParty party=CoopParty.active();
        if(party==null||!party.contains(owner)||!Actor.isCurrentActor(owner)||owner.sprite!=null
                ||owner.armorAbility!=this||owner.belongings.armor!=armor||!party.canActivateArmorAbility(owner))return false;
        ShadowAlly ally=coopClone(owner);
        if(ally!=null){
            if(!canAimForCoop(owner,target))return false;
            Char occupant=Actor.findChar(target);
            if(occupant==owner)ally.followHero();
            else if(owner.fieldOfView==null||!owner.fieldOfView[target]
                    ||occupant!=null&&(!occupant.isAlive()||occupant.invisible!=0))ally.defendPos(target);
            else ally.directTocell(target);
            owner.commitCoopInstantAction();owner.next();return true;
        }
        if(target!=-1||coopCloneId>=0)return false;
        ArrayList<Integer> cells=spawnCells(owner);
        if(cells.isEmpty())return false;
        float cost=chargeUse(owner);
        armor.charge-=cost;Talent.onArmorAbility(owner,cost);armor.updateQuickslot();
        ally=new ShadowAlly();ally.initializeCoopOwner(owner);ally.pos=Random.element(cells);
        Dungeon.level.mobs.add(ally);Actor.add(ally);coopCloneId=ally.id();
        Dungeon.level.occupyCell(ally);party.refreshVision();
        Invisibility.dispel(owner);owner.spendAndNext(Actor.TICK);return true;
    }
    private static boolean safeSwapCell(Level floor,int cell){
        return floor.insideMap(cell)&&floor.passable[cell]&&!floor.solid[cell]&&!floor.pit[cell]
                &&floor.getTransition(cell)==null&&floor.traps.get(cell)==null&&floor.plants.get(cell)==null;
    }
    public static boolean canSwapForCoop(Hero owner,int actorId){
        CoopParty party=CoopParty.active();ShadowAlly ally=coopClone(owner);Level floor=Dungeon.level;
        if(party==null||ally==null||!audited(owner)||ally.id()!=actorId||owner.sprite!=null
                ||party.incapacitated(owner)||Dungeon.branch!=0||owner.paralysed>0
                ||WarCommander.protects(owner)||WarCommander.protects(ally)
                ||MeditationEncounter.preventMovement(owner)||MeditationEncounter.preventMovement(ally)
                ||owner.fieldOfView==null||!owner.fieldOfView[ally.pos]
                ||!safeSwapCell(floor,owner.pos)||!safeSwapCell(floor,ally.pos)
                ||Actor.findChar(owner.pos)!=owner||Actor.findChar(ally.pos)!=ally
                ||Char.hasProp(owner,Char.Property.IMMOVABLE)||Char.hasProp(ally,Char.Property.IMMOVABLE)
                ||Char.hasProp(ally,Char.Property.LARGE)&&!floor.openSpace[owner.pos]
                ||Char.hasProp(owner,Char.Property.LARGE)&&!floor.openSpace[ally.pos])return false;
        int rank=owner.pointsInTalent(Talent.PERFECT_COPY);
        if(rank==0)return floor.adjacent(owner.pos,ally.pos)&&!owner.rooted&&!ally.rooted&&ally.paralysed<=0
                &&owner.buff(Vertigo.class)==null&&ally.buff(Vertigo.class)==null;
        if(floor.distance(owner.pos,ally.pos)>rank)return false;
        PathFinder.buildDistanceMap(owner.pos,BArray.or(floor.passable,floor.avoid,null));
        return PathFinder.distance[ally.pos]!=Integer.MAX_VALUE;
    }
    public static boolean swapForCoop(Hero owner,int actorId){
        if(!Actor.isCurrentActor(owner)||CoopParty.active()==null||!CoopParty.active().canUtility(owner,Kind.SHADOW_CLONE_SWAP,actorId,0))return false;
        CoopParty party=CoopParty.active();ShadowAlly ally=coopClone(owner);
        boolean warp=owner.hasTalent(Talent.PERFECT_COPY);
        int source=owner.pos,dest=ally.pos;
        // Native swap position shuffle; no two actors overlap when occupancy
        // and personal movement effects run. Perfect Copy uses no actor time.
        owner.pos=dest;
        ally.move(source,!warp);
        owner.pos=source;
        owner.move(dest,!warp);
        party.refreshVision();
        if(warp){
            party.recordWandTrace(owner,new int[0],SmokeBomb.COOP_SMOKE_COLOR);
            owner.commitCoopInstantAction();owner.next();
        }else{
            owner.spendAndNext(1f/owner.speed());
            if(owner.subClass.is(HeroSubClass.FREERUNNER))Buff.affect(owner,Momentum.class).gainStack();
        }
        return true;
    }
    @Override public void storeInBundle(Bundle bundle){
        super.storeInBundle(bundle);
        if(coopCloneId>0)bundle.put("coop_clone",coopCloneId);
    }
    @Override public void restoreFromBundle(Bundle bundle){
        super.restoreFromBundle(bundle);
        coopCloneId=bundle.contains("coop_clone")?bundle.getInt("coop_clone"):-1;
    }
    public static void validateRestored(Iterable<Level> floors,Hero first,Hero second){
        java.util.HashSet<Integer> found=new java.util.HashSet<>();
        for(Level floor:floors)for(Mob mob:floor.mobs)if(mob instanceof ShadowAlly){
            ShadowAlly ally=(ShadowAlly)mob;
            Hero owner=ally.coopOwnerId==first.id()?first:ally.coopOwnerId==second.id()?second:null;
            ShadowClone ability=ability(owner);
            if(ally.getClass()!=ShadowAlly.class||ability==null||!audited(owner)||ability.coopCloneId!=ally.id()
                    ||!ally.isAlive()||ally.alignment!=Char.Alignment.ALLY||!floor.insideMap(ally.pos)
                    ||ally.HT<80||!found.add(ally.id()))throw new IllegalArgumentException("Invalid saved native shadow clone");
        }
        for(Hero owner:new Hero[]{first,second}){
            ShadowClone ability=ability(owner);
            if(ability!=null&&(!audited(owner)||ability.coopCloneId!=-1&&!found.contains(ability.coopCloneId)))
                throw new IllegalArgumentException("Invalid saved shadow clone binding");
        }
    }

	@Override
	protected void activate(ClassArmor armor, Hero hero, Integer target) {
		ShadowAlly ally = getShadowAlly();

		if (ally != null){
			if (target == null){
				return;
			} else {
				ally.directTocell(target);
			}
		} else {
			ArrayList<Integer> spawnPoints = new ArrayList<>();
			for (int i = 0; i < PathFinder.NEIGHBOURS8.length; i++) {
				int p = hero.pos + PathFinder.NEIGHBOURS8[i];
				if (Actor.findChar(p) == null && Dungeon.level.passable[p]) {
					spawnPoints.add(p);
				}
			}

			if (!spawnPoints.isEmpty()){
				armor.charge -= chargeUse(hero);
				Talent.onArmorAbility(hero, chargeUse(hero));
				armor.updateQuickslot();

				ally = new ShadowAlly(hero.lvl);
				ally.pos = Random.element(spawnPoints);
				GameScene.add(ally);

				ShadowAlly.appear(ally, ally.pos);

				Invisibility.dispel();
				hero.spendAndNext(Actor.TICK);

			} else {
				GLog.w(Messages.get(SpiritHawk.class, "no_space"));
			}
		}

	}

	@Override
	public int icon() {
		return HeroIcon.SHADOW_CLONE;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.SHADOW_BLADE, Talent.CLONED_ARMOR, Talent.PERFECT_COPY, Talent.HEROIC_ENERGY};
	}

	private static ShadowAlly getShadowAlly(){
		for (Char ch : Actor.chars()){
			if (ch instanceof ShadowAlly){
				return (ShadowAlly) ch;
			}
		}
		return null;
	}

	public static class ShadowAlly extends DirectableAlly implements CoopParty.OwnedSummon {

        private int coopOwnerId=-1;
        public int coopOwnerId(){return coopOwnerId;}
        public int coopDefendingCell(){return defendingPos;}
        public boolean coopMovingToHero(){return movingToHeroPos;}
        private void initializeCoopOwner(Hero owner){
            coopOwnerId=owner.id();initializeStats(owner.lvl,owner);
        }
        @Override public Char summonOwner(){
            CoopParty party=CoopParty.active();
            if(party!=null&&coopOwnerId>0)for(Hero h:party.heroes())if(h.id()==coopOwnerId)return h;
            return null;
        }
        @Override protected Hero directorHero(){
            // Bundles attach native buffs before the room and its companion
            // actor registry exist. A tagged cooperative clone must not fall
            // back to the process-primary hero's probabilistic glyph immunity.
            return CoopParty.active()==null?(coopOwnerId<0?Dungeon.hero:null):(Hero)summonOwner();
        }
        @Override protected boolean hasPrivateDirectorVision(){return true;}
        private void checkCopiedGear(Hero owner){
            if(CoopParty.active()!=null&&owner!=null&&!audited(owner))
                throw new IllegalStateException("Unaudited native copied gear in isolated shadow crown");
        }
        private void unbind(){
            ShadowClone ability=ability((Hero)summonOwner());
            if(ability!=null&&ability.coopCloneId==id())ability.coopCloneId=-1;
        }
        @Override public void destroy(){unbind();super.destroy();}
        @Override public void destroyWithoutRewards(){super.destroyWithoutRewards();if(!Dungeon.level.mobs.contains(this))unbind();}


		{
			spriteClass = ShadowSprite.class;

			HP = HT = 80;

			immunities.add(AllyBuff.class);

			properties.add(Property.INORGANIC);
		}

		public ShadowAlly(){
			super();
		}

		public ShadowAlly( int heroLevel ){
			super();initializeStats(heroLevel,Dungeon.hero);
        }
        private void initializeStats(int heroLevel,Hero owner){
            int hpBonus = 15 + 5*heroLevel;
			hpBonus = Math.round(0.1f * owner.pointsInTalent(Talent.PERFECT_COPY) * hpBonus);
			if (hpBonus > 0){
				HT += hpBonus;
				HP += hpBonus;
			}
			defenseSkill = heroLevel + 5; //equal to base hero defense skill
		}

		@Override
		protected boolean act() {
            checkCopiedGear(directorHero());
			int oldPos = pos;
			boolean result = super.act();
			//partially simulates how the hero switches to idle animation
			if (sprite!=null && (pos == target || oldPos == pos) && sprite.looping()){
				sprite.idle();
			}
			return result;
		}

		@Override
		public void defendPos(int cell) {
			GLog.i(Messages.get(this, "direct_defend"));
			super.defendPos(cell);
		}

		@Override
		public void followHero() {
			GLog.i(Messages.get(this, "direct_follow"));
			super.followHero();
		}

		@Override
		public void targetChar(Char ch) {
			GLog.i(Messages.get(this, "direct_attack"));
			super.targetChar(ch);
		}
		@Override
		public void wander(Char ch) {
			GLog.i(Messages.get(this, "directed_wander"));
			super.wander(ch);
		}

		@Override
		public int attackSkill(Char target) {
			return defenseSkill+5; //equal to base hero attack skill
		}

		@Override
		public int damageRoll() {
			int damage = Random.NormalIntRange(10, 20);
			Hero owner=directorHero();checkCopiedGear(owner);
            if(owner==null)return damage;
			int heroDamage = owner.damageRoll();
			heroDamage /= owner.attackDelay(); //normalize hero damage based on atk speed
			heroDamage = Math.round(0.08f * owner.pointsInTalent(Talent.SHADOW_BLADE) * heroDamage);
			if (heroDamage > 0){
				damage += heroDamage;
			}
			return damage;
		}

		@Override
		public int attackProc( Char enemy, int damage , DamageTag... damageTags) {
			damage = super.attackProc(enemy, damage, damageTags);
			Hero owner=directorHero();checkCopiedGear(owner);
            if (owner!=null && Random.Int(4) < owner.pointsInTalent(Talent.SHADOW_BLADE)
					&& owner.belongings.weapon() != null){
				return CoopParty.active()==null?owner.belongings.weapon().proc(this,enemy,damage)
                        :((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon)owner.belongings.weapon()).procForShadowCopy(this,enemy,damage);
			} else {
				return damage;
			}
		}

		@Override
		public int drRoll() {
			int dr = super.drRoll();
			Hero owner=directorHero();checkCopiedGear(owner);
            if(owner==null)return dr;
			int heroRoll = owner.drRoll();
			heroRoll = Math.round(0.12f * owner.pointsInTalent(Talent.CLONED_ARMOR) * heroRoll);
			if (heroRoll > 0){
				dr += heroRoll;
			}
			return dr;
		}

		@Override
		public boolean isImmune(Class effect) {
			Hero owner=directorHero();checkCopiedGear(owner);
            if (effect == Burning.class && owner!=null
					&& Random.Int(4) < owner.pointsInTalent(Talent.CLONED_ARMOR)
					&& owner.belongings.armor() != null
					&& owner.belongings.armor().hasGlyph(Brimstone.class, this)){
				return true;
			}
			return super.isImmune(effect);
		}

		@Override
		public int defenseProc(Char enemy, int damage, DamageTag... damageTags) {
			damage = super.defenseProc(enemy, damage, damageTags);
			Hero owner=directorHero();checkCopiedGear(owner);
            if (owner!=null && Random.Int(4) < owner.pointsInTalent(Talent.CLONED_ARMOR)
					&& owner.belongings.armor() != null){
				return CoopParty.active()==null?owner.belongings.armor().proc(enemy,this,damage)
                        :owner.belongings.armor().procForShadowCopy(enemy,this,damage);
			} else {
				return damage;
			}
		}

		@Override
		public void damage(int dmg, Object src, DamageTag... damageTags) {

			//TODO improve this when I have proper damage source logic


			super.damage(dmg, src, damageTags);
		}

		@Override
		public float speed() {
			float speed = super.speed();

			//moves 2 tiles at a time when returning to the hero
			Hero owner=directorHero();
            if (state == WANDERING
					&& defendingPos == -1
					&& owner!=null&&Dungeon.level.distance(pos, owner.pos) > 1){
				speed *= 2;
			}

			return speed;
		}

		@Override
		public boolean canInteract(Char c) {
            if(CoopParty.active()!=null)return c instanceof Hero&&canSwapForCoop((Hero)c,id());
			if (super.canInteract(c)){
				return true;
			} else if (Dungeon.level.distance(pos, c.pos) <= Dungeon.hero.pointsInTalent(Talent.PERFECT_COPY)) {
				return true;
			} else {
				return false;
			}
		}

		@Override
		public boolean interact(Char c) {
            if(CoopParty.active()!=null)return c instanceof Hero&&swapForCoop((Hero)c,id());
			if (!Dungeon.hero.hasTalent(Talent.PERFECT_COPY)){
				return super.interact(c);
			}

			//some checks from super.interact
			if (!Dungeon.level.passable[pos] && !c.flying){
				return true;
			}

			if (properties().contains(Property.LARGE) && !Dungeon.level.openSpace[c.pos]
					|| c.properties().contains(Property.LARGE) && !Dungeon.level.openSpace[pos]){
				return true;
			}

			int curPos = pos;

			//warp instantly with the clone
			PathFinder.buildDistanceMap(c.pos, BArray.or(Dungeon.level.passable, Dungeon.level.avoid, null));
			if (PathFinder.distance[pos] == Integer.MAX_VALUE){
				return true;
			}
			appear(this, Dungeon.hero.pos);
			appear(Dungeon.hero, curPos);
			Dungeon.observe();
			GameScene.updateFog();
			return true;
		}

		private static void appear( Char ch, int pos ) {

			ch.sprite.interruptMotion();

			if (Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[ch.pos]){
				Sample.INSTANCE.play(Assets.Sounds.PUFF);
			}

			ch.move( pos );
			if (ch.pos == pos) ch.sprite.place( pos );

			if (Dungeon.level.heroFOV[pos] || ch == Dungeon.hero ) {
				ch.sprite.emitter().burst(SmokeParticle.FACTORY, 10);
			}
		}

		private static final String DEF_SKILL = "def_skill";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(DEF_SKILL, defenseSkill);
            if(coopOwnerId>0)bundle.put("coop_owner",coopOwnerId);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
            coopOwnerId=bundle.contains("coop_owner")?bundle.getInt("coop_owner"):-1;
			super.restoreFromBundle(bundle);
			defenseSkill = bundle.getInt(DEF_SKILL);
		}
	}

	public static class ShadowSprite extends MobSprite {

		private Emitter smoke;

		public ShadowSprite() {
			super();

			texture( HeroClass.ROGUE.spritesheet() );

			TextureFilm film = new TextureFilm( HeroSprite.tiers(), 6, 12, 15 );

			idle = new Animation( 1, true );
			idle.frames( film, 0, 0, 0, 1, 0, 0, 1, 1 );

			run = new Animation( 20, true );
			run.frames( film, 2, 3, 4, 5, 6, 7 );

			die = new Animation( 20, false );
			die.frames( film, 0 );

			attack = new Animation( 15, false );
			attack.frames( film, 13, 14, 15, 0 );

			idle();
			resetColor();
		}

		@Override
		public void onComplete(Tweener tweener) {
			super.onComplete(tweener);
		}

		@Override
		public void resetColor() {
			super.resetColor();
			alpha(0.8f);
			brightness(0.0f);
		}

		@Override
		public void link( Char ch ) {
			super.link( ch );
			renderShadow = false;

			if (smoke == null) {
				smoke = emitter();
				smoke.pour( CityLevel.Smoke.factory, 0.2f );
			}
		}

		@Override
		public void update() {

			super.update();

			if (smoke != null) {
				smoke.visible = visible;
			}
		}

		@Override
		public void kill() {
			super.kill();

			if (smoke != null) {
				smoke.on = false;
			}
		}
	}
}
