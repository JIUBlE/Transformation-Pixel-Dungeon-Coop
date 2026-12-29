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

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Shuriken;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ConeAOE;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashSet;

public class SpectralBlades extends ArmorAbility {

	{
		baseChargeUse = 25f;
	}

	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void activate(ClassArmor armor, Hero hero, Integer target) {
		if (target == null){
			return;
		}

		if (Actor.findChar(target) == hero){
			GLog.w(Messages.get(this, "self_target"));
			return;
		}

		Ballistica b = new Ballistica(hero.pos, target, Ballistica.WONT_STOP);
		final HashSet<Char> targets = new HashSet<>();

		Char enemy = findChar(b, hero, 2*hero.pointsInTalent(Talent.PROJECTING_BLADES), targets);

		if (enemy == null || !hero.fieldOfView[enemy.pos]){
			GLog.w(Messages.get(this, "no_target"));
			return;
		}

		targets.add(enemy);

		if (hero.hasTalent(Talent.FAN_OF_BLADES)){
			ConeAOE cone = new ConeAOE(b, 30*hero.pointsInTalent(Talent.FAN_OF_BLADES));
			for (Ballistica ray : cone.rays){
				Char toAdd = findChar(ray, hero, 2*hero.pointsInTalent(Talent.PROJECTING_BLADES), targets);
				if (toAdd != null && hero.fieldOfView[toAdd.pos]){
					targets.add(toAdd);
				}
			}
			while (targets.size() > 1 + hero.pointsInTalent(Talent.FAN_OF_BLADES)){
				Char furthest = null;
				for (Char ch : targets){
					if (furthest == null){
						furthest = ch;
					} else if (Dungeon.level.trueDistance(enemy.pos, ch.pos) >
							Dungeon.level.trueDistance(enemy.pos, furthest.pos)){
						furthest = ch;
					}
				}
				targets.remove(furthest);
			}
		}

		armor.charge -= chargeUse(hero);
		Talent.onArmorAbility(hero, chargeUse(hero));
		Item.updateQuickslot();

		Item proto = new Shuriken();

		final HashSet<Callback> callbacks = new HashSet<>();

		for (Char ch : targets) {
			Callback callback = new Callback() {
				@Override
				public void call() {
					float dmgMulti = ch == enemy ? 1f : 0.5f;
					float accmulti = 1f + 0.25f*hero.pointsInTalent(Talent.PROJECTING_BLADES);
					if (hero.hasTalent(Talent.SPIRIT_BLADES)){
						Buff.affect(hero, Talent.SpiritBladesTracker.class, 0f);
					}
					hero.attack( ch, dmgMulti, 0, accmulti );
					callbacks.remove( this );
					if (callbacks.isEmpty()) {
						Invisibility.dispel();
						hero.spendAndNext( hero.attackDelay() );
					}
				}
			};

			MissileSprite m = ((MissileSprite)hero.sprite.parent.recycle( MissileSprite.class ));
			m.reset( hero.sprite, ch.pos, proto, callback );
			m.hardlight(0.6f, 1f, 1f);
			m.alpha(0.8f);

			callbacks.add( callback );
		}

		hero.sprite.zap( enemy.pos );
		hero.busy();
	}

    /** Same native ray, wall allowance and cone as the solo skill. The server
     * resolves callbacks synchronously in deterministic order and never aims
     * using the teammate's shared discovery mask. */
    private static Char findCoopChar(Ballistica path,Hero owner,int walls,HashSet<Char> selected){
        for(int cell:path.path){
            Char ch=Actor.findChar(cell);
            if(ch!=null){
                if(ch==owner||selected.contains(ch))continue;
                if(CoopParty.attackTarget(owner,ch)||ch instanceof Mimic&&ch.alignment==Char.Alignment.NEUTRAL){
                    return ch.isAlive()&&ch.invisible==0&&!WarCommander.protects(ch)?ch:null;
                }
                // Friendly bodies and other allies are transparent as in the
                // original; a neutral non-combat NPC is never an attack target.
                if(ch.alignment==Char.Alignment.ALLY)continue;
                return null;
            }
            if(Dungeon.level.solid[cell]&&--walls<0)return null;
        }
        return null;
    }

