package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.WornKey;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import com.watabou.utils.Bundle;
import java.nio.file.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopTransitionSmoke.check;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopUnblessedAscentSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Tests the genuine normal CLI origin, not a diagnostic boolean.
 * A controlled route, health and position fixture leaves native purchase,
 * damage, private decision, native clock, marker and terminal actions intact. */
public final class CoopUnblessedProductionSmoke {
    public static void origin(Bundle root){
        Bundle p=root.getBundle("party");
        check("mainline-v1".equals(p.getString("unblessed_policy"))&&!p.contains("diagnostic_unblessed")
                &&p.getInt("next_ankh_token")>0,"durable fixed production mainline origin, no diagnostic flag");
    }
    static CoopGeneratedRun restore(Path room)throws Exception{
        try(CoopRoomStore store=new CoopRoomStore(room)){
            CoopGeneratedRun r=CoopGeneratedRun.restoreProduction(store.read());
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            sync(r);origin(r.checkpoint());return r;
        }
    }
    static void actualD6Purchase(CoopGeneratedRun r,int seat){
        check(Dungeon.depth==1&&r.party.bothActive(),"fresh actual CLI-created normal mainline");
        Hero h=hero(r,seat),peer=hero(r,1-seat);
        for(int d=1;d<5;d++){
            check(Dungeon.depth==d,"real generated ordinary depth");
            CoopTransitionSmoke.clearThreats(r);CoopFirstShopSmoke.descend(r);
        }
        Mob boss=null;for(Mob m:r.floor.mobs)if(m instanceof Goo||m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WarriorBoss)boss=m;
        check(boss!=null&&boss.isAlive(),"generated actual D5 boss");
        CoopFirstShopSmoke.moveFixture(r,h,CoopTransitionSmoke.adjacent(r.floor,boss.pos));
        CoopFirstShopSmoke.damageBoss(r,boss,h,1);
        check(r.floor.locked,"actual first native boss arena seal");
        CoopFirstShopSmoke.damageBoss(r,boss,h,10000);
        check(!r.floor.locked&&!boss.isAlive(),"native D5 boss reward unlock");
        int at=CoopFirstShopSmoke.findDrop(r,WornKey.class);
        CoopFirstShopSmoke.moveFixture(r,h,at);CoopFirstShopSmoke.act(r,h,Kind.PICKUP_KEY,-1);
        int lock=-1;for(int c=0;c<r.floor.length();c++)if(r.floor.map[c]==Terrain.LOCKED_EXIT){lock=c;break;}
        check(lock>=0,"actual original boss lock");
        CoopFirstShopSmoke.moveFixture(r,h,CoopTransitionSmoke.adjacent(r.floor,lock));CoopFirstShopSmoke.act(r,h,Kind.UNLOCK,lock);
        CoopTransitionSmoke.clearThreats(r);CoopFirstShopSmoke.descend(r);
        check(Dungeon.depth==6,"actual generated D6");
        Shopkeeper merchant=null;for(Mob mob:r.floor.mobs)if(mob instanceof Shopkeeper)merchant=(Shopkeeper)mob;
        check(merchant!=null&&Actor.findById(merchant.id())==merchant,"physical native shopkeeper");
        CoopTransitionSmoke.clearThreats(r);
        CoopFirstShopSmoke.moveFixture(r,h,CoopTransitionSmoke.adjacent(r.floor,merchant.pos));
        check(h.belongings.getItem(Ankh.class)==null&&peer.belongings.getItem(Ankh.class)==null,"no injected Ankh before actual buy");
        CoopShopBook.OfferView offer=null;
        for(CoopShopBook.OfferView row:r.driver.journal().snapshot(seat).shopOffers)
            if("Ankh".equals(row.knownType)&&row.category==CoopShopBook.Category.SHARED_ORIGINAL){offer=row;break;}
        check(offer!=null,"actual original generated Ankh stock");
        int cost=offer.price;
        if(Dungeon.gold<cost){
            r.floor.drop(new Gold(cost-Dungeon.gold),h.pos);CoopFirstShopSmoke.act(r,h,Kind.PICKUP_GOLD,-1);
        }
        CoopFirstShopSmoke.act(r,h,Kind.BUY_OFFER,offer.id);
        Ankh purchased=h.belongings.getItem(Ankh.class);
        check(purchased!=null&&!purchased.isBlessed()&&peer.belongings.getItem(Ankh.class)==null,"native shared merchant sells exactly one physical unblessed Ankh to actual seat");
        for(CoopShopBook.OfferView row:r.driver.journal().snapshot(1-seat).shopOffers)
            check(row.id!=offer.id,"same actual native item stock consumed for both");
        int a=-1,b=-1;
        for(int c=0;c<r.floor.length()&&a<0;c++)if(safe(r,c))
            for(int d=0;d<r.floor.length();d++)if(d!=c&&safe(r,d)&&r.floor.adjacent(c,d)){a=c;b=d;break;}
        check(a>=0,"adjacent controlled position");
        CoopFirstShopSmoke.moveFixture(r,h,a);CoopFirstShopSmoke.moveFixture(r,peer,b);h.HP=1;peer.HP=peer.HT=2000;
        PotionOfHealing healing=new PotionOfHealing();healing.identify();check(healing.collect(peer.belongings.backpack),"physical rescue-potion fixture");
        die(h);r.party.refreshVision();expectOffer(r,seat,false);
        check(h.belongings.getItem(Ankh.class)==purchased,"real consumed only on confirmed unrescued native boundary");
        origin(r.checkpoint());
    }
    static void rescueD6(CoopGeneratedRun r,int seat){
        Hero h=hero(r,seat),peer=hero(r,1-seat);int at=h.pos,used=Statistics.ankhsUsed;
        expectOffer(r,seat,false);confirm(r,seat,-1,false);
        CoopConsumableSmoke.waitDue(r,peer);
        check(r.party.inputs().submit(1-seat,r.party.inputs().lastSequence(1-seat)+1,r.party.inputs().epoch(),Kind.RESCUE,h.id(),0)
                &&r.driver.advanceOne()==CoopFloorDriver.Result.ADVANCED,"actual supported native rescue channel");sync(r);
        for(int n=0;r.party.life(seat)==CoopParty.Life.DOWNED;n++){check(n<300,"native rescue completion");CoopTenguSmoke.next(r);}
        check(r.party.life(seat)==CoopParty.Life.ACTIVE&&h.pos==at&&!h.belongings.lostInventory()
                &&h.belongings.getItem(Ankh.class)!=null&&Statistics.ankhsUsed==used&&r.party.ankhOfferToken(seat)==0,
                "normal production partner rescue wins before unblessed Ankh");origin(r.checkpoint());
    }
    static void markerReady(CoopGeneratedRun r,int seat){
        Hero h=hero(r,seat),peer=hero(r,1-seat);
        check(r.party.life(seat)==CoopParty.Life.ACTIVE&&h.belongings.lostInventory()
                &&h.belongings.getItem(Ankh.class)==null&&!peer.belongings.lostInventory()
                &&r.driver.journal().snapshot(seat).inventory.size()==2,"real saved production resurrection state");
        int at=marker(r,seat);
        CoopFirstShopSmoke.moveFixture(r,h,at);
        check(r.party.ankhOfferToken(seat)==0,"consumed offer is not recreated");
        origin(r.checkpoint());
    }
    static void productionTerminal(CoopGeneratedRun r,int seat,int holder,boolean keep,boolean surface){
        com.shatteredpixel.shatteredpixeldungeon.items.Amulet original=amulet(r,holder);
        prepareDeath(r,seat,false); // production only, no diagnostic upgrade
        if(surface){
            check(Dungeon.depth==1&&r.party.ascending(),"actual normal mainline ascent reached surface");
            lethalPulse(r,seat,true);expectOffer(r,seat,true);shared(r,seat,holder,keep,true);
        }else{
            check(Dungeon.depth==26,"actual original final floor");
            die(hero(r,seat));r.party.refreshVision();expectOffer(r,seat,false);
            int used=Statistics.ankhsUsed;confirm(r,seat,holder,keep);expire(r,seat);
            assertRetained(r,seat,holder,keep,original,used);
            check(!r.party.canVoteFinish(0)&&!r.party.canVoteFinish(1),"normal production living debt prevents irreversible finish");
            recover(r,seat);finishVotes(r,26);
        }
        origin(r.checkpoint());
    }
    public static void main(String[] args)throws Exception{
        String mode=args[0];int seat=Integer.parseInt(args[1]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-production-lostpack-"),"0.3.2fix1",1006);
        try(CoopGeneratedRun r=restore(Paths.get(args[2]))){
            if("write-shop".equals(mode)){actualD6Purchase(r,seat);save(r,Paths.get(args[3]));}
            else if("rescue".equals(mode))rescueD6(r,seat);
            else if("marker-ready".equals(mode)){markerReady(r,seat);save(r,Paths.get(args[3]));}
            else if("verify-recovered".equals(mode)){
                check(!hero(r,seat).belongings.lostInventory()&&r.driver.journal().snapshot(seat).inventory.size()>2
                        &&hero(r,seat).belongings.getItem(Ankh.class)==null,"genuine CLI marker pickup restores locked physical inventory once");
                origin(r.checkpoint());
            }else productionTerminal(r,seat,Integer.parseInt(args[3]),Boolean.parseBoolean(args[4]),"surface".equals(mode));
            System.out.println("PASS actual normal production unblessed "+mode+" seat="+seat);
        }
    }
}
