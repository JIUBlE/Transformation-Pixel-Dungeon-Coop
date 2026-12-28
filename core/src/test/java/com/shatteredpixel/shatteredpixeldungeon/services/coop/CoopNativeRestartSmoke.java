package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Actual service subprocess shutdown and restart with two independent TCP clients.
 * No inventory/map fixture: moves take place in a generated original dungeon. */
public final class CoopNativeRestartSmoke {
    private static final class ProcessRoom implements AutoCloseable{
        final Process process;final int port;
        ProcessRoom(Path room,String a,String b)throws Exception{
            String java=Paths.get(System.getProperty("java.home"),"bin",
                    System.getProperty("os.name").toLowerCase().contains("win")?"java.exe":"java").toString();
            ProcessBuilder pb=new ProcessBuilder(java,"-Dfile.encoding=UTF-8","-cp",System.getProperty("java.class.path"),
                    CoopNativeServer.class.getName(),Paths.get("core/src/main/assets").toAbsolutePath().toString(),
                    room.toString(),"0","123456789","WARRIOR","MAGE");
            // This regression is always isolated loopback, irrespective of a developer's environment.
            pb.environment().keySet().removeIf(k->k.startsWith("TPD_NATIVE_"));
            pb.environment().put("TPD_NATIVE_SLOT0_TOKEN",a);pb.environment().put("TPD_NATIVE_SLOT1_TOKEN",b);
            pb.redirectErrorStream(true);process=pb.start();
            LinkedBlockingQueue<String> lines=new LinkedBlockingQueue<>();
            Thread read=new Thread(()->{
                try(BufferedReader r=new BufferedReader(new InputStreamReader(process.getInputStream(),StandardCharsets.UTF_8))){
                    String line;while((line=r.readLine())!=null){System.out.println("room: "+line);lines.offer(line);}
                }catch(Exception ignored){}
            },"room-process-output");read.setDaemon(true);read.start();
            int found=-1;long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(20);
            try{
                Pattern ready=Pattern.compile("listening on 127[.]0[.]0[.]1:([0-9]+)(?: \\(loopback plaintext\\))?$");
                while(System.nanoTime()<until&&process.isAlive()){
                    String line=lines.poll(200,TimeUnit.MILLISECONDS);
                    if(line!=null){
                        Matcher match=ready.matcher(line);
                        if(match.find()){found=Integer.parseInt(match.group(1));break;}
                    }
                }
                if(found<=0||found>65535)throw new AssertionError("Native subprocess did not listen");
            }catch(Exception|Error failure){
                close();throw failure;
            }
            port=found;
        }
        @Override public void close()throws Exception{
            process.destroy();
            if(!process.waitFor(5,TimeUnit.SECONDS)){process.destroyForcibly();process.waitFor(5,TimeUnit.SECONDS);}
        }
    }
    public static void main(String[] args)throws Exception{
        Path directory=Files.createTempDirectory("tpd-native-restart-");
        String aToken=CoopNativeServer.newToken(),bToken=CoopNativeServer.newToken();
        int[] ids=new int[2],cells=new int[2];long[] sequences=new long[2];
        long generation,revision;float time;String stream;
        try(ProcessRoom room=new ProcessRoom(directory,aToken,bToken);
            Remote a=new Remote(room.port,0,aToken);Remote b=new Remote(room.port,1,bToken)){
            await(()->stable(a,b),a,b);
            int slot=a.f().getInt("dueSlot");Remote due=slot==0?a:b;
            int dest=safeAdjacent(due.f(),slot);check(dest>=0,"real safe generated cell");
            int id=player(due.f(),slot).getInt("id");long before=due.f().getLong("revision");
            long seq=due.client.submit(Kind.CELL,dest,0);check(seq>=0,"move sent");
            await(()->due.event(id,"CELL",before)!=null&&stable(a,b),a,b);
            check(player(a.f(),slot).getInt("cell")==dest,"committed move");
            for(int i=0;i<2;i++){
                JsonValue hero=player(a.f(),i);ids[i]=hero.getInt("id");cells[i]=hero.getInt("cell");
                sequences[i]=(i==0?a:b).f().getLong("lastSequence");
            }
            stream=a.f().getString("stream");generation=a.f().getLong("floorGeneration");
            revision=a.f().getLong("revision");time=a.f().getFloat("time");
        }
        try(ProcessRoom room=new ProcessRoom(directory,aToken,bToken);
            Remote a=new Remote(room.port,0,aToken);Remote b=new Remote(room.port,1,bToken)){
            await(()->stable(a,b),a,b);
            check(!stream.equals(a.f().getString("stream"))&&a.f().getLong("floorGeneration")==generation+1,"fresh restart stream");
            check(a.f().getLong("revision")==revision&&a.f().getFloat("time")==time,"persisted published revision/clock");
            for(int i=0;i<2;i++){
                check(player(a.f(),i).getInt("id")==ids[i]&&player(a.f(),i).getInt("cell")==cells[i],"restored hero identity and cell");
                check((i==0?a:b).f().getLong("lastSequence")==sequences[i],"persisted private sequence");
            }
            int slot=a.f().getInt("dueSlot");Remote due=slot==0?a:b;
            long next=due.client.submit(Kind.WAIT,-1,0);check(next>sequences[slot],"new sequence after restart");
            await(()->due.event(ids[slot],"WAIT",revision)!=null,a,b);
        }
        // Corrupt bytes must never be interpreted as a new room.
        Path file=directory.resolve("coop-room-v1.dat");
        byte[] saved=Files.readAllBytes(file);saved[saved.length-1]^=1;Files.write(file,saved);
        try(CoopRoomStore store=new CoopRoomStore(directory)){
            boolean refused=false;try{store.read();}catch(java.io.IOException expected){refused=true;}
            check(refused,"corrupt checkpoint refused");
        }
        System.out.println("PASS two actual service JVMs: committed native move, shutdown, durable restart, authenticated replay boundary, resumed wait, checksum rejection");
    }
}
