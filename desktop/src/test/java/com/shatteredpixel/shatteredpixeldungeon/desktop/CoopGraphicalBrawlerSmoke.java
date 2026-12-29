package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.PrecognitiveEye;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCoopNativeItems;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.utils.FileUtils;
import java.io.File;
import java.lang.reflect.*;
import java.nio.file.*;
import static com.shatteredpixel.shatteredpixeldungeon.desktop.CoopGraphicalSeatSmoke.*;

/** Explicit real D1 equipment fixture. Actual client menus and quickslot input,
 * native ring equip/toggle, no synthetic clock or buff assignment. */
public final class CoopGraphicalBrawlerSmoke {
    static JsonValue ring(JsonValue frame){
        for(JsonValue item:frame.get("inventory"))if("RingOfForce".equals(item.getString("knownType","")))return item;
        throw new AssertionError("missing owner ring");
    }
    static void choose(CoopNativeScene scene,String label){
        WndOptions menu=window(scene,WndOptions.class);
        com.shatteredpixel.shatteredpixeldungeon.ui.Button[] buttons=menu.agentMinCliOptionButtons();
        for(int i=0;i<buttons.length;i++)if(label.equals(buttons[i].agentMinControlText())){
            check(menu.agentMinSelectOption(i),"actual ring menu "+label);return;
        }
        throw new AssertionError("missing ring option "+label);
    }
    public static void main(String[] args)throws Exception{
        if("authority".equals(args[0])){
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Paths.get(args[1]),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.DUELIST,HeroClass.DUELIST);
                CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                for(Mob m:r.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                for(Hero h:r.party.heroes()){
                    RingOfForce ring=new RingOfForce();ring.level(2);ring.identify();
                    check(ring.collect(h.belongings.backpack),"known physical ring fixture");
                    h.quickSlots().setSlot(2,ring);
                }
                r.party.refreshVision();
                System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");
                server.serve(r);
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
        config.setTitle("Coop native Brawler seat "+slot);
        if("1".equals(System.getenv("TPD_GRAPHICAL_PORTRAIT")))config.setWindowedMode(360,720);
        else config.setWindowedMode(900,600);
        config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
        Method quick=CoopNativeScene.class.getDeclaredMethod("useQuickSlot",int.class);quick.setAccessible(true);
        Field pending=field("pending");
        new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
            final long deadline=System.nanoTime()+85_000_000_000L;
            int phase=0,settled=0,a=-1,b=-1;
            float instant;
            @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
            @Override public void render(){
                super.render();
                try{
                    check(System.nanoTime()<deadline,"Brawler graphical timeout phase "+phase);
                    if(phase==5){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                    if(!(Game.scene() instanceof CoopNativeScene))return;
                    CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                    if(f==null||f.getBoolean("paused"))return;
                    int pa=hero(f,0).getInt("cell"),pb=hero(f,1).getInt("cell");
                    if(a<0){a=pa;b=pb;}
                    check(a==pa&&b==pb,"ring actions never move either hero");
                    JsonValue item=ring(f);CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                    boolean ready=f.getInt("dueSlot")==slot&&pending.getLong(scene)<0&&client.ready()
                            &&client.latest().getLong("revision")==f.getLong("revision");
                    if(phase==0&&ready){
                        check(!item.getBoolean("brawlerAllowed")&&item.getInt("quickSlot")==2,"un-equipped ring quickslot");
                        quick.invoke(scene,2);choose(scene,"装备 · 戒指");phase=1;return;
                    }
                    if(phase==1&&ready&&item.getBoolean("brawlerAllowed")){
                        instant=f.getFloat("decisionTime");
                        gesture(button(scene,"背包"),"onClick");
                        window(scene,WndCoopNativeItems.class).openHandle(item.getInt("handle"));
                        choose(scene,"开启拳击架势");phase=2;return;
                    }
                    if(phase==2&&item.getBoolean("brawlerActive")&&ready){
                        check(f.getFloat("decisionTime")==instant,"bag stance no elapsed native time");
                        boolean icon=false;
                        for(JsonValue i:f.get("selfBuffIcons"))if(i.asInt()==BuffIndicator.DUEL_BRAWL)icon=true;
                        check(icon,"actual owner Brawler HUD icon");
                        if(++settled<9)return;
                        capture(root,"game-D1-brawler-active-seat-"+slot);
                        quick.invoke(scene,2);phase=3;return;
                    }
                    if(phase==3&&!item.getBoolean("brawlerActive")&&ready){
                        check(f.getFloat("decisionTime")==instant,"quickslot stance cancellation no elapsed native time");
                        for(JsonValue i:f.get("selfBuffIcons"))check(i.asInt()!=BuffIndicator.DUEL_BRAWL,"inactive stance icon removed");
                        capture(root,"game-D1-brawler-off-seat-"+slot);
                        marker(root,"brawler-complete-"+slot,"ok");phase=4;return;
                    }
                    if(phase==4){
                        if(both(root,"brawler-complete")&&client.rttMillis()>=0){
                            marker(root,"seat-"+slot+".done",f.getString("stream")+" "+a+" "+b+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis());
                            phase=5;System.out.println("PASS native GL ring equipment, bag stance, quickslot cancel and native buff indicator seat "+slot);return;
                        }
                        // The other seat may still need its real equipment recovery.
                        if(ready&&!both(root,"brawler-complete"))check(scene.send(Kind.WAIT,-1,0),"completed seat waits for partner");
                    }
                }catch(Throwable e){e.printStackTrace();System.exit(2);}
            }
        },config);
    }

