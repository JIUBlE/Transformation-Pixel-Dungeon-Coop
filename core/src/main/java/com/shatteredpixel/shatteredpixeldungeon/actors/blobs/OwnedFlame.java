package com.shatteredpixel.shatteredpixeldungeon.actors.blobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.watabou.utils.Bundle;

/** Shared provenance only; each native flame retains its own spread, damage and terrain rules. */
abstract class OwnedFlame extends Blob {
    // Zero is ordinary, mixed or otherwise unproven fire, never the primary player.
    protected int[] casters;

    protected final int casterAt(int cell){
        return casters==null||cell<0||cell>=casters.length?0:casters[cell];
    }

    protected static Hero owner(int casterId){
        CoopParty party=CoopParty.active();
        Actor actor=casterId>0?Actor.findById(casterId):null;
        return party!=null&&actor instanceof Hero&&party.contains((Hero)actor)?(Hero)actor:null;
    }

    public final Hero provenOwnerAt(int cell){
        return volume>0&&cur!=null&&cell>=0&&cell<cur.length&&cur[cell]>0?owner(casterAt(cell)):null;
    }

    protected static <T extends OwnedFlame> T seedOwned(int cell,int amount,Class<T> type,Char caster){
        Level level=Dungeon.level;
        OwnedFlame old=type.cast(level.blobs.get(type));
        boolean occupied=old!=null&&old.cur!=null&&old.cur[cell]>0;
        int previous=occupied?old.casterAt(cell):0;
        CoopParty party=CoopParty.active();
        int id=party!=null&&party.contains(caster)?caster.id():0;
        T flame=Blob.seed(cell,amount,type,level);
        if(amount>0&&id>0&&(!occupied||previous==id)){
            if(flame.casters==null)flame.casters=new int[level.length()];
            flame.casters[cell]=id;
        }
        return flame;
    }

    @Override public void seed(Level level,int cell,int amount){
        super.seed(level,cell,amount);
        if(amount>0&&casters!=null)casters[cell]=0;
    }
    @Override public void clear(int cell){
        if(casters!=null&&cell>=0&&cell<casters.length)casters[cell]=0;
        super.clear(cell);
    }
    @Override public void fullyClear(){
        super.fullyClear();
        casters=null;
    }
    @Override public void storeInBundle(Bundle b){
        super.storeInBundle(b);
        // Same stored key as previous native ordinary-fire checkpoints.
        if(volume>0&&casters!=null)b.put("fire_casters",casters);
    }
    @Override public void restoreFromBundle(Bundle b){
        super.restoreFromBundle(b);
        casters=b.contains("fire_casters")?b.getIntArray("fire_casters"):null;
        if(casters!=null&&(cur==null||casters.length!=cur.length))casters=null;
    }
    protected final int spreadCaster(int cell){
        if(casters==null)return 0;
        int detected=-1,w=Dungeon.level.width();
        for(int n:new int[]{cell-1,cell+1,cell-w,cell+w})if(cur[n]>0){
            int source=casterAt(n);
            if(detected==-1)detected=source;
            else if(detected!=source)return 0;
        }
        return Math.max(0,detected);
    }
}
