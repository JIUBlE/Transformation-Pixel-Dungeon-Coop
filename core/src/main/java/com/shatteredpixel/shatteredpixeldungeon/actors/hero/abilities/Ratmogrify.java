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

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RatSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.TargetHealthIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashSet;

public class Ratmogrify extends ArmorAbility {

	{
		baseChargeUse = 50f;
	}

	//this is sort of hacky, but we need it to know when to use alternate name/icon for heroic energy
	public static boolean useRatroicEnergy = false;

	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	public int targetedPos(Char user, int dst) {
		return dst;
	}

    private static ArrayList<Integer> spawnPoints(Hero hero,boolean coop){
        ArrayList<Integer> cells=new ArrayList<>();
        for(int offset:PathFinder.NEIGHBOURS8){
            int p=hero.pos+offset;
            if(coop&&(!Dungeon.level.insideMap(p)||Dungeon.level.pit[p]
                    ||Dungeon.level.traps.get(p)!=null||Dungeon.level.plants.get(p)!=null
                    ||Dungeon.level.getTransition(p)!=null))continue;
            if(Actor.findChar(p)==null&&Dungeon.level.passable[p])cells.add(p);
        }
        return cells;
    }

    public static boolean canAimForCoop(Hero owner,int target){
        CoopParty party=CoopParty.active();
        if(party==null||!party.contains(owner)||Dungeon.level==null||!Dungeon.level.insideMap(target)
                ||owner.fieldOfView==null||target>=owner.fieldOfView.length||!owner.fieldOfView[target])return false;
        Char ch=Actor.findChar(target);
        if(ch==owner)return owner.hasTalent(Talent.RATFORCEMENTS)&&!spawnPoints(owner,true).isEmpty();
        if(!(ch instanceof Mob)||ch.alignment!=Char.Alignment.ENEMY||!ch.isAlive()||ch.rejectsAttackDelivery(owner)
                ||Char.hasProp(ch,Char.Property.BOSS)||Char.hasProp(ch,Char.Property.MINIBOSS)
                ||Char.hasProp(ch,Char.Property.IMMOVABLE))return false;
        if(ch instanceof TransmogRat)return !((TransmogRat)ch).allied&&owner.hasTalent(Talent.RATLOMACY);
        if(!Dungeon.level.passable[target]||Dungeon.level.pit[target]||Dungeon.level.traps.get(target)!=null
                ||Dungeon.level.plants.get(target)!=null||Dungeon.level.getTransition(target)!=null)return false;
        // Admit ordinary audited native templates, not special encounters with
        // hidden dependent actors, scripted phases or custom death callbacks.
        Class<?> type=ch.getClass();
        return type==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Crab.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bat.class;
    }

    public boolean useForCoop(ClassArmor armor,Hero owner,int target){
        CoopParty party=CoopParty.active();
        if(party==null||!Actor.isCurrentActor(owner)||owner.sprite!=null||owner.armorAbility!=this
                ||owner.belongings.armor!=armor||!party.canActivateArmorAbility(owner)||!canAimForCoop(owner,target))return false;
        activate(armor,owner,target);
        return true;
    }

