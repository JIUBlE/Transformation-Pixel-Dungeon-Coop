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
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ShadowCaster;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Halo;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Point;
import com.watabou.utils.PointF;

import java.util.ArrayList;

public class SuperNovaTracker extends Buff {

	public int pos;
	private int depth = Dungeon.depth;
	private int branch = Dungeon.branch;

	private int turnsLeft = 10;
	private int warningRadius = -1;
	public boolean harmsAllies = true;

	private boolean[] fieldOfView;
	private NovaVFX halo;
	private transient ArrayList<TargetedCell> warnings = new ArrayList<>();
	private boolean armed;
	private transient boolean restoreWarningsBeforeNextTurn;
	private transient float restoredNextActDelay;

	private static final int DIST = 8;
    private boolean cooperative;
    private transient boolean detonating;

    private static boolean[] sight(int cell,int radius) {
        boolean[] visible=new boolean[Dungeon.level.length()];
        Point c=Dungeon.level.cellToPoint(cell);
        ShadowCaster.castShadow(c.x,c.y,Dungeon.level.width(),visible,Dungeon.level.solid,radius);
        return visible;
    }

    public boolean cooperativeTimedNova(){return cooperative&&armed;}
    private boolean currentFloor(){return Dungeon.level!=null&&depth==Dungeon.depth&&branch==Dungeon.branch;}
    public int coopWarningRadius(){return warningRadius;}
    public float remainingTurns(){return Math.max(0f,cooldown())+Math.max(0,turnsLeft);}
    public boolean[] coopWarningCells(){
        return cooperativeTimedNova()&&currentFloor()&&fieldOfView!=null&&fieldOfView.length==Dungeon.level.length()?fieldOfView.clone():null;
    }
    @Override public int icon(){return cooperative?BuffIndicator.TARGETED:super.icon();}
    @Override public String iconTextDisplay(){return cooperative?Integer.toString((int)Math.ceil(remainingTurns())):super.iconTextDisplay();}
    @Override public String name(){return cooperative?Messages.get(this,"coop_name"):super.name();}
    @Override public String desc(){return cooperative?Messages.get(this,"coop_desc",Messages.decimalFormat("#.##",remainingTurns())):super.desc();}
    @Override public void tintIcon(com.watabou.noosa.Image icon){
        if(cooperative)icon.hardlight(harmsAllies?1:0,harmsAllies?0:1,0);
    }

    public static boolean coopCanArm(Hero owner,int cell,boolean positive){
        CoopParty party=CoopParty.active();
        if(party==null||owner==null||!party.contains(owner)||party.incapacitated(owner)
                ||owner.isImmune(SuperNovaTracker.class)||!com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap.coopOrdinarySummonFloor()
                ||!Dungeon.level.insideMap(cell)||Dungeon.level.solid[cell])return false;
        for(Actor a:Actor.all())if(a instanceof SuperNovaTracker&&((SuperNovaTracker)a).cooperativeTimedNova())return false;
        return Bomb.coopSuperNovaDomain(owner,sight(cell,DIST),positive);
    }

    public static void armForCoop(Hero owner,int cell,boolean positive){
        if(!Actor.isCurrentActor(owner)||!coopCanArm(owner,cell,positive))
            throw new IllegalStateException("Unsettled native Supernova");
        SuperNovaTracker nova=new SuperNovaTracker();
        nova.arm(cell,!positive);nova.cooperative=true;nova.updateFieldOfView(1);
        if(!nova.attachTo(owner))throw new IllegalStateException("Verified native Supernova could not attach");
    }

    public boolean ownsCoopDetonation(Hero owner){
        CoopParty party=CoopParty.active();
        return cooperativeTimedNova()&&detonating&&currentFloor()&&owner!=null&&target==owner&&party!=null
                &&party.contains(owner)&&Actor.isCurrentActor(this);
    }

