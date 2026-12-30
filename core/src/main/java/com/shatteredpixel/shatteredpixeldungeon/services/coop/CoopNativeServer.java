package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopFloorDriver;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWorldJournal;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.watabou.utils.Bundle;

import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.nio.file.Path;
import java.nio.file.Files;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLSocket;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.*;

/** One native room per JVM, all Dungeon/Actor access on the authority thread.
 * Plaintext is loopback-only. Explicit public binding requires TLS; the
 * authenticated authority and atomic room persistence are unchanged. */
public final class CoopNativeServer implements AutoCloseable {
    private static final int MAX_PEERS=6, MAX_MESSAGES=128, MAX_OUT=64;
    private static final long IDLE_NANOS=12_000_000_000L, AUTH_NANOS=5_000_000_000L;
    private final ServerSocket listener;
    private final byte[][] tokens=new byte[2][];
    private final Set<Peer> peers=Collections.newSetFromMap(new ConcurrentHashMap<Peer,Boolean>());
    // Registration and shutdown must agree about ownership of each accepted socket.
    private final Object peerLifecycle=new Object();
    private final ArrayBlockingQueue<Message> inbox=new ArrayBlockingQueue<>(MAX_MESSAGES);
    private final Peer[] slots=new Peer[2], pendingReconnect=new Peer[2]; // authority only
    private static final long RECONNECT_GRACE_NANOS=750_000_000L;
    private final AtomicBoolean closing=new AtomicBoolean();
    private boolean started, frozen, unsafeNativeState;
    private String terminalCode;
    private final Thread acceptor;
    private CoopGeneratedRun room;
    private CoopRoomStore roomStore;
    // Authority-thread only. Capture each exact revision, but commit a bounded
    // native burst in one checkpoint before any of its frames become observable.
    private final ArrayList<Publication> unpublished=new ArrayList<>(4);
    private static final class Publication {
        final String[] packets=new String[2];
    }

    public CoopNativeServer(int port,String firstToken,String secondToken)throws IOException {
        this(port, firstToken, secondToken, InetAddress.getByName("127.0.0.1"), null);
    }

