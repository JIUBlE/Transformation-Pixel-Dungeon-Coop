package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopFloorDriver;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWorldJournal;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;

import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.*;

/** One native room per JVM, all Dungeon/Actor access on the authority thread.
 * This first transport is deliberately loopback-only; external TLS, persistence
 * and multi-room process supervision must be implemented separately. */
public final class CoopNativeServer implements AutoCloseable {
    private static final int MAX_PEERS=6, MAX_MESSAGES=128, MAX_OUT=64;
    private static final long IDLE_NANOS=12_000_000_000L, AUTH_NANOS=5_000_000_000L;
    private final ServerSocket listener;
    private final byte[][] tokens=new byte[2][];
    private final Set<Peer> peers=Collections.newSetFromMap(new ConcurrentHashMap<Peer,Boolean>());
    private final ArrayBlockingQueue<Message> inbox=new ArrayBlockingQueue<>(MAX_MESSAGES);
    private final Peer[] slots=new Peer[2]; // authority only
    private final AtomicBoolean closing=new AtomicBoolean();
    private boolean started, frozen, unsafeNativeState;
    private String terminalCode;
    private final Thread acceptor;
    private CoopGeneratedRun room;
    private CoopRoomStore roomStore;

    public CoopNativeServer(int port,String firstToken,String secondToken)throws IOException {
        if(firstToken==null||secondToken==null||!firstToken.matches("[0-9a-f]{64}")||!secondToken.matches("[0-9a-f]{64}")
                ||firstToken.equals(secondToken))throw new IllegalArgumentException("Separate 256-bit hexadecimal tokens required");
        tokens[0]=firstToken.getBytes(StandardCharsets.US_ASCII);
        tokens[1]=secondToken.getBytes(StandardCharsets.US_ASCII);
        listener=new ServerSocket();
        listener.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"),port),MAX_PEERS);
        acceptor=new Thread(this::accept,"tpd-native-accept");
        acceptor.setDaemon(true);
    }
    public int port(){return listener.getLocalPort();}
    public static String newToken(){
        byte[] bytes=new byte[32];new SecureRandom().nextBytes(bytes);
        StringBuilder s=new StringBuilder(64);
        for(byte b:bytes)s.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
        return s.toString();
    }

