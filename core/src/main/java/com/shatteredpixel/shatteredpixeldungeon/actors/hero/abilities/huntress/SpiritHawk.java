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

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShaftParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.Bundle;
import com.watabou.utils.GameMath;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class SpiritHawk extends ArmorAbility {

	@Override
	public String targetingPrompt() {
		if (getHawk() == null) {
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
		if (CoopParty.active()==null?getHawk()==null:coopHawkId<0) {
			return super.chargeUse(hero);
		} else {
			return 0;
		}
	}

    // Owner identity and binding persist independently from the solo global hero.
    private int coopHawkId=-1;
    private static SpiritHawk ability(Hero h){
        return h!=null&&h.heroClass==com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.HUNTRESS
            &&h.armorAbility instanceof SpiritHawk?(SpiritHawk)h.armorAbility:null;
    }
    public static HawkAlly coopHawk(Hero owner){
        SpiritHawk a=ability(owner);
        if(a==null||CoopParty.active()==null||!CoopParty.active().contains(owner)||Dungeon.level==null||a.coopHawkId<0)return null;
        Actor actor=Actor.findById(a.coopHawkId);
        return actor instanceof HawkAlly&&actor.getClass()==HawkAlly.class&&Dungeon.level.mobs.contains(actor)
                &&((HawkAlly)actor).summonOwner()==owner&&((HawkAlly)actor).isAlive()
                &&((HawkAlly)actor).alignment==Char.Alignment.ALLY?(HawkAlly)actor:null;
    }
    public static boolean hasCoopHawk(Hero owner){return coopHawk(owner)!=null;}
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
        SpiritHawk a=ability(owner);
        return a!=null&&(hasCoopHawk(owner)||a.coopHawkId<0&&!spawnCells(owner).isEmpty());
    }
    public static boolean canAimForCoop(Hero owner,int cell){
        if(!hasCoopHawk(owner)||!Dungeon.level.insideMap(cell)||owner.fieldOfView==null||!owner.fieldOfView[cell])return false;
        Char target=Actor.findChar(cell);
        if(target==owner)return true;
        if(target!=null)return target.isAlive()&&target.invisible==0&&!(target instanceof Hero)
                &&(target.alignment==Char.Alignment.ENEMY||target.alignment==Char.Alignment.ALLY);
        return (Dungeon.level.passable[cell]||Dungeon.level.avoid[cell])&&!Dungeon.level.solid[cell]
                &&Dungeon.level.getTransition(cell)==null&&Dungeon.level.traps.get(cell)==null;
    }
    public boolean useForCoop(ClassArmor armor,Hero owner,int target){
        CoopParty party=CoopParty.active();
        if(party==null||!party.contains(owner)||!Actor.isCurrentActor(owner)||owner.sprite!=null
                ||owner.armorAbility!=this||owner.belongings.armor!=armor||!party.canActivateArmorAbility(owner))return false;
        HawkAlly ally=coopHawk(owner);
        if(ally!=null){
            if(!canAimForCoop(owner,target))return false;
            ally.directTocell(target);owner.commitCoopInstantAction();owner.next();return true;
        }
        if(target!=-1||coopHawkId>=0)return false;
        ArrayList<Integer> cells=spawnCells(owner);
        if(cells.isEmpty())return false;
        float cost=chargeUse(owner);
        armor.charge-=cost;Talent.onArmorAbility(owner,cost);armor.updateQuickslot();
        ally=new HawkAlly();ally.coopOwnerId=owner.id();ally.updateOwnerStats();
        ally.pos=Random.element(cells);
        Dungeon.level.mobs.add(ally);Actor.add(ally);coopHawkId=ally.id();
        Dungeon.level.occupyCell(ally);party.refreshVision();
        Invisibility.dispel(owner);owner.spendAndNext(Actor.TICK);return true;
    }
    @Override public void storeInBundle(Bundle bundle){
        super.storeInBundle(bundle);if(coopHawkId>0)bundle.put("coop_hawk_id",coopHawkId);
    }
    @Override public void restoreFromBundle(Bundle bundle){
        super.restoreFromBundle(bundle);coopHawkId=bundle.contains("coop_hawk_id")?bundle.getInt("coop_hawk_id"):-1;
    }
    public static void validateRestored(Iterable<Level> floors,Hero first,Hero second){
        java.util.HashSet<Integer> found=new java.util.HashSet<>();
        for(Level floor:floors)for(Mob mob:floor.mobs)if(mob instanceof HawkAlly){
            HawkAlly a=(HawkAlly)mob;
            Hero owner=a.coopOwnerId==first.id()?first:a.coopOwnerId==second.id()?second:null;
            SpiritHawk ability=ability(owner);
            if(a.getClass()!=HawkAlly.class||ability==null||ability.coopHawkId!=a.id()||!a.isAlive()
                    ||a.alignment!=Char.Alignment.ALLY||!floor.insideMap(a.pos)||!Float.isFinite(a.timeRemaining)
                    ||a.timeRemaining>100f||a.dodgesUsed<0||a.dodgesUsed>8||!found.add(a.id()))
                throw new IllegalArgumentException("Invalid saved native spirit hawk");
        }
        for(Hero owner:new Hero[]{first,second}){
            SpiritHawk ability=ability(owner);
            if(ability!=null&&ability.coopHawkId!=-1&&!found.contains(ability.coopHawkId))
                throw new IllegalArgumentException("Invalid saved spirit hawk binding");
        }
    }

	@Override
	protected void activate(ClassArmor armor, Hero hero, Integer target) {
		HawkAlly ally = getHawk();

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
				if (Actor.findChar(p) == null && (Dungeon.level.passable[p] || Dungeon.level.avoid[p])) {
					spawnPoints.add(p);
				}
			}

			if (!spawnPoints.isEmpty()){
				armor.charge -= chargeUse(hero);
				Talent.onArmorAbility(hero, chargeUse(hero));
				armor.updateQuickslot();

				ally = new HawkAlly();
				ally.pos = Random.element(spawnPoints);
				GameScene.add(ally);

				ScrollOfTeleportation.appear(ally, ally.pos);
				Dungeon.observe();

				Invisibility.dispel();
				hero.spendAndNext(Actor.TICK);

			} else {
				GLog.w(Messages.get(this, "no_space"));
			}
		}

	}

	@Override
	public int icon() {
		return HeroIcon.SPIRIT_HAWK;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.EAGLE_EYE, Talent.GO_FOR_THE_EYES, Talent.SWIFT_SPIRIT, Talent.HEROIC_ENERGY};
	}

	private static HawkAlly getHawk(){
		for (Char ch : Actor.chars()){
			if (ch instanceof HawkAlly){
				return (HawkAlly) ch;
			}
		}
		return null;
	}

	public static class HawkAlly extends DirectableAlly implements CoopParty.OwnedSummon {
        private int coopOwnerId=-1;
        @Override public Char summonOwner(){
            CoopParty party=CoopParty.active();
            if(party!=null&&coopOwnerId>0)for(Hero h:party.heroes())if(h.id()==coopOwnerId)return h;
            return null;
        }
        @Override protected Hero directorHero(){return CoopParty.active()==null?Dungeon.hero:(Hero)summonOwner();}
        @Override protected boolean hasPrivateDirectorVision(){return true;}
        public int eagleEyeRank(){Hero h=directorHero();return h==null?0:h.pointsInTalent(Talent.EAGLE_EYE);}
        public float remainingTime(){return timeRemaining;}
        public int usedDodges(){return dodgesUsed;}
        public boolean movingToOwner(){return movingToHeroPos;}
        public void updateOwnerStats(){
            Hero h=directorHero();
            if(h!=null){viewDistance=6+h.pointsInTalent(Talent.EAGLE_EYE);baseSpeed=2f+h.pointsInTalent(Talent.SWIFT_SPIRIT)/2f;}
        }
        private void unbind(){
            SpiritHawk a=ability((Hero)summonOwner());
            if(a!=null&&a.coopHawkId==id())a.coopHawkId=-1;
        }
        @Override public void destroyWithoutRewards(){super.destroyWithoutRewards();if(!Dungeon.level.mobs.contains(this))unbind();}


		{
			spriteClass = HawkSprite.class;

			HP = HT = 10;
			defenseSkill = 60;

			flying = true;
			if (CoopParty.active()==null&&Dungeon.hero != null) {

				viewDistance = (int) GameMath.gate(6, 6 + Dungeon.hero.pointsInTalent(Talent.EAGLE_EYE), 8);
				baseSpeed = 2f + Dungeon.hero.pointsInTalent(Talent.SWIFT_SPIRIT) / 2f;
			} else {
				viewDistance = 3;

			}
			attacksAutomatically = false;

			immunities.addAll(new BlobImmunity().immunities());
			immunities.add(AllyBuff.class);
		}

		@Override
		public int attackSkill(Char target) {
			return 60;
		}

		private int dodgesUsed = 0;
		private float timeRemaining = 100f;

		@Override
		public int defenseSkill(Char enemy) {
			Hero owner=directorHero();
            if (owner!=null&&owner.hasTalent(Talent.SWIFT_SPIRIT) &&
					dodgesUsed < 2*owner.pointsInTalent(Talent.SWIFT_SPIRIT)) {
				dodgesUsed++;
				return Char.INFINITE_EVASION;
			}
			return super.defenseSkill(enemy);
		}

		@Override
		public int damageRoll() {
			return Random.NormalIntRange(5, 10);
		}

		@Override
		public int attackProc(Char enemy, int damage, DamageTag... damageTags) {
			damage = super.attackProc(enemy, damage, damageTags);
			Hero owner=directorHero();
            switch (owner==null?0:owner.pointsInTalent(Talent.GO_FOR_THE_EYES)){
				case 1:
					Buff.prolong( enemy, Blindness.class, 2);
					break;
				case 2:
					Buff.prolong( enemy, Blindness.class, 5);
					break;
				case 3:
					Buff.prolong( enemy, Blindness.class, 5);
					Buff.prolong( enemy, Cripple.class, 2);
					break;
				case 4:
					Buff.prolong( enemy, Blindness.class, 5);
					Buff.prolong( enemy, Cripple.class, 5);
					break;
				default:
					//do nothing
			}

			return damage;
		}

		@Override
		protected boolean act() {
			if (timeRemaining <= 0){
				Hero owner=directorHero();
                die(null);
				if(owner!=null)owner.interrupt();
				return true;
			}
			updateOwnerStats();
			boolean result = super.act();
			Dungeon.level.updateFieldOfView( this, fieldOfView );
            if(CoopParty.active()!=null)CoopParty.active().refreshVision();
			else GameScene.updateFog(pos, viewDistance+(int)Math.ceil(speed()));
			return result;
		}

		@Override
		public void die(Object cause) {
			flying = false;
			super.die(cause);
		}

		@Override
		protected void spend(float time) {
			super.spend(time);
			timeRemaining -= time;
		}

		@Override
		public void destroy() {
			unbind();super.destroy();
			Dungeon.observe();
			if(CoopParty.active()==null)GameScene.updateFog();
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
		public String description() {
			String message = Messages.get(this, "desc", (int)timeRemaining);
			if (Actor.chars().contains(this)){
				message += "\n\n" + Messages.get(this, "desc_remaining", (int)timeRemaining);
				Hero owner=directorHero();
                if (owner!=null&&dodgesUsed < 2*owner.pointsInTalent(Talent.SWIFT_SPIRIT)){
					message += "\n" + Messages.get(this, "desc_dodges", (2*owner.pointsInTalent(Talent.SWIFT_SPIRIT) - dodgesUsed));
				}
			}
			return message;
		}

		private static final String DODGES_USED     = "dodges_used";
		private static final String TIME_REMAINING  = "time_remaining";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(DODGES_USED, dodgesUsed);
			bundle.put(TIME_REMAINING, timeRemaining);
            if(coopOwnerId>0)bundle.put("coop_owner_id",coopOwnerId);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			dodgesUsed = bundle.getInt(DODGES_USED);
			timeRemaining = bundle.getFloat(TIME_REMAINING);
            coopOwnerId=bundle.contains("coop_owner_id")?bundle.getInt("coop_owner_id"):-1;
		}
	}

	public static class HawkSprite extends MobSprite {

		public HawkSprite() {
			super();

			texture( Assets.Sprites.SPIRIT_HAWK );

			TextureFilm frames = new TextureFilm( texture, 15, 15 );

			int c = 0;

			idle = new Animation( 6, true );
			idle.frames( frames, 0, 1 );

			run = new Animation( 8, true );
			run.frames( frames, 0, 1 );

			attack = new Animation( 12, false );
			attack.frames( frames, 2, 3, 0, 1 );

			die = new Animation( 12, false );
			die.frames( frames, 4, 5, 6 );

			play( idle );
		}

		@Override
		public int blood() {
			return 0xFF00FFFF;
		}

		@Override
		public void die() {
			super.die();
			emitter().start( ShaftParticle.FACTORY, 0.3f, 4 );
			emitter().start( Speck.factory( Speck.LIGHT ), 0.2f, 3 );
		}
	}
}
