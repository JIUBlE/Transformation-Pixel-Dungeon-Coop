package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.WaterOfHealth;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.WaterOfAwareness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;

/** Controlled local geometry; actual original well Blob, physical item and actor scheduler. */
public final class CoopWaterWellSmoke {
    public static int fixture(CoopGeneratedRun r,int seat){
        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
        CoopTransitionSmoke.clearThreats(r);
        int c=CoopWandAreaSmoke.blastCenter(r);
        CoopFirstShopSmoke.moveFixture(r,h,c-1);
        CoopFirstShopSmoke.moveFixture(r,peer,c+r.floor.width());
        // Diagnostic owner-specific native capacity, not a class gate bypass in production.
        h.talents.get(0).put(Talent.MILITARY_WATERSKIN,1);
        Waterskin skin=CoopHuntressSmoke.WaterskinSmoke.skin(h);
        skin.volume=3;CoopHuntressSmoke.WaterskinSmoke.skin(peer).volume=7;
        check(skin.capacityFor(h)==35&&CoopHuntressSmoke.WaterskinSmoke.skin(peer).capacityFor(peer)==20,"distinct native owner capacities");
        h.quickSlots().setSlot(5,skin);
        Level.set(c,Terrain.WELL);GameScene.add(Blob.seed(c,1,WaterOfHealth.class));
        Level.set(c+1,Terrain.WELL);GameScene.add(Blob.seed(c+1,1,WaterOfAwareness.class));
        r.party.refreshVision();r.driver.journal().snapshot(seat);
        return c;
    }
    private static JsonValue frame(CoopGeneratedRun r,int seat){
        return new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(seat),true,r.party.inputs().lastSequence(seat)));
    }
    private static void rejectForgedWellThrow(CoopGeneratedRun r,int seat,int id,String field,JsonValue value){
        JsonValue frame=frame(r,seat);
        boolean found=false;
        for(JsonValue row:frame.get("inventory"))if(row.getInt("handle")==id){
            row.remove(field);row.addChild(field,value);found=true;
        }
        check(found,"actual private Waterskin row");
        boolean rejected=false;
        try{CoopNativeClient.validateFrame(frame,seat);}catch(IllegalArgumentException e){
            rejected="ordinary throw permission".equals(e.getMessage());
        }
        check(rejected,"forged unique-well throw permission rejected: "+field);
    }
    private static void throwSkin(CoopGeneratedRun r,int seat,int c){
        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
        Waterskin skin=CoopHuntressSmoke.WaterskinSmoke.skin(h);
        int id=handle(r,h,skin);boolean offered=false;
        for(CoopWorldJournal.InventoryItem row:r.driver.journal().snapshot(seat).inventory)
            if(row.handle==id)offered=row.throwItemAllowed&&!row.dropAllowed;
        check(offered,"private refill throw capability without generic drop");
        CoopNativeClient.validateFrame(frame(r,seat),seat);
        rejectForgedWellThrow(r,seat,id,"knownType",new JsonValue("Food"));
        rejectForgedWellThrow(r,seat,id,"image",new JsonValue(0L));
        rejectForgedWellThrow(r,seat,id,"quantity",new JsonValue(2L));
        rejectForgedWellThrow(r,seat,id,"dropAllowed",new JsonValue(true));
        rejectForgedWellThrow(r,seat,id,"equipped",new JsonValue(true));
        CoopEquipmentSmoke.act(r,peer,Kind.THROW_ITEM,id,c,false);
        CoopEquipmentSmoke.act(r,h,Kind.THROW_ITEM,id,c-r.floor.width(),false);
        CoopEquipmentSmoke.act(r,h,Kind.THROW_ITEM,id,c+1,false);
        check(skin.volume==3&&Blob.volumeAt(c,WaterOfHealth.class)==1,"invalid target or owner cannot consume well");
        CoopConsumableSmoke.waitDue(r,h);
        float start=Actor.absoluteTime()+h.cooldown(),otherTime=Actor.absoluteTime()+peer.cooldown();
        int hp=h.HP,otherHP=peer.HP;
        CoopEquipmentSmoke.act(r,h,Kind.THROW_ITEM,id,c,true);
        check(r.floor.map[c]==Terrain.EMPTY_WELL&&Blob.volumeAt(c,WaterOfHealth.class)==0
                &&Blob.volumeAt(c+1,WaterOfAwareness.class)==1,"actual one physical Health well consumed, awareness untouched");
        Heap dropped=r.floor.heaps.get(c);
        check(dropped!=null&&dropped.peek()==skin&&skin.volume==35&&r.party.ownerOf(skin)==null
                &&h.belongings.getItem(Waterskin.class)==null&&CoopHuntressSmoke.WaterskinSmoke.skin(peer).volume==7,
                "physical personal skin filled using owner capacity, no duplicate or teammate refill");
        check(h.HP==hp&&peer.HP==otherHP&&Math.abs(Actor.absoluteTime()+h.cooldown()-start-skin.castDelay(h,c))<.001f
                &&Math.abs(Actor.absoluteTime()+peer.cooldown()-otherTime)<.001f,"native throw delay, no hero heal, no peer clock advance");
    }
    private static void recover(CoopGeneratedRun r,int seat,int c){
        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
        Heap heap=r.floor.heaps.get(c);
        check(heap!=null&&heap.peek() instanceof Waterskin,"physical restored waterskin");
        Waterskin skin=(Waterskin)heap.peek();
        check(skin.volume==35&&h.belongings.getItem(Waterskin.class)==null&&r.floor.map[c]==Terrain.EMPTY_WELL,
                "checkpoint retains filled physical item and consumed well");
        CoopFirstShopSmoke.moveFixture(r,peer,c);
        int id=-1;for(CoopWorldJournal.HeapView v:r.driver.journal().snapshot(1-seat).visibleHeaps)
            if(v.cell==c){id=v.itemHandle;check(v.pickupSlotMask==(1<<seat),"only original owner may recover");}
        check(id>0,"real ground handle");
        CoopEquipmentSmoke.act(r,peer,Kind.PICKUP_ITEM,id,0,false);
        check(r.floor.heaps.get(c).peek()==skin&&CoopHuntressSmoke.WaterskinSmoke.skin(peer).volume==7,"peer cannot steal or erase unique ground skin");
        CoopFirstShopSmoke.moveFixture(r,peer,c+r.floor.width());
        CoopFirstShopSmoke.moveFixture(r,h,c);
        CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,id,0,true);
        check(CoopHuntressSmoke.WaterskinSmoke.skin(h)==skin&&skin.volume==35&&r.floor.heaps.get(c)==null,
                "owner recovers original physical filled skin");
        check(CoopHuntressSmoke.WaterskinSmoke.skin(peer).volume==7,"peer retains original independent water");
        check(!skin.coopGroundThrowAllowed(h),"full skin cannot waste well");
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String mode=args[1];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-well-"),"0.3.2fix1",1006);
        if("read".equals(mode)){
            try(CoopRoomStore s=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(s.read())){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                int c=-1;for(Heap h:r.floor.heaps.valueList())if(h.peek() instanceof Waterskin)c=h.pos;
                check(c>=0,"restore real physical well item");recover(r,seat,c);
            }
        }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
            int c=fixture(r,seat);throwSkin(r,seat,c);
            if("write".equals(mode))try(CoopRoomStore s=new CoopRoomStore(Paths.get(args[2]))){s.write(r.checkpoint());}
            else recover(r,seat,c);
        }
        System.out.println("PASS actual native Health well, personal capacity, physical custody/owner recovery "+seat+" "+mode);
    }
}
