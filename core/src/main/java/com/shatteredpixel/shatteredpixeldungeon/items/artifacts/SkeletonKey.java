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
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SpectralWallParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.CrystalKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.GoldenKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Arrays;

public class SkeletonKey extends Artifact {

	{
		image = ItemSpriteSheet.ARTIFACT_KEY;

		levelCap = 10;

		charge = 3+level()/2;
		partialCharge = 0;
		chargeCap = 3+level()/2;

		defaultAction = AC_INSERT;
	}

	public static final String AC_INSERT = "INSERT";

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		if (isEquipped(hero)
				&& hero.buff(MagicImmune.class) == null
				&& !cursed) {
			actions.add(AC_INSERT);
		}
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);

		if (hero.buff(MagicImmune.class) != null) return;

		if (action.equals(AC_INSERT)){

			curUser = hero;

			if (!isEquipped( hero )) {
				GLog.i( Messages.get(Artifact.class, "need_to_equip") );

			} else if (cursed) {
				GLog.w( Messages.get(this, "cursed") );

			} else {
				GameScene.selectCell(targeter);
			}

		}
	}

	//levels when used, with bonus xp for opening locks that could be opened with keys
	public void gainExp( int xpGain ){
		if (level() == levelCap){
			return;
		}

		exp += xpGain;
		if (exp > 4+level()){
			exp -= 4+level();
			upgrade();
			GLog.p(Messages.get(this, "levelup"));
			Catalog.countUse(SkeletonKey.class);
		}

	}

	private static int findDoorPushCell(int userPos, int target, Char toMove){
		int opposite = target + (target - userPos);
		if (Dungeon.level.insideMap(opposite)
				&& !Dungeon.level.solid[opposite]
				&& Actor.findChar(opposite) == null
				&& (Dungeon.level.openSpace[opposite] || !Char.hasProp(toMove, Char.Property.LARGE))){
			return opposite;
		}
		int pushCell = -1;
		for (int i : PathFinder.NEIGHBOURS8){
			int cell = target + i;
			if (Dungeon.level.insideMap(cell)
					&& !Dungeon.level.solid[cell]
					&& Actor.findChar(cell) == null
					&& (Dungeon.level.openSpace[cell] || !Char.hasProp(toMove, Char.Property.LARGE))
					&& (pushCell == -1 || Dungeon.level.trueDistance(userPos, pushCell) < Dungeon.level.trueDistance(userPos, cell))){
				pushCell = cell;
			}
		}
		return pushCell;
	}

	public CellSelector.Listener targeter = new CellSelector.Listener(){

		@Override
		public void onSelect(Integer target) {

			if (target != null && (Dungeon.level.visited[target] || Dungeon.level.mapped[target])){

				if (target == curUser.pos){
					GLog.w(Messages.get(SkeletonKey.class, "invalid_target"));
					return;
				}

				if (Dungeon.level.adjacent(target, curUser.pos)) {
					if (Dungeon.level.map[target] == Terrain.LOCKED_EXIT){
						GLog.w(Messages.get(SkeletonKey.class, "wont_open"));
						return;
					}
					if (Dungeon.level.map[target] == Terrain.LOCKED_DOOR){
						if (Dungeon.level.locked){
							GLog.w(Messages.get(SkeletonKey.class, "wont_open"));
							return;
						}
						if (charge < 1){
							GLog.i( Messages.get(SkeletonKey.class, "iron_charges") );
							return;
						}
						Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
						curUser.sprite.operate(target, new Callback() {
							@Override
							public void call() {
								Buff.affect(curUser, KeyReplacementTracker.class).processIronLockOpened();
								Level.set(target, Terrain.DOOR);
								GameScene.updateMap(target);
								charge -= 1;
								gainExp(2 + 1);
								Talent.onArtifactUsed(Dungeon.hero);
								curUser.spendAndNext(Actor.TICK);
								curUser.sprite.idle();
							}
						});
						curUser.busy();
						return;

					} else if (Dungeon.level.map[target] == Terrain.HERO_LKD_DR) {

						Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
						curUser.sprite.operate(target, new Callback() {
							@Override
							public void call() {
								Level.set(target, Terrain.DOOR);
								GameScene.updateMap(target);
								//no charge cost, no artifact on-use
								curUser.spendAndNext(Actor.TICK);
								curUser.sprite.idle();
							}
						});
						curUser.busy();
						return;
					} else if (Dungeon.level.map[target] == Terrain.CRYSTAL_DOOR) {

						if (charge < 5) {
							GLog.i(Messages.get(SkeletonKey.class, "crystal_charges"));
							return;
						}
						Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
						curUser.sprite.operate(target, new Callback() {
							@Override
							public void call() {
								Buff.affect(curUser, KeyReplacementTracker.class).processCrystalLockOpened();
								Level.set(target, Terrain.EMPTY);
								GameScene.updateMap(target);
								charge -= 5;
								gainExp(2 + 5);
								Talent.onArtifactUsed(Dungeon.hero);
								Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
								CellEmitter.get( target ).start( Speck.factory( Speck.DISCOVER ), 0.025f, 20 );
								curUser.spendAndNext(Actor.TICK);
								curUser.sprite.idle();

								//if there is a distant well landmark above, remove it, as we just opened the door
								Notes.remove(Notes.Landmark.DISTANT_WELL, Dungeon.depth-1);
							}
						});
						curUser.busy();
						return;
					} else if (Dungeon.level.map[target] == Terrain.DOOR || Dungeon.level.map[target] == Terrain.OPEN_DOOR){

						if (charge < 2) {
							GLog.i(Messages.get(SkeletonKey.class, "lock_charges"));
							return;
						}

						//attempt to knock back char
						if (Actor.findChar(target) != null){

							Char toMove = Actor.findChar(target);

							int pushCell = findDoorPushCell(curUser.pos, target, toMove);

							if (pushCell != -1 && !Char.hasProp(toMove, Char.Property.IMMOVABLE)){
								Ballistica push = new Ballistica(target, pushCell, Ballistica.PROJECTILE);
								WandOfBlastWave.throwChar(toMove, push, 1, false, false, this);
								artifactProc(toMove, visiblyUpgraded(), 2);
							} else {
								GLog.w(Messages.get(SkeletonKey.class, "lock_no_space"));
								return;
							}
						}

						Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
						curUser.sprite.operate(target, new Callback() {
							@Override
							public void call() {
								Level.set(target, Terrain.HERO_LKD_DR);
								GameScene.updateMap(target);
								charge -= 2;
								gainExp(2);
								Talent.onArtifactUsed(Dungeon.hero);
								curUser.spendAndNext(Actor.TICK);
								curUser.sprite.idle();

								//throw items inside the door in random directions
								if (Dungeon.level.heaps.get(target) != null){
									ArrayList<Integer> candidates = new ArrayList<>();
									for (int n : PathFinder.NEIGHBOURS8){
										if (Dungeon.level.passable[target+n]){
											candidates.add(target+n);
										}
									}
									if (!candidates.isEmpty()){
										Heap heap = Dungeon.level.heaps.get(target);
										while (!heap.isEmpty()) {
											Dungeon.level.drop(heap.pickUp(), Random.element(candidates)).sprite.drop(target);
										}
									}
								}
							}
						});
						curUser.busy();
						return;

					} else if (Dungeon.level.heaps.get(target) != null && Dungeon.level.heaps.get(target).type == Heap.Type.LOCKED_CHEST){
						if (charge < 2) {
							GLog.i(Messages.get(SkeletonKey.class, "gold_charges"));
							return;
						}
						Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
						curUser.sprite.operate(target, new Callback() {
							@Override
							public void call() {
								Buff.affect(curUser, KeyReplacementTracker.class).processGoldLockOpened();
								Dungeon.level.heaps.get(target).open(curUser);
								charge -= 2;
								gainExp(2 + 2);
								Talent.onArtifactUsed(Dungeon.hero);
								curUser.spendAndNext(Actor.TICK);
								curUser.sprite.idle();
							}
						});
						curUser.busy();
						return;

					} else if (Dungeon.level.heaps.get(target) != null && Dungeon.level.heaps.get(target).type == Heap.Type.CRYSTAL_CHEST){
						if (charge < 5) {
							GLog.i(Messages.get(SkeletonKey.class, "crystal_charges"));
							return;
						}
						Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
						curUser.sprite.operate(target, new Callback() {
							@Override
							public void call() {
								Buff.affect(curUser, KeyReplacementTracker.class).processCrystalLockOpened();
								Dungeon.level.heaps.get(target).open(curUser);
								charge -= 5;
								gainExp(2 + 5);
								Talent.onArtifactUsed(Dungeon.hero);
								curUser.spendAndNext(Actor.TICK);
								curUser.sprite.idle();
							}
						});
						curUser.busy();
						return;

					}
				}

				if (charge < 2){
					GLog.i(Messages.get(SkeletonKey.class, "wall_charges"));
					return;
				}

				int closest = curUser.pos;
				int closestIdx = -1;

				for (int i = 0; i < PathFinder.CIRCLE8.length; i++){
					int ofs = PathFinder.CIRCLE8[i];
					if (Dungeon.level.trueDistance(target, curUser.pos+ofs) < Dungeon.level.trueDistance(target, closest)){
						closest = curUser.pos+ofs;
						closestIdx = i;
					}
				}

				int knockBackDir = PathFinder.CIRCLE8[closestIdx];

				if (Dungeon.level.solid[closest]){
					GLog.w(Messages.get(SkeletonKey.class, "invalid_target"));
					return;
				}

				int finalClosestIdx = closestIdx;
				Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
				curUser.sprite.operate(target, new Callback() {
					@Override
					public void call() {
						placeWall(curUser.pos+PathFinder.CIRCLE8[finalClosestIdx], knockBackDir);
						placeWall(curUser.pos+PathFinder.CIRCLE8[(finalClosestIdx +7)%8], knockBackDir);
						placeWall(curUser.pos+PathFinder.CIRCLE8[(finalClosestIdx +1)%8], knockBackDir);

						//if we're in a diagonal direction
						if (finalClosestIdx % 2 == 0){
							placeWall(curUser.pos+2*PathFinder.CIRCLE8[(finalClosestIdx +7)%8], knockBackDir);
							placeWall(curUser.pos+2*PathFinder.CIRCLE8[(finalClosestIdx +1)%8], knockBackDir);
						}

						charge -= 2;
						gainExp(2);

						Dungeon.observe();
						GameScene.updateFog();
						Sample.INSTANCE.play(Assets.Sounds.TELEPORT);

						Talent.onArtifactUsed(Dungeon.hero);
						curUser.spendAndNext(Actor.TICK);
						curUser.sprite.idle();
					}
				});
				curUser.busy();

			}

		}

		@Override
		public String prompt() {
			return Messages.get(SkeletonKey.class, "prompt");
		}
	};

    public int coopCharge(){return charge;}
    public int coopCap(){return chargeCap;}
    public boolean coopInsertAllowed(Hero owner){
        CoopParty party=CoopParty.active();
        return party!=null&&owner!=null&&Dungeon.branch==0&&Dungeon.level!=null
                &&party.contains(owner)&&!party.incapacitated(owner)&&owner.isAlive()
                &&party.ownerOf(this)==owner&&isEquipped(owner)&&!owner.belongings.lostInventory()
                &&quantity()==1&&whaleOwner()==0&&!isExtractionRaidLoot()&&isIdentified()&&!cursed
                &&owner.paralysed==0&&!WarCommander.protects(owner)&&owner.buff(MagicImmune.class)==null;
    }

    private enum Insert { IRON, FREE, CRYSTAL, LOCK, GOLD, CRYSTAL_CHEST, WALL }
    private Insert coopInsertPlan(Hero owner,int cell){
        Level f=Dungeon.level;
        if(!coopInsertAllowed(owner)||!f.insideMap(cell)||cell==owner.pos
                ||owner.fieldOfView==null||!owner.fieldOfView[cell]
                ||!(f.visited[cell]||f.mapped[cell]))return null;
        if(f.getTransition(cell)!=null||f.map[cell]==Terrain.LOCKED_EXIT)return null;
        if(f.adjacent(owner.pos,cell)){
            int terrain=f.map[cell];
            if(terrain==Terrain.LOCKED_DOOR)return !f.locked&&charge>=1?Insert.IRON:null;
            if(terrain==Terrain.HERO_LKD_DR)return Insert.FREE;
            if(terrain==Terrain.CRYSTAL_DOOR)return !f.locked&&charge>=5?Insert.CRYSTAL:null;
            if(terrain==Terrain.DOOR||terrain==Terrain.OPEN_DOOR)
                return charge>=2&&coopDoorAllowed(owner,cell)?Insert.LOCK:null;
            Heap h=f.heaps.get(cell);
            if(h!=null&&h.type==Heap.Type.LOCKED_CHEST)return !f.locked&&charge>=2?Insert.GOLD:null;
            if(h!=null&&h.type==Heap.Type.CRYSTAL_CHEST)return !f.locked&&charge>=5?Insert.CRYSTAL_CHEST:null;
        }
        int[] walls=coopWallCells(owner,cell);
        return charge>=2&&walls!=null&&coopWallPushes(owner,walls)!=null?Insert.WALL:null;
    }

    // Native 3/5-cell shape. Validate the entire footprint before changing the
    // shared floor, including unseen cells, occupied allies and stair triggers.
    private int[] coopWallCells(Hero owner,int target){
        Level f=Dungeon.level;
        int closest=owner.pos,idx=-1;
        for(int i=0;i<PathFinder.CIRCLE8.length;i++){
            int c=owner.pos+PathFinder.CIRCLE8[i];
            if(f.insideMap(c)&&f.trueDistance(target,c)<f.trueDistance(target,closest)){closest=c;idx=i;}
        }
        if(idx<0||f.solid[closest])return null;
        int left=PathFinder.CIRCLE8[(idx+7)%8],right=PathFinder.CIRCLE8[(idx+1)%8];
        int[] proposed=idx%2==0?new int[]{closest,owner.pos+left,owner.pos+right,owner.pos+2*left,owner.pos+2*right}
                :new int[]{closest,owner.pos+left,owner.pos+right};
        int[] cells=new int[proposed.length];int count=0;
        for(int c:proposed){
            if(!f.insideMap(c))continue;
            Blob wall=f.blobs.get(KeyWall.class);
            if(f.solid[c]&&(wall==null||wall.cur==null||wall.cur[c]<=0))continue;
            if(!owner.fieldOfView[c]||f.getTransition(c)!=null||f.pit[c]||f.secret[c]
                    ||f.traps.get(c)!=null||f.plants.get(c)!=null||f.heaps.get(c)!=null)return null;
            cells[count++]=c;
        }
        return count==0?null:Arrays.copyOf(cells,count);
    }
    // Preserve native hostile displacement for audited uncomplicated landings.
    // Do not invoke unverified trap/plant/chasm or special boss movement callbacks.
    private boolean coopPushable(Hero owner,Char ch){
        return ch!=null&&ch.isAlive()&&(ch instanceof Mob&&ch.alignment==Char.Alignment.ENEMY&&((Mob)ch).isVisibleEnemyForHero()
                ||CoopParty.active().friendlyTarget(owner,ch))&&ch.invisible==0&&!ch.rooted
                &&!ch.rejectsAttackDelivery(owner)&&!Char.hasProp(ch,Char.Property.IMMOVABLE)
                &&!Char.hasProp(ch,Char.Property.BOSS)&&!WarCommander.protects(ch);
    }
    private boolean coopClearLanding(Hero owner,int cell){
        Level f=Dungeon.level;
        if(!f.insideMap(cell)||!owner.fieldOfView[cell]||!f.passable[cell]||f.solid[cell]
                ||f.pit[cell]||f.secret[cell]||f.getTransition(cell)!=null||f.traps.get(cell)!=null
                ||f.plants.get(cell)!=null||f.heaps.get(cell)!=null||Actor.findChar(cell)!=null)return false;
        int t=f.map[cell];
        if(t!=Terrain.EMPTY&&t!=Terrain.EMPTY_DECO&&t!=Terrain.GRASS&&t!=Terrain.CUSTOM_DECO_EMPTY)return false;
        for(Blob b:f.blobs.values())if(b.volume>0&&b.cur!=null&&b.cur[cell]>0)return false;
        return true;
    }
    private int coopDoorPush(Hero owner,int cell,Char ch){
        if(!coopPushable(owner,ch))return -1;
        int dest=findDoorPushCell(owner.pos,cell,ch);
        if(dest<0||!coopClearLanding(owner,dest))return -1;
        return new Ballistica(cell,dest,Ballistica.PROJECTILE).dist>=1?dest:-1;
    }
    private ArrayList<Integer> coopScatterCells(Hero owner,int cell){
        ArrayList<Integer> cells=new ArrayList<>();
        for(int n:PathFinder.NEIGHBOURS8)if(coopClearLanding(owner,cell+n))cells.add(cell+n);
        return cells;
    }
    private boolean coopDoorAllowed(Hero owner,int cell){
        Char ch=Actor.findChar(cell);
        if(ch!=null&&coopDoorPush(owner,cell,ch)<0)return false;
        Heap heap=Dungeon.level.heaps.get(cell);
        if(heap==null)return true;
        if(heap.type!=Heap.Type.HEAP||heap.hidden||heap.haunted)return false;
        for(Item item:heap.items)if(item==null||com.shatteredpixel.shatteredpixeldungeon.Challenges.isItemBlocked(item))return false;
        ArrayList<Integer> landings=coopScatterCells(owner,cell);
        if(ch!=null)landings.remove(Integer.valueOf(coopDoorPush(owner,cell,ch)));
        return !landings.isEmpty();
    }
    private int[] coopWallPushes(Hero owner,int[] cells){
        Level f=Dungeon.level;
        int closest=cells[0],dir=closest-owner.pos;
        int[] pushes=new int[cells.length*3];int n=0;
        for(int c:cells){
            Char ch=Actor.findChar(c);if(ch==null)continue;
            int dest=c+dir;
            if(!coopPushable(owner,ch)||!coopClearLanding(owner,dest)||!f.adjacent(c,dest)
                    ||Char.hasProp(ch,Char.Property.LARGE)&&!f.openSpace[dest])return null;
            for(int wall:cells)if(wall==dest)return null;
            for(int i=2;i<n;i+=3)if(pushes[i]==dest)return null;
            if(new Ballistica(c,dest,Ballistica.PROJECTILE).dist<1)return null;
            pushes[n++]=ch.id();pushes[n++]=c;pushes[n++]=dest;
        }
        return Arrays.copyOf(pushes,n);
    }
    private boolean coopPush(int[] pushes){
        // These disjoint one-cell moves have all been preflighted on the same
        // actor boundary and cannot interleave with another player's input.
        for(int i=0;i<pushes.length;i+=3){
            Char ch=(Char)Actor.findById(pushes[i]);
            int dest=pushes[i+2];
            WandOfBlastWave.placeKnockbackImmediately(ch,new Ballistica(ch.pos,dest,Ballistica.PROJECTILE),1,this,(ok,dist)->{});
            if(ch.pos!=dest)return false;
        }
        return true;
    }
    public boolean canInsertForCoop(Hero owner,int cell){return coopInsertPlan(owner,cell)!=null;}
    public boolean insertForCoop(Hero owner,int cell){
        if(owner==null||owner.sprite!=null||!Actor.isCurrentActor(owner))return false;
        Insert action=coopInsertPlan(owner,cell);
        if(action==null)return false;
        int cost=0,xp=0;int[] pushes=new int[0];
        switch(action){
            case IRON:
                Buff.affect(owner,KeyReplacementTracker.class).processIronLockOpened();
                Level.set(cell,Terrain.DOOR);cost=1;xp=3;break;
            case FREE:Level.set(cell,Terrain.DOOR);break;
            case CRYSTAL:
                Buff.affect(owner,KeyReplacementTracker.class).processCrystalLockOpened();
                Level.set(cell,Terrain.EMPTY);Notes.remove(Notes.Landmark.DISTANT_WELL,Dungeon.depth-1);cost=5;xp=7;break;
            case LOCK:
                Char occupant=Actor.findChar(cell);
                if(occupant!=null){
                    pushes=new int[]{occupant.id(),cell,coopDoorPush(owner,cell,occupant)};
                    if(pushes[2]<0||!coopPush(pushes))return false;
                }
                Heap heap=Dungeon.level.heaps.get(cell);
                if(heap!=null){
                    ArrayList<Integer> landings=coopScatterCells(owner,cell);
                    // The pushed enemy may use the sole landing; the original
                    // door preflight requires another landing if loot is present.
                    if(landings.isEmpty())throw new IllegalStateException("key scatter preflight mismatch");
                    while(!heap.isEmpty()){
                        Item item=heap.pickUp(); // ground handles are bound to the old cell
                        Dungeon.level.drop(item,Random.element(landings));
                    }
                }
                Level.set(cell,Terrain.HERO_LKD_DR);cost=2;xp=2;break;
            case GOLD:
                Buff.affect(owner,KeyReplacementTracker.class).processGoldLockOpened();
                Dungeon.level.heaps.get(cell).open(owner);cost=2;xp=4;break;
            case CRYSTAL_CHEST:
                Buff.affect(owner,KeyReplacementTracker.class).processCrystalLockOpened();
                Dungeon.level.heaps.get(cell).open(owner);cost=5;xp=7;break;
            case WALL:
                int[] cells=coopWallCells(owner,cell);
                if(cells==null)return false;
                pushes=coopWallPushes(owner,cells);
                if(pushes==null||!coopPush(pushes))return false;
                for(int c:cells)GameScene.add(Blob.seed(c,10,KeyWall.class));
                cost=2;xp=2;break;
        }
        for(int i=0;i<pushes.length;i+=3){
            Actor actor=Actor.findById(pushes[i]);
            if(actor instanceof Char){CoopParty.active().noteFriendlyAction(owner,(Char)actor);artifactProc(owner,(Char)actor,visiblyUpgraded(),2);}
        }
        if(pushes.length>0)CoopParty.active().recordWandTrace(owner,new int[0],0xFF70DCD9,pushes);
        if(cost>0){charge-=cost;gainExp(xp);Talent.onArtifactUsed(owner);}
        updateQuickslot();GameScene.updateMap(cell);
        CoopParty.active().refreshVision();
        owner.spendAndNext(Actor.TICK);
        return true;
    }

    // Notes are shared. Recount only previously tracked types before dropping
    // redundant keys, even when the collecting player never owned the artifact.
    public static void processCoopSharedKeyPickup(){
        CoopParty party=CoopParty.active();
        if(party==null)return;
        for(Hero h:party.heroes()){
            KeyReplacementTracker tracker=h.buff(KeyReplacementTracker.class);
            if(tracker!=null){tracker.refreshTrackedKeysForCurrentFloor();tracker.processExcessKeys();}
        }
    }

    private transient Bundle coopPassiveState;
    @Override public void storeInBundle(Bundle bundle){
        super.storeInBundle(bundle);
        if(CoopParty.active()!=null&&passiveBuff!=null){
            Bundle state=new Bundle();passiveBuff.storeInBundle(state);bundle.put("coop_passive",state);
        }
    }
    @Override public void restoreFromBundle(Bundle bundle){
        super.restoreFromBundle(bundle);
        chargeCap=3+level()/2;charge=Math.max(0,Math.min(chargeCap,bundle.getInt("charge")));
        coopPassiveState=bundle.contains("coop_passive")?bundle.getBundle("coop_passive"):null;
    }
    @Override public void activate(Char ch){
        if(coopPassiveState!=null){
            passiveBuff=passiveBuff();
            if(!passiveBuff.attachTo(ch))throw new IllegalStateException("Cannot restore key passive");
            passiveBuff.restoreFromBundle(coopPassiveState);coopPassiveState=null;
            return;
        }
        super.activate(ch);
    }

	@Override
	protected ArtifactBuff passiveBuff() {
		return new keyRecharge();
	}

	@Override
	public void charge(Hero target, float amount) {
        CoopParty party=CoopParty.active();
        if(party!=null&&(party.ownerOf(this)!=target||!isEquipped(target)))return;
		if (charge < chargeCap && !cursed && target.buff(MagicImmune.class) == null){
			partialCharge += 0.133f*amount;
			while (partialCharge >= 1){
				partialCharge--;
				charge++;
			}
			if (charge >= chargeCap){
                if(party!=null)charge=chargeCap;
				partialCharge = 0;
			}
			updateQuickslot();
		}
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

	public class keyRecharge extends ArtifactBuff {
		@Override
		public boolean act() {
			if (charge < chargeCap
					&& !cursed
					&& target.buff(MagicImmune.class) == null
					&& (CoopParty.active()==null?Regeneration.regenOn():Regeneration.regenOn((Hero)target))) {
				//120 turns to charge at full, 60 turns to charge at 0/8
				float chargeGain = 1 / (120f - (chargeCap - charge)*7.5f);
				chargeGain *= RingOfEnergy.continuousArtifactChargeMultiplier(target);
				partialCharge += chargeGain;

				while (partialCharge >= 1) {
					partialCharge --;
					charge ++;

					if (charge == chargeCap){
						partialCharge = 0;
					}
				}
			}

			updateQuickslot();

			spend( TICK );

			return true;
		}
	}

	@Override
	public Item upgrade() {
		chargeCap = 3 + (level()+1)/2;
		return super.upgrade();
	}

	private void placeWall(int pos, int knockbackDIR ){
		Blob wall = Dungeon.level.blobs.get(KeyWall.class);
		if (!Dungeon.level.solid[pos] || (wall != null && wall.cur[pos] > 0)) {
			GameScene.add(Blob.seed(pos, 10, KeyWall.class));

			Char ch = Actor.findChar(pos);
			if (ch != null && ch.alignment == Char.Alignment.ENEMY){
				WandOfBlastWave.throwChar(ch, new Ballistica(pos, pos+knockbackDIR, Ballistica.PROJECTILE), 1, false, false, this);
				artifactProc(ch, visiblyUpgraded(), 2);
			}
		}
	}

	public static class KeyWall extends Blob {

		{
			alwaysVisible = true;
		}

		@Override
		protected void evolve() {

			int cell;
			boolean cellEnded = false;

			Level l = Dungeon.level;
			for (int i = area.left; i < area.right; i++){
				for (int j = area.top; j < area.bottom; j++){
					cell = i + j*l.width();
					off[cell] = cur[cell] > 0 ? cur[cell] - 1 : 0;

					if (cur[cell] > 0 && off[cell] == 0){
						cellEnded = true;
					}

					//caps at 10 turns
					off[cell] = Math.min(off[cell], 9);

					volume += off[cell];

					if (off[cell] == 0 && cur[cell] > 0){
						updateCellFlags(l, cell, off[cell]);
					}
				}
			}

			if (cellEnded){
                if(CoopParty.active()!=null)CoopParty.active().refreshVision();
                else Dungeon.observe();
			}
		}

		@Override
		public void seed(Level level, int cell, int amount) {
			super.seed(level, cell, amount);
			updateCellFlags(level, cell, cur[cell]);
		}

		@Override
		public void clear(int cell) {
			super.clear(cell);
			if (cur == null) return;
			updateCellFlags(Dungeon.level, cell, cur[cell]);
		}

		@Override
		public void fullyClear() {
			super.fullyClear();
			Dungeon.level.buildFlagMaps();
		}

		@Override
		public void onBuildFlagMaps(Level l) {
			if (volume > 0){
				for (int i=0; i < l.length(); i++) {
					if (cur[i] > 0) {
						l.losBlocking[i] = true;
						l.solid[i] = true;
						l.passable[i] = false;
						l.avoid[i] = false;
					}
				}
			}
		}

		private void updateCellFlags(Level l, int cell, int amount) {
			l.losBlocking[cell] = amount > 0 || (Terrain.flags[l.map[cell]] & Terrain.LOS_BLOCKING) != 0;
			l.solid[cell] = amount > 0 || (Terrain.flags[l.map[cell]] & Terrain.SOLID) != 0;
			l.passable[cell] = amount == 0 && (Terrain.flags[l.map[cell]] & Terrain.PASSABLE) != 0;
			l.avoid[cell] = amount == 0 && (Terrain.flags[l.map[cell]] & Terrain.AVOID) != 0;
			l.updateOpenSpace(cell);
		}

		@Override
		public void use(BlobEmitter emitter) {
			super.use( emitter );
			emitter.pour(SpectralWallParticle.FACTORY, 0.05f );
		}

		@Override
		public String tileDesc() {
			return Messages.get(this, "desc");
		}

	}

	public static class KeyReplacementTracker extends Buff {

		public int[] ironKeysNeeded, goldenKeysNeeded, crystalKeysNeeded;
		private int[] towerIronKeysNeeded, towerGoldenKeysNeeded, towerCrystalKeysNeeded;

		{
			revivePersists = true;
			ironKeysNeeded = newKeyArray(26);
			goldenKeysNeeded = newKeyArray(26);
			crystalKeysNeeded = newKeyArray(26);
			towerIronKeysNeeded = newKeyArray(31);
			towerGoldenKeysNeeded = newKeyArray(31);
			towerCrystalKeysNeeded = newKeyArray(31);
		}

		private static int[] newKeyArray(int length) {
			int[] result = new int[length];
			Arrays.fill(result, -1);
			return result;
		}

		private void ensureTowerArrays() {
			if (towerIronKeysNeeded == null || towerIronKeysNeeded.length != 31) {
				towerIronKeysNeeded = newKeyArray(31);
			}
			if (towerGoldenKeysNeeded == null || towerGoldenKeysNeeded.length != 31) {
				towerGoldenKeysNeeded = newKeyArray(31);
			}
			if (towerCrystalKeysNeeded == null || towerCrystalKeysNeeded.length != 31) {
				towerCrystalKeysNeeded = newKeyArray(31);
			}
		}

		private boolean tracksCurrentLocation() {
			if (Dungeon.depth < 0) return false;
			if (Dungeon.branch == TowerLevel.BRANCH) {
				ensureTowerArrays();
				return Dungeon.depth < towerIronKeysNeeded.length;
			}
			return Dungeon.branch == 0 && Dungeon.depth < ironKeysNeeded.length;
		}

		private int[] ironKeysForLocation() {
			return Dungeon.branch == TowerLevel.BRANCH ? towerIronKeysNeeded : ironKeysNeeded;
		}

		private int[] goldenKeysForLocation() {
			return Dungeon.branch == TowerLevel.BRANCH ? towerGoldenKeysNeeded : goldenKeysNeeded;
		}

		private int[] crystalKeysForLocation() {
			return Dungeon.branch == TowerLevel.BRANCH ? towerCrystalKeysNeeded : crystalKeysNeeded;
		}

		public void setupKeysForDepth(){
			if (!tracksCurrentLocation() || Dungeon.level == null) return;
			int[] ironKeys = ironKeysForLocation();
			int[] goldenKeys = goldenKeysForLocation();
			ironKeys[Dungeon.depth] = 0;
			goldenKeys[Dungeon.depth] = 0;
			setupCrystalKeysForDepth();

			for (Heap h : Dungeon.level.heaps.valueList()){
				if (h.type == Heap.Type.LOCKED_CHEST){
					goldenKeys[Dungeon.depth]++;
				}
			}

			for (int i = 0; i < Dungeon.level.length(); i++){
				if (Dungeon.level.map[i] == Terrain.LOCKED_DOOR){
					ironKeys[Dungeon.depth]++;
				}
			}
		}

		public void setupCrystalKeysForDepth() {
			if (!tracksCurrentLocation() || Dungeon.level == null) return;
			int needed = 0;
			for (Heap heap : Dungeon.level.heaps.valueList()) {
				if (heap.type == Heap.Type.CRYSTAL_CHEST) needed++;
			}
			for (int terrain : Dungeon.level.map) {
				if (terrain == Terrain.CRYSTAL_DOOR) needed++;
			}
			crystalKeysForLocation()[Dungeon.depth] = needed;
		}

		//used if a level was reset, e.g. via unblessed ankh vs. boss
		public void clearDepth(){
			if (!tracksCurrentLocation()) return;
			ironKeysForLocation()[Dungeon.depth] = -1;
			goldenKeysForLocation()[Dungeon.depth] = -1;
			crystalKeysForLocation()[Dungeon.depth] = -1;
		}

        public void refreshTrackedKeysForCurrentFloor(){
            if(!tracksCurrentLocation()||Dungeon.level==null)return;
            int d=Dungeon.depth;
            boolean iron=ironKeysForLocation()[d]>=0,gold=goldenKeysForLocation()[d]>=0,crystal=crystalKeysForLocation()[d]>=0;
            if(!iron&&!gold&&!crystal)return;
            setupKeysForDepth();
            if(!iron)ironKeysForLocation()[d]=-1;
            if(!gold)goldenKeysForLocation()[d]=-1;
            if(!crystal)crystalKeysForLocation()[d]=-1;
        }

		public void processIronLockOpened(){
			if (!tracksCurrentLocation()) return;
            if(CoopParty.active()!=null)refreshTrackedKeysForCurrentFloor();
			int[] ironKeys = ironKeysForLocation();
			if (ironKeys[Dungeon.depth] == -1){
				setupKeysForDepth();
			}
			ironKeys[Dungeon.depth] -= 1;
			processExcessKeys();
		}

		public void processGoldLockOpened(){
			if (!tracksCurrentLocation()) return;
            if(CoopParty.active()!=null)refreshTrackedKeysForCurrentFloor();
			int[] goldenKeys = goldenKeysForLocation();
			if (goldenKeys[Dungeon.depth] == -1){
				setupKeysForDepth();
			}
			goldenKeys[Dungeon.depth] -= 1;
			processExcessKeys();
		}

		public void processCrystalLockOpened(){
			if (!tracksCurrentLocation()) return;
            if(CoopParty.active()!=null)refreshTrackedKeysForCurrentFloor();
			int[] crystalKeys = crystalKeysForLocation();
			if (crystalKeys[Dungeon.depth] == -1){
				setupKeysForDepth();
			}
			crystalKeys[Dungeon.depth] -= 1;
			processExcessKeys();
		}

		public void processExcessKeys(){
			if (!tracksCurrentLocation()) return;
			int keysNeeded = ironKeysForLocation()[Dungeon.depth];
			boolean removed = false;
			if (keysNeeded >= 0) {
				while (Notes.keyCount(new IronKey(Dungeon.depth)) > keysNeeded) {
					Notes.remove(new IronKey(Dungeon.depth));
					removed = true;
				}
			}
			keysNeeded = goldenKeysForLocation()[Dungeon.depth];
			if (keysNeeded >= 0) {
				while (Notes.keyCount(new GoldenKey(Dungeon.depth)) > keysNeeded) {
					Notes.remove(new GoldenKey(Dungeon.depth));
					removed = true;
				}
			}
			keysNeeded = crystalKeysForLocation()[Dungeon.depth];
			if (keysNeeded >= 0) {
				while (Notes.keyCount(new CrystalKey(Dungeon.depth)) > keysNeeded) {
					Notes.remove(new CrystalKey(Dungeon.depth));
					removed = true;
				}
			}
			if (removed){
				GameScene.updateKeyDisplay();
				GLog.i(Messages.get(SkeletonKey.class, "discard"));
			}
		}

		public static String IRON_NEEDED = "iron_needed";
		public static String GOLDEN_NEEDED = "golden_needed";
		public static String CRYSTAL_NEEDED = "crystal_needed";
		public static String TOWER_IRON_NEEDED = "tower_iron_needed";
		public static String TOWER_GOLDEN_NEEDED = "tower_golden_needed";
		public static String TOWER_CRYSTAL_NEEDED = "tower_crystal_needed";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(IRON_NEEDED, ironKeysNeeded);
			bundle.put(GOLDEN_NEEDED, goldenKeysNeeded);
			bundle.put(CRYSTAL_NEEDED, crystalKeysNeeded);
			bundle.put(TOWER_IRON_NEEDED, towerIronKeysNeeded);
			bundle.put(TOWER_GOLDEN_NEEDED, towerGoldenKeysNeeded);
			bundle.put(TOWER_CRYSTAL_NEEDED, towerCrystalKeysNeeded);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			ironKeysNeeded = bundle.getIntArray(IRON_NEEDED);
			goldenKeysNeeded = bundle.getIntArray(GOLDEN_NEEDED);
			crystalKeysNeeded = bundle.getIntArray(CRYSTAL_NEEDED);
			if (bundle.contains(TOWER_IRON_NEEDED)) {
				towerIronKeysNeeded = bundle.getIntArray(TOWER_IRON_NEEDED);
				towerGoldenKeysNeeded = bundle.getIntArray(TOWER_GOLDEN_NEEDED);
				towerCrystalKeysNeeded = bundle.getIntArray(TOWER_CRYSTAL_NEEDED);
			}
			ensureTowerArrays();
		}

	}
}
