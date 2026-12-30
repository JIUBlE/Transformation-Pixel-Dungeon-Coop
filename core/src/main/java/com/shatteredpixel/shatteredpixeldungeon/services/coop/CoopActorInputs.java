package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.watabou.utils.Bundle;

/**
 * Session-owned input boundary for the original Java actor engine.
 *
 * The transport authenticates the player slot; only the authority's actor thread
 * consumes a command for the Hero selected by the original scheduler. This class
 * never advances time, changes Dungeon.hero, or invokes an action from a socket
 * thread. World validation and action execution belong to the authority.
 */
public final class CoopActorInputs {
    public static final int ARMOR_TRANSFER_SEAL=7, ARMOR_KEEP_NEW_GLYPH=8;
    public enum Mode { EXPLORATION, COMBAT }
    public enum Kind { CELL, ATTACK, WAIT, EAT_RATION, RESCUE, PICKUP_ASH, PICKUP_GOLD, PICKUP_KEY, PICKUP_ITEM, DROP_ITEM, BUY_OFFER, SELL_OFFER, EQUIP_ITEM, UNEQUIP_ITEM, DRINK_POTION, READ_TARGET_SCROLL, ZAP_WAND, UNLOCK, RECALL, TRANSITION, PIT_DESCENT, FOLLOW, STANDBY_ON, STANDBY_OFF, CANCEL, SHOOT_BOW, TOGGLE_CLOAK, THROW_MISSILE, THROW_POTION, WEAPON_ABILITY, GUIDING_LIGHT, HOLY_WEAPON, HOLY_WARD, BLESS_SPELL, INTERACT_BOSS, FINISH_RUN, START_ASCENT, SEARCH, OPEN_CHEST, READ_SCROLL, RESOLVE_PENDING_SCROLL, CANCEL_PENDING_SCROLL, UPGRADE_TALENT, CHOOSE_SUBCLASS, ACTIVATE_BERSERK, CHOOSE_ARMOR_ABILITY, ACTIVATE_ARMOR_ABILITY, TRANSFER_CLASS_ARMOR, TARGET_ARMOR_ABILITY, SET_QUICK_SLOT, PRICK_CHALICE, RELEASE_CAPE, HOURGLASS_FREEZE, HOURGLASS_STOP, HOURGLASS_STASIS, HORN_SNACK, HORN_EAT, HORN_FEED, CAST_CHAINS, SCRY_TALISMAN, STEAL_ENEMY, STEAL_OFFER, ACTIVATE_EYE, BEACON_SET, BEACON_RETURN, CAST_BEACON, KEY_INSERT, FRIENDLY_FIRE_ON, FRIENDLY_FIRE_OFF, PICKUP_ENERGY, ALCHEMY_CRAFT, ALCHEMY_ENERGIZE, ALCHEMY_PLAN, ALCHEMY_TOOLKIT_UPGRADE, HONEY_SHATTER, HONEY_THROW, HONEY_EAT, USE_MASTERY, USE_INSPIRATION, DRAGON_BREATH, DRONE_MAKE, DRONE_GUIDE, DRONE_RECYCLE, DRONE_UPGRADE, THROW_SHURIKEN, SEED_BODY, SEED_EAT, SEED_PLANT, SLIME_MATERIAL, PACKAGE_CHOOSE, AFFIX_SEAL, ROYAL_RUNE_ENCHANT, ROYAL_RUNE_GLYPH, SPRAY_GUN, SPRAY_LOAD_ENERGY, SPRAY_LOAD_POTION, RITUAL_ATTACK, RITUAL_STAB, ROYAL_RUNE_TRANSFORM, ACTIVATE_FREERUN, STONE_ENCHANT, PREPARED_ATTACK, SUBCLASS_PRISM, RAVENS_INSPECT, STAFF_IMBUE, THROW_ITEM, CHOOSE_FIGHT_STANCE, ALCHEMY_REASON, LIGHT_TORCH, SHOOT_TATTEKI, LOAD_TATTEKI, THROW_BOMB, NINJA_TRANSPORT, NINJA_DISMISS, NINJA_TAIJUTSU, NINJA_THROW_PREPARE, SLIME_ABSORB, DARK_HOOK, FIX_DAMAGE_GEAR, CHAMPION_SWAP, SHADOW_CLONE_SWAP, WAR_START_WAVE, WAR_ORDER, WAR_DUEL, WAR_LEND, WAR_RETURN_LOAN, WAR_CLAIM_RETURN, BLESS_ANKH, ANKH_CONFIRM, ANKH_DECLINE, WONDROUS_RETURN_AGREE, WONDROUS_RETURN_DECLINE;
        public boolean warAction(){return this==WAR_START_WAVE||this==WAR_ORDER||this==WAR_DUEL||this==WAR_LEND||this==WAR_RETURN_LOAN||this==WAR_CLAIM_RETURN;}
        public boolean warCommand(){return this==WAR_START_WAVE||this==WAR_ORDER||this==WAR_LEND||this==WAR_RETURN_LOAN;}
        public boolean ninjaAction(){return this==NINJA_TRANSPORT||this==NINJA_DISMISS||this==NINJA_TAIJUTSU||this==NINJA_THROW_PREPARE;}
        public boolean ritualAction(){return this==RITUAL_ATTACK||this==RITUAL_STAB;}
        public boolean sprayAction(){return this==SPRAY_GUN||this==SPRAY_LOAD_ENERGY||this==SPRAY_LOAD_POTION;}
        public boolean droneAction(){return this==DRONE_MAKE||this==DRONE_GUIDE||this==DRONE_RECYCLE||this==DRONE_UPGRADE;}
        public boolean slimeAction(){return this==SEED_BODY||this==SEED_EAT||this==SEED_PLANT||this==SLIME_MATERIAL;}
        public boolean freemanAction(){return this==PACKAGE_CHOOSE||this==AFFIX_SEAL;}
        /** Historic rune selector dispatch group, not a class eligibility check. */
        public boolean princessAction(){return this==ROYAL_RUNE_ENCHANT||this==ROYAL_RUNE_GLYPH||this==ROYAL_RUNE_TRANSFORM||this==STONE_ENCHANT;}
        public boolean honeyAction(){return this==HONEY_SHATTER||this==HONEY_THROW||this==HONEY_EAT;}
        public boolean selectorPotionAction(){return this==USE_MASTERY||this==USE_INSPIRATION;}
        public boolean alchemyAction(){return this==ALCHEMY_CRAFT||this==ALCHEMY_ENERGIZE||this==ALCHEMY_PLAN||this==ALCHEMY_TOOLKIT_UPGRADE||this==ALCHEMY_REASON;}
        public boolean friendlyFireOption(){return this==FRIENDLY_FIRE_ON||this==FRIENDLY_FIRE_OFF;}
        public boolean beaconAction(){return this==BEACON_SET||this==BEACON_RETURN||this==CAST_BEACON;}
        public boolean hornAction(){return this==HORN_SNACK||this==HORN_EAT||this==HORN_FEED;}
        public boolean sharedPickup(){return this==PICKUP_ASH||this==PICKUP_GOLD||this==PICKUP_KEY||this==PICKUP_ENERGY;}
        public boolean wondrousReturnDecision(){return this==WONDROUS_RETURN_AGREE||this==WONDROUS_RETURN_DECLINE;}
        public boolean ankhDecision(){return this==ANKH_CONFIRM||this==ANKH_DECLINE;}
        public boolean pendingScrollAction(){return this==RESOLVE_PENDING_SCROLL||this==CANCEL_PENDING_SCROLL;}
        public boolean clericSpell(){return this==GUIDING_LIGHT||this==HOLY_WEAPON||this==HOLY_WARD||this==BLESS_SPELL;}
    }

