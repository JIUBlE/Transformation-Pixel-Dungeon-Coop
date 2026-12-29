package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfDivination;
import com.watabou.utils.Reflection;
import java.util.HashSet;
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
    private static JsonValue hiddenRing(Remote r){
        for(JsonValue item:r.f().get("inventory"))if((item.getInt("equipSlotMask")&24)!=0
                &&!item.getBoolean("levelKnown")&&!item.getBoolean("curseKnown"))return item;
        throw new AssertionError("missing private unappraised ring");
    }
    private static void divination(int seat)throws Exception{
        String[] tokens={CoopNativeServer.newToken(),CoopNativeServer.newToken()};
        CoopNativeServer server=new CoopNativeServer(0,tokens[0],tokens[1]);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-divination-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob mob:r.floor.mobs.toArray(new Mob[0]))if(mob.alignment==Char.Alignment.ENEMY)mob.destroyWithoutRewards();
                    Ring.initGems();
                    for(Class<? extends Potion> p:new HashSet<>(Potion.getUnknown()))Reflection.newInstance(p).identify(false);
                    for(Class<? extends Scroll> q:new HashSet<>(Scroll.getUnknown()))Reflection.newInstance(q).identify(false);
                    for(Class<? extends Ring> ring:new HashSet<>(Ring.getUnknown()))if(ring!=RingOfHaste.class)Reflection.newInstance(ring).setKnown();
                    ScrollOfDivination source=new ScrollOfDivination();
                    check(source.isKnown()&&source.quantity(2).collect(r.party.heroes()[seat].belongings.backpack),"native identified source");
                    for(int s=0;s<2;s++){
                        RingOfHaste own=new RingOfHaste();own.level(s+1);own.cursed=s==seat;
                        check(!own.isKnown()&&own.collect(r.party.heroes()[s].belongings.backpack),"independent unappraised rings");
                    }
                    r.party.refreshVision();server.serve(r);
                }
            }catch(Throwable ex){ex.printStackTrace();failure.set(ex);server.close();}
        },"native-divination-authority");
        authority.start();
        try(Remote reader=new Remote(server.port(),seat,tokens[seat]);Remote mate=new Remote(server.port(),1-seat,tokens[1-seat])){
            readerDue(reader,mate);
            String prior=hiddenRing(reader).getString("displayName");
            check(prior.equals(hiddenRing(mate).getString("displayName")),"same unknown native gem");
            int handle=-1;
            for(JsonValue i:reader.f().get("inventory"))if("ScrollOfDivination".equals(i.getString("knownType","")))handle=i.getInt("handle");
            check(handle>0,"private physical source handle");
            long seq=reader.client.submit(Kind.READ_SCROLL,handle,0);
            await(()->reader.ack(seq,true)&&reader.f().getInt("divinationSerial")==1&&mate.f().getLong("revision")==reader.f().getLong("revision"),reader,mate);
            String discovered=reader.f().get("divinationNames").getString(0);
            check(!prior.equals(discovered)&&discovered.equals(hiddenRing(reader).getString("displayName"))
                    &&discovered.equals(hiddenRing(mate).getString("displayName"))
                    &&reader.f().get("divinationNames").size==1&&mate.f().getInt("divinationSerial")==0
                    &&mate.f().get("divinationNames").size==0&&knownCount(reader,"ScrollOfDivination")==1,
                    "shared discovered type, receipt and consumed inventory private");
            reader.close();await(()->mate.f().getBoolean("paused"),mate);
            try(Remote resumed=new Remote(server.port(),seat,tokens[seat])){
                readerDue(resumed,mate);
                check(resumed.f().getInt("divinationSerial")==1&&discovered.equals(resumed.f().get("divinationNames").getString(0)),
                        "actual reconnect restores reader receipt");
                int next=-1;for(JsonValue i:resumed.f().get("inventory"))if("ScrollOfDivination".equals(i.getString("knownType","")))next=i.getInt("handle");
                check(next>0,"surviving source");
                long read=resumed.client.submit(Kind.READ_SCROLL,next,0);
                await(()->resumed.ack(read,true)&&resumed.f().getInt("divinationSerial")==2&&knownCount(resumed,"ScrollOfDivination")==0,resumed,mate);
                check(resumed.f().get("divinationNames").size==0&&mate.f().getInt("divinationSerial")==0,
                        "empty result still one physical native turn, no partner report");
            }
            System.out.println("PASS actual TCP divination receipt, shared discovery and reconnect seat="+seat);
        }finally{server.close();authority.join(10000);}
        check(!authority.isAlive()&&failure.get()==null,"authority stopped: "+failure.get());
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);
        if(args.length>1&&args[1].equals("divination")){divination(seat);return;}
        String[] tokens={CoopNativeServer.newToken(),CoopNativeServer.newToken()};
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
