package com.shatteredpixel.shatteredpixeldungeon.android;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopConnectionInvite;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Gizmo;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene;
import com.shatteredpixel.shatteredpixeldungeon.testing.CoopDeviceFrameProbe;
import com.watabou.noosa.Game;
import java.io.File;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Test APK only. Actual AndroidLauncher, original application and GL scene. */
public final class CoopDeviceInstrumentation extends Instrumentation {
 private Bundle arguments;
 @Override public void onCreate(Bundle args){super.onCreate(args);arguments=args;start();}
 private interface RenderStep{void run()throws Exception;}
 private void render(RenderStep work)throws Exception{
  CountDownLatch done=new CountDownLatch(1);
  AtomicReference<Throwable> failure=new AtomicReference<>();
  Gdx.app.postRunnable(()->{try{work.run();}catch(Throwable t){failure.set(t);}finally{done.countDown();}});
  if(!done.await(10,TimeUnit.SECONDS))throw new AssertionError("actual Android GL thread stalled");
  if(failure.get()!=null)throw new AssertionError("Android GL assertion",failure.get());
 }
 // Use the real title/menu controls and normal clipboard confirmation, never a test login shortcut.
 private static Button menu(String id){
  if(Game.scene()==null)return null;
  for(Gizmo item:Game.scene().members)if(item instanceof Button){
   Button b=(Button)item;
   if(id.equals(b.agentMinControlId())&&b.exists&&b.isActive()&&b.isVisible())return b;
  }
  return null;
 }
 private static boolean selectFirst(String expected){
  if(Game.scene()==null)return false;
  java.util.List<Gizmo> members=Game.scene().members;
  for(int i=members.size()-1;i>=0;i--){
   Gizmo item=members.get(i);
   if(item instanceof WndOptions&&item.exists&&item.isVisible()){
    WndOptions modal=(WndOptions)item;
    Button[] controls=modal.agentMinCliOptionButtons();
    if(controls.length==0||!expected.equals(controls[0].agentMinControlText()))
     throw new AssertionError("unexpected invitation menu");
    if(!controls[0].isActive()||!controls[0].isVisible())return false;
    controls[0].agentMinActivate();
    return true;
   }
  }
  return false;
 }
 @Override public void onStart(){
  Bundle result=new Bundle();
  try{
   int seat=Integer.parseInt(arguments.getString("seat")),port=Integer.parseInt(arguments.getString("port"));
   String token=arguments.getString("token"), rawInvite=arguments.getString("invite");
   final CoopConnectionInvite invite=rawInvite==null?null:CoopConnectionInvite.parse(rawInvite);
   if(seat<0||seat>1||port<1||port>65535)throw new AssertionError("invalid isolated test arguments");
   if(invite==null){
    if(token==null||!token.matches("[0-9a-f]{64}"))throw new AssertionError("invalid plaintext fixture");
   }else if(token!=null||!"10.0.2.2".equals(invite.host())||invite.port()!=port||invite.slot()!=seat){
    throw new AssertionError("invalid routed TLS fixture");
   }
   Intent intent=new Intent(getTargetContext(),AndroidLauncher.class);
   intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   Activity activity=startActivitySync(intent);
   if(!(activity instanceof AndroidLauncher))throw new AssertionError("actual Android launcher missing");
   long deadline=SystemClock.elapsedRealtime()+180000;
   while(Gdx.app==null&&SystemClock.elapsedRealtime()<deadline)SystemClock.sleep(100);
   if(Gdx.app==null)throw new AssertionError("Android game not initialized");
   final boolean[] connected={false};
   final int[] step={0};
   File root=new File(getTargetContext().getFilesDir(),"coop-device-smoke");
   CoopDeviceFrameProbe probe=new CoopDeviceFrameProbe(seat,root);
   while(SystemClock.elapsedRealtime()<deadline){
    render(()->{
     if(!connected[0]){
      if(invite==null){
       if(Game.scene()!=null){CoopNativeScene.connect("127.0.0.1",port,"",seat,token);connected[0]=true;}
      }else {
       // Disposable first-run emulator: enter the ordinary title screen instead of creating a solo save.
       if(step[0]==0&&Game.scene()!=null){
        if(!(Game.scene() instanceof TitleScene))ShatteredPixelDungeon.switchNoFade(TitleScene.class);
        step[0]=1;
       }else if(step[0]==1&&Game.scene() instanceof TitleScene){
        Button b=menu("menu.coop");
        if(b!=null){
         Gdx.app.getClipboard().setContents(rawInvite);
         b.agentMinActivate();
         step[0]=2;
        }
       }else if(step[0]==2&&selectFirst("原版地牢联机（开发版）"))step[0]=3;
       else if(step[0]==3&&selectFirst("读取剪贴板邀请码"))step[0]=4;
       else if(step[0]==4&&selectFirst("确认连接")){
        Gdx.app.getClipboard().setContents("");
        step[0]=5;
        connected[0]=true;
       }
      }
     }else probe.tick();
    });
    if(probe.released()){
     result.putString("stream","PASS real Android launcher, rendered two-seat authority, map tap, HUD and RTT"+(invite==null?"":"; actual title clipboard invitation over routed TLS")+"\n");
     finish(Activity.RESULT_OK,result);return;
    }
    SystemClock.sleep(80);
   }
   throw new AssertionError("Android co-op acceptance timeout");
  }catch(Throwable failure){
   // Never dump credentials or the argument bundle.
   result.putString("stream","FAIL Android acceptance: "+failure.getClass().getSimpleName()+" (details withheld)\n");
   finish(Activity.RESULT_CANCELED,result);
  }
 }
}
