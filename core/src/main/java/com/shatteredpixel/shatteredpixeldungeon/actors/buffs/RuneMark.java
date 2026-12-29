package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWeapon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ElmoParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.EnergyParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blooming;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Chilling;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.CorrosionEnchanted;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Corrupting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Elastic;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Eldritch;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Grim;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Kinetic;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Lucky;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Sweeping;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Unstable;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Vampiric;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Venomous;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Vorpal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Set;

public class RuneMark extends Buff {
    public HashMap<Class<? extends Weapon.Enchantment>, Weapon.Enchantment> enchantments=new HashMap<Class<? extends Weapon.Enchantment>, Weapon.Enchantment>();
    public static String ENCHANTMENTS = "enchantments";
    public static String TIMES = "times";
    @Override
    public boolean attachTo( Char target ) {
        return super.attachTo( target );

    }
    public Wand lastWand;
    // Mark/weapon identities survive a genuine room checkpoint. No owner aliasing.
    private int ownerId;
    private String lastCoopWand;
    public static RuneMark forHero(Char target,Hero owner){
        if(target==null||owner==null)return null;
        CoopParty party=CoopParty.active();
        if(party==null)return target.buff(RuneMark.class);
        if(!party.contains(owner))return null;
        for(RuneMark mark:target.buffs(RuneMark.class))if(mark.ownerId==owner.id())return mark;
        return null;
    }
    /** Reviewed native rune effects, including the complete random Unstable table. */
    private static boolean coopRune(Weapon.Enchantment e){
        return e instanceof Blazing||e instanceof Chilling||e instanceof Kinetic||e instanceof Venomous
                ||e instanceof Blocking||e instanceof Blooming||e instanceof Eldritch||e instanceof Lucky
                ||e instanceof Projecting||e instanceof CorrosionEnchanted||e instanceof Grim||e instanceof Vampiric
                ||e instanceof Crystal||e instanceof Sweeping||e instanceof Vorpal
                ||e instanceof Shocking||e instanceof Elastic||e instanceof Corrupting||e instanceof Unstable;
    }
    private boolean validCoopMark(){
        if(ownerId<=0||enchantments.isEmpty()||times<1||times>2)return false;
        for(Weapon.Enchantment e:enchantments.values())if(!coopRune(e))return false;
        CoopParty party=CoopParty.active();
        Actor owner=Actor.findById(ownerId);
        return party!=null&&owner instanceof Hero&&party.contains((Hero)owner);
    }
    public static boolean hasUnportedMark(Char target){
        for(RuneMark mark:target.buffs(RuneMark.class))if(!mark.validCoopMark())return true;
        return false;
    }
    /** Native mark application used by both ordinary and unarmed attacks. */
    public static void markAttack(Hero owner,Char defender,boolean show,Weapon.Enchantment... effects){
        CoopParty party=CoopParty.active();
        if(owner==null||defender==null||defender==owner||!defender.isAlive()||defender.isImmune(RuneMark.class))return;
        if(party!=null&&(!party.contains(owner)||party.incapacitated(owner)||party.incapacitated(defender)
                ||WarCommander.protects(defender)||!CoopParty.attackTarget(owner,defender)))return;
        RuneMark mark=forHero(defender,owner);
        if(mark==null){
            boolean any=false;
            for(Weapon.Enchantment e:effects)if(e!=null&&!e.curse()&&(party==null||coopRune(e))){any=true;break;}
            if(!any)return;
            mark=new RuneMark();
            if(party!=null)mark.ownerId=owner.id();
            if(!mark.attachTo(defender))return;
        }
        for(Weapon.Enchantment e:effects)if(e!=null&&(party==null||coopRune(e)))mark.addEnchantment(e);
        if(mark.enchantments.isEmpty()){mark.detach();return;}
        if(show&&defender.sprite!=null)defender.sprite.showStatusWithIcon(CharSprite.ORANGE,Messages.get(RuneMark.class,"name"),FloatingText.NO_ICON);
        int rank=owner.pointsInTalent(Talent.DARKMARK);
        if(rank>2)Buff.affect(defender,Weakness.class,3);
        if(rank>1)Buff.affect(defender,Vulnerable.class,3);
        if(rank>0)Buff.affect(defender,Hex.class,3);
    }
    public static void exploreForCoop(Hero owner,Char target,Wand wand){
        RuneMark mark=forHero(target,owner);
        CoopParty party=CoopParty.active();
        if(mark==null||party==null||!mark.validCoopMark()||!owner.isAlive()||party.incapacitated(owner)
                ||!target.isAlive()||party.incapacitated(target)||WarCommander.protects(target))return;
        // A revoked room consent never triggers an old PvP mark.
        if(party.blocksFriendlyEffect(owner,target)){mark.detach();return;}
        mark.exploreForOwner(wand,owner,true);
    }
    private static boolean affected(Char ch,Hero owner,boolean coop){
        if(!coop)return ch.alignment!=Char.Alignment.ALLY;
        CoopParty party=CoopParty.active();
        return ch!=owner&&ch.isAlive()&&!party.incapacitated(ch)&&!WarCommander.protects(ch)
                &&!party.blocksFriendlyEffect(owner,ch)&&(ch.alignment!=Char.Alignment.ALLY||party.friendlyTarget(owner,ch));
    }
    private static boolean enemyAffected(Char ch,Hero owner,boolean coop){
        return ch.alignment==Char.Alignment.ENEMY||coop&&CoopParty.active().friendlyTarget(owner,ch);
    }
    public int times=2;
    @Override
    public int icon() {
        return BuffIndicator.RUNEMARK;
    }
    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(ENCHANTMENTS,enchantments.values());
        bundle.put(TIMES,times);
        if(ownerId>0)bundle.put("coop_owner",ownerId);
        if(lastCoopWand!=null)bundle.put("coop_last_wand",lastCoopWand);

    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        Collection<Bundlable> collection = bundle.getCollection( ENCHANTMENTS );
        for (Bundlable e : collection) {
            Weapon.Enchantment blob = (Weapon.Enchantment)e;
            enchantments.put( blob.getClass(), blob );
        }
        times = bundle.getInt(TIMES);
        ownerId=bundle.getInt("coop_owner");
        lastCoopWand=bundle.contains("coop_last_wand")?bundle.getString("coop_last_wand"):null;

    }

    @Override
    public String desc() {
        String d=Messages.get(this, "desc");
        for (Weapon.Enchantment e : enchantments.values()){
            d+="\n_"+e.name()+"_";
        }
        return d;
    }

    public void addEnchantment(Weapon.Enchantment enchantment){
        if(!enchantment.curse()){
            enchantments.put(enchantment.getClass(), enchantment);
        }
    }
    //to do 将英雄的武器附魔添加到这个标记上
    public void addEnchantments(Hero attacker){

    }

    public void explore(Wand wand){
        // All cooperative triggers must identify the authenticated native caster.
        if(CoopParty.active()!=null)return;
        exploreForOwner(wand,hero,false);
    }

    private void exploreForOwner(Wand wand,Hero owner,boolean coop){
        String currentWand=coop&&wand!=null?wand.coopRuneIdentity():null;
        boolean changedWand=coop?lastCoopWand!=null&&!lastCoopWand.equals(currentWand):lastWand!=null&&wand!=lastWand;
        int explosionRange=1;
        if(owner.pointsInTalent(Talent.RUNE_BLAST)>2){
            explosionRange=2;
        }
        int cell = target.pos;
        int num = enchantments.size();
        int s=0;
        ArrayList<Integer> affectedCells = new ArrayList<>();
        ArrayList<Char> affectedChars = new ArrayList<>();
        ArrayList<Char> eldritchDirectTargets = new ArrayList<>();

        if (ShatteredPixelDungeon.scene() instanceof GameScene && Dungeon.level.heroFOV[cell] ) {
            CellEmitter.center(cell).burst(BlastParticle.FACTORY, 30);
        }

        boolean terrainAffected = false;
        boolean[] explodable = new boolean[Dungeon.level.length()];
        BArray.not( Dungeon.level.solid, explodable);
        BArray.or( Dungeon.level.flamable, explodable, explodable);
        PathFinder.buildDistanceMap( cell, explodable, explosionRange );
        int unable=-1;
        if (enchantments.containsKey(Unstable.class)){
            unable= Random.Int(18);
        }
        for (int i = 0; i < PathFinder.distance.length; i++) {
            if (PathFinder.distance[i] != Integer.MAX_VALUE) {
                affectedCells.add(i);
                Char ch = Actor.findChar(i);
                if (ch != null && affected(ch,owner,coop)) {
                    affectedChars.add(ch);
                }
                if (ch != null && ch != owner && ch.isAlive() && (!coop||affected(ch,owner,true))) {
                    eldritchDirectTargets.add(ch);
                }
            }
        }

        boolean venomous = enchantments.containsKey(Venomous.class) || unable == 14;
        boolean vorpal = enchantments.containsKey(Vorpal.class) || unable == 15;
        boolean eldritch = enchantments.containsKey(Eldritch.class) || unable == 16;
        boolean crystal = enchantments.containsKey(Crystal.class) || unable == 17;
        if (eldritch) {
            applyEldritch(eldritchDirectTargets,num,owner,coop);
        }

        for (int i : affectedCells){
            Char ch = Actor.findChar(i);
            if(enchantments.containsKey(Shocking.class) && ch !=null && affected(ch,owner,coop) ){
                GameScene.add(coop?Electricity.seedFromCast(i,3,owner):Blob.seed(i,3,Electricity.class));
            }
            if(unable==0){
                GameScene.add(coop?Electricity.seedFromCast(i,3,owner):Blob.seed(i,3,Electricity.class));
            }
        }
        int sheild=0;
        for (Char ch : affectedChars){
            if(enchantments.containsKey(Blazing.class) && affected(ch,owner,coop) ){
                if(coop)Buff.affect(ch,Burning.class).reigniteFrom(ch,8f,owner);
                else Buff.affect(ch,Burning.class).reignite(ch,8f);
            }
            if(unable==1 && affected(ch,owner,coop) ){
                if(coop)Buff.affect(ch,Burning.class).reigniteFrom(ch,8f,owner);
                else Buff.affect(ch,Burning.class).reignite(ch,8f);
            }
            if(enchantments.containsKey(Blocking.class) && affected(ch,owner,coop) ){
                sheild+=6;
            }
            if(unable==2 && affected(ch,owner,coop) ){
                sheild+=6;
            }
            if(enchantments.containsKey(Blooming.class) && affected(ch,owner,coop) ){
                Buff.affect(ch, Roots.class,3);
            }
            if(unable==3&& affected(ch,owner,coop) ){
                Buff.affect(ch, Roots.class,3);
            }
            if(enchantments.containsKey(Chilling.class) && affected(ch,owner,coop) ){
                Buff.affect(ch, Chill.class,10);
            }
            if(unable==4 && affected(ch,owner,coop) ){
                Buff.affect(ch, Chill.class,10);
            }
            if(venomous && enemyAffected(ch,owner,coop)){
                Poison poison = ch.buff(Poison.class);
                if (poison == null){
                    poison = Buff.affect(ch, Poison.class);
                    if (poison != null){
                        poison.delay(3f);
                        poison = ch.buff(Poison.class);
                    }
                }
                if (poison != null){
                    if(coop)poison.extendFromCast(4f*num,owner);
                    else poison.extend(4f*num);
                }
            }
            if(vorpal && enemyAffected(ch,owner,coop)
                    && !ch.isImmune(Bleeding.class)){
                if(coop)Buff.affect(ch,Bleeding.class).setFromCast(4f+2f*num,Vorpal.class,owner);
                else Buff.affect(ch, Bleeding.class).set(4f + 2f * num, Vorpal.class);
            }
            if(enchantments.containsKey(Corrupting.class) && affected(ch,owner,coop) && num>Random.Int(20)){
                Buff.affect(ch, Doom.class);
            }
            if(unable==6 && num>Random.Int(20) && affected(ch,owner,coop) ){
                Buff.affect(ch, Doom.class);
            }

            if(enchantments.containsKey(Elastic.class) && affected(ch,owner,coop)&&(!coop||ch.pos!=cell)){
                int dis =2;
                if(ch.properties().contains(Char.Property.BOSS)){
                    dis = 1;
                }
                Ballistica trajectory = new Ballistica(cell, ch.pos, Ballistica.STOP_TARGET);
                //trim it to just be the part that goes past them
                trajectory = new Ballistica(trajectory.collisionPos, trajectory.path.get(trajectory.path.size()-1), Ballistica.PROJECTILE);
                //knock them back along that ballistica
                if(coop)WandOfBlastWave.throwCharForEnchantment(owner,ch,trajectory,dis,false,this);
                else WandOfBlastWave.throwChar(ch,trajectory,dis,false,true,this);
            }
            if(unable==7 && affected(ch,owner,coop)&&(!coop||ch.pos!=cell)){
                int dis =2;
                if(ch.properties().contains(Char.Property.BOSS)){
                    dis = 1;
                }
                Ballistica trajectory = new Ballistica(cell, ch.pos, Ballistica.STOP_TARGET);
                //trim it to just be the part that goes past them
                trajectory = new Ballistica(trajectory.collisionPos, trajectory.path.get(trajectory.path.size()-1), Ballistica.PROJECTILE);
                //knock them back along that ballistica
                if(coop)WandOfBlastWave.throwCharForEnchantment(owner,ch,trajectory,dis,false,this);
                else WandOfBlastWave.throwChar(ch,trajectory,dis,false,true,this);
            }
            if(enchantments.containsKey(Lucky.class) && affected(ch,owner,coop) && num>Random.Int(10)){
                Buff.affect(ch, Lucky.LuckProc.class).ringLevel = num;
            }
            if(unable==9 && affected(ch,owner,coop) && num>Random.Int(10)){
                Buff.affect(ch, Lucky.LuckProc.class).ringLevel = num;
            }
            if(enchantments.containsKey(Projecting.class) && affected(ch,owner,coop)){
                Buff.append(owner, TalismanOfForesight.CharAwareness.class, 10).charID = ch.id();
            }
            if(unable==10 && affected(ch,owner,coop)){
                Buff.append(owner, TalismanOfForesight.CharAwareness.class, 10).charID = ch.id();
            }
            if(enchantments.containsKey(Vampiric.class) && affected(ch,owner,coop) && num>Random.Int(10)){
                owner.heal(6);
            }
            if(unable==11 && affected(ch,owner,coop) && num>Random.Int(10)){
                owner.heal(6);
            }
            if(enchantments.containsKey(Sweeping.class) && affected(ch,owner,coop)){
                ch.damage(num+5,owner, DamageTag.PHYSICAL);
            }
            if(unable==12 && affected(ch,owner,coop)){
                ch.damage(num+5,owner, DamageTag.PHYSICAL);
            }
            if(enchantments.containsKey(CorrosionEnchanted.class) && affected(ch,owner,coop)){
                if(coop)Buff.affect(ch,Corrosion.class).set(num*2f,num,null,owner.id(),false,owner.id());
                else Buff.affect(ch,Corrosion.class).set(num*2f,num,null);
            }
            if(unable==13 && affected(ch,owner,coop)){
                if(coop)Buff.affect(ch,Corrosion.class).set(num*2f,num,null,owner.id(),false,owner.id());
                else Buff.affect(ch,Corrosion.class).set(num*2f,num,null);
            }
            if(enchantments.containsKey(Grim.class) && affected(ch,owner,coop)){
                Buff.affect(ch, Grim.GrimTracker.class).maxChance = (0.5f+0.1f*num);
            }
            if(unable==8 && affected(ch,owner,coop)){
                Buff.affect(ch, Grim.GrimTracker.class).maxChance = (0.5f+0.1f*num);
            }
            int damage = Dungeon.scalingDepth() / 2 * num;
            if(owner.pointsInTalent(Talent.RUNE_BLAST)>1 && changedWand){
                damage += 10;
            }
            if (crystal && enemyAffected(ch,owner,coop)) {
                damage = Math.round(damage * 1.33f);
            }
            if(coop)ch.damageFromHeroCast(owner,damage,HolyWeapon.INSTANCE,DamageTag.MAGICAL);
            else ch.damage(damage,HolyWeapon.INSTANCE,DamageTag.MAGICAL);

            if(enchantments.containsKey(Kinetic.class) && !ch.isAlive()){
                s+=6;
            }
            if(unable==5 && !ch.isAlive()){
                s+=6;
            }
        }
        if(sheild>0){
            Buff.affect(owner,Barrier.class).setShield(sheild);
        }
        if(s>0){
            Buff.affect(owner,Kinetic.ConservedDamage.class).setBonus(s);
        }
        if(owner.pointsInTalent(Talent.RUNE_BLAST)>0){
            int wands = owner.belongings.charge( 0.25f*num );
            if (wands>0&&owner.sprite!=null) {
                owner.sprite.centerEmitter().burst(EnergyParticle.FACTORY, 10);
            }
        }
        if(owner.hasTalent(Talent.RUNE_SURGE)){
            Buff.affect(owner, RuneSurge.class, 5+5*owner.pointsInTalent(Talent.RUNE_SURGE));
        }
        if(owner.pointsInTalent(Talent.RUNE_BLAST)>1){
            times--;
            if(times<=0){
                detach();
            }
            lastWand = wand;
            if(coop)lastCoopWand=currentWand;
        }else{
            detach();
        }

    }

    private void applyEldritch(ArrayList<Char> directTargets,int markCount,Hero owner,boolean coop) {
        Set<Char> directSet = Collections.newSetFromMap(new IdentityHashMap<Char, Boolean>());
        directSet.addAll(directTargets);

        IdentityHashMap<Char, boolean[]> vision = new IdentityHashMap<>();
        ArrayList<Char> stunnedTargets = new ArrayList<>();
        for (Char target : directTargets) {
            if (!target.isAlive() || target.isImmune(Vertigo.class)) continue;
            stunnedTargets.add(target);
            fieldOfView(target, vision);
        }

        Set<Char> witnesses = Collections.newSetFromMap(new IdentityHashMap<Char, Boolean>());
        for (Char witness : Actor.chars()) {
            if (witness == owner || witness.alignment != Char.Alignment.ENEMY
                    || directSet.contains(witness) || !witness.isAlive()
                    || witness.isImmune(Terror.class)) {
                continue;
            }
            boolean[] witnessVision = fieldOfView(witness, vision);
            if (witnessVision == null) continue;

            for (Char source : stunnedTargets) {
                if (!source.isAlive() || source.invisible > 0
                        || !canSee(witnessVision, source.pos)) {
                    continue;
                }
                boolean[] sourceVision = fieldOfView(source, vision);
                if (canSee(sourceVision, witness.pos)) {
                    witnesses.add(witness);
                    break;
                }
            }
        }

        for (Char target : stunnedTargets) {
            if (target.isAlive()) Buff.affect(target, Vertigo.class, 2f + markCount);
        }
        for (Char witness : witnesses) {
            if (!witness.isAlive()) continue;
            Terror terror = Buff.affect(witness, Terror.class, markCount);
            if (terror != null && terror.target == witness) {
                terror.object = owner.id();
            }
        }
    }

    private boolean[] fieldOfView(Char character, IdentityHashMap<Char, boolean[]> cache) {
        if (cache.containsKey(character)) return cache.get(character);
        if (character.pos < 0 || character.pos >= Dungeon.level.length()) {
            cache.put(character, null);
            return null;
        }
        boolean[] visible = new boolean[Dungeon.level.length()];
        Dungeon.level.updateFieldOfView(character, visible);
        cache.put(character, visible);
        return visible;
    }

    private boolean canSee(boolean[] fieldOfView, int cell) {
        return fieldOfView != null && cell >= 0 && cell < fieldOfView.length && fieldOfView[cell];
    }

    @Override
    public void fx(boolean on) {
        if (on) {
            target.sprite.add(CharSprite.State.RUNEMARK);
        } else if(target.buffs(RuneMark.class).isEmpty()){
            target.sprite.remove(CharSprite.State.RUNEMARK);
        }
    }

    public static class RuneSurge extends FlavourBuff {
        public static final float DURATION	= 5f;
        @Override public String desc(){return Messages.get(this,"desc",dispTurns(visualcooldown()));}
        @Override
        public int icon() {
            return BuffIndicator.UPGRADE;
        }
        @Override
        public void tintIcon(Image icon) {
            icon.hardlight(0.537f, 0.0f, 1.0f);
        }
        @Override
        public float iconFadePercent() {
            return Math.max(0, (DURATION - visualcooldown()) / DURATION);
        }
    }



}
