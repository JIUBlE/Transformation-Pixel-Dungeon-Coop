package com.shatteredpixel.shatteredpixeldungeon.services.coop;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWondrousReturnSmoke;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;

/** Two TCP clients; actual casting and consent use authority packets. */
public final class CoopWondrousReturnNetworkSmoke {
    static boolean shared(Remote a,Remote b){
        return stable(a,b)&&a.f().getString("stream").equals(b.f().getString("stream"))
                &&a.f().getLong("floorGeneration")==b.f().getLong("floorGeneration");
    }
    static void bad(JsonValue source,int slot,String field,JsonValue value){
        JsonValue copy=new JsonReader().parse(CoopNativeProtocol.encode(source));
        copy.remove(field);copy.addChild(field,value);
        boolean rejected=false;
        try{CoopNativeClient.validateFrame(copy,slot);}catch(IllegalArgumentException expected){rejected=true;}
        check(rejected,"reject malformed earlier-floor field "+field);
    }
    static void reject(Remote a,Remote b,Kind kind,int token,int amount)throws Exception{
        long seq=a.client.submit(kind,token,amount);check(seq>=0,"unauthorized request transmitted");
        await(()->a.ack(seq,false)||a.rejected(seq),a,b);
    }
    static int offer(Remote a,Remote b,int owner,int target)throws Exception{
        await(()->shared(a,b)&&a.f().getInt("wondrousReturnToken")>0&&a.f().getInt("wondrousReturnToken")==b.f().getInt("wondrousReturnToken"),a,b);
        int token=a.f().getInt("wondrousReturnToken");
        for(Remote r:new Remote[]{a,b}){
            JsonValue f=r.f();int s=r.client.slot();
            check(f.getInt("wondrousReturnOwnerSlot")==owner&&f.getInt("wondrousReturnTargetDepth")==target
                    &&f.getFloat("wondrousReturnRemaining")>0&&f.getFloat("wondrousReturnRemaining")<=6
                    &&"NONE".equals(f.getString("wondrousReturnResolution")),"same real offer");
            bad(f,s,"wondrousReturnOwnerSlot",new JsonValue(2L));
            bad(f,s,"wondrousReturnTargetDepth",new JsonValue((long)f.getInt("depth")));
            bad(f,s,"wondrousReturnRemaining",new JsonValue(7L));
            bad(f,s,"wondrousReturnToken",new JsonValue(0L));
        }
        return token;
    }
    static void result(Remote a,Remote b,int owner,int target,int source,long gen,int token,String expected,long seq,String stream)throws Exception{
        await(()->shared(a,b)&&a.f().getInt("wondrousReturnResolvedToken")==token
                &&b.f().getInt("wondrousReturnResolvedToken")==token,a,b);
        for(Remote r:new Remote[]{a,b}){
            JsonValue f=r.f();int s=r.client.slot();
            check(f.getInt("wondrousReturnToken")==0&&expected.equals(f.getString("wondrousReturnResolution"))
                    &&f.getInt("wondrousReturnResolvedOwnerSlot")==owner
                    &&f.getInt("wondrousReturnResolvedTargetDepth")==target
                    &&f.getInt("wondrousReturnResolvedSourceDepth")==source
                    &&f.getLong("wondrousReturnResolvedSourceGeneration")==gen
                    &&f.getInt("wondrousReturnResolvedDecisionSlot")==a.client.slot()
                    &&f.getLong("wondrousReturnResolvedDecisionSequence")== (r==a?seq:-1),
                    "durable shared resolution, private deciding sequence");
            if("RETURNED".equals(expected))check(f.getInt("depth")==target&&f.getLong("floorGeneration")==gen+1
                    &&!stream.equals(f.getString("stream")),"real prior floor, new stream");
            else check(f.getInt("depth")==source&&f.getLong("floorGeneration")==gen
                    &&stream.equals(f.getString("stream")),"decline retains original floor");
            bad(f,s,"wondrousReturnResolvedTargetDepth",new JsonValue((long)source));
            bad(f,s,"wondrousReturnResolution",new JsonValue("NONE"));
            bad(f,s,"wondrousReturnResolvedDecisionSequence",new JsonValue(r==a?-1:seq));
        }
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]),target=Integer.parseInt(args[1]);String mode=args[2];
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        CountDownLatch ready=new CountDownLatch(1);AtomicReference<Throwable> failure=new AtomicReference<>();
        AtomicReference<Integer> cell=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-wondrous-return-tcp-"),"0.3.2fix1",1006);
                CoopWondrousReturnSmoke.Fixture fixture=CoopWondrousReturnSmoke.fixture(seat,target);
                try(CoopGeneratedRun r=fixture.run){cell.set(fixture.castCell);ready.countDown();server.serve(r);}
            }catch(Throwable t){failure.set(t);server.close();}
            finally{ready.countDown();}
        },"native-wondrous-return-authority");authority.start();
        try{
            check(ready.await(60,TimeUnit.SECONDS)&&failure.get()==null,"real prior floor fixture "+failure.get());
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote caster=seat==0?a:b,other=seat==0?b:a;
                reachTurn(a,b,seat);JsonValue before=caster.f();
                String stream=before.getString("stream");long gen=before.getLong("floorGeneration");
                int depth=before.getInt("depth"),id=player(before,seat).getInt("id");
                float charge=before.getFloat("armorCharge");
                check(caster.client.submit(Kind.TARGET_ARMOR_ABILITY,cell.get(),0)>=0,"actual cast transmitted");
                int token=offer(a,b,seat,target);
                check(depth>target&&caster.f().getFloat("armorCharge")<charge
                        &&caster.event(id,"TARGET_ARMOR_ABILITY",before.getLong("revision"))!=null,"actual paid native cast before consent");
                reject(caster,other,Kind.WONDROUS_RETURN_AGREE,token,0);
                reject(other,caster,Kind.WONDROUS_RETURN_AGREE,token+1,0);
                reject(other,caster,Kind.WONDROUS_RETURN_DECLINE,token,1);
                check(offer(a,b,seat,target)==token,"invalid inputs cannot mutate offer");
                if("reconnect".equals(mode)){
                    other.close();await(()->caster.f().getBoolean("paused"),caster);
                    try(Remote back=new Remote(server.port(),1-seat,seat==0?t1:t0)){
                        check(offer(caster,back,seat,target)==token,"authenticated reconnect retains paid offer");
                        long seq=back.client.submit(Kind.WONDROUS_RETURN_AGREE,token,0);
                        result(back,caster,seat,target,depth,gen,token,"RETURNED",seq,stream);
                        reject(back,caster,Kind.WONDROUS_RETURN_AGREE,token,0);
                    }
                }else{
                    Remote decider="owner-decline".equals(mode)?caster:other,peer=decider==caster?other:caster;
                    boolean accept="agree".equals(mode);
                    long seq=decider.client.submit(accept?Kind.WONDROUS_RETURN_AGREE:Kind.WONDROUS_RETURN_DECLINE,token,0);
                    result(decider,peer,seat,target,depth,gen,token,accept?"RETURNED":"DECLINED",seq,stream);
                    reject(decider,peer,Kind.WONDROUS_RETURN_AGREE,token,0);
                }
            }
        }finally{server.close();authority.join(15000);}
        check(!authority.isAlive()&&failure.get()==null,"authority stopped cleanly "+failure.get());
        System.out.println("PASS actual TCP earlier-floor "+mode+" owner "+seat+" target "+target);
    }
}
