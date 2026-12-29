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
        pickupPlans();
        System.out.println("PASS exact contextual pickup: identity, seat, visibility, stream, floor, epoch, container and shared priority");
        System.out.println("PASS native map projection: known path, unknown/trap/wall rejection, door, current cell");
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
    private static void require(boolean ok,String label){if(!ok)throw new AssertionError(label);}
}
