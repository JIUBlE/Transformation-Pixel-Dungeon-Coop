package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;
import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.level;
import static com.shatteredpixel.shatteredpixeldungeon.actors.Char.Property.BOSS;
import static com.shatteredpixel.shatteredpixeldungeon.actors.Char.Property.BOSS_MINION;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Berserk;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Resurrection;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.ScrollOfSublimation;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.SkeletonKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.WornKey;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob;
import com.shatteredpixel.shatteredpixeldungeon.items.remains.SealShard;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GooSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RipperSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.WarriorBossSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.GameMath;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class WarriorBoss extends Mob {
    {
        HP = HT = Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? 120 : 80;
        EXP = 10;
        defenseSkill = 8;
        spriteClass = WarriorBossSprite.class;
        properties.add(Property.BOSS);
        properties.add(Property.DEMONIC);
        SLEEPING     = new Sleeping();
        state = SLEEPING;
    }
    public int healInc = 6;
    private float leapCooldown = 5;
    private int leapPos = -1;
    private int lastEnemyPos = -1;
    private boolean coopFoodRetargeted;
    private TargetedCell leapTargetMarker;
    private static com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty coopParty(){
        return com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
    }
    /** Union of native impact and possible adjacent landing splashes. Occupancy
     * can change between the warning and the committed leap. */
    public int[] coopWarningCells(){
        if(lastEnemyPos<0||!isAlive())return new int[0];
        int impact=new Ballistica(pos,lastEnemyPos,Ballistica.STOP_TARGET|Ballistica.STOP_SOLID).collisionPos;
        java.util.Set<Integer> cells=new java.util.TreeSet<>();
        for(int landingOffset:PathFinder.NEIGHBOURS9){
            int landing=impact+landingOffset;
            if(!level.insideMap(landing)||level.distance(impact,landing)>1||level.solid[landing]||level.pit[landing])continue;
            for(int offset:PathFinder.NEIGHBOURS9){
                int c=landing+offset;
                if(level.insideMap(c)&&level.distance(landing,c)<=1&&!level.solid[c])cells.add(c);
            }
        }
        return cells.stream().mapToInt(Integer::intValue).toArray();
    }

    private static final String LAST_ENEMY_POS = "last_enemy_pos";
    private static final String LEAP_POS = "leap_pos";
    private static final String LEAP_CD = "leap_cd";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(LAST_ENEMY_POS, lastEnemyPos);
        bundle.put(LEAP_POS, leapPos);
        bundle.put(LEAP_CD, leapCooldown);
        bundle.put("coop_food_retargeted",coopFoodRetargeted);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        lastEnemyPos = bundle.getInt(LAST_ENEMY_POS);
        leapPos = bundle.getInt(LEAP_POS);
        leapCooldown = bundle.getFloat(LEAP_CD);
        coopFoodRetargeted=bundle.getBoolean("coop_food_retargeted");
    }

    @Override
    public int drRoll() {
        return super.drRoll() + Random.NormalIntRange(0, 2);
    }

    @Override
    public int attackSkill( Char target ) {
        int attack = 15;
        return attack;
    }

    @Override
    public int damageRoll() {
        int min = 1;
        int max = 10;
        int mult = 1;
        if(!buffs(Berserk.class).isEmpty()){
            mult *= buff(Berserk.class).damageFactor(1f);
        }
        return Random.NormalIntRange( min, max )* mult;
    }

    @Override
    public void damage(int dmg, Object src, DamageTag... damageTags) {
        if (dmg > 0 ){
            Berserk berserk = Buff.affect(this, Berserk.class);
            berserk.damage(dmg);
        }


        boolean bleeding = (HP*5 <= HT);
        if ((HP*5 <= HT) && !bleeding){
            BossHealthBar.bleed(true);
        }
        LockedFloor lock = hero.buff(LockedFloor.class);
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty party = com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active();
        if ((party != null || lock != null) && src != null && !isImmune(src.getClass()) && !isInvulnerable(src.getClass())) {
            float lockTime = Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? dmg : dmg*1.8f;
            if (party != null) party.extendBossLock(lockTime);
            else if (lock != null) lock.addTime(lockTime);
        }
        super.damage(dmg, src, damageTags);
        if (!BossHealthBar.isAssigned() && this.isAlive()){
            BossHealthBar.assignBoss( this );
            level.seal();
        }

    }



    @Override
    public int attackProc( Char enemy, int damage , DamageTag... damageTags) {
        damage = super.attackProc(enemy, damage, damageTags);
        Combo combo = Buff.affect(this, Combo.class);
        combo.hit(enemy);
        return damage;
    }
    @Override
    public int defenseSkill( Char enemy ) {
        if (!buffs(ParryTracker.class).isEmpty()){
            buff(ParryTracker.class).detach();
            yell(Messages.get(this,"def"));
            return INFINITE_EVASION;
        }
        return super.defenseSkill(enemy );
    }

    @Override
    public boolean act() {
        if(paralysed>0) return super.act();

        Heap h = level.heaps.get(pos);
        if(h != null  && h.type!= Heap.Type.CHEST && h.type!= Heap.Type.SKELETON){
            for (Item item : h.items) {
                if(item instanceof Food){
                    h.items.remove(item);
                    if (sprite != null) sprite.operate( pos );
                    if (sprite != null) SpellSprite.show( this, SpellSprite.FOOD );
                    Sample.INSTANCE.play( Assets.Sounds.EAT );
                    int hh = 0;
                    hh = Math.min(HT-HP,healInc);
                    if (level.heroFOV[pos] ){
                        heal(hh);
                    }else{
                        heal(hh,false);
                    }
                    yell(Messages.get(this,"eat"));
                    if (h.isEmpty()) {
                        h.destroy();
                    } else if (h.sprite != null) {
                        h.sprite.view(h).place( h.pos );
                    }
                    if(Dungeon.isChallenged(Challenges.STRONGER_BOSSES) && Dungeon.isChallenged(Challenges.EXTREME_ENVIRONMENT)){
                        Buff.affect(this, Invulnerability.class,1);
                        spend(TICK);
                    }else{
                        spend(3*TICK);
                    }
                    return true;
                }
            }
        }
        Combo b = buff(Combo.class);
        int combo = 3;
        int shield = HT/8;
        if(Dungeon.isChallenged(Challenges.STRONGER_BOSSES)){
            combo -= 1;
            if(Dungeon.isChallenged(Challenges.EXTREME_ENVIRONMENT)){
                shield += 5;
            }
        }
        if(b != null && b.count>combo){
            b.detach();
            Buff.affect(this, ParryTracker.class,3);
            Buff.affect(this, Barrier.class).incShield(shield);
        }
        if (enemy != null){
            leapCooldown = advanceSpecialCounter(leapCooldown, paralysed, state == SLEEPING);
        }
        if(leapCooldown > 8 && enemy !=null && lastEnemyPos ==-1 && (HP<20 || level.distance(pos,enemy.pos)>1) && state!= SLEEPING){
            lastEnemyPos = currentLeapTarget(enemy);
            coopFoodRetargeted=false;
            yell(Messages.get(this,"wantjump"));
            markLeapTarget(lastEnemyPos);
            spend(coopParty()!=null?2*TICK:TICK);
            return true;
        }
        if(leapCooldown > 9 && lastEnemyPos !=-1 && enemy!=null && state!= SLEEPING){
            if(coopParty()!=null){
                // Never follow a moving hero after displaying the warning. The
                // native food lure still works once, but gets its own full
                // two native ticks. The co-op warning includes a radius-two
                // potential splash, so an ordinary hero needs two steps.
                // Keep damage, status/speed scaling, and solo timing native.
                int food=visibleLeapFood();
                if(!coopFoodRetargeted&&food>=0&&food!=lastEnemyPos){
                    coopFoodRetargeted=true;
                    lastEnemyPos=food;
                    yell(Messages.get(this,"wantfood"));
                    markLeapTarget(lastEnemyPos);
                    spend(2*TICK);
                    return true;
                }
                yell(Messages.get(this,"leap"));
                leap(lastEnemyPos);
                lastEnemyPos=leapPos=-1;
                leapCooldown=0;
                coopFoodRetargeted=false;
                return true;
            }
            //检查视野里是否有食物
            int currentTargetPos = currentLeapTarget(enemy);
            lastEnemyPos = currentTargetPos;
            boolean food = false;
            if(fieldOfView!=null && fieldOfView.length>0){
                for(int cell=0;cell<fieldOfView.length;cell++){
                    if(fieldOfView[cell]){
                        h = level.heaps.get(cell);
                        if(h != null && h.type!= Heap.Type.CHEST && h.type!= Heap.Type.SKELETON){
                            for (Item item : h.items) {
                                if(item instanceof Food){
                                    //改变跳跃目标
                                    leapPos = cell;
                                    food = true;
                                    break;
                                }
                            }
                        }
                    }
                    if(food){
                        break;
                    }
                }
            }

            if(food){
                yell(Messages.get(this,"wantfood"));
                markLeapTarget(leapPos);
            }else{
                markLeapTarget(currentTargetPos);
                leapPos = currentTargetPos;
                yell(Messages.get(this,"leap"));
            }
            boolean leapStarted = leap(leapPos);
            leapPos = -1;
            lastEnemyPos =-1;
            leapCooldown = 0;
            return coopParty()!=null || !leapStarted;
        }else if(leapCooldown > 9 && lastEnemyPos !=-1){
            clearLeapTargetMarker();
            leapPos = -1;
            lastEnemyPos =-1;
        }
        return super.act();
    }

    private int visibleLeapFood(){
        if(fieldOfView==null)return -1;
        for(int cell=0;cell<fieldOfView.length;cell++)if(fieldOfView[cell]){
            Heap heap=level.heaps.get(cell);
            if(heap!=null&&heap.type!=Heap.Type.CHEST&&heap.type!=Heap.Type.SKELETON){
                for(Item item:heap.items)if(item instanceof Food)return cell;
            }
        }
        return -1;
    }

    static int currentLeapTarget(Char enemy) {
        return enemy.pos;
    }

    static boolean canAdvanceSpecialCounter(int paralysed, boolean sleeping) {
        return paralysed <= 0 && !sleeping;
    }

    static float advanceSpecialCounter(float current, int paralysed, boolean sleeping) {
        return canAdvanceSpecialCounter(paralysed, sleeping) ? current + 1 : current;
    }

    private void markLeapTarget(int cell) {
        clearLeapTargetMarker();
        if (sprite != null && sprite.parent != null && cell >= 0) {
            leapTargetMarker = new TargetedCell(cell, 0xFF0000).ownedBy(this);
            sprite.parent.add(leapTargetMarker);
        }
    }

    private void clearLeapTargetMarker() {
        TargetedCell.clear(this);
        if (leapTargetMarker != null) {
            leapTargetMarker.killAndErase();
            leapTargetMarker = null;
        }
    }

    @Override
    public void die( Object cause ) {


        boolean coop = com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active() != null;
        if (coop && Actor.findById(id()) != this) return;
        super.die( cause );
        if (coop && Actor.findById(id()) == this) return;
        if(!Statistics.subLimation[0]){
            level.dropAndAnimate( new ScrollOfSublimation().type("WARRIOR"), pos );
            Statistics.subLimation[0] = true;
        }
        level.unseal();


        GameScene.bossSlain();
        if (!level.dropContentRewards(WarriorBoss.class, pos)) {
            level.dropAndAnimate( new WornKey( Dungeon.depth ), pos );
            level.dropAndAnimate( new SealShard(), pos , pos);
            int blobs = Random.chances(new float[]{0, 6, 3, 1});
            for (int i = 0; i < blobs; i++){
                int ofs;
                do {
                    ofs = PathFinder.NEIGHBOURS8[Random.Int(8)];
                } while (!level.passable[pos + ofs]);
                level.dropAndAnimate( new Food(), pos + ofs , pos);
            }
        }

        Badges.validateHeroBossSlain(Badges.BossIdentity.WARRIOR_HERO);
        /*
        if (Statistics.qualifiedForBossChallengeBadge){
            Badges.validateBossChallengeCompleted();
        }

         */
        Statistics.bossScores[0] += 1000;

        yell( Messages.get(this, "defeated") );

    }
    @Override
    public void notice() {
        super.notice();
        if (!BossHealthBar.isAssigned()) {
            BossHealthBar.assignBoss(this);
            yell(Messages.get(this, "wake"));
            level.seal();
            for (Char ch : Actor.chars()){
                if (ch instanceof DriedRose.GhostHero){
                    ((DriedRose.GhostHero) ch).sayBoss();
                }
            }
        }
    }

    public boolean leap(Integer target ) {
        if (target != null) {

            if (this.rooted){
                clearLeapTargetMarker();
                return false;
            }

            Ballistica route = new Ballistica(this.pos, target, Ballistica.STOP_TARGET | Ballistica.STOP_SOLID);
            final int impactPos = route.collisionPos;
            final Char leapVictim = Actor.findChar(impactPos);
            final int dest = leapVictim == null ? impactPos : findLeapLanding(impactPos);

            if (dest == -1) {
                clearLeapTargetMarker();
                return false;
            }

            if(coopParty()!=null){
                if(!level.insideMap(dest)||level.pit[dest]||level.solid[dest]||Actor.findChar(dest)!=null){
                    clearLeapTargetMarker();return false;
                }
                move(dest,false);
                if(pos!=dest){clearLeapTargetMarker();return false;}
                resolveLeapImpact(dest);
                onLeapImpactComplete(dest);
                return true;
            }
            sprite.jump(pos, impactPos, new Callback() {
                @Override
                public void call() {

                    if (dest != impactPos) {
                        // A lethal impact parks the actor thread before it can start this visual.
                        new Pushing(WarriorBoss.this, impactPos, dest).startImmediately();
                    }
                    WarriorBoss.this.move(dest, false );
                    WarriorBoss.this.sprite.interruptMotion();
                    if (dest == impactPos) {
                        WarriorBoss.this.sprite.place(WarriorBoss.this.pos);
                    }
                    Dungeon.observe();
                    GameScene.updateFog();

                    if (Dungeon.hero != null) {
                        Dungeon.hero.interrupt();
                    }
                    WarriorBoss.this.resolveLeapImpact(dest);
                    WarriorBoss.this.onLeapImpactComplete(dest);

                }
            });

            return true;
        }

        return false;
    }

    private void resolveLeapImpact(int landingPos) {
        ArrayList<LeapImpactTarget> targets = new ArrayList<>();
        for (int offset : PathFinder.NEIGHBOURS8) {
            int cell = landingPos + offset;
            Char target = Actor.findChar(cell);
            if (target != null && target != this && (coopParty()==null||!coopParty().incapacitated(target))) {
                targets.add(new LeapImpactTarget(target, cell, offset));
            }
        }

        // Apply the whole impact before moving anyone, so knockback cannot evade damage.
        for (LeapImpactTarget target : targets) {
            Char mob = target.mob;
            int damage = 5 + damageRoll() * 2 - mob.drRoll();
            mob.damage(damage, this, DamageTag.PHYSICAL);
            if (coopParty()==null && mob == hero && !mob.isAlive()) {
                Dungeon.fail(this);
                GLog.n(Messages.get(this, "kill"));
            }
            if (mob == hero || (coopParty()!=null && coopParty().contains(mob))) {
                Statistics.bossScores[0] -= 100;
            }
        }

        for (LeapImpactTarget target : targets) {
            Char mob = target.mob;
            if (mob.isAlive() && mob.pos == target.originalPos && (coopParty()==null||!coopParty().incapacitated(mob))) {
                Ballistica trajectory = new Ballistica(mob.pos, mob.pos + target.offset,
                        Ballistica.MAGIC_BOLT);
                leapThrowChar(mob, trajectory, 5, true, true);
            }
        }
    }

    private static class LeapImpactTarget {
        final Char mob;
        final int originalPos;
        final int offset;

        LeapImpactTarget(Char mob, int originalPos, int offset) {
            this.mob = mob;
            this.originalPos = originalPos;
            this.offset = offset;
        }
    }

    private int findLeapLanding(int impactPos) {
        int landing = findLeapLanding(impactPos, true);
        return landing != -1 ? landing : findLeapLanding(impactPos, false);
    }

    private int findLeapLanding(int impactPos, boolean requirePassable) {
        int landing = -1;
        for (int offset : PathFinder.NEIGHBOURS8) {
            int cell = impactPos + offset;
            if (!level.insideMap(cell) || Actor.findChar(cell) != null || (coopParty()!=null&&level.pit[cell])) {
                continue;
            }
            if (requirePassable ? !level.passable[cell] : level.solid[cell]) {
                continue;
            }
            if (landing == -1 || level.trueDistance(pos, cell) < level.trueDistance(pos, landing)) {
                landing = cell;
            }
        }
        return landing;
    }

    private void leapThrowChar(Char ch, Ballistica trajectory, int power, boolean closeDoors, boolean collideDmg) {
        //if(ch==hero) hero.busy();

        if (ch.properties().contains(Char.Property.BOSS)) {
            power = (power + 1) / 2;
        }

        int dist = Math.min(trajectory.dist, power);
        boolean collided = dist == trajectory.dist;

        if (dist <= 0
                || ch.rooted
                || ch.properties().contains(Char.Property.IMMOVABLE)) {
            return;
        }

        if (Char.hasProp(ch, Char.Property.LARGE)) {
            for (int i = 1; i <= dist; i++) {
                if (!Dungeon.level.openSpace[trajectory.path.get(i)]) {
                    dist = i - 1;
                    collided = true;
                    break;
                }
            }
        }

        if(coopParty()!=null){
            // Do not pass through a second actor or land in a chasm in the authority room.
            for(int i=1;i<=dist;i++){
                int c=trajectory.path.get(i);
                if(!level.insideMap(c)||level.pit[c]||level.solid[c]||Actor.findChar(c)!=null){
                    dist=i-1;collided=true;break;
                }
            }
        }else if (Actor.findChar(trajectory.path.get(dist)) != null) {
            dist--;
            collided = true;
        }

        if (dist < 0) {
            return;
        }

        int newPos = trajectory.path.get(dist);
        if (newPos == ch.pos) {
            return;
        }

        int oldPos = ch.pos;
        int finalDist = dist;
        boolean finalCollided = collided && collideDmg;

        ch.move(newPos, false);
        if (ch.sprite != null) {
            ch.sprite.interruptMotion();
            ch.sprite.place(ch.pos);
        }

        if (finalCollided && ch.isActive()) {
            ch.damage(Random.NormalIntRange(finalDist, 2 * finalDist), new WandOfBlastWave.Knockback(), DamageTag.PHYSICAL, DamageTag.NO_ARMOR);
			if (ch.isActive()) {
				Paralysis.prolong(ch, Paralysis.class, 1 + finalDist / 2f);
				showParalysisState(ch);
			} else if (ch == Dungeon.hero) {
				GLog.n(Messages.get(WandOfBlastWave.class, "knockback_ondeath"));
				Dungeon.fail(this);
			}
        }

        if (closeDoors && coopParty()==null) {
            Dungeon.level.occupyCell(ch);
        }

		if (ch == Dungeon.hero) {
			Dungeon.observe();
			GameScene.updateFog();


		} else if (Dungeon.level.heroFOV[oldPos] != Dungeon.level.heroFOV[newPos]) {
			Dungeon.observe();
        }

    }

    private void showParalysisState(Char ch) {
        if (ch.sprite != null) {
            ch.sprite.add(CharSprite.State.PARALYSED);
            if (Dungeon.level.heroFOV[ch.pos]) {
                //ch.sprite.showStatus(CharSprite.WARNING, Messages.titleCase(Messages.get(Paralysis.class, "name")));
            }
        }
    }

    private void onLeapImpactComplete(int dest) {

        clearLeapTargetMarker();
        if(coopParty()!=null){
            Buff.affect(this,Paralysis.class,3);
            Invisibility.dispel(this);
            coopParty().refreshVision();
            return;
        }
        sprite.idle();
        Buff.affect(this, Paralysis.class,3);
        //Dungeon.level.occupyCell(this);

        showParalysisState(this);
        WandOfBlastWave.BlastWave.blast(dest);
        PixelScene.shake(2, 0.5f);
        Invisibility.dispel();
        Dungeon.observe();
        GameScene.updateFog();
        next();
    }





    public static class ParryTracker extends FlavourBuff {
        { actPriority = HERO_PRIO+1;}

        public boolean parried;

        @Override
        public void detach() {
            if (!parried && target.buff(Combo.class) != null) target.buff(Combo.class).detach();
            super.detach();
        }
    }


    public static class Berserk extends Buff {
        {
            type = buffType.POSITIVE;
            announced = true;
        }
        public float power = 0;

        public float damageFactor(float dmg){
            return dmg * Math.min(2f, 1f + power);
        }

        @Override
        public int icon() {
            return BuffIndicator.BERSERK;
        }

        @Override
        public void tintIcon(Image icon) {
            icon.hardlight(1f, 0f, 0f);
        }

        public void damage(int damage){
            float maxPower = 1f;
            power = Math.min(maxPower, power + (damage/(float)target.HT)*2f );
        }

        @Override
        public String desc() {
            float dispDamage = ((int)damageFactor(10000) / 100f) - 100f;
            return Messages.get(this, "angered_desc", Math.floor(power * 100f), dispDamage);

        }
        @Override
        public boolean act() {
            float powerLast = Math.max(0.02f,power/10);
            if(Dungeon.isChallenged(Challenges.STRONGER_BOSSES)){
                if(Dungeon.isChallenged(Challenges.HARSH_ENVIRONMENT)){
                    powerLast /= 2f;
                }else{
                    powerLast *= 0.75f;
                }
            }
            power -= powerLast;
            if (power <= 0) {
                detach();
            }
            spend(TICK);
            return true;
        }

        private static final String POWER = "power";

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put(POWER, power);
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            power = bundle.getFloat(POWER);
        }
    }

    public static class Combo extends Buff {
        {
            type = buffType.POSITIVE;
            announced = true;
        }
        public int count = 0;
        private float comboTime = 0f;
        private float initialComboTime = 5f;

        @Override
        public int icon() {
            return BuffIndicator.COMBO;
        }

        @Override
        public float iconFadePercent() {
            return Math.max(0, (initialComboTime - comboTime)/ initialComboTime);
        }
        public void hit( Char enemy ) {
            count++;
            comboTime = 5f;
            initialComboTime = comboTime;

        }
        @Override
        public boolean act() {
            comboTime-=TICK;
            spend(TICK);
            if (comboTime <= 0) {
                detach();
            }
            return true;
        }
        @Override
        public String desc() {
            return Messages.get(this, "desc", count, dispTurns(comboTime));
        }

        private static final String COMBO = "combo";

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put(COMBO, count);
            bundle.put("combo_time",comboTime);
            bundle.put("initial_combo_time",initialComboTime);
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            count = bundle.getInt(COMBO);
            comboTime=bundle.contains("combo_time")?bundle.getFloat("combo_time"):(count>0?5f:0f);
            initialComboTime=bundle.contains("initial_combo_time")?bundle.getFloat("initial_combo_time"):5f;
        }
    }








}
