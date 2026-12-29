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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.PhaseShift;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite.Glowing;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class LloydsBeacon extends Artifact {

	public static final float TIME_TO_USE = 1;

	public static final String AC_ZAP       = "ZAP";
	public static final String AC_SET		= "SET";
	public static final String AC_RETURN	= "RETURN";
	
	public int returnDepth	= -1;
	public int returnBranch	= 0;
	public int returnPos;
	private boolean returnMarkerValid;
	private boolean returnMarkerReachable;
	
	{
		image = ItemSpriteSheet.ARTIFACT_BEACON;

		levelCap = 3;

		charge = 0;
		chargeCap = 3+level();

		defaultAction = AC_ZAP;
		usesTargeting = true;
	}
	
	private static final String DEPTH	= "depth";
	private static final String BRANCH	= "branch";
	private static final String POS		= "pos";
	private static final String MARKER_VALID = "marker_valid";
	private static final String MARKER_REACHABLE = "marker_reachable";
	
	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
        if(CoopParty.active()!=null&&passiveBuff!=null){
            Bundle state=new Bundle();passiveBuff.storeInBundle(state);bundle.put("coop_passive",state);
        }
		bundle.put( DEPTH, returnDepth );
		if (hasReturnMarker()) {
			refreshReturnMarkerReachability();
			bundle.put( BRANCH, returnBranch );
			bundle.put( POS, returnPos );
			bundle.put( MARKER_VALID, true );
			bundle.put( MARKER_REACHABLE, returnMarkerReachable );
		}
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
        chargeCap=3+level();
        charge=Math.max(0,Math.min(chargeCap,bundle.getInt("charge")));
        coopPassiveState=bundle.contains("coop_passive")?bundle.getBundle("coop_passive"):null;
		returnDepth	= bundle.getInt( DEPTH );
		if (returnDepth != -1
				&& (!bundle.contains(MARKER_VALID) || bundle.getBoolean(MARKER_VALID))
				&& bundle.contains(POS)) {
			returnBranch = bundle.contains(BRANCH) ? bundle.getInt(BRANCH) : 0;
			returnPos = bundle.getInt(POS);
			returnMarkerValid = Dungeon.returnTeleportMarkerLocationAllowed(returnDepth, returnBranch);
			returnMarkerReachable = !bundle.contains(MARKER_REACHABLE)
					|| bundle.getBoolean(MARKER_REACHABLE);
		} else {
			clearReturnMarker();
		}
	}

	public void clearReturnMarkerForNewCycle() {
		clearReturnMarker();
	}

	private boolean hasReturnMarker() {
		return returnDepth != -1 && Dungeon.returnTeleportMarkerAllowed(
				returnDepth, returnBranch, returnMarkerValid);
	}

	private void refreshReturnMarkerReachability() {
		if (Dungeon.sameLocation(returnDepth, returnBranch, Dungeon.depth, Dungeon.branch)) {
			returnMarkerReachable = Dungeon.returnTeleportPositionAllowed(returnPos);
		}
	}

	private void clearReturnMarker() {
		returnDepth = -1;
		returnBranch = 0;
		returnPos = 0;
		returnMarkerValid = false;
		returnMarkerReachable = false;
	}
	
	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		boolean canSetMarker = Dungeon.level != null && !Dungeon.level.locked
				&& Dungeon.returnTeleportMarkerPlacementAllowed();

		if (isEquipped(hero) && charge > 0 && !cursed && hero.buff(MagicImmune.class) == null) {
            actions.add( AC_ZAP );
		    if (canSetMarker) actions.add( AC_SET );
			if (hasReturnMarker()) {
                actions.add( AC_RETURN );
            }
		}else if(isEquipped(hero) && !cursed && hero.buff(MagicImmune.class) == null && canSetMarker){
            actions.add( AC_SET );
        }
		return actions;
	}
	
	@Override
	public void execute( Hero hero, String action ) {
		if (AC_ZAP.equals(action) || AC_SET.equals(action) || AC_RETURN.equals(action)) {
			if (!canUseActiveAction(hero)) {
				usesTargeting = false;
				return;
			}
		}
		super.execute( hero, action );

		if (AC_SET.equals(action) || AC_RETURN.equals(action)) {
			refreshReturnMarkerReachability();
			boolean actionAllowed = AC_SET.equals(action)
					? Dungeon.level != null && !Dungeon.level.locked
							&& Dungeon.returnTeleportMarkerPlacementAllowed()
					: hasReturnMarker() && Dungeon.returnTeleportAllowed(
							returnDepth, returnBranch, returnPos, returnMarkerReachable);
			if (!actionAllowed) {
				GLog.w( Messages.get(this, "preventing") );
				return;
			}
			
			for (int i = 0; i < PathFinder.NEIGHBOURS8.length; i++) {
				Char ch = Actor.findChar(hero.pos + PathFinder.NEIGHBOURS8[i]);
				if (ch != null && ch.alignment == Char.Alignment.ENEMY) {
					GLog.w( Messages.get(this, "creatures") );
					return;
				}
			}
		}

		if (AC_ZAP.equals(action)){
			usesTargeting = true;
			GameScene.selectCell(zapper);

		} else if (AC_SET.equals(action)) {
			Invisibility.dispel();
			returnDepth = Dungeon.depth;
			returnBranch = Dungeon.branch;
			returnPos = hero.pos;
			returnMarkerValid = true;
			returnMarkerReachable = Dungeon.returnTeleportPositionAllowed(returnPos);
			
			hero.spend( LloydsBeacon.TIME_TO_USE );
			hero.busy();
			
			hero.sprite.operate( hero.pos );
			Sample.INSTANCE.play( Assets.Sounds.BEACON );
			
			GLog.i( Messages.get(this, "return") );

		} else if (AC_RETURN.equals(action)) {

			if (charge < 3) {
				GLog.w( Messages.get(this, "no_charge_return") );

			}else{
                Invisibility.dispel();
                charge -= 3;
                gainExp(12);
                updateQuickslot();
				Talent.onArtifactUsed(hero);

				if (Dungeon.sameLocation(returnDepth, returnBranch, Dungeon.depth, Dungeon.branch)) {
                    ScrollOfTeleportation.appear( hero, returnPos );
                    for(Mob m : Dungeon.level.mobs){
                        if (m.pos == hero.pos){
                            //displace mob
                            for(int i : PathFinder.NEIGHBOURS8){
                                if (Actor.findChar(m.pos+i) == null && Dungeon.level.passable[m.pos + i]){
                                    m.pos += i;
                                    m.sprite.point(m.sprite.worldToCamera(m.pos));
                                    break;
                                }
                            }
                        }
                    }
                    Dungeon.level.occupyCell(hero );
                    Dungeon.observe();
                    GameScene.updateFog();
                    hero.spendAndNext( LloydsBeacon.TIME_TO_USE );
                }else {
                    Level.beforeTransition();
					InterlevelScene.mode = InterlevelScene.Mode.RETURN;
					InterlevelScene.returnDepth = returnDepth;
					InterlevelScene.returnBranch = returnBranch;
					InterlevelScene.returnPos = returnPos;
                    Game.switchScene( InterlevelScene.class );
                }
			}
		}
	}

	protected CellSelector.Listener zapper = new  CellSelector.Listener() {

		@Override
		public void onSelect(Integer target) {


			if (target == null || curUser == null) return;
			if (curItem == LloydsBeacon.this) {
				if (!canUseActiveAction(curUser)) return;
			} else if (curItem == null || !curItem.isEquipped(curUser)){
                return;
            }
			if (curUser.buff(MagicImmune.class) != null) {
				GLog.w(Messages.get(Artifact.class, "no_magic"));
				return;
			} else if (charge < 1) {
                GLog.w( Messages.get(LloydsBeacon.class, "no_charge_zap", 1) );
                return;
            }

            Invisibility.dispel();
			charge--;
			gainExp(4);
			updateQuickslot();
			Talent.onArtifactUsed(curUser);

			if (Actor.findChar(target) == curUser){
				ScrollOfTeleportation.teleportChar(curUser);
				curUser.spendAndNext(1f);
			} else {
				final Ballistica bolt = new Ballistica( curUser.pos, target, Ballistica.MAGIC_BOLT );
				final Char ch = Actor.findChar(bolt.collisionPos);

				if (ch == curUser){
					ScrollOfTeleportation.teleportChar(curUser);
					curUser.spendAndNext( 1f );
				} else {
					final Hero caster = curUser;
					Sample.INSTANCE.play( Assets.Sounds.ZAP );
					caster.sprite.zap(bolt.collisionPos);
					caster.busy();

					MagicMissile.boltFromChar(caster.sprite.parent,
							MagicMissile.BEACON,
							caster.sprite,
							bolt.collisionPos,
							new Callback() {
								@Override
								public void call() {
									if (WarCommander.protects(caster)) {
										caster.next();
										return;
									}
									if (ch != null) {
										if (ScrollOfTeleportation.teleportChar(ch)) {
											if (ch.isAlive() && ch.alignment == Char.Alignment.ENEMY) {
												artifactProc(ch, level(), 1);
											}
											if (ch instanceof Mob) {
												if (((Mob) ch).state == ((Mob) ch).HUNTING) {
													((Mob) ch).state = ((Mob) ch).WANDERING;
												}
												((Mob) ch).beckon(Dungeon.level.randomDestination(ch));
											}
										}
									} else {
										GLog.w( Messages.get(PhaseShift.class, "no_target") );
									}
									caster.spendAndNext(1f);
								}
							});

				}


			}

		}

		@Override
		public String prompt() {
			return Messages.get(LloydsBeacon.class, "prompt");
		}
	};

	public void useTrinityTeleport(ClassArmor armor) {
		curUser = Dungeon.hero;
		if (curUser == null || curUser.buff(MagicImmune.class) != null) {
			usesTargeting = false;
			GLog.w(Messages.get(Artifact.class, "no_magic"));
			return;
		}
		charge = Math.max(charge, 1);
		GameScene.selectCell(zapper);
		if (Dungeon.quickslot.contains(armor)) {
			QuickSlotButton.useTargeting(Dungeon.quickslot.getSlot(armor));
		}
	}

    // Only the authoritative owner may use a private marker or spend its charge.
    public int coopCharge(){return charge;}
    public int coopCap(){return 3+level();}
    public int coopMarkerDepth(){return hasReturnMarker()?returnDepth:-1;}
    public int coopMarkerCell(){
        return hasReturnMarker()&&Dungeon.sameLocation(returnDepth,returnBranch,Dungeon.depth,Dungeon.branch)
                &&Dungeon.level!=null&&Dungeon.level.insideMap(returnPos)?returnPos:-1;
    }
    private boolean coopOwner(Hero owner){
        CoopParty party=CoopParty.active();
        return party!=null&&owner!=null&&Dungeon.branch==0&&Dungeon.level!=null
                &&party.contains(owner)&&!party.incapacitated(owner)&&owner.isAlive()
                &&party.ownerOf(this)==owner&&isEquipped(owner)&&!owner.belongings.lostInventory()
                &&quantity()==1&&whaleOwner()==0&&!isExtractionRaidLoot()&&isIdentified()&&!cursed
                &&owner.paralysed==0&&!WarCommander.protects(owner)&&owner.buff(MagicImmune.class)==null;
    }
    private boolean noAdjacentEnemies(Hero owner){
        for(int offset:PathFinder.NEIGHBOURS8){
            int cell=owner.pos+offset;
            if(!Dungeon.level.insideMap(cell)||!Dungeon.level.adjacent(owner.pos,cell))continue;
            Char ch=Actor.findChar(cell);
            if(ch!=null&&ch.alignment==Char.Alignment.ENEMY)return false;
        }
        return true;
    }
    private boolean safeMarker(int cell){
        Level f=Dungeon.level;
        return f.insideMap(cell)&&f.passable[cell]&&!f.pit[cell]&&!f.secret[cell]
                &&f.traps.get(cell)==null&&f.plants.get(cell)==null
                &&com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(cell,
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire.class)==0;
    }
    // Menu hints do not disclose hidden hostiles, traps or occupancy at a remote marker.
    public boolean coopSetHint(Hero owner){
        return coopOwner(owner)&&!Dungeon.level.locked&&Dungeon.returnTeleportMarkerPlacementAllowed();
    }
    public boolean coopReturnHint(Hero owner){
        return coopOwner(owner)&&charge>=3&&coopMarkerCell()>=0&&returnPos!=owner.pos
                &&Dungeon.returnTeleportMarkerPlacementAllowed();
    }
    public boolean coopSetAllowed(Hero owner){
        return coopSetHint(owner)&&safeMarker(owner.pos)&&noAdjacentEnemies(owner);
    }
    public boolean coopReturnAllowed(Hero owner){
        if(!coopReturnHint(owner)||!safeMarker(returnPos)||!noAdjacentEnemies(owner)||Actor.findChar(returnPos)!=null
                ||!Dungeon.returnTeleportAllowed(owner,returnDepth,returnBranch,returnPos,returnMarkerReachable))return false;
        // A private marker must not bypass a newly locked partition or a chasm.
        PathFinder.buildDistanceMap(owner.pos,Dungeon.level.passable);
        return PathFinder.distance[returnPos]!=Integer.MAX_VALUE;
    }
    public boolean coopZapAllowed(Hero owner){return coopOwner(owner)&&charge>0;}
    public boolean canZapForCoop(Hero owner,int cell){
        if(!coopZapAllowed(owner)||!Dungeon.level.insideMap(cell))return false;
        if(cell==owner.pos)return true;
        if(owner.fieldOfView==null||!owner.fieldOfView[cell])return false;
        Char ch=Actor.findChar(cell);
        return ch!=null&&(ch instanceof Mob&&ch.alignment==Char.Alignment.ENEMY&&((Mob)ch).isVisibleEnemyForHero()
                ||CoopParty.active().friendlyTarget(owner,ch))&&ch.isAlive()&&ch.invisible==0&&!WarCommander.protects(ch)
                &&new Ballistica(owner.pos,cell,Ballistica.MAGIC_BOLT).collisionPos==cell;
    }
    public boolean setForCoop(Hero owner){
        if(owner==null||owner.sprite!=null||!Actor.isCurrentActor(owner)||!coopSetAllowed(owner))return false;
        Invisibility.dispelForActor(owner);
        returnDepth=Dungeon.depth;returnBranch=Dungeon.branch;returnPos=owner.pos;
        returnMarkerValid=true;returnMarkerReachable=Dungeon.returnTeleportPositionAllowed(returnPos);
        owner.spendAndNext(TIME_TO_USE);
        return true;
    }
    public boolean returnForCoop(Hero owner){
        if(owner==null||owner.sprite!=null||!Actor.isCurrentActor(owner)||!coopReturnAllowed(owner))return false;
        int old=owner.pos;
        owner.move(returnPos,false);
        if(owner.pos!=returnPos)return false;
        Buff.detach(owner,Roots.class);
        owner.interrupt();
        Invisibility.dispelForActor(owner);
        charge-=3;gainExp(12);Talent.onArtifactUsed(owner);updateQuickslot();
        CoopParty party=CoopParty.active();
        party.refreshVision();
        party.recordWandTrace(owner,new int[0],0xFFC9E6FF,new int[]{owner.id(),old,owner.pos});
        owner.spendAndNext(TIME_TO_USE);
        return true;
    }
    public boolean zapForCoop(Hero owner,int cell){
        if(owner==null||owner.sprite!=null||!Actor.isCurrentActor(owner)||!canZapForCoop(owner,cell))return false;
        Char ch=cell==owner.pos?owner:Actor.findChar(cell);
        int old=ch.pos;
        Ballistica line=ch==owner?null:new Ballistica(owner.pos,cell,Ballistica.MAGIC_BOLT);
        Invisibility.dispelForActor(owner);
        charge--;gainExp(4);Talent.onArtifactUsed(owner);updateQuickslot();
        boolean moved=ch instanceof Hero?ScrollOfTeleportation.teleportBeaconForCoop(owner,(Hero)ch):ScrollOfTeleportation.teleportChar(ch);
        if(ch!=owner&&CoopParty.active().contains(ch))CoopParty.active().noteFriendlyAction(owner,ch);
        if(moved&&ch instanceof Mob){
            Mob mob=(Mob)ch;
            if(mob.isAlive()&&mob.alignment==Char.Alignment.ENEMY)artifactProc(owner,mob,level(),1);
            if(mob.state==mob.HUNTING)mob.state=mob.WANDERING;
            mob.beckon(Dungeon.level.randomDestination(mob));
        }
        int[] edges=line==null?new int[0]:new int[2*Math.min(line.dist,256)];
        for(int i=0;i<edges.length/2;i++){edges[2*i]=line.path.get(i);edges[2*i+1]=line.path.get(i+1);}
        CoopParty.active().recordWandTrace(owner,edges,0xFFC9E6FF,
                moved&&ch.pos!=old?new int[]{ch.id(),old,ch.pos}:new int[0]);
        owner.spendAndNext(TIME_TO_USE);
        return true;
    }

    private transient Bundle coopPassiveState;
    @Override
    public void activate(Char ch){
        if(coopPassiveState!=null){
            passiveBuff=passiveBuff();
            if(!passiveBuff.attachTo(ch))throw new IllegalStateException("Cannot restore beacon passive");
            passiveBuff.restoreFromBundle(coopPassiveState);coopPassiveState=null;
            return;
        }
        super.activate(ch);
    }

	@Override
	protected ArtifactBuff passiveBuff() {
		return new beaconRecharge();
	}
	
	@Override
	public void charge(Hero target, float amount) {
        CoopParty party=CoopParty.active();
        if(party!=null&&(party.ownerOf(this)!=target||!isEquipped(target)))return;
		if (cursed || target.buff(MagicImmune.class) != null) return;
		gainCharge(0.133f*amount, true);
	}


	@Override
	public void onHeroGainExp( float levelPercent, Hero hero ) {
		if (isEquipped( hero ) && !cursed) {
			gainExpCharge(levelPercent, hero);
		}
	}

	@Override
	public Item upgrade() {
		if (level() == levelCap) return this;
		chargeCap = 3 + level() + 1;
		return super.upgrade();
	}

	@Override
	public int visiblyUpgraded() {
		return levelKnown ? (int)(level()*3.5f): 0;
	}

	@Override
	public int buffedVisiblyUpgraded() {
		return visiblyUpgraded();
	}

	@Override
	public String desc() {
		String desc = super.desc();
		if (isEquipped( Dungeon.hero )) {
			if (cursed) {
				desc += "\n\n" + Messages.get(this, "desc_cursed");
			} else {
				desc += "\n\n" + Messages.get(this, "desc_worn");
			}
		}
		if (hasReturnMarker()){
			desc += "\n\n" + Messages.get(this,
					returnBranch == TowerLevel.BRANCH ? "desc_set_tower" : "desc_set",
					returnDepth);
		}
		return desc;
	}
	
	private static final Glowing WHITE = new Glowing( 0xFFFFFF );
	
	@Override
	public Glowing glowing() {
		return hasReturnMarker() ? WHITE : null;
	}

	private void gainCharge(float amount, boolean announceFull) {
		if (charge >= chargeCap || cursed || amount <= 0) {
			return;
		}

		boolean wasFull = charge >= chargeCap;
		partialCharge += amount;
		while (partialCharge >= 1){
			partialCharge--;
			charge++;
			if (charge >= chargeCap){
				partialCharge = 0;
				charge = chargeCap;
				break;
			}
		}

		if (!wasFull && charge >= chargeCap && announceFull) {
			GLog.p( Messages.get(this, "full_charge") );
		}
		updateQuickslot();
	}

	private void gainExp(int amount) {
		if (amount <= 0 || level() >= levelCap) {
			return;
		}

		exp += amount;
		while (level() < levelCap && exp >= 15 + level()*9) {
			exp -= 15 + level()*9;
			upgrade();
			chargeCap = 3 + level();
			Catalog.countUse(LloydsBeacon.class);
			GLog.p( Messages.get(this, "levelup") );
		}
	}


	private void gainExpCharge(float levelPercent, Char target) {
		if (cursed || target.buff(MagicImmune.class) != null) return;
		gainCharge(chargeCap * levelPercent * RingOfEnergy.artifactChargeMultiplier(target), true);
		//gainExp(Math.round((15 + level()*9) * levelPercent));
	}



	public class beaconRecharge extends ArtifactBuff{
		@Override
		public boolean act() {
			if (cursed) {
				if (Random.Float() < 0.01f) {
					Buff.affect(target, Vertigo.class, 10f);
				}
			}

			updateQuickslot();
			spend( TICK );
			return true;
		}

		public void gainCharge(float levelPortion) {
			gainExpCharge(levelPortion, target);
		}
	}
}
