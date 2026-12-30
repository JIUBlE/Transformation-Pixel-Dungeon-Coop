package com.shatteredpixel.shatteredpixeldungeon.items.artifacts;

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TwinDemonEyes;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.tier6.TwoHandedGreatsword;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RevealedArea;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.NaturesPower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.GuidingLight;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Shuriken;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class Shuriken_Box extends Artifact {
    public static final String AC_SHOOT       = "SHOOT";

    {
        image = ItemSpriteSheet.ARTIFACT_SHURIKEN;

        levelCap = 10;

        charge = 10;
        cooldown = 0;
        usesTargeting = true;
        //chargeCap = 5+level()*2;

        defaultAction = AC_SHOOT; //so it can be quickslotted
        bones = false;
        unique = true;
    }
    @Override
    public ArrayList<String> actions(Hero hero) {
        ArrayList<String> actions = super.actions( hero );
        if ((isEquipped( hero ) || hero.hasTalent(Talent.LIGHT_BOX))
                && charge > 0 && !visiblyCursed() && hero.buff(MagicImmune.class) == null) {
            actions.add(AC_SHOOT);
        }
        return actions;
    }
    @Override
    public int value() {
        return value(quantity);
    }

    public static int value(int quantity) {
        return 0;
    }
    @Override
    public void resetForTrinity(int visibleLevel) {
        super.resetForTrinity(visibleLevel);
        charge = 5+(level()*2); //sets charge to soft cap
    }


    public void directCharge( float amount){
        int chargeTarget = 25+(level()*2);
        if (charge < chargeTarget) {
            ;
            partialCharge += amount;
            while (partialCharge >= 1f) {
                charge++;
                partialCharge--;
            }
            if (charge >= chargeTarget){
                partialCharge = 0;
                charge = chargeTarget;
            }
            updateQuickslot();
        }
        updateQuickslot();
    }

    @Override
    public boolean doUnequip(Hero hero, boolean collect, boolean single) {
        if (super.doUnequip(hero, collect, single)){
            if (!collect || !hero.hasTalent(Talent.LIGHT_BOX)){
                if (activeBuff != null){
                    activeBuff.detach();
                    activeBuff = null;
                }
            } else if(CoopParty.active()==null || hero.belongings.backpack.contains(this)) {
                activate(hero);
            }

            return true;
        } else
            return false;
    }
    @Override
    public boolean collect( Bag container ) {
        if(CoopParty.active()!=null&&container.owner instanceof Hero){
            Shuriken_Box owned=((Hero)container.owner).belongings.getItem(Shuriken_Box.class);
            if(owned!=null&&owned!=this)return false;
        }
        if (super.collect(container)){
            if (container.owner instanceof Hero && passiveBuff == null
                    && ((Hero)container.owner).hasTalent(Talent.LIGHT_BOX)){
                Hero owner=(Hero)container.owner;
                // Backpack decoding occurs before CoopParty is attached.
                // Respect the saved native LostInventory choice on the
                // explicitly installed co-op authority backend as well.
                boolean cooperativeInventory=CoopParty.active()!=null
                        ||container.isLoading()&&com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime.isAuthorityRuntime();
                if((!cooperativeInventory||!owner.belongings.lostInventory()||keptThroughLostInventory(owner))
                        &&(CoopParty.active()==null||owner.belongings.backpack.contains(this)))
                    activate(owner);
            }
            return true;
        } else{
            return false;
        }
    }
    @Override
    public void execute(Hero hero, String action) {

        super.execute(hero, action);

        if (hero.buff(MagicImmune.class) != null) return;

        if (action.equals(AC_SHOOT)){

            curUser = hero;

            if ((!isEquipped(hero) && !hero.hasTalent(Talent.LIGHT_BOX))) {
                GLog.i( Messages.get(Artifact.class, "need_to_equip") );
                usesTargeting = false;

            } else if (charge < 1) {
                GLog.i( Messages.get(this, "no_charge") );
                usesTargeting = false;

            } else if (cursed) {
                GLog.w( Messages.get(this, "cursed") );
                usesTargeting = false;

            } else {
                curUser = hero;
                curItem = this;
                usesTargeting = true;
                GameScene.selectCell( shooter );
            }

        }
    }
    @Override
    public int targetingPos(Hero user, int dst) {
        return knockArrow().targetingPos(user, dst);
    }

    private int targetPos;

    public CellSelector.Listener shooter = new CellSelector.Listener() {
        @Override
        public void onSelect( Integer target ) {
            if (target != null) {
                knockArrow().cast(curUser, target);
            }
        }
        @Override
        public String prompt() {
            return Messages.get(SpiritBow.class, "prompt");
        }
    };

    /** Synchronize the real backpack recharge actor when a talent is acquired or replaced. */
    public void coopSyncLightBox(Hero owner){
        if(CoopParty.active()==null||owner==null||isEquipped(owner))return;
        if(owner.hasTalent(Talent.LIGHT_BOX)&&owner.belongings.backpack.contains(this)
                &&(!owner.belongings.lostInventory()||keptThroughLostInventory()))activate(owner);
        else if(passiveBuff!=null&&passiveBuff.target==owner){
            passiveBuff.detach();passiveBuff=null;
        }
    }

    /** Original equipped or Light Box backpack action; chained projectiles remain gated. */
    public int coopCharge(){return charge;}
    public int coopSoftCap(){return 5+2*level();}
    public boolean coopThrowAllowed(Hero owner){
        CoopParty p=CoopParty.active();
        return p!=null&&owner!=null&&p.contains(owner)&&!p.incapacitated(owner)&&owner.isAlive()
                &&!WarCommander.protects(owner)&&p.ownerOf(this)==owner
                &&owner.belongings.contains(this)&&!owner.belongings.lostInventory()
                &&(isEquipped(owner)||owner.hasTalent(Talent.LIGHT_BOX)&&owner.belongings.backpack.contains(this))
                &&passiveBuff!=null&&passiveBuff.target==owner
                &&quantity()==1&&whaleOwner()==0&&!isExtractionRaidLoot()&&isIdentified()
                &&!cursed&&charge>0&&owner.buff(MagicImmune.class)==null
                &&owner.pointsInTalent(Talent.QIANFA_THROWING)==0
                &&owner.pointsInTalent(Talent.PHANTOM_SHOOTER)==0
                &&owner.pointsInTalent(Talent.SHARED_ENCHANTMENT)==0
                &&owner.belongings.getItem(TwinDemonEyes.class)==null
                &&Ninja_Energy.NinjaAbility.Throw.coopProjectileAllowed(owner);
    }
    public boolean coopCanThrow(Hero owner,int cell){
        if(!coopThrowAllowed(owner)||!owner.isAlive()||WarCommander.protects(owner)
                ||!Dungeon.level.insideMap(cell)||cell==owner.pos||owner.fieldOfView==null||!owner.fieldOfView[cell])return false;
        Char victim=Actor.findChar(cell);
        if(victim!=null&&(!(victim instanceof Mob)&&!CoopParty.active().friendlyTarget(owner,victim)
                ||!CoopParty.attackTarget(owner,victim)||!victim.isAlive()||victim.invisible!=0
                ||victim.rejectsAttackDelivery(owner)||WarCommander.protects(victim)||RuneMark.hasUnportedMark(victim)))return false;
        return knockArrow().throwPos(owner,cell)==cell;
    }
    public boolean throwForCoop(Hero owner,int cell){
        if(!Actor.isCurrentActor(owner)||owner.sprite!=null||!coopCanThrow(owner,cell))return false;
        Hero previousUser=curUser;
        Item previousItem=curItem;
        SmallShuriken projectile=knockArrow();
        try{
            curUser=owner;curItem=this;targetPos=cell;
            owner.beginRangedAction();
            float delay=projectile.castDelay(owner,cell)+TwoHandedGreatsword.extraActionDelay(owner);
            Ballistica shot=new Ballistica(owner.pos,cell,Ballistica.WONT_STOP);
            int dist=Math.min(256,shot.path.indexOf(cell));int[] edges=new int[Math.max(0,dist)*2];
            for(int i=0;i<dist;i++){edges[2*i]=shot.path.get(i);edges[2*i+1]=shot.path.get(i+1);}
            boolean occupied=Actor.findChar(cell)!=null;
            // This projectile belongs to its persistent box, not a stack.
            charge--;
            updateQuickslot();
            if(!occupied){
                Ninja_Energy.NinjaAbility.Throw.coopEmptyImpact(owner,cell);
                owner.spend(delay);
            }
            projectile.onThrow(cell);
            if(occupied){
                if(owner.buff(Talent.LethalMomentumTracker.class)!=null){
                    owner.buff(Talent.LethalMomentumTracker.class).detach();delay=0f;
                }
                owner.spend(delay);
            }
            CoopParty.active().recordWandTrace(owner,edges,0xFFC6D2E8);
            owner.next();
            return true;
        }finally{curUser=previousUser;curItem=previousItem;}
    }

    /** Do not carry a former owner's recharge actor when the box is detached. */
    @Override protected void onDetach(){
        super.onDetach();
        if(CoopParty.active()!=null&&passiveBuff!=null){passiveBuff.detach();passiveBuff=null;}
    }

    public SmallShuriken knockArrow(){
        return new SmallShuriken();
    }

    public class SmallShuriken extends Shuriken implements MissileWeapon.QianfaRepeatProjectile {

        {
            image = ItemSpriteSheet.SMALLSKURIKEN;
            setID = 0;
            tier = 1;
        }

        @Override
        protected MissileWeapon createPhantomProjectile() {
            return markAsPhantom(Shuriken_Box.this.knockArrow());
        }

        public boolean isIdentified() {
            return true;
        }

        @Override
        public int defaultQuantity() {
            return 1;
        }

        @Override
        public Emitter emitter() {
            return super.emitter();
        }

        @Override
        public int damageRoll(Char owner) {
            return super.damageRoll(owner);
        }

        @Override
        public int level() {
            return Shuriken_Box.this.level()/2;
        }

        private boolean illuminatedTarget;
		private boolean artifactUseReported;

        @Override
        public int proc(Char attacker, Char defender, int damage) {
            Hero owner=CoopParty.active()==null?curUser:attacker instanceof Hero?(Hero)attacker:null;
            if (defender instanceof Mob
                    && defender.buff(Talent.SuckerPunchTracker.class) == null
            && Random.Int(10)<Shuriken_Box.this.level()+1){
                Buff.affect(defender, Paralysis.class,2);
                Buff.affect(defender, Talent.SuckerPunchTracker.class);
            }
			if (!phantomProjectile && !artifactUseReported) {
				if(owner!=null)Talent.onArtifactUsed(owner);
				artifactUseReported = true;
			}
            if (illuminatedTarget
                    && owner != null
                    && (CoopParty.active()!=null || owner==Dungeon.hero)
                    && owner.subClass.is(HeroSubClass.PRIEST)
                    && defender.alignment == Char.Alignment.ENEMY) {
                defender.damage(5+owner.lvl, GuidingLight.INSTANCE, DamageTag.MAGICAL);
            }
            return super.proc(attacker, defender, damage);
        }


        @Override
        public int STRReq(int lvl) {
            if(CoopParty.active()==null)return curUser.STR;
            Hero owner=Shuriken_Box.this.effectOwner();
            return owner==null?0:owner.STR;
        }

        @Override protected Hero effectOwner(){
            return CoopParty.active()==null?super.effectOwner():Shuriken_Box.this.effectOwner();
        }

        @Override
        protected void onThrow( int cell ) {
            Char enemy = Actor.findChar( cell );
            if (enemy == null || enemy == curUser) {
                parent = null;
                triggerSeerShot(cell);
                if(CoopParty.active()==null||curUser.sprite!=null)Splash.at(cell,0xA9A6ABFF,1);
                // Water/gas-special selectors are currently gated in coopCanThrow.
				if(CoopParty.active()==null&&!phantomProjectile && hero.buff(Ninja_Energy.Throw_Skill.class)!=null && Dungeon.level.water[hero.pos]){
                    if(hero.buff(Ninja_Energy.Gas_Storage.class)!=null){
                        Ninja_Energy.Gas_Storage gas_storage=hero.buff(Ninja_Energy.Gas_Storage.class);
                        for(Blob blob:gas_storage.blobs.values()){
                            GameScene.add(Blob.seed(cell,10,blob.getClass()));
                        }
                        gas_storage.detach();
                    }
                    Ninja_Energy.Throw_Skill b = hero.buff(Ninja_Energy.Throw_Skill.class);
                    b.detach();
                    Ninja_Energy.NinjaAbility.Throw_Water(hero.pos,cell);
                }
            } else {
                illuminatedTarget = enemy.buff(GuidingLight.Illuminated.class) != null;
				if (!curUser.shoot( enemy, this )) {
					if(CoopParty.active()==null||curUser.sprite!=null)Splash.at(cell,0xA9A6ABFF,1);
				} else {
					onSuccessfulThrow(enemy);
				}
            }
        }

        @Override
        public void throwSound() {
            Sample.INSTANCE.play( Assets.Sounds.HIT_STAB, 1, Random.Float(0.87f, 1.15f) );
        }

        int flurryCount = -1;
        Actor flurryActor = null;

        @Override
        public void cast(final Hero user, final int dst) {
			Shuriken_Box.this.targetPos = throwPos( user, dst );
            Shuriken_Box.this.charge--;
            super.cast(user, dst);
        }
    }
    private static final String BUFF = "buff";

    // Keep the native item-bound recharge actor's identity and exact deadline
    // when a co-op room is restored. Char's generic buff decoder cannot create
    // this non-static artifact-bound buff, and a new actor would desync the schedule.
    private transient Bundle coopRechargeState;

    // Native detach removes the buff from the owner, not its target field.
    // A detached item-bound actor must not be mistaken for a live one
    // after resurrection, nor serialized as an active recharge deadline.
    private boolean rechargeAttached(){
        return passiveBuff!=null&&passiveBuff.target!=null&&passiveBuff.target.buffs().contains(passiveBuff);
    }

    @Override
    public void activate(Char ch){
        if(CoopParty.active()!=null){
            if(rechargeAttached()&&passiveBuff.target==ch)return;
            if(passiveBuff!=null&&!rechargeAttached())passiveBuff=null;
            // Earlier co-op checkpoints could store a stale detached actor
            // on a locked item. An actual live re-equip/recovery starts a
            // fresh native recharge actor; it is not checkpoint decoding.
            if(Actor.isCurrentActor(ch))coopRechargeState=null;
        }
        if(coopRechargeState!=null){
            if(passiveBuff!=null)throw new IllegalStateException("Duplicate native recharge actor");
            passiveBuff=passiveBuff();
            // Detached checkpoint decoding is the only valid restoration
            // site. Native ArtifactBuff.attachTo can apply a load delay;
            // restore the exact deadline afterwards, before registration.
            if(Actor.chars().contains(ch))throw new IllegalStateException("Saved recharge cannot attach to a live registered actor");
            if(!passiveBuff.attachTo(ch))throw new IllegalStateException("Cannot restore native recharge actor");
            passiveBuff.restoreFromBundle(coopRechargeState);
            coopRechargeState=null;
        }else super.activate(ch);
    }

    @Override
    public void storeInBundle( Bundle bundle ) {
        super.storeInBundle(bundle);
        if(CoopParty.active()!=null&&rechargeAttached()){
            if(Actor.findById(passiveBuff.id())!=passiveBuff)
                throw new IllegalStateException("Attached native recharge actor is not registered");
            Bundle recharge=new Bundle();passiveBuff.storeInBundle(recharge);bundle.put("coop_recharge",recharge);
        }
        if (activeBuff != null) bundle.put(BUFF, activeBuff);
    }

    @Override
    public void restoreFromBundle( Bundle bundle ) {
        super.restoreFromBundle(bundle);
        if(bundle.contains("coop_recharge"))coopRechargeState=bundle.getBundle("coop_recharge");
        if (bundle.contains(BUFF)){
            activeBuff = new shurikenRecharge();
            activeBuff.restoreFromBundle(bundle.getBundle(BUFF));
        }
        if(charge<0){
            charge=0;
        }
        if(partialCharge<0){
            partialCharge=0;
        }
        if(charge>100){
            charge=25;
        }
    }

    @Override
    protected ArtifactBuff passiveBuff() {
        return new shurikenRecharge();
    }

    @Override
    public void fillBattleCharge() {
        int naturalTarget = 5 + 2 * level();
        if (charge < naturalTarget) {
            charge = naturalTarget;
            partialCharge = 0;
            updateQuickslot();
        }
    }

    @Override
    public void charge(Hero target, float amount) {
        if (cursed || target.buff(MagicImmune.class) != null) return;
        int chargeTarget = 5+(level()*2);
        if (charge < chargeTarget*2){
            if (!isEquipped(target)) amount *= 0.75f*target.pointsInTalent(Talent.LIGHT_BOX)/3f;
            partialCharge += 0.5f*amount;
            if (partialCharge >= 1) {
                charge += (int)partialCharge;
                partialCharge -=(int)partialCharge;;
            }
            updateQuickslot();
        }
    }

    @Override
    public String desc() {
        String desc = super.desc();

        if (isEquipped( Dungeon.hero )){
            desc += "\n\n";
            if (cursed)
                desc += Messages.get(this, "desc_cursed");
            else
                desc += Messages.get(this, "desc_equipped",knockArrow().min(),knockArrow().max(),
						Messages.decimalFormat("##.#",Math.min(100,(level()+1)*10)));
        }
        return desc;
    }

    public class shurikenRecharge extends ArtifactBuff{

        @Override
        public boolean act() {
            Hero owner=CoopParty.active()==null?hero:target instanceof Hero?(Hero)target:null;
            if(CoopParty.active()!=null && (owner==null || !owner.belongings.contains(Shuriken_Box.this)
                    || !isEquipped(owner)&&!owner.hasTalent(Talent.LIGHT_BOX))){
                if(passiveBuff==this)passiveBuff=null;
                detach();return true;
            }
            int chargeTarget = 5+(level()*2);
            if (charge < chargeTarget
                    && !cursed
                    && target.buff(MagicImmune.class) == null
                    && owner!=null && Regeneration.regenOn(owner)) {

                //gains a charge in 40 - 2*missingCharge turns

                float chargeGain = (1 / Math.max((40f - 2*(chargeTarget - charge)),10));
                if (!isEquipped(owner)){
                    chargeGain *= 0.75f* owner.pointsInTalent(Talent.LIGHT_BOX)/3f;
                }
                chargeGain *= (float)(RingOfEnergy.continuousArtifactChargeMultiplier(target));
                partialCharge += chargeGain;
                if (partialCharge >= 1) {
                    charge += (int)partialCharge;
                    partialCharge -=(int)partialCharge;;
                }
            }



            updateQuickslot();

            spend( TICK );

            return true;
        }

        public void gainExp( float levelPortion ) {
            Hero owner=CoopParty.active()==null?hero:target instanceof Hero?(Hero)target:null;
            if (owner==null || cursed || target.buff(MagicImmune.class) != null || levelPortion == 0
                    || CoopParty.active()!=null&&(!owner.belongings.contains(Shuriken_Box.this)||!isEquipped(owner)&&!owner.hasTalent(Talent.LIGHT_BOX))) return;

            exp += Math.round(levelPortion*100);

            //past the soft charge cap, gaining  charge from leveling is slowed.
            if (charge > 5+(level()*2)){
                levelPortion *= (5+((float)level()*2))/charge;
            }
            if (!isEquipped(owner)){
                levelPortion *= 0.75f* owner.pointsInTalent(Talent.LIGHT_BOX)/3f;
            }
            partialCharge += levelPortion*6f;

            if (exp > 100+level()*30 && level() < levelCap){
                exp -= 100+level()*30;
                GLog.p( Messages.get(this, "levelup") );
                Catalog.countUses(Shuriken_Box.class, 1);
                upgrade();
            }

        }
    }
}
