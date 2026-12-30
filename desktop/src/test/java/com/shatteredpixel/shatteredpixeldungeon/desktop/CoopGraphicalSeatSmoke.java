package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.ScreenUtils;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCoopNativeItems;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.FileUtils;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.HashSet;
import java.util.TreeSet;
import java.util.TreeMap;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Map;

/** A real LWJGL render context and the shipping co-op scene. Each seat is a
 * separate JVM. Test-only reflection observes the rendered projection and calls
 * the same tap handler as the map pointer; it never mutates authority state. */
public final class CoopGraphicalSeatSmoke {
    static Field field(String name)throws Exception{
        Field f=CoopNativeScene.class.getDeclaredField(name);f.setAccessible(true);return f;
    }
    static void check(boolean condition,String label){if(!condition)throw new AssertionError(label);}
    static JsonValue hero(JsonValue frame,int slot){
        for(JsonValue e:frame.get("entities"))if(e.getInt("slot",-1)==slot)return e;
        throw new AssertionError("missing graphical hero "+slot);
    }
    static int safeStep(JsonValue frame,int slot){
        int width=frame.getInt("width"),height=frame.getInt("height"),pos=hero(frame,slot).getInt("cell");
        HashSet<Integer> occupied=new HashSet<>();for(JsonValue e:frame.get("entities"))occupied.add(e.getInt("cell"));
        for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
            int x=pos%width+dx,y=pos/width+dy,cell=x+y*width;
            if(x<=0||y<=0||x>=width-1||y>=height-1||occupied.contains(cell)||frame.getString("personalFov").charAt(cell)!='1')continue;
            int t=frame.get("terrain").getInt(cell);
            if(t==Terrain.EMPTY||t==Terrain.EMPTY_DECO||t==Terrain.GRASS||t==Terrain.HIGH_GRASS)return cell;
        }
        throw new AssertionError("no visible safe step");
    }
    static boolean rendered(){
        byte[] pixels=ScreenUtils.getFrameBufferPixels(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight(),false);
        if(pixels.length<4)return false;
        for(int i=4;i+3<pixels.length;i+=64)if(pixels[i]!=pixels[0]||pixels[i+1]!=pixels[1]||pixels[i+2]!=pixels[2])return true;
        return false;
    }
    /** Optional genuine GL framebuffer capture from a rendered game frame.
     * Only gameplay is captured; no connection form/token or profile files. */
    static void capture(Path root,String name){
        if(!"1".equals(System.getenv("TPD_GRAPHICAL_CAPTURE")))return;
        Path target=root.resolve(name+".png");
        if(java.nio.file.Files.exists(target)||!rendered())return;
        com.badlogic.gdx.graphics.Pixmap pixels=com.badlogic.gdx.utils.ScreenUtils.getFrameBufferPixmap(
                0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());
        try{
            com.badlogic.gdx.graphics.PixmapIO.writePNG(new com.badlogic.gdx.files.FileHandle(target.toFile()),pixels,6,true);
        }finally{pixels.dispose();}
    }
    static JsonValue heapAt(JsonValue f,int cell){
        for(JsonValue h:f.get("heaps"))if(h.getInt("cell")==cell)return h;
        return null;
    }
    static boolean near(int a,int b,int w){return a!=b&&Math.abs(a%w-b%w)<=1&&Math.abs(a/w-b/w)<=1;}
    static boolean safe(JsonValue f,int c){
        int t=f.get("terrain").getInt(c);
        if(f.getString("renderFov").charAt(c)!='1'||(t!=Terrain.EMPTY&&t!=Terrain.EMPTY_DECO
                &&t!=Terrain.GRASS&&t!=Terrain.HIGH_GRASS&&t!=Terrain.EMPTY_SP&&t!=Terrain.EMBERS))return false;
        JsonValue hazards=f.get("hazards");
        for(int i=0;i<hazards.size;i+=2)if(hazards.getInt(i)==c)return false;
        for(JsonValue e:f.get("entities"))if(e.getInt("cell")==c)return false;
        return true;
    }
    static int emptyStep(JsonValue f,int slot){
        int pos=hero(f,slot).getInt("cell"),w=f.getInt("width"),h=f.getInt("height");
        for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
            int x=pos%w+dx,y=pos/w+dy,c=x+y*w;
            if(x>0&&x<w-1&&y>0&&y<h-1&&safe(f,c)&&heapAt(f,c)==null)return c;
        }
        throw new AssertionError("no safe empty transfer step");
    }
    // Route only through disclosed, safe native tiles. No teleport, map edit,
    // enemy removal or level injection; all steps use the scene tap handler.
    static int approach(JsonValue f,int slot,int target){
        int start=hero(f,slot).getInt("cell"),w=f.getInt("width"),h=f.getInt("height");
        int[] first=new int[w*h];Arrays.fill(first,-1);first[start]=start;
        ArrayDeque<Integer> queue=new ArrayDeque<>();queue.add(start);
        while(!queue.isEmpty()){
            int p=queue.remove();
            if(near(p,target,w))return first[p];
            for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
                int x=p%w+dx,y=p/w+dy,c=x+y*w;
                if(x<=0||x>=w-1||y<=0||y>=h-1||first[c]>=0||!safe(f,c))continue;
                first[c]=p==start?c:first[p];queue.add(c);
            }
        }
        throw new AssertionError("no visible walkable path adjacent to teammate");
    }
    static RedButton button(Group scene,String label){
        for(Gizmo g:scene.members)if(g instanceof RedButton&&label.equals(((RedButton)g).text()))return (RedButton)g;
        throw new AssertionError("missing live button "+label);
    }
    static void gesture(RedButton b,String name)throws Exception{
        Method method=b.getClass().getDeclaredMethod(name);
        method.setAccessible(true);method.invoke(b);
    }
    static void menuAction(CoopNativeScene scene,String label)throws Exception{
        gesture(button(scene,"更多"),"onClick");
        WndOptions menu=window(scene,WndOptions.class);
        com.shatteredpixel.shatteredpixeldungeon.ui.Button[] options=menu.agentMinCliOptionButtons();
        for(int i=0;i<options.length;i++)if(label.equals(options[i].agentMinControlText())){
            check(menu.agentMinSelectOption(i),"actual menu action "+label);return;
        }
        throw new AssertionError("missing live menu action "+label);
    }
    static <T extends Gizmo> T window(CoopNativeScene scene,Class<T> type){
        T found=null;for(Gizmo g:scene.members)if(type.isInstance(g))found=type.cast(g);
        check(found!=null,"missing live "+type.getSimpleName());return found;
    }
    static void dropRation(CoopNativeScene scene,JsonValue f)throws Exception{
        int idx=-1,ordinal=0;
        for(JsonValue item:f.get("inventory")){
            if(item.getBoolean("eatAllowed")&&item.getBoolean("dropAllowed")){idx=ordinal;break;}
            ordinal++;
        }
        check(idx>=0,"owned ration can be physically dropped");
        gesture(button(scene,"背包"),"onClick");
        for(int i=0;i<idx/4;i++)gesture(button(window(scene,WndCoopNativeItems.class),"下一页"),"onClick");
        WndCoopNativeItems inventory=window(scene,WndCoopNativeItems.class);
        RedButton row=null;int left=idx%4;
        for(Gizmo g:inventory.members)if(g instanceof RedButton&&"操作".equals(((RedButton)g).text())&&left--==0){row=(RedButton)g;break;}
        check(row!=null,"actual paginated inventory item button");
        gesture(row,"onClick");
        WndOptions options=window(scene,WndOptions.class);
        Button[] choices=options.agentMinCliOptionButtons();
        for(int i=0;i<choices.length;i++)if("丢弃 1 件".equals(choices[i].agentMinControlText())){
            check(options.agentMinSelectOption(i),"drop one actual menu option");return;
        }
        throw new AssertionError("no drop-one option");
    }
    static int food(JsonValue f){
        int q=0;for(JsonValue i:f.get("inventory"))if(i.getBoolean("eatAllowed"))q+=i.getInt("quantity");
        return q;
    }
    static String handles(JsonValue f){
        TreeSet<Integer> ids=new TreeSet<>();
        for(JsonValue i:f.get("inventory"))check(ids.add(i.getInt("handle"))&&i.getInt("handle")>0,"unique owned item handle");
        return ids.toString().replaceAll("[^0-9,]","");
    }
    static String inventory(JsonValue f){
        // Ignore handles: reconnection may safely reissue a handle without changing an item.
        TreeMap<String,Integer> contents=new TreeMap<>();
        for(JsonValue i:f.get("inventory"))
            contents.merge(i.getInt("image")+":"+i.getString("displayName")+":"+i.getInt("equippedSlot")+":"+i.getInt("displayedLevel"),i.getInt("quantity"),Integer::sum);
        return contents.toString();
    }
    static boolean recovery(JsonValue e){return "EAT_RATION".equals(e.getString("recoveryKind",""));}
    static void marker(Path root,String name,String value)throws Exception{
        Path dest=root.resolve(name),tmp=root.resolve(name+".tmp");
        java.nio.file.Files.writeString(tmp,value,StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);
        java.nio.file.Files.move(tmp,dest,StandardCopyOption.ATOMIC_MOVE);
    }
    static boolean both(Path root,String phase){return java.nio.file.Files.exists(root.resolve(phase+"-0"))&&java.nio.file.Files.exists(root.resolve(phase+"-1"));}
    static String receipt(Path root,String name)throws Exception{return java.nio.file.Files.readString(root.resolve(name),StandardCharsets.UTF_8);}
    public static void main(String[] args)throws Exception{
        boolean androidPeer=args.length==4&&args[3].equals("android-peer");
        if(args.length!=3&&!androidPeer)throw new IllegalArgumentException("port slot private-test-directory [android-peer]");
        int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]);
        Path root=Paths.get(args[2]).toAbsolutePath();Files.FileType fileType=Files.FileType.Absolute;
        Path profile=root.resolve("profile-"+slot);java.nio.file.Files.createDirectories(profile);
        String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral test seat token");
        String base=profile.toString()+File.separator;
        Game.version="0.3.2fix1";Game.versionCode=1006;
        SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,fileType)));
        FileUtils.setDefaultFileProperties(fileType,base);
        Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
        config.setTitle("Coop graphics test seat "+slot);
        if("1".equals(System.getenv("TPD_GRAPHICAL_PORTRAIT")))config.setWindowedMode(360,720);
        else config.setWindowedMode(900,600);
        config.setPreferencesConfig(base,fileType);config.disableAudio(true);config.setForegroundFPS(30);
        config.setInitialVisible(true);
        Field shown=field("shown"),drawn=field("drawn"),pending=field("pending"),client=field("client");
        Method tap=CoopNativeScene.class.getDeclaredMethod("tap",int.class);tap.setAccessible(true);
        final com.shatteredpixel.shatteredpixeldungeon.testing.CoopDeviceFrameProbe mobilePeer=androidPeer?new com.shatteredpixel.shatteredpixeldungeon.testing.CoopDeviceFrameProbe(slot,root.toFile()):null;
        final long deadline=System.nanoTime()+(androidPeer?180_000_000_000L:120_000_000_000L);
        new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){
            @Override public void updateSystemUI(){}
        }){
            int[] origin;
            int intended=-1,renderFrames=0;
            long sentAt=-1;
            boolean complete=false;
            int phase=0,ownFood,partnerFrom=-1,partnerTarget=-1,afterReconnectTarget=-1,afterReconnectSlot=-1;
            long recoveryId=-1,stableSince=-1,stableRevision=-1,reconnectEpoch=-1;
            float stableTime,stableNext,preDisconnectTime;
            int[] preDisconnectCells;
            String stream,preDisconnectInventory;
            boolean assigned=false,ate=false,held=false,released=false,waited=false,cut=false,rejoining=false;
            RedButton heldWait;
            int dropCell=-1,dropHandle=-1,foodBeforeTransfer=-1,roundGold=-1;
            boolean dropSent=false,vacateSent=false,collectSent=false,stairSent=false;
            int approachStair=-1;
            void result(CoopNativeScene s,JsonValue f)throws Exception{
                CoopNativeClient c=(CoopNativeClient)client.get(s);
                if(c.rttMillis()<0)return;
                check(rendered(),"rendered framebuffer after reconnect and transfer");
                capture(root,"game-final-seat-"+slot);
                String result=f.getString("stream")+" "+cells(f)+" "+slot+" "+f.getLong("revision")+" "+c.rttMillis();
                mark("seat-final",result);
                java.nio.file.Files.move(root.resolve("seat-final-"+slot),root.resolve("seat-"+slot+".done"),StandardCopyOption.ATOMIC_MOVE);
                complete=true;
                System.out.println("PASS rendered seat "+slot+": private inventory, owner quickslot assignment/use, food recovery and partner movement, held/released wait, pause and reconnect, single-tap physical ration transfer, one distant stair click without implicit vote");
            }
            void mark(String p,String value)throws Exception{marker(root,p+"-"+slot,value);}
            boolean both(String p){return CoopGraphicalSeatSmoke.both(root,p);}
            void same(String p)throws Exception{
                check(receipt(root,p+"-0").equals(receipt(root,p+"-1")),"both views agree: "+p);
            }
            String cells(JsonValue f){return hero(f,0).getInt("cell")+" "+hero(f,1).getInt("cell");}
            boolean readyToAct(CoopNativeScene s,JsonValue f)throws Exception{
                return !f.getBoolean("paused")&&f.getInt("dueSlot")==slot&&pending.getLong(s)<0;
            }
            void actions(CoopNativeScene s,JsonValue f)throws Exception{
                if(f==null)return;
                JsonValue eater=hero(f,0),partner=hero(f,1);
                check(f.getInt("slot")==slot&&f.getInt("depth")==1&&f.getString("stream").equals(stream),"authenticated stationary D1 room");
                check("ACTIVE".equals(eater.getString("life"))&&"ACTIVE".equals(partner.getString("life")),"both test heroes active");
                if(phase<7&&f.getBoolean("paused"))return;
                switch(phase){
                    case 1:
                        if(!both("moved"))return;
                        String[] a=receipt(root,"moved-0").split(","),b=receipt(root,"moved-1").split(",");
                        HashSet<String> own=new HashSet<>(java.util.Arrays.asList(a));
                        for(String id:b)check(!own.contains(id),"no partner inventory handles disclosed");
                        if(recovery(eater)){
                            recoveryId=eater.getLong("recoveryActionId");
                            check(recoveryId>0&&eater.getFloat("recoveryEnd")-eater.getFloat("recoveryStarted")>=2.9f,"native three-turn food recovery");
                            check(food(f)==ownFood-(slot==0?1:0),"one ration consumed only by its owner");
                            partnerFrom=partner.getInt("cell");
                            mark("recover",recoveryId+" "+eater.getFloat("recoveryStarted")+" "+eater.getFloat("recoveryEnd"));
                            phase=2;
                        }else if(readyToAct(s,f)){
                            if(slot==0&&!ate){
                                JsonValue ration=null;int index=0;
                                for(JsonValue item:f.get("inventory")){if(item.getBoolean("eatAllowed")){ration=item;break;}index++;}
                                check(ration!=null,"own food quickslot candidate");
                                if(!assigned){
                                    assigned=true;
                                    gesture(button(s,"快捷栏 6"),"onLongClick");
                                    for(int page=0;page<index/5;page++){
                                        WndOptions opts=window(s,WndOptions.class);
                                        com.shatteredpixel.shatteredpixeldungeon.ui.Button[] buttons=opts.agentMinCliOptionButtons();
                                        int next=-1;for(int i=0;i<buttons.length;i++)if("下一页".equals(buttons[i].agentMinControlText()))next=i;
                                        check(next>=0&&opts.agentMinSelectOption(next),"actual quickslot next page");
                                    }
                                    check(window(s,WndOptions.class).agentMinSelectOption(index%5),"actual owner quickslot selection");
                                }else{
                                    check(ration.getInt("quickSlot")==5,"authoritative own quickslot is committed");
                                    ate=true;gesture(button(s,"快捷栏 6"),"onClick");
                                }
                            }
                            else if(slot==1)gesture(button(s,"等待"),"onClick");
                        }
                        return;
                    case 2:
                        if(!both("recover"))return;
                        same("recover");
                        check(recovery(eater)&&eater.getLong("recoveryActionId")==recoveryId,"recovery still visible");
                        if(partner.getInt("cell")!=partnerFrom){
                            if(slot==1)check(partner.getInt("cell")==partnerTarget,"teammate map action committed during recovery");
                            mark("during",cells(f)+" "+recoveryId);
                            phase=3;
                        }else if(slot==1&&partnerTarget<0&&readyToAct(s,f)){
                            partnerTarget=safeStep(f,slot);tap.invoke(s,partnerTarget);
                        }
                        return;
                    case 3:
                        if(!both("during"))return;
                        same("during");
                        if(!recovery(eater)){
                            check(food(f)==ownFood-(slot==0?1:0),"no repeated ration consumption");
                            mark("recovered",cells(f));
                            phase=4;
                        }else if(slot==1&&readyToAct(s,f))gesture(button(s,"等待"),"onClick");
                        return;
                    case 4:
                        if(!both("recovered"))return;
                        same("recovered");
                        if(slot==0&&!held){
                            held=true;heldWait=button(s,"等待");
                            gesture(heldWait,"onLongClick");
                        }
                        if(!eater.getBoolean("standby",false)||partner.getBoolean("standby",false)||f.getInt("dueSlot")!=1)return;
                        if(stableSince<0){
                            stableSince=System.nanoTime();stableRevision=f.getLong("revision");
                            stableTime=f.getFloat("time");stableNext=eater.getFloat("nextTime");
                        }
                        check(stableRevision==f.getLong("revision")&&stableTime==f.getFloat("time"),"personal hold cannot advance idle partner/world");
                        if(System.nanoTime()-stableSince>700_000_000L){
                            mark("held",stableRevision+" "+stableTime+" "+stableNext);
                            phase=5;
                        }
                        return;
                    case 5:
                        if(!both("held"))return;
                        same("held");
                        if(eater.getFloat("nextTime")>stableNext&&f.getInt("dueSlot")==1){
                            check(eater.getBoolean("standby",false)&&!partner.getBoolean("standby",false),"only held seat remains automatic");
                            mark("auto",f.getLong("revision")+" "+f.getFloat("time")+" "+eater.getFloat("nextTime"));
                            phase=6;
                        }else if(slot==1&&!waited&&readyToAct(s,f)){
                            waited=true;gesture(button(s,"等待"),"onClick");
                        }
                        return;
                    case 6:
                        if(!both("auto"))return;
                        same("auto");
                        if(slot==0&&!released){
                            released=true;gesture(heldWait,"onPointerUp");
                        }
                        if(eater.getBoolean("standby",false))return;
                        check(!partner.getBoolean("standby",false),"release stops personal automation");
                        preDisconnectTime=f.getFloat("time");
                        preDisconnectCells=new int[]{eater.getInt("cell"),partner.getInt("cell")};
                        preDisconnectInventory=inventory(f);
                        reconnectEpoch=f.getLong("inputEpoch");
                        mark("released",cells(f)+" "+reconnectEpoch+" "+preDisconnectTime);
                        phase=7;
                        return;
                    case 7:
                        if(!both("released"))return;
                        same("released");
                        phase=8;
                        return;
                    case 8:
                        if(slot==1){
                            if(!cut){cut=true;((CoopNativeClient)client.get(s)).close();}
                            if(!rejoining&&java.nio.file.Files.exists(root.resolve("paused-0"))){
                                rejoining=true;menuAction(s,"连接");
                                WndOptions menu=null;for(Gizmo g:s.members)if(g instanceof WndOptions)menu=(WndOptions)g;
                                check(menu!=null&&menu.agentMinSelectOption(0),"actual reconnect menu");
                                phase=9;
                            }
                        }else if(f.getBoolean("paused")){
                            check(f.getFloat("time")==preDisconnectTime&&f.getLong("inputEpoch")>reconnectEpoch,"disconnect pauses original clock and invalidates stale input");
                            check(cells(f).equals(preDisconnectCells[0]+" "+preDisconnectCells[1])&&inventory(f).equals(preDisconnectInventory),"pause preserves position and private contents");
                            mark("paused",cells(f)+" "+f.getFloat("time"));
                            phase=9;
                        }
                        return;
                    case 9:
                        if(f.getBoolean("paused")||f.getLong("inputEpoch")<=reconnectEpoch||!((CoopNativeClient)client.get(s)).ready())return;
                        check(f.getFloat("time")==preDisconnectTime&&cells(f).equals(preDisconnectCells[0]+" "+preDisconnectCells[1])&&inventory(f).equals(preDisconnectInventory),"rejoin preserves floor, time, own inventory");
                        check(!eater.getBoolean("standby",false)&&!partner.getBoolean("standby",false),"no stale automation after reconnect");
                        afterReconnectSlot=f.getInt("dueSlot");
                        check(afterReconnectSlot>=0,"rejoin at hero decision");
                        mark("rejoined",cells(f)+" "+f.getLong("inputEpoch")+" "+afterReconnectSlot);
                        phase=10;
                        return;
                    case 10:
                        if(!both("rejoined"))return;
                        same("rejoined");
                        if(hero(f,afterReconnectSlot).getInt("cell")!=preDisconnectCells[afterReconnectSlot]){
                            if(slot==afterReconnectSlot)check(hero(f,slot).getInt("cell")==afterReconnectTarget,"post-rejoin fresh map input");
                            mark("postmove",cells(f));
                            phase=11;
                        }else if(slot==afterReconnectSlot&&afterReconnectTarget<0&&readyToAct(s,f)){
                            afterReconnectTarget=safeStep(f,slot);tap.invoke(s,afterReconnectTarget);
                        }
                        return;
                    case 11:
                        if(!both("postmove"))return;
                        same("postmove");
                        int here=partner.getInt("cell"),there=eater.getInt("cell"),width=f.getInt("width");
                        if(heapAt(f,here)==null&&near(there,here,width)){
                            dropCell=here;foodBeforeTransfer=food(f);roundGold=f.getInt("gold");
                            check(slot==0||foodBeforeTransfer>=1,"giver still owns a native ration");
                            mark("transfer-ready",cells(f)+" "+dropCell+" "+roundGold);
                            phase=12;
                        }else if(readyToAct(s,f)){
                            if(heapAt(f,here)!=null){
                                if(slot==1)tap.invoke(s,emptyStep(f,slot));else gesture(button(s,"等待"),"onClick");
                            }else if(slot==0)tap.invoke(s,approach(f,slot,here));
                            else gesture(button(s,"等待"),"onClick");
                        }
                        return;
                    case 12:
                        if(!both("transfer-ready"))return;
                        same("transfer-ready");
                        JsonValue dropped=heapAt(f,dropCell);
                        if(dropped!=null){
                            dropHandle=dropped.getInt("itemHandle");
                            check(dropHandle>0&&dropped.getInt("itemQuantity")==1
                                    &&food(f)==foodBeforeTransfer-(slot==1?1:0),"actual drop: one physical unit and debit only from giver");
                            mark("dropped",dropCell+" "+dropHandle);
                            phase=13;
                        }else if(readyToAct(s,f)){
                            if(slot==1&&!dropSent){dropSent=true;dropRation(s,f);}
                            else if(slot==0)gesture(button(s,"等待"),"onClick");
                        }
                        return;
                    case 13:
                        if(!both("dropped"))return;
                        same("dropped");
                        check(heapAt(f,dropCell)!=null&&heapAt(f,dropCell).getInt("itemHandle")==dropHandle,"world item persists until pickup");
                        if(partner.getInt("cell")!=dropCell){
                            mark("vacated",cells(f));phase=14;
                        }else if(readyToAct(s,f)){
                            if(slot==1&&!vacateSent){vacateSent=true;tap.invoke(s,emptyStep(f,slot));}
                            else if(slot==0)gesture(button(s,"等待"),"onClick");
                        }
                        return;
                    case 14:
                        if(!both("vacated"))return;
                        same("vacated");
                        if(eater.getInt("cell")==dropCell){
                            mark("occupied",cells(f));phase=15;
                        }else if(readyToAct(s,f)){
                            if(slot==0&&!collectSent){collectSent=true;tap.invoke(s,dropCell);}
                            else if(slot==1)gesture(button(s,"等待"),"onClick");
                        }
                        return;
                    case 15:
                        if(!both("occupied"))return;
                        same("occupied");
                        if(heapAt(f,dropCell)==null){
                            check(food(f)==foodBeforeTransfer+(slot==0?1:-1)&&f.getInt("gold")==roundGold,
                                    "physical transfer credits recipient once, charges giver once, no gold minted");
                            mark("transferred",cells(f)+" "+roundGold);
                            phase=16;
                        }else if(readyToAct(s,f)){
                            if(slot==1)gesture(button(s,"等待"),"onClick");
                        }
                        return;
                    case 16:
                        if(!both("transferred"))return;
                        same("transferred");
                        for(int c=0;c<f.get("terrain").size;c++)if(f.get("terrain").getInt(c)==Terrain.ENTRANCE
                                ||f.get("terrain").getInt(c)==Terrain.ENTRANCE_SP){approachStair=c;break;}
                        check(approachStair>=0&&eater.getInt("cell")!=approachStair&&!near(eater.getInt("cell"),approachStair,f.getInt("width")),
                                "known distant entry stair after native physical transfer");
                        mark("approach-ready",Integer.toString(approachStair));phase=17;
                        return;
                    case 17:
                        if(!both("approach-ready"))return;
                        same("approach-ready");
                        check(f.getInt("depth")==1&&f.getInt("firstTransitionVote")==-1&&f.getInt("secondTransitionVote")==-1,
                                "automated approach never votes or changes floors");
                        if(slot==0&&!stairSent&&readyToAct(s,f)){
                            stairSent=true;tap.invoke(s,approachStair);return;
                        }
                        if(slot==0&&stairSent&&near(eater.getInt("cell"),approachStair,f.getInt("width"))){
                            WndOptions prompt=null;
                            for(Gizmo g:s.members)if(g instanceof WndOptions)prompt=(WndOptions)g;
                            if(prompt!=null){
                                Button[] choices=prompt.agentMinCliOptionButtons();
                                check(choices.length==3&&"确认转层".equals(choices[1].agentMinControlText()),"real stair confirmation opens only at interaction range");
                                check(prompt.agentMinSelectOption(2),"explicit cancel of real transition menu");
                                mark("approach-arrived",cells(f));phase=18;
                            }
                        }else if(slot==1&&java.nio.file.Files.exists(root.resolve("approach-arrived-0"))){
                            mark("approach-arrived",cells(f));phase=18;
                        }else if(slot==1&&readyToAct(s,f))gesture(button(s,"等待"),"onClick");
                        return;
                    case 18:
                        if(!both("approach-arrived"))return;
                        same("approach-arrived");result(s,f);
                }
            }
            @Override public void create(){
                super.create();
                CoopNativeScene.connect("127.0.0.1",port,"",slot,token);
            }
            @Override public void render(){
                super.render();
                try{
                    check(System.nanoTime()<deadline,"graphical seat timeout at phase "+phase);
                    if(mobilePeer!=null){mobilePeer.tick();if(mobilePeer.released())Gdx.app.exit();return;}
                    if(complete){
                        if(java.nio.file.Files.exists(root.resolve("stop")))finish();
                        return;
                    }
                    if(!(Game.scene() instanceof CoopNativeScene))return;
                    CoopNativeScene projection=(CoopNativeScene)Game.scene();
                    JsonValue frame=(JsonValue)shown.get(projection);
                    if(phase>0){actions(projection,frame);return;}
                    if(frame==null||frame.getBoolean("paused"))return;
                    check(frame.getInt("slot")==slot&&frame.getInt("depth")==1,"real authenticated D1 view");
                    int[] cells={hero(frame,0).getInt("cell"),hero(frame,1).getInt("cell")};
                    if(origin==null){
                        origin=cells.clone();
                        java.nio.file.Files.createFile(root.resolve("seat-"+slot+".ready"));
                    }
                    if(!java.nio.file.Files.exists(root.resolve("seat-"+(1-slot)+".ready")))return;
                    if(cells[slot]!=origin[slot]){
                        check(intended>=0&&cells[slot]==intended,"rendered seat uses committed movement");
                    }else if(intended>=0&&pending.getLong(projection)<0&&frame.getLong("revision")>sentAt)
                        throw new AssertionError("graphical map action was not committed");
                    if(cells[0]!=origin[0]&&cells[1]!=origin[1]){
                        Map<?,?> sprites=(Map<?,?>)drawn.get(projection);
                        check(sprites.containsKey(hero(frame,slot).getInt("id")),"own hero sprite in real map");
                        CoopNativeClient connection=(CoopNativeClient)client.get(projection);
                        if(++renderFrames<3||connection.rttMillis()<0)return;
                        check(rendered(),"real framebuffer contains drawn content");
                        Map<?,?> heads=(Map<?,?>)field("headHealth").get(projection);
                        int ownId=hero(frame,slot).getInt("id"),mateId=hero(frame,1-slot).getInt("id");
                        check(!heads.containsKey(ownId),"own health lives in status pane, not map");
                        if(sprites.containsKey(mateId)){
                            Object marker=heads.get(mateId);
                            check(marker!=null,"visible teammate has native head health bar even when full");
                            Field barField=marker.getClass().getDeclaredField("bar");barField.setAccessible(true);
                            com.shatteredpixel.shatteredpixeldungeon.ui.HealthBar bar=(com.shatteredpixel.shatteredpixeldungeon.ui.HealthBar)barField.get(marker);
                            com.watabou.noosa.Image sprite=(com.watabou.noosa.Image)sprites.get(mateId);
                            check(bar.top()<sprite.y&&Math.abs(bar.top()-(sprite.y-2))<.01,"health bar follows above teammate sprite");
                        }
                        com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock hp=(com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock)field("selfHealthText").get(projection);
                        JsonValue own=hero(frame,slot);
                        check(hp.text().equals(own.getInt("hp")+(own.getInt("shield")>0?"+"+own.getInt("shield"):"")+"/"+own.getInt("maxHp")),"left HUD displays authenticated own health");
                        capture(root,"game-D1-seat-"+slot);
                        // No credential or environment is recorded.
                        stream=frame.getString("stream");ownFood=food(frame);
                        check(ownFood>=1,"native starting ration");
                        mark("moved",handles(frame));
                        phase=1;
                        System.out.println("PASS rendered seat "+slot+" authoritative movement, sprite and RTT");
                        return;
                    }
                    if(frame.getInt("dueSlot")!=slot||pending.getLong(projection)>=0)return;
                    if(intended<0){
                        intended=safeStep(frame,slot);sentAt=frame.getLong("revision");tap.invoke(projection,intended);
                    }else if(cells[slot]!=origin[slot])projection.send(Kind.WAIT,-1,0);
                }catch(Throwable failure){failure.printStackTrace(System.err);System.exit(1);}
            }
        },config);
        if(mobilePeer!=null){check(mobilePeer.released(),"Android peer exited before acceptance");System.out.println("PASS real desktop graphical peer");}
        else check(java.nio.file.Files.exists(root.resolve("seat-"+slot+".done")),"graphical client exited before acceptance");
    }
}
