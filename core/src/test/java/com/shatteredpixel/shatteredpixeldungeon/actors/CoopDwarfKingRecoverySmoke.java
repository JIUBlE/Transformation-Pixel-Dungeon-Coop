package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MailArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ScaleArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Obfuscation;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.Endure;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.Shockwave;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.HeroicLeap;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ConeAOE;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.mage.ElementalBlast;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.function.BooleanSupplier;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopFirstShopSmoke.*;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.next;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopTenguSmoke.countAsh;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopDM300Smoke.event;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;

/** Native original D20 actor/phase/transfer regression. Damage and placement
 * fixtures are intentional, not a full human playthrough. */
public final class CoopDwarfKingRecoverySmoke {
    public static long seed(){return CoopHuntressBossSmoke.seed();}
    static DwarfKing boss(CoopGeneratedRun r){
        for(Mob mob:r.floor.mobs)if(mob instanceof DwarfKing)return (DwarfKing)mob;
        throw new AssertionError("missing actual Dwarf King");
    }
    static ArrayList<Mob> subjects(CoopGeneratedRun r){
        ArrayList<Mob> list=new ArrayList<>();
        for(Mob m:r.floor.mobs)if(m instanceof DwarfKing.DKGhoul||m instanceof DwarfKing.DKMonk
                ||m instanceof DwarfKing.DKWarlock||m instanceof DwarfKing.DKGolem)list.add(m);
        return list;
    }
    static CityBossLevel floor(CoopGeneratedRun r){return (CityBossLevel)r.floor;}
    static int gate(CoopGeneratedRun r){
        for(int cell=r.floor.length()-r.floor.width()-1;cell>=r.floor.width();cell--)
            if(r.floor.passable[cell]&&!floor(r).coopArenaCell(cell)&&floor(r).coopArenaCell(cell-r.floor.width())
                    &&r.floor.passable[cell-r.floor.width()]&&!r.floor.pit[cell])return cell;
        throw new AssertionError("native bottom gate");
    }
    static int inside(CoopGeneratedRun r){return gate(r)-r.floor.width();}
    public static void prepare(CoopGeneratedRun r,int challenge){
        CoopHuntressBossSmoke.prepare(r,0);
        CoopHuntressBossSmoke.enter(r);CoopHuntressBossSmoke.aim(r);CoopHuntressBossSmoke.fire(r);
        CoopHuntressBossSmoke.warden(r);CoopHuntressBossSmoke.mark(r);CoopHuntressBossSmoke.claim(r);
        CoopHuntressBossSmoke.teleport(r);CoopHuntressBossSmoke.finish(r,false);
        for(int depth=16;depth<20;depth++){
            check(Dungeon.depth==depth,"native generated depth");
            CoopTransitionSmoke.clearThreats(r);if(depth==19)Dungeon.challenges|=challenge;descend(r);
        }
        check(Dungeon.depth==20&&r.floor instanceof CityBossLevel&&!r.floor.locked,"native actual D20");
        for(Hero h:r.party.heroes())h.HP=h.HT=2000;
    }
    public static int prepareNetwork(CoopGeneratedRun r){
        prepare(r,0);
        Hero[] h=r.party.heroes();
        int trigger=inside(r);
        int side=-1;
        for(int t:new int[]{trigger-1,trigger+1,trigger-r.floor.width()})
            if(floor(r).coopArenaCell(t)&&r.floor.passable[t]&&Actor.findChar(t)==null){side=t;break;}
        check(side>=0,"arena side for network fixture");moveFixture(r,h[0],side);
        check(floor(r).coopArenaCell(h[0].pos),"first seat arena fixture");
        moveFixture(r,h[1],gate(r));
        return trigger;
    }
    public static void prepareWarningForNetwork(CoopGeneratedRun r){
        prepare(r,0);enter(r);DwarfKing b=boss(r);phase2(r,b,false);
        int warning=b.coopSummoningCells()[0];
        Hero h=r.party.heroes()[1];
        // Place a threatened seat near an existing native summon warning.
        // Do not alter the warning, boss phase, or actor clock.
        if(Actor.findChar(warning)==null&&r.floor.passable[warning])moveFixture(r,h,warning);
        check(r.driver.journal().snapshot(1).renderFov()[warning],"network warning in personal view");
    }
    static void enter(CoopGeneratedRun r){
        Hero[] h=r.party.heroes();int trigger=inside(r),gate=gate(r);
        moveFixture(r,h[0],r.floor.entrance());moveFixture(r,h[1],gate);
        act(r,h[1],Kind.CELL,trigger);
        check(!r.floor.locked&&h[1].pos==trigger,"one seat cannot close the boss gate");
        int side=-1;
        for(int t:new int[]{trigger-1,trigger+1,trigger-r.floor.width()})
            if(floor(r).coopArenaCell(t)&&r.floor.passable[t]&&Actor.findChar(t)==null){side=t;break;}
        check(side>=0,"second arena placement");moveFixture(r,h[0],side);
        act(r,h[1],Kind.CELL,gate);act(r,h[1],Kind.CELL,trigger);
        DwarfKing b=boss(r);
        check(r.floor.locked&&Actor.findById(b.id())==b&&r.party.bothActive(),"two seats seal native boss");
        for(Hero member:h)check(member.buff(LockedFloor.class)!=null,"both lock timers");
        hud(r,b);
    }
    static void waitFor(CoopGeneratedRun r,BooleanSupplier condition,String name){
        for(int i=0;!condition.getAsBoolean();i++){check(i<3000,name);next(r);}
    }
    static void hud(CoopGeneratedRun r,DwarfKing b){
        for(int slot=0;slot<2;slot++){
            CoopWorldJournal.Frame f=r.driver.journal().snapshot(slot);
            JsonValue json=new JsonReader().parse(CoopNativeProtocol.frame(f,true,r.party.inputs().lastSequence(slot)));
            if(r.party.hardcore()&&!f.renderFov()[b.pos]){
                check(f.boss==null&&json.get("boss").isNull(),"hardcore hidden native king HUD stays private");
            }else{
                check(f.boss!=null&&f.boss.kingPhase==b.coopPhase()&&f.boss.kingShield==b.shielding()
                    &&f.boss.kingDeferred==b.coopDeferredDamage(),"native same king HUD");
                check(json.get("boss").getInt("kingPhase")==b.coopPhase(),"wire native phase");
            }
            boolean[] fov=f.renderFov();int[] hazards=f.hazards();
            for(int cell:b.coopSummoningCells()){
                boolean shown=false;for(int i=0;i<hazards.length;i+=2)if(hazards[i]==cell&&(hazards[i+1]&65536)!=0)shown=true;
                check(shown==fov[cell],"personal summoning warning filtering");
            }
        }
    }
    static void phase2(CoopGeneratedRun r,DwarfKing b,boolean harsh){
        Hero h=r.party.heroes()[1];
        waitFor(r,()->b.coopSummoningCells().length>0,"actual phase1 summon warning");hud(r,b);
        waitFor(r,()->!subjects(r).isEmpty(),"actual phase1 native subject");
        int hp=b.HP;
        event(r,()->b.damage(10000,h,DamageTag.PHYSICAL));
        if(harsh){
            check(b.HP==hp&&b.coopDeferredDamage()>0,"harsh phase1 native deferred");
            waitFor(r,()->b.coopPhase()==2,"harsh threshold");
        }
        check(b.coopPhase()==2&&b.shielding()==b.HT&&b.HP==(Dungeon.isChallenged(Challenges.STRONGER_BOSSES)?100:50),"native health threshold and barrier");
        int shield=b.shielding();event(r,()->b.damage(10000,h,DamageTag.PHYSICAL));
        check(b.shielding()==shield&&b.coopPhase()==2,"ordinary attacks cannot destroy barrier");
        waitFor(r,()->b.coopSummoningCells().length>0,"phase2 native wave warning");hud(r,b);
    }
    static void phase3(CoopGeneratedRun r,DwarfKing b){
        for(int i=0;b.coopPhase()==2;i++){
            check(i<3000,"native shield waves");
            ArrayList<Mob> active=subjects(r);
            if(active.isEmpty()){next(r);continue;}
            Mob m=active.get(0);
            check(Actor.findById(m.id())==m,"registered native subject");
            Hero attacker=r.party.heroes()[i%2];event(r,()->m.damage(10000,attacker,DamageTag.PHYSICAL));
        }
        check(b.coopPhase()==3&&b.shielding()==0,"native third phase, barrier depleted");hud(r,b);
    }
    static void deferred(CoopGeneratedRun r,DwarfKing b){
        int before=b.HP,old=b.coopDeferredDamage();
        event(r,()->{
            b.damage(300,r.party.heroes()[0],DamageTag.PHYSICAL);
            b.damage(400,r.party.heroes()[1],DamageTag.PHYSICAL);
        });
        check(b.HP==before&&b.coopDeferredDamage()==old+700,"one native boss deferred pool");
        hud(r,b);
    }
    static void clearBoss(CoopGeneratedRun r,DwarfKing b){
        if(b.coopPhase()==2)phase3(r,b);
        if(b.coopPhase()==3&&b.isAlive()&&b.coopDeferredDamage()==0)deferred(r,b);
        waitFor(r,()->!r.floor.mobs.contains(b),"real native dwarf death");
        check(!r.floor.locked&&countAsh(r)==1&&Actor.findById(b.id())==null,"one boss ash and native exit");
        for(Hero h:r.party.heroes())check(h.buff(LockedFloor.class)==null,"both heroes unlocked");
        b.die(r.party.heroes()[1]);check(countAsh(r)==1,"duplicate death no extra ash");
    }
    static void finish(CoopGeneratedRun r,DwarfKing b){
        clearBoss(r,b);
        CoopTransitionSmoke.clearThreats(r);descend(r);
        check(Dungeon.depth==21,"real reciprocal D21 stair");
        System.out.println("PASS native Dwarf King death, wave shield, one ash, D21 (fixture-assisted)");
    }
    static void toD24(CoopGeneratedRun r){
        for(int depth=21;depth<24;depth++){
            check(Dungeon.depth==depth,"native deeper floor");CoopTransitionSmoke.clearThreats(r);descend(r);
        }
        check(Dungeon.depth==24,"native D24 after actual D20 battle");
    }
    static void save(CoopGeneratedRun r,String path)throws Exception{
        try(CoopRoomStore store=new CoopRoomStore(Paths.get(path))){store.write(r.checkpoint());}
    }
    static void armorProjection(CoopGeneratedRun r){
        for(int seat=0;seat<2;seat++){
            CoopWorldJournal.Frame f=r.driver.journal().snapshot(seat);
            JsonValue wire=new JsonReader().parse(CoopNativeProtocol.frame(f,true,r.party.inputs().lastSequence(seat)));
            CoopNativeClient.validateFrame(wire,seat);
            check(f.crownUnlocked==r.party.crownUnlocked()&&f.armorAbility==r.party.armorAbilityIndex(r.party.heroes()[seat]),"own armor projection");
        }
    }
    static int inventoryId(CoopGeneratedRun r,Hero h,Item item){return CoopItemTransferSmoke.handle(r,h,item);}
    static void transferArmor(CoopGeneratedRun r){
        Hero[] heroes=r.party.heroes();
        Armor[] sources={new MailArmor(),new ScaleArmor()};
        int[] ids=new int[2];
        for(int seat=0;seat<2;seat++){
            Hero h=heroes[seat];
            Armor source=sources[seat];
            source.level(2+seat);source.inscribe(new Obfuscation());source.glyphHardened=true;
            source.levelKnown=source.cursedKnown=true;
            check(source.collect(h.belongings.backpack),"own armor source");
            ScrollOfUpgrade scroll=new ScrollOfUpgrade();scroll.identify();scroll.quantity(2);
            check(scroll.collect(h.belongings.backpack),"native upgrade stack");
            scroll=h.belongings.getItem(ScrollOfUpgrade.class);
            int countBefore=CoopItemTransferSmoke.count(h,ScrollOfUpgrade.class);
            int before=h.belongings.armor.trueLevel();
            CoopEquipmentSmoke.act(r,h,Kind.READ_TARGET_SCROLL,inventoryId(r,h,scroll),inventoryId(r,h,h.belongings.armor),true);
            check(h.belongings.armor.trueLevel()==before+1,"original awake armor remains upgrade target");
            CoopEquipmentSmoke.act(r,h,Kind.READ_TARGET_SCROLL,inventoryId(r,h,scroll),inventoryId(r,h,source),true);
            check(source.upgradeScrollUses==1&&CoopItemTransferSmoke.count(h,ScrollOfUpgrade.class)==countBefore-2,"native source receives exactly one upgrade credit");
            check(r.party.canTransferClassArmor(h,source)&&!r.party.canTransferClassArmor(h,h.belongings.armor),"only owned backpack base is eligible");
            ids[seat]=inventoryId(r,h,source);
        }
        for(int seat=0;seat<2;seat++){
            Hero h=heroes[seat],mate=heroes[1-seat];
            Armor source=sources[seat];
            ClassArmor current=(ClassArmor)h.belongings.armor,other=(ClassArmor)mate.belongings.armor;
            BrokenSeal seal=current.checkSeal();
            int sourceLevel=source.trueLevel(),sourceTier=source.tier,sourceCredit=source.upgradeScrollUses;
            int expectedLevel=sourceLevel+(seal!=null&&seal.level()>0?1:0);
            int oldId=inventoryId(r,h,current);
            Object glyph=source.glyph,ability=h.armorAbility;
            ClassArmor.Charger charger=h.buff(ClassArmor.Charger.class);
            check(charger!=null,"exact actual charge actor before transfer");
            CoopWorldJournal.Frame view=r.driver.journal().snapshot(seat);
            boolean projected=false;
            for(CoopWorldJournal.InventoryItem row:view.inventory)if(row.handle==ids[seat])projected=row.classArmorTransferAllowed;
            check(projected,"owner's private transfer projection");
            for(CoopWorldJournal.InventoryItem row:r.driver.journal().snapshot(1-seat).inventory)check(row.handle!=ids[seat],"no foreign target handle");
            CoopEquipmentSmoke.act(r,mate,Kind.TRANSFER_CLASS_ARMOR,ids[seat],inventoryId(r,mate,other),false);
            CoopEquipmentSmoke.act(r,h,Kind.TRANSFER_CLASS_ARMOR,oldId,oldId,false);
            CoopEquipmentSmoke.act(r,h,Kind.TRANSFER_CLASS_ARMOR,ids[seat],inventoryId(r,mate,other),false);
            CoopConsumableSmoke.waitDue(r,h);
            float charge=current.charge,otherCharge=other.charge;
            int otherTier=other.tier,otherLevel=other.trueLevel(),otherCredit=other.upgradeScrollUses;
            CoopEquipmentSmoke.act(r,h,Kind.TRANSFER_CLASS_ARMOR,ids[seat],oldId,true);
            check(h.belongings.armor==current&&!h.belongings.contains(source)&&current.trueLevel()==expectedLevel
                    &&current.tier==sourceTier&&current.upgradeScrollUses==sourceCredit
                    &&current.checkSeal()==seal&&current.glyph==glyph&&current.glyphHardened==source.glyphHardened
                    &&h.armorAbility==ability&&current.charge==charge&&h.buff(ClassArmor.Charger.class)==charger,
                    "native transfer consumes one source, replaces base investment, preserves charge and seal");
            if(seal!=null)check(h.buff(BrokenSeal.WarriorShield.class)!=null&&seal.level()==1
                    &&seal.upgradeScrollUses==1&&h.buff(BrokenSeal.WarriorShield.class).maxShield()>0,"single upgraded native seal and shield survive");
            check(mate.belongings.armor==other&&other.charge==otherCharge&&other.tier==otherTier
                    &&other.trueLevel()==otherLevel&&other.upgradeScrollUses==otherCredit,"partner armor and investment unchanged");
            check(r.driver.recovery(seat)!=null&&r.driver.recovery(seat).kind==Kind.TRANSFER_CLASS_ARMOR,"native personal transfer recovery");
            check(inventoryId(r,h,current)!=oldId,"destination handle invalidated after transformation");
            CoopEquipmentSmoke.act(r,h,Kind.TRANSFER_CLASS_ARMOR,ids[seat],oldId,false);
            armorProjection(r);
        }
        System.out.println("PASS native crown armor transfer, exact scroll credit and owner charge actor, private handles");
    }
    static void unlockCrown(CoopGeneratedRun r){unlockCrown(r,3);}
    static void unlockCrown(CoopGeneratedRun r,int warriorChoice){
        Hero[] heroes=r.party.heroes();int w=heroes[0].heroClass==HeroClass.WARRIOR?0:1,m=1-w;Hero warrior=heroes[w],mage=heroes[m];
        int cell=findDrop(r,KingsCrown.class);
        CoopEquipmentSmoke.act(r,mage,Kind.CHOOSE_ARMOR_ABILITY,1,0,false);
        moveFixture(r,mage,cell);
        int handle=-1;
        for(CoopWorldJournal.HeapView row:r.driver.journal().snapshot(m).visibleHeaps)
            if(row.cell==cell){handle=row.itemHandle;check(row.pickupSlotMask==3,"shared crown eligible");}
        check(handle>0,"physical crown projected");
        CoopEquipmentSmoke.act(r,mage,Kind.PICKUP_ITEM,handle,0,true);
        check(r.party.crownUnlocked(),"single physical crown unlock");
        for(Heap heap:r.floor.heaps.valueList())for(Item item:heap.items)check(item.getClass()!=KingsCrown.class,"no duplicate crown");
        CoopEquipmentSmoke.act(r,mage,Kind.PICKUP_ITEM,handle,0,false);
        armorProjection(r);
        for(int slot=0;slot<2;slot++){
            Hero h=heroes[slot],mate=heroes[1-slot];
            int desired=h.heroClass==HeroClass.WARRIOR?warriorChoice:1;
            Armor before=h.belongings.armor;
            check(before!=null,"worn armor");
            Armor mateArmor=mate.belongings.armor;
            int level=before.trueLevel(),tier=before.tier;
            Object seal=before.checkSeal(),glyph=before.glyph;
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_ARMOR_ABILITY,h.heroClass==HeroClass.WARRIOR?4:2,0,false);
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_ARMOR_ABILITY,desired,0,true);
            check(h.belongings.armor instanceof ClassArmor&&h.belongings.armor!=before
                    &&h.belongings.armor.trueLevel()==level&&h.belongings.armor.tier==tier
                    &&h.belongings.armor.checkSeal()==seal&&h.belongings.armor.glyph==glyph
                    &&mate.belongings.armor==mateArmor,"native one armor evolution preserves equipment and partner");
            check(r.party.armorAbilityIndex(h)==desired&&h.buffs(ClassArmor.Charger.class).size()==1,"exact owner charge actor");
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_ARMOR_ABILITY,desired,0,false);
        }
        check((warriorChoice==1?warrior.armorAbility instanceof HeroicLeap:warriorChoice==2?warrior.armorAbility instanceof Shockwave:warrior.armorAbility instanceof Endure)&&mage.armorAbility instanceof ElementalBlast,"independent native choices");
        armorProjection(r);
    }
    static int leapFixture(CoopGeneratedRun r){
        unlockCrown(r,1);CoopTransitionSmoke.clearThreats(r);
        Hero[] heroes=r.party.heroes();int w=heroes[0].heroClass==HeroClass.WARRIOR?0:1;
        Hero warrior=heroes[w],mage=heroes[1-w];
        // Controlled late-game level/charge, but real point allocation and actual action scheduler.
        warrior.lvl=30;
        for(Talent talent:new Talent[]{Talent.BODY_SLAM,Talent.IMPACT_WAVE,Talent.DOUBLE_JUMP}){
            int rank=talent==Talent.IMPACT_WAVE?4:talent==Talent.BODY_SLAM?2:1;
            for(int i=0;i<rank;i++)CoopEquipmentSmoke.act(r,warrior,Kind.UPGRADE_TALENT,talent.ordinal()+1,i,true);
            check(warrior.pointsInTalent(talent)==rank&&mage.pointsInTalent(talent)==0,"native owner leap talent allocation");
        }
        ((ClassArmor)warrior.belongings.armor).charge=100;
        int width=r.floor.width();
        for(int cell=width;cell<r.floor.length()-6*width;cell++){
            if(cell%width>=width-5)continue;
            int[] footprint={cell,cell+1,cell+2,cell+3,cell+4,cell+4+width,cell+4+2*width,
                    cell+4+3*width,cell+4+4*width,cell+4+5*width,cell+4+6*width};
            boolean clear=true;
            for(int c:footprint)if(!r.floor.insideMap(c)||!r.floor.passable[c]||r.floor.pit[c]||r.floor.solid[c]
                    ||r.floor.traps.get(c)!=null||r.floor.plants.get(c)!=null||Actor.findChar(c)!=null){clear=false;break;}
            if(!clear)continue;
            moveFixture(r,warrior,cell);moveFixture(r,mage,cell+1);
            for(int target:new int[]{cell+3,cell+4+width}){
                Rat rat=new Rat();rat.pos=target;rat.HP=rat.HT=500;rat.state=rat.PASSIVE;
                r.floor.mobs.add(rat);Actor.addDelayed(rat,20);
            }
            r.party.refreshVision();
            check(HeroicLeap.canAimForCoop(warrior,cell+4),"visible native leap across actors");
            return cell+4;
        }
        throw new AssertionError("native leap fixture available");
    }
    public static int prepareLeapNetwork(CoopGeneratedRun r){
        prepare(r,0);enter(r);DwarfKing b=boss(r);phase2(r,b,false);phase3(r,b);deferred(r,b);clearBoss(r,b);
        return leapFixture(r);
    }
    static void leap(CoopGeneratedRun r){
        int target=leapFixture(r);
        Hero[] heroes=r.party.heroes();int w=heroes[0].heroClass==HeroClass.WARRIOR?0:1;
        Hero warrior=heroes[w],mage=heroes[1-w];
        untilDue(r,warrior);
        int start=warrior.pos,mp=mage.HP,matePos=mage.pos;
        ClassArmor a=(ClassArmor)warrior.belongings.armor,other=(ClassArmor)mage.belongings.armor;
        float charge=a.charge,mateCharge=other.charge,cost=warrior.armorAbility.chargeUse(warrior);
        long dealt=r.party.combatStats().run(w).dealt;
        CoopEquipmentSmoke.act(r,warrior,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,false);
        CoopEquipmentSmoke.act(r,warrior,Kind.TARGET_ARMOR_ABILITY,start,0,false);
        CoopEquipmentSmoke.act(r,warrior,Kind.TARGET_ARMOR_ABILITY,matePos,0,false);
        int hidden=-1;for(int c=0;c<r.floor.length();c++)if(r.floor.insideMap(c)&&!warrior.fieldOfView[c]){hidden=c;break;}
        if(hidden>=0)CoopEquipmentSmoke.act(r,warrior,Kind.TARGET_ARMOR_ABILITY,hidden,0,false);
        r.floor.pit[target]=true; // fixture: prohibited one-seat floor transition
        CoopEquipmentSmoke.act(r,warrior,Kind.TARGET_ARMOR_ABILITY,target,0,false);
        r.floor.pit[target]=false;
        Buff.affect(warrior,Roots.class,2f);
        CoopEquipmentSmoke.act(r,warrior,Kind.TARGET_ARMOR_ABILITY,target,0,false);
        warrior.buff(Roots.class).detach();
        check(warrior.pos==start&&a.charge==charge,"illegal landings free");
        long rev=r.driver.journal().snapshot(w).revision;
        CoopEquipmentSmoke.act(r,warrior,Kind.TARGET_ARMOR_ABILITY,target,0,true);
        int injured=0,vulnerable=0;for(Mob m:r.floor.mobs)if(m instanceof Rat&&m.HP<500){injured++;if(m.buff(Vulnerable.class)!=null)vulnerable++;}
        check(warrior.pos==target&&mage.pos==matePos&&mage.HP==mp&&other.charge==mateCharge
                &&injured==2&&vulnerable==2&&r.party.combatStats().run(w).dealt>dealt
                &&Math.abs(a.charge-(charge-cost))<.001f,"leap, slam, impact, owner charge, partner safe");
        check(warrior.buff(HeroicLeap.DoubleJumpTracker.class)!=null&&mage.buff(HeroicLeap.DoubleJumpTracker.class)==null
                &&Math.abs(warrior.armorAbility.chargeUse(warrior)-cost*.84f)<.001f,"personal native double jump discount");
        check(r.driver.recovery(w)!=null&&r.driver.recovery(w).kind==Kind.TARGET_ARMOR_ABILITY,"native leap recovery");
        for(int seat=0;seat<2;seat++){
            boolean receipt=false;
            for(CoopWorldJournal.Frame f:r.driver.journal().after(seat,rev))if(f.event.kind==Kind.TARGET_ARMOR_ABILITY){
                check(f.event.from==start&&f.event.to==target&&f.event.targetId==-1,"one committed leap movement");
                for(int c:f.event.castTrace())check(f.renderFov()[c],"visible impact edges");
                int[] push=f.event.displacements();check(push.length>=3,"at least one visible actual native enemy push");
                for(int i=0;i<push.length;i+=3)check(f.renderFov()[push[i+1]]&&f.renderFov()[push[i+2]],"personal knockback motion");
                receipt=true;
            }
            check(receipt,"each viewer receives leap");
        }
        System.out.println("PASS native leap movement over partner/rat, two slams, owner-attributed pushes and vulnerability, discounted second jump, personal recovery");
    }
    static int shockwaveFixture(CoopGeneratedRun r){
        unlockCrown(r,2);CoopTransitionSmoke.clearThreats(r);
        Hero[] heroes=r.party.heroes();int w=heroes[0].heroClass==HeroClass.WARRIOR?0:1;
        Hero warrior=heroes[w],mage=heroes[1-w];
        int width=r.floor.width();
        for(int cell=width;cell<r.floor.length()-width;cell++){
            if(cell%width>=width-5)continue;
            int[] footprint={cell,cell+1,cell+3,cell+3+width,cell+4};
            boolean clear=true;
            for(int c:footprint)if(!r.floor.insideMap(c)||!r.floor.passable[c]||r.floor.pit[c]||Actor.findChar(c)!=null){clear=false;break;}
            if(!clear)continue;
            ConeAOE cone=new ConeAOE(new Ballistica(cell,cell+4,Ballistica.WONT_STOP),5,60,Ballistica.STOP_SOLID|Ballistica.STOP_TARGET);
            if(!cone.cells.contains(cell+1)||!cone.cells.contains(cell+3)||!cone.cells.contains(cell+3+width))continue;
            moveFixture(r,warrior,cell);moveFixture(r,mage,cell+1);
            for(int target:new int[]{cell+3,cell+3+width}){
                Rat rat=new Rat();rat.pos=target;rat.HP=rat.HT=500;rat.state=rat.PASSIVE;
                r.floor.mobs.add(rat);Actor.addDelayed(rat,20);
            }
            r.party.refreshVision();
            check(warrior.fieldOfView[cell+4],"visible shockwave direction");
            return cell+4;
        }
        throw new AssertionError("native cone fixture available");
    }
    public static int prepareShockwaveNetwork(CoopGeneratedRun r){
        prepare(r,0);enter(r);DwarfKing b=boss(r);phase2(r,b,false);phase3(r,b);deferred(r,b);clearBoss(r,b);
        return shockwaveFixture(r);
    }
    static void shockwave(CoopGeneratedRun r){
        int target=shockwaveFixture(r);
        Hero[] heroes=r.party.heroes();int w=heroes[0].heroClass==HeroClass.WARRIOR?0:1;
        Hero warrior=heroes[w],mage=heroes[1-w];
        untilDue(r,warrior);
        ClassArmor a=(ClassArmor)warrior.belongings.armor,other=(ClassArmor)mage.belongings.armor;
        float charge=a.charge,mateCharge=other.charge;
        int mp=mage.HP;long dealt=r.party.combatStats().run(w).dealt;
        check(r.driver.journal().snapshot(w).armorTargeting&&!r.driver.journal().snapshot(1-w).armorTargeting,"personal targeting mode");
        CoopEquipmentSmoke.act(r,warrior,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,false);
        CoopEquipmentSmoke.act(r,warrior,Kind.TARGET_ARMOR_ABILITY,warrior.pos,0,false);
        int hidden=-1;for(int c=0;c<r.floor.length();c++)if(r.floor.insideMap(c)&&!warrior.fieldOfView[c]){hidden=c;break;}
        if(hidden>=0)CoopEquipmentSmoke.act(r,warrior,Kind.TARGET_ARMOR_ABILITY,hidden,0,false);
        check(a.charge==charge,"invalid aim is free");
        long rev=r.driver.journal().snapshot(w).revision;
        CoopEquipmentSmoke.act(r,warrior,Kind.TARGET_ARMOR_ABILITY,target,0,true);
        int victims=0;for(Mob m:r.floor.mobs)if(m instanceof Rat&&m.HP<500&&m.buff(Cripple.class)!=null)victims++;
        check(victims==2&&Math.abs(a.charge-(charge-warrior.armorAbility.chargeUse(warrior)))<.001f
                &&mage.HP==mp&&other.charge==mateCharge&&mage.buff(Cripple.class)==null
                &&r.party.combatStats().run(w).dealt>dealt,"native cone hits two enemies, owner charge/damage only");
        check(r.driver.recovery(w)!=null&&r.driver.recovery(w).kind==Kind.TARGET_ARMOR_ABILITY,"native targeted personal recovery");
        for(int seat=0;seat<2;seat++){
            boolean receipt=false;
            for(CoopWorldJournal.Frame f:r.driver.journal().after(seat,rev))if(f.event.kind==Kind.TARGET_ARMOR_ABILITY){
                int[] trace=f.event.castTrace();
                check(trace.length>0&&f.event.targetId==-1,"targeted cone receipt");
                for(int c:trace)check(f.renderFov()[c],"cone only in personal view");
                check(f.event.targetCell==(f.renderFov()[target]?target:-1),"personal aim projection");
                receipt=true;
            }
            check(receipt,"each viewer receives native action");
        }
        System.out.println("PASS native shockwave two enemies, partner immune, free rejected aim, personal geometry and recovery");
    }
    public static void prepareArmorTransferNetwork(CoopGeneratedRun r){
        prepare(r,0);enter(r);DwarfKing b=boss(r);phase2(r,b,false);phase3(r,b);deferred(r,b);clearBoss(r,b);
        unlockCrown(r);CoopTransitionSmoke.clearThreats(r);
        for(int i=0;i<2;i++){
            Hero h=r.party.heroes()[i];
            Armor base=i==0?new MailArmor():new ScaleArmor();
            base.level(2+i);base.levelKnown=base.cursedKnown=true;
            check(base.collect(h.belongings.backpack),"native private network armor source");
        }
        r.party.refreshVision();
    }
    static void crown(CoopGeneratedRun r){
        unlockCrown(r);
        Hero[] heroes=r.party.heroes();int w=heroes[0].heroClass==HeroClass.WARRIOR?0:1,m=1-w;
        Hero warrior=heroes[w],mage=heroes[m];
        transferArmor(r);
        // Make sure a charge-consuming mage action leaves the partner untouched.
        ClassArmor mageArmor=(ClassArmor)mage.belongings.armor;
        ClassArmor warArmor=(ClassArmor)warrior.belongings.armor;
        CoopTransitionSmoke.clearThreats(r);
        untilDue(r,mage);
        int target=-1,partner=-1;
        for(int delta:com.watabou.utils.PathFinder.NEIGHBOURS8){
            int at=mage.pos+delta;
            if(!r.floor.insideMap(at)||!r.floor.passable[at]||r.floor.pit[at]||Actor.findChar(at)!=null)continue;
            if(target<0)target=at;else {partner=at;break;}
        }
        check(target>=0&&partner>=0,"adjacent enemy and friendly cells");
        moveFixture(r,warrior,partner);
        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat rat=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat();
        rat.pos=target;rat.HT=rat.HP=500;rat.state=rat.PASSIVE;
        r.floor.mobs.add(rat);Actor.addDelayed(rat,20);r.party.refreshVision();
        float oldMage=mageArmor.charge,oldWar=warArmor.charge;
        int warHP=warrior.HP;
        check(r.party.canActivateArmorAbility(mage),"native magic missile staff remains available");
        CoopEquipmentSmoke.act(r,mage,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
        check(Math.abs(mageArmor.charge-(oldMage-mage.armorAbility.chargeUse(mage)))<.001f
                &&warArmor.charge==oldWar&&warrior.HP==warHP&&mage.buff(Recharging.class)!=null&&rat.HP<500,"personal magic charge, no friendly damage");
        CoopEquipmentSmoke.act(r,mage,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,false);
        // Endure's three native ticks must not stop a second hero.
        untilDue(r,warrior);
        float start=Actor.absoluteTime()+warrior.cooldown();
        CoopEquipmentSmoke.act(r,warrior,Kind.ACTIVATE_ARMOR_ABILITY,-1,0,true);
        check(warrior.buff(Endure.EndureTracker.class)!=null&&warrior.buff(Endure.EndureTracker.class).enduring
                &&mage.buff(Endure.EndureTracker.class)==null&&r.driver.recovery(w)!=null
                &&r.driver.recovery(w).kind==Kind.ACTIVATE_ARMOR_ABILITY
                &&Actor.absoluteTime()+warrior.cooldown()>start+1f,"three native ticks and owner-only tracker");
        int hp=warrior.HP,mp=mage.HP;
        event(r,()->warrior.damage(20,new Object(),DamageTag.PHYSICAL));
        check(warrior.HP>=hp-10&&mage.HP==mp,"owner Endure mitigation, no partner effect");
        armorProjection(r);
        System.out.println("PASS native D20 single crown, independent armor evolution, native charge and owner recovery");
    }
    public static void main(String[] args)throws Exception {
        String mode=args.length==0?"normal":args[0];
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-d20-recovery-"),"0.3.2fix1",1006);
        if(mode.startsWith("read")){
            try(CoopGeneratedRun r=CoopYogBossSmoke.restore(Paths.get(args[1]))){
                if(mode.startsWith("read-leap")){
                    Hero[] h=r.party.heroes();int w=h[0].heroClass==HeroClass.WARRIOR?0:1;
                    Hero warrior=h[w],mage=h[1-w]; ClassArmor armor=(ClassArmor)warrior.belongings.armor;
                    check(warrior.armorAbility instanceof HeroicLeap&&warrior.buff(HeroicLeap.DoubleJumpTracker.class)!=null
                            &&warrior.buff(ClassArmor.Charger.class)!=null&&armor.charge<70&&armor.charge>60
                            &&r.driver.recovery(w)!=null&&r.driver.recovery(w).kind==Kind.TARGET_ARMOR_ABILITY,
                            "restored leap, charger, discount and recovery");
                    int victims=0;for(Mob m:r.floor.mobs)if(m instanceof Rat&&m.HP<500&&m.buff(Vulnerable.class)!=null)victims++;
                    check(victims==2,"restored native slam/impact victims");
                    untilDue(r,warrior);
                    int dest=warrior.pos-4;float old=armor.charge,cost=warrior.armorAbility.chargeUse(warrior);
                    check(Math.abs(cost-35*.84f)<.001f,"restored native discounted cost still active");
                    CoopEquipmentSmoke.act(r,warrior,Kind.TARGET_ARMOR_ABILITY,dest,0,true);
                    check(warrior.pos==dest&&Math.abs(armor.charge-(old-cost))<.001f
                            &&warrior.buff(HeroicLeap.DoubleJumpTracker.class)==null
                            &&mage.buff(HeroicLeap.DoubleJumpTracker.class)==null,"discount consumed once across restart");
                    CoopTransitionSmoke.clearThreats(r);
                    waitFor(r,()->r.driver.recovery(0)==null&&r.driver.recovery(1)==null&&r.party.inputs().mode()==CoopActorInputs.Mode.EXPLORATION,"leap recovery drains");
                    descend(r);check(Dungeon.depth==21,"native D21 after leap");
                    System.out.println("PASS leap fresh JVM discount spent once, recovery and native D21");return;
                }
                if(mode.startsWith("read-shockwave")){
                    Hero[] h=r.party.heroes();int w=h[0].heroClass==HeroClass.WARRIOR?0:1;
                    check(h[w].armorAbility instanceof Shockwave&&((ClassArmor)h[w].belongings.armor).charge<50
                            &&h[w].buff(ClassArmor.Charger.class)!=null&&r.driver.recovery(w)!=null
                            &&r.driver.recovery(w).kind==Kind.TARGET_ARMOR_ABILITY,"restored shockwave charge and recovery");
                    int victims=0;for(Mob m:r.floor.mobs)if(m instanceof Rat&&m.HP<500&&m.buff(Cripple.class)!=null)victims++;
                    check(victims==2,"native enemy damage and cripple persist");
                    CoopTransitionSmoke.clearThreats(r);
                    waitFor(r,()->r.driver.recovery(0)==null&&r.driver.recovery(1)==null&&r.party.inputs().mode()==CoopActorInputs.Mode.EXPLORATION,"shockwave recovery drains");
                    descend(r);check(Dungeon.depth==21,"shockwave native D21 exit");
                    System.out.println("PASS shockwave fresh JVM recovery and native D21");return;
                }
                if(mode.startsWith("read-crown")){
                    Hero[] h=r.party.heroes();int w=h[0].heroClass==HeroClass.WARRIOR?0:1;
                    check(r.party.crownUnlocked()&&h[w].armorAbility instanceof Endure&&h[1-w].armorAbility instanceof ElementalBlast
                            &&h[w].buff(Endure.EndureTracker.class)!=null&&r.driver.recovery(w)!=null,"restored crown/charge/recovery after process restart");
                    for(int seat=0;seat<2;seat++){
                        ClassArmor a=(ClassArmor)h[seat].belongings.armor;
                        check(a.tier==(seat==0?3:4)&&a.upgradeScrollUses==1&&h[seat].buff(ClassArmor.Charger.class)!=null,
                                "transferred tier, scroll credit and original charger restored");
                    }
                    armorProjection(r);
                    CoopTransitionSmoke.clearThreats(r);
                    waitFor(r,()->r.driver.recovery(0)==null&&r.driver.recovery(1)==null&&r.party.inputs().mode()==CoopActorInputs.Mode.EXPLORATION,"both recovery clocks and combat linger drain");
                    descend(r);check(Dungeon.depth==21,"crown keeps native reciprocal exit");
                    armorProjection(r);
                    System.out.println("PASS crown and charger exact native schedule restored, D21");
                    return;
                }
                DwarfKing b=boss(r);
                if("read-wave".equals(mode))check(b.coopPhase()==2&&b.coopSummoningCells().length>0,"native restored warning");
                else check(b.coopPhase()==3&&b.coopDeferredDamage()>0,"native restored deferred debt");
                hud(r,b);finish(r,b);
            }
            return;
        }
        int challenge="stronger".equals(mode)?Challenges.STRONGER_BOSSES:"harsh".equals(mode)?Challenges.STRONGER_BOSSES|Challenges.HARSH_ENVIRONMENT:0;
        boolean reverse=mode.endsWith("-reverse");
        try(CoopGeneratedRun r=CoopGeneratedRun.start(seed(),reverse?HeroClass.MAGE:HeroClass.WARRIOR,reverse?HeroClass.WARRIOR:HeroClass.MAGE)){
            prepare(r,challenge);enter(r);DwarfKing b=boss(r);phase2(r,b,"harsh".equals(mode));
            if("write-wave".equals(mode)){save(r,args[1]);return;}
            phase3(r,b);
            if(!"harsh".equals(mode)||b.coopDeferredDamage()==0)deferred(r,b);
            if("write-deferred".equals(mode)){save(r,args[1]);return;}
            if(mode.startsWith("write-leap")){clearBoss(r,b);leap(r);save(r,args[1]);return;}
            if(mode.startsWith("write-shockwave")){clearBoss(r,b);shockwave(r);save(r,args[1]);return;}
            if(mode.startsWith("write-crown")){clearBoss(r,b);crown(r);save(r,args[1]);return;}
            finish(r,b);
            if("write-d24".equals(mode)){toD24(r);save(r,args[1]);System.out.println("PASS generated D24 after native D20 battle (no D20 bypass)");}
        }
    }
    /** Actual generated D21 spawner, not a synthetic spawn imitation. Travel
     * and damage fixtures accelerate the unchanged native D5/D10/D15/D20 path. */
    public static final class DemonSpawnerSmoke {
        public static void main(String[] args)throws Exception{
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-native-d21-spawner-"),"0.3.2fix1",1006);
            if(args[0].equals("write")){
                try(CoopGeneratedRun r=CoopGeneratedRun.start(seed(),HeroClass.WARRIOR,HeroClass.MAGE)){
                    prepare(r,0);enter(r);
                    DwarfKing king=boss(r);phase2(r,king,false);finish(r,king);
                    check(Dungeon.depth==21,"actual D21");
                    java.util.HashSet<Integer> initially=new java.util.HashSet<>();
                    java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonSpawner> spawners=new java.util.ArrayList<>();
                    for(Mob m:r.floor.mobs){
                        initially.add(m.id());
                        if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonSpawner)
                            spawners.add((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonSpawner)m);
                    }
                    check(!spawners.isEmpty(),"actual generated native DemonSpawner");
                    // Isolate native spawner without deleting it; regular actors
                    // still take their real scheduled turns and can threaten both seats.
                    Mob spawned=null;
                    for(int i=0;i<500&&spawned==null;i++){
                        next(r);
                        for(Mob m:r.floor.mobs)
                            if(m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RipperDemon&&!initially.contains(m.id())){spawned=m;break;}
                    }
                    check(spawned!=null&&spawned.sprite==null&&Actor.findById(spawned.id())==spawned,"actual generated native RipperDemon headless registered once");
                    com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonSpawner source=null;
                    for(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonSpawner s:spawners)
                        if(s.spawnRecorded&&r.floor.adjacent(s.pos,spawned.pos)){source=s;break;}
                    check(source!=null&&source.sprite==null&&Actor.findById(source.id())==source
                            &&spawned.state==spawned.HUNTING,"actual spawner and original hunting newborn");
                    com.watabou.utils.Bundle state=r.checkpoint();
                    state.put("native_spawner_id",source.id());state.put("native_newborn_id",spawned.id());
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[1]))){store.write(state);}
                    System.out.println("PASS actual D21 headless authority natural DemonSpawner and registered native RipperDemon");
                }
            }else try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[1]))){
                com.watabou.utils.Bundle state=store.read();
                try(CoopGeneratedRun r=CoopGeneratedRun.restore(state)){
                    check(Dungeon.depth==21,"restored actual D21");
                    Actor spawner=Actor.findById(state.getInt("native_spawner_id"));Actor newborn=Actor.findById(state.getInt("native_newborn_id"));
                    check(spawner instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonSpawner
                            &&((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonSpawner)spawner).spawnRecorded
                            &&newborn instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RipperDemon
                            &&r.floor.mobs.contains(spawner)&&r.floor.mobs.contains(newborn),"restored actual native source and registered spawned actor");
                    for(int s=0;s<2;s++)r.party.inputs().setConnected(s,true);
                    CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                    for(int i=0;i<20;i++)next(r);
                    check(r.party.bothActive(),"restored actual actors continue on authority");
                    System.out.println("PASS fresh JVM D21 native spawner and spawned actor continue");
                }
            }
        }
    }

    /** Natural production D20 reward and base Shadow Clone; fixture-assisted
     * progression/damage, but no synthetic crown, ability or copied talent. */
    public static final class BaseCloneCrownSmoke {
        static final Class<com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone> ABILITY =
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.class;
        static com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly clone(Hero h){
            return CoopRogueSmoke.ShadowCloneSmoke.clone(h);
        }
        static void noCopy(CoopGeneratedRun r,Hero h){
            for(Talent t:new Talent[]{Talent.SHADOW_BLADE,Talent.CLONED_ARMOR}){
                check(h.rawTalentPoints(t)==0&&h.pointsInTalent(t)==0
                    &&!CoopMetamorph.safe(t)&&!r.party.canUpgradeCoopTalent(h,t.ordinal()+1,0),"native copied ranks and metamorph entry remain closed");
                CoopEquipmentSmoke.act(r,h,Kind.UPGRADE_TALENT,t.ordinal()+1,0,false);
            }
        }
        static void select(CoopGeneratedRun r,Hero h){
            Hero peer=r.party.heroes()[1-r.party.slotOf(h)];
            Armor old=h.belongings.armor,other=peer.belongings.armor;
            check(old!=null&&!(old instanceof ClassArmor),"personal unevolved native armor");
            old.level(2+r.party.slotOf(h));old.inscribe(new Obfuscation());h.quickSlots().setSlot(0,old);
            int before=old.trueLevel(),tier=old.tier;Object glyph=old.glyph;
            check(r.party.canChooseArmorAbility(h,3),"own native crown choice exposed");
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_ARMOR_ABILITY,3,0,true);
            check(h.armorAbility.getClass()==ABILITY&&h.belongings.armor instanceof ClassArmor
                    &&h.belongings.armor!=old&&h.belongings.armor.trueLevel()==before
                    &&h.belongings.armor.tier==tier&&h.belongings.armor.glyph==glyph
                    &&h.quickSlots().getItem(0)==h.belongings.armor&&peer.belongings.armor==other
                    &&h.buffs(ClassArmor.Charger.class).size()==1&&r.party.ownerOf(h.belongings.armor)==h,
                    "native armor upgrade, glyph, quickslot, personal charger and custody preserved");
            CoopEquipmentSmoke.act(r,h,Kind.CHOOSE_ARMOR_ABILITY,3,0,false);
            noCopy(r,h);
        }
        /** Real original boss and physical Crown, no preselected ability. */
        public static int prepareGl(CoopGeneratedRun r,int seat){
            Hero[] heroes=r.party.heroes();Hero collector=heroes[seat];
            prepare(r,0);enter(r);DwarfKing b=boss(r);phase2(r,b,false);clearBoss(r,b);
            check(Dungeon.depth==20&&r.party.ledger().defeatedAt(20,0)&&!r.party.crownUnlocked(),
                    "actual native king death before crown claim");
            for(Hero h:heroes){check(!r.party.canChooseArmorAbility(h,3),"cannot choose before real crown");}
            int cell=findDrop(r,KingsCrown.class);
            moveFixture(r,collector,cell);int id=-1;
            for(CoopWorldJournal.HeapView row:r.driver.journal().snapshot(seat).visibleHeaps)
                if(row.cell==cell){id=row.itemHandle;check(row.pickupSlotMask==3,"actual shared native crown");}
            check(id>0,"real crown projected");
            CoopEquipmentSmoke.act(r,collector,Kind.PICKUP_ITEM,id,0,true);
            check(r.party.crownUnlocked(),"one actual native crown unlock");
            for(Heap heap:r.floor.heaps.valueList())for(Item item:heap.items)
                check(item.getClass()!=KingsCrown.class,"single physical crown consumed");
            CoopEquipmentSmoke.act(r,collector,Kind.PICKUP_ITEM,id,0,false);
            CoopTransitionSmoke.clearThreats(r);

            moveFixture(r,heroes[1-seat],CoopTransitionSmoke.adjacent(r.floor,collector.pos));
            for(Hero h:heroes){
                h.upLevel(30-h.lvl);h.HP=h.HT;
                check(h.armorAbility==null&&r.party.canChooseArmorAbility(h,3),"actual Crown choice available; no preselected ability");
            }
            armorProjection(r);
            return collector.pos;
        }
        static void fixture(CoopGeneratedRun r,int seat){
            Hero[] heroes=r.party.heroes();Hero collector=heroes[seat];
            prepare(r,0);enter(r);DwarfKing b=boss(r);phase2(r,b,false);clearBoss(r,b);
            check(Dungeon.depth==20&&r.party.ledger().defeatedAt(20,0)&&!r.party.crownUnlocked(),
                    "actual native king death before crown claim");
            for(Hero h:heroes){check(!r.party.canChooseArmorAbility(h,3),"cannot choose before real crown");}
            int cell=findDrop(r,KingsCrown.class);
            moveFixture(r,collector,cell);int id=-1;
            for(CoopWorldJournal.HeapView row:r.driver.journal().snapshot(seat).visibleHeaps)
                if(row.cell==cell){id=row.itemHandle;check(row.pickupSlotMask==3,"actual shared native crown");}
            check(id>0,"real crown projected");
            CoopEquipmentSmoke.act(r,collector,Kind.PICKUP_ITEM,id,0,true);
            check(r.party.crownUnlocked(),"one actual native crown unlock");
            for(Heap heap:r.floor.heaps.valueList())for(Item item:heap.items)
                check(item.getClass()!=KingsCrown.class,"single physical crown consumed");
            CoopEquipmentSmoke.act(r,collector,Kind.PICKUP_ITEM,id,0,false);
            CoopTransitionSmoke.clearThreats(r);
            for(Hero h:heroes){h.upLevel(30-h.lvl);h.HP=h.HT;select(r,h);}
            armorProjection(r);
            // Keep the real two summons (both owners) on native actors. Charge
            // fixture isolates crown path; never assigns clone or ability.
            Hero base=heroes[seat],ranked=heroes[1-seat];
            CoopRogueSmoke.ShadowCloneSmoke.rank(r,ranked,4);
            for(Hero h:new Hero[]{base,ranked}){
                ((ClassArmor)h.belongings.armor).charge=100;
                CoopRogueSmoke.ShadowCloneSmoke.spawn(r,h);
            }
            CoopEquipmentSmoke.act(r,ranked,Kind.SHADOW_CLONE_SWAP,clone(base).id(),0,false);
            CoopRogueSmoke.ShadowCloneSmoke.swap(r,base,false);
            CoopRogueSmoke.ShadowCloneSmoke.swap(r,ranked,true);
            CoopRogueSmoke.ShadowCloneSmoke.combat(r,ranked);
            CoopRogueSmoke.ShadowCloneSmoke.command(r,ranked,ranked.pos);
            CoopRogueSmoke.ShadowCloneSmoke.command(r,base,CoopRogueSmoke.ShadowCloneSmoke.safeCell(r,base,1,3));
            for(Hero h:new Hero[]{base,ranked})
                check(clone(h)!=null&&CoopParty.summonOwner(clone(h))==h,"actual clone after combat");
            check(clone(heroes[0])!=clone(heroes[1]),"two distinct original owner clones");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean hardcore=Boolean.parseBoolean(args[1]);String mode=args[2];
            CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-base-clone-crown-"),"0.3.2fix1",1006);
            if(mode.equals("gl-ready")){
                try(CoopGeneratedRun r=CoopGeneratedRun.startProduction(seed(),HeroClass.ROGUE,HeroClass.ROGUE,hardcore)){
                    prepareGl(r,seat);
                }
            }else if(mode.equals("write")){
                try(CoopGeneratedRun r=CoopGeneratedRun.startProduction(seed(),HeroClass.ROGUE,HeroClass.ROGUE,hardcore)){
                    fixture(r,seat);
                    // Preserve real active clone actors across ordinary transit.
                    int[] ids={clone(r.party.heroes()[0]).id(),clone(r.party.heroes()[1]).id()};
                    CoopTransitionSmoke.clearThreats(r);descend(r);check(Dungeon.depth==21,"ordinary D21 migration");
                    for(int i=0;i<2;i++)
                        check(clone(r.party.heroes()[i])!=null&&clone(r.party.heroes()[i]).id()==ids[i],"native migrated clone identity");
                    com.watabou.utils.Bundle state=r.checkpoint();state.put("base_clone_ids",ids);
                    try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){store.write(state);}
                }
            }else if(mode.equals("read")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){
                    com.watabou.utils.Bundle state=store.read();
                    try(CoopGeneratedRun r=CoopGeneratedRun.restoreProduction(state)){
                        check(Dungeon.depth==21&&r.party.crownUnlocked()&&r.party.hardcore()==hardcore,"normal production D21 restore");
                        int[] ids=state.getIntArray("base_clone_ids");
                        for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                        CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                        for(int i=0;i<2;i++){
                            Hero h=r.party.heroes()[i];
                            check(h.armorAbility.getClass()==ABILITY&&h.buffs(ClassArmor.Charger.class).size()==1
                                    &&clone(h)!=null&&clone(h).id()==ids[i]&&Actor.findById(ids[i])==clone(h)
                                    &&CoopParty.summonOwner(clone(h))==h,"exact original restored ability and actor");
                            noCopy(r,h);
                        }
                        armorProjection(r);
                        for(int i=0;i<2;i++)CoopRogueSmoke.ShadowCloneSmoke.command(r,r.party.heroes()[i],
                                CoopRogueSmoke.ShadowCloneSmoke.safeCell(r,r.party.heroes()[i],1,2));
                    }
                }
            }else if(mode.equals("forge-raw")||mode.equals("forge-effective")){
                // Make a controlled malformed save from the already genuine
                // admitted D21 room, never a legitimate production action.
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){
                    try(CoopGeneratedRun r=CoopGeneratedRun.restoreProduction(store.read())){
                        Hero owner=r.party.heroes()[seat],peer=r.party.heroes()[1-seat];
                        check(owner.rawTalentPoints(Talent.SHADOW_BLADE)==0&&owner.pointsInTalent(Talent.SHADOW_BLADE)==0,
                                "normal admitted saved copy rank zero");
                        if(mode.equals("forge-raw")){
                            owner.talents.get(3).put(Talent.SHADOW_BLADE,1);
                            Dungeon.challenges|=Challenges.WEAKENED_TALENT;
                            check(owner.rawTalentPoints(Talent.SHADOW_BLADE)==1&&owner.pointsInTalent(Talent.SHADOW_BLADE)==0,
                                    "malformed raw rank hidden by original challenge");
                        }else{
                            Buff.affect(owner,com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Revelation.RevelationBuff.class,5f);
                            check(owner.rawTalentPoints(Talent.CLONED_ARMOR)==0&&owner.pointsInTalent(Talent.CLONED_ARMOR)>0,
                                    "malformed effective copy rank with untouched raw rank");
                        }
                        check(peer.rawTalentPoints(Talent.SHADOW_BLADE)==0&&peer.rawTalentPoints(Talent.CLONED_ARMOR)==0,
                                "other owner unaffected");
                        try(CoopRoomStore bad=new CoopRoomStore(Paths.get(args[4]))){bad.write(r.checkpoint());}
                    }
                }
            }else if(mode.equals("reject")){
                try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[3]))){
                    boolean rejected=false;
                    try(CoopGeneratedRun r=CoopGeneratedRun.restoreProduction(store.read())){
                        throw new AssertionError("malformed copied-rank production save accepted");
                    }catch(IllegalArgumentException e){
                        check(e.getMessage().equals("Unadmitted native cooperative crown ability"),
                                "exact production copied rank rejection");rejected=true;
                    }
                    check(rejected&&Dungeon.hero==null&&Dungeon.level==null&&CoopParty.active()==null,
                            "production restore failure leaves no active authority");
                }
            }else throw new IllegalArgumentException("write/read/forge-raw/forge-effective/reject");
            System.out.println("PASS natural production D20 base Shadow Clone seat="+seat+" hardcore="+hardcore+" "+mode);
        }
    }

    /** Actual two socket native crown selection after the real generated king. */
    public static final class BaseCloneCrownWireSmoke {
        static final class Remote implements AutoCloseable {
            final CoopNativeClient client;final ArrayList<JsonValue> packets=new ArrayList<>();
            Remote(int port,int seat,String token){client=new CoopNativeClient("127.0.0.1",port,"",seat,token);}
            JsonValue f(){return client.latest();}
            void pump(){for(int i=0;i<256;i++){JsonValue p=client.poll();if(p==null)break;
                check(!p.getString("type").equals("transport_error"),"native TCP transport: "+p.getString("code","unknown"));packets.add(p);}}
            JsonValue event(int actor,Kind kind,long rev){
                for(JsonValue p:packets)if(p.getString("type").equals("frame")&&p.getLong("revision")>rev){
                    JsonValue e=p.get("event");
                    if(e.getInt("actorId")==actor&&kind.name().equals(e.getString("kind",""))&&"HERO".equals(e.getString("type")))return p;
                }return null;
            }
            boolean rejected(long seq){for(JsonValue p:packets)if("action_rejected".equals(p.getString("type"))&&p.getLong("sequence")==seq)return true;return false;}
            public void close(){client.close();}
        }
        static void await(BooleanSupplier condition,Remote... remotes)throws Exception{
            long end=System.nanoTime()+12_000_000_000L;
            while(System.nanoTime()<end){for(Remote r:remotes)r.pump();if(condition.getAsBoolean())return;Thread.sleep(10);}
            StringBuilder info=new StringBuilder();for(Remote r:remotes)if(r.f()!=null)info.append(" seat=").append(r.client.slot()).append(" rev=").append(r.f().getLong("revision")).append(" due=").append(r.f().getInt("dueSlot"));
            throw new AssertionError("actual native socket receipt timeout"+info);
        }
        static boolean stable(Remote a,Remote b){return a.client.ready()&&b.client.ready()&&!a.f().getBoolean("paused")&&!b.f().getBoolean("paused")
                    &&a.f().getLong("revision")==b.f().getLong("revision")&&a.f().getLong("inputEpoch")==b.f().getLong("inputEpoch")&&a.f().getInt("dueSlot")>=0;}
        static JsonValue player(JsonValue f,int slot){for(JsonValue e:f.get("entities"))if(e.getInt("slot")==slot)return e;throw new AssertionError("missing native seat actor");}
        static JsonValue clone(JsonValue f,int slot){for(JsonValue e:f.get("entities"))if("ShadowAlly".equals(e.getString("type"))&&e.getInt("summonOwnerSlot",-1)==slot)return e;return null;}
        static boolean choice(Remote r,int id){for(JsonValue v:r.f().get("availableArmorChoices"))if(v.asInt()==id)return true;return false;}
        static JsonValue copyFrame(Remote r){return new JsonReader().parse(CoopNativeProtocol.encode(r.f()));}
        static void badFrame(Remote r,JsonValue frame,String reason){
            boolean rejected=false;try{CoopNativeClient.validateFrame(frame,r.client.slot());}
            catch(IllegalArgumentException expected){check(reason.equals(expected.getMessage()),"exact malformed crown frame rejected "+reason);rejected=true;}
            check(rejected,"malformed crown frame accepted");
        }
        static void malformedOffer(Remote owner){
            for(Talent t:new Talent[]{Talent.SHADOW_BLADE,Talent.CLONED_ARMOR}){
                JsonValue bad=copyFrame(owner);
                bad.get("talents").addChild(CoopNativeProtocol.object("id",t.ordinal()+1,"tier",4,"rank",1,"max",t.maxPoints(),"metamorphTypeMask",0,"ported",false,"upgradeAllowed",false));
                badFrame(owner,bad,"base clone offered with copied raw rank");
            }
            JsonValue duplicate=copyFrame(owner),ids=duplicate.get("availableArmorChoices");
            while(ids.size>0)ids.remove(0);
            ids.addChild(new JsonValue(3));ids.addChild(new JsonValue(3));
            badFrame(owner,duplicate,"armor choice permission");
        }
        static JsonValue action(Remote a,Remote b,Remote owner,Kind kind,int cell,int amount)throws Exception{
            await(()->stable(a,b)&&a.f().getInt("dueSlot")==owner.client.slot(),a,b);
            int actor=player(owner.f(),owner.client.slot()).getInt("id");long rev=owner.f().getLong("revision");
            long seq=owner.client.submit(kind,cell,amount);check(seq>=0,"real queued owner action");Remote mate=owner==a?b:a;
            await(()->owner.event(actor,kind,rev)!=null&&mate.event(actor,kind,rev)!=null,a,b);
            JsonValue receipt=owner.event(actor,kind,rev),peer=mate.event(actor,kind,rev);
            check(receipt.get("event").getLong("inputSequence")==seq&&peer.get("event").getLong("inputSequence")==-1
                &&receipt.get("event").getLong("actionId")==peer.get("event").getLong("actionId"),"shared actual commit, private owner sequence");
            await(()->stable(a,b),a,b);return receipt;
        }
        static void turn(Remote a,Remote b,int seat)throws Exception{
            for(int n=0;n<80;n++){await(()->stable(a,b),a,b);int due=a.f().getInt("dueSlot");if(due==seat)return;action(a,b,due==0?a:b,Kind.WAIT,-1,0);}
            throw new AssertionError("requested socket never due");
        }
        static void reject(Remote a,Remote b,Remote h,Kind k,int id)throws Exception{
            turn(a,b,h.client.slot());int actor=player(h.f(),h.client.slot()).getInt("id");
            float before=player(h.f(),h.client.slot()).getFloat("nextTime");long rev=h.f().getLong("revision"),seq=h.client.submit(k,id,0);check(seq>=0,"invalid wire request queued");
            await(()->h.rejected(seq),a,b);
            check(h.event(actor,k,rev)==null&&Math.abs(player(h.f(),h.client.slot()).getFloat("nextTime")-before)<.001f,"invalid action consumes no original time");
        }
        public static void main(String[] args)throws Exception{
            int seat=Integer.parseInt(args[0]);boolean hardcore=Boolean.parseBoolean(args[1]);
            String[] tokens={CoopNativeServer.newToken(),CoopNativeServer.newToken()};CoopNativeServer server=new CoopNativeServer(0,tokens[0],tokens[1]);
            java.util.concurrent.CountDownLatch formed=new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.atomic.AtomicReference<Throwable> failure=new java.util.concurrent.atomic.AtomicReference<>();
            Thread authority=new Thread(()->{
                try{
                    CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-base-clone-wire-"),"0.3.2fix1",1006);
                    try(CoopGeneratedRun r=CoopGeneratedRun.startProduction(seed(),HeroClass.ROGUE,HeroClass.ROGUE,hardcore)){
                        prepare(r,0);enter(r);DwarfKing b=boss(r);phase2(r,b,false);clearBoss(r,b);CoopTransitionSmoke.clearThreats(r);
                        int cell=findDrop(r,KingsCrown.class);Hero[] h=r.party.heroes();moveFixture(r,h[seat],cell);moveFixture(r,h[1-seat],CoopTransitionSmoke.adjacent(r.floor,cell));
                        for(Hero member:h){member.upLevel(30-member.lvl);member.HP=member.HT;}
                        check(Dungeon.depth==20&&r.party.ledger().defeatedAt(20,0)&&!r.party.crownUnlocked(),"actual unclaimed native crown");
                        formed.countDown();server.serve(r);
                    }
                }catch(Throwable t){failure.set(t);formed.countDown();server.close();}
            },"base-clone-wire-authority");authority.start();
            try{
                check(formed.await(60,java.util.concurrent.TimeUnit.SECONDS)&&failure.get()==null,"actual D20 authority ready");
                try(Remote a=new Remote(server.port(),0,tokens[0]);Remote b=new Remote(server.port(),1,tokens[1])){
                    Remote own=seat==0?a:b,other=seat==0?b:a;await(()->stable(a,b),a,b);
                    check(!choice(own,3)&&!choice(other,3),"no early crown choices");
                    JsonValue early=copyFrame(own);early.get("availableArmorChoices").addChild(new JsonValue(3));
                    badFrame(own,early,"armor ability projection");
                    reject(a,b,own,Kind.CHOOSE_ARMOR_ABILITY,3);turn(a,b,seat);
                    int cell=player(own.f(),seat).getInt("cell"),handle=-1;
                    for(JsonValue row:own.f().get("heaps"))if(row.getInt("cell")==cell&&row.getInt("pickupSlotMask")==3)handle=row.getInt("itemHandle");
                    check(handle>0,"actual physical native crown");action(a,b,own,Kind.PICKUP_ITEM,handle,0);
                    for(Remote owner:new Remote[]{own,other}){
                        turn(a,b,owner.client.slot());check(choice(owner,3),"native crown choice visible to lawful owner");malformedOffer(owner);
                        JsonValue commit=action(a,b,owner,Kind.CHOOSE_ARMOR_ABILITY,3,0);
                        check(commit.getInt("armorAbility")==3&&owner.f().getInt("armorAbility")==3&&!choice(owner,3),"exact real selected crown");
                        reject(a,b,owner,Kind.UPGRADE_TALENT,Talent.SHADOW_BLADE.ordinal()+1);reject(a,b,owner,Kind.UPGRADE_TALENT,Talent.CLONED_ARMOR.ordinal()+1);
                    }
                    for(Remote owner:new Remote[]{own,other}){
                        turn(a,b,owner.client.slot());float charge=owner.f().getFloat("armorCharge"),cost=owner.f().getFloat("armorChargeUse");
                        JsonValue used=action(a,b,owner,Kind.ACTIVATE_ARMOR_ABILITY,-1,0);
                        check(cost==35&&Math.abs(used.getFloat("armorCharge")-charge+cost)<.001f&&clone(used,owner.client.slot())!=null&&used.getBoolean("armorTargeting"),"actual native charge and owner clone");
                    }
                    check(clone(own.f(),seat)!=null&&clone(other.f(),1-seat)!=null,"both independently owned native clones");
                    int ownerClone=clone(own.f(),seat).getInt("id");reject(a,b,other,Kind.SHADOW_CLONE_SWAP,ownerClone);turn(a,b,seat);
                    action(a,b,own,Kind.TARGET_ARMOR_ABILITY,player(own.f(),seat).getInt("cell"),0);
                    other.close();await(()->own.f().getBoolean("paused"),own);
                    try(Remote rejoined=new Remote(server.port(),1-seat,tokens[1-seat])){
                        await(()->stable(own,rejoined),own,rejoined);
                        check(rejoined.f().getInt("armorAbility")==3&&clone(rejoined.f(),1-seat)!=null&&clone(own.f(),seat).getInt("id")==ownerClone,
                                "reconnect preserves own crown and both actor identities");
                    }
                }
            }finally{server.close();authority.join(10000);if(failure.get()!=null)throw new AssertionError("native authority failed",failure.get());check(!authority.isAlive(),"native TCP authority stopped");}
            System.out.println("PASS actual native D20 crown two TCP clients seat="+seat+" hardcore="+hardcore);
        }
    }
}
