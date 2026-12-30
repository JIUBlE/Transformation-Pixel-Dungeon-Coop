package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.utils.FileUtils;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import static com.shatteredpixel.shatteredpixeldungeon.desktop.CoopGraphicalSeatSmoke.*;

/** Actual independent LWJGL seats connected to the packaged ordinary CLI,
 * using real private WndOptions selection and real physical pickup. The runner
 * supplies controlled native D6 merchant purchase/death/return-to-pack fixtures.
 * No fixture grants a diagnostic unblessed capability. */
public final class CoopGraphicalUnblessedSmoke {
    static void select(WndOptions window,String text){
        check(window!=null&&window.parent!=null,"actual displayed private window");
        Button[] choices=window.agentMinCliOptionButtons();
        for(int index=0;index<choices.length;index++)if(text.equals(choices[index].agentMinControlText())){
            check(window.agentMinSelectOption(index),"actual selected WndOptions control: "+text);return;
        }
        throw new AssertionError("missing private choice: "+text);
    }
    static String firstChoice(WndOptions window){
        check(window!=null&&window.parent!=null&&window.agentMinCliOptionButtons().length>=2,"actual native retained choices");
        String text=window.agentMinCliOptionButtons()[0].agentMinControlText();
        check(!"不保留".equals(text)&&!"返回".equals(text),"actual physical inventory choice");
        check(window.agentMinSelectOption(0),"actual selected first physical option");return text;
    }
    static boolean hasAnkh(JsonValue frame){
        for(JsonValue item:frame.get("inventory"))if("Ankh".equals(item.getString("knownType","")))return true;return false;
    }
    static ArrayList<String> inventoryNames(JsonValue frame){
        ArrayList<String> names=new ArrayList<>();
        for(JsonValue item:frame.get("inventory"))names.add(item.getString("displayName"));Collections.sort(names);return names;
    }
    static void ownPack(JsonValue frame,int cell,int owner){
        JsonValue heap=heapAt(frame,cell);
        check(heap!=null&&heap.getInt("image")==ItemSpriteSheet.BACKPACK&&heap.getInt("itemHandle")>0
                &&heap.getInt("pickupSlotMask")==1<<owner,"actual native marker on death cell has only original owner pickup capability");
    }
    public static void main(String[] args)throws Exception{
        int port=Integer.parseInt(args[0]),seat=Integer.parseInt(args[1]),owner=Integer.parseInt(args[3]);
        boolean pickup="marker".equals(args[4]);
        check(pickup||"pending".equals(args[4]),"two genuine graphical phases");
        Path root=Paths.get(args[2]).toAbsolutePath(),profile=root.resolve("profile-"+seat);
        java.nio.file.Files.createDirectories(profile);
        String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral own seat token");
        String base=profile+File.separator;
        Game.version="0.3.2fix1";Game.versionCode=1006;
        SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
        FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
        Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
        config.setTitle("Coop unblessed "+args[4]+" seat "+seat);
        config.setWindowedMode(seat==0?360:900,seat==0?720:600);config.setPreferencesConfig(base,Files.FileType.Absolute);
        config.disableAudio(true);config.setForegroundFPS(30);config.setInitialVisible(true);
        Field modal=field("ankhSelectionWindow"),pending=field("pending"),clientField=field("client");
        Class<?> ground=Class.forName(CoopNativeScene.class.getName()+"$GroundPickup");
        Method groundSelect=ground.getDeclaredMethod("select",JsonValue.class,int.class,int.class);groundSelect.setAccessible(true);
        new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){
            @Override public void updateSystemUI(){}
        }){
            final long deadline=System.nanoTime()+130_000_000_000L;
            final boolean own=seat==owner;
            int phase=0,offer,death=-1;long beforeEpoch=-1;
            float beforeTime;WndOptions stale;
            String peerContents;boolean complete;
            final ArrayList<String> chosen=new ArrayList<>();
            @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",seat,token);}
            void signal(String name)throws Exception{marker(root,name+"-"+seat,"ok");}
            boolean exists(String name){return java.nio.file.Files.isRegularFile(root.resolve(name));}
            void done(JsonValue f,CoopNativeClient client)throws Exception{
                if(complete||!both(root,"observed")||client.rttMillis()<0||!rendered())return;
                marker(root,"seat-"+seat+".done",f.getString("stream")+" "+hero(f,0).getInt("cell")+" "+hero(f,1).getInt("cell")
                        +" "+seat+" "+f.getLong("revision")+" "+client.rttMillis());complete=true;
                System.out.println("PASS real normal production GL "+args[4]+" seat="+seat);
            }
            void pendingPhase(CoopNativeScene scene,JsonValue f,CoopNativeClient client,boolean ready)throws Exception{
                WndOptions current=(WndOptions)modal.get(scene);
                if(own){
                    switch(phase){
                        case 0:
                            // The runner deliberately connects this downed owner first.
                            if(!f.getBoolean("paused")||f.getInt("ankhOfferToken")<=0)return;
                            check("DOWNED".equals(hero(f,seat).getString("life"))&&hasAnkh(f)&&current==null,
                                    "initial paused snapshot retains offer but cannot display/use selection");
                            offer=f.getInt("ankhOfferToken");death=hero(f,seat).getInt("cell");
                            signal("initial-paused");phase=1;return;
                        case 1:
                            if(f.getBoolean("paused")||current==null||current.parent==null||f.getInt("dueSlot")!=1-seat)return;
                            check(f.getInt("ankhOfferToken")==offer&&f.get("ankhKeepHandles").size>=2,
                                    "unpause automatically displays same private native offer without manual menu");
                            if(!rendered())return;
                            capture(root,"game-unblessed-menu-seat-"+seat);
                            stale=current;beforeEpoch=f.getLong("inputEpoch");beforeTime=f.getFloat("time");signal("owner-menu");phase=2;return;
                        case 2:
                            if(!f.getBoolean("paused"))return;
                            check(f.getInt("ankhOfferToken")==offer&&current==null&&f.getLong("inputEpoch")>beforeEpoch
                                    &&f.getFloat("time")==beforeTime,"real peer disconnect closes private menu and freezes authority clock");
                            signal("peer-disconnected");phase=3;return;
                        case 3:
                            if(f.getBoolean("paused")||current==null||current.parent==null)return;
                            check(current!=stale&&f.getInt("ankhOfferToken")==offer&&f.getLong("inputEpoch")>beforeEpoch
                                    &&f.getFloat("time")==beforeTime&&!stale.agentMinSelectOption(0)&&pending.getLong(scene)<0,
                                    "reconnect automatically recreates same token on new epoch; stale real menu cannot submit");
                            capture(root,"game-unblessed-reconnect-seat-"+seat);
                            select(current,"选择保留物品");phase=4;return;
                        case 4:
                            capture(root,"game-unblessed-first-keeper-seat-"+seat);
                            chosen.add(firstChoice(current));phase=5;return;
                        case 5:
                            chosen.add(firstChoice(current));phase=6;return;
                        case 6:
                            capture(root,"game-unblessed-confirm-seat-"+seat);
                            select(current,"确认");check(pending.getLong(scene)>=0,"actual native confirm sent from real menu");phase=7;return;
                        case 7:
                            if(!f.getBoolean("ankhConfirmed")||f.getInt("ankhOfferToken")!=offer||pending.getLong(scene)>=0)return;
                            check("DOWNED".equals(hero(f,seat).getString("life"))&&hasAnkh(f),"actual Ankh reserved, not consumed before rescue deadline");
                            signal("owner-confirmed");phase=8;return;
                        case 8:
                            if(!"ACTIVE".equals(hero(f,seat).getString("life"))||f.getInt("ankhOfferToken")!=0||pending.getLong(scene)>=0)return;
                            Collections.sort(chosen);
                            check(inventoryNames(f).equals(chosen)&&!hasAnkh(f)&&current==null
                                    &&hero(f,seat).getInt("cell")!=death,"only exact two actual Wnd choices remain after native revival");
                            ownPack(f,death,owner);capture(root,"game-unblessed-revived-seat-"+seat);
                            signal("observed");phase=9;return;
                        case 9:done(f,client);return;
                    }
                }else{
                    if(phase==0){
                        if(f.getBoolean("paused")||f.getInt("dueSlot")!=seat)return;
                        check(f.getInt("ankhOfferToken")==0&&f.get("ankhKeepHandles").size==0&&current==null,
                                "peer never receives owner's modal or keeper capabilities");
                        death=hero(f,owner).getInt("cell");peerContents=inventory(f);signal("peer-private");phase=1;return;
                    }
                    if(phase==1){
                        if(!exists("owner-menu-"+owner))return;
                        client.close();phase=2;return; // actual disconnect, not an authority mutation
                    }
                    if(phase==2){
                        if(!exists("peer-disconnected-"+owner))return;
                        menuAction(scene,"连接");WndOptions menu=window(scene,WndOptions.class);
                        select(menu,"重新连接");phase=3;return;
                    }
                    if(phase==3){
                        if(f.getBoolean("paused")||!client.ready())return;
                        check(f.getInt("ankhOfferToken")==0&&current==null,"reconnecting non-owner receives no private modal");
                        if(!exists("owner-confirmed-"+owner))return;phase=4;return;
                    }
                    if(phase==4){
                        if("ACTIVE".equals(hero(f,owner).getString("life"))){
                            check(peerContents.equals(inventory(f))&&f.getInt("ankhOfferToken")==0&&current==null,
                                    "real peer inventory and private controls unchanged");
                            ownPack(f,death,owner);capture(root,"game-unblessed-peer-marker-seat-"+seat);
                            signal("observed");phase=5;return;
                        }
                        if(ready)check(scene.send(Kind.WAIT,-1,0),"actual survivor wait permits authentic bleedout");
                        return;
                    }
                    if(phase==5)done(f,client);
                }
            }
            void markerPhase(CoopNativeScene scene,JsonValue f,CoopNativeClient client,boolean ready)throws Exception{
                if(f.getBoolean("paused"))return;
                if(phase==0){
                    death=hero(f,owner).getInt("cell");ownPack(f,death,owner);
                    check(f.getString("personalFov").charAt(death)=='1',"actual visible native backpack");
                    Object selected=groundSelect.invoke(null,f,seat,death);
                    check((selected!=null)==own,"real UI GroundPickup selection permits only original owning seat");
                    if(own)check(f.get("inventory").size==2&&!hasAnkh(f),"real restored production owner still has only kept items");
                    else peerContents=inventory(f);
                    capture(root,"game-unblessed-marker-before-seat-"+seat);signal("marker-visible");phase=1;return;
                }
                if(phase==1){
                    if(!both(root,"marker-visible"))return;
                    if(own&&ready){
                        menuAction(scene,"拾取");check(pending.getLong(scene)>=0,"actual production native marker picked via real menu");
                        phase=2;return;
                    }
                    if(!own){
                        if(heapAt(f,death)==null){check(peerContents.equals(inventory(f)),"foreign seat never acquires original locked inventory");signal("observed");phase=3;return;}
                        if(ready)check(scene.send(Kind.WAIT,-1,0),"peer waits for actual owner pickup");
                    }return;
                }
                if(phase==2){
                    if(pending.getLong(scene)>=0||heapAt(f,death)!=null)return;
                    check(f.get("inventory").size>2&&!hasAnkh(f),"actual physical original inventory restored once");
                    capture(root,"game-unblessed-marker-recovered-seat-"+seat);signal("observed");phase=3;return;
                }
                if(phase==3)done(f,client);
            }
            @Override public void render(){
                super.render();
                try{
                    check(System.nanoTime()<deadline,"real graphical unblessed timeout seat="+seat+" phase="+phase+" mode="+args[4]);
                    if(complete){if(exists("stop"))Gdx.app.exit();return;}
                    if(!(Game.scene() instanceof CoopNativeScene))return;
                    CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                    CoopNativeClient client=(CoopNativeClient)clientField.get(scene);
                    if(f==null||client==null)return;
                    // Intentional peer cut retains the last visible frame even when its
                    // old transport is closed; only the real connection menu may rejoin.
                    if(!(phase==2&&!own&&!pickup)&&(!client.ready()||client.latest().getLong("revision")!=f.getLong("revision")))return;
                    check(f.getInt("depth")==6&&f.getInt("branch")==0&&!f.getBoolean("partyFailed")&&!f.getBoolean("partyWon"),
                            "actual original normal D6 authority");
                    boolean ready=!f.getBoolean("paused")&&pending.getLong(scene)<0&&f.getInt("dueSlot")==seat;
                    if(pickup)markerPhase(scene,f,client,ready);else pendingPhase(scene,f,client,ready);
                }catch(Throwable failure){failure.printStackTrace();System.exit(2);}
            }
        },config);
    }
}
