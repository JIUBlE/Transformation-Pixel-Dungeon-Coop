package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import java.util.Arrays;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Intent;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.AUTO_PATH_CAUTION_MASK;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Mode;

/**
 * Local Java authority pilot. Executes actual Actor/Hero events one at a time,
 * not a parallel clock. Supports adjacent ordinary moves, follow, and waits.
 * Not exposed to network clients until action types, death and headless events
 * are migrated and the full original game passes integration tests.
 */
public final class CoopFloorDriver {
    public enum Result { ADVANCED, TRANSITIONED, VICTORY, NEED_INPUT, INVALID_ACTION, PAUSED, STOPPED }

    private final CoopParty party;
    private final Level floor;
    private final long generation;
    private final java.util.function.Consumer<com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition> transitionHandler;
    private final java.util.function.IntConsumer fallHandler;
    private boolean currentFloor() { return party == CoopParty.active() && floor == Dungeon.level && generation == party.floorGeneration(); }
    private Hero firstOfPair;
    private long pairEpoch;
    private Hero lastOrdinary;
    private float lastOrdinaryTime;
    private long lastOrdinaryEpoch;
    private boolean failed;
    // A native world actor may legitimately make a few zero-time continuations.
    // It may not monopolize the authority indefinitely without spending time.
    // This never limits committed hero actions (including zero-time reads).
    static final int MAX_WORLD_ZERO_CHAIN=64;
    private Actor zeroWorldActor;
    private int zeroWorldChain;

    private Mode precedingMode;
    private final Recovery[] recoveries = new Recovery[2];
    private final CoopWorldJournal journal;

    /** Native instantaneous effect followed by recovery; no simulated second clock. */
    public static final class Recovery {
        public final long actionId;
        public final Kind kind;
        public final float started;
        Recovery(long actionId, Kind kind, float started) {
            this.actionId = actionId;
            this.kind = kind;
            this.started = started;
        }
    }

    public Recovery recovery(int slot) { return recoveries[slot]; }
    private boolean recovering() { return recoveries[0] != null || recoveries[1] != null; }
    public CoopWorldJournal journal() { return journal; }

    public CoopFloorDriver(CoopParty party) { this(party, null); }
    public CoopFloorDriver(CoopParty party, java.util.function.Consumer<com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition> transitionHandler) {
        this(party,transitionHandler,null);
    }
    public CoopFloorDriver(CoopParty party, java.util.function.Consumer<com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition> transitionHandler,Bundle saved) {
        this(party,transitionHandler,null,saved);
    }
    public CoopFloorDriver(CoopParty party, java.util.function.Consumer<com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition> transitionHandler,
                           java.util.function.IntConsumer fallHandler,Bundle saved) {
        if (party == null || party != CoopParty.active()) throw new IllegalArgumentException("party");
        for (Hero hero : party.heroes()) {
            if (hero.sprite != null) throw new IllegalArgumentException("Headless authority only");
        }
        this.party = party;
        this.floor = Dungeon.level;
        this.generation = party.floorGeneration();
        this.transitionHandler = transitionHandler;
        this.fallHandler = fallHandler;
        this.precedingMode = party.inputs().mode();
        if(saved!=null)for(int i=0;i<2;i++)if(saved.contains("recovery_"+i)){
            Bundle r=saved.getBundle("recovery_"+i);long action=r.getLong("action");float started=r.getFloat("started");
            Kind kind=r.getEnum("kind",Kind.class);
            if(action<=0||!Float.isFinite(started)||party.life(i)!=CoopParty.Life.ACTIVE)throw new IllegalArgumentException("Invalid recovery receipt");
            recoveries[i]=new Recovery(action,kind,started);
        }
        syncSentryRooms();
        this.journal = new CoopWorldJournal(party, this,saved==null?null:saved.getBundle("journal"));
    }

