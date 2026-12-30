package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopUnblessedProductionSmoke;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** The real published CLI entry point, its default normal room policy and
 * actual persisted recovery. Two authenticated loopback TCP clients. */
public final class CoopUnblessedProductionNetworkSmoke {
    private static final class Child implements AutoCloseable {
        final String[] token={CoopNativeServer.newToken(),CoopNativeServer.newToken()};
        final Path log;final Process process;
        Child(Path room)throws Exception{
            log=Files.createTempFile("tpd-production-native-",".log");
            boolean win=System.getProperty("os.name").toLowerCase(java.util.Locale.ROOT).contains("win");
            String java=Paths.get(System.getProperty("java.home"),"bin",win?"java.exe":"java").toString();
            ProcessBuilder builder=new ProcessBuilder(java,"-Dfile.encoding=UTF-8","-cp",System.getProperty("java.class.path"),
                    CoopNativeServer.class.getName(),"core/src/main/assets",room.toString(),"0","123456789","WARRIOR","MAGE");
            builder.redirectErrorStream(true).redirectOutput(log.toFile());
            Map<String,String> env=builder.environment();
            env.remove("TPD_NATIVE_BIND");env.remove("TPD_NATIVE_TLS_KEYSTORE");env.remove("TPD_NATIVE_TLS_PASSWORD");
            env.put("TPD_NATIVE_SLOT0_TOKEN",token[0]);env.put("TPD_NATIVE_SLOT1_TOKEN",token[1]);process=builder.start();
        }
        String output()throws Exception{return new String(Files.readAllBytes(log),StandardCharsets.UTF_8);}
        int port()throws Exception{
            long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(30);
            while(System.nanoTime()<until&&process.isAlive()){
                for(String line:Files.readAllLines(log,StandardCharsets.UTF_8)){
                    int prefix=line.indexOf("native authority listening on 127.0.0.1:");
                    if(prefix>=0){String rest=line.substring(prefix+"native authority listening on 127.0.0.1:".length());return Integer.parseInt(rest.substring(0,rest.indexOf(' ')));}
                }
                Thread.sleep(20);
            }
            throw new AssertionError("normal CLI failed to listen: "+output());
        }
        @Override public void close()throws Exception{
            if(process.isAlive()){process.destroy();if(!process.waitFor(10,TimeUnit.SECONDS)){process.destroyForcibly();process.waitFor(10,TimeUnit.SECONDS);}}
            check(!process.isAlive(),"actual local authority exited");
        }
    }
    private static boolean hasAnkh(Remote r){
        for(JsonValue item:r.f().get("inventory"))if("Ankh".equals(item.getString("knownType","")))return true;return false;
    }
    private static JsonValue decision(Remote r,long seq){
        for(JsonValue p:r.packets)if("frame".equals(p.getString("type"))&&p.get("event").getLong("inputSequence")==seq)return p;
        return null;
    }
    private static void pending(Remote a,Remote b,int seat)throws Exception{
        Remote own=seat==0?a:b,peer=seat==0?b:a;
        int token=own.f().getInt("ankhOfferToken");
        check(token>0&&own.f().get("ankhKeepHandles").size>=2&&peer.f().getInt("ankhOfferToken")==0
                &&own.f().getInt("depth")==6&&hasAnkh(own)&&!hasAnkh(peer)
                &&"DOWNED".equals(player(own.f(),seat).getString("life")),"normal CLI resumed actual merchant-purchased owner Ankh modal");
        int first=own.f().get("ankhKeepHandles").getInt(0),second=own.f().get("ankhKeepHandles").getInt(1);
        long forged=peer.client.submit(Kind.ANKH_CONFIRM,first,second);
        check(forged>=0,"foreign seat tries private decision");await(()->peer.ack(forged,false),a,b);
        long seq=own.client.submit(Kind.ANKH_CONFIRM,first,second);
        check(seq>=0,"actual owner confirms exact two retained native items");
        await(()->decision(own,seq)!=null,a,b);
        JsonValue receipt=decision(own,seq);
        check("HERO".equals(receipt.get("event").getString("type"))&&receipt.getBoolean("ankhConfirmed")
                &&receipt.getInt("ankhOfferToken")==token,"actual authoritative reservation, no early consume");
        for(int i=0;i<24;i++){
            await(()->CoopUnblessedAscentNetworkSmoke.settled(a,b)&&("ACTIVE".equals(player(own.f(),seat).getString("life"))
                    ||peer.f().getInt("dueSlot")==1-seat),a,b);
            if("ACTIVE".equals(player(own.f(),seat).getString("life")))break;
            int actor=player(peer.f(),1-seat).getInt("id");long rev=peer.f().getLong("revision"),wait=peer.client.submit(Kind.WAIT,-1,0);
            check(wait>=0,"actual survivor accepts native clock");
            await(()->peer.event(actor,"WAIT",rev)!=null||peer.ack(wait,false)||peer.rejected(wait)
                    ||"ACTIVE".equals(player(own.f(),seat).getString("life")),a,b);
        }
        await(()->stable(a,b)&&"ACTIVE".equals(player(own.f(),seat).getString("life")),a,b);
        check(!hasAnkh(own)&&!hasAnkh(peer)&&own.f().get("inventory").size==2&&own.f().getInt("ankhOfferToken")==0,
                "real normal CLI revival consumes only purchased owner Ankh and locks unselected items");
    }
    private static void pickup(Remote a,Remote b,int seat)throws Exception{
        Remote own=seat==0?a:b,other=seat==0?b:a;
        int marker=player(own.f(),seat).getInt("cell");
        JsonValue heap=heapAt(own.f(),marker);
        check(heap!=null&&heap.getInt("image")==ItemSpriteSheet.BACKPACK&&heap.getInt("pickupSlotMask")==1<<seat
                &&own.f().get("inventory").size==2&&heap.getInt("itemHandle")>0,"actual native physical marker, one owner-only wire capability");
        int handle=heap.getInt("itemHandle");
        reachTurn(a,b,1-seat);
        long wrong=other.client.submit(Kind.PICKUP_ITEM,handle,0);check(wrong>=0,"foreign seat actual marker handle");
        await(()->other.rejected(wrong)||other.ack(wrong,false),a,b);
        check(own.f().get("inventory").size==2,"peer cannot recover owner's debt");
        reachTurn(a,b,seat);int id=player(own.f(),seat).getInt("id");long rev=own.f().getLong("revision");
        long seq=own.client.submit(Kind.PICKUP_ITEM,handle,0);check(seq>=0,"actual owner picks physical pack");
        await(()->own.event(id,"PICKUP_ITEM",rev)!=null&&own.f().get("inventory").size>2,a,b);
        check(heapAt(own.f(),marker)==null&&!hasAnkh(own),"native one-time marker recovery restored other original items only");
    }
    public static void main(String[] args)throws Exception{
        String mode=args[0];Path room=Paths.get(args[1]);int seat=args.length>2?Integer.parseInt(args[2]):0;
        Path file=room.resolve("coop-room-v1.dat");boolean refused=mode.startsWith("refuse-");
        if("new".equals(mode))check(!Files.exists(file),"actual new normal CLI room");
        else check(Files.isRegularFile(file),"real input from normal CLI/actor fixture");
        if(refused)try(CoopRoomStore store=new CoopRoomStore(room)){
            Bundle root=store.read(),party=root.getBundle("party");
            CoopUnblessedProductionSmoke.origin(root);
            if("refuse-unknown".equals(mode))party.put("unblessed_policy","not-admitted");
            else if("refuse-conflict".equals(mode))party.put("diagnostic_unblessed",true);
            else if("refuse-stripped".equals(mode))for(String key:new String[]{"unblessed_policy","next_ankh_token","ankh_offer_0","ankh_offer_1"})party.remove(key);
            else throw new IllegalArgumentException("unknown denial fixture");
            root.put("party",party);store.write(root);
        }
        byte[] before=refused?Files.readAllBytes(file):null;
        try(Child authority=new Child(room)){
            if(refused){
                check(authority.process.waitFor(30,TimeUnit.SECONDS)&&authority.process.exitValue()!=0,"actual normal CLI rejects invalid origin");
                String log=authority.output();check(!log.contains("native authority listening")
                        &&(log.contains("Unadmitted cooperative unblessed recovery state")||log.contains("Diagnostic unblessed room is not admitted by production CLI")),
                        "failed before network listener: "+log);
                check(Arrays.equals(before,Files.readAllBytes(file)),"rejected checkpoint bytes unchanged");
            }else{
                int p=authority.port();
                try(Remote a=new Remote(p,0,authority.token[0]);Remote b=new Remote(p,1,authority.token[1])){
                    await(()->stable(a,b)&&a.client.ready()&&b.client.ready(),a,b);
                    check(a.f().getInt("branch")==0&&b.f().getInt("branch")==0,"actual normal branch0 production clients");
                    if("pending".equals(mode))pending(a,b,seat);
                    else if("pickup".equals(mode))pickup(a,b,seat);
                    else check("new".equals(mode)&&a.f().getInt("depth")==1&&b.f().getInt("depth")==1,"actual new CLI mainline");
                }
            }
        }
        if(!refused)try(CoopRoomStore store=new CoopRoomStore(room)){CoopUnblessedProductionSmoke.origin(store.read());}
        System.out.println("PASS real production CLI unblessed "+mode+" seat="+seat);
    }
}
