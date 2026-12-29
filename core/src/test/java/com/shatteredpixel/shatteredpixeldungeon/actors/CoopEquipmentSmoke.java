package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EnhancedRings;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.*;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.*;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopRoomStore;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeProtocol;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopNativeClient;
import com.badlogic.gdx.utils.JsonReader;
import static com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.*;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShardOfOblivion;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Annoying;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.AntiEntropy;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TormentedSpirit;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopActorInputs.Kind;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopGeneratedRun;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopHeadlessRuntime;
import java.nio.file.Files;
import java.nio.file.Paths;
import static com.shatteredpixel.shatteredpixeldungeon.actors.CoopItemTransferSmoke.*;

public final class CoopEquipmentSmoke {
    static void act(CoopGeneratedRun r,Hero h,Kind kind,int id,int amount,boolean valid) {
        for(int i=0;i<1000;i++){
            Actor due=r.driver.due();
            if(due==h&&r.driver.recovery(r.party.slotOf(h))==null){
                CoopItemTransferSmoke.act(r,h,kind,id,amount,valid);return;
            }
            if(due instanceof Hero&&r.driver.recovery(r.party.slotOf((Hero)due))==null)
                CoopTransitionSmoke.submit(r,r.party.slotOf((Hero)due),Kind.WAIT,-1);
            CoopTransitionSmoke.advance(r);
        }
        throw new AssertionError("equipment decision boundary");
    }
    static void equip(CoopGeneratedRun r,Hero h,Item item,int slot) {
        act(r,h,Kind.EQUIP_ITEM,handle(r,h,item),slot,true);
        check(CoopEquipment.slot(h,item)==slot,"native slot assigned");
    }
    static void remove(CoopGeneratedRun r,Hero h,Item item) {
        act(r,h,Kind.UNEQUIP_ITEM,handle(r,h,item),0,true);
        check(CoopEquipment.slot(h,item)==0,"native slot freed");
        check(h.belongings.backpack.contains(item),"same unequipped item collected");
    }
    static void sealState(CoopGeneratedRun r,Hero owner,Hero mate){
        Armor current=owner.belongings.armor;
        check(current instanceof ScaleArmor&&current.trueLevel()==3&&current.checkSeal()!=null
                &&current.checkSeal().level()==1&&current.glyph instanceof Potential
                &&current.checkSeal().getGlyph() instanceof Potential,"one upgraded seal and chosen new glyph on actual armor");
        int seals=0;
        for(Item item:owner.belongings)if(item instanceof Armor&&((Armor)item).checkSeal()!=null)seals++;
        check(seals==1&&mate.belongings.armor.checkSeal()==null,"one seal, no partner seal");
        BrokenSeal.WarriorShield shield=owner.buff(BrokenSeal.WarriorShield.class);
        check(shield!=null&&shield.maxShield()==BrokenSeal.shieldCap(current.tier,current.level(),owner.pointsInTalent(Talent.IRON_WILL))
                &&mate.buff(BrokenSeal.WarriorShield.class)==null,"actual owner shield cap and buff");
    }
    static void sealTest(CoopGeneratedRun r,int who)throws Exception{
        Hero a=r.party.heroes()[who],b=r.party.heroes()[1-who];
        CoopTransitionSmoke.clearThreats(r);
        Armor old=a.belongings.armor;Armor mateArmor=b.belongings.armor;
        BrokenSeal original=old.checkSeal();check(original!=null&&original.level()==0,"original warrior seal");
        int base=old.trueLevel();
        ScrollOfUpgrade scroll=new ScrollOfUpgrade();scroll.identify();
        check(scroll.collect(a.belongings.backpack),"real upgrade scroll fixture");
        scroll=a.belongings.getItem(ScrollOfUpgrade.class);
        int countBefore=count(a,ScrollOfUpgrade.class);
        act(r,a,Kind.READ_TARGET_SCROLL,handle(r,a,scroll),handle(r,a,old),true);
        check(count(a,ScrollOfUpgrade.class)==countBefore-1&&old.trueLevel()==base+1&&original.level()==1,"native scroll consumed and exactly one seal level");
        old.inscribe(new Obfuscation());
        Armor replacement=new LeatherArmor();replacement.level(2);replacement.inscribe(new Swiftness());
        check(replacement.collect(a.belongings.backpack),"first replacement fixture");
        Armor foreign=new MailArmor();check(foreign.collect(b.belongings.backpack),"foreign target fixture");
        int mask=CoopEquipment.mask(a,replacement),replacementHandle=handle(r,a,replacement);
        check((mask&(1<<(ARMOR_TRANSFER_SEAL-1)))!=0&&(mask&(1<<(ARMOR_KEEP_NEW_GLYPH-1)))!=0,"private explicit transfer choices");
        act(r,a,Kind.EQUIP_ITEM,handle(r,b,foreign),ARMOR_TRANSFER_SEAL,false);
        act(r,b,Kind.EQUIP_ITEM,replacementHandle,ARMOR_TRANSFER_SEAL,false);
        act(r,a,Kind.EQUIP_ITEM,replacementHandle,ARMOR_TRANSFER_SEAL,true);
        check(a.belongings.armor==replacement&&replacement.checkSeal()==original&&replacement.trueLevel()==3
                &&old.checkSeal()==null&&old.trueLevel()==base&&old.glyph instanceof Obfuscation
                &&replacement.glyph instanceof Swiftness,"without talent, old glyph stays and exact seal level moves");
        check(r.driver.recovery(who)!=null&&r.driver.recovery(who).kind==Kind.EQUIP_ITEM&&a.cooldown()>=1.9f,"native swap recovery includes both equip and unequip");
        act(r,a,Kind.EQUIP_ITEM,replacementHandle,ARMOR_TRANSFER_SEAL,false);
        // Grow through original experience, allocate the two native tier-two ranks.
        // Iron Will is not an initial native warrior talent in this fork. Check
        // that its owner is used with a temporary isolated talent fixture, then
        // remove the fixture before continuing or writing any persisted state.
        while(a.lvl<8)a.earnExp(a.maxExp()-a.exp,null);
        act(r,a,Kind.UPGRADE_TALENT,Talent.IRON_WILL.ordinal()+1,0,false);
        for(int rank=0;rank<2;rank++)act(r,a,Kind.UPGRADE_TALENT,Talent.RUNIC_TRANSFERENCE.ordinal()+1,rank,true);
        check(a.rawTalentPoints(Talent.RUNIC_TRANSFERENCE)==2&&b.rawTalentPoints(Talent.RUNIC_TRANSFERENCE)==0,"native Runic Transference ranks belong to warrior only");
        java.util.LinkedHashMap<Talent,Integer> ownerIron=new java.util.LinkedHashMap<>(),mateIron=new java.util.LinkedHashMap<>();
        ownerIron.put(Talent.IRON_WILL,2);mateIron.put(Talent.IRON_WILL,1);
        a.talents.add(ownerIron);b.talents.add(mateIron);
        check(a.buff(BrokenSeal.WarriorShield.class).maxShield()==BrokenSeal.shieldCap(replacement.tier,replacement.level(),2),"owner's Iron Will rank contributes to shield irrespective of partner");
        a.talents.remove(ownerIron);b.talents.remove(mateIron);
        Armor mail=new MailArmor();mail.level(2);mail.inscribe(new Viscosity());check(mail.collect(a.belongings.backpack),"second replacement");
        act(r,a,Kind.EQUIP_ITEM,handle(r,a,mail),ARMOR_TRANSFER_SEAL,true);
        check(mail.checkSeal()==original&&mail.trueLevel()==3&&mail.glyph instanceof Swiftness&&replacement.glyph==null
                &&replacement.trueLevel()==2,"native old-glyph choice clears former glyph, moves exact seal level");
        Armor scale=new ScaleArmor();scale.level(2);scale.inscribe(new Potential());check(scale.collect(a.belongings.backpack),"third replacement");
        act(r,a,Kind.EQUIP_ITEM,handle(r,a,scale),ARMOR_KEEP_NEW_GLYPH,true);
        check(scale.checkSeal()==original&&mail.checkSeal()==null&&mail.trueLevel()==2&&mail.glyph==null,"new glyph choice destroys conflicting old glyph exactly once");
        sealState(r,a,b);
        Armor unsealed=new PlateArmor();check(unsealed.collect(a.belongings.backpack),"plain swap fixture");
        int noCurseMask=CoopEquipment.mask(a,unsealed);
        // An unknown curse may not change the action mask. Discovering it through
        // a real equip leaves the seal on the old armor, exactly as native.
        unsealed.cursed=true;unsealed.cursedKnown=false;
        check(CoopEquipment.mask(a,unsealed)==noCurseMask,"hidden curse cannot change projected choice");
        act(r,a,Kind.EQUIP_ITEM,handle(r,a,unsealed),ARMOR_TRANSFER_SEAL,true);
        check(a.belongings.armor==unsealed&&unsealed.cursedKnown&&unsealed.checkSeal()==null&&scale.checkSeal()==original,"cursed target equips but does not steal seal");
        unsealed.cursed=false;
        equip(r,a,scale,CoopEquipment.ARMOR);
        Armor plain=new ClothArmor();check(plain.collect(a.belongings.backpack),"leave seal choice fixture");
        equip(r,a,plain,CoopEquipment.ARMOR);
        check(plain.checkSeal()==null&&scale.checkSeal()==original&&CoopEquipment.mask(a,scale)==(1<<(CoopEquipment.ARMOR-1)),"explicit equip-only retains seal and no transfer from empty slot");
        equip(r,a,scale,CoopEquipment.ARMOR);
        check(b.belongings.armor==mateArmor,"partner armor identity unchanged");
        sealState(r,a,b);
        for(int slot=0;slot<2;slot++)CoopNativeClient.validateFrame(new JsonReader().parse(CoopNativeProtocol.frame(r.driver.journal().snapshot(slot),true,r.party.inputs().lastSequence(slot))),slot);
        System.out.println("PASS seat="+who+" exact upgraded seal, both glyph choices, owner talents, hidden curse, stale/foreign handles, native recovery and partner isolation");
    }
    static void sealMode(int who,String[] args)throws Exception{
        if(args[1].equals("seal-read")){
            try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]));CoopGeneratedRun r=CoopGeneratedRun.restore(store.read())){
                for(int i=0;i<2;i++)r.party.inputs().setConnected(i,true);
                CoopTransitionSmoke.seq=Math.max(r.party.inputs().lastSequence(0),r.party.inputs().lastSequence(1));
                Hero a=r.party.heroes()[who],b=r.party.heroes()[1-who];
                sealState(r,a,b);
                check(r.driver.recovery(who)!=null&&r.driver.recovery(who).kind==Kind.EQUIP_ITEM,"native swap recovery restored");
                System.out.println("PASS fresh JVM seal, level, chosen glyph, owner shield and recovery seat="+who);
            }return;
        }
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,who==0?HeroClass.WARRIOR:HeroClass.MAGE,who==1?HeroClass.WARRIOR:HeroClass.MAGE)){
            sealTest(r,who);
            if(args.length==3)try(CoopRoomStore store=new CoopRoomStore(Paths.get(args[2]))){store.write(r.checkpoint());}
        }
    }
    public static void main(String[] args)throws Exception {
        int who=Integer.parseInt(args[0]);
        CoopHeadlessRuntime.initialize(Paths.get("core/src/main/assets"),Files.createTempDirectory("tpd-equip-"),"0.3.2fix1",1006);
        if(args.length>1){sealMode(who,args);return;}
        try(CoopGeneratedRun r=CoopGeneratedRun.start(123456789L,HeroClass.WARRIOR,HeroClass.MAGE)){
            Hero a=r.party.heroes()[who],b=r.party.heroes()[1-who];
            CoopTransitionSmoke.clearThreats(r);
            RingOfHaste fast=new RingOfHaste(),slow=new RingOfHaste();
            fast.level(12);slow.level(1);
            check(fast.collect(a.belongings.backpack)&&slow.collect(b.belongings.backpack),"ring fixtures");
            int id=handle(r,a,fast);
            act(r,b,Kind.EQUIP_ITEM,id,CoopEquipment.RING,false);
            act(r,a,Kind.EQUIP_ITEM,id,CoopEquipment.ARMOR,false);
            equip(r,a,fast,CoopEquipment.RING);
            act(r,a,Kind.UNEQUIP_ITEM,id,0,false);
            equip(r,b,slow,CoopEquipment.RING);
            float fa=RingOfHaste.speedMultiplier(a),fb=RingOfHaste.speedMultiplier(b);
            check(fa>fb*2&&fb>1,"different actual speed bonuses");
            Buff enhanced=Buff.affect(a,EnhancedRings.class,20);
            check(RingOfHaste.speedMultiplier(a)>fa&&RingOfHaste.speedMultiplier(b)==fb,"enhancement only its owner");
            enhanced.detach();
            RingOfMight might=new RingOfMight();might.level(4);
            int strength=a.STR(),otherStrength=b.STR(),hp=a.HT;
            check(might.collect(a.belongings.backpack),"might fixture");
            equip(r,a,might,CoopEquipment.MISC);
            check(a.STR()>strength&&a.HT>hp&&b.STR()==otherStrength,"might affects only owner's native stats");
            remove(r,a,might);check(a.STR()==strength&&a.HT==hp,"might removal restores stats");
            RingOfFuror curse=new RingOfFuror();curse.cursed=true;
            check(curse.collect(a.belongings.backpack),"curse fixture");
            equip(r,a,curse,CoopEquipment.MISC);
            check(curse.cursedKnown,"native curse reveal");
            act(r,a,Kind.UNEQUIP_ITEM,handle(r,a,curse),0,false);
            act(r,a,Kind.EQUIP_ITEM,handle(r,a,might),CoopEquipment.MISC,false);
            check(a.belongings.misc==curse,"cursed slot protected");
            curse.cursed=false;remove(r,a,curse);

            Item originalA=a.belongings.weapon,originalB=b.belongings.weapon;
            Shortsword blade=new Shortsword();blade.level(6);
            check(blade.collect(a.belongings.backpack),"weapon fixture");
            a.quickSlots().setSlot(0,blade);
            Item bQuick=b.quickSlots().getItem(0);
            equip(r,a,blade,CoopEquipment.PRIMARY);
            check(a.belongings.backpack.contains(originalA)&&b.belongings.weapon==originalB,"original weapon conserved and partner unaffected");
            check(a.quickSlots().getSlot(blade)==0&&b.quickSlots().getItem(0)==bQuick,"private quickslots");
            CoopWorldJournal.Frame own=r.driver.journal().snapshot(who),other=r.driver.journal().snapshot(1-who);
            check(own.player(who).recoveryKind==Kind.EQUIP_ITEM&&other.player(who).recoveryKind==Kind.EQUIP_ITEM,"both see equipment recovery");
            int ownHandle=handle(r,a,blade);
            for(CoopWorldJournal.InventoryItem inv:other.inventory)check(inv.handle!=ownHandle,"partner doesn't receive private handle");
            int priorLevel=blade.buffedLvl();
            Buff degrade=Buff.affect(b,Degrade.class,20f);
            check(blade.buffedLvl()==priorLevel,"other player's degrade cannot affect weapon");
            degrade.detach();
            degrade=Buff.affect(a,Degrade.class,20f);
            check(blade.buffedLvl()<priorLevel,"owner degrade affects weapon");degrade.detach();
            remove(r,a,blade);

            Item armorA=a.belongings.armor,armorB=b.belongings.armor;
            if(armorA!=null)remove(r,a,armorA);
            LeatherArmor leather=new LeatherArmor();leather.level(3);
            check(leather.collect(a.belongings.backpack),"armor fixture");
            equip(r,a,leather,CoopEquipment.ARMOR);
            check(b.belongings.armor==armorB&&leather.DRMax()>0,"native armor independently equipped");
            int base=leather.DRMax();
            java.util.LinkedHashMap<Talent,Integer> armorTalent=new java.util.LinkedHashMap<>();
            armorTalent.put(Talent.HEAVY_APPLICATION,1);
            b.talents.add(armorTalent);
            check(leather.DRMax()==base,"partner armor talent cannot boost owner");
            b.talents.remove(armorTalent);
            a.talents.add(armorTalent);
            check(leather.DRMax()==base+leather.tier,"owner armor talent applied");
            a.talents.remove(armorTalent);
            remove(r,a,leather);
            // Scroll of Identify's original native Shard interaction must
            // follow the reader's belongings, never the primary seat. Run
            // with both choices of the Shard owner.
            ShardOfOblivion shard=new ShardOfOblivion();
            check(shard.collect(a.belongings.backpack),"private shard fixture");
            check(ShardOfOblivion.passiveIDDisabled(a)&&!ShardOfOblivion.passiveIDDisabled(b),
                    "only shard owner's passive ID disabled");
            Shortsword ownUnID=new Shortsword(),mateUnID=new Shortsword();
            check(ownUnID.collect(a.belongings.backpack)&&mateUnID.collect(b.belongings.backpack),
                    "separate unidentified equipment");
            check(!ownUnID.isIdentified()&&!mateUnID.isIdentified(),"initially unidentified");
            ScrollOfIdentify readA=new ScrollOfIdentify(),readB=new ScrollOfIdentify();
            readA.identify();readB.identify();
            check(readA.collect(a.belongings.backpack)&&readB.collect(b.belongings.backpack),"separate identify scrolls");
            readA=a.belongings.getItem(ScrollOfIdentify.class);readB=b.belongings.getItem(ScrollOfIdentify.class);
            int qtyA=readA.quantity(),qtyB=readB.quantity();
            act(r,a,Kind.READ_TARGET_SCROLL,handle(r,a,readA),handle(r,a,ownUnID),true);
            check(!ownUnID.isIdentified()&&ownUnID.readyToIdentify()&&!mateUnID.isIdentified(),
                    "shard owner becomes ready, not fully identified; partner unaffected");
            act(r,b,Kind.READ_TARGET_SCROLL,handle(r,b,readB),handle(r,b,mateUnID),true);
            check(mateUnID.isIdentified()&&!ownUnID.isIdentified(),"partner without shard identifies normally");
            check(CoopItemTransferSmoke.count(a,ScrollOfIdentify.class)==qtyA-1
                     &&CoopItemTransferSmoke.count(b,ScrollOfIdentify.class)==qtyB-1,"each consumed one actual scroll");
            System.out.printf("PASS slot=%d private shard owner identification rule via real scroll action%n",who);
            // Real scheduled Remove Curse actions with different actual
            // negative talent strengths and original item targets.
            for(java.util.LinkedHashMap<Talent,Integer> tier:a.talents)tier.remove(Talent.ETERNAL_CURSE);
            for(java.util.LinkedHashMap<Talent,Integer> tier:b.talents)tier.remove(Talent.ETERNAL_CURSE);
            java.util.LinkedHashMap<Talent,Integer> curseA=new java.util.LinkedHashMap<>(),curseB=new java.util.LinkedHashMap<>();
            curseA.put(Talent.ETERNAL_CURSE,1);curseB.put(Talent.ETERNAL_CURSE,2);
            a.talents.add(curseA);b.talents.add(curseB);
            check(a.pointsNegative(Talent.ETERNAL_CURSE)==1&&b.pointsNegative(Talent.ETERNAL_CURSE)==0,"distinct native curse talents");
            ownUnID.enchant(new Annoying());mateUnID.enchant(new Annoying());
            ownUnID.cursed=mateUnID.cursed=true;
            leather.inscribe(new AntiEntropy());leather.cursed=true;
            Buff daCurse=Buff.affect(a,Degrade.class,20),dbCurse=Buff.affect(b,Degrade.class,20);
            ScrollOfRemoveCurse rcA=new ScrollOfRemoveCurse(),rcB=new ScrollOfRemoveCurse();
            rcA.identify();rcB.identify();
            check(rcA.quantity(4).collect(a.belongings.backpack)&&rcB.quantity(2).collect(b.belongings.backpack),"actual curse scroll stacks");
            rcA=a.belongings.getItem(ScrollOfRemoveCurse.class);rcB=b.belongings.getItem(ScrollOfRemoveCurse.class);
            int rcBefore=rcA.quantity(),rcPartner=rcB.quantity();
            int stale=handle(r,a,rcA);
            check(CoopConsumables.removeCurseTarget(a,ownUnID)&&CoopConsumables.removeCurseTarget(a,leather)
                    &&!CoopConsumables.removeCurseTarget(a,mateUnID),"native target eligibility with actual owner");
            act(r,a,Kind.READ_TARGET_SCROLL,stale,handle(r,b,mateUnID),false);
            check(rcA.quantity()==rcBefore&&mateUnID.cursed,"foreign target cannot consume a scroll");
            act(r,a,Kind.READ_TARGET_SCROLL,stale,handle(r,a,ownUnID),true);
            check(rcA.quantity()==rcBefore-1&&!ownUnID.cursed&&ownUnID.cursedKnown&&ownUnID.hasCurseEnchant()&&mateUnID.cursed
                    &&!a.buffs().contains(daCurse)&&b.buffs().contains(dbCurse),"one unit, owner negative talent preserves own enchant, own Degrade only");
            check(r.driver.recovery(who)!=null&&r.driver.recovery(who).kind==Kind.READ_TARGET_SCROLL,"actual read recovery");
            act(r,a,Kind.READ_TARGET_SCROLL,stale,handle(r,a,leather),false);
            check(rcA.quantity()==rcBefore-1&&leather.cursed,"stale source rejected");
            act(r,a,Kind.READ_TARGET_SCROLL,handle(r,a,rcA),handle(r,a,leather),true);
            check(rcA.quantity()==rcBefore-2&&!leather.cursed&&leather.hasCurseGlyph(),"own negative talent preserves armor glyph");
            act(r,b,Kind.READ_TARGET_SCROLL,handle(r,b,rcB),handle(r,b,mateUnID),true);
            check(rcB.quantity()==rcPartner-1&&!mateUnID.cursed&&!mateUnID.hasCurseEnchant()
                    &&!b.buffs().contains(dbCurse)&&ownUnID.hasCurseEnchant(),"partner without negative talent removes enchant independently");
            // Rank 2 consumes two physical units at the same original read time.
            curseA.put(Talent.ETERNAL_CURSE,0);
            ownUnID.cursed=true;
            check(a.pointsNegative(Talent.ETERNAL_CURSE)==2,"native rank 2 curse rule");
            CoopConsumableSmoke.waitDue(r,a);
            float began=Actor.absoluteTime()+a.cooldown();
            int beforeDouble=CoopItemTransferSmoke.count(a,ScrollOfRemoveCurse.class);
            act(r,a,Kind.READ_TARGET_SCROLL,handle(r,a,rcA),handle(r,a,ownUnID),true);
            check(CoopItemTransferSmoke.count(a,ScrollOfRemoveCurse.class)==beforeDouble-2&&!ownUnID.cursed
                    &&!ownUnID.hasCurseEnchant(),"rank 2 uses exactly two and removes original curse enchant");
            CoopWorldJournal.Frame done=r.driver.journal().snapshot(who);
            check(Math.abs(done.player(who).recoveryEnd-began-1)<.001f,"two units still one native read time");
            ScrollOfRemoveCurse only=new ScrollOfRemoveCurse();only.identify();
            check(only.collect(a.belongings.backpack),"one remaining native source");
            only=a.belongings.getItem(ScrollOfRemoveCurse.class);
            ownUnID.cursed=true;
            check(only.quantity()==1&&!CoopConsumables.canRead(a,only),"rank 2 cannot target equipment with one unit");
            act(r,a,Kind.READ_TARGET_SCROLL,handle(r,a,only),handle(r,a,ownUnID),false);
            check(only.quantity()==1&&ownUnID.cursed,"insufficient count never consumes");
            // One scroll still releases an adjacent real original spirit,
            // regardless of rank 2, and produces one real reward heap.
            CoopTransitionSmoke.clearThreats(r);
            int spiritCell=-1;
            for(int delta:com.watabou.utils.PathFinder.NEIGHBOURS8){
                int at=a.pos+delta;
                if(r.floor.insideMap(at)&&r.floor.adjacent(a.pos,at)&&r.floor.passable[at]&&!r.floor.pit[at]
                        &&r.floor.heaps.get(at)==null&&r.floor.traps.get(at)==null&&Actor.findChar(at)==null
                        &&a.fieldOfView[at]){spiritCell=at;break;}
            }
            check(spiritCell>=0,"empty visible adjacent spirit reward fixture cell");
            TormentedSpirit spirit=new TormentedSpirit();spirit.pos=spiritCell;spirit.adjustStats(1);
            spirit.state=spirit.SLEEPING;r.floor.mobs.add(spirit);Actor.addDelayed(spirit,15);
            r.party.refreshVision();
            CoopFloorDriver.Result modeBoundary=r.driver.advanceOne();
            check(modeBoundary==CoopFloorDriver.Result.NEED_INPUT||modeBoundary==CoopFloorDriver.Result.ADVANCED,"spirit fixture settles mode");
            act(r,a,Kind.READ_SCROLL,handle(r,a,only),0,true);
            check(CoopItemTransferSmoke.count(a,ScrollOfRemoveCurse.class)==0&&ownUnID.cursed
                    &&Actor.findById(spirit.id())==null&&!r.floor.mobs.contains(spirit),"one original scroll releases and deregisters spirit, does not cleanse equipment");
            Heap reward=r.floor.heaps.get(spiritCell);
            check(reward!=null&&reward.size()==1&&!reward.peek().cursed&&reward.peek().cursedKnown
                    &&(reward.peek() instanceof Weapon&&((Weapon)reward.peek()).hasGoodEnchant()
                    ||reward.peek() instanceof Armor&&((Armor)reward.peek()).hasGoodGlyph()),"one native enchanted uncursed reward");
            System.out.printf("PASS slot=%d real remove curse: private equipment, talent-specific one/two units, stale/foreign rejection, native read time, original spirit reward%n",who);
            System.out.printf("PASS slot=%d real equip/unequip, private equipment handles and quickslots, +12 haste, ring buff isolation, might stats, curse lock, weapon/armor, shared recovery%n",who);
        }
    }
}
