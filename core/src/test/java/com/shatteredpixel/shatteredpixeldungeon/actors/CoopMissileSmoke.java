package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PinCushion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.*;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfSharpshooting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;

public final class CoopMissileSmoke {
    static void fire(CoopGeneratedRun r,Hero h,MissileWeapon m,int cell,boolean valid){
        CoopEquipmentSmoke.act(r,h,Kind.THROW_MISSILE,handle(r,h,m),cell,valid);
        if(valid){
            for(int slot=0;slot<2;slot++){
                CoopWorldJournal.Frame f=r.driver.journal().snapshot(slot);
                check(f.event.kind==Kind.THROW_MISSILE,"native throw event");
                if(slot==r.party.slotOf(h))check(f.event.castTrace().length>=2&&f.event.targetCell==cell,"own target and trajectory");
                for(int at:f.event.castTrace())check(f.renderFov()[at],"recipient visible-only trace");
            }
        }
    }
    static int inventory(Hero h,long set){
        int total=0;
        for(Item i:h.belongings)if(i instanceof MissileWeapon&&((MissileWeapon)i).setID==set)total+=i.quantity();
        return total;
    }
    static int onFloor(CoopGeneratedRun r,long set){
        int count=0;
        for(Heap heap:r.floor.heaps.valueList())for(Item i:heap.items)
            if(i instanceof MissileWeapon&&((MissileWeapon)i).setID==set)count+=i.quantity();
        for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob:r.floor.mobs){
            PinCushion pin=mob.buff(PinCushion.class);
            if(pin!=null)for(MissileWeapon m:pin.getStuckItems())if(m.setID==set)count+=m.quantity();
        }
        return count;
    }
    static void pick(CoopGeneratedRun r,Hero h,int cell){
        CoopFirstShopSmoke.moveFixture(r,h,cell);
        Heap heap=r.floor.heaps.get(cell);check(heap!=null,"real ground item");
        int id=r.party.itemAccess().groundHandle(heap.peek(),cell);
        CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,id,0,true);
    }
    public static void main(String[] args)throws Exception{
        int slot=Integer.parseInt(args[0]);boolean stones=args.length>1;
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-missile-"),"0.3.2fix1",1006);
        HeroClass own=stones?HeroClass.WARRIOR:HeroClass.ROGUE;
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,slot==0?own:HeroClass.HUNTRESS,slot==1?own:HeroClass.HUNTRESS)){
            CoopTransitionSmoke.clearThreats(r);
            Hero h=r.party.heroes()[slot],other=r.party.heroes()[1-slot];
            MissileWeapon m=stones?h.belongings.getItem(ThrowingStone.class):h.belongings.getItem(ThrowingKnife.class);
            check(m!=null&&m.coopThrowAllowed(h)&&h.quickSlots().getItem(stones?0:1)==m,"native starting missiles and quickslot");
            long set=m.setID;
            check(m.quantity()==3,"original three projectiles");
            RingOfSharpshooting ring=new RingOfSharpshooting();ring.level(2);
            int baseMax=m.max();float baseCost=m.durabilityPerUse();
            check(ring.collect(h.belongings.backpack),"ring fixture");
            CoopEquipmentSmoke.equip(r,h,ring,CoopEquipment.RING);
            check(m.max()>baseMax&&m.durabilityPerUse()<baseCost&&RingOfSharpshooting.levelDamageBonus(other)==0,"owner ring damage/durability");
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,other,c-1);
            Rat rat=CoopWandAreaSmoke.rat(r,c+1,500,500);
            CoopEquipmentSmoke.act(r,other,Kind.THROW_MISSILE,handle(r,h,m),rat.pos,false);
            fire(r,h,m,other.pos,false);fire(r,h,m,rat.pos,false);
            CoopFirstShopSmoke.moveFixture(r,other,c-w);
            Level.set(c,Terrain.WALL);r.party.refreshVision();fire(r,h,m,rat.pos,false);
            Level.set(c,Terrain.EMPTY);r.party.refreshVision();
            rat.invisible=1;fire(r,h,m,rat.pos,false);rat.invisible=0;
            int empty=c+w;
            fire(r,h,m,empty,true);
            check(inventory(h,set)==2&&onFloor(r,set)==1&&m.normalDurabilityLeft()==100f,"empty throw moves one physical unit without wear");
            pick(r,other,empty);
            check(inventory(h,set)==2&&inventory(other,set)==1&&onFloor(r,set)==0,"teammate picks up exact physical unit");
            MissileWeapon taken=stones?other.belongings.getItem(ThrowingStone.class):other.belongings.getItem(ThrowingKnife.class);
            check(taken!=null&&taken.setID==set&&taken.parent==null&&taken.max()==baseMax&&taken.durabilityPerUse()==baseCost,"transfer clears attack parent and owner's bonuses");
            CoopFirstShopSmoke.moveFixture(r,other,c-w);
            CoopEquipmentSmoke.act(r,other,Kind.DROP_ITEM,handle(r,other,taken),1,true);
            pick(r,h,c-w);
            check(inventory(h,set)==3&&inventory(other,set)==0&&onFloor(r,set)==0,"native same-set merge, no ammo duplicated");
            m=stones?h.belongings.getItem(ThrowingStone.class):h.belongings.getItem(ThrowingKnife.class);
            CoopFirstShopSmoke.moveFixture(r,h,c-2);CoopFirstShopSmoke.moveFixture(r,other,c-w);
            float wearBefore=m.normalDurabilityLeft(),expected=m.durabilityPerUse();
            for(int i=0;i<3&&rat.HP==500;i++)fire(r,h,m,rat.pos,true);
            check(rat.HP<500,"actual hit with original ranged damage");
            check(r.party.combatStats().run(slot).dealt==500-rat.HP&&r.party.combatStats().run(1-slot).dealt==0,"output belongs to firing hero");
            check(inventory(h,set)+onFloor(r,set)==3,"all surviving physical ammo accounted for");
            if(inventory(h,set)>0)check(Math.abs(m.normalDurabilityLeft()-(wearBefore-expected))<.01f,"exact owner-specific native stack wear");
            if(!stones)check(rat.buff(PinCushion.class)!=null,"original sticky missile embedded in enemy");
            check(h.belongings.thrownWeapon==null&&Dungeon.hero==r.party.heroes()[0],"no permanent weapon/global owner swap");
            System.out.println("PASS native "+(stones?"stone":"knife")+" slot="+slot+" ownership, collision, transfer, native hit and durability");
        }
    }
    /** Original Ninja ordinary physical projectile identification, gate-off fixture or isolated admission build. */
    public static final class NinjaIntuitionSmoke {
        private static final com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent TALENT=
                com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.HUNTING_INTUITION;
        public static final int TALENT_ID=TALENT.ordinal()+1;
        public static final int IMAGE=new Kunai().image;
        public static Kunai unknown(Hero owner,int level,boolean knownCurse,boolean cursed,int quantity){
            Kunai m=new Kunai();m.level(level);m.cursedKnown=knownCurse;m.levelKnown=false;m.cursed=cursed;
            if(cursed)m.enchant(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wayward());
            m.quantity(quantity);check(m.collect(owner.belongings.backpack),"native independently tracked stack");
            return m;
        }
        private static float idRemaining(MissileWeapon m){
            com.watabou.utils.Bundle b=new com.watabou.utils.Bundle();m.storeInBundle(b);
            return b.getFloat("uses_left_to_id");
        }
        private static CoopWorldJournal.InventoryItem view(CoopGeneratedRun r,Hero h,Item m){
            int id=handle(r,h,m);
            for(CoopWorldJournal.InventoryItem v:r.driver.journal().snapshot(r.party.slotOf(h)).inventory)if(v.handle==id)return v;
            throw new AssertionError("missing owned projection");
        }
        private static void hidden(CoopGeneratedRun r,Hero h,MissileWeapon m,boolean allowed){
            CoopWorldJournal.InventoryItem v=view(r,h,m);
            check(!m.isIdentified()&&v.knownType==null&&!v.levelKnown&&v.displayedLevel==0&&v.missileDurability==-1
                    &&v.missileUseCost==-1&&v.missileAllowed==allowed&&m.coopThrowAllowed(h)==allowed,"unidentified level/wear hidden, public permission only");
        }
        public static int prepareTcp(CoopGeneratedRun r,int seat,boolean actual){
            CoopRogueSmoke.CoopNinjaSmoke.initializeFixture(r,seat,actual);
            Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            int c=CoopWandAreaSmoke.blastCenter(r),w=r.floor.width();
            CoopFirstShopSmoke.moveFixture(r,owner,c-2);CoopFirstShopSmoke.moveFixture(r,peer,c-w);
            Rat rat=CoopWandAreaSmoke.rat(r,c+1,1000,1000);rat.defenseSkill=0;
            r.party.refreshVision();return rat.pos;
        }
        public static void setupTcp(CoopGeneratedRun r,int seat){
            prepareTcp(r,seat,false);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            unknown(h,2,true,false,4);
            unknown(h,0,false,false,3);unknown(h,2,false,true,3);
            unknown(peer,1,true,false,4);
            // A different owner's trinket may not suppress the thrower's native passive ID.
            check(new com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShardOfOblivion().collect(peer.belongings.backpack),"peer's private trinket");
        }
        private static void rank(CoopGeneratedRun r,Hero h,int count){
            for(int i=h.rawTalentPoints(TALENT);i<count;i++)CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,TALENT_ID,i,true);
        }
        private static Kunai test(CoopGeneratedRun r,int seat,boolean actual,int rank,boolean ownShard){
            int target=prepareTcp(r,seat,actual);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            CoopEquipmentSmoke.act(r,peer,Kind.UPGRADE_TALENT,TALENT_ID,0,false);
            rank(r,h,rank);
            check(h.rawTalentPoints(TALENT)==rank&&peer.rawTalentPoints(TALENT)==0,"native rank is owner-specific");
            Kunai zero=unknown(h,0,true,false,3),one=unknown(h,1,true,false,3),
                    m=unknown(h,2,true,false,8),safe=unknown(h,0,false,false,3),curse=unknown(h,2,false,true,3);
            Kunai other=unknown(peer,1,true,false,3);
            hidden(r,h,zero,true);hidden(r,h,one,true);hidden(r,h,m,true);
            hidden(r,h,safe,false);hidden(r,h,curse,false);hidden(r,peer,other,true);
            // MAGIC infusion is already public, but its separate damage proc is
            // not an audited multiplayer source. Unknown level must not unlock it.
            Kunai magical=unknown(h,1,true,false,2);
            magical.augment=com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Augment.MAGIC;
            hidden(r,h,magical,false);
            fire(r,h,magical,target,false);
            check(magical.quantity()==2,"unreviewed public magic augment consumes no ammo");
            magical.detachAll(h.belongings.backpack);
            CoopWorldJournal.InventoryItem sv=view(r,h,safe),cv=view(r,h,curse);
            check(sv.displayName.equals(cv.displayName)&&!sv.curseKnown&&!cv.curseKnown&&!sv.cursed&&!cv.cursed,
                    "actual hidden safe and hidden cursed branches have identical public names and curse state");
            CoopEquipmentSmoke.act(r,h,Kind.THROW_MISSILE,handle(r,peer,other),target,false);
            fire(r,h,safe,target,false);fire(r,h,curse,target,false);
            check(safe.quantity()==3&&curse.quantity()==3&&idRemaining(safe)==idRemaining(curse),"uniform no-ammo free rejection");
            // Legitimate paid native Remove Curse resolves the hidden curse, without revealing level.
            com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse scroll=new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse();
            scroll.identify();check(scroll.collect(h.belongings.backpack),"real curse removal scroll");
            CoopEquipmentSmoke.act(r,h,Kind.READ_TARGET_SCROLL,handle(r,h,scroll),handle(r,h,curse),true);
            check(!h.belongings.backpack.contains(scroll)&&curse.cursedKnown&&!curse.cursed&&curse.enchantment==null,"consumed real scroll cleanses cursed set");
            hidden(r,h,curse,true);
            Hero trinketOwner=ownShard?h:peer;
            check(new com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShardOfOblivion().collect(trinketOwner.belongings.backpack),"owner-specific trinket");
            check(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.itemIDSpeedFactor(h,m)==1+2*rank,"native rank multiplier");
            float before=m.normalDurabilityLeft(),wear=m.durabilityPerUse();long set=m.setID;
            int hp=Actor.findChar(target).HP;
            fire(r,h,m,target,true);
            check(Actor.findChar(target).HP<hp,"actual physical hit");
            check(m.quantity()==7&&Math.abs(m.normalDurabilityLeft()-(before-wear))<.01f&&inventory(h,set)+onFloor(r,set)==8,"exact native parent wear and physical child custody");
            check(!other.isIdentified()&&idRemaining(other)==10f,"unrelated peer level remains private");
            if(rank==1){
                check(idRemaining(m)==7f&&!m.isIdentified(),"rank 1 first hit consumes exactly three native ID uses");
                fire(r,h,m,target,true);
                check(idRemaining(m)==5f&&!m.isIdentified(),"native available-use cap at halfway");
                // Native XP recovery replenishes only this actor's use budget.
                h.earnExp((h.maxExp()+5)/6,Rat.class);
                fire(r,h,m,target,true);
                check(idRemaining(m)==2f&&!m.isIdentified(),"experience restores native rank-1 progress");
                fire(r,h,m,target,true);
                check(m.isIdentified(),"native rank-1 identifies after exact remaining use budget");
            }else if(ownShard){
                check(!m.isIdentified()&&m.readyToIdentify(),"owner's Shard overrides rank-2 instant ID");
            }else{
                check(m.isIdentified(),"rank-2 instant parent ID unaffected by peer trinket");
            }
            if(m.isIdentified()){
                CoopWorldJournal.InventoryItem v=view(r,h,m);
                check(v.levelKnown&&v.displayedLevel==2&&v.missileDurability>=0&&v.missileUseCost>0,"only now reveal actual owned level/wear");
            }else hidden(r,h,m,true);
            check(Dungeon.hero==r.party.heroes()[0]&&h.belongings.thrownWeapon==null,"no global hero swap or persistent temporary projectile");
            System.out.println("PASS Ninja HUNTING_INTUITION seat="+seat+" rank="+rank+" ownShard="+ownShard+" actual="+actual+" native hits, ID, uniform secrecy, original durability");
            return m;
        }
        private static void families(CoopGeneratedRun r,int seat){
            int target=prepareTcp(r,seat,false);Hero h=r.party.heroes()[seat];
            Actor.findChar(target).HT=Actor.findChar(target).HP=10000;
            rank(r,h,2);
            MissileWeapon[] types={new ThrowingKnife(),new ThrowingStone(),new ThrowingSpike(),new Shuriken(),new Kunai(),
                    new ThrowingSpear(),new Javelin(),new ThrowingClub(),new ThrowingHammer(),new Trident(),new FishingSpear(),
                    new LuckyCoin(),new SlimeBall(),new DamageGear(),new RuneString(),new RuneString.RuneString1()};
            for(int i=0;i<types.length;i++){
                MissileWeapon m=types[i];m.level(i%3);m.cursedKnown=true;m.levelKnown=false;m.quantity(3);
                check(m.collect(h.belongings.backpack),"native unknown physical family "+m.getClass().getSimpleName());
                hidden(r,h,m,true);float old=m.normalDurabilityLeft(),cost=m.durabilityPerUse();long set=m.setID;int hp=Actor.findChar(target).HP;
                fire(r,h,m,target,true);
                check(m.isIdentified()&&m.quantity()==2&&Math.abs(m.normalDurabilityLeft()-(old-cost))<.01f&&inventory(h,set)+onFloor(r,set)==3
                        &&Actor.findChar(target).HP<hp,"native family instant ID, custody and actual hit "+m.getClass().getSimpleName()+" id="+m.isIdentified()+" qty="+m.quantity()+" wear="+m.normalDurabilityLeft()+" old="+old+" total="+(inventory(h,set)+onFloor(r,set))+ " hp="+Actor.findChar(target).HP+" pre="+hp);
                // Fixture cleanup only after custody/ID assertions; avoid exhausting
                // the original backpack while testing all independent families.
                m.detachAll(h.belongings.backpack);
            }
            System.out.println("PASS 16 ordinary physical unknown-level projectile families seat="+seat+" true +0/+1/+2 instant ID");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]),rank=Integer.parseInt(args[1]);boolean actual=args.length>2&&"actual".equals(args[2]);
            boolean ownShard=args.length>3&&"shard".equals(args[3]);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-intuition-"),"0.3.2fix1",1006);
            HeroClass own=actual?HeroClass.NINJA:HeroClass.ROGUE;
            if(args.length>4&&"read".equals(args[4])){
                try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(args[5]))){
                    com.watabou.utils.Bundle b=store.read(),v=b.getBundle("intuition_verify");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(b)){
                        Hero h=r.party.heroes()[seat];Kunai m=null;
                        for(Item i:h.belongings)if(i instanceof Kunai&&((Kunai)i).setID==v.getLong("set"))m=(Kunai)i;
                        check(m!=null&&m.quantity()==v.getInt("quantity")&&m.normalDurabilityLeft()==v.getFloat("wear")
                                &&m.isIdentified()==v.getBoolean("identified")&&idRemaining(m)==v.getFloat("uses")
                                &&h.rawTalentPoints(TALENT)==rank&&inventory(h,m.setID)+onFloor(r,m.setID)==v.getInt("surviving"),"fresh JVM exact private talent/ID progress and physical set: m="+m+" qty="+(m==null?-1:m.quantity())+" wear="+(m==null?-1:m.normalDurabilityLeft())+" identified="+(m!=null&&m.isIdentified())+" uses="+(m==null?-1:idRemaining(m))+" rank="+h.rawTalentPoints(TALENT)+" world="+(m==null?-1:onFloor(r,m.setID))+" expected="+v);
                        check(r.driver.journal().snapshot(seat).event.castTrace().length==0,"fresh restore no replayed throw");
                        System.out.println("PASS fresh JVM Ninja HUNTING_INTUITION seat="+seat+" rank="+rank+" ownShard="+ownShard);
                    }
                }
                return;
            }
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?own:HeroClass.ROGUE,seat==1?own:HeroClass.ROGUE)){
                if(args.length>2&&"families".equals(args[2])){families(r,seat);return;}
                Kunai m=test(r,seat,actual,rank,ownShard);
                if(args.length>4&&"write".equals(args[4])){
                    try(com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore store=new com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore(Paths.get(args[5]))){
                        com.watabou.utils.Bundle b=r.checkpoint(),v=new com.watabou.utils.Bundle();
                        v.put("set",m.setID);v.put("quantity",m.quantity());v.put("wear",m.normalDurabilityLeft());v.put("identified",m.isIdentified());v.put("uses",idRemaining(m));v.put("surviving",inventory(r.party.heroes()[seat],m.setID)+onFloor(r,m.setID));
                        b.put("intuition_verify",v);store.write(b);
                    }
                }
            }
        }
    }
    /** Audited native visible projectile enchantments; no direct proc test or synthetic damage. */
    public static final class NinjaVisibleMissileSmoke {
        public static final String[] EFFECTS={"Blazing","Chilling","Venomous","Blocking","CorrosionEnchanted","Vampiric","Vorpal"};
        public static Weapon.Enchantment effect(String name){
            switch(name){
                case "Blazing":return new Blazing();
                case "Chilling":return new Chilling();
                case "Venomous":return new Venomous();
                case "Blocking":return new Blocking();
                case "CorrosionEnchanted":return new CorrosionEnchanted();
                case "Vampiric":return new Vampiric();
                case "Vorpal":return new Vorpal();
                default:throw new AssertionError("unaudited test effect");
            }
        }
        public static Class<? extends Buff> status(String name){
            switch(name){
                case "Blazing":return Burning.class;
                case "Chilling":return Chill.class;
                case "Venomous":return Poison.class;
                case "Blocking":return Blocking.BlockBuff.class;
                case "CorrosionEnchanted":return Corrosion.class;
                case "Vorpal":return Bleeding.class;
                case "Vampiric":return null;
                default:throw new AssertionError("unknown effect");
            }
        }
        public static boolean dot(String name){
            return "Blazing".equals(name)||"Venomous".equals(name)||"CorrosionEnchanted".equals(name)||"Vorpal".equals(name);
        }
        public static Kunai stack(Hero h,String effect,boolean known,boolean cursed,int quantity){
            Kunai m=new Kunai();m.level(2);m.levelKnown=false;m.cursedKnown=known;m.cursed=cursed;
            m.enchant(effect(effect));m.quantity(quantity);check(m.collect(h.belongings.backpack),"real enchanted physical stack");
            return m;
        }
        // The fixture's high actual Arcana ring makes the original proc probability >=1;
        // production RNG and magnitude are not changed.
        public static int fixture(CoopGeneratedRun r,int seat,String name,boolean actual){
            int target=NinjaIntuitionSmoke.prepareTcp(r,seat,actual);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            NinjaIntuitionSmoke.rank(r,h,2);
            RingOfArcana ring=new RingOfArcana();ring.level(22);ring.identify();
            check(ring.collect(h.belongings.backpack),"native Arcana controlled ring");
            CoopEquipmentSmoke.equip(r,h,ring,CoopEquipment.RING);
            h.HT=peer.HT=2000;h.HP=peer.HP=1000;
            check(RingOfArcana.enchantPowerMultiplier(h)>20f&&RingOfArcana.enchantPowerMultiplier(peer)==1f,"real owner-only native proc multiplier fixture");
            Level.set(target,Terrain.EMPTY);r.party.refreshVision();
            Actor.findChar(target).HT=Actor.findChar(target).HP=10000;
            return target;
        }
        public static void prepareTcp(CoopGeneratedRun r,int seat,String name){
            fixture(r,seat,name,false);
            Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
            stack(h,name,true,false,4);stack(h,name,false,false,3);stack(h,name,false,true,3);
            stack(peer,name,true,false,4);
        }
        private static Buff resulting(String name,Hero h,Char target){
            Class<? extends Buff> s=status(name);return s==null?null:("Blocking".equals(name)?h:target).buff(s);
        }
        private static void vote(CoopGeneratedRun r,int seat,Kind kind){
            check(r.party.inputs().submit(seat,++CoopTransitionSmoke.seq,r.party.inputs().epoch(),kind,-1,0),"room settings vote");
        }
        private static void waitTurn(CoopGeneratedRun r,Hero h){
            CoopEquipmentSmoke.act(r,h,Kind.WAIT,-1,0,true);
        }
        private static void checkEffect(String name,Hero h,Hero peer,Char mob,int ownHp,int otherHp){
            Buff b=resulting(name,h,mob);
            if("Vampiric".equals(name))check(h.HP>ownHp&&peer.HP==otherHp,"native vampiric only actual attacker recovery");
            else {
                check(b!=null,"native effect applied: "+name);
                if("Blocking".equals(name))check(h.shielding()>0&&peer.buff(Blocking.BlockBuff.class)==null,"native shield belongs to thrower");
                if(dot(name))check(((Char.DeathAttribution)b).responsibleChar(mob)==h,"native persistent projectile effect owner "+name);
            }
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String name=args[1],mode=args.length>2?args[2]:"fixture";
            boolean actual="actual".equals(mode);
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-visible-missile-"),"0.3.2fix1",1006);
            if(args.length>3&&"read".equals(args[3])){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[4]))){
                    Bundle root=store.read(),v=root.getBundle("visible_missile");
                    try(CoopGeneratedRun r=CoopGeneratedRun.restore(root)){
                    Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];Char mob=Actor.findCharById(v.getInt("target"));
                    Kunai m=null;for(Item i:h.belongings)if(i instanceof Kunai&&((Kunai)i).setID==v.getLong("set"))m=(Kunai)i;
                    check(m!=null&&m.isIdentified()&&m.level()==2&&m.quantity()==v.getInt("qty")
                            &&m.normalDurabilityLeft()==v.getFloat("wear")&&m.enchantment.getClass()==effect(name).getClass()
                            &&h.HP==v.getInt("owner_hp")&&peer.HP==v.getInt("peer_hp"),"fresh JVM exact private enchant/stack/wear");
                    Buff b=resulting(name,h,mob);
                    check(v.getInt("buff")<0?b==null:b!=null&&b.id()==v.getInt("buff"),"exact native status identity restored");
                    if(dot(name))check(((Char.DeathAttribution)b).responsibleChar(mob)==h,"restored original DOT owner");
                    System.out.println("PASS fresh JVM visible native missile "+name+" seat="+seat);
                    }
                }return;
            }
            HeroClass own=actual?HeroClass.NINJA:HeroClass.ROGUE;
            try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,seat==0?own:HeroClass.ROGUE,seat==1?own:HeroClass.ROGUE)){
                int target=fixture(r,seat,name,actual);Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
                Char mob=Actor.findChar(target);
                Kunai m=stack(h,name,true,false,4),hiddenSafe=stack(h,name,false,false,3),hiddenCurse=stack(h,name,false,true,3),other=stack(peer,name,true,false,4);
                NinjaIntuitionSmoke.hidden(r,h,m,true);NinjaIntuitionSmoke.hidden(r,h,hiddenSafe,false);NinjaIntuitionSmoke.hidden(r,h,hiddenCurse,false);
                CoopWorldJournal.InventoryItem a=NinjaIntuitionSmoke.view(r,h,hiddenSafe),b=NinjaIntuitionSmoke.view(r,h,hiddenCurse);
                check(a.displayName.equals(b.displayName)&&!a.cursed&&!b.cursed,"visible positive enchant does not leak unresolved separate curse flag");
                fire(r,h,hiddenSafe,target,false);fire(r,h,hiddenCurse,target,false);
                check(hiddenSafe.quantity()==3&&hiddenCurse.quantity()==3,"same unresolved no-ammo rejection");
                CoopEquipmentSmoke.act(r,peer,Kind.THROW_MISSILE,handle(r,h,m),target,false);
                long set=m.setID;
                float before=m.normalDurabilityLeft(),cost=m.durabilityPerUse();int hp=h.HP,peerHp=peer.HP;
                fire(r,h,m,target,true);
                check(m.quantity()==3&&m.isIdentified()&&m.level()==2&&Math.abs(m.normalDurabilityLeft()-(before-cost))<.01f
                        &&inventory(h,set)+onFloor(r,set)==4&&!other.isIdentified()&&other.quantity()==4,"native physical custody and rank2 private ID");
                checkEffect(name,h,peer,mob,hp,peerHp);
                if(args.length>3&&"write".equals(args[3])){
                    Buff status=resulting(name,h,mob);Bundle root=r.checkpoint(),v=new Bundle();
                    v.put("target",mob.id());v.put("set",set);v.put("qty",m.quantity());v.put("wear",m.normalDurabilityLeft());
                    v.put("owner_hp",h.HP);v.put("peer_hp",peer.HP);v.put("buff",status==null?-1:status.id());
                    root.put("visible_missile",v);try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[4]))){store.write(root);}
                }
                if(dot(name)){
                    // Native DOT must be credited only to the real shooter on a later scheduled turn.
                    long dealt=r.party.combatStats().run(seat).dealt,others=r.party.combatStats().run(1-seat).dealt;
                    for(int i=0;i<5&&r.party.combatStats().run(seat).dealt==dealt;i++)waitTurn(r,h);
                    check(r.party.combatStats().run(seat).dealt>dealt&&r.party.combatStats().run(1-seat).dealt==others,"scheduled native DOT credited to one owner");
                    // Room protection defaults on; then consensual PvP hit really applies status.
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob rat=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)mob;
                    rat.destroyWithoutRewards();CoopFirstShopSmoke.moveFixture(r,peer,target);r.party.refreshVision();
                    fire(r,h,m,peer.pos,false);
                    vote(r,seat,Kind.FRIENDLY_FIRE_ON);vote(r,1-seat,Kind.FRIENDLY_FIRE_ON);
                    Buff.affect(h,LuckyCoin.LuckyStrikeTracker.class,10f);fire(r,h,m,peer.pos,true);
                    Buff friendly=resulting(name,h,peer);check(friendly!=null&&((Char.DeathAttribution)friendly).responsibleChar(peer)==h,"consensual native status and owner");
                    vote(r,1-seat,Kind.FRIENDLY_FIRE_OFF);int protectedHp=peer.HP;long taken=r.party.combatStats().run(1-seat).taken;
                    for(int i=0;i<4;i++)waitTurn(r,h);
                    check(peer.HP>=protectedHp&&r.party.combatStats().run(1-seat).taken==taken&&!r.party.inputs().friendlyFire(),"revoked consent suppresses actual scheduled friendly DOT (native HP regen allowed): "+peer.HP+" vs "+protectedHp);
                }
                check(Dungeon.hero==r.party.heroes()[0],"unchanged global player");
                System.out.println("PASS visible native missile "+name+" seat="+seat+" actual="+actual+" native proc, private unknown level, owner custody"+(dot(name)?", delayed owner/FF revoke":""));
            }
        }
    }
}
