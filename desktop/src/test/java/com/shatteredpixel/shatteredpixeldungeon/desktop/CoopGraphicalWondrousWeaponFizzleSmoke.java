package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWondrousWeaponSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wondrous;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;
import com.watabou.utils.Point;
import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import static com.shatteredpixel.shatteredpixeldungeon.desktop.CoopGraphicalSeatSmoke.*;

/** Two genuine independent GL seats, ordinary physical Wondrous swing
 * with native selected unsafe explosion. The map pointer invokes ATTACK,
 * both clients see the real hit, only the controlling seat renders fizzle. */
public final class CoopGraphicalWondrousWeaponFizzleSmoke {
    static JsonValue at(JsonValue f,int cell){
        for(JsonValue e:f.get("entities"))if(e.getInt("cell")==cell&&e.getBoolean("hostile"))return e;
        return null;
    }
    static JsonValue primary(JsonValue f){
        for(JsonValue row:f.get("inventory"))if(row.getInt("equippedSlot")==1)return row;
        throw new AssertionError("missing own physical primary weapon");
    }
    static void pointer(CoopNativeScene scene,int cell,JsonValue f)throws Exception{
        int w=f.getInt("width"),x=cell%w-field("left").getInt(scene),y=cell/w-field("top").getInt(scene);
        check(x>=0&&x<field("cols").getInt(scene)&&y>=0&&y<field("rows").getInt(scene),"actual enemy inside visible displayed map");
        Group map=(Group)field("map").get(scene);
        Point point=map.camera().cameraToScreen(field("originX").getInt(scene)+16*x+8,field("originY").getInt(scene)+16*y+8);
        check(point.x>=0&&point.x<Game.width&&point.y>=0&&point.y<Game.height,"actual screen pointer within rendered game");
        PointerEvent.addPointerEvent(new PointerEvent(point.x,point.y,43,PointerEvent.Type.DOWN,PointerEvent.LEFT));
        PointerEvent.addPointerEvent(new PointerEvent(point.x,point.y,43,PointerEvent.Type.UP,PointerEvent.LEFT));
    }
    public static void main(String[] args)throws Exception{
        if("authority".equals(args[0])){
            int owner=Integer.parseInt(args[2]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Paths.get(args[1]),"0.3.2fix1",1006);
            try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR);
                CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                Bundle proof=CoopWondrousWeaponSmoke.fixture(run,owner,"UnsafeExplosion",false);
                // Same controlled independently calibrated original physical
                // attack pool as the existing real two-socket regression.
                run.party.heroes()[owner].randomMode=owner==1;
                run.party.heroes()[1-owner].randomMode=owner==0;
                CoopWondrousWeaponSmoke.seed(run,owner,"UnsafeExplosion",proof,16);
                System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");
                server.serve(run);
            }
            return;
        }
        int port=Integer.parseInt(args[0]),seat=Integer.parseInt(args[1]),owner=Integer.parseInt(args[3]);
        Path root=Paths.get(args[2]),profile=root.resolve("profile-"+seat);
        java.nio.file.Files.createDirectories(profile);
        String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral token");
        String base=profile.toAbsolutePath()+File.separator;
        Game.version="0.3.2fix1";Game.versionCode=1006;
        SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
        FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
        Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
        config.setTitle("Native physical Wondrous seat "+seat);config.setWindowedMode(seat==0?360:900,seat==0?720:600);
        config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
        new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
            final long deadline=System.nanoTime()+95_000_000_000L;
            int phase=0,frames=0,target=-1,cell=-1,potionImage=-1,ownHandle=-1,ownPos=-1,peerPos=-1;
            long sequence=-1;
            boolean ownCursed;
            @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",seat,token);}
            @Override public void render(){
                super.render();
                try{
                    check(System.nanoTime()<deadline,"native Wondrous graphical timeout seat "+seat+" phase "+phase);
                    if(phase==4){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                    if(!(Game.scene() instanceof CoopNativeScene))return;
                    CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                    if(f==null||f.getBoolean("paused"))return;
                    CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                    if(client==null||!client.ready()||client.latest().getLong("revision")!=f.getLong("revision"))return;
                    boolean idle=field("pending").getLong(scene)<0;
                    String text=Messages.get(Wondrous.class,"coop_notice");
                    check(text!=null&&!text.isEmpty()&&!text.equals(Messages.NO_TEXT_FOUND),"actual localizable short notice");
                    RenderedTextBlock status=(RenderedTextBlock)field("status").get(scene);
                    if(phase==0){
                        if(!idle||f.getInt("dueSlot")!=owner||field("lastWondrousWeaponFizzle").getLong(scene)!=0L)return;
                        JsonValue caster=hero(f,owner),partner=hero(f,1-owner);
                        cell=caster.getInt("cell")+1;JsonValue hit=at(f,cell),heap=heapAt(f,cell+1);
                        if(hit==null||heap==null)return;
                        check(f.getInt("depth")==1&&hit.getInt("hp")==500&&caster.getInt("hp")==60&&partner.getInt("hp")==100
                                &&f.getLong("wondrousWeaponFizzleSerial")==0L&&!status.text().contains(text),"no preexisting private cancellation");
                        target=hit.getInt("id");potionImage=heap.getInt("image");ownPos=caster.getInt("cell");peerPos=partner.getInt("cell");
                        JsonValue weapon=primary(f);ownHandle=weapon.getInt("handle");ownCursed=weapon.getBoolean("cursed");
                        check(seat!=owner||ownCursed&&weapon.getBoolean("curseKnown"),"actual identified ordinary physical Wondrous owner");
                        sequence=f.getLong("lastSequence");
                        if(((Map<?,?>)field("drawn").get(scene)).get(target)==null||!rendered())return;
                        marker(root,"fizzle-ready-"+seat,target+" "+potionImage);phase=1;return;
                    }
                    if(phase==1){
                        if(!both(root,"fizzle-ready"))return;
                        check(receipt(root,"fizzle-ready-"+(1-seat)).equals(target+" "+potionImage),"both real clients initial target and ground potion agree");
                        if(seat==owner){
                            check(idle&&f.getInt("dueSlot")==owner,"owner's authentic scheduled attack turn");
                            pointer(scene,cell,f); // real display pointer, not direct socket submit
                        }
                        phase=2;return;
                    }
                    if(phase==2){
                        JsonValue hit=at(f,cell),heap=heapAt(f,cell+1);
                        if(hit==null||hit.getInt("hp")>=500||!idle)return;
                        check(hit.getInt("id")==target&&hit.getInt("hp")>0&&hero(f,owner).getInt("hp")==60
                                &&hero(f,1-owner).getInt("hp")==100&&hero(f,owner).getInt("cell")==ownPos&&hero(f,1-owner).getInt("cell")==peerPos
                                &&heap!=null&&heap.getInt("image")==potionImage&&heap.getInt("itemQuantity")==1,
                                "real ordinary hostile hit shared; unsafe secondary blast and potion deletion did not happen");
                        check(primary(f).getInt("handle")==ownHandle&&primary(f).getBoolean("cursed")==ownCursed,"real existing physical weapon remains owned and unchanged");
                        check(f.getLong("lastSequence")==sequence+(seat==owner?1:0),"exactly one actual owner's map attack, no peer action");
                        check(f.getLong("wondrousWeaponFizzleSerial")== (seat==owner?1L:0L),"actual recipient-specific authoritative fizzle serial");
                        check(field("lastWondrousWeaponFizzle").getLong(scene)== (seat==owner?1L:0L),"actual graphical client consumed its own recipient projection");
                        String notice=(String)field("notice").get(scene);
                        check(status.visible&&status.width()>0&&status.height()>0
                                &&(seat==owner?notice.equals(text)&&status.text().contains(text):!notice.contains(text)&&!status.text().contains(text)),
                                "owner alone displays the localized cancellation in real visible native HUD, peer sees no such notice");
                        if(client.rttMillis()<0||++frames<4)return;
                        check(rendered()&&((Map<?,?>)field("drawn").get(scene)).get(target)!=null,"actual live GL target and status pixels");
                        capture(root,"game-Wondrous-weapon-fizzle-owner-"+owner+"-seat-"+seat);
                        marker(root,"fizzle-hit-"+seat,target+" "+hit.getInt("hp")+" "+potionImage);phase=3;return;
                    }
                    if(phase==3&&both(root,"fizzle-hit")){
                        check(receipt(root,"fizzle-hit-"+seat).equals(receipt(root,"fizzle-hit-"+(1-seat))),"both rendered projections show identical ordinary hit result");
                        marker(root,"seat-"+seat+".done",f.getString("stream")+" "+hero(f,0).getInt("cell")+" "+
                                hero(f,1).getInt("cell")+" "+seat+" "+f.getLong("revision")+" "+client.rttMillis());
                        phase=4;System.out.println("PASS actual GL ordinary Wondrous attack, shared hit and owner-only fizzle HUD seat "+seat+" owner "+owner);
                    }
                }catch(Throwable error){error.printStackTrace();System.exit(2);}
            }
        },config);
    }
}
