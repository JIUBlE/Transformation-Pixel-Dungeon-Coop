package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.towers.TowerChaosController;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;

/** Actual dual TCP and validated native frames for the isolated CHAOS/Fury diagnostics. */
public final class CoopTowerSpecialNetworkSmoke {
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
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fury-wire-"),"0.3.2fix1",1006);
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFurySmoke.prepare(seat);
                    aim.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFurySmoke.aim);
                    com.watabou.utils.Random.restoreCoopBase(seed);
                    java.lang.reflect.Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(Level.class,CoopParty.class);
                    ctor.setAccessible(true);
                    try(CoopGeneratedRun run=ctor.newInstance(Dungeon.level,
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFurySmoke.party)){server.serve(run);}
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
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopTowerSpecialSmoke.TowerFurySmoke.party)){server.serve(run);}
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
                        &&!buff(player(x,1-seat),"Ooze")&&!buff(player(y,1-seat),"Ooze"),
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

}
