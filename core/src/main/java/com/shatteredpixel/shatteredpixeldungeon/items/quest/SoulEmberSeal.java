package com.shatteredpixel.shatteredpixeldungeon.items.quest;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.sprites.EXItemSpriteSheet;
import java.util.ArrayList;

/** Original cooperative quest currency; not ordinary backpack merchandise. */
public final class SoulEmberSeal extends Item {
    {
        image = EXItemSpriteSheet.SOUL_EMBER_SEAL;
        unique = true;
        stackable = true;
    }
    @Override public boolean isIdentified() { return true; }
    @Override public boolean isUpgradable() { return false; }
    @Override public int value() { return 0; }
    @Override public int energyVal() { return 0; }
    @Override public ArrayList<String> actions(Hero hero) { return new ArrayList<>(); }
    // Only the authority may transfer the physical heap into the shared ledger.
    @Override public boolean doPickUp(Hero hero, int pos) { return false; }
}
