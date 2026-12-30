package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/** Real native protocol client. Render code may read projections, but never
 * execute native action effects locally. Call poll/submit on the render thread. */
public final class CoopNativeClient implements AutoCloseable {
    private final CoopWireClient wire;
    private final int slot;
    private final JsonReader reader=new JsonReader();
    private long sentSequence=-1;
    private boolean welcome,resyncPending,closed;
    private JsonValue latest;
    public CoopNativeClient(String host,int port,String pin,int slot,String token){
        if(slot<0||slot>1||token==null||!token.matches("[0-9a-f]{64}"))throw new IllegalArgumentException("Invalid room credential");
        this.slot=slot;
        wire=new CoopWireClient(host,port,pin,CoopNativeProtocol.MAX_FRAME);
        if(!wire.send(CoopNativeProtocol.encode(CoopNativeProtocol.object("type","hello",
                "protocol",CoopNativeProtocol.VERSION,"slot",slot,"token",token)))){
            wire.close();throw new IllegalStateException("Could not enqueue hello");
        }
    }
    public int slot(){return slot;}
    public long rttMillis(){return wire.rttMillis();}
    /** Read-only by convention; the client never modifies accepted JSON projections. */
    public JsonValue latest(){return latest;}
    public boolean ready(){return !closed&&welcome&&latest!=null&&!resyncPending;}
    public long submit(CoopActorInputs.Kind kind,int cell,int quantity){
        if(!ready()||kind==null||(kind!=CoopActorInputs.Kind.FRIENDLY_FIRE_OFF&&(latest.getBoolean("paused")||latest.getBoolean("spectator")))||latest.getBoolean("partyFailed")||latest.getBoolean("partyWon",false)
                ||sentSequence>=Long.MAX_VALUE-1)return -1;
        long next=sentSequence+1;
        String request=CoopNativeProtocol.encode(CoopNativeProtocol.object("type","input",
                "stream",latest.getString("stream"),"epoch",latest.getLong("inputEpoch"),"sequence",next,
                "kind",kind.name(),"cell",cell,"quantity",quantity));
        if(!wire.send(request))return -1;
        sentSequence=next;
        return next;
    }
    public boolean requestResync(){
        if(closed||!welcome||resyncPending)return false;
        resyncPending=wire.send("{\"type\":\"resync\"}");
        return resyncPending;
    }
    /** Returns accepted packets, including acks and status. Discards duplicate
     * or gapped incremental frames without playing their events. */
    public JsonValue poll(){
        String raw;
        while((raw=wire.poll())!=null){
            try{
                JsonValue p=reader.parse(raw);
                String type=p.getString("type","");
                if("transport_error".equals(type)){closed=true;return p;}
                if("welcome".equals(type)){
                    if(welcome||p.getInt("protocol")!=CoopNativeProtocol.VERSION||p.getInt("slot")!=slot)throw new IllegalStateException("Bad welcome");
                    welcome=true;return p;
                }
                if(!welcome)throw new IllegalStateException("Before hello");
                if("snapshot".equals(type)||"frame".equals(type)){
                    validateFrame(p,slot);
                    boolean full="snapshot".equals(type);
                    if(latest!=null){
                        if(p.getBoolean("privateVision")!=latest.getBoolean("privateVision"))
                            throw new IllegalArgumentException("room vision policy changed");
                        long generation=p.getLong("floorGeneration"),prevGeneration=latest.getLong("floorGeneration");
                        boolean same=p.getString("stream").equals(latest.getString("stream"));
                        long revision=p.getLong("revision"),prev=latest.getLong("revision");
                        if(generation<prevGeneration||same&&revision<prev)continue;
                        if(full){
                            if(same&&generation!=prevGeneration||!same&&generation<=prevGeneration
                                    ||same&&p.getLong("inputEpoch")<latest.getLong("inputEpoch"))continue;
                        }else{
                            if(same&&revision<=prev)continue;
                            if(!same||generation!=prevGeneration||revision!=prev+1||resyncPending){
                                requestResync();continue;
                            }
                        }
                    }else if(!full){requestResync();continue;}
                    latest=p;
                    sentSequence=Math.max(sentSequence,p.getLong("lastSequence"));
                    if(full)resyncPending=false;
                    return p;
                }
                if("input_ack".equals(type)||"action_rejected".equals(type)||"status".equals(type))return p;
                throw new IllegalStateException("Unknown packet");
            }catch(RuntimeException e){
                close();return CoopNativeProtocol.object("type","transport_error","code","BAD_NATIVE_FRAME");
            }
        }
        return null;
    }
    /** The actual receiver validation, also reused by native authority wire regressions. */
    public static void validateFrame(JsonValue p,int slot){
        if(p.getInt("protocol")!=CoopNativeProtocol.VERSION||p.getInt("slot")!=slot
                ||p.getLong("revision")<0||p.getLong("inputEpoch")<0||p.getLong("floorGeneration")<0
                ||p.getLong("lastSequence")<-1||p.getString("stream").length()>64)
            throw new IllegalArgumentException("frame header");
        JsonValue energy=p.get("energy"),alchemy=p.get("alchemyAvailable");
        JsonValue foresight=p.get("selfSecretHint");
        if(foresight==null||!foresight.isBoolean()||foresight.asBoolean()&&p.getBoolean("spectator"))
            throw new IllegalArgumentException("private floor foresight projection");
        if(energy==null||!energy.isLong()||energy.asLong()<0||energy.asLong()>Integer.MAX_VALUE||alchemy==null||!alchemy.isBoolean()||alchemy.asBoolean()&&p.getBoolean("spectator"))throw new IllegalArgumentException("alchemy projection");
        JsonValue reasonAlchemy=p.get("alchemyReasonAllowed");
        if(reasonAlchemy==null||!reasonAlchemy.isBoolean()||reasonAlchemy.asBoolean()&&(!alchemy.asBoolean()||energy.asLong()==Integer.MAX_VALUE))
            throw new IllegalArgumentException("personal reason alchemy permission");
        JsonValue kitEnergy=p.get("alchemyToolkitEnergy");
        if(kitEnergy==null||!kitEnergy.isLong()||kitEnergy.asLong()<-1||kitEnergy.asLong()>Integer.MAX_VALUE
                ||kitEnergy.asLong()>=0&&!alchemy.asBoolean())throw new IllegalArgumentException("personal alchemy wallet");
        JsonValue eligibility=p.get("rescueEligibility");
        if(eligibility==null||!eligibility.isString())throw new IllegalArgumentException("rescue eligibility");
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.RescueEligibility.valueOf(eligibility.asString());
        JsonValue recall=p.get("recallEligibility"),merchant=p.get("recallMerchantId");
        if(recall==null||!recall.isString()||merchant==null||!merchant.isLong()
                ||merchant.asLong()< -1||merchant.asLong()==0||merchant.asLong()>Integer.MAX_VALUE)
            throw new IllegalArgumentException("recall eligibility");
        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.RecallEligibility state=
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.RecallEligibility.valueOf(recall.asString());
        if("READY".equals(state.name())!=(merchant.asLong()>0)
                ||p.getBoolean("spectator")&&!"NOT_ACTIVE".equals(state.name()))
            throw new IllegalArgumentException("invalid recall offer");
        JsonValue offer=p.get("ankhOfferToken"),confirmed=p.get("ankhConfirmed"),expired=p.get("ankhExpired"),keep=p.get("ankhKeepHandles");
        if(offer==null||!offer.isLong()||offer.asLong()<0||offer.asLong()>Integer.MAX_VALUE
                ||confirmed==null||!confirmed.isBoolean()||expired==null||!expired.isBoolean()||keep==null||!keep.isArray()
                ||offer.asLong()==0&&(confirmed.asBoolean()||expired.asBoolean()||keep.size!=0))
            throw new IllegalArgumentException("Invalid personal Ankh offer");
        if(offer.asLong()>0){
            boolean downed=false;
            for(JsonValue member:p.get("entities"))if(member.getInt("slot")==slot&&"DOWNED".equals(member.getString("life")))downed=true;
            if(!downed||p.getBoolean("spectator")||p.getBoolean("partyFailed"))throw new IllegalArgumentException("Unowned Ankh offer");
            java.util.HashSet<Integer> available=new java.util.HashSet<>(),seen=new java.util.HashSet<>();
            for(JsonValue item:p.get("inventory"))available.add(item.getInt("handle"));
            for(JsonValue handle:keep)if(!handle.isLong()||handle.asLong()<=0||handle.asLong()>Integer.MAX_VALUE
                    ||!available.contains(handle.asInt())||!seen.add(handle.asInt()))
                throw new IllegalArgumentException("Invalid private Ankh keeper");
        }
        JsonValue token=p.get("pendingScrollToken"),pendingType=p.get("pendingScrollType"),pendingName=p.get("pendingScrollName");
        if(token==null||!token.isLong()||token.asLong()<0||token.asLong()>Integer.MAX_VALUE||pendingType==null||pendingName==null
                ||(token.asLong()==0?(!pendingType.isNull()||!pendingName.isNull()):
                  (!pendingType.isString()||!pendingType.asString().matches("ScrollOf(Upgrade|Identify|RemoveCurse|Transmutation|Metamorphosis)|StoneOfEnchantment|RuneString")
                    ||!pendingName.isString()||pendingName.asString().isEmpty()||pendingName.asString().length()>128)))
            throw new IllegalArgumentException("pending read projection");
        boolean stoneChoice=token.asLong()>0&&("StoneOfEnchantment".equals(pendingType.asString())||"RuneString".equals(pendingType.asString()));
        JsonValue stoneRank=p.get("stoneChoiceRank"),stoneTarget=p.get("stoneChoiceTarget"),stoneWeapon=p.get("stoneChoiceWeapon"),stoneRoyal=p.get("stoneChoiceRoyal"),stoneChoices=p.get("stoneChoices");
        if(stoneRank==null||!stoneRank.isLong()||stoneRank.asLong()<0||stoneRank.asLong()>3
                ||stoneTarget==null||!stoneTarget.isLong()||stoneTarget.asLong()<-1||stoneTarget.asLong()==0||stoneTarget.asLong()>Integer.MAX_VALUE
                ||stoneWeapon==null||!stoneWeapon.isBoolean()||stoneRoyal==null||!stoneRoyal.isBoolean()||stoneChoices==null||!stoneChoices.isArray()
                ||(!stoneChoice&&(stoneRank.asLong()!=0||stoneTarget.asLong()!=-1||stoneWeapon.asBoolean()||stoneRoyal.asBoolean()||stoneChoices.size!=0))
                ||stoneChoice&&(stoneRank.asLong()==0||stoneChoices.size!=3))
            throw new IllegalArgumentException("native stone candidate projection");
        if(stoneChoice){
            java.util.HashSet<String> seenStone=new java.util.HashSet<>();
            for(JsonValue choice:stoneChoices)if(!choice.isString()||!seenStone.add(choice.asString())
                    ||com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.coopEffect(stoneWeapon.asBoolean(),choice.asString())==null)
                throw new IllegalArgumentException("native stone candidate type");
            boolean found=stoneTarget.asLong()==-1;
            for(JsonValue gear:p.get("inventory"))if(gear.getInt("handle")==stoneTarget.asInt()&&gear.getBoolean(stoneRoyal.asBoolean()?"royalRuneTarget":"stoneEnchantTarget",false))found=true;
            if(!found)throw new IllegalArgumentException("native stone target ownership");
        }
        JsonValue report=p.get("divinationSerial"),names=p.get("divinationNames"),images=p.get("divinationImages");
        if(report==null||!report.isLong()||report.asLong()<0||report.asLong()>=Integer.MAX_VALUE
                ||names==null||!names.isArray()||images==null||!images.isArray()
                ||names.size!=images.size||names.size>6||report.asLong()==0&&names.size!=0)
            throw new IllegalArgumentException("divination receipt");
        for(int i=0;i<names.size;i++){
            JsonValue name=names.get(i),image=images.get(i);
            if(!name.isString()||name.asString().isEmpty()||name.asString().length()>128
                    ||!image.isLong()||image.asLong()<0||image.asLong()>=4096)
                throw new IllegalArgumentException("divination entry");
        }
        int w=p.getInt("width"),h=p.getInt("height");
        if(w<=0||h<=0||(long)w*h>65536||p.get("terrain").size!=w*h)throw new IllegalArgumentException("map shape");
        for(String field:new String[]{"personalFov","teamFov","renderFov"}){
            String mask=p.getString(field);
            if(mask.length()!=w*h||!mask.matches("[01]*"))throw new IllegalArgumentException("map mask");
        }
        JsonValue visionPolicy=p.get("privateVision");
        if(visionPolicy==null||!visionPolicy.isBoolean())throw new IllegalArgumentException("immutable vision policy");
        boolean privateVision=visionPolicy.asBoolean();
        String teamMask=p.getString("teamFov"),personalMask=p.getString("personalFov");
        if(!teamMask.equals(p.getString("renderFov")))throw new IllegalArgumentException("normal shared render mask");
        for(int cell=0;cell<personalMask.length();cell++)if(personalMask.charAt(cell)=='1'&&teamMask.charAt(cell)!='1')
            throw new IllegalArgumentException("personal view outside shared native vision");
        if(privateVision&&!p.getBoolean("spectator")&&!personalMask.equals(teamMask))
            throw new IllegalArgumentException("private recipient mask");
        JsonValue clues=p.get("disarmClues");
        if(clues==null||!clues.isArray()||clues.size>w*h)throw new IllegalArgumentException("private disarm clues");
        long priorClue=-1;
        for(JsonValue clue:clues){
            if(!clue.isLong()||clue.asLong()<=priorClue||clue.asLong()<0||clue.asLong()>=w*h)
                throw new IllegalArgumentException("private disarm clue index");
            int at=clue.asInt();
            if(p.get("terrain").getInt(at)<0||teamMask.charAt(at)!='0')
                throw new IllegalArgumentException("private disarm clue disclosure");
            priorClue=at;
        }
        int holder=p.getInt("amuletHolder"),victoryDepth=p.getInt("victoryDepth");
        float victoryTime=p.getFloat("victoryTime");
        JsonValue ff=p.get("friendlyFire"),fv0=p.get("firstFriendlyVote"),fv1=p.get("secondFriendlyVote");
        if(ff==null||fv0==null||fv1==null||!ff.isBoolean()||!fv0.isBoolean()||!fv1.isBoolean()
                ||ff.asBoolean()&&(fv0.asBoolean()||fv1.asBoolean())||fv0.asBoolean()&&fv1.asBoolean())
            throw new IllegalArgumentException("friendly fire room option");
        boolean won=p.getBoolean("partyWon"),failed=p.getBoolean("partyFailed");
        if(holder< -1||holder>1||!Float.isFinite(victoryTime)
                ||won&&(failed||holder<0||victoryDepth!=p.getInt("depth")||victoryTime<0||p.getInt("dueSlot")!=-1)
                ||!won&&(victoryDepth!=-1||victoryTime!=-1)
                ||!p.get("firstFinishVote").isBoolean()||!p.get("secondFinishVote").isBoolean())
            throw new IllegalArgumentException("endgame receipt");
        boolean ascending=p.getBoolean("ascending");
        int ascentDepth=p.getInt("ascentDepth");float pressure=p.getFloat("ascentPressure");
        if(!Float.isFinite(pressure)||pressure<0||pressure>48
                ||ascending&&(holder<0||ascentDepth<1||ascentDepth>25||ascentDepth>p.getInt("depth")||won&&victoryDepth!=1)
                ||!ascending&&(ascentDepth!=0||pressure!=0)
                ||!p.get("firstAscentVote").isBoolean()||!p.get("secondAscentVote").isBoolean())
            throw new IllegalArgumentException("ascent receipt");
        JsonValue returnBoss=p.get("returnBossId"),returnFirst=p.get("firstReturnBossVote"),returnSecond=p.get("secondReturnBossVote");
        if(returnBoss==null||!returnBoss.isLong()||returnBoss.asLong()< -1||returnBoss.asLong()==0||returnBoss.asLong()>Integer.MAX_VALUE
                ||returnFirst==null||!returnFirst.isBoolean()||returnSecond==null||!returnSecond.isBoolean()
                ||returnBoss.asLong()<0&&(returnFirst.asBoolean()||returnSecond.asBoolean())
                ||returnBoss.asLong()>0&&(!ascending||p.getInt("depth")!=20||p.getInt("branch")!=0||holder<0||won||failed
                    ||p.getBoolean("paused")||p.getBoolean("spectator")||!"EXPLORATION".equals(p.getString("mode"))))
            throw new IllegalArgumentException("return boss receipt");
        if(returnBoss.asLong()>0){
            boolean found=false;
            JsonValue actors=p.get("entities");String fov=p.getString("personalFov","");
            if(actors==null||!actors.isArray()||fov.length()!=w*h)throw new IllegalArgumentException("return boss visible capability");
            for(JsonValue e:actors)if(e.getInt("id")==returnBoss.asInt()&&"ShopBoss".equals(e.getString("type"))
                    &&e.getInt("cell")>=0&&e.getInt("cell")<fov.length()&&fov.charAt(e.getInt("cell"))=='1'){found=true;break;}
            if(!found)throw new IllegalArgumentException("return boss visible capability");
        }
        JsonValue boss=p.get("boss");
        if(boss!=null&&!boss.isNull()){
            if(!boss.isObject()||(boss.size!=6&&boss.size!=8&&boss.size!=9&&boss.size!=10&&boss.size!=11)||boss.getString("name").isEmpty()||boss.getString("name").length()>256
                    ||boss.getInt("maxHp")<=0||boss.getInt("hp")<0||boss.getInt("hp")>boss.getInt("maxHp")
                    ||boss.getInt("executionCharge")< -1||boss.getInt("executionCharge")>10
                    ||!Float.isFinite(boss.getFloat("momentum"))||boss.getFloat("momentum")< -1
                    ||!Float.isFinite(boss.getFloat("momentumRecovery"))||boss.getFloat("momentumRecovery")< -1)
                throw new IllegalArgumentException("boss HUD");
            if(boss.size==11&&(boss.getInt("kingPhase")<1||boss.getInt("kingPhase")>3
                    ||boss.getInt("kingShield")<0||boss.getInt("kingShieldMax")!=boss.getInt("maxHp")
                    ||boss.getInt("kingSummons")<0||boss.getInt("kingDeferred")<0))
                throw new IllegalArgumentException("Dwarf King HUD");
            if(boss.size==8&&(boss.getInt("yogPhase")<0||boss.getInt("yogPhase")>5
                    ||!boss.get("yogShielded").isBoolean()))throw new IllegalArgumentException("Yog boss HUD");
            if(boss.size==9&&(boss.getInt("pylonsTotal")<2||boss.getInt("pylonsTotal")>4
                    ||boss.getInt("pylonsActivated")<0||boss.getInt("pylonsActivated")>boss.getInt("pylonsTotal")
                    ||!boss.get("supercharged").isBoolean()))throw new IllegalArgumentException("boss charge HUD");
            if(boss.size==10&&(!boss.getString("huntressPhase").matches("SNIPER|WARDEN")
                    ||!boss.getString("galeState").matches("HUNTING|READY|AIMED|RECOVERING")
                    ||!boss.getString("plantHuntState").matches("GRACE|SELECTED|BOON_ACTIVE|LOST_TRACK|NO_PLANTS")
                    ||!boss.getString("activeBoon").matches("NONE|BLINDWEED|EARTHROOT|FADELEAF|FIREBLOOM|ICECAP|MAGEROYAL|SORROWMOSS|STARFLOWER|STORMVINE|SUNGRASS|SWIFTTHISTLE")))
                throw new IllegalArgumentException("huntress boss HUD");
        }
        JsonValue hazards=p.get("hazards");
        if(hazards==null||!hazards.isArray()||(hazards.size&1)!=0||hazards.size>w*h*2)
            throw new IllegalArgumentException("hazards");
        String render=p.getString("renderFov");
        int previous=-1;
        for(int i=0;i<hazards.size;i+=2){
            int cell=hazards.getInt(i),mask=hazards.getInt(i+1);
            if(cell<=previous||cell<0||cell>=w*h||mask<=0||(mask&~CoopNativeProtocol.HAZARD_MASK)!=0||render.charAt(cell)!='1')
                throw new IllegalArgumentException("invalid visible hazard");
            previous=cell;
        }
        JsonValue arenas=p.get("challengeArenas");
        if(arenas==null||!arenas.isArray()||(arenas.size&1)!=0||arenas.size>w*h*2)
            throw new IllegalArgumentException("challenge arenas");
        previous=-1;
        for(int i=0;i<arenas.size;i+=2){
            if(!arenas.get(i).isLong()||!arenas.get(i+1).isLong())
                throw new IllegalArgumentException("challenge arena pair type");
            long cell=arenas.get(i).asLong(),mask=arenas.get(i+1).asLong();
            if(cell<=previous||cell<0||cell>=w*h||mask<1||mask>3||render.charAt((int)cell)!='1')
                throw new IllegalArgumentException("invalid visible challenge arena");
            previous=(int)cell;
        }
        JsonValue traps=p.get("traps");
        if(traps==null||!traps.isArray()||(traps.size&1)!=0||traps.size>w*h*2)
            throw new IllegalArgumentException("traps");
        previous=-1;
        for(int i=0;i<traps.size;i+=2){
            int cell=traps.getInt(i),index=traps.getInt(i+1);
            if(cell<=previous||cell<0||cell>=w*h||index<0||index>=112||index%16>8||render.charAt(cell)!='1')
                throw new IllegalArgumentException("invalid visible trap");
            previous=cell;
        }
        if(!p.get("entities").isArray()||!p.get("inventory").isArray()||!p.get("heaps").isArray()
                ||!p.get("shopOffers").isArray()||!p.get("shopSales").isArray()||!p.get("event").isObject())
            throw new IllegalArgumentException("frame collections");
        if(privateVision){
            JsonValue event=p.get("event");
            int actor=event.getInt("actorId"),from=event.getInt("from"),to=event.getInt("to"),
                    target=event.getInt("targetId"),targetCell=event.getInt("targetCell");
            if(actor==0&&(from!=-1||to!=-1||target!=-1||targetCell!=-1))
                throw new IllegalArgumentException("hidden event geometry");
            if(from< -1||from>=w*h||to< -1||to>=w*h||targetCell< -1||targetCell>=w*h
                    ||targetCell>=0&&teamMask.charAt(targetCell)!='1')
                throw new IllegalArgumentException("private event geometry");
            for(JsonValue point:event.get("castTrace")){
                int cell=point.asInt();
                if(cell<0||cell>=w*h||teamMask.charAt(cell)!='1')throw new IllegalArgumentException("private trace");
            }
            if(target>0){
                boolean found=false;
                for(JsonValue e:p.get("entities"))if(e.getInt("id")==target&&e.getInt("cell")>=0)found=true;
                if(!found)throw new IllegalArgumentException("hidden event target");
            }
        }
        JsonValue theftOutcome=p.get("event").get("shopTheftResult");
        if(theftOutcome==null||!theftOutcome.isLong()||theftOutcome.asLong()<0||theftOutcome.asLong()>2
                ||theftOutcome.asLong()>0&&(!"STEAL_OFFER".equals(p.get("event").getString("kind",""))
                    ||!"HERO".equals(p.get("event").getString("type"))||!"frame".equals(p.getString("type"))))
            throw new IllegalArgumentException("invalid shop theft receipt");
        java.util.HashSet<Integer> theftIds=new java.util.HashSet<>();
        for(JsonValue o:p.get("shopOffers")){
            String category=o.getString("category","");
            if(!java.util.Arrays.asList("SHARED_ORIGINAL","SHARED_ESSENTIAL","PERSONAL_BAG","SHARED_BUYBACK","PERSONAL_TINCTURE").contains(category)
                    ||"PERSONAL_TINCTURE".equals(category)&&(!"Tincture".equals(o.getString("knownType",""))||o.getInt("quantity")!=1))
                throw new IllegalArgumentException("invalid private shop category");
            JsonValue q=o.get("stealQuote"),cost=o.get("stealChargeCost"),chance=o.get("stealChancePermille");
            if(q==null||!q.isLong()||cost==null||!cost.isLong()||chance==null||!chance.isLong()
                    ||q.asLong()<0||q.asLong()>Integer.MAX_VALUE||cost.asLong()<0||cost.asLong()>10
                    ||chance.asLong()<0||chance.asLong()>1000
                    ||q.asLong()==0&&(cost.asLong()!=0||chance.asLong()!=0)
                    ||q.asLong()>0&&(cost.asLong()==0||!theftIds.add(q.asInt())||"SHARED_BUYBACK".equals(o.getString("category"))))
                throw new IllegalArgumentException("invalid private shop theft quote");
        }
        if(merchant.asInt()>0){
            JsonValue own=null,shop=null,mate=null;
            for(JsonValue e:p.get("entities")){
                if(e.getInt("slot",-1)==slot)own=e;
                if(e.getInt("slot",-1)==1-slot)mate=e;
                if(e.getInt("id")==merchant.asInt())shop=e;
            }
            if(own==null||mate==null||shop==null||!"ACTIVE".equals(own.getString("life"))
                    ||!"LOST".equals(mate.getString("life"))||!shop.getString("type","").contains("Shopkeeper")
                    ||p.getInt("depth")<6||p.getInt("ashCredits")<=0||p.getInt("gold")<p.getInt("recallPrice"))
                throw new IllegalArgumentException("invalid projected recall merchant");
            int a=own.getInt("cell"),b=shop.getInt("cell");
            if(b<0||b>=w*h||p.getString("personalFov").charAt(b)!='1'||a==b
                    ||Math.max(Math.abs(a%w-b%w),Math.abs(a/w-b/w))!=1)
                throw new IllegalArgumentException("undisclosed or distant recall merchant");
        }
        java.util.HashSet<Integer> heapCells=new java.util.HashSet<>(),groundHandles=new java.util.HashSet<>();
        String teamVisibility=p.getString("teamFov");
        for(JsonValue heap:p.get("heaps")){
            JsonValue cell=heap.get("cell"),type=heap.get("type");
            if(cell==null||!cell.isLong()||cell.asLong()<0||cell.asLong()>=w*h||!heapCells.add(cell.asInt())
                    ||teamVisibility.charAt(cell.asInt())!='1'||type==null||!type.isString())
                throw new IllegalArgumentException("heap projection");
            java.util.HashSet<Integer> localHandles=new java.util.HashSet<>();
            for(String prefix:new String[]{"ash","gold","key","energy","item"}){
                JsonValue quantity=heap.get(prefix+"Quantity"),handle=heap.get(prefix+"Handle");
                if(quantity==null||!quantity.isLong()||quantity.asLong()<0||quantity.asLong()>Integer.MAX_VALUE
                        ||handle==null||!handle.isLong()||handle.asLong()>Integer.MAX_VALUE
                        ||(quantity.asLong()==0?handle.asLong()!=-1:handle.asLong()<=0)
                        ||quantity.asLong()>0&&!"HEAP".equals(type.asString()))
                    throw new IllegalArgumentException("ground resource handle");
                if(handle.asLong()>0){
                    // The ordinary top may be the same shared object; no two
                    // different cells or shared categories may reuse a handle.
                    if(!localHandles.add(handle.asInt())&&!"item".equals(prefix))
                        throw new IllegalArgumentException("shared resource handle alias");
                }
            }
            // Visible closed-container identity is opaque and shares the
            // allocator with items; it never identifies concealed contents.
            boolean closed;
            try{
                com.shatteredpixel.shatteredpixeldungeon.items.Heap.Type heapType=com.shatteredpixel.shatteredpixeldungeon.items.Heap.Type.valueOf(type.asString());
                closed=heapType!=com.shatteredpixel.shatteredpixeldungeon.items.Heap.Type.HEAP&&heapType!=com.shatteredpixel.shatteredpixeldungeon.items.Heap.Type.FOR_SALE;
            }catch(IllegalArgumentException bad){throw new IllegalArgumentException("heap type",bad);}
            JsonValue container=heap.get("containerHandle");
            if(container==null||!container.isLong()||container.asLong()>Integer.MAX_VALUE
                    ||(closed?container.asLong()<=0:container.asLong()!=-1)
                    ||closed&&!localHandles.add(container.asInt()))
                throw new IllegalArgumentException("closed container handle");
            for(int handle:localHandles)if(!groundHandles.add(handle))throw new IllegalArgumentException("duplicate ground handle");
            JsonValue bombLit=heap.get("bombLit");
            if(bombLit==null||!bombLit.isBoolean()||bombLit.asBoolean()
                    &&(!"HEAP".equals(type.asString())||heap.getInt("itemQuantity")!=1
                    ||heap.getInt("image")!=com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.BOMB))
                throw new IllegalArgumentException("invalid visible lit bomb");
            JsonValue pickup=heap.get("pickupSlotMask");
            if(pickup==null||!pickup.isLong()||pickup.asLong()<0||pickup.asLong()>3
                    ||pickup.asLong()>0&&heap.getInt("itemHandle")<=0)throw new IllegalArgumentException("heap pickup permission");
        }
        JsonValue unlocked=p.get("masteryUnlocked"),subclass=p.get("subclass"),choices=p.get("subclassChoices"),
                available=p.get("availableSubclasses"),rage=p.get("rage"),berserk=p.get("berserkAllowed");
        if(unlocked==null||!unlocked.isBoolean()||subclass==null||!subclass.isString()
                ||choices==null||!choices.isArray()||choices.size>2||available==null||!available.isArray()||available.size>choices.size
                ||rage==null||!rage.isNumber()||!Float.isFinite(rage.asFloat())||rage.asFloat()<0||rage.asFloat()>3f
                ||berserk==null||!berserk.isBoolean())throw new IllegalArgumentException("mastery projection");
        com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass[] nativeSubclasses=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.values();
        com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass chosen=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.valueOf(subclass.asString());
        java.util.HashSet<Integer> classIds=new java.util.HashSet<>(),availableIds=new java.util.HashSet<>();
        for(JsonValue row:choices)if(!row.isLong()||row.asLong()<=1||row.asLong()>nativeSubclasses.length||!classIds.add(row.asInt()))
            throw new IllegalArgumentException("subclass choice");
        for(JsonValue row:available)if(!row.isLong()||row.asLong()<=1||row.asLong()>nativeSubclasses.length||!classIds.contains(row.asInt())
                ||!availableIds.add(row.asInt())||!unlocked.asBoolean()||chosen!=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.NONE
                ||!com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.portedSubclass(nativeSubclasses[row.asInt()-1]))
            throw new IllegalArgumentException("subclass permission");
        if(berserk.asBoolean()&&(!"BERSERKER".equals(chosen.name())||rage.asFloat()<1f)
                ||!"BERSERKER".equals(chosen.name())&&rage.asFloat()!=0f)
            throw new IllegalArgumentException("rage authorization");
        JsonValue stacks=p.get("momentumStacks"),running=p.get("freerunTurns"),recovery=p.get("freerunCooldown"),freerun=p.get("freerunAllowed");
        if(stacks==null||!stacks.isLong()||stacks.asLong()<0||stacks.asLong()>10
                ||running==null||!running.isLong()||running.asLong()<0||running.asLong()>20
                ||recovery==null||!recovery.isLong()||recovery.asLong()<0||recovery.asLong()>50
                ||freerun==null||!freerun.isBoolean()
                ||freerun.asBoolean()&&(stacks.asInt()<=0||running.asInt()>0||recovery.asInt()>0)
                ||!"FREERUNNER".equals(chosen.name())&&(stacks.asInt()!=0||running.asInt()!=0||recovery.asInt()!=0||freerun.asBoolean()))
            throw new IllegalArgumentException("personal momentum authorization");
        JsonValue stance=p.get("fightStance"),stanceDuration=p.get("fightStanceDuration"),stanceAllowed=p.get("fightStanceAllowed");
        if(stance==null||!stance.isLong()||stance.asLong() < -1||stance.asLong()>2
                ||stanceDuration==null||!stanceDuration.isNumber()||!Float.isFinite(stanceDuration.asFloat())||stanceDuration.asFloat()<0
                ||stanceAllowed==null||!stanceAllowed.isBoolean()||stance.asInt()==-1&&(stanceAllowed.asBoolean()||stanceDuration.asFloat()!=0)
                ||stance.asInt()>=0&&!"COMBATMASTER".equals(chosen.name()))
            throw new IllegalArgumentException("fight stance authorization");
        JsonValue ninja=p.get("ninjaEnergy"),transportMode=p.get("ninjaTransportMode"),transportCost=p.get("ninjaTransportCost"),transportAllowed=p.get("ninjaTransportAllowed");
        if(ninja==null||!ninja.isNumber()||!Float.isFinite(ninja.asFloat())||ninja.asFloat()<0||ninja.asFloat()>10
                ||transportMode==null||!transportMode.isLong()||transportMode.asInt() < -1||transportMode.asInt()>2
                ||transportCost==null||!transportCost.isLong()||transportCost.asInt()<0||transportCost.asInt()>2
                ||transportAllowed==null||!transportAllowed.isBoolean()
                ||transportMode.asInt()==-1&&(ninja.asFloat()!=0||transportCost.asInt()!=0||transportAllowed.asBoolean())
                ||transportMode.asInt()>=0&&(!"NINJA_MASTER".equals(chosen.name())||transportCost.asInt()<1)
                ||transportAllowed.asBoolean()&&ninja.asFloat()<transportCost.asInt())
            throw new IllegalArgumentException("ninja transport authorization");
        JsonValue taijutsuCost=p.get("ninjaTaijutsuCost"),taijutsuAllowed=p.get("ninjaTaijutsuAllowed");
        if(taijutsuCost==null||!taijutsuCost.isLong()||taijutsuCost.asLong()<0||taijutsuCost.asLong()>2
                ||taijutsuAllowed==null||!taijutsuAllowed.isBoolean()
                ||transportMode.asInt()==-1&&(taijutsuCost.asInt()!=0||taijutsuAllowed.asBoolean())
                ||transportMode.asInt()>=0&&taijutsuCost.asInt()<1
                ||taijutsuAllowed.asBoolean()&&ninja.asFloat()<taijutsuCost.asInt())
            throw new IllegalArgumentException("ninja taijutsu authorization");
        JsonValue throwingCost=p.get("ninjaThrowCost"),throwAllowed=p.get("ninjaThrowAllowed"),throwPending=p.get("ninjaThrowPending"),
                throwGas=p.get("ninjaThrowGasSafe"),captureGas=p.get("ninjaGasCaptureAllowed");
        if(throwingCost==null||!throwingCost.isLong()||throwingCost.asLong()<0||throwingCost.asLong()>2
                ||throwAllowed==null||!throwAllowed.isBoolean()||throwPending==null||!throwPending.isBoolean()
                ||throwGas==null||!throwGas.isBoolean()||captureGas==null||!captureGas.isBoolean()
                ||transportMode.asInt()==-1&&(throwingCost.asInt()!=0||throwAllowed.asBoolean()||throwPending.asBoolean()||throwGas.asBoolean()||captureGas.asBoolean())
                ||transportMode.asInt()>=0&&throwingCost.asInt()<1
                ||throwAllowed.asBoolean()&&(throwPending.asBoolean()||!throwGas.asBoolean()||ninja.asFloat()<throwingCost.asInt())
                ||transportAllowed.asBoolean()&&!captureGas.asBoolean())
            throw new IllegalArgumentException("ninja throwing art authorization");
        JsonValue crown=p.get("crownUnlocked"),ability=p.get("armorAbility"),charge=p.get("armorCharge"),
                cost=p.get("armorChargeUse"),armorAllowed=p.get("armorActionAllowed"),armorChoices=p.get("availableArmorChoices"),armorTarget=p.get("armorTargeting");
        if(crown==null||!crown.isBoolean()||ability==null||!ability.isLong()||ability.asLong()<0||ability.asLong()>3
                ||charge==null||!charge.isNumber()||!Float.isFinite(charge.asFloat())||charge.asFloat()<0||charge.asFloat()>100
                ||cost==null||!cost.isNumber()||!Float.isFinite(cost.asFloat())||cost.asFloat()<0||cost.asFloat()>100
                ||armorTarget==null||!armorTarget.isBoolean()||armorAllowed==null||!armorAllowed.isBoolean()||armorChoices==null||!armorChoices.isArray()||armorChoices.size>3
                ||!crown.asBoolean()&&(ability.asInt()!=0||armorChoices.size!=0)
                ||ability.asInt()==0&&(armorTarget.asBoolean()||charge.asFloat()!=0||cost.asFloat()!=0||armorAllowed.asBoolean())
                ||ability.asInt()!=0&&armorChoices.size!=0
                ||armorAllowed.asBoolean()&&charge.asFloat()<cost.asFloat())
            throw new IllegalArgumentException("armor ability projection");
        com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility[] armorNative=null;
        for(JsonValue e:p.get("entities"))if(e.getInt("slot",-1)==p.getInt("slot")){
            armorNative=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.valueOf(e.getString("type")).armorAbilities();break;
        }
        if(armorNative!=null){
            if(ability.asInt()>armorNative.length||ability.asInt()!=0&&!com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.portedArmorAbility(armorNative[ability.asInt()-1]))
                throw new IllegalArgumentException("armor ability owner");
            if(ability.asInt()>0){
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility nativeAbility=armorNative[ability.asInt()-1];
                boolean decoy=nativeAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy;
                boolean smoke=nativeAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb;
                boolean hawk=nativeAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpiritHawk;
                boolean shadow=nativeAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone;
                // A bound but retained off-floor clone has zero summon cost
                // and no command/activation permission until it returns.
                if(hawk?(armorTarget.asBoolean()&&cost.asFloat()!=0||cost.asFloat()==0&&!armorTarget.asBoolean()&&armorAllowed.asBoolean())
                        :shadow?(cost.asFloat()>0?armorTarget.asBoolean():!armorTarget.asBoolean()&&armorAllowed.asBoolean())
                        :decoy?(armorTarget.asBoolean()!=(cost.asFloat()==0))
                        :(cost.asFloat()<=0||armorTarget.asBoolean()!=(smoke||nativeAbility.useTargeting())))
                    throw new IllegalArgumentException("armor targeting permission");
            }
            java.util.HashSet<Integer> armorIds=new java.util.HashSet<>();
            for(JsonValue id:armorChoices)if(!id.isLong()||id.asLong()<1||id.asLong()>armorNative.length||!armorIds.add(id.asInt())
                    ||!com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.portedArmorAbility(armorNative[id.asInt()-1])
                    ||armorNative[id.asInt()-1] instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone)
                throw new IllegalArgumentException("armor choice permission");
        }else if(armorChoices.size!=0||armorAllowed.asBoolean()||ability.asInt()!=0&&cost.asFloat()==0)throw new IllegalArgumentException("armor owner absent");
        JsonValue points=p.get("talentPoints"),talents=p.get("talents");
        if(points==null||!points.isArray()||points.size!=4||talents==null||!talents.isArray()||talents.size>96)
            throw new IllegalArgumentException("talent projection");
        for(JsonValue point:points)if(!point.isLong()||point.asLong()<0||point.asLong()>64)
            throw new IllegalArgumentException("talent points");
        com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent[] nativeTalents=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.values();
        java.util.HashSet<Integer> talentIds=new java.util.HashSet<>();
        int runeExpertRank=0;
        boolean ownPrincess=false,ownDM400=false;
        for(JsonValue e:p.get("entities"))if(e.getInt("slot",-1)==slot){
            ownPrincess="PRINCESS".equals(e.getString("type",""));
            ownDM400="DM400".equals(e.getString("type",""));
        }
        boolean lightBox=false,quickTool=false,lightCloak=false;
        for(JsonValue row:talents){
            for(String key:new String[]{"id","tier","rank","max","metamorphTypeMask"})
                if(row.get(key)==null||!row.get(key).isLong()||row.getLong(key)<0||row.getLong(key)>Integer.MAX_VALUE)
                    throw new IllegalArgumentException("talent rank projection");
            for(String key:new String[]{"ported","upgradeAllowed"})
                if(row.get(key)==null||!row.get(key).isBoolean())throw new IllegalArgumentException("talent permission");
            int id=row.getInt("id"),tier=row.getInt("tier"),rank=row.getInt("rank"),max=row.getInt("max");
            if(id==com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.LIGHT_BOX.ordinal()+1&&rank>0)lightBox=true;
            if(id==com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.QUICK_TOOL.ordinal()+1&&rank>0)quickTool=true;
            if(id==com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.RUNE_EXPERT.ordinal()+1)runeExpertRank=rank;
            if(id==com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.LIGHT_CLOAK.ordinal()+1&&rank>0)lightCloak=true;
            if(id<=0||id>nativeTalents.length||!talentIds.add(id)||tier<1||tier>4||rank>max||row.getInt("metamorphTypeMask")>127
                    ||max!=nativeTalents[id-1].maxPoints()
                    ||row.getBoolean("ported")!=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.portedTalent(nativeTalents[id-1])
                    ||row.getBoolean("upgradeAllowed")&&(!row.getBoolean("ported")||rank>=max||points.getInt(tier-1)==0))
                throw new IllegalArgumentException("invalid talent projection");
        }
        for(String key:new String[]{"metamorphOld","metamorphTier","metamorphRank"})
            if(p.get(key)==null||!p.get(key).isLong()||p.getLong(key)<0||p.getLong(key)>Integer.MAX_VALUE)
                throw new IllegalArgumentException("invalid metamorph metadata");
        int old=p.getInt("metamorphOld",-1),mtier=p.getInt("metamorphTier",-1),mrank=p.getInt("metamorphRank",-1);
        JsonValue morphChoices=p.get("metamorphChoices");
        boolean morph=token.asLong()>0&&"ScrollOfMetamorphosis".equals(pendingType.asString());
        if(morphChoices==null||!morphChoices.isArray()||(!morph&&(old!=0||mtier!=0||mrank!=0||morphChoices.size!=0)))
            throw new IllegalArgumentException("metamorph projection");
        if(morph){
            boolean source=false;for(JsonValue row:talents)if(row.getInt("id")==old&&row.getInt("tier")==mtier&&row.getInt("rank")==mrank)source=true;
            if(!source||morphChoices.size<1||morphChoices.size>5)throw new IllegalArgumentException("metamorph source");
            java.util.HashSet<Integer> seenMorph=new java.util.HashSet<>();
            for(JsonValue row:morphChoices){
                if(!row.isLong()||row.asLong()<1||row.asLong()>nativeTalents.length||!seenMorph.add(row.asInt())||talentIds.contains(row.asInt())
                        ||!com.shatteredpixel.shatteredpixeldungeon.actors.CoopMetamorph.safe(nativeTalents[row.asInt()-1])||nativeTalents[row.asInt()-1].tier()!=mtier||nativeTalents[row.asInt()-1].maxPoints()<mrank)
                    throw new IllegalArgumentException("metamorph candidate");
            }
        }
        if(stoneChoice){
            if(stoneRoyal.asBoolean()&&!ownPrincess)throw new IllegalArgumentException("royal stone owner class");
            boolean rankMatches=false;
            int id=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.STR_RUNE.ordinal()+1;
            for(JsonValue row:talents)if(row.getInt("id")==id&&row.getInt("rank")==stoneRank.asInt())rankMatches=true;
            if(!rankMatches)throw new IllegalArgumentException("strong rune owner rank");
        }
        JsonValue nativeIcons=p.get("selfBuffIcons");
        if(nativeIcons==null||!nativeIcons.isArray()||nativeIcons.size>255)throw new IllegalArgumentException("owner buff icons");
        java.util.HashSet<Integer> iconIds=new java.util.HashSet<>();
        for(JsonValue icon:nativeIcons)if(!icon.isLong()||icon.asLong()<0||icon.asLong()>=256||icon.asInt()==127||!iconIds.add(icon.asInt()))
            throw new IllegalArgumentException("invalid owner buff icon");
        JsonValue details=p.get("selfBuffDetails"),truncated=p.get("selfBuffDetailsTruncated");
        if(details==null||!details.isArray()||details.size>com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.MAX_ROWS
                ||truncated==null||!truncated.isBoolean()||truncated.asBoolean()&&details.size!=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.MAX_ROWS)
            throw new IllegalArgumentException("owner buff details");
        java.util.HashSet<Integer> rowIcons=new java.util.HashSet<>();
        int lastIcon=-1;
        for(JsonValue row:details){
            JsonValue icon=row.get("icon"),name=row.get("name"),desc=row.get("description"),type=row.get("type"),mode=row.get("mode"),metric=row.get("metric");
            if(icon==null||!icon.isLong()||icon.asLong()<lastIcon||icon.asLong()>=256||!iconIds.contains(icon.asInt())
                    ||name==null||!name.isString()||name.asString().trim().isEmpty()||name.asString().length()>com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.MAX_NAME
                    ||desc==null||!desc.isString()||desc.asString().trim().isEmpty()||desc.asString().length()>com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.MAX_DESC
                    ||metric==null||!metric.isString()||metric.asString().length()>com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.MAX_METRIC
                    ||type==null||!type.isString()||!java.util.Arrays.asList("POSITIVE","NEGATIVE","NEUTRAL").contains(type.asString())
                    ||mode==null||!mode.isString()||!java.util.Arrays.asList("NATIVE","STATIC","UNAVAILABLE").contains(mode.asString()))
                throw new IllegalArgumentException("invalid owner buff row");
            for(String field:new String[]{"turns","fade","red","green","blue"}){
                JsonValue n=row.get(field);
                if(n==null||!n.isNumber()||!Float.isFinite(n.asFloat()))throw new IllegalArgumentException("nonfinite owner buff detail");
                float v=n.asFloat();
                if("turns".equals(field)?v!=-1&&(v<0||v>com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CoopBuffDetails.MAX_TURNS)
                        :v<0||v>("fade".equals(field)?1:3))
                    throw new IllegalArgumentException("owner buff detail range");
            }
            lastIcon=icon.asInt();rowIcons.add(lastIcon);
        }
        if(!truncated.asBoolean()&&!rowIcons.equals(iconIds))throw new IllegalArgumentException("missing owner buff detail");
        java.util.HashSet<Integer> visibleCloneOwners=new java.util.HashSet<>();
        for(JsonValue entity:p.get("entities")){
            if(privateVision){
                int member=entity.getInt("slot"),cell=entity.getInt("cell");
                if(member==slot){if(cell<0||cell>=teamMask.length())throw new IllegalArgumentException("private own actor cell");}
                else if(member==1-slot&&cell==-1){
                    if(entity.getInt("heroStrength")!=-1||entity.getInt("armorTier")!=-1||entity.getInt("hunger")!=-1
                            ||!entity.get("recoveryKind").isNull()||entity.getLong("rescueActionId")!=0
                            ||entity.get("buffs").size!=0||entity.getInt("soulMarkOwners")!=0||entity.getInt("runeMarkOwners")!=0
                            ||entity.getInt("fixMarkOwners")!=0)
                        throw new IllegalArgumentException("concealed partner details");
                }else if(cell<0||cell>=teamMask.length()||teamMask.charAt(cell)!='1')
                    throw new IllegalArgumentException("hidden native entity");
            }
            JsonValue shield=entity.get("shield");
            if(shield==null||!shield.isLong()||shield.asLong()<0||shield.asLong()>Integer.MAX_VALUE)throw new IllegalArgumentException("shield projection");
            JsonValue markMask=entity.get("soulMarkOwners");
            if(markMask==null||!markMask.isLong()||markMask.asLong()<0||markMask.asLong()>3)
                throw new IllegalArgumentException("soul mark owner mask");
            JsonValue buffs=entity.get("buffs");
            if(buffs==null||!buffs.isArray())throw new IllegalArgumentException("entity buffs");
            boolean marked=false;
            for(JsonValue buff:buffs)if("SoulMark".equals(buff.asString())){
                if(marked)throw new IllegalArgumentException("duplicate soul mark projection");
                marked=true;
            }
            if(markMask.asLong()!=0&&(!marked||entity.getInt("slot",-1)>=0))
                throw new IllegalArgumentException("invalid soul mark projection");
            JsonValue runeMask=entity.get("runeMarkOwners");
            if(runeMask==null||!runeMask.isLong()||runeMask.asLong()<0||runeMask.asLong()>3)
                throw new IllegalArgumentException("rune mark owner mask");
            boolean runeMarked=false;
            for(JsonValue buff:buffs)if("RuneMark".equals(buff.asString())){
                if(runeMarked)throw new IllegalArgumentException("duplicate rune mark projection");
                runeMarked=true;
            }
            if(runeMask.asLong()!=0&&!runeMarked)throw new IllegalArgumentException("invalid rune mark projection");
            JsonValue fixMask=entity.get("fixMarkOwners");
            if(fixMask==null||!fixMask.isLong()||fixMask.asLong()<0||fixMask.asLong()>3)throw new IllegalArgumentException("tatteki mark owner mask");
            boolean fix=false;for(JsonValue buff:buffs)if("Fix".equals(buff.asString()))fix=true;
            if(fixMask.asLong()!=0&&!fix)throw new IllegalArgumentException("invalid tatteki mark projection");
            // This is a public observed silhouette, not an item capability or a source seat.
            JsonValue appearance=entity.get("replicaAppearanceClass"),tier=entity.get("replicaAppearanceTier");
            if(appearance==null||!appearance.isNull()&&!appearance.isString()||tier==null||!tier.isLong())
                throw new IllegalArgumentException("replica appearance");
            String spriteType=entity.getString("spriteType",null),mobType=entity.getString("type");
            boolean replicaType="AlienatedPrismaticGuard".equals(mobType)||"TwistedMirror".equals(mobType)||"MyriadBlackShadow".equals(mobType);
            boolean replicaSprite="AlienatedPrismaticGuardSprite".equals(spriteType)||"TwistedMirrorSprite".equals(spriteType)||"MyriadBlackShadowSprite".equals(spriteType);
            if(replicaType!=replicaSprite||replicaType&&(!((mobType+"Sprite").equals(spriteType))||entity.getInt("slot")!=-1))
                throw new IllegalArgumentException("replica sprite projection");
            if(appearance.isNull()){
                if(tier.asLong()!=-1)throw new IllegalArgumentException("missing replica appearance");
            }else{
                if(!replicaType||tier.asLong()<0||tier.asLong()>6)
                    throw new IllegalArgumentException("invalid replica appearance");
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.valueOf(appearance.asString());
            }
            JsonValue fade=entity.get("summonFadeTicks");
            if(fade==null||!fade.isLong())throw new IllegalArgumentException("summon fade projection");
            long ticks=fade.asLong();
            boolean prism="PrismaticSprite".equals(entity.getString("spriteType",null));
            boolean afterimage="AfterImageSprite".equals(entity.getString("spriteType",null));
            boolean shadowClone="ShadowSprite".equals(entity.getString("spriteType",null));
            int cloneOwner=entity.getInt("summonOwnerSlot",-1);
            if(shadowClone!=("ShadowAlly".equals(entity.getString("type","")))
                    ||shadowClone&&(cloneOwner<0||cloneOwner>1||!visibleCloneOwners.add(cloneOwner)
                    ||entity.getInt("slot")!=-1||entity.getInt("hp")<=0||entity.getInt("maxHp")<80
                    ||!"ALLY".equals(entity.getString("alignment",""))||entity.getBoolean("hostile")))
                throw new IllegalArgumentException("invalid native shadow clone projection");
            if(afterimage!=("AfterImage".equals(entity.getString("type","")))
                    ||afterimage&&(entity.getInt("summonOwnerSlot",-1)<0||entity.getInt("summonOwnerSlot",-1)>1
                    ||entity.getInt("slot")!=-1||entity.getInt("hp")!=1||entity.getInt("maxHp")!=1
                    ||!"ALLY".equals(entity.getString("alignment",""))||entity.getBoolean("hostile")))
                throw new IllegalArgumentException("invalid native afterimage projection");
            if(("DecoymanSprite".equals(entity.getString("spriteType",null))||"NinjaLogSprite".equals(entity.getString("spriteType",null)))
                    &&(entity.getInt("summonOwnerSlot",-1)<0||entity.getInt("summonOwnerSlot",-1)>1||entity.getInt("slot")!=-1
                        ||entity.getInt("hp")<=0||entity.getBoolean("hostile")))throw new IllegalArgumentException("invalid native decoy projection");
            if(ticks< -1||ticks==0||ticks>5||ticks>0&&(!prism||entity.getInt("hp")!=0)
                    ||prism&&(entity.getInt("summonOwnerSlot",-1)<0||entity.getInt("summonOwnerSlot",-1)>1
                    ||entity.getInt("hp")==0&&ticks<1||entity.getInt("hp")>0&&ticks!=-1))
                throw new IllegalArgumentException("invalid prismatic fade projection");
        }
        java.util.HashSet<Integer> quickSlots=new java.util.HashSet<>();
        java.util.HashMap<Integer,JsonValue> ownAlchemyItems=new java.util.HashMap<>();
        for(JsonValue item:p.get("inventory")){
            JsonValue id=item.get("handle");
            if(id!=null&&id.isLong()&&id.asLong()>0&&id.asLong()<=Integer.MAX_VALUE)
                ownAlchemyItems.put(id.asInt(),item);
        }
        JsonValue plans=p.get("alchemyPlans");
        if(plans==null||!plans.isArray()||plans.size>400||!alchemy.asBoolean()&&plans.size!=0)throw new IllegalArgumentException("alchemy plans");
        java.util.HashSet<Integer> planIds=new java.util.HashSet<>();
        for(JsonValue plan:plans){
            JsonValue id=plan.get("id"),price=plan.get("cost"),name=plan.get("name"),parts=plan.get("materials"),resinPlan=plan.get("resin");
            if(id==null||!id.isLong()||id.asLong()<=0||id.asLong()>Integer.MAX_VALUE||!planIds.add(id.asInt())
                    ||ownAlchemyItems.containsKey(id.asInt())||groundHandles.contains(id.asInt())
                    ||price==null||!price.isLong()||price.asLong()<0||price.asLong()>=Integer.MAX_VALUE
                    ||name==null||!name.isString()||name.asString().isEmpty()||name.asString().length()>128
                    ||parts==null||!parts.isArray()||parts.size<1||parts.size>3||resinPlan==null||!resinPlan.isBoolean()
                    ||resinPlan.asBoolean()&&parts.size!=1)throw new IllegalArgumentException("alchemy plan");
            java.util.HashMap<Integer,Integer> counts=new java.util.HashMap<>();
            for(JsonValue part:parts){
                if(!part.isLong()||part.asLong()<=0||part.asLong()>Integer.MAX_VALUE)throw new IllegalArgumentException("alchemy material handle");
                JsonValue item=ownAlchemyItems.get(part.asInt());
                if(item==null||item.getBoolean("equipped")||item.get("knownType")==null
                        ||!resinPlan.asBoolean()&&item.get("knownType").isNull()
                        ||resinPlan.asBoolean()&&(!item.getBoolean("curseKnown")||item.getBoolean("cursed")||item.getInt("quantity")!=1
                            ||!item.get("knownType").isNull()&&!item.getString("knownType","").startsWith("WandOf"))
                        ||counts.merge(part.asInt(),1,Integer::sum)>item.getInt("quantity"))throw new IllegalArgumentException("alchemy private material");
            }
        }
        boolean matchingToolkit=kitEnergy.asLong()==-1;
        java.util.HashMap<Integer,JsonValue> privateItems=new java.util.HashMap<>();
        java.util.HashSet<Integer> staffOfferIds=new java.util.HashSet<>();
        for(JsonValue item:p.get("inventory"))privateItems.put(item.getInt("handle"),item);
        for(JsonValue item:p.get("inventory")){
            JsonValue kc0=item.get("toolkitCharge"),kw=item.get("toolkitWarmup"),ku=item.get("toolkitUpgradeLimit");
            if(kc0==null||!kc0.isLong()||kc0.asLong()<-1||kc0.asLong()>Integer.MAX_VALUE
                    ||kw==null||!kw.isLong()||kw.asLong()<-1||kw.asLong()>100
                    ||ku==null||!ku.isLong()||ku.asLong()<0||ku.asLong()>10
                    ||kc0.asLong()==-1&&(kw.asLong()!=-1||ku.asLong()!=0)
                    ||kc0.asLong()>=0&&!"AlchemistsToolkit".equals(item.getString("knownType",""))
                    ||kw.asLong()>=0&&!item.getBoolean("equipped")
                    ||ku.asLong()>0&&(!item.getBoolean("equipped")||item.getBoolean("cursed")
                      ||ku.asLong()>10-item.getInt("displayedLevel")||ku.asLong()>energy.asLong()/6))
                throw new IllegalArgumentException("private toolkit projection");
            if(kitEnergy.asLong()>=0&&kc0.asLong()==kitEnergy.asLong()&&kw.asLong()==100&&item.getBoolean("equipped")
                    &&!item.getBoolean("cursed"))matchingToolkit=true;
            String throwType=item.getString("knownType","");
            JsonValue fixGear=item.get("damageGearFixAllowed");
            if(fixGear==null||!fixGear.isBoolean()||fixGear.asBoolean()&&(!ownDM400
                    ||item.getBoolean("equipped")||item.getInt("quantity")<=0
                    ||item.getInt("image")!=com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.GEAR
                    ||throwType!=null&&!throwType.isEmpty()&&!"DamageGear".equals(throwType)))
                throw new IllegalArgumentException("private native repair permission");
            JsonValue torch=item.get("torchAllowed");
            if(torch==null||!torch.isBoolean()||torch.asBoolean()&&!"Torch".equals(throwType))
                throw new IllegalArgumentException("native torch permission");
            JsonValue ankhBless=item.get("ankhBlessAllowed"),ankhBlessed=item.get("ankhBlessed");
            if(ankhBless==null||!ankhBless.isBoolean()||ankhBlessed==null||!ankhBlessed.isBoolean()
                    ||(ankhBless.asBoolean()||ankhBlessed.asBoolean())&&(!"Ankh".equals(throwType)||item.getInt("quantity")!=1||item.getBoolean("equipped"))
                    ||ankhBless.asBoolean()&&ankhBlessed.asBoolean())
                throw new IllegalArgumentException("native personal ankh blessing permission");
            JsonValue raven=item.get("ravenInspectCost");
            if(raven==null||!raven.isLong()||(raven.asLong()!=0&&raven.asLong()!=20&&raven.asLong()!=30)
                    ||raven.asLong()>0&&(item.getBoolean("curseKnown")||throwType!=null&&!throwType.isEmpty()))
                throw new IllegalArgumentException("private Raven inspection permission");
            JsonValue royal=item.get("royalRuneAllowed"),royalTarget=item.get("royalRuneTarget"),royalDetails=item.get("royalRuneDetails");
            if(royal==null||!royal.isBoolean()||royalTarget==null||!royalTarget.isBoolean()||royalDetails==null||!royalDetails.isString()
                    ||royal.asBoolean()&&(!ownPrincess||!"RuneString".equals(throwType)&&!"StoneOfEnchantment".equals(throwType))
                    ||royalTarget.asBoolean()&&!ownPrincess
                    ||(royalTarget.asBoolean()||!royalDetails.asString().isEmpty())&&!"RingOfKing".equals(throwType)
                    ||royalDetails.asString().length()>1024)throw new IllegalArgumentException("royal rune permission");
            JsonValue ritual=item.get("ritualRemaining"),ritualAttack=item.get("ritualAttackAllowed"),ritualStab=item.get("ritualStabAllowed");
            boolean dagger="RitualDagger".equals(throwType);
            if(ritual==null||!ritual.isLong()||ritualAttack==null||!ritualAttack.isBoolean()||ritualStab==null||!ritualStab.isBoolean()
                    ||dagger&&(ritual.asLong()<0||ritual.asLong()>13)
                    ||!dagger&&(ritual.asLong()!=-1||ritualAttack.asBoolean()||ritualStab.asBoolean())
                    ||ritualStab.asBoolean()&&(!ritualAttack.asBoolean()||ritual.asLong()!=0))
                throw new IllegalArgumentException("personal ritual dagger permission");
            JsonValue enchant=item.get("stoneEnchantAllowed"),enchantTarget=item.get("stoneEnchantTarget"),enchantDetails=item.get("stoneEnchantDetails");
            if(enchant==null||!enchant.isBoolean()||enchantTarget==null||!enchantTarget.isBoolean()||enchantDetails==null||!enchantDetails.isString()
                    ||enchant.asBoolean()&&(!"StoneOfEnchantment".equals(throwType)&&!"RuneString".equals(throwType)||item.getBoolean("equipped"))
                    ||enchantTarget.asBoolean()&&(item.getInt("equipmentTier",-1)<1||item.getInt("quantity")!=1)
                    ||!enchantDetails.asString().isEmpty()&&(!enchantTarget.asBoolean()||throwType.isEmpty())
                    ||enchantDetails.asString().length()>1024)throw new IllegalArgumentException("stone enchant permission");
            JsonValue resin=item.get("resinApplyOffers");
            if(resin==null||!resin.isArray()||resin.size%2!=0||resin.size/2>privateItems.size()
                    ||resin.size>0&&!"ArcaneResin".equals(item.getString("knownType","")))
                throw new IllegalArgumentException("private resin permission");
            java.util.HashSet<Integer> resinWands=new java.util.HashSet<>();
            for(int i=0;i<resin.size;i+=2){
                JsonValue target=resin.get(i),resinCost=resin.get(i+1);
                if(!target.isLong()||!resinCost.isLong()||target.asLong()<=0||target.asLong()>Integer.MAX_VALUE||resinCost.asLong()<1||resinCost.asLong()>3
                        ||resinCost.asLong()>item.getInt("quantity")||!resinWands.add(target.asInt()))
                    throw new IllegalArgumentException("private resin fields");
                JsonValue wand=privateItems.get(target.asInt());
                if(wand==null||wand==item||wand.getInt("quantity")!=1||wand.getBoolean("equipped")||!wand.getBoolean("levelKnown")
                        ||!wand.getString("knownType","").startsWith("WandOf")
                        ||wand.getInt("displayedLevel",-1)+1!=resinCost.asInt())
                    throw new IllegalArgumentException("private resin target");
            }
            JsonValue imbue=item.get("staffImbueOffers"),preserve=item.get("staffImbuePreserve"),
                    emptyStaff=item.get("staffImbueEmpty"),blockedStaff=item.get("staffMeleeBlocked");
            if(imbue==null||!imbue.isArray()||imbue.size%3!=0||imbue.size/3>privateItems.size()
                    ||preserve==null||!preserve.isBoolean()||emptyStaff==null||!emptyStaff.isBoolean()
                    ||blockedStaff==null||!blockedStaff.isBoolean()
                    ||(imbue.size>0||blockedStaff.asBoolean())&&(!throwType.isEmpty()&&!"MagesStaff".equals(throwType)
                      ||item.getInt("equipmentTier",-1)<1||item.getInt("quantity")!=1)
                    ||(preserve.asBoolean()||emptyStaff.asBoolean())&&imbue.size==0
                    ||preserve.asBoolean()&&emptyStaff.asBoolean()||blockedStaff.asBoolean()&&!item.getBoolean("curseKnown"))
                throw new IllegalArgumentException("private staff imbue projection");
            java.util.HashSet<Integer> selectedWands=new java.util.HashSet<>();
            for(int i=0;i<imbue.size;i+=3){
                JsonValue target=imbue.get(i),quote=imbue.get(i+1),level=imbue.get(i+2);
                if(!target.isLong()||!quote.isLong()||!level.isLong()||target.asLong()<=0||target.asLong()>Integer.MAX_VALUE
                        ||quote.asLong()<=0||quote.asLong()>Integer.MAX_VALUE||level.asLong()<Integer.MIN_VALUE||level.asLong()>Integer.MAX_VALUE)
                    throw new IllegalArgumentException("staff quote fields");
                JsonValue wand=privateItems.get(target.asInt());
                if(wand==null||wand==item||wand.getInt("quantity")!=1||wand.getBoolean("equipped")
                        ||wand.getInt("equipmentTier",-1)!=-1
                        ||!wand.getString("knownType","").isEmpty()&&!java.util.Arrays.asList("WandOfBlastWave","WandOfCorrosion","WandOfCorruption","WandOfCursedFlame","WandOfDisintegration","WandOfFireblast","WandOfFrost","WandOfLightning","WandOfLivingEarth","WandOfMagicMissile","WandOfPrismaticLight","WandOfRegrowth","WandOfTransfusion","WandOfWarding").contains(wand.getString("knownType",""))
                        ||!selectedWands.add(target.asInt())||privateItems.containsKey(quote.asInt())||!staffOfferIds.add(quote.asInt())
                        ||level.asInt()!=Integer.MIN_VALUE&&(!item.getBoolean("levelKnown")||wand.getString("knownType","").isEmpty()))
                    throw new IllegalArgumentException("private staff target or leaked unknown level");
            }
            JsonValue stoneCost=item.get("royalStoneCost");
            if(stoneCost==null||!stoneCost.isLong()||stoneCost.asLong()!=-1&&stoneCost.asLong()!=4&&stoneCost.asLong()!=6&&stoneCost.asLong()!=8
                    ||stoneCost.asLong()>0&&(!com.shatteredpixel.shatteredpixeldungeon.items.stones.Runestone.coopTransformType(throwType)
                        ||!ownPrincess||stoneCost.asLong()!=8-2*runeExpertRank
                        ||stoneCost.asLong()>energy.asLong()||item.getBoolean("equipped")))
                throw new IllegalArgumentException("royal stone transform quote");
            JsonValue spr=item.get("sprayCharge"),cap=item.get("sprayCap"),loaded=item.get("sprayLoaded"),
                    canSpray=item.get("sprayAllowed"),canEnergy=item.get("sprayEnergyAllowed"),
                    canLoad=item.get("sprayPotionAllowed"),potionCandidate=item.get("sprayPotionCandidate"),concentrated=item.get("sprayConcentrated");
            boolean sprayGun="SprayGun".equals(throwType);
            if(spr==null||!spr.isLong()||cap==null||!cap.isLong()||loaded==null||!loaded.isString()
                    ||canSpray==null||!canSpray.isBoolean()||canEnergy==null||!canEnergy.isBoolean()
                    ||canLoad==null||!canLoad.isBoolean()||potionCandidate==null||!potionCandidate.isBoolean()
                    ||concentrated==null||!concentrated.isBoolean()||concentrated.asBoolean()&&(!sprayGun||spr.asLong()<=0)
                    ||sprayGun&&(spr.asLong()<0||spr.asLong()>12||cap.asLong()<6||cap.asLong()>12
                        ||!java.util.Arrays.asList("NONE","STRENGTH","LIQUID_FLAME","HASTE","HEALING","FROST","LEVITATION",
                        "TOXIC_GAS","PURITY","PARALYTIC_GAS","EXPERIENCE","MIND_VISION","INVISIBILITY").contains(loaded.asString()))
                    ||!sprayGun&&(spr.asLong()!=-1||cap.asLong()!=-1||!loaded.asString().isEmpty()||canSpray.asBoolean()||canEnergy.asBoolean()||canLoad.asBoolean())
                    ||canSpray.asBoolean()&&spr.asLong()<=0||canEnergy.asBoolean()&&spr.asLong()>=cap.asLong()
                    ||potionCandidate.asBoolean()&&(throwType==null||!throwType.startsWith("PotionOf")))
                throw new IllegalArgumentException("native spray projection");
            JsonValue pkg=item.get("packageChoiceAllowed"),seal=item.get("sealAffixAllowed"),affixTarget=item.get("sealAffixTarget");
            if(pkg==null||!pkg.isBoolean()||seal==null||!seal.isBoolean()||affixTarget==null||!affixTarget.isBoolean()
                    ||pkg.asBoolean()&&!"SpecialPackage".equals(throwType)||seal.asBoolean()&&!"BrokenSeal".equals(throwType))throw new IllegalArgumentException("native package/seal permission");
            JsonValue detachSeal=item.get("sealDetachAllowed"),sealOffers=item.get("sealAffixOffers");
            if(detachSeal==null||!detachSeal.isBoolean()||detachSeal.asBoolean()&&item.getInt("equipmentTier",-1)<1
                    ||sealOffers==null||!sealOffers.isArray()||sealOffers.size%2!=0||sealOffers.size/2>privateItems.size()
                    ||sealOffers.size>0&&!seal.asBoolean())throw new IllegalArgumentException("private seal operations");
            java.util.HashSet<Integer> sealTargets=new java.util.HashSet<>();
            for(int i=0;i<sealOffers.size;i+=2){
                JsonValue target=sealOffers.get(i),mask=sealOffers.get(i+1);
                if(!target.isLong()||!mask.isLong()||target.asLong()<=0||target.asLong()>Integer.MAX_VALUE
                        ||mask.asLong()!=1&&mask.asLong()!=3||!sealTargets.add(target.asInt()))throw new IllegalArgumentException("seal offer fields");
                JsonValue armor=privateItems.get(target.asInt());
                if(armor==null||armor==item||armor.getInt("equipmentTier",-1)<1||!armor.getBoolean("curseKnown"))
                    throw new IllegalArgumentException("seal private target");
            }
            JsonValue breath=item.get("dragonBreathAllowed");
            if(breath==null||!breath.isBoolean()||breath.asBoolean()&&(!"PotionOfDragonsBreath".equals(item.getString("knownType",""))||item.getBoolean("drinkAllowed")||item.getBoolean("throwPotionAllowed")))throw new IllegalArgumentException("dragon breath permission");
            JsonValue throwItem=item.get("throwItemAllowed");
            // Personal waterskins may only be thrown into a validated health well
            // and recovered by the original owner, not generally dropped.
            boolean privateWellThrow="Waterskin".equals(throwType)&&item.getInt("quantity")==1
                    &&!item.getBoolean("dropAllowed")&&!item.getBoolean("equipped");
            if(throwItem==null||!throwItem.isBoolean()||throwItem.asBoolean()&&
                    ((!item.getBoolean("dropAllowed")&&!privateWellThrow)||item.getBoolean("equipped")))
                throw new IllegalArgumentException("ordinary/well throw permission");
            JsonValue throwPotion=item.get("throwPotionAllowed");
            if(throwPotion==null||!throwPotion.isBoolean()||throwPotion.asBoolean()&&!item.getBoolean("drinkAllowed")
                    &&!"BlizzardBrew".equals(throwType)&&!"InfernalBrew".equals(throwType)
                    &&!"ShockingBrew".equals(throwType)&&!"CausticBrew".equals(throwType)&&!"AquaBrew".equals(throwType)
                    &&!"PotionOfCorrosiveGas".equals(throwType)&&!"PotionOfSnapFreeze".equals(throwType)
                    &&!"PotionOfShroudingFog".equals(throwType)&&!"PotionOfStormClouds".equals(throwType))throw new IllegalArgumentException("potion throw permission");
            JsonValue bombThrow=item.get("bombThrowAllowed");
            if(bombThrow==null||!bombThrow.isBoolean()||bombThrow.asBoolean()
                    &&(!"Bomb".equals(item.getString("knownType",""))||item.getBoolean("equipped")||item.getInt("quantity")<=0))
                throw new IllegalArgumentException("bomb throw permission");
            JsonValue reclaim=item.get("reclaimTrapAllowed"),storedTrap=item.get("reclaimTrapStoredName");
            boolean nativeReclaim="ReclaimTrap".equals(throwType);
            if(reclaim==null||!reclaim.isBoolean()||storedTrap==null||!storedTrap.isString()||storedTrap.asString().length()>96
                    ||!nativeReclaim&&(reclaim.asBoolean()||!storedTrap.asString().isEmpty())
                    ||reclaim.asBoolean()&&(item.getBoolean("equipped")||item.getInt("quantity")<=0))
                throw new IllegalArgumentException("private reclaim trap permission and storage");
            JsonValue honeyShatter=item.get("honeyShatterAllowed"),honeyThrow=item.get("honeyThrowAllowed"),honeyEat=item.get("honeyEatAllowed");
            if(honeyShatter==null||!honeyShatter.isBoolean()||honeyThrow==null||!honeyThrow.isBoolean()||honeyEat==null||!honeyEat.isBoolean()
                    ||honeyShatter.asBoolean()&&!"Honeypot".equals(throwType)
                    ||honeyThrow.asBoolean()&&!"Honeypot".equals(throwType)&&!"ShatteredPot".equals(throwType)
                    ||honeyEat.asBoolean()&&!"ShatteredPot".equals(throwType))throw new IllegalArgumentException("native honey pot permission");
            JsonValue dc=item.get("droneCharge"),dmax=item.get("droneCap"),dcost=item.get("droneProductionCost"),dmask=item.get("droneBlueprintMask"),
                    make=item.get("droneMakeAllowed"),command=item.get("droneCommandAllowed"),
                    upgrade=item.get("droneUpgradeAllowed"),program=item.get("droneProgramAllowed"),scroll=item.get("droneScrollAllowed");
            boolean tool="InstructionTool".equals(throwType);
            if(dc==null||!dc.isLong()||dmax==null||!dmax.isLong()||dcost==null||!dcost.isLong()
                    ||dmask==null||!dmask.isLong()||dmask.asLong()<0||dmask.asLong()>511||!tool&&dmask.asLong()!=0
                    ||make==null||!make.isBoolean()||command==null||!command.isBoolean()
                    ||upgrade==null||!upgrade.isBoolean()||program==null||!program.isBoolean()||scroll==null||!scroll.isBoolean()
                    ||tool&&(dc.asInt()<0||dmax.asInt()<1||dmax.asInt()>10||dc.asInt()>dmax.asInt()||dcost.asInt()<1||dcost.asInt()>11)
                    ||!tool&&(dc.asInt()!=-1||dmax.asInt()!=-1||dcost.asInt()!=-1||make.asBoolean()||command.asBoolean()||upgrade.asBoolean()||program.asBoolean())
                    ||make.asBoolean()&&dc.asInt()<dcost.asInt()
                    ||(make.asBoolean()||command.asBoolean()||upgrade.asBoolean()||program.asBoolean())
                            &&(!item.getBoolean("equipped")&&!quickTool||item.getBoolean("cursed"))
                    ||scroll.asBoolean()&&!("ScrollOfUpgrade".equals(throwType)||"ScrollOfRemoveCurse".equals(throwType)
                        ||"ScrollOfRecharging".equals(throwType)||"ScrollOfLullaby".equals(throwType)
                        ||"ScrollOfRage".equals(throwType)||"ScrollOfTerror".equals(throwType)
                        ||"ScrollOfIdentify".equals(throwType)||"ScrollOfMirrorImage".equals(throwType)
                        ||"ScrollOfTeleportation".equals(throwType)||"ScrollOfMagicMapping".equals(throwType)))throw new IllegalArgumentException("native drone tool projection");
            JsonValue body=item.get("seedBodyAllowed"),eatSeed=item.get("seedEatAllowed"),plant=item.get("seedPlantAllowed"),material=item.get("slimeMaterialAllowed");
            if(body==null||!body.isBoolean()||eatSeed==null||!eatSeed.isBoolean()||plant==null||!plant.isBoolean()
                    ||material==null||!material.isBoolean()||(body.asBoolean()||eatSeed.asBoolean()||plant.asBoolean())&&!"Seed".equals(throwType)
                    ||body.asBoolean()&&eatSeed.asBoolean()||material.asBoolean()&&!"GooBlob".equals(throwType)&&!"MetalShard".equals(throwType))
                throw new IllegalArgumentException("private seed/slime action permission");
            JsonValue costs=item.get("alchemyCosts"),unit=item.get("energyPerUnit");
            if(costs==null||!costs.isArray()||costs.size!=7||unit==null||!unit.isLong()||unit.asLong()<0||unit.asLong()>Integer.MAX_VALUE||unit.asLong()>0&&!alchemy.asBoolean())throw new IllegalArgumentException("alchemy quote");
            for(JsonValue quote:costs)if(!quote.isLong()||quote.asLong()<-1||quote.asLong()>Integer.MAX_VALUE||quote.asLong()>=0&&!alchemy.asBoolean())throw new IllegalArgumentException("alchemy cost");
            JsonValue quick=item.get("quickSlot");
            if(quick==null||!quick.isLong()||quick.asLong()< -1||quick.asLong()>=6||quick.asInt()>=0&&!quickSlots.add(quick.asInt()))
                throw new IllegalArgumentException("owner quickslot projection");
            JsonValue lc=item.get("cloakCharge"),lm=item.get("cloakMaxCharge"),la=item.get("cloakActive"),lo=item.get("cloakAllowed");
            if(lc==null||!lc.isLong()||lm==null||!lm.isLong()||la==null||!la.isBoolean()||lo==null||!lo.isBoolean()
                    ||lc.asLong() < -1||lc.asLong()>10
                    ||lc.asLong()==-1&&(lm.asLong()!=-1||la.asBoolean()||lo.asBoolean())
                    ||lc.asLong()>=0&&(!"CloakOfShadows".equals(throwType)||lm.asLong()<3||lm.asLong()>10||lc.asLong()>lm.asLong())
                    ||lo.asBoolean()&&(!item.getBoolean("equipped")&&!lightCloak||item.getBoolean("cursed")||!la.asBoolean()&&lc.asLong()==0))
                throw new IllegalArgumentException("native owner cloak projection");
            JsonValue gun=item.get("tattekiAllowed");
            if(gun==null||!gun.isBoolean()||gun.asBoolean()&&(!"Tatteki".equals(throwType)||item.getInt("equippedSlot")!=2||item.getInt("quantity")!=1))
                throw new IllegalArgumentException("native tatteki permission");
            JsonValue payload=item.get("tattekiBombs"),loadGun=item.get("tattekiLoadAllowed"),loadBomb=item.get("tattekiBombCandidate");
            if(payload==null||!payload.isLong()||payload.asLong()< -1||payload.asLong()>5
                    ||loadGun==null||!loadGun.isBoolean()||loadBomb==null||!loadBomb.isBoolean()
                    ||"Tatteki".equals(throwType)!=(payload.asLong()>=0)
                    ||loadGun.asBoolean()&&(!"Tatteki".equals(throwType)||item.getInt("quantity")!=1)
                    ||loadBomb.asBoolean()&&(!"Bomb".equals(throwType)||item.getInt("quantity")<=0||item.getBoolean("equipped")))
                throw new IllegalArgumentException("native Tatteki payload projection");
            JsonValue sc=item.get("shurikenCharge"),ss=item.get("shurikenSoftCap"),sa=item.get("shurikenThrowAllowed");
            if(sc==null||!sc.isLong()||sc.asLong()<-1||sc.asLong()>Integer.MAX_VALUE
                    ||ss==null||!ss.isLong()||sa==null||!sa.isBoolean()
                    ||sc.asLong()==-1&&(ss.asLong()!=-1||sa.asBoolean())
                    ||sc.asLong()>=0&&(!"Shuriken_Box".equals(item.getString("knownType",""))
                       ||ss.asLong()<5||ss.asLong()>25||ss.asLong()!=5+2*item.getInt("displayedLevel"))
                    ||sa.asBoolean()&&(sc.asLong()<=0||!item.getBoolean("equipped")&&!lightBox||item.getBoolean("cursed")))
                throw new IllegalArgumentException("owner shuriken box projection");
            JsonValue kc=item.get("keyCharge"),km=item.get("keyCap"),ki=item.get("keyInsertAllowed");
            if(kc==null||!kc.isLong()||km==null||!km.isLong()||ki==null||!ki.isBoolean()
                    ||kc.asLong()<-1||kc.asLong()>8
                    ||kc.asLong()==-1&&(km.asLong()!=-1||ki.asBoolean())
                    ||kc.asLong()>=0&&(!"SkeletonKey".equals(item.getString("knownType",""))||!item.getBoolean("curseKnown")
                        ||km.asLong()!=3+item.getInt("displayedLevel")/2||km.asLong()<3||km.asLong()>8||kc.asLong()>km.asLong())
                    ||ki.asBoolean()&&(!item.getBoolean("equipped")||item.getBoolean("cursed")))
                throw new IllegalArgumentException("owner skeleton key projection");
            JsonValue bc=item.get("beaconCharge"),bm=item.get("beaconCap"),bd=item.get("beaconMarkerDepth"),bl=item.get("beaconMarkerCell");
            JsonValue bs=item.get("beaconSetAllowed"),br=item.get("beaconReturnAllowed"),bz=item.get("beaconZapAllowed");
            if(bc==null||!bc.isLong()||bm==null||!bm.isLong()||bd==null||!bd.isLong()||bl==null||!bl.isLong()
                    ||bs==null||!bs.isBoolean()||br==null||!br.isBoolean()||bz==null||!bz.isBoolean()
                    ||bc.asLong()< -1||bc.asLong()>6||bd.asLong()< -1||bd.asLong()==0||bd.asLong()>30
                    ||bl.asLong()< -1||bl.asLong()>=p.get("terrain").size
                    ||bc.asLong()==-1&&(bm.asLong()!=-1||bd.asLong()!=-1||bl.asLong()!=-1||bs.asBoolean()||br.asBoolean()||bz.asBoolean())
                    ||bc.asLong()>=0&&(!"LloydsBeacon".equals(item.getString("knownType",""))||!item.getBoolean("curseKnown")
                        ||bm.asLong()!=3+item.getInt("displayedLevel")||bm.asLong()<3||bm.asLong()>6||bc.asLong()>bm.asLong())
                    ||bl.asLong()>=0&&bd.asLong()!=p.getInt("depth")
                    ||(bs.asBoolean()||br.asBoolean()||bz.asBoolean())&&(!item.getBoolean("equipped")||item.getBoolean("cursed"))
                    ||br.asBoolean()&&(bc.asLong()<3||bl.asLong()<0)||bz.asBoolean()&&bc.asLong()<1)
                throw new IllegalArgumentException("invalid private beacon projection");
            JsonValue ec=item.get("eyeCharge"),ed=item.get("eyeDodges"),ep=item.get("eyeCapacity"),ea=item.get("eyeActivateAllowed");
            if(ec==null||!ec.isLong()||ed==null||!ed.isLong()||ep==null||!ep.isLong()||ea==null||!ea.isBoolean()
                    ||ec.asLong()< -1||ec.asLong()>100||ed.asLong()< -1||ed.asLong()>6
                    ||ec.asLong()==-1&&(ed.asLong()!=-1||ep.asLong()!=-1||ea.asBoolean())
                    ||ec.asLong()>=0&&(!"PrecognitiveEye".equals(item.getString("knownType",""))||!item.getBoolean("curseKnown")
                    ||ep.asLong()!=1+item.getInt("displayedLevel")||ep.asLong()<1||ep.asLong()>6
                    ||(ed.asLong()>=0)!=item.getBoolean("equipped"))
                    ||ea.asBoolean()&&(ec.asLong()<20||ed.asLong()<0||ed.asLong()>=ep.asLong()||item.getBoolean("cursed")))
                throw new IllegalArgumentException("invalid private precognitive eye projection");
            JsonValue ac=item.get("armbandCharge"),am=item.get("armbandMaxCharge"),as=item.get("armbandStealAllowed");
            if(ac==null||!ac.isLong()||am==null||!am.isLong()||as==null||!as.isBoolean()
                    ||ac.asLong() < -1||ac.asLong()>10
                    ||ac.asLong()==-1&&(am.asLong()!=-1||as.asBoolean())
                    ||ac.asLong()>=0&&(am.asLong()!=5+item.getInt("displayedLevel")/2||ac.asLong()>am.asLong()
                        ||!"MasterThievesArmband".equals(item.getString("knownType",""))||!item.getBoolean("curseKnown"))
                    ||as.asBoolean()&&(ac.asLong()<1||!item.getBoolean("equipped")||item.getBoolean("cursed")))
                throw new IllegalArgumentException("invalid private armband projection");
            JsonValue tc=item.get("talismanCharge"),tr=item.get("talismanRange"),ts=item.get("talismanScryAllowed");
            if(tc==null||!tc.isLong()||tr==null||!tr.isLong()||ts==null||!ts.isBoolean()
                    ||tc.asLong() < -1||tc.asLong()>100
                    ||tc.asLong()==-1&&(tr.asLong()!=-1||ts.asBoolean())
                    ||tc.asLong()>=0&&(tr.asLong()!=Math.min(tc.asLong(),5L+2L*item.getInt("displayedLevel"))
                        ||tr.asLong()<0||tr.asLong()>25||!"TalismanOfForesight".equals(item.getString("knownType",""))||!item.getBoolean("curseKnown"))
                    ||ts.asBoolean()&&(tc.asLong()<5||!item.getBoolean("equipped")||item.getBoolean("cursed")))
                throw new IllegalArgumentException("invalid private talisman projection");
            JsonValue cc=item.get("chainsCharge"),cs=item.get("chainsSoftCap"),ca=item.get("chainsCastAllowed");
            if(cc==null||!cc.isLong()||cs==null||!cs.isLong()||ca==null||!ca.isBoolean()
                    ||cc.asLong() < -1||cc.asLong()>Integer.MAX_VALUE
                    ||cc.asLong()==-1&&(cs.asLong()!=-1||ca.asBoolean())
                    ||cc.asLong()>=0&&(cs.asLong()<5||cs.asLong()>15||cs.asLong()%2!=1
                        ||!"EtherealChains".equals(item.getString("knownType",""))||!item.getBoolean("curseKnown"))
                    ||ca.asBoolean()&&(cc.asLong()<=0||!item.getBoolean("equipped")||item.getBoolean("cursed")))
                throw new IllegalArgumentException("invalid private chains projection");
            JsonValue hc=item.get("hornCharge"),hm=item.get("hornMaxCharge"),hs=item.get("hornStoredEnergy"),
                    he=item.get("hornMealCharges"),hf=item.get("hornFeedAllowed"),food=item.get("hornFoodEligible");
            if(hc==null||!hc.isLong()||hm==null||!hm.isLong()||hs==null||!hs.isLong()
                    ||he==null||!he.isLong()||hf==null||!hf.isBoolean()||food==null||!food.isBoolean()
                    ||hc.asLong()< -1||he.asLong()<0
                    ||hc.asLong()==-1&&(hm.asLong()!=-1||hs.asLong()!=-1||he.asLong()!=0||hf.asBoolean())
                    ||hc.asLong()>=0&&(hm.asLong()<5||hm.asLong()>10||hc.asLong()>hm.asLong()
                        ||hs.asLong()<0||hs.asLong()>=300||he.asLong()>hc.asLong()
                        ||!"HornOfPlenty".equals(item.getString("knownType",""))||!item.getBoolean("curseKnown"))
                    ||(he.asLong()>0||hf.asBoolean())&&!item.getBoolean("equipped")
                    ||hf.asBoolean()&&(item.getBoolean("cursed")||item.getInt("displayedLevel")>=10))
                throw new IllegalArgumentException("invalid private horn projection");
            JsonValue glassCharge=item.get("hourglassCharge"),glassMax=item.get("hourglassMaxCharge"),glassStart=item.get("hourglassFreezeAllowed"),glassStop=item.get("hourglassStopAllowed"),glassStasis=item.get("hourglassStasisAllowed");
            if(glassCharge==null||!glassCharge.isLong()||glassMax==null||!glassMax.isLong()
                    ||glassStart==null||!glassStart.isBoolean()||glassStop==null||!glassStop.isBoolean()||glassStasis==null||!glassStasis.isBoolean()
                    ||glassStasis.asBoolean()&&glassStop.asBoolean()
                    ||glassStart.asBoolean()&&glassStop.asBoolean()
                    ||glassCharge.asLong()< -1||glassCharge.asLong()==-1&&glassMax.asLong()!=-1
                    ||glassCharge.asLong()>=0&&(glassMax.asLong()<5||glassMax.asLong()>10||glassCharge.asLong()>glassMax.asLong()
                        ||!"TimekeepersHourglass".equals(item.getString("knownType",""))||!item.getBoolean("curseKnown")||item.getBoolean("cursed"))
                    ||(glassStart.asBoolean()||glassStasis.asBoolean())&&(glassCharge.asLong()<=0||!item.getBoolean("equipped"))
                    ||glassStop.asBoolean()&&(!"TimekeepersHourglass".equals(item.getString("knownType",""))||!item.getBoolean("equipped")))
                throw new IllegalArgumentException("invalid private hourglass projection");
            JsonValue capeCharge=item.get("capeCharge"),capeRelease=item.get("capeReleaseAllowed");
            if(capeCharge==null||!capeCharge.isLong()||capeCharge.asLong()< -1||capeCharge.asLong()>100
                    ||capeRelease==null||!capeRelease.isBoolean()
                    ||capeCharge.asLong()>=0&&(!"CapeOfThorns".equals(item.getString("knownType",""))||!item.getBoolean("curseKnown")||item.getBoolean("cursed"))
                    ||capeRelease.asBoolean()&&(capeCharge.asLong()!=100||!item.getBoolean("equipped")
                    ||!item.getBoolean("curseKnown")||item.getBoolean("cursed")))
                throw new IllegalArgumentException("invalid private cape projection");
            JsonValue prickMin=item.get("chalicePrickMin"),prickMax=item.get("chalicePrickMax");
            if(prickMin==null||!prickMin.isLong()||prickMax==null||!prickMax.isLong()
                    ||prickMin.asLong()==-1&&prickMax.asLong()!=-1
                    ||prickMin.asLong()!=-1&&(prickMin.asLong()<1||prickMax.asLong()<prickMin.asLong()||prickMax.asLong()>2000
                    ||!item.getBoolean("equipped")||!item.getBoolean("curseKnown")||item.getBoolean("cursed")
                    ||!"ChaliceOfBlood".equals(item.getString("knownType",""))||item.getInt("displayedLevel")>=10))
                throw new IllegalArgumentException("invalid private chalice projection");
            JsonValue swap=item.get("championSwapAllowed");
            if(swap==null||!swap.isBoolean()||swap.asBoolean()&&(!item.getBoolean("equipped")
                    ||item.getInt("equippedSlot")<1||item.getInt("equippedSlot")>2))
                throw new IllegalArgumentException("invalid private champion swap projection");
            JsonValue brawler=item.get("brawlerAllowed"),brawlerActive=item.get("brawlerActive");
            if(brawler==null||!brawler.isBoolean()||brawlerActive==null||!brawlerActive.isBoolean()
                    ||brawlerActive.asBoolean()&&!brawler.asBoolean()
                    ||brawler.asBoolean()&&(!item.getBoolean("equipped")||item.getInt("equippedSlot")<4
                    ||item.getInt("equippedSlot")>6||item.getBoolean("abilityAllowed")))
                throw new IllegalArgumentException("invalid private brawler stance projection");
            int equipMask=item.getInt("equipSlotMask",-1),sealLevel=item.getInt("sealLevel",-2);
            JsonValue armorTransfer=item.get("classArmorTransferAllowed");
            if(armorTransfer==null||!armorTransfer.isBoolean()||armorTransfer.asBoolean()&&
                    (!crown.asBoolean()||ability.asInt()==0||item.getBoolean("equipped")||item.getInt("quantity")!=1
                    ||item.getInt("equipmentTier")<1||item.getInt("equipmentTier")>5||(equipMask&4)!=0))
                throw new IllegalArgumentException("class armor transfer projection");
            if(equipMask<0||equipMask>255||sealLevel< -1||sealLevel>32
                    ||(equipMask&192)!=0&&((equipMask&4)==0||(equipMask&192)!=192||sealLevel!=-1))
                throw new IllegalArgumentException("invalid private armor transfer projection");
            JsonValue mastery=item.get("masteryPotionAllowed"),masteryTarget=item.get("masteryTargetAllowed"),
                    inspiration=item.get("inspirationTierMask");
            String knownSelectorType=item.getString("knownType","");
            if(mastery==null||!mastery.isBoolean()||masteryTarget==null||!masteryTarget.isBoolean()
                    ||inspiration==null||!inspiration.isLong()||inspiration.asLong()<0||inspiration.asLong()>15
                    ||mastery.asBoolean()&&(!"PotionOfMastery".equals(knownSelectorType)||item.getBoolean("drinkAllowed")||item.getBoolean("throwPotionAllowed"))
                    ||inspiration.asInt()!=0&&(!"PotionOfDivineInspiration".equals(knownSelectorType)||item.getBoolean("drinkAllowed")||item.getBoolean("throwPotionAllowed"))
                    ||(mastery.asBoolean()||inspiration.asInt()!=0)&&masteryTarget.asBoolean())
                throw new IllegalArgumentException("selector potion projection");
            JsonValue direct=item.get("directScrollAllowed"),unknown=item.get("unknownScrollAllowed"),targeted=item.get("targetScrollAllowed"),type=item.get("knownType");
            JsonValue uncurse=item.get("removeCurseTargetAllowed"),transmute=item.get("transmutationTargetAllowed");
            if(unknown==null||!unknown.isBoolean()||transmute==null||!transmute.isBoolean()||uncurse==null||!uncurse.isBoolean()||direct==null||!direct.isBoolean()||targeted==null||!targeted.isBoolean()||type==null
                    ||unknown.asBoolean()&&(!type.isNull()||direct.asBoolean()||targeted.asBoolean())
                    ||direct.asBoolean()&&targeted.asBoolean()
                    ||(direct.asBoolean()||targeted.asBoolean())&&(!type.isString()||type.asString().isEmpty()))
                throw new IllegalArgumentException("scroll action projection");
        }
        if(!matchingToolkit)throw new IllegalArgumentException("unbound personal alchemy wallet");
        validateMining(p,w,h,slot);
        validateWar(p,w,h,privateItems,groundHandles,planIds,staffOfferIds);

    }
    private static void validateMining(JsonValue f,int w,int h,int slot){
        JsonValue targets=f.get("miningTargets"),boss=f.get("miningBossBeaten");
        int branch=f.getInt("branch"),npc=warInt(f,"miningNpcId",-1,Integer.MAX_VALUE),
                spire=warInt(f,"miningSpireId",-1,Integer.MAX_VALUE),geomancer=warInt(f,"miningGeomancerId",-1,Integer.MAX_VALUE),
                quest=warInt(f,"miningQuestType",0,2),stair=warInt(f,"miningStairCell",-1,w*h-1),
                graphic=warInt(f,"miningStairGraphic",0,3),transition=warInt(f,"miningTransitionCell",-1,w*h-1),
                ore=warInt(f,"miningTeamOre",-1,Integer.MAX_VALUE);
        if(targets==null||!targets.isArray()||targets.size>16||(targets.size&1)!=0||boss==null||!boss.isBoolean()
                ||npc==0||npc>0&&(branch!=0||quest==0)||spire==0||spire>0&&(branch!=1||quest!=1||ore<0||boss.asBoolean())
                ||geomancer==0||geomancer>0&&(branch!=1||quest!=2||ore<0||boss.asBoolean())||targets.size>0&&(branch!=1||quest==0)
                ||ore>=0&&(branch!=1||quest==0)||ore<0&&boss.asBoolean()
                ||stair<0&&graphic!=0||graphic==3&&branch!=1||graphic>0&&graphic<=2&&branch!=0
                ||stair>=0&&(branch!=0&&branch!=1)||transition>=0&&(transition!=stair||quest==0)
                ||quest>0&&npc<0&&transition<0&&ore<0)
            throw new IllegalArgumentException("native mining capability");
        JsonValue me=null,smith=null,crystal=null,gnoll=null;
        for(JsonValue e:f.get("entities")){
            if(e.getInt("slot",-1)==slot)me=e;
            if(e.getInt("id")==npc)smith=e;
            if(e.getInt("id")==spire)crystal=e;
            if(e.getInt("id")==geomancer)gnoll=e;
        }
        String own=f.getString("personalFov"),render=f.getString("renderFov");
        if(stair>=0&&(!"ACTIVE".equals(me.getString("life"))||own.charAt(stair)!='1'||render.charAt(stair)!='1'))
            throw new IllegalArgumentException("private mining ladder geometry");
        if(npc>0&&(smith==null||!"Blacksmith".equals(smith.getString("type"))||!"ACTIVE".equals(me.getString("life"))
                ||smith.getInt("cell")<0||own.charAt(smith.getInt("cell"))!='1'||render.charAt(smith.getInt("cell"))!='1'
                ||!mineAdjacent(me.getInt("cell"),smith.getInt("cell"),w)))
            throw new IllegalArgumentException("private native mining NPC");
        boolean pick=false;
        for(JsonValue item:f.get("inventory"))if("Pickaxe".equals(item.getString("knownType",""))&&item.getInt("quantity")==1)pick=true;
        if(spire>0&&(!pick||me==null||crystal==null||!"CrystalSpire".equals(crystal.getString("type"))
                ||!"ACTIVE".equals(me.getString("life"))||crystal.getInt("cell")<0
                ||own.charAt(crystal.getInt("cell"))!='1'||render.charAt(crystal.getInt("cell"))!='1'
                ||!mineAdjacent(me.getInt("cell"),crystal.getInt("cell"),w)))
            throw new IllegalArgumentException("private native crystal spire capability");
        if(geomancer>0&&(!pick||me==null||gnoll==null||!"GnollGeomancer".equals(gnoll.getString("type"))
                ||gnoll.getInt("shield")<=0||!"ACTIVE".equals(me.getString("life"))||gnoll.getInt("cell")<0
                ||own.charAt(gnoll.getInt("cell"))!='1'||render.charAt(gnoll.getInt("cell"))!='1'
                ||!mineAdjacent(me.getInt("cell"),gnoll.getInt("cell"),w)))
            throw new IllegalArgumentException("private native geomancer armor capability");
        java.util.HashSet<Integer> seen=new java.util.HashSet<>();
        for(int i=0;i<targets.size;i+=2){
            JsonValue at=targets.get(i),terrain=targets.get(i+1);
            if(!pick||me==null||!"ACTIVE".equals(me.getString("life"))||!at.isLong()||at.asLong()<0||at.asLong()>=w*h
                    ||!terrain.isLong()||terrain.asLong()!=terrain.asInt()||!CoopActorInputs.miningTerrain(terrain.asInt())||!seen.add(at.asInt())
                    ||f.get("terrain").getInt(at.asInt())!=terrain.asInt()||own.charAt(at.asInt())!='1'||render.charAt(at.asInt())!='1'
                    ||!mineAdjacent(me.getInt("cell"),at.asInt(),w))
                throw new IllegalArgumentException("private native mining cell");
        }
    }
    private static boolean mineAdjacent(int a,int b,int width){
        return a>=0&&b>=0&&a!=b&&Math.abs(a%width-b%width)<=1&&Math.abs(a/width-b/width)<=1;
    }
    private static int warInt(JsonValue v,String key,int low,int high){
        JsonValue n=v.get(key);
        if(n==null||!n.isLong()||n.asLong()<low||n.asLong()>high)throw new IllegalArgumentException("war "+key);
        return n.asInt();
    }
    private static String warString(JsonValue v,String key,int max){
        JsonValue s=v.get(key);
        if(s==null||!s.isString()||s.asString().length()>max)throw new IllegalArgumentException("war "+key);
        return s.asString();
    }
    private static boolean warBool(JsonValue v,String key){
        JsonValue b=v.get(key);if(b==null||!b.isBoolean())throw new IllegalArgumentException("war "+key);
        return b.asBoolean();
    }
    private static void validateWar(JsonValue p,int width,int height,java.util.Map<Integer,JsonValue> inventory,
                                    java.util.Set<Integer> ground,java.util.Set<Integer> plans,java.util.Set<Integer> staff){
        JsonValue war=p.get("war");if(war==null||!war.isObject()||war.size!=9)throw new IllegalArgumentException("war projection");
        int owner=warInt(war,"ownerId",0,Integer.MAX_VALUE),wave=warInt(war,"wave",0,3),wins=warInt(war,"wins",0,3);
        String phase=warString(war,"phase",24);boolean command=warBool(war,"command"),start=warBool(war,"start"),duel=warBool(war,"duel");
        boolean preparation=phase.equals("PREPARATION")||phase.equals("WAVE_BREAK");
        boolean commander=preparation||phase.equals("COMMAND");
        if(wins>wave||owner==0&&(!phase.isEmpty()||wave!=0||wins!=0||command||start||duel)
                ||owner>0&&(phase.isEmpty()||p.getInt("branch")!=com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerLevel.BRANCH)
                ||command&&!commander||start!= (command&&preparation)||duel&&!phase.equals("DUEL_READY")
                ||p.getBoolean("spectator")&&(command||start||duel))throw new IllegalArgumentException("war permission");
        if(owner>0)com.shatteredpixel.shatteredpixeldungeon.levels.towers.WarBattleRules.Phase.valueOf(phase);
        JsonValue units=war.get("units"),offers=war.get("offers");
        if(units==null||!units.isArray()||units.size>4||!commander&&units.size!=0
                ||offers==null||!offers.isArray()||offers.size>2048||p.getBoolean("spectator")&&offers.size!=0)
            throw new IllegalArgumentException("war menu bounds");
        java.util.Map<Integer,JsonValue> unitMap=new java.util.HashMap<>();
        String personal=p.getString("personalFov");
        for(JsonValue u:units){
            if(!u.isObject()||u.size!=10)throw new IllegalArgumentException("war unit");
            int id=warInt(u,"id",1,Integer.MAX_VALUE),cell=warInt(u,"cell",0,width*height-1),
                    max=warInt(u,"maxHp",1,Integer.MAX_VALUE),hp=warInt(u,"hp",1,max),
                    slots=warInt(u,"slots",0,15),occupied=warInt(u,"occupied",0,15),
                    goal=warInt(u,"orderCell",-1,width*height-1),target=warInt(u,"orderTarget",-1,Integer.MAX_VALUE);
            String role=warString(u,"role",24),order=warString(u,"order",16);
            if(id==owner||unitMap.put(id,u)!=null||personal.charAt(cell)!='1'||goal>=0&&personal.charAt(goal)!='1'
                    ||(occupied&~slots)!=0||target==0||!role.matches("WARRIOR|MAGE|ROGUE|HUNTRESS")
                    ||!order.matches("HOLD|ATTACK|WANDER"))throw new IllegalArgumentException("war unit projection");
            int nativeMask=0;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.WarEquipmentLoans.Slot loan:
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.WarEquipmentLoans.slots(
                            com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.valueOf(role)))nativeMask|=1<<loan.ordinal();
            if(nativeMask!=slots)throw new IllegalArgumentException("war slots");
            if(target>0){boolean visible=false;for(JsonValue e:p.get("entities"))if(e.getInt("id")==target&&personal.charAt(e.getInt("cell"))=='1')visible=true;
                if(!visible)throw new IllegalArgumentException("war hidden target");}
        }
        java.util.HashSet<Integer> handles=new java.util.HashSet<>();
        for(JsonValue o:offers){
            if(!o.isObject()||o.size!=8)throw new IllegalArgumentException("war offer");
            int handle=warInt(o,"handle",1,Integer.MAX_VALUE),unit=warInt(o,"unitId",0,Integer.MAX_VALUE),
                    item=warInt(o,"itemHandle",0,Integer.MAX_VALUE),quantity=warInt(o,"quantity",1,Integer.MAX_VALUE);
            warInt(o,"image",0,4095);String action=warString(o,"action",32),slot=warString(o,"slot",16);
            if(warString(o,"name",256).trim().isEmpty()||!handles.add(handle)||inventory.containsKey(handle)||ground.contains(handle)
                    ||plans.contains(handle)||staff.contains(handle))throw new IllegalArgumentException("war private handle");
            if(action.equals("WAR_CLAIM_RETURN")){
                if(unit!=0||item!=0||!slot.isEmpty()||command)throw new IllegalArgumentException("war escrow");
            }else{
                JsonValue u=unitMap.get(unit);
                if(!command||!preparation||u==null||slot.isEmpty())throw new IllegalArgumentException("war loan permission");
                int bit=1<<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.WarEquipmentLoans.Slot.valueOf(slot).ordinal();
                if((u.getInt("slots")&bit)==0)throw new IllegalArgumentException("war loan slot");
                if(action.equals("WAR_LEND")){
                    JsonValue i=inventory.get(item);
                    if(i==null||!i.getBoolean("curseKnown")||i.getBoolean("cursed")||i.get("knownType").isNull()
                            ||i.getInt("quantity")!=quantity||(u.getInt("occupied")&bit)!=0)
                        throw new IllegalArgumentException("war own item only");
                }else if(!action.equals("WAR_RETURN_LOAN")||item!=0||(u.getInt("occupied")&bit)==0)
                    throw new IllegalArgumentException("war return");
            }
        }
    }
    @Override public void close(){closed=true;wire.close();}
}
