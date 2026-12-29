package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Annoying;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.*;

/** Two real wire clients, independent socket workers. Gameplay assertions use
 * only received JSON; the authority runs on a separate single engine thread. */
public final class CoopNativeNetworkSmoke {
    private static String testPin="";
    static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);}
    static final class Remote implements AutoCloseable {
        final CoopNativeClient client;final ArrayList<JsonValue> packets=new ArrayList<>();
        Remote(int port,int slot,String token){client=new CoopNativeClient("127.0.0.1",port,testPin,slot,token);}
        void pump(){
            for(int i=0;i<256;i++){
                JsonValue p=client.poll();if(p==null)break;
                check(!"transport_error".equals(p.getString("type")),"transport error: "+p);
                packets.add(p);
            }
        }
        JsonValue f(){return client.latest();}
        boolean ack(long seq,boolean ok){
            for(JsonValue p:packets)if("input_ack".equals(p.getString("type"))&&p.getLong("sequence")==seq)
                return p.getBoolean("queued")==ok;
            return false;
        }
        boolean rejected(long seq){
            for(JsonValue p:packets)if("action_rejected".equals(p.getString("type"))&&p.getLong("sequence")==seq)return true;
            return false;
        }
        JsonValue event(int actor,String kind,long after){
            for(JsonValue p:packets)if("frame".equals(p.getString("type"))&&p.getLong("revision")>after){
                JsonValue e=p.get("event");
                if(e.getInt("actorId")==actor&&kind.equals(e.getString("kind",""))&&"HERO".equals(e.getString("type")))return e;
            }
            return null;
        }
        @Override public void close(){client.close();}
    }
    static void await(BooleanSupplier predicate,Remote... remotes)throws Exception {
        long until=System.nanoTime()+12_000_000_000L;
        while(System.nanoTime()<until){
            for(Remote r:remotes)r.pump();
            if(predicate.getAsBoolean())return;
            Thread.sleep(10);
        }
        throw new AssertionError("timed out: "+describe(remotes));
    }
    static String describe(Remote... rs){
        StringBuilder s=new StringBuilder();
        for(Remote r:rs){
            JsonValue f=r.f();
            s.append(" slot=").append(r.client.slot()).append(" ");
            if(f!=null)s.append("revision=").append(f.getLong("revision")).append(" paused=").append(f.getBoolean("paused")).append(" due=").append(f.getInt("dueSlot"));
        }
        return s.toString();
    }
    static JsonValue player(JsonValue f,int slot){
        for(JsonValue e:f.get("entities"))if(e.getInt("slot")==slot)return e;
        throw new AssertionError("missing hero");
    }
    static boolean stable(Remote a,Remote b){
        return a.f()!=null&&b.f()!=null&&!a.f().getBoolean("paused")&&!b.f().getBoolean("paused")
                &&a.f().getLong("revision")==b.f().getLong("revision")&&a.f().getLong("inputEpoch")==b.f().getLong("inputEpoch")
                &&a.f().getInt("dueSlot")>=0;
    }
    static int safeAdjacent(JsonValue f,int slot){
        int width=f.getInt("width"),height=f.getInt("height"),pos=player(f,slot).getInt("cell");
        Set<Integer> occupied=new HashSet<>();
        for(JsonValue e:f.get("entities"))occupied.add(e.getInt("cell"));
        for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++){
            int x=pos%width+dx,y=pos/width+dy,cell=y*width+x;
            if(x<=0||y<=0||x>=width-1||y>=height-1||occupied.contains(cell))continue;
            int tile=f.get("terrain").getInt(cell);
            if(tile==Terrain.EMPTY||tile==Terrain.EMPTY_DECO||tile==Terrain.ENTRANCE||tile==Terrain.GRASS||tile==Terrain.HIGH_GRASS)
                return cell;
        }
        return -1;
    }
    static JsonValue groundAt(JsonValue f,int slot){
        int cell=player(f,slot).getInt("cell");
        for(JsonValue heap:f.get("heaps"))if(heap.getInt("cell")==cell)return heap;
        return null;
    }
    static void reachTurn(Remote a,Remote b,int slot)throws Exception{
        for(int i=0;i<12;i++){
            await(()->stable(a,b),a,b);
            if(a.f().getInt("dueSlot")==slot)return;
            Remote due=slot==0?b:a;
            int actor=player(due.f(),due.client.slot()).getInt("id");
            long rev=due.f().getLong("revision");
            check(due.client.submit(Kind.WAIT,-1,0)>=0,"partner wait");
            await(()->due.event(actor,"WAIT",rev)!=null,a,b);
        }
        throw new AssertionError("slot never due");
    }
    static void exactSharedPickup(Remote a,Remote b)throws Exception{
        int slot=a.f().getInt("dueSlot");
        Remote actor=slot==0?a:b,other=slot==0?b:a;
        for(String prefix:new String[]{"ash","gold","key"}){
            reachTurn(a,b,slot);
            JsonValue own=groundAt(actor.f(),slot),foreign=groundAt(actor.f(),1-slot);
            Kind kind=Kind.valueOf("PICKUP_"+prefix.toUpperCase(java.util.Locale.ROOT));
            String field="ash".equals(prefix)?"ashCredits":"gold".equals(prefix)?"gold":"wornKeys";
            int handle=own.getInt(prefix+"Handle"),wrong=foreign.getInt(prefix+"Handle"),quantity=own.getInt(prefix+"Quantity");
            check(handle>0&&wrong>0&&handle!=wrong&&quantity>0,"distinct physical resource "+prefix);
            int before=actor.f().getInt(field),id=player(actor.f(),slot).getInt("id");
            float time=player(actor.f(),slot).getFloat("nextTime");
            long missing=actor.client.submit(kind,-1,0);
            await(()->actor.ack(missing,false),a,b);
            long forged=actor.client.submit(kind,wrong,0);
            await(()->actor.ack(forged,true)&&actor.rejected(forged),a,b);
            check(actor.f().getInt(field)==before&&player(actor.f(),slot).getFloat("nextTime")==time,
                    "unbound and foreign resource consume no time or currency");
            long rev=actor.f().getLong("revision"),seq=actor.client.submit(kind,handle,0);
            await(()->actor.ack(seq,true)&&actor.event(id,kind.name(),rev)!=null&&other.event(id,kind.name(),rev)!=null,a,b);
            check(actor.f().getInt(field)==before+quantity&&other.f().getInt(field)==before+quantity,"one physical shared credit: "+prefix);
            reachTurn(a,b,slot);
            int now=actor.f().getInt(field);float nowTime=player(actor.f(),slot).getFloat("nextTime");
            long stale=actor.client.submit(kind,handle,0);
            await(()->actor.ack(stale,true)&&actor.rejected(stale),a,b);
            check(actor.f().getInt(field)==now&&player(actor.f(),slot).getFloat("nextTime")==nowTime,"stale resource never credited twice");
        }
        System.out.println("PASS exact shared pickup over TCP: ash, gold, key, foreign/unbound/stale handle rejection");
    }
    static int fixtureCell(CoopGeneratedRun run,int slot){
        int pos=run.party.heroes()[slot].pos,w=run.floor.width();
        for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
            int cell=pos+dx+dy*w;
            if(cell!=pos&&run.floor.insideMap(cell)&&run.floor.passable[cell]&&!run.floor.pit[cell]
                    &&run.floor.traps.get(cell)==null&&run.floor.heaps.get(cell)==null
                    &&com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(cell)==null
                    && (run.floor.map[cell]==Terrain.EMPTY||run.floor.map[cell]==Terrain.EMPTY_DECO||run.floor.map[cell]==Terrain.GRASS))
                return cell;
        }
        throw new AssertionError("no native fixture neighbour for "+slot);
    }
    static JsonValue heapAt(JsonValue f,int cell){
        for(JsonValue heap:f.get("heaps"))if(heap.getInt("cell")==cell)return heap;
        return null;
    }
    static void exactContextActions(Remote a,Remote b,int[] chestCells,int[] doorCells)throws Exception{
        for(int slot=0;slot<2;slot++){
            reachTurn(a,b,slot);
            Remote actor=slot==0?a:b,other=slot==0?b:a;
            int cell=chestCells[slot],door=doorCells[slot];
            JsonValue chest=heapAt(actor.f(),cell);
            check(chest!=null&&"CHEST".equals(chest.getString("type"))&&chest.getInt("goldQuantity")==0
                    &&chest.getInt("itemHandle")==-1&&chest.getInt("containerHandle")>0,"opaque container handle without loot disclosure");
            int handle=chest.getInt("containerHandle"),id=player(actor.f(),slot).getInt("id");
            int gold=actor.f().getInt("gold");
            float time=player(actor.f(),slot).getFloat("nextTime");
            long missing=actor.client.submit(Kind.OPEN_CHEST,cell,0);
            await(()->actor.ack(missing,false),a,b);
            long forged=actor.client.submit(Kind.OPEN_CHEST,cell,handle+100000);
            await(()->actor.ack(forged,true)&&actor.rejected(forged),a,b);
            check(actor.f().getInt("gold")==gold&&player(actor.f(),slot).getFloat("nextTime")==time,"invalid container costs no time");
            long rev=actor.f().getLong("revision"),seq=actor.client.submit(Kind.OPEN_CHEST,cell,handle);
            await(()->actor.ack(seq,true)&&actor.event(id,"OPEN_CHEST",rev)!=null&&other.event(id,"OPEN_CHEST",rev)!=null,a,b);
            check(heapAt(actor.f(),cell).getInt("containerHandle")==-1&&heapAt(actor.f(),cell).getInt("goldQuantity")==13+slot
                    &&actor.f().getInt("gold")==gold&&actor.event(id,"OPEN_CHEST",rev).getInt("targetId")==-1
                    &&actor.event(id,"OPEN_CHEST",rev).getInt("targetCell")==cell,"actual open reveals one physical heap and correct tile receipt");
            reachTurn(a,b,slot);
            time=player(actor.f(),slot).getFloat("nextTime");
            long stale=actor.client.submit(Kind.OPEN_CHEST,cell,handle);
            await(()->actor.ack(stale,true)&&actor.rejected(stale),a,b);
            check(player(actor.f(),slot).getFloat("nextTime")==time,"stale chest cannot reopen");
            int keys=actor.f().getInt("ironKeys");
            check(actor.f().get("terrain").getInt(door)==Terrain.LOCKED_DOOR&&keys>0,"actual iron lock fixture");
            long noTile=actor.client.submit(Kind.UNLOCK,door,0);
            await(()->actor.ack(noTile,false),a,b);
            long wrongTile=actor.client.submit(Kind.UNLOCK,door,Terrain.CRYSTAL_DOOR);
            await(()->actor.ack(wrongTile,true)&&actor.rejected(wrongTile),a,b);
            check(actor.f().getInt("ironKeys")==keys&&player(actor.f(),slot).getFloat("nextTime")==time,"wrong lock type loses neither key nor time");
            long doorRev=actor.f().getLong("revision"),unlock=actor.client.submit(Kind.UNLOCK,door,Terrain.LOCKED_DOOR);
            await(()->actor.ack(unlock,true)&&actor.event(id,"UNLOCK",doorRev)!=null&&other.event(id,"UNLOCK",doorRev)!=null,a,b);
            check(actor.f().get("terrain").getInt(door)==Terrain.DOOR&&actor.f().getInt("ironKeys")==keys-1,"actual lock and exactly one key");
        }
        System.out.println("PASS both seats exact chest/lock over native transport, no hidden contents, no stale reopening or mistaken key spend");
    }
    public static void main(String[] args)throws Exception {
        String token0=CoopNativeServer.newToken(),token1=CoopNativeServer.newToken();
        final boolean tls=args.length==2;
        if(args.length!=0&&!tls)throw new IllegalArgumentException("Expected test PKCS12 and its fingerprint");
        testPin=tls?args[1]:"";
        CoopNativeServer server=tls?new CoopNativeServer(0,token0,token1,java.net.InetAddress.getByName("127.0.0.1"),
                CoopNativeServer.tlsContext(Paths.get(args[0]),CoopNativeTlsSmoke.TEST_PASSWORD.toCharArray())):
                new CoopNativeServer(0,token0,token1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        int[] chestCells=new int[2],doorCells=new int[2];
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-network-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    // Real native generated dungeon. This one item fixture exercises consumption over TCP.
                    PotionOfStrength potion=new PotionOfStrength();potion.identify();potion.quantity(2).collect(run.party.heroes()[0].belongings.backpack);
                    ScrollOfRecharging scroll=new ScrollOfRecharging();scroll.identify(false);
                    check(scroll.quantity(2).collect(run.party.heroes()[0].belongings.backpack),"known original scroll fixture");
                    ScrollOfRemoveCurse uncurse=new ScrollOfRemoveCurse();uncurse.identify(false);
                    Shortsword weapon=new Shortsword();weapon.level(3);weapon.enchant(new Annoying());weapon.cursed=true;weapon.identify(false);
                    check(uncurse.quantity(2).collect(run.party.heroes()[0].belongings.backpack)
                            &&weapon.collect(run.party.heroes()[0].belongings.backpack),"known curse scroll and actual owned cursed weapon fixture");
                    // Deterministic physical shared resources in two distinct actor cells.
                    for(int i=0;i<2;i++){
                        int at=run.party.heroes()[i].pos;
                        run.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.Gold(17+i),at);
                        run.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.keys.WornKey(1),at);
                        run.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.quest.SoulEmberSeal(),at);
                    }
                    for(int i=1;i>=0;i--){
                        chestCells[i]=fixtureCell(run,i);
                        run.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.Gold(13+i),chestCells[i]).type=
                                com.shatteredpixel.shatteredpixeldungeon.items.Heap.Type.CHEST;
                        doorCells[i]=fixtureCell(run,i);
                        com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(doorCells[i],Terrain.LOCKED_DOOR);
                        com.shatteredpixel.shatteredpixeldungeon.journal.Notes.add(new com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey(1));
                    }
                    run.party.refreshVision();
                    server.serve(run);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"native-authority-test");
        authority.start();
        Remote a=null,b=null,rejoin=null;
        try{
            // Incorrect token must never occupy either slot.
            if(tls){
                check(server.tls(),"TLS enabled");
                String wrong=(testPin.charAt(0)=='0'?"1":"0")+testPin.substring(1);
                rejectedClient(server.port(),wrong,0,token0,"wrong pin");
                rejectedClient(server.port(),"",0,token0,"plaintext");
                rejectedClient(server.port(),testPin,0,token1,"wrong slot token over TLS");
            }else try(Socket bad=new Socket("127.0.0.1",server.port())){
                bad.setSoTimeout(8000);
                OutputStream os=bad.getOutputStream();
                os.write((encode(object("type","hello","protocol",VERSION,"slot",0,"token",token1))+"\n").getBytes(StandardCharsets.UTF_8));os.flush();
                check(bad.getInputStream().read()==-1,"wrong slot token rejected");
            }
            a=new Remote(server.port(),0,token0);
            final Remote aa=a;
            await(()->aa.f()!=null&&aa.f().getBoolean("paused"),a);
            b=new Remote(server.port(),1,token1);
            final Remote bb=b;
            await(()->stable(aa,bb),a,b);
            // Both clients see a real generated map with hidden cells and identical shared geometry.
            check(a.f().getInt("depth")==1&&a.f().getInt("width")>10,"actual floor dimensions");
            check(a.f().get("terrain").toString().equals(b.f().get("terrain").toString())
                    &&a.f().getString("teamFov").equals(b.f().getString("teamFov")),"same shared map");
            Set<Integer> handles=new HashSet<>();
            for(JsonValue i:a.f().get("inventory"))handles.add(i.getInt("handle"));
            for(JsonValue i:b.f().get("inventory"))check(!handles.contains(i.getInt("handle")),"no foreign inventory handles");
            check(!a.f().toString().contains(token0)&&!b.f().toString().contains(token1),"credentials not in snapshots");

            exactSharedPickup(a,b);
            exactContextActions(a,b,chestCells,doorCells);
            await(()->stable(aa,bb),a,b);
            Remote due=a.f().getInt("dueSlot")==0?a:b,other=due==a?b:a;
            int slot=due.client.slot(),actor=player(due.f(),slot).getInt("id");
            long rev=due.f().getLong("revision");
            int cell=safeAdjacent(due.f(),slot);
            check(cell>=0,"safe visible native move available");
            long seq=due.client.submit(Kind.CELL,cell,0);check(seq>=0,"move sent");
            final Remote d=due,o=other;
            await(()->d.ack(seq,true)&&d.event(actor,"CELL",rev)!=null&&o.event(actor,"CELL",rev)!=null,a,b);
            check(d.event(actor,"CELL",rev).getInt("to")==cell&&o.event(actor,"CELL",rev).getInt("to")==cell,"both received actual move");
            check(d.event(actor,"CELL",rev).getLong("inputSequence")==seq&&o.event(actor,"CELL",rev).getLong("inputSequence")==-1,"private input sequence");

            await(()->stable(aa,bb),a,b);
            // An inventory action using a handle from the other player's frame is rejected.
            Remote active=a.f().getInt("dueSlot")==0?a:b,partner=active==a?b:a;
            int foreignHandle=partner.f().get("inventory").child.getInt("handle");
            long badSeq=active.client.submit(Kind.DROP_ITEM,foreignHandle,1);
            final Remote act=active;
            await(()->act.ack(badSeq,true)&&act.rejected(badSeq),a,b);
            long foreignQuick=active.client.submit(Kind.SET_QUICK_SLOT,foreignHandle,5);
            await(()->act.ack(foreignQuick,true)&&act.rejected(foreignQuick),a,b);
            long invalidIndex=active.client.submit(Kind.SET_QUICK_SLOT,-1,6);
            await(()->act.ack(invalidIndex,false),a,b);

            // Wait on the second hero only until P1 is the actual due actor.
            for(int tries=0;a.f().getInt("dueSlot")!=0&&tries<12;tries++){
                await(()->stable(aa,bb),a,b);
                if(a.f().getInt("dueSlot")==0)break;
                long r0=b.f().getLong("revision");
                int id=player(b.f(),1).getInt("id");
                long s=b.client.submit(Kind.WAIT,-1,0);check(s>=0,"wait queued");
                await(()->bb.event(id,"WAIT",r0)!=null,a,b);
            }
            await(()->stable(aa,bb)&&aa.f().getInt("dueSlot")==0,a,b);
            JsonValue p=null;
            for(JsonValue item:a.f().get("inventory"))if("PotionOfStrength".equals(item.getString("knownType","")))p=item;
            check(p!=null&&p.getInt("quantity")==2,"real consumable fixture projected");
            int sourceId=p.getInt("handle"),heroId=player(a.f(),0).getInt("id");
            float beforeQuick=a.f().getFloat("decisionTime"),beforeNext=player(a.f(),0).getFloat("nextTime");
            int beforeCell=player(a.f(),0).getInt("cell");
            long quickRev=a.f().getLong("revision"),quickSeq=a.client.submit(Kind.SET_QUICK_SLOT,sourceId,5);
            await(()->aa.event(heroId,"SET_QUICK_SLOT",quickRev)!=null&&bb.event(heroId,"SET_QUICK_SLOT",quickRev)!=null,a,b);
            check(a.f().getFloat("time")==beforeQuick&&player(a.f(),0).getFloat("nextTime")==beforeNext
                    &&player(a.f(),0).getInt("cell")==beforeCell,"quickslot assignment is zero native time: decision "+beforeQuick+" committed "+a.f().getFloat("time")+" next "+beforeNext+" -> "+player(a.f(),0).getFloat("nextTime"));
            boolean assigned=false;
            for(JsonValue item:a.f().get("inventory"))if(item.getInt("handle")==sourceId)assigned=item.getInt("quickSlot")==5;
            check(assigned,"owner inventory reflects assigned slot");
            for(JsonValue item:b.f().get("inventory"))check(item.getInt("handle")!=sourceId,"quickslot never discloses foreign item");
            check(aa.event(heroId,"SET_QUICK_SLOT",quickRev).getLong("inputSequence")==quickSeq
                    &&bb.event(heroId,"SET_QUICK_SLOT",quickRev).getInt("targetId")==-1,"quickslot private sequence and target");
            await(()->stable(aa,bb)&&aa.f().getInt("dueSlot")==0,a,b);
            long clearRev=a.f().getLong("revision"),clearSeq=a.client.submit(Kind.SET_QUICK_SLOT,-1,5);
            await(()->aa.event(heroId,"SET_QUICK_SLOT",clearRev)!=null&&bb.event(heroId,"SET_QUICK_SLOT",clearRev)!=null,a,b);
            for(JsonValue item:a.f().get("inventory"))check(item.getInt("quickSlot")!=5,"owner clear slot committed");
            check(aa.event(heroId,"SET_QUICK_SLOT",clearRev).getLong("inputSequence")==clearSeq,"clear receipt");
            await(()->stable(aa,bb)&&aa.f().getInt("dueSlot")==0,a,b);
            long r0=a.f().getLong("revision");
            long consume=a.client.submit(Kind.DRINK_POTION,sourceId,0);
            await(()->aa.event(heroId,"DRINK_POTION",r0)!=null&&bb.event(heroId,"DRINK_POTION",r0)!=null,a,b);
            int n=0;for(JsonValue i:a.f().get("inventory"))if("PotionOfStrength".equals(i.getString("knownType","")))n+=i.getInt("quantity");
            check(n==1,"actual native drink consumed one physical unit");
            for(int tries=0;tries<12;tries++){
                await(()->stable(aa,bb),a,b);
                if(a.f().getInt("dueSlot")==0)break;
                long waitRev=b.f().getLong("revision");
                int id=player(b.f(),1).getInt("id");
                check(b.client.submit(Kind.WAIT,-1,0)>=0,"wait for reader");
                await(()->bb.event(id,"WAIT",waitRev)!=null,a,b);
            }
            await(()->stable(aa,bb)&&aa.f().getInt("dueSlot")==0,a,b);
            JsonValue scroll=null;
            for(JsonValue item:a.f().get("inventory"))if("ScrollOfRecharging".equals(item.getString("knownType","")))scroll=item;
            check(scroll!=null&&scroll.getBoolean("directScrollAllowed")&&!scroll.getBoolean("targetScrollAllowed")&&scroll.getInt("quantity")==2,"actual read action projected");
            int scrollHandle=scroll.getInt("handle");
            long readRev=a.f().getLong("revision"),read=a.client.submit(Kind.READ_SCROLL,scrollHandle,0);
            check(read>=0,"actual read sent");
            await(()->aa.ack(read,true)&&aa.event(heroId,"READ_SCROLL",readRev)!=null&&bb.event(heroId,"READ_SCROLL",readRev)!=null,a,b);
            int left=0;
            for(JsonValue item:a.f().get("inventory"))if("ScrollOfRecharging".equals(item.getString("knownType","")))left+=item.getInt("quantity");
            check(left==1&&player(a.f(),0).get("buffs").toString().contains("Recharging")&&!player(b.f(),1).get("buffs").toString().contains("Recharging"),"one original scroll, personal effect");
            int recharging=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.RECHARGING;
            boolean ownDetail=false,foreignDetail=false;
            for(JsonValue detail:a.f().get("selfBuffDetails"))if(detail.getInt("icon")==recharging)
                ownDetail=detail.getFloat("turns")>0&&"NATIVE".equals(detail.getString("mode"));
            for(JsonValue detail:b.f().get("selfBuffDetails"))if(detail.getInt("icon")==recharging)foreignDetail=true;
            check(ownDetail&&!foreignDetail,"native timed scroll detail remains private on real wire");
            check(aa.event(heroId,"READ_SCROLL",readRev).getInt("targetId")==-1&&bb.event(heroId,"READ_SCROLL",readRev).getInt("targetId")==-1,"read never exposes private handle");
            for(int tries=0;tries<12;tries++){
                await(()->stable(aa,bb),a,b);
                if(a.f().getInt("dueSlot")==0)break;
                long waitRev=b.f().getLong("revision");
                int id=player(b.f(),1).getInt("id");
                check(b.client.submit(Kind.WAIT,-1,0)>=0,"wait for targeted reader");
                await(()->bb.event(id,"WAIT",waitRev)!=null,a,b);
            }
            await(()->stable(aa,bb)&&aa.f().getInt("dueSlot")==0,a,b);
            JsonValue rc=null,target=null;
            for(JsonValue item:a.f().get("inventory")){
                if("ScrollOfRemoveCurse".equals(item.getString("knownType","")))rc=item;
                if("Shortsword".equals(item.getString("knownType",""))&&item.getInt("displayedLevel")==3&&item.getBoolean("cursed"))target=item;
            }
            check(rc!=null&&rc.getBoolean("targetScrollAllowed")&&!rc.getBoolean("directScrollAllowed")
                    &&target!=null&&target.getBoolean("removeCurseTargetAllowed"),"actual native targeted curse projection");
            int rcId=rc.getInt("handle"),weaponId=target.getInt("handle");
            for(JsonValue item:b.f().get("inventory"))check(item.getInt("handle")!=rcId&&item.getInt("handle")!=weaponId,"partner has no private curse handles");
            long curseRev=a.f().getLong("revision"),cleanse=a.client.submit(Kind.READ_TARGET_SCROLL,rcId,weaponId);
            check(cleanse>=0,"real target scroll command sent");
            await(()->aa.ack(cleanse,true)&&aa.event(heroId,"READ_TARGET_SCROLL",curseRev)!=null
                    &&bb.event(heroId,"READ_TARGET_SCROLL",curseRev)!=null,a,b);
            int curseLeft=0;boolean cleaned=false;
            for(JsonValue item:a.f().get("inventory")){
                if("ScrollOfRemoveCurse".equals(item.getString("knownType","")))curseLeft+=item.getInt("quantity");
                if("Shortsword".equals(item.getString("knownType",""))&&item.getInt("displayedLevel")==3&&!item.getBoolean("cursed")&&!item.getBoolean("removeCurseTargetAllowed")
                        &&item.getInt("handle")!=weaponId)cleaned=true;
            }
            check(curseLeft==1&&cleaned,"actual owned curse cleared, one physical source spent and handles invalidated");
            check(aa.event(heroId,"READ_TARGET_SCROLL",curseRev).getInt("targetId")==-1
                    &&bb.event(heroId,"READ_TARGET_SCROLL",curseRev).getInt("targetId")==-1,"targeted event never exposes private item handles");

            await(()->stable(aa,bb),a,b);
            b.close();
            await(()->aa.f().getBoolean("paused"),a);
            long pausedRevision=a.f().getLong("revision"),lastB=b.f().getLong("lastSequence");
            Thread.sleep(250);a.pump();check(a.f().getLong("revision")==pausedRevision,"disconnect freezes world");
            rejoin=new Remote(server.port(),1,token1);
            final Remote cc=rejoin;
            await(()->stable(aa,cc),a,rejoin);
            check(rejoin.f().getLong("revision")>=pausedRevision&&rejoin.f().getLong("lastSequence")>=lastB
                    &&rejoin.f().getString("stream").equals(a.f().getString("stream")),"rejoin same live room and sequence");
            await(()->aHasRtt(aa)&&aHasRtt(cc),a,rejoin);
            System.out.println("PASS real native "+(tls?"TLS":"TCP")+": wrong credential, dual clients/map, native movement and consumption, private handles and event sequence, zero-time owner quickslot assignment/clear, foreign rejection, disconnect pause, authenticated reconnect, RTT");
        }finally{
            if(a!=null)a.close();if(b!=null)b.close();if(rejoin!=null)rejoin.close();
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failure",failure.get());
            check(!authority.isAlive(),"authority stops");
        }
    }
    private static void rejectedClient(int port,String pin,int slot,String token,String label)throws Exception{
        try(CoopNativeClient client=new CoopNativeClient("127.0.0.1",port,pin,slot,token)){
            long deadline=System.nanoTime()+10_000_000_000L;
            while(System.nanoTime()<deadline){
                JsonValue packet=client.poll();
                if(packet!=null){
                    check("transport_error".equals(packet.getString("type")),"unauthorized packet: "+label);
                    check(client.latest()==null,"no projection for "+label);
                    return;
                }
                Thread.sleep(10);
            }
            throw new AssertionError("no rejection for "+label);
        }
    }
    static boolean aHasRtt(Remote r){return r.client.rttMillis()>=0;}
}
