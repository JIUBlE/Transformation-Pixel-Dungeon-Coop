package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;
import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.level;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity;
import com.shatteredpixel.shatteredpixeldungeon.items.journal.RegionLorePage;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.journal.Journal;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GreatShoperSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.GameMath;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;


public class GreatShoper extends Mob implements MagicalRangedAttack {

    public static int rewardDropCell(com.shatteredpixel.shatteredpixeldungeon.levels.Level level, int origin) {
        if (level == null || origin < 0 || origin >= level.length()) return origin;
        if (validRewardCell(level, origin)) return origin;
        for (int radius = 1; radius < level.length(); radius++) {
            int row = origin / level.width();
            int col = origin % level.width();
            for (int y = Math.max(0, row - radius); y <= Math.min(level.height() - 1, row + radius); y++) {
                for (int x = Math.max(0, col - radius); x <= Math.min(level.width() - 1, col + radius); x++) {
                    if (Math.max(Math.abs(x - col), Math.abs(y - row)) != radius) continue;
                    int cell = x + y * level.width();
                    if (validRewardCell(level, cell)) return cell;
                }
            }
        }
        return origin;
    }

	private static boolean validRewardCell(com.shatteredpixel.shatteredpixeldungeon.levels.Level level, int cell) {
		return level.insideMap(cell) && level.passable[cell] && !level.pit[cell]
				&& (level.transitions == null || level.getTransition(cell) == null);
	}

    {
        spriteClass = GreatShoperSprite.class;

        HP = HT = 1500;
        EXP = 50;

        //so that allies can attack it. States are never actually used.
        state = HUNTING;
        defenseSkill = 25;

        viewDistance = 12;

        properties.add(Property.BOSS);
        properties.add(Property.GOLD);
    }

    @Override
    public GreatShoperSprite sprite() {
        return new GreatShoperSprite() {
            @Override
            public void link(Char ch) {
                super.link(ch);
                DelayedRockFall.restoreWarnings(ch);
            }
        };
    }

    private int phase = 1;

    private float summonCooldown = 10;
    private int coopSubjectA,coopSubjectB;
    /** Diagnostic and client-independent native phase state. */
    public int coopPhase(){return phase;}
    public static final int FALLING_GOLD_WARNING_MASK=1<<10;

    private static boolean coop(){return CoopParty.active()!=null;}
    private boolean legalTarget(Char ch){
        CoopParty p=CoopParty.active();
        return ch!=null&&ch.isAlive()&&Actor.findById(ch.id())==ch&&!p.incapacitated(ch)
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(ch)
                &&Actor.isHostile(this,ch);
    }
    private Char coopTarget(){
        if(legalTarget(enemy))return enemy;
        Hero chosen=null;int best=Integer.MAX_VALUE;
        for(Hero member:CoopParty.active().heroes())if(legalTarget(member)){
            int d=level.distance(pos,member.pos);
            if(d<best){best=d;chosen=member;}
        }
        return chosen;
    }
    private int freeArenaCell(int preferred,Char moving,int first,int second){
        CityBossLevel city=(CityBossLevel)level;
        int best=-1;float distance=Float.POSITIVE_INFINITY;
        for(int c=0;c<city.length();c++)if(c!=first&&c!=second&&city.coopArenaCell(c)
                &&city.passable[c]&&!city.pit[c]&&city.traps.get(c)==null
                &&(Actor.findChar(c)==null||Actor.findChar(c)==moving)
                &&(!Char.hasProp(moving,Property.LARGE)||city.openSpace[c])){
            float d=city.trueDistance(preferred,c);
            if(d<distance){best=c;distance=d;}
        }
        return best;
    }
    private void registerPhaseMob(GoldBoss mob,int at){
        mob.alignment=alignment;mob.updateSpriteState();mob.state=mob.HUNTING;
        ((CityBossLevel)level).coopRegisterSubject(mob,at,0);
    }
    /** Select all native stage destinations before mutating any actor. A
     * blocked native pedestal uses the nearest legal free cell, never a
     * teammate or a physical summon. If space is exhausted the stage retries. */
    private boolean startCoopSubjects(boolean first){
        GoldBoss a=first?new GoldBoss.GoldElemental():new GoldBoss.GoldGolem();
        GoldBoss b=first?new GoldBoss.MonkMaster():new GoldBoss.Thymor();
        int throne=first?freeArenaCell(CityBossLevel.throne,this,-1,-1):pos;
        if(throne<0)return false;
        int c1=freeArenaCell(CityBossLevel.pedestals[first?0:1],a,throne,-1);
        int c2=freeArenaCell(CityBossLevel.pedestals[3],b,throne,c1);
        if(c1<0||c2<0)return false;
        if(first){
            HP=500;phase=2;
            yell(Messages.get(this,"summon"));
            Buff.affect(this,GoldBarrier.class).incShield(10);
            // Native teleport's actual move/occupancy, without solo sprite.
            move(throne,false);
            properties.add(Property.IMMOVABLE);
        }else{phase=3;yell(Messages.get(this,"summon1"));}
        registerPhaseMob(a,c1);registerPhaseMob(b,c2);
        coopSubjectA=a.id();coopSubjectB=b.id();
        CoopParty.active().refreshVision();
        return true;
    }


