/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2025 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.items.wands;

import com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ConfusionGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Regrowth;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChaosMagicFury;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GravityChaosTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeroDisguise;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hex;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Levitation;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SuperNovaTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TimeStasis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldenMimic;
import com.shatteredpixel.shatteredpixeldungeon.items.GenerationPlan;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Piranha;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.PitfallParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.PoisonParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfChallenge;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.WondrousResin;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.BurningTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.CursingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.FlockTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GeyserTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ShockingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.SummoningTrap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ConeAOE;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ShadowCaster;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.TargetHealthIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.io.IOException;
import java.util.ArrayList;

//helper class to contain all the cursed wand zapping logic, so the main wand class doesn't get huge.
public class CursedWand {

	/** Additional effects must not switch floors, exit the game, or open input dialogs. */
	public static void additionalChaosEffect(Char user, int targetCell) {
		if (Dungeon.hero == null || Dungeon.level == null || user == null
				|| !user.isAlive() || targetCell < 0 || targetCell >= Dungeon.level.length()) return;
        CoopParty party = CoopParty.active();
        if (party == null && (user.sprite == null || user.sprite.parent == null)) return;
        if (party != null && !ChaosMagicFury.resolvingFor(user)) return;
		Ballistica bolt = new Ballistica(user.pos, targetCell, Ballistica.MAGIC_BOLT);
		CursedEffect effect;
		do {
            // Keep native null-origin eligibility, full categories and rejection
            // sampling. No reroll into the reviewed physical-wand subset.
			effect = randomValidEffect(null, user, bolt, false,
                    party != null && user instanceof Hero ? ((Hero) user).randomMode : Dungeon.hero.randomMode);
		} while (effect instanceof AbortRetryFail || effect instanceof InterFloorTeleport);
        if (party == null) effect.effect(null, user, bolt, false);
        else applyCoopAdditionalChaos(effect, user, bolt, party);
	}

    /** Reviewed null-origin effects. The Tower entry gate remains closed
     * until every valid native selection is implemented, including the
     * mob-caster cases. Abort explicitly on an unadapted selection rather
     * than silently deleting a curse or narrowing its native probabilities. */
    private static void applyCoopAdditionalChaos(CursedEffect effect, Char user, Ballistica bolt, CoopParty party) {
        Char target = Actor.findChar(bolt.collisionPos);
        if (effect instanceof MassInvuln) {
            for (Char ch : Actor.chars()) if (ch.isAlive() && !party.incapacitated(ch)) {
                Buff.affect(ch, Invulnerability.class, 10f);
                Buff.affect(ch, Bless.class, Bless.DURATION);
            }
            GLog.p(Messages.get(CursedWand.class,"mass_invuln"));
        } else if (effect instanceof Levitate) {
            // Original effect is purely native status application (no proc,
            // energy credit, charges or animation dependency for null origin).
            Char recipient = target != null && !target.flying && !Char.hasProp(target, Char.Property.IMMOVABLE)
                    ? target : user;
            if (recipient.isAlive() && !party.incapacitated(recipient))
                effect.effect(null,user,bolt,false);
        } else if (effect instanceof HealthTransfer) {
            if (target == null) throw new IllegalStateException("Invalid health-transfer selection");
            int damage = Dungeon.scalingDepth()*2;
            boolean harmTarget = Random.Int(2)==0;
            Char toHeal = harmTarget ? user : target, toDamage = harmTarget ? target : user;
            // The original heal is fixed (not damage-derived). Native heal and
            // damage already enforce incapacitation, mitigation and War protection.
            toHeal.heal(damage/2,false);
            CursedWand source = new CursedWand();
            party.combatStats().withActorEffect(user,toDamage,source,()->toDamage.damage(damage,source,DamageTag.MAGICAL));
        } else if (effect instanceof Alarm) {
            // Do not filter by faction: original beckons every native mob.
            for (Mob mob : new ArrayList<>(Dungeon.level.mobs)) mob.beckon(user.pos);
        } else if (effect instanceof SelfOoze) {
            // Original radius-two passable propagation around the actual
            // caster, including self, not a radius around the impact.
            PathFinder.buildDistanceMap(user.pos,BArray.not(Dungeon.level.solid,null),2);
            ArrayList<Char> victims=new ArrayList<>();
            for(int i=0;i<PathFinder.distance.length;i++)if(PathFinder.distance[i]<Integer.MAX_VALUE){
                Char ch=Actor.findChar(i);
                if(ch!=null)victims.add(ch);
            }
            for(Char ch:victims){
                Char accountable=party.combatStats().originFor(ch,user);
                if(ch.isAlive()&&!party.incapacitated(ch)&&!party.blocksFriendlyEffect(accountable,ch)
                        &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(ch)){
                    Ooze ooze=Buff.affect(ch,Ooze.class);
                    if(ooze.target==ch)ooze.setFromFury(Ooze.DURATION,user);
                    party.noteFriendlyAction(accountable,ch);
                }
            }
        } else if (effect instanceof BurnAndFreeze) {
            // Original single coin: apply the burning recipient first, then
            // the freezing recipient. A blocked target does not reroll.
            boolean burnTarget=Random.Int(2)==0;
            Char burn=burnTarget?target:user,freeze=burnTarget?user:target;
            boolean burnAllowed=coopFuryRecipient(party,user,burn),freezeAllowed=coopFuryRecipient(party,user,freeze);
            // Preserve the entire native inventory draw. An unreviewed
            // candidate is an explicit Tower gate blocker, not filtered out.
            if(freezeAllowed&&!Frost.coopFuryFreezeAllowed(freeze,user))
                throw new IllegalStateException("Unadapted native Tower Fury Frost inventory");
            if(burnAllowed){
                Buff.affect(burn,Burning.class).reigniteFromFury(burn,user);
                party.noteFriendlyAction(party.combatStats().originFor(burn,user),burn);
            }
            if(freezeAllowed){
                Frost.applyFromFury(freeze,user,Frost.DURATION);
                party.noteFriendlyAction(party.combatStats().originFor(freeze,user),freeze);
            }
        } else if (effect instanceof RandomTeleport) {
            // Preserve the original collision-target versus caster coin flip.
            // A blocked displacement does not select a different recipient.
            if(target!=null&&!Char.hasProp(target,Char.Property.IMMOVABLE)&&Random.Int(2)==0)
                ScrollOfTeleportation.teleportFuryForCoop(user,target);
            else if(!Char.hasProp(user,Char.Property.IMMOVABLE))
                ScrollOfTeleportation.teleportFuryForCoop(user,user);
        } else {
            throw new IllegalStateException("Unadapted native Tower Fury selection: " + effect.getClass().getSimpleName());
        }
    }

    private static boolean coopFuryRecipient(CoopParty party,Char caster,Char target){
        return target!=null&&target.isAlive()&&!party.incapacitated(target)
                &&!party.blocksFriendlyEffect(party.combatStats().originFor(target,caster),target)
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(target);
    }

	public static void cursedZap(final Item origin, final Char user, final Ballistica bolt, final Callback afterZap){

		boolean positiveOnly = user == Dungeon.hero && Random.Float() < WondrousResin.positiveCurseEffectChance();
		CursedEffect effect = randomValidEffect(origin, user, bolt, positiveOnly);

		effect.FX(origin, user, bolt, new Callback() {
			@Override
			public void call() {
				effect.effect(origin, user, bolt, positiveOnly);
				afterZap.call();
			}
		});
	}

	public static void tryForWandProc( Char target, Item origin ){
		if (target != null && target != Dungeon.hero && origin instanceof Wand){
			Wand.wandProc(target, origin.buffedLvl(), 1);
		}
	}

    /** Native curses admitted to headless play, not the whole single-player table.
     * Preserve original relative rarity weights among available categories;
     * select uniformly among valid admitted effects within that category.
     * Empty categories are omitted; random-mode still selects uniformly. */
    static CursedEffect randomCoopEffect(Item origin, Hero owner, Ballistica bolt) {
        ArrayList<ArrayList<CursedEffect>> categories = new ArrayList<>();
        categories.add(COMMON_EFFECTS);categories.add(UNCOMMON_EFFECTS);
        categories.add(RARE_EFFECTS);categories.add(VERY_RARE_EFFECTS);
        ArrayList<ArrayList<CursedEffect>> admitted = new ArrayList<>();
        ArrayList<CursedEffect> all = new ArrayList<>();
        float[] weights = new float[EFFECT_CAT_CHANCES.length];
        Char target=Actor.findChar(bolt.collisionPos);
        for(int i=0;i<categories.size();i++){
            ArrayList<CursedEffect> valid=new ArrayList<>();
            for(CursedEffect effect:categories.get(i)){
                boolean safe=effect instanceof Bubbles||effect instanceof SelfOoze
                    ||effect instanceof HealthTransfer||effect instanceof Levitate
                    ||effect instanceof Alarm||effect instanceof MassInvuln
                    ||effect instanceof RandomTeleport||effect instanceof Geyser||effect instanceof LightningBolt
                    ||effect instanceof RandomGas||effect instanceof FireBall
                    ||effect instanceof SpawnRegrowth&&target!=null
                    ||effect instanceof SummonSheep&&FlockTrap.coopCastAllowed(bolt.collisionPos)
                    ||effect instanceof ConeOfColors&&ConeOfColors.coopAllowed(owner,bolt)
                    ||effect instanceof SheepPolymorph&&SheepPolymorph.coopAllowed(target)
                    ||effect instanceof SummonMonsters&&SummoningTrap.coopCastAllowed(bolt.collisionPos)
                    ||effect instanceof Explosion&&Bomb.coopBlastAllowed(bolt.collisionPos)
                    ||effect instanceof BurnAndFreeze&&coopFreezeSafe(owner)&&coopFreezeSafe(target);
                if(safe&&effect.valid(origin,owner,bolt,false))valid.add(effect);
            }
            admitted.add(valid);all.addAll(valid);
            if(!valid.isEmpty())weights[i]=EFFECT_CAT_CHANCES[i];
        }
        return owner.randomMode?Random.element(all):Random.element(admitted.get(Random.chances(weights)));
    }

    // Native Frost may shatter an unidentified potion as a side effect. Such
    // item shattering has not been audited for every potion in this authority.
    private static boolean coopFreezeSafe(Char ch) {
        if(ch instanceof Hero)for(Item item:((Hero)ch).belongings.backpack.items)
            if(!item.unique&&(item instanceof Potion||item instanceof MysteryMeat))return false;
        if(ch instanceof Thief){
            Item held=((Thief)ch).item;
            if(held!=null&&!held.unique&&(held instanceof Potion||held instanceof MysteryMeat))return false;
        }
        return true;
    }

    static int[] zapForCoop(Wand origin, Hero owner, Ballistica bolt) {
        // Wondrous Resin is intentionally rejected by the physical wand
        // validator; positive-only and additional chaos cannot enter this path.
        CursedEffect effect=randomCoopEffect(origin,owner,bolt);
        if(effect instanceof ConeOfColors){
            ConeAOE cone=ConeOfColors.geometry(bolt);
            int[] trace=origin.coopConeTrace(cone);
            ConeOfColors.coopEffect(origin,owner,bolt,cone);
            return trace;
        }
        int[] trace=origin.coopPathTrace(bolt,bolt.dist);
        effect.effect(origin,owner,bolt,false);
        return trace;
    }

    private static boolean cooperativePhysical(Item origin,Char user){
        return user instanceof Hero&&origin instanceof Wand&&((Wand)origin).cooperativePhysicalCast();
    }

    private static void tryCoopWandProc(Char target,Item origin,Hero owner){
        // The original cursed effects call the static proc, not ordinary
        // DamageWand talent effects. Preserve that distinction per actual owner.
        if(target!=null&&target!=owner&&origin instanceof Wand)
            Wand.wandProc(owner,target,origin.buffedLvl(),1);
    }

    private static boolean elementalWondrousOwner(Hero owner){
        CoopParty party=CoopParty.active();
        if(party==null||owner==null||!party.contains(owner)||party.incapacitated(owner)
                ||!(owner.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike)
                ||!(owner.belongings.weapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Rapier))return false;
        Weapon weapon=(Weapon)owner.belongings.weapon();
        return party.ownerOf(weapon)==owner&&owner.belongings.weapon==weapon
                &&weapon.enchantment instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wondrous;
    }

    /** Keep the original null-origin category and validity rejection.
     * Unadapted native selections must fail before any irreversible action,
     * never be resampled into a narrowed physical-wand subset. */
    public static boolean canPreviewElementalWondrous(Hero owner,Char victim,float power){
        if(!elementalWondrousOwner(owner))return false;
        if(victim!=null&&(!victim.isAlive()||CoopParty.active().incapacitated(victim)
                ||!CoopParty.attackTarget(owner,victim)||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(victim)))return false;
        return Random.previewCoopBase(()->{
            boolean positive=Random.Float()<WondrousResin.positiveCurseEffectChance(owner);
            if(victim==null||Random.Float()>=power/2f)return true;
            Ballistica bolt=new Ballistica(owner.pos,victim.pos,Ballistica.STOP_TARGET);
            if(Actor.findChar(bolt.collisionPos)!=victim)return false;
            CursedEffect effect=randomValidEffect(null,owner,bolt,positive,owner.randomMode);
            return supportedElementalWondrous(owner,effect,positive,bolt);
        });
    }

