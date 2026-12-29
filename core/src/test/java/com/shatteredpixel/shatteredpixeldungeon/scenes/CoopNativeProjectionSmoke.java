package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import java.util.Arrays;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.object;

/** Pure path projection checks; does not instantiate a GL scene. */
public final class CoopNativeProjectionSmoke {
    public static void main(String[] args){
        int w=5,h=5;int[] terrain=new int[w*h];Arrays.fill(terrain,-1);
        terrain[6]=Terrain.EMPTY;terrain[7]=Terrain.EMPTY;terrain[8]=Terrain.EMPTY;
        terrain[12]=Terrain.TRAP;terrain[13]=Terrain.EMPTY;
        require(CoopNativeScene.nextStep(terrain,w,h,6,8)==7,"known floor");
        require(CoopNativeScene.nextStep(terrain,w,h,6,18)==-1,"unknown destination");
        require(CoopNativeScene.nextStep(terrain,w,h,6,12)==-1,"avoid trap auto path");
        terrain[7]=Terrain.WALL;
        require(CoopNativeScene.nextStep(terrain,w,h,6,8)==-1,"no crossing wall or unknown");
        terrain[7]=Terrain.DOOR;
        require(CoopNativeScene.nextStep(terrain,w,h,6,8)==7,"known openable door");
        require(CoopNativeScene.nextStep(terrain,w,h,6,6)==-1,"already there");
        int[] danger=terrain.clone();
        CoopNativeScene.applyPathHazards(danger,new int[]{7,1<<27},6);
        require(CoopNativeScene.nextStep(danger,w,h,6,8)==-1,"avoid disclosed permanent fire heat");
        danger=terrain.clone();
        CoopNativeScene.applyPathHazards(danger,new int[]{7,1<<26},6);
        require(CoopNativeScene.nextStep(danger,w,h,6,8)==-1,"avoid impassable fire wall");
        danger=terrain.clone();
        CoopNativeScene.applyPathHazards(danger,new int[]{6,1<<23,7,1<<15},6);
        require(CoopNativeScene.nextStep(danger,w,h,6,8)==7,"source can escape; Huntress plant is not dangerous");
        danger=terrain.clone();
        CoopNativeScene.applyPathHazards(danger,new int[]{8,1<<23},6);
        require(CoopNativeScene.nextStep(danger,w,h,6,8)==-1,"auto path will not target a disclosed boss warning");
        JsonValue icons=object("icons",new int[]{1,2,3,4,5,6,7,8,9,10,11,12,13}).get("icons");
        require(CoopNativeScene.buffIconAt(icons,31,15)==1&&CoopNativeScene.buffIconAt(icons,39,15)==2
                &&CoopNativeScene.buffIconAt(icons,31,23)==7&&CoopNativeScene.buffIconAt(icons,78,30)==12,"actual HUD two-row buff hit targets");
        require(CoopNativeScene.buffIconAt(icons,79,15)==-1&&CoopNativeScene.buffIconAt(icons,31,31)==-1
                &&CoopNativeScene.buffIconAt(icons,30,15)==-1&&CoopNativeScene.buffIconAt(null,31,15)==-1,"bounds, overflow and no frame");
        rescueHud();
        followHud();
        pickupPlans();
        contextPlans();
        championSwap();
        System.out.println("PASS safe contextual approach: nearest reachable neighbour, exact chest/lock identity, stale state and explicit stair vote boundary");
        System.out.println("PASS exact contextual pickup: identity, seat, visibility, stream, floor, epoch, container and shared priority");
        System.out.println("PASS native map projection: known path, unknown/trap/wall rejection, door, current cell");
    }
    static void followHud(){
        JsonValue f=object("mode","EXPLORATION","paused",false,"entities",Arrays.asList(
                object("slot",0,"life","ACTIVE","following",false),
                object("slot",1,"life","ACTIVE","following",false)));
        require(CoopNativeScene.followBlockReason(f,0).isEmpty(),"manual leader can be followed");
        f.get("entities").get(1).get("following").set(true);
        require(CoopNativeScene.followBlockReason(f,0).contains("带路"),"mutual follow clearly blocked");
        f.get("entities").get(1).get("following").set(false);
        f.get("mode").set("COMBAT");
        require(CoopNativeScene.followBlockReason(f,0).contains("战斗"),"no automatic combat follow");
        f.get("mode").set("EXPLORATION");
        f.get("entities").get(1).get("life").set("DOWNED");
        require(!CoopNativeScene.followBlockReason(f,0).isEmpty(),"downed is not follow leader");
        System.out.println("PASS follow HUD refuses mutual follow, combat and incapacitated leader");
    }
    static void rescueHud(){
        JsonValue f=object("stream","s","floorGeneration",2,"inputEpoch",3,"width",10,"paused",false,
                "rescueEligibility","READY","entities",Arrays.asList(
                        object("slot",0,"id",10,"cell",22,"life","ACTIVE"),
                        object("slot",1,"id",20,"cell",55,"life","DOWNED","bleedoutDeadline",14f)),
                "inventory",Arrays.asList(object("knownType","PotionOfHealing","quantity",2),
                        object("knownType",null,"quantity",7),object("knownType","PotionOfStrength","quantity",1)));
        require("东南 · 距 3 格".equals(CoopNativeScene.partnerDirection(f,0)),"disclosed teammate direction and geometric distance");
        require(CoopNativeScene.partnerDirection(f,1).isEmpty(),"downed player does not get active movement hint");
        require(CoopNativeScene.knownHealingStock(f)==2,"count only own known healing; no unknown class inference");
        require(CoopNativeScene.sameRescue(f,0,"s",2,3,20,14f),"live rescue confirmation");
        require(!CoopNativeScene.sameRescue(f,0,"old",2,3,20,14f)
                &&!CoopNativeScene.sameRescue(f,0,"s",1,3,20,14f)
                &&!CoopNativeScene.sameRescue(f,0,"s",2,2,20,14f)
                &&!CoopNativeScene.sameRescue(f,0,"s",2,3,99,14f)
                &&!CoopNativeScene.sameRescue(f,0,"s",2,3,20,13f),"no old stream/floor/epoch/actor/downing");
        f.get("paused").set(true);
        require(!CoopNativeScene.sameRescue(f,0,"s",2,3,20,14f),"disconnect or pause closes old rescue");
        f.get("paused").set(false);f.get("rescueEligibility").set("NO_KNOWN_HEALING");
        require(!CoopNativeScene.sameRescue(f,0,"s",2,3,20,14f)&&"缺已鉴定治疗药剂".equals(CoopNativeScene.rescueReason("NO_KNOWN_HEALING")),"explicit native blocked reason");
        f.get("rescueEligibility").set("READY");f.get("entities").get(1).get("life").set("LOST");
        require(CoopNativeScene.partnerDirection(f,0).isEmpty()&&!CoopNativeScene.sameRescue(f,0,"s",2,3,20,14f),"no stale direction or rescue on lost ally");
        System.out.println("PASS owner-known rescue stock, public direction, blocked reason, exact downing confirmation");
    }
    static JsonValue groundFrame(String stream,long floor,long epoch,String personal,String render,String type,
                                 int ordinary,int permissions,int ash,int gold,int key){
        return object("stream",stream,"floorGeneration",floor,"inputEpoch",epoch,"personalFov",personal,"renderFov",render,
                "heaps",Arrays.asList(object("cell",7,"type",type,"itemHandle",ordinary,"pickupSlotMask",permissions,
                        "ashHandle",ash,"goldHandle",gold,"keyHandle",key)));
    }
    static void pickupPlans(){
        String visible="111111111",hidden="111111101";
        JsonValue f=groundFrame("s",1,2,visible,visible,"HEAP",17,1,-1,-1,-1);
        CoopNativeScene.GroundPickup p=CoopNativeScene.GroundPickup.select(f,0,7);
        require(p!=null&&p.kind==Kind.PICKUP_ITEM&&p.handle==17&&p.matches(f,0),"exact ordinary object");
        require(CoopNativeScene.GroundPickup.select(f,1,7)==null,"seat permission");
        require(!p.matches(groundFrame("s",1,2,hidden,visible,"HEAP",17,1,-1,-1,-1),0),"personal FOV");
        require(!p.matches(groundFrame("s",1,2,visible,hidden,"HEAP",17,1,-1,-1,-1),0),"render FOV");
        require(!p.matches(groundFrame("s",1,2,visible,visible,"HEAP",18,1,-1,-1,-1),0),"replaced object");
        require(!p.matches(groundFrame("s",1,2,visible,visible,"HEAP",-1,0,-1,-1,-1),0),"removed object");
        require(!p.matches(groundFrame("s",1,2,visible,visible,"CHEST",17,1,-1,-1,-1),0),"closed chest");
        require(!p.matches(groundFrame("new",1,2,visible,visible,"HEAP",17,1,-1,-1,-1),0),"new stream");
        require(!p.matches(groundFrame("s",2,2,visible,visible,"HEAP",17,1,-1,-1,-1),0),"new floor");
        require(!p.matches(groundFrame("s",1,3,visible,visible,"HEAP",17,1,-1,-1,-1),0),"new input epoch");
        f=groundFrame("s",1,2,visible,visible,"HEAP",17,3,21,22,23);
        p=CoopNativeScene.GroundPickup.select(f,1,7);
        require(p.kind==Kind.PICKUP_ASH&&p.handle==21,"ash priority");
        require(!p.matches(groundFrame("s",1,2,visible,visible,"HEAP",17,3,-1,22,23),1),"do not substitute gold for ash");
        p=CoopNativeScene.GroundPickup.select(groundFrame("s",1,2,visible,visible,"HEAP",17,3,-1,22,23),0,7);
        require(p.kind==Kind.PICKUP_GOLD&&p.handle==22,"gold priority");
        p=CoopNativeScene.GroundPickup.select(groundFrame("s",1,2,visible,visible,"HEAP",17,3,-1,-1,23),0,7);
        require(p.kind==Kind.PICKUP_KEY&&p.handle==23,"key priority");
    }
    static JsonValue contextFrame(String stream,long floor,long epoch,String personal,String render,int tile,String type,int handle,int keys){
        int[] terrain=new int[25];Arrays.fill(terrain,Terrain.EMPTY);terrain[9]=tile;
        return object("stream",stream,"floorGeneration",floor,"inputEpoch",epoch,"personalFov",personal,"renderFov",render,
                "terrain",terrain,"goldenKeys",keys,"crystalKeys",keys,"ironKeys",keys,"wornKeys",keys,
                "heaps",Arrays.asList(object("cell",9,"type",type,"containerHandle",handle)));
    }
    static void contextPlans(){
        String visible="1111111111111111111111111",hidden="1111111110111111111111111";
        JsonValue f=contextFrame("s",2,3,visible,visible,Terrain.EMPTY,"LOCKED_CHEST",32,1);
        CoopNativeScene.ContextApproach p=CoopNativeScene.ContextApproach.select(f,9);
        require(p!=null&&p.type==CoopNativeScene.ContextApproach.Type.CHEST&&p.identity==32&&p.matches(f)&&p.hasKey(f),"exact locked chest");
        require(!p.matches(contextFrame("s",2,3,visible,visible,Terrain.EMPTY,"LOCKED_CHEST",33,1)),"same-looking replacement rejected");
        require(!p.matches(contextFrame("s",2,3,visible,visible,Terrain.EMPTY,"HEAP",-1,1)),"already opened");
        require(!p.matches(contextFrame("s",2,3,hidden,visible,Terrain.EMPTY,"LOCKED_CHEST",32,1)),"not personally visible");
        require(!p.matches(contextFrame("s",2,4,visible,visible,Terrain.EMPTY,"LOCKED_CHEST",32,1)),"changed epoch");
        require(!p.hasKey(contextFrame("s",2,3,visible,visible,Terrain.EMPTY,"LOCKED_CHEST",32,0)),"partner used last key");
        p=CoopNativeScene.ContextApproach.select(contextFrame("s",2,3,visible,visible,Terrain.LOCKED_DOOR,"HEAP",-1,1),9);
        require(p!=null&&p.type==CoopNativeScene.ContextApproach.Type.LOCK&&p.identity==Terrain.LOCKED_DOOR,"expected locked tile");
        require(!p.matches(contextFrame("s",2,3,visible,visible,Terrain.CRYSTAL_DOOR,"HEAP",-1,1)),"different lock");
        p=CoopNativeScene.ContextApproach.select(contextFrame("s",2,3,hidden,hidden,Terrain.EXIT,"HEAP",-1,0),9);
        require(p!=null&&p.type==CoopNativeScene.ContextApproach.Type.STAIR&&p.hasKey(f),"remembered stair only requests approach");
        JsonValue onStair=contextFrame("s",2,3,visible,visible,Terrain.EXIT,"CHEST",35,0);
        require(CoopNativeScene.ContextApproach.select(onStair,9).type==CoopNativeScene.ContextApproach.Type.CHEST
                &&CoopNativeScene.ContextApproach.stairAt(onStair,9).type==CoopNativeScene.ContextApproach.Type.STAIR,
                "a container on a stair remains accessible and stair confirmation remains explicit");
        int[] t=new int[25];Arrays.fill(t,-1);t[6]=t[7]=t[8]=Terrain.EMPTY;t[9]=Terrain.LOCKED_DOOR;
        require(CoopNativeScene.nextStepAdjacent(t,5,5,6,9)==7,"walk toward blocked lock");
        t[7]=Terrain.TRAP;require(CoopNativeScene.nextStepAdjacent(t,5,5,6,9)==-1,"no automatic walk through hazard");
        t[7]=Terrain.SECRET_TRAP;require(CoopNativeScene.nextStepAdjacent(t,5,5,6,9)==-1,"disclosed secret trap cannot be auto stepped");
        t[11]=t[12]=t[13]=Terrain.EMPTY;require(CoopNativeScene.nextStepAdjacent(t,5,5,6,9)==12,"safe alternative path");
        require(CoopNativeScene.nextStepAdjacent(t,5,5,8,9)==-1,"already at interaction boundary");
    }
    static JsonValue championFrame(int slot,int main,int off,boolean allowed,boolean paused,boolean stasis){
        java.util.ArrayList<JsonValue> inv=new java.util.ArrayList<>();
        if(main>0)inv.add(object("equippedSlot",1,"equipped",true,"handle",main,"image",61,"championSwapAllowed",allowed));
        if(off>0)inv.add(object("equippedSlot",2,"equipped",true,"handle",off,"image",63,"championSwapAllowed",allowed));
        inv.add(object("equippedSlot",0,"equipped",false,"handle",900,"image",66,"championSwapAllowed",false));
        return object("slot",slot,"subclass","CHAMPION","spectator",false,"partyWon",false,"partyFailed",false,
                "paused",paused,"pendingScrollToken",0,"dueSlot",slot,"stream","swap-room","floorGeneration",1,"inputEpoch",2,
                "inventory",inv,"entities",Arrays.asList(
                    object("slot",0,"life","ACTIVE","buffs",slot==0&&stasis?Arrays.asList("timeStasis"):java.util.Collections.emptyList()),
                    object("slot",1,"life","ACTIVE","buffs",slot==1&&stasis?Arrays.asList("timeStasis"):java.util.Collections.emptyList())));
    }
    static void championSwap(){
        for(int seat=0;seat<2;seat++){
            JsonValue f=championFrame(seat,41,52,true,false,false);
            CoopNativeScene.ChampionSwapPlan plan=CoopNativeScene.ChampionSwapPlan.select(f,seat);
            require(plan!=null&&plan.primary==41&&plan.secondary==52&&plan.primaryImage==61&&plan.secondaryImage==63
                    &&plan.canSubmit(f,seat),"original two physical weapon icons and exact action handles");
            require(CoopNativeScene.ChampionSwapPlan.select(f,1-seat)==null,"private seat bound");
            f.get("dueSlot").set((long)(1-seat),null);
            require(plan.matches(f,seat)&&!plan.canSubmit(f,seat),"visible projection while waiting, button not actionable");
            f.get("dueSlot").set((long)(seat),null);f.get("paused").set(true);
            require(!plan.canSubmit(f,seat),"disconnection pause disables shortcut");
            f.get("paused").set(false);f.get("pendingScrollToken").set((long)(7),null);
            require(!plan.canSubmit(f,seat),"private pending selection disables shortcut");
            f.get("pendingScrollToken").set((long)(0),null);f.get("stream").set("new");
            require(!plan.matches(f,seat),"held pointer cannot act on a new stream");
            f.get("stream").set("swap-room");f.get("floorGeneration").set((long)(2),null);
            require(!plan.matches(f,seat),"held pointer cannot act on a new floor");
            f.get("floorGeneration").set((long)(1),null);f.get("inputEpoch").set((long)(3),null);
            require(!plan.matches(f,seat),"held pointer cannot act on changed input epoch");
            require(!plan.matches(championFrame(seat,52,41,true,false,false),seat)
                    &&!plan.matches(championFrame(seat,55,52,true,false,false),seat),"held pointer cannot change the depicted physical pair");
            require(CoopNativeScene.ChampionSwapPlan.select(championFrame(seat,41,52,false,false,false),seat)==null
                    &&CoopNativeScene.ChampionSwapPlan.select(championFrame(seat,41,52,true,false,true),seat)==null
                    &&CoopNativeScene.ChampionSwapPlan.select(championFrame(seat,0,0,true,false,false),seat)==null
                    &&CoopNativeScene.ChampionSwapPlan.select(championFrame(seat,41,41,true,false,false),seat)==null,"no blocked, stasis, empty or forged duplicate pair");
            f=championFrame(seat,41,0,true,false,false);plan=CoopNativeScene.ChampionSwapPlan.select(f,seat);
            require(plan.primary==41&&plan.secondary==0&&plan.secondaryImage==-1,"empty offhand projected as original swap icon, not item");
            f=championFrame(seat,0,52,true,false,false);plan=CoopNativeScene.ChampionSwapPlan.select(f,seat);
            require(plan.primary==0&&plan.primaryImage==-1&&plan.secondary==52,"empty primary and actual offhand retain zero sentinel");
            f.get("subclass").set("NONE");
            require(CoopNativeScene.ChampionSwapPlan.select(f,seat)==null,"no shortcut outside Champion");
        }
        int size=com.shatteredpixel.shatteredpixeldungeon.ui.Tag.SIZE;
        require(Arrays.equals(CoopNativeScene.championSwapBounds(300,220,52,28,false),new int[]{300-size,192-size,size,size})
                &&Arrays.equals(CoopNativeScene.championSwapBounds(144,208,70,52,true),new int[]{0,156-size,size,size})
                &&CoopNativeScene.championSwapBounds(144,120,70,52,false)==null,
                "original side tag lies above toolbar, respects flip and does not overlap HUD in small viewport");
        System.out.println("PASS Champion original action tag projection: private icons and handles, stale hold, timing, empty slots and compact layout");
    }
    private static void require(boolean ok,String label){if(!ok)throw new AssertionError(label);}
}
