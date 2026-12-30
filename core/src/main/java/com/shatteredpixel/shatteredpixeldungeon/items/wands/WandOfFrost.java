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

package com.shatteredpixel.shatteredpixeldungeon.items.wands;

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CursedFlame;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

public class WandOfFrost extends DamageWand {

	{
		image = ItemSpriteSheet.WAND_FROST;
	}

	public int min(int lvl){
		return 2+lvl;
	}

	public int max(int lvl){
		return 8+5*lvl;
	}

	@Override
	public void onZap(Ballistica bolt) {

		Heap heap = Dungeon.level.heaps.get(bolt.collisionPos);
		if (heap != null) {
			heap.freeze(heroCaster());
		}

		Fire fire = (Fire) Dungeon.level.blobs.get(Fire.class);
		if (fire != null && fire.volume > 0) {
			fire.clear( bolt.collisionPos );
		}
		CursedFlame cursedFlame = (CursedFlame) Dungeon.level.blobs.get(CursedFlame.class);
		if (cursedFlame != null && cursedFlame.volume > 0) {
			cursedFlame.clear(bolt.collisionPos);
		}

		MagicalFireRoom.EternalFire eternalFire = (MagicalFireRoom.EternalFire)Dungeon.level.blobs.get(MagicalFireRoom.EternalFire.class);
		if (eternalFire != null && eternalFire.volume > 0) {
			eternalFire.clear( bolt.collisionPos );
			//bolt ends 1 tile short of fire, so check next tile too
			if (bolt.path.size() > bolt.dist+1){
				eternalFire.clear( bolt.path.get(bolt.dist+1) );
			}

		}

		int iceHellPoints = heroCaster() == null ? 0 : heroCaster().pointsInTalent(Talent.ICE_HELL);
		if (iceHellPoints >= 3 && Random.Float() < 0.5f){
			for (int offset : PathFinder.NEIGHBOURS9){
				int cell = bolt.collisionPos + offset;
				if (Dungeon.level.insideMap(cell) && !Dungeon.level.solid[cell]){
					GameScene.add(CoopParty.active()!=null&&heroCaster()!=null
                            ?Freezing.seedFromCast(cell,10,heroCaster()):Blob.seed(cell,10,Freezing.class));
				}
			}
		}

		Char ch = Actor.findChar(bolt.collisionPos);
		if (ch != null){
			if (ch.rejectsAttackDelivery(caster()) || !coopPrivateDirectImpactAllowed(ch)) return;

			Frost frost = ch.buff(Frost.class);

			if (frost != null && iceHellPoints < 2){
				return;
			}

			int damage = frost != null ? Talent.onWandDamage(this, ch, 0) : damageRoll(ch);
			if (ch.sprite != null && (ch.buff(Chill.class) == null || iceHellPoints >= 1)){
				ch.sprite.burst( 0xFF99CCFF, buffedLvl() / 2 + 2 );
			}

			wandProc(ch, chargesPerCast());
			ch.damage(damage, this, DamageTag.MAGICAL);
			Sample.INSTANCE.play( Assets.Sounds.HIT_MAGIC, 1, 1.1f * Random.Float(0.87f, 1.15f) );

			if (ch.isAlive() && frost == null){
				if (Dungeon.level.water[ch.pos])
					Buff.affect(ch, Chill.class, 4+buffedLvl());
				else
					Buff.affect(ch, Chill.class, 2+buffedLvl());
			}
		} else {
			Dungeon.level.pressCell(bolt.collisionPos);
		}
	}

	@Override
	public String upgradeStat2(int level) {
		return Integer.toString(2 + level);
	}

	@Override
	public void fx(Ballistica bolt, Callback callback) {
		if (!hasCastVisuals()) { callback.call(); return; }
		MagicMissile.boltFromChar(caster().sprite.parent,
				MagicMissile.FROST,
				caster().sprite,
				bolt.collisionPos,
				callback);
		Sample.INSTANCE.play(Assets.Sounds.ZAP);
	}

	@Override
	public void onHit(MagesStaff staff, Char attacker, Char defender, int damage) {
		Chill chill = defender.buff(Chill.class);

		if (chill != null) {

			//1/9 at 2 turns of chill, scaling to 9/9 at 10 turns
			float procChance = ((int)Math.floor(chill.cooldown()) - 1)/9f;
			procChance *= procChanceMultiplier(attacker);

			if (Random.Float() < procChance) {

				float powerMulti = Math.max(1f, procChance);

				//need to delay this through an actor so that the freezing isn't broken by taking damage from the staff hit.
                if (CoopParty.active()!=null) {
                    PendingStaffFreeze frozen = new PendingStaffFreeze();
                    frozen.duration = Math.round(Frost.DURATION * powerMulti);
                    frozen.attackerId = attacker.id();
                    frozen.attachTo(defender);
                    return;
                }
				new FlavourBuff() {
					{
						actPriority = VFX_PRIO;
					}

					public boolean act() {
						Buff.affect(target, Frost.class, Math.round(Frost.DURATION * powerMulti));
						return super.act();
					}
				}.attachTo(defender);
			}
		}
	}

    /** Native post-hit actor must be serializable at a cooperative decision boundary. */
    public static class PendingStaffFreeze extends FlavourBuff {
        { actPriority = VFX_PRIO; }
        int duration,attackerId;
        @Override public boolean act(){
            CoopParty party=CoopParty.active();
            Actor actor=Actor.findById(attackerId);
            if(target.isAlive()&&(party==null||actor instanceof Char&&!party.incapacitated(target)
                    &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(target)
                    &&!party.blocksFriendlyEffect((Char)actor,target)))
                Frost.affectFromCast(target,actor instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero
                        ?(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero)actor:null,duration);
            return super.act();
        }
        @Override public void storeInBundle(Bundle bundle){
            super.storeInBundle(bundle);bundle.put("duration",duration);bundle.put("attacker",attackerId);
        }
        @Override public void restoreFromBundle(Bundle bundle){
            super.restoreFromBundle(bundle);duration=bundle.getInt("duration");attackerId=bundle.getInt("attacker");
        }
    }

	@Override
	public void staffFx(MagesStaff.StaffParticle particle) {
		particle.color(0x88CCFF);
		particle.am = 0.6f;
		particle.setLifespan(2f);
		float angle = Random.Float(PointF.PI2);
		particle.speed.polar( angle, 2f);
		particle.acc.set( 0f, 1f);
		particle.setSize( 0f, 1.5f);
		particle.radiateXY(Random.Float(1f));
	}

}
