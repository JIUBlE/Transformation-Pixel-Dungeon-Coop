package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja;

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpiritHawk;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RotLasher;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Brimstone;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;

public class Decoy extends ArmorAbility {
    @Override
    public boolean useTargeting(){
        return false;
    }

    {
        baseChargeUse = 50f;
    }

    @Override
    public String targetingPrompt() {
        if (getDecoymanAlly() == null) {
            return super.targetingPrompt();
        } else {
            return Messages.get(this, "prompt");
        }
    }
    @Override
    public float chargeUse(Hero hero) {
        if (CoopParty.active()!=null?!hasCoopDecoys(hero):getDecoymanAlly() == null) {
            return super.chargeUse(hero);
        } else {
            return 0;
        }
    }
    /** Native summon and command state belongs to one actual hero, not the
     * current viewport or the process-global single-player character. */
    public static ArrayList<Decoyman> coopDecoys(Hero owner){
        ArrayList<Decoyman> result=new ArrayList<>();
        CoopParty party=CoopParty.active();
        if(party==null||!party.contains(owner)||Dungeon.level==null)return result;
        for(Mob mob:Dungeon.level.mobs)if(mob.getClass()==Decoyman.class&&mob.isAlive()
                &&mob.alignment==Char.Alignment.ALLY&&((Decoyman)mob).summonOwner()==owner&&Actor.findById(mob.id())==mob)
            result.add((Decoyman)mob);
        result.sort(java.util.Comparator.comparingInt(Actor::id));
        return result;
    }
    public static boolean hasCoopDecoys(Hero owner){return !coopDecoys(owner).isEmpty();}
    /** Persisted decoys are real native owned actors, including a retained
     * source-floor actor if migration ever has no safe destination. */
    public static void validateRestored(com.shatteredpixel.shatteredpixeldungeon.levels.Level floor,Hero first,Hero second){
        for(Mob mob:floor.mobs)if(mob instanceof Decoyman){
            Decoyman decoy=(Decoyman)mob;
            Hero owner=decoy.coopOwnerId()==first.id()?first:decoy.coopOwnerId()==second.id()?second:null;
            if(decoy.getClass()!=Decoyman.class||owner==null||owner.heroClass!=HeroClass.NINJA
                    ||!(owner.armorAbility instanceof Decoy)||!decoy.isAlive()||decoy.alignment!=Char.Alignment.ALLY)
                throw new IllegalArgumentException("Invalid saved native decoy owner");
        }
    }
    private static ArrayList<Integer> coopSpawnCells(Hero owner){
        ArrayList<Integer> result=new ArrayList<>();
        if(owner==null||Dungeon.level==null)return result;
        for(int offset:PathFinder.NEIGHBOURS8){
            int cell=owner.pos+offset;
            if(Dungeon.level.adjacent(owner.pos,cell)&&InstructionTool.safeDroneCell(Dungeon.level,cell)
                    &&owner.fieldOfView!=null&&owner.fieldOfView[cell])result.add(cell);
        }
        return result;
    }
    public static boolean canUseForCoop(Hero owner){return hasCoopDecoys(owner)||!coopSpawnCells(owner).isEmpty();}
    public static boolean canAimForCoop(Hero owner,int cell){
        if(!hasCoopDecoys(owner)||!Dungeon.level.insideMap(cell)||owner.fieldOfView==null||!owner.fieldOfView[cell])return false;
        Char target=Actor.findChar(cell);
        if(target==owner)return true;
        if(target!=null)return target.isAlive()&&target.invisible==0&&!(target instanceof Hero)
                &&(target.alignment==Char.Alignment.ENEMY||target.alignment==Char.Alignment.ALLY);
        return Dungeon.level.passable[cell]&&!Dungeon.level.solid[cell]&&!Dungeon.level.pit[cell]
                &&Dungeon.level.getTransition(cell)==null&&Dungeon.level.traps.get(cell)==null;
    }
    public boolean useForCoop(ClassArmor armor,Hero owner,int target){
        CoopParty party=CoopParty.active();
        if(party==null||!party.contains(owner)||!Actor.isCurrentActor(owner)||owner.sprite!=null
                ||owner.armorAbility!=this||owner.belongings.armor!=armor||!party.canActivateArmorAbility(owner))return false;
        if(hasCoopDecoys(owner)){
            if(!canAimForCoop(owner,target))return false;
            for(Decoyman decoy:coopDecoys(owner))decoy.directTocell(target);
            owner.commitCoopInstantAction();
            return true;
        }
        if(target!=-1)return false;
        ArrayList<Integer> cells=coopSpawnCells(owner);
        if(cells.isEmpty())return false;
        float cost=chargeUse(owner);
        armor.charge-=cost;Talent.onArmorAbility(owner,cost);
        armor.updateQuickslot();
        int max=1+owner.pointsInTalent(Talent.DEVERSION)/2;
        while(max-->0&&!cells.isEmpty()){
            int index=Random.index(cells);
            Decoyman decoy=new Decoyman();decoy.initializeCoopOwner(owner);
            decoy.pos=cells.remove(index);
            Dungeon.level.mobs.add(decoy);Actor.add(decoy);
        }
        party.refreshVision();Invisibility.dispel(owner);
        owner.spendAndNext(Actor.TICK);return true;
    }
    /** The original lethal substitution consumes one existing native decoy;
     * never sacrifice another authenticated player's body or clone. */
    public static boolean substituteForCoop(Hero owner,Object src){
        ArrayList<Decoyman> own=coopDecoys(owner);
        if(own.isEmpty())return false;
        Decoyman decoy=own.get(0);
        decoy.damage(114514,src,DamageTag.PHYSICAL);
        return !decoy.isAlive();
    }

