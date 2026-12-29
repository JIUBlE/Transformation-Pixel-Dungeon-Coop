package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;

import java.util.ArrayList;

public class DamageGear  extends MissileWeapon{
    {
        image = ItemSpriteSheet.GEAR;
        hitSound = Assets.Sounds.HIT;
        hitSoundPitch = 1.1f;

        bones = false;

        tier = 1;
        baseUses = 5;
        sticky = false;
    }


    @Override
    public int max(int lvl) {
        return  4 + 2*lvl;
    }

    @Override
    public int min(int lvl) {
        return  2 + lvl;
    }
    public static final String AC_FIX = "fix";

    /** Only a physical repair component, actually owned by this active DM400.
     * The gear's level, curse and enchantment are not permission oracles. */
    public static boolean canFixForCoop(Hero owner, Item item){
        CoopParty party=CoopParty.active();
        return party!=null&&owner!=null&&party.contains(owner)&&!party.incapacitated(owner)
                &&owner.isAlive()&&owner.heroClass==HeroClass.DM400&&Dungeon.branch==0
                &&owner.paralysed<=0&&!WarCommander.protects(owner)&&!owner.belongings.lostInventory()
                &&item!=null&&item.getClass()==DamageGear.class&&item.quantity()>0
                &&!((DamageGear)item).spawnedForEffect&&item.whaleOwner()==0&&!item.isExtractionRaidLoot()
                &&party.ownerOf(item)==owner&&owner.belongings.backpack.contains(item);
    }

    /** Native AC_FIX, performed synchronously by the authenticated actor.
     * Compute the original durability-based healing before physical detach:
     * durabilityPerUse resolves the actual owner's modifiers. */
    public boolean fixForCoop(Hero owner){
        CoopParty party=CoopParty.active();
        if(party==null||owner==null||!Actor.isCurrentActor(owner)||owner.sprite!=null
                ||!party.damageGearFixAllowed(owner,this))return false;
        int heal=Math.min((int)Math.ceil(durability/durabilityPerUse()),owner.HT/2);
        if(detach(owner.belongings.backpack)==null)return false;
        owner.heal(heal);
        durability=MAX_DURABILITY;
        owner.spendAndNext(1f);
        updateQuickslot();
        return true;
    }

    @Override
    public ArrayList<String> actions(Hero hero ) {
        ArrayList<String> actions = super.actions( hero );
        if(hero.heroClass== HeroClass.DM400){
            actions.add(AC_FIX);
        }

        return actions;
    }
    @Override
    public void execute( Hero hero, String action ) {

        super.execute(hero, action);

        if (action.equals(AC_FIX)) {
            int heal=Math.min((int) Math.ceil(durability / durabilityPerUse()),hero.HT/2);
            detach(hero.belongings.backpack);
            hero.heal(heal);
            durability=MAX_DURABILITY;
            hero.spendAndNext(1f);
        }
    }
}
