package com.shatteredpixel.shatteredpixeldungeon.services.coop;

import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicReference;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeNetworkSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Genuine two TCP clients; enemy placement is a fixture, the wand is the native mage starting staff. */
public final class CoopWandNetworkSmoke {
    static JsonValue staff(JsonValue f) {
        for(JsonValue i:f.get("inventory"))if(i.getBoolean("zapAllowed",false))return i;
        throw new AssertionError("mage staff not offered on wire");
    }
    static JsonValue enemy(JsonValue f) {
        for(JsonValue e:f.get("entities"))if(e.getBoolean("hostile"))return e;
        throw new AssertionError("no visible native hostile");
    }
    public static void main(String[] args)throws Exception{
        String token0=CoopNativeServer.newToken(),token1=CoopNativeServer.newToken();
        CoopNativeServer server=new CoopNativeServer(0,token0,token1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread authority=new Thread(()->{
            try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-wand-tcp-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    for(Mob mob:run.floor.mobs.toArray(new Mob[0]))if(mob.alignment==Char.Alignment.ENEMY)mob.destroyWithoutRewards();
                    Hero mage=run.party.heroes()[1],other=run.party.heroes()[0];
                    Wand wand=((MagesStaff)mage.belongings.weapon).wand();
                    run.party.refreshVision();
                    int target=-1;
                    for(int i=0;i<run.floor.length();i++){
                        if(!run.floor.insideMap(i)||!run.floor.passable[i]||run.floor.pit[i]
                                ||Actor.findChar(i)!=null||run.floor.heaps.get(i)!=null||run.floor.traps.get(i)!=null
                                ||!mage.fieldOfView[i]||!other.fieldOfView[i]||run.floor.distance(mage.pos,i)<2)continue;
                        Ballistica path=new Ballistica(mage.pos,i,wand.collisionProperties(i));
                        if(path.path.contains(i)&&path.path.indexOf(i)<=path.dist){target=i;break;}
                    }
                    check(target>=0,"fixture visible from both perspectives");
                    Rat rat=new Rat();rat.pos=target;rat.HT=rat.HP=500;rat.state=rat.PASSIVE;
                    run.floor.mobs.add(rat);Actor.add(rat);run.party.refreshVision();
                    server.serve(run);
                }
            }catch(Throwable t){failure.set(t);server.close();}
        },"wand-authority");
        authority.start();
        try(Remote a=new Remote(server.port(),0,token0);Remote b=new Remote(server.port(),1,token1)){
            await(()->stable(a,b),a,b);
            for(int tries=0;a.f().getInt("dueSlot")!=1&&tries<12;tries++){
                long rev=a.f().getLong("revision");
                int id=player(a.f(),0).getInt("id");
                check(a.client.submit(Kind.WAIT,-1,0)>=0,"warrior waits for mage turn");
                await(()->a.event(id,"WAIT",rev)!=null,a,b);
                await(()->stable(a,b),a,b);
            }
            await(()->stable(a,b)&&b.f().getInt("dueSlot")==1,a,b);
            JsonValue w=staff(b.f()), enemy=enemy(b.f());
            int handle=w.getInt("handle"),charge=w.getInt("wandCharges"),cell=enemy.getInt("cell"),hp=enemy.getInt("hp");
            check(charge>0,"native initial staff charged");
            int foreign=a.f().get("inventory").child.getInt("handle");
            long invalid=b.client.submit(Kind.ZAP_WAND,foreign,cell);
            await(()->b.rejected(invalid),a,b);
            check(staff(b.f()).getInt("wandCharges")==charge,"foreign handle cannot spend own charge");
            long rev=b.f().getLong("revision");
            int actor=player(b.f(),1).getInt("id");
            long seq=b.client.submit(Kind.ZAP_WAND,handle,cell);
            await(()->a.event(actor,"ZAP_WAND",rev)!=null&&b.event(actor,"ZAP_WAND",rev)!=null,a,b);
            JsonValue e0=a.event(actor,"ZAP_WAND",rev),e1=b.event(actor,"ZAP_WAND",rev);
            check(e0.getInt("targetCell")==cell&&e1.getInt("targetCell")==cell&&e0.getInt("targetId")==-1&&e1.getInt("targetId")==-1,"shared cast cell not private handle");
            check(e0.getLong("actionId")==e1.getLong("actionId")&&e0.getLong("inputSequence")==-1&&e1.getLong("inputSequence")==seq,"same committed action, private sequence");
            check(staff(b.f()).getInt("wandCharges")==charge-1&&enemy(b.f()).getInt("hp")<hp&&enemy(a.f()).getInt("hp")==enemy(b.f()).getInt("hp"),"same real hp, caster charge debited");
            for(JsonValue i:a.f().get("inventory"))check(i.getInt("handle")!=handle,"partner never receives staff handle");
            System.out.println("PASS native two TCP clients: remote mage's real staff, forged handle rejection, synchronized cast event and enemy HP, private charge");
        }finally{
            server.close();authority.join(5000);
            if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
            check(!authority.isAlive(),"authority stopped");
        }
    }
    /** Closed-gate native specialization fixture; only the actual wire actions advance the engine. */
    public static final class StaffTalentNetworkSmoke {
        static JsonValue buff(Remote r,int icon){
            for(JsonValue row:r.f().get("selfBuffDetails"))if(row.getInt("icon")==icon)return row;
            return null;
        }
        static void commit(Remote a,Remote b,int slot,Kind kind,int source,int arg)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,slot);
            Remote h=slot==0?a:b,p=slot==0?b:a;
            int id=player(h.f(),slot).getInt("id");
            long rev=h.f().getLong("revision"),seq=h.client.submit(kind,source,arg);
            await(()->h.event(id,kind.name(),rev)!=null&&p.event(id,kind.name(),rev)!=null,a,b);
            JsonValue own=h.event(id,kind.name(),rev),other=p.event(id,kind.name(),rev);
            check(own.getLong("actionId")==other.getLong("actionId")&&own.getLong("inputSequence")==seq
                    &&other.getLong("inputSequence")==-1,"native authoritative action and private sequence");
            if(kind==Kind.ZAP_WAND)check(own.getInt("targetCell")==arg&&other.getInt("targetCell")==arg
                    &&own.getInt("targetId")==-1&&other.getInt("targetId")==-1,"one native cast, no private staff handle");
            await(()->stable(a,b),a,b);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            String token0=CoopNativeServer.newToken(),token1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,token0,token1);AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-battlemage-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun run=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.StaffTalentSmoke.fixture(run,slot,true);
                        server.serve(run);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"staff-talent-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,token0);Remote b=new Remote(server.port(),1,token1)){
                CoopFreerunnerNetworkSmoke.due(a,b,slot);
                Remote h=slot==0?a:b,p=slot==0?b:a;
                int focus=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.FOCUSED_CASTING,
                        arcane=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.ARCANE_CONFLUENCE;
                int handle=staff(h.f()).getInt("handle"),other=staff(p.f()).getInt("handle"),cell=enemy(h.f()).getInt("cell");
                int hp=enemy(h.f()).getInt("hp"),peerCharge=staff(p.f()).getInt("wandCharges");
                long denied=h.client.submit(Kind.ZAP_WAND,other,cell);await(()->h.rejected(denied),a,b);
                commit(a,b,slot,Kind.ZAP_WAND,handle,cell);
                check("+1".equals(buff(h,focus).getString("metric"))&&buff(p,focus)==null
                        &&staff(p.f()).getInt("wandCharges")==peerCharge&&enemy(h.f()).getInt("hp")<hp,"native personal focus, real HP and no foreign debit");
                commit(a,b,slot,Kind.ZAP_WAND,staff(h.f()).getInt("handle"),cell);
                check("+2".equals(buff(h,focus).getString("metric"))&&buff(p,focus)==null,"native half-price repeat cast increments owner focus");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),slot,slot==0?token0:token1)){
                    Remote x=slot==0?back:p,y=slot==0?p:back;
                    await(()->stable(x,y),x,y);
                    check("+2".equals(buff(back,focus).getString("metric"))&&buff(p,focus)==null,"native focus state retained on reconnect");
                    commit(x,y,slot,Kind.ATTACK,enemy(back.f()).getInt("id"),0);
                    check(buff(back,focus)==null&&buff(back,arcane)!=null&&buff(p,arcane)==null,"real staff melee changes only owner's state to gathering");
                    commit(x,y,slot,Kind.ZAP_WAND,staff(back.f()).getInt("handle"),cell);
                    check(buff(back,arcane)==null&&"+1".equals(buff(back,focus).getString("metric"))&&buff(p,focus)==null,"authentic cast cancels gathering and starts focus again");
                }
            }finally {
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
            System.out.println("PASS closed-gate actual TCP staff focus/confluence, ownership and reconnect seat "+slot);
        }
    }

    /** Real client-confirmed quote, physical wand ownership, preserve/curse/cleanse. */
    public static final class StaffImbueNetworkSmoke {
        private static JsonValue item(Remote r,String type){
            for(JsonValue row:r.f().get("inventory"))if(type.equals(row.getString("knownType","")))return row;
            return null;
        }
        private static int[] offer(Remote r,boolean hidden){
            JsonValue offers=item(r,"MagesStaff").get("staffImbueOffers");
            for(int i=0;i<offers.size;i+=3){
                int level=offers.getInt(i+2),target=offers.getInt(i);
                if(hidden&&level==Integer.MIN_VALUE||!hidden&&item(r,"WandOfFrost")!=null&&target==item(r,"WandOfFrost").getInt("handle"))
                    return new int[]{target,offers.getInt(i+1),level};
            }
            throw new AssertionError("missing private staff offer");
        }
        private static void commit(Remote a,Remote b,int seat,Kind kind,int source,int arg)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,seat);
            Remote h=seat==0?a:b,p=seat==0?b:a;
            int id=player(h.f(),seat).getInt("id");long rev=h.f().getLong("revision");
            long seq=h.client.submit(kind,source,arg);
            await(()->h.event(id,kind.name(),rev)!=null&&p.event(id,kind.name(),rev)!=null,a,b);
            JsonValue e=h.event(id,kind.name(),rev),f=p.event(id,kind.name(),rev);
            check(e.getLong("actionId")==f.getLong("actionId")&&e.getLong("inputSequence")==seq
                    &&f.getLong("inputSequence")==-1&&e.getInt("targetId")==-1&&f.getInt("targetId")==-1,
                    "shared event never publishes private staff or wand handle/quote");
            await(()->stable(a,b),a,b);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-staff-imbue-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.StaffImbueSmoke.fixture(r,seat);
                        for(Hero h:r.party.heroes()){
                            com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse scroll=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse();
                            scroll.identify(false);check(scroll.collect(h.belongings.backpack),"actual cleanse fixture");
                        }
                        server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"staff-imbue-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;
                CoopFreerunnerNetworkSmoke.due(a,b,seat);
                int source=item(h,"MagesStaff").getInt("handle"),peerSource=item(p,"MagesStaff").getInt("handle");
                int[] known=offer(h,false),unknown=offer(h,true),foreign=offer(p,false);
                check(known[2]==5&&unknown[2]==Integer.MIN_VALUE&&item(h,"MagesStaff").getBoolean("staffImbuePreserve")
                        &&known[1]!=foreign[1],"visible native quote and hidden level on unknown target");
                long denied=h.client.submit(Kind.STAFF_IMBUE,source,foreign[1]);await(()->h.rejected(denied),a,b);
                long forged=h.client.submit(Kind.STAFF_IMBUE,peerSource,foreign[1]);await(()->h.rejected(forged),a,b);
                commit(a,b,seat,Kind.STAFF_IMBUE,source,known[1]);
                JsonValue newStaff=item(h,"MagesStaff");
                check(newStaff.getInt("handle")!=source&&newStaff.getInt("displayedLevel")==5&&!newStaff.getBoolean("staffImbuePreserve")
                        &&item(h,"WandOfMagicMissile").getInt("displayedLevel")==0&&item(h,"WandOfFrost")==null
                        &&item(p,"MagesStaff").getBoolean("staffImbuePreserve")&&item(p,"WandOfFrost")!=null,"native +5, physical retained +0, once only, independent peer");
                CoopFreerunnerNetworkSmoke.due(a,b,seat);
                long replay=h.client.submit(Kind.STAFF_IMBUE,source,known[1]);await(()->h.rejected(replay),a,b);
                int[] current=offer(h,true);
                check(current[1]!=unknown[1]&&current[2]==Integer.MIN_VALUE,"old confirmation invalidated by new embedded wand; hidden value remains hidden");
                commit(a,b,seat,Kind.STAFF_IMBUE,newStaff.getInt("handle"),current[1]);
                check(item(h,"MagesStaff").getBoolean("cursed")&&item(h,"MagesStaff").getBoolean("zapAllowed")&&"ENEMY".equals(item(h,"MagesStaff").getString("zapAim"))
                        &&item(h,"WandOfMagicMissile")!=null&&item(p,"MagesStaff").getBoolean("staffImbuePreserve"),"confirmed native curse, no second retained wand");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote rejoin=new Remote(server.port(),seat,seat==0?t0:t1)){
                    Remote x=seat==0?rejoin:p,y=seat==0?p:rejoin;
                    await(()->stable(x,y),x,y);
                    check(item(rejoin,"MagesStaff").getBoolean("cursed")&&!item(rejoin,"MagesStaff").getBoolean("staffImbuePreserve")
                            &&item(rejoin,"WandOfMagicMissile")!=null,"exact physical curse and preserved wand after reconnect");
                    commit(x,y,seat,Kind.READ_TARGET_SCROLL,item(rejoin,"ScrollOfRemoveCurse").getInt("handle"),item(rejoin,"MagesStaff").getInt("handle"));
                    check(!item(rejoin,"MagesStaff").getBoolean("cursed")&&item(rejoin,"MagesStaff").getBoolean("zapAllowed")
                            &&item(rejoin,"ScrollOfRemoveCurse")==null&&item(p,"ScrollOfRemoveCurse")!=null,"actual scroll consumed by proper owner, curse cleared only on correct staff");
                }
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
            System.out.println("PASS actual TCP native staff imbue confirmation, ownership, curse/cleanse and reconnect seat "+seat);
        }
    }

    public static final class CursedNetworkSmoke{
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-cursed-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                        int c=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedCastSmoke.fixture(r,seat);
                        Hero h=r.party.heroes()[seat];
                        Wand w=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast();
                        w.level(5);w.identify(false);w.cursed=w.cursedKnown=true;w.curCharges=w.maxCharges;
                        check(w.collect(h.belongings.backpack),"physical known cursed TCP fixture");
                        // A stationary harmless native random candidate makes the
                        // original wire/trace contract independent of teleport/FOV.
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedAreaSmoke.align(r,h);
                        long seed=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedCastSmoke.seed(w,h,c,"Bubbles",-1);
                        com.watabou.utils.Random.pushGenerator(seed);
                        try{server.serve(r);}finally{com.watabou.utils.Random.popGenerator();}
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"cursed-wand-authority");
            authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;
                CoopFreerunnerNetworkSmoke.due(a,b,seat);
                JsonValue item=StaffImbueNetworkSmoke.item(h,"WandOfFireblast");
                check(item.getBoolean("cursed")&&item.getBoolean("zapAllowed")&&"ENEMY".equals(item.getString("zapAim")),
                    "actual known cursed physical wand offered with audited targeting");
                int id=item.getInt("handle"),charge=item.getInt("wandCharges"),cell=enemy(h.f()).getInt("cell");
                check(StaffImbueNetworkSmoke.item(p,"WandOfFireblast")==null,"private exact cursed wand absent from peer's inventory");
                int foreign=staff(p.f()).getInt("handle");
                long denied=h.client.submit(Kind.ZAP_WAND,foreign,cell);await(()->h.rejected(denied),a,b);
                long refused=h.client.submit(Kind.ZAP_WAND,id,player(h.f(),1-seat).getInt("cell"));await(()->h.rejected(refused),a,b);
                check(StaffImbueNetworkSmoke.item(h,"WandOfFireblast").getInt("wandCharges")==charge,"forged and default FF casts consume no charge");
                int peerHp=player(h.f(),1-seat).getInt("hp");
                long rev=h.f().getLong("revision");int actor=player(h.f(),seat).getInt("id");
                long seq=h.client.submit(Kind.ZAP_WAND,id,cell);
                await(()->h.event(actor,"ZAP_WAND",rev)!=null&&p.event(actor,"ZAP_WAND",rev)!=null,a,b);
                JsonValue own=h.event(actor,"ZAP_WAND",rev),other=p.event(actor,"ZAP_WAND",rev);
                check(own.getLong("actionId")==other.getLong("actionId")&&own.getLong("inputSequence")==seq
                        &&other.getLong("inputSequence")==-1&&own.getInt("targetId")==-1&&other.getInt("targetId")==-1
                        &&own.getInt("castColor")==0xFFE49CEB&&own.get("castTrace").size>=2,
                        "native cursed action synchronized without revealing item handle");
                check(StaffImbueNetworkSmoke.item(h,"WandOfFireblast").getInt("wandCharges")==charge-1
                        &&player(h.f(),1-seat).getInt("hp")==peerHp&&enemy(h.f()).getInt("hp")==enemy(p.f()).getInt("hp"),
                        "one real private charge and shared enemy HP, safe default");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    Remote x=seat==0?back:p,y=seat==0?p:back;
                    await(()->stable(x,y),x,y);
                    check(StaffImbueNetworkSmoke.item(back,"WandOfFireblast").getBoolean("cursed")
                          &&StaffImbueNetworkSmoke.item(back,"WandOfFireblast").getInt("wandCharges")==charge-1,
                            "exact curse and charge on reconnect");
                }
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
            System.out.println("PASS actual TCP known cursed wand random cast and reconnect seat "+seat);
        }
    }

    public static final class StaffCurseNetworkSmoke{
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String type=args[1];
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.atomic.AtomicBoolean actual=new java.util.concurrent.atomic.AtomicBoolean();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-staff-curse-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                        MagesStaff staff=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.StaffCurseSmoke.fixture(r,seat,type);
                        // Existing scoped native enchantment force-proc API is
                        // only used in this TCP fixture. Separate unforced actor
                        // tests exercise the authentic native probability.
                        com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment.forceProc(staff.getEnchant());
                        try{
                            server.serve(r);
                            actual.set(com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.StaffCurseSmoke.triggered(r,seat,type));
                        }finally{com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment.clearForcedProc(staff.getEnchant());}
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"staff-curse-authority");
            authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;
                CoopFreerunnerNetworkSmoke.due(a,b,seat);
                JsonValue row=StaffImbueNetworkSmoke.item(h,"MagesStaff");
                check(row.getBoolean("cursed")&&!row.getBoolean("staffMeleeBlocked"),"actual known cursed melee admitted");
                int cell=player(h.f(),seat).getInt("cell")+1,target=-1,hp=-1;
                for(JsonValue e:h.f().get("entities"))if(e.getInt("cell")==cell&&e.getBoolean("hostile")){target=e.getInt("id");hp=e.getInt("hp");break;}
                check(target>0,"actual visible native attack target");
                int peer=player(h.f(),1-seat).getInt("id");long denied=h.client.submit(Kind.ATTACK,peer,0);
                await(()->h.rejected(denied),a,b);
                StaffTalentNetworkSmoke.commit(a,b,seat,Kind.ATTACK,target,0);
                int icon="Friendly".equals(type)?com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HEART:
                        com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.BLINDNESS;
                if("Annoying".equals(type)){
                    check(StaffTalentNetworkSmoke.buff(p,com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.INVISIBLE)!=null,
                            "native alarm leaves peer's invisibility active");
                }else{
                    check(StaffTalentNetworkSmoke.buff(h,icon)!=null&&StaffTalentNetworkSmoke.buff(p,icon)==null,
                            "native personal curse buff, peer unaffected by default");
                }
                boolean found=false;
                for(JsonValue e:h.f().get("entities"))if(e.getInt("id")==target){found=true;check(e.getInt("hp")<hp,"native attack inflicted HP damage");}
                check(found,"adjacent enemy stays visible");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    Remote x=seat==0?back:p,y=seat==0?p:back;
                    await(()->stable(x,y),x,y);
                    check(StaffImbueNetworkSmoke.item(back,"MagesStaff").getBoolean("cursed")
                            &&!StaffImbueNetworkSmoke.item(back,"MagesStaff").getBoolean("staffMeleeBlocked"),
                            "exact admitted curse retained on reconnect");
                    if(!"Annoying".equals(type))check(StaffTalentNetworkSmoke.buff(back,icon)!=null
                            &&StaffTalentNetworkSmoke.buff(p,icon)==null,"exact owner buff retained and peer unchanged");
                }
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
            check(actual.get(),"actual authoritative native curse actor/AI effect committed");
            System.out.println("PASS actual TCP native melee curse "+type+" reconnect seat "+seat);
        }
    }

    public static final class StaffHazardNetworkSmoke{
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String type=args[1];
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.atomic.AtomicBoolean actual=new java.util.concurrent.atomic.AtomicBoolean();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-staff-hazard-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                        MagesStaff staff=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.StaffHazardSmoke.fixture(r,seat,type);
                        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                        int old=p.pos;
                        if("Displacing".equals(type)){
                            p.HP=p.HT=10000;
                            // Existing exact-enchantment native proc tool in
                            // this test only; unforced local tests verify RNG.
                            com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment.forceProc(staff.getEnchant());
                        }else{
                            // Fixture a real near-expiry native fuse, not an
                            // injected detonation. Authentic attacks advance it.
                            com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();b.put("durability",1);
                            staff.getEnchant().restoreFromBundle(b);
                        }
                        try{
                            server.serve(r);
                            actual.set("Displacing".equals(type)?p.pos!=old&&Actor.findChar(p.pos)==p:
                                    h.HP<h.HT&&p.HP==p.HT&&com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.StaffHazardSmoke.fuse(staff)==100);
                        }finally{com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment.clearForcedProc(staff.getEnchant());}
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"staff-hazard-authority");
            authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;
                CoopFreerunnerNetworkSmoke.due(a,b,seat);
                JsonValue row=StaffImbueNetworkSmoke.item(h,"MagesStaff");
                check(row.getBoolean("cursed")&&!row.getBoolean("staffMeleeBlocked"),"known cursed legal physical weapon");
                int peer=player(h.f(),1-seat).getInt("id"),owner=player(h.f(),seat).getInt("id");
                long denied=h.client.submit(Kind.ATTACK,peer,0);await(()->h.rejected(denied),a,b);
                if("Displacing".equals(type)){
                    int old=player(p.f(),1-seat).getInt("cell");
                    long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                    check(!h.f().getBoolean("friendlyFire"),"one vote insufficient");
                    long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                    await(()->p.ack(second,true)&&h.f().getBoolean("friendlyFire")&&p.f().getBoolean("friendlyFire"),a,b);
                    // A forced enchantment proc is not a forced hit: this
                    // opposing Hero retains its native evasion. A missed
                    // attack still commits a real turn. Check the two
                    // authoritative views on every attempt and never retry
                    // a damaging hit which failed to displace the target.
                    int moved=old,misses=0;
                    for(int attempt=0;attempt<12&&moved==old;attempt++){
                        JsonValue before=player(p.f(),1-seat);
                        int hpBefore=before.getInt("hp"),shieldBefore=before.getInt("shield");
                        StaffTalentNetworkSmoke.commit(a,b,seat,Kind.ATTACK,peer,0);
                        JsonValue victim=player(p.f(),1-seat),attackerView=player(h.f(),1-seat);
                        moved=victim.getInt("cell");
                        check(moved==attackerView.getInt("cell")&&victim.getInt("hp")==attackerView.getInt("hp")
                                &&victim.getInt("shield")==attackerView.getInt("shield"),
                                "every genuine PVP attack result synchronized: old="+old+" self="+moved+" peer="+attackerView.getInt("cell"));
                        if(moved==old){
                            check(victim.getInt("hp")==hpBefore&&victim.getInt("shield")==shieldBefore,
                                    "damaging hit committed but forced native Displacing failed to move the victim");
                            misses++;
                        }
                    }
                    check(moved!=old,"no native Displacing completion after twelve genuine melee attempts");
                    System.out.println("Native Displacing synchronized after "+misses+" zero-loss attack(s).");
                }else{
                    int cell=player(h.f(),seat).getInt("cell")+1,target=-1;
                    for(JsonValue e:h.f().get("entities"))if(e.getInt("cell")==cell&&e.getBoolean("hostile")){target=e.getInt("id");break;}
                    check(target>0,"native hostile");
                    String hot=com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive.class,"hot");
                    check(row.getString("displayName").contains(hot),"native qualitative hot warning privately visible");
                    int hp=player(h.f(),seat).getInt("hp"),mate=player(p.f(),1-seat).getInt("hp");
                    for(int i=0;i<8&&player(h.f(),seat).getInt("hp")==hp;i++)
                        StaffTalentNetworkSmoke.commit(a,b,seat,Kind.ATTACK,target,0);
                    check(player(h.f(),seat).getInt("hp")<hp&&player(h.f(),seat).getInt("hp")==player(p.f(),seat).getInt("hp")
                            &&player(p.f(),1-seat).getInt("hp")==mate&&player(h.f(),1-seat).getInt("hp")==mate
                            &&!StaffImbueNetworkSmoke.item(h,"MagesStaff").getString("displayName").contains(hot),
                            "one real blast, synchronized self damage, protected teammate, private fuse warning resets");
                }
                int hCell=player(h.f(),seat).getInt("cell"),pCell=player(p.f(),1-seat).getInt("cell"),
                        hp=player(h.f(),seat).getInt("hp");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    Remote x=seat==0?back:p,y=seat==0?p:back;
                    await(()->stable(x,y),x,y);
                    check(player(back.f(),seat).getInt("cell")==hCell&&player(back.f(),1-seat).getInt("cell")==pCell
                            &&player(back.f(),seat).getInt("hp")==hp&&StaffImbueNetworkSmoke.item(back,"MagesStaff").getBoolean("cursed"),
                            "actual curse results and owner status retained on reconnect");
                }
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
            check(actual.get(),"actual native authoritative displacement or explosion completed");
            System.out.println("PASS real TCP hazardous melee curse "+type+" reconnect seat "+seat);
        }
    }

    public static final class PressurizedNetworkSmoke{
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean ff=Boolean.parseBoolean(args[1]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.atomic.AtomicBoolean actual=new java.util.concurrent.atomic.AtomicBoolean();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-pressurized-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                        MagesStaff staff=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.PressurizedSmoke.fixture(r,seat);
                        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int c=h.pos+1,hOld=h.pos,pOld=p.pos;
                        Char target=Actor.findChar(c),fiery=Actor.findChar(c+r.floor.width());int hp=fiery.HP;
                        // Existing scoped native forced proc for a compact wire
                        // fixture; independent actor tests exercise unforced RNG.
                        com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment.forceProc(staff.getEnchant());
                        try{
                            server.serve(r);
                            actual.set(r.floor.water[c]&&target.pos==c+2&&h.pos!=hOld&&(p.pos!=pOld)==ff
                                &&fiery.HP<hp&&r.party.combatStats().run(seat).dealt>=hp-fiery.HP);
                        }finally{com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment.clearForcedProc(staff.getEnchant());}
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"pressurized-authority");
            authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;
                CoopFreerunnerNetworkSmoke.due(a,b,seat);
                JsonValue row=StaffImbueNetworkSmoke.item(h,"MagesStaff");
                check(row.getBoolean("cursed")&&!row.getBoolean("staffMeleeBlocked"),"actual known pressurized physical staff offered");
                int ownerCell=player(h.f(),seat).getInt("cell"),peerCell=player(p.f(),1-seat).getInt("cell"),c=ownerCell+1;
                int target=-1;
                for(JsonValue e:h.f().get("entities"))if(e.getInt("cell")==c&&e.getBoolean("hostile")){target=e.getInt("id");break;}
                check(target>0,"real visible native target");
                if(ff){
                    long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                    check(!h.f().getBoolean("friendlyFire"),"one vote insufficient");
                    long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                    await(()->p.ack(second,true)&&a.f().getBoolean("friendlyFire")&&b.f().getBoolean("friendlyFire"),a,b);
                }
                StaffTalentNetworkSmoke.commit(a,b,seat,Kind.ATTACK,target,0);
                int hMoved=player(h.f(),seat).getInt("cell"),pMoved=player(p.f(),1-seat).getInt("cell");
                check(hMoved!=ownerCell&&hMoved==player(p.f(),seat).getInt("cell")
                        &&(pMoved!=peerCell)==ff&&pMoved==player(h.f(),1-seat).getInt("cell"),
                        "authentic self knockback and agreed friendly displacement synchronized");
                check(h.f().get("terrain").getInt(c)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER
                        &&p.f().get("terrain").getInt(c)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER,
                        "actual native flooded terrain synchronized");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    Remote x=seat==0?back:p,y=seat==0?p:back;
                    await(()->stable(x,y),x,y);
                    check(player(back.f(),seat).getInt("cell")==hMoved&&player(back.f(),1-seat).getInt("cell")==pMoved
                        &&back.f().get("terrain").getInt(c)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER,
                        "actual displacement and terrain retained on reconnect");
                }
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
            check(actual.get(),"real authority proves native directional displacement and owner-attributed fiery damage");
            System.out.println("PASS actual TCP pressurized melee seat "+seat+" consent "+ff);
        }
    }

    public static final class CursedAreaNetworkSmoke{
        static JsonValue actionFrame(Remote r,int actor,long after){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")>after){
                JsonValue e=f.get("event");
                if(e.getInt("actorId")==actor&&"ZAP_WAND".equals(e.getString("kind",""))&&"HERO".equals(e.getString("type")))return f;
            }
            return null;
        }
        static JsonValue entity(JsonValue f,int id){
            for(JsonValue e:f.get("entities"))if(e.getInt("id")==id)return e;return null;
        }
        static JsonValue item(JsonValue f,String klass){
            for(JsonValue i:f.get("inventory"))if(klass.equals(i.getString("knownType","")))return i;
            return null;
        }
        static boolean buff(JsonValue e,String type){
            for(JsonValue v:e.get("buffs"))if(type.equals(v.asString()))return true;return false;
        }
        static void same(JsonValue a,JsonValue b){
            check(a.getInt("cell")==b.getInt("cell")&&a.getInt("hp")==b.getInt("hp")
                    &&a.getInt("shield")==b.getInt("shield"),"same actual actor state on both TCP perspectives");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String scenario=args[1];boolean ff=scenario.endsWith("FF")||"TeleportPeer".equals(scenario);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-cursed-area-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedAreaSmoke.Fixture f=
                                new com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedAreaSmoke.Fixture(r,seat,scenario);
                        com.watabou.utils.Random.pushGenerator(f.seed);
                        try{server.serve(r);}finally{com.watabou.utils.Random.popGenerator();}
                        // Lightning can autonomously advance blocked actor turns
                        // and charger ticks; the committed frame proves exact
                        // original timing even when later turns follow the cast.
                        if(!scenario.startsWith("Lightning"))f.verify(false);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"cursed-area-authority");
            authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;
                CoopFreerunnerNetworkSmoke.due(a,b,seat);
                JsonValue row=StaffImbueNetworkSmoke.item(h,"WandOfFireblast");
                check(row.getBoolean("cursed")&&row.getBoolean("zapAllowed"),"real known cursed physical wand");
                int handle=row.getInt("handle"),charge=row.getInt("wandCharges"),hOld=player(h.f(),seat).getInt("cell"),
                    pOld=player(h.f(),1-seat).getInt("cell"),c=hOld+1,enemyId=-1;
                for(JsonValue e:h.f().get("entities"))if(e.getInt("cell")==c&&e.getBoolean("hostile"))enemyId=e.getInt("id");
                check(enemyId>0&&charge==3&&StaffImbueNetworkSmoke.item(p,"WandOfFireblast")==null,"actual visible target and exact private item");
                long denied=h.client.submit(Kind.ZAP_WAND,handle,pOld);await(()->h.rejected(denied),a,b);
                if(ff){
                    long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                    check(!h.f().getBoolean("friendlyFire"),"one vote insufficient");
                    long second=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                    await(()->p.ack(second,true)&&a.f().getBoolean("friendlyFire")&&b.f().getBoolean("friendlyFire"),a,b);
                }
                int actor=player(h.f(),seat).getInt("id");
                long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.ZAP_WAND,handle,"TeleportPeer".equals(scenario)?pOld:c);
                await(()->actionFrame(h,actor,rev)!=null&&actionFrame(p,actor,rev)!=null,a,b);
                JsonValue hf=actionFrame(h,actor,rev),pf=actionFrame(p,actor,rev),he=hf.get("event"),pe=pf.get("event");
                check(he.getLong("actionId")==pe.getLong("actionId")&&he.getLong("inputSequence")==seq
                        &&pe.getLong("inputSequence")==-1&&he.getInt("targetId")==-1&&pe.getInt("targetId")==-1,
                        "same committed native action; private sequence and no handle disclosure");
                JsonValue own=player(hf,seat),peer=player(pf,1-seat);
                same(own,player(pf,seat));same(peer,player(hf,1-seat));
                check(item(hf,"WandOfFireblast").getInt("wandCharges")==charge-1,"exact one physical charge in committed frame");
                JsonValue e1=entity(hf,enemyId),e2=entity(pf,enemyId);
                if(e1!=null&&e2!=null)same(e1,e2);
                if(scenario.startsWith("Teleport")){
                    check((own.getInt("cell")!=hOld)=="TeleportSelf".equals(scenario)
                        &&(peer.getInt("cell")!=pOld)=="TeleportPeer".equals(scenario),"actual selected hero displacement synchronized");
                    // Teleported enemy may legitimately leave either or both
                    // personal FOVs; never require or disclose its hidden cell.
                    if("TeleportTarget".equals(scenario)){
                        if(e1!=null)check(e1.getInt("cell")!=c,"owner observed actual native teleport");
                        if(e2!=null)check(e2.getInt("cell")!=c,"peer observed actual native teleport");
                    }
                }else if(scenario.startsWith("Geyser")){
                    check(own.getInt("cell")!=hOld&&(peer.getInt("cell")!=pOld)==ff
                        &&hf.get("terrain").getInt(c)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER
                        &&pf.get("terrain").getInt(c)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER,
                        "authentic geyser movement and flooded terrain on both views");
                }else{
                    String stun="Paralysis",recharge="Recharging";
                    check(own.getInt("hp")<100&&(peer.getInt("hp")<100)==ff
                        &&e1!=null&&e2!=null&&e1.getInt("hp")<1000&&buff(own,stun)&&buff(peer,stun)==ff
                        &&buff(own,recharge)&&buff(peer,recharge),"native lightning harms actual targets, grants both recharge and gates friendly stun");
                    check(buff(player(pf,seat),stun)&&buff(player(hf,1-seat),stun)==ff
                        &&buff(player(pf,seat),recharge)&&buff(player(hf,1-seat),recharge),"lightning effects synchronized");
                }
                // Reconnect once autonomous effects have reached another
                // ordinary decision, then compare actual latest dynamic state.
                await(()->stable(a,b),a,b);
                for(Remote remote:new Remote[]{a,b}){
                    int casts=0;
                    for(JsonValue frame:remote.packets)if("frame".equals(frame.getString("type"))&&frame.getLong("revision")>rev){
                        JsonValue e=frame.get("event");
                        if(e.getInt("actorId")==actor&&"ZAP_WAND".equals(e.getString("kind",""))&&"HERO".equals(e.getString("type")))casts++;
                    }
                    check(casts==1,"one actual committed cast per recipient, subsequent native control turns are separate events");
                }
                int hp=player(h.f(),seat).getInt("hp"),hPos=player(h.f(),seat).getInt("cell"),pPos=player(h.f(),1-seat).getInt("cell");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    Remote x=seat==0?back:p,y=seat==0?p:back;
                    await(()->stable(x,y),x,y);
                    check(player(back.f(),seat).getInt("hp")==hp&&player(back.f(),seat).getInt("cell")==hPos
                        &&player(back.f(),1-seat).getInt("cell")==pPos&&StaffImbueNetworkSmoke.item(back,"WandOfFireblast").getBoolean("cursed"),
                        "actual native results and physical ownership survive TCP reconnect");
                }
            }catch(Throwable t){
                t.printStackTrace(System.err);throw t;
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
            System.out.println("PASS actual native TCP curse "+scenario+" both perspectives/reconnect seat "+seat);
        }
    }

    public static final class CursedCloudNetworkSmoke{
        static boolean effect(JsonValue e,String type){
            if(e==null)return false;
            return "Toxic".equals(type)?e.getInt("hp")<1000:CursedAreaNetworkSmoke.buff(e,
                    "Confusion".equals(type)?"Vertigo":"Paralytic".equals(type)?"Paralysis":"Burning");
        }
        static boolean hazard(JsonValue f,int cell,int bit){
            JsonValue hazards=f.get("hazards");
            for(int i=0;i<hazards.size;i+=2)if(hazards.getInt(i)==cell&&(hazards.getInt(i+1)&bit)!=0)return true;
            return false;
        }
        static JsonValue sameRevision(Remote r,long revision){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")==revision)return f;
            return null;
        }
        // Find the real common committed tick (not two asynchronous latest
        // packets), while asserting no hostile delivery to the protected seat.
        static JsonValue affectedFrame(Remote h,Remote p,int seat,int enemy,int witness,long after,String type,boolean ff,int grass){
            for(JsonValue hf:h.packets)if("frame".equals(hf.getString("type"))&&hf.getLong("revision")>after){
                JsonValue pf=sameRevision(p,hf.getLong("revision"));if(pf==null)continue;
                JsonValue own=player(hf,seat),peer=player(hf,1-seat),first=CursedAreaNetworkSmoke.entity(hf,enemy),second=CursedAreaNetworkSmoke.entity(hf,witness);
                CursedAreaNetworkSmoke.same(own,player(pf,seat));CursedAreaNetworkSmoke.same(peer,player(pf,1-seat));
                if(!ff)check(!effect(peer,type)&&peer.getInt("hp")==1000,"peer protected across every disclosed committed cloud tick");
                if(first==null||second==null)continue;
                JsonValue x=CursedAreaNetworkSmoke.entity(pf,enemy),y=CursedAreaNetworkSmoke.entity(pf,witness);
                if(x==null||y==null)continue;
                CursedAreaNetworkSmoke.same(first,x);CursedAreaNetworkSmoke.same(second,y);
                if("FireBall".equals(type)){
                    if(hf.get("terrain").getInt(grass)!=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMBERS)continue;
                    check(pf.get("terrain").getInt(grass)==hf.get("terrain").getInt(grass),"shared native fire terrain evolution");
                    if(own.getInt("hp")<1000&&first.getInt("hp")<1000&&second.getInt("hp")<1000&&(peer.getInt("hp")<1000)==ff)return hf;
                }else if(effect(own,type)&&effect(first,type)&&effect(second,type)&&effect(peer,type)==ff){
                    check(effect(player(pf,seat),type)&&effect(player(pf,1-seat),type)==ff&&effect(x,type)&&effect(y,type),"shared native status delivery");
                    return hf;
                }
            }
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String scenario=args[1];
            boolean ff=scenario.endsWith("FF");String type=ff?scenario.substring(0,scenario.length()-2):scenario;
            boolean fire="FireBall".equals(type);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-cursed-cloud-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedCloudSmoke.Fixture f=
                            new com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedCloudSmoke.Fixture(r,seat,scenario);
                        com.watabou.utils.Random.pushGenerator(f.seed);
                        try{ready.countDown();server.serve(r);}finally{com.watabou.utils.Random.popGenerator();}
                        if(fire||"Toxic".equals(type))check(f.h.HP<1000&&f.enemy.HP<1000&&f.witness.HP<1000
                            &&(f.p.HP<1000)==ff&&r.party.combatStats().run(seat).dealt==2000-f.enemy.HP-f.witness.HP,
                            "actual delivered native self/hostile damage and owner-only PvE output at authority");
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"cursed-cloud-authority");
            authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"authority fixture ready");
                if(failure.get()!=null)throw new AssertionError("authority fixture failed",failure.get());
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote h=seat==0?a:b,p=seat==0?b:a;
                CoopFreerunnerNetworkSmoke.due(a,b,seat);
                JsonValue row=StaffImbueNetworkSmoke.item(h,"WandOfFireblast");
                check(row.getBoolean("cursed")&&row.getBoolean("zapAllowed"),"real private physical curse offered");
                int id=row.getInt("handle"),charge=row.getInt("wandCharges"),c=player(h.f(),seat).getInt("cell")+1,
                    grass=c+h.f().getInt("width"),enemy=-1,witness=-1;
                for(JsonValue e:h.f().get("entities"))if(e.getBoolean("hostile")){
                    if(e.getInt("cell")==c)enemy=e.getInt("id");
                    if(e.getInt("cell")==grass)witness=e.getInt("id");
                }
                check(enemy>0&&witness>0&&charge==3&&StaffImbueNetworkSmoke.item(p,"WandOfFireblast")==null,"native visible targets and own exact item");
                long denied=h.client.submit(Kind.ZAP_WAND,id,player(h.f(),1-seat).getInt("cell"));await(()->h.rejected(denied),a,b);
                if(ff){
                    long vote=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(vote,true),a,b);
                    check(!h.f().getBoolean("friendlyFire"),"one vote insufficient");
                    long consent=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                    await(()->p.ack(consent,true)&&a.f().getBoolean("friendlyFire")&&b.f().getBoolean("friendlyFire"),a,b);
                }
                long rev=h.f().getLong("revision");int actor=player(h.f(),seat).getInt("id");
                long seq=h.client.submit(Kind.ZAP_WAND,id,c);
                await(()->CursedAreaNetworkSmoke.actionFrame(h,actor,rev)!=null&&CursedAreaNetworkSmoke.actionFrame(p,actor,rev)!=null,a,b);
                JsonValue hf=CursedAreaNetworkSmoke.actionFrame(h,actor,rev),pf=CursedAreaNetworkSmoke.actionFrame(p,actor,rev);
                JsonValue he=hf.get("event"),pe=pf.get("event");
                check(he.getLong("actionId")==pe.getLong("actionId")&&he.getLong("inputSequence")==seq&&pe.getLong("inputSequence")==-1
                        &&he.getInt("targetId")==-1&&pe.getInt("targetId")==-1,"same actual cast, no private handle disclosure");
                check(CursedAreaNetworkSmoke.item(hf,"WandOfFireblast").getInt("wandCharges")==charge-1,
                        "exactly one charge in the committed native cast frame");
                int bit=fire?2:"Confusion".equals(type)?2097152:"Toxic".equals(type)?4:8,seedCell=fire?grass:c;
                check(hazard(hf,seedCell,bit)&&hazard(pf,seedCell,bit),"both recipients see original seeded hazard type");
                if(!ff)check(player(hf,1-seat).getInt("hp")==1000&&!effect(player(hf,1-seat),type),"initial peer safety");
                long started=hf.getLong("revision");JsonValue result=null;
                for(int i=0;i<18;i++){
                    await(()->stable(a,b),a,b);
                    result=affectedFrame(h,p,seat,enemy,witness,started,type,ff,grass);
                    if(result!=null)break;
                    int due=a.f().getInt("dueSlot");Remote next=due==0?a:b;
                    int who=player(next.f(),due).getInt("id");long before=next.f().getLong("revision");
                    long wait=next.client.submit(Kind.WAIT,-1,0);
                    await(()->next.ack(wait,true)&&next.event(who,"WAIT",before)!=null,a,b);
                }
                check(result!=null,"actual native scheduled diffusion or burning never reached expected shared effect");
                if(fire||"Toxic".equals(type)){
                    int first=CursedAreaNetworkSmoke.entity(result,enemy).getInt("hp"),second=CursedAreaNetworkSmoke.entity(result,witness).getInt("hp");
                    check(player(result,seat).get("runCombat").getLong("dealt")==2000-first-second
                            &&player(result,1-seat).get("runCombat").getLong("dealt")==0,"wire reports exact owner-only toxic/fire output");
                }
                await(()->stable(a,b),a,b);
                int hp=player(h.f(),seat).getInt("hp"),pHp=player(p.f(),1-seat).getInt("hp");
                h.close();await(()->p.f().getBoolean("paused"),p);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    Remote x=seat==0?back:p,y=seat==0?p:back;
                    await(()->stable(x,y),x,y);
                    check(player(back.f(),seat).getInt("hp")==hp&&player(back.f(),1-seat).getInt("hp")==pHp
                        &&StaffImbueNetworkSmoke.item(back,"WandOfFireblast").getBoolean("cursed"),
                        "actual HP, owner and cloud outcome remain synchronized on reconnect");
                }
            }
            }catch(Throwable t){t.printStackTrace(System.err);throw t;}
            finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
            System.out.println("PASS actual native curse cloud TCP "+scenario+" seat "+seat);
        }
    }

    public static final class CursedSummonNetworkSmoke{
        static java.util.Map<Integer,JsonValue> novel(JsonValue f,java.util.Set<Integer> before){
            java.util.Map<Integer,JsonValue> result=new java.util.HashMap<>();
            for(JsonValue e:f.get("entities"))if(!before.contains(e.getInt("id")))result.put(e.getInt("id"),e);
            return result;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String scenario=args[1];
            boolean summon=scenario.startsWith("Summon"),mimic=scenario.endsWith("Mimic");
            int count=summon?Integer.parseInt(scenario.substring("Summon".length())):1;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-cursed-summons-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedSummonSmoke.Fixture f=
                            new com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedSummonSmoke.Fixture(r,seat,scenario);
                        com.watabou.utils.Random.pushGenerator(f.seed);
                        try{ready.countDown();server.serve(r);}finally{com.watabou.utils.Random.popGenerator();}
                        if(!summon)check(Actor.findById(f.enemy.id())==null,"actual transformed enemy no longer exists at authority");
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"cursed-summons-authority");
            authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"authority fixture ready");
                if(failure.get()!=null)throw new AssertionError("authority fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    JsonValue row=StaffImbueNetworkSmoke.item(h,"WandOfFireblast");
                    int id=row.getInt("handle"),charge=row.getInt("wandCharges"),c=player(h.f(),seat).getInt("cell")+1,enemy=-1;
                    java.util.Set<Integer> before=new java.util.HashSet<>();
                    for(Remote r:new Remote[]{a,b})for(JsonValue e:r.f().get("entities")){
                        before.add(e.getInt("id"));
                        if(e.getBoolean("hostile")&&e.getInt("cell")==c)enemy=e.getInt("id");
                    }
                    check(charge==3&&row.getBoolean("cursed")&&enemy>0&&StaffImbueNetworkSmoke.item(p,"WandOfFireblast")==null,
                        "actual private cursed wand and original hostile actor");
                    long denied=h.client.submit(Kind.ZAP_WAND,id,player(h.f(),1-seat).getInt("cell"));
                    await(()->h.rejected(denied),a,b);
                    int expH=h.f().getInt("selfExp"),expP=p.f().getInt("selfExp");
                    long rev=h.f().getLong("revision");int actor=player(h.f(),seat).getInt("id");
                    long seq=h.client.submit(Kind.ZAP_WAND,id,c);
                    await(()->CursedAreaNetworkSmoke.actionFrame(h,actor,rev)!=null&&CursedAreaNetworkSmoke.actionFrame(p,actor,rev)!=null,a,b);
                    JsonValue hf=CursedAreaNetworkSmoke.actionFrame(h,actor,rev),pf=CursedAreaNetworkSmoke.actionFrame(p,actor,rev);
                    JsonValue he=hf.get("event"),pe=pf.get("event");
                    check(he.getLong("actionId")==pe.getLong("actionId")&&he.getLong("inputSequence")==seq&&pe.getLong("inputSequence")==-1
                        &&he.getInt("targetId")==-1&&pe.getInt("targetId")==-1,"same native cast; private handle and input hidden");
                    check(CursedAreaNetworkSmoke.item(hf,"WandOfFireblast").getInt("wandCharges")==charge-1,
                        "native physical exactly one charge");
                    java.util.Map<Integer,JsonValue> hNew=novel(hf,before),pNew=novel(pf,before);
                    check(hNew.size()==count&&hNew.keySet().equals(pNew.keySet()),"same actual native actors on both views");
                    for(int newId:hNew.keySet()){
                        JsonValue x=hNew.get(newId),y=pNew.get(newId);CursedAreaNetworkSmoke.same(x,y);
                        check(x.getString("type").equals(y.getString("type"))&&Math.abs(x.getFloat("nextTime")-y.getFloat("nextTime"))<0.001f,
                            "actual same spawned actor type and scheduler deadline");
                        float delay=x.getFloat("nextTime")-hf.getFloat("time");
                        if(summon)check(x.getBoolean("hostile")&&x.getInt("summonOwnerSlot")==-1&&Math.abs(delay-2f)<0.001f,
                            "original hostile from actual rotation, native two-turn delay");
                        else check(!x.getBoolean("hostile")&&"SheepSprite".equals(x.getString("spriteType"))&&x.getInt("cell")==c
                                &&delay>=8f&&delay<12f,"native neutral replacement and original randomized lifetime");
                    }
                    check((CursedAreaNetworkSmoke.entity(hf,enemy)!=null)==summon&&(CursedAreaNetworkSmoke.entity(pf,enemy)!=null)==summon,
                        "actual original enemy presence or native removal synchronized");
                    if(summon||mimic)check(hf.getInt("selfExp")==expH&&pf.getInt("selfExp")==expP,"no synthetic XP");
                    else check(hf.getInt("selfExp")-expH>0&&hf.getInt("selfExp")-expH==pf.getInt("selfExp")-expP,
                        "ordinary native destroy grants equal live progression once");
                    if(mimic){
                        JsonValue x=CursedExplosionNetworkSmoke.heap(hf,c),y=CursedExplosionNetworkSmoke.heap(pf,c);
                        // Native heap UI exposes only the top physical object
                        // plus the shared gold entry, not buried item types.
                        check(x!=null&&y!=null&&x.getInt("goldQuantity")==31&&y.getInt("goldQuantity")==31
                            &&x.getInt("goldHandle")>0&&x.getInt("goldHandle")==y.getInt("goldHandle")
                            &&x.getInt("itemQuantity")==y.getInt("itemQuantity")
                            &&(x.getInt("itemQuantity")==1||x.getInt("itemQuantity")==31),"same exact native shared gold and top heap without hidden treasure disclosure");
                    }
                    await(()->stable(a,b),a,b);
                    int hpSelf=player(h.f(),seat).getInt("hp"),hpPeer=player(h.f(),1-seat).getInt("hp");
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        Remote x=seat==0?back:p,y=seat==0?p:back;
                        await(()->stable(x,y),x,y);
                        check(player(back.f(),seat).getInt("hp")==hpSelf&&player(back.f(),1-seat).getInt("hp")==hpPeer
                            &&StaffImbueNetworkSmoke.item(back,"WandOfFireblast").getBoolean("cursed"),
                            "actual native outcomes and owner retained on reconnect");
                    }
                }
            }catch(Throwable t){t.printStackTrace(System.err);throw t;}
            finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
            System.out.println("PASS actual native cursed summons TCP "+scenario+" seat "+seat);
        }
    }

    public static final class CursedConeNetworkSmoke{
        static void trace(JsonValue f){
            JsonValue t=f.get("event").get("castTrace");String fov=f.getString("renderFov");
            check(t.size>2,"real native cone edges transmitted, not target-only trajectory");
            for(JsonValue cell:t)check(fov.charAt(cell.asInt())=='1',"no hidden cone geometry disclosed");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String scenario=args[1];int element=Integer.parseInt(scenario.substring(0,1));
            String status=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedConeSmoke.STATUS[element];
            boolean ff=scenario.endsWith("FF");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-cursed-cone-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedConeSmoke.Fixture f=
                            new com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedConeSmoke.Fixture(r,seat,scenario);
                        com.watabou.utils.Random.pushGenerator(f.seed);
                        try{ready.countDown();server.serve(r);}finally{com.watabou.utils.Random.popGenerator();}
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"cursed-cone-authority");
            authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"authority fixture ready");
                if(failure.get()!=null)throw new AssertionError("authority fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    JsonValue row=StaffImbueNetworkSmoke.item(h,"WandOfFireblast");
                    int id=row.getInt("handle"),charge=row.getInt("wandCharges"),c=player(h.f(),seat).getInt("cell")+1,enemy=-1;
                    for(JsonValue e:h.f().get("entities"))if(e.getBoolean("hostile")&&e.getInt("cell")==c-(ff?3:0))enemy=e.getInt("id");
                    check(charge==3&&row.getBoolean("cursed")&&enemy>0&&StaffImbueNetworkSmoke.item(p,"WandOfFireblast")==null,"real private physical wand and target");
                    long denied=h.client.submit(Kind.ZAP_WAND,id,player(h.f(),1-seat).getInt("cell"));
                    await(()->h.rejected(denied),a,b);
                    if(ff){
                        long vote=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(vote,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"one vote insufficient");
                        long consent=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                        await(()->p.ack(consent,true)&&a.f().getBoolean("friendlyFire")&&b.f().getBoolean("friendlyFire"),a,b);
                    }
                    long rev=h.f().getLong("revision");int actor=player(h.f(),seat).getInt("id");
                    long seq=h.client.submit(Kind.ZAP_WAND,id,c);
                    await(()->CursedAreaNetworkSmoke.actionFrame(h,actor,rev)!=null&&CursedAreaNetworkSmoke.actionFrame(p,actor,rev)!=null,a,b);
                    JsonValue hf=CursedAreaNetworkSmoke.actionFrame(h,actor,rev),pf=CursedAreaNetworkSmoke.actionFrame(p,actor,rev);
                    JsonValue he=hf.get("event"),pe=pf.get("event");
                    check(he.getLong("actionId")==pe.getLong("actionId")&&he.getLong("inputSequence")==seq&&pe.getLong("inputSequence")==-1
                        &&he.getInt("targetId")==-1&&pe.getInt("targetId")==-1,"one common native curse action; sequences and item handle not disclosed");
                    check(CursedAreaNetworkSmoke.item(hf,"WandOfFireblast").getInt("wandCharges")==charge-1,"one physical charge in native committed action");
                    JsonValue first=CursedAreaNetworkSmoke.entity(hf,enemy),second=CursedAreaNetworkSmoke.entity(pf,enemy),
                        own=player(hf,seat),peer=player(hf,1-seat),victim=ff?peer:first,spared=ff?first:peer;
                    check(first!=null&&second!=null,"actual native enemy in both personal views");
                    CursedAreaNetworkSmoke.same(first,second);CursedAreaNetworkSmoke.same(own,player(pf,seat));
                    CursedAreaNetworkSmoke.same(peer,player(pf,1-seat));
                    check(victim.getInt("hp")<1000&&spared.getInt("hp")==1000&&own.getInt("hp")==1000
                        &&CursedAreaNetworkSmoke.buff(victim,status)&&!CursedAreaNetworkSmoke.buff(spared,status)
                        &&CursedAreaNetworkSmoke.buff(ff?player(pf,1-seat):second,status),
                            "one native element damage and its exact status; default peer protection or real consented PvP");
                    check(own.get("runCombat").getLong("dealt")== (ff?0:1000-victim.getInt("hp"))
                        &&peer.get("runCombat").getLong("dealt")==0,"correct private owner-only PvE output on both views");
                    trace(hf);trace(pf);
                    await(()->stable(a,b),a,b);
                    int ownHp=player(h.f(),seat).getInt("hp"),peerHp=player(h.f(),1-seat).getInt("hp");
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        Remote x=seat==0?back:p,y=seat==0?p:back;
                        await(()->stable(x,y),x,y);
                        check(player(back.f(),seat).getInt("hp")==ownHp&&player(back.f(),1-seat).getInt("hp")==peerHp
                                &&StaffImbueNetworkSmoke.item(back,"WandOfFireblast").getBoolean("cursed"),"reconnect exact native result and physical owner");
                    }
                }
            }catch(Throwable t){t.printStackTrace(System.err);throw t;}
            finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
            System.out.println("PASS actual native cursed cone TCP "+scenario+" seat "+seat);
        }
    }

    public static final class CursedGrowthNetworkSmoke{
        static java.util.Map<Integer,Integer> sheep(JsonValue f){
            java.util.Map<Integer,Integer> result=new java.util.HashMap<>();
            for(JsonValue e:f.get("entities"))if("Sheep".equals(e.getString("type"))){
                check(!e.getBoolean("hostile")&&"NEUTRAL".equals(e.getString("alignment"))&&"SheepSprite".equals(e.getString("spriteType"))
                        &&e.getInt("summonOwnerSlot")==-1,"native neutral sheep projected, not controllable or hostile actor");
                result.put(e.getInt("id"),e.getInt("cell"));
            }
            return result;
        }
        static JsonValue growthFrame(Remote h,Remote p,int seat,int enemy,int grass,long after,boolean ff){
            for(JsonValue hf:h.packets)if("frame".equals(hf.getString("type"))&&hf.getLong("revision")>after){
                JsonValue pf=CursedCloudNetworkSmoke.sameRevision(p,hf.getLong("revision"));if(pf==null)continue;
                JsonValue own=player(hf,seat),peer=player(hf,1-seat);
                CursedAreaNetworkSmoke.same(own,player(pf,seat));CursedAreaNetworkSmoke.same(peer,player(pf,1-seat));
                if(!ff)check(!CursedAreaNetworkSmoke.buff(peer,"Roots"),"protected peer never rooted by proved caster");
                if(hf.get("terrain").getInt(grass)!=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.GRASS)continue;
                JsonValue e1=CursedAreaNetworkSmoke.entity(hf,enemy),e2=CursedAreaNetworkSmoke.entity(pf,enemy);
                if(e1==null||e2==null)continue;
                if(CursedAreaNetworkSmoke.buff(own,"Roots")&&CursedAreaNetworkSmoke.buff(e1,"Roots")
                        &&CursedAreaNetworkSmoke.buff(peer,"Roots")==ff){
                    check(pf.get("terrain").getInt(grass)==hf.get("terrain").getInt(grass)
                        &&CursedAreaNetworkSmoke.buff(player(pf,seat),"Roots")&&CursedAreaNetworkSmoke.buff(e2,"Roots")
                        &&CursedAreaNetworkSmoke.buff(player(pf,1-seat),"Roots")==ff,"same real shared growth/roots on both views");
                    return hf;
                }
            }
            return null;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String scenario=args[1];
            boolean flock="SummonSheep".equals(scenario),ff=scenario.endsWith("FF");
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-cursed-growth-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedGrowthSmoke.Fixture f=
                            new com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedGrowthSmoke.Fixture(r,seat,scenario);
                        com.watabou.utils.Random.pushGenerator(f.seed);
                        try{ready.countDown();server.serve(r);}finally{com.watabou.utils.Random.popGenerator();}
                        if(flock)check(com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedGrowthSmoke.sheep(r).isEmpty(),
                            "native sheep actually expired at authority, not merely out of FOV");
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"cursed-growth-authority");
            authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"authority fixture ready");
                if(failure.get()!=null)throw new AssertionError("authority fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    JsonValue row=StaffImbueNetworkSmoke.item(h,"WandOfFireblast");
                    int id=row.getInt("handle"),charge=row.getInt("wandCharges"),c=player(h.f(),seat).getInt("cell")+1,grass=c+1,enemy=-1;
                    for(JsonValue e:h.f().get("entities"))if(e.getBoolean("hostile")&&e.getInt("cell")==c)enemy=e.getInt("id");
                    check(charge==3&&row.getBoolean("cursed")&&enemy>0&&StaffImbueNetworkSmoke.item(p,"WandOfFireblast")==null,
                            "private physical curse and actual visible victim");
                    long denied=h.client.submit(Kind.ZAP_WAND,id,player(h.f(),1-seat).getInt("cell"));
                    await(()->h.rejected(denied),a,b);
                    if(ff){
                        long vote=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(vote,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"single consent insufficient");
                        long consent=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                        await(()->p.ack(consent,true)&&a.f().getBoolean("friendlyFire")&&b.f().getBoolean("friendlyFire"),a,b);
                    }
                    long rev=h.f().getLong("revision");int actor=player(h.f(),seat).getInt("id");
                    long seq=h.client.submit(Kind.ZAP_WAND,id,c);
                    await(()->CursedAreaNetworkSmoke.actionFrame(h,actor,rev)!=null&&CursedAreaNetworkSmoke.actionFrame(p,actor,rev)!=null,a,b);
                    JsonValue hf=CursedAreaNetworkSmoke.actionFrame(h,actor,rev),pf=CursedAreaNetworkSmoke.actionFrame(p,actor,rev);
                    JsonValue he=hf.get("event"),pe=pf.get("event");
                    check(he.getLong("actionId")==pe.getLong("actionId")&&he.getLong("inputSequence")==seq&&pe.getLong("inputSequence")==-1
                        &&he.getInt("targetId")==-1&&pe.getInt("targetId")==-1,"one common native action; physical handle and peer input sequence private");
                    check(CursedAreaNetworkSmoke.item(hf,"WandOfFireblast").getInt("wandCharges")==charge-1,
                        "one physical charge on committed action");
                    if(flock){
                        check(sheep(hf).size()==22&&sheep(hf).equals(sheep(pf)),"both seats see full same native flock in open geometry");
                    }else{
                        check(hf.get("terrain").getInt(grass)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY
                            &&!CursedAreaNetworkSmoke.buff(player(hf,seat),"Roots"),"no premature growth or rooting before real scheduled blob tick");
                    }
                    long started=hf.getLong("revision");boolean reached=false;
                    for(int i=0;i<30;i++){
                        await(()->stable(a,b),a,b);
                        if(flock? sheep(a.f()).isEmpty()&&sheep(b.f()).isEmpty():growthFrame(h,p,seat,enemy,grass,started,ff)!=null){
                            reached=true;break;
                        }
                        int due=a.f().getInt("dueSlot");Remote n=due==0?a:b;
                        int who=player(n.f(),due).getInt("id");long before=n.f().getLong("revision");
                        long wait=n.client.submit(Kind.WAIT,-1,0);
                        await(()->n.ack(wait,true)&&n.event(who,"WAIT",before)!=null,a,b);
                    }
                    check(reached,"actual native expiry or growth never reached committed shared outcome");
                    int terrain=h.f().get("terrain").getInt(grass);
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        Remote x=seat==0?back:p,y=seat==0?p:back;
                        await(()->stable(x,y),x,y);
                        check(StaffImbueNetworkSmoke.item(back,"WandOfFireblast").getBoolean("cursed")
                            &&(flock?sheep(back.f()).isEmpty():back.f().get("terrain").getInt(grass)==terrain),
                            "native physical ownership and expired flock/shared terrain survive reconnect");
                    }
                }
            }catch(Throwable t){t.printStackTrace(System.err);throw t;}
            finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
            System.out.println("PASS actual native cursed growth TCP "+scenario+" seat "+seat);
        }
    }

    public static final class CursedExplosionNetworkSmoke{
        static JsonValue heap(JsonValue f,int cell){
            for(JsonValue h:f.get("heaps"))if(h.getInt("cell")==cell)return h;
            return null;
        }
        static void terrain(JsonValue frame,int c,int width){
            check(frame.get("terrain").getInt(c+width)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMBERS
                    &&heap(frame,c+1)==null&&"HEAP".equals(heap(frame,c+width+1).getString("type"))
                    &&heap(frame,c-width+1).getInt("itemQuantity")==1,
                    "same native blast terrain/actual heaps");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String scenario=args[1];
            boolean ff=scenario.endsWith("FF"),armored="ArmorFF".equals(scenario);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-cursed-bomb-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedExplosionSmoke.Fixture f=
                            new com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedExplosionSmoke.Fixture(r,seat,scenario);
                        com.watabou.utils.Random.pushGenerator(f.seed);
                        try{ready.countDown();server.serve(r);}finally{com.watabou.utils.Random.popGenerator();}
                        f.effects();
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"cursed-bomb-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"authority fixture ready");
                if(failure.get()!=null)throw new AssertionError("authority fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    JsonValue row=StaffImbueNetworkSmoke.item(h,"WandOfFireblast");
                    check(row.getBoolean("cursed")&&row.getBoolean("zapAllowed")&&StaffImbueNetworkSmoke.item(p,"WandOfFireblast")==null,
                            "private known cursed physical wand");
                    int id=row.getInt("handle"),charge=row.getInt("wandCharges"),c=player(h.f(),seat).getInt("cell")+1,width=h.f().getInt("width"),
                        enemy=-1,witness=-1,outside=-1;
                    for(JsonValue e:h.f().get("entities"))if(e.getBoolean("hostile")){
                        if(e.getInt("cell")==c)enemy=e.getInt("id");if(e.getInt("cell")==c+width)witness=e.getInt("id");if(e.getInt("cell")==c+2)outside=e.getInt("id");
                    }
                    check(enemy>0&&witness>0&&outside>0&&charge==3&&heap(h.f(),c+1)!=null
                            &&"CHEST".equals(heap(h.f(),c+width+1).getString("type")),"real visible targets and physical pre-blast heaps");
                    long denied=h.client.submit(Kind.ZAP_WAND,id,player(h.f(),1-seat).getInt("cell"));
                    await(()->h.rejected(denied),a,b);
                    if(ff){
                        long first=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(first,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"one vote insufficient");
                        long consent=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                        await(()->p.ack(consent,true)&&a.f().getBoolean("friendlyFire")&&b.f().getBoolean("friendlyFire"),a,b);
                    }
                    int actor=player(h.f(),seat).getInt("id");long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.ZAP_WAND,id,c);
                    await(()->CursedAreaNetworkSmoke.actionFrame(h,actor,rev)!=null&&CursedAreaNetworkSmoke.actionFrame(p,actor,rev)!=null,a,b);
                    JsonValue hf=CursedAreaNetworkSmoke.actionFrame(h,actor,rev),pf=CursedAreaNetworkSmoke.actionFrame(p,actor,rev),he=hf.get("event"),pe=pf.get("event");
                    check(hf.getLong("revision")==pf.getLong("revision")&&he.getLong("actionId")==pe.getLong("actionId")&&he.getLong("inputSequence")==seq
                            &&pe.getLong("inputSequence")==-1&&he.getInt("targetId")==-1&&pe.getInt("targetId")==-1,
                            "same native committed cast without private handle disclosure");
                    check(CursedAreaNetworkSmoke.item(hf,"WandOfFireblast").getInt("wandCharges")==charge-1
                            &&CursedAreaNetworkSmoke.item(pf,"WandOfFireblast")==null,"exact one private charge, not disclosed to peer");
                    int own=player(hf,seat).getInt("hp"),peer=player(hf,1-seat).getInt("hp");
                    CursedAreaNetworkSmoke.same(player(hf,seat),player(pf,seat));CursedAreaNetworkSmoke.same(player(hf,1-seat),player(pf,1-seat));
                    int first=CursedAreaNetworkSmoke.entity(hf,enemy).getInt("hp"),second=CursedAreaNetworkSmoke.entity(hf,witness).getInt("hp");
                    for(int n:new int[]{enemy,witness,outside})CursedAreaNetworkSmoke.same(CursedAreaNetworkSmoke.entity(hf,n),CursedAreaNetworkSmoke.entity(pf,n));
                    check(own<1000&&(peer<1000)==(ff&&!armored)&&first<1000&&second<1000&&CursedAreaNetworkSmoke.entity(hf,outside).getInt("hp")==1000,
                            "actual self/hostile blast damage range and both settings of friendly damage with armor DR");
                    check(player(hf,seat).get("runCombat").getLong("dealt")==2000-first-second
                            &&player(hf,1-seat).get("runCombat").getLong("dealt")==0,"exact owner-only PvE output");
                    terrain(hf,c,width);terrain(pf,c,width);
                    await(()->stable(a,b),a,b);
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        Remote x=seat==0?back:p,y=seat==0?p:back;
                        await(()->stable(x,y),x,y);terrain(back.f(),c,width);
                        check(player(back.f(),seat).getInt("hp")==own&&player(back.f(),1-seat).getInt("hp")==peer
                                &&StaffImbueNetworkSmoke.item(back,"WandOfFireblast").getBoolean("cursed"),
                                "same physical state on reconnect");
                    }
                }
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
            System.out.println("PASS native cursed Explosion TCP "+scenario+" seat "+seat);
        }
    }

    public static final class BombFuseNetworkSmoke{
        static JsonValue actionFrame(Remote r,int actor,long after,String kind){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")>after){
                JsonValue e=f.get("event");
                if(e.getInt("actorId")==actor&&kind.equals(e.getString("kind",""))&&"HERO".equals(e.getString("type")))return f;
            }
            return null;
        }
        static boolean warning(JsonValue frame,int c){return CursedCloudNetworkSmoke.hazard(frame,c,1024);}
        static JsonValue matching(Remote remote,long rev){return CursedCloudNetworkSmoke.sameRevision(remote,rev);}
        static void settle(Remote h,Remote p,int seat,String scenario,int c,int target,int enemy,int witness,float deadline)throws Exception{
            boolean ff="ExplosionFF".equals(scenario),defuse="Defuse".equals(scenario),late="LateUnsafe".equals(scenario);
            Remote a=seat==0?h:p,b=seat==0?p:h;
            if(defuse||late){
                CoopFreerunnerNetworkSmoke.due(a,b,1-seat);
                int actor=player(p.f(),1-seat).getInt("id");long rev=p.f().getLong("revision");
                if(defuse){
                    JsonValue heap=CursedExplosionNetworkSmoke.heap(p.f(),target);
                    check(heap!=null&&heap.getInt("itemQuantity")==1&&(heap.getInt("pickupSlotMask")&(1<<(1-seat)))!=0,
                            "actual recipient can pick up and defuse native ground item");
                    long seq=p.client.submit(Kind.PICKUP_ITEM,heap.getInt("itemHandle"),0);
                    await(()->p.ack(seq,true)&&actionFrame(p,actor,rev,"PICKUP_ITEM")!=null&&actionFrame(h,actor,rev,"PICKUP_ITEM")!=null,a,b);
                    JsonValue hp=actionFrame(p,actor,rev,"PICKUP_ITEM"),hh=actionFrame(h,actor,rev,"PICKUP_ITEM");
                    check(CursedAreaNetworkSmoke.item(hp,"Bomb").getInt("quantity")==2&&!warning(hp,target)&&!warning(hh,target)
                            &&CursedExplosionNetworkSmoke.heap(hp,target)==null,"real teammate pickup extinguishes and transfers exact one unit on both frames");
                }else{
                    JsonValue potion=StaffImbueNetworkSmoke.item(p,"PotionOfHealing");
                    long seq=p.client.submit(Kind.DROP_ITEM,potion.getInt("handle"),1);
                    await(()->p.ack(seq,true)&&actionFrame(p,actor,rev,"DROP_ITEM")!=null&&actionFrame(h,actor,rev,"DROP_ITEM")!=null,a,b);
                    check(warning(actionFrame(p,actor,rev,"DROP_ITEM"),target),"late real drop does not prematurely resolve bomb");
                }
            }
            JsonValue hit=null;
            for(int turn=0;turn<12;turn++){
                await(()->stable(a,b),a,b);
                for(JsonValue frame:h.packets)if("frame".equals(frame.getString("type"))&&frame.getFloat("time")>=deadline-.0001f){
                    JsonValue other=matching(p,frame.getLong("revision"));if(other==null)continue;
                    JsonValue e=CursedAreaNetworkSmoke.entity(frame,enemy),w=CursedAreaNetworkSmoke.entity(frame,witness);
                    if(e==null||w==null)continue;
                    CursedAreaNetworkSmoke.same(e,CursedAreaNetworkSmoke.entity(other,enemy));CursedAreaNetworkSmoke.same(w,CursedAreaNetworkSmoke.entity(other,witness));
                    CursedAreaNetworkSmoke.same(player(frame,seat),player(other,seat));CursedAreaNetworkSmoke.same(player(frame,1-seat),player(other,1-seat));
                    if(warning(frame,target)||warning(other,target))continue;
                    if(defuse||late){
                        check(e.getInt("hp")==1000&&w.getInt("hp")==1000&&player(frame,seat).getInt("hp")==1000
                                &&player(frame,1-seat).getInt("hp")==1000,"no blast after actual pickup/late volatile drop");
                        hit=frame;break;
                    }else if(e.getInt("hp")<1000&&w.getInt("hp")<1000){
                        check(Math.abs(frame.getFloat("time")-deadline)<.0001f,"fuse detonates exactly at its native two-unit deadline");
                        check(player(frame,seat).getInt("hp")<1000&&(player(frame,1-seat).getInt("hp")<1000)==ff
                                &&player(frame,seat).get("runCombat").getLong("dealt")==2000-e.getInt("hp")-w.getInt("hp")
                                &&player(frame,1-seat).get("runCombat").getLong("dealt")==0,"actual timely blast owner and mutual friendly damage");
                        check(frame.get("terrain").getInt(c+frame.getInt("width"))==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMBERS
                                &&CursedExplosionNetworkSmoke.heap(frame,c)==null&&CursedExplosionNetworkSmoke.heap(frame,c+1)==null
                                &&CursedExplosionNetworkSmoke.heap(other,c)==null&&CursedExplosionNetworkSmoke.heap(other,c+1)==null,"both clients share native burned terrain and ground-unit consumption");
                        hit=frame;break;
                    }
                }
                if(hit!=null)break;
                JsonValue current=h.f();
                if(current.getFloat("time")<deadline-.0001f)
                    check(CursedAreaNetworkSmoke.entity(current,enemy).getInt("hp")==1000,"no early native blast");
                int due=a.f().getInt("dueSlot");Remote next=due==0?a:b;
                int who=player(next.f(),due).getInt("id");long before=next.f().getLong("revision");
                long wait=next.client.submit(Kind.WAIT,-1,0);
                await(()->next.ack(wait,true)&&next.event(who,"WAIT",before)!=null,a,b);
            }
            check(hit!=null,"native fuse completion not reached on both TCP clients");
            if(late){
                JsonValue bomb=CursedExplosionNetworkSmoke.heap(hit,target);
                check(bomb!=null&&bomb.getInt("itemQuantity")==1&&!bomb.getBoolean("bombLit")&&CursedExplosionNetworkSmoke.heap(hit,c+1)!=null,
                        "late unexamined blast callback extinguishes without deletion/chain");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String scenario=args[1];
            boolean ff="ExplosionFF".equals(scenario),defuse="Defuse".equals(scenario),late="LateUnsafe".equals(scenario);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-bomb-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.BombFuseSmoke.Fixture f=
                            new com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.BombFuseSmoke.Fixture(r,seat,scenario);
                        ready.countDown();server.serve(r);
                        check(f.stack.quantity()==1&&f.foreign.quantity()==(defuse?2:1),"one actual source item spent and correct receiving stack");
                        check((f.enemy.HP<1000)==(!defuse&&!late),"actual authority result");
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"native-bomb-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"authority fixture ready");
                if(failure.get()!=null)throw new AssertionError("authority fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    JsonValue row=StaffImbueNetworkSmoke.item(h,"Bomb"),foreign=StaffImbueNetworkSmoke.item(p,"Bomb");
                    check(row.getBoolean("bombThrowAllowed")&&foreign.getBoolean("bombThrowAllowed")&&row.getInt("quantity")==2&&foreign.getInt("quantity")==1,
                            "both private physical native bomb stacks and action offers");
                    int id=row.getInt("handle"),c=player(h.f(),seat).getInt("cell")+1,width=h.f().getInt("width"),
                        target=defuse?player(h.f(),1-seat).getInt("cell"):c,enemy=-1,witness=-1;
                    for(JsonValue e:h.f().get("entities"))if(e.getBoolean("hostile")){
                        if(e.getInt("cell")==c)enemy=e.getInt("id");if(e.getInt("cell")==c+width)witness=e.getInt("id");
                    }
                    check(enemy>0&&witness>0&&id!=foreign.getInt("handle"),"actual visible targets and different private handles");
                    long denied=h.client.submit(Kind.THROW_BOMB,foreign.getInt("handle"),target);await(()->h.rejected(denied),a,b);
                    if(ff){
                        long vote=h.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);await(()->h.ack(vote,true),a,b);
                        check(!h.f().getBoolean("friendlyFire"),"one vote insufficient");
                        long consent=p.client.submit(Kind.FRIENDLY_FIRE_ON,-1,0);
                        await(()->p.ack(consent,true)&&a.f().getBoolean("friendlyFire")&&b.f().getBoolean("friendlyFire"),a,b);
                    }
                    int actor=player(h.f(),seat).getInt("id");long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.THROW_BOMB,id,target);
                    await(()->actionFrame(h,actor,rev,"THROW_BOMB")!=null&&actionFrame(p,actor,rev,"THROW_BOMB")!=null,a,b);
                    JsonValue hf=actionFrame(h,actor,rev,"THROW_BOMB"),pf=actionFrame(p,actor,rev,"THROW_BOMB"),he=hf.get("event"),pe=pf.get("event");
                    check(hf.getLong("revision")==pf.getLong("revision")&&he.getLong("actionId")==pe.getLong("actionId")&&he.getLong("inputSequence")==seq
                            &&pe.getLong("inputSequence")==-1&&he.getInt("targetId")==-1&&pe.getInt("targetId")==-1
                            &&he.getInt("targetCell")==target&&pe.getInt("targetCell")==target&&he.get("castTrace").size>=2,
                            "shared native physical throw visual receipt, not the private item handle");
                    check(CursedAreaNetworkSmoke.item(hf,"Bomb").getInt("quantity")==1&&CursedAreaNetworkSmoke.item(pf,"Bomb").getInt("quantity")==1
                            &&CursedExplosionNetworkSmoke.heap(hf,target).getInt("itemQuantity")==1&&CursedExplosionNetworkSmoke.heap(pf,target).getInt("itemQuantity")==1
                            &&CursedExplosionNetworkSmoke.heap(hf,target).getBoolean("bombLit")&&CursedExplosionNetworkSmoke.heap(pf,target).getBoolean("bombLit")
                            &&CursedAreaNetworkSmoke.entity(hf,enemy).getInt("hp")==1000&&CursedAreaNetworkSmoke.entity(pf,enemy).getInt("hp")==1000
                            &&warning(hf,target)&&warning(pf,target),"actual one lit ground unit and visible timed hazard, no immediate damage");
                    float deadline=hf.getFloat("time")+2f;
                    await(()->stable(a,b),a,b);h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote restored=new Remote(server.port(),seat,seat==0?t0:t1)){
                        Remote x=seat==0?restored:p,y=seat==0?p:restored;
                        await(()->stable(x,y),x,y);
                        check(warning(restored.f(),target)&&warning(p.f(),target)&&restored.f().getFloat("time")<deadline
                                &&StaffImbueNetworkSmoke.item(restored,"Bomb").getInt("quantity")==1,"reconnect preserves pending ground fuse and stack; disconnect cannot jump clock");
                        settle(restored,p,seat,scenario,c,target,enemy,witness,deadline);
                    }
                }
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
            System.out.println("PASS actual normal physical fuse TCP "+scenario+" seat "+seat);
        }
    }

    /** Actual attack and its two recipient projections, not a direct proc invocation. */
    public static final class BattlemageAttributionNetworkSmoke {
        static long output(JsonValue f,int slot){return player(f,slot).get("runCombat").getLong("dealt");}
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String type=args[1];
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-staff-owner-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.MAGE,HeroClass.MAGE)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.BattlemageSmoke.attributionFixture(r,seat,type);
                        server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
            },"staff-attribution-authority");authority.start();
            try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                Remote owner=seat==0?a:b,peer=seat==0?b:a;
                CoopFreerunnerNetworkSmoke.due(a,b,seat);
                JsonValue initial=owner.f(),mob=enemy(initial);
                int target=mob.getInt("id"),actor=player(initial,seat).getInt("id"),hp=mob.getInt("hp");
                long ownBefore=output(initial,seat),peerBefore=output(initial,1-seat),rev=initial.getLong("revision");
                float otherTime=player(initial,1-seat).getFloat("nextTime");
                long seq=owner.client.submit(Kind.ATTACK,target,0);
                await(()->FractionalClockNetworkSmoke.receipt(owner,actor,Kind.ATTACK,rev)!=null
                        &&FractionalClockNetworkSmoke.receipt(peer,actor,Kind.ATTACK,rev)!=null,a,b);
                JsonValue f=FractionalClockNetworkSmoke.receipt(owner,actor,Kind.ATTACK,rev);
                JsonValue q=FractionalClockNetworkSmoke.receipt(peer,actor,Kind.ATTACK,rev);
                FractionalClockNetworkSmoke.checkViews(f,q);
                JsonValue after=FractionalClockNetworkSmoke.entity(f,target);
                check(after.getInt("hp")<hp && after.getInt("hp")==FractionalClockNetworkSmoke.entity(q,target).getInt("hp"),
                        "real native proc and melee HP loss replicated");
                check(output(f,seat)-ownBefore==hp-after.getInt("hp")&&output(q,seat)==output(f,seat)
                        &&output(f,1-seat)==peerBefore&&output(q,1-seat)==peerBefore,
                        "real total damage is credited exactly once to the actual attacker, not the primary");
                check(player(f,1-seat).getFloat("nextTime")==otherTime&&f.get("event").getLong("inputSequence")==seq
                        &&q.get("event").getLong("inputSequence")==-1,
                        "same combat action, personal time, private input acknowledgement");
                await(()->stable(a,b),a,b);
                long stored=output(owner.f(),seat);
                owner.close();await(()->peer.f().getBoolean("paused"),peer);
                try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                    await(()->stable(peer,back),peer,back);
                    check(output(back.f(),seat)==output(peer.f(),seat)&&output(back.f(),seat)>=stored
                            &&output(back.f(),1-seat)==peerBefore,"actual combat ledger remains synchronized on reconnect");
                }
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
            System.out.println("PASS native Battlemage proc output/HP/TCP/reconnect "+type+" seat "+seat);
        }
    }


    /** Two sockets using the actual native D10 entitlement, not injected subclasses or ranks. */
    public static final class BattlemageAdmissionNetworkSmoke {
        static JsonValue row(Remote r,int id){
            for(JsonValue entry:r.f().get("talents"))if(entry.getInt("id")==id)return entry;
            return null;
        }
        static boolean contains(JsonValue array,int id){
            for(JsonValue value:array)if(value.asInt()==id)return true;
            return false;
        }
        static void reject(Remote a,Remote b,int seat,Kind kind,int at,int arg)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,seat);
            Remote h=seat==0?a:b;
            long seq=h.client.submit(kind,at,arg);
            await(()->h.rejected(seq)||h.ack(seq,false),a,b);
            await(()->stable(a,b),a,b);
        }
        static void ranks(Remote h,Remote p){
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent[] old=
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.BattlemageAdmissionSmoke.ORIGINAL;
            int[] wanted=com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.BattlemageAdmissionSmoke.RANKS;
            for(int i=0;i<old.length;i++){
                int id=old[i].ordinal()+1;JsonValue actual=row(h,id);
                check(actual!=null&&actual.getInt("rank")==wanted[i]&&actual.getInt("tier")==3&&actual.getBoolean("ported")&&row(p,id)==null,
                        "private exact legal native rank");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-battlemage-admission-tcp-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.BattlemageAdmissionSmoke.start(seat)){
                        com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.BattlemageAdmissionSmoke.prepare(r,seat);
                        ready.countDown();
                        server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);server.close();}
                finally{ready.countDown();}
            },"battlemage-admission-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"native D10 fixture authority ready "+failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;
                    CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    int sub=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.BATTLEMAGE.ordinal()+1;
                    int wrong=com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.BERSERKER.ordinal()+1;
                    check(h.f().getInt("depth")==11&&p.f().getInt("depth")==11&&h.f().getBoolean("masteryUnlocked")
                            &&p.f().getBoolean("masteryUnlocked")&&"NONE".equals(h.f().getString("subclass"))
                            &&contains(h.f().get("availableSubclasses"),sub)&&!contains(p.f().get("availableSubclasses"),sub)
                            &&!contains(h.f().get("availableSubclasses"),wrong),"native actual private class-specific mastery choices");
                    reject(a,b,1-seat,Kind.CHOOSE_SUBCLASS,sub,0);
                    reject(a,b,seat,Kind.CHOOSE_SUBCLASS,wrong,0);
                    StaffTalentNetworkSmoke.commit(a,b,seat,Kind.CHOOSE_SUBCLASS,sub,0);
                    check("BATTLEMAGE".equals(h.f().getString("subclass"))&&"NONE".equals(p.f().getString("subclass"))
                            &&h.f().get("availableSubclasses").size==0,"actual one-time native owner choice");
                    reject(a,b,seat,Kind.CHOOSE_SUBCLASS,sub,0);
                    int budget=h.f().get("talentPoints").getInt(2);
                    check(budget>=8,"native earned tier3 budget fixture");
                    com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent[] old=
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.BattlemageAdmissionSmoke.ORIGINAL;
                    int[] wanted=com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.BattlemageAdmissionSmoke.RANKS;
                    for(int i=0;i<old.length;i++){
                        int id=old[i].ordinal()+1;
                        check(row(h,id)!=null&&row(h,id).getInt("rank")==0&&row(h,id).getBoolean("upgradeAllowed")
                                &&row(p,id)==null,"only owner's original talent offered");
                        reject(a,b,1-seat,Kind.UPGRADE_TALENT,id,0);
                        for(int rank=0;rank<wanted[i];rank++){
                            StaffTalentNetworkSmoke.commit(a,b,seat,Kind.UPGRADE_TALENT,id,rank);
                            check(row(h,id).getInt("rank")==rank+1,"actual authority rank via TCP");
                        }
                        reject(a,b,seat,Kind.UPGRADE_TALENT,id,0);
                    }
                    for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent other:
                            com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.BattlemageAdmissionSmoke.ALTERNATE){
                        int id=other.ordinal()+1;
                        check(row(h,id)==null,"unavailable alternative pool omitted");
                        reject(a,b,seat,Kind.UPGRADE_TALENT,id,0);
                    }
                    check(h.f().get("talentPoints").getInt(2)==budget-8,"actual points debit");
                    ranks(h,p);
                    // New owner executes physical starting staff and later native melee after reconnect.
                    CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    int cell=enemy(h.f()).getInt("cell"),hp=enemy(h.f()).getInt("hp");
                    int charges=staff(h.f()).getInt("wandCharges"),handle=staff(h.f()).getInt("handle");
                    StaffTalentNetworkSmoke.commit(a,b,seat,Kind.ZAP_WAND,handle,cell);
                    check(enemy(h.f()).getInt("hp")<hp&&staff(h.f()).getInt("wandCharges")==charges-1
                            &&player(h.f(),seat).getInt("shield")>0,"real lawful Battlemage full-staff damage, debit and shield");
                    h.close();await(()->p.f().getBoolean("paused"),p);
                    try(Remote back=new Remote(server.port(),seat,seat==0?t0:t1)){
                        Remote x=seat==0?back:p,y=seat==0?p:back;
                        await(()->stable(x,y),x,y);
                        check("BATTLEMAGE".equals(back.f().getString("subclass"))&&"NONE".equals(p.f().getString("subclass"))
                                &&back.f().get("talentPoints").getInt(2)==budget-8,"real selection and points retained on reconnect");
                        ranks(back,p);
                        hp=enemy(back.f()).getInt("hp");
                        StaffTalentNetworkSmoke.commit(x,y,seat,Kind.ATTACK,enemy(back.f()).getInt("id"),0);
                        check(enemy(back.f()).getInt("hp")<hp,"actual native staff melee after reconnect");
                        reject(x,y,seat,Kind.CHOOSE_SUBCLASS,sub,0);
                    }
                }
            }finally{
                server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
            System.out.println("PASS actual TCP lawful Battlemage selection, point debits, own cast/melee and reconnect seat "+seat);
        }
    }

    /** Hard direct target authorization mirrors actual entity projection.
     * Genuine invisible and visible original Rats occupy visible terrain;
     * no synthetic frame, and both authenticated sockets submit real actions. */
    public static final class PrivateDirectTargetSmoke {
        private static JsonValue entity(Remote r,int id){
            for(JsonValue e:r.f().get("entities"))if(e.getInt("id")==id)return e;
            return null;
        }
        private static JsonValue exact(Remote r,int actor,long revision){
            JsonValue event=r.event(actor,"ZAP_WAND",revision);
            check(event!=null,"native committed cast event");
            for(JsonValue packet:r.packets)if("frame".equals(packet.getString("type"))
                    &&packet.get("event").getLong("actionId")==event.getLong("actionId")
                    &&packet.get("event").getString("type").equals("HERO"))return packet;
            throw new AssertionError("missing exact original committed frame");
        }
        private static JsonValue wand(JsonValue frame,String type){
            for(JsonValue i:frame.get("inventory"))if(type.equals(i.getString("knownType","")))return i;
            throw new AssertionError("missing actual owned known wand "+type);
        }
        private static void denied(Remote a,Remote b,Remote h,int target,int handle,String type,int actor)throws Exception{
            long rev=h.f().getLong("revision");int charge=wand(h.f(),type).getInt("wandCharges");
            int due=h.f().getInt("dueSlot");float time=h.f().getFloat("time"),decision=h.f().getFloat("decisionTime");
            long seq=h.client.submit(Kind.ZAP_WAND,handle,target);
            await(()->h.rejected(seq)||h.ack(seq,false)||h.event(actor,"ZAP_WAND",rev)!=null,a,b);
            check(h.rejected(seq)&&h.event(actor,"ZAP_WAND",rev)==null,"unavailable cell genuinely rejected, no accepted native cast");
            await(()->stable(a,b),a,b);
            check(wand(h.f(),type).getInt("wandCharges")==charge&&h.f().getInt("dueSlot")==due
                    &&h.f().getLong("revision")==rev&&h.f().getFloat("time")==time&&h.f().getFloat("decisionTime")==decision,
                    "invisible and empty rejection has no world revision, turn or physical charge");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean hard=Boolean.parseBoolean(args[1]);String mode=args[2];
            boolean cursed="cursed".equals(mode),character="character".equals(mode);
            String type=character?"WandOfTransfusion":cursed?"WandOfFireblast":"WandOfMagicMissile";
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<int[]> proof=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-direct-target-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=hard?CoopGeneratedRun.startVisionDiagnostic(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR):
                        CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                    int center=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedCastSmoke.fixture(r,seat);
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int width=r.floor.width(),hiddenCell=center-width-1,empty=center+width-1;
                    Rat visible=(Rat)Actor.findChar(center);visible.HP=visible.HT=500;
                    check(Actor.findChar(hiddenCell)==null&&Actor.findChar(empty)==null,"actual open fixture neighbors");
                    Rat hidden=new Rat();hidden.pos=hiddenCell;hidden.HT=hidden.HP=500;hidden.state=hidden.PASSIVE;
                    r.floor.mobs.add(hidden);Actor.addDelayed(hidden,100f);
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(hidden,
                            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility.class,120f);
                    Wand w=character?new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfTransfusion():
                            cursed?new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast():
                            new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile();
                    w.level(0);w.cursed=cursed;check(w.collect(h.belongings.backpack),"physical exact test wand");
                    w.identify(false);w.cursedKnown=true;w.curCharges=w.maxCharges;w.partialCharge=0f;
                    r.party.refreshVision();
                    check(hidden.invisible!=0&&Actor.findChar(hiddenCell)==hidden&&h.fieldOfView[hiddenCell]&&p.fieldOfView[hiddenCell]
                            &&h.fieldOfView[empty]&&h.fieldOfView[center]&&p.fieldOfView[center],
                            "actual invisible living rat, empty and actual visible rat all on disclosed terrain");
                    check(!r.party.nativeActorDisclosed(hidden,h.fieldOfView)&&r.party.nativeActorDisclosed(visible,h.fieldOfView),
                            "shared authority projection predicate agrees with native invisibility");
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedAreaSmoke.align(r,h);
                    long seed=cursed?com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedCastSmoke.seed(w,h,center,"Bubbles",-1):0L;
                    if(cursed)com.watabou.utils.Random.pushGenerator(seed);
                    proof.set(new int[]{hiddenCell,hidden.id(),empty,center,visible.id(),w.maxCharges});ready.countDown();
                    try{server.serve(r);}finally{if(cursed)com.watabou.utils.Random.popGenerator();}
                    check(hidden.HP==500&&hidden.pos==hiddenCell&&hidden.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm.class)==null,
                            "actual invisible target never damaged, charmed or moved by forged direct request");
                    if(!cursed){
                        if(character){
                            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm charm=visible.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm.class);
                            check(charm!=null&&charm.object==h.id(),"original visible hostile Transfusion charms for exact native caster");
                        }else check(visible.HP<500,"original visible hostile Magic Missile damage");
                    }
                }
            }catch(Throwable t){failure.set(t);ready.countDown();server.close();}},"private-direct-target-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"native target fixture ready");
                if(failure.get()!=null)throw new AssertionError("native target setup failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;int[] q=proof.get();
                    CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    check(h.f().getBoolean("privateVision")==hard&&h.f().getString("personalFov").charAt(q[0])=='1'
                            &&entity(h,q[1])==null&&entity(p,q[1])==null&&entity(h,q[4])!=null&&entity(p,q[4])!=null,
                            "actual hidden ID not in either frame, visible original target present");
                    JsonValue w=wand(h.f(),type);int id=player(h.f(),seat).getInt("id"),handle=w.getInt("handle"),charge=w.getInt("wandCharges");
                    check(w.getBoolean("zapAllowed")&&w.getBoolean("cursed")==cursed&&charge==q[5]
                            &&w.getString("zapAim").equals(character?"CHARACTER":"ENEMY"),"exact known direct native capability");
                    denied(a,b,h,q[2],handle,type,id);
                    if(hard)denied(a,b,h,q[0],handle,type,id);
                    long rev=h.f().getLong("revision"),seq=h.client.submit(Kind.ZAP_WAND,handle,q[3]);
                    await(()->h.event(id,"ZAP_WAND",rev)!=null&&p.event(id,"ZAP_WAND",rev)!=null,a,b);
                    JsonValue own=exact(h,id,rev),other=exact(p,id,rev),evt=own.get("event");
                    check(evt.getLong("inputSequence")==seq&&other.get("event").getLong("inputSequence")==-1
                            &&evt.getLong("actionId")==other.get("event").getLong("actionId")
                            &&evt.getInt("targetCell")==q[3]&&evt.get("castTrace").size>=2
                            &&wand(own,type).getInt("wandCharges")==charge-1,"one actual visible native cast, exact shared receipt/physical charge");
                    if(cursed)check(evt.getInt("castColor")==0xFFE49CEB,"actual audited cursed native effect executed");
                }
                System.out.println("PASS known direct native wand target disclosure seat="+seat+" hard="+hard+" mode="+mode);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("native direct authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    /** Exact original ward redirect and Earth Guardian closest-cell geometry,
     * using real physical casts and two authenticated clients. */
    public static final class PrivateGroundPlacementSmoke {
        private static Wand collect(Hero h,Wand w,int level){
            w.level(level);w.cursed=false;check(w.collect(h.belongings.backpack),"actually owned ground wand");
            w.identify(false);w.cursedKnown=true;w.curCharges=w.maxCharges;w.partialCharge=0f;
            return w;
        }
        private static JsonValue summon(JsonValue frame,int seat){
            for(JsonValue e:frame.get("entities"))if(e.getInt("summonOwnerSlot")==seat)return e;
            return null;
        }
        private static JsonValue cast(Remote a,Remote b,int seat,String type,int cell)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b,p=seat==0?b:a;
            JsonValue w=PrivateDirectTargetSmoke.wand(h.f(),type);int id=player(h.f(),seat).getInt("id");
            int charge=w.getInt("wandCharges"),handle=w.getInt("handle");long rev=h.f().getLong("revision");
            float before=player(h.f(),seat).getFloat("nextTime");
            check(charge>0&&w.getBoolean("zapAllowed")&&w.getString("zapAim").equals("GROUND"),"actual physical original ground ability");
            long seq=h.client.submit(Kind.ZAP_WAND,handle,cell);
            await(()->h.rejected(seq)||h.event(id,"ZAP_WAND",rev)!=null,a,b);
            check(h.event(id,"ZAP_WAND",rev)!=null,"actual original ground cast accepted "+cell);
            await(()->p.event(id,"ZAP_WAND",rev)!=null,a,b);
            JsonValue own=PrivateDirectTargetSmoke.exact(h,id,rev),peer=PrivateDirectTargetSmoke.exact(p,id,rev),event=own.get("event");
            await(()->h.ack(seq,true),a,b);
            check(event.getLong("inputSequence")==seq&&event.getInt("targetCell")==cell&&event.get("castTrace").size>=2
                    &&Math.abs(player(own,seat).getFloat("nextTime")-before-1f)<.001f
                    &&peer.get("event").getLong("actionId")==event.getLong("actionId")
                    &&peer.get("event").getLong("inputSequence")==-1
                    &&PrivateDirectTargetSmoke.wand(own,type).getInt("wandCharges")==charge-1,
                    "exact shared original action, one physical charge, original intended cell");
            return own;
        }
        private static void deny(Remote a,Remote b,int seat,String type,int cell)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b;
            int id=player(h.f(),seat).getInt("id"),handle=PrivateDirectTargetSmoke.wand(h.f(),type).getInt("handle");
            PrivateDirectTargetSmoke.denied(a,b,h,cell,handle,type,id);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean hard=Boolean.parseBoolean(args[1]);String mode=args[2];
            boolean earth="earth".equals(mode),hiddenWard="ward-hidden".equals(mode);
            String type=earth?"WandOfLivingEarth":"WandOfWarding";
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<int[]> proof=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-ground-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=hard?CoopGeneratedRun.startVisionDiagnostic(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR):
                        CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                    int c=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedCastSmoke.fixture(r,seat);
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int width=r.floor.width(),origin=c-2,landing=c-1;
                    h.pos=origin;r.floor.occupyCell(h);p.pos=origin-width;r.floor.occupyCell(p);
                    Rat target=(Rat)Actor.findChar(c);target.HP=target.HT=5000;target.state=target.PASSIVE;
                    int otherCell=origin+2*width,otherLanding=origin+width,empty=landing+width;
                    check(Actor.findChar(otherCell)==null&&Actor.findChar(otherLanding)==null&&Actor.findChar(landing)==null
                            &&Actor.findChar(empty)==null,"real generated open geometry");
                    Rat other=new Rat();other.pos=otherCell;other.HP=other.HT=5000;other.state=other.PASSIVE;
                    r.floor.mobs.add(other);Actor.addDelayed(other,100f);
                    java.lang.reflect.Method defer=Actor.class.getDeclaredMethod("rebaseCoopActor",Actor.class,float.class);
                    defer.setAccessible(true);defer.invoke(null,target,100f);
                    if(hiddenWard)com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(target,
                            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility.class,120f);
                    if(earth)com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(other,
                            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility.class,120f);
                    else com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(otherLanding,
                            com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WELL);
                    Wand w=collect(h,earth?new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth():
                            new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding(),earth?5:0);
                    if(!earth)collect(p,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding(),0);
                    r.party.refreshVision();
                    check(h.fieldOfView[c]&&h.fieldOfView[landing]&&h.fieldOfView[otherCell]&&h.fieldOfView[empty]
                            &&p.fieldOfView[c]&&p.fieldOfView[landing],"both genuine native clear sight lanes");
                    check(r.party.nativeActorDisclosed(target,h.fieldOfView)!=hiddenWard
                            &&(earth?!r.party.nativeActorDisclosed(other,h.fieldOfView):true),
                            "only actual native hidden targets are redacted");
                    if(earth){
                        check(h.buff(com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth.RockArmor.class)==null
                                &&!w.coopCanZap(h,empty)&&w.coopCanZap(h,otherCell)!=hard,
                                "empty preflight and initial native hidden-hostile policy");
                    }
                    com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedAreaSmoke.align(r,h);
                    proof.set(new int[]{c,landing,target.id(),otherCell,other.id(),empty,p.pos});
                    ready.countDown();server.serve(r);
                    if(earth){
                        check(target.HP<5000&&other.HP==5000&&p.HP==p.HT
                                &&p.buff(com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth.RockArmor.class)==null,
                                "original damage/armor stays with actual caster; hidden untouched");
                        int count=0;
                        for(Mob m:r.floor.mobs)if(m instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth.EarthGuardian){
                            check(((com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth.EarthGuardian)m).summonOwner()==h,"actual owned guardian");
                            count++;
                        }
                        check(count==1&&h.buff(com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth.RockArmor.class)==null,
                                "one original converted rock armor");
                    }else{
                        check(target.HP==5000&&other.HP==5000&&p.HP==p.HT,"ward redirect damages no target or peer");
                        int count=0;
                        for(Mob m:r.floor.mobs)if(m instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward){
                            com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward ward=
                                    (com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward)m;
                            check(ward.summonOwner()==h&&ward.pos==landing&&ward.tier==2,"actual redirected owned ward upgrade");
                            count++;
                        }
                        check(count==1,"one actual ward, no unsafe or foreign placement");
                    }
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"native-ground-geometry-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"ground fixture ready");
                if(failure.get()!=null)throw new AssertionError("ground fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;int[] q=proof.get();
                    CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    check(h.f().getBoolean("privateVision")==hard
                            &&(PrivateDirectTargetSmoke.entity(h,q[2])==null)==hiddenWard
                            &&(PrivateDirectTargetSmoke.entity(p,q[2])==null)==hiddenWard,
                            "both actual frames distinguish only disclosed native actors");
                    if(earth){
                        check(PrivateDirectTargetSmoke.entity(h,q[4])==null&&PrivateDirectTargetSmoke.entity(p,q[4])==null,
                                "invisible hostile omitted on both seats");
                        deny(a,b,seat,type,q[5]);
                        if(hard)deny(a,b,seat,type,q[3]);
                        JsonValue guardian=null;
                        for(int i=0;i<7&&guardian==null;i++)guardian=summon(cast(a,b,seat,type,q[0]),seat);
                        check(guardian!=null&&guardian.getInt("cell")==q[1]&&guardian.getInt("summonOwnerSlot")==seat,
                                "native actual closest neighbor to caster after surviving enemy hit");
                    }else{
                        // Original adjacent occupied cell can't host a ward; unsafe previous
                        // cell fails safety validation without spending. Neither is a new effect.
                        deny(a,b,seat,type,q[6]);deny(a,b,seat,type,q[3]);
                        JsonValue ward=summon(cast(a,b,seat,type,q[0]),seat);
                        check(ward!=null&&ward.getInt("cell")==q[1]&&ward.getInt("summonTier")==1,
                                "native redirect from non-Ward collision to previous safe tile");
                        int id=ward.getInt("id");
                        ward=summon(cast(a,b,seat,type,q[0]),seat);
                        check(ward!=null&&ward.getInt("id")==id&&ward.getInt("cell")==q[1]&&ward.getInt("summonTier")==2,
                                "original redirect upgrades exact same owned ward");
                        deny(a,b,1-seat,type,q[1]);
                    }
                }
                System.out.println("PASS native ground geometry seat="+seat+" hard="+hard+" mode="+mode);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("native ground authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    /** Compare paid original outcomes and neutral preflight on exact
     * native hidden occupancy; no private room admission or forced damage. */
    public static final class PrivateGroundNeutralSmoke {
        private static void delay(Mob m)throws Exception{
            java.lang.reflect.Method method=Actor.class.getDeclaredMethod("rebaseCoopActor",Actor.class,float.class);
            method.setAccessible(true);method.invoke(null,m,120f);
        }
        private static void invisible(Char ch){
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(ch,
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility.class,120f);
        }
        private static Rat rat(CoopGeneratedRun r,int cell){
            Rat q=new Rat();q.pos=cell;q.HP=q.HT=5000;q.state=q.PASSIVE;
            check(Actor.findChar(cell)==null,"test ground initially vacant");
            r.floor.mobs.add(q);Actor.addDelayed(q,120f);return q;
        }
        private static void actualFixtureZap(CoopGeneratedRun r,Hero h,Wand w,int cell)throws Exception{
            // Existing actor smoke executes the real native item input, exactly
            // as the linked socket would. Reflection is fixture-only access
            // to the established package-local test helper.
            java.lang.reflect.Method handleMethod=com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.class
                    .getDeclaredMethod("handle",CoopGeneratedRun.class,Hero.class,com.shatteredpixel.shatteredpixeldungeon.items.Item.class);
            handleMethod.setAccessible(true);int handle=(Integer)handleMethod.invoke(null,r,h,w);
            java.lang.reflect.Method method=com.shatteredpixel.shatteredpixeldungeon.actors.CoopEquipmentSmoke.class
                    .getDeclaredMethod("act",CoopGeneratedRun.class,Hero.class,Kind.class,int.class,int.class,boolean.class);
            long spent=h.actionSpendCount();int charge=w.curCharges;
            method.setAccessible(true);method.invoke(null,r,h,Kind.ZAP_WAND,handle,cell,true);
            com.shatteredpixel.shatteredpixeldungeon.actors.CoopWorldJournal.Frame frame=r.driver.journal().snapshot(r.party.slotOf(h),false);
            check(frame.event.kind==Kind.ZAP_WAND&&frame.event.castColor!=0&&h.actionSpendCount()==spent+1&&w.curCharges==charge-1,
                    "actual fixture native actor cast cost and own committed receipt: kind="+frame.event.kind+" color="+frame.event.castColor+" action="+spent+"->"+h.actionSpendCount()+" charges="+charge+"->"+w.curCharges);
        }
        private static void align(CoopGeneratedRun r,Hero h){
            com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedAreaSmoke.align(r,h);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean hard=Boolean.parseBoolean(args[1]);String mode=args[2];
            boolean earth=mode.startsWith("earth-ready"),prior=mode.equals("ward-previous-hidden");
            boolean unsafe=mode.startsWith("ward-unsafe"),hidden=mode.endsWith("-hidden")||mode.endsWith("-foreign");
            boolean adjacent=mode.startsWith("ward-adjacent"),foreign=mode.endsWith("-foreign");
            boolean open=mode.startsWith("earth-ready-open"),early=mode.startsWith("earth-ready-early"),
                    boundary=mode.startsWith("earth-ready-boundary");
            boolean accepted=earth&&!open&&!boundary||adjacent&&(hard||!hidden)||prior&&hard||unsafe&&!hard&&!hidden;
            boolean place=accepted&&(earth||!hidden&&!prior);
            String type=earth?"WandOfLivingEarth":"WandOfWarding";
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<int[]> proof=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-ground-neutral-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=hard?CoopGeneratedRun.startVisionDiagnostic(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR):
                        CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                    int center=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedCastSmoke.fixture(r,seat);
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int width=r.floor.width(),origin=adjacent?center-1:center-2;
                    h.pos=origin;r.floor.occupyCell(h);p.pos=origin-width;r.floor.occupyCell(p);
                    Rat original=(Rat)Actor.findChar(center);original.HP=original.HT=5000;original.state=original.PASSIVE;delay(original);
                    int target=center,landing=adjacent?center:center-1;Char concealed=null;
                    Wand w=PrivateGroundPlacementSmoke.collect(h,earth?
                            new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth():
                            new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding(),earth?7:0);
                    if(earth){
                        check(hard,"ready Earth diagnostic only");
                        // All 8 neighboring cells are visibly unsuitable. A real
                        // survivable native hit can build RockArmor without
                        // successfully spawning the guardian at this location.
                        for(int off:com.watabou.utils.PathFinder.NEIGHBOURS8)
                            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(center+off,
                                    com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WELL);
                        r.party.refreshVision();
                        com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth.RockArmor rock=null;
                        for(int i=0;i<8;i++){
                            align(r,h);actualFixtureZap(r,h,w,center);
                            rock=h.buff(com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth.RockArmor.class);
                            check(rock!=null,"real armor stays when native closest neighbor cannot summon");
                            if(Integer.parseInt(rock.iconTextDisplay())>=8+4*w.level())break;
                        }
                        check(rock!=null&&Integer.parseInt(rock.iconTextDisplay())>=8+4*w.level()&&w.curCharges>0,
                                "actual repeated paid native attacks generated ready armor and a remaining charge");
                        for(Mob m:r.floor.mobs)check(!(m instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth.EarthGuardian),"no manufactured guardian");
                        target=origin+2*width;landing=hidden?origin+width:target;
                        // MAGIC_BOLT stops at the previous cell when it hits
                        // a wall; without this wall, an empty click is not the
                        // actual native collision, unlike a hidden actor there.
                        com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(target+width,
                                open?com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY
                                    :com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WALL);
                        if(early){
                            // Unique nearest actual safe neighbor of the earlier
                            // hidden collision; the other nearer sites are Wells
                            // or occupied by the caster.
                            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(origin-1,
                                    com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WELL);
                            landing=origin+width-1;
                        }
                        if(foreign){
                            Wand wardWand=PrivateGroundPlacementSmoke.collect(p,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding(),0);
                            r.party.refreshVision();align(r,p);actualFixtureZap(r,p,wardWand,target);
                            Char existing=Actor.findChar(target);
                            check(existing instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward
                                    &&((com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward)existing).summonOwner()==p,
                                    "actual peer paid native Ward at destination");
                            concealed=existing;delay((Mob)concealed);
                        }else if(hidden)concealed=rat(r,early?origin+width:target);
                        if(concealed!=null)invisible(concealed);
                        if(boundary)h.viewDistance=2;
                    }else if(prior){
                        check(hard,"private previous invalid placement diagnostic");
                        concealed=rat(r,landing);invisible(concealed);
                    }else{
                        if(hidden){concealed=original;invisible(concealed);}
                        else original.destroyWithoutRewards();
                        if(unsafe)com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(landing,
                                com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WELL);
                    }
                    r.party.refreshVision();align(r,h);
                    check(h.fieldOfView[target]&&p.fieldOfView[target]&&h.fieldOfView[landing],"actual native publicly visible ground geometry");
                    check(concealed==null||concealed.invisible>0&&!r.party.nativeActorDisclosed(concealed,h.fieldOfView),
                            "actual undisclosed native target presence");
                    if(boundary)check(!h.fieldOfView[target+width],"stopping wall genuinely outside actual private sight");
                    check(w.coopCanZap(h,target)==accepted,"native authority before committed ground action "+mode);
                    int charge=w.curCharges;long spent=h.actionSpendCount();
                    int concealedHP=concealed==null?0:concealed.HP;
                    proof.set(new int[]{target,unsafe&&!hard&&!hidden?target:landing,concealed==null?-1:concealed.id(),charge,unsafe?landing:-1});
                    ready.countDown();server.serve(r);
                    check(h.actionSpendCount()==spent+(accepted?1:0)&&w.curCharges==charge-(accepted?1:0),
                            "exact real native physical cost and action spend");
                    int count=0;
                    for(Mob m:r.floor.mobs){
                        boolean owned=earth?m instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth.EarthGuardian
                                &&((com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth.EarthGuardian)m).summonOwner()==h
                                :m instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward
                                &&((com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward)m).summonOwner()==h;
                        if(owned)count++;
                    }
                    check(count==(place?1:0),"actual native final owned summon count, no synthetic result");
                    if(concealed!=null)check(accepted&&earth&&!foreign?concealed.HP<concealedHP:concealed.HP==concealedHP,
                            "native hostile hit, or protected/non-damaging ground attempt");
                    if(earth)check((h.buff(com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth.RockArmor.class)==null)==accepted,
                            "real ready armor used only by actual original accepted summon");
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"native-ground-neutral-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"neutral ground fixture ready");
                if(failure.get()!=null)throw new AssertionError("ground neutral fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;int[] q=proof.get();
                    CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    JsonValue w=PrivateDirectTargetSmoke.wand(h.f(),type);
                    check(h.f().getBoolean("privateVision")==hard&&w.getBoolean("zapAllowed")&&w.getString("zapAim").equals("GROUND")
                            &&w.getInt("wandCharges")==q[3]&&h.f().getString("personalFov").charAt(q[0])=='1',
                            "same genuine ground capability, cost and visible aimed tile");
                    if(q[2]>=0)check(PrivateDirectTargetSmoke.entity(h,q[2])==null&&PrivateDirectTargetSmoke.entity(p,q[2])==null,
                            "hidden entity ID absent before paid action on both sockets");
                    if(q[4]>=0)check(h.f().get("terrain").getInt(q[4])==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WELL,
                            "unsafe prior site truly public, not hidden trap disclosure");
                    if(accepted){
                        JsonValue frame=PrivateGroundPlacementSmoke.cast(a,b,seat,type,q[0]);
                        JsonValue summoned=PrivateGroundPlacementSmoke.summon(frame,seat);
                        check(place?summoned!=null&&summoned.getInt("cell")==q[1]&&summoned.getInt("summonOwnerSlot")==seat:summoned==null,
                                "actual original committed ground placement or native invalid location");
                    }else PrivateGroundPlacementSmoke.deny(a,b,seat,type,q[0]);
                }
                System.out.println("PASS native ground neutral seat="+seat+" hard="+hard+" mode="+mode);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("native ground neutral authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }

    /** Hard unknown ground wands never expose a type-specific aim or permit
     * a raw target until the actual receiving player identifies the item. */
    public static final class PrivateGroundSelectiveSmoke {
        public static void main(String[] args)throws Exception{
            int giver=Integer.parseInt(args[0]),seat=1-giver;boolean earth=args[1].equals("earth");
            String type=earth?"WandOfLivingEarth":"WandOfWarding";
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();AtomicReference<int[]> proof=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-selective-ground-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=CoopGeneratedRun.startVisionDiagnostic(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                    int c=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedCastSmoke.fixture(r,giver);
                    Hero h=r.party.heroes()[giver],p=r.party.heroes()[seat];
                    Rat target=(Rat)Actor.findChar(c);target.HP=target.HT=5000;target.state=target.PASSIVE;PrivateGroundNeutralSmoke.delay(target);
                    Wand w=PrivateGroundPlacementSmoke.collect(h,earth?new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth():
                            new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding(),1);
                    int image=w.image(),capacity=w.maxCharges;
                    // The personal reader is explicit even inside a projection
                    // for the other seat, never inferred from ambient viewer.
                    check(r.party.withKnowledgeView(h,()->!w.coopAimAllowed(p))
                            &&r.party.withKnowledgeView(p,()->w.coopAimAllowed(h)),"explicit exact owner type capability independent of view");
                    com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify scroll=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify();
                    scroll.quantity(2);check(scroll.collect(p.belongings.backpack),"actual receiver paid identify stock");scroll.identify(false);
                    r.party.refreshVision();proof.set(new int[]{image,capacity,c});ready.countDown();server.serve(r);
                    check(r.party.ownerOf(w)==p&&r.party.knowsType(p,w.getClass())&&r.party.knowsType(h,w.getClass())
                            &&w.coopAimAllowed(p)&&w.curCharges==capacity-1,"actual paid mutual discovery and one recipient physical cast");
                    check(earth?target.HP<5000:target.HP==5000,"actual original post-identify effect");
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"native-ground-selective-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"selective fixture ready");
                if(failure.get()!=null)throw new AssertionError("ground selective fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=giver==0?a:b,p=giver==0?b:a;int[] q=proof.get();
                    await(()->stable(a,b),a,b);
                    check(PrivateDirectTargetSmoke.wand(h.f(),type).getBoolean("zapAllowed"),"known current giver has native ground action");
                    CoopTalismanNetworkSmoke.PrivateKnowledgeNetworkSmoke.transfer(a,b,giver,q[0],1);
                    JsonValue own=CoopTalismanNetworkSmoke.PrivateKnowledgeNetworkSmoke.examined(p,q[0]);
                    check(own.get("knownType").isNull()&&own.get("zapAim").isNull()&&!own.getBoolean("zapAllowed")
                            &&!own.getBoolean("wandChargesKnown")&&own.getInt("wandCharges")==-1&&own.getInt("wandMaxCharges")==-1
                            &&own.getBoolean("curseKnown")&&!own.getBoolean("cursed")&&own.getInt("displayedLevel")==1,
                            "transferred real examination without any ground identity/capacity/aim disclosure");
                    int cell=earth?q[2]:safeAdjacent(p.f(),seat);
                    check(cell>=0&&p.f().getString("personalFov").charAt(cell)=='1',"genuine visible intended native target");
                    CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    long rev=p.f().getLong("revision");int id=player(p.f(),seat).getInt("id");
                    float time=p.f().getFloat("time"),next=player(p.f(),seat).getFloat("nextTime");
                    long seq=p.client.submit(Kind.ZAP_WAND,own.getInt("handle"),cell);
                    await(()->p.rejected(seq)||p.event(id,"ZAP_WAND",rev)!=null,a,b);
                    check(p.rejected(seq)&&p.event(id,"ZAP_WAND",rev)==null,"forged unknown raw ground denied regardless of true type");
                    await(()->stable(a,b),a,b);
                    check(p.f().getLong("revision")==rev&&p.f().getFloat("time")==time&&player(p.f(),seat).getFloat("nextTime")==next,
                            "no hidden native effect or time from unknown raw request");
                    JsonValue scroll=CoopTalismanNetworkSmoke.PrivateStaffKnowledgeSmoke.knownScroll(p);
                    int count=scroll.getInt("quantity");
                    CoopTalismanNetworkSmoke.PrivateKnowledgeNetworkSmoke.act(a,b,seat,Kind.READ_TARGET_SCROLL,scroll.getInt("handle"),own.getInt("handle"));
                    check(CoopTalismanNetworkSmoke.PrivateStaffKnowledgeSmoke.knownScroll(p).getInt("quantity")==count-1,
                            "actual receiving player pays original identify material");
                    own=PrivateDirectTargetSmoke.wand(p.f(),type);
                    check(own.getBoolean("zapAllowed")&&own.getString("zapAim").equals("GROUND")
                            &&own.getInt("wandMaxCharges")==q[1]&&own.getInt("wandCharges")==q[1],"own native knowledge unlocks only after paid identify");
                    PrivateGroundPlacementSmoke.cast(a,b,seat,type,cell);
                }
                System.out.println("PASS native selected hard ground capability giver="+giver+" mode="+args[1]);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("native ground selective authority failed",failure.get());check(!authority.isAlive(),"authority stopped");}
        }
    }
    /** Native actor-independent cone and beam ground selection is unchanged by
     * hidden occupancy, but actual original area delivery still resolves. */
    public static final class PrivateAreaTargetSmoke {
        private static Wand newWand(String type){
            if(type.equals("fire"))return new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast();
            if(type.equals("growth"))return new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfRegrowth();
            return new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfDisintegration();
        }
        private static boolean grass(CoopGeneratedRun r,int cell){
            int tile=r.floor.map[cell];
            return tile==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.GRASS
                    ||tile==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.HIGH_GRASS
                    ||tile==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.FURROWED_GRASS;
        }
        // A real growth cast may newly create high grass that blocks the
        // aimed cell at the committed frame. Check the exact recipient FOV
        // instead of demanding a stale target coordinate after disclosure.
        private static JsonValue committed(Remote r,long revision,long action){
            for(JsonValue f:r.packets)if("frame".equals(f.getString("type"))&&f.getLong("revision")==revision
                    &&f.get("event").getLong("actionId")==action)return f;
            return null;
        }
        private static void cast(Remote a,Remote b,int seat,String type,int cell)throws Exception{
            cast(a,b,seat,type,cell,1);
        }
        private static void cast(Remote a,Remote b,int seat,String type,int cell,int nativeCost)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b,p=seat==0?b:a;
            JsonValue w=PrivateDirectTargetSmoke.wand(h.f(),type);int id=player(h.f(),seat).getInt("id");
            int charge=w.getInt("wandCharges");long rev=h.f().getLong("revision");
            float before=player(h.f(),seat).getFloat("nextTime");
            long seq=h.client.submit(Kind.ZAP_WAND,w.getInt("handle"),cell);
            await(()->h.rejected(seq)||h.event(id,"ZAP_WAND",rev)!=null,a,b);
            check(h.event(id,"ZAP_WAND",rev)!=null,"actual ground area action accepted");
            JsonValue own=PrivateDirectTargetSmoke.exact(h,id,rev),event=own.get("event");
            long exactRevision=own.getLong("revision"),action=event.getLong("actionId");
            await(()->committed(p,exactRevision,action)!=null&&h.ack(seq,true),a,b);
            JsonValue peer=committed(p,exactRevision,action);
            check(event.getLong("inputSequence")==seq&&event.getInt("targetId")==-1
                    &&Math.abs(player(own,seat).getFloat("nextTime")-before-1f)<.001f
                    &&peer.get("event").getLong("actionId")==event.getLong("actionId")
                    &&peer.get("event").getLong("inputSequence")==-1
                    &&PrivateDirectTargetSmoke.wand(own,type).getInt("wandCharges")==charge-nativeCost,
                    "same committed true action, charge, original tick and private sequence");
            for(JsonValue f:new JsonValue[]{own,peer}){
                String disclosed=f.getString("renderFov");JsonValue e=f.get("event");
                if(e.getInt("actorId")==0){
                    check(f==peer&&f.getBoolean("privateVision")&&"WORLD".equals(e.getString("type"))
                            &&disclosed.charAt(event.getInt("from"))=='0'&&e.getInt("from")==-1&&e.getInt("to")==-1
                            &&e.getInt("targetId")==-1&&e.getInt("targetCell")==-1&&e.get("castTrace").size==0
                            &&e.getInt("castColor")==0&&e.getLong("inputSequence")==-1,
                            "anonymous peer receipt has no newly occluded spatial identity");
                    continue;
                }
                check(e.getInt("actorId")==id&&"HERO".equals(e.getString("type"))
                        &&"ZAP_WAND".equals(e.getString("kind"))&&e.getInt("targetCell")== (disclosed.charAt(cell)=='1'?cell:-1),
                        "recipient target coordinate has exact post-cast disclosure");
                check(e.get("castTrace").size%2==0,"native trace edges are paired");
                for(JsonValue c:e.get("castTrace"))check(disclosed.charAt(c.asInt())=='1',
                        "every real trace edge endpoint disclosed");
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean hard=Boolean.parseBoolean(args[1]);
            String type=args[2],mode=args[3],knownType=newWand(type).getClass().getSimpleName();
            boolean ward=mode.endsWith("-ward"),hidden=mode.startsWith("hidden");
            boolean peerEffect=mode.startsWith("peer-"),consent=mode.equals("peer-on");
            boolean accepted=!ward||hard&&hidden;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);
            AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> proof=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-native-area-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=hard?CoopGeneratedRun.startVisionDiagnostic(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR):
                        CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                    int center=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedCastSmoke.fixture(r,seat);
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int width=r.floor.width(),origin=center-2;
                    h.pos=origin;r.floor.occupyCell(h);
                    p.pos=peerEffect?center+1:origin-width;r.floor.occupyCell(p);
                    Rat original=(Rat)Actor.findChar(center);Char victim=null;
                    if(mode.endsWith("-hostile")){
                        original.HP=original.HT=5000;original.state=original.PASSIVE;
                        PrivateGroundNeutralSmoke.delay(original);if(hidden)PrivateGroundNeutralSmoke.invisible(original);victim=original;
                    }else original.destroyWithoutRewards();
                    if(ward){
                        Wand peerWard=PrivateGroundPlacementSmoke.collect(p,
                                new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding(),0);
                        r.party.refreshVision();PrivateGroundNeutralSmoke.align(r,p);
                        PrivateGroundNeutralSmoke.actualFixtureZap(r,p,peerWard,center);
                        victim=Actor.findChar(center);
                        check(victim instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward
                                &&((com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward)victim).summonOwner()==p,
                                "native foreign Ward really cast and owned");
                        // The real Ward may encounter an existing native
                        // environmental Fire tick after the committed cast. Keep
                        // it alive to inspect the exact diagnostic damage source.
                        victim.HP=victim.HT=5000;
                        PrivateGroundNeutralSmoke.delay((Mob)victim);if(hidden)PrivateGroundNeutralSmoke.invisible(victim);
                    }
                    if(consent){
                        java.lang.reflect.Method ff=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.class
                                .getDeclaredMethod("allowFriendlyFire",CoopGeneratedRun.class);
                        ff.setAccessible(true);ff.invoke(null,r);check(r.party.friendlyFire(),"both real FF consent votes");
                    }else check(!r.party.friendlyFire(),"default FF off");
                    Wand wand=PrivateGroundPlacementSmoke.collect(h,newWand(type),0);
                    wand.curCharges=1;wand.partialCharge=0;
                    // The original beam must destroy actual flammable terrain,
                    // independently of whether the aimed tile has a hidden actor.
                    if(type.equals("beam"))com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(center+2,
                            com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.BARRICADE);
                    r.party.refreshVision();PrivateGroundNeutralSmoke.align(r,h);
                    check(h.fieldOfView[center]&&p.fieldOfView[center]
                            &&(victim==null||r.party.nativeActorDisclosed(victim,h.fieldOfView)!=hidden),
                            "actual visibility and occupancy fixture");
                    check(wand.coopCanZap(h,center)==accepted,"private area target policy for actual native fixture "+mode);
                    int hp=victim==null?0:victim.HP,peerHP=p.HP,charges=wand.curCharges;long spend=h.actionSpendCount();
                    proof.set(new int[]{center,victim==null?-1:victim.id(),charges,peerHP});
                    com.shatteredpixel.shatteredpixeldungeon.custom.agentMin.control.AgentMinGameplayDiagnostics diagnostics=
                            new com.shatteredpixel.shatteredpixeldungeon.custom.agentMin.control.AgentMinGameplayDiagnostics();
                    diagnostics.install();
                    try{ready.countDown();server.serve(r);}finally{diagnostics.close();}
                    check(h.actionSpendCount()==spend+(accepted?1:0)&&wand.curCharges==charges-(accepted?1:0),
                            "real owner debited exactly once iff genuine native cast");
                    if(victim!=null){
                        if(ward){
                            int nativeFireLoss=0;
                            for(JsonValue hit:new com.badlogic.gdx.utils.JsonReader().parse(diagnostics.recentDamage(256)).get("events")){
                                if(!"damage".equals(hit.getString("type"))||hit.getInt("targetId",-1)!=victim.diagnosticId())continue;
                                check(!knownType.equals(hit.getString("source","")),
                                        "no actual direct wand damage on foreign Ward");
                                if(hit.getInt("hpLost",0)>0){
                                    check(accepted&&type.equals("fire")&&"Burning".equals(hit.getString("source","")),
                                            "only existing native environmental flame may harm summon");
                                    nativeFireLoss+=hit.getInt("hpLost");
                                }
                            }
                            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning flame=victim.buff(
                                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning.class);
                            check(victim.HP==hp-nativeFireLoss&&victim.isAlive()
                                    &&victim.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class)==null
                                    &&(flame==null||accepted&&type.equals("fire")&&flame.responsibleChar(victim)==h),
                                    "native foreign Ward has no direct attack delivery; actual environmental effect retains caster");
                        }
                        else if(type.equals("growth"))check(victim.HP==hp
                                &&victim.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class)!=null,
                                "actual secret hostile receives original hostile roots after paid cast");
                        else check(victim.HP<hp,"actual secret hostile hit by real original area");
                    }
                    if(accepted){
                        if(type.equals("fire"))check(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(center,
                                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class)>0,"actual original fire seeded");
                        else if(type.equals("growth"))check(grass(r,center-1)||grass(r,center+1),"actual native grass geometry");
                        else check(r.floor.map[center+2]!=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.BARRICADE,
                                "actual disintegration destroys flammable terrain");
                    }
                    boolean hurtsPeer=peerEffect&&consent&&!type.equals("growth");
                    check(hurtsPeer?p.HP<peerHP:p.HP==peerHP,"actual FF or original non-damaging roots behavior");
                    check(p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class)==null,
                            "Regrowth retains original co-op hostile-only roots");
                    if(type.equals("fire")&&hurtsPeer){
                        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning fire=p.buff(
                                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning.class);
                        check(fire!=null&&fire.responsibleChar(p)==h,"actual ongoing fire is owned by correct caster");
                    }
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"private-native-area-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"native area fixture ready");
                if(failure.get()!=null)throw new AssertionError("native area fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;int[] q=proof.get();
                    CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    JsonValue w=PrivateDirectTargetSmoke.wand(h.f(),knownType);
                    check(h.f().getBoolean("privateVision")==hard&&w.getBoolean("zapAllowed")
                            &&w.getString("zapAim").equals("GROUND")&&w.getInt("wandCharges")==q[2]
                            &&h.f().getString("personalFov").charAt(q[0])=='1',"genuine ground capability and known tile");
                    if(q[1]>=0)check((PrivateDirectTargetSmoke.entity(h,q[1])==null)==hidden
                            &&(PrivateDirectTargetSmoke.entity(p,q[1])==null)==hidden,
                            "both sockets disclose actual permitted actor only");
                    if(accepted)cast(a,b,seat,knownType,q[0]);
                    else PrivateGroundPlacementSmoke.deny(a,b,seat,knownType,q[0]);
                }
                System.out.println("PASS original private ground area seat="+seat+" hard="+hard+" type="+type+" mode="+mode);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("native area authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    /** Original passive-enemy immunity stops the beam harming undiscovered
     * passive actors even if the peer explored those cells. */
    public static final class PrivateBeamDiscoverySmoke {
        private static int geometry(CoopGeneratedRun r){
            int width=r.floor.width(),height=r.floor.height();
            for(int y=4;y<height-4;y++)for(int x=4;x<width-5;x++){
                int center=x+y*width;
                if(r.floor.visited[center+2]||r.floor.mapped[center+2])continue;
                boolean safe=true;
                for(int dy=-3;dy<=3;dy++)for(int dx=-3;dx<=4;dx++){
                    int c=center+dy*width+dx;
                    if(r.floor.getTransition(c)!=null||r.floor.heaps.get(c)!=null||r.floor.plants.get(c)!=null
                            ||r.floor.traps.get(c)!=null||Actor.findChar(c)!=null)safe=false;
                }
                if(!safe)continue;
                for(int dy=-3;dy<=3;dy++)for(int dx=-3;dx<=4;dx++)
                    com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(center+dy*width+dx,
                            com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY);
                return center;
            }
            throw new AssertionError("no actual undiscovered fixture rectangle");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean hard=Boolean.parseBoolean(args[1]),remembered=Boolean.parseBoolean(args[2]);
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> proof=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-beam-memory-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=hard?CoopGeneratedRun.startVisionDiagnostic(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR):
                        CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                    for(Mob m:r.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    int center=geometry(r),width=r.floor.width(),aim=center-1,passiveCell=center+2;
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    h.pos=center-2;p.pos=passiveCell-width;r.floor.occupyCell(h);r.floor.occupyCell(p);
                    h.viewDistance=remembered?8:2;r.party.refreshVision();
                    if(remembered){check(h.fieldOfView[passiveCell],"actual wider personal exploration records discovery");h.viewDistance=2;}
                    Rat target=PrivateGroundNeutralSmoke.rat(r,passiveCell);int hp=target.HP;
                    r.party.refreshVision();
                    check(!h.fieldOfView[passiveCell]&&p.fieldOfView[passiveCell]&&h.fieldOfView[aim]
                            &&r.floor.visited[passiveCell]&&r.party.ownerDiscoveredCell(p,passiveCell)
                            &&r.party.ownerDiscoveredCell(h,passiveCell)==(!hard||remembered),
                            "actual private memory differs although shared terrain has been seen");
                    Wand wand=PrivateGroundPlacementSmoke.collect(h,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfDisintegration(),0);
                    wand.curCharges=1;wand.partialCharge=0;PrivateGroundNeutralSmoke.align(r,h);
                    int charge=wand.curCharges;long spend=h.actionSpendCount();
                    proof.set(new int[]{aim,passiveCell,target.id(),hp});ready.countDown();server.serve(r);
                    check(wand.curCharges==charge-1&&h.actionSpendCount()==spend+1,"actual paid original ray");
                    check((target.HP<hp)==(!hard||remembered),"native passive immunity belongs to actual caster memory only");
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"private-native-passive-ray-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"private passive fixture ready");
                if(failure.get()!=null)throw new AssertionError("private passive fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;int[] q=proof.get();
                    CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    check(h.f().getString("personalFov").charAt(q[1])=='0'&&p.f().getString("personalFov").charAt(q[1])=='1'
                            &&(PrivateDirectTargetSmoke.entity(h,q[2])==null)==hard
                            &&PrivateDirectTargetSmoke.entity(p,q[2])!=null,"actual passive not disclosed to private caster");
                    PrivateGroundPlacementSmoke.cast(a,b,seat,"WandOfDisintegration",q[0]);
                }
                System.out.println("PASS original beam private passive memory seat="+seat+" hard="+hard+" remembered="+remembered);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("private passive authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    /** Fresh JVM restore proof: a wall physically occludes the passive target;
     * only the caster's originally saved personal discovery may remove its
     * original beam immunity. No fixture modifies the actual memory array. */
    public static final class PrivateBeamPersistenceSmoke {
        private static void checkMemory(CoopGeneratedRun r,int seat,boolean remembered,int[] q){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int passiveCell=q[1];
            check(!h.fieldOfView[passiveCell]&&p.fieldOfView[passiveCell]&&h.fieldOfView[q[0]]
                    &&r.floor.visited[passiveCell]&&r.party.ownerDiscoveredCell(p,passiveCell)
                    &&r.party.ownerDiscoveredCell(h,passiveCell)==remembered,
                    "actual wall-occluded native memory retained at checkpoint");
            Char rat=(Char)Actor.findById(q[2]);
            check(rat instanceof Rat&&rat.pos==passiveCell&&rat.HP==q[3]
                    &&((Rat)rat).state==((Rat)rat).PASSIVE,"actual saved passive actor");
        }
        private static Wand wand(Hero h){
            for(com.shatteredpixel.shatteredpixeldungeon.items.Item i:h.belongings)
                if(i instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfDisintegration)return (Wand)i;
            throw new AssertionError("actual physical saved wand missing");
        }
        private static int[] prepare(CoopGeneratedRun r,int seat,boolean remembered){
            for(Mob m:r.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
            int center=PrivateBeamDiscoverySmoke.geometry(r),width=r.floor.width(),aim=center-1,passiveCell=center+2;
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            h.pos=center-2;p.pos=passiveCell-width;r.floor.occupyCell(h);r.floor.occupyCell(p);
            if(remembered){r.party.refreshVision();check(h.fieldOfView[passiveCell],"real caster visited before occluding wall");}
            for(int dy=-3;dy<=3;dy++)com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(center+dy*width,
                    com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WALL);
            Rat target=PrivateGroundNeutralSmoke.rat(r,passiveCell);
            Wand w=PrivateGroundPlacementSmoke.collect(h,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfDisintegration(),0);
            w.curCharges=1;w.partialCharge=0;r.party.refreshVision();PrivateGroundNeutralSmoke.align(r,h);
            int[] proof={aim,passiveCell,target.id(),target.HP};checkMemory(r,seat,remembered,proof);
            return proof;
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean remembered=Boolean.parseBoolean(args[1]),read=args[2].equals("read");
            java.nio.file.Path path=Paths.get(args[3]);
            if(!read){
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-beam-save-"),"0.3.2fix1",1006);
                try(CoopRoomStore room=new CoopRoomStore(path);
                        CoopGeneratedRun r=CoopGeneratedRun.startVisionDiagnostic(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                    int[] q=prepare(r,seat,remembered);
                    com.watabou.utils.Bundle saved=r.checkpoint();saved.put("beam_fixture",q);room.write(saved);
                }
                System.out.println("PASS original private passive beam checkpoint seat="+seat+" remembered="+remembered);return;
            }
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> proof=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-beam-load-"),"0.3.2fix1",1006);
                try(CoopRoomStore room=new CoopRoomStore(path)){
                    com.watabou.utils.Bundle saved=room.read();int[] q=saved.getIntArray("beam_fixture");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restoreVisionDiagnostic(saved)){
                        checkMemory(r,seat,remembered,q);
                        Hero h=r.party.heroes()[seat];Wand w=wand(h);Char rat=(Char)Actor.findById(q[2]);
                        check(r.party.ownerOf(w)==h&&r.party.knowsType(h,w.getClass())&&w.curCharges==1,
                                "actual wand custody and identity persisted");
                        // Restored rooms correctly stay paused until both
                        // external seats reconnect; let the real clients align.
                        long spend=h.actionSpendCount();
                        proof.set(q);ready.countDown();server.serve(r);
                        check(w.curCharges==0&&h.actionSpendCount()==spend+1
                                &&(rat.HP<q[3])==remembered,"same real paid beam obeys restored owned map");
                    }
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"private-native-restored-beam-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"restored beam fixture ready");
                if(failure.get()!=null)throw new AssertionError("restored beam fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;int[] q=proof.get();
                    CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    check(h.f().getString("personalFov").charAt(q[1])=='0'&&p.f().getString("personalFov").charAt(q[1])=='1'
                            &&PrivateDirectTargetSmoke.entity(h,q[2])==null
                            &&PrivateDirectTargetSmoke.entity(p,q[2])!=null,"restored native passive visibility remains private");
                    PrivateAreaTargetSmoke.cast(a,b,seat,"WandOfDisintegration",q[0]);
                }
                System.out.println("PASS restored original private passive beam seat="+seat+" remembered="+remembered);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("restored beam authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    /** Original high-charge cone cost is separate from the one world action.
     * Regrowth uses the native target-or-fallback Lotus placement even when
     * the aimed tile contains an actor invisible to the requesting seat. */
    public static final class PrivateConeChargeSmoke {
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean hard=Boolean.parseBoolean(args[1]),hidden=Boolean.parseBoolean(args[3]);
            String type=args[2];boolean growth=type.equals("growth");
            String knownType=growth?"WandOfRegrowth":"WandOfFireblast";
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> proof=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-cone-high-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=hard?CoopGeneratedRun.startVisionDiagnostic(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR):
                        CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                    int center=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedCastSmoke.fixture(r,seat);
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int width=r.floor.width();
                    h.pos=center-2;p.pos=h.pos-width;r.floor.occupyCell(h);r.floor.occupyCell(p);
                    Rat rat=(Rat)Actor.findChar(center);
                    if(hidden){rat.HP=rat.HT=5000;rat.state=rat.PASSIVE;PrivateGroundNeutralSmoke.delay(rat);PrivateGroundNeutralSmoke.invisible(rat);}
                    else rat.destroyWithoutRewards();
                    Wand wand=PrivateGroundPlacementSmoke.collect(h,PrivateAreaTargetSmoke.newWand(type),8);
                    check(wand.maxCharges>=7,"actual native high capacity permits three charges");
                    wand.curCharges=wand.maxCharges;wand.partialCharge=0;r.party.refreshVision();PrivateGroundNeutralSmoke.align(r,h);
                    int charge=wand.curCharges;long spend=h.actionSpendCount();int hp=rat.HP;
                    check(h.fieldOfView[center]&&(!hidden||!r.party.nativeActorDisclosed(rat,h.fieldOfView))
                            &&wand.coopCanZap(h,center),"actual same known ground high-charge aim");
                    proof.set(new int[]{center,hidden?rat.id():-1,charge});ready.countDown();server.serve(r);
                    check(wand.curCharges==charge-3&&h.actionSpendCount()==spend+1,"native three actual charges exactly one action");
                    if(growth){
                        int lotuses=0;
                        for(Mob m:r.floor.mobs)if(m instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfRegrowth.Lotus){
                            com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfRegrowth.Lotus lotus=
                                    (com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfRegrowth.Lotus)m;
                            check(lotus.summonOwner()==h&&Actor.findChar(lotus.pos)==lotus
                                    &&(hidden?lotus.pos!=center&&new Ballistica(h.pos,center,Ballistica.WONT_STOP).path.contains(lotus.pos):lotus.pos==center),
                                    "native Lotus at actual unoccupied aim or original ray fallback and correct owner");
                            lotuses++;
                        }
                        check(lotuses==1,"exactly one real native high-charge Lotus");
                        if(hidden)check(rat.HP==hp&&rat.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class)!=null,
                                "original high-charge hostile roots");
                    }else{
                        check(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(center,
                                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class)>0,"native fire cone volume");
                        if(hidden)check(rat.HP<hp&&rat.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)!=null,
                                "original three-charge fire paralysis after actual damage");
                    }
                    check(p.HP==p.HT,"teammate default FF protection");
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"private-native-cone-high-charge-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"high-charge fixture ready");
                if(failure.get()!=null)throw new AssertionError("high-charge fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;int[] q=proof.get();
                    CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    check(h.f().getBoolean("privateVision")==hard
                            &&PrivateDirectTargetSmoke.wand(h.f(),knownType).getInt("wandCharges")==q[2]
                            &&(!hidden||PrivateDirectTargetSmoke.entity(h,q[1])==null&&PrivateDirectTargetSmoke.entity(p,q[1])==null),
                            "same public original high-charge aim with hidden target omitted");
                    PrivateAreaTargetSmoke.cast(a,b,seat,knownType,q[0],3);
                }
                System.out.println("PASS original native high-charge cone seat="+seat+" hard="+hard+" type="+type+" hidden="+hidden);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("high-charge authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    /** A selected disclosed enemy is not an information probe for invisible
     * actors in front of it. The real native missile resolves its own full ray. */
    public static final class PrivateMissilePathSmoke {
        private static Wand wand(Hero h,boolean staff){
            if(staff){
                check(h.belongings.weapon instanceof MagesStaff,"actual mage starter staff");
                return ((MagesStaff)h.belongings.weapon).wand();
            }
            return h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile.class);
        }
        private static String itemType(boolean staff){return staff?"MagesStaff":"WandOfMagicMissile";}
        private static com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile.MagicCharge magic(Hero h){
            return h.buff(com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile.MagicCharge.class);
        }
        private static Wand prepareWand(Hero h,boolean staff){
            Wand w;
            if(staff){
                MagesStaff actual=(MagesStaff)h.belongings.weapon;
                // Native item upgrade fixture; no manufactured embedded wand.
                for(int i=0;i<3;i++)actual.upgrade(false);
                actual.identify(false);w=actual.wand();w.identify(false);
            }else w=PrivateGroundPlacementSmoke.collect(h,
                    new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile(),3);
            check(w instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile&&w.level()==3
                    &&w.coopAimAllowed(h),"actual known original missile and owner");
            w.cursed=false;w.cursedKnown=true;w.curCharges=3;w.partialCharge=0f;
            PrivateGroundPlacementSmoke.collect(h,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost(),0);
            return w;
        }
        /** All accepted rays have one genuine tick and one physical charge.
         * Trace is exactly the actual stopping cell, never a synthetic line to
         * the selected target through the unseen obstruction. */
        private static void cast(Remote a,Remote b,int seat,boolean staff,int target,int impact)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b,p=seat==0?b:a;
            int id=player(h.f(),seat).getInt("id");
            JsonValue item=PrivateDirectTargetSmoke.wand(h.f(),itemType(staff));
            int charge=item.getInt("wandCharges");long rev=h.f().getLong("revision");
            float before=player(h.f(),seat).getFloat("nextTime");
            long seq=h.client.submit(Kind.ZAP_WAND,item.getInt("handle"),target);
            await(()->h.rejected(seq)||h.event(id,"ZAP_WAND",rev)!=null,a,b);
            check(h.event(id,"ZAP_WAND",rev)!=null,"paid legitimate visible original missile aim");
            await(()->p.event(id,"ZAP_WAND",rev)!=null&&h.ack(seq,true),a,b);
            JsonValue own=PrivateDirectTargetSmoke.exact(h,id,rev),peer=PrivateDirectTargetSmoke.exact(p,id,rev);
            JsonValue e=own.get("event"),ep=peer.get("event");
            check(e.getLong("inputSequence")==seq&&ep.getLong("inputSequence")==-1
                    &&e.getLong("actionId")==ep.getLong("actionId")&&e.getInt("targetCell")==target
                    &&e.getInt("targetId")==-1&&ep.getInt("targetId")==-1
                    &&Math.abs(player(own,seat).getFloat("nextTime")-before-1f)<.001f
                    &&PrivateDirectTargetSmoke.wand(own,itemType(staff)).getInt("wandCharges")==charge-1,
                    "both committed actual receipt, native time and actual owner charge");
            for(JsonValue f:new JsonValue[]{own,peer}){
                JsonValue trace=f.get("event").get("castTrace");
                check(trace.size>=2&&trace.getInt(trace.size-1)==impact
                        &&f.get("event").getInt("targetCell")==target,"real original trajectory ends at actual impact");
                for(JsonValue cell:trace)check(f.getString("renderFov").charAt(cell.asInt())=='1',
                        "only disclosed trace endpoints on both wires");
                if(impact!=target)for(JsonValue cell:trace)check(cell.asInt()!=target,
                        "no fabricated trajectory passing hidden impact to visible enemy");
            }
        }
        private static void deny(Remote a,Remote b,int seat,boolean staff,int cell)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b;
            JsonValue w=PrivateDirectTargetSmoke.wand(h.f(),itemType(staff));
            PrivateDirectTargetSmoke.denied(a,b,h,cell,w.getInt("handle"),itemType(staff),player(h.f(),seat).getInt("id"));
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean hard=Boolean.parseBoolean(args[1]),staff=Boolean.parseBoolean(args[2]);
            String mode=args[3];boolean ward=mode.endsWith("-ward"),hidden=mode.startsWith("hidden"),
                    invalid=mode.equals("hidden-invalid-mark"),empty=mode.equals("empty"),wall=mode.equals("wall");
            boolean accepted=empty||hard&&hidden,damages=accepted&&!ward&&!invalid;
            java.nio.file.Path savedPath=args.length>4?Paths.get(args[4]):null;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> proof=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-missile-path-"),"0.3.2fix1",1006);
                HeroClass first=staff&&seat==0?HeroClass.MAGE:HeroClass.WARRIOR,
                        second=staff&&seat==1?HeroClass.MAGE:HeroClass.WARRIOR;
                try(CoopGeneratedRun r=hard?CoopGeneratedRun.startVisionDiagnostic(123456789L,first,second):
                        CoopGeneratedRun.start(123456789L,first,second)){
                    int center=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedCastSmoke.fixture(r,seat);
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int width=r.floor.width(),origin=center-2,between=center-1;
                    h.pos=origin;p.pos=wall?center-width:origin-width;r.floor.occupyCell(h);r.floor.occupyCell(p);
                    if(wall){
                        com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(between,
                                com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WALL);
                        // Actual MindVision reveals the intended enemy beyond
                        // known terrain; no wall bypass is permissible.
                        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(h,
                                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision.class,120f);
                    }
                    Rat visible=(Rat)Actor.findChar(center);
                    visible.HP=visible.HT=5000;visible.state=visible.PASSIVE;PrivateGroundNeutralSmoke.delay(visible);
                    Char blocker=null;
                    if(ward){
                        Wand pw=PrivateGroundPlacementSmoke.collect(p,
                                new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding(),0);
                        r.party.refreshVision();PrivateGroundNeutralSmoke.align(r,p);
                        PrivateGroundNeutralSmoke.actualFixtureZap(r,p,pw,between);
                        blocker=Actor.findChar(between);
                        check(blocker instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward
                                &&((com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward)blocker).summonOwner()==p,
                                "actual second seat owns real intercepting Ward");
                        blocker.HP=blocker.HT=5000;PrivateGroundNeutralSmoke.delay((Mob)blocker);
                    }else if(!empty&&!wall){
                        blocker=PrivateGroundNeutralSmoke.rat(r,between);
                        if(invalid){
                            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(blocker,
                                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark.class);
                            check(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark.hasUnportedMark(blocker),
                                    "explicit invalid-mark diagnostic does not create a lawful production talent");
                        }
                    }
                    if(hidden)PrivateGroundNeutralSmoke.invisible(blocker);
                    Wand wand=prepareWand(h,staff);r.party.refreshVision();PrivateGroundNeutralSmoke.align(r,h);
                    check(h.fieldOfView[center]&&h.fieldOfView[between]&&p.fieldOfView[center]&&p.fieldOfView[between]
                            &&(blocker==null||r.party.nativeActorDisclosed(blocker,h.fieldOfView)!=hidden)
                            &&new Ballistica(origin,center,Ballistica.MAGIC_BOLT).collisionPos==(wall?origin:empty?center:between),
                            "actual original native visible aim and raw ray collision fixture");
                    check(wand.coopCanZap(h,center)==accepted,"native visible target acceptance matches disclosed path");
                    if(hard&&(hidden||empty))check(!wand.coopCanZap(h,between),"raw hidden/empty intended actor never targetable");
                    int visibleHP=visible.HP,blockerHP=blocker==null?0:blocker.HP,charge=wand.curCharges;long spend=h.actionSpendCount();
                    int effective=wand.buffedLvl();check(magic(h)==null&&magic(p)==null,"no manufactured magic charge");
                    proof.set(new int[]{center,between,visible.id(),blocker==null?-1:blocker.id(),charge,effective});
                    ready.countDown();server.serve(r);
                    check(wand.curCharges==charge-(accepted?1:0)&&h.actionSpendCount()==spend+(accepted?1:0),
                            "actual original physical charge and actor timing, one or zero");
                    check((empty&&damages?visible.HP<visibleHP:visible.HP==visibleHP),"visible enemy is only hit on actual unobstructed native ray");
                    if(blocker!=null)check((damages?blocker.HP<blockerHP:blocker.HP==blockerHP),
                            "actual hidden hostile hit or protected/invalid obstruction consumes but receives no delivery");
                    check(damages?magic(h)!=null&&magic(h).target==h&&magic(h).level()==effective:magic(h)==null,
                            "native MagicCharge only follows actual eligible impact and exact caster");
                    check(magic(p)==null&&p.HP==p.HT,"peer never receives own caster buff or unintended damage");
                    if(savedPath!=null){
                        check(hard&&hidden&&damages,"save actual successful private intercepted shot only");
                        com.watabou.utils.Bundle saved=r.checkpoint();saved.put("missile_fixture",new int[]{seat,staff?1:0,
                                center,between,visible.id(),blocker.id(),visible.HP,blocker.HP,wand.curCharges,magic(h).level()});
                        try(CoopRoomStore room=new CoopRoomStore(savedPath)){room.write(saved);}
                    }
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"private-native-missile-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"native private missile fixture ready");
                if(failure.get()!=null)throw new AssertionError("native private missile fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;int[] q=proof.get();
                    CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    JsonValue w=PrivateDirectTargetSmoke.wand(h.f(),itemType(staff));
                    check(h.f().getBoolean("privateVision")==hard&&w.getBoolean("zapAllowed")&&w.getString("zapAim").equals("ENEMY")
                            &&w.getInt("wandCharges")==q[4]&&PrivateDirectTargetSmoke.entity(h,q[2])!=null
                            &&PrivateDirectTargetSmoke.entity(p,q[2])!=null,"same physical enemy aim and disclosed selected target");
                    if(q[3]>=0)check((PrivateDirectTargetSmoke.entity(h,q[3])==null)==hidden
                            &&(PrivateDirectTargetSmoke.entity(p,q[3])==null)==hidden,
                            "both sockets actually omit invisible native obstruction");
                    if(hard&&(hidden||empty))deny(a,b,seat,staff,q[1]);
                    if(accepted)cast(a,b,seat,staff,q[0],empty?q[0]:q[1]);
                    else deny(a,b,seat,staff,q[0]);
                }
                System.out.println("PASS original private missile path seat="+seat+" hard="+hard+" staff="+staff+" mode="+mode);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("native private missile authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    /** Actual unseen interception, native MagicCharge and physical wand custody
     * survive a fresh JVM checkpoint and both clients reconnect. */
    public static final class PrivateMissileRestoreSmoke {
        public static void main(String[] args)throws Exception{
            java.nio.file.Path path=Paths.get(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> proof=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-missile-restore-"),"0.3.2fix1",1006);
                try(CoopRoomStore room=new CoopRoomStore(path)){
                    com.watabou.utils.Bundle saved=room.read();int[] q=saved.getIntArray("missile_fixture");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restoreVisionDiagnostic(saved)){
                        int seat=q[0];boolean staff=q[1]==1;
                        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Wand w=PrivateMissilePathSmoke.wand(h,staff);
                        Char visible=(Char)Actor.findById(q[4]),blocker=(Char)Actor.findById(q[5]);
                        com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile.MagicCharge buff=PrivateMissilePathSmoke.magic(h);
                        check(r.party.privateVision()&&r.party.ownerOf(w)==h&&w.curCharges==q[8]&&w.coopAimAllowed(h)
                                &&buff!=null&&buff.target==h&&buff.level()==q[9]&&PrivateMissilePathSmoke.magic(p)==null,
                                "actual physical owner, charge and caster-only native MagicCharge restored");
                        check(visible!=null&&blocker!=null&&visible.pos==q[2]&&blocker.pos==q[3]
                                &&visible.HP==q[6]&&blocker.HP==q[7]&&visible.HP>blocker.HP
                                &&r.party.nativeActorDisclosed(visible,h.fieldOfView)
                                &&!r.party.nativeActorDisclosed(blocker,h.fieldOfView)&&w.coopCanZap(h,q[2]),
                                "actual first original damage was only hidden interceptor and future intended aim is lawful");
                        long spend=h.actionSpendCount();proof.set(q);ready.countDown();server.serve(r);
                        check(w.curCharges==q[8]-1&&h.actionSpendCount()==spend+1
                                &&visible.HP==q[6]&&blocker.HP<q[7]
                                &&PrivateMissilePathSmoke.magic(h)!=null&&PrivateMissilePathSmoke.magic(h).target==h
                                &&PrivateMissilePathSmoke.magic(p)==null,"same actual paid missile behavior on next call after restart");
                    }
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"private-native-missile-restored-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"restored private missile fixture ready");
                if(failure.get()!=null)throw new AssertionError("restored private missile fixture failed",failure.get());
                int[] q=proof.get();int seat=q[0];boolean staff=q[1]==1;
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    check(PrivateDirectTargetSmoke.wand(h.f(),PrivateMissilePathSmoke.itemType(staff)).getInt("wandCharges")==q[8]
                            &&PrivateDirectTargetSmoke.entity(h,q[4])!=null&&PrivateDirectTargetSmoke.entity(p,q[4])!=null
                            &&PrivateDirectTargetSmoke.entity(h,q[5])==null&&PrivateDirectTargetSmoke.entity(p,q[5])==null,
                            "actual charge receipt and invisible intercept remain private over reconnected sockets");
                    PrivateMissilePathSmoke.deny(a,b,seat,staff,q[3]);
                    PrivateMissilePathSmoke.cast(a,b,seat,staff,q[2],q[3]);
                }
                System.out.println("PASS restored original private missile seat="+seat+" staff="+staff);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("restored missile authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }


    /** Private native optical ray: its actual stopping point governs mapping,
     * secret discovery and impact. Physical charge and Light are not copied to
     * a partner outside the ray's genuine view. */
    public static final class PrivatePrismaticPathSmoke {
        private static final String TYPE="WandOfPrismaticLight";
        private static int geometry(com.shatteredpixel.shatteredpixeldungeon.levels.Level floor){
            int width=floor.width(),height=floor.height();
            for(int y=4;y<height-4;y++)for(int x=4;x<width-5;x++){
                int center=x+y*width;boolean safe=true;
                for(int dy=-3;dy<=3;dy++)for(int dx=-3;dx<=4;dx++){
                    int c=center+dy*width+dx;
                    if(floor.getTransition(c)!=null||floor.heaps.get(c)!=null||floor.plants.get(c)!=null
                            ||floor.traps.get(c)!=null||Actor.findChar(c)!=null||floor.mapped[c])safe=false;
                }
                if(!safe)continue;
                for(int dy=-3;dy<=3;dy++)for(int dx=-3;dx<=4;dx++)
                    tile(center+dy*width+dx,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY);
                floor.cleanWalls();return center;
            }
            throw new AssertionError("no native clean fixture rectangle");
        }
        private static void tile(int cell,int terrain){
            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(cell,terrain);
        }
        private static void secrets(com.shatteredpixel.shatteredpixeldungeon.levels.Level level,int near,int far){
            level.setTrap(new com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrippingTrap(),near).hide();
            tile(near,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.SECRET_TRAP);
            tile(far,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.SECRET_DOOR);
            level.cleanWalls();
            check(level.discoverable[near]&&level.discoverable[far]&&level.hiddenTrapAt(near)
                    &&!level.mapped[near]&&!level.mapped[far],"original hidden trap and door at distinct ray distances");
        }
        private static boolean[] mapped(CoopGeneratedRun r,int seat)throws Exception{
            java.lang.reflect.Method m=com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.class
                    .getDeclaredMethod("personalMapped",int.class);
            m.setAccessible(true);return (boolean[])m.invoke(r.party,seat);
        }
        private static void assertMapping(CoopGeneratedRun r,int seat,int near,int far,boolean accepted,boolean reaches)throws Exception{
            boolean[] own=mapped(r,seat),peer=mapped(r,1-seat);
            check(own[near]==accepted&&own[far]==reaches&&!peer[near]&&!peer[far]
                    &&r.floor.mapped[near]==accepted&&r.floor.mapped[far]==reaches,
                    "actual original ray maps only traversed cells for actual owner");
            check(r.floor.traps.get(near).visible==accepted
                    &&r.floor.map[near]==(accepted?com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.TRAP:
                        com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.SECRET_TRAP)
                    &&r.floor.map[far]==(reaches?com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.DOOR:
                        com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.SECRET_DOOR),
                    "native secret trap and door discovery stops at actual impact radius");
        }
        private static boolean lit(Hero h){return h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light.class)!=null;}
        private static void cast(Remote a,Remote b,int seat,int aim,int impact,int near,int far,boolean hard)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b,p=seat==0?b:a;
            int id=player(h.f(),seat).getInt("id");JsonValue w=PrivateDirectTargetSmoke.wand(h.f(),TYPE);
            int charge=w.getInt("wandCharges");long rev=h.f().getLong("revision");float before=player(h.f(),seat).getFloat("nextTime");
            int priorNear=p.f().get("terrain").getInt(near),priorFar=p.f().get("terrain").getInt(far);
            long seq=h.client.submit(Kind.ZAP_WAND,w.getInt("handle"),aim);
            await(()->h.rejected(seq)||h.event(id,"ZAP_WAND",rev)!=null,a,b);
            check(h.event(id,"ZAP_WAND",rev)!=null,"legitimate original optical ray accepted");
            JsonValue own=PrivateDirectTargetSmoke.exact(h,id,rev),e=own.get("event");
            long revision=own.getLong("revision"),action=e.getLong("actionId");
            await(()->PrivateAreaTargetSmoke.committed(p,revision,action)!=null&&h.ack(seq,true),a,b);
            JsonValue peer=PrivateAreaTargetSmoke.committed(p,revision,action),ep=peer.get("event");
            check(e.getLong("inputSequence")==seq&&ep.getLong("inputSequence")==-1&&e.getInt("targetCell")==aim
                    &&e.getInt("targetId")==-1&&Math.abs(player(own,seat).getFloat("nextTime")-before-1f)<.001f
                    &&PrivateDirectTargetSmoke.wand(own,TYPE).getInt("wandCharges")==charge-1
                    &&own.get("terrain").getInt(near)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.TRAP
                    &&(own.get("terrain").getInt(far)==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.DOOR)==(aim==impact),
                    "one genuine physical effect, original tick and mapped trap/door on caster wire");
            JsonValue trace=e.get("castTrace");
            check(trace.size>=2&&trace.getInt(trace.size-1)==impact,"actual ray trace ends at actual original impact");
            if(ep.getInt("actorId")==0){
                check(hard&&"WORLD".equals(ep.getString("type"))&&ep.getInt("from")==-1&&ep.getInt("to")==-1
                        &&ep.getInt("targetId")==-1&&ep.getInt("targetCell")==-1&&ep.get("castTrace").size==0
                        &&ep.getInt("castColor")==0,"unseen caster's committed event is genuinely anonymous");
            }else{
                for(JsonValue c:ep.get("castTrace"))check(peer.getString("renderFov").charAt(c.asInt())=='1',
                        "no peer leak through optical ray");
            }
            boolean peerNear=peer.getString("renderFov").charAt(near)=='1',peerFar=peer.getString("renderFov").charAt(far)=='1';
            if(hard){
                check(peer.get("terrain").getInt(near)==(peerNear?com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.TRAP:priorNear),
                        "peer optical discovery is private unless legitimately perceived");
                int expectedFar=peerFar?(aim==impact?com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.DOOR:
                        com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WALL):priorFar;
                check(peer.get("terrain").getInt(far)==expectedFar,"peer distant secret remains independent");
            }else check(peer.get("terrain").getInt(near)==own.get("terrain").getInt(near)
                    &&peer.get("terrain").getInt(far)==own.get("terrain").getInt(far),"ordinary cooperative mapping still shared");
        }
        private static void deny(Remote a,Remote b,int seat,int cell)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b;
            PrivateDirectTargetSmoke.denied(a,b,h,cell,PrivateDirectTargetSmoke.wand(h.f(),TYPE).getInt("handle"),
                    TYPE,player(h.f(),seat).getInt("id"));
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean hard=Boolean.parseBoolean(args[1]);String mode=args[2];
            boolean empty=mode.equals("empty"),hidden=mode.startsWith("hidden"),ward=mode.endsWith("ward"),
                    invalid=mode.equals("hidden-invalid-mark"),wall=mode.equals("wall");
            boolean accepted=empty||hard&&hidden,damage=accepted&&!ward&&!invalid;
            java.nio.file.Path path=args.length>3?Paths.get(args[3]):null;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> proof=new AtomicReference<>();
            java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-light-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=hard?CoopGeneratedRun.startVisionDiagnostic(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR):
                        CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                    for(Mob m:r.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                    int aim=geometry(r.floor),width=r.floor.width(),origin=aim-2,between=aim-1,near=between+width,far=aim+1+width;
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    h.pos=origin;p.pos=ward?origin-width:origin-2*width;
                    r.floor.occupyCell(h);r.floor.occupyCell(p);
                    Char blocker=null;
                    if(ward){
                        Wand pw=PrivateGroundPlacementSmoke.collect(p,
                                new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding(),0);
                        r.party.refreshVision();PrivateGroundNeutralSmoke.align(r,p);
                        PrivateGroundNeutralSmoke.actualFixtureZap(r,p,pw,between);blocker=Actor.findChar(between);
                        check(blocker instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward
                                &&((com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward)blocker).summonOwner()==p,
                                "actual peer owns native optical blocker");
                        blocker.HP=blocker.HT=5000;PrivateGroundNeutralSmoke.delay((Mob)blocker);
                        p.pos=origin-2*width;r.floor.occupyCell(p);
                    }else if(!empty&&!wall){
                        blocker=PrivateGroundNeutralSmoke.rat(r,between);
                        if(invalid)com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(blocker,
                                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark.class);
                    }
                    if(hidden)PrivateGroundNeutralSmoke.invisible(blocker);
                    for(int dx=-3;dx<=4;dx++)tile(aim-width+dx,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WALL);
                    if(wall){
                        tile(between,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WALL);
                        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(h,
                                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision.class,120f);
                    }
                    secrets(r.floor,near,far);
                    Rat visible=PrivateGroundNeutralSmoke.rat(r,aim);
                    r.floor.viewDistance=h.viewDistance=p.viewDistance=5;
                    Wand w=PrivateGroundPlacementSmoke.collect(h,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfPrismaticLight(),3);
                    w.curCharges=3;w.partialCharge=0f;
                    r.party.refreshVision();PrivateGroundNeutralSmoke.align(r,h);
                    check(h.fieldOfView[aim]&&h.fieldOfView[between]&&!lit(h)&&!lit(p)
                            &&(ward||!p.fieldOfView[origin]&&!p.fieldOfView[near]&&!p.fieldOfView[far])
                            &&(blocker==null||r.party.nativeActorDisclosed(blocker,h.fieldOfView)!=hidden),
                            "actual optical aim and separated geometric view");
                    check(new Ballistica(origin,aim,Ballistica.MAGIC_BOLT).collisionPos==(wall?origin:empty?aim:between)
                            &&w.coopCanZap(h,aim)==accepted,"original real collision and private admission");
                    assertMapping(r,seat,near,far,false,false);
                    int charge=w.curCharges,vhp=visible.HP,bhp=blocker==null?0:blocker.HP;long spend=h.actionSpendCount();
                    proof.set(new int[]{aim,between,near,far,visible.id(),blocker==null?-1:blocker.id()});ready.countDown();server.serve(r);
                    check(w.curCharges==charge-(accepted?1:0)&&h.actionSpendCount()==spend+(accepted?1:0)
                            &&lit(h)==accepted&&!lit(p),"actual one paid ray and owner-only native Light");
                    assertMapping(r,seat,near,far,accepted,accepted&&empty);
                    check(empty&&damage?visible.HP<vhp:visible.HP==vhp,"native unobstructed optical damage only");
                    if(blocker!=null)check(damage?blocker.HP<bhp:blocker.HP==bhp
                            &&blocker.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness.class)==null,
                            "native hidden eligible hit; protected or invalid blocker receives no hostile delivery");
                    if(path!=null){
                        check(accepted&&hidden&&damage,"save the actual successful native intercepted ray only");
                        com.watabou.utils.Bundle saved=r.checkpoint();saved.put("light_fixture",new int[]{seat,aim,between,near,far,
                                visible.id(),blocker.id(),visible.HP,blocker.HP,w.curCharges});
                        try(CoopRoomStore room=new CoopRoomStore(path)){room.write(saved);}
                    }
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"private-native-light-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"native optical fixture ready");
                if(failure.get()!=null)throw new AssertionError("optical fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b,p=seat==0?b:a;int[] q=proof.get();CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    JsonValue w=PrivateDirectTargetSmoke.wand(h.f(),TYPE);
                    check(w.getBoolean("zapAllowed")&&"ENEMY".equals(w.getString("zapAim"))&&PrivateDirectTargetSmoke.entity(h,q[4])!=null
                            &&(q[5]<0|| (PrivateDirectTargetSmoke.entity(h,q[5])==null)==hidden),
                            "actual known enemy aim and no invisible actor disclosure");
                    if(hard&&(hidden||empty))deny(a,b,seat,q[1]);
                    if(accepted)cast(a,b,seat,q[0],empty?q[0]:q[1],q[2],q[3],hard);
                    else deny(a,b,seat,q[0]);
                }
                System.out.println("PASS original private optical ray seat="+seat+" hard="+hard+" mode="+mode);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("optical authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    public static final class PrivatePrismaticRestoreSmoke {
        public static void main(String[] args)throws Exception{
            java.nio.file.Path path=Paths.get(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> proof=new AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-light-restore-"),"0.3.2fix1",1006);
                try(CoopRoomStore room=new CoopRoomStore(path)){
                    com.watabou.utils.Bundle saved=room.read();int[] q=saved.getIntArray("light_fixture");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restoreVisionDiagnostic(saved)){
                        Hero h=r.party.heroes()[q[0]],p=r.party.heroes()[1-q[0]];
                        Wand w=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfPrismaticLight.class);
                        Char target=(Char)Actor.findById(q[5]),hidden=(Char)Actor.findById(q[6]);
                        PrivatePrismaticPathSmoke.assertMapping(r,q[0],q[3],q[4],true,false);
                        check(w!=null&&r.party.ownerOf(w)==h&&w.curCharges==q[9]&&PrivatePrismaticPathSmoke.lit(h)
                                &&!PrivatePrismaticPathSmoke.lit(p)&&target!=null&&hidden!=null&&target.HP==q[7]&&hidden.HP==q[8]
                                &&target.HP>hidden.HP&&!r.party.nativeActorDisclosed(hidden,h.fieldOfView)&&w.coopCanZap(h,q[1]),
                                "fresh JVM retains owner light, physical wand and actual occlusion damage");
                        long spend=h.actionSpendCount();proof.set(q);ready.countDown();server.serve(r);
                        PrivatePrismaticPathSmoke.assertMapping(r,q[0],q[3],q[4],true,false);
                        check(w.curCharges==q[9]-1&&h.actionSpendCount()==spend+1&&target.HP==q[7]&&hidden.HP<q[8]
                                &&PrivatePrismaticPathSmoke.lit(h)&&!PrivatePrismaticPathSmoke.lit(p),
                                "actual second intercepted original ray after restart");
                    }
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"private-native-light-restored-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"restored optical fixture ready");
                if(failure.get()!=null)throw new AssertionError("restored optical fixture failed",failure.get());
                int[] q=proof.get();
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=q[0]==0?a:b,p=q[0]==0?b:a;CoopFreerunnerNetworkSmoke.due(a,b,q[0]);
                    check(PrivateDirectTargetSmoke.wand(h.f(),PrivatePrismaticPathSmoke.TYPE).getInt("wandCharges")==q[9]
                            &&h.f().get("terrain").getInt(q[3])==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.TRAP
                            &&p.f().get("terrain").getInt(q[3])!=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.TRAP
                            &&PrivateDirectTargetSmoke.entity(h,q[5])!=null&&PrivateDirectTargetSmoke.entity(h,q[6])==null,
                            "private discovery and charge are restored on actual two reconnected sockets");
                    PrivatePrismaticPathSmoke.deny(a,b,q[0],q[2]);
                    PrivatePrismaticPathSmoke.cast(a,b,q[0],q[1],q[2],q[3],q[4],true);
                }
                System.out.println("PASS restored original private optical ray seat="+q[0]);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("restored optical authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    /** No-party headless native effect regression uses the existing explicit
     * cast API (not the physical GUI input). Both hostile and allied native
     * intermediate impacts retain original single-player damage/map behavior. */
    public static final class PrismaticSoloEffectSmoke {
        public static void main(String[] args)throws Exception{
            boolean ally=Boolean.parseBoolean(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-solo-light-"),"0.3.2fix1",1006);
            com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.selectedClass=HeroClass.WARRIOR;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.seed=123456789L;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.daily=com.shatteredpixel.shatteredpixeldungeon.Dungeon.dailyReplay=false;
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.customSeedText="";
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.init();
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth=1;
            com.shatteredpixel.shatteredpixeldungeon.levels.Level floor=com.shatteredpixel.shatteredpixeldungeon.Dungeon.newLevel();
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.installCoopInitialLevel(floor);
            check(com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active()==null,"genuine no-party native world");
            Hero h=com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;
            for(Mob m:floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
            int aim=PrivatePrismaticPathSmoke.geometry(floor),width=floor.width(),between=aim-1,near=between+width,far=aim+1+width;
            h.pos=aim-2;floor.occupyCell(h);floor.viewDistance=h.viewDistance=5;
            PrivatePrismaticPathSmoke.secrets(floor,near,far);
            Rat target=new Rat(),blocker=new Rat();target.pos=aim;blocker.pos=between;
            target.HP=target.HT=blocker.HP=blocker.HT=5000;target.state=target.PASSIVE;blocker.state=blocker.PASSIVE;
            if(ally)blocker.alignment=Char.Alignment.ALLY;
            floor.mobs.add(target);floor.mobs.add(blocker);Actor.add(target);Actor.add(blocker);
            PrivateGroundNeutralSmoke.invisible(blocker);
            AtomicReference<Wand.CastOutcome> result=new AtomicReference<>();
            Wand w=new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfPrismaticLight();
            check(!PrivatePrismaticPathSmoke.lit(h)&&new Ballistica(h.pos,aim,Ballistica.MAGIC_BOLT).collisionPos==between,
                    "actual solo native early obstruction");
            w.cast(new Wand.CastContext(h,3,aim,1,h.lvl,0,new Wand.EffectState(),null,result::set));
            check(result.get()==Wand.CastOutcome.COMPLETED&&blocker.HP<5000&&target.HP==5000
                    &&floor.mapped[near]&&!floor.mapped[far]&&floor.traps.get(near).visible&&PrivatePrismaticPathSmoke.lit(h)
                    &&floor.map[far]==com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.SECRET_DOOR
                    &&com.shatteredpixel.shatteredpixeldungeon.actors.CoopParty.active()==null,
                    "native no-party original effect preserved, including allied early collision");
            System.out.println("PASS original no-party optical effect ally="+ally);
        }
    }

    /** Exactly the original conversion or debuff, not a replayed synthetic
     * summon. Hidden earlier native obstructions can be reached by a paid ray
     * only when the intended enemy is already lawfully selectable. */
    public static final class PrivateCorruptionPathSmoke {
        private static final String TYPE="WandOfCorruption";
        private static com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero conversionOwner(Char c){
            return com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption.ownerFor(c);
        }
        private static boolean negative(Char c){
            for(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff buff:c.buffs())
                if(buff.type==com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.buffType.NEGATIVE
                        &&!(buff instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark))return true;
            return false;
        }
        private static void cast(Remote a,Remote b,int seat,int aim,int impact)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b,p=seat==0?b:a;
            int actor=player(h.f(),seat).getInt("id");JsonValue w=PrivateDirectTargetSmoke.wand(h.f(),TYPE);
            int before=w.getInt("wandCharges");long rev=h.f().getLong("revision");float time=player(h.f(),seat).getFloat("nextTime");
            long seq=h.client.submit(Kind.ZAP_WAND,w.getInt("handle"),aim);
            await(()->h.rejected(seq)||h.event(actor,"ZAP_WAND",rev)!=null,a,b);
            check(h.event(actor,"ZAP_WAND",rev)!=null,"actual original corruption ray accepted");
            await(()->p.event(actor,"ZAP_WAND",rev)!=null&&h.ack(seq,true),a,b);
            JsonValue own=PrivateDirectTargetSmoke.exact(h,actor,rev),peer=PrivateDirectTargetSmoke.exact(p,actor,rev);
            JsonValue e=own.get("event"),ep=peer.get("event");
            check(e.getLong("actionId")==ep.getLong("actionId")&&e.getLong("inputSequence")==seq
                    &&ep.getLong("inputSequence")==-1&&Math.abs(player(own,seat).getFloat("nextTime")-time-1f)<.001f
                    &&PrivateDirectTargetSmoke.wand(own,TYPE).getInt("wandCharges")==before-1,
                    "one exact physical charge and original one tick on same TCP receipt");
            for(JsonValue f:new JsonValue[]{own,peer}){
                JsonValue event=f.get("event"),trace=event.get("castTrace");
                check(event.getInt("targetId")==-1&&event.getInt("targetCell")==aim&&trace.size>=2
                        &&trace.getInt(trace.size-1)==impact,"original ray and disclosed coordinate, no hidden actor identity");
                for(JsonValue c:trace)check(f.getString("renderFov").charAt(c.asInt())=='1',"disclosed trace only");
            }
        }
        private static void deny(Remote a,Remote b,int seat,int cell)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b;
            PrivateDirectTargetSmoke.denied(a,b,h,cell,PrivateDirectTargetSmoke.wand(h.f(),TYPE).getInt("handle"),TYPE,
                    player(h.f(),seat).getInt("id"));
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean hard=Boolean.parseBoolean(args[1]);String mode=args[2];
            boolean empty=mode.equals("empty"),hidden=mode.startsWith("hidden"),ward=mode.endsWith("ward"),
                    invalid=mode.equals("hidden-invalid-mark"),wall=mode.equals("wall"),resistant=mode.endsWith("resistant"),immune=mode.endsWith("immune");
            boolean accepted=empty||hard&&hidden,eligible=accepted&&!ward&&!invalid,convert=eligible&&!resistant&&!immune;
            java.nio.file.Path path=args.length>3?Paths.get(args[3]):null;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> proof=new AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-corruption-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=hard?CoopGeneratedRun.startVisionDiagnostic(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR):
                        CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                    int aim=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedCastSmoke.fixture(r,seat);
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int width=r.floor.width(),origin=aim-2,between=aim-1;
                    h.pos=origin;p.pos=wall?aim-width:origin-width;r.floor.occupyCell(h);r.floor.occupyCell(p);
                    Rat target=(Rat)Actor.findChar(aim);target.HP=1;target.HT=50;target.EXP=2;target.maxLvl=10;
                    target.state=target.PASSIVE;PrivateGroundNeutralSmoke.delay(target);
                    Char blocker=null;
                    if(ward){
                        Wand pw=PrivateGroundPlacementSmoke.collect(p,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding(),0);
                        r.party.refreshVision();PrivateGroundNeutralSmoke.align(r,p);
                        PrivateGroundNeutralSmoke.actualFixtureZap(r,p,pw,between);blocker=Actor.findChar(between);
                        check(blocker instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward
                                &&((com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward)blocker).summonOwner()==p,
                                "actual native Ward and physical other owner");
                        blocker.HP=blocker.HT=5000;PrivateGroundNeutralSmoke.delay((Mob)blocker);
                    }else if(!empty&&!wall){
                        Rat b;
                        if(immune){
                            b=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FetidRat();
                            b.pos=between;b.HP=1;b.state=b.PASSIVE;r.floor.mobs.add(b);Actor.addDelayed(b,120f);
                            check(b.isImmune(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption.class)
                                    &&b.properties().contains(Char.Property.MINIBOSS),"original quest miniboss native Corruption immunity");
                        }else{
                            b=PrivateGroundNeutralSmoke.rat(r,between);b.HT=50;b.HP=resistant?50:1;b.EXP=2;b.maxLvl=10;
                        }
                        blocker=b;
                        if(invalid){
                            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(blocker,
                                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark.class);
                            check(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark.hasUnportedMark(blocker),
                                    "explicit invalid native mark diagnostic");
                        }
                    }
                    if(hidden)PrivateGroundNeutralSmoke.invisible(blocker);
                    if(wall){
                        com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(between,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WALL);
                        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(h,
                                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision.class,120f);
                    }
                    Wand w=PrivateGroundPlacementSmoke.collect(h,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfCorruption(),immune?9:6);
                    w.curCharges=3;w.partialCharge=0f; r.party.refreshVision();PrivateGroundNeutralSmoke.align(r,h);
                    check(h.fieldOfView[aim]&&h.fieldOfView[between]&&p.fieldOfView[aim]
                            &&(blocker==null||r.party.nativeActorDisclosed(blocker,h.fieldOfView)!=hidden)
                            &&new Ballistica(origin,aim,Ballistica.MAGIC_BOLT).collisionPos==(wall?origin:empty?aim:between)
                            &&w.coopCanZap(h,aim)==accepted,"actual direct native ray and private target acceptance");
                    check(!negative(target)&&(blocker==null||!negative(blocker))&&conversionOwner(target)==null
                            &&(blocker==null||conversionOwner(blocker)==null),"no manufactured native effect");
                    int expH=h.exp,expP=p.exp,kills=com.shatteredpixel.shatteredpixeldungeon.Statistics.enemiesSlain,
                            charge=w.curCharges,blockHP=blocker==null?0:blocker.HP;long spend=h.actionSpendCount();
                    Char impact=empty?target:blocker;
                    proof.set(new int[]{aim,between,target.id(),blocker==null?-1:blocker.id()});ready.countDown();server.serve(r);
                    check(w.curCharges==charge-(accepted?1:0)&&h.actionSpendCount()==spend+(accepted?1:0),
                            "actual original charge and actor spend iff paid cast");
                    check(h.exp==expH+(convert?2:0)&&p.exp==expP+(convert?2:0)
                            &&com.shatteredpixel.shatteredpixeldungeon.Statistics.enemiesSlain==kills+(convert?1:0),
                            "actual conversion yields exactly one shared native experience opportunity only");
                    if(convert)check(impact.alignment==Char.Alignment.ALLY&&conversionOwner(impact)==h
                            &&impact.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption.class)!=null
                            &&impact.HP>1,"actual native healing and allied conversion, owned by real caster");
                    else if(eligible){
                        check(impact.alignment==Char.Alignment.ENEMY&&conversionOwner(impact)==null&&negative(impact)
                                &&impact.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption.class)==null
                                &&(immune?impact.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom.class)!=null:
                                    impact.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom.class)==null),
                                "actual native resistant debuff or native miniboss Doom, no conversion reward");
                    }
                    if(!empty||!accepted)check(target.alignment==Char.Alignment.ENEMY&&target.HP==1&&!negative(target)
                            &&conversionOwner(target)==null,"selected visible target never receives phantom impact");
                    if(!eligible&&blocker!=null)check(blocker.HP==blockHP&&!negative(blocker)&&conversionOwner(blocker)==null,
                            "protected/invalid/visible obstruction never receives unauthorized debuff or conversion");
                    if(path!=null){
                        check(hard&&hidden&&convert&&!r.party.nativeActorDisclosed(impact,h.fieldOfView),
                                "actual persistent unseen native ally created by paid prior conversion");
                        com.watabou.utils.Bundle saved=r.checkpoint();saved.put("corrupt_fixture",new int[]{seat,aim,between,
                                target.id(),blocker.id(),h.exp,p.exp,com.shatteredpixel.shatteredpixeldungeon.Statistics.enemiesSlain,w.curCharges});
                        try(CoopRoomStore room=new CoopRoomStore(path)){room.write(saved);}
                    }
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"private-native-corruption-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"native corruption fixture ready");
                if(failure.get()!=null)throw new AssertionError("corruption fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b;int[] q=proof.get();CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    JsonValue w=PrivateDirectTargetSmoke.wand(h.f(),TYPE);
                    check(w.getBoolean("zapAllowed")&&"ENEMY".equals(w.getString("zapAim"))
                            &&PrivateDirectTargetSmoke.entity(h,q[2])!=null
                            &&(q[3]<0||(PrivateDirectTargetSmoke.entity(h,q[3])==null)==hidden),
                            "known physical original wand and actor disclosure");
                    if(hard&&(hidden||empty))deny(a,b,seat,q[1]);
                    if(accepted)cast(a,b,seat,q[0],empty?q[0]:q[1]);
                    else deny(a,b,seat,q[0]);
                }
                System.out.println("PASS native private corruption seat="+seat+" hard="+hard+" mode="+mode);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("corruption authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    /** The original invisible ally and actual conversion owner survive a fresh
     * JVM. A second paid ray stops at that ally, but cannot convert/reward it
     * again or hit the visible enemy through its real body. */
    public static final class PrivateCorruptionRestoreSmoke {
        public static void main(String[] args)throws Exception{
            java.nio.file.Path path=Paths.get(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> proof=new AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-corruption-restore-"),"0.3.2fix1",1006);
                try(CoopRoomStore room=new CoopRoomStore(path)){
                    com.watabou.utils.Bundle saved=room.read();int[] q=saved.getIntArray("corrupt_fixture");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restoreVisionDiagnostic(saved)){
                        Hero h=r.party.heroes()[q[0]],p=r.party.heroes()[1-q[0]];
                        Wand w=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfCorruption.class);
                        Char target=(Char)Actor.findById(q[3]),ally=(Char)Actor.findById(q[4]);
                        check(w!=null&&r.party.ownerOf(w)==h&&w.curCharges==q[8]&&target!=null&&ally!=null
                                &&PrivateCorruptionPathSmoke.conversionOwner(ally)==h&&ally.alignment==Char.Alignment.ALLY
                                &&!r.party.nativeActorDisclosed(ally,h.fieldOfView)&&w.coopCanZap(h,q[1])
                                &&h.exp==q[5]&&p.exp==q[6]&&com.shatteredpixel.shatteredpixeldungeon.Statistics.enemiesSlain==q[7],
                                "exact conversion owner and once-only native progression from checkpoint");
                        long spend=h.actionSpendCount();proof.set(q);ready.countDown();server.serve(r);
                        check(w.curCharges==q[8]-1&&h.actionSpendCount()==spend+1
                                &&PrivateCorruptionPathSmoke.conversionOwner(ally)==h&&target.alignment==Char.Alignment.ENEMY
                                &&target.HP==1&&!PrivateCorruptionPathSmoke.negative(target)
                                &&h.exp==q[5]&&p.exp==q[6]&&com.shatteredpixel.shatteredpixeldungeon.Statistics.enemiesSlain==q[7],
                                "original paid ray at hidden allied body cannot repeat conversion rewards");
                    }
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"private-native-corruption-restored-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"restored corruption fixture ready");
                if(failure.get()!=null)throw new AssertionError("restored corruption fixture failed",failure.get());
                int[] q=proof.get();
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=q[0]==0?a:b,p=q[0]==0?b:a;CoopFreerunnerNetworkSmoke.due(a,b,q[0]);
                    check(PrivateDirectTargetSmoke.wand(h.f(),PrivateCorruptionPathSmoke.TYPE).getInt("wandCharges")==q[8]
                            &&PrivateDirectTargetSmoke.entity(h,q[3])!=null&&PrivateDirectTargetSmoke.entity(h,q[4])==null
                            &&PrivateDirectTargetSmoke.entity(p,q[4])==null,"restored invisible conversion remains hidden on actual two sockets");
                    PrivateCorruptionPathSmoke.deny(a,b,q[0],q[2]);PrivateCorruptionPathSmoke.cast(a,b,q[0],q[1],q[2]);
                }
                System.out.println("PASS restored private native corruption seat="+q[0]);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("restored corruption authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    /** Native support/hostile transfusion follows actual first impact, with
     * paid personal HP, real owner-specific Charm or heal/barrier. */
    public static final class PrivateTransfusionPathSmoke {
        private static final String TYPE="WandOfTransfusion";
        private static com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm charm(Char c){
            return c.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm.class);
        }
        private static void cast(Remote a,Remote b,int seat,int aim,int impact,int expectedSelfHP)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b,p=seat==0?b:a;
            int actor=player(h.f(),seat).getInt("id");JsonValue w=PrivateDirectTargetSmoke.wand(h.f(),TYPE);
            int before=w.getInt("wandCharges");long rev=h.f().getLong("revision");float time=player(h.f(),seat).getFloat("nextTime");
            long seq=h.client.submit(Kind.ZAP_WAND,w.getInt("handle"),aim);
            await(()->h.rejected(seq)||h.event(actor,"ZAP_WAND",rev)!=null,a,b);
            check(h.event(actor,"ZAP_WAND",rev)!=null,"actual native transfusion ray accepted");
            await(()->p.event(actor,"ZAP_WAND",rev)!=null&&h.ack(seq,true),a,b);
            JsonValue own=PrivateDirectTargetSmoke.exact(h,actor,rev),peer=PrivateDirectTargetSmoke.exact(p,actor,rev);
            JsonValue e=own.get("event"),ep=peer.get("event");
            check(e.getLong("actionId")==ep.getLong("actionId")&&e.getLong("inputSequence")==seq
                    &&ep.getLong("inputSequence")==-1&&Math.abs(player(own,seat).getFloat("nextTime")-time-1f)<.001f
                    &&PrivateDirectTargetSmoke.wand(own,TYPE).getInt("wandCharges")==before-1
                    &&player(own,seat).getInt("hp")==expectedSelfHP&&player(peer,seat).getInt("hp")==expectedSelfHP,
                    "one actual physical charge/clock and both sockets reflect real original self health cost");
            for(JsonValue f:new JsonValue[]{own,peer}){
                JsonValue event=f.get("event"),trace=event.get("castTrace");
                check(event.getInt("targetId")==-1&&event.getInt("targetCell")==aim&&trace.size>=2
                        &&trace.getInt(trace.size-1)==impact,"original ray stops at actual impact without hidden actor ID");
                for(JsonValue c:trace)check(f.getString("renderFov").charAt(c.asInt())=='1',"actual disclosed trace only");
            }
        }
        private static void deny(Remote a,Remote b,int seat,int cell)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b;
            PrivateDirectTargetSmoke.denied(a,b,h,cell,PrivateDirectTargetSmoke.wand(h.f(),TYPE).getInt("handle"),TYPE,
                    player(h.f(),seat).getInt("id"));
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean hard=Boolean.parseBoolean(args[1]);String mode=args[2];
            boolean empty=mode.equals("empty")||mode.equals("peer-target"),hidden=mode.startsWith("hidden"),
                    ward=mode.contains("ward"),invalid=mode.endsWith("invalid-mark"),wall=mode.equals("wall"),
                    undead=mode.endsWith("undead"),charmed=mode.endsWith("charmed"),full=mode.endsWith("full"),
                    peerAim=mode.endsWith("peer")||mode.equals("peer-target");
            boolean accepted=empty||hard&&hidden,delivery=accepted&&!invalid,healing=delivery&&(ward||charmed||empty&&peerAim);
            java.nio.file.Path path=args.length>3?Paths.get(args[3]):null;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> proof=new AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-transfusion-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=hard?CoopGeneratedRun.startVisionDiagnostic(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR):
                        CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                    int aim=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedCastSmoke.fixture(r,seat);
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int width=r.floor.width(),origin=aim-2,between=aim-1;
                    h.pos=origin;p.pos=wall?aim-width:origin-width;r.floor.occupyCell(h);r.floor.occupyCell(p);
                    Rat rat=(Rat)Actor.findChar(aim);Char target=rat;rat.HP=rat.HT=5000;rat.state=rat.PASSIVE;PrivateGroundNeutralSmoke.delay(rat);
                    h.HP=h.HT;p.HP=p.HT;
                    if(peerAim){rat.destroyWithoutRewards();p.pos=aim;r.floor.occupyCell(p);p.HP=5;target=p;}
                    Char blocker=null;
                    if(ward){
                        Wand pw=PrivateGroundPlacementSmoke.collect(p,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding(),0);
                        r.party.refreshVision();PrivateGroundNeutralSmoke.align(r,p);
                        PrivateGroundNeutralSmoke.actualFixtureZap(r,p,pw,between);blocker=Actor.findChar(between);
                        check(blocker instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward
                                &&((com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward)blocker).summonOwner()==p,
                                "actual other player's native summoned Ward");
                        blocker.HT=5000;blocker.HP=full?5000:4900;PrivateGroundNeutralSmoke.delay((Mob)blocker);
                    }else if(undead){
                        Mob sk=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton();
                        sk.pos=between;sk.HP=sk.HT=5000;sk.state=sk.PASSIVE;r.floor.mobs.add(sk);Actor.addDelayed(sk,120f);blocker=sk;
                        check(sk.properties().contains(Char.Property.UNDEAD),"actual undead native defender");
                    }else if(!empty&&!wall){
                        blocker=PrivateGroundNeutralSmoke.rat(r,between);
                        if(charmed){
                            blocker.HP=4900;
                            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm c=com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff
                                    .prolong(blocker,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm.class,120f);
                            c.object=h.id();c.ignoreHeroAllies=true;
                        }
                    }
                    if(invalid){
                        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(blocker,
                                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark.class);
                        check(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark.hasUnportedMark(blocker),"native invalid-mark diagnostic");
                    }
                    if(hidden)PrivateGroundNeutralSmoke.invisible(blocker);
                    if(wall){
                        com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(between,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WALL);
                        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(h,
                                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision.class,120f);
                    }
                    Wand w=PrivateGroundPlacementSmoke.collect(h,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfTransfusion(),2);
                    w.curCharges=3;w.partialCharge=0f;r.party.refreshVision();PrivateGroundNeutralSmoke.align(r,h);
                    check(!r.party.friendlyFire()&&h.fieldOfView[aim]&&h.fieldOfView[between]&&p.fieldOfView[aim]
                            &&(blocker==null||r.party.nativeActorDisclosed(blocker,h.fieldOfView)!=hidden)
                            &&new Ballistica(origin,aim,Ballistica.PROJECTILE).collisionPos==(wall?origin:empty?aim:between)
                            &&w.coopCanZap(h,aim)==accepted,"original native character aim and actual collision");
                    check(h.shielding()==0&&target.shielding()==0&&charm(target)==null
                            &&(blocker==null||blocker.shielding()==0)&&h.isAlive(),"no manufactured self shield or target healing");
                    int cost=Math.round(h.HT*.05f),amount=cost+3*w.buffedLvl(),hp=h.HP,peerHP=p.HP,thp=target.HP,
                            bhp=blocker==null?0:blocker.HP,charge=w.curCharges;
                    long spend=h.actionSpendCount();
                    Char impact=empty?target:blocker;int expectedSelf=hp-(healing?cost:0);
                    proof.set(new int[]{aim,between,target.id(),blocker==null?-1:blocker.id(),expectedSelf});ready.countDown();server.serve(r);
                    check(w.curCharges==charge-(accepted?1:0)&&h.actionSpendCount()==spend+(accepted?1:0)
                            &&h.HP==expectedSelf&&p.HP==peerHP+(empty&&peerAim&&healing?amount:0),
                            "actual owner health payment and real physical action cost, no cross-seat harm");
                    if(healing){
                        int initial=empty?thp:bhp;
                        check(impact.HP==Math.min(impact.HT,initial+amount)
                                &&impact.shielding()==Math.max(0,initial+amount-impact.HT)
                                &&h.shielding()==0,"native actual heal plus exact excess barrier and self cost");
                        if(ward)check(((com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward)impact).summonOwner()==p,
                                "healing does not steal actual ward owner");
                    }else if(delivery){
                        check(h.shielding()==5+w.buffedLvl(),"native eligible hostile impact grants caster-only barrier");
                        if(undead)check(impact.HP<bhp&&charm(impact)==null,"actual original undead damage rather than living charm");
                        else check(impact.HP==(empty?thp:bhp)&&charm(impact)!=null&&charm(impact).object==h.id()
                                &&charm(impact).ignoreHeroAllies,"actual native living charm belongs to real caster");
                    }else check(h.shielding()==0,"rejected or invalid actual impact cannot manufacture shield");
                    if(!empty||!accepted)check(target.HP==thp&&target.shielding()==0&&charm(target)==null,
                            "visible intended character did not receive phantom effect through blocker");
                    if(!delivery&&blocker!=null)check(blocker.HP==bhp&&blocker.shielding()==0
                            &&(charmed?charm(blocker)!=null&&charm(blocker).object==h.id():charm(blocker)==null),
                            "actual protected obstruction receives no unauthorized heal, charm or damage");
                    if(path!=null){
                        check(healing&&ward&&hidden&&!full,"save actual paid earlier heal to real invisible Ward only");
                        com.watabou.utils.Bundle saved=r.checkpoint();saved.put("transfusion_fixture",new int[]{seat,aim,between,
                                target.id(),blocker.id(),h.HP,p.HP,blocker.HP,w.curCharges,amount,cost});
                        try(CoopRoomStore room=new CoopRoomStore(path)){room.write(saved);}
                    }
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"private-native-transfusion-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"native transfusion fixture ready");
                if(failure.get()!=null)throw new AssertionError("transfusion fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b;int[] q=proof.get();CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    JsonValue w=PrivateDirectTargetSmoke.wand(h.f(),TYPE);
                    check(w.getBoolean("zapAllowed")&&"CHARACTER".equals(w.getString("zapAim"))
                            &&PrivateDirectTargetSmoke.entity(h,q[2])!=null
                            &&(q[3]<0||(PrivateDirectTargetSmoke.entity(h,q[3])==null)==hidden),
                            "actual private physical support action and actor disclosure");
                    if(hard&&(hidden||empty))deny(a,b,seat,q[1]);
                    if(accepted)cast(a,b,seat,q[0],empty?q[0]:q[1],q[4]);
                    else deny(a,b,seat,q[0]);
                }
                System.out.println("PASS native private transfusion seat="+seat+" hard="+hard+" mode="+mode);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("transfusion authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    public static final class PrivateTransfusionRestoreSmoke {
        public static void main(String[] args)throws Exception{
            java.nio.file.Path path=Paths.get(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> proof=new AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-transfusion-restore-"),"0.3.2fix1",1006);
                try(CoopRoomStore room=new CoopRoomStore(path)){
                    com.watabou.utils.Bundle saved=room.read();int[] q=saved.getIntArray("transfusion_fixture");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restoreVisionDiagnostic(saved)){
                        Hero h=r.party.heroes()[q[0]],p=r.party.heroes()[1-q[0]];
                        Wand w=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfTransfusion.class);
                        Char target=(Char)Actor.findById(q[3]),blocker=(Char)Actor.findById(q[4]);
                        check(w!=null&&r.party.ownerOf(w)==h&&w.curCharges==q[8]&&h.HP==q[5]&&p.HP==q[6]
                                &&target!=null&&blocker instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward
                                &&((com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward)blocker).summonOwner()==p
                                &&blocker.HP==q[7]&&!r.party.nativeActorDisclosed(blocker,h.fieldOfView)&&w.coopCanZap(h,q[1]),
                                "actual saved native Ward heal, original owner and payer HP/charge restored");
                        int targetHP=target.HP;long spend=h.actionSpendCount();proof.set(q);ready.countDown();server.serve(r);
                        check(w.curCharges==q[8]-1&&h.actionSpendCount()==spend+1&&h.HP==q[5]-q[10]&&p.HP==q[6]
                                &&blocker.HP==q[7]+q[9]&&target.HP==targetHP&&PrivateTransfusionPathSmoke.charm(target)==null,
                                "actual next unseen native support ray, original self cost only and no phantom impact");
                    }
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"private-native-transfusion-restored-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"restored support fixture ready");
                if(failure.get()!=null)throw new AssertionError("restored support fixture failed",failure.get());
                int[] q=proof.get();
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=q[0]==0?a:b,p=q[0]==0?b:a;CoopFreerunnerNetworkSmoke.due(a,b,q[0]);
                    check(PrivateDirectTargetSmoke.wand(h.f(),PrivateTransfusionPathSmoke.TYPE).getInt("wandCharges")==q[8]
                            &&player(h.f(),q[0]).getInt("hp")==q[5]&&PrivateDirectTargetSmoke.entity(h,q[3])!=null
                            &&PrivateDirectTargetSmoke.entity(h,q[4])==null&&PrivateDirectTargetSmoke.entity(p,q[4])==null,
                            "actual private reconnected charge and hidden Ward, owner health paid");
                    PrivateTransfusionPathSmoke.deny(a,b,q[0],q[2]);
                    PrivateTransfusionPathSmoke.cast(a,b,q[0],q[1],q[2],q[5]-q[10]);
                }
                System.out.println("PASS restored native private transfusion seat="+q[0]);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("restored support authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    /** Original corrosion ignores intermediate bodies, seeds its actual gas
     * at the selected enemy, then evolves through native owned cloud actors. */
    public static final class PrivateCorrosionPathSmoke {
        private static final String TYPE="WandOfCorrosion";
        private static com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas gas(CoopGeneratedRun r){
            return (com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas)r.floor.blobs.get(
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas.class);
        }
        private static com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion corrosion(Char c){
            return c.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion.class);
        }
        private static void hazards(JsonValue frame){
            JsonValue cells=frame.get("hazards");String fov=frame.getString("renderFov");
            for(int i=0;i<cells.size;i+=2)check(fov.charAt(cells.getInt(i))=='1',"never disclose hidden evolving gas");
        }
        private static void cast(Remote a,Remote b,int seat,int aim)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b,p=seat==0?b:a;
            int actor=player(h.f(),seat).getInt("id");JsonValue w=PrivateDirectTargetSmoke.wand(h.f(),TYPE);
            int before=w.getInt("wandCharges");long rev=h.f().getLong("revision");float time=player(h.f(),seat).getFloat("nextTime");
            long seq=h.client.submit(Kind.ZAP_WAND,w.getInt("handle"),aim);
            await(()->h.rejected(seq)||h.event(actor,"ZAP_WAND",rev)!=null,a,b);
            check(h.event(actor,"ZAP_WAND",rev)!=null,"real original corrosion target accepted");
            await(()->p.event(actor,"ZAP_WAND",rev)!=null&&h.ack(seq,true),a,b);
            JsonValue own=PrivateDirectTargetSmoke.exact(h,actor,rev),peer=PrivateDirectTargetSmoke.exact(p,actor,rev);
            JsonValue e=own.get("event"),ep=peer.get("event"),trace=e.get("castTrace");
            check(e.getLong("actionId")==ep.getLong("actionId")&&e.getLong("inputSequence")==seq&&ep.getLong("inputSequence")==-1
                    &&Math.abs(player(own,seat).getFloat("nextTime")-time-1f)<.001f
                    &&PrivateDirectTargetSmoke.wand(own,TYPE).getInt("wandCharges")==before-1&&e.getInt("targetCell")==aim
                    &&e.getInt("targetId")==-1&&trace.size>=2&&trace.getInt(trace.size-1)==aim,
                    "actual gas target unaffected by hidden intermediate body, one native tick and charge");
            for(JsonValue f:new JsonValue[]{own,peer})hazards(f);
        }
        private static void deny(Remote a,Remote b,int seat,int cell)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b;
            PrivateDirectTargetSmoke.denied(a,b,h,cell,PrivateDirectTargetSmoke.wand(h.f(),TYPE).getInt("handle"),TYPE,
                    player(h.f(),seat).getInt("id"));
        }
        private static void waitDamage(Remote a,Remote b,int seat,int targetId,boolean ff,boolean peerNear)throws Exception{
            Remote h=seat==0?a:b,p=seat==0?b:a;await(()->stable(a,b),a,b);
            int hp=PrivateDirectTargetSmoke.entity(h,targetId).getInt("hp"),peerHP=player(p.f(),1-seat).getInt("hp");
            boolean hit=false;
            for(int i=0;i<30;i++){
                await(()->stable(a,b),a,b);hazards(h.f());hazards(p.f());
                JsonValue eh=PrivateDirectTargetSmoke.entity(h,targetId),ep=PrivateDirectTargetSmoke.entity(p,targetId);
                check(eh!=null&&ep!=null&&eh.getInt("hp")==ep.getInt("hp"),"actual visible native gas target HP shared");
                boolean damaged=eh.getInt("hp")<hp,peerDamaged=player(p.f(),1-seat).getInt("hp")<peerHP;
                if(!ff&&peerNear)check(!peerDamaged,"default FF prevents actual attributed gas harm");
                if(damaged&&(!ff||!peerNear||peerDamaged)){hit=true;break;}
                int due=a.f().getInt("dueSlot");check(due>=0&&due<=1,"native actor decision after gas tick");Remote next=due==0?a:b;
                int who=player(next.f(),due).getInt("id");long before=next.f().getLong("revision"),wait=next.client.submit(Kind.WAIT,-1,0);
                await(()->next.ack(wait,true)&&next.event(who,"WAIT",before)!=null,a,b);
            }
            check(hit,"actual native gas evolves into delayed damage over TCP");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean hard=Boolean.parseBoolean(args[1]);String mode=args[2];
            boolean hidden=mode.startsWith("hidden"),ward=mode.endsWith("ward"),invalid=mode.endsWith("invalid-mark"),
                    mark=mode.endsWith("hostile"),far=mode.equals("far"),wall=mode.equals("wall"),
                    peerNear=mode.startsWith("peer-"),ff=mode.equals("peer-on");
            boolean accepted=!invalid&&!wall&&(!far||!hard);
            java.nio.file.Path path=args.length>3?Paths.get(args[3]):null;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> proof=new AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-corrosion-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=hard?CoopGeneratedRun.startVisionDiagnostic(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR):
                        CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                    int aim,origin,width=r.floor.width();
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];Rat victim;
                    if(far){
                        for(Mob m:r.floor.mobs.toArray(new Mob[0]))if(m.alignment==Char.Alignment.ENEMY)m.destroyWithoutRewards();
                        int center=PrivatePrismaticPathSmoke.geometry(r.floor);aim=center+3;origin=center-3;
                        victim=PrivateGroundNeutralSmoke.rat(r,aim);
                    }else{
                        aim=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedCastSmoke.fixture(r,seat);
                        origin=aim-2;victim=(Rat)Actor.findChar(aim);victim.HP=victim.HT=5000;
                        victim.state=victim.PASSIVE;PrivateGroundNeutralSmoke.delay(victim);
                    }
                    int between=aim-1;
                    h.pos=origin;p.pos=peerNear?aim+1:wall||far?aim-width:origin-width;r.floor.occupyCell(h);r.floor.occupyCell(p);
                    h.HP=h.HT=p.HP=p.HT=500;
                    Char blocker=null;
                    if(ward){
                        Wand pw=PrivateGroundPlacementSmoke.collect(p,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding(),0);
                        r.party.refreshVision();PrivateGroundNeutralSmoke.align(r,p);
                        PrivateGroundNeutralSmoke.actualFixtureZap(r,p,pw,between);blocker=Actor.findChar(between);
                        check(blocker instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward
                                &&((com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward)blocker).summonOwner()==p,
                                "actual p-owned native Ward; gas trajectory ignores bodies");
                        blocker.HP=blocker.HT=5000;PrivateGroundNeutralSmoke.delay((Mob)blocker);
                    }else if(mark||invalid){
                        blocker=PrivateGroundNeutralSmoke.rat(r,between);
                        if(mark){
                            // Native valid marker hook fixture, not a fabricated mark record.
                            ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon)h.belongings.weapon)
                                    .enchant(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking());
                            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark.markAttack(h,blocker,false,
                                    ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon)h.belongings.weapon).enchantment);
                            check(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark.forHero(blocker,h)!=null
                                    &&!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark.hasUnportedMark(blocker),"actual native owned valid mark");
                        }else com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(blocker,
                                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark.class);
                    }
                    if(hidden)PrivateGroundNeutralSmoke.invisible(blocker);
                    if(wall)com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(between,
                            com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WALL);
                    if(far||wall){
                        if(far)h.viewDistance=2;
                        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(h,
                                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision.class,120f);
                    }
                    if(ff){
                        java.lang.reflect.Method m=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.class
                                .getDeclaredMethod("allowFriendlyFire",CoopGeneratedRun.class);
                        m.setAccessible(true);m.invoke(null,r);
                    }
                    Wand w=PrivateGroundPlacementSmoke.collect(h,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfCorrosion(),2);
                    w.curCharges=3;w.partialCharge=0f;r.party.refreshVision();PrivateGroundNeutralSmoke.align(r,h);
                    Ballistica raw=new Ballistica(h.pos,aim,w.collisionProperties(aim));
                    check(h.fieldOfView[aim]&&p.fieldOfView[aim]&&r.party.friendlyFire()==ff
                            &&(blocker==null||r.party.nativeActorDisclosed(blocker,h.fieldOfView)!=hidden)
                            &&(raw.collisionPos==aim)==!wall&&w.coopCanZap(h,aim)==accepted,
                            "real original corrosion ray, private admission and native actor disclosure");
                    if(far){
                        boolean unseen=false;for(int i=1;i<=raw.dist;i++)if(!h.fieldOfView[raw.path.get(i)])unseen=true;
                        check(unseen,"actual MindVision disclosed target along otherwise unseen passable geometry");
                    }
                    int charge=w.curCharges,peerHP=p.HP,hp=victim.HP;long spend=h.actionSpendCount();
                    long credit=r.party.combatStats().run(seat).dealt,peerCredit=r.party.combatStats().run(1-seat).dealt;
                    proof.set(new int[]{aim,between,victim.id(),blocker==null?-1:blocker.id()});ready.countDown();server.serve(r);
                    if(accepted){
                        check(gas(r)!=null&&gas(r).volume>0&&gas(r).provenOwnerAt(aim)==h
                                &&corrosion(victim)!=null&&corrosion(victim).responsibleChar(victim)==h&&victim.HP<hp,
                                "actual seeding and delayed native corrosion belong only to actual caster");
                        check(h.actionSpendCount()>spend&&w.curCharges<=charge
                                &&r.party.combatStats().run(seat).dealt>credit&&r.party.combatStats().run(1-seat).dealt==peerCredit,
                                "actual world actions and original gas owner credit");
                        if(mark)check(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark.forHero(blocker,h)==null,
                                "actual neighbor receives original valid mark proc, not selected direct actor leakage");
                        if(peerNear)check((p.HP<peerHP)==ff&&(corrosion(p)!=null)==ff,"exact native attributed gas FF consent");
                    }else check(gas(r)==null&&victim.HP==hp&&w.curCharges==charge&&h.actionSpendCount()==spend,
                            "refused geometry/invalid mark consumes no native effect or time");
                    if(path!=null){
                        check(accepted&&hard&&mode.equals("empty"),"save actual paid native gas only");
                        com.watabou.utils.Bundle saved=r.checkpoint();saved.put("gas_fixture",new int[]{seat,aim,victim.id(),victim.HP,w.curCharges});
                        try(CoopRoomStore room=new CoopRoomStore(path)){room.write(saved);}
                    }
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"private-native-corrosion-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"native corrosion fixture ready");
                if(failure.get()!=null)throw new AssertionError("corrosion fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b;int[] q=proof.get();CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    JsonValue w=PrivateDirectTargetSmoke.wand(h.f(),TYPE);
                    check(w.getBoolean("zapAllowed")&&"ENEMY".equals(w.getString("zapAim"))
                            &&PrivateDirectTargetSmoke.entity(h,q[2])!=null
                            &&(q[3]<0||(PrivateDirectTargetSmoke.entity(h,q[3])==null)==hidden),"native known physical aim and actor disclosure");
                    if(hard&&(hidden||!ward&&!mark&&!far&&!wall&&!peerNear))deny(a,b,seat,q[1]);
                    if(accepted){cast(a,b,seat,q[0]);waitDamage(a,b,seat,q[2],ff,peerNear);}
                    else deny(a,b,seat,q[0]);
                }
                System.out.println("PASS native private corrosion seat="+seat+" hard="+hard+" mode="+mode);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("corrosion authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    public static final class PrivateCorrosionRestoreSmoke {
        public static void main(String[] args)throws Exception{
            java.nio.file.Path path=Paths.get(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> proof=new AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-corrosion-restore-"),"0.3.2fix1",1006);
                try(CoopRoomStore room=new CoopRoomStore(path)){
                    com.watabou.utils.Bundle saved=room.read();int[] q=saved.getIntArray("gas_fixture");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restoreVisionDiagnostic(saved)){
                        Hero h=r.party.heroes()[q[0]];Wand w=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfCorrosion.class);
                        Char victim=(Char)Actor.findById(q[2]);
                        check(w!=null&&r.party.ownerOf(w)==h&&w.curCharges==q[4]&&victim!=null&&victim.HP==q[3]
                                &&PrivateCorrosionPathSmoke.gas(r).provenOwnerAt(q[1])==h
                                &&PrivateCorrosionPathSmoke.corrosion(victim).responsibleChar(victim)==h,
                                "fresh JVM actual native cloud and delayed effect preserve caster");
                        long credit=r.party.combatStats().run(q[0]).dealt,peerCredit=r.party.combatStats().run(1-q[0]).dealt;
                        proof.set(q);ready.countDown();server.serve(r);
                        check(victim.HP<q[3]&&PrivateCorrosionPathSmoke.corrosion(victim).responsibleChar(victim)==h
                                &&r.party.combatStats().run(q[0]).dealt>credit&&r.party.combatStats().run(1-q[0]).dealt==peerCredit,
                                "native original cloud continues real damage and correct credit after restart");
                    }
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"private-native-corrosion-restored-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"restored cloud fixture ready");
                if(failure.get()!=null)throw new AssertionError("restored cloud fixture failed",failure.get());
                int[] q=proof.get();
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=q[0]==0?a:b;await(()->stable(a,b),a,b);
                    check(PrivateDirectTargetSmoke.wand(h.f(),PrivateCorrosionPathSmoke.TYPE).getInt("wandCharges")==q[4],
                            "actual saved physical wand visible after fresh connect");
                    PrivateCorrosionPathSmoke.waitDamage(a,b,q[0],q[2],false,false);
                }
                System.out.println("PASS restored native private corrosion seat="+q[0]);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("restored cloud authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }


    /** Native Frost's real stopping cell governs damage, Chill and
     * extinguishing. Heap admission uses disclosed geometry independently of
     * whether an unseen character stands on an earlier possible impact. */
    public static final class PrivateFrostPathSmoke {
        private static final String TYPE="WandOfFrost";
        private static com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill chill(Char c){
            return c.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill.class);
        }
        private static void cast(Remote a,Remote b,int seat,int aim,int impact)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b,p=seat==0?b:a;
            int actor=player(h.f(),seat).getInt("id");JsonValue w=PrivateDirectTargetSmoke.wand(h.f(),TYPE);
            int before=w.getInt("wandCharges");long rev=h.f().getLong("revision");float time=player(h.f(),seat).getFloat("nextTime");
            long seq=h.client.submit(Kind.ZAP_WAND,w.getInt("handle"),aim);
            await(()->h.rejected(seq)||h.event(actor,"ZAP_WAND",rev)!=null,a,b);
            check(h.event(actor,"ZAP_WAND",rev)!=null,"actual native frost paid");
            await(()->p.event(actor,"ZAP_WAND",rev)!=null&&h.ack(seq,true),a,b);
            JsonValue own=PrivateDirectTargetSmoke.exact(h,actor,rev),peer=PrivateDirectTargetSmoke.exact(p,actor,rev);
            JsonValue e=own.get("event"),ep=peer.get("event");
            check(e.getLong("actionId")==ep.getLong("actionId")&&e.getLong("inputSequence")==seq&&ep.getLong("inputSequence")==-1
                    &&Math.abs(player(own,seat).getFloat("nextTime")-time-1f)<.001f
                    &&PrivateDirectTargetSmoke.wand(own,TYPE).getInt("wandCharges")==before-1,
                    "actual original time and physical charge on both sockets");
            for(JsonValue f:new JsonValue[]{own,peer}){
                JsonValue event=f.get("event"),trace=event.get("castTrace");
                check(event.getInt("targetId")==-1&&event.getInt("targetCell")==aim&&trace.size>=2
                        &&trace.getInt(trace.size-1)==impact,"actual stopping cell, no hidden actor ID or phantom visual line");
                for(JsonValue c:trace)check(f.getString("renderFov").charAt(c.asInt())=='1',"actual disclosed trace only");
            }
        }
        private static void deny(Remote a,Remote b,int seat,int cell)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b;
            PrivateDirectTargetSmoke.denied(a,b,h,cell,PrivateDirectTargetSmoke.wand(h.f(),TYPE).getInt("handle"),TYPE,
                    player(h.f(),seat).getInt("id"));
        }
        private static int fire(int cell){
            return com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(cell,
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class);
        }
        private static void tile(int cell,int terrain){
            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(cell,terrain);
        }
        private static void assertHeap(CoopGeneratedRun r,int cell){
            check(r.floor.heaps.get(cell)!=null&&r.floor.heaps.get(cell).peek() instanceof
                    com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing,
                    "actual original physical potion heap remains intact");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean hard=Boolean.parseBoolean(args[1]);String mode=args[2];
            boolean heap=mode.startsWith("heap-"),heapTarget=mode.equals("heap-target"),
                    hidden=mode.startsWith("hidden")||mode.equals("heap-between-hidden"),ward=mode.contains("ward"),
                    empty=mode.equals("empty")||mode.equals("heap-between-empty")||heapTarget,
                    invalid=mode.endsWith("invalid-mark"),wall=mode.equals("wall"),
                    water=mode.equals("hidden-water"),trap=mode.equals("hidden-trap"),flame=mode.endsWith("fire"),
                    frozen=mode.equals("hidden-frozen");
            boolean accepted=!wall&&!heapTarget&&(empty&&(!hard||!heap)||hard&&hidden&&!heap);
            boolean damages=accepted&&!ward&&!invalid&&!frozen;
            java.nio.file.Path path=args.length>3?Paths.get(args[3]):null;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> proof=new AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-frost-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=hard?CoopGeneratedRun.startVisionDiagnostic(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR):
                        CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                    int aim=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedCastSmoke.fixture(r,seat);
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int width=r.floor.width(),origin=aim-2,between=aim-1;
                    h.pos=origin;p.pos=wall?aim-width:origin-width;r.floor.occupyCell(h);r.floor.occupyCell(p);
                    Rat target=(Rat)Actor.findChar(aim);target.HP=target.HT=5000;target.state=target.PASSIVE;PrivateGroundNeutralSmoke.delay(target);
                    Char blocker=null;
                    if(ward){
                        Wand pw=PrivateGroundPlacementSmoke.collect(p,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding(),0);
                        r.party.refreshVision();PrivateGroundNeutralSmoke.align(r,p);
                        PrivateGroundNeutralSmoke.actualFixtureZap(r,p,pw,between);blocker=Actor.findChar(between);
                        check(blocker instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward
                                &&((com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward)blocker).summonOwner()==p,
                                "actual other player's real native Ward");
                        blocker.HP=blocker.HT=5000;PrivateGroundNeutralSmoke.delay((Mob)blocker);
                    }else if(!empty&&!wall)blocker=PrivateGroundNeutralSmoke.rat(r,between);
                    if(invalid)com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(blocker,
                            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark.class);
                    if(water)tile(between,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER);
                    if(trap){
                        tile(between,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.SECRET_TRAP);
                        r.floor.setTrap(new com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrippingTrap(),between).hide();
                        check(r.floor.hiddenTrapAt(between),"real active original hidden pressure trap");
                    }
                    if(heap){
                        int cell=heapTarget?aim:between;
                        r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing(),cell);
                        assertHeap(r,cell);
                    }
                    if(frozen)com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(blocker,
                            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class,120f);
                    if(hidden)PrivateGroundNeutralSmoke.invisible(blocker);
                    if(wall){
                        tile(between,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WALL);
                        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(h,
                                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision.class,120f);
                    }
                    Wand w=PrivateGroundPlacementSmoke.collect(h,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost(),2);
                    w.curCharges=3;w.partialCharge=0f;r.party.refreshVision();PrivateGroundNeutralSmoke.align(r,h);
                    if(flame){
                        // Real native Fire actor delayed during fixture command
                        // setup; actual environmental clearing remains original.
                        com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire f=
                                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.seedFromCast(between,8,p);
                        com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.seedFromCast(aim,8,p);
                        if(Actor.all().contains(f)){
                            java.lang.reflect.Method rebase=Actor.class.getDeclaredMethod("rebaseCoopActor",Actor.class,float.class);
                            rebase.setAccessible(true);rebase.invoke(null,f,120f);
                        }else Actor.addDelayed(f,120f);
                        check(fire(between)==8&&fire(aim)==8,"real original environmental fires before cast");
                    }
                    check(h.fieldOfView[aim]&&h.fieldOfView[between]&&p.fieldOfView[aim]&&!r.party.friendlyFire()
                            &&(blocker==null||r.party.nativeActorDisclosed(blocker,h.fieldOfView)!=hidden)
                            &&new Ballistica(origin,aim,Ballistica.MAGIC_BOLT).collisionPos==(wall?origin:empty?aim:between)
                            &&w.coopCanZap(h,aim)==accepted,"actual original ray and conservative potential heap geometry");
                    check(chill(target)==null&&(blocker==null||chill(blocker)==null),"no manufactured Chill");
                    int charge=w.curCharges,thp=target.HP,bhp=blocker==null?0:blocker.HP;long spend=h.actionSpendCount();
                    proof.set(new int[]{aim,between,target.id(),blocker==null?-1:blocker.id(),heap?heapTarget?aim:between:-1});
                    ready.countDown();server.serve(r);
                    check(w.curCharges==charge-(accepted?1:0)&&h.actionSpendCount()==spend+(accepted?1:0),
                            "actual native charge and original clock, zero on equal heap/hidden denial");
                    if(damages){
                        Char impact=empty?target:blocker;int before=empty?thp:bhp;
                        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill c=chill(impact);
                        int nativeDuration=(water?4:2)+w.buffedLvl();
                        check(impact.HP<before&&c!=null&&c.cooldown()>nativeDuration-1.01f&&c.cooldown()<=nativeDuration+.01f
                                &&(water?c.cooldown()>4f:c.cooldown()<=4.01f),"actual native water/dry Chill duration and real damage");
                    }
                    if(!empty||!damages)check(target.HP==thp&&chill(target)==null,
                            "visible selected target does not receive phantom damage/chill through body");
                    if(!damages&&blocker!=null)check(blocker.HP==bhp&&chill(blocker)==null,
                            "protected, frozen or invalid actual obstruction receives no inappropriate damage/chill");
                    if(frozen)check(blocker.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class)!=null,"original frozen actor retains native immunity");
                    if(trap)check(r.floor.hiddenTrapAt(between),"actual body impact never invokes empty pressure callback");
                    if(heap)assertHeap(r,heapTarget?aim:between);
                    if(flame)check(fire(between)==(accepted?0:8)&&fire(aim)==8,
                            "actual native extinguish at paid real impact, including protected prior Ward, not selected later cell");
                    if(path!=null){
                        check(hard&&water&&damages,"save actual successful hidden water ray");
                        com.watabou.utils.Bundle saved=r.checkpoint();saved.put("frost_fixture",new int[]{seat,aim,between,target.id(),
                                blocker.id(),target.HP,blocker.HP,w.curCharges});
                        try(CoopRoomStore room=new CoopRoomStore(path)){room.write(saved);}
                    }
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"private-native-frost-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"native frost fixture ready");
                if(failure.get()!=null)throw new AssertionError("frost fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b;int[] q=proof.get();CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    JsonValue w=PrivateDirectTargetSmoke.wand(h.f(),TYPE);
                    check(w.getBoolean("zapAllowed")&&"ENEMY".equals(w.getString("zapAim"))
                            &&PrivateDirectTargetSmoke.entity(h,q[2])!=null
                            &&(q[3]<0||(PrivateDirectTargetSmoke.entity(h,q[3])==null)==hidden),"actual known native wand and actor privacy");
                    if(q[4]>=0)check(CursedExplosionNetworkSmoke.heap(h.f(),q[4])!=null,"heap boundary independently disclosed, not hidden occupancy");
                    if(hard&&(hidden||empty))deny(a,b,seat,q[1]);
                    if(accepted)cast(a,b,seat,q[0],empty?q[0]:q[1]);else deny(a,b,seat,q[0]);
                }
                System.out.println("PASS native private frost seat="+seat+" hard="+hard+" mode="+mode);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("frost authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    public static final class PrivateFrostRestoreSmoke {
        public static void main(String[] args)throws Exception{
            java.nio.file.Path path=Paths.get(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> proof=new AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-frost-restore-"),"0.3.2fix1",1006);
                try(CoopRoomStore room=new CoopRoomStore(path)){
                    com.watabou.utils.Bundle saved=room.read();int[] q=saved.getIntArray("frost_fixture");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restoreVisionDiagnostic(saved)){
                        Hero h=r.party.heroes()[q[0]];Wand w=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost.class);
                        Char target=(Char)Actor.findById(q[3]),blocker=(Char)Actor.findById(q[4]);
                        check(w!=null&&r.party.ownerOf(w)==h&&w.curCharges==q[7]&&target!=null&&blocker!=null
                                &&target.HP==q[5]&&blocker.HP==q[6]&&PrivateFrostPathSmoke.chill(blocker)!=null
                                &&r.floor.water[q[2]]&&!r.party.nativeActorDisclosed(blocker,h.fieldOfView)&&w.coopCanZap(h,q[1]),
                                "fresh JVM actual native water, original Chill, hidden damaged actor and physical charge");
                        long spend=h.actionSpendCount();proof.set(q);ready.countDown();server.serve(r);
                        check(w.curCharges==q[7]-1&&h.actionSpendCount()==spend+1&&target.HP==q[5]&&blocker.HP<q[6]
                                &&PrivateFrostPathSmoke.chill(blocker)!=null,"actual second paid hidden water frost after restart");
                    }
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"private-native-frost-restored-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"restored frost fixture ready");
                if(failure.get()!=null)throw new AssertionError("restored frost fixture failed",failure.get());
                int[] q=proof.get();
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=q[0]==0?a:b,p=q[0]==0?b:a;CoopFreerunnerNetworkSmoke.due(a,b,q[0]);
                    check(PrivateDirectTargetSmoke.wand(h.f(),PrivateFrostPathSmoke.TYPE).getInt("wandCharges")==q[7]
                            &&PrivateDirectTargetSmoke.entity(h,q[3])!=null&&PrivateDirectTargetSmoke.entity(h,q[4])==null
                            &&PrivateDirectTargetSmoke.entity(p,q[4])==null,"reconnected actual charge and hidden actor stay private");
                    PrivateFrostPathSmoke.deny(a,b,q[0],q[2]);PrivateFrostPathSmoke.cast(a,b,q[0],q[1],q[2]);
                }
                System.out.println("PASS restored native private frost seat="+q[0]);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("restored frost authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    /** Original lightning may conduct through an undisclosed actual collision;
     * conductors and multiplier are native, not client-projected target lists. */
    public static final class PrivateLightningPathSmoke {
        private static final String TYPE="WandOfLightning";
        private static com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning.LightningCharge chargeBuff(Char ch){
            return ch.buff(com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning.LightningCharge.class);
        }
        private static void charge(Char ch){
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(ch,
                    com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning.LightningCharge.class,120f);
        }
        private static void tile(int cell,int terrain){
            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(cell,terrain);
        }
        private static void cast(Remote a,Remote b,int seat,int aim,boolean intercepted)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b,p=seat==0?b:a;
            int actor=player(h.f(),seat).getInt("id");JsonValue w=PrivateDirectTargetSmoke.wand(h.f(),TYPE);
            int before=w.getInt("wandCharges");long rev=h.f().getLong("revision");float time=player(h.f(),seat).getFloat("nextTime");
            long seq=h.client.submit(Kind.ZAP_WAND,w.getInt("handle"),aim);
            await(()->h.rejected(seq)||h.event(actor,"ZAP_WAND",rev)!=null,a,b);
            check(h.event(actor,"ZAP_WAND",rev)!=null,"real native lightning paid");
            await(()->p.event(actor,"ZAP_WAND",rev)!=null&&h.ack(seq,true),a,b);
            JsonValue own=PrivateDirectTargetSmoke.exact(h,actor,rev),peer=PrivateDirectTargetSmoke.exact(p,actor,rev);
            JsonValue e=own.get("event"),ep=peer.get("event");
            check(e.getLong("actionId")==ep.getLong("actionId")&&e.getLong("inputSequence")==seq&&ep.getLong("inputSequence")==-1
                    &&Math.abs(player(own,seat).getFloat("nextTime")-time-1f)<.001f
                    &&PrivateDirectTargetSmoke.wand(own,TYPE).getInt("wandCharges")==before-1,
                    "original one action clock and owned physical charge on both TCP sockets");
            for(JsonValue f:new JsonValue[]{own,peer}){
                JsonValue event=f.get("event"),trace=event.get("castTrace");
                check(event.getInt("targetId")==-1&&event.getInt("targetCell")==aim&&trace.size>=4
                        &&trace.getInt(0)==aim-2&&trace.getInt(1)==aim-1,"actual ray prefix and no invisible target actor ID");
                // In an intercepted cast the subsequent native edges are chain
                // edges. In a direct cast the second pair must finish the ray.
                if(!intercepted)check(trace.getInt(2)==aim-1&&trace.getInt(3)==aim,"native direct ray reaches selected target");
                boolean reaches=false;
                for(int i=0;i<trace.size;i+=2){
                    int s=trace.getInt(i),t=trace.getInt(i+1);
                    check(f.getString("renderFov").charAt(s)=='1'&&f.getString("renderFov").charAt(t)=='1',"only recipient disclosed native visual cells");
                    if(intercepted&&((s==aim-1&&t==aim)||(s==aim&&t==aim-1)))reaches=true;
                }
                if(intercepted)check(reaches,"native actual hidden conductor connects to the selected target, not phantom straight ray damage");
            }
        }
        private static void deny(Remote a,Remote b,int seat,int cell)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b;
            PrivateDirectTargetSmoke.denied(a,b,h,cell,PrivateDirectTargetSmoke.wand(h.f(),TYPE).getInt("handle"),TYPE,
                    player(h.f(),seat).getInt("id"));
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean hard=Boolean.parseBoolean(args[1]);String mode=args[2];
            boolean ward=mode.endsWith("ward"),invalid=mode.endsWith("invalid-mark"),
                    intercepted=mode.startsWith("hidden-")&&!mode.equals("hidden-neighbor")||mode.startsWith("visible-"),
                    hidden=mode.startsWith("hidden-"),wall=mode.equals("wall"),
                    neighbor=mode.equals("hidden-neighbor"),gap=mode.endsWith("-gap"),water=mode.equals("water-gap"),
                    peerNear=mode.startsWith("peer-"),ff=mode.equals("peer-on"),bridge=mode.equals("charge-bridge"),
                    casterCharged=mode.equals("caster-charged");
            boolean accepted=!wall&&!invalid&&(!intercepted||hard&&hidden);
            java.nio.file.Path path=args.length>3?Paths.get(args[3]):null;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> proof=new AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-lightning-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=hard?CoopGeneratedRun.startVisionDiagnostic(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR):
                        CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                    int aim=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedCastSmoke.fixture(r,seat);
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int width=r.floor.width(),origin=aim-2,between=aim-1;
                    h.pos=origin;p.pos=peerNear?aim+1:wall?aim-width:origin-width;
                    r.floor.occupyCell(h);r.floor.occupyCell(p);h.HP=h.HT=p.HP=p.HT=500;
                    Rat target=(Rat)Actor.findChar(aim);target.HP=target.HT=5000;target.state=target.PASSIVE;PrivateGroundNeutralSmoke.delay(target);
                    Char blocker=null;Rat extra=null;
                    if(ward){
                        Wand pw=PrivateGroundPlacementSmoke.collect(p,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding(),0);
                        r.party.refreshVision();PrivateGroundNeutralSmoke.align(r,p);
                        PrivateGroundNeutralSmoke.actualFixtureZap(r,p,pw,between);blocker=Actor.findChar(between);
                        check(blocker instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward
                                &&((com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward)blocker).summonOwner()==p,
                                "real other seat's native Ward exists before cast");
                        blocker.HP=blocker.HT=5000;PrivateGroundNeutralSmoke.delay((Mob)blocker);
                    }else if(intercepted)blocker=PrivateGroundNeutralSmoke.rat(r,between);
                    else if(neighbor||bridge)blocker=PrivateGroundNeutralSmoke.rat(r,aim+1);
                    if(gap||peerNear||bridge||casterCharged)extra=PrivateGroundNeutralSmoke.rat(r,aim+2);
                    if(invalid)com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(blocker,
                            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark.class);
                    if(hidden)PrivateGroundNeutralSmoke.invisible(blocker);
                    if(bridge)charge(blocker);
                    if(casterCharged)charge(h);
                    if(water)tile(aim,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER);
                    if(wall){
                        tile(between,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WALL);
                        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(h,
                                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision.class,120f);
                    }
                    if(ff){
                        java.lang.reflect.Method m=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.class
                                .getDeclaredMethod("allowFriendlyFire",CoopGeneratedRun.class);
                        m.setAccessible(true);m.invoke(null,r);
                    }
                    Wand w=PrivateGroundPlacementSmoke.collect(h,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning(),2);
                    w.curCharges=3;w.partialCharge=0f;r.party.refreshVision();PrivateGroundNeutralSmoke.align(r,h);
                    check(h.fieldOfView[aim]&&h.fieldOfView[between]&&p.fieldOfView[aim]&&r.party.friendlyFire()==ff
                            &&(blocker==null||r.party.nativeActorDisclosed(blocker,h.fieldOfView)!=hidden)
                            &&new Ballistica(origin,aim,Ballistica.MAGIC_BOLT).collisionPos==(wall?origin:intercepted?between:aim)
                            &&w.coopCanZap(h,aim)==accepted,"original ray geometry, personal actor disclosure and actual authority admission");
                    int physical=w.curCharges,thp=target.HP,bhp=blocker==null?0:blocker.HP,ehp=extra==null?0:extra.HP,hp=h.HP,php=p.HP;
                    long spend=h.actionSpendCount(),credit=r.party.combatStats().run(seat).dealt,peerCredit=r.party.combatStats().run(1-seat).dealt;
                    proof.set(new int[]{aim,between,target.id(),blocker==null?-1:blocker.id(),blocker==null?-1:blocker.pos});
                    ready.countDown();server.serve(r);
                    check(w.curCharges==physical-(accepted?1:0)&&h.actionSpendCount()==spend+(accepted?1:0),
                            "actual original physical charge/time only on paid native action");
                    check((target.HP<thp)==accepted,"native target damage from direct ray or true chain; no refused effect");
                    if(blocker!=null)check((blocker.HP<bhp)==(accepted&&!ward&&!bridge),
                            "actual native conductor damage respects Ward ally and original charge immunity");
                    if(bridge)check(chargeBuff(blocker)!=null,"charge-immune native conductor still present");
                    if(extra!=null)check((extra.HP<ehp)==(accepted&&(water||peerNear||bridge||casterCharged)),
                            "actual native water radius, charged range and protected conducting chain; dry gap does not bridge");
                    if(intercepted)check((h.HP<hp)==accepted,"native caster adjacent self half damage, including chain from actual ally Ward");
                    else if(!water)check(h.HP==hp,"native caster outside initial adjacent arc or protected by LightningCharge");
                    check((p.HP<php)==(accepted&&ff)&&r.party.combatStats().run(1-seat).dealt==peerCredit
                            &&(r.party.combatStats().run(seat).dealt>credit)==accepted,
                            "actual allied FF opt-in only, real native damage belongs to caster seat");
                    if(path!=null){
                        check(hard&&accepted&&mode.equals("hidden-hostile"),"save only actual paid concealed conduction");
                        com.watabou.utils.Bundle saved=r.checkpoint();saved.put("lightning_fixture",new int[]{seat,aim,between,target.id(),
                                blocker.id(),target.HP,blocker.HP,h.HP,p.HP,w.curCharges});
                        try(CoopRoomStore room=new CoopRoomStore(path)){room.write(saved);}
                    }
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"private-native-lightning-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"native lightning fixture ready");
                if(failure.get()!=null)throw new AssertionError("lightning fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b;int[] q=proof.get();CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    JsonValue w=PrivateDirectTargetSmoke.wand(h.f(),TYPE);
                    check(w.getBoolean("zapAllowed")&&"ENEMY".equals(w.getString("zapAim"))
                            &&PrivateDirectTargetSmoke.entity(h,q[2])!=null
                            &&(q[3]<0||(PrivateDirectTargetSmoke.entity(h,q[3])==null)==hidden),
                            "known actual wand selector independent of hidden conducting actor");
                    if(hard&&(hidden||!intercepted&&!wall))deny(a,b,seat,hidden?q[4]:q[1]);
                    if(accepted)cast(a,b,seat,q[0],intercepted);else deny(a,b,seat,q[0]);
                }
                System.out.println("PASS native private lightning seat="+seat+" hard="+hard+" mode="+mode);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("lightning authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    public static final class PrivateLightningRestoreSmoke {
        public static void main(String[] args)throws Exception{
            java.nio.file.Path path=Paths.get(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> proof=new AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-lightning-restore-"),"0.3.2fix1",1006);
                try(CoopRoomStore room=new CoopRoomStore(path)){
                    com.watabou.utils.Bundle saved=room.read();int[] q=saved.getIntArray("lightning_fixture");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restoreVisionDiagnostic(saved)){
                        Hero h=r.party.heroes()[q[0]],p=r.party.heroes()[1-q[0]];
                        Wand w=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning.class);
                        Char target=(Char)Actor.findById(q[3]),blocker=(Char)Actor.findById(q[4]);
                        check(w!=null&&r.party.ownerOf(w)==h&&w.curCharges==q[9]&&h.HP==q[7]&&p.HP==q[8]
                                &&target!=null&&blocker!=null&&target.HP==q[5]&&blocker.HP==q[6]
                                &&!r.party.nativeActorDisclosed(blocker,h.fieldOfView)&&w.coopCanZap(h,q[1]),
                                "fresh JVM original native hidden conductor, both damaged actors, payer health and physical charge");
                        long spend=h.actionSpendCount(),credit=r.party.combatStats().run(q[0]).dealt,peerCredit=r.party.combatStats().run(1-q[0]).dealt;
                        proof.set(q);ready.countDown();server.serve(r);
                        check(w.curCharges==q[9]-1&&h.actionSpendCount()==spend+1&&target.HP<q[5]&&blocker.HP<q[6]
                                &&h.HP<q[7]&&p.HP==q[8]&&r.party.combatStats().run(q[0]).dealt>credit
                                &&r.party.combatStats().run(1-q[0]).dealt==peerCredit,
                                "fresh JVM second original chain, original self effect, no duplicate or cross-owner charge/damage");
                    }
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"private-native-lightning-restored-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"restored native lightning fixture ready");
                if(failure.get()!=null)throw new AssertionError("restored lightning fixture failed",failure.get());
                int[] q=proof.get();
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=q[0]==0?a:b,p=q[0]==0?b:a;CoopFreerunnerNetworkSmoke.due(a,b,q[0]);
                    check(PrivateDirectTargetSmoke.wand(h.f(),PrivateLightningPathSmoke.TYPE).getInt("wandCharges")==q[9]
                            &&PrivateDirectTargetSmoke.entity(h,q[3])!=null&&PrivateDirectTargetSmoke.entity(h,q[4])==null
                            &&PrivateDirectTargetSmoke.entity(p,q[4])==null,"reconnect actual charge and undisclosed native conductor");
                    PrivateLightningPathSmoke.deny(a,b,q[0],q[2]);PrivateLightningPathSmoke.cast(a,b,q[0],q[1],true);
                }
                System.out.println("PASS restored native private lightning seat="+q[0]);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("restored lightning authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    /** The only newly admitted private empty pressure center is an explicitly
     * disclosed inactive trap record. All accepted effects still execute the
     * original green flame, original direct target, or original hard press. */
    public static final class PrivateCursedFlamePressureSmoke {
        private static final String TYPE="WandOfCursedFlame";
        private static final int EMPTY=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY,
                INERT=com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.INACTIVE_TRAP;
        private static void tile(int cell,int terrain){
            com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(cell,terrain);
        }
        private static com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CursedFlame flame(CoopGeneratedRun r){
            return (com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CursedFlame)r.floor.blobs.get(
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CursedFlame.class);
        }
        private static int web(int cell){
            return com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.volumeAt(cell,
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web.class);
        }
        private static int hazard(JsonValue f,int cell){
            JsonValue a=f.get("hazards");for(int i=0;i<a.size;i+=2)if(a.getInt(i)==cell)return a.getInt(i+1);return 0;
        }
        private static int trap(JsonValue f,int cell){
            JsonValue a=f.get("traps");for(int i=0;i<a.size;i+=2)if(a.getInt(i)==cell)return a.getInt(i+1);return -1;
        }
        private static boolean paidBurn(Char ch,Hero owner){
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CursedBurning burn=ch.buff(
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CursedBurning.class);
            return burn!=null&&burn.responsibleChar(ch)==owner;
        }
        private static JsonValue exactEntity(JsonValue frame,int id){
            for(JsonValue entity:frame.get("entities"))if(entity.getInt("id")==id)return entity;
            throw new AssertionError("visible original green flame entity missing from exact committed frame "+id);
        }
        private static void actualWeb(int cell)throws Exception{
            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web w=
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.seed(cell,8,
                            com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web.class);
            if(Actor.all().contains(w)){
                java.lang.reflect.Method m=Actor.class.getDeclaredMethod("rebaseCoopActor",Actor.class,float.class);
                m.setAccessible(true);m.invoke(null,w,120f);
            }else Actor.addDelayed(w,120f);
            check(web(cell)==8,"actual native Web seeded before intended original hard press");
        }
        private static JsonValue cast(Remote a,Remote b,int seat,int aim,int impact)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b,p=seat==0?b:a;
            int actor=player(h.f(),seat).getInt("id");JsonValue w=PrivateDirectTargetSmoke.wand(h.f(),TYPE);
            int before=w.getInt("wandCharges");long rev=h.f().getLong("revision");float time=player(h.f(),seat).getFloat("nextTime");
            long seq=h.client.submit(Kind.ZAP_WAND,w.getInt("handle"),aim);
            await(()->h.rejected(seq)||h.event(actor,"ZAP_WAND",rev)!=null,a,b);
            check(h.event(actor,"ZAP_WAND",rev)!=null,"original green flame paid");
            await(()->p.event(actor,"ZAP_WAND",rev)!=null&&h.ack(seq,true),a,b);
            JsonValue own=PrivateDirectTargetSmoke.exact(h,actor,rev),peer=PrivateDirectTargetSmoke.exact(p,actor,rev);
            JsonValue e=own.get("event"),ep=peer.get("event");
            check(e.getLong("actionId")==ep.getLong("actionId")&&e.getLong("inputSequence")==seq&&ep.getLong("inputSequence")==-1
                    &&Math.abs(player(own,seat).getFloat("nextTime")-time-1f)<.001f
                    &&PrivateDirectTargetSmoke.wand(own,TYPE).getInt("wandCharges")==before-1,
                    "original one native time and physically owned charge on both sockets");
            for(JsonValue f:new JsonValue[]{own,peer}){
                JsonValue event=f.get("event"),trace=event.get("castTrace");
                check(event.getInt("targetId")==-1&&event.getInt("targetCell")==aim&&trace.size>=2
                        &&trace.getInt(trace.size-1)==impact,"actual stopped native green flame ray, no hidden actor ID");
                for(JsonValue c:trace)check(f.getString("renderFov").charAt(c.asInt())=='1',"recipient-private actual ray");
                check((hazard(f,impact)&64)!=0,"actual committed owned green flame visual at true impact");
            }
            return own;
        }
        private static void deny(Remote a,Remote b,int seat,int cell)throws Exception{
            CoopFreerunnerNetworkSmoke.due(a,b,seat);Remote h=seat==0?a:b;
            PrivateDirectTargetSmoke.denied(a,b,h,cell,PrivateDirectTargetSmoke.wand(h.f(),TYPE).getInt("handle"),TYPE,
                    player(h.f(),seat).getInt("id"));
        }
        private static void exactHiddenActorBoundary(int seat,boolean ward)throws Exception{
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-green-actor-boundary-"),"0.3.2fix1",1006);
            try(CoopGeneratedRun r=CoopGeneratedRun.startVisionDiagnostic(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                int aim=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedCastSmoke.fixture(r,seat);
                Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int origin=aim-2;
                h.pos=origin;p.pos=origin-r.floor.width();r.floor.occupyCell(h);r.floor.occupyCell(p);
                Char body=Actor.findChar(aim);
                if(ward){
                    ((Mob)body).destroyWithoutRewards();
                    Wand pw=PrivateGroundPlacementSmoke.collect(p,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding(),0);
                    r.party.refreshVision();PrivateGroundNeutralSmoke.align(r,p);
                    PrivateGroundNeutralSmoke.actualFixtureZap(r,p,pw,aim);body=Actor.findChar(aim);
                    check(body instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward
                            &&((com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward)body).summonOwner()==p,
                            "actual other owner native Ward fixture");
                }
                body.HP=body.HT=5000;((Mob)body).state=((Mob)body).PASSIVE;PrivateGroundNeutralSmoke.delay((Mob)body);
                PrivateGroundNeutralSmoke.invisible(body);
                tile(aim,com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.TRAP);
                com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap trap=r.floor.setTrap(
                        new com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrippingTrap(),aim).reveal();
                trap.disarm();
                Wand w=PrivateGroundPlacementSmoke.collect(h,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfCursedFlame(),2);
                r.party.refreshVision();PrivateGroundNeutralSmoke.align(r,h);
                int hp=body.HP;check(!r.party.nativeActorDisclosed(body,h.fieldOfView)&&w.coopCanZap(h,aim)
                        &&body.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CursedBurning.class)==null,
                        "hidden actual body at publicly inert anchor admitted independently");
                // The existing native actor helper submits to the driver and
                // advances exactly the one committed Hero action, with no
                // subsequent environmental actor tick or simulated damage.
                PrivateGroundNeutralSmoke.actualFixtureZap(r,h,w,aim);
                check((ward?body.HP==hp:body.HP<hp)
                        &&body.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CursedBurning.class)==null
                        &&flame(r).provenOwnerAt(aim)==h&&!trap.active,
                        "exact actual direct boundary: Ward not attacked, enemy hit, no delayed burn yet");
            }
            System.out.println("PASS native private green flame exact hidden actor seat="+seat+" ward="+ward);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean hard=Boolean.parseBoolean(args[1]);String mode=args[2];
            if(mode.startsWith("actor-")){exactHiddenActorBoundary(seat,mode.endsWith("ward"));return;}
            boolean inert=mode.startsWith("inert-"),active=mode.equals("active"),secret=mode.equals("secret"),
                    hasWeb=mode.endsWith("-web"),plant=mode.equals("inert-plant"),direct=mode.startsWith("direct-"),
                    intercept=mode.startsWith("direct-")&&!mode.equals("direct-visible"),
                    ward=mode.contains("ward"),hidden=mode.contains("hidden"),hostile=mode.contains("hostile"),
                    hasTarget=direct||hostile||ward,
                    validInert=inert&&!plant,visibleFriendly=ward&&!hidden,invalid=mode.endsWith("-invalid");
            boolean accepted=hard?!invalid&&!visibleFriendly&&(validInert||direct&&(!intercept||hidden))
                    :!invalid&&!visibleFriendly&&!intercept&&(hasTarget&&!ward||!hasTarget&&!inert&&!active&&!secret);
            java.nio.file.Path path=args.length>3?Paths.get(args[3]):null;
            String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> proof=new AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-green-flame-"),"0.3.2fix1",1006);
                try(CoopGeneratedRun r=hard?CoopGeneratedRun.startVisionDiagnostic(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR):
                        CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.WARRIOR)){
                    int aim=com.shatteredpixel.shatteredpixeldungeon.actors.CoopWandAreaSmoke.CursedCastSmoke.fixture(r,seat);
                    Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];int width=r.floor.width(),origin=aim-2,between=aim-1;
                    h.pos=origin;p.pos=origin-width;r.floor.occupyCell(h);r.floor.occupyCell(p);h.HP=h.HT=p.HP=p.HT=500;
                    Rat selected=(Rat)Actor.findChar(aim);
                    if(!direct&&!hostile){selected.destroyWithoutRewards();selected=null;}
                    else{selected.HP=selected.HT=5000;selected.state=selected.PASSIVE;PrivateGroundNeutralSmoke.delay(selected);}
                    Char obstruction=null;
                    if(ward){
                        int cell=intercept?between:aim;
                        Wand pw=PrivateGroundPlacementSmoke.collect(p,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding(),0);
                        r.party.refreshVision();PrivateGroundNeutralSmoke.align(r,p);
                        PrivateGroundNeutralSmoke.actualFixtureZap(r,p,pw,cell);obstruction=Actor.findChar(cell);
                        check(obstruction instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward
                                &&((com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding.Ward)obstruction).summonOwner()==p,
                                "real p-owned native Ward");
                        obstruction.HP=obstruction.HT=5000;PrivateGroundNeutralSmoke.delay((Mob)obstruction);
                    }else if(intercept)obstruction=PrivateGroundNeutralSmoke.rat(r,between);
                    else if(hostile)obstruction=selected;
                    if(hidden)PrivateGroundNeutralSmoke.invisible(obstruction);
                    if(invalid)com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(obstruction,
                            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RuneMark.class);
                    if(inert||active||secret){
                        tile(aim,secret?com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.SECRET_TRAP:
                                com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.TRAP);
                        com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap tr=r.floor.setTrap(
                                new com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrippingTrap(),aim);
                        if(secret)tr.hide();else tr.reveal();
                        if(inert)tr.disarm();
                        check((!tr.active)==inert&&tr.visible!=secret&&(!inert||r.floor.map[aim]==INERT),"actual original public trap state");
                    }
                    if(plant){
                        check(r.floor.plant(new com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot.Seed(),aim)!=null,
                                "actual visible plant at inert center");
                    }
                    if(hasWeb)actualWeb(aim);
                    Rat neighbor=PrivateGroundNeutralSmoke.rat(r,aim+width);
                    Wand w=PrivateGroundPlacementSmoke.collect(h,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfCursedFlame(),2);
                    w.curCharges=3;w.partialCharge=0f;r.party.refreshVision();PrivateGroundNeutralSmoke.align(r,h);
                    int impact=intercept?between:aim;
                    check(h.fieldOfView[aim]&&h.fieldOfView[between]&&p.fieldOfView[aim]&&!r.party.friendlyFire()
                            &&(obstruction==null||r.party.nativeActorDisclosed(obstruction,h.fieldOfView)!=hidden)
                            &&new Ballistica(origin,aim,Ballistica.PROJECTILE).collisionPos==impact
                            &&w.coopCanZap(h,aim)==accepted,"actual native geometry and disclosure-independent inert anchor authority");
                    int hp=selected==null?0:selected.HP,ohp=obstruction==null?0:obstruction.HP,nhp=neighbor.HP,physical=w.curCharges;
                    long spend=h.actionSpendCount();
                    proof.set(new int[]{aim,impact,selected==null?-1:selected.id(),obstruction==null?-1:obstruction.id(),
                            neighbor.id(),r.floor.map[aim],nhp,hp});
                    ready.countDown();server.serve(r);
                    check(w.curCharges==physical-(accepted?1:0)&&h.actionSpendCount()==spend+(accepted?1:0),
                            "actual original time and charge only for paid native action");
                    if(accepted){
                        check(flame(r)!=null&&flame(r).provenOwnerAt(impact)==h
                                &&flame(r).provenOwnerAt(neighbor.pos)==h,"actual owned original 3x3 green flame");
                    }else check(flame(r)==null,"a refusal creates no flame actor");
                    if(selected!=null){
                        if(accepted&&!intercept)check(selected.HP<hp,"actual direct hit on true selected impact");
                        else check(selected.HP==hp||accepted&&selected.HP<hp&&paidBurn(selected,h),
                                "only later actual attributed flame can damage a nonimpact selected actor");
                    }
                    if(obstruction!=null){
                        if(accepted&&!ward)check(obstruction.HP<ohp,"actual hidden enemy direct damage");
                        else {
                            // Existing native environmental flame can burn
                            // allied summons in either mode. Default FF
                            // consent protects the two Heroes, and the actual
                            // direct Ward guard is proved at a separate exact
                            // native Actor boundary above.
                            check(obstruction.HP==ohp||accepted&&ward&&obstruction.HP<ohp&&paidBurn(obstruction,h),
                                    "protected direct impact; only actual subsequent owned environmental flame can hurt a summon");
                        }
                    }
                    // The socket's exact cast commit proves immediate damage
                    // below. Authority may settle a subsequent native blob
                    // tick in the same burst (especially when seat 1 acts).
                    // Any later HP change must be the actual owned burning.
                    check(neighbor.HP==nhp||accepted&&neighbor.HP<nhp&&paidBurn(neighbor,h),
                            "nonimpact neighbor changes only from a real subsequent owned flame tick");
                    if(inert)check(r.floor.traps.get(aim)!=null&&!r.floor.traps.get(aim).active,"original inert trap not activated");
                    if(secret)check(r.floor.hiddenTrapAt(aim),"hidden active trap remains undisclosed and never pressed by refused empty aim");
                    if(plant)check(r.floor.plants.get(aim)!=null,"refused unsupported plant pressure leaves original plant");
                    if(hasWeb)check(web(aim)==(accepted&&!hasTarget?0:8),
                            "actual original hard press removes Web only on truly empty center, never manufactured on body");
                    if(path!=null){
                        check(hard&&accepted&&mode.equals("inert-empty-web"),"save actual paid native pressure and owned flame");
                        com.watabou.utils.Bundle saved=r.checkpoint();saved.put("green_pressure_fixture",new int[]{seat,aim,neighbor.id(),
                                neighbor.HP,w.curCharges});
                        try(CoopRoomStore room=new CoopRoomStore(path)){room.write(saved);}
                    }
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"private-native-green-pressure-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"native green flame fixture ready");
                if(failure.get()!=null)throw new AssertionError("green flame fixture failed",failure.get());
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=seat==0?a:b;int[] q=proof.get();CoopFreerunnerNetworkSmoke.due(a,b,seat);
                    JsonValue frame=h.f(),w=PrivateDirectTargetSmoke.wand(frame,TYPE);
                    check(w.getBoolean("zapAllowed")&&"GROUND".equals(w.getString("zapAim"))
                            &&(q[3]<0||(PrivateDirectTargetSmoke.entity(h,q[3])==null)==hidden)
                            &&(q[2]<0||q[2]==q[3]&&hidden||PrivateDirectTargetSmoke.entity(h,q[2])!=null),
                            "actual known green flame and actor selection disclosure");
                    // These assertions compare the exact public components of
                    // the empty/secret/hidden and inert-empty/hidden-body pairs.
                    check(frame.get("terrain").getInt(q[0])==(secret?EMPTY:q[5])
                            &&(trap(frame,q[0])>=0)==(inert||active)
                            &&(!inert||trap(frame,q[0])%16==com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap.BLACK)
                            &&((hazard(frame,q[0])&32)!=0)==hasWeb,
                            "only actual disclosed inert/active trap and Web state; secret terrain projects as ordinary empty");
                    if(hard&&intercept&&hidden)deny(a,b,seat,q[1]);
                    if(accepted){
                        JsonValue after=cast(a,b,seat,q[0],q[1]);
                        check(exactEntity(after,q[4]).getInt("hp")==q[6],
                                "exact paid cast frame has no original center-only direct damage to neighboring actor");
                        if(q[2]>=0&&(q[2]!=q[3]||!hidden)){
                            int current=exactEntity(after,q[2]).getInt("hp");
                            check(intercept?current==q[7]:current<q[7],
                                    "exact original visible center-only direct damage, later aura is separate");
                        }
                        if(hasWeb)check(((hazard(after,q[0])&32)!=0)==hasTarget,"actual private paid pressure vs body receipt");
                    }else deny(a,b,seat,q[0]);
                }
                System.out.println("PASS native private green flame seat="+seat+" hard="+hard+" mode="+mode);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("green flame authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }

    public static final class PrivateCursedFlamePressureRestoreSmoke {
        public static void main(String[] args)throws Exception{
            java.nio.file.Path path=Paths.get(args[0]);String t0=CoopNativeServer.newToken(),t1=CoopNativeServer.newToken();
            CoopNativeServer server=new CoopNativeServer(0,t0,t1);AtomicReference<Throwable> failure=new AtomicReference<>();
            AtomicReference<int[]> proof=new AtomicReference<>();java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);
            Thread authority=new Thread(()->{try{
                CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-private-green-restore-"),"0.3.2fix1",1006);
                try(CoopRoomStore room=new CoopRoomStore(path)){
                    com.watabou.utils.Bundle saved=room.read();int[] q=saved.getIntArray("green_pressure_fixture");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restoreVisionDiagnostic(saved)){
                        Hero h=r.party.heroes()[q[0]];
                        Wand w=h.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfCursedFlame.class);
                        Char victim=(Char)Actor.findById(q[2]);
                        check(w!=null&&r.party.ownerOf(w)==h&&w.curCharges==q[4]&&victim!=null&&victim.HP==q[3]
                                &&PrivateCursedFlamePressureSmoke.web(q[1])==0
                                &&PrivateCursedFlamePressureSmoke.flame(r).provenOwnerAt(victim.pos)==h
                                &&r.floor.traps.get(q[1])!=null&&r.floor.traps.get(q[1]).visible&&!r.floor.traps.get(q[1]).active
                                &&w.coopCanZap(h,q[1]),"fresh JVM actual pressure-cleared Web, inert trap, charge and owned flame");
                        long credit=r.party.combatStats().run(q[0]).dealt,other=r.party.combatStats().run(1-q[0]).dealt;
                        proof.set(q);ready.countDown();server.serve(r);
                        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CursedBurning burning=victim.buff(
                                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CursedBurning.class);
                        check(victim.HP<q[3]&&burning!=null&&burning.responsibleChar(victim)==h
                                &&r.party.combatStats().run(q[0]).dealt>credit&&r.party.combatStats().run(1-q[0]).dealt==other,
                                "actual restored native delayed flame damage and burning credited to original owner");
                    }
                }
            }catch(Throwable ex){failure.set(ex);ready.countDown();server.close();}},"private-native-green-restored-authority");authority.start();
            try{
                check(ready.await(60,java.util.concurrent.TimeUnit.SECONDS),"restored native green pressure fixture ready");
                if(failure.get()!=null)throw new AssertionError("restored green pressure fixture failed",failure.get());
                int[] q=proof.get();
                try(Remote a=new Remote(server.port(),0,t0);Remote b=new Remote(server.port(),1,t1)){
                    Remote h=q[0]==0?a:b;CoopFreerunnerNetworkSmoke.due(a,b,q[0]);
                    check(PrivateDirectTargetSmoke.wand(h.f(),PrivateCursedFlamePressureSmoke.TYPE).getInt("wandCharges")==q[4]
                            &&PrivateCursedFlamePressureSmoke.trap(h.f(),q[1])>=0
                            &&(PrivateCursedFlamePressureSmoke.hazard(h.f(),q[1])&32)==0,
                            "restored inert anchor, original physical charge and cleared Web on TCP");
                    PrivateCorrosionPathSmoke.waitDamage(a,b,q[0],q[2],false,false);
                }
                System.out.println("PASS restored native private green flame seat="+q[0]);
            }finally{server.close();authority.join(10000);
                if(failure.get()!=null)throw new AssertionError("restored green flame authority failed",failure.get());
                check(!authority.isAlive(),"authority stopped");
            }
        }
    }
}
