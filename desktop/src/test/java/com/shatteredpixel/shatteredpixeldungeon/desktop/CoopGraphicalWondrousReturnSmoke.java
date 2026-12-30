package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWondrousReturnSmoke;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.utils.FileUtils;
import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.desktop.CoopGraphicalSeatSmoke.*;

/** Real two-client UI for the controlled original null-origin Crown cast.
 * The original return decision is submitted by live WndOptions buttons. */
public final class CoopGraphicalWondrousReturnSmoke {
    static WndOptions modal(CoopNativeScene scene)throws Exception{
        WndOptions w=(WndOptions)field("wondrousReturnWindow").get(scene);
        return w!=null&&w.parent!=null?w:null;
    }
    static void buttons(WndOptions modal,boolean caster){
        String[] expected=caster?new String[]{"撤回请求","稍后处理"}:
                new String[]{"同意共同回退","拒绝共同回退","稍后处理"};
        Button[] buttons=modal.agentMinCliOptionButtons();
        check(buttons.length==expected.length,"only seat-authorized return controls exist");
        for(int i=0;i<buttons.length;i++)check(expected[i].equals(buttons[i].agentMinControlText())
                &&modal.agentMinCliOptionCurrent(buttons[i]),"actual current graphical return choice "+expected[i]);
    }
    public static void main(String[] args)throws Exception{
        if("authority".equals(args[0])){
            int owner=Integer.parseInt(args[2]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Paths.get(args[1]),"0.3.2fix1",1006);
            try(CoopWondrousReturnSmoke.Fixture fixture=CoopWondrousReturnSmoke.fixture(owner,1);
                CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");
                server.serve(fixture.run);
            }
            return;
        }
        int port=Integer.parseInt(args[0]),seat=Integer.parseInt(args[1]),owner=Integer.parseInt(args[3]);
        String mode=args[4];
        check(mode.equals("accept")||mode.equals("peer-decline")||mode.equals("owner-decline"),"explicit actual UI choice");
        int decisionSeat=mode.equals("owner-decline")?owner:1-owner;
        String expected=mode.equals("accept")?"RETURNED":"DECLINED";
        Path root=Paths.get(args[2]),profile=root.resolve("profile-"+seat);
        java.nio.file.Files.createDirectories(profile);
        String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral token");
        String base=profile.toAbsolutePath()+File.separator;
        Game.version="0.3.2fix1";Game.versionCode=1006;
        SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
        FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
        Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
        config.setTitle("Native Wondrous return seat "+seat);config.setWindowedMode(seat==0?360:900,seat==0?720:600);
        config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
        new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
            final long deadline=System.nanoTime()+110_000_000_000L;
            int phase=0,frames=0,offer=0;long generation=-1,sequence=-1,decisionSequence=-1;float ownTime;String sourceStream;
            boolean cast;
            @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",seat,token);}
            @Override public void render(){
                super.render();
                try{
                    check(System.nanoTime()<deadline,"native Wondrous return graphical timeout seat "+seat+" phase "+phase);
                    if(phase==5){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                    if(!(Game.scene() instanceof CoopNativeScene))return;
                    CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                    if(f==null||f.getBoolean("paused"))return;
                    CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                    if(client==null||!client.ready()||client.latest().getLong("revision")!=f.getLong("revision"))return;
                    boolean idle=field("pending").getLong(scene)<0;
                    if(phase==0){
                        if(seat==owner&&!cast&&idle&&f.getInt("depth")==3&&f.getInt("dueSlot")==owner
                                &&f.getInt("wondrousReturnToken",0)==0){
                            check(scene.send(CoopActorInputs.Kind.TARGET_ARMOR_ABILITY,hero(f,owner).getInt("cell")+1,0),"actual native graphical authority cast");
                            cast=true;return;
                        }
                        if(!idle||f.getInt("wondrousReturnToken",0)==0||modal(scene)==null)return;
                        check(f.getInt("wondrousReturnOwnerSlot")==owner&&f.getInt("wondrousReturnTargetDepth")==1
                                &&f.getInt("depth")==3&&f.getFloat("wondrousReturnRemaining")>0,"actual fixed shared earlier-floor offer");
                        buttons(modal(scene),seat==owner);
                        if(++frames<4)return;
                        check(rendered(),"actual graphical native modal rendered");
                        capture(root,"game-Wondrous-return-"+mode+"-owner-"+owner+"-seat-"+seat+"-offer");
                        offer=f.getInt("wondrousReturnToken");generation=f.getLong("floorGeneration");
                        sourceStream=f.getString("stream");sequence=f.getLong("lastSequence");ownTime=hero(f,seat).getFloat("nextTime");
                        check(modal(scene).agentMinSelectOption(seat==owner?1:2),"actual later button");
                        check(modal(scene)==null&&field("pending").getLong(scene)<0,"dismiss without submitting a decision");
                        phase=1;frames=0;return;
                    }
                    if(phase==1){
                        if(++frames<4)return;
                        check(idle&&f.getInt("wondrousReturnToken")==offer
                                &&f.getLong("floorGeneration")==generation&&f.getLong("lastSequence")==sequence
                                &&Math.abs(ownTime-hero(f,seat).getFloat("nextTime"))<.004f,
                                "later preserves token, generation, time and action sequence");
                        menuAction(scene,"队友");
                        check(modal(scene)!=null,"actual team menu reopened the shared offer");
                        buttons(modal(scene),seat==owner);
                        marker(root,"return-reopened-"+seat,Integer.toString(offer));phase=2;return;
                    }
                    if(phase==2){
                        if(!both(root,"return-reopened"))return;
                        check(receipt(root,"return-reopened-"+(1-seat)).equals(Integer.toString(offer)),"both rendered same shared offer");
                        if(seat==decisionSeat){
                            check(modal(scene)!=null&&modal(scene).agentMinSelectOption(mode.equals("peer-decline")?1:0),
                                    "actual authorized peer assent/decline or owner withdrawal clicked");
                            decisionSequence=field("pending").getLong(scene);
                            check(decisionSequence>=0,"real graphical selection submits authority command");
                        }
                        phase=3;return;
                    }
                    if(phase==3){
                        if(!idle||f.getInt("wondrousReturnResolvedToken",0)!=offer)return;
                        check(f.getInt("wondrousReturnToken")==0&&expected.equals(f.getString("wondrousReturnResolution"))
                                &&f.getInt("wondrousReturnResolvedOwnerSlot")==owner&&f.getInt("wondrousReturnResolvedDecisionSlot")==decisionSeat
                                &&f.getInt("wondrousReturnResolvedTargetDepth")==1&&f.getLong("wondrousReturnResolvedSourceGeneration")==generation
                                &&f.getLong("wondrousReturnResolvedDecisionSequence")== decisionSequence,
                                "native exact shared receipt, decision sequence only shown to authenticated deciding seat");
                        check(f.getInt("depth")== (mode.equals("accept")?1:3)
                                &&f.getLong("floorGeneration")==generation+(mode.equals("accept")?1:0)
                                &&sourceStream.equals(f.getString("stream"))!=mode.equals("accept")
                                &&modal(scene)==null,"actual consensual migration or declined source, retired graphical modal");
                        frames=0;phase=4;return;
                    }
                    if(phase==4&&client.rttMillis()>=0&&++frames>=5){
                        check(rendered(),"actual resulting graphical gameplay rendered");
                        capture(root,"game-Wondrous-return-"+mode+"-owner-"+owner+"-seat-"+seat+"-resolved");
                        marker(root,"seat-"+seat+".done",f.getString("stream")+" "+hero(f,0).getInt("cell")+" "+
                                hero(f,1).getInt("cell")+" "+seat+" "+f.getLong("revision")+" "+client.rttMillis());
                        phase=5;System.out.println("PASS actual Wondrous return GL offer, later/reopen, "+mode+" receipt, seat "+seat);
                    }
                }catch(Throwable error){error.printStackTrace();System.exit(2);}
            }
        },config);
    }
}
