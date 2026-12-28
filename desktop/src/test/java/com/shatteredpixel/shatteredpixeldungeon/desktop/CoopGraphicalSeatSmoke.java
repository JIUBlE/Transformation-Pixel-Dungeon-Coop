package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.ScreenUtils;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.watabou.noosa.Game;
import com.watabou.utils.FileUtils;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.HashSet;
import java.util.Map;

/** A real LWJGL render context and the shipping co-op scene. Each seat is a
 * separate JVM. Test-only reflection observes the rendered projection and calls
 * the same tap handler as the map pointer; it never mutates authority state. */
public final class CoopGraphicalSeatSmoke {
    static Field field(String name)throws Exception{
        Field f=CoopNativeScene.class.getDeclaredField(name);f.setAccessible(true);return f;
    }
    static void check(boolean condition,String label){if(!condition)throw new AssertionError(label);}
    static JsonValue hero(JsonValue frame,int slot){
        for(JsonValue e:frame.get("entities"))if(e.getInt("slot",-1)==slot)return e;
        throw new AssertionError("missing graphical hero "+slot);
    }
    static int safeStep(JsonValue frame,int slot){
        int width=frame.getInt("width"),height=frame.getInt("height"),pos=hero(frame,slot).getInt("cell");
        HashSet<Integer> occupied=new HashSet<>();for(JsonValue e:frame.get("entities"))occupied.add(e.getInt("cell"));
        for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
            int x=pos%width+dx,y=pos/width+dy,cell=x+y*width;
            if(x<=0||y<=0||x>=width-1||y>=height-1||occupied.contains(cell)||frame.getString("renderFov").charAt(cell)!='1')continue;
            int t=frame.get("terrain").getInt(cell);
            if(t==Terrain.EMPTY||t==Terrain.EMPTY_DECO||t==Terrain.GRASS||t==Terrain.HIGH_GRASS)return cell;
        }
        throw new AssertionError("no visible safe step");
    }
    static boolean rendered(){
        byte[] pixels=ScreenUtils.getFrameBufferPixels(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight(),false);
        if(pixels.length<4)return false;
        for(int i=4;i+3<pixels.length;i+=64)if(pixels[i]!=pixels[0]||pixels[i+1]!=pixels[1]||pixels[i+2]!=pixels[2])return true;
        return false;
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=3)throw new IllegalArgumentException("port slot private-test-directory");
        int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]);
        Path root=Paths.get(args[2]).toAbsolutePath();Files.FileType fileType=Files.FileType.Absolute;
        Path profile=root.resolve("profile-"+slot);java.nio.file.Files.createDirectories(profile);
        String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral test seat token");
        String base=profile.toString()+File.separator;
        Game.version="0.3.2fix1";Game.versionCode=1006;
        SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,fileType)));
        FileUtils.setDefaultFileProperties(fileType,base);
        Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
        config.setTitle("Coop graphics test seat "+slot);config.setWindowedMode(900,600);
        config.setPreferencesConfig(base,fileType);config.disableAudio(true);config.setForegroundFPS(30);
        config.setInitialVisible(true);
        Field shown=field("shown"),drawn=field("drawn"),pending=field("pending"),client=field("client");
        Method tap=CoopNativeScene.class.getDeclaredMethod("tap",int.class);tap.setAccessible(true);
        final long deadline=System.nanoTime()+90_000_000_000L;
        new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){
            @Override public void updateSystemUI(){}
        }){
            int[] origin;
            int intended=-1,renderFrames=0;
            long sentAt=-1;
            boolean complete=false;
            @Override public void create(){
                super.create();
                CoopNativeScene.connect("127.0.0.1",port,"",slot,token);
            }
            @Override public void render(){
                super.render();
                try{
                    check(System.nanoTime()<deadline,"graphical seat timeout");
                    if(complete){
                        if(java.nio.file.Files.exists(root.resolve("stop")))finish();
                        return;
                    }
                    if(!(Game.scene() instanceof CoopNativeScene))return;
                    CoopNativeScene projection=(CoopNativeScene)Game.scene();
                    JsonValue frame=(JsonValue)shown.get(projection);
                    if(frame==null||frame.getBoolean("paused"))return;
                    check(frame.getInt("slot")==slot&&frame.getInt("depth")==1,"real authenticated D1 view");
                    int[] cells={hero(frame,0).getInt("cell"),hero(frame,1).getInt("cell")};
                    if(origin==null){
                        origin=cells.clone();
                        java.nio.file.Files.createFile(root.resolve("seat-"+slot+".ready"));
                    }
                    if(!java.nio.file.Files.exists(root.resolve("seat-"+(1-slot)+".ready")))return;
                    if(cells[slot]!=origin[slot]){
                        check(intended>=0&&cells[slot]==intended,"rendered seat uses committed movement");
                    }else if(intended>=0&&pending.getLong(projection)<0&&frame.getLong("revision")>sentAt)
                        throw new AssertionError("graphical map action was not committed");
                    if(cells[0]!=origin[0]&&cells[1]!=origin[1]){
                        Map<?,?> sprites=(Map<?,?>)drawn.get(projection);
                        check(sprites.containsKey(hero(frame,slot).getInt("id")),"own hero sprite in real map");
                        CoopNativeClient connection=(CoopNativeClient)client.get(projection);
                        if(++renderFrames<3||connection.rttMillis()<0)return;
                        check(rendered(),"real framebuffer contains drawn content");
                        // No credential or environment is recorded.
                        String result=frame.getString("stream")+" "+cells[0]+" "+cells[1]+" "+slot+" "+frame.getLong("revision")+" "+connection.rttMillis();
                        java.nio.file.Files.write(root.resolve("seat-"+slot+".done"),result.getBytes(StandardCharsets.UTF_8),StandardOpenOption.CREATE_NEW);
                        complete=true;
                        System.out.println("PASS rendered seat "+slot+" authoritative movement, sprite and RTT");
                        return;
                    }
                    if(frame.getInt("dueSlot")!=slot||pending.getLong(projection)>=0)return;
                    if(intended<0){
                        intended=safeStep(frame,slot);sentAt=frame.getLong("revision");tap.invoke(projection,intended);
                    }else if(cells[slot]!=origin[slot])projection.send(Kind.WAIT,-1,0);
                }catch(Throwable failure){failure.printStackTrace(System.err);System.exit(1);}
            }
        },config);
        check(java.nio.file.Files.exists(root.resolve("seat-"+slot+".done")),"graphical client exited before acceptance");
    }
}
