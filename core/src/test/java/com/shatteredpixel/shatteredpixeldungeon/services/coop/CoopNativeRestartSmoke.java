package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.lang.reflect.Field;
import java.util.AbstractSet;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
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
    private static void rawRequest(int port,String request,boolean admitted)throws Exception{
        try(Socket socket=new Socket("127.0.0.1",port)){
            socket.setSoTimeout(8000);
            socket.getOutputStream().write((request+"\n").getBytes(StandardCharsets.UTF_8));
            socket.getOutputStream().flush();
            if(admitted){
                String reply=new BufferedReader(new InputStreamReader(socket.getInputStream(),StandardCharsets.UTF_8)).readLine();
                check(reply!=null&&new com.badlogic.gdx.utils.JsonReader().parse(reply).getString("type").equals("pong"),"canonical ping accepted");
            }else check(socket.getInputStream().read()==-1,"reject malformed or ambiguous request: "+request);
        }
    }
    private static void strictRequests(int port)throws Exception{
        rawRequest(port,"{\"type\":\"ping\",\"nonce\":3}",true);
        rawRequest(port,"{\"TYPE\":\"ping\",\"nonce\":3}",false);
        rawRequest(port,"{\"type\":\"ping\",\"nonce\":3,\"NONCE\":8}",false);
        rawRequest(port,"{\"type\":\"ping\",\"nonce\":3,\"nonce\":8}",false);
        rawRequest(port,"{\"type\":\"ping\",\"nonce\":3,\"unexpected\":8}",false);
        rawRequest(port,"{\"type\":\"ping\",\"nonce\":3.5}",false);
        rawRequest(port,"{\"type\":\"ping\"}",false);
        System.out.println("PASS actual TCP exact request spelling, required fields and duplicate/unknown field rejection");
    }
    /** Hold the real acceptor at the peer registration boundary, not a mock
     * socket. A test-only set wrapper makes the shutdown interleaving exact. */
    @SuppressWarnings("unchecked") private static void shutdownRace(CoopNativeServer server)throws Exception{
        Field peersField=CoopNativeServer.class.getDeclaredField("peers");peersField.setAccessible(true);
        final Set<Object> peers=(Set<Object>)peersField.get(server);
        final CountDownLatch accepting=new CountDownLatch(1),release=new CountDownLatch(1);
        peersField.set(server,new AbstractSet<Object>(){
            @Override public int size(){return peers.size();}
            @Override public Iterator<Object> iterator(){return peers.iterator();}
            @Override public boolean remove(Object peer){return peers.remove(peer);}
            @Override public boolean add(Object peer){
                accepting.countDown();
                try{check(release.await(5,TimeUnit.SECONDS),"release controlled accept race");}
                catch(InterruptedException e){Thread.currentThread().interrupt();throw new AssertionError(e);}
                return peers.add(peer);
            }
        });
        Field closingField=CoopNativeServer.class.getDeclaredField("closing");closingField.setAccessible(true);
        AtomicBoolean closing=(AtomicBoolean)closingField.get(server);
        Thread closer=new Thread(server::close,"native-close-race");
        try(Socket late=new Socket("127.0.0.1",server.port())){
            late.setSoTimeout(2500);
            check(accepting.await(8,TimeUnit.SECONDS),"actual socket reached peer registration");
            closer.start();
            long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(2);
            while(!closing.get()&&System.nanoTime()<until)Thread.sleep(5);
            check(closing.get(),"shutdown began while accepted socket is not registered");
            // Without lifecycle coordination this join succeeds, leaving the late
            // peer outside the close traversal. With coordination it waits.
            closer.join(250);
            release.countDown();closer.join(5000);
            check(!closer.isAlive(),"shutdown finished after registration release");
            try{check(late.getInputStream().read()==-1,"accepted socket closed on shutdown");}
            catch(SocketTimeoutException stale){throw new AssertionError("accepted socket survived server shutdown",stale);}
            check(peers.isEmpty(),"no accepted peers left after shutdown");
            System.out.println("PASS real accept/register versus close race: late accepted socket closed and peer set empty");
        }finally{release.countDown();server.close();closer.join(5000);}
    }
    private static void transportBoundaries(boolean requestTest,boolean raceTest)throws Exception{
        String aToken=CoopNativeServer.newToken(),bToken=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,aToken,bToken);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-transport-boundaries-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){server.serve(r);}
            }catch(Throwable t){failure.set(t);server.close();}
        },"transport-boundary-authority");authority.start();
        try(Remote a=new Remote(server.port(),0,aToken);Remote b=new Remote(server.port(),1,bToken)){
            await(()->stable(a,b),a,b);
            if(requestTest){
                strictRequests(server.port());
                // Invalid extra peers must not evict or stall either authenticated seat.
                await(()->stable(a,b),a,b);
                int slot=a.f().getInt("dueSlot");Remote due=slot==0?a:b;
                long rev=due.f().getLong("revision");int id=player(due.f(),slot).getInt("id");
                check(due.client.submit(Kind.WAIT,-1,0)>=0,"canonical authenticated input accepted");
                await(()->due.event(id,"WAIT",rev)!=null&&stable(a,b),a,b);
                System.out.println("PASS both authenticated seats remain live after invalid extra peers");
            }
            if(raceTest)shutdownRace(server);
        }finally{
            server.close();authority.join(10000);
            check(!authority.isAlive(),"transport boundary authority stopped");
            if(failure.get()!=null)throw new AssertionError("transport boundary authority failed",failure.get());
        }
    }
    public static void main(String[] args)throws Exception{
        if(args.length==1){
            if("strict-requests".equals(args[0])){transportBoundaries(true,false);return;}
            if("shutdown-race".equals(args[0])){transportBoundaries(false,true);return;}
            throw new IllegalArgumentException("Unknown transport boundary mode");
        }
        transportBoundaries(true,true);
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
