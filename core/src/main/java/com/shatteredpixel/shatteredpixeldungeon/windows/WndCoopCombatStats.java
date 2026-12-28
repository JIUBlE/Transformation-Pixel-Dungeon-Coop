package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.actors.CoopCombatStats.Totals;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWorldJournal.Frame;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Gizmo;

import java.util.ArrayList;
import java.util.Objects;
import java.util.function.Supplier;

/** Native pixel-window contribution panel. No command or simulation time is spent.
 * The full-game adapter consumes immutable authority frames; the legacy trial supplies
 * its own read-only totals to the same visual component. */
public final class WndCoopCombatStats extends Window {
    private static final int WIDTH=120;
    private static final int[] PLAYER_COLORS={0xE4BE73,0x82C9DB};
    private static final int[] PLAYER_FILLS={0xFFA77836,0xFF367C8D};
    private final Supplier<Report> source;
    private final ArrayList<Gizmo> widgets=new ArrayList<>();
    private Report shown;
    private boolean completeRun;

    public static final class Report {
        public final String stream;
        public final long revision;
        public final int depth;
        private final String[] names;
        private final Totals[] floor, run;
        public Report(String stream,long revision,int depth,String[] names,Totals[] floor,Totals[] run) {
            if(names.length!=2||floor.length!=2||run.length!=2)throw new IllegalArgumentException("Two players");
            this.stream=Objects.requireNonNull(stream);this.revision=revision;this.depth=depth;
            this.names=names.clone();this.floor=floor.clone();this.run=run.clone();
            for(int i=0;i<2;i++){Objects.requireNonNull(this.names[i]);Objects.requireNonNull(this.floor[i]);Objects.requireNonNull(this.run[i]);}
        }
        public static Report from(Frame f) {
            if(f==null)return null;
            return new Report(f.stream,f.revision,f.depth,new String[]{"玩家 1","玩家 2"},
                    new Totals[]{f.player(0).floorCombat,f.player(1).floorCombat},
                    new Totals[]{f.player(0).runCombat,f.player(1).runCombat});
        }
    }

    public WndCoopCombatStats(Supplier<Report> source) {
        super();
        this.source=Objects.requireNonNull(source);
        rebuild(source.get());
    }

    /** A future full-game HUD can use the replica's latest accepted immutable frame. */
    public static WndCoopCombatStats forFrames(Supplier<Frame> frames) {
        return new WndCoopCombatStats(()->Report.from(frames.get()));
    }

    @Override public void update(){
        super.update();
        Report now=source.get();
        if(shown==null?now!=null:now==null||!shown.stream.equals(now.stream)||shown.revision!=now.revision)rebuild(now);
    }

    private void widget(Gizmo g){widgets.add(g);add(g);}
    private void clearWidgets(){
        for(Gizmo w:widgets){erase(w);w.destroy();}
        widgets.clear();
    }
    private RenderedTextBlock text(String content,float x,float y,int size,int color,int maxWidth){
        RenderedTextBlock t=PixelScene.renderTextBlock(content,size);
        t.maxWidth(maxWidth);t.hardlight(color);t.setPos(x,y);widget(t);return t;
    }
    private void block(float x,float y,float width,float h,int color){
        if(width<=0||h<=0)return;
        ColorBlock b=new ColorBlock(width,h,color);b.x=x;b.y=y;widget(b);
    }
    private void button(String label,float x,float y,float w,float h,Runnable action){
        RedButton b=new RedButton(label,7){@Override protected void onClick(){action.run();}};
        b.setRect(x,y,w,h);widget(b);
    }
    private static String shortName(String value){
        int count=value.codePointCount(0,value.length());
        return count<=7?value:value.substring(0,value.offsetByCodePoints(0,6))+"…";
    }
    private static String number(long n){
        if(n<1000000)return Long.toString(n);
        // Keep very large run counters inside the small native pixel viewport.
        String[] units={"M","B","T","P","E"};
        double scaled=n/1e6;int unit=0;
        while(scaled>=1000 && unit+1<units.length){scaled/=1000;unit++;}
        return String.format(java.util.Locale.ROOT,"%.2f%s",scaled,units[unit]);
    }
    private static float share(long n,long other){
        double sum=(double)n+(double)other;
        return sum<=0?0:(float)(n/sum);
    }
    private float category(String title,int icon,Report r,long[] values,float y){
        block(0,y,WIDTH,39,0xFF292722);
        block(0,y,WIDTH,1,0xFF65523A);
        ItemSprite sprite=new ItemSprite(icon);
        sprite.x=3;sprite.y=y+1;widget(sprite);
        text(title,20,y+3,8,TITLE_COLOR,WIDTH-24);
        for(int i=0;i<2;i++){
            float row=y+16+i*10;
            text(shortName(r.names[i]),3,row,6,PLAYER_COLORS[i],45);
            RenderedTextBlock amount=text(number(values[i]),0,row,6,WHITE,42);
            amount.setPos(WIDTH-4-amount.width(),row);
            block(47,row+1,38,5,0xFF151512);
            block(47,row+1,Math.round(38*share(values[i],values[1-i])),5,PLAYER_FILLS[i]);
        }
        return y+42;
    }
    private float detail(String label,Report r,long[] values,float y){
        text(label,1,y,6,0xCCC3AC,47);
        for(int i=0;i<2;i++){
            RenderedTextBlock t=text(number(values[i]),0,y,6,PLAYER_COLORS[i],35);
            t.setPos((i==0?83:119)-t.width(),y);
        }
        return y+9;
    }
    private void rebuild(Report report){
        clearWidgets();shown=report;
        text("战斗贡献",0,0,9,TITLE_COLOR,WIDTH);
        if(report==null){
            text("统计暂不可用",0,15,7,WHITE,WIDTH);
            button("关闭",0,29,WIDTH,16,this::hide);resize(WIDTH,45);return;
        }
        button(completeRun?"本局累计 · 切换":"第 "+report.depth+" 层 · 切换",0,13,WIDTH,15,()->{
            completeRun=!completeRun;rebuild(source.get());
        });
        Totals[] v=completeRun?report.run:report.floor;
        float y=31;
        y=category("输出",ItemSpriteSheet.SWORD,report,new long[]{v[0].dealt,v[1].dealt},y);
        y=category("承伤",ItemSpriteSheet.ROUND_SHIELD,report,new long[]{v[0].taken,v[1].taken},y);
        y=detail("护盾吸收",report,new long[]{v[0].shieldAbsorbed,v[1].shieldAbsorbed},y);
        y=detail("其他损失",report,new long[]{v[0].otherLoss,v[1].otherLoss},y);
        RenderedTextBlock explain=text("实际生命与护盾损失；不含过量击杀。其他损失含环境及未归属伤害。",0,y+1,6,0xB7AA91,WIDTH);
        y=explain.bottom()+3;
        button("关闭",0,y,WIDTH,15,this::hide);
        resize(WIDTH,(int)Math.ceil(y+16));
    }
}
