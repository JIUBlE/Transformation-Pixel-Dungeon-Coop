package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.dm400;

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM200;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BloodParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;

import java.util.ArrayList;

public class Discharge_Gas extends ArmorAbility {
    {
        baseChargeUse = 35f;
    }
    /** The original untargeted crown skill, resolved on the actual owner before
     * any renderer or asynchronous sprite callback. The peer's vision is not
     * a targeting oracle, and ordinary native gas diffusion remains unchanged. */
    public boolean useForCoop(ClassArmor armor, Hero owner) {
        CoopParty party=CoopParty.active();
        if(party==null||owner==null||owner.heroClass!=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.DM400
                ||!Actor.isCurrentActor(owner)||owner.sprite!=null||owner.armorAbility!=this
                ||owner.belongings.armor!=armor||!party.canActivateArmorAbility(owner)
                ||owner.fieldOfView==null) return false;
        float charge=chargeUse(owner);
        int volume=(int)(50f*(1+1.15f*owner.pointsInTalent(Talent.OVER_TIME)));
        java.util.LinkedHashSet<Long> trace=new java.util.LinkedHashSet<>();
        for(Mob mob:Dungeon.level.mobs.toArray(new Mob[0])){
            if(!mob.isAlive()||mob.alignment!=Char.Alignment.ENEMY||mob.invisible!=0||!mob.isVisibleEnemyForHero()
                    ||mob.pos<0||mob.pos>=owner.fieldOfView.length||!owner.fieldOfView[mob.pos])continue;
            // STOP_TARGET (not PROJECTILE) is the original skill's native ray.
            Ballistica trajectory=new Ballistica(owner.pos,mob.pos,Ballistica.STOP_TARGET);
            for(int cell:trajectory.subPath(0,trajectory.dist))
                GameScene.add(DM400Gas.seedFromDM400Cast(cell,5,owner));
            GameScene.add(DM400Gas.seedFromDM400Cast(trajectory.collisionPos,volume,owner));
            // Visual receipt only: clipping or truncating a trace never changes seeds.
            for(int i=1;i<=trajectory.dist&&i<trajectory.path.size()&&trace.size()<256;i++){
                int a=trajectory.path.get(i-1),b=trajectory.path.get(i);
                if(a!=b&&Dungeon.level.adjacent(a,b))trace.add(((long)a<<32)|(b&0xffffffffL));
            }
        }
        for(Buff buff:owner.buffs()){
            if(buff.type==Buff.buffType.NEGATIVE&&!(buff instanceof AllyBuff)&&!(buff instanceof LostInventory))
                buff.detach();
        }
        if(owner.hasTalent(Talent.DISCHARGE_HAPPY))
            Buff.affect(owner,Haste.class,2*owner.pointsInTalent(Talent.DISCHARGE_HAPPY));
        if(!trace.isEmpty()){
            int[] edges=new int[trace.size()*2];int i=0;
            for(long edge:trace){edges[i++]=(int)(edge>>>32);edges[i++]=(int)edge;}
            party.recordWandTrace(owner,edges,0xFF7DAA36);
        }
        armor.charge-=charge;
        Talent.onArmorAbility(owner,charge);
        armor.updateQuickslot();
        Invisibility.dispelForActor(owner);
        owner.spendAndNext(1f);
        return true;
    }

    @Override
    protected void activate(ClassArmor armor, Hero hero, Integer target) {

        for (Mob mob : Dungeon.level.mobs.toArray( new Mob[0] )) {
            if (mob.alignment == Char.Alignment.ENEMY && Dungeon.level.heroFOV[mob.pos]) {
                MagicMissile.boltFromChar(hero.sprite.parent,
                        MagicMissile.SPECK + Speck.TOXIC,
                        hero.sprite,
                        mob.pos,
                        new Callback() {
                            @Override
                            public void call() {
                                float vol=50;
                                if(hero.hasTalent(Talent.OVER_TIME)){
                                    vol*=1+1.15f*hero.pointsInTalent(Talent.OVER_TIME);
                                }
                                Ballistica trajectory = new Ballistica(hero.pos, mob.pos, Ballistica.STOP_TARGET);
                                for (int i : trajectory.subPath(0, trajectory.dist)){
                                    GameScene.add(Blob.seed(i, 5, DM400Gas.class));
                                }
                                GameScene.add(Blob.seed(trajectory.collisionPos, (int)vol, DM400Gas.class));
                            }
                        } );
            }
        }
        Sample.INSTANCE.play( Assets.Sounds.GAS );
        for (Buff b : hero.buffs()){
            if (b.type == Buff.buffType.NEGATIVE
                    && !(b instanceof AllyBuff)
                    && !(b instanceof LostInventory)){
                b.detach();
            }
        }
        if(hero.hasTalent(Talent.DISCHARGE_HAPPY)){
            Buff.affect(hero, Haste.class,2*hero.pointsInTalent(Talent.DISCHARGE_HAPPY));
        }
        armor.charge -= chargeUse(hero);
        Talent.onArmorAbility(hero, chargeUse(hero));
        armor.updateQuickslot();
        Invisibility.dispel();
        hero.spendAndNext(1f);

    }

    @Override
    public int icon() {
        return HeroIcon.DM400GAS;
    }

    @Override
    public Talent[] talents() {
        return new Talent[]{Talent.OVER_TIME,Talent.DEADLY_GAS,Talent.DISCHARGE_HAPPY, Talent.HEROIC_ENERGY};
    }

    public static class DM400Gas extends ToxicGas {

        public static DM400Gas seedFromDM400Cast(int cell,int amount,Hero caster){
            return seedOwned(cell,amount,DM400Gas.class,caster);
        }

        @Override
        protected void evolve() {
            // ToxicGas only delivers its ordinary damage for the exact base
            // class; this subclass therefore retains its one native hit.
            super.evolve();
            CoopParty party=CoopParty.active();
            int baseDamage=1+Dungeon.scalingDepth()/5;
            for(int i=area.left;i<area.right;i++){
                for(int j=area.top;j<area.bottom;j++){
                    int cell=i+j*Dungeon.level.width();
                    Char victim=cur[cell]>0?Actor.findChar(cell):null;
                    // The original skill grants intrinsic immunity to every
                    // Hero and Drone, independently of the room's PvP option.
                    if(victim==null||victim instanceof Hero||victim instanceof InstructionTool.Drone
                            ||victim.isImmune(this.getClass()))continue;
                    Hero caster=party==null?hero:owner(casterAt(cell));
                    // Native rank is live at delivery time. Mixed or unproven
                    // cells do their ordinary base damage, without inventing
                    // either a talent bonus or an ownership receipt.
                    final int damage=baseDamage+(caster==null?0:caster.pointsInTalent(Talent.DEADLY_GAS));
                    if(party!=null&&caster!=null){
                        party.combatStats().withActorEffect(caster,victim,this,
                                ()->victim.damage(damage,this,DamageTag.PHYSICAL));
                    }else victim.damage(damage,this,DamageTag.PHYSICAL);
                }
            }
        }
    }
}
