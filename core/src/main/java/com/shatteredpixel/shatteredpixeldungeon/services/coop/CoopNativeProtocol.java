package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopCombatStats;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopShopBook;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWorldJournal;
import java.nio.charset.StandardCharsets;

/** Versioned explicit wire projection: only journal fields intended for this recipient.
 * No reflection or native live-world objects enter a packet. */
public final class CoopNativeProtocol {
    public static final int VERSION=86;
    public static final int ETERNAL_FIRE_WALL=1<<26, ETERNAL_FIRE_HEAT=1<<27;
    public static final int KEY_WALL=1<<28;
    public static final int SMOKE_SCREEN=1<<29, STORM_CLOUD=1<<30;
    // Both native falling rocks and imminent floor collapse warn of dangerous terrain.
    public static final int TERRAIN_COLLAPSE_WARNING=4096;
    public static final int HAZARD_MASK=Integer.MAX_VALUE;
    // The selected Huntress plant is a tactical objective, not a damaging
    // cell. Supportive fog and water are also display-only for auto-pathing;
    // other disclosed hazard flags prevent unattended movement.
    public static final int AUTO_PATH_CAUTION_MASK=HAZARD_MASK&~((1<<15)|SMOKE_SCREEN|STORM_CLOUD);
    public static final int MAX_REQUEST=8192;
    public static final int MAX_FRAME=CoopWireClient.MAX_NATIVE_FRAME;
    private CoopNativeProtocol(){}

    public static JsonValue object(Object... fields) {
        if(fields.length%2!=0)throw new IllegalArgumentException("field pairs");
        JsonValue o=new JsonValue(JsonValue.ValueType.object);
        for(int i=0;i<fields.length;i+=2)o.addChild((String)fields[i],value(fields[i+1]));
        return o;
    }
    private static JsonValue value(Object x) {
        if(x==null)return new JsonValue(JsonValue.ValueType.nullValue);
        if(x instanceof JsonValue)return (JsonValue)x;
        if(x instanceof String)return new JsonValue((String)x);
        if(x instanceof Enum<?>)return new JsonValue(((Enum<?>)x).name());
        if(x instanceof Boolean)return new JsonValue((Boolean)x);
        if(x instanceof Float||x instanceof Double){
            double n=((Number)x).doubleValue();if(Double.isNaN(n)||Double.isInfinite(n))throw new IllegalStateException("Nonfinite frame");
            return new JsonValue(n);
        }
        if(x instanceof Number)return new JsonValue(((Number)x).longValue());
        if(x instanceof int[]){
            JsonValue a=array();for(int n:(int[])x)a.addChild(value(n));return a;
        }
        if(x instanceof Iterable<?>){
            JsonValue a=array();for(Object n:(Iterable<?>)x)a.addChild(value(n));return a;
        }
        throw new IllegalArgumentException("Unsupported field");
    }
    private static JsonValue array(){return new JsonValue(JsonValue.ValueType.array);}
    private static String mask(boolean[] bytes){
        StringBuilder s=new StringBuilder(bytes.length);
        for(boolean bit:bytes)s.append(bit?'1':'0');
        return s.toString();
    }
    private static JsonValue totals(CoopCombatStats.Totals t){
        return t==null?null:object("dealt",t.dealt,"taken",t.taken,"shieldAbsorbed",t.shieldAbsorbed,"otherLoss",t.otherLoss);
    }

