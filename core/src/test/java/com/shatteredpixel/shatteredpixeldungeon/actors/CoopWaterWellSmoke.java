package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Sacrificial;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.AntiEntropy;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MailArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.WaterOfHealth;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.WaterOfAwareness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;

/** Controlled local geometry; actual original well Blob, physical item and actor scheduler. */
public final class CoopWaterWellSmoke {
    public static int fixture(CoopGeneratedRun r,int seat){
        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
        CoopTransitionSmoke.clearThreats(r);
        int c=CoopWandAreaSmoke.blastCenter(r);
        CoopFirstShopSmoke.moveFixture(r,h,c-1);
        CoopFirstShopSmoke.moveFixture(r,peer,c+r.floor.width());
        // Diagnostic owner-specific native capacity, not a class gate bypass in production.
        h.talents.get(0).put(Talent.MILITARY_WATERSKIN,1);
        Waterskin skin=CoopHuntressSmoke.WaterskinSmoke.skin(h);
        skin.volume=3;CoopHuntressSmoke.WaterskinSmoke.skin(peer).volume=7;
        check(skin.capacityFor(h)==35&&CoopHuntressSmoke.WaterskinSmoke.skin(peer).capacityFor(peer)==20,"distinct native owner capacities");
        h.quickSlots().setSlot(5,skin);
        Level.set(c,Terrain.WELL);GameScene.add(Blob.seed(c,1,WaterOfHealth.class));
        Level.set(c+1,Terrain.WELL);GameScene.add(Blob.seed(c+1,1,WaterOfAwareness.class));
        r.party.refreshVision();r.driver.journal().snapshot(seat);
        return c;
    }
    private static void throwSkin(CoopGeneratedRun r,int seat,int c){
        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
        Waterskin skin=CoopHuntressSmoke.WaterskinSmoke.skin(h);
        int id=handle(r,h,skin);boolean offered=false;
        for(CoopWorldJournal.InventoryItem row:r.driver.journal().snapshot(seat).inventory)
            if(row.handle==id)offered=row.throwItemAllowed&&!row.dropAllowed;
        check(offered,"private refill throw capability without generic drop");
        CoopEquipmentSmoke.act(r,peer,Kind.THROW_ITEM,id,c,false);
        CoopEquipmentSmoke.act(r,h,Kind.THROW_ITEM,id,c-r.floor.width(),false);
        CoopEquipmentSmoke.act(r,h,Kind.THROW_ITEM,id,c+1,false);
        check(skin.volume==3&&Blob.volumeAt(c,WaterOfHealth.class)==1,"invalid target or owner cannot consume well");
        CoopConsumableSmoke.waitDue(r,h);
        float start=Actor.absoluteTime()+h.cooldown(),otherTime=Actor.absoluteTime()+peer.cooldown();
        int hp=h.HP,otherHP=peer.HP;
        CoopEquipmentSmoke.act(r,h,Kind.THROW_ITEM,id,c,true);
        check(r.floor.map[c]==Terrain.EMPTY_WELL&&Blob.volumeAt(c,WaterOfHealth.class)==0
                &&Blob.volumeAt(c+1,WaterOfAwareness.class)==1,"actual one physical Health well consumed, awareness untouched");
        Heap dropped=r.floor.heaps.get(c);
        check(dropped!=null&&dropped.peek()==skin&&skin.volume==35&&r.party.ownerOf(skin)==null
                &&h.belongings.getItem(Waterskin.class)==null&&CoopHuntressSmoke.WaterskinSmoke.skin(peer).volume==7,
                "physical personal skin filled using owner capacity, no duplicate or teammate refill");
        check(h.HP==hp&&peer.HP==otherHP&&Math.abs(Actor.absoluteTime()+h.cooldown()-start-skin.castDelay(h,c))<.001f
                &&Math.abs(Actor.absoluteTime()+peer.cooldown()-otherTime)<.001f,"native throw delay, no hero heal, no peer clock advance");
    }
    private static void recover(CoopGeneratedRun r,int seat,int c){
        Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
        Heap heap=r.floor.heaps.get(c);
        check(heap!=null&&heap.peek() instanceof Waterskin,"physical restored waterskin");
        Waterskin skin=(Waterskin)heap.peek();
        check(skin.volume==35&&h.belongings.getItem(Waterskin.class)==null&&r.floor.map[c]==Terrain.EMPTY_WELL,
                "checkpoint retains filled physical item and consumed well");
        CoopFirstShopSmoke.moveFixture(r,peer,c);
        int id=-1;for(CoopWorldJournal.HeapView v:r.driver.journal().snapshot(1-seat).visibleHeaps)
            if(v.cell==c){id=v.itemHandle;check(v.pickupSlotMask==(1<<seat),"only original owner may recover");}
        check(id>0,"real ground handle");
        CoopEquipmentSmoke.act(r,peer,Kind.PICKUP_ITEM,id,0,false);
        check(r.floor.heaps.get(c).peek()==skin&&CoopHuntressSmoke.WaterskinSmoke.skin(peer).volume==7,"peer cannot steal or erase unique ground skin");
        CoopFirstShopSmoke.moveFixture(r,peer,c+r.floor.width());
        CoopFirstShopSmoke.moveFixture(r,h,c);
        CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,id,0,true);
        check(CoopHuntressSmoke.WaterskinSmoke.skin(h)==skin&&skin.volume==35&&r.floor.heaps.get(c)==null,
                "owner recovers original physical filled skin");
        check(CoopHuntressSmoke.WaterskinSmoke.skin(peer).volume==7,"peer retains original independent water");
        check(!skin.coopGroundThrowAllowed(h),"full skin cannot waste well");
    }
    public static void main(String[] args)throws Exception{
        int seat=Integer.parseInt(args[0]);String mode=args[1];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-well-"),"0.3.2fix1",1006);
        if("read".equals(mode)){
            try(CoopRoomStore s=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(s.read())){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                int c=-1;for(Heap h:r.floor.heaps.valueList())if(h.peek() instanceof Waterskin)c=h.pos;
                check(c>=0,"restore real physical well item");recover(r,seat,c);
            }
        }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
            int c=fixture(r,seat);throwSkin(r,seat,c);
            if("write".equals(mode))try(CoopRoomStore s=new CoopRoomStore(Paths.get(args[2]))){s.write(r.checkpoint());}
            else recover(r,seat,c);
        }
        System.out.println("PASS actual native Health well, personal capacity, physical custody/owner recovery "+seat+" "+mode);
    }

    /** Actual ordinary native gear, water, ground custody, persistent recovery. */
    public static final class GearWellSmoke {
        public static Item gear(String kind,boolean curse){
            Item i;
            if("armor".equals(kind)){
                i=new MailArmor();if(curse)((Armor)i).inscribe(new AntiEntropy());
            }else if("ring".equals(kind))i=new RingOfHaste();
            else if("wand".equals(kind))i=new WandOfMagicMissile();
            else {
                i=new Shortsword();if(curse)((Weapon)i).enchant(new Sacrificial());
            }
            i.level(2);i.levelKnown=false;i.cursedKnown=false;i.cursed=curse;return i;
        }
        public static Item owned(Hero h,String kind,boolean curse){
            for(Item i:h.belongings)if(!i.isEquipped(h)&&i.level()==2&&i.cursed==curse&&
                    ("armor".equals(kind)?i instanceof MailArmor:
                    "ring".equals(kind)?i instanceof RingOfHaste:
                    "wand".equals(kind)?i instanceof WandOfMagicMissile:i instanceof Shortsword))return i;
            return null;
        }
        public static int fixture(CoopGeneratedRun r,int seat,String kind){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            CoopTransitionSmoke.clearThreats(r);int c=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,h,c-1);CoopFirstShopSmoke.moveFixture(r,p,c+r.floor.width());
            Item a=gear(kind,false),b=gear(kind,true),other=gear(kind,false);
            other.level(3);
            check(a.collect(h.belongings.backpack)&&b.collect(h.belongings.backpack)&&other.collect(p.belongings.backpack),"actual three independent gear items");
            Level.set(c,Terrain.WELL);GameScene.add(Blob.seed(c,1,WaterOfAwareness.class));
            Level.set(c+1,Terrain.WELL);GameScene.add(Blob.seed(c+1,1,WaterOfHealth.class));
            r.party.refreshVision();return c;
        }
        static void selectThrow(CoopGeneratedRun r,int seat,String kind,int c){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            Item a=owned(h,kind,false),b=owned(h,kind,true);
            check(a!=null&&b!=null&&!a.isIdentified()&&a.coopGroundThrowAllowed(h),"actual item offered for well");
            int id=handle(r,h,a);
            CoopEquipmentSmoke.act(r,p,Kind.THROW_ITEM,id,c,false);
            CoopEquipmentSmoke.act(r,h,Kind.THROW_ITEM,id,c-r.floor.width(),false);
            check(!a.isIdentified()&&Blob.volumeAt(c,WaterOfAwareness.class)==1,"wrong owner and non-well cannot identify");
            CoopConsumableSmoke.waitDue(r,h);
            float before=Actor.absoluteTime()+h.cooldown(),peer=Actor.absoluteTime()+p.cooldown();
            CoopEquipmentSmoke.act(r,h,Kind.THROW_ITEM,handle(r,h,a),c,true);
            check(a.isIdentified()&&a.level()==2&&r.floor.heaps.get(c).peek()==a&&r.party.ownerOf(a)==null
                    &&Blob.volumeAt(c,WaterOfAwareness.class)==0&&r.floor.map[c]==Terrain.EMPTY_WELL,"native identification and same actual ground item");
            check(Actor.absoluteTime()+h.cooldown()>before&&Math.abs(Actor.absoluteTime()+p.cooldown()-peer)<.001f,"native throw time only own actor");
            CoopEquipmentSmoke.act(r,p,Kind.CELL,c,0,true);
            int ground=-1;for(CoopWorldJournal.HeapView row:r.driver.journal().snapshot(1-seat).visibleHeaps)
                if(row.cell==c){ground=row.itemHandle;check(row.pickupSlotMask==3,"ordinary shared pickup");}
            check(ground>0,"actual visible physical heap handle");
            CoopEquipmentSmoke.act(r,p,Kind.PICKUP_ITEM,ground,0,true);
            check(r.party.ownerOf(a)==p&&p.belongings.backpack.contains(a),"actual peer recovered identified gear");
            CoopEquipmentSmoke.act(r,p,Kind.CELL,c+r.floor.width(),0,true);
            CoopEquipmentSmoke.act(r,h,Kind.THROW_ITEM,handle(r,h,b),c+1,true);
            check(!b.cursed&&b.cursedKnown&&b.level()==2&&r.floor.heaps.get(c+1).peek()==b
                    &&Blob.volumeAt(c+1,WaterOfHealth.class)==0&&r.floor.map[c+1]==Terrain.EMPTY_WELL,"native uncurse actual same physical object");
            if(b instanceof Weapon)check(!((Weapon)b).hasCurseEnchant(),"weapon curse enchant cleared");
            if(b instanceof Armor)check(!((Armor)b).hasCurseGlyph(),"armor curse glyph cleared");
            for(Item i:p.belongings)if(i.level()==3)check(!i.levelKnown,"peer personal item level remains unknown");
        }
        private static void challenge(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat];int c=fixture(r,seat,"sword");
            Waterskin skin=CoopHuntressSmoke.WaterskinSmoke.skin(h);skin.volume=3;
            com.shatteredpixel.shatteredpixeldungeon.items.Ankh ankh=new com.shatteredpixel.shatteredpixeldungeon.items.Ankh();
            check(ankh.collect(h.belongings.backpack),"actual ankh");
            com.shatteredpixel.shatteredpixeldungeon.Dungeon.challenges|=com.shatteredpixel.shatteredpixeldungeon.Challenges.NO_HEALING|com.shatteredpixel.shatteredpixeldungeon.Challenges.HARSH_ENVIRONMENT;
            CoopEquipmentSmoke.act(r,h,Kind.THROW_ITEM,handle(r,h,skin),c+1,false);
            CoopEquipmentSmoke.act(r,h,Kind.THROW_ITEM,handle(r,h,ankh),c+1,false);
            check(Blob.volumeAt(c+1,WaterOfHealth.class)==1&&skin.volume==3&&!ankh.isBlessed(),"dual challenge denies fill and bless");
            Item b=owned(h,"sword",true);CoopEquipmentSmoke.act(r,h,Kind.THROW_ITEM,handle(r,h,b),c+1,true);
            check(!b.cursed&&Blob.volumeAt(c+1,WaterOfHealth.class)==0,"dual challenge permits original uncurse");
        }
        private static void stand(CoopGeneratedRun r,int seat){
            Hero h=r.party.heroes()[seat],p=r.party.heroes()[1-seat];
            CoopTransitionSmoke.clearThreats(r);int c=CoopWandAreaSmoke.blastCenter(r);
            CoopFirstShopSmoke.moveFixture(r,h,c-1);
            CoopFirstShopSmoke.moveFixture(r,p,c+r.floor.width());
            Item own=h.belongings.weapon(),other=p.belongings.weapon();
            own.levelKnown=false;own.cursedKnown=false;other.levelKnown=false;other.cursedKnown=false;
            int secret=c-r.floor.width();Level.set(secret,Terrain.SECRET_DOOR);
            Level.set(c,Terrain.WELL);GameScene.add(Blob.seed(c,1,WaterOfAwareness.class));
            Level.set(c+1,Terrain.WELL);GameScene.add(Blob.seed(c+1,1,WaterOfHealth.class));
            r.party.refreshVision();
            CoopEquipmentSmoke.act(r,h,Kind.CELL,c,0,true);
            check(own.isIdentified()&&!other.levelKnown&&r.floor.map[secret]==Terrain.DOOR&&
                    r.floor.map[c]==Terrain.EMPTY_WELL&&Blob.volumeAt(c,WaterOfAwareness.class)==0
                    &&h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Awareness.class)!=null
                    &&p.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Awareness.class)==null,
                    "actual awareness well owner observation and shared secret discovery");
            h.HP=1;p.HP=3;own.cursed=true;other.cursed=true;
            CoopEquipmentSmoke.act(r,h,Kind.CELL,c+1,0,true);
            check(h.HP==h.HT&&p.HP==3&&!own.cursed&&other.cursed&&r.floor.map[c+1]==Terrain.EMPTY_WELL,
                    "actual health well affects only native stepper");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);String kind=args[1],phase=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-gearwell-"),"0.3.2fix1",1006);
            if("read".equals(phase)){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                    for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    Hero h=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
                    Item a=owned(peer,kind,false);check(a!=null&&a.isIdentified(),"physical identified item preserved in correct seat");
                    int c=-1;
                    for(Heap heap:r.floor.heaps.valueList())if(heap.type==Heap.Type.HEAP&&heap.peek()!=null&&heap.peek().level()==2&&!heap.peek().cursed&&heap.peek().cursedKnown&&r.floor.map[heap.pos]==Terrain.EMPTY_WELL)c=heap.pos;
                    check(c>=0,"original uncursed well ground object preserved");
                    Item b=r.floor.heaps.get(c).peek();
                    CoopFirstShopSmoke.moveFixture(r,h,c);
                    int id=-1;for(CoopWorldJournal.HeapView row:r.driver.journal().snapshot(seat).visibleHeaps)if(row.cell==c)id=row.itemHandle;
                    check(id>0,"restored physical object handle");
                    CoopEquipmentSmoke.act(r,h,Kind.PICKUP_ITEM,id,0,true);
                    check(r.party.ownerOf(b)==h&&!b.cursed&&b.level()==2,"recovered original native object after fresh process");
                }
            }else try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.HUNTRESS,HeroClass.HUNTRESS)){
                if("stand".equals(phase))stand(r,seat);
                else if("challenge".equals(phase))challenge(r,seat);
                else {int c=fixture(r,seat,kind);selectThrow(r,seat,kind,c);}
                if("write".equals(phase))try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(r.checkpoint());}
            }
            System.out.println("PASS native real gear awareness/health well physical ownership seat="+seat+" "+kind+" "+phase);
        }
    }
}
