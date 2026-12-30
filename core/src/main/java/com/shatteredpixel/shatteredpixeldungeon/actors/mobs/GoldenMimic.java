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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.GenerationPlan;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.MimicTooth;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MimicSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

public class GoldenMimic extends Mimic implements CoopParty.OwnedSummon {
    private int curseOwnerId;

    /** Only actual positive native curse-created allies have a cooperative owner. */
    public void bindCoopCurseOwner(Hero owner){
        CoopParty party=CoopParty.active();
        if(curseOwnerId!=0||party==null||!party.contains(owner)||!Actor.isCurrentActor(owner)
                ||!Actor.chars().contains(this)||!Dungeon.level.mobs.contains(this)
                ||alignment!=Alignment.ALLY||buff(ScrollOfSirensSong.Enthralled.class)==null)
            throw new IllegalStateException("Unsettled enthralled Golden Mimic ownership");
        curseOwnerId=owner.id();
    }

    @Override public Char summonOwner(){
        CoopParty party=CoopParty.active();
        Char owner=curseOwnerId==0?null:Actor.findCharById(curseOwnerId);
        return party!=null&&owner instanceof Hero&&party.contains((Hero)owner)
                &&alignment==Alignment.ALLY&&buff(ScrollOfSirensSong.Enthralled.class)!=null?owner:null;
    }

    @Override public void storeInBundle(Bundle bundle){
        super.storeInBundle(bundle);
        if(curseOwnerId!=0)bundle.put("coop_curse_owner",curseOwnerId);
    }

    @Override public void restoreFromBundle(Bundle bundle){
        super.restoreFromBundle(bundle);
        curseOwnerId=bundle.getInt("coop_curse_owner");
    }

	{
		spriteClass = MimicSprite.Golden.class;
	}

	@Override
	public String name() {
		if (alignment == Alignment.NEUTRAL){
			return Messages.get(Heap.class, "locked_chest");
		} else {
			return super.name();
		}
	}

	@Override
	public String description() {
		if (alignment == Alignment.NEUTRAL){
			if (MimicTooth.stealthyMimics()){
				return Messages.get(Heap.class, "locked_chest_desc");
			} else {
				return Messages.get(Heap.class, "locked_chest_desc") + "\n\n" + Messages.get(this, "hidden_hint");
			}
		} else {
			return super.description();
		}
	}

	public void stopHiding(){
		state = HUNTING;
		if (sprite != null) sprite.idle();
		if (Actor.chars().contains(this) && Dungeon.level.heroFOV[pos]) {
			enemy = Dungeon.hero;
			target = Dungeon.hero.pos;
			GLog.w(Messages.get(this, "reveal") );
			CellEmitter.get(pos).burst(Speck.factory(Speck.STAR), 10);
			Sample.INSTANCE.play(Assets.Sounds.MIMIC, 1, 0.85f);
		}
	}

	@Override
	public void setLevel(int level) {
		super.setLevel(Math.round(level*1.33f));
	}

	@Override
	protected void generatePrize( boolean useDecks ) {
		super.generatePrize( useDecks );
		GenerationPlan.finalizeMimicRewards(GoldenMimic.class, items);
	}

	@Override
	protected void generatePrize(boolean useDecks, GenerationPlan.Context context, boolean stealthy,
			int challenges, Generator.State itemState, java.util.Random itemSource) {
		super.generatePrize(useDecks, context, stealthy, challenges, itemState, itemSource);
		GenerationPlan.finalizeMimicRewards(GoldenMimic.class, itemSource, items);
	}
}