    private static JsonValue war(com.shatteredpixel.shatteredpixeldungeon.actors.CoopWarActions.View menu){
        JsonValue units=array(),offers=array();
        for(com.shatteredpixel.shatteredpixeldungeon.actors.CoopWarActions.Unit u:menu.units)
            units.addChild(object("id",u.id,"cell",u.cell,"hp",u.hp,"maxHp",u.maxHp,"slots",u.slots,"occupied",u.occupied,
                    "role",u.role,"order",u.order,"orderCell",u.orderCell,"orderTarget",u.orderTarget));
        // No custody id, lender id, token, owner object or other seat's item enters the wire.
        for(com.shatteredpixel.shatteredpixeldungeon.actors.CoopWarActions.Offer o:menu.offers)
            offers.addChild(object("handle",o.handle,"action",o.action,"unitId",o.unitId,"itemHandle",o.itemHandle,
                    "quantity",o.quantity,"slot",o.slot,"name",o.name,"image",o.image));
        return object("ownerId",menu.ownerId,"phase",menu.phase,"wave",menu.wave,"wins",menu.wins,
                "command",menu.command,"start",menu.start,"duel",menu.duel,"units",units,"offers",offers);
    }
    public static String frame(CoopWorldJournal.Frame f, boolean snapshot, long lastSequence) {
        JsonValue es=array(),inv=array(),heaps=array(),offers=array(),sales=array(),talents=array(),alchemyPlans=array();
        for(CoopWorldJournal.AlchemyPlanView plan:f.alchemyPlans)alchemyPlans.addChild(object("id",plan.id,"cost",plan.cost,"name",plan.name,"materials",plan.materials()));
        for(CoopWorldJournal.TalentView t:f.talents)talents.addChild(object("id",t.id,"tier",t.tier,"rank",t.rank,"max",t.max,"ported",t.ported,"upgradeAllowed",t.upgradeAllowed,"metamorphTypeMask",t.metamorphTypeMask));
        for(CoopWorldJournal.Entity e:f.entities)es.addChild(object(
                "id",e.id,"slot",e.slot,"cell",e.cell,"hp",e.hp,"maxHp",e.maxHp,"shield",e.shield,"hunger",e.hunger,"type",e.type,
                "heroLevel",e.heroLevel,"heroStrength",e.heroStrength,"armorTier",e.armorTier,
                "appearanceClass",e.appearanceClass,"appearanceSkin",e.appearanceSkin,"appearanceMagicGirl",e.appearanceMagicGirl,"summonOwnerSlot",e.summonOwnerSlot,"summonTier",e.summonTier,"summonFadeTicks",e.summonFadeTicks,"spriteType",e.spriteType,"alignment",e.alignment,"hostile",e.hostile,
                "life",e.life,"nextTime",e.nextTime,"bleedoutDeadline",e.bleedoutDeadline,"guardUntil",e.guardUntil,
                "standby",e.standby,"following",e.following,
                "recoveryKind",e.recoveryKind,"recoveryActionId",e.recoveryActionId,"recoveryStarted",e.recoveryStarted,"recoveryEnd",e.recoveryEnd,
                "rescueActionId",e.rescueActionId,"rescueStarted",e.rescueStarted,"rescueFinish",e.rescueFinish,"rescueTargetSlot",e.rescueTargetSlot,
                "buffs",e.buffs,"soulMarkOwners",e.soulMarkOwners,"runeMarkOwners",e.runeMarkOwners,"fixMarkOwners",e.fixMarkOwners,"runCombat",totals(e.runCombat),"floorCombat",totals(e.floorCombat)));
        for(CoopWorldJournal.InventoryItem i:f.inventory)inv.addChild(object(
                "handle",i.handle,"image",i.image,"quantity",i.quantity,"quickSlot",i.quickSlot,"knownType",i.knownType,
                "displayName",i.displayName,"levelKnown",i.levelKnown,"displayedLevel",i.displayedLevel,"equipmentTier",i.equipmentTier,"strengthRequirement",i.strengthRequirement,"curseKnown",i.curseKnown,"cursed",i.cursed,
                "equipped",i.equipped,"equippedSlot",i.equippedSlot,"equipSlotMask",i.equipSlotMask,"classArmorTransferAllowed",i.classArmorTransferAllowed,"ravenInspectCost",i.ravenInspectCost,"sealLevel",i.sealLevel,"unequipAllowed",i.unequipAllowed,
                "alchemyCosts",i.alchemyCosts,"energyPerUnit",i.energyPerUnit,"toolkitCharge",i.toolkitCharge,"toolkitWarmup",i.toolkitWarmup,"toolkitUpgradeLimit",i.toolkitUpgradeLimit,"dropAllowed",i.dropAllowed,"torchAllowed",i.torchAllowed,"ankhBlessAllowed",i.ankhBlessAllowed,"ankhBlessed",i.ankhBlessed,"damageGearFixAllowed",i.damageGearFixAllowed,"throwItemAllowed",i.throwItemAllowed,"drinkAllowed",i.drinkAllowed,"throwPotionAllowed",i.throwPotionAllowed,"bombThrowAllowed",i.bombThrowAllowed,"dragonBreathAllowed",i.dragonBreathAllowed,"royalStoneCost",i.royalStoneCost,"royalRuneAllowed",i.royalRuneAllowed,"royalRuneTarget",i.royalRuneTarget,"royalRuneDetails",i.royalRuneDetails,"stoneEnchantAllowed",i.stoneEnchantAllowed,"stoneEnchantTarget",i.stoneEnchantTarget,"stoneEnchantDetails",i.stoneEnchantDetails,"staffImbueOffers",i.staffImbueOffers(),"staffImbuePreserve",i.staffImbuePreserve,"staffImbueEmpty",i.staffImbueEmpty,"staffMeleeBlocked",i.staffMeleeBlocked,"packageChoiceAllowed",i.packageChoiceAllowed,"sealAffixAllowed",i.sealAffixAllowed,"sealAffixTarget",i.sealAffixTarget,"honeyShatterAllowed",i.honeyShatterAllowed,"honeyThrowAllowed",i.honeyThrowAllowed,"honeyEatAllowed",i.honeyEatAllowed,"seedBodyAllowed",i.seedBodyAllowed,"seedEatAllowed",i.seedEatAllowed,"seedPlantAllowed",i.seedPlantAllowed,"slimeMaterialAllowed",i.slimeMaterialAllowed,"eatAllowed",i.eatAllowed,"directScrollAllowed",i.directScrollAllowed,"unknownScrollAllowed",i.unknownScrollAllowed,"targetScrollAllowed",i.targetScrollAllowed,
                "masteryPotionAllowed",i.masteryPotionAllowed,"masteryTargetAllowed",i.masteryTargetAllowed,"inspirationTierMask",i.inspirationTierMask,
                "upgradeTargetAllowed",i.upgradeTargetAllowed,"identifyTargetAllowed",i.identifyTargetAllowed,
                "removeCurseTargetAllowed",i.removeCurseTargetAllowed,"transmutationTargetAllowed",i.transmutationTargetAllowed,
                "bowAllowed",i.bowAllowed,"tattekiAllowed",i.tattekiAllowed,"tattekiBombs",i.tattekiBombs,"tattekiLoadAllowed",i.tattekiLoadAllowed,"tattekiBombCandidate",i.tattekiBombCandidate,"shurikenCharge",i.shurikenCharge,"shurikenSoftCap",i.shurikenSoftCap,"shurikenThrowAllowed",i.shurikenThrowAllowed,"ritualRemaining",i.ritualRemaining,"ritualAttackAllowed",i.ritualAttackAllowed,"ritualStabAllowed",i.ritualStabAllowed,"sprayCharge",i.sprayCharge,"sprayCap",i.sprayCap,"sprayLoaded",i.sprayLoaded,"sprayConcentrated",i.sprayConcentrated,"sprayAllowed",i.sprayAllowed,"sprayEnergyAllowed",i.sprayEnergyAllowed,"sprayPotionAllowed",i.sprayPotionAllowed,"sprayPotionCandidate",i.sprayPotionCandidate,"tomeCharge",i.tomeCharge,"tomeMaxCharge",i.tomeMaxCharge,"tomeSpellMask",i.tomeSpellMask,"abilityAllowed",i.abilityAllowed,"championSwapAllowed",i.championSwapAllowed,"brawlerAllowed",i.brawlerAllowed,"brawlerActive",i.brawlerActive,"abilityCharges",i.abilityCharges,"abilityMaxCharges",i.abilityMaxCharges,"abilityPartialCharge",i.abilityPartialCharge,"abilityCost",i.abilityCost,"missileAllowed",i.missileAllowed,"missileDurability",i.missileDurability,"missileUseCost",i.missileUseCost,"keyCharge",i.keyCharge,"keyCap",i.keyCap,"keyInsertAllowed",i.keyInsertAllowed,"droneCharge",i.droneCharge,"droneCap",i.droneCap,"droneProductionCost",i.droneProductionCost,"droneBlueprintMask",i.droneBlueprintMask,"droneMakeAllowed",i.droneMakeAllowed,"droneCommandAllowed",i.droneCommandAllowed,"droneUpgradeAllowed",i.droneUpgradeAllowed,"droneProgramAllowed",i.droneProgramAllowed,"droneScrollAllowed",i.droneScrollAllowed,"beaconCharge",i.beaconCharge,"beaconCap",i.beaconCap,"beaconMarkerDepth",i.beaconMarkerDepth,"beaconMarkerCell",i.beaconMarkerCell,"beaconSetAllowed",i.beaconSetAllowed,"beaconReturnAllowed",i.beaconReturnAllowed,"beaconZapAllowed",i.beaconZapAllowed,"eyeCharge",i.eyeCharge,"eyeDodges",i.eyeDodges,"eyeCapacity",i.eyeCapacity,"eyeActivateAllowed",i.eyeActivateAllowed,"armbandCharge",i.armbandCharge,"armbandMaxCharge",i.armbandMaxCharge,"armbandStealAllowed",i.armbandStealAllowed,"talismanCharge",i.talismanCharge,"talismanRange",i.talismanRange,"talismanScryAllowed",i.talismanScryAllowed,"chainsCharge",i.chainsCharge,"chainsSoftCap",i.chainsSoftCap,"chainsCastAllowed",i.chainsCastAllowed,"hornCharge",i.hornCharge,"hornMaxCharge",i.hornMaxCharge,"hornStoredEnergy",i.hornStoredEnergy,"hornMealCharges",i.hornMealCharges,"hornFeedAllowed",i.hornFeedAllowed,"hornFoodEligible",i.hornFoodEligible,"hourglassCharge",i.hourglassCharge,"hourglassMaxCharge",i.hourglassMaxCharge,"hourglassFreezeAllowed",i.hourglassFreezeAllowed,"hourglassStopAllowed",i.hourglassStopAllowed,"hourglassStasisAllowed",i.hourglassStasisAllowed,"capeCharge",i.capeCharge,"capeReleaseAllowed",i.capeReleaseAllowed,"chalicePrickMin",i.chalicePrickMin,"chalicePrickMax",i.chalicePrickMax,"cloakAllowed",i.cloakAllowed,"cloakActive",i.cloakActive,"cloakCharge",i.cloakCharge,"cloakMaxCharge",i.cloakMaxCharge,"zapAllowed",i.zapAllowed,"zapAim",i.zapAim,"wandChargesKnown",i.wandChargesKnown,"wandCharges",i.wandCharges,"wandMaxCharges",i.wandMaxCharges));
        for(CoopWorldJournal.HeapView h:f.visibleHeaps)heaps.addChild(object(
                "cell",h.cell,"image",h.image,"type",h.type,"bombLit",h.bombLit,"ashQuantity",h.ashQuantity,"goldQuantity",h.goldQuantity,"energyQuantity",h.energyQuantity,"energyHandle",h.energyHandle,"keyQuantity",h.keyQuantity,
                "containerHandle",h.containerHandle,"ashHandle",h.ashHandle,"goldHandle",h.goldHandle,"keyHandle",h.keyHandle,
                "itemHandle",h.itemHandle,"itemQuantity",h.itemQuantity,"pickupSlotMask",h.pickupSlotMask));
        for(CoopShopBook.OfferView o:f.shopOffers)offers.addChild(object("id",o.id,"shopId",o.shopId,"price",o.price,
                "image",o.image,"quantity",o.quantity,"knownType",o.knownType,"displayName",o.displayName,"category",o.category,
                "affordable",o.affordable,"canBuyHere",o.canBuyHere,"stealQuote",o.stealQuote,"stealChargeCost",o.stealChargeCost,"stealChancePermille",o.stealChancePermille));
        for(CoopShopBook.SaleView o:f.shopSales)sales.addChild(object("id",o.id,"shopId",o.shopId,"price",o.price,
                "image",o.image,"quantity",o.quantity,"stackQuantity",o.stackQuantity,"displayName",o.displayName,"canSellHere",o.canSellHere));
        JsonValue statuses=array();
        for(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.Row row:f.selfBuffDetails)
            statuses.addChild(object("icon",row.icon,"name",row.name,"description",row.description,"type",row.type,
                    "mode",row.mode,"metric",row.metric,"turns",row.turns,"fade",row.fade,
                    "red",row.red,"green",row.green,"blue",row.blue));
        CoopWorldJournal.Event e=f.event;
        CoopWorldJournal.BossView b=f.boss;
        JsonValue boss=b==null?null:object("name",b.name,"hp",b.hp,"maxHp",b.maxHp,
                "executionCharge",b.executionCharge,"momentum",b.momentum,"momentumRecovery",b.momentumRecovery);
        if(b!=null&&b.kingPhase>=0){boss.addChild("kingPhase",value(b.kingPhase));boss.addChild("kingShield",value(b.kingShield));boss.addChild("kingShieldMax",value(b.kingShieldMax));boss.addChild("kingSummons",value(b.kingSummons));boss.addChild("kingDeferred",value(b.kingDeferred));}
        if(b!=null&&b.yogPhase>=0){boss.addChild("yogPhase",value(b.yogPhase));boss.addChild("yogShielded",value(b.yogShielded));}
        if(b!=null&&b.huntressPhase!=null){
            boss.addChild("huntressPhase",value(b.huntressPhase));boss.addChild("galeState",value(b.galeState));
            boss.addChild("plantHuntState",value(b.plantHuntState));boss.addChild("activeBoon",value(b.activeBoon));
        }
        if(b!=null&&b.pylonsTotal>=0){boss.addChild("pylonsActivated",value(b.pylonsActivated));boss.addChild("pylonsTotal",value(b.pylonsTotal));boss.addChild("supercharged",value(b.supercharged));}
        return encode(object("type",snapshot?"snapshot":"frame","protocol",VERSION,"slot",f.slot,"hardcore",f.hardcore,
                "stream",f.stream,"revision",f.revision,"inputEpoch",f.inputEpoch,"floorGeneration",f.floorGeneration,
                "lastSequence",lastSequence,"width",f.width,"height",f.height,"depth",f.depth,"branch",f.branch,
                "tilesTexture",f.tilesTexture,"waterTexture",f.waterTexture,"selfStrength",f.selfStrength,"selfExp",f.selfExp,"selfMaxExp",f.selfMaxExp,"selfBuffIcons",f.selfBuffIcons,"selfBuffDetails",statuses,"selfBuffDetailsTruncated",f.selfBuffDetailsTruncated,
                "time",f.time,"decisionTime",f.decisionTime,"dueSlot",f.dueSlot,"mode",f.mode,"paused",f.paused,
                "friendlyFire",f.friendlyFire,"firstFriendlyVote",f.firstFriendlyVote,"secondFriendlyVote",f.secondFriendlyVote,"partyFailed",f.partyFailed,"partyWon",f.partyWon,"amuletHolder",f.amuletHolder,
                "victoryDepth",f.victoryDepth,"victoryTime",f.victoryTime,
                "firstFinishVote",f.firstFinishVote,"secondFinishVote",f.secondFinishVote,
                "ascending",f.ascending,"ascentPressure",f.ascentPressure,"ascentDepth",f.ascentDepth,
                "firstAscentVote",f.firstAscentVote,"secondAscentVote",f.secondAscentVote,
                "spectator",f.spectator,"cameraTargetId",f.cameraTargetId,"rescueEligibility",f.rescueEligibility.name(),"recallEligibility",f.recallEligibility.name(),"recallMerchantId",f.recallMerchantId,"ankhOfferToken",f.ankhOfferToken,"ankhConfirmed",f.ankhConfirmed,"ankhExpired",f.ankhExpired,"ankhKeepHandles",f.ankhKeepHandles(),"pendingScrollToken",f.pendingScrollToken,"pendingScrollType",f.pendingScrollType,"pendingScrollName",f.pendingScrollName,"metamorphOld",f.metamorphOld,"metamorphTier",f.metamorphTier,"metamorphRank",f.metamorphRank,"metamorphChoices",f.metamorphChoices(),"stoneChoiceRank",f.stoneChoiceRank,"stoneChoiceTarget",f.stoneChoiceTarget,"stoneChoiceWeapon",f.stoneChoiceWeapon,"stoneChoiceRoyal",f.stoneChoiceRoyal,"stoneChoices",java.util.Arrays.asList(f.stoneChoices()),
                "wondrousWeaponFizzleSerial",f.wondrousWeaponFizzleSerial,
                "wondrousReturnToken",f.wondrousReturnToken,"wondrousReturnOwnerSlot",f.wondrousReturnOwnerSlot,
                "wondrousReturnTargetDepth",f.wondrousReturnTargetDepth,"wondrousReturnRemaining",f.wondrousReturnRemaining,
                "wondrousReturnResolution",f.wondrousReturnResolution,"wondrousReturnResolvedToken",f.wondrousReturnResolvedToken,
                "wondrousReturnResolvedOwnerSlot",f.wondrousReturnResolvedOwnerSlot,"wondrousReturnResolvedSourceDepth",f.wondrousReturnResolvedSourceDepth,
                "wondrousReturnResolvedTargetDepth",f.wondrousReturnResolvedTargetDepth,"wondrousReturnResolvedSourceGeneration",f.wondrousReturnResolvedSourceGeneration,
                "wondrousReturnResolvedDecisionSlot",f.wondrousReturnResolvedDecisionSlot,"wondrousReturnResolvedDecisionSequence",f.wondrousReturnResolvedDecisionSequence,
                "divinationSerial",f.divinationSerial,"divinationNames",f.divinationNames,"divinationImages",f.divinationImages(),
                "firstTransitionVote",f.firstTransitionVote,"secondTransitionVote",f.secondTransitionVote,
                "gold",f.gold,"energy",f.energy,"alchemyAvailable",f.alchemyAvailable,"alchemyReasonAllowed",f.alchemyReasonAllowed,"alchemyToolkitEnergy",f.alchemyToolkitEnergy,"alchemyPlans",alchemyPlans,"ashCredits",f.ashCredits,"recallPrice",f.recallPrice,
                "ironKeys",f.ironKeys,"goldenKeys",f.goldenKeys,"crystalKeys",f.crystalKeys,"wornKeys",f.wornKeys,
                "terrain",f.terrain(),"hazards",f.hazards(),"challengeArenas",f.challengeArenas(),"plants",f.plants(),"traps",f.traps(),"personalFov",mask(f.personalFov()),"teamFov",mask(f.teamFov()),"renderFov",mask(f.renderFov()),
                "war",war(f.warMenu),"boss",boss,"entities",es,"inventory",inv,"talents",talents,"talentPoints",f.talentPoints(),"masteryUnlocked",f.masteryUnlocked,"crownUnlocked",f.crownUnlocked,"armorAbility",f.armorAbility,"armorCharge",f.armorCharge,"armorChargeUse",f.armorChargeUse,"armorActionAllowed",f.armorActionAllowed,"armorTargeting",f.armorTargeting,"availableArmorChoices",f.availableArmorChoices(),"subclass",f.subclass,"subclassChoices",f.subclassChoices(),"availableSubclasses",f.availableSubclasses(),"rage",f.rage,"berserkAllowed",f.berserkAllowed,"freerunAllowed",f.freerunAllowed,"momentumStacks",f.momentumStacks,"freerunTurns",f.freerunTurns,"freerunCooldown",f.freerunCooldown,"fightStance",f.fightStance,"fightStanceDuration",f.fightStanceDuration,"fightStanceAllowed",f.fightStanceAllowed,"ninjaEnergy",f.ninjaEnergy,"ninjaTransportMode",f.ninjaTransportMode,"ninjaTransportCost",f.ninjaTransportCost,"ninjaTransportAllowed",f.ninjaTransportAllowed,"ninjaTaijutsuCost",f.ninjaTaijutsuCost,"ninjaTaijutsuAllowed",f.ninjaTaijutsuAllowed,"ninjaThrowCost",f.ninjaThrowCost,"ninjaThrowAllowed",f.ninjaThrowAllowed,"ninjaThrowPending",f.ninjaThrowPending,"ninjaThrowGasSafe",f.ninjaThrowGasSafe,"ninjaGasCaptureAllowed",f.ninjaGasCaptureAllowed,"heaps",heaps,"shopOffers",offers,"shopSales",sales,
                "event",object("type",e.type,"kind",e.kind,"actionId",e.actionId,"inputSequence",e.inputSequence,
                        "actorId",e.actorId,"from",e.from,"to",e.to,"targetId",e.targetId,"targetCell",e.targetCell,
                        "castTrace",snapshot?new int[0]:e.castTrace(),"castColor",snapshot?0:e.castColor,"shopTheftResult",snapshot?0:e.shopTheftResult,
                        "displacements",snapshot?new int[0]:e.displacements())));
    }