    private static final String PHASE = "phase";

    private static final String SUMMON_CD = "summon_cd";

    private static final float TIME_TO_ZAP	= 1f;

    private GoldBoss findGold(){
        if(coop()){
            for(int id:new int[]{coopSubjectA,coopSubjectB}){
                Actor actor=Actor.findById(id);
                if(actor instanceof GoldBoss&&((GoldBoss)actor).isAlive())return (GoldBoss)actor;
            }
            return null;
        }
        for ( Char c : Actor.chars() ){
            if (c instanceof GoldBoss){
                return (GoldBoss) c;
            }
        }
        return null;
    }

    @Override
    public int damageRoll() {
        return Random.NormalIntRange( 15, 30 );
    }

    @Override
    public int attackSkill( Char target ) {
        return 75;
    }

    @Override
    public int drRoll() {
        return super.drRoll() + Random.NormalIntRange(5, 15);
    }

    @Override
    public boolean canRangedAttack(Char enemy) {
        return phase == 1 && MagicalRangedAttack.super.canRangedAttack(enemy);
    }

    @Override
    public boolean canMeleeAttack(Char enemy) {
        return phase == 1;
    }

    @Override
    public boolean doRangedAttack(Char enemy) {
        if (sprite != null && (sprite.visible || enemy.sprite!=null&&enemy.sprite.visible)) {
            sprite.zap( enemy.pos );
            level.drop( new Gold().quantity(200), enemy.pos ).sprite.drop();
            return false;
        } else {
            zap();
            level.drop( new Gold().quantity(200), enemy.pos );
            return true;
        }
    }

    @Override
    public boolean isInvulnerable(Class effect) {
        return phase == 2 || super.isInvulnerable(effect) || phase == 3 ;
    }



    @Override protected int limitDamageHealthLoss(int amount,Object source){
        int nativeLoss=super.limitDamageHealthLoss(amount,source);
        return coop()&&phase==1?Math.min(nativeLoss,Math.max(0,HP-499)):nativeLoss;
    }

