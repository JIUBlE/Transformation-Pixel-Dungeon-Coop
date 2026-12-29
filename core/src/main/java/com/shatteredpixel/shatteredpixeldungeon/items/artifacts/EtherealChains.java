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

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.Chains;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.utils.BArray;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class EtherealChains extends Artifact {

	public static final String AC_CAST       = "CAST";

	{
		image = ItemSpriteSheet.ARTIFACT_CHAINS;

		levelCap = 5;
		exp = 0;

		charge = 5;

		defaultAction = AC_CAST;
		usesTargeting = true;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions( hero );
		if (isEquipped(hero) && charge > 0 && !cursed && hero.buff(MagicImmune.class) == null) {
			actions.add(AC_CAST);
		}
		return actions;
	}

	public int targetingPos( Hero user, int dst ){
		return dst;
	}

	@Override
	public void execute(Hero hero, String action) {
		if (WarCommander.protects(hero)) return;

		super.execute(hero, action);

		if (hero.buff(MagicImmune.class) != null) return;

		if (action.equals(AC_CAST)){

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
				GameScene.selectCell(caster);
			}

		}
	}

	@Override
	public void resetForTrinity(int visibleLevel) {
		super.resetForTrinity(visibleLevel);
		charge = 5+(level()*2); //sets charge to soft cap
	}

	public CellSelector.Listener caster = new CellSelector.Listener(){

		@Override
		public void onSelect(Integer target) {
			if (WarCommander.protects(curUser)) return;
			if (target != null && (Dungeon.level.visited[target] || Dungeon.level.mapped[target])){

				//chains cannot be used to go where it is impossible to walk to
				PathFinder.buildDistanceMap(target, BArray.or(Dungeon.level.passable, Dungeon.level.avoid, null));
				if (!(Dungeon.level instanceof MiningLevel) && PathFinder.distance[curUser.pos] == Integer.MAX_VALUE){
					GLog.w( Messages.get(EtherealChains.class, "cant_reach") );
					return;
				}
				
				final Ballistica chain = new Ballistica(curUser.pos, target, Ballistica.STOP_TARGET);
				
				if (Actor.findChar( chain.collisionPos ) != null){
					chainEnemy( chain, curUser, Actor.findChar( chain.collisionPos ));
				} else {
					chainLocation( chain, curUser );
				}

			}

		}

		@Override
		public String prompt() {
			return Messages.get(EtherealChains.class, "prompt");
		}
	};
	
	//pulls an enemy to a position along the chain's path, as close to the hero as possible
	private void chainEnemy( Ballistica chain, final Hero hero, final Char enemy ){
		
		if (enemy.properties().contains(Char.Property.IMMOVABLE)) {
			GLog.w( Messages.get(this, "cant_pull") );
			return;
		}
		
		int bestPos = -1;
		for (int i : chain.subPath(1, chain.dist)){
			//prefer to the earliest point on the path
			if (!Dungeon.level.solid[i]
					&& Actor.findChar(i) == null
					&& (!Char.hasProp(enemy, Char.Property.LARGE) || Dungeon.level.openSpace[i])){
				bestPos = i;
				break;
			}
		}
		
		if (bestPos == -1) {
			GLog.i(Messages.get(this, "does_nothing"));
			return;
		}
		
		final int pulledPos = bestPos;

		int chargeUse = Dungeon.level.distance(enemy.pos, pulledPos);
		if (chargeUse > charge) {
			GLog.w( Messages.get(this, "no_charge") );
			return;
		}
		
		hero.busy();
		throwSound();
		Sample.INSTANCE.play( Assets.Sounds.CHAINS );
		hero.sprite.parent.add(new Chains(hero.sprite.center(),
				enemy.sprite.center(),
				Effects.Type.ETHEREAL_CHAIN,
				new Callback() {
			public void call() {
				if (WarCommander.protects(hero) || WarCommander.protects(enemy)) { hero.next(); return; }
				Actor.add(new Pushing(enemy, enemy.pos, pulledPos, new Callback() {
					public void call() {
						if (WarCommander.protects(hero) || WarCommander.protects(enemy)) {
							if (enemy.sprite != null) enemy.sprite.place(enemy.pos);
							return;
						}
						enemy.pos = pulledPos;
						if(hero.pointsInTalent(Talent.STRENGTHEN_CHAIN)>=1){
							Buff.affect(enemy,Cripple.class,5);
						}


						charge -= chargeUse;
						if(hero.pointsInTalent(Talent.STRENGTHEN_CHAIN)==2 && chargeUse>1){
							charge+=1;
						}
						Invisibility.dispel(hero);
						Talent.onArtifactUsed(hero);
						updateQuickslot();

						Dungeon.level.occupyCell(enemy);
						Dungeon.observe();
						GameScene.updateFog();
						artifactProc(enemy, visiblyUpgraded(), chargeUse);
						if(hero.pointsInTalent(Talent.STRENGTHEN_CHAIN)<2){
							hero.spendAndNext(1f);}
					}
				}));
				hero.next();
			}
		}));
	}
	
	//pulls the hero along the chain to the collisionPos, if possible.
	private void chainLocation( Ballistica chain, final Hero hero ){

		//don't pull if rooted
		if (hero.rooted){
			PixelScene.shake( 1, 1f );
			GLog.w( Messages.get(EtherealChains.class, "rooted") );
			return;
		}

		//don't pull if the collision spot is in a wall
		if (Dungeon.level.solid[chain.collisionPos]
			|| !(Dungeon.level.passable[chain.collisionPos] || Dungeon.level.avoid[chain.collisionPos])){
			GLog.i( Messages.get(this, "inside_wall"));
			return;
		}
		
		//don't pull if there are no solid objects next to the pull location
		boolean solidFound = false;
		for (int i : PathFinder.NEIGHBOURS8){
			if (Dungeon.level.solid[chain.collisionPos + i]){
				solidFound = true;
				break;
			}
		}
		if (!solidFound){
			GLog.i( Messages.get(EtherealChains.class, "nothing_to_grab") );
			return;
		}
		
		final int newHeroPos = chain.collisionPos;
		
		int chargeUse = Dungeon.level.distance(hero.pos, newHeroPos);

		if (chargeUse > charge){
			GLog.w( Messages.get(EtherealChains.class, "no_charge") );
			return;
		}
		
		hero.busy();
		throwSound();
		Sample.INSTANCE.play( Assets.Sounds.CHAINS );
		hero.sprite.parent.add(new Chains(hero.sprite.center(),
				DungeonTilemap.raisedTileCenterToWorld(newHeroPos),
				Effects.Type.ETHEREAL_CHAIN,
				new Callback() {
			public void call() {
				if (WarCommander.protects(hero)) { hero.next(); return; }
				Actor.add(new Pushing(hero, hero.pos, newHeroPos, new Callback() {
					public void call() {
						if (WarCommander.protects(hero)) {
							if (hero.sprite != null) hero.sprite.place(hero.pos);
							return;
						}
						hero.pos = newHeroPos;

						charge -= chargeUse;
						if(hero.pointsInTalent(Talent.STRENGTHEN_CHAIN)==2 && chargeUse>1){
							charge+=1;
						}
						Invisibility.dispel(hero);
						Talent.onArtifactUsed(hero);
						updateQuickslot();

						Dungeon.level.occupyCell(hero);
						hero.spendAndNext(1f);
						Dungeon.observe();
						GameScene.updateFog();
					}
				}));
				hero.next();
			}
		}));
	}

    // Native casts use the room's actual owner and actor clock, not curUser or a solo animation callback.
    private boolean coopOwner(Hero owner){
        CoopParty party=CoopParty.active();
        return party!=null&&owner!=null&&party.contains(owner)&&!party.incapacitated(owner)&&owner.isAlive()
                &&party.ownerOf(this)==owner&&isEquipped(owner)&&!owner.belongings.lostInventory()
                &&quantity()==1&&whaleOwner()==0&&!isExtractionRaidLoot();
    }
    public int coopCharge(){return charge;}
    public int coopSoftCap(){return 5+2*level();}
    public boolean coopCastAllowed(Hero owner){
        return coopOwner(owner)&&isIdentified()&&!cursed&&charge>0
                &&owner.buff(MagicImmune.class)==null&&!WarCommander.protects(owner);
    }
    private static final class Pull {
        final Ballistica line;
        final Char moved;
        final int destination,cost;
        Pull(Ballistica line,Char moved,int destination,int cost){
            this.line=line;this.moved=moved;this.destination=destination;this.cost=cost;
        }
    }
    private Pull plan(Hero owner,int cell){
        Level floor=Dungeon.level;
        if(!coopCastAllowed(owner)||Dungeon.branch!=0||floor==null||!floor.insideMap(cell)||cell==owner.pos
                ||owner.fieldOfView==null||(!floor.visited[cell]&&!floor.mapped[cell]))return null;
        PathFinder.buildDistanceMap(cell,BArray.or(floor.passable,floor.avoid,null));
        if(!(floor instanceof MiningLevel)&&PathFinder.distance[owner.pos]==Integer.MAX_VALUE)return null;
        Ballistica line=new Ballistica(owner.pos,cell,Ballistica.STOP_TARGET);
        if(line.collisionPos!=cell||line.dist<1||line.dist>256)return null;
        Char occupant=Actor.findChar(cell);
        Char moved=owner;
        int destination=cell;
        if(occupant!=null){
            if(!owner.fieldOfView[cell]||!CoopParty.attackTarget(owner,occupant)||!occupant.isAlive()
                    ||occupant instanceof Hero&&!CoopParty.active().friendlyTarget(owner,occupant)||Char.hasProp(occupant,Char.Property.IMMOVABLE)
                    ||WarCommander.protects(occupant))return null;
            moved=occupant;
            destination=-1;
            for(int i:line.subPath(1,line.dist)){
                if(!floor.solid[i]&&Actor.findChar(i)==null
                        &&(!Char.hasProp(occupant,Char.Property.LARGE)||floor.openSpace[i])){
                    destination=i;break;
                }
            }
        }else{
            if(owner.rooted||floor.solid[cell]||!(floor.passable[cell]||floor.avoid[cell]))return null;
            boolean anchor=false;
            for(int offset:PathFinder.NEIGHBOURS8)if(floor.solid[cell+offset]){anchor=true;break;}
            if(!anchor)return null;
        }
        // Falling across floors is a distinct party transition, never a unilateral pull.
        if(destination<0||floor.pit[destination])return null;
        if(moved!=owner&&CoopParty.active().contains(moved)&&(!floor.passable[destination]||floor.getTransition(destination)!=null
                ||floor.traps.get(destination)!=null||floor.plants.get(destination)!=null))return null;
        int cost=floor.distance(moved.pos,destination);
        return cost>0&&cost<=charge?new Pull(line,moved,destination,cost):null;
    }
    public boolean canCastForCoop(Hero owner,int cell){return plan(owner,cell)!=null;}
    public boolean castForCoop(Hero owner,int cell){
        if(owner==null||owner.sprite!=null||!Actor.isCurrentActor(owner))return false;
        Pull pull=plan(owner,cell);
        if(pull==null)return false;
        int old=pull.moved.pos;
        int rank=owner.pointsInTalent(Talent.STRENGTHEN_CHAIN);
        charge-=pull.cost;
        if(rank==2&&pull.cost>1)charge++;
        pull.moved.pos=pull.destination;
        if(pull.moved!=owner&&CoopParty.active().contains(pull.moved)){
            Hero moved=(Hero)pull.moved;CoopParty.active().onMove(moved,old);moved.interrupt();
            CoopParty.active().noteFriendlyAction(owner,moved);
        }
        if(pull.moved!=owner&&rank>=1)Buff.affect(pull.moved,Cripple.class,5);
        Invisibility.dispelForActor(owner);
        Talent.onArtifactUsed(owner);
        int[] edges=new int[pull.line.dist*2];
        for(int i=0;i<pull.line.dist;i++){
            edges[2*i]=pull.line.path.get(i);edges[2*i+1]=pull.line.path.get(i+1);
        }
        CoopParty.active().recordWandTrace(owner,edges,0xFFB8A4FF,new int[]{pull.moved.id(),old,pull.destination});
        Dungeon.level.occupyCell(pull.moved);
        if(pull.moved!=owner)artifactProc(owner,pull.moved,visiblyUpgraded(),pull.cost);
        updateQuickslot();
        if(pull.moved!=owner&&rank==2)owner.spendFixedActionTime(0);
        else owner.spendAndNext(Actor.TICK);
        return true;
    }

    private transient Bundle coopPassiveState;
    @Override
    public void activate(Char ch){
        if(coopPassiveState==null){super.activate(ch);return;}
        passiveBuff=passiveBuff();
        if(!passiveBuff.attachTo(ch))throw new IllegalStateException("Cannot restore chains passive");
        passiveBuff.restoreFromBundle(coopPassiveState);
        coopPassiveState=null;
    }
    @Override
    public void storeInBundle(Bundle bundle){
        super.storeInBundle(bundle);
        if(CoopParty.active()!=null&&passiveBuff!=null){
            Bundle state=new Bundle();passiveBuff.storeInBundle(state);bundle.put("coop_passive",state);
        }
    }
    @Override
    public void restoreFromBundle(Bundle bundle){
        super.restoreFromBundle(bundle);
        coopPassiveState=bundle.contains("coop_passive")?bundle.getBundle("coop_passive"):null;
    }

	@Override
	protected ArtifactBuff passiveBuff() {
		return new chainsRecharge();
	}

	@Override
	public void fillBattleCharge() {
		int naturalTarget = 5 + 2 * level();
		if (charge < naturalTarget) {
			charge = naturalTarget;
			partialCharge = 0;
			updateQuickslot();
		}
	}
	
	@Override
	public void charge(Hero target, float amount) {
		if (target==null||!Float.isFinite(amount)||amount<=0||cursed||target.buff(MagicImmune.class)!=null
                ||(CoopParty.active()!=null&&!coopOwner(target))) return;
        int chargeTarget = 5+(level()*2);
		if (charge < chargeTarget*2){
			partialCharge += 0.5f*amount;
			if (partialCharge >= 1) {
				charge += (int)partialCharge;
				partialCharge -=(int)partialCharge;;
			}
		}
	}
	
	@Override
	public String desc() {
		String desc = super.desc();

		if (isEquipped( Dungeon.hero )){
			desc += "\n\n";
			if (cursed)
				desc += Messages.get(this, "desc_cursed");
			else
				desc += Messages.get(this, "desc_equipped");
		}
		return desc;
	}

	public class chainsRecharge extends ArtifactBuff{

		@Override
		public boolean act() {
			int chargeTarget = 5+(level()*2);
			if (charge < chargeTarget
					&& !cursed
					&& target.buff(MagicImmune.class) == null
					&& Regeneration.regenOn((Hero)target)) {
				//gains a charge in 40 - 2*missingCharge turns
				float chargeGain = (1 / (40f - (chargeTarget - charge)*2f));
				chargeGain *= RingOfEnergy.continuousArtifactChargeMultiplier(target)*Math.max(1,(target.speed())*0.5*((Hero)target).pointsInTalent(Talent.ENERGY_CONVERSION));
				partialCharge += chargeGain;
			} else if (cursed && Random.Int(100) == 0){
				Buff.prolong( target, Cripple.class, 10f);
			}

			if (partialCharge >= 1) {
				charge += (int)partialCharge;
				partialCharge -=(int)partialCharge;;
			}

			updateQuickslot();

			spend( TICK );

			return true;
		}

		public void gainExp( float levelPortion ) {
			if (!(target instanceof Hero)||!Float.isFinite(levelPortion)||levelPortion<=0||cursed||target.buff(MagicImmune.class)!=null
                    ||(CoopParty.active()!=null&&!coopOwner((Hero)target))) return;

			exp += Math.round(levelPortion*100);

			//past the soft charge cap, gaining  charge from leveling is slowed.
			if (charge > 5+(level()*2)){
				levelPortion *= (5+((float)level()*2))/charge;
			}
			partialCharge += levelPortion*6f;

			if (exp > 100+level()*100 && level() < levelCap){
				exp -= 100+level()*100;
				GLog.p( Messages.get(this, "levelup") );
				Catalog.countUses(EtherealChains.class, 2);
				upgrade();
			}

		}
	}
}
