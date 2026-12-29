package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith;
import com.shatteredpixel.shatteredpixeldungeon.items.*;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.*;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import java.nio.file.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopFirstShopSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopDartSearchSmoke.*;

/** Authority-only native containers; contents are fixture items but opening,
 * key consumption, damage/spawns, revealing and pickup use original actions. */
public final class CoopContainerSmoke {
    static int emptyAdjacent(CoopGeneratedRun r,Hero h){
        for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
            int c=h.pos+dy*r.floor.width()+dx;
            if(c!=h.pos&&r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.pit[c]
                    &&r.floor.traps.get(c)==null&&r.floor.heaps.get(c)==null&&Actor.findChar(c)==null)return c;
        }
        // Explicit fixture placement, never a gameplay teleport.
        for(int c=0;c<r.floor.length();c++)if(r.floor.insideMap(c)&&r.floor.passable[c]&&!r.floor.pit[c]
                &&r.floor.traps.get(c)==null&&r.floor.heaps.get(c)==null&&Actor.findChar(c)==null){
            for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
                int n=c+dy*r.floor.width()+dx;
                if(n!=c&&r.floor.insideMap(n)&&r.floor.passable[n]&&!r.floor.pit[n]&&r.floor.traps.get(n)==null&&r.floor.heaps.get(n)==null&&Actor.findChar(n)==null){
                    moveFixture(r,h,c);return n;
                }
            }
        }
        throw new AssertionError("fixture adjacent container cell");
    }
    static CoopWorldJournal.HeapView view(CoopGeneratedRun r,int slot,int cell){
        for(CoopWorldJournal.HeapView h:r.driver.journal().snapshot(slot).visibleHeaps)if(h.cell==cell)return h;
        throw new AssertionError("container not in shared vision");
    }
    static Heap fixture(CoopGeneratedRun r,Hero h,Heap.Type type,boolean haunted,int amount){
        int cell=emptyAdjacent(r,h);
        Heap heap=r.floor.drop(new Gold(amount),cell);heap.type=type;heap.haunted=haunted;
        send(r,h,Kind.WAIT,-1);
        for(int slot=0;slot<2;slot++){
            CoopWorldJournal.HeapView v=view(r,slot,cell);
            check(v.type.equals(type.name())&&v.goldQuantity==0&&v.containerHandle>0&&v.itemHandle<0&&v.itemQuantity==0&&v.pickupSlotMask==0,
                    "no closed contents leaked into either projection");
        }
        return heap;
    }
    static void test(CoopGeneratedRun r,Hero h,Heap.Type type,Key key,int amount,int image){
        Heap heap=fixture(r,h,type,false,amount);
        check(view(r,1,heap.pos).image==image,"original container sprite, not hidden item sprite");
        untilDecision(r,h);long before=h.actionSpendCount();
        if(key!=null){
            check(Notes.keyCount(key)==0&&!r.party.canUtility(h,Kind.OPEN_CHEST,heap.pos),"locked chest cannot be opened without correct native key");
            Notes.add(key);check(Notes.keyCount(key)==1,"fixture team key");
        }
        int origin=h.pos,cell=heap.pos,gold=Dungeon.gold;
        int handle=view(r,1,cell).containerHandle;
        check(r.party.canUtility(h,Kind.OPEN_CHEST,cell,handle)&&!r.party.canUtility(h,Kind.OPEN_CHEST,cell,handle+100000),"exact container identity");
        // Replace with an identical-looking different world object. No stale
        // route may operate on the newly published object.
        Heap replacement=new Heap();replacement.pos=cell;replacement.type=heap.type;replacement.items.addAll(heap.items);
        r.floor.heaps.put(cell,replacement);heap=replacement;
        int newHandle=view(r,1,cell).containerHandle;
        check(newHandle>0&&newHandle!=handle&&!r.party.canUtility(h,Kind.OPEN_CHEST,cell,handle),"same cell/type replacement cannot be opened by old handle");
        check(r.party.canUtility(h,Kind.OPEN_CHEST,cell,newHandle),"new exact handle");
        untilDecision(r,h);
        check(r.party.inputs().submit(r.party.slotOf(h),++CoopTransitionSmoke.seq,r.party.inputs().epoch(),Kind.OPEN_CHEST,cell,newHandle),"new exact open queued");
        CoopTransitionSmoke.advance(r);
        check(h.pos==origin&&h.actionSpendCount()>before&&heap.type==Heap.Type.HEAP,"real stationary native opening spends time");
        check(r.driver.recovery(1)!=null&&r.driver.recovery(1).kind==Kind.OPEN_CHEST,"opening uses individual recovery");
        check(Dungeon.gold==gold&&view(r,0,cell).goldQuantity==amount&&view(r,1,cell).goldQuantity==amount,"one exposed physical heap, not auto payment");
        if(key!=null)check(Notes.keyCount(key)==0,"one shared native key debited");
        check(!r.party.canUtility(h,Kind.OPEN_CHEST,cell),"no second open/reward");
        send(r,h,Kind.CELL,cell);
        if(Dungeon.gold==gold)send(r,h,Kind.PICKUP_GOLD,-1);
        check(Dungeon.gold==gold+amount&&r.floor.heaps.get(cell)==null,"exact original physical gold claimed once");
    }
    public static void main(String[] args)throws Exception{
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-coop-containers-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            CoopTransitionSmoke.clearThreats(r);Hero h=r.party.heroes()[1];
            test(r,h,Heap.Type.CHEST,null,17,ItemSpriteSheet.CHEST);
            test(r,h,Heap.Type.LOCKED_CHEST,new GoldenKey(Dungeon.depth),29,ItemSpriteSheet.LOCKED_CHEST);
            test(r,h,Heap.Type.CRYSTAL_CHEST,new CrystalKey(Dungeon.depth),31,ItemSpriteSheet.CRYSTAL_CHEST);
            test(r,h,Heap.Type.REMAINS,null,5,ItemSpriteSheet.REMAINS_CHEST);
            Heap haunted=fixture(r,h,Heap.Type.SKELETON,true,9);
            send(r,h,Kind.OPEN_CHEST,haunted.pos);
            check(haunted.type==Heap.Type.HEAP,"haunted native skeleton opened");
            boolean nativeWraith=false;
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)if(m instanceof Wraith&&Actor.findById(m.id())==m)nativeWraith=true;
            check(nativeWraith,"haunted native wraith exists in original actor scheduler");
            check(Dungeon.hero==r.party.heroes()[0],"secondary did not swap global hero");
            System.out.println("PASS normal/locked/crystal/remains native chests, private closed contents, exact key and physical gold receipts, haunted skeleton wraith");
        }
    }
}
