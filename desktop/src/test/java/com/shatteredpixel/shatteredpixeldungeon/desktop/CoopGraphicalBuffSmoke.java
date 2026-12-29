package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.utils.FileUtils;
import java.io.File;
import java.lang.reflect.Method;
import java.nio.file.*;
import static com.shatteredpixel.shatteredpixeldungeon.desktop.CoopGraphicalSeatSmoke.*;

/** Explicit status fixture on a real generated D1, two separate rendering JVMs.
 * Calls the same HUD tap handler as PointerArea; no physical device input claimed. */
public final class CoopGraphicalBuffSmoke {
    public static void main(String[] args)throws Exception{
        if("authority".equals(args[0])){
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Paths.get(args[1]),"0.3.2fix1",1006);
            try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE);
                CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                Buff.affect(run.party.heroes()[0],Haste.class,12);
                Buff.affect(run.party.heroes()[0],Stamina.class,30);
                Buff.affect(run.party.heroes()[1],Recharging.class,21);
                System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");
                server.serve(run);
            }
            return;
        }
        int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]);Path root=Paths.get(args[2]);
        Path profile=root.resolve("profile-"+slot);java.nio.file.Files.createDirectories(profile);
        String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral token");
        String base=profile.toAbsolutePath()+File.separator;
        Game.version="0.3.2fix1";Game.versionCode=1006;
        SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
        FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
        Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
        config.setTitle("Coop native status seat "+slot);
        if("1".equals(System.getenv("TPD_GRAPHICAL_PORTRAIT")))config.setWindowedMode(360,720);
        else config.setWindowedMode(900,600);
        config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
        Method tap=CoopNativeScene.class.getDeclaredMethod("statusTap",float.class,float.class);tap.setAccessible(true);
        Method partyTap=CoopNativeScene.class.getDeclaredMethod("partyStatusTap");partyTap.setAccessible(true);
        new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
            final long deadline=System.nanoTime()+45_000_000_000L;
            int phase=0,frames=0;float time;long sequence;
            @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
            @Override public void render(){
                super.render();
                try{
                    check(System.nanoTime()<deadline,"status UI timeout at "+phase);
                    if(phase==4){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                    if(!(Game.scene() instanceof CoopNativeScene))return;
                    CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                    if(f==null||f.getBoolean("paused"))return;
                    int icon=slot==0?BuffIndicator.HASTE:BuffIndicator.RECHARGING,idx=-1,n=0,own=0,foreign=0;
                    for(JsonValue r:f.get("selfBuffDetails")){
                        if(r.getInt("icon")==icon)own++;
                        else if(r.getInt("icon")== (slot==0?BuffIndicator.RECHARGING:BuffIndicator.HASTE))foreign++;
                    }
                    for(JsonValue i:f.get("selfBuffIcons")){if(i.asInt()==icon)idx=n;n++;}
                    check(own==(slot==0?2:1)&&foreign==0&&idx>=0&&idx<12,"own icons and individual statuses");
                    if(phase==0){
                        time=f.getFloat("time");sequence=f.getLong("lastSequence");
                        tap.invoke(scene,32f+8*(idx%6),16f+8*(idx/6));
                        phase=1;frames=0;return;
                    }
                    check(time==f.getFloat("time")&&sequence==f.getLong("lastSequence"),"inspection does not spend or submit action");
                    if(phase==1){
                        CoopNativeScene.BuffDetailsWindow w=window(scene,CoopNativeScene.BuffDetailsWindow.class);
                        check(w.displayedRows()==own,"actual popup shows all same-icon rows");
                        if(++frames<3)return;
                        check(rendered(),"rendered status popup");capture(root,"game-D1-buff-seat-"+slot);
                        gesture(button(w,"关闭"),"onClick");
                        scene.showBuffDetails(-1);phase=2;frames=0;return;
                    }
                    if(phase==2){
                        CoopNativeScene.BuffDetailsWindow w=window(scene,CoopNativeScene.BuffDetailsWindow.class);
                        check(w.displayedRows()==f.get("selfBuffDetails").size,"all-status list stays personal");
                        if(++frames<3)return;
                        capture(root,"game-D1-all-buffs-seat-"+slot);
                        gesture(button(w,"关闭"),"onClick");
                        partyTap.invoke(scene);phase=3;frames=0;return;
                    }
                    WndOptions party=window(scene,WndOptions.class);
                    check("跟随队友".equals(party.agentMinCliOptionButtons()[0].agentMinControlText()),"explicit active-party follow option");
                    CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                    if(client.rttMillis()<0||++frames<3)return;
                    capture(root,"game-D1-party-status-seat-"+slot);
                    check(party.agentMinSelectOption(1),"close party inspection without silently following");
                    String receipt=f.getString("stream")+" "+hero(f,0).getInt("cell")+" "+hero(f,1).getInt("cell")+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis();
                    Path temporary=root.resolve("buff-result-"+slot);
                    java.nio.file.Files.write(temporary,receipt.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    java.nio.file.Files.move(temporary,root.resolve("seat-"+slot+".done"),StandardCopyOption.ATOMIC_MOVE);phase=4;
                    System.out.println("PASS live native status icon, owner details, same-icon rows, all-status list, party status inspection, no input/time spend, seat "+slot);
                }catch(Throwable e){e.printStackTrace();System.exit(1);}
            }
        },config);
    }
}
