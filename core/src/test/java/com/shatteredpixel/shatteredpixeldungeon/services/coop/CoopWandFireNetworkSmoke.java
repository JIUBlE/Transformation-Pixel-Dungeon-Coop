package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfCursedFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Two genuine sockets, real authority and original generated terrain; initial items/position are fixtures. */
public final class CoopWandFireNetworkSmoke {
    private static boolean cursed;
    private static JsonValue wand(JsonValue f){
        for(JsonValue i:f.get("inventory"))if((cursed?"WandOfCursedFlame":"WandOfFireblast").equals(i.getString("knownType","")))return i;
        throw new AssertionError("missing private fire wand");
    }
    private static boolean fire(JsonValue f,int cell){
        JsonValue data=f.get("hazards");
        for(int i=0;i+1<data.size;i+=2)if(data.getInt(i)==cell&&(data.getInt(i+1)&(cursed?64:2))!=0)return true;
        return false;
    }
    private static int[] line(CoopGeneratedRun r){
        for(int a=0;a<r.floor.length();a++)for(int d:new int[]{1,r.floor.width(),-1,-r.floor.width()}){
            boolean ok=true;
            for(int i=0;i<5;i++){
                int c=a+d*i;
                if(!r.floor.insideMap(c)||!r.floor.passable[c]||Actor.findChar(c)!=null
                        ||r.floor.traps.get(c)!=null||r.floor.heaps.get(c)!=null||r.floor.getTransition(c)!=null){ok=false;break;}
            }
            if(ok)return new int[]{a,a+d,a+2*d,a+3*d,a+4*d};
        }
        throw new AssertionError("no fixture corridor");
    }
    private static JsonValue committedCast(Remote r,int actor,long after){
        for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")>after){
            JsonValue e=f.get("event");
            if(e.getInt("actorId")==actor&&"ZAP_WAND".equals(e.getString("kind",""))&&"HERO".equals(e.getString("type")))return f;
        }
        return null;
    }
    private static JsonValue atRevision(Remote r,long rev){
        for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")==rev)return f;
        return null;
    }
    public static void main(String[] args)throws Exception{
        cursed=args.length>0&&"cursed".equals(args[0]);
        String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,t0,t1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-fire-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob m:run.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    Hero caster=run.party.heroes()[1],partner=run.party.heroes()[0];
                    int[] p=line(run);for(int c:p)Level.set(c,Terrain.EMPTY);
                    caster.pos=p[0];partner.pos=p[3];caster.HT=caster.HP=100;partner.HT=partner.HP=100;
                    Rat rat=new Rat();rat.pos=p[2];rat.HT=rat.HP=500;rat.state=rat.PASSIVE;
                    run.floor.mobs.add(rat);Actor.add(rat);
                    Wand w=cursed?new WandOfCursedFlame():new WandOfFireblast();w.level(4);w.identify(false);w.curCharges=w.maxCharges;
                    check(w.collect(caster.belongings.backpack),"original fire wand fixture");
                    run.party.refreshVision();
                    ready.countDown();
                    server.serve(run);
                }
            }catch(Throwable t){failure.set(t);server.close();}
            finally{ready.countDown();}
        },"fire-authority");
        authority.start();
        try{
            check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"authority fixture ready");
            if(failure.get()!=null)throw new AssertionError("authority fixture failed",failure.get());
        try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
            await(()->stable(a,b),a,b);
            for(int tries=0;a.f().getInt("dueSlot")!=1&&tries<12;tries++){
                long rev=a.f().getLong("revision");int id=player(a.f(),0).getInt("id");
                check(a.client.submit(Kind.WAIT,-1,0)>=0,"wait for mage");
                await(()->a.event(id,"WAIT",rev)!=null,a,b);await(()->stable(a,b),a,b);
            }
            await(()->stable(a,b)&&b.f().getInt("dueSlot")==1,a,b);
            JsonValue w=wand(b.f()),enemy=CoopWandNetworkSmoke.enemy(b.f());
            check(w.getBoolean("zapAllowed")&&"GROUND".equals(w.getString("zapAim")),"cone selector");
            int handle=w.getInt("handle"),charge=w.getInt("wandCharges"),hp=enemy.getInt("hp"),cell=enemy.getInt("cell");
            int allyCell=player(b.f(),0).getInt("cell"),actor=player(b.f(),1).getInt("id");
            long invalid=b.client.submit(Kind.ZAP_WAND,handle,allyCell);
            await(()->b.rejected(invalid),a,b);
            check(wand(b.f()).getInt("wandCharges")==charge,"direct friendly target does not consume charge");
            long rev=b.f().getLong("revision"),seq=b.client.submit(Kind.ZAP_WAND,handle,cell);
            await(()->committedCast(a,actor,rev)!=null&&committedCast(b,actor,rev)!=null,a,b);
            // A native burn tick can already have been published after the
            // cast on one socket while the other socket still shows the cast.
            // Compare the two actual full frames of the SAME committed action.
            JsonValue f0=committedCast(a,actor,rev),f1=committedCast(b,actor,rev);
            JsonValue e0=f0.get("event"),e1=f1.get("event");
            check(f0.getLong("revision")==f1.getLong("revision")&&e0.getLong("actionId")==e1.getLong("actionId")
                    &&e1.getLong("inputSequence")==seq&&e0.getLong("inputSequence")==-1,
                    "shared event with private sequence");
            for(JsonValue event:new JsonValue[]{e0,e1})check(event.get("castTrace").size>=2&&event.getInt("castColor")!=0
                    &&event.getInt("targetCell")==cell,"native visible cone receipt");
            int cost=cursed?1:Math.max(1,Math.min(3,(int)Math.ceil(.30*charge)));
            int committedHp=CoopWandNetworkSmoke.enemy(f0).getInt("hp");
            check(wand(f1).getInt("wandCharges")==charge-cost
                    &&committedHp==CoopWandNetworkSmoke.enemy(f1).getInt("hp")&&committedHp<hp,
                    "same real immediate damage and exact physical charge on shared committed revision");
            check(player(f0,0).getInt("hp")==100&&player(f1,0).getInt("hp")==100
                    &&fire(f0,allyCell)&&fire(f1,allyCell),"ally protected at commit but sees dangerous native fire");
            for(JsonValue i:f0.get("inventory"))check(i.getInt("handle")!=handle,"no partner wand handle");
            // Prove the separately scheduled real fire disagrees in HP with
            // the earlier cast revision, yet synchronizes when the revisions
            // are aligned. No synthetic damage or timing-only suppression.
            JsonValue tick=null;
            long castRevision=f0.getLong("revision");
            for(int turn=0;turn<8;turn++){
                await(()->stable(a,b),a,b);
                for(JsonValue later:a.packets)if("frame".equals(later.getString("type"))&&later.getLong("revision")>castRevision){
                    JsonValue other=atRevision(b,later.getLong("revision"));
                    if(other==null)continue;
                    int actual=CoopWandNetworkSmoke.enemy(later).getInt("hp");
                    check(actual==CoopWandNetworkSmoke.enemy(other).getInt("hp"),"every shared native fire revision agrees on enemy HP");
                    check(player(later,0).getInt("hp")==100&&player(other,0).getInt("hp")==100,"default FF during real hazard ticks");
                    if(actual<committedHp){tick=later;break;}
                }
                if(tick!=null)break;
                int due=a.f().getInt("dueSlot");Remote next=due==0?a:b;
                int who=player(next.f(),due).getInt("id");long before=next.f().getLong("revision");
                long wait=next.client.submit(Kind.WAIT,-1,0);
                await(()->next.ack(wait,true)&&next.event(who,"WAIT",before)!=null,a,b);
            }
            check(tick!=null,"a real separately scheduled fire tick lowered HP on both clients");
            System.out.println("PASS two TCP clients: native "+(cursed?"cursed flame":"multi-charge flame cone")+", shared event and hazards, direct ally protection");
        }
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
    /** Two actual wire clients execute the ordinary THROW_POTION action,
     * never a fixture-created blob or direct status application. */
    public static final class OwnedPotionCloudNetworkSmoke {
        private static JsonValue bottle(Remote r,String name){
            for(JsonValue item:r.f().get("inventory"))if(name.equals(item.getString("knownType","")))return item;
            throw new AssertionError("missing real private potion");
        }
        private static boolean hazard(JsonValue frame,int cell,int bit){
            JsonValue a=frame.get("hazards");
            for(int i=0;i<a.size;i+=2)if(a.getInt(i)==cell&&(a.getInt(i+1)&bit)!=0)return true;
            return false;
        }
        private static boolean affected(JsonValue entity,String kind){
            for(JsonValue buff:entity.get("buffs")){
                String b=buff.asString();
                if(kind.equals("frost")&&(b.equals("Chill")||b.equals("Frost"))
                        ||kind.equals("paralysis")&&b.equals("Paralysis")||kind.equals("vertigo")&&b.equals("Vertigo"))return true;
            }
            return false;
        }
        private static boolean enemyAffected(JsonValue frame,String kind){
            for(JsonValue entity:frame.get("entities"))if(entity.getString("type").equals("Rat")&&affected(entity,kind))return true;
            return false;
        }
        private static void next(Remote a,Remote b)throws Exception{
            await(()->stable(a,b),a,b);
            Remote due=a.f().getInt("dueSlot")==0?a:b;
            int id=player(due.f(),due.client.slot()).getInt("id");
            long rev=due.f().getLong("revision"),seq=due.client.submit(Kind.WAIT,-1,0);
            await(()->due.ack(seq,true)&&due.event(id,"WAIT",rev)!=null,a,b);
            await(()->stable(a,b),a,b);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[1];
            String name=com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.OwnedPotionCloudSmoke.type(kind).getSimpleName();
            int bit=kind.equals("frost")?16:kind.equals("paralysis")?8:2097152;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.atomic.AtomicInteger cell=new java.util.concurrent.atomic.AtomicInteger();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-owned-potion-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                        cell.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.OwnedPotionCloudSmoke.fixture(r,seat,kind));
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();ready.countDown();}
            },"owned-potion-authority");
            authority.start();
            check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"native potion room");
            if(failure.get()!=null)throw new AssertionError("fixture failed",failure.get());
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote owner=seat==0?a:b,peer=seat==0?b:a;
                reachTurn(a,b,1-seat);
                int handle=bottle(owner,name).getInt("handle");
                long forged=peer.client.submit(Kind.THROW_POTION,handle,cell.get());
                await(()->peer.rejected(forged),a,b);
                reachTurn(a,b,seat);
                check(bottle(owner,name).getInt("quantity")==2,"foreign throw leaves bottles");
                int id=player(owner.f(),seat).getInt("id"),pc=player(peer.f(),1-seat).getInt("cell");
                long rev=owner.f().getLong("revision"),seq=owner.client.submit(Kind.THROW_POTION,handle,cell.get());
                await(()->owner.ack(seq,true)&&owner.event(id,"THROW_POTION",rev)!=null&&peer.event(id,"THROW_POTION",rev)!=null,a,b);
                JsonValue x=owner.event(id,"THROW_POTION",rev),y=peer.event(id,"THROW_POTION",rev);
                check(x.getLong("actionId")==y.getLong("actionId")&&x.getLong("inputSequence")==seq
                        &&y.getLong("inputSequence")==-1&&x.getInt("targetCell")==cell.get(),"same actual throw and private sequence");
                await(()->stable(a,b),a,b);
                for(int i=0;i<20&&(!hazard(owner.f(),pc,bit)||!enemyAffected(owner.f(),kind));i++)next(a,b);
                check(bottle(owner,name).getInt("quantity")==1&&hazard(owner.f(),pc,bit)&&hazard(peer.f(),pc,bit)
                        &&enemyAffected(owner.f(),kind)&&!affected(player(peer.f(),1-seat),kind),"native true cloud reaches protected teammate");
                long vote=owner.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                await(()->owner.ack(vote,true),a,b);
                check(!owner.f().getBoolean("friendlyFire"),"one vote remains off");
                long other=peer.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                await(()->peer.ack(other,true)&&owner.f().getBoolean("friendlyFire")&&peer.f().getBoolean("friendlyFire"),a,b);
                for(int i=0;i<20&&!affected(player(peer.f(),1-seat),kind);i++)next(a,b);
                check(affected(player(owner.f(),1-seat),kind)&&affected(player(peer.f(),1-seat),kind),
                        "same existing cloud affects consented teammate on both clients");
                long off=peer.client.submit(Kind.FRIENDLY_FIRE_OFF,-1,0);
                await(()->peer.ack(off,true)&&!peer.f().getBoolean("friendlyFire")&&!owner.f().getBoolean("friendlyFire"),a,b);
                for(int i=0;i<20&&(affected(player(peer.f(),1-seat),kind)||!hazard(peer.f(),pc,bit));i++)next(a,b);
                check(!affected(player(peer.f(),1-seat),kind)&&!affected(player(owner.f(),1-seat),kind)
                        &&hazard(peer.f(),pc,bit),"existing status expires without refresh in still-present cloud");
                System.out.println("PASS actual dual TCP owned regular potion cloud seat="+seat+" type="+kind+" consent/revoke");
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    /** Actual two clients launch the ordinary frost throw; all secondary
     * hazards and private inventory changes come from the native cold actor. */
    public static final class FrozenBottleNetworkSmoke {
        private static JsonValue item(Remote r,String name){return item(r.f(),name);}
        private static JsonValue item(JsonValue frame,String name){
            for(JsonValue i:frame.get("inventory"))if(name.equals(i.getString("knownType","")))return i;
            return null;
        }
        private static boolean mobFrost(JsonValue f){
            for(JsonValue entity:f.get("entities"))if(entity.getString("type").equals("Thief"))
                for(JsonValue b:entity.get("buffs"))if(b.asString().equals("Frost"))return true;
            return false;
        }
        private static int thiefCell(JsonValue frame){
            for(JsonValue e:frame.get("entities"))if(e.getString("type").equals("Thief"))return e.getInt("cell");
            return -1;
        }
        private static boolean hazard(Remote r,int cell,int bit){return OwnedPotionCloudNetworkSmoke.hazard(r.f(),cell,bit);}
        private static boolean thiefCloud(JsonValue frame){
            int at=thiefCell(frame);
            return at>=0&&mobFrost(frame)&&OwnedPotionCloudNetworkSmoke.hazard(frame,at,8);
        }
        private static boolean bothSawThief(Remote owner,Remote peer,int seat){
            for(JsonValue frame:owner.packets){
                if(!"frame".equals(frame.getString("type"))||!thiefCloud(frame))continue;
                JsonValue other=atRevision(peer,frame.getLong("revision"));
                if(other!=null&&thiefCloud(other)&&thiefCell(frame)==thiefCell(other)
                        &&!frame.getBoolean("friendlyFire")&&!other.getBoolean("friendlyFire")
                        &&item(other,"PotionOfLevitation")!=null
                        &&!OwnedPotionCloudNetworkSmoke.affected(player(frame,1-seat),"frost")
                        &&!OwnedPotionCloudNetworkSmoke.affected(player(other,1-seat),"frost"))return true;
            }
            return false;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.atomic.AtomicInteger cell=new java.util.concurrent.atomic.AtomicInteger();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-frozen-bottles-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                        cell.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopConsumableSmoke.FrozenBottleSmoke.fixture(r,seat,"owned"));
                        ready.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();ready.countDown();}
            },"frozen-bottle-authority");
            authority.start();
            check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"native frost bottle room");
            if(failure.get()!=null)throw new AssertionError("fixture failed",failure.get());
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote owner=seat==0?a:b,peer=seat==0?b:a;
                reachTurn(a,b,1-seat);
                int handle=item(owner,"PotionOfFrost").getInt("handle");
                long wrong=peer.client.submit(Kind.THROW_POTION,handle,cell.get());
                await(()->peer.rejected(wrong),a,b);
                reachTurn(a,b,seat);
                int actor=player(owner.f(),seat).getInt("id"),pc=player(peer.f(),1-seat).getInt("cell");
                long rev=owner.f().getLong("revision"),seq=owner.client.submit(Kind.THROW_POTION,handle,cell.get());
                await(()->owner.ack(seq,true)&&owner.event(actor,"THROW_POTION",rev)!=null&&peer.event(actor,"THROW_POTION",rev)!=null,a,b);
                await(()->stable(a,b),a,b);
                check(item(owner,"PotionOfFrost").getInt("quantity")==1&&item(owner,"PotionOfLevitation")==null
                        &&item(peer,"PotionOfLevitation")!=null,"real private exact original bottles");
                for(int n=0;n<30&&(!hazard(owner,cell.get()+2,16)||!hazard(owner,cell.get()-1,4));n++)
                    OwnedPotionCloudNetworkSmoke.next(a,b);
                check(hazard(owner,cell.get()+2,16)&&hazard(peer,cell.get()+2,16)
                        &&hazard(owner,cell.get()-1,4)&&hazard(peer,cell.get()-1,4),
                        "real frozen ground creates extra native frost and toxic hazards on both clients");
                for(int n=0;n<40&&!bothSawThief(owner,peer,seat);n++)
                    OwnedPotionCloudNetworkSmoke.next(a,b);
                check(bothSawThief(owner,peer,seat),
                        "same revision actual Thief frozen bottle cloud at its actual cell and default protected peer; now cell="
                        +thiefCell(owner.f())+" initial="+cell.get()+" frost="+mobFrost(owner.f())+" cloud="
                        +hazard(owner,thiefCell(owner.f()),8)+" other cell="+thiefCell(peer.f())
                        +" other frost="+mobFrost(peer.f())+" peer potion="+(item(peer,"PotionOfLevitation")!=null)
                        +" peer frost="+OwnedPotionCloudNetworkSmoke.affected(player(peer.f(),1-seat),"frost"));
                long on=owner.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->owner.ack(on,true),a,b);
                check(!owner.f().getBoolean("friendlyFire"),"one vote insufficient");
                long second=peer.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                await(()->peer.ack(second,true)&&owner.f().getBoolean("friendlyFire")&&peer.f().getBoolean("friendlyFire"),a,b);
                for(int n=0;n<40&&item(peer,"PotionOfLevitation")!=null;n++)OwnedPotionCloudNetworkSmoke.next(a,b);
                check(item(peer,"PotionOfLevitation")==null&&hazard(peer,pc,2097152)&&hazard(owner,pc,2097152)
                        &&OwnedPotionCloudNetworkSmoke.affected(player(peer.f(),1-seat),"frost"),
                        "actual consented private carried bottle frozen, secondary cloud shared");
                long off=peer.client.submit(Kind.FRIENDLY_FIRE_OFF,-1,0);
                await(()->peer.ack(off,true)&&!peer.f().getBoolean("friendlyFire")&&!owner.f().getBoolean("friendlyFire"),a,b);
                for(int n=0;n<20&&OwnedPotionCloudNetworkSmoke.affected(player(peer.f(),1-seat),"vertigo");n++)
                    OwnedPotionCloudNetworkSmoke.next(a,b);
                check(!OwnedPotionCloudNetworkSmoke.affected(player(peer.f(),1-seat),"vertigo")&&hazard(peer,pc,2097152),
                        "secondary cloud remains but no vertigo after consent revoked");
                System.out.println("PASS actual dual TCP frost ground/carried bottle causal hazards and owner privacy seat="+seat);
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

}
