package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Berserk;
import java.util.Map;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfChallenge.ChallengeArena;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom.EternalFire;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.ETERNAL_FIRE_WALL;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.TERRAIN_COLLAPSE_WARNING;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.ETERNAL_FIRE_HEAT;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

import com.watabou.utils.Bundle;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Single-authority-thread projection of committed native events. Immutable frames
 * are safe to hand to a later transport; this class is not a network endpoint.
 * Only the team's observed terrain/visible NPCs and the recipient's own
 * inventory are published. Neither client can mutate gameplay by replaying them.
 */
public final class CoopWorldJournal {
    public enum EventType { INITIAL, HERO, WORLD, RECOVERY_COMPLETE, REJECTED_BOUNDARY, RESCUE_COMPLETE, RESCUE_CANCELLED, BLEEDOUT, VICTORY }

    public static final class Event {
        public final EventType type;
        public final long actionId, inputSequence;
        public final int actorId, from, to, targetId, targetCell;
        public final Kind kind;
        public final int castColor,shopTheftResult;
        private final int[] castTrace,displacements;
        public int[] castTrace(){return castTrace.clone();}
        public int[] displacements(){return displacements.clone();}
        private Event(EventType type, long actionId, long inputSequence,
                      int actorId, int from, int to, int targetId, int targetCell, Kind kind,int[] castTrace,int castColor,int[] displacements,int shopTheftResult) {
            this.type = type; this.actionId = actionId; this.inputSequence = inputSequence;
            this.actorId = actorId; this.from = from; this.to = to; this.targetId = targetId; this.targetCell = targetCell; this.kind = kind;
            this.castTrace=castTrace.clone();this.castColor=castColor;this.displacements=displacements.clone();this.shopTheftResult=shopTheftResult;
        }
    }

