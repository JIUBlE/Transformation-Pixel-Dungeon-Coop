package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.freeman;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonSpawner;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TormentedSpirit;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ChallengeParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfChallenge;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.RatSkull;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.tweeners.AlphaTweener;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public class SalesContract extends ArmorAbility {
    {
        baseChargeUse = 90f;
    }
    @Override
    public String targetingPrompt() {
        return Messages.get(this, "prompt");
    }
    /** Treat a contract as an ordinary native conversion; the caller must be
     * the actual scheduled hero with a legal, visible hostile Mob. */
    public static boolean canAimForCoop(Hero owner,int cell){
        CoopParty party=CoopParty.active();
        if(party==null||!party.contains(owner)||Dungeon.depth<=0||cell<0||cell>=Dungeon.level.length()
                ||owner.fieldOfView==null||!owner.fieldOfView[cell]||Dungeon.level.distance(owner.pos,cell)>1)return false;
        Char c=Actor.findChar(cell);
        return c instanceof Mob&&c.isAlive()&&c.alignment==Char.Alignment.ENEMY&&!(c instanceof DemonSpawner)
                &&!c.properties().contains(Char.Property.BOSS)&&!c.properties().contains(Char.Property.MINIBOSS)
                &&c.buffs(ChampionEnemy.class).isEmpty()&&!c.isImmune(SaleSelf.class)
                &&c.buff(AllyBuff.class)==null;
    }
    public boolean useForCoop(ClassArmor armor,Hero owner,int cell){
        CoopParty p=CoopParty.active();
        if(p==null||!Actor.isCurrentActor(owner)||owner.sprite!=null||owner.armorAbility!=this
                ||owner.belongings.armor!=armor||!p.canActivateArmorAbility(owner)||!canAimForCoop(owner,cell))return false;
        Mob mob=(Mob)Actor.findChar(cell);
        if(!AllyBuff.affectAndLoot(mob,owner,SaleSelf.class))return false;
        SaleSelf sale=mob.buff(SaleSelf.class);sale.bind(owner);
        int rank=owner.pointsInTalent(Talent.ELITE_RECRUIT),price=250-50*rank;
        if(rank>0&&Dungeon.gold>=price){
            ChampionEnemy.rollGiveChampion(mob);
            Dungeon.gold-=price;
        }
        float charge=chargeUse(owner);
        armor.charge-=charge;
        Talent.onArmorAbility(owner,charge);
        armor.updateQuickslot();
        owner.spendAndNext(Actor.TICK);
        p.refreshVision();
        return true;
    }
    public static Hero contractOwner(Char target){
        if(target==null||target.alignment!=Char.Alignment.ALLY)return null;
        SaleSelf sale=target.buff(SaleSelf.class);
        return sale==null?null:sale.owner();
    }
    public static void workerAfterCoopDeath(Mob dead,Hero owner){
        CoopParty p=CoopParty.active();
        if(p==null||owner==null||!p.contains(owner)||p.incapacitated(owner)||Dungeon.depth<=0
                ||dead instanceof WorkerWraith||owner.pointsInTalent(Talent.SOUL_CONTRACT)<=0)return;
        int rank=owner.pointsInTalent(Talent.SOUL_CONTRACT);
        Wraith w=Wraith.spawnAt(dead.pos,WorkerWraith.class,Char.Alignment.ALLY);
        if(w==null)return;
        w.bindCoopSummonOwner(owner);
        Dungeon.gold+=100;
        Statistics.goldCollected+=100;
        Badges.validateGoldCollected();
        if(rank>1)Buff.affect(w,SaleSelf.class).bind(owner);
        else Buff.affect(w,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption.class);
        if(rank>2)ChampionEnemy.rollGiveChampion(w);
        if(rank>3){w.HT=dead.HT;w.HP=w.HT;}
        p.refreshVision();
    }
    @Override
    protected void activate(ClassArmor armor, Hero hero, Integer target) {
        if (target == null){
            return;
        }
        if (target == hero.pos){
            GLog.w(Messages.get(this, "self_target"));
            return;
        }
        Char c = Actor.findChar(target);
        if(c == null){
            GLog.w(Messages.get(this, "no_target"));
            return;
        }
        if(Dungeon.level.distance(target,hero.pos)>1){
            GLog.w(Messages.get(this, "more_distance"));
            return;
        }
        if (c.alignment != Char.Alignment.ENEMY || c instanceof DemonSpawner

                || c.properties().contains(Char.Property.BOSS)
                || c.properties().contains(Char.Property.MINIBOSS)
                || !c.buffs(ChampionEnemy.class).isEmpty()) {
            GLog.w(Messages.get(this, "strong_target"));
            return;
        }
        AllyBuff.affectAndLoot((Mob)c, hero, SaleSelf.class);
        //Buff.affect(c, SaleSelf.class);
        if(hero.hasTalent(Talent.ELITE_RECRUIT) && Dungeon.gold>=250-50*hero.pointsInTalent(Talent.ELITE_RECRUIT)){
            ChampionEnemy.rollGiveChampion(c);
            Dungeon.gold -= 250-50*hero.pointsInTalent(Talent.ELITE_RECRUIT);
            hero.sprite.showStatusWithIcon( CharSprite.NEUTRAL, Integer.toString(-250+50*hero.pointsInTalent(Talent.ELITE_RECRUIT)), FloatingText.GOLD );
        }
        armor.charge -= chargeUse(hero);
        Talent.onArmorAbility(hero, chargeUse(hero));
        armor.updateQuickslot();
        hero.sprite.operate( hero.pos );
        hero.busy();
        hero.spendAndNext(Actor.TICK);
    }

    @Override
    public int icon() {
        return HeroIcon.SALESCONTRACT;
    }

    @Override
    public Talent[] talents() {
        return new Talent[]{Talent.ELITE_RECRUIT, Talent.PRIM_ACCU, Talent.SOUL_CONTRACT, Talent.HEROIC_ENERGY};
    }


    public static class SaleSelf extends ScrollOfSirensSong.Enthralled {
        private int ownerId;
        private void bind(Hero owner){
            CoopParty p=CoopParty.active();
            if(p==null||!p.contains(owner)||target==null||target.alignment!=Char.Alignment.ALLY||ownerId!=0&&ownerId!=owner.id())
                throw new IllegalStateException("Invalid contract owner");
            ownerId=owner.id();
        }
        public Hero owner(){
            CoopParty p=CoopParty.active();
            if(p==null||ownerId<=0)return null;
            for(Hero h:p.heroes())if(h.id()==ownerId)return h;
            return null;
        }
        @Override public void storeInBundle(Bundle b){super.storeInBundle(b);if(ownerId!=0)b.put("coop_contract_owner",ownerId);}
        @Override public void restoreFromBundle(Bundle b){super.restoreFromBundle(b);ownerId=b.getInt("coop_contract_owner");}

        {
            type = buffType.NEGATIVE;
            announced = true;
        }

        @Override
        public void fx(boolean on) {
            if(target.sprite==null)return;
            if (on) target.sprite.add(CharSprite.State.COIN);
            else    target.sprite.remove(CharSprite.State.COIN);
        }

        @Override
        public int icon() {
            return BuffIndicator.SALESELF;
        }
    }

    public static class WorkerWraith extends Wraith {

    }
}
