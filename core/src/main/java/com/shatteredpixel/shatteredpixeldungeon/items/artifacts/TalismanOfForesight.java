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
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TenguDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ConeAOE;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public class TalismanOfForesight extends Artifact {

	{
		image = ItemSpriteSheet.ARTIFACT_TALISMAN;

		exp = 0;
		levelCap = 10;

		charge = 0;
		partialCharge = 0;
		chargeCap = 100;

		defaultAction = AC_SCRY;
	}

	public static final String AC_SCRY = "SCRY";

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		if (isEquipped( hero )
				&& !cursed
				&& hero.buff(MagicImmune.class) == null) {
			actions.add(AC_SCRY);
		}
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {
		super.execute(hero, action);

		if (hero.buff(MagicImmune.class) != null) return;

		if (action.equals(AC_SCRY)){
			if (!isEquipped(hero))  GLog.i( Messages.get(Artifact.class, "need_to_equip") );
			else if (charge < 5)    GLog.i( Messages.get(this, "low_charge") );
			else                    GameScene.selectCell(scry);
		}
	}

	@Override
	protected ArtifactBuff passiveBuff() {
		return new Foresight();
	}
	
	@Override
	public void charge(Hero target, float amount) {
		if (target==null||!Float.isFinite(amount)||amount<=0||cursed||target.buff(MagicImmune.class)!=null
                ||(CoopParty.active()!=null&&!coopOwner(target))) return;
		if (charge < chargeCap){
			partialCharge = Math.min(chargeCap-charge,partialCharge+2*amount);
			while (partialCharge >= 1f){
				charge++;
				partialCharge--;
			}
			if (charge >= chargeCap) {
				charge = chargeCap;
				partialCharge = 0;
				GLog.p( Messages.get(TalismanOfForesight.class, "full_charge") );
			}
			updateQuickslot();
		}
	}

	@Override
	public String desc() {
		String desc = super.desc();

		if ( isEquipped( Dungeon.hero ) ){
			if (!cursed) {
				desc += "\n\n" + Messages.get(this, "desc_worn");

			} else {
				desc += "\n\n" + Messages.get(this, "desc_cursed");
			}
		}

		return desc;
	}

	private float maxDist(){
		return Math.min(5 + 2*level(), charge);
	}

    private boolean coopOwner(Hero owner){
        CoopParty party=CoopParty.active();
        return party!=null&&owner!=null&&party.contains(owner)&&!party.incapacitated(owner)&&owner.isAlive()
                &&party.ownerOf(this)==owner&&isEquipped(owner)&&!owner.belongings.lostInventory()
                &&quantity()==1&&whaleOwner()==0&&!isExtractionRaidLoot();
    }
    public int coopCharge(){return charge;}
    public int coopRange(){return (int)maxDist();}
    public boolean coopScryAllowed(Hero owner){
        return coopOwner(owner)&&isIdentified()&&!cursed&&charge>=5
                &&owner.buff(MagicImmune.class)==null&&!WarCommander.protects(owner);
    }

    // The same native ray, distance clamp, cone, discoveries and progression
    // drive both the original selector and the authority (which has no sprite).
    private static final class Scan {
        final int target,cost;
        final float distance;
        final ConeAOE cone;
        Scan(int target,float distance,ConeAOE cone){
            this.target=target;this.distance=distance;this.cone=cone;cost=(int)Math.ceil(distance);
        }
    }
    private Scan plan(Hero owner,int cell){
        Level floor=Dungeon.level;
        if(owner==null||floor==null||cell<0||cell>=floor.length()||cell==owner.pos||charge<5)return null;
        int target=cell;
        float dist=floor.trueDistance(owner.pos,target);
        if(dist>maxDist()||dist<5){
            float limit=Math.min(maxDist(),Math.max(5,dist));
            Ballistica trajectory=new Ballistica(owner.pos,target,Ballistica.WONT_STOP);
            for(int at:trajectory.path){
                float distance=floor.trueDistance(owner.pos,at);
                if(distance>limit)break;
                target=at;dist=distance;
            }
        }
        if(dist<=0||Math.ceil(dist)>charge)return null;
        float angle=Math.round(160*(float)Math.pow(0.95,dist));
        return new Scan(target,dist,new ConeAOE(new Ballistica(owner.pos,target,Ballistica.STOP_TARGET),angle));
    }
    public boolean canScryForCoop(Hero owner,int cell){
        return coopScryAllowed(owner)&&Dungeon.branch==0&&Dungeon.level.insideMap(cell)&&plan(owner,cell)!=null;
    }
    public boolean scryForCoop(Hero owner,int cell){
        if(owner==null||owner.sprite!=null||!Actor.isCurrentActor(owner)||!canScryForCoop(owner,cell))return false;
        Scan scan=plan(owner,cell);
        return scan!=null&&applyScan(owner,scan,true);
    }
    private boolean applyScan(Hero owner,Scan scan,boolean cooperative){
        Level floor=Dungeon.level;
        CoopParty party=cooperative?CoopParty.active():null;
        int discoveredTiles=0,earnedExp=0;
        boolean noticed=false;
        for(int cell:scan.cone.cells){
            if(!cooperative)GameScene.effectOverFog(GameScene.checkedCell(cell,owner.pos));
            if(floor.discoverable[cell]&&!(floor.mapped[cell]||floor.visited[cell])){
                floor.mapped[cell]=true;discoveredTiles++;
            }
            boolean hiddenTrap=floor.hiddenTrapAt(cell);
            boolean discoveredSecret=floor.secret[cell]||hiddenTrap;
            if(discoveredSecret){
                int oldValue=floor.map[cell];
                if(!cooperative)GameScene.discoverTile(cell,oldValue);
                floor.discover(cell,owner);
                if(!cooperative)ScrollOfMagicMapping.discover(cell);
                noticed=true;
                if(hiddenTrap||oldValue==Terrain.SECRET_TRAP)
                    earnedExp+=floor.traps.get(cell) instanceof TenguDartTrap?2:5;
                else if(oldValue==Terrain.SECRET_DOOR)earnedExp+=100;
            }
            if(cooperative){
                // Previously visited terrain may still contain an undisclosed
                // secret that this paid scan has now explicitly uncovered.
                if((floor.visited[cell]||floor.discoverable[cell])&&discoveredSecret)
                    floor.mapped[cell]=true;
                if(floor.mapped[cell])party.noteCoopMappedCell(owner,cell);
                if(floor.discoverable[cell])party.notePersonalMappedCell(owner,cell);
            }
            Char ch=Actor.findChar(cell);
            if(ch!=null&&(ch.alignment!=Char.Alignment.NEUTRAL||ch instanceof Mimic)
                    &&ch.alignment!=owner.alignment&&(!cooperative||!party.contains(ch)&&!WarCommander.protects(ch))){
                Buff.append(owner,CharAwareness.class,5+2*level()).charID=ch.id();
                artifactProc(owner,ch,visiblyUpgraded(),scan.cost);
                if(!owner.fieldOfView[ch.pos]&&ch.buff(CharDetectTracker.class)==null){
                    earnedExp+=20;Buff.affect(ch,CharDetectTracker.class);
                }
            }
            Heap h=floor.heaps.get(cell);
            if(h!=null){
                Buff.append(owner,HeapAwareness.class,5+2*level()).pos=h.pos;
                if(!h.seen)earnedExp+=10;
            }
        }
        exp+=earnedExp+Math.min(discoveredTiles,(int)(2*scan.distance));
        int upgradeExp=50+50*level();
        if(exp>=upgradeExp&&level()<levelCap){
            exp-=upgradeExp;upgrade();Catalog.countUse(TalismanOfForesight.class);
            GLog.p(Messages.get(TalismanOfForesight.class,"levelup"));
        }
        charge-=scan.cost;
        if(cooperative){
            Invisibility.dispelForActor(owner);
            party.recordCoopConeTrace(owner,scan.cone,0xFFB6E3A4);
        }else Invisibility.dispel(owner);
        Talent.onArtifactUsed(owner);
        updateQuickslot();
        if(!cooperative){
            Dungeon.observe();owner.checkVisibleMobs();GameScene.updateFog();
            owner.sprite.zap(scan.target);
        }
        owner.spendAndNext(Actor.TICK);
        if(!cooperative){
            Sample.INSTANCE.play(Assets.Sounds.SCAN);
            if(noticed)Sample.INSTANCE.play(Assets.Sounds.SECRET);
        }
        return true;
    }
    public CellSelector.Listener scry=new CellSelector.Listener(){
        @Override public void onSelect(Integer target){
            if(target==null)return;
            Scan scan=plan(curUser,target);
            if(scan!=null)applyScan(curUser,scan,false);
        }
        @Override public String prompt(){return Messages.get(TalismanOfForesight.class,"prompt");}
    };

	public static class CharDetectTracker extends Buff { }

    private transient Bundle coopPassiveState;
    @Override
    public void activate(Char ch){
        if(coopPassiveState==null){super.activate(ch);return;}
        passiveBuff=passiveBuff();
        if(!passiveBuff.attachTo(ch))throw new IllegalStateException("Cannot restore talisman passive");
        passiveBuff.restoreFromBundle(coopPassiveState);coopPassiveState=null;
    }

	private static final String WARN = "warn";
	
	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(WARN, warn);
        if(CoopParty.active()!=null&&passiveBuff!=null){
            Bundle state=new Bundle();passiveBuff.storeInBundle(state);bundle.put("coop_passive",state);
        }
	}
	
	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		warn = bundle.getBoolean(WARN);
        coopPassiveState=bundle.contains("coop_passive")?bundle.getBundle("coop_passive"):null;
	}
	
	private boolean warn = false;
	
	public class Foresight extends ArtifactBuff{

		@Override
		public boolean act() {
			spend( TICK );

			if (charge < chargeCap
					&& !cursed
					&& target.buff(MagicImmune.class) == null
					&& target instanceof Hero&&Regeneration.regenOn((Hero)target)) {
				// Fully charges in about 1500 turns at +0 and 750 turns at +10.
				float chargeGain = 0.067f + level()*0.0067f;
				chargeGain *= RingOfEnergy.continuousArtifactChargeMultiplier(target);
				partialCharge += chargeGain;

				while (partialCharge >= 1){
					partialCharge--;
					charge++;
					if (charge >= chargeCap) {
						partialCharge = 0;
						GLog.p(Messages.get(TalismanOfForesight.class, "full_charge"));
					}
					updateQuickslot();
				}
			}

			return true;
		}

		public void checkAwareness(){
			boolean smthFound = false;

			int distance = 3;

			int cx = target.pos % Dungeon.level.width();
			int cy = target.pos / Dungeon.level.width();
			int ax = cx - distance;
			if (ax < 0) {
				ax = 0;
			}
			int bx = cx + distance;
			if (bx >= Dungeon.level.width()) {
				bx = Dungeon.level.width() - 1;
			}
			int ay = cy - distance;
			if (ay < 0) {
				ay = 0;
			}
			int by = cy + distance;
			if (by >= Dungeon.level.height()) {
				by = Dungeon.level.height() - 1;
			}

			for (int y = ay; y <= by; y++) {
				for (int x = ax, p = ax + y * Dungeon.level.width(); x <= bx; x++, p++) {

					if ((CoopParty.active()!=null&&target instanceof Hero&&CoopParty.active().contains(target)
                            ?target.fieldOfView[p]:Dungeon.level.heroFOV[p])
							&& (Dungeon.level.secret[p] || Dungeon.level.hiddenTrapAt(p))
							&& Dungeon.level.map[p] != Terrain.SECRET_DOOR) {
						if (Dungeon.level.traps.get(p) != null && Dungeon.level.traps.get(p).canBeSearched) {
							smthFound = true;
						}
					}
				}
			}

			if (smthFound
					&& !cursed
					&& target.buff(MagicImmune.class) == null){
				if (!warn){
					GLog.w( Messages.get(this, "uneasy") );
					if (target instanceof Hero){
						((Hero)target).interrupt();
					}
					warn = true;
				}
			} else {
				warn = false;
			}
		}

		public void charge(int boost){
			if (boost>0&&!cursed&&target.buff(MagicImmune.class)==null
                    &&(CoopParty.active()==null||target instanceof Hero&&coopOwner((Hero)target))) {
                charge = Math.min(chargeCap,charge+Math.min(boost,chargeCap));
				updateQuickslot();
			}
		}

		@Override
		public int icon() {
			if (warn)
				return BuffIndicator.FORESIGHT;
			else
				return BuffIndicator.NONE;
		}
	}

	public static class CharAwareness extends FlavourBuff {

		public int charID;

		private static final String CHAR_ID = "char_id";

		@Override
		public void detach() {
			super.detach();
			Dungeon.observe();
			GameScene.updateFog();
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			charID = bundle.getInt(CHAR_ID);
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(CHAR_ID, charID);
		}

	}

	public static class HeapAwareness extends FlavourBuff {

		public int pos;
		public int depth = Dungeon.depth;
		public int branch = Dungeon.branch;

		private static final String POS = "pos";
		private static final String DEPTH = "depth";
		private static final String BRANCH = "branch";

		@Override
		public void detach() {
			super.detach();
			Dungeon.observe();
			GameScene.updateFog();
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			pos = bundle.getInt(POS);
			depth = bundle.getInt(DEPTH);
			branch = bundle.getInt(BRANCH);
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(POS, pos);
			bundle.put(DEPTH, depth);
			bundle.put(BRANCH, branch);
		}
	}

}