    /** Distinguish an unpublishable bounded projection from invalid incoming requests. */
    public static final class FrameLimitException extends IllegalStateException {
        private FrameLimitException(){super("Frame too large or invalid");}
    }
    public static String encode(JsonValue object) {
        String json=object.toJson(JsonWriter.OutputType.json);
        if(json.getBytes(StandardCharsets.UTF_8).length+1>MAX_FRAME||json.indexOf('\n')>=0)
            throw new FrameLimitException();
        return json;
    }

    /** Requests use the exact field names of their packet type. JsonValue.get
     * matches member names case-insensitively, so reject aliases, duplicates
     * and extras before authority code performs field lookups. */
    static boolean validRequest(JsonValue v) {
        if(v==null||!v.isObject()||v.size>8)return false;
        JsonValue type=v.get("type");
        if(type==null||!type.isString())return false;
        String[] expected;
        switch(type.asString()){
            case "hello":expected=new String[]{"type","protocol","slot","token"};break;
            case "ping":expected=new String[]{"type","nonce"};break;
            case "resync":expected=new String[]{"type"};break;
            case "input":expected=new String[]{"type","stream","epoch","sequence","kind","cell","quantity"};break;
            default:return false;
        }
        if(v.size!=expected.length)return false;
        java.util.HashSet<String> keys=new java.util.HashSet<>(java.util.Arrays.asList(expected));
        for(JsonValue c=v.child;c!=null;c=c.next)
            if(!keys.remove(c.name())||!(c.isLong()||c.isString()||c.isBoolean()))return false;
        return keys.isEmpty();
    }
    static long integer(JsonValue v,String key,long low,long high){
        JsonValue x=v.get(key);
        if(x==null||!x.isLong())throw new IllegalArgumentException("integer");
        long n=x.asLong();if(n<low||n>high)throw new IllegalArgumentException("integer range");
        return n;
    }
    static String string(JsonValue v,String key,int max){
        JsonValue x=v.get(key);
        if(x==null||!x.isString())throw new IllegalArgumentException("string");
        String s=x.asString();if(s.length()>max)throw new IllegalArgumentException("string size");
        return s;
    }
}
