package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.*;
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
    private static JsonValue prism(Remote remote,int slot){
        if(remote.f()==null)return null;
        JsonValue found=null;
        for(JsonValue e:remote.f().get("entities"))
            if("PrismaticSprite".equals(e.getString("spriteType",null))&&e.getInt("summonOwnerSlot",-1)==slot){
                check(found==null,"no duplicate guardian projection");found=e;
            }
        return found;
    }
    private static int prismHandle(Remote owner){
        for(JsonValue item:owner.f().get("inventory"))
            if("ScrollOfPrismaticImage".equals(item.getString("knownType",null)))return item.getInt("handle");
        throw new AssertionError("missing private physical prismatic source");
    }
    private static void prismatic(int seat)throws Exception{
        String[] tokens={CoopNativeServer.newToken(),CoopNativeServer.newToken()};
        CoopNativeServer server=new CoopNativeServer(0,tokens[0],tokens[1]);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-prism-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob mob:r.floor.mobs.toArray(new Mob[0]))if(mob.alignment==Char.Alignment.ENEMY)mob.destroyWithoutRewards();
                    Hero owner=r.party.heroes()[seat];
                    com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfPrismaticImage src=
                            new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfPrismaticImage();
                    src.identify(false);
                    check(src.quantity(2).collect(owner.belongings.backpack),"owned native scroll");
                    int cell=-1;
                    for(int c=0;c<r.floor.length();c++)if(r.floor.insideMap(c)&&r.floor.adjacent(c,owner.pos)
                            &&r.floor.passable[c]&&!r.floor.pit[c]&&r.floor.traps.get(c)==null&&r.floor.plants.get(c)==null
                            &&com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(c)==null){cell=c;break;}
                    check(cell>=0,"generated native enemy fixture");
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat rat=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat();
                    rat.pos=cell;rat.state=rat.HUNTING;rat.HP=rat.HT=250;
                    r.floor.mobs.add(rat);com.shatteredpixel.shatteredpixeldungeon.actors.Actor.addDelayed(rat,100);
                    r.party.refreshVision();
                    server.serve(r);
                }
            }catch(Throwable ex){ex.printStackTrace();failure.set(ex);server.close();}
        },"native-prismatic-authority");
        authority.start();
        try(Remote owner=new Remote(server.port(),seat,tokens[seat]);Remote mate=new Remote(server.port(),1-seat,tokens[1-seat])){
            readerDue(owner,mate);int ownId=player(owner.f(),seat).getInt("id");
            long rev=owner.f().getLong("revision"),seq=owner.client.submit(Kind.READ_SCROLL,prismHandle(owner),0);
            await(()->owner.ack(seq,true)&&owner.event(ownId,"READ_SCROLL",rev)!=null&&mate.event(ownId,"READ_SCROLL",rev)!=null,owner,mate);
            for(int i=0;i<12&&prism(owner,seat)==null;i++){
                await(()->stable(owner,mate),owner,mate);
                Remote due=owner.f().getInt("dueSlot")==seat?owner:mate;
                int actor=player(due.f(),due.client.slot()).getInt("id");long before=due.f().getLong("revision");
                check(due.client.submit(Kind.WAIT,-1,0)>=0,"normal personal wait");
                await(()->due.event(actor,"WAIT",before)!=null,owner,mate);
            }
            await(()->stable(owner,mate)&&prism(owner,seat)!=null&&prism(mate,seat)!=null,owner,mate);
            int id=prism(owner,seat).getInt("id");
            check(prism(mate,seat).getInt("id")==id&&prism(owner,1-seat)==null&&prism(mate,1-seat)==null
                    &&prism(owner,seat).getInt("summonFadeTicks")==-1&&knownCount(owner,"ScrollOfPrismaticImage")==1
                    &&knownCount(mate,"ScrollOfPrismaticImage")==0,"dual TCP one physical source and same native owner/actor");
            owner.close();await(()->mate.f().getBoolean("paused"),mate);
            try(Remote resumed=new Remote(server.port(),seat,tokens[seat])){
                readerDue(resumed,mate);
                check(prism(resumed,seat)!=null&&prism(resumed,seat).getInt("id")==id,"authenticated reconnect retains actual guardian");
                long before=resumed.f().getLong("revision"),again=resumed.client.submit(Kind.READ_SCROLL,prismHandle(resumed),0);
                await(()->resumed.ack(again,true)&&resumed.event(ownId,"READ_SCROLL",before)!=null&&mate.event(ownId,"READ_SCROLL",before)!=null,resumed,mate);
                check(prism(resumed,seat)!=null&&prism(resumed,seat).getInt("id")==id
                        &&knownCount(resumed,"ScrollOfPrismaticImage")==0&&prism(resumed,1-seat)==null,
                        "real native re-read preserves single owner instance after reconnect");
            }
            System.out.println("PASS actual TCP prismatic native summon, private source and reconnect seat="+seat);
        }finally{server.close();authority.join(10000);}
        check(!authority.isAlive()&&failure.get()==null,"authority stopped");
    }
    static JsonValue markedRat(Remote remote){
        if(remote.f()!=null)for(JsonValue e:remote.f().get("entities"))if("Rat".equals(e.getString("type")))return e;
        return null;
    }
    static int markMask(Remote remote){
        JsonValue rat=markedRat(remote);return rat==null?-1:rat.getInt("soulMarkOwners");
    }
    static void zapMark(Remote owner,Remote mate,int expected)throws Exception{
        readerDue(owner,mate);
        int handle=-1;
        for(JsonValue i:owner.f().get("inventory"))if("WandOfMagicMissile".equals(i.getString("knownType",""))&&i.getBoolean("zapAllowed")){handle=i.getInt("handle");break;}
        check(handle>0&&markedRat(owner)!=null,"private native staff/wand and visible rat");
        int id=player(owner.f(),owner.client.slot()).getInt("id"),cell=markedRat(owner).getInt("cell");
        long before=owner.f().getLong("revision"),seq=owner.client.submit(Kind.ZAP_WAND,handle,cell);
        await(()->owner.ack(seq,true)&&owner.event(id,"ZAP_WAND",before)!=null&&mate.event(id,"ZAP_WAND",before)!=null
                &&markMask(owner)==expected&&markMask(mate)==expected,owner,mate);
    }
    private static void soulMark(int seat)throws Exception{
        String[] tokens={CoopNativeServer.newToken(),CoopNativeServer.newToken()};
        CoopNativeServer server=new CoopNativeServer(0,tokens[0],tokens[1]);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-warlock-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                    for(Mob mob:r.floor.mobs.toArray(new Mob[0]))if(mob.alignment==Char.Alignment.ENEMY)mob.destroyWithoutRewards();
                    Hero[] h=r.party.heroes();
                    com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile[] w=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile[2];
                    for(int i=0;i<2;i++){
                        h[i].subClass=HeroSubClass.WARLOCK;Talent.initSubclassTalents(h[i]);
                        w[i]=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile();
                        w[i].level(35+i);w[i].identify(false);check(w[i].collect(h[i].belongings.backpack),"actual caster item");
                    }
                    r.party.refreshVision();int cell=-1;
                    for(int c=0;c<r.floor.length();c++){
                        if(!r.floor.insideMap(c)||!r.floor.passable[c]||r.floor.pit[c]||com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(c)!=null
                                ||r.floor.traps.get(c)!=null||r.floor.plants.get(c)!=null||r.floor.getTransition(c)!=null
                                ||!h[0].fieldOfView[c]||!h[1].fieldOfView[c])continue;
                        boolean ok=true;
                        for(int i=0;i<2;i++){
                            com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica path=new com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica(h[i].pos,c,w[i].collisionProperties(c));
                            int at=path.path.indexOf(c),other=path.path.indexOf(h[1-i].pos);
                            if(at<0||at>path.dist||other>=0&&other<at||r.floor.distance(h[i].pos,c)<2)ok=false;
                        }
                        if(ok){cell=c;break;}
                    }
                    check(cell>=0,"visible original native rat fixture");
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat rat=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat();
                    rat.pos=cell;rat.state=rat.PASSIVE;rat.HP=rat.HT=5000;r.floor.mobs.add(rat);
                    com.shatteredpixel.shatteredpixeldungeon.actors.Actor.addDelayed(rat,100);
                    r.party.refreshVision();server.serve(r);
                }
            }catch(Throwable ex){ex.printStackTrace();failure.set(ex);server.close();}
        },"native-warlock-authority");
        authority.start();
        try(Remote owner=new Remote(server.port(),seat,tokens[seat]);Remote mate=new Remote(server.port(),1-seat,tokens[1-seat])){
            readerDue(owner,mate);check(markMask(owner)==0&&markMask(mate)==0,"no marker before genuine cast");
            zapMark(owner,mate,1<<seat);
            int targetId=markedRat(owner).getInt("id");
            owner.close();await(()->mate.f().getBoolean("paused"),mate);
            try(Remote resumed=new Remote(server.port(),seat,tokens[seat])){
                readerDue(resumed,mate);
                check(markedRat(resumed).getInt("id")==targetId&&markMask(resumed)==(1<<seat)&&markMask(mate)==(1<<seat),"reconnect retains exact marked native actor");
                zapMark(mate,resumed,3);
                check(markedRat(mate).getInt("id")==targetId&&markedRat(resumed).getInt("id")==targetId,"two actual TCP casts, one native target and two independent marks");
            }
            System.out.println("PASS actual TCP Warlock mark, dual ownership and authenticated reconnect seat="+seat);
        }finally{server.close();authority.join(10000);}
        check(!authority.isAlive()&&failure.get()==null,"authority stopped");
    }
    private static void potionThrow(int seat)throws Exception{
        String[] tokens={CoopNativeServer.newToken(),CoopNativeServer.newToken()};
        CoopNativeServer server=new CoopNativeServer(0,tokens[0],tokens[1]);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-potion-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob mob:r.floor.mobs.toArray(new Mob[0]))if(mob.alignment==Char.Alignment.ENEMY)mob.destroyWithoutRewards();
                    for(Hero h:r.party.heroes()){
                        Potion potion=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength();
                        potion.quantity(2);potion.identify();
                        check(potion.collect(h.belongings.backpack),"physical bottle stack");
                    }
                    r.party.refreshVision();server.serve(r);
                }
            }catch(Throwable ex){ex.printStackTrace();failure.set(ex);server.close();}
        },"native-potion-authority");
        authority.start();
        try(Remote owner=new Remote(server.port(),seat,tokens[seat]);Remote mate=new Remote(server.port(),1-seat,tokens[1-seat])){
            readerDue(owner,mate);
            throwBottle(owner,mate);
            owner.close();await(()->mate.f().getBoolean("paused"),mate);
            try(Remote resumed=new Remote(server.port(),seat,tokens[seat])){
                readerDue(resumed,mate);
                check(knownCount(resumed,"PotionOfStrength")==1&&knownCount(mate,"PotionOfStrength")==2,"reconnect retains private exact stack counts");
                throwBottle(mate,resumed);
                check(knownCount(resumed,"PotionOfStrength")==1&&knownCount(mate,"PotionOfStrength")==1,"both seats used one native potion");
            }
            System.out.println("PASS actual TCP potion throw, private stacks, synchronized impact and reconnect seat="+seat);
        }finally{server.close();authority.join(10000);}
        check(!authority.isAlive()&&failure.get()==null,"authority stopped");
    }
    static void throwBottle(Remote owner,Remote mate)throws Exception{
        readerDue(owner,mate);
        int handle=-1;
        for(JsonValue i:owner.f().get("inventory"))
            if("PotionOfStrength".equals(i.getString("knownType",""))&&i.getBoolean("drinkAllowed")){handle=i.getInt("handle");break;}
        int slot=owner.client.slot(),id=player(owner.f(),slot).getInt("id"),cell=safeAdjacent(owner.f(),slot);
        check(handle>0&&cell>=0,"private source and visible ground");
        long before=owner.f().getLong("revision"),count=knownCount(owner,"PotionOfStrength"),seq=owner.client.submit(Kind.THROW_POTION,handle,cell);
        await(()->owner.ack(seq,true)&&owner.event(id,"THROW_POTION",before)!=null&&mate.event(id,"THROW_POTION",before)!=null
                &&knownCount(owner,"PotionOfStrength")==count-1,owner,mate);
        check(owner.event(id,"THROW_POTION",before).getInt("targetCell")==cell&&owner.event(id,"THROW_POTION",before).getInt("targetId")==-1,
                "visible world impact without private inventory handle");
        JsonValue other=mate.event(id,"THROW_POTION",before);
        check(other.getInt("targetId")==-1&&(other.getInt("targetCell")==cell||other.getInt("targetCell")==-1),"partner target is visibility-clipped");
    }
    private static boolean buff(JsonValue frame,int seat,String type){
        for(JsonValue b:player(frame,seat).get("buffs"))if(type.equals(b.asString()))return true;
        return false;
    }
    private static void emergencySplashWire(int seat,boolean self)throws Exception{
        String[] tokens={CoopNativeServer.newToken(),CoopNativeServer.newToken()};
        CoopNativeServer server=new CoopNativeServer(0,tokens[0],tokens[1]);
        int target=self?seat:1-seat;
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-splash-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob mob:r.floor.mobs.toArray(new Mob[0]))if(mob.alignment==Char.Alignment.ENEMY)mob.destroyWithoutRewards();
                    Hero[] h=r.party.heroes();
                    Potion p=new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfMindVision();p.quantity(2);p.identify();
                    check(p.collect(h[seat].belongings.backpack),"actual physical safety bottle");
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(h[target],com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning.class).reignite(h[target],8);
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(h[target],com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze.class).set(8);
                    r.party.refreshVision();server.serve(r);
                }
            }catch(Throwable ex){ex.printStackTrace();failure.set(ex);server.close();}
        },"native-emergency-splash");
        authority.start();
        try(Remote owner=new Remote(server.port(),seat,tokens[seat]);Remote mate=new Remote(server.port(),1-seat,tokens[1-seat])){
            readerDue(owner,mate);
            check(buff(owner.f(),target,"Burning")&&buff(mate.f(),target,"Ooze"),"both seats actually see affected party member");
            int handle=-1;
            for(JsonValue i:owner.f().get("inventory"))if("PotionOfMindVision".equals(i.getString("knownType","")))handle=i.getInt("handle");
            check(handle>0,"private physical bottle handle");
            int actor=player(owner.f(),seat).getInt("id"),cell=player(owner.f(),target).getInt("cell");
            long before=owner.f().getLong("revision"),seq=owner.client.submit(Kind.THROW_POTION,handle,cell);
            await(()->owner.ack(seq,true)&&owner.event(actor,"THROW_POTION",before)!=null&&mate.event(actor,"THROW_POTION",before)!=null
                    &&!buff(owner.f(),target,"Burning")&&!buff(mate.f(),target,"Ooze")&&knownCount(owner,"PotionOfMindVision")==1,owner,mate);
            check(!buff(owner.f(),target,"MindVision")&&!buff(mate.f(),target,"Blindness")&&owner.event(actor,"THROW_POTION",before).getInt("targetCell")==cell,
                    "native visible cleanse, not a drink or unintended friendly attack");
            System.out.println("PASS actual TCP emergency splash seat="+seat+" self="+self);
        }finally{server.close();authority.join(10000);}
        check(!authority.isAlive()&&failure.get()==null,"authority stopped");
    }
    private static void durableBurst(int seat)throws Exception{
        Path room=Files.createTempDirectory("tpd-durable-burst-");
        CoopRoomStore store=new CoopRoomStore(room);
        String[] tokens={CoopNativeServer.newToken(),CoopNativeServer.newToken()};
        CoopNativeServer server=new CoopNativeServer(0,tokens[0],tokens[1]);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),room.resolve("profile"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob mob:r.floor.mobs.toArray(new Mob[0]))if(mob.alignment==Char.Alignment.ENEMY)mob.destroyWithoutRewards();
                    r.party.refreshVision();server.serve(r,store);
                }
            }catch(Throwable ex){ex.printStackTrace();failure.set(ex);server.close();}
        },"native-durable-burst");
        authority.start();
        boolean storeClosed=false;
        try(Remote a=new Remote(server.port(),seat,tokens[seat]);Remote b=new Remote(server.port(),1-seat,tokens[1-seat])){
            await(()->stable(a,b),a,b);
            long initialRevision=a.f().getLong("revision"),initialWrites=store.successfulWrites();
            for(int i=0;i<16;i++){
                await(()->stable(a,b),a,b);
                Remote due=a.f().getInt("dueSlot")==seat?a:b;
                long before=due.f().getLong("revision");
                int actor=player(due.f(),due.client.slot()).getInt("id");
                long seq=due.client.submit(Kind.WAIT,-1,0);
                await(()->due.ack(seq,true)&&a.event(actor,"WAIT",before)!=null&&b.event(actor,"WAIT",before)!=null&&stable(a,b),a,b);
                long disk=store.read().getBundle("driver").getBundle("journal").getLong("revision");
                check(disk>=a.f().getLong("revision")&&disk>=b.f().getLong("revision"),"disk checkpoint precedes every settled frame");
            }
            await(()->stable(a,b),a,b);
            long last=a.f().getLong("revision"),events=last-initialRevision,writes=store.successfulWrites()-initialWrites;
            check(events>16&&writes>0&&writes<events,"real native burst reduces writes: events="+events+" writes="+writes);
            for(Remote remote:new Remote[]{a,b}){
                long previous=initialRevision;
                for(JsonValue packet:remote.packets)if("frame".equals(packet.getString("type"))&&packet.getLong("revision")>initialRevision){
                    check(packet.getLong("revision")==previous+1,"every original event delivered without reordering or gaps");
                    previous=packet.getLong("revision");
                }
                check(previous==last,"all distinct revisions delivered");
            }
            a.close();await(()->b.f().getBoolean("paused"),b);
            try(Remote resumed=new Remote(server.port(),seat,tokens[seat])){
                await(()->stable(resumed,b),resumed,b);
                check(resumed.f().getLong("revision")==last,"reconnect returns last committed revision");
                byte[] checkpoint=Files.readAllBytes(room.resolve("coop-room-v1.dat"));
                // Real loss of exclusive write lock. The old checkpoint must
                // remain intact and no partially settled burst may be sent.
                store.close();storeClosed=true;
                Remote due=resumed.f().getInt("dueSlot")==seat?resumed:b;
                long seq=due.client.submit(Kind.WAIT,-1,0);
                await(()->due.ack(seq,true)&&saveFailed(resumed)&&saveFailed(b),resumed,b);
                check(resumed.f().getLong("revision")==last&&b.f().getLong("revision")==last,"no uncommitted world frame published on save failure");
                check(java.util.Arrays.equals(checkpoint,Files.readAllBytes(room.resolve("coop-room-v1.dat"))),"prior durable checkpoint remains byte exact");
                try(CoopRoomStore reader=new CoopRoomStore(room)){
                    check(reader.read().getBundle("driver").getBundle("journal").getLong("revision")==last,"prior verified checkpoint still readable");
                }
            }
            System.out.println("PASS durable actual TCP burst seat="+seat+" events="+events+" checkpoint writes="+writes+" ordered publication, reconnect, real lock loss");
        }finally{server.close();authority.join(10000);if(!storeClosed)store.close();}
        check(!authority.isAlive()&&failure.get()==null,"authority stopped");
    }
    static boolean saveFailed(Remote remote){
        for(JsonValue packet:remote.packets)if("status".equals(packet.getString("type"))&&"SAVE_FAILURE".equals(packet.getString("code")))return true;
        return false;
    }
    private static JsonValue talentRow(Remote r,Talent talent){
        for(JsonValue t:r.f().get("talents"))if(t.getInt("id")==talent.ordinal()+1)return t;
        return null;
    }
    private static void talentWire(int seat)throws Exception{
        Talent own=seat==0?Talent.HEARTY_MEAL:Talent.EMPOWERING_MEAL;
        Talent foreign=seat==0?Talent.EMPOWERING_MEAL:Talent.HEARTY_MEAL;
        String[] tokens={CoopNativeServer.newToken(),CoopNativeServer.newToken()};
        Path room=Files.createTempDirectory("tpd-talents-wire-");
        CoopRoomStore store=new CoopRoomStore(room);
        CoopNativeServer server=new CoopNativeServer(0,tokens[0],tokens[1]);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),room.resolve("profile"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob mob:r.floor.mobs.toArray(new Mob[0]))if(mob.alignment==Char.Alignment.ENEMY)mob.destroyWithoutRewards();
                    Hero h=r.party.heroes()[seat];h.earnExp(h.maxExp(),null);
                    r.party.refreshVision();server.serve(r,store);
                }
            }catch(Throwable ex){ex.printStackTrace();failure.set(ex);server.close();}
        },"native-talent-authority");
        authority.start();
        try(Remote owner=new Remote(server.port(),seat,tokens[seat]);Remote mate=new Remote(server.port(),1-seat,tokens[1-seat])){
            readerDue(owner,mate);
            check(talentRow(owner,own).getBoolean("upgradeAllowed")&&talentRow(mate,own)==null,"owner-only upgrade projection");
            long rejected=owner.client.submit(Kind.UPGRADE_TALENT,foreign.ordinal()+1,0);
            await(()->owner.ack(rejected,true)&&owner.rejected(rejected)&&stable(owner,mate),owner,mate);
            long before=owner.f().getLong("revision");
            float decision=owner.f().getFloat("decisionTime");
            float mateTime=player(owner.f(),1-seat).getFloat("nextTime");
            int actor=player(owner.f(),seat).getInt("id");
            long seq=owner.client.submit(Kind.UPGRADE_TALENT,own.ordinal()+1,0);
            await(()->owner.ack(seq,true)&&owner.event(actor,"UPGRADE_TALENT",before)!=null
                    &&mate.event(actor,"UPGRADE_TALENT",before)!=null&&stable(owner,mate)
                    &&talentRow(owner,own).getInt("rank")==1,owner,mate);
            check(talentRow(mate,own)==null&&owner.f().get("talentPoints").getInt(0)==0,"private spent point");
            check(Math.abs(owner.f().getFloat("decisionTime")-decision)<.001f
                    &&Math.abs(player(owner.f(),1-seat).getFloat("nextTime")-mateTime)<.001f,"zero time on both TCP clients");
            long dup=owner.client.submit(Kind.UPGRADE_TALENT,own.ordinal()+1,0);
            await(()->owner.ack(dup,true)&&owner.rejected(dup)&&stable(owner,mate),owner,mate);
            check(talentRow(owner,own).getInt("rank")==1,"stale rank rejected");
            long rev=owner.f().getLong("revision");
            check(store.read().getBundle("driver").getBundle("journal").getLong("revision")==rev,"durable revision before publication");
            owner.close();await(()->mate.f().getBoolean("paused"),mate);
            try(Remote resumed=new Remote(server.port(),seat,tokens[seat])){
                await(()->stable(resumed,mate),resumed,mate);
                check(resumed.f().getLong("revision")==rev&&talentRow(resumed,own).getInt("rank")==1
                        &&resumed.f().get("talentPoints").getInt(0)==0,"reconnect keeps exact earned rank");
            }
            System.out.println("PASS actual TCP private talent seat="+seat+" zero time, stale/foreign rejected, durable reconnect");
        }finally{server.close();authority.join(10000);store.close();}
        check(!authority.isAlive()&&failure.get()==null,"authority stopped");
    }
    private static boolean nativeMasteryChoices(Remote owner,int seat){
        HashSet<Integer> expected=new HashSet<>(),actual=new HashSet<>();
        if(seat==0)expected.add(HeroSubClass.BERSERKER.ordinal()+1);
        else{
            expected.add(HeroSubClass.WARLOCK.ordinal()+1);
            expected.add(HeroSubClass.BATTLEMAGE.ordinal()+1);
        }
        for(JsonValue choice:owner.f().get("availableSubclasses"))actual.add(choice.asInt());
        return actual.equals(expected)&&actual.size()==owner.f().get("availableSubclasses").size;
    }
    private static void masteryWire(int seat)throws Exception{
        String[] tokens={CoopNativeServer.newToken(),CoopNativeServer.newToken()};
        CoopNativeServer server=new CoopNativeServer(0,tokens[0],tokens[1]);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-mastery-wire-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.MasterySmoke.tenguSeed(),HeroClass.WARRIOR,HeroClass.MAGE)){
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.MasterySmoke.prepareUnlocked(r);
                    ready.countDown();server.serve(r);
                }
            }catch(Throwable e){e.printStackTrace();failure.set(e);server.close();}
            finally{ready.countDown();}
        },"native-mastery-authority");
        authority.start();
        HeroSubClass own=seat==0?HeroSubClass.BERSERKER:HeroSubClass.WARLOCK;
        HeroSubClass foreign=seat==0?HeroSubClass.WARLOCK:HeroSubClass.BERSERKER;
        if(!ready.await(60,java.util.concurrent.TimeUnit.SECONDS)||failure.get()!=null){
            server.close();authority.join(10000);throw new AssertionError("native D10 authority fixture readiness",failure.get());
        }
        try(Remote owner=new Remote(server.port(),seat,tokens[seat]);Remote mate=new Remote(server.port(),1-seat,tokens[1-seat])){
            readerDue(owner,mate);
            check(owner.f().getBoolean("masteryUnlocked")&&mate.f().getBoolean("masteryUnlocked")
                    &&owner.f().getString("subclass").equals("NONE")&&mate.f().getString("subclass").equals("NONE"),"actual native reward before choice");
            check(nativeMasteryChoices(owner,seat)&&nativeMasteryChoices(mate,1-seat),"exact owner-specific native choice set");
            long forged=owner.client.submit(Kind.CHOOSE_SUBCLASS,foreign.ordinal()+1,0);
            await(()->owner.ack(forged,true)&&owner.rejected(forged)&&stable(owner,mate),owner,mate);
            long rev=owner.f().getLong("revision");int actor=player(owner.f(),seat).getInt("id");
            long seq=owner.client.submit(Kind.CHOOSE_SUBCLASS,own.ordinal()+1,0);
            await(()->owner.ack(seq,true)&&owner.event(actor,"CHOOSE_SUBCLASS",rev)!=null
                    &&mate.event(actor,"CHOOSE_SUBCLASS",rev)!=null&&stable(owner,mate),owner,mate);
            check(owner.f().getString("subclass").equals(own.name())&&mate.f().getString("subclass").equals("NONE")
                    &&owner.f().get("availableSubclasses").size==0,"personal permanent selection, other still has choice");
            JsonValue event=owner.event(actor,"CHOOSE_SUBCLASS",rev),peer=mate.event(actor,"CHOOSE_SUBCLASS",rev);
            check(event.getLong("inputSequence")==seq&&peer.getLong("inputSequence")==-1&&peer.getInt("targetId")==-1,
                    "private selection input and no target alias");
            readerDue(owner,mate);long repeat=owner.client.submit(Kind.CHOOSE_SUBCLASS,own.ordinal()+1,0);
            await(()->owner.ack(repeat,true)&&owner.rejected(repeat)&&stable(owner,mate),owner,mate);
            owner.close();await(()->mate.f().getBoolean("paused"),mate);
            try(Remote resumed=new Remote(server.port(),seat,tokens[seat])){
                await(()->stable(resumed,mate),resumed,mate);
                check(resumed.f().getString("subclass").equals(own.name())&&resumed.f().get("availableSubclasses").size==0
                        &&nativeMasteryChoices(mate,1-seat),"reconnect retains both independent entitlements");
            }
            System.out.println("PASS actual TCP original boss mask, private subclass, foreign/repeat rejected and reconnect seat="+seat);
        }finally{server.close();authority.join(10000);}
        check(!authority.isAlive()&&failure.get()==null,"authority stopped");
    }
    private static JsonValue gear(Remote r,String type){
        for(JsonValue item:r.f().get("inventory"))if(type.equals(item.getString("knownType","")))return item;
        throw new AssertionError("missing owned armor "+type);
    }
    private static void sealWire(int seat)throws Exception{
        String[] tokens={CoopNativeServer.newToken(),CoopNativeServer.newToken()};
        Path room=Files.createTempDirectory("tpd-seal-wire-");
        CoopRoomStore store=new CoopRoomStore(room);
        CoopNativeServer server=new CoopNativeServer(0,tokens[0],tokens[1]);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),room.resolve("profile"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?HeroClass.WARRIOR:HeroClass.MAGE,seat==1?HeroClass.WARRIOR:HeroClass.MAGE)){
                    for(Mob mob:r.floor.mobs.toArray(new Mob[0]))if(mob.alignment==Char.Alignment.ENEMY)mob.destroyWithoutRewards();
                    Hero h=r.party.heroes()[seat],mate=r.party.heroes()[1-seat];
                    h.belongings.armor.upgrade();h.belongings.armor.identify(false);
                    Armor replacement=new LeatherArmor(),next=new ScaleArmor(),foreign=new MailArmor();
                    replacement.level(2);replacement.identify(false);next.identify(false);foreign.identify(false);
                    check(replacement.collect(h.belongings.backpack)&&next.collect(h.belongings.backpack)
                            &&foreign.collect(mate.belongings.backpack),"physical armor wire fixtures");
                    r.party.refreshVision();server.serve(r,store);
                }
            }catch(Throwable e){e.printStackTrace();failure.set(e);server.close();}
        },"native-seal-authority");
        authority.start();
        try(Remote owner=new Remote(server.port(),seat,tokens[seat]);Remote mate=new Remote(server.port(),1-seat,tokens[1-seat])){
            readerDue(owner,mate);
            JsonValue cloth=gear(owner,"ClothArmor"),target=gear(owner,"LeatherArmor"),foreign=gear(mate,"MailArmor");
            int old=cloth.getInt("displayedLevel"),targetHandle=target.getInt("handle");
            check(cloth.getInt("sealLevel")==1&&target.getInt("sealLevel")==-1&&target.getInt("displayedLevel")==2&&(target.getInt("equipSlotMask")&(1<<(ARMOR_TRANSFER_SEAL-1)))!=0
                    &&(target.getInt("equipSlotMask")&(1<<(ARMOR_KEEP_NEW_GLYPH-1)))!=0,"both explicit transfer codes projected");
            for(JsonValue it:mate.f().get("inventory"))check(it.getInt("handle")!=targetHandle,"peer inventory cannot see handle");
            long invalid=owner.client.submit(Kind.EQUIP_ITEM,foreign.getInt("handle"),ARMOR_TRANSFER_SEAL);
            await(()->owner.ack(invalid,true)&&owner.rejected(invalid)&&stable(owner,mate),owner,mate);
            long before=owner.f().getLong("revision");int actor=player(owner.f(),seat).getInt("id");
            long seq=owner.client.submit(Kind.EQUIP_ITEM,targetHandle,ARMOR_TRANSFER_SEAL);
            await(()->owner.ack(seq,true)&&owner.event(actor,"EQUIP_ITEM",before)!=null&&mate.event(actor,"EQUIP_ITEM",before)!=null
                    &&stable(owner,mate)&&gear(owner,"LeatherArmor").getInt("equippedSlot")==3,owner,mate);
            check(gear(owner,"LeatherArmor").getInt("sealLevel")==1&&gear(owner,"ClothArmor").getInt("sealLevel")==-1
                    &&gear(owner,"LeatherArmor").getInt("displayedLevel")==3&&gear(owner,"ClothArmor").getInt("displayedLevel")==old-1
                    &&(gear(owner,"ScaleArmor").getInt("equipSlotMask")&(1<<(ARMOR_TRANSFER_SEAL-1)))!=0
                    &&gear(mate,"MailArmor").getInt("equippedSlot")==0,"actual level moves once and transfer option follows equipped seal");
            readerDue(owner,mate);
            long replay=owner.client.submit(Kind.EQUIP_ITEM,targetHandle,ARMOR_TRANSFER_SEAL);
            await(()->owner.ack(replay,true)&&owner.rejected(replay)&&stable(owner,mate),owner,mate);
            long revision=owner.f().getLong("revision");
            owner.close();await(()->mate.f().getBoolean("paused"),mate);
            try(Remote resumed=new Remote(server.port(),seat,tokens[seat])){
                await(()->stable(resumed,mate),resumed,mate);
                check(resumed.f().getLong("revision")==revision&&gear(resumed,"LeatherArmor").getInt("equippedSlot")==3
                        &&gear(resumed,"LeatherArmor").getInt("sealLevel")==1&&gear(resumed,"ClothArmor").getInt("sealLevel")==-1
                        &&gear(resumed,"LeatherArmor").getInt("displayedLevel")==3&&gear(resumed,"ClothArmor").getInt("displayedLevel")==old-1,
                        "actual reconnect preserves transferred level and equipped armor");
            }
            System.out.println("PASS actual TCP private seal transfer, exact level, stale/foreign rejection, synchronized recovery and reconnect seat="+seat);
        }finally{server.close();authority.join(10000);store.close();}
        check(!authority.isAlive()&&failure.get()==null,"authority stopped");
    }
    private static void metamorphWire(int seat)throws Exception{
        Talent old=seat==0?Talent.HEARTY_MEAL:Talent.EMPOWERING_MEAL;
        String type="ScrollOfMetamorphosis";
        String[] tokens={CoopNativeServer.newToken(),CoopNativeServer.newToken()};
        Path room=Files.createTempDirectory("tpd-metamorph-wire-");
        CoopRoomStore store=new CoopRoomStore(room);
        CoopNativeServer server=new CoopNativeServer(0,tokens[0],tokens[1]);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),room.resolve("profile"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob mob:r.floor.mobs.toArray(new Mob[0]))if(mob.alignment==Char.Alignment.ENEMY)mob.destroyWithoutRewards();
                    Hero h=r.party.heroes()[seat],mate=r.party.heroes()[1-seat];
                    h.talents.get(0).put(old,1);
                    check(new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis().quantity(2).collect(h.belongings.backpack)
                        &&new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis().collect(mate.belongings.backpack),"physical native scroll fixtures");
                    r.party.refreshVision();server.serve(r,store);
                }
            }catch(Throwable e){e.printStackTrace();failure.set(e);server.close();}
        },"native-metamorph-authority");
        authority.start();
        try(Remote owner=new Remote(server.port(),seat,tokens[seat]);Remote mate=new Remote(server.port(),1-seat,tokens[1-seat])){
            readerDue(owner,mate);
            JsonValue source=gear(owner,type);
            int handle=source.getInt("handle"),actor=player(owner.f(),seat).getInt("id");
            check(source.getBoolean("targetScrollAllowed")&&talentRow(owner,old).getInt("metamorphTypeMask")>0&&talentRow(mate,old)==null,"native source health");
            int code=com.shatteredpixel.shatteredpixeldungeon.actors.CoopMetamorph.encode(1,old.ordinal()+1,Talent.TalentType.ATTACK.ordinal());
            long rev=owner.f().getLong("revision"),seq=owner.client.submit(Kind.READ_TARGET_SCROLL,handle,code);
            await(()->owner.ack(seq,true)&&owner.event(actor,"READ_TARGET_SCROLL",rev)!=null&&mate.event(actor,"READ_TARGET_SCROLL",rev)!=null
                    &&owner.f().getInt("pendingScrollToken")>0,owner,mate);
            int token=owner.f().getInt("pendingScrollToken"),candidate=owner.f().get("metamorphChoices").getInt(0);
            String choices=owner.f().get("metamorphChoices").toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json);
            check(owner.f().getInt("metamorphOld")==old.ordinal()+1&&owner.f().getInt("metamorphRank")==1&&knownCount(owner,type)==1
                    &&mate.f().getInt("pendingScrollToken")==0&&mate.f().get("metamorphChoices").size==0&&knownCount(mate,type)==1,"private choices physical reservation");
            long foreign=mate.client.submit(Kind.RESOLVE_PENDING_SCROLL,candidate,token);
            await(()->mate.ack(foreign,false),owner,mate);
            owner.close();await(()->mate.f().getBoolean("paused"),mate);
            try(Remote resumed=new Remote(server.port(),seat,tokens[seat])){
                readerDue(resumed,mate);
                check(resumed.f().getInt("pendingScrollToken")==token&&choices.equals(resumed.f().get("metamorphChoices").toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json)),"reconnect keeps exact pending choices");
                long bad=resumed.client.submit(Kind.RESOLVE_PENDING_SCROLL,candidate,token+1);
                await(()->resumed.ack(bad,true)&&resumed.rejected(bad),resumed,mate);
                long before=resumed.f().getLong("revision"),done=resumed.client.submit(Kind.RESOLVE_PENDING_SCROLL,candidate,token);
                await(()->resumed.ack(done,true)&&resumed.event(actor,"RESOLVE_PENDING_SCROLL",before)!=null
                    &&mate.event(actor,"RESOLVE_PENDING_SCROLL",before)!=null&&resumed.f().getInt("pendingScrollToken")==0,resumed,mate);
                Talent result=Talent.values()[candidate-1];
                check(talentRow(resumed,result).getInt("rank")==1&&talentRow(resumed,old)==null&&knownCount(resumed,type)==1
                        &&knownCount(mate,type)==1&&mate.event(actor,"RESOLVE_PENDING_SCROLL",before).getInt("targetId")==-1,"native talent conversion, no peer inventory or identity leak");
            }
            System.out.println("PASS actual TCP metamorph seat="+seat+" private choices, token rejection, reconnect, real talent");
        }finally{server.close();authority.join(10000);store.close();}
        check(!authority.isAlive()&&failure.get()==null,"authority stopped: "+failure.get());
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);
        if(args.length>1&&args[1].equals("metamorph")){metamorphWire(seat);return;}
        if(args.length>1&&args[1].equals("seal")){sealWire(seat);return;}
        if(args.length>1&&args[1].equals("mastery")){masteryWire(seat);return;}
        if(args.length>1&&args[1].equals("talent")){talentWire(seat);return;}
        if(args.length>1&&args[1].equals("divination")){divination(seat);return;}
        if(args.length>1&&args[1].equals("prismatic")){prismatic(seat);return;}
        if(args.length>1&&(args[1].equals("splash-self")||args[1].equals("splash-mate"))){emergencySplashWire(seat,args[1].equals("splash-self"));return;}
        if(args.length>1&&args[1].equals("durableburst")){durableBurst(seat);return;}
        if(args.length>1&&args[1].equals("potionthrow")){potionThrow(seat);return;}
        if(args.length>1&&args[1].equals("soulmark")){soulMark(seat);return;}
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
