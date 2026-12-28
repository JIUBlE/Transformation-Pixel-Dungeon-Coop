package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.actors.CoopShopBook.Category;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopShopBook.OfferView;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopShopBook.SaleView;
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
import java.util.function.IntPredicate;
import java.util.function.Supplier;

/** Native catalogue window. The renderer only submits authority offer IDs;
 * it never collects items, changes prices, or deducts wallet balances itself.
 * Full-game transport/HUD must provide the accepted-frame and input adapters. */
public final class WndCoopShop extends Window {
    private static final int WIDTH=126, PAGE_SIZE=4;
    private final Supplier<Frame> frames;
    private final IntPredicate buyOffer,sellOffer;
    private final int shopId;
    private final ArrayList<Gizmo> widgets=new ArrayList<>();
    private Frame shown;
    private int page;
    private enum Tab { PERSONAL, SHARED, SELL }
    private Tab tab=Tab.PERSONAL;
    private boolean pending;

    public WndCoopShop(int shopId,Supplier<Frame> frames,IntPredicate buyOffer,IntPredicate sellOffer){
        super();
        if(shopId<=0)throw new IllegalArgumentException("merchant");
        this.shopId=shopId;this.frames=Objects.requireNonNull(frames);
        this.buyOffer=Objects.requireNonNull(buyOffer);this.sellOffer=Objects.requireNonNull(sellOffer);
        rebuild(frames.get());
    }
    @Override public void update(){
        super.update();
        Frame next=frames.get();
        if(shown!=null&&next!=null&&(!shown.stream.equals(next.stream)||shown.slot!=next.slot)){hide();return;}
        if(next!=shown&&(next==null||shown==null||next.revision!=shown.revision
                ||next.inputEpoch!=shown.inputEpoch||next.paused!=shown.paused||next.gold!=shown.gold)){
            pending=false;rebuild(next);
        }
    }
    private void widget(Gizmo g){widgets.add(g);add(g);}
    private RenderedTextBlock text(String value,float x,float y,int size,int color,int maxWidth){
        RenderedTextBlock t=PixelScene.renderTextBlock(value,size);t.maxWidth(maxWidth);t.hardlight(color);t.setPos(x,y);widget(t);return t;
    }
    private void strip(float x,float y,float width,float height,int color){
        ColorBlock b=new ColorBlock(width,height,color);b.x=x;b.y=y;widget(b);
    }
    private void button(String label,float x,float y,float w,float h,boolean enabled,Runnable action){
        RedButton b=new RedButton(label,7){@Override protected void onClick(){action.run();}};
        b.setRect(x,y,w,h);b.enable(enabled);widget(b);
    }
    private void switchTab(Tab next){tab=next;page=0;rebuild(frames.get());}
    private void submit(IntPredicate sender,int id){
        if(!pending&&sender.test(id)){pending=true;rebuild(frames.get());}
    }
    private float row(float y,String name,int image,int price,boolean allowed,int color,int textColor,Runnable action){
        RenderedTextBlock item=PixelScene.renderTextBlock(name,7);
        item.maxWidth(65);
        float rowHeight=Math.max(22,item.height()+8);
        strip(0,y,WIDTH,rowHeight,color);
        ItemSprite sprite=new ItemSprite(image);sprite.x=1;sprite.y=y+3;widget(sprite);
        item.hardlight(textColor);item.setPos(19,y+4);widget(item);
        button(Integer.toString(price),87,y+(rowHeight-17)/2,39,17,allowed&&!pending,action);
        return y+rowHeight+2;
    }
    private void rebuild(Frame f){
        for(Gizmo w:widgets){erase(w);w.destroy();} widgets.clear();shown=f;
        text("商店",0,0,9,TITLE_COLOR,42);
        ItemSprite goldIcon=new ItemSprite(ItemSpriteSheet.GOLD);goldIcon.x=52;goldIcon.y=-2;widget(goldIcon);
        text(f==null?"—":Integer.toString(f.gold),70,2,8,TITLE_COLOR,56);
        button("个人扩容",0,14,41,16,tab!=Tab.PERSONAL,()->switchTab(Tab.PERSONAL));
        button("公共库存",43,14,41,16,tab!=Tab.SHARED,()->switchTab(Tab.SHARED));
        button("出售",86,14,40,16,tab!=Tab.SELL,()->switchTab(Tab.SELL));
        ArrayList<OfferView> buys=new ArrayList<>();
        ArrayList<SaleView> sales=new ArrayList<>();
        if(f!=null){
            if(tab==Tab.SELL){
                for(SaleView sale:f.shopSales)if(sale.shopId==shopId)sales.add(sale);
            }else{
                for(OfferView o:f.shopOffers)if(o.shopId==shopId&&(o.category==Category.PERSONAL_BAG)==(tab==Tab.PERSONAL))buys.add(o);
                // Recover sold items without paging through the whole catalogue.
                buys.sort((a,b)->Boolean.compare(b.category==Category.SHARED_BUYBACK,a.category==Category.SHARED_BUYBACK));
            }
        }
        int size=tab==Tab.SELL?sales.size():buys.size();
        page=Math.min(page,Math.max(0,(size-1)/PAGE_SIZE));
        String hint=tab==Tab.PERSONAL?"每种背包本人限购一次":tab==Tab.SELL?"出售本人未装备的普通物品":"全队共享库存 · 原价回购";
        RenderedTextBlock subtitle=text(hint,1,33,6,0xC2B79C,WIDTH-2);
        float y=subtitle.bottom()+3;
        if(size==0){
            text(f==null?"尚未收到商店库存":tab==Tab.SELL?"靠近商人后查看可出售物品":"当前没有可售商品",2,y,7,WHITE,WIDTH-4);y+=20;
        }else for(int i=page*PAGE_SIZE;i<Math.min(size,(page+1)*PAGE_SIZE);i++){
            if(tab==Tab.SELL){
                SaleView sale=sales.get(i);
                String label=sale.stackQuantity>1?(sale.quantity==1?"卖1件：":"全卖："):"出售：";
                y=row(y,label+sale.displayName,sale.image,sale.price,sale.canSellHere,
                        0xFF392D25,0xECD5A6,()->submit(sellOffer,sale.id));
            }else{
                OfferView o=buys.get(i);
                boolean personal=o.category==Category.PERSONAL_BAG,returned=o.category==Category.SHARED_BUYBACK;
                y=row(y,(returned?"回购：":"")+o.displayName,o.image,o.price,o.canBuyHere,
                        personal?0xFF293737:returned?0xFF263B30:0xFF302B23,
                        personal?0xB8E1D7:returned?0xC5E2BD:WHITE,()->submit(buyOffer,o.id));
            }
        }
        int pages=Math.max(1,(size+PAGE_SIZE-1)/PAGE_SIZE);
        if(pages>1){
            button("上一页",0,y,43,15,page>0,()->{page--;rebuild(frames.get());});
            text((page+1)+"/"+pages,52,y+4,7,WHITE,30);
            button("下一页",83,y,43,15,page+1<pages,()->{page++;rebuild(frames.get());});y+=17;
        }
        if(pending){text("等待交易确认…",0,y,6,0xC8B990,WIDTH);y+=10;}
        button("关闭",0,y,WIDTH,15,true,this::hide);
        resize(WIDTH,(int)Math.ceil(y+16));
    }
}
