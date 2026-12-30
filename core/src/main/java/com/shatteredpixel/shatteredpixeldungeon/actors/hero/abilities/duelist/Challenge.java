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

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopFloorDriver;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class Challenge extends ArmorAbility {

	{
		baseChargeUse = 35;
	}

	@Override
	public int icon() {
		return HeroIcon.CHALLENGE;
	}

	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	public int targetedPos(Char user, int dst) {
		return dst;
	}

	@Override
	public float chargeUse( Hero hero ) {
		float chargeUse = super.chargeUse(hero);
		if (hero.buff(EliminationMatchTracker.class) != null){
			//reduced charge use by 16%/30%/41%/50%
			chargeUse *= Math.pow(0.84, hero.pointsInTalent(Talent.ELIMINATION_MATCH));
		}
		return chargeUse;
	}

	@Override
	protected void activate(ClassArmor armor, Hero hero, Integer target) {
		if (target == null){
			return;
		}

		Char targetCh = Actor.findChar(target);
		if (targetCh == null || !Dungeon.level.heroFOV[target]){
			GLog.w(Messages.get(this, "no_target"));
			return;
		}

		if (hero.buff(DuelParticipant.class) != null){
			GLog.w(Messages.get(this, "already_dueling"));
			return;
		}

		if (targetCh.alignment != Char.Alignment.ENEMY
				&& !(targetCh instanceof Mimic && targetCh.alignment == Char.Alignment.NEUTRAL)){
			GLog.w(Messages.get(this, "ally_target"));
			return;
		}

		boolean[] passable = BArray.or(Dungeon.level.passable, Dungeon.level.avoid, null);
		for (Char c : Actor.chars()) {
			if (c != hero) passable[c.pos] = false;
		}
		PathFinder.buildDistanceMap(targetCh.pos, passable);
		int[] reachable = PathFinder.distance.clone();

		int blinkpos = hero.pos;
		if (hero.hasTalent(Talent.CLOSE_THE_GAP) && !hero.rooted){

			int blinkrange = 1 + hero.pointsInTalent(Talent.CLOSE_THE_GAP);
			PathFinder.buildDistanceMap(hero.pos, BArray.or(Dungeon.level.passable, Dungeon.level.avoid, null), blinkrange);

			for (int i = 0; i < PathFinder.distance.length; i++){
				if (PathFinder.distance[i] == Integer.MAX_VALUE
						|| reachable[i] == Integer.MAX_VALUE
						|| (!Dungeon.level.passable[i] && !(hero.flying && Dungeon.level.avoid[i]))
						|| i == targetCh.pos){
					continue;
				}

				if (Dungeon.level.distance(i, targetCh.pos) < Dungeon.level.distance(blinkpos, targetCh.pos)){
					blinkpos = i;
				} else if (Dungeon.level.distance(i, targetCh.pos) == Dungeon.level.distance(blinkpos, targetCh.pos)){
					if (Dungeon.level.trueDistance(i, hero.pos) < Dungeon.level.trueDistance(blinkpos, hero.pos)){
						blinkpos = i;
					}
				}
			}
		}

		if (reachable[blinkpos] == Integer.MAX_VALUE){
			GLog.w(Messages.get(this, "unreachable_target"));
			if (hero.rooted) PixelScene.shake( 1, 1f );
			return;
		}

		if (Dungeon.level.distance(blinkpos, targetCh.pos) > 5){
			GLog.w(Messages.get(this, "distant_target"));
			if (hero.rooted) PixelScene.shake( 1, 1f );
			return;
		}

		if (blinkpos != hero.pos){
			Dungeon.hero.pos = blinkpos;
			Dungeon.level.occupyCell(Dungeon.hero);
			//prevents the hero from being interrupted by seeing new enemies
			Dungeon.observe();
			GameScene.updateFog();
			Dungeon.hero.checkVisibleMobs();

			Dungeon.hero.sprite.place( Dungeon.hero.pos );
			CellEmitter.get( Dungeon.hero.pos ).burst( Speck.factory( Speck.WOOL ), 6 );
			Sample.INSTANCE.play( Assets.Sounds.PUFF );
		}

		boolean bossTarget = Char.hasProp(targetCh, Char.Property.BOSS);
		for (Char toFreeze : Actor.chars()){
			if (toFreeze != targetCh && toFreeze.alignment != Char.Alignment.ALLY && !(toFreeze instanceof NPC)
				&& (!bossTarget || !(Char.hasProp(targetCh, Char.Property.BOSS) || Char.hasProp(targetCh, Char.Property.BOSS_MINION)))) {
				Actor.delayChar(toFreeze, DuelParticipant.DURATION);
				Buff.affect(toFreeze, SpectatorFreeze.class, DuelParticipant.DURATION);
			}
		}

		Buff.affect(targetCh, DuelParticipant.class);
		Buff.affect(hero, DuelParticipant.class);
		if (targetCh instanceof Mob){
			((Mob) targetCh).aggro(hero);
		}

		GameScene.flash(0x80FFFFFF);
		Sample.INSTANCE.play(Assets.Sounds.DESCEND);

		armor.charge -= chargeUse( hero );
		Talent.onArmorAbility(hero, chargeUse(hero));
		armor.updateQuickslot();
		Invisibility.dispel();
		hero.sprite.zap(target);

		hero.next();

		if (hero.buff(EliminationMatchTracker.class) != null){
			hero.buff(EliminationMatchTracker.class).detach();
		}
	}

    /** One native challenge freezes the shared floor; simultaneous overlapping
     * challenges would double-book the same spectator's delayed clock. */
    public static boolean canStartForCoop(Hero owner){
        CoopParty party=CoopParty.active();
        if(party==null||!party.contains(owner)||party.incapacitated(owner)||owner.heroClass!=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.DUELIST
                ||!(owner.armorAbility instanceof Challenge)||owner.sprite!=null)return false;
        for(Char ch:Actor.chars())
            if(ch.buff(DuelParticipant.class)!=null||ch.buff(SpectatorFreeze.class)!=null)return false;
        return true;
    }

    private static boolean coopRival(Char ch){
        return ch instanceof Mob&&!(ch instanceof NPC)&&!(ch instanceof Mimic)&&ch.isAlive()&&ch.invisible==0
                &&ch.alignment==Char.Alignment.ENEMY;
    }

    private static boolean spectator(Char ch,Char rival){
        return ch!=rival&&ch instanceof Mob&&!(ch instanceof NPC)&&ch.isAlive()&&ch.alignment!=Char.Alignment.ALLY;
    }

    /** Preserve the original reachable-distance and closest landing calculation.
     * Refuse a dangerous callback rather than silently choose another cell. */
    private static int coopLanding(Hero owner,int target){
        Level floor=Dungeon.level;
        if(!canStartForCoop(owner)||floor==null||target<0||target>=floor.length()||!floor.insideMap(target)
                ||owner.fieldOfView==null||target>=owner.fieldOfView.length||!owner.fieldOfView[target])return -1;
        Char rival=Actor.findChar(target);
        if(!coopRival(rival)||rival.isInvulnerable(Challenge.class)||rival.isImmune(DuelParticipant.class)
                ||owner.isImmune(DuelParticipant.class))return -1;
        // Boss phases and non-Mob scripted actors are not audited for this
        // cooperative clock shift. Test at attempted cast, not in the public
        // ability-ready field (which must not reveal a hidden actor's type).
        for(Char ch:Actor.chars()){
            if(!ch.isAlive()||ch.alignment==Char.Alignment.ALLY||ch instanceof NPC)continue;
            // A passive Mimic's native damage/reveal procedure happens
            // before the generic invulnerability check and uses solo graphics.
            // Until that exact path is ported, never include it in a frozen set.
            if(!(ch instanceof Mob)||ch instanceof Mimic||Char.hasProp(ch,Char.Property.BOSS)||Char.hasProp(ch,Char.Property.BOSS_MINION))return -1;
            if(spectator(ch,rival)&&ch.isImmune(SpectatorFreeze.class))return -1;
        }
        boolean[] passable=BArray.or(floor.passable,floor.avoid,null);
        for(Char c:Actor.chars())if(c!=owner&&c.pos>=0&&c.pos<passable.length)passable[c.pos]=false;
        PathFinder.buildDistanceMap(target,passable);
        int[] reachable=PathFinder.distance.clone();
        int blink=owner.pos;
        if(owner.hasTalent(Talent.CLOSE_THE_GAP)&&!owner.rooted){
            PathFinder.buildDistanceMap(owner.pos,BArray.or(floor.passable,floor.avoid,null),1+owner.pointsInTalent(Talent.CLOSE_THE_GAP));
            for(int i=0;i<PathFinder.distance.length;i++){
                if(PathFinder.distance[i]==Integer.MAX_VALUE||reachable[i]==Integer.MAX_VALUE
                        ||(!floor.passable[i]&&!(owner.flying&&floor.avoid[i]))||i==target)continue;
                if(floor.distance(i,target)<floor.distance(blink,target)
                        ||floor.distance(i,target)==floor.distance(blink,target)
                        &&floor.trueDistance(i,owner.pos)<floor.trueDistance(blink,owner.pos))blink=i;
            }
        }
        if(reachable[blink]==Integer.MAX_VALUE||floor.distance(blink,target)>5)return -1;
        if(blink!=owner.pos){
            Trap trap=floor.traps.get(blink);
            if(!CoopFloorDriver.safeAbilityLanding(owner,blink)||floor.invalidHeroPos(blink)
                    ||trap!=null&&trap.active||floor.plants.get(blink)!=null||floor.map[blink]==Terrain.WELL
                    ||floor.water[blink]&&(owner.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning.class)!=null
                         ||owner.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze.class)!=null)
                    ||com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(blink,
                         com.shatteredpixel.shatteredpixeldungeon.actors.blobs.RuneWeb.class)>0)return -1;
        }
        return blink;
    }
    public static boolean canAimForCoop(Hero owner,int target){return coopLanding(owner,target)>=0;}

    public boolean useForCoop(ClassArmor armor,Hero owner,int target){
        CoopParty party=CoopParty.active();
        if(party==null||!party.contains(owner)||!Actor.isCurrentActor(owner)||owner.sprite!=null
                ||owner.armorAbility!=this||owner.belongings.armor!=armor||!party.canActivateArmorAbility(owner))return false;
        int blink=coopLanding(owner,target);
        if(blink<0)return false;
        Char rival=Actor.findChar(target);
        DuelParticipant own=new DuelParticipant(),other=new DuelParticipant();
        own.setCoopPair(owner,rival);other.setCoopPair(owner,rival);
        ArrayList<SpectatorFreeze> spectators=new ArrayList<>();
        // Native add() may decline a buff (e.g. an immune/atypical actor).
        // Attach everything before any delay, movement or charge is committed.
        if(!other.attachTo(rival))return false;
        if(!own.attachTo(owner)){other.detachOnly();return false;}
        for(Char ch:Actor.chars())if(spectator(ch,rival)){
            SpectatorFreeze freeze=new SpectatorFreeze();freeze.setCoopPair(owner,rival);
            if(!freeze.attachTo(ch)){
                for(SpectatorFreeze claimed:spectators)claimed.detachOnly();
                own.detachOnly();other.detachOnly();return false;
            }
            spectators.add(freeze);
        }
        for(SpectatorFreeze freeze:spectators){
            // Native delay affects the character and all of its old buffs,
            // but not the newly-created freeze token itself.
            Actor.delayChar(freeze.target,DuelParticipant.DURATION);
            freeze.compensateNewBuffDelay();
            Buff.affect(freeze.target,SpectatorFreeze.class,DuelParticipant.DURATION);
        }
        // All effect attachments succeeded; settle the accepted native
        // zero-time charge before a terrain callback could defeat the owner.
        float cost=chargeUse(owner);
        armor.charge-=cost;
        Talent.onArmorAbility(owner,cost);
        armor.updateQuickslot();
        if(owner.buff(EliminationMatchTracker.class)!=null)owner.buff(EliminationMatchTracker.class).detach();
        owner.commitCoopInstantAction();
        owner.busy();
        int old=owner.pos;
        if(blink!=old){
            if(Dungeon.level.map[old]==Terrain.OPEN_DOOR)com.shatteredpixel.shatteredpixeldungeon.levels.features.Door.leave(old);
            owner.pos=blink;
            Dungeon.level.occupyCell(owner);
            party.onMove(owner,old);
        }
        if(!party.incapacitated(owner)){
            if(rival.isAlive()&&rival.buff(DuelParticipant.class)==other)((Mob)rival).aggro(owner);
            Invisibility.dispel(owner);
        }
        party.refreshVision();
        owner.next();
        return true;
    }

    /** Closing a floor or defeating one member cannot leave a retained frozen
     * enemy or revive the defeated owner via a talent reward. */
    public static void finishForCoop(Hero owner,boolean reward){
        DuelParticipant b=owner.buff(DuelParticipant.class);
        if(b!=null&&b.coopOwnerId==owner.id())b.finishCoop(reward);
    }

    public static void validateRestored(Level floor,Hero first,Hero second,boolean current){
        // Existing room schema stores actor IDs and each buff's remaining
        // scheduler debt, so the linkage can be checked before installation.
        ArrayList<Char> chars=new ArrayList<>();
        chars.addAll(floor.mobs);if(current){chars.add(first);chars.add(second);}
        DuelParticipant active=null;Hero owner=null;Char rival=null;
        for(Char ch:chars){
            if(ch.buff(EliminationMatchTracker.class)!=null&&(!current||ch!=first&&ch!=second
                    ||!(((Hero)ch).armorAbility instanceof Challenge)||!((Hero)ch).hasTalent(Talent.ELIMINATION_MATCH)
                    ||ch.buffs(EliminationMatchTracker.class).size()!=1))
                throw new IllegalArgumentException("Invalid saved challenge discount");
            DuelParticipant p=ch.buff(DuelParticipant.class);
            if(p==null)continue;
            if(!current||p.left<1||p.left>(int)DuelParticipant.DURATION||p.takenDmg<0
                    ||ch.buffs(DuelParticipant.class).size()!=1)throw new IllegalArgumentException("Invalid saved challenge participant");
            Hero actual=p.coopOwnerId==first.id()?first:p.coopOwnerId==second.id()?second:null;
            if(actual==null||actual.HP<=0||!(actual.armorAbility instanceof Challenge)
                    ||actual.heroClass!=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.DUELIST)
                throw new IllegalArgumentException("Invalid saved challenge owner");
            if(active==null){active=p;owner=actual;}
            else if(active.coopOwnerId!=p.coopOwnerId||active.coopRivalId!=p.coopRivalId)
                throw new IllegalArgumentException("Overlapping saved challenges");
            if(ch!=actual){
                if(ch.id()!=p.coopRivalId||!(ch instanceof Mob)||ch instanceof NPC||!ch.isAlive()||rival!=null)
                    throw new IllegalArgumentException("Invalid saved challenge rival");
                rival=ch;
            }
        }
        if(active!=null&&(rival==null||owner.buff(DuelParticipant.class)==null))
            throw new IllegalArgumentException("Orphaned saved challenge participant");
        for(Char ch:chars){
            SpectatorFreeze f=ch.buff(SpectatorFreeze.class);
            if(f!=null&&(!current||active==null||f.coopOwnerId!=active.coopOwnerId||f.coopRivalId!=active.coopRivalId
                    ||!spectator(ch,rival)||ch.buffs(SpectatorFreeze.class).size()!=1))
                throw new IllegalArgumentException("Invalid saved challenge spectator");
        }
    }

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.CLOSE_THE_GAP, Talent.INVIGORATING_VICTORY, Talent.ELIMINATION_MATCH, Talent.HEROIC_ENERGY};
	}

	public static class EliminationMatchTracker extends FlavourBuff{};

	public static class DuelParticipant extends Buff {

		public static float DURATION = 10f;

		private int left = (int)DURATION;
		private int takenDmg = 0;
        private int coopOwnerId=-1,coopRivalId=-1;
        private void setCoopPair(Hero owner,Char rival){coopOwnerId=owner.id();coopRivalId=rival.id();}
        private void detachOnly(){super.detach();}
        private Char paired(){
            return target==null?null:Actor.findCharById(target.id()==coopOwnerId?coopRivalId:coopOwnerId);
        }
        private void finishCoop(boolean reward){
            if(target==null||target.buff(DuelParticipant.class)!=this)return;
            Char ownerChar=Actor.findCharById(coopOwnerId);
            Hero owner=ownerChar instanceof Hero?(Hero)ownerChar:null;
            Char rival=target.id()==coopRivalId?target:Actor.findCharById(coopRivalId);
            CoopParty party=CoopParty.active();
            DuelParticipant own=owner==null?null:owner.buff(DuelParticipant.class);
            int received=own==null?0:own.takenDmg;
            Char pair=paired();DuelParticipant counterpart=pair==null?null:pair.buff(DuelParticipant.class);
            detachOnly();
            if(counterpart!=null&&counterpart.coopOwnerId==coopOwnerId&&counterpart.coopRivalId==coopRivalId)counterpart.detachOnly();
            for(Char ch:Actor.chars()){
                SpectatorFreeze f=ch.buff(SpectatorFreeze.class);
                if(f!=null&&f.coopOwnerId==coopOwnerId&&f.coopRivalId==coopRivalId)f.detach();
            }
            if(reward&&party!=null&&owner!=null&&party.contains(owner)&&!party.incapacitated(owner)&&owner.isAlive()){
                if(rival!=null&&(!rival.isAlive()||rival.alignment==owner.alignment)&&owner.hasTalent(Talent.INVIGORATING_VICTORY)){
                    int rank=owner.pointsInTalent(Talent.INVIGORATING_VICTORY);
                    owner.heal((int)Math.round(received*(1f-Math.pow(0.707f,rank)))+5*rank);
                }
                if(owner.hasTalent(Talent.ELIMINATION_MATCH))Buff.affect(owner,EliminationMatchTracker.class,3f);
            }
        }

		@Override
		public int icon() {
			return BuffIndicator.CHALLENGE;
		}

		@Override
		public float iconFadePercent() {
			return Math.max(0, (DURATION - left) / DURATION);
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString(left);
		}

		public void addDamage(int dmg){
			takenDmg += dmg;
		}

		@Override
		public boolean act() {

			left--;
            if(coopOwnerId>=0){
                Char other=paired();
                DuelParticipant partner=other==null?null:other.buff(DuelParticipant.class);
                if(left<=0||partner==null||partner.coopOwnerId!=coopOwnerId||partner.coopRivalId!=coopRivalId
                        ||!target.isAlive()||!other.isAlive()||target.alignment==other.alignment
                        ||Dungeon.level.distance(target.pos,other.pos)>5)detach();
                spend(TICK);return true;
            }
			if (left == 0) {
				detach();
			} else {
				Char other = null;
				for (Char ch : Actor.chars()){
					if (ch != target && ch.buff(DuelParticipant.class) != null){
						other = ch;
					}
				}

				if (other == null
					|| target.alignment == other.alignment
					|| Dungeon.level.distance(target.pos, other.pos) > 5) {
					detach();
				}
			}

			spend(TICK);
			return true;
		}

		@Override
		public void detach() {
            if(coopOwnerId>=0){finishCoop(true);return;}
			super.detach();
			if (target != Dungeon.hero){
				if (!target.isAlive() || target.alignment == Dungeon.hero.alignment){
					Sample.INSTANCE.play(Assets.Sounds.BOSS);

					if (Dungeon.hero.hasTalent(Talent.INVIGORATING_VICTORY)){
						DuelParticipant heroBuff = Dungeon.hero.buff(DuelParticipant.class);

						int hpToHeal = 0;
						if (heroBuff != null){
							hpToHeal = heroBuff.takenDmg;
						}

						//heals for 30%/50%/65%/75% of taken damage plus 5/10/15/20 bonus, based on talent points
						hpToHeal = (int)Math.round(hpToHeal * (1f - Math.pow(0.707f, Dungeon.hero.pointsInTalent(Talent.INVIGORATING_VICTORY))));
						hpToHeal += 5*Dungeon.hero.pointsInTalent(Talent.INVIGORATING_VICTORY);
                        Dungeon.hero.sprite.emitter().start( Speck.factory( Speck.HEALING ), 0.33f, 6 );
                        Dungeon.hero.heal(hpToHeal);
					}
				}

			} else {
				if (Dungeon.hero.isAlive()) {
					GameScene.flash(0x80FFFFFF);

					if (Dungeon.hero.hasTalent(Talent.ELIMINATION_MATCH)){
						Buff.affect(target, EliminationMatchTracker.class, 3);
					}
				}
			}

			for (Char ch : Actor.chars()) {
				if (ch.buff(SpectatorFreeze.class) != null) {
					ch.buff(SpectatorFreeze.class).detach();
				}
				if (ch.buff(DuelParticipant.class) != null && ch != target) {
					ch.buff(DuelParticipant.class).detach();
				}
			}
		}

		@Override
		public String desc() {
			return Messages.get(this, "desc", left);
		}

		private static final String LEFT = "left";
		private static final String TAKEN_DMG = "taken_dmg";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(LEFT, left);
			bundle.put(TAKEN_DMG, takenDmg);
            if(coopOwnerId>=0){bundle.put("coop_owner",coopOwnerId);bundle.put("coop_rival",coopRivalId);}
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			left = bundle.getInt(LEFT);
			takenDmg = bundle.getInt(TAKEN_DMG);
            coopOwnerId=bundle.contains("coop_owner")?bundle.getInt("coop_owner"):-1;
            coopRivalId=bundle.contains("coop_rival")?bundle.getInt("coop_rival"):-1;
		}
	}

	public static class SpectatorFreeze extends FlavourBuff {
        private int coopOwnerId=-1,coopRivalId=-1;
        private void setCoopPair(Hero owner,Char rival){coopOwnerId=owner.id();coopRivalId=rival.id();}
        private void detachOnly(){super.detach();}
        private void compensateNewBuffDelay(){spendConstant(-DuelParticipant.DURATION);}
        @Override public void storeInBundle(Bundle b){
            super.storeInBundle(b);
            if(coopOwnerId>=0){b.put("coop_owner",coopOwnerId);b.put("coop_rival",coopRivalId);}
        }
        @Override public void restoreFromBundle(Bundle b){
            super.restoreFromBundle(b);
            coopOwnerId=b.contains("coop_owner")?b.getInt("coop_owner"):-1;
            coopRivalId=b.contains("coop_rival")?b.getInt("coop_rival"):-1;
        }

		@Override
		public void fx(boolean on) {
            if(target.sprite==null)return;
			if (on) {
				target.sprite.add(CharSprite.State.DARKENED);
				target.sprite.add(CharSprite.State.PARALYSED);
			} else {
				//allies can't be spectator frozen, so just check doom
				if (target.buff(Doom.class) == null) target.sprite.remove(CharSprite.State.DARKENED);
				if (target.paralysed == 0) target.sprite.remove(CharSprite.State.PARALYSED);
			}
		}

		@Override
		public void detach(){
			super.detach();
			if (cooldown() > 0) {
				Actor.delayChar(target, -cooldown());
			}
		}

		{
			immunities.addAll(new BlobImmunity().immunities());
		}

	}
}
