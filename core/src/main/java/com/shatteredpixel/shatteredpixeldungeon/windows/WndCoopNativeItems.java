package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.*;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import java.util.ArrayList;

/** Private inventory and server-priced shared shop, using original item atlas. */
public final class WndCoopNativeItems extends Window {
    private static final int W=130,PAGE=4;
    private final CoopNativeScene scene;
    private final String field,stream;
    private final int page;
    private final long generation;
    private final JsonValue snapshot;
    public WndCoopNativeItems(CoopNativeScene scene,String field,int requested){
        this.scene=scene;this.field=field;snapshot=scene.frame();
        stream=snapshot.getString("stream");generation=snapshot.getLong("floorGeneration");
        JsonValue list=snapshot.get(field);
        page=Math.max(0,Math.min(requested,Math.max(0,(list.size-1)/PAGE)));
        boolean bag=field.equals("inventory"),sales=field.equals("shopSales");
        text(bag?"个人背包":sales?"出售":"商店 · 金币 "+snapshot.getInt("gold"),0,1,W,9,TITLE_COLOR);
        if(bag){
            int points=0;
            for(JsonValue n:snapshot.get("talentPoints"))points+=n.asInt();
            button("天赋 · "+points+"点",76,0,54,15,true,()->{hide();scene.showTalents();});
        }
        int y=16;
        if(bag&&snapshot.getBoolean("alchemyAvailable",false)){
            text("共享能量："+snapshot.getInt("energy"),0,y,74,8,0xDDE8FF);
            button("组合炼金",76,y,54,15,true,()->{hide();scene.addToFront(new WndCoopNativeAlchemy(scene,-1,0));});y+=17;
            if(snapshot.getInt("alchemyToolkitEnergy",-1)>=0){
                text("个人神器："+snapshot.getInt("alchemyToolkitEnergy"),0,y,W,8,0xD8C9FF);y+=12;
            }
        }
        if(bag&&snapshot.getInt("divinationSerial",0)>0){
            button("占卜结果",0,y,W,15,true,()->{hide();scene.showDivination();});y+=17;
        }
        if(!bag){
            button("购买",0,y,64,16,!sales?false:true,()->replace("shopOffers",0));
            button("出售",66,y,64,16,!sales,()->replace("shopSales",0));y+=18;
        }
        if(list.size==0){text(bag?"背包暂无物品":"靠近商人查看商品",0,y,W,7,0xBBBBBB);y+=18;}
        for(int i=page*PAGE;i<Math.min(list.size,(page+1)*PAGE);i++){
            JsonValue row=list.get(i);
            ItemSprite icon=new ItemSprite(row.getInt("image"),row.getBoolean("sprayConcentrated",false)
                    ?com.shatteredpixel.shatteredpixeldungeon.items.weapon.SprayGun.coopConcentratedGlow():null);icon.x=1;icon.y=y+2;add(icon);
            String name=row.getString("displayName")+" ×"+row.getInt("quantity");
            if(bag){
                if(row.getBoolean("equipped"))name+=" [装备]";
                int sealLevel=row.getInt("sealLevel",-1);
                if(sealLevel>=0)name+=" [印记"+(sealLevel>0?"+"+sealLevel:"")+"]";
                if(row.getFloat("missileDurability",-1)>=0&&row.getFloat("missileUseCost",-1)>0)name+=" · "+(int)Math.ceil(row.getFloat("missileDurability")/row.getFloat("missileUseCost"))+" 次";
                if(row.getInt("abilityCharges",-1)>=0)name+=" · 技 "+row.getInt("abilityCharges")+"/"+row.getInt("abilityMaxCharges")+(row.getFloat("abilityCost")==0?" 免费":"");
                if(row.getInt("tomeCharge",-1)>=0)name+=" · 圣典 "+row.getInt("tomeCharge")+"/"+row.getInt("tomeMaxCharge");
                if(row.getInt("keyCharge",-1)>=0)name+=" · "+row.getInt("keyCharge")+"/"+row.getInt("keyCap");
                if(row.getInt("beaconCharge",-1)>=0)name+=" · "+row.getInt("beaconCharge")+"/"+row.getInt("beaconCap")
                        +(row.getInt("beaconMarkerDepth",-1)>0?" · 道标"+row.getInt("beaconMarkerDepth")+"层":"");
                if(row.getInt("eyeCharge",-1)>=0)name+=" · "+row.getInt("eyeCharge")+"%"+(row.getInt("eyeDodges",-1)>=0?" · "+row.getInt("eyeDodges")+"/"+row.getInt("eyeCapacity"):"");
                if(row.getInt("armbandCharge",-1)>=0)name+=" · "+row.getInt("armbandCharge")+"/"+row.getInt("armbandMaxCharge");
                if(row.getInt("shurikenCharge",-1)>=0)name+=" · "+row.getInt("shurikenCharge")+"枚";
                if(row.getInt("tattekiBombs",-1)>0)name+=" · "+row.getInt("tattekiBombs")+" 发";
                if(row.getInt("sprayCharge",-1)>=0)name+=" · "+row.getInt("sprayCharge")+"/"+row.getInt("sprayCap");
                if(row.getInt("talismanCharge",-1)>=0)name+=" · "+row.getInt("talismanCharge")+"%";
                if(row.getInt("toolkitCharge",-1)>=0)name+=" · "+row.getInt("toolkitCharge")+"能量"
                        +(row.getInt("toolkitWarmup",-1)>=0&&row.getInt("toolkitWarmup")<100?" · 预热"+row.getInt("toolkitWarmup")+"%":"");
                if(row.getInt("chainsCharge",-1)>=0)name+=" · "+row.getInt("chainsCharge")+"/"+row.getInt("chainsSoftCap");
                if(row.getInt("hornCharge",-1)>=0)name+=" · "+row.getInt("hornCharge")+"/"+row.getInt("hornMaxCharge");
                if(row.getInt("hourglassCharge",-1)>=0)name+=" · "+row.getInt("hourglassCharge")+"/"+row.getInt("hourglassMaxCharge");
                if(row.getInt("capeCharge",-1)>=0)name+=" · "+row.getInt("capeCharge")+"%";
                if(row.getInt("cloakCharge",-1)>=0)name+=" "+row.getInt("cloakCharge")+"/"+row.getInt("cloakMaxCharge");
                if(row.getBoolean("wandChargesKnown",false))name+=" "+row.getInt("wandCharges")+"/"+row.getInt("wandMaxCharges");
                if(row.getBoolean("levelKnown")&&row.getInt("displayedLevel")!=0)name+=" ("+(row.getInt("displayedLevel")>0?"+":"")+row.getInt("displayedLevel")+")";
                if(row.getBoolean("curseKnown")&&row.getBoolean("cursed"))name+=" [诅咒]";
                if(row.getInt("strengthRequirement",-1)>=0)name+=" · 力量"+(row.getBoolean("levelKnown")&&row.getBoolean("curseKnown")?"需求":"估计")+" "+row.getInt("strengthRequirement");
            }else if(!sales&&("PERSONAL_BAG".equals(row.getString("category"))||"PERSONAL_TINCTURE".equals(row.getString("category"))))name+=" [个人]";
            RenderedTextBlock desc=text(name,20,y+2,74,7,0xF2DABA);
            int rh=Math.max(24,(int)Math.ceil(desc.height())+5);
            boolean allowed=bag||row.getBoolean(sales?"canSellHere":"canBuyHere")||!sales&&row.getInt("stealQuote",0)>0;
            button(bag?"操作":!sales&&!row.getBoolean("canBuyHere")&&row.getInt("stealQuote",0)>0?"偷窃":Integer.toString(row.getInt("price")),96,y+3,34,18,allowed,()->select(row));
            y+=rh;
        }
        button("上一页",0,y,45,17,page>0,()->replace(field,page-1));
        text((page+1)+"/"+Math.max(1,(list.size+PAGE-1)/PAGE),48,y+4,34,7,0xBBBBBB);
        button("下一页",85,y,45,17,(page+1)*PAGE<list.size,()->replace(field,page+1));
        resize(W,y+19);
    }
    @Override public void update(){
        super.update();JsonValue f=scene.frame();
        if(f==null||!stream.equals(f.getString("stream"))||generation!=f.getLong("floorGeneration")
                ||!field.equals("inventory")&&snapshot.get("shopOffers").size>0&&f.get("shopOffers").size==0)hide();
    }
    private RenderedTextBlock text(String str,float x,float y,int width,int size,int color){
        RenderedTextBlock t=PixelScene.renderTextBlock(str,size);t.maxWidth(width);t.hardlight(color);t.setPos(x,y);add(t);return t;
    }
    private void button(String label,int x,int y,int w,int h,boolean enabled,Runnable click){
        RedButton b=new RedButton(label,7){@Override protected void onClick(){click.run();}};b.setRect(x,y,w,h);b.enable(enabled);add(b);
    }
    private void replace(String field,int page){hide();scene.addToFront(new WndCoopNativeItems(scene,field,page));}
    private JsonValue live(String field,int id){
        JsonValue latest=scene.frame();
        if(latest==null||!stream.equals(latest.getString("stream"))||generation!=latest.getLong("floorGeneration"))return null;
        for(JsonValue item:latest.get(field))if(item.getInt(field.equals("inventory")?"handle":"id")==id)return item;
        return null;
    }
    /** Open the exact authoritative owner inventory row from a quickslot. */
    public void openHandle(int handle){
        if(!"inventory".equals(field))return;
        JsonValue row=live("inventory",handle);
        if(row!=null)select(row);
    }
    private void select(JsonValue row){
        if(!field.equals("inventory")){
            int id=row.getInt("id");boolean sale=field.equals("shopSales");
            JsonValue current=live(field,id);
            if(current==null){replace(field,page);return;}
            if(!sale&&current.getInt("stealQuote",0)>0){
                final int quote=current.getInt("stealQuote"),chance=current.getInt("stealChancePermille"),cost=current.getInt("stealChargeCost");
                final int price=current.getInt("price");
                ArrayList<String> choices=new ArrayList<>();ArrayList<Runnable> commands=new ArrayList<>();
                if(current.getBoolean("canBuyHere")){
                    choices.add("购买 · "+price+" 金币");
                    commands.add(()->{
                        JsonValue now=live(field,id);
                        if(now!=null&&now.getInt("price")==price&&now.getBoolean("canBuyHere")
                                &&scene.send(Kind.BUY_OFFER,id,0))WndCoopNativeItems.this.hide();
                    });
                }
                String percent=chance==0?"不足0.1%":chance%10==0?(chance/10)+"%":(chance/10)+"."+(chance%10)+"%";
                choices.add("偷窃 · "+percent+" · "+cost+"充能");
                Runnable steal=()->{
                    JsonValue now=live(field,id);
                    if(now!=null&&now.getInt("stealQuote",0)==quote
                            &&scene.send(Kind.STEAL_OFFER,id,quote))WndCoopNativeItems.this.hide();
                };
                // Native guaranteed theft is immediate. Only a risky attempt
                // opens a warning, since both adventurers lose this merchant.
                commands.add(()->{
                    if(chance==1000){steal.run();return;}
                    scene.addToFront(new WndOptions("偷窃商品",
                            current.getString("displayName")+" · 成功率 "+percent+" · 成功消耗 "+cost+" 充能。\n失败会使商人逃跑，两位玩家均失去本店库存与复活服务，且不消耗充能。",
                            "确认偷窃","取消"){
                        @Override protected void onSelect(int i){if(i==0)steal.run();}
                    });
                });
                choices.add("取消");
                scene.addToFront(new WndOptions("商店",current.getString("displayName"),choices){
                    @Override protected void onSelect(int i){if(i>=0&&i<commands.size())commands.get(i).run();}
                });return;
            }
            scene.addToFront(new WndOptions(sale?"出售":"购买",row.getString("displayName")+" · "+row.getInt("price")+" 金币","确认","取消"){
                @Override protected void onSelect(int i){
                    JsonValue now=live(field,id);
                    if(i==0&&now!=null&&now.getInt("price")==row.getInt("price")&&now.getBoolean(sale?"canSellHere":"canBuyHere")){
                        if(scene.send(sale?Kind.SELL_OFFER:Kind.BUY_OFFER,id,0))WndCoopNativeItems.this.hide();
                    }
                }
            });return;
        }
        int id=row.getInt("handle");JsonValue item=live(field,id);if(item==null){replace(field,page);return;}
        ArrayList<String> labels=new ArrayList<>();ArrayList<Runnable> actions=new ArrayList<>();
        int mask=item.getInt("equipSlotMask");
        String[] slots={"主武器","副武器","护甲","戒指","饰品","神器"};
        for(int i=1;i<=slots.length;i++)if((mask&(1<<(i-1)))!=0){
            final int s=i;
            boolean sealChoice=i==3&&(mask&(1<<(ARMOR_TRANSFER_SEAL-1)))!=0;
            labels.add(sealChoice?"仅换护甲（印记留在旧甲）":"装备 · "+slots[i-1]);
            actions.add(()->submit(Kind.EQUIP_ITEM,id,s));
        }
        if((mask&(1<<(ARMOR_TRANSFER_SEAL-1)))!=0){
            labels.add("换甲并迁移印记 · 优先印记刻印");
            actions.add(()->confirmSealTransfer(id,ARMOR_TRANSFER_SEAL));
        }
        if((mask&(1<<(ARMOR_KEEP_NEW_GLYPH-1)))!=0){
            labels.add("换甲并迁移印记 · 优先新甲刻印");
            actions.add(()->confirmSealTransfer(id,ARMOR_KEEP_NEW_GLYPH));
        }
        if(item.getBoolean("classArmorTransferAllowed")){
            labels.add("迁移已觉醒护甲");
            actions.add(()->confirmClassArmorTransfer(id));
        }
        if(item.getBoolean("unequipAllowed")){labels.add("卸下");actions.add(()->submit(Kind.UNEQUIP_ITEM,id,0));}
        if(item.getBoolean("dropAllowed")){
            labels.add("丢弃 1 件");actions.add(()->submit(Kind.DROP_ITEM,id,1));
            if(item.getInt("quantity")>1){labels.add("丢弃全部");actions.add(()->submit(Kind.DROP_ITEM,id,item.getInt("quantity")));}
        }
        int toolkitLevels=item.getInt("toolkitUpgradeLimit",0);
        if(toolkitLevels>0){
            labels.add("神器升级 · 6共享能量");actions.add(()->confirmToolkit(id,1));
            if(toolkitLevels>1){labels.add("神器升级 ×"+toolkitLevels+" · "+toolkitLevels*6+"共享能量");
                actions.add(()->confirmToolkit(id,toolkitLevels));}
        }
        JsonValue costs=item.get("alchemyCosts");
        if(costs!=null&&scene.frame().getBoolean("alchemyAvailable",false)){
            String[] recipes={"奇异药剂","奇异卷轴","转化符石","三枚同种种子炼药","炖肉 ×1","炖肉 ×2","炖肉 ×3"};
            for(int n=0;n<recipes.length;n++){int cost=costs.getInt(n),code=n+1;
                if(cost>=0&&cost<=WndCoopNativeAlchemy.wallet(scene.frame())){labels.add("炼金 · "+recipes[n]+" · "+cost+"能量");actions.add(()->submit(Kind.ALCHEMY_CRAFT,id,code));}
            }
            JsonValue plans=scene.frame().get("alchemyPlans");
            if(plans!=null)for(JsonValue plan:plans)if(WndCoopNativeAlchemy.includes(plan,id)){
                labels.add("查看此材料的组合配方");actions.add(()->{hide();scene.addToFront(new WndCoopNativeAlchemy(scene,id,0));});break;
            }
            int unit=item.getInt("energyPerUnit",0),qty=item.getInt("quantity");
            if(unit>0){labels.add("转化能量 · 1件 (+"+unit+")");actions.add(()->confirmEnergy(id,1,unit));
                if(qty>1){labels.add("转化能量 · 全部 (+"+((long)unit*qty)+")");actions.add(()->confirmEnergy(id,qty,unit));}}
        }
        int stoneCost=item.getInt("royalStoneCost",-1);
        if(stoneCost>0){labels.add("转换附魔符石 · "+stoneCost+"能量");actions.add(()->confirmRoyalStone(id,stoneCost));}
        if(item.getBoolean("stoneEnchantAllowed",false)){labels.add("为装备附魔");actions.add(()->stoneEnchantTargets(id));}
        int ravenCost=item.getInt("ravenInspectCost",0);
        if(ravenCost>0){
            labels.add(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.RAVENS_EYE.title()+" · "+ravenCost+" 理智");
            actions.add(()->scene.addToFront(new WndOptions(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.RAVENS_EYE.title(),
                    Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.Item.class,"eye_prompt")+" · "+ravenCost+" 理智",
                    Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.Item.class,"eye_yes"),
                    Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.Item.class,"eye_no")){
                @Override protected void onSelect(int i){
                    JsonValue liveItem=live("inventory",id);
                    if(i==0&&liveItem!=null&&liveItem.getInt("ravenInspectCost",0)==ravenCost)submit(Kind.RAVENS_INSPECT,id,0);
                }
            }));
        }
        if(item.getBoolean("royalRuneAllowed",false)){labels.add("为王储之戒注入符文");actions.add(()->royalRuneTargets(id));}
        if(item.getBoolean("packageChoiceAllowed",false)){labels.add("打开专属礼包");actions.add(()->packageChoices(id));}
        if(item.getBoolean("sealAffixAllowed",false)){labels.add("缀附纹章");actions.add(()->sealTargets(id));}
        if(item.getBoolean("sealDetachAllowed",false)){labels.add("取下纹章");actions.add(()->submit(Kind.DETACH_SEAL,id,0));}
        if(item.getBoolean("damageGearFixAllowed",false)){
            labels.add(Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.DamageGear.class,"ac_fix"));
            actions.add(()->submit(Kind.FIX_DAMAGE_GEAR,id,0));
        }
        if(item.getBoolean("ankhBlessAllowed",false)){
            labels.add("祝福十字架 · 20滴露水");
            actions.add(()->scene.addToFront(new WndOptions("祝福十字架","消耗本人水袋20滴露水及1回合，祝福后可触发原生濒死复活。","祝福","取消"){
                @Override protected void onSelect(int i){if(i==0)submit(Kind.BLESS_ANKH,id,0);}
            }));
        }
        if(item.getBoolean("torchAllowed",false)){
            labels.add("点燃火把");actions.add(()->submit(Kind.LIGHT_TORCH,id,0));
        }
        if(item.getBoolean("eatAllowed",false)){
            labels.add("食用");actions.add(()->submit(Kind.EAT_RATION,id,0));
        }
        if(item.getBoolean("seedBodyAllowed",false)){
            labels.add("体内种植");actions.add(()->submit(Kind.SEED_BODY,id,0));
        }
        if(item.getBoolean("seedEatAllowed",false)){
            labels.add("食用种子");actions.add(()->submit(Kind.SEED_EAT,id,0));
        }
        if(item.getBoolean("seedPlantAllowed",false)){
            labels.add("种植于脚下");actions.add(()->submit(Kind.SEED_PLANT,id,0));
        }
        if(item.getBoolean("slimeMaterialAllowed",false)){
            labels.add("吞食材料");actions.add(()->submit(Kind.SLIME_MATERIAL,id,0));
        }
        if(item.getBoolean("honeyShatterAllowed",false)){
            labels.add("打碎蜂蜜罐");actions.add(()->scene.addToFront(new WndOptions("打碎蜂蜜罐","蜜蜂仍是野生敌人，可能攻击附近英雄。","打碎","取消"){
                @Override protected void onSelect(int i){if(i==0)submit(Kind.HONEY_SHATTER,id,0);}
            }));
        }
        if(item.getBoolean("honeyThrowAllowed",false)){
            labels.add("投掷蜂蜜罐");actions.add(()->{scene.beginHoneyThrow(id);hide();});
        }
        if(item.getBoolean("honeyEatAllowed",false)){
            labels.add("食用碎罐");actions.add(()->submit(Kind.HONEY_EAT,id,0));
        }
        if(item.getBoolean("masteryPotionAllowed",false)){
            labels.add("饮用并选择装备");actions.add(()->masteryTargets(id,0));
        }
        if(item.getInt("inspirationTierMask",0)!=0){
            labels.add("饮用并选择天赋阶层");actions.add(()->inspirationTiers(id));
        }
        if(item.getBoolean("drinkAllowed")){
            labels.add("饮用");
            if("Waterskin".equals(item.getString("knownType","")))actions.add(()->submit(Kind.DRINK_POTION,id,0));
            else actions.add(()->scene.addToFront(new WndOptions("饮用药水","确认饮用这瓶药水？未知药水可能有负面效果。","饮用","取消"){
                @Override protected void onSelect(int i){if(i==0)submit(Kind.DRINK_POTION,id,0);}
            }));
        }
        if(item.getBoolean("dragonBreathAllowed",false)){
            labels.add("饮用 · 瞄准龙息");actions.add(()->{scene.beginDragonBreath(id);hide();});
        }
        if(item.getBoolean("reclaimTrapAllowed",false)){
            labels.add(Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.spells.Spell.class,"ac_cast"));
            actions.add(()->{scene.beginReclaimTrap(id);hide();});
        }
        if(item.getBoolean("bombThrowAllowed",false)){
            labels.add(Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.class,"ac_lightthrow"));
            actions.add(()->{scene.beginBomb(id);hide();});
        }
        if(item.getBoolean("throwPotionAllowed",item.getBoolean("drinkAllowed"))){
            boolean brew=!item.getBoolean("drinkAllowed");
            String label=brew?"投掷药剂":"投掷药水";
            String warning=brew?"范围效果可能持续或改变地形。注意环境危险和当前友伤设置。确认瞄准？"
                    :"药水可能被浪费，火焰及气体也可能伤及队友。已辨识的无害药水可用来给自己或队友灭火、洗去淤泥。确认瞄准？";
            labels.add(label);actions.add(()->scene.addToFront(new WndOptions(label,warning,"瞄准","取消"){
                @Override protected void onSelect(int i){if(i==0){scene.beginPotion(id,brew);WndCoopNativeItems.this.hide();}}
            }));
        }
        int tomeMask=item.getInt("tomeSpellMask",0);
        if((tomeMask&1)!=0){labels.add("神导之光 · 1");actions.add(()->{scene.beginClericSpell(id,Kind.GUIDING_LIGHT);hide();});}
        if((tomeMask&2)!=0){labels.add("神圣武器 · 2");actions.add(()->{if(scene.castPersonalSpell(id,Kind.HOLY_WEAPON))hide();});}
        if((tomeMask&4)!=0){labels.add("神圣护甲 · 1");actions.add(()->{if(scene.castPersonalSpell(id,Kind.HOLY_WARD))hide();});}
        if((tomeMask&8)!=0){labels.add("神圣祝福 · 1");actions.add(()->{scene.beginClericSpell(id,Kind.BLESS_SPELL);hide();});}
        if(item.getBoolean("droneMakeAllowed",false)){
            labels.add("制造无人机 · "+item.getInt("droneProductionCost")+"充能");actions.add(()->droneMake(id));
        }
        if(item.getBoolean("droneCommandAllowed",false)){
            labels.add("指挥全部自己的无人机");actions.add(()->{scene.beginDroneCommand(id,false);hide();});
            labels.add("回收自己的无人机");actions.add(()->{scene.beginDroneCommand(id,true);hide();});
        }
        if(item.getBoolean("droneUpgradeAllowed",false)||item.getBoolean("droneProgramAllowed",false)){
            labels.add(item.getBoolean("droneUpgradeAllowed",false)?(item.getBoolean("droneProgramAllowed",false)?"投入卷轴 · 强化或录入":"投入升级卷轴 · +2"):"录入指令卷轴");actions.add(()->droneUpgrade(id));
        }
        if(item.getBoolean("beaconSetAllowed",false)){
            labels.add("设定道标");actions.add(()->submit(Kind.BEACON_SET,id,0));
        }
        if(item.getBoolean("beaconReturnAllowed",false)){
            labels.add("返回道标 · 3充能");actions.add(()->submit(Kind.BEACON_RETURN,id,0));
        }
        if(item.getBoolean("keyInsertAllowed",false)){
            labels.add("插入 / 生成障壁");actions.add(()->{scene.beginKey(id);hide();});
        }
        if(item.getBoolean("beaconZapAllowed",false)){
            labels.add("传送 · 1充能");actions.add(()->{scene.beginBeacon(id);hide();});
        }
        if(item.getBoolean("eyeActivateAllowed",false)){
            labels.add("激活 · 瞬间的预知 (20%)");actions.add(()->submit(Kind.ACTIVATE_EYE,id,0));
        }
        if(item.getBoolean("armbandStealAllowed",false)){
            labels.add("扒窃 · 1充能");actions.add(()->{scene.beginArmband(id);hide();});
        }
        if(item.getBoolean("talismanScryAllowed",false)){
            labels.add("占卜 · "+item.getInt("talismanRange")+"格");actions.add(()->{scene.beginScry(id);hide();});
        }
        if(item.getBoolean("chainsCastAllowed",false)){
            labels.add("施放以太锁链");actions.add(()->{scene.beginChains(id);hide();});
        }
        if(item.getInt("hornMealCharges",0)>0){
            labels.add("小吃 · 1");actions.add(()->submit(Kind.HORN_SNACK,id,0));
            labels.add("饱餐 · "+item.getInt("hornMealCharges"));actions.add(()->submit(Kind.HORN_EAT,id,0));
        }
        if(item.getBoolean("hornFeedAllowed",false)){
            labels.add("献祭食物 · "+item.getInt("hornStoredEnergy")+"/300");actions.add(()->hornFoodTargets(id));
        }
        if(item.getBoolean("hourglassStopAllowed",false)){
            labels.add("解除时间冻结");actions.add(()->submit(Kind.HOURGLASS_STOP,id,0));
        }else{
            if(item.getBoolean("hourglassFreezeAllowed",false)){
                labels.add("时间冻结");actions.add(()->submit(Kind.HOURGLASS_FREEZE,id,0));
            }
            if(item.getBoolean("hourglassStasisAllowed",false)){
                labels.add("时间停滞");actions.add(()->submit(Kind.HOURGLASS_STASIS,id,0));
            }
        }
        if(item.getBoolean("capeReleaseAllowed",false)){
            labels.add("释放荆棘");actions.add(()->submit(Kind.RELEASE_CAPE,id,0));
        }
        if(item.getInt("chalicePrickMin",-1)>0){
            labels.add("刺血升级");
            actions.add(()->scene.addToFront(new WndOptions("血之圣杯","刺血将消耗一次行动，并对自己造成 "
                    +item.getInt("chalicePrickMin")+"–"+item.getInt("chalicePrickMax")+" 点原始伤害（护甲等可减免）。可能倒地，倒地不会升级。确定继续？","刺血","取消"){
                @Override protected void onSelect(int i){if(i==0)submit(Kind.PRICK_CHALICE,id,0);}
            }));
        }
        if(item.getBoolean("cloakAllowed",false)){labels.add(item.getBoolean("cloakActive")?"解除隐身":"暗影潜行");actions.add(()->submit(Kind.TOGGLE_CLOAK,id,0));}
        if(item.getBoolean("brawlerAllowed",false)){labels.add(item.getBoolean("brawlerActive")?"解除拳击架势":"开启拳击架势");actions.add(()->{if(scene.castPersonalSpell(id,Kind.WEAPON_ABILITY))hide();});}
        if(item.getBoolean("championSwapAllowed",false)){
            int primary=0,secondary=0;
            for(JsonValue gear:scene.frame().get("inventory")){
                if(gear.getInt("equippedSlot")==1)primary=gear.getInt("handle");
                if(gear.getInt("equippedSlot")==2)secondary=gear.getInt("handle");
            }
            final int main=primary,off=secondary;
            labels.add("交换主副武器");actions.add(()->{
                JsonValue current=live("inventory",id);
                if(current!=null&&current.getBoolean("championSwapAllowed",false)
                        &&scene.send(Kind.CHAMPION_SWAP,main,off))hide();
            });
        }
        if(item.getBoolean("abilityAllowed",false)){labels.add("施展武器技");actions.add(()->{scene.beginWeaponAbility(id);hide();});}
        if(item.getBoolean("throwItemAllowed",false)){
            final boolean well="Waterskin".equals(item.getString("knownType",""));
            final boolean ankh="Ankh".equals(item.getString("knownType",""));
            final String type=item.getString("knownType","");
            final boolean food="Food".equals(type)||"SmallRation".equals(type)||"Pasty".equals(type);
            labels.add(well||ankh?"投向生命之井":food?"瞄准空地投掷":"投向魔法井");
            actions.add(()->{if(well)scene.beginWaterskinWell(id);else if(ankh)scene.beginAnkhWell(id);else if(food)scene.beginGroundThrow(id);else scene.beginGearWell(id);hide();});
        }
        if(item.getBoolean("missileAllowed",false)){labels.add("瞄准投掷");actions.add(()->{scene.beginMissile(id);hide();});}
        if(item.getBoolean("ritualAttackAllowed",false)){
            labels.add(Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger.class,"ac_attack"));
            actions.add(()->{scene.beginRitual(id,false);hide();});
        }
        if(item.getBoolean("ritualStabAllowed",false)){
            labels.add(Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger.class,"ac_stab"));
            actions.add(()->{hide();scene.ritualMenu(id);});
        }
        if(item.getBoolean("sprayAllowed",false)){labels.add("瞄准喷雾");actions.add(()->{scene.beginSpray(id);hide();});}
        if(item.getBoolean("sprayEnergyAllowed",false)){labels.add("装填能量或理智");actions.add(()->submit(Kind.SPRAY_LOAD_ENERGY,id,0));}
        if(item.getBoolean("sprayPotionAllowed",false)){labels.add("装填已辨识药剂");actions.add(()->sprayPotions(id));}
        if(item.getBoolean("shurikenThrowAllowed",false)){labels.add("瞄准投掷手里剑 · 1枚");actions.add(()->{scene.beginShuriken(id);hide();});}
        if(item.getBoolean("tattekiLoadAllowed",false)){labels.add("装填炸弹");actions.add(()->tattekiBombs(id));}
        if(item.getBoolean("tattekiAllowed",false)){labels.add("铁炮瞄准");actions.add(()->{scene.beginTatteki(id);hide();});}
        if(item.getBoolean("bowAllowed",false)){labels.add("拉弓瞄准");actions.add(()->{scene.beginBow(id);hide();});}
        if(item.get("resinApplyOffers")!=null&&item.get("resinApplyOffers").size>0){
            labels.add(Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin.class,"ac_apply"));
            actions.add(()->resinTargets(id));
        }
        if(item.get("staffImbueOffers")!=null&&item.get("staffImbueOffers").size>0){
            labels.add("注入魔杖");actions.add(()->staffImbueTargets(id));
        }
        if(item.getBoolean("zapAllowed",false)){
            labels.add("瞄准施法");actions.add(()->{scene.beginZap(id,item.getString("zapAim","ENEMY"));hide();});
        }
        if(item.getBoolean("unknownScrollAllowed",false)){
            labels.add("阅读未知卷轴");actions.add(()->submit(Kind.READ_SCROLL,id,0));
        }
        if(item.getBoolean("directScrollAllowed",false)){
            labels.add("阅读卷轴");actions.add(()->submit(Kind.READ_SCROLL,id,0));
        }
        if("MetamorphosisPrism".equals(item.getString("knownType",""))&&!prismPool().isEmpty()){
            labels.add("替换职业天赋");actions.add(()->prismSources(id));
        }
        if(item.getBoolean("targetScrollAllowed")){
            labels.add("阅读并选择目标");actions.add(()->scrollTargets(id,item.getString("knownType","")));
        }
        labels.add("返回");actions.add(()->{});
        String details=item.getString("stoneEnchantDetails","");
        if(details.isEmpty())details=item.getString("royalRuneDetails","");
        if(item.getBoolean("sprayConcentrated",false))
            details=Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.weapon.SprayGun.class,"concentrated");
        if(item.getBoolean("staffMeleeBlocked",false))details+=(details.isEmpty()?"":"\n\n")+"此诅咒的战斗效果尚未适配联机，需先解除诅咒才能使用法杖近战。";
        else if("MagesStaff".equals(item.getString("knownType",""))&&item.getBoolean("cursed",false))
            details+=(details.isEmpty()?"":"\n\n")+"如为爆炸诅咒，未审查的药水、连锁炸弹或危险地格会阻止近战；请先改变攻击位置。";
        scene.addToFront(new WndOptions(item.getString("displayName"),details.isEmpty()?"选择物品操作":details,labels){
            @Override protected void onSelect(int i){actions.get(i).run();}
        });
    }
    private void confirmClassArmorTransfer(int id){
        JsonValue selected=live("inventory",id);
        if(selected==null||!selected.getBoolean("classArmorTransferAllowed"))return;
        JsonValue frame=scene.frame();if(frame==null)return;
        int destination=-1;
        for(JsonValue row:frame.get("inventory"))if(row.getInt("equippedSlot")==3)destination=row.getInt("handle");
        if(destination<=0)return;
        final int expected=destination;
        scene.addToFront(new WndOptions("迁移护甲能力",
                "将王冠魔力转移到 "+selected.getString("displayName")+"。旧护甲被摧毁；等级、升级卷轴投入及刻印以新护甲为准，原有破碎印记按原版规则迁移。能力和充能保留。消耗一次行动。",
                "确认迁移","取消"){
            @Override protected void onSelect(int i){
                JsonValue now=live("inventory",id);
                JsonValue dest=live("inventory",expected);
                if(i==0&&now!=null&&now.getBoolean("classArmorTransferAllowed")&&dest!=null&&dest.getInt("equippedSlot")==3)
                    submit(Kind.TRANSFER_CLASS_ARMOR,id,expected);
            }
        });
    }
    private void confirmSealTransfer(int id,int choice){
        scene.addToFront(new WndOptions("迁移破碎印记",
                "印记携带的升级只会移动一次。刻印能否随印记移动取决于你的天赋；若发生刻印冲突，另一刻印可能消失。若新护甲诅咒阻止迁移，仍会装备新甲，印记留在旧甲。",
                "确认换甲","取消"){
            @Override protected void onSelect(int i){if(i==0)submit(Kind.EQUIP_ITEM,id,choice);}
        });
    }
    private void hornFoodTargets(int source){
        JsonValue f=scene.frame();if(f==null)return;
        ArrayList<String> names=new ArrayList<>();ArrayList<Integer> handles=new ArrayList<>();
        for(JsonValue i:f.get("inventory"))if(i.getBoolean("hornFoodEligible",false)){
            names.add(i.getString("displayName")+" ×"+i.getInt("quantity"));handles.add(i.getInt("handle"));
        }
        if(handles.isEmpty()){scene.addToFront(new WndMessage("没有可献祭的食物"));return;}
        names.add("取消");
        scene.addToFront(new WndOptions("献祭食物","消耗一份自己的食物来升级丰饶之角，不恢复饥饿。",names){
            @Override protected void onSelect(int i){if(i<handles.size()&&live("inventory",handles.get(i))!=null)submit(Kind.HORN_FEED,source,handles.get(i));}
        });
    }
    private void droneMake(int source){
        JsonValue tool=live("inventory",source);if(tool==null||!tool.getBoolean("droneMakeAllowed",false))return;
        int mask=tool.getInt("droneBlueprintMask",0);
        if(mask==0){submit(Kind.DRONE_MAKE,source,0);return;}
        Class<?>[] models={com.shatteredpixel.shatteredpixeldungeon.actors.hero.ally.AttackDrone.FlashDrone.class,
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.ally.AttackDrone.LaserDrone.class,
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.ally.AttackDrone.AnesthesiaDrone.class,
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.ally.AttackDrone.RaidDrone.class,
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.ally.AttackDrone.ShockDrone.class,
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.ally.AuxiliaryDrone.ScoutDrone.class,
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.ally.AuxiliaryDrone.MirrorDrone.class,
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.ally.AuxiliaryDrone.ProtectDrone.class,
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.ally.AuxiliaryDrone.EscortDrone.class};
        ArrayList<String> names=new ArrayList<>();ArrayList<Integer> ids=new ArrayList<>();
        for(int i=0;i<models.length;i++)if((mask&(1<<i))!=0){
            names.add(com.shatteredpixel.shatteredpixeldungeon.messages.Messages.titleCase(
                    com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(models[i],"name")));ids.add(i+1);
        }
        names.add("取消");
        scene.addToFront(new WndOptions("制造无人机","选择已录入的机型。",names){
            @Override protected void onSelect(int i){
                JsonValue current=live("inventory",source);
                if(i<ids.size()&&current!=null&&current.getBoolean("droneMakeAllowed",false)
                        &&(current.getInt("droneBlueprintMask",0)&(1<<(ids.get(i)-1)))!=0)
                    submit(Kind.DRONE_MAKE,source,ids.get(i));
            }
        });
    }
    private void droneUpgrade(int source){
        JsonValue f=scene.frame(),tool=live("inventory",source);if(f==null||tool==null)return;
        ArrayList<String> names=new ArrayList<>();ArrayList<Integer> handles=new ArrayList<>();
        for(JsonValue row:f.get("inventory"))if(row.getBoolean("droneScrollAllowed",false)
                &&("ScrollOfUpgrade".equals(row.getString("knownType",""))?tool.getBoolean("droneUpgradeAllowed",false):tool.getBoolean("droneProgramAllowed",false))){
            names.add(row.getString("displayName")+" ×"+row.getInt("quantity"));handles.add(row.getInt("handle"));
        }
        if(handles.isEmpty()){scene.addToFront(new WndMessage("没有可用的已鉴定卷轴"));return;}
        names.add("取消");
        scene.addToFront(new WndOptions("指令工具","升级卷轴强化两级；AT400 或 AU400 支持的指令卷轴录入对应机型并替换本人基础无人机。",names){
            @Override protected void onSelect(int i){
                if(i>=handles.size())return;
                JsonValue current=live("inventory",source),scroll=live("inventory",handles.get(i));
                if(current!=null&&scroll!=null&&scroll.getBoolean("droneScrollAllowed",false)
                        &&("ScrollOfUpgrade".equals(scroll.getString("knownType",""))?current.getBoolean("droneUpgradeAllowed",false):current.getBoolean("droneProgramAllowed",false)))
                    submit(Kind.DRONE_UPGRADE,source,handles.get(i));
            }
        });
    }
    private void confirmRoyalStone(int source,int cost){
        scene.addToFront(new WndOptions("转换附魔符石","消耗本人一枚符石及团队 "+cost+" 点共享能量，将它转换为附魔符石。消耗一次行动。",
                "确认","取消"){
            @Override protected void onSelect(int i){
                JsonValue item=live("inventory",source);
                if(i==0&&item!=null&&item.getInt("royalStoneCost",-1)==cost)submit(Kind.ROYAL_RUNE_TRANSFORM,source,cost);
            }
        });
    }
    private void resinTargets(final int source){
        JsonValue src=live("inventory",source);if(src==null)return;
        JsonValue offers=src.get("resinApplyOffers");if(offers==null||offers.size==0)return;
        ArrayList<Integer> targets=new ArrayList<>(),costs=new ArrayList<>();ArrayList<String> names=new ArrayList<>();
        for(int i=0;i<offers.size;i+=2){
            int id=offers.getInt(i),cost=offers.getInt(i+1);JsonValue target=live("inventory",id);
            if(target!=null){targets.add(id);costs.add(cost);names.add(target.getString("displayName")+" · "+cost);}
        }
        if(targets.isEmpty())return;
        scene.addToFront(new WndOptions(Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin.class,"name"),
                Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin.class,"prompt"),names.toArray(new String[0])){
            @Override protected void onSelect(int i){
                if(i<0||i>=targets.size())return;
                JsonValue latest=live("inventory",source),wand=live("inventory",targets.get(i));
                if(latest==null||wand==null)return;
                JsonValue row=latest.get("resinApplyOffers");if(row==null)return;
                for(int j=0;j<row.size;j+=2)if(row.getInt(j)==targets.get(i)&&row.getInt(j+1)==costs.get(i)){
                    submit(Kind.RESIN_APPLY,source,targets.get(i));return;
                }
            }
        });
    }
    private boolean currentStaffQuote(int staff,int target,int quote){
        JsonValue source=live("inventory",staff),wand=live("inventory",target);
        if(source==null||wand==null||source.get("staffImbueOffers")==null)return false;
        JsonValue offers=source.get("staffImbueOffers");
        for(int i=0;i<offers.size;i+=3)if(offers.getInt(i)==target&&offers.getInt(i+1)==quote)return true;
        return false;
    }
    private void staffImbueTargets(int source){
        JsonValue staff=live("inventory",source);if(staff==null)return;
        JsonValue offers=staff.get("staffImbueOffers");if(offers==null||offers.size==0)return;
        ArrayList<String> names=new ArrayList<>();ArrayList<Integer> targets=new ArrayList<>(),quotes=new ArrayList<>(),levels=new ArrayList<>();
        for(int i=0;i<offers.size;i+=3){
            int target=offers.getInt(i),quote=offers.getInt(i+1);JsonValue wand=live("inventory",target);
            if(wand==null)continue;
            names.add(wand.getString("displayName"));targets.add(target);quotes.add(quote);levels.add(offers.getInt(i+2));
        }
        if(names.isEmpty())return;
        names.add("取消");
        scene.addToFront(new WndOptions("注入魔杖","选择你自己的魔杖，确认之前不会消耗物品或时间。",names){
            @Override protected void onSelect(int i){
                if(i>=targets.size()||!currentStaffQuote(source,targets.get(i),quotes.get(i)))return;
                JsonValue s=live("inventory",source),wand=live("inventory",targets.get(i));
                int level=levels.get(i);
                String body="确认将这根魔杖注入法杖？\n\n"+(level==Integer.MIN_VALUE?"存在未知等级，注入后将按原版规则计算最终等级。":"注入后的原版基础等级： "+level+"。");
                if(!wand.getBoolean("curseKnown")||wand.getBoolean("cursed"))
                    body+="\n\n魔杖可能携带诅咒，注入后可能使法杖受到随机诅咒。部分诅咒的近战特效暂未适配联机，需要先解除诅咒。";
                if(!s.getBoolean("staffImbueEmpty"))
                    body+=s.getBoolean("staffImbuePreserve")?"\n\n本次触发魔杖保留天赋，原来的魔杖以 +0 等级归还；每局仅一次。":"\n\n原来的魔杖将永久消失。";
                scene.addToFront(new WndOptions(wand.getString("displayName"),body,"确认注入","取消"){
                    @Override protected void onSelect(int choice){
                        if(choice==0&&currentStaffQuote(source,targets.get(i),quotes.get(i)))submit(Kind.STAFF_IMBUE,source,quotes.get(i));
                    }
                });
            }
        });
    }

    private void stoneEnchantTargets(int source){
        JsonValue row=live("inventory",source),f=scene.frame();if(f==null||row==null||!row.getBoolean("stoneEnchantAllowed",false))return;
        ArrayList<String> names=new ArrayList<>();ArrayList<Integer> handles=new ArrayList<>();
        for(JsonValue i:f.get("inventory"))if(i.getBoolean("stoneEnchantTarget",false)){
            names.add(i.getString("displayName")+(i.getBoolean("equipped")?"（已装备）":""));handles.add(i.getInt("handle"));
        }
        if(handles.isEmpty()){scene.addToFront(new WndMessage("没有可附魔的普通装备"));return;}
        names.add("取消");
        scene.addToFront(new WndOptions("附魔装备","选择自己的普通武器或护甲。按你的天赋随机附魔或选择候选，替换旧附魔或刻印，消耗一个符文及一次行动。",names){
            @Override protected void onSelect(int i){
                if(i>=handles.size())return;
                JsonValue s=live("inventory",source),t=live("inventory",handles.get(i));
                if(s!=null&&t!=null&&s.getBoolean("stoneEnchantAllowed",false)&&t.getBoolean("stoneEnchantTarget",false))
                    submit(Kind.STONE_ENCHANT,source,handles.get(i));
            }
        });
    }
    private void royalRuneTargets(int source){
        JsonValue row=live("inventory",source),f=scene.frame();if(f==null||row==null||!row.getBoolean("royalRuneAllowed",false))return;
        ArrayList<String> names=new ArrayList<>();ArrayList<Integer> handles=new ArrayList<>();
        for(JsonValue i:f.get("inventory"))if(i.getBoolean("royalRuneTarget",false)){
            names.add(i.getString("displayName")+(i.getBoolean("equipped")?"（已装备）":""));handles.add(i.getInt("handle"));
        }
        if(handles.isEmpty()){scene.addToFront(new WndMessage("没有可注入的王储之戒"));return;}
        names.add("取消");
        scene.addToFront(new WndOptions("注入符文","选择你自己的王储之戒",names){
            @Override protected void onSelect(int i){if(i<handles.size()&&live("inventory",source)!=null&&live("inventory",handles.get(i))!=null)
                royalRuneBranch(source,handles.get(i));}
        });
    }
    private void royalRuneBranch(int source,int target){
        scene.addToFront(new WndOptions("王储之戒","按你的天赋随机注入或选择原版附魔、刻印，替换相应的旧效果。消耗一枚符文及一次行动。选择前不消耗。",
                "注入附魔","注入刻印","取消"){
            @Override protected void onSelect(int i){if(i<2&&live("inventory",source)!=null&&live("inventory",target)!=null)
                submit(i==0?Kind.ROYAL_RUNE_ENCHANT:Kind.ROYAL_RUNE_GLYPH,source,target);}
        });
    }
    private void tattekiBombs(int source){
        JsonValue f=scene.frame(),gun=live("inventory",source);
        if(f==null||gun==null||!gun.getBoolean("tattekiLoadAllowed",false))return;
        ArrayList<String> names=new ArrayList<>();ArrayList<Integer> handles=new ArrayList<>();
        for(JsonValue row:f.get("inventory"))if(row.getBoolean("tattekiBombCandidate",false)){
            names.add(row.getString("displayName")+" ×"+row.getInt("quantity"));handles.add(row.getInt("handle"));
        }
        if(handles.isEmpty()){scene.addToFront(new WndMessage("没有可装填的普通炸弹"));return;}
        names.add("取消");
        scene.addToFront(new WndOptions("铁炮装填","消耗一枚原版普通炸弹和一次行动，按个人天赋获得弹数；重新装填将替换剩余弹数。",names){
            @Override protected void onSelect(int i){if(i<handles.size()&&live("inventory",source)!=null&&live("inventory",handles.get(i))!=null)
                submit(Kind.LOAD_TATTEKI,source,handles.get(i));}
        });
    }
    private void sprayPotions(int source){
        JsonValue f=scene.frame(),gun=live("inventory",source);
        if(f==null||gun==null||!gun.getBoolean("sprayPotionAllowed",false))return;
        ArrayList<String> names=new ArrayList<>();ArrayList<Integer> handles=new ArrayList<>();
        for(JsonValue row:f.get("inventory"))if(row.getBoolean("sprayPotionCandidate",false)){
            names.add(row.getString("displayName")+" ×"+row.getInt("quantity"));handles.add(row.getInt("handle"));
        }
        if(handles.isEmpty()){scene.addToFront(new WndMessage("没有可装填的已辨识药剂"));return;}
        names.add("取消");
        scene.addToFront(new WndOptions("装填喷雾器","力量药剂不消耗，其他类型消耗一瓶；选择前不消耗时间。",names){
            @Override protected void onSelect(int i){if(i<handles.size()&&live("inventory",source)!=null&&live("inventory",handles.get(i))!=null)submit(Kind.SPRAY_LOAD_POTION,source,handles.get(i));}
        });
    }
    private void packageChoices(int source){
        JsonValue row=live("inventory",source);if(row==null||!row.getBoolean("packageChoiceAllowed",false))return;
        scene.addToFront(new WndOptions("自由人专属礼包","六选一；实体奖励掉落在脚下，已被领取的稀有神器会替换为100金币。选择前不消耗时间。",
                "破损纹章","法师魔杖","暗影斗篷","灵能短弓","武艺精通","圣典","取消"){
            @Override protected void onSelect(int i){if(i<6&&live("inventory",source)!=null)submit(Kind.PACKAGE_CHOOSE,source,i+1);}
        });
    }
    private void sealTargets(int source){
        JsonValue row=live("inventory",source);
        if(row==null||!row.getBoolean("sealAffixAllowed",false))return;
        JsonValue offers=row.get("sealAffixOffers");if(offers==null||offers.size==0){scene.addToFront(new WndMessage("没有适用的护甲"));return;}
        ArrayList<Integer> handles=new ArrayList<>(),masks=new ArrayList<>();ArrayList<String> labels=new ArrayList<>();
        for(int i=0;i<offers.size;i+=2){
            int id=offers.getInt(i),mask=offers.getInt(i+1);JsonValue target=live("inventory",id);
            if(target!=null){handles.add(id);masks.add(mask);labels.add(target.getString("displayName"));}
        }
        if(handles.isEmpty())return;
        scene.addToFront(new WndOptions("缀附纹章","将自己的纹章缀附到护甲，不消耗行动时间。",labels.toArray(new String[0])){
            @Override protected void onSelect(int i){
                if(i<0||i>=handles.size())return;
                int dest=handles.get(i),mask=masks.get(i);
                if(mask==3){
                    scene.addToFront(new WndOptions("选择保留的刻印","纹章和这件护甲具有不同的刻印。","保留护甲刻印","保留纹章刻印"){
                        @Override protected void onSelect(int choice){sendSealChoice(source,dest,choice==0);}
                    });
                }else sendSealChoice(source,dest,false);
            }
        });
    }
    private void sendSealChoice(int source,int target,boolean keep){
        JsonValue row=live("inventory",source);
        if(row==null||live("inventory",target)==null)return;
        JsonValue offers=row.get("sealAffixOffers");
        if(offers!=null)for(int i=0;i<offers.size;i+=2)if(offers.getInt(i)==target&&(offers.getInt(i+1)&(keep?2:1))!=0){
            submit(keep?Kind.AFFIX_SEAL_KEEP_GLYPH:Kind.AFFIX_SEAL,source,target);return;
        }
    }
    private void masteryTargets(int source,int page){
        JsonValue f=scene.frame(),bottle=live("inventory",source);
        if(f==null||bottle==null||!bottle.getBoolean("masteryPotionAllowed",false))return;
        ArrayList<JsonValue> targets=new ArrayList<>();
        for(JsonValue row:f.get("inventory"))if(row.getBoolean("masteryTargetAllowed",false))targets.add(row);
        if(targets.isEmpty()){scene.addToFront(new WndMessage("没有适用的目标"));return;}
        int pageSize=5,pages=(targets.size()+pageSize-1)/pageSize;
        final int currentPage=Math.max(0,Math.min(page,pages-1));
        ArrayList<String> names=new ArrayList<>();ArrayList<Integer> handles=new ArrayList<>();
        for(int i=currentPage*pageSize;i<Math.min(targets.size(),(currentPage+1)*pageSize);i++){
            JsonValue row=targets.get(i);names.add(row.getString("displayName")+(row.getBoolean("equipped")?" [装备]":""));
            handles.add(row.getInt("handle"));
        }
        final int previous=currentPage>0?names.size():-1;if(previous>=0)names.add("上一页");
        final int next=currentPage+1<pages?names.size():-1;if(next>=0)names.add("下一页");
        names.add("取消");
        scene.addToFront(new WndOptions("选择目标","选择自己的适用装备；确认后消耗一瓶药剂，不消耗行动时间。 "+(currentPage+1)+"/"+pages,names){
            @Override protected void onSelect(int i){
                if(i<handles.size()){
                    JsonValue current=live("inventory",source),target=live("inventory",handles.get(i));
                    if(current!=null&&current.getBoolean("masteryPotionAllowed",false)&&target!=null&&target.getBoolean("masteryTargetAllowed",false))
                        submit(Kind.USE_MASTERY,source,handles.get(i));
                }else if(i==previous)masteryTargets(source,currentPage-1);
                else if(i==next)masteryTargets(source,currentPage+1);
            }
        });
    }
    private void inspirationTiers(int source){
        JsonValue bottle=live("inventory",source);
        if(bottle==null)return;
        scene.addToFront(new WndOptions("选择天赋阶层","永久增加选定阶层的两点天赋点数，每个阶层仅能获得一次。",
                "第一阶层","第二阶层","第三阶层","第四阶层"){
            @Override protected boolean enabled(int index){
                JsonValue now=live("inventory",source);
                return now!=null&&(now.getInt("inspirationTierMask",0)&(1<<index))!=0;
            }
            @Override protected boolean optionCurrent(int index){return enabled(index);}
            @Override protected void onSelect(int i){if(enabled(i))submit(Kind.USE_INSPIRATION,source,i+1);}
        });
    }
    private void scrollTargets(int source,String kind){
        if("ScrollOfMetamorphosis".equals(kind)){metamorphSource(source,0);return;}
        JsonValue f=scene.frame();if(f==null)return;
        ArrayList<String> names=new ArrayList<>();ArrayList<Integer> handles=new ArrayList<>();
        String allowed="ScrollOfUpgrade".equals(kind)?"upgradeTargetAllowed":
                "ScrollOfRemoveCurse".equals(kind)?"removeCurseTargetAllowed":
                "ScrollOfTransmutation".equals(kind)?"transmutationTargetAllowed":"identifyTargetAllowed";
        for(JsonValue i:f.get("inventory"))if((i.getInt("handle")!=source||"ScrollOfTransmutation".equals(kind)&&i.getInt("quantity")>=2)&&i.getBoolean(allowed)){
            names.add(i.getString("displayName"));handles.add(i.getInt("handle"));
        }
        if(handles.isEmpty()){scene.addToFront(new WndMessage("没有适用的目标"));return;}
        names.add("取消");
        scene.addToFront(new WndOptions("选择目标","卷轴只作用于自己的物品。",names){
            @Override protected void onSelect(int i){if(i<handles.size())submit(Kind.READ_TARGET_SCROLL,source,handles.get(i));}
        });
    }
    private java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent> prismPool(){
        JsonValue f=scene.frame();return f==null?java.util.Collections.emptyList():
                com.shatteredpixel.shatteredpixeldungeon.items.spells.MetamorphosisPrism.coopPool(
                        com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.valueOf(f.getString("subclass")));
    }
    private void prismSources(int source){
        JsonValue f=scene.frame();if(f==null||live("inventory",source)==null)return;
        java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent> pool=prismPool();
        com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent[] all=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.values();
        ArrayList<JsonValue> owned=new ArrayList<>();ArrayList<String> names=new ArrayList<>();
        for(JsonValue row:f.get("talents"))if(row.getInt("tier")==3&&pool.contains(all[row.getInt("id")-1])){
            owned.add(row);names.add(all[row.getInt("id")-1].title()+" · "+row.getInt("rank")+"级");
        }
        if(owned.size()!=3)return;
        names.add("取消");
        scene.addToFront(new WndOptions("蜕变棱镜","选择本人的职业天赋。替换保留原点数。",names){
            @Override protected void onSelect(int index){if(index<owned.size())prismCandidates(source,owned.get(index),owned,pool);}
        });
    }
    private void prismCandidates(int source,JsonValue old,ArrayList<JsonValue> owned,
                                 java.util.List<com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent> pool){
        ArrayList<com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent> candidates=new ArrayList<>(pool);
        for(JsonValue row:owned)candidates.remove(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.values()[row.getInt("id")-1]);
        if(candidates.size()!=3)return;
        ArrayList<String> names=new ArrayList<>();for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent t:candidates)names.add(t.title());
        names.add("放弃替换");
        scene.addToFront(new WndOptions("选择职业天赋","三个未拥有的原生候选。确认替换或放弃均消耗一枚棱镜。",names){
            @Override protected void onSelect(int index){
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent chosen=index<candidates.size()?candidates.get(index):null;
                final int code=com.shatteredpixel.shatteredpixeldungeon.items.spells.MetamorphosisPrism.coopChoiceCode(
                        old.getInt("id"),chosen==null?0:chosen.ordinal()+1,old.getInt("rank"));
                scene.addToFront(new WndOptions(chosen==null?"放弃替换":chosen.title(),chosen==null?"仍消耗一枚棱镜和一回合。":chosen.desc(true),"确认","返回"){
                    @Override protected void onSelect(int choice){if(choice==0)submit(Kind.SUBCLASS_PRISM,source,code);else prismCandidates(source,old,owned,pool);}
                });
            }
            @Override public void onBackPressed(){onSelect(candidates.size());}
        });
    }
    private void metamorphSource(int source,int requested){
        JsonValue f=scene.frame(),scroll=live("inventory",source);
        if(f==null||scroll==null||!scroll.getBoolean("targetScrollAllowed",false))return;
        com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent[] talents=com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.values();
        ArrayList<JsonValue> rows=new ArrayList<>();for(JsonValue row:f.get("talents"))if(row.getInt("metamorphTypeMask",0)>0)rows.add(row);
        if(rows.isEmpty()){scene.addToFront(new WndMessage("没有可安全蜕变的天赋"));return;}
        final int size=4,pages=(rows.size()+size-1)/size,page=Math.max(0,Math.min(requested,pages-1));
        ArrayList<String> names=new ArrayList<>();ArrayList<JsonValue> pageRows=new ArrayList<>();
        for(int n=page*size;n<Math.min(rows.size(),(page+1)*size);n++){JsonValue row=rows.get(n);pageRows.add(row);names.add(talents[row.getInt("id")-1].title()+" · "+row.getInt("rank")+"级");}
        final int prev=page>0?names.size():-1;if(prev>=0)names.add("上一页");
        final int next=page+1<pages?names.size():-1;if(next>=0)names.add("下一页");names.add("取消");
        scene.addToFront(new WndOptions("蜕变：原天赋","选择要替换的天赋，保留已投入点数。此步骤尚未消耗卷轴。 "+(page+1)+"/"+pages,names){
            @Override protected void onSelect(int i){if(i<pageRows.size())metamorphType(source,pageRows.get(i));else if(i==prev)metamorphSource(source,page-1);else if(i==next)metamorphSource(source,page+1);}
        });
    }
    private void metamorphType(int source,JsonValue row){
        ArrayList<String> labels=new ArrayList<>();ArrayList<Integer> types=new ArrayList<>();
        for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.TalentType type:com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.COMMON_TYPES)
            if((row.getInt("metamorphTypeMask")&(1<<type.ordinal()))!=0){types.add(type.ordinal());labels.add(com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis.class,type.messageKey()));}
        labels.add("返回");
        scene.addToFront(new WndOptions("蜕变：偏好类型","确认类型后按原版权重抽取已适配的天赋，即开始正式阅读。",labels){
            @Override protected void onSelect(int i){if(i<types.size()&&live("inventory",source)!=null)
                submit(Kind.READ_TARGET_SCROLL,source,com.shatteredpixel.shatteredpixeldungeon.actors.CoopMetamorph.encode(row.getInt("tier"),row.getInt("id"),types.get(i)));
                else if(i==types.size())metamorphSource(source,0);}
        });
    }
    private void confirmToolkit(int id,int levels){
        scene.addToFront(new WndOptions("神器升级","使用 "+6*levels+" 点共享能量，提升自己的炼金工具 "+levels+" 级。","确认","取消"){
            @Override protected void onSelect(int i){
                JsonValue current=live("inventory",id);
                if(i==0&&current!=null&&current.getInt("toolkitUpgradeLimit",0)>=levels)submit(Kind.ALCHEMY_TOOLKIT_UPGRADE,id,levels);
            }
        });
    }
    private void confirmEnergy(int id,int qty,int unit){
        scene.addToFront(new WndOptions("转化材料","永久消耗 "+qty+" 件物品，为团队增加 "+((long)qty*unit)+" 点炼金能量。","确认","取消"){
            @Override protected void onSelect(int i){JsonValue current=live("inventory",id);if(i==0&&current!=null&&current.getInt("energyPerUnit",0)==unit&&current.getInt("quantity")>=qty)submit(Kind.ALCHEMY_ENERGIZE,id,qty);}
        });
    }
    private void submit(Kind kind,int id,int qty){
        if(live("inventory",id)!=null&&scene.send(kind,id,qty))hide();
    }
}