    private boolean cooperativeAct(){
        CoopParty party=CoopParty.active();
        Hero owner=target instanceof Hero?(Hero)target:null;
        if(!cooperativeTimedNova()||party==null||owner==null||!party.contains(owner)){detach();return true;}
        if(!currentFloor()){spend(TICK);return true;}
        updateFieldOfView();
        if(turnsLeft>0){turnsLeft--;spend(TICK);return true;}

        // Revalidate the complete possible chain before any bomb is
        // committed, including newly opened chest contents and death loot.
        if(!Bomb.coopSuperNovaDomain(owner,fieldOfView,!harmsAllies)){
            GLog.w(Messages.get(this,"coop_domain_end"));detach();return true;
        }
        if(!harmsAllies)for(Char ch:Actor.chars())if(ch.isAlive()&&ch.alignment==Char.Alignment.ALLY)
            Buff.affect(ch,NovaBombImmune.class,0f);
        // Keep this due actor attached throughout all native bomb centers.
        // Downing either participant cannot split a synchronously resolving
        // environmental action or change its responsible caster.
        detonating=true;
        try{
            for(int i=0;i<Dungeon.level.length();i++)if(fieldOfView[i]&&!Dungeon.level.solid[i]){
                if(!new Bomb.ConjuredBomb().explodeForSuperNova(this,owner,i))
                    throw new IllegalStateException("Verified Supernova blast domain changed");
                Dungeon.level.destroy(i);
            }
            party.refreshVision();
        }finally{detonating=false;detach();}
        return true;
    }

	public void arm(int pos, boolean harmsAllies) {
		this.pos = pos;
		this.harmsAllies = harmsAllies;
		depth = Dungeon.depth;
		branch = Dungeon.branch;
		warningRadius = -1;
		armed = true;
	}

	@Override
	public boolean act() {
        if(CoopParty.active()!=null)return cooperativeAct();
		if (restoreWarningsBeforeNextTurn) {
			restoreWarningsBeforeNextTurn = false;
			if (armed && Dungeon.level != null && depth == Dungeon.depth && branch == Dungeon.branch) {
				updateFieldOfView(Math.max(0, warningRadius));
				updateHalo();
				refreshWarnings();
			} else {
				clearWarnings();
				clearHalo();
			}
			spend(restoredNextActDelay);
			return true;
		}

		if (!armed || Dungeon.level == null) {
			spend(TICK);
			return true;
		}

		if (branch != Dungeon.branch || depth != Dungeon.depth){
			clearWarnings();
			clearHalo();
			spend(TICK);
			return true;
		}

		updateFieldOfView();
		updateHalo();

		if (turnsLeft > 0){
			PointF p = DungeonTilemap.raisedTileCenterToWorld(pos);
			FloatingText.show(p.x, p.y, pos, turnsLeft + "...", CharSprite.WARNING);
		}

		if (turnsLeft <= 0){
			detach();

			//if positive only, bombs do not harm allies
			if (!harmsAllies) {
				for (Char ch : Actor.chars()) {
					if (ch.alignment == Char.Alignment.ALLY) {
						Buff.affect(ch, NovaBombImmune.class, 0f);
					}
				}
			}

			Sample.INSTANCE.play(Assets.Sounds.BLAST);
			Sample.INSTANCE.playDelayed(Assets.Sounds.BLAST, 0.25f);
			Sample.INSTANCE.playDelayed(Assets.Sounds.BLAST, 0.5f);
			PixelScene.shake( 5, 2f );
			for (int i = 0; i < Dungeon.level.length(); i++){
				if (fieldOfView[i] && !Dungeon.level.solid[i]){
					new Bomb.ConjuredBomb().explode(i); //yes, a bomb at every cell
					//this means that something in the blast effectively takes:
					//9x bomb dmg when fully inside
					//6x when along straight edge
					//3x when outside straight edge
					Dungeon.level.destroy(i);
					if (Actor.findChar(i) == Dungeon.hero){
						GameScene.flash(0x80FFFFFF);
					}
				}
			}
			GameScene.updateMap();

		} else {
			refreshWarnings();
		}

		turnsLeft--;
		spend(TICK);
		return true;

	}

	private void updateFieldOfView() {
		updateFieldOfView(Math.min(DIST, 11 - turnsLeft));
	}

	private void updateFieldOfView(int radius) {
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Point c = Dungeon.level.cellToPoint(pos);
		ShadowCaster.castShadow(c.x, c.y, Dungeon.level.width(), fieldOfView,
				Dungeon.level.solid, Math.max(0, Math.min(DIST, radius)));
		warningRadius = Math.max(0, Math.min(DIST, radius));
	}