    public static final class Entity {
        public final int id, cell, hp, maxHp, slot, hunger, heroLevel, heroStrength, armorTier, summonOwnerSlot, summonTier, summonFadeTicks;
        public final String type, spriteType, alignment;
        public final String replicaAppearanceClass;
        public final int replicaAppearanceTier;
        public final boolean hostile, standby, following;
        public final float nextTime, recoveryStarted, recoveryEnd, bleedoutDeadline, guardUntil;
        public final long recoveryActionId, rescueActionId;
        public final Kind recoveryKind;
        public final CoopParty.Life life;
        public final float rescueStarted, rescueFinish;
        public final int rescueTargetSlot;
        public final List<String> buffs;
        public final int soulMarkOwners, runeMarkOwners, fixMarkOwners, shield;
        public final CoopCombatStats.Totals runCombat, floorCombat;
        private Entity(Char ch, int slot, CoopFloorDriver.Recovery recovery, float now, CoopParty party,boolean concealed) {
            id = ch.id(); cell = concealed?-1:ch.pos; hp = ch.HP; maxHp = ch.HT; this.slot = slot;
            shield=Math.max(0,ch.shielding());
            type = ch instanceof Hero ? ((Hero) ch).heroClass.name() : ch.getClass().getSimpleName();
            heroLevel = ch instanceof Hero ? ((Hero)ch).lvl : -1;
            heroStrength = !concealed&&slot>=0&&ch instanceof Hero?((Hero)ch).STR():-1;
            armorTier = !concealed&&ch instanceof Hero ? ((Hero)ch).tier() : -1;
            spriteType = ch instanceof Mob && ((Mob)ch).spriteClass != null ? ((Mob)ch).spriteClass.getSimpleName() : null;
            alignment = ch.alignment.name();
            summonOwnerSlot=party.slotOf(CoopParty.summonOwner(ch));
            summonTier=ch instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward
                    ? ((com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward)ch).tier : -1;
            summonFadeTicks=ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage
                    ?((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage)ch).fadeTicksForCoop():-1;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.HeroReplicaMob replica=
                    ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.HeroReplicaMob
                    ?(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tmobs.HeroReplicaMob)ch:null;
            replicaAppearanceClass=replica==null||replica.coopAppearanceClass()==null?null:replica.coopAppearanceClass().name();
            replicaAppearanceTier=replicaAppearanceClass==null?-1:replica.coopAppearanceTier();
            hostile = slot < 0 && Actor.isHostile(party.heroes()[0],ch);
            standby = slot >= 0 && party.inputs().standby(slot);
            following = slot >= 0 && party.inputs().follow(slot);
            Hunger h = slot < 0 || concealed ? null : ch.buff(Hunger.class);
            hunger = h == null ? -1 : h.hunger();
            life = slot < 0 ? CoopParty.Life.ACTIVE : party.life(slot);
            runCombat = slot < 0 ? null : party.combatStats().run(slot);
            floorCombat = slot < 0 ? null : party.combatStats().floor(slot, Dungeon.level);
            nextTime = life == CoopParty.Life.ACTIVE ? now + Math.max(0, ch.cooldown()) : -1;
            bleedoutDeadline = slot < 0 ? -1 : party.deadline(slot);
            guardUntil = slot < 0 ? -1 : party.guardUntil(slot);
            CoopParty.Rescue channel = party.rescue();
            if (concealed || slot < 0 || channel == null || channel.source != slot) channel = null;
            rescueActionId = channel == null ? 0 : channel.actionId;
            rescueStarted = channel == null ? -1 : channel.started;
            rescueFinish = channel == null ? -1 : channel.finish;
            rescueTargetSlot = channel == null ? -1 : channel.target;
            if(concealed)recovery=null;
            recoveryKind = recovery == null ? null : recovery.kind;
            recoveryActionId = recovery == null ? 0 : recovery.actionId;
            recoveryStarted = recovery == null ? -1 : recovery.started;
            // Derive from actual actor debt so a native time modification is reflected.
            recoveryEnd = recovery == null ? -1 : nextTime;
            ArrayList<String> names = new ArrayList<>();
            int markMask=0;
            if(!concealed)for(int owner=0;owner<2;owner++)if(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulMark.forHero(ch,party.heroes()[owner])!=null)markMask|=1<<owner;
            soulMarkOwners=markMask;
            int runeMask=0;
            if(!concealed)for(int owner=0;owner<2;owner++)if(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark.forHero(ch,party.heroes()[owner])!=null)runeMask|=1<<owner;
            runeMarkOwners=runeMask;
            int fixMask=0;
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki.Fix fix=ch.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki.Fix.class);
            if(!concealed&&fix!=null)for(int owner=0;owner<2;owner++)if(fix.markedBy(party.heroes()[owner]))fixMask|=1<<owner;
            fixMarkOwners=fixMask;
            if(!concealed)for (Buff buff : ch.buffs()) {
                // Trap custody is a personal item property, not a public combat buff.
                if(buff instanceof com.shatteredpixel.shatteredpixeldungeon.items.spells.ReclaimTrap.ReclaimedTrap)continue;
                String name=buff.getClass().getSimpleName();
                if(!("SoulMark".equals(name)||"RuneMark".equals(name)||"ShadowMark".equals(name))||!names.contains(name))names.add(name);
            }
            Collections.sort(names);
            buffs = Collections.unmodifiableList(names);
        }
    }

    public static final class AlchemyPlanView {
        public final int id,cost;
        public final String name;
        public final boolean resin;
        private final int[] materials;
        AlchemyPlanView(CoopAlchemy.Plan plan){id=plan.id;cost=plan.cost;name=plan.name;materials=plan.materialHandles.clone();resin=plan.recipe instanceof com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin.Recipe;}
        public int[] materials(){return materials.clone();}
    }
    public static final class InventoryItem {
        public final String knownType, displayName;
        public final int[] alchemyCosts;
        private final int[] resinApplyOffers;
        public int[] resinApplyOffers(){return resinApplyOffers.clone();}
        private final int[] staffImbueOffers;
        public final boolean staffImbuePreserve, staffImbueEmpty, staffMeleeBlocked;
        public int[] staffImbueOffers(){return staffImbueOffers.clone();}
        public final int energyPerUnit,toolkitCharge,toolkitWarmup,toolkitUpgradeLimit;
        public final int image, quantity, quickSlot, handle, displayedLevel, equipmentTier, strengthRequirement;
        public final boolean levelKnown, curseKnown, cursed;
        public final boolean sealDetachAllowed;
        private final int[] sealAffixOffers;
        public int[] sealAffixOffers(){return sealAffixOffers.clone();}
        public final boolean packageChoiceAllowed,sealAffixAllowed,sealAffixTarget,royalRuneAllowed,royalRuneTarget;
        public final String royalRuneDetails,stoneEnchantDetails;
        public final boolean stoneEnchantAllowed,stoneEnchantTarget;
        public final int royalStoneCost;
        public final boolean classArmorTransferAllowed,throwItemAllowed,throwPotionAllowed,bombThrowAllowed,honeyShatterAllowed,honeyThrowAllowed,honeyEatAllowed,masteryPotionAllowed,masteryTargetAllowed,dragonBreathAllowed;
        public final boolean reclaimTrapAllowed;
        public final String reclaimTrapStoredName;
        public final int inspirationTierMask;
        public final boolean seedBodyAllowed,seedEatAllowed,seedPlantAllowed,slimeMaterialAllowed,torchAllowed,ankhBlessAllowed,ankhBlessed,damageGearFixAllowed;
        public final boolean equipped, dropAllowed, unequipAllowed, drinkAllowed, eatAllowed, directScrollAllowed, unknownScrollAllowed, targetScrollAllowed, upgradeTargetAllowed, identifyTargetAllowed, removeCurseTargetAllowed, transmutationTargetAllowed;
        public final int equippedSlot, equipSlotMask, sealLevel, wandCharges, wandMaxCharges;
        public final boolean zapAllowed, wandChargesKnown, bowAllowed, tattekiAllowed, cloakAllowed, cloakActive, missileAllowed,shurikenThrowAllowed;
        public final int shurikenCharge,shurikenSoftCap;
        public final int tattekiBombs;
        public final boolean tattekiLoadAllowed,tattekiBombCandidate;
        public final int sprayCharge,sprayCap,ritualRemaining,ravenInspectCost;
        public final boolean ritualAttackAllowed,ritualStabAllowed;
        public final String sprayLoaded;
        public final boolean sprayAllowed,sprayEnergyAllowed,sprayPotionAllowed,sprayPotionCandidate,sprayConcentrated;
        public final float missileDurability,missileUseCost;
        public final boolean abilityAllowed,brawlerAllowed,brawlerActive,championSwapAllowed;
        public final int abilityCharges,abilityMaxCharges;
        public final float abilityPartialCharge,abilityCost;
        public final int cloakCharge, cloakMaxCharge;
        public final int chalicePrickMin,chalicePrickMax;
        public final int capeCharge;
        public final int eyeCharge,eyeDodges,eyeCapacity;
        public final boolean eyeActivateAllowed;
        public final int keyCharge,keyCap;
        public final boolean keyInsertAllowed;
        public final int droneCharge,droneCap,droneProductionCost,droneBlueprintMask;
        public final boolean droneMakeAllowed,droneCommandAllowed,droneUpgradeAllowed,droneProgramAllowed,droneScrollAllowed;
        public final int beaconCharge,beaconCap,beaconMarkerDepth,beaconMarkerCell;
        public final boolean beaconSetAllowed,beaconReturnAllowed,beaconZapAllowed;
        public final int armbandCharge,armbandMaxCharge;
        public final boolean armbandStealAllowed;
        public final int talismanCharge,talismanRange;
        public final boolean talismanScryAllowed;
        public final int chainsCharge,chainsSoftCap;
        public final boolean chainsCastAllowed;
        public final int hornCharge,hornMaxCharge,hornStoredEnergy,hornMealCharges;
        public final boolean hornFeedAllowed,hornFoodEligible;
        public final int hourglassCharge,hourglassMaxCharge;
        public final boolean hourglassFreezeAllowed,hourglassStopAllowed,hourglassStasisAllowed;
        public final boolean capeReleaseAllowed;
        public final int tomeCharge,tomeMaxCharge,tomeSpellMask;
        public final String zapAim;
        private InventoryItem(Item item, Hero owner,CoopParty party,int slot) {
            knownType = item.isIdentified() ? item.getClass().getSimpleName() : null;
            // Do not sample temporary buffedLvl during frame capture (some
            // native weapon/wand boosts can consume RNG). The view exposes the
            // known native level separately from the name and stack quantity.
            String name=item.name();
            if(item.cursedKnown&&item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff){
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment enchant=((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff)item).getEnchant();
                if(enchant instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive){
                    String heat=((com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive)enchant).coopHeatLabel();
                    if(!heat.isEmpty())name+=" · "+heat;
                }
            }
            if(item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.Waterskin.class)
                name+=" · "+((com.shatteredpixel.shatteredpixeldungeon.items.Waterskin)item).statusFor(owner);
            ankhBlessed=item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.Ankh.class
                    &&((com.shatteredpixel.shatteredpixeldungeon.items.Ankh)item).isBlessed();
            if(ankhBlessed)name+=" · 已祝福";
            com.shatteredpixel.shatteredpixeldungeon.items.spells.ReclaimTrap reclaim=
                    item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.spells.ReclaimTrap.class
                    &&party.ownerOf(item)==owner?(com.shatteredpixel.shatteredpixeldungeon.items.spells.ReclaimTrap)item:null;
            reclaimTrapAllowed=reclaim!=null&&reclaim.coopCanBegin(owner);
            reclaimTrapStoredName=reclaim==null?"":reclaim.coopStoredName(owner);
            if(!reclaimTrapStoredName.isEmpty())name+=" · "+reclaimTrapStoredName;
            displayName=name;
            levelKnown = item.levelKnown;
            displayedLevel = levelKnown ? item.level() : 0;
            // Native item info displays base tier and a +0 estimate when level
            // is unidentified. Never project the actual unidentified level.
            if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon){
                com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon gear=(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon)item;
                equipmentTier=gear.tier;strengthRequirement=gear.STRReq(displayedLevel);
            }else if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor){
                com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor gear=(com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor)item;
                equipmentTier=gear.tier;
                // Keep the unknown native level and random-mode offset private.
                int requirement=gear.STRReq(displayedLevel)+(levelKnown?gear.randomModeSTRReqOffset:0);
                // Armor glyph multiplier is non-consuming; never query weapon
                // enchant proc multipliers while capturing an inventory frame.
                if(item.cursedKnown
                        &&gear.glyph instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Leaden
                        &&gear.hasGlyph(com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Leaden.class,owner))
                    requirement+=(int)(2*com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph.genericProcChanceMultiplier(owner));
                strengthRequirement=requirement;
            }else{equipmentTier=-1;strengthRequirement=-1;}
            curseKnown = item.cursedKnown;
            cursed = curseKnown && item.cursed;
            image = party.privateVision()?item.image():item.image; quantity = item.quantity();
            quickSlot = owner.quickSlots().getSlot(item); equipped = item.isEquipped(owner);
            handle=party.itemAccess().inventoryHandle(item,owner,slot);
            ravenInspectCost=party.ravenInspectCost(owner,item);
            java.util.ArrayList<Integer> resinOffers=new java.util.ArrayList<>();
            if(item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin.class){
                for(Item target:owner.belongings.backpack){
                    int cost=((com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin)item).coopApplyCost(owner,target);
                    int targetHandle=cost>0?party.itemAccess().inventoryHandle(target,owner,party.slotOf(owner)):-1;
                    if(targetHandle>0){resinOffers.add(targetHandle);resinOffers.add(cost);}
                }
            }
            resinApplyOffers=new int[resinOffers.size()];for(int i=0;i<resinApplyOffers.length;i++)resinApplyOffers[i]=resinOffers.get(i);
            staffImbueOffers=party.itemAccess().staffImbueOffers(owner,item);
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff staff=
                    item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff
                    ?(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff)item:null;
            staffImbuePreserve=staffImbueOffers.length>0&&staff.coopPreservesWand(owner);
            staffImbueEmpty=staffImbueOffers.length>0&&staff.wand()==null;
            staffMeleeBlocked=staff!=null&&staff.cursedKnown&&!staff.coopMeleeAllowed();
            torchAllowed=party.torchAllowed(owner,item);
            ankhBlessAllowed=party.ankhBlessAllowed(owner,item);
            damageGearFixAllowed=party.damageGearFixAllowed(owner,item);
            dropAllowed=CoopItemAccess.supportsDrop(item,owner);
            throwItemAllowed=(dropAllowed||item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.Waterskin.class)&&item.coopGroundThrowAllowed(owner);
            alchemyCosts=CoopAlchemy.quotes(party,owner,item);energyPerUnit=CoopAlchemy.energyPerUnit(party,owner,item);
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.AlchemistsToolkit toolkit=
                    knownType!=null&&item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.artifacts.AlchemistsToolkit.class
                    ?(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.AlchemistsToolkit)item:null;
            toolkitCharge=toolkit==null?-1:toolkit.availableEnergy();
            toolkitWarmup=toolkit==null||!equipped?-1:toolkit.warmupPercent();
            toolkitUpgradeLimit=CoopAlchemy.toolkitUpgradeLimit(party,owner,item);
            equippedSlot=CoopEquipment.slot(owner,item);
            equipSlotMask=CoopEquipment.mask(owner,item);
            classArmorTransferAllowed=party.canTransferClassArmor(owner,item);
            com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal seal=item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor
                    ?((com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor)item).checkSeal():null;
            sealLevel=seal==null?-1:seal.trueLevel();
            unequipAllowed=CoopEquipment.canUnequip(owner,item);
            drinkAllowed=CoopConsumables.canDrink(owner,item);throwPotionAllowed=CoopConsumables.canThrow(owner,item);
            bombThrowAllowed=item instanceof com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb
                    &&((com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)item).coopThrowAllowed(owner);
            honeyShatterAllowed=CoopHoney.shatterAllowed(owner,item);
            honeyThrowAllowed=CoopHoney.throwAllowed(owner,item);
            honeyEatAllowed=CoopHoney.eatAllowed(owner,item);
            seedBodyAllowed=CoopSlime.bodyAllowed(owner,item);seedEatAllowed=CoopSlime.eatSeedAllowed(owner,item);
            seedPlantAllowed=CoopSlime.plantAllowed(owner,item);slimeMaterialAllowed=CoopSlime.materialAllowed(owner,item);
            masteryPotionAllowed=CoopConsumables.masteryPotionAllowed(owner,item);
            masteryTargetAllowed=CoopConsumables.masteryTargetAllowed(owner,item);
            inspirationTierMask=CoopConsumables.inspirationTierMask(owner,item);
            dragonBreathAllowed=CoopConsumables.canBreathe(owner,item);
            royalRuneAllowed=item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString
                    &&((com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString)item).coopRingRuneAllowed(owner)
                    ||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment
                    &&((com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment)item).coopRingRuneAllowed(owner);
            royalStoneCost=party.canTrade(owner)&&!party.hasPendingRead(owner)&&item instanceof com.shatteredpixel.shatteredpixeldungeon.items.stones.Runestone
                    ?((com.shatteredpixel.shatteredpixeldungeon.items.stones.Runestone)item).coopTransformCost(owner):-1;
            com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfKing royalRing=knownType!=null&&item instanceof com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfKing
                    ?(com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfKing)item:null;
            royalRuneTarget=royalRing!=null&&royalRing.coopRuneTarget(owner);
            royalRuneDetails=royalRing==null?"":royalRing.coopRuneDetails(owner);
            stoneEnchantAllowed=item instanceof com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment
                    &&((com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment)item).coopOrdinaryRuneAllowed(owner)
                    ||item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString
                    &&((com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.RuneString)item).coopOrdinaryRuneAllowed(owner);
            stoneEnchantTarget=party.stoneEnchantTarget(owner,item);
            stoneEnchantDetails=stoneEnchantTarget?CoopEquipment.stoneEnchantDetails(party,owner,item):"";
            packageChoiceAllowed=item instanceof com.shatteredpixel.shatteredpixeldungeon.items.SpecialPackage&&((com.shatteredpixel.shatteredpixeldungeon.items.SpecialPackage)item).coopChoiceAllowed(owner);
            sealAffixAllowed=item instanceof com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal&&((com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal)item).coopAffixAllowed(owner);
            sealAffixTarget=com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal.coopAffixTarget(owner,item);
            sealDetachAllowed=item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor&&((com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor)item).coopDetachSealAllowed(owner);
            java.util.ArrayList<Integer> sealTargets=new java.util.ArrayList<>();
            if(sealAffixAllowed)for(Item target:owner.belongings){
                int mask=((com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal)item).coopAffixMask(owner,target);
                int handle=mask>0?party.itemAccess().inventoryHandle(target,owner,party.slotOf(owner)):-1;
                if(handle>0){sealTargets.add(handle);sealTargets.add(mask);}
            }
            sealAffixOffers=new int[sealTargets.size()];for(int i=0;i<sealAffixOffers.length;i++)sealAffixOffers[i]=sealTargets.get(i);
            eatAllowed=com.shatteredpixel.shatteredpixeldungeon.items.food.Food.canCoopEat(owner,item);
            directScrollAllowed=CoopConsumables.canReadDirect(owner,item);
            unknownScrollAllowed=CoopConsumables.canReadUnknown(owner,item);
            targetScrollAllowed=CoopConsumables.canRead(owner,item);
            upgradeTargetAllowed=CoopConsumables.upgradeTarget(owner,item);
            identifyTargetAllowed=CoopConsumables.identifyTarget(owner,item);
            removeCurseTargetAllowed=CoopConsumables.removeCurseTarget(owner,item);
            transmutationTargetAllowed=CoopConsumables.transmutationTarget(owner,item);
            com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand wand=CoopWands.wand(item);
            zapAllowed=wand!=null&&wand.coopAimAllowed(owner);
            tattekiAllowed=item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki&&((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki)item).coopAimAllowed(owner);
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki cannon=item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki
                    ?(com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki)item:null;
            tattekiBombs=cannon==null?-1:cannon.bombnumber;
            tattekiLoadAllowed=cannon!=null&&cannon.coopLoadAllowed(owner);
            tattekiBombCandidate=com.shatteredpixel.shatteredpixeldungeon.items.weapon.Tatteki.coopBombCandidate(owner,item);
            bowAllowed=item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow&&((com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow)item).coopAimAllowed(owner);
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Shuriken_Box box=item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Shuriken_Box.class
                    ?(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Shuriken_Box)item:null;
            shurikenCharge=box!=null&&item.isIdentified()?box.coopCharge():-1;
            shurikenSoftCap=shurikenCharge>=0?box.coopSoftCap():-1;
            shurikenThrowAllowed=box!=null&&box.coopThrowAllowed(owner);
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.SprayGun spray=item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.SprayGun.class
                    ?(com.shatteredpixel.shatteredpixeldungeon.items.weapon.SprayGun)item:null;
            sprayCharge=spray==null?-1:spray.charges();sprayCap=spray==null?-1:spray.coopMaxCharges();
            sprayLoaded=spray==null?"":spray.coopLoaded();
            sprayConcentrated=spray!=null&&spray.coopConcentrated();
            sprayAllowed=spray!=null&&spray.coopSprayAllowed(owner);
            sprayEnergyAllowed=spray!=null&&spray.coopEnergyAllowed(owner);
            sprayPotionAllowed=spray!=null&&spray.coopPotionAllowed(owner);
            sprayPotionCandidate=com.shatteredpixel.shatteredpixeldungeon.items.weapon.SprayGun.coopPotionCandidate(owner,item);
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger dagger=item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger.class
                    ?(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger)item:null;
            ritualRemaining=dagger==null?-1:dagger.killsToRitual();
            ritualAttackAllowed=dagger!=null&&dagger.coopAttackAllowed(owner);
            ritualStabAllowed=dagger!=null&&dagger.coopStabAllowed(owner);
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows cloak=item instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows?(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows)item:null;
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood chalice=item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood.class?(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood)item:null;
            boolean prick=chalice!=null&&chalice.coopPrickAllowed(owner);
            chalicePrickMin=prick?chalice.minPrickDmg(owner):-1;
            chalicePrickMax=prick?chalice.maxPrickDmg(owner):-1;
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CapeOfThorns cape=item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CapeOfThorns.class?(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CapeOfThorns)item:null;
            capeCharge=cape!=null&&cape.isIdentified()&&!cape.cursed?cape.coopCharge():-1;
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass glass=item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass.class?(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass)item:null;
            hourglassCharge=glass!=null&&glass.isIdentified()&&!glass.cursed?glass.coopCharge():-1;
            hourglassMaxCharge=hourglassCharge>=0?glass.coopChargeCap():-1;
            hourglassFreezeAllowed=glass!=null&&glass.coopFreezeAllowed(owner);
            hourglassStopAllowed=glass!=null&&glass.coopStopAllowed(owner);
            hourglassStasisAllowed=glass!=null&&glass.coopStasisAllowed(owner);
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight talisman=item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight.class?(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight)item:null;
            talismanCharge=talisman!=null&&talisman.isIdentified()?talisman.coopCharge():-1;
            talismanRange=talismanCharge>=0?talisman.coopRange():-1;
            talismanScryAllowed=talisman!=null&&talisman.coopScryAllowed(owner);
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband armband=item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband.class?(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband)item:null;
            armbandCharge=armband!=null&&armband.isIdentified()?armband.coopCharge():-1;
            armbandMaxCharge=armbandCharge>=0?armband.coopChargeCap():-1;
            armbandStealAllowed=armband!=null&&armband.coopStealAllowed(owner);
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.PrecognitiveEye eye=item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.artifacts.PrecognitiveEye.class?(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.PrecognitiveEye)item:null;
            eyeCharge=eye!=null&&eye.isIdentified()?eye.coopCharge():-1;
            eyeCapacity=eyeCharge>=0?eye.coopDodgeCapacity():-1;
            eyeDodges=eyeCharge>=0&&eye.isEquipped(owner)?eye.coopStoredDodges(owner):-1;
            eyeActivateAllowed=eye!=null&&eye.coopActivateAllowed(owner);
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool tool=
                    knownType!=null&&item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.class
                            ?(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool)item:null;
            droneCharge=tool==null?-1:tool.coopCharge();
            droneCap=tool==null?-1:tool.coopCap();
            droneProductionCost=tool==null?-1:tool.coopProductionCost(owner);
            droneBlueprintMask=tool==null?0:Math.max(0,tool.coopBlueprintMask());
            droneMakeAllowed=tool!=null&&tool.coopMakeAllowed(owner);
            droneCommandAllowed=tool!=null&&tool.coopCommandAllowed(owner);
            droneUpgradeAllowed=tool!=null&&tool.coopUpgradeAllowed(owner);
            droneProgramAllowed=tool!=null&&tool.coopProgramAllowed(owner);
            droneScrollAllowed=com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.coopUpgradeScroll(owner,item);
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LloydsBeacon beacon=item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LloydsBeacon.class?(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LloydsBeacon)item:null;
            beaconCharge=beacon!=null&&beacon.isIdentified()?beacon.coopCharge():-1;
            beaconCap=beaconCharge>=0?beacon.coopCap():-1;
            beaconMarkerDepth=beaconCharge>=0?beacon.coopMarkerDepth():-1;
            beaconMarkerCell=beaconCharge>=0?beacon.coopMarkerCell():-1;
            beaconSetAllowed=beacon!=null&&beacon.coopSetHint(owner);
            beaconReturnAllowed=beacon!=null&&beacon.coopReturnHint(owner);
            beaconZapAllowed=beacon!=null&&beacon.coopZapAllowed(owner);
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SkeletonKey key=item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SkeletonKey.class?(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SkeletonKey)item:null;
            keyCharge=key!=null&&key.isIdentified()?key.coopCharge():-1;
            keyCap=keyCharge>=0?key.coopCap():-1;
            keyInsertAllowed=key!=null&&key.coopInsertAllowed(owner);
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.EtherealChains chains=item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.artifacts.EtherealChains.class?(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.EtherealChains)item:null;
            chainsCharge=chains!=null&&chains.isIdentified()?chains.coopCharge():-1;
            chainsSoftCap=chainsCharge>=0?chains.coopSoftCap():-1;
            chainsCastAllowed=chains!=null&&chains.coopCastAllowed(owner);
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty horn=item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty.class?(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty)item:null;
            hornCharge=horn!=null&&horn.isIdentified()?horn.coopCharge():-1;
            hornMaxCharge=hornCharge>=0?horn.coopChargeCap():-1;
            hornStoredEnergy=hornCharge>=0?horn.coopStoredEnergy():-1;
            hornMealCharges=horn==null?0:horn.coopMealCharges(owner);
            hornFeedAllowed=horn!=null&&horn.coopFeedAllowed(owner);
            hornFoodEligible=com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty.coopFoodEligible(owner,item);
            capeReleaseAllowed=cape!=null&&cape.coopReleaseAllowed(owner);
            cloakAllowed=cloak!=null&&cloak.coopCloakAllowed(owner);
            cloakActive=cloak!=null&&cloak.coopCloaked();
            cloakCharge=cloak!=null&&item.isIdentified()?cloak.coopCharge():-1;
            cloakMaxCharge=cloak!=null&&item.isIdentified()?cloak.coopChargeCap():-1;
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon missile=item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon?(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon)item:null;
            missileAllowed=missile!=null&&missile.coopThrowAllowed(owner);
            missileDurability=missile!=null&&missile.coopOrdinaryMissile()&&item.isIdentified()&&!missile.hasCrystalEnchantment()?missile.normalDurabilityLeft():-1;
            float cost=missileDurability>=0?missile.durabilityPerUse():-1;
            missileUseCost=Float.isFinite(cost)?cost:-1;
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon melee=item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon?(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon)item:null;
            com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon.Charger charger=melee!=null&&melee.coopAbilitySupported(owner)?owner.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon.Charger.class):null;
            abilityAllowed=melee!=null&&melee.coopAbilityAllowed(owner);
            championSwapAllowed=(equippedSlot==1||equippedSlot==2)&&party.championSwapAllowed(owner);
            brawlerAllowed=item instanceof com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce
                    &&((com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce)item).coopCanToggle(owner);
            com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce.BrawlersStance brawler=
                    brawlerAllowed?owner.buff(com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce.BrawlersStance.class):null;
            brawlerActive=brawler!=null&&brawler.active;
            abilityCharges=charger==null?-1:charger.charges;
            abilityMaxCharges=charger==null?-1:charger.chargeCap();
            abilityPartialCharge=charger==null||!Float.isFinite(charger.partialCharge)?-1:charger.partialCharge;
            float nativeAbilityCost=charger==null?-1:melee.abilityChargeUse(owner,null);
            abilityCost=Float.isFinite(nativeAbilityCost)?nativeAbilityCost:-1;
            com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome tome=item instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome?(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome)item:null;
            tomeCharge=tome!=null&&item.isIdentified()?tome.coopCharge():-1;
            tomeMaxCharge=tome!=null&&item.isIdentified()?tome.coopChargeCap():-1;
            tomeSpellMask=tome==null?0:CoopClericSpells.mask(owner,tome);
            zapAim=zapAllowed?wand.coopAim().name():null;
            wandChargesKnown=wand!=null&&wand.curChargeKnown;
            wandCharges=wandChargesKnown?wand.curCharges:-1;
            wandMaxCharges=wandChargesKnown?wand.maxCharges:-1;
        }
    }

    public static final class HeapView {
        public final int energyQuantity,energyHandle;
        public final int cell, image, ashQuantity, goldQuantity, keyQuantity, ashHandle, goldHandle, keyHandle, containerHandle, itemHandle, itemQuantity, pickupSlotMask;
        public final String type;
        public final boolean bombLit;
        private HeapView(Heap heap,CoopParty party,int recipient) {
            cell = heap.pos; type = heap.type.name();
            Item top = CoopItemAccess.selectedGroundItem(heap);
            bombLit=heap.type==Heap.Type.HEAP&&top instanceof com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb
                    &&((com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)top).coopLitPickupAllowed();
            switch(heap.type){
                case CHEST:image=com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.CHEST;break;
                case LOCKED_CHEST:image=com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.LOCKED_CHEST;break;
                case CRYSTAL_CHEST:image=com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.CRYSTAL_CHEST;break;
                case TOMB:image=com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.TOMB;break;
                case SKELETON:image=com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.BONES;break;
                case REMAINS:image=com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.REMAINS_CHEST;break;
                default:image=heap.type==Heap.Type.HEAP&&top!=null?(party.privateVision()?party.withKnowledgeView(party.heroes()[recipient],()->top.image()):top.image):0;
            }
            itemHandle=heap.type==Heap.Type.HEAP&&top!=null?party.itemAccess().groundHandle(top,heap.pos):-1;
            itemQuantity=itemHandle>0?top.quantity():0;
            int pickupMask=0;
            if(itemHandle>0) for(int slot=0;slot<2;slot++)
                if(CoopItemAccess.supportsPickupAt(top,party.heroes()[slot],cell))pickupMask|=1<<slot;
            pickupSlotMask=pickupMask;
            int ash = 0, gold = 0, keys = 0, energy=0;
            if (heap.type == Heap.Type.HEAP) for (Item item : heap.items) {
                if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.quest.SoulEmberSeal) ash += item.quantity();
                if (item.getClass() == com.shatteredpixel.shatteredpixeldungeon.items.Gold.class) gold += item.quantity();
                if (CoopParty.supportedKey(item)) keys += item.quantity();
                if(item.getClass()==com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal.class)energy+=item.quantity();
            }
            ashQuantity = ash; goldQuantity = gold; keyQuantity = keys;energyQuantity=energy;
            energyHandle=party.itemAccess().groundHandle(CoopItemAccess.sharedGroundItem(heap,Kind.PICKUP_ENERGY),heap.pos);
            containerHandle=party.itemAccess().containerHandle(heap,party.floorGeneration());
            ashHandle=party.itemAccess().groundHandle(CoopItemAccess.sharedGroundItem(heap,Kind.PICKUP_ASH),heap.pos);
            goldHandle=party.itemAccess().groundHandle(CoopItemAccess.sharedGroundItem(heap,Kind.PICKUP_GOLD),heap.pos);
            keyHandle=party.itemAccess().groundHandle(CoopItemAccess.sharedGroundItem(heap,Kind.PICKUP_KEY),heap.pos);
        }
    }

    /** Native boss bar has no coordinates, actor ID or unrevealed map information. */
    public static final class BossView {
        public final String name;
        public final int hp,maxHp,executionCharge,pylonsActivated,pylonsTotal;
        public final boolean supercharged;
        public final String huntressPhase,galeState,plantHuntState,activeBoon;
        public final int yogPhase;
        public final int kingPhase,kingShield,kingShieldMax,kingSummons,kingDeferred;
        public final boolean yogShielded;
        public final float momentum,momentumRecovery;
        private BossView(Mob boss){
            name=boss.name();hp=Math.max(0,boss.HP);maxHp=boss.HT;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RogueBoss.AbsoluteInvisibility invis=
                    boss.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RogueBoss.AbsoluteInvisibility.class);
            executionCharge=invis!=null && hp>maxHp/2?Math.max(0,Math.min(10,(int)invis.InvisibilityAttack)):-1;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RogueBoss.MomentumTime speed=
                    boss.buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RogueBoss.MomentumTime.class);
            momentum=speed==null?-1:speed.left;
            momentumRecovery=speed==null?-1:speed.recovery;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300 dm=boss instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300?(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300)boss:null;
            pylonsActivated=dm==null?-1:dm.pylonsActivated;pylonsTotal=dm==null?-1:dm.totalPylonsToActivate();supercharged=dm!=null&&dm.supercharged;
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuntressBoss hunt=boss instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuntressBoss?(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuntressBoss)boss:null;
            huntressPhase=hunt==null?null:hunt.phase().name();
            galeState=hunt==null?null:hunt.galeState().name();
            plantHuntState=hunt==null?null:hunt.plantHuntState().name();
            activeBoon=hunt==null||hunt.activeBoon()==null?"NONE":hunt.activeBoon().name();
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa yog=boss instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa?(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa)boss:null;
            yogPhase=yog==null?-1:yog.coopPhase();yogShielded=yog!=null&&yog.coopShielded();
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing king=boss instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing?(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing)boss:null;
            kingPhase=king==null?-1:king.coopPhase();kingShield=king==null?0:king.shielding();kingShieldMax=king==null?0:king.HT;
            kingSummons=king==null?0:king.coopSummonsMade();kingDeferred=king==null?0:king.coopDeferredDamage();
        }
    }

    public static final class TalentView {
        public final int id,tier,rank,max,metamorphTypeMask;
        public final boolean ported,upgradeAllowed;
        private TalentView(CoopParty party,Hero owner,Talent talent,int tier,int rank){
            id=talent.ordinal()+1;this.tier=tier;this.rank=rank;max=talent.maxPoints();
            ported=CoopParty.portedTalent(talent);
            upgradeAllowed=party.canUpgradeCoopTalent(owner,id,rank);
            metamorphTypeMask=CoopMetamorph.typeMask(owner,tier,talent);
        }
    }

    public static final class Frame {
        public final String stream, tilesTexture, waterTexture;
        public final CoopWarActions.View warMenu;
        public final CoopParty.RescueEligibility rescueEligibility;
        public final CoopParty.RecallEligibility recallEligibility;
        public final int recallMerchantId;
        public final int divinationSerial;
        public final List<String> divinationNames;
        private final int[] divinationImages;
        public int[] divinationImages(){return divinationImages.clone();}
        public final int pendingScrollToken,ankhOfferToken;
        public final boolean ankhConfirmed,ankhExpired;
        private final int[] ankhKeepHandles;
        public int[] ankhKeepHandles(){return ankhKeepHandles.clone();}
        public final String pendingScrollType,pendingScrollName;
        public final int metamorphOld,metamorphTier,metamorphRank;
        public final int stoneChoiceRank,stoneChoiceTarget;
        public final boolean stoneChoiceWeapon,stoneChoiceRoyal;
        private final String[] stoneChoices;
        public String[] stoneChoices(){return stoneChoices.clone();}
        private final int[] metamorphChoices;
        public int[] metamorphChoices(){return metamorphChoices.clone();}
        public final int selfStrength,selfExp,selfMaxExp;
        public final List<Integer> selfBuffIcons;
        public final List<com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.Row> selfBuffDetails;
        public final boolean selfBuffDetailsTruncated;
        public final long revision, inputEpoch, floorGeneration;
        public final int firstTransitionVote, secondTransitionVote;
        public final int slot, width, height, depth, branch, dueSlot;
        public final float time, decisionTime;
        public final boolean friendlyFire,firstFriendlyVote,secondFriendlyVote,privateVision;
        public final boolean selfSecretHint;
        public final boolean paused, partyFailed, partyWon, spectator, firstFinishVote, secondFinishVote;
        public final int amuletHolder,victoryDepth,ascentDepth;
        public final boolean ascending,firstAscentVote,secondAscentVote,firstReturnBossVote,secondReturnBossVote;
        public final int returnBossId;
        public final float ascentPressure;
        public final float victoryTime;
        public final int energy;
        public final boolean alchemyAvailable,alchemyReasonAllowed;
        public final int alchemyToolkitEnergy;
        public final int cameraTargetId, ashCredits, gold, recallPrice, ironKeys, goldenKeys, crystalKeys, wornKeys;
        public final CoopActorInputs.Mode mode;
        public final Event event;
        public final BossView boss;
        public final List<Entity> entities;
        public final List<InventoryItem> inventory;
        public final List<AlchemyPlanView> alchemyPlans;
        public final List<TalentView> talents;
        public final boolean masteryUnlocked,berserkAllowed,freerunAllowed;
        public final int momentumStacks,freerunTurns,freerunCooldown;
        public final boolean crownUnlocked,armorActionAllowed,armorTargeting;
        public final int armorAbility;
        public final float armorCharge,armorChargeUse;
        private final int[] availableArmorChoices;
        public int[] availableArmorChoices(){return availableArmorChoices.clone();}
        public final String subclass;
        public final float rage,fightStanceDuration;
        public final int fightStance;
        public final boolean fightStanceAllowed;
        public final float ninjaEnergy;
        public final int ninjaTransportMode,ninjaTransportCost,ninjaTaijutsuCost,ninjaThrowCost;
        public final boolean ninjaTransportAllowed,ninjaTaijutsuAllowed,ninjaThrowAllowed,ninjaThrowPending,ninjaThrowGasSafe,ninjaGasCaptureAllowed;
        private final int[] subclassChoices;
        public int[] subclassChoices(){return subclassChoices.clone();}
        private final int[] availableSubclasses;
        public int[] availableSubclasses(){return availableSubclasses.clone();}
        private final int[] talentPoints;
        public int[] talentPoints(){return talentPoints.clone();}
        public final List<CoopShopBook.OfferView> shopOffers;
        public final List<CoopShopBook.SaleView> shopSales;
        public final List<HeapView> visibleHeaps;
        public final int miningNpcId,miningSpireId,miningGeomancerId,miningQuestType,miningStairCell,miningStairGraphic,miningTransitionCell,miningTeamOre;
        public final boolean miningBossBeaten;
        private final int[] miningTargets;
        public int[] miningTargets(){return miningTargets.clone();}
        private final int[] disarmClues;
        public int[] disarmClues(){return disarmClues.clone();}
        private final int[] terrain, hazards, plants, traps, challengeArenas;
        private final boolean[] personal, team, renderFov;
        private Frame(String stream, long revision, int slot, Level level, Event event,
                      CoopParty party, CoopFloorDriver driver, int[] known,
                      List<Entity> entities, List<HeapView> heaps) {
            this.stream = stream; this.revision = revision; this.slot = slot; this.event = event;
            privateVision=party.privateVision();
            width = level.width(); height = level.height(); depth = Dungeon.depth; branch = Dungeon.branch;
            tilesTexture = level.tilesTex(); waterTexture = level.waterTex();
            floorGeneration = party.floorGeneration();
            int vote0=party.inputs().transitionVote(0),vote1=party.inputs().transitionVote(1);
            boolean[] recipientVision=party.disclosureFov(slot);
            // Votes contain a stair/pit coordinate, not just a readiness bit.
            firstTransitionVote=!privateVision||slot==0||visible(recipientVision,vote0)?vote0:-1;
            secondTransitionVote=!privateVision||slot==1||visible(recipientVision,vote1)?vote1:-1;
            friendlyFire=party.inputs().friendlyFire();firstFriendlyVote=party.inputs().friendlyVote(0);secondFriendlyVote=party.inputs().friendlyVote(1);
            inputEpoch = party.inputs().epoch(); paused = party.inputs().paused(); mode = party.inputs().mode();
            partyFailed = party.failed();
            partyWon=party.won();amuletHolder=party.amuletHolder();victoryDepth=party.victoryDepth();victoryTime=party.victoryTime();
            firstFinishVote=party.inputs().finishVote(0);secondFinishVote=party.inputs().finishVote(1);
            ascending=party.ascending();ascentPressure=party.ascentPressure();ascentDepth=ascending?com.shatteredpixel.shatteredpixeldungeon.Statistics.highestAscent:0;
            firstAscentVote=party.inputs().ascentVote(0);secondAscentVote=party.inputs().ascentVote(1);
            returnBossId=driver.recovery(0)==null&&driver.recovery(1)==null?party.eligibleReturnBoss(slot):-1;
            firstReturnBossVote=returnBossId>0&&party.inputs().returnBossVote(0)==returnBossId;
            secondReturnBossVote=returnBossId>0&&party.inputs().returnBossVote(1)==returnBossId;
            spectator = party.life(slot) == CoopParty.Life.LOST;
            selfSecretHint=party.floorForesight(slot);
            int cameraSlot = party.disclosureViewer(slot);
            cameraTargetId = party.heroes()[cameraSlot].id();
            // Normal/default: a common rendered map and views of discovered
            // non-party actors. Personal FOV still governs native actions.
            // A lost spectator keeps the existing survivor camera target.
            renderFov = party.disclosureFov(slot).clone();
            hazards = visibleHazards(level,renderFov);
            challengeArenas = visibleChallengeArenas(party,renderFov);
            plants=visiblePlants(level,renderFov);
            traps=visibleTraps(level,renderFov);
            ashCredits = party.ledger().seals(); gold = Dungeon.gold;energy=Dungeon.energy;alchemyAvailable=CoopAlchemy.available(party,party.heroes()[slot]);
            alchemyToolkitEnergy=CoopAlchemy.toolkitEnergy(party,party.heroes()[slot]);
            alchemyReasonAllowed=CoopAlchemy.reasonAllowed(party,party.heroes()[slot]);
            recallPrice = CoopResurrectionLedger.priceAt(depth);
            ironKeys = com.shatteredpixel.shatteredpixeldungeon.journal.Notes.keyCount(new com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey(depth));
            goldenKeys = com.shatteredpixel.shatteredpixeldungeon.journal.Notes.keyCount(new com.shatteredpixel.shatteredpixeldungeon.items.keys.GoldenKey(depth));
            crystalKeys = com.shatteredpixel.shatteredpixeldungeon.journal.Notes.keyCount(new com.shatteredpixel.shatteredpixeldungeon.items.keys.CrystalKey(depth));
            wornKeys = com.shatteredpixel.shatteredpixeldungeon.journal.Notes.keyCount(new com.shatteredpixel.shatteredpixeldungeon.items.keys.WornKey(depth));
            Mob assigned=com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar.authorityBoss();
            boss=assigned==null||(privateVision||assigned instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire||assigned instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer)
                    &&!visible(renderFov,assigned.pos)?null:new BossView(assigned);
            time = Actor.absoluteTime();
            Actor due = driver.due();
            // A scheduled hero completing native recovery is an automatic
            // boundary, not an input opportunity. Exploration alignment may
            // choose the other hero immediately after that completion.
            int candidate = due instanceof Hero && ((Hero)due).paralysed==0 ? party.inputs().slotOf((Hero) due) : -1;
            dueSlot = candidate>=0 && driver.recovery(candidate)==null ? candidate : -1;
            decisionTime = due == null ? time : time + Math.max(0, due.cooldown());
            terrain = privateVision?party.personalTerrain(cameraSlot):known.clone();
            personal = party.heroes()[slot].fieldOfView.clone(); team = renderFov.clone();
            this.entities = Collections.unmodifiableList(new ArrayList<>(entities));
            visibleHeaps = Collections.unmodifiableList(new ArrayList<>(heaps));
            Hero owner = party.heroes()[slot];
            miningTargets=party.miningTargets(owner);
            miningNpcId=party.miningNpcId(owner);
            miningSpireId=party.miningSpireId(owner);
            miningGeomancerId=party.miningGeomancerId(owner);
            miningStairCell=party.miningStairCell(owner);
            miningStairGraphic=party.miningStairGraphic(miningStairCell);
            miningTransitionCell=party.miningTransitionCell(owner,miningStairCell);
            miningTeamOre=party.miningTeamOre();
            miningQuestType=miningNpcId>0||miningTransitionCell>=0||miningTeamOre>=0
                    ?com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.Type():0;
            miningBossBeaten=miningTeamOre>=0&&com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.Quest.bossBeaten();
            java.util.BitSet clues=new java.util.BitSet(level.length());
            for(Heap heap:level.heaps.valueList())if(heap.type==Heap.Type.HEAP&&level.insideMap(heap.pos)&&terrain[heap.pos]>=0&&!team[heap.pos])
                for(Item item:heap.items)if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon
                        &&((com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon)item).disarmClueAt(owner,heap.pos)){clues.set(heap.pos);break;}
            disarmClues=new int[clues.cardinality()];int index=0;for(int c=clues.nextSetBit(0);c>=0;c=clues.nextSetBit(c+1))disarmClues[index++]=c;
            warMenu=party.warMenu(owner);
            rescueEligibility=party.rescueEligibility(owner,party.heroes()[1-slot]);
            CoopParty.RecallOffer recall=party.recallOffer(owner);
            recallEligibility=recall.eligibility;recallMerchantId=recall.merchantId;
            Item pendingRead=party.pendingReadSource(owner);
            CoopParty.DivinationReport report=party.divinationReport(slot);
            divinationSerial=report.serial;divinationNames=report.names;divinationImages=report.images();
            pendingScrollToken=party.pendingReadToken(owner);
            ankhOfferToken=party.ankhOfferToken(slot);ankhConfirmed=party.ankhConfirmed(slot);
            ankhExpired=party.ankhExpired(slot);ankhKeepHandles=party.ankhKeepHandles(slot);
            pendingScrollType=pendingRead==null?null:pendingRead.getClass().getSimpleName();
            pendingScrollName=pendingRead==null?null:pendingRead.name();
            CoopMetamorph.Selection morph=party.pendingMetamorph(owner);
            metamorphOld=morph==null?0:morph.old;metamorphTier=morph==null?0:morph.tier;metamorphRank=morph==null?0:morph.rank;
            metamorphChoices=morph==null?new int[0]:morph.choices.clone();
            com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.Selection stone=party.pendingStone(owner);
            stoneChoiceRank=stone==null?0:stone.rank;stoneChoiceWeapon=stone!=null&&stone.weapon;stoneChoiceRoyal=stone!=null&&stone.royal;
            stoneChoices=stone==null?new String[0]:stone.choices();
            Item stoneTarget=stone==null?null:stone.currentTarget(party,owner);
            stoneChoiceTarget=stoneTarget==null?-1:party.itemAccess().inventoryHandle(stoneTarget,owner,slot);
            selfStrength=owner.STR();selfExp=owner.exp;selfMaxExp=owner.maxExp();
            // Snapshot only the authenticated owner's actual visible Buffs.
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails detail=
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.capture(owner);
            selfBuffIcons=detail.icons;selfBuffDetails=detail.rows;selfBuffDetailsTruncated=detail.truncated;
            ArrayList<InventoryItem> inv = new ArrayList<>();
            for (Item item : owner.belongings) if(CoopItemAccess.inventoryAvailable(owner,item)) inv.add(new InventoryItem(item, owner,party,slot));
            inventory = Collections.unmodifiableList(inv);
            ArrayList<AlchemyPlanView> recipes=new ArrayList<>();
            for(CoopAlchemy.Plan plan:CoopAlchemy.plans(party,owner))recipes.add(new AlchemyPlanView(plan));
            alchemyPlans=Collections.unmodifiableList(recipes);
            masteryUnlocked=party.masteryUnlocked();
            crownUnlocked=party.crownUnlocked();
            armorAbility=party.armorAbilityIndex(owner);
            armorCharge=owner.belongings.armor instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor
                    ?((com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor)owner.belongings.armor).charge:0f;
            armorChargeUse=owner.armorAbility==null?0f:owner.armorAbility.chargeUse(owner);
            armorActionAllowed=party.canActivateArmorAbility(owner);
            armorTargeting=party.armorTargeting(owner);
            availableArmorChoices=java.util.stream.IntStream.rangeClosed(1,owner.heroClass.armorAbilities().length)
                    .filter(id->party.canChooseArmorAbility(owner,id)).toArray();
            subclass=owner.subClass.name();
            subclassChoices=java.util.Arrays.stream(owner.heroClass.subClasses()).mapToInt(c->c.ordinal()+1).toArray();
            availableSubclasses=java.util.Arrays.stream(owner.heroClass.subClasses()).filter(c->party.canChooseSubclass(owner,c)).mapToInt(c->c.ordinal()+1).toArray();
            Berserk rageBuff=owner.buff(Berserk.class);
            rage=owner.subClass==HeroSubClass.BERSERKER&&rageBuff!=null?rageBuff.ragePower():0f;
            berserkAllowed=party.canActivateBerserk(owner);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Momentum m=owner.subClass==HeroSubClass.FREERUNNER
                    ?owner.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Momentum.class):null;
            momentumStacks=m==null?0:m.stacks();
            freerunTurns=m==null?0:m.runningTurns();
            freerunCooldown=m==null?0:m.recoveryTurns();
            freerunAllowed=party.canActivateFreerun(owner);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FightStance stance=owner.subClass==HeroSubClass.COMBATMASTER
                    ?owner.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FightStance.class):null;
            fightStance=stance==null?-1:stance.stance;
            fightStanceDuration=stance==null?0:stance.duration;
            fightStanceAllowed=stance!=null&&party.canChangeFightStance(owner,fightStance==0?1:0,fightStance);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy ninja=
                    owner.subClass==HeroSubClass.NINJA_MASTER?owner.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.class):null;
            ninjaTransportMode=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Transported.coopMode(owner);
            ninjaEnergy=ninjaTransportMode<0||ninja==null?0:ninja.energy;
            ninjaTransportCost=ninjaTransportMode<0||ninja==null?0:
                    new com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Transported().energyCost(ninja);
            ninjaTransportAllowed=ninjaTransportMode>=0&&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Transported.coopAvailable(owner);
            ninjaTaijutsuCost=ninjaTransportMode<0||ninja==null?0:
                    new com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Taijutsu().energyCost(ninja);
            ninjaTaijutsuAllowed=ninjaTransportMode>=0&&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Taijutsu.coopAvailable(owner);
            ninjaThrowCost=ninjaTransportMode<0||ninja==null?0:
                    new com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Throw().energyCost(ninja);
            ninjaThrowAllowed=ninjaTransportMode>=0&&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Throw.coopAvailable(owner);
            ninjaThrowPending=ninjaTransportMode>=0&&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Throw.coopPrepared(owner);
            ninjaThrowGasSafe=ninjaTransportMode>=0&&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Throw.coopGasSafe(owner);
            ninjaGasCaptureAllowed=ninjaTransportMode>=0&&com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Throw.coopCaptureAllowed(owner);
            talentPoints=new int[4];
            ArrayList<TalentView> ownTalents=new ArrayList<>();
            for(int tier=1;tier<=Math.min(4,owner.talents.size());tier++){
                talentPoints[tier-1]=Math.max(0,owner.talentPointsAvailable(tier));
                for(Map.Entry<Talent,Integer> row:owner.talents.get(tier-1).entrySet()){
                    ownTalents.add(new TalentView(party,owner,row.getKey(),tier,row.getValue()));
                }
            }
            talents=Collections.unmodifiableList(ownTalents);
            if(privateVision){
                ArrayList<CoopShopBook.OfferView> offers=new ArrayList<>();
                for(CoopShopBook.OfferView offer:party.shopBook().views(level,slot)){
                    Entity merchant=find(entities,offer.shopId);
                    if(merchant!=null&&visible(renderFov,merchant.cell))offers.add(offer);
                }
                shopOffers=Collections.unmodifiableList(offers);
                ArrayList<CoopShopBook.SaleView> sales=new ArrayList<>();
                for(CoopShopBook.SaleView sale:party.shopBook().sales(level,slot)){
                    Entity merchant=find(entities,sale.shopId);
                    if(merchant!=null&&visible(renderFov,merchant.cell))sales.add(sale);
                }
                shopSales=Collections.unmodifiableList(sales);
            }else{
                shopOffers=party.shopBook().views(level,slot);
                shopSales=party.shopBook().sales(level,slot);
            }
        }
        public int[] terrain() { return terrain.clone(); }
        /** Flat [cell, bitmask] pairs, only in this recipient’s current render FOV. */
        public int[] hazards() { return hazards.clone(); }
        /** Flat [cell, owner bitmask] pairs, clipped to the recipient's camera. */
        public int[] challengeArenas() { return challengeArenas.clone(); }
        /** Flat [cell, native plant sprite index] pairs in current recipient vision. */
        public int[] plants(){return plants.clone();}
        /** Flat [cell, native terrain feature index] pairs; hidden trap identities are never sent. */
        public int[] traps(){return traps.clone();}
        public boolean[] personalFov() { return personal.clone(); }
        public boolean[] teamFov() { return team.clone(); }
        public boolean[] renderFov() { return renderFov.clone(); }
        public Entity entity(int id) {
            for (Entity e : entities) if (e.id == id) return e;
            return null;
        }
        public Entity player(int slot) {
            for (Entity e : entities) if (e.slot == slot) return e;
            return null;
        }
    }

    static int[] visibleTrace(int[] edges,boolean[] fov){
        int[] result=new int[edges.length];int n=0;
        for(int i=0;i+1<edges.length;i+=2){
            int a=edges[i],b=edges[i+1];
            if(a>=0&&b>=0&&a<fov.length&&b<fov.length&&fov[a]&&fov[b]){
                result[n++]=a;result[n++]=b;
            }
        }
        return Arrays.copyOf(result,n);
    }

    static int[] visibleDisplacements(int[] motions,boolean[] fov){
        int[] result=new int[motions.length];int n=0;
        for(int i=0;i+2<motions.length;i+=3){
            int a=motions[i+1],b=motions[i+2];
            if(a>=0&&b>=0&&a<fov.length&&b<fov.length&&fov[a]&&fov[b]){
                result[n++]=motions[i];result[n++]=a;result[n++]=b;
            }
        }
        return Arrays.copyOf(result,n);
    }

    /** Native environmental state; no invisible gas or fire cells leave the authority. */
    static int[] visiblePlants(Level level,boolean[] fov){
        int[] result=new int[level.plants.valueList().size()*2];int n=0;
        for(com.shatteredpixel.shatteredpixeldungeon.plants.Plant plant:level.plants.valueList()){
            if(plant.pos>=0&&plant.pos<fov.length&&fov[plant.pos]){
                result[n++]=plant.pos;result[n++]=plant.image;
            }
        }
        return Arrays.copyOf(result,n);
    }

    static int[] visibleTraps(Level level,boolean[] fov) {
        int[] pairs=new int[level.traps.valueList().size()*2];int n=0;
        for(int cell=0;cell<level.length();cell++){
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap t=level.traps.get(cell);
            if(t==null||!t.visible||t.pos!=cell||!fov[cell]
                    ||t.shape<0||t.shape>6||t.color<0||t.color>8)continue;
            pairs[n++]=t.pos;
            pairs[n++]=t.shape*16+(t.active?t.color:com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap.BLACK);
        }
        return Arrays.copyOf(pairs,n);
    }

    static int[] visibleChallengeArenas(CoopParty party,boolean[] fov) {
        int[] masks=new int[fov.length];
        for(int slot=0;slot<2;slot++){
            Hero hero=party.heroes()[slot];
            if(party.incapacitated(hero))continue;
            ChallengeArena arena=hero.buff(ChallengeArena.class);
            if(arena==null)continue;
            for(int cell:arena.coopArenaCells())
                if(cell>=0&&cell<fov.length&&fov[cell])masks[cell]|=1<<slot;
        }
        int n=0;
        for(int mask:masks)if(mask!=0)n++;
        int[] pairs=new int[n*2];
        for(int cell=0,i=0;cell<masks.length;cell++)if(masks[cell]!=0){
            pairs[i++]=cell;pairs[i++]=masks[cell];
        }
        return pairs;
    }

    static int[] visibleHazards(Level level,boolean[] fov) {
        int[] masks=new int[level.length()];
        for(Blob blob:level.blobs.values()){
            if(blob instanceof EternalFire){
                EternalFire fire=(EternalFire)blob;
                if(fire.volume>0)for(int cell=0;cell<masks.length;cell++)if(fov[cell]){
                    if(fire.flameAt(cell))masks[cell]|=ETERNAL_FIRE_WALL;
                    else if(!level.solid[cell]&&!level.pit[cell]&&fire.heatsCell(level,cell))masks[cell]|=ETERNAL_FIRE_HEAT;
                }
                continue;
            }
            int bit=blob instanceof CorrosiveGas?1:blob instanceof Fire||blob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno?2:blob instanceof ToxicGas?4:
                    blob instanceof ParalyticGas||blob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas?8:blob instanceof Freezing||blob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard?16:blob instanceof Web||blob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.RuneWeb?32:
                    blob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CursedFlame?64:
                    blob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu.FireAbility.FireBlob?256:
                    blob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu.ShockerAbility.ShockerBlob?512:
                    blob instanceof com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel.PylonEnergy?2048:
                    blob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity?1048576:
                    blob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ConfusionGas?2097152:
                    blob instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SkeletonKey.KeyWall?1<<28:
                    blob instanceof SmokeScreen?1<<29:blob instanceof StormCloud||blob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.slime.RapidWaterfall.RapidWater?1<<30:0;
            if(bit==0||blob.volume<=0||blob.cur==null)continue;
            for(int cell=0;cell<masks.length&&cell<blob.cur.length;cell++)
                if(fov[cell]&&blob.cur[cell]>0)masks[cell]|=bit;
        }
        if(level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel){
            com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel prison=(com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel)level;
            for(int cell=0;cell<masks.length;cell++)if(fov[cell]&&prison.coopTrapVisible(cell))masks[cell]|=128;
        }
        for(int c:com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.coopWarningCells(level))
            if(fov[c])masks[c]|=1024;
        for(Mob mob:level.mobs) for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu.BombAbility bomb:
                mob.buffs(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu.BombAbility.class)){
            if(bomb.bombPos<0||bomb.bombPos>=level.length())continue;
            com.watabou.utils.PathFinder.buildDistanceMap(bomb.bombPos,com.watabou.utils.BArray.not(level.solid,null),2);
            for(int cell=0;cell<masks.length;cell++)if(fov[cell]&&com.watabou.utils.PathFinder.distance[cell]<Integer.MAX_VALUE)masks[cell]|=1024;
        }
        for(Mob mob:level.mobs){
            if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SentryRoom.Sentry
                    && fov[mob.pos]){
                com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SentryRoom.Sentry sentry=
                        (com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SentryRoom.Sentry)mob;
                for(int cell=0;cell<masks.length;cell++)if(fov[cell]&&sentry.guardsFloor(level,cell))masks[cell]|=33554432;
            }
            if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer){
                int cell=((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer)mob).coopSummoningCell();
                if(cell>=0&&cell<masks.length&&fov[cell])masks[cell]|=16777216;
            }
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper.FallingGoldBuff gold:
                    mob.buffs(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper.FallingGoldBuff.class))
                for(int cell:gold.warningCells())if(cell>=0&&cell<masks.length&&fov[cell])
                    masks[cell]|=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatShoper.FALLING_GOLD_WARNING_MASK;
            if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.Thymor)
                for(int cell:((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.Thymor)mob).coopWarningCells())
                    if(cell>=0&&cell<masks.length&&fov[cell])
                        masks[cell]|=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldBoss.Thymor.CURSE_WARNING_MASK;
            if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer)
                for(int cell:((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer)mob).coopThrowWarningCells())
                    if(cell>=0&&cell<masks.length&&fov[cell])masks[cell]|=TERRAIN_COLLAPSE_WARNING;
            if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper)
                for(int cell:((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper)mob).coopThrowWarningCells())
                    if(cell>=0&&cell<masks.length&&fov[cell])masks[cell]|=TERRAIN_COLLAPSE_WARNING;
            if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire)
                for(int cell:((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire)mob).coopWarningCells())
                    if(cell>=0&&cell<masks.length&&fov[cell])masks[cell]|=TERRAIN_COLLAPSE_WARNING;
            if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo)
                for(int cell:((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo)mob).coopWarningCells())
                    if(cell>=0&&cell<masks.length&&fov[cell])masks[cell]|=4194304;
            if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WarriorBoss)
                for(int cell:((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WarriorBoss)mob).coopWarningCells())
                    if(cell>=0&&cell<masks.length&&fov[cell])masks[cell]|=8388608;
            if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing)
                for(int cell:((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing)mob).coopSummoningCells())
                    if(cell>=0&&cell<masks.length&&fov[cell])masks[cell]|=65536;
            if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa)
                for(int cell:((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa)mob).coopBeamWarningCells())
                    if(cell>=0&&cell<masks.length&&fov[cell])masks[cell]|=131072;
            if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa.YogEye)
                for(int cell:((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa.YogEye)mob).coopWarningCells())
                    if(cell>=0&&cell<masks.length&&fov[cell])masks[cell]|=262144;
            if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa.YogRipper){
                int cell=((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa.YogRipper)mob).coopWarningCell();
                if(cell>=0&&cell<masks.length&&fov[cell])masks[cell]|=524288;
            }
            if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuntressBoss){
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuntressBoss hunt=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuntressBoss)mob;
                for(int cell:hunt.coopGaleWarningCells())if(cell>=0&&cell<masks.length&&fov[cell])masks[cell]|=16384;
                int cell=hunt.markedPlantCell();
                if(hunt.plantHuntState()==com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuntressBoss.PlantHuntState.SELECTED
                        &&cell>=0&&cell<masks.length&&fov[cell])masks[cell]|=32768;
            }
            if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pylon)
                for(int cell:((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pylon)mob).nextShockCells())
                    if(cell>=0&&cell<masks.length&&fov[cell])masks[cell]|=8192;
            // Native delayed Gnoll rockfall is a different buff family from
            // DM300.FallingRockBuff. Project only disclosed pending cells.
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.GnollRockFall rock:
                    mob.buffs(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer.GnollRockFall.class))
                for(int cell:rock.warningCells())if(cell>=0&&cell<masks.length&&fov[cell])masks[cell]|=TERRAIN_COLLAPSE_WARNING;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300.FallingRockBuff rock:
                    mob.buffs(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300.FallingRockBuff.class))
                for(int cell:rock.warningCells())if(cell>=0&&cell<masks.length&&fov[cell])masks[cell]|=TERRAIN_COLLAPSE_WARNING;
        }
        // Native construction uses a shared floor clock but no global
        // targeted-cell rendering state.  Publish only current recipient FOV.
        com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerConstructionController construction =
                com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerConstructionController.active();
        if (construction != null) for (int cell : construction.warningCells())
            if (cell >= 0 && cell < masks.length && fov[cell]) masks[cell] |= TERRAIN_COLLAPSE_WARNING;
        // DelayedPit is originally a one-turn environmental warning; project
        // its existing visible geometry before damage, including when its
        // owning seat has become incapacitated.
        if(CoopParty.active()!=null)for(Actor a:Actor.all()){
            if(!(a instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap.DelayedPit))continue;
            com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap.DelayedPit pit=
                    (com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap.DelayedPit)a;
            if(pit.depth!=Dungeon.depth||pit.branch!=Dungeon.branch||pit.positions==null)continue;
            for(int cell:pit.positions)
                if(cell>=0&&cell<masks.length&&fov[cell]&&level.insideMap(cell)&&(!level.solid[cell]||level.passable[cell]))
                    masks[cell]|=TERRAIN_COLLAPSE_WARNING;
        }
        int count=0;for(int mask:masks)if(mask!=0)count++;
        int[] out=new int[count*2];int n=0;
        for(int cell=0;cell<masks.length;cell++)if(masks[cell]!=0){out[n++]=cell;out[n++]=masks[cell];}
        return out;
    }

    private final String stream = UUID.randomUUID().toString();
    private static final int LIMIT = 64;
    private final CoopParty party;
    private final CoopFloorDriver driver;
    private final Level floor;
    private final long generation;
    private final int[] known;
    private final ArrayDeque<Frame[]> history = new ArrayDeque<>();
    private final Frame[] disclosedFrames=new Frame[2];
    private long revision;

    CoopWorldJournal(CoopParty party, CoopFloorDriver driver) { this(party,driver,null); }
    CoopWorldJournal(CoopParty party, CoopFloorDriver driver,Bundle saved) {
        this.party = party; this.driver = driver; floor = Dungeon.level; generation = party.floorGeneration();
        if(saved==null){known = new int[floor.length()]; Arrays.fill(known, -1);}
        else{
            known=saved.getIntArray("known");revision=saved.getLong("revision");
            if(known==null||known.length!=floor.length()||revision<0||revision>=Long.MAX_VALUE-1)
                throw new IllegalArgumentException("Invalid saved journal");
            for(int tile:known)if(tile< -1||tile>=Terrain.flags.length)throw new IllegalArgumentException("Invalid saved terrain");
        }
        capture(EventType.INITIAL, null, null, 0, -1, -1, -1, -1);
    }
    Bundle checkpoint(){Bundle b=new Bundle();b.put("known",known);b.put("revision",revision);return b;}

    public long nextRevision() { return revision + 1; }

    /** Routing consumes exactly the latest per-seat committed or resync disclosure.
     * It must not call snapshot/refresh object handles or read hidden geometry. */
    Frame lastDisclosed(int slot) {
        validateSlot(slot);
        return disclosedFrames[slot];
    }


    void commit(EventType type, Actor actor, Kind kind, long actionId, long inputSequence,
                int from, int to, int target) {
        revision++;
        capture(type, actor, kind, actionId, inputSequence, from, to, target);
    }

    private void capture(EventType type, Actor actor, Kind kind, long actionId, long inputSequence,
                         int from, int to, int target) {
        if (party != CoopParty.active() || floor != Dungeon.level || generation != party.floorGeneration())
            throw new IllegalStateException("Stale journal");
        updateKnown(party.takeCoopMapping(),party.takeCoopMappedCells());
        party.shopBook().refresh(floor);
        party.itemAccess().refresh(party,floor);
        party.shopBook().refreshSales(floor);
        party.shopBook().refreshThefts(floor);
        Frame[] previous = history.peekLast();
        Char source = actor instanceof Char ? (Char) actor : actor instanceof Buff ? ((Buff) actor).target
                : actor instanceof CoopParty.TimedEvent ? party.heroes()[((CoopParty.TimedEvent)actor).source] : null;
        int sourceId = source == null ? 0 : source.id();
        CoopParty.WandTrace trace=party.takeWandTrace(source,type==EventType.HERO&&(kind==Kind.SHADOW_CLONE_SWAP||kind==Kind.DARK_HOOK||kind==Kind.NINJA_TAIJUTSU||kind==Kind.TARGET_ARMOR_ABILITY||kind==Kind.ACTIVATE_ARMOR_ABILITY||kind==Kind.ZAP_WAND || kind==Kind.CAST_BEACON || kind==Kind.BEACON_RETURN || kind==Kind.CAST_CHAINS || kind==Kind.KEY_INSERT || kind==Kind.SCRY_TALISMAN || kind==Kind.STEAL_ENEMY||kind==Kind.SHOOT_BOW || kind==Kind.SHOOT_TATTEKI || kind==Kind.THROW_SHURIKEN||kind==Kind.SPRAY_GUN||(kind!=null&&kind.ritualAction())||kind==Kind.THROW_MISSILE || kind == Kind.THROW_ITEM || kind==Kind.THROW_POTION || kind == Kind.THROW_BOMB||kind==Kind.RECLAIM_TRAP||kind==Kind.DRAGON_BREATH||(kind!=null&&kind.honeyAction())||kind==Kind.GUIDING_LIGHT||kind==Kind.BLESS_SPELL) || type==EventType.WORLD&&(source instanceof CoopParty.OwnedSummon||source instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SentryRoom.Sentry));
        int theft=party.shopBook().takeTheftReceipt();
        if(theft!=0&&(type!=EventType.HERO||kind!=Kind.STEAL_OFFER))
            throw new IllegalStateException("Orphaned committed theft receipt");
        Frame[] pair = new Frame[2];
        for (int slot = 0; slot < 2; slot++) {
            long seq = source == party.heroes()[slot] ? inputSequence : -1;
            boolean[] disclosure=party.disclosureFov(slot);
            List<Entity> entities=entities(slot);
            List<HeapView> heaps=heaps(slot);
            Entity before = previous == null ? null : previous[slot].entity(sourceId);
            Entity after = find(entities, sourceId);
            // A hidden teammate's HUD entity has no spatial identity.
            if(party.privateVision()){
                if(before!=null&&before.cell<0)before=null;
                if(after!=null&&after.cell<0)after=null;
            }
            // Never leak an unseen enemy's actor ID, exact origin, destination or type.
            int publicId = before == null && after == null ? 0 : sourceId;
            int publicFrom = publicId == 0 ? -1 : from >= 0 ? from : before == null ? -1 : before.cell;
            int publicTo = publicId == 0 ? -1 : to >= 0 ? to : after == null ? -1 : after.cell;
            if(party.privateVision()&&source!=party.heroes()[slot]){
                if(before==null||publicFrom!=before.cell)publicFrom=-1;
                if(after==null||publicTo!=after.cell)publicTo=-1;
                if(publicFrom<0&&publicTo<0)publicId=0;
            }
            int publicTarget = (kind==null||!kind.warAction()) && kind != Kind.UNLOCK && kind != Kind.MINE_TERRAIN && kind != Kind.OPEN_CHEST && kind != Kind.BUY_OFFER && kind != Kind.STEAL_OFFER && kind != Kind.SELL_OFFER && kind != Kind.EQUIP_ITEM && kind != Kind.UNEQUIP_ITEM && kind != Kind.DRINK_POTION && kind != Kind.LIGHT_TORCH && kind != Kind.BLESS_ANKH && kind != Kind.FIX_DAMAGE_GEAR && kind != Kind.ALCHEMY_REASON && (kind==null||!kind.selectorPotionAction()&&!kind.freemanAction()&&!kind.princessAction()&&!kind.sprayAction()&&!kind.ritualAction()) && kind != Kind.RAVENS_INSPECT && kind != Kind.READ_SCROLL && kind != Kind.READ_TARGET_SCROLL && (kind==null||!kind.pendingScrollAction()) && kind != Kind.ZAP_WAND && kind != Kind.CAST_CHAINS && kind != Kind.KEY_INSERT && kind != Kind.SCRY_TALISMAN && kind != Kind.STEAL_ENEMY && kind != Kind.SHOOT_BOW && kind != Kind.SHOOT_TATTEKI && kind != Kind.LOAD_TATTEKI && kind != Kind.THROW_SHURIKEN && kind != Kind.TOGGLE_CLOAK && kind != Kind.PRICK_CHALICE && kind != Kind.RELEASE_CAPE && kind != Kind.ACTIVATE_EYE && (kind==null||!kind.beaconAction()) && kind != Kind.HOURGLASS_FREEZE && kind != Kind.HOURGLASS_STOP && kind != Kind.HOURGLASS_STASIS && (kind==null||!kind.hornAction()) && kind != Kind.UPGRADE_TALENT && kind != Kind.SET_QUICK_SLOT && kind != Kind.TRANSFER_CLASS_ARMOR && kind != Kind.CHOOSE_ARMOR_ABILITY && kind != Kind.DARK_HOOK && kind != Kind.TARGET_ARMOR_ABILITY && kind != Kind.ACTIVATE_ARMOR_ABILITY && kind != Kind.CHOOSE_SUBCLASS && kind != Kind.SUBCLASS_PRISM && kind != Kind.STAFF_IMBUE && kind != Kind.RESIN_APPLY && kind != Kind.DETACH_SEAL && kind != Kind.ACTIVATE_BERSERK && kind != Kind.ACTIVATE_FREERUN && kind != Kind.CHOOSE_FIGHT_STANCE && (kind==null||!kind.ninjaAction()) && kind != Kind.THROW_MISSILE && kind != Kind.THROW_ITEM && kind != Kind.THROW_POTION && kind != Kind.THROW_BOMB && kind != Kind.RECLAIM_TRAP && kind != Kind.DRAGON_BREATH && (kind==null||!kind.honeyAction()) && (kind==null||!kind.droneAction()&&!kind.slimeAction()) && kind != Kind.WEAPON_ABILITY && (kind==null||!kind.clericSpell()) && (find(entities, target) != null || previous != null && previous[slot].entity(target) != null) ? target : -1;
            if(party.privateVision()){
                Entity visibleTarget=find(entities,publicTarget);
                if(visibleTarget==null||visibleTarget.cell<0)publicTarget=-1;
            }
            int targetCell = kind == Kind.UNLOCK || kind == Kind.MINE_TERRAIN || kind == Kind.OPEN_CHEST ? target
                    : (kind == Kind.DARK_HOOK || kind == Kind.NINJA_TRANSPORT || kind == Kind.TARGET_ARMOR_ABILITY || kind == Kind.ZAP_WAND || kind == Kind.CAST_CHAINS || kind == Kind.KEY_INSERT || kind == Kind.CAST_BEACON || kind == Kind.SCRY_TALISMAN || kind == Kind.STEAL_ENEMY || kind == Kind.SHOOT_BOW || kind == Kind.SHOOT_TATTEKI || kind == Kind.THROW_SHURIKEN || kind == Kind.SPRAY_GUN || (kind!=null&&kind.ritualAction()) || kind == Kind.THROW_MISSILE || kind == Kind.THROW_ITEM || kind == Kind.THROW_POTION || kind == Kind.THROW_BOMB || kind == Kind.RECLAIM_TRAP || kind == Kind.DRAGON_BREATH || kind == Kind.HONEY_THROW || kind == Kind.DRONE_GUIDE || kind == Kind.WEAPON_ABILITY || (kind!=null&&kind.clericSpell())) && target>=0 && target<floor.length() && disclosure[target] ? target
                    : kind == Kind.PICKUP_ITEM || kind == Kind.DROP_ITEM ? publicTo : -1;
            if(party.privateVision()&&!visible(disclosure,targetCell))targetCell=-1;
            int[] edges=trace==null?new int[0]:visibleTrace(trace.edges,disclosure);
            int[] pushes=trace==null?new int[0]:visibleDisplacements(trace.displacements,disclosure);
            if(party.privateVision()){
                int[] filtered=new int[pushes.length];int n=0;
                for(int i=0;i<pushes.length;i+=3){
                    Entity moved=find(entities,pushes[i]);
                    if(moved!=null&&moved.cell>=0){filtered[n++]=pushes[i];filtered[n++]=pushes[i+1];filtered[n++]=pushes[i+2];}
                }
                pushes=java.util.Arrays.copyOf(filtered,n);
            }
            Event event = new Event(type, actionId, seq, publicId, publicFrom, publicTo, publicTarget, (kind==Kind.UNLOCK||kind==Kind.MINE_TERRAIN||kind==Kind.OPEN_CHEST||kind==Kind.NINJA_TRANSPORT||kind==Kind.TARGET_ARMOR_ABILITY||kind==Kind.SCRY_TALISMAN || kind==Kind.STEAL_ENEMY||kind==Kind.SHOOT_BOW || kind==Kind.SHOOT_TATTEKI||kind==Kind.THROW_SHURIKEN||kind==Kind.SPRAY_GUN||(kind!=null&&kind.ritualAction())||kind==Kind.THROW_MISSILE || kind == Kind.THROW_ITEM || kind==Kind.THROW_POTION || kind == Kind.THROW_BOMB||kind==Kind.RECLAIM_TRAP||kind==Kind.DRAGON_BREATH||kind==Kind.HONEY_THROW||kind==Kind.DRONE_GUIDE||kind==Kind.WEAPON_ABILITY||(kind!=null&&kind.clericSpell()))&&targetCell>=0&&(targetCell>=disclosure.length||!disclosure[targetCell])?-1:targetCell, kind,edges,trace==null||party.privateVision()&&edges.length==0?0:trace.color,pushes,theft);
            if((kind!=null&&kind.ankhDecision()&&source!=party.heroes()[slot])
                    ||party.privateVision()&&source!=party.heroes()[slot]&&publicId==0&&type!=EventType.INITIAL&&type!=EventType.VICTORY)
                event=new Event(EventType.WORLD,actionId,-1,0,-1,-1,-1,-1,null,new int[0],0,new int[0],0);
            else if(party.privateVision()&&source!=party.heroes()[slot]&&theft!=0)
                event=new Event(type,actionId,-1,publicId,publicFrom,publicTo,publicTarget,targetCell,kind,edges,edges.length==0?0:trace.color,pushes,0);
            pair[slot] = new Frame(stream, revision, slot, floor, event, party, driver, known, entities, heaps);
        }
        history.addLast(pair);
        System.arraycopy(pair,0,disclosedFrames,0,2);
        while (history.size() > LIMIT) history.removeFirst();
    }

    /** Current full state for a (re)joining local recipient, including live pause/epoch. */
    public Frame snapshot(int slot) {return snapshot(slot,true);}
    /** Full resync discards prior geometry; current committed publication retains
     * the already recipient-redacted event for that revision. */
    public Frame snapshot(int slot,boolean resync) {
        validateSlot(slot);
        if (party != CoopParty.active() || floor != Dungeon.level || generation != party.floorGeneration()) throw new IllegalStateException("Stale journal");
        Event recent = history.peekLast()[slot].event;
        // A resync is current state, not replay of previously authorized geometry.
        if(party.privateVision()&&resync)recent=new Event(EventType.WORLD,recent.actionId,-1,0,-1,-1,-1,-1,null,new int[0],0,new int[0],0);
        updateKnown(party.takeCoopMapping(),party.takeCoopMappedCells());
        party.shopBook().refresh(floor);
        party.itemAccess().refresh(party,floor);
        party.shopBook().refreshSales(floor);
        party.shopBook().refreshThefts(floor);
        Frame frame=new Frame(stream, revision, slot, floor, recent, party, driver, known, entities(slot), heaps(slot));
        disclosedFrames[slot]=frame;
        return frame;
    }

    /** Ordered retained frames after an acknowledged revision; null means full resync. */
    public List<Frame> after(int slot, long acknowledged) {
        validateSlot(slot);
        if (acknowledged < history.peekFirst()[slot].revision - 1 || acknowledged > revision) return null;
        ArrayList<Frame> result = new ArrayList<>();
        for (Frame[] pair : history) if (pair[slot].revision > acknowledged) result.add(pair[slot]);
        return Collections.unmodifiableList(result);
    }

    private void validateSlot(int slot) {
        if (slot < 0 || slot > 1) throw new IllegalArgumentException("slot");
    }
    private void updateKnown(boolean mappedNow,java.util.BitSet mappingCells) {
        for (int cell = 0; cell < known.length; cell++) {
            if (!floor.heroFOV[cell] && !floor.visited[cell] && !floor.mapped[cell]) {
                known[cell] = -1;
                continue;
            }
            if (!floor.heroFOV[cell] && known[cell] >= 0 && !((mappedNow&&floor.mapped[cell])||mappingCells.get(cell)&&(floor.mapped[cell]||floor.visited[cell]))) continue;
            int tile = floor.map[cell];
            // Original hidden door/trap geometry must remain concealed.
            known[cell] = tile == Terrain.SECRET_DOOR ? Terrain.WALL : tile == Terrain.SECRET_TRAP ? Terrain.EMPTY : tile;
        }
    }
    private static boolean visible(boolean[] fov,int cell){return cell>=0&&cell<fov.length&&fov[cell];}
    private List<Entity> entities(int recipient) {
        ArrayList<Entity> all = new ArrayList<>();
        boolean[] disclosure=party.disclosureFov(recipient);
        Hero[] heroes = party.heroes();
        float now = Actor.absoluteTime();
        for (int slot = 0; slot < 2; slot++) all.add(new Entity(heroes[slot], slot, driver.recovery(slot), now, party,
                party.privateVision()&&slot!=recipient&&!visible(disclosure,heroes[slot].pos)));
        for (Char ch : Actor.chars()) {
            boolean friendlyMirror=ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage
                    &&ch.alignment==Char.Alignment.ALLY
                    &&party.contains(((CoopParty.OwnedSummon)ch).summonOwner());
            boolean prism=ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage;
            boolean afterimage=ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint.AfterImage;
            if((prism||afterimage)&&!party.contains(((CoopParty.OwnedSummon)ch).summonOwner()))continue;
            boolean fadingPrism=prism&&ch.isActive();
            if (party.contains(ch) || !ch.isAlive()&&!fadingPrism || ch.invisible != 0&&!friendlyMirror || ch.pos < 0
                    || ch.pos >= floor.length() || !disclosure[ch.pos]
                    || ch instanceof Mob && !((Mob)ch).isVisibleEnemyForHero()) continue;
            all.add(new Entity(ch, -1, null, now, party,false));
        }
        all.sort(Comparator.comparingInt(e -> e.id));
        return all;
    }
    private List<HeapView> heaps(int recipient) {
        ArrayList<HeapView> result = new ArrayList<>();
        boolean[] disclosure=party.disclosureFov(recipient);
        for (Heap heap : floor.heaps.valueList()) if (visible(disclosure,heap.pos)&&!heap.isEmpty()) result.add(new HeapView(heap,party,recipient));
        result.sort(Comparator.comparingInt(h -> h.cell));
        return result;
    }
    private static Entity find(List<Entity> entities, int id) {
        for (Entity e : entities) if (e.id == id) return e;
        return null;
    }
}