    @Override
    protected void activate(ClassArmor armor, Hero hero, Integer target) {
        ArrayList<Decoyman> ally = getDecoymanAlly();

        if (ally != null){
            if (target == null){
                return;
            } else {
                for(Decoyman d:ally){
                    d.directTocell(target);
                }
            }
        } else {
            ArrayList<Integer> respawnPoints = new ArrayList<>();
            for (int i = 0; i < PathFinder.NEIGHBOURS9.length; i++) {
                int p = hero.pos + PathFinder.NEIGHBOURS9[i];
                if (Actor.findChar( p ) == null && Dungeon.level.passable[p]) {
                    respawnPoints.add( p );
                }
            }
            if(respawnPoints.isEmpty()){
                GLog.w(Messages.get(this,"less"));
                return;
            }
            armor.charge -= chargeUse(hero);
            Talent.onArmorAbility(hero, chargeUse(hero));
            armor.updateQuickslot();
            int spawned = 0;
            int maxSpawned=1;
            if(hero.hasTalent(Talent.DEVERSION)){
                maxSpawned+=(int)(hero.pointsInTalent(Talent.DEVERSION)/2);
            }
            while (spawned < maxSpawned && respawnPoints.size() > 0) {
                int index = Random.index( respawnPoints );
                Decoyman mob = new Decoyman();
                GameScene.add(mob);
                Decoyman.appear( mob, respawnPoints.get( index ) );
                respawnPoints.remove( index );
                spawned++;
            }
            Invisibility.dispel();
            hero.spendAndNext(Actor.TICK);
        }

    }

    @Override
    public int icon() {
        return HeroIcon.DECOY;
    }

    @Override
    public Talent[] talents() {
        return new Talent[]{Talent.DEVERSION, Talent.SHINKAGE, Talent.ALLHUNTING, Talent.HEROIC_ENERGY};
    }
    public static ArrayList<Decoyman> getDecoymanAlly(){
        ArrayList<Decoyman> decoymen = new ArrayList<Decoyman>();
        for (Char ch : Actor.chars()){
            if(ch instanceof Decoyman){
                decoymen.add((Decoyman) ch);
            }
        }
        if(decoymen.isEmpty()){
            return null;
        }else{
            return decoymen;
        }
    }


    public static class Decoyman extends DirectableAlly implements CoopParty.OwnedSummon {

        {
            spriteClass = DecoymanSprite.class;

            HP = HT = 40;

            immunities.add(AllyBuff.class);

            properties.add(Property.INORGANIC);
        }

