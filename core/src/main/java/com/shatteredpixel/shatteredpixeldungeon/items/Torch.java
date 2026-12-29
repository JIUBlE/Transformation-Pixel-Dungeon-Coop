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

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Reason;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;

import java.util.ArrayList;

public class Torch extends Item {

	public static final String AC_LIGHT	= "LIGHT";
	
	public static final float TIME_TO_LIGHT = 1;
	
	{
		image = ItemSpriteSheet.TORCH;
		
		stackable = true;
		
		defaultAction = AC_LIGHT;
	}
	
	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_LIGHT );
		return actions;
	}
	
	@Override
	public void execute( Hero hero, String action ) {

		super.execute( hero, action );
		
		if (action.equals( AC_LIGHT )) light(hero);
	}

	public static boolean canLightForCoop(Hero owner,Item item){
		CoopParty party=CoopParty.active();
		return party!=null&&owner!=null&&party.contains(owner)&&!party.incapacitated(owner)
				&&owner.isAlive()&&owner.paralysed<=0&&!owner.belongings.lostInventory()
				&&Dungeon.branch==0&&item!=null&&item.getClass()==Torch.class&&item.quantity()>0
				&&item.whaleOwner()==0&&!item.isExtractionRaidLoot()&&party.ownerOf(item)==owner
				&&owner.belongings.backpack.contains(item)
				&&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(owner);
	}
	public boolean lightForCoop(Hero owner){
		CoopParty party=CoopParty.active();
		return party!=null&&owner!=null&&Actor.isCurrentActor(owner)&&owner.sprite==null&&party.torchAllowed(owner,this)&&light(owner);
	}
	private boolean light(Hero hero){
		boolean coop=CoopParty.active()!=null;
		if(coop&&detach(hero.belongings.backpack)==null)return false;
		hero.spend(TIME_TO_LIGHT);
		hero.busy();
		if(hero.sprite!=null)hero.sprite.operate(hero.pos);
		if(!coop)detach(hero.belongings.backpack);
		Catalog.countUse(getClass());
		Buff.affect(hero, Light.class, Light.durationWithTalentBonus(hero, Light.DURATION));
		if(hero.sprite!=null){
			Sample.INSTANCE.play(Assets.Sounds.BURNING);
			Emitter emitter=hero.sprite.centerEmitter();
			emitter.start(FlameParticle.FACTORY,0.2f,3);
		}
		if(hero.buff(Reason.class)!=null)
			Reason.gainReason(hero,Dungeon.isChallenged(Challenges.DARKNESS)?5:10);
		return true;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}
	
	@Override
	public boolean isIdentified() {
		return true;
	}
	
	@Override
    public int value() {
        return value(quantity);
    }

    public static int value(int quantity) {
		return 8 * quantity;
	}

}
