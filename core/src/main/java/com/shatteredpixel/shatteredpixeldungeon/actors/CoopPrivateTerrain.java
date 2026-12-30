package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.Bundle;
import java.util.Arrays;
import java.util.BitSet;
import java.util.IdentityHashMap;
import java.util.Map;

/** Authority-only fog memory. Never seeds a private room from Level.visited or mapped,
 * which are native shared simulation data, nor reads unseen changed terrain. */
final class CoopPrivateTerrain {
    private static final class Memory {
        final int[][] tiles;
        final BitSet[] mapped={new BitSet(),new BitSet()};
        Memory(int length){
            tiles=new int[][]{new int[length],new int[length]};
            Arrays.fill(tiles[0],-1);Arrays.fill(tiles[1],-1);
        }
    }
    private final Map<Level,Memory> memories=new IdentityHashMap<>();
    private Memory memory(Level level){return memories.computeIfAbsent(level,l->new Memory(l.length()));}
    private static int knownTile(int tile){
        return tile==Terrain.SECRET_DOOR?Terrain.WALL:tile==Terrain.SECRET_TRAP?Terrain.EMPTY:tile;
    }
    void map(Level level,int slot,int cell){memory(level).mapped[slot].set(cell);}
    void observe(Level level,boolean[] first,boolean[] second){
        Memory m=memory(level);
        boolean[][] masks={first,second};
        for(int slot=0;slot<2;slot++){
            if(masks[slot]==null||masks[slot].length!=level.length())throw new IllegalStateException("Private FOV shape");
            for(int i=0;i<level.length();i++)if(masks[slot][i]||m.mapped[slot].get(i))
                m.tiles[slot][i]=knownTile(level.map[i]);
            m.mapped[slot].clear();
        }
    }
    int[] terrain(Level level,int slot){return memory(level).tiles[slot].clone();}
    Bundle checkpoint(Map<Integer,Level> visited){
        Bundle out=new Bundle();
        int[] keys=visited.keySet().stream().mapToInt(Integer::intValue).sorted().toArray();
        out.put("floors",keys);
        for(int key:keys){
            Memory m=memory(visited.get(key));
            if(!m.mapped[0].isEmpty()||!m.mapped[1].isEmpty())throw new IllegalStateException("Uncommitted mapping");
            Bundle pair=new Bundle();pair.put("first",m.tiles[0]);pair.put("second",m.tiles[1]);
            out.put("floor_"+key,pair);
        }
        return out;
    }
    void restore(Map<Integer,Level> visited,Bundle saved){
        if(saved==null||saved.isNull())throw new IllegalArgumentException("Missing private terrain");
        int[] keys=saved.getIntArray("floors");
        int[] expected=visited.keySet().stream().mapToInt(Integer::intValue).sorted().toArray();
        if(!Arrays.equals(keys,expected)||saved.getKeys().size()!=expected.length+1)
            throw new IllegalArgumentException("Invalid private terrain floor set");
        for(int key:keys){
            Level level=visited.get(key); Bundle pair=saved.getBundle("floor_"+key);
            if(pair==null||pair.isNull()||pair.getKeys().size()!=2)throw new IllegalArgumentException("Invalid private terrain pair");
            Memory m=memory(level);
            for(int slot=0;slot<2;slot++){
                int[] tiles=pair.getIntArray(slot==0?"first":"second");
                if(tiles==null||tiles.length!=level.length())throw new IllegalArgumentException("Invalid private terrain length");
                for(int tile:tiles)if(tile< -1||tile>=Terrain.flags.length||tile==Terrain.SECRET_DOOR||tile==Terrain.SECRET_TRAP)
                    throw new IllegalArgumentException("Invalid private terrain tile");
                System.arraycopy(tiles,0,m.tiles[slot],0,tiles.length);
            }
        }
    }
}
