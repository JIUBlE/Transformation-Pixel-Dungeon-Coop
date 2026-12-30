package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;

/** Actual dual TCP and validated native frames for the isolated CHAOS/Fury diagnostics. */
public final class CoopTowerSpecialNetworkSmoke {
    private static boolean hazard(JsonValue frame,int cell,int bit){
        JsonValue cells=frame.get("hazards");
        for(int i=0;i<cells.size;i+=2)if(cells.getInt(i)==cell&&(cells.getInt(i+1)&bit)!=0)return true;
        return false;
    }
    static boolean buff(JsonValue hero,String id){
        for(JsonValue b:hero.get("buffs"))if(id.equals(b.asString()))return true;
        return false;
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
                    &&buff(player(f,0),"ChaosShield")&&buff(player(f,1),"ChaosShield"))return f;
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
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerChaosSmoke.generation(TowerChaosController.Event.FORESIGHT);
                    targets.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerChaosSmoke.targets.clone());
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);
                    ctor.setAccessible(true);
                    try(CoopGeneratedRun run=ctor.newInstance(com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerChaosSmoke.tower,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerChaosSmoke.party)){server.serve(run);}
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
                        &&buff(player(x,0),"GreaterHaste")&&buff(player(x,1),"GreaterHaste")
                        &&buff(player(y,0),"GreaterHaste")&&buff(player(y,1),"GreaterHaste"),
                        "real shared native reward at exact accelerated 49.5 turns, independently projected both recipients");
                System.out.println("PASS two authenticated physical casts, foreign denial, original energy forecast, native reward t49.5 first seat="+first);
            }finally{
                server.close();authority.join(10000);check(!authority.isAlive(),"real chaos authority stopped");
                if(failure.get()!=null)throw new AssertionError("native chaos authority failed",failure.get());
            }
        }
    }
    // Fury fixture preparation advances the original scheduler by 50 turns
    // before the transport may be tested. Bound that setup separately from
    // the unchanged 12-second network-frame assertions.
    private static void awaitFuryFixture(CountDownLatch ready,AtomicReference<Throwable> failure)throws InterruptedException{
        boolean prepared=ready.await(60,TimeUnit.SECONDS);
        if(failure.get()!=null)throw new AssertionError("native Fury authority setup failed",failure.get());
        check(prepared,"native Fury authority fixture not ready within 60 seconds");
    }

    private static void finishFuryAuthority(CoopNativeServer server,Thread authority,
                                            AtomicReference<Throwable> failure,Throwable primary)throws InterruptedException{
        server.close();
        authority.join(10000);
        Throwable cause=failure.get();
        if(primary!=null){
            // Preserve the first client/fixture failure rather than replacing
            // it with a late shutdown/serve failure from the authority.
            if(cause!=null&&cause!=primary&&cause!=primary.getCause())primary.addSuppressed(cause);
            if(authority.isAlive())primary.addSuppressed(new AssertionError("native Fury authority did not stop"));
        }else{
            if(cause!=null)throw new AssertionError("native Fury authority failure",cause);
            check(!authority.isAlive(),"native Fury authority stopped");
        }
    }

    public static final class TowerFuryNetworkSmoke {
        private static JsonValue reward(Remote r){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))
                    &&buff(player(f,0),"Invulnerability")
                    &&buff(player(f,1),"Invulnerability")
                    &&buff(player(f,0),"Bless")
                    &&buff(player(f,1),"Bless"))return f;
            return null;
        }
        public static void main(String[] args)throws Exception {
            int seat=Integer.parseInt(args[0]);long seed=Long.parseLong(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.atomic.AtomicInteger aim=new java.util.concurrent.atomic.AtomicInteger(-1);
            CountDownLatch ready=new CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fury-wire-"),"0.3.2fix1",1006);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFurySmoke.prepare(seat);
                    aim.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFurySmoke.aim);
                    com.watabou.utils.Random.restoreCoopBase(seed);
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);
                    ctor.setAccessible(true);
                    try(CoopGeneratedRun run=ctor.newInstance(Dungeon.level,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFurySmoke.party)){ready.countDown();server.serve(run);}
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"native-fury-authority");authority.start();
            Throwable primary=null;
            try{
                awaitFuryFixture(ready,failure);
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
                }
            }catch(Exception|Error first){primary=first;throw first;}
            finally{finishFuryAuthority(server,authority,failure,primary);}
        }
    }

    public static final class TowerFuryExtraNetworkSmoke {
        private static JsonValue effectFrame(Remote r,int seat,String effect,int from,long after){
            for(JsonValue frame:r.packets)if("frame".equals(frame.getString("type"))&&frame.getLong("revision")>after){
                JsonValue p=player(frame,seat);
                if(effect.equals("SelfOoze")?buff(p,"Ooze"):p.getInt("cell")!=from)return frame;
            }
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String effect=args[1];
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.atomic.AtomicInteger aim=new java.util.concurrent.atomic.AtomicInteger(-1);
            CountDownLatch ready=new CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fury-extra-wire-"),"0.3.2fix1",1006);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFurySmoke.prepare(seat);
                    aim.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFurySmoke.aim);
                    long seed=com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFuryExtraSmoke.wireSeed(effect,false);
                    com.watabou.utils.Random.restoreCoopBase(seed);
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);
                    ctor.setAccessible(true);
                    try(CoopGeneratedRun run=ctor.newInstance(Dungeon.level,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFurySmoke.party)){ready.countDown();server.serve(run);}
                }catch(Throwable t){failure.set(t);ready.countDown();server.close();}
            },"native-fury-extra-authority");authority.start();
            Throwable primary=null;
            try{
                awaitFuryFixture(ready,failure);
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
                            &&!buff(player(x,1-seat),"Ooze")&&!buff(player(y,1-seat),"Ooze"),
                            "real same event revision, shared actual due time, both perspectives and unaffected peer");
                    await(()->stable(a,b),a,b);
                    check(TowerChaosNetworkSmoke.wand(own).getInt("wandCharges")==charge-1
                            &&TowerChaosNetworkSmoke.wand(peer).getInt("wandCharges")==otherCharge,"native deferred effect does not consume another charge or peer charge");
                    System.out.println("PASS real dual TCP native "+effect+" caster seat="+seat+" same world event and actual perspective");
                }
            }catch(Exception|Error first){primary=first;throw first;}
            finally{finishFuryAuthority(server,authority,failure,primary);}
        }
    }


    /** Real independent authenticated socket custody of native physical Tower
     * potions; public capabilities never reveal hidden healing identity. */
    public static final class TowerPotionCustodyNetworkSmoke {
        private static JsonValue heap(Remote r,int cell){
            for(JsonValue row:r.f().get("heaps"))if(row.getInt("cell")==cell)return row;
            return null;
        }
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
        private static JsonValue potion(Remote r,int image){
            for(JsonValue row:r.f().get("inventory"))if(row.getInt("image")==image&&row.getString("category","").equals("Potion"))return row;
            // Category names are implementation metadata; image+stack are
            // sufficient to identify the actual unknown public potion row.
            for(JsonValue row:r.f().get("inventory"))if(row.getInt("image")==image&&row.getInt("quantity")>1)return row;
            throw new AssertionError("missing actual private native potion stack");
        }
        private static void perform(Remote a,Remote b,int seat,Kind kind,int handle,int qty,boolean accept)throws Exception{
            due(a,b,seat);Remote owner=seat==0?a:b,peer=seat==0?b:a;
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
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerPotionCustodySmoke.networkFixture(seat);
                    cell.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerPotionCustodySmoke.groundCell);
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);
                    ctor.setAccessible(true);
                    try(CoopGeneratedRun run=ctor.newInstance(Dungeon.level,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerPotionCustodySmoke.party)){server.serve(run);}
                }catch(Throwable t){failure.set(t);server.close();}
            },"native-tower-potion-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote own=seat==0?a:b,other=seat==0?b:a;
                due(a,b,seat);
                JsonValue heap=heap(own,cell.get());check(heap!=null,"actual shared ground heap");
                int image=heap.getInt("image"),handle=heap.getInt("itemHandle"),mask=heap.getInt("pickupSlotMask");
                JsonValue privateOwn=potion(own,image),privateOther=potion(other,image);
                check(heap.getInt("itemQuantity")==5&&mask==3&&privateOwn.getInt("quantity")==11
                        &&privateOther.getInt("quantity")==7&&privateOwn.getInt("handle")!=privateOther.getInt("handle"),
                        "actual independent private stock and same ordinary eligibility");
                check(privateOwn.get("knownType")==null||privateOwn.get("knownType").isNull(),
                        "no identity of controlled unknown healing potion exposed");
                perform(a,b,seat,Kind.PICKUP_ITEM,handle,0,true);
                JsonValue remainder=heap(own,cell.get());
                check(remainder!=null&&remainder.getInt("itemQuantity")==3&&remainder.getInt("itemHandle")!=handle
                        &&remainder.getInt("pickupSlotMask")==mask&&potion(own,image).getInt("quantity")==13
                        &&potion(other,image).getInt("quantity")==7,
                        "wire sees exact two-unit transfer, fresh remainder handle, unchanged unidentified capability");
                int next=remainder.getInt("itemHandle");
                perform(a,b,seat,Kind.PICKUP_ITEM,handle,0,false);
                perform(a,b,seat,Kind.PICKUP_ITEM,next,0,false);
                perform(a,b,1-seat,Kind.DROP_ITEM,potion(own,image).getInt("handle"),1,false);
                check(potion(own,image).getInt("quantity")==13&&heap(own,cell.get()).getInt("itemQuantity")==3,
                        "replay/full cap/wrong owner leaves exact stock");
                perform(a,b,seat,Kind.DROP_ITEM,potion(own,image).getInt("handle"),1,true);
                check(potion(own,image).getInt("quantity")==12&&potion(other,image).getInt("quantity")==7
                        &&heap(own,cell.get()).getInt("itemQuantity")==4,
                        "actual native physical drop in own floor cell, no lost/duplicated quantity");
                System.out.println("PASS dual authenticated TCP native partial pickup, unknown-safe mask, stale/full cap and private wrong-owner drop seat="+seat);
            }finally{server.close();authority.join(10000);check(!authority.isAlive(),"actual Tower potion authority stopped");
                if(failure.get()!=null)throw new AssertionError("native Tower potion authority failure",failure.get());}
        }
    }


    public static final class TowerFuryBurnFreezeNetworkSmoke {
        private static JsonValue ice(Remote r,int slot,long after){
            for(JsonValue f:r.packets)
                if("frame".equals(f.getString("type"))&&f.getLong("revision")>after&&buff(player(f,slot),"Frost"))return f;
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
                    long seed=com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFuryBurnFreezeSmoke.networkFixture(seat);
                    aim.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFurySmoke.aim);
                    com.watabou.utils.Random.restoreCoopBase(seed);
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);
                    ctor.setAccessible(true);
                    try(CoopGeneratedRun run=ctor.newInstance(Dungeon.level,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFurySmoke.party)){ready.countDown();server.serve(run);}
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
                        &&!buff(player(x,1-seat),"Frost")&&!buff(player(y,1-seat),"Frost"),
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
                    &&buff(player(f,slot),"Frost")
                    &&!hazard(f,center,4))return f;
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
                    long seed=com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFuryPuritySmoke.networkFixture(seat);
                    proof[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFuryPuritySmoke.center;
                    proof[1]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFuryPuritySmoke.potionImage;
                    proof[2]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFurySmoke.aim;
                    com.watabou.utils.Random.restoreCoopBase(seed);
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);ctor.setAccessible(true);
                    try(CoopGeneratedRun run=ctor.newInstance(Dungeon.level,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFurySmoke.party)){ready.countDown();server.serve(run);}
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            },"native-fury-purity-auth");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual controlled native hazard fixture ready");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);Remote own=seat==0?a:b,peer=seat==0?b:a;
                    JsonValue held=bottle(own.f(),proof[1]);
                    check(held!=null&&held.getInt("quantity")==2&&(held.get("knownType")==null||held.get("knownType").isNull())
                            &&hazard(own.f(),proof[0],4),"actual unknown physical bottle and visible original toxic gas");
                    boolean peerVisible=peer.f().getString("renderFov").charAt(proof[0])=='1';
                    check(hazard(peer.f(),proof[0],4)==peerVisible,"native personal visibility boundary before clearance");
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
                    &&buff(player(f,slot),"Frost")
                    &&hazard(f,center,bit)==(f.getString("renderFov").charAt(center)=='1'))return f;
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
                    long seed=com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFuryGasSmoke.networkFixture(seat,bottleName);
                    proof[0]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFuryGasSmoke.center;
                    proof[1]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFuryGasSmoke.potionImage;
                    proof[2]=com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFurySmoke.aim;
                    com.watabou.utils.Random.restoreCoopBase(seed);
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);ctor.setAccessible(true);
                    try(CoopGeneratedRun run=ctor.newInstance(Dungeon.level,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFurySmoke.party)){ready.countDown();server.serve(run);}
                }catch(Throwable e){failure.set(e);ready.countDown();server.close();}
            },"native-fury-gas-auth");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual controlled native hazard fixture ready");
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);Remote own=seat==0?a:b,peer=seat==0?b:a;
                    JsonValue held=bottle(own.f(),proof[1]);
                    check(held!=null&&held.getInt("quantity")==2&&(held.get("knownType")==null||held.get("knownType").isNull())
                            &&!hazard(own.f(),proof[0],bit),"actual unknown physical bottle and no original gas before shatter");
                    check(!hazard(peer.f(),proof[0],bit),"no preexisting gas in controlled footprint");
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

}
