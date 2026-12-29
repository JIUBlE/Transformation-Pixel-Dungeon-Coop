package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.Game;
import com.watabou.utils.FileUtils;
import java.io.File;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import static com.shatteredpixel.shatteredpixeldungeon.desktop.CoopGraphicalSeatSmoke.*;

/** Explicit follow fixture on a normally generated D1; actual native movement
 * and real HUD handler, but artificial initial formation/map disclosure. */
public final class CoopGraphicalFollowSmoke {
    static int distance(int a,int b,int w){return Math.max(Math.abs(a%w-b%w),Math.abs(a/w-b/w));}
    static boolean floorCell(Level l,int c){
        int t=l.map[c];
        return l.insideMap(c)&&l.passable[c]&&!l.pit[c]&&l.heaps.get(c)==null
                &&(l.traps.get(c)==null||!l.traps.get(c).active)
                &&t!=Terrain.ENTRANCE&&t!=Terrain.EXIT&&t!=Terrain.ENTRANCE_SP&&t!=Terrain.UNLOCKED_EXIT;
    }
    // Test fixture chooses two genuine passable cells across a wall. The
    // driver receives no hidden coordinates or path, only committed frames.
    static int routeLength(Level l,int src,int target){
        int w=l.width(),h=l.height();int[] d=new int[l.length()];Arrays.fill(d,-1);
        ArrayDeque<Integer> q=new ArrayDeque<>();q.add(src);d[src]=0;
        while(!q.isEmpty()){
            int p=q.remove();
            if(distance(p,target,w)==1)return d[p];
            if(d[p]>=9)continue;
            for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
                int x=p%w+dx,y=p/w+dy,c=x+y*w;
                if(x<=0||x>=w-1||y<=0||y>=h-1||c==target||d[c]>=0||!floorCell(l,c))continue;
                d[c]=d[p]+1;q.add(c);
            }
        }
        return -1;
    }
    static int[] chooseFormation(Level l){
        int w=l.width(),h=l.height();
        for(int src=0;src<l.length();src++)if(floorCell(l,src)){
            for(int ty=src/w-3;ty<=src/w+3;ty++)for(int tx=src%w-3;tx<=src%w+3;tx++){
                if(tx<=0||tx>=w-1||ty<=0||ty>=h-1)continue;
                int target=tx+ty*w,straight=distance(src,target,w);
                if(straight!=2||!floorCell(l,target))continue;
                // The prior straight-line greedy rule has no improving step.
                boolean improves=false;
                for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
                    int c=src+dx+dy*w;
                    if(c!=target&&floorCell(l,c)&&distance(c,target,w)<straight)improves=true;
                }
                if(improves)continue;
                int n=routeLength(l,src,target);
                if(n>=3)return new int[]{src,target};
            }
        }
        throw new AssertionError("generated D1 lacks disclosed follow detour");
    }
    static void authority(Path room,boolean blocked)throws Exception{
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),room,"0.3.2fix1",1006);
        try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE);
            CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
            for(Mob mob:run.floor.mobs.toArray(new Mob[0]))if(mob.alignment==com.shatteredpixel.shatteredpixeldungeon.actors.Char.Alignment.ENEMY)mob.destroyWithoutRewards();
            int[] formation=chooseFormation(run.floor);Hero[] heroes=run.party.heroes();
            heroes[0].pos=formation[0];heroes[1].pos=formation[1];
            // Explicit fixture models an already explored map. The normal
            // authority still clips secret traps and doors from the projection.
            Arrays.fill(run.floor.mapped,!blocked);
            if(blocked){
                Arrays.fill(run.floor.visited,false);
                heroes[0].viewDistance=heroes[1].viewDistance=1;
            }
            run.party.refreshVision();
            System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");
            server.serve(run);
        }
    }
    public static void main(String[] args)throws Exception{
        if("authority".equals(args[0])){authority(Paths.get(args[1]),args.length>2&&"blocked".equals(args[2]));return;}
        int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]);Path root=Paths.get(args[2]);
        boolean blocked=args.length>3&&"blocked".equals(args[3]);
        Path profile=root.resolve("profile-"+slot);java.nio.file.Files.createDirectories(profile);
        String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral token");
        String base=profile.toAbsolutePath()+File.separator;
        Game.version="0.3.2fix1";Game.versionCode=1006;
        SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
        FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
        Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
        config.setTitle("Coop native follow seat "+slot);
        if("1".equals(System.getenv("TPD_GRAPHICAL_PORTRAIT")))config.setWindowedMode(360,720);else config.setWindowedMode(900,600);
        config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
        Method partyTap=CoopNativeScene.class.getDeclaredMethod("partyStatusTap");partyTap.setAccessible(true);
        Field pending=field("pending"),notice=field("notice");
        new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
            final long deadline=System.nanoTime()+60_000_000_000L;
            int phase=0,frames=0,settledFrames=0,start=-1,leader=-1,last=-1,moves=0;
            boolean triedMutual=false;float initialTime;
            @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
            @Override public void render(){
                super.render();
                try{
                    check(System.nanoTime()<deadline,"known-map follow timeout "+phase);
                    if(phase==3){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                    if(!(Game.scene() instanceof CoopNativeScene))return;
                    CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                    if(f==null||f.getBoolean("paused"))return;
                    int a=hero(f,0).getInt("cell"),b=hero(f,1).getInt("cell"),w=f.getInt("width");
                    CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                    if(phase==0){
                        check("EXPLORATION".equals(f.getString("mode")),"safe explicit follow fixture");
                        if(++frames<3)return;
                        start=last=a;leader=b;initialTime=f.getFloat("time");
                        check(distance(a,b,w)==2,"initial detour two grid cells apart");
                        capture(root,"game-D1-follow-"+(blocked?"blocked-":"")+"before-seat-"+slot);
                        marker(root,"follow-start-"+slot,a+" "+b);phase=1;return;
                    }
                    if(phase==1){
                        if(!both(root,"follow-start"))return;
                        if(slot==0){
                            partyTap.invoke(scene);
                            WndOptions menu=window(scene,WndOptions.class);
                            check("跟随队友".equals(menu.agentMinCliOptionButtons()[0].agentMinControlText())&&menu.agentMinSelectOption(0),"explicit native HUD follow");
                        }
                        phase=2;return;
                    }
                    check(b==leader,"follow may not move the leader");
                    if(blocked){
                        JsonValue event=f.get("event");
                        check(a==start&&f.getFloat("time")==initialTime,"unknown path spends no native time or movement");
                        if(!"REJECTED_BOUNDARY".equals(event.getString("type"))||!"FOLLOW".equals(event.getString("kind","")))return;
                        check(!hero(f,0).getBoolean("following"),"authority released unreachable follow");
                        if(slot==0&&!((String)notice.get(scene)).contains("没有已知安全路线"))return;
                        if(++settledFrames<9||client.rttMillis()<0)return;
                        capture(root,"game-D1-follow-blocked-result-seat-"+slot);
                        marker(root,"seat-"+slot+".done",f.getString("stream")+" "+a+" "+b+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis());
                        phase=3;System.out.println("PASS native GL unreachable follow stopped with zero native time/movement, seat "+slot);return;
                    }
                    if(a!=last){moves++;last=a;}
                    boolean following=hero(f,0).getBoolean("following");
                    if(slot==1&&following&&!triedMutual){
                        long seq=f.getLong("lastSequence");float time=f.getFloat("time");
                        if(pending.getLong(scene)>=0)return;
                        partyTap.invoke(scene);check(window(scene,WndOptions.class).agentMinSelectOption(0),"leader tries simultaneous follow via same HUD");
                        check(pending.getLong(scene)<0&&((String)notice.get(scene)).contains("带路")
                                &&f.getLong("lastSequence")==seq&&f.getFloat("time")==time,"mutual follow rejected locally, no action/time");
                        triedMutual=true;marker(root,"follow-mutual-rejected","ok");return;
                    }
                    if(distance(a,b,w)==1){
                        if(slot==0&&following&&pending.getLong(scene)<0){check(scene.send(Kind.CANCEL,-1,0),"manual cancel following");return;}
                        if(following||!java.nio.file.Files.exists(root.resolve("follow-mutual-rejected")))return;
                        check(a!=start&&moves>0,"real native follow reached adjacent");
                        // Capture only after the native HUD and movement
                        // animation have caught up with the committed frame.
                        RenderedTextBlock hint=(RenderedTextBlock)field("mateHint").get(scene);
                        RenderedTextBlock action=(RenderedTextBlock)field("selfAction").get(scene);
                        if(!hint.text().isEmpty()||action.text().contains("跟随")){settledFrames=0;return;}
                        check(!hint.visible&&(!action.text().isEmpty()||!action.visible),
                                "cleared HUD labels are not still rendered");
                        if(++settledFrames<9||client.rttMillis()<0)return;
                        capture(root,"game-D1-follow-arrived-seat-"+slot);
                        marker(root,"seat-"+slot+".done",f.getString("stream")+" "+a+" "+b+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis());
                        phase=3;System.out.println("PASS native GL known-map follow, explicit start/cancel, mutual rejection, stationary leader, seat "+slot+" observed moves="+moves);
                        return;
                    }
                    if(slot==1&&following&&f.getInt("dueSlot")==slot&&pending.getLong(scene)<0
                            &&client.ready()&&client.latest().getLong("revision")==f.getLong("revision")){
                        check(scene.send(Kind.WAIT,-1,0),"leader explicitly chooses each wait");
                    }
                }catch(Throwable e){e.printStackTrace();System.exit(1);}
            }
        },config);
    }
}
