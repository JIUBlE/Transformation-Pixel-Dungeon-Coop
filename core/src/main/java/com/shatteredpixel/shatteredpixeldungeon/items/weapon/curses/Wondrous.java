/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2025 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.RainbowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.WondrousResin;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;

/** A curse which triggers a random cursed wand effect. */
public class Wondrous extends Weapon.Enchantment {

    private static final ItemSprite.Glowing BLACK = new ItemSprite.Glowing(0x000000);

    @Override
    public int proc(Weapon weapon, Char attacker, Char defender, int damage) {
        if (weapon == null || attacker == null || defender == null || Dungeon.level == null) {
            return damage;
        }

        float procChance = 1 / 8f * procChanceMultiplier(attacker);
        if (procChance(procChance)) {
            if(CoopParty.active()!=null){
                // The hit has already reached its real native enchantment
                // callback. Resolve exactly one original weapon-origin
                // selection; an unreviewed effect may not run solo UI or
                // redraw another curse, and never deletes the physical hit.
                if(!(attacker instanceof Hero)||!CoopParty.active().contains(attacker)){
                    CoopParty.active().noteWondrousWeaponFizzle(weapon,attacker);
                    GLog.w(Messages.get(this,"coop_unsafe"));
                    return damage;
                }
                Hero owner=(Hero)attacker;
                boolean positive=com.watabou.utils.Random.Float()<WondrousResin.positiveCurseEffectChance(owner);
                if(!CursedWand.applyWeaponWondrous(weapon,owner,defender,positive)){
                    CoopParty.active().noteWondrousWeaponFizzle(weapon,owner);
                    GLog.w(Messages.get(this,"coop_unsafe"));
                }
                return damage;
            }
            boolean positiveOnly = com.watabou.utils.Random.Float()
                    < WondrousResin.positiveCurseEffectChance();
            Ballistica aim = new Ballistica(attacker.pos, defender.pos, Ballistica.STOP_TARGET);
            if (defender.sprite != null) {
                defender.sprite.emitter().burst(RainbowParticle.BURST, 25);
            }
            CursedWand.CursedEffect effect =
                    CursedWand.randomValidEffect(weapon, attacker, aim, positiveOnly);
            if (effect != null) {
                effect.effect(weapon, attacker, aim, positiveOnly);
            }
        }
        return damage;
    }

    @Override
    public boolean curse() {
        return true;
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return BLACK;
    }
}
