package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

/** Invitation generator to actual two-client native TCP authority. */
public final class CoopConnectionCodeSmoke {
    private static void check(boolean ok,String label) { if(!ok) throw new AssertionError(label); }
    private static void reject(String value) {
        try { CoopConnectionCode.parse(value); }
        catch(IllegalArgumentException expected) { return; }
        throw new AssertionError("invalid invitation accepted");
    }
    private static CoopConnectionCode read(Path path)throws Exception {
        return CoopConnectionCode.parse(new String(Files.readAllBytes(path),StandardCharsets.US_ASCII));
    }
    private static void await(CoopNativeClient a,CoopNativeClient b,long after,CoopNativeClient owner,long sequence,int actor)throws Exception {
        long deadline=System.nanoTime()+15_000_000_000L;
        boolean ack=owner==null, action=owner==null;
        do{
            for(CoopNativeClient c:new CoopNativeClient[]{a,b}){
                for(int i=0;i<256;i++){
                    com.badlogic.gdx.utils.JsonValue p=c.poll(); if(p==null)break;
                    check(!"transport_error".equals(p.getString("type")),"invited client transport error");
                    if(c==owner&&"input_ack".equals(p.getString("type"))&&p.getLong("sequence")==sequence)
                        ack=p.getBoolean("queued");
                    if(c==owner&&"frame".equals(p.getString("type"))&&p.getLong("revision")>after) {
                        com.badlogic.gdx.utils.JsonValue e=p.get("event");
                        if(e.getInt("actorId")==actor&&"HERO".equals(e.getString("type"))&&"WAIT".equals(e.getString("kind","")))
                            action=true;
                    }
                }
            }
            if(ack&&action&&a.ready()&&b.ready()&&!a.latest().getBoolean("paused")&&!b.latest().getBoolean("paused")
                    &&a.latest().getLong("revision")>after&&a.latest().getLong("revision")==b.latest().getLong("revision")
                    &&a.latest().getInt("dueSlot")>=0&&a.latest().getInt("dueSlot")==b.latest().getInt("dueSlot"))return;
            Thread.sleep(10);
        }while(System.nanoTime()<deadline);
        throw new AssertionError("invited clients did not converge");
    }
    public static void main(String[] args)throws Exception {
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        String p="TPD1|"+CoopNativeProtocol.VERSION+"|", tail="|27182|0||"+t0;
        check(CoopConnectionCode.parse("  "+p+"127.0.0.1"+tail+"\n").slot==0,"IPv4");
        check("[::1]:27182".equals(CoopConnectionCode.parse(p+"::1"+tail).endpoint()),"IPv6");
        check(CoopConnectionCode.parse(p+"example.invalid|443|1|"+t0+"|"+t1).slot==1,"pinned DNS");
        reject(null);reject(p+"example.invalid"+tail);reject(p+"127.000.0.1"+tail);
        reject(p+"bad\nhost"+tail);reject(p+"https://example.invalid"+tail);
        reject(p+"127.0.0.1|65536|0||"+t0);reject(p+"127.0.0.1|027182|0||"+t0);
        reject(p+"127.0.0.1|27182|2||"+t0);reject(p+"127.0.0.1|27182|0||bad");
        reject("TPD1|0|127.0.0.1"+tail);reject("TPD1|"+(CoopNativeProtocol.VERSION-1)+"|127.0.0.1"+tail);reject(p+"127.0.0.1"+tail+"|");
        check(!CoopConnectionCode.parse(p+"127.0.0.1"+tail).toString().contains(t0),"redacted output");
        Path dir=Files.createTempDirectory("tpd-invitation-smoke-"), invite=dir.resolve("invites");
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> error=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),dir.resolve("runtime"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    server.serve(run);
                }
            }catch(Throwable e){error.set(e);server.close();}
        },"invite-authority");
        try {
            ProcessBuilder builder=new ProcessBuilder("python3","scripts/coop_connection_codes.py",
                    "--protocol",Integer.toString(CoopNativeProtocol.VERSION),"--host","127.0.0.1",
                    "--port",Integer.toString(server.port()),"--output",invite.toString());
            builder.environment().put("TPD_NATIVE_SLOT0_TOKEN",t0);
            builder.environment().put("TPD_NATIVE_SLOT1_TOKEN",t1);
            check(builder.inheritIO().start().waitFor()==0,"private generator completed");
            CoopConnectionCode c0=read(invite.resolve("player-1.txt")),c1=read(invite.resolve("player-2.txt"));
            check(c0.slot==0&&c1.slot==1&&c0.token.equals(t0)&&c1.token.equals(t1),"correct distinct seats");
            authority.start();
            try(CoopNativeClient a=new CoopNativeClient(c0.host,c0.port,c0.pin,c0.slot,c0.token);
                CoopNativeClient b=new CoopNativeClient(c1.host,c1.port,c1.pin,c1.slot,c1.token)){
                await(a,b,-1,null,-1,-1); long revision=a.latest().getLong("revision");
                CoopNativeClient due=a.latest().getInt("dueSlot")==0?a:b;
                int actor=-1;
                for(com.badlogic.gdx.utils.JsonValue e:due.latest().get("entities"))
                    if(e.getInt("slot")==due.slot()) actor=e.getInt("id");
                check(actor>0,"authoritative player actor");
                long sequence=due.submit(CoopActorInputs.Kind.WAIT,-1,0);
                check(sequence>=0,"actual native input");
                await(a,b,revision,due,sequence,actor);
                check(a.latest().getString("stream").equals(b.latest().getString("stream")),"same native stream");
            }
        } finally {
            server.close(); authority.join(10000);
            Files.deleteIfExists(invite.resolve("player-1.txt"));Files.deleteIfExists(invite.resolve("player-2.txt"));Files.deleteIfExists(invite);
        }
        check(error.get()==null&&!authority.isAlive(),"authority completed");
        System.out.println("PASS private invitations and both real TCP authority clients");
    }
}
