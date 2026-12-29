package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;

import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Reason;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Suffering;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWeapon;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wayward;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public class RitualDagger extends MeleeWeapon {

	public static final String AC_ATTACK = "ATTACK";
	public static final String AC_STAB = "STAB";

	private static final int KILLS_TO_RITUAL = 13;
	private static final String KILLS = "kills";

	private int kills = 0;
	private boolean ritualStab = false;
    @Override
    public boolean isUpgradable() {
        return false;
    }



    {
		image = ItemSpriteSheet.RITUAL_DAGGER;
		hitSound = Assets.Sounds.HIT_STAB;
		hitSoundPitch = 1.1f;
		tier = 1;
		defaultAction = AC_ATTACK;
		usesTargeting = true;
		unique = true;
		bones = false;
		levelKnown = true;
        DLY = 0.5f;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.remove(AC_EQUIP);
		actions.add(AC_ATTACK);
		if (hero.subClass.is(HeroSubClass.PIOUS)) {
			actions.add(AC_STAB);
		}
		return actions;
	}

	@Override
	public String defaultAction() {
		return AC_ATTACK;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (action.equals(AC_ATTACK)) {
			return Messages.upperCase(Messages.get(this, "ac_attack"));
		} else if (action.equals(AC_STAB)) {
			return Messages.upperCase(Messages.get(this, "ac_stab"));
		}
		return super.actionName(action, hero);
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		curUser = hero;
		curItem = this;
		if (action.equals(AC_ATTACK)) {
			GameScene.selectCell(attacker);
		} else if (action.equals(AC_STAB)) {
			if (hero.buff(Reason.class) == null) {
				GLog.w(Messages.get(this, "no_reason_buff"));
				return;
			}
			if (!ritualReady()) {
				GLog.w(Messages.get(this, "not_ready"));
				return;
			}
			GameScene.selectCell(stabber);
		}
	}

	@Override
	public boolean doEquip(Hero hero) {
		return false;
	}

	@Override
	public int min(int lvl) {
		return 1 + lvl;
	}

	@Override
	public int max(int lvl) {
		return 10 + 3 * lvl;
	}





	@Override
	public int level() {
		return baseLevel();
	}

	@Override
	public int buffedLvl() {
		return super.buffedLvl();
	}

	private Hero ritualOwner() {
        if(hasNativeExecutionContext())return nativeExecutionOwner() instanceof Hero?(Hero)nativeExecutionOwner():null;
        return CoopParty.active()==null?Dungeon.hero:CoopParty.active().ownerOf(this);
    }

    private int baseLevel() {
        Hero owner=ritualOwner();
        return owner==null?0:owner.lvl/5;
	}
    @Override
    public int STRReq(int lvl) {
        return STRReq(1, lvl); //tier 1
    }



	@Override
	public String info() {
        String info = Messages.get(this, ritualReady() ? "desc_ready" : "desc");

        Hero hero=ritualOwner();
        if(hero==null) return info;
		info += "\n\n" + Messages.get(this, "stats", augment.damageFactor(min()), augment.damageFactor(max()), STRReq());


        if (STRReq() > hero.STR()) {
            info += " " + Messages.get(Weapon.class, "too_heavy");
        } else if (hero.STR() > STRReq()){
            info += " " + Messages.get(Weapon.class, "excess_str", hero.STR() - STRReq());
        }
        info += RingOfForce.weaponBonusInfo(hero,this);

        info += "\n\n" + Messages.get(this, "fast");
		info += Messages.get(this, "no_equip");
        switch (augment) {
            case SPEED:
                info += " " + Messages.get(Weapon.class, "faster");
                break;
            case DAMAGE:
                info += " " + Messages.get(Weapon.class, "stronger");
                break;
            case MAGIC:
                info += " " + Messages.get(Weapon.class, "magical", weaponTier());
                break;
            case NONE:
        }

        if (isEquipped(hero) && !hasCurseEnchant() && hero.buff(HolyWeapon.HolyWepBuff.class) != null
                && (hero.subClass != HeroSubClass.PALADIN || enchantment == null)){
            info += "\n\n" + Messages.capitalize(Messages.get(Weapon.class, "enchanted", Messages.get(HolyWeapon.class, "ench_name", Messages.get(Enchantment.class, "enchant"))));
            info += " " + Messages.get(HolyWeapon.class, "ench_desc");
        } else if (enchantment != null && (cursedKnown || !enchantment.curse())){
            info += "\n\n" + Messages.capitalize(Messages.get(Weapon.class, "enchanted", enchantment.name()));
            if (enchantHardened) info += " " + Messages.get(Weapon.class, "enchant_hardened");
            info += " " + enchantment.desc(this);
        } else if (enchantHardened){
            info += "\n\n" + Messages.get(Weapon.class, "hardened_no_enchant");
        }
		return info;
	}

	public boolean ritualReady() {
		return kills >= KILLS_TO_RITUAL;
	}

	public int killsToRitual() {
		return Math.max(0, KILLS_TO_RITUAL - kills);
	}

	public void onKill(Hero hero) {
		if (!hero.subClass.is(HeroSubClass.PIOUS) || ritualReady()) {
			return;
		}
		kills++;
		if (ritualReady()) {
			Buff.detach(hero, RitualTracker.class);
			GLog.p(Messages.get(this, "ready"));
			ActionIndicator.refresh();
			updateQuickslot();
		}
	}

	public void resetRitual(Hero hero) {
		kills = 0;
		if (hero != null && hero.subClass.is(HeroSubClass.PIOUS)) {
			Buff.affect(hero, RitualTracker.class);
			ActionIndicator.refresh();
		}
		updateQuickslot();
	}

	@Override
	public boolean doPickUp(Hero hero, int pos) {
		boolean picked = super.doPickUp(hero, pos);
		if (picked) {
			resetRitual(hero);
		}
		return picked;
	}

	@Override
	protected void onDetach() {
		super.onDetach();
		Hero hero=ritualOwner();
        if (hero != null) {
			Buff.detach(hero, RitualTracker.class);
			ActionIndicator.refresh();
		}
	}

	@Override
	public void onThrow(int cell) {
        Hero hero=ritualOwner();
		if (hero != null) {
			resetRitual(null);
			Buff.detach(hero, RitualTracker.class);
		}
		super.onThrow(cell);
	}

    public boolean coopAttackAllowed(Hero owner){
        CoopParty party=CoopParty.active();
        return party!=null&&owner!=null&&party.contains(owner)&&party.ownerOf(this)==owner
                &&!party.incapacitated(owner)&&owner.isAlive()&&owner.heroClass==HeroClass.FRIAR
                &&owner.subClass==HeroSubClass.PIOUS&&owner.paralysed==0&&!WarCommander.protects(owner)
                &&!owner.belongings.lostInventory()&&owner.belongings.backpack.contains(this)
                &&owner.belongings.weapon()!=this&&owner.belongings.abilityWeapon==null&&owner.belongings.thrownWeapon==null
                &&owner.buff(RingOfForce.BrawlersStance.class)==null&&isIdentified()&&!cursed&&enchantment==null
                &&augment!=Augment.MAGIC&&quantity()==1&&whaleOwner()==0&&!isExtractionRaidLoot();
    }
    public boolean coopStabAllowed(Hero owner){
        return coopAttackAllowed(owner)&&ritualReady()&&owner.buff(Reason.class)!=null;
    }
    public boolean coopCanTarget(Hero owner,int cell,boolean special){
        if(!(special?coopStabAllowed(owner):coopAttackAllowed(owner))||!Dungeon.level.insideMap(cell)
                ||owner.fieldOfView==null||!owner.fieldOfView[cell])return false;
        if(cell==owner.pos)return special;
        Char enemy=Actor.findChar(cell);
        return enemy!=null&&enemy.isAlive()&&enemy.invisible==0&&!CoopParty.active().incapacitated(enemy)
                &&(enemy instanceof Mob&&enemy.alignment==Char.Alignment.ENEMY||CoopParty.active().friendlyTarget(owner,enemy))
                &&!owner.isCharmedBy(enemy)&&!enemy.rejectsAttackDelivery(owner)&&!WarCommander.protects(enemy)
                &&canReach(owner,cell);
    }
    public boolean attackForCoop(Hero owner,int cell,boolean special){
        if(!Actor.isCurrentActor(owner)||owner.sprite!=null||!coopCanTarget(owner,cell,special))return false;
        if(cell==owner.pos){stabSelf(owner);return true;}
        Char recipient=Actor.findChar(cell);
        Ballistica ray=new Ballistica(owner.pos,cell,Ballistica.STOP_TARGET);
        int[] edges=new int[Math.min(ray.dist,256)*2];
        for(int i=0;i<edges.length/2;i++){edges[2*i]=ray.path.get(i);edges[2*i+1]=ray.path.get(i+1);}
        CoopParty.active().recordWandTrace(owner,edges,special?0xFFC45083:0xFFF3D58A);
        owner.beginRangedAction();
        Invisibility.dispelForActor(owner);
        resolveAttack(owner,recipient,special);
        return true;
    }

    private void attackTarget(Hero hero, Char target, boolean special) {
        hero.sprite.attack(target.pos,()->resolveAttack(hero,target,special));
        hero.busy();
        Invisibility.dispel();
    }

    /** Shared native strike callback. The temporary alternate attacking item is
     * scoped to the physical weapon and never changes the selected room hero. */
    private void resolveAttack(Hero hero,Char target,boolean special){
        CoopParty party=CoopParty.active();
        ritualStab=special;
        hero.belongings.abilityWeapon=this;
        try{
            float delay=hero.attackDelay();
            boolean hadBloodGift=target.buff(BloodGift.class)!=null;
            int preHP=target.HP;
            boolean attacked=special?hero.attack(target,1,0,Char.INFINITE_ACCURACY):hero.attack(target);
            // PvP may opt into attack delivery but never farm PvE ritual rewards.
            boolean bloodReward=party==null||target.alignment==Char.Alignment.ENEMY&&!party.contains(target);
            if(attacked&&hero.subClass.is(HeroSubClass.PIOUS)&&bloodReward){
                int damage=Math.max(0,preHP-Math.max(0,target.HP));
                BloodGift.applyTo(target);
                if(!hadBloodGift)BloodGift.restoreReason(hero,target,damage);
            }
            if(special){
                if(attacked&&bloodReward){
                    Reason.gainReason(hero,50);
                    GLog.w(Messages.get(this,"stab_enemy"));
                }
                resetRitual(hero);
                if(party!=null)hero.commitCoopInstantAction();
                hero.next();
            }else if(hero.buff(Talent.LethalMomentumTracker.class)!=null){
                hero.buff(Talent.LethalMomentumTracker.class).detach();
                if(party!=null)hero.commitCoopInstantAction();
                hero.next();
            }else{
                hero.spendAndNext(delay);
            }
        }finally{
            ritualStab=false;
            hero.belongings.abilityWeapon=null;
        }
    }


	private final CellSelector.Listener attacker = new CellSelector.Listener() {
		@Override
		public void onSelect(Integer target) {
			if (target == null || !(curUser instanceof Hero)) return;
			Hero hero = (Hero)curUser;
			Char ch = Actor.findChar(target);
			if (ch == null || ch == hero || ch.alignment != Char.Alignment.ENEMY || hero.isCharmedBy( ch )) {
				GLog.w(Messages.get(RitualDagger.this, "no_target"));
				return;
			}
			if (!canReach(hero, target)) {
				GLog.w(Messages.get(RitualDagger.this, "too_far"));
				return;
			}
			attackTarget(hero, ch, false);
		}

		@Override
		public String prompt() {
			return Messages.get(RitualDagger.this, "prompt_attack");
		}
	};
    @Override
    public float accuracyFactor(Char owner, Char target) {

        int encumbrance = 0;

        if( owner instanceof Hero ){
            encumbrance = STRReq() - ((Hero)owner).STR();
            if(((Hero)owner).hasTalent(Talent.FALSEHOOD_POWER)){
                encumbrance = Math.max(0, encumbrance - ((Hero)owner).pointsInTalent(Talent.FALSEHOOD_POWER)-2);
            }
        }

        float ACC = this.ACC;

        if (owner.buff(Wayward.WaywardBuff.class) != null && enchantment instanceof Wayward){
            ACC /= 5;
        }


        return encumbrance > 0 ? (float)(ACC / Math.pow( 1.5, encumbrance )) : ACC;
    }

    @Override
    public float delayFactor( Char owner ) {
        return baseDelay(owner) * (1f/speedMultiplier(owner));
    }

	private final CellSelector.Listener stabber = new CellSelector.Listener() {
		@Override
		public void onSelect(Integer target) {
			if (target == null || !(curUser instanceof Hero) ) return;
			Hero hero = (Hero)curUser;
			if (target == hero.pos) {
				stabSelf(hero);
				return;
			}
			Char ch = Actor.findChar(target);
			if (ch == null || ch == hero || ch.alignment != Char.Alignment.ENEMY || !canReach(hero, target) ) {
				GLog.w(Messages.get(RitualDagger.this, "bad_stab_target"));
				return;
			}

			attackTarget(hero, ch, true);

		}

		@Override
		public String prompt() {
			return Messages.get(RitualDagger.this, "prompt_stab");
		}
	};

	public void stabSelf(Hero hero) {
		if (!ritualReady()) {
			GLog.w(Messages.get(this, "not_ready"));
			return;
		}
		if(hero.sprite!=null){
            hero.sprite.operate(hero.pos);
            hero.sprite.emitter().burst(ShadowParticle.CURSE,6);
        }
        if(CoopParty.active()!=null){
            hero.beginRangedAction();
            hero.commitCoopInstantAction();
        }
		Sample.INSTANCE.play(Assets.Sounds.CURSED);
		GLog.w(Messages.get(this, "stab_self"));
		Reason.loseReason(hero, 100);
		hero.damage(1, this, DamageTag.PHYSICAL, DamageTag.NO_ARMOR);
		if (!hero.isAlive()) {
			Dungeon.fail(this);
			GLog.n(Messages.get(this, "ondeath"));
		}
		resetRitual(hero);
		hero.next();
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(KILLS, kills);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		kills = bundle.getInt(KILLS);
	}
    @Override
    public int excessStrengthDamage(Hero owner){
        int extra=owner.STR()-STRReq();
        return extra>0?Hero.heroDamageIntRange(owner,0,extra):0;
    }

    @Override
    public int damageRoll(Char owner) {
        int damage = super.damageRoll(owner);

        if (owner instanceof Hero) {
            int exStr = ((Hero)owner).STR() - STRReq();
            if (exStr > 0) {
                damage += Hero.heroDamageIntRange((Hero)owner,0,exStr);
            }
            if(((Hero)owner).hasTalent(Talent.STRENGTH_GREATEST)){
                damage += Hero.heroDamageIntRange((Hero)owner,0,((Hero)owner).pointsInTalent(Talent.STRENGTH_GREATEST));
            }
        }

        return ritualStab ? damage * 4 : damage;
    }

	public static class RitualTracker extends Buff {
		{
			type = buffType.POSITIVE;
            revivePersists = true;
		}

		@Override
		public int icon() {
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.RITUAL;
		}

		@Override
		public String desc() {
			return Messages.get(this,"desc",remaining());
        }
        private int remaining(){
            RitualDagger dagger=target instanceof Hero?((Hero)target).belongings.getItem(RitualDagger.class):null;
            return dagger==null?KILLS_TO_RITUAL:dagger.killsToRitual();
        }
        @Override public String iconTextDisplay(){
            return Integer.toString(remaining());
		}
	}

	public static class BloodGift extends Buff {
		{
			type = buffType.NEGATIVE;
		}

		public static void applyTo(Char target) {
			if (target == null || target.buff(BloodGift.class) != null) {
				return;
			}
			Buff.affect(target, BloodGift.class);
			if (target.sprite != null) {
				target.sprite.showStatus(CharSprite.ORANGE, Messages.get(BloodGift.class, "name"));
			}
		}

		public static void onPiousAttackDamage(Char attacker, Char target, int damage) {
			if (attacker instanceof Hero
					&& ((Hero) attacker).subClass.is(HeroSubClass.PIOUS)
					&& target != null
					&& target.buff(BloodGift.class) != null) {
				restoreReason((Hero) attacker, target, damage);
			}
		}

		public static void restoreReason(Hero hero, Char target, int damage) {
			if (hero == null || target == null || damage <= 0 || target.buff(BloodGift.class) == null) {
				return;
			}
			int gain = Math.max(1, damage / 5);
			if (Char.hasProp(target, Char.Property.BOSS)
					|| Char.hasProp(target, Char.Property.MINIBOSS)) {
				gain = Math.min(5, gain);
			}
			Reason.gainReason(hero, gain);
		}

		@Override
		public int icon() {
			return BuffIndicator.RITUAL;
		}

		@Override
		public boolean act() {
			diactivate();
			return true;
		}
	}
}