    public static final class Intent {
        public final Kind kind;
        /** CELL destination, actor ID for ATTACK, or owned food handle for EAT_RATION (-1 quick eat). */
        public final int cell;
        /** OPEN_CHEST: container handle; UNLOCK: expected terrain; DROP_ITEM: exact stack quantity; EQUIP_ITEM: native slot or explicit seal transfer choice; READ_TARGET_SCROLL: own target item handle; ZAP_WAND/SHOOT_BOW/THROW_SHURIKEN/THROW_MISSILE/THROW_POTION/DRAGON_BREATH/WEAPON_ABILITY and cleric spells: target map cell; otherwise zero. */
        public final int quantity;
        public final long sequence;
        public final long epoch;
        public final boolean automatic;

        private Intent(Kind kind, int cell, int quantity, long sequence, long epoch, boolean automatic) {
            this.kind = kind;
            this.cell = cell;
            this.quantity = quantity;
            this.sequence = sequence;
            this.epoch = epoch;
            this.automatic = automatic;
        }
    }

    private static final class Slot {
        final Hero hero;
        long lastSequence = -1;
        Intent pending, pendingAnkh, pendingWondrousReturn;
        boolean ankhDecisionAllowed;
        boolean standby;
        boolean follow;
        boolean connected = true;
        boolean downed;
        boolean spectator;
        boolean cancelRequested;
        boolean pendingRead;
        int transitionCell = -1;
        boolean finishVote,ascentVote,fallVote;

