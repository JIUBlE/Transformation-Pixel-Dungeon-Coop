package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.friar;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Reason;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Virtue;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

public class HolyPrayer extends ArmorAbility {

    public static final float DURATION = 30f;

    {
        baseChargeUse = 50f;
    }

    @Override
    public int icon() {
        return HeroIcon.HOLY_PRAYER;
    }

    @Override
    public Talent[] talents() {
        return new Talent[]{Talent.PIOUS_FAITH, Talent.SUPREME_BLESSING, Talent.HATRED_OF_EVIL, Talent.HEROIC_ENERGY};
    }

    public boolean useForCoop(ClassArmor armor,Hero hero){
        CoopParty party=CoopParty.active();
        if(party==null||!Actor.isCurrentActor(hero)||hero.sprite!=null||hero.armorAbility!=this
                ||hero.belongings.armor!=armor||!party.canActivateArmorAbility(hero))return false;
        activate(armor,hero,null);
        // Native prayer is an instantaneous armor ability, not an attack turn.
        hero.commitCoopInstantAction();
        hero.next();
        return true;
    }

    @Override
    protected void activate(ClassArmor armor, Hero hero, Integer target) {
        float chargeUse = chargeUse(hero);
        armor.charge -= chargeUse;
        Talent.onArmorAbility(hero, chargeUse);
        armor.updateQuickslot();

        int virtueExtension = hero.hasTalent(Talent.SUPREME_BLESSING) ? 50 + 25 * hero.pointsInTalent(Talent.SUPREME_BLESSING) : 50;
        int allyHealPercent = hero.hasTalent(Talent.SUPREME_BLESSING) ? 20 + 20 * hero.pointsInTalent(Talent.SUPREME_BLESSING) : 20;

        applyBlessing(hero, hero, virtueExtension, allyHealPercent);
        CoopParty party=CoopParty.active();
        for (Char ch : Actor.chars()) {
            if (ch != hero && ch.alignment == Char.Alignment.ALLY
                    &&(party==null||ch.isAlive()&&!party.incapacitated(ch))) {
                applyBlessing(ch, hero, virtueExtension, allyHealPercent);
            }
        }

        if (hero.hasTalent(Talent.PIOUS_FAITH)) {
            restoreReason(hero, 25 * hero.pointsInTalent(Talent.PIOUS_FAITH));
        }

        GLog.p(Messages.get(this, "cast"));
        if(hero.sprite!=null)hero.sprite.operate(hero.pos);
        Sample.INSTANCE.play(Assets.Sounds.READ);
    }

    private void applyBlessing(Char ch, Hero hero, int virtueExtension, int allyHealPercent) {
        HolyPrayerBlessing blessing = Buff.affect(ch, HolyPrayerBlessing.class, DURATION-1);
        blessing.set(ch == hero, hero.hasTalent(Talent.HATRED_OF_EVIL) ? hero.pointsInTalent(Talent.HATRED_OF_EVIL) : 0);

        if (ch == hero) {
            extendVirtue(hero, virtueExtension);
        } else {
            int heal = Math.round(ch.HT * allyHealPercent / 100f);
            if (heal > 0) {
                ch.heal(heal);
            }
        }
    }

    private void extendVirtue(Hero hero, int duration) {
        if (hero.buff(Virtue.Firm.class) != null) {
            Buff.extend(hero, Virtue.Firm.class, duration);
        } else if (hero.buff(Virtue.Fearless.class) != null) {
            Buff.extend(hero, Virtue.Fearless.class, duration);
        } else if (hero.buff(Virtue.Inspire.class) != null) {
            Buff.extend(hero, Virtue.Inspire.class, duration);
        }
    }

    private void restoreReason(Hero hero, int amount) {
        Reason reason = hero.buff(Reason.class);
        if (reason == null || amount <= 0) {
            return;
        }

        int overflow = Math.max(0, amount - (100 - reason.reason));
        Reason.gainReason(hero, amount);
        if (overflow > 0) {
            hero.heal(overflow);
        }
    }

    public static class HolyPrayerBlessing extends FlavourBuff {

        private static final String HERO_BLESSING = "hero_blessing";


        private boolean heroBlessing;
        private int evilBonus;
        private static final String EVIL_BONUS="evil_bonus";


        {
            type = buffType.POSITIVE;
            announced = true;
        }

        public void set(boolean heroBlessing, int evilBonus) {
            this.heroBlessing = heroBlessing;
            this.evilBonus=Math.max(0,Math.min(4,evilBonus));
        }

        public int baneRank(){
            // Preserve the original live solo talent lookup. A cooperative recipient
            // instead retains the actual caster's rank captured when blessed.
            return CoopParty.active()==null?(hero==null?0:hero.pointsInTalent(Talent.HATRED_OF_EVIL)):evilBonus;
        }

        public float accuracyAndEvasionFactor() {
            return heroBlessing ? 1.5f : 2f;
        }



        @Override
        public int icon() {
            return BuffIndicator.HOLYPRAER;
        }

        @Override
        public float iconFadePercent() {
            return Math.max(0, (DURATION - visualcooldown()) / DURATION);
        }
        protected int rays=4;

        @Override
        public void fx(boolean on) {
            if(target.sprite==null)return;
            if (on) target.sprite.aura( 0xFFFF00, rays );
            else target.sprite.clearAura();
        }

        @Override
        public String desc() {
            if (baneRank()>0) {
                return Messages.get(this, "desc_bane", 20 + 10 * baneRank(), dispTurns());
            }
            return Messages.get(this, "desc", dispTurns());
        }

        @Override
        public void storeInBundle(com.watabou.utils.Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put(HERO_BLESSING, heroBlessing);
            bundle.put(EVIL_BONUS,evilBonus);

        }

        @Override
        public void restoreFromBundle(com.watabou.utils.Bundle bundle) {
            super.restoreFromBundle(bundle);
            heroBlessing = bundle.getBoolean(HERO_BLESSING);
            evilBonus=Math.max(0,Math.min(4,bundle.getInt(EVIL_BONUS)));

        }
    }
}
