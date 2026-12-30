package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWondrousWeaponSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.watabou.utils.Bundle;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Two real sockets, actual ordinary weapon attack and custody, no Crown action. */
public final class CoopWondrousWeaponNetworkSmoke {
    static JsonValue inv(JsonValue f,int handle){
        for(JsonValue item:f.get("inventory"))if(item.getInt("handle")==handle)return item;
        return null;
    }
    static JsonValue primary(JsonValue f){
        for(JsonValue item:f.get("inventory"))if(item.getInt("equippedSlot")==1)return item;
        return null;
    }
    static JsonValue heap(JsonValue f,int cell){
        for(JsonValue row:f.get("heaps"))if(row.getInt("cell")==cell)return row;
        return null;
    }
    static JsonValue entity(JsonValue f,int id){
        for(JsonValue row:f.get("entities"))if(row.getInt("id")==id)return row;
        throw new AssertionError("missing public target");
    }
    static long action(Remote a,Remote b,int seat,Kind kind,int target,int amount)throws Exception{
        CoopMissileNetworkSmoke.due(a,b,seat);
        Remote h=seat==0?a:b,p=seat==0?b:a;
        int actor=player(h.f(),seat).getInt("id");
        long rev=h.f().getLong("revision"),seq=h.client.submit(kind,target,amount);
        await(()->h.event(actor,kind.name(),rev)!=null&&p.event(actor,kind.name(),rev)!=null,a,b);
        JsonValue he=h.event(actor,kind.name(),rev),pe=p.event(actor,kind.name(),rev);
        check(he.getLong("actionId")==pe.getLong("actionId")&&he.getLong("inputSequence")==seq
                &&pe.getLong("inputSequence")==-1,"same native public action plus private input sequence");
        return he.getLong("actionId");
    }
    static JsonValue actionFrame(Remote h,long id){return CoopDuelistNetworkSmoke.FeintNetworkSmoke.actionFrame(h,id);}
    static boolean buff(JsonValue e,String name){return CoopDuelistNetworkSmoke.FeintNetworkSmoke.buff(e,name);}
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String kind=args[1];
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        CountDownLatch ready=new CountDownLatch(1);AtomicReference<Throwable> failure=new AtomicReference<>();
        AtomicReference<Bundle> recorded=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("wondrous-weapon-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                    Bundle proof=CoopWondrousWeaponSmoke.fixture(r,seat,kind,false);
                    // Live-only controlled distinction; native randomMode is
                    // not a persisted setting. Either real caster can own
                    // the alternate native physical pool independent of peer.
                    r.party.heroes()[seat].randomMode=seat==1;
                    r.party.heroes()[1-seat].randomMode=seat==0;
                    CoopWondrousWeaponSmoke.seed(r,seat,kind,proof,16);
                    recorded.set(proof);ready.countDown();server.serve(r);
                }
            }catch(Throwable t){failure.set(t);server.close();}finally{ready.countDown();}
        },"native-wondrous-weapon-authority");
        authority.start();
        try{
            check(ready.await(60,TimeUnit.SECONDS)&&failure.get()==null,"real authority physical fixture ready "+failure.get());
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;
                CoopMissileNetworkSmoke.due(a,b,seat);
                Bundle proof=recorded.get();int target=proof.getInt("a"),cell=proof.getInt("hPos");
                int old=primary(h.f()).getInt("handle"),peerGear=primary(p.f()).getInt("handle");
                long id=action(a,b,seat,Kind.ATTACK,target,0);
                JsonValue hf=actionFrame(h,id),pf=actionFrame(p,id);
                long fizzle=kind.equals("UnsafeExplosion")||kind.equals("NegativeInterFloorEarlier")?1L:0L;
                check(hf.getLong("wondrousWeaponFizzleSerial")==fizzle&&pf.getLong("wondrousWeaponFizzleSerial")==0L,
                        "native cancellation notice uniquely visible to actual controlling socket");
                JsonValue bad=new com.badlogic.gdx.utils.JsonReader().parse(CoopNativeProtocol.encode(hf));
                bad.remove("wondrousWeaponFizzleSerial");bad.addChild("wondrousWeaponFizzleSerial",new JsonValue(-1L));
                boolean rejected=false;
                try{CoopNativeClient.validateFrame(bad,seat);}catch(IllegalArgumentException expected){rejected=true;}
                check(rejected,"malformed private cancellation serial rejected");

                // Same-floor teleport can legitimately remove the struck Rat
                // from the caster's sight; the stationary peer sees its hit.
                boolean local=kind.contains("InterFloor")&&!kind.endsWith("Earlier");
                check(entity(pf,target).getInt("hp")<500&&(local||entity(hf,target).getInt("hp")==entity(pf,target).getInt("hp"))
                        &&player(hf,1-seat).getInt("hp")==100&&player(pf,1-seat).getInt("hp")==100
                        &&primary(pf).getInt("handle")==peerGear,"both sockets actual physical hit and unaffected peer");
                if(CoopWondrousWeaponSmoke.transformed(kind)){
                    check(primary(hf)==null&&inv(hf,old)==null,"old physical unit cannot be used");
                    int image=proof.getBundle("reward").getInt("rewardImage");
                    JsonValue hh=heap(hf,cell),ph=heap(pf,cell);
                    check(hh!=null&&ph!=null&&hh.getInt("image")==image&&ph.getInt("image")==image
                            &&hh.getInt("itemQuantity")==1&&ph.getInt("itemQuantity")==1&&ph.getInt("pickupSlotMask")==3,
                            "both sockets see exactly one native replacement with shared pickup right");
                    CoopMissileNetworkSmoke.due(a,b,seat);
                    long stale=h.client.submit(Kind.DROP_ITEM,old,1);
                    await(()->h.ack(stale,false)||h.rejected(stale),a,b);
                    action(a,b,seat,Kind.CELL,cell-1,0);
                    long step=action(a,b,1-seat,Kind.CELL,cell,0);
                    check(player(actionFrame(p,step),1-seat).getInt("cell")==cell,"peer actually reaches replacement cell");
                    CoopMissileNetworkSmoke.due(a,b,1-seat);
                    int replacement=heap(p.f(),cell).getInt("itemHandle");
                    long pickup=action(a,b,1-seat,Kind.PICKUP_ITEM,replacement,0);
                    JsonValue picked=actionFrame(p,pickup);
                    check(heap(picked,cell)==null&&heap(actionFrame(h,pickup),cell)==null,"one exact ground unit removed on both frames");
                    int found=0;
                    for(JsonValue item:picked.get("inventory"))if(item.getInt("image")==image&&item.getBoolean("curseKnown")&&item.getBoolean("cursed"))found++;
                    check(found==1&&primary(actionFrame(h,pickup))==null,"actual peer receives sole cursed native replacement");
                }else{
                    check(primary(hf).getInt("handle")==old&&primary(hf).getBoolean("cursed"),"unsafe/safe proc never silently uncurses physical weapon");
                    if(kind.equals("ExplosionDown"))check(player(hf,seat).getString("life").equals("DOWNED")&&player(pf,seat).getString("life").equals("DOWNED"),
                            "actual shared down from ordinary physical proc");
                    if(kind.contains("Nova"))check(buff(player(hf,seat),"SuperNovaTracker")&&buff(player(pf,seat),"SuperNovaTracker")
                            &&!buff(player(hf,1-seat),"SuperNovaTracker"),"actual physical Nova armed, both projections");
                    if(kind.contains("Gravity"))check(buff(player(hf,seat),"GravityChaosTracker")&&buff(player(pf,seat),"GravityChaosTracker")
                            &&!buff(player(hf,1-seat),"GravityChaosTracker"),"actual physical Gravity armed, both projections");
                    if(kind.equals("Petrify"))check(buff(player(hf,seat),"TimeStasis")&&buff(player(pf,seat),"TimeStasis")
                            &&!buff(player(hf,1-seat),"TimeStasis"),"actual physical Petrify owner status");
                    if(kind.contains("InterFloor"))check(hf.getInt("depth")== (local?1:2)&&pf.getInt("depth")==hf.getInt("depth")
                            &&(player(hf,seat).getInt("cell")!=cell)==local,
                            "physical same-floor native relocation; true earlier-floor selection cancelled");
                    if(kind.equals("PositiveHex"))check(buff(entity(hf,target),"Hex")&&buff(entity(pf,target),"Hex"),"actual native Hex on both");
                    if(kind.equals("PositiveHealth"))check(player(hf,seat).getInt("hp")==61&&player(pf,seat).getInt("hp")==61,"real positive personal heal on both");
                    if(kind.equals("Explosion"))check(player(hf,seat).getInt("hp")<60&&player(hf,seat).getInt("hp")==player(pf,seat).getInt("hp"),"real owner blast on both");
                    if(kind.equals("UnsafeExplosion"))check(player(hf,seat).getInt("hp")==60&&heap(hf,proof.getInt("c")+1)!=null&&heap(pf,proof.getInt("c")+1)!=null,"selected unsafe blast cancelled with no dropped potion destroyed");
                    if(kind.equals("PositiveMetamorph"))check(hf.getString("pendingScrollType").equals("WondrousMetamorphSource")&&hf.getInt("pendingScrollToken")>0
                            &&pf.getInt("pendingScrollToken")==0&&pf.get("metamorphChoices").size==0,"actual private native metamorph selector");
                }
            }
        }finally{server.close();authority.join(15000);check(!authority.isAlive()&&failure.get()==null,"authority stopped "+failure.get());}
        System.out.println("PASS real TCP native physical Wondrous seat="+seat+" "+kind);
    }
}