    @Override
    public void damage(int dmg, Object src, DamageTag... damageTags) {
        /*
        if(phase == 2 || phase ==3){
            yell(Messages.get(this, "no_damage"));
            return ;
        }

         */
        if (isInvulnerable(src.getClass())){
            super.damage(dmg, src, damageTags);
            return;
        }
        dmg=Math.min(150,dmg);
        if(coop()){
            if(!isImmune(src.getClass()))for(Hero member:CoopParty.active().heroes()){
                LockedFloor lock=member.buff(LockedFloor.class);
                if(lock!=null&&!CoopParty.active().incapacitated(member))lock.addTime(dmg*.33f);
            }
        }else{
            LockedFloor lock = Dungeon.hero.buff(LockedFloor.class);
            if (lock != null && !isImmune(src.getClass()) && !isInvulnerable(src.getClass())){
                lock.addTime(dmg*0.33f);
            }
        }
        super.damage(dmg, src, damageTags);
        if(phase == 1 && HP < 500){
            if(coop()){
                HP=500;
                // Failed placement must not skip to phase 3 or expose a
                // vulnerable sub-500 boss. Another valid hit can retry.
                startCoopSubjects(true);
                return;
            }
            HP = 500;
            phase = 2;
            yell(Messages.get(this, "summon"));
            sprite.showStatus(CharSprite.POSITIVE, Messages.get(this, "no_damage"));
            Buff.affect(this,GoldBarrier.class).incShield(10);
            ScrollOfTeleportation.appear(this, CityBossLevel.throne);
            properties.add(Property.IMMOVABLE);
            sprite.idle();
            GoldBoss m1 = new GoldBoss.GoldElemental();
            m1.alignment = alignment;
            m1.updateSpriteState();
            m1.pos = CityBossLevel.pedestals[0];
            m1.state= m1.HUNTING;
            GameScene.add( m1 );
            ScrollOfTeleportation.appear( m1, CityBossLevel.pedestals[0] );
            GoldBoss m2 = new GoldBoss.MonkMaster();
            m2.alignment = alignment;
            m2.updateSpriteState();
            m2.pos = CityBossLevel.pedestals[3];
            m2.state= m2.HUNTING;
            GameScene.add( m2 );
            ScrollOfTeleportation.appear( m2, CityBossLevel.pedestals[3] );

            return ;
        }
    }

    public void Summon(){
        Mob mob = null;
        switch (Random.Int(4)){
            case 0:
                mob = new DwarfKing.DKMonk();
                break;
            case 1:
                mob = new DwarfKing.DKGhoul();
                break;
            case 2:
                mob = new DwarfKing.DKGolem();
                break;
            case 3:
                mob = new DwarfKing.DKWarlock();
                break;
            default:
                mob = new DwarfKing.DKMonk();
                break;
        }
        int pos1 =((CityBossLevel)Dungeon.level).getSummoningPos1();
        if(pos1 == -1){
            return;
        }
        if(coop()){
            if(!level.insideMap(pos1)||level.pit[pos1]||!level.passable[pos1]
                    ||level.traps.get(pos1)!=null
                    ||Char.hasProp(mob,Property.LARGE)&&!level.openSpace[pos1])return;
            Char occupying=Actor.findChar(pos1);
            if(occupying!=null){
                if(occupying instanceof Hero||occupying instanceof GoldBoss
                        ||occupying instanceof GreatShoper||occupying instanceof DirectableAlly
                        ||occupying.alignment==Alignment.NEUTRAL||Char.hasProp(occupying,Property.BOSS))return;
                // Original occupied-pedestal combat death; require actual
                // removal before spawning, including native revive effects.
                occupying.dieFromCombat(this);
                if(Actor.findChar(pos1)!=null)return;
            }
            mob.alignment=alignment;mob.updateSpriteState();mob.state=mob.HUNTING;
            ((CityBossLevel)level).coopRegisterSubject(mob,pos1,0);
            CoopParty.active().refreshVision();return;
        }
        if(Actor.findChar( pos1 ) == null){
            mob.alignment = alignment;
            mob.updateSpriteState();
            mob.pos = pos1;
            mob.state= mob.HUNTING;
            GameScene.add( mob );
		}else if((Actor.findChar( pos1 ) instanceof Hero)
				|| (Actor.findChar( pos1 ) instanceof GoldBoss )
				|| (Actor.findChar( pos1 ) instanceof GreatShoper )
				|| (Actor.findChar( pos1 ) instanceof DirectableAlly)){

        }else{

            Char c =  Actor.findChar( pos1 );
            c.die(this);
            mob.alignment = alignment;
            mob.updateSpriteState();
            mob.pos = pos1;
            mob.state= mob.HUNTING;
            GameScene.add( mob );
        }
        Dungeon.observe();

        return;
    }


