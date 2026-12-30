package com.shatteredpixel.shatteredpixeldungeon.android;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import com.badlogic.gdx.Gdx;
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
 @Override public void onStart(){
  Bundle result=new Bundle();
  try{
   int seat=Integer.parseInt(arguments.getString("seat")),port=Integer.parseInt(arguments.getString("port"));
   String token=arguments.getString("token");
   if(seat<0||seat>1||port<1||port>65535||token==null||!token.matches("[0-9a-f]{64}"))
    throw new AssertionError("invalid isolated test arguments");
   Intent intent=new Intent(getTargetContext(),AndroidLauncher.class);
   intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   Activity activity=startActivitySync(intent);
   if(!(activity instanceof AndroidLauncher))throw new AssertionError("actual Android launcher missing");
   long deadline=SystemClock.elapsedRealtime()+180000;
   while(Gdx.app==null&&SystemClock.elapsedRealtime()<deadline)SystemClock.sleep(100);
   if(Gdx.app==null)throw new AssertionError("Android game not initialized");
   final boolean[] connected={false};
   File root=new File(getTargetContext().getFilesDir(),"coop-device-smoke");
   CoopDeviceFrameProbe probe=new CoopDeviceFrameProbe(seat,root);
   while(SystemClock.elapsedRealtime()<deadline){
    render(()->{
     if(!connected[0]){
      if(Game.scene()!=null){CoopNativeScene.connect("127.0.0.1",port,"",seat,token);connected[0]=true;}
     }else probe.tick();
    });
    if(probe.released()){
     result.putString("stream","PASS real Android launcher, rendered two-seat authority, map tap, HUD and RTT\n");
     finish(Activity.RESULT_OK,result);return;
    }
    SystemClock.sleep(80);
   }
   throw new AssertionError("Android co-op acceptance timeout");
  }catch(Throwable failure){
   // Never dump credentials or the argument bundle.
   result.putString("stream","FAIL Android acceptance: "+failure.getClass().getSimpleName()+": "+failure.getMessage()+"\n");
   finish(Activity.RESULT_CANCELED,result);
  }
 }
}