	@Override
	protected void activate(ClassArmor armor, Hero hero, Integer target) {

		if (target == null){
			return;
		}

        CoopParty party=CoopParty.active();
        boolean coop=party!=null;
        if(coop&&!canAimForCoop(hero,target))return;
		Char ch = Actor.findChar(target);

		if (ch == null || !(coop?hero.fieldOfView[target]:Dungeon.level.heroFOV[target])) {
			GLog.w(Messages.get(this, "no_target"));
			return;
		} else if (ch == hero){
			if (!hero.hasTalent(Talent.RATFORCEMENTS)){
				GLog.w(Messages.get(this, "self_target"));
				return;
			} else {
				ArrayList<Integer> spawnPoints = spawnPoints(hero,coop);

				int ratsToSpawn = hero.pointsInTalent(Talent.RATFORCEMENTS);

				while (ratsToSpawn > 0 && spawnPoints.size() > 0) {
					int index = Random.index( spawnPoints );

					Rat rat = coop?new ReinforcementRat(hero):new Rat();
					rat.alignment = Char.Alignment.ALLY;
					rat.state = rat.HUNTING;
					Buff.affect(rat, AscensionChallenge.AscensionBuffBlocker.class);
                    if(coop){
                        rat.pos=spawnPoints.get(index);
                        GameScene.add(rat);
                        Dungeon.level.occupyCell(rat);
                    }else{
					    GameScene.add( rat );
					    ScrollOfTeleportation.appear( rat, spawnPoints.get( index ) );
                    }

					spawnPoints.remove( index );
					ratsToSpawn--;
				}

			}
		} else if (ch.alignment != Char.Alignment.ENEMY || !(ch instanceof Mob) || ch instanceof Rat){
			GLog.w(Messages.get(this, "cant_transform"));
			return;
		} else if (ch instanceof TransmogRat){
			if (((TransmogRat) ch).allied || !hero.hasTalent(Talent.RATLOMACY)){
				GLog.w(Messages.get(this, "cant_transform"));
				return;
			} else {
				((TransmogRat) ch).makeAlly();
                if(coop)((TransmogRat)ch).allyOwnerId=hero.id();
				if(ch.sprite!=null)ch.sprite.emitter().start(Speck.factory(Speck.HEART), 0.2f, 5);
				Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
				if (hero.pointsInTalent(Talent.RATLOMACY) > 1){
					Buff.affect(ch, Adrenaline.class, 2*(hero.pointsInTalent(Talent.RATLOMACY)-1));
				}
			}
		} else if (Char.hasProp(ch, Char.Property.MINIBOSS) || Char.hasProp(ch, Char.Property.BOSS)){
			GLog.w(Messages.get(this, "too_strong"));
			return;
		} else {
			TransmogRat rat = new TransmogRat();
			rat.setup((Mob)ch);
            if(coop)rat.transformerId=hero.id();
			rat.pos = ch.pos;

			//preserve some buffs
			HashSet<Buff> persistentBuffs = new HashSet<>();
			for (Buff b : ch.buffs()){
				if (b.revivePersists){
					persistentBuffs.add(b);
				}
			}

			Actor.remove( ch );
			if(ch.sprite!=null)ch.sprite.killAndErase();
			Dungeon.level.mobs.remove(ch);

			for (Buff b : persistentBuffs){
				ch.add(b);
			}

			GameScene.add(rat);

            if(!coop){
			    TargetHealthIndicator.instance.target(null);
			    CellEmitter.get(rat.pos).burst(Speck.factory(Speck.WOOL), 4);
            }
			Sample.INSTANCE.play(Assets.Sounds.PUFF);

			//for rare cases where a buff was keeping a mob alive (e.g. gnoll brute rage)
			if (!rat.isAlive()){
				rat.die(this);
			} else {
				Dungeon.level.occupyCell(rat);
			}
		}

		armor.charge -= chargeUse(hero);
		Talent.onArmorAbility(hero, chargeUse(hero));
		armor.updateQuickslot();
        if(coop){
            Invisibility.dispelForActor(hero);
            party.recordWandTrace(hero,new int[]{hero.pos,target},0xFFF3D58A);
            party.refreshVision();
        }else Invisibility.dispel();
		hero.spendAndNext(Actor.TICK);

	}

	@Override
	public int icon() {
		return HeroIcon.RATMOGRIFY;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{ Talent.RATSISTANCE, Talent.RATLOMACY, Talent.RATFORCEMENTS, Talent.HEROIC_ENERGY};
	}

    private static Hero heroById(int ownerId){
        CoopParty party=CoopParty.active();
        if(party!=null&&ownerId>0)for(Hero h:party.heroes())if(h.id()==ownerId)return h;
        return null;
    }

