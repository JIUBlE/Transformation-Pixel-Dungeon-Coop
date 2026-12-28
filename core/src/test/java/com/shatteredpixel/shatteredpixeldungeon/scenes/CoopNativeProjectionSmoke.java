package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import java.util.Arrays;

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
        System.out.println("PASS native map projection: known path, unknown/trap/wall rejection, door, current cell");
    }
    private static void require(boolean ok,String label){if(!ok)throw new AssertionError(label);}
}
