package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopCombatStats.Totals;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.AUTO_PATH_CAUTION_MASK;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol.ETERNAL_FIRE_HEAT;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.HealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.noosa.ui.Component;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCoopCombatStats;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCoopNativeItems;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.*;
import com.watabou.utils.PointF;
import java.util.Arrays;
import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Native server projection, not a second dungeon simulation. All actions go to authority. */
public final class CoopNativeScene extends PixelScene {
    private static final int TILE=16;
    private int mapTop,toolbarHeight;
    private static Session incoming;
    private static final class Session{
        final String host,pin,token; final int port,slot;
        Session(String h,int p,String f,int s,String t){host=h;port=p;pin=f;slot=s;token=t;}
        CoopNativeClient open(){return new CoopNativeClient(host,port,pin,slot,token);}
    }
    public static void connect(String host,int port,String pin,int slot,String token){
        incoming=new Session(host,port,pin,slot,token);
        ShatteredPixelDungeon.switchNoFade(CoopNativeScene.class);
    }
    private Session session;
    private CoopNativeClient client;
    private JsonValue shown;
    private Group map;
    private RenderedTextBlock header,heroes,mateHint,status,latency,bossStatus;
    private Image selfAvatar, selfHP, selfShield, selfXP;
    private ColorBlock selfHunger;
    private RenderedTextBlock selfLevel,selfHealthText,selfAction;
    private Group selfBuffs;
    private String lastAvatar="",lastBuffs="";
    private final Map<Integer,BuffBadge> buffBadges=new HashMap<>();
    private static final class BuffBadge {
        final BuffIcon image;final ColorBlock shade;
        BuffBadge(int icon,int n,Group group){
            image=new BuffIcon(icon,false);image.x=31+(n%6)*8;image.y=15+(n/6)*8;group.add(image);
            shade=new ColorBlock(7,1,0xA0000000);shade.x=image.x;shade.y=image.y;shade.visible=false;group.add(shade);
        }
        void refresh(JsonValue row){
            image.resetColor();
            if(row!=null)image.hardlight(row.getFloat("red"),row.getFloat("green"),row.getFloat("blue"));
            float fade=row==null?0:row.getFloat("fade");
            shade.visible=fade>0;shade.size(7,Math.max(0.01f,7*fade));
            shade.y=image.y+7-7*fade;
        }
    }
    private final CoopTool[] quickTools=new CoopTool[6];
    private ChampionSwapTag championTag;
    private final Map<Integer,HeadHealth> headHealth=new HashMap<>();
    private static final class HeadHealth {
        final HealthBar bar; final Image sprite;
        HeadHealth(HealthBar bar,Image sprite){this.bar=bar;this.sprite=sprite;}
        void position(int mapTop,int mapBottom){
            float y=sprite.y-2;
            bar.visible=y>=mapTop&&y<mapBottom;
            bar.setRect(sprite.x+sprite.width()/6f,y,sprite.width()*4f/6f,1);
        }
    }
    private int left,top,cols,rows,originX,originY,goal=-1;
    private GroundPickup groundGoal;
    private ContextApproach contextGoal;
    /** An exact, player-visible item chosen by one map tap. No operation is
     * inferred from a newly exposed or replaced object after walking. */
    static final class GroundPickup {
        final int cell,handle;
        final Kind kind;
        final String stream;
        final long generation,epoch;
        private GroundPickup(JsonValue frame,int cell,Kind kind,int handle){
            this.cell=cell;this.kind=kind;this.handle=handle;
            stream=frame.getString("stream");generation=frame.getLong("floorGeneration");epoch=frame.getLong("inputEpoch");
        }
        static GroundPickup select(JsonValue frame,int slot,int cell){
            if(frame==null||slot<0||slot>1||cell<0||cell>=frame.getString("renderFov").length()
                    ||frame.getString("renderFov").charAt(cell)!='1'||frame.getString("personalFov").charAt(cell)!='1')return null;
            for(JsonValue heap:frame.get("heaps"))if(heap.getInt("cell")==cell&&"HEAP".equals(heap.getString("type"))){
                int handle=heap.getInt("ashHandle",-1);
                if(handle>0)return new GroundPickup(frame,cell,Kind.PICKUP_ASH,handle);
                handle=heap.getInt("goldHandle",-1);
                if(handle>0)return new GroundPickup(frame,cell,Kind.PICKUP_GOLD,handle);
                handle=heap.getInt("keyHandle",-1);
                if(handle>0)return new GroundPickup(frame,cell,Kind.PICKUP_KEY,handle);
                handle=heap.getInt("energyHandle",-1);
                if(handle>0)return new GroundPickup(frame,cell,Kind.PICKUP_ENERGY,handle);
                handle=heap.getInt("itemHandle",-1);
                if(handle>0&&(heap.getInt("pickupSlotMask",0)&(1<<slot))!=0)
                    return new GroundPickup(frame,cell,Kind.PICKUP_ITEM,handle);
                return null;
            }
            return null;
        }
        boolean matches(JsonValue frame,int slot){
            if(frame==null||!stream.equals(frame.getString("stream"))||generation!=frame.getLong("floorGeneration")
                    ||epoch!=frame.getLong("inputEpoch"))return false;
            GroundPickup current=select(frame,slot,cell);
            return current!=null&&kind==current.kind&&handle==current.handle;
        }
    }
    /** Local route intent, pinned to the clicked visible object or terrain.
     * A staircase is approached, never voted on automatically. */
    static final class ContextApproach {
        enum Type { CHEST, LOCK, STAIR }
        final Type type;final int cell,identity;final String stream,containerType;
        final long generation,epoch;
        private ContextApproach(JsonValue frame,Type type,int cell,int identity,String containerType){
            this.type=type;this.cell=cell;this.identity=identity;this.containerType=containerType;
            stream=frame.getString("stream");generation=frame.getLong("floorGeneration");epoch=frame.getLong("inputEpoch");
        }
        static ContextApproach select(JsonValue frame,int cell){
            if(frame==null||cell<0||cell>=frame.get("terrain").size)return null;
            int tile=frame.get("terrain").getInt(cell);
            if(visibleToSelf(frame,cell)){
                if(lock(tile))return new ContextApproach(frame,Type.LOCK,cell,tile,"");
                for(JsonValue heap:frame.get("heaps"))if(heap.getInt("cell")==cell&&container(heap)){
                    int handle=heap.getInt("containerHandle",-1);
                    if(handle>0)return new ContextApproach(frame,Type.CHEST,cell,handle,heap.getString("type"));
                }
            }
            return stairAt(frame,cell);
        }
        static ContextApproach stairAt(JsonValue frame,int cell){
            if(frame==null||cell<0||cell>=frame.get("terrain").size)return null;
            int tile=frame.get("terrain").getInt(cell);
            if(frame.getInt("miningStairCell",-1)==cell)
                return frame.getInt("miningTransitionCell",-1)==cell?new ContextApproach(frame,Type.STAIR,cell,tile,"mine"):null;
            return stair(tile)?new ContextApproach(frame,Type.STAIR,cell,tile,""):null;
        }
        boolean matches(JsonValue frame){
            if(frame==null||!stream.equals(frame.getString("stream"))||generation!=frame.getLong("floorGeneration")
                    ||epoch!=frame.getLong("inputEpoch"))return false;
            ContextApproach current=type==Type.STAIR?stairAt(frame,cell):select(frame,cell);
            return current!=null&&current.type==type&&current.identity==identity&&containerType.equals(current.containerType);
        }
        boolean hasKey(JsonValue frame){
            if(type==Type.CHEST){
                if("LOCKED_CHEST".equals(containerType))return frame.getInt("goldenKeys")>0;
                if("CRYSTAL_CHEST".equals(containerType))return frame.getInt("crystalKeys")>0;
            }else if(type==Type.LOCK){
                if(identity==Terrain.HERO_LKD_DR)return true;
                if(identity==Terrain.LOCKED_DOOR)return frame.getInt("ironKeys")>0;
                if(identity==Terrain.CRYSTAL_DOOR)return frame.getInt("crystalKeys")>0;
                if(identity==Terrain.LOCKED_EXIT)return frame.getInt("wornKeys")>0;
                return false;
            }
            return true;
        }
        String label(){return type==Type.CHEST?"前往开箱":type==Type.LOCK?"前往解锁":"前往楼梯";}
    }
    private static boolean visibleToSelf(JsonValue frame,int cell){
        return frame.getString("personalFov").charAt(cell)=='1'&&frame.getString("renderFov").charAt(cell)=='1';
    }
    private void clearPath(){goal=-1;groundGoal=null;contextGoal=null;}
    private long pending=-1;
    private int lastReadToken,lastAnkhToken;
    private WndOptions ankhSelectionWindow;
    private int lastDivinationSerial;
    private WndOptions readSelectionWindow;
    private Kind pendingKind;
    private boolean disconnected;
    private String notice="";
    private int zapHandle=-1;
    private String zapAim="ENEMY";
    private Kind aimedKind=Kind.ZAP_WAND;
    private long zapGeneration=-1;
    private String atlasName;
    private TextureFilm atlas;
    private final Map<Integer,Motion> motions=new HashMap<>();
    private final Map<Integer,Image> drawn=new HashMap<>();
    private final Map<Integer,Image> disarmDrawn=new HashMap<>();
    private final java.util.ArrayList<ZapFlash> zapFlashes=new java.util.ArrayList<>();
    private static final class ZapFlash {
        final int from,target,color;
        final long generation;
        float elapsed;
        ColorBlock visual;
        ZapFlash(int from,int target,long generation,int color){this.from=from;this.target=target;this.generation=generation;this.color=color;}
    }
    private static final class Motion {
        final int from,to; final float duration; final boolean leap; float elapsed;
        Motion(int from,int to){this(from,to,.10f);}
        Motion(int from,int to,float duration){this(from,to,duration,false);}
        Motion(int from,int to,float duration,boolean leap){this.from=from;this.to=to;this.duration=duration;this.leap=leap;}
    }
    @Override public void create(){
        super.create();
        session=incoming;incoming=null;
        if(session==null){ShatteredPixelDungeon.switchNoFade(TitleScene.class);return;}
        try{client=session.open();}catch(RuntimeException e){disconnected=true;notice="连接配置无效";}
        int w=uiCamera.width,h=uiCamera.height;
        boolean compact=w<190;
        mapTop=compact?70:52;
        toolbarHeight=w>=220?28:52;
        ColorBlock hudBack=new ColorBlock(w,mapTop,0xFF121414);hudBack.camera=uiCamera;add(hudBack);
        ColorBlock hudEdge=new ColorBlock(w,1,0xFF56584C);hudEdge.y=mapTop-1;hudEdge.camera=uiCamera;add(hudEdge);
        createSelfStatus();
        int infoLeft=86;
        header=label(infoLeft,compact?9:2,Math.max(10,w-infoLeft-(compact?0:28)),compact?6:7,0xE9D492);
        latency=label(w-28,2,28,6,0xA5CB98);
        heroes=label(infoLeft,compact?25:13,w-infoLeft,6,0xD8E8D7);
        mateHint=label(infoLeft,compact?33:22,w-infoLeft,6,0xD8E8D7);
        PointerArea partyHud=new PointerArea(infoLeft,compact?25:13,w-infoLeft,compact?14:17){
            @Override protected void onClick(PointerEvent event){partyStatusTap();}
        };partyHud.camera=uiCamera;add(partyHud);
        status=label(2,compact?49:39,w-4,6,0xE0C59A);
        bossStatus=label(2,compact?60:45,w-4,6,0xE8A2A0);
        cols=Math.max(1,w/TILE);rows=Math.max(1,(h-mapTop-toolbarHeight)/TILE);
        originX=(w-cols*TILE)/2;originY=mapTop;
        map=new Group();map.camera=uiCamera;add(map);
        PointerArea area=new PointerArea(originX,originY,cols*TILE,rows*TILE){
            @Override protected void onClick(PointerEvent event){
                PointF p=uiCamera.screenToCamera((int)event.current.x,(int)event.current.y);
                int x=(int)Math.floor((p.x-originX)/TILE),y=(int)Math.floor((p.y-originY)/TILE);
                if(shown!=null&&x>=0&&x<cols&&y>=0&&y<rows){
                    int xx=left+x,yy=top+y;
                    if(xx>=0&&yy>=0&&xx<shown.getInt("width")&&yy<shown.getInt("height"))tap(xx+yy*shown.getInt("width"));
                }
            }
        };
        area.camera=uiCamera;add(area);
        int y=h-toolbarHeight;
        ColorBlock toolbarBack=new ColorBlock(w,toolbarHeight,0xFF151916);
        toolbarBack.y=y;toolbarBack.camera=uiCamera;add(toolbarBack);
        ColorBlock toolbarEdge=new ColorBlock(w,1,0xFF777969);toolbarEdge.y=y;toolbarEdge.camera=uiCamera;add(toolbarEdge);
        boolean split=toolbarHeight>28;
        int mainX=split?(w-84)/2:(w-216)/2,quickX=split?(w-132)/2:mainX+40;
        int mainY=split?y+26:y+1,quickY=split?y+1:y+2;
        CoopTool wait=new CoopTool("等待",24,20,176){
            private boolean holding;
            @Override protected boolean onLongClick(){
                holding=send(Kind.STANDBY_ON,-1,0);
                if(holding)clickReady=false;
                // Keep the physical pointer until release ends this seat's standby.
                return false;
            }
            @Override protected void onPointerUp(){super.onPointerUp();if(holding){holding=false;send(Kind.STANDBY_OFF,-1,0);}}
            @Override protected void onClick(){send(Kind.WAIT,-1,0);}
        };
        placeTool(wait,mainX,mainY,20,26);
        placeTool(new CoopTool("搜索",44,20,192){@Override protected void onClick(){send(Kind.SEARCH,-1,0);}},mainX+20,mainY,20,26);
        for(int i=0;i<quickTools.length;i++){
            final int slot=i;
            CoopTool tool=new CoopTool("快捷栏 "+(i+1),64,22,-1){
                @Override protected void onClick(){useQuickSlot(slot);}
                @Override protected boolean onLongClick(){assignQuickSlot(slot,0);return true;}
            };
            quickTools[i]=tool;
            placeTool(tool,quickX+i*22,quickY,22,24);
        }
        int right=split?mainX+40:quickX+132;
        placeTool(new CoopTool("背包",0,24,160){@Override protected void onClick(){itemMenu("inventory");}},right,mainY,24,26);
        CoopTool more=new CoopTool("更多",44,20,-1){@Override protected void onClick(){moreMenu();}};
        more.setIcon(Icons.PREFS.get());
        placeTool(more,right+24,mainY,20,26);
        int[] swapBounds=championSwapBounds(w,h,mapTop,toolbarHeight,
                com.shatteredpixel.shatteredpixeldungeon.SPDSettings.flipTags());
        if(swapBounds!=null){
            championTag=new ChampionSwapTag();
            championTag.camera=uiCamera;
            championTag.setRect(swapBounds[0],swapBounds[1],swapBounds[2],swapBounds[3]);
            championTag.flip(com.shatteredpixel.shatteredpixeldungeon.SPDSettings.flipTags());
            add(championTag);championTag.givePointerPriority();
        }
        refreshHeader();
    }
    /** Exact private equipment selection for the original one-touch action.
     * A key or pointer held across a changed slot, epoch, stream or floor
     * never silently swaps a replacement weapon. */
    public static final class ChampionSwapPlan{
        public final int primary,secondary;
        final int primaryImage,secondaryImage,slot;
        final String stream;
        final long generation,epoch;
        private ChampionSwapPlan(JsonValue frame,int slot,int primary,int secondary,int pi,int si){
            this.slot=slot;this.primary=primary;this.secondary=secondary;primaryImage=pi;secondaryImage=si;
            stream=frame.getString("stream");generation=frame.getLong("floorGeneration");epoch=frame.getLong("inputEpoch");
        }
        public static ChampionSwapPlan select(JsonValue f,int slot){
            if(f==null||slot<0||slot>1||f.getInt("slot",-1)!=slot||!"CHAMPION".equals(f.getString("subclass",""))
                    ||f.getBoolean("spectator",false)||f.getBoolean("partyWon",false)||f.getBoolean("partyFailed",false))return null;
            JsonValue self=player(f,slot);
            if(self==null||!"ACTIVE".equals(self.getString("life","")))return null;
            if(self.has("buffs"))for(JsonValue buff:self.get("buffs"))
                if("timeStasis".equals(buff.asString()))return null;
            int main=0,off=0,mainImage=-1,offImage=-1;
            for(JsonValue row:f.get("inventory")){
                int equipped=row.getInt("equippedSlot",0);
                if(equipped!=1&&equipped!=2)continue;
                int handle=row.getInt("handle",-1),image=row.getInt("image",-1);
                if(handle<=0||image<0||!row.getBoolean("equipped",false)||!row.getBoolean("championSwapAllowed",false))return null;
                if(equipped==1){if(main!=0)return null;main=handle;mainImage=image;}
                else{if(off!=0)return null;off=handle;offImage=image;}
            }
            if(main==off)return null; // empty pair or repeated private identity
            return new ChampionSwapPlan(f,slot,main,off,mainImage,offImage);
        }
        public boolean matches(JsonValue f,int slot){
            ChampionSwapPlan next=select(f,slot);
            return next!=null&&this.slot==slot&&stream.equals(next.stream)&&generation==next.generation&&epoch==next.epoch
                    &&primary==next.primary&&secondary==next.secondary;
        }
        public boolean canSubmit(JsonValue f,int slot){
            return matches(f,slot)&&!f.getBoolean("paused",false)&&f.getInt("dueSlot",-1)==slot
                    &&f.getInt("pendingScrollToken",0)==0;
        }
    }
    static int[] championSwapBounds(int width,int height,int mapTop,int toolbarHeight,boolean left){
        int size=com.shatteredpixel.shatteredpixeldungeon.ui.Tag.SIZE,bottom=height-toolbarHeight;
        return width<size||bottom-mapTop<size?null:new int[]{left?0:width-size,bottom-size,size,size};
    }
    /** Native ActionIndicator appearance and key binding without its
     * single-player global Action, hero state or local equipment mutation. */
    private final class ChampionSwapTag extends com.shatteredpixel.shatteredpixeldungeon.ui.Tag{
        private Image main,off;
        private ChampionSwapPlan plan,pressed;
        private int mainImage=Integer.MIN_VALUE,offImage=Integer.MIN_VALUE;
        private boolean usable;
        ChampionSwapTag(){
            super(0x5500BB);setColor(0x5500BB);visible=active=false;hotArea.active=false;
        }
        @Override public com.watabou.input.GameAction keyAction(){
            return usable?com.shatteredpixel.shatteredpixeldungeon.SPDAction.TAG_ACTION:null;
        }
        @Override protected String hoverText(){
            return Messages.titleCase(Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon.class,"swap"));
        }
        private Image weaponIcon(int image){
            return image<0?new com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon(
                    com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon.WEAPON_SWAP):new ItemSprite(image,null);
        }
        void refresh(JsonValue frame){
            plan=ChampionSwapPlan.select(frame,session.slot);
            visible=active=plan!=null&&!disconnected;hotArea.active=visible;
            usable=visible&&pending<0&&client!=null&&client.ready()&&plan.canSubmit(frame,session.slot);
            if(!usable&&pressedButton==this){pressedButton=null;pressed=null;clickReady=false;hotArea.reset();}
            if(!visible){
                pressed=null;hotArea.reset();killTooltip();return;
            }
            if(mainImage!=plan.primaryImage||offImage!=plan.secondaryImage){
                if(main!=null){erase(main);main.destroy();}
                if(off!=null){erase(off);off.destroy();}
                mainImage=plan.primaryImage;offImage=plan.secondaryImage;
                main=weaponIcon(mainImage);main.width+=4;add(main);
                off=weaponIcon(offImage);off.scale.set(PixelScene.align(.51f));off.brightness(.6f);add(off);
                layout();
            }
            main.alpha(usable?1f:.5f);off.alpha(usable?1f:.5f);
        }
        @Override protected void layout(){
            super.layout();
            if(main!=null){
                main.x=flipped?x+width-(SIZE+main.width())/2f-1:x+(SIZE-main.width())/2f+1;
                main.y=y+(height-main.height())/2f;PixelScene.align(main);
                if(off!=null){
                    off.x=main.center().x+8-off.width();off.y=main.center().y+8-off.height();
                    PixelScene.align(off);
                }
            }
        }
        @Override protected void onPointerDown(){pressed=usable?plan:null;}
        @Override protected void onClick(){
            ChampionSwapPlan request=pressed;pressed=null;
            if(request!=null&&usable&&pending<0&&request.canSubmit(shown,session.slot))
                send(Kind.CHAMPION_SWAP,request.primary,request.secondary);
        }
    }
    private RenderedTextBlock label(float x,float y,int width,int size,int color){
        RenderedTextBlock t=renderTextBlock("",size);t.maxWidth(width);t.hardlight(color);t.setPos(x,y);t.camera=uiCamera;add(t);return t;
    }
    /** RenderedTextBlock.text("") retains its previous glyph children in the
     * base engine. Hide empty transient HUD blocks and only rebuild on change. */
    private static void hudText(RenderedTextBlock label,String value){
        boolean present=value!=null&&!value.isEmpty();
        label.visible=present;
        if(!java.util.Objects.equals(label.text(),value))label.text(value);
    }
    /** A native toolbar skin, without single-player Toolbar/QuickSlotButton globals. */
    private static class CoopTool extends RedButton{
        private final String id;
        private final Image base;
        private Image contents;
        private RenderedTextBlock count;
        private String signature="";
        CoopTool(String id,int frameX,int w,int iconX){
            super("",7);this.id=id;
            bg.visible=false;
            base=new Image(Assets.Interfaces.toolbar(),frameX,0,w,w==22?24:26);
            add(base);
            if(iconX>=0)setIcon(new Image(Assets.Interfaces.toolbar(),iconX,0,16,16));
        }
        @Override public String text(){return id;}
        @Override protected String hoverText(){return id;}
        @Override protected void layout(){
            super.layout();
            if(base==null)return;
            base.x=x;base.y=y;
            if(contents!=null){contents.x=x+(width()-contents.width())/2;contents.y=y+(height()-contents.height())/2;}
            if(count!=null)count.setPos(x+width()-count.width()-2,y+height()-count.height()-1);
        }
        void setIcon(Image img){
            if(contents!=null){erase(contents);contents.destroy();}
            contents=img;if(img!=null)add(img);layout();
        }
        void item(JsonValue item){
            String next=item==null?"":item.getInt("image")+":"+item.getInt("quantity")+":"+item.getInt("capeCharge",-1)+":"+item.getInt("hourglassCharge",-1)+":"+item.getInt("hourglassMaxCharge",-1)+":"+item.getInt("hornCharge",-1)+":"+item.getInt("hornMaxCharge",-1)+":"+item.getInt("chainsCharge",-1)+":"+item.getInt("chainsSoftCap",-1)+":"+item.getInt("talismanCharge",-1)+":"+item.getInt("armbandCharge",-1)+":"+item.getInt("armbandMaxCharge",-1)+":"+item.getInt("eyeCharge",-1)+":"+item.getInt("beaconCharge",-1)+":"+item.getInt("beaconCap",-1)+":"+item.getInt("keyCharge",-1)+":"+item.getInt("keyCap",-1)+":"+item.getInt("shurikenCharge",-1)+":"+item.getInt("sprayCharge",-1)+":"+item.getInt("sprayCap",-1)+":"+item.getInt("ritualRemaining",-1)+":"+item.getBoolean("sprayConcentrated",false);
            if(signature.equals(next))return;
            signature=next;setIcon(item==null?null:new ItemSprite(item.getInt("image"),item.getBoolean("sprayConcentrated",false)
                    ?com.shatteredpixel.shatteredpixeldungeon.items.weapon.SprayGun.coopConcentratedGlow():null));
            if(count!=null){erase(count);count.destroy();count=null;}
            if(item!=null&&(item.getInt("quantity")>1||item.getInt("capeCharge",-1)>=0||item.getInt("hourglassCharge",-1)>=0||item.getInt("hornCharge",-1)>=0||item.getInt("chainsCharge",-1)>=0||item.getInt("talismanCharge",-1)>=0||item.getInt("armbandCharge",-1)>=0||item.getInt("eyeCharge",-1)>=0||item.getInt("beaconCharge",-1)>=0||item.getInt("keyCharge",-1)>=0||item.getInt("shurikenCharge",-1)>=0||item.getInt("sprayCharge",-1)>=0||item.getInt("ritualRemaining",-1)>=0)){
                count=renderTextBlock(item.getInt("ritualRemaining",-1)>=0?(13-item.getInt("ritualRemaining"))+"/13":item.getInt("sprayCharge",-1)>=0?item.getInt("sprayCharge")+"/"+item.getInt("sprayCap"):item.getInt("shurikenCharge",-1)>=0?Integer.toString(item.getInt("shurikenCharge")):item.getInt("keyCharge",-1)>=0?item.getInt("keyCharge")+"/"+item.getInt("keyCap"):item.getInt("beaconCharge",-1)>=0?item.getInt("beaconCharge")+"/"+item.getInt("beaconCap"):item.getInt("eyeCharge",-1)>=0?item.getInt("eyeCharge")+"%":item.getInt("armbandCharge",-1)>=0?item.getInt("armbandCharge")+"/"+item.getInt("armbandMaxCharge"):item.getInt("talismanCharge",-1)>=0?item.getInt("talismanCharge")+"%":item.getInt("chainsCharge",-1)>=0?item.getInt("chainsCharge")+"/"+item.getInt("chainsSoftCap"):item.getInt("hornCharge",-1)>=0?item.getInt("hornCharge")+"/"+item.getInt("hornMaxCharge"):item.getInt("hourglassCharge",-1)>=0?item.getInt("hourglassCharge")+"/"+item.getInt("hourglassMaxCharge"):item.getInt("capeCharge",-1)>=0?item.getInt("capeCharge")+"%":Integer.toString(item.getInt("quantity")),6);
                count.hardlight(0xFFFFFF);add(count);layout();
            }
        }
        @Override protected void onPointerDown(){super.onPointerDown();base.brightness(1.4f);}
        @Override protected void onPointerUp(){super.onPointerUp();base.resetColor();}
    }
    private void placeTool(CoopTool b,int x,int y,int w,int h){b.camera=uiCamera;b.setRect(x,y,w,h);add(b);}
    private void createSelfStatus(){
        String asset=Assets.Interfaces.status();
        NinePatch pane=new NinePatch(asset,0,0,82,38,32,0,5,0);pane.camera=uiCamera;add(pane);
        selfAvatar=new Image();selfAvatar.visible=false;selfAvatar.camera=uiCamera;add(selfAvatar);
        selfShield=new Image(asset,0,44,50,4);selfShield.x=30;selfShield.y=2;selfShield.camera=uiCamera;add(selfShield);
        selfHP=new Image(asset,0,40,50,4);selfHP.x=30;selfHP.y=2;selfHP.camera=uiCamera;add(selfHP);
        selfShield.scale.x=selfHP.scale.x=0;
        selfHealthText=label(31,7,49,6,0xE8E8DC);
        selfXP=new Image(asset,0,48,17,4);selfXP.x=2;selfXP.y=30;selfXP.scale.x=0;selfXP.camera=uiCamera;add(selfXP);
        selfLevel=label(20,29,13,6,0xFFFFAA);
        ColorBlock hungerBack=new ColorBlock(42,2,0xFF393327);hungerBack.x=34;hungerBack.y=31;hungerBack.camera=uiCamera;add(hungerBack);
        selfHunger=new ColorBlock(42,2,0xFFD6A451);selfHunger.x=34;selfHunger.y=31;selfHunger.camera=uiCamera;add(selfHunger);
        selfBuffs=new Group();selfBuffs.camera=uiCamera;add(selfBuffs);
        selfAction=uiCamera.width<190?label(2,39,uiCamera.width-4,6,0xE5BD8C):label(86,30,Math.max(10,uiCamera.width-86),6,0xE5BD8C);
        PointerArea portrait=new PointerArea(0,0,82,38){
            @Override protected void onClick(PointerEvent event){
                PointF p=uiCamera.screenToCamera((int)event.current.x,(int)event.current.y);statusTap(p.x,p.y);
            }
        };portrait.camera=uiCamera;add(portrait);
    }
    static int buffIconAt(JsonValue icons,float x,float y){
        if(icons==null||!Float.isFinite(x)||!Float.isFinite(y)||x<31||x>=79||y<15||y>=31)return -1;
        int n=(int)((x-31)/8)+6*(int)((y-15)/8);
        return n<icons.size&&n<12?icons.getInt(n):-1;
    }
    private void statusTap(float x,float y){
        if(shown==null)return;
        int icon=buffIconAt(shown.get("selfBuffIcons"),x,y);
        if(icon==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.REASON){
            for(JsonValue row:shown.get("inventory"))if(row.getBoolean("ritualStabAllowed",false)){ritualMenu(row.getInt("handle"));return;}
        }
        if(icon==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.PREPARATION&&hasPreparation()){
            addToFront(new WndOptions(com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Preparation.class,"action_name"),"选择刺杀目标或查看本人的蓄力详情。","刺杀","状态详情"){
                @Override protected void onSelect(int i){if(i==0)beginPreparationAim();else showBuffDetails(icon);}
            });return;
        }
        if(icon==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.DARK_HOOK&&darkHookReady()){
            showDarkHookAction();return;
        }
        if(icon==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.THROW_SKILL&&shown.getInt("ninjaTransportMode",-1)>=0){
            showNinjaSkills();return;
        }
        int stance=shown.getInt("fightStance");
        if(stance>=0&&icon==fightStanceIcon(stance))showFightStance();
        else if(icon>=0)showBuffDetails(icon);else heroMenu();
    }
    public void showBuffDetails(int icon){
        if(shown==null||disconnected)return;
        clearPath();addToFront(new BuffDetailsWindow(this,icon));
    }
    private void heroMenu(){
        clearPath();
        JsonValue me=self();if(me==null)return;
        final boolean returned=hasWarReturns();
        addToFront(new WndOptions("角色", "等级 "+me.getInt("heroLevel")+" · 经验 "+shown.getInt("selfExp")+"/"+shown.getInt("selfMaxExp")
                +" · 力量 "+shown.getInt("selfStrength")+" · 饥饿 "+me.getInt("hunger"),
                returned?new String[]{"天赋与能力","个人背包","状态详情","待领取装备","返回"}:new String[]{"天赋与能力","个人背包","状态详情","返回"}){
            @Override protected void onSelect(int i){if(i==0)showTalents();else if(i==1)itemMenu("inventory");else if(i==2)showBuffDetails(-1);else if(i==3&&returned)warOffers(0,0);}
        });
    }
    private void refreshSelfStatus(){
        JsonValue own=self();
        selfAvatar.visible=own!=null;
        selfHP.visible=selfShield.visible=selfXP.visible=selfHunger.visible=own!=null;
        selfBuffs.visible=own!=null;
        if(own==null){hudText(selfLevel,"");hudText(selfHealthText,"");hudText(selfAction,"");return;}
        String avatar=own.getString("type")+":"+own.getInt("armorTier");
        if(!lastAvatar.equals(avatar)){
            lastAvatar=avatar;
            Image im=HeroSprite.avatar(HeroClass.valueOf(own.getString("type")),Math.max(0,Math.min(5,own.getInt("armorTier"))),0);
            selfAvatar.copy(im);im.destroy();
            selfAvatar.x=15-selfAvatar.width()/2;selfAvatar.y=16-selfAvatar.height()/2;
        }
        int hp=own.getInt("hp"),shield=own.getInt("shield"),max=own.getInt("maxHp");
        float denom=Math.max(1,Math.max((float)hp+shield,max));
        selfShield.scale.x=Math.max(0,Math.min(1,(hp+shield)/denom));
        selfHP.scale.x=Math.max(0,Math.min(1,hp/denom));
        hudText(selfHealthText,hp+(shield>0?"+"+shield:"")+"/"+max);
        hudText(selfLevel,Integer.toString(own.getInt("heroLevel")));
        selfXP.scale.x=Math.max(0,Math.min(1,shown.getInt("selfExp")/(float)Math.max(1,shown.getInt("selfMaxExp"))));
        selfHunger.size(42*Math.max(0,Math.min(1,1-own.getInt("hunger")/450f)),2);
        if(!"ACTIVE".equals(own.getString("life")))selfAvatar.tint(0x4C3030,.6f);
        else if(hp*3<max)selfAvatar.tint(0xA52F30,.35f);
        else selfAvatar.resetColor();
        JsonValue buffIcons=shown.get("selfBuffIcons");
        String signature=buffIcons.toString();
        if(!signature.equals(lastBuffs)){
            lastBuffs=signature;for(Gizmo old:selfBuffs.members)if(old!=null)old.destroy();selfBuffs.clear();buffBadges.clear();
            int n=0;
            for(JsonValue icon:buffIcons){if(n>=12)break;buffBadges.put(icon.asInt(),new BuffBadge(icon.asInt(),n++,selfBuffs));}
        }
        java.util.HashSet<Integer> painted=new java.util.HashSet<>();
        for(JsonValue row:shown.get("selfBuffDetails")){
            int id=row.getInt("icon");BuffBadge badge=buffBadges.get(id);
            if(badge!=null&&painted.add(id))badge.refresh(row);
        }
        for(Map.Entry<Integer,BuffBadge> e:buffBadges.entrySet())if(!painted.contains(e.getKey()))e.getValue().refresh(null);
        hudText(selfAction,actorState(own));
    }
    /** Live, read-only personal status detail; no local countdown or input. */
    public static final class BuffDetailsWindow extends Window {
        private final CoopNativeScene scene;
        private final int filter,width;
        private final String stream;
        private final long generation;
        private final RenderedTextBlock heading;
        private final Component content;
        private final ScrollPane pane;
        private final RedButton close;
        private JsonValue lastFrame;
        private String signature="";
        private int displayedRows;
        BuffDetailsWindow(CoopNativeScene scene,int filter){
            this.scene=scene;this.filter=filter;
            stream=scene.shown.getString("stream");generation=scene.shown.getLong("floorGeneration");
            width=Math.min(148,uiCamera.width-16);
            heading=PixelScene.renderTextBlock("状态详情",9);heading.hardlight(TITLE_COLOR);heading.setPos(0,0);add(heading);
            content=new Component();pane=new ScrollPane(content);add(pane);
            close=new RedButton("关闭",7){@Override protected void onClick(){hide();}};add(close);
            refresh();
        }
        public int displayedRows(){return displayedRows;}
        private void refresh(){
            JsonValue f=scene.shown;
            if(f==null||scene.disconnected||!stream.equals(f.getString("stream"))||generation!=f.getLong("floorGeneration")){
                if(parent!=null)hide();return;
            }
            if(f==lastFrame)return;lastFrame=f;
            ArrayList<JsonValue> selected=new ArrayList<>();
            StringBuilder key=new StringBuilder();
            for(JsonValue row:f.get("selfBuffDetails"))if(filter<0||filter==row.getInt("icon")){selected.add(row);key.append(row.toString());}
            boolean truncated=f.getBoolean("selfBuffDetailsTruncated");key.append(truncated);
            String next=key.toString();if(signature.equals(next))return;signature=next;
            float oldY=content.camera.scroll.y;
            for(Gizmo g:content.members)if(g!=null)g.destroy();content.clear();
            float y=0;displayedRows=selected.size();
            for(JsonValue row:selected){
                BuffIcon icon=new BuffIcon(row.getInt("icon"),true);
                icon.hardlight(row.getFloat("red"),row.getFloat("green"),row.getFloat("blue"));
                IconTitle title=new IconTitle(icon,row.getString("name"));
                title.setRect(0,y,width-4,0);content.add(title);y=title.bottom()+2;
                String type=row.getString("type"),info="POSITIVE".equals(type)?"增益":"NEGATIVE".equals(type)?"减益":"状态";
                float turns=row.getFloat("turns");
                if(turns>=0)info+=" · 剩余约 "+Messages.decimalFormat("#.##",turns)+" 回合";
                else if(!row.getString("metric").isEmpty())info+=" · "+row.getString("metric");
                String mode=row.getString("mode");
                if("STATIC".equals(mode))info+=" · 静态说明";
                else if("UNAVAILABLE".equals(mode))info+=" · 详情未适配";
                RenderedTextBlock meta=PixelScene.renderTextBlock(info,6);
                meta.hardlight("NEGATIVE".equals(type)?0xE89B89:0xCACBB4);meta.maxWidth(width-4);meta.setPos(0,y);content.add(meta);y=meta.bottom()+2;
                RenderedTextBlock desc=PixelScene.renderTextBlock(row.getString("description"),6);
                desc.maxWidth(width-4);desc.setPos(0,y);content.add(desc);y=desc.bottom()+6;
            }
            if(selected.isEmpty()||truncated){
                String msg=truncated?"部分状态详情尚未完整显示。":filter>=0?"该状态已结束。":"当前没有可查看的状态。";
                RenderedTextBlock note=PixelScene.renderTextBlock(msg,6);note.maxWidth(width-4);note.setPos(0,y);content.add(note);y=note.bottom()+3;
            }
            float top=heading.bottom()+4,body=Math.min(Math.max(12,y),Math.max(12,uiCamera.height-top-42));
            content.setSize(width-2,Math.max(1,y));resize(width,(int)Math.ceil(top+body+20));
            pane.setRect(0,top,width,body);pane.scrollTo(0,oldY);
            close.setRect(0,top+body+3,width,16);
        }
        @Override public void update(){super.update();refresh();}
    }
    private String actorState(JsonValue e){
        if("DOWNED".equals(e.getString("life")))return "倒地 "+remaining(e.getFloat("bleedoutDeadline"))+"回合";
        if("LOST".equals(e.getString("life")))return "失落";
        for(JsonValue b:e.get("buffs"))if("timeStasis".equals(b.asString()))return "时间停滞";
        if(e.getLong("rescueActionId",0)>0)return "救援 "+remaining(e.getFloat("rescueFinish"));
        if(!e.get("recoveryKind").isNull())return recoveryLabel(e.getString("recoveryKind"))+" "+remaining(e.getFloat("recoveryEnd"));
        if(e.getBoolean("standby",false))return "待命";
        if(e.getBoolean("following",false))return "跟随";
        return "";
    }
    private JsonValue quickItem(int slot){
        if(shown!=null)for(JsonValue item:shown.get("inventory"))if(item.getInt("quickSlot")==slot)return item;
        return null;
    }
    private void refreshQuickSlots(){for(int i=0;i<quickTools.length;i++)if(quickTools[i]!=null)quickTools[i].item(quickItem(i));}
    private void useQuickSlot(int slot){
        if(shown==null)return;
        if(shown.getInt("pendingScrollToken",0)>0){pendingReadMenu();return;}
        JsonValue row=quickItem(slot);
        if(row==null){assignQuickSlot(slot,0);return;}
        int id=row.getInt("handle");
        if("Waterskin".equals(row.getString("knownType",""))&&row.getBoolean("drinkAllowed",false))send(Kind.DRINK_POTION,id,0);
        else if(row.getBoolean("eatAllowed"))send(Kind.EAT_RATION,id,0);
        else if(row.getBoolean("torchAllowed",false))send(Kind.LIGHT_TORCH,id,0);
        else if(row.getBoolean("ritualAttackAllowed",false))beginRitual(id,false);
        else if(row.getBoolean("sprayAllowed",false))beginSpray(id);
        else if(row.getBoolean("sprayEnergyAllowed",false))send(Kind.SPRAY_LOAD_ENERGY,id,0);
        else if(row.getBoolean("shurikenThrowAllowed"))beginShuriken(id);
        else if(row.getBoolean("tattekiAllowed"))beginTatteki(id);
        else if(row.getBoolean("bowAllowed"))beginBow(id);
        else if(row.getBoolean("zapAllowed"))beginZap(id,row.getString("zapAim","ENEMY"));
        else if(row.getBoolean("missileAllowed"))beginMissile(id);
        else if(row.getBoolean("bombThrowAllowed",false))beginBomb(id);
        else if(row.getBoolean("reclaimTrapAllowed",false))beginReclaimTrap(id);
        else if(row.getBoolean("cloakAllowed"))send(Kind.TOGGLE_CLOAK,id,0);
        else if(row.getBoolean("keyInsertAllowed",false))beginKey(id);
        else if(row.getBoolean("beaconZapAllowed",false))beginBeacon(id);
        else if(row.getBoolean("eyeActivateAllowed",false))send(Kind.ACTIVATE_EYE,id,0);
        else if(row.getBoolean("armbandStealAllowed",false))beginArmband(id);
        else if(row.getBoolean("talismanScryAllowed",false))beginScry(id);
        else if(row.getBoolean("chainsCastAllowed",false))beginChains(id);
        else if(row.getInt("hornMealCharges",0)>0)send(Kind.HORN_SNACK,id,0);
        else if(row.getBoolean("hourglassStopAllowed",false))send(Kind.HOURGLASS_STOP,id,0);
        else if(row.getBoolean("hourglassFreezeAllowed",false)||row.getBoolean("hourglassStasisAllowed",false)){
            WndCoopNativeItems bag=new WndCoopNativeItems(this,"inventory",0);addToFront(bag);bag.openHandle(id);
        }
        else if(row.getBoolean("capeReleaseAllowed",false))send(Kind.RELEASE_CAPE,id,0);
        else if(row.getBoolean("brawlerAllowed",false))castPersonalSpell(id,Kind.WEAPON_ABILITY);
        else if(row.getBoolean("abilityAllowed"))beginWeaponAbility(id);
        else{
            WndCoopNativeItems bag=new WndCoopNativeItems(this,"inventory",0);addToFront(bag);bag.openHandle(id);
        }
    }
    private void assignQuickSlot(int slot,int page){
        clearPath();
        if(shown==null||shown.getBoolean("spectator"))return;
        if(shown.getInt("pendingScrollToken",0)>0){pendingReadMenu();return;}
        String stream=shown.getString("stream");long gen=shown.getLong("floorGeneration");
        JsonValue inv=shown.get("inventory");
        int pages=Math.max(1,(inv.size+4)/5),at=Math.max(0,Math.min(page,pages-1));
        ArrayList<String> labels=new ArrayList<>();ArrayList<Integer> handles=new ArrayList<>();
        for(int i=at*5;i<Math.min(inv.size,(at+1)*5);i++){
            JsonValue row=inv.get(i);labels.add(row.getString("displayName")+" ×"+row.getInt("quantity"));handles.add(row.getInt("handle"));
        }
        int clear=labels.size();labels.add("清空快捷栏");int previous=labels.size();if(at>0)labels.add("上一页");
        int next=labels.size();if(at+1<pages)labels.add("下一页");labels.add("取消");
        addToFront(new WndOptions("快捷栏 "+(slot+1),"选择自己的物品 · "+(at+1)+"/"+pages,labels){
            @Override protected void onSelect(int i){
                if(shown==null||!stream.equals(shown.getString("stream"))||gen!=shown.getLong("floorGeneration"))return;
                if(i<handles.size())send(Kind.SET_QUICK_SLOT,handles.get(i),slot);
                else if(i==clear)send(Kind.SET_QUICK_SLOT,-1,slot);
                else if(at>0&&i==previous)assignQuickSlot(slot,at-1);
                else if(at+1<pages&&i==next)assignQuickSlot(slot,at+1);
            }
        });
    }
    private void cancelAction(){
        if(shown!=null&&shown.getInt("pendingScrollToken",0)>0){pendingReadMenu();return;}
        if(zapHandle>=0||goal>=0){
            boolean queuedPath=goal>=0&&pending>=0;
            zapHandle=-1;clearPath();notice="";
            // A committed move cannot be undone, but a still-queued action
            // must not remain active after the user's cancel gesture.
            if(queuedPath)send(Kind.CANCEL,-1,0);
            return;
        }
        send(Kind.CANCEL,-1,0);
    }
    private JsonValue warView(){return shown==null?null:shown.get("war");}
    private boolean warRelevant(){JsonValue w=warView();return w!=null&&(w.getInt("ownerId")>0||w.get("offers").size>0);}
    private boolean hasWarReturns(){
        JsonValue w=warView();if(w!=null)for(JsonValue o:w.get("offers"))if("WAR_CLAIM_RETURN".equals(o.getString("action")))return true;
        return false;
    }
    private JsonValue warUnit(int id){
        JsonValue w=warView();if(w!=null)for(JsonValue u:w.get("units"))if(u.getInt("id")==id)return u;return null;
    }
    private JsonValue warOffer(int id){
        JsonValue w=warView();if(w!=null)for(JsonValue o:w.get("offers"))if(o.getInt("handle")==id)return o;return null;
    }
    private String warAimStamp="";
    private String warStamp(){
        JsonValue w=warView();
        return w==null?"":shown.getString("stream")+":"+shown.getLong("floorGeneration")+":"+w.getInt("ownerId")+":"+w.getString("phase")+":"+w.getInt("wave");
    }
    private static String warRole(JsonValue u){return HeroClass.valueOf(u.getString("role")).title();}
    private static String warOrder(JsonValue u){
        switch(u.getString("order")){case "HOLD":return "坚守";case "ATTACK":return "攻击";default:return "自由行动";}
    }
    private static String warSlot(String slot){
        switch(slot){case "WEAPON":return "武器";case "ARMOR":return "护甲";case "WAND":return "法杖";case "MISSILE":return "投掷武器";default:return "待领";}
    }
    /** Presentation only. Native authority owns every item and order; no mirrored item or local battle instance. */
    public void showWarMenu(){
        clearPath();zapHandle=-1;
        JsonValue w=warView();if(w==null||!warRelevant()||disconnected)return;
        ArrayList<String> labels=new ArrayList<>();ArrayList<Integer> units=new ArrayList<>();
        for(JsonValue u:w.get("units")){units.add(u.getInt("id"));labels.add(warRole(u)+" · "+u.getInt("hp")+"/"+u.getInt("maxHp")+" · "+warOrder(u));}
        final int startIndex=w.getBoolean("start")?labels.size():-1;if(startIndex>=0)labels.add("开始下一波");
        final int duelIndex=w.getBoolean("duel")?labels.size():-1;if(duelIndex>=0)labels.add("开始决斗");
        final int returnIndex=hasWarReturns()?labels.size():-1;if(returnIndex>=0)labels.add("领取本人待归还装备");
        labels.add("返回");final String stamp=warStamp();final int owner=w.getInt("ownerId"),wave=w.getInt("wave");
        String desc=owner==0?"装备返还仅限原出借者。":"第 "+wave+" 波 · 已胜 "+w.getInt("wins")+" 波";
        if("DUEL_READY".equals(w.getString("phase"))&&duelIndex<0)desc+="\n请靠近战骑士再开始决斗。";
        addToFront(new WndOptions("战塔指挥",desc,labels.toArray(new String[0])){
            private boolean current(){return !disconnected&&stamp.equals(warStamp());}
            @Override protected boolean optionCurrent(int i){return i==labels.size()-1||current();}
            @Override protected void onSelect(int i){
                if(!current())return;
                if(i>=0&&i<units.size())warUnitMenu(units.get(i));
                else if(i==startIndex&&warView().getBoolean("start"))send(Kind.WAR_START_WAVE,owner,wave);
                else if(i==duelIndex&&warView().getBoolean("duel"))send(Kind.WAR_DUEL,owner,0);
                else if(i==returnIndex)warOffers(0,0);
            }
        });
    }
    private void warUnitMenu(final int unitId){
        JsonValue u=warUnit(unitId),w=warView();if(u==null||w==null||!w.getBoolean("command")||disconnected)return;
        final String stamp=warStamp();
        StringBuilder desc=new StringBuilder("当前命令：").append(warOrder(u)).append("\n生命：").append(u.getInt("hp")).append("/").append(u.getInt("maxHp"));
        int occupied=u.getInt("occupied"),slots=u.getInt("slots");
        for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.WarEquipmentLoans.Slot slot:
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.war.WarEquipmentLoans.Slot.values())
            if((slots&(1<<slot.ordinal()))!=0)desc.append("\n").append(warSlot(slot.name())).append((occupied&(1<<slot.ordinal()))!=0?"：已借用":"：空");
        final boolean hasEquip="PREPARATION".equals(w.getString("phase"))||"WAVE_BREAK".equals(w.getString("phase"));
        addToFront(new WndOptions(warRole(u),desc.toString(),hasEquip?new String[]{"下达命令","借用 / 取回装备","返回"}:new String[]{"下达命令","返回"}){
            private boolean current(){return !disconnected&&stamp.equals(warStamp())&&warUnit(unitId)!=null&&warView().getBoolean("command");}
            @Override protected boolean optionCurrent(int i){return current();}
            @Override protected void onSelect(int i){
                if(!current())return;
                if(i==0){clearPath();zapHandle=unitId;aimedKind=Kind.WAR_ORDER;zapGeneration=shown.getLong("floorGeneration");warAimStamp=warStamp();notice="选择目的地或敌人；选择战骑士 / 指挥官自由行动";}
                if(i==1&&hasEquip)warOffers(unitId,0);
            }
        });
    }
    private void warOffers(final int unit,final int requestedPage){
        JsonValue w=warView();if(w==null||disconnected)return;
        ArrayList<Integer> ids=new ArrayList<>();
        for(JsonValue o:w.get("offers"))if(o.getInt("unitId")==unit)ids.add(o.getInt("handle"));
        final int pageSize=7,page=Math.max(0,Math.min(requestedPage,(Math.max(ids.size(),1)-1)/pageSize));
        int begin=page*pageSize,end=Math.min(ids.size(),begin+pageSize);
        ArrayList<Integer> visibleIds=new ArrayList<>();ArrayList<String> labels=new ArrayList<>();
        for(int i=begin;i<end;i++){
            int id=ids.get(i);JsonValue o=warOffer(id);if(o==null)continue;
            String type=o.getString("action");visibleIds.add(id);
            labels.add((type.equals("WAR_LEND")?"借出 "+warSlot(o.getString("slot")):type.equals("WAR_RETURN_LOAN")?"取回":"领取")
                    +" · "+o.getString("name")+(o.getInt("quantity")>1?" ×"+o.getInt("quantity"):""));
        }
        final int prev=begin>0?labels.size():-1;if(prev>=0)labels.add("上一页");
        final int next=end<ids.size()?labels.size():-1;if(next>=0)labels.add("下一页");
        labels.add("返回");final String stamp=warStamp();
        addToFront(new WndOptions(unit==0?"待领取装备":"私人装备借还",ids.isEmpty()?"目前没有可操作的本人装备。":"系统仅显示你的物品和归还凭证。背包满时不会把返还装备丢到地面。",
                labels.toArray(new String[0])){
            private boolean current(){return !disconnected&&stamp.equals(warStamp());}
            @Override protected boolean optionCurrent(int i){return current()&&(i>=visibleIds.size()||warOffer(visibleIds.get(i))!=null);}
            @Override protected void onSelect(int i){
                if(!current())return;
                if(i>=0&&i<visibleIds.size())warConfirm(visibleIds.get(i));
                else if(i==prev)warOffers(unit,page-1);else if(i==next)warOffers(unit,page+1);
                else if(unit!=0&&warUnit(unit)!=null)warUnitMenu(unit);
            }
        });
    }
    private void warConfirm(final int id){
        JsonValue o=warOffer(id);if(o==null)return;
        final Kind action=Kind.valueOf(o.getString("action"));final int qty=o.getInt("quantity");final String stamp=warStamp();
        boolean split=action==Kind.WAR_LEND&&qty>1;
        addToFront(new WndOptions(o.getString("name"),action==Kind.WAR_LEND?"借给原版军队单位。该物品将离开你的背包并保留原出借者身份。":"取回本人唯一的原版装备。背包满时保留原物品。",
                split?new String[]{"借出一个","借出全部 "+qty,"取消"}:new String[]{"确认","取消"}){
            private boolean current(){JsonValue now=warOffer(id);return !disconnected&&stamp.equals(warStamp())
                    &&now!=null&&now.getString("action").equals(action.name())&&now.getInt("quantity")==qty;}
            @Override protected boolean optionCurrent(int i){return current();}
            @Override protected void onSelect(int i){if(!current())return;
                if(split&&i<2)send(action,id,i==0?1:qty);
                else if(!split&&i==0)send(action,id,action==Kind.WAR_LEND?qty:0);
            }
        });
    }
    private void moreMenu(){
        clearPath();
        String commerce=shown!=null&&shown.getBoolean("ascending",false)&&!shown.getBoolean("partyWon",false)?"返程":shown!=null&&shown.getInt("amuletHolder",-1)>=0?"结算":"商店";
        final boolean war=warRelevant();
        String[] choices=war?new String[]{"队友","跟随","待命","取消","拾取","进食",commerce,"战报","连接","友伤设置","战塔指挥 / 装备返还","返回"}
                :new String[]{"队友","跟随","待命","取消","拾取","进食",commerce,"战报","连接","友伤设置","返回"};
        addToFront(new WndOptions("联机菜单","选择操作",choices){
            @Override protected void onSelect(int index){
                switch(index){
                    case 0:if(shown!=null)partyMenu();break;
                    case 1:requestFollow();break;
                    case 2:send(Kind.STANDBY_ON,-1,0);break;
                    case 3:cancelAction();break;
                    case 4:pickup();break;
                    case 5:send(Kind.EAT_RATION,-1,0);break;
                    case 6:commerceOrEndMenu();break;
                    case 7:addToFront(new WndCoopCombatStats(CoopNativeScene.this::report));break;
                    case 8:connectionMenu();break;
                    case 9:friendlyFireMenu();break;
                    case 10:if(war)showWarMenu();break;
                }
            }
        });
    }
    @Override public void update(){
        super.update();
        if(client==null)return;
        JsonValue p,frame=shown;int budget=128;
        while(budget-->0&&(p=client.poll())!=null){
            switch(p.getString("type")){
                case "frame":case "snapshot":
                    if(frame!=null&&(!frame.getString("stream").equals(p.getString("stream"))||frame.getLong("inputEpoch")!=p.getLong("inputEpoch"))){clearPath();pending=-1;if(!frame.getString("stream").equals(p.getString("stream"))){lastReadToken=0;lastAnkhToken=0;}zapHandle=-1;zapFlashes.clear();}
                    if("snapshot".equals(p.getString("type"))){motions.clear();zapFlashes.clear();}
                    else {
                        JsonValue move=p.get("event");
                        int from=move.getInt("from"),to=move.getInt("to"),actor=move.getInt("actorId");
                        String vis=p.getString("renderFov");
                        // The aimed armor event may contain a native leap.
                        // Never interpolate hidden endpoints or an uncommitted client target.
                        boolean smoke=("TARGET_ARMOR_ABILITY".equals(move.getString("kind",""))||"SHADOW_CLONE_SWAP".equals(move.getString("kind","")))&&move.getInt("castColor",0)==com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb.COOP_SMOKE_COLOR;
                        boolean leap=!smoke&&("TARGET_ARMOR_ABILITY".equals(move.getString("kind",""))||"NINJA_TRANSPORT".equals(move.getString("kind","")))&&from!=to;
                        if(smoke&&actor>0){
                            motions.remove(actor);
                            for(int cell:new int[]{from,to})if(cell>=0&&cell<vis.length()&&vis.charAt(cell)=='1'){
                                if(zapFlashes.size()>=256)zapFlashes.remove(0);
                                zapFlashes.add(new ZapFlash(cell,cell,p.getLong("floorGeneration"),move.getInt("castColor")));
                                if(from==to)break;
                            }
                        }
                        boolean blink="PREPARED_ATTACK".equals(move.getString("kind",""))&&from!=to;
                        if(blink&&actor>0&&from>=0&&to>=0&&from<vis.length()&&to<vis.length()&&vis.charAt(from)=='1'&&vis.charAt(to)=='1'){
                            if(zapFlashes.size()>=256)zapFlashes.remove(0);
                            zapFlashes.add(new ZapFlash(from,to,p.getLong("floorGeneration"),0xFFC1A3E7));
                        }
                        if(actor>0&&from>=0&&to>=0&&from<vis.length()&&to<vis.length()&&from!=to
                                &&vis.charAt(from)=='1'&&vis.charAt(to)=='1'&&!blink&&!smoke&&(leap||near(from,to,p.getInt("width"))))
                            motions.put(actor,leap?new Motion(from,to,.28f,true):new Motion(from,to));
                        // Weapon skills use the real authoritative landing/strike cells.
                        // Display a short cosmetic strike only if both endpoints were disclosed.
                        if("WEAPON_ABILITY".equals(move.getString("kind",""))||"MINE_TERRAIN".equals(move.getString("kind",""))){
                            int target=move.getInt("targetCell",-1);
                            if(to>=0&&to<vis.length()&&target>=0&&target<vis.length()&&target!=to
                                    &&vis.charAt(to)=='1'&&vis.charAt(target)=='1'){
                                if(zapFlashes.size()>=256)zapFlashes.remove(0);
                                zapFlashes.add(new ZapFlash(to,target,p.getLong("floorGeneration"),0xFFF3D58A));
                            }
                        }
                        JsonValue pushes=move.get("displacements");
                        if(pushes!=null)for(int i=0;i+2<pushes.size&&i<27;i+=3){
                            int id=pushes.getInt(i),a=pushes.getInt(i+1),b=pushes.getInt(i+2);
                            JsonValue e=entity(p,id);
                            if(id>0&&e!=null&&e.getInt("cell")==b&&a>=0&&b>=0&&a<vis.length()&&b<vis.length()
                                    &&a!=b&&vis.charAt(a)=='1'&&vis.charAt(b)=='1')
                                motions.put(id,new Motion(a,b,.18f));
                        }
                        if(move.getInt("castColor",0)!=0&&actor>0){
                            JsonValue trace=move.get("castTrace");
                            if(trace!=null)for(int i=0;i+1<trace.size&&i<512;i+=2){
                                int a=trace.getInt(i),b=trace.getInt(i+1);
                                if(a>=0&&a<vis.length()&&b>=0&&b<vis.length()&&a!=b&&vis.charAt(a)=='1'&&vis.charAt(b)=='1'){
                                    if(zapFlashes.size()>=256)zapFlashes.remove(0);
                                    zapFlashes.add(new ZapFlash(a,b,p.getLong("floorGeneration"),move.getInt("castColor",0xFFD4E9FF)));
                                }
                            }
                        }
                    }
                    if(goal>=0&&frame!=null){
                        JsonValue previousOwn=player(frame,session.slot),currentOwn=player(p,session.slot);
                        if(currentOwn==null||!"ACTIVE".equals(currentOwn.getString("life"))
                                ||previousOwn!=null&&currentOwn.getInt("hp")<previousOwn.getInt("hp")){
                            clearPath();notice="受伤或失去行动能力，停止自动移动";
                        }
                    }
                    frame=p;
                    JsonValue e=p.get("event"),me=player(p,session.slot);
                    if("frame".equals(p.getString("type"))&&e.getInt("shopTheftResult",0)>0){
                        clearPath();
                        notice=e.getInt("shopTheftResult")==1?"偷窃成功，未消耗金币":"偷窃失败：商人逃跑，双方失去本店服务";
                    }
                    if(me!=null&&e.getInt("actorId")==me.getInt("id")&&e.getLong("inputSequence")==pending){
                        pending=-1;
                        if("REJECTED_BOUNDARY".equals(e.getString("type"))){clearPath();notice="行动未执行";}
                    }
                    if(me!=null&&e.getInt("actorId")==me.getInt("id")
                            &&"REJECTED_BOUNDARY".equals(e.getString("type"))&&"FOLLOW".equals(e.getString("kind",""))){
                        clearPath();notice="跟随中断：没有已知安全路线，请手动行动";
                    }

                    if(!"EXPLORATION".equals(p.getString("mode"))||p.getBoolean("paused")||p.getBoolean("spectator")||p.getBoolean("partyWon",false))clearPath();
                    break;
                case "input_ack":
                    if(p.getLong("sequence")==pending&&(!p.getBoolean("queued")||automation(pendingKind))){
                        if(!p.getBoolean("queued")){clearPath();notice="行动未被接收";}
                        pending=-1;
                    }break;
                case "action_rejected":
                    if(p.getLong("sequence")==pending){pending=-1;clearPath();notice="行动不满足条件";}break;
                case "transport_error": closePendingReadWindow();disconnected=true;pending=-1;clearPath();notice="连接中断，请重连";break;
                case "status": notice="PARTY_VICTORY".equals(p.getString("code",""))?"共同通关，权威结算已确认":"服务端状态："+p.getString("code","未知");break;
                default:break;
            }
        }
        if(frame!=shown){
            boolean arrival=shown==null||frame==null||!shown.getString("stream","").equals(frame.getString("stream",""))
                    ||shown.getLong("floorGeneration")!=frame.getLong("floorGeneration");
            if(arrival||frame.getBoolean("spectator")){zapHandle=-1;clearPath();}
            if(arrival){
                String hint=Messages.get(GameScene.class,"secret_hint");
                if(frame!=null&&frame.getBoolean("selfSecretHint",false))notice=hint;
                else if(notice.equals(hint))notice="";
            }
            shown=frame;rebuildMap();
        }
        if(shown!=null){
            int offer=shown.getInt("ankhOfferToken");
            // A first authenticated seat receives a paused frame before its peer
            // joins. Do not mark an unresolved offer as presented until the room
            // is interactive. Reopen only on a new offer or after room pause.
            if(offer==0||shown.getBoolean("paused")||disconnected){
                if(lastAnkhToken!=0||ankhSelectionWindow!=null)closeAnkhWindow();
                lastAnkhToken=0;
            }else if(offer!=lastAnkhToken){
                lastAnkhToken=offer;closeAnkhWindow();
                if(!shown.getBoolean("ankhConfirmed")){clearPath();ankhMenu();}
            }
            int readToken=shown.getInt("pendingScrollToken",0);
            if(readToken!=lastReadToken){
                lastReadToken=readToken;closePendingReadWindow();
                if(readToken>0){clearPath();zapHandle=-1;pendingReadMenu();}
            }
            int divinationSerial=shown.getInt("divinationSerial",0);
            if(divinationSerial>0&&divinationSerial!=lastDivinationSerial&&readToken==0&&!disconnected){
                lastDivinationSerial=divinationSerial;
                clearPath();zapHandle=-1;showDivination();
            }
        }
        animateMotions();
        for(HeadHealth marker:headHealth.values())marker.position(mapTop,originY+rows*TILE);
        animateZaps();
        if(goal>=0&&pending<0&&shown!=null&&client.ready())advancePath();
        refreshHeader();
    }
    private void friendlyFireMenu(){
        if(shown==null||disconnected)return;
        final String stream=shown.getString("stream");
        final int slot=session.slot;
        boolean enabled=shown.getBoolean("friendlyFire",false);
        boolean own=shown.getBoolean(slot==0?"firstFriendlyVote":"secondFriendlyVote",false);
        boolean peer=shown.getBoolean(slot==0?"secondFriendlyVote":"firstFriendlyVote",false);
        String state=enabled?"当前：已开启":own?"当前：等待队友同意":peer?"当前：队友请求开启":"当前：已关闭（默认）";
        addToFront(new WndOptions("队友伤害",state+"\n开启后可主动攻击、击退队友；仍按正常倒地和救援规则处理。双方同意才开启，任意一方可关闭。治疗与环境危险不受此设置改变。",
                enabled?"关闭友伤":own?"撤回请求":peer?"同意开启":"请求开启", "返回"){
            private boolean current(){
                return !disconnected&&session!=null&&session.slot==slot&&shown!=null
                        &&stream.equals(shown.getString("stream",""))
                        &&shown.getBoolean("friendlyFire",false)==enabled
                        &&shown.getBoolean(slot==0?"firstFriendlyVote":"secondFriendlyVote",false)==own
                        &&shown.getBoolean(slot==0?"secondFriendlyVote":"firstFriendlyVote",false)==peer;
            }
            @Override protected boolean optionCurrent(int index){return index!=0||current();}
            @Override public void update(){super.update();if(!current())hide();}
            @Override protected void onSelect(int i){if(i==0&&current())send(enabled||own?Kind.FRIENDLY_FIRE_OFF:Kind.FRIENDLY_FIRE_ON,-1,0);}
        });
    }
    private boolean friendlyAim(JsonValue e){
        return shown!=null&&shown.getBoolean("friendlyFire",false)&&e.getInt("slot",-1)==1-session.slot&&"ACTIVE".equals(e.getString("life",""));
    }
    // Consent is acknowledged immediately, not a normal actor event. A single
    // return-boss vote can remain pending in the authority without changing the revision.
    private static boolean automation(Kind k){return k!=null&&k.friendlyFireOption()|| k==Kind.STANDBY_ON||k==Kind.STANDBY_OFF||k==Kind.FOLLOW||k==Kind.CANCEL||k==Kind.TRANSITION||k==Kind.PIT_DESCENT||k==Kind.FINISH_RUN||k==Kind.START_ASCENT||k==Kind.START_RETURN_BOSS;}
    public JsonValue frame(){return shown;}
    public boolean send(Kind kind,int target,int amount){zapHandle=-1;clearPath();return sendInternal(kind,target,amount);}
    private boolean sendInternal(Kind kind,int target,int amount){
        if(client==null||disconnected){notice="未连接";return false;}
        JsonValue own=self();
        if(own!=null&&!kind.friendlyFireOption()&&!kind.ankhDecision())for(JsonValue b:own.get("buffs"))if("timeStasis".equals(b.asString())){notice="时间停滞中，等待自然结束";return false;}
        if(shown!=null&&!kind.friendlyFireOption()&&(shown.getInt("pendingScrollToken",0)>0)!=kind.pendingScrollAction()){
            notice="请先完成当前卷轴选择";return false;
        }
        if(pending>=0&&kind!=Kind.CANCEL&&kind!=Kind.STANDBY_OFF&&!kind.friendlyFireOption()){notice="等待上个行动";return false;}
        long seq=client.submit(kind,target,amount);
        if(seq<0){notice="当前不能行动";return false;}
        pending=seq;pendingKind=kind;notice="";return true;
    }
    private static JsonValue player(JsonValue f,int slot){
        if(f!=null)for(JsonValue e:f.get("entities"))if(e.getInt("slot")==slot)return e;
        return null;
    }
    private JsonValue self(){return session==null?null:player(shown,session.slot);}
    private static JsonValue entity(JsonValue f,int id){
        if(f!=null)for(JsonValue e:f.get("entities"))if(e.getInt("id")==id)return e;
        return null;
    }
    private void refreshHeader(){
        if(header==null)return;
        long rtt=client==null?-1:client.rttMillis();
        String line=shown==null?"等待地牢":uiCamera.width<190?"第"+shown.getInt("depth")+"层\n"+shown.getInt("gold")+"金 · "+shown.getInt("ashCredits")+"灰":"第 "+shown.getInt("depth")+" 层 · "+shown.getInt("gold")+" 金 · 灰烬 "+shown.getInt("ashCredits");
        hudText(header,line);refreshSelfStatus();refreshQuickSlots();
        if(championTag!=null)championTag.refresh(shown);
        hudText(latency,rtt<0?"—":rtt+"ms");
        if(shown==null){hudText(heroes,"");hudText(mateHint,"");hudText(status,notice.isEmpty()?"正在连接…":notice);hudText(bossStatus,"");return;}
        JsonValue boss=shown.get("boss");
        if(boss==null||boss.isNull())hudText(bossStatus,"");
        else{
            String info=boss.getString("name")+" "+boss.getInt("hp")+"/"+boss.getInt("maxHp");
            int charge=boss.getInt("executionCharge",-1);
            float momentum=boss.getFloat("momentum",-1);
            if(charge>=0)info+=" · 斩杀蓄力 "+charge+"/10";
            else if(momentum>=0)info+=momentum>0?" · 逸动 "+(int)Math.ceil(momentum):" · 恢复 "+(int)Math.ceil(boss.getFloat("momentumRecovery"));
            if(boss.getInt("pylonsTotal",-1)>=0)info+=" · 电塔 "+boss.getInt("pylonsActivated")+"/"+boss.getInt("pylonsTotal")
                    +(boss.getBoolean("supercharged")?" · 充能无敌":"");
            if(boss.has("kingPhase"))info+=" · 阶段 "+boss.getInt("kingPhase")+"/3"
                    +(boss.getInt("kingPhase")==2?" · 护盾 "+boss.getInt("kingShield")+"/"+boss.getInt("kingShieldMax"):"")
                    +(boss.getInt("kingDeferred")>0?" · 延迟伤害 "+boss.getInt("kingDeferred"):"");
            if(boss.has("yogPhase"))info+=" · 阶段 "+boss.getInt("yogPhase")+"/5"+(boss.getBoolean("yogShielded")?" · 无敌":"");
            if(boss.has("huntressPhase")){
                if("SNIPER".equals(boss.getString("huntressPhase"))){
                    String gale=boss.getString("galeState");
                    info+=" · 狙击"+("AIMED".equals(gale)?" · 疾风预警":"READY".equals(gale)?" · 疾风就绪":"RECOVERING".equals(gale)?" · 恢复":"");
                }else{
                    String plant=boss.getString("plantHuntState");
                    info+=" · 守望"+("SELECTED".equals(plant)?" · 寻找植物":"BOON_ACTIVE".equals(plant)?" · 植物强化":"");
                }
            }
            hudText(bossStatus,info);
        }
        JsonValue mate=player(shown,1-session.slot);
        refreshPartyStatus(mate);
        String mode=shown.getBoolean("partyWon",false)?"共同通关":shown.getBoolean("partyFailed")?"队伍失败":shown.getBoolean("spectator")?"观战":shown.getBoolean("paused")?"等待队友":shown.getString("mode").equals("COMBAT")?"战斗":"探索";
        if(self()!=null&&"DOWNED".equals(self().getString("life"))&&!shown.getBoolean("partyFailed"))
            mode="倒地 · 等待救援";
        else if(self()!=null)for(JsonValue b:self().get("buffs"))if("timeStasis".equals(b.asString())){mode="时间停滞 · 等待结束";break;}
        if(!shown.getBoolean("paused")&&!shown.getBoolean("spectator")&&!shown.getBoolean("partyWon",false)&&!shown.getBoolean("partyFailed")){
            int due=shown.getInt("dueSlot");
            if(due>=0) mode+=due==session.slot?" · 轮到你":" · 轮到队友";
            else {
                // A recovery boundary is not a turn, but it still has
                // native personal recovery metadata for both HUDs.
                JsonValue own=self();
                boolean ownRecovery=own!=null&&!own.get("recoveryKind").isNull();
                boolean mateRecovery=mate!=null&&!mate.get("recoveryKind").isNull();
                if(ownRecovery&&mateRecovery)mode+=" · 你和队友恢复中";
                else if(ownRecovery)mode+=" · 你恢复中";
                else if(mateRecovery)mode+=" · 队友恢复中";
            }
        }
        if(shown.getBoolean("ascending",false)&&!shown.getBoolean("partyWon",false))mode+=" · 诅咒 "+shown.getFloat("ascentPressure")+" · 返程 "+shown.getInt("ascentDepth")+" 层";
        else if(shown.getInt("amuletHolder",-1)>=0&&!shown.getBoolean("partyWon",false))mode+=" · 护符已取得 "+(shown.getBoolean("firstFinishVote",false)?"1已":"1未")+"/"+(shown.getBoolean("secondFinishVote",false)?"2已":"2未");
        if(shown.getBoolean("firstReturnBossVote",false)||shown.getBoolean("secondReturnBossVote",false))
            mode+=" · 店主挑战 "+(shown.getBoolean("firstReturnBossVote",false)?"1已":"1未")+"/"+(shown.getBoolean("secondReturnBossVote",false)?"2已":"2未");
        if(shown.getBoolean("friendlyFire",false))mode+=" · 友伤开";
        else if(shown.getBoolean("firstFriendlyVote",false)||shown.getBoolean("secondFriendlyVote",false))mode+=" · 友伤待确认";
        if(shown.getInt("pendingScrollToken",0)>0)mode+=" · 选择卷轴目标";
        if(shown.getInt("ankhOfferToken",0)>0)mode+=shown.getBoolean("ankhConfirmed")?" · 优先等待队友救援":" · 选择复活十字架";
        if(pending>=0)mode+=" · 等待行动";
        JsonValue own=self();
        if(own!=null&&"ACTIVE".equals(own.getString("life"))&&!shown.getBoolean("spectator")){
            int ownCell=own.getInt("cell"),hazard=0;
            JsonValue data=shown.get("hazards");
            for(int i=0;i+1<data.size;i+=2)if(data.getInt(i)==ownCell){hazard=data.getInt(i+1);break;}
            if((hazard&8388608)!=0)mode+=" · 跃击危险，撤离";
            else if((hazard&ETERNAL_FIRE_HEAT)!=0)mode+=" · 火墙热区，撤离";
            else if((hazard&CoopNativeProtocol.TERRAIN_COLLAPSE_WARNING)!=0)mode+=" · 落石或地面塌陷，撤离";
        }
        if(goal>=0)mode+=" · "+(contextGoal!=null?contextGoal.label():groundGoal==null?"自动移动":"前往拾取");
        hudText(status,disconnected?"连接中断 · "+notice:mode+(notice.isEmpty()?"":" · "+notice));
    }
    // Direction and straight-line grid distance use only the existing public
    // teammate position. They are not a hidden path or a new movement order.
    static String partnerDirection(JsonValue f,int slot){
        JsonValue own=player(f,slot),mate=player(f,1-slot);
        if(own==null||mate==null||!"ACTIVE".equals(own.getString("life"))
                ||"LOST".equals(mate.getString("life")))return "";
        int w=f.getInt("width"),a=own.getInt("cell"),b=mate.getInt("cell");
        if(a<0||b<0)return "队友不在视野内";
        int dx=b%w-a%w,dy=b/w-a/w,d=Math.max(Math.abs(dx),Math.abs(dy));
        if(d<=1)return "就在身旁";
        String direction=(dx<0?"西":dx>0?"东":"")+(dy<0?"北":dy>0?"南":"");
        return direction+" · 距 "+d+" 格";
    }
    static int knownHealingStock(JsonValue frame){
        JsonValue inv=frame==null?null:frame.get("inventory");
        int n=0;if(inv!=null)for(JsonValue item:inv)
            if("PotionOfHealing".equals(item.getString("knownType","")))n+=Math.max(0,item.getInt("quantity",0));
        return n;
    }
    static String rescueReason(String eligibility){
        switch(eligibility){
            case "READY":return "点此救援";
            case "TOO_FAR":return "靠近队友后救援";
            case "NO_KNOWN_HEALING":return "缺已鉴定治疗药剂";
            case "TIME_FROZEN":return "时停结束后救援";
            case "NO_HEALING_CHALLENGE":return "挑战禁止治疗救援";
            case "TOO_LATE":return "剩余救援时间不足";
            case "BUSY":return "当前有持续行动";
            default:return "当前无法救援";
        }
    }
    private void refreshPartyStatus(JsonValue mate){
        if(mate==null){hudText(heroes,"");hudText(mateHint,"");return;}
        String life=mate.getString("life"),state=actorState(mate),direction=partnerDirection(shown,session.slot);
        if("DOWNED".equals(life)){
            heroes.hardlight(0xFF9D83);hudText(heroes,"队友倒地 "+remaining(mate.getFloat("bleedoutDeadline"))+" 回合");
            String eligibility=shown.getString("rescueEligibility","NOT_ACTIVE");
            mateHint.hardlight(0xFFD08A);hudText(mateHint,"TOO_FAR".equals(eligibility)&&!direction.isEmpty()?direction:rescueReason(eligibility));
        }else{
            heroes.hardlight(0xD8E8D7);hudText(heroes,"LOST".equals(life)?"队友失落":"队友 Lv"+mate.getInt("heroLevel")+(state.isEmpty()?"":" · "+state));
            mateHint.hardlight(0xA5CB98);hudText(mateHint,"LOST".equals(life)?recallReason(shown.getString("recallEligibility","NOT_ACTIVE")):direction.equals("就在身旁")?"":direction);
        }
    }
    private void partyStatusTap(){
        if(shown==null||session==null||disconnected)return;
        if(shown.getInt("ankhOfferToken",0)>0){ankhMenu();return;}
        JsonValue mate=player(shown,1-session.slot),me=self();
        if(mate==null||me==null)return;
        clearPath();
        String life=mate.getString("life");
        if("DOWNED".equals(life)){
            String reason=shown.getString("rescueEligibility","NOT_ACTIVE");
            if("READY".equals(reason)){partyMenu();return;}
            addToFront(new WndMessage(rescueReason(reason)+"。\n"+partnerDirection(shown,session.slot)
                    +"\n本人已鉴定治疗药剂："+knownHealingStock(shown)));return;
        }
        if("LOST".equals(life)){partyMenu();return;}
        if(!"ACTIVE".equals(me.getString("life")))return;
        final String stream=shown.getString("stream");
        final long generation=shown.getLong("floorGeneration"),epoch=shown.getLong("inputEpoch");
        addToFront(new WndOptions("队伍协作",partnerDirection(shown,session.slot)+"\n本人已鉴定治疗药剂："
                +knownHealingStock(shown)+"\n倒地救援需要救援者持有一瓶已鉴定治疗药剂。可通过背包丢弃、队友拾取来交换物资。",
                "跟随队友","关闭"){
            private boolean current(){
                if(disconnected||shown==null||!stream.equals(shown.getString("stream",""))
                        ||generation!=shown.getLong("floorGeneration",-1)||epoch!=shown.getLong("inputEpoch",-1)
                        ||shown.getBoolean("paused",false))return false;
                JsonValue owner=self(),partner=player(shown,1-session.slot);
                return owner!=null&&partner!=null&&"ACTIVE".equals(owner.getString("life"))
                        &&"ACTIVE".equals(partner.getString("life"));
            }
            @Override protected boolean optionCurrent(int index){return index!=0||current();}
            @Override public void update(){super.update();if(!current())hide();}
            @Override protected void onSelect(int i){if(i==0&&current())requestFollow();}
        });
    }
    static String followBlockReason(JsonValue frame,int slot){
        if(frame==null||frame.getBoolean("paused",false))return "等待连接";
        JsonValue me=player(frame,slot),mate=player(frame,1-slot);
        if(me==null||mate==null||!"ACTIVE".equals(me.getString("life"))||!"ACTIVE".equals(mate.getString("life")))return "队员暂时无法跟随";
        if(!"EXPLORATION".equals(frame.getString("mode","")))return "战斗中请手动行动";
        if(mate.getBoolean("following",false))return "队友正在跟随你，请由你带路";
        return "";
    }
    private void requestFollow(){
        if(disconnected||session==null)return;
        String block=followBlockReason(shown,session.slot);
        if(!block.isEmpty()){notice=block;return;}
        send(Kind.FOLLOW,-1,0);
    }
    static boolean sameRescue(JsonValue frame,int slot,String stream,long generation,long epoch,int actor,float deadline){
        if(frame==null||!stream.equals(frame.getString("stream",""))||generation!=frame.getLong("floorGeneration",-1)
                ||epoch!=frame.getLong("inputEpoch",-1)||frame.getBoolean("paused",false)
                ||!"READY".equals(frame.getString("rescueEligibility","")))return false;
        JsonValue mate=player(frame,1-slot);
        return mate!=null&&mate.getInt("id")==actor&&"DOWNED".equals(mate.getString("life"))
                &&mate.getFloat("bleedoutDeadline")==deadline;
    }
    private String remaining(float end){
        float left=Math.max(0,end-shown.getFloat("time"));
        if(left>0&&left<.005f)return "不足0.01";
        return String.valueOf(Math.round(left*100)/100f);
    }
    private static String recoveryLabel(String kind){
        switch(kind){
            case "EAT_RATION":case "HORN_SNACK":case "HORN_EAT":return "进食";
            case "HORN_FEED":return "献祭食物";
            case "CHOOSE_SUBCLASS":return "转职";
            case "SUBCLASS_PRISM":return "职业蜕变";
            case "DETACH_SEAL":return "取下纹章";
            case "AFFIX_SEAL_KEEP_GLYPH":return "缀附纹章";
            case "RESIN_APPLY":return "使用奥术树脂";
            case "STAFF_IMBUE":return "法杖注入";
            case "PREPARED_ATTACK":return "刺杀";
            case "CHOOSE_FIGHT_STANCE":return "切换姿态";
            case "NINJA_TRANSPORT":return "忍术";
            case "NINJA_TAIJUTSU":return "体术";
            case "NINJA_THROW_PREPARE":return "投掷术";
            case "NINJA_DISMISS":return "解除召唤";
            case "DARK_HOOK":return Messages.get(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DarkHook.class,"name");
            case "SLIME_ABSORB":return Messages.get(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlimeMucus.class,"absorb_title");
            case "TRANSFER_CLASS_ARMOR":return "迁移护甲";
            case "CHOOSE_ARMOR_ABILITY":return "护甲觉醒";
            case "ACTIVATE_ARMOR_ABILITY":case "TARGET_ARMOR_ABILITY":return "护甲能力";
            case "SHADOW_CLONE_SWAP":return "影分身交换";
            case "SEARCH":return "搜索";
            case "OPEN_CHEST":return "开箱";
            case "EQUIP_ITEM":case "UNEQUIP_ITEM":return "换装";
            case "DRINK_POTION":return "饮用";
            case "USE_MASTERY":case "USE_INSPIRATION":return "饮药";
            case "PRICK_CHALICE":return "刺血";
            case "BEACON_SET":return "设定道标";
            case "BEACON_RETURN":return "返回道标";
            case "KEY_INSERT":return "骷髅钥匙";
            case "CAST_BEACON":return "时空道标";
            case "ACTIVATE_EYE":return "瞬间的预知";
            case "RELEASE_CAPE":return "释放荆棘";
            case "THROW_POTION":return "投掷药水";
            case "THROW_ITEM":return "投掷物品";
            case "THROW_BOMB":return Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.class,"ac_lightthrow");
            case "RECLAIM_TRAP":return Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.spells.ReclaimTrap.class,"name");
            case "HONEY_SHATTER":return "打碎蜂蜜罐";
            case "HONEY_THROW":return "投掷蜂蜜罐";
            case "HONEY_EAT":return "食用碎罐";
            case "SEED_BODY":return "体内种植";
            case "SEED_EAT":return "食用种子";
            case "SEED_PLANT":return "种植种子";
            case "SLIME_MATERIAL":return "吞食材料";
            case "DRAGON_BREATH":return "龙息";
            case "ROYAL_RUNE_ENCHANT":case "ROYAL_RUNE_GLYPH":return "注入王储之戒";
            case "ROYAL_RUNE_TRANSFORM":return "转换附魔符石";
            case "STONE_ENCHANT":return "装备附魔";
            case "DRONE_MAKE":return "制造无人机";
            case "DRONE_GUIDE":return "指挥无人机";
            case "DRONE_RECYCLE":return "回收无人机";
            case "DRONE_UPGRADE":return "强化指令工具";
            case "RAVENS_INSPECT":return "渡鸦之眼";
            case "ALCHEMY_REASON":return "理智炼金";
            case "FIX_DAMAGE_GEAR":return Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.DamageGear.class,"ac_fix");
            case "MINE_TERRAIN":return "挖矿";
            case "LIGHT_TORCH":return "点燃火把";
            case "BLESS_ANKH":return "祝福十字架";
            case "READ_SCROLL":case "READ_TARGET_SCROLL":case "RESOLVE_PENDING_SCROLL":case "CANCEL_PENDING_SCROLL":return "读卷";
            case "STEAL_OFFER":return "偷窃商品";
            case "STEAL_ENEMY":return "扒窃";
            case "SCRY_TALISMAN":return "占卜";
            case "CAST_CHAINS":return "以太锁链";
            case "ZAP_WAND":return "施法";
            default:return "恢复";
        }
    }
    private static String safeTexture(String requested){
        switch(requested){
            case Assets.Environment.TILES_SEWERS:case Assets.Environment.TILES_PRISON:case Assets.Environment.TILES_CAVES:
            case Assets.Environment.TILES_CITY:case Assets.Environment.TILES_HALLS:case Assets.Environment.TILES_UES:
            case Assets.Environment.TILES_CHINESE_HALL:case Assets.Environment.TILES_GOTHIC_CASTLE:
            case Assets.Environment.TILES_ASTRAL_LIBRARY:case Assets.Environment.TILES_TOWER_CORE_GEARWORKS:
            case Assets.Environment.TILES_SKY_ALCHEMY_GREENHOUSE:case Assets.Environment.TILES_FROST_ARCHIVE:
            case Assets.Environment.TILES_CAVES_CRYSTAL:case Assets.Environment.TILES_CAVES_GNOLL:
                return requested;
            default:return Assets.Environment.TILES_SEWERS;
        }
    }
    private static String safeWater(String requested){
        switch(requested){
            case Assets.Environment.WATER_SEWERS:case Assets.Environment.WATER_PRISON:case Assets.Environment.WATER_CAVES:
            case Assets.Environment.WATER_CITY:case Assets.Environment.WATER_HALLS:case Assets.Environment.WATER_UES:
            case Assets.Environment.WATER_CHINESE_HALL:case Assets.Environment.WATER_GOTHIC_CASTLE:
            case Assets.Environment.WATER_ASTRAL_LIBRARY:case Assets.Environment.WATER_TOWER_CORE_GEARWORKS:
            case Assets.Environment.WATER_SKY_ALCHEMY_GREENHOUSE:case Assets.Environment.WATER_FROST_ARCHIVE:
                return requested;
            default:return Assets.Environment.WATER_SEWERS;
        }
    }
    private int visual(int t){
        if(t==Terrain.WATER)return DungeonTileSheet.WATER;
        if(t==Terrain.CHASM)return DungeonTileSheet.CHASM;
        Integer v=DungeonTileSheet.directFlatVisuals.get(t);
        if(v==null)v=DungeonTileSheet.directVisuals.get(t);
        return v==null?DungeonTileSheet.FLOOR:v;
    }
    private void rebuildMap(){
        if(map!=null){erase(map);map.destroy();}
        map=new Group();map.camera=uiCamera;drawn.clear();disarmDrawn.clear();headHealth.clear();
        // Insert below pointer and controls so they remain above the projection.
        addToBack(map);
        if(shown==null)return;
        int w=shown.getInt("width"),h=shown.getInt("height");
        int[] terrain=shown.get("terrain").asIntArray();
        String seen=shown.getString("renderFov");
        JsonValue eye=entity(shown,shown.getInt("cameraTargetId"));
        if(eye==null)eye=self();
        int c=eye==null?0:eye.getInt("cell");
        left=c%w-cols/2;
        top=c/w-rows/2;
        String tex=safeTexture(shown.getString("tilesTexture",""));
        if(!tex.equals(atlasName)){atlasName=tex;atlas=new TextureFilm(tex,TILE,TILE);}
        for(int y=0;y<rows;y++)for(int x=0;x<cols;x++){
            if(left+x<0||left+x>=w||top+y<0||top+y>=h)continue;
            int at=left+x+(top+y)*w,t=terrain[at];
            if(t<0)continue;
            if(t==Terrain.WATER){
                Image water=new Image(safeWater(shown.getString("waterTexture","")),0,0,TILE,TILE);
                water.x=originX+x*TILE;water.y=originY+y*TILE;
                if(seen.charAt(at)!='1')water.hardlight(0x585858);
                map.add(water);
            }
            Image im=new Image(tex);
            if(atlas.get(visual(t))==null)continue;
            im.frame(atlas.get(visual(t)));
            im.x=originX+x*TILE;im.y=originY+y*TILE;
            if(seen.charAt(at)!='1')im.hardlight(0x585858);
            map.add(im);
        }
        // Draw the original custom ladder cell from the existing native art,
        // not from a special hidden terrain substitution. Geometry is
        // disclosed only in the authenticated recipient's personal FOV.
        int ladder=shown.getInt("miningStairCell",-1),ladderGraphic=shown.getInt("miningStairGraphic",0);
        if(ladder>=0&&visible(ladder,w,seen)&&ladderGraphic>0){
            String art=ladderGraphic==1?Assets.Environment.CAVES_QUEST:Assets.Environment.CAVES_QUEST_SPD40;
            Image im=new Image(art,ladderGraphic==3?16:0,ladderGraphic==3?32:0,TILE,TILE);
            place(im,ladder,w);map.add(im);
        }
        JsonValue trapData=shown.get("traps");
        if(trapData!=null&&trapData.size>0){
            String featureTex=com.shatteredpixel.shatteredpixeldungeon.tiles.EnvironmentVisualProfile.terrainFeaturesTexture(tex);
            TextureFilm features=new TextureFilm(featureTex,TILE,TILE);
            for(int i=0;i+1<trapData.size;i+=2){
                int at=trapData.getInt(i),index=trapData.getInt(i+1);
                if(!visible(at,w,seen)||index<0||index>=112||features.get(index)==null)continue;
                Image im=new Image(featureTex);im.frame(features.get(index));place(im,at,w);map.add(im);
            }
        }
        JsonValue plantData=shown.get("plants");
        if(plantData!=null&&plantData.size>0){
            String featureTex=com.shatteredpixel.shatteredpixeldungeon.tiles.EnvironmentVisualProfile.terrainFeaturesTexture(tex);
            TextureFilm features=new TextureFilm(featureTex,TILE,TILE);
            for(int i=0;i+1<plantData.size;i+=2){
                int at=plantData.getInt(i),index=plantData.getInt(i+1);
                if(!visible(at,w,seen)||index<0||index>=16||features.get(index+7*16)==null)continue;
                Image im=new Image(featureTex);im.frame(features.get(index+7*16));place(im,at,w);map.add(im);
            }
        }
        // Small colored cell markers preserve the authoritative hazard extent;
        // they are purely cosmetic and never run a second blob simulation.
        JsonValue hazardData=shown.get("hazards");
        if(hazardData!=null){
            int[] colors={0xFFAC7DD5,0xFFFF905B,0xFF77AF5C,0xFFE0BD5C,0xFF8BD6F2,0xFFDBD1BA,0xFF61E94B,0xFFD9F29A,0xFFFF5738,0xFF68D8FF,0xFFFFD36B,0xFF3ADFFF,0xFFFF3A3A,0xFFE2F4FF,0xFFFF2222,0xFF99FF33,0xFFBA98FF,0xFFFF3030,0xFFD648FF,0xFFFF9860,0xFFF9ED80,0xFFBD9DDB,0xFF44E96F,0xFFFF5353,0xFFC698FF,0xFFFF4355,0xFFFFA33D,0xFFCD6246,0xFF70DCD9,0xFF9B9EAA,0xFF66BADC};
            for(int i=0;i+1<hazardData.size;i+=2){
                int at=hazardData.getInt(i),mask=hazardData.getInt(i+1);
                if(!visible(at,w,seen))continue;
                int count=Integer.bitCount(mask&CoopNativeProtocol.HAZARD_MASK),j=0;if(count==0)continue;
                for(int bit=0;bit<colors.length;bit++)if((mask&(1<<bit))!=0){
                    float stripe=12f/count;
                    ColorBlock mark=new ColorBlock(stripe,12,colors[bit]);
                    mark.x=originX+(at%w-left)*TILE+2+j++*stripe;
                    mark.y=originY+(at/w-top)*TILE+2;mark.alpha(.40f);map.add(mark);
                }
            }
        }
        // Native protection area, not a damaging hazard. The two thin edges
        // use the same self/partner colors as the player health bars.
        JsonValue arenaData=shown.get("challengeArenas");
        if(arenaData!=null)for(int i=0;i+1<arenaData.size;i+=2){
            int at=arenaData.getInt(i),mask=arenaData.getInt(i+1);
            if(!visible(at,w,seen))continue;
            for(int slot=0;slot<2;slot++)if((mask&(1<<slot))!=0){
                ColorBlock edge=new ColorBlock(12,2,slot==session.slot?0xFF72D58A:0xFF83B9F0);
                edge.x=originX+(at%w-left)*TILE+2;
                edge.y=originY+(at/w-top)*TILE+(slot==session.slot?2:12);
                edge.alpha(.70f);map.add(edge);
            }
        }
        // A lost weapon clue is remembered by its actual disarmed hero.
        // Show the native generic weapon placeholder on dark mapped tiles,
        // never an item name, level, identity or actionable ground handle.
        JsonValue clues=shown.get("disarmClues");
        if(clues!=null)for(JsonValue clue:clues){int at=clue.asInt();
            if(disarmClueVisible(at,w,terrain,seen,left,top,cols,rows)){
                ItemSprite im=new ItemSprite(com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.WEAPON_HOLDER,null);
                im.alpha(.80f);place(im,at,w);map.add(im);disarmDrawn.put(at,im);
            }
        }
        for(JsonValue heap:shown.get("heaps")){
            int at=heap.getInt("cell");
            if(visible(at,w,seen)){
                ItemSprite im=new ItemSprite(heap.getInt("image"),heap.getBoolean("bombLit",false)
                        ?new ItemSprite.Glowing(0xFF0000,0.6f):null);
                place(im,at,w);map.add(im);
            }
        }
        for(JsonValue e:shown.get("entities")){
            int at=e.getInt("cell"),slot=e.getInt("slot");
            boolean downed="DOWNED".equals(e.getString("life"));
            // The downed hero loses active field of view. Still draw their
            // own known body on their own darkened screen without revealing
            // any new terrain, actor, heap or hazard.
            boolean ownBody=downed&&slot==session.slot&&at>=0&&at<seen.length()
                    &&at%w>=left&&at%w<left+cols&&at/w>=top&&at/w<top+rows;
            if((!visible(at,w,seen)&&!ownBody)||"LOST".equals(e.getString("life","")))continue;
            Image im=null;
            if(slot>=0)try{im=HeroSprite.avatar(HeroClass.valueOf(e.getString("type")),Math.max(0,Math.min(5,e.getInt("armorTier"))),0);}catch(RuntimeException ignored){}
            else if(CoopNativeSpriteCatalog.replicaSprite(e.getString("spriteType",null))){
                im=CoopNativeSpriteCatalog.replica(e.getString("spriteType"),e.getString("replicaAppearanceClass",null),e.getInt("replicaAppearanceTier"));
            }
            else if("ShadowSprite".equals(e.getString("spriteType",null))){
                im=HeroSprite.avatar(HeroClass.ROGUE,6,0);im.alpha(.8f);im.brightness(0f);
            }
            else if("MirrorSprite".equals(e.getString("spriteType",null))||"PrismaticSprite".equals(e.getString("spriteType",null))||"AfterImageSprite".equals(e.getString("spriteType",null))){
                JsonValue owner=player(shown,e.getInt("summonOwnerSlot",-1));
                if(owner!=null)try{
                    boolean feint="AfterImageSprite".equals(e.getString("spriteType",null));
                    im=HeroSprite.avatar(HeroClass.valueOf(owner.getString("type")),feint?6:Math.max(0,Math.min(5,owner.getInt("armorTier"))),0);
                    if("PrismaticSprite".equals(e.getString("spriteType",null))){
                        im.tint(0xC0BAFF,.42f);
                        int fade=e.getInt("summonFadeTicks",-1);
                        im.alpha(fade>0?(fade+3)/8f:.92f);
                    }else im.alpha(feint?.6f:.55f);
                }catch(RuntimeException ignored){}
            }
            else if("GnollGeomancerSprite".equals(e.getString("spriteType",null))){
                // Actual visible public native RockArmor state, not a local
                // combat simulation or extra/private actor disclosure.
                boolean armored=false;
                for(JsonValue buff:e.get("buffs"))if("RockArmor".equals(buff.asString())){armored=true;break;}
                im=new CoopNativeSpriteCatalog.GeomancerImage(armored);
            }
            else if("PylonSprite".equals(e.getString("spriteType",null)))im=new Image(Assets.Sprites.PYLON,e.getBoolean("hostile")?10:0,0,10,20);
            else if("DM300Sprite".equals(e.getString("spriteType",null)))im=CoopNativeSpriteCatalog.dm300(shown.get("boss")!=null&&!shown.get("boss").isNull()&&shown.get("boss").getBoolean("supercharged",false));
            else if("WardSprite".equals(e.getString("spriteType",null))) im=CoopNativeSpriteCatalog.ward(e.getInt("summonTier",1));
            else im=CoopNativeSpriteCatalog.image(e.getString("spriteType",null));
            if(downed){
                // Remove a previous walking tween, so a fallen body remains fixed
                // at the committed downed cell and cannot visually stand back up.
                motions.remove(e.getInt("id"));
                drawDowned(e,im,at,w);
                continue;
            }
            if(im!=null){
                for(JsonValue b:e.get("buffs"))if("SpectatorFreeze".equals(b.asString())){im.tint(0x3F3F3F,.65f);break;}
                place(im,at,w);map.add(im);drawn.put(e.getInt("id"),im);
                if(im instanceof CoopNativeSpriteCatalog.ReplicaImage)
                    ((CoopNativeSpriteCatalog.ReplicaImage)im).syncAttachments();
            }
            else {
                ColorBlock mark=new ColorBlock(8,8,e.getBoolean("hostile")?0xFFC87B5A:0xFF82A7B9);
                mark.x=originX+(at%w-left)*TILE+4;mark.y=originY+(at/w-top)*TILE+4;map.add(mark);
            }
            int hp=e.getInt("hp"),max=e.getInt("maxHp"),shield=e.getInt("shield");
            boolean deathMark=false;
            for(JsonValue buff:e.get("buffs"))if("DeathMarkTracker".equals(buff.asString())){deathMark=true;break;}
            if(deathMark){
                // Native inverter mark tint; a zero-HP marked enemy remains
                // visibly present until its original delayed death actor runs.
                if(im!=null)im.tint(0xBD4444,.40f);
                float x=originX+(at%w-left)*TILE,y=originY+(at/w-top)*TILE;
                ColorBlock seal=new ColorBlock(10,2,0xFFC34040);
                seal.x=x+3;seal.y=y+1;map.add(seal);
            }
            // Native HealthBar colours and native CharHealthIndicator proportions.
            // The owner's HP belongs to the upper-left pane. A living teammate
            // always displays their bar, even at full HP; other actors follow
            // the usual damaged/shielded rule. Never create an unseen marker.
            if(im!=null&&slot!=session.slot&&hp>0&&(slot>=0||hp<max||shield>0)){
                HealthBar bar=new HealthBar();bar.camera=uiCamera;
                float denom=Math.max(1,Math.max(max,(float)hp+shield));
                bar.level(hp/denom,(hp+shield)/denom);
                headHealth.put(e.getInt("id"),new HeadHealth(bar,im));
            }
            // The original purple SoulMark state gets seat-readable pixels,
            // only on a rendered actor. Green = my mark, blue = teammate.
            if(e.getInt("soulMarkOwners",0)!=0){
                int marks=e.getInt("soulMarkOwners"),own=1<<session.slot;
                float x=originX+(at%w-left)*TILE,y=originY+(at/w-top)*TILE;
                ColorBlock seal=new ColorBlock(12,3,0xFF6D3F9D);
                seal.x=x+2;seal.y=y+1;map.add(seal);
                for(int i=0;i<2;i++){
                    int bit=i==0?own:(3^own);
                    if((marks&bit)==0)continue;
                    ColorBlock pip=new ColorBlock(4,2,i==0?0xFF72D58A:0xFF83B9F0);
                    pip.x=x+3+i*6;pip.y=y+1;map.add(pip);
                }
            }

            if(e.getInt("fixMarkOwners",0)!=0){
                int marks=e.getInt("fixMarkOwners"),own=1<<session.slot;
                float x=originX+(at%w-left)*TILE,y=originY+(at/w-top)*TILE;
                for(int i=0;i<2;i++)if((marks&(i==0?own:3^own))!=0){
                    ColorBlock pip=new ColorBlock(3,3,i==0?0xFFFFBD53:0xFF83B9F0);
                    pip.x=x+1+i*11;pip.y=y+9;map.add(pip);
                }
            }
            // Native rune mark orange flame colour with the two seat-readable pips.
            // A separate edge avoids covering a simultaneous purple SoulMark.
            if(e.getInt("runeMarkOwners",0)!=0){
                int marks=e.getInt("runeMarkOwners"),own=1<<session.slot;
                float x=originX+(at%w-left)*TILE,y=originY+(at/w-top)*TILE;
                ColorBlock seal=new ColorBlock(12,3,0xFFDA8036);
                seal.x=x+2;seal.y=y+5;map.add(seal);
                for(int i=0;i<2;i++){
                    int bit=i==0?own:3^own;
                    if((marks&bit)==0)continue;
                    ColorBlock pip=new ColorBlock(4,2,i==0?0xFF72D58A:0xFF83B9F0);
                    pip.x=x+3+i*6;pip.y=y+5;map.add(pip);
                }
            }
        }
        for(HeadHealth marker:headHealth.values()){map.add(marker.bar);marker.position(mapTop,originY+rows*TILE);}
        // Retain a short, cosmetic cast trace across authoritative map rebuilds.
        // Never project an unseen endpoint or replay socket reconnect snapshots.
        for(ZapFlash flash:zapFlashes){
            flash.visual=null;
            if(flash.generation!=shown.getLong("floorGeneration")||flash.elapsed>=.24f
                    ||!visible(flash.from,w,seen)||!visible(flash.target,w,seen))continue;
            float x=originX+(flash.from%w-left)*TILE+TILE/2f,y=originY+(flash.from/w-top)*TILE+TILE/2f;
            if(flash.from==flash.target&&flash.color==com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb.COOP_SMOKE_COLOR){
                flash.visual=new ColorBlock(8,5,flash.color);flash.visual.x=x-4;flash.visual.y=y-3;
                flash.visual.alpha(1-flash.elapsed/.24f);map.add(flash.visual);continue;
            }
            float dx=(flash.target%w-flash.from%w)*TILE,dy=(flash.target/w-flash.from/w)*TILE;
            flash.visual=new ColorBlock((float)Math.hypot(dx,dy),2,flash.color);
            flash.visual.origin.set(0,1);flash.visual.x=x;flash.visual.y=y-1;
            flash.visual.angle=(float)Math.toDegrees(Math.atan2(dy,dx));
            flash.visual.alpha(1-flash.elapsed/.24f);map.add(flash.visual);
        }
    }
    private void animateZaps(){
        Iterator<ZapFlash> iter=zapFlashes.iterator();
        while(iter.hasNext()){
            ZapFlash f=iter.next();f.elapsed+=Math.min(Game.elapsed,.1f);
            if(f.elapsed>=.24f){
                if(f.visual!=null)f.visual.killAndErase();
                iter.remove();
            }else if(f.visual!=null)f.visual.alpha(1-f.elapsed/.24f);
        }
    }
    private void animateMotions(){
        if(shown==null)return;
        int w=shown.getInt("width");
        Iterator<Map.Entry<Integer,Motion>> iter=motions.entrySet().iterator();
        while(iter.hasNext()){
            Map.Entry<Integer,Motion> entry=iter.next();
            Motion m=entry.getValue();
            Image im=drawn.get(entry.getKey());
            JsonValue e=entity(shown,entry.getKey());
            if(im==null||e==null||e.getInt("cell")!=m.to){iter.remove();continue;}
            m.elapsed+=Math.min(Game.elapsed,.1f);
            float rem=1-Math.min(1,m.elapsed/m.duration);
            place(im,m.to,w);
            im.x+=(m.from%w-m.to%w)*TILE*rem;
            im.y+=(m.from/w-m.to/w)*TILE*rem;
            if(m.leap)im.y-=4*TILE*rem*(1-rem)*.65f;
            if(im instanceof CoopNativeSpriteCatalog.ReplicaImage){
                CoopNativeSpriteCatalog.ReplicaImage replica=(CoopNativeSpriteCatalog.ReplicaImage)im;
                replica.moving(rem>0);
                replica.syncAttachments();
            }
            if(rem<=0)iter.remove();
        }
    }
    public static boolean disarmClueVisible(int cell,int width,int[] terrain,String render,int left,int top,int cols,int rows){
        return width>0&&cell>=0&&cell<terrain.length&&cell<render.length()&&terrain[cell]>=0&&render.charAt(cell)!='1'
                &&cell%width>=left&&cell%width<left+cols&&cell/width>=top&&cell/width<top+rows;
    }
    private boolean visible(int cell,int w,String fov){return cell>=0&&cell<fov.length()&&cell%w>=left&&cell%w<left+cols&&cell/w>=top&&cell/w<top+rows&&fov.charAt(cell)=='1';}
    private void place(Image im,int at,int w){
        float scale=im instanceof CoopNativeSpriteCatalog.GeomancerImage?1.25f:Math.min(1f,16f/Math.max(im.width,im.height));im.scale.set(scale);
        im.x=originX+(at%w-left)*TILE+(TILE-im.width*scale)/2;
        im.y=originY+(at/w-top)*TILE+TILE-im.height*scale;
    }
    // Original co-op "ember of life" state marker: a low prone character,
    // dark pixel shadow, broken ember ring, and five native-time segments.
    // It never changes life state or advances a countdown on the client.
    private void drawDowned(JsonValue hero,Image portrait,int cell,int w){
        int x=originX+(cell%w-left)*TILE,y=originY+(cell/w-top)*TILE;
        int slot=hero.getInt("slot");
        JsonValue partner=player(shown,1-slot);
        boolean rescue=partner!=null&&partner.getLong("rescueActionId",0)>0&&partner.getInt("rescueTargetSlot",-1)==slot;
        float now=shown.getFloat("time"),left=Math.max(0,hero.getFloat("bleedoutDeadline")-now);
        float fraction=rescue?Math.max(0,Math.min(1,(now-partner.getFloat("rescueStarted"))/
                Math.max(.001f,partner.getFloat("rescueFinish")-partner.getFloat("rescueStarted")))):
                Math.max(0,Math.min(1,left/com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.BLEEDOUT_TIME));
        int ember=rescue?0xFFE8B75F:left<=1?0xFFFF7056:0xFFBC6252;
        // A tiny octagonal ring drawn as deliberately broken pixel strokes.
        drawPixel(4,2,3,1,x,y,ember,.9f);drawPixel(9,2,3,1,x,y,ember,.9f);
        drawPixel(2,4,1,3,x,y,ember,.9f);drawPixel(13,4,1,3,x,y,ember,.9f);
        drawPixel(2,10,1,2,x,y,ember,.9f);drawPixel(13,10,1,2,x,y,ember,.9f);
        drawPixel(4,12,3,1,x,y,ember,.9f);drawPixel(9,12,3,1,x,y,ember,.9f);
        drawPixel(3,9,10,3,x,y,0xFF231B21,.75f);
        drawPixel(5,12,6,1,x,y,0xFF271D24,.5f);
        if(portrait!=null){
            portrait.originToCenter();
            portrait.angle=slot==0?90:-90;
            float scale=Math.min(1f,12f/Math.max(portrait.width,portrait.height));
            portrait.scale.set(scale);
            // The model matrix scales around the origin; preserve the cell's
            // centre rather than reusing the standing foot anchor.
            portrait.x=x+8-portrait.width/2f;
            portrait.y=y+8-portrait.height/2f;
            portrait.tint(0x927580,.27f);
            portrait.alpha(.95f);
            map.add(portrait);
            drawn.put(hero.getInt("id"),portrait);
        }else drawPixel(4,7,8,4,x,y,0xFF8B6C72,1f);
        // A bright pulse-shaped ember remains while downed. A gold cross
        // replaces it when the other seat is actually channeling rescue.
        drawPixel(7,4,2,1,x,y,ember,1f);
        drawPixel(8,3,1,3,x,y,ember,1f);
        if(rescue)drawPixel(6,4,5,1,x,y,0xFFFFE6A1,1f);
        // Five clear pips at the bottom: fractional progress drawn at the
        // native reported boundary, not wall-clock time or frame count.
        for(int i=0;i<5;i++){
            drawPixel(1+i*3,14,2,1,x,y,0xFF30252B,1f);
            float fill=Math.max(0,Math.min(1,fraction*5-i));
            if(fill>0)drawPixel(1+i*3,14,2*fill,1,x,y,ember,1f);
        }
    }
    private void drawPixel(float dx,float dy,float width,float height,int x,int y,int color,float alpha){
        ColorBlock pixel=new ColorBlock(width,height,color);
        pixel.x=x+dx;pixel.y=y+dy;pixel.alpha(alpha);map.add(pixel);
    }
    private boolean near(int a,int b,int w){return Math.abs(a%w-b%w)<=1&&Math.abs(a/w-b/w)<=1;}
    public void beginClericSpell(int handle,Kind kind){
        beginZap(handle,kind==Kind.BLESS_SPELL?"PARTY":"ENEMY");aimedKind=kind;
        notice=kind==Kind.BLESS_SPELL?"选择自己或可见队友施展祝福":"选择视野内敌人发射神导之光";
    }
    public boolean castPersonalSpell(int handle,Kind kind){
        JsonValue me=self();return me!=null&&send(kind,handle,me.getInt("cell"));
    }
    public void beginWeaponAbility(int handle){
        if(shown!=null)for(JsonValue row:shown.get("inventory"))if(row.getInt("handle")==handle&&row.getBoolean("abilityAllowed",false)){
            String type=row.getString("knownType","");
            if("WalkStick".equals(type)||"Quarterstaff".equals(type)){
                castPersonalSpell(handle,Kind.WEAPON_ABILITY);return;
            }
            break;
        }
        beginZap(handle,"ENEMY");aimedKind=Kind.WEAPON_ABILITY;notice="选择视野内敌人施展武器技，取消键退出";
    }
    public void beginBomb(int handle){
        beginZap(handle,"GROUND");aimedKind=Kind.THROW_BOMB;
        notice="选择视野内落点 · 引信两回合 · 注意爆炸范围";
    }
    public void beginReclaimTrap(int handle){
        if(shown==null||shown.getBoolean("spectator"))return;
        for(JsonValue item:shown.get("inventory"))if(item.getInt("handle")==handle&&item.getBoolean("reclaimTrapAllowed",false)){
            beginZap(handle,"GROUND");aimedKind=Kind.RECLAIM_TRAP;
            String trap=item.getString("reclaimTrapStoredName","");
            notice=trap.isEmpty()?"选择本人视野内已显现的未触发陷阱以储存":"选择本人视野内释放落点 · "+trap+" · 注意友伤";
            return;
        }
    }
    public void beginPotion(int handle){beginPotion(handle,false);}
    public void beginPotion(int handle,boolean brew){
        beginZap(handle,"GROUND");aimedKind=Kind.THROW_POTION;
        boolean friendly=shown!=null&&shown.getBoolean("friendlyFire",false);
        notice=brew?(friendly?"选择自己、敌人、队友或空地 · 注意范围效果":"选择自己、敌人或空地 · 友伤关闭")
                :"选择敌人、空地或可见火墙；已辨识无害药水可灭火、洗去淤泥";
    }
    public void beginDroneCommand(int handle,boolean recycle){
        beginZap(handle,"GROUND");
        aimedKind=recycle?Kind.DRONE_RECYCLE:Kind.DRONE_GUIDE;
        notice=recycle?"选择本人视野内的一台自己的无人机回收":"选择自己跟随、敌人攻击或空地防守，仅指挥自己的无人机";
    }
    public void beginHoneyThrow(int handle){
        beginZap(handle,"GROUND");aimedKind=Kind.HONEY_THROW;notice="选择可见敌人或空地，制造的野生蜜蜂仍可能攻击英雄";
    }
    public void beginDragonBreath(int handle){
        beginZap(handle,"GROUND");aimedKind=Kind.DRAGON_BREATH;notice="选择本人视野内的喷吐方向，取消键退出；注意当前友伤设置";
    }
    public void beginAnkhWell(int handle){
        beginZap(handle,"GROUND");aimedKind=Kind.THROW_ITEM;
        notice="选择本人可见且无占用的生命之井，祝福后拾回十字架";
    }
    public void beginWaterskinWell(int handle){
        beginZap(handle,"GROUND");aimedKind=Kind.THROW_ITEM;
        notice="选择本人可见且无占用的生命之井；灌满后由本人拾回水袋，取消键退出";
    }
    public void beginGearWell(int handle){
        beginZap(handle,"GROUND");aimedKind=Kind.THROW_ITEM;
        notice="选择本人可见且无占用的鉴定之井或生命之井，之后拾回实际装备";
    }
    public void beginGroundThrow(int handle){
        beginZap(handle,"GROUND");aimedKind=Kind.THROW_ITEM;notice="点击本人可见的安全空地；有即兴投掷天赋时可选择敌人，取消键退出";
    }
    public void beginMissile(int handle){
        beginZap(handle,"GROUND");aimedKind=Kind.THROW_MISSILE;notice="点击可见敌人或空地投掷，取消键退出";
    }
    public void beginRitual(int handle,boolean special){
        beginZap(handle,"ENEMY");aimedKind=special?Kind.RITUAL_STAB:Kind.RITUAL_ATTACK;
        notice=special?"选择本人视野内可近战的仪式目标":"选择本人视野内可近战的敌人";
    }
    public void ritualMenu(int handle){
        final Class<?> cls=com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger.class;
        addToFront(new WndOptions(Messages.get(cls,"name"),Messages.get(cls,"wnd_desc"),Messages.get(cls,"stab_enemy_opt"),Messages.get(cls,"stab_self_opt"),"取消"){
            @Override protected void onSelect(int i){
                if(i==0)beginRitual(handle,true);
                else if(i==1)castPersonalSpell(handle,Kind.RITUAL_STAB);
            }
        });
    }
    public void beginSpray(int handle){
        beginZap(handle,"GROUND");aimedKind=Kind.SPRAY_GUN;notice="选择本人视野内喷雾方向";
    }
    public void beginShuriken(int handle){
        beginZap(handle,"GROUND");aimedKind=Kind.THROW_SHURIKEN;notice="选择本人视野内敌人或空地投掷手里剑，消耗1枚";
    }
    public void beginTatteki(int handle){
        beginZap(handle,"GROUND");aimedKind=Kind.SHOOT_TATTEKI;notice="选择本人视野内敌人或空地射击";
    }
    public void beginBow(int handle){
        beginZap(handle,"GROUND");aimedKind=Kind.SHOOT_BOW;notice="点击可见敌人或空地射箭，取消键退出";
    }
    public void beginArmband(int handle){
        beginZap(handle,"ENEMY");aimedKind=Kind.STEAL_ENEMY;notice="选择相邻且可见的敌人扒窃，取消键退出";
    }
    public void beginScry(int handle){
        beginZap(handle,"GROUND");aimedKind=Kind.SCRY_TALISMAN;notice="选择探查方向，可探查未知区域，取消键退出";
    }
    public void beginKey(int handle){
        beginZap(handle,"GROUND");aimedKind=Kind.KEY_INSERT;notice="选择可见的门、箱子或障壁方向，取消键退出";
    }
    public void beginBeacon(int handle){
        beginZap(handle,"ENEMY");aimedKind=Kind.CAST_BEACON;notice=shown!=null&&shown.getBoolean("friendlyFire",false)?"选择自己、可见队友或敌人传送，取消键退出":"选择自己或视野内敌人传送，取消键退出";
    }
    public void beginChains(int handle){
        beginZap(handle,"GROUND");aimedKind=Kind.CAST_CHAINS;notice=shown!=null&&shown.getBoolean("friendlyFire",false)?"选择已探索的锚点、可见队友或敌人，取消键退出":"选择已探索的锚点或视野内敌人，取消键退出";
    }
    private boolean hasPreparation(){
        if(shown==null||shown.getBoolean("spectator")||!"ASSASSIN".equals(shown.getString("subclass")))return false;
        for(JsonValue icon:shown.get("selfBuffIcons"))if(icon.asInt()==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.PREPARATION)return true;
        return false;
    }
    public void beginPreparationAim(){
        if(!hasPreparation())return;
        beginZap(0,"ENEMY");aimedKind=Kind.PREPARED_ATTACK;
        notice="选择本人视野内的刺杀目标，取消键退出";
    }
    public void beginArmorAim(){
        if(shown==null||shown.getBoolean("spectator")||!shown.getBoolean("armorTargeting")||!shown.getBoolean("armorActionAllowed"))return;
        beginZap(0,"GROUND");
        aimedKind=Kind.TARGET_ARMOR_ABILITY;
        notice=shown.getBoolean("friendlyFire",false)?"选择视野内目标释放护甲能力，注意友伤":"选择视野内目标释放护甲能力";
        com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility[] choices=ownArmorAbilities();
        int id=shown.getInt("armorAbility");
        if(id>=1&&id<=choices.length){
            if(choices[id-1] instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy)
                notice=Messages.get(choices[id-1],"prompt")+"，点击自己召回影武者，取消键退出";
            else if(choices[id-1] instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone)
                notice=Messages.get(choices[id-1],"prompt")+"，可指挥到未探索地格，选择自己召回，取消键退出";
            else if(choices[id-1] instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpiritHawk)
                notice=Messages.get(choices[id-1],"prompt")+"，点击自己召回飞鹰，取消键退出";
            else if(choices[id-1] instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb)
                notice=choices[id-1].targetingPrompt()+"，替身术需选择不同的安全落点，取消键退出";
            else if(choices[id-1] instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.TabooMagic
                    ||choices[id-1] instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.princess.KingBlade)
                notice=choices[id-1].targetingPrompt()+"，取消键退出";
        }
    }
    public void beginZap(int handle,String aim){
        aimedKind=Kind.ZAP_WAND;
        if(shown==null || shown.getBoolean("spectator"))return;
        clearPath();zapHandle=handle;zapGeneration=shown.getLong("floorGeneration");
        zapAim=aim;
        notice=("GROUND".equals(aim)?"点击可见地格瞄准":"CHARACTER".equals(aim)?"点击可见队友、友军或敌人":"点击视野内敌人施法")+"，取消键退出";
        for(JsonValue item:shown.get("inventory"))if(item.getInt("handle")==handle&&item.getBoolean("zapAllowed",false)
                &&item.getBoolean("curseKnown",false)&&item.getBoolean("cursed",false)){
            notice="诅咒施法：受审随机效果池（概率重新分配），可能伤及自己。请选择可见敌人或允许友伤的队友";break;
        }
    }
    private void tap(int cell){
        JsonValue me=self();if(me==null||shown.getBoolean("spectator")||!"ACTIVE".equals(me.getString("life"))
                ||cell<0||cell>=shown.get("terrain").size)return;
        int my=me.getInt("cell"),w=shown.getInt("width"),t=shown.get("terrain").getInt(cell);
        JsonValue currentWar=warView();
        if(zapHandle<0&&currentWar!=null&&currentWar.getBoolean("command")){
            for(JsonValue u:currentWar.get("units"))if(u.getInt("cell")==cell){warUnitMenu(u.getInt("id"));return;}
            JsonValue boss=entity(shown,currentWar.getInt("ownerId"));
            if(boss!=null&&boss.getInt("cell")==cell){showWarMenu();return;}
            notice="请选择军队单位下达原版命令；时钟仍可等待";return;
        }
        if(zapHandle<0&&currentWar!=null&&"DUEL_READY".equals(currentWar.getString("phase"))){
            JsonValue boss=entity(shown,currentWar.getInt("ownerId"));
            if(boss!=null&&boss.getInt("cell")==cell&&currentWar.getBoolean("duel")){showWarMenu();return;}
        }
        if(zapHandle>=0){
            if(zapGeneration!=shown.getLong("floorGeneration")){zapHandle=-1;notice="楼层已变化";return;}
            if(aimedKind==Kind.WAR_ORDER){
                JsonValue war=warView();
                if(war==null||!war.getBoolean("command")||warUnit(zapHandle)==null||!warAimStamp.equals(warStamp())){zapHandle=-1;notice="当前军队指挥已结束或本波已变化";return;}
                if(visibleToSelf(shown,cell)){send(Kind.WAR_ORDER,zapHandle,cell);return;}
                notice="请选择本人战塔视野内的目标";return;
            }
            if((aimedKind==Kind.KEY_INSERT||aimedKind==Kind.DRAGON_BREATH||aimedKind==Kind.THROW_SHURIKEN||aimedKind==Kind.SHOOT_TATTEKI||aimedKind==Kind.SPRAY_GUN||aimedKind.ritualAction())&&!visibleToSelf(shown,cell)){notice="请选择本人视野内的目标";return;}
            if(aimedKind==Kind.DARK_HOOK){
                if(!darkHookReady()){zapHandle=-1;notice="暗钩尚未就绪";return;}
                if(cell!=my&&visibleToSelf(shown,cell))for(JsonValue e:shown.get("entities"))
                    if(e.getInt("cell")==cell&&(e.getBoolean("hostile")||friendlyAim(e))){
                        send(aimedKind,cell,0);return;
                    }
                notice="请选择本人视野内有效目标";return;
            }
            if(aimedKind==Kind.NINJA_TRANSPORT){
                if(shown.getInt("ninjaTransportMode")==0&&shown.getBoolean("ninjaTransportAllowed")&&visibleToSelf(shown,cell)){
                    send(aimedKind,cell,0);return;
                }
                notice="请选择本人视野内安全落点";return;
            }
            if(aimedKind==Kind.NINJA_TAIJUTSU){
                if(shown.getInt("ninjaTransportMode")!=zapHandle||!shown.getBoolean("ninjaTaijutsuAllowed")){
                    zapHandle=-1;notice="当前地形或体术状态已变化";return;
                }
                if(cell!=my&&visibleToSelf(shown,cell))for(JsonValue e:shown.get("entities"))
                    if(e.getInt("cell")==cell&&(e.getBoolean("hostile")||friendlyAim(e))){
                        send(aimedKind,e.getInt("id"),zapHandle);return;
                    }
                notice="请选择本人视野内有效体术目标";return;
            }
            if(aimedKind==Kind.TARGET_ARMOR_ABILITY){
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility[] choices=ownArmorAbilities();
                int id=shown.getInt("armorAbility");
                if(id>=1&&id<=choices.length&&choices[id-1] instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpiritHawk){
                    int height=shown.getInt("height");
                    if(cell%w<=0||cell%w>=w-1||cell/w<=0||cell/w>=height-1){notice="请选择地图内部目标";return;}
                    send(aimedKind,cell,0);return;
                }
                if(id>=1&&id<=choices.length&&choices[id-1] instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone){
                    // Native clone directions include uncharted map cells.
                    // The server resolves defense/attack without exposing hidden occupants.
                    send(aimedKind,cell,0);return;
                }
                if(id>=1&&id<=choices.length&&choices[id-1] instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb){
                    if(!visibleToSelf(shown,cell)){notice="请选择本人视野内的落点";return;}
                    send(aimedKind,cell,0);return;
                }
            }
            if(aimedKind==Kind.PREPARED_ATTACK){
                if(!hasPreparation()){zapHandle=-1;notice="隐身蓄力已结束";return;}
                if(cell!=my&&visibleToSelf(shown,cell))for(JsonValue e:shown.get("entities"))
                    if(e.getInt("cell")==cell&&(e.getBoolean("hostile")||friendlyAim(e))){
                        send(aimedKind,e.getInt("id"),0);return;
                    }
                notice="请选择本人视野内有效目标";return;
            }
            if(aimedKind==Kind.RECLAIM_TRAP){
                if(!visibleToSelf(shown,cell)){notice="请选择本人视野内的目标";return;}
                send(aimedKind,zapHandle,cell);return;
            }
            if(aimedKind==Kind.DRONE_GUIDE||aimedKind==Kind.DRONE_RECYCLE){
                if(!visibleToSelf(shown,cell)){notice="请选择本人视野内的目标";return;}
                if(aimedKind==Kind.DRONE_GUIDE){send(aimedKind,zapHandle,cell);return;}
                for(JsonValue e:shown.get("entities"))if(e.getInt("cell")==cell&&e.getString("type","").equals("Drone")
                        &&e.getInt("summonOwnerSlot",-1)==me.getInt("slot")){
                    send(aimedKind,zapHandle,e.getInt("id"));return;
                }
                notice="只能回收自己的无人机";return;
            }
            if(aimedKind==Kind.STEAL_ENEMY&&!near(my,cell,w)){notice="只能扒窃相邻敌人";return;}
            if(aimedKind==Kind.SCRY_TALISMAN&&cell!=my){
                send(aimedKind,zapHandle,cell);return;
            }
            if(aimedKind==Kind.CAST_BEACON&&cell==my){
                send(aimedKind,zapHandle,cell);return;
            }
            if(aimedKind==Kind.CAST_CHAINS&&cell!=my&&t>=0){
                send(aimedKind,zapHandle,cell);return;
            }
            if("PARTY".equals(zapAim)&&visibleToSelf(shown,cell)){
                for(JsonValue e:shown.get("entities"))if(e.getInt("cell")==cell&&e.getInt("slot",-1)>=0&&"ACTIVE".equals(e.getString("life",""))){
                    send(aimedKind,zapHandle,cell);return;
                }
            }else if((cell!=my||aimedKind==Kind.THROW_POTION||aimedKind==Kind.THROW_BOMB)&&visibleToSelf(shown,cell)){
                if("GROUND".equals(zapAim)){
                    if(aimedKind==Kind.TARGET_ARMOR_ABILITY)send(aimedKind,cell,0);
                    else send(aimedKind,zapHandle,cell);
                    return;
                }
                for(JsonValue e:shown.get("entities"))if(e.getInt("cell")==cell
                        &&(e.getBoolean("hostile")||friendlyAim(e)||"CHARACTER".equals(zapAim)&&"ALLY".equals(e.getString("alignment",""))&&e.getInt("hp")>0)){
                    send(aimedKind,zapHandle,cell);return;
                }
            }
            notice="请选择视野内有效目标";return;
        }
        // A new map tap supersedes the previous local route/loot selection.
        clearPath();
        if(cell==my){
            if(stair(t)||shown.getInt("miningStairCell",-1)==cell)transitionMenu(cell,true);
            else pickup();
            return;
        }
        for(JsonValue e:shown.get("entities"))if(e.getInt("cell")==cell&&shown.getString("renderFov").charAt(cell)=='1'){
            if("GnollGeomancer".equals(e.getString("type"))&&shown.getInt("branch")==1&&e.getInt("shield")>0){
                if(shown.getInt("miningGeomancerId",-1)==e.getInt("id")&&near(my,cell,w)&&visibleToSelf(shown,cell))
                    send(Kind.INTERACT_BOSS,e.getInt("id"),0);
                else notice="需解除豺狼护盾，并由矿镐持有者靠近凿击";
                return;
            }
            if(e.getBoolean("hostile")){
                if(visibleToSelf(shown,cell))send(Kind.ATTACK,e.getInt("id"),0);
                else notice="请接近队友发现的敌人后攻击";
                return;
            }
            if(e.getInt("slot")>=0){
                // An occupied stair is precisely the normal co-op confirmation
                // case: one hero stands on it, the partner taps it from nearby.
                if((stair(t)||shown.getInt("miningStairCell",-1)==cell)&&"ACTIVE".equals(e.getString("life"))){
                    if(near(my,cell,w))transitionMenu(cell,false);
                    else if("EXPLORATION".equals(shown.getString("mode")))startContext(ContextApproach.stairAt(shown,cell));
                    else partyMenu();
                }else if(friendlyAim(e)&&visibleToSelf(shown,cell))send(Kind.ATTACK,e.getInt("id"),0);
                else partyMenu();
                return;
            }
            if("ShadowAlly".equals(e.getString("type"))&&e.getInt("summonOwnerSlot",-1)==me.getInt("slot")&&visibleToSelf(shown,cell)){
                send(Kind.SHADOW_CLONE_SWAP,e.getInt("id"),0);return;
            }
            if("SlimeMucus".equals(e.getString("type"))&&e.getInt("summonOwnerSlot",-1)==me.getInt("slot")
                    &&near(my,cell,w)&&visibleToSelf(shown,cell)){
                int id=e.getInt("id");
                long generation=shown.getLong("floorGeneration");
                String stream=shown.getString("stream");
                Class<?> type=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SlimeMucus.class;
                addToFront(new WndOptions(Messages.get(type,"absorb_title"),Messages.get(type,"absorb_body"),
                        Messages.get(type,"absorb_confirm"),Messages.get(type,"absorb_cancel")){
                    @Override protected void onSelect(int index){
                        if(index==0&&shown!=null&&!disconnected&&stream.equals(shown.getString("stream"))&&generation==shown.getLong("floorGeneration"))send(Kind.SLIME_ABSORB,id,0);
                    }
                });return;
            }
            if("RotLasher".equals(e.getString("type"))&&e.getInt("summonOwnerSlot",-1)==me.getInt("slot")&&near(my,cell,w)&&visibleToSelf(shown,cell)){
                int id=e.getInt("id");
                long generation=shown.getLong("floorGeneration");
                addToFront(new WndOptions("解除召唤","解除自己的藤蔓召唤，不消耗忍术能量。","解除","返回"){
                    @Override protected void onSelect(int index){
                        if(index==0&&shown!=null&&generation==shown.getLong("floorGeneration"))send(Kind.NINJA_DISMISS,id,0);
                    }
                });return;
            }
            if(e.getString("type").contains("Shopkeeper")){itemMenu("shopOffers");return;}
            if("ShopBoss".equals(e.getString("type"))&&visibleToSelf(shown,cell)){
                if(!near(my,cell,w)){notice="请与队友共同接近店主，再确认挑战";return;}
                returnBossMenu(e.getInt("id"));return;
            }
            if("CrystalSpire".equals(e.getString("type"))&&shown.getInt("branch")==1){
                if(shown.getInt("miningSpireId",-1)==e.getInt("id")&&near(my,cell,w)&&visibleToSelf(shown,cell))
                    send(Kind.INTERACT_BOSS,e.getInt("id"),0);
                else notice="需要本人持有矿镐，并靠近水晶尖塔";
                return;
            }
            if("Blacksmith".equals(e.getString("type"))&&shown.getInt("miningNpcId",-1)==e.getInt("id")
                    &&near(my,cell,w)&&visibleToSelf(shown,cell)){
                miningNpcMenu(e.getInt("id"));return;
            }
            if("DiedTengu".equals(e.getString("type"))&&near(my,cell,w)){
                send(Kind.INTERACT_BOSS,e.getInt("id"),0);return;
            }
        }
        if(shown.getInt("branch")==1&&CoopActorInputs.miningTerrain(t)){
            if(miningTarget(shown,cell,t))send(Kind.MINE_TERRAIN,cell,t);
            else notice="需要本人持有矿镐，并靠近可挖掘的地格";
            return;
        }
        if(shown.getInt("miningStairCell",-1)==cell&&shown.getInt("miningTransitionCell",-1)!=cell){
            notice="需完成铁匠委托接取并与队友在安全时确认";return;
        }
        if(t==Terrain.ALCHEMY&&visibleToSelf(shown,cell)&&near(my,cell,w)){
            if(shown.getBoolean("alchemyAvailable",false))itemMenu("inventory");else notice="当前无法使用炼金锅";
            return;
        }
        boolean exploring="EXPLORATION".equals(shown.getString("mode"));
        if(t==Terrain.CHASM){
            if(!exploring||!near(my,cell,w)||!visibleToSelf(shown,cell)){
                notice="请在安全时接近深渊后再确认跳下";return;
            }
            pitMenu(cell);return;
        }
        ContextApproach approach=ContextApproach.select(shown,cell);
        if(approach!=null){
            if(!approach.hasKey(shown)){notice="需要对应的团队钥匙";return;}
            if(near(my,cell,w)){finishContext(approach);return;}
            if(exploring){startContext(approach);return;}
            notice="交战中请先手动接近目标";return;
        }
        // Unsupported key types or other-seat-only objects may not be
        // touched by an unattended local route.
        if(t==Terrain.HERO_LKD_DR||lock(t)){notice="未发现可用的锁或钥匙";return;}
        for(JsonValue heap:shown.get("heaps"))if(heap.getInt("cell")==cell&&container(heap)){
            notice="需在本人视野内选中容器";return;
        }
        GroundPickup selected=exploring&&!stair(t)?GroundPickup.select(shown,session.slot,cell):null;
        if(selected!=null){
            // An explicit adjacent dangerous move remains possible, but it
            // must never turn into an unattended second action in that cell.
            if(near(my,cell,w)&&unsafePickupCell(shown,cell)){
                send(Kind.CELL,cell,0);notice="危险地格，抵达后手动拾取";return;
            }
            groundGoal=selected;goal=cell;advancePath();return;
        }
        if(near(my,cell,w)){send(Kind.CELL,cell,0);return;}
        if(exploring&&t>=0){goal=cell;advancePath();}
    }
    public static boolean miningTarget(JsonValue frame,int cell,int terrain){
        if(frame==null||frame.getInt("branch",-1)!=1||cell<0||cell>=frame.get("terrain").size
                ||frame.get("terrain").getInt(cell)!=terrain||!visibleToSelf(frame,cell))return false;
        JsonValue targets=frame.get("miningTargets");
        if(targets!=null)for(int i=0;i+1<targets.size;i+=2)
            if(targets.getInt(i)==cell&&targets.getInt(i+1)==terrain)return true;
        return false;
    }
    private boolean miningNpcCurrent(int id,int quest,String stream,long generation,long epoch){
        JsonValue actor=shown==null?null:entity(shown,id),me=self();
        return shown!=null&&me!=null&&actor!=null&&!shown.getBoolean("paused")&&stream.equals(shown.getString("stream"))
                &&generation==shown.getLong("floorGeneration")&&epoch==shown.getLong("inputEpoch")
                &&shown.getInt("miningNpcId",-1)==id&&shown.getInt("miningQuestType")==quest
                &&visibleToSelf(shown,actor.getInt("cell"))&&near(me.getInt("cell"),actor.getInt("cell"),shown.getInt("width"));
    }
    private void miningNpcMenu(int id){
        final String stream=shown.getString("stream");final long generation=shown.getLong("floorGeneration"),epoch=shown.getLong("inputEpoch");
        final int quest=shown.getInt("miningQuestType");
        Class<?> smith=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.class;
        String className=HeroClass.valueOf(self().getString("type")).name();
        String title=Messages.titleCase(Messages.get(smith,"name"));
        String desc=Messages.get(smith,"intro_quest_"+className)+"\n\n"+Messages.get(smith,"intro_quest_start");
        addToFront(new WndOptions(new com.shatteredpixel.shatteredpixeldungeon.sprites.BlacksmithSprite(),title,desc,"继续","取消"){
            {optionControlId(0,"coop.mine.quest.intro");optionControlId(1,"coop.mine.quest.cancel");}
            @Override protected void onSelect(int index){
                if(index!=0||!miningNpcCurrent(id,quest,stream,generation,epoch))return;
                // Keep the real native two-page introduction instead of an
                // oversized combined text block; only explicit final consent
                // issues the authenticated authority action.
                CoopNativeScene.this.addToFront(new WndOptions(new com.shatteredpixel.shatteredpixeldungeon.sprites.BlacksmithSprite(),title,
                        Messages.get(smith,quest==1?"intro_quest_crystal":"intro_quest_gnoll"),"接受委托","取消"){
                    {optionControlId(0,"coop.mine.quest.accept");optionControlId(1,"coop.mine.quest.cancel");}
                    @Override protected void onSelect(int option){
                        if(option==0&&miningNpcCurrent(id,quest,stream,generation,epoch))send(Kind.INTERACT_BOSS,id,0);
                    }
                });
            }
        });
    }
    private static boolean lock(int t){return t==Terrain.HERO_LKD_DR||t==Terrain.LOCKED_DOOR||t==Terrain.CRYSTAL_DOOR||t==Terrain.LOCKED_EXIT;}
    private static boolean stair(int t){return t==Terrain.ENTRANCE||t==Terrain.EXIT||t==Terrain.UNLOCKED_EXIT||t==Terrain.ENTRANCE_SP;}
    private void startContext(ContextApproach approach){
        if(approach==null||!approach.hasKey(shown)){notice="当前无法接近交互目标";return;}
        contextGoal=approach;goal=approach.cell;advancePath();
    }
    private void finishContext(ContextApproach approach){
        JsonValue me=self();
        if(me==null||!approach.matches(shown)||!approach.hasKey(shown)
                ||!near(me.getInt("cell"),approach.cell,shown.getInt("width"))){
            notice="交互目标或钥匙已变化";return;
        }
        switch(approach.type){
            case CHEST:send(Kind.OPEN_CHEST,approach.cell,approach.identity);break;
            case LOCK:send(Kind.UNLOCK,approach.cell,approach.identity);break;
            case STAIR:transitionMenu(approach.cell,me.getInt("cell")==approach.cell);break;
        }
    }
    private void returnBossMenu(int id){
        clearPath();
        final String stream=shown.getString("stream");
        final long generation=shown.getLong("floorGeneration"),epoch=shown.getLong("inputEpoch");
        if(shown.getInt("returnBossId",-1)!=id){notice="需在返程时与仍可行动的队友安全靠近店主";return;}
        addToFront(new WndOptions("店主挑战","返程可选战斗。两名队员都确认后，原版店主将开战、两门封闭。双方都会受到贪婪诅咒，共享金币按真正世界时间扣除。可以取消尚未生效的同意。","同意挑战","撤回同意"){
            {optionControlId(0,"coop.return.shopkeeper.start");optionControlId(1,"coop.return.shopkeeper.decline");}
            @Override protected void onSelect(int index){
                if(shown==null||!stream.equals(shown.getString("stream"))||generation!=shown.getLong("floorGeneration"))return;
                if(index==1){
                    if(epoch==shown.getLong("inputEpoch")&&shown.getInt("returnBossId",-1)==id
                            &&shown.getBoolean(session.slot==0?"firstReturnBossVote":"secondReturnBossVote",false))send(Kind.CANCEL,-1,0);
                    return;
                }
                JsonValue current=self(),npc=entity(shown,id);
                if(index!=0||epoch!=shown.getLong("inputEpoch")||current==null||npc==null||!"ACTIVE".equals(current.getString("life"))
                        ||shown.getInt("returnBossId",-1)!=id||!"ShopBoss".equals(npc.getString("type"))
                        ||!visibleToSelf(shown,npc.getInt("cell"))||!near(current.getInt("cell"),npc.getInt("cell"),shown.getInt("width"))){
                    notice="店主或队伍状态已变化，请重新确认";return;
                }
                // The shared vote HUD is authoritative. A persistent local
                // "waiting for teammate" notice would become stale upon the
                // other player's commit, withdrawal, movement or disconnect.
                send(Kind.START_RETURN_BOSS,id,0);
            }
        });
    }

    private void pitMenu(int cell){
        clearPath();
        final String stream=shown.getString("stream");
        addToFront(new WndOptions("深渊","队伍将共同跳到下一层，每位队员各自承受原版坠落伤害。羽落药剂仅保护饮用者。所有未离场队员必须在同一深渊旁确认。","确认跳下","取消"){
            @Override protected void onSelect(int index){
                JsonValue current=self();
                if(index!=0)return;
                if(current==null||!"ACTIVE".equals(current.getString("life"))||shown.getBoolean("paused")
                        ||!stream.equals(shown.getString("stream"))||!"EXPLORATION".equals(shown.getString("mode"))
                        ||shown.get("terrain").getInt(cell)!=Terrain.CHASM||!visibleToSelf(shown,cell)
                        ||!near(current.getInt("cell"),cell,shown.getInt("width"))){
                    notice="深渊或队伍状态已变化，请重新点选";return;
                }
                if(send(Kind.PIT_DESCENT,cell,0))notice="已确认跳下，等待另一位队员";
            }
        });
    }

    private void transitionMenu(int cell,boolean standing){
        clearPath();
        final ContextApproach stairTarget=ContextApproach.stairAt(shown,cell);
        if(stairTarget==null||stairTarget.type!=ContextApproach.Type.STAIR){
            if(shown.getInt("miningStairCell",-1)==cell)notice="当前不满足矿井转层条件";
            return;
        }
        final boolean mine="mine".equals(stairTarget.containerType);
        final int mineQuest=shown.getInt("miningQuestType",0),mineOre=shown.getInt("miningTeamOre",-1);
        final boolean mineBoss=shown.getBoolean("miningBossBeaten",false);
        boolean ascentPrompt=!mine&&shown.getInt("depth")==25&&shown.getInt("amuletHolder",-1)>=0&&!shown.getBoolean("ascending",false)
                &&shown.get("terrain").getInt(cell)==Terrain.ENTRANCE;
        boolean surface=shown.getInt("depth")==1&&shown.getBoolean("ascending",false)&&shown.get("terrain").getInt(cell)==Terrain.ENTRANCE;
        String title=mine?(shown.getInt("branch")==0?"进入矿井":"离开矿井"):ascentPrompt?"开启返程挑战":surface?"返回地表":"转层";
        String desc=ascentPrompt?"队伍将共同承担护符诅咒，不能中途直接结算。所有未离场队员须确认。":surface?"两名未离场队员确认后完成返程通关。":"一人站在楼梯上，另一人在附近；两个人都确认同一楼梯。";
        if(mine){
            if(mineOre>=0){
                Class<?> smith=com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith.class;
                String key=mineOre<10?"exit_warn_none":mineOre<20?"exit_warn_low":mineOre<30?"exit_warn_med":mineOre<40?"exit_warn_high":"exit_warn_full";
                desc=Messages.get(smith,key);
                if(!mineBoss)desc+="\n\n"+Messages.get(smith,mineQuest==1?"exit_warn_crystal":"exit_warn_gnoll");
                desc+="\n\n两名队员独立确认后按团队实际矿石总数结算。";
            }else desc="两名队员独立确认，须有人站在矿井入口处。";
        }
        JsonValue partner=player(shown,1-session.slot);
        if(!mine&&!ascentPrompt&&!surface&&partner!=null&&"LOST".equals(partner.getString("life")))desc="队友正在观战。你站在楼梯上确认即可转层，之后可在商人处召回队友。";
        boolean occupied=!standing&&partner!=null&&partner.getInt("cell")==cell&&"ACTIVE".equals(partner.getString("life"));
        addToFront(new WndOptions(title,desc,standing?"拾取":occupied?"队友操作":"移动到这里",ascentPrompt?"开始返程":mine?"确认矿井转层":"确认转层","取消"){
            {if(mine){optionControlId(0,"coop.mine.transition.approach");optionControlId(1,"coop.mine.transition.confirm");optionControlId(2,"coop.mine.transition.cancel");}}
            @Override protected void onSelect(int index){
                JsonValue current=self();
                if(index==2){
                    if(mine&&current!=null&&"ACTIVE".equals(current.getString("life"))&&stairTarget.matches(shown)
                            &&shown.getInt(session.slot==0?"firstTransitionVote":"secondTransitionVote",-1)==cell)send(Kind.CANCEL,-1,0);
                    return;
                }
                if(current==null||!"ACTIVE".equals(current.getString("life"))||shown.getBoolean("paused")
                        ||!stairTarget.matches(shown)||!near(current.getInt("cell"),cell,shown.getInt("width"))
                        ||mine&&(shown.getInt("miningQuestType",0)!=mineQuest||shown.getInt("miningTeamOre",-1)!=mineOre
                        ||shown.getBoolean("miningBossBeaten",false)!=mineBoss)){
                    notice="楼梯或队伍状态已变化，请重新点选";return;
                }
                JsonValue currentPartner=player(shown,1-session.slot);
                boolean nowStanding=current.getInt("cell")==cell;
                boolean nowOccupied=currentPartner!=null&&currentPartner.getInt("cell")==cell&&"ACTIVE".equals(currentPartner.getString("life"));
                if(index==0){if(nowStanding)pickup();else if(nowOccupied)partyMenu();else send(Kind.CELL,cell,0);}
                else if(index==1)send(ascentPrompt?Kind.START_ASCENT:Kind.TRANSITION,cell,0);
            }
        });
    }
    private static boolean unsafePickupCell(JsonValue frame,int cell){
        int terrain=frame.get("terrain").getInt(cell);
        if(terrain==Terrain.TRAP||terrain==Terrain.SECRET_TRAP||terrain==Terrain.CHASM)return true;
        JsonValue hazards=frame.get("hazards");
        for(int i=0;i+1<hazards.size;i+=2)if(hazards.getInt(i)==cell
                &&(hazards.getInt(i+1)&AUTO_PATH_CAUTION_MASK)!=0)return true;
        return false;
    }
    private void advancePath(){
        JsonValue me=self();
        if(me==null||goal<0||!"ACTIVE".equals(me.getString("life"))){clearPath();return;}
        if(!"EXPLORATION".equals(shown.getString("mode"))||shown.getBoolean("paused")||shown.getBoolean("spectator")
                ||shown.getBoolean("partyFailed")||shown.getBoolean("partyWon",false)){
            clearPath();notice="进入战斗或队伍暂停，停止自动移动";return;
        }
        if(groundGoal!=null&&!groundGoal.matches(shown,session.slot)){
            clearPath();notice="拾取目标已变化，停止自动移动";return;
        }
        if(contextGoal!=null&&(!contextGoal.matches(shown)||!contextGoal.hasKey(shown))){
            clearPath();notice="交互目标或钥匙已变化，停止自动移动";return;
        }
        // Submit only at our actual turn boundary, not while the other seat
        // is moving or this one is recovering. One click cannot queue an
        // extra pickup action during combat or behind a long recovery.
        if(pending>=0||shown.getInt("dueSlot")!=session.slot||!me.get("recoveryKind").isNull()
                ||me.getLong("rescueActionId",0)>0)return;
        int src=me.getInt("cell"),w=shown.getInt("width"),h=shown.getInt("height");
        if(contextGoal!=null&&near(src,goal,w)){
            ContextApproach approach=contextGoal;clearPath();
            if(unsafePickupCell(shown,src)||unsafePickupCell(shown,approach.cell)){
                notice="交互位置有危险，请手动确认";return;
            }
            finishContext(approach);return;
        }
        if(src==goal){
            GroundPickup picked=groundGoal;clearPath();
            if(picked!=null&&!unsafePickupCell(shown,src))sendInternal(picked.kind,picked.handle,0);
            else if(picked!=null)notice="危险地格，请手动拾取";
            return;
        }
        int[] terrain=shown.get("terrain").asIntArray();
        for(JsonValue e:shown.get("entities")){
            int at=e.getInt("cell");if(at!=src&&at>=0&&at<terrain.length&&!"LOST".equals(e.getString("life","")))terrain[at]=-1;
        }
        for(JsonValue heap:shown.get("heaps")){
            int at=heap.getInt("cell");if(at!=src&&container(heap))terrain[at]=-1;
        }
        applyPathHazards(terrain,shown.get("hazards").asIntArray(),src);
        int step=contextGoal==null?nextStep(terrain,w,h,src,goal):nextStepAdjacent(terrain,w,h,src,goal);
        if(step<0){clearPath();notice="无法安全寻路";return;}
        if(!sendInternal(Kind.CELL,step,0))clearPath();
    }
    /** Declared hazards stay display-only for manual input, but unattended
     * pathfinding must not enter them. Keep the source so a safe exit works. */
    static void applyPathHazards(int[] terrain,int[] hazards,int src){
        for(int i=0;i+1<hazards.length;i+=2){
            int c=hazards[i];
            if(c!=src&&c>=0&&c<terrain.length&&(hazards[i+1]&AUTO_PATH_CAUTION_MASK)!=0)terrain[c]=-1;
        }
    }
    /** Only already-known passable terrain; no speculation into unrevealed cells. */
    static int nextStep(int[] t,int w,int h,int start,int end){return routeStep(t,w,h,start,end,false);}
    /** Find the closest reachable adjacent cell without stepping on the
     * clicked container, locked tile, or stair itself. */
    static int nextStepAdjacent(int[] t,int w,int h,int start,int end){return routeStep(t,w,h,start,end,true);}
    private static boolean safePathTile(int tile){
        return tile>=0&&tile<Terrain.flags.length&&tile!=Terrain.SECRET_TRAP&&tile!=Terrain.TRAP&&tile!=Terrain.CHASM
                &&(Terrain.flags[tile]&Terrain.PASSABLE)!=0&&(Terrain.flags[tile]&Terrain.AVOID)==0;
    }
    private static int routeStep(int[] t,int w,int h,int start,int end,boolean adjacent){
        if(w<=0||h<=0||(long)w*h!=t.length||start<0||end<0||start>=t.length||end>=t.length||start==end)return -1;
        if(adjacent&&Math.abs(start%w-end%w)<=1&&Math.abs(start/w-end/w)<=1)return -1;
        int[] q=new int[t.length],parent=new int[t.length];Arrays.fill(parent,-1);
        int head=0,tail=1;q[0]=start;parent[start]=start;
        while(head<tail){
            int c=q[head++];
            if(adjacent?Math.abs(c%w-end%w)<=1&&Math.abs(c/w-end/w)<=1:c==end){
                while(parent[c]!=start)c=parent[c];return c;
            }
            for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
                int x=c%w+dx,y=c/w+dy;
                if(x<0||y<0||x>=w||y>=h)continue;
                int n=x+y*w,v=t[n];
                if(parent[n]!=-1||adjacent&&n==end||!safePathTile(v))continue;
                parent[n]=c;q[tail++]=n;
            }
        }
        return -1;
    }
    private void pickup(){
        JsonValue me=self();if(me==null)return;
        int cell=me.getInt("cell");
        for(JsonValue heap:shown.get("heaps"))if(heap.getInt("cell")==cell&&container(heap)){
            openChest(heap);return;
        }
        GroundPickup selected=GroundPickup.select(shown,session.slot,cell);
        if(selected!=null)send(selected.kind,selected.handle,0);
        else notice="这里没有可拾取物品";
    }
    private static boolean container(JsonValue heap){
        String type=heap.getString("type");
        return "CHEST".equals(type)||"LOCKED_CHEST".equals(type)||"CRYSTAL_CHEST".equals(type)
                ||"TOMB".equals(type)||"SKELETON".equals(type)||"REMAINS".equals(type);
    }
    private void openChest(JsonValue heap){
        String type=heap.getString("type");
        if(("LOCKED_CHEST".equals(type)&&shown.getInt("goldenKeys")==0)
                ||("CRYSTAL_CHEST".equals(type)&&shown.getInt("crystalKeys")==0)){
            notice="需要对应的团队钥匙";return;
        }
        ContextApproach approach=ContextApproach.select(shown,heap.getInt("cell"));
        if(approach!=null&&approach.type==ContextApproach.Type.CHEST)finishContext(approach);
        else notice="容器目标已变化";
    }
    public static boolean sameRecall(JsonValue frame,String stream,long generation,long epoch,int merchant,int price){
        return frame!=null&&!frame.getBoolean("paused")&&!frame.getBoolean("spectator")
                &&"READY".equals(frame.getString("recallEligibility","NOT_ACTIVE"))
                &&stream.equals(frame.getString("stream"))&&generation==frame.getLong("floorGeneration")
                &&epoch==frame.getLong("inputEpoch")&&merchant>0&&merchant==frame.getInt("recallMerchantId")
                &&price==frame.getInt("recallPrice");
    }
    public static String recallReason(String reason){
        switch(reason){
            case "READY":return "商人召回";
            case "TOO_EARLY":return "第6层起可召回";
            case "NO_ASH":return "缺少灰烬凭证";
            case "NO_GOLD":return "召回金币不足";
            case "TOO_FAR":return "请靠近商人";
            case "NO_SPACE":return "需要空地复归";
            case "TIME_FROZEN":return "时停结束后召回";
            case "BUSY":return "请先完成当前操作";
            default:return "当前无法召回";
        }
    }
    private void partyMenu(){
        clearPath();
        if(shown!=null&&shown.getInt("ankhOfferToken",0)>0){ankhMenu();return;}
        JsonValue teammate=player(shown,1-session.slot);
        if(teammate==null)return;
        int id=teammate.getInt("id");
        String life=teammate.getString("life");
        if("DOWNED".equals(life)){
            String eligibility=shown.getString("rescueEligibility","NOT_ACTIVE");
            switch(eligibility){
                case "READY":
                    final String stream=shown.getString("stream");
                    final long generation=shown.getLong("floorGeneration"),epoch=shown.getLong("inputEpoch");
                    final float deadline=teammate.getFloat("bleedoutDeadline");
                    addToFront(new WndOptions("队友倒地","消耗一瓶已鉴定的治疗药剂，持续一回合救援；受击或移动会中断。","救援","取消"){
                        private boolean current(){return !disconnected&&sameRescue(shown,session.slot,stream,generation,epoch,id,deadline);}
                        @Override protected boolean optionCurrent(int index){return index!=0||current();}
                        @Override public void update(){super.update();if(!current())hide();}
                        @Override protected void onSelect(int i){if(i==0&&current())send(Kind.RESCUE,id,0);}
                    });break;
                case "TOO_FAR":notice="请先靠近倒地队友";break;
                case "NO_KNOWN_HEALING":notice="需要一瓶已鉴定的治疗药剂";break;
                case "TIME_FROZEN":notice="时停结束后才能救援";break;
                case "NO_HEALING_CHALLENGE":notice="当前挑战禁止治疗救援";break;
                case "TOO_LATE":notice="剩余倒地时间不足以完成救援";break;
                case "BUSY":notice="救援已经开始";break;
                default:notice="当前无法救援";break;
            }
        }
        else if("LOST".equals(life)){
            String reason=shown.getString("recallEligibility","NOT_ACTIVE");
            if(!"READY".equals(reason)){
                notice=recallReason(reason);
                addToFront(new WndMessage(notice+"。\n灰烬凭证："+shown.getInt("ashCredits")+" / 1\n金币："+shown.getInt("gold")+" / "+shown.getInt("recallPrice")));
                return;
            }
            final int merchant=shown.getInt("recallMerchantId"),price=shown.getInt("recallPrice");
            final String stream=shown.getString("stream");final long generation=shown.getLong("floorGeneration"),epoch=shown.getLong("inputEpoch");
            addToFront(new WndOptions("召回队友","消耗 1 枚灰烬凭证和 "+price+" 金币。队友保留原有角色与物品，以一半生命复归。","召回","取消"){
                private boolean current(){return !disconnected&&sameRecall(shown,stream,generation,epoch,merchant,price);}
                @Override protected boolean optionCurrent(int index){return index!=0||current();}
                @Override public void update(){super.update();if(!current())hide();}
                @Override protected void onSelect(int i){if(i==0&&current())send(Kind.RECALL,merchant,0);}
            });
        }
        else requestFollow();
    }
    private void commerceOrEndMenu(){
        if(shown==null)return;
        if(shown.getInt("amuletHolder",-1)<0){itemMenu("shopOffers");return;}
        if(shown.getBoolean("partyWon",false)){
            addToFront(new WndOptions("共同通关","护符已取得。服务端已确认唯一通关结果。","战报","返回"){
                @Override protected void onSelect(int i){if(i==0)addToFront(new WndCoopCombatStats(CoopNativeScene.this::report));}
            });
            return;
        }
        if(shown.getBoolean("ascending",false)){
            addToFront(new WndOptions("返程挑战","护符诅咒为队伍共享进度。继续通过楼梯返回第一层地表才能完成返程。","战报","返回"){
                @Override protected void onSelect(int i){if(i==0)addToFront(new WndCoopCombatStats(CoopNativeScene.this::report));}
            });return;
        }
        addToFront(new WndOptions("通关结算","结束本局需所有未离场队员确认。在危险、倒地或持续行动中不能结算。确认后将保留这局存档和战报。","确认结束","继续探索","取消"){
            @Override protected void onSelect(int i){if(i==0)send(Kind.FINISH_RUN,-1,0);else if(i==1)send(Kind.CANCEL,-1,0);}
        });
    }
    /** The report belongs only to this seat, can be reopened after a
     * disconnect, and never sends an action or spends a turn. */
    public void showTalents(){
        if(shown==null)return;
        JsonValue points=shown.get("talentPoints");
        ArrayList<String> labels=new ArrayList<>();
        for(int tier=1;tier<=4;tier++)labels.add("第 "+tier+" 阶 · "+points.getInt(tier-1)+" 可用点");
        HeroSubClass chosen=HeroSubClass.valueOf(shown.getString("subclass"));
        labels.add(chosen==HeroSubClass.NONE?"个人转职":chosen.title()+" · 已转职");
        boolean berserker=chosen==HeroSubClass.BERSERKER;
        boolean freerunner=chosen==HeroSubClass.FREERUNNER;
        if(berserker)labels.add("狂暴 · 怒气 "+(int)(shown.getFloat("rage")*100)+"%");
        if(freerunner)labels.add("疾奔 · "+shown.getInt("momentumStacks")+"/10");
        boolean stanceUser=chosen==HeroSubClass.COMBATMASTER&&shown.getInt("fightStance")>=0;
        if(stanceUser)labels.add(fightStanceName(shown.getInt("fightStance"))+" · "+(int)shown.getFloat("fightStanceDuration"));
        boolean ninjaUser=chosen==HeroSubClass.NINJA_MASTER&&shown.getInt("ninjaTransportMode",-1)>=0;
        if(ninjaUser)labels.add("忍术 · "+(int)shown.getFloat("ninjaEnergy")+"/10");
        boolean darkSlime=chosen==HeroSubClass.DARKSLIME;
        if(darkSlime)labels.add(Messages.get(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DarkHook.class,"name")+(darkHookReady()?" · 就绪":" · 冷却中"));
        labels.add(shown.getInt("armorAbility")==0?"个人护甲能力":"护甲能力 · "+(int)shown.getFloat("armorCharge")+"%");
        labels.add("返回");
        addToFront(new WndOptions("个人天赋","仅使用自己的原版天赋点数，加点不消耗世界回合。",labels){
            @Override protected void onSelect(int index){
                if(index<4)showTalentTier(index+1);
                else if(index==4)showSubclassChoices();
                else if(index==5&&berserker)showBerserkAction();
                else if(index==5&&freerunner)showFreerunAction();
                else if(index==5&&stanceUser)showFightStance();
                else if(index==5&&ninjaUser)showNinjaSkills();
                else if(index==5&&darkSlime)showDarkHookAction();
                else if(index==(berserker||freerunner||stanceUser||ninjaUser||darkSlime?6:5))showArmorChoices();
            }
        });
    }
    private com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility[] ownArmorAbilities(){
        JsonValue owner=self();
        return owner==null?new com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility[0]:
                HeroClass.valueOf(owner.getString("type")).armorAbilities();
    }
    private boolean availableArmorChoice(int id){
        if(shown==null)return false;
        for(JsonValue row:shown.get("availableArmorChoices"))if(row.asInt()==id)return true;
        return false;
    }
    private void showArmorChoices(){
        if(shown==null)return;
        if(!shown.getBoolean("crownUnlocked")){
            addToFront(new WndOptions("护甲能力","队伍拾取第二十层首领的王冠后，各自解锁一次独立护甲觉醒。","返回"){
                @Override protected void onSelect(int index){showTalents();}
            });return;
        }
        com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility[] choices=ownArmorAbilities();
        int chosen=shown.getInt("armorAbility");
        if(chosen>0&&chosen<=choices.length){
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility ability=choices[chosen-1];
            boolean allowed=shown.getBoolean("armorActionAllowed");
            String info=ability.desc()+"\n\n充能 "+(int)shown.getFloat("armorCharge")+"%，消耗 "+shown.getFloat("armorChargeUse")+"%。"+
                    (ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.mage.ElementalBlast
                            ?"\n当前联机仅支持魔弹法杖的元素爆发。":
                    ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.Shockwave
                            ?"\n点击可见方向释放震波；复合震波天赋暂未适配。":
                    ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.HeroicLeap
                            ?"\n选择可见落点；无法落入深渊或尚未适配的危险地形。":
                    ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge
                            ?"\n选择自己可见且可达的近处敌人；其他普通怪物暂时冻结，队友照常行动。":
                    ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint
                            ?"\n选择相邻可见空格，原位置留下短暂残影；敌人攻击残影时触发你的天赋。":
                    ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify
                            ?"\n选择自己视野中的已适配怪物；外交天赋可收服变形鼠，援军天赋可选择自身召唤。":
                    ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.Endure
                            ?"\n忍耐使用原版三回合时钟，队友仍可行动。":
                    ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy
                            ?"\n已有自己的影武者时，指挥不消耗回合或充能。":"");
            String stream=shown.getString("stream");long generation=shown.getLong("floorGeneration");
            addToFront(new WndOptions(ability.name(),info,allowed?new String[]{shown.getBoolean("armorTargeting")?(ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.Shockwave?"选择方向":ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy?"指挥影武者":ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpiritHawk?"指挥飞鹰":"选择目标"):"释放能力","返回"}:new String[]{"返回"}){
                @Override protected void onSelect(int index){
                    if(index==0&&allowed&&shown!=null&&stream.equals(shown.getString("stream"))&&generation==shown.getLong("floorGeneration")
                            &&shown.getInt("armorAbility")==chosen&&shown.getBoolean("armorActionAllowed")){
                        if(shown.getBoolean("armorTargeting"))beginArmorAim();
                        else send(Kind.ACTIVATE_ARMOR_ABILITY,-1,0);
                    }
                    else showTalents();
                }
            });return;
        }
        ArrayList<String> labels=new ArrayList<>();
        for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility a:choices)
            labels.add(a.name()+(com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.portedArmorAbility(a)&&!(a instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone)?"":" · 待适配"));
        labels.add("返回");
        addToFront(new WndOptions("选择护甲能力","觉醒将永久升级当前穿戴的护甲，保留等级、刻印和印记。觉醒后可在背包中选择另一件护甲迁移能力，原护甲等级会被新护甲等级替代。",labels){
            @Override protected void onSelect(int index){if(index<choices.length)showArmorDetail(index+1);else showTalents();}
        });
    }
    private void showArmorDetail(int id){
        if(shown==null)return;
        com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility[] choices=ownArmorAbilities();
        if(id<=0||id>choices.length)return;
        boolean allowed=availableArmorChoice(id);
        String stream=shown.getString("stream");long generation=shown.getLong("floorGeneration");
        addToFront(new WndOptions(choices[id-1].name(),choices[id-1].desc()+(allowed?"\n\n确认后不可更换。":"\n\n当前不可选择。"),
                allowed?new String[]{"确认觉醒","返回"}:new String[]{"返回"}){
            @Override protected void onSelect(int index){
                if(index==0&&allowed&&shown!=null&&stream.equals(shown.getString("stream"))&&generation==shown.getLong("floorGeneration")
                        &&availableArmorChoice(id))send(Kind.CHOOSE_ARMOR_ABILITY,id,0);
                else showArmorChoices();
            }
        });
    }
    private void showSubclassChoices(){
        if(shown==null)return;
        HeroSubClass chosen=HeroSubClass.valueOf(shown.getString("subclass"));
        if(chosen!=HeroSubClass.NONE){
            addToFront(new WndOptions(chosen.title(),chosen.shortDesc(),"返回"){
                @Override protected void onSelect(int index){showTalents();}
            });return;
        }
        if(!shown.getBoolean("masteryUnlocked")){
            addToFront(new WndOptions("个人转职","队伍拾取第十层首领的转职面具后，每人可独立转职一次。","返回"){
                @Override protected void onSelect(int index){showTalents();}
            });return;
        }
        HeroSubClass[] nativeClasses=HeroSubClass.values();
        ArrayList<Integer> ids=new ArrayList<>();ArrayList<String> labels=new ArrayList<>();
        for(JsonValue row:shown.get("subclassChoices")){
            int id=row.asInt();ids.add(id);
            HeroSubClass candidate=nativeClasses[id-1];
            labels.add(candidate.title()+(com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.portedSubclass(candidate)?"":" · 待适配"));
        }
        labels.add("返回");
        addToFront(new WndOptions("选择转职","各自选择，确认后不可更换，消耗一次原版行动时间。",labels){
            @Override protected void onSelect(int index){if(index<ids.size())showSubclassDetail(ids.get(index));else showTalents();}
        });
    }
    private boolean availableSubclass(int id){
        if(shown==null)return false;
        for(JsonValue row:shown.get("availableSubclasses"))if(row.asInt()==id)return true;
        return false;
    }
    private void showSubclassDetail(int id){
        if(shown==null)return;
        HeroSubClass candidate=HeroSubClass.values()[id-1];
        String stream=shown.getString("stream");long generation=shown.getLong("floorGeneration");
        boolean allowed=availableSubclass(id);
        String info=candidate.desc()+(allowed?"":"\n\n当前不可选择；部分转职尚未适配联机。");
        addToFront(new WndOptions(candidate.title(),info,allowed?new String[]{"确认转职","返回"}:new String[]{"返回"}){
            @Override protected void onSelect(int index){
                if(index==0&&allowed&&shown!=null&&stream.equals(shown.getString("stream"))&&generation==shown.getLong("floorGeneration")
                        &&availableSubclass(id)){send(Kind.CHOOSE_SUBCLASS,id,0);return;}
                showSubclassChoices();
            }
        });
    }
    private void showNinjaSkills(){
        if(shown==null||disconnected||shown.getInt("ninjaTransportMode",-1)<0)return;
        final int mode=shown.getInt("ninjaTransportMode");
        final String stream=shown.getString("stream");
        final long generation=shown.getLong("floorGeneration");
        String suffix=mode==1?"grass":mode==2?"water":"normal";
        Class<?> transport=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Transported.class;
        Class<?> taijutsu=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Taijutsu.class;
        Class<?> throwing=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Throw.class;
        addToFront(new WndOptions("忍术","能量 "+(int)shown.getFloat("ninjaEnergy")+"/10",
                Messages.get(transport,"name_"+suffix),Messages.get(taijutsu,"name_"+suffix),
                Messages.get(throwing,"name_"+suffix)+(shown.getBoolean("ninjaThrowPending")?" · 已准备":""),"返回"){
            @Override protected void onSelect(int index){
                if(shown==null||disconnected||!stream.equals(shown.getString("stream"))||generation!=shown.getLong("floorGeneration")||shown.getInt("ninjaTransportMode")!=mode)return;
                if(index==0)showNinjaTransport();
                if(index==1)showNinjaTaijutsu();
                if(index==2)showNinjaThrow();
            }
        });
    }
    private void showNinjaThrow(){
        if(shown==null||disconnected||shown.getInt("ninjaTransportMode",-1)<0)return;
        clearPath();
        final int mode=shown.getInt("ninjaTransportMode");
        final long generation=shown.getLong("floorGeneration");
        final String stream=shown.getString("stream");
        final boolean allowed=shown.getBoolean("ninjaThrowAllowed");
        String suffix=mode==1?"grass":mode==2?"water":"normal";
        Class<?> ability=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Throw.class;
        String name=Messages.get(ability,"name_"+suffix),desc=Messages.get(ability,"desc_"+suffix);
        desc+="\n\n能量 "+(int)shown.getFloat("ninjaEnergy")+"/10，消耗 "+shown.getInt("ninjaThrowCost")+"。";
        if(shown.getBoolean("ninjaThrowPending"))desc+="\n已准备：使用本人合法投掷武器，效果由实际投掷时地形决定。";
        if(!shown.getBoolean("ninjaThrowGasSafe"))desc+="\n储存了暂未适配的气体，禁止投掷术释放以免丢失或伤及队友。";
        addToFront(new WndOptions(name,desc,allowed?"准备":"无法准备","返回"){
            @Override protected void onSelect(int index){
                if(index!=0||!allowed||shown==null||disconnected||!stream.equals(shown.getString("stream"))||generation!=shown.getLong("floorGeneration")
                        ||shown.getInt("ninjaTransportMode")!=mode||!shown.getBoolean("ninjaThrowAllowed"))return;
                send(Kind.NINJA_THROW_PREPARE,-1,mode);
            }
        });
    }
    private void showNinjaTaijutsu(){
        if(shown==null||disconnected||shown.getInt("ninjaTransportMode",-1)<0)return;
        clearPath();
        final int mode=shown.getInt("ninjaTransportMode");
        final long generation=shown.getLong("floorGeneration");
        final String stream=shown.getString("stream");
        final boolean allowed=shown.getBoolean("ninjaTaijutsuAllowed");
        String suffix=mode==1?"grass":mode==2?"water":"normal";
        Class<?> ability=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Taijutsu.class;
        String name=Messages.get(ability,"name_"+suffix),desc=Messages.get(ability,"desc_"+suffix);
        desc+="\n\n能量 "+(int)shown.getFloat("ninjaEnergy")+"/10，消耗 "+shown.getInt("ninjaTaijutsuCost")+"。";
        addToFront(new WndOptions(name,desc,allowed?"施展":"无法施展","返回"){
            @Override protected void onSelect(int index){
                if(index!=0||!allowed||shown==null||disconnected||!stream.equals(shown.getString("stream"))||generation!=shown.getLong("floorGeneration")
                        ||shown.getInt("ninjaTransportMode")!=mode||!shown.getBoolean("ninjaTaijutsuAllowed"))return;
                beginZap(mode,"ENEMY");aimedKind=Kind.NINJA_TAIJUTSU;
            }
        });
    }
    private void showNinjaTransport(){
        if(shown==null||disconnected||shown.getInt("ninjaTransportMode",-1)<0)return;
        clearPath();
        final long generation=shown.getLong("floorGeneration");
        final String stream=shown.getString("stream");
        final int mode=shown.getInt("ninjaTransportMode");
        final boolean allowed=shown.getBoolean("ninjaTransportAllowed");
        String suffix=mode==1?"grass":mode==2?"water":"normal";
        Class<?> ability=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ninja_Energy.NinjaAbility.Transported.class;
        String name=com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(ability,"name_"+suffix),
                desc=com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(ability,"desc_"+suffix);
        desc+="\n\n能量 "+(int)shown.getFloat("ninjaEnergy")+"/10，消耗 "+shown.getInt("ninjaTransportCost")+"。";
        if(!shown.getBoolean("ninjaGasCaptureAllowed"))desc+="\n附近存在暂未适配的可吸收气体，不能安全施展遁术。";
        addToFront(new WndOptions(name,desc,allowed?"施展":"无法施展","返回"){
            @Override protected void onSelect(int index){
                if(index!=0||!allowed||shown==null||disconnected||!stream.equals(shown.getString("stream"))||generation!=shown.getLong("floorGeneration")
                        ||shown.getInt("ninjaTransportMode")!=mode||!shown.getBoolean("ninjaTransportAllowed"))return;
                if(mode==0){beginZap(0,"GROUND");aimedKind=Kind.NINJA_TRANSPORT;notice="选择本人视野内两格跳跃落点或自身";}
                else send(Kind.NINJA_TRANSPORT,-1,mode);
            }
        });
    }
    private String fightStanceName(int stance){
        return Messages.get(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FightStance.class,
                stance==1?"invasion_name":stance==2?"parry_name":"balance_name");
    }
    private int fightStanceIcon(int stance){
        return stance==1?com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.INVASION:
                stance==2?com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.PARRY:com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.BALANCE;
    }
    private void showFightStance(){
        if(shown==null||disconnected||shown.getInt("fightStance")<0)return;
        clearPath();
        int expected=shown.getInt("fightStance");
        boolean allowed=shown.getBoolean("fightStanceAllowed");
        String stream=shown.getString("stream");long generation=shown.getLong("floorGeneration");
        String description="持续 "+(int)shown.getFloat("fightStanceDuration")+" 回合。";
        for(JsonValue row:shown.get("selfBuffDetails"))if(row.getInt("icon")==fightStanceIcon(expected)){
            description=row.getString("description");break;
        }
        addToFront(new WndOptions(new BuffIcon(fightStanceIcon(expected),true),fightStanceName(expected),
                description+"\n\n切换姿态不消耗回合。"+(allowed?"":"\n\n当前不能切换姿态。"),
                fightStanceName(0),fightStanceName(1),fightStanceName(2),"返回"){
            {for(int i=0;i<3;i++)setOptionEnabled(i,allowed&&i!=expected);}
            @Override protected void onSelect(int index){
                if(index<3&&index!=expected&&allowed&&shown!=null&&stream.equals(shown.getString("stream"))
                        &&generation==shown.getLong("floorGeneration")&&shown.getInt("fightStance")==expected
                        &&shown.getBoolean("fightStanceAllowed"))send(Kind.CHOOSE_FIGHT_STANCE,index,expected);
                else showTalents();
            }
        });
    }
    private void showBerserkAction(){
        if(shown==null)return;
        boolean allowed=shown.getBoolean("berserkAllowed");
        addToFront(new WndOptions("狂暴","怒气 "+(int)(shown.getFloat("rage")*100)+"%。需要充足怒气和佩戴有破碎印记的护甲。激活不消耗回合。",
                allowed?new String[]{"激活狂暴","返回"}:new String[]{"返回"}){
            @Override protected void onSelect(int index){
                if(index==0&&allowed&&shown!=null&&shown.getBoolean("berserkAllowed"))send(Kind.ACTIVATE_BERSERK,-1,0);
                else showTalents();
            }
        });
    }
    private boolean darkHookReady(){
        if(shown==null||shown.getBoolean("spectator")||!"DARKSLIME".equals(shown.getString("subclass")))return false;
        boolean hook=false;
        for(JsonValue icon:shown.get("selfBuffIcons")){
            if(icon.asInt()==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.DHCOOL)return false;
            if(icon.asInt()==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.DARK_HOOK)hook=true;
        }
        return hook;
    }
    private void showDarkHookAction(){
        if(shown==null)return;
        boolean allowed=darkHookReady();
        String stream=shown.getString("stream");long generation=shown.getLong("floorGeneration");
        addToFront(new WndOptions(Messages.get(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DarkHook.class,"name"),
                allowed?"将视野内敌人拉向自己，不消耗回合。双方同意友伤后也可拉向队友。":"暗钩正在冷却。",
                allowed?new String[]{"选择目标","返回"}:new String[]{"返回"}){
            @Override protected void onSelect(int index){
                if(index==0&&allowed&&shown!=null&&stream.equals(shown.getString("stream"))&&generation==shown.getLong("floorGeneration")&&darkHookReady()){
                    beginZap(0,"CHARACTER");aimedKind=Kind.DARK_HOOK;notice="选择本人视野内有效目标";
                }else showTalents();
            }
        });
    }
    private void showFreerunAction(){
        if(shown==null)return;
        boolean allowed=shown.getBoolean("freerunAllowed");
        String stream=shown.getString("stream");long generation=shown.getLong("floorGeneration");
        addToFront(new WndOptions("疾奔","蓄势 "+shown.getInt("momentumStacks")+"/10 · 持续 "+shown.getInt("freerunTurns")+" · 冷却 "+shown.getInt("freerunCooldown"),
                allowed?new String[]{"激活疾奔","返回"}:new String[]{"返回"}){
            @Override protected void onSelect(int index){
                if(index==0&&allowed&&shown!=null&&stream.equals(shown.getString("stream"))&&generation==shown.getLong("floorGeneration")
                        &&shown.getBoolean("freerunAllowed"))send(Kind.ACTIVATE_FREERUN,-1,0);
                else showTalents();
            }
        });
    }
    private void showTalentTier(int tier){
        if(shown==null)return;
        ArrayList<JsonValue> rows=new ArrayList<>();
        ArrayList<String> labels=new ArrayList<>();
        Talent[] nativeTalents=Talent.values();
        for(JsonValue row:shown.get("talents"))if(row.getInt("tier")==tier){
            rows.add(row);
            labels.add(nativeTalents[row.getInt("id")-1].title()+" "+row.getInt("rank")+"/"+row.getInt("max")
                    +(!row.getBoolean("ported")?" · 待适配":row.getBoolean("upgradeAllowed")?" · 可加点":""));
        }
        labels.add("返回");
        addToFront(new WndOptions("第 "+tier+" 阶天赋","可用点数："+shown.get("talentPoints").getInt(tier-1),labels.toArray(new String[0])){
            @Override protected void onSelect(int index){if(index<rows.size())showTalentDetail(rows.get(index));else showTalents();}
        });
    }
    private void showTalentDetail(JsonValue row){
        if(shown==null)return;
        int id=row.getInt("id"),rank=row.getInt("rank"),tier=row.getInt("tier");
        String stream=shown.getString("stream");long generation=shown.getLong("floorGeneration");
        Talent talent=Talent.values()[id-1];
        boolean allowed=row.getBoolean("upgradeAllowed");
        String description=talent.desc()+"\n\n当前 "+rank+"/"+row.getInt("max")
                +(!row.getBoolean("ported")?" · 该天赋尚未适配联机。":allowed?"":" · 当前不可加点。");
        String[] choices=allowed?new String[]{"投入 1 点","返回"}:new String[]{"返回"};
        addToFront(new WndOptions(talent.title(),description,choices){
            @Override protected void onSelect(int index){
                if(index!=0||!allowed){showTalentTier(tier);return;}
                if(shown==null||!stream.equals(shown.getString("stream"))||generation!=shown.getLong("floorGeneration"))return;
                for(JsonValue live:shown.get("talents"))if(live.getInt("id")==id&&live.getInt("rank")==rank&&live.getBoolean("upgradeAllowed")){
                    send(Kind.UPGRADE_TALENT,id,rank);return;
                }
                showTalentTier(tier);
            }
        });
    }

    public void showDivination(){
        if(shown==null||shown.getInt("divinationSerial",0)<=0)return;
        addToFront(new DivinationWindow(this,shown.get("divinationNames"),shown.get("divinationImages"),0));
    }
    public static final class DivinationWindow extends Window {
        private final CoopNativeScene scene;
        private final JsonValue names,images;
        DivinationWindow(CoopNativeScene scene,JsonValue names,JsonValue images,int page){
            this.scene=scene;this.names=names;this.images=images;
            final int width=120;
            RenderedTextBlock title=PixelScene.renderTextBlock("占卜结果",9);
            title.hardlight(TITLE_COLOR);title.setPos(0,0);add(title);
            RenderedTextBlock desc=PixelScene.renderTextBlock(names.size==0?"没有尚未辨识的类型。":"队伍已辨识以下物品类型：",7);
            desc.maxWidth(width);desc.setPos(0,title.bottom()+4);add(desc);
            float y=desc.bottom()+5;
            for(int i=page*3;i<Math.min(names.size,(page+1)*3);i++){
                IconTitle row=new IconTitle(new ItemSprite(images.getInt(i)),names.getString(i));
                row.setRect(0,y,width,0);add(row);y=row.bottom()+3;
            }
            if(names.size>3){
                final int next=page==0?1:0;
                RedButton flip=new RedButton(page==0?"下一页":"上一页",7){
                    @Override protected void onClick(){hide();scene.addToFront(new DivinationWindow(scene,names,images,next));}
                };
                flip.setRect(0,y,width,16);add(flip);y+=18;
            }
            RedButton close=new RedButton("关闭占卜结果",7){@Override protected void onClick(){hide();}};
            close.setRect(0,y,width,16);add(close);resize(width,(int)Math.ceil(y+16));
        }
    }
    private boolean currentPendingRead(String stream,long generation,int token){
        return shown!=null&&stream.equals(shown.getString("stream"))&&generation==shown.getLong("floorGeneration")
                &&shown.getInt("pendingScrollToken",0)==token&&!disconnected;
    }
    private void closePendingReadWindow(){
        if(readSelectionWindow!=null&&readSelectionWindow.parent!=null)readSelectionWindow.hide();
        readSelectionWindow=null;
    }
    private void pendingReadMenu(){pendingReadMenu(0);}
    private void pendingReadMenu(int requestedPage){
        if(shown==null||disconnected)return;
        final int token=shown.getInt("pendingScrollToken",0);
        final String stream=shown.getString("stream");final long gen=shown.getLong("floorGeneration");
        if(token<=0)return;
        closePendingReadWindow();
        String kind=shown.getString("pendingScrollType","");
        if("StoneOfEnchantment".equals(kind)||"RuneString".equals(kind)){
            final String title=shown.getBoolean("stoneChoiceRoyal")?"王储之戒符文选择":"附魔选择";
            final String spent="RuneString".equals(kind)?"符石串":"符石";
            final int target=shown.getInt("stoneChoiceTarget",-1);
            if(target<0){
                readSelectionWindow=new WndOptions(title,"原目标已失效。"+spent+"已消耗，不能重新抽取。","结束选择","稍后处理"){
                    @Override protected boolean optionCurrent(int index){return currentPendingRead(stream,gen,token);}
                    @Override public void update(){super.update();if(!currentPendingRead(stream,gen,token))hide();}
                    @Override protected void onSelect(int index){if(index==0&&currentPendingRead(stream,gen,token))send(Kind.CANCEL_PENDING_SCROLL,-1,token);}
                };addToFront(readSelectionWindow);return;
            }
            final boolean weapon=shown.getBoolean("stoneChoiceWeapon");
            final int rank=shown.getInt("stoneChoiceRank"),mask=com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.choiceMask(rank);
            final ArrayList<String> effects=new ArrayList<>(),names=new ArrayList<>();
            for(JsonValue value:shown.get("stoneChoices")){
                effects.add(value.asString());
                names.add(com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.effectName(weapon,value.asString()));
            }
            names.add("稍后选择");
            readSelectionWindow=new WndOptions(title,"已消耗一个"+spent+"及一次行动。候选与目标均已锁定，确认不会再次消耗。",names){
                {for(int i=0;i<3;i++)setOptionEnabled(i,(mask&1<<i)!=0);}
                @Override protected boolean optionCurrent(int index){return currentPendingRead(stream,gen,token)&&(index==3||(mask&1<<index)!=0);}
                @Override public void update(){super.update();if(!currentPendingRead(stream,gen,token)||shown.getInt("stoneChoiceTarget",-1)!=target)hide();}
                @Override protected void onSelect(int index){
                    if(index>=3||!optionCurrent(index))return;
                    String type=effects.get(index);
                    readSelectionWindow=new WndOptions(names.get(index),com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment.effectDescription(weapon,type),"确认附魔","返回"){
                        @Override protected boolean optionCurrent(int choice){return currentPendingRead(stream,gen,token);}
                        @Override public void update(){super.update();if(!currentPendingRead(stream,gen,token)||shown.getInt("stoneChoiceTarget",-1)!=target)hide();}
                        @Override protected void onSelect(int choice){
                            if(!currentPendingRead(stream,gen,token))return;
                            if(choice==0){if(!send(Kind.RESOLVE_PENDING_SCROLL,index+1,token))pendingReadMenu();}
                            else pendingReadMenu();
                        }
                    };CoopNativeScene.this.addToFront(readSelectionWindow);
                }
            };
            addToFront(readSelectionWindow);return;
        }
        if("ScrollOfMetamorphosis".equals(kind)){
            ArrayList<Integer> ids=new ArrayList<>();ArrayList<String> names=new ArrayList<>();
            for(JsonValue value:shown.get("metamorphChoices")){int id=value.asInt();ids.add(id);names.add(Talent.values()[id-1].title());}
            final int cancel=names.size();names.add("放弃阅读");names.add("稍后选择");
            final Talent old=Talent.values()[shown.getInt("metamorphOld")-1];
            final int rank=shown.getInt("metamorphRank");
            readSelectionWindow=new WndOptions("蜕变：新天赋","替换 "+old.title()+"，保留 "+rank+" 点。候选项已锁定，重连后不变。",names){
                @Override protected boolean optionCurrent(int index){return currentPendingRead(stream,gen,token);}
                @Override public void update(){super.update();if(!currentPendingRead(stream,gen,token))hide();}
                @Override protected void onSelect(int index){
                    if(!currentPendingRead(stream,gen,token))return;
                    if(index<ids.size()){
                        final int id=ids.get(index);Talent talent=Talent.values()[id-1];
                        readSelectionWindow=new WndOptions(talent.title(),talent.desc(true)+"\n\n确认替换原天赋并消耗一次阅读时间。","确认","返回"){
                            @Override protected boolean optionCurrent(int choice){return currentPendingRead(stream,gen,token);}
                            @Override public void update(){super.update();if(!currentPendingRead(stream,gen,token))hide();}
                            @Override protected void onSelect(int choice){if(!currentPendingRead(stream,gen,token))return;if(choice==0){if(!send(Kind.RESOLVE_PENDING_SCROLL,id,token))pendingReadMenu();}else pendingReadMenu();}
                        };CoopNativeScene.this.addToFront(readSelectionWindow);
                    }else if(index==cancel){
                        readSelectionWindow=new WndOptions("放弃阅读","放弃仍消耗原版阅读时间，不替换天赋。","确认放弃","返回"){
                            @Override protected boolean optionCurrent(int choice){return currentPendingRead(stream,gen,token);}
                            @Override public void update(){super.update();if(!currentPendingRead(stream,gen,token))hide();}
                            @Override protected void onSelect(int choice){if(!currentPendingRead(stream,gen,token))return;if(choice==0){if(!send(Kind.CANCEL_PENDING_SCROLL,-1,token))pendingReadMenu();}else pendingReadMenu();}
                        };CoopNativeScene.this.addToFront(readSelectionWindow);
                    }
                }
            };addToFront(readSelectionWindow);return;
        }
        final String allowed="ScrollOfUpgrade".equals(kind)?"upgradeTargetAllowed":
                "ScrollOfIdentify".equals(kind)?"identifyTargetAllowed":
                "ScrollOfRemoveCurse".equals(kind)?"removeCurseTargetAllowed":"transmutationTargetAllowed";
        java.util.ArrayList<JsonValue> targets=new java.util.ArrayList<>();
        for(JsonValue item:shown.get("inventory"))if(item.getBoolean(allowed,false))targets.add(item);
        // The original option window is bounded even with a fully expanded bag.
        final int pageSize=3,pages=Math.max(1,(targets.size()+pageSize-1)/pageSize),page=Math.max(0,Math.min(requestedPage,pages-1));
        java.util.ArrayList<String> names=new java.util.ArrayList<>();
        java.util.ArrayList<Integer> handles=new java.util.ArrayList<>();
        for(int i=page*pageSize;i<Math.min(targets.size(),(page+1)*pageSize);i++){
            JsonValue item=targets.get(i);
            String label=item.getString("displayName")+" ×"+item.getInt("quantity");
            if(item.getBoolean("equipped"))label+=" [装备]";
            names.add(label);handles.add(item.getInt("handle"));
        }
        final int prevIndex=page>0?names.size():-1;
        if(prevIndex>=0)names.add("上一页");
        final int nextIndex=page+1<pages?names.size():-1;
        if(nextIndex>=0)names.add("下一页");
        final int cancelIndex=names.size();names.add("放弃阅读");names.add("稍后选择");
        readSelectionWindow=new WndOptions(shown.getString("pendingScrollName","卷轴"),
                (targets.isEmpty()?"没有适用目标，可放弃阅读。":"卷轴已消耗，请选择自己的目标物品。")+" "+(page+1)+"/"+pages,names){
            @Override protected boolean optionCurrent(int index){return currentPendingRead(stream,gen,token);}
            @Override public void update(){super.update();if(!currentPendingRead(stream,gen,token))hide();}
            @Override protected void onSelect(int index){
                if(!currentPendingRead(stream,gen,token))return;
                if(index<handles.size()){
                    int handle=handles.get(index);
                    for(JsonValue item:shown.get("inventory"))if(item.getInt("handle")==handle&&item.getBoolean(allowed,false)){
                        if(!send(Kind.RESOLVE_PENDING_SCROLL,handle,token))pendingReadMenu(page);
                        return;
                    }
                    pendingReadMenu(page);
                }else if(index==prevIndex)pendingReadMenu(page-1);
                else if(index==nextIndex)pendingReadMenu(page+1);
                else if(index==cancelIndex){
                    readSelectionWindow=new WndOptions("放弃阅读","卷轴已经被阅读，放弃仍消耗一次阅读时间。","确认放弃","返回选择"){
                        @Override protected boolean optionCurrent(int choice){return currentPendingRead(stream,gen,token);}
                        @Override public void update(){super.update();if(!currentPendingRead(stream,gen,token))hide();}
                        @Override protected void onSelect(int choice){
                            if(!currentPendingRead(stream,gen,token))return;
                            if(choice==0){if(!send(Kind.CANCEL_PENDING_SCROLL,-1,token))pendingReadMenu(page);}
                            else pendingReadMenu(page);
                        }
                    };
                    CoopNativeScene.this.addToFront(readSelectionWindow);
                }
            }
        };
        addToFront(readSelectionWindow);
    }
    private void closeAnkhWindow(){
        if(ankhSelectionWindow!=null&&ankhSelectionWindow.parent!=null)ankhSelectionWindow.hide();
        ankhSelectionWindow=null;
    }
    private boolean currentAnkh(String stream,long generation,int token){
        return shown!=null&&!disconnected&&!shown.getBoolean("paused")&&stream.equals(shown.getString("stream"))
                &&generation==shown.getLong("floorGeneration")&&token>0&&shown.getInt("ankhOfferToken")==token;
    }
    private abstract class AnkhWindow extends WndOptions{
        final String stream;final long generation;final int token;
        AnkhWindow(String title,String message,String... choices){
            super(title,message,choices);stream=shown.getString("stream");generation=shown.getLong("floorGeneration");token=shown.getInt("ankhOfferToken");
        }
        boolean current(){return currentAnkh(stream,generation,token);}
        @Override protected boolean optionCurrent(int index){return current();}
        @Override public void update(){super.update();if(!current())hide();}
    }
    private void showAnkh(AnkhWindow window){closeAnkhWindow();ankhSelectionWindow=window;addToFront(window);}
    private void ankhMenu(){
        if(shown==null||shown.getInt("ankhOfferToken",0)<=0||shown.getBoolean("paused")||disconnected)return;
        boolean expired=shown.getBoolean("ankhExpired"),confirmed=shown.getBoolean("ankhConfirmed");
        String msg=expired?"救援窗口已结束。选择最多两件物品复活，其他物品必须回到倒地点拾取遗失背包。":
                "优先等待队友救援。若救援失败，将消耗本人的复活十字架，在同层安全位置复活，并在倒地点留下遗失背包。";
        if(confirmed)msg+="\n已确认保留物品，仍可放弃或更改选择。";
        showAnkh(new AnkhWindow("复活十字架",msg,confirmed?"更改保留物品":"选择保留物品","放弃复活十字架","稍后处理"){
            @Override protected void onSelect(int index){
                if(!current())return;
                if(index==0)ankhKeeper(-1,0);
                else if(index==1)showAnkh(new AnkhWindow("放弃复活十字架","放弃不会消耗十字架；剩余救援时间仍有效。若救援失败，将进入失落状态。","确认放弃","返回"){
                    @Override protected void onSelect(int i){if(current()){if(i==0)send(Kind.ANKH_DECLINE,-1,0);else ankhMenu();}}
                });
            }
        });
    }
    private String ankhItemName(int handle){
        if(handle==0)return "不保留";
        for(JsonValue item:shown.get("inventory"))if(item.getInt("handle")==handle)return item.getString("displayName");
        return null;
    }
    private boolean ankhKeeperAvailable(int handle){
        if(handle==0)return true;
        for(JsonValue candidate:shown.get("ankhKeepHandles"))if(candidate.asInt()==handle)return true;
        return false;
    }
    private void ankhKeeper(final int first,int requestedPage){
        if(shown==null||shown.getInt("ankhOfferToken",0)<=0||disconnected)return;
        java.util.ArrayList<Integer> handles=new java.util.ArrayList<>();
        for(JsonValue h:shown.get("ankhKeepHandles")){
            int id=h.asInt();if(id!=first&&ankhItemName(id)!=null)handles.add(id);
        }
        final int page=Math.max(0,Math.min(requestedPage,Math.max(0,(handles.size()-1)/6)));
        final java.util.ArrayList<Integer> keeperRows=new java.util.ArrayList<>();
        java.util.ArrayList<String> labels=new java.util.ArrayList<>();
        for(int n=page*6;n<Math.min(handles.size(),page*6+6);n++){int h=handles.get(n);keeperRows.add(h);labels.add(ankhItemName(h));}
        keeperRows.add(0);labels.add("不保留");
        final int prev=page>0?labels.size():-1;if(prev>=0)labels.add("上一页");
        final int next=(page+1)*6<handles.size()?labels.size():-1;if(next>=0)labels.add("下一页");
        labels.add("返回");
        showAnkh(new AnkhWindow(first<0?"保留第一件物品":"保留第二件物品",
                "最多保留两件原有物品。其他物品将由遗失背包锁定。",labels.toArray(new String[0])){
            @Override protected void onSelect(int index){
                if(!current())return;
                if(index==prev){ankhKeeper(first,page-1);return;}
                if(index==next){ankhKeeper(first,page+1);return;}
                if(index>=keeperRows.size()){ankhMenu();return;}
                int selected=keeperRows.get(index);
                if(!ankhKeeperAvailable(selected)){ankhMenu();return;}
                if(first<0){ankhKeeper(selected,0);return;}
                ankhConfirm(first,selected);
            }
        });
    }
    private void ankhConfirm(final int first,final int second){
        String a=ankhItemName(first),b=ankhItemName(second);
        if(a==null||b==null){ankhMenu();return;}
        showAnkh(new AnkhWindow("确认复活","保留："+a+"、"+b+"。仅在无法完成队友救援时消耗十字架。","确认","返回"){
            @Override protected void onSelect(int index){
                if(!current())return;
                if(index==0&&ankhKeeperAvailable(first)&&ankhKeeperAvailable(second))send(Kind.ANKH_CONFIRM,first,second);
                else ankhMenu();
            }
        });
    }
    private void itemMenu(String field){
        clearPath();
        if(shown==null)return;
        if(shown.getInt("ankhOfferToken",0)>0)ankhMenu();
        else if(shown.getInt("pendingScrollToken",0)>0)pendingReadMenu();
        else addToFront(new WndCoopNativeItems(this,field,0));
    }
    private static Totals totals(JsonValue v){return new Totals(v.getLong("dealt"),v.getLong("taken"),v.getLong("shieldAbsorbed"),v.getLong("otherLoss"));}
    private WndCoopCombatStats.Report report(){
        if(shown==null)return null;
        Totals[] run=new Totals[2],floor=new Totals[2];
        for(int i=0;i<2;i++){JsonValue p=player(shown,i);if(p==null)return null;run[i]=totals(p.get("runCombat"));floor[i]=totals(p.get("floorCombat"));}
        return new WndCoopCombatStats.Report(shown.getString("stream"),shown.getLong("revision"),shown.getInt("depth"),new String[]{"玩家 1","玩家 2"},floor,run);
    }
    private void connectionMenu(){
        clearPath();
        addToFront(new WndOptions("联机连接","重连使用本次席位令牌。离开会暂停队伍，服务端不会推进你的回合。","重新连接","退出联机","返回"){
            @Override protected void onSelect(int index){
                if(index==0){if(client!=null)client.close();client=session.open();shown=null;lastReadToken=0;lastAnkhToken=0;closeAnkhWindow();pending=-1;clearPath();motions.clear();zapFlashes.clear();zapHandle=-1;disconnected=false;notice="正在重连";rebuildMap();}
                if(index==1)ShatteredPixelDungeon.switchNoFade(TitleScene.class);
            }
        });
    }
    @Override public void onPause(){
        // No held or pathing intent should continue after losing the foreground.
        clearPath();
        if(client!=null&&client.ready()&&!disconnected)send(Kind.CANCEL,-1,0);
        super.onPause();
    }
    @Override protected void onBackPressed(){if(zapHandle>=0||goal>=0)cancelAction();else moreMenu();}
    @Override public void destroy(){if(client!=null)client.close();session=null;super.destroy();}
}
