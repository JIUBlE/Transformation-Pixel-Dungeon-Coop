package com.shatteredpixel.shatteredpixeldungeon.android;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.net.Uri;
import android.os.SystemClock;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HeroSelectScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.WelcomeScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopConnectionCode;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.noosa.Scene;

import org.json.JSONObject;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.FileOutputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Separate debug androidTest APK only. Real foreground UI and real native client.
 * Nothing in the app reads probe files, credentials are never instrumentation args.
 */
public final class CoopAndroidInstrumentation extends Instrumentation {
    private static final String PREFIX = "tpd-android-probe-";
    private static final long UI_TIMEOUT_MS = 90000;
    private Bundle arguments;
    private String phase = "runner-start";
    private Context target;
    private boolean releaseMailbox;
    private Activity activity;
    private ClipboardManager clipboard;
    private int slot;
    private boolean moveProbe,hardcore;
    // Test-only identities, accessed exclusively on GL thread.
    private CoopNativeScene joinedScene;
    private CoopNativeClient joinedClient;

    @Override public void onCreate(Bundle args) {
        super.onCreate(args);
        arguments=args;
        start();
    }

    @Override public void onStart() {
        try {
            target=getTargetContext();
            releaseMailbox=CoopAndroidProbeMailbox.TARGET.equals(target.getPackageName());
            require(releaseMailbox||"com.Transform.Transformpixeldungeon.indev".equals(target.getPackageName()),"exact-target-package");
            String slotArg=arguments==null?null:arguments.getString("slot");
            require("0".equals(slotArg)||"1".equals(slotArg),"slot");
            slot=Integer.parseInt(slotArg);
            moveProbe="1".equals(arguments.getString("moveProbe"));
            hardcore="1".equals(arguments.getString("hardcore"));
            require(moveProbe||!hardcore,"hardcore-only-movement-probe");
            phase="private-invite";
            String invitation=readInvitation();
            CoopConnectionCode code=CoopConnectionCode.parse(invitation);
            require(code.slot==slot&&"127.0.0.1".equals(code.host)&&code.port==27182
                    &&!code.pin.isEmpty(),"pinned-local-probe");
            phase="activity-launch";
            Intent intent=new Intent(Intent.ACTION_MAIN);
            intent.setClassName(target.getPackageName(), "com.shatteredpixel.shatteredpixeldungeon.android.AndroidLauncher");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity=startActivitySync(intent);
            require(activity!=null,"activity");
            phase="fresh-onboarding";
            await(() -> Gdx.app!=null,UI_TIMEOUT_MS);
            await(() -> gl(() -> Game.scene() instanceof WelcomeScene), UI_TIMEOUT_MS);
            await(() -> gl(() -> {
                Scene s=Game.scene();
                return s instanceof WelcomeScene&&activate(s,"welcome.continue");
            }), UI_TIMEOUT_MS);
            await(() -> gl(() -> Game.scene() instanceof HeroSelectScene),UI_TIMEOUT_MS);
            await(() -> gl(() -> {
                Scene s=Game.scene();
                return s instanceof HeroSelectScene&&SPDSettings.intro()&&activate(s,"menu.back");
            }),UI_TIMEOUT_MS);
            await(() -> gl(() -> Game.scene() instanceof TitleScene&&SPDSettings.intro()),UI_TIMEOUT_MS);
            phase="foreground-clipboard";
            await(() -> mainFocus(),UI_TIMEOUT_MS);
            final String clip=invitation;
            runOnMainSync(() -> {
                clipboard=(ClipboardManager)activity.getSystemService(Context.CLIPBOARD_SERVICE);
                if(clipboard==null)throw new IllegalStateException("clipboard unavailable");
                clipboard.setPrimaryClip(ClipData.newPlainText("Private co-op probe invitation",clip));
            });
            phase="menu-coop";
            await(() -> gl(() -> {
                Scene s=Game.scene();
                return s instanceof TitleScene&&topWindow(s)==null&&activate(s,"menu.coop");
            }),UI_TIMEOUT_MS);
            phase="paste";
            Window paste=awaitValue(() -> gl(() -> {
                Window w=topWindow(Game.scene());
                return w instanceof WndOptions&&activate(w,"selection.option.0")?w:null;
            }),UI_TIMEOUT_MS);
            phase="confirm";
            await(() -> gl(() -> {
                Window w=topWindow(Game.scene());
                return w instanceof WndOptions&&w!=paste&&activate(w,"selection.option.0");
            }),UI_TIMEOUT_MS);
            clearClipboard();
            phase="authenticated-active-frame";
            Frame initial=awaitValue(() -> gl(() -> readFrame(true)),UI_TIMEOUT_MS);
            writeReceipt("ready",moveProbe?initial.moveJson("move-ready"):initial.toJson("ready"));
            phase="host-action-barrier";
            await(() -> marker("go"),150000);
            phase=moveProbe?"native-map-pointer":"native-wait-click";
            final int[] planned={-1};
            Frame before=awaitValue(() -> gl(() -> {
                Frame f=readFrame(true);
                if(f==null)return null;
                CoopNativeScene scene=(CoopNativeScene)Game.scene();
                if(f.dueSlot!=slot)return null;
                if(moveProbe){
                    planned[0]=safeMove(scene,scene.frame(),f.ownCell);
                    require(planned[0]>=0,"visible-adjacent-move");
                    mapPointer(scene,scene.frame(),planned[0]);
                    return f;
                }
                if(!activate(scene,"coop.wait"))return null;
                long pending=field("pending").getLong(scene);
                Object kind=field("pendingKind").get(scene);
                require(pending==f.sequence+1&&kind!=null&&"WAIT".equals(kind.toString()),"wait-enqueued");
                return f;
            }),UI_TIMEOUT_MS);
            phase=moveProbe?"authoritative-cell":"authoritative-wait";
            Frame after=awaitValue(() -> gl(() -> {
                Frame f=readFrame(false);
                if(f==null)return null;
                require(f.stream.equals(before.stream)&&f.generation==before.generation&&f.epoch==before.epoch&&f.actor==before.actor,"same-world");
                // The client retains one exact validated own HERO commit even
                // when several accepted actor events are rendered in one update.
                // Still require the current scene's settled actor clock/sequence.
                if(f.sequence==before.sequence+1&&f.revision>before.revision&&f.nextTime>before.nextTime+0.0001f
                        &&f.pending<0&&f.exactReceipt(before,moveProbe?"CELL":"WAIT")
                        &&(!moveProbe||f.ownCell==planned[0]&&f.ownCell!=before.ownCell))return f;
                return null;
            }),UI_TIMEOUT_MS);
            JSONObject done=moveProbe?after.moveJson("cell-committed"):after.toJson("wait-committed");
            done.put("beforeSequence",before.sequence);
            done.put("beforeRevision",before.revision);
            done.put("beforeNextTime",before.nextTime);
            CoopNativeClient.OwnActionReceipt commit=after.receipt;
            done.put("commitStream",commit.stream);
            done.put("commitGeneration",commit.generation);
            done.put("commitEpoch",commit.epoch);
            done.put("commitRevision",commit.revision);
            done.put("commitSequence",commit.sequence);
            done.put("commitActor",commit.actorId);
            done.put("commitKind",commit.kind.name());
            done.put("commitNextTime",commit.nextTime);
            if(moveProbe){
                done.put("exactAuthorityCellReceipt",true);
                done.put("beforeCell",before.ownCell);
                done.put("plannedCell",planned[0]);
            }else done.put("exactAuthorityWaitReceipt",true);
            writeReceipt("committed",done);
            phase="peer-stays-connected";
            // Two-phase shutdown: both seats first acknowledge the host's
            // release marker while still connected, then both stay alive
            // until the host has checked both exact acknowledgments. A slow
            // content-provider transfer to the other device cannot cause the
            // first instrumentation to disconnect prematurely.
            final Frame[] witness={null};
            await(() -> {
                final boolean released=marker("release");
                return gl(() -> {
                    Frame f=readFrame(false);
                    // A not-yet-displayed latest frame is not an acknowledgment.
                    // A genuine changed client/world/actor/receipt is rejected.
                    if(f==null)return false;
                    require(f.stream.equals(after.stream)&&f.generation==after.generation&&f.epoch==after.epoch
                            &&f.actor==after.actor&&f.peer==after.peer&&f.sequence==after.sequence&&f.receipt==after.receipt,
                            "pair-remained-connected");
                    if(moveProbe){
                        require(f.ownCell==after.ownCell,"own-cell-stable");
                        if(f.peerCell==initial.peerCell)return false;
                        if(released)witness[0]=f;
                    }
                    return released;
                });
            },150000);
            phase="release-acknowledgment";
            if(moveProbe){
                require(witness[0]!=null,"both-moved-before-release");
                Frame f=witness[0];
                done.put("state","cell-released");
                done.put("seenRevision",f.revision);
                done.put("seenOwnCell",f.ownCell);
                done.put("seenPeerCell",f.peerCell);
                done.put("seenPersonalMaskSha",maskHash(f.personalMask));
                done.put("seenRenderMaskSha",maskHash(f.renderMask));
            }
            writeReceipt("released",done);
            phase="host-finish-barrier";
            await(() -> marker("finish"),150000);
            Bundle result=new Bundle();
            result.putString("TPD_ANDROID_COOP_PASS","seat-"+slot);
            finish(Activity.RESULT_OK,result);
        } catch(Throwable failure) {
            // No exception message, stack, clipboard content or credentials in CI logs.
            Bundle result=new Bundle();
            result.putString("TPD_ANDROID_COOP_FAILURE",phase+":"+failure.getClass().getSimpleName());
            finish(Activity.RESULT_CANCELED,result);
        } finally {
            clearClipboard();
            if(target!=null)try {deleteInvitation();}catch(Throwable ignored){}
        }
    }

