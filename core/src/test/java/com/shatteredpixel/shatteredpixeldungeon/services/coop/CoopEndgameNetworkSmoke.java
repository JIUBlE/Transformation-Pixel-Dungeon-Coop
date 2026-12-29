package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.shatteredpixel.shatteredpixeldungeon.actors.CoopEndgameSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopYogBossSmoke;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Loopback authenticated end votes and terminal reconnect using original native final floor. */
public final class CoopEndgameNetworkSmoke {
    public static void main(String[] args)throws Exception{
        if(args.length!=1)throw new IllegalArgumentException("real cleared D25 checkpoint directory");
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-end-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopYogBossSmoke.restore(Paths.get(args[0]));
                    CoopRoomStore store=new CoopRoomStore(Files.createTempDirectory("tpd-end-durable-"))){
                    CoopEndgameSmoke.prepare(r);server.serve(r,store);
                }
            }catch(Throwable e){failure.set(e);server.close();}
        },"endgame-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            await(()->stable(a,b),a,b);
            check(a.f().getInt("amuletHolder")==1&&!a.f().getBoolean("partyWon"),"both see acquisition but no result");
            a.client.submit(Kind.FINISH_RUN,-1,0);
            await(()->a.f().getBoolean("firstFinishVote")&&b.f().getBoolean("firstFinishVote"),a,b);
            check(!a.f().getBoolean("partyWon")&&!b.f().getBoolean("partyWon"),"one vote does not settle");
            b.client.submit(Kind.FINISH_RUN,-1,0);
            await(()->a.f().getBoolean("partyWon")&&b.f().getBoolean("partyWon"),a,b);
            long rev=a.f().getLong("revision");
            check(a.client.submit(Kind.WAIT,-1,0)<0&&b.client.submit(Kind.WAIT,-1,0)<0,"terminal input disabled");
            // Authenticated duplicate must not evict a live owner.
            try(CoopNativeClient duplicate=new CoopNativeClient("127.0.0.1",server.port(),"",1,t1)){
                long deadline=System.nanoTime()+5_000_000_000L;boolean closed=false;
                while(System.nanoTime()<deadline&&!closed){
                    a.pump();b.pump();com.badlogic.gdx.utils.JsonValue packet=duplicate.poll();
                    if(packet!=null){
                        check(!"welcome".equals(packet.getString("type")),"live terminal seat cannot be displaced");
                        closed="transport_error".equals(packet.getString("type"));
                    }
                    Thread.sleep(10);
                }
                check(closed&&b.client.ready(),"duplicate expires without kicking original");
            }
            // New authenticated hello before previous owner sends EOF.
            try(Remote again=new Remote(server.port(),1,t1)){
                Thread.sleep(120);again.pump();
                check(again.f()==null&&b.client.ready(),"new socket not admitted while old seat live");
                b.close();
                await(()->again.f()!=null&&again.f().getBoolean("partyWon"),a,again);
                check(again.f().getLong("revision")==rev&&again.f().getInt("amuletHolder")==1,"same result after terminal reconnect");
            }
            System.out.println("PASS TCP cooperative victory and terminal reconnect (fixture-assisted)");
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
}
