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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class GravityChaosTracker extends Buff {

	{
		actPriority = BUFF_PRIO-10; //acts after other buffs
	}

	@Override
	public int icon() {
		return BuffIndicator.VERTIGO;
	}

	@Override
	public void tintIcon(Image icon) {
		if (positiveOnly){
			icon.hardlight(0, 1, 0);
		} else {
			icon.hardlight(1, 0, 0);
		}
	}

	//lasts an average of 100 turns, with high variance
	public int left = Random.NormalIntRange(30, 70);

	public boolean positiveOnly;

	int idx;
	//used when tracking characters blocked by other characters
	ArrayList<Char> blocked = new ArrayList<>();

    private boolean cooperative;

    private static boolean eligible(Hero owner,boolean positive,Char ch){
        CoopParty party=CoopParty.active();
        return ch.isAlive()&&!party.incapacitated(ch)&&!Char.hasProp(ch,Char.Property.IMMOVABLE)
                &&!(positive&&ch.alignment==Char.Alignment.ALLY)&&!party.blocksFriendlyEffect(owner,ch);
    }

    /** All positions that this direction can reach before/after native
     * adjacent-body retries. Reject unreviewed pressure for the whole pulse,
     * not a selectively shortened trajectory or another direction. */
    private static boolean directionAllowed(Hero owner,boolean positive,int direction){
        CoopParty party=CoopParty.active();
        if(party==null||owner==null||!party.contains(owner)||party.incapacitated(owner)
                ||!Trap.coopOrdinarySummonFloor())return false;
        for(Char ch:Actor.chars())if(ch.isAlive()){
            if(!party.contains(ch)&&ch.getClass()!=Rat.class||WarCommander.protects(ch))return false;
            if(!eligible(owner,positive,ch)||ch.rooted)continue;
            if(!Dungeon.level.insideMap(ch.pos))return false;
            Ballistica path=new Ballistica(ch.pos,ch.pos+PathFinder.NEIGHBOURS8[direction],Ballistica.STOP_SOLID);
            if(!WandOfBlastWave.coopElementalPathAllowed(ch,path,3))return false;
            for(int i=1;i<=Math.min(path.dist,3);i++){
                int cell=path.path.get(i);
                if(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(cell,
                        com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web.class)>0
                        ||com.shatteredpixel.shatteredpixeldungeon.actors.blobs.BlacksmithWebAnchor.existsAt(cell))return false;
            }
        }
        return true;
    }

    public static boolean coopCanArm(Hero owner,boolean positive){
        CoopParty party=CoopParty.active();
        if(party==null||owner==null||!party.contains(owner))return false;
        for(Hero h:party.heroes())if(h.buff(GravityChaosTracker.class)!=null)return false;
        for(int i=0;i<PathFinder.NEIGHBOURS8.length;i++)if(!directionAllowed(owner,positive,i))return false;
        return true;
    }

    public static void armForCoop(Hero owner,boolean positive){
        if(!Actor.isCurrentActor(owner)||!coopCanArm(owner,positive))
            throw new IllegalStateException("Unsettled native Gravity Chaos");
        GravityChaosTracker tracker=Buff.append(owner,GravityChaosTracker.class);
        tracker.positiveOnly=positive;
        tracker.cooperative=true;
    }

    public boolean ownsCoopPulse(Hero owner,Char ch){
        return cooperative&&CoopParty.active()!=null&&owner!=null&&ch!=null&&target==owner&&Actor.isCurrentActor(this)&&eligible(owner,positiveOnly,ch)
                &&!WarCommander.protects(ch);
    }

    private static final class Push {
        final Char ch;
        final Ballistica path;
        final int distance;
        Push(Char ch,Ballistica path){
            this.ch=ch;this.path=path;
            int d=Math.min(path.dist,3);
            if(ch.rooted||Char.hasProp(ch,Char.Property.IMMOVABLE))d=0;
            if(Char.hasProp(ch,Char.Property.LARGE))for(int i=1;i<=d;i++)if(!Dungeon.level.openSpace[path.path.get(i)]){d=i-1;break;}
            if(d>0&&Actor.findChar(path.path.get(d))!=null)d--;
            distance=d;
        }
    }

    /** Native simultaneous push pass: plan every ray against the same
     * occupancy, commit real landings, retry the original blocked actors
     * using the same direction until no progress. The authority's stable
     * actor IDs replace graphical HashSet ordering; no RNG is drawn in
     * these subpasses and no checkpoint can split a graphical push. */
    private boolean cooperativeAct(){
        Hero owner=target instanceof Hero?(Hero)target:null;
        if(owner==null||CoopParty.active()==null||!CoopParty.active().contains(owner)){
            detach();return true;
        }
        idx=Random.Int(PathFinder.NEIGHBOURS8.length);
        if(!directionAllowed(owner,positiveOnly,idx)){
            // The running effect may encounter new geometry/actors since
            // arming. End explicitly rather than silently rerolling a safe
            // direction or partially applying an unaudited floor action.
            GLog.w(Messages.get(this,"coop_domain_end"));detach();return true;
        }
        ArrayList<Char> remaining=new ArrayList<>();
        for(Char ch:Actor.chars())if(eligible(owner,positiveOnly,ch))remaining.add(ch);
        remaining.sort((a,b)->Integer.compare(a.id(),b.id()));
        boolean first=true;
        do{
            ArrayList<Char> retry=new ArrayList<>();
            ArrayList<Push> pushes=new ArrayList<>();
            for(Char ch:remaining){
                if(!eligible(owner,positiveOnly,ch)||!Actor.chars().contains(ch))continue;
                if(first&&ch instanceof Mob&&((Mob)ch).state==((Mob)ch).SLEEPING)((Mob)ch).state=((Mob)ch).WANDERING;
                Ballistica path=new Ballistica(ch.pos,ch.pos+PathFinder.NEIGHBOURS8[idx],Ballistica.MAGIC_BOLT);
                if(path.dist==1&&Actor.findChar(path.collisionPos)!=null)retry.add(ch);
                else pushes.add(new Push(ch,path));
            }
            for(Push push:pushes){
                if(push.ch instanceof Hero)((Hero)push.ch).interrupt();
                if(push.distance>0)WandOfBlastWave.throwCharForGravity(this,owner,push.ch,push.path,push.distance);
            }
            if(retry.isEmpty()||!first&&pushes.isEmpty())break;
            remaining=retry;first=false;
        }while(true);
        left--;
        if(left<=0){
            GLog.w(Messages.get(CursedWand.class,"gravity_end"));Sample.INSTANCE.play(Assets.Sounds.DEGRADE);detach();
        }else spend(Random.IntRange(1,3));
        return true;
    }

	@Override
	public boolean act() {
        if(CoopParty.active()!=null){
            if(cooperative)return cooperativeAct();
            // Old solo-only tracker data is not a reviewed authority actor.
            detach();return true;
        }

		//wait until all sprites have finished moving
		for (Char ch : Actor.chars()){
			try {
				synchronized (ch.sprite) {
					if (ch.sprite.isMoving) {
						ch.sprite.wait();
					}
				}
			} catch (InterruptedException e) {

			}
		}

		if (!blocked.isEmpty()){
			boolean blockedremoved = false;
			for (Char ch : blocked.toArray(new Char[0])){
				Ballistica path = new Ballistica(ch.pos, ch.pos + PathFinder.NEIGHBOURS8[idx], Ballistica.MAGIC_BOLT);
				if (!(path.dist == 1 && Actor.findChar(path.collisionPos) != null)){
					if (ch instanceof Hero) ((Hero) ch).interrupt();
					WandOfBlastWave.throwChar(ch, path, 3, false, false, this);
					blocked.remove(ch);
					blockedremoved = true;
				}
			}
			if (!blockedremoved || blocked.isEmpty()){
				blocked.clear();
				left--;
				if (left <= 0){
					GLog.w(Messages.get(CursedWand.class, "gravity_end"));
					Sample.INSTANCE.play(Assets.Sounds.DEGRADE);
					detach();
				} else {
					spend(Random.IntRange(1, 3));
				}
				return true;
			} else {
				return true;
			}
		}

		idx = Random.Int(PathFinder.NEIGHBOURS8.length);
		for (Char ch : Actor.chars()){
			if (Char.hasProp(ch, Char.Property.IMMOVABLE) ||
					(positiveOnly && ch.alignment == Char.Alignment.ALLY)){
				continue;
			} else {
				if (ch instanceof Mob && ((Mob) ch).state == ((Mob) ch).SLEEPING){
					((Mob) ch).state = ((Mob) ch).WANDERING;
				}
				Ballistica path = new Ballistica(ch.pos, ch.pos + PathFinder.NEIGHBOURS8[idx], Ballistica.MAGIC_BOLT);
				if (path.dist == 1 && Actor.findChar(path.collisionPos) != null){
					blocked.add(ch);
				} else {
					if (ch instanceof Hero) ((Hero) ch).interrupt();
					WandOfBlastWave.throwChar(ch, path, 3, false, false, this);
				}
			}
		}

		//if anything was blocked, we don't spend here and re-act
		// so we can try to re-push chars blocked by other chars
		if (blocked.isEmpty()){
			left--;
			if (left <= 0){
				GLog.w(Messages.get(CursedWand.class, "gravity_end"));
				Sample.INSTANCE.play(Assets.Sounds.DEGRADE);
				detach();
			} else {
				spend(Random.IntRange(1, 3));
			}
		}
		return true;

	}

	@Override
	public String desc() {
		String desc = Messages.get(this, "desc_intro");
		if (positiveOnly){
			desc += " " + Messages.get(this, "desc_positive");
		}
		desc += "\n\n" + Messages.get(this, "desc_duration");
        if(cooperative)desc+="\n\n"+Messages.get(this,"coop_domain_desc");
		return desc;
	}

	private static final String LEFT = "left";
	private static final String POSITIVE_ONLY = "positive_only";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LEFT, left);
		bundle.put(POSITIVE_ONLY, positiveOnly);
        bundle.put("coop_gravity",cooperative);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		left = bundle.getInt(LEFT);
		positiveOnly = bundle.getBoolean(POSITIVE_ONLY);
        cooperative=bundle.getBoolean("coop_gravity");
	}
}
