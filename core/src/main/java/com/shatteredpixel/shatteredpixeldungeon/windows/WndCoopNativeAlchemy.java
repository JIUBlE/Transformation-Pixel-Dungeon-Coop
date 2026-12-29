package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import java.util.ArrayList;

/** Exact, private material choices from the current authority catalogue. */
public final class WndCoopNativeAlchemy extends Window {
    private static final int W=130,PAGE=3;
    private final CoopNativeScene scene;
    private final int filter,page;
    private final String stream;
    private final long generation,epoch;
    private final ArrayList<JsonValue> rows=new ArrayList<>();
    public static boolean includes(JsonValue p,int id){
        for(JsonValue i:p.get("materials"))if(i.asInt()==id)return true;
        return false;
    }
    public WndCoopNativeAlchemy(CoopNativeScene scene,int filter,int requested){
        this.scene=scene;this.filter=filter;
        JsonValue f=scene.frame();
        stream=f.getString("stream");generation=f.getLong("floorGeneration");epoch=f.getLong("inputEpoch");
        JsonValue plans=f.get("alchemyPlans");
        if(plans!=null)for(JsonValue p:plans)if(filter<0||includes(p,filter))rows.add(p);
        page=Math.max(0,Math.min(requested,Math.max(0,(rows.size()-1)/PAGE)));
        text("组合炼金",0,1,W,9,TITLE_COLOR);
        text("共享炼金能量："+f.getInt("energy"),0,14,W,8,0xCDEAFF);
        int y=27;
        if(f.getInt("alchemyToolkitEnergy",-1)>=0){
            text("个人神器："+f.getInt("alchemyToolkitEnergy"),0,y-1,W,8,0xD8C9FF);y+=12;
        }
        if(f.getBoolean("alchemyReasonAllowed",false)){
            button("消耗5理智 · +1共享能量",0,y,W,18,true,()->confirmReason());y+=21;
        }
        if(rows.isEmpty()){text("当前背包没有可用的组合配方。",0,y,W,7,0xBBBBBB);y+=18;}
        for(int i=page*PAGE;i<Math.min(rows.size(),(page+1)*PAGE);i++){
            JsonValue plan=rows.get(i);
            RenderedTextBlock title=text(plan.getString("name"),0,y,94,8,TITLE_COLOR);
            int cost=plan.getInt("cost");
            button(cost+"能量",94,y,36,18,cost<=wallet(f),()->confirm(plan));
            RenderedTextBlock ingredients=text(materials(f,plan),0,y+(int)Math.ceil(title.height())+2,92,7,0xDDDDDD);
            int rowHeight=Math.max(22,(int)Math.ceil(title.height()+ingredients.height())+5);
            y+=rowHeight;
        }
        button("上一页",0,y,44,17,page>0,()->replace(page-1));
        text((page+1)+"/"+Math.max(1,(rows.size()+PAGE-1)/PAGE),49,y+4,32,7,0xBBBBBB);
        button("下一页",86,y,44,17,(page+1)*PAGE<rows.size(),()->replace(page+1));
        y+=19;button("返回背包",0,y,W,17,true,()->{hide();scene.addToFront(new WndCoopNativeItems(scene,"inventory",0));});
        resize(W,y+19);
    }
    static long wallet(JsonValue f){return (long)f.getInt("energy")+Math.max(0,f.getInt("alchemyToolkitEnergy",-1));}
    private static String split(JsonValue f,int cost){
        int personal=Math.min(cost,Math.max(0,f.getInt("alchemyToolkitEnergy",-1)));
        return (personal>0?"个人神器："+personal+"\n":"")+"共享能量："+(cost-personal);
    }
    private static String materials(JsonValue f,JsonValue plan){
        StringBuilder b=new StringBuilder();
        for(JsonValue part:plan.get("materials"))for(JsonValue item:f.get("inventory"))if(item.getInt("handle")==part.asInt()){
            if(b.length()>0)b.append(" + ");b.append(item.getString("displayName"));break;
        }
        return b.toString();
    }
    private boolean current(JsonValue f){
        return f!=null&&stream.equals(f.getString("stream"))&&generation==f.getLong("floorGeneration")
                &&epoch==f.getLong("inputEpoch")&&f.getBoolean("alchemyAvailable",false)&&!f.getBoolean("paused",false);
    }
    private JsonValue live(JsonValue original){
        JsonValue f=scene.frame();if(!current(f))return null;
        for(JsonValue p:f.get("alchemyPlans"))if(p.getInt("id")==original.getInt("id")&&p.getInt("cost")==original.getInt("cost"))return p;
        return null;
    }
    private void confirm(JsonValue plan){
        JsonValue now=live(plan);
        if(now==null||now.getInt("cost")>wallet(scene.frame())){replace(page);return;}
        scene.addToFront(new WndOptions(now.getString("name"),"消耗："+materials(scene.frame(),now)+"\n"+split(scene.frame(),now.getInt("cost")),"制作","取消"){
            @Override protected void onSelect(int i){
                if(i!=0)return;
                JsonValue exact=live(plan);
                if(exact!=null&&exact.getInt("cost")<=wallet(scene.frame())
                        &&scene.send(Kind.ALCHEMY_PLAN,exact.getInt("id"),exact.getInt("cost")+1))WndCoopNativeAlchemy.this.hide();
                else if(current(scene.frame()))WndCoopNativeAlchemy.this.replace(page);
            }
        });
    }
    private void confirmReason(){
        JsonValue f=scene.frame();
        if(!current(f)||!f.getBoolean("alchemyReasonAllowed",false))return;
        scene.addToFront(new WndOptions("理智炼金","消耗本人5理智，增加全队1炼金能量。","转换","取消"){
            @Override protected void onSelect(int i){
                JsonValue now=scene.frame();
                if(i==0&&current(now)&&now.getBoolean("alchemyReasonAllowed",false)
                        &&scene.send(Kind.ALCHEMY_REASON,-1,0))WndCoopNativeAlchemy.this.hide();
            }
        });
    }
    private void replace(int p){hide();if(current(scene.frame()))scene.addToFront(new WndCoopNativeAlchemy(scene,filter,p));}
    @Override public void update(){super.update();if(!current(scene.frame()))hide();}
    private RenderedTextBlock text(String str,float x,float y,int width,int size,int color){
        RenderedTextBlock t=PixelScene.renderTextBlock(str,size);t.maxWidth(width);t.hardlight(color);t.setPos(x,y);add(t);return t;
    }
    private void button(String label,int x,int y,int w,int h,boolean enabled,Runnable click){
        RedButton b=new RedButton(label,7){@Override protected void onClick(){click.run();}};
        b.setRect(x,y,w,h);b.enable(enabled);add(b);
    }
}
