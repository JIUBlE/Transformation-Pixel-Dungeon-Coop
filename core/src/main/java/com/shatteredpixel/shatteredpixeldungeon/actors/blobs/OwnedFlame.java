package com.shatteredpixel.shatteredpixeldungeon.actors.blobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChaosMagicFury;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.watabou.utils.Bundle;

/** Shared provenance only; each native flame retains its own spread, damage and terrain rules. */
abstract class OwnedFlame extends Blob {
    // Positive IDs prove the original seat, negative IDs prove an actual
    // native deferred Fury monster, zero is environment/mixed/unproven.
    protected int[] casters;

    protected final int casterAt(int cell){
        return casters==null||cell<0||cell>=casters.length?0:casters[cell];
    }

    protected static Hero owner(int casterId){
        CoopParty party=CoopParty.active();
        if(party!=null&&casterId>0)for(Hero hero:party.heroes())
            if(hero.id()==casterId)return hero;
        return null;
    }

    public final Hero provenOwnerAt(int cell){
        return volume>0&&cur!=null&&cell>=0&&cell<cur.length&&cur[cell]>0?owner(casterAt(cell)):null;
    }

    protected static Char source(int token,Char victim){
        if(token>=0)return owner(token);
        CoopParty party=CoopParty.active();
        if(party==null||token==Integer.MIN_VALUE)return null;
        Char actor=Actor.findCharById(-token);
        // A later conversion cannot transfer historical monster provenance
        // to a hero who did not own the original native event.
        return actor!=null&&!(actor instanceof Hero)&&actor.isAlive()
                &&(actor==victim||!party.contains(CoopParty.summonOwner(actor)))?actor:null;
    }
    public final Char provenSourceAt(int cell,Char victim){
        return volume>0&&cur!=null&&cell>=0&&cell<cur.length&&cur[cell]>0?source(casterAt(cell),victim):null;
    }

    protected static <T extends OwnedFlame> T seedFury(int cell,int amount,Class<T> type,Char caster){
        CoopParty party=CoopParty.active();
        if(party==null||!ChaosMagicFury.resolvingFor(caster)||caster.id()<=0
                ||type!=ToxicGas.class&&type!=ParalyticGas.class&&type!=ConfusionGas.class&&type!=Fire.class&&type!=Freezing.class)
            throw new IllegalStateException("Invalid native Fury blob source");
        Char origin=party.combatStats().originFor(null,caster);
        int token=party.contains(origin)?origin.id():origin!=null&&!(origin instanceof Hero)&&origin.id()>0?-origin.id():0;
        return seedToken(cell,amount,type,token);
    }

    protected static <T extends OwnedFlame> T seedFuryCold(int cell,int amount,Class<T> type,Freezing cold){
        if(cold==null||type!=ToxicGas.class&&type!=ParalyticGas.class&&type!=ConfusionGas.class&&type!=Fire.class)
            throw new IllegalStateException("Invalid native cold-derived hazard source");
        return seedToken(cell,amount,type,cold.furyColdDeliveryToken());
    }

    protected static <T extends OwnedFlame> T seedOwned(int cell,int amount,Class<T> type,Char caster){
        CoopParty party=CoopParty.active();
        return seedToken(cell,amount,type,party!=null&&party.contains(caster)?caster.id():0);
    }
    protected static <T extends OwnedFlame> T seedToken(int cell,int amount,Class<T> type,int token){
        Level level=Dungeon.level;
        OwnedFlame old=type.cast(level.blobs.get(type));
        boolean occupied=old!=null&&old.cur!=null&&old.cur[cell]>0;
        int previous=occupied?old.casterAt(cell):0;
        T flame=Blob.seed(cell,amount,type,level);
        if(amount>0&&token!=0&&(!occupied||previous==token)){
            if(flame.casters==null)flame.casters=new int[level.length()];
            flame.casters[cell]=token;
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
        int detected=0,w=Dungeon.level.width();boolean seen=false;
        for(int n:new int[]{cell-1,cell+1,cell-w,cell+w})if(cur[n]>0){
            int source=casterAt(n);
            if(!seen){detected=source;seen=true;}
            else if(detected!=source)return 0;
        }
        return detected;
    }
}
