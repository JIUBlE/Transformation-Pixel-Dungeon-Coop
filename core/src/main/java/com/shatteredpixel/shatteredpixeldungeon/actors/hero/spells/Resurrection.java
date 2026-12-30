package com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonSpawner;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

public class Resurrection extends TargetedClericSpell {
    public static final Resurrection INSTANCE = new Resurrection();

    @Override
    public int icon() {
        return HeroIcon.RESURRECTION;
    }

    @Override
    public int targetingFlags(){
        return -1; //auto-targeting behaviour is often wrong, so we don't use it
    }

    @Override
    public boolean canCast(Hero hero) {
        return super.canCast(hero) && hero.hasTalent(Talent.RESURRECTION);
    }
    @Override
    public float chargeUse(Hero hero) {
        return 8;

    }
    @Override
    protected void onTargetSelected(HolyTome tome, Hero hero, Integer target) {
        if (target == null){
            return;
        }

        Char ch = Actor.findChar(target);
        if (ch == null || !Dungeon.level.heroFOV[target]){
            GLog.w(Messages.get(this, "no_target"));
            return;
        }
        if (ch.alignment != Char.Alignment.ALLY) {
            GLog.w(Messages.get(this, "no_target"));
            return;
        }

        Sample.INSTANCE.play(Assets.Sounds.TELEPORT);

        REsurrection mark;
        if(hero.pointsInTalent(Talent.RESURRECTION)==1){
            mark=Buff.affect(ch,REsurrection.class,5);
        }else{
            mark=Buff.affect(ch,REsurrection.class,10);
        }
        if(mark!=null)mark.recordNativeCaster(hero);


        hero.busy();
        hero.sprite.operate(ch.pos);
        hero.spend( 1f );

        onSpellCast(tome, hero);
    }
    @Override
    public String desc(){
        String desc = Messages.get(this, "desc");
        return desc + "\n\n" + Messages.get(this, "charge_cost", (int)chargeUse(hero));
    }


    public static class REsurrection extends FlavourBuff {
        public static final float DURATION	= 10f;
        // Preserve the actual caster identity for future owner-ported native
        // routes; old unowned marks never borrow the process-global hero.
        private int nativeCasterId;
        public void recordNativeCaster(Hero caster){
            nativeCasterId=caster==null?0:caster.id();
        }
        public boolean coopStatueBless(){
            com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party=
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
            com.shatteredpixel.shatteredpixeldungeon.actors.Actor a=
                    com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findById(nativeCasterId);
            return party!=null&&a instanceof Hero&&party.contains((Hero)a)&&((Hero)a).pointsInTalent(Talent.RESURRECTION)==3;
        }
        @Override public void storeInBundle(com.watabou.utils.Bundle bundle){
            super.storeInBundle(bundle);bundle.put("native_caster",nativeCasterId);
        }
        @Override public void restoreFromBundle(com.watabou.utils.Bundle bundle){
            super.restoreFromBundle(bundle);nativeCasterId=bundle.getInt("native_caster");
        }


        {
            type = buffType.POSITIVE;
        }

        @Override
        public int icon() {
            return BuffIndicator.RESURRECTION;
        }

        @Override
        public void fx(boolean on) {
            if(target==null||target.sprite==null)return;
            if (on) target.sprite.aura( 0xFFFF00,5 );
            else target.sprite.clearAura();
        }
        @Override
        public String desc() {
           return Messages.get(this, "desc", dispTurns());
        }
        @Override
        public float iconFadePercent() {
            return Math.max(0, (DURATION - visualcooldown()) / DURATION);
        }

    }
}
