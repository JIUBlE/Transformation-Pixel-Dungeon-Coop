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
                                // Normal room disclosure follows the native union, while
                                // the prior assertion still proves no personal sight.
                                check(f.get("terrain").getInt(scout)>=0&&f.getString("renderFov").charAt(scout)=='1',
                                        "peer renders shared native explored terrain");
                                java.util.Map<?,?> drawn=(java.util.Map<?,?>)field("drawn").get(scene);
                                int width=f.getInt("width");
                                int left=field("left").getInt(scene),top=field("top").getInt(scene);
                                int cols=field("cols").getInt(scene),rows=field("rows").getInt(scene);
                                boolean inViewport=scout%width>=left&&scout%width<left+cols
                                        &&scout/width>=top&&scout/width<top+rows;
                                check(drawn.containsKey(ally.getInt("id"))==inViewport&&rendered(),
                                        "native shared-visible hawk sprite follows actual viewport bounds");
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
    /** Genuine two-seat D20 return merchant menu, using live map and window
     * pointer events rather than directly invoking submit or option handlers. */
    public static final class GreatShoperConsentGraphicalSmoke {
        static JsonValue actor(JsonValue f,String type){
            for(JsonValue e:f.get("entities"))if(type.equals(e.getString("type")))return e;
            return null;
        }
        static boolean vote(JsonValue f,int seat){return f.getBoolean(seat==0?"firstReturnBossVote":"secondReturnBossVote");}
        static boolean buff(JsonValue f,int seat,String name){
            for(JsonValue b:hero(f,seat).get("buffs"))if(name.equals(b.asString()))return true;
            return false;
        }
        static WndOptions dialog(CoopNativeScene scene){
            for(com.watabou.noosa.Gizmo g:scene.members)if(g instanceof WndOptions){
                WndOptions w=(WndOptions)g;
                for(com.shatteredpixel.shatteredpixeldungeon.ui.Button button:w.agentMinCliOptionButtons())
                    if("coop.return.shopkeeper.start".equals(button.agentMinControlId()))return w;
            }
            return null;
        }
        static com.shatteredpixel.shatteredpixeldungeon.ui.Button option(WndOptions w,boolean agree){
            String id="coop.return.shopkeeper."+(agree?"start":"decline"),name=agree?"同意挑战":"撤回同意";
            for(com.shatteredpixel.shatteredpixeldungeon.ui.Button b:w.agentMinCliOptionButtons())if(id.equals(b.agentMinControlId())){
                check(name.equals(b.agentMinControlText())&&b.isVisible()&&b.isActive()&&w.agentMinCliOptionCurrent(b),
                        "actual enabled native return consent option "+name);
                return b;
            }
            throw new AssertionError("missing actual return consent option "+name);
        }
        static void click(WndOptions w,boolean agree){
            com.shatteredpixel.shatteredpixeldungeon.ui.Button b=option(w,agree);
            com.watabou.utils.Point pt=b.camera().cameraToScreen(b.left()+b.width()/2f,b.top()+b.height()/2f);
            check(pt.x>=0&&pt.x<Game.width&&pt.y>=0&&pt.y<Game.height,"actual rendered return consent button center");
            com.watabou.input.PointerEvent.addPointerEvent(new com.watabou.input.PointerEvent(pt.x,pt.y,63,
                    com.watabou.input.PointerEvent.Type.DOWN,com.watabou.input.PointerEvent.LEFT));
            com.watabou.input.PointerEvent.addPointerEvent(new com.watabou.input.PointerEvent(pt.x,pt.y,63,
                    com.watabou.input.PointerEvent.Type.UP,com.watabou.input.PointerEvent.LEFT));
        }
        static void sprite(CoopNativeScene scene,JsonValue e,String type,float width,float height)throws Exception{
            check(e!=null&&type.equals(e.getString("spriteType")),"genuine original return encounter sprite type "+type);
            java.util.Map<?,?> drawn=(java.util.Map<?,?>)field("drawn").get(scene);
            Object object=drawn.get(e.getInt("id"));
            check(object instanceof com.watabou.noosa.Image&&((com.watabou.noosa.Image)object).visible
                    &&((com.watabou.noosa.Image)object).width==width&&((com.watabou.noosa.Image)object).height==height,
                    "actual original visible sprite frame, not fallback marker "+type);
            check(rendered(),"actual nonempty GL framebuffer");
        }
        static void authority(Path room,int initiator)throws Exception{
            String checkpoint=System.getenv("TPD_RETURN_BOSS_CHECKPOINT");
            check(checkpoint!=null&&java.nio.file.Files.isRegularFile(Paths.get(checkpoint).resolve("coop-room-v1.dat")),
                    "explicit newly generated controlled D24 checkpoint");
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),room,"0.3.2fix1",1006);
            try(CoopGeneratedRun r=com.shatteredpixel.shatteredpixeldungeon.actors.CoopYogBossSmoke.restore(Paths.get(checkpoint));
                CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                int id=com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.GreatShoperConsentSmoke.prepare(r,initiator);
                check(id>0&&!r.floor.locked&&r.party.ascending()&&r.party.amuletHolder()==initiator,
                        "actual eligible native optional encounter reached on return");
                System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");
                server.serve(r);
            }
        }
        public static void main(String[] args)throws Exception{
            if("authority".equals(args[0])){authority(Paths.get(args[1]),Integer.parseInt(args[2]));return;}
            if("ack-classifier".equals(args[0])){
                // Headless check of the exact production acknowledgement path;
                // the actual scene/UI event processing is tested by the GL case.
                Method m=CoopNativeScene.class.getDeclaredMethod("automation",Kind.class);m.setAccessible(true);
                check((Boolean)m.invoke(null,Kind.START_RETURN_BOSS)&&(Boolean)m.invoke(null,Kind.CANCEL)
                        &&!(Boolean)m.invoke(null,Kind.WAIT)&&!(Boolean)m.invoke(null,Kind.CELL),
                        "vote ack is immediate, real gameplay actions still require a native event");
                System.out.println("PASS return consent ack classifier (headless, not GL)");return;
            }
            int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]),initiator=Integer.parseInt(args[3]);
            Path root=Paths.get(args[2]),profile=root.resolve("profile-"+slot);java.nio.file.Files.createDirectories(profile);
            String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral graphical token");
            String base=profile.toAbsolutePath()+File.separator;Game.version="0.3.2fix1";Game.versionCode=1006;
            SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
            FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
            Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();config.setTitle("Coop native return merchant seat "+slot);
            if("1".equals(System.getenv("TPD_GRAPHICAL_PORTRAIT")))config.setWindowedMode(360,720);else config.setWindowedMode(900,600);
            config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
            Field pending=field("pending");
            new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
                final long deadline=System.nanoTime()+120_000_000_000L;
                final String prefix="game-D20-greatshoper-consent-"+initiator+"-";
                int phase=0,frames=0,id=-1,a=-1,b=-1,gold,ash;long revision,epoch,generation;float time;
                @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
                boolean settled(){return ++frames>=5;}
                void next(int p){phase=p;frames=0;}
                void capturePhase(String name)throws Exception{capture(root,prefix+name+"-seat-"+slot);marker(root,"return-boss-"+name+"-"+slot,"ok");}
                void unchanged(JsonValue f){
                    check(f.getInt("depth")==20&&f.getBoolean("ascending")&&f.getInt("amuletHolder")==initiator
                            &&f.getLong("floorGeneration")==generation&&f.getLong("inputEpoch")==epoch
                            &&f.getLong("revision")==revision&&Math.abs(f.getFloat("decisionTime")-time)<.001f
                            &&f.getInt("gold")==gold&&f.getInt("ashCredits")==ash
                            &&hero(f,0).getInt("cell")==a&&hero(f,1).getInt("cell")==b
                            &&f.getInt("returnBossId")==id&&actor(f,"ShopBoss")!=null&&actor(f,"GreatShoper")==null
                            &&!buff(f,0,"GoldCurse")&&!buff(f,1,"GoldCurse")&&!buff(f,0,"LockedFloor")&&!buff(f,1,"LockedFloor"),
                            "single vote or withdrawal cannot spend time, gold, ash or alter native floor, position, or curse");
                }
                void open(CoopNativeScene scene,JsonValue f)throws Exception{
                    check(dialog(scene)==null,"no stale consent modal");
                    JsonValue npc=actor(f,"ShopBoss");
                    check(npc!=null&&near(hero(f,slot).getInt("cell"),npc.getInt("cell"),f.getInt("width")),
                            "own real visible merchant is adjacent");
                    ShadowCloneCommandGraphicalSmoke.pointer(scene,npc.getInt("cell"),f);
                    frames=0;
                }
                @Override public void render(){
                    super.render();
                    try{
                        check(System.nanoTime()<deadline,"return merchant GL timeout seat="+slot+" phase="+phase);
                        if(phase==99){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                        if(!(Game.scene() instanceof CoopNativeScene))return;
                        CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                        if(f==null||f.getBoolean("paused"))return;
                        CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                        JsonValue latest=client.latest();
                        boolean ready=pending.getLong(scene)<0&&client.ready()&&latest!=null
                                &&latest.getLong("revision")==f.getLong("revision")&&latest.getLong("inputEpoch")==f.getLong("inputEpoch")
                                &&latest.getInt("returnBossId")==f.getInt("returnBossId")
                                &&vote(latest,0)==vote(f,0)&&vote(latest,1)==vote(f,1);
                        WndOptions w=dialog(scene);
                        if(phase==0&&ready){
                            JsonValue npc=actor(f,"ShopBoss");
                            if(npc==null||f.getInt("returnBossId")!=npc.getInt("id")||!settled())return;
                            id=npc.getInt("id");a=hero(f,0).getInt("cell");b=hero(f,1).getInt("cell");gold=f.getInt("gold");ash=f.getInt("ashCredits");
                            revision=f.getLong("revision");epoch=f.getLong("inputEpoch");generation=f.getLong("floorGeneration");time=f.getFloat("decisionTime");
                            check(!vote(f,0)&&!vote(f,1),"both actual native initial votes off");unchanged(f);
                            sprite(scene,npc,"ShopkeeperSprite",14f,14f);
                            open(scene,f);next(1);return;
                        }
                        if(phase==1&&w!=null){
                            if(!settled())return;option(w,true);option(w,false);
                            check(rendered(),"actual consent modal GL framebuffer");capturePhase("menu");next(2);return;
                        }
                        if(phase==2&&both(root,"return-boss-menu")&&ready&&w!=null){
                            click(w,slot==initiator);next(3);return;
                        }
                        if(phase==3&&ready&&w==null&&vote(f,initiator)&&!vote(f,1-initiator)){
                            if(!settled())return;unchanged(f);
                            check(FriendlyFireGraphicalSmoke.hud(scene).contains("店主挑战"),"actual shared HUD displays pending return consent");
                            capturePhase("one");next(4);return;
                        }
                        if(phase==4&&both(root,"return-boss-one")&&ready){
                            if(slot==initiator){open(scene,f);next(5);}else next(6);
                            return;
                        }
                        if(phase==5&&ready&&w!=null){
                            if(!settled())return;click(w,false);next(6);return;
                        }
                        if(phase==6&&ready&&w==null&&!vote(f,0)&&!vote(f,1)){
                            if(!settled())return;unchanged(f);
                            check(!FriendlyFireGraphicalSmoke.hud(scene).contains("店主挑战")&&!FriendlyFireGraphicalSmoke.hud(scene).contains("等待另一位队员"),"actual shared HUD removes withdrawn consent");
                            capturePhase("withdrawn");next(7);return;
                        }
                        if(phase==7&&both(root,"return-boss-withdrawn")&&ready){
                            if(slot==initiator){open(scene,f);next(8);}else next(9);
                            return;
                        }
                        if(phase==8&&ready&&w!=null){
                            if(!settled())return;click(w,true);next(9);return;
                        }
                        if(phase==9&&ready&&w==null&&vote(f,initiator)&&!vote(f,1-initiator)){
                            if(!settled())return;unchanged(f);capturePhase("renewed");next(10);return;
                        }
                        if(phase==10&&both(root,"return-boss-renewed")&&ready){
                            if(slot!=initiator){open(scene,f);next(11);}else next(12);
                            return;
                        }
                        if(phase==11&&ready&&w!=null){
                            if(!settled())return;click(w,true);next(12);return;
                        }
                        if(phase==12&&ready&&w==null&&actor(f,"GreatShoper")!=null){
                            if(!settled())return;
                            JsonValue boss=f.get("boss"),body=actor(f,"GreatShoper");
                            check(f.getInt("depth")==20&&f.getLong("floorGeneration")==generation&&f.getLong("revision")>revision
                                    &&f.getInt("returnBossId")==-1&&actor(f,"ShopBoss")==null&&!vote(f,0)&&!vote(f,1)
                                    &&f.getInt("ashCredits")==ash&&f.getInt("amuletHolder")==initiator
                                    &&hero(f,0).getInt("cell")==a&&hero(f,1).getInt("cell")==b
                                    &&buff(f,0,"GoldCurse")&&buff(f,1,"GoldCurse")&&buff(f,0,"LockedFloor")&&buff(f,1,"LockedFloor")
                                    &&boss!=null&&!boss.isNull()&&boss.getInt("maxHp")==1500,
                                    "actual two-seat original boss entry, both native locks/curses, no displacement or premature ash");
                            sprite(scene,body,"GreatShoperSprite",15f,16f);
                            com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock hud=(com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock)field("bossStatus").get(scene);
                            check(hud.text().contains("/1500")&&!FriendlyFireGraphicalSmoke.hud(scene).contains("店主挑战")
                                    &&!FriendlyFireGraphicalSmoke.hud(scene).contains("等待另一位队员"),
                                    "actual original boss health and consumed consent HUD");
                            capturePhase("entered");next(13);return;
                        }
                        if(phase==13&&both(root,"return-boss-entered")&&client.rttMillis()>=0){
                            marker(root,"seat-"+slot+".done",f.getString("stream")+" "+a+" "+b+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis());
                            System.out.println("PASS actual GL native D20 return merchant consent/withdraw/renew/entry seat="+slot+" initiator="+initiator);
                            next(99);
                        }
                    }catch(Throwable e){e.printStackTrace();System.exit(2);}
                }
            },config);
        }
    }

    /** Actual two independent GL clients, authentic native Tower replicas.
     * Mixed original classes, original atlas tiles/tints and Myriad overlay. */
    public static final class TowerReplicaAppearanceGraphicalSmoke {
        private static Object auraTexture;
        private static boolean near(float a,float b){return Math.abs(a-b)<.0001f;}
        private static void checkDrawn(CoopNativeScene scene,JsonValue e)throws Exception{
            java.util.Map<?,?> drawn=(java.util.Map<?,?>)field("drawn").get(scene);
            Object object=drawn.get(e.getInt("id"));check(object instanceof com.watabou.noosa.Image,"actual visible original replica on the GL scene");
            com.watabou.noosa.Image im=(com.watabou.noosa.Image)object;
            String type=e.getString("type"),cl=e.getString("replicaAppearanceClass");
            com.watabou.noosa.Image original=com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite.avatar(
                    HeroClass.valueOf(cl),e.getInt("replicaAppearanceTier"),0);
            try{
                com.watabou.utils.RectF a=im.frame(),b=original.frame();
                check(im.texture==original.texture&&near(a.left,b.left)&&near(a.top,b.top)
                        &&near(a.right,b.right)&&near(a.bottom,b.bottom)&&im.width==original.width&&im.height==original.height,
                        "real original shipped class and armor avatar frame, not local hero or fallback mark");
            }finally{original.destroy();}
            check(e.getInt("summonOwnerSlot")==-1,"hostile observed silhouette not player-owned");
            Field auraField=im.getClass().getDeclaredField("aura");auraField.setAccessible(true);
            com.shatteredpixel.shatteredpixeldungeon.effects.Flare aura=(com.shatteredpixel.shatteredpixeldungeon.effects.Flare)auraField.get(im);
            check(aura.camera()==im.camera()&&near(aura.angularSpeed,90f)&&near(aura.x,im.center().x)
                    &&near(aura.y,im.center().y),"real original aura at moving avatar center");
            Field textureField=aura.getClass().getDeclaredField("texture");textureField.setAccessible(true);
            Object actualAuraTexture=textureField.get(aura);
            if(auraTexture==null)auraTexture=actualAuraTexture;
            check(actualAuraTexture==auraTexture,"repeated committed GL frames reuse one actual native flare texture");
            if("MyriadBlackShadow".equals(type)){
                check(near(im.am,.94f)&&near(im.rm,.06f),"actual native black tint/alpha");
                Field field=im.getClass().getDeclaredField("overlay");field.setAccessible(true);
                com.watabou.noosa.Image overlay=(com.watabou.noosa.Image)field.get(im);
                check(overlay.texture==com.watabou.gltextures.TextureCache.get(com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.MYRIAD_BLACK_SHADOW_OVERLAY)
                        &&overlay.width==16&&overlay.height==16&&overlay.camera()==im.camera(),
                        "actual native authored 16px overlay follows real sprite camera");
                check(near(overlay.x,im.x+(im.width-overlay.width)*im.scale.x*.5f)
                        &&near(overlay.y,im.y+(im.height-overlay.height)*im.scale.y),
                        "actual Myriad overlay center and floor anchor");
            }else if("TwistedMirror".equals(type)){
                check(near(im.am,.52f)&&near(im.rm,.20f),"actual native violet transparency");
            }else{
                check(near(im.am,1f)&&near(im.rm,.28f),"actual original guard tint/alpha");
            }
        }
        public static void main(String[] args)throws Exception{
            if("authority".equals(args[0])){
                int source=Integer.parseInt(args[2]);boolean black=Boolean.parseBoolean(args[3]);
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Paths.get(args[1]),"0.3.2fix1",1006);
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerPrismaticSourceSmoke.appearanceFixture(source,black,true);
                Class<?> ctorType=com.shatteredpixel.shatteredpixeldungeon.levels.Level.class;
                Constructor<CoopGeneratedRun> ctor=CoopGeneratedRun.class.getDeclaredConstructor(ctorType,
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.class);ctor.setAccessible(true);
                try(CoopGeneratedRun run=ctor.newInstance(com.shatteredpixel.shatteredpixeldungeon.Dungeon.level,
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.TowerPrismaticSourceSmoke.networkParty());
                    CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                    System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");
                    server.serve(run);
                }
                return;
            }
            int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]),source=Integer.parseInt(args[3]);
            boolean black=Boolean.parseBoolean(args[4]);Path root=Paths.get(args[2]);Path profile=root.resolve("profile-"+slot);
            java.nio.file.Files.createDirectories(profile);
            String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral fixture token");
            String base=profile.toAbsolutePath()+File.separator;
            Game.version="0.3.2fix1";Game.versionCode=1006;
            SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
            FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
            Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
            config.setTitle("Original Tower replica seat "+slot);
            config.setWindowedMode(slot==0?360:900,slot==0?720:600);
            config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
            Field pending=field("pending");
            new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
                final long deadline=System.nanoTime()+100_000_000_000L;
                int settled=0;boolean guardSeen=false,mirrorSeen=black,done=false;
                int startA=-1,startB=-1;
                @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
                @Override public void render(){
                    super.render();
                    try{
                        check(System.nanoTime()<deadline,"actual graphical replica timeout guard="+guardSeen+" mirror="+mirrorSeen);
                        if(done){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                        if(!(Game.scene() instanceof CoopNativeScene))return;
                        CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                        if(f==null||f.getBoolean("paused"))return;
                        if(startA<0){startA=hero(f,0).getInt("cell");startB=hero(f,1).getInt("cell");}
                        check(startA==hero(f,0).getInt("cell")&&startB==hero(f,1).getInt("cell"),"actual original wait never moves two heroes");
                        CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                        boolean ready=f.getInt("dueSlot")==slot&&pending.getLong(scene)<0&&client.ready()
                                &&client.latest().getLong("revision")==f.getLong("revision");
                        java.util.Map<?,?> drawn=(java.util.Map<?,?>)field("drawn").get(scene);
                        for(JsonValue e:f.get("entities")){
                            String type=e.getString("type");
                            if(e.get("replicaAppearanceClass").isNull()||!drawn.containsKey(e.getInt("id")))continue;
                            if((black?"MyriadBlackShadow":"AlienatedPrismaticGuard").equals(type)
                                    &&e.getString("replicaAppearanceClass").equals(source==0?"WARRIOR":"MAGE")){
                                check(e.getInt("replicaAppearanceTier")==hero(f,source).getInt("armorTier"),
                                        "actual original observed visible class and tier");
                                checkDrawn(scene,e);guardSeen=true;
                            }
                            if(!black&&"TwistedMirror".equals(type)){
                                checkDrawn(scene,e);mirrorSeen=true;
                            }
                        }
                        if(guardSeen&&mirrorSeen&&!java.nio.file.Files.exists(root.resolve("replica-complete-"+slot))){
                            if(++settled<4)return;
                            capture(root,"game-Tower-replica-"+(black?"myriad":"guard-mirror")+"-source-"+source+"-seat-"+slot);
                            marker(root,"replica-complete-"+slot,"ok");
                        }
                        if(both(root,"replica-complete")&&client.rttMillis()>=0){
                            marker(root,"seat-"+slot+".done",f.getString("stream")+" "+startA+" "+startB+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis());
                            done=true;System.out.println("PASS actual GL replica native observed hero atlas/tint and Myriad overlay or Twisted Mirror seat="+slot+" source="+source);return;
                        }
                        if(ready&&!both(root,"replica-complete"))check(scene.send(Kind.WAIT,-1,0),"actual original native wait for observation");
                    }catch(Throwable e){e.printStackTrace();System.exit(2);}
                }
            },config);
        }
    }


    /** Both genuine GL clients render the result of an original physical
     * pressure trap, never a synthetic item frame. The owner alone gets the
     * generic native weapon icon on the same dark tile after a fresh restore. */
    public static final class DisarmClueGraphicalSmoke {
        public static void main(String[] args)throws Exception{
            if("authority".equals(args[0])){
                int owner=Integer.parseInt(args[2]);Path room=Paths.get(args[1]);Path checkpoint=room.resolve("disarm-restore");
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),room,"0.3.2fix1",1006);
                int cell;
                try(CoopGeneratedRun original=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                    cell=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.NaturalDisarmLandingSmoke.graphicalFixture(original,owner);
                    try(CoopRoomStore state=new CoopRoomStore(checkpoint)){state.write(original.checkpoint());}
                }
                try(CoopRoomStore state=new CoopRoomStore(checkpoint);CoopGeneratedRun run=CoopGeneratedRun.restore(state.read());
                    CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                    // Fixture-only narrow camera view after restore; the known
                    // terrain and clue must come from the physical persisted item.
                    for(Hero h:run.party.heroes())h.viewDistance=1;run.party.refreshVision();
                    check(java.util.Arrays.binarySearch(run.driver.journal().snapshot(owner).disarmClues(),cell)>=0&&run.driver.journal().snapshot(1-owner).disarmClues().length==0,"actual restored physical owner-only map clue");
                    marker(room,"disarm-cell",String.valueOf(cell));
                    System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");server.serve(run);
                }
                return;
            }
            int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]),owner=Integer.parseInt(args[3]);Path root=Paths.get(args[2]);
            Path profile=root.resolve("profile-"+slot);java.nio.file.Files.createDirectories(profile);
            String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral fixture token");
            String base=profile.toAbsolutePath()+File.separator;
            Game.version="0.3.2fix1";Game.versionCode=1006;
            SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
            FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
            Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
            config.setTitle("Native disarm clue seat "+slot);config.setWindowedMode(900,600);config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
            new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
                final long deadline=System.nanoTime()+90_000_000_000L;int settled=0;boolean done=false;
                @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
                @Override public void render(){
                    super.render();
                    try{
                        check(System.nanoTime()<deadline,"actual graphical native disarm timeout");
                        if(done){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                        if(!(Game.scene() instanceof CoopNativeScene)||!java.nio.file.Files.exists(root.resolve("room").resolve("disarm-cell")))return;
                        CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();if(f==null||f.getBoolean("paused"))return;
                        int cell=Integer.parseInt(new String(java.nio.file.Files.readAllBytes(root.resolve("room").resolve("disarm-cell")),java.nio.charset.StandardCharsets.UTF_8).trim()),w=f.getInt("width");
                        check(CoopNativeScene.disarmClueVisible(cell,w,f.get("terrain").asIntArray(),f.getString("renderFov"),field("left").getInt(scene),field("top").getInt(scene),field("cols").getInt(scene),field("rows").getInt(scene)),"actual dark mapped tile within each GL viewport");
                        java.util.Map<?,?> icons=(java.util.Map<?,?>)field("disarmDrawn").get(scene);
                        check(icons.containsKey(cell)==(slot==owner)&&icons.size()==(slot==owner?1:0),"actual GL map owner only generic weapon icon");
                        check(f.get("disarmClues").size==(slot==owner?1:0),"actual wire owner-only clue");
                        for(JsonValue heap:f.get("heaps"))check(heap.getInt("cell")!=cell,"actual GL frames do not expose hidden weapon handle");
                        if(slot==owner){
                            com.watabou.noosa.Image icon=(com.watabou.noosa.Image)icons.get(cell);
                            check(icon instanceof com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite&&icon.parent==field("map").get(scene)&&icon.visible,"actual generic native sprite is attached to drawn GL map");
                        }
                        if(++settled<5)return;CoopNativeClient client=(CoopNativeClient)field("client").get(scene);if(client.rttMillis()<0)return;
                        capture(root,"game-native-disarm-owner-"+owner+"-seat-"+slot);
                        int startA=hero(f,0).getInt("cell"),startB=hero(f,1).getInt("cell");
                        marker(root,"seat-"+slot+".done",f.getString("stream")+" "+startA+" "+startB+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis());
                        done=true;System.out.println("PASS actual GL restored disarm clue owner="+owner+" seat="+slot);
                    }catch(Throwable error){error.printStackTrace();System.exit(2);}
                }
            },config);
        }
    }

    /** Independent actual GL viewers on precisely the same native TCP fixture.
     * The proof file is generated test-process truth, never production wire data. */
    public static final class PrivateKnowledgeGraphicalSmoke {
        static final String PROOF="private-vision-proof";
        static void authority(Path path,int learner,boolean hard)throws Exception{
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),path,"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopTalismanNetworkSmoke.PrivateKnowledgeGraphicalFixture.start(hard);
                CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                int[] proof=CoopTalismanNetworkSmoke.PrivateKnowledgeGraphicalFixture.prepare(r,learner);
                StringBuilder words=new StringBuilder();for(int n:proof){if(words.length()>0)words.append(' ');words.append(n);}
                marker(path.getParent(),PROOF,words.toString());
                System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");
                server.serve(r);
            }
        }
        static boolean menuTitle(WndOptions menu,String title){
            for(com.watabou.noosa.Gizmo g:menu.members)
                if(g instanceof com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock
                        &&title.equals(((com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock)g).text()))return true;
            return false;
        }
        static void map(CoopNativeScene scene,JsonValue f,int cell,int actor,boolean visible)throws Exception{
            int left=field("left").getInt(scene),top=field("top").getInt(scene),
                    cols=field("cols").getInt(scene),rows=field("rows").getInt(scene),w=f.getInt("width");
            int x=cell%w-left,y=cell/w-top;
            check(x>=0&&x<cols&&y>=0&&y<rows,"actual private comparison target within both GL viewports");
            java.util.Map<?,?> drawn=(java.util.Map<?,?>)field("drawn").get(scene);
            check(drawn.containsKey(actor)==visible,"actual rendered original Rat sprite filtered by recipient sight");
            float sx=field("originX").getInt(scene)+x*16,sy=field("originY").getInt(scene)+y*16;
            boolean tile=false;
            com.watabou.noosa.Group map=(com.watabou.noosa.Group)field("map").get(scene);
            for(com.watabou.noosa.Gizmo g:map.members)if(g instanceof com.watabou.noosa.Image){
                com.watabou.noosa.Image im=(com.watabou.noosa.Image)g;
                if(Math.abs(im.x-sx)<.001f&&Math.abs(im.y-sy)<.001f)tile=true;
            }
            check(tile==visible,"actual mapped tile drawable present only in disclosed map");
        }
        public static void main(String[] args)throws Exception{
            if("authority".equals(args[0])){authority(Paths.get(args[1]),Integer.parseInt(args[2]),Boolean.parseBoolean(args[3]));return;}
            int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]),learner=Integer.parseInt(args[3]);
            boolean hard=Boolean.parseBoolean(args[4]),own=slot==learner;
            Path root=Paths.get(args[2]),profile=root.resolve("profile-"+slot);java.nio.file.Files.createDirectories(profile);
            String[] words=new String(java.nio.file.Files.readAllBytes(root.resolve(PROOF)),java.nio.charset.StandardCharsets.UTF_8).trim().split("\\s+");
            int[] proof=new int[words.length];for(int i=0;i<words.length;i++)proof[i]=Integer.parseInt(words[i]);
            check(proof.length==5,"exact native test fixture");
            String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral graphical token");
            String base=profile.toAbsolutePath()+File.separator;Game.version="0.3.2fix1";Game.versionCode=1006;
            SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
            SPDSettings.scale(2);
            FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
            Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();config.setTitle("Coop private diagnostics seat "+slot);
            config.setWindowedMode(1200,900);config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
            Field pending=field("pending");
            new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
                final long deadline=System.nanoTime()+120_000_000_000L;
                int phase=0,frames=0;String initialName;
                void next(int p){phase=p;frames=0;}
                @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
                @Override public void render(){
                    super.render();
                    try{
                        check(System.nanoTime()<deadline,"private GL timeout seat="+slot+" phase="+phase);
                        if(phase==99){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                        if(!(Game.scene() instanceof CoopNativeScene))return;
                        CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                        if(f==null||f.getBoolean("paused"))return;
                        CoopNativeClient client=(CoopNativeClient)field("client").get(scene);JsonValue latest=client.latest();
                        boolean synced=client.ready()&&latest!=null&&latest.getLong("revision")==f.getLong("revision")&&pending.getLong(scene)<0;
                        boolean ready=synced&&f.getInt("dueSlot")==slot;
                        String prefix="game-D1-private-"+learner+"-"+hard+"-";
                        if(phase==0&&synced){
                            if(++frames<5)return;
                            JsonValue vial=CoopTalismanNetworkSmoke.PrivateKnowledgeGraphicalFixture.verify(f,slot,learner,hard,proof);
                            check(vial.getInt("quickSlot")==2,"actual owner vial quickslot");
                            map(scene,f,proof[2],proof[3],own||!hard);
                            check(rendered(),"actual private/shared graphical framebuffer");capture(root,prefix+"map-seat-"+slot);
                            initialName=vial.getString("displayName");
                            gesture(button(scene,"背包"),"onClick");window(scene,WndCoopNativeItems.class).openHandle(vial.getInt("handle"));
                            next(1);return;
                        }
                        if(phase==1&&synced){
                            WndOptions menu=window(scene,WndOptions.class);
                            if(++frames<5)return;
                            check(menuTitle(menu,initialName),"native bag menu uses exactly recipient's identified or unknown name");
                            boolean drink=false;
                            for(com.shatteredpixel.shatteredpixeldungeon.ui.Button b:menu.agentMinCliOptionButtons()){
                                if("饮用".equals(b.agentMinControlText()))drink=true;
                                check(!b.agentMinControlText().contains("龙息"),"unknown/native vial menu has no unrelated type-specific option");
                            }
                            check(drink&&rendered(),"actual drink menu control and GL framebuffer");
                            capture(root,prefix+"menu-seat-"+slot);marker(root,"private-menu-"+slot,"ok");next(2);return;
                        }
                        if(phase==2&&both(root,"private-menu")&&synced){
                            if(own){window(scene,WndOptions.class).hide();window(scene,WndCoopNativeItems.class).hide();next(4);return;}
                            if(!ready)return;
                            choose(scene,"饮用");next(3);return;
                        }
                        if(phase==3&&ready){
                            WndOptions confirmation=window(scene,WndOptions.class);
                            check(menuTitle(confirmation,"饮用药水"),"actual native potion confirmation");
                            choose(scene,"饮用");next(4);return;
                        }
                        if(phase==4&&synced){
                            if(own){
                                if(!java.nio.file.Files.exists(root.resolve("private-action-"+(1-slot)))){
                                    if(ready)check(scene.send(Kind.WAIT,-1,0),"actual owner lets peer take native turn");
                                    return;
                                }
                            }else{
                                JsonValue pot=null;for(JsonValue i:f.get("inventory"))if(i.getInt("image")==proof[4])pot=i;
                                if(pot==null||pot.getInt("quantity")!=1||!"PotionOfHaste".equals(pot.getString("knownType","")))return;
                                check(!hard||!initialName.equals(pot.getString("displayName")),"actual private discovery changes learner label only after drinking");
                                check(hard||initialName.equals(pot.getString("displayName")),"normal preexisting shared discovery name unchanged");
                                marker(root,"private-action-"+slot,"ok");
                            }
                            check(hero(f,slot).getInt("cell")==proof[own?0:1]&&hero(f,1-slot).getInt("cell")==(!hard?proof[own?1:0]:-1),
                                    "actual native learning leaves personal fog/positions intact");
                            marker(root,"private-done-"+slot,"ok");next(5);return;
                        }
                        if(phase==5&&both(root,"private-done")&&client.rttMillis()>=0){
                            marker(root,"seat-"+slot+".done",f.getString("stream")+" "+hero(f,0).getInt("cell")+" "+
                                    hero(f,1).getInt("cell")+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis());
                            System.out.println("PASS actual GL private/shared view, private known/unknown native item menu and native peer drinking seat="+slot+" hard="+hard);
                            next(99);
                        }
                    }catch(Throwable e){e.printStackTrace();System.exit(2);}
                }
            },config);
        }
    }


    /** Two independent real native GL viewers of scoped mine NPC and terrain diagnostics. */
    public static final class MiningGraphicalSmoke {
        static boolean owns(JsonValue frame,String type,int quantity){
            int count=0;
            for(JsonValue item:frame.get("inventory"))if(type.equals(item.getString("knownType","")))count+=item.getInt("quantity");
            return count==quantity;
        }
        static com.shatteredpixel.shatteredpixeldungeon.ui.Button control(CoopNativeScene scene,String id){
            for(com.watabou.noosa.Gizmo g:scene.members)if(g instanceof WndOptions){
                WndOptions w=(WndOptions)g;
                for(com.shatteredpixel.shatteredpixeldungeon.ui.Button b:w.agentMinCliOptionButtons())
                    if(id.equals(b.agentMinControlId())&&b.isVisible()&&b.isActive()&&w.agentMinCliOptionCurrent(b))return b;
            }
            return null;
        }
        static void click(com.shatteredpixel.shatteredpixeldungeon.ui.Button b){
            com.watabou.utils.Point pt=b.camera().cameraToScreen(b.left()+b.width()/2f,b.top()+b.height()/2f);
            check(pt.x>=0&&pt.x<Game.width&&pt.y>=0&&pt.y<Game.height,"original native mining menu button is inside real framebuffer");
            com.watabou.input.PointerEvent.addPointerEvent(new com.watabou.input.PointerEvent(pt.x,pt.y,71,
                    com.watabou.input.PointerEvent.Type.DOWN,com.watabou.input.PointerEvent.LEFT));
            com.watabou.input.PointerEvent.addPointerEvent(new com.watabou.input.PointerEvent(pt.x,pt.y,71,
                    com.watabou.input.PointerEvent.Type.UP,com.watabou.input.PointerEvent.LEFT));
        }
        static void authority(Path room,int owner,String mode)throws Exception{
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),room,"0.3.2fix1",1006);
            com.shatteredpixel.shatteredpixeldungeon.actors.CoopTransitionSmoke.MiningUiSmoke.Fixture f=
                    "spire".equals(mode)?com.shatteredpixel.shatteredpixeldungeon.actors.CoopTransitionSmoke.MiningCrystalSmoke.graphicalFixture(owner):
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopTransitionSmoke.MiningUiSmoke.fixture(owner,owner==0?1:2,"terrain".equals(mode));
            try(CoopGeneratedRun r=f.run;
                CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                marker(room,"mine-target",String.valueOf(f.target));
                System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");
                server.serve(r);
            }
        }
        public static void main(String[] args)throws Exception{
            if("authority".equals(args[0])){authority(Paths.get(args[1]),Integer.parseInt(args[2]),args[3]);return;}
            int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]),owner=Integer.parseInt(args[3]);
            boolean terrain="terrain".equals(args[4]),spire="spire".equals(args[4]),pointerCase=terrain||spire;
            Path root=Paths.get(args[2]),profile=root.resolve("profile-"+slot);java.nio.file.Files.createDirectories(profile);
            String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral native graphical token");
            String base=profile.toAbsolutePath()+File.separator;Game.version="0.3.2fix1";Game.versionCode=1006;
            SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
            FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
            Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();config.setTitle("Native mine diagnostic seat "+slot);
            if("1".equals(System.getenv("TPD_GRAPHICAL_PORTRAIT")))config.setWindowedMode(360,720);else config.setWindowedMode(900,600);
            config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
            Field pending=field("pending");
            new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
                final long deadline=System.nanoTime()+100_000_000_000L;
                final String name="game-mine-"+args[4]+"-owner-"+owner;
                int phase=0,settled=0,target=-1,a=-1,b=-1,spireId=-1,initialHP=-1;long revision,sequence;float decision;
                @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
                void next(int p){phase=p;settled=0;}
                boolean waitFrames(){return ++settled>=5;}
                @Override public void render(){
                    super.render();
                    try{
                        check(System.nanoTime()<deadline,"actual native mining GL timeout seat="+slot+" phase="+phase);
                        if(phase==99){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                        if(!(Game.scene() instanceof CoopNativeScene)||!java.nio.file.Files.exists(root.resolve("room").resolve("mine-target")))return;
                        CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                        if(f==null||f.getBoolean("paused"))return;
                        if(target<0)target=Integer.parseInt(new String(java.nio.file.Files.readAllBytes(root.resolve("room").resolve("mine-target")),java.nio.charset.StandardCharsets.UTF_8).trim());
                        CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                        JsonValue latest=client.latest();
                        boolean current=client.ready()&&pending.getLong(scene)<0&&latest!=null&&latest.getLong("revision")==f.getLong("revision")
                                &&latest.getLong("inputEpoch")==f.getLong("inputEpoch");
                        int pa=hero(f,0).getInt("cell"),pb=hero(f,1).getInt("cell");
                        JsonValue spireEntity=null;
                        if(spire)for(JsonValue e:f.get("entities"))if("CrystalSpire".equals(e.getString("type"))&&e.getInt("cell")==target)spireEntity=e;
                        if(phase==0&&current){
                            a=pa;b=pb;revision=f.getLong("revision");sequence=f.getLong("lastSequence");decision=f.getFloat("decisionTime");
                            if(spire){
                                check(spireEntity!=null&&f.getInt("branch")==1&&owns(f,"Pickaxe",slot==owner?1:0)
                                        &&f.getString("personalFov").charAt(target)=='1',"actual visible native spire with unique physical pick");
                                spireId=spireEntity.getInt("id");initialHP=spireEntity.getInt("hp");
                                check(initialHP==300&&f.getInt("miningSpireId")== (slot==owner?spireId:-1),"private native spire capability");
                                if(!waitFrames())return;capture(root,name+"-before-seat-"+slot);
                                if(slot!=owner){ShadowCloneCommandGraphicalSmoke.pointer(scene,target,f);next(1);return;}
                                marker(root,"mine-owner-ready","ok");next(2);return;
                            }
                            if(terrain){
                                check(f.getInt("branch")==1&&f.getInt("miningTeamOre")==0&&owns(f,"Pickaxe",slot==owner?1:0)
                                        &&owns(f,"DarkGold",0)&&f.getString("personalFov").charAt(target)=='1'
                                        &&CoopNativeScene.miningTarget(f,target,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WALL_DECO)==(slot==owner),
                                        "actual ore tile visible to both, only physical pick owner can mine");
                                if(!waitFrames())return;
                                capture(root,name+"-before-seat-"+slot);
                                if(slot!=owner){
                                    ShadowCloneCommandGraphicalSmoke.pointer(scene,target,f);next(1);return;
                                }
                                marker(root,"mine-owner-ready","ok");next(2);return;
                            }
                            check(f.getInt("branch")==0&&owns(f,"Pickaxe",0),"native unaccepted quest initial state");
                            JsonValue smith=null;
                            for(JsonValue e:f.get("entities"))if("Blacksmith".equals(e.getString("type")))smith=e;
                            check(smith!=null&&smith.getInt("cell")==target,"actual native Blacksmith sprite");
                            if(!waitFrames())return;
                            if(slot==owner){
                                check(f.getInt("miningNpcId")==smith.getInt("id"),"native NPC capability");
                                ShadowCloneCommandGraphicalSmoke.pointer(scene,target,f);next(3);
                            }else {marker(root,"mine-peer-ready","ok");next(6);}
                            return;
                        }
                        if(pointerCase&&phase==1&&current&&waitFrames()){
                            check(f.getLong("revision")==revision&&f.getLong("lastSequence")==sequence
                                    &&Math.abs(f.getFloat("decisionTime")-decision)<.001f
                                    &&pending.getLong(scene)<0&&owns(f,"DarkGold",0)
                                    &&f.getInt("miningTeamOre")==0&&(!spire||spireEntity!=null&&spireEntity.getInt("hp")==initialHP&&f.getInt("miningSpireId")==-1),"peer's real pointer tap sends no unauthorized input and no time");
                            marker(root,"mine-peer-denied","ok");next(6);return;
                        }
                        if(pointerCase&&phase==2&&current&&java.nio.file.Files.exists(root.resolve("mine-peer-denied"))){
                            check(f.getInt("dueSlot")==owner&&f.getLong("revision")==revision&&f.getFloat("decisionTime")==decision,
                                    "owner's genuine native decision remains");
                            ShadowCloneCommandGraphicalSmoke.pointer(scene,target,f);next(6);return;
                        }
                        if(!pointerCase&&phase==3){
                            com.shatteredpixel.shatteredpixeldungeon.ui.Button btn=control(scene,"coop.mine.quest.intro");if(btn==null||!java.nio.file.Files.exists(root.resolve("mine-peer-ready"))||!waitFrames())return;
                            check(rendered(),"actual original quest intro framebuffer");capture(root,name+"-intro-seat-"+slot);
                            click(btn);next(4);return;
                        }
                        if(!pointerCase&&phase==4){
                            com.shatteredpixel.shatteredpixeldungeon.ui.Button btn=control(scene,"coop.mine.quest.accept");if(btn==null||!waitFrames())return;
                            check(owns(f,"Pickaxe",0)&&f.getLong("revision")==revision,"native second-page consent has no early grant");
                            capture(root,name+"-offer-seat-"+slot);click(btn);next(6);return;
                        }
                        if(phase==6&&current){
                            boolean completed=spire?spireEntity!=null&&spireEntity.getInt("hp")<initialHP:terrain?f.getInt("miningTeamOre")==1:f.getInt("miningNpcId")==-1;
                            if(!completed||f.getLong("revision")<=revision||!waitFrames())return;
                            if(spire)check(owns(f,"Pickaxe",slot==owner?1:0)&&spireEntity.getInt("id")==spireId
                                    &&spireEntity.getInt("hp")<300&&f.getInt("branch")==1,"actual original sprite damage and unchanged physical Pickaxe");
                            else if(terrain)check(f.get("terrain").getInt(target)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY_DECO
                                    &&owns(f,"DarkGold",slot==owner?1:0)
                                    &&!CoopNativeScene.miningTarget(f,target,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WALL_DECO),
                                    "actual native mined wall/physical ore/invalidated target received by each real GL client");
                            else check(owns(f,"Pickaxe",slot==owner?1:0),"actual exact native owner grant and no peer duplication");
                            check(pa==a&&pb==b&&rendered(),"actual owner action leaves both physical positions; real framebuffer");
                            if(client.rttMillis()<0)return;
                            capture(root,name+"-after-seat-"+slot);
                            marker(root,"seat-"+slot+".done",f.getString("stream")+" "+pa+" "+pb+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis());
                            next(99);
                            System.out.println("PASS actual native GL mining "+args[4]+" owner="+owner+" viewer="+slot);
                        }
                    }catch(Throwable error){error.printStackTrace();System.exit(2);}
                }
            },config);
        }
    }
    /** Real native map-pointer tests for dormant armor, delayed warning and
     * original branch stair consent/withdraw. No direct client submit calls. */
    public static final class MiningBranchGraphicalSmoke {
        static void authority(Path room,int owner,String mode)throws Exception{
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),room,"0.3.2fix1",1006);
            com.shatteredpixel.shatteredpixeldungeon.actors.CoopTransitionSmoke.MiningUiSmoke.Fixture f=
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopTransitionSmoke.MiningBossUiSmoke.fixture(owner,mode);
            try(CoopGeneratedRun r=f.run;
                CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                marker(room,"mine-target",String.valueOf(f.target));
                System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");
                server.serve(r);
            }
        }
        static boolean exists(Path root,String name){return java.nio.file.Files.exists(root.resolve(name));}
        static int vote(JsonValue f,int slot){return f.getInt(slot==0?"firstTransitionVote":"secondTransitionVote");}
        static JsonValue boss(JsonValue frame,int cell){
            for(JsonValue e:frame.get("entities"))if(e.getInt("cell")==cell&&"GnollGeomancer".equals(e.getString("type")))return e;
            return null;
        }
        static void actualWarning(CoopNativeScene scene,JsonValue f,int slot)throws Exception{
            int cell=hero(f,slot).getInt("cell"),w=f.getInt("width");
            JsonValue hazards=f.get("hazards");int mask=0;
            for(int i=0;i<hazards.size;i+=2)if(hazards.getInt(i)==cell)mask=hazards.getInt(i+1);
            check((mask&CoopNativeProtocol.TERRAIN_COLLAPSE_WARNING)!=0,"actual scheduled red native warning at self cell");
            int x=field("originX").getInt(scene)+(cell%w-field("left").getInt(scene))*16,
                    y=field("originY").getInt(scene)+(cell/w-field("top").getInt(scene))*16;
            com.watabou.noosa.Group map=(com.watabou.noosa.Group)field("map").get(scene);
            boolean drew=false;
            for(com.watabou.noosa.Gizmo g:map.members)if(g instanceof com.watabou.noosa.ColorBlock){
                com.watabou.noosa.ColorBlock b=(com.watabou.noosa.ColorBlock)g;
                if(b.visible&&Math.abs(b.y-y-2)<.01f&&b.x>=x+2&&b.x<x+14
                        &&Math.abs(b.height()-12f)<.01f&&b.width()>0&&Math.abs(b.alpha()-.40f)<.01f)drew=true;
            }
            check(drew,"actual native on-screen hazard stripe for disclosed pending warning");
        }
        public static void main(String[] args)throws Exception{
            if("authority".equals(args[0])){authority(Paths.get(args[1]),Integer.parseInt(args[2]),args[3]);return;}
            int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]),owner=Integer.parseInt(args[3]);
            String mode=args[4];boolean geomancer=mode.equals("geomancer"),warning=mode.equals("warning"),enter=mode.equals("enter");
            Path root=Paths.get(args[2]),profile=root.resolve("profile-"+slot);java.nio.file.Files.createDirectories(profile);
            String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral native graphical token");
            String base=profile.toAbsolutePath()+File.separator;Game.version="0.3.2fix1";Game.versionCode=1006;
            SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
            FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
            Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();config.setTitle("Native branch diagnostic seat "+slot);
            if("1".equals(System.getenv("TPD_GRAPHICAL_PORTRAIT")))config.setWindowedMode(360,720);else config.setWindowedMode(900,600);
            config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
            Field pending=field("pending");
            new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
                final long deadline=System.nanoTime()+110_000_000_000L;
                final String name="game-mine-"+mode+"-owner-"+owner;
                int phase=0,settled=0,target=-1,a=-1,b=-1,depth=-1,id0,id1,shield;
                long revision,sequence,generation;float decision;
                @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
                void next(int p){phase=p;settled=0;}
                boolean waitFrames(){return ++settled>=5;}
                void picture(String step)throws Exception{check(rendered(),"actual rendered native framebuffer");capture(root,name+"-"+step+"-seat-"+slot);}
                void done(CoopNativeClient client,JsonValue f)throws Exception{
                    if(client.rttMillis()<0)return;
                    picture("after");
                    marker(root,"seat-"+slot+".done",f.getString("stream")+" "+hero(f,0).getInt("cell")+" "+hero(f,1).getInt("cell")+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis());
                    next(99);System.out.println("PASS real dual GL mining "+mode+" owner="+owner+" viewer="+slot);
                }
                @Override public void render(){
                    super.render();
                    try{
                        check(System.nanoTime()<deadline,"actual native branch GL timeout "+mode+" seat="+slot+" phase="+phase);
                        if(phase==99){if(exists(root,"stop"))com.badlogic.gdx.Gdx.app.exit();return;}
                        if(!(Game.scene() instanceof CoopNativeScene)||!exists(root.resolve("room"),"mine-target"))return;
                        CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                        if(f==null||f.getBoolean("paused"))return;
                        if(target<0)target=Integer.parseInt(new String(java.nio.file.Files.readAllBytes(root.resolve("room").resolve("mine-target")),java.nio.charset.StandardCharsets.UTF_8).trim());
                        CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                        JsonValue latest=client.latest();
                        boolean current=client.ready()&&pending.getLong(scene)<0&&latest!=null&&latest.getLong("revision")==f.getLong("revision")
                                &&latest.getLong("inputEpoch")==f.getLong("inputEpoch");
                        JsonValue p0=hero(f,0),p1=hero(f,1);
                        if(phase==0&&current&&waitFrames()){
                            a=p0.getInt("cell");b=p1.getInt("cell");id0=p0.getInt("id");id1=p1.getInt("id");depth=f.getInt("depth");
                            revision=f.getLong("revision");sequence=f.getLong("lastSequence");generation=f.getLong("floorGeneration");decision=f.getFloat("decisionTime");
                            check(f.getInt("branch")==((enter)?0:1)&&MiningGraphicalSmoke.owns(f,"Pickaxe",slot==owner?1:0),"actual physical mine owner and floor");
                            if(warning){
                                actualWarning(scene,f,slot);picture("native-warning");
                                check(f.getLong("revision")==revision,"no fabricated warning render input");
                                done(client,f);return;
                            }
                            if(geomancer){
                                JsonValue m=boss(f,target);check(m!=null&&m.getInt("shield")>0&&m.getInt("hp")==150
                                        &&"GnollGeomancerSprite".equals(m.getString("spriteType"))
                                        &&f.getInt("miningGeomancerId")== (slot==owner?m.getInt("id"):-1),
                                        "actual original native armored boss sprite/private physical capability");
                                java.util.Map<?,?> drawn=(java.util.Map<?,?>)field("drawn").get(scene);
                                Object live=drawn.get(m.getInt("id"));
                                check(live instanceof com.watabou.noosa.Image,"actual drawn original boss, not fallback square");
                                com.watabou.noosa.Image sprite=(com.watabou.noosa.Image)live;
                                check(sprite.visible&&sprite.width==12f&&sprite.height==16f&&sprite.scale.x==1.25f
                                        &&sprite.texture==com.watabou.gltextures.TextureCache.get(com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.GNOLL_GEOMANCER)
                                        &&Math.abs(sprite.frame().top-.5f)<.001f,
                                        "original native armored statue 21st atlas frame and original 1.25 scale");
                                shield=m.getInt("shield");picture("armor-before");
                                if(slot!=owner){ShadowCloneCommandGraphicalSmoke.pointer(scene,target,f);next(1);}
                                else {marker(root,"mine-owner-ready","ok");next(2);}
                                return;
                            }
                            check(f.getInt("miningTransitionCell")==target&&f.getInt("miningStairCell")==target
                                    &&f.getInt("miningStairGraphic")>0&&vote(f,0)==-1&&vote(f,1)==-1,
                                    "actual original native ladder graphic and consent, no vote");
                            if(!enter)check(f.getInt("miningTeamOre")==1&&!f.getBoolean("miningBossBeaten"),"native early exit actual ore and incomplete boss warning");
                            picture("stair-before");
                            marker(root,slot==owner?"mine-owner-ready":"mine-peer-ready","ok");next(slot==owner?10:20);return;
                        }
                        if(geomancer&&phase==1&&current&&waitFrames()){
                            check(f.getLong("revision")==revision&&f.getLong("lastSequence")==sequence&&Math.abs(f.getFloat("decisionTime")-decision)<.001f
                                    &&boss(f,target)!=null&&boss(f,target).getInt("shield")==shield,"real peer tap cannot consume original pick/turn");
                            marker(root,"mine-peer-denied","ok");next(6);return;
                        }
                        if(geomancer&&phase==2&&current&&exists(root,"mine-peer-denied")){
                            check(f.getInt("dueSlot")==owner&&f.getLong("revision")==revision&&f.getFloat("decisionTime")==decision,"actual owner decision remains");
                            ShadowCloneCommandGraphicalSmoke.pointer(scene,target,f);next(6);return;
                        }
                        if(geomancer&&phase==6&&current){
                            JsonValue m=boss(f,target);if(m==null||m.getInt("shield")>=shield||f.getLong("revision")<=revision||!waitFrames())return;
                            check(m.getInt("hp")==150&&p0.getInt("cell")==a&&p1.getInt("cell")==b,"actual native armor only, same hero positions");
                            JsonValue h=hero(f,owner);
                            check("INTERACT_BOSS".equals(h.getString("recoveryKind",""))
                                    &&Math.abs(h.getFloat("recoveryEnd")-h.getFloat("recoveryStarted")-1f)<.001f,
                                    "actual original owner one-turn recovery");
                            done(client,f);return;
                        }
                        if(warning||geomancer)return;
                        if(phase==10&&current&&exists(root,"mine-peer-ready")){
                            ShadowCloneCommandGraphicalSmoke.pointer(scene,target,f);next(11);return;
                        }
                        if(phase==11){
                            com.shatteredpixel.shatteredpixeldungeon.ui.Button btn=MiningGraphicalSmoke.control(scene,"coop.mine.transition.confirm");
                            if(btn==null||!waitFrames())return;
                            picture("native-consent");MiningGraphicalSmoke.click(btn);next(12);return;
                        }
                        if(phase==12&&current&&vote(f,owner)==target&&exists(root,"mine-peer-first-vote")){
                            check(vote(f,1-owner)==-1&&f.getLong("floorGeneration")==generation&&f.getInt("branch")== (enter?0:1),"one real vote never transitions");
                            ShadowCloneCommandGraphicalSmoke.pointer(scene,target,f);next(13);return;
                        }
                        if(phase==13){
                            com.shatteredpixel.shatteredpixeldungeon.ui.Button btn=MiningGraphicalSmoke.control(scene,"coop.mine.transition.cancel");
                            if(btn==null||!waitFrames())return;
                            picture("native-withdraw");MiningGraphicalSmoke.click(btn);next(14);return;
                        }
                        if(phase==14&&current&&vote(f,owner)==-1&&exists(root,"mine-peer-withdrawn")){
                            check(vote(f,1-owner)==-1&&f.getLong("floorGeneration")==generation,"actual vote withdrawn on both clients without crossing");
                            ShadowCloneCommandGraphicalSmoke.pointer(scene,target,f);next(15);return;
                        }
                        if(phase==15){
                            com.shatteredpixel.shatteredpixeldungeon.ui.Button btn=MiningGraphicalSmoke.control(scene,"coop.mine.transition.confirm");
                            if(btn==null||!waitFrames())return;
                            MiningGraphicalSmoke.click(btn);next(16);return;
                        }
                        if(phase==16&&current&&vote(f,owner)==target){
                            check(vote(f,1-owner)==-1&&f.getLong("floorGeneration")==generation,"actual renewed first vote waits for peer");
                            marker(root,"mine-owner-renewed","ok");next(30);return;
                        }
                        if(phase==20&&current&&vote(f,owner)==target){
                            check(vote(f,slot)==-1&&f.getLong("floorGeneration")==generation,"observed actual first vote only");
                            marker(root,"mine-peer-first-vote","ok");next(21);return;
                        }
                        if(phase==21&&current&&vote(f,owner)==-1){
                            check(vote(f,slot)==-1&&f.getLong("floorGeneration")==generation,"real peer observed withdrawal");
                            marker(root,"mine-peer-withdrawn","ok");next(22);return;
                        }
                        if(phase==22&&current&&exists(root,"mine-owner-renewed")&&vote(f,owner)==target){
                            ShadowCloneCommandGraphicalSmoke.pointer(scene,target,f);next(23);return;
                        }
                        if(phase==23){
                            com.shatteredpixel.shatteredpixeldungeon.ui.Button btn=MiningGraphicalSmoke.control(scene,"coop.mine.transition.confirm");
                            if(btn==null||!waitFrames())return;
                            picture("native-peer-consent");MiningGraphicalSmoke.click(btn);next(30);return;
                        }
                        if(phase==30&&current&&f.getLong("floorGeneration")>generation&&waitFrames()){
                            check(f.getInt("depth")==depth&&f.getInt("branch")== (enter?1:0)&&p0.getInt("id")==id0&&p1.getInt("id")==id1
                                    &&p0.getInt("cell")!=p1.getInt("cell")&&vote(f,0)==-1&&vote(f,1)==-1,
                                    "both real GL votes migrate same heroes same depth distinct cells");
                            check(MiningGraphicalSmoke.owns(f,"Pickaxe",enter&&slot==owner?1:0)
                                    &&f.getInt("miningTeamOre")== (enter?0:-1)&&MiningGraphicalSmoke.owns(f,"DarkGold",0),
                                    "actual physical pick/ore retained at entry or settled on exit");
                            done(client,f);
                        }
                    }catch(Throwable error){error.printStackTrace();System.exit(2);}
                }
            },config);
        }
    }
}
