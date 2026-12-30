package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWondrousMetamorphSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

public final class CoopWondrousMetamorphNetworkSmoke {
    static void due(Remote h,Remote p,int seat)throws Exception{
        CoopMissileNetworkSmoke.due(seat==0?h:p,seat==0?p:h,seat);
    }
    static void stablePair(Remote h,Remote p)throws Exception{await(()->stable(h,p),h,p);}
    static int token(Remote h,Remote p,String kind){
        check(h.f().getString("pendingScrollType").equals("WondrousMetamorph"+kind)
                &&h.f().getInt("pendingScrollToken")>0&&p.f().getInt("pendingScrollToken")==0
                &&p.f().get("metamorphChoices").size==0,"private real Wondrous "+kind);
        for(Remote c:new Remote[]{h,p})for(JsonValue i:c.f().get("inventory"))
            check(!"ScrollOfMetamorphosis".equals(i.getString("knownType","")),"no fabricated scroll inventory");
        return h.f().getInt("pendingScrollToken");
    }
    static ArrayList<Integer> choices(Remote h){
        ArrayList<Integer> list=new ArrayList<>();for(JsonValue item:h.f().get("metamorphChoices"))list.add(item.asInt());return list;
    }
    static int rank(Remote h,int id){
        for(JsonValue row:h.f().get("talents"))if(row.getInt("id")==id)return row.getInt("rank");
        return -1;
    }
    static void reject(Remote sender,Remote other,Kind k,int source,int token)throws Exception{
        long seq=sender.client.submit(k,source,token);
        await(()->sender.ack(seq,false)||sender.rejected(seq),sender,other);
    }
    static void action(Remote h,Remote p,int seat,Kind kind,int source,int token)throws Exception{
        due(h,p,seat);
        int actor=player(h.f(),seat).getInt("id");long rev=h.f().getLong("revision");
        float before=player(h.f(),seat).getFloat("nextTime");
        long seq=h.client.submit(kind,source,token);
        await(()->h.event(actor,kind.name(),rev)!=null&&p.event(actor,kind.name(),rev)!=null,h,p);
        JsonValue a=h.event(actor,kind.name(),rev),b=p.event(actor,kind.name(),rev);
        check(a.getLong("inputSequence")==seq&&b.getLong("inputSequence")==-1
                &&a.getLong("actionId")==b.getLong("actionId")&&b.getInt("targetCell")==-1,"exact common commit/private selector argument");
        stablePair(h,p);
        check(Math.abs(player(h.f(),seat).getFloat("nextTime")-before)<.002f,"zero extra owner time for source/choice/cancel");
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String mode=args[1];
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        CountDownLatch ready=new CountDownLatch(1);AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("wondrous-metamorph-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR)){
                    CoopWondrousMetamorphSmoke.fixture(r,seat);ready.countDown();server.serve(r);
                }
            }catch(Throwable t){failure.set(t);server.close();}finally{ready.countDown();}
        },"native-wondrous-metamorph-authority");
        authority.start();
        try{
            check(ready.await(60,TimeUnit.SECONDS)&&failure.get()==null,"actual Wondrous fixture ready "+failure.get());
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;
                due(h,p,seat);
                int actor=player(h.f(),seat).getInt("id"),target=player(h.f(),seat).getInt("cell")+1;
                long rev=h.f().getLong("revision");
                long seq=h.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
                await(()->h.event(actor,"TARGET_ARMOR_ABILITY",rev)!=null&&p.event(actor,"TARGET_ARMOR_ABILITY",rev)!=null,h,p);
                check(h.event(actor,"TARGET_ARMOR_ABILITY",rev).getLong("inputSequence")==seq
                        &&p.event(actor,"TARGET_ARMOR_ABILITY",rev).getLong("inputSequence")==-1,"real Crown commit to both");
                stablePair(h,p);
                int first=token(h,p,"Source"),code=CoopWondrousMetamorphSmoke.code(h.f());
                check(h.f().get("metamorphChoices").size==0,"source projected before native draw");
                reject(p,h,Kind.RESOLVE_PENDING_SCROLL,code,first);
                long epoch=h.f().getLong("inputEpoch");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    stablePair(back,p);
                    check(token(back,p,"Source")==first&&back.f().getLong("inputEpoch")>epoch
                            &&CoopWondrousMetamorphSmoke.code(back.f())==code,"reconnect exact private stage-one source");
                    due(back,p,seat);
                    reject(back,p,Kind.RESOLVE_PENDING_SCROLL,code,first+100);
                    if(mode.equals("cancel-source")){
                        action(back,p,seat,Kind.CANCEL_PENDING_SCROLL,-1,first);
                        check(back.f().getInt("pendingScrollToken")==0&&p.f().getInt("pendingScrollToken")==0,"source cancel ends both frames");
                        System.out.println("PASS real TCP original Wondrous metamorph seat="+seat+" "+mode);
                        return;
                    }
                    action(back,p,seat,Kind.RESOLVE_PENDING_SCROLL,code,first);
                    int second=token(back,p,"Choice");ArrayList<Integer> chosen=choices(back);
                    int old=back.f().getInt("metamorphOld"),oldRank=back.f().getInt("metamorphRank"),replacement=chosen.get(0);
                    check(second!=first&&oldRank==1&&!chosen.isEmpty(),"native weighted stage and rotated token");
                    due(back,p,seat);
                    reject(back,p,Kind.CANCEL_PENDING_SCROLL,-1,first);
                    reject(p,back,Kind.RESOLVE_PENDING_SCROLL,replacement,second);
                    long nextEpoch=back.f().getLong("inputEpoch");
                    back.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote again=new Remote(server.port(),seat,seat==0?t0:t1)){
                        stablePair(again,p);
                        check(token(again,p,"Choice")==second&&choices(again).equals(chosen)
                                &&again.f().getLong("inputEpoch")>nextEpoch,"reconnect preserves exact weighted candidates");
                        String peerTalents=p.f().get("talents").toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json);
                        boolean cancel=mode.equals("cancel-choice");
                        action(again,p,seat,cancel?Kind.CANCEL_PENDING_SCROLL:Kind.RESOLVE_PENDING_SCROLL,cancel?-1:replacement,second);
                        check(again.f().getInt("pendingScrollToken")==0&&p.f().getInt("pendingScrollToken")==0
                                &&(cancel?rank(again,old)==oldRank&&rank(again,replacement)==-1:
                                rank(again,old)==-1&&rank(again,replacement)==oldRank)
                                &&p.f().get("talents").toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json).equals(peerTalents),
                                "actual private talent choice or cancellation, peer unchanged");
                    }
                }
            }
        }finally{server.close();authority.join(15000);check(!authority.isAlive()&&failure.get()==null,"authority stopped "+failure.get());}
        System.out.println("PASS real TCP original Wondrous metamorph seat="+seat+" "+mode);
    }
}