    /** TLS configuration is explicit; plaintext can never bind a non-loopback interface. */
    public CoopNativeServer(int port,String firstToken,String secondToken,InetAddress bind,SSLContext tls)throws IOException {
        if(bind==null||tls==null&&!bind.isLoopbackAddress())
            throw new IllegalArgumentException("External native bind requires TLS");
        if(firstToken==null||secondToken==null||!firstToken.matches("[0-9a-f]{64}")||!secondToken.matches("[0-9a-f]{64}")
                ||firstToken.equals(secondToken))throw new IllegalArgumentException("Separate 256-bit hexadecimal tokens required");
        tokens[0]=firstToken.getBytes(StandardCharsets.US_ASCII);
        tokens[1]=secondToken.getBytes(StandardCharsets.US_ASCII);
        ServerSocket socket=tls==null?new ServerSocket():tls.getServerSocketFactory().createServerSocket();
        try{
            if(socket instanceof SSLServerSocket){
                SSLServerSocket secure=(SSLServerSocket)socket;
                secure.setUseClientMode(false);
                secure.setEnabledProtocols(Arrays.stream(secure.getSupportedProtocols())
                        .filter(p->"TLSv1.2".equals(p)||"TLSv1.3".equals(p)).toArray(String[]::new));
                if(secure.getEnabledProtocols().length==0)throw new IOException("TLS 1.2 or newer required");
            }
            socket.bind(new InetSocketAddress(bind,port),MAX_PEERS);
        }catch(IOException|RuntimeException e){socket.close();throw e;}
        listener=socket;
        acceptor=new Thread(this::accept,"tpd-native-accept");
        acceptor.setDaemon(true);
    }
    public int port(){return listener.getLocalPort();}
    public boolean tls(){return listener instanceof SSLServerSocket;}
    /** A dedicated PKCS#12 with one private key and certificate chain. */
    public static SSLContext tlsContext(Path keystore,char[] password)throws IOException,GeneralSecurityException{
        if(keystore==null||password==null||password.length==0)throw new IllegalArgumentException("TLS key credentials required");
        KeyStore keys=KeyStore.getInstance("PKCS12");
        try(InputStream in=Files.newInputStream(keystore)){keys.load(in,password);}
        int privateKeys=0;
        for(Enumeration<String> aliases=keys.aliases();aliases.hasMoreElements();){
            String alias=aliases.nextElement();
            if(keys.entryInstanceOf(alias,KeyStore.PrivateKeyEntry.class)){
                privateKeys++;
                if(!(keys.getCertificate(alias) instanceof java.security.cert.X509Certificate))
                    throw new GeneralSecurityException("TLS key has no X.509 certificate");
                ((java.security.cert.X509Certificate)keys.getCertificate(alias)).checkValidity();
            }
        }
        if(privateKeys!=1)throw new GeneralSecurityException("TLS keystore must contain exactly one private key");
        KeyManagerFactory km=KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        km.init(keys,password);
        SSLContext context=SSLContext.getInstance("TLS");
        context.init(km.getKeyManagers(),null,new SecureRandom());
        return context;
    }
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
        if(room.party.won()){frozen=true;terminalCode="PARTY_VICTORY";}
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
                    if(frozen||room.party.inputs().paused())break;
                    CoopFloorDriver driver=room.driver;
                    long epoch=room.party.inputs().epoch(), revision=driver.journal().nextRevision()-1;
                    Actor due=driver.due();
                    int dueSlot=due instanceof Hero?room.party.slotOf((Hero)due):-1;
                    CoopFloorDriver.Result result;
                    try {result=driver.advanceOne();}
                    catch(RuntimeException|Error nativeFailure){
                        // No retry of partially settled native state.
                        unpublished.clear();
                        frozen=true;unsafeNativeState=true;terminalCode="NATIVE_FAILURE";
                        nativeFailure.printStackTrace(System.err);
                        status(terminalCode);
                        break;
                    }
                    if(result==CoopFloorDriver.Result.ADVANCED){
                        if(!capturePublication(false))break;
                        advanced++;
                    }else if(result==CoopFloorDriver.Result.VICTORY){
                        if(!capturePublication(true)||!flushPublications(false))break;
                        frozen=true;terminalCode="PARTY_VICTORY";
                        status(terminalCode);break;
                    }else if(result==CoopFloorDriver.Result.TRANSITIONED){
                        if(!capturePublication(true)||!flushPublications(false))break;
                        advanced++;break;
                    }else if(result==CoopFloorDriver.Result.INVALID_ACTION){
                        if(!flushPublications(driver.journal().nextRevision()-1!=revision))break;
                        if(dueSlot>=0&&slots[dueSlot]!=null){
                            send(slots[dueSlot],object("type","action_rejected","sequence",room.party.inputs().lastSequence(dueSlot)));
                        }
                        publish(driver.journal().nextRevision()-1==revision);
                        break;
                    }else{
                        // A failed native boundary must never expose the earlier
                        // uncommitted burst by accidentally publishing a snapshot.
                        if(result==CoopFloorDriver.Result.STOPPED){
                            frozen=true;terminalCode=room.party.failed()?"PARTY_FAILED":"NATIVE_STOPPED";
                            System.err.println("Coop terminal "+terminalCode+" depth="+com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth
                                    +" revision="+revision+" due="+(due==null?"none":due.getClass().getSimpleName())
                                    +" life="+room.party.life(0)+":"+room.party.life(1));
                            if(room.party.failed()){
                                if(!flushPublications(true))break;
                                publish(true);
                            }else{
                                unpublished.clear();unsafeNativeState=true;
                            }
                            status(terminalCode);
                        }else if(room.party.inputs().epoch()!=epoch){
                            if(!flushPublications(false))break;
                            publish(true);
                        }
                        break;
                    }
                    // Bound latency of queued network commands during automatic waiting.
                    if(!inbox.isEmpty())break;
                }
                // Flush before receiving new messages, resync, or sleeping at
                // a decision boundary. Acknowledged input is not execution;
                // only frames from a successful checkpoint are sent.
                if(!unsafeNativeState)flushPublications(false);
                if(advanced>0)Thread.sleep(8);
            }
        } finally {close();}
    }
    private boolean capturePublication(boolean snapshot){
        try{
            Publication next=new Publication();
            for(int slot=0;slot<2;slot++){
                // Validate and bound both recipient packets before the burst becomes durable.
                // Never emit half a native revision if one seat's projection exceeds the cap.
                next.packets[slot]=CoopNativeProtocol.frame(room.driver.journal().snapshot(slot),
                        snapshot,room.party.inputs().lastSequence(slot));
            }
            unpublished.add(next);
            return true;
        }catch(CoopNativeProtocol.FrameLimitException failure){
            freezeFrameLimit();return false;
        }catch(RuntimeException|Error failure){
            unpublished.clear();frozen=true;unsafeNativeState=true;terminalCode="NATIVE_FAILURE";
            failure.printStackTrace(System.err);status(terminalCode);return false;
        }
    }

    /** No world state from an uncommitted burst reaches either peer. The
     * checkpoint includes its final native state; each earlier revision is
     * still delivered individually and in original order. No event merging. */
    private boolean flushPublications(boolean forceCheckpoint){
        if(unsafeNativeState){unpublished.clear();return false;}
        if(unpublished.isEmpty()&&!forceCheckpoint)return true;
        if(!persist()){unpublished.clear();return false;}
        for(Publication next:unpublished)for(Peer peer:slots){
            if(peer!=null&&!peer.closed.get())
                peer.send(next.packets[peer.slot]);
        }
        unpublished.clear();
        return true;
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
            Socket socket=null;
            try{
                socket=listener.accept();
                synchronized(peerLifecycle){
                    if(closing.get()||peers.size()>=MAX_PEERS)continue;
                    socket.setTcpNoDelay(true);
                    socket.setSoTimeout(1000);
                    Peer peer=new Peer(socket);
                    peers.add(peer);
                    if(closing.get()){peer.close();continue;}
                    try{peer.start();}
                    catch(RuntimeException|Error failure){peer.close();throw failure;}
                    socket=null; // ownership has moved to the registered peer
                }
            }catch(IOException error){if(!closing.get())System.err.println("Native accept failed");}
            finally{if(socket!=null)try{socket.close();}catch(IOException ignored){}}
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
        // A disconnect may be detected inside the four-event burst. Persist
        // and deliver its previously settled events first; then announce pause.
        if(changed&&!unsafeNativeState&&flushPublications(false))publish(true);
        // Authenticated hello may race the old reader's EOF. Never evict a live owner.
        for(int i=0;i<2;i++){
            Peer pending=pendingReconnect[i];
            if(pending==null)continue;
            if(pending.closed.get()||now>=pending.reconnectDeadline){
                pendingReconnect[i]=null;pending.close();
            }else if(slots[i]==null){
                pendingReconnect[i]=null;admit(pending,i);
            }
        }
    }
    private void admit(Peer p,int slot){
        if(p.closed.get()||slots[slot]!=null)return;
        p.slot=slot;slots[slot]=p;
        room.party.inputs().setConnected(slot,true);
        send(p,object("type","welcome","protocol",VERSION,"slot",slot));
        if(!unsafeNativeState)publish(true);
        if(frozen)send(p,object("type","status","code",terminalCode));
    }
    private void message(Message m){
        Peer p=m.peer;JsonValue v=m.packet;
        if(p.closed.get())return;
        try{
            String type=string(v,"type",32);
            if(type.equals("ping")){send(p,object("type","pong","nonce",integer(v,"nonce",0,Long.MAX_VALUE)));return;}
            if(p.slot<0){
                if(p.reconnectDeadline!=0){p.close();return;}
                if(!type.equals("hello")){p.close();return;}
                if(integer(v,"protocol",0,100)!=VERSION){p.close();return;}
                int slot=(int)integer(v,"slot",0,1);
                String token=string(v,"token",64);
                if(token.length()!=64||!MessageDigest.isEqual(tokens[slot],token.getBytes(StandardCharsets.US_ASCII))){
                    p.close();return;
                }
                prune();
                if(slots[slot]!=null){
                    if(pendingReconnect[slot]!=null){p.close();return;}
                    pendingReconnect[slot]=p;p.reconnectDeadline=System.nanoTime()+RECONNECT_GRACE_NANOS;
                    return;
                }
                admit(p,slot);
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
                queued=frame.stream.equals(stream)&&(!kind.sharedPickup()||cell>0)&&(kind!=CoopActorInputs.Kind.OPEN_CHEST&&kind!=CoopActorInputs.Kind.UNLOCK||amount>0)&&(kind!=CoopActorInputs.Kind.FINISH_RUN||room.party.canVoteFinish(p.slot))
                        &&(kind!=CoopActorInputs.Kind.START_ASCENT||room.party.canVoteAscent(p.slot,cell))
                        &&(kind!=CoopActorInputs.Kind.PIT_DESCENT||(room.driver.recovery(0)==null&&room.driver.recovery(1)==null&&room.party.canVoteFall(p.slot,cell)))
                        &&room.party.inputs().submit(p.slot,sequence,epoch,kind,cell,amount);
            }
            send(p,object("type","input_ack","sequence",sequence,"queued",queued,"epoch",room.party.inputs().epoch()));
            // Votes/automation are live input state, not additional world events.
            if(!frozen&&queued&&(kind==CoopActorInputs.Kind.TRANSITION||kind==CoopActorInputs.Kind.PIT_DESCENT||kind==CoopActorInputs.Kind.FINISH_RUN||kind==CoopActorInputs.Kind.START_ASCENT||kind==CoopActorInputs.Kind.STANDBY_ON
                    ||kind==CoopActorInputs.Kind.STANDBY_OFF||kind==CoopActorInputs.Kind.FOLLOW||kind==CoopActorInputs.Kind.CANCEL||kind.friendlyFireOption()))
                publish(true);
        }catch(IllegalArgumentException error){p.close();}
    }
    private void publish(boolean snapshot){
        for(Peer p:slots)if(p!=null&&!p.closed.get())publishOne(p,snapshot);
    }
    private void freezeFrameLimit(){
        // Native state cannot be safely represented. Stop progression; preserve the last durable
        // checkpoint and existing process, rather than sending a partial revision or crashing.
        if(!unsafeNativeState)System.err.println("Native projection exceeded bounded frame; room frozen");
        unpublished.clear();frozen=true;unsafeNativeState=true;terminalCode="NATIVE_FRAME_LIMIT";status(terminalCode);
    }
    private void publishOne(Peer p,boolean snapshot){
        if(p.closed.get()||unsafeNativeState)return;
        try{
            CoopWorldJournal.Frame frame=room.driver.journal().snapshot(p.slot);
            p.send(CoopNativeProtocol.frame(frame,snapshot,room.party.inputs().lastSequence(p.slot)));
        }catch(CoopNativeProtocol.FrameLimitException failure){freezeFrameLimit();}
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
        final ArrayBlockingQueue<byte[]> outgoing=new ArrayBlockingQueue<>(MAX_OUT);
        final CoopWireClient.ByteBudget outgoingBudget=new CoopWireClient.ByteBudget(CoopWireClient.MAX_QUEUED_NATIVE_BYTES);
        final long created=System.nanoTime();
        volatile long lastReceived=created;
        volatile int slot=-1;
        long reconnectDeadline; // authority only
        final Thread reader,writer;
        Peer(Socket s){
            socket=s;reader=new Thread(this::read,"tpd-native-reader");writer=new Thread(this::write,"tpd-native-writer");
            reader.setDaemon(true);writer.setDaemon(true);
        }
        void start(){writer.start();reader.start();}
        synchronized void send(String json){
            if(closed.get())return;
            byte[] packet=json.getBytes(StandardCharsets.UTF_8);int bytes=packet.length+1;
            if(bytes>MAX_FRAME||!outgoingBudget.reserve(bytes)){close();return;}
            if(!outgoing.offer(packet)){outgoingBudget.release(bytes);close();}
        }
        void read(){
            try{
                if(socket instanceof SSLSocket){
                    socket.setSoTimeout(5000);
                    ((SSLSocket)socket).startHandshake();
                    socket.setSoTimeout(1000);
                }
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
                    byte[] packet=outgoing.poll(1,TimeUnit.SECONDS);
                    if(packet==null)continue;
                    try{out.write(packet);out.write('\n');out.flush();}
                    finally{outgoingBudget.release(packet.length+1);}
                }
            }catch(IOException|InterruptedException ignored){}finally{close();}
        }
        @Override public synchronized void close(){
            if(!closed.compareAndSet(false,true))return;
            byte[] queued;while((queued=outgoing.poll())!=null)outgoingBudget.release(queued.length+1);
            peers.remove(this);
            try{socket.close();}catch(IOException ignored){}
            reader.interrupt();writer.interrupt();
        }
    }
    @Override public void close(){
        if(!closing.compareAndSet(false,true))return;
        try{listener.close();}catch(IOException ignored){}
        synchronized(peerLifecycle){for(Peer p:peers)p.close();}
        // A socket accepted just before shutdown may not yet have reached
        // peerLifecycle. Wait for that final acceptor cleanup, without joining
        // ourselves or holding the registration lock.
        if(Thread.currentThread()!=acceptor)try{acceptor.join();}
        catch(InterruptedException interrupted){Thread.currentThread().interrupt();}
    }

    /** Explicit TLS is allowed for dedicated deployment. No secrets on the command line. */
    public static void main(String[] args)throws Exception{
        if(args.length!=6&&args.length!=7)throw new IllegalArgumentException("Usage: assets room port seed HERO0 HERO1 [NORMAL|HARDCORE]");
        // The seventh argument is an optional creation-mode assertion. Omitted means
        // ordinary on a new room and the saved immutable mode on a resumed room.
        final Boolean requestedMode;
        if(args.length==6)requestedMode=null;
        else if("NORMAL".equals(args[6]))requestedMode=Boolean.FALSE;
        else if("HARDCORE".equals(args[6]))requestedMode=Boolean.TRUE;
        else throw new IllegalArgumentException("Room mode must be NORMAL or HARDCORE");
        String t0=System.getenv("TPD_NATIVE_SLOT0_TOKEN"),t1=System.getenv("TPD_NATIVE_SLOT1_TOKEN");
        if(t0==null||t1==null)throw new IllegalArgumentException("Set TPD_NATIVE_SLOT0_TOKEN and TPD_NATIVE_SLOT1_TOKEN");
        String bindEnv=System.getenv("TPD_NATIVE_BIND"), keyPath=System.getenv("TPD_NATIVE_TLS_KEYSTORE");
        String keyPassword=System.getenv("TPD_NATIVE_TLS_PASSWORD");
        InetAddress bind=InetAddress.getByName(bindEnv==null?"127.0.0.1":bindEnv);
        if((keyPath==null)!=(keyPassword==null))throw new IllegalArgumentException("Set both TLS keystore and password");
        SSLContext tls=null;
        if(keyPath!=null){
            char[] password=keyPassword.toCharArray();
            try{tls=tlsContext(Paths.get(keyPath),password);}
            finally{Arrays.fill(password,'\0');}
        }
        if(tls==null&&!bind.isLoopbackAddress())throw new IllegalArgumentException("External native bind requires TLS");
        long seed=Long.parseLong(args[3]);HeroClass a=HeroClass.valueOf(args[4]),b=HeroClass.valueOf(args[5]);
        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[1]))){
            CoopHeadlessRuntime.initialize(Paths.get(args[0]),Paths.get(args[1]),"0.3.2fix1",1006);
            boolean resumed=store.exists();
            Bundle saved=resumed?store.read():null;
            // Both production modes use the fixed original-mainline policy;
            // diagnostic origins can never enter this CLI. Refuse mismatches
            // before constructing/binding the listener or writing a checkpoint.
            try(CoopGeneratedRun run=resumed?CoopGeneratedRun.restoreProduction(saved):
                    CoopGeneratedRun.startProduction(seed,a,b,Boolean.TRUE.equals(requestedMode))){
                if(com.shatteredpixel.shatteredpixeldungeon.Dungeon.seed!=seed
                        ||run.party.heroes()[0].heroClass!=a||run.party.heroes()[1].heroClass!=b
                        ||requestedMode!=null&&run.party.hardcore()!=requestedMode)
                    throw new IllegalArgumentException("Room seed/class/mode arguments do not match existing checkpoint; use a new room directory for a new game");
                try(CoopNativeServer server=new CoopNativeServer(Integer.parseInt(args[2]),t0,t1,bind,tls)){
                    Runtime.getRuntime().addShutdownHook(new Thread(server::close));
                    System.out.println("Native room mode: "+(run.party.hardcore()?"HARDCORE":"NORMAL"));
                    System.out.println((resumed?"Resumed":"Created")+" native authority listening on "+bind.getHostAddress()+":"+server.port()+" ("+(server.tls()?"TLS":"loopback plaintext")+")");
                    server.serve(run,store);
                }
            }
        }
    }
}