    @Override
    protected boolean act() {
        if(phase == 1){
            if(summonCooldown >= 10){
                Summon();
                summonCooldown = 0;
            }else{
                summonCooldown ++;
            }
        }else if(phase == 2){
            if((!coop()||coopSubjectA>0&&coopSubjectB>0)&&findGold() == null){
                if(coop()){
                    startCoopSubjects(false);
                }else{
                phase = 3;
                yell(Messages.get(this, "summon1"));
                GoldBoss m1 = new GoldBoss.GoldGolem();
                m1.alignment = alignment;
                m1.updateSpriteState();
                m1.pos = CityBossLevel.pedestals[1];
                m1.state= m1.HUNTING;
                GameScene.add( m1 );
                ScrollOfTeleportation.appear( m1, CityBossLevel.pedestals[1] );

                GoldBoss m2 = new GoldBoss.Thymor();
                m2.alignment = alignment;
                m2.updateSpriteState();
                m2.pos = CityBossLevel.pedestals[3];
                m2.state= m2.HUNTING;
                GameScene.add( m2 );
                ScrollOfTeleportation.appear( m2, CityBossLevel.pedestals[3] );
                }
            }
        }else if(phase == 3){
            if((!coop()||coopSubjectA>0&&coopSubjectB>0)&&findGold() == null){
                phase = 4;
                coopSubjectA=coopSubjectB=0;
                yell(Messages.get(this, "phase4"));
                properties.remove(Property.IMMOVABLE);
            }
        }
        if (phase == 2 || phase == 3){
            GoldBarrier b = this.buff(GoldBarrier.class);
            if(b == null || b.shielding() < 750){
                for(Heap h: level.heaps.valueList()){
                    for(Item g: h.items){
                        if(g instanceof Gold){
                            if(sprite!=null&&sprite.parent!=null&&h.sprite!=null)
                                sprite.parent.add(new Beam.HealthRay(sprite.destinationCenter(),h.sprite.center()));
                            Buff.affect(this,GoldBarrier.class).incShield(10);
                        }
                    }
                }
            }
        }
        if(phase == 4){
            if(enemy == null){
                enemy = hero;
            }
            dropGold( enemy);
            spend(2 * TICK);
            damage(25,this);
        }

        return super.act();
    }

    protected void zap() {
        spend( TIME_TO_ZAP );

        Invisibility.dispel(this);
        Char enemy = this.enemy;

        if (rangedHit(enemy)) {
            //TODO would be nice for this to work on ghost/statues too
            if ((coop()?CoopParty.active().contains(enemy):enemy==hero) && Random.Int( 2 ) == 0) {
                Sample.INSTANCE.play( Assets.Sounds.GOLD );
            }
            int dmg = Random.NormalIntRange( 15, 30 );
            dmg = Math.round(dmg * AscensionChallenge.statModifier(this));

            //logic for DK taking 1/2 damage from aggression stoned minions
            if ( enemy.buff(StoneOfAggression.Aggression.class) != null
                    && enemy.alignment == alignment
                    && (Char.hasProp(enemy, Property.BOSS) || Char.hasProp(enemy, Property.MINIBOSS))){
                dmg *= 0.5f;
            }
            enemy.damage( dmg, this , DamageTag.MAGICAL);

            if (!coop() && enemy == hero && !enemy.isAlive()) {
                Badges.validateDeathFromEnemyMagic();
                Dungeon.fail( this );
                GLog.n( Messages.get(this, "glod_kill") );
            }
        } else {
            showRangedMiss(enemy);
        }
    }