	private void updateHalo() {
		if (Dungeon.level == null) return;
		PointF p = DungeonTilemap.raisedTileCenterToWorld(pos);
		if (halo == null || halo.parent == null) {
			halo = new NovaVFX();
			halo.hardlight(1, 1, 0f);
			GameScene.effect(halo);
		}
		halo.radius(5 + 2 * (10 - turnsLeft));
		halo.alpha(1.25f - 0.075f * turnsLeft);
		halo.point(p.x, p.y);
	}

	private void refreshWarnings() {
		clearWarnings();
		if (fieldOfView == null || turnsLeft <= 0 || target == null
				|| target.sprite == null || target.sprite.parent == null) return;
		for (int i = 0; i < fieldOfView.length; i++) {
			if (fieldOfView[i]) {
				TargetedCell warning = new TargetedCell(i, 0xFF0000).ownedBy(this);
				target.sprite.parent.add(warning);
				warnings.add(warning);
			}
		}
	}

	private void clearWarnings() {
		TargetedCell.clear(this);
		if (warnings == null) warnings = new ArrayList<>();
		for (TargetedCell warning : warnings) {
			if (warning != null) warning.killAndErase();
		}
		warnings.clear();
	}

	private void clearHalo() {
		if (halo != null) halo.killAndErase();
		halo = null;
	}

	public static class NovaBombImmune extends FlavourBuff{
		{
			immunities.add(Bomb.ConjuredBomb.class);
		}
	}

	@Override
	public void fx(boolean on) {
		if (!on) {
			clearWarnings();
			clearHalo();
		} else if (armed && depth == Dungeon.depth && branch == Dungeon.branch
				&& Dungeon.level != null) {
			updateFieldOfView();
			updateHalo();
			refreshWarnings();
		}
		super.fx(on);
	}

	public static final String POS = "pos";
	public static final String DEPTH = "depth";
	public static final String BRANCH = "branch";

	public static final String LEFT = "left";
	public static final String HARMS_ALLIES = "harms_allies";
	private static final String ARMED = "armed";
	private static final String WARNING_RADIUS = "warning_radius";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(POS, pos);
		bundle.put(DEPTH, depth);
		bundle.put(BRANCH, branch);
		bundle.put(LEFT, turnsLeft);
		bundle.put(HARMS_ALLIES, harmsAllies);
		bundle.put(ARMED, armed);
		bundle.put(WARNING_RADIUS, warningRadius);
        bundle.put("coop_nova",cooperative);
        if(cooperative&&fieldOfView!=null)bundle.put("coop_warning_cells",fieldOfView);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		pos = bundle.getInt(POS);
		depth = bundle.getInt(DEPTH);
		branch = bundle.getInt(BRANCH);
		turnsLeft = bundle.getInt(LEFT);
		harmsAllies = bundle.getBoolean(HARMS_ALLIES);
		armed = bundle.contains(ARMED) ? bundle.getBoolean(ARMED) : true;
		warningRadius = bundle.contains(WARNING_RADIUS)
				? bundle.getInt(WARNING_RADIUS) : Math.max(0, 10 - turnsLeft);
		warnings = new ArrayList<>();
		halo = null;
		fieldOfView = null;
		restoredNextActDelay = Math.max(0f, cooldown());
		cooperative=bundle.getBoolean("coop_nova");
        if(cooperative&&bundle.contains("coop_warning_cells"))fieldOfView=bundle.getBooleanArray("coop_warning_cells");
		restoreWarningsBeforeNextTurn = !cooperative && armed && restoredNextActDelay > 0f;
		if (restoreWarningsBeforeNextTurn) timeToNow();
	}

	public class NovaVFX extends Halo {

		@Override
		public void update() {
			am = brightness + 0.1f*(float)Math.cos(20*Game.timeTotal);
			scale.set((radius + (float)Math.cos(20*Game.timeTotal))/RADIUS);
			PointF p = DungeonTilemap.raisedTileCenterToWorld(pos);
			point(p.x, p.y);
			super.update();
		}

	}

}
