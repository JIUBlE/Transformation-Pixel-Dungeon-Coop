package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.utils.FileUtils;
import java.io.File;
import java.lang.reflect.Method;
import java.nio.file.*;
import static com.shatteredpixel.shatteredpixeldungeon.desktop.CoopGraphicalSeatSmoke.*;

/** Real generated D1 with isolated lethal-damage/position/potion fixture.
 * Actual native rescue commitment via the production HUD handler in two GL JVMs. */
public final class CoopGraphicalRescueSmoke {
    static void authority(Path path,int downSlot,boolean noPotion)throws Exception{
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),path,"0.3.2fix1",1006);
        try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE);
                CoopNativeServer server=new CoopNativeServer(0,System.getenv("TPD_NATIVE_SLOT0_TOKEN"),System.getenv("TPD_NATIVE_SLOT1_TOKEN"))){
            Hero down=run.party.heroes()[downSlot],alive=run.party.heroes()[1-downSlot];
            Mob enemy=run.floor.mobs.iterator().next();
            for(Mob mob:run.floor.mobs.toArray(new Mob[0]))if(mob.alignment==Char.Alignment.ENEMY)mob.destroyWithoutRewards();
            if(!run.floor.adjacent(down.pos,alive.pos)){
                int c=-1;for(int i=0;i<run.floor.length();i++)if(run.floor.insideMap(i)&&run.floor.adjacent(down.pos,i)
                        &&run.floor.passable[i]&&!run.floor.pit[i]&&run.floor.traps.get(i)==null&&Actor.findChar(i)==null){c=i;break;}
                check(c>=0,"adjacent native rescue fixture");alive.pos=c;
            }
            if(!noPotion){
                PotionOfHealing potion=new PotionOfHealing();potion.identify(false);
                check(potion.collect(alive.belongings.backpack),"owned native potion fixture");
            }
            run.party.refreshVision();
            Actor.addDelayed(new Actor(){
                {actPriority=VFX_PRIO;}
                @Override protected boolean act(){down.damage(200,enemy,DamageTag.PHYSICAL);Actor.remove(this);return true;}
            },0);
            System.out.println("native authority listening on 127.0.0.1:"+server.port()+" (loopback plaintext)");
            server.serve(run);
        }
    }
    static int healing(JsonValue f){
        int n=0;for(JsonValue i:f.get("inventory"))if("PotionOfHealing".equals(i.getString("knownType","")))n+=i.getInt("quantity");return n;
    }
    public static void main(String[] args)throws Exception{
        if("authority".equals(args[0])){authority(Paths.get(args[1]),Integer.parseInt(args[2]),"no-potion".equals(args[3]));return;}
        int port=Integer.parseInt(args[0]),slot=Integer.parseInt(args[1]),downSlot=Integer.parseInt(args[3]);
        boolean noPotion="no-potion".equals(args[4]),survivor=slot!=downSlot;Path root=Paths.get(args[2]);
        Path profile=root.resolve("profile-"+slot);java.nio.file.Files.createDirectories(profile);
        String token=System.getenv("TPD_GRAPHICAL_TEST_TOKEN");check(token!=null&&token.matches("[0-9a-f]{64}"),"ephemeral token");
        String base=profile.toAbsolutePath()+File.separator;
        Game.version="0.3.2fix1";Game.versionCode=1006;
        SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,Files.FileType.Absolute)));
        FileUtils.setDefaultFileProperties(Files.FileType.Absolute,base);
        Lwjgl3ApplicationConfiguration config=new Lwjgl3ApplicationConfiguration();
        config.setTitle("Coop native rescue seat "+slot);
        if("1".equals(System.getenv("TPD_GRAPHICAL_PORTRAIT")))config.setWindowedMode(360,720);else config.setWindowedMode(900,600);
        config.setPreferencesConfig(base,Files.FileType.Absolute);config.disableAudio(true);config.setForegroundFPS(30);
        Method tap=CoopNativeScene.class.getDeclaredMethod("partyStatusTap");tap.setAccessible(true);
        new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){@Override public void updateSystemUI(){}}){
            final long deadline=System.nanoTime()+50_000_000_000L;
            int phase=0,frames=0,stock;float time;long sequence;
            @Override public void create(){super.create();CoopNativeScene.connect("127.0.0.1",port,"",slot,token);}
            @Override public void render(){
                super.render();
                try{
                    check(System.nanoTime()<deadline,"rescue HUD timeout at "+phase);
                    if(phase==3){if(java.nio.file.Files.exists(root.resolve("stop")))com.badlogic.gdx.Gdx.app.exit();return;}
                    if(!(Game.scene() instanceof CoopNativeScene))return;
                    CoopNativeScene scene=(CoopNativeScene)Game.scene();JsonValue f=scene.frame();
                    if(f==null||f.getBoolean("paused"))return;
                    JsonValue down=hero(f,downSlot);
                    if(phase==0){
                        if(!"DOWNED".equals(down.getString("life"))||f.getInt("dueSlot")!=1-downSlot)return;
                        if(++frames<3)return;
                        stock=healing(f);time=f.getFloat("time");sequence=f.getLong("lastSequence");
                        check(stock==(survivor&&!noPotion?1:0),"private known healing stock");
                        if(survivor){
                            RenderedTextBlock label=(RenderedTextBlock)field("heroes").get(scene),hint=(RenderedTextBlock)field("mateHint").get(scene);
                            check(label.text().contains("队友倒地")&&hint.text().equals(noPotion?"缺已鉴定治疗药剂":"点此救援"),"live HUD countdown and exact native rescue reason");
                            tap.invoke(scene);
                            if(noPotion)window(scene,WndMessage.class);
                            else window(scene,WndOptions.class);
                        }
                        capture(root,"game-D1-"+(noPotion?"rescue-blocked":"rescue-hud")+"-seat-"+slot);
                        marker(root,"rescue-ready-"+slot,"ready");phase=1;frames=0;return;
                    }
                    if(phase==1){
                        if(!both(root,"rescue-ready"))return;
                        check("DOWNED".equals(down.getString("life"))&&time==f.getFloat("time")&&sequence==f.getLong("lastSequence"),
                                "viewing rescue status costs no time or action");
                        if(++frames<3)return;
                        if(!java.nio.file.Files.exists(root.resolve("rescue-inspected-"+slot)))marker(root,"rescue-inspected-"+slot,"inspected");
                        // The downed seat must finish its no-spend assertion before
                        // the survivor can execute the real rescue.
                        if(survivor&&!both(root,"rescue-inspected"))return;
                        if(noPotion){
                            if(survivor){capture(root,"game-D1-rescue-reason-seat-"+slot);window(scene,WndMessage.class).hide();}
                        }else if(survivor){
                            capture(root,"game-D1-rescue-confirm-seat-"+slot);
                            WndOptions option=window(scene,WndOptions.class);
                            check("救援".equals(option.agentMinCliOptionButtons()[0].agentMinControlText())&&option.agentMinSelectOption(0),"actual rescue confirm action");
                        }
                        phase=2;frames=0;return;
                    }
                    if(!noPotion){
                        if(!"ACTIVE".equals(down.getString("life"))||f.getInt("dueSlot")<0)return;
                        check(down.getInt("hp")>0&&healing(f)==stock-(survivor?1:0),"both see native revival, exact one known potion consumed on survivor only");
                    }else check("DOWNED".equals(down.getString("life"))&&healing(f)==stock
                            &&time==f.getFloat("time")&&sequence==f.getLong("lastSequence"),"blocked popup is read-only");
                    CoopNativeClient c=(CoopNativeClient)field("client").get(scene);
                    if(c.rttMillis()<0||++frames<3)return;
                    capture(root,"game-D1-"+(noPotion?"rescue-no-spend":"rescue-revived")+"-seat-"+slot);
                    marker(root,"seat-"+slot+".done",f.getString("stream")+" "+hero(f,0).getInt("cell")+" "+hero(f,1).getInt("cell")+" "+slot+" "+f.getLong("revision")+" "+c.rttMillis());
                    phase=3;System.out.println("PASS native GL rescue HUD "+(noPotion?"blocked reason and unchanged time":"real exact potion and revived teammate")+" seat "+slot);
                }catch(Throwable e){e.printStackTrace();System.exit(1);}
            }
        },config);
    }
}