        private int coopOwnerId=-1;
        public void initializeCoopOwner(Hero owner){
            CoopParty party=CoopParty.active();
            if(party==null||!party.contains(owner)||coopOwnerId!=-1||getClass()!=Decoyman.class)
                throw new IllegalStateException("Invalid native decoy owner");
            coopOwnerId=owner.id();
            HP=HT=40+10*((1+owner.pointsInTalent(Talent.DEVERSION))/2);
        }
        @Override public Char summonOwner(){
            Actor actor=coopOwnerId<0?null:Actor.findById(coopOwnerId);
            CoopParty party=CoopParty.active();
            return party!=null&&party.contains(actor instanceof Hero?(Hero)actor:null)?(Hero)actor:null;
        }
        @Override protected Hero directorHero(){return CoopParty.active()==null?hero:(Hero)summonOwner();}
        @Override protected boolean hasPrivateDirectorVision(){return true;}
        public int coopOwnerId(){return coopOwnerId;}
        public int coopDefendingCell(){return defendingPos;}
        public boolean coopMovingToHero(){return movingToHeroPos;}

        public Decoyman( ){
            super();
            if(CoopParty.active()==null&&hero!=null){
                int hpBonus = 10*((int)((1+hero.pointsInTalent(Talent.DEVERSION))/2));
                if (hpBonus > 0){
                    HT += hpBonus;
                    HP += hpBonus;
                }
            }
            defenseSkill = 30; //equal to base hero defense skill
        }

        @Override
        protected boolean act() {
            int oldPos = pos;
            boolean result = super.act();
            //partially simulates how the hero switches to idle animation
            if (sprite!=null && (pos == target || oldPos == pos) && sprite.looping()){
                sprite.idle();
            }
            return result;
        }

        @Override
        public void defendPos(int cell) {
            yell(Messages.get(this, "direct_defend"));
            super.defendPos(cell);
        }

        @Override
        public void followHero() {
            yell(Messages.get(this, "direct_follow"));
            super.followHero();
        }

        @Override
        public void targetChar(Char ch) {
            yell(Messages.get(this, "direct_attack"));
            super.targetChar(ch);
        }

        @Override
        public int attackSkill(Char target) {
            return defenseSkill+5; //equal to base hero attack skill
        }

        @Override
        public int damageRoll() {
            int damage = Random.NormalIntRange(10, 15);
            Hero owner=directorHero();
            if(owner!=null)damage += 10*((1+owner.pointsInTalent(Talent.DEVERSION))/2);
            return damage;
        }

        @Override
        public int attackProc( Char enemy, int damage , DamageTag... damageTags) {
            damage = super.attackProc(enemy, damage, damageTags);
            Hero owner=directorHero();
            if(owner!=null&&owner.hasTalent(Talent.ALLHUNTING)){
                if(CoopParty.active()==null)Buff.affect(enemy,ShadowMark.class,2*owner.pointsInTalent(Talent.ALLHUNTING));
                else ShadowMark.markForCoop(enemy,owner,2*owner.pointsInTalent(Talent.ALLHUNTING));
                if(ShadowMark.forHero(enemy,owner)!=null)
                    damage=(int)(damage*(1+0.15*owner.pointsInTalent(Talent.ALLHUNTING)));
            }
            return damage;
        }
        @Override
        public void wander(Char ch) {
            yell(Messages.get(this, "directed_wander"));
            super.wander(ch);
        }
        @Override
        public void die(Object src) {
            switch (Random.Int(4)){
                case 0: default:
                    yell(Messages.get(this, "die1"));
                    break;
                case 1:
                    yell(Messages.get(this, "die2"));
                    break;
                case 2:
                    yell(Messages.get(this, "die3"));
                    break;
                case 3:
                    yell(Messages.get(this, "die4"));
                    break;
            }
            super.die(src);
        }


        @Override
        public int drRoll() {
            int dr = super.drRoll();
            Hero owner=directorHero();
            if(owner!=null)dr += Random.NormalIntRange(1, 5)*((1+owner.pointsInTalent(Talent.DEVERSION))/2);
            return dr;
        }

        @Override
        public boolean isImmune(Class effect) {
            return super.isImmune(effect);
        }

        @Override
        public int defenseProc(Char enemy, int damage, DamageTag... damageTags) {
            damage = super.defenseProc(enemy, damage, damageTags);
            Hero owner=directorHero();
            if(owner!=null&&(CoopParty.active()==null||!CoopParty.active().incapacitated(owner))&&owner.pointsInTalent(Talent.SHINKAGE)>1){
                Buff.affect(owner, Adrenaline.class,0.5f+0.5f*(owner.pointsInTalent(Talent.SHINKAGE)/2));
            }
            return damage;
        }

