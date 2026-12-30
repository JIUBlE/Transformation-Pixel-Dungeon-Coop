package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopDwarfKingRecoverySmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Two actual TCP clients, real native arena and phase fields, fixture-assisted. */
public final class CoopDwarfKingNetworkSmoke {
    static boolean warning(JsonValue f){
        if(f==null)return false;
        JsonValue data=f.get("hazards");String vis=f.getString("renderFov");boolean any=false;
        for(int i=0;i<data.size;i+=2)if((data.getInt(i+1)&65536)!=0){
            check(vis.charAt(data.getInt(i))=='1',"no hidden summon geometry");any=true;
        }
        return any;
    }
    static JsonValue boss(JsonValue f){JsonValue b=f.get("boss");return b==null||b.isNull()?null:b;}
    static void same(Remote a,Remote b){
        JsonValue x=boss(a.f()),y=boss(b.f());check(x!=null&&y!=null,"shared native boss HUD");
        for(String key:new String[]{"hp","kingPhase","kingShield","kingShieldMax","kingSummons","kingDeferred"})
            check(x.getInt(key)==y.getInt(key),"matching native king "+key);
        warning(a.f());warning(b.f());
    }
    static void step(Remote a,Remote b,Kind kind,int cell)throws Exception{
        await(()->stable(a,b),a,b);
        Remote owner=a.f().getInt("dueSlot")==0?a:b;
        long rev=a.f().getLong("revision");
        int id=player(owner.f(),owner.client.slot()).getInt("id");
        check(owner.client.submit(kind,cell,0)>=0,"input queued");
        await(()->stable(a,b)&&a.f().getLong("revision")>rev&&owner.event(id,kind.name(),rev)!=null,a,b);
    }
    static JsonValue armor(Remote r){
        for(JsonValue row:r.f().get("inventory"))if(row.getInt("equippedSlot")==3)return row;
        throw new AssertionError("equipped awakened armor");
    }
    static JsonValue source(Remote r){
        String type=r.client.slot()==0?"MailArmor":"ScaleArmor";
        for(JsonValue row:r.f().get("inventory"))if(type.equals(row.getString("knownType",""))&&row.getBoolean("classArmorTransferAllowed"))return row;
        throw new AssertionError("native private transfer source");
    }
    static boolean hasHandle(Remote r,int id){
        for(JsonValue row:r.f().get("inventory"))if(row.getInt("handle")==id)return true;
        return false;
    }
    static void transfer(Remote a,Remote b,int seat,int[] oldSource,int[] oldDest)throws Exception{
        Remote owner=seat==0?a:b,mate=seat==0?b:a;
        CoopMissileNetworkSmoke.due(a,b,seat);
        JsonValue item=source(owner);
        int src=item.getInt("handle"),dest=armor(owner).getInt("handle"),partnerDest=armor(mate).getInt("handle");
        oldSource[seat]=src;oldDest[seat]=dest;
        check(!hasHandle(mate,src)&&!hasHandle(mate,dest),"private source and destination handles");
        int level=item.getInt("displayedLevel"),tier=item.getInt("equipmentTier");
        int ability=owner.f().getInt("armorAbility"),mateTier=armor(mate).getInt("equipmentTier");
        float charge=owner.f().getFloat("armorCharge");
        long wrong=owner.client.submit(Kind.TRANSFER_CLASS_ARMOR,src,partnerDest);
        await(()->owner.ack(wrong,true)&&owner.rejected(wrong),a,b);
        check(hasHandle(owner,src)&&hasHandle(owner,dest),"foreign destination does not consume either armor");
        long rev=owner.f().getLong("revision");
        int id=player(owner.f(),seat).getInt("id");
        long seq=owner.client.submit(Kind.TRANSFER_CLASS_ARMOR,src,dest);
        await(()->owner.event(id,"TRANSFER_CLASS_ARMOR",rev)!=null&&mate.event(id,"TRANSFER_CLASS_ARMOR",rev)!=null,a,b);
        JsonValue mine=owner.event(id,"TRANSFER_CLASS_ARMOR",rev),theirs=mate.event(id,"TRANSFER_CLASS_ARMOR",rev);
        check(mine.getLong("actionId")==theirs.getLong("actionId")&&mine.getLong("inputSequence")==seq
                &&theirs.getLong("inputSequence")==-1&&theirs.getInt("targetId")==-1&&theirs.getInt("targetCell")==-1,
                "one shared action receipt with private handles and input sequence");
        await(()->stable(a,b),a,b);
        check(!hasHandle(owner,src)&&!hasHandle(owner,dest)&&armor(owner).getInt("equipmentTier")==tier
                &&armor(owner).getInt("displayedLevel")==level&&owner.f().getInt("armorAbility")==ability
                &&armor(mate).getInt("equipmentTier")==mateTier&&armor(mate).getInt("handle")==partnerDest
                &&owner.f().getFloat("armorCharge")>=charge&&owner.f().getFloat("armorCharge")<=charge+1f,
                "source consumed exactly once, new owner gear and charge, partner untouched");
    }
    static void transferNetwork(Remote a,Remote b,CoopNativeServer server,String token1)throws Exception{
        int[] sources=new int[2],destinations=new int[2];
        transfer(a,b,0,sources,destinations);
        transfer(a,b,1,sources,destinations);
        int tier=armor(b).getInt("equipmentTier"),ability=b.f().getInt("armorAbility");float charge=b.f().getFloat("armorCharge");
        b.close();await(()->a.f().getBoolean("paused"),a);
        try(Remote rejoin=new Remote(server.port(),1,token1)){
            await(()->stable(a,rejoin),a,rejoin);
            check(armor(rejoin).getInt("equipmentTier")==tier&&rejoin.f().getInt("armorAbility")==ability
                    &&rejoin.f().getFloat("armorCharge")==charge&&!hasHandle(rejoin,sources[1]),"reconnect preserves evolved armor without replay");
            CoopMissileNetworkSmoke.due(a,rejoin,1);
            long retry=rejoin.client.submit(Kind.TRANSFER_CLASS_ARMOR,sources[1],destinations[1]);
            await(()->rejoin.ack(retry,true)&&rejoin.rejected(retry),a,rejoin);
            check(armor(rejoin).getInt("equipmentTier")==tier,"stale double-consumption rejected after reconnect");
        }
        System.out.println("PASS native D20 crown armor transfer dual TCP: private handles, foreign and stale rejection, synchronized action and reconnect");
    }
    static void coneReceipt(Remote r,JsonValue e,int target){
        String vis=r.f().getString("renderFov");JsonValue trace=e.get("castTrace");
        check(trace.size>0&&trace.size%2==0&&trace.size<=512&&e.getInt("targetId")==-1,"bounded native cone trace");
        for(int i=0;i<trace.size;i++)check(vis.charAt(trace.getInt(i))=='1',"no hidden cone geometry");
        check(e.getInt("targetCell")==(vis.charAt(target)=='1'?target:-1),"personal aim projection");
    }
    static void shockwaveNetwork(Remote a,Remote b,CoopNativeServer server,String token1,int target,int w)throws Exception{
        Remote owner=w==0?a:b,mate=w==0?b:a;
        CoopMissileNetworkSmoke.due(a,b,1-w);
        long invalid=mate.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
        await(()->mate.ack(invalid,true)&&mate.rejected(invalid),a,b);
        CoopMissileNetworkSmoke.due(a,b,w);
        check(owner.f().getBoolean("armorTargeting")&&!mate.f().getBoolean("armorTargeting"),"personal native targeting mode");
        float charge=owner.f().getFloat("armorCharge"),cost=owner.f().getFloat("armorChargeUse");
        int id=player(owner.f(),w).getInt("id"),mp=player(mate.f(),1-w).getInt("hp");
        long wrong=owner.client.submit(Kind.ACTIVATE_ARMOR_ABILITY,-1,0);
        await(()->owner.ack(wrong,true)&&owner.rejected(wrong),a,b);
        long self=owner.client.submit(Kind.TARGET_ARMOR_ABILITY,player(owner.f(),w).getInt("cell"),0);
        await(()->owner.ack(self,true)&&owner.rejected(self),a,b);
        check(owner.f().getFloat("armorCharge")==charge,"rejected aims do not consume charge");
        long rev=owner.f().getLong("revision");
        long seq=owner.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
        await(()->owner.event(id,"TARGET_ARMOR_ABILITY",rev)!=null&&mate.event(id,"TARGET_ARMOR_ABILITY",rev)!=null,a,b);
        await(()->stable(a,b),a,b);
        JsonValue mine=owner.event(id,"TARGET_ARMOR_ABILITY",rev),theirs=mate.event(id,"TARGET_ARMOR_ABILITY",rev);
        check(mine.getLong("actionId")==theirs.getLong("actionId")&&mine.getLong("inputSequence")==seq
                &&theirs.getLong("inputSequence")==-1,"one native action receipt");
        coneReceipt(owner,mine,target);coneReceipt(mate,theirs,target);
        check(owner.f().getFloat("armorCharge")>=charge-cost&&owner.f().getFloat("armorCharge")<=charge-cost+1
                &&player(mate.f(),1-w).getInt("hp")==mp,"actual owner charge and no partner damage through TCP");
        int enemies=0;for(JsonValue e:owner.f().get("entities"))if(e.getInt("slot")==-1&&e.getInt("maxHp")==500&&e.getInt("hp")<500)enemies++;
        check(enemies==2,"both native victims projected");
        float saved=b.f().getFloat("armorCharge");
        b.close();await(()->a.f().getBoolean("paused"),a);
        try(Remote rejoin=new Remote(server.port(),1,token1)){
            await(()->stable(a,rejoin),a,rejoin);
            check(rejoin.f().getFloat("armorCharge")==saved&&rejoin.f().get("event").get("castTrace").size==0,"reconnect retains charge without stale cone replay");
        }
        System.out.println("PASS native shockwave dual TCP: wrong mode/self rejection, one action, personal trace, two enemies, no friendly fire, reconnect");
    }
    static void leapNetwork(Remote a,Remote b,CoopNativeServer server,String token1,int target,int w)throws Exception{
        Remote owner=w==0?a:b,mate=w==0?b:a;
        CoopMissileNetworkSmoke.due(a,b,w);
        JsonValue own=player(owner.f(),w),other=player(mate.f(),1-w);
        int id=own.getInt("id"),from=own.getInt("cell"),matePos=other.getInt("cell"),mateHP=other.getInt("hp");
        float charge=owner.f().getFloat("armorCharge"),cost=owner.f().getFloat("armorChargeUse");
        check(owner.f().getBoolean("armorTargeting")&&target==from+4,"native visible leap target");
        long occupied=owner.client.submit(Kind.TARGET_ARMOR_ABILITY,matePos,0);
        await(()->owner.ack(occupied,true)&&owner.rejected(occupied),a,b);
        check(owner.f().getFloat("armorCharge")==charge&&player(owner.f(),w).getInt("cell")==from,"occupied landing rejected without cost");
        long rev=owner.f().getLong("revision"),seq=owner.client.submit(Kind.TARGET_ARMOR_ABILITY,target,0);
        await(()->owner.event(id,"TARGET_ARMOR_ABILITY",rev)!=null&&mate.event(id,"TARGET_ARMOR_ABILITY",rev)!=null,a,b);
        await(()->stable(a,b),a,b);
        JsonValue mine=owner.event(id,"TARGET_ARMOR_ABILITY",rev),theirs=mate.event(id,"TARGET_ARMOR_ABILITY",rev);
        check(mine.getLong("actionId")==theirs.getLong("actionId")&&mine.getLong("inputSequence")==seq
                &&theirs.getLong("inputSequence")==-1,"one native leap receipt");
        for(Remote r:new Remote[]{owner,mate}){
            JsonValue e=r==owner?mine:theirs;
            check(e.getInt("from")==from&&e.getInt("to")==target&&player(r.f(),w).getInt("cell")==target,"two views of same native landing");
            coneReceipt(r,e,target);
            JsonValue push=e.get("displacements");String vis=r.f().getString("renderFov");
            check(push.size>=3&&push.size%3==0,"native enemy displacement exposed");
            for(int i=0;i<push.size;i+=3)check(vis.charAt(push.getInt(i+1))=='1'&&vis.charAt(push.getInt(i+2))=='1',"private push endpoint visibility");
            check(player(r.f(),1-w).getInt("cell")==matePos&&player(r.f(),1-w).getInt("hp")==mateHP,"partner unharmed and stationary");
        }
        check(owner.f().getFloat("armorCharge")>=charge-cost&&owner.f().getFloat("armorCharge")<=charge-cost+1
                &&Math.abs(owner.f().getFloat("armorChargeUse")-cost*.84f)<.001f,"actual owner charge and double jump discount");
        float saved=b.f().getFloat("armorCharge");
        b.close();await(()->a.f().getBoolean("paused"),a);
        try(Remote rejoin=new Remote(server.port(),1,token1)){
            await(()->stable(a,rejoin),a,rejoin);
            Remote active=w==0?a:rejoin,partner=w==0?rejoin:a;
            check(rejoin.f().getFloat("armorCharge")==saved&&rejoin.f().get("event").get("castTrace").size==0
                    &&rejoin.f().get("event").get("displacements").size==0,"reconnect does not replay impact");
            CoopMissileNetworkSmoke.due(a,rejoin,w);
            float before=active.f().getFloat("armorCharge"),discount=active.f().getFloat("armorChargeUse");
            check(Math.abs(discount-cost*.84f)<.001f,"discount still native after reconnect");
            long secondRev=active.f().getLong("revision");
            active.client.submit(Kind.TARGET_ARMOR_ABILITY,from,0);
            await(()->active.event(id,"TARGET_ARMOR_ABILITY",secondRev)!=null&&partner.event(id,"TARGET_ARMOR_ABILITY",secondRev)!=null,a,rejoin);
            await(()->stable(a,rejoin),a,rejoin);
            check(player(active.f(),w).getInt("cell")==from&&player(partner.f(),w).getInt("cell")==from
                    &&active.f().getFloat("armorCharge")>=before-discount&&active.f().getFloat("armorCharge")<=before-discount+1
                    &&Math.abs(active.f().getFloat("armorChargeUse")-cost)<.001f,"one discounted second native leap and reset cost");
        }
        System.out.println("PASS native Heroic Leap dual TCP: committed motion, safe partner, visible enemy pushes, reconnect and one discounted repeat");
    }
    public static void main(String[] args)throws Exception{
        boolean inWave=args.length==1&&"wave".equals(args[0]);
        boolean armorTransfer=args.length==1&&args[0].startsWith("transfer"),shockwave=args.length==1&&args[0].startsWith("shockwave"),leap=args.length==1&&args[0].startsWith("leap"),reverse=(armorTransfer||shockwave||leap)&&args[0].endsWith("-reverse");
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicInteger trigger=new AtomicInteger(-1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        // This fixture runs the original D1–D20 route before networking begins.
        // Do not consume the unchanged real 12-second response budget on setup.
        CountDownLatch ready=new CountDownLatch(1);
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-d20-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopDwarfKingRecoverySmoke.seed(),reverse?HeroClass.MAGE:HeroClass.WARRIOR,reverse?HeroClass.WARRIOR:HeroClass.MAGE)){
                    if(armorTransfer)CoopDwarfKingRecoverySmoke.prepareArmorTransferNetwork(r);
                    else if(shockwave)trigger.set(CoopDwarfKingRecoverySmoke.prepareShockwaveNetwork(r));
                    else if(leap)trigger.set(CoopDwarfKingRecoverySmoke.prepareLeapNetwork(r));
                    else if(inWave)CoopDwarfKingRecoverySmoke.prepareWarningForNetwork(r);
                    else trigger.set(CoopDwarfKingRecoverySmoke.prepareNetwork(r));
                    ready.countDown();
                    server.serve(r);
                }
            }catch(Throwable e){failure.compareAndSet(null,e);server.close();}
            finally{ready.countDown();}
        },"king-authority");
        authority.start();
        Throwable primary=null;
        try{
            boolean prepared=ready.await(120,TimeUnit.SECONDS);
            if(failure.get()!=null)throw new AssertionError("native king authority setup failed",failure.get());
            check(prepared,"native D1–D20 authority fixture not ready within 120 seconds");
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            await(()->stable(a,b),a,b);
            check(a.f().getInt("depth")==20&&b.f().getInt("depth")==20,"actual native D20");
            if(armorTransfer){transferNetwork(a,b,server,t1);return;}
            if(shockwave){shockwaveNetwork(a,b,server,t1,trigger.get(),reverse?1:0);return;}
            if(leap){leapNetwork(a,b,server,t1,trigger.get(),reverse?1:0);return;}
            if(!inWave){
                check(boss(a.f())==null&&boss(b.f())==null,"boss not active before both enter");
                for(int i=0;a.f().getInt("dueSlot")!=1;i++){check(i<20,"second seat turn");step(a,b,Kind.WAIT,-1);}
                step(a,b,Kind.CELL,trigger.get());
                same(a,b);check(boss(a.f()).getInt("kingPhase")==1,"real remote second seat seals native arena");
                for(int i=0;boss(a.f()).getInt("kingSummons")==0;i++){check(i<100,"native summon triggered by waits");step(a,b,Kind.WAIT,-1);}
            }else{
                same(a,b);check(boss(a.f()).getInt("kingPhase")==2&&warning(b.f()),"existing actual wave and personal warning");
            }
            same(a,b);boolean firstSaw=warning(a.f()),secondSaw=warning(b.f());
            String state=boss(a.f()).toString();
            b.close();await(()->a.f().getBoolean("paused"),a);
            try(Remote rejoin=new Remote(server.port(),1,t1)){
                await(()->stable(a,rejoin),a,rejoin);
                same(a,rejoin);
                check(state.equals(boss(a.f()).toString())&&firstSaw==warning(a.f())
                        &&secondSaw==warning(rejoin.f()),"native phase and warnings unchanged by reconnect");
                if(inWave){
                    for(int i=0;warning(rejoin.f());i++){check(i<100,"actual summon warning resolves");step(a,rejoin,Kind.WAIT,-1);}
                    same(a,rejoin);
                }
            }
            System.out.println("PASS dual TCP native Dwarf King "+(inWave?"wave":"arena entry")+" and reconnect (fixture-assisted)");
            }
        }catch(Exception|Error first){primary=first;throw first;}
        finally{
            server.close();
            try{
                authority.join(10000);
            }catch(InterruptedException interrupted){
                if(primary==null)throw interrupted;
                primary.addSuppressed(interrupted);
                Thread.currentThread().interrupt();
            }
            Throwable cause=failure.get();
            if(primary!=null){
                if(cause!=null&&cause!=primary&&cause!=primary.getCause())primary.addSuppressed(cause);
                if(authority.isAlive())primary.addSuppressed(new AssertionError("native king authority did not stop"));
            }else{
                if(cause!=null)throw new AssertionError("native king authority failed",cause);
                check(!authority.isAlive(),"native king authority stopped");
            }
        }
    }
}
