package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.EtherealChains;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LloydsBeacon;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SkeletonKey;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Controlled position/target fixtures in a real generated floor; every cast is a native actor input. */
public final class CoopChainsSmoke {
    public static Rat fixture(CoopGeneratedRun r,int slot){
        Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
        int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
        a.pos=c-2;b.pos=c-w;
        Rat rat=new Rat();rat.pos=c;rat.HT=rat.HP=500;rat.state=rat.PASSIVE;
        r.floor.mobs.add(rat);Actor.addDelayed(rat,100f);
        r.party.refreshVision();
        return rat;
    }
    static int anchor(CoopGeneratedRun r,Hero a,EtherealChains c){
        for(int cell=0;cell<r.floor.length();cell++)
            if(r.floor.insideMap(cell)&&a.fieldOfView[cell]&&r.floor.distance(a.pos,cell)>=1
                    &&r.floor.passable[cell]&&r.floor.traps.get(cell)==null&&r.floor.plants.get(cell)==null
                    &&r.floor.getTransition(cell)==null&&Actor.findChar(cell)==null&&c.canCastForCoop(a,cell))return cell;
        throw new AssertionError("missing native anchor");
    }
    private static float time(Hero h){return Actor.absoluteTime()+h.cooldown();}
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-chains-"),"0.3.2fix1",1006);
        if(args[1].equals("read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                EtherealChains c=(EtherealChains)a.belongings.artifact,d=(EtherealChains)b.belongings.misc;
                check(c.coopCharge()==6&&d.coopCharge()==5&&c.level()==2
                        &&a.buff(EtherealChains.chainsRecharge.class)!=null&&b.buff(EtherealChains.chainsRecharge.class)!=null,
                        "native equipment/charge/passive restored");
                c.charge(b,2);check(c.coopCharge()==6,"foreign restoration charge blocked");
                c.charge(a,1);check(c.coopCharge()==7&&d.coopCharge()==5,"native fractional charge restored");
                com.watabou.utils.Bundle before=new com.watabou.utils.Bundle(),after=new com.watabou.utils.Bundle(),mate=new com.watabou.utils.Bundle();
                c.storeInBundle(before);
                a.earnExp(a.maxExp()/2,Rat.class);
                c.storeInBundle(after);d.storeInBundle(mate);
                check(after.getInt("exp")>before.getInt("exp")&&after.getFloat("partialcharge")>before.getFloat("partialcharge")
                        &&mate.getInt("exp")==0,"native XP charge belongs to the actual earning hero");
                System.out.println("PASS fresh JVM chains owner, fractional meter and native experience seat="+slot);
            }return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            CoopTransitionSmoke.clearThreats(r);
            Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            EtherealChains c=new EtherealChains(),d=new EtherealChains();
            c.level(2);c.identify(false);d.identify(false);
            check(c.collect(a.belongings.backpack)&&d.collect(b.belongings.backpack),"native chain fixtures");
            CoopEquipmentSmoke.equip(r,a,c,CoopEquipment.ARTIFACT);
            CoopEquipmentSmoke.equip(r,b,d,CoopEquipment.MISC);
            Rat rat=fixture(r,slot);
            int src=a.pos,enemy=rat.pos;
            c.charge(b,100);check(c.coopCharge()==5,"foreign direct charge rejected");
            check(c.coopCastAllowed(a)&&d.coopCastAllowed(b)&&c.canCastForCoop(a,enemy),"native pull available");
            CoopEquipmentSmoke.act(r,a,Kind.CAST_CHAINS,handle(r,b,d),enemy,false);
            CoopEquipmentSmoke.act(r,a,Kind.CAST_CHAINS,handle(r,a,c),b.pos,false);
            Buff immunity=Buff.affect(a,MagicImmune.class,10);
            CoopEquipmentSmoke.act(r,a,Kind.CAST_CHAINS,handle(r,a,c),enemy,false);immunity.detach();
            c.cursed=true;
            CoopEquipmentSmoke.act(r,a,Kind.CAST_CHAINS,handle(r,a,c),enemy,false);c.cursed=false;
            CoopFirstShopSmoke.untilDue(r,a);
            float t=time(a),bt=time(b);int old=handle(r,a,c);
            CoopEquipmentSmoke.act(r,a,Kind.CAST_CHAINS,old,enemy,true);
            check(rat.pos==src+1&&a.pos==src&&c.coopCharge()==4&&d.coopCharge()==5
                    &&Math.abs(time(a)-t-1)<.001f&&Math.abs(time(b)-bt)<.001f,"native pull charge and clocks");
            CoopEquipmentSmoke.act(r,a,Kind.CAST_CHAINS,old,enemy,false);
            rat.pos=enemy;a.talents.get(1).put(Talent.STRENGTHEN_CHAIN,2);r.party.refreshVision();
            CoopFirstShopSmoke.untilDue(r,a);t=time(a);bt=time(b);
            CoopEquipmentSmoke.act(r,a,Kind.CAST_CHAINS,handle(r,a,c),enemy,true);
            check(rat.pos==src+1&&rat.buff(Cripple.class)!=null&&c.coopCharge()==3&&Math.abs(time(a)-t)<.001f
                    &&Math.abs(time(b)-bt)<.001f,"rank two native zero-time cripple pull");
            rat.destroyWithoutRewards();r.party.refreshVision();
            int dst=anchor(r,a,c),cost=r.floor.distance(a.pos,dst);
            a.rooted=true;
            check(!c.canCastForCoop(a,dst),"rooted location rejected");
            a.rooted=false;
            CoopFirstShopSmoke.untilDue(r,a);t=time(a);bt=time(b);
            CoopEquipmentSmoke.act(r,a,Kind.CAST_CHAINS,handle(r,a,c),dst,true);
            check(a.pos==dst&&c.coopCharge()==3-cost+(cost>1?1:0)&&d.coopCharge()==5
                    &&Math.abs(time(a)-t-1)<.001f&&Math.abs(time(b)-bt)<.001f,"native anchor movement and refund");
            // Store explicit controlled fractional state after testing native casts.
            c.charge(a,2*(6-c.coopCharge()));
            // Preserve native fraction, then arrange exactly one half charge using the real charge method.
            check(c.coopCharge()==6,"fixture charge");
            c.charge(a,1);
            check(c.coopCharge()==6&&d.coopCharge()==5,"fraction retained");
            r.party.refreshVision();
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
            System.out.println("PASS native chains enemy/anchor, private charge, rank two, invalid target/owner/curse/immunity seat="+slot);
        }
    }

    public static final class BeaconSmoke {
        private static void act(CoopGeneratedRun r,Hero h,Kind kind,LloydsBeacon item,int target,boolean valid){
            CoopEquipmentSmoke.act(r,h,kind,handle(r,h,item),target,valid);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-beacon-"),"0.3.2fix1",1006);
            if(args[1].equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                    LloydsBeacon c=(LloydsBeacon)a.belongings.artifact,d=(LloydsBeacon)b.belongings.misc;
                    check(c.level()==1&&c.coopCharge()==4&&c.coopCap()==4&&d.coopCharge()==0,"exact upgraded meter restore");
                    check(c.coopMarkerDepth()==1&&d.coopMarkerDepth()==1&&c.coopMarkerCell()!=d.coopMarkerCell(),"separate markers restored");
                    check(a.buff(LloydsBeacon.beaconRecharge.class)!=null&&b.buff(LloydsBeacon.beaconRecharge.class)!=null,"passives restored");
                    Bundle state=new Bundle();d.storeInBundle(state);
                    check(Math.abs(state.getFloat("partialcharge")-.399f)<.0001f,"fractional recharge restored");
                    d.charge(a,100);check(d.coopCharge()==0,"foreign recharge rejected after restore");
                    d.charge(b,5);check(d.coopCharge()==1,"fraction combines with actual owner recharge");
                    System.out.println("PASS native beacon fresh JVM, upgraded cap, personal markers and fractional recharge seat="+slot);
                }return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                CoopTransitionSmoke.clearThreats(r);
                Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                LloydsBeacon c=new LloydsBeacon(),d=new LloydsBeacon();c.identify(false);d.identify(false);
                check(c.collect(a.belongings.backpack)&&d.collect(b.belongings.backpack),"native beacon fixtures");
                CoopEquipmentSmoke.equip(r,a,c,CoopEquipment.ARTIFACT);CoopEquipmentSmoke.equip(r,b,d,CoopEquipment.MISC);
                Rat rat=fixture(r,slot);
                int src=a.pos,mate=b.pos,enemy=rat.pos;
                check(c.coopCharge()==0&&d.coopCharge()==0,"original empty meter");
                c.charge(b,100);check(c.coopCharge()==0,"foreign recharge rejected");
                CoopFirstShopSmoke.untilDue(r,a);float t=time(a),bt=time(b);
                act(r,a,Kind.BEACON_SET,c,0,true);
                check(c.coopMarkerCell()==src&&d.coopMarkerCell()==-1&&Math.abs(time(a)-t-1)<.001f
                        &&Math.abs(time(b)-bt)<.001f,"free private marker costs owner's turn only");
                act(r,b,Kind.BEACON_SET,d,0,false);
                c.fillBattleCharge();
                CoopEquipmentSmoke.act(r,a,Kind.CAST_BEACON,handle(r,b,d),enemy,false);
                act(r,a,Kind.CAST_BEACON,c,mate,false);
                Buff immunity=Buff.affect(a,MagicImmune.class,10);
                act(r,a,Kind.CAST_BEACON,c,enemy,false);immunity.detach();
                a.pos=src+r.floor.width();b.pos=src;r.party.refreshVision();
                act(r,a,Kind.BEACON_RETURN,c,0,false);
                check(c.coopCharge()==3,"occupied marker cannot consume charge");
                b.pos=mate;r.party.refreshVision();
                CoopFirstShopSmoke.untilDue(r,a);t=time(a);bt=time(b);
                act(r,a,Kind.BEACON_RETURN,c,0,true);
                check(a.pos==src&&b.pos==mate&&c.coopCharge()==0&&Math.abs(time(a)-t-1)<.001f
                        &&Math.abs(time(b)-bt)<.001f,"native return and independent clocks");
                c.fillBattleCharge();
                CoopFirstShopSmoke.untilDue(r,a);t=time(a);bt=time(b);
                act(r,a,Kind.CAST_BEACON,c,enemy,true);
                check(rat.pos!=enemy&&a.pos==src&&b.pos==mate&&c.level()==1&&c.coopCharge()==2&&d.coopCharge()==0
                        &&Math.abs(time(a)-t-1)<.001f&&Math.abs(time(b)-bt)<.001f,"native enemy zap and progression");
                rat.destroyWithoutRewards();r.party.refreshVision();
                act(r,b,Kind.BEACON_SET,d,0,true);
                CoopFirstShopSmoke.untilDue(r,a);t=time(a);bt=time(b);
                act(r,a,Kind.CAST_BEACON,c,src,true);
                check(a.pos!=src&&b.pos==mate&&c.coopMarkerCell()==src&&c.coopCharge()==1
                        &&Math.abs(time(a)-t-1)<.001f&&Math.abs(time(b)-bt)<.001f,"self displacement only");
                c.fillBattleCharge();d.charge(b,3);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                System.out.println("PASS native beacon set/return, enemy/self zap, private charge and clocks, occupied and invalid casts seat="+slot);
            }
        }
    }

    public static final class KeySmoke {
        public static int fixture(CoopGeneratedRun r,int slot){
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            r.party.heroes()[slot].pos=c-2;r.party.heroes()[1-slot].pos=c+w;
            Level.set(c-1,Terrain.LOCKED_DOOR);r.party.refreshVision();
            return c;
        }
        private static void use(CoopGeneratedRun r,Hero h,SkeletonKey key,int target,boolean ok){
            CoopEquipmentSmoke.act(r,h,Kind.KEY_INSERT,handle(r,h,key),target,ok);
        }
        private static void fill(SkeletonKey key,Hero owner){key.charge(owner,100);check(key.coopCharge()==key.coopCap(),"full native cap");}
        private static int ironLocks(CoopGeneratedRun r){
            int n=0;for(int t:r.floor.map)if(t==Terrain.LOCKED_DOOR)n++;return n;
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-key-"),"0.3.2fix1",1006);
            if(args[1].equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                    SkeletonKey key=(SkeletonKey)a.belongings.artifact;
                    check(key.coopCharge()==key.coopCap()&&key.coopCap()>=5&&a.buff(SkeletonKey.keyRecharge.class)!=null,
                        "upgraded exact meter and passive restored");
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    int wall=a.pos+1;
                    check(r.floor.solid[wall]&&r.floor.blobs.get(SkeletonKey.KeyWall.class).cur[wall]>0,"actual wall restored");
                    for(int i=0;i<2000&&r.floor.solid[wall];i++){
                        Actor due=r.driver.due();
                        if(due instanceof Hero)CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
                        CoopTransitionSmoke.advance(r);
                    }
                    check(!r.floor.solid[wall]&&r.floor.passable[wall]&&r.floor.blobs.get(SkeletonKey.KeyWall.class).volume==0,
                            "native wall expires and restores shared flags");
                    check(b.isAlive(),"teammate remains active");
                    System.out.println("PASS fresh JVM native key cap, passive, wall persistence/expiry seat="+slot);
                }return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                CoopTransitionSmoke.clearThreats(r);
                Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                SkeletonKey key=new SkeletonKey();for(int i=0;i<4;i++)key.upgrade();
                key.identify(false);check(key.collect(a.belongings.backpack),"key collection");
                CoopEquipmentSmoke.equip(r,a,key,CoopEquipment.ARTIFACT);
                int c=fixture(r,slot),w=r.floor.width(),src=a.pos,door=c-1;
                int expected=ironLocks(r);
                for(int i=0;i<expected;i++)Notes.add(new IronKey(Dungeon.depth));
                int shared=Notes.keyCount(new IronKey(Dungeon.depth));
                key.charge(b,100);check(key.coopCharge()==3,"foreign charge rejected");
                fill(key,a);
                CoopEquipmentSmoke.act(r,b,Kind.KEY_INSERT,handle(r,a,key),door,false);
                CoopFirstShopSmoke.untilDue(r,a);float t=time(a),bt=time(b);int charge=key.coopCharge();
                use(r,a,key,door,true);
                check(r.floor.map[door]==Terrain.DOOR&&key.coopCharge()==charge-1&&Math.abs(time(a)-t-1)<.001f
                    &&Math.abs(time(b)-bt)<.001f&&Notes.keyCount(new IronKey(Dungeon.depth))==shared-1,"native iron lock, excess shared key and owner clock");
                // A teammate picking up the now redundant physical key does not duplicate it.
                r.floor.drop(new IronKey(Dungeon.depth),b.pos);r.party.refreshVision();
                CoopEquipmentSmoke.act(r,b,Kind.PICKUP_KEY,-1,0,true);
                check(Notes.keyCount(new IronKey(Dungeon.depth))==shared-1,"team pickup excess after artifact unlock");
                fill(key,a);charge=key.coopCharge();use(r,a,key,door,true);
                check(r.floor.map[door]==Terrain.HERO_LKD_DR&&key.coopCharge()==charge-2,"relock shared actual terrain");
                b.pos=c;r.party.refreshVision();charge=key.coopCharge();
                CoopEquipmentSmoke.act(r,b,Kind.UNLOCK,door,Terrain.HERO_LKD_DR,true);
                check(r.floor.map[door]==Terrain.DOOR&&key.coopCharge()==charge,"other seat forces door without consuming owner's charge");
                // Each native chest opens exactly once. The fixture keeps both chests real.
                b.pos=c+w;Level.set(door,Terrain.OPEN_DOOR);r.party.refreshVision();
                Rat blocker=new Rat();blocker.pos=door;blocker.HT=blocker.HP=500;blocker.state=blocker.PASSIVE;
                r.floor.mobs.add(blocker);Actor.addDelayed(blocker,100f);
                Food scattered=new Food();r.floor.drop(scattered,door);r.party.refreshVision();
                fill(key,a);charge=key.coopCharge();use(r,a,key,door,true);
                check(blocker.pos==c&&r.floor.map[door]==Terrain.HERO_LKD_DR&&key.coopCharge()==charge-2,"native hostile door displacement");
                int found=0;
                for(Heap heap:r.floor.heaps.valueList())if(heap.items.contains(scattered)){
                    check(heap.pos!=door,"actual food displaced");found++;heap.remove(scattered);break;
                }
                check(found==1&&r.floor.heaps.get(door)==null,"no duplicated scattered item");
                blocker.destroyWithoutRewards();r.party.refreshVision();
                use(r,a,key,door,true);Level.set(door,Terrain.EMPTY);
                int gold=src-w,crystal=src+w;
                Heap gh=r.floor.drop(new Food(),gold),ch=r.floor.drop(new Food(),crystal);
                gh.type=Heap.Type.LOCKED_CHEST;ch.type=Heap.Type.CRYSTAL_CHEST;r.party.refreshVision();
                fill(key,a);charge=key.coopCharge();use(r,a,key,gold,true);
                check(gh.type==Heap.Type.HEAP&&key.coopCharge()==charge-2,"native golden chest");
                fill(key,a);charge=key.coopCharge();use(r,a,key,crystal,true);
                check(ch.type==Heap.Type.HEAP&&key.coopCharge()==charge-5,"native crystal chest");
                // Crystal door and free artifact reopen.
                Level.set(door,Terrain.CRYSTAL_DOOR);r.party.refreshVision();
                fill(key,a);charge=key.coopCharge();use(r,a,key,door,true);
                check(r.floor.map[door]==Terrain.EMPTY&&key.coopCharge()==charge-5,"native crystal door");
                Level.set(door,Terrain.HERO_LKD_DR);r.party.refreshVision();charge=key.coopCharge();
                use(r,a,key,door,true);check(r.floor.map[door]==Terrain.DOOR&&key.coopCharge()==charge,"free artifact reopen");
                Level.set(door,Terrain.EMPTY);b.pos=door;r.party.refreshVision();
                fill(key,a);charge=key.coopCharge();use(r,a,key,c,false);
                check(key.coopCharge()==charge&&!r.floor.solid[door],"ally-safe wall atomic rejection");
                b.pos=c+w;
                Rat wallEnemy=new Rat();wallEnemy.pos=door;wallEnemy.HT=wallEnemy.HP=500;wallEnemy.state=wallEnemy.PASSIVE;
                r.floor.mobs.add(wallEnemy);Actor.addDelayed(wallEnemy,100f);
                r.party.refreshVision();use(r,a,key,c,true);
                check(wallEnemy.pos==c,"actual wall hostile displacement");
                wallEnemy.destroyWithoutRewards();r.party.refreshVision();
                check(key.coopCharge()==charge-2&&r.floor.solid[door]&&!r.floor.passable[door],"native actual blocking wall");
                check((hazard(r,a,door)&(1<<28))!=0&&(hazard(r,b,door)&(1<<28))!=0,"both seats see wall projection");
                fill(key,a);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                System.out.println("PASS native iron/gold/crystal locks, shared extra keys, free teammate breach, safe wall and private clock seat="+slot);
            }
        }
        private static int hazard(CoopGeneratedRun r,Hero h,int c){
            int[] pairs=CoopWorldJournal.visibleHazards(r.floor,h.fieldOfView);
            for(int i=0;i<pairs.length;i+=2)if(pairs[i]==c)return pairs[i+1];
            return 0;
        }
    }
}
