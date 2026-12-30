package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCoopNativeItems;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.utils.FileUtils;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.desktop.CoopGraphicalSeatSmoke.*;

/** Real bag, cancellation, native personal blessing and shared well pickup. */
public final class CoopGraphicalAnkhSmoke {
    private static JsonValue item(JsonValue f,String type){
        for(JsonValue row:f.get("inventory"))if(type.equals(row.getString("knownType","")))return row;
        return null;
    }
    private static int ankhs(JsonValue f,boolean blessed){
        int n=0;
        for(JsonValue row:f.get("inventory"))if("Ankh".equals(row.getString("knownType",""))
                &&row.getBoolean("ankhBlessed")==blessed)n+=row.getInt("quantity");
        return n;
    }
    private static boolean water(JsonValue f,String volume){
        JsonValue w=item(f,"Waterskin");return w!=null&&w.getString("displayName").contains(volume);
    }
    private static void choose(CoopNativeScene scene,String label){
        WndOptions options=window(scene,WndOptions.class);
        Button[] buttons=options.agentMinCliOptionButtons();
        for(int i=0;i<buttons.length;i++)if(label.equals(buttons[i].agentMinControlText())){
            check(options.agentMinSelectOption(i),"actual Ankh menu choice "+label);return;
        }
        throw new AssertionError("missing Ankh menu choice "+label);
    }
    private static void open(CoopNativeScene scene,JsonValue f,boolean newBag)throws Exception{
        int index=0;
        for(JsonValue row:f.get("inventory")){
            if("Ankh".equals(row.getString("knownType",""))&&!row.getBoolean("ankhBlessed"))break;
            index++;
        }
        check(index<f.get("inventory").size,"own unblessed Ankh");
        if(newBag){
            gesture(button(scene,"背包"),"onClick");
            for(int i=0;i<index/4;i++)gesture(button(window(scene,WndCoopNativeItems.class),"下一页"),"onClick");
        }
        WndCoopNativeItems bag=window(scene,WndCoopNativeItems.class);
        int left=index%4;
        for(Gizmo g:bag.members)if(g instanceof RedButton&&"操作".equals(((RedButton)g).text())&&left--==0){
            gesture((RedButton)g,"onClick");return;
        }
        throw new AssertionError("missing real Ankh inventory row");
    }
    private static void ground(JsonValue heap){
        check(heap!=null&&heap.getInt("image")==ItemSpriteSheet.ANKH
                &&heap.getInt("pickupSlotMask")==3&&heap.getInt("itemHandle")>0,"native shared physical ground Ankh");
    }
    public static void main(String[] args)throws Exception{
        if("authority".equals(args[0])){
            int thrower=Integer.parseInt(args[2]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Paths.get(args[1]),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS);
                CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                CoopHuntressSmoke.AnkhSmoke.fixture(r,thrower);
                System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");server.serve(r);
            }return;
        }
        int port=Integer.parseInt(args[0]),seat=Integer.parseInt(args[1]),thrower=Integer.parseInt(args[3]);
        Path root=Paths.get(args[2]),profile=root.resolve("profile-"+seat);
        java.nio.file.Files.createDirectories(profile);
        String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral token");
        String base=profile.toAbsolutePath()+File.separator;
        Game.version="0.3.2fix1";Game.versionCode=1006;
        SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
        FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
        Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
        config.setTitle("Native Ankh seat "+seat);config.setWindowedMode(seat==0?360:900,seat==0?720:600);
        config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
        Method tap=CoopNativeScene.class.getDeclaredMethod("tap",int.class);tap.setAccessible(true);
        Field pending=field("pending"),aim=field("zapHandle");
        new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
            final long deadline=System.nanoTime()+110_000_000_000L;
            final boolean throwing=seat==thrower;
            int phase=0,settled=0,well=-1,handle=-1;long sequence;float nextTime;
            @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",seat,token);}
            @Override public void render(){
                super.render();
                try{
                    check(System.nanoTime()<deadline,"native Ankh graphical timeout seat "+seat+" phase "+phase);
                    if(phase==6){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                    if(!(Game.scene() instanceof CoopNativeScene))return;
                    CoopNativeScene scene=(CoopNativeScene)Game.scene();
                    JsonValue f=scene.frame();if(f==null||f.getBoolean("paused"))return;
                    CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                    if(client==null||!client.ready()||client.latest().getLong("revision")!=f.getLong("revision"))return;
                    boolean idle=pending.getLong(scene)<0,ready=idle&&f.getInt("dueSlot")==seat;
                    if(well<0)well=hero(f,thrower).getInt("cell")+1;
                    JsonValue heap=heapAt(f,well);
                    if(phase==0&&ready){
                        JsonValue own=item(f,"Ankh");
                        check(own!=null&&own.getBoolean("ankhBlessAllowed")&&own.getBoolean("throwItemAllowed")
                                &&ankhs(f,false)==1&&ankhs(f,true)==0&&water(f,throwing?"24/35":"20/20"),"private native item and original dew capacity");
                        int terrain=f.get("terrain").getInt(well);
                        check(terrain==Terrain.WELL||!throwing&&terrain==Terrain.EMPTY_WELL,"controlled real Health well");
                        handle=own.getInt("handle");sequence=f.getLong("lastSequence");nextTime=hero(f,seat).getFloat("nextTime");
                        open(scene,f,true);choose(scene,"祝福十字架 · 20滴露水");phase=1;return;
                    }
                    if(phase==1){
                        if(++settled<6)return;
                        capture(root,"game-Ankh-cancel-seat-"+seat);choose(scene,"取消");
                        check(pending.getLong(scene)<0,"cancel must not submit a native action");phase=2;return;
                    }
                    if(phase==2&&ready){
                        check(f.getLong("lastSequence")==sequence&&hero(f,seat).getFloat("nextTime")==nextTime
                                &&ankhs(f,false)==1&&water(f,throwing?"24/35":"20/20"),"cancel wastes neither dew nor turn");
                        open(scene,f,false);
                        if(throwing){
                            choose(scene,"投向生命之井");check(aim.getInt(scene)==handle,"actual native Ankh map aiming");
                            tap.invoke(scene,hero(f,seat).getInt("cell"));
                            check(pending.getLong(scene)<0&&aim.getInt(scene)==handle,"invalid ordinary target never submits");
                            tap.invoke(scene,well);
                        }else{choose(scene,"祝福十字架 · 20滴露水");choose(scene,"祝福");}
                        check(pending.getLong(scene)>=0,"real GUI action submitted");phase=3;return;
                    }
                    if(phase==3&&idle){
                        if(throwing){
                            if(ankhs(f,false)!=0)return;
                            check(ankhs(f,true)==0&&water(f,"24/35")&&f.get("terrain").getInt(well)==Terrain.EMPTY_WELL,
                                    "well transforms physical Ankh, no personal dew charge");
                            if(heap!=null)ground(heap);
                            capture(root,"game-Ankh-well-seat-"+seat);phase=4;return;
                        }else{
                            if(ankhs(f,true)!=1)return;
                            JsonValue own=item(f,"Ankh");
                            check(ankhs(f,false)==0&&water(f,"0/20")&&!own.getBoolean("ankhBlessAllowed")
                                    &&!own.getBoolean("throwItemAllowed"),"personal blessing, no duplicate action");
                            capture(root,"game-Ankh-blessed-seat-"+seat);phase=4;return;
                        }
                    }
                    if(phase==4){
                        if(throwing){
                            if(java.nio.file.Files.exists(root.resolve("ankh-received"))&&heap==null){
                                check(ankhs(f,false)==0&&ankhs(f,true)==0&&water(f,"24/35"),"no duplicate or dew charge");
                                marker(root,"ankh-complete-"+seat,"ok");phase=5;return;
                            }
                            if(ready)check(scene.send(Kind.WAIT,-1,0),"wait for partner pickup");
                        }else{
                            if(ankhs(f,true)==2){
                                check(ankhs(f,false)==0&&water(f,"0/20")&&heap==null&&hero(f,seat).getInt("cell")==well,
                                        "native pickup, both physical ankhs only in receiver bag");
                                capture(root,"game-Ankh-shared-pickup-seat-"+seat);marker(root,"ankh-received","ok");
                                marker(root,"ankh-complete-"+seat,"ok");phase=5;return;
                            }
                            if(ready){
                                if(heap==null)check(scene.send(Kind.WAIT,-1,0),"wait for partner's well throw");
                                else{ground(heap);tap.invoke(scene,well);}
                            }
                        }
                    }
                    if(phase==5){
                        if(both(root,"ankh-complete")&&client.rttMillis()>=0){
                            int a=hero(f,0).getInt("cell"),b=hero(f,1).getInt("cell");
                            marker(root,"seat-"+seat+".done",f.getString("stream")+" "+a+" "+b+" "+seat+" "+f.getLong("revision")+" "+client.rttMillis());
                            phase=6;System.out.println("PASS native GL Ankh cancel, personal blessing or well and shared pickup seat "+seat);return;
                        }
                        if(ready&&!both(root,"ankh-complete"))check(scene.send(Kind.WAIT,-1,0),"completed seat waits for partner");
                    }
                }catch(Throwable error){error.printStackTrace();System.exit(2);}
            }
        },config);
    }
}
