package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

public final class CoopHuntressNetworkSmoke {
    private static JsonValue bow(JsonValue f){
        for(JsonValue i:f.get("inventory"))if(i.getBoolean("bowAllowed"))return i;
        throw new AssertionError("missing owned bow");
    }
    private static JsonValue enemy(JsonValue f,int cell){
        for(JsonValue e:f.get("entities"))if(e.getInt("cell")==cell&&e.getBoolean("hostile"))return e;
        throw new AssertionError("missing target");
    }
    private static void due(Remote a,Remote b,int slot)throws Exception{
        await(()->stable(a,b),a,b);
        for(int i=0;a.f().getInt("dueSlot")!=slot&&i<12;i++){
            Remote d=a.f().getInt("dueSlot")==0?a:b;
            int actor=player(d.f(),d.client.slot()).getInt("id");long rev=d.f().getLong("revision");
            d.client.submit(Kind.WAIT,-1,0);
            await(()->d.event(actor,"WAIT",rev)!=null,a,b);await(()->stable(a,b),a,b);
        }
        check(a.f().getInt("dueSlot")==slot,"requested hero due");
    }
    public static void main(String[] args)throws Exception{
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-bow-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                    for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    Hero owner=run.party.heroes()[1],partner=run.party.heroes()[0];
                    int c=CoopWandAreaSmoke.blastCenter(run),w=run.floor.width();
                    owner.pos=c-2;partner.pos=c-w;owner.lvl=15;owner.HT=owner.HP=100;partner.HT=partner.HP=100;
                    Rat rat=new Rat();rat.pos=c+1;rat.HT=rat.HP=500;rat.state=rat.PASSIVE;
                    run.floor.mobs.add(rat);Actor.add(rat);run.party.refreshVision();server.serve(run);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"bow-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            due(a,b,1);
            int cell=player(b.f(),1).getInt("cell")+3,ally=player(b.f(),0).getInt("cell");
            int ha=bow(a.f()).getInt("handle"),hb=bow(b.f()).getInt("handle"),actor=player(b.f(),1).getInt("id");
            check(ha!=hb&&bow(a.f()).getInt("quantity")==1&&bow(b.f()).getInt("quantity")==1,"two independent bow handles");
            for(int handle:new int[]{ha,hb}){
                long rejection=b.client.submit(Kind.SHOOT_BOW,handle,handle==ha?cell:ally);
                await(()->b.rejected(rejection),a,b);
            }
            int hp=enemy(b.f(),cell).getInt("hp");long dealt=player(b.f(),1).get("runCombat").getLong("dealt");
            for(int i=0;i<10&&enemy(b.f(),cell).getInt("hp")==hp;i++){
                due(a,b,1);
                long rev=b.f().getLong("revision"),seq=b.client.submit(Kind.SHOOT_BOW,hb,cell);
                await(()->a.event(actor,"SHOOT_BOW",rev)!=null&&b.event(actor,"SHOOT_BOW",rev)!=null,a,b);
                JsonValue first=a.event(actor,"SHOOT_BOW",rev),second=b.event(actor,"SHOOT_BOW",rev);
                check(first.getLong("actionId")==second.getLong("actionId")&&first.getLong("inputSequence")==-1
                        &&second.getLong("inputSequence")==seq,"shared action, private sequence");
                check(second.getInt("targetCell")==cell&&second.get("castTrace").size>=2,"visible arrow trajectory");
                await(()->stable(a,b),a,b);
            }
            int hit=hp-enemy(b.f(),cell).getInt("hp");
            check(hit>0&&enemy(a.f(),cell).getInt("hp")==hp-hit
                    &&player(b.f(),1).get("runCombat").getLong("dealt")-dealt==hit,"one actual impact and credited output");
            check(player(a.f(),0).getInt("hp")==100&&bow(a.f()).getInt("handle")==ha&&bow(b.f()).getInt("handle")==hb
                    &&bow(a.f()).getInt("quantity")==1&&bow(b.f()).getInt("quantity")==1,"ally and both bows intact");
            b.close();await(()->a.f().getBoolean("paused"),a);
            try(Remote rejoin=new Remote(server.port(),1,t1)){
                await(()->stable(a,rejoin),a,rejoin);
                check(rejoin.f().get("event").get("castTrace").size==0&&enemy(rejoin.f(),cell).getInt("hp")==hp-hit
                        &&bow(rejoin.f()).getInt("quantity")==1,"rejoin cannot repeat arrow impact");
            }
            System.out.println("PASS dual TCP native spirit bow: private handles, rejected ally/forgery, shared hit and reconnect");
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
    /** Actual dual TCP for the equipped Nature's Power diagnostic. */
    public static final class NaturesPowerNetworkSmoke {
        private static boolean active(Remote r){
            for(JsonValue row:r.f().get("selfBuffDetails"))
                if(row.getInt("icon")==com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.NATURE_POWER)return true;
            return false;
        }
        private static JsonValue commit(Remote a,Remote b,int seat,Kind kind,int target,int value)throws Exception{
            reachTurn(a,b,seat);
            Remote owner=seat==0?a:b,peer=seat==0?b:a;
            int id=player(owner.f(),seat).getInt("id");
            long rev=owner.f().getLong("revision"),seq=owner.client.submit(kind,target,value);
            await(()->FractionalClockNetworkSmoke.receipt(owner,id,kind,rev)!=null
                    &&FractionalClockNetworkSmoke.receipt(peer,id,kind,rev)!=null,a,b);
            JsonValue f=FractionalClockNetworkSmoke.receipt(owner,id,kind,rev);
            JsonValue g=FractionalClockNetworkSmoke.receipt(peer,id,kind,rev);
            FractionalClockNetworkSmoke.checkViews(f,g);
            JsonValue x=f.get("event"),y=g.get("event");
            check(x.getLong("actionId")==y.getLong("actionId")&&x.getLong("inputSequence")==seq
                    &&y.getLong("inputSequence")==-1,"same real action, private sequence");
            if(kind==Kind.SHOOT_BOW)check(x.getInt("targetCell")==value&&y.getInt("targetCell")==value
                    &&x.get("castTrace").size>=2,"real shared empowered bow trace");
            else check(x.getInt("targetId")==-1&&x.getInt("targetCell")==-1,"self activation carries no object/cell");
            await(()->stable(a,b),a,b);
            return f;
        }
        private static boolean plantReceipt(JsonValue frame,int target){
            for(JsonValue entity:frame.get("entities")){
                if(entity.getInt("cell")!=target||!entity.getString("type").equals("Rat"))continue;
                for(JsonValue buff:entity.get("buffs")){
                    String name=buff.asString();
                    if(name.equals("Blindness")||name.equals("Cripple")||name.equals("Frost")
                            ||name.equals("Poison")||name.equals("Vertigo"))return true;
                }
            }
            int[] hazards=frame.get("hazards").asIntArray();
            for(int i=0;i<hazards.length;i+=2)if(hazards[i]==target&&hazards[i+1]!=0)return true;
            return false;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            boolean wrath=args.length>1&&args[1].equals("wrath");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch boot=new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.atomic.AtomicInteger cell=new java.util.concurrent.atomic.AtomicInteger();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-nature-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                        cell.set(wrath?com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.NaturesPowerSmoke.fixture(r,seat,false,true)
                                :com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.NaturesPowerSmoke.socketFixture(r,seat));
                        boot.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();boot.countDown();}
            },"nature-authority");
            authority.start();
            check(boot.await(60,java.util.concurrent.TimeUnit.SECONDS),"native room generation");
            if(failure.get()!=null)throw new AssertionError("fixture failed",failure.get());
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote owner=seat==0?a:b,peer=seat==0?b:a;
                reachTurn(a,b,1-seat);
                long wrong=peer.client.submit(Kind.ACTIVATE_ARMOR_ABILITY,-1,0);
                await(()->peer.rejected(wrong),a,b);
                reachTurn(a,b,seat);
                if(!wrath){
                    check(owner.f().getInt("armorAbility")==0&&owner.f().get("availableArmorChoices").size==3
                            &&owner.f().get("availableArmorChoices").get(0).asInt()==1&&owner.f().get("availableArmorChoices").get(1).asInt()==2&&owner.f().get("availableArmorChoices").get(2).asInt()==3,
                            "wire presents all three actual Huntress choices");
                    long blocked=owner.client.submit(Kind.CHOOSE_ARMOR_ABILITY,4,0);
                    await(()->owner.rejected(blocked)||owner.ack(blocked,false),a,b);
                    JsonValue chosen=commit(a,b,seat,Kind.CHOOSE_ARMOR_ABILITY,2,0);
                    check(chosen.getInt("armorAbility")==2&&Math.abs(chosen.getFloat("armorCharge")-50f)<.001f
                            &&peer.f().getInt("armorAbility")==0,"real TCP crown conversion and native initial charge, private selection");
                    com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent[] talents={
                        com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.GROWING_POWER,
                        com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.WILD_MOMENTUM,
                        com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.HEROIC_ENERGY};
                    int[] ranks={2,2,1};
                    for(int i=0;i<talents.length;i++)for(int rank=0;rank<ranks[i];rank++)
                        commit(a,b,seat,Kind.UPGRADE_TALENT,talents[i].ordinal()+1,rank);
                }
                reachTurn(a,b,seat);
                check(owner.f().getInt("armorAbility")==2&&owner.f().getBoolean("armorActionAllowed")
                        &&!owner.f().getBoolean("armorTargeting")&&peer.f().getInt("armorAbility")==0
                        &&peer.f().get("availableArmorChoices").size==3&&peer.f().get("availableArmorChoices").get(0).asInt()==1
                        &&peer.f().get("availableArmorChoices").get(1).asInt()==2&&peer.f().get("availableArmorChoices").get(2).asInt()==3,
                        "actual admitted owner, non-targeted self ability, peer still has independent audited choices");
                float charge=owner.f().getFloat("armorCharge"),cost=owner.f().getFloat("armorChargeUse");
                float now=player(owner.f(),seat).getFloat("nextTime"),other=player(owner.f(),1-seat).getFloat("nextTime");
                JsonValue activated=commit(a,b,seat,Kind.ACTIVATE_ARMOR_ABILITY,-1,0);
                check(Math.abs(activated.getFloat("armorCharge")-(charge-cost))<.001f
                        &&Math.abs(player(activated,seat).getFloat("nextTime")-now-1f)<.001f
                        &&player(activated,1-seat).getFloat("nextTime")==other,"real self charge and one-turn clock");
                check(active(owner)&&!active(peer),"private original owner buff");
                reachTurn(a,b,seat);
                int ha=bow(owner.f()).getInt("handle"),hb=bow(peer.f()).getInt("handle");
                long forged=owner.client.submit(Kind.SHOOT_BOW,hb,cell.get());
                await(()->owner.rejected(forged),a,b);
                check(bow(owner.f()).getInt("quantity")==1&&bow(peer.f()).getInt("quantity")==1,"foreign bow denied");
                reachTurn(a,b,seat);
                now=player(owner.f(),seat).getFloat("nextTime");other=player(owner.f(),1-seat).getFloat("nextTime");
                JsonValue got=commit(a,b,seat,Kind.SHOOT_BOW,ha,cell.get());
                check(Math.abs(player(got,seat).getFloat("nextTime")-now-(1f/(1f+(wrath?8f:10f)/24f)))<.001f
                        &&player(got,1-seat).getFloat("nextTime")==other,"native fractional bow recovery, peer unchanged");
                check(active(owner)&&!active(peer)&&bow(owner.f()).getInt("quantity")==1,"original bow still physical and owner buff");
                if(wrath){
                    boolean actual=plantReceipt(got,cell.get());
                    for(int retry=0;retry<35&&!actual;retry++){
                        reachTurn(a,b,seat);
                        if(!active(owner)){
                            check(owner.f().getBoolean("armorActionAllowed"),"native crown can recharge tracked proc");
                            commit(a,b,seat,Kind.ACTIVATE_ARMOR_ABILITY,-1,0);
                            reachTurn(a,b,seat);
                        }
                        int target=-1;
                        for(JsonValue mob:owner.f().get("entities"))
                            if(mob.getString("type").equals("Rat")){target=mob.getInt("cell");break;}
                        check(target>=0,"actual living test Rat visible until plant");
                        got=commit(a,b,seat,Kind.SHOOT_BOW,ha,target);
                        actual=plantReceipt(got,target);
                    }
                    check(actual,"real rank4 Nature's Wrath proc visible over actual TCP");
                    check(owner.f().getInt("armorAbility")==2&&peer.f().getInt("armorAbility")==0,
                            "peer cannot possess crown");
                }
                charge=owner.f().getFloat("armorCharge");
                owner.close();await(()->peer.f().getBoolean("paused"),peer);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(peer,back),peer,back);
                    check(active(back)&&!active(peer)&&bow(back.f()).getInt("quantity")==1
                            &&Math.abs(back.f().getFloat("armorCharge")-charge)<.001f,
                            "reconnect keeps actual empowered timer and private charge");
                }
                System.out.println("PASS actual dual TCP Nature's Power owner, fractional bow, rejection, reconnect seat="+seat+" wrath="+wrath);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }


    /** Two genuine authenticated clients, not direct actor dispatch. */
    public static final class SpectralBladesNetworkSmoke {
        private static JsonValue commit(Remote a,Remote b,int seat,Kind kind,int cell,int quantity)throws Exception{
            reachTurn(a,b,seat);
            Remote owner=seat==0?a:b,peer=seat==0?b:a;
            int id=player(owner.f(),seat).getInt("id");long rev=owner.f().getLong("revision");
            long seq=owner.client.submit(kind,cell,quantity);
            await(()->FractionalClockNetworkSmoke.receipt(owner,id,kind,rev)!=null
                    &&FractionalClockNetworkSmoke.receipt(peer,id,kind,rev)!=null,a,b);
            JsonValue first=FractionalClockNetworkSmoke.receipt(owner,id,kind,rev),second=FractionalClockNetworkSmoke.receipt(peer,id,kind,rev);
            FractionalClockNetworkSmoke.checkViews(first,second);
            check(first.get("event").getLong("inputSequence")==seq&&second.get("event").getLong("inputSequence")==-1
                    &&first.get("event").getLong("actionId")==second.get("event").getLong("actionId"),"authenticated and private spectral receipt");
            await(()->stable(a,b),a,b);return first;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch boot=new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.atomic.AtomicInteger cell=new java.util.concurrent.atomic.AtomicInteger();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-spectral-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                        cell.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.SpectralBladesSmoke.fixture(r,seat)+1);
                        boot.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();boot.countDown();}
            },"spectral-authority");
            authority.start();check(boot.await(60,java.util.concurrent.TimeUnit.SECONDS),"actual native room ready");
            if(failure.get()!=null)throw new AssertionError("fixture failed",failure.get());
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote owner=seat==0?a:b,peer=seat==0?b:a;
                reachTurn(a,b,seat);
                long refused=owner.client.submit(Kind.CHOOSE_ARMOR_ABILITY,4,0);
                await(()->owner.rejected(refused),a,b);
                commit(a,b,seat,Kind.CHOOSE_ARMOR_ABILITY,1,0);
                check(owner.f().getInt("armorAbility")==1&&peer.f().getInt("armorAbility")==0&&owner.f().getBoolean("armorTargeting"),"native owner-only crown");
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent[] talents={
                    com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.FAN_OF_BLADES,
                    com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.PROJECTING_BLADES,
                    com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.SPIRIT_BLADES};
                int[] ranks={2,2,4};
                for(int i=0;i<talents.length;i++)for(int rank=0;rank<ranks[i];rank++)
                    commit(a,b,seat,Kind.UPGRADE_TALENT,talents[i].ordinal()+1,rank);
                reachTurn(a,b,1-seat);
                final long rejected=peer.client.submit(Kind.TARGET_ARMOR_ABILITY,cell.get(),0);await(()->peer.rejected(rejected),a,b);
                reachTurn(a,b,seat);
                int hp=enemy(owner.f(),cell.get()).getInt("hp");
                float cost=owner.f().getFloat("armorChargeUse"),charge=owner.f().getFloat("armorCharge");
                float now=player(owner.f(),seat).getFloat("nextTime"),other=player(owner.f(),1-seat).getFloat("nextTime");
                JsonValue result=commit(a,b,seat,Kind.TARGET_ARMOR_ABILITY,cell.get(),0);
                check(result.get("event").get("castTrace").size==6&&result.get("event").getInt("castColor")==0xFF99FFFF
                    &&result.get("event").getInt("targetCell")==cell.get(),"native three actual spectral blade endpoints");
                check(Math.abs(result.getFloat("armorCharge")-charge+cost)<.001f
                    &&Math.abs(player(result,seat).getFloat("nextTime")-now-.5f)<.001f
                    &&player(result,1-seat).getFloat("nextTime")==other,"original Gloves half-turn, peer independent");
                check(enemy(owner.f(),cell.get()).getInt("hp")<hp&&enemy(owner.f(),cell.get()).getInt("hp")==enemy(peer.f(),cell.get()).getInt("hp"),"actual hit and synchronized target HP");
                float after=owner.f().getFloat("armorCharge");
                owner.close();await(()->peer.f().getBoolean("paused"),peer);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(peer,back),peer,back);
                    check(back.f().getInt("armorAbility")==1&&Math.abs(back.f().getFloat("armorCharge")-after)<.001f,"native armor and charge reconnect");
                }
                System.out.println("PASS actual dual TCP Spectral Blades choice, 8 ranks, three blades, half-turn, reconnect seat="+seat);
            }finally{server.close();authority.join(10000);}
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }

    public static final class SpiritHawkNetworkSmoke {
        static JsonValue hawk(JsonValue frame,int seat){
            JsonValue found=null;
            for(JsonValue e:frame.get("entities"))if("HawkAlly".equals(e.getString("type"))&&e.getInt("summonOwnerSlot",-1)==seat){
                check(found==null,"at most one native hawk per seat");found=e;
            }
            return found;
        }
        static JsonValue commit(Remote a,Remote b,int seat,Kind kind,int cell,int qty)throws Exception{
            reachTurn(a,b,seat);
            Remote owner=seat==0?a:b,peer=seat==0?b:a;
            int id=player(owner.f(),seat).getInt("id");
            long rev=owner.f().getLong("revision"),seq=owner.client.submit(kind,cell,qty);
            check(seq>=0,"native request enqueued");
            await(()->FractionalClockNetworkSmoke.receipt(owner,id,kind,rev)!=null
                    &&FractionalClockNetworkSmoke.receipt(peer,id,kind,rev)!=null,a,b);
            JsonValue f=FractionalClockNetworkSmoke.receipt(owner,id,kind,rev),g=FractionalClockNetworkSmoke.receipt(peer,id,kind,rev);
            FractionalClockNetworkSmoke.checkViews(f,g);
            check(f.get("event").getLong("actionId")==g.get("event").getLong("actionId")&&f.get("event").getLong("inputSequence")==seq
                    &&g.get("event").getLong("inputSequence")==-1,"both real owner action receipts");
            await(()->stable(a,b),a,b);
            return f;
        }
        static void choose(Remote a,Remote b,int seat)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;
            check(h.f().getInt("armorAbility")==0&&h.f().get("availableArmorChoices").size==3,"native third choice offered");
            int peerAbility=p.f().getInt("armorAbility");
            JsonValue f=commit(a,b,seat,Kind.CHOOSE_ARMOR_ABILITY,3,0);
            check(f.getInt("armorAbility")==3&&f.getFloat("armorCharge")==50f&&p.f().getInt("armorAbility")==peerAbility,"native physical crown selection stays private");
        }
        static int summon(Remote a,Remote b,int seat)throws Exception{
            reachTurn(a,b,seat);Remote h=seat==0?a:b;
            float t=player(h.f(),seat).getFloat("nextTime"),peer=player(h.f(),1-seat).getFloat("nextTime"),charge=h.f().getFloat("armorCharge");
            JsonValue f=commit(a,b,seat,Kind.ACTIVATE_ARMOR_ABILITY,-1,0),ally=hawk(f,seat);
            check(ally!=null&&ally.getInt("hp")==10&&ally.getInt("maxHp")==10&&f.getBoolean("armorTargeting")
                    &&f.getFloat("armorChargeUse")==0&&Math.abs(f.getFloat("armorCharge")-charge+35)<.001f
                    &&Math.abs(player(f,seat).getFloat("nextTime")-t-1)<.001f&&player(f,1-seat).getFloat("nextTime")==peer,
                    "actual native TCP summoned actor and one-turn/35 charge");
            return ally.getInt("id");
        }
        static void command(Remote a,Remote b,int seat,int cell)throws Exception{
            reachTurn(a,b,seat);Remote h=seat==0?a:b;
            float t=player(h.f(),seat).getFloat("nextTime"),peer=player(h.f(),1-seat).getFloat("nextTime"),charge=h.f().getFloat("armorCharge");
            JsonValue f=commit(a,b,seat,Kind.TARGET_ARMOR_ABILITY,cell,0);
            check(player(f,seat).getFloat("nextTime")==t&&player(f,1-seat).getFloat("nextTime")==peer
                    &&f.getFloat("armorCharge")==charge,"native zero-charge zero-time command");
        }

        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch boot=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-hawk-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopHuntressSmoke.SpiritHawkSmoke.socketFixture(r,seat);
                        boot.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();boot.countDown();}
            },"hawk-authority");
            authority.start();check(boot.await(60,java.util.concurrent.TimeUnit.SECONDS),"actual room generation");
            if(failure.get()!=null)throw new AssertionError("fixture failed",failure.get());
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                await(()->stable(a,b),a,b);
                Remote h=seat==0?a:b,p=seat==0?b:a;
                choose(a,b,seat);check(p.f().getInt("armorAbility")==0,"peer still unchosen");choose(a,b,1-seat);
                int own=summon(a,b,seat),other=summon(a,b,1-seat);
                check(own!=other,"native independent actor identities");
                command(a,b,seat,player(h.f(),seat).getInt("cell"));
                command(a,b,1-seat,player(p.f(),1-seat).getInt("cell"));
                reachTurn(a,b,seat);int w=h.f().getInt("width"),height=h.f().getInt("height"),unknown=-1;
                String vision=h.f().getString("personalFov");
                for(int y=1;y<height-1&&unknown<0;y++)for(int x=1;x<w-1;x++)if(vision.charAt(x+y*w)=='0'){unknown=x+y*w;break;}
                check(unknown>=0,"unseen original map coordinate");command(a,b,seat,unknown);
                reachTurn(a,b,seat);long invalid=h.client.submit(Kind.TARGET_ARMOR_ABILITY,w*height,0);
                await(()->h.rejected(invalid)||h.ack(invalid,false),a,b);
                command(a,b,seat,player(h.f(),seat).getInt("cell"));
                h.close();
                try(Remote again=new Remote(server.port(),seat,seat==0?t0:t1)){
                    Remote aa=seat==0?again:p,bb=seat==0?p:again;
                    await(()->stable(aa,bb),aa,bb);
                    check(again.f().getInt("armorAbility")==3&&again.f().getBoolean("armorTargeting")&&hawk(again.f(),seat)!=null
                            &&hawk(again.f(),seat).getInt("id")==own&&hawk(p.f(),1-seat)!=null&&hawk(p.f(),1-seat).getInt("id")==other,
                            "authenticated reconnect keeps actual owner binding");
                    command(aa,bb,seat,player(again.f(),seat).getInt("cell"));
                }
                System.out.println("PASS true dual TCP physical Crown Spirit Hawk choice, summon, own zero-time command, scout, reconnect seat="+seat);
            }finally{server.close();authority.join(5000);if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

}
