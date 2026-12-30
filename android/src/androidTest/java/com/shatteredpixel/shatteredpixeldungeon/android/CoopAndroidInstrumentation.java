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
            writeReceipt("ready",initial.toJson("ready"));
            phase="host-action-barrier";
            await(() -> marker("go"),150000);
            phase="native-wait-click";
            Frame before=awaitValue(() -> gl(() -> {
                Frame f=readFrame(true);
                if(f==null)return null;
                CoopNativeScene scene=(CoopNativeScene)Game.scene();
                if(f.dueSlot!=slot)return null;
                if(!activate(scene,"coop.wait"))return null;
                long pending=field("pending").getLong(scene);
                Object kind=field("pendingKind").get(scene);
                require(pending==f.sequence+1&&kind!=null&&"WAIT".equals(kind.toString()),"wait-enqueued");
                return f;
            }),UI_TIMEOUT_MS);
            phase="authoritative-wait";
            Frame after=awaitValue(() -> gl(() -> {
                Frame f=readFrame(false);
                if(f==null)return null;
                require(f.stream.equals(before.stream)&&f.generation==before.generation&&f.epoch==before.epoch&&f.actor==before.actor,"same-world");
                // The client retains one exact validated own HERO commit even
                // when several accepted actor events are rendered in one update.
                // Still require the current scene's settled actor clock/sequence.
                if(f.sequence==before.sequence+1&&f.revision>before.revision&&f.nextTime>before.nextTime+0.0001f
                        &&f.pending<0&&f.exactWaitReceipt(before))return f;
                return null;
            }),UI_TIMEOUT_MS);
            JSONObject done=after.toJson("wait-committed");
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
            done.put("exactAuthorityWaitReceipt",true);
            writeReceipt("committed",done);
            phase="peer-stays-connected";
            // Two-phase shutdown: both seats first acknowledge the host's
            // release marker while still connected, then both stay alive
            // until the host has checked both exact acknowledgments. A slow
            // content-provider transfer to the other device cannot cause the
            // first instrumentation to disconnect prematurely.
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
                    return released;
                });
            },150000);
            phase="release-acknowledgment";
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
    private final class Frame {
        final String stream;final long revision,generation,epoch,sequence,pending;
        final int dueSlot,actor,peer,depth,branch;final float nextTime;
        final CoopNativeClient.OwnActionReceipt receipt;
        Frame(JsonValue f,JsonValue own,JsonValue other,long pending,CoopNativeClient.OwnActionReceipt receipt) {
            stream=f.getString("stream");revision=f.getLong("revision");generation=f.getLong("floorGeneration");epoch=f.getLong("inputEpoch");
            sequence=f.getLong("lastSequence");this.pending=pending;dueSlot=f.getInt("dueSlot");
            depth=f.getInt("depth");branch=f.getInt("branch");actor=own.getInt("id");peer=other.getInt("id");
            nextTime=own.getFloat("nextTime");
            this.receipt=receipt;
        }
        boolean exactWaitReceipt(Frame before){
            return receipt!=null&&receipt.kind==com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind.WAIT
                    &&receipt.stream.equals(stream)&&receipt.generation==generation&&receipt.epoch==epoch
                    &&receipt.actorId==actor&&receipt.sequence==sequence&&receipt.sequence==before.sequence+1
                    &&receipt.revision>before.revision&&receipt.revision<=revision
                    &&receipt.nextTime>before.nextTime+0.0001f&&nextTime>=receipt.nextTime;
        }
        JSONObject toJson(String state) throws Exception {
            return new JSONObject().put("state",state).put("slot",slot).put("protocol",CoopNativeProtocol.VERSION)
                    .put("stream",stream).put("revision",revision).put("generation",generation).put("epoch",epoch)
                    .put("sequence",sequence).put("pending",pending).put("depth",depth).put("branch",branch)
                    .put("dueSlot",dueSlot).put("actor",actor).put("peer",peer).put("nextTime",nextTime);
        }
    }
}
