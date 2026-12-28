package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.watabou.utils.Bundle;
import org.junit.Test;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

public final class CoopBlobExtentRegressionTest {
    @Test public void retainedBlobsDoNotRequireTheActiveFloor(){
        Level previous=Dungeon.level;
        try{
            Dungeon.level=null;
            for(int extent:new int[]{31,3596}){
                Blob original=new Blob();
                original.cur=new int[extent];
                original.cur[1]=2;
                original.cur[extent-1]=5;
                original.volume=7;
                Bundle saved=new Bundle();
                original.storeInBundle(saved);
                Blob restored=new Blob();
                restored.restoreFromBundle(saved);
                assertEquals(7,restored.volume);
                assertArrayEquals(original.cur,restored.cur);
            }
        }finally{Dungeon.level=previous;}
    }
}