    private static boolean supportedElementalWondrous(Hero owner,CursedEffect effect,boolean positive,Ballistica bolt){
        // These are the same native blast and neutral flock pressure
        // callbacks already audited for ordinary cooperative casts. Null
        // origin selects exactly this native effect, without wand proc.
        if(effect instanceof RandomTransmogrify)return positive&&com.shatteredpixel.shatteredpixeldungeon.actors.CoopMetamorph.canOpenWondrous(owner);
        if(effect instanceof Explosion)return Bomb.coopBlastAllowed(bolt.collisionPos);
        if(effect instanceof SummonSheep)return FlockTrap.coopCastAllowed(bolt.collisionPos);
        if(effect instanceof RandomAreaEffect)return Random.previewCoopBase(()->elementalTrapAreaAllowed(owner,bolt.collisionPos,Random.Int(3)));
        if(effect instanceof RandomPlant)return elementalPlantAllowed(bolt.collisionPos);
        if(effect instanceof SinkHole)return PitfallTrap.coopSinkholeAllowed(owner);
        if(effect instanceof ForestFire)return Random.previewCoopBase(()->elementalForestAllowed(owner,positive));
        if(effect instanceof SpawnGoldenMimic)return elementalGoldenAllowed(bolt.collisionPos);
        if(effect instanceof GravityChaos)return GravityChaosTracker.coopCanArm(owner,positive);
        if(effect instanceof SuperNova)return SuperNovaTracker.coopCanArm(owner,bolt.collisionPos,positive);
        if(effect instanceof Petrify)return owner.buff(TimeStasis.class)==null&&!owner.isImmune(TimeStasis.class);
        if(effect instanceof InterFloorTeleport)return Random.previewCoopBase(()->{
            int target=elementalInterFloorDepth(owner,positive);
            return target<0||CoopParty.active().canOpenWondrousReturn(owner,target);
        });
        if(effect instanceof SummonMonsters)return positive?ScrollOfMirrorImage.coopCurseImagesAllowed(bolt.collisionPos)
                :SummoningTrap.coopCastAllowed(bolt.collisionPos);
        if(effect instanceof LightningBolt||effect instanceof HeroShapeShift||effect instanceof AbortRetryFail)return true;
        if(effect instanceof CurseEquipment)return positive||CursingTrap.coopWondrousCurseAllowed(owner);
        if(effect instanceof Geyser)return elementalGeyserAllowed(owner,bolt.collisionPos);
        if(effect instanceof SheepPolymorph)return SheepPolymorph.coopAllowed(Actor.findChar(bolt.collisionPos));
        if(effect instanceof ConeOfColors)return elementalColorsAllowed(owner,Actor.findChar(bolt.collisionPos),positive);
        if(effect instanceof FireBall)return elementalFireBallAllowed(owner,bolt,positive);
        if(effect instanceof BurnAndFreeze){
            // Preview the actual next native coin in the isolated selection
            // stream. No live random draw or alternate pool is introduced.
            return Random.previewCoopBase(()->elementalTemperatureAllowed(owner,Actor.findChar(bolt.collisionPos),positive,Random.Int(2)==0));
        }
        return effect instanceof Bubbles||effect instanceof SpawnRegrowth||effect instanceof RandomGas
                ||effect instanceof RandomTeleport||effect instanceof SelfOoze||effect instanceof HealthTransfer
                ||effect instanceof Levitate||effect instanceof MassInvuln||effect instanceof Alarm
                ;
    }

    /** Validate the whole native adjacent spawn pool, not a narrowed pool.
     * Never settle a summon on an unreviewed pressure/reward cell. */
    private static boolean elementalGoldenAllowed(int center){
        if(!com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap.coopOrdinarySummonFloor()
                ||Dungeon.generationVersion<GenerationPlan.SHARED_RULES_VERSION
                ||!Dungeon.level.insideMap(center)||Actor.findChar(center)==null)return false;
        boolean any=false;
        for(int delta:PathFinder.NEIGHBOURS8){
            int cell=center+delta;
            if(Dungeon.level.passable[cell]&&Actor.findChar(cell)==null){
                if(!com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap.coopOrdinarySummonPressure(cell)
                        ||Dungeon.level.heaps.get(cell)!=null)return false;
                any=true;
            }
        }
        return any;
    }

    /** The original randomDestination(null) and continue coin, previewed
     * from the next genuine base RNG. Regrowth/Fire.seed and add do not
     * consume random. Positive original has no fire draws. */
    private static boolean elementalForestAllowed(Hero owner,boolean positive){
        if(!com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap.coopOrdinarySummonFloor())return false;
        ArrayList<Integer> seeds=new ArrayList<>();
        if(!positive){
            boolean passable=false;
            for(boolean cell:Dungeon.level.passable)if(cell){passable=true;break;}
            if(!passable)return false;
            do{seeds.add(Dungeon.level.randomDestination(null));}while(Random.Int(5)!=0);
        }
        return com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike.coopForestDomainAllowed(owner,seeds);
    }

    /** The exact native weighted earlier-floor draw, owner-explicit. -1
     * preserves genuine same-floor branches. Never narrow the draw by
     * cooperative destination safety or visited-floor status. */
    private static int elementalInterFloorDepth(Hero owner,boolean positive){
        if(positive||Dungeon.depth<=1||!Dungeon.returnTeleportLocationAllowed(Dungeon.depth,Dungeon.branch)
                ||!Dungeon.interfloorTeleportAllowed()||!Dungeon.returnTeleportPositionAllowed(owner.pos))return -1;
        float[] depths=new float[Dungeon.depth-1];
        int start=Math.max(1,Dungeon.depth-10);
        for(int i=start;i<Dungeon.depth;i++)if(Dungeon.returnTeleportLocationAllowed(i,Dungeon.branch))depths[i-1]=i-start+1;
        int index=Random.chances(depths);
        return index<0?-1:index+1;
    }

    private static boolean elementalTrapAreaAllowed(Hero owner,int center,int kind){
        Level floor=Dungeon.level;
        ArrayList<Integer> cells=new ArrayList<>();
        for(int delta:PathFinder.NEIGHBOURS9){
            int cell=center+delta;
            if(cell<0||cell>=floor.length())return false;
            if(!floor.solid[cell]){
                if(!floor.insideMap(cell))return false;
                cells.add(cell);
            }
        }
        switch(kind){
            case 0:return com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike.coopFireDomainAllowed(owner,cells);
            case 1:return com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike.coopColdDomainAllowed(owner,cells);
            case 2:return com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike.coopElectricDomainAllowed(owner,cells);
            default:return false;
        }
    }

    /** The complete current native seed default pool is audited for ordinary
     * ground plants. The occupied target is not a Lotus pressure callback. */
    private static boolean elementalPlantAllowed(int cell){
        Level floor=Dungeon.level;
        if(!com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap.coopOrdinarySummonFloor()
                ||!com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap.coopOrdinarySummonPressure(cell)
                ||Dungeon.isChallenged(Challenges.NO_HERBALISM))return false;
        for(Char ch:Actor.chars())if(ch instanceof WandOfRegrowth.Lotus&&((WandOfRegrowth.Lotus)ch).inRange(cell))return false;
        // Fail closed if the default seed pool gains an unaudited class.
        for(Class<?> type:Generator.Category.SEED.classes)
            if(type!=com.shatteredpixel.shatteredpixeldungeon.plants.Rotberry.Seed.class
                    &&type!=com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Seed.class
                    &&type!=com.shatteredpixel.shatteredpixeldungeon.plants.Fadeleaf.Seed.class
                    &&type!=com.shatteredpixel.shatteredpixeldungeon.plants.Icecap.Seed.class
                    &&type!=com.shatteredpixel.shatteredpixeldungeon.plants.Firebloom.Seed.class
                    &&type!=com.shatteredpixel.shatteredpixeldungeon.plants.Sorrowmoss.Seed.class
                    &&type!=com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle.Seed.class
                    &&type!=com.shatteredpixel.shatteredpixeldungeon.plants.Blindweed.Seed.class
                    &&type!=com.shatteredpixel.shatteredpixeldungeon.plants.Stormvine.Seed.class
                    &&type!=com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot.Seed.class
                    &&type!=com.shatteredpixel.shatteredpixeldungeon.plants.Mageroyal.Seed.class
                    &&type!=com.shatteredpixel.shatteredpixeldungeon.plants.Starflower.Seed.class)return false;
        return true;
    }

    /** Before the native random direction and water conversion, validate
     * every possible radial landing. Ignore current movable character
     * obstructions: the neighboring pushes can vacate their cells first. */
    private static boolean elementalGeyserAllowed(Hero owner,int center){
        Level floor=Dungeon.level;CoopParty party=CoopParty.active();
        PathFinder.buildDistanceMap(center,BArray.not(floor.solid,null),2);
        // All radius-two conversion candidates, including those the random
        // water roll might leave dry. No unaudited trap/plant/transition.
        for(int i=0;i<floor.length();i++)if(PathFinder.distance[i]<Integer.MAX_VALUE){
            if(!floor.insideMap(i)||floor.pit[i]||floor.getTransition(i)!=null||floor.map[i]==Terrain.WELL
                    ||floor.plants.get(i)!=null||floor.traps.get(i)!=null&&floor.traps.get(i).active)return false;
        }
        for(int step:PathFinder.NEIGHBOURS9){
            int cell=center+step;Char ch=Actor.findChar(cell);
            if(ch==null||!ch.isAlive()||party.incapacitated(ch)||party.blocksFriendlyEffect(owner,ch)
                    ||ch.rooted||Char.hasProp(ch,Char.Property.IMMOVABLE))continue;
            if(step==0){
                for(int direction:PathFinder.NEIGHBOURS8){
                    int next=center+direction;
                    if(floor.insideMap(next)&&!WandOfBlastWave.coopElementalPathAllowed(ch,
                            new Ballistica(center,next,Ballistica.STOP_SOLID),2))return false;
                }
            }else{
                Ballistica ray=new Ballistica(center,cell,Ballistica.STOP_TARGET);
                if(!WandOfBlastWave.coopElementalPathAllowed(ch,new Ballistica(cell,
                        ray.path.get(ray.path.size()-1),Ballistica.STOP_SOLID),2))return false;
            }
        }
        return true;
    }

    /** Native fire may propagate along cardinal flammable neighbors. The
     * existing elemental hazard preflight includes that entire domain. */
    private static boolean elementalFireBallAllowed(Hero owner,Ballistica bolt,boolean positive){
        boolean[] fov=FireBall.domain(bolt);
        ArrayList<Integer> cells=new ArrayList<>();
        for(int i=0;i<fov.length;i++)if(fov[i]&&Dungeon.level.insideMap(i)&&!Dungeon.level.solid[i]){
            Char ch=Actor.findChar(i);
            // The original positive FireBall skips the entire allied
            // occupied cell, including its initial four-turn fire seed.
            if(positive&&ch!=null&&ch.alignment==Char.Alignment.ALLY)continue;
            cells.add(i);
        }
        return com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike.coopFireDomainAllowed(owner,cells);
    }

    private static boolean elementalTemperatureAllowed(Hero owner,Char victim,boolean positive,boolean burnTarget){
        CoopParty party=CoopParty.active();
        Char burn=burnTarget?victim:owner,freeze=burnTarget?owner:victim;
        if((!positive||burn!=owner)&&coopFuryRecipient(party,owner,burn)
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike.coopFireDomainAllowed(
                        owner,java.util.Collections.singleton(burn.pos)))return false;
        return (positive&&freeze==owner)||!coopFuryRecipient(party,owner,freeze)||freeze.buff(Frost.class)!=null
                ||freeze.isImmune(Frost.class)||Frost.coopInventoryFreezeAllowed(freeze,owner,true);
    }

    /** With no origin or graphical FX, the native five-color effect
     * affects only the actual collision target (never a second full cone).
     * Preview its real next damage/element rolls, not a preferred element. */
    private static boolean elementalColorsAllowed(Hero owner,Char victim,boolean positive){
        if((positive&&victim.alignment==Char.Alignment.ALLY)||!coopFuryRecipient(CoopParty.active(),owner,victim))return true;
        return Random.previewCoopBase(()->{
            Random.NormalIntRange(5+Dungeon.scalingDepth(),10+Dungeon.scalingDepth()*2);
            int element=Random.Int(5);
            if(element==0)return com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike.coopFireDomainAllowed(
                    owner,java.util.Collections.singleton(victim.pos));
            if(element==1)return victim.buff(Frost.class)!=null||victim.isImmune(Frost.class)
                    ||Frost.coopInventoryFreezeAllowed(victim,owner,true);
            return true;
        });
    }

    /** Actual original native selection and effect. This is null-origin
     * Crown magic, never a fabricated wand proc or another weapon attack. */
    public static boolean applyElementalWondrous(Hero owner,Char victim,boolean positive){
        if(!elementalWondrousOwner(owner)||!Actor.isCurrentActor(owner)||victim==null||!victim.isAlive()
                ||CoopParty.active().incapacitated(victim)||!CoopParty.attackTarget(owner,victim)
                ||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(victim))
            throw new IllegalStateException("Invalid elemental curse recipient");
        CoopParty party=CoopParty.active();
        Ballistica bolt=new Ballistica(owner.pos,victim.pos,Ballistica.STOP_TARGET);
        if(Actor.findChar(bolt.collisionPos)!=victim)
            throw new IllegalStateException("Unsettled elemental curse aim");
        CursedEffect effect=randomValidEffect(null,owner,bolt,positive,owner.randomMode);
        if(!supportedElementalWondrous(owner,effect,positive,bolt))
            throw new IllegalStateException("Unadapted elemental curse selection");
        return applySelectedWondrous(owner,victim,bolt,effect,positive,null);
    }

