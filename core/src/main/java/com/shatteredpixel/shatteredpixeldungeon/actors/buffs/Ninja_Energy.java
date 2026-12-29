package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;


import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopFloorDriver;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RotLasher;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.AttackIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndNinjaAbilities;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Image;
import com.watabou.noosa.Visual;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;

public class Ninja_Energy extends Buff implements ActionIndicator.Action {

    {
        revivePersists = true;
    }
    public float energy=5f;
    public float partenergy; //currently unused, abilities had cooldowns prior to v2.5

    private static final float MAX_COOLDOWN = 20;

    @Override
    public int icon() {
        return BuffIndicator.THROW_SKILL;
    }

    @Override
    public void tintIcon(Image icon) {
        icon.hardlight(0.3f, 0.3f, 0.3f);
    }

    @Override
    public boolean act() {
        if(target instanceof Hero && Regeneration.regenOn((Hero)target)) partenergy+=0.025f;

        if(partenergy>0){
            if(energy<10){
                energy = Math.min(10,energy+(int)partenergy);
                partenergy-=(int)partenergy;
            }else{
                partenergy=0;
            }
        }
        if(CoopParty.active()==null)ActionIndicator.setAction(this);
        spend(TICK);
        return true;
    }
    public static String ENERGY = "energy";
    public static String PARTENERGY = "partenergy";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(ENERGY, energy);
        bundle.put(PARTENERGY, partenergy);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        energy = bundle.getFloat(ENERGY);
        partenergy = bundle.getFloat(PARTENERGY);
    }

    @Override
    public String desc() {
        String desc = Messages.get(this, "desc", (int)energy);
        return desc;
    }

    public void gainEnergy(Mob enemy ){
        if (!(target instanceof Hero)) return;
        Hero owner=(Hero)target;
        if (!Regeneration.regenOn(owner)){
            return; //to prevent farming boss minions
        }
        float GainEnergy=0;
        if(owner.hasTalent(Talent.SOUL_HUNTING)){
            GainEnergy+=0.5f*owner.pointsInTalent(Talent.SOUL_HUNTING);
        }
        partenergy+=GainEnergy;
        if(partenergy>0){
            if(energy<10){
                energy = Math.min(10,energy+(int)partenergy);
                partenergy-=(int)partenergy;
            }else{
                partenergy=0;
            }
        }
        if(CoopParty.active()==null){
            if (energy >= 1) ActionIndicator.setAction(this);
            BuffIndicator.refreshHero();
        }
    }

    public void abilityUsed( NinjaAbility abil ){
        energy -= abil.energyCost(this);

        if(CoopParty.active()==null){
            if (energy < 1) ActionIndicator.clearAction(this);
            else ActionIndicator.refresh();
            BuffIndicator.refreshHero();
        }
    }

    @Override
    public String actionName() {
        return Messages.get(this, "action");
    }

    @Override
    public boolean usable() {
        return energy >= 1;
    }

    @Override
    public int actionIcon() {
        if(target==null){
            return HeroIcon.NINJA_NORMAL;
        }else{
            if(Dungeon.level.map[target.pos] == Terrain.GRASS || Dungeon.level.map[target.pos] == Terrain.EMBERS
            || Dungeon.level.map[target.pos] == Terrain.HIGH_GRASS || Dungeon.level.map[target.pos] == Terrain.FURROWED_GRASS){
                return HeroIcon.NINJA_GRASS;
            }else if(Dungeon.level.water[target.pos]){
                return HeroIcon.NINJA_WATER;
            }else{
                return HeroIcon.NINJA_NORMAL;
            }

        }

    }
    @Override
    public Visual secondaryVisual() {
        BitmapText txt = new BitmapText(PixelScene.pixelFont);
        txt.text( Integer.toString((int)energy) );
        txt.hardlight(CharSprite.POSITIVE);
        txt.measure();
        return txt;
    }
    @Override
    public int indicatorColor() {
        return 0xFFFFFF;
    }
    @Override
    public void doAction() {
        GameScene.show(new WndNinjaAbilities(this));
    }

    public static abstract class NinjaAbility {
        public static NinjaAbility[] abilities = new NinjaAbility[]{
                new Transported(),
                new Taijutsu(),
                new Throw()
        };
        public String name(Ninja_Energy buff){
            if(buff.target==null){
                return Messages.get(this, "name_normal");
            }else{
                if(Dungeon.level.map[buff.target.pos] == Terrain.GRASS || Dungeon.level.map[buff.target.pos] == Terrain.EMBERS
                        || Dungeon.level.map[buff.target.pos] == Terrain.HIGH_GRASS || Dungeon.level.map[buff.target.pos] == Terrain.FURROWED_GRASS){
                    return Messages.get(this, "name_grass");
                }else if(Dungeon.level.water[buff.target.pos]){
                    return Messages.get(this, "name_water");
                }else{
                    return Messages.get(this, "name_normal");
                }

            }
        }
        public String desc(Ninja_Energy buff){
            if(buff.target==null){
                return Messages.get(this, "desc_normal");
            }
            if(Dungeon.level.map[buff.target.pos] == Terrain.GRASS || Dungeon.level.map[buff.target.pos] == Terrain.EMBERS
                    || Dungeon.level.map[buff.target.pos] == Terrain.HIGH_GRASS || Dungeon.level.map[buff.target.pos] == Terrain.FURROWED_GRASS){
                return Messages.get(this, "desc_grass");
            }else if(Dungeon.level.water[buff.target.pos]){
                return Messages.get(this, "desc_water");
            }else{
                return Messages.get(this, "desc_normal");
            }
        }
        public abstract int energyCost(Ninja_Energy buff);

        public boolean usable(Ninja_Energy buff){
            return buff.energy >= energyCost(buff);
        }

        public String targetingPrompt(){
            return null; //return a string if uses targeting
        }

        public abstract void doAbility(Hero hero, Integer target );
        public static class Transported extends NinjaAbility {
            public static final int NORMAL=0,GRASS=1,WATER=2;
            public static int coopMode(Hero owner){
                if(owner==null||Dungeon.level==null||owner.heroClass!=HeroClass.NINJA
                        ||owner.subClass!=HeroSubClass.NINJA_MASTER||owner.buff(Ninja_Energy.class)==null)return -1;
                if(owner.pos<0||owner.pos>=Dungeon.level.length())return -1;
                int terrain=Dungeon.level.map[owner.pos];
                if(terrain==Terrain.GRASS||terrain==Terrain.EMBERS||terrain==Terrain.HIGH_GRASS||terrain==Terrain.FURROWED_GRASS)return GRASS;
                return Dungeon.level.water[owner.pos]?WATER:NORMAL;
            }
            private static ArrayList<Integer> coopSummonCells(Hero owner){
                ArrayList<Integer> spots=new ArrayList<>();
                for(int offset:PathFinder.NEIGHBOURS9){
                    int p=owner.pos+offset;
                    // Avoid solo trap/plant callbacks on a newly created mob.
                    if(Dungeon.level.insideMap(p)&&Dungeon.level.passable[p]&&!Dungeon.level.pit[p]
                            &&Actor.findChar(p)==null&&Dungeon.level.traps.get(p)==null&&Dungeon.level.plants.get(p)==null)
                        spots.add(p);
                }
                return spots;
            }
            public static boolean coopAvailable(Hero owner){
                CoopParty party=CoopParty.active();
                int mode=coopMode(owner);
                return party!=null&&owner!=null&&party.contains(owner)&&party.mayGroundThrow(owner)&&Dungeon.branch==0&&mode>=0
                        &&owner.paralysed==0&&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(owner)
                        &&new Transported().usable(owner.buff(Ninja_Energy.class))
                        &&Throw.coopCaptureAllowed(owner)
                        &&(mode!=NORMAL||!owner.rooted)
                        &&(mode!=GRASS||!coopSummonCells(owner).isEmpty());
            }
            public static boolean coopCanUse(Hero owner,int aim,int expectedMode){
                if(!coopAvailable(owner)||coopMode(owner)!=expectedMode)return false;
                if(expectedMode!=NORMAL)return aim==-1;
                if(aim<0||aim>=Dungeon.level.length()||owner.fieldOfView==null||!owner.fieldOfView[aim])return false;
                int landing=new Ballistica(owner.pos,aim,Ballistica.STOP_TARGET|Ballistica.STOP_SOLID).collisionPos;
                return landing==owner.pos||Dungeon.level.distance(owner.pos,landing)<3
                        &&CoopFloorDriver.safeAbilityLanding(owner,landing);
            }
            public static boolean coopUse(Hero owner,int aim,int expectedMode){
                if(!Actor.isCurrentActor(owner)||!coopCanUse(owner,aim,expectedMode))return false;
                Ninja_Energy energy=owner.buff(Ninja_Energy.class);
                Transported ability=new Transported();
                if(expectedMode==GRASS){
                    ArrayList<Integer> spots=coopSummonCells(owner);
                    int max=1;
                    if(Random.Int(10)<4){max++;if(Random.Int(4)<1)max++;}
                    for(int spawned=0;spawned<max&&!spots.isEmpty();spawned++){
                        RotLasher lasher=new RotLasher();
                        int pos=spots.remove(Random.index(spots)).intValue();
                        lasher.pos=pos;
                        Buff.affect(lasher,ScrollOfSirensSong.Enthralled.class);
                        lasher.bindTransportOwner(owner);
                        GameScene.add(lasher);
                        Dungeon.level.occupyCell(lasher);
                    }
                    energy.abilityUsed(ability);
                    if(owner.hasTalent(Talent.USE_ENVIRONMENT))Use_Environmet(owner);
                    owner.commitCoopInstantAction();
                }else if(expectedMode==WATER){
                    Buff.affect(owner,WaterSmooth.class,8);
                    energy.abilityUsed(ability);
                    if(owner.hasTalent(Talent.USE_ENVIRONMENT))Use_Environmet(owner);
                    owner.commitCoopInstantAction();
                }else{
                    int landing=new Ballistica(owner.pos,aim,Ballistica.STOP_TARGET|Ballistica.STOP_SOLID).collisionPos;
                    energy.abilityUsed(ability);
                    // Native solo starts the jump animation before invoking the
                    // environment talent; its callback moves afterwards.
                    if(owner.hasTalent(Talent.USE_ENVIRONMENT))Use_Environmet(owner);
                    owner.move(landing);
                    owner.spend(Actor.TICK);
                    Buff.affect(owner,Invisibility.class,5);
                }
                CoopParty.active().refreshVision();
                return true;
            }
            @Override
            public int energyCost(Ninja_Energy buff) {
                if(buff.target instanceof Hero){
                    if(((Hero)buff.target).pointsInTalent(Talent.MIND_WATER)>2){
                        return 1;
                    }
                }
                return 2;
            }
            @Override
            public boolean usable(Ninja_Energy buff) {
                return super.usable(buff);
            }
            @Override
            public String targetingPrompt() {
                if(Dungeon.level.map[hero.pos] == Terrain.GRASS || Dungeon.level.map[hero.pos] == Terrain.EMBERS
                        || Dungeon.level.map[hero.pos] == Terrain.HIGH_GRASS || Dungeon.level.map[hero.pos] == Terrain.FURROWED_GRASS){
                    return null;
                }else if(Dungeon.level.water[hero.pos]){
                    return null;
                }else{
                    return Messages.get(MeleeWeapon.class, "prompt");
                }

            }
            @Override
            public void doAbility(Hero hero, Integer target) {

                if(Dungeon.level.map[hero.pos] == Terrain.GRASS || Dungeon.level.map[hero.pos] == Terrain.EMBERS
                        || Dungeon.level.map[hero.pos] == Terrain.HIGH_GRASS || Dungeon.level.map[hero.pos] == Terrain.FURROWED_GRASS){
                    //草木复苏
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
                    int spawned = 0;
                    int maxSpawned=1;
                    if(Random.Int(10)<4){
                        maxSpawned++;
                        if(Random.Int(4)<1){
                            maxSpawned++;
                        }
                    }
                    while (spawned < maxSpawned && respawnPoints.size() > 0) {
                        int index = Random.index( respawnPoints );
                        RotLasher mob = new RotLasher();
                        Buff.affect( mob, ScrollOfSirensSong.Enthralled.class);
                        GameScene.add( mob );
                        ScrollOfTeleportation.appear( mob, respawnPoints.get( index ) );
                        respawnPoints.remove( index );
                        spawned++;
                    }
                    Buff.affect(hero,Ninja_Energy.class).abilityUsed(this);
                    if(hero.hasTalent(Talent.USE_ENVIRONMENT)){
                        Use_Environmet();
                    }
                }else if(Dungeon.level.water[hero.pos]){
                    Buff.affect(hero,WaterSmooth.class,8);
                    Buff.affect(hero,Ninja_Energy.class).abilityUsed(this);
                    if(hero.hasTalent(Talent.USE_ENVIRONMENT)){
                        Use_Environmet();
                    }
                }else{
                    if (target == null || target == -1){
                        return;
                    }
                    Ballistica route = new Ballistica(hero.pos, target, Ballistica.STOP_TARGET | Ballistica.STOP_SOLID);
                    int cell = route.collisionPos;
                    if(cell==hero.pos || (Dungeon.level.distance(hero.pos,cell)<3 && Actor.findChar(cell)==null)){
                        hero.sprite.jump(hero.pos, cell, 0, 0.1f,new Callback() {
                            @Override
                            public void call() {
                                hero.move(cell);
                                Dungeon.level.occupyCell(hero);
                                Dungeon.observe();
                                GameScene.updateFog();
                                hero.spendAndNext(Actor.TICK);
                                Buff.affect(hero, Invisibility.class,5);
                                AttackIndicator.updateState();

                            }
                        });
                        Buff.affect(hero,Ninja_Energy.class).abilityUsed(this);
                        if(hero.hasTalent(Talent.USE_ENVIRONMENT)){
                            Use_Environmet();
                        }
                    }else{
                        GLog.w(Messages.get(this,"more_distance"));
                    }
                }
            }
        }
        public static void Throw_Water(int attacker,int defenser){
            int water = 0;
            for (int i = 0; i < PathFinder.NEIGHBOURS9.length; i++) {
                int p = attacker + PathFinder.NEIGHBOURS9[i];
                if(Dungeon.level.water[p]){
                    water++;
                    Dungeon.level.set(p, Terrain.EMPTY);
                    //Dungeon.level.map[p]=Terrain.EMPTY;
                    GameScene.updateMap( p );
                    CellEmitter.get( p ).burst( Speck.factory( Speck.STEAM ), 10 );
                }
            }
            Ninja_Energy ninja_energy=hero.buff(Ninja_Energy.class);
            if(ninja_energy!=null){
                ActionIndicator.setAction(ninja_energy);
            }
            if(water>0){
                for (int i = 0; i < PathFinder.NEIGHBOURS9.length; i++) {
                    int p = defenser + PathFinder.NEIGHBOURS9[i];
                    if(!Dungeon.level.water[p] && water>0){
                        water--;
                        Dungeon.level.setCellToWater(true, p);
                        GameScene.updateMap( p );
                    }
                }
            }
        }
        public static void Use_Environmet(){ Use_Environmet(hero); }
        protected static void Use_Environmet(Hero owner){
            PathFinder.buildDistanceMap( owner.pos, BArray.not( Dungeon.level.solid, null ), 1 );
            ArrayList<Blob> blobs = new ArrayList<>();
            for (Class c :new BlobImmunity().immunities()){
            //for (Class c :PotionOfPurity.affectedBlobs){
                Blob b = Dungeon.level.blobs.get(c);
                if (b != null && b.volume > 0){
                    blobs.add(b);
                }
            }
            int fire = 0;
            int ele = 0;
            if(owner.pointsInTalent(Talent.USE_ENVIRONMENT)>1 && owner.buff(Gas_Storage.class)==null){
                Buff.affect(owner,Gas_Storage.class);
            }
            Gas_Storage gas = owner.buff(Gas_Storage.class);
            for (int i=0; i < Dungeon.level.length(); i++) {
                if (PathFinder.distance[i] < Integer.MAX_VALUE) {
                    for (Blob blob : blobs) {
                        if(owner.pointsInTalent(Talent.USE_ENVIRONMENT)>0 && blob instanceof Fire && blob.get(i)){
                            blob.clear(i);
                            fire++;
                        }
                        if(owner.pointsInTalent(Talent.USE_ENVIRONMENT)>2 && blob instanceof Electricity && blob.get(i)){
                            blob.clear(i);
                            ele++;
                        }
                        if(gas!=null && !(blob instanceof Electricity) && !(blob instanceof Fire) && blob.get(i)){
                            blob.clear(i);
                            if(!gas.blobs.containsKey(blob.getClass())){
                                gas.blobs.put(blob.getClass(),Reflection.newInstance(blob.getClass()));
                            }

                        }
                    }
                }
            }
            if(fire>0){
                Buff.affect(owner, FireImbue.class).set(3);
            }
            if(ele>0){
                Buff.affect(owner, Recharging.class,ele);
                Buff.affect(owner, ArtifactRecharge.class).extend(ele);
            }
            if(gas!=null && gas.blobs.isEmpty()){
                gas.detach();
            }

        }

        public static class Taijutsu extends NinjaAbility {
            public static boolean coopAvailable(Hero owner){
                CoopParty party=CoopParty.active();
                return owner!=null&&party!=null&&party.contains(owner)&&party.mayGroundThrow(owner)
                        &&Transported.coopMode(owner)>=0&&Dungeon.branch==0&&owner.paralysed==0
                        &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(owner)
                        &&new Taijutsu().usable(owner.buff(Ninja_Energy.class));
            }
            private static boolean coopTarget(Hero owner,Char enemy){
                CoopParty party=CoopParty.active();
                return party!=null&&enemy!=null&&enemy!=owner&&enemy.isAlive()&&Actor.chars().contains(enemy)
                        &&enemy.invisible==0&&!party.incapacitated(enemy)&&!owner.isCharmedBy(enemy)
                        &&!enemy.rejectsAttackDelivery(owner)
                        &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(enemy)
                        &&CoopParty.attackTarget(owner,enemy)
                        &&(!(owner.belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff)
                        ||((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff)owner.belongings.attackingWeapon()).coopMeleeAllowed(owner,enemy));
            }
            public static boolean coopCanUse(Hero owner,int actorId,int expectedMode){
                if(!coopAvailable(owner)||Transported.coopMode(owner)!=expectedMode)return false;
                Char enemy=Actor.findCharById(actorId);
                if(!coopTarget(owner,enemy)||enemy.pos<0||enemy.pos>=Dungeon.level.length()
                        ||owner.fieldOfView==null||!owner.fieldOfView[enemy.pos])return false;
                if(expectedMode==Transported.WATER)
                    return Dungeon.level.distance(owner.pos,enemy.pos)<=(owner.belongings.weapon==null?2:owner.weaponReachForAbility()+1);
                return owner.canAttackWithAbility(enemy);
            }
            /** Resolve the original terrain-specific attack callback while this seat owns the actor clock. */
            public static boolean coopUse(Hero owner,int actorId,int expectedMode){
                if(!Actor.isCurrentActor(owner)||!coopCanUse(owner,actorId,expectedMode))return false;
                Char enemy=Actor.findCharById(actorId);
                owner.chooseEnemy(enemy);
                // Solo applies the status and energy charge before the animated strike callback.
                if(expectedMode==Transported.GRASS)Buff.affect(enemy,Roots.class,5);
                else if(expectedMode==Transported.WATER)Buff.affect(enemy,Chill.class,5);
                else Buff.affect(enemy,Vertigo.class,5);
                owner.buff(Ninja_Energy.class).abilityUsed(new Taijutsu());
                int from=owner.pos,to=enemy.pos;
                float multiplier=expectedMode==Transported.GRASS?1.25f:expectedMode==Transported.WATER?1f:.8f;
                owner.attack(enemy,multiplier,0,Char.INFINITE_ACCURACY);
                int[] edges={from,to};
                // Do not deliver the second native blow to a downed teammate or
                // to a creature converted to an ally by the first weapon proc.
                if(expectedMode==Transported.NORMAL&&owner.isAlive()&&!CoopParty.active().incapacitated(owner)&&coopTarget(owner,enemy)){
                    int secondFrom=owner.pos,secondTo=enemy.pos;
                    owner.attack(enemy,.8f,0,Char.INFINITE_ACCURACY);
                    edges=new int[]{from,to,secondFrom,secondTo};
                }
                CoopParty.active().recordWandTrace(owner,edges,expectedMode==Transported.GRASS?0xFF74C46B:
                        expectedMode==Transported.WATER?0xFF69C6EA:0xFFF2DEBD);
                Invisibility.dispelForActor(owner);
                owner.spend(Actor.TICK);
                return true;
            }

            @Override
            public String targetingPrompt() {
                return Messages.get(MeleeWeapon.class, "prompt");
            }

            @Override
            public int energyCost(Ninja_Energy buff) {
                if(buff.target instanceof Hero){
                    if(((Hero)buff.target).pointsInTalent(Talent.MIND_WATER)>0){
                        return 1;
                    }
                }
                return 2;
            }
            @Override
            public boolean usable(Ninja_Energy buff) {
                return super.usable(buff);
            }
            @Override
            public void doAbility(Hero hero, Integer target) {
                if (target == null || target == -1){
                    return;
                }
                Char enemy = Actor.findChar(target);
                if (enemy == null || enemy == hero || hero.isCharmedBy(enemy) || !Dungeon.level.heroFOV[target]) {
                    GLog.w(Messages.get(MeleeWeapon.class, "ability_no_target"));
                    return;
                }
                hero.chooseEnemy(enemy);

                if(Dungeon.level.map[hero.pos] == Terrain.GRASS || Dungeon.level.map[hero.pos] == Terrain.EMBERS
                        || Dungeon.level.map[hero.pos] == Terrain.HIGH_GRASS || Dungeon.level.map[hero.pos] == Terrain.FURROWED_GRASS){
                    if (!hero.canAttackWithAbility(enemy)){
                        GLog.w(Messages.get(MeleeWeapon.class, "ability_target_range"));
                        return;
                    }

                    hero.sprite.attack(enemy.pos, new Callback() {
                        @Override
                        public void call() {
                            AttackIndicator.target(enemy);
                            hero.attack(enemy, 1.25f, 0, Char.INFINITE_ACCURACY);
                            Invisibility.dispel();
                            hero.next();
                            hero.spend(1f);
                        }
                    });
                    if(enemy.isAlive()){
                        Buff.affect(enemy, Roots.class,5);
                    }
                    Buff.affect(hero,Ninja_Energy.class).abilityUsed(this);
                }else if(Dungeon.level.water[hero.pos]){
                    if(hero.belongings.weapon==null){
                        if(Dungeon.level.distance(hero.pos,enemy.pos)>2){
                            GLog.w(Messages.get(MeleeWeapon.class, "ability_target_range"));
                            return;
                        }
                        hero.sprite.attack(enemy.pos, new Callback() {
                            @Override
                            public void call() {
                                AttackIndicator.target(enemy);
                                hero.attack(enemy, 1f, 0, Char.INFINITE_ACCURACY);
                                Invisibility.dispel();
                                hero.next();
                                hero.spend(1f);
                            }
                        });
                        if(enemy.isAlive()){
                            Buff.affect(enemy, Chill.class,5);
                        }
                    }else{
                        if(Dungeon.level.distance(hero.pos,enemy.pos)>hero.weaponReachForAbility()+1){
                            GLog.w(Messages.get(MeleeWeapon.class, "ability_target_range"));
                            return;
                        }
                        hero.sprite.attack(enemy.pos, new Callback() {
                            @Override
                            public void call() {
                                AttackIndicator.target(enemy);
                                hero.attack(enemy, 1f, 0, Char.INFINITE_ACCURACY);
                                Invisibility.dispel();
                                hero.next();
                                hero.spend(1f);
                            }
                        });
                        if(enemy.isAlive()){
                            Buff.affect(enemy, Chill.class,5);
                        }
                    }
                    Buff.affect(hero,Ninja_Energy.class).abilityUsed(this);
                }else{
                    if (!hero.canAttackWithAbility(enemy)){
                        GLog.w(Messages.get(MeleeWeapon.class, "ability_target_range"));
                        return;
                    }
                    hero.sprite.attack(enemy.pos, new Callback() {
                        @Override
                        public void call() {
                            AttackIndicator.target(enemy);
                            hero.attack(enemy, 0.8f, 0, Char.INFINITE_ACCURACY);
                            if (enemy.isAlive()){
                                hero.sprite.attack(enemy.pos, new Callback() {
                                    @Override
                                    public void call() {
                                        hero.attack(enemy, .8f, 0, Char.INFINITE_ACCURACY);
                                        Invisibility.dispel();
                                        hero.next();
                                    }
                                });
                            } else {
                                Invisibility.dispel();
                                hero.next();

                            }
                            hero.spend(1f);
                        }
                    });
                    if(enemy.isAlive()){
                        Buff.affect(enemy, Vertigo.class,5);
                    }
                    Buff.affect(hero, Ninja_Energy.class).abilityUsed(this);

                }
            }
        }

        public static class Throw extends NinjaAbility {
            // These clouds have explicit per-cell player provenance, including
            // propagation, native effects and save/restore. Never silently
            // replace an unported boss hazard by another gas or drop it.
            private static boolean coopGasType(Class<? extends Blob> type){
                return type==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard.class
                        ||type==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ConfusionGas.class
                        ||type==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CursedFlame.class
                        ||type==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing.class
                        ||type==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno.class
                        ||type==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas.class
                        ||type==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Regrowth.class
                        ||type==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen.class
                        ||type==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas.class
                        ||type==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud.class
                        ||type==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas.class;
            }
            public static boolean coopGasSafe(Hero owner){
                if(owner==null)return false;
                Gas_Storage gas=owner.buff(Gas_Storage.class);
                if(gas!=null)for(Class<? extends Blob> type:gas.blobs.keySet())if(!coopGasType(type))return false;
                return true;
            }
            /** Transported's existing radius-one capture is atomic: if it
             * would store an unaudited type, reject instead of silently omit it. */
            public static boolean coopCaptureAllowed(Hero owner){
                if(owner==null||Dungeon.level==null)return false;
                int rank=owner.pointsInTalent(Talent.USE_ENVIRONMENT);
                // Legacy stored gas still collects at rank one, if a legal
                // talent replacement lowered the original rank after capture.
                if(rank==0||rank==1&&owner.buff(Gas_Storage.class)==null)return true;
                for(Class<?> type:new BlobImmunity().immunities()){
                    if(type==Fire.class||type==Electricity.class)continue;
                    Blob blob=Dungeon.level.blobs.get(type);
                    if(blob==null||blob.volume<=0||coopGasType(blob.getClass()))continue;
                    for(int offset:PathFinder.NEIGHBOURS9){
                        int cell=owner.pos+offset;
                        if(cell>=0&&cell<Dungeon.level.length()&&(cell==owner.pos||!Dungeon.level.solid[cell])&&blob.get(cell))return false;
                    }
                }
                return true;
            }
            public static boolean coopPrepared(Hero owner){
                return Transported.coopMode(owner)>=0&&owner.buff(Throw_Skill.class)!=null;
            }
            public static boolean coopAvailable(Hero owner){
                CoopParty party=CoopParty.active();
                return owner!=null&&party!=null&&party.contains(owner)&&party.mayGroundThrow(owner)
                        &&Dungeon.branch==0&&Transported.coopMode(owner)>=0&&owner.paralysed==0
                        &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(owner)
                        &&owner.buff(Throw_Skill.class)==null&&coopGasSafe(owner)
                        &&new Throw().usable(owner.buff(Ninja_Energy.class));
            }
            public static boolean coopCanPrepare(Hero owner,int cell,int expectedMode){
                return cell==-1&&coopAvailable(owner)&&Transported.coopMode(owner)==expectedMode;
            }
            public static boolean coopPrepare(Hero owner,int cell,int expectedMode){
                if(!Actor.isCurrentActor(owner)||!coopCanPrepare(owner,cell,expectedMode))return false;
                Buff.affect(owner,Throw_Skill.class);
                owner.buff(Ninja_Energy.class).abilityUsed(new Throw());
                owner.commitCoopInstantAction();
                return true;
            }
            /** The audited ordinary ranged entrances may carry the native
             * one-use marker. A stale or unported marker cannot silently vanish. */
            public static boolean coopProjectileAllowed(Hero owner){
                return owner!=null&&(owner.buff(Throw_Skill.class)==null||coopPrepared(owner)&&coopGasSafe(owner));
            }
            private static void releaseGas(Hero owner,int cell,int amount){
                Gas_Storage gas=owner.buff(Gas_Storage.class);
                if(gas==null)return;
                if(!coopGasSafe(owner))throw new IllegalStateException("Unported Ninja gas release");
                for(Class<? extends Blob> type:gas.blobs.keySet()){
                    Blob seeded;
                    if(type==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard.class)
                        seeded=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard.seedFromCast(cell,amount,owner);
                    else if(type==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ConfusionGas.class)
                        seeded=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ConfusionGas.seedFromCast(cell,amount,owner);
                    else if(type==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CursedFlame.class)
                        seeded=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CursedFlame.seedFromCast(cell,amount,owner);
                    else if(type==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing.class)
                        seeded=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing.seedFromCast(cell,amount,owner);
                    else if(type==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno.class)
                        seeded=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno.seedFromCast(cell,amount,owner);
                    else if(type==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas.class)
                        seeded=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas.seedFromCast(cell,amount,owner);
                    else if(type==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Regrowth.class)
                        seeded=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Regrowth.seedFromCast(cell,amount,owner);
                    else if(type==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen.class)
                        seeded=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen.seedFromCast(cell,amount,owner);
                    else if(type==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas.class)
                        seeded=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas.seedFromCast(cell,amount,owner);
                    else if(type==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud.class)
                        seeded=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud.seedFromCast(cell,amount,owner);
                    else if(type==com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas.class)
                        seeded=com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas.seedFromCast(cell,amount,owner);
                    else throw new IllegalStateException("Unported Ninja gas release");
                    GameScene.add(seeded);
                }
                gas.detach();
            }
            private static void moveWater(Hero owner,int destination){
                int water=0;
                for(int offset:PathFinder.NEIGHBOURS9){
                    int cell=owner.pos+offset;
                    if(Dungeon.level.insideMap(cell)&&Dungeon.level.water[cell]){
                        water++;
                        Dungeon.level.set(cell,Terrain.EMPTY);
                        GameScene.updateMap(cell);
                    }
                }
                for(int offset:PathFinder.NEIGHBOURS9){
                    int cell=destination+offset;
                    if(water>0&&Dungeon.level.insideMap(cell)&&!Dungeon.level.water[cell]){
                        water--; // Native Throw_Water consumes an attempted destination cell.
                        Dungeon.level.setCellToWater(true,cell);
                    }
                }
            }
            /** Native onAttackProc is before the final health deduction; only
             * a target still alive at that original hook receives the effect. */
            public static void coopHit(Hero owner,Char target,int damage){
                CoopParty party=CoopParty.active();
                if(party==null||!Actor.isCurrentActor(owner)||!coopPrepared(owner)||!coopGasSafe(owner)
                        ||party.incapacitated(owner)||target==null||!target.isAlive()||party.incapacitated(target)
                        ||!CoopParty.attackTarget(owner,target)||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(target))return;
                int mode=Transported.coopMode(owner);
                owner.buff(Throw_Skill.class).detach();
                releaseGas(owner,target.pos,30);
                if(mode==Transported.GRASS){
                    com.shatteredpixel.shatteredpixeldungeon.plants.Plant plant=Reflection.newInstance(Random.element(
                            com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow.harmfulPlantPool()));
                    plant.pos=target.pos;
                    plant.activateFromNinjaThrow(target,owner);
                }else if(mode==Transported.WATER){
                    moveWater(owner,target.pos);
                }else{
                    Buff.affect(target,Cripple.class,5);
                    Buff.affect(target,Bleeding.class).setFromCast(damage*.5f,Throw.class,owner);
                }
            }
            /** Called only after authority has committed the projectile
             * resource, never from attack delay, preview or aiming queries. */
            public static void coopEmptyImpact(Hero owner,int cell){
                if(CoopParty.active()==null||!Actor.isCurrentActor(owner)||!coopPrepared(owner)
                        ||!coopGasSafe(owner)||Transported.coopMode(owner)!=Transported.WATER
                        ||!Dungeon.level.insideMap(cell))return;
                owner.buff(Throw_Skill.class).detach();
                releaseGas(owner,cell,10);
                moveWater(owner,cell);
            }



            @Override
            public int energyCost(Ninja_Energy buff) {
                if(buff.target instanceof Hero){
                    if(((Hero)buff.target).pointsInTalent(Talent.MIND_WATER)>1){
                        return 1;
                    }
                }
                return 2;
            }
            @Override
            public boolean usable(Ninja_Energy buff) {
                return super.usable(buff);
            }
            @Override
            public void doAbility(Hero hero, Integer target) {
                if(hero.buff(Throw_Skill.class)==null){
                    Buff.affect(hero,Throw_Skill.class);
                    Buff.affect(hero, Ninja_Energy.class).abilityUsed(this);
                }else{
                    GLog.w(Messages.get(this,"hive_throw"));
                }

            }
        }

    }

    public static class WaterSmooth extends FlavourBuff {
        public int icon() { return BuffIndicator.WATER_SMOOTH; }
        @Override
        public float iconFadePercent() {
            return Math.max(0, (10 - visualcooldown()) / 10);
        }
    };

    public static class Throw_Skill extends Buff {

        {
            type = buffType.POSITIVE;
        }
        @Override
        public int icon() {
            return BuffIndicator.THROW_SKILL;
        }
        @Override
        public String iconTextDisplay() {
            return Integer.toString(left);
        }
        @Override
        public String desc() {
            return Messages.get(this, "desc");
        }
        public int left;
        public void set(int shots){
            left = Math.max(left, shots);
        }
    }

    public static class Gas_Storage extends Buff {

        {
            type = buffType.POSITIVE;
        }
        public HashMap<Class<? extends Blob>,Blob> blobs=new HashMap<Class<? extends Blob>,Blob>();
        public void tintIcon(Image icon) { icon.hardlight(0f, 0.6f, 0f); }
        @Override
        public int icon() {
            return BuffIndicator.DAZE;
        }
        @Override
        public String iconTextDisplay() {
            return Integer.toString(left);
        }
        @Override
        public String desc() {
            return Messages.get(this, "desc");
        }
        public int left;
        public static String BLOBS = "blobs";
        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put(BLOBS,blobs.values());
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            Collection<Bundlable> collection = bundle.getCollection( BLOBS );
            for (Bundlable b : collection) {
                Blob blob = (Blob)b;
                blobs.put( blob.getClass(), blob );
            }
        }
    }
}