    /** Two real portrait/landscape clients: original bag + fast slot + buff popup. */
    public static final class EyeGraphicalSmoke {
        private static JsonValue eye(JsonValue f){
            for(JsonValue i:f.get("inventory"))if("PrecognitiveEye".equals(i.getString("knownType","")))return i;
            throw new AssertionError("missing native eye");
        }
        public static void main(String[] args)throws Exception{
            if("authority".equals(args[0])){
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Paths.get(args[1]),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE);
                    CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                    for(Mob m:r.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    for(Hero h:r.party.heroes()){
                        PrecognitiveEye t=new PrecognitiveEye();t.identify(false);t.level(1);t.fillBattleCharge();
                        check(t.collect(h.belongings.backpack),"real eye fixture");h.quickSlots().setSlot(2,t);
                    }
                    r.party.refreshVision();
                    System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");
                    server.serve(r);
                }return;
            }
            int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]);Path root=Paths.get(args[2]);
            Path profile=root.resolve("profile-"+slot);java.nio.file.Files.createDirectories(profile);
            String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral token");
            String base=profile.toAbsolutePath()+File.separator;
            Game.version="0.3.2fix1";Game.versionCode=1006;
            SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
            FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
            Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
            config.setTitle("Coop native Eye seat "+slot);
            if("1".equals(System.getenv("TPD_GRAPHICAL_PORTRAIT")))config.setWindowedMode(360,720);else config.setWindowedMode(900,600);
            config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
            Method quick=CoopNativeScene.class.getDeclaredMethod("useQuickSlot",int.class);quick.setAccessible(true);
            Method tap=CoopNativeScene.class.getDeclaredMethod("statusTap",float.class,float.class);tap.setAccessible(true);
            Field pending=field("pending");
            new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
                final long deadline=System.nanoTime()+85_000_000_000L;
                int phase=0,settled=0,a=-1,b=-1;
                float instant;
                @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
                @Override public void render(){
                    super.render();
                    try{
                        check(System.nanoTime()<deadline,"eye graphical timeout phase "+phase);
                        if(phase==5){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                        if(!(Game.scene() instanceof CoopNativeScene))return;
                        CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                        if(f==null||f.getBoolean("paused"))return;
                        int pa=hero(f,0).getInt("cell"),pb=hero(f,1).getInt("cell");
                        if(a<0){a=pa;b=pb;}
                        check(a==pa&&b==pb,"native eye never moves either hero");
                        JsonValue item=eye(f);CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                        boolean ready=f.getInt("dueSlot")==slot&&pending.getLong(scene)<0&&client.ready()
                                &&client.latest().getLong("revision")==f.getLong("revision");
                        if(phase==0&&ready){
                            check(item.getInt("eyeCharge")==100&&item.getInt("quickSlot")==2&&!item.getBoolean("eyeActivateAllowed"),"uncast native eye");
                            quick.invoke(scene,2);choose(scene,"装备 · 神器");phase=1;return;
                        }
                        if(phase==1&&ready&&item.getBoolean("eyeActivateAllowed")){
                            instant=f.getFloat("decisionTime");
                            if(slot==0){
                                gesture(button(scene,"背包"),"onClick");window(scene,WndCoopNativeItems.class).openHandle(item.getInt("handle"));
                                choose(scene,"激活 · 瞬间的预知 (20%)");
                            }else quick.invoke(scene,2);
                            phase=2;return;
                        }
                        if(phase==2&&ready&&item.getInt("eyeDodges")==1){
                            check(f.getFloat("decisionTime")==instant&&item.getInt("eyeCharge")==80,"native zero-time charge and actual stored dodge");
                            int which=-1,i=0;for(JsonValue icon:f.get("selfBuffIcons")){if(icon.asInt()==BuffIndicator.MOMENTARY_FORESIGHT)which=i;i++;}
                            check(which>=0&&which<12,"native own eye icon");
                            boolean detail=false;
                            for(JsonValue row:f.get("selfBuffDetails"))if(row.getInt("icon")==BuffIndicator.MOMENTARY_FORESIGHT){
                                detail=row.getString("mode").equals("NATIVE")&&row.getString("metric").equals("1");
                            }
                            check(detail,"native buff detail exposes actual dodge count");
                            if(++settled<4)return;
                            capture(root,"game-D1-eye-active-seat-"+slot);
                            tap.invoke(scene,32f+8*(which%6),16f+8*(which/6));phase=3;settled=0;return;
                        }
                        if(phase==3){
                            check(f.getFloat("decisionTime")==instant,"buff inspection is read-only");
                            CoopNativeScene.BuffDetailsWindow w=window(scene,CoopNativeScene.BuffDetailsWindow.class);
                            check(w.displayedRows()==1,"actual native active eye popup");
                            if(++settled<4)return;
                            capture(root,"game-D1-eye-detail-seat-"+slot);
                            gesture(button(w,"关闭"),"onClick");
                            marker(root,"eye-complete-"+slot,"ok");phase=4;return;
                        }
                        if(phase==4){
                            if(both(root,"eye-complete")&&client.rttMillis()>=0){
                                marker(root,"seat-"+slot+".done",f.getString("stream")+" "+a+" "+b+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis());
                                phase=5;System.out.println("PASS native GL eye equipment, active button, private dodge HUD and read-only popup seat "+slot);return;
                            }
                            if(ready&&!both(root,"eye-complete"))check(scene.send(Kind.WAIT,-1,0),"completed seat waits for peer");
                        }
                    }catch(Throwable e){e.printStackTrace();System.exit(2);}
                }
            },config);
        }
    }
}
