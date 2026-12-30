package com.shatteredpixel.shatteredpixeldungeon.actors.blobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;

/** Track the exact contributors of the native diffusion step. A mixture
 * with environmental or differently owned effects is unproven, never
 * attributed to the wrong player. Native effects may read cur or off. */
public abstract class OwnedCloud extends OwnedFlame {
    private int[] nextCasters;

    @Override protected void evolve(){
        nextCasters=casters==null?null:new int[cur.length];
        super.evolve();
    }
    @Override protected void onDiffuse(int cell,int value,int mask){
        if(nextCasters==null||value<=0||mask==0)return;
        int w=Dungeon.level.width(),source=0;boolean seen=false;
        for(int i=0;i<5;i++)if((mask&(1<<i))!=0){
            int pos=i==0?cell:i==1?cell-1:i==2?cell+1:i==3?cell-w:cell+w;
            int id=casterAt(pos);
            if(!seen){source=id;seen=true;}
            else if(source!=id)return;
        }
        if(source!=0)nextCasters[cell]=source;
    }
    /** Proven source of the newly diffused off cell during evolve(). */
    protected final int nextCasterAt(int cell){
        return nextCasters==null||cell<0||cell>=nextCasters.length?0:nextCasters[cell];
    }
    @Override public boolean act(){
        nextCasters=null;
        boolean result=super.act();
        casters=nextCasters;
        nextCasters=null;
        return result;
    }
}
