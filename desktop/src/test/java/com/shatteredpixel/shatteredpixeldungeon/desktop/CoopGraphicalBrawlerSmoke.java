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
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopPartyFloorSmoke.VisionModeSmoke;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import static com.shatteredpixel.shatteredpixeldungeon.desktop.CoopGraphicalWondrousWeaponFizzleSmoke.pointer;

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
    /** Real two-window friendly-fire menu/tap acceptance. The authority fixture
     * only places two heroes adjacent on a generated floor and removes monsters.
     * All settings, native damage and recovery go through the shipping UI. */
    public static final class FriendlyFireGraphicalSmoke {
        static void authority(Path room)throws Exception{
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),room,"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE);
                CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                for(Mob m:r.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                Hero[] heroes=r.party.heroes();int width=r.floor.width(),a=-1,b=-1;
                for(int cell=0;cell<r.floor.length()&&a<0;cell++){
                    if(!CoopGraphicalFollowSmoke.floorCell(r.floor,cell))continue;
                    if(cell%width<width-2&&CoopGraphicalFollowSmoke.floorCell(r.floor,cell+1)){
                        a=cell;b=cell+1;
                    }
                }
                check(a>=0,"generated adjacent safe cells");
                heroes[0].pos=a;heroes[1].pos=b;
                for(Hero h:heroes)h.HT=h.HP=100;
                r.party.refreshVision();
                System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");
                server.serve(r);
            }
        }
        static boolean vote(JsonValue frame,int seat){return frame.getBoolean(seat==0?"firstFriendlyVote":"secondFriendlyVote");}
        static String hud(CoopNativeScene scene)throws Exception{
            return ((com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock)field("status").get(scene)).text();
        }
        static boolean visibleWindow(CoopNativeScene scene,WndOptions w){return scene.members.contains(w);}
        static void select(WndOptions menu,String label){
            com.shatteredpixel.shatteredpixeldungeon.ui.Button[] options=menu.agentMinCliOptionButtons();
            for(int i=0;i<options.length;i++)if(label.equals(options[i].agentMinControlText())){
                check(menu.agentMinSelectOption(i),"actual friendly-fire choice "+label);return;
            }
            throw new AssertionError("missing friendly-fire choice "+label);
        }
        public static void main(String[] args)throws Exception{
            if("authority".equals(args[0])){authority(Paths.get(args[1]));return;}
            int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]),initiator=Integer.parseInt(args[3]);
            Path root=Paths.get(args[2]),profile=root.resolve("profile-"+slot);
            java.nio.file.Files.createDirectories(profile);
            String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral test token");
            String base=profile.toAbsolutePath()+File.separator;
            Game.version="0.3.2fix1";Game.versionCode=1006;
            SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
            FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
            Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
            config.setTitle("Native friendly fire seat "+slot);
            if("1".equals(System.getenv("TPD_GRAPHICAL_PORTRAIT")))config.setWindowedMode(360,720);else config.setWindowedMode(900,600);
            config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
            Method tap=CoopNativeScene.class.getDeclaredMethod("tap",int.class);tap.setAccessible(true);
            Field pending=field("pending");
            new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
                final long deadline=System.nanoTime()+70_000_000_000L;
                int phase=0,settled=0,a,b,hp0,hp1;long initialRev,offRev;float initialTime,offTime;
                WndOptions oldMenu;boolean offSent;
                @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
                @Override public void render(){
                    super.render();
                    try{
                        check(System.nanoTime()<deadline,"friendly fire GL timeout phase="+phase);
                        if(phase==7){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                        if(!(Game.scene() instanceof CoopNativeScene))return;
                        CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                        if(f==null||f.getBoolean("paused"))return;
                        CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                        boolean ready=client.ready()&&pending.getLong(scene)<0&&client.latest().getLong("revision")==f.getLong("revision")
                            &&client.latest().getLong("inputEpoch")==f.getLong("inputEpoch");
                        boolean enabled=f.getBoolean("friendlyFire");
                        JsonValue first=hero(f,0),second=hero(f,1);
                        if(phase==0){
                            if(!ready||f.getInt("dueSlot")<0||++settled<3)return;
                            check(!enabled&&!vote(f,0)&&!vote(f,1),"friendly fire default off both views");
                            a=first.getInt("cell");b=second.getInt("cell");hp0=first.getInt("hp");hp1=second.getInt("hp");
                            check(near(a,b,f.getInt("width")),"native fixture adjacent");
                            initialRev=f.getLong("revision");initialTime=f.getFloat("decisionTime");
                            menuAction(scene,"友伤设置");oldMenu=window(scene,WndOptions.class);
                            check(oldMenu.agentMinCliOptionButtons()[0].agentMinControlText().equals("请求开启"),"real default-off option");
                            marker(root,"ff-open-"+slot,"ok");phase=1;settled=0;return;
                        }
                        if(phase==1){
                            if(!both(root,"ff-open"))return;
                            if(slot==initiator){select(oldMenu,"请求开启");phase=2;return;}
                            if(!vote(f,initiator))return;
                            // A pending request invalidates the other seat's old
                            // default-off dialog; they must see the new explicit consent.
                            if(visibleWindow(scene,oldMenu))return;
                            phase=2;return;
                        }
                        if(phase==2){
                            if(!ready||!vote(f,initiator))return;
                            check(!enabled&&!vote(f,1-initiator),"one proposal cannot switch on");
                            check(f.getLong("revision")==initialRev&&f.getFloat("decisionTime")==initialTime,"proposal does not spend world time");
                            check(hud(scene).contains("友伤待确认"),"visible proposal HUD");
                            if(++settled<3)return;
                            capture(root,"game-D1-friendly-proposed-"+initiator+"-seat-"+slot);
                            marker(root,"ff-proposal-"+slot,"ok");phase=3;settled=0;return;
                        }
                        if(phase==3){
                            if(!both(root,"ff-proposal"))return;
                            if(slot!=initiator&&!enabled){
                                if(!ready)return;
                                menuAction(scene,"友伤设置");select(window(scene,WndOptions.class),"同意开启");
                                phase=4;return;
                            }
                            if(enabled){phase=4;return;}
                        }
                        if(phase==4){
                            if(!ready||!enabled)return;
                            check(!vote(f,0)&&!vote(f,1)&&f.getLong("revision")==initialRev
                                    &&f.getFloat("decisionTime")==initialTime,"mutual consent commits without spending time");
                            check(hud(scene).contains("友伤开"),"visible enabled HUD");
                            if(++settled<3)return;
                            capture(root,"game-D1-friendly-enabled-"+initiator+"-seat-"+slot);
                            marker(root,"ff-enabled-"+slot,"ok");phase=5;settled=0;return;
                        }
                        if(phase==5){
                            if(!both(root,"ff-enabled")||!ready)return;
                            check(enabled,"friendly fire until first real damage");
                            if(first.getInt("hp")<hp0||second.getInt("hp")<hp1){
                                check("COMBAT".equals(f.getString("mode")),"PvP hit enters native combat cadence");
                                if(++settled<4)return;
                                check(hud(scene).contains("战斗"),"rendered combat HUD after actual hit");
                                settled=0;capture(root,"game-D1-friendly-hit-"+initiator+"-seat-"+slot);
                                marker(root,"ff-hit-"+slot,first.getInt("hp")+" "+second.getInt("hp"));
                                phase=6;return;
                            }
                            if(f.getInt("dueSlot")==slot)tap.invoke(scene,hero(f,1-slot).getInt("cell"));
                            return;
                        }
                        if(phase==6){
                            if(!both(root,"ff-hit")||!ready)return;
                            if(enabled){
                                if(slot!=initiator&&!offSent){
                                    menuAction(scene,"友伤设置");select(window(scene,WndOptions.class),"关闭友伤");offSent=true;
                                    settled=0;
                                }
                                return;
                            }
                            check(!vote(f,0)&&!vote(f,1)&&!hud(scene).contains("友伤开"),"peer opt-out visible immediately");
                            if(settled==0){
                                offRev=f.getLong("revision");offTime=f.getFloat("decisionTime");
                                // With PvP combat lingering, a tap on the teammate can
                                // no longer attack nor start an automatic follow.
                                tap.invoke(scene,hero(f,1-slot).getInt("cell"));
                            }
                            if(++settled<5)return;
                            check(f.getLong("revision")==offRev&&f.getFloat("decisionTime")==offTime,"disabled map tap does not attack during combat");
                            check(first.getInt("cell")==a&&second.getInt("cell")==b&&rendered(),"both actual native heroes rendered in place");
                            capture(root,"game-D1-friendly-disabled-"+initiator+"-seat-"+slot);
                            if(client.rttMillis()<0)return;
                            marker(root,"seat-"+slot+".done",f.getString("stream")+" "+a+" "+b+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis());
                            phase=7;System.out.println("PASS actual portrait friendly-fire menu, consent, stale popup, native map-tap damage, unilateral disable seat="+slot+" initiator="+initiator);
                        }
                    }catch(Throwable e){e.printStackTrace();System.exit(2);}
                }
            },config);
        }
    }

    public static final class AlchemyGraphicalSmoke {
        static void authority(Path room,int initiator,boolean portable)throws Exception{
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),room,"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE);
                CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                for(Mob m:r.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                int width=r.floor.width(),c=-1;
                for(int cell=1;cell<r.floor.length()-1;cell++)if(cell%width>1&&cell%width<width-2
                        &&CoopGraphicalFollowSmoke.floorCell(r.floor,cell-1)&&CoopGraphicalFollowSmoke.floorCell(r.floor,cell)
                        &&CoopGraphicalFollowSmoke.floorCell(r.floor,cell+1)){c=cell;break;}
                check(c>=0,"real generated fixture station geometry");
                com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(c,portable?com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY:com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.ALCHEMY);
                r.party.heroes()[0].pos=c-1;r.party.heroes()[1].pos=c+1;
                com.shatteredpixel.shatteredpixeldungeon.Dungeon.energy=6;
                for(Hero h:r.party.heroes()){
                    if(portable){
                        com.shatteredpixel.shatteredpixeldungeon.items.artifacts.AlchemistsToolkit kit=
                                new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.AlchemistsToolkit();
                        kit.level(9);kit.identify(false);kit.restoreBattleChargeFloor(r.party.slotOf(h)==initiator?4:0,0);
                        // Explicit fixture: already equipped and warmed; actor test uses real equip and warmup.
                        h.belongings.artifact=kit;kit.activate(h);
                    }
                    com.shatteredpixel.shatteredpixeldungeon.items.Item healing=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing();
                    healing.identify(false);check(healing.collect(h.belongings.backpack),"actual potion");
                    check(new com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob().collect(h.belongings.backpack),"actual boss material");
                }
                r.party.refreshVision();
                System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");
                server.serve(r);
            }
        }
        static boolean has(JsonValue f,String type){for(JsonValue i:f.get("inventory"))if(type.equals(i.getString("knownType","")))return true;return false;}
        public static void main(String[] args)throws Exception{
            if("authority".equals(args[0])){authority(Paths.get(args[1]),Integer.parseInt(args[2]),args.length>3&&"portable".equals(args[3]));return;}
            int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]),initiator=Integer.parseInt(args[3]);
            boolean portable=args.length>4&&"portable".equals(args[4]);
            int after=portable?4:0;
            String capturePrefix=portable?"game-D1-toolkit-":"game-D1-alchemy-";
            Path root=Paths.get(args[2]),profile=root.resolve("profile-"+slot);java.nio.file.Files.createDirectories(profile);
            String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral token");
            String base=profile.toAbsolutePath()+File.separator;
            Game.version="0.3.2fix1";Game.versionCode=1006;
            SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
            FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
            Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();config.setTitle("Native alchemy seat "+slot);
            config.setWindowedMode(360,720);config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
            Method tap=CoopNativeScene.class.getDeclaredMethod("tap",int.class);tap.setAccessible(true);
            Field pending=field("pending");
            new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
                final long deadline=System.nanoTime()+80_000_000_000L;
                int phase=0,settled,a,b;float instant;long revision;WndOptions confirmation;
                @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
                @Override public void render(){
                    super.render();
                    try{
                        check(System.nanoTime()<deadline,"alchemy graphical timeout phase="+phase);
                        if(phase==6){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                        if(!(Game.scene() instanceof CoopNativeScene))return;
                        CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();if(f==null||f.getBoolean("paused"))return;
                        CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                        boolean ready=client.ready()&&pending.getLong(scene)<0&&client.latest().getLong("revision")==f.getLong("revision");
                        if(!ready)return;
                        if(phase==0){
                            if(f.getInt("dueSlot")!=initiator){
                                if(f.getInt("dueSlot")==slot)scene.send(Kind.WAIT,-1,0);
                                return;
                            }
                            if(++settled<3)return;
                            a=hero(f,0).getInt("cell");b=hero(f,1).getInt("cell");instant=f.getFloat("decisionTime");
                            check(f.getBoolean("alchemyAvailable")&&f.getInt("energy")==6,"real station and shared wallet");
                            check(f.getInt("alchemyToolkitEnergy")== (portable?(slot==initiator?4:0):-1),"owner-only portable budget");
                            if(portable)gesture(button(scene,"背包"),"onClick");else tap.invoke(scene,(a+b)/2);
                            WndCoopNativeItems bag=window(scene,WndCoopNativeItems.class);
                            gesture(button(bag,"组合炼金"),"onClick");
                            com.shatteredpixel.shatteredpixeldungeon.windows.WndCoopNativeAlchemy recipes=window(scene,com.shatteredpixel.shatteredpixeldungeon.windows.WndCoopNativeAlchemy.class);
                            phase=1;settled=0;return;
                        }
                        if(phase==1){
                            if(++settled<18)return;
                            capture(root,capturePrefix+"recipes-"+initiator+"-seat-"+slot);
                            com.shatteredpixel.shatteredpixeldungeon.windows.WndCoopNativeAlchemy recipes=window(scene,com.shatteredpixel.shatteredpixeldungeon.windows.WndCoopNativeAlchemy.class);
                            gesture(button(recipes,"6能量"),"onClick");
                            confirmation=window(scene,WndOptions.class);phase=2;settled=0;return;
                        }
                        if(phase==2){
                            if(++settled<18)return;
                            capture(root,capturePrefix+"confirm-"+initiator+"-seat-"+slot);
                            marker(root,"alchemy-open-"+slot,"ok");phase=3;return;
                        }
                        if(phase==3){
                            if(!both(root,"alchemy-open"))return;
                            if(slot==initiator){FriendlyFireGraphicalSmoke.select(confirmation,"制作");phase=4;settled=0;return;}
                            if(f.getInt("energy")!=after)return;
                            check(scene.members.contains(confirmation),"old material quote is still visible for revalidation");
                            revision=f.getLong("revision");
                            FriendlyFireGraphicalSmoke.select(confirmation,"制作");
                            phase=4;settled=0;return;
                        }
                        if(phase==4){
                            if(f.getInt("energy")!=after||++settled<18)return;
                            check(f.getInt("alchemyToolkitEnergy")== (portable?0:-1),"private cost consumed once");
                            check(f.getFloat("decisionTime")==instant,"craft and stale refusal cost no native round");
                            check(has(f,"ElixirOfAquaticRejuvenation")==(slot==initiator)&&has(f,"GooBlob")!=(slot==initiator),"only owner made and consumed materials");
                            check(hero(f,0).getInt("cell")==a&&hero(f,1).getInt("cell")==b,"no movement");
                            if(slot!=initiator)check(f.getLong("revision")==revision,"stale dialog did not dispatch a command");
                            capture(root,capturePrefix+"result-"+initiator+"-seat-"+slot);
                            marker(root,"alchemy-verified-"+slot,"ok");phase=5;return;
                        }
                        if(phase==5&&both(root,"alchemy-verified")&&client.rttMillis()>=0){
                            check(rendered(),"native graphics rendered");
                            marker(root,"seat-"+slot+".done",f.getString("stream")+" "+a+" "+b+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis());
                            phase=6;System.out.println("PASS two portrait native station menus and exact shared wallet, stale confirmation, seat="+slot+" initiator="+initiator);
                        }
                    }catch(Throwable e){e.printStackTrace();System.exit(2);}
                }
            },config);
        }
    }
    /** Real original Champion after the native D10 mastery unlock. Each client
     * renders the shipping Tag, submits one original keyboard action and one
     * real pointer tap via the game's own input event queue. */
    public static final class ChampionGraphicalSmoke {
        static JsonValue item(JsonValue f,int slot){
            for(JsonValue row:f.get("inventory"))if(row.getInt("equippedSlot")==slot)return row;
            return null;
        }
        static String identity(JsonValue row){
            return row==null?"empty":row.getInt("image")+":"+row.getString("displayName")+":"+row.getInt("displayedLevel");
        }
        static float charge(JsonValue f){
            JsonValue row=item(f,1);if(row==null)row=item(f,2);
            check(row!=null,"at least one real equipped weapon");
            return row.getInt("abilityCharges")+row.getFloat("abilityPartialCharge");
        }
        static void key(com.shatteredpixel.shatteredpixeldungeon.ui.Tag tag){
            check(tag.keyAction()==com.shatteredpixel.shatteredpixeldungeon.SPDAction.TAG_ACTION,"native Tag uses original ActionIndicator key");
            int key=com.watabou.input.KeyBindings.getFirstKeyForAction(tag.keyAction(),false);
            check(key!=0,"original key binding present");
            com.watabou.input.KeyEvent.addKeyEvent(new com.watabou.input.KeyEvent(key,true));
            com.watabou.input.KeyEvent.addKeyEvent(new com.watabou.input.KeyEvent(key,false));
        }
        static void pointer(com.shatteredpixel.shatteredpixeldungeon.ui.Tag tag){
            com.watabou.utils.Point xy=tag.camera().cameraToScreen(tag.left()+tag.width()/2f,tag.top()+tag.height()/2f);
            check(xy.x>=0&&xy.x<Game.width&&xy.y>=0&&xy.y<Game.height,"live rendered button center inside display");
            com.watabou.input.PointerEvent.addPointerEvent(new com.watabou.input.PointerEvent(xy.x,xy.y,42,
                    com.watabou.input.PointerEvent.Type.DOWN,com.watabou.input.PointerEvent.LEFT));
            com.watabou.input.PointerEvent.addPointerEvent(new com.watabou.input.PointerEvent(xy.x,xy.y,42,
                    com.watabou.input.PointerEvent.Type.UP,com.watabou.input.PointerEvent.LEFT));
        }
        public static void main(String[] args)throws Exception{
            if("authority".equals(args[0])){
                int owner=Integer.parseInt(args[2]);
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Paths.get(args[1]),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.MasterySmoke.tenguSeed(),HeroClass.DUELIST,HeroClass.DUELIST);
                    CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke.ChampionSmoke.prepare(r,owner);
                    // Isolated geometry fixture. Genuine D11, mastery/physical equip occurred through actual original actions.
                    for(Mob m:r.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    r.party.refreshVision();
                    System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");
                    server.serve(r);
                }
                return;
            }
            int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]),owner=Integer.parseInt(args[3]);
            Path root=Paths.get(args[2]),profile=root.resolve("profile-"+slot);
            java.nio.file.Files.createDirectories(profile);
            String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral test token");
            String base=profile.toAbsolutePath()+File.separator;
            Game.version="0.3.2fix1";Game.versionCode=1006;
            SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
            FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
            Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
            config.setTitle("Coop native Champion seat "+slot);
            if("1".equals(System.getenv("TPD_GRAPHICAL_PORTRAIT")))config.setWindowedMode(360,720);
            else config.setWindowedMode(900,600);
            config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
            Field pending=field("pending"),tagField=field("championTag");
            new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
                final long deadline=System.nanoTime()+100_000_000_000L;
                int phase=0,frames=0,pa=-1,pb=-1;
                String initialMain,initialOff;
                long rev;float due,mateDue,clock,charges;
                @Override public void create(){super.create();SPDSettings.flipTags(slot==1);CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
                void before(JsonValue f){
                    rev=f.getLong("revision");due=hero(f,slot).getFloat("nextTime");mateDue=hero(f,1-slot).getFloat("nextTime");
                    clock=f.getFloat("decisionTime");charges=charge(f);
                }
                void swapped(JsonValue f,String main,String off){
                    check(identity(item(f,1)).equals(main)&&identity(item(f,2)).equals(off),"actual authoritative physical swapped inventory");
                    check(f.get("event").getString("kind","").equals("CHAMPION_SWAP")
                            &&f.get("event").getInt("actorId")==hero(f,slot).getInt("id"),"native action receipt belongs to actual graphical seat");
                    check(Math.abs(hero(f,slot).getFloat("nextTime")-due)<.001f
                            &&Math.abs(hero(f,1-slot).getFloat("nextTime")-mateDue)<.001f
                            &&Math.abs(f.getFloat("decisionTime")-clock)<.001f&&Math.abs(charge(f)-charges)<.001f,
                            "original swap does not spend either clock or shared weapon charge");
                }
                @Override public void render(){
                    super.render();
                    try{
                        check(System.nanoTime()<deadline,"Champion graphics timeout at phase "+phase);
                        if(phase==5){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                        if(!(Game.scene() instanceof CoopNativeScene))return;
                        CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                        if(f==null||f.getBoolean("paused"))return;
                        com.shatteredpixel.shatteredpixeldungeon.ui.Tag tag=(com.shatteredpixel.shatteredpixeldungeon.ui.Tag)tagField.get(scene);
                        check(tag!=null&&tag.isVisible()&&tag.width()==com.shatteredpixel.shatteredpixeldungeon.ui.Tag.SIZE
                                &&tag.height()==com.shatteredpixel.shatteredpixeldungeon.ui.Tag.SIZE
                                &&Math.abs(tag.left()-(slot==1?0:tag.camera().width-tag.width()))<1f,
                                "actual native TAG present and respects original flip setting");
                        int a=hero(f,0).getInt("cell"),b=hero(f,1).getInt("cell");
                        if(pa<0){pa=a;pb=b;}
                        check(pa==a&&pb==b,"neither actual hero moves on zero-time weapon shortcut");
                        CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                        boolean ready=f.getInt("dueSlot")==slot&&pending.getLong(scene)<0&&client.ready()
                                &&client.latest().getLong("revision")==f.getLong("revision");
                        if(phase==0&&ready){
                            check("CHAMPION".equals(f.getString("subclass"))&&item(f,1)!=null
                                    &&(item(f,2)!=null)==(slot==owner),"actual dual physical weapon / empty secondary fixture");
                            initialMain=identity(item(f,1));initialOff=identity(item(f,2));
                            if(++frames<6)return;
                            capture(root,"game-D11-champion-original-seat-"+slot);
                            before(f);key(tag);frames=0;phase=1;return;
                        }
                        if(phase==1&&ready&&f.getLong("revision")>rev){
                            swapped(f,initialOff,initialMain);
                            if(++frames<6)return;
                            capture(root,"game-D11-champion-swapped-seat-"+slot);
                            before(f);pointer(tag);frames=0;phase=2;return;
                        }
                        if(phase==2&&ready&&f.getLong("revision")>rev){
                            swapped(f,initialMain,initialOff);
                            if(++frames<6)return;
                            capture(root,"game-D11-champion-return-seat-"+slot);
                            marker(root,"champion-complete-"+slot,"ok");phase=4;return;
                        }
                        if(phase==4){
                            if(both(root,"champion-complete")&&client.rttMillis()>=0){
                                marker(root,"seat-"+slot+".done",f.getString("stream")+" "+pa+" "+pb+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis());
                                phase=5;System.out.println("PASS actual GL original Champion Tag, bound key, pointer and physical zero-time swap seat "+slot);return;
                            }
                            if(ready&&!both(root,"champion-complete"))check(scene.send(Kind.WAIT,-1,0),"finished seat waits for teammate");
                        }
                    }catch(Throwable e){e.printStackTrace();System.exit(2);}
                }
            },config);
        }
    }


    /** Two real GL windows, one original physically claimed Crown in the
     * controlled D1 geometry. Neither authority nor test client pre-selects
     * the ability or constructs a HawkAlly. The native scene menu and map
     * pointer are the only activation/command entrances. */
    public static final class SpiritHawkGraphicalSmoke {
        static JsonValue hawk(JsonValue frame,int owner){
            JsonValue found=null;
            for(JsonValue e:frame.get("entities"))if("HawkAlly".equals(e.getString("type"))&&e.getInt("summonOwnerSlot",-1)==owner){
                check(found==null,"only one actual owned native hawk");found=e;
            }
            return found;
        }
        static boolean third(JsonValue frame){
            for(JsonValue e:frame.get("availableArmorChoices"))if(e.asInt()==3)return true;
            return false;
        }
        static void nearTime(float a,float b,String msg){check(Math.abs(a-b)<.001f,msg+" "+a+" vs "+b);}
        static void authority(Path room,int owner)throws Exception{
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),room,"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS);
                CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                int c=com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.SpiritHawkSmoke.socketFixture(r,owner),
                        w=r.floor.width();
                // The existing physical-crown fixture has a safe 8x7 patch.
                // A real wall breaks sight but leaves a southern route for
                // native flying/pathing. The controlled target is on-screen
                // beside the wall, not a hidden enemy or a fabricated actor.
                for(int dy=-3;dy<=2;dy++)com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(c+1+dy*w,
                        com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WALL);
                for(int cell:new int[]{c+3*w,c+1+3*w,c+2+3*w,c+2+2*w,c+2+w,c+2})
                    com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(cell,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY);
                Hero h=r.party.heroes()[owner],p=r.party.heroes()[1-owner];
                h.pos=c-w;p.pos=c+w;int scout=c+2;
                check(com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(scout)==null
                        &&r.floor.passable[scout]&&r.floor.passable[h.pos]&&r.floor.passable[p.pos],"safe physical test route");
                r.party.refreshVision();
                check(!h.fieldOfView[scout]&&!p.fieldOfView[scout],"fixture real wall blocks both heroes' native sight");
                // This single diagnostic tile is explicitly unexplored at
                // test start; neither projection receives its terrain.
                r.floor.visited[scout]=false;r.floor.mapped[scout]=false;r.party.refreshVision();
                check(!r.floor.visited[scout]&&!r.floor.mapped[scout]&&h.armorAbility==null&&p.armorAbility==null
                        &&r.party.crownUnlocked(),"actual physical crown, no preselected armor skill, unexplored scout target");
                marker(room.toAbsolutePath().getParent(),"hawk-fixture-target",String.valueOf(scout));
                System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");
                server.serve(r);
            }
        }
        static void openArmor(CoopNativeScene scene,JsonValue f,Method status)throws Exception{
            status.invoke(scene,10f,12f);
            choose(scene,"天赋与能力");
            int ability=f.getInt("armorAbility");
            choose(scene,ability==0?"个人护甲能力":"护甲能力 · "+(int)f.getFloat("armorCharge")+"%");
        }
        static void pointer(CoopNativeScene scene,int cell,JsonValue f)throws Exception{
            int w=f.getInt("width"),x=cell%w-field("left").getInt(scene),y=cell/w-field("top").getInt(scene);
            check(x>=0&&x<field("cols").getInt(scene)&&y>=0&&y<field("rows").getInt(scene),"actual target lies in displayed native map");
            com.watabou.noosa.Group map=(com.watabou.noosa.Group)field("map").get(scene);
            com.watabou.utils.Point point=map.camera().cameraToScreen(field("originX").getInt(scene)+16*x+8,
                    field("originY").getInt(scene)+16*y+8);
            check(point.x>=0&&point.x<Game.width&&point.y>=0&&point.y<Game.height,"actual rendered map pointer center within display");
            com.watabou.input.PointerEvent.addPointerEvent(new com.watabou.input.PointerEvent(point.x,point.y,43,
                    com.watabou.input.PointerEvent.Type.DOWN,com.watabou.input.PointerEvent.LEFT));
            com.watabou.input.PointerEvent.addPointerEvent(new com.watabou.input.PointerEvent(point.x,point.y,43,
                    com.watabou.input.PointerEvent.Type.UP,com.watabou.input.PointerEvent.LEFT));
        }
        static void sprite(CoopNativeScene scene,JsonValue ally)throws Exception{
            check(ally!=null&&"HawkSprite".equals(ally.getString("spriteType"))&&ally.getInt("maxHp")==10
                    &&ally.getInt("hp")==10,"original native HawkAlly and original HawkSprite identity");
            java.util.Map<?,?> drawn=(java.util.Map<?,?>)field("drawn").get(scene);
            Object image=drawn.get(ally.getInt("id"));
            check(image instanceof com.watabou.noosa.Image&&((com.watabou.noosa.Image)image).width==15f
                    &&((com.watabou.noosa.Image)image).height==15f&&((com.watabou.noosa.Image)image).visible,
                    "live rendered original hawk sprite, not fallback rectangle; cell="+ally.getInt("cell")
                    +" renderFov="+scene.frame().getString("renderFov").charAt(ally.getInt("cell"))+" drawn="+image);
            check(rendered(),"actual GL framebuffer rendered");
        }
        public static void main(String[] args)throws Exception{
            if("authority".equals(args[0])){authority(Paths.get(args[1]),Integer.parseInt(args[2]));return;}
            int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]),owner=Integer.parseInt(args[3]);
            Path root=Paths.get(args[2]),profile=root.resolve("profile-"+slot);
            java.nio.file.Files.createDirectories(profile);
            final int scout=Integer.parseInt(receipt(root,"hawk-fixture-target").trim());
            String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral test token");
            String base=profile.toAbsolutePath()+File.separator;
            Game.version="0.3.2fix1";Game.versionCode=1006;
            SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
            FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
            Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
            config.setTitle("Coop native Spirit Hawk seat "+slot);
            if("1".equals(System.getenv("TPD_GRAPHICAL_PORTRAIT")))config.setWindowedMode(360,720);else config.setWindowedMode(900,600);
            config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
            Method status=CoopNativeScene.class.getDeclaredMethod("statusTap",float.class,float.class);status.setAccessible(true);
            Field pending=field("pending");
            new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
                final long deadline=System.nanoTime()+115_000_000_000L;
                int phase=0,frames=0,a=-1,b=-1,hawkId=-1,spawnCell=-1;
                long rev;float ownTime,mateTime,clock,charge;
                String prefix="game-D1-hawk-"+owner+"-";
                @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
                void before(JsonValue f){
                    rev=f.getLong("revision");ownTime=hero(f,owner).getFloat("nextTime");
                    mateTime=hero(f,1-owner).getFloat("nextTime");clock=f.getFloat("decisionTime");charge=f.getFloat("armorCharge");
                }
                void instant(JsonValue f,String action){
                    check(f.getLong("revision")>rev&&action.equals(f.get("event").getString("kind",""))
                            &&f.get("event").getInt("actorId")==hero(f,owner).getInt("id"),"native actual owner receipt "+action);
                    nearTime(hero(f,owner).getFloat("nextTime"),ownTime,"original zero own time");
                    nearTime(hero(f,1-owner).getFloat("nextTime"),mateTime,"original zero peer time");
                    nearTime(f.getFloat("decisionTime"),clock,"original zero decision time");
                }
                void waitTurn(CoopNativeScene scene,boolean ready)throws Exception{
                    if(ready)gesture(button(scene,"等待"),"onClick");
                }
                void done(JsonValue f,CoopNativeClient client)throws Exception{
                    if(both(root,"hawk-returned")&&client.rttMillis()>=0){
                        marker(root,"seat-"+slot+".done",f.getString("stream")+" "+a+" "+b+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis());
                        phase=99;System.out.println("PASS actual Spirit Hawk GL native Crown menu, summon, unseen scout pointer, own recall pointer and rendered sprite seat="+slot+" owner="+owner);
                    }
                }
                @Override public void render(){
                    super.render();
                    try{
                        check(System.nanoTime()<deadline,"Spirit Hawk GL timeout phase="+phase+" owner="+owner+" seat="+slot);
                        if(phase==99){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                        if(!(Game.scene() instanceof CoopNativeScene))return;
                        CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                        if(f==null||f.getBoolean("paused"))return;
                        CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                        boolean ready=f.getInt("dueSlot")==slot&&pending.getLong(scene)<0&&client.ready()
                                &&client.latest().getLong("revision")==f.getLong("revision")&&client.latest().getLong("inputEpoch")==f.getLong("inputEpoch");
                        int pa=hero(f,0).getInt("cell"),pb=hero(f,1).getInt("cell");
                        if(a<0){a=pa;b=pb;}
                        check(a==pa&&b==pb,"summon/commands never move either original hero");
                        JsonValue ally=hawk(f,owner);
                        check(hawk(f,1-owner)==null,"no counterfeit peer hawk");
                        if(slot!=owner)check(f.getInt("armorAbility")==0&&!f.getBoolean("armorTargeting"),"peer's independent crown remains unselected");
                        if(phase==0){
                            check(f.getBoolean("crownUnlocked")&&f.getInt("armorAbility")==0&&third(f)
                                    &&f.getString("personalFov").charAt(scout)=='0'&&f.getInt("depth")==1,
                                    "real physical Crown independently offers third ability; target not in personal vision");
                            if(++frames<5)return;
                            capture(root,prefix+"initial-seat-"+slot);marker(root,"hawk-initial-"+slot,"ok");frames=0;phase=1;return;
                        }
                        if(!both(root,"hawk-initial"))return;
                        if(slot!=owner){
                            if(phase==1){
                                if(ally==null){
                                    if(!java.nio.file.Files.exists(root.resolve("hawk-selecting"))||java.nio.file.Files.exists(root.resolve("hawk-chosen")))waitTurn(scene,ready);
                                    return;
                                }
                                if(++frames<5)return;
                                sprite(scene,ally);hawkId=ally.getInt("id");spawnCell=ally.getInt("cell");
                                capture(root,prefix+"summoned-seat-"+slot);marker(root,"hawk-summoned-"+slot,"ok");
                                phase=2;frames=0;return;
                            }
                            check(ally!=null&&ally.getInt("id")==hawkId,"same actual owner's native hawk persists");
                            if(phase==2){
                                if(both(root,"hawk-summoned"))waitTurn(scene,ready);
                                if(!java.nio.file.Files.exists(root.resolve("hawk-scout-command"))||ally.getInt("cell")!=scout)return;
                                check(f.getString("personalFov").charAt(scout)=='0'&&f.getString("teamFov").charAt(scout)=='1',
                                        "shared native exploration, not forged peer personal sight");
                                if(++frames<5)return;
                                // Normal co-op shares the live scout rendering without granting physical LOS.
                                check(f.get("terrain").getInt(scout)>=0&&f.getString("renderFov").charAt(scout)=='1',
                                        "peer gets actual shared explored terrain and live scout vision");
                                java.util.Map<?,?> drawn=(java.util.Map<?,?>)field("drawn").get(scene);
                                int width=f.getInt("width"),left=(Integer)field("left").get(scene),top=(Integer)field("top").get(scene);
                                int cols=(Integer)field("cols").get(scene),rows=(Integer)field("rows").get(scene);
                                boolean onScreen=scout%width>=left&&scout%width<left+cols&&scout/width>=top&&scout/width<top+rows;
                                check(drawn.containsKey(ally.getInt("id"))==onScreen&&rendered(),"shared live hawk sprite when in peer camera");
                                capture(root,prefix+"scouted-seat-"+slot);marker(root,"hawk-revealed-"+slot,"ok");
                                phase=3;frames=0;return;
                            }
                            if(phase==3){
                                if(!java.nio.file.Files.exists(root.resolve("hawk-recall-command"))||!near(ally.getInt("cell"),hero(f,owner).getInt("cell"),f.getInt("width"))){
                                    if(both(root,"hawk-revealed"))waitTurn(scene,ready);return;
                                }
                                if(++frames<5)return;
                                sprite(scene,ally);capture(root,prefix+"recalled-seat-"+slot);marker(root,"hawk-returned-"+slot,"ok");
                                phase=4;return;
                            }
                            if(phase==4)done(f,client);
                            return;
                        }
                        if(phase==1&&ready){
                            openArmor(scene,f,status);
                            WndOptions choices=window(scene,WndOptions.class);
                            String expected=new com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpiritHawk().name();
                            check(choices.agentMinCliOptionButtons().length==4&&expected.equals(choices.agentMinCliOptionButtons()[2].agentMinControlText()),
                                    "actual third original Spirit Hawk menu option enabled");
                            phase=2;frames=0;return;
                        }
                        if(phase==2){
                            if(++frames<5)return;
                            capture(root,prefix+"crown-choices-seat-"+slot);
                            check(window(scene,WndOptions.class).agentMinSelectOption(2),"actual third crown selection control");
                            phase=3;frames=0;return;
                        }
                        if(phase==3){
                            if(++frames<5)return;
                            capture(root,prefix+"crown-confirm-seat-"+slot);before(f);marker(root,"hawk-selecting","ok");
                            choose(scene,"确认觉醒");phase=4;frames=0;return;
                        }
                        if(phase==4&&f.getInt("armorAbility")==3){
                            check(f.getLong("revision")>rev,"native original Crown choice committed");
                            nearTime(hero(f,owner).getFloat("nextTime"),ownTime+1,"native Crown awakening time");
                            nearTime(hero(f,1-owner).getFloat("nextTime"),mateTime,"native Crown awakening never advances peer");
                            nearTime(f.getFloat("armorCharge"),50f,"original physical class armor initial charge");
                            check(!f.getBoolean("armorTargeting")&&ally==null,"actual chosen but unsummoned");
                            marker(root,"hawk-chosen","ok");phase=40;return;
                        }
                        if(phase==40&&ready){
                            check(f.getBoolean("armorActionAllowed"),"native activation available");
                            openArmor(scene,f,status);phase=5;frames=0;return;
                        }
                        if(phase==5){
                            if(++frames<5)return;
                            capture(root,prefix+"summon-menu-seat-"+slot);before(f);choose(scene,"释放能力");phase=6;frames=0;return;
                        }
                        if(phase==6&&ally!=null){
                            nearTime(hero(f,owner).getFloat("nextTime"),ownTime+1,"original one-turn summon");
                            nearTime(hero(f,1-owner).getFloat("nextTime"),mateTime,"original summon doesn't advance peer");
                            // Original ClassArmor.Charger may act during the same scheduler boundary:
                            // its unmodified base recovery is exactly 100 / 500f per turn.
                            float after=f.getFloat("armorCharge"),spent=charge-35f;
                            check(Math.abs(after-spent)<.001f||Math.abs(after-(spent+100/500f))<.001f,
                                    "original 35 charge summon; only one native charger tick allowed "+after+" vs "+spent);
                            check(f.getBoolean("armorTargeting")&&f.getFloat("armorChargeUse")==0,"original native hawk command remains zero charge");
                            if(++frames<5)return;
                            sprite(scene,ally);hawkId=ally.getInt("id");spawnCell=ally.getInt("cell");
                            capture(root,prefix+"summoned-seat-"+slot);marker(root,"hawk-summoned-"+slot,"ok");phase=7;frames=0;return;
                        }
                        if(phase>=7&&phase<=15)check(ally!=null&&ally.getInt("id")==hawkId,"native original entity identity remains");
                        if(phase==7&&both(root,"hawk-summoned")&&ready){
                            check(f.getString("personalFov").charAt(scout)=='0'&&f.getString("teamFov").charAt(scout)=='0'
                                    &&f.get("terrain").getInt(scout)<0,"unseen and undisclosed terrain in actual map before scout");
                            openArmor(scene,f,status);choose(scene,"指挥飞鹰");phase=8;frames=0;return;
                        }
                        if(phase==8){
                            if(++frames<5)return;
                            check(field("aimedKind").get(scene)==Kind.TARGET_ARMOR_ABILITY,"actual native aim opened by menu");
                            capture(root,prefix+"unknown-aim-seat-"+slot);before(f);pointer(scene,scout,f);phase=9;return;
                        }
                        if(phase==9&&ready&&f.getLong("revision")>rev){
                            instant(f,"TARGET_ARMOR_ABILITY");nearTime(f.getFloat("armorCharge"),charge,"scout zero extra charge");
                            marker(root,"hawk-scout-command","ok");phase=10;frames=0;return;
                        }
                        if(phase==10){
                            if(ally.getInt("cell")!=scout){waitTurn(scene,ready);return;}
                            check(spawnCell!=scout&&f.getString("personalFov").charAt(scout)=='1'
                                    &&f.get("terrain").getInt(scout)>=0,"real native flying actor arrived and revealed previously unknown tile");
                            if(++frames<5)return;
                            sprite(scene,ally);capture(root,prefix+"scouted-seat-"+slot);marker(root,"hawk-revealed-"+slot,"ok");phase=11;frames=0;return;
                        }
                        if(phase==11&&both(root,"hawk-revealed")&&ready){
                            openArmor(scene,f,status);choose(scene,"指挥飞鹰");phase=12;frames=0;return;
                        }
                        if(phase==12){
                            if(++frames<5)return;
                            capture(root,prefix+"recall-aim-seat-"+slot);before(f);pointer(scene,hero(f,owner).getInt("cell"),f);phase=13;return;
                        }
                        if(phase==13&&ready&&f.getLong("revision")>rev){
                            instant(f,"TARGET_ARMOR_ABILITY");nearTime(f.getFloat("armorCharge"),charge,"recall zero extra charge");
                            marker(root,"hawk-recall-command","ok");phase=14;frames=0;return;
                        }
                        if(phase==14){
                            if(!near(ally.getInt("cell"),hero(f,owner).getInt("cell"),f.getInt("width"))){waitTurn(scene,ready);return;}
                            if(++frames<5)return;
                            sprite(scene,ally);capture(root,prefix+"recalled-seat-"+slot);marker(root,"hawk-returned-"+slot,"ok");
                            phase=15;return;
                        }
                        if(phase==15)done(f,client);
                    }catch(Throwable e){e.printStackTrace();System.exit(2);}
                }
            },config);
        }
    }
    /** Actual independent desktop windows for owner-private War menus and native commands. */
    public static final class WarGraphicalSmoke {
        private static JsonValue sword(JsonValue frame,int seat){
            for(JsonValue item:frame.get("inventory"))if("Shortsword".equals(item.getString("knownType",""))
                    &&item.getInt("displayedLevel")==seat+4)return item;
            return null;
        }
        private static JsonValue offer(JsonValue frame,String action,int unit,int item){
            for(JsonValue o:frame.get("war").get("offers"))
                if(action.equals(o.getString("action"))&&(unit<0||unit==o.getInt("unitId"))
                        &&(item<0||item==o.getInt("itemHandle")))return o;
            return null;
        }
        private static void pick(CoopNativeScene scene,String prefix){
            WndOptions menu=window(scene,WndOptions.class);
            com.shatteredpixel.shatteredpixeldungeon.ui.Button[] buttons=menu.agentMinCliOptionButtons();
            for(int i=0;i<buttons.length;i++)if(buttons[i].agentMinControlText().startsWith(prefix)){
                check(menu.agentMinSelectOption(i),"actual native War dialog "+prefix);return;
            }
            throw new AssertionError("missing War option "+prefix);
        }
        public static void main(String[] args)throws Exception{
            if("authority".equals(args[0])){
                Class<?> fixture=Class.forName("com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke$NativeWarNetworkSmoke");
                Method testFixture=fixture.getDeclaredMethod("fixture",boolean.class);testFixture.setAccessible(true);
                try(CoopGeneratedRun r=(CoopGeneratedRun)testFixture.invoke(null,false);
                    CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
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
            Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();config.setTitle("Native war seat "+slot);
            config.setWindowedMode(slot==0?360:900,slot==0?720:600);
            config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
            Method tap=CoopNativeScene.class.getDeclaredMethod("tap",int.class);tap.setAccessible(true);
            Field pending=field("pending");
            new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
                final long deadline=System.nanoTime()+100_000_000_000L;
                int phase=0,settled=0,unit=-1,cell=-1;
                float instant;
                @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
                @Override public void render(){
                    super.render();
                    try{
                        check(System.nanoTime()<deadline,"native War graphical timeout phase "+phase);
                        if(phase==6){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                        if(!(Game.scene() instanceof CoopNativeScene))return;
                        CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                        if(f==null||f.getBoolean("paused"))return;
                        CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                        boolean ready=f.getInt("dueSlot")==slot&&pending.getLong(scene)<0&&client.ready()
                                &&client.latest().getLong("revision")==f.getLong("revision");
                        JsonValue item=sword(f,slot);
                        JsonValue row=null;for(JsonValue u:f.get("war").get("units"))if(u.getString("role").equals(slot==0?"WARRIOR":"ROGUE"))row=u;
                        if(phase<5){check(row!=null&&f.get("war").getBoolean("command"),"actual native local visible unit and command lease");
                            unit=row.getInt("id");cell=row.getInt("cell");}
                        if(phase==0&&ready){
                            instant=f.getFloat("decisionTime");
                            check(item!=null&&offer(f,"WAR_LEND",unit,item.getInt("handle"))!=null,"exact native personal sword offer");
                            tap.invoke(scene,cell);pick(scene,"借用 / 取回装备");
                            JsonValue loan=offer(f,"WAR_LEND",unit,item.getInt("handle"));
                            pick(scene,"借出 武器 · "+loan.getString("name"));pick(scene,"确认");phase=1;return;
                        }
                        if(phase==1&&ready&&item==null){
                            JsonValue loan=offer(f,"WAR_RETURN_LOAN",unit,-1);
                            check(loan!=null&&f.getFloat("decisionTime")==instant,"physical native zero-time loan, private return menu");
                            tap.invoke(scene,cell);pick(scene,"借用 / 取回装备");phase=2;return;
                        }
                        if(phase==2){
                            if(++settled<4)return;capture(root,"game-War-private-loan-seat-"+slot);
                            JsonValue loan=offer(f,"WAR_RETURN_LOAN",unit,-1);check(loan!=null,"private actual original loan remains");
                            pick(scene,"取回 · "+loan.getString("name"));pick(scene,"确认");phase=3;return;
                        }
                        if(phase==3&&ready&&item!=null&&offer(f,"WAR_RETURN_LOAN",unit,-1)==null){
                            check(f.getFloat("decisionTime")==instant,"native zero-time return");
                            tap.invoke(scene,cell);pick(scene,"下达命令");tap.invoke(scene,cell);phase=4;return;
                        }
                        if(phase==4&&ready&&row!=null&&row.getString("order").equals("HOLD")){
                            check(f.getFloat("decisionTime")==instant&&item!=null,"actual native zero-time HOLD and physical item returned");
                            scene.showWarMenu();capture(root,"game-War-command-seat-"+slot);
                            pick(scene,"返回");marker(root,"war-complete-"+slot,"ok");phase=5;return;
                        }
                        if(phase==5){
                            if(both(root,"war-complete")&&client.rttMillis()>=0){
                                int a=hero(f,0).getInt("cell"),b=hero(f,1).getInt("cell");
                                marker(root,"seat-"+slot+".done",f.getString("stream")+" "+a+" "+b+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis());
                                phase=6;System.out.println("PASS real native GL War unit target, owner-only loan/return, zero-time HOLD seat "+slot);return;
                            }
                            if(ready&&!both(root,"war-complete"))check(scene.send(Kind.WAIT,-1,0),"completed commander allows peer turn");
                        }
                    }catch(Throwable e){e.printStackTrace();System.exit(2);}
                }
            },config);
        }
    }
    /** Post-exit real owner-only graphical escrow; roles tested with separate rendered pairs. */
    public static final class WarEscrowGraphicalSmoke {
        private static void more(CoopNativeScene scene)throws Exception{gesture(button(scene,"更多"),"onClick");}
        private static void claim(CoopNativeScene scene,JsonValue receipt)throws Exception{
            more(scene);WarGraphicalSmoke.pick(scene,"战塔指挥 / 装备返还");
            WarGraphicalSmoke.pick(scene,"领取本人待归还装备");
            WarGraphicalSmoke.pick(scene,"领取 · "+receipt.getString("name"));WarGraphicalSmoke.pick(scene,"确认");
        }
        public static void main(String[] args)throws Exception{
            if("authority".equals(args[0])){
                int owner=Integer.parseInt(args[2]);
                Class<?> fixture=Class.forName("com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke$NativeWarNetworkSmoke");
                Method testFixture=fixture.getDeclaredMethod("fixture",int.class,int.class);testFixture.setAccessible(true);
                try(CoopGeneratedRun r=(CoopGeneratedRun)testFixture.invoke(null,owner,-1);
                    CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                    System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");
                    server.serve(r);
                }return;
            }
            int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]),owner=Integer.parseInt(args[3]);Path root=Paths.get(args[2]);
            Path profile=root.resolve("profile-"+slot);java.nio.file.Files.createDirectories(profile);
            String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral token");
            String base=profile.toAbsolutePath()+File.separator;
            Game.version="0.3.2fix1";Game.versionCode=1006;
            SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
            FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
            Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();config.setTitle("Native private return seat "+slot);
            config.setWindowedMode(slot==0?360:900,slot==0?720:600);
            config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
            Field pending=field("pending");
            new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
                final long deadline=System.nanoTime()+100_000_000_000L;
                int phase=0,settled=0;float instant;
                @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
                @Override public void render(){
                    super.render();
                    try{
                        check(System.nanoTime()<deadline,"native escrow graphical timeout phase "+phase);
                        if(phase==6){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                        if(!(Game.scene() instanceof CoopNativeScene))return;
                        CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                        if(f==null||f.getBoolean("paused"))return;
                        CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                        boolean ready=f.getInt("dueSlot")==slot&&pending.getLong(scene)<0&&client.ready()
                                &&client.latest().getLong("revision")==f.getLong("revision");
                        JsonValue receipt=WarGraphicalSmoke.offer(f,"WAR_CLAIM_RETURN",-1,-1);
                        JsonValue item=WarGraphicalSmoke.sword(f,owner);
                        if(slot!=owner){
                            check(receipt==null&&item==null,"foreign seat cannot see the private original return or item");
                            if(phase==0){
                                more(scene);WndOptions menu=window(scene,WndOptions.class);
                                for(com.shatteredpixel.shatteredpixeldungeon.ui.Button btn:menu.agentMinCliOptionButtons())
                                    check(!btn.agentMinControlText().startsWith("战塔指挥"),"foreign menu contains no private return");
                                WarGraphicalSmoke.pick(scene,"返回");marker(root,"war-escrow-complete-"+slot,"ok");phase=5;return;
                            }
                        }else{
                            if(phase==0&&ready){
                                check(receipt!=null&&item==null,"owner has the exact original private return offer");
                                instant=f.getFloat("decisionTime");more(scene);WarGraphicalSmoke.pick(scene,"战塔指挥 / 装备返还");
                                WarGraphicalSmoke.pick(scene,"领取本人待归还装备");phase=1;return;
                            }
                            if(phase==1){
                                if(++settled<4)return;capture(root,"game-War-escrow-owner-seat-"+slot);
                                WarGraphicalSmoke.pick(scene,"领取 · "+receipt.getString("name"));WarGraphicalSmoke.pick(scene,"确认");phase=2;return;
                            }
                            if(phase==2&&ready){
                                check(receipt!=null&&item==null&&f.getFloat("decisionTime")==instant,"full bag rejection preserves exact private return");
                                int drop=0;for(JsonValue i:f.get("inventory"))if(!i.getBoolean("equipped")&&i.getBoolean("dropAllowed")&&i.getInt("quantity")==1){drop=i.getInt("handle");break;}
                                check(drop>0,"actual owner bag drop available");
                                gesture(button(scene,"背包"),"onClick");window(scene,WndCoopNativeItems.class).openHandle(drop);
                                WarGraphicalSmoke.pick(scene,"丢弃 1 件");phase=3;return;
                            }
                            if(phase==3&&ready){
                                check(receipt!=null&&item==null,"actual drop relieves one physical slot without taking return");
                                instant=f.getFloat("decisionTime");claim(scene,receipt);phase=4;return;
                            }
                            if(phase==4&&ready&&receipt==null&&item!=null){
                                check(f.getFloat("decisionTime")==instant,"actual exact owner reclaim spends zero turns");
                                marker(root,"war-escrow-complete-"+slot,"ok");phase=5;return;
                            }
                        }
                        if(phase==5){
                            if(both(root,"war-escrow-complete")&&client.rttMillis()>=0){
                                int a=hero(f,0).getInt("cell"),b=hero(f,1).getInt("cell");
                                marker(root,"seat-"+slot+".done",f.getString("stream")+" "+a+" "+b+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis());
                                phase=6;System.out.println("PASS live private War return menu owner "+owner+" viewing seat "+slot);return;
                            }
                            if(ready&&!both(root,"war-escrow-complete"))check(scene.send(Kind.WAIT,-1,0),"other seat permits actual owner pickup");
                        }
                    }catch(Throwable e){e.printStackTrace();System.exit(2);}
                }
            },config);
        }
    }

    // The crown copy-rank gate stays closed. This graphical fixture verifies
    // the actual map command UI on the native owned actor already summoned.
    /** Actual controlled D20 production Crown, no injected armor ability.
     * Both original GL clients choose/summon/command through shipping menus.
     * Controlled native D20 boss progression is not a natural playthrough. */
    public static final class BaseCloneCrownGraphicalSmoke {
        static final String PREFIX="base-clone-crown-";
        static boolean hasThird(JsonValue f){
            for(JsonValue row:f.get("availableArmorChoices"))if(row.asInt()==3)return true;
            return false;
        }
        static void noCopy(JsonValue f){
            int blade=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.SHADOW_BLADE.ordinal()+1;
            int armor=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.CLONED_ARMOR.ordinal()+1;
            int seen=0;
            for(JsonValue t:f.get("talents"))if(t.getInt("id")==blade||t.getInt("id")==armor){
                check(t.getInt("rank")==0&&!t.getBoolean("ported")&&!t.getBoolean("upgradeAllowed"),
                        "actual copied ranks remain unavailable in production projection");
                seen++;
            }
            check(seen==2,"actual both copy ranks shown closed after base Crown");
        }
        static void nearTime(float a,float b,String what){check(Math.abs(a-b)<.001f,what+" "+a+" vs "+b);}
        static boolean exists(Path root,String name){return java.nio.file.Files.exists(root.resolve(PREFIX+name));}
        static boolean bothSeats(Path root,String phase){return both(root,PREFIX+phase);}
        static void mark(Path root,String name,String value)throws Exception{marker(root,PREFIX+name,value);}
        static int fixture(CoopGeneratedRun r,int owner){
            int origin=com.shatteredpixel.shatteredpixeldungeon.actors.CoopDwarfKingRecoverySmoke.BaseCloneCrownSmoke.prepareGl(r,owner);
            Hero h=r.party.heroes()[owner],peer=r.party.heroes()[1-owner];
            r.party.refreshVision();
            check(h.pos==origin&&h.armorAbility==null&&peer.armorAbility==null&&r.party.crownUnlocked(),
                    "real D20 Crown consumed before either selection");
            int spawns=0;
            for(int offset:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int cell=origin+offset;
                if(r.floor.adjacent(origin,cell)&&com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.safeDroneCell(r.floor,cell)
                        &&h.fieldOfView[cell]){
                    check(peer.fieldOfView[cell],"every legal native spawn is physically visible to both GL clients");
                    spawns++;
                }
            }
            check(spawns>0,"actual available native base-clone spawn");
            // Isolate a real visible, empty and reachable command cell beyond
            // native one-cell spawn; no terrain or summon is injected.
            com.watabou.utils.PathFinder.buildDistanceMap(origin,r.floor.passable);
            for(int cell=0;cell<r.floor.length();cell++){
                int distance=r.floor.distance(origin,cell);
                if(distance<2||distance>3||!r.floor.insideMap(cell)||!r.floor.passable[cell]||r.floor.pit[cell]
                        ||!h.fieldOfView[cell]||!peer.fieldOfView[cell]||r.floor.traps.get(cell)!=null
                        ||r.floor.plants.get(cell)!=null||r.floor.heaps.get(cell)!=null||r.floor.getTransition(cell)!=null
                        ||com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(cell)!=null
                        ||com.watabou.utils.PathFinder.distance[cell]>3)continue;
                return cell;
            }
            throw new AssertionError("no real visible safe D20 native command cell");
        }
        static void authority(Path room,int owner,boolean hardcore)throws Exception{
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),room,"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopGeneratedRun.startProduction(
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopDwarfKingRecoverySmoke.seed(),
                    HeroClass.ROGUE,HeroClass.ROGUE,hardcore);
                CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                int target=fixture(r,owner);
                mark(room.toAbsolutePath().getParent(),"target",String.valueOf(target));
                System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");
                server.serve(r);
            }
        }
        public static void main(String[] args)throws Exception{
            if("authority".equals(args[0])){
                authority(Paths.get(args[1]),Integer.parseInt(args[2]),Boolean.parseBoolean(args[3]));return;
            }
            int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]),owner=Integer.parseInt(args[3]);
            boolean hardcore=Boolean.parseBoolean(args[4]);
            Path root=Paths.get(args[2]),profile=root.resolve("profile-"+slot);
            java.nio.file.Files.createDirectories(profile);
            int target=Integer.parseInt(receipt(root,PREFIX+"target").trim());
            String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");
            check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral test token");
            String base=profile.toAbsolutePath()+File.separator;
            Game.version="0.3.2fix1";Game.versionCode=1006;
            SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
            FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
            Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
            config.setTitle("Native D20 Shadow Clone Crown seat "+slot);
            if("1".equals(System.getenv("TPD_GRAPHICAL_PORTRAIT")))config.setWindowedMode(360,720);
            else config.setWindowedMode(900,600);
            config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
            Method status=CoopNativeScene.class.getDeclaredMethod("statusTap",float.class,float.class);
            status.setAccessible(true);Field pending=field("pending");
            final String captures="game-D20-base-clone-"+(hardcore?"hardcore":"normal")+owner+"-";
            new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
                final long deadline=System.nanoTime()+130_000_000_000L;
                int phase=0,frames=0,a=-1,b=-1,cloneId=-1;
                long rev,epoch,generation,sequence;
                int actor;
                String stream;
                float ownTime,mateTime,clock,charge;
                boolean peerSummoned=false,arrived=false;
                @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
                void before(JsonValue f){
                    rev=f.getLong("revision");stream=f.getString("stream");epoch=f.getLong("inputEpoch");
                    generation=f.getLong("floorGeneration");sequence=f.getLong("lastSequence")+1;
                    actor=hero(f,owner).getInt("id");ownTime=hero(f,owner).getFloat("nextTime");
                    mateTime=hero(f,1-owner).getFloat("nextTime");clock=f.getFloat("decisionTime");
                    charge=f.getFloat("armorCharge");
                }
                void committed(CoopNativeClient client,JsonValue f,Kind kind,float elapsed){
                    CoopNativeClient.OwnActionReceipt r=client.ownActionReceipt();
                    check(r!=null&&r.kind==kind&&r.actorId==actor&&r.sequence==sequence&&r.revision>rev
                            &&r.revision<=f.getLong("revision")&&stream.equals(r.stream)&&r.epoch==epoch
                            &&r.generation==generation,"exact actual native owner commit "+kind);
                    nearTime(r.nextTime,ownTime+elapsed,"native owner action time "+kind);
                    nearTime(hero(f,1-owner).getFloat("nextTime"),mateTime,"peer clock unchanged "+kind);
                }
                void waitTurn(CoopNativeScene scene,boolean ready)throws Exception{
                    if(ready)gesture(button(scene,"等待"),"onClick");
                }
                boolean blocked(){
                    return exists(root,"choice-issued")&&!exists(root,"chosen")
                            ||exists(root,"summon-issued")&&!exists(root,"summon-committed")
                            ||exists(root,"command-issued")&&!exists(root,"command-committed");
                }
                void markArrived(CoopNativeScene scene,JsonValue ally)throws Exception{
                    if(arrived||!exists(root,"command-committed")||ally==null||ally.getInt("cell")!=target)return;
                    check(ally.getInt("id")==cloneId,"same original native commanded clone");
                    ShadowCloneCommandGraphicalSmoke.sprite(scene,ally);
                    capture(root,captures+"arrived-seat-"+slot);
                    mark(root,"arrived-"+slot,cloneId+" "+target);arrived=true;
                }
                void finish(JsonValue f,CoopNativeClient client)throws Exception{
                    if(!bothSeats(root,"arrived")||client.rttMillis()<0)return;
                    check(receipt(root,PREFIX+"arrived-0").equals(receipt(root,PREFIX+"arrived-1")),
                            "both live native graphical projections agree on original clone actor and command destination");
                    marker(root,"seat-"+slot+".done",f.getString("stream")+" "+a+" "+b+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis());
                    phase=99;
                    System.out.println("PASS real D20 production Crown menu, same native base clone and actual command pointer seat="+slot+" owner="+owner+" hardcore="+hardcore);
                }
                @Override public void render(){
                    super.render();
                    try{
                        check(System.nanoTime()<deadline,"Base Clone D20 GL timeout phase="+phase+" owner="+owner+" slot="+slot+" hardcore="+hardcore);
                        if(phase==99){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                        if(!(Game.scene() instanceof CoopNativeScene))return;
                        CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                        if(f==null||f.getBoolean("paused"))return;
                        CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                        boolean ready=f.getInt("dueSlot")==slot&&pending.getLong(scene)<0&&client.ready()
                                &&client.latest().getLong("revision")==f.getLong("revision")
                                &&client.latest().getLong("inputEpoch")==f.getLong("inputEpoch");
                        int pa=hero(f,0).getInt("cell"),pb=hero(f,1).getInt("cell");
                        if(a<0){a=pa;b=pb;}
                        check(a==pa&&b==pb&&f.getInt("depth")==20&&f.getInt("branch")==0
                                &&f.getBoolean("hardcore")==hardcore&&f.getBoolean("crownUnlocked"),
                                "actual D20 room and independent physical players unchanged");
                        JsonValue ally=ShadowCloneCommandGraphicalSmoke.cloneEntity(f,owner);
                        check(ShadowCloneCommandGraphicalSmoke.cloneEntity(f,1-owner)==null,"no counterfeit peer clone");
                        if(slot!=owner)check(f.getInt("armorAbility")==0&&hasThird(f)&&!f.getBoolean("armorTargeting"),
                                "peer Crown choice remains independently unselected and available");
                        if(phase==0){
                            check(f.getInt("armorAbility")==0&&hasThird(f)&&ally==null
                                    &&f.getString("personalFov").charAt(target)=='1',"actual own unselected Crown and visible native target");
                            if(++frames<5)return;
                            check(rendered(),"actual GL framebuffer");
                            capture(root,captures+"initial-seat-"+slot);mark(root,"initial-"+slot,"ok");
                            phase=1;frames=0;return;
                        }
                        if(!bothSeats(root,"initial"))return;
                        if(slot!=owner){
                            if(!peerSummoned&&exists(root,"summon-committed")&&ally!=null){
                                if(++frames<5)return;
                                ShadowCloneCommandGraphicalSmoke.sprite(scene,ally);
                                cloneId=ally.getInt("id");
                                capture(root,captures+"summoned-seat-"+slot);mark(root,"summoned-"+slot,"ok");
                                peerSummoned=true;frames=0;
                            }
                            if(peerSummoned){
                                if(ally!=null)check(ally.getInt("id")==cloneId,"same actual original clone on peer");
                                markArrived(scene,ally);
                                if(arrived){finish(f,client);return;}
                            }
                            if(!blocked()&&(!exists(root,"summon-committed")||bothSeats(root,"summoned")))waitTurn(scene,ready);
                            return;
                        }
                        if(phase==1&&ready){
                            SpiritHawkGraphicalSmoke.openArmor(scene,f,status);
                            WndOptions choices=window(scene,WndOptions.class);
                            String expected=new com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone().name();
                            check(choices.agentMinCliOptionButtons().length==4
                                    &&expected.equals(choices.agentMinCliOptionButtons()[2].agentMinControlText()),
                                    "actual third Shadow Clone option offered without pending label");
                            phase=2;frames=0;return;
                        }
                        if(phase==2){
                            if(++frames<5)return;
                            capture(root,captures+"choices-seat-"+slot);
                            check(window(scene,WndOptions.class).agentMinSelectOption(2),"actual third Crown menu control");
                            phase=3;frames=0;return;
                        }
                        if(phase==3){
                            if(++frames<5)return;
                            capture(root,captures+"confirm-seat-"+slot);before(f);mark(root,"choice-issued","ok");
                            choose(scene,"确认觉醒");phase=4;frames=0;return;
                        }
                        if(phase==4&&f.getInt("armorAbility")==3){
                            committed(client,f,Kind.CHOOSE_ARMOR_ABILITY,1f);
                            nearTime(f.getFloat("armorCharge"),50f,"original physical ClassArmor charge");
                            check(!f.getBoolean("armorTargeting")&&ally==null,"chosen base clone but not yet summoned");
                            noCopy(f);mark(root,"chosen","ok");phase=5;return;
                        }
                        if(phase==5&&ready){
                            check(f.getBoolean("armorActionAllowed")&&!f.getBoolean("armorTargeting"),"native base summon offered");
                            nearTime(f.getFloat("armorChargeUse"),35f,"original native base clone cost");
                            SpiritHawkGraphicalSmoke.openArmor(scene,f,status);phase=6;frames=0;return;
                        }
                        if(phase==6){
                            if(++frames<5)return;
                            capture(root,captures+"summon-menu-seat-"+slot);before(f);mark(root,"summon-issued","ok");
                            choose(scene,"释放能力");phase=7;frames=0;return;
                        }
                        if(phase==7&&ally!=null){
                            committed(client,f,Kind.ACTIVATE_ARMOR_ABILITY,1f);
                            float after=f.getFloat("armorCharge"),spent=charge-35f;
                            check(Math.abs(after-spent)<.001f||Math.abs(after-(spent+100/500f))<.001f,
                                    "original 35 charge; only one native charger tick allowed");
                            check(f.getBoolean("armorTargeting")&&f.getFloat("armorChargeUse")==0,"native zero-charge command now offered");
                            noCopy(f);
                            if(++frames<5)return;
                            ShadowCloneCommandGraphicalSmoke.sprite(scene,ally);cloneId=ally.getInt("id");
                            capture(root,captures+"summoned-seat-"+slot);mark(root,"summoned-"+slot,"ok");
                            mark(root,"summon-committed","ok");phase=8;frames=0;return;
                        }
                        if(phase==8&&bothSeats(root,"summoned")&&ready){
                            check(ally!=null&&ally.getInt("id")==cloneId&&ally.getInt("cell")!=target,"original native clone not yet at command destination");
                            ShadowCloneCommandGraphicalSmoke.aim(scene,f,status);phase=9;frames=0;return;
                        }
                        if(phase==9){
                            if(++frames<5)return;
                            check(field("aimedKind").get(scene)==Kind.TARGET_ARMOR_ABILITY,"actual native command aim");
                            capture(root,captures+"command-aim-seat-"+slot);before(f);mark(root,"command-issued","ok");
                            ShadowCloneCommandGraphicalSmoke.pointer(scene,target,f);phase=10;frames=0;return;
                        }
                        if(phase==10&&f.getLong("revision")>rev&&pending.getLong(scene)<0){
                            committed(client,f,Kind.TARGET_ARMOR_ABILITY,0f);
                            nearTime(f.getFloat("decisionTime"),clock,"native zero decision time");
                            nearTime(f.getFloat("armorCharge"),charge,"native zero command charge");
                            check(ally!=null&&ally.getInt("id")==cloneId,"same original commanded clone");
                            mark(root,"command-committed","ok");phase=11;return;
                        }
                        if(phase==11){
                            markArrived(scene,ally);
                            if(arrived)finish(f,client);
                            else waitTurn(scene,ready);
                        }
                    }catch(Throwable t){t.printStackTrace();System.exit(1);}
                }
            },config);
        }
    }

    public static final class ShadowCloneCommandGraphicalSmoke {
        static JsonValue cloneEntity(JsonValue f,int owner){
            for(JsonValue e:f.get("entities"))if("ShadowAlly".equals(e.getString("type"))&&e.getInt("summonOwnerSlot",-1)==owner)return e;
            return null;
        }
        static void unknown(JsonValue f,int cell){
            check(f.getString("personalFov").charAt(cell)=='0'&&f.getString("teamFov").charAt(cell)=='0'
                    &&f.getString("renderFov").charAt(cell)=='0'&&f.get("terrain").getInt(cell)<0,
                    "native clone command cannot reveal unknown terrain or pretend to be Hawk vision");
        }
        static void sprite(CoopNativeScene scene,JsonValue ally)throws Exception{
            check(ally!=null&&"ShadowSprite".equals(ally.getString("spriteType")),"original native ShadowAlly and ShadowSprite");
            java.util.Map<?,?> drawn=(java.util.Map<?,?>)field("drawn").get(scene);
            Object obj=drawn.get(ally.getInt("id"));
            check(obj instanceof com.watabou.noosa.Image&&((com.watabou.noosa.Image)obj).visible
                    &&((com.watabou.noosa.Image)obj).width==12f&&((com.watabou.noosa.Image)obj).height==15f,
                    "real original shadow visual, not fallback cell rectangle");
            check(rendered(),"actual native GL framebuffer");
        }
        static void pointer(CoopNativeScene scene,int cell,JsonValue f)throws Exception{
            int w=f.getInt("width"),x=cell%w-field("left").getInt(scene),y=cell/w-field("top").getInt(scene);
            check(x>=0&&x<field("cols").getInt(scene)&&y>=0&&y<field("rows").getInt(scene),"actual target lies in displayed native map");
            com.watabou.noosa.Group map=(com.watabou.noosa.Group)field("map").get(scene);
            com.watabou.utils.Point point=map.camera().cameraToScreen(field("originX").getInt(scene)+16*x+8,
                    field("originY").getInt(scene)+16*y+8);
            check(point.x>=0&&point.x<Game.width&&point.y>=0&&point.y<Game.height,"actual rendered map pointer center within display");
            com.watabou.input.PointerEvent.addPointerEvent(new com.watabou.input.PointerEvent(point.x,point.y,43,
                    com.watabou.input.PointerEvent.Type.DOWN,com.watabou.input.PointerEvent.LEFT));
            com.watabou.input.PointerEvent.addPointerEvent(new com.watabou.input.PointerEvent(point.x,point.y,43,
                    com.watabou.input.PointerEvent.Type.UP,com.watabou.input.PointerEvent.LEFT));
        }

        static void aim(CoopNativeScene scene,JsonValue f,Method status)throws Exception{
            status.invoke(scene,10f,12f);choose(scene,"天赋与能力");
            choose(scene,"护甲能力 · "+(int)f.getFloat("armorCharge")+"%");
            choose(scene,"选择目标");
        }
        static void nearTime(float a,float b,String msg){check(Math.abs(a-b)<.001f,msg+" "+a+" vs "+b);}
        static void authority(Path room,int owner)throws Exception{
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),room,"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.ROGUE,HeroClass.ROGUE);
                CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                int target=com.shatteredpixel.shatteredpixeldungeon.actors.CoopRogueSmoke.ShadowCloneCommandSmoke.socketFixture(r,owner);
                marker(room.toAbsolutePath().getParent(),"shadow-command-target",String.valueOf(target));
                System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");
                server.serve(r);
            }
        }
        public static void main(String[] args)throws Exception{
            if("authority".equals(args[0])){authority(Paths.get(args[1]),Integer.parseInt(args[2]));return;}
            int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]),owner=Integer.parseInt(args[3]);
            Path root=Paths.get(args[2]),profile=root.resolve("profile-"+slot);java.nio.file.Files.createDirectories(profile);
            int target=Integer.parseInt(receipt(root,"shadow-command-target").trim());
            String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral test token");
            String base=profile.toAbsolutePath()+File.separator;Game.version="0.3.2fix1";Game.versionCode=1006;
            SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
            FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
            Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();config.setTitle("Coop native Shadow Clone seat "+slot);
            if("1".equals(System.getenv("TPD_GRAPHICAL_PORTRAIT")))config.setWindowedMode(360,720);else config.setWindowedMode(900,600);
            config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
            Method status=CoopNativeScene.class.getDeclaredMethod("statusTap",float.class,float.class);status.setAccessible(true);
            Field pending=field("pending");
            new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
                final long deadline=System.nanoTime()+120_000_000_000L;
                int phase=0,frames=0,waited=0,a=-1,b=-1,cloneId=-1;long rev;float ownTime,mateTime,clock,charge;
                final String prefix="game-D1-shadow-command-"+owner+"-";
                @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
                void before(JsonValue f){rev=f.getLong("revision");ownTime=hero(f,owner).getFloat("nextTime");
                    mateTime=hero(f,1-owner).getFloat("nextTime");clock=f.getFloat("decisionTime");charge=f.getFloat("armorCharge");}
                void instant(JsonValue f){
                    check(f.getLong("revision")>rev&&"TARGET_ARMOR_ABILITY".equals(f.get("event").getString("kind",""))
                            &&f.get("event").getInt("actorId")==hero(f,owner).getInt("id"),"actual native command event belongs to owner");
                    nearTime(hero(f,owner).getFloat("nextTime"),ownTime,"original zero-time command");
                    nearTime(hero(f,1-owner).getFloat("nextTime"),mateTime,"peer clock unchanged");
                    nearTime(f.getFloat("decisionTime"),clock,"decision boundary unchanged");
                    nearTime(f.getFloat("armorCharge"),charge,"original zero charge");
                }
                void waitTurn(CoopNativeScene scene,boolean ready)throws Exception{if(ready){gesture(button(scene,"等待"),"onClick");waited++;}}
                void finish(JsonValue f,CoopNativeClient client)throws Exception{
                    if(both(root,"shadow-recalled")&&client.rttMillis()>=0){
                        marker(root,"seat-"+slot+".done",f.getString("stream")+" "+a+" "+b+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis());
                        phase=99;System.out.println("PASS genuine shadow clone actual GL unknown pointer, private visual and self recall seat="+slot+" owner="+owner);
                    }
                }
                @Override public void render(){
                    super.render();
                    try{
                        check(System.nanoTime()<deadline,"Shadow Clone GL timeout phase="+phase+" slot="+slot);
                        if(phase==99){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                        if(!(Game.scene() instanceof CoopNativeScene))return;
                        CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();if(f==null||f.getBoolean("paused"))return;
                        CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                        boolean ready=f.getInt("dueSlot")==slot&&pending.getLong(scene)<0&&client.ready()
                                &&client.latest().getLong("revision")==f.getLong("revision")&&client.latest().getLong("inputEpoch")==f.getLong("inputEpoch");
                        int pa=hero(f,0).getInt("cell"),pb=hero(f,1).getInt("cell");if(a<0){a=pa;b=pb;}
                        check(a==pa&&b==pb,"actual original clone commands move neither hero");
                        unknown(f,target);JsonValue ally=cloneEntity(f,owner);
                        if(phase==0){
                            check(f.getBoolean("crownUnlocked")&&f.getInt("armorAbility")==3&&f.getBoolean("armorTargeting"),"native physical Crown controlled preselected fixture, not production unlocked");
                            if(++frames<5)return;
                            sprite(scene,ally);cloneId=ally.getInt("id");capture(root,prefix+"initial-seat-"+slot);
                            marker(root,"shadow-initial-"+slot,"ok");phase=1;frames=0;return;
                        }
                        if(!both(root,"shadow-initial"))return;
                        if(ally!=null)check(ally.getInt("id")==cloneId,"same original native actor ID");
                        if(slot!=owner){
                            if(phase==1){
                                if(!java.nio.file.Files.exists(root.resolve("shadow-unknown-command"))||ally!=null){waitTurn(scene,ready);return;}
                                if(++frames<5){waitTurn(scene,ready);return;}
                                check(!((java.util.Map<?,?>)field("drawn").get(scene)).containsKey(cloneId)&&rendered(),"no unseen live native sprite leaked");
                                capture(root,prefix+"hidden-seat-"+slot);marker(root,"shadow-hidden-"+slot,"ok");
                                phase=2;frames=0;return;
                            }
                            if(phase==2){
                                if(!java.nio.file.Files.exists(root.resolve("shadow-recall-command"))||ally==null
                                        ||!near(ally.getInt("cell"),hero(f,owner).getInt("cell"),f.getInt("width"))){waitTurn(scene,ready);return;}
                                if(++frames<5)return;
                                sprite(scene,ally);capture(root,prefix+"recalled-seat-"+slot);marker(root,"shadow-recalled-"+slot,"ok");
                                phase=3;return;
                            }
                            if(phase==3)finish(f,client);
                            return;
                        }
                        if(phase==1&&ready){aim(scene,f,status);phase=2;frames=0;return;}
                        if(phase==2){
                            if(++frames<5)return;
                            check(field("aimedKind").get(scene)==Kind.TARGET_ARMOR_ABILITY,"actual armor menu entered native aim");
                            capture(root,prefix+"unknown-aim-seat-"+slot);before(f);pointer(scene,target,f);phase=3;return;
                        }
                        if(phase==3&&ready&&f.getLong("revision")>rev){
                            instant(f);marker(root,"shadow-unknown-command","ok");phase=4;frames=0;waited=0;return;
                        }
                        if(phase==4){
                            if(ally!=null||waited<20){waitTurn(scene,ready);return;}
                            if(++frames<5)return;
                            check(!((java.util.Map<?,?>)field("drawn").get(scene)).containsKey(cloneId)&&rendered(),"actual owner's unknown live clone not exposed");
                            capture(root,prefix+"hidden-seat-"+slot);marker(root,"shadow-hidden-"+slot,"ok");phase=5;return;
                        }
                        if(phase==5&&both(root,"shadow-hidden")&&ready){aim(scene,f,status);phase=6;frames=0;return;}
                        if(phase==6){
                            if(++frames<5)return;
                            capture(root,prefix+"recall-aim-seat-"+slot);before(f);pointer(scene,hero(f,owner).getInt("cell"),f);phase=7;return;
                        }
                        if(phase==7&&ready&&f.getLong("revision")>rev){
                            instant(f);marker(root,"shadow-recall-command","ok");phase=8;frames=0;return;
                        }
                        if(phase==8){
                            if(ally==null||!near(ally.getInt("cell"),hero(f,owner).getInt("cell"),f.getInt("width"))){waitTurn(scene,ready);return;}
                            if(++frames<5)return;
                            sprite(scene,ally);capture(root,prefix+"recalled-seat-"+slot);marker(root,"shadow-recalled-"+slot,"ok");phase=9;return;
                        }
                        if(phase==9)finish(f,client);
                    }catch(Throwable e){e.printStackTrace();System.exit(2);}
                }
            },config);
        }
    }

    /** Two real GL clients in each room mode. The same native visibility fixture
     * used by actor/TCP regressions supplies the geometry. Only screen input moves
     * the scout: neither client nor test writes a FOV mask or visible entity list. */
    public static final class VisionModeGraphicalSmoke {
        private static JsonValue entity(JsonValue f,int id){
            for(JsonValue row:f.get("entities"))if(row.getInt("id")==id)return row;
            return null;
        }
        private static boolean pair(JsonValue a,int cell){
            for(int i=0;i<a.size;i+=2)if(a.getInt(i)==cell)return true;
            return false;
        }
        private static void projection(CoopNativeScene scene,JsonValue f,Bundle b,boolean observer,int stage)throws Exception{
            boolean hardcore=b.getBoolean("hardcore");
            boolean[] expected=VisionModeSmoke.expected(hardcore,observer,stage);
            check(f.getBoolean("hardcore")==hardcore&&f.getInt("depth")==1,"actual authenticated room mode");
            int[] cells=VisionModeSmoke.markers(b),tiles=VisionModeSmoke.terrain();
            for(int i=0;i<cells.length;i++){
                int cell=cells[i],w=f.getInt("width");
                int x=cell%w-field("left").getInt(scene),y=cell/w-field("top").getInt(scene);
                check(x>=0&&x<field("cols").getInt(scene)&&y>=0&&y<field("rows").getInt(scene),
                        "marker inside real viewport (not absent because cropped): "+i);
                check((f.getString("personalFov").charAt(cell)=='1')==expected[0]
                                &&(f.getString("renderFov").charAt(cell)=='1')==expected[1]
                                &&(f.getString("teamFov").charAt(cell)=='1')==expected[1]
                                &&f.get("terrain").getInt(cell)==(expected[2]?tiles[i]:-1),
                        "actual distinct personal FOV, effective rendering and terrain memory: "+i+" stage "+stage);
            }
            int id=b.getInt("mob");
            JsonValue enemy=entity(f,id);
            check((enemy!=null)==expected[1]&&(heapAt(f,b.getInt("heap"))!=null)==expected[1]
                            &&pair(f.get("traps"),b.getInt("trap"))==expected[1]
                            &&pair(f.get("plants"),b.getInt("plant"))==expected[1]
                            &&pair(f.get("hazards"),b.getInt("web"))==expected[1],
                    "native wire entity and dynamic markers only in actual effective sight");
            if(enemy!=null)check(enemy.getInt("hp")==500&&enemy.getString("spriteType").equals("GnollSprite"),"same live hostile, no damage or substitute actor");
            Image sprite=(Image)((Map<?,?>)field("drawn").get(scene)).get(id);
            Group map=(Group)field("map").get(scene);
            check(expected[1]?sprite!=null&&sprite.visible&&sprite.width()>0&&sprite.height()>0&&map.members.contains(sprite)
                            :sprite==null,"actual render group contains the expected live Gnoll sprite only");
            check(rendered(),"real rendered GL framebuffer");
        }
        public static void main(String[] args)throws Exception{
            if("authority".equals(args[0])){
                int viewer=Integer.parseInt(args[2]);boolean hardcore=Boolean.parseBoolean(args[3]);
                Path room=Paths.get(args[1]);
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),room,"0.3.2fix1",1006);
                try(CoopGeneratedRun run=VisionModeSmoke.start(hardcore);
                    CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                    Bundle fixture=VisionModeSmoke.fixture(run,viewer,hardcore);
                    // The isolated harness shares only its controlled assertion coordinates.
                    // Gameplay projections still arrive solely over the two real sockets.
                    int[] cells=VisionModeSmoke.markers(fixture);
                    marker(room.getParent(),"vision-fixture",fixture.getInt("c")+" "+fixture.getInt("mob")+" "
                            +cells[0]+" "+cells[1]+" "+cells[2]+" "+cells[3]+" "+cells[4]);
                    System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");
                    server.serve(run);
                }
                return;
            }
            int port=Integer.parseInt(args[0]),seat=Integer.parseInt(args[1]),viewer=Integer.parseInt(args[3]),scout=1-viewer;
            boolean hardcore=Boolean.parseBoolean(args[4]),observer=seat==viewer;
            Path root=Paths.get(args[2]),profile=root.resolve("profile-"+seat);
            java.nio.file.Files.createDirectories(profile);
            String[] row=receipt(root,"vision-fixture").split(" ");
            Bundle b=new Bundle();b.put("hardcore",hardcore);
            String[] keys={"c","mob","enemy","heap","trap","plant","web"};
            check(row.length==keys.length,"controlled assertion coordinates");
            for(int i=0;i<row.length;i++)b.put(keys[i],Integer.parseInt(row[i]));
            int c=b.getInt("c"),enemy=b.getInt("enemy");
            String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral token");
            String base=profile.toAbsolutePath()+File.separator;
            Game.version="0.3.2fix1";Game.versionCode=1006;
            SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
            FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
            Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
            config.setTitle("Native "+(hardcore?"hardcore":"shared")+" visibility seat "+seat);
            // Keep the observer's distant marker inside the camera even while the
            // scout is absent. A crop is never counted as a privacy test success.
            config.setWindowedMode(1100,600);config.setPreferencesConfig(base,Files.FileType.Absolute);
            config.disableAudio(true);config.setForegroundFPS(30);
            new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
                final long deadline=System.nanoTime()+115_000_000_000L;
                int phase=0,frames=0;
                long submittedRevision=-1,probeSequence=-1;
                void observation(CoopNativeScene scene,JsonValue f,int stage)throws Exception{
                    projection(scene,f,b,observer,stage);
                    capture(root,"game-Vision-"+(hardcore?"hardcore":"shared")+"-viewer-"+viewer+"-seat-"+seat+"-stage-"+stage);
                }
                void movement(CoopNativeScene scene,JsonValue f,int pos,int goal)throws Exception{
                    if(f.getInt("dueSlot")!=seat||submittedRevision==f.getLong("revision"))return;
                    submittedRevision=f.getLong("revision");
                    if(observer)gesture(button(scene,"等待"),"onClick");
                    else pointer(scene,pos+Integer.signum(goal-pos),f);
                }
                @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",seat,token);}
                @Override public void render(){
                    super.render();
                    try{
                        check(System.nanoTime()<deadline,"native graphical vision timeout seat "+seat+" phase "+phase);
                        if(phase==5){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                        if(!(Game.scene() instanceof CoopNativeScene))return;
                        CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                        if(f==null||f.getBoolean("paused"))return;
                        CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                        if(client==null||!client.ready()||client.latest().getLong("revision")!=f.getLong("revision")
                                ||field("pending").getLong(scene)>=0)return;
                        int pos=hero(f,scout).getInt("cell");
                        check(hero(f,viewer).getInt("cell")==c-3,"real observer stays stationary");
                        if(phase==0){
                            check(pos==c-1,"initial actual scout cell");
                            if(client.rttMillis()<0||++frames<4)return;
                            observation(scene,f,0);marker(root,"vision-initial-"+seat,"ready");frames=0;phase=1;return;
                        }
                        if(phase==1){
                            if(!both(root,"vision-initial"))return;
                            check(pos>=c-1&&pos<=c+2,"actual scout walked along fixture corridor");
                            if(pos!=c+2){movement(scene,f,pos,c+2);return;}
                            if(++frames<5)return;
                            observation(scene,f,1);marker(root,"vision-revealed-"+seat,"ready");frames=0;phase=2;return;
                        }
                        if(phase==2){
                            if(!both(root,"vision-revealed"))return;
                            // Both clients remain still. The observer's actual pointer
                            // taps the now-team-visible enemy in the default room (or
                            // the unknown same coordinate in hardcore). Neither is
                            // a valid personal attack: check the real UI and sequence.
                            if(observer&&probeSequence<0){
                                probeSequence=f.getLong("lastSequence");
                                pointer(scene,enemy,f);return;
                            }
                            if(++frames<5)return;
                            if(observer){
                                check(f.getLong("lastSequence")==probeSequence&&field("pending").getLong(scene)<0&&field("goal").getInt(scene)<0,
                                        "actual other-seat-only target tap does not send attack, spend a turn or auto-route");
                                if(!hardcore)check(((String)field("notice").get(scene)).contains("需要本人视野"),
                                        "actual shared target tap shows personal sight requirement");
                            }
                            projection(scene,f,b,observer,1);
                            marker(root,"vision-probed-"+seat,"ready");frames=0;phase=3;return;
                        }
                        if(phase==3){
                            if(!both(root,"vision-probed"))return;
                            check(pos>=c-1&&pos<=c+2,"actual scout retreat along fixture corridor");
                            if(pos!=c-1){movement(scene,f,pos,c-1);return;}
                            if(++frames<5)return;
                            observation(scene,f,2);marker(root,"vision-retreated-"+seat,"ready");phase=4;return;
                        }
                        if(phase==4&&both(root,"vision-retreated")){
                            projection(scene,f,b,observer,2);
                            marker(root,"seat-"+seat+".done",f.getString("stream")+" "+hero(f,0).getInt("cell")+" "+
                                    hero(f,1).getInt("cell")+" "+seat+" "+f.getLong("revision")+" "+client.rttMillis());
                            phase=5;System.out.println("PASS actual GL "+(hardcore?"hardcore":"shared")+" visibility seat "+seat+" observer "+viewer+
                                    ", real scout steps, distant target sprite visibility, native personal targeting and retreat terrain memory");
                        }
                    }catch(Throwable error){error.printStackTrace();System.exit(2);}
                }
            },config);
        }
    }
}