        @Override
        public void damage(int dmg, Object src, DamageTag... damageTags) {

            //TODO improve this when I have proper damage source logic


            super.damage(dmg, src, damageTags);
        }

        @Override
        public float speed() {
            float speed = super.speed();

            //moves 2 tiles at a time when returning to the hero
            Hero owner=directorHero();
            if (state == WANDERING
                    && defendingPos == -1
                    && owner!=null&&Dungeon.level.distance(pos, owner.pos) > 1){
                speed *= 2;
            }

            return speed;
        }

        @Override
        public boolean canInteract(Char c) {
            return super.canInteract(c);
        }

        @Override
        public boolean interact(Char c) {
            return super.interact(c);
        }

        public static void appear( Char ch, int pos ) {

            ch.sprite.interruptMotion();

            if (Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[ch.pos]){
                Sample.INSTANCE.play(Assets.Sounds.PUFF);
            }

            ch.move( pos );
            if (ch.pos == pos) ch.sprite.place( pos );

            if (Dungeon.level.heroFOV[pos] || ch == hero ) {
                ch.sprite.emitter().burst(SmokeParticle.FACTORY, 10);
            }
        }

        private static final String DEF_SKILL = "def_skill";

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put(DEF_SKILL, defenseSkill);
            if(coopOwnerId>0)bundle.put("coop_owner",coopOwnerId);
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            defenseSkill = bundle.getInt(DEF_SKILL);
            coopOwnerId=bundle.contains("coop_owner")?bundle.getInt("coop_owner"):-1;
        }
    }

    public static class DecoymanSprite extends MobSprite {

        public  DecoymanSprite() {
            super();

            texture(hero != null && hero.heroClass == HeroClass.NINJA && Dungeon.skin == 4
                    ? Assets.Sprites.DECOY4 : Assets.Sprites.DECOY);

            TextureFilm film = new TextureFilm( texture, 12, 15 );

            idle = new Animation( 1, true );
            idle.frames( film, 0, 0, 0, 1, 0, 0, 1, 1 );

            run = new Animation( 12, true );
            run.frames( film, 2, 3, 4, 5, 6, 7 );

            die = new Animation( 20, false );
            die.frames( film, 0,11,12,13,14 );

            attack = new Animation( 15, false );
            attack.frames( film, 8, 9,  10 );

            zap = attack.clone();
            play( idle );
        }
        @Override
        public void link( Char ch ) {
            super.link( ch );
            renderShadow = false;

        }
    }


    public static class ShadowMark extends FlavourBuff {
        private int casterId;
        public int icon() { return BuffIndicator.DECOY; }
        public static ShadowMark forHero(Char target,Hero owner){
            if(target==null||owner==null)return null;
            if(CoopParty.active()==null)return target.buff(ShadowMark.class);
            for(ShadowMark mark:target.buffs(ShadowMark.class))if(mark.casterId==owner.id())return mark;
            return null;
        }
        public static boolean markForCoop(Char target,Hero owner,float duration){
            CoopParty party=CoopParty.active();
            if(party==null||!party.contains(owner)||party.incapacitated(owner)||target==null||!target.isAlive()
                    ||party.blocksFriendlyEffect(owner,target)||target.isImmune(ShadowMark.class)||duration<=0||!Float.isFinite(duration))return false;
            ShadowMark mark=forHero(target,owner);
            if(mark==null){
                mark=new ShadowMark();mark.casterId=owner.id();
                if(!mark.attachTo(target))return false;
            }
            // Native Buff.affect extends the existing matching mark duration.
            mark.spend(com.shatteredpixel.shatteredpixeldungeon.items.trinkets.BronzeWatch.adjustDuration(target,duration)*target.resist(ShadowMark.class));
            return true;
        }
        @Override public void storeInBundle(Bundle bundle){super.storeInBundle(bundle);if(casterId>0)bundle.put("coop_caster",casterId);}
        @Override public void restoreFromBundle(Bundle bundle){super.restoreFromBundle(bundle);casterId=bundle.getInt("coop_caster");}
        @Override
        public boolean attachTo( Char target ) {
            boolean attached=super.attachTo(target);
            if(attached&&target.sprite!=null)
                target.sprite.showStatusWithIcon(CharSprite.ORANGE, Messages.get(this,"name"), FloatingText.NO_ICON);
            return attached&&(target.sprite!=null||CoopParty.active()!=null);
        }

    };

}
