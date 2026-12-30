package com.shatteredpixel.shatteredpixeldungeon.testing;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.ScreenUtils;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient;
import com.shatteredpixel.shatteredpixeldungeon.ui.HealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** TEST ONLY: real GL scene and normal map tap. Never packaged in the game. */
public final class CoopDeviceFrameProbe {
 private final int seat;
 private final File root;
 private final Field shown,pending,drawn,client,selfHealth,headHealth;
 private final Method tap;
 private int[] origin;
 private int intended=-1,frames=0;
 private long sentAt=-1;
 private boolean done;
 public CoopDeviceFrameProbe(int seat,File root)throws Exception{
  require(seat==0||seat==1,"authenticated seat");this.seat=seat;this.root=root;
  require(root.isDirectory()||root.mkdirs(),"test proof directory");
  shown=field("shown");pending=field("pending");drawn=field("drawn");
  client=field("client");selfHealth=field("selfHealthText");headHealth=field("headHealth");
  tap=CoopNativeScene.class.getDeclaredMethod("tap",int.class);tap.setAccessible(true);
 }
 private static Field field(String n)throws Exception{
  Field f=CoopNativeScene.class.getDeclaredField(n);f.setAccessible(true);return f;
 }
 private static void require(boolean yes,String label){if(!yes)throw new AssertionError(label);}
 private static JsonValue hero(JsonValue f,int seat){
  for(JsonValue e:f.get("entities"))if(e.getInt("slot",-1)==seat)return e;
  throw new AssertionError("missing authorized hero");
 }
 private static int[] cells(JsonValue f){return new int[]{hero(f,0).getInt("cell"),hero(f,1).getInt("cell")};}
 private static boolean safe(JsonValue f,int cell){
  int t=f.get("terrain").getInt(cell);
  if(f.getString("personalFov").charAt(cell)!='1'||(t!=Terrain.EMPTY&&t!=Terrain.EMPTY_DECO
   &&t!=Terrain.GRASS&&t!=Terrain.HIGH_GRASS&&t!=Terrain.EMPTY_SP&&t!=Terrain.EMBERS))return false;
  for(JsonValue e:f.get("entities"))if(e.getInt("cell")==cell)return false;
  for(JsonValue h:f.get("heaps"))if(h.getInt("cell")==cell)return false;
  JsonValue hazards=f.get("hazards");
  for(int i=0;i<hazards.size;i+=2)if(hazards.getInt(i)==cell)return false;
  return true;
 }
 private int step(JsonValue f){
  int w=f.getInt("width"),h=f.getInt("height"),p=hero(f,seat).getInt("cell");
  for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
   int x=p%w+dx,y=p/w+dy,c=x+y*w;
   if(x>0&&x<w-1&&y>0&&y<h-1&&safe(f,c))return c;
  }
  throw new AssertionError("native floor has no disclosed safe adjacent movement");
 }
 private void mark(String name,String value)throws Exception{
  File tmp=new File(root,name+".tmp"),out=new File(root,name);
  try(FileOutputStream stream=new FileOutputStream(tmp)){
   stream.write(value.getBytes(StandardCharsets.UTF_8));stream.getFD().sync();
  }
  require(tmp.renameTo(out),"atomic proof "+name);
 }
 public boolean released(){return done&&new File(root,"release").isFile();}
 public boolean done(){return done;}
 /** Called on the actual GL thread. */
 public void tick()throws Exception{
  if(done||!(Game.scene() instanceof CoopNativeScene))return;
  CoopNativeScene scene=(CoopNativeScene)Game.scene();
  JsonValue f=(JsonValue)shown.get(scene);
  if(f==null||f.getBoolean("paused"))return;
  require(f.getInt("slot")==seat&&f.getInt("depth")==1,"real authenticated D1");
  require(!f.getBoolean("spectator"),"actual living player");
  int[] pos=cells(f);
  if(origin==null){origin=pos.clone();mark("ready",origin[0]+","+origin[1]);}
  if(!new File(root,"go").isFile())return;
  if(pos[seat]!=origin[seat])require(intended>=0&&pos[seat]==intended,"authority committed map tap");
  else if(intended>=0&&pending.getLong(scene)<0&&f.getLong("revision")>sentAt)
   throw new AssertionError("native tap not committed");
  if(pos[0]!=origin[0]&&pos[1]!=origin[1]){
   CoopNativeClient c=(CoopNativeClient)client.get(scene);
   if(!c.ready()||c.rttMillis()<0||++frames<3)return;
   Map<?,?> sprites=(Map<?,?>)drawn.get(scene),heads=(Map<?,?>)headHealth.get(scene);
   JsonValue me=hero(f,seat);
   int own=me.getInt("id"),mate=hero(f,1-seat).getInt("id");
   require(sprites.containsKey(own),"own native hero sprite");
   require(!heads.containsKey(own),"own HP belongs on self HUD");
   if(sprites.containsKey(mate)){
    Object badge=heads.get(mate);require(badge!=null,"visible teammate head HP");
    Field barField=badge.getClass().getDeclaredField("bar");barField.setAccessible(true);
    HealthBar bar=(HealthBar)barField.get(badge);Image sprite=(Image)sprites.get(mate);
    require(Math.abs(bar.top()-(sprite.y-2))<.01,"teammate HP aligned above sprite");
   }
   RenderedTextBlock hp=(RenderedTextBlock)selfHealth.get(scene);
   require(hp.text().equals(me.getInt("hp")+(me.getInt("shield")>0?"+"+me.getInt("shield"):"")+"/"+me.getInt("maxHp")),"real own status HUD");
   int w=Gdx.graphics.getBackBufferWidth(),h=Gdx.graphics.getBackBufferHeight();
   byte[] pixels=ScreenUtils.getFrameBufferPixels(0,0,w,h,false);boolean varied=false;
   for(int i=4;i+3<pixels.length;i+=64)if(pixels[i]!=pixels[0]||pixels[i+1]!=pixels[1]||pixels[i+2]!=pixels[2]){varied=true;break;}
   require(varied,"actual rendered framebuffer");
   Pixmap pix=ScreenUtils.getFrameBufferPixmap(0,0,w,h);
   try{PixmapIO.writePNG(new FileHandle(new File(root,"gameplay.png")),pix,6,true);}finally{pix.dispose();}
   mark("done",seat+","+pos[0]+","+pos[1]);done=true;return;
  }
  if(f.getInt("dueSlot")!=seat||pending.getLong(scene)>=0)return;
  if(intended<0){intended=step(f);sentAt=f.getLong("revision");tap.invoke(scene,intended);}
  else if(pos[seat]!=origin[seat])scene.send(Kind.WAIT,-1,0);
 }
}
