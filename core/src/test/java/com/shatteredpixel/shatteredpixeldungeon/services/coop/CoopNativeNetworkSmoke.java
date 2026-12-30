package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroRandomizer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.PrimordialHero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.WarEquipmentLoans;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarCommander;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.*;
import com.watabou.utils.PathFinder;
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
        Remote(int port,int slot,String token){client=fixtureConnection(port,testPin,slot,token);}
        void pump(){
            for(int i=0;i<256;i++){
                JsonValue p=client.poll();if(p==null)break;
                if("transport_error".equals(p.getString("type")))throw new AssertionError("transport error: "+p);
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
    // Actual TLS suite connects and reconnects both seats through parsed private invitations.
    private static CoopNativeClient fixtureConnection(int port,String pin,int slot,String token){
        if(pin.isEmpty())return new CoopNativeClient("127.0.0.1",port,pin,slot,token);
        return CoopConnectionInvite.parse("TPDCOOP1|"+VERSION+"|127.0.0.1|"+port+"|"+slot+"|"+pin+"|"+token).open();
    }
    private static void rejectedClient(int port,String pin,int slot,String token,String label)throws Exception{
        try(CoopNativeClient client=fixtureConnection(port,pin,slot,token)){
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

    /** Two real TCP seats; specialist gate remains closed (fixture changes actual hero class only). */
    public static final class CoopSlimeNetworkSmoke {
        private static JsonValue seed(Remote r){
            for(JsonValue item:r.f().get("inventory"))if("Seed".equals(item.getString("knownType","")))return item;
            return null;
        }
        private static boolean buff(JsonValue hero,String id){
            for(JsonValue b:hero.get("buffs"))if(id.equals(b.asString()))return true;
            return false;
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-slime-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopSewerHazardsSmoke.SlimeSpecialistSmoke.fixture(run,slot,2);
                        com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero[] h=run.party.heroes();
                        for(int s=0;s<2;s++)check(new com.shatteredpixel.shatteredpixeldungeon.plants.Starflower.Seed().quantity(s==slot?2:1).collect(h[s].belongings.backpack),"real fixture seed");
                        server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"slime-authority");
            authority.start();
            try(Remote x=new Remote(server.port(),0,t0);Remote y=new Remote(server.port(),1,t1)){
                Remote own=slot==0?x:y,peer=slot==0?y:x;
                reachTurn(x,y,1-slot);JsonValue ownSeed=seed(own),peerSeed=seed(peer);
                check(ownSeed.getBoolean("seedBodyAllowed")&&!peerSeed.getBoolean("seedBodyAllowed")
                        &&ownSeed.getBoolean("seedPlantAllowed")&&peerSeed.getBoolean("seedPlantAllowed"),"private action permission per owner");
                long invalid=peer.client.submit(Kind.SEED_BODY,peerSeed.getInt("handle"),0);
                await(()->peer.ack(invalid,true)&&peer.rejected(invalid),x,y);
                check(seed(peer).getInt("quantity")==1,"wrong class consumes no seed");
                reachTurn(x,y,slot);
                int handle=seed(own).getInt("handle"),id=player(own.f(),slot).getInt("id");
                long rev=own.f().getLong("revision");float nextTime=player(own.f(),slot).getFloat("nextTime");
                long seq=own.client.submit(Kind.SEED_BODY,handle,0);
                await(()->own.ack(seq,true)&&own.event(id,"SEED_BODY",rev)!=null&&peer.event(id,"SEED_BODY",rev)!=null&&stable(x,y),x,y);
                check(seed(own).getInt("quantity")==1&&seed(peer).getInt("quantity")==1
                        &&buff(player(own.f(),slot),"Bless")&&!buff(player(peer.f(),1-slot),"Bless")
                        &&player(own.f(),slot).getFloat("nextTime")==nextTime,"native instant activation and private inventories both clients");
                check(own.f().getInt("protocol")==CoopNativeProtocol.VERSION&&peer.f().getInt("protocol")==CoopNativeProtocol.VERSION,"new protocol accepted");
                System.out.println("PASS two TCP seats native personal seed body activation and class denial seat="+slot);
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }
    /** Body plants use the real private inventory action and existing consent
     * negotiation; every assertion is from two independent client frames. */
    public static final class CoopSlimeHazardsNetworkSmoke {
        private static boolean hazard(JsonValue frame,int cell,int bit){
            JsonValue cells=frame.get("hazards");
            for(int i=0;i<cells.size;i+=2)if(cells.getInt(i)==cell&&(cells.getInt(i+1)&bit)!=0)return true;
            return false;
        }
        private static JsonValue receipt(Remote r,int id,long after){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")>after){
                JsonValue event=f.get("event");
                if(event.getInt("actorId")==id&&"SEED_BODY".equals(event.getString("kind","")))return f;
            }
            return null;
        }
        private static boolean affected(Remote r,int seat,String type,int before){
            JsonValue hero=player(r.f(),seat);
            return type.equals("fire")?CoopSlimeNetworkSmoke.buff(hero,"Burning"):hero.getInt("hp")<before;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String type=args[1];boolean ff=Boolean.parseBoolean(args[2]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-slime-hazards-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopSewerHazardsSmoke.SlimeSpecialistSmoke.fixture(run,seat,2);
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopSewerHazardsSmoke.SlimeHazardsSmoke.place(run,seat,type);
                        for(int i=0;i<2;i++)check(com.shatteredpixel.shatteredpixeldungeon.actors.CoopSewerHazardsSmoke.SlimeHazardsSmoke.seed(type)
                                .quantity(i==seat?2:1).collect(run.party.heroes()[i].belongings.backpack),"actual physical seed");
                        server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"slime-hazards-authority");
            authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote owner=seat==0?a:b,peer=seat==0?b:a;
                reachTurn(a,b,1-seat);
                JsonValue own=CoopSlimeNetworkSmoke.seed(owner),foreign=CoopSlimeNetworkSmoke.seed(peer);
                check(own.getBoolean("seedBodyAllowed")&&!foreign.getBoolean("seedBodyAllowed"),"only real body planting permission");
                long bad=peer.client.submit(Kind.SEED_BODY,foreign.getInt("handle"),0);
                await(()->peer.ack(bad,true)&&peer.rejected(bad),a,b);
                reachTurn(a,b,seat);
                if(ff){
                    long first=owner.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->owner.ack(first,true),a,b);
                    check(!owner.f().getBoolean("friendlyFire"),"one vote insufficient");
                    long second=peer.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                    await(()->peer.ack(second,true)&&a.f().getBoolean("friendlyFire")&&b.f().getBoolean("friendlyFire"),a,b);
                    reachTurn(a,b,seat);
                }
                int cell=player(owner.f(),seat).getInt("cell"),other=player(owner.f(),1-seat).getInt("cell");
                int id=player(owner.f(),seat).getInt("id"),hp=player(owner.f(),seat).getInt("hp"),mateHP=player(owner.f(),1-seat).getInt("hp");
                long rev=owner.f().getLong("revision");
                long seq=owner.client.submit(Kind.SEED_BODY,CoopSlimeNetworkSmoke.seed(owner).getInt("handle"),0);
                await(()->owner.ack(seq,true)&&receipt(owner,id,rev)!=null&&receipt(peer,id,rev)!=null,a,b);
                JsonValue one=receipt(owner,id,rev),two=receipt(peer,id,rev);
                check(CoopSlimeNetworkSmoke.seed(owner).getInt("quantity")==1&&CoopSlimeNetworkSmoke.seed(peer).getInt("quantity")==1,"exact private consumption");
                if(type.equals("ice")){
                    check(CoopSlimeNetworkSmoke.buff(player(one,seat),"Frost")&&CoopSlimeNetworkSmoke.buff(player(two,seat),"Frost")
                        &&CoopSlimeNetworkSmoke.buff(player(one,1-seat),"Frost")==ff
                        &&CoopSlimeNetworkSmoke.buff(player(two,1-seat),"Frost")==ff,"both clients see native immediate effect with consent");
                }else{
                    int bit=type.equals("fire")?2:4;
                    check(hazard(one,cell,bit)&&hazard(two,cell,bit),"both clients see actual native area");
                    for(int n=0;n<30;n++){
                        await(()->stable(a,b),a,b);
                        if(hazard(owner.f(),other,bit)&&affected(owner,seat,type,hp)
                            &&(!ff||affected(owner,1-seat,type,mateHP)))break;
                        Remote due=a.f().getInt("dueSlot")==0?a:b;
                        int actor=player(due.f(),due.client.slot()).getInt("id");
                        long prior=due.f().getLong("revision");
                        long wait=due.client.submit(Kind.WAIT,-1,0);
                        await(()->due.ack(wait,true)&&due.event(actor,"WAIT",prior)!=null,a,b);
                    }
                    await(()->stable(a,b),a,b);
                    check(hazard(owner.f(),other,bit)&&hazard(peer.f(),other,bit)
                            &&affected(owner,seat,type,hp)&&affected(peer,seat,type,hp)
                            &&affected(owner,1-seat,type,mateHP)==ff&&affected(peer,1-seat,type,mateHP)==ff,
                            "both see persistent native effect and accurate peer consent");
                }
                System.out.println("PASS dual TCP body hazard "+type+" seat="+seat+" consent="+ff);
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }
    /** Real independent sockets through an explicit native future-class fixture.
     * The public Freeman class entry gate remains closed. */
    public static final class FreemanStarterNetworkSmoke {
        private static JsonValue item(Remote r,String type){
            for(JsonValue row:r.f().get("inventory"))if(type.equals(row.getString("knownType","")))return row;return null;
        }
        private static JsonValue heap(Remote r,int cell){for(JsonValue row:r.f().get("heaps"))if(row.getInt("cell")==cell)return row;return null;}
        private static JsonValue talent(Remote r,int id){for(JsonValue row:r.f().get("talents"))if(row.getInt("id")==id)return row;return null;}
        private static void due(Remote a,Remote b,int slot)throws Exception{
            await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
            for(int i=0;a.f().getInt("dueSlot")!=slot&&i<20;i++){
                Remote d=a.f().getInt("dueSlot")==0?a:b;int id=player(d.f(),d.client.slot()).getInt("id");
                long rev=d.f().getLong("revision"),epoch=d.f().getLong("inputEpoch");float next=player(d.f(),d.client.slot()).getFloat("nextTime");
                long seq=d.client.submit(Kind.WAIT,-1,0);
                if(seq>=0)await(()->d.event(id,"WAIT",rev)!=null||d.rejected(seq)||d.ack(seq,false)||d.f().getLong("inputEpoch")!=epoch
                        ||d.f().getLong("revision")>rev&&d.f().getLong("lastSequence")==seq&&player(d.f(),d.client.slot()).getFloat("nextTime")>next,a,b);
                await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
            }
            check(a.f().getInt("dueSlot")==slot,"requested actor due");
        }
        private static void commit(Remote a,Remote b,int slot,Kind kind,int source,int value)throws Exception{
            due(a,b,slot);Remote r=slot==0?a:b,p=slot==0?b:a;int id=player(r.f(),slot).getInt("id");long rev=r.f().getLong("revision");
            long seq=r.client.submit(kind,source,value);
            await(()->r.event(id,kind.name(),rev)!=null&&p.event(id,kind.name(),rev)!=null,a,b);
            JsonValue own=r.event(id,kind.name(),rev),peer=p.event(id,kind.name(),rev);
            check(own.getLong("actionId")==peer.getLong("actionId")&&own.getLong("inputSequence")==seq&&peer.getLong("inputSequence")==-1
                    &&own.getInt("targetId")==-1&&peer.getInt("targetId")==-1,"matching native action, no private item/selection in receipt");
            await(()->stable(a,b),a,b);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);boolean actual=args.length>1&&args[1].equals("actual");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);java.util.concurrent.atomic.AtomicReference<Throwable> failure=new java.util.concurrent.atomic.AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(java.nio.file.Paths.get("core/src/main/assets"),java.nio.file.Files.createTempDirectory("tpd-freeman-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual?HeroClass.FREEMAN:HeroClass.MAGE,actual?HeroClass.FREEMAN:HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.FreemanStarterSmoke.fixture(r,slot,true);server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"freeman-starter-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote d=slot==0?a:b,o=slot==0?b:a;due(a,b,slot);
                JsonValue dp=item(d,"SpecialPackage"),op=item(o,"SpecialPackage");
                check(dp!=null&&op!=null&&dp.getBoolean("packageChoiceAllowed")&&op.getBoolean("packageChoiceAllowed")&&dp.getInt("handle")!=op.getInt("handle"),"distinct private native starter handles");
                int dh=dp.getInt("handle"),oh=op.getInt("handle"),pos=player(d.f(),slot).getInt("cell");
                long wrong=d.client.submit(Kind.PACKAGE_CHOOSE,oh,1);await(()->d.rejected(wrong),a,b);
                check(item(d,"SpecialPackage")!=null&&item(o,"SpecialPackage")!=null,"foreign action cannot consume a package");
                commit(a,b,slot,Kind.PACKAGE_CHOOSE,dh,1);
                check(item(d,"SpecialPackage")==null&&item(o,"SpecialPackage")!=null&&heap(d,pos)!=null&&heap(d,pos).getInt("itemQuantity")==1,"one exact reward, peer retains package");
                due(a,b,slot);long stale=d.client.submit(Kind.PACKAGE_CHOOSE,dh,1);await(()->d.rejected(stale),a,b);
                // Pickup is ordinary real native ground contact. Event target is a cell/handle-independent receipt.
                due(a,b,slot);long before=d.f().getLong("revision");int actor=player(d.f(),slot).getInt("id");
                d.client.submit(Kind.PICKUP_ITEM,heap(d,pos).getInt("itemHandle"),0);await(()->d.event(actor,"PICKUP_ITEM",before)!=null&&item(d,"BrokenSeal")!=null,a,b);
                JsonValue seal=item(d,"BrokenSeal"),armor=item(d,"ClothArmor"),foreign=item(o,"ClothArmor");
                check(seal.getBoolean("sealAffixAllowed")&&armor.getBoolean("sealAffixTarget")&&foreign.getBoolean("sealAffixTarget"),"private native affix capabilities");
                due(a,b,slot);long wrongAffix=d.client.submit(Kind.AFFIX_SEAL,seal.getInt("handle"),foreign.getInt("handle"));await(()->d.rejected(wrongAffix),a,b);
                commit(a,b,slot,Kind.AFFIX_SEAL,seal.getInt("handle"),armor.getInt("handle"));
                check(item(d,"BrokenSeal")==null&&item(d,"ClothArmor").getInt("sealLevel")==0&&item(o,"ClothArmor").getInt("sealLevel")==-1,"native seal attached only to selecting actor");
                int talentId=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.POTENTIAL_1.ordinal()+1;
                check(talent(d,talentId).getBoolean("upgradeAllowed")&&talent(o,talentId).getInt("rank")==0,"owner tier progression available");
                commit(a,b,slot,Kind.UPGRADE_TALENT,talentId,0);
                check(talent(d,talentId).getInt("rank")==1&&talent(o,talentId).getInt("rank")==0&&heap(d,pos).getInt("itemQuantity")==1,"native physical rank reward and owner-only talent state");
                commit(a,b,1-slot,Kind.PACKAGE_CHOOSE,oh,5);
                check(item(o,"SpecialPackage")==null&&item(d,"SpecialPackage")==null,"other independent package choice committed");
                d.close();await(()->o.f().getBoolean("paused"),o);
                try(Remote back=new Remote(server.port(),slot,slot==0?t0:t1)){
                    await(()->stable(o,back),o,back);
                    check(item(back,"SpecialPackage")==null&&item(back,"ClothArmor").getInt("sealLevel")==0&&talent(back,talentId).getInt("rank")==1,"reconnect exact committed owner choice, seal and talent");
                }
                System.out.println("PASS actual TCP starter packages, exact owner seal, private handles, talent reward, stale/foreign rejection and reconnect seat="+slot+" actual="+actual);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority error",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    /** Native owner ring, exact physical rune and real TCP on both seats; actual class startup when requested. */
    public static final class PrincessRingNetworkSmoke {
        private static JsonValue item(Remote r,String name){return FreemanStarterNetworkSmoke.item(r,name);}
        private static void due(Remote a,Remote b,int slot)throws Exception{FreemanStarterNetworkSmoke.due(a,b,slot);}
        private static void commit(Remote a,Remote b,int slot,Kind kind,int source,int target)throws Exception{
            FreemanStarterNetworkSmoke.commit(a,b,slot,kind,source,target);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);boolean actual=args.length>1&&args[1].equals("actual");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);java.util.concurrent.atomic.AtomicReference<Throwable> failure=new java.util.concurrent.atomic.AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(java.nio.file.Paths.get("core/src/main/assets"),java.nio.file.Files.createTempDirectory("tpd-princess-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual?HeroClass.PRINCESS:HeroClass.MAGE,actual?HeroClass.PRINCESS:HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.PrincessRingSmoke.fixture(r,slot);server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"princess-ring-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote d=slot==0?a:b,o=slot==0?b:a;due(a,b,slot);
                JsonValue rune=item(d,"RuneString"),ring=item(d,"RingOfKing"),otherRune=item(o,"RuneString"),otherRing=item(o,"RingOfKing");
                check(rune!=null&&ring!=null&&otherRune!=null&&otherRing!=null&&rune.getBoolean("royalRuneAllowed")
                        &&ring.getBoolean("royalRuneTarget")&&otherRune.getBoolean("royalRuneAllowed")&&otherRing.getBoolean("royalRuneTarget")
                        &&ring.getInt("displayedLevel")!=otherRing.getInt("displayedLevel"),"distinct native owner ring and rune capabilities/level");
                int source=rune.getInt("handle"),target=ring.getInt("handle"),foreignSource=otherRune.getInt("handle"),foreignTarget=otherRing.getInt("handle");
                String oldDetail=ring.getString("royalRuneDetails"),peerDetail=otherRing.getString("royalRuneDetails");
                for(JsonValue row:o.f().get("inventory"))check(row.getInt("handle")!=source&&row.getInt("handle")!=target,"peer cannot see private ring or source handle");
                Kind action=slot==0?Kind.ROYAL_RUNE_GLYPH:Kind.ROYAL_RUNE_ENCHANT;
                long denied=d.client.submit(action,source,foreignTarget);await(()->d.rejected(denied),a,b);
                long wrongSource=d.client.submit(action,foreignSource,target);await(()->d.rejected(wrongSource),a,b);
                check(item(d,"RuneString")!=null&&item(o,"RuneString")!=null&&item(d,"RuneString1")==null,"foreign requests do not consume either source");
                commit(a,b,slot,action,source,target);
                check(item(d,"RuneString")==null&&item(d,"RuneString1").getInt("quantity")==1&&item(o,"RuneString")!=null&&item(o,"RuneString1")==null,
                        "exact physical native rune spent only by selecting owner");
                check(item(d,"RingOfKing").getInt("handle")!=target
                        &&!oldDetail.equals(item(d,"RingOfKing").getString("royalRuneDetails"))
                        &&peerDetail.equals(item(o,"RingOfKing").getString("royalRuneDetails")),"private native ring details updated and target handle invalidated");
                due(a,b,slot);long stale=d.client.submit(action,source,target);await(()->d.rejected(stale),a,b);
                int talentId=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.MORE_RING.ordinal()+1;
                commit(a,b,slot,Kind.UPGRADE_TALENT,talentId,0);
                check(item(d,"RingOfKing").getInt("equippedSlot")==6&&item(o,"RingOfKing").getInt("equippedSlot")==4,"native MORE_RING moves only selecting actor's ring");
                d.close();await(()->o.f().getBoolean("paused"),o);
                try(Remote back=new Remote(server.port(),slot,slot==0?t0:t1)){
                    await(()->stable(o,back),o,back);
                    check(item(back,"RuneString")==null&&item(back,"RuneString1").getInt("quantity")==1
                            &&item(back,"RingOfKing").getInt("equippedSlot")==6&&!item(back,"RingOfKing").getString("royalRuneDetails").equals(oldDetail),
                            "reconnect preserves actual physical spent rune, ring branch and native slot");
                }
                System.out.println("PASS native TCP royal-ring exact rune, private owner details and handles, talent relocation, reconnect seat="+slot+" actual="+actual);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority error",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }
    public static final class PrincessRuneExpertNetworkSmoke {
        private static JsonValue item(Remote r,String type){return FreemanStarterNetworkSmoke.item(r,type);}
        private static void due(Remote a,Remote b,int seat)throws Exception{FreemanStarterNetworkSmoke.due(a,b,seat);}
        private static void commit(Remote a,Remote b,int seat,Kind kind,int source,int arg)throws Exception{
            FreemanStarterNetworkSmoke.commit(a,b,seat,kind,source,arg);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>1&&"actual".equals(args[1]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-rune-expert-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual?HeroClass.PRINCESS:HeroClass.WARRIOR,actual?HeroClass.PRINCESS:HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.PrincessRuneExpertSmoke.fixture(r,seat);
                        server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"rune-expert-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote owner=seat==0?a:b,peer=seat==0?b:a;due(a,b,seat);
                String stone="StoneOfBlink",result="StoneOfEnchantment";
                check(item(owner,stone).getInt("royalStoneCost")==8&&item(peer,stone).getInt("royalStoneCost")==8,
                        "native starting conversion cost");
                int talent=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.RUNE_EXPERT.ordinal()+1;
                commit(a,b,seat,Kind.UPGRADE_TALENT,talent,0);
                check(item(owner,stone).getInt("royalStoneCost")==6&&item(peer,stone).getInt("royalStoneCost")==8,"real rank1 quote owner only");
                commit(a,b,seat,Kind.UPGRADE_TALENT,talent,1);
                check(item(owner,stone).getInt("royalStoneCost")==4&&item(peer,stone).getInt("royalStoneCost")==8,"real rank2 quote owner only");
                int source=item(owner,stone).getInt("handle"),foreign=item(peer,stone).getInt("handle");
                long bad=owner.client.submit(Kind.ROYAL_RUNE_TRANSFORM,source,8);
                await(()->owner.rejected(bad),a,b);
                long foreignUse=owner.client.submit(Kind.ROYAL_RUNE_TRANSFORM,foreign,4);
                await(()->owner.rejected(foreignUse),a,b);
                check(owner.f().getInt("energy")==8&&item(owner,stone).getInt("quantity")==3&&item(peer,stone).getInt("quantity")==3,"no energy or physical loss on forged or stale quote");
                commit(a,b,seat,Kind.ROYAL_RUNE_TRANSFORM,source,4);
                check(owner.f().getInt("energy")==4&&peer.f().getInt("energy")==4&&item(owner,stone).getInt("quantity")==2
                        &&item(owner,result).getInt("quantity")==1&&item(peer,result)==null
                        &&item(peer,stone).getInt("royalStoneCost")==-1&&item(owner,result).getBoolean("royalRuneAllowed"),
                        "same shared debit, private exact output, peer insufficient balance, usable native stone");
                due(a,b,1-seat);
                long poor=peer.client.submit(Kind.ROYAL_RUNE_TRANSFORM,foreign,8);
                await(()->peer.rejected(poor),a,b);
                due(a,b,seat);
                long replay=owner.client.submit(Kind.ROYAL_RUNE_TRANSFORM,source,4);await(()->owner.rejected(replay),a,b);
                int output=item(owner,result).getInt("handle"),ring=item(owner,"RingOfKing").getInt("handle"),
                        peerRing=item(peer,"RingOfKing").getInt("handle");
                String original=item(owner,"RingOfKing").getString("royalRuneDetails"),oldPeer=item(peer,"RingOfKing").getString("royalRuneDetails");
                long badRing=owner.client.submit(Kind.ROYAL_RUNE_ENCHANT,output,peerRing);await(()->owner.rejected(badRing),a,b);
                commit(a,b,seat,Kind.ROYAL_RUNE_ENCHANT,output,ring);
                String detail=item(owner,"RingOfKing").getString("royalRuneDetails");
                check(item(owner,result)==null&&!detail.equals(original)&&oldPeer.equals(item(peer,"RingOfKing").getString("royalRuneDetails"))
                        &&owner.f().getInt("energy")==4&&peer.f().getInt("energy")==4&&item(owner,"RuneString1")==null,
                        "native royal output usage no fake spent rune or other side effect");
                owner.close();await(()->peer.f().getBoolean("paused"),peer);
                try(Remote resumed=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(resumed,peer),resumed,peer);
                    check(resumed.f().getInt("energy")==4&&item(resumed,stone).getInt("quantity")==2
                            &&item(resumed,stone).getInt("royalStoneCost")==4&&item(resumed,result)==null
                            &&detail.equals(item(resumed,"RingOfKing").getString("royalRuneDetails")),"reconnect retains exact cost rank sources and ring effect");
                }
                System.out.println("PASS owning dual TCP Rune Expert rank/quote/debit/output/use/reconnect seat="+seat+" actual="+actual);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failure",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }
    public static final class StoneEnchantNetworkSmoke {
        private static JsonValue item(Remote r,String type){return FreemanStarterNetworkSmoke.item(r,type);}
        private static void due(Remote a,Remote b,int seat)throws Exception{FreemanStarterNetworkSmoke.due(a,b,seat);}
        private static void commit(Remote a,Remote b,int seat,Kind kind,int source,int arg)throws Exception{
            FreemanStarterNetworkSmoke.commit(a,b,seat,kind,source,arg);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-stone-enchant-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.StoneEnchantSmoke.fixture(r,seat);
                        server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"stone-enchant-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote owner=seat==0?a:b,peer=seat==0?b:a;due(a,b,seat);
                String stone="StoneOfEnchantment",weapon="Shortsword",armor="LeatherArmor";
                check(item(owner,stone).getBoolean("stoneEnchantAllowed")&&item(peer,stone).getBoolean("stoneEnchantAllowed")
                        &&item(owner,weapon).getBoolean("stoneEnchantTarget")&&item(owner,armor).getBoolean("stoneEnchantTarget")
                        &&!item(owner,"RingOfHaste").getBoolean("stoneEnchantTarget"),"private eligibility");
                int ownSource=item(owner,stone).getInt("handle"),foreignSource=item(peer,stone).getInt("handle"),
                        ownWeapon=item(owner,weapon).getInt("handle"),foreignWeapon=item(peer,weapon).getInt("handle");
                String before=item(owner,weapon).getString("stoneEnchantDetails"),oldPeerWeapon=item(peer,weapon).getString("stoneEnchantDetails"),
                        oldArmor=item(owner,armor).getString("stoneEnchantDetails"),oldPeerArmor=item(peer,armor).getString("stoneEnchantDetails");
                long forged=owner.client.submit(Kind.STONE_ENCHANT,ownSource,foreignWeapon);await(()->owner.rejected(forged),a,b);
                long stolen=owner.client.submit(Kind.STONE_ENCHANT,foreignSource,ownWeapon);await(()->owner.rejected(stolen),a,b);
                long invalid=owner.client.submit(Kind.STONE_ENCHANT,ownSource,item(owner,"RingOfHaste").getInt("handle"));await(()->owner.rejected(invalid),a,b);
                check(item(owner,stone).getInt("quantity")==3&&item(peer,stone).getInt("quantity")==3,"forged choices no item loss");
                commit(a,b,seat,Kind.STONE_ENCHANT,ownSource,ownWeapon);
                String weaponEffect=item(owner,weapon).getString("stoneEnchantDetails");
                check(!before.equals(weaponEffect)&&!weaponEffect.isEmpty()&&oldPeerWeapon.equals(item(peer,weapon).getString("stoneEnchantDetails"))
                        &&item(owner,stone).getInt("quantity")==2&&item(peer,stone).getInt("quantity")==3,
                        "owner actual replacement and exact one-unit debit");
                due(a,b,seat);
                long stale=owner.client.submit(Kind.STONE_ENCHANT,ownSource,ownWeapon);await(()->owner.rejected(stale),a,b);
                int newSource=item(owner,stone).getInt("handle");
                long staleTarget=owner.client.submit(Kind.STONE_ENCHANT,newSource,ownWeapon);await(()->owner.rejected(staleTarget),a,b);
                commit(a,b,seat,Kind.STONE_ENCHANT,newSource,item(owner,armor).getInt("handle"));
                String glyph=item(owner,armor).getString("stoneEnchantDetails");
                check(!oldArmor.equals(glyph)&&!glyph.isEmpty()&&oldPeerArmor.equals(item(peer,armor).getString("stoneEnchantDetails"))
                        &&item(owner,stone).getInt("quantity")==1&&item(peer,stone).getInt("quantity")==3,
                        "owner armor replacement, no other seat side effects");
                owner.close();await(()->peer.f().getBoolean("paused"),peer);
                try(Remote resumed=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(resumed,peer),resumed,peer);
                    check(item(resumed,stone).getInt("quantity")==1&&weaponEffect.equals(item(resumed,weapon).getString("stoneEnchantDetails"))
                            &&glyph.equals(item(resumed,armor).getString("stoneEnchantDetails")),
                            "reconnect retains exact native wearer and backpack effects");
                }
                System.out.println("PASS native ordinary stone dual TCP private source/target/save receipt and reconnect seat="+seat);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failure",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }
    public static final class StoneChoiceNetworkSmoke {
        private static JsonValue item(Remote r,String type){return FreemanStarterNetworkSmoke.item(r,type);}
        private static void due(Remote a,Remote b,int seat)throws Exception{FreemanStarterNetworkSmoke.due(a,b,seat);}
        private static void commit(Remote a,Remote b,int seat,Kind kind,int source,int arg)throws Exception{
            FreemanStarterNetworkSmoke.commit(a,b,seat,kind,source,arg);
        }
        private static void rejected(Remote owner,long seq,Remote a,Remote b)throws Exception{
            check(seq>=0,"actual TCP invalid request sent");
            await(()->owner.rejected(seq)||owner.ack(seq,false),a,b);
        }
        private static String[] choices(Remote owner){
            ArrayList<String> list=new ArrayList<>();for(JsonValue v:owner.f().get("stoneChoices"))list.add(v.asString());
            return list.toArray(new String[0]);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]);boolean random=Boolean.parseBoolean(args[2]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-stone-choice-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.StoneChoiceSmoke.fixture(r,seat,rank,random);
                        server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"stone-choice-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote owner=seat==0?a:b,peer=seat==0?b:a;due(a,b,seat);
                String stone="StoneOfEnchantment",gear=seat==0?"Shortsword":"LeatherArmor";
                String old=item(owner,gear).getString("stoneEnchantDetails"),peerOld=item(peer,gear).getString("stoneEnchantDetails");
                int source=item(owner,stone).getInt("handle"),target=item(owner,gear).getInt("handle");
                commit(a,b,seat,Kind.STONE_ENCHANT,source,target);
                check(item(owner,stone).getInt("quantity")==2&&item(peer,stone).getInt("quantity")==3,"exact one physical stone paid");
                if(rank==0){
                    check(owner.f().getInt("pendingScrollToken")==0&&!old.equals(item(owner,gear).getString("stoneEnchantDetails"))
                            &&peerOld.equals(item(peer,gear).getString("stoneEnchantDetails")),"native seeded randomized instant branch");
                }else{
                    int token=owner.f().getInt("pendingScrollToken");
                    String[] options=choices(owner);
                    check(token>0&&owner.f().getString("pendingScrollType").equals(stone)&&owner.f().getInt("stoneChoiceRank")==rank&&options.length==3
                            &&owner.f().getInt("stoneChoiceTarget")==item(owner,gear).getInt("handle")&&old.equals(item(owner,gear).getString("stoneEnchantDetails"))
                            &&peer.f().getInt("pendingScrollToken")==0&&choices(peer).length==0&&peer.f().getInt("stoneChoiceTarget")==-1,"private real candidate stage and target");
                    due(a,b,seat);
                    int choice=rank==1?2:3,forbidden=rank==1?3:2;
                    if(rank<3)rejected(owner,owner.client.submit(Kind.RESOLVE_PENDING_SCROLL,forbidden,token),a,b);
                    rejected(owner,owner.client.submit(Kind.RESOLVE_PENDING_SCROLL,choice,token+1),a,b);
                    rejected(owner,owner.client.submit(Kind.CANCEL_PENDING_SCROLL,-1,token),a,b);
                    rejected(peer,peer.client.submit(Kind.RESOLVE_PENDING_SCROLL,choice,token),a,b);
                    check(java.util.Arrays.equals(options,choices(owner))&&item(owner,stone).getInt("quantity")==2,"forged choice does not reroll or repay");
                    owner.close();await(()->peer.f().getBoolean("paused"),peer);
                    try(Remote resumed=new Remote(server.port(),seat,seat==0?t0:t1)){
                        Remote first=seat==0?resumed:peer,second=seat==0?peer:resumed;
                        await(()->stable(resumed,peer),resumed,peer);
                        check(resumed.f().getInt("pendingScrollToken")==token&&java.util.Arrays.equals(options,choices(resumed))
                                &&item(resumed,stone).getInt("quantity")==2,"reconnect exact paid candidate stage");
                        due(first,second,seat);
                        float before=player(resumed.f(),seat).getFloat("nextTime");
                        commit(first,second,seat,Kind.RESOLVE_PENDING_SCROLL,choice,token);
                        check(resumed.f().getInt("pendingScrollToken")==0&&choices(resumed).length==0
                                &&item(resumed,stone).getInt("quantity")==2&&item(peer,stone).getInt("quantity")==3
                                &&player(resumed.f(),seat).getFloat("nextTime")==before
                                &&com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.effectName(seat==0,options[choice-1]).equals(item(resumed,gear).getString("stoneEnchantDetails"))
                                &&peerOld.equals(item(peer,gear).getString("stoneEnchantDetails")),"exact actual selected effect once, no extra time or peer change");
                    }
                }
                System.out.println("PASS real dual TCP native stone choices rank="+rank+" random="+random+" seat="+seat);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failure",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }
    public static final class PrincessStarterNetworkSmoke {
        private static JsonValue row(Remote r,int icon){
            for(JsonValue b:r.f().get("selfBuffDetails"))if(b.getInt("icon")==icon)return b;
            return null;
        }
        private static JsonValue at(Remote r,int cell,String type){
            for(JsonValue e:r.f().get("entities"))if(e.getInt("cell")==cell&&type.equals(e.getString("type")))return e;
            return null;
        }
        private static void rank(Remote a,Remote b,int seat,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent t,int rank)throws Exception{
            Remote owner=seat==0?a:b;
            int id=t.ordinal()+1;JsonValue t0=FreemanStarterNetworkSmoke.talent(owner,id);
            check(t0!=null&&t0.getInt("rank")==0&&t0.getBoolean("upgradeAllowed"),"actual native permitted owner talent "+t);
            for(int n=0;n<rank;n++){
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.UPGRADE_TALENT,id,n);
                check(FreemanStarterNetworkSmoke.talent(owner,id).getInt("rank")==n+1,"native wire rank and skill point");
            }
        }
        private static void publicAction(Remote a,Remote b,int seat,Kind kind,int target)throws Exception{
            FreemanStarterNetworkSmoke.due(a,b,seat);
            Remote owner=seat==0?a:b,peer=seat==0?b:a;int id=player(owner.f(),seat).getInt("id");long rev=owner.f().getLong("revision");
            long seq=owner.client.submit(kind,target,0);
            await(()->owner.event(id,kind.name(),rev)!=null&&peer.event(id,kind.name(),rev)!=null,a,b);
            check(owner.event(id,kind.name(),rev).getLong("inputSequence")==seq&&peer.event(id,kind.name(),rev).getLong("inputSequence")==-1,"actual native public action both clients, private input sequence");
            await(()->stable(a,b),a,b);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean march=Boolean.parseBoolean(args[1]),ring=Boolean.parseBoolean(args[2]),actual=args.length>3&&args[3].equals("actual");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();int[] center={-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-princess-starter-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual&&seat==0?HeroClass.PRINCESS:HeroClass.WARRIOR,
                            actual&&seat==1?HeroClass.PRINCESS:HeroClass.MAGE)){
                        center[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.PrincessStarterSmoke.fixture(r,seat,march,ring,false);
                        server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"princess-native-starter-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote owner=seat==0?a:b,peer=seat==0?b:a;
                FreemanStarterNetworkSmoke.due(a,b,seat);
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent meal=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.ENCHANT_MEAL,
                        blade=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.RUNE_BLADE;
                rank(a,b,seat,meal,2);rank(a,b,seat,blade,2);
                check(FreemanStarterNetworkSmoke.talent(peer,meal.ordinal()+1)==null,"no peer native meal rank");
                JsonValue food=null;
                for(JsonValue it:owner.f().get("inventory"))if(it.getBoolean("eatAllowed",false)){food=it;break;}
                check(food!=null,"actual native private ration");
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.EAT_RATION,food.getInt("handle"),0);
                int mealIcon=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.UPGRADE,forwardIcon=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.FORWARD;
                check(row(owner,mealIcon)!=null&&row(owner,mealIcon).getString("metric").equals("5")&&row(peer,mealIcon)==null,"owner private exact native meal charge");
                JsonValue target=at(owner,center[0],"Gnoll");check(target!=null&&at(peer,center[0],"Gnoll")!=null,"both see native target");
                int mobId=target.getInt("id"),hp=target.getInt("hp");
                for(int n=0;n<3&&row(owner,mealIcon).getString("metric").equals("5");n++)publicAction(a,b,seat,Kind.ATTACK,mobId);
                check(row(owner,mealIcon).getString("metric").equals("4")&&at(owner,center[0],"Gnoll").getInt("hp")<hp
                        &&at(owner,center[0],"Gnoll").getInt("hp")==at(peer,center[0],"Gnoll").getInt("hp"),"actual enchanted hit and native mob HP synchronized");
                if(march){
                    check(owner.f().getBoolean("crownUnlocked")&&owner.f().get("availableArmorChoices").size==3
                            &&owner.f().get("availableArmorChoices").getInt(0)==1,"all three audited native Princess armor choices offered");
                    FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.CHOOSE_ARMOR_ABILITY,1,0);
                    rank(a,b,seat,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.SPEEDUP,2);
                    rank(a,b,seat,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.RUN_ATTACK,4);
                    rank(a,b,seat,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.DELAY_TACTIC,3);
                    rank(a,b,seat,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.HEROIC_ENERGY,1);
                    FreemanStarterNetworkSmoke.due(a,b,seat);
                    check(owner.f().getBoolean("armorActionAllowed")&&!owner.f().getBoolean("armorTargeting")&&peer.f().getInt("armorAbility")==0,"private self-cast native ability");
                    float oldCharge=owner.f().getFloat("armorCharge"),cost=owner.f().getFloat("armorChargeUse");
                    FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.ACTIVATE_ARMOR_ABILITY,-1,0);
                    check(row(owner,forwardIcon)!=null&&row(peer,forwardIcon)==null&&owner.f().getFloat("armorCharge")<=oldCharge-cost+1.0f,"exact own native charge cost and forward status");
                    String desc=row(owner,forwardIcon).getString("description");
                    check(desc.contains("75")&&desc.contains("125"),"native owner-specific speed coefficient and cap");
                    int dest=safeAdjacent(owner.f(),seat);
                    check(dest>=0,"safe native neighboring cell");
                    publicAction(a,b,seat,Kind.CELL,dest);
                    check(player(owner.f(),seat).getInt("cell")==dest&&player(peer.f(),seat).getInt("cell")==dest
                            &&row(owner,forwardIcon).getString("description").contains("80"),"actual matching step and original growing owner movement bonus");
                }
                System.out.println("PASS dual TCP real Princess starter/march rank and actions seat="+seat+" march="+march+" ring="+ring+" actual="+actual);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failure",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    public static final class CombatmasterGlyphNetworkSmoke {
        private static JsonValue earthRow(Remote r){
            String name=com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(
                    com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot.Armor.class,"name");
            for(JsonValue row:r.f().get("selfBuffDetails"))if(row.getString("name").equals(name)
                    &&row.getInt("icon")==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.ARMOR)return row;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String type=args[1];boolean actual=args.length>2&&args[2].equals("actual"),earth=type.equals("earth");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            int[] target={-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-combatmaster-glyph-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual&&seat==0?HeroClass.PRINCESS:HeroClass.WARRIOR,
                            actual&&seat==1?HeroClass.PRINCESS:HeroClass.MAGE)){
                        int cell=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.CombatmasterGlyphSmoke.fixture(r,seat,type,!earth);
                        target[0]=com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(cell).id();
                        if(earth)com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.CombatmasterGlyphSmoke.precharge(r,seat,cell);
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.CombatmasterGlyphSmoke.guaranteeNextHit(r.party.heroes()[earth?seat:1-seat]);
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();ready.countDown();}
            },"native-combatmaster-glyph-authority");authority.start();
            if(!ready.await(60,java.util.concurrent.TimeUnit.SECONDS)||failure.get()!=null){
                server.close();authority.join(10000);throw new AssertionError("actual fixture failed",failure.get());
            }
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote owner=seat==0?a:b,peer=seat==0?b:a;
                int bleed=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.BLEEDING;
                if(earth){
                    FreemanStarterNetworkSmoke.due(a,b,seat);
                    JsonValue row=earthRow(owner);
                    check(row!=null&&"NATIVE".equals(row.getString("mode"))&&earthRow(peer)==null,"native own Earthroot metric");
                    int shield=Integer.parseInt(row.getString("metric"));
                    PrincessStarterNetworkSmoke.publicAction(a,b,seat,Kind.ATTACK,target[0]);
                    check(earthRow(owner)!=null&&Integer.parseInt(earthRow(owner).getString("metric"))==shield-3
                            &&earthRow(peer)==null,"actual native attack spends precisely three shield at D1");
                }else{
                    FreemanStarterNetworkSmoke.due(a,b,1-seat);
                    int id=player(owner.f(),seat).getInt("id");
                    StoneChoiceNetworkSmoke.rejected(peer,peer.client.submit(Kind.ATTACK,id,0),a,b);
                    long first=owner.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->owner.ack(first,true),a,b);
                    check(!owner.f().getBoolean("friendlyFire"),"one seat cannot consent for the other");
                    long second=peer.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                    await(()->peer.ack(second,true)&&a.f().getBoolean("friendlyFire")&&b.f().getBoolean("friendlyFire"),a,b);
                    FreemanStarterNetworkSmoke.due(a,b,1-seat);
                    int hp=player(peer.f(),1-seat).getInt("hp"),pos=player(peer.f(),1-seat).getInt("cell");
                    int ownPos=player(owner.f(),seat).getInt("cell"),lvl=player(owner.f(),seat).getInt("heroLevel");
                    PrincessStarterNetworkSmoke.publicAction(a,b,1-seat,Kind.ATTACK,id);
                    if(type.equals("thorn")){
                        check(PrincessStarterNetworkSmoke.row(peer,bleed)!=null&&PrincessStarterNetworkSmoke.row(owner,bleed)==null
                                &&CoopSlimeNetworkSmoke.buff(player(owner.f(),1-seat),"Bleeding")
                                &&CoopSlimeNetworkSmoke.buff(player(peer.f(),1-seat),"Bleeding"),"actual reflected native bleed on consented attacking peer, both views");
                    }else{
                        int newPos=player(peer.f(),1-seat).getInt("cell"),newHp=player(peer.f(),1-seat).getInt("hp");
                        check(newPos!=pos&&newHp<=hp-lvl/2&&player(owner.f(),1-seat).getInt("cell")==newPos
                                &&player(owner.f(),1-seat).getInt("hp")==newHp&&player(owner.f(),seat).getInt("cell")==ownPos,
                                "both real TCP clients see reactive original knockback and half-level damage");
                    }
                }
                System.out.println("PASS native Combatmaster glyph dual TCP "+type+" seat="+seat+" actual="+actual);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failure",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    public static final class CombatmasterNetworkSmoke {
        private static void select(Remote a,Remote b,int seat,int desired,int expected)throws Exception{
            FreemanStarterNetworkSmoke.due(a,b,seat);
            Remote owner=seat==0?a:b,peer=seat==0?b:a;
            float time=player(owner.f(),seat).getFloat("nextTime");
            FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.CHOOSE_FIGHT_STANCE,desired,expected);
            check(owner.f().getInt("fightStance")==desired&&owner.f().getFloat("fightStanceDuration")==0f
                    &&player(owner.f(),seat).getFloat("nextTime")==time&&peer.f().getInt("fightStance")==-1
                    &&peer.f().getFloat("fightStanceDuration")==0f&&!peer.f().getBoolean("fightStanceAllowed"),
                    "actual current owner free action and no peer private stance");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>1&&args[1].equals("actual");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-combatmaster-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual&&seat==0?HeroClass.PRINCESS:HeroClass.WARRIOR,
                            actual&&seat==1?HeroClass.PRINCESS:HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.CombatmasterSmoke.fixture(r,seat,false);
                        server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"native-combatmaster-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote owner=seat==0?a:b,peer=seat==0?b:a;
                FreemanStarterNetworkSmoke.due(a,b,seat);
                int subclass=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.COMBATMASTER.ordinal()+1;
                check(owner.f().getBoolean("masteryUnlocked")&&owner.f().get("availableSubclasses").size==2
                        &&(owner.f().get("availableSubclasses").getInt(0)==subclass||owner.f().get("availableSubclasses").getInt(1)==subclass),"actual native private option");
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.CHOOSE_SUBCLASS,subclass,0);
                JsonValue inspiration=FreemanStarterNetworkSmoke.item(owner,"PotionOfDivineInspiration");
                check(inspiration!=null&&(inspiration.getInt("inspirationTierMask")&4)!=0,"actual native inspiration tier3");
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.USE_INSPIRATION,inspiration.getInt("handle"),3);
                for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent talent:new com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent[]{
                        com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.FLUENT,
                        com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.STANCE_MASTERY,
                        com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.INELEMENT})PrincessStarterNetworkSmoke.rank(a,b,seat,talent,3);
                FreemanStarterNetworkSmoke.due(a,b,1-seat);
                StoneChoiceNetworkSmoke.rejected(peer,peer.client.submit(Kind.CHOOSE_FIGHT_STANCE,1,0),a,b);
                FreemanStarterNetworkSmoke.due(a,b,seat);
                StoneChoiceNetworkSmoke.rejected(owner,owner.client.submit(Kind.CHOOSE_FIGHT_STANCE,1,2),a,b);
                check(owner.f().getInt("fightStance")==0,"stale expected rejected");
                select(a,b,seat,1,0);
                int haste=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HASTE,
                        coordination=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.STANCECOORDINATION,
                        stanceIcon=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.INVASION;
                check(PrincessStarterNetworkSmoke.row(owner,haste)!=null&&PrincessStarterNetworkSmoke.row(peer,haste)==null
                        &&PrincessStarterNetworkSmoke.row(owner,stanceIcon).getString("mode").equals("NATIVE"),"private actual native buff descriptions");
                select(a,b,seat,0,1);
                check(!owner.f().getBoolean("fightStanceAllowed")&&PrincessStarterNetworkSmoke.row(owner,coordination)!=null
                        &&PrincessStarterNetworkSmoke.row(peer,coordination)==null,"native personal rapid-switch cooldown");
                StoneChoiceNetworkSmoke.rejected(owner,owner.client.submit(Kind.CHOOSE_FIGHT_STANCE,2,0),a,b);
                for(int n=0;n<25&&!owner.f().getBoolean("fightStanceAllowed");n++)
                    PrincessStarterNetworkSmoke.publicAction(a,b,seat,Kind.WAIT,-1);
                check(owner.f().getBoolean("fightStanceAllowed"),"native cooldown advances via scheduled wait");
                select(a,b,seat,2,0);
                check(PrincessStarterNetworkSmoke.row(owner,com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.PARRY)!=null,
                        "native parry owner projection");
                System.out.println("PASS actual dual TCP native Combatmaster seat="+seat+" actual="+actual);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failure",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    public static final class RunemageAdvancedNetworkSmoke {
        private static JsonValue entity(Remote r,int id){
            for(JsonValue e:r.f().get("entities"))if(e.getInt("id")==id)return e;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String type=args[1];boolean actual=args.length>2&&args[2].equals("actual"),convert=type.equals("convert");
            String effect=convert?"corrupting":type;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            int[] ids={-1,-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-advanced-rune-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual?HeroClass.PRINCESS:HeroClass.WARRIOR,actual?HeroClass.PRINCESS:HeroClass.MAGE)){
                        int cell=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.RunemageAdvancedSmoke.fixture(r,seat,effect,convert);
                        ids[0]=com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(cell).id();
                        for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                            if(m.id()!=ids[0]&&m.getClass().getSimpleName().equals("RuneAuditGnoll"))ids[1]=m.id();
                        if(ids[1]<0)throw new AssertionError("native area target missing");
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();ready.countDown();}
            },"advanced-rune-authority");authority.start();
            if(!ready.await(60,java.util.concurrent.TimeUnit.SECONDS)||failure.get()!=null){
                server.close();authority.join(10000);throw new AssertionError("native rune fixture failed",failure.get());
            }
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote owner=seat==0?a:b,peer=seat==0?b:a;
                FreemanStarterNetworkSmoke.due(a,b,seat);
                JsonValue original=entity(owner,ids[0]);check(original!=null,"actual visible attack target");
                int hp=original.getInt("hp"),start=original.getInt("cell"),peerHP=player(peer.f(),1-seat).getInt("hp");
                JsonValue secondary=entity(owner,ids[1]);int secondaryHP=secondary==null?-1:secondary.getInt("hp");
                PrincessStarterNetworkSmoke.publicAction(a,b,seat,Kind.ATTACK,ids[0]);
                JsonValue target=entity(owner,ids[0]),targetOther=entity(peer,ids[0]);
                check(target!=null,"actual attack target remains visible");
                if(convert){
                    check(target.getInt("summonOwnerSlot")==seat&&!target.getBoolean("hostile")
                            &&targetOther!=null&&targetOther.getInt("summonOwnerSlot")==seat&&!targetOther.getBoolean("hostile"),
                            "actual native converted owner on both TCP participants");
                    check(target.getInt("hp")==targetOther.getInt("hp")&&target.getInt("hp")>=target.getInt("maxHp")-Math.max(1,target.getInt("maxHp")/100)
                            &&PrincessArmorNetworkSmoke.buff(target,"Corruption"),
                            "native full healing followed only by at most one actual corruption tick: "+target.getInt("hp"));
                }else{
                    check(target.getInt("runeMarkOwners")==1<<seat&&(targetOther==null||targetOther.getInt("runeMarkOwners")==1<<seat),
                            "actual native special enchant owner mark; no leaked unseen actor");
                    if(effect.equals("elastic"))check(target.getInt("cell")!=start,"actual native enchant displacement");
                    if(effect.equals("vorpal"))check(target.getInt("hp")<=hp&&PrincessArmorNetworkSmoke.buff(target,"Bleeding"),"actual delayed bleeding from original Vorpal");
                    if(effect.equals("shocking"))check(secondaryHP>0&&entity(owner,ids[1]).getInt("hp")<secondaryHP
                            &&player(peer.f(),1-seat).getInt("hp")==peerHP,"actual native chain secondary damage, partner safe");
                    int surge=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.UPGRADE;
                    FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.ZAP_WAND,RunemageNetworkSmoke.wand(owner,0),target.getInt("cell"));
                    target=entity(owner,ids[0]);targetOther=entity(peer,ids[0]);
                    check(target!=null&&target.getInt("runeMarkOwners")==1<<seat
                            &&(targetOther==null||target.getInt("hp")==targetOther.getInt("hp"))
                            &&PrincessStarterNetworkSmoke.row(owner,surge)!=null&&PrincessStarterNetworkSmoke.row(peer,surge)==null,
                            "actual first special rune detonation, private owner surge and shared hp when visible");
                    check(player(peer.f(),1-seat).getInt("hp")==peerHP,"actual default safe area");
                    if(effect.equals("vorpal"))check(PrincessArmorNetworkSmoke.buff(entity(owner,ids[1]),"Bleeding"),"native area rune bleeding visible");
                    if(effect.equals("shocking"))check(CoopSlimeHazardsNetworkSmoke.hazard(owner.f(),target.getInt("cell"),1048576),"native rune electricity field visible");
                }
                System.out.println("PASS advanced native rune dual TCP "+type+" seat="+seat+" actual="+actual);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failure",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    public static final class RunemageNetworkSmoke {
        private static JsonValue mob(Remote r,int center){
            for(JsonValue e:r.f().get("entities"))if(e.getInt("cell")==center&&"RuneAuditGnoll".equals(e.getString("type")))return e;
            throw new AssertionError("visible native mob");
        }
        private static int wand(Remote r,int level){
            for(JsonValue it:r.f().get("inventory"))if("WandOfMagicMissile".equals(it.getString("knownType",""))&&it.getInt("displayedLevel")==level)
                return it.getInt("handle");
            throw new AssertionError("native private physical wand");
        }
        private static void train(Remote a,Remote b,int seat)throws Exception{
            Remote owner=seat==0?a:b;
            FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.CHOOSE_SUBCLASS,com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.RUNEMAGE.ordinal()+1,0);
            JsonValue inspiration=FreemanStarterNetworkSmoke.item(owner,"PotionOfDivineInspiration");
            FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.USE_INSPIRATION,inspiration.getInt("handle"),3);
            for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent talent:new com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent[]{
                    com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.DARKMARK,
                    com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.RUNE_BLAST,
                    com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.RUNE_SURGE})PrincessStarterNetworkSmoke.rank(a,b,seat,talent,3);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>1&&args[1].equals("actual");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            int[] center={-1};
            java.util.concurrent.CountDownLatch fixtureReady=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-runemage-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual?HeroClass.PRINCESS:HeroClass.WARRIOR,actual?HeroClass.PRINCESS:HeroClass.MAGE)){
                        center[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.RunemageSmoke.fixture(r,seat);
                        fixtureReady.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();fixtureReady.countDown();}
            },"native-runemage-authority");authority.start();
            if(!fixtureReady.await(60,java.util.concurrent.TimeUnit.SECONDS)||failure.get()!=null){server.close();authority.join(10000);throw new AssertionError("native Princess fixture failed before wire",failure.get());}
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote owner=seat==0?a:b,peer=seat==0?b:a;
                train(a,b,seat);train(a,b,1-seat);
                int id=mob(owner,center[0]).getInt("id"),ownMask=1<<seat,peerMask=1<<(1-seat);
                for(int n=0;n<4&&mob(owner,center[0]).getInt("runeMarkOwners")==0;n++)
                    PrincessStarterNetworkSmoke.publicAction(a,b,seat,Kind.ATTACK,id);
                check(mob(owner,center[0]).getInt("runeMarkOwners")==ownMask&&mob(peer,center[0]).getInt("runeMarkOwners")==ownMask,
                        "actual native owner mark on both visible screens");
                FreemanStarterNetworkSmoke.commit(a,b,1-seat,Kind.ZAP_WAND,wand(peer,0),center[0]);
                check(mob(owner,center[0]).getInt("runeMarkOwners")==ownMask&&PrincessStarterNetworkSmoke.row(peer,com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.UPGRADE)==null,
                        "peer ordinary wand did not trigger other's mark");
                for(int n=0;n<4&&mob(peer,center[0]).getInt("runeMarkOwners")!=3;n++)
                    PrincessStarterNetworkSmoke.publicAction(a,b,1-seat,Kind.ATTACK,id);
                check(mob(owner,center[0]).getInt("runeMarkOwners")==3&&mob(peer,center[0]).getInt("runeMarkOwners")==3,
                        "native two independent mark owners on same actor");
                int peerHP=player(peer.f(),1-seat).getInt("hp"),surge=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.UPGRADE;
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.ZAP_WAND,wand(owner,0),center[0]);
                check(mob(owner,center[0]).getInt("runeMarkOwners")==3&&mob(peer,center[0]).getInt("runeMarkOwners")==3
                        &&PrincessStarterNetworkSmoke.row(owner,surge)!=null&&PrincessStarterNetworkSmoke.row(owner,surge).getString("mode").equals("NATIVE")
                        &&PrincessStarterNetworkSmoke.row(peer,surge)==null&&player(peer.f(),1-seat).getInt("hp")==peerHP,
                        "native first blast kept both marks, own surge and no partner damage");
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.ZAP_WAND,wand(owner,1),center[0]);
                check(mob(owner,center[0]).getInt("runeMarkOwners")==peerMask&&mob(peer,center[0]).getInt("runeMarkOwners")==peerMask,
                        "second actual wand consumed only owner's native mark");
                FreemanStarterNetworkSmoke.commit(a,b,1-seat,Kind.ZAP_WAND,wand(peer,1),center[0]);
                check(PrincessStarterNetworkSmoke.row(peer,surge)!=null&&mob(owner,center[0]).getInt("runeMarkOwners")==peerMask,
                        "partner actual wand detonates their own mark independently");
                check(mob(owner,center[0]).getInt("hp")==mob(peer,center[0]).getInt("hp"),"native damage result synchronized");
                System.out.println("PASS actual dual TCP native Runemage seat="+seat+" actual="+actual);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failure",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    public static final class PrincessArmorNetworkSmoke {
        private static JsonValue mob(Remote r,int cell){
            for(JsonValue e:r.f().get("entities"))if(e.getInt("cell")==cell&&"RuneAuditGnoll".equals(e.getString("type")))return e;
            return null;
        }
        private static JsonValue edge(Remote r,int center){
            for(JsonValue e:r.f().get("entities"))if(e.getInt("cell")!=center&&"RuneAuditGnoll".equals(e.getString("type")))return e;
            throw new AssertionError("visible other native enemy");
        }
        private static boolean buff(JsonValue entity,String name){
            if(entity==null)return false;
            for(JsonValue row:entity.get("buffs"))if(name.equals(row.asString()))return true;
            return false;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean taboo=Boolean.parseBoolean(args[1]),actual=args.length>2&&args[2].equals("actual");
            boolean charged=taboo&&args.length>3&&args[3].equals("charged");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            int[] center={-1};
            java.util.concurrent.CountDownLatch fixtureReady=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-princess-armor-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual&&seat==0?HeroClass.PRINCESS:HeroClass.WARRIOR,
                            actual&&seat==1?HeroClass.PRINCESS:HeroClass.MAGE)){
                        center[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.PrincessArmorSmoke.fixture(r,seat,taboo,!taboo);
                        if(charged)com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.PrincessArmorSmoke.prechargeTaboo(r,seat);
                        fixtureReady.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();fixtureReady.countDown();}
            },"native-princess-armor-authority");authority.start();
            if(!fixtureReady.await(60,java.util.concurrent.TimeUnit.SECONDS)||failure.get()!=null){server.close();authority.join(10000);throw new AssertionError("native Princess fixture failed before wire",failure.get());}
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote owner=seat==0?a:b,peer=seat==0?b:a;
                FreemanStarterNetworkSmoke.due(a,b,seat);
                check(owner.f().getBoolean("crownUnlocked")&&owner.f().getBoolean("masteryUnlocked")&&owner.f().get("availableArmorChoices").size==(charged?0:3),
                        "actual complete choice set from physical native Crown and mask");
                int subclass=(taboo?com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.RUNEMAGE:
                        com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.COMBATMASTER).ordinal()+1;
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.CHOOSE_SUBCLASS,subclass,0);
                PrincessStarterNetworkSmoke.rank(a,b,seat,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.RING_BOND,3);
                check(FreemanStarterNetworkSmoke.talent(peer,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.RING_BOND.ordinal()+1)==null,
                        "other native class has no private RingBond rank");
                if(!charged)FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.CHOOSE_ARMOR_ABILITY,taboo?2:3,0);
                JsonValue inspiration=FreemanStarterNetworkSmoke.item(owner,"PotionOfDivineInspiration");
                check(inspiration!=null&&(inspiration.getInt("inspirationTierMask")&8)!=0,"actual legal native tier4 inspiration");
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.USE_INSPIRATION,inspiration.getInt("handle"),4);
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent[] talents=taboo?
                        new com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent[]{
                                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.ELEMENT_CURSE,
                                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.AFFLICTED_ILLNESS,
                                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.SPREAD_PAIN}:
                        new com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent[]{
                                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.KING_GAZE,
                                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.KING_POWER,
                                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.KING_MIGHT};
                for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent talent:talents)PrincessStarterNetworkSmoke.rank(a,b,seat,talent,4);
                FreemanStarterNetworkSmoke.due(a,b,seat);
                check(owner.f().getInt("armorAbility")== (taboo?2:3)&&owner.f().getBoolean("armorActionAllowed")&&owner.f().getBoolean("armorTargeting")
                        &&peer.f().getInt("armorAbility")==0,"native private targeted ability");
                int id=mob(owner,center[0]).getInt("id"),peerHP=player(peer.f(),1-seat).getInt("hp");
                StoneChoiceNetworkSmoke.rejected(owner,owner.client.submit(Kind.TARGET_ARMOR_ABILITY,player(peer.f(),1-seat).getInt("cell"),0),a,b);
                if(taboo){
                    for(int n=0;n<4&&mob(owner,center[0]).getInt("runeMarkOwners")==0;n++)PrincessStarterNetworkSmoke.publicAction(a,b,seat,Kind.ATTACK,id);
                    check(mob(owner,center[0]).getInt("runeMarkOwners")==1<<seat,"real own rune mark before native curse");
                }else{
                    FreemanStarterNetworkSmoke.due(a,b,seat);
                    StoneChoiceNetworkSmoke.rejected(owner,owner.client.submit(Kind.TARGET_ARMOR_ABILITY,edge(owner,center[0]).getInt("cell"),0),a,b);
                }
                FreemanStarterNetworkSmoke.due(a,b,seat);
                float charge=owner.f().getFloat("armorCharge"),cost=owner.f().getFloat("armorChargeUse");
                PrincessStarterNetworkSmoke.publicAction(a,b,seat,Kind.TARGET_ARMOR_ABILITY,center[0]);
                if(taboo){
                    JsonValue e=mob(owner,center[0]),ep=mob(peer,center[0]);
                    check(e!=null&&ep!=null&&e.getInt("runeMarkOwners")==0&&ep.getInt("runeMarkOwners")==0
                            &&buff(e,"Weakness")&&buff(e,"Vulnerable")&&buff(e,"Hex")&&buff(e,"Poison")&&buff(e,"Bleeding")&&buff(e,"Roots")&&buff(e,"Cripple")
                            &&buff(ep,"Bleeding")&&buff(edge(owner,center[0]),"Weakness")==charged&&Math.abs(owner.f().getFloat("armorCharge")-(charge-cost))<.3f,
                            "actual native targeted taboo on both frames, owner rune consumed, radius4 spread only at full charge");
                }else{
                    JsonValue killed=mob(owner,center[0]);
                    check((killed==null||killed.getInt("hp")==0)&&buff(edge(owner,center[0]),"Disarm")&&buff(edge(peer,center[0]),"Disarm")
                            &&PrincessStarterNetworkSmoke.row(owner,com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.MIND_VISION)!=null
                            &&PrincessStarterNetworkSmoke.row(peer,com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.MIND_VISION)==null
                            &&Math.abs(owner.f().getFloat("armorCharge")-(charge-cost+20f))<.3f,
                            "actual native King Blade kill and exactly twenty charge refund, visible enemy disarm on both screens");
                }
                check(player(peer.f(),1-seat).getInt("hp")==peerHP&&peer.f().getInt("armorAbility")==0,
                        "native other player unharmed and retains own equipment");
                System.out.println("PASS real TCP Princess armor + RingBond seat="+seat+" taboo="+taboo+" actual="+actual+" charged="+charged);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failure",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    public static final class RoyalStoneChoiceNetworkSmoke {
        private static JsonValue item(Remote r,String type){return FreemanStarterNetworkSmoke.item(r,type);}
        private static String detail(Remote owner,String gear,boolean royal){
            return item(owner,gear).getString(royal?"royalRuneDetails":"stoneEnchantDetails");
        }
        private static void paid(Remote owner,Remote peer,boolean rune){
            check(item(owner,"RuneString").getInt("quantity")== (rune?2:3)
                    &&item(peer,"RuneString").getInt("quantity")==3
                    &&item(owner,"StoneOfEnchantment").getInt("quantity")== (rune?3:2)
                    &&item(peer,"StoneOfEnchantment").getInt("quantity")==3,"private exact source counts");
            boolean foundOwner=false,foundPeer=false;
            for(JsonValue row:owner.f().get("inventory"))if("RuneString1".equals(row.getString("knownType",""))){foundOwner=true;check(row.getInt("quantity")==1,"one spent rune string");}
            for(JsonValue row:peer.f().get("inventory"))if("RuneString1".equals(row.getString("knownType","")))foundPeer=true;
            check(foundOwner==rune&&!foundPeer,"spent physical source projected only for correct owner");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]);boolean royal=Boolean.parseBoolean(args[2]),
                    rune=Boolean.parseBoolean(args[3]),weapon=Boolean.parseBoolean(args[4]),random=Boolean.parseBoolean(args[5]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-royal-choice-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.RoyalStoneChoiceSmoke.fixture(r,seat,rank,random,royal);
                        server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"royal-native-choice-authority"); authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote owner=seat==0?a:b,peer=seat==0?b:a;
                StoneChoiceNetworkSmoke.due(a,b,seat);
                String source=rune?"RuneString":"StoneOfEnchantment",gear=royal?"RingOfKing":weapon?"Shortsword":"LeatherArmor";
                String old=detail(owner,gear,royal),peerOld=detail(peer,gear,royal);
                Kind kind=royal?(weapon?Kind.ROYAL_RUNE_ENCHANT:Kind.ROYAL_RUNE_GLYPH):Kind.STONE_ENCHANT;
                check(item(owner,source).getBoolean(royal?"royalRuneAllowed":"stoneEnchantAllowed"),"actual private source permission");
                StoneChoiceNetworkSmoke.rejected(owner,owner.client.submit(kind,item(owner,source).getInt("handle"),item(peer,gear).getInt("handle")),a,b);
                StoneChoiceNetworkSmoke.commit(a,b,seat,kind,item(owner,source).getInt("handle"),item(owner,gear).getInt("handle"));
                paid(owner,peer,rune);
                if(rank==0){
                    check(owner.f().getInt("pendingScrollToken")==0&&!old.equals(detail(owner,gear,royal))&&peerOld.equals(detail(peer,gear,royal)),
                            "native randomized exact output no pending");
                }else{
                    int token=owner.f().getInt("pendingScrollToken");String[] options=StoneChoiceNetworkSmoke.choices(owner);
                    check(token>0&&owner.f().getString("pendingScrollType").equals(source)&&owner.f().getInt("stoneChoiceRank")==rank
                            &&owner.f().getBoolean("stoneChoiceWeapon")==weapon&&owner.f().getBoolean("stoneChoiceRoyal")==royal&&options.length==3
                            &&owner.f().getInt("stoneChoiceTarget")==item(owner,gear).getInt("handle")&&old.equals(detail(owner,gear,royal))
                            &&peer.f().getInt("pendingScrollToken")==0&&StoneChoiceNetworkSmoke.choices(peer).length==0&&!peer.f().getBoolean("stoneChoiceRoyal"),
                            "private exact original owner branch, three locked candidates and untouched physical gear");
                    StoneChoiceNetworkSmoke.due(a,b,seat);
                    int chosen=rank==1?2:3,forbidden=rank==1?3:2;
                    if(rank<3)StoneChoiceNetworkSmoke.rejected(owner,owner.client.submit(Kind.RESOLVE_PENDING_SCROLL,forbidden,token),a,b);
                    StoneChoiceNetworkSmoke.rejected(owner,owner.client.submit(Kind.RESOLVE_PENDING_SCROLL,chosen,token+1),a,b);
                    StoneChoiceNetworkSmoke.rejected(peer,peer.client.submit(Kind.RESOLVE_PENDING_SCROLL,chosen,token),a,b);
                    check(java.util.Arrays.equals(options,StoneChoiceNetworkSmoke.choices(owner)),"forged request cannot reroll native options");
                    owner.close();await(()->peer.f().getBoolean("paused"),peer);
                    try(Remote resumed=new Remote(server.port(),seat,seat==0?t0:t1)){
                        Remote first=seat==0?resumed:peer,second=seat==0?peer:resumed;
                        await(()->stable(resumed,peer),resumed,peer);
                        check(resumed.f().getInt("pendingScrollToken")==token&&java.util.Arrays.equals(options,StoneChoiceNetworkSmoke.choices(resumed))
                                &&resumed.f().getBoolean("stoneChoiceRoyal")==royal,"reconnect original paid candidate and exact branch unchanged");
                        StoneChoiceNetworkSmoke.due(first,second,seat);
                        float before=player(resumed.f(),seat).getFloat("nextTime");
                        StoneChoiceNetworkSmoke.commit(first,second,seat,Kind.RESOLVE_PENDING_SCROLL,chosen,token);
                        String expected=com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.effectName(weapon,options[chosen-1]);
                        check(resumed.f().getInt("pendingScrollToken")==0&&StoneChoiceNetworkSmoke.choices(resumed).length==0
                                &&player(resumed.f(),seat).getFloat("nextTime")==before
                                &&(royal?detail(resumed,gear,true).contains(expected):detail(resumed,gear,false).equals(expected))
                                &&peerOld.equals(detail(peer,gear,royal)),"exact selected native effect once; no extra actor time or peer mutation");
                        paid(resumed,peer,rune);
                    }
                }
                System.out.println("PASS dual TCP native royal/rune string seat="+seat+" rank="+rank+" royal="+royal+" rune="+rune+" weapon="+weapon+" shuffled="+random);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failure",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }
    public static final class RatmogrifyNetworkSmoke {
        private static JsonValue entityAt(JsonValue f,int cell,String type){
            for(JsonValue e:f.get("entities"))if(e.getInt("cell")==cell&&type.equals(e.getString("type")))return e;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            int[] target={-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-rat-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        target[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRuntimeMobSmoke.RatmogrifySmoke.fixture(run,slot);
                        server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"rat-authority");authority.start();
            try(Remote x=new Remote(server.port(),0,t0);Remote y=new Remote(server.port(),1,t1)){
                Remote own=slot==0?x:y,mate=slot==0?y:x;
                reachTurn(x,y,1-slot);
                check(own.f().getBoolean("armorActionAllowed")&&own.f().getBoolean("armorTargeting")&&!mate.f().getBoolean("armorActionAllowed"),"strict owner ability permission");
                long invalid=mate.client.submit(Kind.TARGET_ARMOR_ABILITY,target[0],0);
                await(()->mate.rejected(invalid),x,y);
                reachTurn(x,y,slot);
                check(entityAt(own.f(),target[0],"Gnoll")!=null&&entityAt(mate.f(),target[0],"Gnoll")!=null,"both views native target");
                int actor=player(own.f(),slot).getInt("id");long rev=own.f().getLong("revision");
                float charge=own.f().getFloat("armorCharge"),cost=own.f().getFloat("armorChargeUse");
                own.client.submit(Kind.TARGET_ARMOR_ABILITY,target[0],0);
                await(()->own.event(actor,"TARGET_ARMOR_ABILITY",rev)!=null&&mate.event(actor,"TARGET_ARMOR_ABILITY",rev)!=null,x,y);
                JsonValue a=entityAt(own.f(),target[0],"TransmogRat"),b=entityAt(mate.f(),target[0],"TransmogRat");
                check(a!=null&&b!=null&&a.getInt("id")==b.getInt("id")&&a.getInt("hp")==40
                        &&a.getInt("summonOwnerSlot")==-1&&a.getBoolean("hostile")&&Math.abs(own.f().getFloat("armorCharge")-(charge-cost))<.002f,
                        "both TCP seats observe same hostile transformed native actor and private charge");
                System.out.println("PASS two TCP seats native Ratmogrify target/charge seat="+slot);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority error",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    /** New native boss-talent followers, both real TCP views and reconnect. */
    public static final class RatFollowersNetworkSmoke {
        private static Map<Integer,JsonValue> followers(Remote r,int slot){
            Map<Integer,JsonValue> result=new HashMap<>();
            int rats=0;
            for(JsonValue entity:r.f().get("entities")){
                String type=entity.getString("type");
                if(!type.equals("ReinforcementRat")&&!type.equals("MonkFollower")&&!type.equals("WarlockFollower"))continue;
                check(entity.getInt("summonOwnerSlot")==slot&&!entity.getBoolean("hostile")&&entity.getInt("hp")>0,
                        "allied native follower owner projected");
                if(type.equals("ReinforcementRat"))rats++;
                check(result.put(entity.getInt("id"),entity)==null,"no duplicate wire actor");
            }
            if(result.size()==4)check(rats==2,"two native reinforcement rats and two native talent followers");
            return result;
        }
        private static void same(Map<Integer,JsonValue> a,Map<Integer,JsonValue> b){
            check(a.size()==4&&a.keySet().equals(b.keySet()),"same four native summons on both seats");
            for(int id:a.keySet())check(a.get(id).getString("type").equals(b.get(id).getString("type"))
                    &&a.get(id).getInt("hp")==b.get(id).getInt("hp"),"same physical follower type and HP");
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-rat-follower-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopRuntimeMobSmoke.RatFollowersSmoke.fixture(run,slot);
                        server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"rat-follower-authority");authority.start();
            try(Remote x=new Remote(server.port(),0,t0);Remote y=new Remote(server.port(),1,t1)){
                Remote own=slot==0?x:y,peer=slot==0?y:x;
                FreemanStarterNetworkSmoke.due(x,y,1-slot);
                check(own.f().getBoolean("armorActionAllowed")&&own.f().getBoolean("armorTargeting")&&!peer.f().getBoolean("armorActionAllowed"),"actual owner-only ability");
                long denied=peer.client.submit(Kind.TARGET_ARMOR_ABILITY,player(peer.f(),1-slot).getInt("cell"),0);
                await(()->peer.rejected(denied),x,y);
                check(followers(own,slot).isEmpty()&&followers(peer,slot).isEmpty(),"unauthorized attempt spawns no actors");
                FreemanStarterNetworkSmoke.due(x,y,slot);
                int actor=player(own.f(),slot).getInt("id"),cell=player(own.f(),slot).getInt("cell");
                long rev=own.f().getLong("revision");
                float charge=own.f().getFloat("armorCharge"),cost=own.f().getFloat("armorChargeUse");
                long seq=own.client.submit(Kind.TARGET_ARMOR_ABILITY,cell,0);
                await(()->own.event(actor,"TARGET_ARMOR_ABILITY",rev)!=null&&peer.event(actor,"TARGET_ARMOR_ABILITY",rev)!=null&&stable(x,y),x,y);
                JsonValue a=own.event(actor,"TARGET_ARMOR_ABILITY",rev),b=peer.event(actor,"TARGET_ARMOR_ABILITY",rev);
                check(a.getLong("actionId")==b.getLong("actionId")&&a.getLong("inputSequence")==seq&&b.getLong("inputSequence")==-1,
                        "same authoritative cast, owner-only sequence");
                Map<Integer,JsonValue> ownEntities=followers(own,slot),peerEntities=followers(peer,slot);
                same(ownEntities,peerEntities);
                // The native charge buff can act before the next stable decision.
                // Check the actual cast frame, not the later recharged snapshot.
                JsonValue cast=null;
                for(JsonValue packet:own.packets)if("frame".equals(packet.getString("type"))
                        &&packet.getLong("revision")>rev&&packet.get("event").getLong("actionId")==a.getLong("actionId")){
                    cast=packet;break;
                }
                check(cast!=null&&Math.abs(cast.getFloat("armorCharge")-(charge-cost))<.002f,"one original native charge cost");
                float remaining=own.f().getFloat("armorCharge");
                own.close();await(()->peer.f().getBoolean("paused"),peer);
                try(Remote back=new Remote(server.port(),slot,slot==0?t0:t1)){
                    await(()->stable(peer,back),peer,back);
                    same(ownEntities,followers(back,slot));same(ownEntities,followers(peer,slot));
                    check(Math.abs(back.f().getFloat("armorCharge")-remaining)<.002f,"no duplicate cast or charge following reconnect");
                }
                System.out.println("PASS real TCP native reinforcement/follower identities, ownership, one cast and reconnect seat="+slot);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority error",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    /** Authenticated private blueprint and public exact native model identity. */
    public static final class CombatDroneNetworkSmoke {
        private static JsonValue tool(Remote r){return FreemanStarterNetworkSmoke.item(r,"InstructionTool");}
        private static JsonValue drone(Remote r,int owner,String type){
            for(JsonValue e:r.f().get("entities"))if(type.equals(e.getString("type"))&&e.getInt("summonOwnerSlot")==owner)return e;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),model=Integer.parseInt(args[1]);
            boolean actual=args.length>2&&"actual".equals(args[2]);
            String type=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.CombatDroneSmoke.MODELS[model-1];
            String scrollType=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.CombatDroneSmoke.scrollType(model);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-drone-model-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,actual?HeroClass.DM400:HeroClass.WARRIOR,actual?HeroClass.DM400:HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.CombatDroneSmoke.fixture(run,seat,model,actual);
                        ready.countDown();server.serve(run);
                    }
                }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}
            },"combat-drone-authority");authority.start();
            check(ready.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native AT400 authority ready "+failure.get());
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote own=seat==0?a:b,peer=seat==0?b:a;
                int quick=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.QUICK_TOOL.ordinal()+1;
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.UPGRADE_TALENT,quick,0);
                FreemanStarterNetworkSmoke.commit(a,b,1-seat,Kind.UPGRADE_TALENT,quick,0);
                FreemanStarterNetworkSmoke.due(a,b,seat);
                long denied=own.client.submit(Kind.DRONE_MAKE,tool(own).getInt("handle"),model);
                await(()->own.rejected(denied)||own.ack(denied,false),a,b);
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.DRONE_MAKE,tool(own).getInt("handle"),0);
                FreemanStarterNetworkSmoke.commit(a,b,1-seat,Kind.DRONE_MAKE,tool(peer).getInt("handle"),0);
                int original=drone(own,seat,"Drone").getInt("id"),otherId=drone(own,1-seat,"Drone").getInt("id");
                JsonValue scroll=FreemanStarterNetworkSmoke.item(own,scrollType),foreign=FreemanStarterNetworkSmoke.item(peer,scrollType);
                check(scroll.getBoolean("droneScrollAllowed")&&foreign.getBoolean("droneScrollAllowed"),"native private identified blueprint scroll permissions");
                FreemanStarterNetworkSmoke.due(a,b,seat);
                long wrong=own.client.submit(Kind.DRONE_UPGRADE,tool(own).getInt("handle"),foreign.getInt("handle"));
                await(()->own.rejected(wrong)||own.ack(wrong,false),a,b);
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.DRONE_UPGRADE,tool(own).getInt("handle"),scroll.getInt("handle"));
                JsonValue first=drone(own,seat,type),seen=drone(peer,seat,type);
                check(first!=null&&seen!=null&&first.getInt("id")==seen.getInt("id")&&first.getInt("id")!=original
                        &&(type+"Sprite").equals(first.getString("spriteType"))&&drone(own,seat,"Drone")==null
                        &&drone(peer,1-seat,"Drone").getInt("id")==otherId&&tool(own).getInt("droneBlueprintMask")==1<<(model-1)
                        &&tool(peer).getInt("droneBlueprintMask")==0&&FreemanStarterNetworkSmoke.item(own,scrollType)==null
                        &&FreemanStarterNetworkSmoke.item(peer,scrollType)!=null,"one physical program, exact public model, independent private blueprint");
                int id=first.getInt("id");
                FreemanStarterNetworkSmoke.due(a,b,seat);
                long base=own.client.submit(Kind.DRONE_MAKE,tool(own).getInt("handle"),0);
                await(()->own.rejected(base)||own.ack(base,false),a,b);
                // Recover one original charge using the real tool scroll upgrade, then build the new model.
                JsonValue upgrade=FreemanStarterNetworkSmoke.item(own,"ScrollOfUpgrade");
                // A rank is needed only if the second model costs more than current charge.
                if(!tool(own).getBoolean("droneMakeAllowed")){
                    int recover=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.RECOVER_CHARGE.ordinal()+1;
                    FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.UPGRADE_TALENT,recover,0);
                    FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.DRONE_UPGRADE,tool(own).getInt("handle"),upgrade.getInt("handle"));
                }
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.DRONE_MAKE,tool(own).getInt("handle"),model);
                HashSet<Integer> ids=new HashSet<>();
                for(JsonValue e:own.f().get("entities"))if(type.equals(e.getString("type"))&&e.getInt("summonOwnerSlot")==seat)ids.add(e.getInt("id"));
                check(ids.size()==2&&ids.contains(id),"original second manufacturing actor");
                FreemanStarterNetworkSmoke.due(a,b,seat);
                long bad=own.client.submit(Kind.DRONE_RECYCLE,tool(own).getInt("handle"),otherId);
                await(()->own.rejected(bad)||own.ack(bad,false),a,b);
                own.close();await(()->peer.f().getBoolean("paused"),peer);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(peer,back),peer,back);
                    check(tool(back).getInt("droneBlueprintMask")==1<<(model-1)&&tool(peer).getInt("droneBlueprintMask")==0
                            &&ids.contains(drone(back,seat,type).getInt("id"))&&drone(back,1-seat,"Drone").getInt("id")==otherId,
                            "reconnect retains same private blueprint and original models");
                }
                System.out.println("PASS native combat drone TCP "+type+" seat="+seat);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }
    /** Authenticated private blueprint and public exact native model identity. */
    public static final class AuxiliaryDroneNetworkSmoke {
        private static JsonValue tool(Remote r){return FreemanStarterNetworkSmoke.item(r,"InstructionTool");}
        private static JsonValue drone(Remote r,int owner,String type){
            for(JsonValue e:r.f().get("entities"))if(type.equals(e.getString("type"))&&e.getInt("summonOwnerSlot")==owner)return e;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),model=Integer.parseInt(args[1]);
            boolean actual=args.length>2&&args[2].equals("actual");
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            String type=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.AuxiliaryDroneSmoke.type(model);
            String scrollType=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.AuxiliaryDroneSmoke.scrollType(model);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-au-drone-model-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,actual?HeroClass.DM400:HeroClass.WARRIOR,actual?HeroClass.DM400:HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.AuxiliaryDroneSmoke.fixture(run,seat,model,actual);
                        ready.countDown();
                        server.serve(run);
                    }
                }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}
            },"auxiliary-drone-authority");authority.start();
            check(ready.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native fixture authority ready "+failure.get());
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote own=seat==0?a:b,peer=seat==0?b:a;
                int quick=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.QUICK_TOOL.ordinal()+1;
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.UPGRADE_TALENT,quick,0);
                FreemanStarterNetworkSmoke.commit(a,b,1-seat,Kind.UPGRADE_TALENT,quick,0);
                FreemanStarterNetworkSmoke.due(a,b,seat);
                long denied=own.client.submit(Kind.DRONE_MAKE,tool(own).getInt("handle"),model);
                await(()->own.rejected(denied)||own.ack(denied,false),a,b);
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.DRONE_MAKE,tool(own).getInt("handle"),0);
                FreemanStarterNetworkSmoke.commit(a,b,1-seat,Kind.DRONE_MAKE,tool(peer).getInt("handle"),0);
                int original=drone(own,seat,"Drone").getInt("id"),otherId=drone(own,1-seat,"Drone").getInt("id");
                JsonValue scroll=FreemanStarterNetworkSmoke.item(own,scrollType),foreign=FreemanStarterNetworkSmoke.item(peer,scrollType);
                check(scroll.getBoolean("droneScrollAllowed")&&foreign.getBoolean("droneScrollAllowed"),"native private identified blueprint scroll permissions");
                FreemanStarterNetworkSmoke.due(a,b,seat);
                long wrong=own.client.submit(Kind.DRONE_UPGRADE,tool(own).getInt("handle"),foreign.getInt("handle"));
                await(()->own.rejected(wrong)||own.ack(wrong,false),a,b);
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.DRONE_UPGRADE,tool(own).getInt("handle"),scroll.getInt("handle"));
                JsonValue first=drone(own,seat,type),seen=drone(peer,seat,type);
                check(first!=null&&seen!=null&&first.getInt("id")==seen.getInt("id")&&first.getInt("id")!=original
                        &&(type+"Sprite").equals(first.getString("spriteType"))&&drone(own,seat,"Drone")==null
                        &&drone(peer,1-seat,"Drone").getInt("id")==otherId&&tool(own).getInt("droneBlueprintMask")==1<<(model-1)
                        &&tool(peer).getInt("droneBlueprintMask")==0&&FreemanStarterNetworkSmoke.item(own,scrollType)==null
                        &&FreemanStarterNetworkSmoke.item(peer,scrollType)!=null,"one physical program, exact public model, independent private blueprint");
                int id=first.getInt("id");
                FreemanStarterNetworkSmoke.due(a,b,seat);
                long base=own.client.submit(Kind.DRONE_MAKE,tool(own).getInt("handle"),0);
                await(()->own.rejected(base)||own.ack(base,false),a,b);
                // Recover one original charge using the real tool scroll upgrade, then build the new model.
                JsonValue upgrade=FreemanStarterNetworkSmoke.item(own,"ScrollOfUpgrade");
                // A rank is needed only if the second model costs more than current charge.
                if(!tool(own).getBoolean("droneMakeAllowed")){
                    int recover=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.RECOVER_CHARGE.ordinal()+1;
                    FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.UPGRADE_TALENT,recover,0);
                    FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.DRONE_UPGRADE,tool(own).getInt("handle"),upgrade.getInt("handle"));
                }
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.DRONE_MAKE,tool(own).getInt("handle"),model);
                HashSet<Integer> ids=new HashSet<>();
                for(JsonValue e:own.f().get("entities"))if(type.equals(e.getString("type"))&&e.getInt("summonOwnerSlot")==seat)ids.add(e.getInt("id"));
                check(ids.size()==2&&ids.contains(id),"original second manufacturing actor");
                FreemanStarterNetworkSmoke.due(a,b,seat);
                long bad=own.client.submit(Kind.DRONE_RECYCLE,tool(own).getInt("handle"),otherId);
                await(()->own.rejected(bad)||own.ack(bad,false),a,b);
                own.close();await(()->peer.f().getBoolean("paused"),peer);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(peer,back),peer,back);
                    check(tool(back).getInt("droneBlueprintMask")==1<<(model-1)&&tool(peer).getInt("droneBlueprintMask")==0
                            &&ids.contains(drone(back,seat,type).getInt("id"))&&drone(back,1-seat,"Drone").getInt("id")==otherId,
                            "reconnect retains same private blueprint and original models");
                }
                System.out.println("PASS native auxiliary drone TCP "+type+" seat="+seat);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }
    /** Actual TCP proof of native 3, half and zero time DM400 food actions. */
    public static final class DM400MealNetworkSmoke {
        private static JsonValue food(Remote r){return FreemanStarterNetworkSmoke.item(r,"Food");}
        private static void meal(Remote a,Remote b,int seat,float cost)throws Exception{
            FreemanStarterNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b,p=seat==0?b:a;
            JsonValue first=h.f();int actor=player(first,seat).getInt("id");
            float start=player(first,seat).getFloat("nextTime"),other=player(first,1-seat).getFloat("nextTime");
            int qty=food(h).getInt("quantity"),peerQty=food(p).getInt("quantity");
            long rev=first.getLong("revision"),seq=h.client.submit(Kind.EAT_RATION,food(h).getInt("handle"),0);
            await(()->FractionalClockNetworkSmoke.receipt(h,actor,Kind.EAT_RATION,rev)!=null
                    &&FractionalClockNetworkSmoke.receipt(p,actor,Kind.EAT_RATION,rev)!=null,a,b);
            JsonValue action=FractionalClockNetworkSmoke.receipt(h,actor,Kind.EAT_RATION,rev);
            JsonValue seen=FractionalClockNetworkSmoke.receipt(p,actor,Kind.EAT_RATION,rev);
            FractionalClockNetworkSmoke.checkViews(action,seen);
            check(Math.abs(player(action,seat).getFloat("nextTime")-start-cost)<.0001f
                    &&player(action,1-seat).getFloat("nextTime")==other
                    &&action.get("event").getLong("inputSequence")==seq
                    &&seen.get("event").getLong("inputSequence")==-1,"exact native own meal cost "+cost);
            await(()->stable(a,b),a,b);
            check(food(h).getInt("quantity")==qty-1&&food(p).getInt("quantity")==peerQty,"private owned food quantity");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-dm-meal-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.DM400TalentSmoke.fixture(run,seat);
                        server.serve(run);
                    }
                }catch(Throwable ex){failure.set(ex);server.close();}
            },"dm400-meal-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote own=seat==0?a:b,peer=seat==0?b:a;
                int id=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.OVER_MEAL.ordinal()+1;
                meal(a,b,seat,3f);
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.UPGRADE_TALENT,id,0);
                meal(a,b,seat,.5f);
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.UPGRADE_TALENT,id,1);
                meal(a,b,seat,0f);
                meal(a,b,1-seat,3f);
                FreemanStarterNetworkSmoke.due(a,b,seat);
                int q=food(own).getInt("quantity"),pq=food(peer).getInt("quantity");
                long denied=own.client.submit(Kind.EAT_RATION,food(peer).getInt("handle"),0);
                await(()->own.rejected(denied)||own.ack(denied,false),a,b);
                check(food(own).getInt("quantity")==q&&food(peer).getInt("quantity")==pq,"foreign ration handle denied");
                own.close();await(()->peer.f().getBoolean("paused"),peer);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(peer,back),peer,back);
                    check(food(back).getInt("quantity")==q&&food(peer).getInt("quantity")==pq
                            &&FreemanStarterNetworkSmoke.talent(back,id).getInt("rank")==2,"real reconnect retains private rank and consumed food");
                }
                System.out.println("PASS real TCP DM400 3/.5/0 native food action clocks, foreign item rejection and reconnect seat="+seat);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }
    /** Real owner-only backpack rank, item receipts and base drone control over TCP. */
    public static final class QuickToolNetworkSmoke {
        private static JsonValue tool(Remote r){return FreemanStarterNetworkSmoke.item(r,"InstructionTool");}
        private static JsonValue drone(Remote r,int owner){
            for(JsonValue e:r.f().get("entities"))if("Drone".equals(e.getString("type"))&&e.getInt("summonOwnerSlot")==owner)return e;
            return null;
        }
        private static void due(Remote a,Remote b,int slot)throws Exception{FreemanStarterNetworkSmoke.due(a,b,slot);}
        private static void commit(Remote a,Remote b,int slot,Kind kind,int source,int value)throws Exception{
            FreemanStarterNetworkSmoke.commit(a,b,slot,kind,source,value);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-quick-tool-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.QuickToolSmoke.fixture(run,seat);
                        server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"quick-tool-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote own=seat==0?a:b,peer=seat==0?b:a;
                int tid=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.QUICK_TOOL.ordinal()+1;
                due(a,b,seat);
                check(!tool(own).getBoolean("equipped")&&!tool(own).getBoolean("droneMakeAllowed")
                        &&!tool(peer).getBoolean("droneMakeAllowed"),"rank zero private permissions");
                long denied=own.client.submit(Kind.DRONE_MAKE,tool(own).getInt("handle"),0);
                await(()->own.rejected(denied),a,b);
                commit(a,b,seat,Kind.UPGRADE_TALENT,tid,0);
                check(tool(own).getBoolean("droneMakeAllowed")&&!tool(own).getBoolean("equipped")
                        &&!tool(peer).getBoolean("droneMakeAllowed"),"own native QUICK_TOOL rank enables backpack");
                commit(a,b,1-seat,Kind.UPGRADE_TALENT,tid,0);
                due(a,b,seat);int foreign=tool(peer).getInt("handle");
                long wrong=own.client.submit(Kind.DRONE_MAKE,foreign,0);await(()->own.rejected(wrong),a,b);
                check(drone(own,seat)==null&&drone(peer,seat)==null,"forged source produces no actor");
                int charge=tool(own).getInt("droneCharge"),cost=tool(own).getInt("droneProductionCost");
                commit(a,b,seat,Kind.DRONE_MAKE,tool(own).getInt("handle"),0);
                JsonValue first=drone(own,seat),seen=drone(peer,seat);
                check(first!=null&&seen!=null&&first.getInt("id")==seen.getInt("id")&&!first.getBoolean("hostile")
                        &&tool(own).getInt("droneCharge")==charge-cost,"both see same exact owner drone, correct one charge");
                int id=first.getInt("id");
                commit(a,b,1-seat,Kind.DRONE_MAKE,tool(peer).getInt("handle"),0);
                JsonValue second=drone(own,1-seat);
                check(second!=null&&second.getInt("id")!=id&&drone(peer,1-seat).getInt("id")==second.getInt("id"),"other independent physical actor");
                due(a,b,seat);
                long bad=own.client.submit(Kind.DRONE_RECYCLE,tool(own).getInt("handle"),second.getInt("id"));
                await(()->own.rejected(bad),a,b);
                check(drone(own,1-seat)!=null,"cannot recycle partner drone");
                due(a,b,seat);
                float next=player(own.f(),seat).getFloat("nextTime");
                commit(a,b,seat,Kind.DRONE_GUIDE,tool(own).getInt("handle"),player(own.f(),seat).getInt("cell"));
                check(player(own.f(),seat).getFloat("nextTime")==next,"native directive zero-time");
                JsonValue scroll=FreemanStarterNetworkSmoke.item(own,"ScrollOfUpgrade"),foreignScroll=FreemanStarterNetworkSmoke.item(peer,"ScrollOfUpgrade");
                check(scroll.getBoolean("droneScrollAllowed")&&tool(own).getBoolean("droneUpgradeAllowed"),"actual owned native upgrade scroll");
                int source=tool(own).getInt("handle"),upgrade=scroll.getInt("handle"),q=scroll.getInt("quantity"),lvl=tool(own).getInt("displayedLevel");
                due(a,b,seat);long rejected=own.client.submit(Kind.DRONE_UPGRADE,source,foreignScroll.getInt("handle"));await(()->own.rejected(rejected),a,b);
                commit(a,b,seat,Kind.DRONE_UPGRADE,source,upgrade);
                JsonValue left=FreemanStarterNetworkSmoke.item(own,"ScrollOfUpgrade");
                check((left==null?0:left.getInt("quantity"))==q-1&&tool(own).getInt("displayedLevel")==lvl+2
                        &&tool(peer).getInt("displayedLevel")==0,"one physical native scroll invested only in correct source");
                own.close();await(()->peer.f().getBoolean("paused"),peer);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(peer,back),peer,back);
                    check(tool(back).getInt("displayedLevel")==lvl+2&&!tool(back).getBoolean("equipped")&&tool(back).getBoolean("droneCommandAllowed")
                            &&drone(back,seat).getInt("id")==id&&drone(back,1-seat).getInt("id")==second.getInt("id"),
                            "reconnect retains native backpack tool and exact both actors");
                }
                System.out.println("PASS real TCP native QUICK_TOOL rank, manufacturing, private item handles, zero-time guide, recycle denial and reconnect seat="+seat);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority error",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }


    /** Actual localhost authenticated sockets against a fresh JVM's saved
     * native fractional equipment state. Reconnection happens at a real
     * manual decision boundary, without modifying the underlying clock. */
    public static final class FractionalClockNetworkSmoke {
        static void exact(float actual,float expected,String message){
            check(Float.floatToIntBits(actual)==Float.floatToIntBits(expected),
                    message+" expected="+expected+" actual="+actual);
        }
        static JsonValue receipt(Remote r,int actor,Kind kind,long revision){
            for(JsonValue frame:r.packets)if("frame".equals(frame.getString("type"))&&frame.getLong("revision")>revision){
                JsonValue e=frame.get("event");
                if("HERO".equals(e.getString("type"))&&kind.name().equals(e.getString("kind",""))&&e.getInt("actorId")==actor)return frame;
            }
            return null;
        }
        static void checkViews(JsonValue a,JsonValue b){
            check(a.getLong("revision")==b.getLong("revision")&&a.getString("stream").equals(b.getString("stream"))
                    &&a.getInt("dueSlot")==b.getInt("dueSlot"),"same TCP native revision and due seat");
            exact(a.getFloat("time"),b.getFloat("time"),"both real TCP event times");
            exact(a.getFloat("decisionTime"),b.getFloat("decisionTime"),"both real TCP fractional decision times");
            for(int slot=0;slot<2;slot++){
                JsonValue x=player(a,slot),y=player(b,slot);
                check(x.getInt("id")==y.getInt("id")&&x.getInt("cell")==y.getInt("cell"),"same actual characters");
                exact(x.getFloat("nextTime"),y.getFloat("nextTime"),"both real TCP fractional actor nextTime");
                if(!x.get("recoveryKind").isNull())check(a.getInt("dueSlot")!=slot,"no fictional recovery input opportunity");
            }
        }
        static JsonValue entity(JsonValue f,int id){
            for(JsonValue e:f.get("entities"))if(e.getInt("id")==id)return e;
            throw new AssertionError("missing actual visible enemy "+id);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1],path=args[2];
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<com.watabou.utils.Bundle> proof=new AtomicReference<>();
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fractional-clock-tcp-"),"0.3.2fix1",1006);
                    com.watabou.utils.Bundle checkpoint;
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){checkpoint=store.read();}
                    try(CoopGeneratedRun run=CoopGeneratedRun.restore(checkpoint)){
                        proof.set(checkpoint.getBundle("fractionalProof"));
                        server.serve(run);
                    }
                }catch(Throwable e){failure.set(e);server.close();}
            },"fractional-clock-authority");auth.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote owner=seat==0?a:b,peer=seat==0?b:a;
                CoopMissileNetworkSmoke.due(a,b,seat);
                JsonValue initial=owner.f(),remote=peer.f();
                checkViews(initial,remote);
                check("COMBAT".equals(initial.getString("mode")),"actual visible native enemy, combat clock");
                com.watabou.utils.Bundle expected=proof.get();
                check(expected!=null&&player(initial,seat).getInt("id")==expected.getInt("heroId"),"actual restarted owner actor");
                int rat=expected.getInt("rat"),actor=player(initial,seat).getInt("id"),oldCell=player(initial,seat).getInt("cell");
                int target=rat,amount=0;Kind kind=Kind.ATTACK;
                if("haste".equals(mode)||"armor".equals(mode)){
                    kind=Kind.CELL;int c=entity(initial,rat).getInt("cell")-initial.getInt("width");
                    target=oldCell==c?c+1:c;
                }else if("missile".equals(mode)){
                    kind=Kind.THROW_MISSILE;amount=entity(initial,rat).getInt("cell");
                    target=CoopMissileNetworkSmoke.missile(owner).getInt("handle");
                }
                final Kind actualKind=kind;
                float before=player(initial,seat).getFloat("nextTime"),other=player(initial,1-seat).getFloat("nextTime");
                float cost=expected.getFloat("cost");
                long rev=initial.getLong("revision"),seq=owner.client.submit(actualKind,target,amount);
                check(seq>=0,"actual authenticated native action queued");
                await(()->receipt(owner,actor,actualKind,rev)!=null&&receipt(peer,actor,actualKind,rev)!=null,a,b);
                JsonValue action=receipt(owner,actor,actualKind,rev),otherAction=receipt(peer,actor,actualKind,rev);
                checkViews(action,otherAction);
                JsonValue ownEvent=action.get("event"),peerEvent=otherAction.get("event");
                check(ownEvent.getLong("inputSequence")==seq&&peerEvent.getLong("inputSequence")==-1
                        &&ownEvent.getLong("actionId")==peerEvent.getLong("actionId"),"one real action shared while the input sequence stays private");
                float actual=player(action,seat).getFloat("nextTime")-before;
                check(Math.abs(actual-cost)<.0002f,"native physical fractional spend expected="+cost+" actual="+actual);
                exact(player(action,1-seat).getFloat("nextTime"),other,"the action never advances the other hero's debt");
                if(actualKind==Kind.CELL)check(player(action,seat).getInt("cell")==target,"actual native movement to target");
                if(actualKind==Kind.THROW_MISSILE){
                    check(action.get("event").getInt("targetCell")==amount&&action.get("event").get("castTrace").size>=2
                            &&"THROW_MISSILE".equals(player(action,seat).getString("recoveryKind"))
                            &&player(action,seat).getFloat("recoveryEnd")==player(action,seat).getFloat("nextTime"),
                            "actual native projectile and exact fractional recovery");
                }
                await(()->stable(a,b),a,b);
                // One half-turn can land exactly on an integer boundary
                // depending on the restored phase. Exercise a second actual
                // attack then reconnect at a genuinely noninteger boundary.
                float ownerNext=player(owner.f(),seat).getFloat("nextTime");
                if("half".equals(mode)&&ownerNext==Math.round(ownerNext)){
                    CoopMissileNetworkSmoke.due(a,b,seat);
                    float start=player(owner.f(),seat).getFloat("nextTime");
                    long extraRev=owner.f().getLong("revision"),extraSeq=owner.client.submit(Kind.ATTACK,rat,0);
                    await(()->receipt(owner,actor,Kind.ATTACK,extraRev)!=null&&receipt(peer,actor,Kind.ATTACK,extraRev)!=null,a,b);
                    JsonValue extra=receipt(owner,actor,Kind.ATTACK,extraRev),peerExtra=receipt(peer,actor,Kind.ATTACK,extraRev);
                    checkViews(extra,peerExtra);
                    exact(player(extra,seat).getFloat("nextTime")-start,.5f,"another native half-turn attack");
                    check(extra.get("event").getLong("inputSequence")==extraSeq
                            &&peerExtra.get("event").getLong("inputSequence")==-1,"real second half-turn receipt");
                    await(()->stable(a,b),a,b);
                }
                JsonValue boundary=owner.f();
                float time=boundary.getFloat("time"),decision=boundary.getFloat("decisionTime");
                float[] next={player(boundary,0).getFloat("nextTime"),player(boundary,1).getFloat("nextTime")};
                check(next[seat]!=Math.round(next[seat]),"genuinely fractional owner nextTime at reconnect");
                long boundaryRevision=boundary.getLong("revision");
                owner.close();await(()->peer.f().getBoolean("paused"),peer);
                exact(peer.f().getFloat("time"),time,"pause preserves exact native fractional time");
                for(int slot=0;slot<2;slot++)exact(player(peer.f(),slot).getFloat("nextTime"),next[slot],"pause preserves fractional actor debt");
                try(Remote restored=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(peer,restored),peer,restored);
                    checkViews(peer.f(),restored.f());
                    check(restored.f().getLong("revision")==boundaryRevision,"no phantom world action during disconnect");
                    exact(restored.f().getFloat("time"),time,"reconnect native fractional absolute time");
                    exact(restored.f().getFloat("decisionTime"),decision,"reconnect native fractional decision");
                    for(int slot=0;slot<2;slot++)exact(player(restored.f(),slot).getFloat("nextTime"),next[slot],"reconnect exact original actor debt");
                }
                System.out.println("PASS authenticated dual TCP native fractional "+mode+" seat="+seat+" measured="+actual+" exact reconnect nextTime="+Arrays.toString(next));
            }finally{
                server.close();auth.join(10000);
                if(failure.get()!=null)throw new AssertionError("native fractional authority failure",failure.get());
                check(!auth.isAlive(),"authority stopped");
            }
        }
    }


    /** Native Spring reuses the existing private Crown action over two TCP
     * clients. Public class admission is unchanged; "actual" uses the separate
     * temporary diagnostic admission only. */
    public static final class SlimeBaseSpringNetworkSmoke {
        private static int treatment(Remote r){
            JsonValue row=PrincessStarterNetworkSmoke.row(r,com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HERB_HEALING);
            return row==null?0:Integer.parseInt(row.getString("metric"));
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>1&&args[1].equals("actual");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-slime-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual&&seat==0?HeroClass.SLIMEGIRL:HeroClass.WARRIOR,
                            actual&&seat==1?HeroClass.SLIMEGIRL:HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.SlimeBaseSpringSmoke.fixture(r,seat,true);
                        // The unsupported mastery itself is not under test. The
                        // fixture supplies the tier-3 prerequisite; ranks are native wire operations.
                        com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero h=r.party.heroes()[seat];
                        h.subClass=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.WATERSLIME;
                        com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.initSubclassTalents(h);
                        h.updateHT(true);h.HP=h.HT-100;
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();ready.countDown();}
            },"native-slime-authority");authority.start();
            if(!ready.await(60,java.util.concurrent.TimeUnit.SECONDS)||failure.get()!=null){
                server.close();authority.join(10000);throw new AssertionError("native Slime fixture failed before TCP",failure.get());
            }
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote own=seat==0?a:b,peer=seat==0?b:a;
                FreemanStarterNetworkSmoke.due(a,b,seat);
                check(own.f().getBoolean("crownUnlocked")&&own.f().get("availableArmorChoices").size==3
                        &&own.f().get("availableArmorChoices").getInt(0)==1&&own.f().get("availableArmorChoices").getInt(1)==2
                        &&own.f().get("availableArmorChoices").getInt(2)==3,"three native Slime crown choices available with talent gates");
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent meal=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.RESILIENT_MEAL,
                        tough=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.TOUGH_MEAL,
                        original=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.ORIGINAL_MONSTER;
                PrincessStarterNetworkSmoke.rank(a,b,seat,meal,2);
                PrincessStarterNetworkSmoke.rank(a,b,seat,tough,2);
                PrincessStarterNetworkSmoke.rank(a,b,seat,original,3);
                check(FreemanStarterNetworkSmoke.talent(peer,meal.ordinal()+1)==null&&FreemanStarterNetworkSmoke.talent(peer,original.ordinal()+1)==null,
                        "native private meal + tier3 ranks only on owner");
                JsonValue food=FreemanStarterNetworkSmoke.item(own,"Food");
                check(food!=null&&food.getBoolean("eatAllowed"),"exact native ration offered");
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.EAT_RATION,food.getInt("handle"),0);
                int icon=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.ARMOR;
                check(FreemanStarterNetworkSmoke.item(own,"Food")==null
                        &&FreemanStarterNetworkSmoke.item(peer,"Food")!=null
                        &&PrincessStarterNetworkSmoke.row(own,icon)!=null
                        &&PrincessStarterNetworkSmoke.row(own,icon).getString("metric").equals("5")
                        &&PrincessStarterNetworkSmoke.row(peer,icon)==null&&treatment(own)>0&&treatment(peer)==0,
                        "physical native meal consumed once, private treatment and defensive counters");
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.CHOOSE_ARMOR_ABILITY,1,0);
                check(FreemanStarterNetworkSmoke.item(own,"SlimeArmor")==null
                        &&FreemanStarterNetworkSmoke.item(own,"SlimeGirlArmor")!=null
                        &&peer.f().getInt("armorAbility")==0,"native evolved physical class armor only own seat");
                JsonValue inspiration=FreemanStarterNetworkSmoke.item(own,"PotionOfDivineInspiration");
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.USE_INSPIRATION,inspiration.getInt("handle"),4);
                PrincessStarterNetworkSmoke.rank(a,b,seat,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.POTENT_HEALING,4);
                PrincessStarterNetworkSmoke.rank(a,b,seat,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.EFFICIENT_HEALING,4);
                PrincessStarterNetworkSmoke.rank(a,b,seat,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.MASS_HEALING,4);
                FreemanStarterNetworkSmoke.due(a,b,seat);
                check(own.f().getBoolean("armorActionAllowed")&&!own.f().getBoolean("armorTargeting")&&!peer.f().getBoolean("armorActionAllowed"),
                        "only owner can activate non-targeted Spring");
                float charge=own.f().getFloat("armorCharge");
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.ACTIVATE_ARMOR_ABILITY,-1,0);
                check(Math.abs(own.f().getFloat("armorCharge")-(charge-50))<1f
                        &&treatment(own)>55&&treatment(peer)>55
                        &&CoopSlimeNetworkSmoke.buff(player(own.f(),seat),"Health")
                        &&CoopSlimeNetworkSmoke.buff(player(peer.f(),seat),"Health")
                        &&CoopSlimeNetworkSmoke.buff(player(own.f(),1-seat),"Health")
                        &&CoopSlimeNetworkSmoke.buff(player(peer.f(),1-seat),"Health"),
                        "actual cast cost and equal treatment visible for both recipients");
                int before=player(peer.f(),1-seat).getInt("hp"),remaining=treatment(peer);
                for(int n=0;n<3;n++){
                    PrincessStarterNetworkSmoke.publicAction(a,b,seat,Kind.WAIT,-1);
                }
                check(player(peer.f(),1-seat).getInt("hp")>before&&remaining-treatment(peer)>=6,
                        "actual peer Health ticks use caster efficiency");
                own.close();await(()->peer.f().getBoolean("paused"),peer);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(peer,back),peer,back);
                    check(back.f().getInt("armorAbility")==1&&FreemanStarterNetworkSmoke.item(back,"SlimeGirlArmor")!=null
                            &&treatment(back)>0&&treatment(peer)>0&&FreemanStarterNetworkSmoke.talent(back,original.ordinal()+1).getInt("rank")==3,
                            "reconnect exact bound armor/treatment/rank");
                }
                System.out.println("PASS two real TCP seats native slime meal and Spring + treatment ticks + reconnect seat="+seat+" actual="+actual);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failure",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }


    /** Real double socket clients, original native MadSlime crown and target validation. */
    public static final class MadSlimeNetworkSmoke {
        private static JsonValue enemy(Remote r,int cell){
            for(JsonValue e:r.f().get("entities"))
                if(e.getInt("cell")==cell&&"Rat".equals(e.getString("type")))return e;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>1&&args[1].equals("actual");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            int[] target={-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-mad-slime-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual&&seat==0?HeroClass.SLIMEGIRL:HeroClass.WARRIOR,
                            actual&&seat==1?HeroClass.SLIMEGIRL:HeroClass.MAGE)){
                        target[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.MadSlimeSmoke.fixture(r,seat);
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.MadSlimeSmoke.chooseCrown(r,seat);
                        // Controlled full-charge fixture; selection above is real native action.
                        ((com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor)r.party.heroes()[seat].belongings.armor).charge=100f;
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();ready.countDown();}
            },"native-mad-slime-authority");authority.start();
            if(!ready.await(60,java.util.concurrent.TimeUnit.SECONDS)||failure.get()!=null){
                server.close();authority.join(10000);throw new AssertionError("native MadSlime fixture failed before TCP",failure.get());
            }
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote own=seat==0?a:b,peer=seat==0?b:a;
                FreemanStarterNetworkSmoke.due(a,b,seat);
                check(own.f().getInt("armorAbility")==3&&FreemanStarterNetworkSmoke.item(own,"SlimeGirlArmor")!=null
                        &&peer.f().getInt("armorAbility")==0,"actual private native crown evolution");
                JsonValue inspiration=FreemanStarterNetworkSmoke.item(own,"PotionOfDivineInspiration");
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.USE_INSPIRATION,inspiration.getInt("handle"),4);
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent food=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.FOOD_BONUS,
                        noPick=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.NO_PICK,
                        digestion=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.DELICIOUS_DIGESTION;
                PrincessStarterNetworkSmoke.rank(a,b,seat,food,4);
                PrincessStarterNetworkSmoke.rank(a,b,seat,noPick,1);
                PrincessStarterNetworkSmoke.rank(a,b,seat,digestion,4);
                FreemanStarterNetworkSmoke.due(a,b,1-seat);
                StoneChoiceNetworkSmoke.rejected(peer,peer.client.submit(Kind.TARGET_ARMOR_ABILITY,target[0],0),a,b);
                FreemanStarterNetworkSmoke.due(a,b,seat);
                StoneChoiceNetworkSmoke.rejected(own,own.client.submit(Kind.TARGET_ARMOR_ABILITY,player(own.f(),1-seat).getInt("cell"),0),a,b);
                check(own.f().getBoolean("armorActionAllowed")&&own.f().getBoolean("armorTargeting")&&!peer.f().getBoolean("armorActionAllowed"),
                        "only actual crown owner sees targeting permission");
                check(enemy(own,target[0])!=null,"real visible native mob");
                float charge=own.f().getFloat("armorCharge"),cost=own.f().getFloat("armorChargeUse");
                check(Math.abs(cost-90*Math.pow(.84,4))<.001f,"native server private fully charged discount");
                int peerHP=player(peer.f(),1-seat).getInt("hp");
                PrincessStarterNetworkSmoke.publicAction(a,b,seat,Kind.TARGET_ARMOR_ABILITY,target[0]);
                check((enemy(own,target[0])==null||enemy(own,target[0]).getInt("hp")==0)&&(enemy(peer,target[0])==null||enemy(peer,target[0]).getInt("hp")==0)
                        &&Math.abs(own.f().getFloat("armorCharge")-(charge-cost))<1f
                        &&player(peer.f(),1-seat).getInt("hp")==peerHP,
                        "real devour death and same target result seen by both clients");
                check(CoopSlimeNetworkSmoke.buff(player(own.f(),seat),"ChallengeArena")
                        &&CoopSlimeNetworkSmoke.buff(player(peer.f(),seat),"ChallengeArena")
                        &&CoopSlimeNetworkSmoke.buff(player(own.f(),seat),"Healing")
                        &&player(own.f(),seat).getInt("shield")>0
                        &&player(peer.f(),seat).getInt("shield")==player(own.f(),seat).getInt("shield")
                        &&!CoopSlimeNetworkSmoke.buff(player(peer.f(),1-seat),"ChallengeArena")
                        &&!CoopSlimeNetworkSmoke.buff(player(peer.f(),1-seat),"Healing")
                        &&FreemanStarterNetworkSmoke.talent(peer,digestion.ordinal()+1)==null,
                        "visible native arena, healing and shield, actual private talent data confined to owner");
                own.close();await(()->peer.f().getBoolean("paused"),peer);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(peer,back),peer,back);
                    check(back.f().getInt("armorAbility")==3&&(enemy(back,target[0])==null||enemy(back,target[0]).getInt("hp")==0)
                            &&CoopSlimeNetworkSmoke.buff(player(back.f(),seat),"ChallengeArena")
                            &&FreemanStarterNetworkSmoke.talent(back,digestion.ordinal()+1).getInt("rank")==4,
                            "reconnect preserves native crown rank and actual consumed target");
                }
                System.out.println("PASS real TCP MadSlime seat="+seat+" actual="+actual);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failure",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }


    /** Actual independent TCP clients: native water blob, displacement, owner and terrain. */
    public static final class RapidWaterNetworkSmoke {
        private static JsonValue elemental(Remote remote){
            for(JsonValue e:remote.f().get("entities"))if("FireElemental".equals(e.getString("type")))return e;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]);boolean actual=args.length>2&&args[2].equals("actual");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] center={-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-rapid-water-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual&&seat==0?HeroClass.SLIMEGIRL:HeroClass.WARRIOR,
                            actual&&seat==1?HeroClass.SLIMEGIRL:HeroClass.MAGE)){
                        center[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.RapidWaterSmoke.fixture(r,seat);
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();ready.countDown();}
            },"native-rapid-water-authority");authority.start();
            if(!ready.await(60,java.util.concurrent.TimeUnit.SECONDS)||failure.get()!=null){
                server.close();authority.join(10000);throw new AssertionError("native waterfall fixture failed before TCP",failure.get());
            }
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote own=seat==0?a:b,peer=seat==0?b:a;
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.CHOOSE_ARMOR_ABILITY,2,0);
                check(own.f().getInt("armorAbility")==2&&FreemanStarterNetworkSmoke.item(own,"SlimeGirlArmor")!=null&&peer.f().getInt("armorAbility")==0,
                        "actual native Waterfall crown in own inventory");
                JsonValue inspiration=FreemanStarterNetworkSmoke.item(own,"PotionOfDivineInspiration");
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.USE_INSPIRATION,inspiration.getInt("handle"),4);
                if(rank>0){
                    PrincessStarterNetworkSmoke.rank(a,b,seat,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.VIOLENT_STORM,rank);
                    PrincessStarterNetworkSmoke.rank(a,b,seat,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.HOLY_BATH,rank);
                    PrincessStarterNetworkSmoke.rank(a,b,seat,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.HEROIC_ENERGY,rank);
                }
                FreemanStarterNetworkSmoke.due(a,b,seat);
                check(own.f().getBoolean("armorActionAllowed")&&!own.f().getBoolean("armorTargeting")&&!peer.f().getBoolean("armorActionAllowed"),
                        "owner-only original untargeted power");
                check(elemental(own)!=null&&elemental(peer)!=null,"both views real enemy before waterfall");
                float cost=own.f().getFloat("armorChargeUse"),charge=own.f().getFloat("armorCharge");
                check(Math.abs(cost-(rank==4?21f:35f))<.001f,"original native rank and charge");
                int peerPos=player(peer.f(),1-seat).getInt("cell"),peerHp=player(peer.f(),1-seat).getInt("hp");
                PrincessStarterNetworkSmoke.publicAction(a,b,seat,Kind.ACTIVATE_ARMOR_ABILITY,-1);
                check(Math.abs(own.f().getFloat("armorCharge")-(charge-cost))<1f,"actual original cast charge");
                for(int i=0;i<16&&elemental(own).getInt("cell")==center[0]+1;i++){
                    int due=own.f().getInt("dueSlot");if(due<0){await(()->own.f().getInt("dueSlot")>=0,a,b);due=own.f().getInt("dueSlot");}
                    PrincessStarterNetworkSmoke.publicAction(a,b,due,Kind.WAIT,-1);
                }
                int expected=rank==4?center[0]+3:center[0]+2;
                check(elemental(own)!=null&&elemental(peer)!=null&&elemental(own).getInt("cell")==expected
                        &&elemental(peer).getInt("cell")==expected&&elemental(own).getInt("hp")==99&&elemental(peer).getInt("hp")==99,
                        "same native delayed push and true fiery damage both clients: owner="+elemental(own).getInt("cell")+" expected="+expected);
                int water=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER;
                check(own.f().get("terrain").getInt(center[0])==water&&peer.f().get("terrain").getInt(center[0])==water
                        &&own.f().get("terrain").getInt(center[0]-1)==water&&peer.f().get("terrain").getInt(center[0]-1)==water
                        &&player(peer.f(),1-seat).getInt("hp")==peerHp&&player(peer.f(),1-seat).getInt("cell")==peerPos,
                        "shared actual terrain/hidden trap conversion, partner unaffected");
                own.close();await(()->peer.f().getBoolean("paused"),peer);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(peer,back),peer,back);
                    check(back.f().getInt("armorAbility")==2&&back.f().get("terrain").getInt(center[0])==water
                            &&elemental(back).getInt("cell")==elemental(peer).getInt("cell"),
                            "fresh connection preserves actual shared water and displacement");
                }
                System.out.println("PASS true TCP Waterfall seat="+seat+" native rank="+rank+" actual="+actual);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failure",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }


    /** Two independent TCP seats see the same real registered mucus. The
     * private action permission is still enforced even for a second WaterSlime. */
    public static final class WaterSlimeNetworkSmoke {
        private static JsonValue mucus(Remote r,int owner){
            if(r.f()==null)return null;
            for(JsonValue e:r.f().get("entities"))if("SlimeMucus".equals(e.getString("type"))&&e.getInt("summonOwnerSlot",-1)==owner)return e;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]);boolean actual=args.length>2&&args[2].equals("actual");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-water-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual?HeroClass.SLIMEGIRL:HeroClass.WARRIOR,actual?HeroClass.SLIMEGIRL:HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.WaterSlimeSmoke.fixture(r,seat,actual,true);
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.WaterSlimeSmoke.ranks(r,seat,rank);
                        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlimeMucus m=
                                com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.WaterSlimeSmoke.split(r,seat,rank);
                        com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero own=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
                        if(actual){
                            // Same physical party mastery unlock, both real heroes.
                            // No fabricated subclass or foreign owner handle.
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.WaterSlimeSmoke.choosePeer(r,seat);
                        }
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.WaterSlimeSmoke.position(r,own,peer,m);
                        own.HP=50;
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();ready.countDown();}
            },"native-water-slime-authority");authority.start();
            if(!ready.await(60,java.util.concurrent.TimeUnit.SECONDS)||failure.get()!=null){
                server.close();authority.join(10000);throw new AssertionError("water slime fixture before TCP",failure.get());
            }
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote own=seat==0?a:b,peer=seat==0?b:a;
                FreemanStarterNetworkSmoke.due(a,b,1-seat);
                JsonValue m=mucus(own,seat),mp=mucus(peer,seat);
                check(m!=null&&mp!=null&&m.getInt("id")==mp.getInt("id")&&m.getInt("hp")==mp.getInt("hp")
                        &&"SlimeMucusSprite".equals(m.getString("spriteType")),"same native registered mucus and actual owner projected to both clients");
                int id=m.getInt("id");
                long invalid=peer.client.submit(Kind.SLIME_ABSORB,id,0);
                await(()->peer.rejected(invalid),a,b);
                check(mucus(peer,seat)!=null&&mucus(own,seat)!=null,"foreign same class cannot absorb entity");
                FreemanStarterNetworkSmoke.due(a,b,seat);
                int hp=player(own.f(),seat).getInt("hp"),mateHP=player(peer.f(),1-seat).getInt("hp"),ht=player(own.f(),seat).getInt("maxHp");
                float next=player(own.f(),seat).getFloat("nextTime"),peerNext=player(peer.f(),1-seat).getFloat("nextTime");
                int ownerId=player(own.f(),seat).getInt("id");long rev=own.f().getLong("revision");
                long seq=own.client.submit(Kind.SLIME_ABSORB,id,0);
                await(()->own.event(ownerId,"SLIME_ABSORB",rev)!=null&&peer.event(ownerId,"SLIME_ABSORB",rev)!=null&&stable(a,b),a,b);
                check(mucus(own,seat)==null&&mucus(peer,seat)==null
                        &&player(own.f(),seat).getInt("hp")==hp+(int)(ht*Math.min(.1+.025*rank,.15))
                        &&player(own.f(),seat).getInt("hp")==player(peer.f(),seat).getInt("hp")
                        &&player(peer.f(),1-seat).getInt("hp")==mateHP&&player(peer.f(),1-seat).getFloat("nextTime")==peerNext
                        &&Math.abs(player(own.f(),seat).getFloat("nextTime")-next)<.001f
                        &&own.event(ownerId,"SLIME_ABSORB",rev).getLong("inputSequence")==seq
                        &&peer.event(ownerId,"SLIME_ABSORB",rev).getLong("inputSequence")==-1,
                        "exact native zero spend, actual same entity deletion/HP and private action receipt");
                FreemanStarterNetworkSmoke.due(a,b,seat);
                long stale=own.client.submit(Kind.SLIME_ABSORB,id,0);await(()->own.rejected(stale),a,b);
                own.close();await(()->peer.f().getBoolean("paused"),peer);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(peer,back),peer,back);
                    check(mucus(back,seat)==null&&mucus(peer,seat)==null
                            &&FreemanStarterNetworkSmoke.talent(back,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.WATER_REVIVAL.ordinal()+1).getInt("rank")==rank,
                            "reconnect exact removed entity and native private rank");
                }
                System.out.println("PASS real two TCP seats WaterSlime owner-only native absorption, no time, stale/foreign denial, reconnect seat="+seat+" rank="+rank+" actual="+actual);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority error",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }


    public static final class DarkSlimeNetworkSmoke {
        private static boolean icon(Remote r,int id){
            for(JsonValue icon:r.f().get("selfBuffIcons"))if(icon.asInt()==id)return true;
            return false;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean actual=args.length>2&&args[2].equals("actual");
            boolean pvp=args[1].equals("pvp");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<Integer> id=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-dark-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,actual&&seat==0?HeroClass.SLIMEGIRL:HeroClass.WARRIOR,
                        actual&&seat==1?HeroClass.SLIMEGIRL:HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.DarkSlimeSmoke.fixture(r,seat,3,actual);
                        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat target=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.DarkSlimeSmoke.target(r,seat);
                        id.set(target.id());
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();ready.countDown();}
            },"native-dark-hook-authority");authority.start();
            if(!ready.await(60,java.util.concurrent.TimeUnit.SECONDS)||failure.get()!=null){
                server.close();authority.join(10000);throw new AssertionError("dark slime fixture before TCP",failure.get());
            }
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote own=seat==0?a:b,peer=seat==0?b:a;
                int hook=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.DARK_HOOK,
                    cd=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.DHCOOL;
                FreemanStarterNetworkSmoke.due(a,b,1-seat);
                int cell=FractionalClockNetworkSmoke.entity(own.f(),id.get()).getInt("cell");
                long invalid=peer.client.submit(Kind.DARK_HOOK,cell,0);
                await(()->peer.rejected(invalid),a,b);
                check(icon(own,hook)&&!icon(peer,hook)&&!icon(own,cd),"private actual owner's hook");
                FreemanStarterNetworkSmoke.due(a,b,seat);
                int peerCell=player(own.f(),1-seat).getInt("cell");
                long denied=own.client.submit(Kind.DARK_HOOK,peerCell,0);
                await(()->own.rejected(denied),a,b);
                check(!icon(own,cd)&&player(own.f(),1-seat).getInt("cell")==peerCell,"default friendly hook rejection without cooldown");
                if(pvp){
                    long first=own.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                    await(()->own.ack(first,true),a,b);
                    check(!own.f().getBoolean("friendlyFire"),"single vote not consent");
                    long second=peer.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                    await(()->peer.ack(second,true)&&a.f().getBoolean("friendlyFire")&&b.f().getBoolean("friendlyFire"),a,b);
                    cell=peerCell;
                }
                FreemanStarterNetworkSmoke.due(a,b,seat);
                int targetId=pvp?player(own.f(),1-seat).getInt("id"):id.get();
                int previous=cell,ownerId=player(own.f(),seat).getInt("id");
                float next=player(own.f(),seat).getFloat("nextTime");
                long revision=own.f().getLong("revision");
                long seq=own.client.submit(Kind.DARK_HOOK,cell,0);
                await(()->own.event(ownerId,"DARK_HOOK",revision)!=null&&peer.event(ownerId,"DARK_HOOK",revision)!=null&&stable(a,b),a,b);
                JsonValue x=own.event(ownerId,"DARK_HOOK",revision),y=peer.event(ownerId,"DARK_HOOK",revision);
                JsonValue target=FractionalClockNetworkSmoke.entity(own.f(),targetId),mate=FractionalClockNetworkSmoke.entity(peer.f(),targetId);
                check(x.getLong("inputSequence")==seq&&y.getLong("inputSequence")==-1
                        &&x.getInt("targetCell")==previous&&target.getInt("cell")!=previous&&target.getInt("cell")==mate.getInt("cell")
                        &&x.get("displacements").size==3&&y.get("displacements").size==3
                        &&icon(own,cd)&&!icon(peer,cd)&&Math.abs(player(own.f(),seat).getFloat("nextTime")-next)<.001f,
                        "same native forced movement and displacement receipt, private cooldown, zero time");
                if(pvp)check(icon(peer,com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.ROOTS),"consented peer gets actual roots");
                FreemanStarterNetworkSmoke.due(a,b,seat);
                long stale=own.client.submit(Kind.DARK_HOOK,previous,0);await(()->own.rejected(stale),a,b);
                own.close();await(()->peer.f().getBoolean("paused"),peer);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(peer,back),peer,back);
                    check(icon(back,cd)&&!icon(peer,cd)&&FractionalClockNetworkSmoke.entity(back.f(),targetId).getInt("cell")==target.getInt("cell"),
                            "reconnect actual movement and private cooldown");
                }
                System.out.println("PASS two TCP seats native DarkHook seat="+seat+" pvp="+pvp+" actual="+actual);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority error",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    public static final class RogueSmokeBombNetworkSmoke {
        private static final com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent[] RANKS={
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.HASTY_RETREAT,
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.BODY_REPLACEMENT,
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.SHADOW_STEP,
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.HEROIC_ENERGY};
        private static JsonValue log(JsonValue f,int owner){
            for(JsonValue e:f.get("entities"))if("NinjaLog".equals(e.getString("type",""))&&e.getInt("summonOwnerSlot")==owner)return e;
            return null;
        }
        private static boolean buff(JsonValue entity,String name){
            for(JsonValue b:entity.get("buffs"))if(name.equals(b.asString()))return true;
            return false;
        }
        private static void near(float a,float b,String m){check(Math.abs(a-b)<.001f,m+" actual="+a+" expected="+b);}
        private static JsonValue cast(Remote a,Remote b,int seat,int target,boolean instant)throws Exception{
            Remote owner=seat==0?a:b,peer=seat==0?b:a;
            FreemanStarterNetworkSmoke.due(a,b,seat);
            JsonValue initial=owner.f();int actor=player(initial,seat).getInt("id");
            float due=player(initial,seat).getFloat("nextTime"),other=player(initial,1-seat).getFloat("nextTime");
            float charge=initial.getFloat("armorCharge"),cost=initial.getFloat("armorChargeUse");
            long rev=initial.getLong("revision"),seq=owner.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
            check(seq>=0,"actual owner smoke action queued");
            await(()->FractionalClockNetworkSmoke.receipt(owner,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null
                    &&FractionalClockNetworkSmoke.receipt(peer,actor,Kind.TARGET_ARMOR_ABILITY,rev)!=null,a,b);
            JsonValue receipt=FractionalClockNetworkSmoke.receipt(owner,actor,Kind.TARGET_ARMOR_ABILITY,rev);
            JsonValue seen=FractionalClockNetworkSmoke.receipt(peer,actor,Kind.TARGET_ARMOR_ABILITY,rev);
            FractionalClockNetworkSmoke.checkViews(receipt,seen);
            check(receipt.get("event").getLong("inputSequence")==seq&&seen.get("event").getLong("inputSequence")==-1
                    &&receipt.get("event").getLong("actionId")==seen.get("event").getLong("actionId")
                    &&receipt.get("event").getInt("castColor")==com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb.COOP_SMOKE_COLOR
                    &&receipt.get("event").get("castTrace").size==0,"shared native teleport event with private input sequence, no beam");
            near(player(receipt,seat).getFloat("nextTime"),due+(instant?0:1),"authentic smoke actor time");
            near(player(receipt,1-seat).getFloat("nextTime"),other,"peer time unchanged");
            near(receipt.getFloat("armorCharge"),charge-cost,"exact private native class armor resource");
            check(player(receipt,seat).getInt("cell")==target
                    &&player(receipt,1-seat).getInt("cell")==player(initial,1-seat).getInt("cell"),"real teleport and unchanged peer");
            await(()->stable(a,b),a,b);return receipt;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch formed=new java.util.concurrent.CountDownLatch(1);int[] c={-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-rogue-smoke-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE)){
                        c[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.SmokeBombSmoke.fixture(r,seat);
                        formed.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);formed.countDown();server.close();}
            },"rogue-smoke-authority");authority.start();
            try{
                check(formed.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native fixture formed before socket clients");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote owner=seat==0?a:b,peer=seat==0?b:a;
                    FreemanStarterNetworkSmoke.due(a,b,seat);
                    check(owner.f().getBoolean("crownUnlocked")&&peer.f().getBoolean("crownUnlocked")
                            &&owner.f().get("availableArmorChoices").size==2
                            &&owner.f().get("availableArmorChoices").getInt(0)==1
                            &&owner.f().get("availableArmorChoices").getInt(1)==2,"actual D20 crown candidate only audited original choice");
                    FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.CHOOSE_ARMOR_ABILITY,1,0);
                    check(owner.f().getInt("armorAbility")==1&&owner.f().getBoolean("armorTargeting")
                            &&peer.f().getInt("armorAbility")==0&&peer.f().getFloat("armorCharge")==0,"private native class armor choice");
                    int[] ranks={1,1,3,4};
                    for(int i=0;i<RANKS.length;i++){
                        int id=RANKS[i].ordinal()+1;
                        check(FreemanStarterNetworkSmoke.talent(peer,id)==null,"peer not granted crown talent");
                        for(int n=0;n<ranks[i];n++)FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.UPGRADE_TALENT,id,n);
                    }
                    float normal=30f;
                    near(owner.f().getFloat("armorChargeUse"),normal,"original native heroic energy rank 4");
                    FreemanStarterNetworkSmoke.due(a,b,seat);
                    int source=player(owner.f(),seat).getInt("cell"),foreign=player(owner.f(),1-seat).getInt("cell");
                    float before=owner.f().getFloat("armorCharge");
                    long invalid=owner.client.submit(Kind.TARGET_ARMOR_ABILITY,foreign,0);
                    await(()->owner.rejected(invalid)||owner.ack(invalid,false),a,b);
                    FreemanStarterNetworkSmoke.due(a,b,seat);
                    near(owner.f().getFloat("armorCharge"),before,"occupied peer target rejected without charge");
                    JsonValue normalReceipt=cast(a,b,seat,c[0]-1,false);
                    JsonValue l=log(normalReceipt,seat);
                    check(l!=null&&l.getInt("cell")==source&&l.getInt("hp")==20&&l.getString("spriteType").equals("NinjaLogSprite")
                            &&buff(player(normalReceipt,seat),"Haste")&&buff(player(normalReceipt,seat),"Invisibility")
                            &&!buff(player(normalReceipt,1-seat),"Haste")&&!buff(player(normalReceipt,1-seat),"Invisibility"),
                            "native real log sprite and personal Hasty Retreat buffs");
                    int logId=l.getInt("id");
                    FreemanStarterNetworkSmoke.due(a,b,seat);
                    if(!buff(player(owner.f(),seat),"Invisibility")){
                        JsonValue cloak=FreemanStarterNetworkSmoke.item(owner,"CloakOfShadows");
                        check(cloak!=null,"native cloak available for actual Shadow Step");
                        FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.TOGGLE_CLOAK,cloak.getInt("handle"),0);
                        FreemanStarterNetworkSmoke.due(a,b,seat);
                    }
                    near(owner.f().getFloat("armorChargeUse"),(float)(normal*Math.pow(.84,3)),"native owner shadow-step charge discount");
                    JsonValue shadow=cast(a,b,seat,c[0],true);
                    check(log(shadow,seat).getInt("id")==logId&&log(shadow,1-seat)==null,"instant shadow step preserves only original owner's log");
                    owner.close();await(()->peer.f().getBoolean("paused"),peer);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(peer,back),peer,back);
                        check(log(back.f(),seat).getInt("id")==logId&&back.f().getInt("armorAbility")==1
                                &&back.f().getBoolean("armorTargeting")&&peer.f().getInt("armorAbility")==0,
                                "reconnect true native owner/log and exact private class armor");
                    }
                    System.out.println("PASS two real clients native Rogue Smoke Bomb, actual crown and all talents, normal/instant/reconnect seat="+seat);
                }
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    public static final class MixedFractionalClockNetworkSmoke {
        private static JsonValue glass(Remote owner){return FreemanStarterNetworkSmoke.item(owner,"TimekeepersHourglass");}
        private static float remaining(Remote r){
            for(JsonValue row:r.f().get("selfBuffDetails"))
                if(row.getInt("icon")==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.TIME)return row.getFloat("turns");
            return -1f;
        }
        private static JsonValue action(Remote a,Remote b,int seat,Kind kind,int cell,int quantity,boolean frozen)throws Exception{
            Remote owner=seat==0?a:b,peer=seat==0?b:a;
            await(()->stable(a,b)&&a.f().getInt("dueSlot")==seat,a,b);
            JsonValue initial=owner.f();int actor=player(initial,seat).getInt("id");
            float own=player(initial,seat).getFloat("nextTime"),mate=player(initial,1-seat).getFloat("nextTime");
            long rev=initial.getLong("revision"),seq=owner.client.submit(kind,cell,quantity);
            check(seq>=0,"actual mixed native wire input");
            await(()->FractionalClockNetworkSmoke.receipt(owner,actor,kind,rev)!=null
                    &&FractionalClockNetworkSmoke.receipt(peer,actor,kind,rev)!=null,a,b);
            JsonValue x=FractionalClockNetworkSmoke.receipt(owner,actor,kind,rev),
                    y=FractionalClockNetworkSmoke.receipt(peer,actor,kind,rev);
            FractionalClockNetworkSmoke.checkViews(x,y);
            check(x.get("event").getLong("inputSequence")==seq&&y.get("event").getLong("inputSequence")==-1
                    &&x.get("event").getLong("actionId")==y.get("event").getLong("actionId"),"single shared action and private input sequence");
            float expected=frozen||kind==Kind.HOURGLASS_STOP?0f:kind==Kind.WAIT?1f:.25f;
            FractionalClockNetworkSmoke.exact(player(x,seat).getFloat("nextTime")-own,expected,"real original action debt at current fractional phase");
            FractionalClockNetworkSmoke.exact(player(x,1-seat).getFloat("nextTime"),mate,"never changes the other actor deadline");
            await(()->stable(a,b),a,b);return x;
        }
        private static int personalWaits(Remote view,int waiter,long after){
            int count=0;JsonValue previous=null;
            for(JsonValue f:view.packets)if("snapshot".equals(f.getString("type"))||"frame".equals(f.getString("type"))){
                if("frame".equals(f.getString("type"))&&f.getLong("revision")>after){
                    JsonValue event=f.get("event");
                    if("HERO".equals(event.getString("type"))&&"WAIT".equals(event.getString("kind",""))
                            &&event.getInt("actorId")==player(f,waiter).getInt("id")){
                        check(previous!=null,"actual preceding wire frame for sustained wait");
                        FractionalClockNetworkSmoke.exact(player(f,waiter).getFloat("nextTime")-player(previous,waiter).getFloat("nextTime"),1f,
                                "each sustained wire wait is exactly one original personal tick");
                        FractionalClockNetworkSmoke.exact(player(f,1-waiter).getFloat("nextTime"),player(previous,1-waiter).getFloat("nextTime"),
                                "held wait never advances a fast peer's actor time");
                        count++;
                    }
                }
                previous=f;
            }
            return count;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String path=args[1],t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<com.watabou.utils.Bundle> proof=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-mixed-fraction-wire-"),"0.3.2fix1",1006);
                    com.watabou.utils.Bundle root;
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){root=store.read();}
                    try(CoopGeneratedRun run=CoopGeneratedRun.restore(root)){
                        proof.set(root.getBundle("mixedFraction"));ready.countDown();server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"mixed-fractional-authority");auth.start();
            try{
                check(ready.await(40,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual freshly restored world ready before auth sockets");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote owner=seat==0?a:b,peer=seat==0?b:a;
                    FreemanStarterNetworkSmoke.due(a,b,seat);
                    com.watabou.utils.Bundle p=proof.get();int rat=p.getInt("rat");
                    check(glass(owner)!=null&&glass(owner).getInt("hourglassCharge")==p.getInt("charge")
                            &&glass(owner).getBoolean("hourglassStopAllowed")&&glass(peer)==null&&remaining(peer)==-1f,
                            "actual native private restored freeze artifact/duration");
                    FractionalClockNetworkSmoke.exact(remaining(owner),p.getFloat("remaining"),"wire exact restored native freeze budget");
                    FractionalClockNetworkSmoke.exact(player(owner.f(),seat).getFloat("nextTime"),p.getFloat("owner"),"wire exact restored frozen actor clock");
                    FractionalClockNetworkSmoke.exact(player(peer.f(),1-seat).getFloat("nextTime"),p.getFloat("peer"),"wire exact peer native deadline");
                    float prior=remaining(owner),now=owner.f().getFloat("time");
                    int base=FractionalClockNetworkSmoke.entity(owner.f(),rat).getInt("cell")-owner.f().getInt("width");
                    int target=player(owner.f(),seat).getInt("cell")==base?base+1:base;
                    JsonValue frozenMove=action(a,b,seat,Kind.CELL,target,0,true);
                    check(player(frozenMove,seat).getInt("cell")==target&&Math.abs(prior-remaining(owner)-.25f)<.0002f,
                            "actual frozen quarter movement consumes precise budget");
                    FractionalClockNetworkSmoke.exact(owner.f().getFloat("time"),now,"actual frozen quarter movement keeps world time");
                    long after=owner.f().getLong("revision"),stand=peer.client.submit(Kind.STANDBY_ON,-1,0);
                    await(()->peer.ack(stand,true)&&player(peer.f(),1-seat).getBoolean("standby"),a,b);
                    check(!player(owner.f(),seat).getBoolean("standby"),"hold clock personal to only the other player");
                    action(a,b,seat,Kind.HOURGLASS_STOP,glass(owner).getInt("handle"),0,true);
                    check(remaining(owner)==-1f&&!glass(owner).getBoolean("hourglassStopAllowed"),"original freeze ends, not peer's action");
                    int attacks=0;
                    for(int i=0;i<35&&personalWaits(owner,1-seat,after)<2;i++){
                        action(a,b,seat,Kind.ATTACK,rat,0,false);attacks++;
                    }
                    int waits=personalWaits(owner,1-seat,after);
                    check(waits>=2&&attacks>=3,"peer's long press independently repeated alongside quarter-speed actual combat");
                    long off=peer.client.submit(Kind.STANDBY_OFF,-1,0);
                    await(()->peer.ack(off,true)&&!player(peer.f(),1-seat).getBoolean("standby"),a,b);
                    long released=owner.f().getLong("revision");
                    for(int i=0;i<12;i++){
                        await(()->stable(a,b),a,b);
                        if(a.f().getInt("dueSlot")==1-seat)break;
                        action(a,b,seat,Kind.ATTACK,rat,0,false);
                    }
                    check(a.f().getInt("dueSlot")==1-seat&&personalWaits(owner,1-seat,released)==0,"release stops repeated waits before actual manual peer opportunity");
                    action(a,b,1-seat,Kind.WAIT,-1,0,false);
                    check(personalWaits(owner,1-seat,released)==1,"short press is exactly one original personal native wait");
                    System.out.println("PASS two TCP clients restored native quarter freeze + personal hold/release and exact independent wait seat="+seat+" quarter attacks="+attacks);
                }
            }finally{server.close();auth.join(10000);if(failure.get()!=null)throw new AssertionError("mixed fractional authority failed",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }

    public static final class ExplorationPhaseNetworkSmoke {
        private static JsonValue commit(Remote a,Remote b,int seat,Kind kind,int cell,int amount)throws Exception{
            Remote owner=seat==0?a:b,mate=seat==0?b:a;
            await(()->stable(a,b)&&a.f().getInt("dueSlot")==seat,a,b);
            int id=player(owner.f(),seat).getInt("id");long rev=owner.f().getLong("revision"),seq=owner.client.submit(kind,cell,amount);
            check(seq>=0,"actual private exploration command queued");
            await(()->FractionalClockNetworkSmoke.receipt(owner,id,kind,rev)!=null
                    &&FractionalClockNetworkSmoke.receipt(mate,id,kind,rev)!=null,a,b);
            JsonValue x=FractionalClockNetworkSmoke.receipt(owner,id,kind,rev),y=FractionalClockNetworkSmoke.receipt(mate,id,kind,rev);
            FractionalClockNetworkSmoke.checkViews(x,y);
            check(x.get("event").getLong("inputSequence")==seq&&y.get("event").getLong("inputSequence")==-1
                    &&x.get("event").getLong("actionId")==y.get("event").getLong("actionId"),"real shared native action with owner-only input sequence");
            await(()->stable(a,b),a,b);return x;
        }
        private static void finish(Remote a,Remote b,int seat,com.watabou.utils.Bundle proof)throws Exception{
            Remote fast=seat==0?a:b,slow=seat==0?b:a;
            await(()->stable(a,b)&&a.f().getInt("dueSlot")==1-seat,a,b);
            float f=proof.getFloat("fast"),p=proof.getFloat("slow");
            FractionalClockNetworkSmoke.exact(player(fast.f(),seat).getFloat("nextTime"),f,"wire original staggered fast deadline");
            FractionalClockNetworkSmoke.exact(player(slow.f(),1-seat).getFloat("nextTime"),p,"wire original staggered slow deadline");
            int center=proof.getInt("center"),w=fast.f().getInt("width");
            JsonValue first=commit(a,b,1-seat,Kind.CELL,center+w+1,0);
            FractionalClockNetworkSmoke.exact(player(first,seat).getFloat("nextTime"),f,"restored phase not paired by a single player");
            FractionalClockNetworkSmoke.exact(player(first,1-seat).getFloat("nextTime")-p,1f,"actual original slow movement");
            await(()->stable(a,b)&&a.f().getInt("dueSlot")==seat,a,b);
            JsonValue food=FreemanStarterNetworkSmoke.item(fast,"Food");
            check(food!=null,"private original quickslot item");
            float own=player(fast.f(),seat).getFloat("nextTime"),other=player(fast.f(),1-seat).getFloat("nextTime");
            JsonValue instant=commit(a,b,seat,Kind.SET_QUICK_SLOT,food.getInt("handle"),5);
            FractionalClockNetworkSmoke.exact(player(instant,seat).getFloat("nextTime"),own,"zero-time native quickslot remains zero");
            FractionalClockNetworkSmoke.exact(player(instant,1-seat).getFloat("nextTime"),other,"instant action never completes exploration pair");
            int target=player(fast.f(),seat).getInt("cell")==center?center+1:center;
            JsonValue second=commit(a,b,seat,Kind.CELL,target,0);
            check("EXPLORATION".equals(second.getString("mode"))&&player(second,seat).getInt("cell")==target
                    &&player(second,1-seat).getInt("cell")==center+w+1,"both real original movement destinations");
            FractionalClockNetworkSmoke.exact(player(second,seat).getFloat("nextTime"),player(second,1-seat).getFloat("nextTime"),
                    "two real distinct native start phases align to same later deadline");
            check(player(second,seat).getFloat("nextTime")>=Math.max(own,other),"no refund of native existing debt");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String path=args[1],t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<com.watabou.utils.Bundle> proof=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-exploration-phase-wire-"),"0.3.2fix1",1006);
                    com.watabou.utils.Bundle root;
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){root=store.read();}
                    try(CoopGeneratedRun run=CoopGeneratedRun.restore(root)){
                        proof.set(root.getBundle("phaseProof"));ready.countDown();server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"exploration-phase-authority");auth.start();
            try{
                check(ready.await(40,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual original restored authority before connecting");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote fast=seat==0?a:b,slow=seat==0?b:a;
                    await(()->stable(a,b)&&a.f().getInt("dueSlot")==1-seat,a,b);
                    float now=slow.f().getFloat("time"),f=player(slow.f(),seat).getFloat("nextTime"),p=player(slow.f(),1-seat).getFloat("nextTime");
                    long rev=slow.f().getLong("revision");
                    fast.close();await(()->slow.f().getBoolean("paused"),slow);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(slow,back),slow,back);
                        check(back.f().getLong("revision")==rev,"reconnect no phantom world or ordinary action");
                        FractionalClockNetworkSmoke.exact(back.f().getFloat("time"),now,"reconnect exact original clock");
                        FractionalClockNetworkSmoke.exact(player(back.f(),seat).getFloat("nextTime"),f,"reconnect exact staggered fast deadline");
                        FractionalClockNetworkSmoke.exact(player(back.f(),1-seat).getFloat("nextTime"),p,"reconnect exact staggered slow deadline");
                        finish(seat==0?back:slow,seat==0?slow:back,seat,proof.get());
                    }
                }
                System.out.println("PASS actual dual TCP staggered safe walking (fresh JVM/reconnect) after both real ordinary actions seat="+seat);
            }finally{server.close();auth.join(10000);if(failure.get()!=null)throw new AssertionError("exploration phase authority failed",failure.get());check(!auth.isAlive(),"authority stopped");}
        }
    }

    public static final class WaterskinNetworkSmoke {
        private static JsonValue water(Remote r){
            JsonValue row=FreemanStarterNetworkSmoke.item(r,"Waterskin");check(row!=null,"actual private native starting skin");return row;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] cell={-1};
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-water-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                        cell[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.WaterskinSmoke.fixture(r,seat);
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"native-water-authority");auth.start();
            try{
                check(ready.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native water fixture formed");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote own=seat==0?a:b,peer=seat==0?b:a;
                    FreemanStarterNetworkSmoke.due(a,b,seat);
                    JsonValue item=water(own),other=water(peer),heap=FreemanStarterNetworkSmoke.heap(own,cell[0]);
                    check(item.getString("displayName").contains("3/20")&&other.getString("displayName").contains("7/20")
                            &&item.getInt("handle")!=other.getInt("handle")&&heap!=null
                            &&(heap.getInt("pickupSlotMask")&(1<<seat))!=0,"own physical dew and independent private waterskins");
                    int actor=player(own.f(),seat).getInt("id");long rev=own.f().getLong("revision");
                    long seq=own.client.submit(Kind.PICKUP_ITEM,heap.getInt("itemHandle"),0);
                    check(seq>=0,"actual native dew pickup");
                    await(()->FractionalClockNetworkSmoke.receipt(own,actor,Kind.PICKUP_ITEM,rev)!=null
                            &&FractionalClockNetworkSmoke.receipt(peer,actor,Kind.PICKUP_ITEM,rev)!=null,a,b);
                    await(()->stable(a,b)&&water(own).getString("displayName").contains("4/20"),a,b);
                    check(water(peer).getString("displayName").contains("7/20"),"only actual picker received dew");
                    int privateHandle=water(own).getInt("handle");
                    FreemanStarterNetworkSmoke.due(a,b,1-seat);
                    long invalid=peer.client.submit(Kind.DRINK_POTION,privateHandle,0);
                    await(()->peer.rejected(invalid)||peer.ack(invalid,false),a,b);
                    check(water(own).getString("displayName").contains("4/20")&&water(peer).getString("displayName").contains("7/20"),"peer cannot drink private handle");
                    FreemanStarterNetworkSmoke.due(a,b,seat);
                    float start=player(own.f(),seat).getFloat("nextTime"),otherTime=player(own.f(),1-seat).getFloat("nextTime");
                    long drinkRev=own.f().getLong("revision"),drinkSeq=own.client.submit(Kind.DRINK_POTION,water(own).getInt("handle"),0);
                    await(()->FractionalClockNetworkSmoke.receipt(own,actor,Kind.DRINK_POTION,drinkRev)!=null
                            &&FractionalClockNetworkSmoke.receipt(peer,actor,Kind.DRINK_POTION,drinkRev)!=null,a,b);
                    JsonValue x=FractionalClockNetworkSmoke.receipt(own,actor,Kind.DRINK_POTION,drinkRev),
                              y=FractionalClockNetworkSmoke.receipt(peer,actor,Kind.DRINK_POTION,drinkRev);
                    FractionalClockNetworkSmoke.checkViews(x,y);
                    check(x.get("event").getLong("inputSequence")==drinkSeq&&y.get("event").getLong("inputSequence")==-1
                            &&x.get("event").getInt("targetId")==-1&&y.get("event").getInt("targetId")==-1,"actual identical public receipt, private inventory handle not sent");
                    check(Math.abs(player(x,seat).getFloat("nextTime")-start-1f)<.001f
                            &&Math.abs(player(x,1-seat).getFloat("nextTime")-otherTime)<.001f,"one original drink turn, peer time unchanged");
                    await(()->stable(a,b)&&water(own).getString("displayName").contains("0/20"),a,b);
                    check(!water(own).getBoolean("drinkAllowed")&&water(own).getInt("quickSlot")==5
                            &&water(peer).getString("displayName").contains("7/20")&&player(own.f(),seat).getInt("hp")==player(own.f(),seat).getInt("maxHp"),"private exact consumed volume and native healing");
                    own.close();
                    await(()->peer.f()!=null&&peer.f().getBoolean("paused"),peer);
                    try(Remote resumed=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(resumed,peer)&&resumed.client.ready(),resumed,peer);
                        check(water(resumed).getString("displayName").contains("0/20")&&!water(resumed).getBoolean("drinkAllowed")
                                &&water(peer).getString("displayName").contains("7/20"),"actual independent TCP reconnect water state");
                    }
                }
            }finally{server.close();auth.join(10000);}
            if(failure.get()!=null)throw new AssertionError(failure.get());
            System.out.println("PASS actual dual TCP native dew, own one-turn water consumption, private capability/reconnect seat="+seat);
        }
    }
    /** Original encounter generated in a diagnostic fixture; production branch admission is unchanged. */
    public static final class NativeWarNetworkSmoke {
        private static int spawn(Level floor,Hero hero){
            for(int offset:PathFinder.NEIGHBOURS8){
                int c=hero.pos+offset;
                if(floor.insideMap(c)&&floor.passable[c]&&!floor.pit[c]&&floor.traps.get(c)==null&&Actor.findChar(c)==null)return c;
            }
            throw new AssertionError("native companion arrival");
        }
        private static Item sword(Hero h,int level){
            Shortsword sword=new Shortsword();sword.level(level);sword.identify(false);sword.cursed=false;sword.cursedKnown=true;
            check(sword.collect(h.belongings.backpack),"fixture physical identified sword");return sword;
        }
        private static CoopGeneratedRun fixture(boolean escrow)throws Exception{return fixture(escrow?0:-1,-1);}
        private static CoopGeneratedRun fixture(int escrowSeat,int duelSeat)throws Exception{return fixture(escrowSeat,duelSeat,-1,null);}
        private static CoopGeneratedRun fixture(int escrowSeat,int duelSeat,int privateLearner,int[] occupancy)throws Exception{
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-war-wire-"),"0.3.2fix1",1006);
            GamesInProgress.selectedClass=HeroClass.WARRIOR;Dungeon.seed=123456789L;Dungeon.daily=Dungeon.dailyReplay=false;Dungeon.customSeedText="";
            Dungeon.init();com.watabou.utils.Random.initCoopBase();
            // Both heroes receive ordinary original starting inventory. Enable test mode only after
            // that, exclusively to request the specific Tower generator; no test bags or tools.
            Hero b=new Hero();b.enableIndependentQuickSlots();b.live();HeroRandomizer.setupNewRun(b,HeroClass.WARRIOR);HeroClass.WARRIOR.initHero(b);
            Dungeon.challenges|=Challenges.TEST_MODE;
            Dungeon.branch=TowerLevel.BRANCH;Dungeon.depth=1;
            int target=Dungeon.scheduleTowerBossOverride(TowerBossGenerator.WAR_KNIGHT_ID);
            check(target>0,"actual native War generation");Dungeon.depth=target;
            Level floor=Dungeon.newLevel();check(floor instanceof TowerBossLevel,"actual Tower boss level");
            TowerBossLevel tower=(TowerBossLevel)floor;Dungeon.installCoopInitialLevel(tower);
            Hero a=Dungeon.hero;b.viewDistance=tower.viewDistance;
            CoopParty party=CoopParty.attach(tower,a,b,spawn(tower,a),privateLearner>=0);
            Item sword0=sword(a,4),sword1=sword(b,5);
            ThrowingKnife knives=new ThrowingKnife();knives.quantity(3);knives.identify(false);knives.cursed=false;knives.cursedKnown=true;
            check(knives.collect(a.belongings.backpack),"actual missile stack");
            int arena=-1;
            for(int c=0;c<tower.length();c++)if(tower.isBossArenaCell(c)&&tower.insideMap(c)&&tower.passable[c]
                    &&tower.traps.get(c)==null&&Actor.findChar(c)==null){arena=c;break;}
            check(arena>=0,"native arena");a.pos=arena;tower.occupyCell(a);
            WarBattleController battle=WarCommander.source(a);
            check(battle!=null&&battle.canCommand(a)&&battle.canCommand(b),"native preparation and both leases");
            if(escrowSeat>=0){
                Hero lender=party.heroes()[escrowSeat];Item loaned=escrowSeat==0?sword0:sword1;
                PrimordialHero warrior=null;for(Mob m:tower.mobs)if(m instanceof PrimordialHero&&((PrimordialHero)m).heroClass()==HeroClass.WARRIOR)warrior=(PrimordialHero)m;
                check(warrior!=null,"native carrier");battle.loans().lend(lender,warrior.id(),WarEquipmentLoans.Slot.WEAPON,loaned,1);
                boolean full=false;for(int i=0;i<200;i++){if(!new Shortsword().collect(lender.belongings.backpack)){full=true;break;}}
                check(full,"controlled full bag");
                tower.onBeforeLevelLeave();check(party.warReturnIds(lender).size()==1&&party.warReturnIds(party.heroes()[1-escrowSeat]).isEmpty(),"actual exit custody only original owner");
                Dungeon.detachCoopFloor();Dungeon.branch=0;Dungeon.depth=1;floor=Dungeon.newLevel();
                Dungeon.installCoopLevel(floor,floor.entrance());party.arriveOnFloor(floor,spawn(floor,a));
            }
            // Existing private constructor is reflected exclusively by the isolated test.
            java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);
            ctor.setAccessible(true);CoopGeneratedRun run=ctor.newInstance(floor,party);
            if(duelSeat>=0){
                // Accelerate only native objective damage, never assign phase/wins or invoke duel directly.
                for(int wave=1;wave<=3;wave++){
                    check(battle.startWave(party.heroes()[wave%2]),"actual controlled native wave");
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarEye eye=null;PrimordialHero warrior=null;
                    for(Mob m:tower.mobs){
                        if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarEye)eye=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarEye)m;
                        if(m instanceof PrimordialHero&&((PrimordialHero)m).heroClass()==HeroClass.WARRIOR)warrior=(PrimordialHero)m;
                    }
                    check(eye!=null&&warrior!=null,"actual original core and army unit");
                    final com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tboss.WarEye objective=eye;final PrimordialHero unit=warrior;
                    Actor.addDelayed(new Actor(){
                        {actPriority=VFX_PRIO;}
                        @Override protected boolean act(){objective.damage(10000,unit,com.shatteredpixel.shatteredpixeldungeon.actors.DamageTag.PHYSICAL);Actor.remove(this);return true;}
                    },0);
                    for(int n=0;n<500&&battle.phase()==WarBattleRules.Phase.COMMAND;n++){
                        Actor due=run.driver.due();check(due!=null,"actual wave driver");
                        if(due instanceof Hero&&run.driver.recovery(party.slotOf((Hero)due))==null){
                            int seat=party.slotOf((Hero)due);
                            check(party.inputs().submit(seat,party.inputs().lastSequence(seat)+1,party.inputs().epoch(),Kind.WAIT,-1),"actual commander WAIT");
                        }
                        check(run.driver.advanceOne()==com.shatteredpixel.shatteredpixeldungeon.actors.CoopFloorDriver.Result.ADVANCED,"actual native wave commit");
                    }
                    check(battle.wins()==wave,"actual native wave won");
                }
                check(battle.phase()==WarBattleRules.Phase.DUEL_READY,"actual original command victory");
                Hero requester=party.heroes()[duelSeat],other=party.heroes()[1-duelSeat];
                int boss=battle.liveOwner().pos;int adjacent=-1;
                for(int off:PathFinder.NEIGHBOURS8){
                    int cell=boss+off;if(tower.insideMap(cell)&&tower.passable[cell]&&!tower.pit[cell]&&Actor.findChar(cell)==null){adjacent=cell;break;}
                }
                check(adjacent>=0&&!tower.adjacent(other.pos,boss),"controlled test original near and far positions");
                requester.pos=adjacent;party.refreshVision();
            }
            if(privateLearner>=0&&occupancy==null){
                Hero learner=party.heroes()[privateLearner],peer=party.heroes()[1-privateLearner];
                com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand own=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost();
                com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand unknown=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost();
                own.level(3);unknown.level(3);
                check(own.collect(learner.belongings.backpack)&&unknown.collect(peer.belongings.backpack),"real native physical wand for each commander");
                own.identify(false);own.cursed=false;own.cursedKnown=true;
                unknown.levelKnown=true;unknown.cursedKnown=true;unknown.curChargeKnown=true;unknown.cursed=false;
                check(own.isIdentified()&&!unknown.isIdentified(),"physical examination alone cannot grant private type");
                PrimordialHero mage=null;
                for(Mob m:tower.mobs)if(m instanceof PrimordialHero&&((PrimordialHero)m).heroClass()==HeroClass.MAGE)mage=(PrimordialHero)m;
                check(mage!=null&&battle.loans().rejection(peer,mage.id(),WarEquipmentLoans.Slot.WAND,unknown,1)==WarEquipmentLoans.Rejection.UNKNOWN,
                        "unknown type rejected by actual native custody");
                party.refreshVision();int exclusive=-1;
                for(int c=0;c<tower.length();c++)if(tower.isBossArenaCell(c)&&tower.insideMap(c)&&tower.passable[c]&&!tower.pit[c]
                        &&tower.traps.get(c)==null&&tower.plants.get(c)==null&&Actor.findChar(c)==null
                        &&learner.fieldOfView[c]&&!peer.fieldOfView[c]){exclusive=c;break;}
                if(exclusive<0){
                    // Choose a genuine alternative arena position for this fixture's
                    // observer; the other actor and both native FOV algorithms stay unchanged.
                    for(int pos=0;pos<tower.length()&&exclusive<0;pos++)if(tower.isBossArenaCell(pos)&&tower.insideMap(pos)
                            &&tower.passable[pos]&&!tower.pit[pos]&&tower.traps.get(pos)==null&&Actor.findChar(pos)==null){
                        learner.pos=pos;tower.occupyCell(learner);party.refreshVision();
                        for(int c=0;c<tower.length();c++)if(tower.isBossArenaCell(c)&&tower.insideMap(c)&&tower.passable[c]&&!tower.pit[c]
                                &&tower.traps.get(c)==null&&tower.plants.get(c)==null&&Actor.findChar(c)==null
                                &&learner.fieldOfView[c]&&!peer.fieldOfView[c]){exclusive=c;break;}
                    }
                }
                check(exclusive>=0,"actual native War personal sight differs");
                // Position only the actual native configured unit in the visible lane.
                // Never write FOV bits, enemy identity or roster fields.
                mage.pos=exclusive;tower.occupyCell(mage);party.refreshVision();
                check(learner.fieldOfView[mage.pos]&&!peer.fieldOfView[mage.pos],"actual exclusive command unit");
            }
            if(occupancy!=null){
                Hero learner=party.heroes()[privateLearner];
                check(battle.startWave(learner),"actual original first shadow wave");
                Mob boss=battle.liveOwner();
                check(boss!=null&&tower.passable[boss.pos],"native boss occupies passable ground");
                int neighbor=-1;
                for(int off:PathFinder.NEIGHBOURS8){
                    int c=boss.pos+off;
                    if(tower.insideMap(c)&&tower.passable[c]&&!tower.pit[c]
                            &&tower.traps.get(c)==null&&tower.plants.get(c)==null&&Actor.findChar(c)==null){neighbor=c;break;}
                }
                check(neighbor>=0,"actual adjacent safe observation tile");
                learner.pos=neighbor;tower.occupyCell(learner);party.refreshVision();
                ArrayList<Integer> lane=new ArrayList<>();
                for(int c=0;c<tower.length()&&lane.size()<4;c++)
                    if(tower.isBossArenaCell(c)&&tower.insideMap(c)&&tower.passable[c]&&!tower.pit[c]
                            &&tower.traps.get(c)==null&&tower.plants.get(c)==null&&Actor.findChar(c)==null
                            &&learner.fieldOfView[c])lane.add(c);
                check(lane.size()==4,"four actual visible empty arena cells");
                ArrayList<Mob> shadows=new ArrayList<>();
                PrimordialHero mage=null;
                for(Mob mob:tower.mobs){
                    if(mob instanceof PrimordialHero&&((PrimordialHero)mob).heroClass()==HeroClass.MAGE)mage=(PrimordialHero)mob;
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarOwned source=
                            mob.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarOwned.class);
                    if(source!=null&&source.role()==com.shatteredpixel.shatteredpixeldungeon.actors.buffs.tboss.WarOwned.Role.SHADOW)
                        shadows.add(mob);
                }
                check(mage!=null&&shadows.size()>=2,"original generated native unit and shadow pair");
                Mob hidden=shadows.get(0),visible=shadows.get(1);
                mage.pos=lane.get(0);tower.occupyCell(mage);
                hidden.pos=lane.get(1);tower.occupyCell(hidden);
                visible.pos=lane.get(2);tower.occupyCell(visible);
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(hidden,
                        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility.class,120f);
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(boss,
                        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility.class,120f);
                // Fixture-only scheduling debt holds these genuine actors still
                // while both authenticated commanders submit zero-time orders.
                java.lang.reflect.Method defer=Actor.class.getDeclaredMethod("rebaseCoopActor",Actor.class,float.class);
                defer.setAccessible(true);
                for(Mob mob:tower.mobs)defer.invoke(null,mob,100f);
                com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar.assignBoss(boss);
                party.refreshVision();
                check(learner.fieldOfView[boss.pos]&&learner.fieldOfView[hidden.pos]&&learner.fieldOfView[visible.pos]
                            &&learner.fieldOfView[mage.pos]&&learner.fieldOfView[lane.get(3)]
                            &&Actor.findChar(hidden.pos)==hidden&&Actor.findChar(visible.pos)==visible
                            &&Actor.findChar(lane.get(3))==null&&hidden.invisible>0&&boss.invisible>0,
                        "truthful native occupancy and actual personal FOV");
                int[] exact={mage.id(),hidden.pos,hidden.id(),visible.pos,visible.id(),lane.get(3),boss.pos,boss.id()};
                System.arraycopy(exact,0,occupancy,0,exact.length);
            }
            return run;
        }
        private static JsonValue menu(Remote r){return r.f().get("war");}
        private static JsonValue unit(Remote r,String role){
            for(JsonValue u:menu(r).get("units"))if(role.equals(u.getString("role")))return u;
            throw new AssertionError("native unit "+role+" absent "+menu(r));
        }
        private static JsonValue item(Remote r,String type,int level){
            for(JsonValue i:r.f().get("inventory"))if(type.equals(i.getString("knownType",""))
                    &&(level==Integer.MIN_VALUE||i.getInt("displayedLevel")==level))return i;
            return null;
        }
        private static JsonValue offer(Remote r,Kind action,int unit,int item){
            for(JsonValue o:menu(r).get("offers"))if(action.name().equals(o.getString("action"))
                    &&(unit<0||o.getInt("unitId")==unit)&&(item<0||o.getInt("itemHandle")==item))return o;
            return null;
        }
        private static JsonValue handle(Remote r,int id){
            for(JsonValue o:menu(r).get("offers"))if(o.getInt("handle")==id)return o;
            return null;
        }
        private static void perform(Remote a,Remote b,int seat,Kind kind,int cell,int q,boolean success)throws Exception{
            reachTurn(a,b,seat);Remote r=seat==0?a:b;
            long revision=r.f().getLong("revision");int actor=player(r.f(),seat).getInt("id");
            float before=player(r.f(),seat).getFloat("nextTime");
            long seq=r.client.submit(kind,cell,q);check(seq>=0,"real request "+kind);
            if(!success){await(()->r.ack(seq,false)||r.rejected(seq),a,b);check(r.event(actor,kind.name(),revision)==null,"denied command never commits");}
            else {
                await(()->r.event(actor,kind.name(),revision)!=null||r.ack(seq,false)||r.rejected(seq),a,b);
                check(r.event(actor,kind.name(),revision)!=null,"actual command commit "+kind+" "+describe(a,b));
                await(()->stable(a,b),a,b);
                check(Math.abs(player(r.f(),seat).getFloat("nextTime")-before)<.001f,"original zero-turn command "+kind);
            }
        }
        private static void command(Remote a,Remote b)throws Exception{
            await(()->stable(a,b),a,b);
            check(menu(a).getBoolean("command")&&menu(b).getBoolean("command")&&menu(a).get("units").size==4&&menu(b).get("units").size>=3,
                    "authenticated both actual army projections");
            int warrior=unit(a,"WARRIOR").getInt("id"),huntress=unit(a,"HUNTRESS").getInt("id"),rogue=unit(b,"ROGUE").getInt("id");
            int aSword=item(a,"Shortsword",4).getInt("handle"),bSword=item(b,"Shortsword",5).getInt("handle");
            int offerA=offer(a,Kind.WAR_LEND,warrior,aSword).getInt("handle"),offerB=offer(b,Kind.WAR_LEND,warrior,bSword).getInt("handle");
            check(offerA!=offerB&&handle(a,offerB)==null&&handle(b,offerA)==null,"separate private physical loan offers");
            perform(a,b,1,Kind.WAR_LEND,offerA,1,false);
            perform(a,b,0,Kind.WAR_LEND,offerA,1,true);
            check(item(a,"Shortsword",4)==null&&item(b,"Shortsword",5)!=null
                    &&unit(a,"WARRIOR").getInt("occupied")==unit(b,"WARRIOR").getInt("occupied")
                    &&(unit(b,"WARRIOR").getInt("occupied")&1)!=0
                    &&offer(b,Kind.WAR_RETURN_LOAN,warrior,-1)==null,"shared physical slot and original owner's privacy");
            int returnA=offer(a,Kind.WAR_RETURN_LOAN,warrior,-1).getInt("handle");
            check(handle(b,returnA)==null,"partner sees occupancy but no private loan handle");
            perform(a,b,1,Kind.WAR_RETURN_LOAN,returnA,0,false);
            perform(a,b,1,Kind.WAR_LEND,offerB,1,false);
            perform(a,b,0,Kind.WAR_RETURN_LOAN,returnA,0,true);
            check(item(a,"Shortsword",4)!=null&&handle(a,returnA)==null,"exact native level item returned, capability retired");
            perform(a,b,0,Kind.WAR_RETURN_LOAN,returnA,0,false);
            int rogueLoan=offer(b,Kind.WAR_LEND,rogue,item(b,"Shortsword",5).getInt("handle")).getInt("handle");
            perform(a,b,1,Kind.WAR_LEND,rogueLoan,1,true);
            int rogueReturn=offer(b,Kind.WAR_RETURN_LOAN,rogue,-1).getInt("handle");
            perform(a,b,0,Kind.WAR_RETURN_LOAN,rogueReturn,0,false);
            perform(a,b,1,Kind.WAR_RETURN_LOAN,rogueReturn,0,true);
            check(item(b,"Shortsword",5)!=null,"other native seat physical weapon returned");
            JsonValue knife=item(a,"ThrowingKnife",Integer.MIN_VALUE);
            check(knife!=null&&knife.getInt("quantity")==3,"real native missile stack exists");
            int loan=offer(a,Kind.WAR_LEND,huntress,knife.getInt("handle")).getInt("handle");
            perform(a,b,0,Kind.WAR_LEND,loan,1,true);
            check(item(a,"ThrowingKnife",Integer.MIN_VALUE).getInt("quantity")==2&&offer(b,Kind.WAR_RETURN_LOAN,huntress,-1)==null,
                    "native split lender owns only remaining physical two");
            int returnB=offer(a,Kind.WAR_RETURN_LOAN,huntress,-1).getInt("handle");
            perform(a,b,1,Kind.WAR_RETURN_LOAN,returnB,0,false);
            perform(a,b,0,Kind.WAR_RETURN_LOAN,returnB,0,true);
            check(item(a,"ThrowingKnife",Integer.MIN_VALUE).getInt("quantity")==3,"native missile stack returns exactly");
            for(int seat=0;seat<2;seat++){
                Remote r=seat==0?a:b;JsonValue u=unit(r,seat==0?"WARRIOR":"ROGUE");
                perform(a,b,seat,Kind.WAR_ORDER,u.getInt("id"),u.getInt("cell"),true);
                check(unit(a,seat==0?"WARRIOR":"ROGUE").getString("order").equals("HOLD")
                        &&unit(b,seat==0?"WARRIOR":"ROGUE").getString("order").equals("HOLD"),"actual original HOLD projected to both seats");
            }
            for(int seat=0;seat<2;seat++){
                Remote r=seat==0?a:b;String role=seat==0?"WARRIOR":"ROGUE";
                perform(a,b,seat,Kind.WAR_ORDER,unit(r,role).getInt("id"),player(r.f(),seat).getInt("cell"),true);
                check(unit(a,role).getString("order").equals("WANDER")&&unit(b,role).getString("order").equals("WANDER"),
                        "actual original autonomous WANDER projected both seats");
            }
            int owner=menu(b).getInt("ownerId"),wave=menu(b).getInt("wave");
            perform(a,b,1,Kind.WAR_START_WAVE,owner,wave,true);
            check(menu(a).getString("phase").equals("COMMAND")&&menu(b).getInt("wave")==wave+1
                    &&!menu(a).getBoolean("start")&&!menu(b).getBoolean("start")
                    &&menu(a).get("offers").size==0&&menu(b).get("offers").size==0,"original first wave/command lease and stale loan offers removed");
            perform(a,b,0,Kind.WAR_START_WAVE,owner,wave,false);
            for(int seat=0;seat<2;seat++){
                Remote r=seat==0?a:b;String role=seat==0?"WARRIOR":"ROGUE";
                JsonValue target=null;
                for(int attempt=0;attempt<16&&target==null;attempt++){
                    reachTurn(a,b,seat);
                    for(JsonValue e:r.f().get("entities"))if(e.getInt("id")!=owner&&e.getBoolean("hostile")
                            &&r.f().getString("personalFov").charAt(e.getInt("cell"))=='1'){target=e;break;}
                    if(target==null){
                        long rev=r.f().getLong("revision");int requester=player(r.f(),seat).getInt("id");
                        check(r.client.submit(Kind.WAIT,-1,0)>=0,"actual commander waits for own army sight");
                        await(()->r.event(requester,"WAIT",rev)!=null,a,b);
                    }
                }
                check(target!=null,"actual visible original wave hostile seat "+seat);
                int id=target.getInt("id");
                // Autonomous WANDER may have moved the preferred unit beyond this
                // commander's real FOV while waiting for a hostile. Use a currently
                // disclosed, physically controlled unit rather than assume that
                // the original role can still be targeted (or widen private FOV).
                JsonValue visibleUnit=null;
                for(JsonValue u:menu(r).get("units")){
                    if(visibleUnit==null)visibleUnit=u;
                    if(role.equals(u.getString("role"))){visibleUnit=u;break;}
                }
                check(visibleUnit!=null,"actual commander has a currently visible native unit");
                role=visibleUnit.getString("role");
                perform(a,b,seat,Kind.WAR_ORDER,visibleUnit.getInt("id"),target.getInt("cell"),true);
                check(unit(r,role).getString("order").equals("ATTACK")&&unit(r,role).getInt("orderTarget")==id,
                        "actual native fixed hostile ATTACK source and current visible target");
            }
            System.out.println("PASS two TCP native War command leases, private loan capabilities, cross-seat rejection, split/return, HOLD/WANDER/ATTACK both seats, actual first wave and stale replay");
        }
        private static void escrow(Remote a,Remote b,int owner)throws Exception{
            await(()->stable(a,b),a,b);Remote r=owner==0?a:b,other=owner==0?b:a;
            JsonValue o=offer(r,Kind.WAR_CLAIM_RETURN,-1,-1);
            check(o!=null&&o.getInt("quantity")==1&&menu(other).get("offers").size==0&&menu(r).getInt("ownerId")==0,"private native escrow on ordinary next floor");
            int h=o.getInt("handle");perform(a,b,1-owner,Kind.WAR_CLAIM_RETURN,h,0,false);
            perform(a,b,owner,Kind.WAR_CLAIM_RETURN,h,0,false);
            check(handle(r,h)!=null&&item(r,"Shortsword",owner+4)==null,"full pack owner keeps exact custody");
            int drop=0;for(JsonValue i:r.f().get("inventory"))if(!i.getBoolean("equipped")&&i.getBoolean("dropAllowed")&&i.getInt("quantity")==1){drop=i.getInt("handle");break;}
            check(drop>0,"full native pack permits a physical drop");
            reachTurn(a,b,owner);long rev=r.f().getLong("revision");int actor=player(r.f(),owner).getInt("id");
            long seq=r.client.submit(Kind.DROP_ITEM,drop,1);
            await(()->r.event(actor,"DROP_ITEM",rev)!=null||r.ack(seq,false)||r.rejected(seq),a,b);
            check(r.event(actor,"DROP_ITEM",rev)!=null,"actual owner physical drop");
            await(()->stable(a,b),a,b);
            perform(a,b,owner,Kind.WAR_CLAIM_RETURN,h,0,true);
            check(item(r,"Shortsword",owner+4)!=null&&item(other,"Shortsword",owner+4)==null&&menu(r).get("offers").size==0,"only original owner reclaims exact item");
            perform(a,b,owner,Kind.WAR_CLAIM_RETURN,h,0,false);
            System.out.println("PASS two TCP native private escrow, wrong owner/full bag denial, physical bag relief, exact owner claim, stale replay owner "+owner);
        }
        private static void duel(Remote a,Remote b,int seat)throws Exception{
            await(()->stable(a,b),a,b);Remote near=seat==0?a:b,far=seat==0?b:a;
            check(menu(near).getString("phase").equals("DUEL_READY")&&menu(near).getBoolean("duel")
                            &&!menu(far).getBoolean("duel")&&!menu(near).getBoolean("command"),
                    "native legal adjacent participant only can start duel");
            int boss=menu(near).getInt("ownerId");
            perform(a,b,1-seat,Kind.WAR_DUEL,boss,0,false);
            perform(a,b,seat,Kind.WAR_DUEL,boss,0,true);
            check(menu(near).getString("phase").equals("DUEL")&&!menu(near).getBoolean("duel")
                    &&!menu(near).getBoolean("command")&&!menu(far).getBoolean("duel"),"actual original formal duel started once");
            perform(a,b,seat,Kind.WAR_DUEL,boss,0,false);
            System.out.println("PASS native three-wave victory, actual adjacent authenticated duel start zero time and distant/replay denial seat "+seat);
        }
        private static void privateCommand(Remote a,Remote b,int learner)throws Exception{
            await(()->stable(a,b),a,b);Remote own=learner==0?a:b,peer=learner==0?b:a;
            check(menu(own).getBoolean("command")&&menu(peer).getBoolean("command")
                    &&menu(own).getInt("ownerId")==menu(peer).getInt("ownerId"),"actual explicit native commander leases");
            JsonValue mage=unit(own,"MAGE");int id=mage.getInt("id"),cell=mage.getInt("cell");
            check(own.f().getBoolean("privateVision")&&peer.f().getBoolean("privateVision")
                    &&own.f().getString("personalFov").charAt(cell)=='1'&&peer.f().getString("personalFov").charAt(cell)=='0',
                    "actual separate native personal sight");
            for(JsonValue u:menu(peer).get("units"))check(u.getInt("id")!=id,"no hidden command unit in peer roster");
            for(JsonValue u:peer.f().get("entities"))check(u.getInt("id")!=id,"no hidden command entity outside roster");
            for(JsonValue q:menu(peer).get("offers"))check(q.getInt("unitId")!=id,"no hidden command capability");
            int wand=item(own,"WandOfFrost",3).getInt("handle");
            JsonValue loan=offer(own,Kind.WAR_LEND,id,wand);check(loan!=null,"known real wand can lend");
            String label=loan.getString("name");int image=loan.getInt("image"),handle=loan.getInt("handle");
            perform(a,b,1-learner,Kind.WAR_ORDER,id,cell,false);
            perform(a,b,1-learner,Kind.WAR_LEND,handle,1,false);
            perform(a,b,learner,Kind.WAR_LEND,handle,1,true);
            check(item(own,"WandOfFrost",3)==null,"actual physical wand leaves inventory");
            JsonValue ret=offer(own,Kind.WAR_RETURN_LOAN,id,-1);
            check(ret!=null&&ret.getString("name").equals(label)&&ret.getInt("image")==image&&offer(peer,Kind.WAR_RETURN_LOAN,id,-1)==null,
                    "unowned native held custody receipt retains exact owner's private name and randomized image");
            perform(a,b,1-learner,Kind.WAR_RETURN_LOAN,ret.getInt("handle"),0,false);
            perform(a,b,learner,Kind.WAR_RETURN_LOAN,ret.getInt("handle"),0,true);
            check(item(own,"WandOfFrost",3)!=null&&handle(own,ret.getInt("handle"))==null,"native wand returned once to right owner");
            System.out.println("PASS private native War roster/hidden command denial/known wand custody both clients learner "+learner);
        }
        private static boolean disclosed(Remote r,int id){
            for(JsonValue e:r.f().get("entities"))if(e.getInt("id")==id)return true;
            return false;
        }
        private static void occupancy(Remote a,Remote b,int seat,int[] proof)throws Exception{
            await(()->stable(a,b),a,b);Remote own=seat==0?a:b,peer=seat==0?b:a;
            check(own.f().getBoolean("privateVision")&&peer.f().getBoolean("privateVision")
                    &&menu(own).getBoolean("command")&&menu(peer).getBoolean("command")
                    &&menu(own).getString("phase").equals("COMMAND"),"actual private battle active");
            int mage=proof[0],hidden=proof[1],hiddenId=proof[2],visible=proof[3],visibleId=proof[4],
                    empty=proof[5],boss=proof[6],bossId=proof[7];
            for(Remote r:new Remote[]{a,b}){
                check(!disclosed(r,hiddenId)&&!disclosed(r,bossId)
                        &&(r.f().get("boss")==null||r.f().get("boss").isNull()),"no invisible actors or boss HUD in either actual frame");
            }
            String vision=own.f().getString("personalFov");
            check(vision.charAt(hidden)=='1'&&vision.charAt(visible)=='1'&&vision.charAt(empty)=='1'&&vision.charAt(boss)=='1'
                    &&disclosed(own,visibleId)&&unit(own,"MAGE").getInt("id")==mage,
                    "visible ground and authentic visible hostile control");
            for(int target:new int[]{empty,hidden,boss}){
                perform(a,b,seat,Kind.WAR_ORDER,mage,target,true);
                JsonValue u=unit(own,"MAGE");
                check(u.getString("order").equals("HOLD")&&u.getInt("orderCell")==target&&u.getInt("orderTarget")==-1
                        &&!disclosed(own,hiddenId)&&!disclosed(own,bossId),
                        "same native zero-turn HOLD for empty, hidden ordinary and hidden protected ground");
            }
            perform(a,b,seat,Kind.WAR_ORDER,mage,visible,true);
            check(unit(own,"MAGE").getString("order").equals("ATTACK")&&unit(own,"MAGE").getInt("orderTarget")==visibleId,
                    "actual disclosed hostile still gets original directed ATTACK");
            System.out.println("PASS private native War occupancy and boss HUD neutral commands seat "+seat);
        }
        public static void main(String[] args)throws Exception{
            boolean occupancyMode=args[0].startsWith("occupancy");
            int[] proof=occupancyMode?new int[8]:null;
            int priv=occupancyMode?Integer.parseInt(args[0].substring(9))
                    :args[0].startsWith("private")?Integer.parseInt(args[0].substring(7)):-1;
            boolean escrow=args[0].startsWith("escrow");int escrowOwner="escrow1".equals(args[0])?1:0;int duel=args[0].startsWith("duel")?Integer.parseInt(args[0].substring(4)):-1;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try(CoopGeneratedRun run=fixture(escrow?escrowOwner:-1,duel,priv,proof)){ready.countDown();server.serve(run);}
                catch(Throwable e){failure.set(e);ready.countDown();server.close();}},"native-war-test-authority");
            authority.start();
            check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"native War fixture ready");
            if(failure.get()!=null)throw new AssertionError("native War fixture failed",failure.get());
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                if(occupancyMode)occupancy(a,b,priv,proof);else if(priv>=0)privateCommand(a,b,priv);else if(escrow)escrow(a,b,escrowOwner);else if(duel>=0)duel(a,b,duel);else command(a,b);
            }finally{
                server.close();authority.join(10000);
                check(!authority.isAlive(),"native authority stopped");
                if(failure.get()!=null)throw new AssertionError("native War authority failed",failure.get());
            }
        }
    }
    /** Legal, fully expanded native inventories stressed through two authenticated sockets.
     * No test bags/tools, artificial payload rows, or production admission changes. */
    public static final class ExpandedPackFrameSmoke {
        private static void fill(com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag bag,
                                 Collection<Class<?>> choices)throws Exception{
            for(Class<?> type:choices){
                if(bag.items.size()>=bag.capacity())break;
                if(!Item.class.isAssignableFrom(type)||java.lang.reflect.Modifier.isAbstract(type.getModifiers()))continue;
                Item i=(Item)type.getDeclaredConstructor().newInstance();i.identify(false);i.cursed=false;i.cursedKnown=true;i.collect(bag);
            }
        }
        private static void repeated(com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag bag,Class<? extends Item> type)throws Exception{
            for(int n=0;n<200&&bag.items.size()<bag.capacity();n++){
                Item i=type.getDeclaredConstructor().newInstance();i.identify(false);i.cursed=false;i.cursedKnown=true;
                if(!i.collect(bag))break;
            }
        }
        private static Collection<Class<?>> types(Class<?>[] a,Collection<? extends Class<?>> b){
            ArrayList<Class<?>> out=new ArrayList<>(Arrays.asList(a));out.addAll(b);return out;
        }
        private static void pack(Hero h,int seat)throws Exception{
            com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier potions=new com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier();
            com.shatteredpixel.shatteredpixeldungeon.items.bags.ScrollHolder scrolls=new com.shatteredpixel.shatteredpixeldungeon.items.bags.ScrollHolder();
            com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster magic=new com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster();
            com.shatteredpixel.shatteredpixeldungeon.items.bags.HikingBackpack hiking=new com.shatteredpixel.shatteredpixeldungeon.items.bags.HikingBackpack();
            com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch velvet=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch.class);
            for(com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag bag:new com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag[]{potions,scrolls,magic,hiking})
                check(bag.collect(h.belongings.backpack),"legal normal bag acquired");
            Shortsword marker=new Shortsword();marker.level(seat+4);marker.identify(false);marker.cursed=false;marker.cursedKnown=true;
            check(marker.collect(h.belongings.backpack),"actual owner marker");
            fill(potions,types(com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.POTION.classes,
                    com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.ExoticPotion.regToExo.values()));
            fill(scrolls,types(com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.SCROLL.classes,
                    com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ExoticScroll.regToExo.values()));
            fill(velvet,types(com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.SEED.classes,
                    Arrays.asList(com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.STONE.classes)));
            repeated(magic,com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile.class);
            repeated(hiking,Shortsword.class);repeated(h.belongings.backpack,Shortsword.class);
            for(com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag bag:new com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag[]{potions,scrolls,magic,hiking,velvet,h.belongings.backpack})
                check(bag.items.size()==bag.capacity(),"legal original capacity full "+bag.getClass().getSimpleName());
        }
        private static int frameBytes(JsonValue f){return f.toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json).getBytes(StandardCharsets.UTF_8).length+1;}
        private static void verify(Remote a,Remote b){
            Set<Integer> all=new HashSet<>();
            for(Remote r:new Remote[]{a,b}){
                int seat=r.client.slot(),own=0,foreign=0;
                JsonValue f=r.f();int bytes=frameBytes(f);
                check(f.get("inventory").size>=120&&bytes>262144&&bytes<=MAX_FRAME,"real legal fully expanded inventory exceeds old wire cap within new bound "+bytes);
                for(JsonValue row:f.get("inventory")){
                    check(all.add(row.getInt("handle")),"recipient inventory handles physically independent");
                    if("Shortsword".equals(row.getString("knownType",""))){
                        if(row.getInt("displayedLevel")==seat+4)own++;
                        if(row.getInt("displayedLevel")==5-seat)foreign++;
                    }
                }
                check(own==1&&foreign==0,"legal full-size frame does not leak other seat's identified physical item");
                System.out.println("PASS actual legal fully expanded inventory "+seat+" rows="+f.get("inventory").size+" bytes="+bytes);
            }
        }
        private static String line(java.io.InputStream in,int cap)throws Exception{
            java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();
            for(int c;(c=in.read())>=0;){if(c=='\n')return new String(bytes.toByteArray(),StandardCharsets.UTF_8);
                if(bytes.size()>=cap)throw new AssertionError("test line bound");bytes.write(c);}
            return null;
        }
        private static void oversizedRequest(int port,String token)throws Exception{
            try(Socket old=new Socket("127.0.0.1",port)){
                old.setSoTimeout(8000);
                old.getOutputStream().write((encode(object("type","hello","protocol",VERSION-1,"slot",0,"token",token))+"\n").getBytes(StandardCharsets.UTF_8));
                old.getOutputStream().flush();check(old.getInputStream().read()==-1,"old smaller receive-cap protocol rejected");
            }
            try(Socket raw=new Socket("127.0.0.1",port)){
                raw.setSoTimeout(8000);
                raw.getOutputStream().write((encode(object("type","hello","protocol",VERSION,"slot",0,"token",token))+"\n").getBytes(StandardCharsets.UTF_8));raw.getOutputStream().flush();
                String welcome=line(raw.getInputStream(),MAX_FRAME);
                check(welcome!=null&&new com.badlogic.gdx.utils.JsonReader().parse(welcome).getString("type").equals("welcome"),"actual authenticated slot before oversize request");
                byte[] request=new byte[MAX_REQUEST+1];Arrays.fill(request,(byte)'x');
                raw.getOutputStream().write(request);raw.getOutputStream().flush();
                int count=0;while(raw.getInputStream().read()>=0)check(++count<=2*MAX_FRAME,"bounded previously queued reply");
                System.out.println("PASS oversized authenticated request disconnects only peer; old protocol rejected");
            }
        }
        private static void responseBound(int cap,boolean overflow)throws Exception{
            // A stand-alone loopback test peer sends invalid transport-sized data; it is not a game server or fixture.
            try(java.net.ServerSocket listener=new java.net.ServerSocket(0,1,java.net.InetAddress.getByName("127.0.0.1"))){
                AtomicReference<Throwable> failure=new AtomicReference<>();
                java.util.concurrent.atomic.AtomicBoolean eof=new java.util.concurrent.atomic.AtomicBoolean();
                Thread peer=new Thread(()->{
                    try(Socket s=listener.accept()){
                        s.setSoTimeout(25000);
                        byte[] content=new byte[cap];Arrays.fill(content,(byte)'x');
                        if(overflow){
                            byte[] prefix="{\"type\":\"probe\",\"padding\":\"".getBytes(StandardCharsets.UTF_8),suffix="\"}\n".getBytes(StandardCharsets.UTF_8);
                            System.arraycopy(prefix,0,content,0,prefix.length);System.arraycopy(suffix,0,content,content.length-suffix.length,suffix.length);
                        }
                        try{
                            if(overflow){for(int i=0;i<20;i++){s.getOutputStream().write(content);s.getOutputStream().flush();}}
                            else {s.getOutputStream().write(content);s.getOutputStream().write('\n');s.getOutputStream().flush();}
                        }catch(java.io.IOException expected){/* A deliberately overflowed transport may close during the write. */}
                        try{while(s.getInputStream().read()>=0){}eof.set(true);}
                        catch(java.net.SocketTimeoutException timeout){throw timeout;}
                        catch(java.io.IOException disconnected){eof.set(true);}
                    }catch(Throwable t){failure.set(t);}
                },"bounded-frame-peer");peer.start();
                try(CoopWireClient wire=new CoopWireClient("127.0.0.1",listener.getLocalPort(),"",cap)){
                    check(!wire.send(new String(new char[MAX_REQUEST]).replace('\0','x')),"wire request limit unchanged");
                    peer.join(30000);check(!peer.isAlive()&&failure.get()==null&&eof.get(),"actual oversized/aggregate response closes client");
                    long queued=0;boolean rejected=false;
                    for(String packet;(packet=wire.poll())!=null;){
                        if(packet.contains("\"type\":\"transport_error\"")){rejected=true;break;}
                        queued+=packet.getBytes(StandardCharsets.UTF_8).length+1;
                    }
                    check(rejected&&(overflow?queued>0&&queued<=CoopWireClient.MAX_QUEUED_NATIVE_BYTES:queued==0),
                            "no oversized response delivered and bounded queued bytes "+queued);
                    System.out.println("PASS actual "+(overflow?"aggregate native response queue budget":"overlong response rejection")+" bytes="+queued+" cap="+cap);
                }finally{listener.close();peer.join(1000);}
            }
        }
        private static void full()throws Exception{
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-full-native-bags-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                        pack(run.party.heroes()[0],0);pack(run.party.heroes()[1],1);run.party.refreshVision();server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"legal-full-native-authority");authority.start();
            Remote a=null,b=null,rejoin=null;
            try{
                oversizedRequest(server.port(),t0);
                // The malformed authenticated peer is gone; both full-size real players authenticate normally.
                Thread.sleep(100);
                a=new Remote(server.port(),0,t0);b=new Remote(server.port(),1,t1);final Remote aa=a,bb=b;
                await(()->stable(aa,bb),a,b);verify(a,b);
                long streamRevision=a.f().getLong("revision");int seat=a.f().getInt("dueSlot");
                Remote due=seat==0?a:b;int actor=player(due.f(),seat).getInt("id");
                check(due.client.submit(Kind.WAIT,-1,0)>=0,"actual native full-pack input still permitted");
                await(()->due.event(actor,"WAIT",streamRevision)!=null,a,b);await(()->stable(aa,bb),a,b);
                verify(a,b);
                b.close();b=null;
                await(()->aa.f().getBoolean("paused"),a);
                rejoin=new Remote(server.port(),1,t1);final Remote rr=rejoin;
                await(()->stable(aa,rr),a,rejoin);verify(a,rejoin);
                System.out.println("PASS legal full native frames accepted on both authenticated seats after action and reconnect");
            }finally{
                if(a!=null)a.close();if(b!=null)b.close();if(rejoin!=null)rejoin.close();
                server.close();authority.join(10000);check(!authority.isAlive(),"actual full native authority stopped");
                if(failure.get()!=null)throw new AssertionError("expanded inventory authority failed",failure.get());
            }
        }
        public static void main(String[] args)throws Exception{
            check(MAX_REQUEST==8192&&CoopWireClient.MAX_FRAME==8192&&MAX_FRAME==1024*1024,"bounded independent request and response caps");
            boolean tooLarge=false;
            try{encode(object("type","probe","padding",new String(new char[MAX_FRAME]).replace('\0','x')));}
            catch(CoopNativeProtocol.FrameLimitException expected){tooLarge=true;}
            check(tooLarge,"server encoder refuses unpublishable frame before send");
            CoopWireClient.ByteBudget budget=new CoopWireClient.ByteBudget(CoopWireClient.MAX_QUEUED_NATIVE_BYTES);
            for(int i=0;i<16;i++)check(budget.reserve(MAX_FRAME),"bounded exact queued response");
            check(!budget.reserve(1),"aggregate response cap enforced");budget.release(MAX_FRAME);check(budget.reserve(MAX_FRAME),"released byte capacity reused");
            responseBound(CoopWireClient.MAX_FRAME,false);responseBound(MAX_FRAME,false);responseBound(MAX_FRAME,true);
            full();
        }
    }

    public static final class AnkhNetworkSmoke {
        private static JsonValue item(Remote r,String kind) {return FreemanStarterNetworkSmoke.item(r,kind);}
        private static int blessed(Remote r){
            int n=0;for(JsonValue row:r.f().get("inventory"))if("Ankh".equals(row.getString("knownType",""))&&row.getBoolean("ankhBlessed"))n++;
            return n;
        }
        private static void act(Remote a,Remote b,int seat,Kind kind,int target,int value,boolean valid)throws Exception{
            FreemanStarterNetworkSmoke.due(a,b,seat);Remote r=seat==0?a:b,p=seat==0?b:a;
            int id=player(r.f(),seat).getInt("id");long rev=r.f().getLong("revision");
            float start=player(r.f(),seat).getFloat("nextTime"),other=player(r.f(),1-seat).getFloat("nextTime");
            long seq=r.client.submit(kind,target,value);check(seq>=0,"actual submitted "+kind);
            if(!valid){await(()->r.rejected(seq)||r.ack(seq,false),a,b);return;}
            await(()->FractionalClockNetworkSmoke.receipt(r,id,kind,rev)!=null&&FractionalClockNetworkSmoke.receipt(p,id,kind,rev)!=null,a,b);
            if(kind==Kind.BLESS_ANKH){
                JsonValue x=FractionalClockNetworkSmoke.receipt(r,id,kind,rev),y=FractionalClockNetworkSmoke.receipt(p,id,kind,rev);
                FractionalClockNetworkSmoke.checkViews(x,y);
                check(x.get("event").getLong("inputSequence")==seq&&y.get("event").getLong("inputSequence")==-1&&
                        x.get("event").getInt("targetId")==-1&&y.get("event").getInt("targetId")==-1,"private handle never disclosed");
                check(Math.abs(player(x,seat).getFloat("nextTime")-start-1f)<.001f&&
                        Math.abs(player(x,1-seat).getFloat("nextTime")-other)<.001f,"one original turn only");
            }
            await(()->stable(a,b),a,b);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] c={-1};
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-ankh-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                    c[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.AnkhSmoke.fixture(r,seat);
                    ready.countDown();server.serve(r);
                }
            }catch(Throwable t){failure.set(t);ready.countDown();server.close();}},"native-ankh-authority");auth.start();
            try{
                check(ready.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native ankh fixture");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote r=seat==0?a:b,p=seat==0?b:a;
                    FreemanStarterNetworkSmoke.due(a,b,seat);
                    JsonValue own=item(r,"Ankh"),other=item(p,"Ankh");
                    check(own!=null&&other!=null&&own.getInt("handle")!=other.getInt("handle")&&own.getBoolean("ankhBlessAllowed")
                          &&item(r,"Waterskin").getString("displayName").contains("24/35"),"own original private capability");
                    act(a,b,1-seat,Kind.BLESS_ANKH,own.getInt("handle"),0,false);
                    act(a,b,seat,Kind.BLESS_ANKH,own.getInt("handle"),0,true);
                    check(blessed(r)==1&&blessed(p)==0&&item(r,"Waterskin").getString("displayName").contains("4/35")&&
                        item(p,"Waterskin").getString("displayName").contains("20/20"),"actual native individual consumption");
                    act(a,b,seat,Kind.BLESS_ANKH,item(r,"Ankh").getInt("handle"),0,false);
                    act(a,b,1-seat,Kind.THROW_ITEM,item(p,"Ankh").getInt("handle"),c[0],true);
                    JsonValue heap=FreemanStarterNetworkSmoke.heap(r,c[0]);
                    check(heap!=null&&heap.getInt("pickupSlotMask")==3&&item(p,"Ankh")==null,"native blessed physical shared heap");
                    act(a,b,seat,Kind.CELL,c[0],0,true);
                    act(a,b,seat,Kind.PICKUP_ITEM,FreemanStarterNetworkSmoke.heap(r,c[0]).getInt("itemHandle"),0,true);
                    check(blessed(r)==2&&blessed(p)==0&&item(r,"Waterskin").getString("displayName").contains("4/35"),"actual transfer without second dew consumption");
                    r.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote resumed=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(resumed,p)&&resumed.client.ready(),resumed,p);
                        check(blessed(resumed)==2&&blessed(p)==0&&item(resumed,"Waterskin").getString("displayName").contains("4/35"),"actual private reconnect preserves physical items");
                    }
                }
            }finally{server.close();auth.join(10000);}
            if(failure.get()!=null)throw new AssertionError(failure.get());
            System.out.println("PASS actual dual TCP native independent Ankh blessing, well throw, physical transfer and reconnect seat="+seat);
        }
    }

    /** Original construction warning/impact over two authenticated clients. The
     * diagnostic generates and advances a real native branch; admission stays closed. */
    public static final class TowerConstructionNetworkSmoke {
        private static Set<Integer> rocks(JsonValue frame){
            Set<Integer> result=new HashSet<>();
            JsonValue data=frame.get("hazards");String fov=frame.getString("renderFov");
            for(int i=0;i<data.size;i+=2)if((data.getInt(i+1)&TERRAIN_COLLAPSE_WARNING)!=0){
                int c=data.getInt(i);check(fov.charAt(c)=='1',"never disclose hidden native warning");result.add(c);
            }
            return result;
        }
        private static JsonValue impact(Remote r,int seat,int hp){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.getFloat("time")==15f
                    &&player(f,seat).getInt("hp")<hp)return f;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int victim=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-construction-wire-"),"0.3.2fix1",1006);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerConstructionSmoke.generation();
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerConstructionSmoke.warning(victim);
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);
                    ctor.setAccessible(true);
                    try(CoopGeneratedRun run=ctor.newInstance(
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerConstructionSmoke.tower,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerConstructionSmoke.party)){
                        server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"native-construction-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                Remote owner=victim==0?a:b,peer=victim==0?b:a;
                Set<Integer> mine=rocks(owner.f()),other=rocks(peer.f());
                int hitCell=player(owner.f(),victim).getInt("cell"),safeCell=player(peer.f(),1-victim).getInt("cell");
                int hp=player(owner.f(),victim).getInt("hp"),safeHP=player(peer.f(),1-victim).getInt("hp");
                check(owner.f().getFloat("time")==13f&&peer.f().getFloat("time")==13f
                        &&mine.contains(hitCell)&&other.contains(hitCell)&&!other.contains(safeCell)
                        &&mine.equals(other)&&owner.f().getString("personalFov").charAt(hitCell)=='1'
                        &&peer.f().getString("personalFov").charAt(hitCell)=='0',
                        "actual exact t13 shared rock warnings, disjoint personal vision over both sockets");
                for(int i=0;i<16&&impact(owner,victim,hp)==null;i++){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    Remote due=a.f().getInt("dueSlot")==0?a:b;
                    int actor=player(due.f(),due.client.slot()).getInt("id");
                    long revision=due.f().getLong("revision"),epoch=due.f().getLong("inputEpoch");
                    long seq=due.client.submit(Kind.WAIT,-1,0);check(seq>=0,"real dual wait action");
                    await(()->due.event(actor,"WAIT",revision)!=null||due.rejected(seq)||due.ack(seq,false)
                            ||due.f().getLong("inputEpoch")!=epoch||impact(owner,victim,hp)!=null,a,b);
                }
                await(()->impact(owner,victim,hp)!=null&&impact(peer,victim,hp)!=null,a,b);
                JsonValue x=impact(owner,victim,hp),y=impact(peer,victim,hp);
                int actual=player(x,victim).getInt("hp");
                check(actual<=hp-35&&actual>=hp-70&&actual==player(y,victim).getInt("hp")
                        &&player(x,1-victim).getInt("hp")==safeHP&&player(y,1-victim).getInt("hp")==safeHP
                        &&CoopSlimeNetworkSmoke.buff(player(x,victim),"Paralysis")&&CoopSlimeNetworkSmoke.buff(player(y,victim),"Paralysis")
                        &&rocks(x).isEmpty()&&rocks(y).isEmpty(),"same actual t15 hit, paralysis and cleared warning in authenticated client frames");
                System.out.println("PASS native construction exact original impact through two authenticated sockets seat="+victim+" loss="+(hp-actual));
            }finally{
                server.close();authority.join(10000);check(!authority.isAlive(),"native authority stopped");
                if(failure.get()!=null)throw new AssertionError("native construction authority failed",failure.get());
            }
        }
    }

    /** Two authenticated wire users charge and resolve one genuine original
     * CHAOS cycle; no gate or fixture endpoint is shipped. */
    public static final class TowerChaosNetworkSmoke {
        private static JsonValue wand(Remote r){
            for(JsonValue item:r.f().get("inventory"))
                if("WandOfDisintegration".equals(item.getString("knownType",""))&&item.getInt("displayedLevel")==11)return item;
            throw new AssertionError("missing owned real +11 wand");
        }
        private static JsonValue energy(Remote r){
            for(JsonValue row:r.f().get("selfBuffDetails"))
                if(row.getInt("icon")==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.WAND
                        &&"NATIVE".equals(row.getString("mode")))return row;
            throw new AssertionError("missing native chaos status");
        }
        private static void bothEnergy(Remote a,Remote b,int value){
            JsonValue x=energy(a),y=energy(b);
            check(x.getString("metric").equals(Integer.toString(value))&&y.getString("metric").equals(Integer.toString(value))
                    &&x.getString("description").equals(y.getString("description"))&&x.getString("description").contains("\n"),
                    "actual shared magic energy and native event forecast from independent owner rows");
        }
        private static JsonValue reward(Remote r){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.getFloat("time")==49.5f
                    &&CoopSlimeNetworkSmoke.buff(player(f,0),"ChaosShield")&&CoopSlimeNetworkSmoke.buff(player(f,1),"ChaosShield"))return f;
            return null;
        }
        private static void cast(Remote a,Remote b,int seat,int target,int previous)throws Exception{
            reachTurn(a,b,seat);Remote own=seat==0?a:b,peer=seat==0?b:a;
            JsonValue item=wand(own),foreign=wand(peer);
            int handle=item.getInt("handle"),wrong=foreign.getInt("handle"),charge=item.getInt("wandCharges"),otherCharge=foreign.getInt("wandCharges");
            check(handle!=wrong&&"GROUND".equals(item.getString("zapAim"))&&item.getBoolean("zapAllowed")
                    &&own.f().getString("personalFov").charAt(target)=='1',"actual private item and visible native target");
            float next=player(own.f(),seat).getFloat("nextTime");
            long rejected=own.client.submit(Kind.ZAP_WAND,wrong,target);
            check(rejected>=0,"actual wrong owner request");
            await(()->own.rejected(rejected)||own.ack(rejected,false),a,b);
            await(()->stable(a,b),a,b);
            bothEnergy(a,b,previous);
            check(player(own.f(),seat).getFloat("nextTime")==next&&wand(own).getInt("wandCharges")==charge&&wand(peer).getInt("wandCharges")==otherCharge,
                    "foreign handle costs no time/charge/energy");
            long revision=own.f().getLong("revision");int actor=player(own.f(),seat).getInt("id");
            long seq=own.client.submit(Kind.ZAP_WAND,handle,target);check(seq>=0,"actual owner wand input");
            await(()->own.event(actor,"ZAP_WAND",revision)!=null&&peer.event(actor,"ZAP_WAND",revision)!=null,a,b);
            await(()->stable(a,b),a,b);
            bothEnergy(a,b,previous+13);
            check(wand(own).getInt("wandCharges")==charge-1&&wand(peer).getInt("wandCharges")==otherCharge,"physical charge decrements only caster");
        }
        public static void main(String[] args)throws Exception{
            int first=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> targets=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-chaos-wire-"),"0.3.2fix1",1006);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerChaosSmoke.generation(TowerChaosController.Event.FORESIGHT);
                    targets.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerChaosSmoke.targets.clone());
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);
                    ctor.setAccessible(true);
                    try(CoopGeneratedRun run=ctor.newInstance(com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerChaosSmoke.tower,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerChaosSmoke.party)){server.serve(run);}
                }catch(Throwable t){failure.set(t);server.close();}
            },"native-chaos-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                bothEnergy(a,b,0);
                String originalForecast=energy(a).getString("description");
                cast(a,b,first,targets.get()[first],0);
                cast(a,b,1-first,targets.get()[1-first],13);
                check(!originalForecast.equals(energy(a).getString("description")),"native optimized event forecast changed for both");
                for(int i=0;i<160&&reward(a)==null;i++){
                    await(()->stable(a,b),a,b);
                    Remote due=a.f().getInt("dueSlot")==0?a:b;
                    int actor=player(due.f(),due.client.slot()).getInt("id");
                    long revision=due.f().getLong("revision"),epoch=due.f().getLong("inputEpoch");
                    long seq=due.client.submit(Kind.WAIT,-1,0);
                    if(seq<0)continue;
                    await(()->due.event(actor,"WAIT",revision)!=null||due.rejected(seq)||due.ack(seq,false)
                            ||due.f().getLong("inputEpoch")!=epoch||reward(a)!=null,a,b);
                }
                await(()->reward(a)!=null&&reward(b)!=null,a,b);
                JsonValue x=reward(a),y=reward(b);
                check(x.getLong("revision")==y.getLong("revision")
                        &&CoopSlimeNetworkSmoke.buff(player(x,0),"GreaterHaste")&&CoopSlimeNetworkSmoke.buff(player(x,1),"GreaterHaste")
                        &&CoopSlimeNetworkSmoke.buff(player(y,0),"GreaterHaste")&&CoopSlimeNetworkSmoke.buff(player(y,1),"GreaterHaste"),
                        "real shared native reward at exact accelerated 49.5 turns, independently projected both recipients");
                System.out.println("PASS two authenticated physical casts, foreign denial, original energy forecast, native reward t49.5 first seat="+first);
            }finally{
                server.close();authority.join(10000);check(!authority.isAlive(),"real chaos authority stopped");
                if(failure.get()!=null)throw new AssertionError("native chaos authority failed",failure.get());
            }
        }
    }
    public static final class TowerFuryNetworkSmoke {
        private static JsonValue reward(Remote r){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))
                    &&CoopSlimeNetworkSmoke.buff(player(f,0),"Invulnerability")
                    &&CoopSlimeNetworkSmoke.buff(player(f,1),"Invulnerability")
                    &&CoopSlimeNetworkSmoke.buff(player(f,0),"Bless")
                    &&CoopSlimeNetworkSmoke.buff(player(f,1),"Bless"))return f;
            return null;
        }
        public static void main(String[] args)throws Exception {
            int seat=Integer.parseInt(args[0]);long seed=Long.parseLong(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.atomic.AtomicInteger aim=new java.util.concurrent.atomic.AtomicInteger(-1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fury-wire-"),"0.3.2fix1",1006);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFurySmoke.prepare(seat);
                    aim.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFurySmoke.aim);
                    com.watabou.utils.Random.restoreCoopBase(seed);
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);
                    ctor.setAccessible(true);
                    try(CoopGeneratedRun run=ctor.newInstance(Dungeon.level,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFurySmoke.party)){server.serve(run);}
                }catch(Throwable t){failure.set(t);server.close();}
            },"native-fury-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                check(a.f().getInt("dueSlot")==seat&&reward(a)==null&&reward(b)==null,"actual input owner at original negative Fury boundary");
                Remote own=seat==0?a:b,peer=seat==0?b:a;
                JsonValue wand=TowerChaosNetworkSmoke.wand(own),foreign=TowerChaosNetworkSmoke.wand(peer);
                int handle=wand.getInt("handle"),charge=wand.getInt("wandCharges"),otherCharge=foreign.getInt("wandCharges");
                int actor=player(own.f(),seat).getInt("id");
                float time=own.f().getFloat("time"),next=player(own.f(),seat).getFloat("nextTime");
                float peerNext=player(peer.f(),1-seat).getFloat("nextTime");
                long bad=own.client.submit(Kind.ZAP_WAND,foreign.getInt("handle"),aim.get());
                check(bad>=0,"real foreign wand request");
                await(()->own.rejected(bad)||own.ack(bad,false),a,b);await(()->stable(a,b),a,b);
                check(reward(a)==null&&reward(b)==null&&own.f().getFloat("time")==time
                        &&player(own.f(),seat).getFloat("nextTime")==next
                        &&TowerChaosNetworkSmoke.wand(own).getInt("wandCharges")==charge,"foreign action cannot schedule Fury");
                long rev=own.f().getLong("revision");long seq=own.client.submit(Kind.ZAP_WAND,handle,aim.get());
                check(seq>=0,"real authenticated physical cast");
                await(()->own.event(actor,"ZAP_WAND",rev)!=null&&peer.event(actor,"ZAP_WAND",rev)!=null,a,b);
                await(()->reward(a)!=null&&reward(b)!=null,a,b);
                JsonValue x=reward(a),y=reward(b);
                check(x.getLong("revision")==y.getLong("revision")&&x.getFloat("time")==next&&y.getFloat("time")==next
                        &&player(x,seat).getFloat("nextTime")==next+1f&&player(y,seat).getFloat("nextTime")==next+1f
                        &&player(x,1-seat).getFloat("nextTime")==peerNext&&player(y,1-seat).getFloat("nextTime")==peerNext,
                        "native original deferred effect at same actual caster due time; only physical action spends a turn"
                                +" due="+next+" preframe="+time+" effect="+x.getFloat("time")
                                +" ownerAfter="+player(x,seat).getFloat("nextTime")+" peerBefore="+peerNext+" peerAfter="+player(x,1-seat).getFloat("nextTime"));
                await(()->stable(a,b),a,b);
                check(TowerChaosNetworkSmoke.wand(own).getInt("wandCharges")==charge-1
                        &&TowerChaosNetworkSmoke.wand(peer).getInt("wandCharges")==otherCharge,"only caster loses physical charge");
                System.out.println("PASS two real TCP seats owner="+seat+" native deferred mass invulnerability+bless same revision/time, foreign denial and one physical charge");
            }finally{
                server.close();authority.join(10000);check(!authority.isAlive(),"actual Fury authority stopped");
                if(failure.get()!=null)throw new AssertionError("native Fury authority failure",failure.get());
            }
        }
    }

    /** Both authenticated sockets verify native lock and owner-bound heap recovery. */
    public static final class LostPackNetworkSmoke {
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] c={-1};
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-lostpack-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                    c[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.LostPackSmoke.fixture(r,seat);
                    ready.countDown();server.serve(r);
                }
            }catch(Throwable t){failure.set(t);ready.countDown();server.close();}},"native-lostpack-authority");auth.start();
            try{
                check(ready.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native lost inventory fixture");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote r=seat==0?a:b,p=seat==0?b:a;
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    JsonValue own=r.f().get("inventory"),other=p.f().get("inventory");
                    check(own.size==2&&other.size>2&&FreemanStarterNetworkSmoke.item(r,"PotionOfHealing")==null,
                          "locked physical items unavailable in own projection/peer unaffected");
                    int peerCount=other.size;
                    JsonValue mine=FreemanStarterNetworkSmoke.heap(r,c[0]),theirs=FreemanStarterNetworkSmoke.heap(p,c[0]);
                    check(mine!=null&&theirs!=null&&mine.getInt("pickupSlotMask")==1<<seat
                          &&theirs.getInt("pickupSlotMask")==1<<seat,"both sockets disclose same valid owner pickup mask");
                    int marker=mine.getInt("itemHandle");
                    AnkhNetworkSmoke.act(a,b,1-seat,Kind.PICKUP_ITEM,marker,0,false);
                    check(FreemanStarterNetworkSmoke.heap(r,c[0]).getInt("itemHandle")==marker
                            &&r.f().get("inventory").size==2,"failed peer action preserves marker and owner lock");
                    int away=c[0]+r.f().getInt("width");
                    AnkhNetworkSmoke.act(a,b,1-seat,Kind.CELL,away,0,true);
                    AnkhNetworkSmoke.act(a,b,seat,Kind.CELL,c[0],0,true);
                    check(player(r.f(),seat).getInt("cell")==c[0],"owner walks onto actual physical marker");
                    AnkhNetworkSmoke.act(a,b,seat,Kind.PICKUP_ITEM,FreemanStarterNetworkSmoke.heap(r,c[0]).getInt("itemHandle"),0,true);
                    JsonValue heal=FreemanStarterNetworkSmoke.item(r,"PotionOfHealing");
                    check(heal!=null&&heal.getInt("quantity")==3&&r.f().get("inventory").size>2
                          &&p.f().get("inventory").size==peerCount&&FreemanStarterNetworkSmoke.heap(r,c[0])==null,
                          "actual authenticated marker pickup restores original locked stack only once");
                    r.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote resumed=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(resumed,p)&&resumed.client.ready(),resumed,p);
                        check(FreemanStarterNetworkSmoke.item(resumed,"PotionOfHealing").getInt("quantity")==3
                              &&FreemanStarterNetworkSmoke.heap(resumed,c[0])==null,"reconnect preserves recovered physical inventory");
                    }
                }
            }finally{server.close();auth.join(10000);}
            if(failure.get()!=null)throw new AssertionError(failure.get());
            System.out.println("PASS actual dual TCP cooperative LostInventory/physical LostBackpack owner seat="+seat);
        }
    }

    /** Actual retained native item capabilities from both authenticated seats. */
    public static final class KeptItemsNetworkSmoke {
        private static JsonValue item(Remote r,String name){
            JsonValue row=FreemanStarterNetworkSmoke.item(r,name);
            check(row!=null,"expected retained item "+name);return row;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] c={-1};
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-kept-items-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.KeptItemsSmoke.classFor(0,seat,mode),
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.KeptItemsSmoke.classFor(1,seat,mode))){
                    c[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.KeptItemsSmoke.fixture(run,seat,mode);
                    ready.countDown();server.serve(run);
                }
            }catch(Throwable t){failure.set(t);ready.countDown();server.close();}},"native-kept-items-authority");auth.start();
            try{
                check(ready.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual retained native fixture");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote r=seat==0?a:b,p=seat==0?b:a;
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    check(r.f().get("inventory").size==2,"exactly two retained physical objects");
                    int peerCount=p.f().get("inventory").size;
                    if("consumable".equals(mode)){
                        JsonValue heal=item(r,"PotionOfHealing"),food=null;
                        for(JsonValue row:r.f().get("inventory"))if(row!=heal)food=row;
                        check(food!=null,"own retained ration");
                        AnkhNetworkSmoke.act(a,b,1-seat,Kind.DRINK_POTION,heal.getInt("handle"),0,false);
                        AnkhNetworkSmoke.act(a,b,seat,Kind.EAT_RATION,food.getInt("handle"),0,true);
                        AnkhNetworkSmoke.act(a,b,seat,Kind.DRINK_POTION,item(r,"PotionOfHealing").getInt("handle"),0,true);
                        check(item(r,"PotionOfHealing").getInt("quantity")==2,"actual retained potion stack consumed once");
                    }else if("scroll".equals(mode)){
                        JsonValue scroll=item(r,"ScrollOfUpgrade"),gear=null;
                        for(JsonValue row:r.f().get("inventory"))if(row!=scroll)gear=row;
                        check(gear!=null,"retained weapon");int level=gear.getInt("displayedLevel");
                        AnkhNetworkSmoke.act(a,b,seat,Kind.READ_TARGET_SCROLL,scroll.getInt("handle"),gear.getInt("handle"),true);
                        check(item(r,"ScrollOfUpgrade").getInt("quantity")==1,"actual retained native upgrade scroll consumed");
                        for(JsonValue row:r.f().get("inventory"))if(row!=item(r,"ScrollOfUpgrade"))
                            check(row.getInt("displayedLevel")==level+1,"native retained weapon level");
                    }else if("gear".equals(mode)){
                        JsonValue sword=item(r,"Shortsword");AnkhNetworkSmoke.act(a,b,seat,Kind.EQUIP_ITEM,sword.getInt("handle"),1,true);
                        check(item(r,"Shortsword").getBoolean("equipped"),"native retained same-owner equipment replacement");
                        AnkhNetworkSmoke.act(a,b,seat,Kind.UNEQUIP_ITEM,item(r,"Shortsword").getInt("handle"),0,true);
                        check(!item(r,"Shortsword").getBoolean("equipped"),"native retained equipment unequip");
                    }else if("armor".equals(mode)){
                        JsonValue armor=item(r,"LeatherArmor");
                        AnkhNetworkSmoke.act(a,b,seat,Kind.EQUIP_ITEM,armor.getInt("handle"),3,true);
                        check(item(r,"LeatherArmor").getBoolean("equipped"),"actual retained native armor equipped");
                        AnkhNetworkSmoke.act(a,b,seat,Kind.UNEQUIP_ITEM,item(r,"LeatherArmor").getInt("handle"),0,true);
                        check(!item(r,"LeatherArmor").getBoolean("equipped"),"actual retained native armor unequipped");
                    }else if("ring".equals(mode)){
                        JsonValue ring=item(r,"RingOfHaste");
                        AnkhNetworkSmoke.act(a,b,seat,Kind.EQUIP_ITEM,ring.getInt("handle"),4,true);
                        check(item(r,"RingOfHaste").getBoolean("equipped"),"actual retained native ring equipped");
                        AnkhNetworkSmoke.act(a,b,seat,Kind.UNEQUIP_ITEM,item(r,"RingOfHaste").getInt("handle"),0,true);
                        check(!item(r,"RingOfHaste").getBoolean("equipped"),"actual retained native ring unequipped");
                    }else if("bow".equals(mode)){
                        JsonValue bow=item(r,"SpiritBow");
                        AnkhNetworkSmoke.act(a,b,seat,Kind.SHOOT_BOW,bow.getInt("handle"),c[0]+1,true);
                    }else if("wand".equals(mode)||"staff".equals(mode)){
                        String name="staff".equals(mode)?"MagesStaff":"WandOfMagicMissile";
                        JsonValue wand=item(r,name);int before=wand.getInt("wandCharges");
                        check(FreemanStarterNetworkSmoke.item(r,"WandOfFrost")==null,"locked wand never receives active capability");
                        AnkhNetworkSmoke.act(a,b,seat,Kind.ZAP_WAND,wand.getInt("handle"),c[0]+1,true);
                        check(item(r,name).getInt("wandCharges")==before-1,"actual native retained wand charge consumed");
                    }
                    check(p.f().get("inventory").size==peerCount,"peer private inventory stays intact");
                    AnkhNetworkSmoke.act(a,b,seat,Kind.CELL,c[0],0,true);
                    JsonValue marker=FreemanStarterNetworkSmoke.heap(r,c[0]);
                    check(marker!=null&&marker.getInt("pickupSlotMask")==(1<<seat),"same original owner marker after kept item use");
                    AnkhNetworkSmoke.act(a,b,seat,Kind.PICKUP_ITEM,marker.getInt("itemHandle"),0,true);
                    check(r.f().get("inventory").size>2&&p.f().get("inventory").size==peerCount,"native physical recovery restores the still-locked objects");
                    if("wand".equals(mode)||"staff".equals(mode)){
                        JsonValue restored=item(r,"WandOfFrost");
                        int before=restored.getInt("wandCharges");
                        check(restored.getBoolean("zapAllowed"),"formerly locked native wand reactivated");
                        AnkhNetworkSmoke.act(a,b,seat,Kind.ZAP_WAND,restored.getInt("handle"),c[0]+1,true);
                        check(item(r,"WandOfFrost").getInt("wandCharges")==before-1,"formerly locked native wand casts after actual marker");
                    }
                }
            }finally{server.close();auth.join(10000);}
            if(failure.get()!=null)throw new AssertionError(failure.get());
            System.out.println("PASS actual dual TCP native retained "+mode+" owner seat="+seat);
        }
    }
    public static final class TowerFuryExtraNetworkSmoke {
        private static JsonValue effectFrame(Remote r,int seat,String effect,int from,long after){
            for(JsonValue frame:r.packets)if("frame".equals(frame.getString("type"))&&frame.getLong("revision")>after){
                JsonValue p=player(frame,seat);
                if(effect.equals("SelfOoze")?CoopSlimeNetworkSmoke.buff(p,"Ooze"):p.getInt("cell")!=from)return frame;
            }
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String effect=args[1];
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.atomic.AtomicInteger aim=new java.util.concurrent.atomic.AtomicInteger(-1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fury-extra-wire-"),"0.3.2fix1",1006);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFurySmoke.prepare(seat);
                    aim.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFurySmoke.aim);
                    long seed=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFuryExtraSmoke.wireSeed(effect,false);
                    com.watabou.utils.Random.restoreCoopBase(seed);
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);
                    ctor.setAccessible(true);
                    try(CoopGeneratedRun run=ctor.newInstance(Dungeon.level,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFurySmoke.party)){server.serve(run);}
                }catch(Throwable t){failure.set(t);server.close();}
            },"native-fury-extra-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                check(a.f().getInt("dueSlot")==seat,"actual native scheduled caster");
                Remote own=seat==0?a:b,peer=seat==0?b:a;
                JsonValue w=TowerChaosNetworkSmoke.wand(own),other=TowerChaosNetworkSmoke.wand(peer);
                int from=player(own.f(),seat).getInt("cell"),peerFrom=player(peer.f(),1-seat).getInt("cell");
                int charge=w.getInt("wandCharges"),otherCharge=other.getInt("wandCharges"),actor=player(own.f(),seat).getInt("id");
                float due=player(own.f(),seat).getFloat("nextTime");
                long rev=own.f().getLong("revision");
                long seq=own.client.submit(Kind.ZAP_WAND,w.getInt("handle"),aim.get());
                check(seq>=0,"actual authenticated original wand command");
                await(()->own.event(actor,"ZAP_WAND",rev)!=null&&peer.event(actor,"ZAP_WAND",rev)!=null,a,b);
                await(()->effectFrame(a,seat,effect,from,rev)!=null&&effectFrame(b,seat,effect,from,rev)!=null,a,b);
                JsonValue x=effectFrame(a,seat,effect,from,rev),y=effectFrame(b,seat,effect,from,rev);
                check(x.getLong("revision")==y.getLong("revision")&&x.getFloat("time")==due&&y.getFloat("time")==due
                        &&player(x,seat).getInt("cell")==player(y,seat).getInt("cell")
                        &&player(x,1-seat).getInt("cell")==peerFrom&&player(y,1-seat).getInt("cell")==peerFrom
                        &&!CoopSlimeNetworkSmoke.buff(player(x,1-seat),"Ooze")&&!CoopSlimeNetworkSmoke.buff(player(y,1-seat),"Ooze"),
                        "real same event revision, shared actual due time, both perspectives and unaffected peer");
                await(()->stable(a,b),a,b);
                check(TowerChaosNetworkSmoke.wand(own).getInt("wandCharges")==charge-1
                        &&TowerChaosNetworkSmoke.wand(peer).getInt("wandCharges")==otherCharge,"native deferred effect does not consume another charge or peer charge");
                System.out.println("PASS real dual TCP native "+effect+" caster seat="+seat+" same world event and actual perspective");
            }finally{
                server.close();authority.join(10000);check(!authority.isAlive(),"native extra authority stopped");
                if(failure.get()!=null)throw new AssertionError("native extra authority failure",failure.get());
            }
        }
    }


    /** Real independent authenticated socket custody of native physical Tower
     * potions; public capabilities never reveal hidden healing identity. */
    public static final class TowerPotionCustodyNetworkSmoke {
        private static JsonValue potion(Remote r,int image){
            for(JsonValue row:r.f().get("inventory"))if(row.getInt("image")==image&&row.getString("category","").equals("Potion"))return row;
            // Category names are implementation metadata; image+stack are
            // sufficient to identify the actual unknown public potion row.
            for(JsonValue row:r.f().get("inventory"))if(row.getInt("image")==image&&row.getInt("quantity")>1)return row;
            throw new AssertionError("missing actual private native potion stack");
        }
        private static void perform(Remote a,Remote b,int seat,Kind kind,int handle,int qty,boolean accept)throws Exception{
            FreemanStarterNetworkSmoke.due(a,b,seat);Remote owner=seat==0?a:b,peer=seat==0?b:a;
            int actor=player(owner.f(),seat).getInt("id");long revision=owner.f().getLong("revision");
            float before=player(owner.f(),seat).getFloat("nextTime");
            long seq=owner.client.submit(kind,handle,qty);check(seq>=0,"actual authenticated custody input");
            if(accept)await(()->owner.event(actor,kind.name(),revision)!=null&&peer.event(actor,kind.name(),revision)!=null
                    ||owner.rejected(seq)||owner.ack(seq,false),a,b);
            else await(()->owner.rejected(seq)||owner.ack(seq,false),a,b);
            check(!accept||owner.event(actor,kind.name(),revision)!=null&&peer.event(actor,kind.name(),revision)!=null,
                    "actual native custody commit seen by both clients");
            await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
            if(!accept)check(player(owner.f(),seat).getFloat("nextTime")==before,"rejected authenticated action costs no owner time");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.atomic.AtomicInteger cell=new java.util.concurrent.atomic.AtomicInteger(-1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-tower-potion-wire-"),"0.3.2fix1",1006);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerPotionCustodySmoke.networkFixture(seat);
                    cell.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerPotionCustodySmoke.groundCell);
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);
                    ctor.setAccessible(true);
                    try(CoopGeneratedRun run=ctor.newInstance(Dungeon.level,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerPotionCustodySmoke.party)){server.serve(run);}
                }catch(Throwable t){failure.set(t);server.close();}
            },"native-tower-potion-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote own=seat==0?a:b,other=seat==0?b:a;
                FreemanStarterNetworkSmoke.due(a,b,seat);
                JsonValue heap=FreemanStarterNetworkSmoke.heap(own,cell.get());check(heap!=null,"actual shared ground heap");
                int image=heap.getInt("image"),handle=heap.getInt("itemHandle"),mask=heap.getInt("pickupSlotMask");
                JsonValue privateOwn=potion(own,image),privateOther=potion(other,image);
                check(heap.getInt("itemQuantity")==5&&mask==3&&privateOwn.getInt("quantity")==11
                        &&privateOther.getInt("quantity")==7&&privateOwn.getInt("handle")!=privateOther.getInt("handle"),
                        "actual independent private stock and same ordinary eligibility");
                check(privateOwn.get("knownType")==null||privateOwn.get("knownType").isNull(),
                        "no identity of controlled unknown healing potion exposed");
                perform(a,b,seat,Kind.PICKUP_ITEM,handle,0,true);
                JsonValue remainder=FreemanStarterNetworkSmoke.heap(own,cell.get());
                check(remainder!=null&&remainder.getInt("itemQuantity")==3&&remainder.getInt("itemHandle")!=handle
                        &&remainder.getInt("pickupSlotMask")==mask&&potion(own,image).getInt("quantity")==13
                        &&potion(other,image).getInt("quantity")==7,
                        "wire sees exact two-unit transfer, fresh remainder handle, unchanged unidentified capability");
                int next=remainder.getInt("itemHandle");
                perform(a,b,seat,Kind.PICKUP_ITEM,handle,0,false);
                perform(a,b,seat,Kind.PICKUP_ITEM,next,0,false);
                perform(a,b,1-seat,Kind.DROP_ITEM,potion(own,image).getInt("handle"),1,false);
                check(potion(own,image).getInt("quantity")==13&&FreemanStarterNetworkSmoke.heap(own,cell.get()).getInt("itemQuantity")==3,
                        "replay/full cap/wrong owner leaves exact stock");
                perform(a,b,seat,Kind.DROP_ITEM,potion(own,image).getInt("handle"),1,true);
                check(potion(own,image).getInt("quantity")==12&&potion(other,image).getInt("quantity")==7
                        &&FreemanStarterNetworkSmoke.heap(own,cell.get()).getInt("itemQuantity")==4,
                        "actual native physical drop in own floor cell, no lost/duplicated quantity");
                System.out.println("PASS dual authenticated TCP native partial pickup, unknown-safe mask, stale/full cap and private wrong-owner drop seat="+seat);
            }finally{server.close();authority.join(10000);check(!authority.isAlive(),"actual Tower potion authority stopped");
                if(failure.get()!=null)throw new AssertionError("native Tower potion authority failure",failure.get());}
        }
    }

    /** Actual owner-authenticated private offer, reservations, rejection and reconnect. */
    /** Both real sockets must observe the same native GoldElemental debit. */
    public static final class GoldElementalNetworkSmoke {
        static JsonValue debit(Remote r,int id){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.getInt("gold")==200
                    &&f.get("event").getInt("actorId")==id&&"WORLD".equals(f.get("event").getString("type")))return f;
            return null;
        }
        static JsonValue revision(Remote r,long rev){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")==rev)return f;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] subject={-1};
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-gold-elemental-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=com.shatteredpixel.shatteredpixeldungeon.actors.CoopYogBossSmoke.restore(Paths.get(args[1]))){
                    subject[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.GoldElementalSmoke.networkFixture(run,seat);
                    ready.countDown();server.serve(run);
                }
            }catch(Throwable t){failure.set(t);ready.countDown();server.close();}},"native-gold-elemental-authority");auth.start();
            try{
                check(ready.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native merchant room: "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b),a,b);
                    check(a.f().getInt("gold")==500&&b.f().getInt("gold")==500,"one initial physical wallet");
                    for(int n=0;debit(a,subject[0])==null;n++){
                        check(n<80,"actual TCP waits must lead to native successful GoldElemental action");
                        await(()->stable(a,b)||debit(a,subject[0])!=null,a,b);
                        if(debit(a,subject[0])!=null)break;
                        int slot=a.f().getInt("dueSlot");Remote r=slot==0?a:b;
                        int id=player(r.f(),slot).getInt("id");long rev=r.f().getLong("revision");
                        long seq=r.client.submit(Kind.WAIT,-1,0);check(seq>=0,"actual owner waits");
                        await(()->r.event(id,"WAIT",rev)!=null||r.rejected(seq)||r.ack(seq,false)||debit(a,subject[0])!=null,a,b);
                    }
                    JsonValue first=debit(a,subject[0]);long rev=first.getLong("revision");
                    await(()->revision(b,rev)!=null,a,b);
                    check(revision(b,rev).getInt("gold")==200&&debit(b,subject[0])!=null
                            &&player(first,0).getInt("hp")>0&&player(first,1).getInt("hp")>0,
                            "actual same-revision original 300 debit, both independent seats alive");
                }
            }finally{server.close();auth.join(15000);}
            if(failure.get()!=null)throw new AssertionError("native authority",failure.get());
            check(!auth.isAlive(),"actual authority exited");System.out.println("PASS actual GoldElemental TCP seat="+seat);
        }
    }

    /** Real clients see the native golem electricity field at the exact authority revision. */
    public static final class GoldGolemNetworkSmoke {
        static boolean hazard(JsonValue f,int at){
            if(f==null)return false;JsonValue pairs=f.get("hazards");
            for(int i=0;i<pairs.size;i+=2)if(pairs.getInt(i)==at&&(pairs.getInt(i+1)&1048576)!=0)return true;
            return false;
        }
        static JsonValue pulse(Remote r,int[] subject){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&hazard(f,subject[1])
                    &&f.get("event").getInt("actorId")==subject[0]&&"WORLD".equals(f.get("event").getString("type")))return f;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[][] subject={null};
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-gold-golem-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=com.shatteredpixel.shatteredpixeldungeon.actors.CoopYogBossSmoke.restore(Paths.get(args[1]))){
                    subject[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.GoldGolemSmoke.networkFixture(run,seat);
                    ready.countDown();server.serve(run);
                }
            }catch(Throwable t){failure.set(t);ready.countDown();server.close();}},"native-gold-golem-authority");auth.start();
            try{
                check(ready.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native golem room: "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)||pulse(a,subject[0])!=null,a,b);
                    for(int n=0;pulse(a,subject[0])==null;n++){
                        check(n<40,"actual TCP wait must permit native pulse");
                        await(()->stable(a,b)||pulse(a,subject[0])!=null,a,b);
                        if(pulse(a,subject[0])!=null)break;
                        int slot=a.f().getInt("dueSlot");Remote r=slot==0?a:b;
                        int id=player(r.f(),slot).getInt("id");long rev=r.f().getLong("revision");
                        long seq=r.client.submit(Kind.WAIT,-1,0);check(seq>=0,"actual native wait");
                        await(()->r.event(id,"WAIT",rev)!=null||r.rejected(seq)||r.ack(seq,false)||pulse(a,subject[0])!=null,a,b);
                    }
                    JsonValue first=pulse(a,subject[0]);long rev=first.getLong("revision");
                    await(()->GoldElementalNetworkSmoke.revision(b,rev)!=null,a,b);
                    JsonValue second=GoldElementalNetworkSmoke.revision(b,rev);
                    int cell=subject[0][1];
                    check(hazard(first,cell)&&hazard(second,cell)&&pulse(b,subject[0])!=null
                            &&hazard(first,player(first,0).getInt("cell"))&&hazard(second,player(second,1).getInt("cell")),
                            "same actual golem pulse frame, both independent avatars on native electrical terrain");
                }
            }finally{server.close();auth.join(15000);}
            if(failure.get()!=null)throw new AssertionError("native authority",failure.get());
            check(!auth.isAlive(),"actual authority exited");System.out.println("PASS actual GoldGolem TCP seat="+seat);
        }
    }

    /** Native Thymor telegraph is two actual timed warnings, then area curse. */
    public static final class GoldThymorNetworkSmoke {
        static boolean warning(JsonValue f,int at){
            JsonValue pairs=f.get("hazards");
            for(int i=0;i<pairs.size;i+=2)if(pairs.getInt(i)==at&&(pairs.getInt(i+1)&(1<<14))!=0)return true;
            return false;
        }
        static boolean hex(JsonValue f,int seat){
            for(JsonValue b:player(f,seat).get("buffs"))if("Hex".equals(b.asString()))return true;
            return false;
        }
        static TreeMap<Long,JsonValue> warnings(Remote r,int subject){
            TreeMap<Long,JsonValue> result=new TreeMap<>();
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))
                    &&"WORLD".equals(f.get("event").getString("type"))&&f.get("event").getInt("actorId")==subject
                    &&warning(f,player(f,r.client.slot()).getInt("cell"))&&!hex(f,r.client.slot()))
                result.put(f.getLong("revision"),f);
            return result;
        }
        static JsonValue cursed(Remote r){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&hex(f,r.client.slot())
                    &&!warning(f,player(f,r.client.slot()).getInt("cell")))return f;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[][] subject={null};
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-gold-thymor-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=com.shatteredpixel.shatteredpixeldungeon.actors.CoopYogBossSmoke.restore(Paths.get(args[1]))){
                    subject[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.GoldThymorSmoke.networkFixture(run,seat);
                    ready.countDown();server.serve(run);
                }
            }catch(Throwable t){failure.set(t);ready.countDown();server.close();}},"native-gold-thymor-authority");auth.start();
            try{
                check(ready.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native Thymor room: "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)||cursed(a)!=null,a,b);
                    for(int n=0;cursed(a)==null;n++){
                        check(n<60,"actual TCP waits reach native two warnings then affect phase");
                        await(()->stable(a,b)||cursed(a)!=null,a,b);
                        if(cursed(a)!=null)break;
                        int slot=a.f().getInt("dueSlot");Remote r=slot==0?a:b;
                        int id=player(r.f(),slot).getInt("id");long rev=r.f().getLong("revision");
                        long seq=r.client.submit(Kind.WAIT,-1,0);check(seq>=0,"actual personal wait");
                        await(()->r.event(id,"WAIT",rev)!=null||r.rejected(seq)||r.ack(seq,false)||cursed(a)!=null,a,b);
                    }
                    JsonValue first=cursed(a);long rev=first.getLong("revision");
                    await(()->GoldElementalNetworkSmoke.revision(b,rev)!=null,a,b);
                    TreeMap<Long,JsonValue> wa=warnings(a,subject[0][0]),wb=warnings(b,subject[0][0]);
                    check(wa.size()==2&&wb.size()==2&&wa.keySet().equals(wb.keySet())
                            &&Math.abs(wa.lastEntry().getValue().getFloat("time")-wa.firstEntry().getValue().getFloat("time")-1f)<.001f,
                            "two same-revision native warning turns separated by original one unit");
                    JsonValue second=GoldElementalNetworkSmoke.revision(b,rev);
                    check(hex(first,0)&&hex(second,1)&&!warning(first,player(first,0).getInt("cell"))
                            &&!warning(second,player(second,1).getInt("cell")),
                            "same actual native cast revision clears warning and delivers personal curse to both clients");
                }
            }finally{server.close();auth.join(15000);}
            if(failure.get()!=null)throw new AssertionError("native authority",failure.get());
            check(!auth.isAlive(),"actual authority exited");System.out.println("PASS actual GoldThymor TCP seat="+seat);
        }
    }

    /** Real wire seats observe the native final-stage falling gold warning,
     * then actually wait into its scheduled damage/paralysis receipt. */
    public static final class GreatShoperConsentNetworkSmoke {
        static boolean vote(Remote r,int slot){return r.f()!=null&&r.f().getBoolean(slot==0?"firstReturnBossVote":"secondReturnBossVote");}
        static boolean has(Remote r,String type){
            if(r.f()!=null)for(JsonValue actor:r.f().get("entities"))if(type.equals(actor.getString("type")))return true;
            return false;
        }
        static boolean curse(Remote r,int seat){
            if(r.f()!=null)for(JsonValue b:player(r.f(),seat).get("buffs"))if("GoldCurse".equals(b.asString()))return true;
            return false;
        }
        static void first(Remote one,Remote other,int id,int seat)throws Exception{
            long seq=one.client.submit(Kind.START_RETURN_BOSS,id,0);check(seq>=0,"actual first authenticated consent sent");
            await(()->one.ack(seq,true)&&vote(one,seat)&&vote(other,seat),one,other);
            check(!vote(one,1-seat)&&!vote(other,1-seat)&&has(one,"ShopBoss")&&has(other,"ShopBoss")
                    &&!has(one,"GreatShoper")&&!has(other,"GreatShoper")&&!curse(one,seat)&&!curse(other,1-seat),
                    "single actual socket receipt never summons native body or applies curses");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] npc={-1};
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-greatshoper-consent-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=com.shatteredpixel.shatteredpixeldungeon.actors.CoopYogBossSmoke.restore(Paths.get(args[1]))){
                    npc[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.GreatShoperConsentSmoke.prepare(run,seat);
                    ready.countDown();server.serve(run);
                }
            }catch(Throwable t){failure.set(t);ready.countDown();server.close();}},"native-greatshoper-consent-authority");auth.start();
            try{
                check(ready.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native optional merchant room: "+failure.get());
                try(Remote one=new Remote(server.port(),seat,seat==0?t0:t1);Remote other=new Remote(server.port(),1-seat,seat==0?t1:t0)){
                    await(()->stable(one,other)&&one.f().getInt("returnBossId")==npc[0]&&other.f().getInt("returnBossId")==npc[0],one,other);
                    int c0=player(one.f(),0).getInt("cell"),c1=player(one.f(),1).getInt("cell");
                    long wrong=one.client.submit(Kind.START_RETURN_BOSS,Integer.MAX_VALUE,0);
                    check(wrong>=0,"counterfeit NPC capability actually sent");
                    await(()->one.ack(wrong,false),one,other);
                    first(one,other,npc[0],seat);
                    long cancel=one.client.submit(Kind.CANCEL,-1,0);
                    check(cancel>=0,"actual withdrawal sent");await(()->one.ack(cancel,true)&&!vote(one,seat)&&!vote(other,seat),one,other);
                    first(one,other,npc[0],seat);
                    long epoch=one.f().getLong("inputEpoch");other.close();
                    await(()->one.f()!=null&&one.f().getBoolean("paused")&&!vote(one,seat),one);
                    try(Remote resumed=new Remote(server.port(),1-seat,seat==0?t1:t0)){
                        await(()->stable(one,resumed)&&one.f().getInt("returnBossId")==npc[0]&&resumed.f().getInt("returnBossId")==npc[0],one,resumed);
                        check(one.f().getLong("inputEpoch")>epoch&&!vote(one,seat)&&!vote(resumed,seat),"actual reconnect revokes prior vote and epoch");
                        first(one,resumed,npc[0],seat);
                        long agree=resumed.client.submit(Kind.START_RETURN_BOSS,npc[0],0);
                        check(agree>=0,"actual authenticated second consent sent");
                        await(()->resumed.ack(agree,true)&&has(one,"GreatShoper")&&has(resumed,"GreatShoper")&&!has(one,"ShopBoss")&&!has(resumed,"ShopBoss")
                                &&curse(one,seat)&&curse(resumed,1-seat),one,resumed);
                        check(one.f().getInt("returnBossId")==-1&&resumed.f().getInt("returnBossId")==-1
                                &&!vote(one,seat)&&!vote(resumed,1-seat)&&player(one.f(),0).getInt("cell")==c0
                                &&player(resumed.f(),1).getInt("cell")==c1&&one.f().getInt("amuletHolder")==seat&&resumed.f().getInt("amuletHolder")==seat
                                &&one.f().get("boss")!=null&&!one.f().get("boss").isNull()&&resumed.f().get("boss")!=null&&!resumed.f().get("boss").isNull(),
                                "actual both sockets see committed original boss/curse, unchanged positions and one physical owner");
                        long stale=one.client.submit(Kind.START_RETURN_BOSS,npc[0],0);check(stale>=0,"stale merchant capability actually sent");
                        await(()->one.ack(stale,false),one,resumed);
                    }
                }
            }finally{server.close();auth.join(15000);}
            if(failure.get()!=null)throw new AssertionError("native authority",failure.get());
            check(!auth.isAlive(),"native authority stopped");System.out.println("PASS actual GreatShoper dual consent TCP seat="+seat);
        }
    }

    public static final class GreatShoperNetworkSmoke {
        static boolean warned(JsonValue f,int at){
            if(f==null)return false;JsonValue pairs=f.get("hazards");
            for(int i=0;i<pairs.size;i+=2)if(pairs.getInt(i)==at&&(pairs.getInt(i+1)&1024)!=0)return true;
            return false;
        }
        static boolean paralyzed(JsonValue f,int slot){
            for(JsonValue b:player(f,slot).get("buffs"))if("Paralysis".equals(b.asString()))return true;
            return false;
        }
        static JsonValue impact(Remote r,int at){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))
                    &&paralyzed(f,r.client.slot())&&!warned(f,at))return f;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[][] subject={null};
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-greatshoper-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=com.shatteredpixel.shatteredpixeldungeon.actors.CoopYogBossSmoke.restore(Paths.get(args[1]))){
                    subject[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.GreatShoperSmoke.networkFixture(run,seat);
                    ready.countDown();server.serve(run);
                }
            }catch(Throwable t){failure.set(t);ready.countDown();server.close();}},"native-greatshoper-authority");auth.start();
            try{
                check(ready.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native final phase room: "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    int c0=subject[0][1],c1=subject[0][2];
                    await(()->stable(a,b),a,b);
                    check(warned(a.f(),c0)&&warned(b.f(),c1)&&!paralyzed(a.f(),0)&&!paralyzed(b.f(),1),
                            "both actual sockets show original live pending gold warnings before impact");
                    for(int n=0;impact(a,c0)==null;n++){
                        check(n<60,"actual TCP waits advance native falling gold");
                        await(()->stable(a,b)||impact(a,c0)!=null,a,b);
                        if(impact(a,c0)!=null)break;
                        int slot=a.f().getInt("dueSlot");Remote r=slot==0?a:b;
                        int id=player(r.f(),slot).getInt("id");long rev=r.f().getLong("revision");
                        long seq=r.client.submit(Kind.WAIT,-1,0);check(seq>=0,"actual personal wait");
                        await(()->r.event(id,"WAIT",rev)!=null||r.rejected(seq)||r.ack(seq,false)||impact(a,c0)!=null,a,b);
                    }
                    JsonValue first=impact(a,c0);long rev=first.getLong("revision");
                    await(()->GoldElementalNetworkSmoke.revision(b,rev)!=null,a,b);
                    JsonValue second=GoldElementalNetworkSmoke.revision(b,rev);
                    check(paralyzed(first,0)&&paralyzed(second,1)&&!warned(first,c0)&&!warned(second,c1),
                            "same actual falling gold impact revision applies both private hero statuses once");
                }
            }finally{server.close();auth.join(15000);}
            if(failure.get()!=null)throw new AssertionError("native authority",failure.get());
            check(!auth.isAlive(),"actual authority exited");System.out.println("PASS actual GreatShoper TCP seat="+seat);
        }
    }

    public static final class UnblessedNetworkSmoke {
        private static boolean settled(Remote a,Remote b){
            return a.f()!=null&&b.f()!=null&&a.client.ready()&&b.client.ready()
                    &&!a.f().getBoolean("paused")&&!b.f().getBoolean("paused")
                    &&a.f().getLong("revision")==b.f().getLong("revision")
                    &&a.f().getLong("inputEpoch")==b.f().getLong("inputEpoch");
        }
        private static JsonValue privateReceipt(Remote r,long seq){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))
                    &&f.get("event").getLong("inputSequence")==seq)return f;
            return null;
        }
        private static JsonValue eventRevision(Remote r,long revision){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")==revision)return f;
            return null;
        }
        private static int keeper(Remote r,int index){return r.f().get("ankhKeepHandles").getInt(index);}
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean arena=args[1].startsWith("arena-"),goo="arena-goo".equals(args[1]);
            boolean prison=args[1].startsWith("prison-"),rogue="prison-rogue".equals(args[1]);
            boolean caves=args[1].startsWith("caves-"),hunt="caves-huntress".equals(args[1]);
            boolean city="city".equals(args[1]),halls="halls".equals(args[1]);boolean twin=arena||prison||caves||city||halls||"twin".equals(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] death={-1};
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-unblessed-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=halls?com.shatteredpixel.shatteredpixeldungeon.actors.CoopYogBossSmoke.restore(Paths.get(args[2])):CoopGeneratedRun.start(city?com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.UnblessedCitySmoke.seed():caves
                        ?com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.UnblessedCavesSmoke.seed(hunt)
                        :prison?com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.UnblessedPrisonSmoke.seed(rogue)
                        :goo?100L:123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                    death[0]=halls?com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.UnblessedHallsSmoke.fixture(run,seat,twin):city?com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.UnblessedCitySmoke.fixture(run,seat,twin):caves
                            ?com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.UnblessedCavesSmoke.fixture(run,seat,hunt,twin)
                            :prison?com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.UnblessedPrisonSmoke.fixture(run,seat,rogue,twin)
                            :arena
                            ?com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.UnblessedArenaSmoke.fixture(run,seat,twin,goo)
                            :com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.UnblessedSmoke.fixture(run,seat,true,twin);
                    ready.countDown();server.serve(run);
                }
            }catch(Throwable t){failure.set(t);ready.countDown();server.close();}},"native-unblessed-authority");auth.start();
            try{
                check(ready.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native unblessed fixture");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote r=seat==0?a:b,p=seat==0?b:a;
                    await(()->settled(a,b),a,b);
                    int token=r.f().getInt("ankhOfferToken"),peerCell=player(p.f(),1-seat).getInt("cell");
                    check(token>0&&r.f().get("ankhKeepHandles").size>2
                            &&(twin?p.f().getInt("ankhOfferToken")>0&&p.f().getInt("ankhOfferToken")!=token:
                            p.f().getInt("ankhOfferToken")==0&&p.f().get("ankhKeepHandles").size==0),"only own physical offer and keeper handles");
                    if(twin)check(r.f().getInt("dueSlot")==-1&&!r.f().getBoolean("partyFailed"),"both down await private input without terminal");
                    int first=keeper(r,0),second=keeper(r,1);
                    if(!twin){
                        long foreign=p.client.submit(Kind.ANKH_CONFIRM,first,second);
                        check(foreign>=0,"foreign private action sent");await(()->p.ack(foreign,false),a,b);
                    }
                    long duplicate=r.client.submit(Kind.ANKH_CONFIRM,first,first);
                    check(duplicate>=0,"duplicate handle sent");await(()->r.ack(duplicate,false),a,b);
                    int other=p.f().get("inventory").get(0).getInt("handle");
                    long wrong=r.client.submit(Kind.ANKH_CONFIRM,other,second);
                    check(wrong>=0,"foreign keeper sent");
                    await(()->privateReceipt(r,wrong)!=null,a,b);
                    JsonValue denied=privateReceipt(r,wrong);
                    check("REJECTED_BOUNDARY".equals(denied.get("event").getString("type")),"foreign keeper rejected at native authority boundary");
                    await(()->eventRevision(p,denied.getLong("revision"))!=null,a,b);
                    JsonValue redacted=eventRevision(p,denied.getLong("revision")).get("event");
                    check(redacted.getLong("inputSequence")==-1&&redacted.getInt("actorId")==0&&redacted.get("kind").isNull(),"peer cannot inspect owner choice");
                    r.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote resumed=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->settled(resumed,p),resumed,p);
                        check(resumed.f().getInt("ankhOfferToken")==token&&!resumed.f().getBoolean("ankhConfirmed"),"private unconsumed offer survives authenticated reconnect");
                        float start=resumed.f().getFloat("time");
                        long confirm=resumed.client.submit(Kind.ANKH_CONFIRM,twin?0:keeper(resumed,0),twin?0:keeper(resumed,1));
                        check(confirm>=0,"explicit actual two-item or zero-item confirmation");
                        await(()->privateReceipt(resumed,confirm)!=null,resumed,p);
                        JsonValue receipt=privateReceipt(resumed,confirm);
                        check("HERO".equals(receipt.get("event").getString("type"))&&receipt.getFloat("time")==start,
                                "actual private confirmation has no native time cost");
                        if(!twin){
                            check(receipt.getBoolean("ankhConfirmed")&&receipt.getInt("ankhOfferToken")==token
                                    &&"DOWNED".equals(player(receipt,seat).getString("life")),"confirmed reservation does not revive early");
                            for(int n=0;n<16;n++){
                                // Automatic world-burst snapshots can have dueSlot=-1 for
                                // several frames. Wait for a real survivor opportunity,
                                // rather than exhausting action quota on the same snapshot.
                                await(()->settled(resumed,p)&&("ACTIVE".equals(player(resumed.f(),seat).getString("life"))
                                        ||resumed.f().getInt("dueSlot")==1-seat),resumed,p);
                                if("ACTIVE".equals(player(resumed.f(),seat).getString("life")))break;
                                int actor=player(p.f(),1-seat).getInt("id");long rev=p.f().getLong("revision");
                                long seq=p.client.submit(Kind.WAIT,-1,0);check(seq>=0,"actual survivor waits");
                                await(()->p.event(actor,"WAIT",rev)!=null||p.ack(seq,false)||p.rejected(seq)
                                        ||"ACTIVE".equals(player(resumed.f(),seat).getString("life")),resumed,p);
                            }
                        }
                        await(()->settled(resumed,p)&&"ACTIVE".equals(player(resumed.f(),seat).getString("life")),resumed,p);
                        JsonValue own=player(resumed.f(),seat),ally=player(p.f(),1-seat);
                        check(own.getInt("hp")>0&&own.getInt("cell")!=death[0]&&ally.getInt("cell")==peerCell
                                &&resumed.f().getInt("ankhOfferToken")==0&&resumed.f().get("inventory").size==(twin?0:2)
                                &&FreemanStarterNetworkSmoke.item(resumed,"Ankh")==null&&FreemanStarterNetworkSmoke.item(p,"Ankh")!=null,
                                "actual full owner resurrection, exact retained inventory, native peer position and Ankh unchanged");
                        if(arena)check(resumed.f().getInt("depth")==5&&p.f().getInt("depth")==5,
                                "both actual TCP seats remain on same native original sealed arena");
                        if(prison)check(resumed.f().getInt("depth")==10&&p.f().getInt("depth")==10,
                                "both actual TCP seats remain in actual original prison arena");
                        if(caves)check(resumed.f().getInt("depth")==15&&p.f().getInt("depth")==15,
                                "both actual TCP seats remain in original ordinary caves arena");
                        if(city)check(resumed.f().getInt("depth")==20&&p.f().getInt("depth")==20,
                                "both actual TCP seats remain in original ordinary Dwarf King arena");
                        if(halls)check(resumed.f().getInt("depth")==25&&p.f().getInt("depth")==25,
                                "both actual TCP seats remain in original ordinary Yog arena");
                        long stale=resumed.client.submit(Kind.ANKH_CONFIRM,0,0);check(stale>=0,"stale confirmed request transmitted");
                        await(()->resumed.ack(stale,false),resumed,p);
                    }
                }
            }finally{server.close();auth.join(10000);}
            if(failure.get()!=null)throw new AssertionError(failure.get());
            System.out.println("PASS actual dual TCP original unblessed private decision seat="+seat+" twin="+twin);
        }
    }

    /** Actual two authenticated staircase agreements with post-revival private loot custody. */
    public static final class UnblessedCustodyNetworkSmoke {
        private static void travel(Remote a,Remote b,int stair,int depth)throws Exception{
            await(()->stable(a,b),a,b);
            Remote first=a.f().getInt("dueSlot")==0?a:b,second=first==a?b:a;
            long seq=first.client.submit(Kind.TRANSITION,stair,0);check(seq>=0,"actual first native stair vote");
            await(()->first.ack(seq,true),a,b);
            check(first.f().getInt("depth")!=depth,"one vote cannot change native floor");
            long other=second.client.submit(Kind.TRANSITION,stair,0);check(other>=0,"actual second stair vote");
            await(()->second.ack(other,true)&&stable(a,b)&&a.f().getInt("depth")==depth&&b.f().getInt("depth")==depth,a,b);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[][] cells={null};
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-unblessed-custody-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                    cells[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.UnblessedCustodySmoke.wireFixture(r,seat);
                    ready.countDown();server.serve(r);
                }
            }catch(Throwable t){failure.set(t);ready.countDown();server.close();}},"native-unblessed-custody-authority");auth.start();
            try{
                check(ready.await(45,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native retained floors fixture");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote r=seat==0?a:b,p=seat==0?b:a;
                    await(()->stable(a,b),a,b);
                    int peerCount=p.f().get("inventory").size;long generation=r.f().getLong("floorGeneration");
                    check(r.f().get("inventory").size==2&&peerCount>2,"actual owner-only kept item projection");
                    travel(a,b,cells[0][0],2);
                    check(r.f().getLong("floorGeneration")==generation+1&&p.f().getLong("floorGeneration")==generation+1
                            &&r.f().get("inventory").size==2&&p.f().get("inventory").size==peerCount,"real synchronized floor switch with same private inventory lock");
                    travel(a,b,cells[0][1],1);
                    check(r.f().getLong("floorGeneration")==generation+2&&p.f().getLong("floorGeneration")==generation+2
                            &&r.f().get("inventory").size==2&&p.f().get("inventory").size==peerCount,"real return preserves native ownership and no duplicate/auto unlock");
                    r.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote resumed=new Remote(server.port(),seat,seat==0?t0:t1)){
                        await(()->stable(resumed,p),resumed,p);
                        check(resumed.f().getInt("depth")==1&&resumed.f().get("inventory").size==2&&p.f().get("inventory").size==peerCount,
                                "reconnect retains native backtracked floor and private inventory lock");
                    }
                }
            }finally{server.close();auth.join(10000);}
            if(failure.get()!=null)throw new AssertionError(failure.get());
            System.out.println("PASS dual TCP original reciprocal stair and private inventory lock owner seat="+seat);
        }
    }

    public static final class TowerFuryBurnFreezeNetworkSmoke {
        private static JsonValue ice(Remote r,int slot,long after){
            for(JsonValue f:r.packets)
                if("frame".equals(f.getString("type"))&&f.getLong("revision")>after&&CoopSlimeNetworkSmoke.buff(player(f,slot),"Frost"))return f;
            return null;
        }
        private static JsonValue potion(JsonValue f){
            for(JsonValue i:f.get("inventory"))if("PotionOfHealing".equals(i.getString("knownType","")))return i;
            return null;
        }
        private static boolean hasHandle(JsonValue f,int handle){
            for(JsonValue i:f.get("inventory"))if(i.getInt("handle")==handle)return true;
            return false;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.atomic.AtomicInteger aim=new java.util.concurrent.atomic.AtomicInteger(-1);
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fury-burn-freeze-wire-"),"0.3.2fix1",1006);
                    long seed=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFuryBurnFreezeSmoke.networkFixture(seat);
                    aim.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFurySmoke.aim);
                    com.watabou.utils.Random.restoreCoopBase(seed);
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);
                    ctor.setAccessible(true);
                    try(CoopGeneratedRun run=ctor.newInstance(Dungeon.level,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFurySmoke.party)){ready.countDown();server.serve(run);}
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            },"native-fury-burn-freeze-auth");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native authority fixture ready");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                Remote own=seat==0?a:b,peer=seat==0?b:a;
                check(own.f().getInt("dueSlot")==seat,"actual original native caster next");
                JsonValue held=potion(own.f());check(held!=null&&held.getInt("quantity")==2,"actual private two-unit frozen candidate");
                int handle=held.getInt("handle"),peerQuantity=potion(peer.f())==null?0:potion(peer.f()).getInt("quantity");
                check(!hasHandle(peer.f(),handle),"peer has no private candidate capability");
                JsonValue wand=TowerChaosNetworkSmoke.wand(own),other=TowerChaosNetworkSmoke.wand(peer);
                int charge=wand.getInt("wandCharges"),peerCharge=other.getInt("wandCharges"),actor=player(own.f(),seat).getInt("id");
                float due=player(own.f(),seat).getFloat("nextTime");long rev=own.f().getLong("revision");
                long seq=own.client.submit(Kind.ZAP_WAND,wand.getInt("handle"),aim.get());
                check(seq>=0,"actual authenticated native wand input");
                await(()->own.event(actor,"ZAP_WAND",rev)!=null&&peer.event(actor,"ZAP_WAND",rev)!=null,a,b);
                await(()->ice(a,seat,rev)!=null&&ice(b,seat,rev)!=null,a,b);
                JsonValue x=ice(own,seat,rev),y=ice(peer,seat,rev);
                check(x.getLong("revision")==y.getLong("revision")&&x.getFloat("time")==due&&y.getFloat("time")==due
                        &&!CoopSlimeNetworkSmoke.buff(player(x,1-seat),"Frost")&&!CoopSlimeNetworkSmoke.buff(player(y,1-seat),"Frost"),
                        "same actual native freeze world event/time by both clients, unaffected peer");
                check(potion(x)!=null&&potion(x).getInt("quantity")==1&&!hasHandle(y,handle)
                        &&(potion(y)==null?0:potion(y).getInt("quantity"))==peerQuantity,
                        "native real inventory bottle freeze reflected privately; no peer consumption");
                await(()->stable(a,b),a,b);
                check(TowerChaosNetworkSmoke.wand(own).getInt("wandCharges")==charge-1
                        &&TowerChaosNetworkSmoke.wand(peer).getInt("wandCharges")==peerCharge,
                        "one original physical cast, no extra charge from deferred Fury");
                System.out.println("PASS real dual TCP original BurnAndFreeze same event, private actual bottle mutation seat="+seat);
                }
            }finally{
                server.close();authority.join(10000);check(!authority.isAlive(),"actual native BurnAndFreeze authority stopped");
                if(failure.get()!=null)throw new AssertionError("native Fury BurnAndFreeze authority failure",failure.get());
            }
        }
    }

    public static final class TowerFuryPurityNetworkSmoke {
        private static JsonValue cleared(Remote r,int slot,int center,long after){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")>after
                    &&CoopSlimeNetworkSmoke.buff(player(f,slot),"Frost")
                    &&!CoopSlimeHazardsNetworkSmoke.hazard(f,center,4))return f;
            return null;
        }
        private static JsonValue bottle(JsonValue f,int image){
            for(JsonValue i:f.get("inventory"))if(i.getInt("image")==image)return i;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            int[] proof=new int[3];
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fury-purity-wire-"),"0.3.2fix1",1006);
                    long seed=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFuryPuritySmoke.networkFixture(seat);
                    proof[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFuryPuritySmoke.center;
                    proof[1]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFuryPuritySmoke.potionImage;
                    proof[2]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFurySmoke.aim;
                    com.watabou.utils.Random.restoreCoopBase(seed);
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);ctor.setAccessible(true);
                    try(CoopGeneratedRun run=ctor.newInstance(Dungeon.level,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFurySmoke.party)){ready.countDown();server.serve(run);}
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            },"native-fury-purity-auth");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual controlled native hazard fixture ready");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);Remote own=seat==0?a:b,peer=seat==0?b:a;
                    JsonValue held=bottle(own.f(),proof[1]);
                    check(held!=null&&held.getInt("quantity")==2&&(held.get("knownType")==null||held.get("knownType").isNull())
                            &&CoopSlimeHazardsNetworkSmoke.hazard(own.f(),proof[0],4),"actual unknown physical bottle and visible original toxic gas");
                    boolean peerVisible=peer.f().getString("renderFov").charAt(proof[0])=='1';
                    check(CoopSlimeHazardsNetworkSmoke.hazard(peer.f(),proof[0],4)==peerVisible,"native personal visibility boundary before clearance");
                    int privateHandle=held.getInt("handle");
                    check(!TowerFuryBurnFreezeNetworkSmoke.hasHandle(peer.f(),privateHandle),"no private physical owner capability on peer");
                    JsonValue wand=TowerChaosNetworkSmoke.wand(own);int charges=wand.getInt("wandCharges"),actor=player(own.f(),seat).getInt("id");
                    float time=player(own.f(),seat).getFloat("nextTime");long rev=own.f().getLong("revision");
                    long seq=own.client.submit(Kind.ZAP_WAND,wand.getInt("handle"),proof[2]);check(seq>=0,"real physical authenticated wand input");
                    await(()->own.event(actor,"ZAP_WAND",rev)!=null&&peer.event(actor,"ZAP_WAND",rev)!=null,a,b);
                    await(()->cleared(a,seat,proof[0],rev)!=null&&cleared(b,seat,proof[0],rev)!=null,a,b);
                    JsonValue x=cleared(own,seat,proof[0],rev),y=cleared(peer,seat,proof[0],rev);
                    check(x.getLong("revision")==y.getLong("revision")&&x.getFloat("time")==time&&y.getFloat("time")==time,
                            "actual same native environmental clearance + Frost event with exact clock");
                    JsonValue remaining=bottle(x,proof[1]);
                    check(remaining!=null&&remaining.getInt("quantity")==1&&"PotionOfPurity".equals(remaining.getString("knownType",""))
                            &&!TowerFuryBurnFreezeNetworkSmoke.hasHandle(y,privateHandle),"native physical one bottle shatters, identifies and remains private");
                    await(()->stable(a,b),a,b);
                    check(TowerChaosNetworkSmoke.wand(own).getInt("wandCharges")==charges-1,"only one original physical charge");
                    System.out.println("PASS real dual TCP native Purity clears actual disclosed gas, identifies one physical bottle, exact event/time seat="+seat);
                }
            }finally{
                server.close();authority.join(10000);check(!authority.isAlive(),"actual Purity authority stopped");
                if(failure.get()!=null)throw new AssertionError("native Fury Purity authority failure",failure.get());
            }
        }
    }

    public static final class TowerFuryGasNetworkSmoke {
        private static JsonValue seeded(Remote r,int slot,int center,long after,int bit){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")>after
                    &&CoopSlimeNetworkSmoke.buff(player(f,slot),"Frost")
                    &&CoopSlimeHazardsNetworkSmoke.hazard(f,center,bit)==(f.getString("renderFov").charAt(center)=='1'))return f;
            return null;
        }
        private static JsonValue bottle(JsonValue f,int image){
            for(JsonValue i:f.get("inventory"))if(i.getInt("image")==image)return i;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String bottleName=args[1];int bit="ToxicGas".equals(bottleName)?4:"ParalyticGas".equals(bottleName)?8:2097152;String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            int[] proof=new int[3];
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fury-gas-wire-"),"0.3.2fix1",1006);
                    long seed=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFuryGasSmoke.networkFixture(seat,bottleName);
                    proof[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFuryGasSmoke.center;
                    proof[1]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFuryGasSmoke.potionImage;
                    proof[2]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFurySmoke.aim;
                    com.watabou.utils.Random.restoreCoopBase(seed);
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);ctor.setAccessible(true);
                    try(CoopGeneratedRun run=ctor.newInstance(Dungeon.level,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFurySmoke.party)){ready.countDown();server.serve(run);}
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            },"native-fury-gas-auth");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual controlled native hazard fixture ready");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);Remote own=seat==0?a:b,peer=seat==0?b:a;
                    JsonValue held=bottle(own.f(),proof[1]);
                    check(held!=null&&held.getInt("quantity")==2&&(held.get("knownType")==null||held.get("knownType").isNull())
                            &&!CoopSlimeHazardsNetworkSmoke.hazard(own.f(),proof[0],bit),"actual unknown physical bottle and no original gas before shatter");
                    check(!CoopSlimeHazardsNetworkSmoke.hazard(peer.f(),proof[0],bit),"no preexisting gas in controlled footprint");
                    int privateHandle=held.getInt("handle");
                    check(!TowerFuryBurnFreezeNetworkSmoke.hasHandle(peer.f(),privateHandle),"no private physical owner capability on peer");
                    JsonValue wand=TowerChaosNetworkSmoke.wand(own);int charges=wand.getInt("wandCharges"),actor=player(own.f(),seat).getInt("id");
                    float time=player(own.f(),seat).getFloat("nextTime");long rev=own.f().getLong("revision");
                    long seq=own.client.submit(Kind.ZAP_WAND,wand.getInt("handle"),proof[2]);check(seq>=0,"real physical authenticated wand input");
                    await(()->own.event(actor,"ZAP_WAND",rev)!=null&&peer.event(actor,"ZAP_WAND",rev)!=null,a,b);
                    await(()->seeded(a,seat,proof[0],rev,bit)!=null&&seeded(b,seat,proof[0],rev,bit)!=null,a,b);
                    JsonValue x=seeded(own,seat,proof[0],rev,bit),y=seeded(peer,seat,proof[0],rev,bit);
                    check(x.getLong("revision")==y.getLong("revision")&&x.getFloat("time")==time&&y.getFloat("time")==time,
                            "actual same native environmental seed + Frost event with exact clock");
                    JsonValue remaining=bottle(x,proof[1]);
                    check(remaining!=null&&remaining.getInt("quantity")==1&&("PotionOf"+bottleName).equals(remaining.getString("knownType",""))
                            &&!TowerFuryBurnFreezeNetworkSmoke.hasHandle(y,privateHandle),"native physical one bottle shatters, identifies and remains private");
                    await(()->stable(a,b),a,b);
                    check(TowerChaosNetworkSmoke.wand(own).getInt("wandCharges")==charges-1,"only one original physical charge");
                    System.out.println("PASS real dual TCP native "+bottleName+" creates actual disclosed gas, identifies one physical bottle, exact event/time seat="+seat);
                }
            }finally{
                server.close();authority.join(10000);check(!authority.isAlive(),"actual gas authority stopped");
                if(failure.get()!=null)throw new AssertionError("native Fury gas authority failure",failure.get());
            }
        }
    }

    public static final class TowerFuryLiquidFireNetworkSmoke {
        private static JsonValue seeded(Remote r,int slot,int center,long after,int bit){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")>after
                    &&CoopSlimeNetworkSmoke.buff(player(f,slot),"Frost")
                    &&CoopSlimeHazardsNetworkSmoke.hazard(f,center,bit)==(f.getString("renderFov").charAt(center)=='1'))return f;
            return null;
        }
        private static JsonValue bottle(JsonValue f,int image){
            for(JsonValue i:f.get("inventory"))if(i.getInt("image")==image)return i;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String bottleName="LiquidFlame";int bit=2;String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            int[] proof=new int[3];
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fury-liquid-fire-wire-"),"0.3.2fix1",1006);
                    long seed=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFuryLiquidFireSmoke.networkFixture(seat);
                    proof[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFuryLiquidFireSmoke.center;
                    proof[1]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFuryLiquidFireSmoke.potionImage;
                    proof[2]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFurySmoke.aim;
                    com.watabou.utils.Random.restoreCoopBase(seed);
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);ctor.setAccessible(true);
                    try(CoopGeneratedRun run=ctor.newInstance(Dungeon.level,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFurySmoke.party)){ready.countDown();server.serve(run);}
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            },"native-fury-liquid-fire-auth");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual controlled native hazard fixture ready");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);Remote own=seat==0?a:b,peer=seat==0?b:a;
                    JsonValue held=bottle(own.f(),proof[1]);
                    check(held!=null&&held.getInt("quantity")==2&&(held.get("knownType")==null||held.get("knownType").isNull())
                            &&!CoopSlimeHazardsNetworkSmoke.hazard(own.f(),proof[0],bit),"actual unknown physical bottle and no original fire before shatter");
                    check(!CoopSlimeHazardsNetworkSmoke.hazard(peer.f(),proof[0],bit),"no preexisting flame in controlled footprint");
                    int privateHandle=held.getInt("handle");
                    check(!TowerFuryBurnFreezeNetworkSmoke.hasHandle(peer.f(),privateHandle),"no private physical owner capability on peer");
                    JsonValue wand=TowerChaosNetworkSmoke.wand(own);int charges=wand.getInt("wandCharges"),actor=player(own.f(),seat).getInt("id");
                    float time=player(own.f(),seat).getFloat("nextTime");long rev=own.f().getLong("revision");
                    long seq=own.client.submit(Kind.ZAP_WAND,wand.getInt("handle"),proof[2]);check(seq>=0,"real physical authenticated wand input");
                    await(()->own.event(actor,"ZAP_WAND",rev)!=null&&peer.event(actor,"ZAP_WAND",rev)!=null,a,b);
                    await(()->seeded(a,seat,proof[0],rev,bit)!=null&&seeded(b,seat,proof[0],rev,bit)!=null,a,b);
                    JsonValue x=seeded(own,seat,proof[0],rev,bit),y=seeded(peer,seat,proof[0],rev,bit);
                    check(x.getLong("revision")==y.getLong("revision")&&x.getFloat("time")==time&&y.getFloat("time")==time,
                            "actual same native environmental seed + Frost event with exact clock");
                    JsonValue remaining=bottle(x,proof[1]);
                    check(remaining!=null&&remaining.getInt("quantity")==1&&("PotionOf"+bottleName).equals(remaining.getString("knownType",""))
                            &&!TowerFuryBurnFreezeNetworkSmoke.hasHandle(y,privateHandle),"native physical one bottle shatters, identifies and remains private");
                    await(()->stable(a,b),a,b);
                    check(TowerChaosNetworkSmoke.wand(own).getInt("wandCharges")==charges-1,"only one original physical charge");
                    System.out.println("PASS real dual TCP native "+bottleName+" creates actual disclosed fire, identifies one physical bottle, exact event/time seat="+seat);
                }
            }finally{
                server.close();authority.join(10000);check(!authority.isAlive(),"actual LiquidFlame authority stopped");
                if(failure.get()!=null)throw new AssertionError("native Fury LiquidFlame authority failure",failure.get());
            }
        }
    }
    public static final class TowerFuryFrostNetworkSmoke {
        private static JsonValue seeded(Remote r,int slot,int center,long after,int bit){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")>after
                    &&CoopSlimeNetworkSmoke.buff(player(f,slot),"Frost")
                    &&CoopSlimeHazardsNetworkSmoke.hazard(f,center,bit)==(f.getString("renderFov").charAt(center)=='1'))return f;
            return null;
        }
        private static JsonValue bottle(JsonValue f,int image){
            for(JsonValue i:f.get("inventory"))if(i.getInt("image")==image)return i;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String bottleName="Frost";int bit=16;String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            int[] proof=new int[3];
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fury-frost-wire-"),"0.3.2fix1",1006);
                    long seed=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFuryFrostSmoke.networkFixture(seat);
                    proof[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFuryFrostSmoke.center;
                    proof[1]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFuryFrostSmoke.potionImage;
                    proof[2]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFurySmoke.aim;
                    com.watabou.utils.Random.restoreCoopBase(seed);
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);ctor.setAccessible(true);
                    try(CoopGeneratedRun run=ctor.newInstance(Dungeon.level,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerFurySmoke.party)){ready.countDown();server.serve(run);}
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            },"native-fury-frost-auth");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual controlled native hazard fixture ready");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);Remote own=seat==0?a:b,peer=seat==0?b:a;
                    JsonValue held=bottle(own.f(),proof[1]);
                    check(held!=null&&held.getInt("quantity")==2&&(held.get("knownType")==null||held.get("knownType").isNull())
                            &&!CoopSlimeHazardsNetworkSmoke.hazard(own.f(),proof[0],bit),"actual unknown physical bottle and no original cold before shatter");
                    check(!CoopSlimeHazardsNetworkSmoke.hazard(peer.f(),proof[0],bit),"no preexisting cold in controlled footprint");
                    int privateHandle=held.getInt("handle");
                    check(!TowerFuryBurnFreezeNetworkSmoke.hasHandle(peer.f(),privateHandle),"no private physical owner capability on peer");
                    JsonValue wand=TowerChaosNetworkSmoke.wand(own);int charges=wand.getInt("wandCharges"),actor=player(own.f(),seat).getInt("id");
                    float time=player(own.f(),seat).getFloat("nextTime");long rev=own.f().getLong("revision");
                    long seq=own.client.submit(Kind.ZAP_WAND,wand.getInt("handle"),proof[2]);check(seq>=0,"real physical authenticated wand input");
                    await(()->own.event(actor,"ZAP_WAND",rev)!=null&&peer.event(actor,"ZAP_WAND",rev)!=null,a,b);
                    await(()->seeded(a,seat,proof[0],rev,bit)!=null&&seeded(b,seat,proof[0],rev,bit)!=null,a,b);
                    JsonValue x=seeded(own,seat,proof[0],rev,bit),y=seeded(peer,seat,proof[0],rev,bit);
                    check(x.getLong("revision")==y.getLong("revision")&&x.getFloat("time")==time&&y.getFloat("time")==time,
                            "actual same native environmental seed + Frost event with exact clock");
                    JsonValue remaining=bottle(x,proof[1]);
                    check(remaining!=null&&remaining.getInt("quantity")==1&&("PotionOf"+bottleName).equals(remaining.getString("knownType",""))
                            &&!TowerFuryBurnFreezeNetworkSmoke.hasHandle(y,privateHandle),"native physical one bottle shatters, identifies and remains private");
                    await(()->stable(a,b),a,b);
                    check(TowerChaosNetworkSmoke.wand(own).getInt("wandCharges")==charges-1,"only one original physical charge");
                    System.out.println("PASS real dual TCP native "+bottleName+" creates actual disclosed cold, identifies one physical bottle, exact event/time seat="+seat);
                }
            }finally{
                server.close();authority.join(10000);check(!authority.isAlive(),"actual Frost authority stopped");
                if(failure.get()!=null)throw new AssertionError("native Fury Frost authority failure",failure.get());
            }
        }
    }

    /** Genuine two-client authenticated world frames for native Tower chain theft.
     * Neither client's private equipment handle or quickslot is disclosed. */
    public static final class TowerChainShadowThiefNetworkSmoke {
        private static JsonValue slotItem(Remote r,int image){
            for(JsonValue row:r.f().get("inventory"))if(row.getInt("image")==image&&row.getInt("quickSlot")==0)return row;
            return null;
        }
        private static boolean hasHandle(Remote r,int handle){
            for(JsonValue row:r.f().get("inventory"))if(row.getInt("handle")==handle)return true;
            return false;
        }
        private static JsonValue world(Remote r,int actor,long revision){
            for(JsonValue packet:r.packets)if("frame".equals(packet.getString("type"))&&packet.getLong("revision")>revision){
                JsonValue event=packet.get("event");if(event.getInt("actorId")==actor&&"WORLD".equals(event.getString("type")))return packet;
            }return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean stack=Boolean.parseBoolean(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch prepared=new java.util.concurrent.CountDownLatch(1);int[] data=new int[2];
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-chain-wire-"),"0.3.2fix1",1006);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerChainShadowThiefSmoke.prepare(seat,stack);
                    data[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerChainShadowThiefSmoke.image;
                    data[1]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerChainShadowThiefSmoke.thiefId;
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);
                    ctor.setAccessible(true);prepared.countDown();
                    try(CoopGeneratedRun run=ctor.newInstance(Dungeon.level,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerChainShadowThiefSmoke.party)){server.serve(run);}
                }catch(Throwable t){failure.set(t);prepared.countDown();server.close();}
            },"native-tower-chain-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                check(prepared.await(10, java.util.concurrent.TimeUnit.SECONDS),"actual native initial world fixture");
                Remote owner=seat==0?a:b,peer=seat==0?b:a;int image=data[0],actor=data[1];
                await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                JsonValue own=slotItem(owner,image),other=slotItem(peer,image);
                check(own!=null&&other!=null&&own.getInt("quantity")== (stack?3:1)&&other.getInt("quantity")== (stack?5:1),"real independent owner slots before native monster event");
                int old=own.getInt("handle"),peerHandle=other.getInt("handle");long revision=owner.f().getLong("revision");
                check(old!=peerHandle&&!hasHandle(owner,peerHandle)&&!hasHandle(peer,old),"private capability isolation");
                // Progress only actual accepted player WAITs. The server, not
                // this test, executes the native thief's due actor boundary.
                for(int n=0;n<12&&hasHandle(owner,old);n++){
                    Remote waiting=a.f().getInt("dueSlot")==0?a:b;int id=player(waiting.f(),waiting.client.slot()).getInt("id");long prev=waiting.f().getLong("revision");
                    long seq=waiting.client.submit(Kind.WAIT,-1,0);check(seq>=0,"actual authenticated wait");
                    await(()->waiting.event(id,"WAIT",prev)!=null||waiting.ack(seq,false)||waiting.rejected(seq),a,b);
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                }
                check(!hasHandle(owner,old)&&!hasHandle(peer,old)&&slotItem(owner,image)==null
                        &&slotItem(peer,image)!=null&&slotItem(peer,image).getInt("handle")==peerHandle
                        &&slotItem(peer,image).getInt("quantity")== (stack?5:1),"both client views exact native theft, owner slot gone, peer unchanged");
                JsonValue left=world(owner,actor,revision),right=world(peer,actor,revision);
                check(left!=null&&right!=null&&left.getLong("revision")==right.getLong("revision"),"both clients receive same native world actor commit");
                if(stack){
                    // Actual stale capability cannot drop, even from the
                    // original holder. Ordinary Tower gear is still gated.
                    TowerPotionCustodyNetworkSmoke.perform(a,b,seat,Kind.DROP_ITEM,old,1,false);
                    check(!hasHandle(owner,old)&&slotItem(peer,image).getInt("quantity")==5,"replay cannot duplicate a stolen physical unit");
                }
                System.out.println("PASS two actual authenticated TCP clients native chain world commit/private owner stock seat="+seat+" stack="+stack);
            }finally{server.close();authority.join(10000);check(!authority.isAlive(),"real chain authority shut down");
                if(failure.get()!=null)throw new AssertionError("native chain authority",failure.get());}
        }
    }


    /** Actual native monster's world actor positions in both authenticated
     * clients, followed by a newly authorized timely player WAIT. */
    public static final class TowerMechanicalFistNetworkSmoke {
        private static JsonValue impact(Remote r,int actor,int seat,int landing,long revision){
            for(JsonValue p:r.packets)if("frame".equals(p.getString("type"))&&p.getLong("revision")>revision
                    &&p.get("event").getInt("actorId")==actor&&"WORLD".equals(p.get("event").getString("type"))
                    &&player(p,seat).getInt("cell")==landing)return p;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean dark=Boolean.parseBoolean(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            int[] data=new int[4];java.util.concurrent.CountDownLatch prepared=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fist-wire-"),"0.3.2fix1",1006);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerMechanicalFistSmoke.prepare(seat,dark,false);
                    data[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerMechanicalFistSmoke.original;
                    data[1]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerMechanicalFistSmoke.landing;
                    data[2]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerMechanicalFistSmoke.peerCell;
                    data[3]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerMechanicalFistSmoke.actor;
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);
                    ctor.setAccessible(true);prepared.countDown();
                    try(CoopGeneratedRun run=ctor.newInstance(Dungeon.level,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerMechanicalFistSmoke.party)){server.serve(run);}
                }catch(Throwable t){failure.set(t);prepared.countDown();server.close();}
            },"native-tower-fist-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                check(prepared.await(10,java.util.concurrent.TimeUnit.SECONDS),"actual initial floor");
                Remote owner=seat==0?a:b,peer=seat==0?b:a;
                await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                long revision=owner.f().getLong("revision"),initialEpoch=owner.f().getLong("inputEpoch");
                check(player(owner.f(),seat).getInt("cell")==data[0]&&player(peer.f(),1-seat).getInt("cell")==data[2],
                        "both clients real initial native positions");
                for(int n=0;n<20&&impact(owner,data[3],seat,data[1],revision)==null;n++){
                    Remote waiting=a.f().getInt("dueSlot")==0?a:b;int id=player(waiting.f(),waiting.client.slot()).getInt("id");long prev=waiting.f().getLong("revision");
                    long seq=waiting.client.submit(Kind.WAIT,-1,0);check(seq>=0,"actual authenticated wait");
                    await(()->waiting.event(id,"WAIT",prev)!=null||waiting.ack(seq,false)||waiting.rejected(seq),a,b);
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                }
                JsonValue left=impact(owner,data[3],seat,data[1],revision),right=impact(peer,data[3],seat,data[1],revision);
                check(left!=null&&right!=null&&left.getLong("revision")==right.getLong("revision")
                        &&player(left,1-seat).getInt("cell")==data[2]&&player(right,1-seat).getInt("cell")==data[2]
                        &&player(left,seat).getFloat("nextTime")==player(right,seat).getFloat("nextTime")
                        &&left.getLong("inputEpoch")>initialEpoch,"actual same native shove placement, peer unchanged, time and invalidation in both worlds");
                FreemanStarterNetworkSmoke.due(a,b,seat);
                long rev=owner.f().getLong("revision");int id=player(owner.f(),seat).getInt("id");
                long seq=owner.client.submit(Kind.WAIT,-1,0);
                await(()->owner.event(id,"WAIT",rev)!=null&&peer.event(id,"WAIT",rev)!=null,a,b);
                check(owner.event(id,"WAIT",rev).getLong("actionId")==peer.event(id,"WAIT",rev).getLong("actionId"),
                        "actual both-client next action commits after the native world displacement");
                System.out.println("PASS dual real authenticated TCP native fist displacement, instant epoch and continued time seat="+seat+" dark="+dark);
            }finally{server.close();authority.join(10000);check(!authority.isAlive(),"native fist authority stopped");
                if(failure.get()!=null)throw new AssertionError("native fist authority failure",failure.get());}
        }
    }


    public static final class TowerPrismaticSourceNetworkSmoke {
        private static JsonValue gear(JsonValue f){
            for(JsonValue i:f.get("inventory"))if(i.getInt("quickSlot")==0)return i;
            return null;
        }
        private static JsonValue child(JsonValue f,int guard,boolean rare){
            for(JsonValue e:f.get("entities"))if(e.getInt("slot")==-1&&e.getInt("id")!=guard
                    &&e.getInt("hp")==1&&e.getInt("maxHp")==1&&e.getBoolean("hostile")
                    &&e.getInt("summonOwnerSlot")==-1&&(rare||"TwistedMirror".equals(e.getString("type"))))return e;
            return null;
        }
        private static JsonValue split(Remote r,int guard,boolean rare,long after){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")>after
                    &&"WORLD".equals(f.get("event").getString("type"))&&f.get("event").getInt("actorId")==guard
                    &&child(f,guard,rare)!=null)return f;
            return null;
        }
        private static JsonValue hit(Remote r,int guard,int seat,long after){
            int hp=-1;
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))){
                int next=player(f,seat).getInt("hp");
                if(f.getLong("revision")>after&&hp>=0&&next<hp
                        &&"WORLD".equals(f.get("event").getString("type"))&&f.get("event").getInt("actorId")==guard)return f;
                hp=next;
            }
            return null;
        }
        private static JsonValue entity(JsonValue f,int id){
            for(JsonValue e:f.get("entities"))if(e.getInt("id")==id)return e;return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean rare=Boolean.parseBoolean(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            int[] proof=new int[2];
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-prismatic-wire-"),"0.3.2fix1",1006);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerPrismaticSourceSmoke.prepare(seat,rare);
                    proof[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerPrismaticSourceSmoke.networkActor();
                    proof[1]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerPrismaticSourceSmoke.networkOrigin();
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);ctor.setAccessible(true);
                    try(CoopGeneratedRun run=ctor.newInstance(Dungeon.level,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerPrismaticSourceSmoke.networkParty())){
                        ready.countDown();server.serve(run);
                    }
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            },"native-prismatic-auth");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native replica authority fixture ready");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    Remote own=seat==0?a:b,peer=seat==0?b:a;
                    JsonValue w=gear(own.f()),p=gear(peer.f());
                    check(w!=null&&p!=null&&w.getInt("handle")!=p.getInt("handle")
                            &&w.getInt("displayedLevel")==2+seat*4&&p.getInt("displayedLevel")==2+(1-seat)*4,
                            "distinct actual private physical native quickslot gear");
                    int wh=w.getInt("handle"),ph=p.getInt("handle");
                    check(!TowerFuryBurnFreezeNetworkSmoke.hasHandle(peer.f(),wh)&&!TowerFuryBurnFreezeNetworkSmoke.hasHandle(own.f(),ph)
                            &&own.f().getString("renderFov").charAt(proof[1])=='1'
                            &&peer.f().getString("renderFov").charAt(proof[1])=='1'
                            &&own.f().getString("personalFov").charAt(proof[1])=='1'
                            &&peer.f().getString("personalFov").charAt(proof[1])=='0',
                            "actual different personal sight and private capability; normal rendering shared");
                    check(child(own.f(),proof[0],rare)==null&&child(peer.f(),proof[0],rare)==null,"no original offspring before native observation");
                    long revision=own.f().getLong("revision");
                    for(int n=0;n<24;n++){
                        if(split(a,proof[0],rare,revision)!=null&&split(b,proof[0],rare,revision)!=null
                                &&hit(a,proof[0],seat,revision)!=null&&hit(b,proof[0],seat,revision)!=null)break;
                        await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                        Remote due=a.f().getInt("dueSlot")==0?a:b;
                        int actor=player(due.f(),due.client.slot()).getInt("id");long prior=due.f().getLong("revision");
                        long seq=due.client.submit(Kind.WAIT,-1,0);check(seq>=0,"actual authenticated wait");
                        await(()->due.ack(seq,true)&&due.event(actor,"WAIT",prior)!=null,a,b);
                    }
                    await(()->split(a,proof[0],rare,revision)!=null&&split(b,proof[0],rare,revision)!=null
                            &&hit(a,proof[0],seat,revision)!=null&&hit(b,proof[0],seat,revision)!=null,a,b);
                    JsonValue sf=split(own,proof[0],rare,revision),pf=split(peer,proof[0],rare,revision);
                    JsonValue hc=hit(own,proof[0],seat,revision),pc=hit(peer,proof[0],seat,revision);
                    check(sf.getLong("revision")==pf.getLong("revision")&&sf.getFloat("time")==pf.getFloat("time")
                            &&child(sf,proof[0],rare).getInt("id")==child(pf,proof[0],rare).getInt("id"),
                            "both real sockets same original split world frame/actor, not a player-owned summon");
                    check(hc.getLong("revision")==pc.getLong("revision")&&hc.getFloat("time")==pc.getFloat("time")
                            &&player(hc,seat).getInt("hp")==player(pc,seat).getInt("hp"),
                            "both real sockets see same actual original copied-weapon hit");
                    JsonValue actor=entity(hc,proof[0]),mirror=entity(pc,proof[0]);
                    float delay=actor.getFloat("nextTime")-hc.getFloat("time");
                    check(actor.getFloat("nextTime")==mirror.getFloat("nextTime")&&Math.abs(delay-(seat==0?.5f:.42043948f))<.001f,
                            "both views agree exact fractional native copied weapon/ring nextTime: "+delay);
                    check(gear(hc).getInt("handle")==wh&&gear(pc).getInt("handle")==ph
                            &&!TowerFuryBurnFreezeNetworkSmoke.hasHandle(hc,ph)&&!TowerFuryBurnFreezeNetworkSmoke.hasHandle(pc,wh),
                            "native copy never transfers private real equipment");
                    System.out.println("PASS real dual TCP native replica split, actual hit, exact fractional delay="+delay+" and private equipment seat="+seat+" rare="+rare);
                }
            }finally{
                server.close();authority.join(10000);check(!authority.isAlive(),"actual replica authority stopped");
                if(failure.get()!=null)throw new AssertionError("native replica authority failure",failure.get());
            }
        }
    }

    public static final class TowerReplicaExplosiveNetworkSmoke {
        private static JsonValue blast(Remote r,int guard,int seat,long after){
            int hp=-1,peerHp=-1,guardHp=-1;
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))){
                JsonValue e=TowerPrismaticSourceNetworkSmoke.entity(f,guard);
                int next=player(f,seat).getInt("hp"),other=player(f,1-seat).getInt("hp");
                int g=e==null?0:e.getInt("hp");
                if(f.getLong("revision")>after&&hp>=0&&next<hp&&other<peerHp&&g<guardHp
                        &&"WORLD".equals(f.get("event").getString("type"))&&f.get("event").getInt("actorId")==guard)return f;
                hp=next;peerHp=other;guardHp=g;
            }
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean rare=Boolean.parseBoolean(args[1]),toggle=Boolean.parseBoolean(args[2]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] guard=new int[1];
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-hostile-replica-bomb-"),"0.3.2fix1",1006);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerPrismaticSourceSmoke.explosiveFixture(seat,rare,false);
                    guard[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerPrismaticSourceSmoke.networkActor();
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);ctor.setAccessible(true);
                    try(CoopGeneratedRun run=ctor.newInstance(Dungeon.level,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerPrismaticSourceSmoke.networkParty())){
                        ready.countDown();server.serve(run);
                    }
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            },"native-replica-explosive-auth");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native hostile bomb authority ready");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    Remote own=seat==0?a:b,peer=seat==0?b:a;
                    check(!own.f().getBoolean("friendlyFire"),"initial default FF consent disabled");
                    if(toggle){
                        long first=own.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->own.ack(first,true),a,b);
                        check(!own.f().getBoolean("friendlyFire"),"one consent vote insufficient");
                        long second=peer.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                        await(()->peer.ack(second,true)&&own.f().getBoolean("friendlyFire")&&peer.f().getBoolean("friendlyFire"),a,b);
                        long revoke=own.client.submit(Kind.FRIENDLY_FIRE_OFF,-1,0);
                        await(()->own.ack(revoke,true)&&!own.f().getBoolean("friendlyFire")&&!peer.f().getBoolean("friendlyFire"),a,b);
                        await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    }
                    JsonValue w=TowerPrismaticSourceNetworkSmoke.gear(own.f()),p=TowerPrismaticSourceNetworkSmoke.gear(peer.f());
                    int wh=w.getInt("handle"),ph=p.getInt("handle");String physicalName=w.getString("displayName");
                    check(!TowerFuryBurnFreezeNetworkSmoke.hasHandle(peer.f(),wh)&&!TowerFuryBurnFreezeNetworkSmoke.hasHandle(own.f(),ph),
                            "native separate physical source handles");
                    long before=own.f().getLong("revision");
                    long ownOutput=player(own.f(),seat).get("runCombat").getLong("dealt"),
                            peerOutput=player(own.f(),1-seat).get("runCombat").getLong("dealt");
                    for(int k=0;k<64;k++){
                        if(blast(a,guard[0],seat,before)!=null
                                &&blast(b,guard[0],seat,before)!=null)break;
                        await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                        Remote due=a.f().getInt("dueSlot")==0?a:b;
                        int actor=player(due.f(),due.client.slot()).getInt("id");long rev=due.f().getLong("revision");
                        long seq=due.client.submit(Kind.WAIT,-1,0);check(seq>=0,"auth native wait");
                        await(()->due.ack(seq,true)&&due.event(actor,"WAIT",rev)!=null,a,b);
                    }
                    await(()->blast(a,guard[0],seat,before)!=null
                            &&blast(b,guard[0],seat,before)!=null,a,b);
                    JsonValue x=blast(own,guard[0],seat,before),
                            y=blast(peer,guard[0],seat,before);
                    check(x.getLong("revision")==y.getLong("revision")&&x.getFloat("time")==y.getFloat("time")
                            &&player(x,1-seat).getInt("hp")==player(y,1-seat).getInt("hp")
                            &&!x.getBoolean("friendlyFire")&&!y.getBoolean("friendlyFire")
                            &&player(x,seat).get("runCombat").getLong("dealt")==ownOutput
                            &&player(y,1-seat).get("runCombat").getLong("dealt")==peerOutput
                            &&!CoopSlimeNetworkSmoke.buff(player(x,seat),"Paralysis")
                            &&!CoopSlimeNetworkSmoke.buff(player(y,1-seat),"Paralysis"),
                            "same actual native hostile area damage both TCP views despite no FF consent; no player output or stolen talent");
                    check(TowerPrismaticSourceNetworkSmoke.gear(x).getInt("handle")==wh
                            &&TowerPrismaticSourceNetworkSmoke.gear(y).getInt("handle")==ph
                            &&physicalName.equals(TowerPrismaticSourceNetworkSmoke.gear(x).getString("displayName"))
                            &&!TowerFuryBurnFreezeNetworkSmoke.hasHandle(x,ph)&&!TowerFuryBurnFreezeNetworkSmoke.hasHandle(y,wh),
                            "actual virtual weapon effect never transfers or alters either private item capability");
                    System.out.println("PASS actual dual TCP hostile copied Explosive seat="+seat+" rare="+rare+" consent toggle="+toggle);
                }
            }finally{server.close();authority.join(10000);check(!authority.isAlive(),"actual native hostile blast authority stopped");
                if(failure.get()!=null)throw new AssertionError("native hostile copied bomb authority failure",failure.get());}
        }
    }

    public static final class TowerReplicaProcNetworkSmoke {
        private static JsonValue magic(Remote r,int guard,int seat,long after){
            JsonValue previous=null;
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))){
                JsonValue h=player(f,seat);
                if(previous!=null&&f.getLong("revision")>after&&"WORLD".equals(f.get("event").getString("type"))
                        &&f.get("event").getInt("actorId")==guard){
                    JsonValue pre=player(previous,seat);
                    int loss=pre.getInt("hp")-h.getInt("hp")+Math.max(0,pre.getInt("shield")-h.getInt("shield"));
                    if(loss>0){
                        check(h.get("runCombat").getLong("taken")-pre.get("runCombat").getLong("taken")==loss
                                &&h.get("runCombat").getLong("otherLoss")==pre.get("runCombat").getLong("otherLoss"),
                                "actual physical plus MAGIC typed enemy damage panel accounting");
                        return f;
                    }
                }
                previous=f;
            }
            return null;
        }
        private static JsonValue glyph(Remote r,int seat,long after){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")>after
                    &&"HERO".equals(f.get("event").getString("type"))&&"ATTACK".equals(f.get("event").getString("kind",""))
                    &&f.get("event").getInt("actorId")==player(f,seat).getInt("id")
                    &&CoopSlimeNetworkSmoke.buff(player(f,seat),"Charm"))return f;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean rare=Boolean.parseBoolean(args[1]),defense=Boolean.parseBoolean(args[2]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] guard=new int[1];
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-hostile-replica-proc-"),"0.3.2fix1",1006);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerPrismaticSourceSmoke.procFixture(seat,rare,defense);
                    guard[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerPrismaticSourceSmoke.networkActor();
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);ctor.setAccessible(true);
                    try(CoopGeneratedRun run=ctor.newInstance(Dungeon.level,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerPrismaticSourceSmoke.networkParty())){
                        ready.countDown();server.serve(run);
                    }
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            },"native-replica-proc-auth");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native hostile proc authority ready");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    Remote own=seat==0?a:b,peer=seat==0?b:a;
                    JsonValue w=TowerPrismaticSourceNetworkSmoke.gear(own.f()),p=TowerPrismaticSourceNetworkSmoke.gear(peer.f());
                    int wh=w.getInt("handle"),ph=p.getInt("handle");long revision=own.f().getLong("revision");
                    long ownOutput=player(own.f(),seat).get("runCombat").getLong("dealt"),
                            peerOutput=player(own.f(),1-seat).get("runCombat").getLong("dealt");
                    for(int n=0;n<40;n++){
                        if(defense?glyph(a,seat,revision)!=null&&glyph(b,seat,revision)!=null:
                                magic(a,guard[0],seat,revision)!=null&&magic(b,guard[0],seat,revision)!=null)break;
                        await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                        Remote due=a.f().getInt("dueSlot")==0?a:b;
                        int id=player(due.f(),due.client.slot()).getInt("id");long before=due.f().getLong("revision");
                        Kind kind=defense&&due==own?Kind.ATTACK:Kind.WAIT;
                        long seq=due.client.submit(kind,kind==Kind.ATTACK?guard[0]:-1,0);
                        check(seq>=0,"actual native authenticated "+kind);
                        await(()->due.ack(seq,true)&&due.event(id,kind.name(),before)!=null,a,b);
                    }
                    await(()->defense?glyph(a,seat,revision)!=null&&glyph(b,seat,revision)!=null:
                            magic(a,guard[0],seat,revision)!=null&&magic(b,guard[0],seat,revision)!=null,a,b);
                    JsonValue x=defense?glyph(own,seat,revision):magic(own,guard[0],seat,revision);
                    JsonValue y=defense?glyph(peer,seat,revision):magic(peer,guard[0],seat,revision);
                    check(x.getLong("revision")==y.getLong("revision")&&x.getFloat("time")==y.getFloat("time"),
                            "same exact actual hostile virtual proc event on two independent TCP clients");
                    if(defense)check(CoopSlimeNetworkSmoke.buff(player(x,seat),"Charm")
                            &&CoopSlimeNetworkSmoke.buff(player(y,seat),"Charm")
                            &&!CoopSlimeNetworkSmoke.buff(player(x,1-seat),"Charm")
                            &&!CoopSlimeNetworkSmoke.buff(player(y,1-seat),"Charm"),
                            "actual enemy copied armor only charms actual attacking owner seat");
                    else check(player(x,seat).getInt("hp")==player(y,seat).getInt("hp")
                            &&player(x,seat).get("runCombat").getLong("dealt")==ownOutput
                            &&player(y,1-seat).get("runCombat").getLong("dealt")==peerOutput
                            &&player(x,seat).get("runCombat").getLong("taken")==player(y,seat).get("runCombat").getLong("taken"),
                            "native enemy augmented damage has same actual panel result, no player output credited");
                    check(TowerPrismaticSourceNetworkSmoke.gear(x).getInt("handle")==wh
                            &&TowerPrismaticSourceNetworkSmoke.gear(y).getInt("handle")==ph
                            &&!TowerFuryBurnFreezeNetworkSmoke.hasHandle(x,ph)&&!TowerFuryBurnFreezeNetworkSmoke.hasHandle(y,wh),
                            "actual original physical equipment private capabilities unchanged");
                    System.out.println("PASS actual dual TCP hostile copied "+(defense?"Affection":"MAGIC")+" seat="+seat+" rare="+rare);
                }
            }finally{server.close();authority.join(10000);check(!authority.isAlive(),"actual native hostile proc authority stopped");
                if(failure.get()!=null)throw new AssertionError("native hostile proc authority failure",failure.get());}
        }
    }
    /** Protocol-84 actual native hostile replica silhouette, shared revision,
     * strict client schema, no private source slot/gear in the entity. */
    public static final class TowerReplicaAppearanceNetworkSmoke {
        static void appearance(JsonValue e,String expected,int tier){
            check(e!=null&&java.util.Objects.equals(e.getString("replicaAppearanceClass",null),expected)
                    &&e.getInt("replicaAppearanceTier")==tier&&e.getInt("summonOwnerSlot")==-1
                    &&e.getInt("slot")==-1&&e.getBoolean("hostile")
                    &&e.get("replicaSourceSlot")==null&&e.get("replicaSourceItem")==null,
                    "actual public observed silhouette independent of summon ownership expected="+expected+"/"+tier+" got="+e);
        }
        static void invalid(JsonValue original,int id,String key,JsonValue replacement){
            JsonValue copy=new com.badlogic.gdx.utils.JsonReader().parse(CoopNativeProtocol.encode(original));
            JsonValue e=TowerPrismaticSourceNetworkSmoke.entity(copy,id);
            e.remove(key);
            if(replacement!=null)e.addChild(key,replacement);
            boolean rejected=false;
            try{CoopNativeClient.validateFrame(copy,copy.getInt("slot"));}catch(IllegalArgumentException expected){rejected=true;}
            check(rejected,"native client rejects malformed appearance "+key);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean rare=Boolean.parseBoolean(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            int[] guard=new int[1];
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-replica-appearance-"),"0.3.2fix1",1006);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerPrismaticSourceSmoke.appearanceFixture(seat,rare,true);
                    guard[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerPrismaticSourceSmoke.networkActor();
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);ctor.setAccessible(true);
                    try(CoopGeneratedRun run=ctor.newInstance(Dungeon.level,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerPrismaticSourceSmoke.networkParty())){
                        ready.countDown();server.serve(run);
                    }
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            },"native-appearance-auth");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual replica appearance authority ready");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    appearance(TowerPrismaticSourceNetworkSmoke.entity(a.f(),guard[0]),null,-1);
                    appearance(TowerPrismaticSourceNetworkSmoke.entity(b.f(),guard[0]),null,-1);
                    int ah=TowerPrismaticSourceNetworkSmoke.gear(a.f()).getInt("handle"),bh=TowerPrismaticSourceNetworkSmoke.gear(b.f()).getInt("handle");
                    check(ah!=bh&&!TowerFuryBurnFreezeNetworkSmoke.hasHandle(a.f(),bh)&&!TowerFuryBurnFreezeNetworkSmoke.hasHandle(b.f(),ah),"two owner private native equipment capabilities");
                    long revision=a.f().getLong("revision");
                    for(int n=0;n<20;n++){
                        if(TowerPrismaticSourceNetworkSmoke.split(a,guard[0],rare,revision)!=null
                                &&TowerPrismaticSourceNetworkSmoke.split(b,guard[0],rare,revision)!=null)break;
                        await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                        Remote due=a.f().getInt("dueSlot")==0?a:b;
                        int actor=player(due.f(),due.client.slot()).getInt("id");long prior=due.f().getLong("revision");
                        long seq=due.client.submit(Kind.WAIT,-1,0);check(seq>=0,"authenticated original wait");
                        await(()->due.ack(seq,true)&&due.event(actor,"WAIT",prior)!=null,a,b);
                    }
                    await(()->TowerPrismaticSourceNetworkSmoke.split(a,guard[0],rare,revision)!=null
                            &&TowerPrismaticSourceNetworkSmoke.split(b,guard[0],rare,revision)!=null,a,b);
                    JsonValue x=TowerPrismaticSourceNetworkSmoke.split(a,guard[0],rare,revision),y=TowerPrismaticSourceNetworkSmoke.split(b,guard[0],rare,revision);
                    check(x.getLong("revision")==y.getLong("revision"),"actual same observation WORLD revision");
                    JsonValue e=TowerPrismaticSourceNetworkSmoke.entity(x,guard[0]),p=TowerPrismaticSourceNetworkSmoke.entity(y,guard[0]);
                    String cls=seat==0?"WARRIOR":"MAGE";
                    int tier=player(x,seat).getInt("armorTier");
                    check(tier==player(y,seat).getInt("armorTier")&&tier!=player(x,1-seat).getInt("armorTier")
                            &&x.getString("renderFov").charAt(e.getInt("cell"))=='1'&&y.getString("renderFov").charAt(p.getInt("cell"))=='1',
                            "both local actual views see same native replica and distinct genuine hero tiers");
                    appearance(e,cls,tier);appearance(p,cls,tier);
                    if(!rare){
                        appearance(TowerPrismaticSourceNetworkSmoke.child(x,guard[0],false),null,-1);
                        appearance(TowerPrismaticSourceNetworkSmoke.child(y,guard[0],false),null,-1);
                    }
                    check(TowerPrismaticSourceNetworkSmoke.gear(x).getInt("handle")==ah
                            &&TowerPrismaticSourceNetworkSmoke.gear(y).getInt("handle")==bh
                            &&!TowerFuryBurnFreezeNetworkSmoke.hasHandle(x,bh)&&!TowerFuryBurnFreezeNetworkSmoke.hasHandle(y,ah),
                            "real publicly visible replica still contains no cross-seat equipment capability");
                    invalid(x,guard[0],"replicaAppearanceClass",null);
                    invalid(x,guard[0],"replicaAppearanceClass",new JsonValue("NOT_A_CLASS"));
                    invalid(x,guard[0],"replicaAppearanceTier",new JsonValue(7L));
                    invalid(x,guard[0],"replicaAppearanceClass",new JsonValue(JsonValue.ValueType.nullValue));
                    invalid(x,guard[0],"spriteType",new JsonValue("CrabSprite"));
                    invalid(x,player(x,0).getInt("id"),"replicaAppearanceClass",new JsonValue("WARRIOR"));
                    System.out.println("PASS actual dual TCP observed native silhouette "+cls+" tier="+tier+" rare="+rare
                            +", strict receiver schema and physical owner privacy");
                }
            }finally{
                server.close();authority.join(10000);check(!authority.isAlive(),"actual replica appearance authority stopped");
                if(failure.get()!=null)throw new AssertionError("native replica appearance authority failure",failure.get());
            }
        }
    }

    /** Native first concealed hit and subsequent independently scheduled bleed
     * received as identical authenticated frames by both real sockets. */
    public static final class TowerCrocodileNetworkSmoke {
        private static boolean buff(JsonValue e,String name){
            for(JsonValue b:e.get("buffs"))if(name.equals(b.asString()))return true;return false;
        }
        private static JsonValue bleedTick(Remote r,int crocodile,int seat,long after){
            int hp=-1;
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))){
                int next=player(f,seat).getInt("hp");
                if(f.getLong("revision")>after&&hp>=0&&next<hp
                        &&"WORLD".equals(f.get("event").getString("type"))&&f.get("event").getInt("actorId")!=crocodile
                        &&buff(player(f,seat),"Bleeding"))return f;
                hp=next;
            }
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean echo=Boolean.parseBoolean(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] id=new int[1];
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-crocodile-wire-"),"0.3.2fix1",1006);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerCrocodileSmoke.prepare(seat,echo,false);
                    id[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerCrocodileSmoke.networkActor();
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);ctor.setAccessible(true);
                    try(CoopGeneratedRun r=ctor.newInstance(Dungeon.level,com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerCrocodileSmoke.networkParty())){
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            },"native-crocodile-auth");auth.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native crocodile fixture authority ready");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    JsonValue start=a.f();long revision=start.getLong("revision");
                    check(TowerPrismaticSourceNetworkSmoke.entity(a.f(),id[0])==null
                            &&TowerPrismaticSourceNetworkSmoke.entity(b.f(),id[0])==null,
                            "native lurking camouflage no actor handle in either world frame before actual attack");
                    for(int n=0;n<40;n++){
                        JsonValue attack=TowerPrismaticSourceNetworkSmoke.hit(a,id[0],seat,revision);
                        JsonValue peerAttack=TowerPrismaticSourceNetworkSmoke.hit(b,id[0],seat,revision);
                        if(attack!=null&&peerAttack!=null&&bleedTick(a,id[0],seat,attack.getLong("revision"))!=null
                                &&bleedTick(b,id[0],seat,peerAttack.getLong("revision"))!=null)break;
                        await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                        Remote due=a.f().getInt("dueSlot")==0?a:b;
                        int actor=player(due.f(),due.client.slot()).getInt("id");long prior=due.f().getLong("revision");
                        long seq=due.client.submit(Kind.WAIT,-1,0);check(seq>=0,"actual authenticated original wait");
                        await(()->due.ack(seq,true)&&due.event(actor,"WAIT",prior)!=null,a,b);
                    }
                    JsonValue x=TowerPrismaticSourceNetworkSmoke.hit(a,id[0],seat,revision),
                            y=TowerPrismaticSourceNetworkSmoke.hit(b,id[0],seat,revision);
                    check(x!=null&&y!=null&&x.getLong("revision")==y.getLong("revision")&&x.getFloat("time")==y.getFloat("time"),
                            "actual both TCP clients observe same first native hit WORLD");
                    JsonValue e=TowerPrismaticSourceNetworkSmoke.entity(x,id[0]),p=TowerPrismaticSourceNetworkSmoke.entity(y,id[0]);
                    check(e!=null&&p!=null&&e.getBoolean("hostile")&&e.getInt("summonOwnerSlot")==-1
                            &&"MimicCrocodileSprite".equals(e.getString("spriteType"))&&e.getInt("cell")==p.getInt("cell"),
                            "native revealed crocodile exact registered actor / original atlas");
                    JsonValue hx=player(x,seat),hy=player(y,seat),prior=player(start,seat);
                    check(prior.getInt("hp")-hx.getInt("hp")==60&&hx.getInt("hp")==hy.getInt("hp")
                            &&buff(hx,"Bleeding")&&buff(hy,"Bleeding")&&buff(hx,"Cripple")&&buff(hy,"Cripple")
                            &&!buff(player(x,1-seat),"Bleeding")&&!buff(player(y,1-seat),"Cripple"),
                            "original first guaranteed 60-hit, actual victim only native bleeding and cripple");
                    JsonValue dx=bleedTick(a,id[0],seat,x.getLong("revision")),dy=bleedTick(b,id[0],seat,y.getLong("revision"));
                    check(dx!=null&&dy!=null&&dx.getLong("revision")==dy.getLong("revision")&&dx.getFloat("time")==dy.getFloat("time"),
                            "actual same independently scheduled native bleed event");
                    int loss=0;
                    JsonValue before=null;
                    for(JsonValue f:a.packets)if("frame".equals(f.getString("type"))){
                        if(f.getLong("revision")==dx.getLong("revision"))break;
                        before=player(f,seat);
                    }
                    JsonValue after=player(dx,seat),other=player(dy,seat);
                    check(before!=null,"real immediately preceding native frame");
                    loss=before.getInt("hp")-after.getInt("hp");
                    check(loss>0&&after.getInt("hp")==other.getInt("hp")
                            &&after.get("runCombat").getLong("taken")-before.get("runCombat").getLong("taken")==loss
                            &&after.get("runCombat").getLong("otherLoss")==before.get("runCombat").getLong("otherLoss")
                            &&after.get("runCombat").getLong("taken")==other.get("runCombat").getLong("taken"),
                            "native hostile bleed actual HP damage taken, never another seat's dealt or environmental unknown");
                    System.out.println("PASS actual dual TCP hidden-to-revealed original crocodile, ambush60, independently scheduled hostile bleed="+loss+" seat="+seat+" echo="+echo);
                }
            }finally{
                server.close();auth.join(10000);check(!auth.isAlive(),"actual crocodile authority stopped");
                if(failure.get()!=null)throw new AssertionError("native crocodile authority failure",failure.get());
            }
        }
    }

    /** Real native rare Tapir magical attack, mutual FF consent then revoke,
     * original owner sleep and subsequent actual independent healing actor. */
    public static final class TowerTapirNetworkSmoke {
        private static JsonValue heal(Remote r,int seat,long after){
            int hp=-1;
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))){
                int next=player(f,seat).getInt("hp");
                if(f.getLong("revision")>after&&hp>=0&&next==hp+1&&"WORLD".equals(f.get("event").getString("type"))
                        &&TowerCrocodileNetworkSmoke.buff(player(f,seat),"MagicalSleep"))return f;
                hp=next;
            }
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean toggle=Boolean.parseBoolean(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] id=new int[1];
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-tapir-wire-"),"0.3.2fix1",1006);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerTapirSmoke.prepare(seat);
                    id[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerTapirSmoke.networkActor();
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);ctor.setAccessible(true);
                    try(CoopGeneratedRun r=ctor.newInstance(Dungeon.level,com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerTapirSmoke.networkParty())){
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            },"native-tapir-auth");auth.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual original rare Tapir authority ready");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    check(!a.f().getBoolean("friendlyFire")&&!b.f().getBoolean("friendlyFire"),"default friendly fire off");
                    if(toggle){
                        long first=a.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->a.ack(first,true),a,b);
                        check(!a.f().getBoolean("friendlyFire"),"single consent insufficient");
                        long second=b.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                        await(()->b.ack(second,true)&&a.f().getBoolean("friendlyFire")&&b.f().getBoolean("friendlyFire"),a,b);
                        long revoke=b.client.submit(Kind.FRIENDLY_FIRE_OFF,-1,0);
                        await(()->b.ack(revoke,true)&&!a.f().getBoolean("friendlyFire")&&!b.f().getBoolean("friendlyFire"),a,b);
                    }
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    JsonValue start=a.f();long revision=start.getLong("revision");
                    check(TowerPrismaticSourceNetworkSmoke.entity(a.f(),id[0])==null
                            &&TowerPrismaticSourceNetworkSmoke.entity(b.f(),id[0])==null,
                            "hidden genuine rare native Tapir no target handle");
                    for(int n=0;n<32;n++){
                        JsonValue x=TowerPrismaticSourceNetworkSmoke.hit(a,id[0],seat,revision),
                                y=TowerPrismaticSourceNetworkSmoke.hit(b,id[0],seat,revision);
                        if(x!=null&&y!=null&&heal(a,seat,x.getLong("revision"))!=null&&heal(b,seat,y.getLong("revision"))!=null)break;
                        await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                        Remote due=a.f().getInt("dueSlot")==0?a:b;
                        int actor=player(due.f(),due.client.slot()).getInt("id");long prior=due.f().getLong("revision");
                        long seq=due.client.submit(Kind.WAIT,-1,0);check(seq>=0,"actual authenticated active owner's wait");
                        await(()->due.ack(seq,true)&&due.event(actor,"WAIT",prior)!=null,a,b);
                    }
                    JsonValue x=TowerPrismaticSourceNetworkSmoke.hit(a,id[0],seat,revision),
                            y=TowerPrismaticSourceNetworkSmoke.hit(b,id[0],seat,revision);
                    check(x!=null&&y!=null&&x.getLong("revision")==y.getLong("revision")&&x.getFloat("time")==y.getFloat("time"),
                            "same actual native MentalShock WORLD from authentic rare actor");
                    JsonValue h=player(x,seat),p=player(y,seat),before=player(start,seat);
                    check(before.getInt("hp")-h.getInt("hp")==60&&p.getInt("hp")==h.getInt("hp")
                            &&h.get("runCombat").getLong("taken")-before.get("runCombat").getLong("taken")==60
                            &&h.get("runCombat").getLong("otherLoss")==before.get("runCombat").getLong("otherLoss")
                            &&TowerCrocodileNetworkSmoke.buff(h,"MagicalSleep")&&TowerCrocodileNetworkSmoke.buff(p,"MagicalSleep")
                            &&!TowerCrocodileNetworkSmoke.buff(player(x,1-seat),"MagicalSleep")&&!x.getBoolean("friendlyFire")&&!y.getBoolean("friendlyFire"),
                            "native magical enemy damage correctly attributed to victim, control despite FF off or revoked, neither other seat");
                    JsonValue e=TowerPrismaticSourceNetworkSmoke.entity(x,id[0]),q=TowerPrismaticSourceNetworkSmoke.entity(y,id[0]);
                    check(e!=null&&q!=null&&e.getInt("id")==q.getInt("id")&&"TapirCrocodileSprite".equals(e.getString("spriteType"))
                            &&e.getFloat("nextTime")==q.getFloat("nextTime")&&Math.abs(e.getFloat("nextTime")-x.getFloat("time")-1f)<.0001f,
                            "real original rare sprite revealed, exactly one native ranged turn");
                    JsonValue hx=heal(a,seat,x.getLong("revision")),hy=heal(b,seat,y.getLong("revision"));
                    check(hx!=null&&hy!=null&&hx.getLong("revision")==hy.getLong("revision")&&hx.getFloat("time")==hy.getFloat("time")
                            &&player(hx,seat).getInt("hp")==player(hy,seat).getInt("hp")
                            &&player(hx,1-seat).getInt("hp")==player(start,1-seat).getInt("hp"),
                            "real scheduled sleep heal +1 same native WORLD, unaffected peer");
                    System.out.println("PASS actual dual TCP rare Tapir MentalShock60 owner sleep/heal, consent="+toggle+" seat="+seat);
                }
            }finally{
                server.close();auth.join(10000);check(!auth.isAlive(),"actual native Tapir authority stopped");
                if(failure.get()!=null)throw new AssertionError("native Tapir authority failure",failure.get());
            }
        }
    }

    /** Independent authenticated clients observe native finite zero-time
     * RuneWeb, real movement entry and later native hostile poison ticks. */
    public static final class TowerRuneSpinnerNetworkSmoke {
        private static JsonValue web(Remote r,int id,int seat,int cell,long after){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")>after
                    &&"WORLD".equals(f.get("event").getString("type"))&&f.get("event").getInt("actorId")==id){
                JsonValue e=TowerPrismaticSourceNetworkSmoke.entity(f,id);
                if(e!=null&&e.getFloat("nextTime")==f.getFloat("time")
                        &&(r.client.slot()!=seat||CoopSlimeHazardsNetworkSmoke.hazard(f,cell,32)))return f;
            }
            return null;
        }
        private static JsonValue poison(Remote r,int id,int seat,long after){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")>after
                    &&"WORLD".equals(f.get("event").getString("type"))&&f.get("event").getInt("actorId")==id
                    &&TowerCrocodileNetworkSmoke.buff(player(f,seat),"Poison"))return f;
            return null;
        }
        private static JsonValue tick(Remote r,int id,int seat,long after){
            JsonValue prev=null;
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))){
                JsonValue current=player(f,seat);
                if(f.getLong("revision")>after&&prev!=null&&"WORLD".equals(f.get("event").getString("type"))
                        &&f.get("event").getInt("actorId")!=id&&TowerCrocodileNetworkSmoke.buff(prev,"Poison")){
                    int loss=prev.getInt("hp")-current.getInt("hp");
                    if(loss>0&&loss<=3&&current.get("runCombat").getLong("taken")-prev.get("runCombat").getLong("taken")==loss
                            &&current.get("runCombat").getLong("otherLoss")==prev.get("runCombat").getLong("otherLoss"))return f;
                }
                prev=current;
            }
            return null;
        }
        private static void waitOne(Remote a,Remote b)throws Exception{
            await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
            Remote due=a.f().getInt("dueSlot")==0?a:b;
            int actor=player(due.f(),due.client.slot()).getInt("id");long before=due.f().getLong("revision");
            long seq=due.client.submit(Kind.WAIT,-1,0);check(seq>=0,"actual authenticated native WAIT");
            await(()->due.ack(seq,true)&&due.event(actor,"WAIT",before)!=null,a,b);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String type=args[1];boolean web=Boolean.parseBoolean(args[2]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] ids=new int[2];
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-spinner-wire-"),"0.3.2fix1",1006);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerRuneSpinnerSmoke.prepare(seat,type,web);
                    if(web)com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerRuneSpinnerSmoke.primeWeb();
                    ids[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerRuneSpinnerSmoke.networkActor();
                    ids[1]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerRuneSpinnerSmoke.networkLanding();
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);ctor.setAccessible(true);
                    try(CoopGeneratedRun r=ctor.newInstance(Dungeon.level,com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerRuneSpinnerSmoke.networkParty())){
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            },"native-spinner-auth");auth.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native spinner authority ready");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    Remote owner=seat==0?a:b,peer=seat==0?b:a;
                    long revision=0; // include actual initial world frames during initial authenticated join
                    check(!a.f().getBoolean("friendlyFire")&&!b.f().getBoolean("friendlyFire"),"default friendly fire off");
                    if(web){
                        for(int n=0;n<10&&(web(a,ids[0],seat,ids[1],revision)==null||web(b,ids[0],seat,ids[1],revision)==null);n++)waitOne(a,b);
                        JsonValue x=web(a,ids[0],seat,ids[1],revision),y=web(b,ids[0],seat,ids[1],revision);
                        check(x!=null&&y!=null&&x.getLong("revision")==y.getLong("revision")&&x.getFloat("time")==y.getFloat("time"),
                                "same actual authoritative zero-time native web WORLD from both sockets");
                        JsonValue fx=seat==0?x:y,fy=seat==0?y:x;
                        check(CoopSlimeHazardsNetworkSmoke.hazard(fx,ids[1],32)
                                &&CoopSlimeHazardsNetworkSmoke.hazard(fy,ids[1],32)==(fy.getString("renderFov").charAt(ids[1])=='1')
                                &&TowerPrismaticSourceNetworkSmoke.entity(x,ids[0]).getString("spriteType").equals("RuneSpinnerSprite"),
                                "actual original web projected only in disclosed FOV, native original sprite");
                        for(int n=0;n<4;n++){
                            await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                            if(a.f().getInt("dueSlot")==seat)break;waitOne(a,b);
                        }
                        check(a.f().getInt("dueSlot")==seat&&CoopSlimeHazardsNetworkSmoke.hazard(owner.f(),ids[1],32),
                                "actual owner due while original three-turn web still alive");
                        int actor=player(owner.f(),seat).getInt("id");long before=owner.f().getLong("revision");
                        long seq=owner.client.submit(Kind.CELL,ids[1],0);
                        await(()->owner.ack(seq,true)&&owner.event(actor,"CELL",before)!=null&&peer.event(actor,"CELL",before)!=null,a,b);
                        JsonValue move=owner.event(actor,"CELL",before).parent,other=peer.event(actor,"CELL",before).parent;
                        check(move.getLong("revision")==other.getLong("revision")&&player(move,seat).getInt("cell")==ids[1]
                                &&TowerCrocodileNetworkSmoke.buff(player(move,seat),"Slow")&&TowerCrocodileNetworkSmoke.buff(player(other,seat),"Slow")
                                &&!TowerCrocodileNetworkSmoke.buff(player(move,1-seat),"Slow")&&!CoopSlimeHazardsNetworkSmoke.hazard(move,ids[1],32),
                                "actual dual TCP original native RuneWeb entry exactly once only real moving owner");
                    }else{
                        for(int n=0;n<40;n++){
                            JsonValue x=poison(a,ids[0],seat,revision),y=poison(b,ids[0],seat,revision);
                            if(x!=null&&y!=null&&tick(a,ids[0],seat,x.getLong("revision"))!=null&&tick(b,ids[0],seat,y.getLong("revision"))!=null)break;
                            waitOne(a,b);
                        }
                        JsonValue x=poison(a,ids[0],seat,revision),y=poison(b,ids[0],seat,revision);
                        check(x!=null&&y!=null&&x.getLong("revision")==y.getLong("revision")
                                &&!TowerCrocodileNetworkSmoke.buff(player(x,1-seat),"Poison")&&!TowerCrocodileNetworkSmoke.buff(player(y,1-seat),"Poison"),
                                "same genuine native hit and original poison on actual target only");
                        JsonValue dx=tick(a,ids[0],seat,x.getLong("revision")),dy=tick(b,ids[0],seat,y.getLong("revision"));
                        check(dx!=null&&dy!=null&&dx.getLong("revision")==dy.getLong("revision")&&dx.getFloat("time")==dy.getFloat("time")
                                &&player(dx,seat).getInt("hp")==player(dy,seat).getInt("hp")
                                &&player(dx,seat).get("runCombat").getLong("taken")==player(dy,seat).get("runCombat").getLong("taken"),
                                "real actual native scheduled poison tick exact same time, victim HP and hostile taken");
                    }
                    System.out.println("PASS dual authenticated TCP Spinner seat="+seat+" type="+type+" web="+web);
                }
            }finally{
                server.close();auth.join(10000);check(!auth.isAlive(),"actual native Spinner authority stopped");
                if(failure.get()!=null)throw new AssertionError("native Spinner authority failure",failure.get());
            }
        }
    }

    /** Actual TCP native RuneSpinner forced existing glyph effects, not
     * direct glyph calls, and only each viewer's real physical armor. */
    public static final class TowerRuneCurseNetworkSmoke {
        private static JsonValue armor(Remote r){
            for(JsonValue item:r.f().get("inventory"))if("ClothArmor".equals(item.getString("knownType",""))
                    &&item.getBoolean("equipped"))return item;
            return null;
        }
        private static JsonValue hit(Remote r,int id,int seat,int index,int from){
            JsonValue previous=null;
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))||"snapshot".equals(f.getString("type"))){
                JsonValue h=player(f,seat);
                if("frame".equals(f.getString("type"))&&"WORLD".equals(f.get("event").getString("type"))
                        &&f.get("event").getInt("actorId")==id){
                    if(index==0&&TowerCrocodileNetworkSmoke.buff(h,"Burning")
                            ||index==1&&TowerCrocodileNetworkSmoke.buff(h,"Ooze")
                            ||index==2&&h.getInt("cell")!=from
                            ||index==3&&previous!=null&&h.getInt("hunger")-previous.getInt("hunger")==40
                            ||index==5&&(r.client.slot()!=seat||CoopSlimeHazardsNetworkSmoke.hazard(f,from,4)))return f;
                }
                previous=h;
            }
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),index=Integer.parseInt(args[1]);boolean ff=Boolean.parseBoolean(args[2]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] proof=new int[1];
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-rune-curse-wire-"),"0.3.2fix1",1006);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerRuneCurseSmoke.prepare(seat,index,true,false,false);
                    proof[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerRuneCurseSmoke.networkActor();
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);ctor.setAccessible(true);
                    try(CoopGeneratedRun r=ctor.newInstance(Dungeon.level,com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerRuneCurseSmoke.networkParty())){
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            },"native-rune-curse-auth");auth.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native RuneSpinner curse authority ready");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    Remote owner=seat==0?a:b,peer=seat==0?b:a;
                    JsonValue ownArmor=armor(owner),otherArmor=armor(peer);
                    check(ownArmor!=null&&otherArmor!=null&&ownArmor.getBoolean("cursed")&&!otherArmor.getBoolean("cursed"),
                            "actual independently held private known equipped armor curse, no peer inventory substitution");
                    int from=player(owner.f(),seat).getInt("cell"),peerCell=player(owner.f(),1-seat).getInt("cell");
                    if(ff){
                        long seq=a.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->a.ack(seq,true),a,b);
                        check(!a.f().getBoolean("friendlyFire"),"one seat cannot turn on FF");
                        long seq2=b.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                        await(()->b.ack(seq2,true)&&a.f().getBoolean("friendlyFire")&&b.f().getBoolean("friendlyFire"),a,b);
                    }
                    for(int n=0;n<15&&(hit(a,proof[0],seat,index,from)==null||hit(b,proof[0],seat,index,from)==null);n++)
                        TowerRuneSpinnerNetworkSmoke.waitOne(a,b);
                    JsonValue x=hit(a,proof[0],seat,index,from),y=hit(b,proof[0],seat,index,from);
                    check(x!=null&&y!=null&&x.getLong("revision")==y.getLong("revision")&&x.getFloat("time")==y.getFloat("time"),
                            "same genuine registered native RuneSpinner curse WORLD from independent TCP clients");
                    check(player(x,1-seat).getInt("cell")==peerCell&&player(y,1-seat).getInt("cell")==peerCell
                            &&player(x,seat).getInt("cell")==player(y,seat).getInt("cell")&&x.getBoolean("friendlyFire")==ff&&y.getBoolean("friendlyFire")==ff,
                            "actual two native client positions/consent");
                    if(index==0||index==1){
                        String buff=index==0?"Frost":"Ooze";
                        check(TowerCrocodileNetworkSmoke.buff(player(x,1-seat),buff)==ff&&TowerCrocodileNetworkSmoke.buff(player(y,1-seat),buff)==ff,
                                "actual original nearby glyph only affects mutually consenting teammate");
                    }
                    if(index==5){
                        JsonValue fx=seat==0?x:y,fy=seat==0?y:x;
                        check(CoopSlimeHazardsNetworkSmoke.hazard(fx,from,4)
                                &&CoopSlimeHazardsNetworkSmoke.hazard(fy,from,4)==(fy.getString("renderFov").charAt(from)=='1'),
                                "actual original Stench toxic gas reflected only by viewer's FOV");
                    }
                    check(armor(owner).getBoolean("cursed")&&!armor(peer).getBoolean("cursed"),"original owner physical glyph remains private");
                    System.out.println("PASS dual authenticated actual RuneSpinner curse seat="+seat+" index="+index+" FF="+ff);
                }
            }finally{
                server.close();auth.join(10000);check(!auth.isAlive(),"actual RuneSpinner curse authority stopped");
                if(failure.get()!=null)throw new AssertionError("native RuneSpinner curse authority failure",failure.get());
            }
        }
    }

    public static final class TowerMultiplicityNetworkSmoke {
        private static JsonValue entity(JsonValue f,int id){
            for(JsonValue e:f.get("entities"))if(e.getInt("id")==id)return e;
            return null;
        }
        private static JsonValue newEntity(JsonValue f,java.util.Set<Integer> before){
            for(JsonValue e:f.get("entities"))if(!before.contains(e.getInt("id"))
                    &&("MirrorImage".equals(e.getString("type"))||"RuneSpinner".equals(e.getString("type"))))return e;
            return null;
        }
        private static JsonValue hit(Remote owner,int id,java.util.Set<Integer> before){
            for(JsonValue f:owner.packets)if("frame".equals(f.getString("type"))
                    &&"WORLD".equals(f.get("event").getString("type"))&&f.get("event").getInt("actorId")==id
                    &&newEntity(f,before)!=null)return f;
            return null;
        }
        private static JsonValue same(Remote r,long revision){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")==revision)return f;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);long seed=args.length>1?Long.parseLong(args[1]):-1;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            java.util.Set<Integer> before=new java.util.HashSet<>();int[] source=new int[1];
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-multiplicity-wire-"),"0.3.2fix1",1006);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerMultiplicitySmoke.prepare(seat,true);
                    source[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerMultiplicitySmoke.networkActor();
                    for(int id:com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerMultiplicitySmoke.originalMobs())before.add(id);
                    if(seed>=0)com.watabou.utils.Random.restoreCoopBase(seed);
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);ctor.setAccessible(true);
                    try(CoopGeneratedRun r=ctor.newInstance(Dungeon.level,com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerMultiplicitySmoke.networkParty())){
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            },"native-multiplicity-auth");auth.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native Multiplicity authority ready");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    Remote owner=seat==0?a:b,peer=seat==0?b:a;
                    for(int n=0;n<15&&hit(owner,source[0],before)==null;n++)TowerRuneSpinnerNetworkSmoke.waitOne(a,b);
                    JsonValue frame=hit(owner,source[0],before);
                    check(frame!=null,"real source attack creates native visible clone");
                    long revision=frame.getLong("revision");
                    await(()->same(peer,revision)!=null,a,b);
                    JsonValue other=same(peer,revision),spawn=newEntity(frame,before);
                    int id=spawn.getInt("id");
                    boolean image="MirrorImage".equals(spawn.getString("type"));
                    if(args.length>2)check(image==Boolean.parseBoolean(args[2]),"actual seeded original complete branch");
                    JsonValue original=entity(frame,source[0]);
                    check(original!=null&&id!=source[0]&&spawn.getInt("hp")==spawn.getInt("maxHp")
                            &&spawn.getInt("summonOwnerSlot")== (image?seat:-1)
                            &&spawn.getBoolean("hostile")!=image
                            &&spawn.getFloat("nextTime")==frame.getFloat("time"),
                            "true native entity identity, owner or enemy and exact new actor clock");
                    check(other.getFloat("time")==frame.getFloat("time")&&other.get("event").getInt("actorId")==source[0]
                            &&player(other,seat).getInt("cell")==player(frame,seat).getInt("cell"),
                            "dual clients receive same original attack event and clock");
                    JsonValue projected=entity(other,id);
                    if(other.getString("renderFov").charAt(spawn.getInt("cell"))=='1'){
                        check(projected!=null&&projected.getInt("id")==id&&projected.getInt("summonOwnerSlot")==spawn.getInt("summonOwnerSlot")
                                &&projected.getFloat("nextTime")==spawn.getFloat("nextTime"),"same visible original clone identity and native clock on both peers");
                    }else check(projected==null,"no hidden native enemy or mirror cell disclosed");
                    check(TowerRuneCurseNetworkSmoke.armor(owner).getBoolean("cursed")
                            &&!TowerRuneCurseNetworkSmoke.armor(peer).getBoolean("cursed"),"unchanged independent physical armor privacy");
                    System.out.println("PASS dual authenticated actual Multiplicity seat="+seat+" image="+image+" id="+id+" revision="+revision);
                }
            }finally{
                server.close();auth.join(10000);check(!auth.isAlive(),"actual Multiplicity authority stopped");
                if(failure.get()!=null)throw new AssertionError("native Multiplicity authority failure",failure.get());
            }
        }
    }

    public static final class TowerOvergrowthNetworkSmoke {
        private static JsonValue entity(JsonValue f,int id){for(JsonValue e:f.get("entities"))if(e.getInt("id")==id)return e;return null;}
        private static boolean buff(JsonValue e,String name){return e!=null&&TowerCrocodileNetworkSmoke.buff(e,name);}
        private static int outcome(JsonValue f,int id,int seat,int from){
            JsonValue h=player(f,seat),enemy=entity(f,id);
            if(h.getInt("cell")!=from)return 2;
            if(buff(h,"Health"))return 1;
            if(buff(enemy,"Frost"))return 3;
            if(CoopSlimeHazardsNetworkSmoke.hazard(f,from,2))return 4;
            if(buff(h,"TimeBubble"))return 6;
            if(buff(h,"Blindness")&&buff(h,"Cripple"))return 7;
            if(buff(h,"Vertigo"))return 8;
            if(buff(h,"Armor"))return 9;
            if(!buff(h,"Weakness")&&buff(player(f,1-seat),"Weakness"))return 10;
            if(buff(h,"Bless"))return 11;
            if(buff(h,"Poison"))return 5; // actor test proves Sorrowmoss versus actual mixed source
            return 0;
        }
        private static JsonValue hit(Remote owner,int id,int seat,int from){
            for(JsonValue f:owner.packets)if("frame".equals(f.getString("type"))
                    &&"WORLD".equals(f.get("event").getString("type"))&&f.get("event").getInt("actorId")==id
                    &&outcome(f,id,seat,from)!=0)return f;
            return null;
        }
        private static JsonValue same(Remote r,long revision){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")==revision)return f;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),expected=Integer.parseInt(args[2]);long seed=Long.parseLong(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] proof=new int[2];
            Thread auth=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-overgrowth-wire-"),"0.3.2fix1",1006);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerOvergrowthSmoke.prepare(seat,true,false);
                    CoopParty party=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerOvergrowthSmoke.networkParty();
                    for(Hero hero:party.heroes())com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(hero,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness.class,50f);
                    proof[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerOvergrowthSmoke.networkActor();proof[1]=party.heroes()[seat].pos;
                    com.watabou.utils.Random.restoreCoopBase(seed);
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);ctor.setAccessible(true);
                    try(CoopGeneratedRun r=ctor.newInstance(Dungeon.level,party)){
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            },"native-overgrowth-auth");auth.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native Overgrowth authority ready");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    Remote owner=seat==0?a:b,peer=seat==0?b:a;
                    for(int n=0;n<15&&hit(owner,proof[0],seat,proof[1])==null;n++)TowerRuneSpinnerNetworkSmoke.waitOne(a,b);
                    JsonValue frame=hit(owner,proof[0],seat,proof[1]);check(frame!=null,"real source attack creates observable original plant effect");
                    int actual=outcome(frame,proof[0],seat,proof[1]);long revision=frame.getLong("revision");
                    check(expected==0||actual==expected,"actual seeded original plant "+actual+" expected="+expected);
                    await(()->same(peer,revision)!=null,a,b);
                    JsonValue other=same(peer,revision);
                    check(other.getFloat("time")==frame.getFloat("time")&&other.get("event").getInt("actorId")==proof[0]
                            &&player(other,seat).getInt("cell")==player(frame,seat).getInt("cell"),
                            "dual actual committed source event and native clock");
                    if(actual==4){
                        boolean visible=other.getString("renderFov").charAt(proof[1])=='1';
                        check(CoopSlimeHazardsNetworkSmoke.hazard(other,proof[1],2)==visible,"original Firebloom only reflected in visible cell");
                    }else if(actual!=3)check(outcome(other,proof[0],seat,proof[1])==actual,"both genuine views same actual effect");
                    check(TowerRuneCurseNetworkSmoke.armor(owner).getBoolean("cursed")&&!TowerRuneCurseNetworkSmoke.armor(peer).getBoolean("cursed"),"actual physical armor identity by seat");
                    System.out.println("PASS dual authenticated actual Overgrowth seat="+seat+" seed="+seed+" effect="+actual+" revision="+revision);
                }
            }finally{
                server.close();auth.join(10000);check(!auth.isAlive(),"actual Overgrowth authority stopped");
                if(failure.get()!=null)throw new AssertionError("native Overgrowth authority failure",failure.get());
            }
        }
    }


    /** True double TCP clients from a physical, real D20 Crown checkpoint. */
    public static final class SlimeCrownActualNetworkSmoke {
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1],path=args[2];
            int index=mode.equals("spring")?1:mode.equals("rapid")?2:3;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[] center={-1};
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-slime-crown-actual-wire-"),"0.3.2fix1",1006);
                    com.watabou.utils.Bundle saved;try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){saved=store.read();}
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(saved)){
                        center[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.SlimeCrownAdmissionSmoke.wireFixture(r,seat,mode);
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable e){failure.set(e);server.close();ready.countDown();}
            },"actual-d20-slime-authority");authority.start();
            if(!ready.await(60,java.util.concurrent.TimeUnit.SECONDS)||failure.get()!=null){server.close();authority.join(10000);throw new AssertionError("actual D20 authority fixture",failure.get());}
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote own=seat==0?a:b,peer=seat==0?b:a;
                FreemanStarterNetworkSmoke.due(a,b,seat);
                check(own.f().getBoolean("crownUnlocked")&&peer.f().getBoolean("crownUnlocked")
                        &&own.f().get("availableArmorChoices").size==3&&peer.f().get("availableArmorChoices").size==3,"actual both physical native D20 choices");
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.CHOOSE_ARMOR_ABILITY,index,0);
                check(own.f().getInt("armorAbility")==index&&peer.f().getInt("armorAbility")==0
                        &&FreemanStarterNetworkSmoke.item(own,"SlimeGirlArmor")!=null&&FreemanStarterNetworkSmoke.item(peer,"SlimeGirlArmor")==null
                        &&FreemanStarterNetworkSmoke.item(peer,"SlimeArmor")!=null,"authentic private physical evolved armor and choice");
                JsonValue inspiration=FreemanStarterNetworkSmoke.item(own,"PotionOfDivineInspiration");
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.USE_INSPIRATION,inspiration.getInt("handle"),4);
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent[] ranks;
                if(index==1)ranks=new com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent[]{com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.POTENT_HEALING,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.EFFICIENT_HEALING,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.MASS_HEALING};
                else if(index==2)ranks=new com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent[]{com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.VIOLENT_STORM,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.HOLY_BATH,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.HEROIC_ENERGY};
                else ranks=new com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent[]{com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.FOOD_BONUS,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.DELICIOUS_DIGESTION};
                for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent talent:ranks)PrincessStarterNetworkSmoke.rank(a,b,seat,talent,4);
                if(index==3)PrincessStarterNetworkSmoke.rank(a,b,seat,com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.NO_PICK,1);
                FreemanStarterNetworkSmoke.due(a,b,1-seat);
                StoneChoiceNetworkSmoke.rejected(peer,peer.client.submit(index==3?Kind.TARGET_ARMOR_ABILITY:Kind.ACTIVATE_ARMOR_ABILITY,index==3?center[0]:-1,0),a,b);
                FreemanStarterNetworkSmoke.due(a,b,seat);
                if(index==3){
                    for(int i=0;i<12&&own.f().getFloat("armorCharge")<100f;i++){
                        PrincessStarterNetworkSmoke.publicAction(a,b,seat,Kind.WAIT,-1);FreemanStarterNetworkSmoke.due(a,b,seat);
                    }
                    check(own.f().getFloat("armorCharge")==100f,"native physical RingOfEnergy and original charger reached full charge for Mad discount");
                }
                check(own.f().getBoolean("armorActionAllowed")&&!peer.f().getBoolean("armorActionAllowed")&&own.f().getBoolean("armorTargeting")== (index==3),"actual chosen native crown action only owner: charge="+own.f().getFloat("armorCharge")+" cost="+own.f().getFloat("armorChargeUse"));
                float charge=own.f().getFloat("armorCharge"),cost=own.f().getFloat("armorChargeUse");int peerHP=player(peer.f(),1-seat).getInt("hp");
                check(Math.abs(cost-(index==1?50f:index==2?21f:90f*Math.pow(.84,4)))<.001f,"exact actual native crown charge at selected ranks");
                Kind action=index==3?Kind.TARGET_ARMOR_ABILITY:Kind.ACTIVATE_ARMOR_ABILITY;
                long rev=own.f().getLong("revision");int id=player(own.f(),seat).getInt("id");
                PrincessStarterNetworkSmoke.publicAction(a,b,seat,action,index==3?center[0]:-1);
                JsonValue receipt=FractionalClockNetworkSmoke.receipt(own,id,action,rev);
                check(receipt!=null&&Math.abs(receipt.getFloat("armorCharge")-(charge-cost))<.001f,"actual exact native action receipt charge consumed before independent subsequent charger tick");
                if(index==1){
                    check(SlimeBaseSpringNetworkSmoke.treatment(own)>55&&SlimeBaseSpringNetworkSmoke.treatment(peer)>55
                            &&CoopSlimeNetworkSmoke.buff(player(own.f(),seat),"Health")&&CoopSlimeNetworkSmoke.buff(player(peer.f(),seat),"Health"),"both TCP recipients see native Spring treatment");
                }else if(index==3){
                    check((MadSlimeNetworkSmoke.enemy(own,center[0])==null||MadSlimeNetworkSmoke.enemy(own,center[0]).getInt("hp")==0)
                            &&(MadSlimeNetworkSmoke.enemy(peer,center[0])==null||MadSlimeNetworkSmoke.enemy(peer,center[0]).getInt("hp")==0)
                            &&player(peer.f(),1-seat).getInt("hp")==peerHP&&CoopSlimeNetworkSmoke.buff(player(own.f(),seat),"ChallengeArena"),"both TCP actual native D20 devour/arena");
                }else{
                    for(int i=0;i<16&&RapidWaterNetworkSmoke.elemental(own).getInt("cell")==center[0]+1;i++){
                        int due=own.f().getInt("dueSlot");if(due<0){await(()->own.f().getInt("dueSlot")>=0,a,b);due=own.f().getInt("dueSlot");}
                        PrincessStarterNetworkSmoke.publicAction(a,b,due,Kind.WAIT,-1);
                    }
                    JsonValue e=RapidWaterNetworkSmoke.elemental(own),f=RapidWaterNetworkSmoke.elemental(peer);int water=Terrain.WATER;
                    check(e!=null&&f!=null&&e.getInt("cell")==center[0]+3&&f.getInt("cell")==center[0]+3&&e.getInt("hp")==95&&f.getInt("hp")==95
                            &&own.f().get("terrain").getInt(center[0]-1)==water&&peer.f().get("terrain").getInt(center[0]-1)==water
                            &&player(peer.f(),1-seat).getInt("hp")==peerHP,"both TCP actual D20 native depth-scaled 5 water damage, knockback and trap conversion");
                    int blocked=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.NEW_TRAP.ordinal()+1;JsonValue talent=FreemanStarterNetworkSmoke.talent(own,blocked);
                    check(talent!=null&&talent.getInt("rank")==0&&!talent.getBoolean("ported")&&!talent.getBoolean("upgradeAllowed"),"unverified New Trap remains visibly disabled and rank zero");
                    FreemanStarterNetworkSmoke.due(a,b,seat);StoneChoiceNetworkSmoke.rejected(own,own.client.submit(Kind.UPGRADE_TALENT,blocked,0),a,b);
                }
                own.close();await(()->peer.f().getBoolean("paused"),peer);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(peer,back),peer,back);
                    check(back.f().getInt("armorAbility")==index&&peer.f().getInt("armorAbility")==0
                            &&FreemanStarterNetworkSmoke.item(back,"SlimeGirlArmor")!=null&&FreemanStarterNetworkSmoke.talent(back,ranks[0].ordinal()+1).getInt("rank")==4
                            &&FreemanStarterNetworkSmoke.talent(peer,ranks[0].ordinal()+1)==null,"authenticated reconnect actual crown owner and private native rank without reassignment");
                }
                System.out.println("PASS actual D20 mixed-class native dual TCP crown seat="+seat+" mode="+mode);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("actual D20 authority failure",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }
    public static final class ReclaimSpellNetworkSmoke {
        private static JsonValue row(Remote r){
            for(JsonValue i:r.f().get("inventory"))if("ReclaimTrap".equals(i.getString("knownType","")))return i;
            throw new AssertionError("native physical private spell missing");
        }
        private static void privacy(Remote r,String expected,int quantity){
            JsonValue i=row(r);check(i.getBoolean("reclaimTrapAllowed")&&i.getInt("quantity")==quantity,"private exact native spell readiness");
            String stored=i.getString("reclaimTrapStoredName");check(expected==null?stored.isEmpty():!stored.isEmpty(),"private native stored label readiness");
            if(expected!=null)check(i.getString("displayName").contains(stored),"private stored trap in native item label");
            for(JsonValue e:r.f().get("entities"))for(JsonValue b:e.get("buffs"))
                check(!"ReclaimedTrap".equals(b.asString()),"no private captured trap buff in public entity");
        }
        private static JsonValue commit(Remote a,Remote b,int seat,int target,float cost)throws Exception{
            FreemanStarterNetworkSmoke.due(a,b,seat);Remote r=seat==0?a:b,p=seat==0?b:a;
            int actor=player(r.f(),seat).getInt("id");float before=player(r.f(),seat).getFloat("nextTime"),other=player(r.f(),1-seat).getFloat("nextTime");
            long rev=r.f().getLong("revision"),seq=r.client.submit(Kind.RECLAIM_TRAP,row(r).getInt("handle"),target);
            await(()->FractionalClockNetworkSmoke.receipt(r,actor,Kind.RECLAIM_TRAP,rev)!=null
                    &&FractionalClockNetworkSmoke.receipt(p,actor,Kind.RECLAIM_TRAP,rev)!=null,a,b);
            JsonValue f=FractionalClockNetworkSmoke.receipt(r,actor,Kind.RECLAIM_TRAP,rev),
                    g=FractionalClockNetworkSmoke.receipt(p,actor,Kind.RECLAIM_TRAP,rev);
            FractionalClockNetworkSmoke.checkViews(f,g);
            FractionalClockNetworkSmoke.exact(player(f,seat).getFloat("nextTime"),before+cost,"exact personal native spell time");
            FractionalClockNetworkSmoke.exact(player(f,1-seat).getFloat("nextTime"),other,"untouched partner clock");
            JsonValue event=f.get("event"),peer=g.get("event");
            check(event.getLong("inputSequence")==seq&&peer.getLong("inputSequence")==-1
                    &&event.getInt("targetId")==-1&&peer.getInt("targetId")==-1&&event.getInt("targetCell")==target,
                    "same public spell geometry, private sequence and handle");
            check(event.getInt("castColor")!=0&&event.get("castTrace").size>=2,"actual native cast trace from original Ballistica");
            for(JsonValue z:new JsonValue[]{f,g})for(JsonValue q:z.get("event").get("castTrace"))
                check(z.getString("renderFov").charAt(q.asInt())=='1',"cast cannot reveal unseen geometry");
            await(()->stable(a,b),a,b);
            return f;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();int[] fixture=new int[2];
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaim-spell-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    fixture[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ReclaimSpellActorSmoke.prepare(r,seat);
                    fixture[1]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ReclaimSpellActorSmoke.networkRat(r,fixture[0]);
                    server.serve(r);
                }
            }catch(Throwable e){failure.set(e);server.close();}},"native-reclaim-spell-auth");auth.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;
                FreemanStarterNetworkSmoke.due(a,b,seat);privacy(h,null,2);privacy(p,null,2);
                int c=fixture[0];
                float before=player(h.f(),seat).getFloat("nextTime");
                long seq=h.client.submit(Kind.RECLAIM_TRAP,row(p).getInt("handle"),c-1);
                await(()->h.ack(seq,true)&&h.rejected(seq),a,b);
                check(player(h.f(),seat).getFloat("nextTime")==before,"foreign handle free rejection");
                commit(a,b,seat,c-1,2);privacy(h,"capture",2);privacy(p,null,2);
                String first=row(h).getString("reclaimTrapStoredName");
                commit(a,b,1-seat,c+1,2);privacy(h,"capture",2);privacy(p,"capture",2);
                check(!first.equals(row(p).getString("reclaimTrapStoredName"))&&first.equals(row(h).getString("reclaimTrapStoredName")),
                        "two actual native private captures, distinct labels");
                // Close/re-authenticate only one seat using its assigned token;
                // no other seat's storage or spell state may enter the snapshot.
                h.close();await(()->p.f()!=null&&p.f().getBoolean("paused"),p);
                try(Remote rejoined=new Remote(server.port(),seat,seat==0?t0:t1)){
                    Remote x=seat==0?rejoined:p,y=seat==0?p:rejoined;
                    await(()->stable(x,y)&&x.client.ready()&&y.client.ready(),x,y);
                    privacy(rejoined,"capture",2);privacy(p,"capture",2);
                    check(first.equals(row(rejoined).getString("reclaimTrapStoredName")),"authenticated resume preserves exactly its own stored trap");
                    JsonValue f=commit(x,y,seat,c,1);privacy(rejoined,null,1);privacy(p,"capture",2);
                    JsonValue enemy=null;for(JsonValue e:f.get("entities"))if(e.getInt("id")==fixture[1])enemy=e;
                    check(enemy!=null&&TowerCrocodileNetworkSmoke.buff(enemy,"Bleeding")&&TowerCrocodileNetworkSmoke.buff(enemy,"Cripple"),
                            "actual native Gripping effect in two-seat TCP");
                    f=commit(x,y,1-seat,c,1);privacy(rejoined,null,1);privacy(p,null,1);
                    enemy=null;for(JsonValue e:f.get("entities"))if(e.getInt("id")==fixture[1])enemy=e;
                    check(enemy!=null&&TowerCrocodileNetworkSmoke.buff(enemy,"Weakness"),"actual independently consumed original Weakening trap");
                }
                System.out.println("PASS native ReclaimTrap private two-seat TCP/reconnect/clock seat="+seat);
            }finally{
                server.close();auth.join(10000);check(!auth.isAlive(),"native spell authority stopped");if(failure.get()!=null)throw new AssertionError("native spell authority",failure.get());
            }
        }
    }

    public static final class ReclaimTeleportNetworkSmoke {
        private static JsonValue entity(JsonValue f,int id){for(JsonValue v:f.get("entities"))if(v.getInt("id")==id)return v;return null;}
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean gateway=Boolean.parseBoolean(args[1]),ff=Boolean.parseBoolean(args[2]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();int[] fixture=new int[2];
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaim-teleport-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    fixture[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ReclaimTeleportSmoke.captureFixture(r,seat,gateway);
                    fixture[1]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ReclaimTeleportSmoke.networkFixture(r,seat,fixture[0]);
                    server.serve(r);
                }
            }catch(Throwable e){failure.set(e);server.close();}},"native-reclaim-teleport-auth");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;int c;
                FreemanStarterNetworkSmoke.due(a,b,seat);c=fixture[0];
                ReclaimSpellNetworkSmoke.privacy(h,null,2);
                int before=player(p.f(),1-seat).getInt("cell");
                check(TowerCrocodileNetworkSmoke.buff(player(p.f(),1-seat),"Roots"),"actual root buff before spell");
                ReclaimSpellNetworkSmoke.commit(a,b,seat,c-1,2);
                ReclaimSpellNetworkSmoke.privacy(h,"capture",2);
                for(JsonValue row:p.f().get("inventory"))check(row.getString("reclaimTrapStoredName").isEmpty(),
                        "private captured native teleport trap never projected to peer");
                if(ff){
                    long q=a.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->a.ack(q,true),a,b);
                    check(!a.f().getBoolean("friendlyFire"),"one consent is not enough");
                    long t=b.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                    await(()->b.ack(t,true)&&a.f().getBoolean("friendlyFire")&&b.f().getBoolean("friendlyFire"),a,b);
                }
                JsonValue f=ReclaimSpellNetworkSmoke.commit(a,b,seat,c,1);
                ReclaimSpellNetworkSmoke.privacy(h,null,1);
                int after=player(p.f(),1-seat).getInt("cell");
                check((after!=before)==ff&&TowerCrocodileNetworkSmoke.buff(player(p.f(),1-seat),"Roots")==!ff,
                        "real actual two-seat original movement and root clearing obey current consent");
                check(player(h.f(),1-seat).getInt("cell")==after,
                        "both independent clients observe same actual hero cell");
                JsonValue rat=entity(f,fixture[1]);check(rat==null||rat.getInt("cell")!=c,
                        "native rat relocated; no unseen ID or position required");
                System.out.println("PASS actual dual TCP Reclaim teleport seat="+seat+" gateway="+gateway+" FF="+ff);
            }finally{
                server.close();authority.join(10000);check(!authority.isAlive(),"actual teleport authority stopped");
                if(failure.get()!=null)throw new AssertionError("native teleport authority",failure.get());
            }
        }
    }

    public static final class ReclaimGnollRockNetworkSmoke {
        private static JsonValue entity(JsonValue f,int id){
            for(JsonValue e:f.get("entities"))if(e.getInt("id")==id)return e;return null;
        }
        private static void hit(JsonValue f,int id){
            JsonValue e=entity(f,id);check(e!=null&&e.getInt("hp")<=994&&e.getInt("hp")>=988
                    &&TowerCrocodileNetworkSmoke.buff(e,"Paralysis"),"original native 6–12 damage and paralysis in TCP");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean ff=Boolean.parseBoolean(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            int[] proof=new int[5];
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaim-gnollrock-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    proof[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ReclaimGnollRockSmoke.captureFixture(r,seat);
                    int[] ids=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ReclaimGnollRockSmoke.networkTargets(r,seat,proof[0]);
                    System.arraycopy(ids,0,proof,1,4);server.serve(r);
                }
            }catch(Throwable e){failure.set(e);server.close();}},"native-gnollrock-wire-auth");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;
                FreemanStarterNetworkSmoke.due(a,b,seat);ReclaimSpellNetworkSmoke.privacy(h,null,2);
                int c=proof[0];ReclaimSpellNetworkSmoke.commit(a,b,seat,c-2,2);ReclaimSpellNetworkSmoke.privacy(h,"capture",2);
                if(ff){
                    long q=a.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->a.ack(q,true),a,b);
                    check(!a.f().getBoolean("friendlyFire"),"one seat insufficient");
                    long t=b.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                    await(()->b.ack(t,true)&&a.f().getBoolean("friendlyFire")&&b.f().getBoolean("friendlyFire"),a,b);
                }
                JsonValue f=ReclaimSpellNetworkSmoke.commit(a,b,seat,c,1);ReclaimSpellNetworkSmoke.privacy(h,null,1);
                hit(f,proof[1]);hit(f,proof[2]);
                for(int j=3;j<=4;j++){JsonValue e=entity(f,proof[j]);check(e==null||e.getInt("hp")==1000&&!TowerCrocodileNetworkSmoke.buff(e,"Paralysis"),
                        "original Geomancer immunity / occluded actor in received view");}
                JsonValue teammate=player(f,1-seat);
                check((teammate.getInt("hp")<1000)==ff&&TowerCrocodileNetworkSmoke.buff(teammate,"Paralysis")==ff
                        &&player(f,seat).getInt("hp")==1000,"real native damage and movement block only for consenting peer within original radius");
                System.out.println("PASS dual authenticated GnollRockfall seat="+seat+" FF="+ff);
            }finally{
                server.close();authority.join(10000);check(!authority.isAlive(),"native GnollRockfall authority stopped");
                if(failure.get()!=null)throw new AssertionError("actual native GnollRockfall authority",failure.get());
            }
        }
    }

    public static final class StatueFoundationNetworkSmoke {
        private static JsonValue item(Remote r,String type,int level){
            for(JsonValue row:r.f().get("inventory"))if(type.equals(row.getString("knownType",""))&&row.getInt("displayedLevel")==level)return row;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean armored=Boolean.parseBoolean(args[1]);int[] proof=new int[2];
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-statue-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    proof[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.StatueFoundationSmoke.fixture(r,seat,armored,false);
                    proof[1]=com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(proof[0]).id();
                    server.serve(r);
                }
            }catch(Throwable e){failure.set(e);server.close();}},"native-statue-wire-authority");auth.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;FreemanStarterNetworkSmoke.due(a,b,seat);
                int c=proof[0],id=proof[1];JsonValue wand=item(h,"WandOfMagicMissile",0);
                check(wand!=null&&item(p,"Shortsword",2)==null,"native owner wand and no peer generated weapon");
                long rev=h.f().getLong("revision");
                FreemanStarterNetworkSmoke.commit(a,b,seat,Kind.ZAP_WAND,wand.getInt("handle"),c);
                check(h.f().getLong("revision")>rev&&p.f().getLong("revision")>rev,"real authority lethal cast receipt");
                for(Remote r:new Remote[]{a,b})for(JsonValue e:r.f().get("entities"))
                    check(e.getInt("id")!=id,"same actual statue removed in both views");
                check(FreemanStarterNetworkSmoke.heap(h,c)!=null&&FreemanStarterNetworkSmoke.heap(p,c)!=null,"both clients observe native corpse heap");
                int peer=1-seat;FreemanStarterNetworkSmoke.commit(a,b,peer,Kind.CELL,c,0);
                check(player(p.f(),peer).getInt("cell")==c,"actual native peer walks onto corpse heap");
                for(int n=0;n<(armored?3:2);n++){
                    JsonValue heap=groundAt(p.f(),peer);check(heap!=null&&heap.getInt("itemHandle")>0,"exact current top physical loot capability");
                    FreemanStarterNetworkSmoke.commit(a,b,peer,Kind.PICKUP_ITEM,heap.getInt("itemHandle"),0);
                }
                check(groundAt(p.f(),peer)==null&&item(p,"Shortsword",2)!=null&&item(h,"Shortsword",2)==null,
                        "actual identified physical statue weapon goes only to retrieving peer");
                if(armored)check(item(p,"ClothArmor",1)!=null&&item(h,"ClothArmor",1)==null,
                        "actual physical original armor likewise private to peer");
                System.out.println("PASS original native Statue dual TCP seat="+seat+" armored="+armored);
            }finally{
                server.close();auth.join(10000);check(!auth.isAlive(),"actual native statue authority stopped");
                if(failure.get()!=null)throw new AssertionError("actual native statue authority",failure.get());
            }
        }
    }

    public static final class ReclaimGuardianNetworkSmoke {
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);int[] proof=new int[1];
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-guardian-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ReclaimGuardianSmoke.seed(),HeroClass.WARRIOR,HeroClass.MAGE)){
                    proof[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ReclaimGuardianSmoke.fixture(r,seat,false);
                    ready.countDown();server.serve(r);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ReclaimGuardianSmoke.verify(r,seat,false);
                }
            }catch(Throwable e){failure.set(e);server.close();ready.countDown();}},"native-guardian-wire-authority");auth.start();
            try {
                check(ready.await(120,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual generated D16 network fixture ready "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    FreemanStarterNetworkSmoke.due(a,b,seat);ReclaimSpellNetworkSmoke.privacy(h,null,2);
                    int c=proof[0];ReclaimSpellNetworkSmoke.commit(a,b,seat,c-1,2);ReclaimSpellNetworkSmoke.privacy(h,"capture",2);
                    for(JsonValue i:p.f().get("inventory"))check(!"ReclaimTrap".equals(i.getString("knownType","")),"no private captured spell or physical storage for peer");
                    long rev=p.f().getLong("revision");int owner=player(h.f(),seat).getInt("id");
                    JsonValue cast=ReclaimSpellNetworkSmoke.commit(a,b,seat,c,1);ReclaimSpellNetworkSmoke.privacy(h,null,1);
                    JsonValue peer=FractionalClockNetworkSmoke.receipt(p,owner,Kind.RECLAIM_TRAP,rev);
                    check(peer!=null,"same actual two-seat release receipt");
                    for(JsonValue f:new JsonValue[]{cast,peer})for(JsonValue e:f.get("entities"))
                        if("Guardian".equals(e.getString("type","")))throw new AssertionError("original unseen respawn must not leak a Guardian in the cast frame");
                    // The authoritative native spawn itself is checked after
                    // server exit, not inferred from a successful input ack.
                    System.out.println("PASS actual authenticated GuardianTrap release clocks and private hidden native spawn seat="+seat);
                }
            }finally{
                server.close();auth.join(10000);check(!auth.isAlive(),"actual Guardian authority stopped");
                if(failure.get()!=null)throw new AssertionError("actual native Guardian authority",failure.get());
            }
        }
    }

    public static final class ReclaimTenguDartNetworkSmoke {
        private static JsonValue entity(JsonValue f,int id){
            for(JsonValue e:f.get("entities"))if(e.getInt("id")==id)return e;return null;
        }
        private static JsonValue poisonFrame(Remote r,int id,long rev,int before){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type",""))&&f.getLong("revision")>rev){
                JsonValue e=entity(f,id);
                if(e!=null&&e.getInt("hp")<before&&TowerCrocodileNetworkSmoke.buff(e,"Poison"))return f;
            }return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean stronger=Boolean.parseBoolean(args[1]),boss=args.length>2&&args[2].equals("boss");int[] proof=new int[4];
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-tengu-dart-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(boss?com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ReclaimTenguDartSmoke.bossSeed():123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    if(boss){proof[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ReclaimTenguDartSmoke.bossPrepare(r,seat,stronger);
                        proof[1]=r.party.heroes()[1-seat].id();com.shatteredpixel.shatteredpixeldungeon.actors.Char tengu=com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(proof[0]);proof[2]=tengu.id();proof[3]=tengu.HP;
                    }else{
                        proof[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ReclaimTenguDartSmoke.fixture(r,seat,stronger);
                        proof[1]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ReclaimTenguDartSmoke.rat(r,proof[0]);
                    }
                    ready.countDown();server.serve(r);
                }
            }catch(Throwable e){failure.set(e);server.close();ready.countDown();}},"native-tengu-dart-wire-authority");auth.start();
            try{
                check(ready.await(120,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual network fixture ready "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;FreemanStarterNetworkSmoke.due(a,b,seat);
                int c=proof[0],id=proof[1];
                if(boss){
                    ReclaimSpellNetworkSmoke.privacy(h,"capture",2);
                    long q=a.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->a.ack(q,true),a,b);
                    long t=b.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->b.ack(t,true)&&a.f().getBoolean("friendlyFire")&&b.f().getBoolean("friendlyFire"),a,b);
                }else{
                    ReclaimSpellNetworkSmoke.privacy(h,null,2);
                    ReclaimSpellNetworkSmoke.commit(a,b,seat,c-1,2);ReclaimSpellNetworkSmoke.privacy(h,"capture",2);
                }
                int before=entity(h.f(),id).getInt("hp");JsonValue launch=ReclaimSpellNetworkSmoke.commit(a,b,seat,c,1);long rev=launch.getLong("revision");
                JsonValue e=entity(launch,id);check(e!=null&&e.getInt("hp")==before&&!TowerCrocodileNetworkSmoke.buff(e,"Poison"),"wire launch before exact original VFX impact");
                await(()->poisonFrame(a,id,rev,before)!=null&&poisonFrame(b,id,rev,before)!=null,a,b);
                JsonValue fa=poisonFrame(a,id,rev,before),fb=poisonFrame(b,id,rev,before);FractionalClockNetworkSmoke.checkViews(fa,fb);
                check(entity(fa,id).getInt("hp")==entity(fb,id).getInt("hp"),"actual same native delayed damage/poison in both views");
                if(boss){for(JsonValue f:new JsonValue[]{fa,fb}){JsonValue t=entity(f,proof[2]);check(t!=null&&t.getInt("hp")==proof[3]&&!TowerCrocodileNetworkSmoke.buff(t,"Poison"),"actual native Tengu exemption through typed network release");}}
                else check(player(fa,1-seat).getInt("hp")==100,"untouched peer in actual ordinary floor");
                ReclaimSpellNetworkSmoke.privacy(h,null,1);
                for(JsonValue row:p.f().get("inventory"))check(!"ReclaimTrap".equals(row.getString("knownType","")),"no private stored spell on peer");
                System.out.println("PASS actual authenticated original Tengu dart seat="+seat+" stronger="+stronger+" boss="+boss);
                }
            }finally{server.close();auth.join(10000);check(!auth.isAlive(),"actual native Tengu dart authority stopped");if(failure.get()!=null)throw new AssertionError("actual Tengu dart authority",failure.get());}
        }
    }

    /** Actual dual authenticated native stair input resolves queued physical
     * loot or the exact original passive shatter in the shared authority. */
    public static final class ChasmDeliveryNetworkSmoke {
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String family=args[1];int[] stair=new int[1];java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-chasm-delivery-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    stair[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ChasmDeliverySmoke.networkStair(r,seat,family);
                    ready.countDown();server.serve(r);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ChasmDeliverySmoke.networkVerify(r,family);
                }
            }catch(Throwable e){failure.set(e);server.close();ready.countDown();}},"native-chasm-delivery-authority");auth.start();
            try{
                check(ready.await(120,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual physical queue fixture ready "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    check(a.f().getInt("depth")==1&&b.f().getInt("depth")==1,"actual both original D1");
                    int n0=a.f().get("inventory").size,n1=b.f().get("inventory").size;
                    UnblessedCustodyNetworkSmoke.travel(a,b,stair[0],2);FractionalClockNetworkSmoke.checkViews(a.f(),b.f());
                    check(a.f().get("inventory").size==n0&&b.f().get("inventory").size==n1,"no silently delivered private item");
                    System.out.println("PASS actual authenticated native Chasm transition seat="+seat+" family="+family);
                }
            }finally{server.close();auth.join(10000);check(!auth.isAlive(),"actual chasm delivery authority stopped");if(failure.get()!=null)throw new AssertionError("actual native chasm delivery authority",failure.get());}
        }
    }


    /** Actual two authenticated clients trigger the natural queued native
     * Honeypot arrival; it is shared floor custody, not either inventory. */
    public static final class ChasmHoneyNetworkSmoke {
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);int[] stair=new int[1];java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-honey-arrival-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.SLIMEGIRL:HeroClass.WARRIOR,seat==1?HeroClass.SLIMEGIRL:HeroClass.WARRIOR)){
                    stair[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ChasmHoneySmoke.networkStair(r,seat);
                    ready.countDown();server.serve(r);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ChasmHoneySmoke.networkVerify(r);
                }
            }catch(Throwable e){failure.set(e);server.close();ready.countDown();}},"native-honeypot-arrival-authority");auth.start();
            try{
                check(ready.await(120,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native pot queue fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    int n0=a.f().get("inventory").size,n1=b.f().get("inventory").size;
                    UnblessedCustodyNetworkSmoke.travel(a,b,stair[0],2);FractionalClockNetworkSmoke.checkViews(a.f(),b.f());
                    check(a.f().get("inventory").size==n0&&b.f().get("inventory").size==n1,"no private pot delivery or fabricated item");
                    System.out.println("PASS actual authenticated native Chasm Honeypot transition seat="+seat);
                }
            }finally{server.close();auth.join(10000);check(!auth.isAlive(),"native pot arrival authority stopped");if(failure.get()!=null)throw new AssertionError("native pot arrival authority",failure.get());}
        }
    }


    /** Actual two authenticated clients trigger queued natural seed arrival,
     * retaining shared original plant rather than personal inventory. */
    public static final class ChasmSeedNetworkSmoke {
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String family=args[1];int[] stair=new int[1];java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-seed-arrival-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    stair[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ChasmSeedSmoke.networkStair(r,family);
                    ready.countDown();server.serve(r);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ChasmSeedSmoke.networkVerify(r,family);
                }
            }catch(Throwable e){failure.set(e);server.close();ready.countDown();}},"native-seed-arrival-authority");auth.start();
            try{
                check(ready.await(120,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native seed queue fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    int n0=a.f().get("inventory").size,n1=b.f().get("inventory").size;
                    UnblessedCustodyNetworkSmoke.travel(a,b,stair[0],2);FractionalClockNetworkSmoke.checkViews(a.f(),b.f());
                    check(a.f().get("inventory").size==n0&&b.f().get("inventory").size==n1,"no private seed delivery or fabricated item");
                    System.out.println("PASS actual authenticated native Chasm Seed transition seat="+seat+" family="+family);
                }
            }finally{server.close();auth.join(10000);check(!auth.isAlive(),"native seed arrival authority stopped");if(failure.get()!=null)throw new AssertionError("native seed arrival authority",failure.get());}
        }
    }


    public static final class ChasmTypedBottleNetworkSmoke {
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String family=args[1];boolean mixed=Boolean.parseBoolean(args[2]);int[] stair=new int[1];java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-typed-bottle-arrival-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    stair[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ChasmTypedBottleSmoke.networkStair(r,seat,family,mixed);
                    ready.countDown();server.serve(r);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ChasmTypedBottleSmoke.verifyField(r,seat,family,mixed);
                }
            }catch(Throwable e){failure.set(e);server.close();ready.countDown();}},"native-typed-bottle-arrival-authority");auth.start();
            try{
                check(ready.await(120,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native typed bottle queue fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    int n0=a.f().get("inventory").size,n1=b.f().get("inventory").size;
                    UnblessedCustodyNetworkSmoke.travel(a,b,stair[0],2);FractionalClockNetworkSmoke.checkViews(a.f(),b.f());
                    check(a.f().get("inventory").size==n0&&b.f().get("inventory").size==n1,"no private typed bottle delivery or fabricated item");
                    System.out.println("PASS actual authenticated native Chasm Typed Bottle transition seat="+seat+" family="+family+" mixed="+mixed);
                }
            }finally{server.close();auth.join(10000);check(!auth.isAlive(),"native typed bottle arrival authority stopped");if(failure.get()!=null)throw new AssertionError("native typed bottle arrival authority",failure.get());}
        }
    }
    public static final class ReclaimedDisarmNetworkSmoke {
        private static JsonValue primary(Remote r){
            for(JsonValue item:r.f().get("inventory"))if(item.getInt("equippedSlot")==1)return item;
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean ff=Boolean.parseBoolean(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();int[] fixture=new int[1];
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-reclaimed-disarm-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    fixture[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ReclaimedDisarmSmoke.networkFixture(r,seat);
                    server.serve(r);
                }
            }catch(Throwable e){failure.set(e);server.close();}},"native-reclaimed-disarm-auth");auth.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;
                FreemanStarterNetworkSmoke.due(a,b,seat);int c=fixture[0];
                ReclaimSpellNetworkSmoke.privacy(h,null,2);
                int own=primary(h).getInt("handle"),peer=primary(p).getInt("handle");
                ReclaimSpellNetworkSmoke.commit(a,b,seat,c-1,2);
                ReclaimSpellNetworkSmoke.privacy(h,"capture",2);
                for(JsonValue row:p.f().get("inventory"))check(row.getString("reclaimTrapStoredName").isEmpty(),"no peer captured-trap disclosure");
                if(ff){
                    long q=a.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->a.ack(q,true),a,b);
                    check(!a.f().getBoolean("friendlyFire"),"one consent cannot enable FF");
                    long t=b.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                    await(()->b.ack(t,true)&&a.f().getBoolean("friendlyFire")&&b.f().getBoolean("friendlyFire"),a,b);
                }
                ReclaimSpellNetworkSmoke.commit(a,b,seat,c,1);
                ReclaimSpellNetworkSmoke.privacy(h,null,1);
                check(primary(h).getInt("handle")==own&&h.f().get("disarmClues").size==0,"caster weapon unchanged, no victim location leak");
                if(ff){
                    check(primary(p)==null&&p.f().get("disarmClues").size==1,"actual original victim loses weapon, receives its own dark-map clue");
                    for(JsonValue i:p.f().get("inventory"))check(i.getInt("handle")!=peer,"weapon moved out of inventory");
                }else check(primary(p).getInt("handle")==peer&&p.f().get("disarmClues").size==0,"actual FF-off victim retains primary weapon");
                System.out.println("PASS actual dual TCP reclaimed disarm seat="+seat+" FF="+ff);
            }finally{
                server.close();auth.join(10000);check(!auth.isAlive(),"actual disarm authority stopped");
                if(failure.get()!=null)throw new AssertionError("actual disarm authority",failure.get());
            }
        }
    }
    public static final class WarpingMemoryNetworkSmoke {
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean ff=Boolean.parseBoolean(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();int[][] fixture=new int[1][];
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-warping-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    fixture[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.WarpingMemorySmoke.networkFixture(r,seat);
                    server.serve(r);
                }
            }catch(Throwable e){failure.set(e);server.close();}},"native-warping-auth");auth.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;
                FreemanStarterNetworkSmoke.due(a,b,seat);int[] m=fixture[0];int c=m[0];
                for(Remote r:new Remote[]{a,b})for(int i=1;i<4;i++)check(r.f().get("terrain").getInt(m[i])>=0,"shared actual prewarp mark");
                ReclaimSpellNetworkSmoke.commit(a,b,seat,c-1,2);
                if(ff){
                    long q=a.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->a.ack(q,true),a,b);
                    long t=b.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                    await(()->b.ack(t,true)&&a.f().getBoolean("friendlyFire")&&b.f().getBoolean("friendlyFire"),a,b);
                }
                ReclaimSpellNetworkSmoke.commit(a,b,seat,c,1);
                ReclaimSpellNetworkSmoke.privacy(h,null,1);
                for(Remote r:new Remote[]{a,b}){
                    JsonValue f=r.f(),terrain=f.get("terrain");
                    check(terrain.getInt(m[1])>=0&&terrain.getInt(m[3])>=0,"unaffected partner's private contribution remains shared");
                    check((terrain.getInt(m[2])>=0)==(!ff||f.getString("teamFov").charAt(m[2])=='1'),"affected-only mark forgotten unless naturally relearned");
                    check((player(f,1-seat).getInt("cell")!=c)==ff&&player(f,seat).getInt("cell")==c-2,"same native teleport result on both sockets");
                }
                System.out.println("PASS actual dual TCP warping memory seat="+seat+" FF="+ff);
            }finally{
                server.close();auth.join(10000);check(!auth.isAlive(),"actual warping authority stopped");
                if(failure.get()!=null)throw new AssertionError("actual warping authority",failure.get());
            }
        }
    }


    /** Two real sessions step onto an actual native seed from the chasm,
     * then both receive the one original teleport action and final positions. */
    public static final class ChasmFadeleafNetworkSmoke {
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);int[] fixture=new int[2];
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fadeleaf-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    fixture[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ChasmFadeleafSmoke.networkPressureFixture(r,seat);
                    fixture[1]=r.party.heroes()[1-seat].pos;
                    ready.countDown();server.serve(r);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ChasmFadeleafSmoke.networkVerify(r,seat,fixture[0],fixture[1]);
                }
            }catch(Throwable e){failure.set(e);server.close();ready.countDown();}},"native-chasm-fadeleaf-authority");auth.start();
            try{
                check(ready.await(120,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual native Fadeleaf fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    Remote own=seat==0?a:b,peer=seat==0?b:a;
                    reachTurn(a,b,seat);FractionalClockNetworkSmoke.checkViews(a.f(),b.f());
                    int origin=player(own.f(),seat).getInt("cell"),id=player(own.f(),seat).getInt("id"),other=player(peer.f(),1-seat).getInt("cell");
                    int n0=a.f().get("inventory").size,n1=b.f().get("inventory").size;
                    long rev=own.f().getLong("revision"),seq=own.client.submit(Kind.CELL,fixture[0],0);
                    await(()->own.ack(seq,true)&&own.event(id,"CELL",rev)!=null&&peer.event(id,"CELL",rev)!=null,a,b);
                    await(()->stable(a,b),a,b);FractionalClockNetworkSmoke.checkViews(a.f(),b.f());
                    int pos=player(own.f(),seat).getInt("cell");
                    check(pos!=origin&&pos!=fixture[0]&&pos==player(peer.f(),seat).getInt("cell")
                            &&player(own.f(),1-seat).getInt("cell")==other&&player(peer.f(),1-seat).getInt("cell")==other
                            &&own.f().getInt("depth")==2&&peer.f().getInt("depth")==2
                            &&a.f().get("inventory").size==n0&&b.f().get("inventory").size==n1,
                            "actual both TCP final teleport positions and no fabricated private seed");
                    System.out.println("PASS actual authenticated native Chasm Fadeleaf CELL seat="+seat);
                }
            }finally{server.close();auth.join(10000);check(!auth.isAlive(),"native Fadeleaf authority stopped");if(failure.get()!=null)throw new AssertionError("native Fadeleaf authority",failure.get());}
        }
    }

    public static final class TransformationTrapNetworkSmoke {
        private static java.util.Map<Integer,Integer> tree(Remote r){
            java.util.Map<Integer,Integer> result=new java.util.TreeMap<>();
            for(JsonValue row:r.f().get("talents"))result.put(row.getInt("id"),row.getInt("rank"));
            return result;
        }
        private static void changed(java.util.Map<Integer,Integer> before,java.util.Map<Integer,Integer> after,boolean expected){
            int lost=0,gained=0,rank=-1,newRank=-1;
            for(int id:before.keySet())if(!after.containsKey(id)){lost++;rank=before.get(id);}
            else check(before.get(id).equals(after.get(id)),"independent unaffected talents");
            for(int id:after.keySet())if(!before.containsKey(id)){gained++;newRank=after.get(id);}
            check(lost==(expected?1:0)&&gained==lost&&rank==newRank,"actual private talent tree and intact rank on wire");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean ff=Boolean.parseBoolean(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();int[] fixture=new int[1];
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-transformation-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    fixture[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.TransformationTrapSmoke.networkFixture(r,seat);
                    server.serve(r);
                }
            }catch(Throwable e){failure.set(e);server.close();}},"native-transformation-auth");auth.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;
                FreemanStarterNetworkSmoke.due(a,b,seat);
                int c=fixture[0];java.util.Map<Integer,Integer> own=tree(h),peer=tree(p);
                ReclaimSpellNetworkSmoke.commit(a,b,seat,c-1,2);
                if(ff){
                    long q=a.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->a.ack(q,true),a,b);
                    long u=b.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                    await(()->b.ack(u,true)&&a.f().getBoolean("friendlyFire")&&b.f().getBoolean("friendlyFire"),a,b);
                }
                ReclaimSpellNetworkSmoke.commit(a,b,seat,c,1);
                ReclaimSpellNetworkSmoke.privacy(h,null,1);
                changed(own,tree(h),false);changed(peer,tree(p),ff);
                java.util.Map<Integer,Integer> finalPeer=tree(p);
                p.close();await(()->h.f()!=null&&h.f().getBoolean("paused"),h);
                int slot=1-seat;
                try(Remote joined=new Remote(server.port(),slot,slot==0?t0:t1)){
                    Remote x=seat==0?h:joined,y=seat==0?joined:h;
                    await(()->stable(x,y)&&joined.client.ready()&&h.client.ready(),x,y);
                    check(tree(joined).equals(finalPeer)&&tree(h).equals(own),"exact independent changed tree after authenticated reconnect");
                }
                System.out.println("PASS actual dual TCP transformation trap seat="+seat+" FF="+ff);
            }finally{
                server.close();auth.join(10000);check(!auth.isAlive(),"actual transformation authority stopped");
                if(failure.get()!=null)throw new AssertionError("actual transformation authority",failure.get());
            }
        }
    }


    /** Actual authenticated original crown cast into visible chasm and both
     * stair votes. Destination visibility is native; the server separately
     * verifies physical owner/fuse, not a leaked fog coordinate. */
    public static final class ChasmSpiderNetworkSmoke {
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);int[][] cells={null};
            Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-spider-chasm-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.CoopNinjaSmoke.seed(),
                        seat==0?HeroClass.NINJA:HeroClass.WARRIOR,seat==1?HeroClass.NINJA:HeroClass.WARRIOR)){
                    cells[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ChasmSpiderSmoke.prepare(r,seat,"wire");
                    ready.countDown();server.serve(r);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ChasmSpiderSmoke.inspect(r,seat,
                            com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar.Spider.class,null);
                }
            }catch(Throwable e){failure.set(e);server.close();ready.countDown();}},"native-spider-chasm-authority");auth.start();
            try{
                check(ready.await(120,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual original D20 crown and D21 chasm fixture "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote owner=seat==0?a:b,peer=seat==0?b:a;
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    int n0=a.f().get("inventory").size,n1=b.f().get("inventory").size;
                    reachTurn(a,b,1-seat);
                    long bad=peer.client.submit(Kind.TARGET_ARMOR_ABILITY,cells[0][0],0);
                    await(()->peer.rejected(bad)||peer.ack(bad,false),a,b);
                    reachTurn(a,b,seat);
                    check(owner.f().getInt("armorAbility")==2&&owner.f().getBoolean("armorActionAllowed")
                            &&peer.f().getInt("armorAbility")==0,"actual private owner crown choice");
                    int id=player(owner.f(),seat).getInt("id");long rev=owner.f().getLong("revision");
                    float expected=owner.f().getFloat("armorCharge")-owner.f().getFloat("armorChargeUse");
                    long seq=owner.client.submit(Kind.TARGET_ARMOR_ABILITY,cells[0][0],0);
                    await(()->owner.event(id,"TARGET_ARMOR_ABILITY",rev)!=null&&peer.event(id,"TARGET_ARMOR_ABILITY",rev)!=null,a,b);
                    boolean paid=false;
                    for(JsonValue frame:owner.packets)if("frame".equals(frame.getString("type"))
                            &&frame.get("event").getInt("actorId")==id&&frame.get("event").getLong("inputSequence")==seq
                            &&"TARGET_ARMOR_ABILITY".equals(frame.get("event").getString("kind","")))
                        paid|=Math.abs(frame.getFloat("armorCharge")-expected)<.01f;
                    check(paid,"actual original single crown cast cost via native input");
                    for(int i=0;;i++){
                        await(()->stable(a,b),a,b);
                        if(player(owner.f(),0).get("recoveryKind").isNull()&&player(owner.f(),1).get("recoveryKind").isNull())break;
                        check(i<20,"actual cast recovery before votes");
                        Remote due=a.f().getInt("dueSlot")==0?a:b;
                        long wait=due.client.submit(Kind.WAIT,-1,0);await(()->due.ack(wait,true),a,b);
                    }
                    UnblessedCustodyNetworkSmoke.travel(a,b,cells[0][1],22);
                    FractionalClockNetworkSmoke.checkViews(a.f(),b.f());
                    check(a.f().get("inventory").size==n0&&b.f().get("inventory").size==n1,
                            "no private inventory transfer or duplicate native conjured Spider");
                    System.out.println("PASS actual authenticated native Spider chasm cast and destination seat="+seat);
                }
            }finally{server.close();auth.join(10000);check(!auth.isAlive(),"native authority terminated");if(failure.get()!=null)throw new AssertionError("native Spider destination verification",failure.get());}
        }
    }
    public static final class ChasmAquaNetworkSmoke {
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String family=args[1];int[] stair=new int[1];java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-chasm-aqua-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    stair[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ChasmAquaSmoke.prepare(r,seat,family);
                    ready.countDown();server.serve(r);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ChasmAquaSmoke.verify(r,seat,family);
                }
            }catch(Throwable e){failure.set(e);server.close();ready.countDown();}},"native-chasm-aqua-authority");auth.start();
            try{
                check(ready.await(120,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual physical queue fixture ready "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    check(a.f().getInt("depth")==1&&b.f().getInt("depth")==1,"actual both original D1");
                    int n0=a.f().get("inventory").size,n1=b.f().get("inventory").size;
                    UnblessedCustodyNetworkSmoke.travel(a,b,stair[0],2);FractionalClockNetworkSmoke.checkViews(a.f(),b.f());
                    check(a.f().get("inventory").size==n0&&b.f().get("inventory").size==n1,"no silently delivered private item");
                    System.out.println("PASS actual authenticated native Aqua transition seat="+seat+" family="+family);
                }
            }finally{server.close();auth.join(10000);check(!auth.isAlive(),"actual chasm delivery authority stopped");if(failure.get()!=null)throw new AssertionError("actual native chasm delivery authority",failure.get());}
        }
    }


    public static final class ChasmSnapNetworkSmoke {
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String family=args[1];int[] stair=new int[1];java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();Thread auth=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-chasm-snap-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    stair[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ChasmSnapSmoke.prepare(r,seat,family);
                    ready.countDown();server.serve(r);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.ChasmSnapSmoke.verify(r,seat,family);
                }
            }catch(Throwable e){failure.set(e);server.close();ready.countDown();}},"native-chasm-snap-authority");auth.start();
            try{
                check(ready.await(120,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual physical queue fixture ready "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    check(a.f().getInt("depth")==1&&b.f().getInt("depth")==1,"actual both original D1");
                    int n0=a.f().get("inventory").size,n1=b.f().get("inventory").size;
                    UnblessedCustodyNetworkSmoke.travel(a,b,stair[0],2);FractionalClockNetworkSmoke.checkViews(a.f(),b.f());
                    check(a.f().get("inventory").size==n0&&b.f().get("inventory").size==n1,"no silently delivered private item");
                    System.out.println("PASS actual authenticated native SnapFreeze transition seat="+seat+" family="+family);
                }
            }finally{server.close();auth.join(10000);check(!auth.isAlive(),"actual chasm delivery authority stopped");if(failure.get()!=null)throw new AssertionError("actual native chasm delivery authority",failure.get());}
        }
    }


}
