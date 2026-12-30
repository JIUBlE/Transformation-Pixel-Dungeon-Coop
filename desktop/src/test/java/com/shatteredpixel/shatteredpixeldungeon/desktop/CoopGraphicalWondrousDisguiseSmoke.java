package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopDuelistSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.FileUtils;
import com.watabou.utils.RectF;
import java.io.File;
import java.nio.file.*;
import java.util.Map;
import static com.shatteredpixel.shatteredpixeldungeon.desktop.CoopGraphicalSeatSmoke.*;

/** Two independent GL clients: an actual authority Crown transformation
 * changes presentation, not true role, equipment, or other seat. */
public final class CoopGraphicalWondrousDisguiseSmoke {
    static boolean same(Image actual,Image expected){
        if(actual==null||actual.texture!=expected.texture)return false;
        RectF a=actual.frame(),b=expected.frame();
        return Math.abs(a.left-b.left)<.00001f&&Math.abs(a.right-b.right)<.00001f
                &&Math.abs(a.top-b.top)<.00001f&&Math.abs(a.bottom-b.bottom)<.00001f;
    }
    static Image expected(JsonValue row){
        int tier=Math.max(0,Math.min(5,row.getInt("armorTier")));
        String face=row.getString("appearanceClass",null);
        return row.getBoolean("appearanceMagicGirl",false)?HeroSprite.magicGirlAvatar(tier):
                HeroSprite.avatar(HeroClass.valueOf(face==null?row.getString("type"):face),tier,row.getInt("appearanceSkin",0));
    }
    public static void main(String[] args)throws Exception{
        if("authority".equals(args[0])){
            int seat=Integer.parseInt(args[2]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Paths.get(args[1]),"0.3.2fix1",1006);
            try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.DUELIST:HeroClass.WARRIOR,seat==1?HeroClass.DUELIST:HeroClass.WARRIOR);
                CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
                CoopDuelistSmoke.ElementalWondrousIdentitySmoke.fixture(run,seat,"HeroShapeShift");
                System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");server.serve(run);
            }
            return;
        }
        int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]),owner=Integer.parseInt(args[3]);
        Path root=Paths.get(args[2]),profile=root.resolve("profile-"+slot);java.nio.file.Files.createDirectories(profile);
        String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral token");
        String base=profile.toAbsolutePath()+File.separator;
        Game.version="0.3.2fix1";Game.versionCode=1006;
        SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
        FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
        Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
        config.setTitle("Native Wondrous appearance "+slot);config.setWindowedMode(owner==1?360:900,owner==1?720:600);
        config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
        new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
            final long deadline=System.nanoTime()+65_000_000_000L;
            boolean sent,done;int frames=0;
            @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
            @Override public void render(){
                super.render();
                try{
                    check(System.nanoTime()<deadline,"appearance actual GL timeout");
                    if(done){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                    if(!(Game.scene() instanceof CoopNativeScene))return;
                    CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                    if(f==null||f.getBoolean("paused"))return;
                    CoopNativeClient client=(CoopNativeClient)field("client").get(scene);
                    if(!client.ready())return;
                    JsonValue caster=hero(f,owner),other=hero(f,1-owner);
                    check("DUELIST".equals(caster.getString("type"))&&"WARRIOR".equals(other.getString("type")),"actual original actor class retained");
                    if(slot==owner&&!sent&&f.getInt("dueSlot")==owner&&caster.getString("appearanceClass",null)==null){
                        client.submit(CoopActorInputs.Kind.TARGET_ARMOR_ABILITY,caster.getInt("cell")+1,0);sent=true;return;
                    }
                    if(caster.getString("appearanceClass",null)==null)return;
                    HeroClass face=HeroClass.valueOf(caster.getString("appearanceClass"));
                    check(face!=HeroClass.DUELIST&&face!=HeroClass.RATKING&&other.getString("appearanceClass",null)==null,"actual face affects only true caster");
                    Map<?,?> drawn=(Map<?,?>)field("drawn").get(scene);
                    Image changed=(Image)drawn.get(caster.getInt("id")),unchanged=(Image)drawn.get(other.getInt("id"));
                    if(changed==null||unchanged==null)return;
                    Image faceImage=expected(caster),otherImage=expected(other);
                    try{
                        check(same(changed,faceImage)&&same(unchanged,otherImage),"actual rendered map textures/native UV frames reflect appearance only");
                        check(same((Image)field("selfAvatar").get(scene),slot==owner?faceImage:otherImage),"actual self HUD uses authentic appearance/skin");
                    }finally{faceImage.destroy();otherImage.destroy();}
                    if(client.rttMillis()<0||++frames<3)return;
                    check(rendered(),"actual native GL gameplay pixels");
                    capture(root,"game-D1-wondrous-disguise-owner-"+owner+"-seat-"+slot);
                    marker(root,"seat-"+slot+".done",f.getString("stream")+" "+hero(f,0).getInt("cell")+" "+
                            hero(f,1).getInt("cell")+" "+slot+" "+f.getLong("revision")+" "+client.rttMillis());
                    done=true;System.out.println("PASS actual GL Crown disguise map and HUD, true class retained, seat "+slot);
                }catch(Throwable t){t.printStackTrace();System.exit(1);}
            }
        },config);
    }
}