    private File probeFile(String name) {return new File(target.getFilesDir(),PREFIX+name);}
    private Uri mailbox(String name){return Uri.parse(CoopAndroidProbeMailbox.BASE+name);}
    private boolean marker(String name){
        if(!releaseMailbox)return probeFile(name).isFile();
        Bundle reply=target.getContentResolver().call(mailbox(name),"present",name,null);
        require(reply!=null,"mailbox-present");
        return reply.getBoolean("present");
    }
    private boolean deleteInvitation(){
        return releaseMailbox?target.getContentResolver().delete(mailbox("invite"),null,null)==1:probeFile("invite").delete();
    }
    private String readInvitation() throws Exception {
        byte[] bytes;
        try(InputStream stream=releaseMailbox?target.getContentResolver().openInputStream(mailbox("invite")):new FileInputStream(probeFile("invite"));
            ByteArrayOutputStream out=new ByteArrayOutputStream()){
            require(stream!=null,"invite-stream");
            byte[] b=new byte[256];int n;
            while((n=stream.read(b))!=-1){
                out.write(b,0,n);
                require(out.size()<=512,"invite-limit");
            }
            bytes=out.toByteArray();
        } finally {require(deleteInvitation(),"invite-delete");}
        return new String(bytes,StandardCharsets.UTF_8).trim();
    }

