package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bee;
import com.shatteredpixel.shatteredpixeldungeon.items.*;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfHoneyedHealing;
import java.nio.file.*;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ScaleArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.*;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Longsword;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDragonsBreath;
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
    public static final class FriendlyFireSmoke {
        public static int fixture(CoopGeneratedRun r,int slot){
            int c=CoopWandAreaSmoke.blastCenter(r);
            Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            a.pos=c-2;b.pos=c;a.HT=a.HP=b.HT=b.HP=500;r.party.refreshVision();
            return c;
        }
        private static void vote(CoopGeneratedRun r,int slot,Kind kind){
            CoopActorInputs in=r.party.inputs();long a=r.party.heroes()[0].actionSpendCount(),b=r.party.heroes()[1].actionSpendCount();
            check(in.submit(slot,++CoopTransitionSmoke.seq,in.epoch(),kind,-1,0),"settings input");
            check(r.party.heroes()[0].actionSpendCount()==a&&r.party.heroes()[1].actionSpendCount()==b,"setting spends neither hero's turn");
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-friendly-"),"0.3.2fix1",1006);
            if(args[1].equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    CoopActorInputs in=r.party.inputs();
                    check(in.friendlyFire()&&!in.friendlyVote(0)&&!in.friendlyVote(1),"restore enabled, no pending votes");
                    for(int i=0;i<2;i++)in.setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(in.lastSequence(0),in.lastSequence(1));
                    vote(r,1-slot,Kind.FRIENDLY_FIRE_OFF);check(!in.friendlyFire(),"peer disables restored option");
                    System.out.println("PASS friendly fire room setting fresh JVM seat="+slot);
                }return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                CoopTransitionSmoke.clearThreats(r);int c=fixture(r,slot);
                Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                CoopActorInputs in=r.party.inputs();
                EtherealChains chains=new EtherealChains();chains.identify(false);check(chains.collect(a.belongings.backpack),"chain fixture");
                CoopEquipmentSmoke.equip(r,a,chains,CoopEquipment.ARTIFACT);
                com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand blast=CoopWandAreaSmoke.collect(a,new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave(),4);
                b.pos=c-1;r.party.refreshVision();int hp=b.HP;
                check(!in.friendlyFire(),"safe default");
                CoopEquipmentSmoke.act(r,a,Kind.ATTACK,b.id(),0,false);
                b.damage(7,a,DamageTag.PHYSICAL);b.damageFromHeroCast(a,7,blast,DamageTag.MAGICAL);
                check(b.HP==hp,"known direct and cast friendly damage blocked");
                b.damage(5,new Rat(),DamageTag.PHYSICAL);check(b.HP<hp,"hostile damage unaffected");
                b.pos=c;r.party.refreshVision();int q=chains.coopCharge();
                CoopEquipmentSmoke.act(r,a,Kind.CAST_CHAINS,handle(r,a,chains),b.pos,false);
                check(chains.coopCharge()==q&&b.pos==c,"default blocks displacement without consuming charge");
                vote(r,slot,Kind.FRIENDLY_FIRE_ON);
                check(!in.friendlyFire()&&in.friendlyVote(slot)&&!in.friendlyVote(1-slot),"one seat cannot enable");
                in.setConnected(1-slot,false);in.setConnected(1-slot,true);
                check(!in.friendlyVote(slot)&&!in.friendlyFire(),"disconnect cancels pending proposal");
                vote(r,slot,Kind.FRIENDLY_FIRE_ON);long epoch=in.epoch();
                vote(r,1-slot,Kind.FRIENDLY_FIRE_ON);
                check(in.friendlyFire()&&in.epoch()>epoch&&!in.friendlyVote(0)&&!in.friendlyVote(1),"both consent, input boundary");
                CoopEquipmentSmoke.act(r,a,Kind.CAST_CHAINS,handle(r,a,chains),b.pos,true);
                check(b.pos==c-1&&chains.coopCharge()==q-1,"native teammate pull");
                hp=b.HP;
                for(int i=0;i<12&&hp==b.HP;i++)CoopEquipmentSmoke.act(r,a,Kind.ATTACK,b.id(),0,true);
                check(b.HP<hp,"actual native melee hits teammate");
                hp=a.HP;
                for(int i=0;i<12&&hp==a.HP;i++)CoopEquipmentSmoke.act(r,b,Kind.ATTACK,a.id(),0,true);
                check(a.HP<hp,"both directions native melee");
                b.pos=c;r.party.refreshVision();hp=b.HP;int charge=blast.curCharges;
                CoopEquipmentSmoke.act(r,a,Kind.ZAP_WAND,handle(r,a,blast),b.pos,true);
                check(b.pos!=c&&b.HP<hp&&blast.curCharges==charge-1,"native blast damages and displaces teammate");
                LloydsBeacon beacon=new LloydsBeacon();beacon.identify(false);check(beacon.collect(a.belongings.backpack),"beacon fixture");
                CoopEquipmentSmoke.equip(r,a,beacon,CoopEquipment.MISC);beacon.fillBattleCharge();
                b.pos=c;r.party.refreshVision();int beaconCharge=beacon.coopCharge();
                CoopFirstShopSmoke.untilDue(r,a);
                // Model the existing combat linger after a recent PvP action.
                // No damage, movement, cooldown or actual spell is stubbed.
                r.party.noteFriendlyAction(a,b);r.party.refreshVision();
                check(in.mode()==CoopActorInputs.Mode.COMBAT,"already in combat before forced movement");
                long prePushEpoch=in.epoch();
                check(in.submit(1-slot,++CoopTransitionSmoke.seq,prePushEpoch,Kind.WAIT,-1,0),"victim queues old-position action");
                int beforeTeleportHP=b.HP;
                CoopEquipmentSmoke.act(r,a,Kind.CAST_BEACON,handle(r,a,beacon),c,true);
                check(b.pos!=c&&a.pos==c-2&&beacon.coopCharge()==beaconCharge-1,"native teammate beacon displacement");
                check(b.HP==beforeTeleportHP&&in.mode()==CoopActorInputs.Mode.COMBAT&&in.epoch()>prePushEpoch
                        &&in.takeForScheduledHero(b)==null,"non-damaging forced move invalidates old queued input even in stable combat");
                SkeletonKey key=new SkeletonKey();key.identify(false);check(key.collect(a.belongings.backpack),"key fixture");
                CoopEquipmentSmoke.remove(r,a,chains);CoopEquipmentSmoke.equip(r,a,key,CoopEquipment.ARTIFACT);
                int door=c-1;b.pos=door;Level.set(door,Terrain.OPEN_DOOR);r.party.refreshVision();
                CoopEquipmentSmoke.act(r,a,Kind.KEY_INSERT,handle(r,a,key),door,true);
                check(b.pos==c&&r.floor.map[door]==Terrain.HERO_LKD_DR,"native teammate door knockback");
                Level.set(door,Terrain.EMPTY);r.party.refreshVision();
                vote(r,1-slot,Kind.FRIENDLY_FIRE_OFF);
                check(!in.friendlyFire(),"either seat disables");
                b.pos=c-1;r.party.refreshVision();
                CoopEquipmentSmoke.act(r,a,Kind.ATTACK,b.id(),0,false);
                hp=b.HP;b.damageFromHeroCast(a,7,blast,DamageTag.MAGICAL);check(b.HP==hp,"protection immediately restored");
                vote(r,0,Kind.FRIENDLY_FIRE_ON);vote(r,1,Kind.FRIENDLY_FIRE_ON);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                b.damageFromHeroCast(a,b.HP+1000,blast,DamageTag.MAGICAL);
                check(r.party.life(1-slot)==CoopParty.Life.DOWNED,"PvP lethal hit uses real downed lifecycle");
                vote(r,slot,Kind.FRIENDLY_FIRE_OFF);
                check(!r.party.friendlyTarget(a,b),"downed teammate cannot be attacked");
                System.out.println("PASS safe default, mutual consent, both native melee directions, pull, blast, beacon, key knockback, hostile damage, opt-out and downing seat="+slot);
            }
        }
    }

    public static final class AlchemySmoke {
        public static int fixture(CoopGeneratedRun r,int slot){
            CoopTransitionSmoke.clearThreats(r);
            int c=CoopWandAreaSmoke.blastCenter(r);
            r.party.heroes()[slot].pos=c-1;r.party.heroes()[1-slot].pos=c+1;
            Level.set(c,Terrain.ALCHEMY);Dungeon.energy=0;r.party.refreshVision();return c;
        }
        private static com.shatteredpixel.shatteredpixeldungeon.items.Item put(Hero h,com.shatteredpixel.shatteredpixeldungeon.items.Item item,int n){
            item.identify(false);item.quantity(n);check(item.collect(h.belongings.backpack),"fixture owned");return h.belongings.backpack.contains(item)?item:h.belongings.getSimilar(item);
        }
        private static int energyHandle(CoopGeneratedRun r,Hero h){
            for(CoopWorldJournal.HeapView view:r.driver.journal().snapshot(r.party.slotOf(h)).visibleHeaps)
                if(view.cell==h.pos)return view.energyHandle;
            throw new AssertionError("missing energy heap");
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-alchemy-"),"0.3.2fix1",1006);
            if(args[1].equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                    check(Dungeon.energy==8&&count(a,com.shatteredpixel.shatteredpixeldungeon.items.food.StewedMeat.class)==3
                            &&count(b,com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfIntuition.class)==2,"restored energy and native outputs");
                    System.out.println("PASS restored shared energy and private outputs seat="+slot);
                }return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                int c=fixture(r,slot);
                Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                com.shatteredpixel.shatteredpixeldungeon.items.Item pot=put(a,new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost(),2);
                com.shatteredpixel.shatteredpixeldungeon.items.Item scroll=put(b,new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify(),1);
                com.shatteredpixel.shatteredpixeldungeon.items.Item seed=put(a,new com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Seed(),3);
                com.shatteredpixel.shatteredpixeldungeon.items.Item meat=put(a,new com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat(),3);
                check(CoopAlchemy.available(r.party,a)&&CoopAlchemy.available(r.party,b),"both station quotes");
                CoopEquipmentSmoke.act(r,a,Kind.ALCHEMY_CRAFT,handle(r,a,pot),1,false);
                r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal(8),a.pos);
                r.floor.drop(new com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat(),a.pos);
                int crystal=energyHandle(r,a);
                CoopEquipmentSmoke.act(r,a,Kind.PICKUP_ENERGY,crystal,0,true);
                check(Dungeon.energy==8&&energyHandle(r,a)==-1,"only energy picked up beneath ordinary heap");
                CoopEquipmentSmoke.act(r,a,Kind.PICKUP_ENERGY,crystal,0,false);
                CoopEquipmentSmoke.act(r,a,Kind.ALCHEMY_CRAFT,handle(r,b,scroll),3,false);
                int old=handle(r,a,pot);CoopFirstShopSmoke.untilDue(r,a);
                float clock=time(a),mate=time(b);
                CoopEquipmentSmoke.act(r,a,Kind.ALCHEMY_CRAFT,old,1,true);
                check(Dungeon.energy==4&&pot.quantity()==1&&count(a,com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfSnapFreeze.class)==1
                        &&Math.abs(time(a)-clock)<.001f&&Math.abs(time(b)-mate)<.001f,"native exotic output, exact price, neither clock advances");
                CoopEquipmentSmoke.act(r,a,Kind.ALCHEMY_CRAFT,old,1,false);
                CoopEquipmentSmoke.act(r,b,Kind.ALCHEMY_CRAFT,handle(r,b,scroll),3,true);
                check(count(b,com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfIntuition.class)==2,"native runestone output private");
                Dungeon.LimitedDrops.COOKING_HP.count=0;
                CoopEquipmentSmoke.act(r,a,Kind.ALCHEMY_CRAFT,handle(r,a,seed),4,true);
                check(!a.belongings.backpack.contains(seed)&&count(a,com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing.class)>=1
                        &&Dungeon.LimitedDrops.COOKING_HP.count==1,"native three seeds and limited healing ledger");
                CoopEquipmentSmoke.act(r,a,Kind.ALCHEMY_CRAFT,handle(r,a,meat),7,true);
                check(count(a,com.shatteredpixel.shatteredpixeldungeon.items.food.StewedMeat.class)==3&&!a.belongings.backpack.contains(meat),"native three meat recipe");
                CoopEquipmentSmoke.act(r,a,Kind.ALCHEMY_ENERGIZE,handle(r,a,pot),2,false);
                int h=handle(r,a,pot),before=Dungeon.energy;
                CoopEquipmentSmoke.act(r,a,Kind.ALCHEMY_ENERGIZE,h,1,true);
                check(Dungeon.energy==before+6&&!a.belongings.backpack.contains(pot),"exact conversion");
                CoopEquipmentSmoke.act(r,a,Kind.ALCHEMY_ENERGIZE,h,1,false);
                check(Dungeon.energy==8,"exact shared energy");
                com.shatteredpixel.shatteredpixeldungeon.items.Item map=put(b,new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping(),2);
                CoopEquipmentSmoke.act(r,b,Kind.ALCHEMY_CRAFT,handle(r,b,map),2,true);
                check(Dungeon.energy==2&&count(b,com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfForesight.class)==1,"native exotic scroll and exact cost");
                CoopEquipmentSmoke.act(r,b,Kind.ALCHEMY_ENERGIZE,handle(r,b,map),1,true);
                check(Dungeon.energy==8,"final exact shared energy");
                a.pos=c-3;r.party.refreshVision();check(!CoopAlchemy.available(r.party,a),"not adjacent");
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                System.out.println("PASS native station energy pickup, prices, zero time, recipes, limited drop, foreign/stale rejection seat="+slot);
            }
        }
    }

    public static final class AdvancedAlchemySmoke {
        private static CoopAlchemy.Plan plan(CoopGeneratedRun r,Hero h,Class<?> type){
            r.driver.journal().snapshot(r.party.slotOf(h));
            for(CoopAlchemy.Plan p:CoopAlchemy.plans(r.party,h))if(p.recipe.getClass()==type)return p;
            throw new AssertionError("missing native plan "+type.getSimpleName());
        }
        private static void craft(CoopGeneratedRun r,Hero h,CoopAlchemy.Plan p,boolean valid){
            CoopEquipmentSmoke.act(r,h,Kind.ALCHEMY_PLAN,p.id,p.cost+1,valid);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-advanced-alchemy-"),"0.3.2fix1",1006);
            if(args[1].equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                    check(Dungeon.energy==11&&a.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WellFed.class)!=null
                            &&b.buff(com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfAquaticRejuvenation.AquaHealing.class)!=null,
                            "restored actual effects and shared energy");
                    System.out.println("PASS advanced alchemy restored native products/WellFed seat="+slot);
                }return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                AlchemySmoke.fixture(r,slot);
                Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                Dungeon.energy=25;
                com.shatteredpixel.shatteredpixeldungeon.items.Item seeds=AlchemySmoke.put(a,new com.shatteredpixel.shatteredpixeldungeon.plants.Firebloom.Seed(),2);
                com.shatteredpixel.shatteredpixeldungeon.items.Item seed2=AlchemySmoke.put(a,new com.shatteredpixel.shatteredpixeldungeon.plants.Icecap.Seed(),1);
                com.shatteredpixel.shatteredpixeldungeon.items.Item food=AlchemySmoke.put(a,new Food(),1);
                com.shatteredpixel.shatteredpixeldungeon.items.Item meat=AlchemySmoke.put(a,new com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat(),1);
                com.shatteredpixel.shatteredpixeldungeon.items.Item pasty=AlchemySmoke.put(a,new com.shatteredpixel.shatteredpixeldungeon.items.food.Pasty(),1);
                com.shatteredpixel.shatteredpixeldungeon.items.Item frost=AlchemySmoke.put(b,new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost(),1);
                com.shatteredpixel.shatteredpixeldungeon.items.Item goo=new com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob();
                r.floor.drop(goo,b.pos);r.party.refreshVision();
                CoopEquipmentSmoke.act(r,b,Kind.PICKUP_ITEM,ground(r,b.pos),0,true);
                check(b.belongings.backpack.contains(goo),"native loose boss material pickup");
                com.shatteredpixel.shatteredpixeldungeon.items.Item healing=AlchemySmoke.put(b,new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing(),1);
                CoopAlchemy.Plan mix=plan(r,a,com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion.SeedToPotion.class);
                check(mix.materialHandles.length==3&&mix.materialHandles[0]==mix.materialHandles[1]&&mix.cost==0,"exact repeated seed stack");
                CoopAlchemy.Plan elixir=plan(r,b,com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfAquaticRejuvenation.Recipe.class);
                check(elixir.cost==6&&elixir.id!=mix.id,"private native two-ingredient recipe");
                // Merely rendering the catalogue must not roll random products.
                com.watabou.utils.Random.pushGenerator(98765L);
                int baseline=com.watabou.utils.Random.Int(1000000);com.watabou.utils.Random.popGenerator();
                com.watabou.utils.Random.pushGenerator(98765L);
                for(int n=0;n<4;n++)check(CoopAlchemy.plans(r.party,a).stream().anyMatch(p->p.id==mix.id),"stable plan ids");
                int next=com.watabou.utils.Random.Int(1000000);com.watabou.utils.Random.popGenerator();
                check(next==baseline&&seeds.quantity()==2&&seed2.quantity()==1&&Dungeon.energy==25,"pure catalogue, no reservations");
                craft(r,a,elixir,false);
                CoopEquipmentSmoke.act(r,a,Kind.ALCHEMY_PLAN,mix.id,2,false);
                CoopFirstShopSmoke.untilDue(r,a);float t=time(a),bt=time(b);craft(r,a,mix,true);
                check(!a.belongings.backpack.contains(seeds)&&!a.belongings.backpack.contains(seed2)
                        &&Dungeon.energy==25&&Math.abs(time(a)-t)<.001f&&Math.abs(time(b)-bt)<.001f,"mixed seed native output, one zero-time transaction");
                craft(r,a,mix,false);
                CoopAlchemy.Plan pie=plan(r,a,com.shatteredpixel.shatteredpixeldungeon.items.food.MeatPie.Recipe.class);
                int foods=food.quantity();
                craft(r,a,pie,true);
                check(Dungeon.energy==19&&count(a,com.shatteredpixel.shatteredpixeldungeon.items.food.MeatPie.class)==1
                        &&!a.belongings.backpack.contains(meat)&&!a.belongings.backpack.contains(pasty)
                        &&(foods==1?!a.belongings.backpack.contains(food):food.quantity()==foods-1),"native three-material pie");
                com.shatteredpixel.shatteredpixeldungeon.items.Item realPie=null;
                for(com.shatteredpixel.shatteredpixeldungeon.items.Item item:a.belongings.backpack)if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.MeatPie)realPie=item;
                CoopEquipmentSmoke.act(r,a,Kind.EAT_RATION,handle(r,a,realPie),0,true);
                check(a.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WellFed.class)!=null
                        &&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WellFed.class)==null,"native pie consumption belongs only to eater");
                craft(r,b,elixir,true);
                check(Dungeon.energy==13&&count(b,com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfAquaticRejuvenation.class)==1
                        &&!b.belongings.backpack.contains(goo)&&!b.belongings.backpack.contains(healing),"native elixir consumes actual boss material");
                com.shatteredpixel.shatteredpixeldungeon.items.Item aqua=null;
                for(com.shatteredpixel.shatteredpixeldungeon.items.Item item:b.belongings.backpack)
                    if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfAquaticRejuvenation)aqua=item;
                int aquaId=handle(r,b,aqua);
                CoopEquipmentSmoke.act(r,b,Kind.THROW_POTION,aquaId,a.pos,false);
                CoopEquipmentSmoke.act(r,b,Kind.DRINK_POTION,aquaId,0,true);
                check(b.buff(com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfAquaticRejuvenation.AquaHealing.class)!=null
                        &&a.buff(com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfAquaticRejuvenation.AquaHealing.class)==null
                        &&!b.belongings.backpack.contains(aqua),"native personal elixir effect; no unsupported throw");
                com.shatteredpixel.shatteredpixeldungeon.items.Item fruit=AlchemySmoke.put(a,new com.shatteredpixel.shatteredpixeldungeon.items.food.Blandfruit(),1);
                com.shatteredpixel.shatteredpixeldungeon.items.Item fruitSeed=AlchemySmoke.put(a,new com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Seed(),1);
                CoopAlchemy.Plan fruitPlan=plan(r,a,com.shatteredpixel.shatteredpixeldungeon.items.food.Blandfruit.CookFruit.class);
                craft(r,a,fruitPlan,true);
                boolean cooked=false;
                for(com.shatteredpixel.shatteredpixeldungeon.items.Item item:a.belongings.backpack)
                    if(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.Blandfruit
                            &&((com.shatteredpixel.shatteredpixeldungeon.items.food.Blandfruit)item).potionAttrib instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing)cooked=true;
                check(cooked&&Dungeon.energy==11&&!a.belongings.backpack.contains(fruit)&&!a.belongings.backpack.contains(fruitSeed),"native fruit recipe, exact seed effect");
                CoopAlchemy.Plan brew=plan(r,b,com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.BlizzardBrew.Recipe.class);
                Dungeon.energy=7;craft(r,b,brew,false);check(b.belongings.backpack.contains(frost),"insufficient balance leaves exact ingredient");
                Dungeon.energy=19;craft(r,b,brew,true);
                check(Dungeon.energy==11&&count(b,com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.BlizzardBrew.class)==1
                        &&!b.belongings.backpack.contains(frost),"native advanced single ingredient");
                craft(r,b,brew,false);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                System.out.println("PASS mixed seeds, exact plans, native pie/eating, elixir, brew, shared cost and pure quotes seat="+slot);
            }
        }
    }

    public static final class BrewSmoke {
        public static int fixture(CoopGeneratedRun r,int slot){
            CoopTransitionSmoke.clearThreats(r);
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            a.pos=c-2;b.pos=c+w;
            for(Hero h:new Hero[]{a,b}){
                AlchemySmoke.put(h,new com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.BlizzardBrew(),1);
                AlchemySmoke.put(h,new com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.InfernalBrew(),1);
            }
            r.party.refreshVision();return c;
        }
        private static com.shatteredpixel.shatteredpixeldungeon.items.Item find(Hero h,Class<?> cls){
            for(com.shatteredpixel.shatteredpixeldungeon.items.Item i:h.belongings.backpack)if(i.getClass()==cls)return i;
            throw new AssertionError("missing brew");
        }
        private static void waitTurn(CoopGeneratedRun r,Hero h){
            CoopEquipmentSmoke.act(r,h,Kind.WAIT,-1,0,true);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-brew-"),"0.3.2fix1",1006);
            Class<? extends com.shatteredpixel.shatteredpixeldungeon.items.Item> frost=com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.BlizzardBrew.class,
                    fire=com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.InfernalBrew.class;
            if(args[1].equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard cold=
                            (com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard)r.floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard.class);
                    check(cold!=null&&cold.provenOwnerAt(b.pos)==a&&!r.party.friendlyFire(),"restored exact cold cloud owner");
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    waitTurn(r,b);waitTurn(r,a);
                    check(b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill.class)==null
                            &&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class)==null,"restored friendly protection");
                    System.out.println("PASS restored cloud ownership and default protection seat="+slot);
                }return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                int c=fixture(r,slot);
                Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                com.shatteredpixel.shatteredpixeldungeon.items.Item ice=find(a,frost),flame=find(a,fire);
                Rat enemy=new Rat();enemy.pos=c-r.floor.width();enemy.HT=enemy.HP=100;enemy.state=enemy.PASSIVE;
                r.floor.mobs.add(enemy);Actor.addDelayed(enemy,100f);r.party.refreshVision();
                int iceHandle=handle(r,a,ice);
                CoopEquipmentSmoke.act(r,a,Kind.DRINK_POTION,iceHandle,0,false);
                CoopEquipmentSmoke.act(r,a,Kind.THROW_POTION,handle(r,b,find(b,frost)),c,false);
                CoopEquipmentSmoke.act(r,a,Kind.THROW_POTION,iceHandle,b.pos,false);
                CoopEquipmentSmoke.act(r,a,Kind.THROW_POTION,iceHandle,c,true);
                check(!a.belongings.backpack.contains(ice)&&count(b,frost)==1,"one native owner bottle consumed");
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard cold=
                        (com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard)r.floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard.class);
                check(cold!=null&&cold.volume>0&&cold.provenOwnerAt(b.pos)==a,"cold seeded around teammate with provenance");
                waitTurn(r,b);waitTurn(r,a);
                check(cold.provenOwnerAt(b.pos)==a&&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill.class)==null
                        &&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class)==null,"default protection after diffusion");
                check(enemy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill.class)!=null
                        ||enemy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class)!=null,"actual hostile remains vulnerable");
                enemy.destroyWithoutRewards();r.party.refreshVision();
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                FriendlyFireSmoke.vote(r,slot,Kind.FRIENDLY_FIRE_ON);
                FriendlyFireSmoke.vote(r,1-slot,Kind.FRIENDLY_FIRE_ON);
                for(int i=0;i<3&&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill.class)==null&&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class)==null;i++)
                    waitTurn(r,a);
                check(b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill.class)!=null
                        ||b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class)!=null,"native cold applies after consent");
                cold.fullyClear(); // isolate the other native recipe (no cancellation)
                Buff.detach(b,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill.class);
                Buff.detach(b,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class);
                CoopEquipmentSmoke.act(r,a,Kind.THROW_POTION,handle(r,a,flame),b.pos,true);
                com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno inferno=
                        (com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno)r.floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno.class);
                check(inferno!=null&&inferno.provenOwnerAt(b.pos)==a&&!a.belongings.backpack.contains(flame)&&count(b,fire)==1,"native inferno and ally impact");
                for(int i=0;i<3&&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning.class)==null;i++)waitTurn(r,a);
                check(b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning.class)!=null,"native burn with consent");
                FriendlyFireSmoke.vote(r,1-slot,Kind.FRIENDLY_FIRE_OFF);
                Buff.detach(b,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning.class);
                waitTurn(r,a);waitTurn(r,b);
                check(inferno.provenOwnerAt(b.pos)==a&&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning.class)==null,"inferno protection restored");
                System.out.println("PASS native cloud brews, provenance, default and opt-in friendly effects seat="+slot);
            }
        }
    }

    public static final class ExoticThrowSmoke {
        private static final Class<? extends com.shatteredpixel.shatteredpixeldungeon.items.Item> SNAP=com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfSnapFreeze.class,
                ACID=com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCorrosiveGas.class,
                FOG=com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShroudingFog.class,
                STORM=com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfStormClouds.class;
        public static int fixture(CoopGeneratedRun r,int slot,boolean craft){
            int c=AlchemySmoke.fixture(r,slot),w=r.floor.width();
            r.floor.cleanWalls();r.party.refreshVision();
            Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            if(craft){
                Dungeon.energy=32;
                AlchemySmoke.put(a,new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost(),2);
                AlchemySmoke.put(a,new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfToxicGas(),1);
                AlchemySmoke.put(a,new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility(),1);
                AlchemySmoke.put(a,new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLevitation(),1);
                CoopPotionEconomySmoke.convert(r,a,com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost.class,SNAP);
                CoopPotionEconomySmoke.convert(r,a,com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost.class,SNAP);
                CoopPotionEconomySmoke.convert(r,a,com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfToxicGas.class,ACID);
                CoopPotionEconomySmoke.convert(r,a,com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility.class,FOG);
                CoopPotionEconomySmoke.convert(r,a,com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLevitation.class,STORM);
            }else{
                AlchemySmoke.put(a,new com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfSnapFreeze(),2);
                AlchemySmoke.put(a,new com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCorrosiveGas(),1);
                AlchemySmoke.put(a,new com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShroudingFog(),1);
                AlchemySmoke.put(a,new com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfStormClouds(),1);
            }
            Level.set(c,Terrain.EMPTY);a.pos=c-2;b.pos=c+w;
            a.HT=a.HP=b.HT=b.HP=100;
            Rat enemy=new Rat();enemy.pos=c-w;enemy.HT=enemy.HP=150;enemy.state=enemy.PASSIVE;
            enemy.addProperties(Char.Property.FIERY);
            r.floor.mobs.add(enemy);Actor.addDelayed(enemy,100f);r.floor.cleanWalls();r.party.refreshVision();
            return c;
        }
        private static void throwAt(CoopGeneratedRun r,Hero a,Class<? extends com.shatteredpixel.shatteredpixeldungeon.items.Item> type,int cell,boolean valid){
            CoopEquipmentSmoke.act(r,a,Kind.THROW_POTION,handle(r,a,a.belongings.getItem(type)),cell,valid);
        }
        private static void waitTurn(CoopGeneratedRun r,Hero h){CoopEquipmentSmoke.act(r,h,Kind.WAIT,-1,0,true);}
        private static boolean hasHazard(CoopGeneratedRun r,int viewer,int cell,int bit){
            int[] hz=r.driver.journal().snapshot(viewer).hazards();
            for(int i=0;i<hz.length;i+=2)if(hz[i]==cell&&(hz[i+1]&bit)!=0)return true;
            return false;
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-exotic-throw-"),"0.3.2fix1",1006);
            if(args[1].equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                    int c=b.pos-r.floor.width();
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas acid=
                        (com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas)r.floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas.class);
                    check(acid!=null&&acid.provenCaster()==a&&!r.party.friendlyFire(),"restored actual acid source");
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    waitTurn(r,a);check(b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion.class)==null,"restored FF off");
                    FriendlyFireSmoke.vote(r,slot,Kind.FRIENDLY_FIRE_ON);FriendlyFireSmoke.vote(r,1-slot,Kind.FRIENDLY_FIRE_ON);
                    for(int i=0;i<4&&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion.class)==null;i++)waitTurn(r,a);
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion status=b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion.class);
                    check(status!=null&&status.responsibleChar(b)==a,"native acid applies after consent");
                    FriendlyFireSmoke.vote(r,1-slot,Kind.FRIENDLY_FIRE_OFF);
                    check(status.nextTurnDamage().length==0,"no predicted teammate damage after opt-out");
                    int bh=b.HP;waitTurn(r,a);waitTurn(r,b);check(b.HP==bh&&status.nextTurnDamage().length==0,"no teammate tick after opt-out");
                    acid.fullyClear();Buff.detach(b,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion.class);
                    Rat enemy=(Rat)Actor.findChar(c-r.floor.width());
                    check(enemy!=null,"original hostile remains");
                    // Separate native fiery target for the storm; the test-only
                    // Rat property is not a persisted species property.
                    int fieryCell=enemy.pos;enemy.destroyWithoutRewards();
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental fiery=
                            new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.FireElemental();
                    fiery.pos=fieryCell;fiery.HT=fiery.HP=100;fiery.state=fiery.PASSIVE;
                    r.floor.mobs.add(fiery);Actor.addDelayed(fiery,100f);r.party.refreshVision();
                    throwAt(r,a,FOG,b.pos,true);
                    check(hasHazard(r,slot,b.pos,CoopNativeProtocol.SMOKE_SCREEN)&&hasHazard(r,1-slot,b.pos,CoopNativeProtocol.SMOKE_SCREEN),"supportive native fog, both views");
                    // Actual native trap on a disclosed legal target. Storm must not press it.
                    com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap trap=new com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap();
                    Level.set(c,Terrain.TRAP);r.floor.setTrap(trap,c);trap.reveal();
                    int eh=fiery.HP;
                    throwAt(r,a,STORM,c,true);
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud storm=
                        (com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud)r.floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud.class);
                    check(storm!=null&&storm.provenOwnerAt(c)==a&&hasHazard(r,slot,c,CoopNativeProtocol.STORM_CLOUD),"owned native storm and visible extent");
                    for(int i=0;i<4&&(!r.floor.water[c]||fiery.HP==eh);i++)waitTurn(r,a);
                    check(r.floor.water[c]&&r.floor.traps.get(c)==null&&fiery.HP<eh,"native flooded/disarmed trap and damaged fiery foe");
                    System.out.println("PASS restored acid opt-in and opt-out, supportive fog, native owned storm, trap disarm and fiery damage seat="+slot);
                }return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                int c=fixture(r,slot,true);
                Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                Rat enemy=(Rat)Actor.findChar(c-r.floor.width());
                CoopEquipmentSmoke.act(r,a,Kind.DRINK_POTION,handle(r,a,a.belongings.getItem(SNAP)),0,false);
                throwAt(r,a,SNAP,b.pos,false);throwAt(r,a,SNAP,c,true);
                check(enemy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class)!=null
                        &&enemy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class)!=null
                        &&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class)==null
                        &&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class)==null,"actual snap freeze hostile only with FF off");
                FriendlyFireSmoke.vote(r,slot,Kind.FRIENDLY_FIRE_ON);FriendlyFireSmoke.vote(r,1-slot,Kind.FRIENDLY_FIRE_ON);
                throwAt(r,a,SNAP,b.pos,true);
                check(b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class)!=null
                        &&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class)!=null,"consented native snap freeze");
                FriendlyFireSmoke.vote(r,1-slot,Kind.FRIENDLY_FIRE_OFF);
                // Isolate the next independent status test; not a production effect.
                Buff.detach(b,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class);
                Buff.detach(b,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class);
                Buff.detach(enemy,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class);
                Buff.detach(enemy,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class);
                throwAt(r,a,ACID,c,true);
                for(int i=0;i<4&&enemy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion.class)==null;i++)waitTurn(r,a);
                check(enemy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion.class)!=null
                        &&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion.class)==null,"native house acid hostile only with FF off");
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                System.out.println("PASS actual exotic crafting, native snap both FF modes and corrosive gas default protection seat="+slot);
            }
        }
    }

    public static final class MoreBrewSmoke {
        public static int fixture(CoopGeneratedRun r,int slot){
            CoopTransitionSmoke.clearThreats(r);
            int c=CoopWandAreaSmoke.blastCenter(r);
            Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            a.pos=c-3;b.pos=c+2;
            for(Hero h:new Hero[]{a,b}){
                AlchemySmoke.put(h,new com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.ShockingBrew(),1);
                AlchemySmoke.put(h,new com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.CausticBrew(),2);
                AlchemySmoke.put(h,new com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew(),3);
            }
            r.party.refreshVision();return c+1;
        }
        private static Rat rat(CoopGeneratedRun r,int pos,boolean fiery){
            Rat enemy=new Rat();enemy.pos=pos;enemy.HT=enemy.HP=100;enemy.state=enemy.PASSIVE;
            if(fiery)enemy.addProperties(Char.Property.FIERY);
            r.floor.mobs.add(enemy);Actor.addDelayed(enemy,100f);r.party.refreshVision();return enemy;
        }
        private static void step(CoopGeneratedRun r){
            Actor a=r.driver.due();
            if(a instanceof Hero&&((Hero)a).paralysed==0&&r.driver.recovery(r.party.slotOf((Hero)a))==null)
                CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)a),Kind.WAIT,-1);
            CoopTransitionSmoke.advance(r);
        }
        private static void tickTo(CoopGeneratedRun r,java.util.function.BooleanSupplier done,String why){
            for(int i=0;i<600&&!done.getAsBoolean();i++)step(r);
            check(done.getAsBoolean(),why);
        }
        private static void votes(CoopGeneratedRun r,int slot){
            FriendlyFireSmoke.vote(r,slot,Kind.FRIENDLY_FIRE_ON);
            FriendlyFireSmoke.vote(r,1-slot,Kind.FRIENDLY_FIRE_ON);
        }
        private static void connect(CoopGeneratedRun r){
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
        }
        private static void throwBrew(CoopGeneratedRun r,Hero h,Class<? extends com.shatteredpixel.shatteredpixeldungeon.items.Item> cls,int cell,boolean valid){
            com.shatteredpixel.shatteredpixeldungeon.items.Item i=BrewSmoke.find(h,cls);
            CoopEquipmentSmoke.act(r,h,Kind.THROW_POTION,handle(r,h,i),cell,valid);
        }
        private static boolean push(CoopWorldJournal.Frame f,int id,int from,int to){
            int[] d=f.event.displacements();
            for(int i=0;i+2<d.length;i+=3)if(d[i]==id&&d[i+1]==from&&d[i+2]==to)return true;
            return false;
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);String mode=args[1];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-more-brews-"),"0.3.2fix1",1006);
            Class<? extends com.shatteredpixel.shatteredpixeldungeon.items.Item> shock=com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.ShockingBrew.class,
                    caustic=com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.CausticBrew.class,
                    aqua=com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew.class;
            if(mode.endsWith("-read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];connect(r);
                    if(mode.startsWith("shock")){
                        com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity e=
                                (com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity)r.floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity.class);
                        check(e!=null&&e.provenOwnerAt(b.pos)==a&&!r.party.friendlyFire(),"restored electric owner");
                        int hp=b.HP;votes(r,slot);
                        tickTo(r,()->b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)!=null,"native consented electrical paralysis");
                        tickTo(r,()->b.HP<hp,"native consented electric damage");
                    }else{
                        com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze ooze=b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze.class);
                        check(ooze!=null&&ooze.provenOwner()==a&&ooze.nextTurnDamage().length==0&&!r.party.friendlyFire(),"restored owner and opt-out prediction");
                        int hp=b.HP;float start=Actor.absoluteTime();
                        tickTo(r,()->Actor.absoluteTime()>=start+2,"advance restored ooze");
                        check(b.HP==hp,"restored friendly ooze deals no damage");
                    }
                    System.out.println("PASS restored native "+mode+" seat="+slot);
                }return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                int c=fixture(r,slot),w=r.floor.width();
                Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                if(mode.equals("shock")){
                    Rat enemy=rat(r,c+w,false);
                    int water1=c-3+w,water2=c-4+w;
                    Level.set(water1,Terrain.WATER);Level.set(water2,Terrain.WATER);r.party.refreshVision();
                    int hp=b.HP,enemyHP=enemy.HP;
                    throwBrew(r,a,shock,b.pos,false);throwBrew(r,a,shock,c,true);
                    check(count(a,shock)==0&&count(b,shock)==1,"native electric bottle use");
                    com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity e=
                            (com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity)r.floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity.class);
                    check(e!=null&&e.provenOwnerAt(b.pos)==a,"electric owner at seed");
                    tickTo(r,()->e.provenOwnerAt(water2)==a,"actual conducted wave reaches unseeded water");
                    tickTo(r,()->enemy.HP<enemyHP,"actual hostile electrical damage");
                    check(b.HP==hp&&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class)==null
                            &&r.party.combatStats().run(slot).dealt>0&&r.party.combatStats().run(1-slot).dealt==0,"safe party, owner electrical output");
                    enemy.destroyWithoutRewards();r.party.refreshVision();
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                }else if(mode.equals("caustic")){
                    Rat enemy=rat(r,c+w,false);int hp=enemy.HP;
                    throwBrew(r,a,caustic,b.pos,false);throwBrew(r,a,caustic,c,true);
                    com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze ooze=enemy.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze.class);
                    check(ooze!=null&&ooze.provenOwner()==a&&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze.class)==null
                            &&count(a,caustic)==1&&count(b,caustic)==2,"native Ooze applies only to allowed target");
                    tickTo(r,()->enemy.HP<hp,"native ooze damage");
                    check(r.party.combatStats().run(slot).dealt>0&&r.party.combatStats().run(1-slot).dealt==0,"correct Ooze combat attribution");
                    votes(r,slot);throwBrew(r,a,caustic,b.pos,true);
                    ooze=b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze.class);
                    check(ooze!=null&&ooze.provenOwner()==a&&ooze.nextTurnDamage().length>0,"native friendly ooze with consent");
                    FriendlyFireSmoke.vote(r,1-slot,Kind.FRIENDLY_FIRE_OFF);
                    final int safeHP=b.HP;float start=Actor.absoluteTime();
                    tickTo(r,()->Actor.absoluteTime()>=start+2,"tick opted-out Ooze");
                    check(b.HP==safeHP&&ooze.nextTurnDamage().length==0,"immediate opt-out suppresses ongoing damage");
                    enemy.destroyWithoutRewards();r.party.refreshVision();
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                }else{
                    Rat enemy=rat(r,c-w,true);int hp=enemy.HP,mate=b.pos,enemyFrom=enemy.pos;
                    Buff.affect(b,com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning.class).reignite(b);
                    throwBrew(r,a,aqua,mate,false);throwBrew(r,a,aqua,c,true);
                    check(r.floor.water[c]&&r.floor.water[mate]&&b.pos==mate&&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning.class)==null
                            &&enemy.HP<hp&&enemy.pos!=enemyFrom&&count(a,aqua)==2&&count(b,aqua)==3,"native flood, safe ally, hostile water damage and push");
                    check(push(r.driver.journal().snapshot(slot),enemy.id(),enemyFrom,enemy.pos)
                            &&r.party.combatStats().run(slot).dealt>0,"native push receipt and owner damage");
                    votes(r,slot);throwBrew(r,a,aqua,mate,true);
                    check(b.pos!=mate&&push(r.driver.journal().snapshot(slot),b.id(),mate,b.pos)
                            &&push(r.driver.journal().snapshot(1-slot),b.id(),mate,b.pos)&&count(a,aqua)==1,"consented teammate displacement in both frames");
                }
                System.out.println("PASS actual native "+mode+" owner and effects seat="+slot);
            }
        }
    }

    public static final class ToolkitSmoke {
        public static void fixture(CoopGeneratedRun r,int slot){
            int station=AlchemySmoke.fixture(r,slot);
            Level.set(station,Terrain.EMPTY);
            Dungeon.energy=12;
            for(int n=0;n<2;n++){
                Hero h=r.party.heroes()[n];
                com.shatteredpixel.shatteredpixeldungeon.items.artifacts.AlchemistsToolkit kit=
                        new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.AlchemistsToolkit();
                kit.level(n==slot?9:1);kit.restoreBattleChargeFloor(n==slot?4:8,0.5f);
                AlchemySmoke.put(h,kit,1);
                AlchemySmoke.put(h,new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost(),1);
                AlchemySmoke.put(h,new com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfDragonsBlood(),1);
                AlchemySmoke.put(h,new com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfIcyTouch(),1);
                AlchemySmoke.put(h,new com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfToxicEssence(),1);
                AlchemySmoke.put(h,new com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfArcaneArmor(),1);
            }
            r.party.refreshVision();
        }
        private static com.shatteredpixel.shatteredpixeldungeon.items.Item owned(Hero h,Class<?> type){
            for(com.shatteredpixel.shatteredpixeldungeon.items.Item item:h.belongings)if(item.getClass()==type)return item;
            throw new AssertionError("missing "+type.getSimpleName());
        }
        private static com.shatteredpixel.shatteredpixeldungeon.items.artifacts.AlchemistsToolkit kit(Hero h){
            return (com.shatteredpixel.shatteredpixeldungeon.items.artifacts.AlchemistsToolkit)owned(h,com.shatteredpixel.shatteredpixeldungeon.items.artifacts.AlchemistsToolkit.class);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-toolkit-"),"0.3.2fix1",1006);
            if(args[1].equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                    check(kit(a).level()==10&&kit(a).availableEnergy()==0&&kit(b).availableEnergy()==8
                            &&Dungeon.energy==2&&kit(a).readyForCoop(a)&&a.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ToxicImbue.class)!=null,
                            "restored private charges, equipment, warmup, buff and shared energy");
                    System.out.println("PASS toolkit private energy/effects restored in fresh JVM seat="+slot);
                }return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                fixture(r,slot);Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                com.shatteredpixel.shatteredpixeldungeon.items.artifacts.AlchemistsToolkit k=kit(a),other=kit(b);
                check(!CoopAlchemy.available(r.party,a)&&!CoopAlchemy.available(r.party,b),"no station or equipped toolkit");
                CoopEquipmentSmoke.equip(r,a,k,CoopEquipment.ARTIFACT);
                check(k.warmupPercent()<100,"native equip starts actual warmup");
                CoopEquipmentSmoke.equip(r,b,other,CoopEquipment.MISC);
                for(int i=0;i<6&&!k.readyForCoop(a);i++)CoopEquipmentSmoke.act(r,a,Kind.WAIT,-1,0,true);
                check(k.readyForCoop(a)&&!other.readyForCoop(b)&&CoopAlchemy.available(r.party,a)&&!CoopAlchemy.available(r.party,b),
                        "native warmup gates individual use");
                k.charge(b,100);check(k.availableEnergy()==4,"foreign recharge rejected");
                CoopAlchemy.Plan plan=AdvancedAlchemySmoke.plan(r,a,com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.BlizzardBrew.Recipe.class);
                check(plan.cost==8&&CoopAlchemy.toolkitEnergy(r.party,a)==4&&CoopAlchemy.toolkitEnergy(r.party,b)==-1,"private wallet and exact cost");
                CoopEquipmentSmoke.act(r,b,Kind.ALCHEMY_PLAN,plan.id,9,false);
                CoopEquipmentSmoke.act(r,a,Kind.ALCHEMY_TOOLKIT_UPGRADE,handle(r,b,other),1,false);
                CoopEquipmentSmoke.act(r,a,Kind.ALCHEMY_TOOLKIT_UPGRADE,handle(r,a,k),2,false);
                CoopFirstShopSmoke.untilDue(r,a);float t=time(a),bt=time(b);
                CoopEquipmentSmoke.act(r,a,Kind.ALCHEMY_PLAN,plan.id,9,true);
                check(k.availableEnergy()==0&&other.availableEnergy()==8&&Dungeon.energy==8
                        &&count(a,com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.BlizzardBrew.class)==1
                        &&Math.abs(time(a)-t)<.001f&&Math.abs(time(b)-bt)<.001f,"private-first shared-rest native zero-time craft");
                CoopEquipmentSmoke.act(r,a,Kind.ALCHEMY_PLAN,plan.id,9,false);
                int old=handle(r,a,k);
                CoopEquipmentSmoke.act(r,a,Kind.ALCHEMY_TOOLKIT_UPGRADE,old,1,true);
                check(k.level()==10&&Dungeon.energy==2&&other.level()==1,"one native level paid from shared crystals");
                CoopEquipmentSmoke.act(r,a,Kind.ALCHEMY_TOOLKIT_UPGRADE,old,1,false);
                Buff immune=Buff.affect(a,MagicImmune.class,20);check(!CoopAlchemy.available(r.party,a),"magic immunity blocks portable alchemy");immune.detach();
                for(Class<?> type:new Class<?>[]{
                        com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfDragonsBlood.class,
                        com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfIcyTouch.class,
                        com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfToxicEssence.class,
                        com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfArcaneArmor.class}){
                    com.shatteredpixel.shatteredpixeldungeon.items.Item i=owned(a,type);
                    CoopEquipmentSmoke.act(r,a,Kind.THROW_POTION,handle(r,a,i),b.pos,false);
                    CoopEquipmentSmoke.act(r,a,Kind.DRINK_POTION,handle(r,a,i),0,true);
                    check(count(a,type.asSubclass(com.shatteredpixel.shatteredpixeldungeon.items.Item.class))==0&&count(b,type.asSubclass(com.shatteredpixel.shatteredpixeldungeon.items.Item.class))==1,"exact native personal drink only");
                }
                check(a.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FireImbue.class)!=null
                        &&a.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FrostImbue.class)!=null
                        &&a.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ToxicImbue.class)!=null
                        &&a.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArcaneArmor.class)!=null
                        &&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FireImbue.class)==null
                        &&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FrostImbue.class)==null
                        &&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ToxicImbue.class)==null
                        &&b.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArcaneArmor.class)==null,
                        "personal native buff ownership");
                check(r.floor.blobs.get(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas.class)!=null,"native toxic imbue emits gas on actor ticks");
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
                System.out.println("PASS toolkit warmup, personal-first share, upgrade, authority checks and elemental elixirs seat="+slot);
            }
        }
    }

    /** Actual native pot objects, bee creation, transfer, recipe, healing and tame;
     * controlled placement and materials isolate mechanics from loot/route luck. */
    public static final class CoopHoneySmoke {
        public static int fixture(CoopGeneratedRun r,int slot,int quantity){
            CoopTransitionSmoke.clearThreats(r);int c=CoopWandAreaSmoke.blastCenter(r);
            Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            a.pos=c-2;b.pos=c+r.floor.width();
            a.HT=a.HP=b.HT=b.HP=300; // controlled test survivability only
            check(new Honeypot().quantity(quantity).collect(a.belongings.backpack),"real intact pot fixture");
            for(Hero h:new Hero[]{a,b}){
                Item hp=new PotionOfHealing();hp.identify(false);hp.quantity(3);
                check(hp.collect(h.belongings.backpack),"real potion fixture");
            }
            r.floor.cleanWalls();r.party.refreshVision();return c;
        }
        public static Bee beeAt(CoopGeneratedRun r,int cell){
            for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                if(m instanceof Bee&&((Bee)m).potPos()==cell)return (Bee)m;
            return null;
        }
        static int beeHeld(CoopGeneratedRun r,Hero h){
            int n=0;for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)
                if(m instanceof Bee&&((Bee)m).potHolderID()==h.id())n++;
            return n;
        }
        static void action(CoopGeneratedRun r,Hero h,Kind kind,Class<? extends Item> type,int target,boolean valid){
            Item item=h.belongings.getItem(type);check(item!=null,"owned source "+type);
            CoopEquipmentSmoke.act(r,h,kind,handle(r,h,item),target,valid);
        }
        static void craft(CoopGeneratedRun r,Hero h){
            r.driver.journal().snapshot(r.party.slotOf(h));
            for(CoopAlchemy.Plan plan:CoopAlchemy.plans(r.party,h))if(plan.recipe.getClass()==ElixirOfHoneyedHealing.Recipe.class){
                int before=Dungeon.energy;
                CoopEquipmentSmoke.act(r,h,Kind.ALCHEMY_PLAN,plan.id,plan.cost+1,true);
                check(Dungeon.energy==before-4&&h.belongings.getItem(ElixirOfHoneyedHealing.class)!=null,"real native honeyed recipe");return;
            }
            throw new AssertionError("missing honeyed healing native plan");
        }
        static void waitExploration(CoopGeneratedRun r,Hero h){
            for(int i=0;i<24&&!CoopAlchemy.available(r.party,h);i++)CoopEquipmentSmoke.act(r,h,Kind.WAIT,-1,0,true);
            check(CoopAlchemy.available(r.party,h),"safe alchemy boundary");
        }
        static void connect(CoopGeneratedRun r){
            for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
            CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);String mode=args[1];Path dir=Paths.get(args[2]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-honey-"),"0.3.2fix1",1006);
            if(mode.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(dir);CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                    connect(r);
                    Bee bee=null;for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m:r.floor.mobs)if(m instanceof Bee)bee=(Bee)m;
                    check(bee!=null&&bee.alignment==Char.Alignment.ALLY&&bee.potPos()==-1&&bee.potHolderID()==-1
                            &&b.belongings.getItem(ElixirOfHoneyedHealing.class)==null,"real tamed bee and consumed dose persisted");
                    check(a.belongings.getItem(ElixirOfHoneyedHealing.class)==null,"all actual doses consumed");
                    System.out.println("PASS native tamed bee save and exact item consumption seat="+slot);
                }return;
            }
            if(mode.equals("eat")){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                    fixture(r,slot,1);Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                    // Class-action-only fixture; advanced class creation is not yet supported.
                    a.heroClass=HeroClass.SLIMEGIRL;
                    action(r,a,Kind.HONEY_SHATTER,Honeypot.class,0,true);
                    Buff.affect(a,Poison.class).set(6f);Buff.affect(b,Poison.class).set(6f);
                    action(r,a,Kind.HONEY_EAT,Honeypot.ShatteredPot.class,0,true);
                    check(a.belongings.getItem(Honeypot.ShatteredPot.class)==null&&a.buff(Poison.class)==null&&b.buff(Poison.class)!=null,"native slime broken-pot eating personal");
                    System.out.println("PASS native slimegirl broken-pot eating seat="+slot);
                }return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                int c=fixture(r,slot,3);Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                int donor=a.pos;
                int id=handle(r,a,a.belongings.getItem(Honeypot.class));
                CoopEquipmentSmoke.act(r,b,Kind.HONEY_SHATTER,id,0,false);
                for(int i=0;i<3;i++)action(r,a,Kind.HONEY_SHATTER,Honeypot.class,0,true);
                check(a.belongings.getItem(Honeypot.class)==null&&count(a,Honeypot.ShatteredPot.class)==3&&beeHeld(r,a)==3,"three actual native bee/physical pot creations");
                action(r,a,Kind.HONEY_EAT,Honeypot.ShatteredPot.class,0,false);
                action(r,a,Kind.DROP_ITEM,Honeypot.ShatteredPot.class,1,true);
                check(count(a,Honeypot.ShatteredPot.class)==2&&beeHeld(r,a)==2&&beeAt(r,donor)!=null,"partial drop updates one real bee");
                int newCell=freshCell(r,a);CoopFirstShopSmoke.moveFixture(r,a,newCell);
                CoopFirstShopSmoke.moveFixture(r,b,donor);
                CoopEquipmentSmoke.act(r,b,Kind.PICKUP_ITEM,ground(r,donor),0,true);
                check(beeHeld(r,b)==1&&count(b,Honeypot.ShatteredPot.class)==1,"native physical transfer retargets associated wild bee");
                int throwCell=CoopTransitionSmoke.adjacent(r.floor,b.pos);
                for(int offset:com.watabou.utils.PathFinder.NEIGHBOURS8){
                    int cell=b.pos+offset;
                    if(r.floor.insideMap(cell)&&r.floor.passable[cell]&&!r.floor.pit[cell]&&Actor.findChar(cell)==null&&r.floor.heaps.get(cell)==null
                        &&r.floor.traps.get(cell)==null&&r.floor.plants.get(cell)==null){throwCell=cell;break;}
                }
                action(r,b,Kind.HONEY_THROW,Honeypot.ShatteredPot.class,throwCell,true);
                check(count(b,Honeypot.ShatteredPot.class)==0&&beeAt(r,throwCell)!=null,"native broken-pot throw retargets bee");
                Char occupying=Actor.findChar(throwCell);
                if(occupying instanceof Bee){occupying.pos=freshCell(r,b);r.party.refreshVision();}
                CoopFirstShopSmoke.moveFixture(r,b,throwCell);
                CoopEquipmentSmoke.act(r,b,Kind.PICKUP_ITEM,ground(r,throwCell),0,true);
                check(beeHeld(r,b)==1,"native pickup after throw");
                // Isolate the independent alchemy exercise after the wild-bee combat.
                c=CoopChainsSmoke.AlchemySmoke.fixture(r,slot);r.floor.cleanWalls();r.party.refreshVision();
                Dungeon.energy=12;waitExploration(r,a);craft(r,a);craft(r,a);craft(r,b);
                check(Dungeon.energy==0&&count(a,ElixirOfHoneyedHealing.class)==2&&count(b,ElixirOfHoneyedHealing.class)==1
                        &&count(a,Honeypot.ShatteredPot.class)==0&&count(b,Honeypot.ShatteredPot.class)==0,"exact shared native recipe costs/outputs");
                Level.set(c,Terrain.EMPTY);CoopFirstShopSmoke.moveFixture(r,a,c-1);CoopFirstShopSmoke.moveFixture(r,b,c);
                a.HP=a.HT/2;b.HP=b.HT/2;
                Buff.affect(a,Poison.class).set(6f);Buff.affect(b,Poison.class).set(6f);
                Hunger ha=Buff.affect(a,Hunger.class),hb=Buff.affect(b,Hunger.class);ha.level=400;hb.level=400;
                action(r,a,Kind.DRINK_POTION,ElixirOfHoneyedHealing.class,0,true);
                check(a.buff(Healing.class)!=null&&a.buff(Poison.class)==null&&b.buff(Poison.class)!=null&&ha.level<hb.level,"native personal healing and hunger");
                Potion honey=(Potion)a.belongings.getItem(ElixirOfHoneyedHealing.class);
                int challenges=Dungeon.challenges;Dungeon.challenges|=Challenges.NO_HEALING;
                check(!honey.canThrowForCoop(a,b.pos),"no-healing challenge cannot poison protected teammate");
                Dungeon.challenges=challenges;
                action(r,a,Kind.THROW_POTION,ElixirOfHoneyedHealing.class,b.pos,true);
                check(b.buff(Healing.class)!=null&&b.buff(Poison.class)==null,"native supportive teammate honey healing");
                check(new Honeypot().collect(a.belongings.backpack),"intact pot native throw fixture");
                int target=c-r.floor.width();action(r,a,Kind.HONEY_THROW,Honeypot.class,target,true);
                Bee bee=beeAt(r,target);check(bee!=null&&bee.alignment==Char.Alignment.ENEMY,"native thrown intact pot spawns wild bee");
                action(r,b,Kind.THROW_POTION,ElixirOfHoneyedHealing.class,bee.pos,true);
                check(bee.alignment==Char.Alignment.ALLY&&bee.potPos()==-1&&bee.potHolderID()==-1&&count(b,ElixirOfHoneyedHealing.class)==0,
                        "actual native tame and consumed physical potion");
                try(CoopRoomStore store=new CoopRoomStore(dir)){store.write(r.checkpoint());}
                System.out.println("PASS native honey pot creation, bee retargeting, actual recipe/drink/support/tame seat="+slot);
            }
        }
    }

    /** Real native authority; control only loot, safety and station location for the selection cases. */
    public static final class CoopSelectorPotionsSmoke {
        public static void fixture(CoopGeneratedRun r,int slot){
            Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            CoopTransitionSmoke.clearThreats(r);
            CoopChainsSmoke.AlchemySmoke.fixture(r,slot);
            r.floor.cleanWalls();r.party.refreshVision();
            Dungeon.energy=40;
            for(Hero h:r.party.heroes())for(Item gear:new Item[]{new Longsword(),new ScaleArmor()}){
                gear.identify(false);
                check(gear.collect(h.belongings.backpack),"gear collected");
            }
            // Unknown exotic uses no type-dependent public action flags.
            PotionOfDivineInspiration unknown=new PotionOfDivineInspiration();
            if(!unknown.isKnown()){
                check(unknown.collect(a.belongings.backpack),"unknown exotic fixture");
                int hid=handle(r,a,unknown);
                CoopWorldJournal.InventoryItem row=inventory(r,a,hid);
                check(row.knownType==null&&!row.masteryPotionAllowed&&row.inspirationTierMask==0,"unknown selection not leaked");
                CoopEquipmentSmoke.act(r,a,Kind.USE_INSPIRATION,hid,1,false);
                check(unknown.quantity()==1&&a.belongings.backpack.contains(unknown),"unknown forged use did not identify/consume");
                unknown.detach(a.belongings.backpack);
            }
            Item str=new PotionOfStrength().quantity(2), xp=new PotionOfExperience().quantity(5);
            str.identify(false);xp.identify(false);
            check(str.collect(a.belongings.backpack)&&xp.collect(a.belongings.backpack),"regular recipe input");
            for(int i=0;i<2;i++)CoopPotionEconomySmoke.convert(r,a,PotionOfStrength.class,PotionOfMastery.class);
            for(int i=0;i<5;i++)CoopPotionEconomySmoke.convert(r,a,PotionOfExperience.class,PotionOfDivineInspiration.class);
            check(Dungeon.energy==12,"seven actual native exotic recipes");
            check(count(a,PotionOfMastery.class)==2&&count(a,PotionOfDivineInspiration.class)==5
                    &&count(b,PotionOfMastery.class)==0&&count(b,PotionOfDivineInspiration.class)==0,"exact private crafting");
            // Controlled level for checking currently unlocked tier's real bonus points.
            a.lvl=b.lvl=5;
        }
        private static CoopWorldJournal.InventoryItem inventory(CoopGeneratedRun r,Hero h,int handle){
            for(CoopWorldJournal.InventoryItem row:r.driver.journal().snapshot(r.party.slotOf(h)).inventory)
                if(row.handle==handle)return row;
            throw new AssertionError("inventory row unavailable");
        }
        private static void checkRestored(CoopGeneratedRun r,int slot){
            Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            Longsword weapon=a.belongings.getItem(Longsword.class);
            ScaleArmor armor=a.belongings.getItem(ScaleArmor.class);
            check(weapon.masteryPotionBonus&&armor.masteryPotionBonus,"mastery persists on exact gear");
            check(!b.belongings.getItem(Longsword.class).masteryPotionBonus&&!b.belongings.getItem(ScaleArmor.class).masteryPotionBonus,"partner unmodified");
            check(count(a,PotionOfMastery.class)==0&&count(a,PotionOfDivineInspiration.class)==1,"exact consumed quantities persisted");
            for(int tier=1;tier<=4;tier++)check(a.buff(PotionOfDivineInspiration.DivineInspirationTracker.class).isBoosted(tier)&&a.bonusTalentPoints(tier)==2,"one +2 bonus per tier");
            check(b.buff(PotionOfDivineInspiration.DivineInspirationTracker.class)==null,"partner no personal tracker");
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);String mode=args[1];Path dir=Paths.get(args[2]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-selector-potions-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(dir);CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    checkRestored(r,slot);
                    Hero a=r.party.heroes()[slot];Item left=a.belongings.getItem(PotionOfDivineInspiration.class);
                    check(inventory(r,a,handle(r,a,left)).inspirationTierMask==0,"spent tier mask persisted");
                    System.out.println("PASS selector potions native ownership, all tiers and exact inventory persistence seat="+slot);
                }return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                fixture(r,slot);Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                Longsword w=a.belongings.getItem(Longsword.class),other=b.belongings.getItem(Longsword.class);
                ScaleArmor armor=a.belongings.getItem(ScaleArmor.class);
                Item mastery=a.belongings.getItem(PotionOfMastery.class), inspiration=a.belongings.getItem(PotionOfDivineInspiration.class);
                int mh=handle(r,a,mastery),target=handle(r,a,w),foreign=handle(r,b,other);
                int strength=w.STRReq(w.level()),armorReq=armor.STRReq(armor.level());
                check(inventory(r,a,mh).masteryPotionAllowed&&!inventory(r,a,mh).drinkAllowed&&inventory(r,a,target).masteryTargetAllowed,"private native selector projections");
                CoopEquipmentSmoke.act(r,a,Kind.DRINK_POTION,mh,0,false);
                CoopEquipmentSmoke.act(r,a,Kind.USE_MASTERY,mh,foreign,false);
                CoopEquipmentSmoke.act(r,b,Kind.USE_MASTERY,mh,foreign,false);
                check(mastery.quantity()==2&&!w.masteryPotionBonus&&!other.masteryPotionBonus,"forged selection spends nothing");
                CoopFirstShopSmoke.untilDue(r,a);
                float before=Actor.absoluteTime()+a.cooldown();
                CoopEquipmentSmoke.act(r,a,Kind.USE_MASTERY,mh,target,true);
                check(w.masteryPotionBonus&&w.STRReq(w.level())==strength-2&&Math.abs(Actor.absoluteTime()+a.cooldown()-before)<.0001,
                        "native mastery weapon -2 and zero time");
                int newSource=handle(r,a,mastery);
                CoopEquipmentSmoke.act(r,a,Kind.USE_MASTERY,mh,handle(r,a,armor),false);
                CoopEquipmentSmoke.act(r,a,Kind.USE_MASTERY,newSource,handle(r,a,w),false);
                check(mastery.quantity()==1&&!inventory(r,a,handle(r,a,w)).masteryTargetAllowed,"duplicate target denied");
                CoopEquipmentSmoke.act(r,a,Kind.USE_MASTERY,newSource,handle(r,a,armor),true);
                check(armor.masteryPotionBonus&&armor.STRReq(armor.level())==armorReq-2&&count(a,PotionOfMastery.class)==0,"native armor mastery");
                int oldPoints=a.talentPointsAvailable(1),otherPoints=b.talentPointsAvailable(1);
                check(inventory(r,a,handle(r,a,inspiration)).inspirationTierMask==15,"all native tier choices");
                for(int tier=1;tier<=4;tier++){
                    CoopFirstShopSmoke.untilDue(r,a);
                    float due=Actor.absoluteTime()+a.cooldown();
                    int source=handle(r,a,inspiration);
                    CoopEquipmentSmoke.act(r,a,Kind.USE_INSPIRATION,source,tier,true);
                    check(Actor.absoluteTime()+a.cooldown()>due&&a.bonusTalentPoints(tier)==2
                            &&b.bonusTalentPoints(tier)==0,"native personal inspiration duration/points");
                    CoopResourceBudgetSmoke.settle(r);
                    check(inventory(r,a,handle(r,a,inspiration)).inspirationTierMask==(15&~((1<<tier)-1)),"selected tier retired");
                    CoopEquipmentSmoke.act(r,a,Kind.USE_INSPIRATION,handle(r,a,inspiration),tier,false);
                }
                check(a.talentPointsAvailable(1)==oldPoints+2&&b.talentPointsAvailable(1)==otherPoints,"native unlocked tier points");
                checkRestored(r,slot);
                Files.createDirectories(dir);try(CoopRoomStore store=new CoopRoomStore(dir)){store.write(r.checkpoint());}
                System.out.println("PASS real alchemy, native mastery zero-time and inspiration four personal tiers, foreign/stale/duplicate rejection seat="+slot);
            }
        }
    }

    /** Real native cone, explicit fixture on the generated floor (not natural loot).
     * Each spell and setting uses authenticated/scheduled actor inputs. */
    public static final class CoopDragonBreathSmoke {
        public static int fixture(CoopGeneratedRun r,int slot,boolean craft){
            int c=CoopChainsSmoke.AlchemySmoke.fixture(r,slot),w=r.floor.width();
            r.floor.cleanWalls();r.party.refreshVision();
            Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            // Explicitly arrange unknown recipe status for the privacy fixture.
            if(craft)Potion.getKnown().remove(PotionOfLiquidFlame.class);
            PotionOfDragonsBreath p=new PotionOfDragonsBreath();
            check(p.collect(a.belongings.backpack),"fixture bottle");
            if(craft){
                check(!p.isKnown()&&!p.coopAimAllowed(a),"unknown dragon breath permission remains concealed");
                check(!CoopConsumables.canUse(r.party,a,Kind.DRAGON_BREATH,handle(r,a,p),c),"cannot probe unknown potion");
                PotionOfLiquidFlame raw=new PotionOfLiquidFlame();raw.identify(false);raw.quantity(2);
                check(raw.collect(a.belongings.backpack),"fixture native potion");Dungeon.energy=20;
                CoopPotionEconomySmoke.convert(r,a,PotionOfLiquidFlame.class,PotionOfDragonsBreath.class);
                CoopPotionEconomySmoke.convert(r,a,PotionOfLiquidFlame.class,PotionOfDragonsBreath.class);
                check(Dungeon.energy==12,"exact two native recipes");
            }else{p.identify(false);p.quantity(3);}
            PotionOfDragonsBreath peer=new PotionOfDragonsBreath();peer.identify(false);check(peer.collect(b.belongings.backpack),"peer private bottle");
            Level.set(c,Terrain.EMPTY);
            a.pos=c-2;b.pos=c+1;a.HT=a.HP=b.HT=b.HP=120;
            Rat enemy=new Rat();enemy.pos=c+w;enemy.HT=enemy.HP=400;enemy.state=enemy.PASSIVE;
            r.floor.mobs.add(enemy);Actor.addDelayed(enemy,100f);
            Level.set(c-w,Terrain.DOOR);
            r.floor.cleanWalls();r.party.refreshVision();
            return c;
        }
        private static void vote(CoopGeneratedRun r,int slot,Kind kind){
            CoopActorInputs in=r.party.inputs();check(in.submit(slot,++CoopTransitionSmoke.seq,in.epoch(),kind,-1,0),"friend setting");
        }
        private static void actual(CoopGeneratedRun r,int slot,Path save)throws Exception{
            int c=fixture(r,slot,true);Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
            Item bottle=a.belongings.getItem(PotionOfDragonsBreath.class);
            int old=handle(r,a,bottle),other=handle(r,b,b.belongings.getItem(PotionOfDragonsBreath.class));
            check(bottle.quantity()==3&&a.belongings.getItem(PotionOfLiquidFlame.class)==null,"real exotic stock");
            CoopEquipmentSmoke.act(r,a,Kind.DRAGON_BREATH,other,c,false);
            CoopEquipmentSmoke.act(r,a,Kind.DRAGON_BREATH,old,a.pos,false);
            CoopEquipmentSmoke.act(r,a,Kind.DRINK_POTION,old,0,false);
            CoopEquipmentSmoke.act(r,a,Kind.THROW_POTION,old,c,false);
            check(bottle.quantity()==3,"invalid attempts preserve exact units");
            CoopEquipmentSmoke.act(r,a,Kind.DRAGON_BREATH,old,c,true);
            Rat enemy=(Rat)Actor.findChar(c+r.floor.width());
            check(enemy.buff(Burning.class)!=null&&enemy.buff(Burning.class).responsibleChar(enemy)==a
                    &&enemy.buff(Cripple.class)!=null,"native cone applied actual hostile status with caster");
            Fire fire=(Fire)r.floor.blobs.get(Fire.class);
            check(fire!=null&&fire.provenOwnerAt(c)==a&&r.floor.map[c-r.floor.width()]==Terrain.OPEN_DOOR,
                    "native cone terrain effect and proven fire");
            check(b.buff(Burning.class)==null&&b.buff(Cripple.class)==null&&!r.party.friendlyFire(),"default protected peer within cone");
            check(bottle.quantity()==2&&b.belongings.getItem(PotionOfDragonsBreath.class).quantity()==1,"one actual bottle spent");
            CoopEquipmentSmoke.act(r,a,Kind.DRAGON_BREATH,old,c,false);
            vote(r,slot,Kind.FRIENDLY_FIRE_ON);vote(r,1-slot,Kind.FRIENDLY_FIRE_ON);
            CoopEquipmentSmoke.act(r,a,Kind.DRAGON_BREATH,handle(r,a,bottle),c,true);
            check(b.buff(Burning.class)!=null&&b.buff(Burning.class).responsibleChar(b)==a
                    &&b.buff(Cripple.class)!=null&&bottle.quantity()==1,"mutual consent native peer cone");
            try(CoopRoomStore store=new CoopRoomStore(save)){store.write(r.checkpoint());}
            System.out.println("PASS native crafted dragon breath source, six-tile cone, door/fire, FF both modes, exact unit and stale/foreign/self rejection seat="+slot);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);Path d=Paths.get(args[2]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-dragon-breath-"),"0.3.2fix1",1006);
            if(args[1].equals("write")){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){actual(r,slot,d);}
            }else{
                try(CoopRoomStore store=new CoopRoomStore(d);CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                    check(r.party.friendlyFire()&&b.buff(Burning.class)!=null&&b.buff(Burning.class).responsibleChar(b)==a
                            &&a.belongings.getItem(PotionOfDragonsBreath.class).quantity()==1,"native persistent bottle/caster and setting");
                    Fire fire=(Fire)r.floor.blobs.get(Fire.class);
                    check(fire!=null&&fire.provenOwnerAt(b.pos)==a,"persisted native fire at mate");
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    vote(r,1-slot,Kind.FRIENDLY_FIRE_OFF);
                    int hp=b.HP;
                    for(int i=0;i<4;i++)CoopEquipmentSmoke.act(r,a,Kind.WAIT,-1,0,true);
                    check(b.HP==hp&&b.buff(Burning.class)==null,"native ongoing fire damage disabled on opt-out");
                    System.out.println("PASS fresh JVM dragon breath provenance and FF disable existing burning seat="+slot);
                }
            }
        }
    }

    /** Original base drone manufacture, orders, recycle, physical upgrades and floor transfer. */
    public static final class CoopDroneSmoke {
        static void act(CoopGeneratedRun r,Hero h,Kind kind,com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool tool,int arg,boolean ok){
            CoopEquipmentSmoke.act(r,h,kind,handle(r,h,tool),arg,ok);
        }
        public static void main(String[] args)throws Exception{
            int slot=Integer.parseInt(args[0]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-drone-"),"0.3.2fix1",1006);
            if("read".equals(args[1])){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                    Bundle state=store.read(),proof=state.getBundle("droneProof");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                        com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool c=(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool)a.belongings.artifact,
                            d=(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool)b.belongings.misc;
                        check(c.level()==2&&c.coopCharge()==proof.getInt("a")&&d.coopCharge()==proof.getInt("b"),"native private charge saved");
                        java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.Drone> own=com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.coopDrones(a),
                            other=com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.coopDrones(b);
                        check(own.size()==1&&other.size()==1&&own.get(0).id()==proof.getInt("own")&&other.get(0).id()==proof.getInt("other")
                            &&own.get(0).summonOwner()==a&&other.get(0).summonOwner()==b&&Dungeon.depth==2,"real owner/actor ids restored on destination floor");
                        check(own.get(0).ownedToolLevel()==3&&other.get(0).ownedToolLevel()==1,"owner-specific native weapon level");
                        CoopTransitionSmoke.clearThreats(r);
                        act(r,a,Kind.DRONE_GUIDE,c,a.pos,true);
                        System.out.println("PASS fresh JVM native drone owner/charge/arrival/command seat="+slot);
                    }
                }return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
                CoopTransitionSmoke.clearThreats(r);
                Hero a=r.party.heroes()[slot],b=r.party.heroes()[1-slot];
                com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool c=new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool(),
                    d=new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool();
                c.identify(false);d.identify(false);
                check(c.collect(a.belongings.backpack)&&d.collect(b.belongings.backpack),"native tool fixtures");
                CoopEquipmentSmoke.equip(r,a,c,CoopEquipment.ARTIFACT);CoopEquipmentSmoke.equip(r,b,d,CoopEquipment.MISC);
                Rat rat=fixture(r,slot);
                c.clearBattleCharge();c.charging(3);d.clearBattleCharge();d.charging(3);
                a.HT=a.HP=90;b.HT=b.HP=150;
                CoopFirstShopSmoke.untilDue(r,a);float t=time(a),bt=time(b);
                c.charge(b,100);check(c.coopCharge()==3,"foreign recharge rejected");
                CoopEquipmentSmoke.act(r,a,Kind.DRONE_MAKE,handle(r,b,d),0,false);
                act(r,a,Kind.DRONE_MAKE,c,0,true);
                java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.Drone> own=com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.coopDrones(a);
                check(own.size()==1&&own.get(0).HT==3+(int)(a.HT*.33f)&&c.coopCharge()==2&&d.coopCharge()==3
                    &&Math.abs(time(a)-t-1)<.001f&&Math.abs(time(b)-bt)<.001f,"native manufacturing cost independent clocks and owner stats");
                int id=own.get(0).id();
                act(r,b,Kind.DRONE_MAKE,d,0,true);
                java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.Drone> other=com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.coopDrones(b);
                check(other.size()==1&&other.get(0).HT==3+(int)(b.HT*.33f)&&d.coopCharge()==2&&c.coopCharge()==2&&c.coopProductionCost(a)==2,"separate native drone count and owner health");
                act(r,a,Kind.DRONE_GUIDE,c,b.pos,false);
                act(r,a,Kind.DRONE_RECYCLE,c,other.get(0).id(),false);
                CoopFirstShopSmoke.untilDue(r,a);t=time(a);bt=time(b);
                act(r,a,Kind.DRONE_GUIDE,c,rat.pos,true);
                check(Math.abs(time(a)-t)<.001f&&Math.abs(time(b)-bt)<.001f,"native guide costs zero");
                act(r,a,Kind.DRONE_MAKE,c,0,true);
                own=com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.coopDrones(a);
                check(own.size()==2&&c.coopCharge()==0&&d.coopCharge()==2,"second native manufacture costs two");
                com.shatteredpixel.shatteredpixeldungeon.items.artifacts.InstructionTool.Drone second=own.get(1);
                check(second.id()!=id&&a.fieldOfView[second.pos],"second actual native actor");
                act(r,a,Kind.DRONE_RECYCLE,c,second.id(),true);
                check(Actor.findById(second.id())==null&&!r.floor.mobs.contains(second)&&c.coopCharge()==1&&d.coopCharge()==2,"healthy recycle exact refund");
                act(r,a,Kind.DRONE_RECYCLE,c,second.id(),false);
                com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade scroll=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade();
                scroll.identify(false);check(scroll.collect(a.belongings.backpack),"physical scroll fixture");
                act(r,a,Kind.DRONE_UPGRADE,c,handle(r,a,scroll),true);
                check(c.level()==2&&c.coopCap()==4&&d.level()==0&&!a.belongings.backpack.contains(scroll),"native physical double upgrade");
                // Isolate the attack-credit fixture from the other owner's drone.
                other.get(0).state=other.get(0).PASSIVE;
                rat.pos=CoopTransitionSmoke.adjacent(r.floor,own.get(0).pos);
                r.party.refreshVision();
                long dealt=r.party.combatStats().run(slot).dealt,peerDealt=r.party.combatStats().run(1-slot).dealt;
                int hp=rat.HP;
                act(r,a,Kind.DRONE_GUIDE,c,rat.pos,true);
                for(int i=0;i<800&&rat.HP==hp;i++)CoopWandAreaSmoke.next(r);
                check(rat.HP<hp&&r.party.combatStats().run(slot).dealt-dealt==hp-rat.HP
                    &&r.party.combatStats().run(1-slot).dealt==peerDealt,"actual scheduled drone attack credited to its actual owner");
                CoopTransitionSmoke.clearThreats(r);
                Level first=r.floor;
                com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition exit=CoopTransitionSmoke.stair(first,com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition.Type.REGULAR_EXIT);
                CoopTransitionSmoke.place(r,exit);CoopTransitionSmoke.untilHero(r);CoopTransitionSmoke.vote(r,exit);
                check(r.driver.advanceOne()==CoopFloorDriver.Result.TRANSITIONED&&Dungeon.depth==2,"actual stair transition");
                check(!first.mobs.contains(own.get(0))&&!first.mobs.contains(other.get(0))
                    &&r.floor.mobs.contains(own.get(0))&&r.floor.mobs.contains(other.get(0))
                    &&Actor.findById(id)==own.get(0)&&other.get(0).summonOwner()==b,"native drones migrate exactly once");
                Bundle proof=new Bundle();proof.put("a",c.coopCharge());proof.put("b",d.coopCharge());proof.put("own",id);proof.put("other",other.get(0).id());
                Bundle state=r.checkpoint();state.put("droneProof",proof);
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(state);}
                System.out.println("PASS native drone manufacture, owner stats, guide, recycle, physical upgrade and stair migration seat="+slot);
            }
        }
    }

    /** Original physical D20 crown, owner-only Spider Jar, physical fuse
     * phases. Controlled test geometry/HP; no production class bypass. */
    public static final class SpiderJarSmoke {
        static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar.Spider> BIG=com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar.Spider.class;
        static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar.SmallSpider> SMALL=com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar.SmallSpider.class;
        public static int fixture(CoopGeneratedRun r,int seat,boolean actual){
            CoopDwarfKingRecoverySmoke.prepare(r,0);CoopDwarfKingRecoverySmoke.enter(r);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing b=CoopDwarfKingRecoverySmoke.boss(r);
            CoopDwarfKingRecoverySmoke.phase2(r,b,false);CoopDwarfKingRecoverySmoke.clearBoss(r,b);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            CoopRogueSmoke.CoopNinjaSmoke.initializeFixture(r,seat,actual);
            int cell=CoopFirstShopSmoke.findDrop(r,KingsCrown.class);
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_ARMOR_ABILITY,2,0,false);CoopFirstShopSmoke.moveFixture(r,h,cell);
            int handle=-1;for(CoopWorldJournal.HeapView v:r.driver.journal().snapshot(seat).visibleHeaps)if(v.cell==cell)handle=v.itemHandle;
            check(handle>0,"physical actual D20 crown");CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,handle,0,true);
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_ARMOR_ABILITY,2,0,true);
            check(h.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.SpiderJar&&p.armorAbility==null,"actual native Ninja Spider Jar crown");
            h.lvl=30;h.HP=h.HT=1000;p.HP=p.HT=1000;
            PotionOfDivineInspiration inspiration=new PotionOfDivineInspiration();inspiration.identify(false);
            check(inspiration.collect(h.belongings.backpack),"native T4 inspiration fixture");
            CoopEquipmentSmoke.act(r,h,Kind.USE_INSPIRATION,handle(r,h,inspiration),4,true);
            CoopRogueSmoke.CoopNinjaSmoke.rank(r,h,Talent.POWER_GUNPOWDER,4);
            CoopRogueSmoke.CoopNinjaSmoke.rank(r,h,Talent.TEA_STAINS,4);
            CoopRogueSmoke.CoopNinjaSmoke.rank(r,h,Talent.FIREWORK,4);
            CoopTransitionSmoke.clearThreats(r);
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-3);CoopFirstShopSmoke.moveFixture(r,p,c-w);
            Rat m=CoopWandAreaSmoke.rat(r,c,1200,1200),edge=CoopWandAreaSmoke.rat(r,c+2,1200,1200);
            m.spend(100f);edge.spend(100f);
            ((com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor)h.belongings.armor).charge=100;
            r.party.refreshVision();CoopConsumableSmoke.waitDue(r,h);
            return c;
        }
        static com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb bomb(CoopGeneratedRun r,int c,Class<?> type){
            Heap heap=r.floor.heaps.get(c);if(heap!=null)for(Item i:heap.items)if(i.getClass()==type)return (com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb)i;
            return null;
        }
        static int count(CoopGeneratedRun r,int c,Class<?> type,Hero owner){
            com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb bomb=bomb(r,c,type);
            check(bomb!=null&&bomb.fuse instanceof com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.CoopFuse
                    &&!bomb.coopLitPickupAllowed(),"actual non-pickup native Spider Jar item");
            com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.CoopFuse fuse=(com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.CoopFuse)bomb.fuse;
            check(fuse.ownerId()==owner.id(),"persistent actual selecting owner fuse");return fuse.ticks();
        }
        static void cast(CoopGeneratedRun r,int seat,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor armor=(com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor)h.belongings.armor;
            Buff.affect(h,Invisibility.class,20);Buff.affect(p,Invisibility.class,20);
            float cost=h.armorAbility.chargeUse(h);
            CoopEquipmentSmoke.act(r,p,Kind.TARGET_ARMOR_ABILITY,c,0,false);
            CoopConsumableSmoke.waitDue(r,h);float time=Actor.absoluteTime()+h.cooldown();
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c,0,true);
            check(Math.abs(armor.charge-(100-cost))<.001f&&Math.abs(Actor.absoluteTime()+h.cooldown()-time-1f)<.001f
                    &&h.invisible==0&&p.invisible>0,"one original charge/time and owner invisibility break");
            check(count(r,c,BIG,h)==0&&Actor.findChar(c).HP==1200,"native fuse before delayed damage");
            check(java.util.Arrays.stream(com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.coopWarningCells(r.floor)).anyMatch(x->x==c+2),"actual rank four native three-cell blast warning");
            System.out.println("PASS native original Spider Jar cast and delayed physical fuse seat="+seat);
        }
        static void finishMain(CoopGeneratedRun r,int seat,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Char a=Actor.findChar(c),b=Actor.findChar(c+2);int peer=p.HP;
            check(a!=null&&b!=null,"actual enemy fixtures");
            int pre=count(r,c,BIG,h),last=pre;
            for(int n=0;bomb(r,c,SMALL)==null;n++){
                check(n<600,"original main fuse detonates");CoopWandAreaSmoke.next(r);
                if(bomb(r,c,BIG)!=null){int now=count(r,c,BIG,h);check(now==last||now==last+1,"exact main fuse counter");last=now;}
            }
            check(last==2&&bomb(r,c,BIG)==null&&a.HP<1200&&b.HP<1200
                    &&(r.party.friendlyFire()?p.HP<peer:p.HP==peer)
                    &&(p.buff(Paralysis.class)!=null)==r.party.friendlyFire()
                    &&a.buff(Paralysis.class)!=null&&b.buff(Paralysis.class)!=null,"native large blast rank, hostile effects and ally damage policy");
            check(count(r,c,SMALL,h)==0,"native FIREWORK follow-on actual physical small spider");
            Buff.detach(a,Burning.class);Buff.detach(b,Burning.class);Buff.detach(p,Burning.class);
            System.out.println("PASS native three-tick main fuse, owner and three-cell range seat="+seat+" initialTicks="+pre+" friendly="+r.party.friendlyFire());
        }
        static void finishSmall(CoopGeneratedRun r,int seat,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Char a=Actor.findChar(c),b=Actor.findChar(c+2);
            int after=a.HP,edge=b.HP,peer=p.HP,pre=count(r,c,SMALL,h),last=pre;
            for(int n=0;bomb(r,c,SMALL)!=null;n++){
                check(n<3000,"original small fuse expires");CoopWandAreaSmoke.next(r);
                if(bomb(r,c,SMALL)!=null){int now=count(r,c,SMALL,h);check(now==last||now==last+1,"exact child fuse counter");last=now;}
            }
            check(last==14&&a.HP<after&&b.HP==edge&&(r.party.friendlyFire()?p.HP<peer:p.HP==peer),
                    "native small range-one firework damage and ally policy "+after+"/"+a.HP+" "+edge+"/"+b.HP+" "+peer+"/"+p.HP);
            check(!com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.hasCoopFuse(r.floor),"native owner fuse actor removed");
            System.out.println("PASS native fifteen-tick FIREWORK small fuse phase, owner and single-cell range seat="+seat+" initialTicks="+pre+" friendly="+r.party.friendlyFire());
        }
        static void finish(CoopGeneratedRun r,int seat,int c){finishMain(r,seat,c);finishSmall(r,seat,c);}
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];boolean actual=args.length>3&&"actual".equals(args[3]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-spider-jar-"),"0.3.2fix1",1006);
            if("read".equals(mode)||"small-read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                    Bundle proof=store.read();try(CoopGeneratedRun r=CoopGeneratedRun.restore(proof)){
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                        int c=proof.getInt("spider_cell"),count=proof.getInt("spider_ticks");
                        Class<?> type="small-read".equals(mode)?SMALL:BIG;
                        check(count(r,c,type,r.party.heroes()[seat])==count,"fresh JVM persistent exact original fuse counter");
                        if(type==BIG)finish(r,seat,c);else finishSmall(r,seat,c);
                    }
                }
            }else{
                HeroClass h=actual?HeroClass.NINJA:HeroClass.ROGUE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopRogueSmoke.CoopNinjaSmoke.seed(),seat==0?h:HeroClass.WARRIOR,seat==1?h:HeroClass.WARRIOR)){
                    int c=fixture(r,seat,actual);
                    if("friendly".equals(mode))CoopWandAreaSmoke.allowFriendlyFire(r);
                    cast(r,seat,c);
                    if("write".equals(mode)||"small-write".equals(mode)){
                        check(actual,"actual Ninja class diagnostic startup required");
                        Class<?> type="small-write".equals(mode)?SMALL:BIG;
                        if(type==SMALL)finishMain(r,seat,c);
                        for(int n=0;count(r,c,type,r.party.heroes()[seat])<(type==SMALL?6:1);n++){check(n<600,"first native fuse tick");CoopWandAreaSmoke.next(r);}
                        Bundle b=r.checkpoint();b.put("spider_cell",c);b.put("spider_ticks",count(r,c,type,r.party.heroes()[seat]));
                        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(b);}
                    }else finish(r,seat,c);
                }
            }
        }
    }

    /** Native Decoy crown from actual D20, legal upgrades and two owner-specific
     * summons. The class admission gate remains closed for fixture runs. */
    public static final class DecoySmoke {
        static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.Decoyman> DECOY=com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.Decoyman.class;
        static java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.Decoyman> clones(Hero h){
            return com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.coopDecoys(h);
        }
        static com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor armor(Hero h){return (com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor)h.belongings.armor;}
        static float time(Hero h){return Actor.absoluteTime()+h.cooldown();}
        public static int fixture(CoopGeneratedRun r,int seat,boolean actual,int ranks){
            CoopDwarfKingRecoverySmoke.prepare(r,0);CoopDwarfKingRecoverySmoke.enter(r);
            com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing b=CoopDwarfKingRecoverySmoke.boss(r);
            CoopDwarfKingRecoverySmoke.phase2(r,b,false);CoopDwarfKingRecoverySmoke.clearBoss(r,b);
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            CoopRogueSmoke.CoopNinjaSmoke.initializeFixture(r,seat,actual);CoopRogueSmoke.CoopNinjaSmoke.initializeFixture(r,1-seat,actual);
            int cell=CoopFirstShopSmoke.findDrop(r,KingsCrown.class);
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_ARMOR_ABILITY,1,0,false);
            CoopFirstShopSmoke.moveFixture(r,h,cell);
            int handle=-1;for(CoopWorldJournal.HeapView v:r.driver.journal().snapshot(seat).visibleHeaps)if(v.cell==cell)handle=v.itemHandle;
            check(handle>0,"actual native Decoy crown");CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,handle,0,true);
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_ARMOR_ABILITY,1,0,true);
            CoopEquipmentSmoke.act(r,p,Kind.CHOOSE_ARMOR_ABILITY,1,0,true);
            for(Hero hero:new Hero[]{h,p})check(hero.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy,"native Decoy for both authenticated heroes");
            h.lvl=30;p.lvl=30;h.HP=h.HT=1000;p.HP=p.HT=1000;
            if(ranks==4){
                PotionOfDivineInspiration inspiration=new PotionOfDivineInspiration();inspiration.identify(false);
                check(inspiration.collect(h.belongings.backpack),"native T4 inspiration fixture");
                CoopEquipmentSmoke.act(r,h,Kind.USE_INSPIRATION,handle(r,h,inspiration),4,true);
            }
            CoopRogueSmoke.CoopNinjaSmoke.rank(r,h,Talent.DEVERSION,ranks);
            CoopRogueSmoke.CoopNinjaSmoke.rank(r,h,Talent.SHINKAGE,4);
            CoopRogueSmoke.CoopNinjaSmoke.rank(r,h,Talent.ALLHUNTING,4);
            CoopRogueSmoke.CoopNinjaSmoke.rank(r,p,Talent.ALLHUNTING,4);
            CoopTransitionSmoke.clearThreats(r);
            int c=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,p,c+2);
            Rat rat=CoopWandAreaSmoke.rat(r,c,2000,2000);rat.spend(100f);
            armor(h).charge=100;armor(p).charge=100;r.party.refreshVision();CoopConsumableSmoke.waitDue(r,h);
            return c;
        }
        static void summon(CoopGeneratedRun r,Hero h,int size,int hp,int c){
            check(!r.party.armorTargeting(h)&&h.armorAbility.chargeUse(h)==50&&clones(h).isEmpty(),"native initial Decoy state");
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,c,0,false);
            CoopConsumableSmoke.waitDue(r,h);float t=time(h),charge=armor(h).charge;
            Buff.affect(h,Invisibility.class,20f);
            CoopEquipmentSmoke.act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
            check(clones(h).size()==size&&r.party.armorTargeting(h)&&h.armorAbility.chargeUse(h)==0
                    &&Math.abs(armor(h).charge-charge+50)<.01f&&Math.abs(time(h)-t-1)<.01f&&h.invisible==0,"native spawn count, one original action/charge and dynamic targeting");
            for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.Decoyman d:clones(h))
                check(d.HP==hp&&d.HT==hp&&d.summonOwner()==h&&Actor.findById(d.id())==d&&d.attackSkill(h)==35&&d.damageRoll()>=10+(hp-40)&&d.damageRoll()<=15+(hp-40),"owner-specific real summoned actor native hp/accuracy/damage "+d.HP+"/"+d.HT+" owner="+d.summonOwner()+" skill="+d.attackSkill(h));
        }
        static void guide(CoopGeneratedRun r,Hero h,Hero p,int cell){
            CoopEquipmentSmoke.act(r,h,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,false);
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,p.pos,0,false);
            CoopConsumableSmoke.waitDue(r,h);float t=time(h),pt=time(p),charge=armor(h).charge;
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,h.pos,0,true);
            for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.Decoyman d:clones(h))check(d.coopMovingToHero(),"all own clones ordered follow");
            for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.Decoyman d:clones(p))check(!d.coopMovingToHero(),"foreign clone not ordered");
            check(Math.abs(time(h)-t)<.001f&&Math.abs(time(p)-pt)<.001f&&armor(h).charge==charge,"zero-time/zero-charge real command");
            int defend=CoopTransitionSmoke.adjacent(r.floor,h.pos);
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,defend,0,true);
            for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.Decoyman d:clones(h))check(d.coopDefendingCell()==defend,"all owned actual defend orders");
            CoopEquipmentSmoke.act(r,h,Kind.TARGET_ARMOR_ABILITY,cell,0,true);
        }
        static Rat mark(CoopGeneratedRun r,int seat,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Rat rat=(Rat)Actor.findChar(c);
            check(rat!=null,"real hostile fixture");
            for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.Decoyman d:clones(p)){
                d.state=d.PASSIVE;d.spend(100f);
            }
            int noMark=Talent.onAttackProcMult(h,rat,100),peerNoMark=Talent.onAttackProcMult(p,rat,100);
            long before=r.party.combatStats().run(seat).dealt,other=r.party.combatStats().run(1-seat).dealt;
            guide(r,h,p,c);
            for(int n=0;com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.ShadowMark.forHero(rat,h)==null;n++){
                check(n<3000,"native decoy scheduled attacks and shadow mark");CoopWandAreaSmoke.next(r);
            }
            check(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.ShadowMark.forHero(rat,p)==null
                    &&Talent.onAttackProcMult(h,rat,100)==(int)(noMark*1.6f)&&Talent.onAttackProcMult(p,rat,100)==peerNoMark
                    &&r.party.combatStats().run(seat).dealt>before&&r.party.combatStats().run(1-seat).dealt==other,"native rank4 owner-only shadow damage bonus/attribution");
            System.out.println("PASS native actual summon attack and private mark multiplier seat="+seat);
            return rat;
        }
        static void damageFixture(CoopGeneratedRun r,Hero h,Hero p,Rat rat,int seat){
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.Decoyman d=clones(h).get(0);
            Buff.detach(h,Adrenaline.class);Buff.detach(p,Adrenaline.class);
            // Actual native attack roll/defenseProc in an isolated scheduled actor.
            Actor.addDelayed(new Actor(){ {actPriority=VFX_PRIO;} @Override protected boolean act(){
                for(int i=0;i<100&&h.buff(Adrenaline.class)==null&&d.isAlive();i++)rat.attack(d);
                Actor.remove(this);return true;
            }},0);
            for(int n=0;h.buff(Adrenaline.class)==null;n++){check(n<1000,"actual native decoy was hit");CoopWandAreaSmoke.next(r);}
            check(p.buff(Adrenaline.class)==null,"native SHINKAGE only actual owner");
            int own=clones(h).size(),other=clones(p).size();
            h.HP=50;p.HP=50;
            final int hp=h.HP;
            Actor.addDelayed(new Actor(){ {actPriority=VFX_PRIO;} @Override protected boolean act(){
                h.damage(10000,rat,DamageTag.PHYSICAL);Actor.remove(this);return true;
            }},0);
            for(int n=0;clones(h).size()==own;n++){check(n<1000,"actual owner lethal substitution");CoopWandAreaSmoke.next(r);}
            check(clones(h).size()==own-1&&clones(p).size()==other&&h.HP==hp&&p.HP==50&&r.party.life(seat)==CoopParty.Life.ACTIVE,"original lethal substitution uses only own actual clone");
            // Other seat's last clone is consumed without borrowing one, and
            // dynamic armor control reverts to its original paid summon.
            Actor.addDelayed(new Actor(){ {actPriority=VFX_PRIO;} @Override protected boolean act(){
                p.damage(10000,rat,DamageTag.PHYSICAL);Actor.remove(this);return true;
            }},0);
            for(int n=0;clones(p).size()==other;n++){check(n<1000,"peer own lethal substitution");CoopWandAreaSmoke.next(r);}
            check(clones(p).isEmpty()&&clones(h).size()==own-1&&!r.party.armorTargeting(p)&&p.armorAbility.chargeUse(p)==50
                    &&r.party.armorTargeting(h)&&h.armorAbility.chargeUse(h)==0&&p.HP==50&&r.party.life(1-seat)==CoopParty.Life.ACTIVE,
                    "last own decoy resets only its current control form; cannot borrow peer decoys");
            // Re-summon uses one real remaining 50% charge, not a free command.
            summon(r,p,1,40,rat.pos);
            System.out.println("PASS native SHINKAGE, both owner lethal substitutions and paid re-summon seat="+seat);
        }
        static void migrate(CoopGeneratedRun r,int seat){
            Hero a=r.party.heroes()[seat],b=r.party.heroes()[1-seat];
            java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.Decoyman> own=clones(a),other=clones(b);
            Level previous=r.floor;CoopTransitionSmoke.clearThreats(r);CoopFirstShopSmoke.descend(r);
            check(Dungeon.depth==21&&clones(a).size()==own.size()&&clones(b).size()==other.size(),"real D21 native decoys retained");
            for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.Decoyman d:own)
                check(!previous.mobs.contains(d)&&r.floor.mobs.contains(d)&&Actor.findById(d.id())==d&&d.summonOwner()==a,"owned actor migrated exactly once");
            for(com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.Decoyman d:other)
                check(!previous.mobs.contains(d)&&r.floor.mobs.contains(d)&&Actor.findById(d.id())==d&&d.summonOwner()==b,"foreign actor migrated independently");
            System.out.println("PASS real D20-D21 native decoy owner migration seat="+seat);
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String mode=args[1];boolean actual=args.length>3&&"actual".equals(args[3]);
            int ranks="middle".equals(mode)?2:4;
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-decoy-"),"0.3.2fix1",1006);
            if("read".equals(mode)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){
                    Bundle proof=store.read();try(CoopGeneratedRun r=CoopGeneratedRun.restore(proof)){
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        r.party.inputs().setConnected(0,true);r.party.inputs().setConnected(1,true);
                        Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                        Rat rat=(Rat)Actor.findById(proof.getInt("decoy_rat"));
                        check(clones(h).size()==3&&clones(p).size()==1&&rat!=null
                                &&com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.ShadowMark.forHero(rat,h)!=null
                                &&com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ninja.Decoy.ShadowMark.forHero(rat,p)==null
                                &&armor(h).charge==proof.getFloat("decoy_charge"),"fresh JVM own clones/mark/charge");
                        for(int id:proof.getIntArray("decoy_ids"))check(Actor.findById(id)!=null,"persisted native actor identity");
                        damageFixture(r,h,p,rat,seat);migrate(r,seat);
                    }
                }
            }else{
                HeroClass type=actual?HeroClass.NINJA:HeroClass.ROGUE;
                try(CoopGeneratedRun r=CoopGeneratedRun.start(CoopRogueSmoke.CoopNinjaSmoke.seed(),type,type)){
                    int c=fixture(r,seat,actual,ranks);Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
                    summon(r,h,1+ranks/2,40+10*((1+ranks)/2),c);summon(r,p,1,40,c);
                    Rat rat=mark(r,seat,c);
                    if("write".equals(mode)){
                        check(actual,"scratch actual NINJA startup required");
                        Bundle proof=r.checkpoint();proof.put("decoy_rat",rat.id());proof.put("decoy_charge",armor(h).charge);
                        proof.put("decoy_ids",clones(h).stream().mapToInt(Actor::id).toArray());
                        try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(proof);}
                    }else {damageFixture(r,h,p,rat,seat);migrate(r,seat);}
                }
            }
        }
    }
}
