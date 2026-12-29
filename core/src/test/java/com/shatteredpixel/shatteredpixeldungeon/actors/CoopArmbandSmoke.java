package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.items.*;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.MetalShard;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.WornKey;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.SoulEmberSeal;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.Random;
import java.nio.file.Path;

/** Native generated floor, real Gnoll gold and the shared native death tracker. */
public final class CoopArmbandSmoke {
    public static Gnoll fixture(CoopGeneratedRun r,int slot){
        Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
        int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
        a.pos=c-1;b.pos=c-w;
        Gnoll g=new Gnoll();g.pos=c;g.state=g.SLEEPING;
        r.floor.mobs.add(g);Actor.addDelayed(g,200f);
        r.party.refreshVision();
        check(a.fieldOfView[c]&&b.fieldOfView[c],"both see native target");
        return g;
    }
    public static MasterThievesArmband band(int level){
        MasterThievesArmband a=new MasterThievesArmband();
        a.identify(false);a.level(level);a.fillBattleCharge();return a;
    }
    private static float time(Hero h){return Actor.absoluteTime()+h.cooldown();}
    private static int physical(CoopGeneratedRun r,Class<? extends Item> kind){
        int n=0;
        for(Heap heap:r.floor.heaps.valueList())for(Item i:heap.items)if(kind.isInstance(i))n+=i.quantity();
        return n;
    }
    private static void specialLoot(int slot){
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            CoopTransitionSmoke.clearThreats(r);
            Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            a.pos=c-1;b.pos=c-w;
            HermitCrab crab=new HermitCrab();crab.pos=c;crab.HP=1;crab.defenseSkill=0;crab.state=crab.SLEEPING;
            r.floor.mobs.add(crab);Actor.addDelayed(crab,200f);r.party.refreshVision();
            int armor=physical(r,Armor.class);
            for(int i=0;i<20&&crab.isAlive();i++)CoopEquipmentSmoke.act(r,a,Kind.ATTACK,crab.id(),0,true);
            check(!crab.isAlive()&&physical(r,Armor.class)==armor+1,"actual native death gives exactly one guaranteed physical armor");
            CausticSlime slime=new CausticSlime();slime.pos=c;
            DM201 dm=new DM201();dm.pos=c;
            GnollExile exile=new GnollExile();exile.pos=c;
            int goo=physical(r,GooBlob.class),metal=physical(r,MetalShard.class);
            slime.rollToDropLoot();dm.rollToDropLoot();exile.rollToDropLoot();
            check(physical(r,GooBlob.class)==goo+1&&physical(r,MetalShard.class)==metal+1,"native rare quest drops remain physical without sprites");
            SmallRation food=new SmallRation();
            Mimic mimic=Mimic.fromContent(c,Mimic.class,1,java.util.Collections.singletonList(food));
            mimic.rollToDropLoot();
            boolean found=false;
            for(Heap heap:r.floor.heaps.valueList())for(Item item:heap.items)if(item==food)found=true;
            check(found&&mimic.items==null,"mimic preplanned inventory dropped as exact physical item");
            check(crab.coopArmbandLootChance()==0&&dm.coopArmbandLootChance()==0&&mimic.coopArmbandLootChance()==0,"special death rewards cannot be stolen");
            System.out.println("PASS native special drops without sprites: actual HermitCrab death, GooBlob, MetalShard, GnollExile, Mimic seat="+slot);
        }
    }
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-armband-"),"0.3.2fix1",1006);
        if("special".equals(args[1])){specialLoot(slot);return;}
        if("read".equals(args[1])){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                MasterThievesArmband arm=(MasterThievesArmband)a.belongings.artifact,mate=(MasterThievesArmband)b.belongings.misc;
                Gnoll g=null;
                for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                    if(m instanceof Gnoll&&m.buff(MasterThievesArmband.StolenTracker.class)!=null)g=(Gnoll)m;
                check(g!=null&&g.buff(MasterThievesArmband.StolenTracker.class).itemWasStolen(),"stolen death pool survives restart");
                check(arm.coopCharge()==9&&arm.coopChargeCap()==10&&mate.coopCharge()==4
                        &&a.buff(MasterThievesArmband.Thievery.class)!=null&&b.buff(MasterThievesArmband.Thievery.class)!=null,"owners' native passive and cap restored");
                arm.charge(b,10);check(arm.coopCharge()==9,"wrong owner cannot charge");
                arm.charge(a,5);check(arm.coopCharge()==10,"fractional charge survives checkpoint");
                int gold=Dungeon.gold;
                g.rollToDropLoot();
                check(Dungeon.gold==gold&&r.floor.heaps.get(g.pos)==null,"no second base reward on death");
                System.out.println("PASS restored armband passive, unique gold tracker, owner charging seat="+slot);
            }return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            CoopTransitionSmoke.clearThreats(r);
            Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            MasterThievesArmband arm=band(10),mate=band(0);
            check(arm.collect(a.belongings.backpack)&&mate.collect(b.belongings.backpack),"native physical artifacts");
            CoopEquipmentSmoke.equip(r,a,arm,CoopEquipment.ARTIFACT);
            CoopEquipmentSmoke.equip(r,b,mate,CoopEquipment.MISC);
            Gnoll g=fixture(r,slot);
            check(r.floor.heaps.get(g.pos)==null,"empty native target heap");
            CoopEquipmentSmoke.act(r,a,Kind.STEAL_ENEMY,handle(r,b,mate),g.pos,false);
            CoopEquipmentSmoke.act(r,a,Kind.STEAL_ENEMY,handle(r,a,arm),b.pos,false);
            Buff immune=Buff.affect(a,MagicImmune.class,10);
            CoopEquipmentSmoke.act(r,a,Kind.STEAL_ENEMY,handle(r,a,arm),g.pos,false);immune.detach();
            arm.cursed=true;CoopEquipmentSmoke.act(r,a,Kind.STEAL_ENEMY,handle(r,a,arm),g.pos,false);arm.cursed=false;
            CoopFirstShopSmoke.untilDue(r,a);
            // Keep a real sleeping target: native surprise multiplier at +10 gives a guaranteed 0.5*2.5 gold roll.
            g.state=g.SLEEPING;
            int gold=Dungeon.gold,old=handle(r,a,arm);
            float ta=time(a),tb=time(b);
            CoopEquipmentSmoke.act(r,a,Kind.STEAL_ENEMY,old,g.pos,true);
            check(Dungeon.gold>gold&&arm.coopCharge()==9&&mate.coopCharge()==5,"one native shared gold reward and actual owner charge only");
            check(Math.abs(time(a)-ta)<.001f&&Math.abs(time(b)-tb)<.001f,"native instant action spends no world time");
            check(g.buff(MasterThievesArmband.StolenTracker.class).itemWasStolen()&&g.buff(Blindness.class)!=null
                    &&g.buff(Cripple.class)!=null&&g.buff(Weakness.class)!=null,"native surprise debuffs and death tracker");
            check(!r.party.canUtility(a,Kind.STEAL_ENEMY,old,g.pos),"stale owner handle invalidated");
            gold=Dungeon.gold;
            CoopEquipmentSmoke.act(r,b,Kind.STEAL_ENEMY,handle(r,b,mate),g.pos,true);
            check(Dungeon.gold==gold&&mate.coopCharge()==4&&arm.coopCharge()==9,"second hero cannot reroll same monster");
            check(!r.party.canUtility(b,Kind.STEAL_ENEMY,handle(r,b,mate),a.pos),"no friendly theft");
            arm.charge(a,5);check(arm.coopCharge()==9,"partial charge");
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
            System.out.println("PASS native enemy theft, shared wallet, repeat prevention, zero-time and guards seat="+slot);
        }
    }

    /** Real generated shop, original boss/key/stair; controlled positioning and damage.
     * No replacement shop, simulated commerce, or new rewards in production. */
    public static final class CoopArmbandShopSmoke {
        public static Shopkeeper fixture(CoopGeneratedRun r,int slot){
            Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            MasterThievesArmband arm=CoopArmbandSmoke.band(10),mate=CoopArmbandSmoke.band(0);
            for(int d=1;d<5;d++){
                CoopTransitionSmoke.clearThreats(r);
                if(Dungeon.gold<500)CoopFirstShopSmoke.collectGold(r,a);
                CoopFirstShopSmoke.descend(r);
            }
            Mob boss=null;
            for(Mob m:r.floor.mobs)if(m instanceof Goo||m instanceof WarriorBoss)boss=m;
            check(boss!=null&&Dungeon.depth==5,"actual native boss");
            CoopFirstShopSmoke.moveFixture(r,a,CoopTransitionSmoke.adjacent(r.floor,boss.pos));
            CoopFirstShopSmoke.damageBoss(r,boss,a,10000);
            check(!boss.isAlive()&&!r.floor.locked,"native boss defeated");
            CoopFirstShopSmoke.moveFixture(r,a,CoopFirstShopSmoke.findDrop(r,SoulEmberSeal.class));
            CoopFirstShopSmoke.act(r,a,Kind.PICKUP_ASH,-1);
            CoopFirstShopSmoke.moveFixture(r,a,CoopFirstShopSmoke.findDrop(r,WornKey.class));
            CoopFirstShopSmoke.act(r,a,Kind.PICKUP_KEY,-1);
            int lock=-1;
            for(int cell=0;cell<r.floor.length();cell++)if(r.floor.map[cell]==Terrain.LOCKED_EXIT){lock=cell;break;}
            check(lock>=0,"locked exit");
            CoopFirstShopSmoke.moveFixture(r,a,CoopTransitionSmoke.adjacent(r.floor,lock));
            CoopFirstShopSmoke.act(r,a,Kind.UNLOCK,lock);
            CoopTransitionSmoke.clearThreats(r);CoopFirstShopSmoke.descend(r);
            CoopTransitionSmoke.clearThreats(r);
            Shopkeeper shop=null;for(Mob m:r.floor.mobs)if(m instanceof Shopkeeper){shop=(Shopkeeper)m;break;}
            check(shop!=null&&Dungeon.depth==6,"actual native shop");
            CoopFirstShopSmoke.moveFixture(r,a,CoopTransitionSmoke.adjacent(r.floor,shop.pos));
            CoopFirstShopSmoke.moveFixture(r,b,CoopTransitionSmoke.adjacent(r.floor,shop.pos));
            check(arm.collect(a.belongings.backpack)&&mate.collect(b.belongings.backpack),"native artifacts");
            CoopEquipmentSmoke.equip(r,a,arm,CoopEquipment.ARTIFACT);
            CoopEquipmentSmoke.equip(r,b,mate,CoopEquipment.MISC);
            arm.fillBattleCharge();mate.fillBattleCharge();
            return shop;
        }
        public static void prepareNetworkFailure(CoopGeneratedRun r,int actor){
            Hero h=r.party.heroes()[actor];
            MasterThievesArmband arm=(MasterThievesArmband)h.belongings.misc;
            arm.clearBattleCharge();arm.charge(h,10);check(arm.coopCharge()==1,"one charge network failure fixture");
            CoopFirstShopSmoke.untilDue(r,h);
        }
        static CoopShopBook.OfferView offer(CoopGeneratedRun r,int slot,int id){
            for(CoopShopBook.OfferView o:r.driver.journal().snapshot(slot).shopOffers)if(o.id==id)return o;
            return null;
        }
        static CoopShopBook.OfferView ration(CoopGeneratedRun r,int slot){
            for(CoopShopBook.OfferView o:r.driver.journal().snapshot(slot).shopOffers)
                if(o.category==CoopShopBook.Category.SHARED_ESSENTIAL&&o.image==new SmallRation().image)return o;
            throw new AssertionError("native shared ration offer missing");
        }
        static CoopShopBook.OfferView bag(CoopGeneratedRun r,int slot){
            for(CoopShopBook.OfferView o:r.driver.journal().snapshot(slot).shopOffers)
                if(o.category==CoopShopBook.Category.PERSONAL_BAG)return o;
            return null;
        }
        private static int bags(Hero h){
            int i=0;for(Item item:h.belongings.backpack)if(item instanceof Bag)i++;return i;
        }
        static void action(CoopGeneratedRun r,Hero h,CoopShopBook.OfferView o,boolean valid){
            CoopEquipmentSmoke.act(r,h,Kind.STEAL_OFFER,o.id,o.stealQuote,valid);
        }
        private static void checkReceipt(CoopGeneratedRun r,int result){
            CoopWorldJournal.Event a=r.driver.journal().snapshot(0).event,b=r.driver.journal().snapshot(1).event;
            check(a.kind==Kind.STEAL_OFFER&&b.kind==Kind.STEAL_OFFER&&a.actionId==b.actionId
                    &&a.shopTheftResult==result&&b.shopTheftResult==result&&a.targetId==-1&&b.targetId==-1,"shared theft receipt without private quote");
        }
        static void read(int slot,String mode,Path root)throws Exception{
            try(CoopRoomStore store=new CoopRoomStore(root.resolve(mode));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                if("success".equals(mode)){
                    check(Dungeon.depth==6&&Dungeon.gold==0&&r.party.ledger().seals()==1,"saved success wallet/seal");
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    check(bag(r,slot)==null&&bag(r,1-slot)!=null,"personal stolen bag ledger preserved; mate quota remains");
                    check(count(a,SmallRation.class)>0,"actual stolen item persisted");
                    for(CoopShopBook.OfferView o:r.driver.journal().snapshot(slot).shopOffers)
                        check(!(o.category==CoopShopBook.Category.SHARED_ESSENTIAL&&o.image==new SmallRation().image),"stolen shared ration cannot respawn");
                }else{
                    check(Dungeon.depth==6&&Dungeon.gold==500&&r.party.ledger().seals()==1
                            &&r.party.life(slot)==CoopParty.Life.LOST,"saved failed theft wallet/seal/life");
                    for(Mob m:r.floor.mobs)check(!(m instanceof Shopkeeper),"no resurrected merchant");
                    for(Heap heap:r.floor.heaps.valueList())check(heap.type!=Heap.Type.FOR_SALE,"no stock respawn");
                    check(r.driver.journal().snapshot(1-slot).shopOffers.isEmpty()
                            &&r.party.recallOffer(b).eligibility==CoopParty.RecallEligibility.TOO_FAR,"no trade or recall after restart");
                }
                System.out.println("PASS fresh JVM shop theft "+mode+" stock, wallet, owner quota and merchant state seat="+slot);
            }
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);Path root=Paths.get(args[2]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-shop-theft-"),"0.3.2fix1",1006);
            if("graphics".equals(args[1])){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    fixture(r,slot);Dungeon.gold=0;
                    Hero strong=r.party.heroes()[slot],weak=r.party.heroes()[1-slot];
                    MasterThievesArmband band=(MasterThievesArmband)weak.belongings.misc;
                    band.clearBattleCharge();band.charge(weak,10);
                    CoopFirstShopSmoke.untilDue(r,strong);
                    try(CoopRoomStore store=new CoopRoomStore(root)){store.write(r.checkpoint());}
                    System.out.println("PASS real generated D6 graphical theft fixture, acting seat="+slot);
                }return;
            }
            if(!"write".equals(args[1])){read(slot,args[1],root);return;}
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                Shopkeeper shop=fixture(r,slot);
                Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                MasterThievesArmband arm=(MasterThievesArmband)a.belongings.artifact,mate=(MasterThievesArmband)b.belongings.misc;
                Dungeon.gold=0; // explicit zero-wallet fixture, not a natural run
                CoopShopBook.OfferView q=ration(r,slot),other=ration(r,1-slot);
                check(q.stealQuote>0&&q.stealChancePermille==1000&&q.stealChargeCost==1
                        &&!q.canBuyHere&&other.stealQuote>0&&q.stealQuote!=other.stealQuote,"native uninflated value and private quote");
                action(r,b,q,false);
                CoopEquipmentSmoke.act(r,a,Kind.STEAL_OFFER,q.id,other.stealQuote,false);
                arm.clearBattleCharge();r.driver.journal().snapshot(slot);
                arm.fillBattleCharge();CoopShopBook.OfferView fresh=ration(r,slot);
                check(fresh.stealQuote!=q.stealQuote,"quote invalidated by charge loss");
                action(r,a,q,false);q=fresh;
                CoopFirstShopSmoke.untilDue(r,a);
                int gold=Dungeon.gold,food=count(a,SmallRation.class),charge=arm.coopCharge();
                long stat=Statistics.goldCollected;float t=Actor.absoluteTime()+a.cooldown(),mt=Actor.absoluteTime()+b.cooldown();
                action(r,a,q,true);
                checkReceipt(r,1);
                check(Dungeon.gold==gold&&Statistics.goldCollected==stat&&count(a,SmallRation.class)==food+1
                        &&arm.coopCharge()==charge-q.stealChargeCost&&mate.coopCharge()==5,"actual item without shared wallet or teammate charge changes");
                check(Math.abs(Actor.absoluteTime()+a.cooldown()-t-new SmallRation().pickupDelay(a))<.001f
                        &&Math.abs(Actor.absoluteTime()+b.cooldown()-mt)<.001f,"native pickup time, mate clock unchanged");
                check(offer(r,slot,q.id)==null&&offer(r,1-slot,q.id)==null,"shared offer consumed for both");
                action(r,b,other,false);
                CoopShopBook.OfferView pa=bag(r,slot),pb=bag(r,1-slot);
                check(pa!=null&&pb!=null&&pa.stealChancePermille==1000&&offer(r,1-slot,pa.id)==null,"private bag stock and quote");
                int bagCount=bags(a),mateBags=bags(b);
                action(r,a,pa,true);checkReceipt(r,1);
                check(bags(a)==bagCount+1&&bags(b)==mateBags&&bag(r,slot)==null&&bag(r,1-slot)!=null,"one owner's bag only");
                Files.createDirectories(root.resolve("success"));
                try(CoopRoomStore store=new CoopRoomStore(root.resolve("success"))){store.write(r.checkpoint());}
                // Native buyback remains outside the theft catalogue.
                Item sold=a.belongings.getItem(SmallRation.class);
                CoopShopBook.SaleView sale=CoopFirstShopSmoke.sale(r,slot,sold,1);
                CoopEquipmentSmoke.act(r,a,Kind.SELL_OFFER,sale.id,0,true);
                for(CoopShopBook.OfferView row:r.driver.journal().snapshot(slot).shopOffers)
                    if(row.category==CoopShopBook.Category.SHARED_BUYBACK)check(row.stealQuote==0,"cannot steal buyback");
                // Make the other player lost, so failure must close both commerce AND recovery.
                CoopTransitionSmoke.kill(r,slot);
                for(int i=0;r.party.life(slot)!=CoopParty.Life.LOST;i++){
                    check(i<500,"lost state");
                    if(r.driver.due() instanceof Hero)CoopTransitionSmoke.submit(r,1-slot,Kind.WAIT,-1);
                    CoopTransitionSmoke.advance(r);
                }
                Dungeon.gold=500; // deterministic recall affordability fixture
                mate.clearBattleCharge();mate.charge(b,10);
                check(mate.coopCharge()==1,"one charge fixture");
                CoopFirstShopSmoke.untilDue(r,b);
                check(r.party.recallOffer(b).eligibility==CoopParty.RecallEligibility.READY,"native recall available before theft");
                CoopShopBook.OfferView risk=null;
                for(CoopShopBook.OfferView row:r.driver.journal().snapshot(1-slot).shopOffers)
                    if(row.stealQuote>0&&row.stealChancePermille>0&&row.stealChancePermille<450
                            &&(risk==null||row.stealChancePermille<risk.stealChancePermille))risk=row;
                check(risk!=null,"actual high value risky offer");
                float before=Actor.absoluteTime()+b.cooldown();long beforeStat=Statistics.goldCollected;
                // Seeded native roll only in this isolated fixture (not production or long journey).
                Random.pushGenerator(42L);
                try{action(r,b,risk,true);}finally{Random.popGenerator();}
                checkReceipt(r,2);
                check(Dungeon.gold==500&&Statistics.goldCollected==beforeStat&&mate.coopCharge()==1
                        &&Math.abs(Actor.absoluteTime()+b.cooldown()-before)<.001f,"native failure is instant and no debit");
                check(!r.floor.mobs.contains(shop)&&Actor.findById(shop.id())==null
                        &&r.driver.journal().snapshot(slot).shopOffers.isEmpty()&&r.driver.journal().snapshot(1-slot).shopOffers.isEmpty()
                        &&r.driver.journal().snapshot(1-slot).shopSales.isEmpty(),"native merchant gone, both catalogues closed");
                check(r.party.ledger().seals()==1&&r.party.recallOffer(b).eligibility==CoopParty.RecallEligibility.TOO_FAR,"no recall merchant, wallet and seal retained");
                action(r,b,risk,false);
                Files.createDirectories(root.resolve("failure"));
                try(CoopRoomStore store=new CoopRoomStore(root.resolve("failure"))){store.write(r.checkpoint());}
                System.out.println("PASS native shop theft success, private quote, purchase contention, personal bag, failure closure and recall seat="+slot);
            }
        }
    }
}
