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

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior;

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopFloorDriver;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class HeroicLeap extends ArmorAbility {

	{
		baseChargeUse = 35f;
	}

	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	public float chargeUse( Hero hero ) {
		float chargeUse = super.chargeUse(hero);
		if (hero.buff(DoubleJumpTracker.class) != null){
			//reduced charge use by 16%/30%/41%/50%
			chargeUse *= Math.pow(0.84, hero.pointsInTalent(Talent.DOUBLE_JUMP));
		}
		return chargeUse;
	}

	@Override
	public void activate( ClassArmor armor, Hero hero, Integer target ) {
		if (target != null) {

			if (hero.rooted){
				PixelScene.shake( 1, 1f );
				return;
			}

			Ballistica route = new Ballistica(hero.pos, target, Ballistica.STOP_TARGET | Ballistica.STOP_SOLID);
			int cell = route.collisionPos;

			//can't occupy the same cell as another char, so move back one.
			int backTrace = route.dist-1;
			while (Actor.findChar( cell ) != null && cell != hero.pos) {
				cell = route.path.get(backTrace);
				backTrace--;
			}

			armor.charge -= chargeUse( hero );
			Talent.onArmorAbility(hero, chargeUse(hero));
			armor.updateQuickslot();

			final int dest = cell;
			hero.busy();
			hero.sprite.jump(hero.pos, cell, new Callback() {
				@Override
				public void call() {
					hero.move(dest);
					Dungeon.level.occupyCell(hero);
					Dungeon.observe();
					GameScene.updateFog();

					for (int i : PathFinder.NEIGHBOURS8) {
						Char mob = Actor.findChar(hero.pos + i);
						if (mob != null && mob != hero && mob.alignment != Char.Alignment.ALLY) {
							if (hero.hasTalent(Talent.BODY_SLAM)){
								int damage = Hero.heroDamageIntRange(hero.pointsInTalent(Talent.BODY_SLAM), 4*hero.pointsInTalent(Talent.BODY_SLAM));
								damage += Math.round(hero.drRoll()*0.25f*hero.pointsInTalent(Talent.BODY_SLAM));
								damage -= mob.drRoll();
								mob.damage(damage, hero, DamageTag.PHYSICAL);
							}
							if (mob.pos == hero.pos + i && hero.hasTalent(Talent.IMPACT_WAVE)){
								Ballistica trajectory = new Ballistica(mob.pos, mob.pos + i, Ballistica.MAGIC_BOLT);
								int strength = 1+hero.pointsInTalent(Talent.IMPACT_WAVE);
								WandOfBlastWave.throwChar(mob, trajectory, strength, true, true, HeroicLeap.this);
								if (Random.Int(4) < hero.pointsInTalent(Talent.IMPACT_WAVE)){
									Buff.prolong(mob, Vulnerable.class, 5f);
								}
							}
						}
					}

					WandOfBlastWave.BlastWave.blast(dest);
					PixelScene.shake(2, 0.5f);

					Invisibility.dispel();
					hero.spendAndNext(Actor.TICK);

					if (hero.buff(DoubleJumpTracker.class) != null){
						hero.buff(DoubleJumpTracker.class).detach();
					} else {
						if (hero.hasTalent(Talent.DOUBLE_JUMP)) {
							Buff.affect(hero, DoubleJumpTracker.class, 3);
						}
					}
				}
			});
		}
	}

    // Same native Ballistica and backwards occupied-cell search as the solo ability.
    // The final landing may not cross a co-op floor boundary or use a solo-only trap.
    private static int coopLanding(Hero owner,int target){
        if(Dungeon.level==null||owner.rooted||target==owner.pos||!Dungeon.level.insideMap(target)
                ||owner.fieldOfView==null||target>=owner.fieldOfView.length||!owner.fieldOfView[target])return -1;
        Ballistica route=new Ballistica(owner.pos,target,Ballistica.STOP_TARGET|Ballistica.STOP_SOLID);
        int cell=route.collisionPos,index=route.dist-1;
        while(cell!=owner.pos&&Actor.findChar(cell)!=null&&index>=0)cell=route.path.get(index--);
        return cell!=owner.pos&&!Dungeon.level.solid[cell]&&CoopFloorDriver.safeAbilityLanding(owner,cell)?cell:-1;
    }
    public static boolean canAimForCoop(Hero owner,int target){return coopLanding(owner,target)>=0;}
    public boolean useForCoop(ClassArmor armor,Hero owner,int target){
        CoopParty party=CoopParty.active();
        if(party==null||!Actor.isCurrentActor(owner)||owner.sprite!=null||owner.armorAbility!=this
                ||owner.belongings.armor!=armor||!party.canActivateArmorAbility(owner))return false;
        int dest=coopLanding(owner,target);
        if(dest<0)return false;
        float cost=chargeUse(owner);
        armor.charge-=cost;
        Talent.onArmorAbility(owner,cost);
        armor.updateQuickslot();
        owner.busy();

        // Native move invokes occupyCell itself, including any audited redirected
        // Vertigo step and movement glyph. Do not double-press the landing.
        owner.move(dest);
        ArrayList<Integer> pushes=new ArrayList<>();
        ArrayList<Integer> edges=new ArrayList<>();
        if(owner.isAlive()){
            int landing=owner.pos;
            for(int offset:PathFinder.NEIGHBOURS8){
                int cell=landing+offset;
                if(!Dungeon.level.insideMap(cell))continue;
                if(!Dungeon.level.solid[cell]){edges.add(landing);edges.add(cell);}
                Char victim=Actor.findChar(cell);
                if(victim==null||!victim.isAlive()||party.contains(victim)
                        ||!(Actor.isHostile(owner,victim)||victim instanceof Mimic&&victim.alignment==Char.Alignment.NEUTRAL))continue;
                int slam=owner.pointsInTalent(Talent.BODY_SLAM);
                if(slam>0){
                    int damage=Hero.heroDamageIntRange(owner,slam,4*slam);
                    damage+=Math.round(owner.drRoll()*0.25f*slam);
                    damage-=victim.drRoll();
                    victim.damage(damage,owner,DamageTag.PHYSICAL);
                }
                int impact=owner.pointsInTalent(Talent.IMPACT_WAVE);
                if(victim.isAlive()&&victim.pos==cell&&impact>0){
                    Ballistica trajectory=new Ballistica(cell,cell+offset,Ballistica.MAGIC_BOLT);
                    WandOfBlastWave.throwCharForHeroicLeap(owner,victim,trajectory,1+impact);
                    if(victim.isAlive()&&Random.Int(4)<impact)Buff.prolong(victim,Vulnerable.class,5f);
                    if(victim.isAlive()&&Actor.findById(victim.id())==victim&&victim.pos!=cell){
                        pushes.add(victim.id());pushes.add(cell);pushes.add(victim.pos);
                    }
                }
            }
        }
        party.refreshVision();
        party.recordWandTrace(owner,edges.stream().mapToInt(Integer::intValue).toArray(),0xFFF3D58A,
                pushes.stream().mapToInt(Integer::intValue).toArray());
        Invisibility.dispel(owner);
        owner.spendAndNext(Actor.TICK);
        if(owner.isAlive()){
            if(owner.buff(DoubleJumpTracker.class)!=null)owner.buff(DoubleJumpTracker.class).detach();
            else if(owner.hasTalent(Talent.DOUBLE_JUMP))Buff.affect(owner,DoubleJumpTracker.class,3);
        }
        return true;
    }

	public static class DoubleJumpTracker extends FlavourBuff{};

	@Override
	public int icon() {
		return HeroIcon.HEROIC_LEAP;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.BODY_SLAM, Talent.IMPACT_WAVE, Talent.DOUBLE_JUMP, Talent.HEROIC_ENERGY};
	}
}
