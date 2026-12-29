package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.*;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import java.nio.file.*;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;

/** Two actual authenticated clients: unknown scroll -> private selector ->
 * transport loss/reconnect -> resolve. All actions use production TCP protocol. */
public final class CoopUnknownScrollNetworkSmoke {
    static JsonValue ring(Remote r){
        for(JsonValue item:r.f().get("inventory"))
            if("RingOfHaste".equals(item.getString("knownType","")))return item;
        throw new AssertionError("missing owned ring");
    }
    static int knownCount(Remote r,String family){
        int count=0;for(JsonValue i:r.f().get("inventory"))if(family.equals(i.getString("knownType","")))count+=i.getInt("quantity");
        return count;
    }
    static void readerDue(Remote reader,Remote mate)throws Exception{
        for(int i=0;i<20;i++){
            await(()->stable(reader,mate),reader,mate);
            if(reader.f().getInt("dueSlot")==reader.client.slot())return;
            int id=player(mate.f(),mate.client.slot()).getInt("id");long rev=mate.f().getLong("revision");
            check(mate.client.submit(Kind.WAIT,-1,0)>=0,"other native decision");
            await(()->mate.event(id,"WAIT",rev)!=null,reader,mate);
        }
        throw new AssertionError("reader never reached decision");
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String[] tokens={CoopNativeServer.newToken(),CoopNativeServer.newToken()};
        CoopNativeServer server=new CoopNativeServer(0,tokens[0],tokens[1]);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-scroll-selector-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob mob:r.floor.mobs.toArray(new Mob[0]))if(mob.alignment==Char.Alignment.ENEMY)mob.destroyWithoutRewards();
                    Scroll.initLabels();
                    Hero reader=r.party.heroes()[seat],mate=r.party.heroes()[1-seat];
                    ScrollOfUpgrade scroll=new ScrollOfUpgrade();
                    check(!scroll.isKnown()&&scroll.quantity(2).collect(reader.belongings.backpack),"native unknown physical fixture");
                    RingOfHaste own=new RingOfHaste(),other=new RingOfHaste();
                    own.level(1);own.identify(false);other.level(0);other.identify(false);
                    check(own.collect(reader.belongings.backpack)&&other.collect(mate.belongings.backpack),"independent native inventory");
                    r.party.refreshVision();server.serve(r);
                }
            }catch(Throwable ex){ex.printStackTrace();failure.set(ex);server.close();}
        },"native-unknown-selector-authority");
        authority.start();
        try(Remote reader=new Remote(server.port(),seat,tokens[seat]);Remote mate=new Remote(server.port(),1-seat,tokens[1-seat])){
            readerDue(reader,mate);
            JsonValue source=null;
            for(JsonValue i:reader.f().get("inventory"))if(i.getBoolean("unknownScrollAllowed")&&i.getInt("quantity")==2){source=i;break;}
            check(source!=null&&source.get("knownType").isNull()&&!source.getBoolean("directScrollAllowed")&&!source.getBoolean("targetScrollAllowed"),"reader sees generic rune only");
            int h=source.getInt("handle"),id=player(reader.f(),seat).getInt("id");
            long rev=reader.f().getLong("revision"),seq=reader.client.submit(Kind.READ_SCROLL,h,0);
            check(seq>=0,"read sent");
            await(()->reader.ack(seq,true)&&reader.event(id,"READ_SCROLL",rev)!=null&&mate.event(id,"READ_SCROLL",rev)!=null
                    &&reader.f().getInt("pendingScrollToken")>0,reader,mate);
            final int token=reader.f().getInt("pendingScrollToken");
            check("ScrollOfUpgrade".equals(reader.f().getString("pendingScrollType"))
                    &&mate.f().getInt("pendingScrollToken")==0&&mate.f().get("pendingScrollType").isNull()
                    &&knownCount(reader,"ScrollOfUpgrade")==1&&mate.event(id,"READ_SCROLL",rev).getInt("targetId")==-1,"only reader's private selector and exact consumed source");
            long bad=mate.client.submit(Kind.RESOLVE_PENDING_SCROLL,ring(mate).getInt("handle"),token);
            check(bad>=0,"foreign resolve packet sent");
            await(()->mate.ack(bad,false),reader,mate);
            long skip=reader.client.submit(Kind.STANDBY_ON,-1,0);
            check(skip>=0,"modal bypass packet sent");
            await(()->reader.ack(skip,false),reader,mate);
            reader.close();
            await(()->mate.f().getBoolean("paused"),mate);
            try(Remote resumed=new Remote(server.port(),seat,tokens[seat])){
                readerDue(resumed,mate);
                check(resumed.f().getInt("pendingScrollToken")==token&&knownCount(resumed,"ScrollOfUpgrade")==1,"reconnect resumes detached unit");
                int target=ring(resumed).getInt("handle");
                long wrong=resumed.client.submit(Kind.RESOLVE_PENDING_SCROLL,target,token+1);
                check(wrong>=0,"stale token packet sent");
                await(()->resumed.ack(wrong,true)&&resumed.rejected(wrong),resumed,mate);
                check(resumed.f().getInt("pendingScrollToken")==token&&ring(resumed).getInt("displayedLevel")==1,"stale token no effect");
                long before=resumed.f().getLong("revision"),resolved=resumed.client.submit(Kind.RESOLVE_PENDING_SCROLL,target,token);
                check(resolved>=0,"valid selection sent");
                await(()->resumed.ack(resolved,true)&&resumed.event(id,"RESOLVE_PENDING_SCROLL",before)!=null
                        &&mate.event(id,"RESOLVE_PENDING_SCROLL",before)!=null&&resumed.f().getInt("pendingScrollToken")==0,resumed,mate);
                check(ring(resumed).getInt("displayedLevel")==2&&ring(mate).getInt("displayedLevel")==0
                        &&knownCount(resumed,"ScrollOfUpgrade")==1&&mate.event(id,"RESOLVE_PENDING_SCROLL",before).getInt("targetId")==-1,
                        "native upgrade applied only to reader after reconnect, no second consumption");
            }
            System.out.println("PASS actual TCP private pending scroll reconnect and late-token rejection seat="+seat);
        }finally{server.close();authority.join(10000);}
        check(!authority.isAlive()&&failure.get()==null,"authority stopped: "+failure.get());
    }
}
