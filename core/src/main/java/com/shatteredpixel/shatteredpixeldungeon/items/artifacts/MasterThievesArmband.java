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

package com.shatteredpixel.shatteredpixeldungeon.items.artifacts;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CounterBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.effects.Surprise;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class MasterThievesArmband extends Artifact {

	{
		image = ItemSpriteSheet.ARTIFACT_ARMBAND;

		levelCap = 10;

		charge = 0;
		partialCharge = 0;
		chargeCap = 5+level()/2;

		defaultAction = AC_STEAL;
	}

	public static final String AC_STEAL = "STEAL";

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		if (isEquipped(hero)
				&& charge > 0
				&& hero.buff(MagicImmune.class) == null
				&& !cursed) {
			actions.add(AC_STEAL);
		}
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);

		if (hero.buff(MagicImmune.class) != null) return;

		if (action.equals(AC_STEAL)){

			curUser = hero;

			if (!isEquipped( hero )) {
				GLog.i( Messages.get(Artifact.class, "need_to_equip") );
				usesTargeting = false;

			} else if (charge < 1) {
				GLog.i( Messages.get(this, "no_charge") );
				usesTargeting = false;

			} else if (cursed) {
				GLog.w( Messages.get(this, "cursed") );
				usesTargeting = false;

			} else {
				usesTargeting = true;
				GameScene.selectCell(targeter);
			}

		}
	}

	public CellSelector.Listener targeter = new CellSelector.Listener(){

		@Override
		public void onSelect(Integer target) {

			if (target == null) {
				return;
			} else if (!Dungeon.level.adjacent(curUser.pos, target) || Actor.findChar(target) == null){
				GLog.w( Messages.get(MasterThievesArmband.class, "no_target") );
			} else {
				Char ch = Actor.findChar(target);
				if (ch instanceof Shopkeeper){
					GLog.w( Messages.get(MasterThievesArmband.class, "steal_shopkeeper") );
				} else if (ch.alignment != Char.Alignment.ENEMY
						&& !(ch instanceof Mimic && ch.alignment == Char.Alignment.NEUTRAL)){
					GLog.w( Messages.get(MasterThievesArmband.class, "no_target") );
				} else if (ch instanceof Mob) {
					curUser.busy();
					curUser.sprite.attack(target, new Callback() {
						@Override
						public void call() {
							Sample.INSTANCE.play(Assets.Sounds.HIT);

							boolean surprised = ((Mob) ch).surprisedBy(curUser, false);
							float lootMultiplier = 1f + 0.1f*level();
							int debuffDuration = 3 + level()/2;

							Invisibility.dispel(curUser);

							if (surprised){
								lootMultiplier += 0.5f;
								Surprise.hit(ch);
								Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG);
								debuffDuration += 2;
								exp += 2;
							}

							Mob mob = (Mob) ch;
							float lootChance = mob.isWarBattleMinion() || Dungeon.hero.lvl > mob.maxLvl + 2
									|| ch.buff(StolenTracker.class) != null ? 0 : mob.lootChance() * lootMultiplier;

							if (lootChance == 0){
								GLog.w(Messages.get(MasterThievesArmband.class, "no_steal"));
							} else if (Random.Float() <= lootChance){
								Item loot = ((Mob) ch).createLoot();
								if (Challenges.isItemBlocked(loot)){
									GLog.i(Messages.get(MasterThievesArmband.class, "failed_steal"));
									Buff.affect(ch, StolenTracker.class).setItemStolen(false);
								} else {
									if (loot.doPickUp(curUser)) {
										//item collection happens instantly
										curUser.spend(-loot.pickupDelay());
									} else {
										Dungeon.level.drop(loot, curUser.pos).sprite.drop();
									}
									GLog.i(Messages.get(MasterThievesArmband.class, "stole_item", loot.name()));
									Buff.affect(ch, StolenTracker.class).setItemStolen(true);
								}
							} else {
								GLog.i(Messages.get(MasterThievesArmband.class, "failed_steal"));
								Buff.affect(ch, StolenTracker.class).setItemStolen(false);
							}
							if(hero.pointsInTalent(Talent.STRENGTH_ARMBAND)>=2){
								debuffDuration*=1.3f;
							}
							Buff.prolong(ch, Blindness.class, debuffDuration);
							Buff.prolong(ch, Cripple.class, debuffDuration);
							if (surprised){
								Buff.prolong(ch, Weakness.class, debuffDuration);
							}
							artifactProc(ch, visiblyUpgraded(), 1);
							if(hero.pointsInTalent(Talent.STRENGTH_ARMBAND)==3){
								Buff.affect(hero, Adrenaline.class,3);
							}
							charge--;
							exp += 3;
							Talent.onArtifactUsed(Dungeon.hero);
							while (exp >= (10 + Math.round(3.33f * level())) && level() < levelCap) {
								exp -= 10 + Math.round(3.33f * level());
								Catalog.countUse(MasterThievesArmband.class);
								GLog.p(Messages.get(MasterThievesArmband.class, "level_up"));
								upgrade();
							}
							Item.updateQuickslot();
							curUser.next();
						}
					});

				}
			}

		}

		@Override
		public String prompt() {
			return Messages.get(MasterThievesArmband.class, "prompt");
		}
	};

    private boolean coopOwner(Hero owner){
        CoopParty party=CoopParty.active();
        return party!=null&&owner!=null&&party.contains(owner)&&!party.incapacitated(owner)&&owner.isAlive()
                &&party.ownerOf(this)==owner&&isEquipped(owner)&&!owner.belongings.lostInventory()
                &&quantity()==1&&whaleOwner()==0&&!isExtractionRaidLoot();
    }
    public int coopCharge(){return charge;}
    public int coopChargeCap(){return 5+level()/2;}
    public boolean coopStealAllowed(Hero owner){
        return coopOwner(owner)&&isIdentified()&&!cursed&&charge>0&&owner.buff(MagicImmune.class)==null
                &&!WarCommander.protects(owner)&&owner.paralysed==0;
    }
    public enum ShopTheftResult { INVALID, SUCCESS, FAILED }
    public int coopShopChargeCost(Hero owner,Item item){
        if(!coopStealAllowed(owner)||item==null||item.value()<=0||!(passiveBuff instanceof Thievery)
                ||owner.buff(Thievery.class)!=passiveBuff)return 0;
        int cost=((Thievery)passiveBuff).chargesToUse(item);
        return cost>0&&owner.pointsInTalent(Talent.STRENGTH_ARMBAND)==3?Math.max(1,cost-1):cost;
    }
    public float coopShopChance(Hero owner,Item item){
        return coopShopChargeCost(owner,item)>0?((Thievery)passiveBuff).stealChance(item):0;
    }
    /** The same native shop roll, cost, experience and talent as solo.
     * Failed attempts do not debit charge; the caller closes the actual shop. */
    public ShopTheftResult stealShopForCoop(Hero owner,Item item,int cost,float chance){
        if(owner==null||owner.sprite!=null||!Actor.isCurrentActor(owner)||cost<=0
                ||cost!=coopShopChargeCost(owner,item)||Float.compare(chance,coopShopChance(owner,item))!=0)
            return ShopTheftResult.INVALID;
        return ((Thievery)passiveBuff).stealForOwner(owner,item)?ShopTheftResult.SUCCESS:ShopTheftResult.FAILED;
    }

    public boolean canStealForCoop(Hero owner,int cell){
        if(!coopStealAllowed(owner)||Dungeon.branch!=0||!Dungeon.level.insideMap(cell)
                ||!Dungeon.level.adjacent(owner.pos,cell)||owner.fieldOfView==null||!owner.fieldOfView[cell])return false;
        Char ch=Actor.findChar(cell);
        return ch instanceof Mob&&ch.isAlive()&&ch.alignment==Char.Alignment.ENEMY
                &&Dungeon.level.mobs.contains(ch)&&((Mob)ch).isVisibleEnemyForHero()&&!WarCommander.protects(ch);
    }
    /** The native instant enemy theft, without invoking the graphical callback
     * or assigning Dungeon.hero to the other player. One monster owns one
     * attempt tracker; death loot uses that same tracker. */
    public boolean stealForCoop(Hero owner,int cell){
        if(owner==null||owner.sprite!=null||!Actor.isCurrentActor(owner)||!canStealForCoop(owner,cell))return false;
        Mob mob=(Mob)Actor.findChar(cell);
        boolean surprise=mob.surprisedBy(owner,false);
        float multiplier=1f+.1f*level()+(surprise?.5f:0f);
        int duration=3+level()/2+(surprise?2:0);
        Invisibility.dispelForActor(owner);
        float chance=mob.coopArmbandLootChance()*multiplier;
        if(chance>0){
            Item loot=Random.Float()<=chance?mob.createLoot():null;
            boolean obtained=loot!=null&&!Challenges.isItemBlocked(loot);
            Buff.affect(mob,StolenTracker.class).setItemStolen(obtained);
            if(obtained){
                CoopParty.active().collectArmbandLoot(owner,loot);
                GLog.i(Messages.get(MasterThievesArmband.class,"stole_item",loot.name()));
            }else GLog.i(Messages.get(MasterThievesArmband.class,"failed_steal"));
        }else GLog.w(Messages.get(MasterThievesArmband.class,"no_steal"));
        if(owner.pointsInTalent(Talent.STRENGTH_ARMBAND)>=2)duration*=1.3f;
        Buff.prolong(mob,Blindness.class,duration);
        Buff.prolong(mob,Cripple.class,duration);
        if(surprise)Buff.prolong(mob,Weakness.class,duration);
        artifactProc(owner,mob,visiblyUpgraded(),1);
        if(owner.pointsInTalent(Talent.STRENGTH_ARMBAND)==3)Buff.affect(owner,Adrenaline.class,3);
        charge--;
        exp+=3+(surprise?2:0);
        Talent.onArtifactUsed(owner);
        advanceExperience();
        Item.updateQuickslot();
        owner.spendFixedActionTime(0);
        return true;
    }

    private void advanceExperience(){
        while(exp>=10+Math.round(3.33f*level())&&level()<levelCap){
            exp-=10+Math.round(3.33f*level());
            Catalog.countUse(MasterThievesArmband.class);
            GLog.p(Messages.get(MasterThievesArmband.class,"level_up"));
            upgrade();
        }
    }

    private transient Bundle coopPassiveState;
    @Override public void activate(Char ch){
        if(coopPassiveState==null){super.activate(ch);return;}
        passiveBuff=passiveBuff();
        if(!passiveBuff.attachTo(ch))throw new IllegalStateException("Cannot restore armband passive");
        passiveBuff.restoreFromBundle(coopPassiveState);coopPassiveState=null;
    }
    @Override public void storeInBundle(Bundle bundle){
        super.storeInBundle(bundle);
        if(CoopParty.active()!=null&&passiveBuff!=null){
            Bundle state=new Bundle();passiveBuff.storeInBundle(state);bundle.put("coop_passive",state);
        }
    }
    @Override public void restoreFromBundle(Bundle bundle){
        super.restoreFromBundle(bundle);
        chargeCap=coopChargeCap();
        charge=Math.max(0,Math.min(chargeCap,bundle.getInt("charge")));
        coopPassiveState=bundle.contains("coop_passive")?bundle.getBundle("coop_passive"):null;
    }
    @Override public void level(int value){
        super.level(value);
        chargeCap=coopChargeCap();
        charge=Math.min(charge,chargeCap);
    }

	//counter of 0 for attempt but no success, 1 for success
	public static class StolenTracker extends CounterBuff {
		{ revivePersists = true; }
		public void setItemStolen(boolean stolen){ if (stolen) countUp(1); }
		public boolean itemWasStolen(){ return count() > 0; }
	}

	@Override
	protected ArtifactBuff passiveBuff() {
		return new Thievery();
	}
	
	@Override
	public void charge(Hero target, float amount) {
		if (target==null||!Float.isFinite(amount)||amount<=0||cursed||target.buff(MagicImmune.class)!=null
                ||(CoopParty.active()!=null&&!coopOwner(target))) return;
		if (charge < chargeCap) {
			partialCharge += CoopParty.active()==null?0.1f*amount:Math.min(chargeCap-charge,0.1f*amount);
			while (partialCharge >= 1f) {
				charge++;
				partialCharge--;
			}
			if (charge >= chargeCap) {
				GLog.p(Messages.get(MasterThievesArmband.class, "full"));
				partialCharge = 0;
				charge = chargeCap;
			}
			updateQuickslot();
		}
	}

	@Override
	public Item upgrade() {
		chargeCap = 5 + (level()+1)/2;
		return super.upgrade();
	}

	@Override
	public String desc() {
		String desc = super.desc();

		if ( isEquipped (Dungeon.hero) ){
			if (cursed){
				desc += "\n\n" + Messages.get(this, "desc_cursed");
			} else {
				desc += "\n\n" + Messages.get(this, "desc_worn");
			}
		}

		return desc;
	}

	public class Thievery extends ArtifactBuff {

		@Override
		public boolean act() {
			if (cursed && Dungeon.gold > 0 && Random.Int(5) == 0){
				Dungeon.gold--;
				updateQuickslot();
			}

			spend(TICK);
			return true;
		}

		public void gainCharge(float levelPortion) {
			if (target==null||!Float.isFinite(levelPortion)||levelPortion<=0||cursed||target.buff(MagicImmune.class)!=null
                    ||(CoopParty.active()!=null&&(!(target instanceof Hero)||!coopOwner((Hero)target)))) return;

			if (charge < chargeCap){
				float chargeGain = (3f + 0.15f*level()) * levelPortion;
				chargeGain *= RingOfEnergy.artifactChargeMultiplier(target);
				if((CoopParty.active()==null?hero:(Hero)target).hasTalent(Talent.STRENGTH_ARMBAND)){
					chargeGain *=1.2f;
				}
				partialCharge += chargeGain;
				while (partialCharge > 1f){
					partialCharge--;
					charge++;
					updateQuickslot();

					if (charge == chargeCap){
						GLog.p( Messages.get(MasterThievesArmband.class, "full") );
						partialCharge = 0;
					}
				}

			} else {
				partialCharge = 0f;
			}
		}
		
		public boolean steal(Item item){
            return stealForOwner(Dungeon.hero,item);
        }

        private boolean stealForOwner(Hero owner,Item item){
			int chargesUsed = chargesToUse(item);
			float stealChance = stealChance(item);
			if (Random.Float() > stealChance){
				return false;
			} else {
				if(owner.pointsInTalent(Talent.STRENGTH_ARMBAND)==3){
					chargesUsed=Math.max(1,chargesUsed-1);
				}
				charge -= chargesUsed;
				exp += 4 * chargesUsed;
				GLog.i(Messages.get(MasterThievesArmband.class, "stole_item", item.name()));

				Talent.onArtifactUsed(owner);
				while (exp >= (10 + Math.round(3.33f * level())) && level() < levelCap) {
					exp -= 10 + Math.round(3.33f * level());
					Catalog.countUse(MasterThievesArmband.class);
					GLog.p(Messages.get(MasterThievesArmband.class, "level_up"));
					upgrade();
				}
				updateQuickslot();
				return true;
			}
		}

		public float stealChance(Item item){
			int chargesUsed = chargesToUse(item);
			float val = chargesUsed * (10 + level()/2f);
			return Math.min(1f, val/item.value());
		}

		public int chargesToUse(Item item){
			int value = item.value();
			float valUsing = 0;
			int chargesUsed = 0;
			while (valUsing < value && chargesUsed < charge){
				valUsing += 10 + level()/2f;
				chargesUsed++;
			}
			return chargesUsed;
		}
	}


}