    public void onZapComplete() {
        zap();
        next();
    }



    public static class GoldBarrier extends Barrier {

        @Override
        public boolean act() {
            incShield();
            return super.act();
        }
        @Override
        public void fx(boolean on) {
            if(target==null||target.sprite==null)return;
            if (on) target.sprite.add(CharSprite.State.SHIELDED);
            else target.sprite.remove(CharSprite.State.SHIELDED);
        }

        @Override
        public int icon() {
            return BuffIndicator.NONE;
        }
    }

    @Override
    public void notice() {
        super.notice();
        if (!BossHealthBar.isAssigned()) {
            BossHealthBar.assignBoss(this);
        }
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        bundle.put( PHASE, phase );
        bundle.put( SUMMON_CD, summonCooldown );
        if(coop()){bundle.put("coop_subject_a",coopSubjectA);bundle.put("coop_subject_b",coopSubjectB);}
        super.storeInBundle(bundle);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        BossHealthBar.assignBoss(this);
        phase = bundle.getInt( PHASE );
        summonCooldown = bundle.getFloat( SUMMON_CD );
        coopSubjectA=bundle.getInt("coop_subject_a");coopSubjectB=bundle.getInt("coop_subject_b");
        if (phase == 2 || phase == 3) properties.add(Property.IMMOVABLE);
        BossHealthBar.assignBoss(this);
        if (phase == 4) BossHealthBar.bleed(true);
    }

    private void pushForCoop(Char target,Ballistica trajectory,int power){
        int distance=Math.min(trajectory.dist,power);
        while(distance>0){
            int cell=trajectory.path.get(distance);
            if(!level.insideMap(cell)||level.pit[cell]||!level.passable[cell]
                    ||level.traps.get(cell)!=null||Actor.findChar(cell)!=null){distance--;continue;}
            break;
        }
        if(distance>0)WandOfBlastWave.placeKnockbackImmediately(target,trajectory,distance,this,null);
        CoopParty.active().refreshVision();
    }

    public void dropGold( Char target ) {

        if(coop()){
            if(!legalTarget(target))return;
            if(target instanceof Hero&&CoopParty.active().contains(target))((Hero)target).interrupt();
        }else Dungeon.hero.interrupt();
        final int rockCenter;

        //knock back 2 tiles if adjacent
        if (Dungeon.level.adjacent(pos, target.pos)){
            int oppositeAdjacent = target.pos + (target.pos - pos);
            Ballistica trajectory = new Ballistica(target.pos, oppositeAdjacent, Ballistica.MAGIC_BOLT);
            if(coop())pushForCoop(target,trajectory,2);
            else WandOfBlastWave.throwChar(target, trajectory, 2, false, false, this);
            if (!coop() && target == Dungeon.hero){
                Dungeon.hero.interrupt();
            }
            rockCenter = coop()?target.pos:trajectory.path.get(Math.min(trajectory.dist, 2));

            //knock back 1 tile if there's 1 tile of space
        } else if (Dungeon.level.distance(pos, target.pos) == 2) {
            int oppositeAdjacent = target.pos + (target.pos - pos);
            Ballistica trajectory = new Ballistica(target.pos, oppositeAdjacent, Ballistica.MAGIC_BOLT);
            if(coop())pushForCoop(target,trajectory,1);
            else WandOfBlastWave.throwChar(target, trajectory, 1, false, false, this);
            if (!coop() && target == Dungeon.hero){
                Dungeon.hero.interrupt();
            }
            rockCenter = coop()?target.pos:trajectory.path.get(Math.min(trajectory.dist, 1));

            //otherwise no knockback
        } else {
            rockCenter = target.pos;
        }

        int safeCell;
        if(coop()){
            ArrayList<Integer> safe=new ArrayList<>();
            for(int d:PathFinder.NEIGHBOURS8){
                int c=rockCenter+d;
                if(level.insideMap(c)&&c!=pos&&level.passable[c]&&!level.pit[c]
                        &&level.traps.get(c)==null&&Actor.findChar(c)==null)safe.add(c);
            }
            safeCell=safe.isEmpty()?rockCenter:Random.element(safe);
        }else do {
            safeCell = rockCenter + PathFinder.NEIGHBOURS8[Random.Int(8)];
        } while (safeCell == pos
                || (Dungeon.level.solid[safeCell] && Random.Int(2) == 0)
                && Random.Int(2) == 0);

        ArrayList<Integer> rockCells = new ArrayList<>();

        int start = rockCenter - Dungeon.level.width() * 3 - 3;
        int pos;
        for (int y = 0; y < 7; y++) {
            pos = start + Dungeon.level.width() * y;
            for (int x = 0; x < 7; x++) {
                if (!Dungeon.level.insideMap(pos)) {
                    pos++;
                    continue;
                }
                //add rock cell to pos, if it is not solid, and isn't the safecell
                if (!Dungeon.level.solid[pos] && pos != safeCell && Random.Int(Dungeon.level.distance(rockCenter, pos)) == 0) {
                    rockCells.add(pos);
                }
                pos++;
            }
        }
        Buff.append(this, FallingGoldBuff.class, 2 * TICK).setRockPositions(rockCells);

    }