    private void clearClipboard() {
        if(clipboard!=null){
            try {runOnMainSync(() -> clipboard.setPrimaryClip(ClipData.newPlainText("","")));}
            catch(Throwable ignored){}
            clipboard=null;
        }
    }
    private boolean mainFocus() {
        AtomicReference<Boolean> focused=new AtomicReference<>(false);
        runOnMainSync(() -> focused.set(activity.hasWindowFocus()));
        return focused.get();
    }

    private interface Call<T> { T run() throws Exception; }
    private static void require(boolean value,String code) {if(!value)throw new AssertionError(code);}
    private static <T> T awaitValue(Call<T> call,long timeout) throws Exception {
        long deadline=SystemClock.elapsedRealtime()+timeout;
        while(SystemClock.elapsedRealtime()<deadline){
            T result=call.run();
            if(result!=null)return result;
            SystemClock.sleep(80);
        }
        throw new AssertionError("stage deadline");
    }
    private static void await(Call<Boolean> call,long timeout) throws Exception {
        awaitValue(() -> Boolean.TRUE.equals(call.run())?Boolean.TRUE:null,timeout);
    }
    private static <T> T gl(Call<T> call) throws Exception {
        require(Gdx.app!=null,"GL initialized");
        CountDownLatch latch=new CountDownLatch(1);
        AtomicReference<T> value=new AtomicReference<>();
        AtomicReference<Throwable> error=new AtomicReference<>();
        Gdx.app.postRunnable(() -> {
            try {value.set(call.run());}
            catch(Throwable t){error.set(t);}
            finally{latch.countDown();}
        });
        require(latch.await(10,TimeUnit.SECONDS),"GL callback timeout");
        if(error.get()!=null)throw new AssertionError("GL operation failed");
        return value.get();
    }
    private static Window topWindow(Scene s) {
        if(s==null||s.members==null)return null;
        for(int i=s.members.size()-1;i>=0;i--){
            Gizmo g=s.members.get(i);
            if(g instanceof Window&&g.exists&&g.isVisible()&&g.isActive())return (Window)g;
        }
        return null;
    }
    private static Button find(Group group,String id) {
        if(group==null||!group.exists||!group.isVisible()||!group.isActive()||group.members==null)return null;
        Button found=null;
        for(Gizmo g:group.members){
            if(g==null||!g.exists||!g.isVisible()||!g.isActive())continue;
            Button candidate=g instanceof Button&&id.equals(((Button)g).agentMinControlId())?(Button)g:
                    g instanceof Group?find((Group)g,id):null;
            if(candidate!=null){
                require(found==null,"duplicate visible control");
                found=candidate;
            }
        }
        return found;
    }
    private static boolean activate(Group group,String id) {
        Button control=find(group,id);
        if(control==null)return false;
        control.agentMinActivate();
        return true;
    }
    private static Field field(String name) throws Exception {
        Field f=CoopNativeScene.class.getDeclaredField(name);
        f.setAccessible(true);return f;
    }
    private Frame readFrame(boolean actionable) throws Exception {
        Scene current=Game.scene();
        if(!(current instanceof CoopNativeScene)){
            require(joinedScene==null,"joined-scene-replaced");return null;
        }
        CoopNativeScene scene=(CoopNativeScene)current;
        CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
        if(joinedScene!=null)require(scene==joinedScene&&client==joinedClient
                &&!field("disconnected").getBoolean(scene),"joined-connection-replaced");
        JsonValue shown=scene.frame();
        if(client==null||shown==null||!client.ready()||client.latest()!=shown
                ||shown.getBoolean("paused")||shown.getBoolean("spectator"))return null;
        require(client.slot()==slot&&shown.getInt("slot")==slot&&shown.getInt("protocol")==CoopNativeProtocol.VERSION
                &&shown.getInt("depth")==1&&!shown.getBoolean("partyFailed")&&!shown.getBoolean("partyWon"),"active-correct-seat");
        JsonValue own=null,peer=null;
        for(JsonValue e:shown.get("entities")){
            if(e.getInt("slot")==slot)own=e;
            else if(e.getInt("slot")==1-slot)peer=e;
        }
        if(own==null||peer==null)return null;
        require("ACTIVE".equals(own.getString("life"))&&"ACTIVE".equals(peer.getString("life")),"two-active-heroes");
        long pending=field("pending").getLong(scene);
        if(actionable&&(pending>=0||shown.getInt("dueSlot")<0))return null;
        if(joinedScene==null){joinedScene=scene;joinedClient=client;}
        require(shown.getBoolean("hardcore")==hardcore,"requested-room-mode");
        return new Frame(shown,own,peer,pending,client.ownActionReceipt());
    }
    private void writeReceipt(String name,JSONObject object) throws Exception {
        if(releaseMailbox){
            ParcelFileDescriptor descriptor=target.getContentResolver().openFileDescriptor(mailbox(name+".tmp"),"w");
            require(descriptor!=null,"mailbox-receipt-stream");
            try(ParcelFileDescriptor.AutoCloseOutputStream out=new ParcelFileDescriptor.AutoCloseOutputStream(descriptor)){
                out.write((object.toString()+"\n").getBytes(StandardCharsets.UTF_8));
                out.getFD().sync();
            }
            Bundle reply=target.getContentResolver().call(mailbox(name),"publish",name,null);
            require(reply!=null&&reply.getBoolean("ok"),"mailbox-receipt-atomic");
            return;
        }
        File file=probeFile(name), temp=probeFile(name+".tmp");
        require(!file.exists()&&!temp.exists(),"fresh-receipt");
        try(FileOutputStream out=new FileOutputStream(temp)){
            out.write((object.toString()+"\n").getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        }
        require(temp.renameTo(file),"receipt-atomic");
    }
    /** Select only a free, personally visible adjacent plain floor cell.
     * No server resend, scene tap reflection or injected native move. */
    private static boolean pairContains(JsonValue frame,String key,int cell){
        JsonValue pairs=frame.get(key);
        for(int i=0;i<pairs.size;i+=2)if(pairs.getInt(i)==cell)return true;
        return false;
    }
    private static int safeMove(CoopNativeScene scene,JsonValue f,int own)throws Exception{
        int w=f.getInt("width"),h=f.getInt("height");
        int[] dx={1,-1,0,0,1,-1,1,-1},dy={0,0,1,-1,1,1,-1,-1};
        for(int i=0;i<dx.length;i++){
            int x=own%w+dx[i],y=own/w+dy[i];
            if(x<=0||x>=w-1||y<=0||y>=h-1)continue;
            int c=x+y*w;
            int tile=f.get("terrain").getInt(c);
            if(tile!=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY
                    &&tile!=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY_DECO)continue;
            if(f.getString("personalFov").charAt(c)!='1'||f.getString("renderFov").charAt(c)!='1'
                    ||x<field("left").getInt(scene)||x>=field("left").getInt(scene)+field("cols").getInt(scene)
                    ||y<field("top").getInt(scene)||y>=field("top").getInt(scene)+field("rows").getInt(scene)
                    ||pairContains(f,"hazards",c)||pairContains(f,"plants",c)||pairContains(f,"traps",c))continue;
            boolean occupied=false;
            for(JsonValue e:f.get("entities"))if(e.getInt("cell")==c)occupied=true;
            for(JsonValue e:f.get("heaps"))if(e.getInt("cell")==c)occupied=true;
            if(!occupied)return c;
        }
        return -1;
    }
    private static void mapPointer(CoopNativeScene scene,JsonValue f,int cell)throws Exception{
        int w=f.getInt("width"),x=cell%w-field("left").getInt(scene),y=cell/w-field("top").getInt(scene);
        require(x>=0&&x<field("cols").getInt(scene)&&y>=0&&y<field("rows").getInt(scene),"visible-pointer");
        Group map=(Group)field("map").get(scene);
        int tile=field("TILE").getInt(null);
        com.watabou.utils.Point point=map.camera().cameraToScreen(field("originX").getInt(scene)+tile*x+tile/2,
                field("originY").getInt(scene)+tile*y+tile/2);
        require(point.x>=0&&point.x<Game.width&&point.y>=0&&point.y<Game.height,"map-pointer-in-display");
        com.watabou.input.PointerEvent.addPointerEvent(new com.watabou.input.PointerEvent(point.x,point.y,43,
                com.watabou.input.PointerEvent.Type.DOWN,com.watabou.input.PointerEvent.LEFT));
        com.watabou.input.PointerEvent.addPointerEvent(new com.watabou.input.PointerEvent(point.x,point.y,43,
                com.watabou.input.PointerEvent.Type.UP,com.watabou.input.PointerEvent.LEFT));
    }
    private static String maskHash(String mask)throws Exception{
        StringBuilder b=new StringBuilder();
        for(byte v:java.security.MessageDigest.getInstance("SHA-256").digest(mask.getBytes(StandardCharsets.US_ASCII)))
            b.append(String.format(java.util.Locale.ROOT,"%02x",v&255));
        return b.toString();
    }
    private final class Frame {
        final String stream;final long revision,generation,epoch,sequence,pending;
        final int dueSlot,actor,peer,depth,branch,ownCell,peerCell,width,height;final float nextTime;
        final String personalMask,renderMask;
        final CoopNativeClient.OwnActionReceipt receipt;
        Frame(JsonValue f,JsonValue own,JsonValue other,long pending,CoopNativeClient.OwnActionReceipt receipt) {
            stream=f.getString("stream");revision=f.getLong("revision");generation=f.getLong("floorGeneration");epoch=f.getLong("inputEpoch");
            sequence=f.getLong("lastSequence");this.pending=pending;dueSlot=f.getInt("dueSlot");
            depth=f.getInt("depth");branch=f.getInt("branch");actor=own.getInt("id");peer=other.getInt("id");
            nextTime=own.getFloat("nextTime");
            ownCell=own.getInt("cell");peerCell=other.getInt("cell");
            width=f.getInt("width");height=f.getInt("height");
            personalMask=f.getString("personalFov");renderMask=f.getString("renderFov");
            if(moveProbe){
                require(personalMask.length()==width*height&&renderMask.length()==width*height
                        &&f.getString("teamFov").equals(renderMask),"native-mode-masks");
                require(!hardcore||personalMask.equals(renderMask),"hardcore-personal-only");
                for(int i=0;i<personalMask.length();i++)
                    require(personalMask.charAt(i)!='1'||renderMask.charAt(i)=='1',"personal-visible-in-render");
            }
            this.receipt=receipt;
        }
        boolean exactReceipt(Frame before,String kind){
            return receipt!=null&&receipt.kind.name().equals(kind)
                    &&receipt.stream.equals(stream)&&receipt.generation==generation&&receipt.epoch==epoch
                    &&receipt.actorId==actor&&receipt.sequence==sequence&&receipt.sequence==before.sequence+1
                    &&receipt.revision>before.revision&&receipt.revision<=revision
                    &&receipt.nextTime>before.nextTime+0.0001f&&nextTime>=receipt.nextTime;
        }
        JSONObject moveJson(String state)throws Exception{
            return toJson(state).put("width",width).put("height",height).put("ownCell",ownCell)
                    .put("peerCell",peerCell).put("hardcore",hardcore)
                    .put("personalMaskSha",maskHash(personalMask)).put("renderMaskSha",maskHash(renderMask));
        }
        JSONObject toJson(String state) throws Exception {
            return new JSONObject().put("state",state).put("slot",slot).put("protocol",CoopNativeProtocol.VERSION)
                    .put("stream",stream).put("revision",revision).put("generation",generation).put("epoch",epoch)
                    .put("sequence",sequence).put("pending",pending).put("depth",depth).put("branch",branch)
                    .put("dueSlot",dueSlot).put("actor",actor).put("peer",peer).put("nextTime",nextTime);
        }
    }
}
