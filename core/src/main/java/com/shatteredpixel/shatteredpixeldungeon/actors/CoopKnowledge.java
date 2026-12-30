package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.watabou.utils.Bundle;

import java.util.LinkedHashSet;
import java.util.function.Supplier;

/**
 * Room-owned type discovery in hardcore. Native labels and exact physical item
 * identification remain unchanged; normal rooms continue using the native
 * globally shared handlers. A projection or action may select a seat only on the
 * authoritative thread. Never serialize a contextual reader or owner capability.
 */
public final class CoopKnowledge {
    private static final int VERSION = 1;
    private static final ThreadLocal<Scope> context = new ThreadLocal<>();
    private final boolean hardcore;
    private final LinkedHashSet<String> first = new LinkedHashSet<>();
    private final LinkedHashSet<String> second = new LinkedHashSet<>();

    public CoopKnowledge(boolean hardcore) { this.hardcore=hardcore; }
    public boolean hardcore(){return hardcore;}

    /** Nestable, non-transferable scope for startup, actions and frame projection. */
    public final class Scope implements AutoCloseable {
        private final int seat;
        private final Scope previous;
        private boolean closed;
        private Scope(int seat) {
            if(seat < -1 || seat > 1) throw new IllegalArgumentException("Knowledge seat");
            this.seat=seat;
            previous=context.get();
            context.set(this);
        }
        private CoopKnowledge room(){return CoopKnowledge.this;}
        @Override public void close() {
            if(closed || context.get()!=this) throw new IllegalStateException("Unbalanced knowledge scope");
            closed=true;
            if(previous==null)context.remove();else context.set(previous);
        }
    }

    /** Seat -1 selects no reader; never fall back to the team union in hardcore. */
    public Scope seat(int seat){return new Scope(seat);}
    public <T> T withSeat(int seat,Supplier<T> action){
        try(Scope ignored=seat(seat)){return action.get();}
    }
    public void runAs(int seat,Runnable action){
        try(Scope ignored=seat(seat)){action.run();}
    }

    private static CoopKnowledge active() {
        Scope scope=context.get();
        if(scope!=null)return scope.room();
        CoopParty party=CoopParty.active();
        return party==null?null:party.knowledge();
    }

    private static int reader(CoopKnowledge room,Item item,boolean mutation){
        Scope scope=context.get();
        CoopParty party=CoopParty.active();
        // A real physical item's own explicit identification is credited to its
        // actual owner even when a different actor caused the event.
        if(mutation&&item!=null&&party!=null&&party.knowledge()==room){
            Hero owner=party.ownerOf(item);
            if(owner!=null)return party.slotOf(owner);
        }
        if(scope!=null)return scope.seat;
        if(party!=null&&party.knowledge()==room){
            for(Hero hero:party.heroes())if(Actor.isCurrentActor(hero))return party.slotOf(hero);
            if(item!=null){
                Hero owner=party.ownerOf(item);
                if(owner!=null)return party.slotOf(owner);
            }
        }
        return -1;
    }

    private LinkedHashSet<String> set(int seat){return seat==0?first:seat==1?second:null;}
    /**
     * The fallback is the unchanged native shared answer (also the saved legacy
     * union). It is NEVER used as a reader's answer in a hardcore room.
     */
    public static boolean known(Class<?> type,Item item,boolean shared){
        CoopKnowledge room=active();
        if(room==null||!room.hardcore)return shared;
        LinkedHashSet<String> known=room.set(reader(room,item,false));
        return type!=null&&known!=null&&known.contains(type.getName());
    }
    /** Return whether the native union may record this genuine learned type. */
    public static boolean learn(Class<?> type,Item item){
        CoopKnowledge room=active();
        if(room==null||!room.hardcore)return true;
        LinkedHashSet<String> known=room.set(reader(room,item,true));
        if(type==null||known==null||!validTypes().contains(type.getName()))return false;
        known.add(type.getName());
        return true;
    }
    public static boolean personal(){CoopKnowledge room=active();return room!=null&&room.hardcore;}

    private static LinkedHashSet<String> validTypes(){
        LinkedHashSet<String> result=new LinkedHashSet<>();
        for(Class<?> type:Generator.Category.POTION.classes)result.add(type.getName());
        for(Class<?> type:Generator.Category.SCROLL.classes)result.add(type.getName());
        for(Class<?> type:Generator.Category.RING.classes)result.add(type.getName());
        for(Class<?> type:Wand.randomModeWandClasses())result.add(type.getName());
        return result;
    }

    public Bundle checkpoint(){
        Bundle b=new Bundle();
        b.put("version",VERSION);b.put("hardcore",hardcore);
        b.put("seat_0",first.toArray(new String[0]));
        b.put("seat_1",second.toArray(new String[0]));
        return b;
    }
    /** Absence is permitted only for genuine legacy normal saves. */
    public static CoopKnowledge restore(boolean hardcore,Bundle saved){
        CoopKnowledge room=new CoopKnowledge(hardcore);
        if(saved==null){
            if(hardcore)throw new IllegalArgumentException("Missing hardcore discovery state");
            return room;
        }
        Integer version=saved.getTyped("version",Integer.class);
        Boolean mode=saved.getTyped("hardcore",Boolean.class);
        if(version==null||version!=VERSION||mode==null||mode!=hardcore
                ||!saved.contains("seat_0")||!saved.contains("seat_1"))
            throw new IllegalArgumentException("Invalid discovery state");
        String[] a=saved.getStringArray("seat_0"),b=saved.getStringArray("seat_1");
        if(a==null||b==null)throw new IllegalArgumentException("Missing discovery entries");
        LinkedHashSet<String> valid=validTypes();
        for(int seat=0;seat<2;seat++){
            String[] entries=seat==0?a:b;
            if(entries.length>valid.size()||(!hardcore&&entries.length!=0))
                throw new IllegalArgumentException("Invalid discovery count");
            for(String type:entries)if(type==null||!valid.contains(type)||!room.set(seat).add(type))
                throw new IllegalArgumentException("Invalid discovery type");
        }
        return room;
    }
}