        Slot(Hero hero) { this.hero = hero; }

        void cancelAutomation() {
            pending = null;pendingAnkh=null;pendingWondrousReturn=null;
            standby = false;
            follow = false;
            cancelRequested = false;
            transitionCell = -1;
            finishVote = false;ascentVote=false;fallVote=false;
        }
    }

    private final Slot[] slots;
    private int wondrousReturnToken,wondrousReturnOwner=-1;
    private long epoch;
    private Mode mode = Mode.EXPLORATION;
    private boolean friendlyFire;
    private final boolean[] friendlyVote=new boolean[2];
    public synchronized boolean friendlyFire(){return friendlyFire;}
    public synchronized boolean friendlyVote(int seat){slot(seat);return friendlyVote[seat];}

    public CoopActorInputs(Hero first, Hero second) {
        if (first == null || second == null || first == second)
            throw new IllegalArgumentException("Two distinct heroes required");
        slots = new Slot[]{new Slot(first), new Slot(second)};
    }

    private Slot slot(int index) {
        if (index < 0 || index >= slots.length) throw new IllegalArgumentException("slot");
        return slots[index];
    }

    public int slotOf(Hero hero) {
        return slots[0].hero == hero ? 0 : slots[1].hero == hero ? 1 : -1;
    }

    public Hero hero(int index) { return slot(index).hero; }

    public synchronized long epoch() { return epoch; }
    public synchronized long lastSequence(int index) { return slot(index).lastSequence; }
    public synchronized Mode mode() { return mode; }
    public synchronized boolean standby(int index) { return slot(index).standby; }
    public synchronized boolean follow(int index) { return slot(index).follow; }
    /** Authority-only failed automation boundary; do not spend an idle turn or
     * clear the other slot's already queued explicit input. */
    public synchronized void stopFollow(int index) { slot(index).follow=false; }

    /** Modal item selection belongs exclusively to the reader; no automation
     * or another explicit action may replace the already committed read. */
    public synchronized void setPendingRead(int index,boolean pending){
        Slot s=slot(index);s.pendingRead=pending;s.cancelAutomation();
    }

    public synchronized void setAnkhDecisionAllowed(int index,boolean allowed){
        Slot s=slot(index);s.ankhDecisionAllowed=allowed;s.pendingAnkh=null;
    }
    public synchronized Intent takeAnkhDecision(int index){
        Slot s=slot(index);Intent selected=s.pendingAnkh;s.pendingAnkh=null;return selected;
    }