    private static boolean ownedPhysicalWondrousOrigin(Item origin,Char user){
        CoopParty party=CoopParty.active();
        return party!=null&&origin instanceof Weapon&&user instanceof Hero&&party.contains(user)
                &&party.ownerOf(origin)==user&&((Hero)user).belongings.contains(origin);
    }

    /** Native on-hit Wondrous uses its actual physical origin, not the
     * null-origin Crown pool. This callback is already inside a committed
     * normal strike: reject only the selected unaudited curse, explicitly,
     * without rerolling or altering its ordinary physical damage. */
    public static boolean applyWeaponWondrous(Weapon weapon,Hero owner,Char victim,boolean positive){
        CoopParty party=CoopParty.active();
        if(!ownedPhysicalWondrousOrigin(weapon,owner)||!Actor.isCurrentActor(owner)
                ||party.incapacitated(owner)||victim==null||!victim.isAlive()||party.incapacitated(victim)
                ||!CoopParty.attackTarget(owner,victim)||party.blocksFriendlyEffect(owner,victim)
                ||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(victim))return false;
        Ballistica bolt=new Ballistica(owner.pos,victim.pos,Ballistica.STOP_TARGET);
        if(Actor.findChar(bolt.collisionPos)!=victim)return false;
        CursedEffect effect=randomValidEffect(weapon,owner,bolt,positive,owner.randomMode);
        if(effect instanceof InterFloorTeleport&&!physicalWondrousLocalInterFloor(owner,positive))return false;
        if(effect instanceof RandomTransmogrify&&!positive){
            if(!physicalTransmogrifyAllowed(weapon,owner))return false;
        }else{
            // The already-tested non-Wand paths have no wand charge/proc.
            // Safe self/cosmetic effects are independent of the mob roster;
            // pressure and damaging callbacks retain the reviewed Crown
            // ordinary-floor/plain Rat interaction boundary.
            boolean self=effect instanceof Bubbles||effect instanceof HeroShapeShift
                    ||effect instanceof AbortRetryFail||effect instanceof Petrify
                    ||effect instanceof RandomTransmogrify||effect instanceof CurseEquipment;
            if(!self){
                if(!com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap.coopOrdinarySummonFloor())return false;
                // Local teleport and a levitation whose original receiver
                // is the caster never act on the other monsters. Keep the
                // existing destination/owner checks and earlier-floor ban.
                boolean ownerOnly=effect instanceof InterFloorTeleport
                        ||effect instanceof Levitate&&elementalLevitationRecipient(owner,victim,positive)==owner;
                if(effect instanceof SelfOoze){
                    // The original radius-two curse affects only actual
                    // eligible occupants. A distant unreviewed monster
                    // cannot cancel it; a near unreviewed recipient can.
                    if(!physicalWondrousOozeDomain(owner,positive))return false;
                }else if(effect instanceof HealthTransfer){
                    // Both original transfer directions can heal/damage the
                    // struck actor. Only the actually participating class
                    // matters, not the roster of distant monsters.
                    if(!reviewedPhysicalWondrousRecipient(party,victim))return false;
                    Char damage=Random.previewCoopBase(()->elementalHealthDamageRecipient(owner,victim,positive));
                    // A real linked damage recipient makes this more than
                    // the reviewed two-actor transfer. Keep fallback closed
                    // for a mixed or otherwise unaudited native damage graph.
                    if(damage.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifeLink.class)!=null){
                        for(Char ch:Actor.chars())if(ch.isAlive()&&!party.contains(ch)
                                &&ch.getClass()!=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat.class)return false;
                    }
                }else if(effect instanceof RandomTeleport){
                    // Preview the real native coin without advancing RNG.
                    // Self-displacement is independent of the struck class.
                    Char recipient=Random.previewCoopBase(()->elementalTeleportRecipient(owner,victim,positive));
                    if(recipient!=null&&!reviewedPhysicalWondrousRecipient(party,recipient))return false;
                }else if(!party.contains(victim)&&(effect instanceof RandomPlant||effect instanceof SummonSheep||effect instanceof SheepPolymorph)){
                    // These native placement/replacement callbacks have
                    // their own exact pressure, Lotus, and polymorph checks.
                    // Unrelated creatures cannot cancel them; keep the
                    // unreviewed physical contact recipient closed.
                    if(!reviewedPhysicalWondrousRecipient(party,victim))return false;
                }else if(!ownerOnly){
                    for(Char ch:Actor.chars())if(ch.isAlive()&&!party.contains(ch)
                            &&ch.getClass()!=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat.class)return false;
                }
            }
            if(!supportedElementalWondrous(owner,effect,positive,bolt))return false;
        }
        if(effect instanceof InterFloorTeleport){
            ScrollOfTeleportation.teleportBeaconForCoop(owner,owner);
            party.noteFriendlyAction(owner,victim);
            return true;
        }
        return applySelectedWondrous(owner,victim,bolt,effect,positive,weapon);
    }

    private static boolean reviewedPhysicalWondrousRecipient(CoopParty party,Char ch){
        Class<?> type=ch.getClass();
        return party.contains(ch)
                ||type==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Crab.class;
    }

    private static Char elementalHealthDamageRecipient(Hero owner,Char victim,boolean positive){
        return positive||Random.Int(2)==0?victim:owner;
    }

    private static Char elementalTeleportRecipient(Hero owner,Char victim,boolean positive){
        if(!Char.hasProp(victim,Char.Property.IMMOVABLE)&&(positive||Random.Int(2)==0))return victim;
        return !positive&&!Char.hasProp(owner,Char.Property.IMMOVABLE)?owner:null;
    }

    private static Char elementalLevitationRecipient(Hero owner,Char victim,boolean positive){
        return (!positive||victim instanceof Piranha)&&!victim.flying&&!Char.hasProp(victim,Char.Property.IMMOVABLE)
                ?victim:owner;
    }

    private static boolean elementalOozeRecipient(CoopParty party,Hero owner,Char ch,boolean positive){
        return ch!=null&&ch.isAlive()&&(!positive||ch.alignment!=Char.Alignment.ALLY)
                &&!party.incapacitated(ch)&&!party.blocksFriendlyEffect(owner,ch)
                &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(ch);
    }

    /** Exact original eligible cells and reviewed ordinary recipients.
     * Negative curse on an unaudited summon/special actor still refuses
     * the entire chosen dose, rather than selectively omitting an actor. */
    private static boolean physicalWondrousOozeDomain(Hero owner,boolean positive){
        CoopParty party=CoopParty.active();
        PathFinder.buildDistanceMap(owner.pos,BArray.not(Dungeon.level.solid,null),2);
        for(int i=0;i<PathFinder.distance.length;i++)if(PathFinder.distance[i]<Integer.MAX_VALUE){
            Char ch=Actor.findChar(i);
            if(elementalOozeRecipient(party,owner,ch,positive)&&!reviewedPhysicalWondrousRecipient(party,ch))return false;
        }
        return true;
    }

    /** A weapon enchantment is inside its physical ATTACK, not a paid
     * Crown action. Never issue the Crown's separately committed earlier
     * floor offer for a selected native earlier-floor weapon effect. */
    private static boolean physicalWondrousLocalInterFloor(Hero owner,boolean positive){
        if(positive||Dungeon.depth<=1||!Dungeon.returnTeleportLocationAllowed(Dungeon.depth,Dungeon.branch)
                ||!Dungeon.interfloorTeleportAllowed()||!Dungeon.returnTeleportPositionAllowed(owner.pos))return true;
        for(int depth=Math.max(1,Dungeon.depth-10);depth<Dungeon.depth;depth++)
            if(Dungeon.returnTeleportLocationAllowed(depth,Dungeon.branch))return false;
        return true;
    }

    /** Native transformation removes exactly the nonunique physical weapon.
     * A synthetic origin, foreign custody/extraction item, overridden
     * unequip/detach callback or special pressure cell is not an audited
     * custody transition. The old handle is invalidated before removal. */
    private static boolean physicalTransmogrifyAllowed(Weapon weapon,Hero owner){
        if(!ownedPhysicalWondrousOrigin(weapon,owner)||RandomTransmogrify.protectedOrigin(weapon)
                ||weapon.quantity()!=1||weapon.whaleOwner()!=0||weapon.isExtractionRaidLoot()
                ||owner.belongings.lostInventory()||Dungeon.generationVersion<GenerationPlan.SHARED_RULES_VERSION
                ||!com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap.coopOrdinarySummonFloor()
                ||!com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap.coopOrdinarySummonPressure(owner.pos)
                ||!(weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon))return false;
        com.shatteredpixel.shatteredpixeldungeon.items.Heap heap=Dungeon.level.heaps.get(owner.pos);
        if(heap!=null&&heap.type!=com.shatteredpixel.shatteredpixeldungeon.items.Heap.Type.HEAP)return false;
        // Only the original base equipment removal and base detach path
        // have been audited here. Never transform an active ability's
        // temporary weapon or a hidden embedded/secondary source.
        if(owner.belongings.abilityWeapon!=null||owner.belongings.thrownWeapon!=null
                ||owner.belongings.weapon!=weapon||!weapon.isEquipped(owner))return false;
        try{
            if(weapon.getClass().getMethod("doUnequip",Hero.class,boolean.class,boolean.class).getDeclaringClass()
                    !=com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon.class)return false;
            for(Class<?> type=weapon.getClass();type!=null;type=type.getSuperclass()){
                try{type.getDeclaredMethod("onDetach");return type==Item.class;}
                catch(NoSuchMethodException inherited){}
            }
        }catch(ReflectiveOperationException failure){return false;}
        return false;
    }

    private static void transformWeaponForCoop(Weapon weapon,Hero owner){
        CoopParty party=CoopParty.active();
        if(!physicalTransmogrifyAllowed(weapon,owner))throw new IllegalStateException("Unsettled physical metamorphosis");
        party.invalidateCoopItem(weapon);
        if(!weapon.doUnequipForTransformation(owner)||party.ownerOf(weapon)!=null||owner.belongings.contains(weapon))
            throw new IllegalStateException("Verified native weapon transformation did not release origin");
        Item result;
        GenerationPlan.Context context=GenerationPlan.Context.captureForActor(owner);
        do{
            result=Generator.randomCoopTransmogrifyReward(Random.oneOf(Generator.Category.WEAPON,
                    Generator.Category.ARMOR,Generator.Category.RING,Generator.Category.ARTIFACT),context);
        }while(result.cursed);
        if(result.isUpgradable())result.upgrade();
        result.cursed=result.cursedKnown=true;
        // Native blocked challenge items enter only a discarded dummy heap;
        // no sprite or synthetic substitute is needed on the authority.
        if(!Challenges.isItemBlocked(result)){
            com.shatteredpixel.shatteredpixeldungeon.items.Heap heap=Dungeon.level.drop(result,owner.pos);
            if(heap==null||!heap.items.contains(result))throw new IllegalStateException("Verified transformation reward did not land");
        }
        GLog.w(Messages.get(CursedWand.class,"transmogrify_other"));
    }

    private static boolean applySelectedWondrous(Hero owner,Char victim,Ballistica bolt,CursedEffect effect,boolean positive,Weapon physicalOrigin){
        CoopParty party=CoopParty.active();
        if(effect instanceof Bubbles){
            // Original occupied-cell bubbles are cosmetic; null origin
            // has no wand proc and does not press an occupied cell.
            return true;
        }else if(effect instanceof Explosion){
            if(!new Bomb.ConjuredBomb().explodeForCoop(owner,bolt.collisionPos))
                throw new IllegalStateException("Unsettled elemental curse explosion");
        }else if(effect instanceof RandomTransmogrify){
            if(!positive){
                if(physicalOrigin==null)throw new IllegalStateException("Invalid null-origin negative metamorph");
                transformWeaponForCoop(physicalOrigin,owner);
            }else if(!com.shatteredpixel.shatteredpixeldungeon.actors.CoopMetamorph.openWondrous(owner))
                throw new IllegalStateException("Unsettled original Wondrous metamorph");
        }else if(effect instanceof LightningBolt){
            // The native null-origin call has no Wand proc. The existing
            // authority implementation preserves the two neighborhoods,
            // positive recharge, original ally exclusion and damage tags.
            ((LightningBolt)effect).cooperativeEffect(null,owner,bolt,positive);
        }else if(effect instanceof SummonSheep){
            new FlockTrap().set(bolt.collisionPos).activate();
        }else if(effect instanceof RandomAreaEffect){
            int kind=Random.Int(3);
            if(!elementalTrapAreaAllowed(owner,bolt.collisionPos,kind))
                throw new IllegalStateException("Unsettled native area trap");
            switch(kind){
                case 0:{BurningTrap trap=new BurningTrap();trap.pos=bolt.collisionPos;trap.activateFromCursedCast(owner);break;}
                case 1:{ChillingTrap trap=new ChillingTrap();trap.pos=bolt.collisionPos;trap.activateFromCursedCast(owner);break;}
                case 2:{ShockingTrap trap=new ShockingTrap();trap.pos=bolt.collisionPos;trap.activateFromCursedCast(owner);break;}
            }
        }else if(effect instanceof SuperNova){
            SuperNovaTracker.armForCoop(owner,bolt.collisionPos,positive);
            if(positive)GLog.p(Messages.get(CursedWand.class,"supernova_positive"));
            else GLog.w(Messages.get(CursedWand.class,"supernova"));
        }else if(effect instanceof GravityChaos){
            // Real native interval/duration actor owned by this caster.
            GravityChaosTracker.armForCoop(owner,positive);
            Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
            if(positive)GLog.p(Messages.get(CursedWand.class,"gravity_positive"));
            else GLog.w(Messages.get(CursedWand.class,"gravity"));
        }else if(effect instanceof SpawnGoldenMimic){
            // Preserve the full original spawn pool, discarded prize draw,
            // positive Enthralled conversion and negative upgraded reward.
            // The headless authority registers the actual same native mob.
            ArrayList<Integer> candidates=new ArrayList<>();
            for(int delta:PathFinder.NEIGHBOURS8){
                int cell=bolt.collisionPos+delta;
                if(Dungeon.level.passable[cell]&&Actor.findChar(cell)==null)candidates.add(cell);
            }
            GenerationPlan.Context context=GenerationPlan.Context.captureForActor(owner);
            GoldenMimic mimic=Mimic.spawnCoopCursedGolden(Random.element(candidates),context,owner);
            mimic.stopHiding();
            mimic.alignment=Char.Alignment.ENEMY;
            mimic.items.clear();
            Dungeon.level.mobs.add(mimic);
            Actor.add(mimic);
            if(positive){
                Buff.affect(mimic,ScrollOfSirensSong.Enthralled.class);
                mimic.bindCoopCurseOwner(owner);
            }else{
                Item reward;
                do{
                    reward=Generator.randomCoopDefaultEquipment(Random.oneOf(Generator.Category.WEAPON,Generator.Category.ARMOR,
                            Generator.Category.RING,Generator.Category.WAND),context);
                }while(reward.level()<1);
                mimic.items.add(reward);
            }
            Dungeon.level.occupyCell(mimic);
            Sample.INSTANCE.play(Assets.Sounds.MIMIC,1,.85f);
        }else if(effect instanceof SinkHole){
            PitfallTrap.coopSinkhole(owner,positive);
        }else if(effect instanceof ForestFire){
            // Preserve every native 15-volume cell (including solids)
            // and each actual random 10-volume fire seed. Later hazard
            // evolution retains provenance and current friendly policy.
            for(int i=0;i<Dungeon.level.length();i++)GameScene.add(Regrowth.seedFromCast(i,15,owner));
            if(!positive){
                do{GameScene.add(Fire.seedFromCast(Dungeon.level.randomDestination(null),10,owner));}while(Random.Int(5)!=0);
            }
            Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
            GLog.p(Messages.get(CursedWand.class,"grass"));
            if(!positive)GLog.w(Messages.get(CursedWand.class,"fire"));
        }else if(effect instanceof Petrify){
            // TimeStasis is the actual native self effect, including the
            // original Hunger compensation, duration and damage immunity.
            // Its synchronous next() must not close the still-committing
            // Crown action before the single attack-delay debit.
            ((Petrify)effect).cooperativeEffect(owner);
        }else if(effect instanceof InterFloorTeleport){
            int target=elementalInterFloorDepth(owner,positive);
            if(target<0)ScrollOfTeleportation.teleportBeaconForCoop(owner,owner);
            else CoopParty.active().openWondrousReturn(owner,target);
        }else if(effect instanceof RandomPlant){
            // The native default seed roll, real couching and grass
            // conversion. Later ground pressure is environmental, not
            // fabricated caster-owned delayed damage.
            Plant.Seed seed=Generator.randomCoopDefaultSeed(owner.randomMode);
            if(!seed.ordinaryCoopSeed())throw new IllegalStateException("Unsettled native seed pool");
            Dungeon.level.plant(seed,bolt.collisionPos);
        }else if(effect instanceof SummonMonsters){
            if(positive)ScrollOfMirrorImage.spawnCoopCurseImages(owner,bolt.collisionPos);
            else new SummoningTrap().set(bolt.collisionPos).activate();
        }else if(effect instanceof HeroShapeShift){
            // Actual caster, native 1000-turn cosmetic transformation.
            effect.effect(null,owner,bolt,positive);
            return true;
        }else if(effect instanceof AbortRetryFail){
            // Explicit multiplayer adaptation of the cosmetic faux-crash
            // joke. The accepted native action obtains the normal authority
            // checkpoint; never save a solo game or exit a shared process.
            // Preserve the original non-English no-world-effect behavior.
            return true;
        }else if(effect instanceof SheepPolymorph){
            // Same original no-HP-damage native destroy and exact 10±2
            // neutral replacement as the audited physical spell.
            SheepPolymorph.replaceForCoop(victim);
        }else if(effect instanceof ConeOfColors){
            ConeOfColors.elementalEffect(owner,victim,positive);
        }else if(effect instanceof Geyser){
            // Null origin uses the actual hero as both the native cause
            // and authority caster; retain the native random direction.
            GeyserTrap geyser=new GeyserTrap();
            geyser.pos=bolt.collisionPos;geyser.source=physicalOrigin==null?owner:physicalOrigin;geyser.coopCaster=owner;
            geyser.activate();
        }else if(effect instanceof FireBall){
            ((FireBall)effect).elementalEffect(owner,bolt,positive);
        }else if(effect instanceof BurnAndFreeze){
            boolean burnTarget=Random.Int(2)==0;
            if(!elementalTemperatureAllowed(owner,victim,positive,burnTarget))
                throw new IllegalStateException("Unsettled elemental temperature effect");
            Char burn=burnTarget?victim:owner,freeze=burnTarget?owner:victim;
            if((!positive||burn!=owner)&&coopFuryRecipient(party,owner,burn)){
                Buff.affect(burn,Burning.class).reigniteFrom(burn,owner);
                party.noteFriendlyAction(owner,burn);
            }
            if((!positive||freeze!=owner)&&coopFuryRecipient(party,owner,freeze)){
                Frost.applyFromCoop(freeze,owner,Frost.DURATION,false);
                party.noteFriendlyAction(owner,freeze);
            }
        }else if(effect instanceof SpawnRegrowth){
            GameScene.add(Regrowth.seedFromCast(victim.pos,30,owner));
        }else if(effect instanceof RandomGas){
            switch(Random.Int(3)){
                default:case 0:GameScene.add(ConfusionGas.seedFromCast(victim.pos,800,owner));break;
                case 1:GameScene.add(ToxicGas.seedFromCast(victim.pos,500,owner));break;
                case 2:GameScene.add(ParalyticGas.seedFromCast(victim.pos,200,owner));break;
            }
        }else if(effect instanceof RandomTeleport){
            Char recipient=elementalTeleportRecipient(owner,victim,positive);
            if(recipient==victim)ScrollOfTeleportation.teleportDisplacedForCoop(owner,victim);
            else if(recipient==owner)ScrollOfTeleportation.teleportBeaconForCoop(owner,owner);
        }else if(effect instanceof SelfOoze){
            // Original radius-two domain around the caster; positive-only
            // excludes the complete allied faction, not only the owner.
            PathFinder.buildDistanceMap(owner.pos,BArray.not(Dungeon.level.solid,null),2);
            for(int i=0;i<PathFinder.distance.length;i++)if(PathFinder.distance[i]<Integer.MAX_VALUE){
                Char ch=Actor.findChar(i);
                if(elementalOozeRecipient(party,owner,ch,positive)){
                    Buff.affect(ch,Ooze.class).setFrom(Ooze.DURATION,owner);
                    party.noteFriendlyAction(owner,ch);
                }
            }
        }else if(effect instanceof HealthTransfer){
            // The original heal is a fixed native depth amount, independent
            // of the reciprocal recipient's actual mitigation or HP loss.
            int damage=Dungeon.scalingDepth()*2;
            Char toDamage=elementalHealthDamageRecipient(owner,victim,positive),toHeal=toDamage==victim?owner:victim;
            toHeal.heal(damage/2,false);
            CursedWand source=new CursedWand();
            party.combatStats().withActorEffect(owner,toDamage,source,()->toDamage.damage(damage,source,DamageTag.MAGICAL));
        }else if(effect instanceof Levitate){
            Char recipient=elementalLevitationRecipient(owner,victim,positive);
            if(!party.incapacitated(recipient))effect.effect(null,owner,bolt,positive);
        }else if(effect instanceof MassInvuln){
            for(Char ch:Actor.chars())if(ch.isAlive()&&!party.incapacitated(ch)){
                Buff.affect(ch,Invulnerability.class,10f);
                Buff.affect(ch,Bless.class,Bless.DURATION);
            }
            GLog.p(Messages.get(CursedWand.class,"mass_invuln"));
        }else if(effect instanceof Alarm){
            // Both native variants beckon every mob. The positive variant
            // creates the original personal ChallengeArena on its real caster.
            for(Mob mob:new ArrayList<>(Dungeon.level.mobs))if(mob.isAlive())mob.beckon(owner.pos);
            if(positive)Buff.affect(owner,ScrollOfChallenge.ChallengeArena.class).setup(owner.pos);
        }else if(effect instanceof CurseEquipment){
            if(positive)Buff.affect(victim,Hex.class,Hex.DURATION);
            else CursingTrap.coopWondrousCurse(owner);
        }
        party.noteFriendlyAction(owner,victim);
        return true;
    }


	//*** Cursed Effects ***

	public static abstract class CursedEffect {

		public boolean valid(Item origin, Char user, Ballistica bolt, boolean positiveOnly){
			return true;
		}

		public void FX(final Item origin, final Char user, final Ballistica bolt, final Callback callback){
			MagicMissile.boltFromChar(user.sprite.parent,
					MagicMissile.RAINBOW,
					user.sprite,
					bolt.collisionPos,
					callback);
			Sample.INSTANCE.play( Assets.Sounds.ZAP );
		}

		public abstract boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly);

	}

	// common/uncommon/rare/v.rare have a 60/30/9/1% chance respectively
	private static float[] EFFECT_CAT_CHANCES = new float[]{60, 30, 9, 1};

	public static CursedEffect randomEffect(){
		if (Dungeon.hero != null && Dungeon.hero.randomMode) {
			return Random.element(allEffects());
		}
		switch (Random.chances(EFFECT_CAT_CHANCES)){
			case 0: default:
				return randomCommonEffect();
			case 1:
				return randomUncommonEffect();
			case 2:
				return randomRareEffect();
			case 3:
				return randomVeryRareEffect();
		}
	}

	public static CursedEffect randomValidEffect(Item origin, Char user, Ballistica bolt, boolean positiveOnly){
        return randomValidEffect(origin,user,bolt,positiveOnly,Dungeon.hero != null && Dungeon.hero.randomMode);
    }

    private static CursedEffect randomValidEffect(Item origin, Char user, Ballistica bolt, boolean positiveOnly,
            boolean randomMode) {
		if (randomMode) {
			CursedEffect effect;
			do {
				effect = Random.element(allEffects());
			} while (!effect.valid(origin, user, bolt, positiveOnly));
			return effect;
		}
		switch (Random.chances(EFFECT_CAT_CHANCES)){
			case 0: default:
				return randomValidCommonEffect(origin, user, bolt, positiveOnly);
			case 1:
				return randomValidUncommonEffect(origin, user, bolt, positiveOnly);
			case 2:
				return randomValidRareEffect(origin, user, bolt, positiveOnly);
			case 3:
				return randomValidVeryRareEffect(origin, user, bolt, positiveOnly);
		}
	}

	private static ArrayList<CursedEffect> allEffects() {
		ArrayList<CursedEffect> effects = new ArrayList<>();
		effects.addAll(COMMON_EFFECTS);
		effects.addAll(UNCOMMON_EFFECTS);
		effects.addAll(RARE_EFFECTS);
		effects.addAll(VERY_RARE_EFFECTS);
		return effects;
	}

	//**********************
	//*** Common Effects ***
	//**********************

	private static ArrayList<CursedEffect> COMMON_EFFECTS = new ArrayList<>();
	static {
		COMMON_EFFECTS.add(new BurnAndFreeze());
		COMMON_EFFECTS.add(new SpawnRegrowth());
		COMMON_EFFECTS.add(new RandomTeleport());
		COMMON_EFFECTS.add(new RandomGas());
		COMMON_EFFECTS.add(new RandomAreaEffect());
		COMMON_EFFECTS.add(new Bubbles());
		COMMON_EFFECTS.add(new RandomWand());
		COMMON_EFFECTS.add(new SelfOoze());
	}

	public static CursedEffect randomCommonEffect(){
		return Random.element(COMMON_EFFECTS);
	}

	public static CursedEffect randomValidCommonEffect(Item origin, Char user, Ballistica bolt, boolean positiveOnly){
		CursedEffect effect;
		do {
			effect = Random.element(COMMON_EFFECTS);
		} while (!effect.valid(origin, user, bolt, positiveOnly));
		return effect;
	}

	public static class BurnAndFreeze extends CursedEffect {
		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			Char target = Actor.findChar(bolt.collisionPos);
            if(cooperativePhysical(origin,user)){
                if(Random.Int(2)==0){
                    if(target!=null)Buff.affect(target,Burning.class).reigniteFrom(target,user);
                    Buff.affect(user,Frost.class,Frost.DURATION);
                }else{
                    Buff.affect(user,Burning.class).reigniteFrom(user,user);
                    if(target!=null)Buff.affect(target,Frost.class,Frost.DURATION);
                }
                CoopParty.active().noteFriendlyAction(user,target);
                tryCoopWandProc(target,origin,(Hero)user);
                return true;
            }
			//doesn't affect caster if positive only
			if (Random.Int(2) == 0) {
				if (target != null) Buff.affect(target, Burning.class).reignite(target);
				if (!positiveOnly) Buff.affect(user, Frost.class, Frost.DURATION);
			} else {
				if (!positiveOnly)Buff.affect(user, Burning.class).reignite(user);
				if (target != null) Buff.affect(target, Frost.class, Frost.DURATION);
			}
			tryForWandProc(target, origin);
			return true;
		}
	}

	public static class SpawnRegrowth extends CursedEffect {
		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean postiveOnly) {
            if(cooperativePhysical(origin,user)){
                // The admitted physical curse requires an actual character,
                // so this native conditional ground press cannot trigger.
                Char target=Actor.findChar(bolt.collisionPos);
                GameScene.add(Regrowth.seedFromCast(bolt.collisionPos,30,(Hero)user));
                tryCoopWandProc(target,origin,(Hero)user);
                return true;
            }
			if (Actor.findChar(bolt.collisionPos) == null){
				Dungeon.level.pressCell(bolt.collisionPos);
			}
			GameScene.add( Blob.seed(bolt.collisionPos, 30, Regrowth.class));
			tryForWandProc(Actor.findChar(bolt.collisionPos), origin);
			return true;
		}
	}

	public static class RandomTeleport extends CursedEffect {
		@Override
		public boolean valid(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			Char target = Actor.findChar(bolt.collisionPos);
			if (positiveOnly && (target == null || Char.hasProp(target, Char.Property.IMMOVABLE))){
				return false;
			}
			return true;
		}

		//might be nice to have no fx if self teleports?

		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			Char target = Actor.findChar( bolt.collisionPos );
			//can only teleport target if positive only
			if (target != null && !Char.hasProp(target, Char.Property.IMMOVABLE) && (positiveOnly || Random.Int(2) == 0)){
                if(cooperativePhysical(origin,user)){
                    ScrollOfTeleportation.teleportDisplacedForCoop((Hero)user,target);
                    tryCoopWandProc(target,origin,(Hero)user);
                }else{
                    ScrollOfTeleportation.teleportChar(target);
                    tryForWandProc(target, origin);
                }
				return true;
			} else {
				if (positiveOnly || user == null || Char.hasProp(user, Char.Property.IMMOVABLE)){
					return false;
				} else {
                    if(cooperativePhysical(origin,user))
                        ScrollOfTeleportation.teleportBeaconForCoop((Hero)user,(Hero)user);
                    else ScrollOfTeleportation.teleportChar(user);
					return true;
				}
			}
		}
	}

	public static class RandomGas extends CursedEffect {
		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
            if(cooperativePhysical(origin,user)){
                Hero owner=(Hero)user;
                tryCoopWandProc(Actor.findChar(bolt.collisionPos),origin,owner);
                // The accepted cursed cast always targets a real character.
                // All three native rolls, volumes and diffusion timings survive.
                switch(Random.Int(3)){
                    default:case 0:GameScene.add(ConfusionGas.seedFromCast(bolt.collisionPos,800,owner));break;
                    case 1:GameScene.add(ToxicGas.seedFromCast(bolt.collisionPos,500,owner));break;
                    case 2:GameScene.add(ParalyticGas.seedFromCast(bolt.collisionPos,200,owner));break;
                }
                return true;
            }
			Sample.INSTANCE.play( Assets.Sounds.GAS );
			tryForWandProc(Actor.findChar(bolt.collisionPos), origin);
			if (Actor.findChar(bolt.collisionPos) == null){
				Dungeon.level.pressCell(bolt.collisionPos);
			}
			switch (Random.Int(3)) {
				case 0: default:
					GameScene.add( Blob.seed( bolt.collisionPos, 800, ConfusionGas.class ) );
					return true;
				case 1:
					GameScene.add( Blob.seed( bolt.collisionPos, 500, ToxicGas.class ) );
					return true;
				case 2:
					GameScene.add( Blob.seed( bolt.collisionPos, 200, ParalyticGas.class ) );
					return true;
			}
		}
	}

	public static class RandomAreaEffect extends CursedEffect {
		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			tryForWandProc(Actor.findChar(bolt.collisionPos), origin);
			if (Actor.findChar(bolt.collisionPos) == null){
				Dungeon.level.pressCell(bolt.collisionPos);
			}
			switch (Random.Int(3)) {
				case 0: default:
					new BurningTrap().set(bolt.collisionPos).activate();
					return true;
				case 1:
					new ChillingTrap().set(bolt.collisionPos).activate();
					return true;
				case 2:
					new ShockingTrap().set(bolt.collisionPos).activate();
					return true;
			}
		}
	}

	public static class Bubbles extends CursedEffect {

		@Override
		public void FX(Item origin, Char user, Ballistica bolt, Callback callback) {
			MagicMissile.boltFromChar(user.sprite.parent,
					MagicMissile.SPECK + Speck.BUBBLE,
					user.sprite,
					bolt.collisionPos,
					callback);
			Sample.INSTANCE.play( Assets.Sounds.ZAP );
		}

		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			if(cooperativePhysical(origin,user)){
                tryCoopWandProc(Actor.findChar(bolt.collisionPos),origin,(Hero)user);
                return true;
            }
            if (Actor.findChar(bolt.collisionPos) == null){
				Dungeon.level.pressCell(bolt.collisionPos);
			}
			tryForWandProc(Actor.findChar(bolt.collisionPos), origin);
			for (int i : PathFinder.NEIGHBOURS9){
				if (!Dungeon.level.solid[bolt.collisionPos+i]){
					CellEmitter.get(bolt.collisionPos+i).start(Speck.factory(Speck.BUBBLE), 0.25f, 40);
				}
			}
			return true;
		}
	}

	public static class RandomWand extends CursedEffect {

		private Wand wand;

		@Override
		public boolean valid(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			//we have this limit atm because some wands are coded to depend on their fx logic
			// and chaos elementals trigger the effect directly, with no FX first
			return super.valid(origin, user, bolt, positiveOnly) && origin instanceof Wand;
		}

		@Override
		public void FX(Item origin, Char user, Ballistica bolt, Callback callback) {
			if (wand == null){
				wand = (Wand)Generator.randomUsingDefaults(Generator.Category.WAND);
			}
			wand.fx(bolt, callback);
		}

		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			if (!(origin instanceof Wand)) return false;
			if (wand == null){
				wand = (Wand)Generator.randomUsingDefaults(Generator.Category.WAND);
			}
			if (origin instanceof Wand){
				wand.upgrade(origin.level());
			} else {
				wand.upgrade(Dungeon.scalingDepth()/5);
			}
			wand.levelKnown = false;
			wand.onZap(bolt);
			wand = null;
			return true;
		}
	}

	public static class SelfOoze extends CursedEffect{

		@Override
		public void FX(Item origin, Char user, Ballistica bolt, Callback callback) {
			callback.call(); //no fx
		}

		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
            CoopParty party=CoopParty.active();
            if(cooperativePhysical(origin,user)){
                PathFinder.buildDistanceMap(user.pos,BArray.not(Dungeon.level.solid,null),2);
                for(int i=0;i<PathFinder.distance.length;i++)if(PathFinder.distance[i]<Integer.MAX_VALUE){
                    Char ch=Actor.findChar(i);
                    if(ch!=null&&ch.isAlive()&&!party.incapacitated(ch)&&!party.blocksFriendlyEffect(user,ch)
                            &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(ch)){
                        Buff.affect(ch,Ooze.class).setFrom(Ooze.DURATION,(Hero)user);
                        party.noteFriendlyAction(user,ch);
                    }
                }
                return true;
            }
			PathFinder.buildDistanceMap(user.pos, BArray.not( Dungeon.level.solid, null ), 2 );
			for (int i = 0; i < PathFinder.distance.length; i++) {
				if (PathFinder.distance[i] < Integer.MAX_VALUE) {
					Splash.at( i, 0x000000, 5);
					Char ch = Actor.findChar(  i );
					//does not harm hero or allies when positive only
					if (ch != null && (!positiveOnly || ch.alignment != Char.Alignment.ALLY)){
						Buff.affect(ch, Ooze.class).set( Ooze.DURATION );
					}
				}
			}
			Sample.INSTANCE.play(Assets.Sounds.SHATTER);
			return true;
		}
	}

	//************************
	//*** Uncommon Effects ***
	//************************

	private static ArrayList<CursedEffect> UNCOMMON_EFFECTS = new ArrayList<>();
	static {
		UNCOMMON_EFFECTS.add(new RandomPlant());
		UNCOMMON_EFFECTS.add(new HealthTransfer());
		UNCOMMON_EFFECTS.add(new Explosion());
		UNCOMMON_EFFECTS.add(new LightningBolt());
		UNCOMMON_EFFECTS.add(new Geyser());
		UNCOMMON_EFFECTS.add(new SummonSheep());
		UNCOMMON_EFFECTS.add(new Levitate());
		UNCOMMON_EFFECTS.add(new Alarm());
	}

	public static CursedEffect randomUncommonEffect(){
		return Random.element(UNCOMMON_EFFECTS);
	}

	public static CursedEffect randomValidUncommonEffect(Item origin, Char user, Ballistica bolt, boolean positiveOnly){
		CursedEffect effect;
		do {
			effect = Random.element(UNCOMMON_EFFECTS);
		} while (!effect.valid(origin, user, bolt, positiveOnly));
		return effect;
	}

	public static class RandomPlant extends CursedEffect {

		@Override
		public boolean valid(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			int pos = bolt.collisionPos;

			if (Dungeon.level.map[pos] != Terrain.ALCHEMY
					&& !Dungeon.level.pit[pos]
					&& Dungeon.level.traps.get(pos) == null
					&& !Dungeon.isChallenged(Challenges.NO_HERBALISM)) {
				return true;
			} else {
				return false;
			}
		}

		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			if (valid(origin, user, bolt, positiveOnly)) {
				tryForWandProc(Actor.findChar(bolt.collisionPos), origin);
				Dungeon.level.plant((Plant.Seed) Generator.randomUsingDefaults(Generator.Category.SEED), bolt.collisionPos);
				return true;
			} else {
				return false;
			}
		}
	}

	public static class HealthTransfer extends CursedEffect {

		@Override
		public boolean valid(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			return Actor.findChar( bolt.collisionPos ) != null;
		}

		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			final Char target = Actor.findChar( bolt.collisionPos );
			if (target != null) {
				int damage = Dungeon.scalingDepth() * 2;
				Char toHeal, toDamage;

				//can only harm target if positive only
				if (positiveOnly || Random.Int(2) == 0){
					toHeal = user;
					toDamage = target;
				} else {
					toHeal = target;
					toDamage = user;
				}

                CoopParty party=CoopParty.active();
                if(cooperativePhysical(origin,user)){
                    toHeal.heal(damage/2,false);
                    CursedWand source=new CursedWand();
                    party.combatStats().withActorEffect(user,toDamage,source,()->toDamage.damage(damage,source,DamageTag.MAGICAL));
                    if(user.isAlive()&&target.isAlive())tryCoopWandProc(target,origin,(Hero)user);
                    return true;
                }
				toHeal.sprite.emitter().burst(Speck.factory(Speck.HEALING), 3);

                toHeal.heal(damage/2);
				toDamage.damage(damage, new CursedWand(), DamageTag.MAGICAL);
				toDamage.sprite.emitter().start(ShadowParticle.UP, 0.05f, 10);

				if (toDamage == Dungeon.hero){
					Sample.INSTANCE.play(Assets.Sounds.CURSED);
					if (!toDamage.isAlive()) {
						if (user == Dungeon.hero && origin != null) {
							Badges.validateDeathFromFriendlyMagic();
							Dungeon.fail( origin );
							GLog.n( Messages.get( CursedWand.class, "ondeath", origin.name() ) );
						} else {
							Badges.validateDeathFromEnemyMagic();
							Dungeon.fail( toHeal );
						}
					}
				} else {
					Sample.INSTANCE.play(Assets.Sounds.BURNING);
				}
				tryForWandProc(target, origin);
				return true;
			} else {
				return false;
			}
		}
	}

	public static class Explosion extends CursedEffect {
		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
            if(cooperativePhysical(origin,user)){
                Hero owner=(Hero)user;
                boolean resolved=new Bomb.ConjuredBomb().explodeForCoop(owner,bolt.collisionPos);
                if(resolved&&owner.isAlive()&&!CoopParty.active().incapacitated(owner))
                    tryCoopWandProc(Actor.findChar(bolt.collisionPos),origin,owner);
                return resolved;
            }
			new Bomb.ConjuredBomb().explode(bolt.collisionPos);
			tryForWandProc(Actor.findChar(bolt.collisionPos), origin);
			return true;
		}
	}

	public static class LightningBolt extends CursedEffect {

		@Override
		public void FX(Item origin, Char user, Ballistica bolt, Callback callback) {
			Char ch = Actor.findChar( bolt.collisionPos );
			if (ch != null){
				user.sprite.parent.addToFront(new Lightning(user.sprite.center(), ch.sprite.center(), null));
			} else {
				user.sprite.parent.addToFront(new Lightning(user.sprite.center(), DungeonTilemap.raisedTileCenterToWorld(bolt.collisionPos), null));
			}
			Sample.INSTANCE.play( Assets.Sounds.LIGHTNING );
			callback.call();
		}

		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {

            if(cooperativePhysical(origin,user))return cooperativeEffect(origin,(Hero)user,bolt,positiveOnly);

			ArrayList<Char> affected = new ArrayList<>();

			user.sprite.parent.add(new Lightning(user.pos - 1, user.pos + 1, null));
			user.sprite.parent.add(new Lightning(user.pos - Dungeon.level.width(), user.pos + Dungeon.level.width(), null));
			user.sprite.parent.add(new Lightning(user.pos - 1 - Dungeon.level.width(), user.pos + 1 + Dungeon.level.width(), null));
			user.sprite.parent.add(new Lightning(user.pos - 1 + Dungeon.level.width(), user.pos + 1 - Dungeon.level.width(), null));
			for (int i : PathFinder.NEIGHBOURS9){
				if (Actor.findChar(user.pos+i) != null){
					affected.add(Actor.findChar(user.pos+i));
				}
			}

			int pos = bolt.collisionPos;
			user.sprite.parent.add(new Lightning(pos - 1, user.pos + 1, null));
			user.sprite.parent.add(new Lightning(pos - Dungeon.level.width(), pos + Dungeon.level.width(), null));
			user.sprite.parent.add(new Lightning(pos - 1 - Dungeon.level.width(), pos + 1 + Dungeon.level.width(), null));
			user.sprite.parent.add(new Lightning(pos - 1 + Dungeon.level.width(), pos + 1 - Dungeon.level.width(), null));
			for (int i : PathFinder.NEIGHBOURS9){
				if (Actor.findChar(pos+i) != null && !affected.contains(Actor.findChar(pos+i))){
					affected.add(Actor.findChar(pos+i));
				}
			}

			tryForWandProc(Actor.findChar(bolt.collisionPos), origin);

			for (Char ch : affected){
				if (ch instanceof Hero) {
					Buff.prolong(ch, Recharging.class, Recharging.DURATION/3f);
					ScrollOfRecharging.charge(ch);
					SpellSprite.show(ch, SpellSprite.CHARGE);
				}
				//does not harm allies if positive only
				if (ch.alignment != Char.Alignment.ALLY || !positiveOnly){
					//shocking dart damage and a little stun
					ch.damage(Random.NormalIntRange(5 + Dungeon.scalingDepth() / 4, 10 + Dungeon.scalingDepth() / 4), new Electricity(), DamageTag.PHYSICAL, DamageTag.ELECTRIC);
					if (ch.isAlive()) {
						Buff.affect(ch, Paralysis.class, Paralysis.DURATION / 2f);
					} else if (ch == Dungeon.hero){
						if (user == Dungeon.hero && origin != null) {
							Badges.validateDeathFromFriendlyMagic();
							Dungeon.fail( origin );
							GLog.n( Messages.get( CursedWand.class, "ondeath", origin.name() ) );
						} else {
							Badges.validateDeathFromEnemyMagic();
							Dungeon.fail( user );
						}
					}
				}
			}

			return true;
		}
        private boolean cooperativeEffect(Item origin,Hero owner,Ballistica bolt,boolean positiveOnly){
            CoopParty party=CoopParty.active();
            // Original order, one hit per occupant even when the two neighborhoods overlap.
            ArrayList<Char> affected=new ArrayList<>();
            for(int center:new int[]{owner.pos,bolt.collisionPos}){
                for(int offset:PathFinder.NEIGHBOURS9){
                    int cell=center+offset;
                    if(!Dungeon.level.insideMap(cell))continue;
                    Char ch=Actor.findChar(cell);
                    if(ch!=null&&!affected.contains(ch))affected.add(ch);
                }
            }
            tryCoopWandProc(Actor.findChar(bolt.collisionPos),origin,owner);
            for(Char ch:affected){
                if(!ch.isAlive()||party.incapacitated(ch))continue;
                // Native positive recharge applies to both independent heroes,
                // even when friendly damage/status delivery is disabled.
                if(ch instanceof Hero){
                    Buff.prolong(ch,Recharging.class,Recharging.DURATION/3f);
                    ScrollOfRecharging.charge(ch);
                }
                if((ch.alignment==Char.Alignment.ALLY&&positiveOnly)
                        ||party.blocksFriendlyEffect(owner,ch)
                        ||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(ch))continue;
                int damage=Random.NormalIntRange(5+Dungeon.scalingDepth()/4,10+Dungeon.scalingDepth()/4);
                Electricity source=new Electricity();
                party.combatStats().withActorEffect(owner,ch,source,
                        ()->ch.damage(damage,source,DamageTag.PHYSICAL,DamageTag.ELECTRIC));
                if(ch.isAlive()&&!party.incapacitated(ch)){
                    Buff.affect(ch,Paralysis.class,Paralysis.DURATION/2f);
                    party.noteFriendlyAction(owner,ch);
                }
            }
            return true;
        }

	}

	public static class Geyser extends CursedEffect{
		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
            boolean cooperative=cooperativePhysical(origin,user);
            if(cooperative)tryCoopWandProc(Actor.findChar(bolt.collisionPos),origin,(Hero)user);
            else tryForWandProc(Actor.findChar(bolt.collisionPos), origin);
			GeyserTrap geyser = new GeyserTrap();
			geyser.pos = bolt.collisionPos;
			geyser.source = origin == null ? user : origin;
            if(cooperative)geyser.coopCaster=(Hero)user;
			geyser.activate();
			return true;
		}
	}

	public static class SummonSheep extends CursedEffect{
		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
            if(cooperativePhysical(origin,user))tryCoopWandProc(Actor.findChar(bolt.collisionPos),origin,(Hero)user);
            else tryForWandProc(Actor.findChar(bolt.collisionPos),origin);
			new FlockTrap().set(bolt.collisionPos).activate();
			return true;
		}
	}

	public static class Levitate extends CursedEffect {

		@Override
		public boolean valid(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			return positiveOnly || Actor.findChar(bolt.collisionPos) != null;
		}

		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			Char ch = Actor.findChar(bolt.collisionPos);
			if ((!positiveOnly || (ch instanceof Piranha)) && ch != null && !ch.flying && !Char.hasProp(ch, Char.Property.IMMOVABLE)) {
				Buff.affect(ch, Levitation.class, Levitation.DURATION);
			} else {
				Buff.affect(user, Levitation.class, Levitation.DURATION);
			}
			return true;
		}
	}

	public static class Alarm extends CursedEffect {

		@Override
		public void FX(Item origin, Char user, Ballistica bolt, Callback callback) {
			callback.call(); //no vfx
		}

		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
            if(cooperativePhysical(origin,user)){
                for(Mob mob:Dungeon.level.mobs)if(mob.alignment==Char.Alignment.ENEMY&&mob.isAlive())mob.beckon(user.pos);
                return true;
            }
			for (Mob mob : Dungeon.level.mobs) {
				mob.beckon( user.pos );
			}
			user.sprite.centerEmitter().start( Speck.factory( Speck.SCREAM ), 0.3f, 3 );
			if (positiveOnly){
				Buff.affect(user, ScrollOfChallenge.ChallengeArena.class).setup(user.pos);
				Sample.INSTANCE.play( Assets.Sounds.CHALLENGE );
			} else {
				Sample.INSTANCE.play(Assets.Sounds.ALERT);
			}
			return true;
		}
	}

	//********************
	//*** Rare Effects ***
	//********************

	private static ArrayList<CursedEffect> RARE_EFFECTS = new ArrayList<>();
	static {
		RARE_EFFECTS.add(new SheepPolymorph());
		RARE_EFFECTS.add(new CurseEquipment());
		RARE_EFFECTS.add(new InterFloorTeleport());
		RARE_EFFECTS.add(new SummonMonsters());
		RARE_EFFECTS.add(new FireBall());
		RARE_EFFECTS.add(new ConeOfColors());
		RARE_EFFECTS.add(new MassInvuln());
		RARE_EFFECTS.add(new Petrify());
	}

	public static CursedEffect randomRareEffect(){
		return Random.element(RARE_EFFECTS);
	}

	public static CursedEffect randomValidRareEffect(Item origin, Char user, Ballistica bolt, boolean positiveOnly){
		CursedEffect effect;
		do {
			effect = Random.element(RARE_EFFECTS);
		} while (!effect.valid(origin, user, bolt, positiveOnly));
		return effect;
	}

	public static class SheepPolymorph extends CursedEffect {

        static boolean coopAllowed(Char ch){
            // Only exact ordinary actor types whose native destroy and
            // carried treasure handling have been audited. No encounter
            // controller/quest/boss/minion or owned summon substitutions.
            if(!(ch instanceof Mob)||!ch.isAlive()||ch.alignment!=Char.Alignment.ENEMY
                    ||!com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap.coopOrdinarySummonFloor()
                    ||!com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap.coopOrdinarySummonPressure(ch.pos)
                    ||ch.properties().contains(Char.Property.BOSS)||ch.properties().contains(Char.Property.MINIBOSS)
                    ||ch.properties().contains(Char.Property.BOSS_MINION)
                    ||ch.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarOwned.class)!=null
                    ||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.returnboss.BlacksmithOwned.encounterId((Mob)ch)!=0
                    ||com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MyriadEcho.isMarked((Mob)ch))return false;
            Class<?> type=ch.getClass();
            return type==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat.class
                    ||type==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Albino.class
                    ||type==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake.class
                    ||type==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll.class
                    ||type==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Crab.class
                    ||type==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Slime.class
                    ||type==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Swarm.class
                    ||type==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton.class
                    ||type==Mimic.class||type==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldenMimic.class
                    ||type==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalMimic.class
                    ||type==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EbonyMimic.class;
        }

        static void replaceForCoop(Char ch){
            if(!coopAllowed(ch))throw new IllegalStateException("Unsettled native polymorph target");
            Sheep sheep=new Sheep();sheep.initialize(10);sheep.pos=ch.pos;
            if(ch instanceof Mimic)((Mimic)ch).resolveLootDrops();
            ch.destroy();
            Dungeon.level.mobs.add(sheep);Actor.add(sheep);Dungeon.level.occupyCell(sheep);
        }

		@Override
		public boolean valid(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			Char ch = Actor.findChar( bolt.collisionPos );
			if (ch != null && !(ch instanceof Hero)
					//ignores bosses, questgivers, rat king, etc.
					&& !ch.properties().contains(Char.Property.BOSS)
					&& !ch.properties().contains(Char.Property.MINIBOSS)
					&& !(ch instanceof NPC && ch.alignment == Char.Alignment.NEUTRAL)){
				return true;
			} else {
				return false;
			}
		}

		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			if (valid(origin, user, bolt, positiveOnly)){
				Char ch = Actor.findChar( bolt.collisionPos );
				Sheep sheep = new Sheep();
				sheep.initialize(10);
				sheep.pos = ch.pos;
				if(ch instanceof Mimic){
					((Mimic) ch).resolveLootDrops();
				}
				ch.destroy();
                if(cooperativePhysical(origin,user)){
                    Dungeon.level.mobs.add(sheep);
                    Actor.add(sheep);
                    Dungeon.level.occupyCell(sheep);
                    return true;
                }
				ch.sprite.killAndErase();
				Dungeon.level.mobs.remove(ch);
				TargetHealthIndicator.instance.target(null);
				GameScene.add(sheep);
				CellEmitter.get(sheep.pos).burst(Speck.factory(Speck.WOOL), 4);
				Sample.INSTANCE.play(Assets.Sounds.PUFF);
				Sample.INSTANCE.play(Assets.Sounds.SHEEP);
				Dungeon.level.occupyCell(sheep);
				return true;
			} else {
				return false;
			}
		}
	}

	public static class CurseEquipment extends CursedEffect {

		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			//hexes target if positive only or user isn't hero
			if (positiveOnly || !(user instanceof Hero)){
				Char ch = Actor.findChar( bolt.collisionPos );
				if (ch != null){
					Buff.affect(ch, Hex.class, Hex.DURATION);
				}
				return true;
			} else {
				CursingTrap.curse( (Hero) user );
				return true;
			}
		}
	}

	public static class InterFloorTeleport extends CursedEffect {

		@Override
		public void FX(Item origin, Char user, Ballistica bolt, Callback callback) {
			callback.call(); //no vfx
		}

		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			if (!positiveOnly && Dungeon.depth > 1
					&& Dungeon.returnTeleportAllowed() && user == Dungeon.hero) {

				//starting from 10 floors up (or floor 1), each floor has 1 more weight
				float[] depths = new float[Dungeon.depth-1];
				int start = Math.max(1, Dungeon.depth-10);
				for (int i = start; i < Dungeon.depth; i++) {
					if (Dungeon.returnTeleportLocationAllowed(i, Dungeon.branch)) {
						depths[i-1] = i-start+1;
					}
				}
				int depthIndex = Random.chances(depths);
				if (depthIndex == -1) {
					ScrollOfTeleportation.teleportChar(user);
					return true;
				}
				int depth = 1 + depthIndex;

				Level.beforeTransition();
				InterlevelScene.mode = InterlevelScene.Mode.RETURN;
				InterlevelScene.returnDepth = depth;
				InterlevelScene.returnBranch = Dungeon.branch;
				InterlevelScene.returnPos = -1;
				Game.switchScene(InterlevelScene.class);

			//scroll of teleportation if positive only, or inter-floor teleport disallowed
			} else {
				ScrollOfTeleportation.teleportChar(user);

			}
			return true;
		}
	}

	public static class SummonMonsters extends CursedEffect {

		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			//mirror images if positive only and user is hero
			if (positiveOnly && user == Dungeon.hero){
				ScrollOfMirrorImage.spawnImages(Dungeon.hero, bolt.collisionPos, 2);
			} else {
				new SummoningTrap().set(bolt.collisionPos).activate();
			}
			return true;
		}
	}

	public static class FireBall extends CursedEffect {

        private static boolean[] domain(Ballistica bolt){
            Point c=Dungeon.level.cellToPoint(bolt.collisionPos);
            boolean[] fov=new boolean[Dungeon.level.length()];
            ShadowCaster.castShadow(c.x,c.y,Dungeon.level.width(),fov,Dungeon.level.solid,3);
            return fov;
        }

        /** Original radius, depth-scaled direct damage and four-turn
         * fire, without the nonexistent null-origin Wand proc. Positive
         * skips allies' direct effects and initial seeds, not later spread. */
        private void elementalEffect(Hero owner,Ballistica bolt,boolean positive){
            CoopParty party=CoopParty.active();
            boolean[] fov=domain(bolt);
            for(int i=0;i<fov.length;i++)if(fov[i]&&Dungeon.level.insideMap(i)&&!Dungeon.level.solid[i]){
                Char ch=Actor.findChar(i);
                if(positive&&ch!=null&&ch.alignment==Char.Alignment.ALLY)continue;
                if(ch!=null&&coopFuryRecipient(party,owner,ch)){
                    Burning burning=Buff.affect(ch,Burning.class);
                    burning.reigniteFrom(ch,owner);
                    int damage=Random.NormalIntRange(5+Dungeon.scalingDepth(),10+Dungeon.scalingDepth()*2);
                    party.combatStats().withActorEffect(owner,ch,burning,
                            ()->ch.damage(damage,burning,DamageTag.PHYSICAL,DamageTag.FIRE));
                    party.noteFriendlyAction(owner,ch);
                }
                if(Dungeon.level.flamable[i])GameScene.add(Fire.seedFromCast(i,4,owner));
            }
        }

		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {

			Point c = Dungeon.level.cellToPoint(bolt.collisionPos);
			boolean[] fieldOfView = new boolean[Dungeon.level.length()];
			ShadowCaster.castShadow(c.x, c.y, Dungeon.level.width(), fieldOfView, Dungeon.level.solid, 3);

            if(cooperativePhysical(origin,user)){
                Hero owner=(Hero)user;
                CoopParty party=CoopParty.active();
                tryCoopWandProc(Actor.findChar(bolt.collisionPos),origin,owner);
                // Original shadow-cast radius, exact damage scale and four-turn
                // fire seeds. FF protects a teammate from harmful delivery, not
                // the common terrain/fire changes or the caster's own risk.
                for(int i=0;i<fieldOfView.length;i++)if(fieldOfView[i]&&Dungeon.level.insideMap(i)&&!Dungeon.level.solid[i]){
                    Char ch=Actor.findChar(i);
                    if(ch!=null&&ch.isAlive()&&!party.incapacitated(ch)&&!party.blocksFriendlyEffect(owner,ch)
                            &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(ch)){
                        Burning burning=Buff.affect(ch,Burning.class);
                        burning.reigniteFrom(ch,owner);
                        int damage=Random.NormalIntRange(5+Dungeon.scalingDepth(),10+Dungeon.scalingDepth()*2);
                        party.combatStats().withActorEffect(owner,ch,burning,
                                ()->ch.damage(damage,burning,DamageTag.PHYSICAL,DamageTag.FIRE));
                        party.noteFriendlyAction(owner,ch);
                    }
                    if(Dungeon.level.flamable[i])GameScene.add(Fire.seedFromCast(i,4,owner));
                }
                return false;
            }
			tryForWandProc(Actor.findChar(bolt.collisionPos), origin);

			for (int i = 0; i < Dungeon.level.length(); i++){
				if (fieldOfView[i] && !Dungeon.level.solid[i]){
					//does not directly harm allies
					if (positiveOnly && Actor.findChar(i) != null && Actor.findChar(i).alignment == Char.Alignment.ALLY){
						continue;
					}

					CellEmitter.get(i).burst(FlameParticle.FACTORY, 10);
					if (Actor.findChar(i) != null){
						Char ch = Actor.findChar(i);
						Burning burning = Buff.affect(ch, Burning.class);
						burning.reignite(ch);
						int dmg = Random.NormalIntRange(5 + Dungeon.scalingDepth(), 10 + Dungeon.scalingDepth()*2);
						ch.damage(dmg, burning, DamageTag.PHYSICAL, DamageTag.FIRE);
					}
					if (Dungeon.level.flamable[i]){
						GameScene.add(Blob.seed(i, 4, Fire.class));
					}

				}
			}
			WandOfBlastWave.BlastWave.blast(bolt.collisionPos, 6);
			Sample.INSTANCE.play(Assets.Sounds.BLAST);
			Sample.INSTANCE.play(Assets.Sounds.BURNING);

			return false;
		}
	}

	public static class ConeOfColors extends CursedEffect {

		private ConeAOE cone = null;

        private static ConeAOE geometry(Ballistica bolt){
            return new ConeAOE(new Ballistica(bolt.sourcePos,bolt.collisionPos,Ballistica.STOP_SOLID),
                    8,90,Ballistica.STOP_SOLID);
        }
        private static ArrayList<Char> coopTargets(Hero owner,ConeAOE cone){
            CoopParty party=CoopParty.active();
            ArrayList<Char> targets=new ArrayList<>();
            // Same native cone.cells ordering and caster exclusion as the
            // graphical curse's FX/effect. No FOV-based damage clipping:
            // visibility filtering applies only to the published trace.
            for(int cell:cone.cells)if(cell!=owner.pos){
                Char ch=Actor.findChar(cell);
                if(ch!=null&&ch.isAlive()&&!party.incapacitated(ch)
                        &&!party.blocksFriendlyEffect(owner,ch)
                        &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander.protects(ch))targets.add(ch);
            }
            return targets;
        }
        static boolean coopAllowed(Hero owner,Ballistica bolt){
            // Any target may roll Frost. Do not silently substitute another
            // element or allow an unaudited native inventory-destruction path.
            for(Char ch:coopTargets(owner,geometry(bolt)))
                if(!coopFreezeSafe(ch)||ch.rejectsAttackDelivery(owner)
                        ||ch.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark.class)!=null)return false;
            return true;
        }
        static void coopEffect(Wand origin,Hero owner,Ballistica bolt,ConeAOE cone){
            CoopParty party=CoopParty.active();
            ArrayList<Char> targets=coopTargets(owner,cone);
            tryCoopWandProc(Actor.findChar(bolt.collisionPos),origin,owner);
            for(Char ch:targets){
                if(!ch.isAlive()||party.incapacitated(ch))continue;
                final int dmg=Random.NormalIntRange(5+Dungeon.scalingDepth(),10+Dungeon.scalingDepth()*2);
                final Object source;
                final DamageTag tag;
                int element=Random.Int(5);
                switch(element){
                    case 0:default:
                        Burning burning=Buff.affect(ch,Burning.class);
                        burning.reigniteFrom(ch,owner);source=burning;tag=DamageTag.FIRE;break;
                    case 1:source=new Frost();tag=DamageTag.FROST;break;
                    case 2:
                        Poison poison=Buff.affect(ch,Poison.class);
                        poison.setFromCast(3+Dungeon.scalingDepth()/2,owner);source=poison;tag=DamageTag.POISON;break;
                    case 3:
                        Ooze ooze=Buff.affect(ch,Ooze.class);
                        ooze.setFrom(Ooze.DURATION,owner);source=ooze;tag=DamageTag.OOZE;break;
                    case 4:source=new Electricity();tag=DamageTag.ELECTRIC;break;
                }
                party.combatStats().withActorEffect(owner,ch,source,()->ch.damage(dmg,source,DamageTag.PHYSICAL,tag));
                if(ch.isAlive()&&!party.incapacitated(ch)){
                    if(element==1)Buff.affect(ch,Frost.class,Frost.DURATION);
                    else if(element==4)Buff.affect(ch,Paralysis.class,Paralysis.DURATION);
                }
                party.noteFriendlyAction(owner,ch);
            }
        }

        /** Original null-origin fallback uses the occupied collision cell;
         * the physical Wand's graphical cone is a separate original path. */
        static void elementalEffect(Hero owner,Char ch,boolean positive){
            CoopParty party=CoopParty.active();
            if(positive&&ch.alignment==Char.Alignment.ALLY||!coopFuryRecipient(party,owner,ch))return;
            int damage=Random.NormalIntRange(5+Dungeon.scalingDepth(),10+Dungeon.scalingDepth()*2);
            int element=Random.Int(5);
            final Object source;final DamageTag tag;
            switch(element){
                case 0:default:
                    Burning burn=Buff.affect(ch,Burning.class);burn.reigniteFrom(ch,owner);source=burn;tag=DamageTag.FIRE;break;
                case 1:source=new Frost();tag=DamageTag.FROST;break;
                case 2:
                    Poison poison=Buff.affect(ch,Poison.class);poison.setFromCast(3+Dungeon.scalingDepth()/2,owner);source=poison;tag=DamageTag.POISON;break;
                case 3:
                    Ooze ooze=Buff.affect(ch,Ooze.class);ooze.setFrom(Ooze.DURATION,owner);source=ooze;tag=DamageTag.OOZE;break;
                case 4:source=new Electricity();tag=DamageTag.ELECTRIC;break;
            }
            party.combatStats().withActorEffect(owner,ch,source,
                    ()->ch.damage(damage,source,DamageTag.PHYSICAL,tag));
            if(ch.isAlive()&&!party.incapacitated(ch)){
                if(element==1)Frost.applyFromCoop(ch,owner,Frost.DURATION,false);
                else if(element==4)Buff.affect(ch,Paralysis.class,Paralysis.DURATION);
            }
            party.noteFriendlyAction(owner,ch);
        }

		@Override
		public void FX(Item origin, Char user, Ballistica bolt, Callback callback) {

			//need to re-do bolt as it should go through chars
			bolt = new Ballistica(bolt.sourcePos, bolt.collisionPos, Ballistica.STOP_SOLID);

			cone = new ConeAOE( bolt,
					8,
					90,
					Ballistica.STOP_SOLID);

			Ballistica longestRay = null;
			for (Ballistica ray : cone.outerRays){
				if (longestRay == null || ray.dist > longestRay.dist){
					longestRay = ray;
				}
				((MagicMissile)user.sprite.parent.recycle( MagicMissile.class )).reset(
						MagicMissile.RAINBOW_CONE,
						user.sprite,
						ray.path.get(ray.dist),
						null
				);
			}

			//final zap at half distance of the longest ray, for timing of the actual effect
			MagicMissile.boltFromChar( user.sprite.parent,
					MagicMissile.RAINBOW_CONE,
					user.sprite,
					longestRay.path.get(longestRay.dist/2),
					callback );
			Sample.INSTANCE.play( Assets.Sounds.ZAP );
		}

		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {

			ArrayList<Char> affectedChars = new ArrayList<>();
			if (cone == null){
				//cone may be null in cases like chaos elemental melee
				Char target = Actor.findChar(bolt.collisionPos);
				if (target != null) affectedChars.add(target);
			} else {
				for (Integer cell : cone.cells){
					if (cell == user.pos) {
						continue;
					}
					if (Actor.findChar(cell) != null){
						affectedChars.add(Actor.findChar(cell));
					}
				}
			}

			tryForWandProc(Actor.findChar(bolt.collisionPos), origin);

			for (Char ch : affectedChars){
				//positive only does not harm allies
				if (positiveOnly && ch.alignment == Char.Alignment.ALLY){
					continue;
				} else {

					int dmg = Random.NormalIntRange(5 + Dungeon.scalingDepth(), 10 + Dungeon.scalingDepth()*2);
					switch (Random.Int(5)){
						case 0: default:
							Burning burning = Buff.affect(ch, Burning.class);
							burning.reignite(ch);
							ch.damage(dmg, burning, DamageTag.PHYSICAL, DamageTag.FIRE);
							ch.sprite.emitter().burst(FlameParticle.FACTORY, 20);
							break;
						case 1:
							ch.damage(dmg, new Frost(), DamageTag.PHYSICAL, DamageTag.FROST);
							if (ch.isAlive()) Buff.affect(ch, Frost.class, Frost.DURATION);
							Splash.at( ch.sprite.center(), 0xFFB2D6FF, 20 );
							break;
						case 2:
							Poison poison = Buff.affect(ch, Poison.class);
							poison.set(3 + Dungeon.scalingDepth() / 2);
							ch.damage(dmg, poison, DamageTag.PHYSICAL, DamageTag.POISON);
							ch.sprite.emitter().burst(PoisonParticle.SPLASH, 20);
							break;
						case 3:
							Ooze ooze = Buff.affect(ch, Ooze.class);
							ooze.set(Ooze.DURATION);
							ch.damage(dmg, ooze, DamageTag.PHYSICAL, DamageTag.OOZE);
							Splash.at( ch.sprite.center(), 0x000000, 20 );
							break;
						case 4:
							ch.damage(dmg, new Electricity(), DamageTag.PHYSICAL, DamageTag.ELECTRIC);
							if (ch.isAlive()) Buff.affect(ch, Paralysis.class, Paralysis.DURATION);
							ch.sprite.emitter().burst(SparkParticle.FACTORY, 20);
							break;
					}

					if (ch == Dungeon.hero && !ch.isAlive()){
						if (user == Dungeon.hero && origin != null) {
							Badges.validateDeathFromFriendlyMagic();
							Dungeon.fail( origin );
							GLog.n( Messages.get( CursedWand.class, "ondeath", origin.name() ) );
						} else {
							Badges.validateDeathFromEnemyMagic();
							Dungeon.fail( user );
						}
					}

				}
			}
			return true;
		}
	}

	public static class MassInvuln extends CursedEffect {

		@Override
		public void FX(Item origin, Char user, Ballistica bolt, Callback callback) {
			callback.call(); //no vfx
		}

		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {

            CoopParty party=CoopParty.active();
            if(cooperativePhysical(origin,user)){
                for(Char ch:Actor.chars())if(ch.isAlive()&&!party.incapacitated(ch)){
                    Buff.affect(ch,Invulnerability.class,10f);
                    Buff.affect(ch,Bless.class,Bless.DURATION);
                }
                GLog.p(Messages.get(CursedWand.class,"mass_invuln"));
                return true;
            }
			for (Char ch : Actor.chars()){
				Buff.affect(ch, Invulnerability.class, 10f);
				Buff.affect(ch, Bless.class, Bless.DURATION);
			}

			new Flare(5, 48).color(0xFFFF00, true).show(user.sprite, 3f);
			GameScene.flash(0x80FFFF40);
			Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
			GLog.p(Messages.get(CursedWand.class, "mass_invuln"));

			return true;
		}

	}

	public static class Petrify extends CursedEffect {

        private static void petrify(Char user){
            Buff.affect(user, TimeStasis.class, 100f);
            Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
            if(user.sprite!=null)user.sprite.emitter().burst(Speck.factory(Speck.STEAM),10);
            GLog.w(Messages.get(CursedWand.class,"petrify"));
        }

        private void cooperativeEffect(Hero owner){
            if(!Actor.isCurrentActor(owner))throw new IllegalStateException("Invalid native petrify caster");
            petrify(owner);
            owner.cancelNext();
        }

		@Override
		public boolean valid(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			return user == Dungeon.hero || CoopParty.active()!=null && origin==null && CoopParty.active().contains(user)
                    ||ownedPhysicalWondrousOrigin(origin,user);
		}

		@Override
		public void FX(Item origin, Char user, Ballistica bolt, Callback callback) {
			callback.call(); //no vfx
		}

		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {

            petrify(user);

			return true;
		}
	}

	//*************************
	//*** Very Rare Effects ***
	//*************************

	private static ArrayList<CursedEffect> VERY_RARE_EFFECTS = new ArrayList<>();
	static {
		VERY_RARE_EFFECTS.add(new ForestFire());
		VERY_RARE_EFFECTS.add(new SpawnGoldenMimic());
		VERY_RARE_EFFECTS.add(new AbortRetryFail());
		VERY_RARE_EFFECTS.add(new RandomTransmogrify());
		VERY_RARE_EFFECTS.add(new HeroShapeShift());
		VERY_RARE_EFFECTS.add(new SuperNova());
		VERY_RARE_EFFECTS.add(new SinkHole());
		VERY_RARE_EFFECTS.add(new GravityChaos());
	}

	public static CursedEffect randomVeryRareEffect(){
		return Random.element(VERY_RARE_EFFECTS);
	}

	public static CursedEffect randomValidVeryRareEffect(Item origin, Char user, Ballistica bolt, boolean positiveOnly){
		CursedEffect effect;
		do {
			effect = Random.element(VERY_RARE_EFFECTS);
		} while (!effect.valid(origin, user, bolt, positiveOnly));
		return effect;
	}

	public static class ForestFire extends CursedEffect {
		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			for (int i = 0; i < Dungeon.level.length(); i++){
				GameScene.add( Blob.seed(i, 15, Regrowth.class));
			}

			new Flare(8, 32).color(0xFFFF66, true).show(user.sprite, 2f);
			Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
			GLog.p(Messages.get(CursedWand.class, "grass"));
			//only grass, no fire, if positive only
			if (!positiveOnly) {
				GLog.w(Messages.get(CursedWand.class, "fire"));
				do {
					GameScene.add(Blob.seed(Dungeon.level.randomDestination(null), 10, Fire.class));
				} while (Random.Int(5) != 0);
			}
			return true;
		}
	}

	public static class SpawnGoldenMimic extends CursedEffect {
		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			Char ch = Actor.findChar(bolt.collisionPos);
			int spawnCell = bolt.collisionPos;
			if (ch != null){
				ArrayList<Integer> candidates = new ArrayList<Integer>();
				for (int n : PathFinder.NEIGHBOURS8) {
					int cell = bolt.collisionPos + n;
					if (Dungeon.level.passable[cell] && Actor.findChar( cell ) == null) {
						candidates.add( cell );
					}
				}
				if (!candidates.isEmpty()){
					spawnCell = Random.element(candidates);
				} else {
					return false;
				}
			}

			Mimic mimic = Mimic.spawnAt(spawnCell, GoldenMimic.class, false);
			mimic.stopHiding();
			mimic.alignment = Char.Alignment.ENEMY;
			//play vfx/sfx manually as mimic isn't in the scene yet
			Sample.INSTANCE.play(Assets.Sounds.MIMIC, 1, 0.85f);
			CellEmitter.get(mimic.pos).burst(Speck.factory(Speck.STAR), 10);
			mimic.items.clear();
			GameScene.add(mimic);

			//mimic is enthralled, but also contains no extra reward, if positive only
			if (positiveOnly){
				Buff.affect(mimic, ScrollOfSirensSong.Enthralled.class);
			} else {
				Item reward;
				do {
					reward = Generator.randomUsingDefaults(Random.oneOf(Generator.Category.WEAPON, Generator.Category.ARMOR,
							Generator.Category.RING, Generator.Category.WAND));
				} while (reward.level() < 1);
				mimic.items.add(reward);
			}

			Dungeon.level.occupyCell(mimic);

			return true;
		}
	}

	public static class AbortRetryFail extends CursedEffect {

		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			//appears to crash the game (actually just closes it)
			try {
				Dungeon.saveAll();
				if(Messages.lang() != Languages.ENGLISH){
					//Don't bother doing this joke to none-english speakers, I doubt it would translate.
					//we still consider the effect valid here though as it's cosmetic anyway
					return false;
				} else {
					Hero hero = Dungeon.hero;
					Level level = Dungeon.level;
					GameScene.showOnRenderThread(() -> {
						if (Dungeon.hero != hero || Dungeon.level != level) return null;
						return new WndOptions(Icons.get(Icons.WARNING), "CURSED WAND ERROR",
								"this application will now self-destruct", "abort", "retry", "fail") {
							{
								optionControlId(0, "selection.cursed_wand.abort");
								optionControlId(1, "selection.cursed_wand.retry");
								optionControlId(2, "selection.cursed_wand.fail");
							}

							@Override
							protected void onSelect(int index) {
								Game.instance.finish();
							}

							@Override
							public void onBackPressed() {
								// All three explicit choices close the application.
							}
						};
					});
					return false;
				}
			} catch(IOException e){
				ShatteredPixelDungeon.reportException(e);
				//maybe don't kill the game if the save failed, just do nothing
				return false;
			}
		}
	}

	public static class RandomTransmogrify extends CursedEffect {

		private static boolean protectedOrigin(Item origin) {
			return origin.unique
					|| origin instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon
					|| origin instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon
						&& ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon) origin).crystalRingOwner() != null;
		}

		@Override
		public boolean valid(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			return positiveOnly || (origin != null && !protectedOrigin(origin)
                    && (ownedPhysicalWondrousOrigin(origin,user)||user==Dungeon.hero
                    && Dungeon.hero!=null&&Dungeon.hero.belongings.contains(origin)));
		}

		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			//triggers metamorph effect if positive only
			if (positiveOnly){
				GameScene.show(new ScrollOfMetamorphosis.WndMetamorphChoose());
				return true;
			}

			if (!valid(origin, user, bolt, false)) {
				return false;
			}
			if (origin.isEquipped(Dungeon.hero) && origin instanceof com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem) {
				boolean removed = ((com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem) origin)
						.doUnequipForTransformation(Dungeon.hero);
				if (!removed) return false;
			} else if (origin.detachAll(Dungeon.hero.belongings.backpack) == null) {
				return false;
			}
			Item result;
			do {
				result = Generator.randomUsingDefaults(Random.oneOf(Generator.Category.WEAPON, Generator.Category.ARMOR,
						Generator.Category.RING, Generator.Category.ARTIFACT));
			} while (result.cursed);
			if (result.isUpgradable()) result.upgrade();
			result.cursed = result.cursedKnown = true;
			if (origin instanceof Wand){
				GLog.w( Messages.get(CursedWand.class, "transmogrify_wand") );
			} else {
				GLog.w( Messages.get(CursedWand.class, "transmogrify_other") );
			}
			Dungeon.level.drop(result, user.pos).sprite.drop();
			return true;
		}
	}

	public static class HeroShapeShift extends CursedEffect {

		@Override
		public boolean valid(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			return user instanceof Hero || Actor.findChar(bolt.collisionPos) instanceof Hero;
		}

		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			if (user instanceof Hero){
				Buff.affect(user, HeroDisguise.class, HeroDisguise.DURATION);
				GLog.w( Messages.get(CursedWand.class, "disguise") );
				return true;
			} else if (Actor.findChar(bolt.collisionPos) instanceof Hero){
				Buff.affect(Actor.findChar(bolt.collisionPos), HeroDisguise.class, HeroDisguise.DURATION);
				GLog.w( Messages.get(CursedWand.class, "disguise") );
				return true;
			}
			return false;
		}
	}

	public static class SuperNova extends CursedEffect {
		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			SuperNovaTracker nova = new SuperNovaTracker();
			nova.arm(bolt.collisionPos, !positiveOnly);
			nova.attachTo(Dungeon.hero);
			if (positiveOnly){
				GLog.p(Messages.get(CursedWand.class, "supernova_positive"));
			} else {
				GLog.w(Messages.get(CursedWand.class, "supernova"));
			}

			return true;
		}
	}

	public static class SinkHole extends CursedEffect {

		@Override
		public boolean valid(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			//can't happen on floors where chasms aren't allowed
			if( Dungeon.bossLevel() || Dungeon.depth <= 0 || Dungeon.depth > 25 || Dungeon.branch != 0){
				return false;
			}
			return true;
		}

		@Override
		public void FX(Item origin, Char user, Ballistica bolt, Callback callback) {
			callback.call(); //no vfx
		}

		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			boolean[] passable = BArray.not( Dungeon.level.solid, null );
			BArray.or(passable, Dungeon.level.passable, passable);
			PathFinder.buildDistanceMap( user.pos, passable, 5 );
			ArrayList<Integer> positions = new ArrayList<>();
			for (int i = 0; i < PathFinder.distance.length; i++) {
				if (PathFinder.distance[i] < Integer.MAX_VALUE) {
					if (!Dungeon.level.solid[i] || Dungeon.level.passable[i]) {
						CellEmitter.floor(i).burst(PitfallParticle.FACTORY4, 8);
						positions.add(i);
					}
				}
			}
			PitfallTrap.DelayedPit p = Buff.append(Dungeon.hero, PitfallTrap.DelayedPit.class, 1);
			p.depth = Dungeon.depth;
			p.branch = Dungeon.branch;
			p.setPositions(positions);

			//effect does not harm hero/allies if positive only
			if (positiveOnly){
				p.ignoreAllies = true;
				GLog.p(Messages.get(CursedWand.class, "sinkhole_positive"));
			} else {
				GLog.w(Messages.get(CursedWand.class, "sinkhole"));
			}
			return true;
		}
	}

	public static class GravityChaos extends CursedEffect{

		@Override
		public void FX(Item origin, Char user, Ballistica bolt, Callback callback) {
			callback.call(); //no vfx
		}

		@Override
		public boolean effect(Item origin, Char user, Ballistica bolt, boolean positiveOnly) {
			Buff.append(user, GravityChaosTracker.class).positiveOnly = positiveOnly;
			Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
			if (positiveOnly){
				GLog.p(Messages.get(CursedWand.class, "gravity_positive"));
			} else {
				GLog.w(Messages.get(CursedWand.class, "gravity"));
			}
			return true;
		}
	}

}