    private static ArrayList<Char> coopTargets(Hero owner,int cell){
        ArrayList<Char> result=new ArrayList<>();
        CoopParty party=CoopParty.active();
        if(party==null||!party.contains(owner)||owner.heroClass!=HeroClass.HUNTRESS
                ||Dungeon.level==null||!Dungeon.level.insideMap(cell)||cell==owner.pos
                ||owner.fieldOfView==null||!owner.fieldOfView[cell])return result;
        Char aimed=Actor.findChar(cell);
        if(aimed instanceof Hero&&!party.friendlyTarget(owner,aimed))return result;
        if(owner.pointsInTalent(Talent.SPIRIT_BLADES)>0){
            SpiritBow bow=owner.belongings.getItem(SpiritBow.class);
            if(bow!=null&&!bow.coopAimAllowed(owner))return result;
        }
        Ballistica b=new Ballistica(owner.pos,cell,Ballistica.WONT_STOP);
        int walls=2*owner.pointsInTalent(Talent.PROJECTING_BLADES);
        HashSet<Char> selected=new HashSet<>();
        Char primary=findCoopChar(b,owner,walls,selected);
        if(primary==null||!owner.fieldOfView[primary.pos])return result;
        selected.add(primary);
        int fan=owner.pointsInTalent(Talent.FAN_OF_BLADES);
        if(fan>0){
            ConeAOE cone=new ConeAOE(b,30*fan);
            for(Ballistica ray:cone.rays){
                Char more=findCoopChar(ray,owner,walls,selected);
                if(more!=null&&owner.fieldOfView[more.pos])selected.add(more);
            }
        }
        selected.remove(primary);
        result.addAll(selected);
        result.sort(java.util.Comparator.<Char>comparingDouble(ch->Dungeon.level.trueDistance(primary.pos,ch.pos)).thenComparingInt(Char::id));
        while(result.size()>fan)result.remove(result.size()-1);
        result.add(0,primary);
        return result;
    }
    public static boolean canAimForCoop(Hero owner,int cell){return !coopTargets(owner,cell).isEmpty();}

    public boolean useForCoop(ClassArmor armor,Hero owner,int cell){
        CoopParty party=CoopParty.active();
        if(party==null||!Actor.isCurrentActor(owner)||owner.sprite!=null||owner.armorAbility!=this
                ||owner.belongings.armor!=armor||!party.canActivateArmorAbility(owner))return false;
        ArrayList<Char> selected=coopTargets(owner,cell);
        if(selected.isEmpty())return false;
        float cost=chargeUse(owner);
        armor.charge-=cost;
        Talent.onArmorAbility(owner,cost);
        Item.updateQuickslot();
        owner.busy();
        int[] edges=new int[selected.size()*2];
        int i=0;
        for(Char target:selected){
            edges[i++]=owner.pos;
            edges[i++]=target.pos;
        }
        party.recordWandTrace(owner,edges,0xFF99FFFF);
        // This uses the original melee attack and its equipment/talent procs,
        // NOT an arbitrary fixed damage package. The original callback spends
        // one actual attackDelay after all blades, even when an attack misses.
        for(int index=0;index<selected.size();index++){
            Char target=selected.get(index);
            if(!owner.isAlive()||party.incapacitated(owner))break;
            if(!target.isAlive()||party.incapacitated(target)||Actor.findById(target.id())!=target
                    ||party.blocksFriendlyEffect(owner,target))continue;
            if(owner.hasTalent(Talent.SPIRIT_BLADES))Buff.affect(owner,Talent.SpiritBladesTracker.class,0f);
            owner.attack(target,index==0?1f:.5f,0f,1f+.25f*owner.pointsInTalent(Talent.PROJECTING_BLADES));
        }
        Invisibility.dispel(owner);
        party.refreshVision();
        owner.spendAndNext(owner.attackDelay());
        return true;
    }

	private Char findChar(Ballistica path, Hero hero, int wallPenetration, HashSet<Char> existingTargets){
		for (int cell : path.path){
			Char ch = Actor.findChar(cell);
			if (ch != null){
				if (ch == hero || existingTargets.contains(ch) || ch.alignment == Char.Alignment.ALLY){
					continue;
				} else {
					return ch;
				}
			}
			if (Dungeon.level.solid[cell]){
				wallPenetration--;
				if (wallPenetration < 0){
					return null;
				}
			}
		}
		return null;
	}

	@Override
	public int icon() {
		return HeroIcon.SPECTRAL_BLADES;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.FAN_OF_BLADES, Talent.PROJECTING_BLADES, Talent.SPIRIT_BLADES, Talent.HEROIC_ENERGY};
	}
}