    /** Authority sets the current offer. No normal action queue is replaced. */
    public synchronized void setWondrousReturnOffer(int token,int owner){
        if(token<0||token==0&&owner!=-1||token>0&&(owner<0||owner>1))throw new IllegalArgumentException("curse return offer");
        if(token!=wondrousReturnToken||owner!=wondrousReturnOwner){
            wondrousReturnToken=token;wondrousReturnOwner=owner;
            // Retired queued controls are consumed as stale, not silently
            // transformed into a decision on the next offer.
        }
    }
    public synchronized int nextWondrousReturnDecisionSlot(){
        // If two decisions reached authority before the same boundary,
        // either player's explicit decline wins independent of seat order.
        for(int i=0;i<2;i++)if(slots[i].pendingWondrousReturn!=null
                &&slots[i].pendingWondrousReturn.kind==Kind.WONDROUS_RETURN_DECLINE)return i;
        for(int i=0;i<2;i++)if(slots[i].pendingWondrousReturn!=null)return i;
        return -1;
    }
    public synchronized Intent takeWondrousReturnDecision(int index){
        Slot s=slot(index);Intent selected=s.pendingWondrousReturn;s.pendingWondrousReturn=null;return selected;
    }
    public synchronized boolean paused() {
        return (!slots[0].connected && !slots[0].spectator) || (!slots[1].connected && !slots[1].spectator);
    }

    /** Connections and automation are intentionally never persisted. */
    public synchronized Bundle checkpoint(){
        Bundle b=new Bundle();b.put("last_sequence",new long[]{slots[0].lastSequence,slots[1].lastSequence});
        b.put("epoch",epoch);b.put("mode",mode);b.put("friendly_fire",friendlyFire);
        return b;
    }
    public synchronized void restoreCheckpoint(Bundle b,boolean[] downed,boolean[] spectator){
        long[] seq=b.getLongArray("last_sequence");
        long prior=b.getLong("epoch");
        if(seq==null||seq.length!=2||prior<0||prior>=Long.MAX_VALUE-2||seq[0]<-1||seq[1]<-1)
            throw new IllegalArgumentException("Invalid checkpoint input receipt");
        mode=b.getEnum("mode",Mode.class);epoch=prior+1;
        friendlyFire=b.getBoolean("friendly_fire");friendlyVote[0]=friendlyVote[1]=false;
        for(int i=0;i<2;i++){
            Slot s=slots[i];s.lastSequence=seq[i];s.downed=downed[i];s.spectator=spectator[i];s.connected=false;s.cancelAutomation();
        }
    }

    /** Latest explicit input wins; a repeated packet cannot queue extra waits. */
    public synchronized boolean submit(int authenticatedSlot, long sequence, long expectedEpoch,
                                       Kind kind, int cell) {
        return submit(authenticatedSlot,sequence,expectedEpoch,kind,cell,0);
    }