    private void syncSentryRooms(){
        for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:floor.mobs.toArray(new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob[0]))
            if(mob instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SentryRoom.Sentry)
                ((com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SentryRoom.Sentry)mob).syncCoopTargets(party);
    }

    public Bundle checkpoint(){
        if(failed||!currentFloor()||Actor.processing())throw new IllegalStateException("Unsafe native boundary");
        Bundle b=new Bundle();b.put("journal",journal.checkpoint());
        for(int i=0;i<2;i++)if(recoveries[i]!=null){
            Recovery r=recoveries[i];Bundle row=new Bundle();row.put("action",r.actionId);row.put("kind",r.kind);row.put("started",r.started);
            b.put("recovery_"+i,row);
        }
        // Exploration pair/pending automation is intentionally invalidated on disconnect.
        return b;
    }

    public Actor due() { return failed || !currentFloor() || party.failed() || party.won() || party.awaitingAnkhDecision() ? null : Actor.earliestScheduledActor(); }

    public Result advanceOne() {
        if (failed || !currentFloor() || party.failed() || party.won()) return Result.STOPPED;
        if (party.inputs().paused()) return Result.PAUSED;
        int invalidOffer=party.invalidAnkhOfferSlot();
        if(invalidOffer>=0){
            Hero owner=party.heroes()[invalidOffer];
            Intent stale=party.inputs().takeAnkhDecision(invalidOffer);
            party.invalidateAnkhOffer(invalidOffer);
            journal.commit(stale==null?CoopWorldJournal.EventType.WORLD:CoopWorldJournal.EventType.REJECTED_BOUNDARY,
                    owner,stale==null?null:stale.kind,journal.nextRevision(),stale==null?-1:stale.sequence,owner.pos,owner.pos,-1);
            return Result.ADVANCED;
        }
        // Private decisions run at a stable boundary, never through the other seat's Hero or native timer.
        for(int slot=0;slot<2;slot++){
            Intent choice=party.inputs().takeAnkhDecision(slot);
            if(choice==null)continue;
            Hero owner=party.heroes()[slot];int from=owner.pos;
            boolean success=party.decideAnkh(slot,choice);
            journal.commit(success?CoopWorldJournal.EventType.HERO:CoopWorldJournal.EventType.REJECTED_BOUNDARY,
                    owner,choice.kind,journal.nextRevision(),choice.sequence,from,owner.pos,-1);
            return Result.ADVANCED;
        }
        int confirmed=party.confirmedNoRescuer();
        if(confirmed>=0){
            Hero owner=party.heroes()[confirmed];int from=owner.pos;
            party.commitUnblessed(confirmed);
            journal.commit(CoopWorldJournal.EventType.HERO,owner,Kind.ANKH_CONFIRM,journal.nextRevision(),-1,from,owner.pos,-1);
            return Result.ADVANCED;
        }
        if(party.awaitingAnkhDecision())return Result.NEED_INPUT;
        for (int slot = 0; slot < 2; slot++) {
            if (party.inputs().consumeCancelRequest(slot)) {
                CoopParty.Rescue action = party.rescue();
                if (action != null && action.source == slot) {
                    party.cancelRescue(slot);
                    Hero h = party.heroes()[slot];
                    journal.commit(CoopWorldJournal.EventType.RESCUE_CANCELLED, h, Kind.RESCUE,
                            action.actionId, -1, h.pos, h.pos, party.heroes()[action.target].id());
                    return Result.ADVANCED;
                }
            }
        }
        party.refreshVision();
        reconcileModeAtBoundary();
        for(int seat=0;seat<2;seat++){
            int id=party.inputs().returnBossVote(seat);
            if(id>0&&!party.canVoteReturnBoss(seat,id)){
                party.inputs().invalidateWorldInput();
                journal.commit(CoopWorldJournal.EventType.WORLD,null,null,journal.nextRevision(),-1,-1,-1,-1);
                return Result.ADVANCED;
            }
        }
        Actor scheduled = due();
        if (scheduled == null) return Result.STOPPED;
        if(scheduled instanceof Hero&&!recovering()&&party.votedReturnBoss()>0){
            int id=party.votedReturnBoss();
            try {
                Actor.enterCoopBoundary(scheduled);
                if(!party.startReturnBoss(id))throw new IllegalStateException("Unsafe native return challenge");
                reconcileModeAtBoundary();
                journal.commit(CoopWorldJournal.EventType.WORLD,null,Kind.START_RETURN_BOSS,journal.nextRevision(),-1,-1,-1,-1);
                return Result.ADVANCED;
            } catch(RuntimeException|Error failure){failed=true;party.inputs().invalidateWorldInput();throw failure;}
        }
        if (scheduled instanceof Hero && !recovering() && party.votedFinish()) {
            Actor.enterCoopBoundary(scheduled);
            party.finishVictory();
            journal.commit(CoopWorldJournal.EventType.VICTORY,null,Kind.FINISH_RUN,journal.nextRevision(),-1,-1,-1,-1);
            return Result.VICTORY;
        }
        if (fallHandler != null && scheduled instanceof Hero && !recovering()) {
            int cell=party.votedFallCell();
            if(cell>=0){
                try{
                    Actor.enterCoopBoundary(scheduled);
                    fallHandler.accept(cell);
                    return Result.TRANSITIONED;
                }catch(RuntimeException|Error failure){
                    failed=true;party.inputs().invalidateWorldInput();throw failure;
                }
            }
        }
        if (transitionHandler != null && scheduled instanceof Hero && !recovering()) {
            com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition transition = party.votedTransition();
            if (transition != null) {
                try {
                    Actor.enterCoopBoundary(scheduled);
                    if(transition.type==com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.SURFACE){
                        party.finishSurfaceVictory(transition);
                        journal.commit(CoopWorldJournal.EventType.VICTORY,null,Kind.TRANSITION,journal.nextRevision(),-1,-1,-1,-1);
                        return Result.VICTORY;
                    }
                    transitionHandler.accept(transition);
                    return Result.TRANSITIONED;
                } catch (RuntimeException | Error failure) {
                    failed = true;
                    party.inputs().invalidateWorldInput();
                    throw failure;
                }
            }
        }
        Hero[] members = party.heroes();
        // A native death bypassing cooperative lifecycle is an unported error.
        for (Hero member : members)
            if (!member.isAlive() && !party.incapacitated(member)) return Result.STOPPED;
        int hp0 = members[0].HP, hp1 = members[1].HP;
        int pos0=members[0].pos,pos1=members[1].pos;
        float scheduledTime = Actor.absoluteTime() + scheduled.cooldown();
        long epoch = party.inputs().epoch();
        Mode mode = party.inputs().mode();
        Hero hero = scheduled instanceof Hero && party.contains((Hero)scheduled) ? (Hero)scheduled : null;
        int from = hero == null ? -1 : hero.pos;
        long spendCount = hero == null ? -1 : hero.actionSpendCount();
        int slot = hero == null ? -1 : party.inputs().slotOf(hero);
        boolean controlled = hero != null && hero.paralysed > 0;
        if (slot >= 0 && recoveries[slot] != null) {
            // All prior native actors have resolved. Advance only to the due
            // actor's decision boundary, not through a new hero action.
            Actor.enterCoopBoundary(scheduled);
            Recovery completed = recoveries[slot];
            // Reconcile mode while the recovery still guards against exploration alignment.
            party.refreshVision();
            reconcileModeAtBoundary();
            recoveries[slot] = null;
            firstOfPair = null;
            if (!recovering() && party.bothActive() && party.inputs().mode() == Mode.EXPLORATION) {
                if (lastOrdinary != null && lastOrdinary != hero
                        && lastOrdinaryEpoch == party.inputs().epoch()
                        && Math.abs(lastOrdinaryTime - Actor.absoluteTime()) < .0001f) {
                    // The teammate already acted at this exact timestamp. Pair
                    // the recovering hero's first normal action with that move;
                    // don't postpone it for an extra full step merely due to ID tie order.
                    firstOfPair = lastOrdinary;
                    pairEpoch = lastOrdinaryEpoch;
                } else CoopExplorationClock.alignOnDisengage(members[0], members[1]);
            }
            journal.commit(CoopWorldJournal.EventType.RECOVERY_COMPLETE, scheduled, completed.kind,
                    completed.actionId, -1, from, from, -1);
            return Result.ADVANCED;
        }
        Intent intent = null;
        if (hero != null) {
            intent = party.inputs().takeForScheduledHero(hero);
            // Native paralysis spends one personal tick without demanding input.
            // Any already-received intent is acknowledged by the controlled event,
            // but cannot execute a utility, attack or movement while incapacitated.
            if (controlled) {
                hero.queueCoopWait();
                firstOfPair = null;
            } else if (intent == null) return Result.NEED_INPUT;
            else if (intent.kind == Kind.WAIT) {
                hero.queueCoopWait();
            } else if (intent.kind == Kind.EAT_RATION) {
                Food ration = null;
                for (Item item : hero.belongings.backpack) {
                    if (Food.canCoopEat(hero,item) && (intent.cell==-1 || party.itemAccess().inventoryHandle(item,hero,slot)==intent.cell)) {
                        ration = (Food) item;
                        break;
                    }
                }
                if (ration == null) return Result.INVALID_ACTION;
                hero.queueCoopRation(ration);
                firstOfPair = null;
            } else if (intent.kind == Kind.RESCUE) {
                Hero target = members[1 - slot];
                if (intent.cell != target.id() || !party.canRescue(hero, target)) return Result.INVALID_ACTION;
                hero.queueCoopRescue(target, journal.nextRevision());
                firstOfPair = null;
            } else if (intent.kind == Kind.OPEN_CHEST || intent.kind == Kind.SEARCH || intent.kind == Kind.MINE_TERRAIN || intent.kind.sharedPickup() || intent.kind == Kind.UNLOCK
                    || intent.kind == Kind.PICKUP_ITEM || intent.kind == Kind.DROP_ITEM || intent.kind == Kind.BUY_OFFER || intent.kind == Kind.STEAL_OFFER || intent.kind == Kind.SELL_OFFER || intent.kind == Kind.EQUIP_ITEM || intent.kind == Kind.UNEQUIP_ITEM || intent.kind == Kind.DRINK_POTION || intent.kind == Kind.LIGHT_TORCH || intent.kind == Kind.BLESS_ANKH || intent.kind == Kind.FIX_DAMAGE_GEAR || intent.kind.selectorPotionAction() || intent.kind.freemanAction() || intent.kind.ninjaAction() || intent.kind.princessAction() || intent.kind.sprayAction() || intent.kind.ritualAction() || intent.kind == Kind.RAVENS_INSPECT || intent.kind == Kind.READ_SCROLL || intent.kind == Kind.READ_TARGET_SCROLL || intent.kind.pendingScrollAction() || intent.kind == Kind.ZAP_WAND || intent.kind == Kind.CAST_CHAINS || intent.kind == Kind.KEY_INSERT || intent.kind == Kind.SCRY_TALISMAN || intent.kind == Kind.STEAL_ENEMY || intent.kind == Kind.SHOOT_BOW || intent.kind == Kind.SHOOT_TATTEKI || intent.kind == Kind.LOAD_TATTEKI || intent.kind == Kind.THROW_SHURIKEN || intent.kind == Kind.TOGGLE_CLOAK || intent.kind == Kind.PRICK_CHALICE || intent.kind == Kind.RELEASE_CAPE || intent.kind == Kind.ACTIVATE_EYE || intent.kind.beaconAction() || intent.kind == Kind.HOURGLASS_FREEZE || intent.kind == Kind.HOURGLASS_STOP || intent.kind == Kind.HOURGLASS_STASIS || intent.kind.hornAction() || intent.kind == Kind.UPGRADE_TALENT || intent.kind == Kind.SET_QUICK_SLOT || intent.kind == Kind.TRANSFER_CLASS_ARMOR || intent.kind == Kind.CHOOSE_ARMOR_ABILITY || intent.kind == Kind.TARGET_ARMOR_ABILITY || intent.kind == Kind.ACTIVATE_ARMOR_ABILITY || intent.kind == Kind.CHOOSE_SUBCLASS || intent.kind == Kind.SUBCLASS_PRISM || intent.kind == Kind.STAFF_IMBUE || intent.kind == Kind.RESIN_APPLY || intent.kind == Kind.DETACH_SEAL || intent.kind == Kind.ACTIVATE_BERSERK || intent.kind == Kind.ACTIVATE_FREERUN || intent.kind == Kind.CHOOSE_FIGHT_STANCE || intent.kind == Kind.THROW_MISSILE || intent.kind == Kind.THROW_ITEM || intent.kind == Kind.THROW_POTION || intent.kind == Kind.THROW_BOMB || intent.kind == Kind.RECLAIM_TRAP || intent.kind == Kind.DRAGON_BREATH || intent.kind.honeyAction() || intent.kind.droneAction() || intent.kind.slimeAction() || intent.kind == Kind.WEAPON_ABILITY || intent.kind == Kind.CHAMPION_SWAP || intent.kind == Kind.INTERACT_BOSS || intent.kind.warAction() || intent.kind == Kind.SLIME_ABSORB || intent.kind == Kind.SHADOW_CLONE_SWAP || intent.kind == Kind.DARK_HOOK || intent.kind.clericSpell() || intent.kind.alchemyAction()) {
                if (!party.canUtility(hero, intent.kind, intent.cell,intent.quantity)) return Result.INVALID_ACTION;
                hero.queueCoopUtility(intent.kind, intent.cell,intent.quantity);
                if(!intent.kind.warAction()&&intent.kind!=Kind.USE_MASTERY&&!intent.kind.freemanAction()&&intent.kind!=Kind.DRONE_GUIDE&&intent.kind!=Kind.DRONE_RECYCLE&&intent.kind!=Kind.UPGRADE_TALENT&&intent.kind!=Kind.SET_QUICK_SLOT&&intent.kind!=Kind.CHAMPION_SWAP&&intent.kind!=Kind.ACTIVATE_BERSERK && intent.kind!=Kind.ACTIVATE_FREERUN&&intent.kind!=Kind.SLIME_ABSORB&&intent.kind!=Kind.DARK_HOOK&&!intent.kind.alchemyAction()
                        &&!(intent.kind==Kind.WEAPON_ABILITY&&intent.quantity==hero.pos))firstOfPair = null;
            } else if (intent.kind == Kind.RECALL) {
                Char shop = Actor.findCharById(intent.cell);
                if (!(shop instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper)
                        || !party.canRecall(hero, (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper) shop))
                    return Result.INVALID_ACTION;
                hero.queueCoopCommerce(false, (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper) shop);
                firstOfPair = null;
            } else if (intent.kind == Kind.PREPARED_ATTACK) {
                Char target=Actor.findCharById(intent.cell);
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Preparation prep=hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Preparation.class);
                if(prep==null||prep.coopLanding(hero,target)<0)return Result.INVALID_ACTION;
                hero.curAction=new HeroAction.PreparedAttack(target);
            } else if (intent.kind == Kind.ATTACK) {
                Char target = Actor.findCharById(intent.cell);
                if (target==null||!(target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)&&!party.friendlyTarget(hero,target)
                        || !target.isAlive() || target.invisible != 0 || !CoopParty.attackTarget(hero, target)
                        || target.pos < 0 || target.pos >= hero.fieldOfView.length
                        || !hero.fieldOfView[target.pos] || !hero.canAttack(target)) return Result.INVALID_ACTION;
                hero.curAction = new HeroAction.Attack(target, false);
            } else {
                int cell = intent.kind == Kind.FOLLOW ? followCell(hero, members) : intent.cell;
                if (intent.kind == Kind.FOLLOW && cell == -1) {
                    Hero leader=members[1-slot];
                    if(!party.incapacitated(leader)&&floor.adjacent(hero.pos,leader.pos)
                            &&(!party.privateVision()||leader.pos>=0&&leader.pos<hero.fieldOfView.length&&hero.fieldOfView[leader.pos]
                            &&journal.lastDisclosed(slot).player(1-slot).cell==leader.pos))hero.queueCoopWait();
                    else {
                        // A separated follower with no known safe step must
                        // regain manual input, not bleed world turns in place.
                        party.inputs().stopFollow(slot);
                        journal.commit(CoopWorldJournal.EventType.REJECTED_BOUNDARY,hero,Kind.FOLLOW,0,intent.sequence,
                                hero.pos,hero.pos,-1);
                        return Result.INVALID_ACTION;
                    }
                }
                else if (!safeStep(hero, cell)) return Result.INVALID_ACTION;
                else hero.curAction = new HeroAction.Move(cell);
            }
        }

        try {
            boolean finishedSynchronously = Actor.runCoopEvent(scheduled);
            if (hero != null) {
                // CELL represents one step only: never retain a legacy queued path.
                hero.curAction = null;
            } else if (!finishedSynchronously) {
                failed = true;
                // A headless asynchronous actor is a fatal unsupported native
                // continuation; report its class without player data or tokens.
                System.err.println("Coop asynchronous event: "+scheduled.getClass().getName()
                        +" depth="+Dungeon.depth+" time="+scheduledTime);
                return Result.STOPPED; // unported asynchronous animation/event
            }
            if (CoopParty.active() != party) return Result.STOPPED;
            if(hero==null&&scheduled.cooldown()<=0f&&Actor.earliestScheduledActor()==scheduled){
                if(zeroWorldActor!=scheduled){zeroWorldActor=scheduled;zeroWorldChain=0;}
                if(++zeroWorldChain>=MAX_WORLD_ZERO_CHAIN){
                    String target=scheduled instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff
                            &&((com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff)scheduled).target!=null
                            ? " target="+((com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff)scheduled).target.getClass().getName():"";
                    // Fail closed with the precise unsupported native continuation.
                    // No synthetic tick, no silent actor removal, no retry.
                    throw new IllegalStateException("Native world actor failed to advance: "+scheduled.getClass().getName()
                            +" id="+scheduled.id()+target+" depth="+Dungeon.depth+" time="+Actor.absoluteTime()
                            +" cooldown="+scheduled.cooldown()+" life="+party.life(0)+":"+party.life(1));
                }
            }else{
                zeroWorldActor=null;zeroWorldChain=0;
            }
            party.settlePausedBuff(scheduled);
            long actionId = hero == null ? 0 : journal.nextRevision();
            Kind effective = intent == null || controlled ? null : intent.kind;
            if (effective == Kind.EAT_RATION && !hero.coopRationConsumed()) effective = null;
            if (effective == Kind.RESCUE && !hero.coopRescueStarted()) effective = null;
            if ((effective == Kind.OPEN_CHEST || effective == Kind.SEARCH || effective == Kind.MINE_TERRAIN || effective == Kind.PICKUP_ASH || effective == Kind.RECALL || effective == Kind.PICKUP_GOLD
                    || effective == Kind.PICKUP_KEY || effective == Kind.PICKUP_ENERGY || effective == Kind.UNLOCK || effective == Kind.PICKUP_ITEM
                    || effective == Kind.DROP_ITEM || effective == Kind.BUY_OFFER || effective == Kind.STEAL_OFFER || effective == Kind.SELL_OFFER || effective == Kind.EQUIP_ITEM || effective == Kind.UNEQUIP_ITEM || effective == Kind.DRINK_POTION || effective == Kind.LIGHT_TORCH || effective == Kind.BLESS_ANKH || effective == Kind.FIX_DAMAGE_GEAR || (effective!=null&&(effective.selectorPotionAction()||effective.freemanAction()||effective.ninjaAction()||effective.princessAction()||effective.sprayAction()||effective.ritualAction())) || effective == Kind.RAVENS_INSPECT || effective == Kind.READ_SCROLL || effective == Kind.READ_TARGET_SCROLL || (effective!=null&&effective.pendingScrollAction()) || effective == Kind.ZAP_WAND || effective == Kind.CAST_CHAINS || effective == Kind.KEY_INSERT || effective == Kind.SCRY_TALISMAN || effective == Kind.STEAL_ENEMY || effective == Kind.SHOOT_BOW || effective == Kind.SHOOT_TATTEKI || effective == Kind.LOAD_TATTEKI || effective == Kind.THROW_SHURIKEN || effective == Kind.TOGGLE_CLOAK || effective == Kind.PRICK_CHALICE || effective == Kind.RELEASE_CAPE || effective == Kind.ACTIVATE_EYE || (effective!=null&&effective.beaconAction()) || effective == Kind.HOURGLASS_FREEZE || effective == Kind.HOURGLASS_STOP || effective == Kind.HOURGLASS_STASIS || (effective!=null&&effective.hornAction()) || effective == Kind.UPGRADE_TALENT || effective == Kind.SET_QUICK_SLOT || effective == Kind.TRANSFER_CLASS_ARMOR || effective == Kind.CHOOSE_ARMOR_ABILITY || effective == Kind.TARGET_ARMOR_ABILITY || effective == Kind.ACTIVATE_ARMOR_ABILITY || effective == Kind.CHOOSE_SUBCLASS || effective == Kind.SUBCLASS_PRISM || effective == Kind.STAFF_IMBUE || effective == Kind.RESIN_APPLY || effective == Kind.DETACH_SEAL || effective == Kind.ACTIVATE_BERSERK || effective == Kind.ACTIVATE_FREERUN || effective == Kind.CHOOSE_FIGHT_STANCE || effective == Kind.THROW_MISSILE || effective == Kind.THROW_ITEM || effective == Kind.THROW_POTION || effective == Kind.THROW_BOMB || effective == Kind.RECLAIM_TRAP || effective == Kind.DRAGON_BREATH || (effective!=null&&(effective.honeyAction()||effective.droneAction()||effective.slimeAction())) || effective == Kind.WEAPON_ABILITY || effective == Kind.CHAMPION_SWAP || effective == Kind.INTERACT_BOSS || (effective!=null&&effective.warAction()) || effective == Kind.SLIME_ABSORB || effective == Kind.SHADOW_CLONE_SWAP || effective == Kind.DARK_HOOK || (effective!=null&&(effective.clericSpell()||effective.alchemyAction()))) && !hero.coopCommerceSucceeded()) effective = null;
            if ((effective == Kind.INTERACT_BOSS && Dungeon.branch==1 || effective == Kind.TRANSFER_CLASS_ARMOR || effective == Kind.CHOOSE_ARMOR_ABILITY || effective == Kind.TARGET_ARMOR_ABILITY || effective == Kind.ACTIVATE_ARMOR_ABILITY || effective == Kind.CHOOSE_SUBCLASS || effective == Kind.SUBCLASS_PRISM || effective == Kind.STEAL_OFFER || effective == Kind.OPEN_CHEST || effective == Kind.SEARCH || effective == Kind.MINE_TERRAIN || effective == Kind.EAT_RATION || effective == Kind.EQUIP_ITEM || effective == Kind.UNEQUIP_ITEM || effective == Kind.DRINK_POTION || effective == Kind.LIGHT_TORCH || effective == Kind.BLESS_ANKH || effective == Kind.FIX_DAMAGE_GEAR || (effective!=null&&(effective.selectorPotionAction()||effective.princessAction()||effective.sprayAction()||effective.ritualAction())) || effective == Kind.RAVENS_INSPECT || effective == Kind.READ_SCROLL || effective == Kind.READ_TARGET_SCROLL || (effective!=null&&effective.pendingScrollAction()) || effective == Kind.ZAP_WAND || effective == Kind.CAST_CHAINS || effective == Kind.KEY_INSERT || effective == Kind.SCRY_TALISMAN || effective == Kind.STEAL_ENEMY || effective == Kind.SHOOT_BOW || effective == Kind.SHOOT_TATTEKI || effective == Kind.LOAD_TATTEKI || effective == Kind.THROW_SHURIKEN || effective == Kind.TOGGLE_CLOAK || effective == Kind.PRICK_CHALICE || effective == Kind.RELEASE_CAPE || effective == Kind.ACTIVATE_EYE || (effective!=null&&effective.beaconAction()) || effective == Kind.HOURGLASS_FREEZE || effective == Kind.HOURGLASS_STOP || (effective!=null&&effective.hornAction()) || effective == Kind.THROW_MISSILE || effective == Kind.THROW_ITEM || effective == Kind.THROW_POTION || effective == Kind.THROW_BOMB || effective == Kind.RECLAIM_TRAP || effective == Kind.DRAGON_BREATH || (effective!=null&&(effective.honeyAction()||effective.droneAction()||effective.slimeAction())) || effective == Kind.WEAPON_ABILITY || effective == Kind.NINJA_TRANSPORT || effective == Kind.NINJA_TAIJUTSU || (effective!=null&&effective.clericSpell())) && hero.cooldown() > 0) {
                recoveries[slot] = new Recovery(actionId, effective, scheduledTime);
            }
            for (int i = 0; i < 2; i++) if (party.incapacitated(members[i])) recoveries[i] = null;
            syncSentryRooms();
            party.refreshVision();
            reconcileModeAtBoundary();
            // A forced movement may invalidate a queued cell/target even if
            // HP is unchanged and combat mode was already active. Never run
            // an intent submitted from the previous coordinate after a pull,
            // knockback or teleport by another actor. Normal self movement
            // remains eligible for exploration alignment and automatic paths.
            boolean forcedMovement=hero!=members[0]&&members[0].pos!=pos0
                    ||hero!=members[1]&&members[1].pos!=pos1;
            boolean hit=members[0].HP<hp0||members[1].HP<hp1;
            // A curse tick must not repeatedly revoke a complete safe stair agreement.
            // Movement, death, threats and connection changes still independently revoke it.
            if(forcedMovement||hit&&(!CoopAscent.isPulse(scheduled)||party.votedTransition()==null)){
                if(party.inputs().epoch()==epoch)party.inputs().invalidateWorldInput();
            }
            if (hero != null && hero.pos == from && hero.actionSpendCount() == spendCount) {
                journal.commit(CoopWorldJournal.EventType.REJECTED_BOUNDARY, scheduled, null,
                        0, intent == null ? -1 : intent.sequence, from, hero.pos, -1);
                return Result.INVALID_ACTION;
            }
            boolean ordinary = effective == Kind.CELL || effective == Kind.WAIT || effective == Kind.FOLLOW;
            if (hero != null && ordinary && mode == Mode.EXPLORATION
                    && party.inputs().mode() == mode && epoch == party.inputs().epoch()) {
                lastOrdinary = hero;
                lastOrdinaryTime = scheduledTime;
                lastOrdinaryEpoch = epoch;
            }
            if (hero != null && ordinary && party.bothActive() && !recovering() && mode == Mode.EXPLORATION && party.inputs().mode() == mode
                    && epoch == party.inputs().epoch()) {
                // The original local actor clock can have different phases
                // after a utility, native recovery or a floor transition.
                // Pair two actually committed ordinary actions in the same
                // safe epoch; requiring equal start times can permanently
                // disable exploration pacing for arbitrarily fractional gear.
                if (firstOfPair != null && firstOfPair != hero && pairEpoch == epoch) {
                    CoopExplorationClock.alignCompletedPair(firstOfPair, hero);
                    firstOfPair = null;
                } else {
                    firstOfPair = hero;
                    pairEpoch = epoch;
                }
            } else if (recovering() || hero != null && !ordinary && !(effective!=null&&effective.warAction()) && effective!=Kind.USE_MASTERY && !(effective!=null&&effective.freemanAction()) && effective!=Kind.DRONE_GUIDE && effective!=Kind.DRONE_RECYCLE && effective!=Kind.UPGRADE_TALENT && effective!=Kind.SET_QUICK_SLOT && effective!=Kind.CHAMPION_SWAP && effective!=Kind.ACTIVATE_BERSERK && effective!=Kind.ACTIVATE_FREERUN && effective!=Kind.CHOOSE_FIGHT_STANCE && effective!=Kind.SLIME_ABSORB && effective!=Kind.DARK_HOOK && !(effective!=null&&effective.alchemyAction())
                    &&!(effective==Kind.WEAPON_ABILITY&&intent.quantity==from&&hero.pos==from)
                    || mode != party.inputs().mode() || epoch != party.inputs().epoch()) firstOfPair = null;
            CoopWorldJournal.EventType event = hero == null ? CoopWorldJournal.EventType.WORLD : CoopWorldJournal.EventType.HERO;
            int target = (effective == Kind.CAST_BEACON || effective == Kind.ZAP_WAND || effective == Kind.CAST_CHAINS || effective == Kind.KEY_INSERT || effective == Kind.SCRY_TALISMAN || effective == Kind.STEAL_ENEMY || effective == Kind.SHOOT_BOW || effective == Kind.SHOOT_TATTEKI || effective == Kind.THROW_SHURIKEN || effective == Kind.SPRAY_GUN || (effective!=null&&effective.ritualAction()) || effective == Kind.THROW_MISSILE || effective == Kind.THROW_ITEM || effective == Kind.THROW_POTION || effective == Kind.THROW_BOMB || effective == Kind.RECLAIM_TRAP || effective == Kind.DRAGON_BREATH || effective == Kind.HONEY_THROW || effective == Kind.DRONE_GUIDE || effective == Kind.WEAPON_ABILITY || (effective!=null&&effective.clericSpell())) ? intent.quantity : effective == Kind.NINJA_TRANSPORT || effective == Kind.NINJA_DISMISS || effective == Kind.SLIME_ABSORB || effective == Kind.SHADOW_CLONE_SWAP || effective == Kind.DARK_HOOK || effective == Kind.TARGET_ARMOR_ABILITY || effective == Kind.ATTACK || effective == Kind.PREPARED_ATTACK || effective == Kind.RESCUE || effective == Kind.RECALL || effective == Kind.UNLOCK || effective == Kind.MINE_TERRAIN || effective == Kind.OPEN_CHEST || effective == Kind.INTERACT_BOSS ? intent.cell : -1;
            if (scheduled instanceof CoopParty.TimedEvent) {
                CoopParty.TimedEvent timer = (CoopParty.TimedEvent) scheduled;
                actionId = timer.actionId;
                target = members[timer.target].id();
                if (timer instanceof CoopParty.Rescue) {
                    effective = Kind.RESCUE;
                    event = timer.succeeded ? CoopWorldJournal.EventType.RESCUE_COMPLETE : CoopWorldJournal.EventType.RESCUE_CANCELLED;
                } else event = CoopWorldJournal.EventType.BLEEDOUT;
            }
            journal.commit(event, scheduled, effective, actionId, intent == null ? -1 : intent.sequence,
                    from, hero == null ? -1 : hero.pos, target);
            return Result.ADVANCED;
        } catch (RuntimeException | Error ex) {
            failed = true;
            party.inputs().invalidateWorldInput();
            throw ex; // never repeat a partially executed world action
        }
    }

    private void reconcileModeAtBoundary() {
        Mode mode = party.inputs().mode();
        if (mode == precedingMode) return;
        firstOfPair = null;
        if (mode == Mode.EXPLORATION && party.bothActive() && !recovering()) {
            Hero[] h = party.heroes();
            // Do not erase combat debt. Re-enter the shared walking pace by
            // postponing only the earlier opportunity after a safe boundary.
            if (!CoopExplorationClock.alignOnDisengage(h[0], h[1])) {
                party.inputs().changeMode(Mode.COMBAT);
                mode = Mode.COMBAT;
            }
        }
        precedingMode = mode;
    }

    /** Shared by explicit movement, following and native Vertigo redirection.
     * A lone hero may not change the shared floor through a pit. */
    static boolean safeStep(Hero hero, int cell) {
        Level floor = Dungeon.level;
        // Native wells are AVOID rather than PASSABLE. Permit only a
        // deliberate adjacent entrance into a live physical well; neither
        // automatic routing nor arbitrary ability landings acquire it.
        if(floor!=null&&cell>=0&&cell<floor.length()&&floor.insideMap(cell)
                &&floor.adjacent(hero.pos,cell)&&floor.map[cell]==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WELL
                &&!floor.pit[cell]&&Actor.findChar(cell)==null&&floor.traps.get(cell)==null){
            return com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(cell,
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.WaterOfHealth.class)>0
                    ||com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(cell,
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.WaterOfAwareness.class)>0;
        }
        return floor!=null&&safeAbilityLanding(hero,cell)&&floor.adjacent(hero.pos,cell);
    }

    /** Native ability landings have the same callback safety gate, but may be non-adjacent. */
    public static boolean safeAbilityLanding(Hero hero,int cell) {
        Level floor=Dungeon.level;
        if(floor==null||cell<0||cell>=floor.length()||!floor.insideMap(cell)
                ||floor.pit[cell]||Actor.findChar(cell)!=null)return false;
        com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap trap=floor.traps.get(cell);
        if(trap==null||!trap.active)return floor.passable[cell];
        // Exact ordinary explosive pressure, not its Abyss/tower variants.
        // The same audited native geometry applies to voluntary steps and
        // ability landings. Reject volatile/unknown callbacks before cost.
        if(trap.getClass()==com.shatteredpixel.shatteredpixeldungeon.levels.traps.GnollRockfallTrap.class)
            return Dungeon.branch==1&&CoopParty.active()!=null&&CoopParty.active().miningDiagnostic()
                    &&(floor.passable[cell]||floor.avoid[cell]);
        if(trap.getClass()==com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap.class)
            return (floor.passable[cell]||floor.avoid[cell])&&com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.coopBlastAllowed(cell);
        if(trap.getClass()==com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisintegrationTrap.class)
            return (floor.passable[cell]||floor.avoid[cell])&&com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisintegrationTrap.coopHeapAllowed(cell);
        if(trap.getClass()==com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisarmingTrap.class)
            return (floor.passable[cell]||floor.avoid[cell])&&com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisarmingTrap.coopLandingAllowed(hero,cell);
        if(trap.getClass()==com.shatteredpixel.shatteredpixeldungeon.levels.traps.GuardianTrap.class)
            return (floor.passable[cell]||floor.avoid[cell])&&com.shatteredpixel.shatteredpixeldungeon.levels.traps.GuardianTrap.coopPlacementSupported();
        if(trap.getClass()==com.shatteredpixel.shatteredpixeldungeon.levels.traps.DistortionTrap.class)
            return (floor.passable[cell]||floor.avoid[cell])&&com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap.coopOrdinarySummonFloor();
        // Explicit native steps may enter supported live traps, including
        // Terrain.TRAP (AVOID rather than PASSABLE). Never block spent traps.
        return (floor.passable[cell]||floor.avoid[cell])
                && (trap instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap
                    ||trap instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap
                    || supportedRegionalTrap(trap.getClass()));
    }

    /** Same exact weapon admission used by the ordinary equipment path. */
    public static boolean nativeDisarmWeaponAllowed(com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon weapon){
        return weapon!=null&&CoopEquipment.weapon(weapon)&&weapon.quantity()==1&&!weapon.stackable
                &&weapon.whaleOwner()==0&&!weapon.isExtractionRaidLoot()
                &&!com.shatteredpixel.shatteredpixeldungeon.Challenges.isItemBlocked(weapon);
    }

    private static boolean supportedRegionalTrap(Class<?> type) {
        return type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.ShockingTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.ToxicTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.ConfusionTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.OozeTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.FlockTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.SummoningTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.TeleportationTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.WarpingTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.TransformationTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.GatewayTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.BurningTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrippingTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.GeyserTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrimTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.WeakeningTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.FlashingTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.StormTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.CorrosionTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.RimeTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.FrostTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.BlazingTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.InfernalTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.CursedFlameTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.SoulScorchTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.CursingTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.MaliceTrap.class
                ||type==com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap.class;
    }

    /**
     * One shortest step to any unoccupied neighbor of the teammate, using
     * only disclosed terrain and obstacles. A detour may initially increase
     * straight-line distance. Never route through fog, a visible trap, pit,
     * closed container or occupied square, or directly onto the teammate.
     */
    static int disclosedFollowStep(int w,int h,int[] terrain,boolean[] blocked,int src,int target) {
        if(w<3||h<3||terrain.length!=w*h||blocked.length!=terrain.length
                ||src<0||src>=terrain.length||target<0||target>=terrain.length||src==target)return -1;
        if(Math.max(Math.abs(src%w-target%w),Math.abs(src/w-target/w))<=1)return -1;
        int[] first=new int[terrain.length],queue=new int[terrain.length];
        Arrays.fill(first,-1);first[src]=src;queue[0]=src;
        int tail=1;
        for(int head=0;head<tail;head++){
            int p=queue[head];
            if(p!=src&&Math.max(Math.abs(p%w-target%w),Math.abs(p/w-target/w))==1)return first[p];
            for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
                int x=p%w+dx,y=p/w+dy;
                if(x<=0||x>=w-1||y<=0||y>=h-1)continue;
                int c=x+y*w,t=terrain[c];
                if(c==target||first[c]>=0||blocked[c]||t<0||t>=Terrain.flags.length
                        ||(Terrain.flags[t]&Terrain.PASSABLE)==0
                        ||(Terrain.flags[t]&(Terrain.PIT|Terrain.AVOID|Terrain.SECRET))!=0)continue;
                first[c]=p==src?c:first[p];queue[tail++]=c;
            }
        }
        return -1;
    }

    private int followCell(Hero hero, Hero[] members) {
        Hero other = members[0] == hero ? members[1] : members[0];
        Level floor = Dungeon.level;
        if (party.incapacitated(other) || floor.adjacent(hero.pos, other.pos)) return -1;

        CoopWorldJournal.Frame disclosed=journal.lastDisclosed(party.inputs().slotOf(hero));
        // FOLLOW cannot use authority-only coordinates as a position oracle.
        if(party.privateVision()&&(other.pos<0||other.pos>=hero.fieldOfView.length||!hero.fieldOfView[other.pos]
                ||disclosed.player(party.slotOf(other)).cell!=other.pos))return -1;
        int[] terrain=disclosed.terrain();
        boolean[] blocked=new boolean[terrain.length];
        for(CoopWorldJournal.Entity e:disclosed.entities)
            if(e.id!=hero.id()&&e.life!=CoopParty.Life.LOST&&e.cell>=0&&e.cell<blocked.length)blocked[e.cell]=true;
        // A following player never opens a container on their behalf.
        for(CoopWorldJournal.HeapView heap:disclosed.visibleHeaps)
            if(!"HEAP".equals(heap.type))blocked[heap.cell]=true;
        int[] caution=disclosed.hazards();
        for(int i=0;i<caution.length;i+=2)
            if((caution[i+1]&AUTO_PATH_CAUTION_MASK)!=0)blocked[caution[i]]=true;
        int next=disclosedFollowStep(floor.width(),floor.height(),terrain,blocked,hero.pos,other.pos);
        if(next<0)return -1;
        // Final authoritative, adjacent safety gate. A blocker outside
        // the disclosed map cannot be used to reveal an alternate path.
        if(!safeStep(hero,next))return -1;
        com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap trap=floor.traps.get(next);
        if(trap!=null&&trap.active&&trap.visible)return -1;
        if(floor instanceof com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel
                &&((com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel)floor).coopTrapVisible(next))return -1;
        // Even if a newly appeared danger was not in the last committed
        // projection, do not automatically enter a personally visible one.
        int[] visible=CoopWorldJournal.visibleHazards(floor,hero.fieldOfView);
        for(int i=0;i<visible.length;i+=2)
            if(visible[i]==next&&(visible[i+1]&AUTO_PATH_CAUTION_MASK)!=0)return -1;
        return next;
    }
}
