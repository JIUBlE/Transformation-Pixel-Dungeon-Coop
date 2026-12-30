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
}