    public synchronized boolean submit(int authenticatedSlot,long sequence,long expectedEpoch,
                                       Kind kind,int cell,int quantity) {
        Slot s = slot(authenticatedSlot);
        if(kind!=null&&kind.wondrousReturnDecision()){
            if(sequence<0||sequence<=s.lastSequence||epoch!=expectedEpoch||paused()||!s.connected||s.downed||s.spectator
                    ||!s.hero.isAlive()||s.pendingWondrousReturn!=null||wondrousReturnToken<=0||cell!=wondrousReturnToken||quantity!=0
                    ||kind==Kind.WONDROUS_RETURN_AGREE&&authenticatedSlot==wondrousReturnOwner)return false;
            s.lastSequence=sequence;s.pendingWondrousReturn=new Intent(kind,cell,quantity,sequence,epoch,false);return true;
        }
        if(kind!=null&&kind.ankhDecision()){
            if(sequence<0||sequence<=s.lastSequence||epoch!=expectedEpoch||paused()||!s.connected
                    ||!s.downed||s.spectator||!s.ankhDecisionAllowed||s.pendingAnkh!=null
                    ||(kind==Kind.ANKH_CONFIRM?(cell<0||quantity<0||cell>0&&cell==quantity):(cell!=-1||quantity!=0)))
                return false;
            s.lastSequence=sequence;s.pendingAnkh=new Intent(kind,cell,quantity,sequence,epoch,false);return true;
        }
        if(kind!=null&&kind.friendlyFireOption()){
            if(sequence<0||expectedEpoch!=epoch||sequence<=s.lastSequence||!s.connected||cell!=-1||quantity!=0)return false;
            if(kind==Kind.FRIENDLY_FIRE_ON){
                if(paused()||slots[0].spectator||slots[1].spectator||slots[0].downed||slots[1].downed||!slots[0].hero.isAlive()||!slots[1].hero.isAlive())return false;
                s.lastSequence=sequence;s.pending=null;
                if(!friendlyFire){
                    friendlyVote[authenticatedSlot]=true;
                    if(friendlyVote[0]&&friendlyVote[1]){
                        friendlyFire=true;friendlyVote[0]=friendlyVote[1]=false;
                        invalidateWorldInput();
                    }
                }
            }else{
                s.lastSequence=sequence;s.pending=null;friendlyVote[0]=friendlyVote[1]=false;
                if(friendlyFire){friendlyFire=false;invalidateWorldInput();}
            }
            return true;
        }
        if (kind == null || sequence < 0 || expectedEpoch != epoch || sequence <= s.lastSequence
                || paused() || s.downed || !s.hero.isAlive()||s.hero.buff(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass.timeStasis.class)!=null||s.pendingRead!=kind.pendingScrollAction()) return false;
        if ((kind.warAction() ? cell<=0||quantity<0||(kind==Kind.WAR_LEND?quantity==0:kind==Kind.WAR_START_WAVE?quantity>3:kind!=Kind.WAR_ORDER&&quantity!=0) : kind==Kind.CHAMPION_SWAP ? cell<0||quantity<0||(cell==0&&quantity==0) : kind==Kind.NINJA_TRANSPORT ? quantity<0||quantity>2||(quantity==0?cell<0:cell!=-1) : kind==Kind.NINJA_TAIJUTSU ? cell<=0||quantity<0||quantity>2 : kind==Kind.NINJA_THROW_PREPARE ? cell!=-1||quantity<0||quantity>2 : kind==Kind.NINJA_DISMISS ? cell<=0||quantity!=0 : kind==Kind.DRONE_MAKE ? cell<=0||quantity<0||quantity>9 : kind==Kind.ALCHEMY_REASON ? cell!=-1||quantity!=0 : kind==Kind.SET_QUICK_SLOT ? quantity<0||quantity>=6||cell==0||cell< -1 : kind==Kind.CHOOSE_FIGHT_STANCE ? quantity<0||quantity>2||cell<0||cell>2 : kind==Kind.UPGRADE_TALENT ? quantity<0||quantity>32 : kind==Kind.DROP_ITEM||kind.alchemyAction() ? quantity<=0 : kind==Kind.EQUIP_ITEM ? quantity<1||quantity>ARMOR_KEEP_NEW_GLYPH : (kind==Kind.TRANSFER_CLASS_ARMOR||kind==Kind.READ_TARGET_SCROLL||kind==Kind.HORN_FEED||kind==Kind.STEAL_OFFER||kind.pendingScrollAction()||kind==Kind.USE_MASTERY||kind==Kind.DRONE_UPGRADE||kind==Kind.DRONE_RECYCLE) ? quantity<=0 : kind==Kind.USE_INSPIRATION ? quantity<1||quantity>4 : kind==Kind.PACKAGE_CHOOSE ? quantity<1||quantity>6 : (kind==Kind.AFFIX_SEAL||kind==Kind.SUBCLASS_PRISM||kind==Kind.STAFF_IMBUE||kind.princessAction()||kind==Kind.SPRAY_LOAD_POTION||kind==Kind.LOAD_TATTEKI) ? quantity<=0 : (kind==Kind.OPEN_CHEST||kind==Kind.UNLOCK||kind==Kind.ZAP_WAND || kind==Kind.CAST_CHAINS || kind==Kind.CAST_BEACON || kind==Kind.KEY_INSERT || kind==Kind.SCRY_TALISMAN || kind==Kind.STEAL_ENEMY||kind==Kind.SHOOT_BOW || kind==Kind.SHOOT_TATTEKI||kind==Kind.THROW_SHURIKEN||kind==Kind.SPRAY_GUN||kind.ritualAction()||kind==Kind.THROW_MISSILE || kind==Kind.THROW_ITEM || kind==Kind.THROW_POTION||kind==Kind.THROW_BOMB||kind==Kind.DRAGON_BREATH||kind==Kind.HONEY_THROW||kind==Kind.DRONE_GUIDE||kind==Kind.WEAPON_ABILITY||kind.clericSpell()) ? quantity<0 : quantity!=0)
                || (kind==Kind.TRANSFER_CLASS_ARMOR||kind==Kind.CHOOSE_ARMOR_ABILITY||kind==Kind.CHOOSE_SUBCLASS||kind==Kind.SUBCLASS_PRISM||kind==Kind.STAFF_IMBUE||kind==Kind.UPGRADE_TALENT||kind==Kind.PICKUP_ITEM||kind==Kind.DROP_ITEM||kind==Kind.BUY_OFFER || kind==Kind.STEAL_OFFER||kind==Kind.SELL_OFFER||kind==Kind.EQUIP_ITEM||kind==Kind.UNEQUIP_ITEM||kind==Kind.DRINK_POTION||kind==Kind.LIGHT_TORCH||kind==Kind.BLESS_ANKH||kind==Kind.FIX_DAMAGE_GEAR||kind.selectorPotionAction()||kind.freemanAction()||kind.princessAction()||kind.sprayAction()||kind.ritualAction()||kind==Kind.RAVENS_INSPECT||kind==Kind.READ_SCROLL||kind==Kind.READ_TARGET_SCROLL||kind==Kind.RESOLVE_PENDING_SCROLL||kind==Kind.ZAP_WAND || kind==Kind.CAST_CHAINS || kind==Kind.CAST_BEACON || kind==Kind.KEY_INSERT || kind==Kind.SCRY_TALISMAN || kind==Kind.STEAL_ENEMY||kind==Kind.SHOOT_BOW ||kind==Kind.SHOOT_TATTEKI||kind==Kind.LOAD_TATTEKI||kind==Kind.THROW_SHURIKEN||kind==Kind.TOGGLE_CLOAK||kind==Kind.PRICK_CHALICE||kind==Kind.RELEASE_CAPE||kind==Kind.ACTIVATE_EYE||kind.beaconAction()||kind==Kind.HOURGLASS_FREEZE||kind==Kind.HOURGLASS_STOP||kind==Kind.HOURGLASS_STASIS||kind.hornAction()||kind.alchemyAction()||kind.honeyAction()||kind.droneAction()||kind.slimeAction()||kind==Kind.THROW_MISSILE || kind==Kind.THROW_ITEM || kind==Kind.THROW_POTION||kind==Kind.THROW_BOMB||kind==Kind.DRAGON_BREATH||kind==Kind.WEAPON_ABILITY||kind.clericSpell())&&kind!=Kind.ALCHEMY_REASON&&cell<=0) return false;
        if ((kind == Kind.DARK_HOOK || kind == Kind.TARGET_ARMOR_ABILITY || kind == Kind.CELL || kind == Kind.TRANSITION || kind == Kind.PIT_DESCENT || kind==Kind.START_ASCENT || kind == Kind.UNLOCK || kind==Kind.OPEN_CHEST) && cell < 0 || (kind == Kind.ATTACK || kind == Kind.PREPARED_ATTACK || kind == Kind.RESCUE || kind == Kind.RECALL || kind == Kind.INTERACT_BOSS || kind == Kind.SLIME_ABSORB || kind == Kind.SHADOW_CLONE_SWAP) && cell <= 0) return false;
        if ((kind == Kind.FOLLOW || kind == Kind.TRANSITION || kind == Kind.PIT_DESCENT || kind==Kind.FINISH_RUN || kind==Kind.START_ASCENT) && mode != Mode.EXPLORATION) return false;
        // Two follower intents have no leader. Do not let mutually following
        // clients spend world time while neither is directing the party.
        // Explicit independent standby remains unchanged.
        if(kind==Kind.FOLLOW){
            Slot leader=slot(1-authenticatedSlot);
            if(cell!=-1||leader.follow||leader.downed||leader.spectator||!leader.hero.isAlive())return false;
        }

        if((kind==Kind.ACTIVATE_ARMOR_ABILITY||kind==Kind.ACTIVATE_BERSERK||kind==Kind.ACTIVATE_FREERUN||kind==Kind.FINISH_RUN||kind==Kind.SEARCH||kind==Kind.CANCEL_PENDING_SCROLL)&&cell!=-1)return false;
        if((kind==Kind.EAT_RATION||kind.sharedPickup())&&cell!=-1&&cell<=0)return false;
        s.lastSequence = sequence;
        s.cancelAutomation();

        switch (kind) {
            case STANDBY_ON: s.standby = true; break;
            case FOLLOW: s.follow = true; break;
            case TRANSITION: s.transitionCell = cell; break;
            case PIT_DESCENT: s.transitionCell = cell;s.fallVote=true;break;
            case FINISH_RUN: s.finishVote = true; break;
            case START_ASCENT: s.transitionCell=cell;s.ascentVote=true;break;
            case STANDBY_OFF: break;
            case CANCEL: s.cancelRequested = true; break;
            default: s.pending = new Intent(kind, cell, quantity, sequence, epoch, false);
        }
        return true;
    }

