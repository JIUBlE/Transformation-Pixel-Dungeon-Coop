package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.utils.FileUtils;
import java.io.File;
import java.lang.reflect.Method;
import java.nio.file.*;
import java.util.Map;
import static com.shatteredpixel.shatteredpixeldungeon.desktop.CoopGraphicalSeatSmoke.*;

import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCoopNativeItems;
import com.watabou.noosa.Gizmo;

/** Actual GL clients restore a controlled, real generated D6 checkpoint.
 * Native boss/ash/stairs and lethal fixture are in CoopFirstShopSmoke.
 * Wallet is 499 plus one physical gold to exercise both UI states. */
public final class CoopGraphicalRecallSmoke {
    public static void main(String[] args)throws Exception{
        int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]),lostSlot=Integer.parseInt(args[3]);
        boolean survivor=slot!=lostSlot;Path root=Paths.get(args[2]),profile=root.resolve("profile-"+slot);
        java.nio.file.Files.createDirectories(profile);
        String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral test token");
        String base=profile.toAbsolutePath()+File.separator;
        Game.version="0.3.2fix1";Game.versionCode=1006;
        SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
        FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
        Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
        config.setTitle("Native D6 recall seat "+slot);
        if("1".equals(System.getenv("TPD_GRAPHICAL_PORTRAIT")))config.setWindowedMode(360,720);else config.setWindowedMode(900,600);
        config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
        Method tap=CoopNativeScene.class.getDeclaredMethod("partyStatusTap");tap.setAccessible(true);
        Method mapTap=CoopNativeScene.class.getDeclaredMethod("tap",int.class);mapTap.setAccessible(true);
        new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
            final long deadline=System.nanoTime()+60_000_000_000L;
            int phase=0,frames=0,ownId,mateId,originCell,lostCell;String ownInventory;float time;long sequence;
            @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
            @Override public void render(){
                super.render();
                try{
                    check(System.nanoTime()<deadline,"recall GL timeout phase "+phase);
                    if(phase==5){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                    if(!(Game.scene() instanceof CoopNativeScene))return;
                    CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                    if(f==null||f.getBoolean("paused"))return;
                    JsonValue own=hero(f,slot),mate=hero(f,1-slot),lost=hero(f,lostSlot);
                    if(phase==0){
                        if(f.getInt("dueSlot")!=1-lostSlot||f.getInt("gold")!=499||++frames<3)return;
                        check(f.getInt("depth")==6&&f.getInt("ashCredits")==1&&"LOST".equals(lost.getString("life")),"real generated D6, one genuine seal, one lost seat");
                        ownId=own.getInt("id");mateId=mate.getInt("id");ownInventory=inventory(f);
                        time=f.getFloat("time");sequence=f.getLong("lastSequence");
                        check(f.getBoolean("spectator")==!survivor&&f.getInt("cameraTargetId")== (survivor?ownId:mateId),"proper spectator camera");
                        Map<?,?> sprites=(Map<?,?>)field("drawn").get(scene);
                        check(sprites.containsKey(hero(f,1-lostSlot).getInt("id"))&&!sprites.containsKey(lost.getInt("id"))&&rendered(),"survivor drawn, no ghost actor rendered");
                        if(survivor){
                            check("NO_GOLD".equals(f.getString("recallEligibility"))&&f.getInt("recallMerchantId")==-1,"real insufficient wallet");
                            RenderedTextBlock hint=(RenderedTextBlock)field("mateHint").get(scene);
                            check(hint.text().equals("召回金币不足"),"live exact HUD reason");
                            tap.invoke(scene);window(scene,WndMessage.class);
                        }else{
                            check("NOT_ACTIVE".equals(f.getString("recallEligibility"))&&f.getString("personalFov").indexOf('1')<0
                                    &&f.getString("renderFov").equals(f.getString("teamFov"))&&!scene.send(Kind.WAIT,-1,0),"spectator vision and no input");
                        }
                        capture(root,"game-D6-"+(survivor?"recall-insufficient":"spectator")+"-seat-"+slot);
                        marker(root,"recall-checked-"+slot,"checked");phase=1;frames=0;return;
                    }
                    if(phase==1){
                        if(!both(root,"recall-checked"))return;
                        check(f.getFloat("time")==time&&f.getLong("lastSequence")==sequence&&f.getInt("gold")==499,"no time/gold/action for viewing blocked quote");
                        if(!java.nio.file.Files.exists(root.resolve("recall-readonly-"+slot)))marker(root,"recall-readonly-"+slot,"read-only");
                        if(survivor&&!both(root,"recall-readonly"))return;
                        if(survivor){
                            window(scene,WndMessage.class).hide();
                            originCell=own.getInt("cell");lostCell=lost.getInt("cell");
                            check(lostCell!=originCell&&f.getString("renderFov").charAt(lostCell)=='1',
                                    "lost coordinate fixture is a visible empty tile");
                            mapTap.invoke(scene,lostCell);
                            check(field("pending").getLong(scene)>=0,"normal map tap into lost coordinate submits movement, not recall");
                            phase=6;
                        }else phase=2;
                        frames=0;return;
                    }
                    if(phase==6){
                        if(f.getInt("dueSlot")!=slot||field("pending").getLong(scene)>=0)return;
                        check(own.getInt("cell")==lostCell&&f.getInt("gold")==499&&"LOST".equals(lost.getString("life")),
                                "actual authority movement through lost coordinate without recall or gold changes");
                        mapTap.invoke(scene,originCell);
                        phase=7;return;
                    }
                    if(phase==7){
                        if(f.getInt("dueSlot")!=slot||field("pending").getLong(scene)>=0||own.getInt("cell")!=originCell)return;
                        if(f.getInt("gold")==499)menuAction(scene,"拾取");
                        else check(f.getInt("gold")==500,"only the actual one-gold pile was picked up");
                        phase=2;frames=0;return;
                    }
                    if(phase==2){
                        if(f.getInt("gold")!=500||f.getInt("dueSlot")!=1-lostSlot||++frames<3)return;
                        check(f.getInt("ashCredits")==1&&"LOST".equals(lost.getString("life")),"actual physical coin, no premature revive");
                        if(survivor){
                            check("READY".equals(f.getString("recallEligibility"))&&f.getInt("recallMerchantId")>0,"actual nearby shop ready offer");
                            tap.invoke(scene);
                            WndOptions menu=window(scene,WndOptions.class);
                            check("召回".equals(menu.agentMinCliOptionButtons()[0].agentMinControlText()),"native confirm button");
                            capture(root,"game-D6-recall-confirm-seat-"+slot);
                        }
                        marker(root,"recall-ready-"+slot,"ready");phase=3;frames=0;return;
                    }
                    if(phase==3){
                        if(!both(root,"recall-ready"))return;
                        if(survivor)check(window(scene,WndOptions.class).agentMinSelectOption(0),"commit actual recall via HUD");
                        phase=4;return;
                    }
                    if(!"ACTIVE".equals(lost.getString("life"))||f.getInt("dueSlot")<0||++frames<3)return;
                    check(!f.getBoolean("spectator")&&f.getInt("cameraTargetId")==ownId
                            &&own.getInt("id")==ownId&&mate.getInt("id")==mateId&&inventory(f).equals(ownInventory)
                            &&f.getInt("gold")==0&&f.getInt("ashCredits")==0&&lost.getInt("hp")>0
                            &&hero(f,0).getInt("cell")!=hero(f,1).getInt("cell")
                            &&"NOT_LOST".equals(f.getString("recallEligibility")),"same native heroes/items, exact shared debit, own camera and distinct revived position");
                    Map<?,?> sprites=(Map<?,?>)field("drawn").get(scene);
                    check(sprites.containsKey(ownId)&&sprites.containsKey(mateId)&&rendered(),"both native sprites rendered after recall");
                    CoopNativeClient c=(CoopNativeClient)field("client").get(scene);
                    if(c.rttMillis()<0)return;
                    capture(root,"game-D6-recalled-seat-"+slot);
                    marker(root,"seat-"+slot+".done",f.getString("stream")+" "+hero(f,0).getInt("cell")+" "+hero(f,1).getInt("cell")+" "+slot+" "+f.getLong("revision")+" "+c.rttMillis());
                    phase=5;System.out.println("PASS actual native GL D6 recall, spectator, insufficient/ready quote, one coin pickup, exact cost and both original characters seat="+slot);
                }catch(Throwable e){e.printStackTrace();System.exit(1);}
            }
        },config);
    }

    /** Two actual GL clients, native generated shop fixture, no direct input
     * submission. The weak seat cancels the shared-risk warning while the strong
     * seat steals its guaranteed ration using the displayed native window. */
    public static final class CoopGraphicalShopTheftSmoke {
        static int charge(JsonValue f){
            for(JsonValue i:f.get("inventory"))if("MasterThievesArmband".equals(i.getString("knownType","")))return i.getInt("armbandCharge");
            throw new AssertionError("missing private armband");
        }
        static int rationCount(JsonValue f){
            int n=0;for(JsonValue i:f.get("inventory"))if(i.getInt("image")==new SmallRation().image)n+=i.getInt("quantity");return n;
        }
        static int choose(JsonValue f,boolean strong){
            int i=0;for(JsonValue o:f.get("shopOffers")){
                if(o.getInt("stealQuote")>0&&(strong?"SHARED_ESSENTIAL".equals(o.getString("category"))
                        &&o.getInt("image")==new SmallRation().image&&o.getInt("stealChancePermille")==1000
                        :o.getInt("stealChancePermille")>0&&o.getInt("stealChancePermille")<500))return i;
                i++;
            }
            throw new AssertionError("missing displayed native theft offer");
        }
        static WndOptions open(CoopNativeScene s,JsonValue f,int index,Method tap)throws Exception{
            int shop=f.get("shopOffers").get(index).getInt("shopId"),cell=-1;
            for(JsonValue e:f.get("entities"))if(e.getInt("id")==shop)cell=e.getInt("cell");
            check(cell>=0,"disclosed native merchant");
            tap.invoke(s,cell);
            for(int i=0;i<index/4;i++)gesture(button(window(s,WndCoopNativeItems.class),"下一页"),"onClick");
            WndCoopNativeItems w=window(s,WndCoopNativeItems.class);
            int ordinal=index%4;RedButton row=null;
            for(Gizmo g:w.members)if(g instanceof RedButton){
                RedButton btn=(RedButton)g;
                if(("偷窃".equals(btn.text())||btn.text().matches("[0-9]+"))&&ordinal--==0){row=btn;break;}
            }
            check(row!=null,"actual live shop row");
            gesture(row,"onClick");return window(s,WndOptions.class);
        }
        static void theftOption(WndOptions w){
            Button[] opts=w.agentMinCliOptionButtons();
            for(int i=0;i<opts.length;i++)if(opts[i].agentMinControlText().startsWith("偷窃 ·")){
                check(w.agentMinSelectOption(i),"real theft option");return;
            }
            throw new AssertionError("missing native formatted theft option");
        }
        public static void main(String[] args)throws Exception{
            int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]),strongSlot=Integer.parseInt(args[3]);
            boolean strong=slot==strongSlot;Path root=Paths.get(args[2]),profile=root.resolve("profile-"+slot);
            java.nio.file.Files.createDirectories(profile);
            String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral test token");
            String base=profile.toAbsolutePath()+File.separator;
            Game.version="0.3.2fix1";Game.versionCode=1006;
            SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
            FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
            Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
            config.setTitle("Native D6 shop theft seat "+slot);
            if("1".equals(System.getenv("TPD_GRAPHICAL_PORTRAIT")))config.setWindowedMode(360,720);else config.setWindowedMode(900,600);
            config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
            Method tap=CoopNativeScene.class.getDeclaredMethod("tap",int.class);tap.setAccessible(true);
            new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
                final long deadline=System.nanoTime()+80_000_000_000L;
                int phase=0,frames=0,food,charge,cost,sharedId;long sequence,baselineRevision=-1,baselineEpoch=-1;float time;
                @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
                @Override public void render(){
                    super.render();
                    try{
                        check(System.nanoTime()<deadline,"shop theft GL timeout phase "+phase);
                        if(phase==4){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                        if(!(Game.scene() instanceof CoopNativeScene))return;
                        CoopNativeScene s=(CoopNativeScene)Game.scene();JsonValue f=s.frame();
                        if(f==null||f.getBoolean("paused"))return;
                        if(phase==0){
                            // A snapshot can name the next hero while native recovery is
                            // still settling. Wait for an unchanged actionable baseline,
                            // not just three arbitrary GL frames after connection.
                            if(f.getInt("dueSlot")!=strongSlot||!hero(f,strongSlot).get("recoveryKind").isNull()){
                                frames=0;baselineRevision=-1;return;
                            }
                            long rev=f.getLong("revision"),epoch=f.getLong("inputEpoch");
                            if(rev!=baselineRevision||epoch!=baselineEpoch){
                                baselineRevision=rev;baselineEpoch=epoch;frames=0;return;
                            }
                            if(++frames<10)return;
                            check(f.getInt("depth")==6&&f.getInt("gold")==0&&rendered(),"real rendered D6 merchant and empty wallet");
                            food=rationCount(f);charge=charge(f);sequence=f.getLong("lastSequence");time=f.getFloat("time");
                            for(JsonValue o:f.get("shopOffers"))if("SHARED_ESSENTIAL".equals(o.getString("category"))&&o.getInt("image")==new SmallRation().image)sharedId=o.getInt("id");
                            int index=choose(f,strong);JsonValue target=f.get("shopOffers").get(index);cost=target.getInt("stealChargeCost");
                            WndOptions menu=open(s,f,index,tap);
                            if(!strong){
                                theftOption(menu);
                                WndOptions warning=window(s,WndOptions.class);
                                check("确认偷窃".equals(warning.agentMinCliOptionButtons()[0].agentMinControlText()),"risk confirmation window");
                            }
                            phase=1;frames=0;return;
                        }
                        if(phase==1){
                            if(++frames<3)return;
                            capture(root,"game-D6-shop-"+(strong?"guaranteed":"risk-warning")+"-seat-"+slot);
                            if(!strong){
                                WndOptions warning=window(s,WndOptions.class);
                                check(warning.agentMinSelectOption(1),"cancel risky attempt");
                                window(s,WndCoopNativeItems.class).hide();
                            }
                            marker(root,"shop-theft-ui-"+slot,"displayed");
                            phase=2;return;
                        }
                        if(phase==2){
                            if(!both(root,"shop-theft-ui"))return;
                            if(!java.nio.file.Files.exists(root.resolve("shop-readonly-"+slot))){
                                check(f.getInt("gold")==0&&f.getFloat("time")==time&&f.getLong("lastSequence")==sequence
                                        &&f.getLong("revision")==baselineRevision&&rationCount(f)==food&&charge(f)==charge,
                                        "opening and cancel are read-only, no time spent: revision "+baselineRevision+" -> "+f.getLong("revision")
                                                +", time "+time+" -> "+f.getFloat("time")+", sequence "+sequence+" -> "+f.getLong("lastSequence"));
                                marker(root,"shop-readonly-"+slot,"unchanged");
                            }
                            if(strong&&!both(root,"shop-readonly"))return;
                            if(strong)theftOption(window(s,WndOptions.class));
                            phase=3;return;
                        }
                        for(JsonValue o:f.get("shopOffers"))if(o.getInt("id")==sharedId)return;
                        if(f.getInt("dueSlot")<0)return;
                        check(f.getInt("gold")==0&&rationCount(f)==food+(strong?1:0)&&charge(f)==charge-(strong?cost:0),
                                "same shared sold offer, only owner receives item and loses charge");
                        capture(root,"game-D6-shop-theft-success-seat-"+slot);
                        CoopNativeClient client=(CoopNativeClient)field("client").get(s);
                        marker(root,"seat-"+slot+".done",f.getString("stream")+" "+hero(f,0).getInt("cell")+" "+hero(f,1).getInt("cell")+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis());
                        System.out.println("PASS real GL native shop theft/cancel seat="+slot);
                        phase=4;
                    }catch(Throwable t){t.printStackTrace();System.exit(1);}
                }
            },config);
        }
    }
}
