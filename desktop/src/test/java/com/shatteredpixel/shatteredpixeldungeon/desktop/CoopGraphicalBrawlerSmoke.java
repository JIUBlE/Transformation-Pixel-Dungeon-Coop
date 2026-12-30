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
}