    /**
     * Called only for the hero whose actor opportunity is being resolved.
     * null means wait for that player, never give away their due opportunity.
     * A sustained intent is synthesized once per call; the engine must invoke
     * this once per actual decision, with its normal action/batch budget.
     */
    public synchronized Intent takeForScheduledHero(Hero scheduledHero) {
        int index = slotOf(scheduledHero);
        if (index < 0 || paused()) return null;
        Slot s = slots[index];
        if (s.downed || !s.hero.isAlive()) return null;
        if (s.pending != null) {
            Intent result = s.pending;
            s.pending = null;
            return result;
        }
        if (s.standby) return new Intent(Kind.WAIT, -1, 0, s.lastSequence, epoch, true);
        if (s.follow && mode == Mode.EXPLORATION)
            return new Intent(Kind.FOLLOW, -1, 0, s.lastSequence, epoch, true);
        return null;
    }

    public synchronized int transitionVote(int index) { return slot(index).transitionCell; }
    public synchronized boolean finishVote(int index){return slot(index).finishVote;}
    public synchronized boolean ascentVote(int index){return slot(index).ascentVote;}
    public synchronized boolean fallVote(int index){return slot(index).fallVote;}

    public synchronized boolean consumeCancelRequest(int slot) {
        Slot s = slot(slot);
        boolean result = s.cancelRequested;
        s.cancelRequested = false;
        return result;
    }