    /** Call on the same thread that created the native room. */
    public void serve(CoopGeneratedRun run)throws InterruptedException {serve(run,null);}
    public void serve(CoopGeneratedRun run,CoopRoomStore store)throws InterruptedException {
        if(started||run==null||closing.get())throw new IllegalStateException("Already serving");
        roomStore=store;started=true;room=run;
        room.party.inputs().setConnected(0,false);
        room.party.inputs().setConnected(1,false);
        if(!persist()){
            close();
            throw new IllegalStateException("Initial cooperative checkpoint failed");
        }
        acceptor.start();
        try {
            while(!closing.get()){
                prune();
                Message m=inbox.poll(15,TimeUnit.MILLISECONDS);
                if(m!=null){
                    message(m);
                    for(int i=0;i<15&&(m=inbox.poll())!=null;i++)message(m);
                }
                prune();
                if(frozen||room.party.inputs().paused())continue;
                int advanced=0;
                for(int i=0;i<4&&!closing.get();i++){
                    // A disconnect is handled before any subsequent native opportunity.
                    prune();
                    if(room.party.inputs().paused())break;
                    CoopFloorDriver driver=room.driver;
                    long epoch=room.party.inputs().epoch(), revision=driver.journal().nextRevision()-1;
                    Actor due=driver.due();
                    int dueSlot=due instanceof Hero?room.party.slotOf((Hero)due):-1;
                    CoopFloorDriver.Result result;
                    try {result=driver.advanceOne();}
                    catch(RuntimeException|Error nativeFailure){
                        // No retry of partially settled native state.
                        frozen=true;unsafeNativeState=true;terminalCode="NATIVE_FAILURE";
                        nativeFailure.printStackTrace(System.err);
                        status(terminalCode);
                        break;
                    }
                    if(result==CoopFloorDriver.Result.ADVANCED){
                        if(!persist())break;
                        publish(false);advanced++;
                    }else if(result==CoopFloorDriver.Result.TRANSITIONED){
                        if(!persist())break;
                        publish(true);advanced++;break;
                    }else if(result==CoopFloorDriver.Result.INVALID_ACTION){
                        if(driver.journal().nextRevision()-1!=revision&&!persist())break;
                        if(dueSlot>=0&&slots[dueSlot]!=null){
                            send(slots[dueSlot],object("type","action_rejected","sequence",room.party.inputs().lastSequence(dueSlot)));
                        }
                        publish(driver.journal().nextRevision()-1==revision);
                        break;
                    }else{
                        if(room.party.inputs().epoch()!=epoch)publish(true);
                        if(result==CoopFloorDriver.Result.STOPPED){
                            frozen=true;terminalCode=room.party.failed()?"PARTY_FAILED":"NATIVE_STOPPED";
                            if(room.party.failed()){
                                if(!persist())break;
                                publish(true);
                            }else unsafeNativeState=true;
                            status(terminalCode);
                        }
                        break;
                    }
                    // Bound latency of queued network commands during automatic waiting.
                    if(!inbox.isEmpty())break;
                }
                if(advanced>0)Thread.sleep(8);
            }
        } finally {close();}
    }
    /** A committed native frame is not published until its checkpoint is durable.
     * A disk error freezes the room and preserves the prior complete checkpoint. */
    private boolean persist(){
        if(roomStore==null)return true;
        try{roomStore.save(room);return true;}
        catch(IOException|RuntimeException e){
            frozen=true;unsafeNativeState=true;terminalCode="SAVE_FAILURE";
            e.printStackTrace(System.err);status(terminalCode);return false;
        }
    }
    private void accept(){
        while(!closing.get()){
            try{
                Socket socket=listener.accept();
                if(peers.size()>=MAX_PEERS){socket.close();continue;}
                socket.setTcpNoDelay(true);
                socket.setSoTimeout(1000);
                Peer peer=new Peer(socket);
                peers.add(peer);peer.start();
            }catch(IOException error){if(!closing.get())System.err.println("Native accept failed");}
        }
    }
    private void prune(){
        long now=System.nanoTime();
        for(Peer p:peers){
            if(now-p.lastReceived>IDLE_NANOS||p.slot<0&&now-p.created>AUTH_NANOS)p.close();
        }
        boolean changed=false;
        for(int i=0;i<2;i++){
            if(slots[i]!=null&&slots[i].closed.get()){
                slots[i]=null;room.party.inputs().setConnected(i,false);changed=true;
            }
        }
        if(changed&&!unsafeNativeState)publish(true);
    }
    private void message(Message m){
        Peer p=m.peer;JsonValue v=m.packet;
        if(p.closed.get())return;
        try{
            String type=string(v,"type",32);
            if(type.equals("ping")){send(p,object("type","pong","nonce",integer(v,"nonce",0,Long.MAX_VALUE)));return;}
            if(p.slot<0){
                if(!type.equals("hello")){p.close();return;}
                if(integer(v,"protocol",0,100)!=VERSION){p.close();return;}
                int slot=(int)integer(v,"slot",0,1);
                String token=string(v,"token",64);
                if(token.length()!=64||!MessageDigest.isEqual(tokens[slot],token.getBytes(StandardCharsets.US_ASCII))){
                    p.close();return;
                }
                prune();
                if(slots[slot]!=null){p.close();return;}
                p.slot=slot;slots[slot]=p;
                room.party.inputs().setConnected(slot,true);
                send(p,object("type","welcome","protocol",VERSION,"slot",slot));
                if(!unsafeNativeState)publish(true);
                if(frozen)send(p,object("type","status","code",terminalCode));
                return;
            }
            if("resync".equals(type)){
                if(!unsafeNativeState)publishOne(p,true);
                if(frozen)send(p,object("type","status","code",terminalCode));
                return;
            }
            if(!type.equals("input")){p.close();return;}
            long sequence=integer(v,"sequence",0,Long.MAX_VALUE-1);
            long epoch=integer(v,"epoch",0,Long.MAX_VALUE);
            String stream=string(v,"stream",64);
            CoopActorInputs.Kind kind=CoopActorInputs.Kind.valueOf(string(v,"kind",32));
            int cell=(int)integer(v,"cell",Integer.MIN_VALUE,Integer.MAX_VALUE);
            int amount=(int)integer(v,"quantity",0,Integer.MAX_VALUE);
            boolean queued=false;
            if(!frozen){
                CoopWorldJournal.Frame frame=room.driver.journal().snapshot(p.slot);
                queued=frame.stream.equals(stream)&&room.party.inputs().submit(p.slot,sequence,epoch,kind,cell,amount);
            }
            send(p,object("type","input_ack","sequence",sequence,"queued",queued,"epoch",room.party.inputs().epoch()));
            // Votes/automation are live input state, not additional world events.
            if(!frozen&&queued&&(kind==CoopActorInputs.Kind.TRANSITION||kind==CoopActorInputs.Kind.STANDBY_ON
                    ||kind==CoopActorInputs.Kind.STANDBY_OFF||kind==CoopActorInputs.Kind.FOLLOW||kind==CoopActorInputs.Kind.CANCEL))
                publish(true);
        }catch(IllegalArgumentException error){p.close();}
    }
    private void publish(boolean snapshot){
        for(Peer p:slots)if(p!=null&&!p.closed.get())publishOne(p,snapshot);
    }
    private void publishOne(Peer p,boolean snapshot){
        if(p.closed.get())return;
        CoopWorldJournal.Frame frame=room.driver.journal().snapshot(p.slot);
        p.send(CoopNativeProtocol.frame(frame,snapshot,room.party.inputs().lastSequence(p.slot)));
    }
    private void status(String code){for(Peer p:slots)if(p!=null&&!p.closed.get())send(p,object("type","status","code",code));}
    private void send(Peer p,JsonValue v){p.send(encode(v));}