    /**
     * Original SUMMON_FOLLOWER chooses a random Monk/Warlock for each free
     * square. In co-op each actual actor retains the caster's identity and
     * uses the native class's AI, stats and attack timings. Like the vanilla
     * non-intelligent allies, both stay on the floor where they were summoned.
     */
    public static void summonFollowersForCoop(Hero owner){
        CoopParty party=CoopParty.active();
        if(party==null||!party.contains(owner)||!Actor.isCurrentActor(owner))return;
        ArrayList<Integer> cells=spawnPoints(owner,true);
        int remaining=owner.pointsInTalent(Talent.SUMMON_FOLLOWER);
        while(remaining>0&&!cells.isEmpty()){
            int index=Random.index(cells),cell=cells.remove(index);
            Mob follower=Random.Int(2)==0?new MonkFollower(owner):new WarlockFollower(owner);
            // No conversion reward: this is a newly summoned native ally.
            Buff.affect(follower,ScrollOfSirensSong.Enthralled.class);
            if(follower.alignment!=Char.Alignment.ALLY)throw new IllegalStateException("Follower conversion failed");
            follower.state=follower.HUNTING;
            follower.pos=cell;
            GameScene.add(follower);
            Dungeon.level.occupyCell(follower);
            remaining--;
        }
    }

    public static class MonkFollower extends Monk implements CoopParty.OwnedSummon,AllyBuff.NoConversionRewards {
        private int ownerId;
        public MonkFollower(){}
        public MonkFollower(Hero owner){ownerId=owner.id();}
        @Override public Char summonOwner(){return heroById(ownerId);}
        @Override public void storeInBundle(Bundle b){super.storeInBundle(b);b.put("coop_follower_owner",ownerId);}
        @Override public void restoreFromBundle(Bundle b){super.restoreFromBundle(b);ownerId=b.getInt("coop_follower_owner");}
    }

    public static class WarlockFollower extends Warlock implements CoopParty.OwnedSummon,AllyBuff.NoConversionRewards {
        private int ownerId;
        public WarlockFollower(){}
        public WarlockFollower(Hero owner){ownerId=owner.id();}
        @Override public Char summonOwner(){return heroById(ownerId);}
        @Override public void storeInBundle(Bundle b){super.storeInBundle(b);b.put("coop_follower_owner",ownerId);}
        @Override public void restoreFromBundle(Bundle b){super.restoreFromBundle(b);ownerId=b.getInt("coop_follower_owner");}
    }

    /** Native Rat behavior; only the caster attribution is additional. */
    public static class ReinforcementRat extends Rat implements CoopParty.OwnedSummon {
        private int ownerId;
        public ReinforcementRat(){}
        public ReinforcementRat(Hero owner){ownerId=owner.id();}
        @Override public Char summonOwner(){return heroById(ownerId);}
        @Override public void storeInBundle(Bundle b){super.storeInBundle(b);b.put("coop_rat_owner",ownerId);}
        @Override public void restoreFromBundle(Bundle b){super.restoreFromBundle(b);ownerId=b.getInt("coop_rat_owner");}
    }

	public static class TransmogRat extends Mob implements CoopParty.OwnedSummon {

		{
			spriteClass = RatSprite.class;

			//always false, as we derive stats from what we are transmogging from (which was already added)
			firstAdded = false;
		}

		private Mob original;
		private boolean allied;
        private int transformerId,allyOwnerId;
        public Hero transformer(){return heroById(transformerId);}
        @Override public Char summonOwner(){return allied?heroById(allyOwnerId):null;}
        public float remainingTransformation(){return timeLeft;}

		public void setup(Mob original) {
			this.original = original;
			original.clearTime();

			HP = original.HP;
			HT = original.HT;

			defenseSkill = original.defenseSkill;

			EXP = original.EXP;
			maxLvl = original.maxLvl;

			if (original.state == original.SLEEPING) {
				state = SLEEPING;
			} else if (original.state == original.HUNTING) {
				state = HUNTING;
			} else {
				state = WANDERING;
			}

		}