    /** Invalidate all old input across visibility/mode transitions and floor changes. */
    public synchronized void changeMode(Mode newMode) {
        if (newMode == null) throw new IllegalArgumentException("mode");
        if (newMode != mode) {
            mode = newMode;
            invalidateWorldInput();
        }
    }

    public synchronized void invalidateWorldInput() {
        epoch++;
        for (Slot s : slots) s.cancelAutomation();
    }

    /** Threats or damage are handled by the authority, not by untrusted clients. */
    public synchronized void interruptPlayer(int index) {
        // A hazard may affect both pending paths. Invalidate in-flight packets too.
        slot(index);
        invalidateWorldInput();
    }

    public synchronized void setDowned(int index, boolean downed) {
        Slot s = slot(index);
        if (s.downed != downed) {
            s.downed = downed;
            friendlyVote[0]=friendlyVote[1]=false;
            invalidateWorldInput();
        }
    }

    public synchronized void setSpectator(int index, boolean spectator) {
        Slot s = slot(index);
        if (s.spectator != spectator) {
            s.spectator = spectator;
            invalidateWorldInput();
        }
    }

    public synchronized void setConnected(int index, boolean connected) {
        Slot s = slot(index);
        if (s.connected != connected) {
            s.connected = connected;
            friendlyVote[0]=friendlyVote[1]=false;
            if (!s.spectator) invalidateWorldInput();
            else s.cancelAutomation();
        }
    }
}