    @Override
    public void die(Object cause) {
        if(coop()){
            if(Actor.findById(id())!=this)return;
            if(phase!=4){HP=Math.max(HP,500);return;}
            // Reward and door mutations follow actual native death, not
            // an attempted death which a native intercept could prevent.
            super.die(cause);
            if(Actor.findById(id())==this||level.mobs.contains(this))return;
            Statistics.bossScores[6]+=10000;
            yell(Messages.get(this,"die"));
            level.reunseal();GameScene.bossSlain();Badges.validateBack();
            for(Hero member:CoopParty.active().heroes())Buff.detach(member,GoldCurse.class);
            dropVictoryRewards();
            CoopParty.active().refreshVision();
            CoopParty.active().inputs().invalidateWorldInput();
            return;
        }
        Statistics.bossScores[6] +=10000;
        yell(Messages.get(this, "die"));
        Dungeon.level.reunseal();
        GameScene.bossSlain();
        Badges.validateBack();
        Buff b = hero.buff(GoldCurse.class);
        if(b != null){
            b.detach();
        }
        dropVictoryRewards();
        super.die(cause);
        /*
        GreatImp lastBoss =new  GreatImp();
        lastBoss.pos=pos;
        GameScene.add( lastBoss );

         */
    }

    private void dropVictoryRewards(){
        int dropCell = rewardDropCell(Dungeon.level, pos);
        Journal.loadGlobal();
        if (!Document.BACKS.isPageFound("shopkeeper")) {
            RegionLorePage.Backs page = new RegionLorePage.Backs();
            page.page("shopkeeper");
            Heap heap = Dungeon.level.drop(page, dropCell);
            if (heap.sprite != null) heap.sprite.drop(dropCell);
        }
        Heap gold=level.drop(new Gold().quantity(114514), dropCell);
        if(gold.sprite!=null)gold.sprite.drop(dropCell);
    }

    public static class FallingGoldBuff extends DelayedRockFall {

        @Override
        protected int warningColor() {
            return 0xFFD700;
        }

