package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs;
import com.watabou.utils.Bundle;
import java.util.function.IntPredicate;

/** One native curse return result. Opening a proposal never owns an item,
 * schedules an Actor, spends a turn, or approves another player's movement. */
public final class CoopWondrousReturn {
    public static final float LIFETIME=6f;
    public enum Resolution { NONE, DECLINED, EXPIRED, INVALIDATED, RETURNED }
    public static final class Offer {
        public final int token,ownerSlot,ownerId,sourceDepth,sourceBranch,targetDepth;
        public final long sourceGeneration;
        public final float createdAt,expiresAt;
        private long castActionId=-1;
        private Offer(int token,int ownerSlot,int ownerId,int sourceDepth,int sourceBranch,long sourceGeneration,int targetDepth,float createdAt,float expiresAt){
            this.token=token;this.ownerSlot=ownerSlot;this.ownerId=ownerId;this.sourceDepth=sourceDepth;this.sourceBranch=sourceBranch;
            this.sourceGeneration=sourceGeneration;this.targetDepth=targetDepth;this.createdAt=createdAt;this.expiresAt=expiresAt;
        }
        private Bundle store(){
            Bundle b=new Bundle();b.put("token",token);b.put("owner",ownerSlot);b.put("owner_id",ownerId);b.put("source_depth",sourceDepth);
            b.put("source_branch",sourceBranch);b.put("generation",sourceGeneration);b.put("target_depth",targetDepth);
            if(castActionId<=0)throw new IllegalStateException("Uncommitted native curse return cannot be saved");
            b.put("created",createdAt);b.put("expires",expiresAt);b.put("cast_action",castActionId);return b;
        }
        private static Offer load(Bundle b){
            require(b,"token","owner","owner_id","source_depth","source_branch","generation","target_depth","created","expires","cast_action");
            Offer o=new Offer(b.getInt("token"),b.getInt("owner"),b.getInt("owner_id"),b.getInt("source_depth"),
                    b.getInt("source_branch"),b.getLong("generation"),b.getInt("target_depth"),b.getFloat("created"),b.getFloat("expires"));
            o.castActionId=b.getLong("cast_action");
            if(o.castActionId<=0||o.token<=0||o.ownerSlot<0||o.ownerSlot>1||o.ownerId<=0||o.sourceBranch!=0||o.sourceDepth<2||o.sourceDepth>25
                    ||o.targetDepth<Math.max(1,o.sourceDepth-10)||o.targetDepth>=o.sourceDepth||o.sourceGeneration<0
                    ||!validClock(o.createdAt)||Float.compare(o.expiresAt,o.createdAt+LIFETIME)!=0)throw new IllegalArgumentException("Invalid saved curse return offer");
            return o;
        }
    }
    public static final class Receipt {
        public final Offer offer;
        public final Resolution resolution;
        /** Slot that made the explicit decision, or -1 for world expiry/invalidation. */
        public final int decisionSlot;
        public final long decisionSequence;
        private Receipt(Offer offer,Resolution resolution,int decisionSlot,long decisionSequence){
            this.offer=offer;this.resolution=resolution;this.decisionSlot=decisionSlot;this.decisionSequence=decisionSequence;
        }
        private Bundle store(){
            Bundle b=offer.store();b.put("resolution",resolution);b.put("decision_slot",decisionSlot);b.put("sequence",decisionSequence);return b;
        }
        private static Receipt load(Bundle b){
            require(b,"resolution","decision_slot","sequence");
            Offer o=Offer.load(b);Resolution r=b.getEnum("resolution",Resolution.class);
            int slot=b.getInt("decision_slot");long sequence=b.getLong("sequence");
            if(r==null||r==Resolution.NONE||slot< -1||slot>1||sequence< -1
                    ||(slot<0)!=(sequence<0)||r==Resolution.RETURNED&&slot!=1-o.ownerSlot
                    ||r==Resolution.DECLINED&&slot<0||r!=Resolution.RETURNED&&r!=Resolution.DECLINED&&slot!=-1)
                throw new IllegalArgumentException("Invalid saved curse return receipt");
            return new Receipt(o,r,slot,sequence);
        }
    }
    private int nextToken=1;
    private Offer offer;
    private Receipt receipt;
    public Offer offer(){return offer;}
    public Receipt receipt(){return receipt;}
    /** Keep the canonical float sum on disk (old integral and exactly
     * representable fractional saves are unchanged). Subtracting the rounded
     * sum is not an identity: e.g. 11.707101f + 6f - 11.707101f is 5.999999f.
     * Require a representable forward deadline, and evaluate elapsed native
     * time from the saved origin in double precision so the offer cannot
     * expire a float ULP early or expose a remaining value greater than six. */
    static boolean validClock(float created){
        float expiry=created+LIFETIME;
        return Float.isFinite(created)&&created>=0&&Float.isFinite(expiry)&&expiry>created;
    }
    private static double exactDeadline(Offer o){return (double)o.createdAt+LIFETIME;}
    float remaining(){return offer==null?0:(float)Math.min(LIFETIME,Math.max(0d,exactDeadline(offer)-Actor.absoluteTime()));}
    boolean canOpen(){return offer==null&&nextToken>0&&nextToken<Integer.MAX_VALUE-1;}
    private int token(){if(nextToken<=0||nextToken>=Integer.MAX_VALUE)throw new IllegalStateException("Curse return token exhausted");return nextToken++;}
    void open(CoopParty party,Hero owner,int target){
        if(!canOpen())throw new IllegalStateException("Curse return offer already pending");
        float created=Actor.absoluteTime(),expires=created+LIFETIME;
        if(!validClock(created))throw new IllegalStateException("Curse return clock unavailable");
        offer=new Offer(token(),party.slotOf(owner),owner.id(),Dungeon.depth,Dungeon.branch,party.floorGeneration(),target,created,expires);
        receipt=null;
        // Token is exposed to the decision mailbox only when the driver
        // observes the real successful paid Crown action at its boundary.
    }
    void commitCast(CoopParty party,Hero owner,CoopActorInputs.Kind kind,long actionId,long spends){
        if(offer==null||offer.castActionId>0)return;
        if(owner==null||owner.id()!=offer.ownerId||kind!=CoopActorInputs.Kind.TARGET_ARMOR_ABILITY
                ||actionId<=0||spends!=1)throw new IllegalStateException("Unpaid or unproven native curse return");
        offer.castActionId=actionId;sync(party);
    }
    void sync(CoopParty party){
        boolean paid=offer!=null&&offer.castActionId>0;
        party.inputs().setWondrousReturnOffer(paid?offer.token:0,paid?offer.ownerSlot:-1);
    }
    void validateJournal(long revision){
        if(offer!=null&&(offer.castActionId<=0||offer.castActionId>revision))throw new IllegalArgumentException("Missing actual paid curse return cast receipt");
    }
    Resolution invalid(CoopParty party,IntPredicate destination){
        if(offer==null)return Resolution.NONE;
        if((double)Actor.absoluteTime()>=exactDeadline(offer))return Resolution.EXPIRED;
        if(offer.sourceDepth!=Dungeon.depth||offer.sourceBranch!=Dungeon.branch||offer.sourceGeneration!=party.floorGeneration()
                ||party.heroes()[offer.ownerSlot].id()!=offer.ownerId||!party.wondrousReturnSourceAllowed(party.heroes()[offer.ownerSlot])
                ||destination==null||!destination.test(offer.targetDepth))return Resolution.INVALIDATED;
        return Resolution.NONE;
    }
    boolean decision(CoopParty party,int seat,CoopActorInputs.Intent i,IntPredicate destination){
        return offer!=null&&offer.castActionId>0&&invalid(party,destination)==Resolution.NONE&&i!=null&&i.kind.wondrousReturnDecision()
                &&i.epoch==party.inputs().epoch()&&i.cell==offer.token&&i.quantity==0&&seat>=0&&seat<2
                &&(i.kind==CoopActorInputs.Kind.WONDROUS_RETURN_DECLINE||seat==1-offer.ownerSlot);
    }
    void settle(CoopParty party,Offer expected,Resolution result,int seat,long sequence){
        if(offer==null||offer!=expected||result==Resolution.NONE)throw new IllegalStateException("No exact curse return offer");
        // A lethal callback before the actual cast commits has no paid
        // return proposal and cannot manufacture an accepted receipt.
        if(offer.castActionId<=0){
            if(result!=Resolution.INVALIDATED)throw new IllegalStateException("Unpaid curse return result");
            receipt=null;offer=null;sync(party);return;
        }
        receipt=new Receipt(offer,result,seat,sequence);offer=null;sync(party);
    }
    Bundle checkpoint(){
        Bundle b=new Bundle();b.put("next",nextToken);
        if(offer!=null)b.put("offer",offer.store());if(receipt!=null)b.put("receipt",receipt.store());
        return b;
    }
    void restore(CoopParty party,Bundle b,long savedGeneration,IntPredicate retained,IntPredicate eligible){
        require(b,"next");
        nextToken=b.getInt("next");
        if(nextToken<=0||nextToken>=Integer.MAX_VALUE||b.contains("offer")&&b.contains("receipt"))
            throw new IllegalArgumentException("Invalid saved curse return tokens");
        if(b.contains("receipt")){
            receipt=Receipt.load(b.getBundle("receipt"));
            Offer old=receipt.offer;
            if(old.token>=nextToken||party.heroes()[old.ownerSlot].id()!=old.ownerId||old.sourceGeneration>savedGeneration
                    ||receipt.resolution==Resolution.RETURNED&&old.sourceGeneration>=savedGeneration
                    ||retained==null||!retained.test(old.sourceDepth)||!retained.test(old.targetDepth)
                    ||receipt.decisionSlot>=0&&receipt.decisionSequence>party.inputs().lastSequence(receipt.decisionSlot))
                throw new IllegalArgumentException("Invalid stale curse return receipt");
        }
        if(b.contains("offer")){
            Offer saved=Offer.load(b.getBundle("offer"));
            if(saved.token>=nextToken||saved.sourceGeneration!=savedGeneration||saved.sourceDepth!=Dungeon.depth
                    ||saved.sourceBranch!=Dungeon.branch||party.heroes()[saved.ownerSlot].id()!=saved.ownerId
                    ||saved.createdAt>Actor.absoluteTime()||retained==null||!retained.test(saved.targetDepth))
                throw new IllegalArgumentException("Invalid restored curse return origin");
            // Rebind only the exact preserved native choice to the new room
            // generation and retire its old token; never draw RNG on restore.
            offer=new Offer(token(),saved.ownerSlot,saved.ownerId,saved.sourceDepth,saved.sourceBranch,
                    party.floorGeneration(),saved.targetDepth,saved.createdAt,saved.expiresAt);
            offer.castActionId=saved.castActionId;
            Resolution invalid=invalid(party,eligible);
            if(invalid!=Resolution.NONE)settle(party,offer,invalid,-1,-1);
        }
        sync(party);
    }
    private static void require(Bundle b,String...keys){
        if(b==null||b.isNull())throw new IllegalArgumentException("Missing curse return state");
        for(String k:keys)if(!b.contains(k))throw new IllegalArgumentException("Missing curse return field "+k);
    }
}