    private static final class Message {
        final Peer peer;final JsonValue packet;
        Message(Peer p,JsonValue v){peer=p;packet=v;}
    }
    private final class Peer implements AutoCloseable{
        final Socket socket;
        final AtomicBoolean closed=new AtomicBoolean();
        final ArrayBlockingQueue<String> outgoing=new ArrayBlockingQueue<>(MAX_OUT);
        final long created=System.nanoTime();
        volatile long lastReceived=created;
        volatile int slot=-1;
        final Thread reader,writer;
        Peer(Socket s){
            socket=s;reader=new Thread(this::read,"tpd-native-reader");writer=new Thread(this::write,"tpd-native-writer");
            reader.setDaemon(true);writer.setDaemon(true);
        }
        void start(){writer.start();reader.start();}
        void send(String json){if(!closed.get()&&!outgoing.offer(json))close();}
        void read(){
            try{
                BufferedInputStream input=new BufferedInputStream(socket.getInputStream());
                ByteArrayOutputStream buffer=new ByteArrayOutputStream();
                JsonReader json=new JsonReader();
                long window=System.nanoTime();int received=0;
                while(!closed.get()){
                    int b;
                    try{b=input.read();}catch(SocketTimeoutException ignored){continue;}
                    if(b<0)break;
                    if(b!='\n'){
                        buffer.write(b);if(buffer.size()>=MAX_REQUEST)break;
                        continue;
                    }
                    long now=System.nanoTime();
                    if(now-window>=1_000_000_000L){window=now;received=0;}
                    if(++received>100)break;
                    String text=StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(buffer.toByteArray())).toString();
                    buffer.reset();
                    JsonValue packet=json.parse(text);
                    if(!validRequest(packet))break;
                    lastReceived=now;
                    if(!inbox.offer(new Message(this,packet)))break;
                }
            }catch(IOException|RuntimeException ignored){}finally{close();}
        }
        void write(){
            try{
                OutputStream out=socket.getOutputStream();
                while(!closed.get()){
                    String packet=outgoing.poll(1,TimeUnit.SECONDS);
                    if(packet==null)continue;
                    out.write((packet+"\n").getBytes(StandardCharsets.UTF_8));out.flush();
                }
            }catch(IOException|InterruptedException ignored){}finally{close();}
        }
        @Override public void close(){
            if(!closed.compareAndSet(false,true))return;
            peers.remove(this);
            try{socket.close();}catch(IOException ignored){}
            reader.interrupt();writer.interrupt();
        }
    }
    @Override public void close(){
        if(!closing.compareAndSet(false,true))return;
        try{listener.close();}catch(IOException ignored){}
        for(Peer p:peers)p.close();
    }

    /** Local-only entry point. Tokens are provided via environment; never print secrets. */
    public static void main(String[] args)throws Exception{
        if(args.length!=6)throw new IllegalArgumentException("Usage: assets room port seed WARRIOR MAGE");
        String t0=System.getenv("TPD_NATIVE_SLOT0_TOKEN"),t1=System.getenv("TPD_NATIVE_SLOT1_TOKEN");
        if(t0==null||t1==null)throw new IllegalArgumentException("Set TPD_NATIVE_SLOT0_TOKEN and TPD_NATIVE_SLOT1_TOKEN");
        long seed=Long.parseLong(args[3]);HeroClass a=HeroClass.valueOf(args[4]),b=HeroClass.valueOf(args[5]);
        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[1]))){
            CoopHeadlessRuntime.initialize(Paths.get(args[0]),Paths.get(args[1]),"0.3.2fix1",1006);
            boolean resumed=store.exists();
            try(CoopGeneratedRun run=resumed?CoopGeneratedRun.restore(store.read()):CoopGeneratedRun.start(seed,a,b);
                CoopNativeServer server=new CoopNativeServer(Integer.parseInt(args[2]),t0,t1)){
                if(com.shatteredpixel.shatteredpixeldungeon.Dungeon.seed!=seed
                        ||run.party.heroes()[0].heroClass!=a||run.party.heroes()[1].heroClass!=b)
                    throw new IllegalArgumentException("Room seed/class arguments do not match existing checkpoint; use a new room directory for a new game");
                Runtime.getRuntime().addShutdownHook(new Thread(server::close));
                System.out.println((resumed?"Resumed":"Created")+" native authority listening on 127.0.0.1:"+server.port());
                server.serve(run,store);
            }
        }
    }
}