        @Override
        public void affectChar(Char ch) {
            if (!(ch instanceof GreatShoper)){
                CoopParty p=CoopParty.active();
                if(p!=null&&(!ch.isAlive()||p.incapacitated(ch)))return;
                int damage=Random.Int(20);
                Viscosity.DeferedDamage source=new Viscosity.DeferedDamage();
                if(p!=null)p.combatStats().withActorEffect(target,ch,source,
                        ()->ch.damage(damage,source,DamageTag.PHYSICAL,DamageTag.DEFERRED));
                else ch.damage(damage,source, DamageTag.PHYSICAL, DamageTag.DEFERRED);
                if(p==null||ch.isAlive()&&!p.incapacitated(ch))Buff.prolong(ch, Paralysis.class, 2);
                if (p==null && ch == hero && !ch.isAlive()) {
                    Badges.validateDeathFromEnemyMagic();
                    GLog.n( Messages.get(this, "gold_kill") );
                }
            }
        }
        @Override
        public void affectCell( int cell ){
            Heap heap=level.drop(new Gold().quantity(Random.Int(200)),cell);
            if(heap.sprite!=null)heap.sprite.drop();
        }

    }

    public  static class GoldCurse extends Buff {
        // The cooperative wallet is a single physical resource. Each native
        // curse actor keeps its own one-tick deadline, but all owner instances
        // share the result of the most recent real world-time payment window.
        // Copying the settlement (not the actor clock) into each persistent
        // curse also leaves it with the survivor if the first payer is downed.
        private static final String TEAM_WINDOW = "coop_gold_window", TEAM_PAID = "coop_gold_paid";
        private float teamWindow = -1f;
        private boolean teamPaid;

        {
            revivePersists = true;
        }

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            if (Float.isFinite(teamWindow) && teamWindow >= 0f) {
                bundle.put(TEAM_WINDOW, teamWindow);
                bundle.put(TEAM_PAID, teamPaid);
            }
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            teamWindow = bundle.contains(TEAM_WINDOW) ? bundle.getFloat(TEAM_WINDOW) : -1f;
            teamPaid = bundle.contains(TEAM_PAID) && bundle.getBoolean(TEAM_PAID);
            if (!Float.isFinite(teamWindow) || teamWindow < 0f) {
                teamWindow = -1f;
                teamPaid = false;
            }
        }

        private void settleForCoop(CoopParty party) {
            if (!target.isAlive() || party.incapacitated(target)) return;
            float now = Actor.absoluteTime();
            float previous = -1f;
            boolean paid = false;
            ArrayList<GoldCurse> curses = new ArrayList<>();
            for (Hero member : party.heroes()) {
                for (GoldCurse curse : member.buffs(GoldCurse.class)) {
                    curses.add(curse);
                    if (curse.teamWindow >= 0f && curse.teamWindow <= now && curse.teamWindow > previous) {
                        previous = curse.teamWindow;
                        paid = curse.teamPaid;
                    }
                }
            }
            // No payment is triggered by the number of hero/network actions.
            // A staggered native buff tick reuses the last settlement until a
            // full world tick has actually elapsed; there is no catch-up debit.
            if (previous < 0f || now - previous >= TICK) {
                previous = now;
                paid = Dungeon.gold > 100;
                if (paid) Dungeon.gold -= 10;
            }
            for (GoldCurse curse : curses) {
                curse.teamWindow = previous;
                curse.teamPaid = paid;
            }
            if (!paid) target.damage(5, Viscosity.ViscosityTracker.class, DamageTag.MAGICAL);
        }

        @Override
        public int icon() {
            return BuffIndicator.GOLDCURSE;
        }

        @Override
        public boolean act() {
            CoopParty party = CoopParty.active();
            if (party != null && party.contains(target)) {
                if (!Actor.isCurrentActor(this)) return false;
                settleForCoop(party);
                spend(TICK);
                return true;
            }
            if(target == hero){
                if(Dungeon.gold>100){
                    Dungeon.gold -= 10;
                }else{
                    target.damage(5,Viscosity.ViscosityTracker.class, DamageTag.MAGICAL);
                }
            }else{
                target.damage(5,Viscosity.ViscosityTracker.class, DamageTag.MAGICAL);
            }
            spend( TICK );
            return true;
        }
    }

}