		public Mob getOriginal(){
			if (original != null) {
				original.HP = HP;
				original.pos = pos;
			}
			return original;
		}

		private float timeLeft = 6f;

		@Override
		protected boolean act() {
			if (timeLeft <= 0){
				Mob original = getOriginal();
				this.original = null;
				if(CoopParty.active()!=null){
                    // Expiry is a replacement, not a kill or free XP event.
                    // The dormant native actor carries its pre-polymorph time
                    // debt relative to the turn on which it was removed.
                    destroyWithoutRewards();
                    GameScene.add(original);
                    CoopParty.active().refreshVision();
                    return true;
                }
				//original.clearTime();
				GameScene.add(original);

				EXP = 0;
				destroy();
				sprite.killAndErase();
				CellEmitter.get(original.pos).burst(Speck.factory(Speck.WOOL), 4);
				Sample.INSTANCE.play(Assets.Sounds.PUFF);
				return true;
			} else {
				return super.act();
			}
		}

		@Override
		protected void spend(float time) {
			if (!allied) timeLeft -= time;
			super.spend(time);
		}

		public void makeAlly() {
			allied = true;
			alignment = Alignment.ALLY;
			timeLeft = Float.POSITIVE_INFINITY;
			Bestiary.setSeen(original.getClass());
			Bestiary.countEncounter(original.getClass());
		}

		public int attackSkill(Char target) {
			return original.attackSkill(target);
		}

		public int drRoll() {
			return original.drRoll();
		}

		@Override
		public int damageRoll() {
			int damage = original.damageRoll();
			Hero owner=CoopParty.active()==null?Dungeon.hero:transformer();
			if (!allied && owner!=null&&owner.hasTalent(Talent.RATSISTANCE)){
				damage *= Math.pow(0.9f, owner.pointsInTalent(Talent.RATSISTANCE));
			}
			return damage;
		}

		@Override
		public float attackDelay() {
			return original.attackDelay();
		}

		@Override
		public boolean isWarBattleMinion() {
			return super.isWarBattleMinion() || (original != null && original.isWarBattleMinion());
		}

		@Override
		public void rollToDropLoot() {
			resolveOriginalLoot();
		}

		@Override
		protected void dropCarriedItem() {
			resolveOriginalLoot();
		}

		private void resolveOriginalLoot() {
			if (original == null) return;
			original.pos = pos;
			original.resolveLootDrops();
		}

		@Override
		public void destroy() {
			super.destroy();
			if (alignment == Alignment.ENEMY && original != null) {
				Bestiary.setSeen(original.getClass());
				Bestiary.countEncounter(original.getClass());
			}
			if (original instanceof Statue){
				Notes.remove( original.landmark() );
			}
		}

		@Override
		public String name() {
			return Messages.get(this, "name", original.name());
		}

		{
			immunities.add(AllyBuff.class);
		}

		private static final String ORIGINAL = "original";
		private static final String ALLIED = "allied";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(ORIGINAL, original);
			bundle.put(ALLIED, allied);
            if(!allied)bundle.put("rat_time_left",timeLeft);
            bundle.put("coop_transformer",transformerId);
            bundle.put("coop_rat_owner",allyOwnerId);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);

			original = (Mob) bundle.get(ORIGINAL);
			defenseSkill = original.defenseSkill;
			EXP = original.EXP;

			allied = bundle.getBoolean(ALLIED);
			if (allied) {alignment = Alignment.ALLY;timeLeft=Float.POSITIVE_INFINITY;}
            else if(bundle.contains("rat_time_left"))timeLeft=bundle.getFloat("rat_time_left");
            transformerId=bundle.getInt("coop_transformer");
            allyOwnerId=bundle.getInt("coop_rat_owner");
		}
	}
}
