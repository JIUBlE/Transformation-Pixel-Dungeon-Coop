package com.shatteredpixel.shatteredpixeldungeon.actors;

import java.util.HashSet;
import java.util.Set;
import com.watabou.utils.Bundle;

/** Room-owned currency and idempotent final-Boss-death receipts. */
public final class CoopResurrectionLedger {
    private final Set<String> awarded = new HashSet<>();
    private int seals;
    public int seals() { return seals; }
    boolean registerBoss(int depth, int branch, int actorId) {
        return awarded.add(depth + ":" + branch + ":" + actorId);
    }
    boolean defeatedAt(int depth,int branch){
        String prefix=depth+":"+branch+":";
        for(String receipt:awarded)if(receipt.startsWith(prefix))return true;
        return false;
    }
    void collect(int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("quantity");
        seals = Math.addExact(seals, quantity);
    }
    void redeem() {
        if (seals <= 0) throw new IllegalStateException("Missing seal");
        seals--;
    }
    Bundle checkpoint(){
        Bundle b=new Bundle();b.put("seals",seals);
        String[] receipts=awarded.toArray(new String[0]);java.util.Arrays.sort(receipts);b.put("awarded",receipts);return b;
    }
    void restoreCheckpoint(Bundle b){
        int count=b.getInt("seals");String[] receipts=b.getStringArray("awarded");
        if(count<0||receipts==null)throw new IllegalArgumentException("Invalid ash ledger");
        awarded.clear();
        for(String receipt:receipts)if(receipt==null||!receipt.matches("[0-9]+:[0-9]+:[0-9]+")||!awarded.add(receipt))
            throw new IllegalArgumentException("Invalid boss receipt");
        seals=count;
    }
    /** Growth per dungeon depth, rounded upward to 50 gold. */
    public static int priceAt(int depth) {
        double raw = 500d * Math.pow(1.075d, Math.max(0d, (double)depth - 6d));
        return (int)Math.min(2_147_483_600d, 50d * Math.ceil(raw / 50d));
    }
}
