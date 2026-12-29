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

    /**
     * Actual mixed generated-floor clients exercise owner-only Reason HUD,
     * physical potion selector, quickslot aim, and synchronized native ally heal.
     * Only placement/health are controlled; no test API on the authority.
     */
    public static final class FriarGraphicalSmoke {
        static JsonValue item(JsonValue frame,String type){
            for(JsonValue row:frame.get("inventory"))if(type.equals(row.getString("knownType","")))return row;
            return null;
        }
        static void authority(Path room,int friarSeat)throws Exception{
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),room,"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,
                    friarSeat==0?HeroClass.FRIAR:HeroClass.WARRIOR,friarSeat==1?HeroClass.FRIAR:HeroClass.WARRIOR);
                CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.FriarEnvironment.fixture(r,friarSeat,true);
                Hero h=r.party.heroes()[friarSeat],peer=r.party.heroes()[1-friarSeat];
                peer.HP=40;
                com.shatteredpixel.shatteredpixeldungeon.actors.CoopClericSmoke.FriarSpray.potion(h,
                        new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing());
                r.party.refreshVision();
                System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");
                server.serve(r);
            }
        }
        public static void main(String[] args)throws Exception{
            if("authority".equals(args[0])){authority(Paths.get(args[1]),Integer.parseInt(args[2]));return;}
            int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]),friarSeat=Integer.parseInt(args[3]);
            Path root=Paths.get(args[2]),profile=root.resolve("profile-"+slot);
            java.nio.file.Files.createDirectories(profile);
            boolean owner=slot==friarSeat;
            String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral test token");
            String base=profile.toAbsolutePath()+File.separator;
            Game.version="0.3.2fix1";Game.versionCode=1006;
            SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
            FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
            Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
            config.setTitle("Native Friar seat "+slot);
            if("1".equals(System.getenv("TPD_GRAPHICAL_PORTRAIT")))config.setWindowedMode(360,720);else config.setWindowedMode(900,600);
            config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
            Method status=CoopNativeScene.class.getDeclaredMethod("statusTap",float.class,float.class);status.setAccessible(true);
            Method tap=CoopNativeScene.class.getDeclaredMethod("tap",int.class);tap.setAccessible(true);
            Method quick=CoopNativeScene.class.getDeclaredMethod("useQuickSlot",int.class);quick.setAccessible(true);
            java.lang.reflect.Field pending=field("pending");
            new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
                final long deadline=System.nanoTime()+65_000_000_000L;
                int phase=0,frames=0,tracePhase=-1;String potionLabel;int hpBefore=40;
                @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
                void finish(JsonValue f,CoopNativeClient client)throws Exception{
                    check(client.rttMillis()>=0,"live authority latency receipt");
                    marker(root,"seat-"+slot+".done",f.getString("stream")+" "+hero(f,0).getInt("cell")+" "
                            +hero(f,1).getInt("cell")+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis());
                    phase=6;
                }
                @Override public void render(){
                    super.render();
                    try{
                        check(System.nanoTime()<deadline,"Friar UI timeout phase="+phase);
                        if(phase==6){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                        if(!(Game.scene() instanceof CoopNativeScene))return;
                        CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                        if(f==null||f.getBoolean("paused"))return;
                        CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                        boolean ready=client.ready()&&pending.getLong(scene)<0&&client.latest().getLong("revision")==f.getLong("revision")
                                &&client.latest().getLong("inputEpoch")==f.getLong("inputEpoch");
                        int idx=-1,n=0,own=0;
                        for(JsonValue row:f.get("selfBuffDetails"))if(row.getInt("icon")==BuffIndicator.REASON){own++;check(row.getString("metric").endsWith("/100"),"native personal Reason metric");}
                        for(JsonValue i:f.get("selfBuffIcons")){if(i.asInt()==BuffIndicator.REASON)idx=n;n++;}
                        JsonValue gun=item(f,"SprayGun");
                        check(own==(owner?1:0)&&(gun!=null)==owner,"no teammate's sanity or spray device in private projection");
                        if(tracePhase!=phase){tracePhase=phase;System.out.println("Friar graphical phase="+phase+" due="+f.getInt("dueSlot")
                                +" ready="+ready+" loaded="+(gun==null?"-":gun.getString("sprayLoaded"))+" hp="+hero(f,1-friarSeat).getInt("hp"));}
                        if(phase==0){
                            if(owner){check(idx>=0&&idx<12,"Reason HUD visible");status.invoke(scene,32f+8*(idx%6),16f+8*(idx/6));}
                            else scene.showBuffDetails(-1);
                            phase=1;frames=0;return;
                        }
                        if(phase==1){
                            CoopNativeScene.BuffDetailsWindow w=window(scene,CoopNativeScene.BuffDetailsWindow.class);
                            check(w.displayedRows()==(owner?1:f.get("selfBuffDetails").size),"private native status popup rows");
                            if(++frames<3)return;
                            check(rendered(),"status popup actual GL render");capture(root,"game-D1-friar-status-seat-"+slot);
                            gesture(button(w,"关闭"),"onClick");marker(root,"status-"+slot,"ok");phase=2;frames=0;return;
                        }
                        if(!both(root,"status"))return;
                        if(owner){
                            if(phase==2&&ready&&f.getInt("dueSlot")==slot){
                                JsonValue heal=item(f,"PotionOfHealing");check(heal!=null&&heal.getBoolean("sprayPotionCandidate"),"physical identified material");
                                potionLabel=heal.getString("displayName")+" ×"+heal.getInt("quantity");
                                gesture(button(scene,"背包"),"onClick");
                                window(scene,com.shatteredpixel.shatteredpixeldungeon.windows.WndCoopNativeItems.class).openHandle(gun.getInt("handle"));
                                CoopGraphicalBrawlerSmoke.choose(scene,"装填已辨识药剂");phase=3;frames=0;return;
                            }
                            if(phase==3){
                                if(++frames<3)return;
                                check(rendered(),"native selector actual GL render");capture(root,"game-D1-friar-load-seat-"+slot);
                                CoopGraphicalBrawlerSmoke.choose(scene,potionLabel);phase=4;return;
                            }
                            if(phase==4&&ready&&f.getInt("dueSlot")==slot&&"HEALING".equals(gun.getString("sprayLoaded"))){
                                check(gun.getInt("sprayCharge")==6&&gun.getInt("quickSlot")==0&&item(f,"PotionOfHealing")==null,"physical single potion and actual native charge");
                                hpBefore=hero(f,1-friarSeat).getInt("hp");
                                quick.invoke(scene,0);tap.invoke(scene,hero(f,1-friarSeat).getInt("cell"));phase=5;frames=0;return;
                            }
                            if(phase==5&&gun.getInt("sprayCharge")==5&&hero(f,1-friarSeat).getInt("hp")>=hpBefore+30){
                                if(++frames<3||client.rttMillis()<0)return;
                                capture(root,"game-D1-friar-heal-seat-"+slot);finish(f,client);System.out.println("PASS actual Friar portrait HUD, potion selector, quickslot aim, native ally heal seat="+slot);
                            }
                        }else{
                            if(hero(f,slot).getInt("hp")>=70&&phase==2){
                                if(++frames<3||client.rttMillis()<0)return;
                                capture(root,"game-D1-friar-heal-seat-"+slot);finish(f,client);System.out.println("PASS actual peer portrait private HUD and synchronized native Friar heal seat="+slot);
                            }else if(phase==2&&ready&&f.getInt("dueSlot")==slot)gesture(button(scene,"等待"),"onClick");
                        }
                    }catch(Throwable e){e.printStackTrace();System.exit(1);}
                }
            },config);
        }
    }

    /** Genuine physical D20 checkpoint produced by PrincessAdmission actor
     * route; two independent original renderer windows and live TCP. */
    public static final class PrincessGraphicalSmoke {
        static JsonValue item(JsonValue frame,String type){return FriarGraphicalSmoke.item(frame,type);}
        static void authority(Path room,int princessSeat)throws Exception{
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),room,"0.3.2fix1",1006);
            Path checkpoint=Paths.get(System.getenv("TPD_PRINCESS_CHECKPOINT"));
            try(CoopGeneratedRun r=com.shatteredpixel.shatteredpixeldungeon.actors.CoopYogBossSmoke.restore(checkpoint);
                CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                check(r.party.heroes()[princessSeat].heroClass==HeroClass.PRINCESS,"actual original route checkpoint and class");
                System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");
                server.serve(r);
            }
        }
        public static void main(String[] args)throws Exception{
            if("authority".equals(args[0])){authority(Paths.get(args[1]),Integer.parseInt(args[2]));return;}
            int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]),princessSeat=Integer.parseInt(args[3]);
            Path root=Paths.get(args[2]),profile=root.resolve("profile-"+slot);java.nio.file.Files.createDirectories(profile);
            boolean owner=slot==princessSeat,combatmaster=owner&&princessSeat==1;
            String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral test token");
            String base=profile.toAbsolutePath()+File.separator;Game.version="0.3.2fix1";Game.versionCode=1006;
            SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
            FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
            Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();config.setTitle("Native Princess seat "+slot);
            if("1".equals(System.getenv("TPD_GRAPHICAL_PORTRAIT")))config.setWindowedMode(360,720);else config.setWindowedMode(900,600);
            config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
            Method status=CoopNativeScene.class.getDeclaredMethod("statusTap",float.class,float.class);status.setAccessible(true);
            java.lang.reflect.Field pending=field("pending");
            new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
                final long deadline=System.nanoTime()+65_000_000_000L;
                int phase=0,frames=0,tracePhase=-1;String originalDetails;
                @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
                void finish(JsonValue f,CoopNativeClient client)throws Exception{
                    marker(root,"seat-"+slot+".done",f.getString("stream")+" "+hero(f,0).getInt("cell")+" "
                            +hero(f,1).getInt("cell")+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis());phase=8;
                }
                @Override public void render(){
                    super.render();
                    try{
                        check(System.nanoTime()<deadline,"Princess portrait UI timeout phase="+phase);
                        if(phase==8){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                        if(!(Game.scene() instanceof CoopNativeScene))return;
                        CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();if(f==null||f.getBoolean("paused"))return;
                        CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                        boolean ready=client.ready()&&pending.getLong(scene)<0&&client.latest().getLong("revision")==f.getLong("revision")
                                &&client.latest().getLong("inputEpoch")==f.getLong("inputEpoch");
                        JsonValue ring=item(f,"RingOfKing"),rune=item(f,"RuneString");
                        int stance=f.getInt("fightStance"),idx=-1,n=0;
                        for(JsonValue i:f.get("selfBuffIcons")){if(i.asInt()==BuffIndicator.BALANCE)idx=n;n++;}
                        check((ring!=null)==owner&&(stance>=0)==combatmaster&&(!owner?rune==null:true),"actual Princess private royal inventory and subclass HUD");
                        if(tracePhase!=phase){tracePhase=phase;System.out.println("Princess graphical phase="+phase+" stance="+stance+" due="+f.getInt("dueSlot")+" ready="+ready);}
                        if(phase==0){
                            if(combatmaster){
                                if(!ready||!f.getBoolean("fightStanceAllowed")||f.getInt("dueSlot")!=slot)return;
                                check(idx>=0&&idx<12,"native Combatmaster balance icon rendered");
                                status.invoke(scene,32f+8*(idx%6),16f+8*(idx/6));phase=1;return;
                            }
                            if(owner){check(rune!=null&&rune.getInt("quickSlot")==0&&ring.getBoolean("royalRuneTarget")&&ring.getBoolean("equipped"),"native equipped ring and physical quickslot rune");}
                            capture(root,"game-D20-princess-status-seat-"+slot);marker(root,"status-"+slot,"ok");phase=3;return;
                        }
                        if(phase==1){
                            if(++frames<3)return;
                            check(rendered(),"actual original stance selector GL pixel");
                            capture(root,"game-D20-princess-stance-seat-"+slot);
                            CoopGraphicalBrawlerSmoke.choose(scene,com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(FightStance.class,"invasion_name"));
                            phase=2;return;
                        }
                        if(phase==2){
                            if(!ready||stance!=1)return;
                            capture(root,"game-D20-princess-status-seat-"+slot);marker(root,"status-"+slot,"ok");phase=3;return;
                        }
                        if(!both(root,"status")){
                            if(!owner&&phase==3&&ready&&f.getInt("dueSlot")==slot)gesture(button(scene,"等待"),"onClick");
                            return;
                        }
                        if(owner){
                            if(phase==3&&ready&&f.getInt("dueSlot")==slot){
                                check(rune!=null&&rune.getBoolean("royalRuneAllowed"),"physical rune native selector available");
                                originalDetails=ring.getString("royalRuneDetails");
                                gesture(button(scene,"背包"),"onClick");
                                window(scene,com.shatteredpixel.shatteredpixeldungeon.windows.WndCoopNativeItems.class).openHandle(rune.getInt("handle"));
                                CoopGraphicalBrawlerSmoke.choose(scene,"为王储之戒注入符文");phase=4;frames=0;return;
                            }
                            if(phase==4){
                                if(++frames<3)return;
                                check(rendered(),"actual native owner royal ring selection GL");
                                capture(root,"game-D20-princess-ring-target-seat-"+slot);
                                CoopGraphicalBrawlerSmoke.choose(scene,ring.getString("displayName")+"（已装备）");phase=5;frames=0;return;
                            }
                            if(phase==5){
                                if(++frames<3)return;
                                check(rendered(),"actual native inscription branch GL");
                                capture(root,"game-D20-princess-rune-choice-seat-"+slot);
                                CoopGraphicalBrawlerSmoke.choose(scene,"注入附魔");phase=6;return;
                            }
                            if(phase==6&&rune==null&&ready){
                                check(!ring.getString("royalRuneDetails").equals(originalDetails)&&item(f,"RuneString1")!=null&&client.rttMillis()>=0,
                                        "actual one original physical rune consumed into spent item and ring native enchant changed");
                                marker(root,"inscribed","ok");
                                capture(root,"game-D20-princess-ring-receipt-seat-"+slot);finish(f,client);
                                System.out.println("PASS real Princess portrait ring inventory, original inscription and "+(combatmaster?"Combatmaster stance HUD":"Runemage private HUD")+" seat="+slot);
                            }
                        }else if(phase==3){
                            if(java.nio.file.Files.exists(root.resolve("inscribed"))&&client.rttMillis()>=0){
                                capture(root,"game-D20-princess-ring-receipt-seat-"+slot);finish(f,client);
                                System.out.println("PASS peer real private HUD and native synchronized inscription seat="+slot);
                            }else if(ready&&f.getInt("dueSlot")==slot)gesture(button(scene,"等待"),"onClick");
                        }
                    }catch(Throwable e){e.printStackTrace();System.exit(1);}
                }
            },config);
        }
    }
}
