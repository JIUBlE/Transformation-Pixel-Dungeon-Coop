package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.shatteredpixel.shatteredpixeldungeon.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.CoopResourceBudget;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.*;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Game;
import com.watabou.utils.FileUtils;
import java.io.File;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Test-only, genuine game scene + legacy save flow in separate GL JVMs.
 * No hero position, dungeon state or save data is injected. */
public final class CoopSoloSaveSmoke {
    static void check(boolean ok,String reason){if(!ok)throw new AssertionError(reason);}
    static String snapshot(){
        check(CoopParty.active()==null,"original solo scene never attaches a cooperative party");
        check(CoopResourceBudget.healingCap(5)==5,"original single-player healing cap");
        check(Dungeon.hero.heroClass==HeroClass.WARRIOR&&Dungeon.depth==1&&Dungeon.branch==0,"native first floor solo warrior");
        ArrayList<String> inventory=new ArrayList<>();
        for(Item item:Dungeon.hero.belongings)inventory.add(item.getClass().getName()+":"+item.quantity()+":"+item.level());
        Collections.sort(inventory);
        for(Heap heap:Dungeon.level.heaps.valueList())for(Item item:heap.items)
            for(Item.GenerationSource source:item.generationSources())
                check(!source.id.contains("/coop-extra/"),"solo source must remain unaugmented");
        return Dungeon.seed+" "+Dungeon.hero.pos+" "+Dungeon.hero.HP+" "+Dungeon.hero.STR+" "
                +Dungeon.depth+" "+Arrays.hashCode(Dungeon.level.map)+" "+inventory.toString();
    }
    static int safeStep(){
        Level floor=Dungeon.level;int pos=Dungeon.hero.pos,w=floor.width();
        for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
            if(dx==0&&dy==0)continue;
            int c=pos+dx+dy*w;
            if(!floor.insideMap(c)||!floor.heroFOV[c]||!floor.passable[c]||floor.pit[c]
                    ||Actor.findChar(c)!=null||floor.heaps.get(c)!=null||floor.traps.get(c)!=null)continue;
            int terrain=floor.map[c];
            if(terrain==Terrain.EMPTY||terrain==Terrain.EMPTY_DECO||terrain==Terrain.GRASS)return c;
        }
        throw new AssertionError("no safe native single-player move");
    }
    public static void main(String[] args)throws Exception{
        check(args.length==2&&("write".equals(args[0])||"read".equals(args[0])),"write/read and private temp directory required");
        boolean read="read".equals(args[0]);
        Path root=Paths.get(args[1]).toAbsolutePath(),profile=root.resolve("solo-profile"),receipt=root.resolve("solo-receipt");
        java.nio.file.Files.createDirectories(profile);
        if(read)check(java.nio.file.Files.isRegularFile(receipt),"previous solo save receipt");
        String base=profile.toString()+File.separator;Files.FileType type=Files.FileType.Absolute;
        Game.version="0.3.2fix1";Game.versionCode=1006;
        SPDSettings.set(new Lwjgl3Preferences(new Lwjgl3FileHandle(base+SPDSettings.DEFAULT_PREFS_FILE,type)));
        FileUtils.setDefaultFileProperties(type,base);
        Lwjgl3ApplicationConfiguration cfg=new Lwjgl3ApplicationConfiguration();
        cfg.setTitle("Native solo save smoke "+args[0]);cfg.setWindowedMode(900,600);
        cfg.setPreferencesConfig(base,type);cfg.disableAudio(true);cfg.setForegroundFPS(30);cfg.setInitialVisible(true);
        Field selector=GameScene.class.getDeclaredField("cellSelector");selector.setAccessible(true);
        Field continueButton=InterlevelScene.class.getDeclaredField("btnContinue");continueButton.setAccessible(true);
        final String expected=read?java.nio.file.Files.readString(receipt,StandardCharsets.UTF_8):null;
        final long deadline=System.nanoTime()+110_000_000_000L;
        new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){
            @Override public void updateSystemUI(){}
        }){
            int phase=0,target=-1,frames=0;
            String saved;
            boolean done=false;
            @Override public void create(){
                super.create();
                SPDSettings.intro(false);SPDSettings.challenges(0);SPDSettings.customSeed("123456789");
                GamesInProgress.curSlot=1;
                Game.switchScene(TitleScene.class);
            }
            @Override public void render(){
                super.render();
                try{
                    check(System.nanoTime()<deadline,"native solo smoke timeout in phase "+phase+" scene "+Game.scene());
                    if(done||Game.switchingScene())return;
                    if(phase==0&&Game.scene() instanceof TitleScene){
                        GamesInProgress.curSlot=1;
                        if(read){
                            check(GamesInProgress.check(1)!=null,"legacy slot exists in fresh JVM");
                            InterlevelScene.mode=InterlevelScene.Mode.CONTINUE;Game.switchScene(InterlevelScene.class);
                            phase=2;
                        }else{
                            Game.switchScene(HeroSelectScene.class);phase=1;
                        }
                        return;
                    }
                    if(phase==1&&Game.scene() instanceof HeroSelectScene){
                        ((HeroSelectScene)Game.scene()).selectHeroForNewRun(HeroClass.WARRIOR);
                        SPDSettings.customSeed("123456789");
                        ((HeroSelectScene)Game.scene()).startNewGame();phase=2;return;
                    }
                    if(phase==2&&Game.scene() instanceof InterlevelScene){
                        InterlevelScene loading=(InterlevelScene)Game.scene();
                        check(!loading.agentMinLoadFailed(),"native interlevel load failed");
                        // Original new-run story requires explicit Continue. Use its real
                        // UI button handler rather than changing story/transition state.
                        if(loading.agentMinAwaitingContinue()){
                            Object button=continueButton.get(loading);
                            java.lang.reflect.Method click=button.getClass().getDeclaredMethod("onClick");
                            click.setAccessible(true);click.invoke(button);
                        }
                        return;
                    }
                    if(phase==4&&Game.scene() instanceof TitleScene){
                        check(GamesInProgress.check(1)!=null,"native save accepted before title return");
                        java.nio.file.Files.writeString(receipt,saved,StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);
                        System.out.println("PASS native solo GL start, map input, and save-to-title");
                        done=true;finish();return;
                    }
                    if(!(Game.scene() instanceof GameScene)||!GameScene.agentMinPlayerReady()||GameScene.interfaceBlockingHero())return;
                    if(++frames<3)return;
                    if(phase==2){
                        String actual=snapshot();
                        if(read)check(expected.equals(actual),"native separate-process save content restored");
                        check(CoopGraphicalSeatSmoke.rendered(),"native single-player framebuffer rendered");
                        target=safeStep();
                        ((CellSelector)selector.get(null)).select(target,PointerEvent.LEFT);
                        phase=3;return;
                    }
                    if(phase==3){
                        check(Dungeon.hero.pos==target,"actual native single-player map input moved the hero");
                        saved=snapshot();
                        if(read){
                            java.nio.file.Files.createFile(root.resolve("solo-read-done"));
                            System.out.println("PASS native solo GL cross-process save restore, same seed/map/hero/inventory and continued input");
                            done=true;finish();
                        }else{
                            GameScene.requestSaveAndReturnToTitle();phase=4;
                        }
                    }
                }catch(Throwable failure){failure.printStackTrace(System.err);System.exit(1);}
            }
        },cfg);
        check(java.nio.file.Files.isRegularFile(read?root.resolve("solo-read-done"):receipt),"native solo save smoke completed");
    }
}
