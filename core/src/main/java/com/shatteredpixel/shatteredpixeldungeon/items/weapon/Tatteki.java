package com.shatteredpixel.shatteredpixeldungeon.items.weapon;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.tier6.TwoHandedGreatsword;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RevealedArea;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.NaturesPower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SandalsOfNature;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfSharpshooting;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ExoticScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Blindweed;
import com.shatteredpixel.shatteredpixeldungeon.plants.Firebloom;
import com.shatteredpixel.shatteredpixeldungeon.plants.Icecap;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sorrowmoss;
import com.shatteredpixel.shatteredpixeldungeon.plants.Stormvine;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public class Tatteki extends Weapon {

    public static final String AC_SHOOT		= "SHOOT";
    public static final String AC_LOAD		= "LOAD";

    static String firingSoundAsset() {
        return Assets.Sounds.BLAST;
    }

    {
        image = ItemSpriteSheet.TATTEKI;

        defaultAction = AC_SHOOT;
        usesTargeting = true;

        unique = true;
        bones = false;

    }


    public Bomb bomb = null;
    public int bombnumber = 0;

    @Override
    public ArrayList<String> actions(Hero hero) {
        ArrayList<String> actions = super.actions(hero);
        actions.add(AC_SHOOT);
        if(hero.hasTalent(Talent.KUNIKUCHI)){
            actions.add(AC_LOAD);
        }
        return actions;
    }
    /*
    public String targetingPrompt(){
        if(hero!=null && hero.buff(LoadCooldown.class)==null){
            return Messages.get(MissileWeapon.class, "prompt");
        }else{
            return null;
        }

    }
    public boolean useTargeting(){
        return targetingPrompt() != null;
    }

     */
    public static class LoadCooldown extends FlavourBuff {
        public int icon() { return BuffIndicator.LOADCOOL; }

        public float iconFadePercent() { return Math.max(0, visualcooldown() / 30); }
    };
    public static class Fix extends Buff {

        {
            type = buffType.POSITIVE;
        }
        @Override
        public boolean attachTo(Char target) {
            if(target.buff(this.getClass())==null && target.sprite != null){
                target.sprite.showStatus(CharSprite.ORANGE, name());
            }
            return super.attachTo(target);
        }
        @Override
        public int icon() {
            return BuffIndicator.FIX;
        }
        /*
        @Override
        public String iconTextDisplay() {
            return Integer.toString(left);
        }

         */

        @Override
        public String desc() {
            return Messages.get(this, "desc");
        }
        private final java.util.HashSet<Integer> coopOwners=new java.util.HashSet<>();
        public static void mark(Hero owner,Char victim){
            Fix fix=Buff.affect(victim,Fix.class);
            if(CoopParty.active()!=null)fix.coopOwners.add(owner.id());
        }
        public boolean markedBy(Hero owner){return owner!=null&&coopOwners.contains(owner.id());}
        boolean consume(Hero owner){
            if(!markedBy(owner))return false;
            coopOwners.remove(owner.id());
            if(coopOwners.isEmpty())detach();
            return true;
        }
        @Override public void storeInBundle(Bundle b){
            super.storeInBundle(b);
            int[] owners=new int[coopOwners.size()];int n=0;
            for(Integer id:coopOwners)owners[n++]=id;
            b.put("coop_owners",owners);
        }
        @Override public void restoreFromBundle(Bundle b){
            super.restoreFromBundle(b);coopOwners.clear();
            if(b.contains("coop_owners"))for(int id:b.getIntArray("coop_owners"))if(id>0)coopOwners.add(id);
        }
        public int left;
        public void set(int shots){
            left = Math.max(left, shots);
        }
    }

    @Override
    public void execute(Hero hero, String action) {
        if (action.equals(AC_SHOOT)) {
            curUser = hero;
            curItem = this;
            if(curUser.buff(LoadCooldown.class)==null && curItem.isEquipped(curUser)){
                usesTargeting = true;
                GameScene.selectCell( shooter );
            }else if(curUser.buff(LoadCooldown.class)!=null && curItem.isEquipped(curUser)){
                GLog.w( Messages.get(this, "unload"));
                usesTargeting = false;
                return;
            }else{
                GLog.w(Messages.get(this, "need_equip"));
                usesTargeting = false;
                return;
            }
        }else if(action.equals(AC_EQUIP)){
            equipSecondary(hero);
        }else if(action.equals(AC_LOAD)){
            GameScene.selectItem(itemSelector);
        }else{
            super.execute(hero, action);
        }
    }

    public boolean canUseBomb(Item item){
        return item instanceof Bomb;
    }

    protected WndBag.ItemSelector itemSelector = new WndBag.ItemSelector() {

        @Override
        public String textPrompt() {
            return Messages.get(Tatteki.class, "prompt1");
        }

        @Override
        public Class<?extends Bag> preferredBag(){
            return MagicalHolster.class;
        }

        @Override
        public boolean itemSelectable(Item item) {
            return canUseBomb(item);
        }

        @Override
        public void onSelect( Item item ) {
            if (item != null && item instanceof Bomb) {
                bomb = (Bomb) item;
                Hero hero = Dungeon.hero;
                bombnumber = hero.pointsInTalent(Talent.KUNIKUCHI)*2-1;
                hero.sprite.operate( hero.pos );
                Sample.INSTANCE.play( Assets.Sounds.UNLOCK );
                hero.busy();
                hero.spend( Actor.TICK );
                item.detach(hero.belongings.backpack);
            }
        }
    };


    @Override
    public int proc(Char attacker, Char defender, int damage) {
        return super.proc(attacker, defender, damage);
    }

    @Override
    public String info() {
        Hero hero=effectOwner();
        String info = super.info();

        String stats = Messages.get(this, "stats",
                Math.round(augment.damageFactor(min())),
                Math.round(augment.damageFactor(max())),
                STRReq());
        int statsEnd = stats.indexOf("\n\n");
        if (statsEnd < 0) statsEnd = stats.length();
        info += "\n\n" + stats.substring(0, statsEnd) + RingOfForce.weaponBonusInfo(this)
                + stats.substring(statsEnd);

        switch (augment) {
            case SPEED:
                info += "\n\n" + Messages.get(Weapon.class, "faster");
                break;
            case DAMAGE:
                info += "\n\n" + Messages.get(Weapon.class, "stronger");
                break;
            case NONE:
        }

        if (enchantment != null && (cursedKnown || !enchantment.curse())){
            info += "\n\n" + Messages.capitalize(Messages.get(Weapon.class, "enchanted", enchantment.name()));
            if (enchantHardened) info += " " + Messages.get(Weapon.class, "enchant_hardened");
            info += " " + enchantment.desc(this);
        } else if (enchantHardened){
            info += "\n\n" + Messages.get(Weapon.class, "hardened_no_enchant");
        }

        if (cursed && isEquipped( hero )) {
            info += "\n\n" + Messages.get(Weapon.class, "cursed_worn");
        } else if (cursedKnown && cursed) {
            info += "\n\n" + Messages.get(Weapon.class, "cursed");
        } else if (!isIdentified() && cursedKnown){
            info += "\n\n" + Messages.get(Weapon.class, "not_cursed");
        }

        if(bomb!=null){
            info += "\n\n" + Messages.get(this, "bomb",bomb.name(),bombnumber);
        }

        info += "\n\n" + Messages.get(MissileWeapon.class, "distance");

        return info;
    }

    @Override
    public int STRReq(int lvl) {
        Hero hero=effectOwner();
        if(hero!=null){
            return hero.STR;
        }else{
            return 10;
        }
    }

    @Override
    public int min(int lvl) {
        Hero hero=effectOwner();
        int dmg = lvl*2;
        if(hero!=null){
            dmg+=hero.lvl*2;
        }
        //return Math.max(0, dmg);
        return 0;
    }

    @Override
    public int max(int lvl) {
        Hero hero=effectOwner();
        int dmg = lvl*10;
        if(hero!=null){
            dmg+=hero.lvl*5;
        }
        return Math.max(0, dmg);
    }

    @Override
    public int targetingPos(Hero user, int dst) {
        return knockTamaru().targetingPos(user, dst);
    }
    private static final String BOMB = "bomb";
    private static final String NUMBER= "number";
    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(BOMB, bomb);
        bundle.put(NUMBER, bombnumber);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);

        bomb = (Bomb) bundle.get(BOMB);
        bombnumber = bundle.getInt(NUMBER);
    }

    private int targetPos;

    @Override
    public int damageRoll(Char owner) {
        int damage = augment.damageFactor(super.damageRoll(owner));

        return damage;
    }


    @Override
    public int buffedLvl() {
        Hero hero=effectOwner();
        if (isCrystalExhausted()) return 0;
        if (hero != null && isEquipped(hero)){
            KindOfWeapon other = null;
            if (hero.belongings.weapon() != this) other = hero.belongings.weapon();
            if (hero.belongings.secondWep() != this) other = hero.belongings.secondWep();
            if (other instanceof MeleeWeapon) {
                int otherLevel = other.buffedLvl();
                return otherLevel;
            }
        }
        return effectiveWeaponLevel(super.buffedLvl());
    }

    @Override
    public boolean isUpgradable() {
        return false;
    }

    @Override
    public int normalCrystalLevel() {
        Hero hero=effectOwner();
        if (hero != null && isEquipped(hero)) {
            KindOfWeapon other = hero.belongings.weapon() == this
                    ? hero.belongings.secondWep() : hero.belongings.weapon();
            if (other instanceof MeleeWeapon) return other.level();
        }
        return level();
    }

    private static void startCooldown(Hero user){
        int rank=user.pointsInTalent(Talent.SOKO);
        Buff.affect(user,LoadCooldown.class,30-(rank>0?1+3*rank:0));
    }
    private static void terrify(Hero owner){
        boolean[] fov=CoopParty.active()!=null?owner.fieldOfView:Dungeon.level.heroFOV;
        if(fov==null)return;
        for(Mob mob:Dungeon.level.mobs.toArray(new Mob[0])){
            if(mob.alignment==Char.Alignment.ENEMY&&fov[mob.pos])
                Buff.affect(mob,Terror.class,3).object=owner.id();
        }
    }

    /** Native load keeps one detached physical bomb and the original rank-based shot count. */
    public boolean coopLoadAllowed(Hero owner){
        CoopParty p=CoopParty.active();
        return p!=null&&owner!=null&&p.contains(owner)&&p.ownerOf(this)==owner
                &&owner.heroClass==com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.NINJA
                &&owner.subClass==HeroSubClass.TATTEKI_NINJA&&owner.pointsInTalent(Talent.KUNIKUCHI)>0
                &&owner.isAlive()&&!p.incapacitated(owner)&&owner.paralysed==0&&!owner.belongings.lostInventory()
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(owner)
                &&quantity()==1&&whaleOwner()==0&&!isExtractionRaidLoot();
    }
    public static boolean coopBombCandidate(Hero owner,Item item){
        return owner!=null&&item!=null&&item.getClass()==Bomb.class
                &&((Bomb)item).fuse==null&&item.quantity()>0&&item.whaleOwner()==0
                &&!item.isExtractionRaidLoot()&&owner.belongings.backpack.contains(item);
    }
    public boolean loadBombForCoop(Hero owner,Item item){
        if(!Actor.isCurrentActor(owner)||owner.sprite!=null||!coopLoadAllowed(owner)||!coopBombCandidate(owner,item))return false;
        Item detached=item.detach(owner.belongings.backpack);
        if(!(detached instanceof Bomb)||detached.quantity()!=1)throw new IllegalStateException("Native bomb split failed");
        bomb=(Bomb)detached;
        bombnumber=owner.pointsInTalent(Talent.KUNIKUCHI)*2-1;
        owner.spend(Actor.TICK);
        return true;
    }
    private boolean coopPayloadValid(){
        return bomb==null?bombnumber==0:bomb.getClass()==Bomb.class&&bombnumber>=1&&bombnumber<=5
                &&bomb.coopExplosionTypeAllowed()&&bomb.quantity()==1;
    }
    /** This is the reviewed co-op subset of native detached-projectile
     * procs, not the full solo random enchantment distribution. */
    public static boolean coopEnchantTypeAllowed(Class<?> type){
        return type==Blazing.class||type==Chilling.class||type==Venomous.class
                ||type==Blocking.class||type==CorrosionEnchanted.class
                ||type==Vampiric.class||type==Vorpal.class;
    }
    public boolean coopRuneTarget(Hero owner){
        return owner!=null&&owner.heroClass==com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.NINJA
                &&owner.subClass==HeroSubClass.TATTEKI_NINJA
                &&isIdentified()&&cursedKnown&&!cursed&&owner.pointsNegative(Talent.CURSEDMAN)==0;
    }
    public boolean coopAimAllowed(Hero owner){
        CoopParty party=CoopParty.active();
        return party!=null&&owner!=null&&party.contains(owner)&&party.ownerOf(this)==owner
                &&owner.heroClass==com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.NINJA
                &&owner.subClass==HeroSubClass.TATTEKI_NINJA&&owner.belongings.secondWep()==this
                &&!owner.belongings.lostInventory()&&quantity()==1&&whaleOwner()==0&&!isExtractionRaidLoot()
                &&owner.buff(LoadCooldown.class)==null&&coopPayloadValid()
                &&cursedKnown&&!cursed&&(enchantment==null||coopEnchantTypeAllowed(enchantment.getClass()))&&augment!=Augment.MAGIC
                &&owner.pointsInTalent(Talent.QIANFA_THROWING)==0&&owner.pointsInTalent(Talent.PHANTOM_SHOOTER)==0
                &&owner.pointsInTalent(Talent.SHARED_ENCHANTMENT)==0
                &&owner.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TwinDemonEyes.class)==null
                &&owner.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.Throw_Skill.class)==null;
    }
    public boolean coopCanShoot(Hero owner,int cell){
        if(!coopAimAllowed(owner)||!owner.isAlive()||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(owner)
                ||!Dungeon.level.insideMap(cell)||cell==owner.pos||owner.fieldOfView==null||!owner.fieldOfView[cell])return false;
        Char victim=Actor.findChar(cell);
        if(victim!=null&&(!(victim instanceof Mob)&&!CoopParty.active().friendlyTarget(owner,victim)
                ||!CoopParty.attackTarget(owner,victim)||!victim.isAlive()||victim.invisible!=0
                ||victim.rejectsAttackDelivery(owner)||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(victim)
                ||RuneMark.hasUnportedMark(victim)))return false;
        return knockTamaru().throwPos(owner,cell)==cell&&(bomb==null||Bomb.coopBlastAllowed(cell));
    }
    public boolean shootForCoop(Hero owner,int cell){
        if(!Actor.isCurrentActor(owner)||owner.sprite!=null||!coopCanShoot(owner,cell))return false;
        Tamaru shot=knockTamaru();targetPos=cell;
        startCooldown(owner);
        Char enemy=Actor.findChar(cell);owner.beginRangedAction();
        float delay=shot.castDelay(owner,cell)+TwoHandedGreatsword.extraActionDelay(owner);
        Ballistica path=new Ballistica(owner.pos,cell,Ballistica.WONT_STOP);
        int dist=Math.min(256,path.path.indexOf(cell));int[] edges=new int[Math.max(0,dist)*2];
        for(int i=0;i<dist;i++){edges[2*i]=path.path.get(i);edges[2*i+1]=path.path.get(i+1);}
        terrify(owner);
        // Original onThrow explodes the payload before re-resolving the occupant.
        if(bomb!=null){
            Bomb charge=new Bomb();
            if(!charge.explodeForCoop(owner,cell))throw new IllegalStateException("Validated Tatteki blast failed");
            if(--bombnumber<=0){bombnumber=0;bomb=null;}
            enemy=Actor.findChar(cell);
        }
        if(CoopParty.active().incapacitated(owner)||!owner.isAlive()){
            // Blast may down its own shooter. Do not deliver a second attack from a downed hero.
            CoopParty.active().recordWandTrace(owner,edges,0xFFF0D2A6);
            return true;
        }
        if(enemy==null){
            if(owner.hasTalent(Talent.SEER_SHOT)&&owner.buff(Talent.SeerShotCooldown.class)==null){
                RevealedArea area=Buff.affect(owner,RevealedArea.class,5*owner.pointsInTalent(Talent.SEER_SHOT));
                area.depth=Dungeon.depth;area.branch=Dungeon.branch;area.pos=cell;
                Buff.affect(owner,Talent.SeerShotCooldown.class,20f);
            }
            owner.spend(delay);Talent.onRangedAttackLanded(owner,cell,shot);
        }else{
            owner.shoot(enemy,shot);
            if(owner.buff(Talent.LethalMomentumTracker.class)!=null){owner.buff(Talent.LethalMomentumTracker.class).detach();delay=0f;}
            owner.spend(delay);
        }
        CoopParty.active().recordWandTrace(owner,edges,0xFFF0D2A6);
        owner.next();return true;
    }

    public Tamaru knockTamaru(){
        return new Tamaru();
    }

    public class Tamaru extends MissileWeapon implements MissileWeapon.QianfaRepeatProjectile {

        @Override protected Hero effectOwner(){return Tatteki.this.effectOwner();}

        @Override
        public Weapon crystalSourceWeapon() {
            return Tatteki.this;
        }

        {
            image = ItemSpriteSheet.TAMARU;

            hitSound = Assets.Sounds.HIT_ARROW;

            setID = 0;
        }
        public boolean isIdentified() {
            return true;
        }

        @Override
        protected MissileWeapon createPhantomProjectile() {
            return markAsPhantom(Tatteki.this.knockTamaru());
        }

        @Override
        public int defaultQuantity() {
            return 1;
        }

        @Override
        public int min(int lvl) {
            Hero hero=effectOwner();
            int dmg = lvl*2;
            if(hero!=null){
                dmg+=hero.lvl*2;
            }
            //return Math.max(0, dmg);
            return 0;
        }

        @Override
        public int max(int lvl) {
            Hero hero=effectOwner();
            int dmg = lvl*10;
            if(hero!=null){
                dmg+=hero.lvl*5;
            }
            return Math.max(0, dmg);
        }

        @Override
        public Emitter emitter() {
            if (hero.buff(NaturesPower.naturesPowerTracker.class) != null){
                Emitter e = new Emitter();
                e.pos(5, 5);
                e.fillTarget = false;
                e.pour(LeafParticle.GENERAL, 0.01f);
                return e;
            } else {
                return super.emitter();
            }
        }
        @Override
        protected float baseDelay(Char owner) {
            /*
            if(Tatteki.this.augment==Augment.DAMAGE){
                return 1.5f;
            }else if(Tatteki.this.augment==Augment.SPEED){
                return 0.8f;
            }else{
                return 1f;
            }

             */
            return Tatteki.this.baseDelay(owner);
        }
        public Enchantment getEnchant(){
            return Tatteki.this.getEnchant();
        }


        @Override
        public int damageRoll(Char owner) {
            return Tatteki.this.damageRoll(owner);
        }

        @Override
        public boolean hasEnchant(Class<? extends Enchantment> type, Char owner) {
            return Tatteki.this.hasEnchant(type, owner);
        }

        @Override
        public int proc(Char attacker, Char defender, int damage) {

            return Tatteki.this.proc(attacker, defender, damage);
        }

        @Override
        public float delayFactor(Char user) {
            return Tatteki.this.delayFactor(user);
        }

        @Override
        public float accuracyFactor(Char owner, Char target) {
            Tatteki.Fix f=target.buff(Tatteki.Fix.class);
            if(f!=null){
                if(CoopParty.active()==null){f.detach();return Float.POSITIVE_INFINITY;}
                if(owner instanceof Hero&&f.consume((Hero)owner))return Float.POSITIVE_INFINITY;
            }
            return super.accuracyFactor(owner,target)*0.2f;
        }

        @Override
        public int STRReq(int lvl) {
            return Tatteki.this.STRReq();
        }

        @Override
        protected void onThrow( int cell ) {
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal.AttackWear crystalWear = prepareCrystalSourceUse();
			if (!phantomProjectile) {
				terrify(curUser);
			}
			if(!phantomProjectile && Tatteki.this.bomb!=null){
                Tatteki.this.bombnumber--;
                Bomb b = Reflection.newInstance(Tatteki.this.bomb.getClass());
                b.explode(cell);
                if(Tatteki.this.bombnumber<1){
                    Tatteki.this.bombnumber=0;
                    Tatteki.this.bomb=null;
                }
            }
            Char enemy = Actor.findChar( cell );
            if (enemy == null || enemy == curUser) {
                parent = null;
                triggerSeerShot(cell);
                Splash.at( cell, 0x88FFFFFF, 1 );
            } else {
				if (!curUser.shoot( enemy, this )) {
					Splash.at(cell, 0x88FFFFFF, 1);
				} else {
					consumeCrystalSource(crystalWear);
					onSuccessfulThrow(enemy);
				}
            }
        }
        @Override
        public void throwSound() {
            Sample.INSTANCE.play( Tatteki.firingSoundAsset(), 1, Random.Float(0.87f, 1.15f) );
        }

        @Override
        public void hitSound(float pitch) {
            // The projectile-flight callback plays the impact sound on hit and miss.
        }

        @Override
        protected void projectileImpactSound() {
            Sample.INSTANCE.play(Assets.Sounds.HIT_ARROW, 1f, 1f, 1f);
        }


        @Override
        public void cast(final Hero user, final int dst) {
            startCooldown(user);
            final int cell = throwPos( user, dst );
            Tatteki.this.targetPos = cell;

            super.cast(user, dst);
        }
    }

    private CellSelector.Listener shooter = new CellSelector.Listener() {
        @Override
        public void onSelect( Integer target ) {
            if (target != null && hero.buff(LoadCooldown.class)==null) {
                knockTamaru().cast(curUser, target);
            }
        }
        @Override
        public String prompt() {
            return Messages.get(SpiritBow.class, "prompt");
        }
    };
}
